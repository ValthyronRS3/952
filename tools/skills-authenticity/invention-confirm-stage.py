from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/invention-confirm-stage';stage.mkdir(exist_ok=True)
source=root/'Valthyron952/game/com/rs/game/player/client'
def read(n):return (source/n).read_bytes().decode('latin1').replace('\r\n','\n')
def write(n,s):(stage/n).write_bytes(s.replace('\r\n','\n').replace('\n','\r\n').encode('latin1'))
s=read('Native950InventionItems.java');a=s.index('   p.getDialogueManager().startDialogue(new Dialogue(){',s.index('if(aId==AUGMENTOR'))
b=s.index('   });',a)+7
s=s[:a]+'''   BooleanSupplier selected=()->p.getInventory().getItem(baseSlot)==base&&p.getInventory().getItem(augmentorSlot)==augmentor
     &&base.getAmount()==baseAmount&&augmentor.getAmount()==augmentorAmount&&Native950ItemState.supported(base)&&before.equals(Native950ItemState.capture(base));
   Native950InventionConfirmUi.open(p,baseSlot,augmentorSlot,"Augment",
     "This will convert "+Native950Production.name(base.getId())+" into an augmented version which requires divine charges to use.<br><br>This process cannot be undone without using an augmentation dissolver.<br><br>Do you wish to continue?","OK",selected,
     current->augment(p,baseSlot,base.getId(),augmentorSlot,current));'''+s[b:]
s=s.replace('  p.getInventory().refresh();p.sendMessage("You augment', '  p.getSkills().addXp(com.rs.game.player.Skills.INVENTION,50);Native950SkillingPets.experience(p,com.rs.game.player.Skills.INVENTION,50);\n  p.getInventory().refresh();p.sendMessage("You augment')
write('Native950InventionItems.java',s)
s=read('Native950InventionAugmented.java')
s=s.replace('''                confirm(p, "Destroy the " + Native950Production.name(targetId) + " and keep its " + count + " gizmo(s)?",
                        () -> equipmentDissolve(p, deviceSlot, targetSlot, targetId, claim));''','''                Native950InventionConfirmUi.open(p,deviceSlot,targetSlot,"Dissolve equipment",
                        "You are about to destroy: "+Native950Production.name(targetId)+"<br><br>This will destroy the item and return all installed gizmos.<br><br>This cannot be undone.<br><br>Do you wish to continue?","OK",claim,
                        current -> equipmentDissolve(p,deviceSlot,targetSlot,targetId,current));''')
s=s.replace('''                confirm(p, "Remove the augmentation (gizmos and item XP are destroyed)?",
                        () -> augmentationDissolve(p, deviceSlot, targetSlot, targetId, claim));''','''                Native950InventionConfirmUi.open(p,deviceSlot,targetSlot,"Remove augmentation",
                        "You are about to remove the augmentation from: "+Native950Production.name(targetId)+"<br><br>The augmentor, installed gizmos and item experience will be lost.<br><br>This cannot be undone.<br><br>Do you wish to continue?","OK",claim,
                        current -> augmentationDissolve(p,deviceSlot,targetSlot,targetId,current));''')
s=s.replace('''                confirm(p, "Separate every gizmo from the " + Native950Production.name(targetId) + "?",
                        () -> separate(p, deviceSlot, targetSlot, targetId, claim, random.nextDouble()));''','''                Native950InventionConfirmUi.open(p,deviceSlot,targetSlot,"Separate equipment",
                        "You are about to separate the gizmos from: "+Native950Production.name(targetId)+"<br><br>This will return all installed gizmos. The item will keep its augmentation and experience.<br><br>Do you wish to continue?","OK",claim,
                        current -> separate(p,deviceSlot,targetSlot,targetId,current,random.nextDouble()));''')
a=s.index('    private static void confirm(');b=s.index('    static boolean dissolveGizmo(',a);s=s[:a]+s[b:]
s=s.replace('import com.rs.game.player.dialogue.Dialogue;\n','')
write('Native950InventionAugmented.java',s)
s=read('Native950EquipmentSiphon.java');a=s.index('        p.getDialogueManager().startDialogue(new Dialogue(){');b=s.index('        });',a)+11
s=s[:a]+'''        Native950InventionConfirmUi.open(p,source,target,"Siphon equipment",
            "Are you sure you want to siphon your item?<br><br>It is currently level <col=ffffff>"+level+"</col>.<br><br>You will gain <col=ffffff>"+(long)xp+"</col> base Invention XP.<br><br>The item's experience will be reset. Its augmentation and gizmos will be preserved.","SIPHON",claim,
            current->siphon(p,source,target,current,ThreadLocalRandom.current().nextDouble(),siphonId));'''+s[b:]
s=s.replace('import com.rs.game.player.dialogue.Dialogue;\n','').replace('&&refusal(p,item)==null&&Native950ChargePack.itemLevel(p,item)==level','&&refusal(p,item,siphonId)==null&&Native950ChargePack.itemLevel(p,item)==level')
write('Native950EquipmentSiphon.java',s)
s=read('Native950InventionScreens.java').replace('        Native950InventionGizmoRemoveUi.close(p);','        Native950InventionConfirmUi.close(p);\n        Native950InventionGizmoRemoveUi.close(p);').replace('return Native950InventionGizmoRemoveUi.handle(p,a)','return Native950InventionConfirmUi.handle(p,a) || Native950InventionGizmoRemoveUi.handle(p,a)').replace('        Native950InventionGizmoRemoveUi.tick(p);','        Native950InventionConfirmUi.tick(p);\n        Native950InventionGizmoRemoveUi.tick(p);')
write('Native950InventionScreens.java',s)
s=read('Native950Interactions.java').replace('        if (Native950InventionGizmoRemoveUi.dialogue(player,action)) return;','        if (Native950InventionConfirmUi.dialogue(player,action)) return;\n        if (Native950InventionGizmoRemoveUi.dialogue(player,action)) return;')
write('Native950Interactions.java',s)
s=read('Native950InventionItemsAcceptance.java').replace('check(f.p.getDialogueManager().hasDialogue(),"Encrypted Use did not open augmentation confirmation");','check(Native950InventionScreens.isOpen(f.p,848)&&!f.p.getDialogueManager().hasDialogue(),"Encrypted Use did not open native augmentation confirmation");').replace('f.response(1188,13)','f.response(848,12)').replace('f.response(1188,8)','f.response(848,21)')
write('Native950InventionItemsAcceptance.java',s)
keys={(19,n>>8,n&255) for n in (36725,36728,36961,41079,36730,38872)}
for line in (root/'Valthyron952/resources/native950/housing-confirm-ui-950.properties').read_text().splitlines():
    if '=' in line and line[0].isdigit():keys.add(tuple(map(int,line.split('=')[0].split('.'))))
res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
(res/'invention-confirm-ui-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
print('Staged five Invention native confirmation actions with',len(keys),'cache pins')
