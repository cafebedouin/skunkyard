import hmac, hashlib, struct, json, unicodedata
H=lambda k,m: hmac.new(k,m,hashlib.sha512).digest()
b2=lambda x: hashlib.blake2b(x,digest_size=32).digest()
mn="abandon "*11+"about"
seed=hashlib.pbkdf2_hmac('sha512',unicodedata.normalize('NFKD',mn).encode(),b'mnemonic',2048)
print("seed",seed.hex())
I=H(b"ergo-pq/v1",seed); root=(I[:32],I[32:])
print("root.key",root[0].hex()); print("root.chain",root[1].hex())
def ckd(p,i):
    I=H(p[1],b'\x00'+p[0]+struct.pack('>I',0x80000000|i)); return (I[:32],I[32:])
def leaf(a,s,u,i):
    n=root
    for x in (429,a,s,u,i): n=ckd(n,x)
    return n[0]
print("leaf0100",leaf(0,1,0,0).hex())
l2=leaf(0,2,0,0); print("leaf0200",l2.hex())
lab=b"slh-dsa-sha2-128s"
print("code_expand48",H(l2,lab)[:48].hex())
def expand_spec(leaf,label,L):
    out=b''
    for ctr in range(-(-L//64)): out+=H(leaf,label+b'\x00'+struct.pack('>I',ctr))
    return out[:L]
print("spec_expand48",expand_spec(l2,lab,48).hex())
def wots(secret,pk,prefix):
    buf=pk
    for c in range(67):
        x=b2(secret+bytes([c]))
        for s in range(15): x=b2(pk+prefix+bytes([c,s])+x)
        buf+=x
    return b2(buf)
print("vault0",wots(leaf(0,1,0,0),leaf(0,1,1,0),b'').hex())
pk=leaf(0,3,1,0)
lvl=[b2(wots(leaf(0,3,0,i),pk,bytes([i]))) for i in range(8)]
while len(lvl)>1: lvl=[b2(lvl[j]+lvl[j+1]) for j in range(0,len(lvl),2)]
print("sched_root",lvl[0].hex())
# R6: any backward-compatible counter-mode? check whether first block of spec equals H(leaf,label)
print("first-block-equal", H(l2,lab)==H(l2,lab+b'\x00'+b'\x00'*4))
