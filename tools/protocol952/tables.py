import re, sys, strict
from probe import img
from segshow import seg
strict.strict_limit[0]=200
def rd(b,va,n):
    I=img(b)
    for lo,hi,raw,name in I.secs:
        if lo<=va<hi: return I.data[raw+va-lo:raw+va-lo+n]
def block_tables(b,bit,n=400):
    a,slot=(0x14012c900,r'\+0x0') if b==950 else (0x14040eec0,r'-0x50')
    rows=seg(b,a,slot,bit,n)
    out=[]; pending={}
    for ad,mn,ops,t in rows:
        if mn=='lea' and 'rip' in ops and t: pending[ops.split(',')[0]]=t
        if mn=='mov' and re.match(r'QWORD PTR \[rbp-0x68\],(\w+)',ops):
            r=re.match(r'QWORD PTR \[rbp-0x68\],(\w+)',ops)[1]
            if r in pending: out.append((hex(ad),hex(pending[r]),rd(b,pending[r],8).hex()))
        if mn=='call': out.append((hex(ad),'call',ops))
    return out
if __name__=='__main__':
    for b,bit in ((950,sys.argv[1]),(952,sys.argv[2])):
        print('==',b,bit)
        for x in block_tables(b,bit): print('  ',x)
