from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/gizmo-remove-stage';stage.mkdir(exist_ok=True)
source=root/'Valthyron952/game/com/rs/game/player/client'
def read(n):return (source/n).read_bytes().decode('latin1').replace('\r\n','\n')
def write(n,s):(stage/n).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
s=read('Native950InventionAugmented.java')
a=s.index('                p.getDialogueManager().startDialogue(new Dialogue() {',s.index('case GIZMO_DISSOLVER:'))
b=s.index('                return;',s.index('                });',a))
s=s[:a]+'                Native950InventionGizmoRemoveUi.open(p,deviceSlot,targetSlot);\n'+s[b:]
s=s.replace('p.sendMessage("The gizmo dissolves.");','p.sendMessage("You dissolve a gizmo from your item.");')
write('Native950InventionAugmented.java',s)
s=read('Native950InventionScreens.java')
s=s.replace('        Native950SpiritTreeRooterUi.close(p);','        Native950InventionGizmoRemoveUi.close(p);\n        Native950SpiritTreeRooterUi.close(p);')
s=s.replace('return Native950SpiritTreeRooterUi.handle(p,a)', 'return Native950InventionGizmoRemoveUi.handle(p,a) || Native950SpiritTreeRooterUi.handle(p,a)')
s=s.replace('        Native950SpiritTreeRooterUi.tick(p);','        Native950InventionGizmoRemoveUi.tick(p);\n        Native950SpiritTreeRooterUi.tick(p);')
write('Native950InventionScreens.java',s)
s=read('Native950Interactions.java').replace('        if (Native950InventionDiscoveryUi.dialogue(player,action)) return;','        if (Native950InventionGizmoRemoveUi.dialogue(player,action)) return;\n        if (Native950InventionDiscoveryUi.dialogue(player,action)) return;')
write('Native950Interactions.java',s)
keys={(3,1714,f) for f in c.archive(3,1714)}|{(12,n,0) for n in (1093,10836,8420,12155,10496,10896)}|{(19,36726>>8,36726&255)}
for line in (root/'Valthyron952/resources/native950/housing-confirm-ui-950.properties').read_text().splitlines():
    if '=' in line and line[0].isdigit():keys.add(tuple(map(int,line.split('=')[0].split('.'))))
for line in (root/'Valthyron952/resources/native950/invention-perks-950.tsv').read_text().splitlines():
    if line and line[0]!='#':keys.add((2,41,int(line.split('\t')[1])))
res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
(res/'invention-gizmo-remove-ui-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
print('Staged original1714+848 with',len(keys),'cache pins')
