package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Actual950 Daemonheim shop3440, enum12089: all five authored tabs and their native cards. */
public final class Native950DgRewardsUi {
    static final int FACE=1594,SHOP=3440;
    static final int[] CARDS={21,18,15,12,65};
    private static final Object KEY=new Object();
    private static List<Row> rows;
    private Native950DgRewardsUi(){}
    static final class Row {
        final int tab,slot,struct,item,cost;final int[] quantities=new int[4];final String name;
        Row(String[] s){tab=Integer.parseInt(s[0])-1;slot=Integer.parseInt(s[1]);struct=Integer.parseInt(s[2]);item=Integer.parseInt(s[3]);cost=Integer.parseInt(s[4]);for(int i=0;i<4;i++)quantities[i]=Integer.parseInt(s[5+i]);name=s[9];}
        int project(){return Native950DgRewardPurchases.project(struct);}
        Native950DgRewardsShop.Reward physical(){
            int id=struct==28301?19891:struct==4527?32719:item;
            for(List<Native950DgRewardsShop.Reward> category:Native950DgRewardsShop.stock().values())for(Native950DgRewardsShop.Reward r:category)if(r.item==id)return r;
            return null;
        }
    }
    static synchronized List<Row> rows(){if(rows!=null)return rows;List<Row> out=new ArrayList<>();
        try(InputStream in=Native950DgRewardsUi.class.getResourceAsStream("/native950/dungeoneering-reward-ui-950.tsv")){
            if(in==null)throw new IOException("Missing native Daemonheim rewards");BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));reader.readLine();String line;while((line=reader.readLine())!=null)if(!line.isEmpty())out.add(new Row(line.split("\t",-1)));
        }catch(IOException e){throw new IllegalStateException(e);}if(out.size()!=142)throw new IllegalStateException("Daemonheim cache row count changed");rows=Collections.unmodifiableList(out);return rows;
    }
    static Row row(int tab,int slot){for(Row r:rows())if(r.tab==tab&&r.slot==slot)return r;return null;}
    static Row row(int struct){for(Row r:rows())if(r.struct==struct)return r;return null;}
    static final class View {
        final NPC npc;final Channel owner;final Object controller;final WorldTile origin;final long opened=System.nanoTime();
        int tab,settle=3,quantity;Row selected,pending;long shown,ticks,experienceExpires;boolean busy,experienceInput;
        View(Player p,NPC n){npc=n;owner=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean near(Player p,NPC n){return Native950HunterMarkShop.live(p)&&n!=null&&n.isNative950()&&n.getId()==Native950DgRewardsShop.MARMAROS&&!n.hasFinished()&&!n.isDead()&&World.containsNPC(n)&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3);}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&near(p,v.npc)&&v.owner==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()&&v.origin.matches(p)&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getVarsManager().getValue(5148)==SHOP&&Native950InventionScreens.isOpen(p,FACE);}
    static long fingerprint(Player p){long h=Native950Dungeoneering.tokens(p);h=h*37+Arrays.hashCode(Native950DgRing.bytes(p));h=h*37+Double.doubleToLongBits(p.getSkills().getXp(Skills.DUNGEONEERING));h=h*37+(p.isXpLocked()?1:0);h=h*37+Native950HoardstalkerRingUi.emptySlot(p);h=h*37+Native950DgRewardPurchases.mask(p);h=h*37+(Native950DgRewardsShop.warpedDiscount(p)?1:0);h=h*37+p.getInventory().getAmountOf(Native950DgRewardsShop.WARPED_STONE);for(int i=0;i<Skills.SKILL_NAME.length;i++)h=h*37+p.getSkills().getLevelForXp(i);return h;}
    static boolean unchanged(Player p,View v){return current(p,v)&&v.shown==fingerprint(p);}
    static int cost(Player p,Row r){if(r.struct==Native950DgRing.RESET_STRUCT)return Native950DgRing.resetCost(p);if(r.struct==Native950HoardstalkerRingUi.SHOP_STRUCT)return Native950HoardstalkerRingUi.rechargeCost(p);Native950DgRewardsShop.Reward item=r.physical();return r.project()>=0?Native950DgRewardPurchases.price(p,r.project()):item!=null?Native950DgRewardsShop.price(p,item):r.cost;}
    static int status(Player p,Row r){
        if(r.struct==Native950DgRing.RESET_STRUCT)return Native950DgRing.resetStatus(p);
        if(r.struct==Native950DgExperience.STRUCT)return Native950DgExperience.status(p);
        if(r.struct==Native950HoardstalkerRingUi.SHOP_STRUCT)return Native950HoardstalkerRingUi.rechargeStatus(p);
        if(r.project()>=0){if(Native950DgRewardPurchases.mask(p)<0)return 2;if(Native950DgRewardPurchases.owned(p,r.project()))return 1;if(!Native950DgRewardPurchases.eligible(p,r.project()))return 2;return Native950Dungeoneering.tokens(p)<cost(p,r)?3:0;}
        Native950DgRewardsShop.Reward item=r.physical();if(item==null)return 2;
        if(item.item==47540){if(Native950BossPets.owned(p,4543))return 1;if(!Native950Achievements.complete(p,1616))return 2;}
        if(item.item==43369&&!Native950DgRewardPurchases.owned(p,138))return 2;
        if(item.unique&&Native950QuestExchange.owns(p,item.item))return 1;
        if(item.item==Native950ConstructionProficiency.SCROLL&&Native950ConstructionProficiency.learned(p)||item.item==Native950CraftingPerks.SCROLL&&Native950CraftingPerks.learned(p))return 1;
        for(int[] req:item.requirements)if(p.getSkills().getLevelForXp(req[0])<req[1])return 2;
        if(item.stones>0&&!p.getInventory().containsItem(Native950DgRewardsShop.WARPED_STONE,item.stones)||Native950CraftingGemBags.purchaseRefusal(p,item.item)!=null)return 2;
        return Native950Dungeoneering.tokens(p)<cost(p,r)?3:0;
    }
    public static void open(Player p,NPC npc){if(!near(p,npc))return;verify();Native950SafecrackingShop.close(p);Native950HunterMarkShop.close(p);Native950FarmingGardenUi.close(p);close(p);
        p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
        Native950ArchaeologyUi.varp(p,5148,SHOP);Native950ArchaeologyUi.varp(p,5149,Native950Dungeoneering.tokens(p));bit(p,27175,1);bit(p,27176,0);
        // 640x550 matches other five-tab 1594 shells. Do not paint the 142 cards here: CS2 559 (comp 5 onLoad)
        // sizes the title/Close chrome first; flooding 3412/19889 in the same burst leaves Close at 0x0.
        // tick() settle=3 rebuilds cards after onLoad (same pattern as Hunter Mark / Agility Arena shops).
        Native950InventionScreens.openCentral(p,FACE,640,550);View v=new View(p,npc);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:new int[]{0,1,2,3,4,49,58,64,99,118})events(p,c,-1,-1,c==118?30:2);
        for(int t=0;t<5;t++){int max=0;for(Row r:rows())if(r.tab==t)max=Math.max(max,r.slot);events(p,CARDS[t]+1,0,max,30);events(p,CARDS[t]+2,0,max,2);}
    }
    static void cards(Player p,View v){for(int c:CARDS)for(int n=0;n<3;n++)send(p,Native950Packets.runClientScript(11,FACE<<16|c+n));for(Row r:rows()){int c=CARDS[r.tab];send(p,Native950Packets.runClientScript(3412,SHOP,r.struct,FACE<<16|c,FACE<<16|c+1,FACE<<16|c+2,4,r.slot));}send(p,Native950Packets.runClientScript(11093,v.tab+1));}
    static void refresh(Player p,View v){v.shown=fingerprint(p);Native950ArchaeologyUi.varp(p,5149,Native950Dungeoneering.tokens(p));Native950DgRewardPurchases.publish(p);
        send(p,Native950Packets.interfaceText(FACE,30,"Dungeoneering tokens: "+Native950Dungeoneering.tokens(p)));send(p,Native950Packets.interfaceText(FACE,31,"Warped stones: "+p.getInventory().getAmountOf(Native950DgRewardsShop.WARPED_STONE)));
        for(Row r:rows()){int c=CARDS[r.tab];Native950DgRewardsShop.Reward item=r.physical();send(p,Native950Packets.runClientScript(19889,SHOP,r.slot,r.struct,FACE<<16|c,FACE<<16|c+1,status(p,r),-1,cost(p,r),item==null?0:item.stones,0));}
        if(v.selected!=null)send(p,Native950Packets.runClientScript(19889,SHOP,-1,v.selected.struct,-1,-1,status(p,v.selected),-1,0,0,1));
    }
    static void clear(Player p,View v){Native950DgExperience.cancel(p);v.pending=null;v.quantity=0;send(p,Native950Packets.hideInterface(FACE,34,true));}
    static void request(Player p,View v,Row r,int op){if(r==null||v.busy||op<1||op>4||!unchanged(p,v)||status(p,r)!=0)return;if(r.struct==Native950DgExperience.STRUCT){if(op==1)Native950DgExperience.prompt(p,v);return;}if(v.experienceInput)return;int quantity=r.quantities[op-1];if(quantity<1||r.project()>=0&&quantity!=1||(long)quantity*cost(p,r)>Native950Dungeoneering.tokens(p))return;
        Native950DgRewardsShop.Reward item=r.physical();if(item!=null&&item.unique&&quantity!=1)return;v.pending=r;v.quantity=quantity;
        send(p,Native950Packets.runClientScript(11092,SHOP,r.struct,quantity,quantity*cost(p,r),item==null?0:item.stones*quantity));send(p,Native950Packets.hideInterface(FACE,34,false));
    }
    static boolean purchase(Player p,View v){if(v.busy||v.pending==null||!unchanged(p,v)||status(p,v.pending)!=0)return false;Row r=v.pending;int quantity=v.quantity,tokens=Native950Dungeoneering.tokens(p);v.busy=true;
        try{if(r.struct==Native950DgExperience.STRUCT){if(!Native950DgExperience.buy(p,quantity,()->unchanged(p,v)&&status(p,r)==0))return false;}
            else if(r.struct==Native950DgRing.RESET_STRUCT){if(quantity!=1||!Native950DgRing.buyReset(p,()->unchanged(p,v)&&status(p,r)==0))return false;}
            else if(r.struct==Native950HoardstalkerRingUi.SHOP_STRUCT){if(quantity!=1||!Native950HoardstalkerRingUi.recharge(p,()->unchanged(p,v)&&status(p,r)==0))return false;}
            else if(r.project()>=0){if(quantity!=1||!Native950DgRewardPurchases.buy(p,r.project(),()->unchanged(p,v)))return false;}
            else{Native950DgRewardsShop.Reward item=r.physical();if(item==null)return false;String message=Native950DgRewardsShop.buy(p,item,quantity,()->unchanged(p,v)&&status(p,r)==0);p.sendMessage(message);if(Native950Dungeoneering.tokens(p)==tokens)return false;}
            if(current(p,v)){clear(p,v);refresh(p,v);}return true;
        }finally{v.busy=false;}
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE||view(p)==null||p.getVarsManager().getValue(5148)!=SHOP)return false;View v=view(p);if(!current(p,v)){close(p);return true;}if(v.busy||a.itemId()!=-1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
        int c=a.componentId(),op=a.option(),slot=a.slot();if(c==64&&op==1&&slot==-1){close(p);return true;}if(!unchanged(p,v)){clear(p,v);refresh(p,v);return true;}
        if(c>=0&&c<5&&op==1&&slot==-1){v.tab=c;v.selected=null;clear(p,v);bit(p,27175,c+1);send(p,Native950Packets.hideInterface(FACE,33,true));send(p,Native950Packets.runClientScript(11093,c+1));return true;}
        if(c==49&&op==1&&slot==-1){clear(p,v);return true;}if(c==58&&op==1&&slot==-1){purchase(p,v);return true;}
        if(c==99&&op==1&&slot==-1){send(p,Native950Packets.hideInterface(FACE,33,true));v.selected=null;return true;}
        Row r=row(v.tab,slot);if(c==CARDS[v.tab]+2&&op==1&&r!=null){v.selected=r;send(p,Native950Packets.runClientScript(1365,r.struct));refresh(p,v);return true;}
        if(c==CARDS[v.tab]+1&&r!=null){request(p,v,r,op);return true;}if(c==118&&slot==-1&&v.selected!=null)request(p,v,v.selected,op);return true;
    }
    public static void tick(Player p){View v=view(p);if(v==null)return;v.ticks++;if(v.experienceInput&&v.ticks>=v.experienceExpires)Native950DgExperience.cancel(p);if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0){cards(p,v);refresh(p,v);}else if(!v.busy&&!unchanged(p,v)){clear(p,v);refresh(p,v);}}
    public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(p.getVarsManager().getValue(5148)!=SHOP){close(p);return false;}if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;Native950DgExperience.cancel(p);p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==SHOP){Native950InventionScreens.closeCentral(p,FACE);}}
    static void bit(Player p,int id,int value){p.getVarsManager().setVarBit(id,value);send(p,Native950Packets.varbitSmall(id,value));}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static void events(Player p,int child,int from,int to,int mask){send(p,Native950Packets.interfaceEvents(FACE,child,from,to,mask));}
    public static void verify(){Native950DgRewardsShop.verify();rows();Native950QuestPinFile.verify("/native950/dungeoneering-reward-ui-950.properties");}
}
