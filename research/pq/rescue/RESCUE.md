# The seed-knowledge rescue and the grace window (SK-130, SK-131)

Written 2026-12-05. SK-130 asked for the statement a deadline rule's rescue rests on, and a first cost bound for
checking one hardened BIP32 step in script; SK-131 for the post-flag throughput that sizes the grace window, and for
the rule to count from the flag. a-shannon's break-glass draft (`0c6114e`) now proposes concrete lanes, so this note
answers both against it. Labels as in `../threat-model/THREAT-MODEL.md`.

## SK-130: what the rescue has to prove

**What an attacker can compute.** BIP32 gives two edges. A *hardened* child is `HMAC-SHA512(c_parent, 0x00 ‖ k_parent
‖ i)`; a *non-hardened* child is `k_child = k_parent + IL`, `IL ‖ c_child = HMAC-SHA512(c_parent, P_parent ‖ i)`
(READ, BIP32). A quantum attacker recovers `k` from any published `P`. So the attacker can compute the full node
`(k, c)` of **any node whose chain code has left the device**, and every node below it.

**The statement.** For a box under key `P`, the owner reveals a node `(k, c)` and a derivation path, and the verifier
recomputes `P` along the path. A forger who does not know the true `(k, c)` must find a node whose HMAC-driven descent
lands on `P`; each trial is a fresh HMAC output, so this is a 2²⁵⁶ search (ARGUED, random-oracle model; hardened or
not makes no difference *below* the revealed node). So the rescue is sound **iff the revealed node's chain code was
never public**. Executed in `reveal_rule.py` (standard library; BIP32 checked against the depth-4 xpub vector;
output `reveal_rule.out`): honest reveals verify at depths 2, 3 and 4; with a simulated Shor oracle, an attacker who
saw a depth-3 or depth-4 extended public key produces a reveal that verifies at that depth and below (they recover the
true node); fresh nodes never land on the box key (4,000 trials, which only illustrates the 2⁻²⁵⁶ argument). That
gives the rule:

> Reveal the deepest node whose chain code has never left the device, after committing to it and to the destinations.

| wallet | what has left the device (READ, `skunks/pqwallet/XPUB-DEPTH-SURVEY.md`) | deepest safe node | blast radius of the reveal |
|---|---|---|---|
| Ledger with a host wallet (Nautilus, Satergo, SAFEW) | depth-3 `m/44'/429'/a'` (key and chain code) | depth 2, `m/44'/429'` | every account of the seed |
| mnemonic wallets that store or show depth 4 (Nautilus, Satergo, mobile, Minotaur) | depth-4 `m/44'/429'/a'/0` | depth 3, `m/44'/429'/a'` | one account |
| tachys after `wallet pubkey` (exports `m/44'/429'/0'`, `crates/tachys-cli/src/wallet/mod.rs` `cmd_pubkey`) | depth 3 | depth 2 | every account |
| tachys that never ran `wallet pubkey` | nothing (addresses only) | depth 4, `m/44'/429'/0'/0` | account 0's receive chain |
| a wallet that has exported a master xpub | the master | none above it: only a ZK proof of the seed (L3) or a pre-flag enrollment (L1) | — |
| pre-EIP-3 derivations | per path; not surveyed here | open | open |

a-shannon's L2 reveals depth 2 for everyone. That is the safe choice when the wallet cannot prove its export history,
and it is minimal for Ledger users. For a wallet that can show it never exported depth 3, a depth-3 reveal exposes one
account instead of all. Either way, **the reveal makes the subtree classically known**, which is finding F2 of the
threat matrix: the rule must stop every other lane from spending that subtree once a valid commit exists.

**Commit before reveal.** The commit must bind the revealed node and the destinations, and must mature before the
reveal (L2 has 20 blocks). Precedence between two commits for one seed is not specified in the draft; an attacker
cannot open a commit for a node they cannot compute, so this matters only for nodes whose chain code leaked, which the
table above already excludes.

