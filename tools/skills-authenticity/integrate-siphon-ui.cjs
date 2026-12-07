const fs=require('fs');const base='Valthyron952/game/com/rs/game/player/client/';
function edit(file,fn){let s=fs.readFileSync(base+file,'latin1');const crlf=s.includes('\r\n');s=fn(s.replace(/\r\n/g,'\n')).replace(/\r\n/g,'\n');fs.writeFileSync(base+file,crlf?s.replace(/\n/g,'\r\n'):s,'latin1');}
function replace(s,a,b){a=a.replace(/\r\n/g,'\n');b=b.replace(/\r\n/g,'\n');if(!s.includes(a))throw Error('Missing '+a);return s.replace(a,b);}
edit('Native950InventionMechanisedSiphon.java',s=>{
 s=replace(s,'<p>APPROXIMATION: the retail configuration screen (interface 1899) is not bound; Configure is a chatbox menu.','<p>Configuration uses the native interface1899; storage and tooltip variables follow the saved device state.');
 s=replace(s,'    /** Store siphons of one kind from the backpack (up to 50 of each). */','    static boolean owned(Player p) { return carried(p) || p.getBank().containsItem(ID,1); }\r\n\r\n    /** Store siphons of one kind from the backpack (up to 50 of each). */');
 s=replace(s,'    public static int add(Player p, int siphonId, int wanted) {','    public static int add(Player p, int siphonId, int wanted) {\r\n        if (!Native950InventionItems.ready(p) || !carried(p) || !Native950EquipmentSiphon.isSiphon(siphonId) || wanted<=0) return 0;');
 s=replace(s,'        if (!Native950Skilling.exchange(p, new Item[]{new Item(siphonId, amount)}, new Item[0])) return 0;\r\n        if (crystal) s.crystalSiphons += amount; else s.siphons += amount;\r\n        Native950InventionDeviceState.save(p);',
 '        Native950FeatureState next=prepared(p,s,crystal,amount);if(next==null)return 0;\r\n        if (!Native950Skilling.exchange(p, new Item[]{new Item(siphonId, amount)}, new Item[0])) return 0;\r\n        if (crystal) s.crystalSiphons += amount; else s.siphons += amount;\r\n        next.commit(p);Native950InventionSiphonUi.sync(p);');
 s=replace(s,'    public static int remove(Player p, boolean crystal, int wanted) {','    public static int remove(Player p, boolean crystal, int wanted) {\r\n        if (!Native950InventionItems.ready(p) || !carried(p) || wanted<=0) return 0;');
 s=replace(s,'        if (!Native950Skilling.giveItem(p, id, amount)) return 0;\r\n        if (crystal) s.crystalSiphons -= amount; else s.siphons -= amount;\r\n        Native950InventionDeviceState.save(p);',
 '        Native950FeatureState next=prepared(p,s,crystal,-amount);if(next==null)return 0;\r\n        if (!Native950Skilling.giveItem(p, id, amount)) return 0;\r\n        if (crystal) s.crystalSiphons -= amount; else s.siphons -= amount;\r\n        next.commit(p);Native950InventionSiphonUi.sync(p);');
 s=replace(s,'    public static void check(Player p) {','    /** Preflight the saved balance before moving physical siphons. */\r\n    static Native950FeatureState prepared(Player p, Native950InventionDeviceState s, boolean crystal, int delta) {\r\n        Native950InventionDeviceState staged=Native950InventionDeviceState.decode(s.encode());\r\n        if(crystal)staged.crystalSiphons+=delta;else staged.siphons+=delta;\r\n        try{return Native950FeatureState.stored(p).with(Native950InventionDeviceState.TAG,staged.encode());}\r\n        catch(IllegalArgumentException full){p.sendMessage("Your siphon storage could not be saved; no siphons were moved.");return null;}\r\n    }\r\n\r\n    public static void check(Player p) {');
 const a=s.indexOf('    /** Configure: level 4-20');const b=s.indexOf('    static int typeBit(',a);if(a<0||b<0)throw Error('Configure missing');
 s=s.slice(0,a)+'    /** Configure through the cache\'s native four-type, level and storage controls. */\r\n    public static void configure(Player p) { Native950InventionSiphonUi.open(p); }\r\n\r\n'+s.slice(b);
 return s;
});
edit('Native950InventionScreens.java',s=>{
 s=replace(s,'        Native950InventionGizmoUi.close(p);','        Native950InventionSiphonUi.close(p);\r\n        Native950InventionGizmoUi.close(p);');
 s=replace(s,'        return Native950InventionGizmoUi.handle(p, a)','        return Native950InventionSiphonUi.handle(p,a) || Native950InventionGizmoUi.handle(p, a)');
 s=replace(s,'        Native950InventionGizmoUi.tick(p);','        Native950InventionSiphonUi.tick(p);\r\n        Native950InventionGizmoUi.tick(p);');return s;
});
edit('Native950InventionClientVars.java',s=>replace(s,'        Native950InventionGuild.publish(p);','        Native950InventionGuild.publish(p);\r\n        Native950InventionSiphonUi.sync(p);'));
edit('Native950Interactions.java',s=>{
 s=replace(s,'            if(settings.handle((Native950Actions.CountDialogueAction)action))return;','            if(Native950InventionSiphonUi.count(player,((Native950Actions.CountDialogueAction)action).count()))return;\r\n            if(settings.handle((Native950Actions.CountDialogueAction)action))return;');
 s=replace(s,'        if (action instanceof Native950Actions.PauseButtonAction && Native950BankHooks.cancelInput(player))','        if (action instanceof Native950Actions.PauseButtonAction && Native950InventionSiphonUi.cancel(player)) return;\r\n        if (action instanceof Native950Actions.PauseButtonAction && Native950BankHooks.cancelInput(player))');return s;
});
edit('Native950Invention.java',s=>{
 s=replace(s,'for(Recipe r:recipes())if(Native950InventionDiscovery.discoveredId(p,r.blueprintId))','for(Recipe r:recipes())if(Native950InventionDiscovery.discoveredId(p,r.blueprintId)&&(r.product!=Native950InventionMechanisedSiphon.ID||!Native950InventionMechanisedSiphon.owned(p)))');
 s=replace(s,'   if(!Native950InventionDiscovery.discoveredId(p,r.blueprintId))return','   if(r.product==Native950InventionMechanisedSiphon.ID&&Native950InventionMechanisedSiphon.owned(p))return "You already own a mechanised siphon.";\r\n   if(!Native950InventionDiscovery.discoveredId(p,r.blueprintId))return');return s;
});
edit('Native950InventionPocketDevicesAcceptance.java',s=>replace(s,'        require(menu != null && menu.isOpen(), "Configure did not open"); menu.close();','        require(Native950InventionSiphonUi.opened(f.player), "Configure did not open native1899"); Native950InventionSiphonUi.close(f.player);'));
console.log('Siphon native UI, atomic storage and unique manufacture integrated.');
