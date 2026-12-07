package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;
import java.util.function.Function;

/**
 * SKILLS15 crafting (4 Oct 2026): RS3-wiki and 950-cache corrections on top of the fourth/wiki passes.
 * <ul>
 *   <li><b>Player sequences from 950 hand-item evidence.</b> A 950 sequence definition names the items the player model
 *       holds (left/right hand). Where that item IS the crafted material or tool, the sequence is the retail animation of
 *       that action (CACHE-PROVEN). The earlier gem rows were shifted by one block (opal played the sapphire sequence,
 *       diamond the red-topaz one, ...); urn rune adding, faceting, snelms, limestone, granite, the light orb, broodoo
 *       shields and the robust glass machine had no animation at all. Every id is pinned in
 *       {@code crafting-skills15-950.properties}; INFERRED ids are marked below and listed in the report.</li>
 *   <li><b>Gates.</b> Blurite keystone: "a player must have level 120 in all skills, including virtual levels" (RS3 wiki,
 *       Blurite keystone). Milestone capes: "earned each time all of a member's skill levels, excluding elite skills
 *       (Invention), reach a multiple of 10" (RS3 wiki, Milestone capes); the client's own requirement script 7167 walks
 *       enum 681 (every skill) and exempts skill 26 (Invention) the same way.</li>
 *   <li><b>New rows.</b> Fremennik round shield at the woodcutting stump, Broodoo shields (Make-Shield), Darkmeyer repairs
 *       (Fix).</li>
 *   <li><b>No chat substitute.</b> A Crafting product the cache lists in no Make-X category has no retail selection screen;
 *       a lone choice of that kind is made once directly instead of through the chat "How many batches?" menu.</li>
 * </ul>
 */
public final class Native950CraftingSkills15 {
    private Native950CraftingSkills15() { }

    /** {cut gem, regular-chisel sequence, crystal-chisel sequence or -1}. Hand item of each sequence = that gem. */
    static final int[][] GEM_CUT = {
        {1607, 22774, 25121}, {1605, 22775, 25122}, {1603, 22776, 25123}, {1601, 22777, 25124},
        {1609, 22778, 72}, {1611, 22779, 74}, {1613, 22780, 75}, {1615, 22781, 25125},
        {6573, 22782, 25126}, {31855, 24309, 25127}, {56400, 35753, 35754},
        {21346, 22783, -1}}; // lapis lazuli: INFERRED (22783 holds the block's generic gem model 30908)

    /** {product, sequence} for the other rows (hand item = the material in work). */
    static final int[][] PRODUCT_SEQUENCE = {
        {58121, 36434}, {58125, 36436}, {57461, 36196},        // faceting: noxious / ascended sapphire, chaos-infused moonstone
        {58122, 36435}, {58126, 36437},                         // sockets: masterwork bow grip support + faceted gem
        {58471, 36643},                                         // pure essence fragments (pure essence + chisel)
        {60540, 37840},                                         // draconic plate (masterwork ranged plate + chisel)
        {3327, 1280}, {3337, 1280},                             // myre snelms (blamish myre shell)
        {3329, 1280}, {3331, 1280}, {3333, 1280}, {3335, 1280}, // other snelms: INFERRED (same action, only the myre shell model exists)
        {3339, 1280}, {3341, 1280}, {3343, 1280},
        {3420, 1309},                                           // limestone brick (limestone)
        {6979, 11146}, {6981, 11146},                           // granite (chisel + granite 5kg; 2kg input INFERRED)
        {6971, 3102}, {6973, 3102}, {6975, 3102},               // sandstone: INFERRED (chisel, frameset 12273 beside granite's 12272)
        {10973, 25759}};                                        // light orb (empty light orb + cave goblin wire)

