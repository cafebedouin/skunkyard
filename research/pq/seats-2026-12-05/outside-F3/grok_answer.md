I'll read the five files you named and check the draft against them.

The five listed files all opened. `PR_DESCRIPTION.md` and `THREAD.md` do not state or answer the draft's finding. The pull request text is only "The draft below is the description of a pull request not yet opened; its diff is under extra/." The thread is only "(none: the pull request is not opened yet)." Nothing there picks a winner among multiple Lane 1 enrollments.

## Task A — factual check

1. **Lane 1 binds `(legacyPkHash, admittedPqDestScriptHash)` and is signed by `legacyPk`.** CONFIRMED. Spec line 42. It would fail if a second signature were required. The spec names only `legacyPk`.

2. **An enrollment counts only if included at or before `H_act - M_enroll` (§3, Lane 1).** CONFIRMED. Spec line 43: included at height `<= H_act - M_enroll`. It would fail if the heading on line 42 ("before `H_act - M_enroll`") were the rule that is enforced, because that reading drops the single height `H_act - M_enroll`.

3. **The rescue spend "references the matured enrollment."** CONFIRMED. Spec line 44, as a data input or an authenticated AVL proof. It would fail if a rescue could succeed with no reference. The spec requires one.

4. **The spec never says what happens when one key has two matured enrollments.** CONFIRMED for this file. Lines 40–44 and open items on lines 80–82, and the rest of the 83 lines, give no precedence, uniqueness, or replacement rule. It would fail if companion RFC `#5447` (spec line 3) defined one. That document is not in this bundle. Naming an AVL proof on line 44 does not by itself say whether the map is one entry per key or which write wins.

5. **If any matured enrollment is usable, the maturity guard only stops a break shortly before `H_act`.** CONFIRMED as a consequence of that condition plus line 43 (the guard exists to stop a break "right before `H_act`"; the example window is 7,200 blocks, about 10 days). It would fail if a unique or first-wins rule existed, or if `M_enroll` covered the whole activation delay (line 5: about 92 days, 66,560 blocks). Under the published numbers, a signature available any time up to `H_act - M_enroll` still produces a qualified enrollment.

6. **A party who can sign the key before a machine is announced can add a second enrollment to another destination after the owner enrolled.** CONFIRMED as something this text allows. Lines 42–43 accept any `legacyPk` signature included by the deadline, and lines 28–30 make the canary a trigger for voting, not a freeze on enrollments. It would fail if a second enrollment were invalid, if the break could not forge that signature, or if the second enrollment missed `H_act - M_enroll`. It would also be true of a break after a public announcement, for as long as the deadline has not passed. Secrecy is sufficient, and it is not required.

7. **Lane 1 is reserved for the largest holders (exchanges, HSMs, Ledger users), the keys most worth attacking.** WRONG as a claim about what the spec says. Lines 40–41 make Lane 1 essential for Ledger users, HSM/MPC exchanges, imported raw keys, bots, and mixer users who cannot export the seed. They do not rank by balance. Lines 46–47 send ordinary EIP-3 wallets, including large ones, to Lane 2. Census concentration (lines 11 and 69) supports the idea that exchange boxes are high value. It does not support the claim for Ledger users as a class.

8. **§3 and the open items contain no precedence rule, and such a rule is what would make the bug report wrong.** CONFIRMED inside this file (lines 36–75 and 78–82). It would fail if "the draft" included a companion that is not this file, or if a later edit added a rule.

9. **"Prepared with Claude (Anthropic, Opus 5.5) for cafebedouin."** CANNOT CHECK BY READING. None of the five files name the model or that recipient. `CONTEXT.md` only names the repository `a-shannon/ergo-quantum-vault`.

10. **Under the recommended rule, the earliest enrollment wins, and the leftover risk is a key broken before its owner enrolled.** CONFIRMED as a description of that proposal, not of the spec. It would fail on a same-height tie (inclusion height does not order two transactions in one block), if the enrollment box can be spent and removed, or if the first post-quantum destination cannot sign a rotation.

## Task B — what the draft missed

Three real holes, plus one nit. The spec already lists inclusion height, the Lane 3 benchmark, and storage rent (lines 80–82). Those are not repeated here.

1. **Blocking.** Spec lines 36–38 and 67–74. Before `HEIGHT >= H_act`, a legacy spend is unrestricted, so a signer can split a consolidated box into many pieces. Lane 4 then allows each piece `min(max(10 ERG, 1% of value), 100 ERG)` per `P_drip`. Gate.io's single 5.27M ERG box (line 69) drips 100 ERG per period. The same coins as 527 boxes of 10,000 ERG drip 52,700 ERG per period. Pieces of 10 ERG or less exit in full on the first eligible period, which line 69 states as the retail behavior. Same-script change (lines 71–73) stops a split only after activation. The review's enrollment rule does not touch this path, and a quantum spender can choose Lane 4 even when a good Lane 1 enrollment exists ("at least one" lane, line 38).

2. **Should-fix.** Spec lines 71–73. The drip predicate is written against a single `inBox` and a single `OUTPUTS(0)`. A second legacy input in the same transaction is not given its own preserved change output, so its value can leave above `D_max`. `feeCap` is also undefined, while lanes 1–3 name `feeProposition(720)` (line 38). An unbounded fee is a second drain around `D_max`.

3. **Should-fix.** Spec lines 49–55. The reveal transaction publishes `(k_429, c_429)` in the clear. `N_reveal` (example: 20 blocks) stops a same-block redirect of that commit. A party who sees the reveal, keeps it out of blocks for `N_reveal`, and posts their own commit then sweeps every `429'` box. Boxes left out of the committed Merkle set, including any that arrive during the wait, are outside that atomic sweep once the parent key is public. Line 52's claim that the wait stops a mempool observer from front-running does not cover this.

4. **Nit.** Spec lines 42–43. Peacetime enrollment says "before `H_act - M_enroll`". The maturity bullet uses `<=`. One height is treated both ways. Separately, line 44 allows the lifeboat to be an ordinary data-input box and never fixes its script. If that box is spendable by `legacyPk`, destroying it removes the record the rescue must reference and drops the funds onto Lane 4. That is a different mechanism from two live enrollments.

## Task C — as the recipient

- The useful part is the missing cardinality rule: one key, many matured `(legacyPkHash, dest)` bindings, and a guard whose own text only stops a break inside `M_enroll` of `H_act`.
- The noise is the model-attribution line and the "largest holders" motive. The hole is the same for a small raw key as for an exchange.
- The overstatement is "possible bug" read as if the spec had chosen the wrong winner. It chooses none. "Reserves Lane 1 for the largest holders" is also stronger than lines 40–41.
- First-by-inclusion-height, forever, with rotation only by the post-quantum destination, is stronger than this strawman needs. A smaller rule matches the mechanisms already named on line 44: one slot per `legacyPkHash`, replaceable by `legacyPk` until `H_act - M_enroll`, then frozen, with an explicit same-block tie-break and an enrollment output that cannot be spent away.
- Forbidding legacy rotation in peacetime also blocks an owner who enrolled the wrong destination while `secp256k1` still works. The residual "broken before they enrolled" case remains either way.
- The single change that would help: write the predicate in one sentence (one slot, who may replace it, until which height, same-block order, record not spendable), and state that a break any time before `H_act - M_enroll` still qualifies, including most of the ~92-day vote.
