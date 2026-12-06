"""census-2026 step 1: walk the unspent set over heights 0..H through the explorer (reuses U1c's range fetcher).

Usage: python walk.py [H]   (default 1931740). Raw ranges go to research/pq/census-2026/raw/ (git-ignored).
"""
import json, os, sys, time, urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "agents", "census"))
import explorer as X  # noqa: E402
import utxo as U  # noqa: E402

H = int(sys.argv[1]) if len(sys.argv) > 1 else 1931740
U.RAW = os.path.join(HERE, "raw", "unspent")  # fresh cache: U1c's ranges have the same bounds but are stale


def tip():
    with urllib.request.urlopen(X.EXPLORER + "/info", timeout=60) as r:
        return json.load(r)["height"]


def main():
    os.makedirs(os.path.join(HERE, "out"), exist_ok=True)
    t0 = tip()
    started = time.time()
    print(f"T0 tip {t0} at {started:.0f}; walking 0..{H} from {X.EXPLORER}", flush=True)
    ranges = U.walk(H, workers=3, log=lambda s: print(s, flush=True))
    t1 = tip()
    meta = {"H": H, "T0": t0, "T1": t1, "started": started, "ended": time.time(), "explorer": X.EXPLORER,
            "ranges": len(ranges)}
    with open(os.path.join(HERE, "out", "walk-meta.json"), "w") as f:
        json.dump(meta, f, indent=1)
    print(json.dumps(meta), flush=True)


if __name__ == "__main__":
    main()