    /** {"(no rune)" urn, add-rune sequence}: the hand item is that urn plus the rune model 20427 (frame sound 3599). */
    static final int[][] URN_ADD = {
        {20272, 6384}, {20278, 6385}, {20284, 6386}, {20290, 6387}, {44768, 32525},              // smithing
        {20320, 6474}, {20326, 6475}, {20332, 6769}, {20338, 6770}, {20344, 6789},               // fishing
        {20350, 8649}, {20356, 8651}, {20362, 8652}, {20368, 8654}, {20374, 8691},               // cooking
        {20296, 10279}, {20302, 10280}, {20308, 10281}, {20314, 10828}, {39010, 29603},          // woodcutting
        {20380, 11420}, {20386, 11421}, {20392, 11425}, {20398, 11447}, {20404, 11448},          // mining
        {20410, 4567}, {20416, 4569}, {20422, 4578},                                             // prayer
        {40766, 30954}, {40774, 30955}, {40782, 30956}, {40790, 30957}, {40798, 30958},          // divination
        {40806, 30964}, {40814, 30965}, {40822, 30966}, {40830, 30967}, {40838, 30968},          // farming
        {40846, 30974}, {40854, 30975}, {40862, 30976}, {40870, 30977}, {40878, 30978},          // hunter
        {40886, 30984}, {40894, 30985}, {40902, 30986}, {40910, 30987}, {40918, 30988},          // runecrafting
        {59124, 36815}, {59133, 36817}, {59143, 36819}, {59153, 36821}, {59162, 36823},          // exquisite
        {59172, 36825}, {59181, 36827}, {59191, 36829}, {59200, 36831}};                         // (exq. RC 36827 INFERRED)

    /** {"(full)" urn, teleport sequence} for the urns Native950Urns owns (cooking/farming urns are their skills' code). */
    static final int[][] URN_TELEPORT = {
        {20384, 10829}, {20390, 10830}, {20396, 10831}, {20402, 10947}, {20408, 11419}, {59176, 36824},   // mining
        {20324, 6394}, {20330, 6463}, {20336, 6471}, {20342, 6472}, {20348, 6473}, {59157, 36820},        // fishing
        {20300, 8713}, {20306, 8727}, {20312, 8729}, {20318, 8730}, {39015, 29602}, {59204, 36830},       // woodcutting
        {20276, 4580}, {20282, 6380}, {20288, 6381}, {20294, 6382}, {44772, 32524}, {59195, 36828},       // smithing
        {40850, 30969}, {40858, 30970}, {40866, 30971}, {40874, 30972}, {40882, 30973}, {59166, 36822},   // hunter
        {40890, 30979}, {40898, 30980}, {40906, 30981}, {40914, 30982}, {40922, 30983}, {59185, 36826},   // runecrafting
        {40770, 30949}, {40778, 30950}, {40786, 30951}, {40794, 30952}, {40802, 30953}, {59137, 36816},   // divination
        {20414, 4292}, {20420, 4541}, {20426, 4542}};                                                     // prayer

    /** Robust glass machines: {loc, idle (own objectAnimation), working loc sequence, player sequence, sandstone, glass}. */
    static final int[][] GLASS_MACHINES = {
        {67968, 7907, 8527, 8528, 23194, 23193},    // Oo'glog: player holds red sandstone + robust glass
        {94067, 25040, 25041, 25120, 32847, 32845}};  // Prifddinas: crystal-flecked sandstone + crystal glass
    static final int PRIF_RED_SANDSTONE_SEQUENCE = 8528; // red sandstone in the Prifddinas machine: the robust-glass hand items

    // ------------------------------------------------------------------------------------------------ new rows

    static final int WOODCUTTING_STUMP = 21305, ROUND_SHIELD = 10826, ARCTIC_PINE = 10810, BRONZE_NAILS = 4819, ROPE = 954,
            HAMMER = 2347, NEEDLE = 1733, THREAD = 1734, SNAKESKIN = 6289;
    /** Make-shield nails: "eight nails" of any metal (Broodoo shield infobox versions bronze..rune). */
    static final int[] NAILS = {4819, 4820, 1539, 4821, 4822, 4823, 4824};
    /** {tribal mask, Broodoo shield (10), sequence}: 2409/2410/2411 hold that shield and a hammer. */
    static final int[][] BROODOO = {{6339, 6259, 2409}, {6335, 6215, 2410}, {6337, 6237, 2411}};
    /** {ripped, repaired}: Darkmeyer boots infobox "Crafting 64, 0 XP, Needle, Thread + Ripped darkmeyer boots, 1 tick". */
    static final int[][] DARKMEYER = {{21592, 21596}, {21593, 21597}, {21594, 21598}, {21595, 21599}};
    /** Hammer-only variant of the crafting frameset 13754 shared with the broodoo shield; INFERRED for the round shield. */
    static final int ROUND_SHIELD_SEQUENCE = 5754, SEWING_SEQUENCE = 25594;

