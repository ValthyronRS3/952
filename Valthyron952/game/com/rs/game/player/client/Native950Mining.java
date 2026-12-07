package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Store;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.game.hitbar.impl.MiningHitBar;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.mining.Mining;
import com.rs.game.player.actions.mining.MiningBase;
import com.rs.game.player.actions.mining.defs.RockDefinitions;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/** Cache admission for the original Mining action on revision 950; no second action scheduler. */
public final class Native950Mining {
    private static final Properties PINS = pins();
    private static Store verifiedStore;
    private static final Map<String, Boolean> verified = new HashMap<>();
    private static final Object RECLICK = new Object();

    public static final class PickaxeDef {
        public final int itemId;
        public final int level;
        public final int tier;
        public final int animationId;
        /** Module:MiningPicks/Data damage roll and hardness penetration. */
        public final int minDamage;
        public final int maxDamage;
        public final int penetration;
        /** The +0 item of the same smithed family; a +N swing sequence names the base or the top variant. */
        public final int familyBase;
        public final boolean toolbelt;
        public final String name;

        public PickaxeDef(int itemId, int level, int tier, int animationId) {
            this(itemId, level, tier, animationId, Math.max(1, tier / 2), Math.max(2, tier), 0, itemId, true, "Pickaxe");
        }

        PickaxeDef(int itemId, int level, int tier, int animationId, int minDamage, int maxDamage,
                   int penetration, int familyBase, boolean toolbelt, String name) {
            this.itemId = itemId;
            this.level = level;
            this.tier = tier;
            this.animationId = animationId;
            this.minDamage = minDamage;
            this.maxDamage = maxDamage;
            this.penetration = penetration;
            this.familyBase = familyBase;
            this.toolbelt = toolbelt;
            this.name = name;
        }
    }

    /** Every pickaxe of Module:MiningPicks/Data present in the 950 cache, strongest first. */
    public static final PickaxeDef[] PICKAXES = pickaxes();

    /** Diagnostic only: the damage the most recent native swing dealt, read by the acceptance programs. */
    public static volatile int lastSwingDamage;

    private Native950Mining() { }

    private static PickaxeDef[] pickaxes() {
        PickaxeDef[] rows = new PickaxeDef[Native950MiningData.pickaxes().size()];
        for (int i = 0; i < rows.length; i++) {
            Native950MiningData.Pickaxe row = Native950MiningData.pickaxes().get(i);
            rows[i] = new PickaxeDef(row.itemId, row.level, row.level, row.sequenceId, row.minDamage,
                    row.maxDamage, row.penetration, row.familyBase, row.toolbelt, row.name);
        }
        return rows;
    }

    public static void verifyCacheBindings() { Native950MiningData.verifyCacheBindings(); }

    public static boolean isRock(WorldObject rock) { return rock(rock) != null; }

    public static boolean accepts(WorldObject object,int option) {
        return rock(object)!=null && operation(options(object),option)!=null;
    }
    private static String[] options(WorldObject object) {
        return Native950MiningSandstone.known(object.getId())?Native950MiningSandstone.options(object):object.getDefinitions().options;
    }

    public static boolean start(Player player, WorldObject rock) {
        if (player == null || !player.isNative950()) return false;
        Native950MiningData.Rock row = rock(rock);
        return row != null && player.getActionManager().setAction(new Mining(rock, row));
    }

    /** Returns true only when this input belongs to the running same-rock action (including refusal). */
    static boolean reclick(Player p, WorldObject rock, int option) {
        if(rock==null || !"Mine".equalsIgnoreCase(operation(options(rock),option))
                || !(p.getActionManager().getAction() instanceof Mining))return false;
        Mining mining=(Mining)p.getActionManager().getAction();
        if(!mining.nativeReclickMatches(p,rock))return false;
        if(p.getTemporaryAttributtes().containsKey(RECLICK))return true;
        p.getTemporaryAttributtes().put(RECLICK,Boolean.TRUE);
        try {
        Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();
        com.rs.game.WorldTile origin=new com.rs.game.WorldTile(p);
        boolean permit=option==1?p.getControlerManager().processObjectClick1(rock)
                :option==2?p.getControlerManager().processObjectClick2(rock)
                :option==3?p.getControlerManager().processObjectClick3(rock)
                :option==4?p.getControlerManager().processObjectClick4(rock)
                :option==5&&p.getControlerManager().processObjectClick5(rock);
        if(!permit || controller!=p.getControlerManager().getControler() || channel!=p.getRealChannel()
                || !origin.matches(p) || !mining.nativeRefill(p,rock)) {
            if(p.getActionManager().getAction()==mining)p.getActionManager().forceStop();
        }
        return true;
        } finally {p.getTemporaryAttributtes().remove(RECLICK);}
    }

