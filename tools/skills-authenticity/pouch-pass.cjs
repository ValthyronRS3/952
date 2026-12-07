const fs=require('fs'),path=require('path');
const root=path.resolve(__dirname,'../..'),base=path.join(root,'Valthyron952/game/com/rs/game/player/client');
function edit(name,fn){const file=path.join(base,name+'.java'),backup=path.join(root,'backups/skills-authenticity-20260929/root',name+'.java');if(!fs.existsSync(backup))fs.copyFileSync(file,backup);const old=fs.readFileSync(file,'latin1'),next=fn(old.replace(/\r?\n/g,'\r\n')); if(next===old)throw new Error('No edit '+name);fs.writeFileSync(file,next,'latin1');}
function replace(s,a,b){if(!s.includes(a))throw new Error('Missing '+a.slice(0,80));return s.replace(a,b);}
function section(s,start,end,text){let a=s.indexOf(start),b=s.indexOf(end,a+start.length);if(a<0||b<0)throw Error('Missing section '+start);return s.slice(0,a)+text+'\r\n\r\n    '+s.slice(b);}
edit('Native950RunecraftingPouches',s=>{
 s=replace(s,' * The massive pouch\'s 42 fills before decay are NOT modelled: its article describes it crumbling to\r\n * dust rather than degrading, and the cache\'s 24204 is a stackable variant rather than a clearly\r\n * degraded form (see reports/runecrafting.md).',' * Massive pouches activate from stackable24204 into24205, spend756 per-essence charges,\r\n * and crumble only after the final stored essence is removed. Charges follow the exact item.');
 s=replace(s,'fill(p, pouch, itemId);','fill(p, pouch, itemId, slot);');
 s=replace(s,'empty(p, pouch); return true;','empty(p, pouch, slot); return true;');
 s=section(s,'public static void fill(Player p, Pouch pouch, int itemId) {','private static int chooseType',`public static void fill(Player p, Pouch pouch, int itemId) { fill(p,pouch,itemId,slotOf(p,itemId)); }
    static void fill(Player p,Pouch pouch,int itemId,int slot) {
        if(!ready(p)||slot<0||slot>=28)return;
        Item selected=p.getInventory().getItem(slot);if(selected==null||selected.getId()!=itemId||!pouch.holds(itemId))return;
        boolean massive=pouch==Pouch.MASSIVE;
        int level=massive?p.getSkills().getLevelForXp(Skills.RUNECRAFTING):p.getSkills().getLevel(Skills.RUNECRAFTING);
        if(level<pouch.level){p.sendMessage("You need a Runecrafting level of "+pouch.level+" to use this pouch.");return;}
        if(expansiveConflict(p,pouch)){p.sendMessage("The expansive pouch cannot be used alongside the other runecrafting pouches.");return;}
        Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);int base=pouch.ordinal()*FIELDS;
        int free=pouch.capacityOf(itemId)-tx.before[base+1];
        if(massive){
            if(!Native950RunecraftingPouchTxn.readable(p)||Native950RunecraftingPouchTxn.charges(selected)<0){p.sendMessage("That pouch's saved contents or charges are unavailable.");return;}
            if(itemId==24204&&Native950RunecraftingPouchTxn.usedOwned(p)){p.sendMessage("You can only have one massive pouch at a time.");return;}
            if(tx.before[base+1]>0&&!Native950RunecraftingPouchTxn.ownsContents(p,selected)){p.sendMessage("Another massive pouch already holds essence.");return;}
        }
        if(free<=0){p.sendMessage("Your pouch is full.");return;}
        int type=tx.before[base+1]>0?tx.before[base]:chooseType(p,tx.before[base+3]);
        int available=type==0?0:p.getInventory().getAmountOf(type);if(available<=0){p.sendMessage("You have no essence in your inventory.");return;}
        int moved=Math.min(free,available);Item replacement=null;boolean degraded=false;
        if(massive){int charges=Native950RunecraftingPouchTxn.charges(selected);if(charges==0){p.sendMessage("Empty your exhausted massive pouch before using another.");return;}
            int debit=Native950RunecraftingPouchTxn.chargedEssence(p,moved);
            replacement=Native950RunecraftingPouchTxn.active(selected,Math.max(0,charges-debit));tx.replace(slot,replacement);tx.owner(replacement);
        } else if(pouch.decays()&&!Native950ArchaeologyRelics.pouchProtector(p)&&tx.after[base+2]>0&&--tx.after[base+2]==0){
            replacement=new Item(pouch.degradedId);tx.replace(slot,replacement);degraded=true;
        }
        tx.after[base]=type;tx.after[base+1]+=moved;
        if(!tx.costs(new Item[]{new Item(type,moved)})||!tx.commit()){p.sendMessage("The essence could not be moved into your pouch.");return;}
        p.sendMessage("You fill your "+pouch.name.toLowerCase(Locale.ROOT)+" with "+moved+" essence.");
        if(degraded)p.sendMessage("Your "+pouch.name.toLowerCase(Locale.ROOT)+" has degraded and now holds less essence.");
    }`);
 s=section(s,'public static void empty(Player p, Pouch pouch) {','public static void check',`public static void empty(Player p,Pouch pouch) {
        int slot=pouch==Pouch.MASSIVE?Native950RunecraftingPouchTxn.filledSlot(p):slotOf(p,pouch.id);
        if(slot<0&&pouch!=Pouch.MASSIVE)slot=slotOf(p,pouch.degradedId);empty(p,pouch,slot);
    }
    static void empty(Player p,Pouch pouch,int slot){
        if(!ready(p)||slot<0||slot>=28)return;Item selected=p.getInventory().getItem(slot);
        if(selected==null||!pouch.holds(selected.getId()))return;
        int base=pouch.ordinal()*FIELDS;Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);
        if(tx.before[base+1]<=0){p.sendMessage("Your pouch is empty.");return;}
        if(pouch==Pouch.MASSIVE&&!Native950RunecraftingPouchTxn.ownsContents(p,selected))return;
        int moved=Math.min(tx.before[base+1],p.getInventory().getFreeSlots());
        if(moved<=0){p.sendMessage("You do not have enough space in your backpack.");return;}
        tx.after[base+1]-=moved;if(tx.after[base+1]==0)tx.after[base]=0;
        if(pouch==Pouch.MASSIVE){int charge=Native950RunecraftingPouchTxn.charges(selected);
            if(tx.after[base+1]==0){tx.owner(null);if(charge==0){tx.replace(slot,null);tx.crumbled=true;}}
            else if(Native950RunecraftingPouchTxn.owner(p)==null){Item migrated=Native950RunecraftingPouchTxn.active(selected,charge);tx.replace(slot,migrated);tx.owner(migrated);}
        }
        if(!tx.outputs(new Item[]{new Item(tx.before[base],moved)})||!tx.commit()){p.sendMessage("The essence could not be removed from your pouch.");return;}
        p.sendMessage("You take "+moved+" essence out of your "+pouch.name.toLowerCase(Locale.ROOT)+".");
    }`);
 s=replace(s,'int[] s = state(p);\r\n        int total = 0;', 'int[] s = state(p);\r\n        int total = 0;'); // marker remains intentional; more specific eligibility below
 s=replace(s,'if (s[base + 1] > 0 && s[base] == itemId && held(p, pouch) > 0) total += s[base + 1];','if (s[base + 1] > 0 && s[base] == itemId && held(p, pouch) > 0 && (pouch!=Pouch.MASSIVE||Native950RunecraftingPouchTxn.filledSlot(p)>=0)) total += s[base + 1];');
 s=section(s,'public static int take(Player p, int itemId, int amount) {','public static java.util.List',`public static int take(Player p,int itemId,int amount) {
        if(p==null||!p.isNative950()||amount<=0)return 0;
        int moved=Math.min(amount,available(p,itemId));Native950RunecraftingPouchTxn tx=new Native950RunecraftingPouchTxn(p);
        return moved>0&&tx.take(itemId,moved)&&tx.commit()?moved:0;
    }`);
 s=replace(s,'+ (pouch.decays() ? " Fills before it degrades: " + s[base + 2] + "." : ""));','+ (pouch.decays() ? " Fills before it degrades: " + s[base + 2] + "." : ""));\r\n        if(pouch==Pouch.MASSIVE){int slot=slotOf(p,itemId);Item item=slot<0?null:p.getInventory().getItem(slot);p.sendMessage("Charges remaining: "+(Native950ArchaeologyRelics.pouchProtector(p)?"Infinite - Relic active":Native950RunecraftingPouchTxn.charges(item)+"/756"));}');
 return s;
});
edit('Native950Runecrafting',s=>replace(s,'boolean exchanged=ingredients.isEmpty()?Native950Skilling.giveItems(p,produced)\r\n     :Native950Skilling.exchange(p,ingredients.toArray(new Item[0]),produced);','boolean exchanged=Native950RunecraftingPouchTxn.exchange(p,ingredients.toArray(new Item[0]),produced,pure-bagPure,data.pureOnly?0:normal-bagNormal,0);').replace('   Native950RunecraftingPouches.take(p,7936,pure-bagPure);\r\n   if(!data.pureOnly)Native950RunecraftingPouches.take(p,1436,normal-bagNormal);\r\n',''));
edit('Native950RunecraftingNecrotic',s=>replace(s,'boolean exchanged = ingredients.isEmpty() ? Native950Skilling.giveItems(p, new Item[]{produced}) : Native950Skilling.exchange(p, ingredients.toArray(new Item[0]), new Item[]{produced});','boolean exchanged = Native950RunecraftingPouchTxn.exchange(p,ingredients.toArray(new Item[0]),new Item[]{produced},0,0,used-bag);').replace('            Native950RunecraftingPouches.take(p, IMPURE_ESSENCE, used - bag);\n','').replace('            Native950RunecraftingPouches.take(p, IMPURE_ESSENCE, used - bag);\r\n',''));
edit('Native950RunecraftingCombination',s=>replace(s,'Native950Skilling.exchange(p, consumed.toArray(new Item[0]), produced)','Native950RunecraftingPouchTxn.exchange(p,consumed.toArray(new Item[0]),produced,batch-fromBackpack,0,0)').replace('        Native950RunecraftingPouches.take(p, Native950RunecraftingPouches.PURE_ESSENCE, batch - fromBackpack);\n','').replace('        Native950RunecraftingPouches.take(p, Native950RunecraftingPouches.PURE_ESSENCE, batch - fromBackpack);\r\n',''));
edit('Native950RunecraftingSoul',s=>{
 const start=s.indexOf('        if (fromBackpack > 0 && !Native950Skilling.exchange(p,');const end=s.indexOf('        p.sendMessage("You deposit "',start);if(start<0||end<0)throw Error('soul');
 return s.slice(0,start)+`        if (!Native950RunecraftingPouchTxn.exchange(p,fromBackpack==0?new Item[0]:new Item[]{new Item(Native950RunecraftingPouches.PURE_ESSENCE,fromBackpack)},new Item[0],moved-fromBackpack,0,0)) {p.sendMessage("The essence could not be deposited.");return false;}
        int fromPouches=moved-fromBackpack;s[0]+=moved;
`+s.slice(end);
});
edit('Native950InventoryDestroy',s=>{
 s=replace(s,'        if (!ordinary(type, source)) return Offer.refused','        if (!ordinary(type, source)) return Offer.refused');
 s=replace(s,'        if (all && !plan.offersAll) return Result.refused("You are not carrying more than one of those.");','        if (all && !plan.offersAll) return Result.refused("You are not carrying more than one of those.");\r\n        if(Native950RunecraftingPouchTxn.massive(plan.itemId)){int removed=Native950RunecraftingPouchTxn.destroy(player,plan.slot,anchor,all);return removed>0?new Result(removed,null):Result.refused("That pouch cannot be destroyed right now.");}');
 s=replace(s,'        return item != null && item.getAmount() >= 1 && item.getCharges() == 0 && item.getAttributes() == null','        if(item!=null&&Native950RunecraftingPouchTxn.massive(item.getId()))return Native950RunecraftingPouchTxn.charges(item)>=0;\r\n        return item != null && item.getAmount() >= 1 && item.getCharges() == 0 && item.getAttributes() == null');return s;
});
edit('Native950FeatureState',s=>replace(s,'            if(tag==Native950InventionMachines.TAG','            if(tag==Native950RunecraftingPouchTxn.TAG&&!Native950RunecraftingPouchTxn.validSaved(data))throw new CustodyException("Invalid saved massive pouch custody");\n            if(tag==Native950InventionMachines.TAG'));
console.log('Pouch transfers, massive lifecycle and four altar integrations updated.');
