# Research topic: post-quantum readiness, measured

Opened 2026-10-01. Files still at their original paths until the publication commit moves them here (`PROGRAM.md`,
rule 7): `SCOPE.md`, `LITERATURE.md`, `q1/`, `q2/`, `notes/`, `posts/`.

## Heilmeier

- **What.** Measure, on Ergo's own chain and script, the two things a post-quantum plan needs and nobody had
  measured: how much value sits under keys a discrete-log-breaking machine can already see, and what a hash-based
  spending path costs in ErgoTree as it is.
- **Today, and its limits.** The written record is a 2020 forum thread that asked for sizes and got none, docs that
  call hash-based schemes premature, and an unconfirmed "10x to 100x" capacity figure. Bitcoin has six independent
  exposure censuses; Ergo had none.
- **What is new.** A UTXO census correct by construction (recomputed tree, supply invariant) that anyone can run; a
  WOTS verifier in plain ErgoScript executed on an unmodified 6.0 node; and the node's fixed per-transaction cost
  identified as what sets the capacity ratio.
- **Who cares.** Holders (what to do before a machine exists: today, nothing but choose a lock type); wallet teams
  (what a hash-based or hash-hidden lock needs from them); maintainers (whether a native verifier opcode is worth a
  soft fork, with numbers).
- **Risks.** The census is at a 2022 height until the node syncs; the capacity figures are derived from one
  transaction shape; the verifier has single-input binding, no domain separation and one-time keys; external
  timelines are deliberately not re-estimated here.
- **Cost.** One person and a model; a local node; the peeryard rig.
- **Checks.** Each question has a result file quoting printed output; outward text passes the seats; independent
  census tables from other nodes are the external check.

## Questions and status

| | Question | Status | Result |
|---|---|---|---|
| Q1 | Exposure, measured from the chain | dry run at height 753,934; final run waits on sync; EIP-27 classification check pending | `q1/RESULT.md` |
| Q2 | Can a hash-based signature be verified in ErgoTree today | yes; executed on a devnet at block version 4; compact variant measured | `q2/RESULT.md` |
| Q3 | The migration path | design note not written; the forum post's options section is its first draft | `posts/` |

## Findings so far

1. A P2PK address is the key; at height 753,934, 96.5% of non-protocol ERG sat under a script containing a key,
   95.9% as plain P2PK; P2SH held nothing. (`q1/`)
2. A WOTS n=32 w=16 spend is accepted by `ergo-6.0.6` at block version 4 and a corrupted one rejected; 4,488 bytes;
   node cost about 50,100 under devnet parameters. The compact form is 3,003 bytes at the same cost. (`q2/`)
3. The node charges 10,000 plus per-input and per-output costs before any script runs, so single-input P2PK spends
   are cost-bound at about 596 per block and WOTS at about 153: 3.9x, rising to about 15x per input when P2PK spends
   batch. The 97x script-cost ratio is not a capacity ratio. (`q2/RESULT.md`)
4. Hashing is 6.9% of the WOTS n=32 w=16 script cost and 9.4% at w=256, measured by swapping the hash out; over 90%
   is interpretation. (`q2/hash-share/`, `q2/README.md`)
5. One P2SH address, three box scripts: sigmastate-js (var 126) and Fleet (var 1) forms spend on a 6.0.6 node;
   the sigma-rust (ergo-lib-wasm 0.28.0) form is rejected by the node with a ClassCastException, so a box a
   sigma-rust payer writes for a P2SH address cannot be spent by any prover. (`skunks/oneshot/RESULT.md`,
   "P2SH forms on a node")
6. Wallet side: Nautilus does not avoid address reuse by default, which does not matter for exposure on Ergo; no
   SDK ships a P2SH spending path; Fleet can set context extensions; sigmastate-js evaluates everything the node does.
   (`notes/`)

## Open

The decision tree for what follows is preregistered in `DECISIONS.md`. The skunk born from finding 2 is
`skunks/oneshot/`.

## Companion files (added 2026-10-25)

- `EIP-GROUNDWORK.md`: what a votable post-quantum EIP needs against what exists here, with pointers; the legacy-coins section.
- `LANDSCAPE.md`: other chains' programs checked against their own pages, and what each settles that an Ergo EIP author can reuse.
- `rent/`: storage rent against the exposed-key stock (preregistered, measured at height 1,902,073).
- `ROADMAP.md`, `DECISIONS.md`: the line's order of work and its preregistered decision nodes.

## Added 2026-12-05: a census check, a threat matrix, the rescue and the grace window

Read against a-shannon/ergo-quantum-vault at `0c6114e` (a zero-fork vault toolkit with draft EIPs).

- `census-2026/`: the unspent set rebuilt at height 1,931,740 (3,123,191 boxes, summing to the genesis supply to the
  nanoERG) against that repository's published census. Its figures hold: plain P2PK 77,810,268.565 ERG (93.02 % of
  non-protocol ERG), and the box counts it gives for the largest keys are exact.
- `rule-b-crosscheck/`: its Rule B derivation draft reproduces option B's vectors (topic 5385); its §2.4 `expand` text
  describes a different function from its code and its own vector.
- `threat-model/`: attackers × exposures × defences, preregistered and filled from the census, with findings against
  the draft break-glass rule (one executed in `lane4/`).
- `rescue/`: which BIP32 node a seed-knowledge rescue may reveal (`reveal_rule.py`), SHA-512 measured in ErgoScript
  (`sha512/`), and the grace window by rescue shape (`throughput.py`).
- `xpub-interop/`: which extended public key a wallet should export. EIP-3 names `m/44'/429'/0'/0`; an export of
  `m/44'/429'/0'` gives an appkit watcher other addresses (executed with appkit 6.0.1).
- `seats-2026-12-05/`: the review record of the issue drafts in those folders.

Some files cite `LIFECYCLE.md` (thresholds by software lifecycle, written 2026-11-01). That note is not yet on this
branch; the citations are to its trajectory estimates, which are labelled there as secondary sources and guesses.
