package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** Paired 1145 Spirit Trees map. Destination indices, component order and tiles are authored in enums 8839/2535/2536. */
public final class Native950SpiritTreeRooterUi {
    static final int FACE=1145, ITEM=41078;
    static final int[] COMPONENTS={0,13,15,17,19,21,23,25,27,29,34,36};
    static final int[] TILES={41651297,40340852,41897147,52219315,39586595,50105529,42815247,45878403,38308901,305712427,43601207,48172183};
    static final int[] PLOTS={8338,8382,8383,114572}, PLOT_BITS={64,66,68,45329};
    private static final Object KEY=new Object(), BUSY=new Object();
    private Native950SpiritTreeRooterUi() {}

    static boolean ready(Player p){return Native950InventionScreens.live(p)&&Native950Production.Recipe.ready(p)&&Native950Runecrafting.stationary(p)&&!p.isStunned()&&!Native950Thieving.underCombat(p);}
    static Item item(Player p,int at){return at>=100&&at-100<Native950Containers.EQUIPMENT_SIZE?p.getEquipment().getItem(at-100):at>=0&&at<28?p.getInventory().getItem(at):null;}
    static boolean charged(Item item){try{return item!=null&&item.getId()==ITEM&&item.getAmount()==1&&item.getCharges()>0&&item.getCharges()<=10&&!Native950ItemState.capture(item).isEmpty();}catch(RuntimeException malformed){return false;}}
    static final class Claim {
        final int at; final Item item; final Native950ItemState state; final WorldTile origin;
        final Object controller; final io.netty.channel.Channel channel; final Thread owner;
        Claim(Player p,int at){this.at=at;item=item(p,at);state=Native950ItemState.capture(item);origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();owner=Thread.currentThread();}
        boolean current(Player p){return owner==Thread.currentThread()&&ready(p)&&origin.matches(p)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&item(p,at)==item&&charged(item)&&state.equals(Native950ItemState.capture(item));}
    }
    static final class View {
        final Claim claim; int[] statuses; int settle=2;
        View(Claim claim){this.claim=claim;}
    }
    static View view(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof View?(View)value:null;}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&v.claim.current(p)&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean busy(Player p){return p.getTemporaryAttributtes().containsKey(BUSY);}
    public static void open(Player p,int at){
        if(!ready(p)||busy(p)||!charged(item(p,at))||!Native950InventionScreens.centralFree(p))return;
        verify();Claim claim=new Claim(p,at);p.stopAll();if(!claim.current(p))return;
        Native950InventionScreens.openCentral(p,FACE,356,334);View v=new View(claim);p.getTemporaryAttributtes().put(KEY,v);
        send(p,Native950Packets.interfaceEvents(FACE,31,-1,-1,2));render(p,v);
    }
    static int bit(Player p,int id){return p.getVarsManager().getBitValue(id);}
    /** Saved plots are the authority; an old client projection is never sufficient to create a tree. */
    static int plotValue(Player p,int index){
        for(Native950Farming.Plot plot:Native950Farming.snapshot(p))if(plot.objectId==PLOTS[index]&&Native950Farming.valid(plot)){
            WorldTile at=new WorldTile(plot.x,plot.y,plot.plane);World.getRegion(at.getRegionId(),true);
            return World.getObjectWithId(at,plot.objectId)==null?0:plot.value();
        }
        return 0;
    }
    /** Exact 9765 conditions, with unimplemented restricted-world modes failing closed. */
    static int status(Player p,int row,WorldTile origin){
        if(row<0||row>=12)return 0;
        if(origin.getTileHash()==TILES[row])return 4;
        // 9765 delegates non-zero regional restrictions to 20932; this server has no such world mode.
        if(p.getVarsManager().getValue(12314)>0)return 0;
        if(row<5)return 1;
        if(row==5)return plotValue(p,0)==20||bit(p,58466)==1?1:2;
        if(row==6)return plotValue(p,1)==20||bit(p,58466)==1||Native950QuestRegistry.status(p,49)==2?1:2;
        if(row==7)return plotValue(p,2)==20||bit(p,58466)==1?1:2;
        if(row==8)return bit(p,10479)>=3?1:3;
        if(row==9)return bit(p,25045)!=0?1:3;
        if(row==10)return plotValue(p,3)==20||bit(p,58466)==1?1:2;
        return Native950HousingTeleports.hasHouseSpiritTree(p)?1:2;
    }
    static int[] statuses(Player p,View v){int[] result=new int[12];for(int row=0;row<12;row++)result[row]=status(p,row,v.claim.origin);return result;}
    static void render(Player p,View v){
        for(int i=0;i<PLOTS.length;i++)Native950ArchaeologyUi.varbit(p,PLOT_BITS[i],plotValue(p,i));
        Native950ArchaeologyUi.varbit(p,61257,Native950HousingTeleports.hasHouseSpiritTree(p)?1:0);
        // 9765 -> 18522 -> 2193 reads quest DEFINITION 280, catalogue key49. Its saved completion must reach varp2262.
        Native950ArchaeologyUi.varp(p,2262,Native950QuestRegistry.status(p,49)==2?10:Math.min(9,Native950QuestProgress.stage(p,49)));
        // Re-send canonical network permissions; never manufacture them from a completed unrelated quest.
        for(int id:new int[]{10479,25045,58466})Native950ArchaeologyUi.varbit(p,id,bit(p,id));
        Native950ArchaeologyUi.varp(p,2662,v.claim.origin.getTileHash());
        v.statuses=statuses(p,v);for(int row=0;row<12;row++)send(p,Native950Packets.interfaceEvents(FACE,COMPONENTS[row],-1,-1,v.statuses[row]==1?2:0));
        send(p,Native950Packets.runClientScript(9760));
    }
    public static boolean handle(Player p,InterfaceAction a){
        View v=view(p);if(v==null||a.interfaceId()!=FACE)return false;
        if(!current(p,v)){close(p);return true;}if(busy(p)||a.option()!=1||a.slot()!=-1||a.itemId()!=-1)return true;
        if(a.componentId()==31){close(p);return true;}
        int selected=-1;for(int row=0;row<12;row++)if(COMPONENTS[row]==a.componentId())selected=row;if(selected<0)return true;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
            travel(p,v.claim,selected,v);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static boolean travel(Player p,int at,int row){
        if(!ready(p)||busy(p)||!charged(item(p,at)))return false;verify();p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{return travel(p,new Claim(p,at),row,null);}finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean permission(Player p,Claim claim,int row){return claim.current(p)&&Native950QuestRegistry.status(p,110)==2&&status(p,row,claim.origin)==1;}
    static boolean floor(WorldTile tile){World.getRegion(tile.getRegionId(),true);return World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),1);}
    static boolean travel(Player p,Claim claim,int row,View window){
        if(!claim.current(p))return false;
        if(Native950QuestRegistry.status(p,110)!=2){p.sendMessage("You must complete Tree Gnome Village before you can use spirit trees.");return false;}
        if(status(p,row,claim.origin)!=1)return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
        Native950Containers.EquipmentChange tx=containers.prepareStateCheck();
        Item next=claim.item.getCharges()==1?null:Native950ItemState.copy(claim.item);if(next!=null)next.setCharges(next.getCharges()-1);
        if(claim.at>=100)tx.nextEquipment[claim.at-100]=next;else tx.nextInventory[claim.at]=next;
        if(row==11){
            if(claim.at<100&&!p.getControlerManager().canDeleteInventoryItem(ITEM,1))return false;
            if(!permission(p,claim,row)||(window!=null&&!current(p,window)))return false;
            // The housing owner prepares the actual personal/homestead instance before this no-callback payment.
            boolean entered=Native950Housing.enterWithPayment(p,true,()->permission(p,claim,row),()->window==null||current(p,window),()->tx.commit().moved!=0);
            if(entered)spent(p,claim,next);return entered;
        }
        WorldTile destination=new WorldTile(TILES[row]);if(!floor(destination))return false;
        if(!p.getControlerManager().processItemTeleport(new WorldTile(destination))||!permission(p,claim,row)||(window!=null&&!current(p,window)))return false;
        if(claim.at<100&&!p.getControlerManager().canDeleteInventoryItem(ITEM,1))return false;
        if(!permission(p,claim,row)||(window!=null&&!current(p,window))||!floor(destination))return false;
        p.stopAll();if(!permission(p,claim,row)||!floor(destination))return false;
        if(tx.commit().moved==0)return false;
        spent(p,claim,next);p.resetWalkSteps();p.setRouteEvent(null);p.setNextWorldTile(destination);
        p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);return true;
    }
    static void spent(Player p,Claim claim,Item next){
        close(p);if(claim.at>=100)p.getEquipment().refresh(claim.at-100);else p.getInventory().refresh(claim.at);
        if(next==null)p.sendMessage("As your spirit tree re-rooter runs out of charges, it crumbles to dust.");
        else p.sendMessage("You use a charge of your spirit tree re-rooter. It has "+next.getCharges()+" charge"+(next.getCharges()==1?"":"s")+" remaining.");
    }
    static void check(Player p,Item item){if(charged(item))p.sendMessage(item.getCharges()+" charge"+(item.getCharges()==1?"":"s")+" remain in your : Spirit tree re-rooter");}
    public static boolean worn(Player p,int slot,int id,String option){
        if(id!=ITEM||!("Teleport".equalsIgnoreCase(option)||"Check charges".equalsIgnoreCase(option)))return false;
        Item selected=item(p,slot+100);if(!charged(selected))return true;
        if("Check charges".equalsIgnoreCase(option))check(p,selected);else open(p,slot+100);return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(!Arrays.equals(v.statuses,statuses(p,v))||v.settle>0&&--v.settle==0)render(p,v);}
    public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    public static void verify(){
        Native950QuestPinFile.verify("/native950/spirit-rooter-ui-950.properties");
        com.rs.cache.loaders.rs3.RS3ClientScriptMap points=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(8839),tiles=com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(2536);
        if(points.getSize()!=12||tiles.getSize()!=12)throw new IllegalStateException("Spirit-tree map row count changed");
        for(int i=0;i<12;i++)if(points.getIntValue(i)!=((FACE<<16)|COMPONENTS[i])||tiles.getIntValue(i)!=TILES[i])throw new IllegalStateException("Spirit-tree native row differs: "+i);
        for(int i=0;i<4;i++)if(com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(PLOTS[i]).configFileId!=PLOT_BITS[i])throw new IllegalStateException("Spirit-tree patch reader differs");
    }
}
