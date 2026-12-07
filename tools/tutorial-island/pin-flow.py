import sys,hashlib,shutil
from pathlib import Path
sys.dont_write_bytecode=True
r=Path(__file__).resolve().parents[2];sys.path.insert(0,str(r/'tools'))
import cache950 as c
pins={}
for idx,shift,ids in [(18,7,list(range(25273,25286))+[31406]),(16,8,[110897,110898,110899,110900,110907,110908,110911,110912,110945,110946,110947,110948,110956])]:
 for id in ids:
  g,f=id>>shift,id&((1<<shift)-1);pins[f'{idx}.{g}.{f}']=hashlib.sha256(c.archive(idx,g)[f]).hexdigest()
p=r/'Valthyron952/resources/native950/tutorial-island-flow-950.properties'
p.write_text('# Modern map714 tutors and gated transitions, paired cache SHA256.\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in pins.items())+'\n')
src=r/'Valthyron952/game/com/rs/game/player/client/Native950TutorialIsland.java'
shutil.copy2(src,r/'tools/tutorial-island/flow-stage/game/com/rs/game/player/client'/src.name)
print('Pinned',len(pins),'flow assets')
