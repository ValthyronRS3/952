import strict, sys
from maskorder import order
strict.strict_limit[0]=300
CFG={950:(0x1401205e0,r'-0x60','r12'),952:(0x1403f6170,r'-0x50','r13')}
_cache={}
def seg(b,bit,n=60):
    if b not in _cache:
        a,slot,init=CFG[b]; rows=sorted(strict.func_body(b,a)); _cache[b]=(rows,order(b,a,slot,init),{r[0]:i for i,r in enumerate(rows)})
    rows,seq,pos=_cache[b]
    ad=[x[0] for x in seq if x[1]==bit][0]; i=pos[int(ad,16)]
    return rows[i:i+n]
if __name__=='__main__':
    for b,bit in ((950,sys.argv[1]),(952,sys.argv[2])):
        print('==',b,bit)
        for r in seg(b,bit,int(sys.argv[3]) if len(sys.argv)>3 else 40): print(f'   {r[0]:x} {r[1]} {r[2]}')
