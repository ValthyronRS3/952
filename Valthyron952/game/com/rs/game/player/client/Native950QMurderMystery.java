package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;

/**
 * Murder Mystery (catalogue key 78, definition 28): RS3 wiki <a href="https://runescape.wiki/w/Murder_Mystery">Murder Mystery</a>,
 * its Quick guide, <a href="https://runescape.wiki/w/Transcript:Murder_Mystery">Transcript:Murder Mystery</a> and the NPC
 * transcripts of Anna, Bob (Sinclair), Carol, David, Elizabeth, Frank (Sinclair), Gossip and Poison Salesman, read 3 Oct 2026.
 *
 * <p><b>Stages are the cache's own.</b> The definition declares varp 2364 {started 1, completed 2}; no multi-NPC, multiloc or
 * varbit reads it, so everything in between is server-side in the quest flags:
 * <pre>
 *   bits 0-2   the murderer, picked at random when the quest starts (0 Anna, 1 Bob, 2 Carol, 3 David, 4 Elizabeth, 5 Frank);
 *              it decides the thread colour, the matching fingerprint and the lie about the poison, and is kept on completion
 *   bit 3      SALESMAN  the Poison Salesman said he sold a bottle to each of the Sinclairs
 *   bits 4-9   ASKED     the Sinclair asked "Why'd you buy poison the other day?" (one bit per suspect; needs SALESMAN)
 *   bit 10     PROOF     the murderer's poison story was checked at the scene and found to be a lie (needs ASKED of the murderer)
 *   bit 11     THREAD    the thread was taken from the study window once (a later one is "Lucky for you there's some thread left")
 *   bit 12     HANDED    the evidence was handed to a guard (needs PROOF and THREAD); the completion follows in the same conversation
 * </pre>
 * The murderer is random per player and stable: it is part of the saved row, so it survives relogs and deaths. Tests pin the
 * pick through {@link #murdererSource}.
 *
 * <p><b>World.</b> The guard (812), the six servants (806-811), the gossip (813) and the poison salesman (820) already stand
 * (world-5-6 and Seers' tables). The six Sinclairs stood nowhere: their wiki pins carry the King's Ransom multi-NPCs 6192-6197
 * (varbit 11298, value 0 or 90 draws Anna 814 ... Frank 819, 1-89 nothing), which the spawn rounds could not place. This module
 * places the concrete children on those pins and draws them per viewer exactly as the multi-NPC table does. The study window
 * is the King's Ransom multiloc 26123 (varbit 11299: 0 = smashed window 26110); the criminal's dagger and pungent pot are the
 * wiki's "During Murder Mystery" item spawns, which the world item spawns already place: they are drawn and taken only while the
 * viewer's quest runs.
 *
 * <p>Helper: {@link Native950QMurderMysteryDialogue} (every conversation and message box).
 */
final class Native950QMurderMystery extends Native950QuestBase {
    static final int KEY = 78, DEFINITION = 28, QUEST_VARP = 2364, STARTED = 1, COMPLETE = 2;

    // ---- suspects (index order = the murderer field) ----
    static final int ANNA = 0, BOB = 1, CAROL = 2, DAVID = 3, ELIZABETH = 4, FRANK = 5, SUSPECTS = 6;
    static final String[] NAMES = {"Anna", "Bob", "Carol", "David", "Elizabeth", "Frank"};
    static final boolean[] FEMALE = {true, false, true, false, true, false};

    // ---- NPCs (dumps/npcs.txt, pinned) ----
    static final int DONOVAN = 806, PIERRE = 807, HOBBES = 808, LOUISA = 809, MARY = 810, STANFORD = 811, GUARD = 812, GOSSIP = 813,
            ANNA_NPC = 814, BOB_NPC = 815, CAROL_NPC = 816, DAVID_NPC = 817, ELIZABETH_NPC = 818, FRANK_NPC = 819, SALESMAN = 820;
    /** King's Ransom's multi-NPCs on the Sinclairs' wiki pins (varbit {@link #KR_VARBIT}); verified, never placed. */
    static final int KR_GUARD_MULTI = 6191, KR_ANNA_MULTI = 6192;
    static final int KR_VARBIT = 11298, KR_VARP = 2392;
    static final WorldTile[] FAMILY_TILES = {new WorldTile(2734, 3575, 0), new WorldTile(2748, 3559, 0), new WorldTile(2734, 3581, 1),
            new WorldTile(2739, 3581, 0), new WorldTile(2746, 3581, 1), new WorldTile(2742, 3577, 0)};
    static final WorldTile GUARD_TILE = new WorldTile(2741, 3562, 0), GOSSIP_TILE = new WorldTile(2742, 3555, 0), SALESMAN_TILE = new WorldTile(2695, 3495, 0);

