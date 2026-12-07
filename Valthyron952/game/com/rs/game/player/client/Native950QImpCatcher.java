package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Imp Catcher (catalogue key 7, definition 72), the 27 March 2017 rework: RS3 wiki
 * <a href="https://runescape.wiki/w/Imp_Catcher">Imp Catcher</a>, its Quick guide,
 * <a href="https://runescape.wiki/w/Transcript:Imp_Catcher">Transcript:Imp Catcher</a>,
 * Transcript:Message from Mizgog and the four imp NPC pages, read 23 Sep 2026.
 *
 * <p><b>Stages are the cache's own.</b> The definition declares varp 2669 {started 1, completed 2}; the only thing it
 * drives is Mizgog's desk (multiloc 61976: 0-1 = 16169, 2 = 16170, the beads on their holder). Everything in between
 * is the four imps, and the cache gives each its own varbit on varp 6880 (3 bits each) that its multi-NPCs and its
 * vomit-pile multiloc read:
 * <pre>
 *   value  phlegmatic 35228 (24166)  choleric 35226 (24160)   melancholic 35227 (24163)  sanguine 35225 (24152 / 24155)
 *   0      hidden                    hidden                   hidden                     hidden / hidden
 *   1      Phlegmatic imp 24164      Choleric imp 24157       Melancholic imp 24161      Sanguine imp 24153 / hidden
 *   2      Phlegmatic imp            hidden (the fight)       Melancholic imp            Sanguine imp / hidden
 *   3      Phlegmatic imp            Choleric imp             Melancholic imp            hidden / Sanguine imp 24153
 *   4      Healthy imp 24165 + bead  Calm imp 24159 + bead    Happy imp 24162 + bead     hidden / Relaxed imp 24156 + bead
 *   5      Healthy imp               Calm imp                 Happy imp                  hidden / Relaxed imp
 * </pre>
 * (bead piles: 106614, 106610, 106612, 106608 draw the bead form only at 4). The server keeps each imp's value in
 * 3 bits of the quest flags: phlegmatic bits 0-2, choleric 3-5, melancholic 6-8, sanguine 9-11. A stored 0 is the
 * value 1 the client is sent once the quest has started (so a fresh start is {started, 0}); 2 = phlegmatic: hot water
 * suggested / choleric: fighting / sanguine: challenged (a lost race stays here); 3 = cured, vomit pending; 4 = the
 * bead lies in the vomit; 5 = bead taken. Melancholic never uses 2. At the completed stage every imp is published as 5.
 *
 * <p><b>Lost beads</b> (update 29 July 2024, "beads can now be reobtained after destroying or losing them"; the
 * beads' own destroy text): a taken bead (5) that the player no longer owns anywhere is published as 4, so its pile
 * shows again and can be taken again. Nothing is stored for it.
 *
 * <p>Helpers: {@link Native950QImpCatcherDialogue} (every conversation), {@link Native950QImpCatcherRace} (the
 * sanguine imp's checkpoint race), {@link Native950QImpCatcherWater} (a bowl filled at a water source and heated).
 */
final class Native950QImpCatcher extends Native950QuestBase {
    static final int KEY = 7, DEFINITION = 72, QUEST_VARP = 2669, STARTED = 1, COMPLETE = 2;
    // ---- NPCs (dumps/npcs.txt, pinned) ----
    /**
     * {@code OLD_MIZGOG}: the pre-2017 id (706, with a Trade option) that data/npcs/spawns.json still stands at 3103,3163,2.
     * The RS3 wiki's Wizard Mizgog infobox lists one current Mizgog (16187 at 3109,3148,1; 14718/14759 are historical
     * or seasonal) and none on the floor above, so the duplicate is never drawn for anyone ({@link #visible}); his amulet
     * shop is Mizgog's post-quest "Do you have any more amulets of accuracy?". The hide is that one row's tile box
     * ({@link #staleMizgog}), never the id: a 706 placed anywhere else is drawn as usual.
     */
    static final int MIZGOG = 16187, OLD_MIZGOG = 706, GRAYZAG = 16177;
    static final int SANGUINE = 24153, RACER = 24154, RELAXED = 24156, CHOLERIC = 24157, FIGHTER = 24158, CALM = 24159,
            MELANCHOLIC = 24161, HAPPY = 24162, PHLEGMATIC = 24164, HEALTHY = 24165;
    static final int SANGUINE_START_MULTI = 24152, SANGUINE_FINISH_MULTI = 24155, CHOLERIC_MULTI = 24160, MELANCHOLIC_MULTI = 24163, PHLEGMATIC_MULTI = 24166;
    // ---- items ----
    static final int MESSAGE = 39836, SANGUINE_BEAD = 39837, CHOLERIC_BEAD = 39838, MELANCHOLIC_BEAD = 39839, PHLEGMATIC_BEAD = 39840, LAMP = 39841,
            AMULET = 1478, HOT_WATER = 4456, BOWL_OF_WATER = 1921, BOWL = 1923;
    /** The tradeable beads Grayzag's ordinary imps drop (red, yellow, black, white): Mizgog calls them fakes. */
    static final int[] FAKE_BEADS = {1470, 1472, 1474, 1476};
    // ---- locs ----
    static final int DESK = 61976, DESK_EMPTY = 16169, DESK_BEADS = 16170, CHECKPOINT = 106615;
    static final WorldTile DESK_TILE = new WorldTile(3109, 3146, 1);
    /** Mizgog's own shop (data/items/shops.json 2108 "Mizgog's Amulets of Accuracy": amulet of accuracy 5,000 coins). */
    static final int MIZGOG_SHOP = 2108;

    // ---- the four imps (index order: flags bit order) ----
    static final int PHLEG = 0, CHOL = 1, MELAN = 2, SANG = 3, IMPS = 4;
    static final String[] IMP_NAMES = {"phlegmatic", "choleric", "melancholic", "sanguine"};
    static final int[] VARBITS = {35228, 35226, 35227, 35225};
    static final int[] VARBIT_LOW_BITS = {11, 5, 8, 2};
    static final int IMP_VARP = 6880;
    static final int[] BEADS = {PHLEGMATIC_BEAD, CHOLERIC_BEAD, MELANCHOLIC_BEAD, SANGUINE_BEAD};
    static final int[] BEAD_LOCS = {106614, 106610, 106612, 106608};
    static final int[] BEAD_FORMS = {106613, 106609, 106611, 106607};
    static final WorldTile[] BEAD_TILES = {new WorldTile(3184, 3165, 0), new WorldTile(3317, 3252, 0), new WorldTile(3303, 3477, 0), new WorldTile(3123, 3396, 0)};
    /**
     * Map pins (NPC map templates on each imp's wiki page); the sanguine finish pin 3123,3398 is blocked scenery, so the imp
     * stands one tile south. The choleric pin (3309,3257, edited from 3311 on 10 Mar 2025) is north-west of the Fire ruins
     * while the cache map places his vomit pile 106610 south-east of them (3317,3252): kept as the wiki has it (report,
     * Limitations); the other three imps stand one or two tiles from their piles.
     */
    static final WorldTile PHLEGMATIC_TILE = new WorldTile(3184, 3166, 0), CHOLERIC_TILE = new WorldTile(3309, 3257, 0),
            MELANCHOLIC_TILE = new WorldTile(3303, 3478, 0), SANGUINE_START_TILE = new WorldTile(3127, 3410, 0), SANGUINE_FINISH_TILE = new WorldTile(3123, 3397, 0);
    static final WorldTile MIZGOG_TILE = new WorldTile(3109, 3148, 1), GRAYZAG_TILE = new WorldTile(3110, 3155, 1);
    /** Flags value at the completed stage for tooling: none (every imp is published as 5 there). */
    static final int FIELD_MASK = 7, IMP_BITS = 12;
    /** Which stored values each imp may hold (index = value 0..5). */
    private static final boolean[][] LEGAL_VALUES = {
            {true, false, true, true, true, true},   // phlegmatic: 0, 2 hot water suggested, 3, 4, 5
            {true, false, true, true, true, true},   // choleric: 0, 2 fighting, 3, 4, 5
            {true, false, false, true, true, true},  // melancholic: 0, 3, 4, 5
            {true, false, true, true, true, true}};  // sanguine: 0, 2 challenged, 3, 4, 5
    /** The private fighter's local tag ({@link Native950QuestKills#tag}). */
    static final int FIGHTER_TAG = 0;
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(AMULET), new Item(LAMP));
    private static final Object PENDING = new Object();
    private static final int PENDING_TICKS = 30;

    private static final List<Native950QuestSpawns.Spawn> SPAWNS;
    static {
        List<Native950QuestSpawns.Spawn> rows = new ArrayList<>();
        rows.add(Native950QuestSpawns.at(HEALTHY, PHLEGMATIC_TILE.getX(), PHLEGMATIC_TILE.getY(), 0).shownTo((v, n) -> between(drawn(v, PHLEG), 4, 5)));
        rows.add(Native950QuestSpawns.at(CHOLERIC, CHOLERIC_TILE.getX(), CHOLERIC_TILE.getY(), 0).shownTo((v, n) -> { int d = drawn(v, CHOL); return d == 1 || d == 3; }));
        rows.add(Native950QuestSpawns.at(CALM, CHOLERIC_TILE.getX(), CHOLERIC_TILE.getY(), 0).shownTo((v, n) -> between(drawn(v, CHOL), 4, 5)));
        rows.add(Native950QuestSpawns.at(MELANCHOLIC, MELANCHOLIC_TILE.getX(), MELANCHOLIC_TILE.getY(), 0).shownTo((v, n) -> between(drawn(v, MELAN), 1, 3)));
        rows.add(Native950QuestSpawns.at(HAPPY, MELANCHOLIC_TILE.getX(), MELANCHOLIC_TILE.getY(), 0).shownTo((v, n) -> between(drawn(v, MELAN), 4, 5)));
        rows.add(Native950QuestSpawns.at(SANGUINE, SANGUINE_START_TILE.getX(), SANGUINE_START_TILE.getY(), 0).shownTo((v, n) -> between(drawn(v, SANG), 1, 2)));
        rows.add(Native950QuestSpawns.at(SANGUINE, SANGUINE_FINISH_TILE.getX(), SANGUINE_FINISH_TILE.getY(), 0).shownTo((v, n) -> drawn(v, SANG) == 3));
        rows.add(Native950QuestSpawns.at(RELAXED, SANGUINE_FINISH_TILE.getX(), SANGUINE_FINISH_TILE.getY(), 0).shownTo((v, n) -> between(drawn(v, SANG), 4, 5)));
        SPAWNS = Collections.unmodifiableList(rows);
    }

    Native950QImpCatcher() { super(KEY, DEFINITION, "Imp Catcher"); }

    /** The registered instance (the registry built it); null when the module failed to load. */
    static Native950QImpCatcher module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QImpCatcher ? (Native950QImpCatcher) m : null;
    }

    // ================================================================= state
    static int field(int flags, int imp) { return (flags >>> (3 * imp)) & FIELD_MASK; }
    static int with(int flags, int imp, int value) { return (flags & ~(FIELD_MASK << (3 * imp))) | ((value & FIELD_MASK) << (3 * imp)); }
    static boolean between(int v, int lo, int hi) { return v >= lo && v <= hi; }

    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0 || stage == COMPLETE) return flags == 0;
        if (stage != STARTED || flags < 0 || (flags >>> IMP_BITS) != 0) return false;
        for (int imp = 0; imp < IMPS; imp++) { int v = field(flags, imp); if (v > 5 || !LEGAL_VALUES[imp][v]) return false; }
        return true;
    }
    /** The stored value of one imp (0 = not met yet), or -1 unless the row is valid at the started stage. */
    int stored(Player p, int imp) { return at(p, STARTED) ? field(questFlags(p), imp) : -1; }
    /** Moves one imp from exactly {@code from} to {@code to}; false when the row is elsewhere. */
    boolean advance(Player p, int imp, int from, int to) {
        if (stored(p, imp) != from) return false;
        set(p, STARTED, with(questFlags(p), imp, to));
        return true;
    }
    /** What the client is (to be) sent for one imp: 0 before the start, 5 once complete, the lost-bead rule in between. */
    int effective(Player p, int imp) {
        if (p == null || !valid(p)) return 0;
        int s = stage(p);
        if (s >= COMPLETE) return 5;
        if (s != STARTED) return 0;
        int v = field(questFlags(p), imp);
        if (v == 0) return 1;
        if (v == 5 && !Native950QuestExchange.owns(p, BEADS[imp])) return 4;
        return v;
    }
    /** What this viewer's client holds for one imp (the VarsManager mirror of the published varbit): O(1), for hot paths. */
    static int drawn(Player viewer, int imp) {
        return viewer == null || viewer.getVarsManager() == null ? 0 : viewer.getVarsManager().getBitValue(VARBITS[imp]);
    }
    boolean allBeadsHeld(Player p) { for (int bead : BEADS) if (!Native950QuestExchange.ordinaryHeld(p, bead, 1)) return false; return true; }

    @Override protected void extraVars(Player p) { for (int imp = 0; imp < IMPS; imp++) writeBit(p, VARBITS[imp], effective(p, imp)); }

    /** Re-sends the imp varbits when a lost bead (or a found one) changed what the client should draw. */
    void refresh(Player p, int imp) {
        if (drawn(p, imp) != effective(p, imp)) {
            publish(p);
            if (at(p, STARTED)) refreshGuide(p);
        }
    }

    // ================================================================= journal
    /** Mizgog's note (Transcript:Message from Mizgog), one line per imp in flag order; the journal and the note read the same. */
    static final String[] NOTE_LINES = {"White - phlegmatic - water (SW Lumbridge)", "Yellow - choleric - fire (NE Al Kharid)",
            "Black - melancholic - earth (NE Varrock)", "Red - sanguine - air (SW Varrock)"};
    static final String NOTE_SEEK = "Seek out my beads at the four elemental altars.", NOTE_POWER = "They are the source of their power.";
    /** The quest description, cache param 5968 (split at its sentence break: journal lines are not wrapped). */
    static final String DESCRIPTION_1 = "Wizard Grayzag has summoned hundreds of little imps.",
            DESCRIPTION_2 = "They have stolen a lot of things belonging to Wizard Mizgog, including his magic beads.";
    /** Item requirement text of the bowl of hot water, cache param 3822 (param 887 = 4456). */
    static final String HOT_WATER_TEXT = "(Fill an empty bowl from a water source, and heat it on a range or fire.)";
    /**
     * Every line is cache or wiki text: the start text 7814 and requirement 7816 before the start; the description 5968,
     * Mizgog's note and the Quick guide's sub-steps ("Race the imp around the altar 4 times", "Take the ... bead it drops.",
     * "Return and talk to Wizard Mizgog.") while it runs; the owed-reward line is the module's {@link #owedLine}.
     */
    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814), q.text(7816));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this) ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        lines.add(DESCRIPTION_1);
        lines.add(DESCRIPTION_2);
        lines.add(NOTE_SEEK + " " + NOTE_POWER);
        for (int imp = 0; imp < IMPS; imp++) {
            int v = effective(p, imp);
            lines.add(v == 5 ? "<str>" + NOTE_LINES[imp] + "</str>" : NOTE_LINES[imp]);
            if (v == 4) lines.add("Take the " + Character.toUpperCase(IMP_NAMES[imp].charAt(0)) + IMP_NAMES[imp].substring(1) + " bead it drops.");
            else if (imp == PHLEG && v == 2) lines.add(HOT_WATER_TEXT);
            else if (imp == SANG && v == 2) lines.add("Race the imp around the altar 4 times.");
        }
        if (allBeadsHeld(p)) lines.add("Return and talk to Wizard Mizgog.");
        return lines;
    }
    @Override protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from Wizard Mizgog."; }

    // ================================================================= ids
    @Override public int[] npcIds() { return new int[]{MIZGOG, OLD_MIZGOG, GRAYZAG, PHLEGMATIC, FIGHTER, RACER}; }
    @Override public int[] objectIds() { return Native950QImpCatcherWater.objectIds(BEAD_LOCS); }
    @Override public int[] itemIds() { return new int[]{MESSAGE, LAMP}; }
    @Override public List<Native950QuestSpawns.Spawn> spawns() { return SPAWNS; }
    @Override public WorldTile devTile() { return new WorldTile(3110, 3148, 1); }

    // ================================================================= NPC identity
    static boolean mizgog(NPC n) { return n != null && n.getId() == MIZGOG && n.getPlane() == 1 && n.withinDistance(MIZGOG_TILE, 6); }
    /**
     * The stale 706 row itself (spawns.json 3103,3163,2, wander 0): the top floor of the Wizards' Tower, three tiles either way.
     * 706 is an ordinary merchant id to the shop router ({@code Native950Shops}); any 706 standing anywhere else is not this
     * quest's to hide.
     */
    static boolean staleMizgog(NPC n) { return n != null && n.getId() == OLD_MIZGOG && Native950QuestReach.inside(n, 2, 3100, 3160, 3106, 3166); }
    static boolean grayzag(NPC n) { return n != null && n.getId() == GRAYZAG && n.getPlane() == 1 && n.withinDistance(GRAYZAG_TILE, 6); }
    /** Which imp this NPC is (the standing phlegmatic imp or one of this module's rows), or -1. */
    static int impOf(NPC n) {
        if (n == null || n.getPlane() != 0) return -1;
        switch (n.getId()) {
            case PHLEGMATIC: case HEALTHY: return n.withinDistance(PHLEGMATIC_TILE, 4) ? PHLEG : -1;
            case CHOLERIC: case CALM: return n.withinDistance(CHOLERIC_TILE, 4) ? CHOL : -1;
            case MELANCHOLIC: case HAPPY: return n.withinDistance(MELANCHOLIC_TILE, 4) ? MELAN : -1;
            case SANGUINE: case RELAXED: return n.withinDistance(SANGUINE_START_TILE, 4) || n.withinDistance(SANGUINE_FINISH_TILE, 4) ? SANG : -1;
            default: return -1;
        }
    }
    /** The spot a conversation with this imp is held at (the sanguine imp moves to the finish once the race is won). */
    static WorldTile spot(int imp, int value) {
        switch (imp) {
            case PHLEG: return PHLEGMATIC_TILE;
            case CHOL: return CHOLERIC_TILE;
            case MELAN: return MELANCHOLIC_TILE;
            default: return value >= 3 ? SANGUINE_FINISH_TILE : SANGUINE_START_TILE;
        }
    }
    /** Dialogue guard for the imps: ready and within six tiles of the imp's spot on the ground floor. */
    boolean nearImp(Player p, int imp) {
        return Native950QuestReach.ready(p) && p.getPlane() == 0 && p.withinDistance(spot(imp, effective(p, imp)), 6);
    }

    @Override public boolean visible(Player viewer, NPC n) {
        if (viewer != null && n != null && n.getId() == PHLEGMATIC && impOf(n) == PHLEG) return between(drawn(viewer, PHLEG), 1, 3);
        if (staleMizgog(n)) return false;                                     // the stale duplicate only: see OLD_MIZGOG
        return super.visible(viewer, n);
    }

    // ================================================================= NPC hooks
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option != 1 || !"Talk to".equals(n.getNative950MenuOption(1))) return false;
        if (mizgog(n)) return true;                                           // his every line is Imp Catcher's
        if (grayzag(n)) return valid(p);                                      // Transcript:Wizard Grayzag is all Imp Catcher-gated
        int imp = impOf(n);
        return imp >= 0 && valid(p) && stage(p) >= STARTED && Native950QuestNpcs.visible(p, n);
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (mizgog(n)) { Native950QImpCatcherDialogue.mizgog(this, p, n); return; }
        if (grayzag(n)) { Native950QImpCatcherDialogue.grayzag(this, p, n); return; }
        Native950QImpCatcherDialogue.imp(this, p, n, impOf(n));
    }
    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        return p != null && impOf(n) >= 0 && valid(p) && stage(p) >= STARTED && Native950QuestNpcs.visible(p, n);
    }
    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        int imp = impOf(n);
        if (imp < 0 || !acceptsItemOnNpc(p, n, itemId) || !Native950QuestReach.nearNpc(p, n)) return;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        verifyCacheBindings();
        if (imp == PHLEG && itemId == HOT_WATER && stored(p, PHLEG) >= 0 && stored(p, PHLEG) <= 2) {
            Native950FaceLock.lock(p, n);
            Native950QImpCatcherDialogue.imp(this, p, n, imp);            // the same conversation Talk-to plays with the bowl held
            return;
        }
        p.sendMessage("Nothing interesting happens.");
    }

    // ================================================================= the choleric imp's fight
    /** Summons this player's private level-5 choleric imp where the angry one stood, and makes it attack. */
    boolean startFight(Player p) {
        if (stored(p, CHOL) != 0 || !Native950QuestReach.ready(p)) return false;
        WorldTile tile = freeTileNear(CHOLERIC_TILE);
        NPC fighter = tile == null ? null : Native950QuestKills.summonBoss(p, this, FIGHTER_TAG, FIGHTER, tile, fighterProfile());
        if (fighter == null) return false;
        if (!advance(p, CHOL, 0, 2)) { Native950QuestKills.retire(p, this, FIGHTER_TAG); return false; }
        fighter.setNextForceTalk(new ForceTalk("Rarrrrr!"));
        return true;
    }
    /** Cache combat params (641 max hit, 14 speed, 29 accuracy, 2865 armour, 26 class, 2848 weakness); wiki: 200 life points, Attack 4, Defence 4, melee. */
    static Native950NpcCombatProfile fighterProfile() { return Native950QuestKills.bossProfile(FIGHTER, 200, 4, 4, Native950CombatStyles.MELEE, 1); }
    static WorldTile freeTileNear(WorldTile t) {
        int[][] around = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {1, 1}, {-1, 1}};
        for (int[] d : around) if (World.isFloorFree(t.getPlane(), t.getX() + d[0], t.getY() + d[1], 1)) return new WorldTile(t.getX() + d[0], t.getY() + d[1], t.getPlane());
        return null;
    }
    @Override public void onNpcDeath(Player killer, NPC n) {
        if (n == null || n.getId() != FIGHTER || killer == null) return;
        if (!Native950QuestKills.ownedKill(killer, n, this, FIGHTER_TAG) || !Native950QuestKills.creditOnce(this, killer, n, FIGHTER)) return;
        if (!advance(killer, CHOL, 2, 3)) return;
        n.setNextForceTalk(new ForceTalk("Ow, my spleen!"));
        pend(killer, CHOL);                                               // "Upon defeating the choleric imp" plays once the fight is over
    }
    /** A fight the player cannot finish any more (the fighter retired: they walked off, logged out, died) puts the angry imp back. */
    void resetFight(Player p) {
        if (stored(p, CHOL) == 2 && Native950QuestKills.find(p, this, FIGHTER_TAG) == null) advance(p, CHOL, 2, 0);
    }

    // ================================================================= pending conversations (after the fight, after the race)
    void pend(Player p, int imp) { p.getTemporaryAttributtes().put(PENDING, new long[]{imp, Native950QuestNpcs.tick() + PENDING_TICKS}); }
    @Override public void playerTick(Player p) {
        Object pending = p.getTemporaryAttributtes().get(PENDING);
        if (!(pending instanceof long[])) return;
        long[] row = (long[]) pending; int imp = (int) row[0];
        if (Native950QuestNpcs.tick() > row[1] || stored(p, imp) != 3) { p.getTemporaryAttributtes().remove(PENDING); return; }
        Native950Instances.Instance instance = Native950Instances.of(p);
        if (!Native950QuestReach.ready(p) || p.getDialogueManager().getDialogue() != null || instance != null && instance.containsTile(p) || !nearImp(p, imp)) return;
        NPC n = impNpc(imp, p);
        if (n == null) return;
        p.getTemporaryAttributtes().remove(PENDING);
        Native950FaceLock.lock(p, n);
        Native950QImpCatcherDialogue.imp(this, p, n, imp);
    }
    /** The imp NPC this player currently sees at the imp's spot. */
    NPC impNpc(int imp, Player p) {
        WorldTile at = spot(imp, effective(p, imp));
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && impOf(n) == imp && n.withinDistance(at, 1) && Native950QuestNpcs.visible(p, n)) return n;
        return null;
    }

    // ================================================================= the vomit piles
    static int beadLoc(WorldObject o) {
        if (o == null || o.getPlane() != 0) return -1;
        for (int imp = 0; imp < IMPS; imp++) if (o.getId() == BEAD_LOCS[imp] && o.getX() == BEAD_TILES[imp].getX() && o.getY() == BEAD_TILES[imp].getY()) return imp;
        return -1;
    }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) { return option == 1 && beadLoc(o) >= 0; }
    /** The client draws the bead form only while this player's imp varbit is 4. */
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        int imp = beadLoc(o);
        return imp >= 0 && clickedId == BEAD_FORMS[imp] && drawn(p, imp) == 4;
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        int imp = beadLoc(o);
        if (imp < 0 || option != 1 || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (effective(p, imp) != 4 || drawn(p, imp) != 4 || !at(p, STARTED)) { p.sendMessage("Nothing interesting happens."); return; }
        final int flags = questFlags(p), stored = field(flags, imp);
        final int next = with(flags, imp, 5);
        boolean taken = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BEADS[imp])}, () -> word(p),
                () -> Native950QuestReach.beside(p, o) && at(p, STARTED) && effective(p, imp) == 4,
                () -> { if (stored == 5) publish(p); else set(p, STARTED, next); });
        if (!taken) { Native950QImpCatcherDialogue.warn(p, "You need a free space in your backpack."); return; }
        Native950QImpCatcherDialogue.beadTaken(this, p, imp);
    }

    // ================================================================= bowls, water sources and heat
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return Native950QImpCatcherWater.accepts(p, o, itemId); }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) { Native950QImpCatcherWater.use(p, o, slot, itemId); }

    // ================================================================= Mizgog's note
    @Override public boolean handlesItem(Player p, int id, String option) { return id == MESSAGE && "Read".equalsIgnoreCase(option); }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id != MESSAGE || !"Read".equalsIgnoreCase(option) || !Native950QuestReach.ready(p)) return;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != MESSAGE) return;
        Native950QImpCatcherDialogue.readNote(p);
    }

    // ================================================================= completion
    /** Four beads out and the reward in, together; when the reward cannot be added (a controller veto) the beads still complete the quest and the reward is owed. */
    boolean finish(Player p, NPC n) {
        if (!Native950QuestReach.nearNpc(p, n) || !at(p, STARTED) || !allBeadsHeld(p)) return false;
        Item[] beads = new Item[BEADS.length];
        for (int i = 0; i < BEADS.length; i++) beads[i] = new Item(BEADS[i]);
        java.util.function.BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && at(p, STARTED) && allBeadsHeld(p);
        boolean delivered = Native950QuestExchange.exchange(p, beads, REWARD.copyItems(), () -> word(p), guard,
                () -> set(p, COMPLETE, Native950QuestRewards.DELIVERED));
        if (!delivered && !Native950QuestExchange.exchange(p, beads, new Item[0], () -> word(p), guard, () -> set(p, COMPLETE, 0))) return false;
        if (!delivered) p.sendMessage("You do not have enough room for your reward; it will wait until you make room.");
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
        return true;
    }

    // ================================================================= player lifecycle
    /** The four imp areas (plane 0, 20 tiles around each spot): lost beads and abandoned fights are re-checked there. */
    private static int area(Player p) {
        if (p.getPlane() != 0) return -1;
        if (p.withinDistance(PHLEGMATIC_TILE, 20)) return PHLEG;
        if (p.withinDistance(CHOLERIC_TILE, 20)) return CHOL;
        if (p.withinDistance(MELANCHOLIC_TILE, 20)) return MELAN;
        if (p.withinDistance(SANGUINE_START_TILE, 20)) return SANG;
        return -1;
    }
    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        int imp = area(p);
        if (imp < 0 || !at(p, STARTED)) return;
        if (imp == CHOL) resetFight(p);
        refresh(p, imp);
    }
    @Override public void onLogin(Player p) {
        if (at(p, STARTED)) {
            resetFight(p);
            refreshGuide(p);
        }
    }
    @Override public void onLogout(Player p) {
        Native950QImpCatcherRace.forget(p);
        p.getTemporaryAttributtes().remove(PENDING);
        Native950QuestGuide.clearIfOwned(p, KEY);
    }
    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        if (!at(p, STARTED)) return null;
        if (allBeadsHeld(p))
            return Native950QuestGuide.Target.npc(MIZGOG_TILE, "Return to Wizard Mizgog with all four beads.", MIZGOG);
        for (int imp = 0; imp < IMPS; imp++) {
            int v = effective(p, imp);
            if (v >= 5) continue;
            WorldTile at = spot(imp, v);
            if (v == 4)
                return Native950QuestGuide.Target.object(BEAD_TILES[imp], BEAD_FORMS[imp],
                        "Take the " + IMP_NAMES[imp] + " bead from the pile.");
            if (imp == PHLEG && v == 2)
                return Native950QuestGuide.Target.npc(at, "Give the phlegmatic imp a bowl of hot water.", PHLEGMATIC, HEALTHY);
            if (imp == SANG && v == 2)
                return Native950QuestGuide.Target.npc(at, "Race the sanguine imp around the air altar.", SANGUINE, RACER);
            int[] ids = imp == PHLEG ? new int[]{PHLEGMATIC, HEALTHY} : imp == CHOL ? new int[]{CHOLERIC, CALM, FIGHTER}
                    : imp == MELAN ? new int[]{MELANCHOLIC, HAPPY} : new int[]{SANGUINE, RELAXED};
            return Native950QuestGuide.Target.npc(at, "Help the " + IMP_NAMES[imp] + " imp and recover its bead.", ids);
        }
        return null;
    }
    @Override public void onPlayerDeath(Player p) {
        if (!at(p, STARTED)) return;
        Native950QuestKills.retire(p, this, FIGHTER_TAG);
        resetFight(p);
    }
    // ================================================================= cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (q.points != 1 || q.members || !q.prerequisites.isEmpty() || !q.skills.isEmpty() || q.pointRequirement != 0 || variable() != QUEST_VARP || varbit()
                || started() != STARTED || completed() != COMPLETE || !"875 Magic XP lamp".equals(q.text(7818))
                || !"An amulet of accuracy<br>Access to Mizgog's amulet shop".equals(q.text(7823))
                || !"Talk to Wizard Mizgog on the first floor of the Wizards' Tower, south of Draynor.".equals(q.text(7814))
                || !"Must be able to defeat one level 5 imp.".equals(q.text(7816)) || !(DESCRIPTION_1 + " " + DESCRIPTION_2).equals(q.text(5968))
                || !HOT_WATER_TEXT.equals(q.text(3822)))
            throw new IllegalStateException("Imp Catcher definition/reward text changed");
        int[] npcs = {MIZGOG, OLD_MIZGOG, GRAYZAG, SANGUINE, RACER, RELAXED, CHOLERIC, FIGHTER, CALM, MELANCHOLIC, HAPPY, PHLEGMATIC, HEALTHY};
        String[] names = {"Wizard Mizgog", "Wizard Mizgog", "Wizard Grayzag", "Sanguine imp", "Sanguine imp", "Relaxed imp", "Choleric imp", "Choleric imp",
                "Calm imp", "Melancholic imp", "Happy imp", "Phlegmatic imp", "Healthy imp"};
        for (int i = 0; i < npcs.length; i++) if (!names[i].equals(NPCDefinitions.getNPCDefinitions(npcs[i]).name)) throw new IllegalStateException("Imp Catcher NPC changed " + npcs[i]);
        for (int id : new int[]{MIZGOG, GRAYZAG, SANGUINE, RELAXED, CHOLERIC, CALM, MELANCHOLIC, HAPPY, PHLEGMATIC, HEALTHY})
            if (!"Talk to".equals(NPCDefinitions.getNPCDefinitions(id).menuOptions[0])) throw new IllegalStateException("Imp Catcher NPC menu changed " + id);
        NPCDefinitions fighter = NPCDefinitions.getNPCDefinitions(FIGHTER);
        if (fighter.combatLevel != 5 || !"Attack".equals(fighter.menuOptions[1])) throw new IllegalStateException("Choleric imp (fighter) changed");
        // the cache's multi-NPCs: which child each imp varbit value draws
        int[][] multis = {
                {PHLEGMATIC_MULTI, VARBITS[PHLEG], -1, PHLEGMATIC, PHLEGMATIC, PHLEGMATIC, HEALTHY, HEALTHY, -1},
                {CHOLERIC_MULTI, VARBITS[CHOL], -1, CHOLERIC, -1, CHOLERIC, CALM, CALM, -1},
                {MELANCHOLIC_MULTI, VARBITS[MELAN], -1, MELANCHOLIC, MELANCHOLIC, MELANCHOLIC, HAPPY, HAPPY, -1},
                {SANGUINE_FINISH_MULTI, VARBITS[SANG], -1, -1, -1, SANGUINE, RELAXED, RELAXED, -1}};
        for (int[] m : multis) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(m[0]);
            if (d.varbitId != m[1] || !Arrays.equals(d.transformTo, Arrays.copyOfRange(m, 2, m.length))) throw new IllegalStateException("Imp Catcher multi-NPC changed " + m[0]);
        }
        NPCDefinitions start = NPCDefinitions.getNPCDefinitions(SANGUINE_START_MULTI);
        if (start.varbitId != VARBITS[SANG] || !Arrays.equals(start.transformTo, new int[]{-1, SANGUINE, SANGUINE, -1})) throw new IllegalStateException("Sanguine start multi-NPC changed");
        for (int imp = 0; imp < IMPS; imp++) {
            VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(VARBITS[imp]);
            if (bit.baseVar != IMP_VARP || bit.startBit != VARBIT_LOW_BITS[imp] || bit.endBit != VARBIT_LOW_BITS[imp] + 2) throw new IllegalStateException("Imp varbit changed " + VARBITS[imp]);
            ObjectDefinitions pile = ObjectDefinitions.getObjectDefinitions(BEAD_LOCS[imp]);
            if (pile.configFileId != VARBITS[imp] || !Arrays.equals(pile.transforms, new int[]{-1, -1, -1, -1, BEAD_FORMS[imp], -1})) throw new IllegalStateException("Bead pile multiloc changed " + BEAD_LOCS[imp]);
            ObjectDefinitions form = ObjectDefinitions.getObjectDefinitions(BEAD_FORMS[imp]);
            String bead = Character.toUpperCase(IMP_NAMES[imp].charAt(0)) + IMP_NAMES[imp].substring(1) + " bead";
            if (!bead.equals(form.name) || form.options == null || !"Take".equals(form.options[0])) throw new IllegalStateException("Bead loc changed " + BEAD_FORMS[imp]);
            if (!bead.equals(Native950CacheItems.definition(BEADS[imp]).getName())) throw new IllegalStateException("Bead item changed " + BEADS[imp]);
        }
        ObjectDefinitions desk = ObjectDefinitions.getObjectDefinitions(DESK);
        if (desk.configId != QUEST_VARP || !Arrays.equals(desk.transforms, new int[]{DESK_EMPTY, DESK_EMPTY, DESK_BEADS, DESK_EMPTY})
                || !"Mizgog's desk".equals(ObjectDefinitions.getObjectDefinitions(DESK_EMPTY).name) || !"Mizgog's desk".equals(ObjectDefinitions.getObjectDefinitions(DESK_BEADS).name))
            throw new IllegalStateException("Mizgog's desk multiloc changed");
        if (!"Checkpoint".equals(ObjectDefinitions.getObjectDefinitions(CHECKPOINT).name)) throw new IllegalStateException("Race checkpoint loc changed");
        int[] items = {MESSAGE, LAMP, AMULET, HOT_WATER, BOWL_OF_WATER, BOWL};
        String[] itemNames = {"Message from Mizgog", "Magic XP lamp", "Amulet of accuracy", "Bowl of hot water", "Bowl of water", "Bowl"};
        for (int i = 0; i < items.length; i++) if (!itemNames[i].equals(Native950CacheItems.definition(items[i]).getName()) || Native950CacheItems.definition(items[i]).noted)
            throw new IllegalStateException("Imp Catcher item changed " + items[i]);
        String[] fakes = {"Red bead", "Yellow bead", "Black bead", "White bead"};
        for (int i = 0; i < FAKE_BEADS.length; i++) if (!fakes[i].equals(Native950CacheItems.definition(FAKE_BEADS[i]).getName())) throw new IllegalStateException("Fake bead changed " + FAKE_BEADS[i]);
        if (!"Read".equals(Native950CacheItems.definition(MESSAGE).inventoryOptions[0])) throw new IllegalStateException("Message from Mizgog lost its Read option");
        // the reward lamp: 875 Magic XP (param 58 = XP x 10, 4242 = the fixed skill), routed to Native950QuestLamps
        if (Native950CacheItems.definition(LAMP).getCSOpcode(58) != 8750 || Native950CacheItems.definition(LAMP).getCSOpcode(4242) != Skills.MAGIC
                || !"Rub".equals(Native950CacheItems.definition(LAMP).inventoryOptions[0]) || !Native950QuestLamps.isRewardLamp(LAMP))
            throw new IllegalStateException("Imp Catcher lamp changed");
        Native950QImpCatcherWater.verify();
    }
}
