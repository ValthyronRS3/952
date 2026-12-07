from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/runecrafting-bow-stage'
def write(target,data):
    backup=root/'backups/skills-authenticity-20260929/root'/target.relative_to(root)
    if target.exists() and not backup.exists():
        backup.parent.mkdir(parents=True,exist_ok=True);backup.write_bytes(target.read_bytes())
    target.parent.mkdir(parents=True,exist_ok=True);target.write_bytes(data)
for name in ['Native950RunecraftingBow.java','Native950RunecraftingBowAcceptance.java']:
    write(base/name,(stage/name).read_bytes().replace(b'\r\n',b'\n').replace(b'\n',b'\r\n'))
for source in (stage/'resources/native950').glob('*'):
    write(root/'Valthyron952/resources/native950'/source.name,source.read_bytes())
# Merge only the two reviewed hooks; never replace unrelated concurrent router edits.
router=base/'Native950Interactions.java'
s=router.read_bytes().decode('latin1').replace('\r\n','\n')
staged=(stage/'Native950Interactions.java').read_bytes().decode('latin1').replace('\r\n','\n')
for kind,anchor in [('Pair','        if(Native950RunecraftingMasterwork.handlesPair(action.sourceItemId(),action.targetItemId()))'),('Item','        if(item!=null&&Native950RunecraftingMasterwork.handlesOption(action.itemId(),item.option(cacheOption)))')]:
    marker='        if(Native950RunecraftingBow.handlesPair(' if kind=='Pair' else '        if(item!=null&&Native950RunecraftingBow.handlesItem('
    assert marker not in s,'Already published'
    start=staged.index(marker);end=staged.index(anchor,start)
    assert s.count(anchor)==1,anchor
    s=s.replace(anchor,staged[start:end]+anchor,1)
write(router,s.replace('\n','\r\n').encode('latin1'))
print('Published two native Runecrafting sapphire recipes and their exact entry hooks')
