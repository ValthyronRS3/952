import sys,json,re
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
from inspect_native947_interface_slots import reference
rows=[]
for idx in [57,22,17]:
 for group in reference(idx):
  for fid,raw in c.archive(idx,group).items():
   ss=[s.decode('cp1252',errors='replace') for s in re.findall(rb'[\x20-\x7e\xa0-\xff]{6,}',raw)]
   hits=[s for s in ss if re.search(r'Tutorial Island|Talk to Reginald|Talk to Brynna|Survival skills|Welcome to Gielinor',s,re.I)]
   if hits: rows.append(dict(index=idx,group=group,file=fid,hits=hits));print(rows[-1])
(root/'tools/tutorial-island/tutorial-data-strings.json').write_text(json.dumps(rows,indent=2),encoding='utf8')
