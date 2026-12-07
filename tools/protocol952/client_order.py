import json, re, subprocess, difflib, collections, sys
from prot_server import Image
C='/mnt/user-data/uploads/ValthyronRS3/OpenNXT/data/clients'
def tab(p):
    t=json.load(open(p)); t.sort(key=lambda x:x['count']); return t[0]
res={}
for b in (950,952):
    T=tab(f't{b}.json'); base=int(T['descriptorBaseVA'],16); st=T['stride']; n=T['count']
    img=Image(f'{C}/{b}/win64/original/rs2client.exe')
    t=next(s for s in img.secs if s[3]=='.text')
    p=subprocess.Popen(['objdump','-d','-M','intel','--no-show-raw-insn',f'--start-address={t[0]}',f'--stop-address={t[1]}',img.path],stdout=subprocess.PIPE,text=True,bufsize=1<<20)
    rx=re.compile(r'^\s*([0-9a-f]+):\s+(\S+)\s+(.*\[rip[+-]0x[0-9a-f]+\].*?)\s+#\s*(?:0x)?([0-9a-f]+)')
    refs=collections.defaultdict(list)
    for line in p.stdout:
        if 'rip' not in line: continue
        m=rx.match(line)
        if not m: continue
        tg=int(m[4],16)
        if base<=tg<base+st*n:
            refs[(tg-base)//st].append((int(m[1],16),m[2],m[3],(tg-base)%st))
    sizes={q['opcode']:q['size'] for q in T['packets']}
    res[b]=dict(refs={o:v for o,v in refs.items()},sizes=sizes)
    print(b,'opcodes referenced',len(refs),'of',n, 'ref counts',collections.Counter(len(v) for v in refs.values()).most_common(6), 'field offsets',collections.Counter(x[3] for v in refs.values() for x in v))
import pickle; pickle.dump(res,open('client_refs.pkl','wb'))
