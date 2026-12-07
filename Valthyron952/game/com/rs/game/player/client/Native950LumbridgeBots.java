package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import java.util.*;

/** Optional authored population, separate from the reusable bot lifecycle and native skill implementations. */
public final class Native950LumbridgeBots {
    public static final String STARTUP_PROPERTY="valthyron952.bots.lumbridge";
    enum Job { FISH, COOK, MINE, SMELT, SMITH, WOOD, FLETCH, CRAFT, COMBAT }
    static final class Role {
        final String key, description, resource, line;
        final Job job;
        final int x,y,product,option;
        int bankX,bankY;
        Role bank(int x,int y){bankX=x;bankY=y;return this;}
        Role(String key, Job job, int x,int y,int product,int option,String resource,String description,String line) {
            this.key=key;this.job=job;this.x=x;this.y=y;this.product=product;this.option=option;
            this.resource=resource;this.description=description;this.line=line;
        }
        WorldTile center(){return new WorldTile(x,y,0);}
    }
    static final Role[] ROLES={
        new Role("reed",Job.FISH,3243,3152,0,1,"","Coastal net fisher","Another catch for the kitchen."),
        new Role("mara",Job.FISH,3246,3152,0,3,"","Patient bait angler","The trick is a little patience."),
        new Role("piper",Job.FISH,3241,3151,0,1,"","Apprentice net fisher","That one nearly got away!"),
        new Role("basil",Job.COOK,3211,3215,317,0,"","Castle shrimp cook","A fresh batch for the lunch crowd."),
        new Role("clove",Job.COOK,3230,3197,335,0,"","Southern range cook","Golden on both sides."),
        new Role("flint",Job.MINE,3229,3149,0,0,"Copper","Copper prospector","This seam looks promising."),
        new Role("mica",Job.MINE,3225,3147,0,0,"Tin","Tin prospector","A little tin makes all the difference."),
        new Role("ember",Job.SMELT,3226,3255,2349,0,"","Bronze smelter","Keep the furnace steady."),
        new Role("rivet",Job.SMITH,3230,3254,1205,0,"","Apprentice bronze smith","One more pass on the anvil."),
        new Role("alder",Job.WOOD,3191,3226,0,0,"Tree","West grove woodcutter","Good straight timber here."),
        new Role("hazel",Job.WOOD,3166,3260,0,0,"Oak","Oak woodcutter","Oak is worth taking your time over."),
        new Role("willow",Job.WOOD,3235,3233,0,0,"Willow","Riverbank woodcutter","Plenty of branches to work with."),
        new Role("quill",Job.FLETCH,3214,3256,52,0,"","Bank-side arrow-shaft maker","Every straight shaft counts."),
        new Role("nock",Job.FLETCH,3216,3256,50,0,"","Bank-side bowyer","A bow starts with a good piece of wood."),
        new Role("tansy",Job.CRAFT,3213,3257,1059,0,"","Leather glove maker","These stitches should last."),
        new Role("opal",Job.CRAFT,3215,3259,1607,0,"","Gem-cutting apprentice","There is a fine sapphire in here."),
        new Role("silica",Job.CRAFT,3217,3257,1919,0,"","Bank-side glassworker","Slowly... keep the glass even."),
        new Role("rook",Job.COMBAT,3229,3298,0,0,"Chicken","Chicken-yard recruit","Footwork first, strength second."),
        new Role("bram",Job.COMBAT,3185,3208,0,0,"Giant rat","Swamp-edge rat catcher","Keeping the vermin away from town."),
        new Role("vale",Job.COMBAT,3250,3238,0,0,"Goblin","East-road patrol","Keeping an eye on the road.")
    };
    private final Native950World world;
    private final String label,property;
    private final Role[] roles;
    private final Map<Long,Worker> workers=new LinkedHashMap<>();
    private boolean startupChecked;
    Native950LumbridgeBots(Native950World world){this(world,"Lumbridge",STARTUP_PROPERTY,ROLES);}
    Native950LumbridgeBots(Native950World world,String label,String property,Role[] roles){this.world=world;this.label=label;this.property=property;this.roles=roles;}
    void startup() {
        if(startupChecked)return;
        startupChecked=true;
        if(Boolean.getBoolean(property)) {
            try { start(); }
            catch(RuntimeException failure){System.err.println("["+label+" bots] Startup refused: "+failure);}
        }
    }
    public int start() {
        world.bots().checkThread(); prune();
        if(!workers.isEmpty())return workers.size();
        if(world.bots().count()+roles.length>Native950Bots.MAX_BOTS)throw new IllegalStateException("Not enough bot capacity for "+label);
        List<Long> created=new ArrayList<>();
        try {
            for(int i=0;i<roles.length;i++) {
                Role role=roles[i]; Worker script=new Worker(role,i%20);
                World.getRegion(role.center().getRegionId(),true);
                WorldTile spawn=freeTile(role.center(),i);
                final int variant=i%20;
                long id=world.bots().spawn(role.key,spawn,script,p->initialise(p,variant,role));
                created.add(id);workers.put(id,script);
            }
        } catch(RuntimeException failure){for(long id:created)world.bots().despawn(id);workers.clear();throw failure;}
        System.out.println("["+label+" bots] Started "+workers.size()+" workers. "+status());
        return workers.size();
    }
    public int stop(){world.bots().checkThread();prune();int n=workers.size();for(long id:new ArrayList<>(workers.keySet()))world.bots().despawn(id);workers.clear();return n;}
    private void prune(){Set<Long> live=new HashSet<>();for(Native950Bots.Snapshot s:world.bots().snapshots())live.add(s.id);workers.keySet().retainAll(live);}
    public String status(){world.bots().checkThread();prune();StringBuilder s=new StringBuilder(label+": "+workers.size()+"/"+roles.length);for(Worker w:workers.values())s.append(" | ").append(w.role.key).append(":").append(w.state).append("/").append(w.starts);return s.toString();}
    Collection<Worker> workers(){return Collections.unmodifiableCollection(workers.values());}
    private static WorldTile freeTile(WorldTile center,int seed) {
        for(int r=0;r<9;r++)for(int k=0;k<(r==0?1:8*r);k++) {
            int side=2*r, n=r==0?0:(k+seed)%(8*r),dx=0,dy=0;
            if(r>0){if(n<side){dx=-r+n;dy=-r;}else if(n<2*side){dx=r;dy=-r+n-side;}else if(n<3*side){dx=r-(n-2*side);dy=r;}else{dx=-r;dy=r-(n-3*side);}}
            WorldTile t=new WorldTile(center.getX()+dx,center.getY()+dy,0);World.getRegion(t.getRegionId(),true);
            if(World.isFloorFree(0,t.getX(),t.getY()))return t;
        }
        throw new IllegalStateException("No clear bot tile near "+center);
    }
    private static void initialise(Player p,int variant,Role role) {
        if(variant%2==0)p.getAppearence().male();else p.getAppearence().female();
        p.getAppearence().setColor(0,variant%8);
        p.getAppearence().setTopColor(2+(variant*7)%24);
        p.getAppearence().setLegsColor(2+(variant*11)%24);
        int[] combat={12,24,5,18,9,32,15,38,21,28,44,36,7,17,11,23,14,5,14,27};
        int[] work={24,38,8,45,28,42,21,36,18,23,46,58,12,32,19,35,26,5,14,27};
        int c=combat[variant];
        level(p,Skills.ATTACK,c);level(p,Skills.STRENGTH,c+variant%4);level(p,Skills.DEFENCE,Math.max(1,c-variant%3));
        level(p,Skills.HITPOINTS,Math.max(10,c+4));p.setHitpoints(p.getMaxHitpoints());
        level(p,Worker.skill(role.job),role.bankX==0?work[variant]:Math.max(21,work[variant]));
        int[][] outfits={
            {1167,1129,1095,1061,1007},{2910,2916,2918,2914,1021},{2906,2908,1061},
            {1949,1005,1061,1059},{1949,1005,2918,2914},
            {1167,1129,1095,1061,1059,1267},{2900,2906,2908,2904,1267},
            {1005,1095,1061,1059},{1005,2908,2904,1059},
            {1129,1095,1061,1349},{1167,1129,1095,1059,1061,1355},{2916,2918,2914,1355},
            {2906,2908,2904,1007},{1129,1095,1061,1021},
            {1005,2918,2914,1059},{2910,2916,2918,2914,1009},{2900,2906,2908,2904,1023},
            {1277,1129,1095,1061},{1279,1153,1115,1067,1175,1061,1027},{1279,1153,1115,1067,1175,1059,1061,1031}
        };
        // Independent wardrobe combinations, all qualified against the actual cache below.
        Random wardrobe=new Random(role.key.hashCode()*31L+950);
        int[] tops={1129,1005,2906,2916,2926,2936,2946};
        int[] legs={1095,2908,2918,2928,2938,2948};
        int[] boots={1061,2904,2914,2924,2934,2944};
        int[] hats={1167,1949,2900,2910,2920,2930,2940};
        int[] capes={1007,1019,1021,1023,1027,1029,1031};
        int[] outfit=role.bankX==0?outfits[variant]:new int[]{
            wardrobeItem(p,tops,wardrobe),wardrobeItem(p,legs,wardrobe),
            wardrobeItem(p,boots,wardrobe),wardrobeItem(p,hats,wardrobe),
            wardrobeItem(p,capes,wardrobe),1059};
        for(int id:outfit) {
            Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(id);
            if(type==null)throw new IllegalStateException("Missing training equipment "+id);
            for(Map.Entry<Integer,Integer> requirement:type.requirements.entrySet())
                if(p.getSkills().getLevelForXp(requirement.getKey())<requirement.getValue())throw new IllegalStateException("Unqualified outfit "+role.key+":"+id);
            p.getEquipment().getItems().set(type.slot,new Item(id,1));
        }
        p.setRun(Math.floorMod(role.key.hashCode(),3)==0);
        // An established castle cook has already earned access to the Cook's Assistant range.
        if(role.key.equals("basil"))Native950CooksAssistant.setStage(p,Native950CooksAssistant.COMPLETE,0);
    }
    private static int wardrobeItem(Player p,int[] candidates,Random random){
        List<Integer> valid=new ArrayList<>();
        for(int id:candidates){Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(id);if(type==null)continue;boolean qualified=true;
            for(Map.Entry<Integer,Integer> r:type.requirements.entrySet())if(p.getSkills().getLevelForXp(r.getKey())<r.getValue())qualified=false;
            if(qualified)valid.add(id);
        }
        if(valid.isEmpty())throw new IllegalStateException("No qualified wardrobe choice");
        return valid.get(random.nextInt(valid.size()));
    }
    private static void level(Player p,int skill,int level){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,level));p.getSkills().setLevelWithoutRefresh(skill,level);}
    static final class Worker extends Native950BotScript {
        final Role role; final int variant; final Random random;
        final List<WorldObject> resources=new ArrayList<>();
        Native950Production.Recipe recipe;
        WorldTile home,lastPosition;
        WorldObject bank,pendingDoor;
        final List<WorldTile> commute=new ArrayList<>();
        final Map<Integer,Integer> kit=new LinkedHashMap<>();
        final Map<Integer,Integer> doorRetryAfter=new HashMap<>();
        int routeStep,bankDeposits,bankWithdrawals;
        String state="settling";
        int ticks, deadline, nextAttempt, cursor, starts, cycles, moved, failures;
        double initialXp;
        Worker(Role role,int variant){this.role=role;this.variant=variant;random=new Random(910950L+role.key.hashCode()*31L);}
        @Override public String name(){return (role.bankX==0?"lumbridge-":"city-")+role.job.name().toLowerCase(Locale.ROOT);}
        @Override protected boolean canActWhileBusy(){return true;}
        @Override protected void onStart(){
            Player p=api().player();home=new WorldTile(p);lastPosition=new WorldTile(p);
            int bx=role.bankX==0?3215:role.bankX,by=role.bankX==0?3257:role.bankY;
            bank=World.getRegion((bx>>6)<<8|(by>>6),true).getObjectWithSlot(0,bx&63,by&63,2);
            if(bank==null||!Native950Bankers.isBankObject(bank))throw new IllegalStateException("Bank unavailable for "+role.key);
            if(role.bankX!=0) { /* City routes use native collision and doors directly. */ }
            else if(role.y<3180){commute.add(new WorldTile(3240,3178,0));commute.add(new WorldTile(3240,3208,0));commute.add(new WorldTile(3240,3240,0));}
            else if(role.key.equals("rook"))commute.add(new WorldTile(3234,3260,0));
            else if(role.key.equals("basil")){commute.add(new WorldTile(3222,3218,0));commute.add(new WorldTile(3234,3240,0));}
            else if(role.key.equals("clove"))commute.add(new WorldTile(3237,3220,0));
            else if(role.x<3190)commute.add(new WorldTile(3195,3240,0));
            if(role.job==Job.FLETCH)recipe=recipe(Native950FletchingRecipes.rows(),role.product);
            if(role.job==Job.CRAFT)recipe=recipe(Native950Crafting.recipes(),role.product);
            if(role.job==Job.SMELT)recipe=recipe(Native950Smelting.recipes(),role.product);
            if(role.job==Job.SMITH)recipe=Native950Smithing.recipeFor(role.product);
            if((role.job==Job.FLETCH||role.job==Job.CRAFT||role.job==Job.SMELT||role.job==Job.SMITH)&&recipe==null)throw new IllegalStateException("Missing recipe for "+role.key);
            scan();seedSupplies();initialXp=xp();deadline=5+random.nextInt(180);
        }
        private static Native950Production.Recipe recipe(List<Native950Production.Recipe> rows,int output){for(Native950Production.Recipe r:rows)for(Item i:r.produced())if(i.getId()==output)return r;return null;}
        private void scan(){
            if(role.job==Job.FISH||role.job==Job.COMBAT||role.job==Job.CRAFT||role.job==Job.FLETCH)return;
            for(int x=role.x-12;x<=role.x+12;x++)for(int y=role.y-12;y<=role.y+12;y++) {
                Region region=World.getRegion(((x>>6)<<8)|(y>>6),true);
                for(int slot=0;slot<4;slot++) {
                    WorldObject o=region.getObjectWithSlot(0,x&63,y&63,slot);
                    // Keep authored gathering locations through depletion and population restart.
                    if(role.job==Job.WOOD||role.job==Job.MINE){
                        WorldObject[] originals=region.getAllObjects(0,x&63,y&63);
                        if(originals!=null)for(WorldObject original:originals)if(Region.OBJECT_SLOTS[original.getType()]==slot){o=original;break;}
                    }
                    if(o==null)continue;
                    boolean suitable=role.job==Job.WOOD?Native950Woodcutting.isTree(o)&&o.getDefinitions().name.equalsIgnoreCase(role.resource)
                        :role.job==Job.MINE?Native950Mining.isRock(o)&&o.getDefinitions().name.startsWith(role.resource)
                        :role.job==Job.COOK?Native950Cooking.isCookingObject(o)
                        :role.job==Job.SMELT?Native950Smelting.isFurnace(o):Native950Smithing.isStation(o);
                    if(suitable)resources.add(o);
                }
            }
            resources.sort(Comparator.comparingInt(o->distance(home,o)));
            if(resources.isEmpty())throw new IllegalStateException("No current-cache work station for "+role.key);
            cursor=variant%Math.min(resources.size(),3);
        }
        private static int distance(WorldTile a,WorldTile b){return Math.max(Math.abs(a.getX()-b.getX()),Math.abs(a.getY()-b.getY()));}
        private void add(int id,int amount){if(!api().containers().receiveItems(new Item[]{new Item(id,amount)}))throw new IllegalStateException("Cannot stock "+role.key+" item "+id);}
        private void seedSupplies(){
            // One finite starting endowment. Thereafter all custody changes use real bank transactions.
            if(recipe!=null){for(int tool:recipe.tools())kit.put(tool,1);for(Item i:recipe.consumed())kit.put(i.getId(),i.getAmount()*(role.job==Job.SMITH?6:role.job==Job.SMELT?14:26));}
            if(role.job==Job.COOK)kit.put(role.product,28);
            if(role.job==Job.WOOD)kit.put(role.bankX!=0||variant==9?1349:1355,1);
            if(role.job==Job.MINE)kit.put(1267,1);
            if(role.job==Job.FISH){kit.put(role.option==1?303:307,1);if(role.option==3)kit.put(313,150);}
            if(role.job==Job.COMBAT)kit.put(333,20);
            List<Item> stored=new ArrayList<>();
            for(Map.Entry<Integer,Integer> e:kit.entrySet()){
                add(e.getKey(),e.getValue());
                stored.add(new Item(e.getKey(),e.getValue()*200));
            }
            Player p=api().player();
            if(p.getBank().bankTabs[0].length!=0)throw new IllegalStateException("Starting supplies require an empty bot bank");
            p.getBank().bankTabs=new Item[][]{stored.toArray(new Item[0])};
        }
        int skill(){return skill(role.job);}
        static int skill(Job job){switch(job){case FISH:return Skills.FISHING;case COOK:return Skills.COOKING;case MINE:return Skills.MINING;case SMELT:case SMITH:return Skills.SMITHING;case WOOD:return Skills.WOODCUTTING;case FLETCH:return Skills.FLETCHING;case CRAFT:return Skills.CRAFTING;default:return Skills.ATTACK;}}
        double xp(){Player p=api().player();return role.job==Job.COMBAT?p.getSkills().getXp(Skills.ATTACK)+p.getSkills().getXp(Skills.STRENGTH)+p.getSkills().getXp(Skills.DEFENCE)+p.getSkills().getXp(Skills.HITPOINTS):p.getSkills().getXp(skill());}
        @Override protected void onTick(){
            ticks++;Player p=api().player();
            if(!Native950BotApi.mayAct(p))return;
            if(pendingDoor!=null){
                if(p.hasWalkSteps())return;
                WorldObject door=pendingDoor;pendingDoor=null;
                doorRetryAfter.put(door.getId(),ticks+120);
                if(Native950Mining.current(door)&&Native950Mining.inReach(p,door))Native950ObjectNavigation.use(p,door,1);
                nextAttempt=ticks+2+random.nextInt(9);return;
            }
            if(role.job==Job.COMBAT&&p.getHitpoints()<p.getMaxHitpoints()*0.65) {
                for(int s=0;s<28;s++){Item item=p.getInventory().getItem(s);if(item!=null&&item.getId()==333){Native950Food.eat(p,api().containers(),s,333);break;}}
            }
            if(state.equals("settling")){if(ticks<deadline)return;state="working";deadline=ticks+250+random.nextInt(350);}
            if(state.equals("exhausted"))return;
            if(state.equals("supplies")){
                if(p.hasWalkSteps()||ticks<nextAttempt)return;
                if(routeStep<commute.size()){
                    WorldTile stop=commute.get(routeStep);
                    if(distance(p,stop)<=1)routeStep++;else {routeTo(stop);return;}
                    if(routeStep<commute.size())return;
                }
                if(!Native950Mining.current(bank)||!Native950Bankers.isBankObject(bank)){nextAttempt=ticks+20;return;}
                if(!Native950Mining.inReach(p,bank)){if(!api().approach(bank))openDoor();nextAttempt=ticks+3+random.nextInt(9);return;}
                // Revalidate physical access before every bank transaction, never retire produced items.
                bankDeposits+=api().containers().depositAll();
                for(Map.Entry<Integer,Integer> e:kit.entrySet()){
                    Native950Containers.Snapshot stored=api().containers().bankSnapshot();boolean got=false;
                    for(int slot=0;slot<stored.ids.length;slot++)if(stored.ids[slot]==e.getKey()){
                        int moved=api().containers().withdraw(slot,e.getKey(),e.getValue()).moved;
                        bankWithdrawals+=moved;got=moved==e.getValue();break;
                    }
                    if(!got){state="exhausted";api().overhead("Time to buy more supplies.");return;}
                }
                cycles++;state="break";deadline=ticks+5+random.nextInt(45);routeStep=commute.size()-1;
                if(cycles%5==1)api().overhead(role.line);
                return;
            }
            if(state.equals("break")){if(ticks<deadline)return;state="returning";}
            if(state.equals("returning")){
                if(p.hasWalkSteps()||ticks<nextAttempt)return;
                if(routeStep>=0){WorldTile stop=commute.get(routeStep);if(distance(p,stop)<=1)routeStep--;else {routeTo(stop);return;}if(routeStep>=0)return;}
                if(distance(p,home)>1){routeTo(home);return;}
                state="working";deadline=ticks+350+random.nextInt(200);
            }
            // Finish the batch or fight. Gathering banks when full; combat banks between fights.
            if(api().isBusy()||ticks<nextAttempt)return;
            boolean full=(role.job==Job.WOOD||role.job==Job.MINE||role.job==Job.FISH)
                    &&(p.getInventory().getFreeSlots()<1||(ticks>=deadline&&p.getInventory().getFreeSlots()<=20));
            boolean needs=recipe!=null&&recipe.refusal(p)!=null
                    ||role.job==Job.COOK&&!p.getInventory().containsItem(role.product,1)
                    ||role.job==Job.FISH&&role.option==3&&!p.getInventory().containsItem(313,1);
            boolean fighting=Native950World.getInstance().nativeCombat().engagedTarget(p)!=null;
            if((role.job!=Job.COMBAT&&(needs||full)&&p.getActionManager().getAction()==null)
                    ||(role.job==Job.COMBAT&&!fighting&&(ticks>=deadline||!p.getInventory().containsItem(333,3)))){
                api().cancelActions();p.setNextAnimation(new Animation(-1));state="supplies";routeStep=0;nextAttempt=ticks+2+random.nextInt(9);return;
            }
            if(distance(p,home)>28){state="returning";routeStep=commute.size()-1;return;}
            nextAttempt=ticks+3+random.nextInt(18);
            boolean started=work();if(started){starts++;failures=0;}else if(!p.hasWalkSteps())failures++;
        }
        private void routeTo(WorldTile tile){
            if(!api().walkTo(tile)){
                for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){
                    WorldTile alternative=new WorldTile(tile.getX()+dx,tile.getY()+dy,0);
                    if(World.isFloorFree(0,alternative.getX(),alternative.getY())&&api().walkTo(alternative)){nextAttempt=ticks+4+random.nextInt(12);return;}
                }
                // Get near a distant closed gate before scanning local door interactions.
                Player p=api().player();
                int count=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new FixedTileStrategy(tile.getX(),tile.getY()),true);
                if(count>0){int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
                    for(int i=count-1;i>=0;i--){int remaining=128-p.getWalkSteps().size();if(remaining<=0||!p.addWalkSteps(xs[i],ys[i],remaining,true))break;}
                    if(p.hasWalkSteps()){nextAttempt=ticks+4+random.nextInt(12);return;}
                }
                failures++;openDoor();
            }
            nextAttempt=ticks+4+random.nextInt(12);
        }
        private boolean openDoor(){
            Player p=api().player();List<WorldObject> doors=new ArrayList<>();
            for(int x=p.getX()-12;x<=p.getX()+12;x++)for(int y=p.getY()-12;y<=p.getY()+12;y++)for(int slot:new int[]{0,2}){
                WorldObject o=World.getRegion((x>>6)<<8|(y>>6),true).getObjectWithSlot(0,x&63,y&63,slot);
                if(o!=null&&doorRetryAfter.getOrDefault(o.getId(),0)<=ticks&&Native950ObjectNavigation.kind(o,1)==Native950ObjectNavigation.Kind.DOOR&&"Open".equalsIgnoreCase(o.getDefinitions().options[0]))doors.add(o);
            }
            doors.sort(Comparator.comparingInt(o->distance(p,o)));
            for(WorldObject door:doors)if(api().approach(door)){
                pendingDoor=door;
                return true;
            }
            return false;
        }
        private boolean work(){
            Player p=api().player();
            if(role.job==Job.FISH||role.job==Job.COMBAT) {
                List<NPC> targets=new ArrayList<>();
                for(NPC npc:World.getNPCs())if(npc!=null&&npc.isNative950()&&!npc.hasFinished()&&!npc.isDead()&&npc.getPlane()==0&&distance(role.center(),npc)<15
                        &&(role.job==Job.FISH?Native950Fishing.isFishingSpot(npc,role.option):role.resource.equalsIgnoreCase(npc.getName())))targets.add(npc);
                targets.sort(Comparator.comparingInt(n->distance(p,n)));
                for(NPC npc:targets){
                    if(role.job==Job.COMBAT){if(api().attack(npc)==null)return true;}
                    else if(api().approach(npc)){if(p.hasWalkSteps())return false;return Native950Fishing.start(p,npc,role.option);}
                }return false;
            }
            if(role.job==Job.CRAFT||role.job==Job.FLETCH){
                if(distance(p,home)>1){api().walkTo(home);return false;}
                return p.getActionManager().setAction(role.job==Job.CRAFT?new Native950CraftingAction(recipe,28):new Native950ProductionAction(recipe,28));
            }
            for(int i=0;i<resources.size();i++) {
                WorldObject object=resources.get((cursor+i)%resources.size());
                if(!Native950Mining.current(object)||!api().approach(object))continue;
                if(p.hasWalkSteps())return false;
                if(p.getNextWalkDirection()!=-1)return false;
                boolean result;
                switch(role.job){
                    case WOOD:result=Native950Woodcutting.start(p,object);break;
                    case MINE:result=Native950Mining.start(p,object);break;
                    case COOK:result=Native950Cooking.start(p,object,role.product,28);break;
                    case SMELT:result=Native950Smelting.start(p,object,recipe,14);break;
                    case SMITH:result=Native950Smithing.startStation(p,object,recipe,1);break;
                    default:return false;
                }
                if(result)return true;
                if(role.job==Job.SMITH||role.job==Job.SMELT||role.job==Job.COOK)return false;
            }
            cursor=(cursor+1)%resources.size();openDoor();return false;
        }
        @Override protected void afterMovement(){Player p=api().player();if(!p.matches(lastPosition)){moved++;lastPosition=new WorldTile(p);}}
        @Override protected void onDeath(){state="supplies";routeStep=0;}
        @Override protected void onStop(Native950Bots.StopReason reason){api().player().setNextAnimation(new Animation(-1));}
    }
}
