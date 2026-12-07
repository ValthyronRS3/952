package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 mining: the rocks the 2721 map places that the fourth-pass tables lacked, their quest gates, the rock pages'
 * secondary drops (sealed clue scrolls, Tagga's corehammer deathspore arrow tips), the crystal-armour bonus at solid
 * crystals and the moulding guards' enriched / depleted states. Rows: {@code mining-skills15-rocks-950.tsv}.
 */
public final class Native950MiningSkills15 {
    private Native950MiningSkills15() { }

    /** Test seam: uniform integer in [0, bound). */
    static IntUnaryOperator random = bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound);

    // ------------------------------------------------------------------ quest gates (one predicate per rock)

    /**
     * Quest gates of the new rocks (wiki): Crust - "the quest King of the Dwarves is required to use the mine"; Solid
     * crystal - Tarddiad "during and after the quest The Light Within"; Meteorite - "usable after completion of the quest
     * Stellar Born" (Zolarea); Havensilver rock - "Accessing the ruins requires partial completion of Hearts of Sanguine".
     * None of these quests is native, so {@link Native950HousingPortals#questRefusal} lets the rock through until it is.
     */
    public static String questFor(Native950MiningData.Rock row) {
        if (row == null) return null;
        switch (row.key) {
            case "crust": return "King of the Dwarves";
            case "solid_crystal": return "The Light Within";
            case "meteorite": return "Stellar Born";
            case "havensilver": return "Hearts of Sanguine";
            default: return null;
        }
    }

    public static String refusal(Player player, Native950MiningData.Rock row) {
        String quest = questFor(row);
        return quest == null ? null : Native950HousingPortals.questRefusal(player, quest);
    }

    // ------------------------------------------------------------------ moulding guards

    /** Regular / enriched / depleted objects come in id triples (depleted = regular - 1, enriched = regular + 1). */
    static final int[] GUARD_REGULAR = {121759, 121762, 121765, 121768};
    /** Enriched: wiki Moulding Varrock guard, Enriched "|level = 92 |hardness = 225 |hp = 1900 |multiplier = 0.84". */
    static final Native950MiningData.Rock ENRICHED_GUARD = new Native950MiningData.Rock(new String[]{"moulding_guard_enriched",
            "moulding varrock guard|moulding lumbridge guard", "92", "1900", "225", "0.84", "N", "52319", "1",
            "-", "-", "-", "-", "-", "-", "-", "-", "-", "-", "Y", "N"});
    /** Wiki: "Enriched nodes now remain active for 90 seconds" (8 Nov 2021) = 150 ticks. */
    static final int ENRICHED_TICKS = 150;
    // APPROX (wiki silent): the rates at which a node turns enriched or "temporarily depletes", and the depleted time.
    static final int ENRICH_ONE_IN = 10, DEPLETE_ONE_IN = 20, DEPLETED_TICKS = 50;

    static int guardRegular(int id) {
        for (int regular : GUARD_REGULAR) if (id == regular || id == regular + 1 || id == regular - 1) return regular;
        return -1;
    }
    static boolean enrichedGuard(int id) { int r = guardRegular(id); return r > 0 && id == r + 1; }

    /** Id-specific rows on top of the name lookup: the enriched moulding guards share the regular name. */
    public static Native950MiningData.Rock variant(int objectId, Native950MiningData.Rock byName) {
        return enrichedGuard(objectId) && byName != null && "moulding_guard".equals(byName.key) ? ENRICHED_GUARD : byName;
    }

    /** After a fungus is gathered from a regular node it may turn enriched (90 s) or deplete for a while. */
    public static void afterGather(WorldObject rock, Native950MiningData.Rock row) {
        if (rock == null || row == null || !"moulding_guard".equals(row.key) || rock.getId() != guardRegular(rock.getId())) return;
        if (random.applyAsInt(ENRICH_ONE_IN) == 0) transform(rock, rock.getId() + 1, ENRICHED_TICKS);
        else if (random.applyAsInt(DEPLETE_ONE_IN) == 0) transform(rock, rock.getId() - 1, DEPLETED_TICKS);
    }

    static void transform(WorldObject rock, int id, int ticks) {
        WorldObject original = new WorldObject(rock.getId(), rock.getType(), rock.getRotation(), rock.getX(), rock.getY(), rock.getPlane());
        World.spawnTemporaryObjectWithReplacement(new WorldObject(id, rock.getType(), rock.getRotation(), rock.getX(), rock.getY(), rock.getPlane()), original, ticks);
    }

    // ------------------------------------------------------------------ solid crystal + crystal armour

    /** Crystal and attuned crystal helm/body/legs/boots/gloves (both charge forms of each); the broken forms do not count. */
    static final int[][] CRYSTAL_PIECES = {{35400, 35402, 35420, 35421}, {35404, 35406, 35423, 35424}, {35408, 35410, 35426, 35427},
            {35412, 35414, 35429, 35430}, {35416, 35418, 35432, 35433}};

    static int crystalPieces(Player p) {
        int pieces = 0;
        for (int[] slot : CRYSTAL_PIECES) for (int id : slot) if (worn(p, id)) { pieces++; break; }
        return pieces;
    }

    private static boolean worn(Player p, int id) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item item : p.getEquipment().getItems().getItems()) if (item != null && item.getId() == id) return true;
        return false;
    }

    /**
     * Solid crystal: "Wearing pieces of the crystal armour or the attuned crystal armour increases the maximum number of
     * crystal fragments players can obtain per successful cut by one for each pieces worn." APPROX (wiki silent on the
     * distribution): uniform over 1..(1 + pieces).
     */
    public static int extraFragments(Player p, Native950MiningData.Rock row) {
        if (row == null || !"solid_crystal".equals(row.key)) return 0;
        int pieces = crystalPieces(p);
        return pieces == 0 ? 0 : random.applyAsInt(pieces + 1);
    }

    // ------------------------------------------------------------------ secondary drops

    static final int CLUE_EASY = 42006, CLUE_MEDIUM = 42007, CLUE_HARD = 42008, CLUE_ELITE = 42009, CLUE_MASTER = 42010;
    static final int CLUE_SOFT_CAP = 25, DEATHSPORE_TIPS = 52294, CLUE_DENOMINATOR = 22_500_000;
    /**
     * Sealed clue scrolls per ore, from each rock page's "Secondary" table (Bucket dropsline, Drop type mining, fetched
     * 4 Oct 2026): {easy, medium, hard} numerators over 225,000 and {elite, master} over 22,500,000, all scaled to one
     * roll over 22,500,000. Rocks whose pages list no clue rows (necrite, phasmatite, gold, silver, gem rocks, ...) roll
     * nothing.
     */
    static final Map<String, int[]> CLUES = new HashMap<String, int[]>();
    /** Tagga's corehammer: {numerator per 1,000, minimum, maximum} ("Only rolled when obtaining an ore while Tagga's corehammer is used"). */
    static final Map<String, int[]> DEATHSPORE = new HashMap<String, int[]>();
    static {
        int[] low = {70, 30, 0, 0, 0}, mid = {40, 30, 20, 990, 10}, banite = {0, 20, 50, 2970, 30}, high = {0, 0, 60, 3960, 40};
        for (String k : new String[]{"copper", "tin", "iron", "coal", "mithril", "adamantite", "luminite"}) CLUES.put(k, low);
        CLUES.put("runite", new int[]{50, 40, 10, 0, 0});
        CLUES.put("orichalcite", mid); CLUES.put("drakolith", mid);
        CLUES.put("banite", banite); CLUES.put("meteorite", banite);
        for (String k : new String[]{"light_animica", "dark_animica", "novite", "bathus", "marmaros", "kratonium", "fractite",
                "zephyrium", "argonite", "katagon", "gorgonite", "promethium", "platinum"}) CLUES.put(k, high);
        // APPROX (wiki silent): copper/tin list "Quantity: Unknown"; one tip is given.
        DEATHSPORE.put("copper", new int[]{1, 1, 1}); DEATHSPORE.put("tin", new int[]{1, 1, 1});
        DEATHSPORE.put("iron", new int[]{5, 1, 3}); DEATHSPORE.put("coal", new int[]{15, 1, 3}); DEATHSPORE.put("silver", new int[]{15, 1, 3});
        DEATHSPORE.put("gold", new int[]{27, 1, 3}); DEATHSPORE.put("mithril", new int[]{21, 2, 4});
        DEATHSPORE.put("adamantite", new int[]{27, 2, 4}); DEATHSPORE.put("luminite", new int[]{27, 2, 4});
        DEATHSPORE.put("runite", new int[]{36, 3, 5}); DEATHSPORE.put("orichalcite", new int[]{46, 4, 6}); DEATHSPORE.put("drakolith", new int[]{46, 4, 6});
        DEATHSPORE.put("necrite", new int[]{58, 5, 7}); DEATHSPORE.put("phasmatite", new int[]{58, 5, 7}); DEATHSPORE.put("banite", new int[]{62, 6, 8});
        DEATHSPORE.put("light_animica", new int[]{85, 8, 10}); DEATHSPORE.put("dark_animica", new int[]{85, 8, 10});
        DEATHSPORE.put("moulding_guard", new int[]{90, 9, 11}); DEATHSPORE.put("moulding_guard_enriched", new int[]{92, 9, 11});
        for (String k : new String[]{"novite", "bathus", "marmaros", "kratonium", "fractite", "zephyrium", "argonite", "katagon",
                "gorgonite", "promethium", "platinum"}) DEATHSPORE.put(k, new int[]{90, 9, 11});
    }

    /** The sealed clue for one 22,500,000 roll on this rock, or -1. */
    static int clueFor(String rockKey, int roll) {
        int[] rates = CLUES.get(rockKey);
        if (rates == null || roll < 0) return -1;
        int[] ids = {CLUE_EASY, CLUE_MEDIUM, CLUE_HARD, CLUE_ELITE, CLUE_MASTER};
        int acc = 0;
        for (int i = 0; i < 5; i++) {
            acc += i < 3 ? rates[i] * 100 : rates[i];
            if (roll < acc) return ids[i];
        }
        return -1;
    }

    static long owned(Player p, int id) {
        long n = 0;
        if (p.getInventory() != null) n += p.getInventory().getAmountOf(id);
        if (p.getBank() != null && p.getBank().getItem(id) != null) n += p.getBank().getItem(id).getAmount();
        return n;
    }

    /** Secondary rolls for one ore receipt; returns the items actually given (tests). */
    public static int secondary(Player player, Native950MiningData.Rock row) {
        if (player == null || row == null) return -1;
        int given = -1;
        int clue = clueFor(row.key, random.applyAsInt(CLUE_DENOMINATOR));
        if (clue > 0 && Native950DropSocialSettings.receivesClue(player, clue) && owned(player, clue) < CLUE_SOFT_CAP
                && Native950Mining.verifiedItem(clue) && Native950Skilling.giveItem(player, clue, 1)) {
            given = clue; // no chat line: the wiki publishes none for skilling clue drops
        }
        int[] tips = DEATHSPORE.get(row.key);
        if (tips != null && Native950MiningBoosts.wearing(player, Native950MiningBoosts.TAGGAS_COREHAMMER)
                && random.applyAsInt(1000) < tips[0] && Native950Mining.verifiedItem(DEATHSPORE_TIPS)) {
            int amount = tips[1] + (tips[2] > tips[1] ? random.applyAsInt(tips[2] - tips[1] + 1) : 0);
            if (Native950Skilling.giveItem(player, DEATHSPORE_TIPS, amount)) given = given < 0 ? DEATHSPORE_TIPS : given;
        }
        return given;
    }

    // ------------------------------------------------------------------ area music

    /**
     * Mining areas whose wiki infobox names a music track the 910 regional list lacks (Native950RegionMusicCatalog had no
     * selection): Lava Flow Mine "|music = [[Go with the Flow]]" (region 8792), Zolarea "|music = [[Zolarea (music
     * track)|Zolarea]]" (meteorites, 19541), Tarddiad "|music = [[Worlds Apart]]" (regions x 62-65 / y 101-104), Highweald
     * Ruins "|music = [[Highweald Forest (music track)]]" (havensilver, 13950), Croesus Front "|music = [[The Graveyard]]"
     * (moulding guards, 7443). Every name is a row of the paired music catalogue (music-ui-950.tsv 964/1606/1277/1612/1549).
     */
    public static String areaMusic(int region) {
        switch (region) {
            case 8792: return "Go with the Flow";
            case 19541: return "Zolarea";
            case 13950: return "Highweald Forest";
            case 7443: return "The Graveyard";
            default:
                int rx = region >> 8, ry = region & 255;
                return rx >= 62 && rx <= 65 && ry >= 101 && ry <= 104 ? "Worlds Apart" : null;
        }
    }

    // ------------------------------------------------------------------ presentation pins

    /** SHA-256 of every presentation id this pass wires (npc / spot / hitmark / particle emitter); throws on drift. */
    public static synchronized void verifyPresentation() {
        java.util.Properties pins = new java.util.Properties();
        try (java.io.InputStream in = Native950MiningSkills15.class.getResourceAsStream("/native950/mining-skills15-presentation-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing mining presentation pins");
            pins.load(in);
        } catch (java.io.IOException unreadable) { throw new IllegalStateException(unreadable); }
        for (String key : pins.stringPropertyNames()) {
            String kind = key.substring(0, key.indexOf('.'));
            int id = Integer.parseInt(key.substring(key.indexOf('.') + 1));
            byte[] data;
            switch (kind) {
                case "npc": data = com.rs.cache.Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127); break;
                case "spot": data = com.rs.cache.Cache.STORE.getIndexes()[21].getFile(id >>> 8, id & 255); break;
                case "hitmark": data = com.rs.cache.Cache.STORE.getIndexes()[2].getFile(46, id); break;
                case "emitter": data = com.rs.cache.Cache.STORE.getIndexes()[27].getFile(0, id); break;
                default: throw new IllegalStateException("Unknown mining presentation pin " + key);
            }
            if (data == null || !pins.getProperty(key).equals(sha256(data))) throw new IllegalStateException("Changed 950 mining presentation binding " + key);
        }
    }

    static String sha256(byte[] data) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", b & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    // ------------------------------------------------------------------ dev command (;;nxt mining <site>)

    /** ;;nxt mining lfm|meteorite|crystal|havensilver|fungus|porcelain|fx <spot>. Returns the reply. */
    public static String dev(Player player, String[] parts) {
        String sub = parts.length > 2 ? parts[2].toLowerCase(java.util.Locale.ROOT) : "";
        switch (sub) {
            case "lfm": return move(player, Native950MiningLavaFlow.INSIDE);
            case "keldagrim": return move(player, Native950MiningLavaFlow.OUTSIDE);
            case "meteorite": return move(player, new WorldTile(4882, 5462, 1));
            case "crystal": return move(player, new WorldTile(3970, 6505, 0));
            case "havensilver": return move(player, new WorldTile(3489, 8090, 0));
            case "fungus": return move(player, new WorldTile(1902, 1264, 0));
            case "porcelain": return move(player, new WorldTile(2280, 7516, 2));
            case "fx": {
                int spot = parts.length > 3 ? parseInt(parts[3]) : Native950MiningEffects.ROCKERTUNITY_SMALL;
                if (spot < 7164 || spot > 7172) return "Usage: ;;nxt mining fx <7164-7172> (spot on the tile north of you)";
                player.getPackets().sendGraphics(new com.rs.game.Graphics(spot), new WorldTile(player.getX(), player.getY() + 1, player.getPlane()));
                return "Spot " + spot + " sent on the tile north of you (7164/7165 rockertunity, 7166/7167 partial-stamina sparks, 7168/7169 full-stamina sparks).";
            }
            case "hitsplat": {
                Native950MiningHitsplats.critical(player);
                Native950MiningHitsplats.rockertunity(player, 6);
                return "Queued hitmarks 243 (Critical swing!) and 239 (x6 damage!).";
            }
            default:
                return "Mining (SKILLS15): ;;nxt mining lfm | keldagrim | meteorite | crystal | havensilver | fungus | porcelain | fx <7164-7172> | hitsplat";
        }
    }

    private static int parseInt(String s) { try { return Integer.parseInt(s); } catch (NumberFormatException bad) { return -1; } }

    private static String move(Player player, WorldTile tile) {
        int size = player.getSize();
        for (int rx = tile.getX() >> 6; rx <= (tile.getX() + size - 1) >> 6; rx++)
            for (int ry = tile.getY() >> 6; ry <= (tile.getY() + size - 1) >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        if (!World.canMoveNPC(tile, size)) return "The destination is blocked in this cache.";
        player.resetWalkSteps(); player.setRouteEvent(null); player.setNextForceMovement(null);
        player.setNextWorldTile(tile);
        return "Moving to your selected destination.";
    }
}
