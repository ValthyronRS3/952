const fs=require('fs');const base='Valthyron952/game/com/rs/game/player/client/';
function edit(file,fn){let s=fs.readFileSync(base+file,'latin1');s=fn(s);fs.writeFileSync(base+file,s,'latin1');}
function replace(s,a,b){if(!s.includes(a))throw Error('Missing: '+a.slice(0,70));return s.replace(a,b);}
edit('Native950DgBinds.java',s=>{
 s=replace(s,'static int capacity(Player p){return 14;} // Hard-achievement16 and potion benefits await native achievement ownership.','static int capacity(Player p){return Native950DgTasks.hardComplete(p)?16:14;}');
 s=replace(s,'int count=0;boolean off=false;','int count=0;boolean off=false,main=false;');
 s=replace(s,'if(type!=null&&type.slot==Equipment.SLOT_SHIELD)off=true;}return count<=limit(p)+(off?1:0);','if(type!=null&&type.slot==Equipment.SLOT_SHIELD)off=true;if(type!=null&&type.slot==Equipment.SLOT_WEAPON&&!type.twoHanded)main=true;}return count<=limit(p)+(off&&main?1:0);');
 s=replace(s,'Your fourteen-item bind pool is full.','Your bind pool is full.');
 const start=s.indexOf(' static void open(Player p){');const end=s.indexOf('\n static void edit(Player p,int set)',start);
 if(start<0||end<0)throw Error('open method missing');
 s=s.slice(0,start)+' static void open(Player p){Native950DgBindsUi.open(p);}\r'+s.slice(end);
 s=replace(s,'static boolean handleButton(Player p,Native950Actions.InterfaceAction action){return false;} // Native authenticated dialogue owns1188.','static boolean handleButton(Player p,Native950Actions.InterfaceAction action){return Native950DgBindsUi.handle(p,action);}');
 s=replace(s,'static void refresh(Player p){p.getInventory().refresh();p.getEquipment().refresh();p.getAppearence().generateAppearenceData();}','static void refresh(Player p){p.getInventory().refresh();p.getEquipment().refresh();p.getAppearence().generateAppearenceData();Native950DgBindsUi.refresh(p);}');
 return s;
});
edit('Native950DgPartyUi.java',s=>replace(s,'static boolean handle(Player p, Native950Actions.InterfaceAction a) {','static boolean handle(Player p, Native950Actions.InterfaceAction a) {\r\n        if (Native950DgBinds.handleButton(p,a)) return true;'));
edit('Native950DgRewardsAcceptance.java',s=>replace(s,'Native950DgBinds.open(p);reply(a,23);check(p.getDialogueManager().hasDialogue(),"encrypted fourth-loadout choice opens native configuration");reply(a,13);','Native950DgBinds.open(p);tick(1);check(Native950DgBindsUi.opened(p),"native bound setup116 opens");a.button(116,21,1,-1,-1);tick(1);'));
console.log('Native Dungeoneering binding UI integration ready.');
