import re, json, strict
from probe import img
from maskorder import order
from tables import rd
strict.strict_limit[0]=200
def scripts(b):
    a,slot=(0x14012c900,r'\+0x0') if b==950 else (0x14040eec0,r'-0x50')
    rows=sorted(strict.func_body(b,a)); seq=order(b,a,slot)
    pos={r[0]:i for i,r in enumerate(rows)}
    out={}
    for ad,bit in seq:
        i=pos[int(ad,16)]; tab=None; pend={}
        for j in range(max(0,i-40),i):
            _,mn,ops,t=rows[j]
            if mn=='lea' and 'rip' in ops and t: pend[ops.split(',')[0]]=t
            m=re.match(r'QWORD PTR \[rbp-0x68\],(\w+)',ops) if mn=='mov' else None
            if m and m[1] in pend: tab=pend[m[1]]
        out[bit]=(hex(tab) if tab else None, rd(b,tab,16).hex() if tab else None)
    return out
if __name__=='__main__':
    S={b:scripts(b) for b in (950,952)}
    json.dump(S,open('mask_scripts.json','w'),indent=1)
    for b in S:
        print('==',b)
        for bit,(t,h) in S[b].items(): print(f'   {bit:>10} {t} {h}')
