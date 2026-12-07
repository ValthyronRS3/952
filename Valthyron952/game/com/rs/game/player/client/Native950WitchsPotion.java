package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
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

/** Current ordinary miniquest; the actual cauldron morph proves the ready-to-drink stage2. */
public final class Native950WitchsPotion {
    public static final int QUEST_KEY=264,QUEST_DEFINITION=178,QUEST_VARP=2473,STARTED=1,PREPARED=2,COMPLETE=3;
    public static final int HETTY=307,BETTY=583,RAT=47,TAIL=300,BURNT=2146,COOKED=2142,NEWT=221,ONION=1957;
    private static final Object BUSY=new Object();
    private static Object verifiedStore;
    private static final Set<NPC> DEATHS=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
    private Native950WitchsPotion(){}
    public static int stage(Player p){return Native950QuestProgress.stage(p,QUEST_KEY);}
    static boolean valid(Player p){return stage(p)>=0&&stage(p)<=COMPLETE&&Native950QuestProgress.flags(p,QUEST_KEY)==0;}
    public static int status(Player p){return valid(p)?stage(p)==COMPLETE?2:stage(p)>0?1:0:0;}
    static Native950QuestRegistry.Native950Quest registryEntry(){return new Native950QuestRegistry.Native950Quest(){
        public int key(){return QUEST_KEY;}public int status(Player p){return Native950WitchsPotion.status(p);}
        public boolean start(Player p){return Native950WitchsPotion.start(p);}
        public List<String> journal(Player p){return Native950WitchsPotion.journal(p);}
        public void publish(Player p){Native950WitchsPotion.publish(p);}
        public String rewards(Player p){return "325 Magic XP";}
    };}
    private static boolean start(Player p){
        if(!ready(p)||!valid(p)||stage(p)!=0||!Native950QuestRequirements.met(p,Native950QuestRequirements.definition(QUEST_KEY)))return false;
        verifyCacheBindings();set(p,STARTED);return true;
    }
    private static void set(Player p,int s){Native950QuestProgress.set(p,QUEST_KEY,s,0);publish(p);refreshGuide(p);}
    static final WorldTile HETTY_TILE=new WorldTile(2968,3206,0),BETTY_TILE=new WorldTile(3011,3258,0),
            RAT_TILE=new WorldTile(2955,3204,0),CAULDRON_TILE=new WorldTile(2967,3205,0),ONION_TILE=new WorldTile(2965,3210,0);
    public static void refreshGuide(Player p){
        if(p==null||!valid(p))return;
        int s=stage(p);
        if(s<=0||s>=COMPLETE){Native950QuestGuide.clear(p);return;}
        Native950QuestGuide.aimResolved(p,QUEST_KEY,Native950WitchsPotion::guideTarget);
    }
    static Native950QuestGuide.Target guideTarget(Player p){
        int s=stage(p);
        if(s==PREPARED)
            return Native950QuestGuide.Target.object(CAULDRON_TILE,2024,"Drink from Hetty's cauldron to finish the miniquest.");
        if(s==STARTED){
            if(ordinaryCount(p,TAIL)<1)
                return Native950QuestGuide.Target.npc(RAT_TILE,"Defeat a rat and pick up its tail.",RAT);
            if(ordinaryCount(p,BURNT)<1)
                return Native950QuestGuide.Target.tile(HETTY_TILE,"Burn cooked meat on a fire or range.");
            if(ordinaryCount(p,NEWT)<1)
                return Native950QuestGuide.Target.npc(BETTY_TILE,"Buy an eye of newt from Betty in Port Sarim.",BETTY);
            if(ordinaryCount(p,ONION)<1)
                return Native950QuestGuide.Target.object(ONION_TILE,3366,"Pick an onion north of Rimmington.");
            return Native950QuestGuide.Target.npc(HETTY_TILE,"Give Hetty the four ingredients.",HETTY);
        }
        return null;
    }
    public static void publish(Player p){
        if(p==null||p.getVarsManager()==null||Cache.STORE==null)return;int value=valid(p)?stage(p):0;p.getVarsManager().setVar(QUEST_VARP,value);
        if(p.isNative950()&&p.getRealChannel()!=null&&p.getRealChannel().isActive())p.getRealChannel().write(Native950Packets.varp(QUEST_VARP,value));
    }
    static boolean ready(Player p){return Native950SheepShearer.ready(p);}
    private static boolean role(NPC n){return n!=null&&n.isNative950()&&n.getPlane()==0&&
        (n.getId()==HETTY&&n.getX()>=2963&&n.getX()<=2971&&n.getY()>=3202&&n.getY()<=3209
        ||n.getId()==BETTY&&n.getX()>=3007&&n.getX()<=3016&&n.getY()>=3255&&n.getY()<=3263);}
    /** Talk-to only. Betty's Trade is her real shop (Native950Shops is routed first), which stocks eye of newt at 3 coins. */
    public static boolean handlesNpc(NPC n,int option){return role(n)&&option==1&&"Talk to".equals(n.getNative950MenuOption(option));}
    static boolean near(Player p,NPC n){return ready(p)&&role(n)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()
        &&p.getPlane()==n.getPlane()&&p.withinDistance(n,2)
        &&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new EntityStrategy(n),false)==0&&!RouteFinder.lastIsAlternative();}
    /** True when this exact (id, tile) is a quest NPC {@link #populateRegion} authors. */
    static boolean isAuthoredRow(int npcId,int x,int y,int plane){
        if(plane!=0)return false;
        int[][] rows={{HETTY,2968,3206},{BETTY,3011,3258},{RAT,2955,3204}};
        for(int[] r:rows)if(r[0]==npcId&&r[1]==x&&r[2]==y)return true;
        return false;
    }
    public static int populateRegion(int region){
        int count=0;for(int[] row:new int[][]{{HETTY,2968,3206},{BETTY,3011,3258},{RAT,2955,3204}}){
            WorldTile tile=new WorldTile(row[1],row[2],0);if(region!=tile.getRegionId())continue;verifyCacheBindings();
            boolean exists=false;for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==row[0]&&n.getPlane()==0&&n.withinDistance(tile,8)){exists=true;break;}
            if(exists)continue;if(!World.isFloorFree(0,tile.getX(),tile.getY(),1))throw new IllegalStateException("Witch's Potion NPC tile blocked: "+tile);
            NPC npc=NPC.createNative950Diagnostic(row[0],tile);if(Native950AuthoredSources.placeAuthored(npc,null,0,"witchsPotion"))count++;
        }return count;
    }
    public static void interactNpc(Player p,NPC n,int option){if(!handlesNpc(n,option)||!near(p,n))return;verifyCacheBindings();Native950FaceLock.lock(p,n);p.getDialogueManager().startDialogue(new Native950WitchsPotionDialogue(n));}
    static int ordinaryCount(Player p,int id){
        int count=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==id){
            if(!ordinary(i)||(!Native950CacheItems.definition(id).isStackable()&&i.getAmount()!=1))return 0;
            long total=(long)count+i.getAmount();if(total>Integer.MAX_VALUE)return 0;count=(int)total;
        }return count;
    }
    private static boolean ordinary(Item i){return i!=null&&Native950ItemState.supported(i)&&Native950ItemState.capture(i).isEmpty();}
    static boolean deliver(Player p,NPC n){
        if(!near(p,n)||n.getId()!=HETTY||!valid(p)||stage(p)!=STARTED)return false;
        for(int id:new int[]{TAIL,BURNT,NEWT,ONION})if(ordinaryCount(p,id)<1)return false;
        return exchange(p,new Item[]{new Item(TAIL),new Item(BURNT),new Item(NEWT),new Item(ONION)},new Item[0],
            ()->near(p,n)&&n.getId()==HETTY&&valid(p)&&stage(p)==STARTED,()->set(p,PREPARED));
    }
    static boolean buyEye(Player p,NPC n){
        if(!near(p,n)||n.getId()!=BETTY||ordinaryCount(p,995)<3)return false;
        return exchange(p,new Item[]{new Item(995,3)},new Item[]{new Item(NEWT)},()->near(p,n)&&n.getId()==BETTY,()->{});
    }
    private static boolean cauldron(WorldObject o){return o!=null&&o.getId()==2024&&o.getX()==2967&&o.getY()==3205&&o.getPlane()==0&&o.getType()==11&&o.getRotation()==1;}
    private static boolean onion(WorldObject o){return o!=null&&o.getId()==3366&&o.getType()==10&&"Pick".equals(o.getDefinitions().options[1]);}
    public static boolean accepts(Player p,WorldObject o,int option){return onion(o)&&option==2||cauldron(o)&&option==1&&valid(p)&&stage(p)==PREPARED;}
    public static boolean matches(WorldObject o,int clickedId,Player p){return cauldron(o)&&clickedId==(valid(p)&&stage(p)==PREPARED?14339:14338);}
    private static boolean beside(Player p,WorldObject o){return ready(p)&&o!=null&&World.getRegion(o.getRegionId()).getObjectWithType(o.getPlane(),o.getXInRegion(),o.getYInRegion(),o.getType())==o&&Native950Mining.inReach(p,o);}
    public static void useObject(Player p,WorldObject o,int option){
        if(!accepts(p,o,option)||!beside(p,o))return;verifyCacheBindings();
        if(onion(o)){
            if(exchange(p,new Item[0],new Item[]{new Item(ONION)},()->beside(p,o)&&onion(o),()->{}))p.sendMessage("You pick an onion.");
            else p.sendMessage("Make room in your backpack for the onion.");return;
        }
        if(exchange(p,new Item[0],new Item[0],()->beside(p,o)&&cauldron(o)&&valid(p)&&stage(p)==PREPARED,()->{
            set(p,COMPLETE);p.getSkills().addNative950RewardXp(Skills.MAGIC,325);
        })){p.sendMessage("You drink the potion and gain a little magical knowledge.");Native950QuestRegistry.complete(p,QUEST_KEY);}
    }
    /** Cooked meat used on any verified native cooking station burns even at Cooking120. */
    public static boolean acceptsItem(WorldObject o,int id){return id==COOKED&&Native950Cooking.isCookingObject(o);}
    public static void useItem(Player p,WorldObject o,int slot,int id){
        if(!acceptsItem(o,id)||!beside(p,o)||slot<0||slot>=28)return;
        if(!Native950CooksAssistant.mayUseStation(p,o)){p.sendMessage(Native950CooksAssistant.STATION_REFUSAL);return;}verifyCacheBindings();Item selected=p.getInventory().getItem(slot);
        if(selected==null||selected.getId()!=COOKED||selected.getAmount()!=1||!ordinary(selected)||ordinaryCount(p,COOKED)<1)return;
        if(exchange(p,new Item[]{new Item(COOKED)},new Item[]{new Item(BURNT)},()->beside(p,o)&&p.getInventory().getItem(slot)==selected&&acceptsItem(o,id)&&Native950CooksAssistant.mayUseStation(p,o),()->{},slot,selected))
            p.sendMessage("You deliberately burn the nicely cooked meat."); // SKILLS15 cooking: Burnt meat / Cooking pages: "You deliberately burn the nicely cooked meat"
    }
    public static void worldTick(){DEATHS.removeIf(n->n.hasFinished()||!World.containsNPC(n)||!n.isDead());}
    /** The combat owner calls this once for the credited kill. A quest tail never becomes public. */
    public static FloorItem onNpcDeath(Player p,NPC n){
        if(p==null||n==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||!n.isNative950()||n.getId()!=RAT||!n.isDead()
            ||!World.containsNPC(n)||DEATHS.contains(n)||p.getPlane()!=n.getPlane()||!p.withinDistance(n,32))return null;
        verifyCacheBindings();worldTick();DEATHS.add(n);if(!valid(p)||stage(p)!=STARTED)return null;
        FloorItem floor=World.addGroundItem(new Item(TAIL),new WorldTile(n.getCoordFaceX(n.getSize()),n.getCoordFaceY(n.getSize()),n.getPlane()),p,true,Native950Loot.PRIVATE_SECONDS,2,Native950Loot.PUBLIC_SECONDS,false);
        if(floor!=null)floor.setPublicTransferAllowed(false);return floor;
    }
    /** Inventory identity, quantities and full typed metadata are rechecked after every callback. */
    private static boolean exchange(Player p,Item[] consumed,Item[] produced,BooleanSupplier guard,Runnable commit){
        return exchange(p,consumed,produced,guard,commit,-1,null);
    }
    private static boolean exchange(Player p,Item[] consumed,Item[] produced,BooleanSupplier guard,Runnable commit,int sourceSlot,Item source){
        if(!ready(p)||p.getTemporaryAttributtes().containsKey(BUSY)||!guard.getAsBoolean())return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return false;
        Channel owner=p.getRealChannel();Object dialogue=p.getDialogueManager().getDialogue();int s=stage(p),f=Native950QuestProgress.flags(p,QUEST_KEY);Object controller=p.getControlerManager().getControler();WorldTile origin=new WorldTile(p);Item[] before=p.getInventory().items.getItems().clone();
        int[] ids=new int[28],amounts=new int[28];Native950ItemState[] states=new Native950ItemState[28];
        for(int i=0;i<28;i++)if(before[i]!=null){if(!Native950ItemState.supported(before[i]))return false;ids[i]=before[i].getId();amounts[i]=before[i].getAmount();states[i]=Native950ItemState.capture(before[i]);}
        if(!(sourceSlot>=0?containers.canExchangeSlot(sourceSlot,source,COOKED,1,1,produced):consumed.length==0?(produced.length==0||containers.canReceiveItems(produced)):containers.canExchangeItems(consumed,produced)))return false;
        p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
        try{
            for(Item i:consumed)if(!p.getControlerManager().canDeleteInventoryItem(i.getId(),i.getAmount()))return false;
            for(Item i:produced)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount()))return false;
            if(!ready(p)||p.getRealChannel()!=owner||p.getDialogueManager().getDialogue()!=dialogue||Native950Skilling.containers(p)!=containers||!containers.ownsInventory(p)
                ||stage(p)!=s||Native950QuestProgress.flags(p,QUEST_KEY)!=f||p.getControlerManager().getControler()!=controller||!origin.matches(p)||!guard.getAsBoolean())return false;
            for(int i=0;i<28;i++)if(p.getInventory().getItem(i)!=before[i]||before[i]!=null&&(before[i].getId()!=ids[i]||before[i].getAmount()!=amounts[i]
                ||!Native950ItemState.supported(before[i])||!Native950ItemState.capture(before[i]).equals(states[i])))return false;
            if(!(sourceSlot>=0?containers.exchangeSlot(sourceSlot,source,COOKED,1,1,produced):consumed.length==0?(produced.length==0||containers.receiveItems(produced)):containers.exchangeItems(consumed,produced)))return false;
            commit.run();return true;
        }finally{p.getTemporaryAttributtes().remove(BUSY);}
    }
    public static List<String> journal(Player p){
        if(!valid(p))return Collections.singletonList("This saved miniquest stage is not supported.");
        if(stage(p)==0)return Arrays.asList("Talk to Hetty in her Rimmington house to start Witch's Potion.","She wants four ordinary ingredients for a magical potion.");
        if(stage(p)==PREPARED)return Arrays.asList("Hetty has added my four ingredients to her cauldron.","Drink from the cauldron in her house to finish the miniquest.");
        if(stage(p)==COMPLETE)return Arrays.asList("I drank Hetty's potion and completed the miniquest.","Reward: 325 Magic XP. This miniquest awards no Quest Points.");
        return Arrays.asList("Bring Hetty one rat's tail, burnt meat, eye of newt and onion.","Defeat an ordinary rat after starting; collect its tail from the ground.","Use cooked meat on a fire or range to burn it deliberately.","Betty in Port Sarim sells eyes of newt for 3 coins each.","Pick an onion from the field north of Rimmington. Ingredients must be ordinary and unnoted.");
    }
    public static synchronized void verifyCacheBindings(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Witch's Potion requires the current950 cache");Properties pins=new Properties();
        try(InputStream in=Native950WitchsPotion.class.getResourceAsStream("/native950/witchs-potion-950.properties")){
            if(in==null)throw new IllegalStateException("Missing Witch's Potion pins");pins.load(in);if(pins.size()!=21)throw new IllegalStateException("Incomplete Witch's Potion pins");
            for(String key:pins.stringPropertyNames()){
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing miniquest asset "+key);StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IllegalStateException("Changed miniquest asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Witch's Potion cache verification failed",e);}
        Native950QuestCatalog.Quest q=Native950QuestCatalog.get(QUEST_KEY);
        if(q==null||q.id!=QUEST_DEFINITION||!"Witch's Potion (miniquest)".equals(q.name)||!q.miniquest()||q.points!=0||q.varps.size()!=1||!q.varbits.isEmpty()
            ||!Arrays.equals(q.varps.get(0),new int[]{QUEST_VARP,STARTED,COMPLETE})||!q.skills.isEmpty()||!q.prerequisites.isEmpty()||q.pointRequirement!=0||!"325 Magic XP".equals(q.text(7818)))
            throw new IllegalStateException("Witch's Potion identity/reward changed");
        ObjectDefinitions c=ObjectDefinitions.getObjectDefinitions(2024);
        if(c.configId!=QUEST_VARP||c.configFileId!=-1||!Arrays.equals(c.transforms,new int[]{14338,14338,14339,14338})
            ||!"Drink-from".equals(ObjectDefinitions.getObjectDefinitions(14339).options[0]))throw new IllegalStateException("Witch's Potion cauldron changed");
        int[] ids={HETTY,BETTY,RAT};String[] names={"Hetty","Betty","Rat"};
        for(int i=0;i<ids.length;i++){NPCDefinitions d=NPCDefinitions.getNPCDefinitions(ids[i]);if(d.transformTo!=null||!names[i].equals(d.name))throw new IllegalStateException("Witch's Potion NPC changed");}
        for(int id:new int[]{TAIL,BURNT,COOKED,NEWT,ONION})if(Native950CacheItems.definition(id).noted)throw new IllegalStateException("Noted ingredient binding");
        verifiedStore=Cache.STORE;
    }
}
