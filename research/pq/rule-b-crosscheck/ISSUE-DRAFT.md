<!-- POSTED 2026-12-05 as a-shannon/ergo-quantum-vault#1 on the operator's go. Was: DRAFT v3 (after the inside seats and the outside seats). Target: a-shannon/ergo-quantum-vault, new
issue. Needs the operator's go; a further round, if any, is one no-context reader. -->

**Title:** Rule B draft EIP: §2.4 `expand` does not match the code or the §4 vector

Prepared with Claude (Anthropic, Opus 5.5) for cafebedouin.

**[Likely bug] Make §2.4's `expand` say what the code and the §4 vector compute**

§2.1–2.3 match the code; only `expand` differs. `docs/DRAFT-EIP-RULE-B-KEY-DERIVATION.md` §2.4 builds each block as
`HMAC-SHA512(key = leaf32, msg = ASCII(label) || 0x00 || uint32_be(ctr))`.
[`RuleBKeyDerivation.expand`](https://github.com/a-shannon/ergo-quantum-vault/blob/0c6114e/src/main/scala/ergo/quantum/RuleBKeyDerivation.scala#L94-L100)
takes the first n bytes of `HMAC-SHA512(leaf, label)`, with no suffix, for `1 <= n <= 64`. The §4 vector is what that
formula gives; the §2.4 text gives another seed for the same leaf:

| `expand(leaf(0,2,0,0), "slh-dsa-sha2-128s", 48)` | |
|---|---|
| the code's formula, and the §4 vector | `9b1a103a2e727a557cb3d321f9c36b88dad9242c9c88ab350739cfb78d7ca9f8f8739c94ad3953a3f21d4760a2a7d3e1` |
| §2.4 as written | `0462c16a53cf3d37f63cc3ec1029a77d5ceafc3e21c78b665798d1722da235da42e8ea1e26e8bd0fe78a229ba95a4301` |

A wallet written from the text would derive other SLH-DSA keys from the same seed than one written from the code.

Executed, not read: the values come from the script below (Python standard library), which reimplements the code's
formula; the Scala was read, not run. The script also prints `root.key`, `root.chainCode` and both leaves, which
match §4. The §4 values are the same as the option-B vectors posted with forum topic 5385, where `expand` is defined
the same way (that is the derivation this draft standardizes, so it is one rule, not a second confirmation).

What would make this wrong: if §2.4 is the intended rule, then the code, the §4 vector and the posted option-B vectors
are what change instead. Which way to resolve it is your call; either way the text and the code should give the same bytes.

Recommended: change §2.4 to "the first n bytes of `HMAC-SHA512(leaf, label)`, `1 <= n <= 64`", as the code does
(§3's only use is 48 bytes). For a later scheme that needs more (SLH-DSA-SHA2-192s and -256s seeds are 72 and 96
bytes), two forms keep every existing vector: a second leaf, or a counter suffixed only from block 1 onward.

<details><summary>reproduction (Python 3, standard library)</summary>

```python
import hashlib, hmac
seed = bytes.fromhex("5eb00bbddcf069084889a8ab9155568165f5c453ccb85e70811aaed6f6da5fc1"
                     "9a5ac40b389cd370d086206dec8aa6c43daea6690f20ad3d8d48b2d2ce9e38e4")  # BIP39 "abandon … about", ""
H = lambda k, m: hmac.new(k, m, hashlib.sha512).digest()
I = H(b"ergo-pq/v1", seed)
print("root.key      ", I[:32].hex())
print("root.chainCode", I[32:].hex())
def leaf(*path):
    k, c = I[:32], I[32:]
    for x in path:
        J = H(c, b"\x00" + k + (0x80000000 | x).to_bytes(4, "big")); k, c = J[:32], J[32:]
    return k
print("leaf(0,1,0,0) ", leaf(429, 0, 1, 0, 0).hex())
L = leaf(429, 0, 2, 0, 0)
print("leaf(0,2,0,0) ", L.hex())
print("code / §4     ", H(L, b"slh-dsa-sha2-128s")[:48].hex())
print("§2.4 as text  ", H(L, b"slh-dsa-sha2-128s" + b"\x00" + (0).to_bytes(4, "big"))[:48].hex())
```
</details>
