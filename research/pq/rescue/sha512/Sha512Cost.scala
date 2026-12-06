package sha512

// SK-130, measured: what one SHA-512 compression costs in ErgoScript (sigma-state 6.0.7, tree version 3), built from
// 64-bit Long operations. ErgoScript's Long `+` is overflow-checked (Probe: ArithmeticException), so addition mod 2^64
// is done in 32-bit halves; shifts and bitwise operations are unchecked and `shiftRight` is arithmetic, so a logical
// shift masks after the shift. The round constants and the IV come from context variables (a deployed verifier would
// carry them as tree constants). Each run ends in an exact comparison with java's SHA-512 of the same message, so
// `true` shows the script computed the right digest.
//
//   UNIT name=... blocks=... block_cost=... true=... tree_bytes=...
//   SLOPE per_compression=...                    cost(2 blocks) - cost(1 block)
//   HMAC_SHA512_LOWER_BOUND=...                  4 compressions (a hardened BIP32 step), packing glue excluded

import java.security.MessageDigest
import Harness._

object Sha512Cost {
  val K: Array[Long] = Array(
    0x428a2f98d728ae22L, 0x7137449123ef65cdL, 0xb5c0fbcfec4d3b2fL, 0xe9b5dba58189dbbcL, 0x3956c25bf348b538L,
    0x59f111f1b605d019L, 0x923f82a4af194f9bL, 0xab1c5ed5da6d8118L, 0xd807aa98a3030242L, 0x12835b0145706fbeL,
    0x243185be4ee4b28cL, 0x550c7dc3d5ffb4e2L, 0x72be5d74f27b896fL, 0x80deb1fe3b1696b1L, 0x9bdc06a725c71235L,
    0xc19bf174cf692694L, 0xe49b69c19ef14ad2L, 0xefbe4786384f25e3L, 0x0fc19dc68b8cd5b5L, 0x240ca1cc77ac9c65L,
    0x2de92c6f592b0275L, 0x4a7484aa6ea6e483L, 0x5cb0a9dcbd41fbd4L, 0x76f988da831153b5L, 0x983e5152ee66dfabL,
    0xa831c66d2db43210L, 0xb00327c898fb213fL, 0xbf597fc7beef0ee4L, 0xc6e00bf33da88fc2L, 0xd5a79147930aa725L,
    0x06ca6351e003826fL, 0x142929670a0e6e70L, 0x27b70a8546d22ffcL, 0x2e1b21385c26c926L, 0x4d2c6dfc5ac42aedL,
    0x53380d139d95b3dfL, 0x650a73548baf63deL, 0x766a0abb3c77b2a8L, 0x81c2c92e47edaee6L, 0x92722c851482353bL,
    0xa2bfe8a14cf10364L, 0xa81a664bbc423001L, 0xc24b8b70d0f89791L, 0xc76c51a30654be30L, 0xd192e819d6ef5218L,
    0xd69906245565a910L, 0xf40e35855771202aL, 0x106aa07032bbd1b8L, 0x19a4c116b8d2d0c8L, 0x1e376c085141ab53L,
    0x2748774cdf8eeb99L, 0x34b0bcb5e19b48a8L, 0x391c0cb3c5c95a63L, 0x4ed8aa4ae3418acbL, 0x5b9cca4f7763e373L,
    0x682e6ff3d6b2b8a3L, 0x748f82ee5defb2fcL, 0x78a5636f43172f60L, 0x84c87814a1f0ab72L, 0x8cc702081a6439ecL,
    0x90befffa23631e28L, 0xa4506cebde82bde9L, 0xbef9a3f7b2c67915L, 0xc67178f2e372532bL, 0xca273eceea26619cL,
    0xd186b8c721c0c207L, 0xeada7dd6cde0eb1eL, 0xf57d4f7fee6ed178L, 0x06f067aa72176fbaL, 0x0a637dc5a2c898a6L,
    0x113f9804bef90daeL, 0x1b710b35131c471bL, 0x28db77f523047d84L, 0x32caab7b40c72493L, 0x3c9ebe0a15c9bebcL,
    0x431d67c49c100d4cL, 0x4cc5d4becb3e42b6L, 0x597f299cfc657e2aL, 0x5fcb6fab3ad6faecL, 0x6c44198c4a475817L)
  val IV: Array[Long] = Array(0x6a09e667f3bcc908L, 0xbb67ae8584caa73bL, 0x3c6ef372fe94f82bL, 0xa54ff53a5f1d36f1L,
    0x510e527fade682d1L, 0x9b05688c2b3e6c1fL, 0x1f83d9abfb41bd6bL, 0x5be0cd19137e2179L)

  def mask(bits: Int): String = if (bits >= 64) "-1L" else s"${(1L << bits) - 1L}L"
  def shr(x: String, n: Int): String = s"$x.shiftRight($n).bitwiseAnd(${mask(64 - n)})"
  def rotr(x: String, n: Int): String = s"$x.shiftRight($n).bitwiseAnd(${mask(64 - n)}).bitwiseOr($x.shiftLeft(${64 - n}))"
  def xor3(a: String, b: String, c: String): String = s"$a.bitwiseXor($b).bitwiseXor($c)"
  val M32 = "4294967295L"
  /** sum of terms mod 2^64 without overflow: low halves and high halves summed separately */
  def add(terms: String*): String = {
    val lo = terms.map(t => s"$t.bitwiseAnd($M32)").mkString(" + ")
    val hi = terms.map(t => s"$t.shiftRight(32).bitwiseAnd($M32)").mkString(" + ")
    s"{ val lo = $lo; val hi = $hi + lo.shiftRight(32); hi.shiftLeft(32).bitwiseOr(lo.bitwiseAnd($M32)) }"
  }

