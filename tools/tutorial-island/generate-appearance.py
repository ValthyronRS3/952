import sys,json,hashlib
from pathlib import Path
sys.dont_write_bytecode=True
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
import cache950 as c
S=Path(__file__).resolve().parent/'appearance-stage'; R=S/'resources/native950';R.mkdir(parents=True,exist_ok=True)
pins={}; lines=['# Cache950 original1420: gender tab ordinal kit arms wrists; colours use the exact reordered starter palettes.']
def pin(i,g,f):pins[f'{i}.{g}.{f}']=hashlib.sha256(c.archive(i,g)[f]).hexdigest()
def en(e):pin(17,e>>8,e&255);return c.enum(e)
def st(s):pin(22,s>>5,s&31);return c.params(s)
sets=[{},{}]
for role in en(5735).values():
 d=st(role)
 for sex in [0,1]:
  for i in range(6):
   sid=d.get(1169+sex*6+i,-1)
   if sid<0:continue
   v={k:(x-4294967296 if isinstance(x,int) and x>=2147483648 else x) for k,x in st(sid).items()}
   sets[sex][v[1182]]=[v.get(1183,-1),v.get(1184,-1)]
for sex,enums in enumerate([[3304,3287,3289,3290,3307],[3302,3299,3301,3293,None]]):
 for tab,e in enumerate(enums,1):
  if e is None:continue
  for ordinal,value in en(e).items():
   kit=st(value)[788] if tab==1 else value;kit=kit if kit<2147483648 else kit-4294967296
   arms,wrists=sets[sex].get(kit,[-1,-1]) if tab==2 else [-1,-1]
   if tab==2: assert kit in sets[sex],(sex,kit)
   lines.append(f'style\t{sex}\t{tab}\t{ordinal}\t{kit}\t{arms}\t{wrists}')
   for b in [kit,arms,wrists]:
    if b>=0:pin(2,3,b)
for tab,pal,target in [(0,7724,748),(1,7723,2345),(2,7721,3282),(3,7721,3282),(4,7722,3297),(5,7723,2345)]:
 vals=en(target)
 for row,key in en(pal).items():lines.append(f'colour\t{tab}\t{row}\t{vals[key]}')
for slot in c.archive(3,1420):pin(3,1420,slot)
for sid in [7937,7936,7934,7932,7931,7888,7893,7894,7901,7875,7872,7867,7869,7860,7861,2793,384,15550,15551,15555,15574,15579,15587]:pin(12,sid,0)
(R/'tutorial-appearance-950.tsv').write_text('\n'.join(lines)+'\n',encoding='ascii')
(R/'tutorial-appearance-950.properties').write_text('# Original1420 controls, creation enums, clothing structures and body kits.\n'+'\n'.join(k+'='+v for k,v in sorted(pins.items()))+'\n',encoding='ascii')
print('rows',len(lines)-1,'pins',len(pins),'style rows',sum(v.startswith('style') for v in lines))

