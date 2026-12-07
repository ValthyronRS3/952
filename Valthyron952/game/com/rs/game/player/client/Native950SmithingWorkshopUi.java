package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/** Authored Artisans' Workshop reward shop43702/2527 on1594; only implemented earned rewards can be bought. */
public final class Native950SmithingWorkshopUi {
    static final int FACE=1594,SHOP=43702;
    static final int[] ROWS={43703,43704,43705,43706,43707,43708,43709,43710,43711,43712,43713,43714,43715,43716,43717,43718,43719,43720,43724,43725,43726,43727};
    static final int[] COSTS={5,15,20,40,60,80,100,30,30,30,30,30,50,100,100,100,1,100,50,100,100,100};
    private static final Object KEY=new Object();
    private Native950SmithingWorkshopUi(){}
    // SKILLS15 smithing: every stock row now has its backend (rows 7-11 Ceremonial Swordsmith, 12-14 cannons, 15 Sword Orders,
    // 16 Sword Polishing Kit item, 19-21 outfits); rows 0-15 use unlock bit = row, rows 19-21 bits 16-18.
    static boolean supported(int row){return row>=0&&row<ROWS.length;}
    static int bit(int row){return row>=0&&row<=15?1<<row:row>=19&&row<=21?1<<(row-3):0;}
    static int previous(int row){return row>=3&&row<7||row>=8&&row<=11||row==13||row==14?1<<(row-1):0;}
    static final String[] NAMES={"Quick repairs","Repair expert","Solemn Smith I","Solemn Smith II","Solemn Smith III","Solemn Smith IV","Solemn Smith V",
            "Ceremonial Swordsmith I","Ceremonial Swordsmith II","Ceremonial Swordsmith III","Ceremonial Swordsmith IV","Ceremonial Swordsmith V",
            "Golden Cannon","Royale Cannon","Restocking Cannon","Ceremonial Sword Orders","Sword Polishing Kit","Luminite Injector","Blacksmith's outfit piece",
            "Necturion Outfit","Invictum Outfit","Aetherium Outfit"};
    static int status(Player p,int row){
        if(row<0||row>=ROWS.length||!supported(row)||!Native950SmithingWorkshop.known(p))return 2;
        if(bit(row)!=0&&Native950SmithingWorkshop.unlocked(p,bit(row))||row==18&&Native950SmithingWorkshop.missingOutfit(p).isEmpty())return 1; // SKILLS15 smithing
        if(previous(row)!=0&&!Native950SmithingWorkshop.unlocked(p,previous(row)))return 2;
        return Native950SmithingWorkshop.respectXp(p)<COSTS[row]*Native950SmithingWorkshop.RESPECT_PER_PERCENT?3:0;
    }
    static boolean near(Player p,NPC n){return Native950QuestExchange.ready(p)&&n!=null&&n.isNative950()&&n.getId()==Native950SmithingWorkshop.EGIL&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&World.containsNPC(n)&&n.getPlane()==p.getPlane()&&p.withinDistance(n,3);}
    static final class View {
        final NPC npc;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;final long opened=System.nanoTime();
        int selected=-1,pending=-1,settle=3;long shown;boolean busy;
        View(Player p,NPC npc){this.npc=npc;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
    }
    static View view(Player p){Object o=p.getTemporaryAttributtes().get(KEY);return o instanceof View?(View)o:null;}
    static boolean current(Player p,View v){return v!=null&&v==view(p)&&near(p,v.npc)&&v.origin.matches(p)&&v.controller==p.getControlerManager().getControler()&&v.channel==p.getRealChannel()&&p.getVarsManager().getValue(5148)==SHOP&&Native950InventionScreens.isOpen(p,FACE);}
    static long fingerprint(Player p){long word=Native950SmithingWorkshop.rewardWord(p);for(int i=0;i<Native950SmithingWorkshop.OUTFIT.length;i++)if(Native950SmithingWorkshop.ownsOutfit(p,Native950SmithingWorkshop.OUTFIT[i]))word|=1L<<(39+i);return word;}
    static boolean unchanged(Player p,View v){return current(p,v)&&v.shown==fingerprint(p);}
    public static void open(Player p,NPC npc){
        if(!near(p,npc))return;verify();Native950AgilityArenaShop.close(p);Native950ConstructionRewardShop.close(p);Native950DgRewardsUi.close(p);Native950ArchaeologyGuildShop.close(p);Native950PofMarketUi.close(p);Native950SafecrackingShop.close(p);Native950HunterMarkShop.close(p);Native950FarmingGardenUi.close(p);close(p);
        p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);Native950ArchaeologyUi.varp(p,5148,SHOP);
        Native950ArchaeologyUi.varp(p,5149,Native950SmithingWorkshop.respectXp(p)/10);Native950DgRewardsUi.bit(p,27175,1);Native950DgRewardsUi.bit(p,27176,0);
        Native950InventionScreens.openCentral(p,FACE,640,520);View v=new View(p,npc);p.getTemporaryAttributtes().put(KEY,v);
        for(int c:new int[]{0,49,58,64,99,118})events(p,c,-1,-1,2);events(p,22,0,ROWS.length-1,2);events(p,23,0,ROWS.length-1,2);cards(p);refresh(p,v);
    }
    static void cards(Player p){for(int c=21;c<=23;c++)send(p,Native950Packets.runClientScript(11,FACE<<16|c));for(int r=0;r<ROWS.length;r++)send(p,Native950Packets.runClientScript(3412,SHOP,ROWS[r],FACE<<16|21,FACE<<16|22,FACE<<16|23,4,r));send(p,Native950Packets.runClientScript(11093,1));}
    static void refresh(Player p,View v){v.shown=fingerprint(p);Native950ArchaeologyUi.varp(p,5149,Native950SmithingWorkshop.respectXp(p)/10);
        send(p,Native950Packets.interfaceText(FACE,30,"Respect: "+Native950SmithingWorkshop.respectPercent(p)+"%"));send(p,Native950Packets.interfaceText(FACE,31,""));
        for(int r=0;r<ROWS.length;r++)send(p,Native950Packets.runClientScript(19889,SHOP,r,ROWS[r],FACE<<16|21,FACE<<16|22,status(p,r),-1,COSTS[r]*1000,0,0));
        if(v.selected>=0)send(p,Native950Packets.runClientScript(19889,SHOP,-1,ROWS[v.selected],-1,-1,status(p,v.selected),-1,0,0,1));
    }
    static void clear(Player p,View v){v.pending=-1;send(p,Native950Packets.hideInterface(FACE,34,true));}
    static void request(Player p,View v,int row){if(row<0||row>=ROWS.length||v.busy||!unchanged(p,v)||status(p,row)!=0)return;v.pending=row;send(p,Native950Packets.runClientScript(11092,SHOP,ROWS[row],1,COSTS[row]*1000,0));send(p,Native950Packets.hideInterface(FACE,34,false));}
    static boolean purchase(Player p,View v){
        if(v.busy||v.pending<0||!unchanged(p,v)||status(p,v.pending)!=0)return false;final int row=v.pending;v.busy=true;
        try{java.util.function.BooleanSupplier guard=()->unchanged(p,v)&&status(p,row)==0;boolean done;
            if(bit(row)!=0)done=Native950SmithingWorkshop.buyUnlock(p,NAMES[row],COSTS[row],bit(row),previous(row),guard); // SKILLS15 smithing: all unlock rows
            else if(row==16)done=Native950SmithingWorkshop.buyItem(p,Native950SmithingWorkshop.SWORD_POLISHING_KIT,COSTS[row],guard); // SKILLS15 smithing
            else if(row==17)done=Native950SmithingWorkshop.buyItem(p,Native950SmithingWorkshop.LUMINITE_INJECTOR,100,guard);
            else if(row==18)done=Native950SmithingWorkshop.buyOutfit(p,guard);else return false;
            if(done&&current(p,v)){clear(p,v);refresh(p,v);}return done;
        }finally{v.busy=false;}
    }
    public static boolean handle(Player p,Native950Actions.InterfaceAction a){
        if(Native950SmithingSkills15Ui.handle(p,a))return true; // SKILLS15 smithing: Blast Furnace interfaces 28/29/30 and the ceremonial sword
        if(a.interfaceId()!=FACE||view(p)==null||p.getVarsManager().getValue(5148)!=SHOP)return false;View v=view(p);if(!current(p,v)){close(p);return true;}if(v.busy||a.itemId()!=-1)return true;
        if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;
        int c=a.componentId(),op=a.option(),slot=a.slot();if(op!=1)return true;if(c==64&&slot==-1){close(p);return true;}if(!unchanged(p,v)){clear(p,v);refresh(p,v);return true;}
        if(c==0&&slot==-1){clear(p,v);send(p,Native950Packets.runClientScript(11093,1));return true;}
        if(c==49&&slot==-1){clear(p,v);return true;}if(c==58&&slot==-1){purchase(p,v);return true;}if(c==99&&slot==-1){v.selected=-1;send(p,Native950Packets.hideInterface(FACE,33,true));return true;}
        if(c==23&&slot>=0&&slot<ROWS.length){v.selected=slot;send(p,Native950Packets.runClientScript(1365,ROWS[slot]));refresh(p,v);return true;}
        if(c==22)request(p,v,slot);else if(c==118&&slot==-1&&v.selected>=0)request(p,v,v.selected);return true;
    }
    public static void tick(Player p){Native950SmithingSkills15Ui.tick(p); /* SKILLS15 smithing */ View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0){cards(p);refresh(p,v);}else if(!v.busy&&!unchanged(p,v)){clear(p,v);refresh(p,v);}}
    public static boolean closeModal(Player p){if(Native950SmithingSkills15Ui.closeModal(p))return true; /* SKILLS15 smithing */ View v=view(p);if(v==null)return false;if(p.getVarsManager().getValue(5148)!=SHOP){close(p);return false;}if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
    public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==SHOP){Native950InventionScreens.closeCentral(p,FACE);}}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}static void events(Player p,int c,int lo,int hi,int mask){send(p,Native950Packets.interfaceEvents(FACE,c,lo,hi,mask));}
    public static void verify(){Native950QuestPinFile.verify("/native950/smithing-workshop-ui-950.properties");}
}