    static List<Native950Production.Recipe> rows() {
        List<Native950Production.Recipe> list = new ArrayList<>();
        // Fremennik round shield: Woodcutting 54 (boostable), Crafting 1, 34 Crafting XP, 3 ticks, hammer, at the stump.
        // The 950 record files it under Woodcutting (2640=18, stump list 7047 with the split log), so Woodcutting is the row's
        // display/primary skill at 54 with 0 XP and Crafting (level 1) is paid the 34 XP; the Make-X card then maps.
        Native950Production.Recipe shield = new Native950Production.Recipe("Stump: Fremennik round shield", Skills.WOODCUTTING, 54, 0,
                ROUND_SHIELD_SEQUENCE, 3, new Item[] {new Item(ARCTIC_PINE, 2), new Item(BRONZE_NAILS, 1), new Item(ROPE, 1)},
                new Item[] {new Item(ROUND_SHIELD, 1)}, HAMMER).withSecondary(Skills.CRAFTING, 1, 34);
        list.add(shield);
        // Broodoo shields: Crafting 35, 100 XP, mask + 2 snakeskin + 8 nails; "make-shield option" on the mask.
        for (int[] b : BROODOO) {
            Native950Production.Recipe r = new Native950Production.Recipe("Make-Shield: Broodoo shield", Skills.CRAFTING, 35, 100,
                    b[2], 2, new Item[] {new Item(b[0], 1), new Item(SNAKESKIN, 2), new Item(NAILS[0], 8)},
                    new Item[] {new Item(b[1], 1)});
            list.add(r.withAlternatives(NAILS[0], NAILS));
        }
        // Darkmeyer outfit: "made by fixing the ripped darkmeyer boots with a needle and thread"; Crafting 64, 0 XP, 1 tick.
        for (int[] d : DARKMEYER)
            list.add(new Native950Production.Recipe("Fix: " + Native950Production.name(d[1]), Skills.CRAFTING, 64, 0, SEWING_SEQUENCE, 1,
                    new Item[] {new Item(d[0], 1), new Item(THREAD, 1)}, new Item[] {new Item(d[1], 1)}, NEEDLE));
        // Chima bowstring (fletching request): "Four bowstrings can be made from chima moss at a spinning wheel"; infobox
        // skill1 = Fletching 58 (boostable), 75 XP, 3 ticks. The 950 record files it under Crafting (2640=11, the spinning-wheel
        // category 7046), so the row keeps Crafting as its display skill at level 1 / 0 XP and pays and gates Fletching.
        list.add(new Native950Production.Recipe("Spin: Chima bowstring", Skills.CRAFTING, 1, 0, SPIN_SEQUENCE, 3,
                new Item[] {new Item(CHIMA_MOSS, 1)}, new Item[] {new Item(CHIMA_BOWSTRING, 4)}).withSecondary(Skills.FLETCHING, 58, 75));
        return list;
    }
    static final int CHIMA_MOSS = 63892, CHIMA_BOWSTRING = 63894, SPIN_SEQUENCE = 896;

    private static boolean pinnedRow(Native950Production.Recipe r) {
        for (Item i : r.consumed()) if (!Native950CraftingAssets.item(i.getId())) return false;
        for (Item i : r.produced()) if (!Native950CraftingAssets.item(i.getId())) return false;
        for (int t : r.tools()) if (!Native950CraftingAssets.item(t)) return false;
        for (int id : r.alternativeIds()) if (!Native950CraftingAssets.item(id)) return false;
        return r.animation < 0 || Native950CraftingAssets.pin("sequence", r.animation, 20, 7);
    }

    // ------------------------------------------------------------------------------------------------ apply

    static int productSequence(int product) {
        for (int[] g : GEM_CUT) if (g[0] == product) return g[1];
        for (int[] p : PRODUCT_SEQUENCE) if (p[0] == product) return p[1];
        return -1;
    }
    static int urnAddSequence(int noRuneUrn) { for (int[] u : URN_ADD) if (u[0] == noRuneUrn) return u[1]; return -1; }
    public static int urnTeleportSequence(int fullUrn) { for (int[] u : URN_TELEPORT) if (u[0] == fullUrn) return u[1]; return -1; }

