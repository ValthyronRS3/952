package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** May2026 passive Ring of Kinship upgrades. The original993 authors all five pages and both confirmations. */
public final class Native950DgRing {
    static final int TAG=216,FACE=993,RING=15707,BYTES=18,RESET_STRUCT=32441;
    public static final int TANK=0,TACTICIAN=1,BERSERKER=2,SNIPER=3,KEEN_EYE=4,DESPERADO=5,
        BLAZER=6,BLASTER=7,BLITZER=8,NECROLORD=9,CONJURER=10,SOULWEAVER=11,MEDIC=12,GATHERER=13,ARTISAN=14;
    static final int[] COST={135,284,595,1250,2625,5514,11578,23157,43998,79196};
    static final int[] BITS={2438,2439,2440,2441,2442,2443,2444,2445,2446,24893,24894,24895,2447,2448,2449};
    static final int[] TABS={32,35,36,38,39},UPGRADE={26,22,19};
    static final String[] NAMES={"Tank","Tactician","Berserker","Sniper","Keen-eye","Desperado","Blazer","Blaster","Blitzer","Necrolord","Conjurer","Soulweaver","Medic","Gatherer","Artisan"};
    static final int[] SKILLER={0,20,23,27,30,33,37,40,43,47,50};
    private static final Object KEY=new Object(),BUSY=new Object();
    private Native950DgRing(){}

