package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950HousingActions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real cache, encrypted native IF buttons + placement128, real service and instance. No profile I/O. */
public final class Native950HousingUiAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        if(args.length!=1)throw new IllegalArgumentException("950 flat cache path required");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            Native950HousingCatalog.verifyCacheBindings();Native950HousingUi.verifyCacheBindings();
            try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){run(f);tutorial(f);}
            finally{Native950Instances.releaseAll();}return null;
        }).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" housing UI checks; encrypted storage/select/preview/place/move/remove/room and stale input with real service/scene.");System.exit(0);
    }
    private static Native950HousingState state(Native950ProductionThirdPassAcceptance.Fixture f){return Native950HousingState.get(f.player);}
    private static void settle(Native950ProductionThirdPassAcceptance.Fixture f){if(f.player.getNextWorldTile()!=null){f.player.setLocation(f.player.getNextWorldTile());f.player.setNextWorldTile(null);World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();}f.player.resetWalkSteps();f.player.resetMasks();f.drain();}
    private static void input(Native950ProductionThirdPassAcceptance.Fixture f,ByteBuf b){
        f.channel.writeInbound(b);f.channel.runPendingTasks();int n=f.transport.drainActions(a->{
            if(a instanceof Native950Actions.InterfaceAction){Native950Actions.InterfaceAction v=(Native950Actions.InterfaceAction)a;if(Native950HousingUi.process(f.player,v.interfaceId(),v.componentId(),v.slot(),v.itemId(),v.option()))return;}
            if(a instanceof com.rs.network.protocol.modern950.Native950ComponentValueActions.Selection){f.player.getInterfaceManager().handleNative950SettingValue((com.rs.network.protocol.modern950.Native950ComponentValueActions.Selection)a);return;}
            if(a instanceof Native950HousingActions.Placement){Native950HousingUi.place(f.player,(Native950HousingActions.Placement)a);return;}
            if(a instanceof Native950Actions.CountDialogueAction&&Native950HousingUi.count(f.player,((Native950Actions.CountDialogueAction)a).count()))return;
            f.input.handle(a);
        });check(n==1,"Encrypted housing packet did not reach semantic action queue: "+f.transport.terminalFailure());settle(f);
    }
    private static void click(Native950ProductionThirdPassAcceptance.Fixture f,int face,int component,int slot,int item,int option){
        int[] ops={18,122,89,100,81};int hash=face<<16|component;ByteBuf b=Unpooled.buffer(10);b.writeByte(ops[option-1]+f.clientCipher.getAsInt());b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);input(f,b);
    }
    private static void selection(Native950ProductionThirdPassAcceptance.Fixture f,int hash,int slot,int value,boolean selected){ByteBuf b=Unpooled.buffer(12);b.writeByte(124+f.clientCipher.getAsInt());b.writeByte(value>>>8);b.writeByte(value);b.writeByte(value>>>24);b.writeByte(value>>>16);b.writeShort(slot);b.writeIntLE(hash);b.writeByte(128-(selected?1:0));input(f,b);}
    private static void arrivalAck(Native950ProductionThirdPassAcceptance.Fixture f,int firstPacket,int firstScript,int value){
        byte[] expected=Native950Packets.runClientScript(5181,365<<16|19,12545,41743,0,value).payload();boolean found=false;
        for(int i=firstPacket;i<f.captured.size();i++){Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p=f.captured.get(i);if(p.kind==ServerPacket.RUNCLIENTSCRIPT&&java.util.Arrays.equals(expected,p.body))found=true;}
        check(found,"Arrival redraw carries the committed enum value directly, without waiting for client varbit application");
        check(!f.scripts.subList(firstScript,f.scripts.size()).contains(2929),"Arrival cannot rebuild the full page using the old client varbit");
    }
    /** Exercise the exact per-session input gate with encrypted competing native notifications. */
    private static void placementWalks(Native950ProductionThirdPassAcceptance.Fixture f,int bx,int by){
        for(int mode=0;mode<4;mode++){
            f.player.resetWalkSteps();ByteBuf b=Unpooled.buffer(32);int expected=mode==2?1:2;
            for(int step=0;step<expected;step++){
                boolean placement=mode!=2&&(mode==0?step==1:step==0);
                if(placement){int packed=(bx-1)<<14|by+10;b.writeByte(128+f.clientCipher.getAsInt());b.writeByte(128);b.writeByte(packed>>>16);b.writeByte(packed>>>24);b.writeByte(packed);b.writeByte(packed>>>8);}
                else {boolean minimap=mode==3;int x=f.player.getX()+1,y=f.player.getY();b.writeByte((minimap?78:88)+f.clientCipher.getAsInt());b.writeShort(y);b.writeByte(128);b.writeByte(x+128);b.writeByte(x>>>8);if(minimap)b.writeZero(13);}
            }
            f.channel.writeInbound(b);f.channel.runPendingTasks();Native950HousingInput gate=new Native950HousingInput(f.player);final int[] routed={0};
            int count=f.transport.drainActions(a->{if(gate.handle(a))return;if(a instanceof Native950Actions.WalkRequest){routed[0]++;f.player.addWalkSteps(f.player.getX()+1,f.player.getY(),1,false);}});
            check(count==expected,"Encrypted placement/walk input batch is fully decoded");
            check(mode<2?f.player.getWalkSteps().isEmpty():routed[0]==1&&!f.player.getWalkSteps().isEmpty(),mode==0?"Rejected placement cancels earlier companion walk":mode==1?"Companion world walk after rejected placement is suppressed":mode==2?"Alt-only native walk remains usable during preview":"Explicit minimap walk remains usable after placement input");
            check(Native950HousingUi.activePlacement(f.player),"Rejected placement keeps the admitted preview for a corrected retry");f.player.resetWalkSteps();f.drain();
        }
    }
    private static void confirmRoom(Native950ProductionThirdPassAcceptance.Fixture f){
        check(Native950HousingConfirmUi.pending(f.player),"Room shape awaits the actual native CONFIRM window");
        ByteBuf b=Unpooled.buffer(7);b.writeByte(101+f.clientCipher.getAsInt());b.writeInt(848<<16|21);b.writeByte(255);b.writeByte(127);input(f,b);
    }
    private static void amount(Native950ProductionThirdPassAcceptance.Fixture f,long amount){ByteBuf b=Unpooled.buffer(9);b.writeByte(120+f.clientCipher.getAsInt());b.writeLong(amount);input(f,b);}
    private static void place(Native950ProductionThirdPassAcceptance.Fixture f,int x,int y,int plane,int rot){int packed=plane<<28|x<<14|y;ByteBuf b=Unpooled.buffer(6);b.writeByte(128+f.clientCipher.getAsInt());b.writeByte(rot+128);b.writeByte(packed>>>16);b.writeByte(packed>>>24);b.writeByte(packed);b.writeByte(packed>>>8);input(f,b);}
    private static void talk(Native950ProductionThirdPassAcceptance.Fixture f,int id){
        com.rs.game.npc.NPC actor=null;
        for(int x=3210;x<3240&&actor==null;x++)for(int y=3255;y<3280;y++)if(World.isFloorFree(0,x,y,1)&&World.isFloorFree(0,x+1,y,1)){
            f.player.setLocation(new WorldTile(x,y,0));f.player.resetMasks();World.updateEntityRegion(f.player);
            com.rs.game.npc.NPC npc=com.rs.game.npc.NPC.createNative950Diagnostic(id,new WorldTile(x+1,y,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
            if(Native950NpcReach.canInteract(f.player,npc)){actor=npc;break;}World.removeNPC(npc);
        }
        check(actor!=null,"Tutorial speaker has an adjacent real map tile");
        try{int op=0;String menu="";for(int n=1;n<=5;n++){menu+=actor.getNative950MenuOption(n)+"/";if(Native950HousingTutorial.handlesNpc(actor,n))op=n;}check(op>0,"Current tutorial NPC "+id+" "+actor.getName()+" has Talk-to: "+menu);Native950HousingTutorial.interact(f.player,actor,op);}
        finally{World.removeNPC(actor);f.player.getDialogueManager().finishDialogue();settle(f);}
    }
    private static void tutorial(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
        Native950HousingUi.close(f.player);f.clear();Native950HousingState.EMPTY.commit(f.player);f.level(Skills.CONSTRUCTION,1);
        check(!Native950Achievements.complete(f.player,5010),"The housing quest achievement is incomplete before the tutorial");
        talk(f,14862);check(state(f).tutorialStage==1&&Native950HousingUi.tutorialFlag(1)==5,"Alfred starts current quest at native5");
        talk(f,4247);int junkCount=0;for(Native950HousingState.Furniture j:state(f).furniture())if(Native950HousingTutorial.junk(j.itemId))junkCount++;
        check(state(f).owned&&state(f).tutorialStage==2&&state(f).rooms().size()==1&&junkCount==7&&state(f).furniture().size()==8&&Native950HousingTutorial.hasHousePortal(state(f)),"Estate agent grants the free plot, seven pieces of lesson junk (4 broken + 3 cobwebs) and the house portal");
        Native950Instances.releaseAll();f.player.setLocation(new WorldTile(2939,3223,0));World.updateEntityRegion(f.player);f.player.resetMasks();
        check(Native950Housing.enter(f.player,false),"Tutorial house enters with no coins");settle(f);
        check(Native950HousingScene.localX(f.player)==23&&Native950HousingScene.localY(f.player)==16&&f.player.getPlane()==0,"Entry lands in front of the placed house portal, not at a fixed plot tile: "+Native950HousingScene.localX(f.player)+","+Native950HousingScene.localY(f.player)+","+f.player.getPlane());
        click(f,1665,30,-1,-1,1);check(!Native950Housing.building(f.player),"Junk lesson refuses other House Controls (transcript: You can't do that now.)");
        click(f,1665,26,-1,-1,1);check(Native950Housing.removing(f.player)&&Native950Housing.building(f.player),"Encrypted Remove Furniture button enters the retail removal mode");
        int pbx=Native950HousingScene.baseX(f.player),pby=Native950HousingScene.baseY(f.player);
        for(Native950HousingState.Furniture placed:new java.util.ArrayList<Native950HousingState.Furniture>(state(f).furniture())){
            Native950HousingCatalog.Furniture def=Native950HousingCatalog.furniture(placed.itemId);com.rs.game.WorldObject o=World.getObjectWithSlot(new WorldTile(pbx+placed.x,pby+placed.y,placed.z),com.rs.game.Region.OBJECT_SLOTS[def.shape]);
            check(o!=null&&o.getId()==def.objectId,"Placed furniture "+def.name+" is a live scene object");
            if(!Native950HousingTutorial.junk(placed.itemId))continue;
            f.object(o,5);f.run(16);check(state(f).furniture(placed.id)==null&&state(f).stored(placed.itemId)>=1,"Encrypted click on "+def.name+" in removal mode returns it to storage");
        }
        check(state(f).tutorialStage==3&&!Native950HousingScene.inside(f.player)&&state(f).furniture().size()==1,"Last junk removal advances lesson and exits house; the house portal stays placed");
        talk(f,14862);check(state(f).tutorialStage==4&&f.amount(Native950HousingTutorial.LOG)==2,"Alfred supplies exactly two quest logs");
        com.rs.game.WorldObject sawmill=f.station(139148);Native950HousingTutorial.station(f.player,sawmill);f.run(20);
        check(state(f).tutorialStage==5&&f.amount(Native950HousingTutorial.PLANK)==2&&f.amount(Native950HousingTutorial.LOG)==0,"Sawmill consumes quest logs through actual production loop");
        f.give(2347,1);f.give(8794,1);com.rs.game.WorldObject bench=f.station(139147);check(Native950HousingUi.openConstruction(f.player,bench),"Native tutorial furniture workbench opens");f.drain();
        click(f,1516,25,261,-1,1);click(f,1516,23,-1,-1,1);f.run(20);
        check(state(f).tutorialStage==6&&f.amount(Native950HousingTutorial.CHAIR)==1&&f.amount(Native950HousingTutorial.PLANK)==0,"Native Construct makes cache tutorial chair61880");
        f.player.setLocation(new WorldTile(2939,3221,0));f.player.resetMasks();World.updateEntityRegion(f.player);check(Native950HousingUi.openStorage(f.player),"Tutorial storage opens");f.drain();
        click(f,1518,18,f.slot(Native950HousingTutorial.CHAIR),Native950HousingTutorial.CHAIR,1);
        check(state(f).tutorialStage==7&&state(f).stored(Native950HousingTutorial.CHAIR)==1,"Native storage advances actual tutorial custody");
        Native950HousingUi.close(f.player);check(Native950Housing.enter(f.player,true),"Reenter for native build lesson");settle(f);
        int bx=Native950HousingScene.baseX(f.player),by=Native950HousingScene.baseY(f.player);click(f,1512,16,261,-1,1);place(f,bx+23,by+23,0,0);
        check(state(f).tutorialStage==8&&state(f).stored(Native950HousingTutorial.CHAIR)==0,"Native mouse places tutorial chair and advances stage");
        int chair=-1;for(Native950HousingState.Furniture placedChair:state(f).furniture())if(placedChair.itemId==Native950HousingTutorial.CHAIR)chair=placedChair.id;Native950HousingUi.selectFurniture(f.player,261,chair,-1);place(f,bx+24,by+23,0,0);
        check(state(f).tutorialStage==9,"Moving exact tutorial chair advances stage");
        check(Integer.valueOf(62|(127<<6)).equals(f.varps.get(12904))&&f.scripts.contains(20744),"Room lesson publishes native Room Shapes category and its verified redraw hook");
        click(f,1512,12,63,-1,1);check(Integer.valueOf(62|(127<<6)).equals(f.varps.get(12904)),"Tutorial category guard matches native scripts instead of admitting invisible furniture rows");
        Native950Housing.buildMode(f.player,false);Native950Housing.buildMode(f.player,true);settle(f);
        check(Integer.valueOf(62|(127<<6)).equals(f.varps.get(12904)),"Reopening build mode restores Room Shapes for the active room lesson");
        click(f,1512,12,62,-1,1);click(f,1512,16,1,-1,1);confirmRoom(f);place(f,bx+36,by+24,0,0);
        check(state(f).tutorialStage==10&&state(f).rooms().size()==2&&f.amount(995)==0,"Tutorial Square room costs zero and advances stage");
        int room=state(f).rooms().get(1).id;check(Native950Housing.doorway(f.player,room,0,1),"Lesson doorway can become window");settle(f);
        check(state(f).counter("tutorial_door")==1,"Doorway edit records durable lesson objective");
        check(!Native950Achievements.complete(f.player,5010),"Finished house lessons still require Alfred's quest completion");
        click(f,1665,24,-1,-1,1);
        com.rs.cache.loaders.VarBitDefinitions houseQuestBit=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(61434);
        f.varps.remove(houseQuestBit.baseVar);f.varps.remove(1297);talk(f,14862);
        check(f.varps.containsKey(houseQuestBit.baseVar)&&(f.varps.get(houseQuestBit.baseVar)>>>houseQuestBit.startBit&com.rs.game.player.VarsManager.masklookup[houseQuestBit.endBit-houseQuestBit.startBit])==100,"Alfred completion publishes native quest stage100 immediately outside the house for free spell visibility");
        check(Integer.valueOf(Native950QuestRegistry.questPoints(f.player)).equals(f.varps.get(1297)),"Alfred completion publishes the earned Quest Point without reopening a journal");
        check(state(f).tutorialStage==11&&Native950HousingUi.tutorialFlag(11)==100,"Alfred completes current quest exactly once");
        check(Native950Achievements.complete(f.player,5010),"Alfred's actual completion awards the housing quest achievement5010");
        check(f.amount(Native950HousingTutorial.LAMP)==1&&f.amount(Native950HousingTutorial.SUPPLIES)==1&&f.amount(Native950HousingTutorial.PAINTING)==1,"Quest gives current lamp, supplies and painting");
        int count=f.player.getInventory().getFreeSlots();talk(f,14862);check(f.player.getInventory().getFreeSlots()==count,"Repeated dialogue cannot duplicate rewards");
        int junkItem=state(f).storage().keySet().iterator().next();int junkBefore=state(f).stored(junkItem);Native950HousingCatalog.Furniture junk=Native950HousingCatalog.furniture(junkItem);
        f.player.setLocation(new WorldTile(2939,3221,0));World.updateEntityRegion(f.player);f.player.resetMasks();check(Native950HousingUi.openStorage(f.player),"Completed tutorial storage opens with all catalog rows");click(f,1518,12,junk.key,-1,1);check(state(f).stored(junkItem)==junkBefore-1&&f.amount(junkItem)==1,"Tutorial junk remains withdrawable after native quest filter unlocks");Native950HousingUi.close(f.player);f.drain();
        Native950HousingState persisted=Native950HousingState.decode(state(f).encode());check(persisted.tutorialStage==11&&persisted.rooms().size()==2&&persisted.furniture().size()==2,"Tutorial and layout survive serialization");
        byte[] savedQuest=Native950SkillProgress.capture(f.player).encode();
        Native950HousingState.get(f.player).withTutorial(0).commit(f.player);
        check(!Native950Achievements.complete(f.player,5010),"Housing achievement follows its durable feature owner rather than a stale quest row");
        Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(savedQuest))).restore(f.player);
        check(Native950Achievements.complete(f.player,5010),"The real character skill/feature save restores the completed tutorial achievement");
    }
    private static void run(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
        final int chair=61929;final int key=Native950HousingCatalog.furniture(chair).key;
        f.level(Skills.CONSTRUCTION,120);Native950HousingState.EMPTY.withOwned(true).withTutorial(11).withCounter("ui_no_repeat",1).withStored(chair,2).commit(f.player);
        f.player.setLocation(new WorldTile(2939,3221,0));World.updateEntityRegion(f.player);f.player.resetMasks();
        check(Native950HousingUi.openStorage(f.player),"Native storage opens");f.drain();
        check(f.player.getInterfaceManager().getInterfaceParentId(1518)==(1477<<16|727),"Storage uses draggable large host");
        check(f.count(ServerPacket.UPDATE_INV_FULL)>0,"Storage container published");
        click(f,1518,12,key,-1,1);check(state(f).stored(chair)==1&&f.amount(chair)==1,"Native DB key withdraw transfers one");
        int slot=f.slot(chair);click(f,1518,18,slot,chair+1,1);check(state(f).stored(chair)==1&&f.amount(chair)==1,"Wrong item claim cannot deposit");
        click(f,1518,18,slot,chair,4);check(state(f).stored(chair)==2&&f.amount(chair)==0,"Deposit All caps to actual slot amount");
        click(f,1518,12,key,-1,5);amount(f,1);check(state(f).stored(chair)==1&&f.amount(chair)==1,"Native withdraw-X prompt consumes count");
        click(f,1518,18,f.slot(chair),chair,1);check(state(f).stored(chair)==2&&f.amount(chair)==0,"Deposit after X preserves custody");
        click(f,1518,12,key,-1,5);state(f).withCounter("test_revision",1).commit(f.player);amount(f,2);check(state(f).stored(chair)==2&&f.amount(chair)==0,"Stale quantity snapshot rejected");
        int note=Native950CacheItems.definition(chair).certId;check(note>0&&Native950Housing.furnitureItem(note)==chair,"Furniture cache proves reciprocal note links");
        click(f,1518,32,-1,-1,1);click(f,1518,12,key,-1,4);check(state(f).stored(chair)==0&&f.amount(note)==2,"Native note toggle withdraws All as one noted stack");
        click(f,1518,18,f.slot(note),note,4);check(state(f).stored(chair)==2&&f.amount(note)==0,"Noted deposit normalizes exact base identity");
        click(f,1518,12,key,-1,5);amount(f,1);check(state(f).stored(chair)==1&&f.amount(note)==1,"Withdraw-X honors native noted mode");
        click(f,1518,18,f.slot(note),note,4);click(f,1518,32,-1,-1,1);
        click(f,1518,26,-1,-1,1);check(!f.player.getInterfaceManager().containsInterface(1518),"Storage close retires mount");
        click(f,1518,12,key,-1,1);check(state(f).stored(chair)==2,"Late storage click has no effect");
        f.give(995,10000);check(Native950Housing.enter(f.player,true),"Owner enters build mode");settle(f);
        int bx=Native950HousingScene.baseX(f.player),by=Native950HousingScene.baseY(f.player);
        check(f.player.getInterfaceManager().containsInterface(1512)&&f.player.getInterfaceManager().containsInterface(1665),"Native catalog and controls mounted");
        place(f,bx+10,by+10,0,0);check(state(f).furniture().isEmpty()&&state(f).stored(chair)==2,"Placement without admitted selection cannot mint furniture");
        click(f,1512,16,key,-1,1);check(f.count(ServerPacket.HOUSING_PREVIEW_SETUP)>0&&f.count(ServerPacket.HOUSING_PREVIEW_LOC)>0,"Catalog click emits native mouse preview");
        placementWalks(f,bx,by);
        place(f,bx+10,by+10,0,3);check(state(f).furniture().size()==1&&state(f).stored(chair)==1,"Native mouse placement consumes exactly one stored chair");
        int first=state(f).furniture().get(0).id;check(state(f).furniture(first).rotation==3,"Placement retains native rotation");
        place(f,bx+12,by+10,0,0);check(state(f).furniture().size()==1&&state(f).stored(chair)==1,"Repeated placement cannot reuse retired selection");
        click(f,1512,16,key,-1,1);place(f,bx-1,by+10,0,0);check(state(f).furniture().size()==1&&state(f).stored(chair)==1,"Out-of-plot native coordinate rejected");
        place(f,bx+10,by+10,0,0);check(state(f).furniture().size()==1&&state(f).stored(chair)==1,"Collision leaves exact custody unchanged");
        place(f,bx+12,by+10,0,0);check(state(f).furniture().size()==2&&state(f).stored(chair)==0,"Valid retry after refusal places once");
        check(Native950HousingUi.selectFurniture(f.player,key,first,-1),"Existing placement selected for moving");place(f,bx+14,by+10,0,1);check(state(f).furniture(first).x==14&&state(f).stored(chair)==0,"Moving changes location, never storage quantity");
        check(Native950HousingUi.selectFurniture(f.player,key,first,-1),"Existing placement selected for return");click(f,1665,28,-1,-1,2);check(state(f).furniture(first)==null&&state(f).stored(chair)==1,"Native Return to Storage preserves exact item");
        click(f,1512,12,62,-1,1);click(f,1512,16,1,-1,1);confirmRoom(f);int price=Native950HousingCatalog.room(1).price,coins=f.amount(995);place(f,bx+28,by+28,0,0);
        check(state(f).rooms().size()==1&&f.amount(995)==coins-price,"Native room catalog placement checks cost and creates exact shape");
        Native950HousingState saved=Native950HousingState.decode(state(f).encode());check(saved.rooms().size()==1&&saved.furniture().size()==1&&saved.stored(chair)==1,"Saved layout roundtrip preserves custody");
        click(f,1665,32,-1,-1,1);check(f.player.getInterfaceManager().containsInterface(365)&&f.scripts.contains(2929),"Advanced Settings opens native Gameplay Construction page");
        click(f,365,19,12544,-1,1);check(state(f).access==2,"Native Lock house changes authoritative access");click(f,365,19,12544,-1,1);check(state(f).access==0,"Native house unlock restores public access");
        int arrivalPacket=f.captured.size(),arrivalScript=f.scripts.size();
        selection(f,365<<16|19,12545,1,true);check(Native950HousingUi.portalArrival(f.player),"Native arrival dropdown commits Portal preference");arrivalAck(f,arrivalPacket,arrivalScript,1);
        selection(f,365<<16|19,12545,0,false);check(Native950HousingUi.portalArrival(f.player),"Deselection half cannot reverse arrival choice");
        selection(f,365<<16|19,12545,2,true);selection(f,365<<16|19,12544,0,true);check(Native950HousingUi.portalArrival(f.player),"Invalid dropdown value and wrong setting row cannot change arrival");
        arrivalPacket=f.captured.size();arrivalScript=f.scripts.size();
        selection(f,365<<16|19,12545,0,true);check(!Native950HousingUi.portalArrival(f.player),"Native dropdown can restore House arrival");arrivalAck(f,arrivalPacket,arrivalScript,0);
        selection(f,365<<16|19,12545,1,true);
        click(f,365,19,12546,-1,1);click(f,365,19,12547,-1,1);click(f,365,19,12548,-1,1);
        check(state(f).counter("ui_hide")==1&&state(f).counter("ui_no_repeat")==0&&state(f).counter("ui_expand")==1,"Native construction preferences persist with inverted continuous checkbox");
        f.player.getInterfaceManager().closeSettings();f.drain();click(f,365,19,12546,-1,1);check(state(f).counter("ui_hide")==1,"Closed Settings cannot change saved construction preference");
        selection(f,365<<16|19,12545,0,true);check(Native950HousingUi.portalArrival(f.player),"Closed Gameplay dropdown ignores late native value");
        check(Native950HousingState.decode(state(f).encode()).counter("teleport_portal")==1,"Arrival preference survives save roundtrip");
        Native950HousingState.Furniture remaining=state(f).furniture().get(0);check(Native950HousingUi.selectFurniture(f.player,key,remaining.id,-1),"Select final placed item for repeat setup");click(f,1665,28,-1,-1,2);
        check(state(f).stored(chair)==2&&state(f).furniture().isEmpty(),"Store both chair identities before continuous placement");
        click(f,1512,12,0,-1,1);click(f,1512,16,key,-1,1);place(f,bx+10,by+10,0,0);place(f,bx+12,by+10,0,0);
        check(state(f).furniture().size()==2&&state(f).stored(chair)==0,"Continuous native placement reuses selection while exact stored quantity remains");
        place(f,bx+14,by+10,0,0);check(state(f).furniture().size()==2,"Exhausted storage retires continuous placement");
        check(Native950HousingState.decode(state(f).encode()).counter("ui_expand")==1,"Construction preferences survive housing serialization");
        click(f,1665,24,-1,-1,1);check(!Native950HousingScene.inside(f.player)&&!f.player.getInterfaceManager().containsInterface(1665),"Leave restores world and retires housing controls");
        int roomCount=state(f).rooms().size();place(f,bx+36,by+24,0,0);check(state(f).rooms().size()==roomCount,"Late placement after leaving refused");
        check(f.transport.unhandledFrameCount()==0,"All encrypted housing input has verified semantics");
    }
}
