import re, sys, strict, vdiff
from maskorder import order
strict.strict_limit[0]=200
def seg(b,a,slot,bit,n=40):
    rows=sorted(strict.func_body(b,a)); seq=order(b,a,slot)
    pos={r[0]:i for i,r in enumerate(rows)}
    for k,(ad,bt) in enumerate(seq):
        if bt==bit:
            i=pos[int(ad,16)]; j=pos[int(seq[k+1][0],16)] if k+1<len(seq) else i+n
            return rows[i:min(j,i+n)]
    return []
def show(b,bit,n=40):
    a,slot=(0x14012c900,r'\+0x0') if b==950 else (0x14040eec0,r'-0x50')
    for ad,mn,ops,t in seg(b,a,slot,bit,n): print(f'   {ad:x} {mn} {ops}')
