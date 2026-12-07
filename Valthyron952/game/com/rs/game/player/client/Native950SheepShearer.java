package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;

/** February2026 rework: ordinary white wool, 300 CraftingXP, 60 coins and separate 1940 coin claim. */
public final class Native950SheepShearer {
    public static final int QUEST_KEY=263,QUEST_DEFINITION=173,QUEST_VARP=2163,STARTED=1,COMPLETE=21;
    public static final int FRED=758,SHEEP=8876,WOOL=1737,BALL=1759,SHEARS=1735,BONUS_CLAIMED=1;
    private static final Object BUSY=new Object();
    private static final Map<NPC,Object> SHORN=new WeakHashMap<>();
    private static Object verifiedStore;
    private Native950SheepShearer(){}
    public static int stage(Player p){return Native950QuestProgress.stage(p,QUEST_KEY);}
    public static int flags(Player p){return Native950QuestProgress.flags(p,QUEST_KEY);}
    public static int delivered(Player p){return Math.max(0,Math.min(20,stage(p)-STARTED));}
    /** The only rows written: 0..21 with no flags, or COMPLETE with the bonus flag. */
    static boolean legal(int s,int f){return s>=0&&s<=COMPLETE&&(f==0||s==COMPLETE&&f==BONUS_CLAIMED);}
    /** Pure rule: a malformed non-zero row is in progress, never complete, so no bonus or points follow from it. */
    static int status(int s,int f){return legal(s,f)?s==COMPLETE?2:s>0?1:0:Native950QuestStates.unsupportedStatus(s);}
    public static int status(Player p){int s=stage(p),f=flags(p);if(!legal(s,f))Native950QuestStates.warnOnce(p,QUEST_KEY,s,f);return status(s,f);}
    static boolean valid(Player p){int s=stage(p),f=flags(p);if(legal(s,f))return true;Native950QuestStates.warnOnce(p,QUEST_KEY,s,f);return false;}
    static Native950QuestRegistry.Native950Quest registryEntry(){return new Native950QuestRegistry.Native950Quest(){
        public int key(){return QUEST_KEY;}
        public int status(Player p){return Native950SheepShearer.status(p);}
        public boolean start(Player p){return Native950SheepShearer.start(p);}
        public List<String> journal(Player p){return Native950SheepShearer.journal(p);}
        public void publish(Player p){Native950SheepShearer.publish(p);}
        public String rewards(Player p){return "300 Crafting XP<br>60 coins";}
    };}
    private static boolean start(Player p){
        if(!ready(p)||stage(p)!=0||!valid(p)||!Native950QuestRequirements.met(p,Native950QuestRequirements.definition(QUEST_KEY)))return false;
        verifyCacheBindings();set(p,STARTED,0);return true;
    }
    private static void set(Player p,int s,int f){Native950QuestProgress.set(p,QUEST_KEY,s,f);publish(p);refreshGuide(p);}
    static final WorldTile FRED_TILE=new WorldTile(3206,3290,0);
    public static void refreshGuide(Player p){
        if(p==null||!valid(p))return;
        int s=stage(p);
        if(s<=0||s>=COMPLETE){Native950QuestGuide.clear(p);return;}
        Native950QuestGuide.aimResolved(p,QUEST_KEY,Native950SheepShearer::guideTarget);
    }
    static Native950QuestGuide.Target guideTarget(Player p){
        if(stage(p)>=STARTED&&stage(p)<COMPLETE){
            if(ordinaryCount(p,BALL)>0)
                return Native950QuestGuide.Target.npc(FRED_TILE,"Hand balls of wool to Fred the Farmer.",FRED);
            return Native950QuestGuide.Target.npc(FRED_TILE,"Shear sheep and spin wool into balls for Fred.",SHEEP,FRED);
        }
        return null;
    }
    public static void publish(Player p){
        if(p==null||p.getVarsManager()==null||Cache.STORE==null)return;
        int value=valid(p)?stage(p):Native950QuestStates.unsupportedPublished(stage(p),STARTED);p.getVarsManager().setVar(QUEST_VARP,value);
        if(p.isNative950()&&p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(Native950Packets.varp(QUEST_VARP,value));
    }
    static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
        &&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isStunned()&&!p.isNative950ForceMovementActive()
        &&p.getNextForceMovement()==null&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean role(NPC n){return n!=null&&n.isNative950()&&(n.getId()==SHEEP||n.getId()==FRED&&n.getPlane()==0
        &&n.getX()>=3202&&n.getX()<=3210&&n.getY()>=3286&&n.getY()<=3295);}
    public static boolean handlesNpc(NPC n,int option){return role(n)&&option==1&&(n.getId()==FRED?"Talk to":"Shear").equals(n.getNative950MenuOption(option));}
    static boolean near(Player p,NPC n){return ready(p)&&handlesNpc(n,1)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()
        &&p.getPlane()==n.getPlane()&&p.withinDistance(n,2)
        &&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0
        &&!RouteFinder.lastIsAlternative();}
    /** True when this exact (id, tile) is the farmer {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        return npcId==FRED&&plane==0&&x==3206&&y==3290;
    }
    /** Wiki's current Fred anchor is 3206,3290; the paired cache must admit it unchanged. */
    public static int populateRegion(int region){
        WorldTile tile=new WorldTile(3206,3290,0);if(region!=tile.getRegionId())return 0;verifyCacheBindings();
        for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==FRED&&n.getPlane()==0&&n.withinDistance(tile,8))return 0;
        if(!World.isFloorFree(0,tile.getX(),tile.getY()))throw new IllegalStateException("Fred's pinned tile is blocked");
        NPC npc=NPC.createNative950Diagnostic(FRED,tile);return Native950AuthoredSources.placeAuthored(npc,null,0,"sheepShearer")?1:0;
    }
    public static void interactNpc(Player p,NPC n,int option){
        if(!handlesNpc(n,option)||!near(p,n))return;verifyCacheBindings();
        Native950FaceLock.lock(p,n);
        if(n.getId()==FRED){p.getDialogueManager().startDialogue(new Native950SheepShearerDialogue(n));return;}
        shear(p,n);
    }
    private static boolean hasShears(Player p){return Native950Toolbelt.has(p,SHEARS)||ordinaryCount(p,SHEARS)>0;}
    private static void shear(Player p,NPC n){
        if(SHORN.containsKey(n)){p.sendMessage("This sheep's wool is growing back. Wait a moment before shearing it again.");return;}
        if(!hasShears(p)){p.sendMessage("You need shears in your backpack or tool belt.");return;}
        if(!exchange(p,new Item[0],new Item[]{new Item(WOOL)},()->near(p,n)&&n.getId()==SHEEP&&!SHORN.containsKey(n)&&hasShears(p),()->{
            Object token=new Object();SHORN.put(n,token);
            CoresManager.getNative950Scheduler().executeWithDelay(()->{if(SHORN.get(n)==token)SHORN.remove(n);},20);
        })){p.sendMessage("Make room in your backpack for the wool.");return;}
        // Do not assign a guessed shearing sequence or shorn model to modern animaya sheep.
        p.sendMessage("You shear the sheep and collect some wool.");
        Native950AchievementRegionalChains.sheared(p,n);
        Native950PofPerks.haveEwe(p); // BIG8P2 pof: Have Ewe (Many Wool) farm perk
    }
    static int ordinaryCount(Player p,int id){
        int count=0;for(Item item:p.getInventory().items.getItems())if(item!=null&&item.getId()==id){
            if(item.getAmount()!=1||!Native950ItemState.supported(item)||!Native950ItemState.capture(item).isEmpty())return 0;
            count++;
        }return count;
    }
    static boolean deliver(Player p,NPC n){
        if(!near(p,n)||n.getId()!=FRED||!valid(p)||stage(p)<STARTED||stage(p)>=COMPLETE)return false;
        final int count=Math.min(20-delivered(p),ordinaryCount(p,BALL));if(count==0)return false;
        final int next=stage(p)+count;Item[] rewards=next==COMPLETE?new Item[]{new Item(995,60)}:new Item[0];
        return exchange(p,new Item[]{new Item(BALL,count)},rewards,()->near(p,n)&&n.getId()==FRED&&valid(p),()->{
            set(p,next,0);if(next==COMPLETE)p.getSkills().addNative950RewardXp(Skills.CRAFTING,300);
        });
    }
    static boolean claimBonus(Player p,NPC n){
        if(!near(p,n)||n.getId()!=FRED||stage(p)!=COMPLETE||flags(p)!=0)return false;
        return exchange(p,new Item[0],new Item[]{new Item(995,1940)},()->near(p,n)&&n.getId()==FRED&&stage(p)==COMPLETE&&flags(p)==0,
            ()->set(p,COMPLETE,BONUS_CLAIMED));
    }
    /** Inventory identity, quantities and full typed metadata are rechecked after every callback. */
    private static boolean exchange(Player p,Item[] consumed,Item[] produced,BooleanSupplier guard,Runnable commit){
        if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!guard.getAsBoolean())return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
        Channel owner=p.getRealChannel();Object dialogue=p.getDialogueManager().getDialogue();int s=stage(p),f=flags(p);Item[] before=p.getInventory().items.getItems().clone();
        int[] ids=new int[28],amounts=new int[28];Native950ItemState[] states=new Native950ItemState[28];
        for(int i=0;i<28;i++)if(before[i]!=null){if(!Native950ItemState.supported(before[i]))return false;ids[i]=before[i].getId();amounts[i]=before[i].getAmount();states[i]=Native950ItemState.capture(before[i]);}
        if(!(consumed.length==0?containers.canReceiveItems(produced):containers.canExchangeItems(consumed,produced)))return false;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            for(Item i:consumed)if(!p.getControlerManager().canDeleteInventoryItem(i.getId(),i.getAmount()))return false;
            for(Item i:produced)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount()))return false;
            if(!ready(p)||p.getRealChannel()!=owner||p.getDialogueManager().getDialogue()!=dialogue||Native950Skilling.containers(p)!=containers||!containers.ownsInventory(p)
                ||stage(p)!=s||flags(p)!=f||!guard.getAsBoolean())return false;
            for(int i=0;i<28;i++)if(p.getInventory().getItem(i)!=before[i]||before[i]!=null&&(before[i].getId()!=ids[i]||before[i].getAmount()!=amounts[i]
                ||!Native950ItemState.supported(before[i])||!Native950ItemState.capture(before[i]).equals(states[i])))return false;
            if(!(consumed.length==0?containers.receiveItems(produced):containers.exchangeItems(consumed,produced)))return false;
            commit.run();return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static List<String> journal(Player p){
        List<String> lines=new ArrayList<>();
        if(!valid(p)){lines.add("This saved miniquest stage is not supported.");return lines;}
        if(stage(p)==0){lines.add("Talk to Fred the Farmer in his house north of Lumbridge market.");lines.add("He needs 20 balls of ordinary white wool.");}
        else if(stage(p)==COMPLETE){lines.add("Miniquest complete. I delivered 20 balls of wool.");lines.add("Reward: 300 Crafting XP and 60 coins. This miniquest awards no Quest Points.");
            lines.add(flags(p)==0?"Speak to Fred again to collect an additional 1,940 coins.":"I also collected Fred's additional 1,940 coins.");}
        else{lines.add("I have delivered "+delivered(p)+" of 20 balls of wool to Fred.");lines.add("Shear white sheep, then spin the wool on the first floor of Lumbridge Castle.");lines.add("Bring ordinary, unnoted balls of wool. Fred accepts smaller deliveries.");}
        return lines;
    }
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Sheep Shearer requires the current 950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950SheepShearer.class.getResourceAsStream("/native950/sheep-shearer-950.properties")){
            if(in==null)throw new IllegalStateException("Missing Sheep Shearer pins");pins.load(in);
            if(pins.size()!=10)throw new IllegalStateException("Incomplete Sheep Shearer pins");
            for(String key:pins.stringPropertyNames()){
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing miniquest asset "+key);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed miniquest asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Sheep Shearer cache verification failed",e);}
        Native950QuestCatalog.Quest q=Native950QuestCatalog.get(QUEST_KEY);
        if(q==null||q.id!=QUEST_DEFINITION||!"Sheep Shearer (miniquest)".equals(q.name)||!q.miniquest()||q.points!=0||q.varps.size()!=1||!q.varbits.isEmpty()
            ||!Arrays.equals(q.varps.get(0),new int[]{QUEST_VARP,STARTED,COMPLETE})||!q.skills.isEmpty()||!q.prerequisites.isEmpty()||q.pointRequirement!=0
            ||!"300 Crafting XP".equals(q.text(7818))||q.number(887,-1)!=BALL||q.number(949,-1)!=20||q.number(6852,-1)!=995||q.number(6864,-1)!=60)
            throw new IllegalStateException("Sheep Shearer identity/reward changed");
        for(int id:new int[]{FRED,SHEEP}){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(id);if(d.transformTo!=null||d.models==null||d.models.length==0
            ||!(id==FRED?"Fred the Farmer":"Sheep").equals(d.name)||!(id==FRED?"Talk to":"Shear").equals(d.menuOptions[0]))throw new IllegalStateException("Miniquest NPC changed");}
        if(Native950CacheItems.definition(BALL).noted||Native950CacheItems.definition(BALL).isStackable()
            ||Native950CacheItems.definition(1760).certId!=BALL)throw new IllegalStateException("Ordinary wool identity changed");
        verifiedStore=Cache.STORE;
    }
}
