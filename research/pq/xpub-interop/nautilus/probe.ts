// Nautilus's read-only import path, run with its own HdKey (src/chains/ergo/hdKey.ts at 8c65c2e, verbatim but for
// the NETWORK import) and its pinned @fleet-sdk/wallet 0.12.0: putWallet -> HdKey.fromPublicKey(string) -> deriveAddresses.
import HdKey from "./hdKey.ts";
import { base58check, hex } from "@fleet-sdk/crypto";
const words = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about";
const truth = (await HdKey.fromMnemonic(words)).deriveAddresses(3).map(a => a.script);
console.log("TRUTH standard wallet from the phrase:", truth.join(" "));
const keys: [string, string][] = [
  ["tachys-old depth-3 hex", "0488b21e030f7decbc000000004abe9b355bca8a4431d49fd127a8d5277adead7526749391da303b2638605dcb023ad1378228d09d966e00c8cd5e338030617f078430c5fec0703e1ca9a83d909e"],
  ["tachys-new depth-4 hex", "0488b21e04ec8e3879000000008239d289f09dde1c20c2d2d1b5b2eeae86c671e3118a485d96994f92f8423bf003f60ea0587c50f1c01de17680decdb8024bd80c0a2e77c7c938dce22d2c14ecd2"],
];
for (const [n, h] of [...keys]) keys.push([n.replace("hex", "base58"), base58check.encode(hex.decode(h))]);
for (const [name, k] of keys) {
  let got: string[];
  try { got = HdKey.fromPublicKey(k).deriveAddresses(3).map(a => a.script); }
  catch (e) { console.log("ROW", name, "REJECTED", String(e)); continue; }
  const ok = got.filter((a, i) => a === truth[i]).length;
  console.log("ROW", name, "depth", hex.decode(k.length === 156 ? k : hex.encode(base58check.decode(k)))[4], ok + "/3 right", got[0]);
}
