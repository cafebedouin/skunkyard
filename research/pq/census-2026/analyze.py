"""census-2026 steps 2-4: restore the boxes spent after H, compact, classify every distinct tree, aggregate.

Usage: python analyze.py restore      (needs out/walk-meta.json; writes out/restore.json)
       python analyze.py compact      (walk + restore -> work/boxes.tsv.gz and work/trees.txt)
       python analyze.py report       (needs work/classes.tsv from Classify.scala; writes out/RESULT-raw.txt,
                                       out/summary.json)
"""
import collections, gzip, hashlib, json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "agents", "census"))
import explorer as X  # noqa: E402
import utxo as U  # noqa: E402
import trees as TR  # noqa: E402

X.RAW = os.path.join(HERE, "raw", "api")
RAWU = os.environ.get("CENSUS_RAWU", os.path.join(HERE, "raw", "unspent"))
OUT = os.environ.get("CENSUS_OUT", os.path.join(HERE, "out"))
WORK = os.environ.get("CENSUS_WORK", os.path.join(HERE, "work"))
NANO = 10 ** 9
GENESIS_SUPPLY = 97_739_925 * NANO
NO_PREMINE_ID = "b8ce8cfe331e5eadfb0783bdc375c94413433f65e1e45857d71550d42e4d83bd"
BANK_NFT = "7d672d1def471720ca5782fd6473e47e796d9ac0c138d9911346f118b2f6d9d9"
THRESHOLDS = [131400, 262800, 525600, 788400, 1051200]
AGE_LABELS = ["<131400", "131400-262799", "262800-525599", "525600-788399", "788400-1051199", ">=1051200"]
B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"


def meta():
    with open(os.path.join(OUT, "walk-meta.json")) as f:
        return json.load(f)


