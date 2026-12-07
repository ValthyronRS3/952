package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Store;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Utils;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.woodcutting.AxeDef;
import com.rs.game.player.actions.woodcutting.Woodcutting;
import com.rs.game.player.actions.woodcutting.WoodcuttingDefinitions.TreeDefinitions;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/** Cache admission for the original Woodcutting action; no second action scheduler. */
public final class Native950Woodcutting {
    private static final Properties PINS = pins();
    private static Store verifiedStore;
    private static final Map<String,Boolean> verified = new HashMap<>();
    private Native950Woodcutting() { }

    public static boolean isTree(WorldObject tree) { return row(null,tree)!=null; }
    /** Transform-aware admission: the elder trees are only reachable through their parent loc. */
    public static boolean isTree(Player player, WorldObject tree) { return row(player,tree)!=null; }
    public static boolean start(Player player, WorldObject tree) {
        if (player == null || !player.isNative950()) return false;
        Native950WoodcuttingTables.Tree row = row(player,tree);
        if (row == null) return false;
        boolean started = player.getActionManager().setAction(new Woodcutting(tree, legacy(row.family()), null, row));
        if (started) Native950AchievementRegionalActions.woodcuttingStarted(player, tree);
        return started;
    }

    /**
     * The fourth-pass loc table. Resolves by loc id (every choppable loc in the shipped 950 map is
     * listed in woodcutting-tree-objects-950.tsv) and follows an elder tree's transform parent to
     * the child the player's own varbit currently shows.
     */
    public static Native950WoodcuttingTables.Tree row(Player player, WorldObject object) {
        if (object == null || Cache.STORE == null || !Cache.isFlatReadOnly()) return null;
        try {
            ObjectDefinitions definitions = object.getDefinitions();
            if (!definitions.loaded || definitions.sizeX < 1 || definitions.sizeY < 1
                    || definitions.sizeX > 16 || definitions.sizeY > 16) return null;
            if (definitions.transforms != null) {
                Native950WoodcuttingTables.Elder elder = Native950WoodcuttingTables.elder(object.getId());
                if (elder == null) { // SKILLS15 woodcutting: varbit multiloc trees (Woodcutters' Grove) resolve to the child the player sees
                    Native950WoodcuttingTables.Tree child = Native950WoodcuttingSkills15.transformChild(player, object);
                    return child == null ? null : admitted(child, object, false);
                }
                if (player == null || !Native950WoodcuttingAssets.pin("object",object.getId())) return null;
                if (elder.shared()) { int shown; try { shown = player.getVarsManager().getBitValue(elder.varbit); } catch (RuntimeException unknown) { return null; } // SKILLS15 woodcutting: Grove elder only at Grove tier 3
                    if (shown != elder.fullValue && shown != elder.depletedValue) return null; }
                if (Native950ElderTrees.value(player,object) != 0) return null;
                return admitted(Native950WoodcuttingTables.tree(elder.fullId), object, false);
            }
            if(object.getId()>=87536&&object.getId()<=87538&&!Native950CrystalTrees.currentShard(object))return null;
            Native950WoodcuttingTables.Tree raw = Native950WoodcuttingTables.tree(object.getId());
            if (raw != null && raw.family().is("multilocOnly")) return null; // SKILLS15 woodcutting: bloodwood only through its per-player multilocs
            return admitted(raw, object, true);
        } catch (RuntimeException unavailable) { return null; }
    }

    private static Native950WoodcuttingTables.Tree admitted(Native950WoodcuttingTables.Tree row, WorldObject object, boolean checkOption) {
        if (row == null || !Native950WoodcuttingAssets.pin("object",row.objectId)) return null;
        if (!shapeAllowed(object,row)) return null;
        if (!checkOption) return row;
        String[] options = object.getDefinitions().options;
        if (options == null) return null;
        for (String option : options) if (Native950WoodcuttingTables.sameOption(row.family().option,option)) return row;
        return null;
    }

    /** Ordinary trees stay scenery shapes; the ivy families are wall/decoration locs in this cache. */
    private static boolean shapeAllowed(WorldObject object, Native950WoodcuttingTables.Tree row) {
        if (Native950Scenery.isHarvestableShape(object)) return true;
        String family = row.familyName;
        return ("choking_ivy".equals(family) || "creeping_ivy".equals(family))
                && object.getType() >= 0 && object.getType() <= 9;
    }