    /** Manual gem-bag transfers interrupt mining; automatic porter deliveries do not. */
    static void interruptForBag(Player p) {
        if(p.getActionManager().getAction() instanceof Mining)p.getActionManager().forceStop();
    }

    /** Router entry point: dispatch by the actual cache label, never by an assumed menu slot. */
    public static void objectOption(Player player, WorldObject rock, int option) {
        if (player == null || !player.isNative950() || rock == null) return;
        Native950MiningData.Rock row = rock(rock);
        if (row == null) return;
        String operation = operation(options(rock), option);
        if ("Prospect".equalsIgnoreCase(operation)) prospect(player, rock, row);
        else if ("Mine".equalsIgnoreCase(operation)) start(player, rock);
    }

    static String operation(String[] options, int option) {
        if (options == null || option < 1 || option > 5 || option > options.length) return null;
        String label = options[option - 1];
        return "Mine".equalsIgnoreCase(label) || "Prospect".equalsIgnoreCase(label) ? label : null;
    }

    /**
     * SKILLS15 mining: Prospect is instant since the 2019 rework (wiki Prospecting: "prospecting was reintroduced, now
     * displaying the level requirement, hitpoints, hardness, and XP multiplier"), so the pre-2011 "You examine the rock
     * for ores...." wait and its five-tick lock are gone. Retail draws the five lines of File:Prospect tooltip.png ("This
     * is a Runite rock / Level requirement : 50 / Hitpoints : 600 / Hardness : 75 / XP Multiplier : 76") in a tooltip; no
     * cache interface or client script carries that tooltip (LIMIT, status/mining-report.md), so the same five fields are
     * sent as one game message.
     */
    public static void prospect(Player player, WorldObject rock, Native950MiningData.Rock row) {
        if (player == null || row == null) return;
        player.getPackets().sendGameMessage(prospectText(prospectName(rock, row), row));
        Native950LeaguesGlobal.prospected(player);
    }

    static String prospectName(WorldObject rock, Native950MiningData.Rock row) {
        String name = Native950MiningSandstone.known(rock.getId()) ? row.cacheNames[0] : rock.getDefinitions().name;
        if (name == null || name.isEmpty()) name = row.cacheNames[0];
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** The tooltip's five fields; the multiplier is shown x100 ("XP Multiplier : 76" for runite's 0.76). */
    public static String prospectText(String name, Native950MiningData.Rock row) {
        String value = "<col=ff981f>";
        return "This is a " + name + ". Level requirement : " + value + row.level + "</col>, Hitpoints : " + value
                + row.durability + "</col>, Hardness : " + value + row.hardness + "</col>, XP Multiplier : " + value
                + Math.round(row.xpMultiplier * 100) + "</col>";
    }

    /** Human-readable description of what a rock row yields, used by Prospect and the ore-box report. */
    public static String outputDescription(Native950MiningData.Rock row) {
        if (row.essence) return "rune essence (pure essence from Mining 30), " + row.quantity + " per ore";
        if (row.gemKey != null) {
            StringBuilder text = new StringBuilder();
            for (Native950MiningData.Drop drop : Native950MiningData.gems(row.gemKey)) {
                if (text.length() > 0) text.append(", ");
                text.append(itemName(drop.itemId));
            }
            return text.toString();
        }
        return (row.quantity > 1 ? row.quantity + " x " : "") + itemName(row.outputItem);
    }

    public static String itemName(int id) {
        Native950ItemCatalog.Entry entry = itemEntry(id);
        return entry != null ? entry.name.toLowerCase(Locale.ROOT) : "ore";
    }

    /** The fourth-pass rock row for a placed object, or null when this scenery is not a minable rock. */
    public static Native950MiningData.Rock rock(WorldObject rock) {
        if (rock == null || Cache.STORE == null || !Cache.isFlatReadOnly()) return null;
        if (Native950MiningSandstone.known(rock.getId())) return Native950MiningSandstone.row(rock);
        try {
            ObjectDefinitions d = rock.getDefinitions();
            if (!d.loaded || d.transforms != null || d.sizeX < 1 || d.sizeY < 1
                    || d.sizeX > 16 || d.sizeY > 16) return null;
            Native950MiningData.Rock row = rock(d.name, d.options);
            if (row == null || !Native950MiningData.verifiedObject(rock.getId())) return null;
            // Ordinary rocks are placed as shape 10/11; the Mining Guild resource-dungeon veins are wall shape 0.
            if (!Native950Scenery.isHarvestableShape(rock) && !(rock.getType() == 0 && isVein(d.name))) return null;
            return Native950MiningSkills15.variant(rock.getId(), row); // SKILLS15 mining: enriched moulding guards share the name
        } catch (RuntimeException unavailable) { return null; }
    }

