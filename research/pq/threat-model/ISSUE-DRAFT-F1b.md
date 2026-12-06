<!-- DRAFT v1, not posted. Raised in the outside seat round on ISSUE-DRAFT-F1 and verified by reading the draft
(lines 38 and 70-73 at 0c6114e). Target: a-shannon/ergo-quantum-vault, new issue, beside F1. Read, not executed:
the scope gate is a node-level check on inclusion height, which a box script cannot see. Derivation seat run (S1-S6 verified,
S7 wording corrected); needs the operator's go. -->

**Title:** Break-glass Lane 4: the drip's change box is created after `H_act`, so the rule no longer applies to it

Prepared with Claude (Anthropic, Opus 5.5) for cafebedouin.

**[Possible bug] Give the drip clock its own height, separate from the scope gate**

§3 applies the lanes to "a legacy P2PK input `inBox` whose … canonical inclusion height is `< H_act`" (line 38).
Lane 4 sends the remainder of a drip to a new same-script output, `OUTPUTS(0)` (lines 71–72). That output is included
at the drip's block, which is `>= H_act`, so it is not a legacy input under line 38, and its next spend needs only the
ordinary signature. A box of any size then empties in two transactions: one drip of `D_max`, then the whole change.
For the single 5.27M-ERG box §3 cites, that is two transactions, not a 100 ERG/day stream.

Read, not executed: the gate is a node check on inclusion height, which a script cannot see, so there is no script
model of this one.

What would make this wrong: if "canonical inclusion height" is meant to follow a box's ancestry through Lane 4 change
outputs, the text should say so. Even then, the age test `HEIGHT - inBox.inclusionHeight >= P_drip` must read a
different height, or an inherited old height lets the same box drip every block.

Recommended: carry two heights for a Lane 4 change box. Scope comes from the original legacy box (the change stays
legacy), and the drip clock comes from the change box's own inclusion height. Open item 1 asks for the box's own
inclusion height (so a self-declared `creationHeight` is never trusted); scope needs the original box's height as well.
