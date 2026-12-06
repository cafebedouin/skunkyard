package sha512
import Harness._
import Sha512Cost._
// Decomposition of one compression: the 80 rounds alone (schedule handed in), and one round's body unrolled once.
object Split {
  def main(a: Array[String]): Unit = {
    val m = pad("abc".getBytes("US-ASCII"))
    // schedule in Scala
    val w = new Array[Long](80); System.arraycopy(m, 0, w, 0, 16)
    def rr(x: Long, n: Int) = java.lang.Long.rotateRight(x, n)
    for (t <- 16 until 80) w(t) = (rr(w(t-2),19) ^ rr(w(t-2),61) ^ (w(t-2) >>> 6)) + w(t-7) + (rr(w(t-15),1) ^ rr(w(t-15),8) ^ (w(t-15) >>> 7)) + w(t-16)
    val digest = words(java.security.MessageDigest.getInstance("SHA-512").digest("abc".getBytes("US-ASCII")))
    val roundsOnly = compressDef.split("\n").filterNot(_ => false).mkString("\n")
    val src =
      s"""{
         |  val k = getVar[Coll[Long]](1).get
         |  val w = getVar[Coll[Long]](2).get
         |  val st = getVar[Coll[Long]](3).get
         |  val idx80 = getVar[Coll[Int]](5).get
         |  val want = getVar[Coll[Long]](6).get
         |${compressDef.split("\n").dropWhile(!_.contains("val out = idx80")).takeWhile(!_.contains("st.zip(out)")).mkString("\n")}
         |  val hN = st.zip(out).map({ (p: (Long, Long)) => ${add("p._1", "p._2")} })
         |  sigmaProp(hN == want)
         |}""".stripMargin
    val vars = Map(1.toByte -> longs(K), 2.toByte -> longs(w), 3.toByte -> longs(IV), 5.toByte -> ints(0 until 80), 6.toByte -> longs(digest))
    println(s"SPLIT rounds_only(80, schedule given) -> ${cost(src, vars)}")
    val src1 = src.replace("idx80.fold", "idx1.fold").replace("val idx80 = getVar[Coll[Int]](5).get", "val idx1 = Coll(0)").replace("sigmaProp(hN == want)", "sigmaProp(hN.size == 8)")
    println(s"SPLIT one_round(fold of 1) -> ${cost(src1, vars)}")
    val src0 = src1.replace("val idx1 = Coll(0)", "val idx1 = Coll[Int]()")
    println(s"SPLIT zero_rounds(fold of 0) -> ${cost(src0, vars)}")
  }
}
