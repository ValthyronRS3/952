package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.ForceTalk;
import com.rs.game.Graphics;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 thieving: the Thieves' Guild training floor (RS3 wiki "Thieves' Guild", "Thieves' Guild/Training", "Hanky points",
 * "Pickpocketing trainer", "Pickpocketing volunteer", "Advanced pickpocketing trainer", "Coshing volunteer", "Practice chest",
 * "Door (Thieves' Guild, practice)", "Wall safe (Thieves' Guild)", "Mark 1", "Mark 2", "Rubber blackjack", "Blackjacks" and
 * the four NPC transcripts; fetched 4-5 Oct 2026). The capers are not native, so the fully expanded guild (map 184, the
 * copy at 4768,5792) is open to everyone: "quests that are not native stay ungated".
 *
 * <p><b>Cache</b> (tools/ThievingSkills15Probe950, all CACHE-PROVEN by name and option): Pickpocketing trainer 11281 and
 * volunteers 11282/11284/11286 ("Talk to, -, Pickpocket, Check-points"), coshing volunteers 11288/11290/11292 and the
 * advanced pickpocketing trainer 11296 ("Talk to, -, Loot, Lure, Knock-out"); the wiki pins name their varbit-9022 multiloc
 * parents (11283.., 11297), so the concrete forms are placed here. Mark 2 dummies 52317 ("Pickpocket") and the Mark 1
 * 52316 ("Attack, -, Pickpocket"); wall safes 52306 ("Crack"); the six per-player practice chests 135674-135676 (varbits
 * 60458-60460, forms 52297 "Search" at 0 and 7, 52296 "Pick lock" at 1-6) and 135677-135679 (60461-60463, 52300/52299);
 * the six cell doors 135667-135669 (24572/30610/34041) and 135670-135672 (45270/47734/55961), forms 52303 at 0 and 8,
 * 52302 at 1-7, both "Open". Hanky points are currency-pouch row 2254 "Thieving Guild - Hanky Points", varbit 9047, max 84.
 *
 * <p><b>Wiki numbers</b>: hanky cap "4 x (10 + floor(thieving_level/9))" per week, blue = 1 point, red = 4; the experience
 * table of "Hanky points"; the weekly reset "on Wednesdays at 00:00 UTC"; volunteer XP "0.1 x floor(level/50 x (2000 -
 * floor((level-8)*1000/91))/3)" (chart low 120 / high 240, 1 life point, "Spotted you." / "No, no, not like that."); coshing
 * "x 2.7" (chart 80/240, level 40, "4.8 seconds" stun, 1 life point, up to 3 loots, 4 points); wall safes 75 XP, 1 point,
 * chart 8/160 (16/192 with a stethoscope), rubber spikes "deals no damage"; practice chests level 15/35, 60/240 XP, 1/4
 * points, "Chests respawn in 45 seconds"; cell doors level 15/35, 210/280 XP, charts 150/220 (lockpick 100/180 - "Due to a
 * bug, using a lockpick on the northern doors actually reduces the success chance") and 100/190, "Doors now reset
 * instantly", "No experience is received if the players open the cell from the inside"; Mark 2 level 1, 8 XP, chart
 * 121/1997, "above level 8 ... unable"; Mark 1 chart 51/5049, "above level 5".
 *
 * <p><b>Progress model</b> (the Feb 2026 "work like they do in Heists" chests): a transform parent with N "Pick lock"/picking
 * forms between a rest form at 0 and the open form at N+1 holds N picks: fresh = 1, each successful pick +1, N+1 = open
 * (chest "Search", door unlocked), 0 = a looted chest waiting to respawn. The varbits default to 0, so they are published
 * (fresh = 1) when the player enters the guild region. XP comes "in chunks with each successful progression" (total / N per
 * pick; APPROX: a failed pick pays total/40 as the overworld chests do).
 *
 * <p><b>APPROX (wiki silent)</b>, each marked in code: the chest per-pick chance (the overworld chest curve), the stun
 * length of a failed trainer pickpocket and of the rubber spikes (the standard 5 ticks), the lure window, the unconscious
 * window, the one-loot-per-click cadence, the safe cadence (the Rogues' Den 6/2 ticks), the dummy and safe wording, the
 * pickpocketing trainer's tile (his map-183 pin shifted into map 184 with the Mark 2 dummies). LIMIT: no coshing/knocked-out
 * NPC sequence is bound in the cache (the target does not visibly fall), and hanky messages are chat lines, not boxes.
 */
final class Native950ThievingSkills15Guild {
    private Native950ThievingSkills15Guild() { }

    static IntUnaryOperator rolls = b -> ThreadLocalRandom.current().nextInt(b);
    static LongSupplier clock = System::currentTimeMillis;

    // ------------------------------------------------------------------ cache identities
    static final int TRAINER = 11281, ADVANCED = 11296;
    static final int[] VOLUNTEERS = {11282, 11284, 11286}, COSHING = {11288, 11290, 11292};
    static final int MARK1 = 52316, MARK2 = 52317, WALL_SAFE = 52306;
    static final int[] NORTH_CHESTS = {135674, 135675, 135676}, SOUTH_CHESTS = {135677, 135678, 135679};
    static final int[] NORTH_DOORS = {135667, 135668, 135669}, SOUTH_DOORS = {135670, 135671, 135672};
    static final int[] CHEST_VARBITS = {60458, 60459, 60460, 60461, 60462, 60463}, DOOR_VARBITS = {24572, 30610, 34041, 45270, 47734, 55961};
    static final int CHEST_CLOSED_N = 52296, CHEST_OPEN_N = 52297, CHEST_CLOSED_S = 52299, CHEST_OPEN_S = 52300, DOOR_REST = 52303, DOOR_PICKING = 52302;
    static final int RUBBER_BLACKJACK = 18644, RUBBER_CHICKEN = 4566, STETHOSCOPE = 5560, MASTER_STETHOSCOPE = 42618;
    /** Currency-pouch row 2254 "Thieving Guild - Hanky Points" (DB table 66): its balance varbit. */
    static final int VB_HANKY = 9047, POUCH_ROW = 2254, POUCH_MAX = 84;
    /** The fully expanded guild's map square (4768,5792). */
    static final int REGION = 19034;
    /** The wiki NPC map pins (map 184); the pickpocketing trainer's pin is on map 183 (4636,5793), the earlier copy of the
     *  same hall 128 tiles west (the Mark 2 pins of both maps differ by exactly 128). */
    static final int[][] NPC_PINS = {{TRAINER, 4764, 5793}, {11282, 4762, 5796}, {11284, 4764, 5796}, {11286, 4766, 5796},
            {11288, 4757, 5791}, {11290, 4759, 5790}, {11292, 4761, 5789}, {ADVANCED, 4758, 5787}};
    static final int[][] SAFE_TILES = {{4769, 5801}, {4772, 5801}, {4774, 5796}, {4774, 5799}};
    static final int[][] MARK2_TILES = {{4761, 5792}, {4761, 5794}, {4766, 5793}, {4767, 5792}};
    static final int[] MARK1_TILE = {4763, 5775};
    /** Chest and door parents by column x (4776/4778/4780): north chests y 5790 behind doors y 5789, south chests y 5785 behind doors y 5786. */
    static final int[] COLUMNS = {4776, 4778, 4780};

    // ------------------------------------------------------------------ wiki numbers
    static final int CHEST_PICKS = 6, DOOR_PICKS = 7;
    static final int NORTH_LEVEL = 15, SOUTH_LEVEL = 35;
    static final double NORTH_CHEST_XP = 60, SOUTH_CHEST_XP = 240, NORTH_DOOR_XP = 210, SOUTH_DOOR_XP = 280;
    static final int NORTH_POINTS = 1, SOUTH_POINTS = 4;
    static final int CHEST_RESPAWN_TICKS = 75; // "Chests respawn in 45 seconds"
    static final double SAFE_XP = 75;
    static final int COSH_LEVEL = 40, COSH_STUN_TICKS = 8; // "4.8 seconds"
    static final int STUN_TICKS = 5; // APPROX: wiki "Thieving" #Stunning "stunned for 5 ticks" (the trainer/safe pages publish no length)
    static final int LURE_TICKS = 15, UNCONSCIOUS_TICKS = 8; // APPROX (wiki silent): 9 s to cosh a lured target; 4.8 s (the cosh stun length) for "up to 3" two-tick loots
    static final int SAFE_ATTEMPT_TICKS = 6, SAFE_RETRY_TICKS = 2; // APPROX: the Rogues' Den wall safe cadence
    static final int DUMMY_XP = 8;

    /** Wiki "Pickpocketing volunteer": xp = 0.1 x floor(level/50 x (2000 - floor((level-8)*1000/91))/3), in tenths. */
    static int volunteerXpTenths(int level) {
        long f = Math.floorDiv((level - 8) * 1000L, 91L);
        return (int) ((2000L - f) * level / 150L);
    }
    /** Wiki "Coshing volunteer": the same expression "x 2.7", in tenths. */
    static int coshXpTenths(int level) {
        long f = Math.floorDiv((level - 8) * 1000L, 91L);
        return (int) ((2000L - f) * level * 9L / 500L);
    }

    // ------------------------------------------------------------------ hanky points (tag 390, published to varbit 9047)
    private static final Map<Integer, int[]> HANKY = new LinkedHashMap<>();
    static {
        for (String[] r : Native950ThievingAssets.rows("thieving-guild-hanky-950.tsv"))
            HANKY.put(Integer.parseInt(r[0]), new int[]{Integer.parseInt(r[1]), Integer.parseInt(r[2])});
    }
    /** "4 x (10 + floor(thieving_level/9))"; the pouch row caps the balance at 84 (level 99), so 99 is the highest level used. */
    static int maxPoints(int level) { return 4 * (10 + Math.min(99, Math.max(1, level)) / 9); }
    /** "Experience received" for turning in the week's maximum at this level; levels 1-8 extend the level-9 row's rate (APPROX). */
    static int weeklyXp(int level) {
        int[] row = HANKY.get(Math.min(99, Math.max(9, level)));
        if (level >= 9) return row[1];
        return row[1] * maxPoints(level) / row[0];
    }
    /** Experience for {@code points} points at {@code level}, in tenths (proportional share of the week's reward). */
    static int claimXpTenths(int points, int level) {
        return (int) Math.round(10.0 * weeklyXp(level) * points / maxPoints(level));
    }
    /** The hanky level: the unboosted Thieving level (APPROX: a boost should not raise a weekly cap). */
    static int hankyLevel(Player p) { return p.getSkills().getLevelForXp(Skills.THIEVING); }
    /** "resets on Wednesdays at 00:00 UTC": weeks counted from Wednesday 7 January 1970. */
    static int week() { return (int) Math.floorDiv(Math.floorDiv(clock.getAsLong(), 86_400_000L) + 1, 7); }
    static int weekOf(long millis) { return (int) Math.floorDiv(Math.floorDiv(millis, 86_400_000L) + 1, 7); }

    static int points(Player p) { return Native950ThievingSkills15State.read(p).hanky; }
    /** Points the player may still turn in this week. */
    static int claimable(Player p, Native950ThievingSkills15State.State s) {
        int redeemed = s.redeemedWeek == week() ? s.redeemed : 0;
        return Math.max(0, maxPoints(hankyLevel(p)) - redeemed);
    }
    static void publishPoints(Player p, int points) { Native950ArcVars.varbit(p, VB_HANKY, Math.max(0, Math.min(POUCH_MAX, points))); }

    /** A blue (1) or red (4) handkerchief: "You gain a hanky point." up to the level's cap, else the red cap line. */
    static void hanky(Player p, int points) {
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        if (s.foreign) return;
        int max = maxPoints(hankyLevel(p));
        if (s.hanky >= max) { p.sendMessage("<col=FA8072>You have reached the maximum number of hanky points allowed at your level.</col>"); return; }
        s.hanky = Math.min(max, s.hanky + points);
        Native950ThievingSkills15State.write(p, s);
        publishPoints(p, s.hanky);
        p.sendMessage(points == 1 ? "You gain a hanky point." : "You gain " + points + " hanky points.");
    }

    // ------------------------------------------------------------------ verification
    private static Object verified;
    static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || verified == Cache.STORE) return;
        npc(TRAINER, "Pickpocketing trainer", "Pickpocket", "Check-points");
        for (int id : VOLUNTEERS) npc(id, "Pickpocketing volunteer", "Pickpocket", "Check-points");
        for (int id : COSHING) npc(id, "Coshing volunteer", "Loot", "Lure", "Knock-out");
        npc(ADVANCED, "Advanced pickpocketing trainer", "Loot", "Lure", "Knock-out");
        object(MARK2, "Mark 2", 0, "Pickpocket"); object(MARK1, "Mark 1", 2, "Pickpocket"); object(WALL_SAFE, "Wall safe", 0, "Crack");
        object(CHEST_CLOSED_N, "Practice chest", 0, "Pick lock"); object(CHEST_OPEN_N, "Practice chest", 0, "Search");
        object(CHEST_CLOSED_S, "Practice chest", 0, "Pick lock"); object(CHEST_OPEN_S, "Practice chest", 0, "Search");
        object(DOOR_REST, "Door", 0, "Open"); object(DOOR_PICKING, "Door", 0, "Open");
        for (int i = 0; i < 3; i++) {
            parent(NORTH_CHESTS[i], CHEST_VARBITS[i], CHEST_PICKS + 2, CHEST_OPEN_N, CHEST_CLOSED_N);
            parent(SOUTH_CHESTS[i], CHEST_VARBITS[3 + i], CHEST_PICKS + 2, CHEST_OPEN_S, CHEST_CLOSED_S);
            parent(NORTH_DOORS[i], DOOR_VARBITS[i], DOOR_PICKS + 2, DOOR_REST, DOOR_PICKING);
            parent(SOUTH_DOORS[i], DOOR_VARBITS[3 + i], DOOR_PICKS + 2, DOOR_REST, DOOR_PICKING);
        }
        verifyItem(RUBBER_BLACKJACK, "Rubber blackjack"); verifyItem(RUBBER_CHICKEN, "Rubber chicken"); verifyItem(STETHOSCOPE, "Stethoscope"); verifyItem(MASTER_STETHOSCOPE, "Master thief's stethoscope");
        com.rs.cache.loaders.VarBitDefinitions hanky = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(VB_HANKY);
        if (hanky == null || hanky.endBit - hanky.startBit + 1 < 7) throw new IllegalStateException("Changed hanky points varbit " + VB_HANKY);
        verified = Cache.STORE;
    }
    private static void npc(int id, String name, String... options) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null || !name.equals(d.name) || d.menuOptions == null) throw new IllegalStateException("Changed Thieves' Guild NPC " + id);
        for (String op : options) { boolean found = false; for (String o : d.menuOptions) if (op.equals(o)) found = true;
            if (!found) throw new IllegalStateException("Changed Thieves' Guild NPC option " + id + " " + op); }
    }
    private static void object(int id, String name, int slot, String option) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || !name.equals(d.name) || d.options == null || d.options.length <= slot || !option.equals(d.options[slot]))
            throw new IllegalStateException("Changed Thieves' Guild object " + id);
    }
    private static void parent(int id, int varbit, int forms, int rest, int working) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || d.configFileId != varbit || d.transforms == null || d.transforms.length != forms) throw new IllegalStateException("Changed Thieves' Guild multiloc " + id);
        for (int i = 0; i < forms; i++) if (d.transforms[i] != (i == 0 || i == forms - 1 ? rest : working)) throw new IllegalStateException("Changed Thieves' Guild multiloc form " + id + "[" + i + "]");
    }
    private static void verifyItem(int id, String name) {
        com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);
        if (d == null || !name.equals(d.name)) throw new IllegalStateException("Changed Thieves' Guild item " + id);
    }

    // ------------------------------------------------------------------ module plumbing: ids, population, music
    static int[] npcIds() { int[] out = new int[NPC_PINS.length]; for (int i = 0; i < out.length; i++) out[i] = NPC_PINS[i][0]; return out; }
    static int[] objectIds() {
        List<Integer> ids = new ArrayList<>();
        ids.add(MARK1); ids.add(MARK2); ids.add(WALL_SAFE);
        for (int[] group : new int[][]{NORTH_CHESTS, SOUTH_CHESTS, NORTH_DOORS, SOUTH_DOORS}) for (int id : group) ids.add(id);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    private static final Map<Integer, List<NPC>> PLACED = new java.util.HashMap<>();
    static synchronized int populate(int region) {
        if (region != REGION || PLACED.containsKey(region)) return 0;
        List<NPC> placed = new ArrayList<>();
        for (int[] pin : NPC_PINS) {
            try {
                NPC n = NPC.createNative950Diagnostic(pin[0], new WorldTile(pin[1], pin[2], 0));
                Native950World.getInstance().addAuthoredNpc(n, null, 0);
                placed.add(n);
            } catch (RuntimeException refused) { /* the slot stays empty; the next populate does not retry (the region is marked) */ }
        }
        PLACED.put(region, placed);
        return placed.size();
    }
    static boolean authoredRow(int id, int x, int y, int plane) {
        if (plane != 0) return false;
        for (int[] pin : NPC_PINS) if (pin[0] == id && pin[1] == x && pin[2] == y) return true;
        return false;
    }
    static synchronized void worldCleared() { PLACED.clear(); LURED.clear(); KNOCKED.clear(); }

    /** Regional music the cache does not name (wiki music pages): "Tomb Raider" "unlocks during Pyramid Plunder" (the
     *  pyramid's rooms 7749 and its lobby 7750); the guild's four copies play the stage's track - "Thieves' Guild I" "in the
     *  Thieves' Guild first chamber" (4664,5902), "II" "after completing ... Buyers and Cellars" (4768,5918), "III" after Lost
     *  Her Marbles (4640,5792) and "IV" "after completing the fourth and final caper" (4768,5792). */
    static String areaMusic(int region) {
        switch (region) {
            case 7749: case 7750: return "Tomb Raider";
            case 18524: return "Thieves' Guild I";
            case 19036: return "Thieves' Guild II";
            case 18522: return "Thieves' Guild III";
            case REGION: return "Thieves' Guild IV";
            default: return null;
        }
    }

    // ------------------------------------------------------------------ per-player progress (session) and its publication
    private static final String KEY = "native950.thieving.guild";
    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> progress(Player p) {
        Object existing = p.getTemporaryAttributtes().get(KEY);
        if (existing instanceof Map) return (Map<Integer, Integer>) existing;
        Map<Integer, Integer> fresh = new LinkedHashMap<>();
        p.getTemporaryAttributtes().put(KEY, fresh);
        return fresh;
    }
    static int chestIndex(int parent) { for (int i = 0; i < 3; i++) { if (NORTH_CHESTS[i] == parent) return i; if (SOUTH_CHESTS[i] == parent) return 3 + i; } return -1; }
    static int doorIndex(int parent) { for (int i = 0; i < 3; i++) { if (NORTH_DOORS[i] == parent) return i; if (SOUTH_DOORS[i] == parent) return 3 + i; } return -1; }
    static boolean south(int index) { return index >= 3; }
    /** 1 = fresh/locked, 2..N = picks done + 1, N+1 = open; chests: 0 = looted and respawning. */
    static int value(Player p, int parent) { Integer v = progress(p).get(parent); return v == null ? 1 : v; }
    static void set(Player p, int parent, int value) {
        progress(p).put(parent, value);
        int c = chestIndex(parent), d = doorIndex(parent);
        Native950ArcVars.varbit(p, c >= 0 ? CHEST_VARBITS[c] : DOOR_VARBITS[d], value);
    }
    /** Entering the guild: every practice chest and door is shown in this player's own state (the varbits default to 0). */
    static void publishAll(Player p) {
        for (int i = 0; i < 3; i++) for (int parent : new int[]{NORTH_CHESTS[i], SOUTH_CHESTS[i], NORTH_DOORS[i], SOUTH_DOORS[i]}) set(p, parent, value(p, parent));
    }
    static boolean inGuild(WorldTile t) { return t != null && t.getRegionId() == REGION; }
    static void moved(Player p, int fromX, int fromY, int fromPlane) {
        if (inGuild(p) && new WorldTile(fromX, fromY, fromPlane).getRegionId() != REGION) publishAll(p);
    }
    static void onLogin(Player p) {
        publishPoints(p, points(p));
        if (inGuild(p)) publishAll(p);
    }

    // ------------------------------------------------------------------ objects
    static boolean ours(WorldObject o) {
        if (o == null || o.getPlane() != 0) return false;
        int id = o.getId();
        if (id == MARK1) return o.getX() == MARK1_TILE[0] && o.getY() == MARK1_TILE[1];
        if (id == MARK2) { for (int[] t : MARK2_TILES) if (t[0] == o.getX() && t[1] == o.getY()) return true; return false; }
        if (id == WALL_SAFE) { for (int[] t : SAFE_TILES) if (t[0] == o.getX() && t[1] == o.getY()) return true; return false; }
        return (chestIndex(id) >= 0 || doorIndex(id) >= 0) && inGuild(o);
    }
    /** The form this player sees for a multiloc parent (the plain definition for Mark/safe). */
    static ObjectDefinitions form(Player p, WorldObject o) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
        if (d == null || d.transforms == null) return d;
        int v = value(p, o.getId());
        if (v < 0 || v >= d.transforms.length || d.transforms[v] < 0) return null;
        return ObjectDefinitions.getObjectDefinitions(d.transforms[v]);
    }
    static boolean matches(WorldObject o, int clickedId, Player p) {
        if (p == null || !ours(o)) return false;
        ObjectDefinitions f = form(p, o);
        return f != null && (f.id == clickedId || o.getId() == clickedId);
    }
    static String option(Player p, WorldObject o, int option) {
        ObjectDefinitions f = form(p, o);
        if (f == null || f.options == null || option < 1 || option > f.options.length) return null;
        return f.options[option - 1];
    }
    static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || !ours(o)) return false;
        String op = option(p, o, option);
        if (op == null || "Examine".equalsIgnoreCase(op)) return false;
        return !"Attack".equalsIgnoreCase(op); // the Mark 1's Attack belongs to combat
    }
    /** Doors: the side the player is on, else the nearest side (the door tile and the tile its wall faces). */
    static WorldTile approach(Player p, WorldObject o, int option) {
        if (o == null || doorIndex(o.getId()) < 0 || !ours(o)) return null;
        return Native950QuestDoors.approach(p, new WorldTile(o), outside(o));
    }
    /** A type-0 wall faces west/north/east/south for rotation 0/1/2/3: the cell doors face the central corridor. */
    static WorldTile outside(WorldObject o) {
        int r = o.getRotation() & 3;
        return new WorldTile(o.getX() + (r == 0 ? -1 : r == 2 ? 1 : 0), o.getY() + (r == 1 ? 1 : r == 3 ? -1 : 0), o.getPlane());
    }
    /** A multiloc parent carries no shape of its own: reach is measured against the drawn form. */
    static boolean inReach(Player p, WorldObject o) {
        ObjectDefinitions f = form(p, o);
        if (f == null || p.getPlane() != o.getPlane() || p.hasWalkSteps()) return false;
        // A wall decoration (types 4-8: the recessed wall safes) is worked from the tile it hangs in or the one beside it; the
        // route finder's object strategy has no stop tile for a decoration, so the engine's rock reach test cannot admit it.
        if (o.getType() >= 4 && o.getType() <= 8) return Math.abs(p.getX() - o.getX()) <= 1 && Math.abs(p.getY() - o.getY()) <= 1;
        return Native950Mining.inReach(p, new WorldObject(f.id, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
    }

    static void useObject(Player p, WorldObject o, int option) {
        String op = option(p, o, option);
        if (op == null) return;
        int id = o.getId();
        if (id == MARK1 || id == MARK2) { p.getActionManager().setAction(new DummyAction(o, id == MARK1)); return; }
        if (id == WALL_SAFE) { p.getActionManager().setAction(new SafeAction(o)); return; }
        int c = chestIndex(id);
        if (c >= 0) { chest(p, o, c, op); return; }
        int d = doorIndex(id);
        if (d >= 0) door(p, o, d);
    }

    // ------------------------------------------------------------------ Mark 1 / Mark 2 pickpocketing dummies
    /** Wiki "Mark 2": level 1, 8 XP, no stun or damage, chart 121/1997, "Players with above level 8 Thieving are unable to
     *  pickpocket the dummy" (Mark 1: chart 51/5049, above level 5). */
    static final class DummyAction extends Action {
        private final WorldObject object; private final boolean mark1; private WorldTile origin; private Object controller; private boolean resolved;
        DummyAction(WorldObject object, boolean mark1) { this.object = object; this.mark1 = mark1; }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p)) return false;
            p.setNextFaceWorldTile(object); p.setNextAnimation(new Animation(24887)); // the pickpocket sequence (CACHE-PROVEN frame sounds)
            setActionDelay(p, 2);
            return true;
        }
        @Override public boolean process(Player p) {
            if (resolved || !Native950ThievingHunterAssets.ready(p, origin, controller) || Native950Thieving.underCombat(p) || !ours(object)
                    || !Native950Woodcutting.current(object) || !inReach(p, object)) return false;
            int level = p.getSkills().getLevel(Skills.THIEVING);
            if (level > (mark1 ? 5 : 8)) { p.sendMessage("You're far too skilled to learn anything from this dummy."); return false; } // APPROX wording
            return true;
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int level = p.getSkills().getLevel(Skills.THIEVING);
            int chance = mark1 ? Native950ThievingChance.statRandomBasisPoints(level, 51, 5049) : Native950ThievingChance.statRandomBasisPoints(level, 121, 1997);
            if (rolls.applyAsInt(10000) >= chance) { resolved = true; p.sendMessage("You fail to pick the dummy's pocket."); return -1; } // APPROX wording; "stun = 0, damage = 0"
            Native950Thieving.addXp(p, DUMMY_XP);
            p.sendMessage("You pick the dummy's pocket."); // APPROX wording
            if (!process(p)) { resolved = true; return -1; }
            p.setNextAnimation(new Animation(24887));
            return 2; // auto-pickpocketing cadence (wiki "Thieving" #Auto-pickpocketing: every 3 ticks)
        }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); setActionDelay(p, 3); }
    }

    // ------------------------------------------------------------------ wall safes
    static boolean stethoscope(Player p) {
        return p.getInventory().containsItem(STETHOSCOPE, 1) || p.getInventory().containsItem(MASTER_STETHOSCOPE, 1) || Native950Toolbelt.has(p, MASTER_STETHOSCOPE);
    }
    /** Wiki "Wall safe (Thieves' Guild)": level 1, 75 XP, one hanky point, chart 8/160 (16/192 with a stethoscope), "Failing to
     *  crack the safe deals no damage because the floor trap consists of rubber spikes" (the Training page: "temporarily stunned"). */
    static final class SafeAction extends Action {
        private final WorldObject object; private WorldTile origin; private Object controller; private boolean resolved;
        SafeAction(WorldObject object) { this.object = object; }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p)) return false;
            face(p); p.sendMessage("You attempt to crack the safe."); // the Rogues' Den wording
            setActionDelay(p, SAFE_ATTEMPT_TICKS - 1);
            return true;
        }
        private void face(Player p) { p.setNextFaceWorldTile(object); p.setNextAnimation(new Animation(881)); } // INFERRED reach sequence (the Rogues' Den safes use it)
        @Override public boolean process(Player p) {
            return !resolved && Native950ThievingHunterAssets.ready(p, origin, controller) && !Native950Thieving.underCombat(p) && ours(object)
                    && Native950Woodcutting.current(object) && inReach(p, object);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            boolean steth = stethoscope(p);
            int chance = Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.THIEVING), steth ? 16 : 8, steth ? 192 : 160, Native950ThievingBoosts.globalBonus(p));
            if (rolls.applyAsInt(10000) >= chance) {
                resolved = true;
                p.sendMessage("Rubber spikes spring from the floor and stun you."); // APPROX wording
                stun(p, STUN_TICKS);
                return -1;
            }
            Native950Thieving.addXp(p, SAFE_XP);
            p.sendMessage("You crack the safe open and find a blue handkerchief inside."); // APPROX wording
            hanky(p, 1);
            if (!process(p)) return -1;
            face(p);
            return SAFE_ATTEMPT_TICKS - 1;
        }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); setActionDelay(p, 3); }
    }

    /** The thieving stun presentation: sequence 424 and spot animation 80 (as a caught pickpocket), locked for {@code ticks}. */
    static void stun(Player p, int ticks) {
        p.setNextAnimation(new Animation(424));
        p.setNextGraphics(new Graphics(Native950Thieving.STUN_GRAPHIC, 5, 60));
        p.lock(ticks);
    }
    /** Wiki life points to engine hit points (ten per hit point); a remainder rounds up with probability remainder/10. */
    static void damageLifePoints(Player p, NPC from, int lifePoints) {
        int whole = lifePoints / 10, remainder = lifePoints % 10;
        int damage = remainder > 0 && rolls.applyAsInt(10) < remainder ? whole + 1 : whole;
        damage = Math.min(damage, Math.max(0, p.getHitpoints() - 1));
        if (damage <= 0) return;
        p.setHitpoints(p.getHitpoints() - damage);
        p.getNextHits().add(new Hit(from == null ? p : from, damage, Hit.HitLook.MELEE_DAMAGE, 0));
        p.addHitBars(); p.refreshHitPoints();
    }

    // ------------------------------------------------------------------ practice chests
    static void chest(Player p, WorldObject o, int index, String op) {
        int v = value(p, o.getId());
        if ("Search".equalsIgnoreCase(op)) {
            if (v == 0) { p.sendMessage("The chest is empty."); return; } // APPROX wording (looted, respawning)
            if (v != CHEST_PICKS + 1) return;
            // wiki "Thieves' Guild/Training": "There is a single red handkerchief inside." (south); the blue line mirrors it (APPROX)
            p.setNextFaceWorldTile(o); p.setNextAnimation(new Animation(881));
            p.sendMessage(south(index) ? "There is a single red handkerchief inside." : "There is a single blue handkerchief inside.");
            hanky(p, south(index) ? SOUTH_POINTS : NORTH_POINTS);
            set(p, o.getId(), 0);
            final int parent = o.getId();
            WorldTasksManager.schedule(new WorldTask() { @Override public void run() {
                if (p.hasFinished() || !p.isActive()) return;
                if (value(p, parent) == 0) set(p, parent, 1);
            } }, CHEST_RESPAWN_TICKS);
            return;
        }
        if (v < 1 || v > CHEST_PICKS) return;
        p.getActionManager().setAction(new PickAction(o, index, true));
    }

    static void door(Player p, WorldObject o, int index) {
        WorldTile inside = new WorldTile(o), outside = outside(o);
        if (p.matches(inside)) { // "No experience is received if the players open the cell from the inside"; "Doors immediately re-lock upon exiting"
            p.useStairs(-1, outside, 0, 1);
            set(p, o.getId(), 1);
            return;
        }
        if (!p.matches(outside)) return;
        int v = value(p, o.getId());
        if (v == DOOR_PICKS + 1) { // unlocked: walk in, and the door locks behind ("Doors now reset instantly")
            p.useStairs(-1, inside, 0, 1);
            set(p, o.getId(), 1);
            return;
        }
        if (v < 1 || v > DOOR_PICKS) return;
        p.getActionManager().setAction(new PickAction(o, index, false));
    }

    /** One lock-picking run on a chest (6 picks) or a cell door (7 picks): one roll every three ticks, XP in chunks. */
    static final class PickAction extends Action {
        private final WorldObject object; private final int index; private final boolean chest; private WorldTile origin; private Object controller; private boolean resolved;
        PickAction(WorldObject object, int index, boolean chest) { this.object = object; this.index = index; this.chest = chest; }
        int level() { return south(index) ? SOUTH_LEVEL : NORTH_LEVEL; }
        int picks() { return chest ? CHEST_PICKS : DOOR_PICKS; }
        double total() { return chest ? (south(index) ? SOUTH_CHEST_XP : NORTH_CHEST_XP) : (south(index) ? SOUTH_DOOR_XP : NORTH_DOOR_XP); }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p)) return false;
            p.setNextFaceWorldTile(object); p.setNextAnimation(new Animation(881)); // INFERRED reach sequence (the overworld chests and doors use it)
            p.sendMessage("You attempt to pick the lock.");
            setActionDelay(p, 2);
            return true;
        }
        @Override public boolean process(Player p) {
            if (resolved || !Native950ThievingHunterAssets.ready(p, origin, controller) || Native950Thieving.underCombat(p) || !ours(object)
                    || !Native950Woodcutting.current(object) || (chest ? !inReach(p, object) : !p.matches(outside(object)))) return false;
            int v = value(p, object.getId());
            if (v < 1 || v > picks()) return false;
            if (p.getSkills().getLevel(Skills.THIEVING) < level()) { p.sendMessage("You need a Thieving level of " + level() + " to pick this lock."); return false; } // APPROX wording
            return true;
        }
        int chance(Player p) {
            int level = p.getSkills().getLevel(Skills.THIEVING);
            double bonus = Native950Thieving.equipmentBonus(p, false);
            if (!chest) { // wiki "Door (Thieves' Guild, practice)" charts; the published lockpick effect on the northern doors is kept
                boolean lockpick = Native950ThievingChests.lockpickBonus(p) > 0;
                return south(index) ? Native950ThievingChance.statRandomBasisPoints(level, 100, 190, bonus)
                        : lockpick ? Native950ThievingChance.statRandomBasisPoints(level, 100, 180, bonus) : Native950ThievingChance.statRandomBasisPoints(level, 150, 220, bonus);
            }
            // APPROX (wiki silent on the chests' chart): the overworld chest curve with the lockpick bonus
            return Native950ThievingChance.basisPoints(level, level(), 0, 0.0, Integer.MAX_VALUE, Native950ThievingChests.lockpickBonus(p) + bonus);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            if (rolls.applyAsInt(10000) >= chance(p)) {
                Native950Thieving.addXp(p, Math.floor(total() / 40.0 * 10.0) / 10.0); // APPROX: the overworld chests' x/40 on a failed roll
                p.sendMessage("You fail to pick the lock, but learn a little from the attempt.");
                p.setNextAnimation(new Animation(881));
                return 2;
            }
            int next = value(p, object.getId()) + 1;
            set(p, object.getId(), next);
            Native950Thieving.addXp(p, total() / picks());
            int done = next - 1;
            if (done < picks()) {
                p.getNextHitBars().add(com.rs.game.hitbar.impl.MiningHitBar.progress(done * 100 / picks())); // the blue progress gauge (49) the overworld chests show
                p.setNextAnimation(new Animation(881));
                return 2;
            }
            resolved = true;
            p.getNextHitBars().add(com.rs.game.hitbar.impl.MiningHitBar.removeProgress());
            p.addTimesStolen();
            p.sendMessage(chest ? "You pick the last of the chest's locks and it swings open." : "You pick the lock and unlock the door."); // APPROX wording
            return -1;
        }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); setActionDelay(p, 3); }
    }

    // ------------------------------------------------------------------ NPCs
    static boolean isVolunteer(int id) { if (id == TRAINER) return true; for (int v : VOLUNTEERS) if (v == id) return true; return false; }
    static boolean isCosher(int id) { if (id == ADVANCED) return true; for (int v : COSHING) if (v == id) return true; return false; }
    static boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        String op = n.getNative950MenuOption(option);
        if (op == null) return false;
        if (isVolunteer(n.getId())) return "Talk to".equalsIgnoreCase(op) || "Pickpocket".equalsIgnoreCase(op) || "Check-points".equalsIgnoreCase(op);
        if (isCosher(n.getId())) return "Talk to".equalsIgnoreCase(op) || "Loot".equalsIgnoreCase(op) || "Lure".equalsIgnoreCase(op) || "Knock-out".equalsIgnoreCase(op);
        return false;
    }
    static void interactNpc(Player p, NPC n, int option) {
        String op = n.getNative950MenuOption(option);
        if (op == null) return;
        if ("Talk to".equalsIgnoreCase(op)) { talk(p, n); return; }
        if ("Check-points".equalsIgnoreCase(op)) { checkPoints(p, n); return; }
        if ("Pickpocket".equalsIgnoreCase(op)) { p.getActionManager().setAction(new VolunteerAction(n)); return; }
        if ("Lure".equalsIgnoreCase(op)) { lure(p, n); return; }
        if ("Knock-out".equalsIgnoreCase(op)) { knockOut(p, n); return; }
        if ("Loot".equalsIgnoreCase(op)) loot(p, n);
    }

    // ------------------------------------------------------------------ pickpocketing trainer and volunteers
    /** Wiki "Pickpocketing volunteer"/"Pickpocketing trainer": level 1, "xp varies" by the formula, chart 120/240, "1 life
     *  points" when caught; the transcripts' lines. Boosts apply ("With gloves of silence and at least Ardougne cloak 3 ..."). */
    static final class VolunteerAction extends Action {
        private final NPC npc; private final int id; private WorldTile origin; private Object controller; private boolean resolved;
        VolunteerAction(NPC npc) { this.npc = npc; this.id = npc.getId(); }
        boolean trainer() { return id == TRAINER; }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p) || !Native950ThievingHunterAssets.verified("sequence", 24887)) return false;
            p.setNextFaceEntity(npc); p.setNextAnimation(new Animation(24887));
            p.sendMessage(trainer() ? "You attempt to pick the man's pocket." : "You attempt to pick the volunteer's pocket.");
            setActionDelay(p, 2);
            return true;
        }
        @Override public boolean process(Player p) {
            return !resolved && Native950ThievingHunterAssets.ready(p, origin, controller) && Native950ThievingHunterAssets.npcCurrent(npc, id)
                    && Native950ThievingHunterAssets.npcReach(p, npc) && !Native950Thieving.underCombat(p);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int level = p.getSkills().getLevel(Skills.THIEVING);
            int chance = Native950ThievingChance.statRandomBasisPoints(level, 120, 240, Native950Thieving.equipmentBonus(p, true));
            Native950SkillingPets.timed(p, Skills.THIEVING, 3);
            if (rolls.applyAsInt(10000) >= chance) {
                resolved = true;
                npc.setNextFaceEntity(p);
                npc.setNextForceTalk(new ForceTalk(trainer() ? "No, no, not like that." : "Spotted you."));
                npc.setNextAnimation(new Animation(Native950Thieving.PUNCH)); // INFERRED: the human punch (frame sound 4282) for "the trainer will hit them for 1 life point"
                p.sendMessage(trainer() ? "You fail to pick the trainer's pocket." : "You fail to pick the staff member's pocket.");
                p.sendMessage("You've been stunned.");
                damageLifePoints(p, npc, 1);
                stun(p, STUN_TICKS);
                return -1;
            }
            p.addTimesStolen();
            Native950Thieving.addXp(p, volunteerXpTenths(level) / 10.0);
            p.sendMessage(trainer() ? "You retrieve a blue handkerchief and hand it back to the trainer." : "You retrieve a blue handkerchief and hand it back to the staff member.");
            hanky(p, 1);
            if (!process(p)) { resolved = true; return -1; }
            p.setNextAnimation(new Animation(24887));
            return 2; // "repeat the pickpocket action automatically every 3 ticks"
        }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); resolved = true; p.setNextFaceEntity(null); setActionDelay(p, 3); }
    }

    // ------------------------------------------------------------------ coshing (lure, knock-out, loot)
    private static final Map<Player, Map<NPC, Integer>> LURED = new IdentityHashMap<>(), KNOCKED = new IdentityHashMap<>();
    private static synchronized int remaining(Map<Player, Map<NPC, Integer>> table, Player p, NPC n) {
        Map<NPC, Integer> m = table.get(p); Integer left = m == null ? null : m.get(n); return left == null ? 0 : left;
    }
    private static synchronized void mark(Map<Player, Map<NPC, Integer>> table, Player p, NPC n, int ticks) {
        Map<NPC, Integer> m = table.computeIfAbsent(p, k -> new IdentityHashMap<>());
        if (ticks <= 0) m.remove(n); else m.put(n, ticks);
    }
    static boolean lured(Player p, NPC n) { return remaining(LURED, p, n) > 0; }
    static boolean knockedOut(Player p, NPC n) { return remaining(KNOCKED, p, n) > 0; }
    /** Once per player tick: lures expire quietly; a knocked-out target comes round with his line. */
    static void tick(Player p) {
        Map<NPC, Integer> lures, knocks;
        synchronized (Native950ThievingSkills15Guild.class) { lures = LURED.get(p); knocks = KNOCKED.get(p); }
        if (lures != null) { List<NPC> done = new ArrayList<>(); for (Map.Entry<NPC, Integer> e : lures.entrySet()) { if (e.getValue() <= 1) done.add(e.getKey()); else e.setValue(e.getValue() - 1); } for (NPC n : done) lures.remove(n); }
        if (knocks != null) {
            List<NPC> done = new ArrayList<>();
            for (Map.Entry<NPC, Integer> e : knocks.entrySet()) { if (e.getValue() <= 1) done.add(e.getKey()); else e.setValue(e.getValue() - 1); }
            for (NPC n : done) { knocks.remove(n); if (!n.hasFinished()) n.setNextForceTalk(new ForceTalk(n.getId() == ADVANCED ? "Anuvva bruise for me collection..." : "Ugh. I should have been a farmer...")); }
        }
    }

    static boolean rubberCosh(Player p) {
        int weapon = p.getEquipment() == null ? -1 : p.getEquipment().getWeaponId();
        return weapon == RUBBER_BLACKJACK || weapon == RUBBER_CHICKEN; // "while wielding a rubber blackjack ... or a rubber chicken"
    }
    /** The coshing level and weapon gates shared by Lure and Knock-out; false after the refusal was shown. */
    static boolean coshReady(Player p, NPC n) {
        if (p.getSkills().getLevel(Skills.THIEVING) < COSH_LEVEL) { p.sendMessage("You need a Thieving level of at least 40 to practise coshing."); return false; }
        if (!rubberCosh(p)) { // "If a wooden blackjack is equipped" (APPROX: the same line with no cosh at all)
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("I'll need a training cosh to practise my technique with.")), () -> true));
            return false;
        }
        return true;
    }
    static final String[] LURES = {"Watch out! The fellow behind you has a club!", "Behind you! A three-headed monkey!", "That's the third biggest platypus I've ever seen!",
            "Look over THERE!", "Look! An eagle!", "Your shoelace is untied."};
    static void lure(Player p, NPC n) {
        if (!coshReady(p, n)) return;
        String line = LURES[rolls.applyAsInt(LURES.length)];
        p.setNextFaceEntity(n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me(line),
                say(n.getId(), n.getId() == ADVANCED ? "Wha?" : "Oh nooooo!", () -> mark(LURED, p, n, LURE_TICKS))), () -> !n.hasFinished() && p.withinDistance(n, 6)));
    }
    static void knockOut(Player p, NPC n) {
        if (!coshReady(p, n)) return;
        if (!lured(p, n)) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me("I need to divert his attention first.")), () -> true)); return; }
        p.getActionManager().setAction(new CoshAction(n));
    }
    /** Wiki "Coshing volunteer" #Success chance: chart 80/240 ("This cannot be avoided even with high Thieving levels, or
     *  with chance-reduction items" - no boosts); a failure "will be dealt 1 damage and be stunned" for "4.8 seconds". */
    static final class CoshAction extends Action {
        private final NPC npc; private final int id; private WorldTile origin; private Object controller; private boolean resolved;
        CoshAction(NPC npc) { this.npc = npc; this.id = npc.getId(); }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p)) return false;
            p.setNextFaceEntity(npc); p.setNextAnimation(new Animation(881)); // INFERRED: no coshing sequence is bound (as Native950ThievingBlackjack)
            setActionDelay(p, 1); // "1.2 seconds per action"
            return true;
        }
        @Override public boolean process(Player p) {
            return !resolved && Native950ThievingHunterAssets.ready(p, origin, controller) && Native950ThievingHunterAssets.npcCurrent(npc, id)
                    && Native950ThievingHunterAssets.npcReach(p, npc) && !Native950Thieving.underCombat(p) && rubberCosh(p) && lured(p, npc);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            resolved = true;
            mark(LURED, p, npc, 0);
            if (rolls.applyAsInt(10000) >= Native950ThievingChance.statRandomBasisPoints(p.getSkills().getLevel(Skills.THIEVING), 80, 240)) {
                if (id == ADVANCED) npc.setNextForceTalk(new ForceTalk("You'll 'ave to do be'er 'n that")); // wiki trivia line
                p.sendMessage("You fail to knock him out.");  // APPROX wording
                damageLifePoints(p, npc, 1);
                stun(p, COSH_STUN_TICKS);
                return -1;
            }
            npc.setNextForceTalk(new ForceTalk("Blarg!"));
            p.sendMessage("You smack the trainer over the head as politely as you can.");
            mark(KNOCKED, p, npc, UNCONSCIOUS_TICKS);
            return -1;
        }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); setActionDelay(p, 1); }
    }
    static void loot(Player p, NPC n) {
        if (knockedOut(p, n)) { p.getActionManager().setAction(new LootAction(n)); return; }
        if (lured(p, n)) { n.setNextForceTalk(new ForceTalk("I'm teaching coshing here, not pickpocketing.")); return; } // wiki "Blackjacks": the line on Lure then Loot
        p.sendMessage("You should knock him out before attempting to loot him.");
    }
    /** One loot of an unconscious target: a red hanky (4 points) and the coshing XP; "up to 3 times before the volunteer
     *  regains consciousness" - one two-tick loot per click (APPROX cadence). */
    static final class LootAction extends Action {
        private final NPC npc; private final int id; private WorldTile origin; private Object controller; private boolean resolved;
        LootAction(NPC npc) { this.npc = npc; this.id = npc.getId(); }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p); controller = p.getControlerManager().getControler();
            if (!process(p) || !Native950ThievingHunterAssets.verified("sequence", 24887)) return false;
            p.setNextFaceEntity(npc); p.setNextAnimation(new Animation(24887));
            setActionDelay(p, 0); // the click's tick plus this one: "1.2 seconds per action"
            return true;
        }
        @Override public boolean process(Player p) {
            return !resolved && Native950ThievingHunterAssets.ready(p, origin, controller) && Native950ThievingHunterAssets.npcCurrent(npc, id)
                    && Native950ThievingHunterAssets.npcReach(p, npc) && !Native950Thieving.underCombat(p) && knockedOut(p, npc);
        }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            resolved = true;
            p.addTimesStolen();
            Native950SkillingPets.timed(p, Skills.THIEVING, 3);
            Native950Thieving.addXp(p, coshXpTenths(p.getSkills().getLevel(Skills.THIEVING)) / 10.0);
            p.sendMessage("You empty the man's pocket and drape the red handkerchief over him.");
            hanky(p, SOUTH_POINTS);
            return -1;
        }
        @Override public void stop(Player p) { if (!resolved) p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ conversations (transcripts)
    static final int GUILD_TALKED = 2; // tag 390 flag bit: "First time" / "Subsequently" (Transcript:Pickpocketing trainer)
    static java.util.function.BooleanSupplier near(Player p, NPC n) { return () -> n != null && !n.hasFinished() && p.withinDistance(n, 6); }
    static void talk(Player p, NPC n) {
        int id = n.getId();
        if (id == TRAINER) { trainerTalk(p, n); return; }
        if (id == ADVANCED) { advancedTalk(p, n); return; }
        if (isVolunteer(id)) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(id, "Alright there! I'm here for you to practise the ol' dippetydoodah on. If you want to know more, talk to the trainer.")), near(p, n))); return; }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(id, "I'm a coshing trainer. I'm here to..."), box("The trainer gulps."),
                say(id, "I'm here to get hit over the head with a rubber cosh and be robbed of my hankies. Why did I ever agree to this?"),
                say(id, "Anyway, Big Man's your man for more info. He's the big man over there.")), near(p, n)));
    }
    /** "What are these handkerchiefs for?" and its follow-ups, shared by every trainer and volunteer. */
    static List<Step> hankiesFor(Player p, int npc) {
        return steps(say(npc, "Oh, we use them to keep track of our members' training regimen. Blue handkerchiefs will earn you one point, red ones are worth four. You can claim a reward from any trainer with your hanky points."),
                menu("Select an Option", labels("How often can I do this?", "Which activities give which handkerchiefs?", "Bye for now."),
                        steps(say(npc, "The number of hanky points you can claim for depends on your dedication to the art. At the moment, you can claim " + maxPoints(hankyLevel(p)) + " hanky points' worth of training per week.")),
                        steps(say(npc, "Our pickpocketing trainers, safes and easy chests carry blue hankies; red hankies can be found on the coshing trainers and behind harder locks.")), // "After From Tiny Acorns"
                        steps(me("Bye for now."))));
    }
    static void trainerTalk(Player p, NPC n) {
        boolean first = (Native950ThievingSkills15State.flags(p) & GUILD_TALKED) == 0;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ThievingSkills15State.setFlag(p, GUILD_TALKED);
            List<Step> pointers = steps(say(TRAINER, "Picking a pocket is a simple thing, really."), say(TRAINER, "Just act casual, keep your fingers loose, and be sure you can take a beating if you're spotted."),
                    say(TRAINER, "Most people don't take kindly to someone running a hand through their belongings, and they'll give you a good whack if they catch you at it."),
                    me("Thank you for that stunning revelation."), say(TRAINER, "You can give it a try with myself or my colleagues, although we've not got anything but hankies."));
            List<Step> open = steps(me("Hello there."), say(TRAINER, "Ah, " + p.getDisplayName() + ". I'm doing classes on picking pockets, if you're interested."));
            if (first) return join(open, steps(menu("Select an Option", labels("What are these handkerchiefs for?", "Not at the moment, thanks.", "Give me a few pointers, then.", "Bye for now."),
                    join(steps(me("What are these handkerchiefs for?")), hankiesFor(p, TRAINER)),
                    steps(say(TRAINER, "You can give it a try with myself or my colleagues, although we've not got anything but hankies.")), pointers, steps(me("Bye for now.")))));
            return join(open, steps(menu("Select an Option", labels("About those hankies...", "Not at the moment, thanks.", "Give me a few pointers, then.", "Bye for now."),
                    steps(menu("Select an Option", labels("What are these handkerchiefs for?", "How many hanky points do I have?", "Bye for now."),
                            hankiesFor(p, TRAINER), checkPointsSteps(p, TRAINER), steps(me("Bye for now.")))),
                    steps(say(TRAINER, "You can give it a try with myself or my colleagues, although we've not got anything but hankies.")), pointers, steps(me("Bye for now.")))));
        }, near(p, n)));
    }
    static void advancedTalk(Player p, NPC n) {
        boolean first = (Native950ThievingSkills15State.flags(p) & GUILD_TALKED) == 0;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            if (!Native950ThievingBlackjack.wieldingBlackjack(p) && !rubberCosh(p))
                return steps(box("The trainer does his best to focus on you."), say(ADVANCED, "I teach 'Aggressive Pickpocketing'. You need t' be be'er equipped before I can 'elp yer - git yerself a blackjack."));
            Native950ThievingSkills15State.setFlag(p, GUILD_TALKED);
            List<Step> experience = steps(me("I've had some experience, yes."), say(ADVANCED, "You can prac'ise on me if yer want, but only wiv a training cosh..."));
            if (!rubberCosh(p) && !p.getInventory().containsItem(RUBBER_BLACKJACK, 1)) // "obtained by talking to the advanced pickpocketing trainer while wielding other blackjack"
                experience.add(new Act(() -> Native950Skilling.giveItems(p, new Item[]{new Item(RUBBER_BLACKJACK, 1)}) ? steps(item(RUBBER_BLACKJACK, "The trainer hands you a rubber blackjack.")) : steps(say(ADVANCED, "Make some room in yer pack an' I'll give yer a training cosh.")))); // APPROX wording
            List<Step> finer = steps(me("Remind me of the finer points, please?"),
                    say(ADVANCED, "A blackjack, cosh or sap is a tool for openin' the pockets of people who keep a be'er eye on their wallet than on the back of their own 'ed."),
                    say(ADVANCED, "First you need to get 'em out of the reach of pryin' eyes, then just give 'em a good whack right 'ere and down they'll go."),
                    say(ADVANCED, "Then you can see what they've got that you migh' want. Got it?"), me("Yes, that was blunt enough. Thank you."),
                    say(ADVANCED, "You can prac'ise on me if yer want, but only wiv a training cosh..."));
            List<Step> open = steps(box("The trainer does his best to focus on you."), say(ADVANCED, "A cosh is a fan'astic tool, and that's no 'yperbole. Know 'ow to use it?"));
            if (first) return join(open, steps(menu("Select an option", labels("What are these handkerchiefs for?", "I've had some experience, yes.", "Remind me of the finer points, please."),
                    join(steps(me("What are these handkerchiefs for?")), hankiesFor(p, ADVANCED)), experience, finer)));
            return join(open, steps(menu("Select an option", labels("About those hankies...", "I've had some experience, yes.", "Remind me of the finer points, please."),
                    steps(menu("Select an option", labels("What are these handkerchiefs for?", "How many hanky points do I have?", "I'd like to claim a reward for my hanky points.", "Bye for now."),
                            hankiesFor(p, ADVANCED), steps(say(ADVANCED, collected(p, true))), claimSteps(p, ADVANCED), steps(me("Bye for now.")))),
                    experience, finer)));
        }, near(p, n)));
    }
    static String collected(Player p, boolean advanced) {
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        String held = s.hanky == 0 && !advanced ? "no hanky points yet" : s.hanky + " hanky points";
        return "You have collected " + held + ". You may claim the reward for up to " + claimable(p, s) + " more hanky points this week.";
    }
    /** The Check-points option (Transcript:Pickpocketing trainer #Check-points). */
    static void checkPoints(Player p, NPC n) { p.getDialogueManager().startDialogue(new Native950QuestScript(() -> checkPointsSteps(p, n.getId()), near(p, n))); }
    static List<Step> checkPointsSteps(Player p, int npc) {
        return steps(me("How many hanky points do I have?"), say(npc, collected(p, npc == ADVANCED)),
                menu("Select an Option", labels("What are all these handkerchiefs for?", "I'd like to claim a reward for my hanky points.", "Bye for now."),
                        hankiesFor(p, npc), claimSteps(p, npc), steps(me("Bye for now."))));
    }
    static List<Step> claimSteps(Player p, int npc) {
        boolean advanced = npc == ADVANCED;
        return steps(me("I'd like to claim a reward for my hanky points!"), new Act(() -> {
            Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
            if (s.foreign) return steps();
            if (s.hanky <= 0) return steps(say(npc, advanced ? "You what? You've got no hanky points to 'and in." : "You have no hanky points to claim! Try some of the guild's training exercises."));
            int allowed = claimable(p, s);
            if (allowed <= 0) return steps(say(npc, "Sorry, you've claimed as many hanky points this week as you may at your level."));
            int points = Math.min(allowed, s.hanky), level = hankyLevel(p);
            double xp = claimXpTenths(points, level) / 10.0;
            int week = week();
            s.redeemed = (s.redeemedWeek == week ? s.redeemed : 0) + points; s.redeemedWeek = week; s.hanky -= points;
            Native950ThievingSkills15State.write(p, s);
            publishPoints(p, s.hanky);
            Native950Thieving.addXp(p, xp);
            String amount = xp == Math.rint(xp) ? String.valueOf((long) xp) : String.valueOf(xp);
            return steps(say(npc, advanced ? "Wicked, mate. Le's get you set up." : "Sure thing! Let's see now..."),
                    box("You gain " + amount + " Thieving XP. You have " + s.hanky + " points remaining, and may turn in up to " + claimable(p, s) + " more points this week."));
        }));
    }
}
