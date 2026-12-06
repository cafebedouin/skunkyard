# Which extended public key should a wallet export? tachys's depth-3 key against EIP-3 and two importers (2026-12-05)

**Verdict:** export the EIP-3 node `m/44'/429'/0'/0` (depth 4). tachys's `wallet pubkey` exports `m/44'/429'/0'`
(depth 3). That departs from EIP-3, and an appkit-based watcher fed it shows other addresses (executed).

## Evidence

- **The standard (READ).** EIP-3, "Export and import of public keys": "the derived key on path m / 44' / 429' / 0' / 0
  needs to be used for export and import", serialized with depth byte 4 and child number 0, preferably hex-encoded
  "to not confuse Ergo xpubkeys with Bitcoin xpubkeys". EIP-3 also uses only change = 0, so the depth-4 node already
  reaches every EIP-3 address of the account.
- **appkit (EXECUTED, `Interop.scala`, appkit 6.0.1 with sigma-state 6.0.6; output `interop.out`).**
  - The exact output of `tachys wallet pubkey` (`tachys-wallet-pubkey.hex`, test mnemonic, a debug build of tachys
    main `5abe81b`) is byte-identical to a rebuild of tachys's layout from the code.
  - Through `Bip32Serialization.parseExtendedPublicKey` and `Address.createEip3Address`, the path a watcher takes,
    it gives **0 of 3** correct addresses: `9iLAtc…` where the true first address is `9fv2n4…`.
  - appkit's own EIP-3 export gives **3 of 3**.
  - The cause, read: appkit's parser ignores the depth byte and assigns the path `m/44'/429'/0'/0`, so it derives
    `m/44'/429'/0'/i` from a depth-3 key.
- **Nautilus (READ, `nautls/nautilus-wallet` at `8c65c2ed7a`).**
  - Import: `HdKey.fromPublicKey` → `ErgoHDKey.fromExtendedKey(key)`, then `deriveChild(index)` on that key directly,
    so it also treats an imported key as the change node.
  - Export: `mountExtendedPublicKey` writes `0488b21e` + `00` (depth 0) + zero fingerprint + zero child + the change
    node's chain code and key. So Nautilus exports the depth-4 node, with the depth byte left at 0.
  - Import EXECUTED (`nautilus/run.sh`: its `hdKey.ts` at `8c65c2e` with its pinned `@fleet-sdk/wallet` 0.12.0, output
    `nautilus/probe.out`): tachys's depth-3 key, hex or base58, is accepted without a warning and gives **0 of 3**
    correct addresses (the same `9iLAtc…` as appkit); the depth-4 key gives 3 of 3. Nautilus follows EIP-3 here (the
    key is the change node); it does not read the depth byte, so it cannot tell a depth-3 key from a depth-4 one.
- **Post-quantum (from `../rescue/`).** Once secp256k1 falls, an exported key exposes every key below it. EIP-3 uses
  only change 0, so the depth-3 and depth-4 nodes expose the same addresses of account 0. The difference is the rescue:
  - after a depth-4 export, the depth-3 chain code stays secret, so a rescue can reveal depth 3 (one account);
  - after a depth-3 export, it must reveal depth 2 (every account of the seed).

## Options

| option | EIP-3 | appkit / Nautilus watchers | post-quantum rescue | cost |
|---|---|---|---|---|
| keep depth 3 | no | wrong addresses (executed for appkit) | reveal depth 2 (all accounts) | none |
| **export depth 4, hex first (as EIP-3 says), base58 kept as a second field** | yes | right addresses (executed for appkit) | reveal depth 3 (one account) | small code change; a tachys depth-3 key someone already imported shows wrong addresses anyway |
| export no extended key; watchers take an address list | n/a | works with any watcher that takes addresses | nothing extra exposed | watchers cannot discover new addresses |
| depth 4 by default, depth 3 behind a flag | default yes | default right | as row 2 | a flag no known consumer needs |

**Recommended:** row 2, plus three things. First, one line where the key is shown, saying it reveals every address
(a privacy cost now) and, after a quantum break, every key. Second, a record in the wallet file that it was shown, so
the wallet later knows its safe rescue depth. Third, tachys's own `watch` stays address-based, which is already the
most conservative path. No consumer that needs depth 3 was found. Bitcoin's BIP-44 habit of exporting the account node
does not carry over, because EIP-3 drops the change chain and names depth 4.

## After the fix (tachys branch `eip3-pubkey`, 2026-12-05)

`tachys wallet pubkey` now exports `m/44'/429'/0'/0` with depth byte 4, adds `path` and `recorded` to its answer, says
in one line what the key reveals, and appends each showing to `pubkey-shown` beside the wallet. EXECUTED:
- `AfterFix.scala` (`afterfix.out`): the new hex is **byte-identical** to appkit 6.0.1's
  `serializeExtendedPublicKeyBip32` for the test phrase, and an appkit watcher fed it derives 5 of 5 addresses right.
- `nautilus/probe.out`: Nautilus's import gives 3 of 3, hex or base58.
- tachys test `the_public_key_is_the_one_eip3_names_and_its_showing_is_recorded` pins the appkit bytes; it fails on
  main (depth-3 hex) and passes on the branch.

Nautilus is not at fault: it does what EIP-3 says. A guard there (refuse an imported key whose depth byte is 1–3,
the account node a generic BIP44 tool labels "account extended public key") would catch the same mistake from any
exporter; its own export writes depth 0, so a guard cannot require 4. Nautilus's AGENTS.md and AI_POLICY.md forbid
AI-written issues and PR descriptions and agent-submitted contributions, so nothing was posted there.
