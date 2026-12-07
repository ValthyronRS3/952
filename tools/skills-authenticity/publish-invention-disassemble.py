from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/invention-disassemble-stage'
backup=root/'backups/skills-authenticity-20260929/root/invention-disassemble-pass30'
backup.mkdir(parents=True,exist_ok=True)
def preserve(p):
 if p.exists() and not (backup/p.name).exists():shutil.copy2(p,backup/p.name)
for name in ['Native950InventionConfirmUi.java','Native950InventionDisassembleUi.java','Native950InventionDisassembleUiAcceptance.java']:
 preserve(base/name);shutil.copy2(stage/name,base/name)
p=base/'Native950Invention.java';preserve(p)
s=p.read_bytes().decode('latin1').replace('\r\n','\n')
old='  if(Native950InventionAugmented.augmented(selected)||Native950InventionAugmented.gizmoItem(selected)){'
new='  if(Native950InventionAugmented.augmented(selected)){Native950InventionDisassembleUi.open(p,slot,id);return true;}\n  if(Native950InventionAugmented.gizmoItem(selected)){'
assert s.count(old)==1
p.write_bytes(s.replace(old,new).replace('\n','\r\n').encode('latin1'))
p=root/'Valthyron952/resources/native950/invention-disassemble-ui-950.properties';preserve(p);shutil.copy2(stage/'resources/native950'/p.name,p)
print('Published actual augmented-disassembly native848 warning and single-item custody')