    /** The sequence this pass assigns to an existing row, or the row's own when it has none. */
    static int sequenceFor(Native950Production.Recipe r) {
        if (r.produced().length == 0) return r.animation;
        if (r.label.startsWith("Urn rune:")) {
            int seq = urnAddSequence(r.consumed()[0].getId());
            return seq >= 0 ? seq : r.animation;
        }
        if (r.label.startsWith("Cut gem:") || r.label.startsWith("Facet:") || r.label.startsWith("Socket:") || r.label.startsWith("Chisel:")
                || r.label.startsWith("Inlay:") || r.label.startsWith("Craft:")) {
            int seq = productSequence(r.produced()[0].getId());
            if (seq >= 0) return seq;
        }
        return r.animation;
    }

    /** Re-animates the earlier rows from hand-item evidence and appends this pass's rows. */
    /** Re-animated copies of wiki-pass rows: they stay "added" rows (masterwork earned gates, the wiki-pass acceptance). */
    private static final Set<Native950Production.Recipe> WIKI_COPIES = Collections.newSetFromMap(new IdentityHashMap<>());
    static synchronized boolean wikiPassCopy(Native950Production.Recipe r) { return WIKI_COPIES.contains(r); }
    /** Rows this pass adds (checked by Native950CraftingSkills15Acceptance rather than the older generic loops). */
    private static final Set<Native950Production.Recipe> ADDED = Collections.newSetFromMap(new IdentityHashMap<>());
    static synchronized boolean added(Native950Production.Recipe r) { Native950Crafting.recipes(); return ADDED.contains(r); }

    static synchronized List<Native950Production.Recipe> apply(List<Native950Production.Recipe> earlier) {
        List<Native950Production.Recipe> list = new ArrayList<>(earlier.size() + 8);
        WIKI_COPIES.clear(); ADDED.clear();
        for (Native950Production.Recipe r : earlier) {
            int seq = sequenceFor(r);
            if (seq != r.animation) {
                if (!Native950CraftingAssets.pin("sequence", seq, 20, 7))
                    throw new IllegalStateException("Changed950 Crafting SKILLS15 sequence " + seq + " for " + r.label);
                boolean wiki = Native950CraftingWikiPass.addedRow(r);
                r = r.withAnimation(seq);
                if (wiki) WIKI_COPIES.add(r);
            }
            list.add(r);
        }
        for (Native950Production.Recipe r : rows()) {
            if (!pinnedRow(r)) throw new IllegalStateException("Crafting SKILLS15 row does not resolve on this cache: " + r.label);
            list.add(r); ADDED.add(r);
        }
        return list;
    }

    /** The sequence to play for a completed row: the crystal-chisel variant when a crystal chisel is the active tool. */
    static int sequence(Player p, Native950Production.Recipe r) {
        if (r == null) return -1;
        if (p != null && r.label.startsWith("Cut gem:") && r.produced().length > 0 && Native950CraftingChisel.active(p) != null)
            for (int[] g : GEM_CUT) if (g[0] == r.produced()[0].getId() && g[2] >= 0) return g[2];
        return r.animation;
    }

    // ------------------------------------------------------------------------------------------------ gates

    static final int KEYSTONE = 53872, TRUE_MASTERY_LEVEL = 120, INVENTION = Skills.INVENTION;

    /** Every skill at virtual level 120 ("True skill mastery"), Invention on its own elite curve. */
    static boolean trueSkillMastery(Player p) {
        if (p == null || p.getSkills() == null) return false;
        for (int skill = 0; skill < Skills.SKILL_COUNT; skill++)
            if (p.getSkills().getXp(skill) < Skills.getXPForLevel(skill, TRUE_MASTERY_LEVEL)) return false;
        return true;
    }
    /** The keystone keeps its quest gate and adds true skill mastery. */
    static Function<Player, String> keystoneGate(Function<Player, String> quest) {
        return p -> {
            String refusal = quest == null ? null : quest.apply(p);
            if (refusal != null) return refusal;
            return trueSkillMastery(p) ? null : "You need level 120 in every skill to make a Blurite keystone."; // local text (wiki silent)
        };
    }

