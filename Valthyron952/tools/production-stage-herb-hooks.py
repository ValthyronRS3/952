from pathlib import Path
base=Path('game/com/rs/game/player/client'); stage=Path('tools/production-staged')
changes={
'Native950Interactions.java':[
('        if(Native950PofUi.handle(player,action))return;', '        if(Native950HerbloreBagUi.handle(player,action)){observeInventory();return;}\n        if(Native950PofUi.handle(player,action))return;'),
('        if (Native950PofUi.closeModal(player)) return;', '        if (Native950HerbloreBagUi.closeModal(player)) return;\n        if (Native950PofUi.closeModal(player)) return;'),
('        Native950ArchaeologyUi.tick(player);', '        Native950HerbloreBagUi.tick(player);\n        Native950ArchaeologyUi.tick(player);')],
'Native950GroundPickup.java':[
('        if(result==null)result=Native950CraftingGemBags.pickup(player,item);','        if(result==null)result=Native950CraftingGemBags.pickup(player,item);\n        if(result==null)result=Native950HerbloreBag.pickup(player,item);')],
'Native950BankExtras.java':[
('            if (op == 8 && Native950CraftingGemBags.bag(a.itemId())) {','''            if (op == 8 && a.itemId() == Native950HerbloreBag.ITEM) {
                Item selected = a.slot() >= 0 && a.slot() < 28 ? player.getInventory().getItem(a.slot()) : null;
                if (selected == null || selected.getId() != a.itemId() || changedInventorySlots.contains(a.slot())) { reject.accept("The item in that slot has changed"); refresh.run(); return true; }
                Native950HerbloreBag.emptyBank(player, a.slot()); refresh.run(); return true;
            }
            if (op == 8 && Native950CraftingGemBags.bag(a.itemId())) {''')],
'Native950InventoryDestroy.java':[
('        if (Native950CraftingGemBags.bag(expectedId)', '        if (expectedId == Native950HerbloreBag.ITEM && Native950HerbloreBag.hasStored(player)) return Offer.refused("Empty your herb bag before destroying it.");\n        if (Native950CraftingGemBags.bag(expectedId)'),
('        if (Native950CraftingGemBags.bag(plan.itemId)', '        if (plan.itemId == Native950HerbloreBag.ITEM && Native950HerbloreBag.hasStored(player)) return Result.refused("Empty your herb bag before destroying it.");\n        if (Native950CraftingGemBags.bag(plan.itemId)')]
}
for name, edits in changes.items():
 s=(base/name).read_text(encoding='latin1')
 for before,after in edits:
  assert s.count(before)==1,(name,before,s.count(before))
  s=s.replace(before,after)
 (stage/name).write_bytes(s.replace('\n','\r\n').encode('latin1'))