    // ---- items ----
    static final int SILVER_NECKLACE = 1796, SILVER_CUP = 1798, SILVER_BOTTLE = 1800, SILVER_BOOK = 1802, SILVER_NEEDLE = 1804, SILVER_POT = 1806;
    /** Each suspect's silver item; the dusted form is the next id (verified by name and examine). */
    static final int[] SILVER = {SILVER_NECKLACE, SILVER_CUP, SILVER_BOTTLE, SILVER_BOOK, SILVER_NEEDLE, SILVER_POT};
    static final int THREAD_RED = 1808, THREAD_GREEN = 1809, THREAD_BLUE = 1810, FLYPAPER = 1811, PUNGENT_POT = 1812, DAGGER = 1813, DAGGER_DUSTED = 1814,
            KILLERS_PRINT = 1815, UNKNOWN_PRINT = 1822, EMPTY_POT = 1931, POT_OF_FLOUR = 1933, COINS = 995;
    /** Anna's print 1816 ... Frank's print 1821. */
    static final int[] PRINTS = {1816, 1817, 1818, 1819, 1820, 1821};
    /** The thread each suspect's trousers match: green Anna/David, red Bob/Carol, blue Elizabeth/Frank (the transcript's thread lines). */
    static final int[] THREAD_OF = {THREAD_GREEN, THREAD_RED, THREAD_RED, THREAD_GREEN, THREAD_BLUE, THREAD_BLUE};
    static final int FIRST_QUEST_ITEM = 1796, LAST_QUEST_ITEM = 1822;

    // ---- locs (map scan, tools/quests10/murder-mystery/MmObjectScan.java) ----
    static final int FOUNTAIN = 2654, CREST = 2655, SACKS = 2663, GATE_A = 2664, GATE_B = 2665, DRAIN = 2843, SPIDERS_NEST = 26109,
            WINDOW_SMASHED = 26110, WINDOW_SMASHED_2 = 26111, WINDOW_WHOLE = 26112, COMPOST = 26120, BEEHIVE = 26121, FLOUR_BARREL = 26122, WINDOW = 26123;
    static final int WINDOW_VARBIT = 11299;
    /** Anna's barrel 2656 ... Frank's barrel 2661. */
    static final int[] BARRELS = {2656, 2657, 2658, 2659, 2660, 2661};
    static final WorldTile[] BARREL_TILES = {new WorldTile(2733, 3575, 0), new WorldTile(2735, 3579, 0), new WorldTile(2733, 3580, 1),
            new WorldTile(2733, 3577, 1), new WorldTile(2747, 3581, 1), new WorldTile(2747, 3577, 1)};
    /** Where each suspect says the poison went: compost heap, beehive, drain, spiders' nest, fountain, family crest. */
    static final int[] SITES = {COMPOST, BEEHIVE, DRAIN, SPIDERS_NEST, FOUNTAIN, CREST};
    static final WorldTile[] SITE_TILES = {new WorldTile(2730, 3572, 0), new WorldTile(2730, 3559, 0), new WorldTile(2736, 3573, 0),
            new WorldTile(2740, 3574, 1), new WorldTile(2747, 3563, 0), new WorldTile(2746, 3573, 0)};
    static final WorldTile WINDOW_TILE = new WorldTile(2748, 3577, 0), FLOUR_TILE = new WorldTile(2733, 3582, 0),
            GATE_A_TILE = new WorldTile(2750, 3578, 0), GATE_B_TILE = new WorldTile(2749, 3578, 0);
    static final WorldTile[] SACK_TILES = {new WorldTile(2731, 3582, 0), new WorldTile(2732, 3582, 0)};
    /** Item spawns "During Murder Mystery" (wiki Criminal's dagger / Pungent pot, ItemSpawnLine). */
    static final WorldTile DAGGER_TILE = new WorldTile(2746, 3578, 0), POT_TILE = new WorldTile(2747, 3579, 0);

