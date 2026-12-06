# Rule B vectors: this repo against a-shannon's draft EIP (2026-12-05)

**Verdict: the vectors agree; the draft's written `expand` rule does not match its own vector or either
implementation.** Run: `python3 crosscheck.py` (standard library only; output in `crosscheck.out`, exit 0).

## What was compared

- **Ours:** `skunks/pqwallet/vectors/derive-B.json` (option B, `src/derive.ts`, posted as forum topic 5385).
- **Theirs:** a-shannon/ergo-quantum-vault at `0c6114e` (HEAD on 2026-12-05 at 17:00 UTC):
  `docs/DRAFT-EIP-RULE-B-KEY-DERIVATION.md` section 4 (seven published vectors) and section 2.4 (`expand`);
  `src/main/scala/ergo/quantum/RuleBKeyDerivation.scala:94-100` (`expand` in their reference code).
- No prior preregistration: this was a deterministic recomputation, set in the plan as "the vectors match or they do
  not". The script recomputes each value; it does not read one side's numbers into the other.

## Result

All seven published vectors match ours: `root.key`, `root.chain`, `leaf(0,1,0,0)`, the WOTS+ vault-0 commitment,
`leaf(0,2,0,0)`, `expand(leaf(0,2,0,0), "slh-dsa-sha2-128s", 48)` and the scheme-3 schedule root. The scheme numbers
(1 WOTS+ vault, 2 SLH-DSA-SHA2-128s, 3 key schedule) are ours as well. So the derivation in the draft is option B as
posted, and the two code bases interoperate today.

**The discrepancy.** The draft's section 2.4 defines

```
expand(leaf32, label, L) = concat over ctr of HMAC-SHA512(key = leaf32, msg = label || 0x00 || be32(ctr)), cut to L
```

Their code (`RuleBKeyDerivation.scala:94-100`, `HMAC-SHA512(leaf, label)[0..n]`, `1 <= n <= 64`) and ours
(`src/derive.ts:88-90`, the same) both compute `HMAC-SHA512(leaf, label)` with no suffix. The published vector is that
value. The rule as written gives a different seed for the same key:

| | SLH-DSA seed48 for `leaf(0,2,0,0)` |
|---|---|
| both implementations, and the draft's section 4 | `9b1a103a…a2a7d3e1` |
| the draft's section 2.4 as written | `0462c16a…a95a4301` |

**Why it matters.** A wallet written from the EIP's text derives a different SLH-DSA key from the same seed. Funds
sent to a key from one wallet are invisible to the other, and recovery works only if a wallet happens to try both
rules. This is the failure a derivation standard exists to prevent, and it is cheapest to fix before a second
implementation exists.

**Narrowest fix:** make section 2.4 say what the code does: `expand(leaf, label, L) = HMAC-SHA512(leaf, label)[0..L]`
for `1 <= L <= 64`. A counter form for a future scheme that needs more than 64 bytes stays compatible only if block 0
is left as `HMAC(leaf, label)` and the counter is suffixed from block 1 (the Derivation seat's correction of this
note's first wording, which said no counter form could be compatible). The draft's text suffixes block 0, which is
the whole discrepancy.

**Also found by the seat:** two of the seven §4 vectors (the vault-0 commitment and the schedule root) need the WOTS+
commitment, which the draft does not define (only its Scala does, `referenceWotsCommit`), so a second implementer
cannot check them from the EIP text alone.

## Not checked

Ledger feasibility (their section 6.3), the descriptor envelope (section 5) and scheme 100, which is theirs alone.

## Outward

A one-concern issue on their repository is drafted in `ISSUE-DRAFT.md`. It is not posted; it goes through the seats
and the operator's go like any outward text.
