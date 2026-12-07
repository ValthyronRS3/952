package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.channel.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Per-item native hover values and callbacks that try to replace/reenter a travel transaction. */
public final class Native950TravelItemVariablesAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Homesteads.useStoreForTests(new Native950HomesteadsStore(null));
        Native950World.getInstance().execute(()->{try{run();house();}finally{Native950Instances.releaseAll();}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native travel item variables/custody: "+checks+" checks");System.exit(0);
    }
    static void run()throws Exception{
        Native950TravelItemVariables.verify();
        for(int id:new int[]{41076,41078})for(int charges=1;charges<=10;charges++){
            Item item=new Item(id,1);item.setCharges(charges);item.generateUUID();
            int[] wire=Native950ItemVariables.of(item);VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(id==41076?37518:37519);
            check(wire.length==2&&wire[0]==bit.baseVar,"Native item parent variable");
            check(10-((wire[1]>>>bit.startBit)&31)==charges,"Native5828 renders own remaining charges "+id+"/"+charges);
            Item restored=Native950ItemState.decode(Native950ItemState.capture(item).encode()).materialize(id,1);
            check(Arrays.equals(wire,Native950ItemVariables.of(restored)),"Saved item reconstructs own hover");
        }
        for(int n:new int[]{-1,0,11,Integer.MAX_VALUE}){Item item=new Item(41076,1);item.setCharges(n);check(Native950ItemVariables.of(item).length==0,"Invalid charges never projected "+n);}
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("travel-vars",new WorldTile(3217,3258,0))){
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(772,1));f.give(41075,1);f.run(2);f.itemOption(f.slot(41075),1);f.run(2);
            int at=f.slot(41076);Item original=f.player.getInventory().getItem(at);UUID uuid=Native950ItemState.capture(original).instanceId();
            List<Native950Packets.Packet> packets=new ArrayList<>();f.channel.pipeline().addLast("travel-item-vars",new ChannelOutboundHandlerAdapter(){@Override public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise)throws Exception{if(msg instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)msg);super.write(ctx,msg,promise);}});
            check(Native950FairyRingUi.travel(f.player,at,"AIQ"),"Actual travel accepted");f.run(2);check(f.player.getInventory().getItem(at).getCharges()==9,"Actual travel spends one");
            check(Arrays.equals(Native950ItemVariables.of(f.player.getInventory().getItem(at)),new int[]{0,1}),"Travel updates used-charge hover");check(packets.stream().anyMatch(p->p.type()==ServerPacket.UPDATE_INV_PARTIAL),"Travel refresh sends native sparse metadata");
            Native950Containers c=Native950Skilling.containers(f.player);check(c.deposit(at,41076,1).moved==1,"Charged ring banks intact");int bs=-1;for(int i=0;i<c.bankSnapshot().ids.length;i++)if(c.bankSnapshot().ids[i]==41076)bs=i;
            check(bs>=0&&Arrays.equals(c.bankSnapshot().itemVariables()[bs],new int[]{0,1}),"Bank snapshot has own remaining charges");check(c.withdraw(bs,41076,1).moved==1,"Bank withdrawal accepted");at=f.slot(41076);check(uuid.equals(Native950ItemState.capture(f.player.getInventory().getItem(at)).instanceId()),"Banking preserves device identity");f.run(2);
            final int slot=at;final int[] calls={0};f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemTeleport(WorldTile t){calls[0]++;check(!Native950FairyRingUi.travel(player,slot,"AIP"),"Nested teleport rejected");Native950FairyRingUi.open(player,slot);return true;}});
            check(Native950FairyRingUi.travel(f.player,at,"AIQ"),"Outer travel settles");f.run(2);check(calls[0]==1&&f.player.getInventory().getItem(at).getCharges()==8,"Exactly one callback and charge");f.player.getControlerManager().forceStop();
            Dialogue replacement=new Dialogue(){public void start(){sendOptionsDialogue("New conversation","Keep","Cancel");}public void run(int i,int c){}public void finish(){}};
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemTeleport(WorldTile t){player.getDialogueManager().startDialogue(replacement);return true;}});
            WorldTile before=new WorldTile(f.player);check(!Native950FairyRingUi.travel(f.player,at,"AIP"),"Controller-created dialogue aborts travel");check(f.player.matches(before)&&f.player.getInventory().getItem(at).getCharges()==8&&f.player.getDialogueManager().getDialogue()==replacement,"New dialogue retained with charge and position unchanged");f.player.getControlerManager().forceStop();f.player.getDialogueManager().finishDialogue();
            f.player.setCloseInterfacesEvent(()->f.player.getDialogueManager().startDialogue(replacement));check(!Native950FairyRingUi.travel(f.player,at,"AIP"),"Cleanup-created dialogue aborts travel");check(f.player.matches(before)&&f.player.getInventory().getItem(at).getCharges()==8&&f.player.getDialogueManager().getDialogue()==replacement,"Cleanup dialogue retains custody");
        }
    }
    static void house()throws Exception{
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("fairyhome",new WorldTile(3217,3258,0))){
            Native950HousingPohAcceptance.furnished().commit(f.player);f.level(com.rs.game.player.Skills.CONSTRUCTION,99);
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(772,1));f.give(41076,1);Native950InventionSupportDevices.setCharged(f.player,f.slot(41076),41076,2);f.run(2);int at=f.slot(41076);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemTeleport(WorldTile t){return false;}});
            check(!Native950FairyRingUi.travel(f.player,at,"AKP")&&f.player.getInventory().getItem(at).getCharges()==2&&Native950Instances.of(f.player)==null,"Own-house refusal preserves charge and stays outside");f.player.getControlerManager().forceStop();
            Native950FairyRingUi.open(f.player,at);Native950FairyRingUi.view(f.player).select(Native950FairyRingUi.row("AKP"));f.button(784,23,1,-1,-1);f.run(3);
            check(Native950HousingScene.inside(f.player)&&f.player.getInventory().getItem(at).getCharges()==1,"Native AKP commits one charge and prepared house entry");
            check(Native950FairyRingUi.state(f.player).visited(Native950FairyRingUi.row("AKP"))&&f.player.getNativeFairyRingLast()==Native950FairyRings.encode("AKP"),"Home travel earns log and last destination");
            check(!Native950FairyRingUi.travel(f.player,at,"AKP")&&f.player.getInventory().getItem(at).getCharges()==1,"Already at own house preserves charge");
            Native950Housing.leave(f.player);f.run(3);Native950Instances.sweep(f.player);
            check(Native950FairyRingUi.travel(f.player,at,"AKP"),"Final portable home charge accepted");f.run(3);
            check(Native950HousingScene.inside(f.player)&&f.amount(41076)==0,"Final charge removed only with house admission");
        }
    }
}
