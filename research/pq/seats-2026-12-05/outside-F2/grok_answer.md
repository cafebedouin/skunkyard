I'll read the five specified files and check the draft against them.

The mempool race is real, and the loss bound is wrong. `PR_DESCRIPTION.md` and `THREAD.md` do not state or answer any of it.

## Task A

`PR_DESCRIPTION.md` is only the unopened-PR note (lines 1–3). `THREAD.md` is empty (lines 1–3). Nothing there covers the race, Lane 4, or the trade-off text. The spec under `extra/` does already say the one-shot and linkability parts. It does not mention a post-broadcast race or Lane 4.

Spec, lines 55–56: "Once `(k_429, c_429)` is revealed on chain, every legacy `429'` address of that wallet is permanently exposed; owners MUST commit ALL remaining `429'` boxes in one atomic batch before revealing." Line 57: "Links all `429'` accounts/addresses belonging to the same seed." Line 52 only claims the wait stops a mempool observer front-running the reveal, which is the preimage-hiding window, not the race after the reveal is broadcast.

| Claim | Verdict | Where | When it would not hold |
|---|---|---|---|
| Reveal publishes `(k_429, c_429)` | CONFIRMED | Spec line 53 | If the reveal carried only a proof or a commitment. It publishes the pair. |
| From that pair, ordinary BIP32 yields the private key of every `m/44'/429'/a'/0/i`, with no quantum break | CONFIRMED | Spec lines 48 and 54. Hardened `account'` then non-hardened `/0/index`. Forward HMAC-SHA512 plus scalar mul. | Paths outside that subtree (spec line 57, pre-EIP-3). Unknown `(account, index)` still has to be searched. The index space is open, so "every" means "any path the attacker tries," not a precomputed list. |
| The spec already calls the reveal one-shot and linking | CONFIRMED | Spec lines 55–57 | — |
| It never says those keys are classically spendable, nor that Lane 4 still takes an ordinary signature on them | CONFIRMED as a wording gap | Lane 4 quote matches spec line 70. Ordinary Schnorr is spec lines 16–18. Line 55 says "permanently exposed," not "classically spendable" and not Lane 4. | A reader who treats a revealed xprv plus "permanently exposed" as already saying classical theft. That reading still does not reach Lane 4. |
| Lane 4 still accepts those keys | CONFIRMED only inside the rule's scope | Spec lines 38 and 70 | Boxes with canonical inclusion height `>= H_act` are outside the four lanes. They are ordinary full spends, not Lane 4. |
| Unconfirmed reveal lets anyone sign a Lane 4 drip of a swept box; if that drip is mined first, the box id changes, the Merkle leaf misses, and the sweep fails | CONFIRMED | Commit leaf is `(boxId, pqDestHash)` inside `C` (spec line 51). Reveal also publishes `(account_j, index_j)` (line 53). UTXO spend consumes the id. | If the sweep were bound to the key or the script instead of `boxId`, or if the preimage were not gossiped before inclusion. |
| Owner must commit again and wait another `N_reveal` with the keys already public | CONFIRMED | `C` binds the Merkle root to `(k_429, c_429)` (line 51). A new id needs a new preimage. A broadcast reveal stays public even if replaced. | If a later reveal could reuse the same commit over a replaced set. The spec has no such rule. |
| Each round costs the owner up to `D_max` per box | WRONG as a standing bound | `N_reveal` example is 20 blocks (line 52). `P_drip` example is 720 (line 70). The value check is line 72. | It would hold only if the remainder stayed inside Lane 4 and another full `D_max` were available on every retry. Under the written age rule, one drip ages a new box and the 20-block retry is inside the 720-block wait. Under the height rule below, the first drip does not cost `D_max`. It unlocks the rest. |
| After inclusion, a missed box can be dripped by anyone | CONFIRMED for inclusion height `< H_act` | Lines 38, 70, 53 | Not for a box the batch actually spent. "Anyone" means anyone who saw `(k_429, c_429)` and the path. |
| A coin later paid to an old address can be dripped | WRONG | Line 38 restricts the lanes to inclusion height `< H_act` | It would be right if every plain `0008cd` box were in scope at any height. As written, a later receipt is a normal Schnorr spend of the full value. |
| Change-box scope lets the box be taken whole | WRONG for one large in-scope input | Lines 71–73 require `OUTPUTS(0)` to keep `value - D_max - feeCap` on the same `propositionBytes` | The full take is real if several same-script inputs share one `OUTPUTS(0)` (the bound is per input, not the sum), if `feeCap` is left unbounded (it is never defined; Lane 1 only says "bounded"), or if the change box falls out of the height gate. A single large in-scope input does not fail the inequality. Repeated drips also drain it eventually. That is the behavior line 74 states, not a one-transaction bypass. |
| §3 has no rule that turns Lane 4 off for a revealed `429'` node, and a node cannot enumerate that node | CONFIRMED | No exclusion in §3. Lines 53–54 take attacker-supplied indices. Hardened account plus a free index is not a set a block validator can scan. | False if consensus bounded the gap, or if the commit carried an explicit box-id set (the fix the comment asks for). |
| A Merkle root alone gives a node no box to refuse | CONFIRMED | Line 51 publishes `C`, and the root is inside the preimage. Box ids appear at reveal. | False if the commit transaction also listed the leaves. |

