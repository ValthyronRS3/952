from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/arch-shop-stage';res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
source=root/'Valthyron952/game/com/rs/game/player/client'
s=(source/'Native950ArchaeologyState.java').read_bytes().decode('latin1')
if 'static byte[] encodeProgress(Progress s)' not in s:
 s=s.replace('    public static void store(Player p, Progress s) {','    public static void store(Player p, Progress s) { Native950FeatureState.put(p, TAG_PROGRESS, encodeProgress(s)); }\r\n    static byte[] encodeProgress(Progress s) {')
 s=s.replace('        Native950FeatureState.put(p, TAG_PROGRESS, bytes.toByteArray());','        return bytes.toByteArray();')
(stage/'Native950ArchaeologyState.java').write_bytes(s.encode('latin1'))
s=(source/'Native950ArchaeologyGuild.java').read_bytes().decode('latin1')
s=s.replace('else if (npc.getId() == EZREAL && menu != null) menu.openChoices("Archaeology Guild Shop", shop(p));','else if (npc.getId() == EZREAL) Native950ArchaeologyGuildShop.open(p,npc);')
(stage/'Native950ArchaeologyGuild.java').write_bytes(s.encode('latin1'))
s=(source/'Native950Interactions.java').read_bytes().decode('latin1')
if 'Native950ArchaeologyGuildShop.handle(player,action)' not in s:
 s=s.replace('        if(Native950SafecrackingShop.handle(player,action))return;', '        if(Native950ArchaeologyGuildShop.handle(player,action))return;\r\n        if(Native950SafecrackingShop.handle(player,action))return;')
 s=s.replace('        if (Native950SafecrackingShop.closeModal(player)) return;', '        if(Native950ArchaeologyGuildShop.closeModal(player))return;\r\n        if (Native950SafecrackingShop.closeModal(player)) return;')
 s=s.replace('        Native950SafecrackingShop.tick(player);', '        Native950ArchaeologyGuildShop.tick(player);\r\n        Native950SafecrackingShop.tick(player);')
 s=s.replace('        Native950ArchaeologyUi.close(player);','        Native950ArchaeologyGuildShop.close(player);\r\n        Native950ArchaeologyUi.close(player);')
 if s.count('Native950ArchaeologyGuildShop.')!=4:raise RuntimeError('Could not find all current router anchors')
(stage/'Native950Interactions.java').write_bytes(s.encode('latin1'))
keys=set()
def group(index,group):
 for file in c.archive(index,group):keys.add((index,group,file))
group(3,1594)
for line in (root/'Valthyron952/resources/native950/farming-garden-ui-950.properties').read_text().splitlines():
 if line.startswith('12.'):keys.add(tuple(map(int,line.split('=')[0].split('.'))))
for script in (3412,19889,1365,11092,11093,11):group(12,script)
keys.add((22,34342>>5,34342&31));keys.add((17,15883>>8,15883&255))
for enum in (5704,7933,7934):keys.add((17,enum>>8,enum&255))
for _,struct in c.enum(15883).items():
 if struct==4294967295:continue
 keys.add((22,struct>>5,struct&31))
 params=c.params(struct);item=params.get(4851,-1)
 if item>=0:keys.add((19,item>>8,item&255))
for bit in (27175,27176):keys.add((2,69,bit))
keys.add((18,26937>>7,26937&127))
lines=['count=%d'%len(keys)]
for key in sorted(keys):lines.append('%d.%d.%d=%s'%(*key,hashlib.sha256(c.archive(key[0],key[1])[key[2]]).hexdigest()))
(res/'archaeology-guild-shop-950.properties').write_text('\n'.join(lines)+'\n',encoding='ascii')
print('Prepared',len(keys),'native Guild Shop cache pins and staged state encoder')
