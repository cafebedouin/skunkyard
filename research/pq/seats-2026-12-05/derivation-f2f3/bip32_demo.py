"""A1 check: from the revealed node (k_429, c_429) alone, derive m/44'/429'/a'/0/i
with ordinary BIP32 and compare with derivation from the seed. Standard library only."""
import hmac, hashlib

P = 2**256 - 2**32 - 977
N = 0xFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141
G = (0x79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798,
     0x483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8)

def add(a, b):
    if a is None: return b
    if b is None: return a
    if a[0] == b[0] and (a[1] + b[1]) % P == 0: return None
    if a == b: l = 3 * a[0] * a[0] * pow(2 * a[1], -1, P) % P
    else: l = (b[1] - a[1]) * pow(b[0] - a[0], -1, P) % P
    x = (l * l - a[0] - b[0]) % P
    return (x, (l * (a[0] - x) - a[1]) % P)

def mul(k, pt=G):
    r = None
    while k:
        if k & 1: r = add(r, pt)
        pt = add(pt, pt); k >>= 1
    return r

def serP(pt): return bytes([2 + (pt[1] & 1)]) + pt[0].to_bytes(32, 'big')

H = 0x80000000
def ckd_priv(k, c, i):
    if i >= H: data = b'\x00' + k.to_bytes(32, 'big') + i.to_bytes(4, 'big')
    else: data = serP(mul(k)) + i.to_bytes(4, 'big')
    I = hmac.new(c, data, hashlib.sha512).digest()
    return (int.from_bytes(I[:32], 'big') + k) % N, I[32:]

def master(seed):
    I = hmac.new(b'Bitcoin seed', seed, hashlib.sha512).digest()
    return int.from_bytes(I[:32], 'big'), I[32:]

def path(k, c, idx):
    for i in idx: k, c = ckd_priv(k, c, i)
    return k, c

# Self-test against BIP32 test vector 1 (seed 000102..0f): m/0H and m/0H/1 private keys.
k, c = master(bytes(range(16)))
k0h, c0h = ckd_priv(k, c, 0 + H)
k0h1, _ = ckd_priv(k0h, c0h, 1)
print('TV1 m/0H   ', format(k0h, '064x'))
print('TV1 m/0H/1 ', format(k0h1, '064x'))
assert format(k0h, '064x') == 'edb2e14f9ee77d26dd93b4ecede8d16ed408ce149b6cd80b0715a2d911a0afea'
assert format(k0h1, '064x') == '3c6cb8d0f6a264c91ea8b5030fadaa8e538b020f0a387421a12de9319dc93368'
print('BIP32 test vector 1: PASS')

# Test seed (not anyone's wallet).
seed = hashlib.sha512(b'derivation-seat test seed, not a wallet').digest()
mk, mc = master(seed)
k429, c429 = path(mk, mc, [44 + H, 429 + H])           # the node Lane 2 reveals
print('revealed k_429', format(k429, '064x'))
print('revealed c_429', c429.hex())
ok = True
for a in (0, 1, 2):
    for i in (0, 1, 5):
        from_seed, _ = path(mk, mc, [44 + H, 429 + H, a + H, 0, i])
        from_node, _ = path(k429, c429, [a + H, 0, i])  # uses only (k_429, c_429)
        pk = serP(mul(from_node)).hex()
        same = from_seed == from_node
        ok &= same
        print(f"m/44'/429'/{a}'/0/{i}  sk={format(from_node,'064x')[:16]}..  pk={pk[:18]}..  match={same}")
print('ALL MATCH' if ok else 'MISMATCH')
