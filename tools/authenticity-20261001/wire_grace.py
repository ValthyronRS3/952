from pathlib import Path
import shutil
root=Path('Valthyron952/game/com/rs')
def edit(rel,fn):
 p=root/rel;b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text();n=fn(s);assert s!=n,rel;p.write_text(n)
edit('game/player/client/Native950ItemVariables.java',lambda s:s.replace('return Native950RunePouches.filled(id)', 'return id==Native950GraceOfTheElves.WORN || Native950RunePouches.filled(id)').replace('if(Native950RunePouches.filled(item.getId()))','if(item.getId()==Native950GraceOfTheElves.WORN)return Native950GraceOfTheElves.variables(item);\n        if(Native950RunePouches.filled(item.getId()))'))
edit('game/player/client/Native950EquipmentActions.java',lambda s:s.replace('if (!ordinary(source)) return Result.refused("Equipping', 'if (id==Native950GraceOfTheElves.NEW&&!Native950GraceOfTheElves.approved(player,source)) return Result.refused("Wear the necklace from your backpack to confirm it will become untradeable.");\n        if (!ordinary(source)) return Result.refused("Equipping').replace('String blocked = removalsAllowed(player, change);','if(id==Native950GraceOfTheElves.NEW)change.nextEquipment[type.slot]=new Item(Native950GraceOfTheElves.WORN);\n        String blocked = removalsAllowed(player, change);',1))
edit('game/player/client/Native950BankPresets.java',lambda s:s.replace('types[slot]=Native950EquipmentTypes.resolve(rows[slot].getId());','if(rows[slot].getId()==Native950GraceOfTheElves.NEW)return "Wear your new Grace of the Elves once before equipping it through a preset.";\n            types[slot]=Native950EquipmentTypes.resolve(rows[slot].getId());'))
edit('game/player/client/Native950Interactions.java',lambda s:s.replace('Native950Nexus.tick(player);','Native950Nexus.tick(player);\n        Native950GraceOfTheElves.tick(player);').replace('if (equipmentOption > 0) {','if (equipmentOption > 0) {\n            if(Native950GraceOfTheElves.requestEquip(player,action.slot(),action.itemId(),equipmentOption))return;').replace('if(Native950EnhancedExcalibur.inventory(player,action))','if(item!=null&&Native950GraceOfTheElves.inventory(player,action.slot(),action.itemId(),item.option(cacheOption))){observeInventory();return;}\n        if(Native950EnhancedExcalibur.inventory(player,action))').replace('String[] equippedOptions=','if(!bankOpen&&Native950GraceOfTheElves.equipped(player,action.slot(),action.itemId(),action.option()))return;\n        String[] equippedOptions='))
# Locate the existing item-pair hook without relying on parameter names guessed from other handlers.
p=root/'game/player/client/Native950Interactions.java';s=p.read_text()
for line in s.splitlines():
 if 'Native950Nexus.handlesUse' in line or 'Native950RunePouches.handlesUse' in line:print('PAIR HOOK',line.strip())
edit('tools/modern/Native950CachePreflight.java',lambda s:s.replace('com.rs.game.player.client.Native950Nexus.verify();','com.rs.game.player.client.Native950Nexus.verify();\n        com.rs.game.player.client.Native950GraceOfTheElves.verify();'))
edit('game/player/client/Native950FeatureState.java',lambda s:s.replace('if(tag==Native950Nexus.TAG', 'if(tag==Native950GraceOfTheElves.TAG&&!Native950GraceOfTheElves.validSaved(value))throw new CustodyException("Invalid Grace enchantment/settings");\n                if(tag==Native950Nexus.TAG'))
