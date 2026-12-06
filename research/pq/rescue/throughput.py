"""SK-131: blocks to move the exposed P2PK set, by rescue shape and share of block space.

Reads ../census-2026/out/summary.json (box counts and value coverage at 1,931,740). Per-input costs:
  - inputCost 2,407 and the per-transaction 13,003 are mainnet parameters (q2/RESULT.md, from ErgoTransaction.scala).
  - proveDlog ~403 a spend (q2/RESULT.md, measured on a devnet; 410 each in a 3-input wallet transaction).
  - WOTS+ n32 w16 script ~45,800 (SCHEME-SIZING.md: measured +18 % over WOTS 39,077); SLH-DSA-SHA2-128s 188,247 (measured).
  - the in-script derivation check ~88,444 + one exp a box (rescue/sha512, measured lower bound for one HMAC-SHA512).
  - the node-rule derivation check: 0 to one more Schnorr-sized check (2,810), an assumption stated as a range.
Block limits: maxBlockCost 8,001,091, maxBlockSize 1,271,009 (explorer /info, 2026-12-05). Cost-bound in every row
(checked below against the size bound with the bytes an input carries). One transaction a block is assumed, so the
13,003 is paid once a block.
Usage: python3 throughput.py   (prints a markdown table and writes throughput.out)
"""
import json, os

HERE = os.path.dirname(os.path.abspath(__file__))
BLOCK_COST, BLOCK_SIZE, TX_FIXED, INPUT_COST, DLOG = 8_001_091, 1_271_009, 13_003, 2_407, 403
SHAPES = [
    # name, marginal cost an input, bytes an input (box id 32 + proof + extension)
    ("node-rule rescue (L1/L2/L4), check free", INPUT_COST + DLOG, 32 + 60),
    ("node-rule rescue, check = one more Schnorr", INPUT_COST + 2 * DLOG + INPUT_COST, 32 + 60 + 70),
    ("rescue checked in script (one HMAC-SHA512 + exp a box)", INPUT_COST + DLOG + 88_444 + 90, 32 + 60 + 40),
    ("a PQ signature on every box: WOTS+ n32 w16", INPUT_COST + 45_800, 32 + 2_144 + 10),
    ("a PQ signature on every box: SLH-DSA-SHA2-128s", INPUT_COST + 188_247, 32 + 7_856 + 10),
]
SHARES = [1.0, 0.5, 0.1]
BLOCKS_A_DAY = 720


def main():
    out = os.environ.get("CENSUS_OUT", os.path.join(HERE, "..", "census-2026", "out"))
    with open(os.path.join(out, "summary.json")) as f:
        s = json.load(f)
    n_all = s["p2pk_boxes"]
    n99 = s["p2pk_cover"]["0.99"]
    lines = [f"P2PK boxes at {s['H']:,}: {n_all:,} (all); {n99:,} hold 99 % of P2PK ERG.", "",
             "| rescue shape | inputs a full block | binding | all boxes, 100 % | 50 % | 10 % | 99 % of value, 10 % |",
             "|---|---|---|---|---|---|---|"]
    for name, c, b in SHAPES:
        by_cost = (BLOCK_COST - TX_FIXED) // c
        by_size = BLOCK_SIZE // b
        per = min(by_cost, by_size)
        bind = "cost" if by_cost <= by_size else "size"
        cells = []
        for sh in SHARES:
            blocks = n_all / (per * sh)
            cells.append(f"{blocks:,.0f} blocks ({blocks / BLOCKS_A_DAY:,.1f} d)")
        b99 = n99 / (per * 0.1)
        lines.append(f"| {name} | {per:,} | {bind} | " + " | ".join(cells) + f" | {b99:,.0f} blocks ({b99 / BLOCKS_A_DAY:,.1f} d) |")
    txt = "\n".join(lines) + "\n"
    with open(os.path.join(HERE, "throughput.out"), "w") as f:
        f.write(txt)
    print(txt)


if __name__ == "__main__":
    main()
