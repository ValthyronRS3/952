package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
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

/** Current2012 Druidic Ritual. Authored start/completion values; saved server flags for finer steps.
 * The ritual is narrated. This does not pretend to reproduce retail's unverified cinematic. */
public final class Native950DruidicRitual {
    public static final int QUEST_KEY=33,QUEST_DEFINITION=111,QUEST_VARBIT=13366,STARTED=2,COMPLETE=8;
    public static final int KAQEMEEX=455,SANFEW=454,VIAL=229,WATER=23096,WYRMWOOD=23097,FISH=23098,SCALES=23099,OINTMENT=23100;
    public static final int BRIEFED=1,PREPARED=2,RITUAL=4;
    private static final int FISH_VARBIT=13372;
    private static final Object BUSY=new Object();
    private static Object verifiedStore;
    private Native950DruidicRitual() { }
    public static int stage(Player p){return Native950QuestProgress.stage(p,QUEST_KEY);}
    /** The only rows this implementation writes: 0/0, STARTED with any subset of BRIEFED|PREPARED|RITUAL, COMPLETE/0. */
    static boolean legal(int stage,int flags){return stage==0&&flags==0||stage==STARTED&&flags>=0&&(flags&~(BRIEFED|PREPARED|RITUAL))==0||stage==COMPLETE&&flags==0;}
    static boolean valid(Player p){int s=stage(p),f=Native950QuestProgress.flags(p,QUEST_KEY);if(legal(s,f))return true;Native950QuestStates.warnOnce(p,QUEST_KEY,s,f);return false;}
    /** Sub-state bits of a legal in-progress row; a malformed row exposes no sub-state, so no transition can consume it. */
    public static int flags(Player p){return valid(p)&&stage(p)==STARTED?Native950QuestProgress.flags(p,QUEST_KEY):0;}
    /** Pure rule: legal rows follow the cache thresholds; a malformed non-zero row is in progress and never complete. */
    static int status(int stage,int flags){return legal(stage,flags)?stage==COMPLETE?2:stage==STARTED?1:0:Native950QuestStates.unsupportedStatus(stage);}
    public static int status(Player p){int s=stage(p),f=Native950QuestProgress.flags(p,QUEST_KEY);if(!legal(s,f))Native950QuestStates.warnOnce(p,QUEST_KEY,s,f);return status(s,f);}
    /** Varbit 13366 value: the legal stage, or STARTED for a malformed non-zero row so the client never lists it complete. */
    static int publishedStage(int stage,int flags){return legal(stage,flags)?stage:Native950QuestStates.unsupportedPublished(stage,STARTED);}
    static boolean collecting(Player p){return valid(p)&&stage(p)==STARTED&&(flags(p)&BRIEFED)!=0&&(flags(p)&PREPARED)==0;}
    static Native950QuestRegistry.Native950Quest registryEntry(){return new Native950QuestRegistry.Native950Quest(){
        public int key(){return QUEST_KEY;}
        public int status(Player p){return Native950DruidicRitual.status(p);}
        public boolean start(Player p){return Native950DruidicRitual.start(p);}
        public List<String> journal(Player p){return Native950DruidicRitual.journal(p);}
        public void publish(Player p){Native950DruidicRitual.publish(p);}
        public String rewards(Player p){return "250 Herblore XP<br>15 noted grimy guams<br>15 noted eye of newt";}
    };}
    private static boolean start(Player p){
        if(!ready(p)||stage(p)!=0||!valid(p)||!Native950QuestRequirements.met(p,Native950QuestRequirements.definition(QUEST_KEY)))return false;
        verifyCacheBindings();set(p,STARTED,0);return true;
    }
    static final WorldTile KAQEMEEX_TILE=new WorldTile(2925,3484,0),SANFEW_TILE=new WorldTile(2916,3438,0),
            WATER_TILE=new WorldTile(2206,4489,1),FISH_TILE=new WorldTile(2906,3398,0),WYRMWOOD_TILE=new WorldTile(2918,3380,0);
    private static void set(Player p,int stage,int flags){
        Native950QuestProgress.set(p,QUEST_KEY,stage,flags);publish(p);
        p.getVarsManager().setVar(1297,Native950QuestRegistry.questPoints(p));refreshGuide(p);
    }
    public static void refreshGuide(Player p){
        if(p==null||!valid(p))return;
        int s=stage(p);
        if(s<=0||s>=COMPLETE){Native950QuestGuide.clear(p);return;}
        Native950QuestGuide.aimResolved(p,QUEST_KEY,Native950DruidicRitual::guideTarget);
    }
    static Native950QuestGuide.Target guideTarget(Player p){
        int f=flags(p);
        if((f&RITUAL)!=0)return Native950QuestGuide.Target.npc(SANFEW_TILE,"Speak to Sanfew to receive your reward.",SANFEW);
        if((f&PREPARED)!=0)return Native950QuestGuide.Target.npc(SANFEW_TILE,"Speak to Sanfew to finish the ritual.",SANFEW);
        if((f&BRIEFED)==0)return Native950QuestGuide.Target.npc(SANFEW_TILE,"Speak to Sanfew in the house south of the stone circle.",SANFEW);
        if(!has(p,WATER))return Native950QuestGuide.Target.object(WATER_TILE,67045,"Fill a vial with living water in Burthorpe Slayer Cave.");
        if(!has(p,WYRMWOOD))return Native950QuestGuide.Target.npc(WYRMWOOD_TILE,"Take wandering wyrmwood leaves south of Taverley lake.",15107,15108,15109,15110,15111);
        if(!has(p,SCALES))return Native950QuestGuide.Target.object(FISH_TILE,67686,"Catch a stone fish with a coin, then chisel its scales.");
        return Native950QuestGuide.Target.npc(SANFEW_TILE,"Return all three ingredients to Sanfew.",SANFEW);
    }
    public static void publish(Player p){
        if(p==null||p.getVarsManager()==null||Cache.STORE==null)return;
        int current=publishedStage(stage(p),Native950QuestProgress.flags(p,QUEST_KEY));int visible=collecting(p)?1:0;
        p.getVarsManager().setVarBit(QUEST_VARBIT,current);p.getVarsManager().setVarBit(FISH_VARBIT,visible);
        if(p.isNative950()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()){
            p.getRealChannel().write(Native950Packets.varbitSmall(QUEST_VARBIT,current));
            p.getRealChannel().write(Native950Packets.varbitSmall(FISH_VARBIT,visible));
        }
    }
    static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isStunned()&&!p.isNative950ForceMovementActive()
            &&p.getNextForceMovement()==null&&p.getNextWorldTile()==null&&!p.hasWalkSteps()
            &&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static boolean npcRole(NPC n){
        if(n==null||n.getPlane()!=0)return false;
        int id=n.getId();
        if(id==KAQEMEEX)return n.getX()>=2916&&n.getX()<=2933&&n.getY()>=3475&&n.getY()<=3492;
        if(id==SANFEW)return n.getX()>=2910&&n.getX()<=2922&&n.getY()>=3430&&n.getY()<=3445;
        return id>=15107&&id<=15111&&n.getX()>=2908&&n.getX()<=2927&&n.getY()>=3373&&n.getY()<=3387;
    }
    public static boolean handlesNpc(NPC n,int option){
        if(!npcRole(n)||option!=1)return false;
        String expected=n.getId()==KAQEMEEX||n.getId()==SANFEW?"Talk to":"Take-from";
        return expected.equalsIgnoreCase(n.getNative950MenuOption(option));
    }
    static boolean near(Player p,NPC n){return ready(p)&&npcRole(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()
            &&n.getIndex()>=0&&World.getNPCs().get(n.getIndex())==n&&p.getPlane()==n.getPlane()&&p.withinDistance(n,2)
            &&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0;}
    public static void interactNpc(Player p,NPC n,int option){
        if(!handlesNpc(n,option)||!near(p,n))return;verifyCacheBindings();
        if(n.getId()==KAQEMEEX||n.getId()==SANFEW){Native950FaceLock.lock(p,n);p.getDialogueManager().startDialogue(new Native950DruidicDialogue(n));return;}
        if(!collecting(p)){p.sendMessage("Sanfew can tell you whether he needs wandering wyrmwood.");return;}
        if(has(p,WYRMWOOD)){p.sendMessage("You already have wandering wyrmwood for Sanfew.");return;}
        if(exchange(p,new Item[0],new Item[]{new Item(WYRMWOOD)},()->near(p,n)&&collecting(p)&&!has(p,WYRMWOOD),()->{}))
            p.sendMessage("You take some leaves from the wandering wyrmwood.");
        else p.sendMessage("Make room in your backpack for the wyrmwood.");
    }
    static boolean brief(Player p,NPC n){
        if(!near(p,n)||n.getId()!=SANFEW||!valid(p)||stage(p)!=STARTED||(flags(p)&PREPARED)!=0)return false;
        Item[] output=has(p,VIAL)||has(p,WATER)?new Item[0]:new Item[]{new Item(VIAL)};
        if(output.length==0){set(p,STARTED,flags(p)|BRIEFED);return true;}
        return exchange(p,new Item[0],output,()->near(p,n)&&stage(p)==STARTED&&(flags(p)&PREPARED)==0,()->set(p,STARTED,flags(p)|BRIEFED));
    }
    static boolean has(Player p,int id){return p.getInventory().containsItem(id,1);}
    static boolean ingredients(Player p){return has(p,WATER)&&has(p,WYRMWOOD)&&has(p,SCALES);}
    static boolean prepare(Player p,NPC n){
        if(!near(p,n)||n.getId()!=SANFEW||!collecting(p)||!ingredients(p))return false;
        return exchange(p,new Item[]{new Item(WATER),new Item(WYRMWOOD),new Item(SCALES)},new Item[0],
                ()->near(p,n)&&collecting(p),()->set(p,STARTED,BRIEFED|PREPARED));
    }
    static boolean witness(Player p,NPC n){
        if(!near(p,n)||n.getId()!=SANFEW||!valid(p)||stage(p)!=STARTED||(flags(p)&PREPARED)==0)return false;
        set(p,STARTED,BRIEFED|PREPARED|RITUAL);return true;
    }
    static boolean finish(Player p,NPC n){
        if(!near(p,n)||n.getId()!=SANFEW||!valid(p)||stage(p)!=STARTED||flags(p)!=(BRIEFED|PREPARED|RITUAL))return false;
        return exchange(p,new Item[0],new Item[]{new Item(200,15),new Item(222,15)},
                ()->near(p,n)&&stage(p)==STARTED&&flags(p)==7,()->{
                    set(p,COMPLETE,0);p.getSkills().addNative950RewardXp(Skills.HERBLORE,250);
                });
    }
    private static int objectKind(WorldObject o){
        if(o==null||o.getPlane()!=0||o.getType()!=10)return 0;
        if(at(o,67043,2915,3465,3))return 1;
        if(at(o,67044,2220,4531,1))return 2;
        if(at(o,67045,2206,4489,1))return 3;
        if(at(o,67686,2906,3398,0))return 4;
        return 0;
    }
    private static boolean at(WorldObject o,int id,int x,int y,int rotation){return o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getRotation()==rotation;}
    public static boolean accepts(Player p,WorldObject o,int option){int kind=objectKind(o);return option==1&&kind>0&&(kind!=4||collecting(p));}
    public static boolean matches(WorldObject o,int clickedId,Player p){return objectKind(o)==4&&clickedId==67687&&collecting(p);}
    /** The exit's authored object approach mask faces the blocked rock; verified free fixed tile is west. */
    public static WorldTile approach(WorldObject o,int option){
        if(option!=1)return null;int kind=objectKind(o);
        return kind==1?new WorldTile(2919,3466,0):kind==2?new WorldTile(2219,4532,0):null;
    }
    private static boolean beside(Player p,WorldObject o){
        if(!ready(p)||!Native950Mining.current(o))return false;
        WorldTile fixed=approach(o,1);return fixed==null?Native950Mining.inReach(p,o):p.matches(fixed);
    }
    public static void useObject(Player p,WorldObject o,int option){
        if(!accepts(p,o,option)||!beside(p,o))return;verifyCacheBindings();int kind=objectKind(o);
        if(kind<=2){
            WorldTile target=kind==1?new WorldTile(2219,4532,0):new WorldTile(2919,3466,0);
            WorldTile endpoint=kind==1?new WorldTile(2220,4531,0):new WorldTile(2915,3465,0);
            World.getRegion(endpoint.getRegionId(),true);WorldObject paired=World.getObjectWithSlot(endpoint,2);
            if(objectKind(paired)!=(kind==1?2:1)||!World.isFloorFree(0,target.getX(),target.getY(),1)){p.sendMessage("The cave passage is unavailable.");return;}
            p.useStairs(-1,target,0,1);return;
        }
        if(!collecting(p)){p.sendMessage("Ask Sanfew about the ingredients for Druidic Ritual first.");return;}
        if(kind==3){fill(p,o,-1);return;}
        if(has(p,FISH)||has(p,SCALES)){p.sendMessage("You already have the stone fish or its scales.");return;}
        if(!tool(p,307)){p.sendMessage("You need a fishing rod in your backpack or tool belt.");return;}
        long pouch=Native950MoneyPouch.total(p);boolean fromPouch=!has(p,995)&&pouch>0;
        if(exchange(p,fromPouch?new Item[0]:new Item[]{new Item(995)},new Item[]{new Item(FISH)},
                ()->beside(p,o)&&collecting(p)&&tool(p,307)&&!has(p,FISH)&&!has(p,SCALES)
                        &&(!fromPouch||Native950MoneyPouch.total(p)==pouch),
                ()->{if(fromPouch)p.setMoneyPouchValue(pouch-1);}))
            p.sendMessage("You bait the hook with one coin and catch a stone fish.");
        else p.sendMessage("You need one coin in your backpack or money pouch, and room for the stone fish.");
    }
    public static boolean acceptsItem(WorldObject o,int itemId){return objectKind(o)==3&&itemId==VIAL;}
    public static void useItem(Player p,WorldObject o,int slot,int itemId){if(acceptsItem(o,itemId)&&slot>=0&&slot<28)fill(p,o,slot);}
    private static void fill(Player p,WorldObject o,int slot){
        if(!beside(p,o)||!collecting(p)||has(p,WATER))return;
        Item claim=slot>=0?p.getInventory().getItem(slot):null;
        if(slot>=0&&(claim==null||claim.getId()!=VIAL))return;
        if(exchange(p,new Item[]{new Item(VIAL)},new Item[]{new Item(WATER)},
                ()->beside(p,o)&&collecting(p)&&!has(p,WATER)&&(slot<0||p.getInventory().getItem(slot)==claim),()->{},slot,claim))
            p.sendMessage("You fill the vial with untainted living water.");
        else p.sendMessage("You need an empty vial to collect this water.");
    }
    public static boolean handlesItem(int itemId,String option){return itemId==FISH&&"Gather-scales".equalsIgnoreCase(option);}
    public static void openScales(Player p,int slot,int itemId){
        if(!ready(p)||itemId!=FISH||slot<0||slot>=28)return;
        Item item=p.getInventory().getItem(slot);if(item==null||item.getId()!=FISH)return;
        p.getDialogueManager().startDialogue(new Native950DruidicDialogue(slot,item));
    }
    private static boolean tool(Player p,int id){return has(p,id)||Native950Toolbelt.has(p,id);}
    static boolean scales(Player p,int slot,Item claim){
        if(!ready(p)||!collecting(p)||claim==null||claim.getId()!=FISH||p.getInventory().getItem(slot)!=claim||has(p,SCALES)||!tool(p,1755))return false;
        return exchange(p,new Item[]{new Item(FISH)},new Item[]{new Item(SCALES)},
                ()->ready(p)&&collecting(p)&&p.getInventory().getItem(slot)==claim&&!has(p,SCALES)&&tool(p,1755),()->{},slot,claim);
    }
    /** Controller callbacks may lock/move a player or replace inventory/state. Commit only the exact captured claim. */
    private static boolean exchange(Player p,Item[] consumed,Item[] produced,BooleanSupplier guard,Runnable commit){
        return exchange(p,consumed,produced,guard,commit,-1,null);
    }
    private static boolean exchange(Player p,Item[] consumed,Item[] produced,BooleanSupplier guard,Runnable commit,int slot,Item claim){
        if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!guard.getAsBoolean())return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
        Channel owner=p.getRealChannel();int stage=stage(p),flags=flags(p);
        Item[] before=p.getInventory().items.getItems().clone();int[] ids=new int[28],amounts=new int[28];
        for(int i=0;i<28;i++)if(before[i]!=null){ids[i]=before[i].getId();amounts[i]=before[i].getAmount();}
        int claimId=claim==null?-1:claim.getId(),claimAmount=claim==null?0:claim.getAmount();
        if(slot>=0&&(consumed.length!=1||claim==null||consumed[0].getId()!=claimId))return false;
        if(!(slot>=0?containers.canExchangeSlot(slot,claim,claimId,claimAmount,consumed[0].getAmount(),produced)
                :consumed.length==0?containers.canReceiveItems(produced):containers.canExchangeItems(consumed,produced)))return false;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            for(Item i:consumed)if(!p.getControlerManager().canDeleteInventoryItem(i.getId(),i.getAmount()))return false;
            for(Item i:produced)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount()))return false;
            if(!ready(p)||p.getRealChannel()!=owner||Native950Skilling.containers(p)!=containers||!containers.ownsInventory(p)
                    ||stage(p)!=stage||flags(p)!=flags||!guard.getAsBoolean())return false;
            for(int i=0;i<28;i++)if(p.getInventory().getItem(i)!=before[i]||before[i]!=null&&(before[i].getId()!=ids[i]||before[i].getAmount()!=amounts[i]))return false;
            if(!(slot>=0?containers.exchangeSlot(slot,claim,claimId,claimAmount,consumed[0].getAmount(),produced)
                    :consumed.length==0?containers.receiveItems(produced):containers.exchangeItems(consumed,produced)))return false;
            commit.run();return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static List<String> journal(Player p){
        List<String> lines=new ArrayList<>();
        if(!valid(p)){lines.add("This saved quest state is not supported by the current quest implementation.");lines.add("It has been kept unchanged; the quest cannot be advanced, restarted or rewarded from it.");}
        else if(stage(p)==0){lines.add("I have not started this quest.");lines.add("Talk to Kaqemeex at the stone circle north of Taverley.");}
        else if(status(p)==2){lines.add("Quest complete.");lines.add("I helped the druids prepare an ointment of imbalance for their ritual.");lines.add("Reward: 4 Quest Points, 250 Herblore XP, 15 noted grimy guams and 15 noted eye of newt.");}
        else if((flags(p)&RITUAL)!=0){lines.add("The ritual is finished. Speak to Sanfew to receive my reward.");}
        else if((flags(p)&PREPARED)!=0){lines.add("Sanfew has the ingredients. Speak to him to finish the ritual.");}
        else if((flags(p)&BRIEFED)==0){lines.add("Kaqemeex asked me to help Sanfew, in the house south of the stone circle.");}
        else{
            lines.add("Sanfew needs three ingredients for the ointment of imbalance.");
            lines.add((has(p,WATER)?"I have":"I need")+" living water from the spring in Burthorpe Slayer Cave. Take an empty vial.");
            lines.add((has(p,WYRMWOOD)?"I have":"I need")+" wandering wyrmwood from the plants south of Taverley lake.");
            lines.add((has(p,SCALES)?"I have":"I need")+" stone scales. Catch a stone fish with a coin at the sparkling spot west of the lake, then use a chisel.");
            lines.add("Return all three ingredients to Sanfew.");
        }
        return lines;
    }
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Druidic Ritual requires the current950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950DruidicRitual.class.getResourceAsStream("/native950/druidic-ritual-950.properties")){
            if(in==null)throw new IllegalStateException("Missing Druidic Ritual pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing quest asset "+key);
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed quest asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Druidic Ritual cache verification failed",e);}
        Native950QuestCatalog.Quest q=Native950QuestCatalog.get(QUEST_KEY);
        if(q==null||q.id!=QUEST_DEFINITION||!"Druidic Ritual".equals(q.name)||q.points!=4||!q.varps.isEmpty()||q.varbits.size()!=1
                ||!Arrays.equals(q.varbits.get(0),new int[]{QUEST_VARBIT,STARTED,COMPLETE})||!q.skills.isEmpty()||!q.prerequisites.isEmpty()||q.pointRequirement!=0
                ||!"250 Herblore XP".equals(q.text(7818))||!"15 noted guam<br>15 noted eye of newt".equals(q.text(7823)))throw new IllegalStateException("Druidic Ritual identity/reward changed");
        VarBitDefinitions stage=VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT),fish=VarBitDefinitions.getClientVarpBitDefinitions(FISH_VARBIT);
        if(stage.baseVar!=2694||stage.startBit!=0||stage.endBit!=3||fish.baseVar!=2694||fish.startBit!=9||fish.endBit!=9)throw new IllegalStateException("Quest varbit slices changed");
        ObjectDefinitions spot=ObjectDefinitions.getObjectDefinitions(67686);
        if(spot.configFileId!=FISH_VARBIT||!Arrays.equals(spot.transforms,new int[]{-1,67687,-1}))throw new IllegalStateException("Fishing morph changed");
        if(Native950CacheItems.definition(200).certId!=199||Native950CacheItems.definition(222).certId!=221)throw new IllegalStateException("Quest note reward changed");
        verifiedStore=Cache.STORE;
    }
}
