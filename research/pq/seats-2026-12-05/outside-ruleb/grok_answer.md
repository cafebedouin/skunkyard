I'll read the six files you named and check the draft against them.

All six files opened. `PR_DESCRIPTION.md` and `THREAD.md` do not already state or answer this finding. The pull request is not open, and neither file mentions `expand`, section 2.4, or the test vector. `THREAD.md` is only “(none: the pull request is not opened yet)”. `PR_DESCRIPTION.md` is only “The draft below is the description of a pull request not yet opened; its diff is under extra/.” The draft asks no question. The EIP itself writes both definitions as one rule and does not note a conflict.

## Task A

**Section 2.4’s block formula is the counter-mode message.** CONFIRMED. `extra/DRAFT-EIP-RULE-B-KEY-DERIVATION.md` lines 65–70: each block is `HMAC-SHA512(key = leaf32, msg = ASCII(labelAscii) || 0x00 || uint32_be(ctr))`, then `out[0 .. lengthBytes - 1]`. This would not hold if `..` in that file were an exclusive range. It is inclusive elsewhere in the same file (`I_root[0..31]` is 32 bytes, lines 29–30), and for `lengthBytes = 48` the loop runs once with `ctr = 0`.

**The Scala `expand` is a single HMAC of the label, truncated, with no suffix, for `1 <= n <= 64`.** CONFIRMED. `extra/RuleBKeyDerivation.scala` lines 94–100: `hmacSha512(leaf, label.getBytes(UTF_8))`, then `Arrays.copyOf(out, n)`, and line 97 rejects `n` outside `1..64`. The class comment at line 18 says the same thing. There is no `0x00` and no counter. For the ASCII label `slh-dsa-sha2-128s`, UTF-8 and ASCII are the same bytes. This would not hold for a non-ASCII label if “the label” meant UTF-16 or Latin-1.

**Those two formulas differ, so a literal reading of section 2.4 and `RuleBKeyDerivation.expand` do not return the same 48 bytes.** CONFIRMED from the messages alone. The `ctr = 0` message is `label || 0x00 || uint32_be(0)`, which is not `label`. This would not hold only if HMAC-SHA512 collided on those two messages.

**A wallet written from the text would derive other keys from the same seed.** CONFIRMED only for material that passes through `expand`. It would not hold for the root, hardened children, or the 32-byte leaf. Section 2.1–2.3 matches the code: HMAC key `ergo-pq/v1` (EIP lines 27–30, Scala lines 31 and 60–67), data `0x00 || key || uint32_be(0x80000000 | i)` (EIP lines 39–43, Scala lines 71–81), path `429' / account' / scheme' / use' / index'` (EIP lines 49–59, Scala lines 85–91). It also would not hold for a wallet that copies `expand` or pastes the section 4 hex instead of the section 2.4 loop.

**The path `docs/DRAFT-EIP-RULE-B-KEY-DERIVATION.md`.** CANNOT CHECK BY READING. The text that was read is `extra/DRAFT-EIP-RULE-B-KEY-DERIVATION.md`. The EIP does name `src/main/scala/ergo/quantum/RuleBKeyDerivation.scala` at line 5, and the Scala file’s `expand` is at lines 94–100, as the draft says.

**The table’s first hex is the section 4 vector.** CONFIRMED as a quotation. EIP lines 102–103 give `expand(leaf(0, 2, 0, 0), "slh-dsa-sha2-128s", 48)` as `9b1a103a…a2a7d3e1` (96 hex chars, 48 bytes). The draft’s claim that this hex is what the code computes is CANNOT CHECK BY READING. Nothing here was executed.

**The table’s second hex is section 2.4 as written.** The script’s second call matches one-block section 2.4: `HMAC(leaf, label || 0x00 || uint32_be(0))[:48]`. CONFIRMED as a transcription of the formula. The printed value `0462c16a…95a4301` is CANNOT CHECK BY READING.

**The script derives `leaf(0, 2, 0, 0)` the way the spec and the code do.** CONFIRMED for the steps: domain string, 32/32 split, then hardened indices `429, 0, 2, 0, 0`. The seed’s prefix and suffix match EIP line 96 (`5eb00bbd…38e4`). The middle bytes are the usual BIP-39 vector for the mnemonic on EIP line 94, which the EIP does not print in full. This would not hold if the hidden middle differed from that BIP-39 vector.

