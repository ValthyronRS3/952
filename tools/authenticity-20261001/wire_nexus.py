from pathlib import Path
import shutil,sys,hashlib
root=Path('Valthyron952/game/com/rs/game/player/client')
def edit(name,old,new):
 p=root/(name+'.java');b=Path('backups/authenticity-20261001')/p
 if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
 s=p.read_text();assert old in s,name;p.write_text(s.replace(old,new,1))
edit('Native950Skilling','        if(Native950RunePouchCosts.uses(player,consumed))return Native950RunePouchCosts.canExchange','        if(Native950Nexus.uses(player,consumed))return Native950Nexus.canExchange(player,consumed,produced);\n        if(Native950RunePouchCosts.uses(player,consumed))return Native950RunePouchCosts.canExchange')
edit('Native950Skilling','        if(Native950RunePouchCosts.uses(player,consumed))return Native950RunePouchCosts.exchange','        if(Native950Nexus.uses(player,consumed))return Native950Nexus.exchange(player,consumed,produced);\n        if(Native950RunePouchCosts.uses(player,consumed))return Native950RunePouchCosts.exchange')
edit('Native950Production','Native950RunePouches.stored(player,id)','Native950RunePouches.stored(player,id)+Native950Nexus.stored(player,id)')
edit('Native950FeatureState','            if(tag==Native950NecromancyStorage.TAG_CONTAINERS)', '            if(tag==Native950Nexus.TAG&&!Native950Nexus.validSaved(data))throw new CustodyException("Invalid saved nexus custody");\n            if(tag==Native950NecromancyStorage.TAG_CONTAINERS)')
edit('Native950NecromancyAbilityExpansion','!p.getInventory().containsItem(cost.getId(),cost.getAmount())','Native950Nexus.held(p,cost.getId())<cost.getAmount()')
edit('Native950Conjures','            long held=0;for(Item item:', '            long held=Native950Nexus.stored(p,id);for(Item item:')
edit('Native950Interactions','        Native950Achievements.tick(player);', '        Native950Nexus.tick(player);\n        Native950Achievements.tick(player);')
edit('Native950Interactions','        if(Native950RunePouches.handlesUse(', '        if(Native950Nexus.handlesUse(action.sourceItemId(),action.targetItemId())){Native950Nexus.use(player,action.sourceSlot(),action.sourceItemId(),action.targetSlot(),action.targetItemId());observeInventory();return;}\n        if(Native950RunePouches.handlesUse(')
edit('Native950Interactions','        if(Native950RunePouches.handlesItem(action.itemId(),itemOption))', '        if(Native950Nexus.handles(action.itemId(),itemOption)){Native950Nexus.action(player,action.slot(),action.itemId(),false,itemOption);observeInventory();return;}\n        if(Native950RunePouches.handlesItem(action.itemId(),itemOption))')
edit('Native950Interactions','        if(!bankOpen&&Native950RunePouches.handlesItem(action.itemId(),equippedOption))','        if(!bankOpen&&Native950Nexus.handles(action.itemId(),equippedOption)){Native950Nexus.action(player,action.slot(),action.itemId(),true,equippedOption);observeInventory();sendEquipment();return;}\n        if(!bankOpen&&Native950RunePouches.handlesItem(action.itemId(),equippedOption))')
sys.dont_write_bytecode=True;sys.path.insert(0,str(Path('tools').resolve()));import cache950 as c
pins=[]
for id in [56141,56142,56143,59358,59360,55336,55337,55338,55339,55340,55610,2355,1607]:
 pins.append(f'19.{id>>8}.{id&255}='+hashlib.sha256(c.archive(19,id>>8)[id&255]).hexdigest())
for id in [13776,18330]:pins.append(f'12.{id}.0='+hashlib.sha256(c.archive(12,id)[0]).hexdigest())
pins.append('2.5.974='+hashlib.sha256(c.archive(2,5)[974]).hexdigest())
Path('Valthyron952/resources/native950/nexus-950.properties').write_text('count='+str(len(pins))+'\n'+'\n'.join(pins)+'\n')
