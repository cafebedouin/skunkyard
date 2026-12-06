"""Rule B (option B, `ergo-pq/v1`) vectors: this repo's against the draft EIP in a-shannon/ergo-quantum-vault.

Standard library only. Recomputes every vector the draft publishes (its section 4) from the BIP39 test seed, and
computes `expand` both as the draft's section 2.4 writes it and as both implementations compute it.
Usage: python3 crosscheck.py      (exit status 0 when every published vector is reproduced)
"""
import hashlib, hmac, json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
OURS = os.path.join(HERE, "..", "..", "..", "skunks", "pqwallet", "vectors", "derive-B.json")

# the draft EIP's section 4 (a-shannon/ergo-quantum-vault @ 0c6114e, docs/DRAFT-EIP-RULE-B-KEY-DERIVATION.md:96-105)
DRAFT = {
    "root.key": "6fb665e5d01fa298da3586ac1d91c97396920acc43b1661f82d3dd64af8d6a3a",
    "root.chain": "0a352cd486403761c37992c7131ec9cc20618a1352c63431ff13de3bc3f3121c",
    "leaf(0,1,0,0)": "814126ba88dbcd6ffc6ba0e71bb0d816b977bd0c055fac1b945267d5b80bd8e5",
    "vault0 commitment": "e0c3312f15ca107b405ebfc24c1f569aab90f6b21eab7f95f96c84e94feaa66e",
    "leaf(0,2,0,0)": "4c3ed6f350b8d9d6f772f15ca6239096daed02cdb51e94315d443f58be66e87f",
    "expand(leaf(0,2,0,0),slh-dsa-sha2-128s,48)":
        "9b1a103a2e727a557cb3d321f9c36b88dad9242c9c88ab350739cfb78d7ca9f8f8739c94ad3953a3f21d4760a2a7d3e1",
    "scheme 3 schedule root": "eae2740a929f626e61901dae348d8e2f2d26bd0199436f6eca84c303a99bfb88",
}


def h512(k, m):
    return hmac.new(k, m, hashlib.sha512).digest()


def main():
    with open(OURS) as f:
        ours = json.load(f)
    seed = bytes.fromhex(ours["bip39_seed"])
    root = h512(b"ergo-pq/v1", seed)

    def leaf(a, s, u, i):
        k, c = root[:32], root[32:]
        for x in (429, a, s, u, i):
            j = h512(c, b"\x00" + k + (0x80000000 | x).to_bytes(4, "big"))
            k, c = j[:32], j[32:]
        return k

    l2 = leaf(0, 2, 0, 0)
    expand_impl = h512(l2, b"slh-dsa-sha2-128s")[:48]  # both implementations: HMAC-SHA512(leaf, label)[0..n]
    expand_text = h512(l2, b"slh-dsa-sha2-128s" + b"\x00" + (0).to_bytes(4, "big"))[:48]  # the draft's 2.4 text
    computed = {
        "root.key": root[:32].hex(), "root.chain": root[32:].hex(),
        "leaf(0,1,0,0)": leaf(0, 1, 0, 0).hex(),
        "vault0 commitment": ours["wotsplus_vault"][0]["commit"],  # WOTS+ keygen is this repo's (src/wotsplus.ts)
        "leaf(0,2,0,0)": l2.hex(),
        "expand(leaf(0,2,0,0),slh-dsa-sha2-128s,48)": expand_impl.hex(),
        "scheme 3 schedule root": ours["schedule"]["root"],
    }
    # our own vectors must agree with the recomputation where they overlap
    assert ours["wotsplus_vault"][0]["secret"] == computed["leaf(0,1,0,0)"]
    assert ours["slh_dsa_sha2_128s"][0]["leaf"] == computed["leaf(0,2,0,0)"]
    assert ours["slh_dsa_sha2_128s"][0]["seed48"] == expand_impl.hex()
    ok = True
    for k, v in DRAFT.items():
        same = computed[k] == v
        ok &= same
        print(f"{'MATCH' if same else 'DIFF '}  {k}")
    print()
    print("expand as both implementations compute it, HMAC-SHA512(leaf, label)[0..48]:")
    print("  " + expand_impl.hex() + ("  = the draft's published vector" if expand_impl.hex() == DRAFT[
        "expand(leaf(0,2,0,0),slh-dsa-sha2-128s,48)"] else ""))
    print("expand as the draft's section 2.4 writes it, HMAC-SHA512(leaf, label || 0x00 || be32(0))[0..48]:")
    print("  " + expand_text.hex() + ("  = the published vector" if expand_text.hex() == DRAFT[
        "expand(leaf(0,2,0,0),slh-dsa-sha2-128s,48)"] else "  != the published vector"))
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
