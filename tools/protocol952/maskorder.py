import re, strict
strict.strict_limit[0]=200
LEG={'sil':'rsi','dil':'rdi','bl':'rbx','al':'rax','cl':'rcx','dl':'rdx','bpl':'rbp','esi':'rsi','edi':'rdi','ebx':'rbx','eax':'rax','ecx':'rcx','edx':'rdx','ebp':'rbp','si':'rsi','di':'rdi'}
def full(r):
    if r in LEG: return LEG[r]
    m=re.match(r'(r\d+)[dbw]?$',r)
    return m[1] if m else r
def order(b,a,slot,init='r15'):
    rows=sorted(strict.func_body(b,a))
    live=set(); seq=[]
    for ad,mn,ops,t in rows:
        m=re.match(r'(\w+),',ops)
        dst=full(m[1]) if m else None
        if mn=='mov' and re.match(rf'(r\w+),QWORD PTR \[rbp{slot}\]$',ops):
            live.add(full(re.match(r'(r\w+),',ops)[1])); continue
        if mn=='mov' and re.match(rf'{init},rax$',ops) and not seq: live.add(init); continue
        if mn in('test','bt'):
            r=re.match(r'(\w+),(0x[0-9a-f]+|\w+)$',ops)
            if r: r=(None, full(r[1]), None, r[2])
            if r and r[1] in live:
                base=r[1]
                if r[3].startswith('0x'):
                    v=int(r[3],16); bit=(1<<v) if mn=='bt' else v
                else: bit=0x80  # test rXb,rXb ; jns  -> sign of low byte
                seq.append((hex(ad),hex(bit))); continue
        if dst in live and mn not in ('test','bt','cmp'): live.discard(dst)
    return seq
if __name__=='__main__':
  for b,a,slot in ((950,0x14012c900,r'\+0x0'),(952,0x14040eec0,r'-0x50')):
    s=order(b,a,slot); print(b,len(s)); print('  ',[x[1] for x in s])
