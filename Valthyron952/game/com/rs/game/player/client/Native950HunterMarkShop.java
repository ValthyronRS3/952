package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/** RS3 Hunter Mark Shop revision37120837; cache1594/4071/15265, native reward cards and confirmation. */
public final class Native950HunterMarkShop {
    public static final int TAG=197,FACE=1594,NPC_ID=26397,SHOP=4071,LURE=48020,REPELLENT=48021;
    static final int[] ROWS={4072,4073,4074,4075,4142,4168,4169,11520};
    static final int[] COSTS={50,20,10,250,100,25,25,80};
    static final int[] TITLES={4170,4171,4173,4177};
    static final String[] TITLE_NAMES={"Novice Baiter","Apprentice Baiter","Expert Baiter","Very Good Baiter"};
    static final int[] EGGS={48475,48479,48483,48487,48489,48491,48493,48495,48497,48499,48501,48503,48505};
    private static final Object KEY=new Object();
    static IntUnaryOperator rolls=bound->ThreadLocalRandom.current().nextInt(bound);
    private Native950HunterMarkShop(){}
    static final class State {
        boolean valid=true,quick,blueprint;int rank;
        byte[] encode(){return new byte[]{1,(byte)((quick?1:0)|(blueprint?2:0)),(byte)rank};}
    }
    static State state(Player p){
        State s=new State();byte[] b=Native950FeatureState.stored(p).get(TAG);if(b==null)return s;
        if(b.length!=3||b[0]!=1||(b[1]&~3)!=0||b[2]<0||b[2]>4){s.valid=false;return s;}
        s.quick=(b[1]&1)!=0;s.blueprint=(b[1]&2)!=0;s.rank=b[2];return s;
    }
    public static boolean quick(Player p){State s=state(p);return s.valid&&s.quick;}
    static int ticks(Player p,int normal){return quick(p)?Math.max(1,normal*7/10):normal;}
    public static boolean blueprintUnlocked(Player p){State s=state(p);return s.valid&&s.blueprint||Native950InventionDiscovery.discoveredId(p,146);}
    public static boolean ownsTitle(Player p,int struct){State s=state(p);if(!s.valid)return false;for(int i=0;i<TITLES.length;i++)if(TITLES[i]==struct)return s.rank>i;return false;}
    static final class View {
        final NPC npc;final Channel owner;final Object controller;final WorldTile origin;final long opened=System.nanoTime();
        int settle=3,selected=-1,pending=-1,quantity,shownMarks;boolean busy;byte[] shownState;Item[] rewards;
        View(Player p,NPC npc){this.npc=npc;owner=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean live(Player p){return p!=null&&Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked
        &&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null;}
    static boolean nearby(Player p,NPC n){return live(p)&&n!=null&&n.isNative950()&&!n.hasFinished()&&n.getId()==NPC_ID
        &&n.getPlane()==0&&n.withinDistance(new WorldTile(5429,2330,0),4)&&p.getPlane()==0&&p.withinDistance(n,3);}
    public static boolean handles(NPC n,int option){return n!=null&&n.getId()==NPC_ID&&(option==1||option==3);}
    public static void interact(Player p,NPC n,int option){if(!handles(n,option)||!nearby(p,n))return;
        if(option==3){open(p,n);return;}
        Native950PofDialogue.open(p,Native950PofDialogue.choose("Irwinsson",
            "I'd like to see your Hunter Mark Shop.",(Runnable)()->open(p,n),
            "How many hunter marks do I have?",(Runnable)()->{if(nearby(p,n))p.sendMessage("You have "+Native950HunterBigGame.marks(p)+" hunter marks.");},
            "Never mind.",(Runnable)()->{}));
    }
    static boolean opened(Player p){View v=view(p);return v!=null&&p.getVarsManager().getValue(5148)==SHOP&&nearby(p,v.npc)&&v.owner==p.getRealChannel()
        &&v.controller==p.getControlerManager().getControler()&&v.origin.matches(p)&&Native950InventionScreens.isOpen(p,FACE);}
    public static void open(Player p,NPC n){if(!nearby(p,n)||!state(p).valid)return;verify();
        Native950SafecrackingShop.close(p);p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950ArchaeologyUi.varp(p,5148,SHOP);Native950ArchaeologyUi.varp(p,5149,Native950HunterBigGame.marks(p));
        p.getVarsManager().setVarBit(27175,1);send(p,Native950Packets.varbitSmall(27175,1));
        p.getVarsManager().setVarBit(27176,0);send(p,Native950Packets.varbitSmall(27176,0));
        Native950InventionScreens.openCentral(p,FACE,512,390);View v=new View(p,n);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:new int[]{0,49,58,64,99,118})events(p,c,-1,-1,c==118?30:2);
        events(p,22,0,7,30);events(p,23,0,7,2);
        cards(p);refresh(p,v);
    }
    private static void cards(Player p){
        for(int c:new int[]{21,22,23})send(p,Native950Packets.runClientScript(11,FACE<<16|c));
        for(int i=0;i<ROWS.length;i++)send(p,Native950Packets.runClientScript(3412,SHOP,ROWS[i],FACE<<16|21,FACE<<16|22,FACE<<16|23,4,i));
        send(p,Native950Packets.runClientScript(11093,1));
    }
    static int status(Player p,int row){State s=state(p);if(!s.valid)return 2;
        if(row==0&&s.quick||row==3&&s.rank==4||row==4&&blueprintUnlocked(p))return 1;
        if(row==4&&(p.getSkills().getLevelForXp(Skills.INVENTION)<20||p.getSkills().getLevelForXp(Skills.HUNTER)<80))return 2;
        return Native950HunterBigGame.marks(p)<COSTS[row]?3:0;
    }
    static void refresh(Player p,View v){
        v.shownMarks=Native950HunterBigGame.marks(p);v.shownState=state(p).encode();
        Native950ArchaeologyUi.varp(p,5149,v.shownMarks);
        send(p,Native950Packets.interfaceText(FACE,30,"Hunter marks: "+v.shownMarks));
        send(p,Native950Packets.interfaceText(FACE,31,""));
        for(int i=0;i<ROWS.length;i++)send(p,Native950Packets.runClientScript(19889,SHOP,i,ROWS[i],FACE<<16|21,FACE<<16|22,status(p,i),-1,COSTS[i],0,0));
        if(v.selected>=0)send(p,Native950Packets.runClientScript(19889,SHOP,-1,ROWS[v.selected],-1,-1,status(p,v.selected),-1,0,0,1));
    }
    private static boolean unchanged(Player p,View v){return opened(p)&&state(p).valid&&v.shownMarks==Native950HunterBigGame.marks(p)&&Arrays.equals(v.shownState,state(p).encode());}
    private static void clearPending(Player p,View v){v.pending=-1;v.quantity=0;v.rewards=null;send(p,Native950Packets.hideInterface(FACE,34,true));}
    static void request(Player p,View v,int row,int option){
        if(row<0||row>=ROWS.length||option<1||option>4||v.busy||!unchanged(p,v))return;
        if(status(p,row)!=0){p.sendMessage(status(p,row)==1?"You have already purchased this reward.":"You cannot purchase this reward yet.");return;}
        boolean permanent=row==0||row==3||row==4;if(permanent&&option!=1)return;
        int count=option==1?1:option==2?5:option==3?10:Native950HunterBigGame.marks(p)/COSTS[row];
        if(row>=5)count=Math.min(count,28); // one inventory-sized batch of lamps or randomly selected eggs
        if(count<1||count>(long)Native950HunterBigGame.marks(p)/COSTS[row])return;
        v.pending=row;v.quantity=count;v.rewards=rewards(row,count);
        send(p,Native950Packets.runClientScript(11092,SHOP,ROWS[row],count,COSTS[row]*count,0));
        send(p,Native950Packets.hideInterface(FACE,34,false));
    }
    static Item[] rewards(int row,int count){
        if(row==0||row==3||row==4)return new Item[0];
        if(row==1||row==2)return new Item[]{new Item(row==1?LURE:REPELLENT,count)};
        Item[] out=new Item[count];for(int i=0;i<count;i++)out[i]=new Item(row==5?37830:row==6?37829:EGGS[rolls.applyAsInt(EGGS.length)],1);return out;
    }
    static boolean purchase(Player p,View v){
        if(v==null||v.busy||v.pending<0||!unchanged(p,v))return false;
        int row=v.pending,count=v.quantity,cost=COSTS[row]*count;if(status(p,row)!=0||count<1||cost<1||cost>v.shownMarks)return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        State next=state(p);if(row==0)next.quick=true;else if(row==3)next.rank++;else if(row==4)next.blueprint=true;
        int[] marks=Native950HunterBigGame.saved(p);if(marks[0]<cost||marks[1]<0)return false;
        byte[] points=ByteBuffer.allocate(9).put((byte)1).putInt(marks[0]-cost).putInt(marks[1]).array();
        final Native950FeatureState before=Native950FeatureState.stored(p),after;
        try{after=before.with(TAG,next.encode()).with(Native950HunterBigGame.TAG,points);}
        catch(IllegalArgumentException full){p.sendMessage("Your saved reward data has no room for this purchase.");return false;}
        Native950Containers.EquipmentChange change=v.rewards.length==0?c.prepareStateCheck():c.prepareItemExchange(new int[0],new int[0],new int[0],v.rewards);
        if(change.result.moved==0){p.sendMessage("You need more backpack space for that purchase.");return false;}
        v.busy=true;
        try{
            for(Item reward:v.rewards)if(!p.getControlerManager().canAddInventoryItem(reward.getId(),reward.getAmount()))return false;
            if(!unchanged(p,v)||status(p,row)!=0||Native950Skilling.containers(p)!=c||Native950FeatureState.stored(p)!=before)return false;
            if(change.commit().moved==0)return false;
            after.commit(p);
            if(row==0)Native950LeaguesGlobal.quickTraps(p);
            if(row==3&&next.rank==4)Native950LeaguesGlobal.veryGoodBaiter(p);
            if(row==3)p.sendMessage("You unlock the title '"+TITLE_NAMES[next.rank-1]+"'.");
            else p.sendMessage("You purchase "+count+" reward"+(count==1?"":"s")+" for "+cost+" hunter marks.");
            clearPending(p,v);refresh(p,v);return true;
        }finally{v.busy=false;}
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(Native950HunterSkills15.handle(p,a))return true; // SKILLS15 hunter: Elnock's Exchange (540)
        if(a.interfaceId()!=FACE||view(p)==null||p.getVarsManager().getValue(5148)!=SHOP)return false;View v=view(p);if(!opened(p)){close(p);return true;}
        if(v.busy||a.itemId()!=-1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!opened(p))return true;
        int component=a.componentId(),op=a.option(),slot=a.slot();
        if(component==64&&op==1&&slot==-1){close(p);return true;}
        if(!unchanged(p,v)){clearPending(p,v);refresh(p,v);return true;}
        if(component==49&&op==1&&slot==-1){clearPending(p,v);return true;}
        if(component==58&&op==1&&slot==-1){purchase(p,v);return true;}
        if(component==99&&op==1&&slot==-1){send(p,Native950Packets.hideInterface(FACE,33,true));v.selected=-1;return true;}
        if(component==23&&slot>=0&&slot<8&&op==1){v.selected=slot;send(p,Native950Packets.runClientScript(1365,ROWS[slot]));refresh(p,v);return true;}
        if(component==22&&slot>=0&&slot<8){request(p,v,slot,op);return true;}
        if(component==118&&slot==-1&&v.selected>=0){request(p,v,v.selected,op);return true;}
        return true;
    }
    public static void tick(Player p){Native950HunterSkills15.tick(p); /* SKILLS15 hunter: imp defenders, Elnock's Exchange */ View v=view(p);if(v==null)return;if(!opened(p)){close(p);return;}
        if(v.settle>0&&--v.settle==0){cards(p);refresh(p,v);}
        else if(!v.busy&&!unchanged(p,v)){clearPending(p,v);refresh(p,v);}
    }
    public static boolean closeModal(Player p){if(Native950HunterSkills15.closeModal(p))return true; /* SKILLS15 hunter */ View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==SHOP){Native950InventionScreens.closeCentral(p,FACE);}}
    private static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    private static void events(Player p,int component,int low,int high,int mask){send(p,Native950Packets.interfaceEvents(FACE,component,low,high,mask));}
    public static boolean handlesItem(int id,String option){return id==LURE&&"Interact".equalsIgnoreCase(option)||id==REPELLENT&&"Activate".equalsIgnoreCase(option);}
    public static void item(Player p,int slot,int id){
        if(!live(p)||slot<0||slot>=28)return;Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=id)return;verify();
        if(id==REPELLENT){Native950HunterBigGame.repel(p,slot);return;}
        if(id!=LURE)return;
        if(Native950HunterBigGame.encounter(p)!=null){p.sendMessage("Leave your current encounter before using a dinosaur lure.");return;}
        List<String> labels=new ArrayList<>();List<Runnable> choices=new ArrayList<>();
        final WorldTile origin=new WorldTile(p);final Channel owner=p.getRealChannel();final Object controller=p.getControlerManager().getControler();
        for(String name:Native950HunterBigGame.dinos().keySet()){
            labels.add(name);choices.add(()->{if(live(p)&&origin.matches(p)&&owner==p.getRealChannel()&&controller==p.getControlerManager().getControler())Native950HunterBigGame.lure(p,slot,item,name);});
        }
        Native950PofDialogue.open(p,Native950PofDialogue.options("Lure which dinosaur herd out of hiding?",labels,choices));
    }
    static boolean consume(Player p,int slot,Item item,int id,java.util.function.BooleanSupplier current){
        if(!live(p)||slot<0||slot>=28||item==null||item.getId()!=id||p.getInventory().getItem(slot)!=item||!Native950ItemState.capture(item).isEmpty()||!current.getAsBoolean())return false;
        Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;
        Native950Containers.EquipmentChange change=c.prepareItemExchange(new int[]{slot},new int[]{id},new int[]{1},new Item[0]);Object controller=p.getControlerManager().getControler();
        if(change.result.moved==0||!p.getControlerManager().canDeleteInventoryItem(id,1))return false;
        return live(p)&&controller==p.getControlerManager().getControler()&&Native950Skilling.containers(p)==c&&p.getInventory().getItem(slot)==item&&current.getAsBoolean()&&change.commit().moved>0;
    }
    public static void verify(){Native950QuestPinFile.verify("/native950/hunter-mark-shop-950.properties");}
}

