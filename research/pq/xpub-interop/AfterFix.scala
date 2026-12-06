// After the tachys fix (branch eip3-pubkey): is `tachys wallet pubkey`'s new output byte-identical to appkit's own EIP-3
// export, and does an appkit watcher fed it derive the wallet's addresses? Input: tachys-wallet-pubkey-eip3.hex, the
// exact hex line printed by a debug build of the branch for the BIP39 test mnemonic.
//   ROW index=i derived=<address> truth=<address> match=<bool>
import org.ergoplatform.appkit._
import org.ergoplatform.sdk.{JavaHelpers, SecretString}

object AfterFix {
  def main(a: Array[String]): Unit = {
    val words = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
    val net = NetworkType.MAINNET
    val master = JavaHelpers.seedToMasterKey(SecretString.create(words), SecretString.empty(), false)
    val eip3 = Bip32Serialization.serializeExtendedPublicKeyBip32(master, net)
    val actual = org.bouncycastle.util.encoders.Hex.decode(scala.io.Source.fromFile("tachys-wallet-pubkey-eip3.hex").mkString.trim)
    println(s"APPKIT ${org.bouncycastle.util.encoders.Hex.toHexString(eip3)}")
    println(s"TACHYS ${org.bouncycastle.util.encoders.Hex.toHexString(actual)}")
    println(s"CHECK byte-identical to appkit's EIP-3 export: ${java.util.Arrays.equals(actual, eip3)}")
    for (i <- 0 to 4) {
      val derived = Address.createEip3Address(i, net, Bip32Serialization.parseExtendedPublicKey(actual, net)).toString
      val truth = Address.createEip3Address(i, net, SecretString.create(words), SecretString.empty(), false).toString
      println(s"ROW index=$i derived=$derived truth=$truth match=${derived == truth}")
    }
  }
}
