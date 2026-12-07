package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual map object clicks, authored784 inputs and world/controller/session ownership. */
public final class Native950FairyRingsAcceptance {
    static int checks,inputs;
    static void require(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native world Fairy Ring784: "+checks+" checks / "+inputs+" encrypted inputs; mapped landings, all64 codes, earned gates, shared history, controls, stale objects and callback ownership");System.exit(0);
    }
    static void run()throws Exception{
        Native950FairyRingUi.verify();Native950FairyRings.Node hub=Native950FairyRings.HUB;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(772,1));f.give(995,1000);f.give(1511,5);
            // Deliberately grant the authoritative destination conditions in this test fixture only.
            gates(f);
            for(Native950FairyRings.Node n:Native950FairyRings.NODES.values()){
                require(Native950FairyRings.landing(n,n.object()),"Actual mapped return landing "+n.code);
                open(f);code(f,n.code);require(f.player.matches(n.arrival),"Dialled native destination "+n.code);
                require(f.amount(995)==1000&&f.amount(1511)==5,"World travel does not debit items");
                require(f.player.getNativeFairyRingLast()==Native950FairyRings.encode(n.code),"Saved last destination "+n.code);
                require(Native950FairyRingUi.state(f.player).visited(Native950FairyRingUi.row(n.code)),"Earned world visit in shared log "+n.code);
                if(n!=hub){approach(f,n);click(f,n,2);require(f.player.matches(hub.arrival),"Direct Zanaris "+n.code);
                    require(f.player.getNativeFairyRingLast()==Native950FairyRings.encode(n.code),"Zanaris preserves last dialled code");
                    approach(f,hub);click(f,hub,3);require(f.player.matches(n.arrival),"Last destination after Zanaris "+n.code);
                    approach(f,n);click(f,n,1);require(view(f)!=null,"Configure opens native wheels away from hub");code(f,"AIP");require(f.player.matches(hub.arrival),"Configure return to hub");}
            }
            for(char a='A';a<='D';a++)for(char b='I';b<='L';b++)for(char c='P';c<='S';c++){
                String code=""+a+b+c;if(Native950FairyRings.NODES.containsKey(code))continue;
                open(f);code(f,code);require(f.player.matches(Native950FairyRings.INVALID_LANDING),"Invalid combination lands beside Zanaris "+code);
            }
            open(f);button(f,57,-1,-1);require(view(f)==null&&f.player.matches(hub.arrival),"Native X closes wheels");button(f,23,-1,-1);require(f.player.matches(hub.arrival),"Late confirm cannot revive closed screen");
            open(f);String initial=view(f).code();button(f,8,0,-1);button(f,8,-1,995);require(view(f).code().equals(initial),"Wrong slot or item cannot rotate wheels");f.input.walking();button(f,23,-1,-1);require(view(f)==null,"Walking cancels native owner");
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);approach(f,hub);click(f,hub,1);require(view(f)==null,"World ring requires staff");f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(772,1));
            Native950ArchaeologyUi.varbit(f.player,18021,224);open(f);code(f,"AIS");require(f.player.matches(hub.arrival),"Authoritative destination gate applies to world wheels");gates(f);
            open(f);f.player.lock();code(f,"AIQ");require(f.player.matches(hub.arrival),"Locked player cannot teleport");f.player.unlock();
            open(f);f.player.setNextWorldTile(new WorldTile(2410,4433,0));button(f,8,-1,-1);require(view(f)==null,"Queued teleport retires view");f.player.setNextWorldTile(null);
            open(f);f.player.setLocation(new WorldTile(hub.arrival.getX()+1,hub.arrival.getY(),0));code(f,"AIQ");require(!f.player.matches(Native950FairyRings.NODES.get("AIQ").arrival),"Changed source position refused");
            open(f);f.player.getControlerManager().startControler(new Controller(){public void start(){}});code(f,"AIQ");require(f.player.matches(hub.arrival),"Changed controller invalidates view");f.player.getControlerManager().forceStop();
            approach(f,hub);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectTeleport(WorldTile t){return false;}});click(f,hub,1);code(f,"AIQ");require(f.player.matches(hub.arrival),"Controller veto preserves location");f.player.getControlerManager().forceStop();
            final Dialogue replacement=new Dialogue(){public void start(){sendOptionsDialogue("New owner","Keep","Cancel");}public void run(int i,int c){}public void finish(){}};
            approach(f,hub);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectTeleport(WorldTile t){player.getDialogueManager().startDialogue(replacement);return true;}});click(f,hub,1);code(f,"AIQ");require(f.player.matches(hub.arrival)&&f.player.getDialogueManager().getDialogue()==replacement,"Callback replacement dialogue survives");f.player.getControlerManager().forceStop();
            final int[] calls={0};approach(f,hub);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectTeleport(WorldTile t){calls[0]++;Native950FairyRingUi.View own=view(f);Native950FairyRings.use(player,hub.object(),1);Native950FairyRings.use(player,hub.object(),2);require(view(f)==own,"Reentry cannot replace native view");return true;}});click(f,hub,1);code(f,"AIQ");require(calls[0]==1&&f.player.matches(Native950FairyRings.NODES.get("AIQ").arrival),"Reentrant callback settles once");f.player.getControlerManager().forceStop();
            open(f);f.player.setCloseInterfacesEvent(()->f.player.lock());code(f,"AIQ");require(f.player.matches(hub.arrival),"Cleanup lock prevents travel");f.player.unlock();
            open(f);f.player.setCloseInterfacesEvent(()->f.player.getDialogueManager().startDialogue(replacement));code(f,"AIQ");require(f.player.matches(hub.arrival)&&f.player.getDialogueManager().getDialogue()==replacement,"Cleanup-created dialogue keeps ownership");
            open(f);WorldObject source=hub.object(),copy=new WorldObject(source);World.spawnObject(copy);try{code(f,"AIQ");require(f.player.matches(hub.arrival),"Equal object replacement invalidates source");}finally{World.removeObject(copy);World.spawnObject(source);}
            open(f);World.removeObject(source);try{code(f,"AIQ");require(f.player.matches(hub.arrival),"Removed source cannot teleport");}finally{World.spawnObject(source);}
            Native950FairyRings.Node target=Native950FairyRings.NODES.get("AIQ");WorldObject destination=target.object();open(f);World.removeObject(destination);try{code(f,"AIQ");require(f.player.matches(hub.arrival),"Removed destination cannot teleport");}finally{World.spawnObject(destination);}
            open(f);Native950FairyRingUi.View stale=view(f);EmbeddedChannel other=new EmbeddedChannel();f.player.setRealChannel(other);try{require(!stale.claim.current(f.player),"Changed channel invalidates source");}finally{f.player.setRealChannel(f.channel);other.finishAndReleaseAll();}f.input.walking();
            require(!Native950FairyRings.accepts(f.player,new WorldObject(hub.pin.getId(),22,0,hub.pin.getX()+3,hub.pin.getY(),0),1),"Unpinned source refused");
            // Opening the already-earned shared log never needs a portable ring in inventory.
            open(f);button(f,44,Native950FairyRingUi.row("AIQ").ordinal,-1);require(Native950FairyRingUi.state(f.player).favourite(Native950FairyRingUi.row("AIQ"))>=0,"World visit supports shared favourite");
        }
    }
    static void gates(Native950ProductionUiAcceptance.Fixture f){
        for(int[] row:new int[][]{{18021,225},{9928,105},{11533,13},{62011,1},{11610,400},{25043,1},{23198,400},{36140,50},{60595,51},{36856,1},{9929,1},{13322,18},{52991,2},{30276,1},{12078,1},{52651,35},{9663,1}})Native950ArchaeologyUi.varbit(f.player,row[0],row[1]);
        for(int[] row:new int[][]{{2696,101},{2262,9},{2330,8}})f.player.getVarsManager().sendVar(row[0],row[1]);
    }
    static Native950FairyRingUi.View view(Native950ProductionUiAcceptance.Fixture f){return Native950FairyRingUi.view(f.player);}
    static void approach(Native950ProductionUiAcceptance.Fixture f,Native950FairyRings.Node n){f.input.walking();f.player.getDialogueManager().finishDialogue();f.player.unlock();f.player.setNextWorldTile(null);f.player.resetWalkSteps();f.player.setLocation(new WorldTile(n.arrival));World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(3);require(Native950FairyRings.ready(f.player,n.object()),"Exact source ready "+n.code);}
    static void click(Native950ProductionUiAcceptance.Fixture f,Native950FairyRings.Node n,int option){inputs++;f.object(n.object(),option);f.run(3);}
    static void open(Native950ProductionUiAcceptance.Fixture f){approach(f,Native950FairyRings.HUB);click(f,Native950FairyRings.HUB,1);require(view(f)!=null&&Native950InventionScreens.isOpen(f.player,784)&&!f.player.getDialogueManager().hasDialogue(),"Configure opens784 without letter dialogues");}
    static void button(Native950ProductionUiAcceptance.Fixture f,int component,int slot,int id){int hash=(784<<16)|component;ByteBuf b=Unpooled.buffer(10);b.writeByte((18+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);inputs++;f.run(1);}
    static void code(Native950ProductionUiAcceptance.Fixture f,String code){
        for(int i=0;i<3;i++){Native950FairyRingUi.View v=view(f);if(v==null)break;int wanted=Native950FairyRingUi.LETTERS[i].indexOf(code.charAt(i));int steps=(wanted-v.dials[i]+4)%4;for(int j=0;j<steps;j++)button(f,new int[]{8,17,26}[i],-1,-1);}
        button(f,23,-1,-1);f.run(3);
    }
}
