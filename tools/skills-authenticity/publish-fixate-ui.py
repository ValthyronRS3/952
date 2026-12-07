from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/fixate-ui-stage'
backup=root/'backups/skills-authenticity-20260929/root/fixate-ui-pass27';backup.mkdir(parents=True,exist_ok=True)
def preserve(p):
 if p.exists() and not (backup/p.name).exists():shutil.copy2(p,backup/p.name)
for name in ['Native950ArchaeologyFixate.java','Native950ArchaeologyFixateUi.java','Native950ArchaeologyFixateAcceptance.java','Native950ArchaeologyFixateUiAcceptance.java','Native950InventionP2Fixture.java']:
 preserve(base/name);shutil.copy2(stage/name,base/name)
for name,pairs in {
 'Native950InventionScreens.java':[
 ('        Native950ArchaeologyTeleportUi.close(p);','        Native950ArchaeologyFixateUi.close(p);\n        Native950ArchaeologyTeleportUi.close(p);'),
 ('        if(Native950DivinationHallUi.handle(p,a))return true;','        if(Native950ArchaeologyFixateUi.handle(p,a))return true;\n        if(Native950DivinationHallUi.handle(p,a))return true;'),
 ('        Native950ArchaeologyTeleportUi.tick(p);','        Native950ArchaeologyFixateUi.tick(p);\n        Native950ArchaeologyTeleportUi.tick(p);')],
 'Native950Interactions.java':[
 ('        if (Native950ArchaeologyTeleportUi.dialogue(player,action)) return;','        if (Native950ArchaeologyFixateUi.dialogue(player,action)) return;\n        if (Native950ArchaeologyTeleportUi.dialogue(player,action)) return;')]
}.items():
 p=base/name;s=p.read_bytes().decode('latin1').replace('\r\n','\n');preserve(p)
 for old,new in pairs:
  assert s.count(old)==1 and new not in s,(name,old)
  s=s.replace(old,new)
 p.write_bytes(s.replace('\n','\r\n').encode('latin1'))
resource=root/'Valthyron952/resources/native950/archaeology-fixate-ui-950.properties';preserve(resource)
shutil.copy2(stage/'resources/native950'/resource.name,resource)
print('Published native Fixate720/848 with narrow shared hooks; staged router snapshots were not copied')
