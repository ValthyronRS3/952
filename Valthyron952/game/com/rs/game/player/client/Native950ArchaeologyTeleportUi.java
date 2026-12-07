package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** Wiki Archaeology teleport37083230: standalone720, separate Digsites/Collectors, ten native rows. */
public final class Native950ArchaeologyTeleportUi {
    static final int FACE=720,TOKEN=0,HAT=1,CONFIGURE=2;
    static final int[] BUTTONS={1,20,23,26,29,32,35,38,41,44};
    // Values remain the historical saved quick-destination indices. Presentation follows the current Wiki.
    static final int[] SITES={0,1,2,3,9,4,5,8,6,7};
    static final int[] COLLECTORS={111,107,105,112,103,104,109,102,101,100,108,106};
    static final int[] EQUIPMENT={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
    private static final Object KEY=new Object(),BUSY=new Object();
    private Native950ArchaeologyTeleportUi(){}
    static final class Claim {
        final int mode,slot,id,amount;final Item token;final Native950ItemState tokenState;
        final Item[] pieces=new Item[5];final Native950ItemState[] pieceStates=new Native950ItemState[5];
        final Native950Containers containers;final Object channel,controller;final WorldTile origin;final Thread owner=Thread.currentThread();
        Claim(Player p,int mode,int slot){this.mode=mode;this.slot=slot;token=mode==TOKEN?p.getInventory().getItem(slot):null;
            id=token==null?-1:token.getId();amount=token==null?0:token.getAmount();tokenState=token==null?null:Native950ItemState.capture(token);
            containers=Native950Skilling.containers(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);
            if(mode!=TOKEN)for(int i=0;i<5;i++){pieces[i]=p.getEquipment().getItem(EQUIPMENT[i]);pieceStates[i]=Native950ItemState.capture(pieces[i]);}}
        boolean current(Player p){if(owner!=Thread.currentThread()||!ready(p)||!origin.matches(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()
                ||containers!=Native950Skilling.containers(p)||containers==null||!containers.ownsInventory(p))return false;
            if(mode==TOKEN)return p.getInventory().getItem(slot)==token&&token.getId()==id&&token.getAmount()==amount&&Native950ItemState.supported(token)&&tokenState.equals(Native950ItemState.capture(token));
            if(!Native950ArchaeologyBoosts.fullMaster(p))return false;
            for(int i=0;i<5;i++){Item item=p.getEquipment().getItem(EQUIPMENT[i]);if(item!=pieces[i]||item.getAmount()!=1||!Native950ItemState.supported(item)||!pieceStates[i].equals(Native950ItemState.capture(item)))return false;}return true;}
    }
    static final class View {
        final Claim claim;final byte[] progress;Native950InventionScreens.Central central;int page,settle=2;
        View(Player p,Claim claim){this.claim=claim;progress=Native950FeatureState.stored(p).get(80);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean baseReady(Player p){return Native950InventionScreens.live(p)&&Native950Production.Recipe.ready(p)&&Native950Runecrafting.stationary(p)
        &&!p.isStunned()&&!Native950Thieving.underCombat(p);}
    static boolean ready(Player p){return baseReady(p)&&!p.getDialogueManager().hasDialogue()&&p.getActionManager().getAction()==null;}
    static boolean owns(Player p,View v){return v!=null&&v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean current(Player p,View v){return view(p)==v&&owns(p,v)&&v.claim.current(p)&&(v.claim.mode!=CONFIGURE||Arrays.equals(v.progress,Native950FeatureState.stored(p).get(80)));}
    static boolean source(Player p,int mode,int slot){
        if(p==null||mode<TOKEN||mode>CONFIGURE)return false;
        if(mode==TOKEN){Item item=slot>=0&&slot<28?p.getInventory().getItem(slot):null;return item!=null&&item.getId()==Native950ArchaeologyTravel.TELEPORT&&item.getAmount()>0&&Native950ItemState.supported(item);}
        if(!Native950ArchaeologyBoosts.fullMaster(p))return false;
        for(int at:EQUIPMENT){Item item=p.getEquipment().getItem(at);if(item==null||item.getAmount()!=1||!Native950ItemState.supported(item))return false;}return true;
    }
    public static boolean open(Player p,int mode,int slot){
        if(!baseReady(p)||!source(p,mode,slot)||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        verify();Claim claim=new Claim(p,mode,slot);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{Native950InventionScreens.Central prior=Native950InventionScreens.central(p);p.stopAll();if(!claim.current(p)||(Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=prior))return false;Native950DivinationOutfitTeleports.close(p);Native950FarmingPlantPowerUi.close(p);
            if(!claim.current(p)||!Native950InventionScreens.centralFree(p))return false;
            Native950InventionScreens.openCentral(p,FACE,512,333);View v=new View(p,claim);v.central=Native950InventionScreens.central(p);p.getTemporaryAttributtes().put(KEY,v);
            for(int child:BUTTONS)send(p,Native950Packets.interfaceEvents(FACE,child,-1,-1,1));send(p,Native950Packets.interfaceEvents(FACE,18,-1,-1,2));render(p,v);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    static int count(View v){return v.page==0?2:v.page==1?10:v.page==2?10:4;}
    static int destination(View v,int row){return v.page==1?SITES[row]:v.page==2&&row<9?COLLECTORS[row]:v.page==3&&row<3?COLLECTORS[9+row]:-1;}
    static String label(int dest){Object[] row=dest>=100?Native950ArchaeologyTravel.COLLECTORS[dest-100]:Native950ArchaeologyTravel.DIG_SITES[dest];
        return ((String)row[0]).replace(" Dig Site","").replace("Soran, Emissary of Zaros","Soran (Emissary of Zaros)");}
    static int level(int dest){if(dest==0||dest>=100)return 1;String name=label(dest);for(int i=0;i<Native950ArchaeologyMapUi.count();i++)if(name.equals(Native950ArchaeologyMapUi.name(i)))return Native950ArchaeologyMapUi.level(i);return Integer.MAX_VALUE;}
    static boolean available(Player p,int dest){return valid(dest)&&p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY)>=level(dest);}
    static boolean valid(int dest){for(int n:SITES)if(dest==n)return true;for(int n:COLLECTORS)if(dest==n)return true;return false;}
    static void render(Player p,View v){Object[] args=new Object[23];int n=count(v),mask=0;args[0]=n;args[2]="Choose teleport destination.";
        for(int row=0;row<10;row++){String label="",tip="";if(row<n){
            if(v.page==0)label=row==0?"Digsites":"Collectors";
            else {int dest=destination(v,row);if(dest<0)label="[More options]";else {label=label(dest);if(!available(p,dest)){mask|=1<<(row+1);tip="Requires level "+level(dest)+" Archaeology.";}}}
        }args[3+2*row]=label;args[4+2*row]=tip;}args[1]=mask;
        send(p,Native950Packets.runClientScript(10890,args));send(p,Native950Packets.runClientScript(10893,1));}
    public static boolean dialogue(Player p,Native950Actions.DialogueClickAction a){View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;
        if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}if(a.slot()!=-1||p.getTemporaryAttributtes().containsKey(BUSY))return true;
        int row=-1;for(int i=0;i<10;i++)if(a.componentId()==BUTTONS[i])row=i;if(row<0||row>=count(v))return true;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
            if(v.page==0){v.page=row==0?1:2;render(p,v);return true;}int dest=destination(v,row);
            if(dest<0){v.page=v.page==2?3:2;render(p,v);return true;}if(!available(p,dest))return true;
            if(v.claim.mode==CONFIGURE)configure(p,v,dest);else travel(p,v.claim,v,dest);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    static boolean handle(Player p,Native950Actions.InterfaceAction a){View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;if(!owns(p,v)){close(p);return false;}
        if(!current(p,v)){close(p);return true;}if(a.componentId()==18&&a.option()==1&&a.slot()==-1&&a.itemId()==-1)close(p);return true;}
    static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v);}
    /** Same 8841 context release as {@link Native950OptionSelector#close} / bank close (contexts 13 + 18). */
    public static void close(Player p){
        View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);
        boolean tearDown=owns(p,v)||(Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p).iface==FACE);
        send(p,Native950Packets.runClientScript(8841,13,0));
        send(p,Native950Packets.runClientScript(8841,18,0));
        send(p,Native950Packets.runClientScript(10893,0));
        if(tearDown)Native950InventionScreens.closeCentral(p,FACE);
    }
    static WorldTile destination(int dest){if(!valid(dest))return null;return dest<100?Native950ArchaeologyDestinations.site((String)Native950ArchaeologyTravel.DIG_SITES[dest][0]):Native950ArchaeologyDestinations.collector(dest-100);}
    static boolean travel(Player p,Claim claim,View v,int dest){
        if(!claim.current(p)||!available(p,dest))return false;WorldTile target=destination(dest);if(target==null)return false;WorldTile to=Native950ArchaeologyTravel.landing(target);
        if(!World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1))return false;
        Native950Containers.EquipmentChange tx=claim.mode==TOKEN?claim.containers.prepareItemExchange(new int[]{claim.slot},new int[]{claim.id},new int[]{1},new Item[0]):null;
        if(tx!=null&&tx.result.moved==0)return false;
        if(!p.getControlerManager().processItemTeleport(new WorldTile(to))||!claim.current(p)||(v!=null&&!current(p,v)))return false;
        if(tx!=null&&!p.getControlerManager().canDeleteInventoryItem(claim.id,1))return false;
        if(!claim.current(p)||!available(p,dest)||(v!=null&&!current(p,v)))return false;
        Native950InventionScreens.Central old=Native950InventionScreens.central(p);p.stopAll();
        if(!claim.current(p)||!available(p,dest)||(view(p)!=null&&view(p)!=v)||(Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=old)
                ||!World.isFloorFree(to.getPlane(),to.getX(),to.getY(),1))return false;
        if(tx!=null&&tx.commit().moved==0)return false;close(p);if(tx!=null)p.getInventory().refresh();p.resetWalkSteps();p.setRouteEvent(null);p.setNextWorldTile(new WorldTile(to));
        p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);return true;
    }
    static byte[] configured(byte[] raw,Player p,int dest){
        byte[] next;if(raw==null||raw.length==26||raw.length==27){if(raw!=null&&raw[0]!=1)return null;next=Native950ArchaeologyState.encodeProgress(Native950ArchaeologyState.progress(p));if(raw!=null&&!Arrays.equals(raw,Arrays.copyOf(next,raw.length)))return null;}
        else {if(raw.length<77||raw[0]!=1||raw[27]!=1||(raw[76]&255)>5||raw.length<77+(raw[76]&255))return null;next=raw.clone();}
        // flags offset72; replace only bits8..15. Preserve all research, mysteries and unknown appended data.
        next[74]=(byte)(dest+1);return next;
    }
    static void configure(Player p,View v,int dest){Native950FeatureState before=Native950FeatureState.stored(p);byte[] bytes=configured(before.get(80),p,dest);if(bytes==null)return;
        Native950FeatureState after;try{after=before.with(80,bytes);if(!Native950FarmingPlanterPurchase.saveFits(p,after,80))return;}catch(RuntimeException full){return;}
        if(!current(p,v)||!available(p,dest)||Native950FeatureState.stored(p)!=before)return;after.commit(p);close(p);p.sendMessage("Your hat's quick teleport now takes you to "+label(dest)+".");}
    public static boolean quick(Player p){if(!baseReady(p)||!source(p,HAT,-1)||p.getTemporaryAttributtes().containsKey(BUSY))return false;
        int dest=((Native950ArchaeologyState.progress(p).flags>>>8)&255)-1;if(!valid(dest))return open(p,CONFIGURE,-1);
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{Claim claim=new Claim(p,HAT,-1);Native950InventionScreens.Central prior=Native950InventionScreens.central(p);p.stopAll();
            if(!claim.current(p)||(Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=prior))return false;return travel(p,claim,null,dest);}finally{p.getTemporaryAttributtes().remove(BUSY);}}
    static void verify(){Native950QuestPinFile.verify("/native950/archaeology-teleport-ui-950.properties");}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
}
