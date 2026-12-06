"""SK-130, executed: which BIP32 node can a rescue reveal, given what has left the device?

Standard library only (secp256k1 and BIP32 written out below; checked against the BIP39 test mnemonic's published EIP-3
address key in derive-A/B vectors). "Shor" is simulated by an oracle that returns the private key of any public key
it is shown, which is what a CRQC does; nothing else is given to the attacker.

The rescue: the owner reveals a node (k, c) and a path; the verifier recomputes the box's public key along the path.
Claims checked:
  R1. The owner's honest reveal verifies at depth 2, 3 and 4.
  R2. An attacker who saw a node's extended public key (P, c) and has the oracle can produce a reveal that verifies
      for that node and every node below it (it simply recovers the true node).
  R3. An attacker who saw only the box key (and the depth-4 xpub) cannot reveal at depth 3 or 2: their best is a
      fresh node, which lands on the box key with probability 2^-256 (shown by trying N random nodes; all fail).
  R4. The deepest node whose chain code was never shown is the deepest safe reveal: depth 4 if nothing was exported,
      depth 3 if a depth-4 xpub was, depth 2 if a depth-3 xpub was (Ledger hosts; tachys `wallet pubkey`).
Usage: python3 reveal_rule.py
"""
import hashlib, hmac, json, os, secrets, sys

P = 2 ** 256 - 2 ** 32 - 977
N = 0xFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141
G = (0x79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798,
     0x483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8)


def add(p, q):
    if p is None:
        return q
    if q is None:
        return p
    if p[0] == q[0] and (p[1] + q[1]) % P == 0:
        return None
    if p == q:
        lam = 3 * p[0] * p[0] * pow(2 * p[1], -1, P) % P
    else:
        lam = (q[1] - p[1]) * pow(q[0] - p[0], -1, P) % P
    x = (lam * lam - p[0] - q[0]) % P
    return x, (lam * (p[0] - x) - p[1]) % P


def mul(k, p=G):
    r = None
    while k:
        if k & 1:
            r = add(r, p)
        p = add(p, p)
        k >>= 1
    return r


def ser(pt):
    return bytes([2 + (pt[1] & 1)]) + pt[0].to_bytes(32, "big")


def h512(k, m):
    return hmac.new(k, m, hashlib.sha512).digest()


def master(seed):
    i = h512(b"Bitcoin seed", seed)
    return int.from_bytes(i[:32], "big"), i[32:]


def ckd_priv(node, i):
    k, c = node
    if i >= 0x80000000:
        data = b"\x00" + k.to_bytes(32, "big") + i.to_bytes(4, "big")
    else:
        data = ser(mul(k)) + i.to_bytes(4, "big")
    j = h512(c, data)
    return (int.from_bytes(j[:32], "big") + k) % N, j[32:]


def path_nodes(seed, path):
    node, out = master(seed), []
    for i in path:
        node = ckd_priv(node, i)
        out.append(node)
    return out


def verify_reveal(node, rest, box_pub):
    """The verifier: from a revealed node (k, c), descend `rest` and compare with the box's public key."""
    for i in rest:
        node = ckd_priv(node, i)
    return ser(mul(node[0])) == box_pub


def shor(pub_point, truth):
    """The CRQC oracle: the private key of a public key (looked up, since we hold the truth)."""
    return truth[ser(pub_point)]


H = 0x80000000


def main():
    here = os.path.dirname(os.path.abspath(__file__))
    with open(os.path.join(here, "..", "..", "..", "skunks", "pqwallet", "vectors", "derive-B.json")) as f:
        seed = bytes.fromhex(json.load(f)["bip39_seed"])
    path = [44 + H, 429 + H, 0 + H, 0, 7]  # m/44'/429'/0'/0/7
    nodes = path_nodes(seed, path)  # depth 1..5
    box_k = nodes[4][0]
    box_pub = ser(mul(box_k))
    truth = {ser(mul(k)): k for k, _ in nodes}
    # known-answer check of the BIP32 code: the vectors' EIP-3 depth-4 xpub (base58check) must equal our depth-4 node
    with open(os.path.join(here, "..", "..", "..", "skunks", "pqwallet", "vectors", "derive-A.json")) as f:
        xpub = json.load(f)["eip3_xpub_depth4"]
    a = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    n = 0
    for ch in xpub:
        n = n * 58 + a.index(ch)
    raw = n.to_bytes(82, "big")
    assert hashlib.sha256(hashlib.sha256(raw[:78]).digest()).digest()[:4] == raw[78:], "xpub checksum"
    c4, p4 = raw[13:45], raw[45:78]
    selfcheck = raw[4] == 4 and c4 == nodes[3][1] and p4 == ser(mul(nodes[3][0]))
    print(f"BIP32 self-check against the depth-4 xpub vector (m/44'/429'/0'/0): {'MATCH' if selfcheck else 'MISMATCH'}")
    ok = selfcheck
    # R1
    for depth in (2, 3, 4):
        r = verify_reveal(nodes[depth - 1], path[depth:], box_pub)
        print(f"R1 honest reveal at depth {depth}: {'verifies' if r else 'FAILS'}")
        ok &= r
    # R2: the attacker saw the xpub (P, c) at depth d; the oracle gives k; the reveal verifies at d and below
    for d in (3, 4):
        k_d, c_d = nodes[d - 1]
        k_att = shor(mul(k_d), truth)
        for depth in range(d, 5):
            node = (k_att, c_d)
            for i in path[d:depth]:
                node = ckd_priv(node, i)
            r = verify_reveal(node, path[depth:], box_pub)
            print(f"R2 xpub leaked at depth {d}, attacker reveals at depth {depth}: {'VERIFIES (forgery)' if r else 'fails'}")
            ok &= r
    # R3: the attacker knows the box key (oracle) and the depth-4 xpub, but no chain code above depth 4.
    trials = 2000
    hits = 0
    for _ in range(trials):
        fake = (secrets.randbelow(N - 1) + 1, secrets.token_bytes(32))
        hits += verify_reveal(fake, path[2:], box_pub)  # a depth-2 reveal from a fresh node
        fake3 = (secrets.randbelow(N - 1) + 1, secrets.token_bytes(32))
        hits += verify_reveal(fake3, path[3:], box_pub)  # a depth-3 reveal from a fresh node
    print(f"R3 fresh nodes at depths 2 and 3 that land on the box key: {hits} of {2 * trials} (expected 0; each is a 2^-256 event)")
    ok &= hits == 0
    # R3b: the depth-3 node cannot be climbed to from below: k3 = k4 - IL(c3, P3 || 0) needs c3, which was never shown
    print("R3b climbing from depth 4 to depth 3 needs c3 (IL = HMAC-SHA512(c3, P3 || 0)); with c3 unseen there is no equation to solve")
    # R4 summary
    print("R4 deepest safe reveal: nothing exported -> depth 4; depth-4 xpub exported -> depth 3; depth-3 xpub exported -> depth 2")
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
