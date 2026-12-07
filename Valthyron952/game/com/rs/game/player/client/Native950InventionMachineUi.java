package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;
import com.rs.game.player.client.Native950InventionMachines.Type;
import com.rs.game.player.client.Native950InventionMachines.Family;
import com.rs.game.player.client.Native950InventionMachines.Machine;
import com.rs.game.player.client.Native950InventionMachines.State;

/** Wiki Machines: native1901 construction and1902 three-slot management, backed by the saved guild machines. */
public final class Native950InventionMachineUi {
    static final int BUILD=1901,MANAGE=1902,TUTORIAL=1903;
    // Native1901 reserves294px for the right pane/insets. Its list needs room for
    // the machine name at x70 and two right-aligned material-cost columns (CS13678).
    static final int BUILD_WIDTH=768,BUILD_HEIGHT=334;
    private static final Object KEY=new Object();
    private static final int[] VALUES={6,7,9,10,12,13,15,16,18,19};
    private static final int[][] SECONDARY_BITS={{37595,37596},{37602,37603},{37604,37605},{37606,37607},{37608,37609},{37610,37611}};
    private Native950InventionMachineUi() { }
    static final class View {
        final WorldObject object;final WorldTile origin;final Object controller;final Channel owner;
        final int hotspot,face;final Type original;Type selected;int selectedRow;Pending pending;long tick;
        byte[] shown;int inventoryHash,buildTicks;boolean help;
        View(Player p,WorldObject o,int h,int face){object=o;origin=new WorldTile(p);controller=p.getControlerManager().getControler();
            owner=p.getRealChannel();hotspot=h;this.face=face;State s=Native950InventionMachines.state(p);original=h<0?s.generatorType():s.hotspots[h].type;}
    }
    private static final class Pending {
        final int kind,slot,id;final Native950Containers containers;final Native950Containers.Snapshot inventory;final Item[] identities;final byte[] state;final long expires;
        Pending(Player p,View v,int kind,int slot,int id){this.kind=kind;this.slot=slot;this.id=id;
            containers=Native950Skilling.containers(p);inventory=containers.inventorySnapshot().detachedCopy();
            identities=Native950InventionMachines.inventoryIdentities(p);
            state=Native950InventionMachines.encode(Native950InventionMachines.state(p));expires=v.tick+100;}
    }
    static View view(Player p){Object o=p==null?null:p.getTemporaryAttributtes().get(KEY);return o instanceof View?(View)o:null;}
    static boolean opened(Player p){View v=view(p);if(v==null||!Native950InventionScreens.isOpen(p,v.face)||!Native950InventionScreens.live(p)
            ||p.isLocked()||p.closeInterfaceLocked||p.isNative950ForceMovementActive()||p.getNextWorldTile()!=null
            ||v.owner!=p.getRealChannel()||!v.origin.matches(p)||v.controller!=p.getControlerManager().getControler()
            ||!Native950BankHooks.objectPresent(v.object)||!p.withinDistance(v.object,4))return false;
        State s=Native950InventionMachines.state(p);return v.original==(v.hotspot<0?s.generatorType():s.hotspots[v.hotspot].type);
    }
    static void openBuild(Player p,WorldObject object,int hotspot){open(p,object,hotspot,BUILD);}
    static void openManage(Player p,WorldObject object,int hotspot){if(hotspot>=0&&Native950InventionMachines.state(p).hotspots[hotspot].type!=null)open(p,object,hotspot,MANAGE);}
    private static void open(Player p,WorldObject object,int hotspot,int face){
        if(!Native950InventionScreens.live(p)||hotspot< -1||hotspot>=6||!Native950InventionMachines.isMachineObject(object)
                ||Native950InventionMachines.hotspotOf(object)!=hotspot||!Native950BankHooks.objectPresent(object)||!p.withinDistance(object,4))return;
        Native950QuestPinFile.verify("/native950/invention-machine-ui-950.properties");
        p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950InventionScreens.openCentral(p,face,face==BUILD?BUILD_WIDTH:475,face==BUILD?BUILD_HEIGHT:380);
        View v=new View(p,object,hotspot,face);p.getTemporaryAttributtes().put(KEY,v);
        maintainBuildBounds(p,v);publish(p,v);
        if(face==BUILD){
            events(p,BUILD,0,0,hotspot<0?2:9,2);events(p,BUILD,28,-1,-1,2);events(p,BUILD,51,-1,-1,2);
            Native950InventionScreens.send(p,Native950Packets.runClientScript(13677,BUILD<<16,BUILD<<16|1));
            v.selected=v.original==null?(hotspot<0?Type.SIMPLE_GENERATOR:Type.HIDE_TANNER):v.original.next();
            if(v.selected==null&&v.original!=null&&hotspot>=0)v.selected=v.original.previous();
            v.selectedRow=row(v.selected,hotspot);if(v.selectedRow>=0)select(p,v,v.selectedRow);
        }else{
            // The cache's twelve consecutive three-slot inventories829..840 provide six input/output pairs.
            grid(p,30,829+2*hotspot,3,1,"Withdraw-All","Withdraw-1","Withdraw-X");
            grid(p,24,830+2*hotspot,3,1,"Withdraw-All","Withdraw-1","Withdraw-X");
            grid(p,51,93,4,7,"Deposit-All","Deposit-1","Deposit-X");
            events(p,MANAGE,14,0,5,14);for(int c:new int[]{5,44,61})events(p,MANAGE,c,-1,-1,2);
            Native950InventionScreens.send(p,Native950Packets.runClientScript(13660));
            refresh(p,v);
        }
    }
    private static void grid(Player p,int component,int container,int columns,int rows,String all,String one,String x){
        Native950InventionScreens.send(p,Native950Packets.runClientScript(150,MANAGE<<16|component,container,columns,rows,0,-1,
                all,one,x,"","","","","","",component==51?0:1));
        events(p,MANAGE,component,0,component==51?27:2,0x40e);
    }
    private static void events(Player p,int face,int component,int first,int last,int flags){Native950InventionScreens.send(p,Native950Packets.interfaceEvents(face,component,first,last,flags));}
    static int row(Type t,int hotspot){if(t==null)return -1;if(hotspot<0)return t.family==Family.GENERATOR?t.tier-1:-1;
        for(int i=0;i<VALUES.length;i++)if(VALUES[i]==t.varbitValue)return i;return -1;}
    static Type type(int row,int hotspot){if(hotspot<0)return row==0?Type.SIMPLE_GENERATOR:row==1?Type.LARGE_GENERATOR:row==2?Type.JUMBO_GENERATOR:null;
        return row>=0&&row<VALUES.length?Type.ofVarbit(VALUES[row]):null;}
    private static void select(Player p,View v,int row){Type t=type(row,v.hotspot);if(t==null||t==v.original)return;
        if(v.hotspot<0&&t!=(v.original==null?Type.SIMPLE_GENERATOR:v.original.next()))return;
        v.selected=t;v.selectedRow=row;
        Native950InventionScreens.send(p,Native950Packets.runClientScript(13680,row));
    }
    static void publish(Player p,View v){State s=Native950InventionMachines.state(p);
        Native950ArchaeologyUi.varbit(p,37593,s.generator);Native950ArchaeologyUi.varbit(p,37590,(int)s.charge);
        Native950ArchaeologyUi.varbit(p,37612,Native950ConstructionFortBenefits.machinePower(p,s.allotment()));
        Native950ArchaeologyUi.varbit(p,37613,s.powerUsed());
        Native950ArchaeologyUi.varbit(p,37615,v.hotspot+2);
        Native950ArchaeologyUi.varbit(p,37614,v.original==null?0:v.original.varbitValue);
        if(v.hotspot<0)return;Machine m=s.hotspots[v.hotspot];if(m.type==null)return;
        int first=m.type.family==Family.POTION?m.vials:m.type.family==Family.ALCH?m.nature:0;
        int second=m.type.family==Family.ALCH&&m.type.tier==1?m.fire:0;
        Native950ArchaeologyUi.varbit(p,37616,first);Native950ArchaeologyUi.varbit(p,37617,second);
        Native950ArchaeologyUi.varbit(p,SECONDARY_BITS[v.hotspot][0],first);Native950ArchaeologyUi.varbit(p,SECONDARY_BITS[v.hotspot][1],second);
        Native950ArchaeologyUi.varp(p,7270,m.inputTotal());
        int actions=0;if(m.type.family==Family.DISASSEMBLER)for(int i=0;i<3;i++)if(m.inAmount[i]>0){
            com.rs.utils.data.parsers.items.pojos.ItemDisassembleData d=Native950Invention.disassembly(m.inId[i]);
            if(d!=null)actions+=m.inAmount[i]/Math.max(1,d.getRequiredQuantity());}
        Native950ArchaeologyUi.varbit(p,48814,actions);
        int disabled=0;for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);
            if(item!=null&&Native950InventionMachines.secondaryCap(m.type,Native950Invention.baseItem(item.getId()))==0
                    &&Native950InventionMachines.inputRefusal(m.type,item)!=null)disabled|=1<<slot;}
        Native950ArchaeologyUi.varp(p,7271,disabled);
    }
    private static int inventoryHash(Player p){int h=1;for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);h=31*h+(item==null?0:31*item.getId()+item.getAmount());}return h;}
    static void refresh(Player p,View v){publish(p,v);if(v.face!=MANAGE)return;Machine m=Native950InventionMachines.state(p).hotspots[v.hotspot];
        Native950InventionScreens.send(p,Native950Packets.inventoryFull(829+2*v.hotspot,false,m.inId,m.inAmount));
        int[] ids=m.outId.clone(),amounts=m.outAmount.clone();if(m.type.family==Family.DISASSEMBLER){
            boolean any=false;for(int n:m.materials)if(n>0){any=true;break;}if(any){ids[0]=Native950InventionMachines.POUCH;amounts[0]=1;}}
        Native950InventionScreens.send(p,Native950Packets.inventoryFull(830+2*v.hotspot,false,ids,amounts));
        int first=-1;for(int i=0;i<3;i++)if(m.inAmount[i]>0){first=i;break;}
        Native950InventionScreens.send(p,Native950Packets.hideInterface(MANAGE,36,first<0));
        if(first>=0)Native950InventionScreens.send(p,Native950Packets.runClientScript(13268,63+45*first,63,0,0,MANAGE<<16|36));
        Native950InventionScreens.send(p,Native950Packets.runClientScript(13662));
        Native950InventionScreens.send(p,Native950Packets.runClientScript(13663));
        Native950InventionScreens.send(p,Native950Packets.runClientScript(13669));
        v.shown=Native950InventionMachines.encode(Native950InventionMachines.state(p));v.inventoryHash=inventoryHash(p);
    }
    static boolean controller(Player p,View v,int component){return p.getControlerManager().processButtonClick(v.face,component,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET);}
    static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=BUILD&&a.interfaceId()!=MANAGE&&a.interfaceId()!=TUTORIAL)return false;
        View current=view(p);
        if(a.interfaceId()==TUTORIAL){
            if(current!=null&&current.help&&opened(p)&&a.componentId()==61&&a.option()==1&&a.slot()==-1&&a.itemId()==-1){
                current.help=false;p.getInterfaceManager().unregisterNativeOpen(TUTORIAL);
                Native950InventionScreens.send(p,Native950Packets.closeSub(MANAGE,4));
            }return true;
        }
        View v=view(p);if(v==null||v.face!=a.interfaceId()||!opened(p)){close(p);return true;}
        int c=a.componentId(),op=a.option();if(!controller(p,v,c))return true;
        if(c==(v.face==BUILD?28:5)&&op==1&&a.slot()==-1&&a.itemId()==-1){close(p);return true;}
        if(v.pending!=null||v.help||v.buildTicks>0)return true;
        if(v.face==BUILD){
            if(c==0&&op==1&&a.itemId()==-1){select(p,v,a.slot());return true;}
            if(c!=51||op!=1||a.slot()!=-1||a.itemId()!=-1||v.selected==null)return true;
            Type t=v.selected;
            if(v.original==null&&t.tier!=1||v.original!=null&&t!=v.original.next()&&t!=v.original.previous()){
                p.sendMessage("Remove the existing machine before building a different kind here.");return true;}
            String why=Native950InventionMachines.buildRefusal(p,Native950InventionMachines.state(p),t,v.original);
            if(why!=null){p.sendMessage(why);return true;}
            v.buildTicks=5;p.setNextAnimation(new com.rs.game.Animation(27997));return true;
        }
        if(c==44&&op==1&&a.slot()==-1&&a.itemId()==-1){Native950InventionMachines.withdrawProducts(p,v.hotspot);refresh(p,v);return true;}
        if(c==61&&op==1&&a.slot()==-1&&a.itemId()==-1){v.help=true;
            Native950InventionScreens.send(p,Native950Packets.openSub(MANAGE,4,TUTORIAL,false));
            p.getInterfaceManager().registerNativeOpen(TUTORIAL,MANAGE,4);events(p,TUTORIAL,61,-1,-1,2);return true;}
        if(op==10){if((c==30||c==24||c==51)&&a.itemId()>0&&expected(p,v,c,a.slot())==a.itemId())p.sendMessage(com.rs.utils.data.parsers.items.ItemExaminesDataParser.getExamine(new Item(a.itemId())));return true;}
        if(op<1||op>3)return true;
        int id=expected(p,v,c,a.slot());if(id<0||a.itemId()!=id&&!(c==14&&a.itemId()==-1))return true;
        if(op==3){prompt(p,v,c,a.slot(),id);return true;}
        move(p,v,c,a.slot(),id,op==1?Integer.MAX_VALUE:1);refresh(p,v);return true;
    }
    static int expected(Player p,View v,int component,int slot){Machine m=Native950InventionMachines.state(p).hotspots[v.hotspot];
        if(component==51&&slot>=0&&slot<28){Item item=p.getInventory().getItem(slot);return item==null?-1:item.getId();}
        if(slot>=0&&slot<3&&component==30)return m.inAmount[slot]>0?m.inId[slot]:-1;
        if(slot>=0&&slot<3&&component==24){if(m.type.family==Family.DISASSEMBLER&&slot==0){for(int n:m.materials)if(n>0)return Native950InventionMachines.POUCH;}return m.outAmount[slot]>0?m.outId[slot]:-1;}
        if(component==14&&slot==1)return m.type.family==Family.POTION?227:m.type.family==Family.ALCH?561:-1;
        if(component==14&&slot==3&&m.type.family==Family.ALCH&&m.type.tier==1)return 554;return -1;
    }
    private static void move(Player p,View v,int kind,int slot,int id,int count){
        if(kind==51)Native950InventionMachines.deposit(p,v.hotspot,id,count);
        else if(kind==30)Native950InventionMachines.withdrawInput(p,v.hotspot,slot,count);
        else if(kind==24)Native950InventionMachines.withdrawOutput(p,v.hotspot,slot,count);
        else if(kind==14)Native950InventionMachines.withdrawSecondary(p,v.hotspot,id,count);
    }
    private static void prompt(Player p,View v,int kind,int slot,int id){Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return;
        Native950QuantityInput.verify();v.pending=new Pending(p,v,kind,slot,id);
        v.owner.write(Native950Packets.openSub(1477,750,1418,true));v.owner.write(Native950Packets.openSub(1418,2,1469,true));
        v.owner.write(Native950Packets.hideInterface(1477,748,false));v.owner.write(Native950Packets.runClientScript(17396,kind==51?"How many would you like to deposit?":"How many would you like to withdraw?"));}
    public static boolean count(Player p,long amount){View v=view(p);if(v==null||v.pending==null)return false;Pending n=v.pending;cancel(p);
        if(amount<=0||amount>Integer.MAX_VALUE||!opened(p)||v.tick>=n.expires||Native950Skilling.containers(p)!=n.containers
                ||!Native950InventionMachines.sameInventoryIdentities(p,n.identities)||!n.inventory.same(n.containers.inventorySnapshot())||!Arrays.equals(n.state,Native950InventionMachines.encode(Native950InventionMachines.state(p)))
                ||expected(p,v,n.kind,n.slot)!=n.id||!controller(p,v,n.kind))return true;
        move(p,v,n.kind,n.slot,n.id,(int)amount);refresh(p,v);return true;}
    public static boolean cancel(Player p){View v=view(p);if(v==null||v.pending==null)return false;v.pending=null;
        if(v.owner.isActive())for(Native950Packets.Packet packet:new Native950QuantityInput().cancelPackets())v.owner.write(packet);return true;}
    static boolean inputActive(Player p){View v=view(p);return v!=null&&v.pending!=null;}
    private static void maintainBuildBounds(Player p,View v){
        if(v.face!=BUILD||!Native950InventionScreens.isOpen(p,BUILD))return;
        // The global layout script and viewport resizing restore the central host
        // to512px. Resize only its ancestors so list selection and scrolling survive.
        Native950InventionScreens.send(p,Native950Packets.runClientScript(11145,BUILD_WIDTH,BUILD_HEIGHT+16,0,0,
                Native950InventionScreens.ROOT<<16|Native950InventionScreens.WRAPPER));
        Native950InventionScreens.send(p,Native950Packets.runClientScript(11145,BUILD_WIDTH,BUILD_HEIGHT,0,0,
                Native950InventionScreens.ROOT<<16|Native950InventionScreens.HOST));
    }
    static void tick(Player p){View v=view(p);if(v==null)return;v.tick++;if(!opened(p)){close(p);return;}
        maintainBuildBounds(p,v);
        if(v.buildTicks>0&&--v.buildTicks==0){finishBuild(p,v);return;}
        if(v.pending!=null&&v.tick>=v.pending.expires)cancel(p);
        if(v.face==MANAGE&&(!Arrays.equals(v.shown,Native950InventionMachines.encode(Native950InventionMachines.state(p)))||v.inventoryHash!=inventoryHash(p)))refresh(p,v);}
    private static void finishBuild(Player p,View v){boolean made=false;Type t=v.selected;
        if(v.hotspot<0){if(t==(v.original==null?Type.SIMPLE_GENERATOR:v.original.next()))made=Native950InventionMachines.buildGenerator(p);}
        else if(v.original==null)made=Native950InventionMachines.build(p,v.hotspot,t);
        else if(t==v.original.next()||t==v.original.previous())made=Native950InventionMachines.modify(p,v.hotspot,t==v.original.next());
        if(made)close(p);else Native950InventionScreens.send(p,Native950Packets.runClientScript(13680,v.selectedRow));
    }
    static void close(Player p){View v=view(p);if(v==null)return;cancel(p);p.getTemporaryAttributtes().remove(KEY);
        if(v.face==BUILD)p.setNextAnimation(new com.rs.game.Animation(-1));
        if(v.help){p.getInterfaceManager().unregisterNativeOpen(TUTORIAL);Native950InventionScreens.send(p,Native950Packets.closeSub(MANAGE,4));}
        Native950InventionScreens.closeCentral(p,v.face);}
}
