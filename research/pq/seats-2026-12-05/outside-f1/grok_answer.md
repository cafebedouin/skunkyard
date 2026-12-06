I'll read the listed files and check the draft against them.

The shared-`OUTPUTS(0)` hole is real, and the executed numbers match. The draft misses a larger Lane 4 hole: one inclusion-height field cannot both keep change inside the pre-activation set and enforce one drip per period. `PR_DESCRIPTION.md` and `THREAD.md` do not mention any of this.

## Task A

Verdicts below are against the files as read. The run was not re-executed. `lane4.out` matches `Lane4.scala`'s arithmetic (1,000 ERG = `1000000000000`, `D_max` = 10 ERG, `feeCap` = `1100000`).

1. **Lane 4 checks `OUTPUTS(0)` for every input.** CONFIRMED. `DRAFT-EIP-LAYER1-DORMANT-BREAKGLASS.md` lines 71–73: `OUTPUTS(0).propositionBytes == inBox.propositionBytes`, `OUTPUTS(0).value >= inBox.value - D_max - feeCap`, and tokens preserved on that same output. Nothing in §3 defines `OUTPUTS(0)` as "the output at this input's index." This fails only if a later draft introduces that index rule or a per-key sum. This text does not.

2. **Two equal boxes of value V, one change of `V − D_max − fee`, second output `V + D_max`, both inputs pass.** CONFIRMED for the harness. `lane4.out` lines 3–4: both `result=true`, `value_out1=1010000000000` (1,010 ERG). `Lane4.scala` lines 93–94 build that case. It fails if the boxes have different `propositionBytes`, if a third output must hold the fee and the fee is not exactly `feeCap` (the thief output becomes `V + D_max + feeCap − fee`), or if the values are unequal: change must clear `max_i(V_i − D_max(V_i) − feeCap)`, so the extracted amount equals `(n−1)·V + D_max` only when every box has value V.

3. **n equal boxes yield `(n−1)·V + D_max` in one transaction.** CONFIRMED for the ten-box case. `lane4.out` lines 5–14: 10 of 10 `true`, `value_out1=9010000000000` (9,010 ERG). `Lane4.scala` lines 95–96. Same conditions as (2). It also fails if those n boxes cannot be inputs of a single transaction; each separate transaction still uses the same alias and leaves its own change.

4. **The ~1,835-box KuCoin case is the §3 motivation, and that key can empty all but one box at once.** The citation is CONFIRMED. EIP line 69: Rank `#2` is 1,835 boxes, average 1,348 ERG, and the 1% rule is what "slows Rank `#2` by `~74x` (`~24.7K ERG/day`)." Lines 11–12 treat ranks as P2PK addresses, so one proposition is a fair reading. "All but one box" holds only if those boxes are similar in size and share one transaction. If one box holds most of the ERG, change must sit near that large box minus its `D_max`, and the small boxes are what disappear. If the boxes are split across transactions, the residual is one change box per transaction.

5. **The four-row table.** CONFIRMED against `lane4.out` lines 1–14.
   - One box, drip = 10 ERG: line 1, `result=true`, `value_out1=10000000000`.
   - One nanoERG over: line 2, `result=false`, `value_out1=10000000001`.
   - Two boxes: lines 3–4, 2 of 2, 1,010 ERG.
   - Ten boxes: lines 5–14, 10 of 10, 9,010 ERG.
   For a 1,000 ERG box the formula on EIP line 70 and `Lane4.scala` lines 41 and 88 is `min(max(10, 10), 100) = 10`. It fails if `D_max` is implemented with a different percent, floor, or cap than that example.

6. **"Executed … with sigma-state 6.0.7" and "scalac 2.12.18 via coursier."** The published results are CONFIRMED as records in `lane4.out`. The toolchain versions are CANNOT CHECK BY READING. They appear only as comments at `Lane4.scala` lines 13 and 16. No build log was in the file set. The true/false pattern does not depend on those version strings being true.

7. **Index binding refuses a one-change transaction for every input after the first, and two dedicated change outputs still drip.** CONFIRMED in this harness. `lane4.out` lines 18–28: input 0 `true`, inputs 1–9 `false`. Lines 29–30: both inputs `true` when each has a change output. `Lane4.scala` lines 46–51 and 83 (`2 * dMax` to the extra output). It fails if the index is not `INPUTS.indexOf(SELF)` over spending inputs, or if a fee output or a non-Lane-4 input occupies the slot the rule treats as that input's change.

