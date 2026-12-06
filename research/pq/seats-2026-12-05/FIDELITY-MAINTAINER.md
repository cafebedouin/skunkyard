# Fidelity + Maintainer seat, 2026-12-05: the two issue drafts (v1)

One agent, two seats (operator 2026-11-26: may share an agent). It re-ran the Rule B repro (byte-identical),
checked `SHA256SUMS`, confirmed upstream HEAD is still `0c6114e` with the three cited files byte-identical, saw no
issues or PRs on the repo yet, and ran the comment linter. Its points and what was done (v2 drafts):

**Rule B (verdict: send with changes; vehicle: issue on the repo).**
- "also reproduces the other six §4 vectors" was false for the inline script → the script now prints root.key,
  root.chainCode and both leaves, and the text names those four. Re-run: `issue-repro.out`.
- "The §4 vector is the code's value": the Scala was read, not run → "what that formula gives… the Scala was read,
  not run".
- The counter-mode sentence overclaimed (same as the Derivation seat's R6) → cut; the recommendation stops at the
  64-byte rule, which matches our own post ("another leaf, not a longer `expand`").
- The forum 5385 sentence → reworded as the same derivation, not an independent confirmation.
- Mixed index notation → "the first n bytes of".
- Missing falsifier → added ("if §2.4 is the intended rule, the code, the vector and the posted vectors change").
- Credit line → added. Permalink at `blob/0c6114e` → added.

**F1 / Lane 4 (verdict: send with changes; vehicle: issue on the repo, or a forum 5447 reply, not both).**
- "Build line and output in the file header" was false → run card (`bash run.sh`, JDK + coursier, sha256 of both
  files); the script goes as a gist or branch (placeholder LINK, the operator's choice).
- A word the linter flags ("attacker") in the text and the script → reworded; script re-run, output identical, new sha256.
- "empty all but one box at once" overclaimed (unequal boxes; relay limits: `maxTransactionCost = 1000000`,
  `maxTransactionSize = 98304`, checked in ergo v6.0.8's `application.conf`, lines 50 and 53) → "all but about one box's value per
  transaction… a handful of transactions (~350 inputs each, by arithmetic, not run)".
- Title "drips … at once" → "one `OUTPUTS(0)` change output satisfies every input in the transaction".
- Unstated limits → one line (box script for a node check; age, token and signature left out; feeCap value).
- Alternative fix "minus k·D_max" wrong for unequal boxes → "minus the sum of their D_max and one feeCap".
- "belongs in any consensus PR" read as a directive → "would make a useful test vector".
- Length: 385 words against the lint's 271 PR budget. Kept, because it is a new issue whose table is the evidence;
  flagged to the operator.

**Together or separately:** two separate issues, posted together; if staggered, Rule B first.

## F2 and F3, 2026-12-05

**F2: send with changes, after the Lane 4 issues.** "It does not name that the keys become classically known" was
contradicted by "permanently exposed" (reworded); the strongest citation, "so no mempool observer can front-run the
reveal", was missing (added); "each round costs up to `D_max`" was wrong either way (cut); later receipts are outside
scope, not drippable (cut with point 2); the falsifier could not reach the mempool case (reworded); the fix's cost
(anyone freezing anyone's boxes) must be stated or the fix narrowed (narrowed to Lane 4, with the cost stated).
**F3: do not send** (the scenario is refutable in one sentence; a spec-clarity point survives). **Batch:** three now
(Rule B, F1, F1b), F2 after his reply, F3 not at all; five at once reads as a pile-on.
