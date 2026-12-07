package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Fourth-pass Farming cache identity and per-family rules.
 *
 * <p>Owns {@code resources/native950/farming-fourthpass-950.properties} (this skill's own pin file;
 * the first-pass {@code farming-construction-assets-950.properties} is shared with Construction and
 * is never modified here) and {@code resources/native950/farming-stages-950.tsv}, the decoded 950
 * varbit morph bands of every crop.
 *
 * <p>Family ids continue the original 910 {@code FarmingManager.PatchType} ordinals so the existing
 * saved rows keep their meaning: 0 allotment, 1 tree, 2 hops, 3 flower, 4 fruit tree, 5 bush,
 * 6 herb; 8 mushroom, 9 cave nightshade and 10 cactus / 11 calquat are added by this pass.
 * The farming wiki pass (2026-09-26) adds 12 spirit tree, 13 elder tree, 14 money tree, 15 crystal tree,
 * 16 evil turnip and the Herblore Habitat 17 vine flower, 18 vine herb and 19 vine bush patches.
 */
final class Native950FarmingPatches {

    static final int ALLOTMENT = 0, TREE = 1, HOPS = 2, FLOWER = 3, FRUIT_TREE = 4, BUSH = 5,
            HERB = 6, MUSHROOM = 8, NIGHTSHADE = 9, CACTUS = 10, CALQUAT = 11,
            SPIRIT = 12, ELDER = 13, MONEY = 14, CRYSTAL = 15, EVIL_TURNIP = 16, VINE_FLOWER = 17, VINE_HERB = 18, VINE_BUSH = 19;

    private static final Properties PINS = new Properties();
    private static final Map<String, Boolean> CHECKED = new HashMap<>();
    private static Object store;

    static {
        try (InputStream in = Native950FarmingPatches.class.getResourceAsStream("/native950/farming-fourthpass-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing farming fourth-pass bindings");
            PINS.load(in);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Native950FarmingPatches() { }

    /** Same index/shift convention as the shared first-pass pin store. */
    static synchronized boolean pin(String kind, int id) {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
        if (store != Cache.STORE) { store = Cache.STORE; CHECKED.clear(); }
        String key = kind + "." + id;
        Boolean known = CHECKED.get(key);
        if (known != null) return known;
        boolean valid = false;
        String hash = PINS.getProperty(key);
        if (hash != null) {
            try {
                int index = kind.equals("object") ? 16 : kind.equals("item") ? 19 : kind.equals("sequence") ? 20 : kind.equals("struct") ? 22 : 2;
                int shift = kind.equals("sequence") ? 7 : kind.equals("struct") ? 5 : 8;
                byte[] data = kind.equals("varp") ? Cache.STORE.getIndexes()[2].getFile(60, id)
                        : kind.equals("varbit") ? Cache.STORE.getIndexes()[2].getFile(69, id)
                        : Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (data != null) {
                    StringBuilder digest = new StringBuilder();
                    for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) digest.append(String.format("%02x", b & 255));
                    valid = hash.equals(digest.toString());
                }
            } catch (Exception absent) {
                valid = false;
            }
        }
        CHECKED.put(key, valid);
        return valid;
    }

    /** Catalogue entry for an item this pass pinned, so the new seeds and produce are addressable. */
    static Native950ItemCatalog.Entry entry(int id) {
        if (!pin("item", id)) return null;
        com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);
        if (!d.loaded || d.name == null || d.name.equals("null") || d.isNoted() || d.isLended()) return null;
        return new Native950ItemCatalog.Entry(id, d.name, d.isStackable(), new String[5]);
    }

    static java.util.List<Native950ItemCatalog.Entry> entries() {
        java.util.List<Native950ItemCatalog.Entry> out = new java.util.ArrayList<>();
        for (String key : PINS.stringPropertyNames()) {
            if (!key.startsWith("item.")) continue;
            Native950ItemCatalog.Entry e = entry(Integer.parseInt(key.substring(5)));
            if (e != null) out.add(e);
        }
        return Collections.unmodifiableList(out);
    }

