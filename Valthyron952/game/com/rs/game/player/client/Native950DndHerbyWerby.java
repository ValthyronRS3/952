package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Animation;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950NpcMasks;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * BIG8P2 "dnd": Herby Werby (RS3 wiki "Herby Werby", "Herby Werby Reward Shop", "Potent herbs", "Ancient herb",
 * "Corrupt herb", "Herb bag", "Small Herblore lamp", "Ancient seed"; fetched 28 Sep 2026).
 *
 * <p><b>Map</b> (cache placements; the wiki pins Anachronia on its world-map display grid, game = display + (1536,
 * -1920)): surface tree roots 113883 (5615,2452) "Climb down" -&gt; the zygomite cave, tree roots 113884 (5268,2033)
 * "Climb up"; ritual fire 113885 (5278,2017, 3x3); eleven herb clusters around the walls - north 113887 (1 point),
 * west 113889 (2), east 113891 (3, 2x2), south 113893 (4, 2x2) - whose corrupt forms are 113886/113888/113890/113892
 * (wiki: "The three largest ones on the south wall all give 4 points. The two smallest ones on the north wall give
 * one. The three medium sized ones on the west wall give 2. The medium ones on the east wall should all give 3,
 * however, the middle one appears to be bugged and never becomes corrupted" - reproduced). The Ancient Zygomite elder
 * (26448, "Talk to", "Open shop") stands by the surface roots; the seven zygomites are Allen, Roach, Shepherd, Price,
 * Soap, Ghost and Snoop (26449-26455, "Take herb").
 *
 * <p><b>Play</b>: each cluster changes between healthy (green) and corrupt (purple) about every 24 seconds; a zygomite
 * that picks within a few ticks of a change still gets the old kind. The zygomites carry herbs from the clusters to
 * the fire. "Take herb" on a zygomite carrying an ancient herb gives Herblore XP and 1-4 points (the cluster's value)
 * and scares it for a moment; on one carrying a corrupt herb it gives nothing and resets its target. Picking a corrupt
 * cluster and burning the herb at the ritual fire gives the points plus Firemaking and Herblore XP; burning an ancient
 * herb halves all point gains for 30 seconds (leaving the cave clears it). 100 points a week (the action that reaches
 * the cap still pays its full XP); points arrive as potent herbs (48053), held at most 2,000. XP per point is the wiki's
 * per-level table (levels 36-38, 51, 67 and 75 are blank there and are interpolated linearly).
 *
 * <p><b>APPROXIMATIONS</b> (not published): burning pays Herblore XP of half the taking table up to level 104 (the
 * wiki's 96 and 99 rows are exactly that) and the wiki's 105/115 rows above; Firemaking XP per point is interpolated
 * through the wiki's only rows (83: 107.6, 91: 114, 99: 126.7; the 74 row reads 179.6 and is treated as a typo) and
 * scaled with level outside them; the cluster flip chance (1/2), the stale window (3 ticks) and the scare (10 ticks) are
 * chosen; a zygomite steps once every other tick, stands still after it grabs a herb, and stands at the fire
 * before the herb is burned; a zygomite carrying a herb keeps its own body models and gains the herb glow as one more model
 * (healthy 58206, emitter 3921, green; corrupt 58229, emitter 3922, purple). No spotanim uses those models.
 * A picked herb is wielded in both hands
 * (cache equip type 5, worn model 75736; corrupt herbs recolor that model 17175/43903 to 54175/15241, so the held herb
 * is purple and an ancient herb keeps the model's own colour); the herb bag stores 50 (upgraded 100) of each grimy
 * herb through native interface 185, pickup and primary harvest routes.
 */
final class Native950DndHerbyWerby implements Native950BossModule {
    static final String KEY = "dnd:herbywerby", DND = "herbywerby";
    static final int ELDER = 26448, POTENT_HERBS = 48053, SURFACE_ROOTS = 113883, CAVE_ROOTS = 113884, FIRE = 113885;
    static final int[] ZYGOMITES = {26449, 26450, 26451, 26452, 26453, 26454, 26455};
    static final int[] ANCIENT_HERB = {48045, 48047, 48049, 48051}, CORRUPT_HERB = {48046, 48048, 48050, 48052};
    static final WorldTile SURFACE_ROOTS_TILE = new WorldTile(5615, 2452, 0), CAVE_ROOTS_TILE = new WorldTile(5268, 2033, 0);
    /** West of the roots. 5616,2451 is blocked by scenery 113661, so a climb-up or ;;herby cannot land there. */
    static final WorldTile CAVE_ARRIVAL = new WorldTile(5269, 2032, 0), SURFACE_ARRIVAL = new WorldTile(5614, 2452, 0);
    static final WorldTile ELDER_TILE = new WorldTile(5612, 2458, 0), FIRE_TILE = new WorldTile(5278, 2017, 0), FIRE_CENTRE = new WorldTile(5279, 2018, 0);
    static final int WEEKLY_POINTS = 100, POTENT_CAP = 2000;
    /** The 1x1 herb glow models: green emitter 3921, purple emitter 3922. */
    static final int GREEN_GLOW = 58206, PURPLE_GLOW = 58229;
    /** Overhead lines the zygomites use while the activity is running (wiki transcript). */
    static final String[] CHAT = {"*weugh*", "Praise the ball of light!", "Waaaaaaaaaah!", "We must give herbs to please."};
    static final int PLANT_CYCLE = 40, STALE_TICKS = 3, SCARE_TICKS = 10, PENALTY_TICKS = 50;
    /** One step every other tick, then a short stop to grab and another at the fire before the herb burns. */
    static final int STEP_EVERY = 2, PICK_TICKS = 5, BURN_TICKS = 8;
    /** Tracker varbits (scripts 7225/7226): 44349 = done this week, 44351 = spirit points this week. */
    static final int DONE_VARBIT = 44349, POINTS_VARBIT = 44351, TRACKER_VARP = 8636;

    /** {healthy id, corrupt id, x, y, size, points, never corrupts}. */
    static final int[][] PLANTS = {
            {113887, 113886, 5265, 2029, 1, 1, 0}, {113887, 113886, 5283, 2028, 1, 1, 0},
            {113889, 113888, 5261, 2017, 1, 2, 0}, {113889, 113888, 5264, 2024, 1, 2, 0}, {113889, 113888, 5266, 2008, 1, 2, 0},
            {113891, 113890, 5296, 2017, 2, 3, 1}, {113891, 113890, 5293, 2010, 2, 3, 0}, {113891, 113890, 5293, 2022, 2, 3, 0},
            {113893, 113892, 5267, 2003, 2, 4, 0}, {113893, 113892, 5279, 2004, 2, 4, 0}, {113893, 113892, 5292, 2004, 2, 4, 0}};

    /** Wiki "Table of experience from taking herbs per point", levels 1..120 (gaps interpolated, see the class note). */
    static final double[] TAKE_XP = {14, 15, 16, 18, 18.5, 20, 20.8, 22, 22.8, 24, 24.5, 25, 25.6, 26, 26.3, 26.5, 26.8, 26.8, 27.2, 27,
            28.5, 30.5, 31.5, 33, 34, 34.8, 35.6, 36, 36.4, 36.8, 37.2, 37.6, 37.6, 37.6, 37.2, 36.9, 36.6, 36.3, 36, 36,
            36, 40, 40, 41, 44, 46.4, 49.6, 52.4, 55.2, 58.4, 63.25, 68.1, 72.6, 77.1, 80.0, 84.4, 88.8, 95, 99.5, 104,
            106.4, 110.8, 115.2, 119.5, 131, 135.6, 136.2, 136.8, 141.2, 146, 152.8, 160, 167.6, 174.5, 181.75, 189, 198.3, 206, 211.2, 218.5,
            222.6, 227, 231.6, 236, 480.8, 489.6, 497.6, 506.4, 515.2, 524, 530.4, 536.8, 543.2, 550.4, 835.2, 844.8, 854.4, 864.0, 889.2, 889.2,
            889.2, 889.2, 889.2, 889.2, 1185.6, 1185.6, 1185.6, 1185.6, 1185.6, 1185.6, 1185.6, 1185.6, 1185.6, 1185.6, 1482, 1482, 1482, 1482, 1482, 1482};

    static double takeXp(int level) { return TAKE_XP[Math.max(1, Math.min(120, level)) - 1]; }
    static double burnHerbloreXp(int level) { return level >= 115 ? 666.9 : level >= 105 ? 555.7 : takeXp(level) / 2.0D; }
    static double burnFiremakingXp(int level) {
        if (level < 83) return 107.6 * Math.max(1, level) / 83.0D;
        if (level <= 91) return 107.6 + (114 - 107.6) * (level - 83) / 8.0D;
        if (level <= 99) return 114 + (126.7 - 114) * (level - 91) / 8.0D;
        return 126.7 * Math.min(120, level) / 99.0D;
    }

    // ------------------------------------------------------------------ world state

    static final class Plant {
        final int index; boolean corrupt, before; long changedAt; WorldObject object; final WorldTile stand;
        Plant(int index, WorldTile stand) { this.index = index; this.stand = stand; }
        int[] row() { return PLANTS[index]; }
        int points() { return row()[5]; }
        /** What a zygomite (or a player) picking at {@code tick} gets: the old kind for a few ticks after a change. */
        boolean corruptAt(long tick) { return tick - changedAt < STALE_TICKS ? before : corrupt; }
    }

    enum Phase { TO_PLANT, PICKING, TO_FIRE, BURNING, SCARED }
    static final class Zygomite {
        final NPC npc; Phase phase = Phase.TO_PLANT; int plant = -1; int carrying; int points; long busyUntil;
        int glowModel; long glowChangedAt = -1;
        Zygomite(NPC npc) { this.npc = npc; }
    }

    final List<Plant> plants = new ArrayList<>();
    final List<Zygomite> zygomites = new ArrayList<>();
    NPC elder;
    long tick, nextCycle;
    boolean spawn = true;
    Native950BossRandom random;

    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndHerbyWerby live() { return Native950BSysDistractions.activity(Native950DndHerbyWerby.class); }

    static {
        Native950DndTrackerVars.register(DONE_VARBIT, TRACKER_VARP, p -> weekPoints(p) >= WEEKLY_POINTS ? 1 : 0);
        Native950DndTrackerVars.register(POINTS_VARBIT, TRACKER_VARP, p -> Math.min(WEEKLY_POINTS, weekPoints(p)));
    }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(ELDER, "Ancient Zygomite elder");
        String[] names = {"Allen", "Roach", "Shepherd", "Price", "Soap", "Ghost", "Snoop"};
        for (int i = 0; i < ZYGOMITES.length; i++) Native950Dnd.requireNpc(ZYGOMITES[i], names[i]);
        Native950Dnd.requireObject(SURFACE_ROOTS, "Tree roots"); Native950Dnd.requireObject(CAVE_ROOTS, "Tree roots"); Native950Dnd.requireObject(FIRE, "Ritual fire");
        for (int[] p : PLANTS) { Native950Dnd.requireObject(p[0], "Healthy herbs"); Native950Dnd.requireObject(p[1], "Corrupt herbs"); }
        for (int i = 0; i < 4; i++) { Native950Dnd.requireItem(ANCIENT_HERB[i], "Ancient herb"); Native950Dnd.requireItem(CORRUPT_HERB[i], "Corrupt herb"); }
        Native950Dnd.requireItem(POTENT_HERBS, "Potent herbs");
        for (Offer o : Offer.values()) if (o.item > 0) Native950Dnd.requireItem(o.item, o.name);
        Native950Dnd.requireItem(ANCIENT_SEED, "Ancient seed"); Native950Dnd.requireItem(HERB_BAG, "Herb bag");
        if (com.rs.cache.Cache.STORE == null) return;
        for (int v : new int[]{DONE_VARBIT, POINTS_VARBIT}) {
            com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(v);
            if (d.baseVar != TRACKER_VARP) throw new IllegalStateException("Herby Werby tracker varbit " + v + " moved");
        }
    }

    public int[] npcIds() { int[] ids = new int[ZYGOMITES.length + 1]; ids[0] = ELDER; System.arraycopy(ZYGOMITES, 0, ids, 1, ZYGOMITES.length); return ids; }
    public int[] objectIds() {
        List<Integer> ids = new ArrayList<>();
        ids.add(SURFACE_ROOTS); ids.add(CAVE_ROOTS); ids.add(FIRE);
        for (int[] p : PLANTS) { if (!ids.contains(p[0])) ids.add(p[0]); if (!ids.contains(p[1])) ids.add(p[1]); }
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public int[] itemIds() {
        return new int[]{ANCIENT_HERB[0], ANCIENT_HERB[1], ANCIENT_HERB[2], ANCIENT_HERB[3], CORRUPT_HERB[0], CORRUPT_HERB[1], CORRUPT_HERB[2], CORRUPT_HERB[3],
                ANCIENT_SEED, HERB_BAG, SMALL_HERBLORE_LAMP, SMALL_FIREMAKING_LAMP};
    }

    static boolean inCave(WorldTile t) { return t.getPlane() == 0 && t.getX() >= 5255 && t.getX() <= 5302 && t.getY() >= 1998 && t.getY() <= 2040; }

    public void worldTick() {
        tick++;
        if (!spawn) return;
        if (elder == null || elder.hasFinished()) elder = spawnAt(ELDER, ELDER_TILE, 0);
        if (plants.isEmpty()) setUp();
        if (plants.isEmpty()) return;
        if (tick >= nextCycle) { cycle(); nextCycle = tick + PLANT_CYCLE; }
        for (Zygomite z : zygomites) move(z);
    }

    static NPC spawnAt(int id, WorldTile t, int wander) {
        try { World.getRegion(t.getRegionId(), true); } catch (RuntimeException unavailable) { return null; }
        WorldTile free = World.isFloorFree(t.getPlane(), t.getX(), t.getY()) ? t : Native950DndEvilTree.freeNear(t, 3);
        return free == null ? null : Native950Dnd.spawnNpc(id, free, wander);
    }

    void setUp() {
        try { World.getRegion(FIRE_TILE.getRegionId(), true); } catch (RuntimeException unavailable) { return; }
        for (int i = 0; i < PLANTS.length; i++) {
            int[] r = PLANTS[i];
            WorldObject o = World.getObjectWithType(new WorldTile(r[2], r[3], 0), 10);
            if (o == null || o.getId() != r[0]) o = World.getObjectWithType(new WorldTile(r[2], r[3], 0), 11);
            Plant p = new Plant(i, stand(r));
            p.object = o;
            plants.add(p);
        }
        int[][] starts = {{5272, 2026}, {5285, 2025}, {5270, 2012}, {5287, 2011}, {5275, 2008}, {5283, 2008}, {5272, 2021}};
        for (int i = 0; i < ZYGOMITES.length; i++) {
            NPC n = spawnAt(ZYGOMITES[i], new WorldTile(starts[i][0], starts[i][1], 0), 0);
            if (n != null) {
                n.enableNative950Movement();
                n.setNextForceTalk(new ForceTalk(CHAT[random().between(0, CHAT.length - 1)]));
                Zygomite z = new Zygomite(n); zygomites.add(z); retarget(z);
            }
        }
    }

    /** The free tile next to a cluster that is nearest the fire (where zygomites and players pick). */
    static WorldTile stand(int[] r) {
        WorldTile best = null; int bestD = Integer.MAX_VALUE;
        for (int dx = -1; dx <= r[4]; dx++) for (int dy = -1; dy <= r[4]; dy++) {
            boolean edge = dx == -1 || dy == -1 || dx == r[4] || dy == r[4];
            boolean corner = (dx == -1 || dx == r[4]) && (dy == -1 || dy == r[4]);
            if (!edge || corner) continue;
            int x = r[2] + dx, y = r[3] + dy;
            if (!World.isFloorFree(0, x, y)) continue;
            int d = Math.abs(x - FIRE_CENTRE.getX()) + Math.abs(y - FIRE_CENTRE.getY());
            if (d < bestD) { bestD = d; best = new WorldTile(x, y, 0); }
        }
        return best != null ? best : new WorldTile(r[2], r[3], 0);
    }

    /** Every cluster (except the bugged east-middle one) turns healthy or corrupt. */
    void cycle() {
        for (Plant p : plants) {
            boolean next = p.row()[6] == 0 && random().chance(0.5D);
            if (next == p.corrupt && p.object != null) continue;
            p.before = p.corrupt; p.corrupt = next; p.changedAt = tick;
            show(p);
        }
    }

    /**
     * Healthy ids 113887/113889/113891/113893 draw the green glow (model 58206 and its siblings, emitter 3921).
     * Corrupt ids 113886/113888/113890/113892 draw the purple glow (model 58229 and its siblings, emitter 3922).
     * Those models are the object's second model; the client plays them when this loc is the one on the tile.
     * The map placement (including its one-byte transform) is kept so the replacement stays in the same pose.
     */
    void show(Plant p) {
        WorldObject old = p.object;
        int type = old == null ? 10 : old.getType(), rot = old == null ? 2 : old.getRotation();
        WorldTile at = old != null ? old : new WorldTile(p.row()[2], p.row()[3], 0);
        p.object = new WorldObject(p.corrupt ? p.row()[1] : p.row()[0], type, rot, at);
        World.spawnObject(p.object);
    }

    Plant plantAt(WorldObject o) { for (Plant p : plants) if (p.row()[2] == o.getX() && p.row()[3] == o.getY()) return p; return null; }

    void retarget(Zygomite z) {
        z.plant = random().between(0, plants.size() - 1);
        z.phase = Phase.TO_PLANT;
        Native950BZemouregalVorkathMinion.route(z.npc, plants.get(z.plant).stand);
    }

    WorldTile fireStand(NPC n) {
        WorldTile best = null; int bestD = Integer.MAX_VALUE;
        for (int dx = -1; dx <= 3; dx++) for (int dy = -1; dy <= 3; dy++) {
            if (dx >= 0 && dx <= 2 && dy >= 0 && dy <= 2) continue;
            int x = FIRE_TILE.getX() + dx, y = FIRE_TILE.getY() + dy;
            if (!World.isFloorFree(0, x, y)) continue;
            int d = Math.abs(x - n.getX()) + Math.abs(y - n.getY());
            if (d < bestD) { bestD = d; best = new WorldTile(x, y, 0); }
        }
        return best != null ? best : FIRE_CENTRE;
    }

    void move(Zygomite z) {
        NPC n = z.npc;
        if (n == null || n.hasFinished()) return;
        if (z.phase == Phase.SCARED) { if (tick >= z.busyUntil) retarget(z); return; }
        if (z.phase == Phase.PICKING) {
            if (tick < z.busyUntil) return;
            z.phase = Phase.TO_FIRE;
            Native950BZemouregalVorkathMinion.route(n, fireStand(n));
            return;
        }
        if (z.phase == Phase.BURNING) {
            if (tick < z.busyUntil) return;
            held(z, 0); z.points = 0; retarget(z);
            return;
        }
        if (z.phase == Phase.TO_PLANT) {
            Plant p = plants.get(z.plant);
            if (n.withinDistance(p.stand, 1)) {
                held(z, p.corruptAt(tick) ? 2 : 1); z.points = p.points();
                z.phase = Phase.PICKING; z.busyUntil = tick + PICK_TICKS;
                n.resetWalkSteps();
                n.setNextForceTalk(new ForceTalk("YOINK"));
                n.setNextFaceWorldTile(new WorldTile(p.row()[2], p.row()[3], 0));
                return;
            }
        } else if (Math.max(Math.abs(n.getX() - FIRE_CENTRE.getX()), Math.abs(n.getY() - FIRE_CENTRE.getY())) <= 2) {
            n.resetWalkSteps();
            n.setNextFaceWorldTile(FIRE_CENTRE);
            if (z.carrying != 0) n.setNextForceTalk(new ForceTalk("Waaaaaaah"));
            z.phase = Phase.BURNING; z.busyUntil = tick + BURN_TICKS;
            return;
        }
        if ((tick % STEP_EVERY) != 0) { n.resetWalkSteps(); return; }
        if (!n.hasWalkSteps()) Native950BZemouregalVorkathMinion.route(n, z.phase == Phase.TO_PLANT ? plants.get(z.plant).stand : fireStand(n));
    }

    Zygomite zygomite(NPC n) { for (Zygomite z : zygomites) if (z.npc == n) return z; return null; }

    /** Carrying 0, 1 (healthy) or 2 (corrupt). The glow is sent on the tick it changes. */
    void held(Zygomite z, int kind) {
        int model = kind == 1 ? GREEN_GLOW : kind == 2 ? PURPLE_GLOW : 0;
        z.carrying = kind;
        if (z.glowModel == model) return;
        z.glowModel = model;
        z.glowChangedAt = World.currentTime;
    }

    /**
     * Body override for a zygomite that is carrying a herb: its own models plus the plant glow
     * (58206 green or 58229 purple). Sent when the viewer is added, or on the tick the herb is
     * picked up or dropped. Clearing the override restores the definition models.
     */
    static boolean glowMasks(NPC npc, Native950NpcMasks.Update update, boolean added) {
        Native950DndHerbyWerby live = live();
        if (live == null || npc == null) return false;
        Zygomite z = live.zygomite(npc);
        if (z == null || z.glowChangedAt < 0) return false;
        if (!added && z.glowChangedAt != World.currentTime) return false;
        if (z.glowModel == 0) {
            if (added) return false;
            update.clearBodyModels();
            return true;
        }
        NPCDefinitions def = NPCDefinitions.getNPCDefinitions(npc.getId());
        int[] base = def == null ? null : def.models;
        if (base == null || base.length == 0 || base.length >= 255) return false;
        int[] models = new int[base.length + 1];
        System.arraycopy(base, 0, models, 0, base.length);
        models[base.length] = z.glowModel;
        update.bodyModels(models);
        return true;
    }

    public void worldCleared() { elder = null; zygomites.clear(); plants.clear(); nextCycle = 0; }

    // ------------------------------------------------------------------ per player

    static long week() { return Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now()); }
    static int weekPoints(Player p) { return Native950Dnd.get(p, "herby.week", Long.MIN_VALUE) == week() ? (int) Native950Dnd.get(p, "herby.points") : 0; }
    static final Object PENALTY = new Object();
    boolean penalised(Player p) { Object v = p.getTemporaryAttributtes().get(PENALTY); return v instanceof Long && tick < (Long) v; }

    static int potentHeld(Player p) {
        int n = (int)Math.min(Integer.MAX_VALUE, Native950CurrencyPouch.available(p, POTENT_HERBS));
        Item banked = p.getBank() == null ? null : p.getBank().getItem(POTENT_HERBS);
        return n + (banked == null ? 0 : banked.getAmount());
    }

    /**
     * Credits {@code points} (halved while penalised) up to the weekly cap and pays {@code xp} in full for the action
     * that reaches the cap; returns the points credited, or -1 when the week is already capped.
     */
    int award(Player p, int points, int[] skills, double[] xp) {
        int have = weekPoints(p);
        if (have >= WEEKLY_POINTS) return -1;
        if (penalised(p)) points = (points + 1) / 2;
        int credited = Math.min(points, WEEKLY_POINTS - have);
        int room = Math.max(0, POTENT_CAP - potentHeld(p));
        java.util.Map<String,Long> next = Native950Dnd.state(p);
        next.put("herby.week", week()); next.put("herby.points", (long)have + credited);
        if (have + credited >= WEEKLY_POINTS) {
            next.put(DND + ".period", Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now()));
            next.put(DND + ".count", (long)Native950Dnd.used(p, DND, Native950Dnd.Period.WEEKLY) + 1);
        }
        Native950FeatureState after = Native950CurrencyPouch.shopPlan(p, POTENT_HERBS,
                Native950CurrencyPouch.shopBalance(p, POTENT_HERBS) + Math.min(credited, room));
        if (after == null) return 0;
        try {
            after = after.with(Native950Dnd.TAG, Native950Dnd.encode(next));
            if (!Native950FarmingPlanterPurchase.saveFits(p, after, Native950CurrencyPouch.TAG, Native950Dnd.TAG)) return 0;
        } catch (IllegalArgumentException full) { return 0; }
        after.commit(p); Native950CurrencyPouch.publish(p, false);
        for (int i = 0; i < skills.length; i++) Native950Dnd.xp(p, skills[i], xp[i]);
        if (have + credited >= WEEKLY_POINTS) {
            p.sendMessage("You have earned all " + WEEKLY_POINTS + " spirit points you can this week.");
        }
        Native950DndTrackerVars.refresh(p);
        return credited;
    }

    static int herbIndex(int id) {
        for (int i = 0; i < 4; i++) if (id == ANCIENT_HERB[i] || id == CORRUPT_HERB[i]) return i;
        return -1;
    }

    static int heldHerb(Player p, int[] kinds) {
        Item worn = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (worn != null) for (int i = 0; i < 4; i++) if (worn.getId() == kinds[i]) return i;
        for (int i = 0; i < 4; i++) if (Native950Dnd.carried(p, kinds[i]) > 0) return i;
        return -1;
    }
    static boolean holdingAny(Player p) { return heldHerb(p, ANCIENT_HERB) >= 0 || heldHerb(p, CORRUPT_HERB) >= 0; }

    static boolean handsFree(Player p) {
        return p.getEquipment().getItem(Equipment.SLOT_WEAPON) == null && p.getEquipment().getItem(Equipment.SLOT_SHIELD) == null;
    }

    /** Puts a herb in both hands. The worn model is 75736; corrupt herbs recolor it purple. */
    static void wear(Player p, int item) {
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(item, 1));
        p.getEquipment().refresh(Equipment.SLOT_WEAPON);
        p.getAppearence().generateAppearenceData();
    }

    static boolean takeHeld(Player p, int id) {
        Item worn = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (worn != null && worn.getId() == id) {
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
            p.getEquipment().refresh(Equipment.SLOT_WEAPON);
            p.getAppearence().generateAppearenceData();
            return true;
        }
        return Native950Dnd.take(p, id, 1);
    }

    /** "Take herb" on a zygomite. */
    boolean takeHerb(Player p, NPC n) {
        Zygomite z = zygomite(n);
        if (z == null) return false;
        if (z.carrying == 0) { p.sendMessage("That zygomite isn't carrying a herb."); return false; }
        if (weekPoints(p) >= WEEKLY_POINTS) { p.sendMessage("You've helped out enough this week, best leave them to their ways."); return false; }
        boolean healthy = z.carrying == 1; int points = z.points;
        held(z, 0); z.points = 0; z.phase = Phase.SCARED; z.busyUntil = tick + SCARE_TICKS; n.resetWalkSteps();
        p.setNextFaceWorldTile(n); p.setNextAnimation(new Animation(827));
        p.setNextForceTalk(new ForceTalk("Gimme that"));
        n.setNextForceTalk(new ForceTalk("Waaaaaaaaaaaah!"));
        if (!healthy) { p.sendMessage("You knock the corrupt herb out of the zygomite's grasp."); return true; }
        int level = p.getSkills().getLevelForXp(Skills.HERBLORE);
        int credited = award(p, points, new int[]{Skills.HERBLORE}, new double[]{points * takeXp(level)});
        if (credited > 0) {
            p.sendMessage("You stop the ancient zygomite burning a healthy herb.");
            p.sendMessage("You have gained " + weekPoints(p) + "/100 points.");
        }
        return true;
    }

    /** "Pick" on a cluster. */
    boolean pick(Player p, WorldObject o) {
        Plant plant = plantAt(o);
        if (plant == null) return false;
        if (weekPoints(p) >= WEEKLY_POINTS) { p.sendMessage("You've burnt enough corrupt herbs this week."); return false; }
        if (holdingAny(p)) { p.sendMessage("You are already holding a herb."); return false; }
        if (!handsFree(p)) { p.sendMessage("You need both hands free to carry a herb."); return false; }
        boolean corrupt = plant.corruptAt(tick);
        int index = plant.points() - 1;
        p.setNextAnimation(new Animation(2282));
        wear(p, corrupt ? CORRUPT_HERB[index] : ANCIENT_HERB[index]);
        p.sendMessage(corrupt ? "You pick a corrupt herb." : "You pick an ancient herb. It would be a shame to burn it.");
        return true;
    }

    /** "Burn herbs" at the ritual fire. */
    boolean burn(Player p) {
        int corrupt = heldHerb(p, CORRUPT_HERB), ancient = heldHerb(p, ANCIENT_HERB);
        if (corrupt < 0 && ancient < 0) { p.sendMessage("You have no herbs to burn."); return false; }
        p.setNextFaceWorldTile(FIRE_CENTRE); p.setNextAnimation(new Animation(827));
        if (corrupt < 0) {
            takeHeld(p, ANCIENT_HERB[ancient]);
            p.getTemporaryAttributtes().put(PENALTY, tick + PENALTY_TICKS);
            p.sendMessage("<col=ff0000>You burn a healthy ancient herb! The zygomites are upset: your point gains are halved for 30 seconds.</col>");
            return true;
        }
        takeHeld(p, CORRUPT_HERB[corrupt]);
        int points = corrupt + 1;
        int hl = p.getSkills().getLevelForXp(Skills.HERBLORE), fm = p.getSkills().getLevelForXp(Skills.FIREMAKING);
        int credited = award(p, points, new int[]{Skills.HERBLORE, Skills.FIREMAKING}, new double[]{points * burnHerbloreXp(hl), points * burnFiremakingXp(fm)});
        if (credited < 0) {
            // "If a player is holding a corrupt herb and reaches 100 points ... they will still be able to burn the herb for
            // experience, but no additional points are granted."
            Native950Dnd.xp(p, Skills.HERBLORE, points * burnHerbloreXp(hl)); Native950Dnd.xp(p, Skills.FIREMAKING, points * burnFiremakingXp(fm));
            p.sendMessage("You burn the corrupt herb.");
        } else p.sendMessage("You burn the corrupt herb and earn " + credited + " spirit point" + (credited == 1 ? "" : "s") + ".");
        return true;
    }

    // ------------------------------------------------------------------ shop, seed, bag, lamps

    static final int ANCIENT_SEED = 49265, HERB_BAG = 48056, SMALL_HERBLORE_LAMP = 37716, SMALL_FIREMAKING_LAMP = 48138, SASHA = 48054;
    enum Offer {
        HERBLORE_LAMP("Small Herblore lamp", SMALL_HERBLORE_LAMP, 100, false), FIREMAKING_LAMP("Small Firemaking lamp", SMALL_FIREMAKING_LAMP, 100, false),
        SEED("Ancient seed", ANCIENT_SEED, 50, false), BAG("Herb bag", HERB_BAG, 200, true), BAG_UPGRADE("Herb bag upgrade", -1, 200, true),
        ABYSS_TOP("Totem of the Abyss top", 48118, 200, true), CRYSTAL_BASE("Totem of Crystal base", 48116, 200, true), PET("Sasha", SASHA, 300, true);
        final String name; final int item, cost; final boolean unique;
        Offer(String name, int item, int cost, boolean unique) { this.name = name; this.item = item; this.cost = cost; this.unique = unique; }
    }

    static boolean owned(Player p, Offer o) { return Native950Dnd.get(p, "herby.bought." + o.name()) != 0; }

    boolean buy(Player p, Offer o) {
        if (!Native950HerbloreBag.live(p)) return false;
        Native950HerbloreBag.State state = Native950HerbloreBag.state(p);
        if (!state.valid) { p.sendMessage("Your saved reward state is unavailable."); return false; }
        if (o.unique && owned(p, o) || o == Offer.BAG && Native950QuestExchange.owns(p, HERB_BAG)) { p.sendMessage("You already own that."); return false; }
        if (o == Offer.BAG_UPGRADE && !owned(p, Offer.BAG)) { p.sendMessage("You must own the herb bag before purchasing this."); return false; }
        Item[] output = o.item > 0 ? new Item[]{new Item(o.item)} : new Item[0];
        java.util.Map<String,Long> next = Native950Dnd.state(p);
        if (o.unique) next.put("herby.bought." + o.name(), 1L);
        if (!Native950CurrencyPouchCosts.exchange(p, new Item[]{new Item(POTENT_HERBS,o.cost)}, output,
                () -> Native950HerbloreBag.live(p) && state.unchanged(p) && !(o == Offer.BAG && Native950QuestExchange.owns(p,HERB_BAG)),
                Native950Dnd.TAG, Native950Dnd.encode(next))) return false;
        p.sendMessage(o == Offer.BAG_UPGRADE ? "Your herb bag can now hold 100 of each grimy herb." : "You buy " + (o.item > 0 ? Native950Dnd.itemName(o.item) : o.name) + ".");
        return true;
    }
    private static int[] ints(List<Integer> values) { int[] out = new int[values.size()]; for (int i = 0; i < out.length; i++) out[i] = values.get(i); return out; }
    private static boolean atElder(Player p, NPC elder) {
        return Native950HerbloreBag.live(p) && elder != null && !elder.hasFinished() && elder.getId() == ELDER
                && World.getNPCs().get(elder.getIndex()) == elder && p.withinDistance(elder, 5);
    }
    boolean reclaimBag(Player p, NPC elder) {
        if (!atElder(p, elder) || !Native950HerbloreBag.state(p).valid || !owned(p, Offer.BAG) || Native950QuestExchange.owns(p, HERB_BAG)) return false;
        Object controller = p.getControlerManager().getControler(); io.netty.channel.Channel channel = p.getRealChannel();
        Native950HerbloreBag.State state = Native950HerbloreBag.state(p); WorldTile origin = new WorldTile(p);
        Native950Containers.EquipmentChange change = Native950Skilling.containers(p).prepareItemExchange(new int[0], new int[0], new int[0], new Item[]{new Item(HERB_BAG)});
        if (!p.getControlerManager().canAddInventoryItem(HERB_BAG, 1) || !atElder(p, elder) || !state.unchanged(p)
                || controller != p.getControlerManager().getControler() || channel != p.getRealChannel() || !origin.matches(p)
                || Native950QuestExchange.owns(p, HERB_BAG) || change.commit().moved == 0) return false;
        p.sendMessage("The elder hands you your herb bag."); return true;
    }
    List<Step> shop(Player p, NPC elder) {
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (Offer o : Offer.values()) { labels.add(o.name + " (" + o.cost + ")"); branches.add(steps(perform(() -> { if (atElder(p, elder)) buy(p, o); }))); }
        return steps(pages("Herby Werby Reward Shop - " + Native950CurrencyPouch.available(p, POTENT_HERBS) + " potent herbs", labels, branches, 0));
    }

    static Step pages(String title, List<String> labels, List<List<Step>> branches, int from) {
        List<String> l = new ArrayList<>(); List<List<Step>> b = new ArrayList<>();
        int shown = labels.size() - from > 5 ? 4 : labels.size() - from;
        for (int i = 0; i < shown; i++) { l.add(labels.get(from + i)); b.add(branches.get(from + i)); }
        if (from + shown < labels.size()) { final int next = from + shown; l.add("More..."); b.add(steps(act(() -> steps(pages(title, labels, branches, next))))); }
        return Native950Dnd.menuOf(title, l, b);
    }

    /** Grimy herb ids the herb bag stores (the wiki's "each normal grimy herb"). */
    static final int[] GRIMY = {199, 201, 203, 205, 207, 209, 211, 213, 215, 217, 219, 2485, 3049, 3051, 12174, 14836, 21626, 37975, 48243};
    static int bagCapacity(Player p) { return owned(p, Offer.BAG_UPGRADE) ? 100 : 50; }

    void fillBag(Player p) { Native950HerbloreBag.fill(Native950HerbloreBag.carried(p)); }
    void emptyBag(Player p) { Native950HerbloreBag.withdraw(Native950HerbloreBag.carried(p), -1, true); }
    void inspectBag(Player p) { Native950HerbloreBagUi.open(Native950HerbloreBag.carried(p)); }

    static final class ItemNote {
        final int id; ItemNote(int id) { this.id = id; }
        static ItemNote of(int item) {
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(item);
            int cert = d == null ? -1 : d.getCertId();
            return new ItemNote(cert > 0 && cert != item ? cert : -1);
        }
    }

    // ------------------------------------------------------------------ hooks

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == ELDER) return option == 1 || option == 3;
        return zygomite(n) != null && option == 1;
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() != ELDER) { takeHerb(p, n); return; }
        if (option == 3) { Native950Dnd.talk(p, n, shop(p, n)); return; }
        List<Step> talk = steps(say(ELDER, "Welcome, friend of the forest. Below these roots my kin burn the corruption out of our herbs - but in their frenzy they burn the healthy ones too."),
                say(ELDER, "Save the ancient herbs from their grasp, and burn the corrupt ones yourself. I will reward your help with potent herbs."));
        if (owned(p, Offer.BAG) && Native950Dnd.carried(p, HERB_BAG) == 0 && !bankHas(p, HERB_BAG))
            talk.add(menu("Reclaim your herb bag?", labels("Yes, please.", "No, thanks."),
                    steps(perform(() -> reclaimBag(p, n))), steps()));
        Native950Dnd.talk(p, n, talk);
    }

    static boolean bankHas(Player p, int id) { return p.getBank() != null && p.getBank().getItem(id) != null; }

    public String examineNpc(Player p, NPC n) {
        Zygomite z = zygomite(n);
        if (z == null) return null;
        return n.getName() + (z.carrying == 1 ? " is carrying a healthy ancient herb." : z.carrying == 2 ? " is carrying a corrupt herb." : " isn't carrying anything.");
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option != 1) return false;
        if (o.getId() == SURFACE_ROOTS) return o.matches(SURFACE_ROOTS_TILE);
        if (o.getId() == CAVE_ROOTS) return o.matches(CAVE_ROOTS_TILE);
        if (o.getId() == FIRE) return o.matches(FIRE_TILE);
        return plantAt(o) != null && inCave(o);
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (o.getId() == SURFACE_ROOTS) {
            if (weekPoints(p) >= WEEKLY_POINTS) { p.sendMessage("You've already helped prune the corrupt herbs this week."); return; }
            p.setNextAnimation(new Animation(827)); p.setNextWorldTile(CAVE_ARRIVAL); p.getTemporaryAttributtes().remove(PENALTY); return;
        }
        if (o.getId() == CAVE_ROOTS) { leave(p); p.setNextWorldTile(SURFACE_ARRIVAL); return; }
        if (o.getId() == FIRE) { burn(p); return; }
        pick(p, o);
    }

    /** Herbs never leave the cave; the penalty ends when the player leaves. */
    static void leave(Player p) {
        Item worn = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        if (worn != null && herbIndex(worn.getId()) >= 0) {
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
            p.getEquipment().refresh(Equipment.SLOT_WEAPON);
            p.getAppearence().generateAppearenceData();
        }
        for (int i = 0; i < 4; i++) {
            int a = Native950Dnd.carried(p, ANCIENT_HERB[i]), c = Native950Dnd.carried(p, CORRUPT_HERB[i]);
            if (a > 0) p.getInventory().deleteItem(ANCIENT_HERB[i], a);
            if (c > 0) p.getInventory().deleteItem(CORRUPT_HERB[i], c);
        }
        p.getTemporaryAttributtes().remove(PENALTY);
    }

    public void onLogin(Player p) {
        long stored = Native950Dnd.get(p, "herby.week", Long.MIN_VALUE), now = week();
        if (stored == Long.MIN_VALUE || stored == now || Native950Dnd.get(p, "herby.told", Long.MIN_VALUE) == now) return;
        Native950Dnd.put(p, "herby.told", now);
        p.sendMessage("You can once again aid the ancient Zygomites prune corrupt herbs on Anachronia.");
    }

    public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (inCave(new WorldTile(fromX, fromY, fromPlane)) && !inCave(p)) leave(p);
    }

    public void onLogout(Player p) { if (inCave(p)) leave(p); }

    public boolean handlesItem(Player p, int id, String option) {
        if (herbIndex(id) >= 0) return "Wield".equalsIgnoreCase(option);
        if (id == ANCIENT_SEED) return "Plant".equalsIgnoreCase(option);
        if (id == HERB_BAG) return "Fill".equalsIgnoreCase(option) || "Empty".equalsIgnoreCase(option) || "Inspect".equalsIgnoreCase(option);
        if (id == SMALL_HERBLORE_LAMP || id == SMALL_FIREMAKING_LAMP) return "Rub".equalsIgnoreCase(option);
        return false;
    }

    public void useInventory(Player p, int slot, int id, String option) {
        if (herbIndex(id) >= 0) {
            if (!handsFree(p)) { p.sendMessage("You need both hands free to carry a herb."); return; }
            if (!Native950Dnd.take(p, id, 1)) return;
            wear(p, id);
            return;
        }
        if (id == ANCIENT_SEED) {
            if (!Native950Dnd.take(p, ANCIENT_SEED, 1)) return;
            p.setNextAnimation(new Animation(2291));
            p.setNextWorldTile(SURFACE_ARRIVAL);
            p.sendMessage("You plant the ancient seed and are whisked away to the ancient zygomites.");
            return;
        }
        if (id == HERB_BAG) { Native950HerbloreBag.item(p, slot, option); return; }
        int skill = id == SMALL_HERBLORE_LAMP ? Skills.HERBLORE : Skills.FIREMAKING;
        if (!Native950Dnd.take(p, id, 1)) return;
        double xp = p.getSkills().addNative950RewardXp(skill, Native950XpLamps.reward(skill, p.getSkills().getLevelForXp(skill), 0));
        p.sendMessage(String.format(java.util.Locale.ROOT, "You receive %.1f %s XP from the lamp.", xp, Native950Dnd.skillName(skill)));
    }

    /** A weekly reset token for Herby Werby: another 100 points this week. */
    static void tokenReset(Player p) { Native950Dnd.put(p, "herby.points", 0); Native950DndTrackerVars.refresh(p); }

    public String describe(Player p) {
        StringBuilder b = new StringBuilder("Herby Werby: clusters ");
        for (Plant pl : plants) b.append(pl.corrupt ? 'C' : 'H');
        return b.toString();
    }
}
