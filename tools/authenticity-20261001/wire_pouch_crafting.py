from pathlib import Path
p=Path('Valthyron952/game/com/rs/game/player/client/Native950Interactions.java');s=p.read_bytes().decode('latin1')
old='        if(Native950Dyes.handlesPair(action.sourceItemId(),action.targetItemId())) {'
new='''        if(Native950RunePouchCrafting.pair(action.sourceItemId(),action.targetItemId())) {
            walking();player.setRouteEvent(null);player.resetWalkSteps();
            if(Native950RunePouchCrafting.dye(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId()))transactions++;
            observeInventory();return;
        }
'''+old
assert old in s;s=s.replace(old,new)
old='        if (!crafting.isEmpty() || !itemRecipes.isEmpty()) {'
new='''        java.util.List<Native950ProductionMenu.Choice> runePouches=Native950RunePouchCrafting.choices(player,action.itemId(),itemOption);
        if (!crafting.isEmpty() || !itemRecipes.isEmpty() || !runePouches.isEmpty()) {'''
assert old in s;s=s.replace(old,new)
old='            productionMenu.openChoices(crafting.isEmpty()?"Choose what to make":"Choose what to craft",choices);return;'
new='            choices.addAll(runePouches);\n'+old
assert old in s;s=s.replace(old,new)
p.write_bytes(s.encode('latin1'))
