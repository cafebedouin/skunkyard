package lane4

// F1, executed: the break-glass draft's Lane 4 change rule (a-shannon/ergo-quantum-vault 0c6114e,
// docs/DRAFT-EIP-LAYER1-DORMANT-BREAKGLASS.md §3 Lane 4) written as the predicate it states, evaluated per input:
//
//   OUTPUTS(0).propositionBytes == inBox.propositionBytes
//   OUTPUTS(0).value >= inBox.value - D_max - feeCap
//   D_max = min(max(10 ERG, 1 % of inBox.value), 100 ERG)
//
// The draft makes this a consensus rule, not a script; here the same predicate is the guard of each input box (the
// signature part is left out: whoever spends under Lane 4 can already sign for the key; so are the age and token conjuncts). Two boxes under
// one key, V = 1,000 ERG each; one transaction spends both; output 0 returns V - D_max to the key and output 1 takes
// the rest. Each input's predicate is evaluated in that transaction's context with sigma-state 6.0.7.
//
//   CASE name=... input=... value_in=... value_out0=... value_out1=... result=...
// Build and run: bash run.sh (coursier fetches sigma-state 6.0.7 and scalac 2.12.18).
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
import scala.util.Try

object Lane4 {
  implicit val IR: CompiletimeIRContext = new CompiletimeIRContext()
  val compiler = new SigmaCompiler(ErgoAddressEncoder.MainnetNetworkPrefix)
  class Verifier extends ErgoLikeInterpreter { override type CTX = ErgoLikeContext }
  val verifier = new Verifier
  val ERG = 1000000000L
  val FeeCap = 1100000L // 0.0011 ERG, a usual fee; the draft names feeCap without a value

  val rule: String =
    """{
      |  val dMax = min(max(10000000000L, SELF.value / 100), 100000000000L)
      |  sigmaProp(OUTPUTS(0).propositionBytes == SELF.propositionBytes &&
      |            OUTPUTS(0).value >= SELF.value - dMax - 1100000L)
      |}""".stripMargin
  // the narrowest fix: input i's change is output i (an index binding), so one output cannot serve two inputs
  val fixedRule: String =
    """{
      |  val i = INPUTS.indexOf(SELF, 0)
      |  val dMax = min(max(10000000000L, SELF.value / 100), 100000000000L)
      |  sigmaProp(i >= 0 && OUTPUTS.size > i && OUTPUTS(i).propositionBytes == SELF.propositionBytes &&
      |            OUTPUTS(i).value >= SELF.value - dMax - 1100000L)
      |}""".stripMargin
  def compile(src: String): ErgoTree = sigma.VersionContext.withVersions(3.toByte, 1.toByte) {
    ErgoTree.fromProposition(ErgoTree.defaultHeaderWithVersion(1.toByte), compiler.compile(Map.empty, src).buildTree.toSigmaProp)
  }
  var tree: ErgoTree = compile(rule)
  val other: ErgoTree = ErgoTree.fromSigmaBoolean(sigma.data.ProveDlog(CryptoConstants.dlogGroup.generator))

  def box(v: Long, i: Int) = new ErgoBox(v, tree, Colls.emptyColl, Map.empty,
    scorex.util.ModifierId @@ Base16.encode(Array.fill[Byte](32)(i.toByte)), 0.toShort, 100)
  def preHeader(h: Int) = CPreHeader(1.toByte, Colls.emptyColl[Byte], 0L, 0L, h,
    CGroupElement(CryptoConstants.dlogGroup.generator), Colls.emptyColl[Byte])

  def evalCase(name: String, values: Seq[Long], outs: Seq[(Long, ErgoTree)]): Unit = {
    val ins = values.zipWithIndex.map { case (v, i) => box(v, i + 1) }.toIndexedSeq
    val tx = new ErgoLikeTransaction(ins.map(b => new Input(b.id, ProverResult(Array.emptyByteArray, ContextExtension.empty))),
      IndexedSeq.empty, outs.map { case (v, t) => new ErgoBoxCandidate(v, t, 2000) }.toIndexedSeq)
    ins.indices.foreach { i =>
      val c = new ErgoLikeContext(AvlTreeData.dummy, Colls.emptyColl[Header], preHeader(2000), IndexedSeq.empty, ins, tx, i,
        ContextExtension.empty, ValidationRules.currentSettings, 8001091L, 0L, 3.toByte)
      val r = Try(verifier.fullReduction(tree, c)).map(_.value == sigma.data.TrivialProp.TrueProp)
      println(s"CASE name=$name input=$i value_in=${values(i)} value_out0=${outs.head._1} value_out1=${outs.lift(1).map(_._1).getOrElse(0L)} result=${r.getOrElse("error: " + r.failed.get)}")
    }
  }

  def main(a: Array[String]): Unit = {
    cases("as_drafted")
    tree = compile(fixedRule)
    cases("fixed")
    val V = 1000 * ERG
    val dMax = 10 * ERG
    // the fix still lets two boxes drip together when each has its own change output
    evalCase("fixed:two_boxes_two_changes", Seq(V, V), Seq((V - dMax - FeeCap, tree), (V - dMax - FeeCap, tree), (2 * dMax, other)))
  }

  def cases(tag: String): Unit = {
    val V = 1000 * ERG
    val dMax = math.min(math.max(10 * ERG, V / 100), 100 * ERG) // 10 ERG
    // control: one box, change V - D_max - fee back to the key, D_max to the other: allowed, as the draft intends
    evalCase(s"$tag:control_one_box", Seq(V), Seq((V - dMax - FeeCap, tree), (dMax, other)))
    // control: one box, change short by 1 nanoERG: refused
    evalCase(s"$tag:control_over_drip", Seq(V), Seq((V - dMax - FeeCap - 1, tree), (dMax + 1, other)))
    // F1: two boxes, one change output satisfies both inputs; output 1 takes V + D_max
    evalCase(s"$tag:two_boxes_one_change", Seq(V, V), Seq((V - dMax - FeeCap, tree), (V + dMax, other)))
    // F1 at scale: ten boxes, output 1 takes 9 V + D_max in one transaction
    evalCase(s"$tag:ten_boxes_one_change", Seq.fill(10)(V), Seq((V - dMax - FeeCap, tree), (9 * V + dMax, other)))
    // unequal boxes: the one change output only has to cover the largest input's floor
    val big = 30000 * ERG; val dBig = 100 * ERG
    evalCase(s"$tag:unequal_one_change", Seq(big, 12000 * ERG, 5000 * ERG, 1000 * ERG),
      Seq((big - dBig - FeeCap, tree), (12000 * ERG + 5000 * ERG + 1000 * ERG + dBig, other)))
  }
}
