package com.rs.game.player.client;

import com.rs.game.Native950InstanceRegion;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The Uncharted Isles (RS3 wiki <i>Uncharted Isles</i>, <i>The Arc</i> "Uncharted Isles"): voyages from the Arc travel
 * map's four "Voyage" buttons - short junket 5 supplies (0-1 special resources), median expedition 12 (2-3), long
 * voyage 20 (3-5), a claimed island 3.
 *
 * <p><b>APPROXIMATION - the island.</b> Retail generates every island's shape. This port has no island generator: every
 * voyage lands on a private instance copied from a real Arc islet (pass 1: the western island of The Islands That Once
 * Were Turtles, 8x8 chunks from chunk 259,1426; PASS 2: one of three islets by voyage size, {@link Shape}), and what is
 * procedural is what the wiki says is random on it - which
 * basic and special resources stand where and how many, what washed ashore, whether a treasure chest lies on the
 * beach. The seed of a voyage fully determines the island, so a claimed island ({@code Plant} a claim island flag) is
 * rebuilt identically for 3 supplies.
 *
 * <p>Contents, from the wiki sections: basic resources (bamboo, salty crablets - an idol crablet very rarely -, tortles,
 * exuberry bushes); special resources ("Up to 3 of those nodes can consist of alaea crablets, golden bamboos, ornate
 * tortles and raw wobbegongs", then mushroom clusters and dead moai with four ancestral springs) with the wiki's
 * stocks (golden bamboo 100, wobbegong spot 100, mushroom cluster 100, alaea crablet 40 each, ancestral spring 75
 * each, exuberry bush 35); items washed ashore (the wiki's list, common/uncommon/rare weighted 6/3/1); a treasure chest
 * (tier 1: 1-2, tier 2: 2-4, tier 3: 4-7 taijitu, stoneberry/stormberry seeds; PASS 2: at the wiki's rates by voyage
 * and tier, and it "will permanently stay open") and, on a claimed island, special resources that "persist for all
 * continued visits, becoming harvestable again after 00:00 (UTC) if depleted". The rowboat (104020 [Use, Bank, Collect,
 * Load Last Preset from, Leave]) banks through the ordinary banker path, "Use" offers the named islands and "Leave"
 * sails back to Waiko. Inhabitant monsters are not placed (their scaling combat is not native).
 */
final class Native950ArcUncharted {
    static final int[] COST = {5, 12, 20, 3};
    static final String[] NAME = {"short junket", "median expedition", "long voyage", "voyage to your claimed island"};
    /**
     * PASS 2: the islets a voyage lands on. The wiki speaks of "Uncharted Isles of the varying sizes", of items washed up
     * "based on the island's size" and of "a large island claimed by a player" (<i>Tortle portal (Uncharted Isles)</i>);
     * retail generates each shape. Three real, unpopulated Arc islets of three sizes stand in for it, one per voyage
     * length (cache map; walkable land measured by a flood fill from the landing): short junket - the western islet of
     * The Islands That Once Were Turtles (377 tiles, pass 1's only template), median expedition - the islet at
     * 1731-1773, 11528-11556 (683 tiles), long voyage - the islet at 2306-2364, 11073-11116 (1,788 tiles). Castaways'
     * islands take the three in turn. A claim keeps the shape it was made on (every pass-1 claim: the turtle islet).
     */
    enum Shape {
        TURTLE("arc-uncharted", 259, 1426, 2086, 11430),
        SANDBAR("arc-uncharted-sandbar", 215, 1438, 1733, 11545),
        LONG_ISLE("arc-uncharted-long", 288, 1383, 2308, 11100);

        /** The copied square's south-west corner and the landing, in the source map. */
        final WorldTile origin, landing;
        final Native950Instances.Template template;
        private List<int[]> land;

        Shape(String name, int chunkX, int chunkY, int landX, int landY) {
            origin = new WorldTile(chunkX * 8, chunkY * 8, 0);
            landing = new WorldTile(landX, landY, 0);
            template = Native950Instances.Template.local(name, new WorldTile(landX - origin.getX(), landY - origin.getY(), 0),
                    Native950Instances.Copy.extended(chunkX, chunkY, 8, 8, 0, 0, 0, 0, 0));
        }

        /** The islet for a voyage size (0 short, 1 median, 2 long). */
        static Shape forSize(int size) { return size <= 0 ? TURTLE : size == 1 ? SANDBAR : LONG_ISLE; }
        static Shape of(int ordinal) { return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : TURTLE; }
    }

    static final int SRC_CX = 259, SRC_CY = 1426;
    static final WorldTile SOURCE_ORIGIN = Shape.TURTLE.origin;
    /** The landing: west turtle island's south-west beach (source 2086,11430). */
    static final WorldTile SOURCE_ENTRY = Shape.TURTLE.landing;
    static final Native950Instances.Template TEMPLATE = Shape.TURTLE.template;

