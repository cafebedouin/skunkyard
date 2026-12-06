# PREREGISTRATION — census-2026: an independent UTXO census at height 1,931,740, against a published one

Frozen before any box of the unspent set at or near 1,931,740 has been read. Recon before freezing was limited to:
the published census's script, report and snapshot (a-shannon/ergo-quantum-vault at `0c6114e`, files
`scripts/ergo-mainnet-pq-census.mjs`, `docs/MAINNET-PQ-EXPOSURE-CENSUS-2026.md`,
`docs/MAINNET-PQ-CENSUS-2026-SNAPSHOT.json`, read in full or in head); this repo's `q1/Scan.scala` classifier and
`research/agents/census/utxo.py`; the explorer's `/info` (tip 1,931,975 at 2026-12-05) and the field shape of one
block's inputs and of one two-block unspent-stream response (heights 1,931,700-1,931,701).

## The claim tested, what counts against it, what a reviewer without the frame finds

- **Claim.** None of the repo's framework claims. This is a measurement replication: does a census correct by
  construction (every box summed, the total checked against the genesis supply) reproduce the published figures at
  the published height? `research/pq/DECISIONS.md` names "census tables from others" as the program's external
  check; this run is that check, in the direction that has arrived (theirs against ours).
- **The published figures under test** (all at height 1,931,740):
  1. plain P2PK (`0008cd<33B>`) **77,810,269.120 ERG**, **93.02 %** of non-protocol ERG;
  2. non-protocol ERG **83,650,693.792**; non-protocol contracts **5,840,424.672**;
  3. original emission box **759,279.000**; EIP-27 re-emission **12,986,574.336**; pay-to-reemission **343,376.872**;
  4. **145,091** non-empty P2PK addresses; top 20 P2PK addresses **19,942,970.92 ERG**; top 100 **36.08 M**;
     top 1,000 **59.80 M**; 9,922 addresses at ≥ 363.7 ERG hold **96.69 %** of P2PK;
  5. the top P2PK address holds **5,315,682 ERG** in **22 boxes**, one of them **5,266,624 ERG**; ranks 2 and 3 are
     spread over **1,835** and **227** boxes.
- **Predictions from the static read, written before the data** (they are what this run can falsify):
  - P1. Their P2PK figure is a residual, `MAX_SUPPLY − original emission − ErgoWatch contracts supply`, and ErgoWatch's
    contracts supply excludes the foundation address (id 33). So **the foundation box's ERG, if any remains, and any
    other non-P2PK value ErgoWatch does not count as a contract, are inside their "plain P2PK"**. Their residual
    should exceed the measured `0008cd` sum by exactly those components.
  - P2. Their "supply conservation, 0 nanoERG discrepancy" check is algebraically an identity (it reduces to
    `reemission box == ErgoWatch's reemission balance`); it cannot detect a misclassification. Checked by algebra,
    reported, not measured.
  - P3. Their per-address box counts come from a node call capped at 100 boxes (`limit=100`); the 1,835 and 227
    counts are not produced by the published script. We count them; a match or a miss is reported either way.
  - P4. The headline survives: plain P2PK is above 90 % of non-protocol ERG.
- **Counts against the published figures:** a difference above 1 ERG between their figure and ours that the named
  components (P1) do not account for to within 1 ERG. **Counts against our census (run VOID):** the reconstructed set
  does not sum to the genesis supply 97,739,925 ERG to the nanoERG (Q1's invariant, which includes the 1-ERG
  no-premine box), or the original-emission box value at 1,931,740 differs from the value in that block's coinbase
  output.
- **Frame-less counterfactual:** any analyst with an explorer would walk the unspent set and classify scripts; nothing
  here depends on this repo's apparatus. The value is that the walk is complete and checked, not that it is clever.

## Subject and objects

Ergo mainnet, the unspent set as it stood after block 1,931,740 (block id from their snapshot
`d370ac0f…663a`, to be checked against the explorer). Objects: every unspent box at that height, as
`(boxId, value, ergoTree, creationHeight, inclusion height, token count)`.

## Method

1. Record the tip, T0. Walk `/boxes/unspent/stream?minHeight=a&maxHeight=b` over 0..1,931,740 in ranges of 1,536
   blocks (the mirror's cap), each raw response gzipped under `raw/` (git-ignored) with its fetch time. Capture:
   `out/walk.log`.
2. Record the tip, T1, after the last range. Fetch every block 1,931,741..T1. Every input whose producing transaction
   is not in those blocks was created at or below 1,931,740; add it to the set (value from the input; tree from its
   address, decoded with the checksum verified; creation height looked up per box). Boxes created at or below
   1,931,740 and spent before 1,931,741 are, correctly, in neither list. Dedup by box id. Capture: `out/restore.json`.
3. Classify each distinct tree with `Classify.scala` against the reference jar `ergo-6.0.8.jar`
   (sha256 `e1269f3c9b1c75d29f1f1bded720101792db41118757016123de113668353346`), using `q1/Scan.scala`'s rules
   unchanged: protocol (emission, foundation, re-emission, pay-to-reemission, genesis ids), p2pk, mining_reward, p2sh,
   p2pk_other, p2s_with_key, p2s_no_key, unparseable. Capture: `out/classes.tsv`.
4. Aggregate: totals by category; P2PK grouped by key (one key = one address); top-N; boxes per top address; the
   largest box per top address; age buckets as Q1. Capture: `out/RESULT-raw.txt`.

## Controls (all must pass or the run is VOID)

- **Supply invariant:** the set sums to 97,739,925.000000000 ERG. Under a correct walk and restore this passes with
  probability 1; a miss means a box is missing or doubled.
- **Positive control:** the emission box's value equals the coinbase emission output of block 1,931,740
  (their 759,279.000 is that output; we read it ourselves).
- **Restore control:** the restored inputs number at least the inputs of blocks 1,931,741..T1 created at or below
  1,931,740 that were spent before their range was read; reported as a count, and the invariant is its check.
- **Classifier control:** the classifier, run on the Q1 template bytes it derives (the emission, foundation and
  reward templates), returns their own categories; a P2PK tree returns p2pk.

## What is not tested

Exposure off-chain (xpubs, keys revealed by spends of hash-protected scripts) and who owns an address (the
"exchange" labels are ErgoWatch's tracklist, not checked here).