**Can the check run in script?** Not natively: a BIP32 step (hardened or not) is HMAC-SHA512, and ErgoScript has
only `blake2b256` and `sha256` (READ, `research/policy/evidence/ergo-capabilities.md` §3, from sigma-state
`trees.scala`). So the check is either a node rule (what L2 proposes: "existing HMAC-SHA512 and secp256k1 primitives
already in the Ergo node"), a SHA-512 opcode, or SHA-512 written in script from 64-bit `Long` operations.

**The third, MEASURED** (`sha512/`, sigma-state 6.0.7, tree version 3, `fullReduction` cost in block units; each run
compares the script's digest with java's SHA-512 of the same message and returns `true`):

- ErgoScript's `Long +` is overflow-checked (it throws), while shifts and bitwise operations are not and `shiftRight` is
  arithmetic (`Probe.scala`), so addition mod 2⁶⁴ is done in 32-bit halves.
- **First version, 494,228 a compression** (`sha512-cost.out`; exactly linear over 1, 2 and 3 blocks). The split
  (`sha512-split.out`) puts the 80 rounds at 15,911 and almost all the rest in the message schedule, built by
  `append` onto a growing collection.
- **Schedule as a 16-word sliding window in the round state: 22,111 a compression** (`sha512-windowed.out`; linear,
  22,111 then 22,110; tree 1,621 bytes, under the 4,096-byte proposition limit).
- So **one HMAC-SHA512, which is one BIP32 step, costs at least 88,444** (4 compressions; packing bytes into words and
  the script's fixed overhead are excluded). My estimate before measuring (20,000–50,000) was low by about 2×.

What that means for a rescue checked in script: the per-seed hardened steps are paid once, and each box pays one more
HMAC (its index) plus a scalar multiplication. That is **~90,000 a box, about half an SLH-DSA-SHA2-128s verification
(188,247)**, or ~86 boxes a full block. It is feasible, which matters if the rule is written as "the node runs a
proof script the spender supplies". It is ~30× dearer than the same check as a node rule, though, so the deadline
rule should check derivation natively.

**Per-box cost of the node rule.** Per seed: one HMAC per hardened level. Per box: one HMAC, one scalar
multiplication and one point addition per non-hardened level, which is about the cost of the Schnorr check the box
already carries. So L2's marginal cost is about one extra P2PK input check per box (ARGUED).

## SK-131: how long the grace window must be

**Counts from the flag, never from box age.** A storage-rent claim recreates a box as a new box at the claim's
height (READ, `EIP-GROUNDWORK.md` "Legacy coins"), so both `creationHeight` and inclusion height are reset by any
miner who collects rent. A deadline read from box age can be pushed back forever by rent claims; a deadline counted
from the voted flag height cannot. The draft's L1 maturity and L4 periods read the inclusion height of the
*enrollment* and of the *input*; the first is fine, and the second is reset by every drip, which is what L4 intends.

**Throughput by rescue shape** (block cost limit 8,001,091, block size 1,271,009; READ, explorer `/info` 2026-12-05;
per-input costs MEASURED in `q2/RESULT.md` and `skunks/policy/6-rekey/SCHEME-SIZING.md`). Marginal cost of one more
input in a batched transaction:

| rescue shape | marginal cost an input | inputs a full block | binding |
|---|---|---|---|
| L1 / L2 / L4: the old Schnorr proof plus a node-rule check (`inputCost` 2,407 + `proveDlog` ~403 + rule ≈ 0–2,810) | 2,810–5,620 | ~2,850 down to ~1,420 | cost |
| L3: Schnorr plus one ZK proof a transaction (a script-level STARK verifier costs a few hundred thousand, paid once a transaction) | 2,810 + the proof amortized | ~2,750 at one transaction a block | cost |
| a PQ signature on every old box, WOTS+ (39,077 + 2,407) | 41,484 | ~192 | cost |
| a PQ signature on every old box, SLH-DSA-128s (~188,000 + 2,407) | ~190,400 | ~42 | cost |

Blocks to move the exposed P2PK set at a given share of block space (3,028,249 P2PK boxes at 1,931,740; 951,888
boxes hold 99 % of P2PK ERG; census):

| rescue shape | inputs a full block | binding | all boxes, 100 % | 50 % | 10 % | 99 % of value, 10 % |
|---|---|---|---|---|---|---|
| node-rule rescue (L1/L2/L4), check free | 2,842 | cost | 1,066 blocks (1.5 d) | 2,131 blocks (3.0 d) | 10,655 blocks (14.8 d) | 3,349 blocks (4.7 d) |
| node-rule rescue, check = one more Schnorr | 1,421 | cost | 2,131 blocks (3.0 d) | 4,262 blocks (5.9 d) | 21,311 blocks (29.6 d) | 6,699 blocks (9.3 d) |
| rescue checked in script (one HMAC-SHA512 + exp a box) | 87 | cost | 34,807 blocks (48.3 d) | 69,615 blocks (96.7 d) | 348,075 blocks (483.4 d) | 109,412 blocks (152.0 d) |
| a PQ signature on every box: WOTS+ n32 w16 | 165 | cost | 18,353 blocks (25.5 d) | 36,706 blocks (51.0 d) | 183,530 blocks (254.9 d) | 57,690 blocks (80.1 d) |
| a PQ signature on every box: SLH-DSA-SHA2-128s | 41 | cost | 73,860 blocks (102.6 d) | 147,719 blocks (205.2 d) | 738,597 blocks (1,025.8 d) | 232,168 blocks (322.5 d) |

(`throughput.py`, output `throughput.out`. One transaction a block; the per-transaction 13,003 paid once. The
node-rule rows bracket an unmeasured check cost between free and one more Schnorr-sized check.)

**What this says.** The rescue shape, not the scheme, decides the grace window. A node-rule rescue (L1, L2, L4)
moves the whole P2PK set in 1.5 to 3 days of full blocks (2 to 4 weeks at a tenth of block space), so the grace window
is set by owners' attention, not by capacity. A post-quantum signature on every old box takes 25 days of full blocks
(WOTS+) to 103 days (SLH-DSA), and 8 months to 2.8 years at a tenth of block space. So "every old box re-signs with a
PQ key" does not work as the deadline design, and the native verifier (D2) matters for that shape only. Checking the
derivation in script (87 inputs a block) is in between: 48 days full, 16 months at a tenth. Dust changes little:
99 % of P2PK value needs 951,888 of the 3,028,249 boxes.

## Open, in order

1. Measure the in-script hardened step (SHA-512 in `Long` arithmetic) to replace the estimate above.
2. Survey pre-EIP-3 derivation paths (the node wallet's `usePreEip3Derivation`, `usePre1627KeyDerivation`) for
   their deepest never-exported node.
3. Put F1–F3 into test vectors for any consensus PR of the deadline rule.