The comment asks no question. Its recommendation assumes a cleartext list plus a lock from commit maturity until reveal or expiry. That lock is not in the spec.

## Task B

Four defects the comment does not mention:

1. **Blocking.** Spec line 38 applies the lanes only when `inclusionHeight < H_act`. Lines 71–72 put the unspent remainder on a same-script change box created in the drip block, so that box's inclusion height is `>= H_act`. The next spend is an ordinary full Schnorr spend. One drip, then the rest. The `~74x` slowdown in line 69 does not survive the first capped spend. It would not hold if change were required to inherit the ancestor's pre-`H_act` origin and the cap applied to that descendant.

2. **Blocking.** Spec lines 51–54 let any party who knows `(k_429, c_429)` form a new `C` over the same boxes and their own `pqDestHash`, wait `N_reveal`, and take 100% on Lane 2. Nothing binds the secret to the first committer. Missed boxes and any box still under the height gate can be redirected in full. The comment only prices a Lane 4 drip. The lock it proposes would cover this only for ids on the owner's list, and only if a second Lane 2 commit is one of the refused lanes.

3. **Should-fix.** Line 54 verifies only hardened `account'` plus `/0/index`. Standard EIP-3 change addresses are `m/44'/429'/a'/1/i`. The same reveal derives those keys, and lines 55–56 tell the owner to commit every `429'` box, but this verifier cannot accept the change chain. There is no chain field in `(account_j, index_j)`. Adding a chain bit would remove the hole. It would remain for any path the verifier still does not enumerate.

4. **Should-fix.** Same-script multi-input accounting on lines 71–73 checks each input against one `OUTPUTS(0)`. For equal scripts the output only has to clear `max(value_i - D_max - feeCap)`, so every extra input can leave in full. `feeCap` is also undefined, so the single-input floor can be driven to zero if the fee is unbounded. Distinct per-input change, or one summed same-script remainder, plus a numeric fee cap, closes it. The height-escape bug is independent and still fatal if this is fixed alone.

Storage-rent bypass is already open item 3 (spec line 82). Not counted.

## Task C

- The useful part is the broadcast-to-inclusion window: `N_reveal` hides the preimage only until the reveal transaction is gossiped, and the leaf is a `boxId`, so a competing spend gives the swept box a new id and kills that commit while `(k_429, c_429)` is already public.
- Noise: the Claude credit line, and "see the Lane 4 issues," which names no rule and no transaction shape.
- Overstated: "each round costs up to `D_max`," "later coins can be dripped," and "change-box scope takes it whole." The first understates a full drain via the height gate, or overstates repeat drips inside a 20-block retry against a 720-block period. Later receipts are outside line 38. The three output bullets do not, by themselves, let one large in-scope box out in one spend.
- Saying in the trade-offs that a reveal is classical compromise, that wallets must retire those addresses, and that later receipts are unprotected, is the right small edit. Lines 55–57 already say "permanently exposed," one-shot, and linkability. They do not say to stop paying those addresses.
- A cleartext box-id list plus "refuse every other lane until this reveal or an expiry" is the right class of fix for the race, and a warning alone will not fix it. As written it is too loose. Box ids are public, so an unsigned list is a freeze. "From the commit's maturity" can be read as starting at `h_c + N_reveal`, which is the moment the secret hits the mempool. Expiry has no length. The lock has to be authenticated as a later open of this `C`, refuse a second Lane 2 as well as Lane 4, and it still does nothing for boxes left off the list.
- The single change that would make the comment useful: replace the `D_max`-per-round bound and the dangling Lane 4 line with the two consensus holes above (change minted at `>= H_act` leaves the rule; a second Lane 2 commit takes 100%), and state the loss as the whole balance unless those are closed.