  /** ErgoScript: one compression as a function of (state Coll[Long] of 8, block Coll[Long] of 16). */
  val compressDef: String = {
    val sched =
      s"""    val w = idx64.fold(blk, { (w: Coll[Long], t: Int) =>
         |      val a = w(t + 14); val b = w(t + 1)
         |      val s1 = ${xor3(rotr("a", 19), rotr("a", 61), shr("a", 6))}
         |      val s0 = ${xor3(rotr("b", 1), rotr("b", 8), shr("b", 7))}
         |      w.append(Coll(${add("s1", "w(t + 9)", "s0", "w(t)")}))
         |    })""".stripMargin
    val round =
      s"""    val out = idx80.fold(st, { (s: Coll[Long], t: Int) =>
         |      val a = s(0); val b = s(1); val c = s(2); val d = s(3); val e = s(4); val f = s(5); val g = s(6); val h = s(7)
         |      val S1 = ${xor3(rotr("e", 14), rotr("e", 18), rotr("e", 41))}
         |      val ch = e.bitwiseAnd(f).bitwiseXor(e.bitwiseInverse.bitwiseAnd(g))
         |      val t1 = ${add("h", "S1", "ch", "k(t)", "w(t)")}
         |      val S0 = ${xor3(rotr("a", 28), rotr("a", 34), rotr("a", 39))}
         |      val maj = a.bitwiseAnd(b).bitwiseXor(a.bitwiseAnd(c)).bitwiseXor(b.bitwiseAnd(c))
         |      val t2 = ${add("S0", "maj")}
         |      Coll(${add("t1", "t2")}, a, b, c, ${add("d", "t1")}, e, f, g)
         |    })""".stripMargin
    s"""  val hN = blockIdx.fold(h0, { (st: Coll[Long], bi: Int) =>
       |    val blk = msg.slice(16 * bi, 16 * bi + 16)
       |$sched
       |$round
       |    st.zip(out).map({ (p: (Long, Long)) => ${add("p._1", "p._2")} })
       |  })""".stripMargin
  }

  def pad(msg: Array[Byte]): Array[Long] = {
    val len = msg.length
    val total = ((len + 17 + 127) / 128) * 128
    val b = new Array[Byte](total)
    System.arraycopy(msg, 0, b, 0, len)
    b(len) = 0x80.toByte
    val bits = len.toLong * 8
    for (i <- 0 until 8) b(total - 1 - i) = ((bits >>> (8 * i)) & 0xff).toByte
    (0 until total / 8).map(i => (0 until 8).foldLeft(0L)((acc, j) => (acc << 8) | (b(i * 8 + j) & 0xffL))).toArray
  }
  def words(d: Array[Byte]): Array[Long] = (0 until 8).map(i => (0 until 8).foldLeft(0L)((acc, j) => (acc << 8) | (d(i * 8 + j) & 0xffL))).toArray

  def run(name: String, msg: Array[Byte]): Option[Long] = {
    val m = pad(msg)
    val blocks = m.length / 16
    val digest = words(MessageDigest.getInstance("SHA-512").digest(msg))
    val src =
      s"""{
         |  val k = getVar[Coll[Long]](1).get
         |  val msg = getVar[Coll[Long]](2).get
         |  val h0 = getVar[Coll[Long]](3).get
         |  val idx64 = getVar[Coll[Int]](4).get
         |  val idx80 = getVar[Coll[Int]](5).get
         |  val want = getVar[Coll[Long]](6).get
         |  val blockIdx = getVar[Coll[Int]](7).get
         |$compressDef
         |  sigmaProp(hN == want)
         |}""".stripMargin
    val vars = Map(1.toByte -> longs(K), 2.toByte -> longs(m), 3.toByte -> longs(IV), 4.toByte -> ints(0 until 64),
      5.toByte -> ints(0 until 80), 6.toByte -> longs(digest), 7.toByte -> ints(0 until blocks))
    cost(src, vars) match {
      case Right((c, ok, tb)) => println(s"UNIT name=$name blocks=$blocks block_cost=$c true=$ok tree_bytes=$tb"); if (ok) Some(c) else None
      case Left(e) => println(s"UNIT name=$name blocks=$blocks $e"); None
    }
  }

  def main(a: Array[String]): Unit = {
    if (a.headOption.contains("--source")) { println(compressDef); return }
    val c1 = run("sha512_abc", "abc".getBytes("US-ASCII"))
    val c2 = run("sha512_200B", Array.tabulate[Byte](200)(i => (i * 7 + 3).toByte))
    val c3 = run("sha512_300B", Array.tabulate[Byte](300)(i => (i * 11 + 5).toByte))
    for (x <- c1; y <- c2) {
      println(s"SLOPE per_compression=${y - x}")
      for (z <- c3) println(s"LINEAR first=${y - x} second=${z - y}")
      println(s"HMAC_SHA512_LOWER_BOUND=${4 * (y - x)} (4 compressions; packing glue and the fixed script overhead excluded)")
    }
  }
}
