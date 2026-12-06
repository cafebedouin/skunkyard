<!-- POSTED 2026-12-05 as a-shannon/ergo-quantum-vault#2 on the operator's go. Was: DRAFT v3 (after the inside and outside seats). Target: a-shannon/ergo-quantum-vault, new issue (a forum 5447
reply instead is the operator's choice, not both). The script is published at skunkyard branch pq-2026-12, commit 97cfa57 (linked below). Needs the outside seats' read and the operator's go. -->

**Title:** Break-glass Lane 4: one `OUTPUTS(0)` change output satisfies every input in the transaction

Prepared with Claude (Anthropic, Opus 5.5) for cafebedouin.

**[Likely bug] Bind each Lane 4 input to its own change output**

`DRAFT-EIP-LAYER1-DORMANT-BREAKGLASS.md` §3, Lane 4 states the change rule per input:
`OUTPUTS(0).propositionBytes == inBox.propositionBytes` and `OUTPUTS(0).value >= inBox.value - D_max - feeCap`.
Every legacy input checks the same `OUTPUTS(0)`, so one change output only has to cover the largest input's floor
(the token line, "preserved on `OUTPUTS(0)`", aliases the same way).
Two boxes of V under one key, spent with one change output of V − D_max − fee, release V + D_max; with unequal boxes,
everything but about the largest box leaves.

§3 motivates the cap with a key spread over ~1,835 boxes (~24.7K ERG/day). As written, that key can move all but about
one box's value per transaction in one drip period; at the default relay cost limit that is a handful of transactions
(~350 inputs each, by arithmetic, not run).

Executed: the predicate, written as each input's guard and evaluated per input with sigma-state 6.0.7:

| case | inputs accepted | output 1 takes |
|---|---|---|
| one 1,000-ERG box, drip = D_max (10 ERG) | 1 of 1 | 10 ERG |
| one box, drip = D_max + 1 nanoERG | 0 of 1 | — |
| two 1,000-ERG boxes, one change output | 2 of 2 | 1,010 ERG |
| boxes of 30,000, 12,000, 5,000 and 1,000 ERG, one change output | 4 of 4 | 18,100 ERG |

Limits: a box script stands in for the node check; age, token and signature conjuncts are left out; `feeCap` = 0.0011 ERG.

What would make this wrong: if `OUTPUTS(0)` is meant per input ("the output at the input's own index"), the text
should say so, and that reading is the fix.

Recommended: bind input *i* to output *i*:

```
val i = INPUTS.indexOf(SELF, 0)
OUTPUTS(i).propositionBytes == SELF.propositionBytes && OUTPUTS(i).value >= SELF.value - dMax - feeCap
```

Run with it, every input after the first is refused, and two boxes with their own change outputs still drip (the
`fixed:` lines). It ties output order to input order, so the fee output goes after the change outputs. A two-input,
one-change case would make a useful test vector. (A separate issue covers the change box's own scope.)

Reproduction: `bash run.sh` (needs a JDK and coursier `cs`) at [skunkyard `research/pq/threat-model/lane4`](https://github.com/cafebedouin/skunkyard/tree/97cfa57a6c316407c832954b6c164b360bcb58e2/research/pq/threat-model/lane4); `Lane4.scala` sha256 `acc8fa8c…58b6`, `run.sh`
`451875e9…b820`. It prints one `CASE` line per input; the table above is the `as_drafted:` lines.