    // ---- flags ----
    static final int MURDERER_MASK = 7, SALESMAN_TOLD = 1 << 3, ASKED_SHIFT = 4, PROOF = 1 << 10, THREAD = 1 << 11, HANDED = 1 << 12, FLAG_BITS = 13;
    static int asked(int suspect) { return 1 << (ASKED_SHIFT + suspect); }

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(COINS, 2000)).xp(Skills.CRAFTING, 1406);
    /** The music track the wiki lists as this quest's reward (enum 1345 name). */
    static final String MUSIC = "Monarch Waltz";

    /** The murderer pick at quest start; tests pin it. Any int is folded into 0..5. */
    static volatile IntSupplier murdererSource = () -> ThreadLocalRandom.current().nextInt(SUSPECTS);
    /** The gossip's random hint (1 of 5) and any other in-dialogue roll; tests pin it. */
    static volatile IntUnaryOperator random = bound -> ThreadLocalRandom.current().nextInt(bound);

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        int[] ids = {ANNA_NPC, BOB_NPC, CAROL_NPC, DAVID_NPC, ELIZABETH_NPC, FRANK_NPC};
        for (int i = 0; i < SUSPECTS; i++)
            rows.add(Native950QuestSpawns.at(ids[i], FAMILY_TILES[i].getX(), FAMILY_TILES[i].getY(), FAMILY_TILES[i].getPlane()).shownTo((v, n) -> familyDrawn(v)));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    Native950QMurderMystery() { super(KEY, DEFINITION, "Murder Mystery"); }

    static Native950QMurderMystery module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QMurderMystery ? (Native950QMurderMystery) m : null;
    }

    // ================================================================= state
    static int murdererOf(int flags) { return flags & MURDERER_MASK; }
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        if (stage == COMPLETE) return flags >= 0 && flags < SUSPECTS;
        if (stage != STARTED || flags < 0 || (flags >>> FLAG_BITS) != 0) return false;
        int m = murdererOf(flags);
        if (m >= SUSPECTS) return false;
        int askedBits = (flags >>> ASKED_SHIFT) & 63;
        if (askedBits != 0 && (flags & SALESMAN_TOLD) == 0) return false;
        if ((flags & PROOF) != 0 && (flags & asked(m)) == 0) return false;
        return (flags & HANDED) == 0 || (flags & PROOF) != 0 && (flags & THREAD) != 0;
    }
    /** The murderer of a valid started or completed row, else -1. */
    int murderer(Player p) { return valid(p) && stage(p) >= STARTED ? murdererOf(questFlags(p)) : -1; }
    boolean has(Player p, int flag) { return at(p, STARTED) && (questFlags(p) & flag) != 0; }
    /** Sets {@code flag} at the started stage (no-op when already set or not started). */
    void mark(Player p, int flag) {
        if (!at(p, STARTED)) return;
        int f = questFlags(p);
        if ((f & flag) == flag || !legalRow(STARTED, f | flag)) return;
        set(p, STARTED, f | flag);
    }
    int thread(Player p) { int m = murderer(p); return m < 0 ? -1 : THREAD_OF[m]; }
    static boolean carries(Player p, int id) { return p.getInventory().getAmountOf(id) > 0; }
    boolean holdsThread(Player p) { int t = thread(p); return t > 0 && carries(p, t); }
    boolean holdsKillersPrint(Player p) { return carries(p, KILLERS_PRINT); }
    /** All three pieces of evidence: the thread, the killer's print and the checked lie (or already handed over). */
    boolean conclusive(Player p) { return has(p, HANDED) || has(p, PROOF) && holdsThread(p) && holdsKillersPrint(p); }

    @Override public boolean start(Player p) {
        if (!Native950QuestReach.ready(p) || stage(p) != 0 || !valid(p) || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(KEY))) return false;
        verifyCacheBindings();
        set(p, STARTED, Math.floorMod(murdererSource.getAsInt(), SUSPECTS));
        return true;
    }

    // ================================================================= journal
    static final String DESCRIPTION_1 = "Lord Sinclair, an esteemed Kandarin noble, has been murdered in his mansion.",
            DESCRIPTION_2 = "Local law enforcement are baffled.",
            DESCRIPTION_3 = "Can you apply your sharp analytical mind to uncover the evidence and discover the culprit?";
    static final String[] COLOUR = {"green", "red", "red", "green", "blue", "blue"};
    /**
     * Before the start: cache params 7814 (start) and 7815 (items). While it runs: the cache description 5968 (split at its
     * sentence breaks) and one line per piece of evidence found (local wording, see the report); then the quick guide's
     * "conclusive evidence" pointer to the guards.
     */
    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814), q.text(7815));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this) ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        int m = murdererOf(flags);
        List<String> lines = new ArrayList<>(Arrays.asList(DESCRIPTION_1, DESCRIPTION_2, DESCRIPTION_3));
        if ((flags & THREAD) != 0) lines.add("I found some " + COLOUR[m] + " thread caught on the study window.");
        if (holdsKillersPrint(p) || (flags & HANDED) != 0) lines.add("The prints on the murder weapon match " + NAMES[m] + "'s prints.");
        if ((flags & SALESMAN_TOLD) != 0) lines.add("The poison salesman sold a bottle of poison to each of the Sinclairs.");
        if ((flags & PROOF) != 0) lines.add(NAMES[m] + " lied about what the poison was used for.");
        if (conclusive(p)) lines.add("I have conclusive evidence. I should tell a guard who did it.");
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from the guard at Sinclair Mansion."; }

    // ================================================================= ids
    @Override public int[] npcIds() { return new int[]{DONOVAN, PIERRE, HOBBES, LOUISA, MARY, STANFORD, GUARD, GOSSIP, ANNA_NPC, BOB_NPC, CAROL_NPC, DAVID_NPC, ELIZABETH_NPC, FRANK_NPC, SALESMAN}; }
    @Override public int[] objectIds() {
        return new int[]{WINDOW, SACKS, FLOUR_BARREL, GATE_A, GATE_B, BARRELS[0], BARRELS[1], BARRELS[2], BARRELS[3], BARRELS[4], BARRELS[5],
                SITES[0], SITES[1], SITES[2], SITES[3], SITES[4], SITES[5]};
    }
    @Override public int[] itemIds() {
        int[] ids = new int[LAST_QUEST_ITEM - FIRST_QUEST_ITEM + 1];
        for (int i = 0; i < ids.length; i++) ids[i] = FIRST_QUEST_ITEM + i;
        return ids;
    }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public WorldTile devTile() { return new WorldTile(2741, 3560, 0); }

    // ================================================================= identity
    /** The mansion grounds (both floors): the box every quest NPC and loc of the house is checked in. */
    static boolean mansion(WorldTile t) {
        return t != null && (t.getPlane() == 0 || t.getPlane() == 1) && t.getX() >= 2720 && t.getX() <= 2760 && t.getY() >= 3550 && t.getY() <= 3590;
    }
    static boolean guard(NPC n) { return n != null && n.getId() == GUARD && mansion(n); }
    /** Which Sinclair this NPC is, or -1. */
    static int family(NPC n) { return n == null || n.getId() < ANNA_NPC || n.getId() > FRANK_NPC || !mansion(n) ? -1 : n.getId() - ANNA_NPC; }
    static boolean servant(NPC n) { return n != null && n.getId() >= DONOVAN && n.getId() <= STANFORD && mansion(n); }
    static boolean gossip(NPC n) { return n != null && n.getId() == GOSSIP && mansion(n); }
    static boolean salesman(NPC n) { return n != null && n.getId() == SALESMAN && Native950QuestReach.inside(n, 0, 2680, 3480, 2710, 3510); }
    /** The King's Ransom multi-NPC table (6192-6197): its varbit value 0 or 90 draws the Sinclair, anything else nothing. O(1). */
    static boolean familyDrawn(Player viewer) {
        if (viewer == null || viewer.getVarsManager() == null) return true;
        int kr = viewer.getVarsManager().getBitValue(KR_VARBIT);
        return kr == 0 || kr == 90;
    }

    // ================================================================= NPC hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option != 1 || !"Talk to".equals(n.getNative950MenuOption(1))) return false;
        if (guard(n) || family(n) >= 0) return true;                        // their every line is this quest's
        if (servant(n) || gossip(n)) return at(p, STARTED);               // the transcript rows answer before and after
        if (salesman(n)) return valid(p) && stage(p) >= STARTED;           // his ordinary row answers before the quest
        return false;
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (guard(n)) Native950QMurderMysteryDialogue.guard(this, p, n);
        else if (family(n) >= 0) Native950QMurderMysteryDialogue.family(this, p, n, family(n));
        else if (servant(n)) Native950QMurderMysteryDialogue.servant(this, p, n);
        else if (gossip(n)) Native950QMurderMysteryDialogue.gossip(this, p, n);
        else if (salesman(n)) Native950QMurderMysteryDialogue.salesman(this, p, n);
    }

    // ================================================================= locs
    /** Which of this quest's locs {@code o} is: its index in {@link #objectIds()} order kinds, checked by id AND tile. */
    static int barrel(WorldObject o) {
        if (o == null) return -1;
        for (int i = 0; i < SUSPECTS; i++) if (o.getId() == BARRELS[i] && o.matches(BARREL_TILES[i])) return i;
        return -1;
    }
    static int site(WorldObject o) {
        if (o == null) return -1;
        for (int i = 0; i < SUSPECTS; i++) if (o.getId() == SITES[i] && o.matches(SITE_TILES[i])) return i;
        return -1;
    }
    static boolean window(WorldObject o) { return o != null && o.getId() == WINDOW && o.matches(WINDOW_TILE); }
    static boolean sacks(WorldObject o) { return o != null && o.getId() == SACKS && (o.matches(SACK_TILES[0]) || o.matches(SACK_TILES[1])); }
    static boolean flourBarrel(WorldObject o) { return o != null && o.getId() == FLOUR_BARREL && o.matches(FLOUR_TILE); }
    static boolean gate(WorldObject o) { return o != null && (o.getId() == GATE_A && o.matches(GATE_A_TILE) || o.getId() == GATE_B && o.matches(GATE_B_TILE)); }
    /** The window form this viewer's client draws (King's Ransom varbit 11299 selects it; 0 = the smashed window 26110). */
    static int windowForm(Player viewer) {
        int v = viewer == null || viewer.getVarsManager() == null ? 0 : viewer.getVarsManager().getBitValue(WINDOW_VARBIT);
        int[] forms = {WINDOW_SMASHED, WINDOW_SMASHED_2, WINDOW_WHOLE, -1};
        return v < 0 || v >= forms.length - 1 ? forms[forms.length - 1] : forms[v];
    }
    @Override public boolean matches(WorldObject o, int clickedId, Player p) { return window(o) && clickedId >= 0 && clickedId == windowForm(p); }
    /** Every option the cache gives these locs: barrels/sacks/sites "Search"/"Investigate" (2), flour "Take From" (2), gates "Investigate" (1), window "Investigate" (2) and "Break" (3). */
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        if (window(o)) return option == 2 || option == 3;
        if (gate(o)) return option == 1;
        return option == 2 && (barrel(o) >= 0 || site(o) >= 0 || sacks(o) || flourBarrel(o));
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (window(o)) { if (option == 3) p.sendMessage("You don't want to damage evidence!"); else Native950QMurderMysteryDialogue.window(this, p, o); return; }
        if (gate(o)) { Native950QMurderMysteryDialogue.gate(p, o); return; }
        if (sacks(o)) { Native950QMurderMysteryDialogue.sacks(this, p, o); return; }
        if (flourBarrel(o)) { takeFlour(p, o); return; }
        int b = barrel(o);
        if (b >= 0) { searchBarrel(p, o, b); return; }
        int s = site(o);
        if (s >= 0) Native950QMurderMysteryDialogue.site(this, p, o, s);
    }

    /** Fills one empty pot from the kitchen's barrel of flour (any stage: the cook's barrel, "Bunch of Flours"). */
    void takeFlour(Player p, WorldObject o) {
        if (!carries(p, EMPTY_POT)) { p.sendMessage("You need something to put the flour in."); return; }
        boolean filled = Native950QuestExchange.exchange(p, new Item[]{new Item(EMPTY_POT)}, new Item[]{new Item(POT_OF_FLOUR)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o), () -> { });
        if (filled) p.sendMessage("You take some flour from the barrel. There's still plenty of flour left.");
    }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        return p != null && flourBarrel(o) && (itemId == EMPTY_POT || itemId == SILVER_POT || itemId == SILVER_POT + 1 || itemId == PUNGENT_POT);
    }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.beside(p, o)) return;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        if (itemId == EMPTY_POT) { takeFlour(p, o); return; }
        Native950QMurderMysteryDialogue.boxes(p, () -> Native950QuestReach.ready(p), "You probably shouldn't use evidence from a crime scene to keep flour in.");
    }

    static final String[] BARREL_TAKE = {"You take Anna's Silver Necklace.", "You take Bob's silver cup.", "You take Carol's silver bottle.",
            "You take David's silver book.", "You take Elizabeth's silver needle.", "You take Frank's silver pot."};
    static final String[] BARREL_HAVE = {"I already have Anna's Necklace.", "I already have Bob's cup.", "I already have Carol's bottle.",
            "I already have David's book.", "I already have Elizabeth's Needle.", "I already have Frank's pot."};
    /** A suspect's barrel hands over their silver item once while the quest runs (again only when it is owned nowhere, dusted or not). */
    void searchBarrel(Player p, WorldObject o, int suspect) {
        if (!at(p, STARTED)) { p.sendMessage("Nothing interesting happens."); return; }
        int item = SILVER[suspect];
        if (Native950QuestExchange.owns(p, item) || Native950QuestExchange.owns(p, item + 1)) { p.sendMessage(BARREL_HAVE[suspect]); return; }
        boolean taken = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, STARTED) && !Native950QuestExchange.owns(p, item) && !Native950QuestExchange.owns(p, item + 1), () -> { });
        if (!taken) { p.sendMessage("You don't have enough inventory space."); return; }
        Native950QMurderMysteryDialogue.boxes(p, () -> Native950QuestReach.ready(p), "There's something shiny hidden at the bottom. " + BARREL_TAKE[suspect]);
    }

    /** The window's thread: first time, lost (owned nowhere), or already held anywhere. Returns the box lines after the first. */
    List<String> takeThread(Player p, WorldObject o) {
        int t = thread(p);
        if (!at(p, STARTED) || t < 0) return Collections.emptyList();
        if (Native950QuestExchange.owns(p, t)) return Collections.singletonList("You have already taken the thread.");
        final int flags = questFlags(p);
        final boolean first = (flags & THREAD) == 0;
        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(t)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, STARTED) && !Native950QuestExchange.owns(p, t),
                () -> { if (first) set(p, STARTED, flags | THREAD); });
        if (!given) { p.sendMessage("You don't have enough inventory space."); return Collections.emptyList(); }
        if (first) { p.sendMessage("You take the thread."); return Collections.emptyList(); }
        return Collections.singletonList("Lucky for you there's some thread left. You should be less careless in future.");
    }

    /** A Sinclair's poison story checked at the scene: the murderer's is the lie (PROOF). */
    void checkedSite(Player p, int suspect) { if (suspect == murderer(p) && has(p, asked(suspect))) mark(p, PROOF); }

    /** The flypaper sack: one sheet per "Yes, it might be useful." while the quest runs. */
    boolean takeFlypaper(Player p, WorldObject o) {
        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(FLYPAPER)}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, STARTED), () -> { });
        if (!given) p.sendMessage("You don't have enough inventory space.");
        return given;
    }

    // ================================================================= item on item: flour, flypaper, prints
    static boolean questItem(int id) { return id >= FIRST_QUEST_ITEM && id <= LAST_QUEST_ITEM; }
    static int silverIndex(int id) { for (int i = 0; i < SUSPECTS; i++) if (SILVER[i] == id) return i; return -1; }
    static int dustedIndex(int id) { for (int i = 0; i < SUSPECTS; i++) if (SILVER[i] + 1 == id) return i; return -1; }
    static int printIndex(int id) { for (int i = 0; i < SUSPECTS; i++) if (PRINTS[i] == id) return i; return -1; }
    /** Every pair of this quest's items, and flour on any of them (answered "Nothing interesting happens." when it does nothing). */
    @Override public boolean handlesPair(Player p, int a, int b) {
        return p != null && (questItem(a) && (questItem(b) || b == POT_OF_FLOUR) || questItem(b) && a == POT_OF_FLOUR);
    }
    static final String[] DUST_1 = {"You sprinkle the flour on Anna's necklace.", "You sprinkle the flour on Bob's cup.", "You sprinkle the flour on Carol's bottle.",
            "You sprinkle the flour on David's book.", "You sprinkle the flour on Elizabeth's needle.", "You sprinkle the flour on Frank's pot"};
    static final String[] DUST_2 = {"The necklace is now coated with a thin layer of flour.", "The cup is now coated with a thin layer of flour.",
            "The bottle is now coated with a thin layer of flour.", "The Book is now coated with a thin layer of flour.",
            "The Needle is now coated with a thin layer of flour.", "The Pot is now coated with a thin layer of flour."};
    static final String[] LIFT_1 = {"You use the flypaper on the flour covered necklace.", "You use the flypaper on the flour covered cup.",
            "You use the flypaper on the flour covered bottle.", "You use the flypaper on the flour covered book.",
            "You use the flypaper on the flour covered needle.", "You use the flypaper on the flour covered pot."};
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB)) return false;
        verifyCacheBindings();
        int other = idA == POT_OF_FLOUR ? idB : idB == POT_OF_FLOUR ? idA : -1;
        if (other >= 0) return dust(p, other);
        if (idA == FLYPAPER || idB == FLYPAPER) return lift(p, idA == FLYPAPER ? idB : idA);
        if (idA == UNKNOWN_PRINT || idB == UNKNOWN_PRINT) return compare(p, idA == UNKNOWN_PRINT ? idB : idA);
        p.sendMessage("Nothing interesting happens.");
        return false;
    }
    private boolean swap(Player p, int[] consumed, int[] produced) {
        Item[] in = new Item[consumed.length], out = new Item[produced.length];
        for (int i = 0; i < in.length; i++) in[i] = new Item(consumed[i]);
        for (int i = 0; i < out.length; i++) out[i] = new Item(produced[i]);
        return Native950QuestExchange.exchange(p, in, out, () -> word(p), () -> Native950QuestReach.ready(p), () -> { });
    }
    boolean dust(Player p, int target) {
        int s = silverIndex(target);
        if (target == DAGGER) {
            if (!swap(p, new int[]{POT_OF_FLOUR, DAGGER}, new int[]{DAGGER_DUSTED, EMPTY_POT})) return false;
            p.sendMessage("You sprinkle a small amount of flour on the murder weapon.");
            p.sendMessage("The murder weapon is now coated with a thin layer of flour.");
            return true;
        }
        if (target == PUNGENT_POT) {
            if (!swap(p, new int[]{POT_OF_FLOUR}, new int[]{EMPTY_POT})) return false;
            p.sendMessage("You sprinkle a small amount of flour on the strange smelling pot.");
            p.sendMessage("The surface isn't shiny enough to take a fingerprint from.");
            return true;
        }
        if (s < 0) { p.sendMessage("Nothing interesting happens."); return false; }
        if (!swap(p, new int[]{POT_OF_FLOUR, SILVER[s]}, new int[]{SILVER[s] + 1, EMPTY_POT})) return false;
        p.sendMessage(DUST_1[s]);
        p.sendMessage(DUST_2[s]);
        return true;
    }
    boolean lift(Player p, int target) {
        if (target == DAGGER_DUSTED) {
            if (!swap(p, new int[]{FLYPAPER, DAGGER_DUSTED}, new int[]{DAGGER, UNKNOWN_PRINT})) return false;
            p.sendMessage("You use the flypaper on the floury dagger.");
            p.sendMessage("You have a clean impression of the murderer's finger prints.");
            return true;
        }
        int s = dustedIndex(target);
        if (s < 0) { p.sendMessage("Nothing interesting happens."); return false; }
        if (!swap(p, new int[]{FLYPAPER, SILVER[s] + 1}, new int[]{SILVER[s], PRINTS[s]})) return false;
        p.sendMessage(LIFT_1[s]);
        p.sendMessage("You have a clean impression of " + NAMES[s] + "'s finger prints.");
        return true;
    }
    boolean compare(Player p, int print) {
        int s = printIndex(print), m = murderer(p);
        if (s < 0 || m < 0) { p.sendMessage("Nothing interesting happens."); return false; }
        if (s == m) {
            if (!swap(p, new int[]{UNKNOWN_PRINT}, new int[]{KILLERS_PRINT})) return false;
            p.sendMessage("The finger prints are an exact match to " + NAMES[s] + "'s.");
            return true;
        }
        if (!swap(p, new int[]{PRINTS[s]}, new int[0])) return false;
        Native950QMurderMysteryDialogue.boxes(p, () -> Native950QuestReach.ready(p),
                "They don't seem to be the same. I guess that clears " + NAMES[s] + " of the crime. You destroy the useless fingerprint.");
        return true;
    }

    // ================================================================= the crime scene's dagger and pot
    /**
     * The study's dagger and pot: the world item spawns (data/items/worldSpawns.json, Native950WorldSpawns: public, re-placed
     * 60 s after a Take, "If you lose it, it will respawn in the same place") on the wiki's tiles. The wiki lists both spawns
     * "During Murder Mystery", so they are drawn and taken only while this viewer's quest runs.
     */
    static boolean sceneItem(FloorItem item) {
        return item != null && item.getTile() != null && (item.getId() == DAGGER && item.getTile().matches(DAGGER_TILE) || item.getId() == PUNGENT_POT && item.getTile().matches(POT_TILE));
    }
    /** Per viewer (hot path): the scene items exist only for an investigating player. */
    @Override public boolean groundVisible(Player viewer, FloorItem item) { return !sceneItem(item) || viewer != null && at(viewer, STARTED); }
    @Override public boolean canTake(Player p, FloorItem item) {
        if (p == null || !sceneItem(item)) return true;
        if (!at(p, STARTED)) return false;
        if (item.getId() == DAGGER && (Native950QuestExchange.owns(p, DAGGER) || Native950QuestExchange.owns(p, DAGGER_DUSTED))) { p.sendMessage("I already have the murder weapon."); return false; }
        if (item.getId() == PUNGENT_POT && Native950QuestExchange.owns(p, PUNGENT_POT)) { p.sendMessage("I already have the poisoned pot."); return false; }
        return true;
    }
    @Override public void taken(Player p, FloorItem item) {
        if (p == null || !sceneItem(item) || !at(p, STARTED)) return;
        Native950QMurderMysteryDialogue.boxes(p, () -> Native950QuestReach.ready(p), item.getId() == DAGGER
                ? "This knife doesn't seem sturdy enough to have killed Lord Sinclair." : "It seems like Lord Sinclair was drinking from this before he died.");
    }

    // ================================================================= completion
    /** Quest items the guard takes ("You hand over all the evidence."; the transcript removes every item from the quest). */
    static Item[] evidenceHeld(Player p) {
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (Item i : p.getInventory().items.getItems()) if (i != null && questItem(i.getId())) counts.merge(i.getId(), i.getAmount(), Integer::sum);
        List<Item> out = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        return out.toArray(new Item[0]);
    }
    /** The evidence goes to the guard (HANDED) in one exchange; true when it is (or already was) handed over. */
    boolean handOver(Player p, NPC n) {
        if (has(p, HANDED)) return true;
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && at(p, STARTED) && conclusive(p) && !has(p, HANDED);
        if (!guard.getAsBoolean()) return false;
        final int next = questFlags(p) | HANDED;
        if (!legalRow(STARTED, next)) return false;
        return Native950QuestExchange.exchange(p, evidenceHeld(p), new Item[0], () -> word(p), guard, () -> set(p, STARTED, next));
    }
    /** The family's reward: 2,000 coins and 1,406 Crafting XP, given or owed; the music track unlocks with it. */
    boolean finish(Player p, NPC n) {
        if (!has(p, HANDED)) return false;
        int m = murderer(p);
        Native950QuestRewards.complete(p, this, STARTED, m, REWARD, () -> Native950QuestReach.nearNpc(p, n) && has(p, HANDED));
        if (status(p) != 2) return false;
        if (Native950QuestPresentation.trackId(MUSIC) >= 0) Native950QuestPresentation.unlockMusic(p, MUSIC);
        return true;
    }
    boolean claim(Player p, NPC n) { return Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestReach.nearNpc(p, n)); }

    // ================================================================= cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (q.points != 3 || !q.members || !q.prerequisites.isEmpty() || !q.skills.isEmpty() || q.pointRequirement != 0 || variable() != QUEST_VARP || varbit()
                || started() != STARTED || completed() != COMPLETE || !"1,406 Crafting XP".equals(q.text(7818)) || !"2,000 coins".equals(q.text(7823))
                || !"Talk to the guard at the Sinclair Mansion north of Seers' Village.".equals(q.text(7814))
                || !"Empty pot, and an empty space in your backpack.".equals(q.text(7815))
                || !(DESCRIPTION_1 + " " + DESCRIPTION_2 + " " + DESCRIPTION_3).equals(q.text(5968)))
            throw new IllegalStateException("Murder Mystery definition/reward text changed");
        int[] npcs = {DONOVAN, PIERRE, HOBBES, LOUISA, MARY, STANFORD, GUARD, GOSSIP, ANNA_NPC, BOB_NPC, CAROL_NPC, DAVID_NPC, ELIZABETH_NPC, FRANK_NPC, SALESMAN};
        String[] names = {"Donovan the Family Handyman", "Pierre", "Hobbes", "Louisa", "Mary", "Stanford", "Guard", "Gossip", "Anna", "Bob", "Carol", "David", "Elizabeth", "Frank", "Poison Salesman"};
        for (int i = 0; i < npcs.length; i++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(npcs[i]);
            if (!names[i].equals(d.name) || !"Talk to".equals(d.menuOptions[0]) || d.transformTo != null) throw new IllegalStateException("Murder Mystery NPC changed " + npcs[i]);
        }
        // the King's Ransom multi-NPCs on the Sinclairs' pins: value 0 and 90 draw the concrete Sinclair
        for (int i = 0; i <= SUSPECTS; i++) {
            int multi = KR_GUARD_MULTI + i, child = i == 0 ? GUARD : ANNA_NPC + i - 1;
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(multi);
            if (d.varbitId != KR_VARBIT || d.transformTo == null || d.transformTo.length < 92 || d.transformTo[0] != child || d.transformTo[90] != child || d.transformTo[1] != -1 || d.transformTo[89] != -1)
                throw new IllegalStateException("King's Ransom multi-NPC changed " + multi);
        }
        VarBitDefinitions kr = VarBitDefinitions.getClientVarpBitDefinitions(KR_VARBIT), win = VarBitDefinitions.getClientVarpBitDefinitions(WINDOW_VARBIT);
        if (kr.baseVar != KR_VARP || kr.startBit != 0 || kr.endBit != 7 || win.baseVar != KR_VARP || win.startBit != 9 || win.endBit != 10)
            throw new IllegalStateException("King's Ransom varbits changed");
        ObjectDefinitions w = ObjectDefinitions.getObjectDefinitions(WINDOW);
        if (w.configFileId != WINDOW_VARBIT || !Arrays.equals(w.transforms, new int[]{WINDOW_SMASHED, WINDOW_SMASHED_2, WINDOW_WHOLE, -1}))
            throw new IllegalStateException("Study window multiloc changed");
        for (int form : new int[]{WINDOW_SMASHED, WINDOW_SMASHED_2}) option(form, "Smashed window", 1, "Investigate");
        option(WINDOW_SMASHED, "Smashed window", 2, "Break");
        String[] barrels = {"Anna's barrel", "Bob's barrel", "Carol's barrel", "David's barrel", "Elizabeth's barrel", "Frank's barrel"};
        for (int i = 0; i < SUSPECTS; i++) option(BARRELS[i], barrels[i], 1, "Search");
        String[] sites = {"Sinclair family compost heap", "Sinclair family beehive", "Sinclair mansion drain", "Spiders' nest", "Sinclair family fountain", "Sinclair family crest"};
        for (int i = 0; i < SUSPECTS; i++) option(SITES[i], sites[i], 1, "Investigate");
        option(SACKS, "Sacks", 1, "Investigate");
        option(FLOUR_BARREL, "Barrel of flour", 1, "Take From");
        option(GATE_A, "Sturdy wooden gate", 0, "Investigate");
        option(GATE_B, "Sturdy wooden gate", 0, "Investigate");
        String[] silver = {"Silver necklace", "Silver cup", "Silver bottle", "Silver book", "Silver needle", "Silver pot"};
        for (int i = 0; i < SUSPECTS; i++) { item(SILVER[i], silver[i]); item(SILVER[i] + 1, silver[i]); item(PRINTS[i], NAMES[i] + "'s print"); }
        int[] items = {THREAD_RED, THREAD_GREEN, THREAD_BLUE, FLYPAPER, PUNGENT_POT, DAGGER, DAGGER_DUSTED, KILLERS_PRINT, UNKNOWN_PRINT, EMPTY_POT, POT_OF_FLOUR, COINS};
        String[] itemNames = {"Criminal's thread", "Criminal's thread", "Criminal's thread", "Flypaper", "Pungent pot", "Criminal's dagger", "Criminal's dagger",
                "Killer's print", "Unknown print", "Empty pot", "Pot of flour", "Coins"};
        for (int i = 0; i < items.length; i++) item(items[i], itemNames[i]);
        if (Native950QuestPresentation.trackId(MUSIC) < 0) throw new IllegalStateException("Music track " + MUSIC + " missing");
    }
    private static void option(int id, String name, int index, String label) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name) || d.options == null || !label.equals(d.options[index])) throw new IllegalStateException("Murder Mystery loc changed " + id + " " + d.name);
    }
    private static void item(int id, String name) {
        if (!name.equals(Native950CacheItems.definition(id).getName()) || Native950CacheItems.definition(id).noted) throw new IllegalStateException("Murder Mystery item changed " + id);
    }
}
