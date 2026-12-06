// Does an appkit-based watcher derive the right EIP-3 addresses from tachys's `wallet pubkey` export?
// tachys (crates/tachys-cli/src/wallet/mod.rs, cmd_pubkey) serializes the node m/44'/429'/0' with depth byte 3.
// EIP-3 ("Export and import of public keys") specifies the node m/44'/429'/0'/0 with depth byte 4.
// Both serializations are built here from the BIP39 test mnemonic with appkit's own derivation, then parsed with
// appkit's Bip32Serialization.parseExtendedPublicKey and turned into addresses with Address.createEip3Address, the
// path a watcher takes; the truth is Address.createEip3Address(index, network, mnemonic, ...). The third key is the
// exact output of `tachys wallet pubkey` (debug build of main 5abe81b) for the same mnemonic, in tachys-wallet-pubkey.hex.
//   ROW key=<tachys-depth3|eip3-depth4> index=i derived=<address> truth=<address> match=<bool>
import org.ergoplatform.appkit._
import org.ergoplatform.sdk.wallet.secrets.{DerivationPath, ExtendedSecretKey}
import org.ergoplatform.sdk.{JavaHelpers, SecretString}
import java.security.MessageDigest

object Interop {
  def main(a: Array[String]): Unit = {
    val words = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
    val net = NetworkType.MAINNET
    val master = JavaHelpers.seedToMasterKey(SecretString.create(words), SecretString.empty(), false)
    def node(p: String) = master.derive(DerivationPath.fromEncoded(p).get).asInstanceOf[ExtendedSecretKey].publicKey
    def h160(b: Array[Byte]) = { val s = MessageDigest.getInstance("SHA-256").digest(b)
      val d = new org.bouncycastle.crypto.digests.RIPEMD160Digest
      d.update(s, 0, s.length); val o = new Array[Byte](20); d.doFinal(o, 0); o }
    // tachys's layout: version, depth 3, fingerprint of m/44'/429', child number 0, chain code, key of m/44'/429'/0'
    val parent = node("m/44'/429'/0'"); val grand = node("m/44'/429'")
    val tachys = Array(0x04, 0x88, 0xB2, 0x1E).map(_.toByte) ++ Array(3.toByte) ++ h160(grand.keyBytes).take(4) ++
      new Array[Byte](4) ++ parent.chainCode ++ parent.keyBytes
    val eip3 = Bip32Serialization.serializeExtendedPublicKeyBip32(master, net)
    println(s"KEY tachys-depth3 ${org.bouncycastle.util.encoders.Hex.toHexString(tachys).take(16)}… depth=${tachys(4)}")
    println(s"KEY eip3-depth4   ${org.bouncycastle.util.encoders.Hex.toHexString(eip3).take(16)}… depth=${eip3(4)}")
    val actual = org.bouncycastle.util.encoders.Hex.decode(scala.io.Source.fromFile("tachys-wallet-pubkey.hex").mkString.trim)
    println(s"CHECK tachys wallet pubkey output == rebuilt depth-3 bytes: ${java.util.Arrays.equals(actual, tachys)}")
    for ((name, bytes) <- Seq("tachys-wallet-pubkey" -> actual, "tachys-depth3" -> tachys, "eip3-depth4" -> eip3); i <- 0 to 2) {
      val xpk = Bip32Serialization.parseExtendedPublicKey(bytes, net)
      val derived = Address.createEip3Address(i, net, xpk).toString
      val truth = Address.createEip3Address(i, net, SecretString.create(words), SecretString.empty(), false).toString
      println(s"ROW key=$name index=$i derived=$derived truth=$truth match=${derived == truth}")
    }
  }
}
