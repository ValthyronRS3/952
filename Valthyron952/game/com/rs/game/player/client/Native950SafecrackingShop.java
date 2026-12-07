package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Arrays;

/** Dodgy Derek's real1594 shop, struct24379/enum13772. No dialogue replacement for its reward cards. */
public final class Native950SafecrackingShop {
    static final int FACE=1594,SHOP=24379,DEREK=11298;
    static final int[] ROWS={28617,39795,39796,28606,28608,53089,53090,53091,53092,53093,28610,28611,28616};
    static final int[] COST={500,2000,5000,2500,2500,1000,1000,1000,1000,1000,10,200,10};
    static final int[] ITEMS={42612,42613,42614,42617,42618,-1,-1,-1,-1,-1,42615,42616,42619};
    private static final Object KEY=new Object();
    private Native950SafecrackingShop(){}
    static final class View {
        final NPC npc;final Channel channel;final Object controller;final WorldTile origin;final long opened=System.nanoTime();
        int tab=1,settle=3,selected=-1,pending=-1,quantity;byte[] shown;boolean busy;
        View(Player p,NPC n){npc=n;channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean live(Player p){return Native950HunterMarkShop.live(p);}
    static boolean near(Player p,NPC n){return live(p)&&n!=null&&n.isNative950()&&!n.hasFinished()&&n.getId()==DEREK&&n.getPlane()==0&&n.withinDistance(new WorldTile(4746,5787,0),3)&&p.getPlane()==0&&p.withinDistance(n,3);}
    public static boolean handles(NPC n,int option){return n!=null&&n.getId()==DEREK&&option==4;}
    public static void interact(Player p,NPC n,int option){if(handles(n,option))open(p,n);}
    static boolean opened(Player p){View v=view(p);return v!=null&&p.getVarsManager().getValue(5148)==SHOP&&near(p,v.npc)&&Native950Safecracking.guild(p)&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()&&v.origin.matches(p)&&Native950InventionScreens.isOpen(p,FACE);}
    static byte[] economy(Player p){return Arrays.copyOf(Native950Safecracking.state(p).encode(),13);}
    static boolean owned(Player p,int id){return p.getInventory().containsItem(id,1)||p.getBank().containsItem(id,1)||Native950Toolbelt.has(p,id);}
    public static double successBonus(Player p){Native950Safecracking.State s=Native950Safecracking.state(p);return s.valid?s.fingers*2.0:0;}
    public static void open(Player p,NPC n){if(!near(p,n))return;verify();if(!Native950Safecracking.guild(p)){p.sendMessage("Complete A Guild of Our Own to use these guild rewards.");return;}
        if(!Native950Safecracking.state(p).valid)return;Native950HunterMarkShop.close(p);p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950ArchaeologyUi.varp(p,5148,SHOP);Native950ArchaeologyUi.varp(p,5149,Native950Safecracking.state(p).points);bit(p,27175,1);bit(p,27176,0);
        Native950InventionScreens.openCentral(p,FACE,512,390);View v=new View(p,n);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:new int[]{0,1,49,58,64,99,118})events(p,c,-1,-1,c==118?30:2);
        events(p,22,0,9,30);events(p,23,0,9,2);events(p,19,0,2,30);events(p,20,0,2,2);cards(p,v);refresh(p,v);
    }
    static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);send(p,Native950Packets.varbitSmall(id,value));}
    static int card(int row){return row<10?21:18;}static int local(int row){return row<10?row:row-10;}
    static void cards(Player p,View v){for(int c:new int[]{18,19,20,21,22,23})send(p,Native950Packets.runClientScript(11,FACE<<16|c));
        for(int i=0;i<ROWS.length;i++){int c=card(i);send(p,Native950Packets.runClientScript(3412,SHOP,ROWS[i],FACE<<16|c,FACE<<16|c+1,FACE<<16|c+2,4,local(i)));}send(p,Native950Packets.runClientScript(11093,v.tab));}
    static int status(Player p,int row){Native950Safecracking.State s=Native950Safecracking.state(p);if(!s.valid||!Native950Safecracking.guild(p))return 2;
        if(row<3){if(s.tier>row)return 1;if(!s.trained||s.tier!=row||Native950SafecrackingGuild.held(p,row)==null)return 2;}
        if(row==3||row==4){if(owned(p,ITEMS[row]))return 1;}
        if(row>=5&&row<10){if(s.fingers>row-5)return 1;if(s.fingers!=row-5)return 2;}
        return s.points<COST[row]?3:0;
    }
    static void refresh(Player p,View v){Native950Safecracking.State s=Native950Safecracking.state(p);v.shown=economy(p);Native950ArchaeologyUi.varp(p,5149,s.points);
        Native950ArchaeologyUi.varbit(p,40241,s.points);send(p,Native950Packets.interfaceText(FACE,30,"Pilfer points: "+s.points));send(p,Native950Packets.interfaceText(FACE,31,""));
        for(int i=0;i<ROWS.length;i++){int c=card(i);send(p,Native950Packets.runClientScript(19889,SHOP,local(i),ROWS[i],FACE<<16|c,FACE<<16|c+1,status(p,i),-1,COST[i],0,0));}
        if(v.selected>=0)send(p,Native950Packets.runClientScript(19889,SHOP,-1,ROWS[v.selected],-1,-1,status(p,v.selected),-1,0,0,1));
    }
    static boolean unchanged(Player p,View v){return opened(p)&&Native950Safecracking.state(p).valid&&Arrays.equals(v.shown,economy(p));}
    static void clear(Player p,View v){v.pending=-1;v.quantity=0;send(p,Native950Packets.hideInterface(FACE,34,true));}
    static void request(Player p,View v,int row,int op){if(row<0||row>=ROWS.length||op<1||op>4||v.busy||!unchanged(p,v)||status(p,row)!=0||row<10&&op!=1)return;
        int count=new int[]{1,5,10,50}[op-1];if((long)count*COST[row]>Native950Safecracking.state(p).points)return;v.pending=row;v.quantity=count;
        send(p,Native950Packets.runClientScript(11092,SHOP,ROWS[row],count,count*COST[row],0));send(p,Native950Packets.hideInterface(FACE,34,false));
    }
    static boolean purchase(Player p,View v){if(v==null||v.busy||v.pending<0||!unchanged(p,v))return false;int row=v.pending,count=v.quantity,cost=count*COST[row];if(count<1||cost<1||status(p,row)!=0)return false;
        Native950Safecracking.State next=Native950Safecracking.state(p);if(cost>next.points)return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        int slot=row<3?p.getInventory().items.lookupSlot(42611+row):-1;Item source=slot<0?null:p.getInventory().getItem(slot);
        if(row<3&&(source==null||source.getId()!=42611+row||source.getAmount()!=1||!Native950SafecrackingGuild.usableBag(source)))return false;
        Item[] out=ITEMS[row]<0?new Item[0]:new Item[]{new Item(ITEMS[row],count)};
        Native950Containers.EquipmentChange change=out.length==0?c.prepareStateCheck():c.prepareItemExchange(slot<0?new int[0]:new int[]{slot},slot<0?new int[0]:new int[]{source.getId()},slot<0?new int[0]:new int[]{1},out);
        if(change.result.moved==0){p.sendMessage("You need more backpack space for that purchase.");return false;}
        next.points-=cost;if(row<3){next.tier=row+1;next.clearQuote();}else if(row>=5&&row<10)next.fingers++;
        Native950FeatureState before=Native950FeatureState.stored(p),after;try{after=before.with(Native950Safecracking.TAG,next.encode());}catch(IllegalArgumentException full){p.sendMessage("Your saved reward data has no room for this purchase.");return false;}
        v.busy=true;try{
            if(source!=null&&!p.getControlerManager().canDeleteInventoryItem(source.getId(),1))return false;
            for(Item reward:out)if(!p.getControlerManager().canAddInventoryItem(reward.getId(),reward.getAmount()))return false;
            if(!unchanged(p,v)||status(p,row)!=0||Native950FeatureState.stored(p)!=before||Native950Skilling.containers(p)!=c)return false;
            if(source!=null&&p.getInventory().getItem(slot)!=source)return false;if(change.commit().moved==0)return false;after.commit(p);Native950SafecrackingGuild.publish(p);
            clear(p,v);refresh(p,v);return true;
        }finally{v.busy=false;}
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE||view(p)==null||p.getVarsManager().getValue(5148)!=SHOP)return false;View v=view(p);if(!opened(p)){close(p);return true;}if(v.busy||a.itemId()!=-1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!opened(p))return true;
        int c=a.componentId(),op=a.option(),slot=a.slot();if(c==64&&op==1&&slot==-1){close(p);return true;}
        if(!unchanged(p,v)){clear(p,v);refresh(p,v);return true;}
        if((c==0||c==1)&&op==1&&slot==-1){v.tab=c+1;clear(p,v);bit(p,27175,v.tab);send(p,Native950Packets.runClientScript(11093,v.tab));return true;}
        if(c==49&&op==1&&slot==-1){clear(p,v);return true;}if(c==58&&op==1&&slot==-1){purchase(p,v);return true;}
        if(c==99&&op==1&&slot==-1){send(p,Native950Packets.hideInterface(FACE,33,true));v.selected=-1;return true;}
        int row=v.tab==1?slot:slot+10,select=v.tab==1?23:20,buy=v.tab==1?22:19,limit=v.tab==1?10:3;
        if(c==select&&slot>=0&&slot<limit&&op==1){v.selected=row;send(p,Native950Packets.runClientScript(1365,ROWS[row]));refresh(p,v);return true;}
        if(c==buy&&slot>=0&&slot<limit){request(p,v,row,op);return true;}if(c==118&&slot==-1&&v.selected>=0){request(p,v,v.selected,op);return true;}return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!opened(p)){close(p);return;}if(v.settle>0&&--v.settle==0){cards(p,v);refresh(p,v);}else if(!v.busy&&!unchanged(p,v)){clear(p,v);refresh(p,v);}}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==SHOP){Native950InventionScreens.closeCentral(p,FACE);}}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}static void events(Player p,int c,int low,int high,int mask){send(p,Native950Packets.interfaceEvents(FACE,c,low,high,mask));}
    public static void verify(){Native950Safecracking.verify();Native950QuestPinFile.verify("/native950/thieving-safe-shop-950.properties");}
}
