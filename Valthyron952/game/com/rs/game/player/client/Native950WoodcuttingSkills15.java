package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 woodcutting (RS3 wiki, fetched 4 Oct 2026; raw pages in temp/skills15/wiki):
 * <ul>
 *   <li>Messages and pop-ups exactly as Transcript:Eternal magic tree / Transcript:Teak give them: "You swing your
 *       hatchet at the tree.", "You need Woodcutting level 100." (+ warning pop-up), "Your backpack is too full to hold
 *       anything more." (+ warning pop-up, the player stops chopping).</li>
 *   <li>Per-tree tertiary drops (resources/native950/woodcutting-skills15-drops-950.tsv): sealed clue scrolls (soft cap
 *       25 per tier, the skilling-clue setting), Splintering arrow tips with Sana's fyrtorch, special teak/mahogany logs
 *       ("rarity=2/100"), the dwarven army axe's wooden knot ("one in six chance ... 25 experience") and its "+3 XP when
 *       ... woodcutting ... normal and oak logs" (Transcript:Dwarven army axe, Inspect).</li>
 *   <li>Bird's nest delivery messages of Template:Obtaining bird's nests and the tier 3 Grove nest table
 *       (resources/native950/woodcutting-skills15-nests-950.tsv) with the Imcando fragment nests in sequence.</li>
 *   <li>Varbit multiloc trees (Woodcutters' Grove by Grove tier, Template:Grove tiers): the child the player's own
 *       varbit shows is chopped, exactly as the client draws it.</li>
 * </ul>
 */
public final class Native950WoodcuttingSkills15 {
    private Native950WoodcuttingSkills15() { }

    /** Test seam: uniform integer in [0, bound). */
    static IntUnaryOperator random = bound -> ThreadLocalRandom.current().nextInt(bound);

    public static final String SWING_TREE = "You swing your hatchet at the tree.";
    /** No ivy transcript exists; the tree sentence with the legacy noun (APPROX, see report). */
    public static final String SWING_IVY = "You swing your hatchet at the ivy.";
    public static final String FULL = "Your backpack is too full to hold anything more.";
    public static final int CLUE_EASY = 42006, CLUE_MASTER = 42010, CLUE_SOFT_CAP = 25, CLUE_DENOMINATOR = 30_000_000;
    public static final int SPLINTERING_TIPS = 52284, SANAS_FYRTORCH = 52246, WOODEN_KNOT = 21343, DWARVEN_ARMY_AXE = 21340;
    public static final int SPECIAL_TEAK = 15289, SPECIAL_MAHOGANY = 15290;
    /** Imcando nest sequence progress (0..4 = next fragment index), reserved SKILLS15 woodcutting tag range 345-349. */
    public static final int IMCANDO_TAG = 345;

    // ------------------------------------------------------------------ messages

    /** Transcript:Teak "Beginning to chop": "You swing your hatchet at the tree." */
    public static void swing(Player p, Native950WoodcuttingTables.Family family) {
        p.sendMessage(family != null && family.name.endsWith("ivy") ? SWING_IVY : SWING_TREE, true);
    }

    /** Transcript:Eternal magic tree "With under 100 Woodcutting": chat line plus a warning pop-up. */
    public static void levelTooLow(Player p, int level) {
        String text = "You need Woodcutting level " + level + ".";
        p.sendMessage(text);
        Native950GatheringPopups.centre(p, text, true);
    }

    /** Transcript:Eternal magic tree "Running out of backpack space": the player stops chopping, chat line + pop-up. */
    public static void backpackFull(Player p) {
        p.sendMessage(FULL);
        Native950GatheringPopups.centre(p, FULL, true);
    }

    // ------------------------------------------------------------------ tertiary drops

    static final class Drops {
        final String family; final int[] clue = new int[5]; final int tips, tipMin, tipMax;
        Drops(String[] r) {
            family = r[0];
            for (int i = 0; i < 5; i++) clue[i] = Integer.parseInt(r[1 + i]);
            tips = Integer.parseInt(r[6]); tipMin = Integer.parseInt(r[7]); tipMax = Integer.parseInt(r[8]);
            int total = 0; for (int c : clue) total += c;
            if (total != 0 && total != 10_000 || tips < 0 || tips > 1000 || tipMin > tipMax || tips > 0 && tipMin < 1)
                throw new IllegalStateException("Invalid woodcutting drop row " + family);
        }
    }
    private static final Map<String, Drops> DROPS = new LinkedHashMap<>();
    static {
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-skills15-drops-950.tsv")) {
            Drops d = new Drops(r);
            if (Native950WoodcuttingTables.family(d.family) == null) throw new IllegalStateException("Unknown woodcutting family " + d.family);
            DROPS.put(d.family, d);
        }
    }
    static Drops drops(String family) { return DROPS.get(family); }

    /** One sealed clue roll per successful action: the page's tier rows out of 30,000,000. */
    static int clueRoll(Native950WoodcuttingTables.Family family, int sample) {
        Drops d = family == null ? null : DROPS.get(family.name);
        if (d == null || sample < 0) return -1;
        int acc = 0;
        for (int tier = 0; tier < 5; tier++) { acc += d.clue[tier]; if (sample < acc) return CLUE_EASY + tier; }
        return -1;
    }

    /** "There is a soft cap of 25 on sealed clues for each tier" and the skilling-clue toggles (Settings). */
    static boolean awardClue(Player p, int clue) {
        if (clue < CLUE_EASY || clue > CLUE_MASTER || !Native950WoodcuttingAssets.pin("item", clue)) return false;
        if (!Native950DropSocialSettings.receivesClue(p, clue) || Native950Clues.countOwned(p, clue) >= CLUE_SOFT_CAP) return false;
        giveOrDrop(p, clue, 1);
        return true;
    }

    /** Teak/Mahogany "Special teak log ... rarity=2/100": the special log replaces that log. */
    public static int specialLog(Native950WoodcuttingTables.Family family) {
        if (family == null) return -1;
        int special = "teak".equals(family.name) ? SPECIAL_TEAK : "mahogany".equals(family.name) ? SPECIAL_MAHOGANY : -1;
        if (special < 0 || !Native950WoodcuttingAssets.pin("item", special)) return -1;
        return random.applyAsInt(100) < 2 ? special : -1;
    }

    /** Delivers a special log ("You cut down a special teak log with an interesting grain pattern."). */
    public static boolean giveSpecialLog(Player p, int special) {
        if (!Native950Skilling.hasSpace(p, special, 1) || !Native950Skilling.giveItem(p, special, 1)) return false;
        p.sendMessage("You cut down a special " + (special == SPECIAL_TEAK ? "teak" : "mahogany") + " log with an interesting grain pattern.");
        return true;
    }

    /**
     * Every tertiary roll after one successful action. Returns the extra Woodcutting experience (wooden knot 25, the
     * dwarven army axe's +3 per normal/oak log). {@code logs} is the number of logs received this action (0 for ivy),
     * {@code burned} true when the logs were burned (no arrow tips: "Arrow tips will not be rewarded if the logs are
     * being immediately burned").
     */
    public static double afterSuccess(Player p, Native950WoodcuttingTables.Family family, int hatchetId, int logs, boolean burned) {
        if (p == null || family == null) return 0;
        int clue = clueRoll(family, random.applyAsInt(CLUE_DENOMINATOR));
        if (clue > 0) awardClue(p, clue);
        Drops d = DROPS.get(family.name);
        if (d != null && d.tips > 0 && !burned && logs > 0 && Native950WoodcuttingBoosts.wearing(p, SANAS_FYRTORCH)
                && Native950WoodcuttingAssets.pin("item", SPLINTERING_TIPS) && random.applyAsInt(1000) < d.tips) {
            int each = d.tipMin + (d.tipMax > d.tipMin ? random.applyAsInt(d.tipMax - d.tipMin + 1) : 0);
            giveOrDrop(p, SPLINTERING_TIPS, each * logs);
        }
        double xp = 0;
        if (hatchetId == DWARVEN_ARMY_AXE) {
            boolean normal = "tree".equals(family.name);
            if ((normal || "oak".equals(family.name)) && logs > 0) xp += 3.0 * logs;
            if (normal && Native950WoodcuttingAssets.pin("item", WOODEN_KNOT) && random.applyAsInt(6) == 0) {
                giveOrDrop(p, WOODEN_KNOT, 1);
                xp += 25.0;
            }
        }
        return xp;
    }

    static void giveOrDrop(Player p, int id, int amount) {
        if (Native950Skilling.hasSpace(p, id, amount) && Native950Skilling.giveItem(p, id, amount)) return;
        World.addGroundItem(new Item(id, amount), new WorldTile(p), p, true, Native950WoodcuttingItems.NEST_GROUND_SECONDS);
    }

    // ------------------------------------------------------------------ chimera tree, wood boxes

    /** Chimera tree: "Logs, Oak logs, Willow logs, Maple logs, Yew logs, Magic logs, Elder logs", each "Common". */
    static final int[] CHIMERA_LOGS = {1511, 1521, 1519, 1517, 1515, 1513, 29556};
    public static int produce(Native950WoodcuttingTables.Family family, int produce) {
        if (family == null || !family.is("chimera")) return produce;
        return CHIMERA_LOGS[random.applyAsInt(CHIMERA_LOGS.length)]; // APPROX (wiki: every log "Common"): uniform
    }

    /** Stackable produce a tree hands over (Branching crystal's crystal fragments). */
    static boolean stackableProduce(int itemId) {
        Native950WoodcuttingTables.Family family = Native950WoodcuttingTables.familyForLog(itemId);
        return family != null && family.is("fragments");
    }

    /** Branching crystal: "Crystal fragment|quantity=1-2" per successful cut. */
    public static int fragments() { return 1 + random.applyAsInt(2); }

    /** Produce of families flagged nobox (chima moss) is not a log and stays out of the wood boxes. */
    public static boolean notBoxable(int itemId) {
        Native950WoodcuttingTables.Family family = Native950WoodcuttingTables.familyForLog(itemId);
        return family != null && family.is("nobox");
    }

    // ------------------------------------------------------------------ varbit multiloc trees

    /**
     * The tree row a varbit multiloc currently shows this player: transforms[value], or the trailing default entry
     * when the value is past the explicit forms (Woodcutters' Grove parents such as 125502 = [dead tree, tree]).
     * Only pinned parents whose resolved child is a pinned tree row are admitted.
     */
    public static Native950WoodcuttingTables.Tree transformChild(Player p, WorldObject object) {
        if (p == null || object == null || !Native950WoodcuttingAssets.pin("object", object.getId())) return null;
        ObjectDefinitions d = object.getDefinitions();
        if (d == null || d.transforms == null || d.transforms.length == 0) return null;
        int value;
        try {
            if (d.configFileId >= 0) value = p.getVarsManager().getBitValue(d.configFileId);
            else if (d.configId >= 0) value = p.getVarsManager().getValue(d.configId);
            else return null;
        } catch (RuntimeException unknown) { return null; }
        int child = value >= 0 && value < d.transforms.length - 1 ? d.transforms[value] : d.transforms[d.transforms.length - 1];
        if (child < 0) return null;
        Native950WoodcuttingTables.Tree row = Native950WoodcuttingTables.tree(child);
        return row != null && Native950WoodcuttingAssets.pin("object", row.objectId) ? row : null;
    }

    // ------------------------------------------------------------------ bird's nests

    static final class NestRow {
        final String kind; final int itemId, weight, reward; final String name;
        NestRow(String[] r) {
            kind = r[0]; itemId = Integer.parseInt(r[1]); weight = Integer.parseInt(r[2]); reward = Integer.parseInt(r[3]); name = r[4];
            if (weight < 1) throw new IllegalStateException("Invalid SKILLS15 nest row " + itemId);
        }
    }
    private static final Map<String, List<NestRow>> NESTS = new LinkedHashMap<>();
    static {
        for (String[] r : Native950WoodcuttingAssets.rows("woodcutting-skills15-nests-950.tsv"))
            NESTS.computeIfAbsent(r[0], k -> new ArrayList<>()).add(new NestRow(r));
    }
    static List<NestRow> nests(String kind) { List<NestRow> l = NESTS.get(kind); return l == null ? Collections.emptyList() : Collections.unmodifiableList(l); }

    private static NestRow pick(List<NestRow> table, int sample) {
        int total = 0; for (NestRow r : table) total += r.weight;
        int target = Math.floorMod(sample, Math.max(1, total));
        for (NestRow r : table) { target -= r.weight; if (target < 0) return r; }
        return null;
    }

    /** Nest ids this pass adds (tier 3 Grove nests); searched and stored like the original nests. */
    public static boolean isNest(int itemId) { return nest(itemId) != null; }
    /** Enchanted bird's nest (eternal magic trees under Lumberjack's Intuition): searched and stored like the other nests. */
    static final NestRow ENCHANTED = new NestRow(new String[]{"enchanted", "58241", "1", "-1", "Enchanted bird's nest"});
    static NestRow nest(int itemId) {
        if (itemId < 0) return null;
        if (itemId == ENCHANTED.itemId) return ENCHANTED;
        for (String kind : new String[]{"grove3", "imcando"}) for (NestRow r : nests(kind)) if (r.itemId == itemId) return r;
        return null;
    }

    static int grove(Player p) { return Native950ConstructionFort.state(p).tier("grove"); }

    /** Tier 3 Grove: the improved nest table, Imcando fragment nests given in sequence; otherwise -1 (old table). */
    public static int groveNest(Player p, int sample) {
        if (p == null || grove(p) < 3) return -1;
        NestRow row = pick(nests("grove3"), sample);
        if (row == null) return -1;
        if (row.itemId > 0) return row.itemId;
        int next = imcandoNext(p);
        if (next >= nests("imcando").size()) {
            // All four fragments already given: APPROX (wiki silent) - reroll among the other tier 3 nests.
            List<NestRow> rest = new ArrayList<>();
            for (NestRow r : nests("grove3")) if (r.itemId > 0) rest.add(r);
            NestRow again = pick(rest, sample);
            return again == null ? -1 : again.itemId;
        }
        setImcandoNext(p, next + 1);
        return nests("imcando").get(next).itemId;
    }

    static int imcandoNext(Player p) {
        byte[] b = Native950FeatureState.stored(p).get(IMCANDO_TAG);
        return b != null && b.length == 2 && b[0] == 1 && b[1] >= 0 && b[1] <= 4 ? b[1] : 0;
    }
    static void setImcandoNext(Player p, int next) {
        Native950FeatureState.put(p, IMCANDO_TAG, new byte[]{1, (byte) Math.max(0, Math.min(4, next))});
    }

    /** Search contents for the SKILLS15 nests, or null when the nest is one of the original ones. */
    public static Item[] nestContents(int nestId, int sample) {
        NestRow row = nest(nestId);
        if (row == null) return null;
        if (row == ENCHANTED) return Native950WoodcuttingSkills15Eternal.enchantedContents(sample, sample >>> 16);
        if (row.reward > 0) return new Item[]{new Item(row.reward, 1), new Item(5075, 1)};
        String table = nestId == 54872 ? "seeds+" : nestId == 54874 ? "ring+" : nestId == 54876 ? "spirits" : null;
        NestRow reward = table == null ? null : pick(nests(table), sample);
        return reward == null ? null : new Item[]{new Item(reward.itemId, reward.reward), new Item(5075, 1)};
    }

    /**
     * The search line: Transcript:Enchanted bird's nest "You open the bird's nest and find: [number] x [Item]" for the
     * enchanted nest; the established line for the others (no transcript).
     */
    public static String searchLine(int nestId, Item[] produced) {
        String name = Native950Production.name(produced[0].getId());
        if (nestId == ENCHANTED.itemId) return "You open the bird's nest and find: " + produced[0].getAmount() + " x " + name;
        return "You search the nest and find " + name.toLowerCase(java.util.Locale.ROOT) + ".";
    }

    /** Bird's nest+ (seeds): "You've discovered a money tree seed!" in green. */
    public static void searched(Player p, Item[] produced) {
        if (p != null && produced != null && produced.length > 0 && produced[0].getId() == 48770)
            p.sendMessage("<col=00ff00>You've discovered a money tree seed!</col>");
    }

    /**
     * Delivers one nest the way Template:Obtaining bird's nests describes and returns its chat line: no Grove - at the
     * player's feet; Grove 1+ - backpack (or the bank through a sign of the porter); Grove 2+ with a wood box - the box.
     */
    public static String deliverNest(Player p, int nestId) {
        if (grove(p) >= 1) {
            int box = Native950WoodcuttingBox.stored(p, 54895, nestId), bank = bankCount(p, nestId);
            if (Native950WoodcuttingBox.collect(p, nestId)) {
                if (Native950WoodcuttingBox.stored(p, 54895, nestId) > box) return "<col=00ff00>You find a bird's nest. You pick it up and place it in your wood box.</col>";
                if (bankCount(p, nestId) > bank) return "<col=00ff00>You find a bird's nest. It was sent to your bank.</col>";
                return "<col=00ff00>You find a bird's nest. You pick it up and place it in your backpack.</col>";
            }
        }
        World.addGroundItem(new Item(nestId, 1), new WorldTile(p), p, true, Native950WoodcuttingItems.NEST_GROUND_SECONDS, 0, false);
        return "<col=00ff00>You find a bird's nest.</col>";
    }

    // ------------------------------------------------------------------ quest gates and the Blisterwood Tree

    private static final Map<String, Integer> QUEST_KEYS = new java.util.concurrent.ConcurrentHashMap<>();
    /**
     * One predicate per quest gate (brief: non-native quests stay ungated): the catalogue key by name; when that quest is
     * native, {@code partial} accepts it started, otherwise it must be complete.
     */
    static boolean questGate(Player p, String quest, boolean partial) {
        Integer key = QUEST_KEYS.computeIfAbsent(quest, q -> {
            try { for (Native950QuestCatalog.Quest x : Native950QuestCatalog.all()) if (q.equalsIgnoreCase(x.name)) return x.key; } catch (RuntimeException none) { }
            return -1;
        });
        if (key < 0 || !Native950QuestRegistry.implemented(key)) return true;
        int status = Native950QuestRegistry.status(p, key);
        return partial ? status >= 1 : status == 2;
    }

    /** Fenmoor: "Partial completion of Heralds of Crimson is required to access it"; Blisterwood: The Branches of Darkmeyer. */
    /** The tree-specific gates: each bloodwood tree has its own requirement. */
    public static boolean gateOpen(Player p, Native950WoodcuttingTables.Family family, WorldObject tree) {
        if (family != null && family.is("bloodwood")) return tree != null && Native950WoodcuttingSkills15Bloodwood.gateOpen(p, tree.getId());
        if (family != null && family.is("idolCentre")) return tree != null && Native950WoodcuttingSkills15Idols.idolOpen(p, tree);
        return gateOpen(p, family);
    }

    /** Per-player trees deplete into their own varbit form instead of a shared stump. */
    public static boolean perPlayerDepletion(Player p, WorldObject tree, Native950WoodcuttingTables.Family family, int ticks) {
        if (family != null && family.is("bloodwood")) return Native950WoodcuttingSkills15Bloodwood.fell(p, tree);
        return repairInsteadOfStump(p, family, ticks);
    }

    public static boolean gateOpen(Player p, Native950WoodcuttingTables.Family family) {
        if (family == null) return false;
        if (family.is("fenmoor")) return questGate(p, "Heralds of Crimson", true);
        if (family.is("blisterwood")) return questGate(p, "The Branches of Darkmeyer", false);
        if (family.is("fragments")) return questGate(p, "The Light Within", false); // Branching crystal: Tarddiad
        return true;
    }

    public static final int BLISTERWOOD_VARBIT = 11039;
    private static final String BLISTERWOOD_REPAIR = "native950.woodcutting.skills15.blisterwoodRepair";

    /** Login: the healthy tree (varbit 11039 = 1) once the gate is open, the repairing form while a repair runs. */
    static void publishBlisterwood(Player p) {
        if (p == null || !p.isNative950()) return;
        setBlisterwood(p, p.getTemporaryAttributtes().get(BLISTERWOOD_REPAIR) instanceof Integer ? 2 : gateOpen(p, Native950WoodcuttingTables.family("blisterwood")) ? 1 : 0);
    }

    /** "Eventually the tree will have to repair itself": the per-player repairing form for the respawn ticks. */
    public static boolean repairInsteadOfStump(Player p, Native950WoodcuttingTables.Family family, int ticks) {
        if (p == null || family == null || !family.is("blisterwood")) return false;
        p.getTemporaryAttributtes().put(BLISTERWOOD_REPAIR, Math.max(1, ticks));
        setBlisterwood(p, 2);
        return true;
    }

    static void blisterwoodTick(Player p) {
        Object left = p.getTemporaryAttributtes().get(BLISTERWOOD_REPAIR);
        if (!(left instanceof Integer)) return;
        int n = (Integer) left - 1;
        if (n > 0) { p.getTemporaryAttributtes().put(BLISTERWOOD_REPAIR, n); return; }
        p.getTemporaryAttributtes().remove(BLISTERWOOD_REPAIR);
        setBlisterwood(p, gateOpen(p, Native950WoodcuttingTables.family("blisterwood")) ? 1 : 0);
    }

    private static void setBlisterwood(Player p, int value) {
        if (p.getVarsManager() == null || !Native950WoodcuttingAssets.pin("varbit", BLISTERWOOD_VARBIT)) return;
        p.getVarsManager().sendVarBit(BLISTERWOOD_VARBIT, value);
    }

    /** Every SKILLS15 item identity must still be the pinned 950 definition (names checked by the acceptance). */
    static void verify() {
        for (List<NestRow> table : NESTS.values()) for (NestRow r : table) {
            if (r.itemId > 0 && !Native950WoodcuttingAssets.pin("item", r.itemId)) throw new IllegalStateException("Unpinned SKILLS15 nest item " + r.itemId);
            if (!"spirits".equals(r.kind) && !"seeds+".equals(r.kind) && !"ring+".equals(r.kind) && r.reward > 0
                    && !Native950WoodcuttingAssets.pin("item", r.reward)) throw new IllegalStateException("Unpinned SKILLS15 nest reward " + r.reward);
        }
        for (int id : new int[]{CLUE_EASY, CLUE_EASY + 1, CLUE_EASY + 2, CLUE_EASY + 3, CLUE_MASTER, SPLINTERING_TIPS, WOODEN_KNOT, SPECIAL_TEAK, SPECIAL_MAHOGANY})
            if (!Native950WoodcuttingAssets.pin("item", id)) throw new IllegalStateException("Unpinned SKILLS15 woodcutting item " + id);
        for (int id : CHIMERA_LOGS) if (!Native950WoodcuttingAssets.pin("item", id)) throw new IllegalStateException("Unpinned chimera log " + id);
    }

    private static int bankCount(Player p, int id) {
        try { Item i = p.getBank().getItem(id); return i == null ? 0 : i.getAmount(); } catch (RuntimeException none) { return 0; }
    }
}
