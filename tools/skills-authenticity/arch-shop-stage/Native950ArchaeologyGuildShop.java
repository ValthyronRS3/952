package com.rs.game.player.client;

import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Ezreal's authored1594 reward shop, struct34342/enum15883: five qualification tabs. */
public final class Native950ArchaeologyGuildShop {
    static final int FACE=1594,SHOP=34342;
    private static final Object KEY=new Object();
    private Native950ArchaeologyGuildShop(){}
    static final class Offer {
        final int struct,rank,item,cost;final int[] unlock;final boolean unique;
        Offer(int struct,int rank){
            this.struct=struct;this.rank=rank;RS3GeneralRequirementMap def=RS3GeneralRequirementMap.getMap(struct);
            item=def.getIntValue(4851);cost=def.getIntValue(4850);unlock=unlock(struct);
            unique=unlock!=null||item==Native950ArchaeologyGuild.SOIL_BOX||item>=49936&&item<=49945||item==49951;
        }
        int quantity(int option){return option>=1&&option<=4?RS3GeneralRequirementMap.getMap(struct).getIntValue(4853+option):0;}
    }
    private static List<List<Offer>> tabs;
    static synchronized List<List<Offer>> tabs(){
        if(tabs!=null)return tabs;List<List<Offer>> result=new ArrayList<>();result.add(new ArrayList<Offer>());
        ClientScriptMap list=ClientScriptMap.getMap(15883);
        for(int index=0;index<list.getSize();index++){
            int struct=list.getIntValue(index);if(struct==-1){result.add(new ArrayList<Offer>());continue;}
            result.get(result.size()-1).add(new Offer(struct,result.size()));
        }
        if(result.size()!=5)throw new IllegalStateException("Archaeology shop categories changed");
        int count=0;for(List<Offer> rows:result)count+=rows.size();if(count!=38)throw new IllegalStateException("Archaeology shop stock changed");
        tabs=result;return tabs;
    }
    static int[] unlock(int struct){
        int[] structs={34894,35219,35222,34895,35220,4630,35231,35498,35216,35221,4631,35278,51139,4632,35393};
        for(int i=0;i<structs.length;i++)if(structs[i]==struct)return Native950ArchaeologyGuild.UNLOCKS[i];return null;
    }
    static Offer find(int struct){for(List<Offer> rows:tabs())for(Offer row:rows)if(row.struct==struct)return row;return null;}
    static String refusal(Player p,Offer o){
        if(!validProgress(Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_PROGRESS)))return "Your saved Archaeology progress is not available.";
        Native950ArchaeologyState.Progress progress=Native950ArchaeologyState.progress(p);
        if(progress.qualification<o.rank)return "Acquire the "+Native950ArchaeologyGuild.RANKS[o.rank]+" qualification first.";
        if(o.unlock!=null){
            int tier=Native950ArchaeologyGuild.tier(progress,o.unlock[0]);
            if(tier>=o.unlock[1])return "You already own this upgrade.";
            if(tier!=o.unlock[1]-1)return "Buy the preceding upgrade first.";
            if(o.unlock[0]==Native950ArchaeologyGuild.SCREENER&&Native950Invention.requirement(p)!=null)return "Unlock Invention before buying the auto-screener blueprint.";
        }else if(o.unique&&Native950ArchaeologyGuild.owns(p,o.item))return "You already own this item.";
        return null;
    }
    static boolean validProgress(byte[] raw){
        if(raw==null)return true;if(raw.length<26||raw[0]!=1)return false;
        if((raw[1]&255)<1||(raw[1]&255)>5)return false;
        for(int offset:new int[]{2,6,10,22})if(raw[offset]<0)return false;
        int[] limits={3,3,4,3,1,1,3,3};for(int i=0;i<limits.length;i++)if((raw[14+i]&255)>limits[i])return false;
        if(raw.length==26||raw.length==27)return true;
        if(raw.length<77||raw[27]!=1)return false;int team=raw[76]&255;if(team>5)return false;
        int end=77+team;if(raw.length==end)return true;
        return raw.length==end+113&&raw[end]==2;
    }
    static int status(Player p,Offer o){
        Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);
        if(o.unlock!=null&&Native950ArchaeologyGuild.tier(s,o.unlock[0])>=o.unlock[1]||o.unlock==null&&o.unique&&Native950ArchaeologyGuild.owns(p,o.item))return 1;
        if(refusal(p,o)!=null)return 2;return money(p)<o.cost?3:0;
    }
    static int money(Player p){return p.getInventory().getAmountOf(Native950ArchaeologyCollections.CHRONOTES);}
    static long ownership(Player p){long flags=0;int index=0;for(List<Offer> rows:tabs())for(Offer o:rows){if(o.unique&&o.unlock==null&&Native950ArchaeologyGuild.owns(p,o.item))flags|=1L<<index;index++;}return flags;}
    static final class View {
        final NPC npc;final Channel channel;final Object controller;final WorldTile origin;final long opened=System.nanoTime();
        int tab,selected=-1,pending=-1,quantity,settle=3,shownMoney;long shownOwned;byte[] shownState;boolean busy;
        View(Player p,NPC n){npc=n;channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean near(Player p,NPC n){return Native950InventionScreens.live(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isUnderCombat()
        &&n!=null&&n.isNative950()&&!n.hasFinished()&&n.getId()==Native950ArchaeologyGuild.EZREAL&&p.withinDistance(n,3);}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&near(p,v.npc)&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()
        &&v.origin.matches(p)&&Native950InventionScreens.isOpen(p,FACE)&&p.getVarsManager().getValue(5148)==SHOP;}
    static boolean unchanged(Player p,View v){return current(p,v)&&v.shownMoney==money(p)&&v.shownOwned==ownership(p)
        &&Arrays.equals(v.shownState,Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_PROGRESS));}
    public static void open(Player p,NPC n){
        if(!near(p,n))return;verify();p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950ArchaeologyUi.close(p);Native950SafecrackingShop.close(p);Native950HunterMarkShop.close(p);Native950FarmingGardenUi.close(p);
        Native950ArchaeologyUi.varp(p,5148,SHOP);Native950ArchaeologyUi.varp(p,5149,money(p));bit(p,27175,1);bit(p,27176,0);
        Native950InventionScreens.openCentral(p,FACE,640,550);View v=new View(p,n);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:new int[]{0,1,2,3,4,49,58,64,99,118})events(p,c,-1,-1,c==118?30:2);
        for(int tab=0;tab<5;tab++){events(p,buyComponent(tab),0,tabs().get(tab).size()-1,30);events(p,buyComponent(tab)+1,0,tabs().get(tab).size()-1,2);}
        cards(p,v);refresh(p,v);
    }
    static int background(int tab){return ClientScriptMap.getMap(5704).getIntValue(tab+1)&65535;}
    static int buyComponent(int tab){return background(tab)+1;}
    static void cards(Player p,View v){
        for(int tab=0;tab<5;tab++){
            int c=background(tab);for(int component=c;component<c+3;component++)send(p,Native950Packets.runClientScript(11,FACE<<16|component));
            List<Offer> rows=tabs().get(tab);for(int i=0;i<rows.size();i++)send(p,Native950Packets.runClientScript(3412,SHOP,rows.get(i).struct,FACE<<16|c,FACE<<16|c+1,FACE<<16|c+2,4,i));
        }
        send(p,Native950Packets.runClientScript(11093,v.tab+1));
    }
    static void refresh(Player p,View v){
        v.shownMoney=money(p);v.shownOwned=ownership(p);v.shownState=Native950FeatureState.stored(p).get(Native950ArchaeologyState.TAG_PROGRESS);
        Native950ArchaeologyUi.varp(p,5149,v.shownMoney);send(p,Native950Packets.interfaceText(FACE,30,"Chronotes: "+v.shownMoney));send(p,Native950Packets.interfaceText(FACE,31,""));
        for(int tab=0;tab<5;tab++){int c=background(tab);List<Offer> rows=tabs().get(tab);for(int i=0;i<rows.size();i++){
            Offer o=rows.get(i);send(p,Native950Packets.runClientScript(19889,SHOP,i,o.struct,FACE<<16|c,FACE<<16|c+1,status(p,o),-1,o.cost,0,0));}}
        if(v.selected>=0){Offer o=tabs().get(v.tab).get(v.selected);send(p,Native950Packets.runClientScript(19889,SHOP,-1,o.struct,-1,-1,status(p,o),-1,0,0,1));}
    }
    static void clear(Player p,View v){v.pending=-1;v.quantity=0;send(p,Native950Packets.hideInterface(FACE,34,true));bit(p,27176,0);}
    static void request(Player p,View v,int index,int option){
        List<Offer> rows=tabs().get(v.tab);if(index<0||index>=rows.size()||v.busy||!unchanged(p,v))return;
        Offer o=rows.get(index);String why=refusal(p,o);if(why!=null){p.sendMessage(why);return;}
        int count=o.quantity(option);if(count<1||count>50||o.unique&&count!=1||(long)count*o.cost>money(p))return;
        v.pending=index;v.quantity=count;send(p,Native950Packets.runClientScript(11092,SHOP,o.struct,count,count*o.cost,0));send(p,Native950Packets.hideInterface(FACE,34,false));
    }
    static void purchase(Player p,View v){
        if(v==null||v.busy||v.pending<0||!unchanged(p,v))return;Offer o=tabs().get(v.tab).get(v.pending);v.busy=true;
        try{if(buy(p,o,v.quantity,()->unchanged(p,v))){clear(p,v);refresh(p,v);}}finally{v.busy=false;}
    }
    static boolean buy(Player p,Offer o,int count,BooleanSupplier guard){
        if(o==null||count<1||count>50||o.unique&&count!=1||refusal(p,o)!=null||!guard.getAsBoolean())return false;
        long total=(long)count*o.cost;if(total>Integer.MAX_VALUE||total>money(p))return false;int cost=(int)total;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null)return false;
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();int remaining=cost;
        for(int slot=0;slot<28&&remaining>0;slot++){Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=Native950ArchaeologyCollections.CHRONOTES||!Native950ItemState.capture(item).isEmpty())continue;
            int take=Math.min(remaining,item.getAmount());slots.add(slot);ids.add(item.getId());amounts.add(take);remaining-=take;}
        if(remaining!=0)return false;
        Item[] output=o.unlock!=null?new Item[0]:new Item[]{new Item(o.item,count)};
        Native950Containers.EquipmentChange exchange=containers.prepareItemExchange(ints(slots),ints(ids),ints(amounts),output);
        if(exchange.result.moved==0){p.sendMessage("You need more backpack space for that purchase.");return false;}
        Native950FeatureState before=Native950FeatureState.stored(p),after=before;
        if(o.unlock!=null){Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);int tier=o.unlock[1];
            switch(o.unlock[0]){case 0:s.soilTier=tier;break;case 1:s.storageTier=tier;break;case 2:s.mattockTier=tier;break;case 3:s.workbenchTier=tier;break;case 4:s.extraLoadout=tier;break;case 5:s.autoScreener=tier;break;default:return false;}
            try{after=before.with(Native950ArchaeologyState.TAG_PROGRESS,Native950ArchaeologyState.encodeProgress(s));}catch(IllegalArgumentException full){return false;}}
        Channel owner=p.getRealChannel();Object controller=p.getControlerManager().getControler();WorldTile origin=new WorldTile(p);int coins=money(p);long owned=ownership(p);
        for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),amounts.get(i)))return false;
        for(Item item:output)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
        if(!Native950InventionScreens.live(p)||p.getRealChannel()!=owner||p.getControlerManager().getControler()!=controller||!origin.matches(p)
            ||Native950FeatureState.stored(p)!=before||money(p)!=coins||ownership(p)!=owned||refusal(p,o)!=null||!guard.getAsBoolean())return false;
        if(exchange.commit().moved==0)return false;if(after!=before)after.commit(p);
        if(o.unlock!=null&&o.unlock[0]==Native950ArchaeologyGuild.SCREENER)Native950ArchaeologyDevices.discoverBlueprint(p);
        return true;
    }
    static int[] ints(List<Integer> values){int[] result=new int[values.size()];for(int i=0;i<result.length;i++)result[i]=values.get(i);return result;}
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;if(p.getVarsManager().getValue(5148)!=SHOP){close(p);return false;}
        if(!current(p,v)){close(p);return true;}if(v.busy||a.itemId()!=-1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
        int c=a.componentId(),op=a.option(),slot=a.slot();if(c==64&&op==1&&slot==-1){close(p);return true;}
        if(!unchanged(p,v)){clear(p,v);refresh(p,v);return true;}
        if(c>=0&&c<5&&op==1&&slot==-1){v.tab=c;v.selected=-1;clear(p,v);send(p,Native950Packets.hideInterface(FACE,33,true));bit(p,27175,c+1);send(p,Native950Packets.runClientScript(11093,c+1));return true;}
        if(c==49&&op==1&&slot==-1){clear(p,v);return true;}if(c==58&&op==1&&slot==-1){purchase(p,v);return true;}
        if(c==99&&op==1&&slot==-1){v.selected=-1;send(p,Native950Packets.hideInterface(FACE,33,true));return true;}
        if(c==buyComponent(v.tab)+1&&op==1&&slot>=0&&slot<tabs().get(v.tab).size()){v.selected=slot;send(p,Native950Packets.runClientScript(1365,tabs().get(v.tab).get(slot).struct));refresh(p,v);return true;}
        if(c==buyComponent(v.tab)){request(p,v,slot,op);return true;}if(c==118&&slot==-1&&v.selected>=0){request(p,v,v.selected,op);return true;}return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0){cards(p,v);refresh(p,v);}else if(!v.busy&&!unchanged(p,v)){clear(p,v);refresh(p,v);}}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==SHOP)Native950InventionScreens.closeCentral(p,FACE);}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}static void events(Player p,int c,int low,int high,int mask){send(p,Native950Packets.interfaceEvents(FACE,c,low,high,mask));}
    static void bit(Player p,int id,int value){Native950ArchaeologyUi.varbit(p,id,value);}
    public static void verify(){Native950QuestPinFile.verify("/native950/archaeology-guild-shop-950.properties");tabs();}
}
