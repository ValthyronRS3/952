import sys,hashlib,re,shutil
from pathlib import Path
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/dg-runecrafting-stage';stage.mkdir(exist_ok=True)
main=root/'Valthyron952/game/com/rs/game/player/client'
for name in ('Native950Dungeoneering.java','Native950Runecrafting.java','Native950DgPass2Acceptance.java'):
 shutil.copy2(main/name,stage/name)
def replace(name,old,new):
 p=stage/name;s=p.read_text(encoding='cp1252');assert s.count(old)==1,(name,old);p.write_text(s.replace(old,new),encoding='cp1252')
replace('Native950Dungeoneering.java','if (Native950DgResourceDungeons.handles(object, option)) return true;','if (Native950DgRunecrafting.handles(object, option)) return true;\n        if (Native950DgResourceDungeons.handles(object, option)) return true;')
replace('Native950Dungeoneering.java','if (Native950DgResourceDungeons.handles(object, option)) { Native950DgResourceDungeons.use(p, object, option); return true; }','if (Native950DgRunecrafting.handles(object, option)) { Native950DgRunecrafting.open(p, object, option, -1); return true; }\n        if (Native950DgResourceDungeons.handles(object, option)) { Native950DgResourceDungeons.use(p, object, option); return true; }')
replace('Native950Runecrafting.java','public static boolean itemOnAltar(Player player,WorldObject object,int itemId){','public static boolean itemOnAltar(Player player,WorldObject object,int itemId){\n  if(Native950DgRunecrafting.ingredient(object,itemId)){Native950DgRunecrafting.open(player,object,1,itemId);return true;}')
replace('Native950Runecrafting.java','public static boolean isAltarItem(WorldObject object,int itemId){','public static boolean isAltarItem(WorldObject object,int itemId){\n  if(Native950DgRunecrafting.ingredient(object,itemId))return true;')
replace('Native950DgPass2Acceptance.java','if (only.equals("tasks")) Native950DgTasksAcceptance.run(w,a,b);','if (only.equals("runecraft")) Native950DgRunecraftingAcceptance.run(w,a,b);\n            if (only.equals("tasks")) Native950DgTasksAcceptance.run(w,a,b);')
res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
p=root/'Valthyron952/resources/native950/production-ui-catalog-950.properties';s=p.read_text()
for n in (6850,5189,6851):
 s=s.replace(f'category.{n}.root=-1',f'category.{n}.root=6848').replace(f'category.{n}.names=-1',f'category.{n}.names=6849')
for n in (6848,6849):
 if f'enum.{n}=' not in s:s+=f'\nenum.{n}='+hashlib.sha256(c.archive(17,n>>8)[n&255]).hexdigest()+'\n'
(res/p.name).write_text(s)
keys=set()
def pin(idx,n,shift):keys.add((idx,n>>shift,n&((1<<shift)-1)))
for n in (6848,6849,6850,5189,6851):pin(17,n,8)
for n in (50035,50036,50037,53844,55994,11501):pin(16,n,8)
for n in (17776,61414,*c.enum(6850).values(),*c.enum(5189).values(),*c.enum(6851).values(),27705,27955,16995):pin(19,n,8)
for n in (19438,19439,14980):
 pin(22,n,5)
 for k,v in c.params(n).items():
  if 2655<=k<=2664:pin(19,v,8)
for n in (13659,13662):pin(20,n,7)
pin(21,2571,8)
(res/'dg-runecrafting-950.properties').write_text('count='+str(len(keys))+'\n'+'\n'.join('.'.join(map(str,k))+'='+hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest() for k in sorted(keys))+'\n')
print('Staged hooks, catalogue roots and',len(keys),'pins')