    static void verify() {
        for (String key : PINS.stringPropertyNames()) {
            int dot = key.indexOf('.');
            if (!pin(key.substring(0, dot), Integer.parseInt(key.substring(dot + 1))))
                throw new IllegalStateException("Changed Farming fourth-pass cache asset " + key);
        }
    }

    // ----- per-family retail rules (https://runescape.wiki/w/Farming) -------------------------

    /** Allotment, hops, herb, cave-nightshade and vine herb patches are the harvest-life families. */
    static boolean usesLives(int family) {
        return family == ALLOTMENT || family == HOPS || family == HERB || family == NIGHTSHADE || family == VINE_HERB;
    }

    /** Allotments, hops, flowers and the vine flower patch accept a watering can (the vine flower morphs offer Water). */
    static boolean canWater(int family) {
        return family == ALLOTMENT || family == HOPS || family == FLOWER || family == VINE_FLOWER;
    }

    /** Trees and bushes of every kind are cured by pruning with secateurs, everything else by plant cure. */
    static boolean prunes(int family) {
        return family == TREE || family == FRUIT_TREE || family == BUSH || family == CALQUAT
                || family == SPIRIT || family == ELDER || family == VINE_BUSH;
    }

    /**
     * [[Farming#Payment to gardeners]]: cactus, tree, fruit tree, bush, allotment, hops, spirit tree, calquat,
     * elder tree, vine herb and vine bush patches; herbs, flowers, mushrooms and nightshade are never protected.
     */
    static boolean gardenerProtects(int family) {
        return family == ALLOTMENT || family == HOPS || family == BUSH || family == TREE
                || family == FRUIT_TREE || family == CACTUS || family == CALQUAT
                || family == SPIRIT || family == ELDER || family == VINE_HERB || family == VINE_BUSH;
    }

    /** The money tree and crystal tree patches never grow weeds (their morph tables have no weed stages). */
    static boolean weedless(int family) {
        return family == MONEY || family == CRYSTAL;
    }

    /** Trees whose grown form is chopped for logs rather than picked. */
    static boolean chopped(int family) {
        return family == TREE || family == ELDER;
    }

    /**
     * [[Farming#Immunity]] by patch: the Taverley potato patch ("this patch cannot get diseased",
     * Farming#Allotment) and the Trollheim herb patch ("permanently disease-free").
     */
    static boolean immunePatch(int objectId) {
        return objectId == 66572 || objectId == 18816;
    }

    /**
     * [[Farming#Immunity]]: poison ivy bushes never become diseased. The article's other permanently
     * immune crops (evil turnip, money tree, harmony pillar, the Trollheim herb patch) are not in this
     * port's crop table, and the achievement-gated immunities (Wilderness herbs, desert cacti, the
     * Canifis and City of Um mushrooms, the Pharm Ecology relic) need an achievement system this port
     * does not have.
     */
    static boolean immune(int seed) {
        // Poison ivy; the evil turnip, money tree and crystal tree are immune too (Farming#Immunity,
        // Money tree patch, the special patch table's "Immune to disease").
        return seed == 5106 || seed == 12148 || seed == 48770 || seed == 32264;
    }

    /**
     * [[Farming#Flower patch]]: a fully grown flower shields the listed allotment crops in the
     * adjacent allotment patches. Marigold (2) protects potatoes, onions and tomatoes; rosemary (11)
     * cabbages; nasturtium (24) watermelons; white lily (52) and starbloom (100) every allotment.
     * Woad, limpwurt and butterfly flowers protect nothing, and the scarecrow (23) keeps birds off
     * sweetcorn rather than curing disease.
     */
    static boolean flowerProtects(int flowerSeed, int allotmentSeed) {
        switch (flowerSeed) {
            case 14589: case 58976: return true;
            case 5096: return allotmentSeed == 5318 || allotmentSeed == 5319 || allotmentSeed == 5322;
            case 5097: return allotmentSeed == 5324;
            case 5098: return allotmentSeed == 5321;
            default: return false;
        }
    }

