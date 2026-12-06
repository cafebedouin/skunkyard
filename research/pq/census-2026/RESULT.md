# census-2026: the unspent set at height 1,931,740, against a-shannon's published census

Preregistered in `PREREGISTRATION.md` (commit `ae85c9e`) before any box was read. Raw output:
`out/RESULT-raw.txt`, `out/summary.json`, `out/restore.json` (git-ignored: `raw/`, `work/`).

## Verdict

**The published figures hold.** Measured at the same height, by a walk that sums to the genesis supply to the
nanoERG, every headline number in the published census agrees with ours. Plain P2PK is 77,810,268.565 ERG against
their 77,810,269.120, a difference of 0.555 ERG. All the differences together come to about 1.44 ERG: the
foundation script's 14 dust boxes, which their subtraction method spreads across its two buckets. The method concern
I raised before the run (P1) is real in principle and does not matter in fact. Corrected here: my earlier
suggestion that their figure might be off was wrong.

## Controls

| control | result |
|---|---|
| supply invariant: the set sums to 97,739,925 ERG | **PASS**, 3,123,191 boxes, 97,739,925.000000000 ERG |
| no box included above 1,931,740 | PASS, max settlement height 1,931,740 |
| emission box = block 1,931,740's coinbase emission output | **PASS**: block `d370ac0f…` (height 1,931,740), transaction 0, output 0 = 759,279.000000000 ERG under the emission tree (`out/emission-control.json`) = the census's emission box |
| classifier on its derived templates | PASS: emission, foundation, reward template and a P2PK tree each classify as themselves (`out/classify.log`) |
| restore | 290 blocks (1,931,741..1,932,030), 12,125 inputs: 9,187 created after H, 139 already walked, 2,799 restored (3,109,248.79 ERG) |

**Amendment (after the first report, 2026-12-05 20:2x; recorded, not hidden).** The first aggregate summed to
97,739,924.000000000, exactly 1 ERG short. The missing box was the genesis no-premine proof (`b8ce8cfe…`, 1 ERG,
`sigmaProp(false)`). The explorer does not index height-0 boxes: its stream refuses `maxHeight = 0` and `/boxes/{id}`
returns nulls. A node's `/utxo/byId` (213.239.193.208:9053) shows the box unspent. A box unspent now was unspent at H,
so it was added as source `g` (`out/genesis.json`); the other two genesis boxes return 404 there (spent). With it the
invariant passes. Two restored boxes (0.012 ERG) have version-3 trees for which the explorer gives a fallback address.
The census reads the tree, not the address, so they are unaffected.

## The numbers (height 1,931,740)

| category | boxes | ERG | % of non-protocol |
|---|---|---|---|
| plain P2PK (`0008cd`) | 3,028,249 | 77,810,268.565 | **93.0181** |
| mining-reward locks | 27,205 | 179,000.531 | 0.2140 |
| other scripts with a key | 26,976 | 2,822,142.040 | 3.3737 |
| scripts with no key | 33,348 | 2,839,274.830 | 3.3942 |
| P2SH | 2 | 0.109 | 0 |
| bare `proveDlog` under another header | 3 | 0.114 | 0 |
| unparseable | 13 | 6.162 | 0 |
| **exposed (a key in the script)** | | **80,811,411.249** | **96.6058** |
| protocol: emission 759,279.000; re-emission 12,986,574.336; pay-to-reemission 343,376.872 (7,378 boxes); foundation 1.442 (14 boxes); no-premine 1.000 | 7,395 | 14,089,232.650 | — |

Keys in scripts other than P2PK, by kind: `proveDlog` constants 2,454,673.65 ERG; keys built at spend time
(`CreateProveDlog`) 364,980.82; DH tuples 2,487.57. One template holds 2,406,950.71 ERG in 2,846 boxes with keys in
the tree (template `44f78dee…`; their census names the largest contract as Rosen Bridge's lock, not checked here).
The SigmaUSD bank holds 1,581,040.41 ERG.

## Against the published figures

| published (their report) | measured | agree? |
|---|---|---|
| plain P2PK 77,810,269.12 | 77,810,268.565 | yes, Δ 0.555 ERG |
| 93.02 % of non-protocol | 93.0181 % | yes |
| non-protocol 83,650,693.792 | 83,650,692.351 + foundation 1.442 = 83,650,693.793 | yes (they count the foundation dust as non-protocol) |
| non-protocol contracts 5,840,424.672 | 5,840,423.786 | yes, Δ 0.886 ERG |
| original emission 759,279.000 | 759,279.000 | exact |
| re-emission 12,986,574.336 | 12,986,574.336 | exact |
| pay-to-reemission 343,376.872 | 343,376.872 | exact |
| 145,091 non-empty P2PK addresses | 145,090 keys | yes, Δ 1 (not traced) |
| top 20: 19,942,970.92 | 19,942,970.918 | exact |
| top 100: 36.08 M; top 1,000: 59.80 M | 36,076,123.41; 59,796,858.84 | yes |
| 9,922 keys ≥ 363.7 ERG hold 96.69 % | 9,922 keys, 96.6924 % | exact |
| rank 1: 5,315,682 ERG in 22 boxes, one of 5,266,624 | 5,315,682.337 in 22 boxes, largest 5,266,624.307 | exact |
| ranks 2 and 3: 1,835 and 227 boxes | 1,835 and 227 boxes | exact |

Predictions:

- **P1.** The residual includes non-P2PK value ErgoWatch does not count as a contract. *True, and immaterial.* The
  foundation's 1.44 ERG is the only such component, and it is split across their two buckets.
- **P2.** Their "0 nanoERG discrepancy" check is an algebraic identity. *Holds by algebra* (it reduces to the
  re-emission box equalling ErgoWatch's balance for it). The census is right anyway; the check just could not have
  shown it.
- **P3.** Their 1,835 and 227 box counts are not produced by their published script, which caps at 100. *The counts
  are right* (measured exactly). Their source for them is not in the script.
- **P4.** P2PK is above 90 % of non-protocol ERG. *Holds* (93.02 %).

## What the census adds for the rest of the work

- **Value coverage.** 50 % of P2PK ERG sits in the largest 245 boxes, 90 % in 10,453, 99 % in 951,888, and all of it
  in 3,028,249. 775,126 P2PK boxes hold under 0.01 ERG.
- **Age (H − creationHeight).** Under 131,400 blocks: 481,451 boxes, 26.16 M ERG. 131,400–262,799: 7.80 M.
  262,800–525,599: 17.18 M. 525,600–788,399: 19.39 M. 788,400–1,051,199: 7.28 M. 1,051,200 or more (rent age,
  unclaimed): 109 boxes, 983.2 ERG. No box left in the stream older than about height 585,000, which is
  consistent with rent collection sweeping old boxes.
- **For the threat matrix**, E1 = 77.81 M ERG in 3.03 M boxes under 145,090 keys; E2 ≈ 3.00 M ERG (mining locks
  0.18 M plus other keyed scripts 2.82 M), and the bank's 1.58 M depends on an oracle; E3 (DH tuples) 2,487.57 ERG;
  E4 (P2SH) 0.109 ERG; E8, the top three keys, hold 9.28 M ERG.

## Limits

The walk moves while it is read; the restore step and the invariant are what make it a snapshot (both pass).
Ownership labels (exchange names) are the published report's, not checked here. Off-chain exposure (exported xpubs)
is not visible to any UTXO census.