8. **Compile at tree version 1, `fullReduction` per input, signature left off.** CONFIRMED as a description of the source. `Lane4.scala` line 53 (`defaultHeaderWithVersion(1)`), line 71 (`fullReduction`), lines 10–11 (signature omitted because the Lane 4 spender can already sign). That matches EIP lines 16–18 (Schnorr stays; the new rule is a conjunct). "Build line and output in the file header" is WRONG as a location claim: line 16 has `bash run.sh`, line 15 has a CASE template, and the run output is `lane4.out`.

9. **`PR_DESCRIPTION.md` and `THREAD.md`.** Neither states the finding nor answers the index-reading conditional. `THREAD.md` line 3 is only "(none: the pull request is not opened yet)". `PR_DESCRIPTION.md` lines 1–3 say only that the pull request is unopened and the diff is under `extra/`. The EIP asserts the outcome this comment contradicts, and it does so outside those two files. EIP line 69: the percentage rule "slows Rank `#2` by `~74x` (`~24.7K ERG/day`)". EIP line 74: "slowing catastrophic wholesale drainage of exposed whale boxes by orders of magnitude."

## Task B

Three defects the comment does not mention. A fourth is in another lane.

1. **Blocking.** One inclusion-height field cannot implement both the scope gate and the drip clock. EIP line 38 applies the lanes only when `propositionBytes` are legacy P2PK and canonical inclusion height is `< H_act`. Line 36 applies that at `HEIGHT >= H_act`. Lines 71–72 put the remainder in a new same-script output, whose real inclusion height is the drip block. The next spend misses line 38, so the remainder moves with ordinary Schnorr and no `D_max`. Gate.io's single box on line 69 (5.27M ERG, `D_max` = 100 ERG) is then two transactions, not a 100 ERG/day stream. The bullets on lines 71–73 never mention `P_drip` or age, so the harness has no period to enforce. Copying the parent's old height onto the change, which is the obvious patch, keeps the box in scope and leaves `HEIGHT − inclusionHeight >= P_drip` true, so the same box can drip `D_max` every block. Scope and the 720-block clock need two different heights. Open item 1 (line 80) asks for one field.

2. **Should-fix.** `feeCap` is used in the consensus inequality and never defined (EIP line 72). `Lane4.scala` line 37 records that and picks `1100000`. If `feeCap >= inBox.value − D_max`, the value check accepts any non-negative `OUTPUTS(0)`. After a per-input change rule, subtracting `feeCap` on every input still leaks `(n−1)·feeCap`, because the miner fee is one output.

3. **Should-fix.** Line 73 puts every input's tokens on the same `OUTPUTS(0)` and does not say amounts are summed. One token bundle that covers a single input satisfies every input, which is the ERG alias for tokens. A patch that only rewrites the value line leaves this sentence in place.

4. **Should-fix.** Lane 2 line 52 says the `N_reveal` wait means "no mempool observer can front-run the reveal." The wait is before the reveal. The reveal transaction publishes `(k_429, c_429)` (line 53). From those, the hardened child private keys are computable, which is the exposure line 55 already admits once the data is on chain. A mempool reader can derive them before inclusion and race every `429'` box that is not already pinned by a mined commit.

Storage-rent bypass is already open item 3 (line 82). It is not an unacknowledged hole.

## Task C

- The useful part is the two-input, one-change case tied to your own Rank `#2` paragraph, plus a test vector a consensus PR can paste. The table matches a real reduction log.
- Noise: sigma-state, scalac, coursier, and tree version in the comment body. The attachment can carry the harness. "Executed, not read" does not change the predicate.
- Overstated: "empty all but one box at once" needs similar values and one transaction. Overstated as a remedy: index binding. In `lane4.out` lines 18–28 it rejects the one-change case, and it also forces output order to follow input order, so a fee output or a non-Lane-4 input moves `i`.
- The sum you already put in parentheses is the right size for this alias: per proposition, same-script outputs total at least that key's Lane 4 inputs minus one `D_max` each minus one fee. Index binding is a sufficient oracle for the harness and a brittle consensus rule. Neither sentence keeps the daily cap. The successor box still has to stay in the drip set, with a reset clock that is not the pre-`H_act` flag.
- The single edit that would help: replace the index-binding recommendation with two sentences you want in §3 (lineage stays in scope; change is a per-key sum; `feeCap` named once), and keep one row of the two-input case under them.
