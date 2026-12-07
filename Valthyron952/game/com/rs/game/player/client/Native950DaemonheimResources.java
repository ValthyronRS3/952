package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;

/**
 * Finite resources for the reserved solo chambers. Ten material tiers use the Daemonheim
 * skill tables; the authored chambers supply one tree, rock, pond and cooking range per run.
 * These are chamber resources, not procedural room generation. Legacy solo chambers retain arrowhead-only Smithing; generated high-complexity floors use the native roster.
 */
public final class Native950DaemonheimResources {
    private Native950DaemonheimResources() { }
    static final int FEATHER=17796,FISH_SPOT=2859;
    private static final Map<NPC,Resources> FISH = new IdentityHashMap<>();
    private static final double[] WOOD_XP={35,60,85,115,145,175,210,245,285,330};
    private static final double[] MINE_XP={15,27.5,41,56.5,71,85,100.5,117,131.5,148};
    private static final double[] FIRE_XP={25,44.5,65.6,88.3,112.6,138.5,166,195.1,225.8,258.1};
    private static final double[] COOK_XP={22,41,61,82,103,124,146,168,191,215};
    private static final Set<Integer> ITEMS = new HashSet<>();
    private static boolean verified;
    static {
        ITEMS.add(FEATHER);ITEMS.add(16295);ITEMS.add(15750);ITEMS.add(15751);ITEMS.add(15752);
        for(int tier=0;tier<10;tier++){
            ITEMS.add(17630+2*tier);ITEMS.add(17650+2*tier);ITEMS.add(17682+2*tier);
            ITEMS.add(17797+2*tier);ITEMS.add(18159+2*tier);ITEMS.add(18179+2*tier);ITEMS.add(17885+5*tier);
        }
    }
    public static boolean isDungeonItem(int id){return Native950DgHerblore.isDungeonItem(id)||Native950DgCooking.isDungeonItem(id)||Native950DgFarming.isDungeonItem(id)||Native950DgSmithing.isDungeonItem(id)||Native950DgCrafting.isDungeonItem(id)||Native950DgFletching.isDungeonItem(id)||ITEMS.contains(id)||Native950DgBinds.isDungeonItem(id)||Native950DgLoot.isDungeonItem(id)||Native950DgRunecrafting.isDungeonItem(id);}
    public static boolean isFood(int id){return id>=18159&&id<=18177&&(id-18159)%2==0;}
    /**
     * Cooked dungeon fish, tiers 1-10 (18159..18177): the life points each fish's own wiki page gives
     * ("Heim crab ... heals 200 life points", Red-eye 250, Dusk eel 500, Giant flatfish 750, Short-finned
     * eel 1,000, Web snipper 1,250, Bouldabass 1,500, Salve eel 1,750, Blue crab 2,000, Cave moray 2,250).
     * The legacy Foods rows hold the pre-EoC values, which the old "*10" turned into ten times the heal.
     */
    static final int[] FOOD_HEAL_LP={200,250,500,750,1000,1250,1500,1750,2000,2250};
    private static final String[] FOOD_NAMES={"Heim crab","Red-eye","Dusk eel","Giant flatfish","Short-finned eel","Web snipper","Bouldabass","Salve eel","Blue crab","Cave moray"};
    /** Wiki life points to engine hit points: the engine unit is 10 LP (Player max = Constitution x 10). */
    private static int engineHitpointsFromWikiLifePoints(int lifePoints){
        if(lifePoints%10!=0)throw new IllegalStateException("Dungeon food heals are whole engine units");
        return lifePoints/10;
    }
    /** Called by the skillingfix pin check: the ten pinned fish must still be these names. */
    static void verifyFoodIdentities(){
        for(int tier=0;tier<10;tier++){
            com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(18159+2*tier);
            if(d==null||!FOOD_NAMES[tier].equals(d.getName())||d.inventoryOptions==null||!"Eat".equals(d.inventoryOptions[0]))
                throw new IllegalStateException("Dungeon food identity changed: "+(18159+2*tier));
        }
    }
    static int required(int tier){return Math.max(1,10*tier);}
    private static int tier(Player p,int skill){return Math.min(9,p.getSkills().getLevel(skill)/10);}
    static final class Resources {
        final Player owner;final Native950Dungeoneering.Run run;
        /** big8: the generated floor whose party shares these nodes, or null for a reserved chamber. */
        final Native950DgFloor floor;
        final List<WorldObject> objects=new ArrayList<>();
        WorldObject tree,rock,range,pond;NPC fish;
        final int woodTier,oreTier,fishTier;
        int branches=5,ores=5,fishes=14,rangeTier=-1;boolean feathersGranted;
        Resources(Player p,Native950Dungeoneering.Run run){
            owner=p;this.run=run;floor=null;
            woodTier=Math.min(tier(p,Skills.WOODCUTTING),tier(p,Skills.FIREMAKING));
            oreTier=Math.min(tier(p,Skills.MINING),tier(p,Skills.SMITHING));
            fishTier=Math.min(tier(p,Skills.FISHING),tier(p,Skills.COOKING));
        }
        /** big8: one generated-floor room's nodes, with the tiers the floor rolled. */
        Resources(Native950DgFloor floor,int woodTier,int oreTier,int fishTier){
            owner=null;run=null;this.floor=floor;this.woodTier=woodTier;this.oreTier=oreTier;this.fishTier=fishTier;
        }
    }
    /** big8: generated-floor nodes (spawned trees, rocks and fishing spots) and each floor's starting-room facilities. */
    private static final Map<WorldObject,Resources> FLOOR_NODES=new IdentityHashMap<>();
    private static final Map<Native950DgFloor,Resources> FLOOR_FACILITIES=new IdentityHashMap<>();
    /** Places a tree/rock at a clear tile of a floor room and registers it for the party. */
    static WorldObject floorNode(Native950DgFloor floor,Resources r,int id,WorldTile tile){
        verifyCacheBindings();
        WorldObject object=new WorldObject(id,10,0,tile);World.spawnObject(object);
        r.objects.add(object);FLOOR_NODES.put(object,r);return object;
    }
    static void floorFish(Native950DgFloor floor,Resources r,WorldTile tile){
        r.fish=NPC.createNative950(FISH_SPOT,tile,1);
        World.addNative950Npc(r.fish);World.updateEntityRegion(r.fish);
        Native950World.getInstance().nativeNpcs().add(r.fish);FISH.put(r.fish,r);
    }
    static void retireFloor(Native950DgFloor floor){
        FLOOR_NODES.entrySet().removeIf(e->e.getValue().floor==floor);
        FLOOR_FACILITIES.remove(floor);
        for(java.util.Iterator<Map.Entry<NPC,Resources>> i=FISH.entrySet().iterator();i.hasNext();){
            Map.Entry<NPC,Resources> e=i.next();if(e.getValue().floor!=floor)continue;
            NPC n=e.getKey();Native950World.getInstance().nativeNpcs().remove(n);if(!n.hasFinished())World.removeNative950Npc(n);i.remove();
        }
    }
    static void spawn(Player p,Native950Dungeoneering.Run run){
        if(run.complexity!=Native950DungeoneeringRewards.COMPLEXITY_HIGH)return;
        verifyCacheBindings();
        Resources r=new Resources(p,run);run.resources=r;
        // Locate clear interior footprints instead of replacing cached scenery or blocking the exit.
        r.range=place(r,49971,2);r.tree=place(r,49705+2*r.woodTier,1);
        r.rock=place(r,49766+2*r.oreTier,1);r.pond=place(r,49922,1);
        r.fish=NPC.createNative950(FISH_SPOT,new WorldTile(r.pond),1);
        World.addNative950Npc(r.fish);World.updateEntityRegion(r.fish);
        Native950World.getInstance().nativeNpcs().add(r.fish);FISH.put(r.fish,r);
    }
    private static WorldObject place(Resources r,int id,int size){
        int y0=Native950Dungeoneering.ROOM_Y[r.run.room];
        for(int x=114;x<=124-size;x++)for(int y=y0+2;y<=y0+13-size;y++){
            WorldTile tile=new WorldTile(x,y,0);boolean clear=true;
            for(int dx=-1;dx<=size;dx++)for(int dy=-1;dy<=size;dy++)
                if(!World.isFloorFree(0,x+dx,y+dy,1))clear=false;
            if(!clear||Math.abs(x-119)<=1&&Math.abs(y-(y0+7))<=1)continue;
            for(int[] guard:new int[][]{{115,y0+2},{119,y0+2},{115,y0+9}})
                if(x<=guard[0]+1&&x+size>guard[0]&&y<=guard[1]+1&&y+size>guard[1])clear=false;
            if(!clear)continue;
            WorldObject object=new WorldObject(id,10,0,tile);
            World.spawnObject(object);r.objects.add(object);return object;
        }
        throw new IllegalStateException("No clear Daemonheim resource footprint for "+id+" in room "+r.run.room);
    }
    static void retire(Player p,Native950Dungeoneering.Run run){
        Resources r=run.resources;if(r!=null){
            FISH.remove(r.fish);
            if(r.fish!=null){Native950World.getInstance().nativeNpcs().remove(r.fish);if(!r.fish.hasFinished())World.removeNative950Npc(r.fish);}
            for(WorldObject object:r.objects){WorldObject live=World.getObjectWithSlot(object,2);if(live!=null)World.removeObject(live);}
            run.resources=null;
        }
        purge(p);
    }
    /** Dungeon-only items never enter a persisted outside backpack, even after an interrupted run. */
    public static void purge(Player p){
        if(p==null||!p.isNative950())return;
        for(int slot=0;slot<28;slot++){
            Item item=p.getInventory().getItem(slot);
            if(item!=null&&isDungeonItem(item.getId()))p.getInventory().items.set(slot,null);
        }
        boolean changed=false;
        for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++){
            Item item=p.getEquipment().getItem(slot);
            if(item!=null&&isDungeonItem(item.getId())){p.getEquipment().getItems().set(slot,null);changed=true;}
        }
        if(changed)p.getAppearence().generateAppearenceData();
    }
    private static Resources resources(Player p){
        if(p==null||!p.isNative950())return null;
        Native950Dungeoneering.Run run=Native950Dungeoneering.run(p);
        return run==null?null:run.resources;
    }
    private static boolean usable(Player p,Resources r){
        if(r!=null&&r.floor!=null)return Native950DgFloor.of(p)==r.floor&&r.floor.contains(p)&&Native950Dungeoneering.usable(p)
                &&p.getNextWorldTile()==null&&!p.hasTeleported()&&!p.isUnderCombat();
        return r!=null&&r.owner==p&&Native950Dungeoneering.run(p)==r.run&&Native950Dungeoneering.usable(p)
                &&Native950Dungeoneering.inRoom(p,r.run.room)&&p.getNextWorldTile()==null
                &&!p.hasTeleported()&&!p.isUnderCombat();
    }
    public static boolean handlesObject(WorldObject object,int option){
        if(object==null||option!=1||!Native950Dungeoneering.inAnyRoom(object))return false;
        int id=object.getId();
        return id>=49705&&id<=49723&&(id-49705)%2==0||id>=49766&&id<=49784&&(id-49766)%2==0
                ||id>=49971&&id<=49991||id==50191||id>=50195&&id<=50197;
    }
    static void object(Player p,WorldObject object,int option){
        if(Native950DgSmithing.handles(object,option)){Native950DgSmithing.open(p,object,-1);return;}
        Resources r=FLOOR_NODES.get(object);
        Native950DgFloor floor=Native950DgFloor.at(object);
        if(r==null&&floor!=null){
            // big8: the starting room's furnace and anvils serve the whole party (high complexity only).
            if(!floor.high){p.sendMessage("The dungeon's facilities are only available on high complexity.");return;}
            if(object.getId()>=49971&&object.getId()<=49991){
                if(World.getObjectWithType(object,object.getType())!=object)return;
                r=new Resources(floor,0,0,0);r.range=object;
                r.rangeTier=object.getId()==49971?-1:(object.getId()-(object.getId()>=49982?49982:49972));
                FLOOR_NODES.put(object,r);
            }else r=FLOOR_FACILITIES.computeIfAbsent(floor,f->new Resources(f,0,0,0));
        }
        if(r==null)r=resources(p);
        if(!usable(p,r)||!Native950Mining.current(object)||!Native950Mining.inReach(p,object)){
            p.sendMessage("These resources belong to the adventurer running this high-complexity chamber.");return;
        }
        int id=object.getId();
        if(same(object,r.tree)){start(p,r,object,null,0,r.woodTier);return;}
        if(same(object,r.rock)){start(p,r,object,null,1,r.oreTier);return;}
        if(same(object,r.range)){
            if(id==49971){
                int tier=ingredient(p,17682,Skills.FIREMAKING);
                if(tier<0){p.sendMessage("Chop branches and bring them to this range.");return;}
                final Resources range=r;final int rangeType=object.getType(),rotation=object.getRotation();final WorldTile source=new WorldTile(object);
                Native950QuestExchange.exchange(p,new Item[]{new Item(17682+2*tier,1)},new Item[0],()->range.rangeTier,
                    ()->usable(p,range)&&range.range==object&&object.getId()==49971&&object.getType()==rangeType&&object.getRotation()==rotation&&object.matches(source)
                        &&World.getObjectWithType(source,rangeType)==object&&Native950Mining.inReach(p,object)&&p.getSkills().getLevel(Skills.FIREMAKING)>=required(tier),
                    ()->{range.rangeTier=tier;replace(range,object,49972+tier);range.range=World.getObjectWithSlot(source,2);});return;
            }
            if(id>=49972&&id<=49981){start(p,r,object,null,3,r.rangeTier);return;}
            int tier=ingredient(p,17797,Skills.COOKING);
            if(tier<0){p.sendMessage("Bring raw dungeon fish that you have the Cooking level to prepare.");return;}
            start(p,r,object,null,4,tier);return;
        }
        if(id!=50191&&(id<50195||id>50197))return;
        int tier=ingredient(p,id==50191?17630:17650,Skills.SMITHING);
        if(tier<0){p.sendMessage(id==50191?"Bring dungeon ore to smelt.":"Bring dungeon bars to smith arrowheads.");return;}
        start(p,r,object,null,id==50191?5:6,tier);
    }
    private static boolean same(WorldObject a,WorldObject b){return a!=null&&b!=null&&a.matches(b)&&a.getId()==b.getId()&&a.getType()==b.getType()&&a.getRotation()==b.getRotation();}
    private static int ingredient(Player p,int base,int skill){
        for(int tier=9;tier>=0;tier--)if(p.getSkills().getLevel(skill)>=required(tier)&&p.getInventory().containsItem(base+2*tier,1))return tier;
        return -1;
    }
    private static void replace(Resources r,WorldObject old,int id){
        WorldObject next=new WorldObject(id,old.getType(),old.getRotation(),old);
        World.spawnObject(next);r.objects.remove(old);r.objects.add(next);
        if(r.floor!=null&&FLOOR_NODES.remove(old)==r)FLOOR_NODES.put(next,r);
    }
    public static boolean handlesFish(NPC npc,int option){return option==1&&npc!=null&&FISH.containsKey(npc)&&"Fish".equals(npc.getNative950MenuOption(option));}
    public static boolean fish(Player p,NPC npc,int option){
        Resources r=FISH.get(npc);
        if(!handlesFish(npc,option)||!usable(p,r))return false;
        if(!r.feathersGranted){
            if(!Native950Skilling.giveItem(p,FEATHER,14)){p.sendMessage("Make space for this chamber's fishing feathers.");return false;}
            r.feathersGranted=true;p.sendMessage("You collect the chamber's supply of fourteen feathers.");
        }
        return start(p,r,null,npc,2,r.fishTier);
    }
    private static boolean start(Player p,Resources r,WorldObject object,NPC npc,int mode,int tier){
        return p.getActionManager().setAction(new ResourceAction(p,r,object,npc,mode,tier,new WorldTile(p)));
    }
    private static final class ResourceAction extends Action{
        final Resources r;final WorldObject object;final NPC npc;final int mode,tier;final WorldTile origin;
        final Object controller,channel;final int objectId,objectType,objectRotation,npcId,rangeTier;final WorldTile sourceTile;
        ResourceAction(Player p,Resources r,WorldObject object,NPC npc,int mode,int tier,WorldTile origin){
            controller=p.getControlerManager().getControler();channel=p.getRealChannel();
            objectId=object==null?-1:object.getId();objectType=object==null?-1:object.getType();objectRotation=object==null?-1:object.getRotation();
            npcId=npc==null?-1:npc.getId();sourceTile=object==null?(npc==null?null:new WorldTile(npc)):new WorldTile(object);rangeTier=r.rangeTier;
            this.r=r;this.object=object;this.npc=npc;this.mode=mode;this.tier=tier;this.origin=origin;
        }
        int skill(){return mode==0?Skills.WOODCUTTING:mode==1?Skills.MINING:mode==2?Skills.FISHING:mode==3?Skills.FIREMAKING:mode==4?Skills.COOKING:Skills.SMITHING;}
        int sequence(){return mode==0?13118:mode==1?13074:mode==2?622:mode==3?16700:mode==4?897:mode==5?32626:22143;}
        @Override public boolean start(Player p){if(!process(p))return false;p.setNextAnimation(new Animation(sequence()));setActionDelay(p,2);return true;}
        @Override public boolean process(Player p){
            if(controller!=p.getControlerManager().getControler()||channel!=p.getRealChannel()||!usable(p,r)||!p.matches(origin)||p.getSkills().getLevel(skill())<required(tier)||p.getNextWalkDirection()!=-1)return false;
            if(object!=null&&(object.getId()!=objectId||object.getType()!=objectType||object.getRotation()!=objectRotation||!object.matches(sourceTile)))return false;
            if(mode==4&&r.rangeTier!=rangeTier)return false;
            if(npc!=null&&(npc.getId()!=npcId||!npc.matches(sourceTile)))return false;
            if(object!=null&&(World.getObjectWithType(object,object.getType())!=object||!Native950Mining.current(object)||!Native950Mining.inReach(p,object)))return false;
            if(npc!=null&&(npc.hasFinished()||World.getNPCs().get(npc.getIndex())!=npc||FISH.get(npc)!=r
                    ||RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),1,new EntityStrategy(npc),false)!=0
                    ||RouteFinder.lastIsAlternative()))return false;
            return mode==0?r.branches>0:mode==1?r.ores>0:mode==2?r.fishes>0:true;
        }
        int stock(){return mode==0?r.branches:mode==1?r.ores:mode==2?r.fishes:0;}
        @Override public int processWithDelay(Player p){
            if(!process(p))return -1;
            Item[] used=new Item[0],made;double xp;
            if(mode==0){made=new Item[]{new Item(17682+2*tier,1)};xp=WOOD_XP[tier];}
            else if(mode==1){if(r.ores<=0)return -1;made=new Item[]{new Item(17630+2*tier,1)};xp=MINE_XP[tier];}
            else if(mode==2){if(r.fishes<=0)return -1;used=new Item[]{new Item(FEATHER,1)};made=new Item[]{new Item(17797+2*tier,1)};xp=9+18*tier;}
            else if(mode==3){
                if(!same(object,r.range)||object.getId()!=49972+tier)return -1;
                replace(r,r.range,49982+tier);r.range=World.getObjectWithSlot(r.range,2);p.getSkills().addXp(skill(),FIRE_XP[tier]);return -1;
            }else if(mode==4){
                used=new Item[]{new Item(17797+2*tier,1)};
                int burnLevel=Math.max(0,required(tier)+20-p.getSkills().getLevel(Skills.COOKING));
                boolean success=burnLevel==0||java.util.concurrent.ThreadLocalRandom.current().nextInt(100)<50-burnLevel+3*(r.rangeTier+1);
                made=new Item[]{new Item((success?18159:18179)+2*tier,1)};xp=success?COOK_XP[tier]:0;
            }else if(mode==5){used=new Item[]{new Item(17630+2*tier,1)};made=new Item[]{new Item(17650+2*tier,1)};xp=7+6.3*tier;}
            else{used=new Item[]{new Item(17650+2*tier,1)};made=new Item[]{new Item(17885+5*tier,20)};xp=10+9*tier;}
            if(mode==4&&!Native950DgTasks.prepare(p))return -1;
            final byte[] taskBytes=Native950DgTasks.bytes(p);final int supply=stock();
            final Native950DgSkillerEffects.Claim gathering=mode<=2?Native950DgSkillerEffects.gather(p):null;
            if(gathering!=null&&gathering.extra)made=new Item[]{new Item(made[0].getId(),2)};
            if(!Native950QuestExchange.exchange(p,used,made,()->mode,
                    ()->p.getActionManager().getAction()==this&&process(p)&&stock()==supply&&(gathering==null||gathering.current())&&java.util.Arrays.equals(taskBytes,Native950DgTasks.bytes(p)),()->{})){
                p.sendMessage("You need the ingredients and enough backpack space.");return p.getActionManager().getAction()==this?-1:0;}
            if(mode==4&&xp>0)Native950DgTasks.cooked(p,made[0].getId());
            if(mode==1)Native950AchievementEvents.mined(p,made[0].getId(),made[0].getAmount());
            if(xp>0)p.getSkills().addXp(skill(),xp);
            if(mode==0&&--r.branches==0){replace(r,r.tree,r.tree.getId()+1);return -1;}
            if(mode==1&&--r.ores==0){replace(r,r.rock,r.rock.getId()+1);return -1;}
            if(mode==2&&--r.fishes==0){FISH.remove(npc);Native950World.getInstance().nativeNpcs().remove(npc);World.removeNative950Npc(npc);return -1;}
            p.setNextAnimation(new Animation(sequence()));return Native950Skilling.cadence(mode==2?2:4);
        }
        @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));}
    }
    public static String eat(Player p,int slot,int id){
        Native950Dungeoneering.Run run=Native950Dungeoneering.run(p);
        if(!isFood(id)||!Native950Dungeoneering.usable(p)||run==null
                ||!(Native950Dungeoneering.inRun(p,run)||Native950BDungeoneeringFloorBosses.owns(p))
                ||p.getNextWorldTile()!=null||p.hasTeleported())return "You can only eat this food in your active dungeon.";
        if(p.getFoodDelay()>com.rs.utils.Utils.currentTimeMillis())return "You need to wait a moment before eating again.";
        try{Native950SkillingfixPins.verifyCacheBindings();}catch(IllegalStateException unverified){return "Dungeon food is unavailable on this cache.";}
        if(!Native950Skilling.exchangeSlot(p,slot,id,1,new Item[0]))return "The food in that slot is no longer available.";
        p.heal(engineHitpointsFromWikiLifePoints(FOOD_HEAL_LP[(id-18159)/2]),0);p.refreshHitPoints();
        p.addFoodDelay(1800);p.getActionManager().setActionDelay(4);
        p.setNextAnimationForce(new Animation(p.isUnderCombat()?18002:18001));return null;
    }
    public static synchronized void verifyCacheBindings(){
        if(verified)return;
        Properties pins=new Properties();
        try(InputStream in=Native950DaemonheimResources.class.getClassLoader().getResourceAsStream("native950/daemonheim-resources-950.properties")){
            if(in==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Daemonheim resource pins unavailable");
            pins.load(in);if(pins.size()<100)throw new IllegalStateException("Incomplete Daemonheim resource pins");
            for(String key:pins.stringPropertyNames()){
                String[] split=key.split("\\.");int index=Integer.parseInt(split[0]),id=Integer.parseInt(split[1]),shift=index==18?7:index==20?7:8;
                byte[] raw=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                StringBuilder actual=new StringBuilder();if(raw!=null)for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))actual.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(actual.toString()))throw new IllegalStateException("Daemonheim resource identity changed: "+key);
            }
            verified=true;
        }catch(Exception failure){throw new IllegalStateException("Daemonheim resources are unavailable",failure);}
    }
}
