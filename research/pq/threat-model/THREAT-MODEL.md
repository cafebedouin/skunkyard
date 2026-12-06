# Post-quantum threat matrix for Ergo: attackers × exposures × defences

Frame frozen in `PREREGISTRATION.md` (commit `34adc83`) before any cell was scored. Labels: **MEASURED** (run in this
repo, file cited), **READ** (a primary text or source line, cited), **ARGUED** (a derivation written out here; for a
draft specification, "fails" stays ARGUED until a contract or a node run shows it). Values at stake come from the
census at height 1,931,740 (`../census-2026/RESULT.md`) unless marked otherwise.

## Attackers

| | attacker | what it can do | timing (LIFECYCLE §2) |
|---|---|---|---|
| A0 | classical only | today's world; every secret that is *published* is usable by anyone | now |
| A1 | public, slow CRQC | recovers a secp256k1 key from its public key in days to weeks (IonQ-style estimate, ~26 days an attempt) | planning date z ≈ 2032 [GUESS] |
| A2 | public, fast CRQC | the same in minutes (Google 2026 estimate: ~18–23 min per key), comparable to a few 2-minute blocks | after A1, or instead of it |
| A3 | covert CRQC | A1 or A2, unannounced; chooses targets, avoids canaries, may act years before anyone votes | GRI respondents: covert work could move the date by two years or more |
| H | cryptanalysis of a hash or proof assumption | erodes margins; does not break secp256k1 | per assumption (LIFECYCLE §2, "analysis getting better") |

## Exposures and what is at stake

| | exposure | at stake (height 1,931,740) | source |
|---|---|---|---|
| E1 | plain P2PK at rest: the address *is* the key | **77,810,268.6 ERG** in 3,028,249 boxes under 145,090 keys (93.02 % of non-protocol ERG) | census |
| E2 | keys inside contracts (mining-reward locks, multisig guards, keys built from registers; and keyless contracts that trust a keyed oracle) | 2,822,142.0 ERG in other keyed scripts (one template, 2.41 M ERG in 2,846 boxes) + 179,000.5 ERG in mining-reward locks; the SigmaUSD bank's 1,581,040.4 ERG depends on a keyed oracle | census; bank and oracle lines |
| E3 | discrete-log privacy already on chain (mixer half-boxes, DH tuples, rings) | 2,487.6 ERG (DH-tuple scripts) value; the linkage is past Mosca's line whatever the value (LIFECYCLE §3) | census `prove_dh_tuple` |
| E4 | keys hidden by a hash and revealed when spent (P2SH, a key committed by hash) | 0.109 ERG (2 P2SH boxes) | census `p2sh` |
| E5 | hash-based vaults in script (WOTS+, SLH-DSA, schedules) | testnet only so far (ours); a-shannon reports mainnet PoC boxes | `skunks/pqwallet/testnet/` |
| E6 | seeds and derivation | every wallet's whole history, not one box | `skunks/pqwallet/XPUB-DEPTH-SURVEY.md` |
| E7 | chain integrity (ids, roots, headers) and PoW | not a value question | LIFECYCLE §4 |
| E8 | exchanges and custodians (omnibus P2PK; HSMs) | 9.28 M ERG under the top three keys (5.32 M in 22 boxes, 2.47 M in 1,835, 1.49 M in 227) | census top keys; owner labels are not checked here |

## The matrix

Each cell: what fails or holds under the attacker, then each defence that applies. D0 nothing; D1 opt-in vault (zero
fork); D2 native verifier (soft fork, cost only); D3 deadline restriction with a-shannon's rescue lanes L1–L4; D4
triggers.

### E1 plain P2PK at rest

