package census2026 {

import java.io.{File, PrintWriter}
import java.util.Arrays

import scala.io.Source

import org.ergoplatform.ErgoTreePredef
import org.ergoplatform.Pay2SHAddress
import org.ergoplatform.nodeView.state.ErgoState
import org.ergoplatform.settings.{Args, ErgoSettingsReader, NetworkType}
import scorex.util.encode.Base16
import sigma.ast._
import sigma.data.{CSigmaProp, ProveDHTuple, ProveDlog}
import sigma.serialization.ErgoTreeSerializer

/** census-2026 step 3: classify distinct ErgoTrees with q1/Scan.scala's rules, copied unchanged
  * (protocol by exact bytes, p2pk by prefix, mining_reward and p2sh by template with a wildcard slot,
  * p2pk_other by a bare proveDlog proposition, then any key indicator in the proposition or constants).
  * Usage: Classify <trees.txt: one hex tree per line> <out.tsv> <settings conf>. Prints the genesis box ids and protocol hashes. */
object Classify {
  def hex(a: Array[Byte]): String = Base16.encode(a)

  case class Template(bytes: Array[Byte], slotFrom: Int, slotLen: Int) {
    def matches(b: Array[Byte]): Boolean = {
      if (b.length != bytes.length) return false
      var i = 0
      while (i < b.length) {
        if ((i < slotFrom || i >= slotFrom + slotLen) && b(i) != bytes(i)) return false
        i += 1
      }
      true
    }
  }
  def indexOfSlice(hay: Array[Byte], needle: Array[Byte]): Int = {
    var i = 0
    while (i <= hay.length - needle.length) {
      if (Arrays.equals(Arrays.copyOfRange(hay, i, i + needle.length), needle)) return i
      i += 1
    }
    -1
  }
  def countSlice(hay: Array[Byte], needle: Array[Byte]): Int = {
    var c = 0; var i = 0
    while (i <= hay.length - needle.length) {
      if (Arrays.equals(Arrays.copyOfRange(hay, i, i + needle.length), needle)) c += 1
      i += 1
    }
    c
  }

  // ---- copied from q1/Scan.scala (keyIndicator, isBareDlog) ----
  def keyIndicator(x: Any, depth: Int = 0): Option[String] = {
    if (depth > 2000) return Some("too_deep")
    x match {
      case _: ProveDlog => Some("prove_dlog")
      case _: ProveDHTuple => Some("prove_dh_tuple")
      case _: sigma.GroupElement => Some("group_element_value")
      case _: CreateProveDlog => Some("create_prove_dlog")
      case _: CreateProveDHTuple => Some("create_prove_dh_tuple")
      case _: SType => None
      case _: SMethod => None
      case _: Array[Byte] => None
      case c: sigma.Coll[_] =>
        if (c.tItem == sigma.Evaluation.stypeToRType(SByte) || c.length == 0) None
        else { var i = 0; var r: Option[String] = None; while (r.isEmpty && i < c.length) { r = keyIndicator(c(i), depth + 1); i += 1 }; r }
      case a: Array[_] => a.iterator.map(keyIndicator(_, depth + 1)).collectFirst { case Some(s) => s }
      case s: Iterable[_] => s.iterator.map(keyIndicator(_, depth + 1)).collectFirst { case Some(s) => s }
      case p: Product => p.productIterator.map(keyIndicator(_, depth + 1)).collectFirst { case Some(s) => s }
      case _ => None
    }
  }
  def isBareDlog(prop: Value[SSigmaProp.type]): Boolean = prop match {
    case SigmaPropConstant(CSigmaProp(_: ProveDlog)) => true
    case CreateProveDlog(GroupElementConstant(_)) => true
    case _ => false
  }

  def main(args: Array[String]): Unit = {
    val out = new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, "UTF-8")
    System.setOut(System.err)
    val settings = ErgoSettingsReader.read(Args(Some(args(2)), NetworkType.fromString("mainnet")))
    val chain = settings.chainSettings
    val monetary = chain.monetary
    val emissionBytes = ErgoTreePredef.emissionBoxProp(monetary).bytes
    val foundationBytes = ErgoTreePredef.foundationScript(monetary).bytes
    val reemRules = chain.reemission.reemissionRules
    val reemissionBytes = reemRules.reemissionBoxProp(monetary).bytes
    val payToReemBytes = reemRules.payToReemission.bytes
    val genesis = ErgoState.genesisBoxes(chain)
    genesis.foreach { b =>
      val pb = b.propositionBytes
      val name = if (Arrays.equals(pb, emissionBytes)) "emission" else if (Arrays.equals(pb, foundationBytes)) "foundation" else "no_premine_proof"
      out.println(s"# genesis $name ${hex(b.id)} value=${b.value}")
    }
    val gen = sigma.crypto.CryptoConstants.dlogGroup.generator
    val genBytes = sigma.serialization.GroupElementSerializer.toBytes(gen)
    val rewardTplBytes = ErgoTreePredef.rewardOutputScript(monetary.minerRewardDelay, ProveDlog(gen)).bytes
    require(countSlice(rewardTplBytes, genBytes) == 1, "reward template: key slot not unique")
    val rewardTpl = Template(rewardTplBytes, indexOfSlice(rewardTplBytes, genBytes), 33)
    val enc = chain.addressEncoder
    val dummy = ErgoTreePredef.TrueProp(ErgoTree.ZeroHeader)
    val p2shAddr = Pay2SHAddress(dummy)(enc)
    val p2shTplBytes = p2shAddr.script.bytes
    val hash24 = p2shAddr.scriptHash.toArray
    require(hash24.length == 24 && countSlice(p2shTplBytes, hash24) == 1, "p2sh template: hash slot not unique")
    val p2shTpl = Template(p2shTplBytes, indexOfSlice(p2shTplBytes, hash24), 24)
    out.println(s"# emission ${hex(emissionBytes)}")
    out.println(s"# foundation ${hex(foundationBytes)}")
    out.println(s"# reemission ${hex(reemissionBytes)}")
    out.println(s"# pay_to_reemission ${hex(payToReemBytes)}")
    out.println(s"# reward_template ${hex(rewardTplBytes)} slot ${rewardTpl.slotFrom}")
    out.println(s"# p2sh_template ${hex(p2shTplBytes)} slot ${p2shTpl.slotFrom}")

    def classify(pb: Array[Byte]): (String, String) = {
      if (Arrays.equals(pb, emissionBytes)) ("protocol", "emission")
      else if (Arrays.equals(pb, foundationBytes)) ("protocol", "foundation")
      else if (Arrays.equals(pb, reemissionBytes)) ("protocol", "reemission")
      else if (Arrays.equals(pb, payToReemBytes)) ("protocol", "pay_to_reemission")
      else {
        val treeT = scala.util.Try(ErgoTreeSerializer.DefaultSerializer.deserializeErgoTree(pb))
        if (treeT.isFailure || treeT.get.root.isLeft) ("unparseable", "-")
        else if (pb.length == 36 && pb(0) == 0x00 && pb(1) == 0x08 && pb(2) == 0xcd.toByte) ("p2pk", "-")
        else if (rewardTpl.matches(pb)) ("mining_reward", "-")
        else if (p2shTpl.matches(pb)) ("p2sh", "-")
        else {
          val tree = treeT.get
          val prop = scala.util.Try(tree.toProposition(replaceConstants = true))
          if (prop.isFailure) ("unparseable", "-")
          else if (isBareDlog(prop.get)) ("p2pk_other", "-")
          else keyIndicator(prop.get).orElse(keyIndicator(tree.constants)) match {
            case Some(r) => ("p2s_with_key", r)
            case None => ("p2s_no_key", "-")
          }
        }
      }
    }

    // controls: the derived templates classify as themselves
    val ctl = Seq(
      "emission" -> classify(emissionBytes), "foundation" -> classify(foundationBytes),
      "reward(generator)" -> classify(rewardTplBytes),
      "p2pk(generator)" -> classify(Array[Byte](0x00, 0x08, 0xcd.toByte) ++ genBytes))
    ctl.foreach { case (n, c) => out.println(s"# control $n -> ${c._1}/${c._2}") }

    val pw = new PrintWriter(new File(args(1)), "UTF-8")
    var n = 0
    for (line <- Source.fromFile(args(0)).getLines() if line.nonEmpty) {
      val (cat, why) = scala.util.Try(classify(Base16.decode(line).get)).getOrElse(("unparseable", "-"))
      pw.println(s"$line\t$cat\t$why")
      n += 1
    }
    pw.close()
    out.println(s"# classified $n trees")
  }
}
}
