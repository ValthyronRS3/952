import sys, difflib, strict, vdiff
def body(b,a,limit=3000):
    rows=strict.func_body(b,a)[:limit]
    return [vdiff.norm(mn,ops) for _,mn,ops,_ in rows], rows
def adiff(a0,a1,show=8):
    x,rx=body(950,a0); y,ry=body(952,a1)
    sm=difflib.SequenceMatcher(None,x,y,autojunk=False)
    d=[op for op in sm.get_opcodes() if op[0]!='equal']
    print(f'{a0:#x}->{a1:#x}: {len(x)}/{len(y)} ratio {sm.ratio():.3f} diffs {len(d)}')
    for t,i1,i2,j1,j2 in d[:show]:
        print('  -',' ; '.join(x[i1:i2])[:220]); print('  +',' ; '.join(y[j1:j2])[:220])
if __name__=='__main__':
    adiff(int(sys.argv[1],16),int(sys.argv[2],16),int(sys.argv[3]) if len(sys.argv)>3 else 8)
