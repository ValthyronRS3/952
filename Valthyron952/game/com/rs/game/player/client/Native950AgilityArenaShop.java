package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.function.BooleanSupplier;

/** Paired950 Agility Arena Ticket Exchange29190/14099, two tabs and eleven actual rewards. */
public final class Native950AgilityArenaShop {
    static final int FACE=1594,SHOP=29190,TICKET=2996;
    static final int[] CARDS={21,18},ROWS={40708,40709,40710,40711,40712,39927,40713,40101,40714,40102,40715};
    static final int[] COSTS={1,10,100,1000,1,1,5,5,10,10,800},ITEMS={43254,43255,43256,43257,2999,2998,14855,14854,3001,3000,2997};
    private static final Object KEY=new Object();
    private Native950AgilityArenaShop(){}
    static int tab(int row){return row<4?0:1;}static int slot(int row){return row<4?row:row-4;}
    static int row(int tab,int slot){return tab==0&&slot>=0&&slot<4?slot:tab==1&&slot>=0&&slot<7?slot+4:-1;}
    static int tickets(Player p){return (int)Math.min(Integer.MAX_VALUE,Native950CurrencyPouch.available(p,TICKET));}
    static boolean near(Player p,NPC n){return Native950HunterMarkShop.live(p)&&n!=null&&n.isNative950()&&n.getId()==1055&&!n.hasFinished()&&!n.isDead()&&World.containsNPC(n)&&n.getPlane()==p.getPlane()&&p.withinDistance(n,3);}
    static Item[] rewards(int row,int amount){if(row<0||row>=ITEMS.length||amount<1)return null;
        if(Native950CacheItems.definition(ITEMS[row]).isStackable())return new Item[]{new Item(ITEMS[row],amount)};
        if(amount>28)return null;Item[] out=new Item[amount];for(int i=0;i<amount;i++)out[i]=new Item(ITEMS[row]);return out;
    }
    /** Currency and output share one prepared container exchange; every callback is rechecked. */
    static boolean buy(Player p,int row,int amount,BooleanSupplier current){
        if(p==null||row<0||row>=ITEMS.length||amount<1||(long)amount*COSTS[row]>tickets(p))return false;
        Item[] output=rewards(row,amount);if(output==null)return false;int cost=amount*COSTS[row];
        int before=tickets(p);
        boolean bought=Native950CurrencyPouchCosts.exchange(p,new Item[]{new Item(TICKET,cost)},output,()->tickets(p)==before&&current.getAsBoolean(),0,null);
        if(!bought)p.sendMessage("The tickets or backpack space are no longer available.");return bought;
    }
    static int maximum(Player p,int row){int max=tickets(p)/COSTS[row];if(max<1)return 0;Native950Containers c=Native950Skilling.containers(p);if(c==null)return 0;
        if(Native950CacheItems.definition(ITEMS[row]).isStackable())return Native950CurrencyPouchCosts.canExchange(p,new Item[]{new Item(TICKET,max*COSTS[row])},rewards(row,max))?max:0;
        for(int n=Math.min(max,28);n>0;n--)if(Native950CurrencyPouchCosts.canExchange(p,new Item[]{new Item(TICKET,n*COSTS[row])},rewards(row,n)))return n;return 0;
    }
    static final class View {
        final NPC npc;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;final long opened=System.nanoTime();
        int tab,selected=-1,pending=-1,quantity,shown,settle=3;boolean busy;
        View(Player p,NPC n){npc=n;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
    }
    static View view(Player p){Object o=p.getTemporaryAttributtes().get(KEY);return o instanceof View?(View)o:null;}
    static boolean current(Player p,View v){return v!=null&&v==view(p)&&near(p,v.npc)&&v.origin.matches(p)&&v.controller==p.getControlerManager().getControler()&&v.channel==p.getRealChannel()&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getVarsManager().getValue(5148)==SHOP&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean unchanged(Player p,View v){return current(p,v)&&v.shown==tickets(p);}
    public static void open(Player p,NPC n){if(!near(p,n))return;verify();Native950ConstructionRewardShop.close(p);Native950DgRewardsUi.close(p);Native950ArchaeologyGuildShop.close(p);Native950PofMarketUi.close(p);Native950SafecrackingShop.close(p);Native950HunterMarkShop.close(p);Native950FarmingGardenUi.close(p);close(p);
        p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);Native950ArchaeologyUi.varp(p,5148,SHOP);Native950ArchaeologyUi.varp(p,5149,tickets(p));Native950DgRewardsUi.bit(p,27175,1);Native950DgRewardsUi.bit(p,27176,0);
        Native950InventionScreens.openCentral(p,FACE,640,430);View v=new View(p,n);p.getTemporaryAttributtes().put(KEY,v);
        for(int child:new int[]{0,1,49,58,64,99,118})events(p,child,-1,-1,child==118?30:2);for(int t=0;t<2;t++){events(p,CARDS[t]+1,0,t==0?3:6,30);events(p,CARDS[t]+2,0,t==0?3:6,2);}cards(p,v);refresh(p,v);
    }
    static void cards(Player p,View v){for(int c:CARDS)for(int n=0;n<3;n++)send(p,Native950Packets.runClientScript(11,FACE<<16|c+n));for(int r=0;r<ROWS.length;r++){int c=CARDS[tab(r)];send(p,Native950Packets.runClientScript(3412,SHOP,ROWS[r],FACE<<16|c,FACE<<16|c+1,FACE<<16|c+2,4,slot(r)));}send(p,Native950Packets.runClientScript(11093,v.tab+1));}
    static void refresh(Player p,View v){v.shown=tickets(p);Native950ArchaeologyUi.varp(p,5149,v.shown);send(p,Native950Packets.interfaceText(FACE,30,"Tickets: "+v.shown));send(p,Native950Packets.interfaceText(FACE,31,""));
        for(int r=0;r<ROWS.length;r++){int c=CARDS[tab(r)];send(p,Native950Packets.runClientScript(19889,SHOP,slot(r),ROWS[r],FACE<<16|c,FACE<<16|c+1,v.shown<COSTS[r]?3:0,-1,COSTS[r],0,0));}
        if(v.selected>=0)send(p,Native950Packets.runClientScript(19889,SHOP,-1,ROWS[v.selected],-1,-1,v.shown<COSTS[v.selected]?3:0,-1,0,0,1));
    }
    static void clear(Player p,View v){v.pending=-1;v.quantity=0;send(p,Native950Packets.hideInterface(FACE,34,true));}
    static void request(Player p,View v,int row,int op){if(row<0||row>=ROWS.length||v.busy||op<1||op>4||!unchanged(p,v))return;int count=op==1?1:op==2?5:op==3?10:maximum(p,row);if(count<1||(long)count*COSTS[row]>v.shown)return;
        v.pending=row;v.quantity=count;send(p,Native950Packets.runClientScript(11092,SHOP,ROWS[row],count,count*COSTS[row],0));send(p,Native950Packets.hideInterface(FACE,34,false));
    }
    static boolean purchase(Player p,View v){if(v.busy||v.pending<0||!unchanged(p,v))return false;v.busy=true;try{boolean done=buy(p,v.pending,v.quantity,()->unchanged(p,v));if(done&&current(p,v)){clear(p,v);refresh(p,v);}return done;}finally{v.busy=false;}}
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE||view(p)==null||p.getVarsManager().getValue(5148)!=SHOP)return false;View v=view(p);if(!current(p,v)){close(p);return true;}if(v.busy||a.itemId()!=-1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
        int c=a.componentId(),op=a.option(),s=a.slot();if(c==64&&op==1&&s==-1){close(p);return true;}if(!unchanged(p,v)){clear(p,v);refresh(p,v);return true;}
        if(c>=0&&c<2&&op==1&&s==-1){v.tab=c;v.selected=-1;clear(p,v);Native950DgRewardsUi.bit(p,27175,c+1);send(p,Native950Packets.hideInterface(FACE,33,true));send(p,Native950Packets.runClientScript(11093,c+1));return true;}
        if(c==49&&op==1&&s==-1){clear(p,v);return true;}if(c==58&&op==1&&s==-1){purchase(p,v);return true;}if(c==99&&op==1&&s==-1){v.selected=-1;send(p,Native950Packets.hideInterface(FACE,33,true));return true;}
        int r=row(v.tab,s);if(c==CARDS[v.tab]+2&&op==1&&r>=0){v.selected=r;send(p,Native950Packets.runClientScript(1365,ROWS[r]));refresh(p,v);return true;}if(c==CARDS[v.tab]+1&&r>=0)request(p,v,r,op);else if(c==118&&s==-1&&v.selected>=0)request(p,v,v.selected,op);return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0){cards(p,v);refresh(p,v);}else if(!v.busy&&!unchanged(p,v)){clear(p,v);refresh(p,v);}}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(p.getVarsManager().getValue(5148)!=SHOP){close(p);return false;}if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==SHOP){Native950InventionScreens.closeCentral(p,FACE);}}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}static void events(Player p,int c,int lo,int hi,int mask){send(p,Native950Packets.interfaceEvents(FACE,c,lo,hi,mask));}
    public static void verify(){Native950QuestPinFile.verify("/native950/agility-arena-shop-950.properties");Native950XpLamps.verify();}
}