    /** Client enum 681 (every skill) in its own order; script 7167 iterates it from key 1 until -1. */
    static List<Integer> clientSkills() {
        List<Integer> skills = new ArrayList<>();
        if (Cache.STORE == null) return skills;
        RS3ClientScriptMap map = RS3ClientScriptMap.getMap(681);
        for (int key = 1; key <= 64; key++) {
            int skill = map.getIntValue(key);
            if (skill < 0) break;
            skills.add(skill);
        }
        return skills;
    }
    /** Script 7167(level, 0): every listed skill's base level must reach {@code level}; Invention (26) is exempt. */
    static boolean allSkillsAt(Player p, int level) {
        List<Integer> skills = clientSkills();
        if (p == null || p.getSkills() == null || skills.isEmpty()) return false;
        for (int skill : skills) {
            if (skill == INVENTION || skill < 0 || skill >= Skills.SKILL_COUNT) continue;
            if (p.getSkills().getLevelForXp(skill) < level) return false;
        }
        return true;
    }
    /** Requirement 62/10..18 = milestone cape 10..90 (script 7163 cases 10..18 call 7167 with 10..90). */
    static Function<Player, String> milestoneGate(int unlock) {
        if (unlock < 10 || unlock > 18) return null;
        final int level = (unlock - 9) * 10;
        return p -> allSkillsAt(p, level) ? null : "You need level " + level + " in all your skills, except Invention, to weave this cape."; // local text
    }

    // ------------------------------------------------------------------------------------------------ direct craft

    /**
     * A lone Crafting choice whose product no cache Make-X category lists: the client has no selection screen for it, so
     * the action is performed once directly (retail behaviour for such item-on-item and option crafts) instead of the
     * chat "How many batches?" substitute. Returns true when it started the action.
     */
    public static boolean direct(Player p, List<Native950ProductionMenu.Choice> choices) {
        if (p == null || choices == null || choices.size() != 1) return false;
        Native950ProductionMenu.Choice choice = choices.get(0);
        Native950Production.Recipe r = choice.recipe();
        if (r == null || !choice.hasQuantity() || r.skill != Skills.CRAFTING || r.produced().length == 0) return false;
        if (!Native950Crafting.recipes().contains(r)) return false;
        if (!Native950ProductionUiCatalog.forProduct(r.produced()[0].getId()).isEmpty()) return false;
        choice.start(1);
        return true;
    }

    // ------------------------------------------------------------------------------------------------ robust glass machine

    static int[] machine(WorldObject o) {
        if (o == null) return null;
        for (int[] m : GLASS_MACHINES) if (m[0] == o.getId()) return m;
        return null;
    }
    /** Player sequence for a machine load: the one that holds this sandstone and its glass. */
    static int machinePlayerSequence(WorldObject o, int sandstone) {
        for (int[] m : GLASS_MACHINES) if (m[4] == sandstone) return m[3];
        return -1;
    }
    /** Starts the machine's working animation (INFERRED, see the report) and the player's load animation. */
    static void machineStarted(Player p, WorldObject o, int sandstone) {
        int[] m = machine(o);
        int seq = machinePlayerSequence(o, sandstone);
        if (seq >= 0 && Native950CraftingAssets.pin("sequence", seq, 20, 7)) p.setNextAnimation(new com.rs.game.Animation(seq));
        if (m != null && Native950CraftingAssets.pin("sequence", m[2], 20, 7)) Native950QuestPresentation.locAnim(o, m[2]);
    }

    // ------------------------------------------------------------------------------------------------ verification

    static void verifyCacheBindings() {
        for (int[] g : GEM_CUT) { check(g[1]); if (g[2] >= 0) check(g[2]); }
        for (int[] p : PRODUCT_SEQUENCE) check(p[1]);
        for (int[] u : URN_ADD) check(u[1]);
        for (int[] u : URN_TELEPORT) check(u[1]);
        for (int[] m : GLASS_MACHINES) { check(m[2]); check(m[3]); }
        for (int[] b : BROODOO) check(b[2]);
        check(ROUND_SHIELD_SEQUENCE);
        if (!Native950CraftingAssets.pin("object", WOODCUTTING_STUMP, 16, 8)) throw new IllegalStateException("Changed950 woodcutting stump");
        for (Native950Production.Recipe r : rows()) if (!pinnedRow(r)) throw new IllegalStateException("Changed950 Crafting SKILLS15 row " + r.label);
        Native950CraftingHarp.verifyCacheBindings();
    }
    private static void check(int sequence) {
        if (!Native950CraftingAssets.pin("sequence", sequence, 20, 7)) throw new IllegalStateException("Changed950 Crafting SKILLS15 sequence " + sequence);
    }
}
