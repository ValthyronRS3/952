from pathlib import Path
root=Path(__file__).resolve().parents[2]
base=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/runecrafting-bow-stage'
s=(base/'Native950Interactions.java').read_bytes().decode('latin1').replace('\r\n','\n')
hooks=[
('        if(Native950RunecraftingMasterwork.handlesPair(action.sourceItemId(),action.targetItemId()))',
'''        if(Native950RunecraftingBow.handlesPair(action.sourceItemId(),action.targetItemId())) {
            Native950RunecraftingBow.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;
        }
'''),
('        if(item!=null&&Native950RunecraftingMasterwork.handlesOption(action.itemId(),item.option(cacheOption)))',
'''        if(item!=null&&Native950RunecraftingBow.handlesItem(action.itemId(),cacheOption)) {
            Native950RunecraftingBow.open(player,action.slot(),action.itemId(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;
        }
''')]
for anchor,hook in hooks:
    assert s.count(anchor)==1,anchor
    assert hook not in s,'Already published'
    s=s.replace(anchor,hook+anchor,1)
(stage/'Native950Interactions.java').write_bytes(s.replace('\n','\r\n').encode('latin1'))
print('Staged two Runecrafting bow entry hooks against current source')