- **A0.** Safe. *But D3-L2 creates an A0 exposure of its own; see finding F2.*
- **A1/A2.** Every E1 key is readable from the chain today (Q1: the 33-byte key is the address content; MEASURED,
  `q1/RESULT.md`). D0 fails: theft at the attacker's pace. **D1 holds for owners who move** (ours: the vault end to
  end on public testnet, a forged migration refused by the node; MEASURED, `skunks/pqwallet/testnet/RESULT-testnet.md`).
  The rent census bounds who moves: 41 % of P2PK ERG moved within a year and 65 % within two, and 10.44 % sat 3–4 years
  at 1,902,073 (MEASURED, `rent/RESULT.md`). **D2 changes nothing here**: it makes a PQ spend cheaper, and it protects
  no coin that does not move. **D3** is the only defence for coins that do not move; its lanes are scored in F1–F4.
- **A3.** D1 holds for coins moved before the machine exists (unknowable date). D3 holds only if the flag is set before
  the covert machine is used, which a trigger cannot detect (F4). The lanes that depend on pre-flag commitments (L1)
  inherit the covert attacker's head start (F3).

### E2 keys in contracts

- **A1/A2.** Mining-reward locks expose the miner's key for 720 blocks (READ, `ErgoTreePredef.rewardOutputScript`);
  the value is small and transient (179,000.5 ERG in 27,205 boxes). Multisig guards and operator keys are E1 with more steps: a
  6-of-10 guard needs 6 keys recovered. The larger exposure is indirect: **keyless contracts whose state is driven by
  keyed inputs** (an oracle pool's data points are signed with DL keys; a bank trusts the oracle). Recovering the
  oracle operators' keys lets an attacker post prices, so the bank's reserve (1,581,040.4 ERG) is at stake without its own
  script holding a key. ARGUED; the oracle pool's key threshold is not checked here.
- **Defences.** D1 does not apply (a contract cannot opt in after deployment unless it has an upgrade branch;
  LIFECYCLE §3). D3 as drafted restricts `0008cd` P2PK inputs only, so **E2 is outside a-shannon's break-glass rule**
  (READ, draft §3: "a legacy P2PK input `inBox` whose `propositionBytes` match `0008cd<33B>`"). Open: no draft covers
  E2.

### E3 discrete-log privacy

- **All quantum columns.** Past the line: recorded linkage is recoverable later; no defence applies after the fact
  (LIFECYCLE §3). Mixer half-boxes are also *spendable* by whoever recovers the DH secret, so the unspent value
  (2,487.6 ERG (DH-tuple scripts)) is E1-like as well. D3's P2PK-only scope leaves it out.

### E4 keys revealed at spend

- **A1.** Holds: the key is visible only from broadcast to confirmation, minutes against days.
- **A2.** At ~18–23 minutes per key against a 2-minute target block interval, a spend that confirms in its first block
  is out of reach, and one that waits ten blocks in a congested mempool is not. ARGUED from the published estimate
  (SECONDARY, LIFECYCLE §2); the margin shrinks as estimates fall (×10 per ~5 years, same source). Value 0.109 ERG (2 P2SH boxes).

### E5 hash-based vaults in script

- **Shor columns.** Holds by construction: no DL key on the spend path (MEASURED: forged migration and forward-to-key
  refused by the node on testnet).
- **What fails instead is composition and state, in every column including A0.** One-time-key reuse (a WOTS+ key that
  signs two digests leaks forgery material): guarded in the signer (`UsedStore`), and a third party can force a second
  signature by racing dust into the vault (seat C5, MEASURED and answered by the forward; residual griefing;
  `skunks/pqwallet/RESULT.md` "The forced-reuse finding"). Message binding and multi-input satisfaction are the bug
  class here; a native verifier (D2) removes neither.
- **H.** WOTS+ at n = 32 over blake2b256 is Category 1; seed-derived keys want Category 3, which ErgoScript cannot
  express without a wide hash (LIFECYCLE §4: "the cheapest fork with the most reach").

### E6 seeds and derivation

- **A1/A2.** The Ledger app exports depth-3 `m/44'/429'/account'` to its hosts (Nautilus, Satergo, SAFEW; READ,
  `XPUB-DEPTH-SURVEY.md`). Shor on that one public key yields the account private key and every address under it,
  used or not (MEASURED downward half: `scripts/xpub_depth3_reach.py`). So for Ledger-host wallets, **an address that
  never received a coin is still exposed** once the xpub has left the device. Rule B keys are not reached (no public
  key exists in their tree; vectors agree with a-shannon's draft, `../rule-b-crosscheck/RESULT.md`).
- **D3-L2 depends on this row:** its security rests on the hardened edge above `account'`; correct as far as it goes
  (READ, BIP32), but see F2 for what the reveal does.

### E7 chain integrity and PoW

- Holds in every column at today's parameters (LIFECYCLE §4: 256-bit hashes; Grover on PoW is quadratic and the
  difficulty adjusts). Not scored further.

### E8 exchanges and custodians

- Omnibus P2PK keys are E1 at the largest scale (9.28 M ERG under the top three keys (5.32 M in 22 boxes, 2.47 M in 1,835, 1.49 M in 227)). They move funds daily, so D1 (migrating their hot and cold
  wallets) is technically the easiest of all rows and organisationally the hardest (HSM firmware). D3-L1 (enrollment)
  is the lane a-shannon's draft reserves for them; F3 applies.

## Findings against the break-glass draft (a-shannon/ergo-quantum-vault `0c6114e`, `DRAFT-EIP-LAYER1-DORMANT-BREAKGLASS.md`)

F1 is EXECUTED on the predicate the draft states. F2–F4 are ARGUED from the draft's text, because the rule exists
only as text. Each finding names the narrowest change that removes it.

- **F1. L4's change rule can be satisfied once for many inputs (double satisfaction). EXECUTED.** The draft: any
  legacy input may spend at most `D_max` per period provided `OUTPUTS(0).propositionBytes == inBox.propositionBytes`
  and `OUTPUTS(0).value >= inBox.value - D_max - feeCap` (§3, Lane 4). Every input checks the *same* `OUTPUTS(0)`.
  `lane4/Lane4.scala` writes that predicate as each input's guard (sigma-state 6.0.7) and evaluates it per input.
  Output in `lane4/lane4.out`:
  - Controls, as the draft intends: one 1,000-ERG box dripping exactly `D_max` = 10 ERG is accepted, and one nanoERG
    more is refused.
  - Two boxes and one change output of V − D_max: both inputs are accepted while the other output takes 1,010 ERG.
  - Ten boxes and one change output: all ten are accepted while the other output takes 9,010 ERG.

  - Boxes of 30,000, 12,000, 5,000 and 1,000 ERG with one change output covering only the largest: all four are
    accepted while the other output takes 18,100 ERG.

  With *n* boxes under one key, the drip lets out (n − 1)·V + D_max at once, and with unequal boxes everything but
  roughly the largest box minus its drip. The draft's own census makes this the case
  that matters: it argues L4 for a key spread over ~1,835 boxes, which this rule would let a key-holder empty in one
  transaction. **Narrowest fix:** bind input *i* to output *i*. Run as the counter-control: the one-change attack is
  refused for every input after the first, and two boxes each with its own change output still drip. Where an index
  binding is awkward, the alternative is a per-key sum: the change outputs to a key must total at least its inputs
  minus *k*·D_max. This is the same class the vault seat rounds kept finding, and it should have its own test vector
  in any consensus PR.
- **F2. L2's reveal is a classical (A0) exposure of every 429' key the wallet has.** Revealing `(k_429, c_429)` lets
  anyone derive every EIP-3 private key of that seed *classically*. After activation the other lanes still accept an
  ordinary Schnorr proof (L4: "any legacy P2PK input … NOT using Lanes 1-3"). So (a) while the reveal transaction is
  in the mempool, any observer can sign a conflicting L4 drip on one of the committed boxes; the box moves, its
  `boxId` leaves the committed Merkle root, the sweep fails, and the owner must commit again and wait `N_reveal` with
  the keys public; and (b) any box the batch missed, and any coin paid to an old address later, can be dripped by
  anyone forever, and with F1 emptied. The draft names "one-shot" and linkability; it does not name that the reveal
  makes the keys classical. **Narrowest fix:** after a valid L2 commit, no other lane may spend any box under that
  seed's 429' keys (the commit marks them), or L2 inputs are exempt from L4 only through the committed sweep.
- **F3. L1's enrollment precedence is unspecified, and a covert attacker enrolls first.** Enrollment binds
  `(legacyPkHash, admittedPqDestScriptHash)`, "signed by `legacyPk`", maturity `M_enroll` before `H_act`. The draft
  guards against an attacker who breaks a key *right before* activation; it does not say which enrollment wins when a
  key has two, and a covert attacker (A3) can enroll years earlier. **Narrowest fix:** first matured enrollment per
  key wins, and enrollment opens now, so an owner's early enrollment beats a later covert one; state that L1 offers no
  protection against an attacker who was active before the owner enrolled.
- **F4. Triggers.** The NUMS canary (D4) detects only an attacker who chooses to spend it, so it is blind to A3 by
  construction; the draft lists it as optional evidence beside a vote, which is the right weight. A date-set flag is
  the only trigger that does not depend on the attacker's choices.
- **F6. L4's change box falls outside the rule (READ; raised in the outside seat round, verified against draft lines
  38 and 70-73).** The lanes apply to legacy inputs "whose canonical inclusion height is `< H_act`"; a drip's change is
  a new box included at or after `H_act`, so its next spend needs only the ordinary signature, and any box empties in
  two transactions. Blocking for L4 as written, and it makes F1 secondary. **Narrowest fix:** two heights, with scope
  inherited from the original legacy box and the drip clock from the change box's own inclusion. A single inherited
  height would let the same box drip every block. Not executable as a script model: the gate reads inclusion height,
  which scripts cannot see. Drafted as `ISSUE-DRAFT-F1b.md`.
