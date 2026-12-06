# PREREGISTRATION — threat-model: attackers × exposures × defences, frozen before scoring

Frozen before any cell of the matrix is scored. Already read before freezing (so this is not blind to the designs it
will score): `research/pq/LIFECYCLE.md`, `EIP-GROUNDWORK.md` (legacy coins), `q1/RESULT.md`; a-shannon/ergo-quantum-vault
at `0c6114e`: `DRAFT-EIP-LAYER1-DORMANT-BREAKGLASS.md` in full, the census report, the Rule B draft. The census-2026
walk (`../census-2026/`) is running and unread.

## The claim tested, what counts against it, what a reviewer without the frame finds

- **Claim.** The operator's: the post-quantum question on Ergo is being answered before the threat model is fixed.
  Operationally: once attackers and exposures are written down independently of any design, at least one proposed
  defence either (a) fails against an attacker class its own text does not consider, or (b) solves a cell whose value
  is small next to a cell it leaves open. If every scored defence covers the cells it claims, against every attacker
  class, the claim is wrong and the designs are not premature, only early.
- **Counts against the claim:** every lane of the break-glass draft and every vault design holds in every attacker
  column it applies to, with the failures confined to cells its own text already names as trade-offs.
- **Frame-less counterfactual:** a cryptographer reviewing the drafts would ask the same attacker questions
  (covert machine, fast machine, double satisfaction); the matrix is a checklist, not a discovery engine. Its value is
  that each cell is either measured, read with a citation, or marked open, in one place.

## Axes (fixed now)

**Attackers (columns).** A0 classical only (today). A1 public, slow CRQC (days to weeks per key; the IonQ-style
estimate). A2 public, fast CRQC (minutes per key, at or under a few block intervals; the Google 2026 estimate).
A3 covert CRQC (either speed, not announced; spends selectively and avoids triggers). H a cryptanalytic event against
a hash or proof assumption (cross-cutting; LIFECYCLE §2).

**Exposures (rows).** E1 plain P2PK at rest. E2 keys inside contracts (mining-reward locks, multisig guards, oracle
and bank operators, keys built from registers). E3 discrete-log privacy already on chain (mixer, rings, DH tuples).
E4 hash-hidden keys revealed at spend (P2SH, a key committed by hash and shown in the spending transaction).
E5 hash-based vaults in script (WOTS+, SLH-DSA, schedules): one-time-key reuse, message binding, multi-input
composition. E6 seeds and derivation (xpub exports, the EIP-3 non-hardened levels, Rule B). E7 chain integrity and
PoW. E8 exchanges and custodians (omnibus P2PK, HSMs that cannot run new code quickly).

**Defences scored.** D0 nothing. D1 opt-in migration to a hash-based vault (zero fork). D2 native verifier opcode or
method (soft fork; changes cost only). D3 deadline restriction after a flag (soft fork), with rescue lanes as
a-shannon's draft: L1 enrollment, L2 commit-reveal at `m/44'/429'`, L3 ZK proof of the seed, L4 per-box drip cap.
D4 triggers: the NUMS canary, an oracle flag, a miner-voted flag, a date.

## Scoring rule (fixed now)

Each (exposure, attacker) cell gets: the value at stake (measured, with its file, or open), and for each defence that
applies: **holds** (with the argument or the run), **fails** (with the concrete sequence of transactions), **slows**
(with the rate), or **open**. A cell's evidence is labelled MEASURED (run here, file cited), READ (a primary text or
source line cited), or ARGUED (a derivation written out in the matrix). A "fails" that rests on a reading of a draft
specification is ARGUED until a contract or a node run shows it, and is labelled so.

## What would change the frame

A published attack circuit (moves A1/A2 timing), an EIP-0045 or core statement on scheme or activation (changes D2),
or an operator ruling that some row is out of scope.
