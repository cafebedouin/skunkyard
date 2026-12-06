# Derivation seat, 2026-12-05: the two issue drafts (Rule B `expand`; break-glass Lane 4)

Run as a separate agent that read the sources and re-derived the claims before seeing any draft. Its own scripts:
`rederive.py` (independent Python, hashlib and hmac only) and `rederive.out`. It also re-ran `lane4/run.sh` after
checking `SHA256SUMS`. Verdicts as reported:

| claim | verdict | note |
|---|---|---|
| R1 §2.4 text suffixes `0x00 ‖ be32(ctr)` | VERIFIED | draft lines 65-71 |
| R2 the code's `expand` is `HMAC(leaf, label)[0..n]`, 1 ≤ n ≤ 64 | VERIFIED | `RuleBKeyDerivation.scala` 94-100; UTF-8, which is the same as ASCII for these labels |
| R3 §4 vector = the code's value | VERIFIED | also equals derive-B.json; the §4 note ties the posted key to the code, not to §2.4 |
| R4 §2.4 as written gives `0462c16a…` | VERIFIED | |
| R5 the other six vectors | VERIFIED, with a caveat | the vault commitment and schedule root need WOTS+ keygen, which the draft does not define (only its Scala does) |
| R6 "no counter mode can be backward compatible" | **WOULD CUT as worded** | a counter mode that leaves block 0 unsuffixed is compatible; corrected in RESULT.md and the draft |
| L1 Lane 4 reads `OUTPUTS(0)` for every input | VERIFIED | draft lines 70-73 |
| L2 one change output satisfies n inputs | VERIFIED, executed | |
| L3 the 1,835 / 227-box motivation | VERIFIED | draft line 69; one key each per the census doc |
| L4 `Lane4.scala` encodes the predicate faithfully | VERIFIED | omissions (age, tokens, signature, whole-transaction checks) do not affect L2 |
| L5 the index-bound fix | VERIFIED, executed | |
| L6 a reading under which L2 fails | none found | the stated intent ("per box", the 24.7K ERG/day figure) assumes a per-box sum the rule does not enforce |

**Added by the seat:** unequal boxes make it worse, because the change only has to cover the largest input. For the
draft's Rank #2 key, about 98.8% leaves in the first period, against the 74% it reports for the naive cap it rejects
(not checked against block limits). This was added to the witness as `unequal_one_change`, 4 of 4 accepted. Also: the
census doc's L4 parameters differ from the draft's (already F5); the draft writes ranges inclusively while the code
comments write them exclusively; and a box worth ≤ 10 ERG + fee still needs a change box back to the old key, contrary
to "small retail boxes exit immediately".

## Second run, F1b (the change box's scope), 2026-12-05

A separate blind agent, reading only the break-glass draft: S1 (scope is `< H_act`, line 38), S2 (change to a new
`OUTPUTS(0)`), S3 (that output is included at or after `H_act`, so its next spend is outside every lane), S4 (nothing
in the file closes it: no ancestry, inheritance or post-activation rule; search saved as `derivation-f1b-grep.txt`),
S5 (an inherited height would let the box drip every block), S6 (the 5.27M-ERG single box, line 69): all VERIFIED by
reading. S7 ("open item 1 already asks for it") was **corrected**: line 80 asks for the box's own inclusion height,
against forged `creationHeight`, not an inherited one. Also from the seat: the only reading under which S3 fails is an
undefined "canonical inclusion height" taken as inherited, which the stated intent suggests and the mechanism
("verifiable from UTXO inclusion height alone") does not support. Ordinary payments to legacy addresses after `H_act`
are out of scope by the same line, plausibly by design but unstated.

## Third run, F2 and F3, 2026-12-05

Blind agent, break-glass draft only; its BIP32 check executed (`derivation-f2f3/bip32_demo.py`: BIP32 test vector 1
first, then every `m/44'/429'/{0,1,2}'/0/{0,1,5}` key from `(k_429, c_429)` alone equals the seed's, "ALL MATCH").
A1, A3, A6 VERIFIED. A2 verified literally but overworded: the draft does say "permanently exposed", it does not say
classically. A4 VERIFIED with two corrections (a mined drip double-spends the reveal; partial sweeps are unspecified).
A5 understated: after a reveal, Lane 2 itself lets anyone commit and sweep unlisted boxes in full; later receipts are
outside scope. A7: listing ids and freezing lets anyone freeze anyone's boxes (no ownership proof on commits). B1,
B2, B4 VERIFIED; **B3 overstated** (a key broken before `H_act - M_enroll` can be spent directly while the rule is
dormant); B5's first-wins rule has costs (a lost destination is confiscation; "first" needs a total order).