def b58decode(s):
    n = 0
    for ch in s:
        n = n * 58 + B58.index(ch)
    raw = n.to_bytes((n.bit_length() + 7) // 8, "big")
    return b"\x00" * (len(s) - len(s.lstrip("1"))) + raw


def tree_from_address(addr):
    """Ergo address -> ErgoTree hex, checksum verified (blake2b256 of prefix+content, first 4 bytes)."""
    b = b58decode(addr)
    body, chk = b[:-4], b[-4:]
    if hashlib.blake2b(body, digest_size=32).digest()[:4] != chk:
        raise ValueError("bad checksum: " + addr)
    kind, content = body[0] & 0x0F, body[1:]
    if kind == 1:
        return "0008cd" + content.hex()
    if kind == 3:
        return content.hex()
    if kind == 2:
        return "p2sh:" + content.hex()  # the tree is the P2SH template around this hash; compared loosely
    raise ValueError("unknown address type %d" % kind)


def walked_boxes():
    for name in sorted(os.listdir(RAWU)):
        if not name.endswith(".json.gz"):
            continue
        _, boxes = U.read_range(os.path.join(RAWU, name))
        if isinstance(boxes, dict):
            boxes = [boxes]
        for b in boxes:
            yield b


def restore():
    m = meta()
    H, T1 = m["H"], m["T1"]
    ids = set()
    n = 0
    for b in walked_boxes():
        ids.add(b["boxId"])
        n += 1
    print(f"walked boxes {n}, distinct {len(ids)}", flush=True)
    need = T1 - H
    blocks, off = {}, 0
    while len(blocks) < need:
        page = X.get(f"/blocks?offset={off}&limit=100&sortBy=height&sortDirection=desc", cache=False)
        for it in page["items"]:
            if H < it["height"] <= T1:
                blocks[it["height"]] = it["id"]
        if page["items"][-1]["height"] <= H:
            break
        off += 100
    assert sorted(blocks) == list(range(H + 1, T1 + 1)), "block heights missing"
    txs_after, inputs = set(), []
    for h in range(H + 1, T1 + 1):
        blk = X.get(f"/blocks/{blocks[h]}")["block"]
        assert blk["header"]["height"] == h
        for tx in blk["blockTransactions"]:
            txs_after.add(tx["id"])
            for i in tx["inputs"]:
                inputs.append((h, i))
    added, from_after, already, checks = [], 0, 0, collections.Counter()
    for h, i in inputs:
        if i["outputTransactionId"] in txs_after:
            from_after += 1
            continue
        if i["id"] in ids:
            already += 1
            continue
        box = X.get(f"/boxes/{i['id']}")
        assert box["settlementHeight"] <= H, (i["id"], box["settlementHeight"])
        assert box["value"] == i["value"]
        t_addr = tree_from_address(i["address"])
        checks["tree==address" if t_addr == box["ergoTree"] or t_addr.startswith("p2sh:") else "tree!=address"] += 1
        added.append(box)
        ids.add(i["id"])
    res = {"H": H, "T1": T1, "blocks": len(blocks), "inputs": len(inputs), "inputs_created_after_H": from_after,
           "inputs_already_walked": already, "restored": len(added), "checks": checks,
           "restored_value_nano": sum(b["value"] for b in added), "boxes": added}
    with open(os.path.join(OUT, "restore.json"), "w") as f:
        json.dump(res, f)
    print(json.dumps({k: v for k, v in res.items() if k != "boxes"}), flush=True)


def compact():
    """One line per box: id, value, tree index, creationHeight, settlementHeight, token count, bank flag, template."""
    os.makedirs(WORK, exist_ok=True)
    with open(os.path.join(OUT, "restore.json")) as f:
        rest = json.load(f)["boxes"]
    tree_ix, seen, dup = {}, set(), 0
    with gzip.open(os.path.join(WORK, "boxes.tsv.gz"), "wt") as out:
        def emit(b, src):
            nonlocal dup
            if b["boxId"] in seen:
                dup += 1
                return
            seen.add(b["boxId"])
            t = b["ergoTree"]
            ix = tree_ix.setdefault(t, len(tree_ix))
            toks = b.get("assets") or []
            bank = int(any(a["tokenId"] == BANK_NFT for a in toks))
            th = b.get("ergoTreeTemplateHash")
            if not th and not t.startswith("0008cd"):
                try:
                    th = TR.template_hash(t)
                except (ValueError, IndexError):
                    th = "unparsed"
            out.write(f"{b['boxId']}\t{b['value']}\t{ix}\t{b['creationHeight']}\t{b['settlementHeight']}\t"
                      f"{len(toks)}\t{bank}\t{th or 'p2pk'}\t{src}\n")
        for b in walked_boxes():
            emit(b, "w")
        for b in rest:
            emit(b, "r")
        gp = os.path.join(OUT, "genesis.json")
        if os.path.exists(gp):  # height-0 boxes: the explorer's stream starts at height 1
            with open(gp) as f:
                for b in json.load(f)["boxes"]:
                    emit(b, "g")
    with open(os.path.join(WORK, "trees.txt"), "w") as f:
        for t, _ in sorted(tree_ix.items(), key=lambda kv: kv[1]):
            f.write(t + "\n")
    print(f"boxes {len(seen)}, duplicates dropped {dup}, distinct trees {len(tree_ix)}")


def boxes():
    with gzip.open(os.path.join(WORK, "boxes.tsv.gz"), "rt") as f:
        for line in f:
            bid, v, ix, ch, sh, nt, bank, th, src = line.rstrip("\n").split("\t")
            yield bid, int(v), int(ix), int(ch), int(sh), int(nt), bank == "1", th, src


def erg(n):
    return f"{n / NANO:,.9f}"


def report():
    m = meta()
    H = m["H"]
    trees, cls = [], []
    with open(os.path.join(WORK, "trees.txt")) as f:
        trees = [x.rstrip("\n") for x in f]
    byhex = {}
    with open(os.path.join(WORK, "classes.tsv")) as f:
        for line in f:
            t, c, why = line.rstrip("\n").split("\t")
            byhex[t] = (c, why)
    cls = [byhex[t] for t in trees]
    cat = collections.defaultdict(lambda: [0, 0])
    proto = collections.defaultdict(lambda: [0, 0])
    p2pk = collections.defaultdict(lambda: [0, 0, 0, 10 ** 12])  # tree ix -> nano, boxes, max box, min creation
    p2pk_vals = []
    age = collections.defaultdict(lambda: [[0, 0] for _ in range(len(THRESHOLDS) + 1)])
    reasons = collections.Counter()
    tpl = collections.defaultdict(lambda: [0, 0, None, None])
    total, nbox, maxh, bank, src = 0, 0, 0, None, collections.Counter()
    for bid, v, ix, ch, sh, nt, isbank, th, s in boxes():
        c, why = cls[ix]
        if bid == NO_PREMINE_ID:
            c, why = "protocol", "no_premine_proof"
        if c == "protocol":
            proto[why][0] += 1
            proto[why][1] += v
        cat[c][0] += 1
        cat[c][1] += v
        if c == "p2s_with_key":
            reasons[why] += v
        if c == "p2pk":
            r = p2pk[ix]
            r[0] += v; r[1] += 1; r[2] = max(r[2], v); r[3] = min(r[3], ch)
            p2pk_vals.append(v)
        elif c != "protocol":
            r = tpl[th]
            r[0] += 1; r[1] += v; r[2] = c; r[3] = r[3] if r[3] is not None else ix
        if isbank:
            bank = (bid, v)
        a = H - ch
        k = sum(1 for x in THRESHOLDS if a >= x)
        age[c][k][0] += 1
        age[c][k][1] += v
        total += v
        nbox += 1
        maxh = max(maxh, sh)
        src[s] += 1
    lines = []
    P = lines.append
    P(f"# census-2026 at H={H}; explorer {m['explorer']}; walk T0={m['T0']} T1={m['T1']}; boxes by source {dict(src)}")
    P(f"boxes {nbox:,}; total {erg(total)} ERG; genesis supply {erg(GENESIS_SUPPLY)}; "
      f"invariant {'PASS' if total == GENESIS_SUPPLY else 'FAIL diff ' + str(total - GENESIS_SUPPLY) + ' nanoERG'}")
    P(f"max settlement height among boxes: {maxh} (must be <= {H})")
    protocol_nano = cat["protocol"][1]
    nonproto = total - protocol_nano
    P("")
    P(f"{'category':16}{'boxes':>12}{'ERG':>26}{'pct_supply':>12}{'pct_ex_protocol':>17}")
    for c in ["p2pk", "p2pk_other", "mining_reward", "p2s_with_key", "p2s_no_key", "p2sh", "unparseable", "protocol"]:
        n, v = cat.get(c, [0, 0])
        pe = f"{100 * v / nonproto:.4f}" if c != "protocol" else "-"
        P(f"{c:16}{n:>12,}{erg(v):>26}{100 * v / total:>12.4f}{pe:>17}")
    exposed = sum(cat[c][1] for c in ["p2pk", "p2pk_other", "mining_reward", "p2s_with_key"])
    P(f"{'EXPOSED':16}{'':>12}{erg(exposed):>26}{100 * exposed / total:>12.4f}{100 * exposed / nonproto:>17.4f}")
    P("")
    P("protocol boxes: " + "; ".join(f"{k} {n} box(es) {erg(v)}" for k, (n, v) in sorted(proto.items())))
    P("p2s_with_key by reason: " + "; ".join(f"{k} {erg(v)}" for k, v in reasons.most_common()))
    P("")
    pub_excl = sum(proto[k][1] for k in ["emission", "reemission", "pay_to_reemission"])
    pub_nonproto = total - 1 * NANO - pub_excl
    P("published definition of non-protocol (total - 1 ERG - emission - reemission - pay-to-reemission): "
      f"{erg(pub_nonproto)}")
    P(f"  measured plain p2pk share of it: {100 * cat['p2pk'][1] / pub_nonproto:.4f} %")
    P(f"  published residual 'p2pk' minus measured p2pk: {erg(77_810_269_120_000_000 - cat['p2pk'][1])} ERG "
      "(published 77,810,269.120 is quoted to the milli-ERG)")
    rows = sorted(p2pk.items(), key=lambda kv: -kv[1][0])
    tot_p2pk = cat["p2pk"][1]
    P("")
    P(f"non-empty P2PK keys: {len(rows):,}")
    for n in [1, 3, 10, 20, 50, 100, 500, 1000, 9922]:
        s = sum(r[1][0] for r in rows[:n])
        P(f"  top {n:>5}: {erg(s):>26} ERG  {100 * s / tot_p2pk:.4f} % of p2pk")
    ge = [r for r in rows if r[1][0] >= int(363.7 * NANO)]
    P(f"  keys >= 363.7 ERG: {len(ge):,} holding {100 * sum(r[1][0] for r in ge) / tot_p2pk:.4f} %")
    P("  top 5 keys: key prefix | ERG | boxes | largest box ERG | oldest creationHeight")
    for ix, (v, n, mx, mc) in rows[:5]:
        P(f"    {trees[ix][6:22]}… | {erg(v)} | {n:,} | {erg(mx)} | {mc}")
    p2pk_vals.sort(reverse=True)
    acc, marks, out, cover = 0, [0.5, 0.9, 0.99, 0.999], [], {}
    for i, v in enumerate(p2pk_vals):
        acc += v
        while marks and acc >= marks[0] * tot_p2pk:
            cover[str(marks[0])] = i + 1
            out.append(f"{marks.pop(0) * 100:g} % of P2PK ERG in the largest {i + 1:,} boxes")
    P("  value coverage: " + "; ".join(out) + f"; all {len(p2pk_vals):,} boxes")
    dust = sum(1 for v in p2pk_vals if v < NANO // 100)
    P(f"  P2PK boxes under 0.01 ERG: {dust:,}")
    P("")
    P("age buckets (H - creationHeight), p2pk: " + " | ".join(
        f"{lab}: {n:,} boxes {erg(v)}" for lab, (n, v) in zip(AGE_LABELS, age["p2pk"])))
    P("")
    try:
        import names as NM
        nm = lambda th: NM.name(th)["name"]  # noqa: E731
    except Exception:  # noqa: BLE001
        nm = lambda th: "?"  # noqa: E731
    P(f"SigmaUSD bank box (holds {BANK_NFT[:12]}…): " + (f"{bank[0][:16]}… {erg(bank[1])} ERG" if bank else "not found"))
    P("top 25 non-P2PK, non-protocol templates by ERG: template | category | boxes | ERG | name | tree prefix")
    for th, (n, v, c, ix) in sorted(tpl.items(), key=lambda kv: -kv[1][1])[:25]:
        P(f"  {th[:12]} | {c} | {n:,} | {erg(v)} | {nm(th)} | {trees[ix][:24]}")
    txt = "\n".join(lines) + "\n"
    with open(os.path.join(OUT, "RESULT-raw.txt"), "w") as f:
        f.write(txt)
    summ = {"H": H, "total_nano": total, "boxes": nbox, "cat": dict(cat), "protocol": dict(proto),
            "p2pk_keys": len(rows), "top": [[trees[ix], v, n, mx, mc] for ix, (v, n, mx, mc) in rows[:100]],
            "p2pk_boxes": len(p2pk_vals), "p2pk_cover": cover, "p2pk_dust_under_0_01": dust}
    with open(os.path.join(OUT, "summary.json"), "w") as f:
        json.dump(summ, f)
    print(txt)


if __name__ == "__main__":
    {"restore": restore, "compact": compact, "report": report}[sys.argv[1]]()
