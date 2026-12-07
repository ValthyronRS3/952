from pathlib import Path
import hashlib,json,sys,shutil
root=Path(__file__).resolve().parents[2];server=root/'Valthyron952';stage=root/'tools/skills-authenticity/dg-construction-stage';base=Path('game/com/rs/game/player/client');baseline={}
def edit(name,pairs):
 src=server/base/name;raw=src.read_bytes();s=raw.decode('latin1').replace('\r\n','\n');baseline[str(base/name)]=hashlib.sha256(raw).hexdigest()
 for a,b in pairs:
  assert s.count(a)==1,(name,a,s.count(a));s=s.replace(a,b)
 (stage/name).write_bytes(s.replace('\n','\r\n').encode('latin1'))
edit('Native950DgFloor.java',[
 ('Native950DgPuzzles.addIds(ids);','Native950DgPuzzles.addIds(ids);\n        Native950DgConstruction.addIds(ids);\n        Native950DgFarming.addIds(ids);'),
 ('return f != null && f.contains(o) && handlesObject(o, option);','return f != null && f.contains(o) && (Native950DgConstruction.claims(p,o,option)||Native950DgFarming.accepts(p,o,option)||handlesObject(o, option));'),
 ('if (ended || !has(members, p)) return;\n        if (Native950DgRooms.isExit','if (ended || !has(members, p)) return;\n        if(Native950DgConstruction.claims(p,o,option)){Native950DgConstruction.object(p,o,option);return;}\n        if(Native950DgFarming.accepts(p,o,option)){Native950DgFarming.handle(p,o,option);return;}\n        if (Native950DgRooms.isExit'),
 ('if (members.isEmpty() || members.get(0) != p) return;','if (members.isEmpty() || members.get(0) != p) return;\n        Native950DgConstruction.tick(this);\n        Native950DgFarming.tick(this);'),
 ('Native950DgHunter.leave(p);','Native950DgHunter.leave(p);\n        Native950DgConstruction.leave(p);\n        Native950DgFarming.cancel(p);'),
 ('Native950DgHunter.end(this);','Native950DgHunter.end(this);\n        Native950DgConstruction.end(this);\n        Native950DgFarming.end(this);')])
edit('Native950InventionScreens.java',[
 ('Native950DgRing.close(p);','Native950DgRing.close(p);\n        Native950DgConstruction.close(p);'),
 ('if(Native950DgRing.handle(p,a))return true;','if(Native950DgRing.handle(p,a))return true;\n        if(Native950DgConstruction.handle(p,a))return true;'),
 ('Native950DgRing.tick(p);','Native950DgRing.tick(p);\n        Native950DgConstruction.tickUi(p);')])
edit('Native950Interactions.java',[
 ('if(Native950SmithingBowEssence.accepts(object,itemId))return Native950SmithingBowEssence.USE_MODE;','if(Native950DgConstruction.acceptsItem(player,object,itemId))return Native950DgConstruction.USE_MODE;\n        if(Native950DgFarming.acceptsItem(player,object,itemId))return Native950DgFarming.USE_MODE;\n        if(Native950DgCooking.accepts(player,object,itemId))return Native950DgCooking.USE_MODE;\n        if(Native950SmithingBowEssence.accepts(object,itemId))return Native950SmithingBowEssence.USE_MODE;'),
 ('if(Native950SmithingBowEssence.accepts(target,action.sourceItemId())&&!Native950SmithingBowEssence.capture(player,target,action.sourceSlot()))return;','if(Native950DgConstruction.acceptsItem(player,target,action.sourceItemId())&&!Native950DgConstruction.capture(player,target,action.sourceSlot(),action.sourceItemId()))return;\n        if(Native950DgFarming.acceptsItem(player,target,action.sourceItemId())&&!Native950DgFarming.capture(player,target,action.sourceSlot(),action.sourceItemId()))return;\n        if(Native950DgCooking.accepts(player,target,action.sourceItemId())&&!Native950DgCooking.capture(player,target,action.sourceSlot(),action.sourceItemId()))return;\n        if(Native950SmithingBowEssence.accepts(target,action.sourceItemId())&&!Native950SmithingBowEssence.capture(player,target,action.sourceSlot()))return;'),
 ('else if(mode==Native950SmithingBowEssence.USE_MODE){','else if(mode==Native950DgConstruction.USE_MODE){Native950DgConstruction.use(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();}\n        else if(mode==Native950DgFarming.USE_MODE){Native950DgFarming.plant(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();}\n        else if(mode==Native950DgCooking.USE_MODE){Native950DgCooking.use(player,object,action.sourceSlot(),action.sourceItemId());observeInventory();}\n        else if(mode==Native950SmithingBowEssence.USE_MODE){')])
edit('Native950DaemonheimResources.java',[('return Native950DgSmithing.isDungeonItem(id)||','return Native950DgCooking.isDungeonItem(id)||Native950DgFarming.isDungeonItem(id)||Native950DgSmithing.isDungeonItem(id)||')])
edit('Native950DgPass2Acceptance.java',[('if (only.equals("hunter"))','if (only.equals("construction")) Native950DgConstructionAcceptance.run(w,a,b);\n            if (only.equals("hunter"))')])
(stage/'baseline.json').write_text(json.dumps(baseline,indent=2))
sys.path.insert(0,str(root/'tools'));from cache950 import archive
pins={}
for line in (root/'protocol-analysis/skills-authenticity-validation-20260929/dg-construction/dg-construction-950.properties').read_text().splitlines():
 if line and not line.startswith('#') and not line.startswith('count='):
  key,value=line.split('=',1);pins[key]=value
def pin(i,a,f):pins[f'{i}.{a}.{f}']=hashlib.sha256(archive(i,a)[f]).hexdigest()
for b in [51609,51061,52154,55126,55992]:
 for n in [b,b+1]:pin(16,n>>8,n&255)
for n in list(range(17682,17701,2))+[17678,17670,17672,17674,17676,18830]:pin(19,n>>8,n&255)
for n in [3683,537,16700,645,13711]:pin(20,n>>7,n&127)
p=stage/'native950/dg-construction-950.properties';p.parent.mkdir(parents=True,exist_ok=True);p.write_text('# Native995 components with original model references and authored dungeon facilities; visual parity unverified\ncount='+str(len(pins))+'\n'+'\n'.join(k+'='+v for k,v in pins.items())+'\n')
print('Root36 staged; pins',len(pins))
