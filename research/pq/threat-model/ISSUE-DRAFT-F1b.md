<!-- POSTED 2026-12-05 as a-shannon/ergo-quantum-vault#3 on the operator's go. Was: DRAFT v2. Verified by reading the draft (lines 38, 70-73, 82 at 0c6114e); Derivation seat (S1-S6
verified, S7 corrected) and two outside seats (v1: "any size" overstated; rent re-creation escapes the same way; a
simpler fix, dropping `< H_act`). Read, not executed: the scope gate is a node check on inclusion height, which a
box script cannot see. Send with Rule B and F1 (operator 2026-12-05: issues on his repo), after the operator's go. -->

**Title:** Break-glass Lane 4: the drip's change box is created after `H_act`, so the rule no longer applies to it

Prepared with Claude (Anthropic, Opus 5.5) for cafebedouin.

**[Possible bug] Keep a Lane 4 change box inside the rule**

§3 applies the lanes to "a legacy P2PK input `inBox` whose … canonical inclusion height is `< H_act`" (line 38).
Lane 4 sends the remainder of a drip to a new same-script output, `OUTPUTS(0)` (lines 71–72). That output is included
at the drip's block, which is `>= H_act`, so it is not a legacy input under line 38, and its next spend needs only the
ordinary signature. Any box worth more than `D_max` then empties in two transactions: one drip, then the whole change.
For the single 5.27M-ERG box §3 cites, that is two transactions, not a 100 ERG-per-period stream. A storage-rent claim
re-creates a box at the claim's height in the same way, so open item 3's rent bypass is this same gap.

Read, not executed: the gate is a node check on inclusion height, which a script cannot see.

What would make this wrong: if "canonical inclusion height" is meant to follow a box's ancestry through change and
rent outputs, the text should say so. Even then, the age test `HEIGHT - inBox.inclusionHeight >= P_drip` must read
the box's own height, or an inherited old height lets the same box drip every block.

Recommended, two ways, your choice:
1. Drop "`< H_act`" from line 38, so that after activation every `0008cd` input goes through a lane. One height, the
   box's own inclusion height, then serves both scope and the drip clock. It also covers coins paid to old addresses
   after activation, which is a design question in itself.
2. Keep the gate and carry two heights: scope from the original legacy box (inherited by change and rent successors),
   and the drip clock from the box's own inclusion height.