**“The script below … also reproduces the other six §4 vectors.”** WRONG. `DRAFT.md` lines 33–44 only build that one leaf and two 48-byte HMACs. They do not compute `root.key`, `root.chainCode`, `leaf(0, 1, 0, 0)`, the scheme-1 commitment, or the scheme-3 root (EIP lines 97–105). The last two need `referenceWotsCommit` / `referenceSlot3ScheduleRoot` (Scala lines 118–157), which the script does not contain. This would not be wrong of some other harness. Of the script in the draft, it is wrong.

**Those values agree with the option-B vectors in forum topic 5385, which expand the same way as the code.** CANNOT CHECK BY READING. No forum text is in these files. EIP line 104 only equates the last 16 bytes of the section 4 string (`f8739c94ad3953a3f21d4760a2a7d3e1`) with a `PK.seed` prefix from post #1. That slice of the section 4 hex is correct. It does not state the forum’s `expand` algorithm.

**A later counter mode cannot keep the same first block as `HMAC(leaf, label)`.** CONFIRMED for any label whose current output is the bare HMAC (Scala line 98 versus EIP line 69). It would not hold for a new label that has never been expanded that way: counter mode on a fresh label has no old output to preserve. Changing section 2.4 to match the code, and keeping the section 4 string, would not be the right direction if shipped wallets implemented the loop and the section 4 hex is actually the counter-mode digest. That equality was not recomputed here.

## Task B

The draft does not mention these. Three are should-fix; one is a nit.

- **Should-fix.** `extra/DRAFT-EIP-RULE-B-KEY-DERIVATION.md` line 139. `highWaterLeafIndex` is defined as the next unused leaf, but the only MUST-stop test is `on-chain counter < highWaterLeafIndex` (or a pending signature this process already knows about). A restored descriptor whose watermark is behind the chain fails that test, and the natural next step is `max(local, on-chain)`, which the same paragraph forbids without saying what to do instead. One-time leaves can be signed twice after a stale restore or a second device.
- **Should-fix.** EIP lines 115 and 138. Import says to Blake2b256 `verifierAstBytesHex` and to “reconstruct the 64 B stub,” but it never says to hex-decode, never gives the stub’s byte layout, and never requires the stub to embed that AST hash and `verifierVarId`. The two equalities are independent. The HMAC on the JSON is optional, so a swapped descriptor can carry a different contract that still satisfies both checks.
- **Should-fix.** EIP lines 16, 81–88, and 99–105, against Scala lines 118–157. Two of the pinned vectors (scheme-1 `vault0` commitment and the scheme-3 schedule root) have no byte-level algorithm in the EIP. Chain count 67, the `Blake2b256` chaining, the per-leaf prefix, and the Merkle pairing exist only in the Scala helpers, so a non-Scala wallet cannot recompute the vectors the EIP tells it to pin.
- **Nit.** EIP line 36, Scala lines 71–76. Hardening is specified as `0x80000000 | i` with `i >= 0` and no `i < 2^31`. Index `2^31` collides with index 0. Scala `Int` cannot express that index; a Python port of the text can.

`bip39Seed` (Scala lines 47–54) is a real portability risk on SunJCE: `PBEKeySpec` has historically turned the password into bytes with the low 7 or 8 bits of each `char`, not UTF-8, so a Japanese mnemonic or a non-ASCII passphrase will not match BIP-39. The ASCII “abandon … about” vector still matches. It would not be a defect on a provider that UTF-8-encodes PBKDF2 passwords. The derivation that the vectors actually pin starts from a supplied 64-byte seed (`deriveRoot`, line 61).

## Task C

- The useful part is the HMAC message: section 2.4 appends `0x00 || uint32_be(ctr)`, `RuleBKeyDerivation.expand` hashes the label alone, and the section 4 48-byte string is the value you have to keep.
- Rewriting section 2.4 as one HMAC truncated to `L` in `1..64`, and leaving the code and the vector alone, is the right edit. Replacing the loop with a counter mode would change every `"slh-dsa-sha2-128s"` seed. Keep the “new label or new rule version” sentence so a 96-byte set (FIPS 205 `n = 32`) is not forced into this function.
- Noise: “this script also reproduces the other six section 4 vectors.” It does not. The forum 5385 option-B sentence, with no quoted vector, does not show the mismatch.
- Overstated: “other keys from the same seed.” Sections 2.1–2.3 and the Scala leaf path agree. Only `expand` diverges. “Likely bug” is the right weight for that function.
- The recommendation is already small enough. One tightening: say that a brand-new label may still define counter mode. The first-block break applies to labels already expanded as a bare HMAC.
- The change that would help most: open with “sections 2.1–2.3 match the code; section 2.4’s message does not,” then give the replacement pseudocode in the EIP’s inclusive notation (`[0..L-1]`), and delete the six-vector claim.