    public static Native950MiningData.Rock rock(String name, String[] options) {
        boolean mine = false;
        if (options != null) for (String option : options) mine |= "Mine".equalsIgnoreCase(option);
        return mine && name != null ? Native950MiningData.rock(name) : null;
    }

    private static boolean isVein(String name) {
        return name != null && name.toLowerCase(Locale.ROOT).endsWith(" vein");
    }

    /** Legacy enum view of a rock, for the original 910 contract/pet hooks and the existing tests. */
    public static RockDefinitions definition(WorldObject rock) { return legacy(rock(rock)); }

    public static RockDefinitions definition(String name, String[] options) { return legacy(rock(name, options)); }

    /** Rows without a 910 equivalent (limestone, primal, platinum, porcelain clay...) have no enum. */
    public static RockDefinitions legacy(Native950MiningData.Rock row) {
        if (row == null) return null;
        switch (row.key) {
            case "clay": return RockDefinitions.CLAY;
            case "soft_clay": return RockDefinitions.SOFT_CLAY;
            case "copper": return RockDefinitions.Copper_Ore;
            case "tin": return RockDefinitions.Tin_Ore;
            case "iron": return RockDefinitions.Iron_Ore;
            case "silver": return RockDefinitions.Silver_Ore;
            case "coal": return RockDefinitions.Coal_Ore;
            case "sandstone": return RockDefinitions.Sandstone_Ore;
            case "gold": return RockDefinitions.Gold_Ore;
            case "mithril": return RockDefinitions.Mithril_Ore;
            case "adamantite": return RockDefinitions.Adamant_Ore;
            case "luminite": return RockDefinitions.LUMINITE_ORE;
            case "granite": return RockDefinitions.Granite_Ore;
            case "runite": return RockDefinitions.Runite_Ore;
            case "orichalcite": return RockDefinitions.ORICHALCITE_ORE;
            case "drakolith": return RockDefinitions.DRAKOLITH_ORE;
            case "phasmatite": return RockDefinitions.PHASMATITE_ORE;
            case "necrite": return RockDefinitions.NECRITE_ORE;
            case "banite": return RockDefinitions.BANE_ORE;
            case "light_animica": return RockDefinitions.LIGHT_ORE;
            case "dark_animica": return RockDefinitions.DARK_ORE;
            case "seren_stone": return RockDefinitions.SEREN_STONE;
            case "concentrated_coal": return RockDefinitions.LRC_Coal_Ore;
            case "concentrated_gold": return RockDefinitions.LRC_Gold_Ore;
            case "common_gem": case "uncommon_gem": case "precious_gem": case "rare_gem": case "prifddinas_gem":
                return RockDefinitions.GEM_ROCK;
            default: return null;
        }
    }

    public static boolean current(WorldObject rock) {
        if (rock == null || rock.getType() < 0 || rock.getType() > 22) return false;
        if (rock instanceof Native950ArchaeologyTutorial.StorageView) return Native950ArchaeologyTutorial.storageCurrent(rock); // Campus storage retains its exact cache base and viewer.
        if (rock instanceof Native950ArchaeologyRelics.MonolithView) return Native950ArchaeologyRelics.monolithCurrent(rock); // BIG8: dig-site monolith multilocation child view
        if (Native950ConstructionFortAmenities.isAmenityForm(rock)) return Native950ConstructionFortAmenities.current(rock); // SKILLS11P2 construction: fort amenity views
        WorldObject actual = World.getRegion(rock.getRegionId()).getObjectWithType(
                rock.getPlane(), rock.getXInRegion(), rock.getYInRegion(), rock.getType());
        return actual != null && actual.getId() == rock.getId() && actual.getRotation() == rock.getRotation();
    }