    static final int ROWBOAT = 104020, CHEST_T1 = 104021, CHEST_T2 = 104022, CHEST_T3 = 104023, CLAIM_FLAG = 37778;
    static final int BAMBOO = 104007, GOLDEN_BAMBOO = 104009, BAMBOO_STUMPS = 104010, CLUSTER = 104649, EXUBERRY = 104665, EXUBERRY_EMPTY = 104667, DEAD_MOAI = 104715;
    static final int SALTY_CRABLET = 8932, ALAEA_CRABLET = 8933, IDOL_CRABLET = 8935, TORTLE = 22997, ORNATE_TORTLE = 22999,
            WOBBEGONG_SPOT = 23136, ANCESTRAL_SPRING = 23379;

    /** Special-resource kinds, in the wiki's order: the first four are rolled first ("up to 3"). */
    enum Special { ALAEA, GOLDEN_BAMBOO, ORNATE, WOBBEGONG, MUSHROOMS, ANCESTRAL }
    enum Basic { BAMBOO, SALTY, TORTLES, EXUBERRY }

    /** Washed ashore (wiki table): item, low, high, weight (common 6, uncommon 3, rare 1). */
    static final int[][] WASHED = {
            {37773, 1, 1, 3}, {37770, 1, 1, 3}, {526, 1, 1, 3}, {532, 1, 1, 3}, {1925, 1, 1, 6}, {37744, 1, 1, 3}, {405, 1, 1, 6},
            {37753, 10, 25, 6}, {37753, 100, 500, 1}, {5974, 1, 1, 6}, {37759, 1, 1, 6}, {37734, 1, 1, 3}, {37771, 1, 1, 3},
            {10976, 1, 1, 3}, {407, 1, 1, 6}, {5972, 1, 1, 6}, {37764, 1, 1, 6}, {37766, 1, 1, 6}, {37762, 1, 1, 6}, {37768, 1, 1, 3},
            {37772, 1, 1, 6}, {38602, 1, 1, 6}, {401, 1, 1, 6}, {37776, 1, 1, 3}, {37777, 1, 1, 3}, {1761, 1, 1, 6},
            {37731, 1, 1, 1}, {37758, 1, 1, 1}, {37739, 1, 1, 1}};

    /** One generated island. */
    static final class Plan {
        final long seed; final int kind;
        /** PASS 2: the islet it stands on; whether it is the player's claimed island (its kept stocks, chest and customisations). */
        final Shape shape;
        boolean claimed, chestOpened;
        final Map<Integer, Integer> kept = new HashMap<>();
        final List<int[]> decor = new ArrayList<>();
        final List<int[]> objects = new ArrayList<>();   // {id, lx, ly, stock}
        final List<int[]> npcs = new ArrayList<>();      // {id, lx, ly, stock}
        final List<int[]> ground = new ArrayList<>();    // {item, amount, lx, ly}
        final List<String> specials = new ArrayList<>();
        /** PASS 2: the inhabitant camps placed, and the generator's free tiles / claimed tiles for the voyage's extras. */
        final List<String> camps = new ArrayList<>();
        List<int[]> free; java.util.Set<Long> used;
        int rowboatX, rowboatY;
        /** PASS 2: the castaway ordinal of a castaway's island, or -1. */
        int castaway = -1;
        Plan(long seed, int kind, Shape shape) { this.seed = seed; this.kind = kind; this.shape = shape; }
    }

    /** A live visit: the instance, its plan and every node's remaining stock. */
    static final class Visit {
        final Native950Instances.Instance instance; final Plan plan;
        final Map<Long, Integer> objectStock = new HashMap<>();
        final Map<NPC, Integer> npcStock = new java.util.IdentityHashMap<>();
        final Map<NPC, Long> crabletTimer = new java.util.IdentityHashMap<>();
        /** PASS 2: contract givers summoned by a contract contact (they leave with the islet). */
        final List<NPC> summoned = new ArrayList<>();
        /** PASS 2: each stocked node's key ({@link #nodeKey}) and what it has left, for a claimed island's daily memory. */
        final Map<Long, Integer> objectNode = new HashMap<>();
        final Map<NPC, Integer> npcNode = new java.util.IdentityHashMap<>();
        final Map<Integer, Integer> nodeLeft = new HashMap<>();

        Visit(Native950Instances.Instance instance, Plan plan) { this.instance = instance; this.plan = plan; }
    }

    private static final Map<Player, Visit> VISITS = new WeakHashMap<>();

    private Native950ArcUncharted() { }

    static Visit visit(Player p) {
        Visit v = VISITS.get(p);
        if (v != null && (v.instance.released() || Native950Instances.of(p) != v.instance)) { VISITS.remove(p); return null; }
        return v;
    }

    // ------------------------------------------------------------------ the template's land

    /** Local tiles of the turtle islet (pass 1's template). */
    static List<int[]> land() { return land(Shape.TURTLE); }

