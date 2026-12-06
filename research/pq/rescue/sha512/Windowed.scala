package sha512
import Harness._
import Sha512Cost._
// The schedule as a 16-word window carried in the round state (no growing Coll): state = 8 working words ++ 16 schedule
// words; round t uses window(0) as w(t) (t < 16: the block's word; later: computed from the window), then slides.
object Windowed {
  val body: String =
    s"""  val hN = blockIdx.fold(h0, { (st: Coll[Long], bi: Int) =>
       |    val blk = msg.slice(16 * bi, 16 * bi + 16)
       |    val out = idx80.fold(st.append(blk), { (s: Coll[Long], t: Int) =>
       |      val a = s(0); val b = s(1); val c = s(2); val d = s(3); val e = s(4); val f = s(5); val g = s(6); val h = s(7)
       |      val wt = s(8)
       |      val x = s(22); val y = s(9)
       |      val s1 = ${xor3(rotr("x", 19), rotr("x", 61), shr("x", 6))}
       |      val s0 = ${xor3(rotr("y", 1), rotr("y", 8), shr("y", 7))}
       |      val wNext = ${add("s1", "s(17)", "s0", "s(8)")}
       |      val S1 = ${xor3(rotr("e", 14), rotr("e", 18), rotr("e", 41))}
       |      val ch = e.bitwiseAnd(f).bitwiseXor(e.bitwiseInverse.bitwiseAnd(g))
       |      val t1 = ${add("h", "S1", "ch", "k(t)", "wt")}
       |      val S0 = ${xor3(rotr("a", 28), rotr("a", 34), rotr("a", 39))}
       |      val maj = a.bitwiseAnd(b).bitwiseXor(a.bitwiseAnd(c)).bitwiseXor(b.bitwiseAnd(c))
       |      val t2 = ${add("S0", "maj")}
       |      Coll(${add("t1", "t2")}, a, b, c, ${add("d", "t1")}, e, f, g).append(s.slice(9, 24)).append(Coll(wNext))
       |    })
       |    st.zip(out.slice(0, 8)).map({ (p: (Long, Long)) => ${add("p._1", "p._2")} })
       |  })""".stripMargin
  // window indices: s(8 + j) = w(t + j), j = 0..15; w(t+16) = s1(w(t+14)) + w(t+9) + s0(w(t+1)) + w(t)
  //                 -> x = s(8 + 14) = s(22), w(t+9) = s(17), y = s(8 + 1) = s(9), w(t) = s(8)
  def run(name: String, msg: Array[Byte]): Option[Long] = {
    val m = pad(msg); val blocks = m.length / 16
    val digest = words(java.security.MessageDigest.getInstance("SHA-512").digest(msg))
    val src =
      s"""{
         |  val k = getVar[Coll[Long]](1).get
         |  val msg = getVar[Coll[Long]](2).get
         |  val h0 = getVar[Coll[Long]](3).get
         |  val idx80 = getVar[Coll[Int]](5).get
         |  val want = getVar[Coll[Long]](6).get
         |  val blockIdx = getVar[Coll[Int]](7).get
         |$body
         |  sigmaProp(hN == want)
         |}""".stripMargin
    val vars = Map(1.toByte -> longs(K), 2.toByte -> longs(m), 3.toByte -> longs(IV), 5.toByte -> ints(0 until 80),
      6.toByte -> longs(digest), 7.toByte -> ints(0 until blocks))
    cost(src, vars) match {
      case Right((c, ok, tb)) => println(s"UNIT name=$name blocks=$blocks block_cost=$c true=$ok tree_bytes=$tb"); if (ok) Some(c) else None
      case Left(e) => println(s"UNIT name=$name blocks=$blocks $e"); None
    }
  }
  def main(a: Array[String]): Unit = {
    val c1 = run("windowed_abc", "abc".getBytes("US-ASCII"))
    val c2 = run("windowed_200B", Array.tabulate[Byte](200)(i => (i * 7 + 3).toByte))
    val c3 = run("windowed_300B", Array.tabulate[Byte](300)(i => (i * 11 + 5).toByte))
    for (x <- c1; y <- c2) {
      println(s"SLOPE per_compression=${y - x}")
      for (z <- c3) println(s"LINEAR first=${y - x} second=${z - y}")
      println(s"HMAC_SHA512_LOWER_BOUND=${4 * (y - x)} (4 compressions; packing glue and the fixed script overhead excluded)")
    }
  }
}