    /** The client's operation must be this loc's chop option or the eternal tree's Identify menu. */
    public static boolean accepts(Player player, WorldObject object, int option) {
        Native950WoodcuttingTables.Tree row = row(player,object);
        if (row == null || option < 1 || option > 5) return false;
        String[] options = effectiveOptions(object,row);
        return options != null && option <= options.length
                && (Native950WoodcuttingTables.sameOption(row.family().option,options[option-1])
                    || "eternal_magic".equals(row.familyName) && "Identify".equalsIgnoreCase(options[option-1]));
    }

    /** Identify reports the existing shared felling timer without starting a chop or resetting that timer. */
    public static void objectOption(Player player, WorldObject object, int option) {
        if (player == null || !player.isNative950() || !accepts(player, object, option)) return;
        Native950WoodcuttingTables.Tree row = row(player, object);
        if ("Identify".equalsIgnoreCase(effectiveOptions(object, row)[option - 1])) {
            if (!current(object) || !inReach(player, object)) return;
            int seconds = timedLifeSeconds(object);
            String remaining = seconds == 0 ? "About to fall..." : String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
            // SKILLS15 woodcutting: Transcript:Eternal magic tree "Identify" is a pop-up (values in #5FC707), not a chat line.
            Native950GatheringPopups.centre(player, "<col=5fc707>Eternal magic tree</col><br>Level requirement : <col=5fc707>" + row.family().level
                    + "</col><br>Max fell time : <col=5fc707>05:00</col><br>Time to felling : <col=5fc707>" + remaining + "</col>", false);
        } else start(player, object);
    }

    private static String[] effectiveOptions(WorldObject object, Native950WoodcuttingTables.Tree row) {
        ObjectDefinitions definitions = object.getDefinitions();
        if (definitions.transforms == null) return definitions.options;
        ObjectDefinitions child = ObjectDefinitions.getObjectDefinitions(row.objectId);
        return child == null ? null : child.options;
    }

    /** The legacy 910 enum a family maps onto; the native path never reads its numbers. */
    public static TreeDefinitions legacy(Native950WoodcuttingTables.Family family) {
        if (family == null) return TreeDefinitions.NORMAL;
        switch (family.name) {
            case "oak": return TreeDefinitions.OAK;
            case "willow": return TreeDefinitions.WILLOW;
            case "teak": return TreeDefinitions.TEAK;
            case "maple": return TreeDefinitions.MAPLE;
            case "mahogany": return TreeDefinitions.MAHOGANY;
            case "yew": return TreeDefinitions.YEW;
            case "magic": return TreeDefinitions.MAGIC;
            case "elder": return TreeDefinitions.ELDER;
            case "bamboo": return TreeDefinitions.BAMBOO;
            case "choking_ivy":
            case "creeping_ivy": return TreeDefinitions.IVY;
            default: return TreeDefinitions.NORMAL;
        }
    }

    public static TreeDefinitions definition(WorldObject tree) {
        Native950WoodcuttingTables.Tree row = row(null,tree);
        return row == null ? null : legacy(row.family());
    }
    /** Same semantic name/menu dispatch as the original ObjectHandler, read from950. */
    public static TreeDefinitions definition(String name, String[] options) {
        boolean chop = false;
        if (options != null) for (String option : options) chop |= "Chop down".equalsIgnoreCase(option);
        if (!chop || name == null) return null;
        switch (name.toLowerCase(Locale.ROOT)) {
            case "tree": return TreeDefinitions.NORMAL;
            case "evergreen": return TreeDefinitions.EVERGREEN;
            case "dead tree": return TreeDefinitions.DEAD;
            case "oak": return TreeDefinitions.OAK;
            case "willow": return TreeDefinitions.WILLOW;
            case "maple tree": return TreeDefinitions.MAPLE;
            case "mahogany": return TreeDefinitions.MAHOGANY;
            case "teak": return TreeDefinitions.TEAK;
            case "yew": return TreeDefinitions.YEW;
            case "magic tree": return TreeDefinitions.MAGIC;
            case "elder tree": return TreeDefinitions.ELDER;
            default: return null;
        }
    }
    /** A depleted/replaced world slot must not continue yielding from the raw map object. */
    public static boolean current(WorldObject tree) {
        if (tree == null || tree.getType() < 0 || tree.getType() > 22) return false;
        if (Native950ConstructionFortAmenities.isAmenityForm(tree)) return Native950ConstructionFortAmenities.current(tree); // SKILLS11P2 construction: fort amenity views
        WorldObject actual = World.getRegion(tree.getRegionId()).getObjectWithType(
                tree.getPlane(), tree.getXInRegion(), tree.getYInRegion(), tree.getType());
        return actual != null && actual.getId() == tree.getId() && actual.getRotation() == tree.getRotation();
    }
    public static boolean inReach(Player player, WorldObject tree) {
        if (player==null || tree==null) return false;
        return Native950Mining.inReach(player,tree) || wallReach(player,tree);
    }

