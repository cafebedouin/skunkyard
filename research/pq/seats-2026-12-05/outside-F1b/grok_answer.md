I'll read only the five files you named, then check the draft against them.

The height bug is real for any Lane 4 remainder larger than the drip. The written rule drops that remainder as soon as the change box is mined. The comment's two-height fix is the right fix for that single-box case, and it is not enough on its own.

## Task A

Verdicts are against `extra/DRAFT-EIP-LAYER1-DORMANT-BREAKGLASS.md`.

1. **CONFIRMED.** Section 3 applies the lanes only when `inBox`'s canonical inclusion height is `< H_act` (line 38), and only once `HEIGHT >= H_act` (line 36). Lane 4 requires a new same-script `OUTPUTS(0)` holding at least `inBox.value - D_max - feeCap` (lines 71–72). That output is mined in the drip block, so its own inclusion height is `>= H_act` and line 38 does not select it. The base rule is still an ordinary Schnorr proof (lines 16–18). This fails if "canonical inclusion height" is defined to follow Lane 4 ancestors. The spec never says that. Line 74 says the check is "verifiable from UTXO inclusion height alone," which is this box's own height.

2. **CONFIRMED.** The line 38 quotation matches, including the `< H_act` gate. The ellipsis skips the `propositionBytes` match of `0008cd<33B>`, which is also on line 38.

3. **CONFIRMED.** Lines 71–72 are the same-script floor on `OUTPUTS(0)`. "Remainder" fails only if the spend drips less than `D_max`: the change is then larger than `value - D_max - feeCap`, and it is still a new same-script box.

4. **WRONG as a universal claim, CONFIRMED for the whale.** "A box of any size empties in two transactions" fails when the first Lane 4 spend can already take the whole value. Line 69 says boxes `<= 10 ERG` exit immediately, and the example `D_max` is `min(max(10 ERG, 1% of value), 100 ERG)` (line 70). It holds whenever the first spend must leave a remainder, which includes the 5.27M ERG box.

5. **CONFIRMED.** Line 69 cites one Gate.io box of `5.27M ERG` (the address total on that line is `5.32M`). Under the example cap, `1%` of 5.27M is far above 100 ERG, and `P_drip` is given as `720` blocks, about 24h (line 70), so the illustrated stream is 100 ERG/day. Two transactions follows from item 1. This fails if those example parameters are not the ones adopted. They are marked "for example" and "e.g."

6. **CONFIRMED** that the gate is a node check: category is "Node-Level Validation Restriction" (line 4), the rule is a conjunct on `Valid(B)` (lines 16–17), and open item 1 asks for a node-level inclusion-height field (line 80). **CANNOT CHECK BY READING** that "a script cannot see" that height. Lines 42 and 80 only say a self-declared `creationHeight` must not be trusted. This "no script model" claim fails if the node field they add is also exposed to ErgoScript.

7. **CONFIRMED.** Nothing in the file defines canonical inclusion height as ancestral. Open item 1 (line 80) still asks for the field to be specified. The draft's own escape hatch is accurate. It fails only if a later definition of "canonical" already means "height of the pre-`H_act` ancestor."

8. **CONFIRMED.** The only clock written is `HEIGHT - inBox.inclusionHeight >= P_drip` (line 70). There is no last-drip height. An inherited pre-`H_act` height keeps that predicate true, so each successor can drip as soon as it exists: the next block, and the same block if a later transaction may spend an output created in that block. "Every block" fails in the fast direction under same-block chaining. It fails in the slow direction only if a per-window counter is added. No such counter is written. "The same box" means the successor, not the spent box id.

9. **CONFIRMED.** Open item 1 (line 80) asks for the box's own inclusion height so Lane 1 maturity and Lane 4 drip periods do not trust `ErgoBox.creationHeight`. Line 42 says the same about enrollment. That sentence does not ask for the ancestor's height as a scope bit.

**PR_DESCRIPTION.md and THREAD.md do not state or answer this.** The description is only "The draft below is the description of a pull request not yet opened; its diff is under extra/." The thread is "(none: the pull request is not opened yet)." No question in the comment is answered there.

The spec comes closest and still does not identify the escape. Line 74 asserts the design works: "fully stateless per input (verifiable from UTXO inclusion height alone), while slowing catastrophic wholesale drainage of exposed whale boxes by orders of magnitude." Line 80 asks for a height field so drip periods do not trust `creationHeight`. That is the clock, not successor scope.

`RECIPIENT_ASK.md` was not in the read list. I did not open it.

## Task B

Four defects the comment does not mention.

1. **Blocking.** Lines 70–72. The prose allows each input at most `D_max`, but the check is one `OUTPUTS(0)` against one `inBox.value`. For several boxes with the same `propositionBytes`, one change output of `max(Vi) - D_max - feeCap` satisfies every inequality, and the other boxes leave in that same transaction. KuCoin's many boxes on one address (line 69) are in this shape. This still happens if successor scope is fixed.

2. **Should-fix.** Line 72. `feeCap` has no value. If it is read as the fee actually paid, `OUTPUTS(0).value >= inBox.value - D_max - fee` holds while the miner takes the rest, so one colluding miner clears the box. Line 68 says a thief bidding near-100% fees is the failure mode this lane is supposed to avoid. This is harmless only if `feeCap` is a small protocol constant independent of the fee paid.

3. **Should-fix.** Lines 38 and 82. Storage-rent collection spends the old box and creates a successor. That successor's inclusion height is the rent block. After `H_act`, line 38 no longer covers it, which is the bypass open item 3 names but does not connect to the height gate. Same escape if anyone re-issues the box after `H_act`.

4. **Should-fix.** Lines 53 and 61. Lane 2 verifies only `account'/0/index`, and Lane 3's canonical path is `m/44'/429'/a'/0/i`. BIP44 change addresses on `/1/i` are outside both, and line 57's scope gap mentions only pre-EIP-3 paths. Those boxes fall through to Lane 4.

## Task C

- The useful core is the two-step drain on the 5.27M ERG box, plus the warning that inheriting one old height leaves line 70 true on every successor.
- Tying that to open item 1 is useful: the field they already asked for is the clock, and scope is a second height.
- Noise: the "Prepared with Claude…" line, and the "no script model" sentence. This spec is already a node rule.
- Overstated: "any size," and "100 ERG/day" as if it were the rule rather than the line 70 example. The 5.27M illustration carries the point.
- The recommendation is the right size for the bug it names. A smaller edit that only inherits one height leaves every successor old enough to drip immediately.
- The single change that would help me: write the two heights as predicates beside lines 38 and 70, say the scope height is copied by the node from the parent input, and say the change floor is on the sum of same-script inputs. Otherwise I can apply the two-height patch and still ship issue 1.
