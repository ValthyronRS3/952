from pathlib import Path
import hashlib,sys
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/divination-stage';res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
source=root/'Valthyron952/game/com/rs/game/player/client'
def read(name):return (source/name).read_bytes().decode('latin1').replace('\r\n','\n')
def write(name,s):(stage/name).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
s=read('Native950Divination.java')
assert 'startConvert(p,rift,p.getConvertMode())' in s
s=s.replace('startConvert(p,rift,p.getConvertMode())','startConvert(p,rift,Native950DivinationConversionUi.mode(p))')
s=s.replace('if(p.getSkills().getLevel(Skills.DIVINATION)<candidate.getLevel()||itemEntry(id)==null||!p.getInventory().containsItem(id,1))return false;', '// Rifts have no level requirement: memories gathered with a boost remain convertible after it expires.\n   if(itemEntry(id)==null||!p.getInventory().containsItem(id,1))return false;')
write('Native950Divination.java',s)
s=read('Native950Interactions.java')
old='productionMenu.openChoices("Convert memories",Native950Divination.conversionChoices(player,object))'
assert old in s
s=s.replace(old,'Native950DivinationConversionUi.open(player,object)')
for old,new in [
 ('        Native950FarmingPlantPowerUi.close(player);','        Native950DivinationConversionUi.close(player);\n        Native950FarmingPlantPowerUi.close(player);'),
 ('        if (Native950FarmingPlantPowerUi.closeModal(player)) return;','        if (Native950DivinationConversionUi.closeModal(player)) return;\n        if (Native950FarmingPlantPowerUi.closeModal(player)) return;'),
 ('        Native950FarmingPlantPowerUi.tick(player);','        Native950DivinationConversionUi.tick(player);\n        Native950FarmingPlantPowerUi.tick(player);'),
 ('        if(Native950FarmingPlantPowerUi.handle(player,action))return;','        if(Native950DivinationConversionUi.handle(player,action))return;\n        if(Native950FarmingPlantPowerUi.handle(player,action))return;')
]:
 assert s.count(old)==1,(old,s.count(old))
 s=s.replace(old,new)
write('Native950Interactions.java',s)
keys=set()
for idx,group in [(3,131)]+[(12,n) for n in (356,369,368,385,1291,8420,13992,13999,9670,8800,8803,7774,426,7775,14984,15709,1212,1213)]:
 for f in c.archive(idx,group):keys.add((idx,group,f))
for bit in (40524,20117,20119):keys.add((2,69,bit))
keys.add((3,1477,820))
for sprite in (20369,20370,20371,20384,28556):
 for f in c.archive(8,sprite):keys.add((8,sprite,f))
lines=['count=%d'%len(keys)]+['%d.%d.%d=%s'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)]
(res/'divination-conversion-ui-950.properties').write_text('\n'.join(lines)+'\n',encoding='ascii')
print('Divination stage prepared:',len(keys),'pins')
