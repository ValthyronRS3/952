const fs=require('fs');const base='Valthyron952/game/com/rs/game/player/client/';
function edit(file,fn){let s=fs.readFileSync(base+file,'latin1');fs.writeFileSync(base+file,fn(s),'latin1');}
function replace(s,a,b){if(!s.includes(a))throw Error('Missing '+a);return s.replace(a,b);}
edit('Native950Dungeoneering.java',s=>{
 s=replace(s,'|| "Trade".equals(npc.getNative950MenuOption(option));','|| "Trade".equals(npc.getNative950MenuOption(option)) || "Bind setup".equals(npc.getNative950MenuOption(option));');
 const marker='        if (npc.getId() == Native950DgRooms.SMUGGLER && "Trade".equals(npc.getNative950MenuOption(option)))';
 s=replace(s,marker,'        if (npc.getId() == Native950DgRooms.SMUGGLER && "Bind setup".equals(npc.getNative950MenuOption(option))) {\r\n            Native950DgFloor floor = Native950DgFloor.of(p);\r\n            if (floor != null && floor.contains(p) && floor.contains(npc)) Native950DgBinds.open(p);\r\n            return;\r\n        }\r\n'+marker);
 return s;
});
edit('Native950DgFloorAcceptance.java',s=>replace(s,'        check(Native950Dungeoneering.inAnyRoom(p) && Native950DeathPolicy.safeDeathReason',
 '        int binds = -1;\r\n        for (int i = 1; i <= 5; i++) if ("Bind setup".equals(smuggler.getNative950MenuOption(i))) binds = i;\r\n        check(binds > 0 && Native950Dungeoneering.handlesNpc(smuggler, binds), "the actual Smuggler Bind setup option is routed");\r\n        a.npc(smuggler, binds); safe(p, 4);\r\n        check(Native950DgBindsUi.opened(p), "encrypted Smuggler Bind setup opens the native four-loadout window");\r\n        a.button(116,27,1,-1,-1); safe(p,1);\r\n        check(!Native950DgBindsUi.opened(p), "Done returns from Smuggler setup to the floor");\r\n        check(Native950Dungeoneering.inAnyRoom(p) && Native950DeathPolicy.safeDeathReason'));
edit('Native950DgRewardsAcceptance.java',s=>{
 s=replace(s,'Native950DgBinds.confirmDestroy(p,61177);reply(a,13);','trash(a,61177);reply(a,13);');
 s=replace(s,'Native950DgBinds.confirmDestroy(p,61177);reply(a,8);','trash(a,61177);reply(a,8);');
 const helper=' static void trash(Native950BossSeamAcceptance.Client a,int id){Native950DgBinds.open(a.player);tick(1);int[] items=Native950DgBindsUi.items(Native950DgRewardState.read(a.player));int slot=-1;for(int i=0;i<16;i++)if(items[i]==id)slot=i;check(slot>=0,"bind exists in native pool before trash drag");int source=(116<<16)|Native950DgBindsUi.COMPONENTS[slot],target=(116<<16)|25;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(18);b.writeShortLE(-1);b.writeByte(source>>>8);b.writeByte(source);b.writeByte(source>>>24);b.writeByte(source>>>16);b.writeMediumLE(id);b.writeShortLE(-1);b.writeByte(target>>>16);b.writeByte(target>>>24);b.writeByte(target);b.writeByte(target>>>8);b.writeByte(255);b.writeByte(255);b.writeByte(255);a.send(12,b);tick(1);check(a.player.getDialogueManager().hasDialogue(),"encrypted pool-to-bin drag opens permanent-destroy confirmation");}\r\n';
 return replace(s,' static void take(Native950BossSeamAcceptance.Client a,FloorItem f){',helper+' static void take(Native950BossSeamAcceptance.Client a,FloorItem f){');
});
console.log('Smuggler route and real encrypted trash/drop acceptance integrated.');
