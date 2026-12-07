package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * BIG8P2 "dnd": the Guthixian Cache (RS3 wiki "Guthixian Cache" rev 37146984-era page, "Module:Chart data/guthixian cache"
 * rev 36971790, "Ancient/Confused/Enraged automaton", "Statue of Cres", "Unstable wisp", "Unstable memory device", all
 * fetched 28 Sep 2026). A former Distraction and Diversion that is still live: since the Dailyscape Overhaul (16 March
 * 2026) "Entry into a Guthixian Cache is now entirely player-driven".
 *
 * <h2>Entry (the rifts)</h2>
 * Every colony rift except the pale one is multiloc 2571 (the Elder Halls' is 66522) on player varbit 52328 (varp 12688
 * bits 0-13): values 0-799 draw the ordinary energy rift 87306 (89975), value 800 draws the cache form 93489 (93495)
 * whose fifth option is "Enter cache" (measured from the 950 cache; the pale rift is 87306 placed directly, so it never
 * opens - wiki: "any energy rift other than the one at the pale wisp colony"). The varbit is the player's own count of
 * memories converted: {@link Native950DndHooks#memoryConverted} (one marked line in
 * {@code Native950Divination.ConvertJourney.convert}) adds one per converted memory at a colony rift, capped at 800;
 * "Enter cache" then needs Divination 35 and the count stays at 800 "until you enter and subsequently exit it".
 *
 * <h2>The cache</h2>
 * The 950 map places the cache room at 5766-5816, 5766-5816 plane 2: the unstable rift 93481 (Offer memory / Exit cache)
 * at 5788,5788, four Statues of Cres 93482-93485 in the corners, memory shelves on the walls (tiny 93472/93475/93478,
 * raw 93473/93476/93479, large 93480, ancient 105712). The room is shared, not instanced (as retail).
 * <ul>
 *   <li>Memories (wiki table): tiny 2 points / Divination 1, raw 3 / 45, large 5 / 85, ancient 6 / 92 + Children of
 *       Mah (waived while that quest is not native). One at a time, both hands free: the jar is held in the weapon slot
 *       (items 32471-32473, 39238, "Wield") until it is offered, smashed or dropped by becoming Cres.</li>
 *   <li>Automatons: 8 ancient (1 point, level 1), 2 confused (2, 45; NE and SW corners), 2 enraged (3, 85; NW and SE
 *       corners). An active automaton next to a player carrying a memory "will swipe the memory out of the player's
 *       hands". Subdued forms 20195/20199/20203.</li>
 *   <li>Statues of Cres: Transform for 60 seconds (click again to end early), then a 60-second cooldown; as Cres a player
 *       can "Disable" (subdue) an automaton they have the level for.</li>
 *   <li>Abilities and charges (wiki "Abilities"): human double points 24 s (1 charge / 5 memories), immunity 12 s
 *       (1 / 10 memories); Cres double points 12 s (1 / 10 subdued), subdue all (1 / 20 subdued; no points for
 *       automatons above the player's level, and not doubled).</li>
 *   <li>Unstable wisps at the four cardinal points of the perimeter: Harvest gives 1-3 unstable energy always and an
 *       unstable memory commonly; Weave 2 memories + 4 energy into an unstable memory device; Throw it to make a 9x9
 *       area that attracts nearby automatons to its centre. Unstable items are removed on leaving.</li>
 *   <li>Points are capped at 100 per cache and kept over a logout (the Cres cooldown restarts and the memory/automaton
 *       counts and charges reset, as the wiki says for a world hop).</li>
 * </ul>
 *
 * <h2>Rewards (on "Exit cache")</h2>
 * Divination XP = points x the per-level value of "Module:Chart data/guthixian cache" (equal to cache enum 9394, which the
 * HUD's own tooltip multiplies by the points; checked in {@link #verifyCacheBindings}); not boostable. The temporary
 * benefits last points / 20 minutes, at most 5 minutes (recorded; see below). A diviner's outfit piece the player does
 * not own drops with chance points / 200 (at most one per cache, only when XP was received).
 *
 * <h2>Retail interface</h2>
 * The cache HUD is interface 1545 (scripts 10688-10698), mounted in the minigame overlay slot 1477:639 (wrapper 638, as
 * the Troll Invasion HUD). Its player varbits (varps 4846-4849) are written raw: 25543 points, 25548 the pre-2026 daily
 * total (kept 0: no daily cap now), 25550 Cres form (also the automaton multiloc's varbit), 25551 memories converted,
 * 25552 automatons subdued, 25553-25556 the four charge counts, 25557-25559 the three running abilities, 27163 players
 * currently Cres. Script 10697 (argument 1 = "Time left as Cres", 0 = "Cres statue cooldown") starts the 60-second text
 * timer. The four ability buttons (1545:25, :32, :36, :40, "Select") are handled here.
 *
 * <h2>Approximations</h2>
 * Unpublished numbers: an automaton stays subdued 30 seconds, chases a memory carrier within 6 tiles, swipes when its
 * footprint is next to the carrier (then waits 3 seconds), and a thrown device lasts 10 seconds and pulls automatons
 * whose anchor is inside its9x9 area; an unstable memory drops on one harvest in three. Active automatons keep their
 * authoritative child definitions while the native viewport sends the proven variable parents20192/20196/20200;
 * per-player varbit25550 selects the human Examine-only or Cres Disable form, including actors already visible. The exact Cache-specific Cres20204 appearance is emitted through the verified950 NPC morph escape.
 * Only its cache-owned movement and idle set is used; no unidentified transform/subdue sequence is guessed. A device lands at the thrower's
 * feet (the retail target cursor is not bound). The earned timer now drives native boost29340, porter charge saving and ordinary-memory
 * convert-all through Native950DivinationCacheBoost; existing divine trees and supported mining rocks apply the bonus in Native950DivinationLocations.
 * Other divine-location families and Stored Power bottles remain separate paths; the Cache proc animation has no proven current binding. Cres double-points timing now pauses at natural form expiry and resumes on re-entry, including the
 * documented non-scoring resumed timer until a new charge is used. Human timing and early voluntary cancellation are unchanged.
 */
public final class Native950DndGuthixianCache implements Native950BossModule {
    static final String KEY = "dnd:guthixian-cache";

    // ------------------------------------------------------------------ rifts
    static final int COUNTER_VARBIT = 52328, COUNTER_VARP = 12688, TARGET = 800, ENTRY_LEVEL = 35;
    static final int COLONY_RIFT = 2571, ELDER_RIFT = 66522, RIFT_FORM = 87306, ELDER_RIFT_FORM = 89975, CACHE_FORM = 93489, ELDER_CACHE_FORM = 93495;

    // ------------------------------------------------------------------ the room
    static final int UNSTABLE_RIFT = 93481;
    static final WorldTile RIFT_TILE = new WorldTile(5788, 5788, 2), ARRIVAL = new WorldTile(5791, 5776, 2);
    static final int[] STATUES = {93482, 93483, 93484, 93485};
    static final int WISP = 20508, ENERGY = 60290, UNSTABLE_MEMORY = 60289, DEVICE = 60291;
    static final WorldTile[] WISP_TILES = {new WorldTile(5791, 5810, 2), new WorldTile(5811, 5791, 2), new WorldTile(5791, 5773, 2), new WorldTile(5773, 5791, 2)};
    static final int[] OUTFIT = {29865, 29866, 29867, 29869, 29868, 32275};
    static final int CAP = 100;

    static boolean inCache(WorldTile t) {
        return t != null && t.getPlane() == 2 && t.getX() >= 5766 && t.getX() <= 5816 && t.getY() >= 5766 && t.getY() <= 5816;
    }

    enum Memory {
        TINY("Tiny memory", 32471, 2, 1, 93472, 93475, 93478),
        RAW("Raw memory", 32472, 3, 45, 93473, 93476, 93479),
        LARGE("Large memory", 32473, 5, 85, 93480),
        ANCIENT("Ancient memory", 39238, 6, 92, 105712);
        final String name; final int item, points, level; final int[] shelves;
        Memory(String name, int item, int points, int level, int... shelves) { this.name = name; this.item = item; this.points = points; this.level = level; this.shelves = shelves; }
        static Memory ofShelf(int id) { for (Memory m : values()) for (int s : m.shelves) if (s == id) return m; return null; }
        static Memory ofItem(int id) { for (Memory m : values()) if (m.item == id) return m; return null; }
    }

    enum Kind {
        ANCIENT("Ancient automaton", 20194, 20195, 1, 1), CONFUSED("Confused automaton", 20198, 20199, 2, 45), ENRAGED("Enraged automaton", 20202, 20203, 3, 85);
        final String name; final int active, subdued, points, level;
        Kind(String name, int active, int subdued, int points, int level) { this.name = name; this.active = active; this.subdued = subdued; this.points = points; this.level = level; }
        static Kind of(int npcId) { for (Kind k : values()) if (k.active == npcId || k.subdued == npcId) return k; return null; }
    }

    /** Eight ancient automatons around the rift; confused NE + SW, enraged NW + SE (wiki). */
    static final Object[][] AUTOMATONS = {
            {Kind.ANCIENT, 5780, 5779}, {Kind.ANCIENT, 5791, 5780}, {Kind.ANCIENT, 5801, 5779}, {Kind.ANCIENT, 5802, 5791},
            {Kind.ANCIENT, 5801, 5802}, {Kind.ANCIENT, 5791, 5801}, {Kind.ANCIENT, 5780, 5802}, {Kind.ANCIENT, 5779, 5791},
            {Kind.CONFUSED, 5806, 5805}, {Kind.CONFUSED, 5776, 5777}, {Kind.ENRAGED, 5776, 5805}, {Kind.ENRAGED, 5806, 5777}};

    // ------------------------------------------------------------------ HUD (interface 1545)
    static final int HUD = 1545, HUD_PARENT = 1477, HUD_SLOT = 639, HUD_WRAPPER = 637, CRES_SCRIPT = 10697;
    static final int VB_POINTS = 25543, VB_DAILY = 25548, VB_CRES = 25550, VB_MEMORIES = 25551, VB_SUBDUED = 25552,
            VB_CH_DOUBLE = 25553, VB_CH_IMMUNITY = 25554, VB_CH_CRES_DOUBLE = 25555, VB_CH_SUBDUE_ALL = 25556,
            VB_ON_DOUBLE = 25557, VB_ON_IMMUNITY = 25558, VB_ON_CRES_DOUBLE = 25559, VB_CRES_COUNT = 27163;
    static final int BTN_DOUBLE = 25, BTN_IMMUNITY = 32, BTN_CRES_DOUBLE = 36, BTN_SUBDUE_ALL = 40;
    /** varbit -> {varp, low bit, high bit}: pinned against the cache in {@link #verifyCacheBindings}. */
    static final int[][] HUD_VARBITS = {{VB_POINTS, 4846, 0, 6}, {VB_DAILY, 4847, 24, 31}, {VB_CRES, 4848, 3, 3}, {VB_MEMORIES, 4848, 4, 10},
            {VB_SUBDUED, 4848, 11, 17}, {VB_CH_DOUBLE, 4848, 18, 22}, {VB_CH_IMMUNITY, 4848, 23, 26}, {VB_CH_CRES_DOUBLE, 4848, 27, 30},
            {VB_CH_SUBDUE_ALL, 4849, 0, 2}, {VB_ON_DOUBLE, 4848, 31, 31}, {VB_ON_IMMUNITY, 4849, 3, 3}, {VB_ON_CRES_DOUBLE, 4849, 4, 4},
            {VB_CRES_COUNT, 4849, 5, 15}, {COUNTER_VARBIT, COUNTER_VARP, 0, 13}};

    // ------------------------------------------------------------------ timings (ticks of 0.6 s)
    static final int CRES_TICKS = 100, COOLDOWN_TICKS = 100, DOUBLE_TICKS = 40, IMMUNITY_TICKS = 20, CRES_DOUBLE_TICKS = 20;
    static final int SUBDUE_TICKS = 50, SWIPE_WAIT = 5, CHASE = 6, DEVICE_TICKS = 17, DEVICE_HALF = 4, DEVICE_PULL = DEVICE_HALF, HARVEST_TICKS = 4;

    /** Divination XP per point at levels 35..99 ("Module:Chart data/guthixian cache" = cache enum 9394). */
    static final int[] XP_PER_POINT = {47, 48, 50, 51, 52, 71, 72, 73, 75, 76, 78, 79, 80, 81, 83, 104, 106, 109, 112, 115, 118, 120, 123, 125,
            128, 139, 142, 145, 149, 152, 155, 158, 161, 164, 167, 179, 184, 188, 193, 197, 202, 206, 210, 214, 217, 230, 235, 238, 241, 242, 254,
            259, 263, 266, 268, 283, 289, 294, 297, 299, 339, 350, 358, 364, 367};
    static final int XP_ENUM = 9394;

    static int xpPerPoint(int level) { return level < ENTRY_LEVEL ? 0 : XP_PER_POINT[Math.min(99, level) - ENTRY_LEVEL]; }
    static double rewardXp(int level, int points) { return (double) xpPerPoint(level) * Math.max(0, Math.min(CAP, points)); }
    /** Benefits: points / 20 minutes, at most five minutes (wiki, 16 March 2026). */
    static long boostMillis(int points) { return Math.min(5 * 60_000L, Math.max(0, Math.min(CAP, points)) * 3_000L); }
    /** Diviner's outfit: 0.5% per point (wiki "Diviner's outfit"). */
    static double outfitChance(int points) { return Math.max(0, Math.min(CAP, points)) / 200.0; }

    // ------------------------------------------------------------------ state
    static final class Visit {
        final Player player;
        int points, memories, subdued, chDouble, chImmunity, chCresDouble, chSubdueAll;
        long doubleUntil, immunityUntil, cresDoubleUntil, cresUntil, cooldownUntil;
        boolean cres, cresDoubleScores; int pausedCresDouble; Memory carrying; long settleUntil;
        Visit(Player p) { player = p; }
        boolean immune(long tick) { return tick < immunityUntil; }
    }

    final class Auto {
        final Kind kind; final WorldTile home; NPC npc; long subduedUntil, swipeAt; boolean distracted;
        Auto(Kind kind, WorldTile home) { this.kind = kind; this.home = home; }
        boolean active() { return subduedUntil == 0 && npc != null && !npc.hasFinished(); }
    }

    final Map<String, Visit> visits = new LinkedHashMap<>();
    final List<Auto> autos = new ArrayList<>();
    final List<long[]> devices = new ArrayList<>();
    final NPC[] wisps = new NPC[4];
    long tick;
    Native950BossRandom random;

    Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndGuthixianCache live() { return Native950BSysDistractions.activity(Native950DndGuthixianCache.class); }
    static String who(Player p) { return p.getUsername() == null ? "" : p.getUsername().toLowerCase(Locale.ROOT); }
    Visit visit(Player p) { return p == null ? null : visits.get(who(p)); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireObject(UNSTABLE_RIFT, "Unstable rift");
        for (int s : STATUES) Native950Dnd.requireObject(s, "Statue of Cres");
        Native950Dnd.requireObject(93472, "Tiny raw memory"); Native950Dnd.requireObject(93473, "Raw memory");
        Native950Dnd.requireObject(93480, "Large memory"); Native950Dnd.requireObject(105712, "Ancient memory");
        Native950Dnd.requireObject(RIFT_FORM, "Energy rift"); Native950Dnd.requireObject(CACHE_FORM, "Energy Rift");
        for (Memory m : Memory.values()) Native950Dnd.requireItem(m.item, m.name);
        for (Kind k : Kind.values()) { Native950Dnd.requireNpc(k.active, k.name); Native950Dnd.requireNpc(k.subdued, "Subdued " + k.name.toLowerCase(Locale.ROOT)); }
        Native950Dnd.requireNpc(WISP, "Unstable wisp");
        Native950Dnd.requireItem(ENERGY, "Unstable energy"); Native950Dnd.requireItem(UNSTABLE_MEMORY, "Unstable memory"); Native950Dnd.requireItem(DEVICE, "Unstable memory device");
        String[] outfit = {"Diviner's headwear", "Diviner's robe", "Diviner's legwear", "Diviner's handwear", "Diviner's footwear", "Diviner's headwear add-on"};
        for (int i = 0; i < OUTFIT.length; i++) Native950Dnd.requireItem(OUTFIT[i], outfit[i]);
        if (com.rs.cache.Cache.STORE == null) return;
        Native950DivinationCacheActors.verify();
        for (int[] v : HUD_VARBITS) {
            com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(v[0]);
            if (d.baseVar != v[1] || d.startBit != v[2] || d.endBit != v[3]) throw new IllegalStateException("cache varbit " + v[0] + " moved");
        }
        int[][] rifts = {{COLONY_RIFT, RIFT_FORM, CACHE_FORM}, {ELDER_RIFT, ELDER_RIFT_FORM, ELDER_CACHE_FORM}};
        for (int[] r : rifts) {
            com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(r[0]);
            if (d.configFileId != COUNTER_VARBIT || d.transforms == null || d.transforms.length <= TARGET || d.transforms[0] != r[1] || d.transforms[TARGET - 1] != r[1] || d.transforms[TARGET] != r[2])
                throw new IllegalStateException("energy rift multiloc " + r[0] + " moved");
        }
        com.rs.cache.loaders.ObjectDefinitions open = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(CACHE_FORM);
        if (open.options == null || !"Enter cache".equals(open.options[4])) throw new IllegalStateException("cache rift option moved");
        com.rs.cache.loaders.ClientScriptMap xp = com.rs.cache.loaders.ClientScriptMap.getMap(XP_ENUM);
        for (int level = ENTRY_LEVEL; level <= 99; level++)
            if (xp == null || xp.getIntValue(level) != xpPerPoint(level)) throw new IllegalStateException("cache XP enum " + XP_ENUM + " disagrees with the wiki at level " + level);
    }

    public int[] npcIds() { return new int[]{20194, 20195, 20198, 20199, 20202, 20203, WISP}; }
    public int[] objectIds() { return new int[]{UNSTABLE_RIFT, 93482, 93483, 93484, 93485, 93472, 93473, 93475, 93476, 93478, 93479, 93480, 105712, COLONY_RIFT, ELDER_RIFT}; }
    public int[] itemIds() { return new int[]{32471, 32472, 32473, 39238, ENERGY, UNSTABLE_MEMORY, DEVICE}; }

    // ------------------------------------------------------------------ the rift counter

    static int counter(Player p) { return (int) Math.max(0, Math.min(TARGET, Native950Dnd.get(p, "gc.mem"))); }
    static void setCounter(Player p, int n) {
        n = Math.max(0, Math.min(TARGET, n));
        Native950Dnd.put(p, "gc.mem", n);
        Native950DndTrackerVars.send(p, COUNTER_VARBIT, n);
    }

    /** One memory converted at a rift (the Divination hook). Pale rifts never open a cache. */
    static void converted(Player p, WorldObject rift) {
        if (p == null || rift == null || !p.isNative950() || (rift.getId() != COLONY_RIFT && rift.getId() != ELDER_RIFT)) return;
        int n = counter(p);
        if (n >= TARGET) return;
        setCounter(p, n + 1);
        // SKILLS15 divination: Transcript:Energy rift "Convert memories" - progress lines at 75/150/225 and the opening line + popup at 800.
        if (n + 1 == 75 || n + 1 == 150 || n + 1 == 225) p.sendMessage("A sound comes from the Energy Rift. Progress to rift opening: " + (n + 1) + "/" + TARGET);
        if (n + 1 == TARGET) { p.sendMessage("<col=00ff00>The nearby Energy Rift suddenly opens.</col>"); Native950GatheringPopups.centre(p, "<col=00ff00>The nearby Energy Rift suddenly opens.</col>"); }
    }

    static WorldTile returnTile(Player p, WorldObject rift) {
        for (Native950Divination.Colony c : Native950Divination.colonies())
            if (c.riftX == rift.getX() && c.riftY == rift.getY()) return c.standing();
        return new WorldTile(p);
    }

    // ------------------------------------------------------------------ objects

    static boolean isColonyRift(WorldObject o) { return o != null && (o.getId() == COLONY_RIFT || o.getId() == ELDER_RIFT); }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null) return false;
        if (isColonyRift(o)) return option == 5;
        if (!inCache(o)) return false;
        if (o.getId() == UNSTABLE_RIFT) return option == 1 || option == 2;
        for (int s : STATUES) if (o.getId() == s) return option == 1;
        return option == 1 && Memory.ofShelf(o.getId()) != null;
    }

    public boolean matches(WorldObject o, int clickedId, Player p) {
        return o != null && (o.getId() == COLONY_RIFT && clickedId == CACHE_FORM || o.getId() == ELDER_RIFT && clickedId == ELDER_CACHE_FORM);
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (isColonyRift(o)) { riftOption(p, o); return; }
        Visit v = visit(p);
        if (v == null) { p.sendMessage("Nothing interesting happens."); return; }
        if (o.getId() == UNSTABLE_RIFT) { if (option == 1) offer(p, v); else exitRequest(p, v); return; }
        for (int s : STATUES) if (o.getId() == s) { transform(p, v); return; }
        Memory m = Memory.ofShelf(o.getId());
        if (m != null) take(p, v, m);
    }

    void riftOption(Player p, WorldObject rift) {
        int n = counter(p);
        if (n < TARGET) { Native950DivinationSkills15.progress(p, n, TARGET, ENTRY_LEVEL); return; } // SKILLS15 divination: Transcript:Energy rift "Progress"
        if (p.getSkills().getLevelForXp(Skills.DIVINATION) < ENTRY_LEVEL) { p.sendMessage("You need level " + ENTRY_LEVEL + " Divination to enter a Guthixian Cache."); return; }
        enter(p, rift);
    }

    void enter(Player p, WorldObject rift) {
        WorldTile back = returnTile(p, rift);
        Native950Dnd.put(p, "gc.rx", back.getX()); Native950Dnd.put(p, "gc.ry", back.getY()); Native950Dnd.put(p, "gc.rz", back.getPlane() + 1);
        Native950Dnd.put(p, "gc.in", 1); Native950Dnd.put(p, "gc.pts", 0);
        Visit v = new Visit(p);
        v.settleUntil = tick + 5; // the move lands in the next movement phase
        visits.put(who(p), v);
        try { World.getRegion(ARRIVAL.getRegionId(), true); } catch (RuntimeException unavailable) { }
        setUp();
        WorldTile at = World.isFloorFree(ARRIVAL.getPlane(), ARRIVAL.getX(), ARRIVAL.getY()) ? ARRIVAL : Native950DndEvilTree.freeNear(ARRIVAL, 3);
        p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(at == null ? ARRIVAL : at));
        p.sendMessage("You jump into the rift and find yourself in a Guthixian Cache.");
        openHud(p);
        publish(p, v);
        broadcastCres();
    }

    // ------------------------------------------------------------------ memories

    void take(Player p, Visit v, Memory m) {
        if (v.cres) { p.sendMessage("You cannot carry a memory while you hold the Powers of Cres."); return; }
        if (v.carrying != null) { p.sendMessage("You can only carry one memory at a time."); return; }
        if (p.getEquipment().getItem(Equipment.SLOT_WEAPON) != null || p.getEquipment().getItem(Equipment.SLOT_SHIELD) != null) {
            p.sendMessage("You need both hands free to carry a memory."); return;
        }
        if (p.getSkills().getLevel(Skills.DIVINATION) < m.level) { p.sendMessage("You need level " + m.level + " Divination to take this memory."); return; }
        if (m == Memory.ANCIENT && !Native950Dnd.questDone(p, "Children of Mah")) { p.sendMessage("You need to have completed Children of Mah to take an ancient memory."); return; }
        hold(p, m.item);
        v.carrying = m;
        p.setNextAnimation(new Animation(832));
        p.sendMessage("You take a " + m.name.toLowerCase(Locale.ROOT) + ".");
    }

    static void hold(Player p, int item) {
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(item, 1));
        worn(p);
    }

    static void worn(Player p) {
        p.getEquipment().refresh(Equipment.SLOT_WEAPON);
        p.getAppearence().generateAppearenceData();
        try { Native950MeleeGear.refreshLifeBonus(p); } catch (RuntimeException headless) { }
    }

    /** Takes the jar out of the player's hands (offered, smashed, logout, Cres). */
    static boolean letGo(Player p, Visit v) {
        boolean had = false;
        Item held = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (held != null && Memory.ofItem(held.getId()) != null) { p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null); worn(p); had = true; }
        for (Memory m : Memory.values()) { int n = Native950Dnd.carried(p, m.item); if (n > 0) { p.getInventory().deleteItem(m.item, n); had = true; } }
        if (v != null) v.carrying = null;
        return had;
    }

    void offer(Player p, Visit v) {
        if (v.carrying == null) { p.sendMessage("You need to be carrying a memory to offer it to the rift."); return; }
        Memory m = v.carrying;
        letGo(p, v);
        int gained = m.points * (tick < v.doubleUntil ? 2 : 1);
        v.memories++;
        if (v.memories % 5 == 0) v.chDouble = Math.min(31, v.chDouble + 1);
        if (v.memories % 10 == 0) v.chImmunity = Math.min(15, v.chImmunity + 1);
        Native950DivinationCacheAppearance.humanAnimation(p, 21234);
        p.setNextGraphics(new Graphics(4240));
        addPoints(p, v, gained, "You offer the " + m.name.toLowerCase(Locale.ROOT) + " to the rift");
        publish(p, v);
    }

    void addPoints(Player p, Visit v, int gained, String what) {
        int before = v.points;
        v.points = Math.min(CAP, v.points + Math.max(0, gained));
        Native950Dnd.put(p, "gc.pts", v.points);
        p.sendMessage(what + " (+" + (v.points - before) + " point" + (v.points - before == 1 ? "" : "s") + ", " + v.points + " / " + CAP + ").");
        if (before < CAP && v.points >= CAP) p.sendMessage("<col=00ff00>You have the maximum of " + CAP + " points for this cache. Exit through the unstable rift to claim your reward.</col>");
    }

    void smash(Player p, Visit v) {
        if (!letGo(p, v)) return;
        p.sendMessage("An automaton knocks the memory out of your hands and the jar smashes on the floor.");
    }

    // ------------------------------------------------------------------ Cres

    void transform(Player p, Visit v) {
        if (v.cres) { endCres(p, v); p.sendMessage("You release the Powers of Cres."); return; }
        if (tick < v.cooldownUntil) { p.sendMessage("The statue's power returns in " + (int) Math.ceil((v.cooldownUntil - tick) * 0.6) + " seconds."); return; }
        if (!Native950DivinationCacheAppearance.canStart(p)) { p.sendMessage("You cannot assume the Powers of Cres in your current form."); return; }
        if (letGo(p, v)) p.sendMessage("Your memory slips from your hands as the Powers of Cres flow into you.");
        v.cres = true; v.cresUntil = tick + CRES_TICKS;
        int resumed = v.pausedCresDouble;
        if (resumed > 0) { v.cresDoubleUntil = tick + resumed; v.pausedCresDouble = 0; v.cresDoubleScores = false; }
        Native950DivinationCacheAppearance.begin(p);
        p.sendMessage("You assume the Powers of Cres. Disable automatons to subdue them.");
        script(p, CRES_SCRIPT, 1);
        publish(p, v);
        if (resumed > 0) Native950DivinationCacheTimers.resume(p, resumed);
        broadcastCres();
    }

    void endCres(Player p, Visit v) {
        if (!v.cres) return;
        // Wiki documents pausing on natural form expiry, including the resumed non-scoring quirk.
        // An early voluntary exit keeps its previous cancellation policy; human double points is unchanged.
        v.pausedCresDouble = tick >= v.cresUntil ? (int) Math.max(0, Math.min(CRES_DOUBLE_TICKS, v.cresDoubleUntil - tick)) : 0;
        v.cres = false; v.cooldownUntil = tick + COOLDOWN_TICKS; v.cresDoubleUntil = 0; v.cresDoubleScores = false;
        Native950DivinationCacheAppearance.clear(p);
        script(p, CRES_SCRIPT, 0);
        publish(p, v);
        broadcastCres();
    }

    int cresCount() { int n = 0; for (Visit v : visits.values()) if (v.cres) n++; return n; }
    void broadcastCres() { int n = cresCount(); for (Visit v : visits.values()) Native950DndTrackerVars.send(v.player, VB_CRES_COUNT, n); }

    // ------------------------------------------------------------------ automatons

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || option != 1) return false;
        if (n.getId() == WISP) return inCache(n);
        Kind k = Kind.of(n.getId());
        return k != null && n.getId() == k.active && autoOf(n) != null;
    }

    Auto autoOf(NPC n) { for (Auto a : autos) if (a.npc == n) return a; return null; }

    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        Visit v = visit(p);
        if (v == null) return;
        if (n.getId() == WISP) { p.getActionManager().setAction(new Harvest(n)); return; }
        Auto a = autoOf(n);
        if (!v.cres) { p.sendMessage("Only the Powers of Cres can subdue an automaton. Transform at a Statue of Cres."); return; }
        if (!a.active()) { p.sendMessage("That automaton is already subdued."); return; }
        if (p.getSkills().getLevel(Skills.DIVINATION) < a.kind.level) { p.sendMessage("You need level " + a.kind.level + " Divination to subdue this automaton."); return; }
        subdue(a);
        // The previous21234 is a human-only sequence; no unproven Cres attack sequence is substituted.
        count(p, v, 1);
        addPoints(p, v, a.kind.points * (v.cresDoubleScores && tick < v.cresDoubleUntil ? 2 : 1), "You subdue the " + a.kind.name.toLowerCase(Locale.ROOT));
        publish(p, v);
    }

    void count(Player p, Visit v, int subdued) {
        for (int i = 0; i < subdued; i++) {
            v.subdued++;
            if (v.subdued % 10 == 0) v.chCresDouble = Math.min(15, v.chCresDouble + 1);
            if (v.subdued % 20 == 0) v.chSubdueAll = Math.min(7, v.chSubdueAll + 1);
        }
    }

    void subdue(Auto a) {
        WorldTile at = new WorldTile(a.npc);
        Native950Dnd.despawnNpc(a.npc);
        a.npc = Native950Dnd.spawnNpc(a.kind.subdued, at, 0);
        a.subduedUntil = tick + SUBDUE_TICKS; a.distracted = false;
    }

    void reactivate(Auto a) {
        WorldTile at = a.npc == null ? a.home : new WorldTile(a.npc);
        Native950Dnd.despawnNpc(a.npc);
        a.npc = Native950Dnd.spawnNpc(a.kind.active, at, 0);
        a.npc.enableNative950Movement();
        a.subduedUntil = 0; a.swipeAt = tick + SWIPE_WAIT;
    }

    void setUp() {
        if (!autos.isEmpty()) return;
        try { World.getRegion(RIFT_TILE.getRegionId(), true); } catch (RuntimeException unavailable) { return; }
        for (Object[] row : AUTOMATONS) {
            Auto a = new Auto((Kind) row[0], new WorldTile((Integer) row[1], (Integer) row[2], 2));
            a.npc = Native950Dnd.spawnNpc(a.kind.active, a.home, 0);
            a.npc.enableNative950Movement();
            autos.add(a);
        }
        for (int i = 0; i < 4; i++) if (wisps[i] == null || wisps[i].hasFinished()) wisps[i] = Native950Dnd.spawnNpc(WISP, WISP_TILES[i], 0);
    }

    static int gap(NPC n, WorldTile t) {
        int size = Math.max(1, n.getSize()), x0 = n.getX(), y0 = n.getY(), x1 = x0 + size - 1, y1 = y0 + size - 1;
        int dx = t.getX() < x0 ? x0 - t.getX() : t.getX() > x1 ? t.getX() - x1 : 0;
        int dy = t.getY() < y0 ? y0 - t.getY() : t.getY() > y1 ? t.getY() - y1 : 0;
        return n.getPlane() == t.getPlane() ? Math.max(dx, dy) : Integer.MAX_VALUE;
    }

    long[] device(Auto a) {
        if (a == null || !a.active() || !inCache(a.npc)) return null;
        for (long[] d : devices) if (tick < d[2] && Math.max(Math.abs(a.npc.getX() - d[0]), Math.abs(a.npc.getY() - d[1])) <= DEVICE_PULL) return d;
        return null;
    }

    public void worldTick() {
        tick++;
        if (visits.isEmpty()) return;
        setUp();
        devices.removeIf(d -> tick >= d[2]);
        for (Auto a : autos) {
            if (a.npc == null || a.npc.hasFinished()) { reactivate(a); continue; }
            if (a.subduedUntil > 0) { if (tick >= a.subduedUntil) reactivate(a); continue; }
            long[] d = device(a);
            if (d != null) {
                if (!a.distracted) { a.npc.resetWalkSteps(); Native950BZemouregalVorkathMinion.route(a.npc, new WorldTile((int) d[0], (int) d[1], 2)); a.distracted = true; }
                continue;
            }
            a.distracted = false;
            Visit target = null; int best = Integer.MAX_VALUE;
            for (Visit v : visits.values()) {
                if (v.carrying == null || v.immune(tick) || !inCache(v.player)) continue;
                int g = gap(a.npc, v.player);
                if (g <= CHASE && g < best) { best = g; target = v; }
            }
            if (target != null) {
                if (tick % 2 == 0) { a.npc.resetWalkSteps(); Native950BZemouregalVorkathMinion.route(a.npc, new WorldTile(target.player)); }
            } else if (!a.npc.hasWalkSteps() && random().chance(0.1D)) {
                WorldTile to = Native950DndEvilTree.freeNear(a.home.transform(random().between(-5, 5), random().between(-5, 5), 0), 2);
                if (to != null && inCache(to)) Native950BZemouregalVorkathMinion.route(a.npc, to);
            }
        }
        swipes();
    }

    void swipes() {
        for (Visit v : new ArrayList<>(visits.values())) {
            if (v.carrying == null || v.immune(tick)) continue;
            for (Auto a : autos) {
                if (!a.active() || a.distracted || tick < a.swipeAt || gap(a.npc, v.player) > 1) continue;
                a.swipeAt = tick + SWIPE_WAIT;
                a.npc.setNextFaceEntity(v.player);
                smash(v.player, v);
                break;
            }
        }
    }

    // ------------------------------------------------------------------ abilities (1545 buttons)

    public boolean handleButton(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != HUD) return false;
        Visit v = visit(p);
        if (v == null) return true;
        switch (a.componentId()) {
            case BTN_DOUBLE:
                if (v.cres || v.chDouble <= 0 || tick < v.doubleUntil) { p.sendMessage(v.chDouble <= 0 ? "You have no double points charges." : "You cannot use that now."); break; }
                v.chDouble--; v.doubleUntil = tick + DOUBLE_TICKS; p.sendMessage("Double points: memories you offer in the next 24 seconds score twice."); break;
            case BTN_IMMUNITY:
                if (v.cres || v.chImmunity <= 0 || tick < v.immunityUntil) { p.sendMessage(v.chImmunity <= 0 ? "You have no immunity charges." : "You cannot use that now."); break; }
                v.chImmunity--; v.immunityUntil = tick + IMMUNITY_TICKS; p.sendMessage("Immunity: the automatons cannot break your memories for 12 seconds."); break;
            case BTN_CRES_DOUBLE:
                if (!v.cres || v.chCresDouble <= 0 || tick < v.cresDoubleUntil) { p.sendMessage(v.chCresDouble <= 0 ? "You have no double points charges." : "You cannot use that now."); break; }
                v.chCresDouble--; v.cresDoubleUntil = tick + CRES_DOUBLE_TICKS; v.cresDoubleScores = true; p.sendMessage("Double points: automatons you subdue in the next 12 seconds score twice."); break;
            case BTN_SUBDUE_ALL:
                if (!v.cres || v.chSubdueAll <= 0) { p.sendMessage(v.chSubdueAll <= 0 ? "You have no subdue-all charges." : "You cannot use that now."); break; }
                v.chSubdueAll--; subdueAll(p, v); break;
            default: return true;
        }
        publish(p, v);
        return true;
    }

    void subdueAll(Player p, Visit v) {
        int n = 0, points = 0, level = p.getSkills().getLevel(Skills.DIVINATION);
        for (Auto a : autos) {
            if (!a.active()) continue;
            subdue(a); n++;
            if (level >= a.kind.level) points += a.kind.points; // wiki: no points for automatons above the player's level; not doubled
        }
        count(p, v, n);
        addPoints(p, v, points, "You subdue " + n + " automaton" + (n == 1 ? "" : "s") + " at once");
    }

    // ------------------------------------------------------------------ unstable wisps and devices

    final class Harvest extends Action {
        final NPC wisp;
        Harvest(NPC wisp) { this.wisp = wisp; }
        @Override public boolean start(Player p) { if (!check(p)) return false; Native950DivinationCacheAppearance.humanAnimation(p, 21231); p.setNextFaceEntity(wisp); setActionDelay(p, HARVEST_TICKS - 1); return true; }
        @Override public boolean process(Player p) { return check(p); }
        boolean check(Player p) {
            if (visit(p) == null || wisp.hasFinished() || gap(wisp, p) > 3) return false;
            if (p.getInventory().getFreeSlots() < 1 && Native950Dnd.carried(p, ENERGY) == 0) { p.sendMessage("You need space in your backpack to harvest."); return false; }
            return true;
        }
        @Override public int processWithDelay(Player p) {
            Native950DivinationCacheAppearance.humanAnimation(p, 21231);
            Native950Dnd.give(p, ENERGY, random().between(1, 3));
            if (random().chance(1 / 3.0) && p.getInventory().getFreeSlots() > 0) Native950Dnd.give(p, UNSTABLE_MEMORY, 1);
            return HARVEST_TICKS - 1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); }
    }

    public boolean handlesItem(Player p, int id, String option) {
        if (option == null) return false;
        if (Memory.ofItem(id) != null) return "Drop".equalsIgnoreCase(option) || "Wield".equalsIgnoreCase(option);
        if (id == ENERGY || id == UNSTABLE_MEMORY) return "Weave".equalsIgnoreCase(option) || "Destroy".equalsIgnoreCase(option);
        if (id == DEVICE) return "Throw".equalsIgnoreCase(option) || "Destroy".equalsIgnoreCase(option);
        return false;
    }

    public void useInventory(Player p, int slot, int id, String option) {
        Visit v = visit(p);
        if (Memory.ofItem(id) != null) { letGo(p, v); p.sendMessage("The memory fades as you let go of it."); return; }
        Native950DivinationCacheDevices.item(this, p, slot, id, option);
    }

    void throwDevice(Player p) {
        // Compatibility for activity probes; native inventory requests carry an exact clicked slot.
        for (int slot=0;slot<28;slot++) if (p.getInventory().getItem(slot)!=null && p.getInventory().getItem(slot).getId()==DEVICE) {
            Native950DivinationCacheDevices.item(this,p,slot,DEVICE,"Throw"); return;
        }
    }

    static void clearUnstable(Player p) { for (int id : new int[]{ENERGY, UNSTABLE_MEMORY, DEVICE}) { int n = Native950Dnd.carried(p, id); if (n > 0) p.getInventory().deleteItem(id, n); } }

    // ------------------------------------------------------------------ leaving and rewards

    void exitRequest(Player p, Visit v) {
        if (v.points >= CAP || v.points == 0 && v.memories == 0 && v.subdued == 0) { exit(p, v); return; }
        Native950Dnd.talk(p, steps(menu("Leave with " + v.points + " / " + CAP + " points?", new String[]{"Yes, leave the cache.", "No, stay."},
                steps(perform(() -> { Visit now = visit(p); if (now != null && inCache(p)) exit(p, now); })), steps())));
    }

    void exit(Player p, Visit v) {
        int points = v.points;
        letGo(p, v);
        clearUnstable(p);
        v.cres = false;
        Native950DivinationCacheAppearance.clear(p);
        visits.remove(who(p));
        closeHud(p);
        for (int[] b : HUD_VARBITS) if (b[0] != COUNTER_VARBIT && b[0] != VB_CRES_COUNT) Native950DndTrackerVars.send(p, b[0], 0);
        WorldTile back = new WorldTile((int) Native950Dnd.get(p, "gc.rx", ARRIVAL.getX()), (int) Native950Dnd.get(p, "gc.ry", ARRIVAL.getY()), (int) Math.max(0, Native950Dnd.get(p, "gc.rz", 1) - 1));
        Native950Dnd.put(p, "gc.in", 0); Native950Dnd.put(p, "gc.pts", 0);
        Native950Dnd.put(p, "gc.rx", 0); Native950Dnd.put(p, "gc.ry", 0); Native950Dnd.put(p, "gc.rz", 0);
        setCounter(p, 0);
        try { World.getRegion(back.getRegionId(), true); } catch (RuntimeException unavailable) { }
        p.resetWalkSteps();
        p.setNextWorldTile(back);
        reward(p, points);
        broadcastCres();
    }

    void reward(Player p, int points) {
        int level = p.getSkills().getLevelForXp(Skills.DIVINATION);
        double xp = rewardXp(level, points);
        double got = xp > 0 ? p.getSkills().addNative950RewardXp(Skills.DIVINATION, xp) : 0;
        p.sendMessage(String.format(Locale.ROOT, "You leave the cache with %d point%s%s", points, points == 1 ? "" : "s",
                got > 0 ? String.format(Locale.ROOT, " and receive %,.0f Divination experience.", got) : "."));
        if (points <= 0) return;
        long until = Native950Dnd.now() + boostMillis(points);
        Native950Dnd.put(p, "gc.boost", until);
        p.sendMessage("The cache's benefits aid your Divination for the next " + (boostMillis(points) >= 60_000 ? boostMillis(points) / 60_000 + " minute" + (boostMillis(points) >= 120_000 ? "s" : "")
                : boostMillis(points) / 1000 + " seconds") + ".");
        if (got <= 0) return;
        List<Integer> missing = new ArrayList<>();
        for (int piece : OUTFIT) if (!Native950DndJadinko.owns(p, piece)) missing.add(piece);
        if (!missing.isEmpty() && random().chance(outfitChance(points))) {
            Collections.shuffle(missing, new java.util.Random((long) (random().between(0, Integer.MAX_VALUE - 1))));
            Native950Dnd.give(p, missing.get(0), 1);
            p.sendMessage("<col=00db00>As a reward for your dedication, the Guthixian guardians award you with a piece of the Diviner's outfit.</col>");
        }
    }

    /** The recorded post-cache benefits (for the Divination modules that own their effects). */
    static boolean boostActive(Player p) { return p != null && Native950Dnd.get(p, "gc.boost") > Native950Dnd.now(); }

    // ------------------------------------------------------------------ lifecycle

    public void playerTick(Player p) {
        Visit v = visit(p);
        if (v == null) return;
        if (!inCache(p) && tick >= v.settleUntil) {
            // left without the rift (a staff move or a lost tile): no reward, the rift stays open.
            letGo(p, v); clearUnstable(p); Native950DivinationCacheAppearance.clear(p); visits.remove(who(p)); closeHud(p);
            Native950Dnd.put(p, "gc.in", 0); Native950Dnd.put(p, "gc.pts", 0); broadcastCres(); return;
        }
        boolean dirty = false;
        if (v.cres && tick >= v.cresUntil) { endCres(p, v); p.sendMessage("The Powers of Cres fade."); }
        if (v.doubleUntil != 0 && tick >= v.doubleUntil) { v.doubleUntil = 0; dirty = true; }
        if (v.immunityUntil != 0 && tick >= v.immunityUntil) { v.immunityUntil = 0; dirty = true; }
        if (v.cresDoubleUntil != 0 && tick >= v.cresDoubleUntil) { v.cresDoubleUntil = 0; v.cresDoubleScores = false; dirty = true; }
        if (v.carrying != null) {
            Item held = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
            if (held == null || held.getId() != v.carrying.item) { letGo(p, v); p.sendMessage("The memory fades as you let go of it."); }
        } else for (Memory m : Memory.values()) if (Native950Dnd.carried(p, m.item) > 0) { letGo(p, v); break; }
        if (dirty) publish(p, v);
    }

    public void onLogin(Player p) {
        Native950DndTrackerVars.send(p, COUNTER_VARBIT, counter(p));
        if (Native950Dnd.get(p, "gc.in") == 0) return;
        if (!inCache(p)) { Native950Dnd.put(p, "gc.in", 0); Native950Dnd.put(p, "gc.pts", 0); return; }
        Visit v = new Visit(p);
        v.points = (int) Math.min(CAP, Native950Dnd.get(p, "gc.pts"));
        Native950DivinationCacheAppearance.clear(p);
        v.cooldownUntil = tick + COOLDOWN_TICKS; // wiki: "Cres cooldown will reset and will be forced to wait another 60 seconds"
        visits.put(who(p), v);
        letGo(p, v);
        openHud(p);
        publish(p, v);
        script(p, CRES_SCRIPT, 0);
        broadcastCres();
    }

    public void onLogout(Player p) {
        Visit v = visits.remove(who(p));
        if (v == null) return;
        letGo(p, v);
        Native950DivinationCacheAppearance.clear(p);
        broadcastCres();
    }

    public String teleportRefusal(Player p, WorldTile destination) {
        return visit(p) != null && !inCache(destination) ? "The only way out of a Guthixian Cache is through the unstable rift." : null;
    }

    public void worldCleared() { for (Visit v : visits.values()) Native950DivinationCacheAppearance.clear(v.player); autos.clear(); devices.clear(); visits.clear(); for (int i = 0; i < 4; i++) wisps[i] = null; }

    public String describe(Player p) {
        Visit v = visit(p);
        return "cache rift " + counter(p) + "/" + TARGET + (v == null ? "" : ", in cache " + v.points + " pts" + (v.cres ? " (Cres)" : ""));
    }

    // ------------------------------------------------------------------ HUD

    static void openHud(Player p) {
        io.netty.channel.Channel c = p.getRealChannel();
        if (c == null) return;
        c.write(Native950Packets.openSub(HUD_PARENT, HUD_SLOT, HUD, true));
        c.write(Native950Packets.hideInterface(HUD_PARENT, HUD_WRAPPER, false));
        p.getInterfaceManager().registerNativeOpen(HUD, HUD_PARENT, HUD_SLOT);
        for (int b : new int[]{BTN_DOUBLE, BTN_IMMUNITY, BTN_CRES_DOUBLE, BTN_SUBDUE_ALL}) c.write(Native950Packets.interfaceEvents(HUD, b, -1, -1, 2));
    }

    static void closeHud(Player p) {
        io.netty.channel.Channel c = p.getRealChannel();
        if (c == null) return;
        if (p.getInterfaceManager().getInterfaceParentId(HUD) == ((HUD_PARENT << 16) | HUD_SLOT)) {
            c.write(Native950Packets.closeSub(HUD_PARENT, HUD_SLOT));
            c.write(Native950Packets.hideInterface(HUD_PARENT, HUD_WRAPPER, true));
            p.getInterfaceManager().unregisterNativeOpen(HUD);
        }
    }

    static void script(Player p, int id, Object... args) {
        io.netty.channel.Channel c = p.getRealChannel();
        if (c != null) c.write(Native950Packets.runClientScript(id, args));
    }

    void publish(Player p, Visit v) {
        int[][] values = {{VB_POINTS, v.points}, {VB_DAILY, 0}, {VB_CRES, v.cres ? 1 : 0}, {VB_MEMORIES, Math.min(127, v.memories)},
                {VB_SUBDUED, Math.min(127, v.subdued)}, {VB_CH_DOUBLE, v.chDouble}, {VB_CH_IMMUNITY, v.chImmunity}, {VB_CH_CRES_DOUBLE, v.chCresDouble},
                {VB_CH_SUBDUE_ALL, v.chSubdueAll}, {VB_ON_DOUBLE, tick < v.doubleUntil ? 1 : 0}, {VB_ON_IMMUNITY, tick < v.immunityUntil ? 1 : 0},
                {VB_ON_CRES_DOUBLE, tick < v.cresDoubleUntil ? 1 : 0}, {VB_CRES_COUNT, cresCount()}};
        for (int[] kv : values) Native950DndTrackerVars.send(p, kv[0], kv[1]);
    }
}
