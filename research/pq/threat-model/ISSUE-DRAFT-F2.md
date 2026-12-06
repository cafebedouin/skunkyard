<!-- DRAFT v2 (after the inside seats), not posted. WITHHELD (operator 2026-12-05). HOLD: send after a-shannon answers the Lane 4 issues (F1, F1b);
its severity depends on how F1b is resolved, and five issues on one draft at once reads as a pile-on (Maintainer
seat). Read, not executed; the BIP32 step is executed in seats-2026-12-05/derivation-f2f3 (bip32_demo). -->

**Title:** Break-glass Lane 2: the `N_reveal` wait does not stop a front-run, because Lane 4 accepts the revealed keys

Prepared with Claude (Anthropic, Opus 5.5) for cafebedouin.

**[Possible bug] Keep committed boxes out of Lane 4 until their reveal is included**

§3 says the `N_reveal` wait is there "so no mempool observer can front-run the reveal" (Lane 2, step 1). The reveal
publishes `(k_429, c_429)`, and §3 has every node derive the swept keys from them, so the keys are public as soon as
the reveal is broadcast. Lane 4 accepts any legacy input "NOT using Lanes 1-3" with an ordinary signature. So while
the reveal is unconfirmed, an observer can sign a Lane 4 drip of a box it sweeps. If a miner takes the drip first, the
reveal fails as a double spend, and the drip's change box has an id the commit does not cover. The wait stops a rival
Lane 2 commit; it does not stop this.

§3 calls every `429'` address "permanently exposed" after a reveal. It does not say the exposure is classical: anyone,
not only a quantum computer, can then derive the private keys.

What would make this wrong: a rule that keeps a committed box out of Lane 4 before its reveal is included. §3 has none,
and the commit's Merkle root does not tell a node which boxes it covers.

Recommended: have the commit list the box ids it covers, and have Lane 4 alone refuse a listed box from the commit's
maturity until the reveal is included or a short expiry passes. Scoping it to Lane 4 bounds the cost. Commits carry
no proof of ownership, so anyone could list anyone's boxes, but that would only pause drips for the expiry, never a
Lane 1 or Lane 3 rescue. Until then, an owner can send the reveal straight to a miner, which needs trust but no rule
change.
