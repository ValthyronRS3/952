package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Native1615: cache-authored tabs,60 groups, noted switches, upgrade progress and typed quick-upgrade input. */
public final class Native950InventionSpringUi {
    static final int FACE=1615;
    static final int[] GROUP_BITS={43084,43085,43086,43087,43088,43089,43090,43091,43092,43093,43094,43095,43096,43103,43104,43105,43106,43107,43108,43109,43110,43111,43112,43113,43114,43115,43116,43117,43118,43119,43120,43121,43122,43123,43124,43125,43126,43127,43128,43129,43130,43131,43132,43133,43134,43135,43136,43137,43138,43139,50606,50607,50608,50609,50610,55036,55037,55038,55039,55040};
    static final int[] GROUP_BUTTONS={588,615,621,627,633,639,645,651,657,663,669,675,681,687,693,699,705,711,717,723,31,73,115,157,528,38,80,122,164,534,45,87,129,171,540,52,94,136,178,546,59,101,143,185,552,66,108,150,203,558,729,735,741,747,753,759,767,774,781,788};
    static final int[] NOTED_BUTTONS={252,253,254,255,11,12,13,14,15};
    static final int[] NOTED_BITS={27721,27725,27727,27728,43079,43080,43081,43082,43083};
    private static final Object KEY=new Object();
    private Native950InventionSpringUi(){}
    static final class Device {
        final int slot;final boolean worn;final Item item;final Native950ItemState state;
        Device(Player p,int slot,boolean worn){this.slot=slot;this.worn=worn;item=worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);state=Native950ItemState.capture(item);}
        boolean current(Player p){Item now=worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);
            return now==item&&now!=null&&Native950InventionSpringCleaner.tierOf(now.getId())>=0&&now.getAmount()==1&&state.equals(Native950ItemState.capture(now));}
    }
    static Device device(Player p,int slot,int id){
        if(slot>=0&&slot<28){Item item=p.getInventory().getItem(slot);if(item!=null&&item.getId()==id&&Native950InventionSpringCleaner.tierOf(id)>=0)return new Device(p,slot,false);}
        Item pocket=p.getEquipment().getItem(Equipment.SLOT_POCKET);
        if(pocket!=null&&pocket.getId()==id&&Native950InventionSpringCleaner.tierOf(id)>=1)return new Device(p,Equipment.SLOT_POCKET,true);
        return null;
    }
    static Device bestDevice(Player p){
        Device best=null;for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item!=null&&Native950InventionSpringCleaner.tierOf(item.getId())>=0
            &&(best==null||Native950InventionSpringCleaner.tierOf(item.getId())>Native950InventionSpringCleaner.tierOf(best.item.getId())))best=new Device(p,slot,false);}
        Item pocket=p.getEquipment().getItem(Equipment.SLOT_POCKET);if(pocket!=null&&Native950InventionSpringCleaner.tierOf(pocket.getId())>=1
            &&(best==null||Native950InventionSpringCleaner.tierOf(pocket.getId())>Native950InventionSpringCleaner.tierOf(best.item.getId())))best=new Device(p,Equipment.SLOT_POCKET,true);
        return best;
    }
    static final class View {
        final WorldTile origin;final Object controller;final Channel owner;Device device;
        int tab=420,mode=0,selected=0;long tick;byte[] shown;Pending pending;int settle=3;
        View(Player p,Device device){this.device=device;origin=new WorldTile(p);controller=p.getControlerManager().getControler();owner=p.getRealChannel();}
    }
    static final class Pending {
        final Native950Containers containers;final Native950Containers.Snapshot inventory,equipment;final byte[] state;final Native950FeatureState envelope;final long expires;
        Pending(Player p,View v){containers=Native950Skilling.containers(p);inventory=containers.inventorySnapshot().detachedCopy();equipment=containers.equipmentSnapshot().detachedCopy();
            state=Native950InventionDeviceState.of(p).encode();envelope=Native950FeatureState.stored(p);expires=v.tick+100;}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean opened(Player p){View v=view(p);return v!=null&&Native950InventionScreens.isOpen(p,FACE)&&Native950InventionScreens.live(p)
        &&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null&&v.owner==p.getRealChannel()
        &&v.origin.matches(p)&&v.controller==p.getControlerManager().getControler()&&v.device.current(p);}
    static int tier(View v){return Native950InventionSpringCleaner.tierOf(v.device.item.getId());}
    static void open(Player p,int slot,int id){
        if(!Native950InventionItems.ready(p))return;Device device=device(p,slot,id);if(device==null)return;
        Native950QuestPinFile.verify("/native950/invention-spring-ui-950.properties");Native950InventionSpringCleaner.verifyCacheBindings();
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950InventionScreens.openCentral(p,FACE,750,487);View v=new View(p,device);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:GROUP_BUTTONS)events(p,c,2);for(int c:NOTED_BUTTONS)events(p,c,2);
        for(int c:new int[]{522,411,420,429,384,259,263,267,271,275})events(p,c,2);events(p,330,6);
        refresh(p,v,true);
    }
    static void events(Player p,int c,int mask){Native950InventionScreens.send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,mask));}
    static void script(Player p,int id,Object...args){Native950InventionScreens.send(p,Native950Packets.runClientScript(id,args));}
    static void sync(Player p,View v){
        Native950InventionDeviceState s=Native950InventionDeviceState.of(p);
        Native950ArchaeologyUi.varbit(p,27717,Math.min(10000,Math.max(s.springsUsed,Native950InventionSpringCleaner.UPGRADE_AT[tier(v)])));
        Native950ArchaeologyUi.varbit(p,27718,s.springs);Native950ArchaeologyUi.varbit(p,27719,tier(v));
        Native950ArchaeologyUi.varbit(p,42240,s.muted?1:0);Native950ArchaeologyUi.varbit(p,43078,v.mode);
        for(int n=0;n<60;n++)Native950ArchaeologyUi.varbit(p,GROUP_BITS[n],Native950InventionSpringCleaner.mode(s,n));
        for(int n=0;n<9;n++)Native950ArchaeologyUi.varbit(p,NOTED_BITS[n],(s.springNoted>>n)&1);
        Native950InventionScreens.send(p,Native950Packets.varc(4783,s.springs));
        Native950InventionScreens.send(p,Native950Packets.varc(4784,Math.min(10000,Math.max(s.springsUsed,Native950InventionSpringCleaner.UPGRADE_AT[tier(v)]))));
        Native950InventionScreens.send(p,Native950Packets.varc(4785,0));Native950InventionScreens.send(p,Native950Packets.varc(4786,tier(v)));
    }
    static void refresh(Player p,View v,boolean initialize){
        if(!opened(p))return;sync(p,v);
        if(initialize){script(p,11325);script(p,11328);script(p,11330);script(p,11322,FACE<<16|10);script(p,11322,FACE<<16|245);}
        for(int component:NOTED_BUTTONS)script(p,2559,FACE<<16|component);
        script(p,2558);script(p,2960);script(p,2562,v.mode);script(p,11334,FACE<<16|v.tab);
        if(v.tab!=411&&v.mode==0)script(p,2573,v.selected,0);
        v.shown=Native950InventionDeviceState.of(p).encode();
    }
    static boolean controller(Player p,int c,int option){return p.getControlerManager().processButtonClick(FACE,c,-1,-1,
        option==2?PacketRepository.ACTION_BUTTON2_PACKET:PacketRepository.ACTION_BUTTON1_PACKET);}
    static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=FACE)return false;View v=view(p);if(!opened(p)){close(p);return true;}
        int c=a.componentId(),option=a.option();if(a.slot()!=-1||a.itemId()!=-1||option<1||option>(c==330?2:1))return true;
        if(c==522){if(controller(p,c,option))close(p);return true;}if(v.pending!=null)return true;
        if(!Arrays.equals(v.shown,Native950InventionDeviceState.of(p).encode())){refresh(p,v,true);return true;}
        if(c==330){if(v.tab!=411||tier(v)>=5)return true;
            if(option==1){if(controller(p,c,option)&&opened(p))prompt(p,v);}else spend(p,-1,Integer.MAX_VALUE,()->opened(p)&&view(p)==v&&controller(p,c,option));
            if(opened(p))refresh(p,v,true);return true;}
        if(c==411||c==420||c==429){if(!controller(p,c,option)||!opened(p))return true;v.tab=c;v.selected=c==429?20:0;refresh(p,v,false);return true;}
        int selectedMode=c==259?0:(c==263||c==275)?1:(c==267||c==271)?2:-1;
        if(selectedMode>=0){boolean visible=c==259||v.tab==420&&(c==271||c==275)||v.tab==429&&(c==263||c==267);
            if(!visible||v.tab==411||v.tab==429&&tier(v)<selectedMode||!controller(p,c,option)||!opened(p))return true;
            v.mode=selectedMode;refresh(p,v,false);return true;}
        int group=index(GROUP_BUTTONS,c),noted=index(NOTED_BUTTONS,c);
        if(group>=0){if(v.tab!=(group<20?420:429)||group>=20&&tier(v)<v.mode)return true;
            if(v.mode==0){if(controller(p,c,option)&&opened(p)){v.selected=group;script(p,2573,group,0);}return true;}
            Native950InventionDeviceState s=Native950InventionDeviceState.of(p),next=Native950InventionDeviceState.decode(s.encode());
            Native950InventionSpringCleaner.materializeGroups(next);next.springGroups[group]=next.springGroups[group]==v.mode?0:v.mode;
            configure(p,v,next,c);return true;}
        if(noted>=0){if(tier(v)<5||v.tab!=(noted<4?420:429))return true;Native950InventionDeviceState next=Native950InventionDeviceState.decode(Native950InventionDeviceState.of(p).encode());
            Native950InventionSpringCleaner.materializeGroups(next);next.springNoted^=1<<noted;configure(p,v,next,c);return true;}
        if(c==384&&v.tab==411&&tier(v)>=3){Native950InventionDeviceState next=Native950InventionDeviceState.decode(Native950InventionDeviceState.of(p).encode());next.muted=!next.muted;configure(p,v,next,c);}
        return true;
    }
    static int index(int[] array,int value){for(int n=0;n<array.length;n++)if(array[n]==value)return n;return -1;}
    static void configure(Player p,View v,Native950InventionDeviceState next,int c){
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return;
        Native950InventionDeviceState current=Native950InventionDeviceState.of(p);byte[] before=current.encode();Native950FeatureState features=Native950FeatureState.stored(p),prepared;
        if(!Native950InventionDeviceState.validSaved(features.get(79)))return;
        try{prepared=features.with(79,next.encode());}catch(IllegalArgumentException full){return;}
        Native950Containers.EquipmentChange change=containers.prepareStateCheck();
        if(!controller(p,c,1)||!opened(p)||view(p)!=v||containers!=Native950Skilling.containers(p)||features!=Native950FeatureState.stored(p)
            ||current!=Native950InventionDeviceState.of(p)||!Arrays.equals(before,current.encode())||change.commit().moved==0)return;
        current.springGroups=next.springGroups==null?null:next.springGroups.clone();current.springNoted=next.springNoted;current.muted=next.muted;prepared.commit(p);refresh(p,v,false);
    }
    static void prompt(Player p,View v){
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return;
        Native950QuantityInput.verify();v.pending=new Pending(p,v);
        v.owner.write(Native950Packets.openSub(1477,750,1418,true));v.owner.write(Native950Packets.openSub(1418,2,1469,true));
        v.owner.write(Native950Packets.hideInterface(1477,748,false));v.owner.write(Native950Packets.runClientScript(17396,"How many springs would you like to use to upgrade your spring cleaner?"));
    }
    public static boolean count(Player p,long count){
        View v=view(p);if(v==null||v.pending==null)return false;Pending pending=v.pending;cancel(p);
        if(count<=0||count>Integer.MAX_VALUE||!opened(p)||v.tick>=pending.expires||pending.containers!=Native950Skilling.containers(p)
            ||!pending.inventory.same(pending.containers.inventorySnapshot())||!pending.equipment.same(pending.containers.equipmentSnapshot())
            ||pending.envelope!=Native950FeatureState.stored(p)||!Arrays.equals(pending.state,Native950InventionDeviceState.of(p).encode()))return true;
        spend(p,-1,(int)count,()->opened(p)&&view(p)==v&&controller(p,330,1));if(opened(p))refresh(p,v,true);return true;
    }
    public static boolean cancel(Player p){View v=view(p);if(v==null||v.pending==null)return false;v.pending=null;
        if(v.owner.isActive())for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())v.owner.write(packet);return true;}
    static boolean inputActive(Player p){View v=view(p);return v!=null&&v.pending!=null;}
    static void tick(Player p){View v=view(p);if(v==null)return;v.tick++;if(!opened(p)){close(p);return;}
        if(v.pending!=null&&v.tick>=v.pending.expires)cancel(p);
        if(v.settle>0&&--v.settle==0||!Arrays.equals(v.shown,Native950InventionDeviceState.of(p).encode()))refresh(p,v,true);
    }
    static void close(Player p){View v=view(p);if(v==null)return;cancel(p);p.getTemporaryAttributtes().remove(KEY);Native950InventionScreens.closeCentral(p,FACE);}

    /** springId=-1 spends either spring type on upgrades; otherwise adds charges of the specified type. */
    static int spend(Player p,int springId,int wanted,BooleanSupplier control){
        if(!Native950InventionItems.ready(p)||wanted<=0||springId!=-1&&!Native950InventionSpringCleaner.isSpring(springId))return 0;
        Device device=bestDevice(p);Native950Containers containers=Native950Skilling.containers(p);if(device==null||containers==null||!containers.ownsInventory(p))return 0;
        Native950InventionDeviceState state=Native950InventionDeviceState.of(p);Native950FeatureState features=Native950FeatureState.stored(p);
        if(!Native950InventionDeviceState.validSaved(features.get(79)))return 0;
        byte[] before=state.encode();Native950InventionDeviceState next=Native950InventionDeviceState.decode(before);
        int tier=Native950InventionSpringCleaner.carriedTier(p),progress=Math.max(next.springsUsed,Native950InventionSpringCleaner.UPGRADE_AT[tier]);
        int room=springId==-1?10000-progress:Native950InventionSpringCleaner.MAX_CHARGES-next.springs,remaining=Math.min(wanted,room);
        if(remaining<=0)return 0;List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();int amount=0;
        // The Wiki allows both spring types but gives no priority rule; consume in backpack order.
        for(int slot=0;slot<28&&remaining>0;slot++){Item item=p.getInventory().getItem(slot);if(item==null||!Native950InventionSpringCleaner.isSpring(item.getId())
            ||springId!=-1&&item.getId()!=springId||!Native950ItemState.capture(item).isEmpty())continue;
            int take=Math.min(item.getAmount(),remaining);slots.add(slot);ids.add(item.getId());amounts.add(take);remaining-=take;amount+=take;}
        if(amount==0){p.sendMessage("You need springs in your backpack.");return 0;}
        if(springId==-1)next.springsUsed=progress+amount;else next.springs+=amount;Native950FeatureState saved;
        try{saved=features.with(79,next.encode());}catch(IllegalArgumentException full){return 0;}
        Native950Containers.EquipmentChange change=containers.prepareItemExchange(ints(slots),ints(ids),ints(amounts),new Item[0]);if(change.result.moved==0)return 0;
        int upgraded=0;for(int n=1;n<6;n++)if(next.springsUsed>=Native950InventionSpringCleaner.UPGRADE_AT[n])upgraded=n;
        if(springId==-1){for(Item item:change.nextInventory)if(item!=null&&Native950InventionSpringCleaner.tierOf(item.getId())>=0&&Native950InventionSpringCleaner.tierOf(item.getId())<upgraded)item.setId(Native950InventionSpringCleaner.CLEANERS[upgraded]);
            Item pocket=change.nextEquipment[Equipment.SLOT_POCKET];if(pocket!=null&&Native950InventionSpringCleaner.tierOf(pocket.getId())>=1&&Native950InventionSpringCleaner.tierOf(pocket.getId())<upgraded)pocket.setId(Native950InventionSpringCleaner.CLEANERS[upgraded]);}
        Object controller=p.getControlerManager().getControler();WorldTile origin=new WorldTile(p);Channel owner=p.getRealChannel();View priorView=view(p);
        if(control!=null&&!control.getAsBoolean())return 0;
        for(int n=0;n<ids.size();n++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(n),amounts.get(n)))return 0;
        if(!Native950InventionItems.ready(p)||owner!=p.getRealChannel()||!origin.matches(p)||controller!=p.getControlerManager().getControler()||!device.current(p)
            ||containers!=Native950Skilling.containers(p)||features!=Native950FeatureState.stored(p)||state!=Native950InventionDeviceState.of(p)||!Arrays.equals(before,state.encode())
            ||control!=null&&(priorView==null||view(p)!=priorView||!opened(p)))return 0;
        if(change.commit().moved==0)return 0;state.springs=next.springs;state.springsUsed=next.springsUsed;saved.commit(p);
        View v=view(p);if(v!=null){int slot=v.device.slot;boolean worn=v.device.worn;Item replacement=worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);
            if(replacement!=null&&Native950InventionSpringCleaner.tierOf(replacement.getId())>=0)v.device=new Device(p,slot,worn);}
        p.getInventory().refresh();p.getEquipment().refresh(Equipment.SLOT_POCKET);
        if(springId==-1&&upgraded>tier)Native950InventionSpringCleaner.upgraded(p,upgraded);
        else if(springId!=-1)p.sendMessage("You add "+amount+" spring"+(amount==1?"":"s")+" to the spring cleaner. It holds "+state.springs+".");
        return amount;
    }
    static int[] ints(List<Integer> values){int[] result=new int[values.size()];for(int n=0;n<result.length;n++)result[n]=values.get(n);return result;}
}