    /**
     * Local tiles of a shape's islet that are floor-free and object-free in the source map (computed once per shape).
     * PASS 2: only tiles walkable from the landing count - a copied square can hold a stray tile of other land (the
     * turtle islet's square holds none, so its list is pass 1's).
     */
    static List<int[]> land(Shape shape) {
        synchronized (Shape.class) {
            if (shape.land != null) return shape.land;
            int ox = shape.origin.getX(), oy = shape.origin.getY();
            boolean[][] walk = new boolean[64][64];
            List<int[]> out = new ArrayList<>();
            for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
                int sx = ox + x, sy = oy + y;
                World.getRegion(new WorldTile(sx, sy, 0).getRegionId(), true);
                if (!World.isFloorFree(0, sx, sy, 1)) continue;
                walk[x][y] = true;
                if (World.getObjectWithSlot(new WorldTile(sx, sy, 0), com.rs.game.Region.OBJECT_SLOT_FLOOR) != null) continue;
                if (World.getStandartObject(new WorldTile(sx, sy, 0)) != null) continue;
                out.add(new int[]{x, y});
            }
            boolean[][] reach = new boolean[64][64];
            java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
            int lx = shape.landing.getX() - ox, ly = shape.landing.getY() - oy;
            if (walk[lx][ly]) { reach[lx][ly] = true; queue.add(new int[]{lx, ly}); }
            while (!queue.isEmpty()) {
                int[] t = queue.poll();
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = t[0] + d[0], ny = t[1] + d[1];
                    if (nx < 0 || ny < 0 || nx > 63 || ny > 63 || !walk[nx][ny] || reach[nx][ny]) continue;
                    reach[nx][ny] = true; queue.add(new int[]{nx, ny});
                }
            }
            out.removeIf(t -> !reach[t[0]][t[1]]);
            shape.land = Collections.unmodifiableList(out);
            return shape.land;
        }
    }

    /** Local sea tiles beside the land: where a wobbegong spot can stand. */
    static List<int[]> shore(Shape shape) {
        java.util.Set<Long> landSet = new java.util.HashSet<>();
        for (int[] t : land(shape)) landSet.add(((long) t[0] << 16) | t[1]);
        List<int[]> out = new ArrayList<>();
        for (int x = 1; x < 63; x++) for (int y = 1; y < 63; y++) {
            if (landSet.contains(((long) x << 16) | y)) continue;
            int sx = shape.origin.getX() + x, sy = shape.origin.getY() + y;
            if (World.isFloorFree(0, sx, sy, 1)) continue;
            boolean beside = false;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) beside |= landSet.contains(((long) (x + d[0]) << 16) | (y + d[1]));
            if (beside) out.add(new int[]{x, y});
        }
        return out;
    }

    // ------------------------------------------------------------------ generation

    /** The island for a seed and voyage size, on that size's islet (PASS 2). */
    static Plan generate(long seed, int kind) { return generate(seed, kind, Shape.forSize(kind == 3 ? 2 : kind)); }

    static Plan generate(long seed, int kind, Shape shape) {
        Plan plan = new Plan(seed, kind, shape);
        Random r = new Random(seed);
        List<int[]> free = new ArrayList<>(land(shape));
        int ex = shape.template.entry().getX(), ey = shape.template.entry().getY();
        free.removeIf(t -> Math.abs(t[0] - ex) <= 2 && Math.abs(t[1] - ey) <= 2);
        Collections.shuffle(free, r);
        java.util.Set<Long> used = new java.util.HashSet<>();
        // rowboat: the closest free land to the landing
        int[] boat = null;
        for (int[] t : land(shape)) if (Math.abs(t[0] - ex) + Math.abs(t[1] - ey) >= 3 && !boatCovers(t, ex, ey) && (boat == null || Math.abs(t[0] - ex) + Math.abs(t[1] - ey) < Math.abs(boat[0] - ex) + Math.abs(boat[1] - ey))) boat = t;
        plan.rowboatX = boat[0]; plan.rowboatY = boat[1];
        claim(used, boat[0], boat[1], 2);
        // special resources: short 0-1, median 2-3, long 3-5 (the travel map's tooltips)
        int size = kind == 3 ? 2 : kind;
        int specials = size == 0 ? r.nextInt(2) : size == 1 ? 2 + r.nextInt(2) : 3 + r.nextInt(3);
        List<Special> first = new ArrayList<>(java.util.Arrays.asList(Special.ALAEA, Special.GOLDEN_BAMBOO, Special.ORNATE, Special.WOBBEGONG));
        List<Special> chosen = new ArrayList<>();
        for (int i = 0; i < specials; i++) {
            if (i < 3) chosen.add(first.get(r.nextInt(first.size())));
            else chosen.add(r.nextBoolean() ? Special.MUSHROOMS : Special.ANCESTRAL);
        }
        for (Special s : chosen) place(plan, s, free, used, r);
        // basic resources: two to four kinds
        List<Basic> basics = new ArrayList<>(java.util.Arrays.asList(Basic.values()));
        Collections.shuffle(basics, r);
        for (int i = 0, n = 2 + r.nextInt(3); i < n; i++) place(plan, basics.get(i), free, used, r);
        // washed ashore: 4 / 7 / 10 items by voyage size
        int total = 0; for (int[] w : WASHED) total += w[3];
        for (int i = 0, n = 4 + 3 * size; i < n; i++) {
            int[] tile = take(free, used, 0); if (tile == null) break;
            int pick = r.nextInt(total), at = 0;
            for (int[] w : WASHED) { at += w[3]; if (pick < at) {
                int amount = w[1] + (w[2] > w[1] ? r.nextInt(w[2] - w[1] + 1) : 0);
                if (w[0] == 37753 && w[1] >= 100) amount = amount / 10 * 10;
                plan.ground.add(new int[]{w[0], amount, tile[0], tile[1]}); break; } }
        }
        // orokami: "One or two orokami can spawn on an island of any size" (kind by the wiki's spawn chances)
        for (int i = 0, n = 1 + r.nextInt(2); i < n; i++) {
            int[] tile = take(free, used, 1); if (tile == null) break;
            int pick = r.nextInt(100), at = 0, spirit = 0;
            for (int k = 0; k < Native950ArcKami.SPAWN_WEIGHT.length; k++) { at += Native950ArcKami.SPAWN_WEIGHT[k]; if (pick < at) { spirit = k; break; } }
            plan.npcs.add(new int[]{Native950ArcKami.FIRST_OROKAMI + spirit, tile[0], tile[1], 0});
        }
        // treasure chest (PASS 2: the wiki's rates by voyage and tier)
        int chest = chestTier(r, size);
        if (chest > 0) {
            int[] tile = take(free, used, 1);
            if (tile != null) plan.objects.add(new int[]{chest, tile[0], tile[1], 1});
        }
        // PASS 2: the inhabitants' camps (after everything pass 1 drew, so a claimed seed keeps its resources)
        plan.free = free; plan.used = used;
        Native950ArcInhabitants.place(plan, Native950ArcInhabitants.camps(r, size, null), free, used, r);
        return plan;
    }

    /**
     * PASS 2: the chest a voyage's island holds, or 0 - RS3 wiki <i>Treasure chest (Uncharted Isles)</i> "Chances to
     * appear" (Mod Shauny's published rates), per 100 voyages: short 1 large / 5 medium / 5 small, median 2 / 6 / 13,
     * long 6 / 9 / 17 (large = tier 3 ... small = tier 1: the table's average taijitu per voyage, 0.28 / 0.485 / 0.855,
     * is exactly those rates times the tiers' 5.5 / 3 / 1.5).
     */
    static final int[][] CHEST_PER_100 = {{1, 5, 5}, {2, 6, 13}, {6, 9, 17}};

    static int chestTier(Random r, int size) {
        int[] odds = CHEST_PER_100[Math.max(0, Math.min(2, size))];
        int roll = r.nextInt(100);
        if (roll < odds[0]) return CHEST_T3;
        if (roll < odds[0] + odds[1]) return CHEST_T2;
        return roll < odds[0] + odds[1] + odds[2] ? CHEST_T1 : 0;
    }

    /** PASS 2: a stocked node's key on its island: NPC flag, local x, local y. */
    static int nodeKey(boolean npc, int lx, int ly) { return (npc ? 1 << 16 : 0) | (lx << 8) | ly; }

    /** PASS 2: a cluster of up to {@code n} free tiles (the inhabitants' camps, contract features). */
    static List<int[]> clusterOf(List<int[]> free, java.util.Set<Long> used, int n) { return cluster(free, used, n); }
    static int[] takeTile(List<int[]> free, java.util.Set<Long> used, int spacing) { return take(free, used, spacing); }

    private static void claim(java.util.Set<Long> used, int x, int y, int radius) {
        for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) used.add(((long) (x + dx) << 16) | (y + dy));
    }

    private static int[] take(List<int[]> free, java.util.Set<Long> used, int spacing) {
        for (int[] t : free) if (!used.contains(((long) t[0] << 16) | t[1])) { claim(used, t[0], t[1], spacing); return t; }
        return null;
    }

    /** A cluster of {@code n} tiles near one anchor. */
    private static List<int[]> cluster(List<int[]> free, java.util.Set<Long> used, int n) {
        int[] anchor = take(free, used, 1);
        List<int[]> out = new ArrayList<>();
        if (anchor == null) return out;
        out.add(anchor);
        for (int[] t : free) {
            if (out.size() >= n) break;
            long key = ((long) t[0] << 16) | t[1];
            if (used.contains(key) || Math.abs(t[0] - anchor[0]) > 4 || Math.abs(t[1] - anchor[1]) > 4) continue;
            claim(used, t[0], t[1], 1); out.add(t);
        }
        return out;
    }

    private static void place(Plan plan, Object kind, List<int[]> free, java.util.Set<Long> used, Random r) {
        if (kind == Special.ALAEA) { for (int[] t : cluster(free, used, 5)) plan.npcs.add(new int[]{ALAEA_CRABLET, t[0], t[1], 40}); plan.specials.add("alaea crablets"); }
        else if (kind == Special.GOLDEN_BAMBOO) { int[] t = take(free, used, 1); if (t != null) { plan.objects.add(new int[]{GOLDEN_BAMBOO, t[0], t[1], 100}); plan.specials.add("golden bamboo"); } }
        else if (kind == Special.ORNATE) { for (int[] t : cluster(free, used, 5)) plan.npcs.add(new int[]{ORNATE_TORTLE, t[0], t[1], 0}); plan.specials.add("ornate tortles"); }
        else if (kind == Special.WOBBEGONG) {
            List<int[]> sea = shore(plan.shape); Collections.shuffle(sea, r);
            for (int[] t : sea) { long key = ((long) t[0] << 16) | t[1]; if (used.contains(key)) continue; claim(used, t[0], t[1], 1); plan.npcs.add(new int[]{WOBBEGONG_SPOT, t[0], t[1], 100}); plan.specials.add("wobbegong"); break; }
        }
        else if (kind == Special.MUSHROOMS) { int[] t = take(free, used, 1); if (t != null) { plan.objects.add(new int[]{CLUSTER, t[0], t[1], 100}); plan.specials.add("a mushroom cluster"); } }
        else if (kind == Special.ANCESTRAL) {
            List<int[]> c = cluster(free, used, 5);
            if (!c.isEmpty()) { plan.objects.add(new int[]{DEAD_MOAI, c.get(0)[0], c.get(0)[1], 0}); for (int i = 1; i < c.size(); i++) plan.npcs.add(new int[]{ANCESTRAL_SPRING, c.get(i)[0], c.get(i)[1], 75}); plan.specials.add("a dead moai"); }
        }
        else if (kind == Basic.BAMBOO) for (int[] t : cluster(free, used, 3 + r.nextInt(3))) plan.objects.add(new int[]{BAMBOO, t[0], t[1], 0});
        else if (kind == Basic.SALTY) for (int[] t : cluster(free, used, 4)) plan.npcs.add(new int[]{r.nextInt(100) == 0 ? IDOL_CRABLET : SALTY_CRABLET, t[0], t[1], 0});
        else if (kind == Basic.TORTLES) for (int[] t : cluster(free, used, 5)) plan.npcs.add(new int[]{TORTLE, t[0], t[1], 0});
        else if (kind == Basic.EXUBERRY) for (int[] t : cluster(free, used, 2)) plan.objects.add(new int[]{EXUBERRY, t[0], t[1], 35});
    }

    // ------------------------------------------------------------------ voyages

    /** From the travel map (or the rowboat): pays the supplies and lands on a new (or the claimed) island. */
    static boolean voyage(Player p, int kind) { return voyage(p, kind, new Random().nextLong()); }

    static boolean voyage(Player p, int kind, long seed) {
        Native950ArcState s = Native950ArcState.get(p);
        if (kind == 3 && s.claimSeed == 0) { p.sendMessage("You have not claimed an uncharted island. Plant a claim island flag on one first."); return false; }
        if (s.supplies < COST[kind]) { p.sendMessage("A " + NAME[kind] + " needs " + COST[kind] + " supplies; you have " + s.supplies + ". Rosie in Waiko market sells them."); return false; }
        String refusal = Native950ArcTravel.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (Native950Instances.of(p) != null) {
            Visit old = visit(p);
            if (old == null) { p.sendMessage("Leave your current instance first."); return false; }
            Native950Instances.leave(p);
            VISITS.remove(p);
        }
        long useSeed = kind == 3 ? s.claimSeed : seed;
        int size = kind == 3 ? s.claimKind : kind;
        Plan plan = kind == 3 ? generate(useSeed, size, Shape.of(s.claimShape)) : generate(useSeed, size);
        if (kind == 3) claimed(s, plan);
        Native950ArcIsleFeatures.forContract(p, plan); // PASS 2: the active contract's camp or contract-only features
        if (land(p, plan) == null) return false;
        s = Native950ArcState.get(p); s.supplies -= COST[kind]; s.save(p);
        p.sendMessage("Your crew sets out on a " + NAME[kind] + (plan.specials.isEmpty() ? "." : " and spots " + String.join(", ", plan.specials) + " on the island."));
        return true;
    }

    /**
     * PASS 2: what the claimed island remembers - "The daily rare resources found on a claimed island never change";
     * its special resources "persist for all continued visits, becoming harvestable again after 00:00 (UTC) if
     * depleted"; an opened chest "will permanently stay open"; its customisations stand where they were placed.
     */
    static void claimed(Native950ArcState s, Plan plan) {
        plan.claimed = true;
        plan.chestOpened = s.claimChestOpened;
        if (s.claimStockDay == Native950ArcState.today()) plan.kept.putAll(s.claimStock);
        for (int[] d : s.decor) plan.decor.add(d.clone());
    }

    /** PASS 2: whether the 4x2 rowboat (104020) standing at {@code t} would cover the landing (the instance refuses a
     *  blocked entry; the turtle islet's boat never did, so its claims keep their layout). */
    static boolean boatCovers(int[] t, int ex, int ey) { return ex >= t[0] && ex <= t[0] + 3 && ey >= t[1] && ey <= t[1] + 1; }

    /** PASS 2: a node's stock for this visit (what a claimed island kept today, else the plan's). */
    private static int stockFor(Plan plan, boolean npc, int[] node) {
        if (npc || node[0] != CHEST_T1 && node[0] != CHEST_T2 && node[0] != CHEST_T3) {
            Integer kept = plan.kept.get(nodeKey(npc, node[1], node[2]));
            return kept == null ? node[3] : Math.max(0, Math.min(node[3], kept));
        }
        return plan.chestOpened ? 0 : node[3];
    }

    /** PASS 2: enters the islet instance for {@code plan} and places everything on it (voyages and castaway islands). */
    static Visit land(Player p, Plan plan) {
        Native950Instances.Instance instance;
        try {
            instance = Native950Instances.enter(p, plan.shape.template, region -> decorate(region, plan));
        } catch (RuntimeException full) {
            p.sendMessage("The seas are too crowded to find an island right now.");

            return null;
        }
        Visit v = new Visit(instance, plan);
        for (int[] o : plan.objects) if (o[3] > 0) {
            long at = key(instance.localTile(o[1], o[2], 0));
            int left = stockFor(plan, false, o), node = nodeKey(false, o[1], o[2]);
            v.objectStock.put(at, left); v.objectNode.put(at, node); v.nodeLeft.put(node, left);
        }
        int combat = Native950ArcInhabitants.combatLevel(p);
        for (int[] n : plan.npcs) {
            int left = n[3] > 0 ? stockFor(plan, true, n) : 0, node = nodeKey(true, n[1], n[2]);
            if (n[3] > 0 && left <= 0) { v.nodeLeft.put(node, 0); continue; } // exhausted today on the claimed island
            // PASS 2: a stock of -1 marks an inhabitant, built for this player's combat level
            NPC npc = n[3] < 0 ? instance.spawn(n[0], new WorldTile(plan.shape.origin.getX() + n[1], plan.shape.origin.getY() + n[2], 0), Native950ArcInhabitants.profile(n[0], combat))
                    : instance.spawnLocal(n[0], n[1], n[2], 0);
            if (n[3] > 0) { v.npcStock.put(npc, left); v.npcNode.put(npc, node); v.nodeLeft.put(node, left); }
        }

        Native950ArcBirds.landed(plan, instance); // PASS 2: an uncharted isle's bird on its days
        for (int[] g : plan.ground)
            World.addGroundItem(new Item(g[0], g[1]), instance.localTile(g[2], g[3], 0), p, true, 360000);

        VISITS.put(p, v);
        return v;
    }

    /**
     * PASS 2: a castaway's hidden island (wiki island pages): the islet with the castaway beside the landing and, by
     * island, "a procedurally-generated amount of bamboo trees and tortles" (an ornate tortle rarely among them), two
     * bamboo trees, one bamboo tree and one set of stumps that never grow, or nothing else. The seed is the castaway's,
     * so every visit is the same island; it cannot be claimed.
     */
    static Plan castawayPlan(Native950ArcCastaways.Castaway c) {
        long seed = 0x43415354L * 31 + c.ordinal();
        Shape shape = Shape.values()[c.ordinal() % Shape.values().length];
        Plan plan = new Plan(seed, 0, shape);
        plan.castaway = c.ordinal();
        Random r = new Random(seed);
        List<int[]> free = new ArrayList<>(land(shape));
        int ex = shape.template.entry().getX(), ey = shape.template.entry().getY();
        java.util.Set<Long> used = new java.util.HashSet<>();
        int[] boat = null;
        for (int[] t : land(shape)) if (Math.abs(t[0] - ex) + Math.abs(t[1] - ey) >= 3 && !boatCovers(t, ex, ey) && (boat == null || Math.abs(t[0] - ex) + Math.abs(t[1] - ey) < Math.abs(boat[0] - ex) + Math.abs(boat[1] - ey))) boat = t;
        plan.rowboatX = boat[0]; plan.rowboatY = boat[1];
        claim(used, boat[0], boat[1], 2);
        claim(used, ex, ey, 1);
        // the castaway(s) a few steps up the beach
        List<int[]> near = new ArrayList<>(free);
        near.sort((a, b) -> Integer.compare(Math.abs(a[0] - ex) + Math.abs(a[1] - ey), Math.abs(b[0] - ex) + Math.abs(b[1] - ey)));
        for (int npc : c.npcs) { int[] t = take(near, used, 1); if (t != null) plan.npcs.add(new int[]{npc, t[0], t[1], 0}); }
        Collections.shuffle(free, r);
        if (c.layout == Native950ArcCastaways.BAMBOO_AND_TORTLES) {
            place(plan, Basic.BAMBOO, free, used, r);
            for (int[] t : cluster(free, used, 3 + r.nextInt(3))) plan.npcs.add(new int[]{r.nextInt(20) == 0 ? ORNATE_TORTLE : TORTLE, t[0], t[1], 0});
        } else if (c.layout == Native950ArcCastaways.TWO_BAMBOO || c.layout == Native950ArcCastaways.BAMBOO_AND_STUMPS) {
            int[] a = take(free, used, 1), b = take(free, used, 1);
            if (a != null) plan.objects.add(new int[]{BAMBOO, a[0], a[1], 0});
            if (b != null) plan.objects.add(new int[]{c.layout == Native950ArcCastaways.TWO_BAMBOO ? BAMBOO : BAMBOO_STUMPS, b[0], b[1], 0});
        }
        return plan;
    }

    /** Sails to a castaway's island (the treasure map needs no supplies). */
    static boolean castaway(Player p, Native950ArcCastaways.Castaway c) {
        String refusal = Native950ArcTravel.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (Native950Instances.of(p) != null) {
            Visit old = visit(p);
            if (old == null) { p.sendMessage("Leave your current instance first."); return false; }
            Native950Instances.leave(p);
            VISITS.remove(p);
        }
        if (land(p, castawayPlan(c)) == null) return false;
        p.sendMessage("Following the treasure map, your crew finds " + c.island + ".");
        return true;
    }

    static long key(WorldTile t) { return ((long) t.getPlane() << 40) | ((long) t.getX() << 20) | t.getY(); }

    /** Build-time scenery: the rowboat, special nodes, bushes, bamboo and the chest, part of the scene the client receives. */
    static void decorate(Native950InstanceRegion region, Plan plan) {
        int baseX = (region.getRegionId() >> 8) * 64, baseY = (region.getRegionId() & 255) * 64;
        region.spawnPreparedReplacement(new WorldObject(ROWBOAT, 10, 0, baseX + plan.rowboatX, baseY + plan.rowboatY, 0));
        for (int[] o : plan.objects) region.spawnPreparedReplacement(new WorldObject(o[3] > 0 && stockFor(plan, false, o) <= 0 ? spent(o[0]) : o[0], 10, 0, baseX + o[1], baseY + o[2], 0));
        // PASS 2: the claimed island's customisations and flag
        for (int[] d : plan.decor) region.spawnPreparedReplacement(new WorldObject(d[0], 10, d[3], baseX + d[1], baseY + d[2], 0));
    }

    /** PASS 2: how a node looks once spent: opened chests (the next locs' models), cut golden bamboo, bare bushes. */
    static int spent(int id) {
        switch (id) {
            case CHEST_T1: case CHEST_T2: case CHEST_T3: return id + 3;
            case GOLDEN_BAMBOO: return BAMBOO_STUMPS;
            case EXUBERRY: return EXUBERRY_EMPTY;
            default: return id;
        }
    }

    /** PASS 2: records what a claimed island's node has left today. */
    private static void remember(Player p, Visit v, Integer node, int left) {
        if (node == null) return;
        v.nodeLeft.put(node, left);
        if (!v.plan.claimed) return;
        Native950ArcState s = Native950ArcState.get(p);
        int today = Native950ArcState.today();
        if (s.claimStockDay != today) { s.claimStock.clear(); s.claimStockDay = today; }
        s.claimStock.put(node, left); s.save(p);
    }

    // ------------------------------------------------------------------ node stock and interactions

    /** Takes one unit from an object node's stock; true while stock remains after the take (or it has none). */
    static boolean takeObject(Player p, WorldObject o) {
        Visit v = visit(p);
        if (v == null) return true;
        Integer left = v.objectStock.get(key(o));
        if (left == null) return true;
        if (left <= 1) { v.objectStock.put(key(o), 0); remember(p, v, v.objectNode.get(key(o)), 0); return false; }
        v.objectStock.put(key(o), left - 1);
        remember(p, v, v.objectNode.get(key(o)), left - 1);
        return true;
    }

    static int objectStock(Player p, WorldObject o) {
        Visit v = visit(p);
        Integer left = v == null ? null : v.objectStock.get(key(o));
        return left == null ? Integer.MAX_VALUE : left;
    }

    /** Takes one unit from an NPC node; removes the NPC (depleted) when its stock runs out. */
    static boolean takeNpc(Player p, NPC n) {
        Visit v = visit(p);
        if (v == null) return true;
        Integer left = v.npcStock.get(n);
        if (left == null) return true;
        if (left <= 1) { v.npcStock.remove(n); v.instance.remove(n); remember(p, v, v.npcNode.get(n), 0); return false; }
        v.npcStock.put(n, left - 1);
        remember(p, v, v.npcNode.get(n), left - 1);
        return true;
    }

    /** Salty crablets "can be mined for a maximum of 5 minutes and 30 seconds. Each crablet has its own timer". */
    static boolean crabletExpired(Player p, NPC n) {
        Visit v = visit(p);
        if (v == null || n.getId() != SALTY_CRABLET) return false;
        long now = Native950ArcState.clock.getAsLong();
        Long started = v.crabletTimer.get(n);
        if (started == null) { v.crabletTimer.put(n, now); return false; }
        if (now - started < 330_000L) return false;
        v.instance.remove(n);
        return true;
    }

    static boolean handlesObject(WorldObject o, int option) {
        int id = o.getId();
        return id == ROWBOAT && (option == 1 || option == 5) || (id == CHEST_T1 || id == CHEST_T2 || id == CHEST_T3) && option == 1;
    }

    static void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == ROWBOAT && option == 5) { leave(p); return; }
        if (id == ROWBOAT) { rowboatMenu(p); return; }
        openChest(p, o);
    }

    static void rowboatMenu(Player p) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
            labels.add("Sail to Waiko."); branches.add(steps(perform(() -> leave(p))));
            labels.add("Another " + NAME[1] + " (12 supplies)."); branches.add(steps(perform(() -> voyage(p, 1))));
            labels.add("Another " + NAME[2] + " (20 supplies)."); branches.add(steps(perform(() -> voyage(p, 2))));
            labels.add("Stay here."); branches.add(steps(END));
            return steps(menu("The rowboat", labels.toArray(new String[0]), branches.toArray(new List[0])));
        }, () -> visit(p) != null));
    }

    /** PASS 2: off the island to wherever the voyage started (the house's one-way door). */
    static void depart(Player p) {
        VISITS.remove(p);
        Native950Instances.leave(p);
    }

    static void leave(Player p) {
        Visit v = visit(p);
        if (v == null) return;

        VISITS.remove(p);
        WorldTile to = Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO);
        Native950Instances.leave(p);
        p.setNextWorldTile(new WorldTile(to));
        p.sendMessage("You row back to Sarim's Revenge and sail to Waiko.");
    }

    static void openChest(Player p, WorldObject o) {
        Visit v = visit(p);
        if (v == null) return;
        Integer left = v.objectStock.get(key(o));
        if (left != null && left <= 0) { p.sendMessage("The chest is empty."); return; }
        java.util.concurrent.ThreadLocalRandom r = java.util.concurrent.ThreadLocalRandom.current();
        int tier = o.getId() == CHEST_T1 ? 1 : o.getId() == CHEST_T2 ? 2 : 3;
        int taijitu = tier == 1 ? 1 + r.nextInt(2) : tier == 2 ? 2 + r.nextInt(3) : 4 + r.nextInt(4);
        Native950ArcChimes.grantTaijitu(p, taijitu);
        String extra = "";
        if (r.nextInt(8) == 0 && Native950Skilling.giveItem(p, 38648, 1)) extra = " and a stoneberry seed";
        else if (r.nextInt(30) == 0 && Native950Skilling.giveItem(p, 38649, 1)) extra = " and a stormberry seed";
        v.objectStock.put(key(o), 0);
        // PASS 2: "Once a treasure chest has been opened it will permanently stay open, even if players were to visit the
        // isle again; claiming an isle with an opened treasure chest on it will not allow the chest to be opened again."
        World.removeObject(o);
        World.spawnObject(new WorldObject(spent(o.getId()), o.getType(), o.getRotation(), o));
        v.plan.chestOpened = true;
        Native950ArcState s = Native950ArcState.get(p);
        if (v.plan.claimed) { s.claimChestOpened = true; s.save(p); }
        p.sendMessage("You find " + taijitu + " taijitu" + extra + " in the chest.");
    }

    /** "Plant" on a claim island flag while on an uncharted isle: this island becomes the player's claimed island. */
    static boolean plantFlag(Player p, int slot) {
        Visit v = visit(p);
        if (v == null) { p.sendMessage("You can only claim an uncharted island."); return false; }
        if (v.plan.castaway >= 0) { p.sendMessage("This island is already somebody's home."); return false; }

        if (v.plan.claimed) { p.sendMessage("You have already claimed this island."); return false; }
        int[] at = Native950ArcIsland.spot(p, v, Native950ArcIsland.FLAG_LOC);
        if (at == null) { p.sendMessage("There's no room to plant the flag here."); return false; }
        if (!Native950Skilling.exchangeSlot(p, slot, CLAIM_FLAG, 1, new Item[0])) return false;
        Native950ArcState s = Native950ArcState.get(p);
        s.claimSeed = v.plan.seed == 0 ? 1 : v.plan.seed; s.claimKind = v.plan.kind == 3 ? s.claimKind : v.plan.kind;
        // PASS 2: the claim keeps its islet, its opened chest and today's depletion; "All customisations on previously
        // claimed uncharted isles are lost if they are not reclaimed when the player claims a new uncharted isle."
        s.claimShape = v.plan.shape.ordinal();
        s.claimChestOpened = v.plan.chestOpened;

        s.claimStock.clear(); s.claimStockDay = Native950ArcState.today();
        for (Map.Entry<Integer, Integer> e : v.nodeLeft.entrySet()) s.claimStock.put(e.getKey(), e.getValue());
        s.decor.clear();
        s.decor.add(new int[]{Native950ArcIsland.FLAG_LOC, at[0], at[1], 0});
        s.save(p);
        v.plan.claimed = true; v.plan.decor.clear(); v.plan.decor.addAll(s.decor);
        World.spawnObject(new WorldObject(Native950ArcIsland.FLAG_LOC, 10, 0, v.instance.localTile(at[0], at[1], p.getPlane())));
        p.sendMessage("You plant the flag and claim this island. Your crew can bring you back here for 3 supplies.");
        return true;
    }

    static final int RAW_WOBBEGONG = 37768;
    private static final Map<Player, Integer> WOBBEGONG_HELD = new WeakHashMap<>();

    /**
     * PASS 2: the wobbegong spot is fished through the native Fishing tables, which know no stock: each raw wobbegong
     * caught beside it takes one of the spot's 100 (the island's special-resource stock, remembered on a claimed isle).
     */
    static void playerTick(Player p) {
        Visit v = visit(p);
        int held = v == null ? -1 : p.getInventory().getAmountOf(RAW_WOBBEGONG);
        Integer before = held < 0 ? WOBBEGONG_HELD.remove(p) : WOBBEGONG_HELD.put(p, held);
        if (v == null || before == null || held <= before || p.getActionManager().getAction() == null) return;
        NPC spot = null;
        for (NPC n : v.npcStock.keySet()) if (n.getId() == WOBBEGONG_SPOT && !n.hasFinished() && n.withinDistance(p, 3) && (spot == null || n.getDistance(p) < spot.getDistance(p))) spot = n;
        for (int i = before; spot != null && i < held; i++) if (!takeNpc(p, spot)) { p.getActionManager().forceStop(); p.sendMessage("The wobbegong have been fished out for today."); break; }
    }


    /** A caught orokami leaves its island for good; true when the NPC belonged to a live uncharted isle. */
    static boolean forgetKami(NPC n) {
        for (Visit v : new ArrayList<>(VISITS.values()))
            if (v.instance.npcs().contains(n)) { v.instance.remove(n); return true; }
        return false;
    }
}
