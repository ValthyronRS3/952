package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The fourth-pass Woodcutting data tables: tree families (RS3 wiki Module:SkillUtils/TreeData plus
 * the per-tree infobox respawn times), every choppable loc in the shipped 950 map, the elder-tree
 * transform parents, the hatchet tiers (item params 771/485/8827/8835), the bird's nest tables and
 * the wood boxes. No value is computed here; the tables are read from resources/native950 so the
 * numbers stay reviewable next to their wiki citation.
 */
public final class Native950WoodcuttingTables {
    private static final Map<String, Family> FAMILIES = new LinkedHashMap<>();
    private static final Map<Integer, Tree> TREES = new TreeMap<>();
    private static final Map<Integer, Elder> ELDERS = new TreeMap<>();
    private static final Map<Integer, Hatchet> HATCHETS = new TreeMap<>();
    private static final List<Hatchet> HATCHET_ORDER = new ArrayList<>();
    private static final List<Nest> NEST_TYPES = new ArrayList<>(), SEEDS = new ArrayList<>(), RINGS = new ArrayList<>();
    private static final Map<Integer, Box> BOXES = new TreeMap<>();
    private static final List<Box> BOX_ORDER = new ArrayList<>();

    static {
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-trees-950.tsv")) {
            Family family = new Family(r);
            FAMILIES.put(family.name, family);
        }
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-tree-objects-950.tsv")) {
            Tree tree = new Tree(r);
            if (TREES.put(tree.objectId, tree) != null) throw new IllegalStateException("Duplicate Woodcutting loc " + tree.objectId);
        }
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-elder-950.tsv")) {
            Elder elder = new Elder(r);
            ELDERS.put(elder.parentId, elder);
        }
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-hatchets-950.tsv")) {
            Hatchet hatchet = new Hatchet(r);
            HATCHETS.put(hatchet.itemId, hatchet);
            HATCHET_ORDER.add(hatchet);
        }
        Collections.sort(HATCHET_ORDER, (a, b) -> a.effectivePower != b.effectivePower ? Integer.compare(a.effectivePower, b.effectivePower) : Integer.compare(a.level, b.level));
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-nests-950.tsv")) {
            Nest nest = new Nest(r);
            if ("type".equals(r[0])) NEST_TYPES.add(nest);
            else if ("seeds".equals(r[0])) SEEDS.add(nest);
            else if ("ring".equals(r[0])) RINGS.add(nest);
            else throw new IllegalStateException("Unknown bird's nest table " + r[0]);
        }
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-woodboxes-950.tsv")) {
            Box box = new Box(r);
            BOXES.put(box.itemId, box);
            BOX_ORDER.add(box);
        }
    }

    private Native950WoodcuttingTables() { }

    /** One retail tree type: level, XP, the wiki chance/ratio pair, felling, respawn and produce. */
    public static final class Family {
        public final String name, option, flags;
        public final int level, xp10, chance10000, ratio10000, fell256, respawnMin, respawnMax, logId;
        public final boolean nests;
        Family(String[] r) {
            name = r[0]; level = Integer.parseInt(r[1]); xp10 = Integer.parseInt(r[2]);
            chance10000 = Integer.parseInt(r[3]); ratio10000 = Integer.parseInt(r[4]);
            fell256 = Integer.parseInt(r[5]); respawnMin = Integer.parseInt(r[6]); respawnMax = Integer.parseInt(r[7]);
            logId = Integer.parseInt(r[8]); nests = "1".equals(r[9]); option = r[10]; flags = r[11];
            if (level < 1 || level > 120 || xp10 < 1 || chance10000 < 1 || ratio10000 < 1
                    || fell256 < 0 || fell256 > 256 || respawnMin < 0 || respawnMax < respawnMin)
                throw new IllegalStateException("Invalid Woodcutting family " + name);
        }
        public double xp() { return xp10 / 10.0; }
        public boolean is(String flag) {
            for (String value : flags.split(",")) if (value.equals(flag)) return true;
            return false;
        }
        /** Choking/creeping ivy and the un-barked hollow tree award XP without an item. */
        public boolean yieldsLog() { return logId > 0; }
    }

    /** One placed loc id and the stump it leaves behind (-1 removes the tree instead). */
    public static final class Tree {
        public final int objectId, stumpId;
        public final String familyName, name, size;
        Tree(String[] r) {
            objectId = Integer.parseInt(r[0]); familyName = r[1]; stumpId = Integer.parseInt(r[2]);
            name = r.length > 3 ? r[3] : ""; size = r.length > 4 ? r[4] : "";
            if (objectId < 0 || !FAMILIES.containsKey(familyName)) throw new IllegalStateException("Invalid Woodcutting loc row " + objectId);
        }
        public Family family() { return FAMILIES.get(familyName); }
    }

    /** An elder tree's unnamed transform parent, its per-player varbit and the two child locs. */
    public static final class Elder {
        public final int parentId, varbit, fullId, depletedId;
        /** SKILLS15 woodcutting: the varbit values of the full/branchless forms and the varbit's varp (Grove elder 3/4, varp 10897). */
        public final int fullValue, depletedValue, varp;
        Elder(String[] r) {
            parentId = Integer.parseInt(r[0]); varbit = Integer.parseInt(r[1]);
            fullId = Integer.parseInt(r[2]); depletedId = Integer.parseInt(r[3]);
            fullValue = r.length > 4 ? Integer.parseInt(r[4]) : 0; depletedValue = r.length > 5 ? Integer.parseInt(r[5]) : 1;
            varp = r.length > 6 ? Integer.parseInt(r[6]) : 3881;
        }
        /** True when this parent's forms are owned by another system's varbit (the Grove elder shows only at Grove tier 3). */
        public boolean shared() { return fullValue != 0; }
    }

    public static final class Hatchet {
        public final int itemId, level, power, chopSequence, lumberjackSequence, proficiencyLevel, proficiencyPower;
        /** SKILLS15 woodcutting: the cutting power the wiki gives when it differs from param 485 (blessed hatchet = bronze). */
        public final int effectivePower;
        public final String name;
        public final boolean beltable;
        Hatchet(String[] r) {
            itemId = Integer.parseInt(r[0]); name = r[1]; level = Integer.parseInt(r[2]); power = Integer.parseInt(r[3]);
            chopSequence = Integer.parseInt(r[4]); lumberjackSequence = Integer.parseInt(r[5]);
            beltable = "1".equals(r[6]); proficiencyLevel = Integer.parseInt(r[7]); proficiencyPower = Integer.parseInt(r[8]);
            effectivePower = r.length > 9 ? Integer.parseInt(r[9]) : power;
            if (level < 1 || level > 120 || power < 100 || effectivePower < 100) throw new IllegalStateException("Invalid hatchet row " + itemId);
        }
        /** Primal and bloom-and-blight gain +20 cutting power at Woodcutting 106 (wiki: Hatchets). */
        public int power(int level) { return proficiencyLevel > 0 && level >= proficiencyLevel ? effectivePower + proficiencyPower : effectivePower; }
    }

    public static final class Nest {
        public final int itemId, weight, reward;
        public final String name;
        Nest(String[] r) {
            itemId = Integer.parseInt(r[1]); weight = Integer.parseInt(r[2]); reward = Integer.parseInt(r[3]); name = r[4];
            if (weight < 1) throw new IllegalStateException("Invalid bird's nest weight " + itemId);
        }
    }

    public static final class Box {
        public final int itemId, level, maxTreeLevel, baseCapacity, namedLog;
        public final String name;
        Box(String[] r) {
            itemId = Integer.parseInt(r[0]); level = Integer.parseInt(r[1]); maxTreeLevel = Integer.parseInt(r[2]);
            baseCapacity = Integer.parseInt(r[3]); namedLog = Integer.parseInt(r[4]); name = r[5];
        }
        /** Initial capacity plus ten per passed Woodcutting milestone (wiki Template:Wood box types). */
        public int capacity(int woodcuttingLevel) {
            int capacity = baseCapacity;
            for (int milestone = 5; milestone <= 105; milestone += 10) if (woodcuttingLevel >= milestone) capacity += 10;
            return capacity;
        }
        public int maximumCapacity() { return baseCapacity + 110; }
    }

    public static Family family(String name) { return name == null ? null : FAMILIES.get(name); }
    public static List<Family> families() { return Collections.unmodifiableList(new ArrayList<>(FAMILIES.values())); }
    public static Tree tree(int objectId) { return TREES.get(objectId); }
    public static List<Tree> trees() { return Collections.unmodifiableList(new ArrayList<>(TREES.values())); }
    public static Elder elder(int parentObjectId) { return ELDERS.get(parentObjectId); }
    public static List<Elder> elders() { return Collections.unmodifiableList(new ArrayList<>(ELDERS.values())); }
    public static Hatchet hatchet(int itemId) { return HATCHETS.get(itemId); }
    /** Weakest first: the caller walks it in reverse to prefer the strongest usable hatchet. */
    public static List<Hatchet> hatchets() { return Collections.unmodifiableList(HATCHET_ORDER); }
    public static List<Nest> nestTypes() { return Collections.unmodifiableList(NEST_TYPES); }
    public static List<Nest> nestSeeds() { return Collections.unmodifiableList(SEEDS); }
    public static List<Nest> nestRings() { return Collections.unmodifiableList(RINGS); }
    public static boolean isNest(int itemId) { for (Nest n : NEST_TYPES) if (n.itemId == itemId) return true; return Native950WoodcuttingSkills15.isNest(itemId); } // SKILLS15 woodcutting: tier 3 Grove nests
    public static Nest nest(int itemId) {
        for (Nest n : NEST_TYPES) if (n.itemId == itemId) return n;
        Native950WoodcuttingSkills15.NestRow s15 = Native950WoodcuttingSkills15.nest(itemId); // SKILLS15 woodcutting: tier 3 Grove nests
        return s15 == null ? null : new Nest(new String[]{s15.kind, String.valueOf(s15.itemId), String.valueOf(s15.weight), String.valueOf(s15.reward), s15.name});
    }
    public static Box box(int itemId) { return BOXES.get(itemId); }
    public static List<Box> boxes() { return Collections.unmodifiableList(BOX_ORDER); }

    /** The family whose produce this log is, used by the wood boxes to police what may be stored. */
    public static Family familyForLog(int logId) {
        for (Family family : FAMILIES.values()) if (family.logId == logId) return family;
        return null;
    }

    /** Weighted pick over one of the nest tables. */
    public static Nest pick(List<Nest> table, int sample) {
        int total = 0;
        for (Nest row : table) total += row.weight;
        int target = Math.floorMod(sample, Math.max(1, total));
        for (Nest row : table) { target -= row.weight; if (target < 0) return row; }
        return table.isEmpty() ? null : table.get(table.size() - 1);
    }

    public static int weightTotal(List<Nest> table) {
        int total = 0;
        for (Nest row : table) total += row.weight;
        return total;
    }

    /** Every table row must still match the pinned 950 definition it was written from. */
    static void verify() {
        Native950WoodcuttingAssets.verifyAll();
        for (Tree tree : TREES.values()) {
            if (!Native950WoodcuttingAssets.pin("object", tree.objectId)) throw new IllegalStateException("Unpinned Woodcutting loc " + tree.objectId);
            ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(tree.objectId);
            if (!definitions.loaded || definitions.name == null || !definitions.name.equals(tree.name))
                throw new IllegalStateException("Renamed Woodcutting loc " + tree.objectId);
            boolean option = false;
            if (definitions.options != null)
                for (String value : definitions.options) option |= tree.family().option.equalsIgnoreCase(value);
            if (!option) throw new IllegalStateException("Woodcutting loc " + tree.objectId + " lost its " + tree.family().option + " option");
            if (!(definitions.sizeX + "x" + definitions.sizeY).equals(tree.size))
                throw new IllegalStateException("Resized Woodcutting loc " + tree.objectId);
            if (tree.stumpId > 0) {
                if (!Native950WoodcuttingAssets.pin("object", tree.stumpId)) throw new IllegalStateException("Unpinned Woodcutting stump " + tree.stumpId);
                ObjectDefinitions stump = ObjectDefinitions.getObjectDefinitions(tree.stumpId);
                if (!stump.loaded || stump.transforms != null || stump.sizeX != definitions.sizeX || stump.sizeY != definitions.sizeY)
                    throw new IllegalStateException("Woodcutting stump " + tree.stumpId + " no longer matches loc " + tree.objectId);
            }
        }
        for (Elder elder : ELDERS.values()) {
            if (!Native950WoodcuttingAssets.pin("object", elder.parentId) || !Native950WoodcuttingAssets.pin("varbit", elder.varbit))
                throw new IllegalStateException("Unpinned elder tree parent " + elder.parentId);
            ObjectDefinitions parent = ObjectDefinitions.getObjectDefinitions(elder.parentId);
            if (!parent.loaded || parent.transforms == null || parent.transforms.length <= Math.max(elder.fullValue, elder.depletedValue) || parent.configFileId != elder.varbit
                    || parent.transforms[elder.fullValue] != elder.fullId || parent.transforms[elder.depletedValue] != elder.depletedId)
                throw new IllegalStateException("Elder tree parent " + elder.parentId + " changed");
        }
        for (Hatchet hatchet : HATCHET_ORDER) {
            if (!Native950WoodcuttingAssets.pin("item", hatchet.itemId) || !Native950WoodcuttingAssets.pin("sequence", hatchet.chopSequence)
                    || !Native950WoodcuttingAssets.pin("sequence", hatchet.lumberjackSequence))
                throw new IllegalStateException("Unpinned hatchet " + hatchet.itemId);
            ItemDefinitions item = ItemDefinitions.getItemDefinitions(hatchet.itemId);
            if (!hatchet.name.equals(item.getName()) || item.getCSOpcode(771, -1) != hatchet.level
                    || item.getCSOpcode(485, -1) != hatchet.power || item.getCSOpcode(8827, -1) != hatchet.chopSequence
                    || item.getCSOpcode(8835, -1) != hatchet.lumberjackSequence)
                throw new IllegalStateException("Hatchet " + hatchet.itemId + " cache parameters changed");
        }
        for (Family family : FAMILIES.values())
            if (family.yieldsLog() && !Native950WoodcuttingAssets.pin("item", family.logId))
                throw new IllegalStateException("Unpinned log " + family.logId);
        for (Nest nest : NEST_TYPES) {
            if (!Native950WoodcuttingAssets.pin("item", nest.itemId)) throw new IllegalStateException("Unpinned bird's nest " + nest.itemId);
            if (nest.reward > 0 && !Native950WoodcuttingAssets.pin("item", nest.reward)) throw new IllegalStateException("Unpinned nest reward " + nest.reward);
        }
        for (Nest nest : SEEDS) if (!Native950WoodcuttingAssets.pin("item", nest.itemId)) throw new IllegalStateException("Unpinned nest seed " + nest.itemId);
        for (Nest nest : RINGS) if (!Native950WoodcuttingAssets.pin("item", nest.itemId)) throw new IllegalStateException("Unpinned nest ring " + nest.itemId);
        if (weightTotal(SEEDS) != 1000 || weightTotal(RINGS) != 100 || weightTotal(NEST_TYPES) != 1000)
            throw new IllegalStateException("Bird's nest tables no longer normalise");
        for (Box box : BOX_ORDER) {
            if (!Native950WoodcuttingAssets.pin("item", box.itemId)) throw new IllegalStateException("Unpinned wood box " + box.itemId);
            ItemDefinitions item = ItemDefinitions.getItemDefinitions(box.itemId);
            if (!box.name.equals(item.getName()) || item.getCSOpcode(2645, -1) != box.level
                    || item.getCSOpcode(8836, -1) != box.maxTreeLevel || item.getCSOpcode(2655, -1) != box.namedLog)
                throw new IllegalStateException("Wood box " + box.itemId + " cache parameters changed");
        }
    }

    /** Case-insensitive option comparison used by the router and the loc admission. */
    static boolean sameOption(String option, String candidate) {
        return option != null && candidate != null && option.toLowerCase(Locale.ROOT).equals(candidate.toLowerCase(Locale.ROOT));
    }
}