    static boolean validSaved(byte[] b){if(b==null||b.length!=BYTES||b[0]!=1||b[16]!=0||(b[17]&255)>1)return false;for(int i=1;i<=15;i++)if((b[i]&255)>10)return false;return true;}
    static byte[] bytes(Player p){return p==null?null:Native950FeatureState.stored(p).get(TAG);}
    static byte[] initial(){byte[] b=new byte[BYTES];b[0]=1;b[17]=1;return b;}
    static byte[] state(Player p){byte[] b=bytes(p);return b==null?initial():validSaved(b)?b:null;}
    public static int tier(Player p,int role){byte[] b=state(p);return b==null||role<0||role>=15?0:b[role+1]&255;}
    public static boolean active(Player p){return p!=null&&p.isNative950()&&Native950DgTasks.inDungeon(p);}
    public static int passiveTier(Player p,int role){return active(p)?tier(p,role):0;}
    public static int skillerPercent(Player p,int role){return role==MEDIC||role==GATHERER||role==ARTISAN?SKILLER[passiveTier(p,role)]:0;}
    // Blaster's chance is documented, but its slow magnitude/duration are not yet established.
    static boolean available(int role){return role>=0&&role<15&&role!=BLASTER;}
    static int resets(byte[] b){return (b[16]&255)<<8|b[17]&255;}
    static int total(byte[] b){int n=0;for(int role=0;role<15;role++)for(int tier=0;tier<(b[role+1]&255);tier++)n+=COST[tier];return n;}
    static int cost(int tier,boolean full){if(tier<0||tier>=10)return 0;int n=0;for(int i=tier;i<(full?10:tier+1);i++)n+=COST[i];return n;}
    static int resetCost(Player p){return Native950DgRewardsShop.warpedDiscount(p)?46500:50000;}
    static int resetStatus(Player p){byte[] b=state(p);return b==null?2:resets(b)>0?1:Native950Dungeoneering.tokens(p)<resetCost(p)?3:0;}
    static boolean buyReset(Player p,java.util.function.BooleanSupplier current){
        if(!ready(p)||resetStatus(p)!=0||!current.getAsBoolean())return false;
        Native950FeatureState before=Native950FeatureState.stored(p);byte[] b=state(p);int tokens=Native950Dungeoneering.tokens(p),price=resetCost(p);
        Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        byte[] next=b.clone();next[17]=1;
        try{Native950FeatureState after=before.with(TAG,next);
            if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG)||!current.getAsBoolean()||!ready(p)||!origin.matches(p)||channel!=p.getRealChannel()
                ||controller!=p.getControlerManager().getControler()||Native950FeatureState.stored(p)!=before||Native950Dungeoneering.tokens(p)!=tokens||resetCost(p)!=price)return false;
            if(!Native950Dungeoneering.changeTokens(p,-price))return false;after.commit(p);return true;
        }catch(IllegalArgumentException full){return false;}
    }
    static void verify(){Native950QuestPinFile.verify("/native950/dg-ring-950.properties");}
    public static boolean handles(int id,String option){return id==RING&&"Passive effects".equalsIgnoreCase(option);}
    static Item selected(Player p,int slot){return slot>=100&&slot-100<Native950Containers.EQUIPMENT_SIZE?p.getEquipment().getItem(slot-100):slot>=0&&slot<28?p.getInventory().getItem(slot):null;}
    static boolean ring(Item i){try{return i!=null&&i.getId()==RING&&i.getAmount()==1&&Native950ItemState.capture(i).isEmpty();}catch(RuntimeException bad){return false;}}
    static boolean ready(Player p){return Native950InventionScreens.live(p)&&Native950Production.Recipe.ready(p)&&Native950Runecrafting.stationary(p)&&!p.isStunned()&&!p.isUnderCombat();}
    static final class View {
        final int slot;final Item ring;final Object channel,controller;final WorldTile origin;
        Native950InventionScreens.Central central;int page=1,role=-1,price,from,to,mode,shownTokens,settle=2;byte[] quoted,shown;
        View(Player p,int s){slot=s;ring=selected(p,s);channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);}
    }
    static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
    static boolean source(Player p,View v){return ready(p)&&v.origin.matches(p)&&v.channel==p.getRealChannel()&&v.controller==p.getControlerManager().getControler()&&selected(p,v.slot)==v.ring&&ring(v.ring)&&state(p)!=null;}
    static boolean owns(Player p,View v){return v.central==Native950InventionScreens.central(p)&&Native950InventionScreens.isOpen(p,FACE);}
    static boolean current(Player p,View v){return v!=null&&view(p)==v&&owns(p,v)&&source(p,v)&&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue();}
    public static boolean open(Player p,int slot){return open(p,slot,()->{});}
    public static boolean open(Player p,int slot,Runnable cleanup){if(p==null||p.getTemporaryAttributtes().containsKey(BUSY)||!ready(p)||!ring(selected(p,slot))||state(p)==null)return false;
        verify();View v=new View(p,slot);p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            Native950InventionScreens.Central previous=Native950InventionScreens.central(p);cleanup.run();if(!source(p,v))return false;p.stopAll();
            if(!source(p,v)||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!Native950InventionScreens.centralFree(p)||Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=previous)return false;
            Native950InventionScreens.openCentral(p,FACE,600,360);v.central=Native950InventionScreens.central(p);p.getTemporaryAttributtes().put(KEY,v);render(p,v);return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}}
    static void render(Player p,View v){byte[] b=state(p);if(b==null)return;for(int i=0;i<15;i++)Native950ArchaeologyUi.varbit(p,BITS[i],b[i+1]&255);
        Native950ArchaeologyUi.varbit(p,43374,v.page);send(p,Native950Packets.runClientScript(3488));
        for(int c:TABS)events(p,c,2);for(int i=0;i<UPGRADE.length;i++)events(p,UPGRADE[i],available((v.page-1)*3+i)?6:0);for(int c:new int[]{41,141,6,7,143,144})events(p,c,2);
        text(p,147,v.page==3?"<col=808080>Unavailable</col>":"Upgrade");
        if(v.page==3)text(p,45,"Blaster upgrades are unavailable until its slow effect is verified.");
        hide(p,139,v.mode!=1);hide(p,3,v.mode!=2);text(p,134,String.format(java.util.Locale.ROOT,"%,d",Native950Dungeoneering.tokens(p)));
        if(v.mode==1){text(p,15,String.format(java.util.Locale.ROOT,"%,d",v.price));}
        if(v.mode==2){int n=resets(b);text(p,11,Integer.toString(n));text(p,9,n==0?"Sorry, you have no remaining resets.":"Reset all passive effects and refund your spent tokens?");hide(p,7,n==0);hide(p,8,n!=0);}
        v.shown=b;v.shownTokens=Native950Dungeoneering.tokens(p);
    }
    static void clear(View v){v.mode=0;v.role=-1;v.quoted=null;v.price=0;}
    public static boolean handle(Player p,InterfaceAction a){View v=view(p);if(v==null||a.interfaceId()!=FACE)return false;if(!owns(p,v)){close(p);return false;}if(!current(p,v)){close(p);return true;}
        if(a.slot()!=-1||a.itemId()!=-1||a.option()<1||a.option()>2||p.getTemporaryAttributtes().containsKey(BUSY))return true;
        int c=a.componentId();boolean upgrade=false;for(int x:UPGRADE)if(x==c)upgrade=true;if(a.option()==2&&!upgrade)return true;
        if(c==141){close(p);return true;}
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
            Native950FeatureState before=Native950FeatureState.stored(p);int tokens=Native950Dungeoneering.tokens(p);int mode=v.mode,page=v.page;byte[] old=state(p);
            if(!p.getControlerManager().processButtonClick(FACE,c,-1,-1,a.option()==1?PacketRepository.ACTION_BUTTON1_PACKET:PacketRepository.ACTION_BUTTON2_PACKET)
                ||!current(p,v)||Native950FeatureState.stored(p)!=before||tokens!=Native950Dungeoneering.tokens(p)||v.mode!=mode||v.page!=page||!Arrays.equals(old,state(p)))return true;
            if(v.mode==1){if(c==144){clear(v);render(p,v);}else if(c==143)commit(p,v,false,before,tokens);return true;}
            if(v.mode==2){if(c==6){clear(v);render(p,v);}else if(c==7)commit(p,v,true,before,tokens);return true;}
            for(int i=0;i<TABS.length;i++)if(c==TABS[i]){v.page=i+1;render(p,v);return true;}
            if(c==41){v.mode=2;v.quoted=old;v.price=total(old);render(p,v);return true;}
            for(int i=0;i<UPGRADE.length;i++)if(c==UPGRADE[i]){int role=(v.page-1)*3+i,from=old[role+1]&255;if(!available(role)){p.sendMessage("Blaster upgrades are unavailable until its slow effect is verified.");return true;}if(from==10)return true;int price=cost(from,a.option()==2);
                if(tokens<price){p.sendMessage("You need "+price+" Dungeoneering tokens to upgrade "+NAMES[role]+".");return true;}
                v.mode=1;v.role=role;v.from=from;v.to=a.option()==2?10:from+1;v.price=price;v.quoted=old;render(p,v);return true;}
            return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}}
    static boolean commit(Player p,View v,boolean reset,Native950FeatureState before,int tokens){byte[] old=state(p);if(old==null||!Arrays.equals(old,v.quoted))return false;byte[] next=old.clone();int delta;
        if(reset){int n=resets(old);if(n==0||total(old)!=(delta=v.price)||(long)tokens+delta>Integer.MAX_VALUE)return false;Arrays.fill(next,1,16,(byte)0);next[16]=(byte)((n-1)>>>8);next[17]=(byte)(n-1);}
        else {if(!available(v.role)||(old[v.role+1]&255)!=v.from||v.to!=v.from+1&&v.to!=10||v.price!=cost(v.from,v.to==10)||tokens<v.price)return false;delta=-v.price;next[v.role+1]=(byte)v.to;}
        try{Native950FeatureState after=before.with(TAG,next);if(!Native950FarmingPlanterPurchase.saveFits(p,after,TAG)||!current(p,v)||Native950FeatureState.stored(p)!=before||Native950Dungeoneering.tokens(p)!=tokens)return false;
            if(!Native950Dungeoneering.changeTokens(p,delta))return false;after.commit(p);Native950AchievementDungeoneering.ring(p);clear(v);render(p,v);return true;
        }catch(IllegalArgumentException full){p.sendMessage("Your passive effects cannot be saved right now.");return false;}}
    public static void close(Player p){if(p==null)return;View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(owns(p,v))Native950InventionScreens.closeCentral(p,FACE);}
    public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}byte[] b=state(p);if(v.mode!=0&&!Arrays.equals(v.quoted,b))clear(v);if(v.settle>0&&--v.settle==0||!Arrays.equals(v.shown,b)||v.shownTokens!=Native950Dungeoneering.tokens(p))render(p,v);}
    static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
    static void text(Player p,int c,String s){send(p,Native950Packets.interfaceText(FACE,c,s));}
    static void hide(Player p,int c,boolean b){send(p,Native950Packets.hideInterface(FACE,c,b));}
    static void events(Player p,int c,int mask){send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,mask));}
}