- **F7. Tokens alias like ERG (READ).** "All tokens on `inBox` … are preserved on `OUTPUTS(0)`" (line 73) is satisfied
  by one bundle for every input; the index binding of F1 covers it.
- **F5 (consistency).** L4's parameters differ between the draft (`min(max(10, 1 %), 100)` ERG) and the census report
  (`min(1,000, max(50, 1 %))`); one should be marked superseded.

What the draft gets right, for balance: it scopes to E1, the largest cell; it ships the rule dormant so the voting
latency, not the soft-fork cycle, is what remains at activation; it refuses a zkVM as the primary gate; and L2's
hardened-edge argument is sound as far as the edge goes.

## Verdict on the preregistered claim

**The claim holds, in the form preregistered.** At least one proposed defence fails against something its own text
does not consider, and the failures are not confined to trade-offs the draft names:

- (a) Fails against an attacker or a case the text does not consider. **F6**: L4's change box falls out of scope, so
  any box empties in two transactions (read, two seats verified). **F1**: one change output satisfies every input
  (executed). **F2**: L2's reveal makes every 429' key classical (argued). **F3**: L1's precedence is unspecified, and
  a covert attacker enrolls first (argued).
- (b) Solves a small cell and leaves a large one open. D2, the native verifier, changes cost for coins that move. It
  does nothing for E1 (93 % of the stake), E2, E3 or E8. D3, as drafted, scopes to `0008cd` P2PK only, which leaves
  E2's 3.0 M ERG and the oracle-dependent bank outside.

Two counterweights, stated so the verdict is not one-sided. The published census is right (`../census-2026/`): the
designs rest on correct numbers. And the break-glass draft works the right cell (E1). So "premature" is accurate for
the native verifier and for the lane mechanics, and not for the choice of problem.

## What this says about the work list

- E1 carries 93 % (96.6 % with keyed contracts) of the stake, and the only defence for unmoved coins is D3. **D2, the native verifier, changes
  cost for coins that move and does nothing for E1, E2, E3 or E8.** It is the least urgent piece.
- The open cells that research can close without anyone's permission: F1–F3 as test vectors; the rescue statement and
  its cost (SK-130); the grace window's throughput (SK-131); E2's oracle dependency; wallet behaviour for E5 and E6
  (the tachys branch).