    /**
     * [[Flower harvester]] ranks, unlocked purely by Farming level: marigolds, rosemary and
     * nasturtiums yield 3 flowers per harvest, 6 from level 35, 9 from 55 and 12 from 65
     * ([[Farming#Flower patch]]). The Flower harvester page also multiplies "textiles (e.g. starbloom
     * flowers)"; starbloom is the only textile flower the page names, so it is the only one added.
     * Every other flower keeps its published yield.
     */
    static int flowerHarvesterRank(int seed, int level) {
        if (seed != 5096 && seed != 5097 && seed != 5098 && seed != 58976) return 1;
        return level >= 65 ? 4 : level >= 55 ? 3 : level >= 35 ? 2 : 1;
    }

    static String label(int family) {
        switch (family) {
            case ALLOTMENT: return "allotment";
            case TREE: return "tree";
            case HOPS: return "hops";
            case FLOWER: return "flower";
            case FRUIT_TREE: return "fruit tree";
            case BUSH: return "bush";
            case HERB: return "herb";
            case MUSHROOM: return "mushroom";
            case NIGHTSHADE: return "nightshade";
            case CACTUS: return "cactus";
            case CALQUAT: return "calquat";
            case SPIRIT: return "spirit tree";
            case ELDER: return "elder tree";
            case MONEY: return "money tree";
            case CRYSTAL: return "crystal tree";
            case EVIL_TURNIP: return "evil turnip";
            case VINE_FLOWER: return "vine flower";
            case VINE_HERB: return "vine herb";
            case VINE_BUSH: return "vine bush";
            default: return "farming";
        }
    }

    // ----- decoded morph bands ----------------------------------------------------------------

    /** One crop's varbit values inside its patch's morph table. Absent bands are empty / -1. */
    static final class Stages {
        final int[] growth, watered, diseased, dead;
        final int ready, check, stump, pickBase;

        Stages(String[] row) {
            growth = list(row[1]);
            ready = Integer.parseInt(row[2]);
            watered = list(row[3]);
            diseased = list(row[4]);
            dead = list(row[5]);
            check = Integer.parseInt(row[6]);
            stump = Integer.parseInt(row[7]);
            pickBase = Integer.parseInt(row[8]);
            if (growth.length == 0) throw new IllegalStateException("Farming crop with no growth morphs");
        }

        /** Reads a compact range list such as {@code 64,138-141}; {@code -} means the band is absent. */
        private static int[] list(String spec) {
            if (spec == null || spec.isEmpty() || spec.equals("-")) return new int[0];
            String[] parts = spec.split(",");
            int count = 0;
            int[] buffer = new int[256];
            for (String part : parts) {
                int dash = part.indexOf('-');
                int from = dash < 0 ? Integer.parseInt(part) : Integer.parseInt(part.substring(0, dash));
                int to = dash < 0 ? from : Integer.parseInt(part.substring(dash + 1));
                for (int v = from; v <= to && count < buffer.length; v++) buffer[count++] = v;
            }
            int[] out = new int[count];
            System.arraycopy(buffer, 0, out, 0, count);
            return out;
        }

        /** Bands are shorter than the cycle count for a few crops; the last entry then repeats. */
        static int at(int[] band, int index) {
            if (band.length == 0) return -1;
            return band[Math.max(0, Math.min(band.length - 1, index))];
        }

        boolean hasCheck() { return check >= 0; }
        boolean hasPicks() { return pickBase >= 0; }
    }

    private static final Map<Integer, Stages> STAGES = new LinkedHashMap<>();
    /** Per-patch overrides, keyed {@code seed@objectId} in the tsv (the Taverley potato patch has its own short table). */
    private static final Map<String, Stages> OVERRIDES = new LinkedHashMap<>();

    static {
        for (String[] row : Native950FarmingConstructionAssets.rows("farming-stages-950.tsv")) {
            if (row[0].contains("@")) OVERRIDES.put(row[0], new Stages(row));
            else STAGES.put(Integer.parseInt(row[0]), new Stages(row));
        }
    }

    static Stages stages(int seed) { return STAGES.get(seed); }

    static Stages stages(int seed, int objectId) {
        Stages override = OVERRIDES.get(seed + "@" + objectId);
        return override != null ? override : STAGES.get(seed);
    }

    static Map<Integer, Stages> all() { return Collections.unmodifiableMap(STAGES); }
}
