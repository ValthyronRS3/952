import sys,re,json,html
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
from cache950 import archive
out=root/'protocol-analysis/skills-authenticity-validation-20260929/dg-tasks';out.mkdir(exist_ok=True)
rows=[]
for group in ['Easy','Medium','Hard','Elite']:
 text=(out.parent/'wiki'/f'{group}_Daemonheim_achievements.html').read_text(encoding='utf8')
 for row in re.findall(r'<tr[\s\S]*?</tr>',text):
  cells=[html.unescape(re.sub(r'<[^>]+>',' ',m)).strip() for m in re.findall(r'<td\b[^>]*>([\s\S]*?)</td>',row)]
  cells=[' '.join(s.split()) for s in cells]
  if len(cells)>=5 and cells[0].isdigit():
   rows.append({'set':group,'name':cells[1],'description':cells[2],'cells':cells});print(group+': '+' | '.join(cells[:5]))
for f in sorted((root/'cache/57').glob('*.dat'),key=lambda p:int(p.stem)):
 for file,b in archive(57,int(f.stem)).items():
  if not 551<=int(f.stem)*128+file<=597:continue
  for row in rows:
   needle=row['name'].encode('cp1252')
   at=b.find(b'\1\0'+needle+b'\0')
   if 0<=at<32:
    row['task']=int(f.stem)*128+file;row['hex']=b.hex();row['strings']=[s.decode('cp1252') for s in re.findall(rb'[\x20-\x7e]{5,}',b)]
    print('TASK',row['task'],row['name'],'tail='+b[-60:].hex())
(out/'tasks.json').write_text(json.dumps(rows,indent=2),encoding='utf8')
