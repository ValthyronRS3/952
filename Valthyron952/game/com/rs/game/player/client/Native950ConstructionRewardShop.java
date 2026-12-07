package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Paired950 Estate Agents Shop44447/16102 and earned contract-reward custody. */
public final class Native950ConstructionRewardShop {
    static final int FACE=1594,SHOP=44447;
    static final int[] ROWS={44448,44449,44452,44459,44482,44512,44513,44516};
    static final int[] PRICES={50,150,300,250,250,250,250,250};
    static final int[] ITEMS={51022,-1,-1,51017,51018,51019,51020,51021};
    private static final Object KEY=new Object(),BUSY=new Object();
    private Native950ConstructionRewardShop(){}
    static boolean agent(NPC n){return n!=null&&(Native950ConstructionContracts.isAgent(n.getId())||n.getId()==6715);}
    static boolean near(Player p,NPC n){return Native950HunterMarkShop.live(p)&&agent(n)&&n.isNative950()&&!n.hasFinished()&&!n.isDead()&&World.containsNPC(n)&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3);}
    static int earned(Player p){
        int mask=Native950ConstructionContracts.state(p).ownedRewards;
        if(Native950QuestExchange.owns(p,51022)||Native950ConstructionPlankBox.upgrades(p)>0)mask|=1;
        for(int amount:Native950ConstructionPlankBox.state(p).held)if(amount>0)mask|=1;
        for(int i=0;i<5;i++)if(Native950QuestExchange.owns(p,51017+i))mask|=1<<(i+1);
        return mask;
    }
    public static boolean owned(Player p,int item){int bit=item==51022?0:item>=51017&&item<=51021?item-51016:-1;return bit>=0&&(earned(p)&1<<bit)!=0;}
    static boolean known(Player p){return Native950ConstructionContracts.validSaved(Native950FeatureState.stored(p).get(136))&&Native950ConstructionPlankBox.validSaved(Native950FeatureState.stored(p).get(137));}
    static String refusal(Player p,int row){
        if(row<0||row>=ROWS.length||!known(p))return "Your saved contract rewards cannot be changed.";
        if(row==0&&owned(p,51022)||row>=3&&owned(p,ITEMS[row]))return "You already own this reward.";
        int upgrades=Native950ConstructionPlankBox.upgrades(p);
        if(row==1){if(upgrades>=1)return "You have already unlocked this upgrade.";if(!owned(p,51022))return "You must own a plank box first.";}
        if(row==2){if(upgrades>=2)return "You have already unlocked this upgrade.";if(upgrades!=1)return "You must unlock the first plank box upgrade first.";}
        if(Native950ConstructionContracts.state(p).credits()<PRICES[row])return "You need "+PRICES[row]+" contract credits for that.";
        return null;
    }
    static int row(String what){if("box".equals(what))return 0;if("up1".equals(what))return 1;if("up2".equals(what))return 2;
        for(int i=3;i<ITEMS.length;i++)if(("item:"+ITEMS[i]).equals(what))return i;return -1;}
    static boolean buy(Player p,String what,BooleanSupplier current){return exchange(p,row(what),false,current);}
    static boolean reclaim(Player p,BooleanSupplier current){return exchange(p,0,true,current);}
    static boolean exchange(Player p,int row,boolean reclaim,BooleanSupplier current){
        if(p==null||row<0||row>=ROWS.length||p.getTemporaryAttributtes().containsKey(BUSY)||!current.getAsBoolean()||!known(p))return false;
        String reason=reclaim?(!owned(p,51022)||Native950QuestExchange.owns(p,51022)?"You do not have a lost plank box to reclaim.":null):refusal(p,row);
        if(reason!=null){p.sendMessage(reason);return false;}
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try {
            Native950ConstructionContracts.State state=Native950ConstructionContracts.state(p),next;
            Native950ConstructionPlankBox.State box=Native950ConstructionPlankBox.state(p),nextBox;
            byte[] saved=state.encode(),savedBox=box.encode();
            try{next=Native950ConstructionContracts.State.decode(saved);nextBox=Native950ConstructionPlankBox.State.decode(savedBox);}catch(java.io.IOException invalid){return false;}
            int mask=earned(p);next.ownedRewards=mask;
            if(!reclaim){next.credits-=PRICES[row];if(row==0)next.ownedRewards|=1;else if(row>=3)next.ownedRewards|=1<<(row-2);else nextBox.upgrades=row;}
            Native950FeatureState before=Native950FeatureState.stored(p),after;
            try{after=before.with(136,next.encode());if(row==1||row==2)after=after.with(137,nextBox.encode());}
            catch(IllegalArgumentException full){p.sendMessage("Your saved reward data has no room for this purchase.");return false;}
            Native950Containers containers=Native950Skilling.containers(p);if(containers==null)return false;
            Item[] output=ITEMS[row]<0?new Item[0]:new Item[]{new Item(ITEMS[row])};
            Native950Containers.EquipmentChange change=output.length==0?containers.prepareStateCheck():containers.prepareItemExchange(new int[0],new int[0],new int[0],output);
            if(change.result.moved==0){p.sendMessage("You need a free backpack space for that reward.");return false;}
            WorldTile origin=new WorldTile(p);Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();
            for(Item item:output)if(!p.getControlerManager().canAddInventoryItem(item.getId(),1))return false;
            if(!current.getAsBoolean()||containers!=Native950Skilling.containers(p)||before!=Native950FeatureState.stored(p)||state!=Native950ConstructionContracts.state(p)||box!=Native950ConstructionPlankBox.state(p)
                ||!Arrays.equals(saved,state.encode())||!Arrays.equals(savedBox,box.encode())||mask!=earned(p)||controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!origin.matches(p)
                ||reclaim&&Native950QuestExchange.owns(p,51022)||change.commit().moved==0)return false;
            state.credits=next.credits;state.ownedRewards=next.ownedRewards;box.upgrades=nextBox.upgrades;after.commit(p);
            Native950ConstructionPlankBox.publish(p);
            p.sendMessage(reclaim?"The estate agent returns your plank box.":row==1||row==2?"Your plank box can now hold "+Native950ConstructionPlankBox.capacity(p)+" of each plank.":"You buy the "+Native950Production.name(ITEMS[row])+".");return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    /** Skillcapes and lost boxes are actual Estate agent conversation branches, not reward-shop cards. */
    static void conversation(Player p,NPC n,List<Native950ProductionMenu.Choice> options){
        if(!near(p,n))return;close(p);final WorldTile origin=new WorldTile(p);final Object controller=p.getControlerManager().getControler();final io.netty.channel.Channel channel=p.getRealChannel();
        BooleanSupplier current=()->near(p,n)&&origin.matches(p)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel();
        List<String> labels=new ArrayList<>();List<Runnable> actions=new ArrayList<>();Native950ConstructionCape.rows(p,labels,actions);
        if(!labels.isEmpty())options.add(new Native950ProductionMenu.Choice("Can you tell me about the Construction skillcape?",()->{
            if(!current.getAsBoolean())return;List<Native950ProductionMenu.Choice> capes=new ArrayList<>();
            for(int i=0;i<labels.size();i++){final Runnable action=actions.get(i);capes.add(new Native950ProductionMenu.Choice(labels.get(i),()->{if(current.getAsBoolean())action.run();}));}
            p.getInterfaceManager().getNative950ProductionMenu().openChoices("Which skillcape would you like to purchase?",capes);
        }));
        if(known(p)&&owned(p,51022)&&!Native950QuestExchange.owns(p,51022))options.add(new Native950ProductionMenu.Choice("I've lost my plank box.",()->reclaim(p,current)));
        options.add(new Native950ProductionMenu.Choice("Do you have anything I can buy?",()->{if(current.getAsBoolean())open(p,n);}));
    }
    static final class View {
        final NPC npc;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;final long opened=System.nanoTime();
        int selected=-1,pending=-1,settle=3;byte[] shown;boolean busy;
        View(Player p,NPC n){npc=n;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
    }
    static View view(Player p){Object o=p.getTemporaryAttributtes().get(KEY);return o instanceof View?(View)o:null;}
    static boolean current(Player p,View v){return v!=null&&v==view(p)&&near(p,v.npc)&&v.origin.matches(p)&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getVarsManager().getValue(5148)==SHOP&&Native950InventionScreens.isOpen(p,FACE);}
    static byte[] fingerprint(Player p){byte[] a=Native950ConstructionContracts.state(p).encode(),b=Native950ConstructionPlankBox.state(p).encode(),out=Arrays.copyOf(a,a.length+b.length+1);System.arraycopy(b,0,out,a.length,b.length);out[out.length-1]=(byte)earned(p);return out;}
    static boolean unchanged(Player p,View v){return current(p,v)&&Arrays.equals(v.shown,fingerprint(p));}
    static int status(Player p,int row){if(!known(p))return 2;if(row==0&&owned(p,51022)||row>=3&&owned(p,ITEMS[row])||row>=1&&row<=2&&Native950ConstructionPlankBox.upgrades(p)>=row)return 1;
        if(row==1&&!owned(p,51022)||row==2&&Native950ConstructionPlankBox.upgrades(p)!=1)return 2;return Native950ConstructionContracts.state(p).credits()<PRICES[row]?3:0;}
    static void openNearby(Player p){for(NPC n:World.getNPCs())if(near(p,n)){open(p,n);return;}}
    public static void open(Player p,NPC n){if(!near(p,n))return;verify();Native950DgRewardsUi.close(p);Native950ArchaeologyGuildShop.close(p);Native950PofMarketUi.close(p);Native950SafecrackingShop.close(p);Native950HunterMarkShop.close(p);Native950FarmingGardenUi.close(p);close(p);
        p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950ArchaeologyUi.varp(p,5148,SHOP);Native950ArchaeologyUi.varp(p,5149,Native950ConstructionContracts.state(p).credits());Native950DgRewardsUi.bit(p,27175,1);Native950DgRewardsUi.bit(p,27176,0);
        Native950InventionScreens.openCentral(p,FACE,512,390);View v=new View(p,n);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:new int[]{0,49,58,64,99,118})events(p,c,-1,-1,2);events(p,22,0,7,2);events(p,23,0,7,2);cards(p);refresh(p,v);
    }
    static void cards(Player p){for(int c:new int[]{21,22,23})send(p,Native950Packets.runClientScript(11,FACE<<16|c));for(int i=0;i<ROWS.length;i++)send(p,Native950Packets.runClientScript(3412,SHOP,ROWS[i],FACE<<16|21,FACE<<16|22,FACE<<16|23,4,i));send(p,Native950Packets.runClientScript(11093,1));}
    static void refresh(Player p,View v){v.shown=fingerprint(p);int credits=Native950ConstructionContracts.state(p).credits();Native950ArchaeologyUi.varp(p,5149,credits);send(p,Native950Packets.interfaceText(FACE,30,"Contract credits: "+credits));send(p,Native950Packets.interfaceText(FACE,31,""));
        for(int i=0;i<ROWS.length;i++)send(p,Native950Packets.runClientScript(19889,SHOP,i,ROWS[i],FACE<<16|21,FACE<<16|22,status(p,i),-1,PRICES[i],0,0));
        if(v.selected>=0)send(p,Native950Packets.runClientScript(19889,SHOP,-1,ROWS[v.selected],-1,-1,status(p,v.selected),-1,0,0,1));
    }
    static void clear(Player p,View v){v.pending=-1;send(p,Native950Packets.hideInterface(FACE,34,true));}
    static void request(Player p,View v,int row){if(row<0||row>=ROWS.length||!unchanged(p,v)||status(p,row)!=0)return;v.pending=row;send(p,Native950Packets.runClientScript(11092,SHOP,ROWS[row],1,PRICES[row],0));send(p,Native950Packets.hideInterface(FACE,34,false));}
    static void purchase(Player p,View v){if(v.busy||v.pending<0||!unchanged(p,v)||status(p,v.pending)!=0)return;int row=v.pending;v.busy=true;try{if(exchange(p,row,false,()->unchanged(p,v))&&current(p,v)){clear(p,v);refresh(p,v);}}finally{v.busy=false;}}
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE||view(p)==null||p.getVarsManager().getValue(5148)!=SHOP)return false;View v=view(p);if(!current(p,v)){close(p);return true;}if(v.busy||a.itemId()!=-1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
        int c=a.componentId(),slot=a.slot(),op=a.option();if(op!=1)return true;if(c==64&&slot==-1){close(p);return true;}if(!unchanged(p,v)){clear(p,v);refresh(p,v);return true;}
        if(c==0&&slot==-1){clear(p,v);send(p,Native950Packets.runClientScript(11093,1));return true;}if(c==49&&slot==-1){clear(p,v);return true;}if(c==58&&slot==-1){purchase(p,v);return true;}
        if(c==99&&slot==-1){v.selected=-1;send(p,Native950Packets.hideInterface(FACE,33,true));return true;}if(c==23&&slot>=0&&slot<8){v.selected=slot;send(p,Native950Packets.runClientScript(1365,ROWS[slot]));refresh(p,v);return true;}
        if(c==22&&slot>=0&&slot<8)request(p,v,slot);else if(c==118&&slot==-1&&v.selected>=0)request(p,v,v.selected);return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0){cards(p);refresh(p,v);}else if(!v.busy&&!unchanged(p,v)){clear(p,v);refresh(p,v);}}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(p.getVarsManager().getValue(5148)!=SHOP){close(p);return false;}if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==SHOP){Native950InventionScreens.closeCentral(p,FACE);}}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}static void events(Player p,int child,int lo,int hi,int mask){send(p,Native950Packets.interfaceEvents(FACE,child,lo,hi,mask));}
    public static void verify(){Native950QuestPinFile.verify("/native950/construction-estate-shop-950.properties");}
}
