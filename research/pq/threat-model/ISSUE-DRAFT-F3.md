<!-- DRAFT v1, NOT TO SEND as written (both inside seats, 2026-12-05): whoever can sign for a key before
`H_act - M_enroll` can simply spend it while the rule is dormant, so a precedence rule protects no funds against them.
What survives is a spec-clarity point for honest owners (which enrollment a rescue uses after a re-enrollment, e.g. a
lost or rotated post-quantum key), Maintainability-level; raise it in one line if a-shannon engages. -->

**Title:** Break-glass Lane 1: which enrollment wins when one key has two?

Prepared with Claude (Anthropic, Opus 5.5) for cafebedouin.

**[Possible bug] Make the first matured enrollment per key the only one a rescue can use**

Lane 1's enrollment binds `(legacyPkHash, admittedPqDestScriptHash)`, is "signed by `legacyPk`", and counts if
included at or before `H_act - M_enroll` (§3, Lane 1). The rescue spend "references the matured enrollment". The draft
does not say what happens when a key has more than one matured enrollment.

If any matured enrollment works, the maturity guard covers only a key broken shortly before `H_act`. Someone who can sign for the key earlier, by breaking it before anyone announces a machine, can add a second
enrollment pointing elsewhere, even if the owner enrolled first. Lane 1 is the lane the draft reserves for the largest
holders (exchanges, HSMs, Ledger users), which are the keys most worth that effort.

What would make this wrong: a precedence rule elsewhere in the draft. §3 and the open items have none.

Recommended: make the first matured enrollment per `legacyPkHash`, by inclusion height, the only valid one. Let it be
changed only by a transaction signed under its own post-quantum destination, not by the legacy key. Then an owner who
enrolls early beats any later enrollment, and the remaining risk, a key broken before its owner enrolled, can be
stated plainly.
