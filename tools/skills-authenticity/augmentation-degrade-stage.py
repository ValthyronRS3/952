from pathlib import Path
import sys,hashlib
sys.dont_write_bytecode=True
root=Path(__file__).resolve().parents[2];sys.path.insert(0,str(root/'tools'))
import cache950 as c
stage=root/'tools/skills-authenticity/augmentation-degrade-stage';source=root/'Valthyron952/game/com/rs/game/player/client'
s=(source/'Native950InventionAugmented.java').read_bytes().decode('latin1').replace('\r\n','\n')
s=s.replace('''            case AUGMENTATION_DISSOLVER:
                Native950InventionConfirmUi.open''','''            case AUGMENTATION_DISSOLVER:
                int dissolved=Native950AugmentationDissolver.outputId(target);
                if(dissolved<0){p.sendMessage("You can't remove augmentation from this item.");return;}
                Native950InventionConfirmUi.open''')
s=s.replace('''+Native950Production.name(targetId)+"<br><br>The augmentor, installed gizmos and item experience will be lost.''','''+Native950Production.name(targetId)+"<br><br>This will change into: "+Native950Production.name(dissolved)+".<br><br>The augmentor, installed gizmos and item experience will be lost.''')
s=s.replace('''        int original = p.getInventory().getItem(targetSlot).getInventionData().getOriginalItemId();
        if (original <= 0) return false;''','''        Item target=p.getInventory().getItem(targetSlot);
        int original=Native950AugmentationDissolver.outputId(target);
        if(original<=0)return false;''')
s=s.replace('''        p.sendMessage("The augmentation dissolves, leaving an ordinary " + Native950Production.name(original) + ".");''','''        p.sendMessage("The augmentation dissolves, leaving "+Native950Production.name(original)+".");''')
(stage/'Native950InventionAugmented.java').write_bytes(s.replace('\n','\r\n').encode('latin1'))
ids=(4151,36621,4712,36413,35553,4872,4720,36405,35557,35585,4749,36401,35569,4968,11724,36467,32645,36545,6739,36543,26579,36701,26581,26582,25654,36661,30493,30494,39648,39649)
res=stage/'resources/native950';res.mkdir(parents=True,exist_ok=True)
keys={(19,n>>8,n&255) for n in ids}
(res/'augmentation-dissolver-output-950.properties').write_text('count=%d\n'%len(keys)+''.join('%d.%d.%d=%s\n'%(*k,hashlib.sha256(c.archive(k[0],k[1])[k[2]]).hexdigest()) for k in sorted(keys)),encoding='ascii')
print('Staged augmentation-dissolver output correction with',len(keys),'fixture cache pins')
