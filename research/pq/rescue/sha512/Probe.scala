package sha512
import org.ergoplatform._
import org.ergoplatform.validation.ValidationRules
import sigma.ast._
import sigma.ast.syntax._
import sigma.interpreter.{ContextExtension, ProverResult}
import sigma.data.{AvlTreeData, CGroupElement}
import sigma.crypto.CryptoConstants
import sigma.compiler.SigmaCompiler
import sigma.compiler.ir.CompiletimeIRContext
import sigma.{Colls, Header}
import sigmastate.eval.CPreHeader
import scorex.util.encode.Base16
import scala.util.{Failure, Success, Try}

object Harness {
  implicit val IR: CompiletimeIRContext = new CompiletimeIRContext()
  val compiler = new SigmaCompiler(ErgoAddressEncoder.TestnetNetworkPrefix)
  class Verifier extends ErgoLikeInterpreter { override type CTX = ErgoLikeContext }
  val verifier = new Verifier
  val CostLimit = 8001091L
  def tree(src: String, version: Byte): ErgoTree = sigma.VersionContext.withVersions(3.toByte, version) {
    val t = ErgoTree.fromProposition(ErgoTree.defaultHeaderWithVersion(version), compiler.compile(Map.empty, src).buildTree.toSigmaProp)
    t.bytes; t
  }
  def lc(x: Long): EvaluatedValue[SType] = LongConstant(x).asInstanceOf[EvaluatedValue[SType]]
  def longs(xs: Seq[Long]): EvaluatedValue[SType] =
    CollectionConstant[SLong.type](Colls.fromArray(xs.toArray), SLong).asInstanceOf[EvaluatedValue[SType]]
  def ints(xs: Seq[Int]): EvaluatedValue[SType] =
    CollectionConstant[SInt.type](Colls.fromArray(xs.toArray), SInt).asInstanceOf[EvaluatedValue[SType]]
  def preHeader(height: Int) = CPreHeader(1.toByte, Colls.emptyColl[Byte], 0L, 0L, height,
    CGroupElement(CryptoConstants.dlogGroup.generator), Colls.emptyColl[Byte])
  /** (block cost, result is true, tree bytes) or an error string */
  def cost(src: String, vars: Map[Byte, EvaluatedValue[SType]], version: Byte = 3): Either[String, (Long, Boolean, Int)] = Try(tree(src, version)) match {
    case Failure(e) => Left(s"COMPILE_FAILED(${Option(e.getMessage).getOrElse("").replaceAll("\\s+", "_").take(300)})")
    case Success(t) =>
      val in = new ErgoBox(1000000000L, t, Colls.emptyColl, Map.empty, scorex.util.ModifierId @@ Base16.encode(new Array[Byte](32)), 0.toShort, 100)
      val out = new ErgoBoxCandidate(in.value, t, 100)
      val ext = ContextExtension(vars)
      val tx = new ErgoLikeTransaction(IndexedSeq(new Input(in.id, ProverResult(Array.emptyByteArray, ext))), IndexedSeq.empty, IndexedSeq(out))
      val c = new ErgoLikeContext(AvlTreeData.dummy, Colls.emptyColl[Header], preHeader(101), IndexedSeq.empty, IndexedSeq(in), tx, 0,
        ext, ValidationRules.currentSettings, CostLimit, 0L, 3.toByte)
      Try(verifier.fullReduction(t, c)) match {
        case Success(r) => Right((r.cost, r.value == sigma.data.TrivialProp.TrueProp, t.bytes.length))
        case Failure(e) => Left(s"EVAL_FAILED(${Iterator.iterate(e)(_.getCause).takeWhile(_ != null).take(3).map(x => s"${x.getClass.getSimpleName}:${Option(x.getMessage).getOrElse("")}").mkString("<-").take(300).replace(' ', '_')})")
      }
  }
}

object Probe {
  import Harness._
  def main(a: Array[String]): Unit = {
    val v = Map(1.toByte -> lc(Long.MaxValue), 2.toByte -> lc(1L), 3.toByte -> lc(-81985529216486896L))
    val probes = Seq(
      "add_overflow" -> "{ val x = getVar[Long](1).get; val y = getVar[Long](2).get; sigmaProp(x + y < 0L) }",
      "xor" -> "{ val x = getVar[Long](3).get; sigmaProp(x.bitwiseXor(x) == 0L) }",
      "shl_overflow" -> "{ val x = getVar[Long](1).get; sigmaProp(x.shiftLeft(1) == -2L) }",
      "shr_signed" -> "{ val x = getVar[Long](3).get; sigmaProp(x.shiftRight(60) == -1L) }",
      "and_or_inv" -> "{ val x = getVar[Long](3).get; sigmaProp(x.bitwiseAnd(x.bitwiseInverse) == 0L && x.bitwiseOr(x.bitwiseInverse) == -1L) }",
      "coll_append" -> "{ val c = Coll(1L, 2L); sigmaProp(c.append(Coll(3L)).size == 3) }",
      "fold_tuple_state" -> "{ val c = Coll(1, 2, 3); val r = c.fold(Coll(0L, 0L), { (s: Coll[Long], t: Int) => Coll(s(0) + t.toLong, s(1)) }); sigmaProp(r(0) == 6L) }"
    )
    probes.foreach { case (n, s) => println(s"PROBE $n -> ${cost(s, v)}") }
  }
}
