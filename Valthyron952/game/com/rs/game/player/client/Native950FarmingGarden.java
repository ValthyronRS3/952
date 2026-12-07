package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import io.netty.channel.Channel;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.function.IntUnaryOperator;

/** Earned Garden of Kharid favour and Farming/Firemaking upgrades, RS3 Wiki 30 September 2026. */
public final class Native950FarmingGarden {
    public static final int TAG=192,CAP=100000,POLLETIX=3340,SYDEKIX=3341;
    public static final int BOUNTIFUL=0,BOUNTIFUL_2=1,SPEEDY=2,QUICK_CENSE=3,MAKES_CENSE=4,BUCKETS=5;
    static final int[] SEEDS={5291,5292,5293,5294,5295,12176,5296,5297,14870,5298,5299,37952,19897,5300,19907,5301,19902,5302,19912,48201,5303,19917,5304,21621};
    static final int[] FAVOUR={10,10,15,15,20,20,25,25,25,30,30,35,30,35,30,35,30,40,30,40,40,30,45,45};
    static final int[] DAILY={5291,5292,5293,5294,5295,12176,5296,5297,14870,5298,5299,5300,5301,5302,48201,5303,5304,21621};
    static final String[] SEED_NAMES={"Guam seed","Marrentill seed","Tarromin seed","Harralander seed","Ranarr seed","Spirit weed seed","Toadflax seed","Irit seed","Wergali seed","Avantoe seed","Kwuarm seed","Bloodweed seed","Erzille seed","Snapdragon seed","Argway seed","Cadantine seed","Ugune seed","Lantadyme seed","Shengo seed","Arbuck seed","Dwarf weed seed","Samaden seed","Torstol seed","Fellstalk seed"};
    static final int[] SEED_COUNTS={1,2,4,7,10},LIVES={3,5,8,12,15},POWER_COST={250,1200,7500,25000},POWER_LEVEL={50,70,90,110};
    static final String[] NAMES={"Bountiful Harvest","Bountiful Harvest 2","Speedy Growth","Quick-cense","Makes-cense","Buckets All the Way Down"};
    static final int[] COSTS={15000,30000,25000,30000,30000,10000};
    static final int[] GOODS={31186,44023,44024,44025,44026,44027,Native950FarmingSandSeed.SAND},PRICES={2000,30000,18000,9000,7500,7500,500};
    static IntUnaryOperator rolls=bound->com.rs.utils.Utils.random(bound);
    private static Object verified;
    private Native950FarmingGarden() { }
    static final class State {
        int favour,day,seed,power,selected,upgrades,outfit;boolean joined,honorary,ask;
        State copy(){State s=new State();s.favour=favour;s.day=day;s.seed=seed;s.power=power;s.selected=selected;s.upgrades=upgrades;s.outfit=outfit;s.joined=joined;s.honorary=honorary;s.ask=ask;return s;}
    }
    static State decode(byte[] data){
        State s=new State();if(data==null)return s;if(data.length<15||data.length>18||data[0]!=data.length-14)return null;
        ByteBuffer b=ByteBuffer.wrap(data);b.get();s.favour=b.getInt();s.day=b.getInt();s.seed=b.getShort()&65535;s.power=b.get()&255;s.selected=b.get()&255;s.upgrades=b.get()&255;int joined=b.get()&255;s.joined=joined==1;s.outfit=b.hasRemaining()?b.get()&255:0;int honorary=b.hasRemaining()?b.get()&255:0;s.honorary=honorary==1;int ask=b.hasRemaining()?b.get()&255:0;s.ask=ask==1;
        if(s.favour<0||s.favour>CAP||s.day<0||s.day>100000||s.power>4||s.selected>s.power||s.upgrades>63||s.outfit>63||joined>1||honorary>1||ask>1||s.ask&&s.power==0)return null;
        if(s.joined?(s.day==0||index(DAILY,s.seed)<0):(s.favour!=0||s.day!=0||s.seed!=0||s.power!=0||s.selected!=0||s.upgrades!=0||s.outfit!=0||s.honorary||s.ask))return null;return s;
    }
    static byte[] encode(State s){
        if(s==null)throw new IllegalArgumentException("Missing Garden state");ByteBuffer b=ByteBuffer.allocate(18);b.put((byte)4).putInt(s.favour).putInt(s.day).putShort((short)s.seed).put((byte)s.power).put((byte)s.selected).put((byte)s.upgrades).put((byte)(s.joined?1:0)).put((byte)s.outfit).put((byte)(s.honorary?1:0)).put((byte)(s.ask?1:0));
        byte[] data=b.array();if(decode(data)==null)throw new IllegalArgumentException("Invalid Garden state");return s.joined?data:null;
    }
    static State state(Player p){return p==null?null:decode(Native950FeatureState.stored(p).get(TAG));}
    static int index(int[] rows,int value){for(int i=0;i<rows.length;i++)if(rows[i]==value)return i;return -1;}
    public static int favour(Player p){State s=state(p);return s==null?0:s.favour;}
    public static boolean unlocked(Player p,int upgrade){State s=state(p);return s!=null&&s.joined&&upgrade>=0&&upgrade<6&&(s.upgrades&(1<<upgrade))!=0;}
    public static boolean ownsTitle(Player p,int struct){State s=state(p);return struct==46642&&s!=null&&s.joined&&s.honorary;}
    static int day(long now){return (int)Math.max(1,Math.min(100000,now/86400000L));}
    /** The daily herb is a soft reset: only a login advances it, never a read or a death. */
    public static void onLogin(Player p){onLogin(p,System.currentTimeMillis());}
    static void onLogin(Player p,long now){State s=state(p);if(s==null||!s.joined||s.day==day(now))return;State n=s.copy();n.day=day(now);n.seed=DAILY[rolls.applyAsInt(DAILY.length)];Native950FeatureState.put(p,TAG,encode(n));}
    static boolean join(Player p){State s=state(p);if(s==null||s.joined||p.getSkills().getLevelForXp(Skills.FARMING)<50)return false;
        State n=s.copy();n.joined=true;n.day=day(System.currentTimeMillis());n.seed=DAILY[rolls.applyAsInt(DAILY.length)];try{Native950FeatureState.put(p,TAG,encode(n));return true;}catch(IllegalArgumentException full){return false;}}
    static int tier(Player p,Native950Farming.Crop c){State s=state(p);return s!=null&&s.joined&&c!=null&&c.type==Native950FarmingPatches.HERB&&index(SEEDS,c.seed)>=0?s.selected:0;}
    static int seedCount(Player p,Native950Farming.Crop c){return SEED_COUNTS[tier(p,c)];}
    static int seedCount(Native950Farming.Plot a){return a==null?1:SEED_COUNTS[Math.min(4,a.plantPower())];}
    /** Only a successful final herb harvest calls this; clearing/death/growth never award favour. */
    static void harvested(Player p,Native950Farming.Plot a){
        State s=state(p);int row=a==null?-1:index(SEEDS,a.seedId);if(s==null||!s.joined||row<0||p.getSkills().getLevelForXp(Skills.FARMING)<50)return;
        int amount=(a.seedId==s.seed?50:FAVOUR[row])*seedCount(a),added=Math.min(amount,CAP-s.favour);if(added<=0)return;
        State n=s.copy();n.favour+=added;Native950FeatureState.put(p,TAG,encode(n));p.sendMessage("You earn "+added+" Crux Eqal favour ("+n.favour+"/100,000).");
    }
    /** The extra produce is independent of the existing giant-ent, outfit and juju rolls. */
    static int extra(Player p,Native950Farming.Crop c,IntUnaryOperator random){
        int t=c.type;boolean vine=c.name().toLowerCase(java.util.Locale.ROOT).contains("grape");
        if(unlocked(p,BOUNTIFUL)&&(t==Native950FarmingPatches.BUSH||t==Native950FarmingPatches.VINE_BUSH||t==Native950FarmingPatches.FRUIT_TREE||t==Native950FarmingPatches.CACTUS||vine))return random.applyAsInt(100)<50?1:0;
        if(unlocked(p,BOUNTIFUL_2)&&!vine&&(t==Native950FarmingPatches.HERB||t==Native950FarmingPatches.VINE_HERB||t==Native950FarmingPatches.ALLOTMENT||t==Native950FarmingPatches.HOPS||t==Native950FarmingPatches.MUSHROOM||t==Native950FarmingPatches.NIGHTSHADE))return random.applyAsInt(100)<7?1:0;return 0;
    }
    static boolean npc(NPC n){return n!=null&&n.isNative950()&&(n.getId()==POLLETIX||n.getId()==SYDEKIX);}
    public static boolean handles(NPC n,int option){if(!npc(n)||option<1||option>5)return false;String text=n.getNative950MenuOption(option);return "Talk to".equals(text)||n.getId()==POLLETIX&&"Daily herb".equals(text)||n.getId()==SYDEKIX&&"Shop".equals(text);}
    static boolean ready(Player p,NPC n){return Native950Production.Recipe.ready(p)&&npc(n)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
        &&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)&&RouteFinder.findRoute(0,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative()
        &&Native950Skilling.containers(p)!=null&&Native950Skilling.containers(p).ownsInventory(p);}
    public static void interact(Player p,NPC n,int option){
        if(!handles(n,option)||!ready(p,n))return;verifyCacheBindings();State s=state(p);if(s==null){p.sendMessage("Your Garden of Kharid progress is unavailable.");return;}
        if(n.getId()==POLLETIX){if(s.joined&&"Daily herb".equals(n.getNative950MenuOption(option))){p.sendMessage("Polletix's daily herb: "+Native950Production.name(s.seed)+". Harvesting it earns 50 favour per seed planted.");return;}p.getDialogueManager().startDialogue(new Introduction(n));return;}
        if(!s.joined){p.sendMessage("Sydekix: I'm too busy right now. Speak to Polletix if you're looking to help out.");return;}
        Native950FarmingGardenUi.open(p,n);
    }
    static String refused(Player p,State s,int row){
        if(s==null||!s.joined)return "Speak to Polletix about helping the druids first.";
        if(row<0||row>22)return "That reward is unavailable.";
        if(row==18&&s.honorary)return "You have already unlocked the honorary druid title.";
        if(row>=19&&planOwned(p,63180+row-19))return "You already own or have learned those furniture plans.";
        if(row==17&&Native950FarmingGardenOutfit.owned(p,s.outfit)==63)return "You already own every Farmer's outfit reward.";
        if(row<4){if(s.power!=row)return s.power>row?"You have already learned that Plant Power tier.":"Learn the preceding Plant Power tier first.";
            if(p.getSkills().getLevelForXp(Skills.FARMING)<POWER_LEVEL[row])return "You need an unboosted Farming level of "+POWER_LEVEL[row]+".";}
        else if(row<10&&(s.upgrades&(1<<(row-4)))!=0)return "You have already learned that upgrade.";
        return s.favour<cost(row)?"You do not have enough Crux Eqal favour.":null;
    }
    static boolean planOwned(Player p,int id){if(Native950ConstructionPlans.learned(p,id))return true;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==id)return true;for(Item[] tab:p.getBank().bankTabs)if(tab!=null)for(Item i:tab)if(i!=null&&i.getId()==id&&i.getAmount()>0)return true;return false;}
    static int cost(int row){return row==18?50000:row>=19?new int[]{5000,2500,7500,7500}[row-19]:row==17?10000:row<4?POWER_COST[row]:row<10?COSTS[row-4]:PRICES[row-10];}
    static String label(int row){return row==18?"Honorary druid":row>=19?Native950Production.name(63180+row-19):row==17?"Random Farmer's outfit piece or hat add-on":row<4?"Plant Power (Tier "+(row+1)+")":row<10?NAMES[row-4]:Native950Production.name(GOODS[row-10]);}
    static boolean buy(Player p,NPC n,int row,java.util.function.BooleanSupplier live){return buy(p,n,row,1,live);}
    static boolean buy(Player p,NPC n,int row,int quantity,java.util.function.BooleanSupplier live){
        if(!ready(p,n)||n.getId()!=SYDEKIX||!live.getAsBoolean())return false;State s=state(p);String why=refused(p,s,row);if(why!=null){p.sendMessage(why);return false;}
        if(quantity<1||quantity>25||quantity>1&&(row<10||row>=17)||(long)cost(row)*quantity>s.favour)return false;
        if(row>=19)return Native950FarmingGardenPlanPurchase.buy(p,n,row,live);
        State next=s.copy();next.favour-=cost(row)*quantity;if(row<4)next.power++;else if(row<10)next.upgrades|=1<<(row-4);else if(row==18)next.honorary=true;
        byte[] before=Native950FeatureState.stored(p).get(TAG);final int ownedBefore=row==17?Native950FarmingGardenOutfit.owned(p,s.outfit):0;
        Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->ready(p,n)&&live.getAsBoolean()&&Arrays.equals(before,Native950FeatureState.stored(p).get(TAG))&&(row!=17||Native950FarmingGardenOutfit.owned(p,s.outfit)==ownedBefore)&&(row<19||!planOwned(p,63180+row-19)));
        int gift=row==17?Native950FarmingGardenOutfit.pick(p,s.outfit):-1;
        if(row==17){if(gift<0)return false;next.outfit=Native950FarmingGardenOutfit.owned(p,s.outfit)|(1<<gift);}
        if(row>=10&&row!=18&&!tx.add(row==17?Native950FarmingGardenOutfit.ITEMS[gift]:row>=19?63180+row-19:GOODS[row-10],quantity)){p.sendMessage("Make room in your backpack for the reward.");return false;}
        if(!tx.commit(TAG,encode(next),true))return false;Native950AchievementFarm.garden(p);p.sendMessage("You purchase "+label(row)+" for "+cost(row)*quantity+" Crux Eqal favour.");return true;
    }
    public static void configure(Player p,WorldObject object){
        State s=state(p);Native950Farming.Plot plot=Native950Farming.plot(p,object);
        if(!Native950Farming.inReach(p,object)||Native950Farming.family(object.getId())!=Native950FarmingPatches.HERB||plot.seedId!=0||!plot.cleared||plot.weeds()!=0)return;
        if(s==null||s.power==0){p.sendMessage("Learn Plant Power from Sydekix to plant multiple herb seeds.");return;}Native950FarmingPlantPowerUi.configure(p,object);
    }
    private abstract static class NpcDialogue extends Dialogue {
        final NPC npc;WorldTile origin;Object controller;Channel channel;
        NpcDialogue(NPC n){npc=n;}
        void anchor(){origin=new WorldTile(player);controller=player.getControlerManager().getControler();channel=player.getRealChannel();}
        boolean live(){return player.getDialogueManager().getDialogue()==this&&ready(player,npc)&&origin.matches(player)&&controller==player.getControlerManager().getControler()&&channel==player.getRealChannel();}
        int choice(int face,int component){return face==1188&&component>=8&&component<=28&&(component-8)%5==0?(component-8)/5:-1;}
        @Override public void finish(){}
    }
    private static final class Introduction extends NpcDialogue {
        Introduction(NPC n){super(n);}
        @Override public void start(){anchor();render();}
        void render(){State s=state(player);if(!live()||s==null){end();return;}if(!s.joined)sendOptionsDialogue("Polletix: Help the Garden of Kharid","What are you doing now?","Bye.");
            else sendOptionsDialogue("Polletix: Garden of Kharid","Can I see the daily herb?","How do I get more favour?","Show my favour balance","Bye.");}
        @Override public void run(int face,int component){if(!live()){end();return;}int c=choice(face,component);if(c<0)return;State s=state(player);if(s==null){end();return;}
            if(!s.joined){if(c!=0){end();return;}if(!join(player)){player.sendMessage("You need an unboosted Farming level of 50 to help Polletix.");end();return;}
                player.sendMessage("Polletix asks you to grow and completely harvest herb patches. Sydekix will teach you techniques in exchange for the favour you earn.");render();return;}
            if(c==0)player.sendMessage("Polletix's daily herb: "+Native950Production.name(s.seed)+". Harvesting it earns 50 favour per seed planted.");
            else if(c==1)player.sendMessage("Finish harvesting a herb patch to earn favour. More planted seeds earn more favour, and the daily herb earns 50 per seed. Clearing a patch earns none.");
            else if(c==2)player.sendMessage("Crux Eqal favour: "+s.favour+" / 100,000.");else{end();return;}render();}
    }
    static synchronized void verifyCacheBindings(){
        if(verified==Cache.STORE&&verified!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Native cache required");
        String[] hashes={"fdc9c4df52a13a40bf5b80ab611abb83a13e14e7702caebd56abe487bb70c77e","3095a501a2e4ab7aa9cb5339ce7bbf45250e590b14fc0503ee4ebef4282375b5"};
        try{for(int i=0;i<2;i++){int id=POLLETIX+i;byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);StringBuilder hash=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",v&255));if(!hashes[i].equals(hash.toString()))throw new IllegalStateException("Changed Garden NPC "+id);}}
        catch(Exception e){throw new IllegalStateException("Changed Garden cache",e);}
        for(int i=0;i<SEEDS.length;i++)if(!Native950Farming.pinned("item",SEEDS[i])||!SEED_NAMES[i].equals(Native950Production.name(SEEDS[i])))throw new IllegalStateException("Changed Garden herb seed "+SEEDS[i]);
        Native950FarmingGardenOutfit.verify();Native950FarmingSandSeed.verify();for(int id:GOODS)if(id!=Native950FarmingSandSeed.SAND&&!Native950Farming.pinned("item",id))throw new IllegalStateException("Changed Garden reward "+id);verified=Cache.STORE;
    }
}
