import sys,json,os
from pathlib import Path
sys.dont_write_bytecode=True
ROOT=Path(__file__).resolve().parents[1];sys.path.insert(0,str(ROOT/'tools'))
import cache950 as c, verify_950_ui_scripts as v, verify_950_components as vc
E=json.loads((ROOT/'protocol-analysis/ui-scripts-950-evidence.json').read_text());inv={int(x['opcode950'],16):int(k,16) for k,x in E['opcodeMap947to950'].items()}
for k,x in E['opcodeMapPositional947to950'].items():inv.setdefault(int(x['opcode950'],16),int(k,16))
w=dict(v.WIDTHS950_CLIENT);w.update({int(k,16):x['width'] for k,x in E['opcodeWidths950'].items()})
def ins(s):return v.decode(c.archive(12,s)[0],inv,w)[0]
def show(s,start=0,end=100000):
 rows=ins(s);print('SCRIPT',s,'length',len(rows))
 for i,(_,_,o,a,_) in enumerate(rows):
  if start<=i<end:print(i,hex(o),a,('varc' if (a>>24)&255==2 else 'varp', (a>>8)&65535) if o in (0x1ca,0x195) else ('varbit',a>>8) if o in (0x30,0xa2) else '')
def summary(s):
 rows=ins(s);print('SCRIPT',s,'length',len(rows));print([(i,hex(o),a) for i,(_,_,o,a,_) in enumerate(rows) if o==0x895 or o==0x511 and (a[0]==2 or a[1]>0x10000) or o in (0x1ca,0x195,0x30,0xa2)])
if __name__=='__main__':
 for arg in sys.argv[1:]:
  p=arg.split(':')
  if len(p)==1:summary(int(p[0]))
  else:show(int(p[0]),int(p[1]),int(p[2]) if len(p)>2 else 100000)