    /**
     * Choking ivy is a wall decoration in this cache (loc types 4/5), and the engine's ObjectStrategy
     * targets the decoration's own tile rather than an adjacent one - so Native950Mining's strict
     * "adjacent but not on the loc" rule can never be satisfied for it. Only the ivy families get
     * this relaxation, and the route must still be a completed, non-alternative one.
     */
    private static boolean wallReach(Player player, WorldObject tree) {
        if (tree.getType() < 0 || tree.getType() > 9 || player.getPlane() != tree.getPlane() || player.hasWalkSteps()) return false;
        Native950WoodcuttingTables.Tree row = Native950WoodcuttingTables.tree(tree.getId());
        if (row == null || !row.familyName.endsWith("ivy")) return false;
        if (Math.abs(player.getX()-tree.getX()) > 1 || Math.abs(player.getY()-tree.getY()) > 1) return false;
        return com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,
                player.getX(), player.getY(), player.getPlane(), player.getSize(),
                new com.rs.game.route.strategy.ObjectStrategy(tree), false) == 0
                && !com.rs.game.route.RouteFinder.lastIsAlternative();
    }
    public static AxeDef bestAxe(Player player) {
        int level=player.getSkills().getLevelForXp(Skills.WOODCUTTING);
        for (AxeDef axe:AxeDef.ALL.reverse()) {
            if ((player.getInventory().containsItem(axe.itemId,1)
                    || player.getEquipment().getWeaponId()==axe.itemId || Native950Toolbelt.has(player,axe.itemId))
                    && itemEntry(axe.itemId)!=null && animation(axe)>=0
                    && level>=strictItem(axe.itemId).getCSOpcode(771,axe.level)) return axe;
        }
        return null;
    }

    /** Every current hatchet tier, chosen by cutting power (item param 485) at the player's level. */
    public static Native950WoodcuttingTables.Hatchet bestHatchet(Player player) {
        if (player == null) return null;
        int level = player.getSkills().getLevelForXp(Skills.WOODCUTTING);
        if (Native950LeagueRelics.holds(player, Native950LeagueRelics.HATCHET)) {
            Native950WoodcuttingTables.Hatchet devoted = null;
            for (Native950WoodcuttingTables.Hatchet hatchet : Native950WoodcuttingTables.hatchets()) {
                if (itemEntry(hatchet.itemId) == null || animation(hatchet) < 0) continue;
                if (devoted == null || hatchet.power(120) > devoted.power(120)) devoted = hatchet;
            }
            if (devoted != null) return devoted;
        }
        Native950WoodcuttingTables.Hatchet best = Native950InventionTools.hatchet(player);
        for (Native950WoodcuttingTables.Hatchet hatchet : Native950WoodcuttingTables.hatchets()) {
            if (level < hatchet.level || !holds(player,hatchet.itemId)) continue;
            if (itemEntry(hatchet.itemId) == null || animation(hatchet) < 0) continue;
            if (best == null || hatchet.power(level) > best.power(level)
                    || hatchet.power(level) == best.power(level) && carried(player,hatchet.itemId) > carried(player,best.itemId)) best = hatchet;
        }
        return best;
    }

    /**
     * SKILLS15 woodcutting: equal cutting power prefers the wielded hatchet, then a backpack one, over the tool belt
     * (Woodcutting update history, 19 May 2009: "Woodcutting ... now try to use the axe ... you're currently wielding";
     * otherwise every character's belt bronze hatchet would shadow the dwarven army axe and its wooden knots).
     */
    private static int carried(Player player, int itemId) {
        return player.getEquipment().getWeaponId() == itemId ? 2 : player.getInventory().containsItem(itemId,1) ? 1 : 0;
    }

    private static boolean holds(Player player, int itemId) {
        return player.getInventory().containsItem(itemId,1)
                || player.getEquipment().getWeaponId() == itemId
                || Native950Toolbelt.has(player,itemId);
    }

    /** Belt admission for the hatchet row: the identity, level and chop sequence must all verify. */
    public static boolean beltSupported(int itemId) {
        Native950WoodcuttingTables.Hatchet hatchet = Native950WoodcuttingTables.hatchet(itemId);
        if (hatchet == null || !hatchet.beltable) return false;
        return itemEntry(itemId) != null && animation(hatchet) >= 0;
    }

    /** Only the paired-cache, named Lumberjack role is emitted; old regular IDs were repurposed. */
    public static int animation(AxeDef axe) {
        if (axe==null || !verify("item",axe.itemId,19,8) || !verify("sequence",axe.specialEmote,20,7)) return -1;
        ItemDefinitions item = strictItem(axe.itemId);
        return item!=null && item.getCSOpcode(8835,-1)==axe.specialEmote ? axe.specialEmote : -1;
    }

    /**
     * The retail chop animation is the hatchet's own default (item param 8827); param 8835 is the
     * cosmetic "Lumberjack Woodcutting" override the third pass emitted for every swing.
     */
    public static int animation(Native950WoodcuttingTables.Hatchet hatchet) {
        if(hatchet!=null){int augmented=Native950InventionTools.animation(hatchet.itemId,Skills.WOODCUTTING);if(augmented>=0)return augmented;}
        if (hatchet == null || !Native950WoodcuttingAssets.pin("item",hatchet.itemId)
                || !Native950WoodcuttingAssets.pin("sequence",hatchet.chopSequence)) return -1;
        ItemDefinitions item = strictItem(hatchet.itemId);
        return item != null && item.getCSOpcode(8827,-1) == hatchet.chopSequence ? hatchet.chopSequence : -1;
    }

    public static boolean validStump(TreeDefinitions type) {
        if (type==TreeDefinitions.TEAK) return true; // Original definition deliberately removes the tree with no stump.
        int id=type.getStumpId();
        if (!verify("object",id,16,8)) return false;
        ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
        return "Tree stump".equalsIgnoreCase(d.name) && d.transforms==null;
    }

    /** Shared eternal-tree life. Refined can extend an expired tree by30seconds, at most five times. */
    private static final Map<String,TimedLife> TIMED = new java.util.concurrent.ConcurrentHashMap<>();
    public static final long TIMED_LIFE_MILLIS = 5 * 60 * 1000L;
    static final long TIMED_EXTENSION_MILLIS = 30_000L;
    static java.util.function.LongSupplier timedClock = () -> System.nanoTime()/1_000_000L;
    private static final class TimedLife {
        final WorldObject tree; long deadline; int extensions;
        TimedLife(WorldObject tree,long now){this.tree=tree;deadline=now+TIMED_LIFE_MILLIS;}
    }
    private static String timedKey(WorldObject tree){return tree.getPlane()+":"+tree.getX()+":"+tree.getY()+":"+tree.getType();}
    private static boolean timedCurrent(WorldObject tree){
        if(tree==null||tree.getType()<0||tree.getType()>22)return false;
        Native950WoodcuttingTables.Tree row=Native950WoodcuttingTables.tree(tree.getId());
        return row!=null&&row.family().is("timed")&&World.getObjectWithType(tree,tree.getType())==tree;
    }
    static synchronized int timedLifeSeconds(WorldObject tree) {
        if(!timedCurrent(tree))return 0;
        TimedLife life=TIMED.get(timedKey(tree));
        long remaining=life==null||life.tree!=tree?TIMED_LIFE_MILLIS:life.deadline-timedClock.getAsLong();
        return (int)Math.min(TIMED_LIFE_MILLIS/1000L,Math.max(0L,(remaining+999L)/1000L));
    }
    /** Compatibility entry for timer inspection/expiry without a gathering perk. */
    public static boolean timedLifeExpired(WorldObject tree){return timedLifeExpired(null,tree);}
    /** Called only after a successful native chop. The shared limit belongs to the exact current tree. */
    public static synchronized boolean timedLifeExpired(Player player,WorldObject tree) {
        if(!timedCurrent(tree))return false;
        String key=timedKey(tree);long now=timedClock.getAsLong();TimedLife life=TIMED.get(key);
        if(life==null||life.tree!=tree){TIMED.put(key,new TimedLife(tree,now));return false;}
        if(now<life.deadline)return false;
        if(life.extensions<5&&player!=null&&player.isNative950()&&inReach(player,tree)
                &&Native950InventionToolPerks.refinedKeeps(player,Skills.WOODCUTTING)){
            life.extensions++;life.deadline=now+TIMED_EXTENSION_MILLIS;return false;
        }
        TIMED.remove(key,life);return true;
    }
    /** Test hook: expires the current life without resetting its shared extension limit. */
    public static synchronized void expireTimedLife(WorldObject tree) {
        if(!timedCurrent(tree))return;
        String key=timedKey(tree);long now=timedClock.getAsLong();TimedLife life=TIMED.get(key);
        if(life==null||life.tree!=tree){life=new TimedLife(tree,now);TIMED.put(key,life);}
        life.deadline=now-1;
    }

    /** The stump this loc leaves behind, re-checked against the cache before it is spawned. */
    public static boolean validStump(Native950WoodcuttingTables.Tree row) {
        if (row == null) return false;
        if (row.stumpId < 0) return true; // The tree is removed for its respawn instead.
        if (!Native950WoodcuttingAssets.pin("object",row.stumpId)) return false;
        ObjectDefinitions stump = ObjectDefinitions.getObjectDefinitions(row.stumpId);
        ObjectDefinitions tree = ObjectDefinitions.getObjectDefinitions(row.objectId);
        return stump != null && stump.loaded && stump.transforms == null
                && tree != null && stump.sizeX == tree.sizeX && stump.sizeY == tree.sizeY;
    }

    /**
     * The leafy crown drawn above a mainland trunk. The map keeps it on the plane above, centred on
     * the trunk, so replacing the trunk with a stump otherwise leaves the crown floating. A 1x1
     * trunk carries a 3x3 crown one tile south-west; a larger trunk carries a crown of the same
     * size, or two tiles larger, on that same centre. The crown is not itself choppable.
     */
    public static WorldObject canopy(WorldObject trunk) {
        if (!squareTrunk(trunk)) return null;
        ObjectDefinitions def = trunk.getDefinitions();
        WorldObject best = null;
        int bestDelta = 99;
        boolean bestExact = false;
        for (int delta = 0; delta <= 2; delta++) {
            WorldObject crown = objectAt(trunk.getX() - delta, trunk.getY() - delta, trunk.getPlane() + 1, 10);
            if (!crownFits(def, trunk.getRotation(), crown, delta)) continue;
            boolean exact = crown.getDefinitions().name.equalsIgnoreCase(def.name);
            if (best == null || (exact && !bestExact) || (exact == bestExact && delta < bestDelta)) {
                best = crown;
                bestDelta = delta;
                bestExact = exact;
            }
        }
        return best;
    }

    /**
     * True when a player on {@code viewerPlane} is shown this crown. Same question Tutorial Island
     * asks of its own crowns: the crown's own placement, not whatever is standing on the trunk tile
     * now. After the chop that tile is the stump, and a check of the live object would refuse the
     * delete, leaving the leaves up.
     */
    public static boolean upperCanopy(WorldObject crown, int viewerPlane) {
        if (crown == null || crown.getType() != 10 || viewerPlane != crown.getPlane() - 1) return false;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        ObjectDefinitions def;
        try { def = crown.getDefinitions(); } catch (RuntimeException unavailable) { return false; }
        if (def == null || !def.loaded || def.sizeX != def.sizeY || def.sizeX < 2 || choppable(def)) return false;
        for (int delta = 0; delta <= 2; delta++) {
            int trunkSize = def.sizeX - delta * 2;
            if (trunkSize < 1 || (trunkSize == 1 && def.sizeX < 3)) continue;
            WorldObject trunk = mapObject(crown.getX() + delta, crown.getY() + delta, crown.getPlane() - 1, 10);
            if (trunk == null || trunk.getRotation() != crown.getRotation() || row(null, trunk) == null) continue;
            ObjectDefinitions trunkDef = trunk.getDefinitions();
            if (trunkDef.sizeX != trunkSize || trunkDef.sizeY != trunkSize) continue;
            if (canopyName(trunkDef.name, def.name)) return true;
        }
        return false;
    }

    /** Hide the crown for the same respawn as the stump, and bring it back only with the original trunk. */
    public static void hideCanopy(final WorldObject trunk, long timeMillis) {
        final WorldObject crown = canopy(trunk);
        if (crown == null) return;
        final int treeId = trunk.getId();
        final int type = trunk.getType();
        World.removeObject(crown);
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                WorldObject live = World.getObjectWithType(trunk, type);
                if (live == null || live.getId() != treeId) return;
                if (World.getObjectWithType(crown, crown.getType()) != null) return;
                World.spawnObject(crown);
            }
        }, Utils.msToTicks(timeMillis));
    }

    private static boolean squareTrunk(WorldObject trunk) {
        if (trunk == null || trunk.getType() != 10 || trunk.getPlane() >= 3) return false;
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        ObjectDefinitions def;
        try { def = trunk.getDefinitions(); } catch (RuntimeException unavailable) { return false; }
        return def != null && def.loaded && def.sizeX == def.sizeY && def.sizeX >= 1 && def.sizeX <= 16;
    }

    private static boolean crownFits(ObjectDefinitions trunk, int rotation, WorldObject crown, int delta) {
        if (crown == null || crown.getRotation() != rotation) return false;
        ObjectDefinitions def;
        try { def = crown.getDefinitions(); } catch (RuntimeException unavailable) { return false; }
        if (def == null || !def.loaded || def.sizeX != def.sizeY || choppable(def)) return false;
        if (def.sizeX < trunk.sizeX || ((def.sizeX - trunk.sizeX) & 1) != 0) return false;
        if ((def.sizeX - trunk.sizeX) / 2 != delta) return false;
        if (trunk.sizeX == 1 && def.sizeX < 3) return false;
        return canopyName(trunk.name, def.name);
    }

    /** A maple crown is just named Tree. Anything else has to share the trunk's own name. */
    private static boolean canopyName(String trunk, String crown) {
        if (trunk == null || crown == null || "null".equalsIgnoreCase(crown)) return false;
        return crown.equalsIgnoreCase(trunk) || "Tree".equalsIgnoreCase(crown);
    }

    private static boolean choppable(ObjectDefinitions def) {
        if (def == null || def.options == null) return false;
        for (String option : def.options) {
            if (option == null) continue;
            if (option.equalsIgnoreCase("Chop down") || option.equalsIgnoreCase("Chop") || option.equalsIgnoreCase("Cut down"))
                return true;
        }
        return false;
    }

    private static WorldObject objectAt(int x, int y, int plane, int type) {
        if (plane < 0 || plane > 3) return null;
        try { return World.getObjectWithType(new WorldTile(x, y, plane), type); }
        catch (RuntimeException unavailable) { return null; }
    }

    /** The map's own loc, still the tree after a stump has been spawned over it. */
    private static WorldObject mapObject(int x, int y, int plane, int type) {
        if (plane < 0 || plane > 3 || type < 0 || type >= com.rs.game.Region.OBJECT_SLOTS.length) return null;
        try {
            int regionId = ((x >> 6) << 8) | (y >> 6);
            return World.getRegion(regionId, true).getRealObject(plane, x & 63, y & 63, type);
        } catch (RuntimeException unavailable) { return null; }
    }

    /** Exact950 item identities, stack semantics and Wield/Light operations for both skills. */
    public static Native950ItemCatalog.Entry itemEntry(int id) {
        boolean legacyPin = verify("item",id,19,8);
        boolean fourthPin = Native950WoodcuttingAssets.pin("item",id);
        if (!legacyPin && !fourthPin) return null;
        ItemDefinitions item=strictItem(id);
        if (item==null || item.certTemplateId!=-1 || item.lendTemplateId!=-1 || item.bindTemplateId!=-1
                || item.shardTemplateId!=-1 || item.isStackable() && !Native950WoodcuttingSkills15.stackableProduce(id)) return null; // SKILLS15 woodcutting: crystal fragments stack
        boolean axe=Native950WoodcuttingTables.hatchet(id)!=null;
        if (!axe) for(AxeDef candidate:AxeDef.ALL)axe|=candidate.itemId==id;
        String[] options=new String[5];
        if (axe) {
            if (item.getEquipSlot()!=3 || !item.containsInventoryOption(1,"Wield")
                    || item.getMaleWornModelId1()<0 || item.getFemaleWornModelId1()<0) return null;
            options[1]="Wield";
            return new Native950ItemCatalog.Entry(id,item.getName(),false,options,3,2);
        }
        Native950ItemCatalog.Entry skillItem = Native950WoodcuttingItems.itemEntry(id,item);
        if (skillItem != null) return skillItem;
        if (!item.containsInventoryOption(1,"Light")) return null;
        options[1]="Light";
        return new Native950ItemCatalog.Entry(id,item.getName(),false,options);
    }
    /**
     * Strict 950 decode, memoized per cache store: every chop tick consults the hatchet's params, and an
     * uncached read decompresses the whole 256-item group from disk each time (live population profiling).
     * Callers only read the returned definition.
     */
    private static final java.util.Map<Integer,ItemDefinitions> STRICT_ITEMS=new java.util.HashMap<>();
    private static Object strictItemsStore;
    static synchronized ItemDefinitions strictItem(int id) {
        if (strictItemsStore != Cache.STORE) { STRICT_ITEMS.clear(); strictItemsStore = Cache.STORE; }
        if (STRICT_ITEMS.containsKey(id)) return STRICT_ITEMS.get(id);
        ItemDefinitions decoded;
        try { decoded = ItemDefinitions.decodeStrict947(id,Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255),null); }
        catch (RuntimeException invalid) { decoded = null; }
        STRICT_ITEMS.put(id, decoded);
        return decoded;
    }

    /** Every pinned identity and every table row must still match the shipped 950 cache. */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Woodcutting requires the current950 cache");
        for (String key : PINS.stringPropertyNames()) {
            int dot = key.indexOf('.');
            String kind = key.substring(0,dot);
            int id = Integer.parseInt(key.substring(dot+1));
            int index = "object".equals(kind) ? 16 : "item".equals(kind) ? 19 : 20;
            if (!verify(kind,id,index,"sequence".equals(kind)?7:8))
                throw new IllegalStateException("Changed950 woodcutting asset "+key);
        }
        Native950WoodcuttingTables.verify();
        Native950WoodcuttingSkills15.verify(); // SKILLS15 woodcutting: drop/nest tables and their item pins
        for (Native950WoodcuttingTables.Elder elder : Native950WoodcuttingTables.elders()) {
            com.rs.cache.loaders.VarBitDefinitions bit = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(elder.varbit);
            if (bit == null || bit.baseVar != elder.varp || !Native950WoodcuttingAssets.pin("varp",bit.baseVar)) // SKILLS15 woodcutting: per-row varp (Grove elder 10897)
                throw new IllegalStateException("Elder tree varbit "+elder.varbit+" changed");
        }
        for (Native950WoodcuttingTables.Hatchet hatchet : Native950WoodcuttingTables.hatchets())
            if (animation(hatchet) < 0 || itemEntry(hatchet.itemId) == null)
                throw new IllegalStateException("Unusable950 hatchet "+hatchet.itemId);
        for (Native950WoodcuttingTables.Tree row : Native950WoodcuttingTables.trees()) {
            if (!validStump(row)) throw new IllegalStateException("Invalid950 stump for loc "+row.objectId);
            if (row.family().yieldsLog() && itemEntry(row.family().logId) == null)
                throw new IllegalStateException("Unusable950 log "+row.family().logId);
        }
    }

    private static synchronized boolean verify(String kind,int id,int index,int shift) {
        if (Cache.STORE==null || !Cache.isFlatReadOnly()) return false;
        if (verifiedStore!=Cache.STORE) { verifiedStore=Cache.STORE;verified.clear(); }
        String key=kind+"."+id;
        if (!verified.containsKey(key)) {
            String expected=PINS.getProperty(key);boolean valid=false;
            if (expected!=null) try {
                byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                if(bytes!=null) {
                    StringBuilder hex=new StringBuilder();
                    for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hex.append(String.format("%02x",b&255));
                    valid=expected.equals(hex.toString());
                }
            } catch(Exception invalid) { valid=false; }
            verified.put(key,valid);
        }
        return verified.get(key);
    }
    private static Properties pins() {
        Properties result=new Properties();
        try(InputStream in=Native950Woodcutting.class.getResourceAsStream("/native950/woodcutting-assets-950.properties")) {
            if(in==null)throw new IllegalStateException("Missing950 woodcutting bindings");
            result.load(in);return result;
        } catch(java.io.IOException invalid) {throw new ExceptionInInitializerError(invalid);}
    }
}