    public static boolean inReach(Player player, WorldObject rock) {
        ObjectDefinitions d = rock.getDefinitions();
        int width = (rock.getRotation() & 1) == 0 ? d.sizeX : d.sizeY;
        int height = (rock.getRotation() & 1) == 0 ? d.sizeY : d.sizeX;
        int x = player.getX(), y = player.getY();
        if (player.getPlane() != rock.getPlane() || player.hasWalkSteps()) return false;
        boolean adjacent = x >= rock.getX() - 1 && x <= rock.getX() + width && y >= rock.getY() - 1 && y <= rock.getY() + height
                && !(x >= rock.getX() && x < rock.getX() + width && y >= rock.getY() && y < rock.getY() + height);
        // A wall-shaped vein is mined from its own tile: the player stands on the square the wall borders.
        if (rock.getType() == 0 && x == rock.getX() && y == rock.getY()) adjacent = true;
        return adjacent && RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x, y, player.getPlane(),
                player.getSize(), new ObjectStrategy(rock), false) == 0 && !RouteFinder.lastIsAlternative();
    }

    /** RS3 Mining#Pickaxes: equipped beats the tool belt, which beats the backpack; best usable within each. */
    public static PickaxeDef bestPickaxe(Player player) {
        int level = player.getSkills().getLevelForXp(Skills.MINING);
        PickaxeDef augmented=Native950InventionTools.pickaxe(player);
        if(augmented!=null)return augmented;
        if (Native950LeagueRelics.holds(player, Native950LeagueRelics.PICKAXE)) {
            for (PickaxeDef pickaxe : PICKAXES)
                if (itemEntry(pickaxe.itemId) != null && animation(pickaxe) >= 0) return pickaxe;
        }
        PickaxeDef equipped = null, belt = null, backpack = null;
        for (PickaxeDef pickaxe : PICKAXES) {
            if (level < pickaxe.level || itemEntry(pickaxe.itemId) == null || animation(pickaxe) < 0) continue;
            if (equipped == null && player.getEquipment().getWeaponId() == pickaxe.itemId) equipped = pickaxe;
            if (belt == null && Native950Toolbelt.has(player, pickaxe.itemId)) belt = pickaxe;
            if (backpack == null && player.getInventory().containsItem(pickaxe.itemId, 1)) backpack = pickaxe;
        }
        return equipped != null ? equipped : belt != null ? belt : backpack;
    }

    public static int animation(PickaxeDef pickaxe) {
        if(pickaxe!=null){int augmented=Native950InventionTools.animation(pickaxe.itemId,Skills.MINING);if(augmented>=0)return augmented;}
        if (pickaxe == null || !verifiedItem(pickaxe.itemId) || !verifiedSequence(pickaxe.animationId)) return -1;
        AnimationDefinitions sequence = AnimationDefinitions.getAnimationDefinitions(pickaxe.animationId);
        // The paired sequence names the held tool. No intermediate "+N" variant has its own sequence, so the
        // family's base or top swing is accepted; anything else (the obsolete 910 ids) is refused.
        return heldByFamily(sequence.leftHandItem, pickaxe) || heldByFamily(sequence.rightHandItem, pickaxe)
                ? pickaxe.animationId : -1;
    }

    private static boolean heldByFamily(int heldItem, PickaxeDef pickaxe) {
        if (heldItem == pickaxe.itemId) return true;
        Native950MiningData.Pickaxe held = Native950MiningData.pickaxe(heldItem);
        return held != null && held.familyBase == pickaxe.familyBase;
    }

    public static int animationDelay(int animationId) {
        // Keep the original engine delay unit (600 ms), using the paired sequence length.
        return Math.max(1, (AnimationDefinitions.getAnimationDefinitions(animationId).getEmoteTime() + 599) / 600);
    }

    /** RS Wiki Mining stamina milestones; visible Agility boosts extend capacity. */
    public static int staminaCapacity(int mining, int agility) {
        if (mining < 15) return 0;
        int base = mining >= 88 ? 110 : mining >= 71 ? 100 : mining >= 67 ? 90 : mining >= 57 ? 80
                : mining >= 46 ? 70 : mining >= 33 ? 60 : mining >= 26 ? 50 : mining >= 19 ? 40 : 30;
        return base + Math.max(1, Math.min(255, agility));
    }
    public static int staminaPercent(int stamina, int capacity) {
        return capacity <= 0 ? 100 : (int)Math.min(100L, Math.max(0L, stamina * 100L / capacity));
    }
    public static double staminaMultiplier(int mining, int stamina, int capacity) {
        if (mining < 15) return 1.0;
        if (capacity <= 0 || stamina <= 0) return 0.2;
        return stamina >= capacity ? 1.0 : 0.9;
    }

    public static void progress(Player player, int stamina, int oreProgress, int durability) {
        progress(player, stamina, oreProgress, durability, true);
    }

    /** Seren stones never drain stamina (Mining update history, 2020), so their yellow bar stays hidden. */
    public static void progress(Player player, int stamina, int oreProgress, int durability, boolean staminaDrain) {
        player.getNextHitBars().removeIf(bar -> bar instanceof MiningHitBar);
        player.getNextHitBars().add(!staminaDrain || (Native950GameSettings.has(player,42836)&&!Native950GameSettings.enabled(player,42836)) || player.getSkills().getLevel(Skills.MINING) < 15
                ? MiningHitBar.removeStamina() : MiningHitBar.stamina(stamina));
        player.getNextHitBars().add(MiningHitBar.progress((int)Math.min(100L, Math.max(0L, oreProgress * 100L / Math.max(1, durability)))));
    }

    public static void clearProgress(Player player) {
        player.getNextHitBars().removeIf(bar -> bar instanceof MiningHitBar);
        player.getNextHitBars().add(MiningHitBar.removeStamina());
        player.getNextHitBars().add(MiningHitBar.removeProgress());
    }

    public static boolean validEmptyRock(RockDefinitions type) {
        int id = type.getEmptyId();
        if (id < 0) return true;
        if (!verify("object", id, 16, 8)) return false;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        return "Rock".equalsIgnoreCase(d.name) && d.transforms == null;
    }

    public static Native950ItemCatalog.Entry itemEntry(int id) {
        if (!verifiedItem(id)) return null;
        ItemDefinitions item = strictItem(id);
        if (item == null || item.certTemplateId != -1 || item.lendTemplateId != -1 || item.bindTemplateId != -1
                || item.shardTemplateId != -1) return null;
        Native950MiningData.Pickaxe pickaxe = Native950MiningData.pickaxe(id);
        String[] options = new String[5];
        if (pickaxe != null) {
            if (item.isStackable() || item.getEquipSlot() != 3 || !item.containsInventoryOption(1, "Wield")
                    || item.getMaleWornModelId1() < 0 || item.getFemaleWornModelId1() < 0) return null;
            options[1] = "Wield";
            return new Native950ItemCatalog.Entry(id, item.getName(), false, options, 3, 2);
        }
        if (!Native950MiningData.isOutput(id)) return null;
        // Mined ore, gems, geodes, stone spirits and ore boxes keep the cache's own ordinary inventory menu.
        for (int slot = 0; slot < options.length; slot++)
            options[slot] = item.inventoryOptions == null || slot >= item.inventoryOptions.length
                    ? null : item.inventoryOptions[slot];
        return new Native950ItemCatalog.Entry(id, item.getName(), item.isStackable(), options);
    }

    /**
     * Strict 950 decode, memoized per cache store: bestPickaxe consults every pickaxe each swing, and an
     * uncached read decompresses the whole 256-item group from disk each time (live population profiling).
     * Callers only read the returned definition.
     */
    private static final java.util.Map<Integer, ItemDefinitions> STRICT_ITEMS = new java.util.HashMap<>();
    private static Object strictItemsStore;
    private static synchronized ItemDefinitions strictItem(int id) {
        if (strictItemsStore != Cache.STORE) { STRICT_ITEMS.clear(); strictItemsStore = Cache.STORE; }
        if (STRICT_ITEMS.containsKey(id)) return STRICT_ITEMS.get(id);
        ItemDefinitions decoded;
        try {
            decoded = ItemDefinitions.decodeStrict947(id, Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255), null);
        } catch (RuntimeException invalid) {
            decoded = null;
        }
        STRICT_ITEMS.put(id, decoded);
        return decoded;
    }

    static boolean verifiedItem(int id) { return Native950MiningData.verifiedItem(id) || verify("item", id, 19, 8); }

    static boolean verifiedSequence(int id) { return Native950MiningData.verifiedSequence(id) || verify("sequence", id, 20, 7); }

    private static synchronized boolean verify(String kind, int id, int index, int shift) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (verifiedStore != Cache.STORE) { verifiedStore = Cache.STORE; verified.clear(); }
        String key = kind + "." + id;
        if (!verified.containsKey(key)) {
            String expected = PINS.getProperty(key);
            boolean valid = false;
            if (expected != null) {
                try {
                    byte[] bytes = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                    if (bytes != null) {
                        StringBuilder hex = new StringBuilder();
                        for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes)) hex.append(String.format("%02x", b & 255));
                        valid = expected.equals(hex.toString());
                    }
                } catch (Exception invalid) {
                    valid = false;
                }
            }
            verified.put(key, valid);
        }
        return verified.get(key);
    }

    private static Properties pins() {
        Properties result = new Properties();
        try (InputStream in = Native950Mining.class.getResourceAsStream("/native950/mining-assets-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing 950 mining bindings");
            result.load(in);
            return result;
        } catch (java.io.IOException invalid) {
            throw new ExceptionInInitializerError(invalid);
        }
    }
}
