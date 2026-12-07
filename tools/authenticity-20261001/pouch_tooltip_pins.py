import sys,hashlib,shutil
from pathlib import Path
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()))
import cache950 as c
keys=[(12,5828,0),(12,13776,0),(17,11885>>8,11885&255)]+[(2,69,v) for v in [33774,33775,33776,33777,33778,33779,21604,21605]]
lines=[]
for idx,group,file in keys:
 raw=c.archive(idx,group)[file]
 label=str(idx)+'.'+str(group)+'.'+str(file)
 lines.append(label+'='+hashlib.sha256(raw).hexdigest())
Path('Valthyron952/resources/native950/rune-pouch-tooltip-950.properties').write_text('count='+str(len(lines))+'\n'+'\n'.join(lines)+'\n')
p=Path('Valthyron952/game/com/rs/game/player/client/Native950ItemVariables.java');dest=Path('backups/authenticity-20261001')/p;dest.parent.mkdir(parents=True,exist_ok=True)
if not dest.exists():shutil.copy2(p,dest)
s=p.read_bytes().decode('latin1');s=s.replace('return Native950CraftingLongProjects.supports(id)', 'return Native950RunePouches.filled(id) || Native950CraftingLongProjects.supports(id)');s=s.replace('if(Native950CraftingLongProjects.supports(item.getId()))', 'if(Native950RunePouches.filled(item.getId()))return Native950RunePouchTooltip.of(item);\n        if(Native950CraftingLongProjects.supports(item.getId()))');p.write_bytes(s.encode('latin1'))
