"""Rebase only root32's narrow hooks onto current main, without publishing."""
from pathlib import Path
root=Path(__file__).resolve().parents[2];main=root/'Valthyron952/game/com/rs/game/player/client';stage=root/'tools/skills-authenticity/dg-fletching-stage'
edits={
 'Native950Interactions.java':[
 ('        if(Native950CraftingBowMaterials.pair(', '        if(Native950DgFletching.pair(action.sourceItemId(),action.targetItemId())){Native950DgFletching.use(player,action.sourceSlot(),action.targetSlot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}\n        if(Native950CraftingBowMaterials.pair('),
 ('        if(item!=null&&Native950FletchingProjects.handlesItem(', '        if(item!=null&&Native950DgFletching.handles(action.itemId(),item.option(cacheOption))){Native950DgFletching.item(player,action.slot(),()->{walking();player.setRouteEvent(null);player.resetWalkSteps();});observeInventory();return;}\n        if(item!=null&&Native950FletchingProjects.handlesItem(')],
 'Native950DgSpells.java':[
 ('for (Player m : f.members) showBook(m, true);','for (Player m : f.members) { showBook(m, true); Native950DgFletching.knife(m,true); }'),
 ('        showBook(p, false);','        showBook(p, false);\n        Native950DgFletching.knife(p,false);')],
 'Native950DaemonheimResources.java':[
 ('return ITEMS.contains(id)||','return Native950DgFletching.isDungeonItem(id)||ITEMS.contains(id)||')],
 'Native950DgPass2Acceptance.java':[
 ('            if (only.equals("runecraft"))','            if (only.equals("fletching")) Native950DgFletchingAcceptance.run(w,a,b);\n            if (only.equals("runecraft"))')]
}
for name,patches in edits.items():
 text=(main/name).read_text(encoding='cp1252');assert 'Native950DgFletching' not in text,name
 for old,new in patches:assert text.count(old)==1,(name,old);text=text.replace(old,new)
 (stage/name).write_text(text,encoding='cp1252')
print('Rebased four root32 integration hooks; main untouched')
