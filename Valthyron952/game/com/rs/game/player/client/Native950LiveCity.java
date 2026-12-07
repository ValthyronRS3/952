package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;

import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;

/**
 * The populated cities: where real players bank, skill, fight, shop and hang around, plus a walking
 * network built from live collision so simulated players can cross a whole town (the shared route finder
 * only sees 64 tiles) and open the doors and gates that stand in the way. Coordinates come from the
 * paired-cache surveys in temp/livebots/out (city-*.tsv, area-*.tsv, targets.tsv, area-targets.tsv,
 * area-objects.tsv); every site is re-resolved against live objects and NPCs, and a site no bot can reach
 * is reported and left out rather than trusted. A city lives on one plane (Prifddinas is plane 1).
 */
final class Native950LiveCity {
    static final int LUMBRIDGE = 0, VARROCK = 1, FALADOR = 2, EDGEVILLE = 3, DRAYNOR = 4, ALKHARID = 5,
            YANILLE = 6, ARDOUGNE = 7, SEERS = 8, CATHERBY = 9, PRIFDDINAS = 10, TAVERLEY = 11, BURTHORPE = 12,
            CANIFIS = 13, PORT_SARIM = 14, FORT_FORINTHRY = 15;
    static final int COUNT = 16;

    /**
     * BANKER is a bank run by an NPC with no booth object (Copperpot at Fort Forinthry); FLAX is a field of
     * pickable plants; PORTABLES is a patch of ground where players deploy portable skilling stations.
     */
    enum Kind { BANK, BANKER, GE, HANGOUT, TREES, ROCKS, FISH, FLAX, FURNACE, ANVIL, RANGE, PORTABLES, FIGHT, PICKPOCKET,
        STALL, SHOP, VISIT, LANDMARK, EXIT, FIRE_LANE, SHEEP }

    static final class Site {
        final Kind kind; final String label; final int x, y, radius; final String[] names; final String[] tags;
        int skill = -1, level = 1, weight = 10, plane;
        /** Resolved stand tiles (banks, hangouts) and resource objects (trees, rocks, stations). */
        final List<WorldTile> stands = new ArrayList<>();
        /** Every reachable stand tile; {@link #stands} is this minus tiles a banker NPC is standing beside. */
        final List<WorldTile> allStands = new ArrayList<>();
        final List<WorldObject> objects = new ArrayList<>();
        boolean usable = true;
        Site(Kind kind, String label, int x, int y, int radius, String[] names, String[] tags) {
            this.kind = kind; this.label = label; this.x = x; this.y = y; this.radius = radius; this.names = names; this.tags = tags;
        }
        Site skill(int skill, int level) { this.skill = skill; this.level = level; return this; }
        Site weight(int weight) { this.weight = weight; return this; }
        WorldTile centre() { return new WorldTile(x, y, plane); }
        boolean named(String name) { if (name == null) return false; for (String n : names) if (n.equalsIgnoreCase(name)) return true; return false; }
        boolean tagged(String tag) { if (label.equalsIgnoreCase(tag)) return true; for (String t : tags) if (t.equalsIgnoreCase(tag)) return true; return false; }
        @Override public String toString() { return kind + ":" + label + "@" + x + "," + y; }
    }

    final int id, x0, y0, x1, y1, baseTarget, plane;
    /** The word a question uses for this place ("seers", "prif", "fort", ...). */
    final String name, key;
    final WorldTile lodestone;
    final List<Site> sites = new ArrayList<>();
    Nav nav;

    private Native950LiveCity(int id, String name, int x0, int y0, int x1, int y1, WorldTile lodestone, int baseTarget) {
        this(id, name, name.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "").replace("village", ""), x0, y0, x1, y1, 0, lodestone, baseTarget);
    }
    private Native950LiveCity(int id, String name, String key, int x0, int y0, int x1, int y1, int plane, WorldTile lodestone, int baseTarget) {
        this.id = id; this.name = name; this.key = key; this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1;
        this.plane = plane; this.lodestone = lodestone; this.baseTarget = baseTarget;
    }
    boolean contains(WorldTile t) { return t.getPlane() == plane && t.getX() >= x0 && t.getX() <= x1 && t.getY() >= y0 && t.getY() <= y1; }
    private Site site(Kind kind, String label, int x, int y, int radius, String... names) {
        Site s = new Site(kind, label, x, y, radius, names, new String[0]);
        s.plane = plane; sites.add(s); return s;
    }
    private Site place(Kind kind, String label, int x, int y, int radius, String[] tags, String... names) {
        Site s = new Site(kind, label, x, y, radius, names, tags);
        s.plane = plane; sites.add(s); return s;
    }
    /** Banks of either sort (booths/chests, or an NPC banker). */
    List<Site> banks() { List<Site> out = sites(Kind.BANK); out.addAll(sites(Kind.BANKER)); return out; }
    Site pickBank(Random random) { Site s = pick(Kind.BANK, random); return s != null ? s : pick(Kind.BANKER, random); }
    Site nearestBank(WorldTile from) {
        Site best = null; int bestD = Integer.MAX_VALUE;
        for (Site s : banks()) { int d = Math.max(Math.abs(s.x - from.getX()), Math.abs(s.y - from.getY())); if (d < bestD) { bestD = d; best = s; } }
        return best;
    }
    private static String[] tags(String... tags) { return tags; }

    List<Site> sites(Kind kind) {
        List<Site> out = new ArrayList<>();
        for (Site s : sites) if (s.kind == kind && s.usable) out.add(s);
        return out;
    }
    Site pick(Kind kind, Random random) {
        List<Site> list = sites(kind);
        if (list.isEmpty()) return null;
        int total = 0; for (Site s : list) total += s.weight;
        int roll = random.nextInt(Math.max(1, total));
        for (Site s : list) { roll -= s.weight; if (roll < 0) return s; }
        return list.get(0);
    }
    Site nearest(Kind kind, WorldTile from) {
        Site best = null; int bestD = Integer.MAX_VALUE;
        for (Site s : sites(kind)) { int d = Math.max(Math.abs(s.x - from.getX()), Math.abs(s.y - from.getY())); if (d < bestD) { bestD = d; best = s; } }
        return best;
    }
    /** A site whose label or tag matches a question's place keyword, nearest to the asker. */
    Site answer(String tag, WorldTile from) {
        Site best = null; int bestD = Integer.MAX_VALUE;
        for (Site s : sites) {
            if (!s.usable || !s.tagged(tag)) continue;
            int d = Math.max(Math.abs(s.x - from.getX()), Math.abs(s.y - from.getY()));
            if (d < bestD) { bestD = d; best = s; }
        }
        return best;
    }

    // ------------------------------------------------------------------ the cities

    static List<Native950LiveCity> all() {
        return Collections.unmodifiableList(Arrays.asList(lumbridge(), varrock(), falador(), edgeville(), draynor(), alKharid(),
                yanille(), ardougne(), seers(), catherby(), prifddinas(), taverley(), burthorpe(), canifis(), portSarim(), fortForinthry()));
    }

    private static Native950LiveCity lumbridge() {
        Native950LiveCity c = new Native950LiveCity(LUMBRIDGE, "Lumbridge", 3138, 3140, 3272, 3312, new WorldTile(3233, 3221, 0), 34);
        c.place(Kind.BANK, "bank", 3215, 3257, 2, tags("bank", "chest"), "Bank chest");
        c.place(Kind.HANGOUT, "lodestone", 3230, 3219, 3, tags("lodestone")).weight(14);
        c.place(Kind.HANGOUT, "castle", 3222, 3219, 3, tags("castle")).weight(12);
        c.place(Kind.HANGOUT, "bank chest", 3216, 3253, 3, tags()).weight(10);
        c.place(Kind.HANGOUT, "market", 3209, 3258, 3, tags("market")).weight(6);
        c.place(Kind.HANGOUT, "church yard", 3240, 3214, 3, tags()).weight(3);
        c.site(Kind.TREES, "west trees", 3188, 3232, 10, "Tree").skill(8, 1).weight(10);
        c.site(Kind.TREES, "oaks", 3160, 3240, 14, "Oak").skill(8, 10).weight(8);
        c.site(Kind.TREES, "willows", 3170, 3271, 8, "Willow").skill(8, 20).weight(8);
        c.site(Kind.TREES, "river willows", 3220, 3305, 4, "Willow").skill(8, 20).weight(4);
        c.site(Kind.TREES, "yews", 3184, 3267, 7, "Yew").skill(8, 70).weight(5);
        c.place(Kind.ROCKS, "swamp mine", 3227, 3147, 5, tags("mine"), "Copper rock", "Tin rock", "Clay rock").skill(14, 1).weight(10);
        c.place(Kind.ROCKS, "west swamp mine", 3145, 3145, 4, tags("mine"), "Iron rock", "Coal rock").skill(14, 10).weight(5);
        c.place(Kind.FISH, "swamp fishing", 3243, 3152, 5, tags("fish"), "Fishing spot").skill(10, 5).weight(8);
        c.place(Kind.FURNACE, "furnace", 3226, 3256, 2, tags("furnace", "smelt"), "Furnace").skill(13, 1);
        c.place(Kind.ANVIL, "anvil", 3229, 3254, 2, tags("anvil"), "Anvil").skill(13, 1);
        c.place(Kind.RANGE, "range", 3230, 3196, 2, tags("range", "cook"), "Range", "Cooking range").skill(7, 1);
        c.place(Kind.FIGHT, "chickens", 3229, 3298, 7, tags("chickens"), "Chicken").weight(14);
        c.place(Kind.FIGHT, "goblins", 3250, 3240, 10, tags("goblins"), "Goblin").weight(14);
        c.place(Kind.FIGHT, "giant rats", 3160, 3195, 12, tags("rats"), "Giant rat").weight(6);
        c.place(Kind.FIGHT, "swamp frogs", 3155, 3174, 8, tags(), "Swamp frog").weight(3);
        c.place(Kind.FIGHT, "spiders", 3166, 3251, 8, tags("spiders"), "Spider").weight(3);
        c.place(Kind.PICKPOCKET, "townsfolk", 3210, 3252, 8, tags(), "Man", "Woman").skill(17, 1).weight(8);
        c.place(Kind.PICKPOCKET, "farmers", 3231, 3305, 6, tags(), "Farmer").skill(17, 10).weight(3);
        c.place(Kind.STALL, "market stalls", 3207, 3258, 8, tags("stalls", "market"), "Bakery Stall", "Crafting Stall", "Seed Stall", "Vegetable Stalls", "Wine Stall").skill(17, 2);
        c.place(Kind.SHEEP, "sheep field", 3196, 3291, 6, tags("sheep"), "Sheep");
        for (Object[] shop : new Object[][]{{"Bob", 3228, 3203, "shop"}, {"Hank", 3195, 3254, "shop"}, {"Fayeth", 3193, 3233, "shop"},
                {"Jacquelyn", 3221, 3221, "slayer"}, {"Hans", 3223, 3225, "castle"}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags((String) shop[3]), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Lumbridge Sage", 3238, 3219}, {"RuneScape guide", 3229, 3218}, {"Explorer Jack", 3204, 3241},
                {"Doomsayer", 3230, 3228}, {"Father Aereck", 3246, 3205}, {"Fred the Farmer", 3206, 3290}, {"Musician", 3233, 3233},
                {"Xenia", 3244, 3198}, {"Herald of Lumbridge", 3199, 3249}, {"Lachtopher", 3225, 3238}, {"Donie", 3219, 3247}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "castle", 3222, 3218, 3, tags("castle"));
        c.place(Kind.LANDMARK, "church", 3242, 3210, 3, tags("church", "altar"));
        c.place(Kind.LANDMARK, "bob's axes", 3230, 3205, 3, tags("shop"));
        c.place(Kind.LANDMARK, "mill", 3166, 3300, 3, tags());
        c.place(Kind.LANDMARK, "cow field", 3253, 3266, 4, tags("cows"));
        c.place(Kind.LANDMARK, "swamp", 3228, 3172, 4, tags("swamp"));
        c.place(Kind.LANDMARK, "east bridge", 3248, 3226, 2, tags());
        c.place(Kind.LANDMARK, "toll gate", 3266, 3227, 2, tags("alkharid"));
        c.place(Kind.EXIT, "north road", 3240, 3300, 2, tags("varrock"));
        c.place(Kind.EXIT, "toll gate", 3266, 3228, 2, tags("alkharid"));
        c.place(Kind.EXIT, "draynor path", 3142, 3226, 2, tags("draynor"));
        c.place(Kind.FIRE_LANE, "castle green", 3240, 3245, 1, tags());
        return c;
    }

    private static Native950LiveCity varrock() {
        Native950LiveCity c = new Native950LiveCity(VARROCK, "Varrock", 3138, 3358, 3300, 3520, new WorldTile(3214, 3376, 0), 62);
        c.place(Kind.BANK, "west bank", 3185, 3439, 4, tags("bank"), "Bank booth");
        c.place(Kind.BANK, "east bank", 3253, 3421, 3, tags("bank"), "Bank booth");
        c.place(Kind.GE, "grand exchange", 3164, 3490, 9, tags("ge", "bank"), "Banker", "Grand Exchange clerk");
        c.place(Kind.HANGOUT, "square", 3212, 3428, 5, tags("fountain", "square")).weight(10);
        c.place(Kind.HANGOUT, "west bank", 3185, 3431, 3, tags()).weight(8);
        c.place(Kind.HANGOUT, "east bank", 3253, 3425, 3, tags()).weight(6);
        c.place(Kind.HANGOUT, "lodestone", 3214, 3379, 3, tags("lodestone")).weight(6);
        c.place(Kind.HANGOUT, "palace gate", 3212, 3462, 3, tags("castle")).weight(4);
        c.place(Kind.HANGOUT, "museum", 3256, 3444, 3, tags("museum")).weight(3);
        c.place(Kind.HANGOUT, "ge", 3164, 3480, 6, tags()).weight(16);
        c.site(Kind.TREES, "palace yews", 3210, 3500, 8, "Yew").skill(8, 70).weight(8);
        c.site(Kind.TREES, "maples", 3250, 3366, 5, "Maple Tree").skill(8, 45).weight(5);
        c.site(Kind.TREES, "west trees", 3150, 3410, 10, "Tree", "Oak").skill(8, 1).weight(7);
        c.place(Kind.ROCKS, "south-west mine", 3178, 3370, 6, tags("mine"), "Copper rock", "Tin rock", "Iron rock", "Mithril rock").skill(14, 1).weight(9);
        c.place(Kind.ROCKS, "south-east mine", 3286, 3364, 7, tags("mine"), "Copper rock", "Tin rock", "Mithril rock", "Adamantite rock").skill(14, 1).weight(8);
        c.place(Kind.ANVIL, "west anvils", 3188, 3423, 3, tags("anvil"), "Anvil").skill(13, 1).weight(10);
        c.place(Kind.FIGHT, "palace guards", 3212, 3462, 8, tags("guards"), "Guard").weight(6);
        c.place(Kind.FIGHT, "south gate guards", 3211, 3381, 5, tags("guards"), "Guard").weight(4);
        c.place(Kind.FIGHT, "thieves", 3185, 3386, 6, tags(), "Thief").weight(3);
        c.place(Kind.PICKPOCKET, "west gate guards", 3174, 3418, 9, tags("guards"), "Guard").skill(17, 40).weight(4);
        c.place(Kind.PICKPOCKET, "townsfolk", 3216, 3397, 6, tags(), "Woman", "Man").skill(17, 1).weight(3);
        c.place(Kind.STALL, "tea stall", 3269, 3410, 2, tags("stalls"), "Tea stall").skill(17, 5).weight(5);
        for (Object[] shop : new Object[][]{{"Zaff", 3203, 3433}, {"Horvik", 3229, 3438}, {"Lowe", 3232, 3423}, {"Aubury", 3253, 3402},
                {"Thessalia", 3204, 3417}, {"Shopkeeper", 3203, 3397}, {"Naff", 3203, 3435}, {"Treznor", 3226, 3458}, {"Iffie", 3204, 3419},
                {"Tanner", 3188, 3407}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"King Roald", 3222, 3476}, {"Reldo", 3209, 3495}, {"Sir Prysin", 3204, 3472}, {"Apothecary", 3195, 3404},
                {"Baraek", 3217, 3435}, {"Gertrude", 3151, 3410}, {"Dr Harlow", 3222, 3397}, {"Katrine", 3186, 3385}, {"Aris", 3202, 3424},
                {"Benny", 3219, 3432}, {"Wise Old Man", 3169, 3460}, {"Town crier", 3253, 3429}, {"Grand Exchange Tutor", 3164, 3475},
                {"Herald of Varrock", 3240, 3433}, {"Father Lawrence", 3254, 3484}, {"Musician", 3145, 3472}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "church", 3255, 3481, 3, tags("church", "altar"));
        c.place(Kind.LANDMARK, "palace", 3212, 3465, 3, tags("castle"));
        c.place(Kind.LANDMARK, "museum", 3256, 3446, 3, tags("museum"));
        c.place(Kind.LANDMARK, "blue moon inn", 3224, 3399, 3, tags("pub"));
        c.place(Kind.LANDMARK, "champions' guild", 3191, 3366, 3, tags());
        c.place(Kind.LANDMARK, "grand exchange", 3164, 3478, 4, tags("ge"));
        c.place(Kind.LANDMARK, "fountain", 3212, 3429, 2, tags("fountain"));
        c.place(Kind.LANDMARK, "sword shop", 3204, 3400, 3, tags());
        c.place(Kind.EXIT, "west gate", 3172, 3429, 2, tags("barbarians", "edgeville"));
        c.place(Kind.EXIT, "east gate", 3278, 3429, 2, tags());
        c.place(Kind.EXIT, "south road", 3212, 3362, 2, tags("lumbridge"));
        c.place(Kind.EXIT, "ge west", 3142, 3489, 2, tags("edgeville"));
        c.place(Kind.FIRE_LANE, "ge west", 3156, 3487, 1, tags());
        c.place(Kind.FIRE_LANE, "west bank street", 3196, 3430, 1, tags());
        c.place(Kind.FIRE_LANE, "square", 3222, 3426, 1, tags());
        return c;
    }

    private static Native950LiveCity falador() {
        Native950LiveCity c = new Native950LiveCity(FALADOR, "Falador", 2930, 3300, 3070, 3410, new WorldTile(2967, 3403, 0), 38);
        c.place(Kind.BANK, "west bank", 2947, 3369, 3, tags("bank"), "Bank booth");
        c.place(Kind.BANK, "east bank", 3012, 3356, 3, tags("bank"), "Bank booth");
        c.place(Kind.BANK, "artisans chest", 3061, 3339, 2, tags(), "Bank chest").weight(3);
        c.place(Kind.HANGOUT, "west bank", 2947, 3373, 3, tags()).weight(10);
        c.place(Kind.HANGOUT, "east bank", 3013, 3360, 3, tags()).weight(9);
        c.place(Kind.HANGOUT, "park", 3005, 3378, 7, tags("park")).weight(8);
        c.place(Kind.HANGOUT, "lodestone", 2967, 3400, 3, tags("lodestone")).weight(5);
        c.place(Kind.HANGOUT, "party room", 3045, 3378, 3, tags("party")).weight(4);
        c.place(Kind.HANGOUT, "castle courtyard", 2968, 3349, 4, tags("castle")).weight(3);
        c.site(Kind.TREES, "west trees", 2936, 3384, 9, "Tree", "Oak").skill(8, 1).weight(7);
        c.site(Kind.TREES, "south yews", 3016, 3320, 30, "Yew").skill(8, 70).weight(4);
        c.place(Kind.FURNACE, "furnace", 2976, 3368, 2, tags("furnace", "smelt"), "Furnace").skill(13, 1).weight(10);
        c.place(Kind.ANVIL, "artisans' workshop", 3044, 3339, 5, tags("anvil", "workshop"), "Anvil", "Burial Anvil").skill(13, 1).weight(10);
        c.place(Kind.RANGE, "range", 3039, 3367, 2, tags("range", "cook"), "Range").skill(7, 1);
        c.place(Kind.FIGHT, "white knights", 2966, 3340, 10, tags(), "White Knight").weight(5);
        c.place(Kind.FIGHT, "farm chickens", 3027, 3305, 8, tags("chickens"), "Chicken", "Calf").weight(4);
        c.place(Kind.PICKPOCKET, "guards", 2960, 3384, 10, tags("guards"), "Guard").skill(17, 40).weight(6);
        c.place(Kind.PICKPOCKET, "townsfolk", 2990, 3376, 12, tags(), "Man", "Woman").skill(17, 1).weight(3);
        for (Object[] shop : new Object[][]{{"Cassie", 2979, 3383}, {"Flynn", 2951, 3386}, {"Herquin", 2944, 3334}, {"Shopkeeper", 2957, 3386},
                {"Party Pete", 3052, 3373}, {"Hairdresser", 2946, 3379}, {"Garden supplier", 3014, 3382}, {"Wyson the gardener", 2987, 3386}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Town crier", 2952, 3380}, {"Herald of Falador", 3036, 3356}, {"Elof", 3037, 3336},
                {"Egil", 3039, 3339}, {"Sir Atcha", 2961, 3346}, {"Estate agent", 2983, 3369}, {"Heskel", 3001, 3373}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "white knights' castle", 2965, 3345, 3, tags("castle"));
        c.place(Kind.LANDMARK, "park", 3005, 3380, 4, tags("park"));
        c.place(Kind.LANDMARK, "party room", 3045, 3377, 3, tags("party"));
        c.place(Kind.LANDMARK, "artisans' workshop", 3044, 3342, 3, tags("anvil"));
        c.place(Kind.LANDMARK, "fountain", 3039, 3354, 2, tags("fountain"));
        c.place(Kind.LANDMARK, "farm", 3040, 3305, 4, tags("cows", "chickens"));
        c.place(Kind.EXIT, "north gate", 2966, 3396, 2, tags("edgeville"));
        c.place(Kind.EXIT, "west gate", 2936, 3382, 2, tags());
        c.place(Kind.EXIT, "south gate", 3007, 3318, 2, tags("draynor"));
        c.place(Kind.EXIT, "east gate", 3064, 3384, 2, tags("varrock"));
        c.place(Kind.FIRE_LANE, "park path", 3030, 3366, 1, tags());
        c.place(Kind.FIRE_LANE, "west bank", 2956, 3374, 1, tags());
        return c;
    }

    private static Native950LiveCity edgeville() {
        Native950LiveCity c = new Native950LiveCity(EDGEVILLE, "Edgeville", 3060, 3398, 3132, 3530, new WorldTile(3067, 3505, 0), 34);
        c.place(Kind.BANK, "bank", 3093, 3492, 3, tags("bank"), "Counter");
        c.place(Kind.HANGOUT, "bank", 3092, 3496, 3, tags()).weight(14);
        c.place(Kind.HANGOUT, "lodestone", 3069, 3503, 3, tags("lodestone")).weight(5);
        c.place(Kind.HANGOUT, "furnace", 3106, 3497, 2, tags()).weight(5);
        c.place(Kind.HANGOUT, "ditch", 3089, 3516, 4, tags("wilderness")).weight(4);
        c.site(Kind.TREES, "yews", 3085, 3474, 7, "Yew").skill(8, 70).weight(8);
        c.site(Kind.TREES, "willows", 3115, 3492, 5, "Willow").skill(8, 20).weight(5);
        c.site(Kind.TREES, "trees", 3070, 3470, 9, "Tree").skill(8, 1).weight(4);
        c.site(Kind.TREES, "barbarian trees", 3091, 3431, 6, "Tree").skill(8, 1).weight(3);
        c.place(Kind.FURNACE, "furnace", 3110, 3500, 2, tags("furnace", "smelt"), "Furnace").skill(13, 1).weight(14);
        c.place(Kind.ROCKS, "barbarian village coal", 3080, 3420, 4, tags("mine"), "Coal rock", "Clay rock").skill(14, 20).weight(4);
        c.place(Kind.FIGHT, "barbarians", 3080, 3440, 10, tags("barbarians"), "Barbarian").weight(12);
        c.place(Kind.PICKPOCKET, "men", 3093, 3512, 7, tags(), "Man").skill(17, 1).weight(4);
        c.place(Kind.PICKPOCKET, "guards", 3081, 3516, 6, tags("guards"), "Guard").skill(17, 40).weight(3);
        for (Object[] shop : new Object[][]{{"Oziach", 3068, 3516}, {"Shopkeeper", 3080, 3511}, {"Richard", 3099, 3519}, {"Mandrith", 3091, 3495}, {"Vannaka", 3091, 3478}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags(shop[0].equals("Vannaka") ? "slayer" : "shop"), (String) shop[0]);
        c.place(Kind.LANDMARK, "wilderness ditch", 3088, 3518, 3, tags("wilderness"));
        c.place(Kind.LANDMARK, "dungeon trapdoor", 3097, 3470, 2, tags("dungeon"));
        c.place(Kind.LANDMARK, "general store", 3080, 3508, 2, tags("shop"));
        c.place(Kind.LANDMARK, "barbarian village", 3082, 3420, 4, tags("barbarians"));
        c.place(Kind.EXIT, "south road", 3087, 3462, 2, tags("varrock", "barbarians"));
        c.place(Kind.EXIT, "east road", 3128, 3490, 2, tags("varrock", "ge"));
        c.place(Kind.EXIT, "barbarian south", 3082, 3402, 2, tags("draynor"));
        c.place(Kind.FIRE_LANE, "bank south", 3097, 3484, 1, tags());
        return c;
    }

    private static Native950LiveCity draynor() {
        Native950LiveCity c = new Native950LiveCity(DRAYNOR, "Draynor Village", 3068, 3200, 3132, 3302, new WorldTile(3105, 3298, 0), 26);
        c.place(Kind.BANK, "bank", 3093, 3243, 3, tags("bank"), "Counter");
        c.place(Kind.HANGOUT, "bank", 3094, 3248, 3, tags()).weight(10);
        c.place(Kind.HANGOUT, "market", 3082, 3249, 4, tags("market")).weight(7);
        c.place(Kind.HANGOUT, "lodestone", 3105, 3296, 3, tags("lodestone")).weight(4);
        c.place(Kind.HANGOUT, "willows", 3090, 3236, 3, tags()).weight(3);
        c.site(Kind.TREES, "willows", 3086, 3233, 6, "Willow").skill(8, 20).weight(16);
        c.site(Kind.TREES, "oaks", 3105, 3215, 8, "Oak").skill(8, 10).weight(4);
        c.site(Kind.TREES, "trees", 3076, 3258, 8, "Tree").skill(8, 1).weight(4);
        c.place(Kind.FIGHT, "manor goblins", 3110, 3282, 6, tags("goblins"), "Goblin").weight(3);
        c.place(Kind.PICKPOCKET, "master farmer", 3080, 3251, 4, tags(), "Master Farmer", "Martin the Master Gardener").skill(17, 38).weight(6);
        c.place(Kind.STALL, "seed stalls", 3078, 3251, 4, tags("stalls", "market"), "Seed Stall", "Market stall").skill(17, 27).weight(6);
        for (Object[] shop : new Object[][]{{"Diango", 3081, 3247}, {"Olivia", 3079, 3253}, {"Fortunato", 3085, 3250}, {"Aggie", 3085, 3260},
                {"Morgan", 3098, 3268}, {"Wise Old Man", 3088, 3255}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags(shop[0].equals("Wise Old Man") ? "wiseoldman" : "shop"), (String) shop[0]);
        c.place(Kind.LANDMARK, "jail", 3122, 3245, 3, tags("jail"));
        c.place(Kind.LANDMARK, "market", 3080, 3250, 3, tags("market", "stalls"));
        c.place(Kind.LANDMARK, "manor road", 3108, 3298, 3, tags());
        c.place(Kind.EXIT, "lumbridge road", 3129, 3264, 2, tags("lumbridge"));
        c.place(Kind.EXIT, "port sarim road", 3071, 3266, 2, tags());
        c.place(Kind.EXIT, "manor road", 3107, 3301, 2, tags("varrock", "falador"));
        c.place(Kind.FIRE_LANE, "bank street", 3102, 3249, 1, tags());
        return c;
    }

    private static Native950LiveCity alKharid() {
        Native950LiveCity c = new Native950LiveCity(ALKHARID, "Al Kharid", 3258, 3135, 3332, 3330, new WorldTile(3297, 3184, 0), 26);
        c.place(Kind.BANK, "bank", 3270, 3166, 3, tags("bank"), "Bank booth");
        c.place(Kind.HANGOUT, "bank", 3272, 3164, 3, tags()).weight(10);
        c.place(Kind.HANGOUT, "lodestone", 3296, 3182, 3, tags("lodestone")).weight(6);
        c.place(Kind.HANGOUT, "palace courtyard", 3292, 3176, 4, tags("castle")).weight(4);
        c.place(Kind.HANGOUT, "furnace", 3277, 3185, 2, tags()).weight(5);
        c.place(Kind.FURNACE, "furnace", 3274, 3186, 3, tags("furnace", "smelt"), "Furnace").skill(13, 1).weight(14);
        c.place(Kind.ROCKS, "mine", 3295, 3298, 12, tags("mine"), "Gold rock", "Silver rock", "Common gem rock", "Uncommon gem rock").skill(14, 20).weight(8);
        c.place(Kind.FIGHT, "spiders", 3319, 3142, 6, tags("spiders"), "Spider").weight(2);
        c.place(Kind.PICKPOCKET, "palace warriors", 3290, 3170, 9, tags(), "Al Kharid warrior").skill(17, 25).weight(8);
        c.place(Kind.PICKPOCKET, "men", 3282, 3196, 8, tags(), "Man").skill(17, 1).weight(5);
        for (Object[] shop : new Object[][]{{"Zeke", 3288, 3190}, {"Gem trader", 3288, 3207}, {"Louie Legs", 3316, 3175}, {"Ranael", 3318, 3166},
                {"Dommik", 3321, 3194}, {"Shopkeeper", 3317, 3184}, {"Ali Morrisane", 3303, 3211}, {"Ellis", 3275, 3195}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags(shop[0].equals("Ellis") ? "tanner" : "shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Captain Dalbur", 3283, 3212}, {"Jaraah", 3294, 3218}, {"Musician", 3291, 3214}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "palace", 3292, 3170, 3, tags("castle"));
        c.place(Kind.LANDMARK, "toll gate", 3268, 3227, 2, tags("lumbridge"));
        c.place(Kind.LANDMARK, "glider", 3283, 3210, 2, tags());
        c.place(Kind.LANDMARK, "tanner", 3276, 3193, 2, tags("tanner"));
        c.place(Kind.LANDMARK, "mine", 3297, 3290, 4, tags("mine"));
        c.place(Kind.EXIT, "toll gate", 3270, 3227, 2, tags("lumbridge"));
        c.place(Kind.EXIT, "north road", 3292, 3240, 2, tags("varrock"));
        c.place(Kind.EXIT, "desert road", 3302, 3140, 2, tags());
        return c;
    }


    // ------------------------------------------------------------------ the second wave (3 October 2026, evening)

    private static Native950LiveCity yanille() {
        Native950LiveCity c = new Native950LiveCity(YANILLE, "Yanille", "yanille", 2518, 3062, 2626, 3122, 0, new WorldTile(2529, 3094, 0), 14);
        c.place(Kind.BANK, "bank", 2613, 3092, 3, tags("bank"), "Bank booth");
        c.place(Kind.HANGOUT, "bank", 2609, 3093, 3, tags()).weight(10);
        c.place(Kind.HANGOUT, "lodestone", 2531, 3094, 3, tags("lodestone")).weight(4);
        c.place(Kind.HANGOUT, "wizards' guild", 2590, 3090, 3, tags("guild")).weight(4);
        c.site(Kind.TREES, "west trees", 2526, 3110, 10, "Tree", "Oak").skill(8, 1).weight(5);
        c.place(Kind.ANVIL, "anvils", 2613, 3078, 3, tags("anvil", "smith"), "Anvil").skill(13, 1).weight(8);
        c.place(Kind.RANGE, "range", 2549, 3098, 2, tags("range", "cook"), "Range").skill(7, 1).weight(3);
        c.place(Kind.PICKPOCKET, "watchmen", 2543, 3112, 7, tags("guards"), "Watchman").skill(17, 65).weight(5);
        c.place(Kind.PICKPOCKET, "townsfolk", 2595, 3103, 7, tags(), "Man").skill(17, 1).weight(2);
        c.place(Kind.FIGHT, "imps", 2598, 3118, 6, tags(), "Imp").weight(1);
        for (Object[] shop : new Object[][]{{"Frenita", 2566, 3098}, {"Aleck", 2568, 3082}, {"Leon", 2567, 3085}, {"Pet shop owner", 2576, 3078}, {"Selena", 2578, 3101}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Wizard Distentor", 2594, 3089}, {"Colonel Radick", 2535, 3091}, {"Musician", 2526, 3096}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "wizards' guild", 2591, 3087, 3, tags("guild"));
        c.place(Kind.LANDMARK, "agility dungeon", 2575, 3113, 2, tags("dungeon"));
        c.place(Kind.LANDMARK, "watchtower", 2547, 3112, 3, tags());
        c.place(Kind.EXIT, "west gate", 2532, 3092, 2, tags());
        c.place(Kind.EXIT, "east gate", 2620, 3092, 2, tags("ardougne"));
        c.place(Kind.FIRE_LANE, "bank street", 2604, 3092, 1, tags());
        return c;
    }

    private static Native950LiveCity ardougne() {
        Native950LiveCity c = new Native950LiveCity(ARDOUGNE, "East Ardougne", "ardougne", 2556, 3240, 2700, 3352, 0, new WorldTile(2634, 3347, 0), 32);
        c.place(Kind.BANK, "north bank", 2615, 3331, 4, tags("bank"), "Bank booth");
        c.place(Kind.BANK, "south bank", 2655, 3283, 4, tags("bank"), "Bank booth");
        c.place(Kind.HANGOUT, "market", 2662, 3306, 5, tags("market", "stalls")).weight(12);
        c.place(Kind.HANGOUT, "north bank", 2617, 3327, 3, tags()).weight(8);
        c.place(Kind.HANGOUT, "south bank", 2652, 3285, 3, tags()).weight(6);
        c.place(Kind.HANGOUT, "lodestone", 2634, 3345, 3, tags("lodestone")).weight(5);
        c.place(Kind.STALL, "baker's stall", 2656, 3310, 3, tags("stalls"), "Baker's stall").skill(17, 5).weight(9);
        c.place(Kind.STALL, "silk stall", 2656, 3302, 3, tags("stalls"), "Silk stall").skill(17, 20).weight(5);
        c.place(Kind.STALL, "fur stall", 2663, 3297, 2, tags("stalls"), "Fur stall").skill(17, 35).weight(3);
        c.place(Kind.STALL, "silver stall", 2659, 3314, 2, tags("stalls"), "Silver stall").skill(17, 50).weight(3);
        c.place(Kind.STALL, "spice stall", 2659, 3298, 2, tags("stalls"), "Spice stall").skill(17, 65).weight(2);
        c.place(Kind.STALL, "gem stall", 2667, 3303, 2, tags("stalls"), "Gem stall").skill(17, 75).weight(2);
        c.place(Kind.PICKPOCKET, "knights", 2655, 3317, 9, tags("knights"), "Knight of Ardougne").skill(17, 55).weight(12);
        c.place(Kind.PICKPOCKET, "paladins", 2653, 3315, 9, tags(), "Paladin").skill(17, 70).weight(5);
        c.place(Kind.PICKPOCKET, "heroes", 2629, 3292, 7, tags(), "Hero").skill(17, 80).weight(3);
        c.place(Kind.PICKPOCKET, "guards", 2650, 3307, 9, tags("guards"), "Guard").skill(17, 40).weight(3);
        c.place(Kind.PICKPOCKET, "warrior women", 2629, 3295, 6, tags(), "Warrior woman").skill(17, 25).weight(2);
        c.place(Kind.PICKPOCKET, "townsfolk", 2614, 3317, 6, tags(), "Man", "Woman").skill(17, 1).weight(2);
        c.place(Kind.FIGHT, "guard dogs", 2624, 3319, 5, tags(), "Guard dog").weight(2);
        c.place(Kind.FIGHT, "chickens", 2693, 3271, 6, tags("chickens"), "Chicken").weight(2);
        c.place(Kind.ROCKS, "mithril rocks", 2691, 3333, 4, tags("mine"), "Mithril rock").skill(14, 30).weight(3);
        c.site(Kind.TREES, "willows", 2598, 3313, 6, "Willow").skill(8, 20).weight(4);
        c.site(Kind.TREES, "west trees", 2564, 3288, 10, "Tree", "Oak").skill(8, 1).weight(3);
        c.place(Kind.FURNACE, "furnace", 2601, 3309, 2, tags("furnace", "smelt"), "Furnace").skill(13, 1).weight(4);
        c.place(Kind.RANGE, "range", 2617, 3317, 2, tags("range", "cook"), "Cooking range").skill(7, 1).weight(3);
        for (Object[] shop : new Object[][]{{"Baker", 2669, 3310}, {"Fur trader", 2664, 3296}, {"Gem merchant", 2669, 3302}, {"Silk merchant", 2655, 3302},
                {"Silver merchant", 2659, 3316}, {"Spice seller", 2659, 3296}, {"Zenesha", 2660, 3291}, {"Aemad", 2613, 3294}, {"Kortan", 2615, 3292}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Wizard Cromperty", 2683, 3323}, {"Town crier", 2665, 3311}, {"Sandwich lady", 2655, 3310}, {"Horacio", 2635, 3311}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "market", 2662, 3305, 3, tags("market"));
        c.place(Kind.LANDMARK, "church", 2614, 3309, 3, tags("church", "altar"));
        c.place(Kind.LANDMARK, "zoo", 2610, 3278, 4, tags("zoo"));
        c.place(Kind.EXIT, "north road", 2640, 3350, 2, tags());
        c.place(Kind.EXIT, "east road", 2697, 3300, 2, tags());
        c.place(Kind.EXIT, "south road", 2650, 3245, 2, tags("yanille"));
        c.place(Kind.FIRE_LANE, "north bank street", 2624, 3328, 1, tags());
        return c;
    }

    private static Native950LiveCity seers() {
        Native950LiveCity c = new Native950LiveCity(SEERS, "Seers' Village", "seers", 2678, 3418, 2772, 3512, 0, new WorldTile(2689, 3482, 0), 22);
        c.place(Kind.BANK, "bank", 2725, 3492, 5, tags("bank"), "Bank booth");
        c.place(Kind.HANGOUT, "bank", 2725, 3487, 3, tags()).weight(12);
        c.place(Kind.HANGOUT, "lodestone", 2690, 3480, 3, tags("lodestone")).weight(4);
        c.place(Kind.HANGOUT, "flax field", 2737, 3447, 3, tags()).weight(3);
        c.site(Kind.FLAX, "flax field", 2742, 3443, 9, "Flax").weight(18);
        c.site(Kind.TREES, "yews", 2709, 3462, 8, "Yew").skill(8, 70).weight(11);
        c.site(Kind.TREES, "maples", 2724, 3464, 6, "Maple Tree").skill(8, 45).weight(8);
        c.site(Kind.TREES, "magic trees", 2692, 3426, 5, "Magic tree").skill(8, 75).weight(4);
        c.site(Kind.TREES, "willows", 2710, 3507, 6, "Willow").skill(8, 20).weight(3);
        c.site(Kind.TREES, "west trees", 2684, 3460, 9, "Tree", "Oak").skill(8, 1).weight(2);
        c.place(Kind.ANVIL, "anvils", 2712, 3495, 2, tags("anvil", "smith"), "Anvil").skill(13, 1).weight(3);
        c.place(Kind.RANGE, "range", 2715, 3476, 2, tags("range", "cook"), "Range").skill(7, 1).weight(2);
        c.place(Kind.PICKPOCKET, "townsfolk", 2693, 3493, 7, tags(), "Man", "Woman").skill(17, 1).weight(2);
        for (Object[] npc : new Object[][]{{"Geoffrey", 2744, 3443}, {"Town crier", 2739, 3481}, {"Ignatius Vulcan", 2719, 3431}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "flax field", 2742, 3443, 4, tags("flax"));
        c.place(Kind.LANDMARK, "yews", 2709, 3462, 3, tags("yew"));
        c.place(Kind.LANDMARK, "church", 2694, 3465, 3, tags("church", "altar"));
        c.place(Kind.LANDMARK, "pub", 2693, 3492, 3, tags("pub"));
        c.place(Kind.EXIT, "camelot road", 2766, 3480, 2, tags("camelot"));
        c.place(Kind.EXIT, "south road", 2725, 3422, 2, tags("catherby"));
        c.place(Kind.FIRE_LANE, "bank street", 2732, 3486, 1, tags());
        return c;
    }

    private static Native950LiveCity catherby() {
        Native950LiveCity c = new Native950LiveCity(CATHERBY, "Catherby", "catherby", 2774, 3404, 2872, 3472, 0, new WorldTile(2811, 3449, 0), 20);
        c.place(Kind.BANK, "bank", 2796, 3440, 4, tags("bank"), "Bank booth");
        c.place(Kind.HANGOUT, "bank", 2800, 3438, 3, tags()).weight(10);
        c.place(Kind.HANGOUT, "beach", 2834, 3434, 3, tags("beach")).weight(6);
        c.place(Kind.HANGOUT, "lodestone", 2811, 3447, 3, tags("lodestone")).weight(4);
        c.place(Kind.FISH, "beach fishing", 2847, 3428, 13, tags("fish"), "Fishing spot").skill(10, 5).weight(18);
        c.place(Kind.RANGE, "range", 2796, 3451, 2, tags("range", "cook"), "Range").skill(7, 1).weight(8);
        c.place(Kind.STALL, "bakery stall", 2797, 3424, 2, tags("stalls"), "Bakery Stall").skill(17, 5).weight(3);
        c.place(Kind.STALL, "fish stall", 2809, 3438, 3, tags("stalls"), "Fish Stall").skill(17, 42).weight(2);
        c.place(Kind.STALL, "wine stall", 2804, 3438, 2, tags("stalls"), "Wine Stall").skill(17, 22).weight(2);
        c.place(Kind.PICKPOCKET, "master farmer", 2808, 3435, 4, tags(), "Master Farmer").skill(17, 38).weight(3);
        c.site(Kind.TREES, "willows", 2780, 3430, 4, "Willow").skill(8, 20).weight(3);
        c.site(Kind.TREES, "trees", 2828, 3462, 10, "Tree").skill(8, 1).weight(2);
        for (Object[] shop : new Object[][]{{"Arhein", 2803, 3426}, {"Candle-maker", 2795, 3428}, {"Harry", 2824, 3429}, {"Hickton", 2825, 3455},
                {"Vanessa", 2785, 3453}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        c.place(Kind.VISIT, "Musician", 2849, 3437, 6, tags(), "Musician");
        c.place(Kind.LANDMARK, "beach", 2840, 3431, 3, tags("beach", "fish"));
        c.place(Kind.LANDMARK, "allotments", 2810, 3463, 4, tags("farm"));
        c.place(Kind.EXIT, "seers road", 2776, 3448, 2, tags("seers"));
        c.place(Kind.EXIT, "east path", 2868, 3442, 2, tags("taverley"));
        return c;
    }

    private static Native950LiveCity prifddinas() {
        Native950LiveCity c = new Native950LiveCity(PRIFDDINAS, "Prifddinas", "prif", 2160, 3262, 2302, 3442, 1, new WorldTile(2208, 3360, 1), 34);
        c.place(Kind.GE, "grand exchange", 2205, 3368, 6, tags("ge", "bank"), "Banker", "Grand Exchange clerk");
        c.place(Kind.BANK, "hefin bank", 2182, 3400, 4, tags("bank"), "Bank chest");
        c.place(Kind.HANGOUT, "grand exchange", 2208, 3365, 4, tags()).weight(14);
        c.place(Kind.HANGOUT, "lodestone", 2208, 3357, 3, tags("lodestone")).weight(5);
        c.place(Kind.HANGOUT, "tower of voices", 2220, 3344, 5, tags("tower")).weight(4);
        c.place(Kind.HANGOUT, "crwys square", 2258, 3378, 4, tags()).weight(3);
        c.place(Kind.ROCKS, "seren stones", 2219, 3300, 4, tags("mine", "seren"), "Seren stone").skill(14, 89).weight(9);
        c.place(Kind.ROCKS, "trahaearn mine", 2221, 3326, 9, tags("mine"), "Adamantite rock", "Coal rock", "Mithril rock", "Runite rock").skill(14, 30).weight(7);
        c.place(Kind.ROCKS, "gem rocks", 2237, 3320, 3, tags("mine"), "Prifddinas gem rock").skill(14, 75).weight(4);
        c.place(Kind.ANVIL, "trahaearn anvils", 2232, 3287, 4, tags("anvil", "smith"), "Anvil").skill(13, 1).weight(6);
        c.place(Kind.FURNACE, "trahaearn furnace", 2237, 3288, 2, tags("furnace", "smelt"), "Furnace").skill(13, 1).weight(5);
        c.site(Kind.TREES, "magic trees", 2240, 3356, 4, "Magic tree").skill(8, 75).weight(8);
        c.site(Kind.TREES, "yews", 2239, 3389, 5, "Yew").skill(8, 70).weight(5);
        c.site(Kind.FLAX, "flax", 2267, 3351, 4, "Flax").weight(3);
        c.place(Kind.PICKPOCKET, "crwys workers", 2262, 3378, 14, tags(), "Crwys worker").skill(17, 91).weight(3);
        c.place(Kind.PICKPOCKET, "cadarn workers", 2274, 3350, 7, tags(), "Cadarn worker").skill(17, 91).weight(3);
        c.place(Kind.PICKPOCKET, "hefin workers", 2192, 3410, 14, tags(), "Hefin worker").skill(17, 91).weight(3);
        c.place(Kind.PICKPOCKET, "iorwerth workers", 2185, 3288, 6, tags(), "Iorwerth worker").skill(17, 91).weight(3);
        c.place(Kind.PICKPOCKET, "ithell workers", 2172, 3348, 5, tags(), "Ithell worker").skill(17, 91).weight(2);
        c.place(Kind.PICKPOCKET, "trahaearn workers", 2225, 3300, 12, tags(), "Trahaearn worker").skill(17, 91).weight(3);
        c.place(Kind.PICKPOCKET, "meilyr workers", 2218, 3428, 10, tags(), "Meilyr worker").skill(17, 91).weight(2);
        for (Object[] shop : new Object[][]{{"Coeden", 2238, 3375}, {"Haf", 2238, 3345}, {"Lunet", 2241, 3347}, {"Mhistyll", 2267, 3404},
                {"Rhobert Dail (herbs)", 2213, 3353}, {"Elen Anterth", 2281, 3302}, {"Sawmill operator", 2172, 3339}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Morvran", 2194, 3327}, {"Lady Ithell", 2176, 3345}, {"Lady Meilyr", 2236, 3432}, {"Cadarn herald", 2261, 3339},
                {"Crwys herald", 2261, 3383}, {"Hefin herald", 2186, 3411}, {"Iorwerth herald", 2185, 3311}, {"Meilyr herald", 2230, 3411},
                {"Challenge Mistress Heriau", 2273, 3316}, {"Ianto", 2199, 3352}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "tower of voices", 2220, 3344, 4, tags("tower"));
        c.place(Kind.LANDMARK, "trahaearn district", 2225, 3305, 4, tags("mine"));
        c.place(Kind.LANDMARK, "hefin cathedral", 2186, 3405, 4, tags("church", "agility"));
        c.place(Kind.LANDMARK, "ithell district", 2275, 3348, 4, tags());
        c.place(Kind.LANDMARK, "iorwerth district", 2188, 3305, 4, tags("slayer"));
        c.place(Kind.FIRE_LANE, "market street", 2214, 3375, 1, tags());
        return c;
    }

    private static Native950LiveCity taverley() {
        Native950LiveCity c = new Native950LiveCity(TAVERLEY, "Taverley", "taverley", 2858, 3394, 2952, 3474, 0, new WorldTile(2878, 3442, 0), 14);
        c.place(Kind.BANK, "bank", 2876, 3417, 3, tags("bank"), "Counter");
        c.place(Kind.HANGOUT, "bank", 2879, 3420, 3, tags()).weight(8);
        c.place(Kind.HANGOUT, "obelisk", 2930, 3445, 3, tags("obelisk", "summoning")).weight(7);
        c.place(Kind.HANGOUT, "lodestone", 2878, 3440, 3, tags("lodestone")).weight(4);
        c.site(Kind.FLAX, "flax", 2884, 3470, 3, "Flax").weight(3);
        c.place(Kind.FISH, "lake cages", 2906, 3465, 8, tags("fish"), "Fishing spot").skill(10, 40).weight(5);
        c.site(Kind.TREES, "west trees", 2867, 3445, 8, "Tree").skill(8, 1).weight(3);
        c.place(Kind.RANGE, "oven", 2897, 3442, 2, tags("range", "cook"), "Oven").skill(7, 1).weight(2);
        c.place(Kind.PICKPOCKET, "merchants", 2890, 3432, 8, tags(), "Pompous merchant", "Foppish Pierre").skill(17, 1).weight(3);
        c.place(Kind.FIGHT, "rabbits", 2928, 3462, 6, tags(), "Rabbit").weight(1);
        for (Object[] shop : new Object[][]{{"Pikkupstix", 2929, 3448}, {"Jatix", 2919, 3431}, {"Magestix", 2931, 3449}, {"Pet shop owner", 2932, 3433},
                {"Nicholas Angle", 2896, 3467}, {"Bettamax", 2884, 3425}, {"Mess Sergeant Ramsey", 2896, 3442}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        c.place(Kind.VISIT, "Tostig", 2891, 3447, 6, tags(), "Tostig");
        c.place(Kind.LANDMARK, "summoning obelisk", 2931, 3446, 3, tags("obelisk", "summoning"));
        c.place(Kind.LANDMARK, "stepping stones", 2883, 3404, 2, tags("dungeon"));
        c.place(Kind.EXIT, "falador road", 2948, 3450, 2, tags("falador"));
        c.place(Kind.EXIT, "burthorpe road", 2894, 3472, 2, tags("burthorpe"));
        return c;
    }

    private static Native950LiveCity burthorpe() {
        Native950LiveCity c = new Native950LiveCity(BURTHORPE, "Burthorpe", "burthorpe", 2868, 3502, 2952, 3592, 0, new WorldTile(2899, 3544, 0), 18);
        c.place(Kind.BANK, "bank", 2886, 3535, 3, tags("bank"), "Bank chest");
        c.place(Kind.HANGOUT, "bank", 2889, 3537, 3, tags()).weight(9);
        c.place(Kind.HANGOUT, "lodestone", 2899, 3542, 3, tags("lodestone")).weight(5);
        c.place(Kind.HANGOUT, "castle", 2899, 3561, 3, tags("castle")).weight(3);
        c.place(Kind.ANVIL, "smithy anvils", 2884, 3505, 3, tags("anvil", "smith"), "Anvil").skill(13, 1).weight(6);
        c.place(Kind.FURNACE, "smithy furnace", 2884, 3507, 3, tags("furnace", "smelt"), "Furnace").skill(13, 1).weight(5);
        c.place(Kind.RANGE, "range", 2913, 3534, 2, tags("range", "cook"), "Cooking range").skill(7, 1).weight(3);
        c.site(Kind.TREES, "trees", 2879, 3521, 8, "Tree").skill(8, 1).weight(4);
        c.place(Kind.FIGHT, "rabbits", 2890, 3515, 8, tags(), "Rabbit").weight(3);
        for (Object[] shop : new Object[][]{{"Gaius", 2930, 3550}, {"Apprentice Clara", 2915, 3540}, {"Vic the trader", 2887, 3525}, {"Ayleth Beaststalker", 2929, 3507}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Turael", 2890, 3548}, {"Spria", 2890, 3548}, {"Captain Jute", 2874, 3565}, {"Challenge Mistress Fara", 2888, 3530},
                {"Penda", 2915, 3523}, {"Carwen Essencebinder", 2914, 3540}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(npc[0].equals("Turael") ? "slayer" : "x"), (String) npc[0]);
        c.place(Kind.LANDMARK, "castle", 2900, 3563, 3, tags("castle"));
        c.place(Kind.LANDMARK, "smithy", 2885, 3506, 3, tags("anvil"));
        c.place(Kind.EXIT, "taverley road", 2896, 3505, 2, tags("taverley"));
        c.place(Kind.EXIT, "west path", 2871, 3545, 2, tags());
        return c;
    }

    private static Native950LiveCity canifis() {
        Native950LiveCity c = new Native950LiveCity(CANIFIS, "Canifis", "canifis", 3458, 3452, 3532, 3527, 0, new WorldTile(3517, 3515, 0), 12);
        c.place(Kind.BANK, "bank", 3512, 3479, 3, tags("bank"), "Bank booth");
        c.place(Kind.HANGOUT, "bank", 3509, 3481, 3, tags()).weight(10);
        c.place(Kind.HANGOUT, "lodestone", 3515, 3512, 3, tags("lodestone")).weight(4);
        c.place(Kind.HANGOUT, "town square", 3494, 3489, 4, tags()).weight(6);
        c.place(Kind.HANGOUT, "pub", 3492, 3475, 3, tags("pub")).weight(3);
        c.site(Kind.TREES, "swamp trees", 3494, 3520, 5, "Swamp tree").skill(8, 1).weight(2);
        for (Object[] shop : new Object[][]{{"Barker", 3499, 3506}, {"Fidelio", 3475, 3497}, {"Roavar", 3493, 3471}, {"Rufus", 3507, 3496}, {"Sbott", 3490, 3503}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags(shop[0].equals("Sbott") ? "tanner" : "shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Mazchna", 3512, 3509}, {"Achtryn", 3511, 3509}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags("slayer"), (String) npc[0]);
        c.place(Kind.LANDMARK, "town square", 3494, 3488, 3, tags());
        c.place(Kind.LANDMARK, "pub", 3492, 3474, 3, tags("pub"));
        c.place(Kind.EXIT, "slayer tower road", 3482, 3524, 2, tags("slayer"));
        c.place(Kind.EXIT, "west road", 3461, 3486, 2, tags());
        c.place(Kind.EXIT, "south road", 3500, 3455, 2, tags());
        return c;
    }

    private static Native950LiveCity portSarim() {
        Native950LiveCity c = new Native950LiveCity(PORT_SARIM, "Port Sarim", "sarim", 2918, 3163, 3066, 3302, 0, new WorldTile(3011, 3215, 0), 32);
        c.place(Kind.BANK, "rimmington bank", 2947, 3222, 3, tags("bank"), "Bank chest");
        c.place(Kind.HANGOUT, "house portal", 2937, 3224, 3, tags("house", "poh")).weight(9);
        c.place(Kind.HANGOUT, "docks", 3040, 3229, 4, tags("docks", "boat")).weight(7);
        c.place(Kind.HANGOUT, "rimmington", 2955, 3216, 4, tags("rimmington")).weight(4);
        c.place(Kind.HANGOUT, "lodestone", 3011, 3213, 3, tags("lodestone")).weight(4);
        c.place(Kind.HANGOUT, "rimmington bank", 2950, 3224, 3, tags()).weight(6);
        c.place(Kind.ROCKS, "rimmington mine", 2972, 3236, 9, tags("mine"), "Copper rock", "Tin rock", "Gold rock", "Adamantite rock", "Limestone rock").skill(14, 1).weight(12);
        c.place(Kind.FURNACE, "crafting guild furnace", 2926, 3289, 2, tags("furnace", "guild"), "Furnace").skill(13, 1).weight(4);
        c.place(Kind.FURNACE, "port sarim furnace", 3026, 3252, 2, tags("furnace", "smelt"), "Furnace").skill(13, 1).weight(2);
        c.place(Kind.ANVIL, "anvil", 3020, 3253, 2, tags("anvil"), "Anvil").skill(13, 1).weight(2);
        c.place(Kind.RANGE, "range", 2970, 3213, 2, tags("range", "cook"), "Range").skill(7, 1).weight(2);
        c.site(Kind.TREES, "rimmington yews", 2925, 3228, 4, "Yew").skill(8, 70).weight(6);
        c.site(Kind.TREES, "west trees", 2928, 3248, 11, "Tree", "Oak").skill(8, 1).weight(3);
        c.site(Kind.TREES, "sarim willows", 2999, 3170, 6, "Willow").skill(8, 20).weight(4);
        c.place(Kind.FIGHT, "goblins", 2995, 3203, 8, tags("goblins"), "Goblin").weight(5);
        c.place(Kind.FIGHT, "cows", 2944, 3272, 5, tags("cows"), "Cow", "Calf").weight(3);
        c.place(Kind.PICKPOCKET, "townsfolk", 3013, 3236, 6, tags(), "Man", "Woman").skill(17, 1).weight(2);
        for (Object[] shop : new Object[][]{{"Gerrant", 3013, 3225}, {"Wydin", 3014, 3204}, {"Betty", 3012, 3259}, {"Brian", 3025, 3249}, {"Grum", 3013, 3248},
                {"Rommik", 2945, 3196}, {"Shopkeeper", 2947, 3219}, {"Taria", 2940, 3223}, {"Plank maker", 2954, 3231}, {"Almost Master Crafter", 2935, 3280}})
            c.place(Kind.SHOP, (String) shop[0], (Integer) shop[1], (Integer) shop[2], 5, tags("shop"), (String) shop[0]);
        for (Object[] npc : new Object[][]{{"Captain Tobias", 3028, 3216}, {"Monk of Entrana", 3045, 3236}, {"Bard Roberts", 3048, 3259}, {"Gudrik", 3029, 3229},
                {"Estate agent", 2950, 3230}, {"Queen Slime", 2960, 3199}, {"Master Crafter", 2931, 3273}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(), (String) npc[0]);
        c.place(Kind.LANDMARK, "docks", 3043, 3233, 3, tags("docks", "boat"));
        c.place(Kind.LANDMARK, "jail", 3013, 3187, 3, tags("jail"));
        c.place(Kind.LANDMARK, "crafting guild", 2933, 3284, 3, tags("guild", "crafting"));
        c.place(Kind.LANDMARK, "rimmington mine", 2974, 3238, 3, tags("mine"));
        c.place(Kind.LANDMARK, "house portal", 2937, 3222, 2, tags("house", "poh"));
        c.place(Kind.EXIT, "falador road", 3007, 3290, 2, tags("falador"));
        c.place(Kind.EXIT, "draynor road", 3062, 3262, 2, tags("draynor"));
        c.place(Kind.EXIT, "west road", 2922, 3216, 2, tags());
        return c;
    }

    private static Native950LiveCity fortForinthry() {
        Native950LiveCity c = new Native950LiveCity(FORT_FORINTHRY, "Fort Forinthry", "fort", 3256, 3496, 3392, 3610, 0, new WorldTile(3298, 3525, 0), 30);
        // The skilling hub is the Workshop's bank chest on the west side, "always visible regardless of whether the Workshop
        // is built" (wiki "Bank chest (Fort Forinthry)"); hosted portables are "usually found at the Fort Forinthry workshop on
        // world 84" and "better XP rates can often be achieved at the bank chest on the west side" (Pay-to-play Cooking training).
        c.place(Kind.BANK, "workshop chest", 3283, 3555, 1, tags("bank", "workshop"), "Bank chest");
        c.place(Kind.PORTABLES, "workshop portables", 3287, 3555, 4, tags("portables", "workshop")).weight(40);
        c.place(Kind.HANGOUT, "workshop", 3286, 3554, 3, tags("workshop")).weight(12);
        c.place(Kind.BANKER, "copperpot", 3302, 3544, 3, tags("bank"), "Copperpot");
        c.place(Kind.HANGOUT, "courtyard", 3296, 3545, 4, tags("courtyard")).weight(4);
        c.place(Kind.HANGOUT, "lodestone", 3298, 3527, 3, tags("lodestone")).weight(4);
        c.place(Kind.HANGOUT, "raptor", 3290, 3537, 3, tags()).weight(3);
        c.site(Kind.TREES, "fort trees", 3268, 3520, 8, "Tree", "Oak").skill(8, 1).weight(5);
        c.place(Kind.ROCKS, "limestone", 3372, 3502, 4, tags("mine"), "Limestone rock").skill(14, 10).weight(3);
        c.place(Kind.FIGHT, "fetid zombies", 3268, 3572, 12, tags("zombies"), "Fetid zombie").weight(6);
        for (Object[] npc : new Object[][]{{"Bill", 3288, 3556}, {"The Raptor", 3290, 3540}, {"Father Flint", 3323, 3563}, {"Aster", 3302, 3571},
                {"Granny Rowan", 3296, 3568}, {"Mr Mordaut", 3308, 3543}, {"Zoe", 3296, 3558}})
            c.place(Kind.VISIT, (String) npc[0], (Integer) npc[1], (Integer) npc[2], 6, tags(npc[0].equals("The Raptor") ? "slayer" : "x"), (String) npc[0]);
        c.place(Kind.LANDMARK, "workshop", 3285, 3552, 3, tags("workshop", "construction"));
        c.place(Kind.LANDMARK, "chapel", 3322, 3561, 3, tags("church", "altar"));
        c.place(Kind.LANDMARK, "town hall", 3300, 3568, 3, tags());
        c.place(Kind.EXIT, "south gate", 3298, 3500, 2, tags("varrock"));
        return c;
    }

    // ------------------------------------------------------------------ resolution against the live world

    /** Loads collision, resolves sites and builds the walking network. Runs on the world thread at population start. */
    void prepare() {
        for (int x = x0 - 8; x <= x1 + 8; x += 16) for (int y = y0 - 8; y <= y1 + 8; y += 16) World.getRegion(((x >> 6) << 8) | (y >> 6), true);
        World.getRegion(((x1 + 8) >> 6) << 8 | ((y1 + 8) >> 6), true);
        nav = Nav.build(this);
        for (Site s : sites) resolve(s);
    }

    private void resolve(Site s) {
        s.stands.clear(); s.objects.clear();
        switch (s.kind) {
            case BANK: {
                for (WorldObject o : objectsNear(s)) {
                    WorldObject bank = bankForm(o);
                    if (bank != null && (s.names.length == 0 || s.named(bank.getDefinitions().name))) s.objects.add(bank);
                }
                for (WorldObject o : s.objects) for (int[] d : new int[][]{{0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
                    int sizeX = Math.max(1, o.getDefinitions().sizeX), sizeY = Math.max(1, o.getDefinitions().sizeY);
                    for (int i = 0; i < Math.max(sizeX, sizeY); i++) {
                        int tx = o.getX() + (d[0] == 0 ? Math.min(i, sizeX - 1) : d[0] > 0 ? sizeX : -1);
                        int ty = o.getY() + (d[1] == 0 ? Math.min(i, sizeY - 1) : d[1] > 0 ? sizeY : -1);
                        WorldTile t = new WorldTile(tx, ty, plane);
                        boolean known = false; for (WorldTile k : s.stands) if (k.getX() == tx && k.getY() == ty) known = true;
                        if (!known && World.isFloorFree(plane, tx, ty) && !bankerOn(plane, tx, ty) && nav.reachable(t)) s.stands.add(t);
                    }
                }
                break;
            }
            case GE: case BANKER: case HANGOUT: case LANDMARK: case EXIT: case FIRE_LANE: case SHOP: case VISIT: case PORTABLES: {
                for (int dx = -s.radius; dx <= s.radius; dx++) for (int dy = -s.radius; dy <= s.radius; dy++) {
                    WorldTile t = new WorldTile(s.x + dx, s.y + dy, plane);
                    if (World.isFloorFree(plane, t.getX(), t.getY()) && nav.reachable(t)) s.stands.add(t);
                }
                break;
            }
            case TREES: case ROCKS: case FURNACE: case ANVIL: case RANGE: case STALL: case FLAX: {
                for (WorldObject o : originalsNear(s)) {
                    String n = o.getDefinitions().name;
                    if (!s.named(n)) continue;
                    boolean ok;
                    switch (s.kind) {
                        case TREES: ok = Native950Woodcutting.isTree(o); break;
                        case ROCKS: ok = Native950Mining.isRock(o); break;
                        case FURNACE: ok = Native950Smelting.isFurnace(o); break;
                        case ANVIL: ok = Native950Smithing.isStation(o); break;
                        case RANGE: ok = Native950Cooking.isCookingObject(o); break;
                        case FLAX: ok = Native950Pickables.plant(o) != null; break;
                        default: ok = Native950Thieving.isStall(o, 2) || Native950Thieving.isStall(o, 1);
                    }
                    if (ok && nav.reachableNear(o)) s.objects.add(o);
                }
                // Where a player stands to use them: free, reachable tiles beside each object.
                for (WorldObject o : s.objects) {
                    int sx = Math.max(1, o.getDefinitions().sizeX), sy = Math.max(1, o.getDefinitions().sizeY);
                    for (int x = o.getX() - 1; x <= o.getX() + sx; x++) for (int y = o.getY() - 1; y <= o.getY() + sy; y++) {
                        if (x >= o.getX() && x < o.getX() + sx && y >= o.getY() && y < o.getY() + sy) continue;
                        boolean known = false; for (WorldTile k : s.stands) if (k.getX() == x && k.getY() == y) known = true;
                        if (known || !World.isFloorFree(plane, x, y)) continue;
                        WorldTile t = new WorldTile(x, y, plane);
                        if (nav.reachable(t)) s.stands.add(t);
                    }
                }
                break;
            }
            default: break; // FIGHT, PICKPOCKET, FISH, SHEEP resolve live NPCs on demand
        }
        WorldTile centre = s.centre();
        boolean npcSite = s.kind == Kind.FIGHT || s.kind == Kind.PICKPOCKET || s.kind == Kind.FISH || s.kind == Kind.SHEEP;
        if (npcSite) { for (int r = 0; r <= s.radius && s.stands.isEmpty(); r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            WorldTile t = new WorldTile(s.x + dx, s.y + dy, plane);
            if (World.isFloorFree(plane, t.getX(), t.getY()) && nav.reachable(t)) s.stands.add(t);
        } }
        boolean needsObjects = s.kind == Kind.BANK || s.kind == Kind.TREES || s.kind == Kind.ROCKS || s.kind == Kind.FURNACE
                || s.kind == Kind.ANVIL || s.kind == Kind.RANGE || s.kind == Kind.STALL || s.kind == Kind.FLAX;
        s.allStands.clear(); s.allStands.addAll(s.stands);
        s.usable = needsObjects ? !s.objects.isEmpty() && (s.kind != Kind.BANK || !s.stands.isEmpty()) : !s.stands.isEmpty();
        if (!s.usable) System.out.println("[Live bots] " + name + " site unavailable: " + s + " (centre reachable=" + nav.reachable(centre) + ")");
    }

    /** Bank stands are the customer side of each booth: never next to a banker. Re-run once NPCs exist. */
    void refreshBankStands() {
        for (Site s : sites) {
            if (s.kind != Kind.BANK && s.kind != Kind.GE && s.kind != Kind.BANKER) continue;
            List<WorldTile> kept = new ArrayList<>();
            for (WorldTile t : s.allStands) if (!bankerBeside(t)) kept.add(t);
            if (!kept.isEmpty()) { s.stands.clear(); s.stands.addAll(kept); }
        }
    }
    private static boolean bankerBeside(WorldTile t) {
        for (NPC npc : World.getNPCs()) {
            if (npc == null || npc.hasFinished() || npc.getPlane() != t.getPlane()) continue;
            if (Math.max(Math.abs(npc.getX() - t.getX()), Math.abs(npc.getY() - t.getY())) > 1) continue;
            String n = npc.getName();
            if (n != null && (n.equalsIgnoreCase("Banker") || n.equalsIgnoreCase("Grand Exchange clerk") || n.equalsIgnoreCase("Gnome banker")
                    || n.equalsIgnoreCase("Copperpot"))) return true;
        }
        return false;
    }
    private static boolean bankerOn(int plane, int x, int y) {
        for (NPC npc : World.getNPCs()) if (npc != null && !npc.hasFinished() && npc.getX() == x && npc.getY() == y && npc.getPlane() == plane) return true;
        return false;
    }
    /**
     * The bank object a map object shows: itself, or for a multiloc (Fort Forinthry's chests follow each viewer's building
     * varbit) the first form that is a bank, as a copy at the map object's tile. Null when it is not a bank.
     */
    static WorldObject bankForm(WorldObject o) {
        if (o == null) return null;
        if (Native950Bankers.isBankObject(o)) return o;
        ObjectDefinitions d = o.getDefinitions();
        if (d == null || d.transforms == null) return null;
        for (int id : d.transforms) {
            if (id < 0) continue;
            WorldObject form = new WorldObject(id, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane());
            if (form.getDefinitions() != null && form.getDefinitions().transforms == null && Native950Bankers.isBankObject(form)) return form;
        }
        return null;
    }

    /** WorldObject equality is by tile; a wall and a bank chest on one tile are different objects here. */
    private static boolean holds(List<WorldObject> list, WorldObject o) { for (WorldObject k : list) if (k == o) return true; return false; }
    private List<WorldObject> objectsNear(Site s) {
        List<WorldObject> out = new ArrayList<>();
        for (int x = s.x - s.radius - 1; x <= s.x + s.radius + 1; x++) for (int y = s.y - s.radius - 1; y <= s.y + s.radius + 1; y++) {
            Region region = World.getRegion(((x >> 6) << 8) | (y >> 6), true);
            for (int slot = 0; slot < 4; slot++) { WorldObject o = region.getObjectWithSlot(plane, x & 63, y & 63, slot); if (o != null && !holds(out, o)) out.add(o); }
        }
        return out;
    }
    /** Map-placed objects, so a site keeps its trees and rocks through depletion and restarts. */
    private List<WorldObject> originalsNear(Site s) {
        List<WorldObject> out = new ArrayList<>();
        for (int x = s.x - s.radius; x <= s.x + s.radius; x++) for (int y = s.y - s.radius; y <= s.y + s.radius; y++) {
            Region region = World.getRegion(((x >> 6) << 8) | (y >> 6), true);
            WorldObject[] originals = region.getAllObjects(plane, x & 63, y & 63);
            if (originals != null) for (WorldObject o : originals) if (o != null && !holds(out, o)) out.add(o);
            for (int slot = 0; slot < 4; slot++) {
                WorldObject o = region.getObjectWithSlot(plane, x & 63, y & 63, slot);
                if (o == null || holds(out, o)) continue;
                boolean replaced = false;
                for (WorldObject k : out) if (k.getX() == o.getX() && k.getY() == o.getY() && k.getType() == o.getType()) replaced = true;
                if (!replaced) out.add(o);
            }
        }
        return out;
    }

    /** Live NPCs of a site, filtered by name and current availability. */
    static List<NPC> npcs(Site s, int extra) {
        List<NPC> out = new ArrayList<>();
        for (NPC npc : World.getNPCs()) {
            if (npc == null || npc.hasFinished() || npc.isDead() || !npc.isNative950() || npc.getPlane() != s.plane) continue;
            if (Math.max(Math.abs(npc.getX() - s.x), Math.abs(npc.getY() - s.y)) > s.radius + extra) continue;
            if (s.named(npc.getName())) out.add(npc);
        }
        return out;
    }

    // ------------------------------------------------------------------ walking network

    /**
     * Grid samples of free floor plus both sides of every closed door/gate, connected where the shared
     * route finder walks between them without detours. Door edges are only crossed by opening the door.
     */
    static final class Nav {
        final int[] xs, ys;
        final int[][] edges, costs;
        final WorldObject[][] doors;
        final int[] component;
        final int mainComponent, plane;
        final Map<Long, List<Integer>> buckets = new HashMap<>();
        private Nav(int plane, int[] xs, int[] ys, int[][] edges, int[][] costs, WorldObject[][] doors) {
            this.plane = plane; this.xs = xs; this.ys = ys; this.edges = edges; this.costs = costs; this.doors = doors;
            component = new int[xs.length]; Arrays.fill(component, -1);
            int best = -1, bestSize = 0, next = 0;
            for (int i = 0; i < xs.length; i++) {
                if (component[i] >= 0) continue;
                int size = 0; List<Integer> stack = new ArrayList<>(); stack.add(i); component[i] = next;
                while (!stack.isEmpty()) {
                    int n = stack.remove(stack.size() - 1); size++;
                    for (int e : edges[n]) if (component[e] < 0) { component[e] = next; stack.add(e); }
                }
                if (size > bestSize) { bestSize = size; best = next; }
                next++;
            }
            mainComponent = best;
            for (int i = 0; i < xs.length; i++) buckets.computeIfAbsent(key(xs[i] >> 3, ys[i] >> 3), k -> new ArrayList<>()).add(i);
        }
        int size() { return xs.length; }
        int edgeCount() { int n = 0; for (int[] e : edges) n += e.length; return n / 2; }
        private static long key(int bx, int by) { return ((long) bx << 32) ^ (by & 0xffffffffL); }

        static Nav build(Native950LiveCity city) {
            List<int[]> nodes = new ArrayList<>();
            List<WorldObject> doorObjects = new ArrayList<>();
            final int step = 6, plane = city.plane;
            for (int x = city.x0; x <= city.x1; x += step) for (int y = city.y0; y <= city.y1; y += step) {
                int[] free = freeNear(plane, x, y, 2);
                if (free != null && !contains(nodes, free)) nodes.add(free);
            }
            // Closed doors and gates: one node on each side, joined by a door edge.
            List<int[]> doorPairs = new ArrayList<>();
            for (int x = city.x0; x <= city.x1; x++) for (int y = city.y0; y <= city.y1; y++) {
                Region region = World.getRegion(((x >> 6) << 8) | (y >> 6), true);
                WorldObject o = region.getObjectWithSlot(plane, x & 63, y & 63, 0);
                if (o == null || o.getType() != 0 || openOption(o) < 1) continue;
                int[] d = {-1, 0};
                switch (o.getRotation() & 3) { case 0: d = new int[]{-1, 0}; break; case 1: d = new int[]{0, 1}; break; case 2: d = new int[]{1, 0}; break; default: d = new int[]{0, -1}; }
                int ax = x, ay = y, bx = x + d[0], by = y + d[1];
                if (!World.isFloorFree(plane, ax, ay) || !World.isFloorFree(plane, bx, by)) continue;
                int a = indexOf(nodes, ax, ay), b = indexOf(nodes, bx, by);
                if (a < 0) { nodes.add(new int[]{ax, ay}); a = nodes.size() - 1; }
                if (b < 0) { nodes.add(new int[]{bx, by}); b = nodes.size() - 1; }
                doorPairs.add(new int[]{a, b}); doorObjects.add(o);
            }
            int n = nodes.size();
            List<List<Integer>> adj = new ArrayList<>(), cost = new ArrayList<>();
            List<List<WorldObject>> via = new ArrayList<>();
            for (int i = 0; i < n; i++) { adj.add(new ArrayList<>()); cost.add(new ArrayList<>()); via.add(new ArrayList<>()); }
            for (int i = 0; i < n; i++) {
                int[] a = nodes.get(i);
                for (int j = i + 1; j < n; j++) {
                    int[] b = nodes.get(j);
                    int cheb = Math.max(Math.abs(a[0] - b[0]), Math.abs(a[1] - b[1]));
                    if (cheb == 0 || cheb > 13) continue;
                    int length = pathLength(plane, a[0], a[1], b[0], b[1]);
                    if (length < 0 || length > cheb * 3 / 2 + 4) continue;
                    adj.get(i).add(j); cost.get(i).add(length); via.get(i).add(null);
                    adj.get(j).add(i); cost.get(j).add(length); via.get(j).add(null);
                }
            }
            for (int k = 0; k < doorPairs.size(); k++) {
                int a = doorPairs.get(k)[0], b = doorPairs.get(k)[1];
                if (adj.get(a).contains(b)) continue; // already open or passable around it
                adj.get(a).add(b); cost.get(a).add(6); via.get(a).add(doorObjects.get(k));
                adj.get(b).add(a); cost.get(b).add(6); via.get(b).add(doorObjects.get(k));
            }
            int[] xs = new int[n], ys = new int[n]; int[][] edges = new int[n][], costs = new int[n][]; WorldObject[][] doors = new WorldObject[n][];
            for (int i = 0; i < n; i++) {
                xs[i] = nodes.get(i)[0]; ys[i] = nodes.get(i)[1];
                edges[i] = new int[adj.get(i).size()]; costs[i] = new int[edges[i].length]; doors[i] = new WorldObject[edges[i].length];
                for (int e = 0; e < edges[i].length; e++) { edges[i][e] = adj.get(i).get(e); costs[i][e] = cost.get(i).get(e); doors[i][e] = via.get(i).get(e); }
            }
            return new Nav(plane, xs, ys, edges, costs, doors);
        }

        static int openOption(WorldObject o) {
            if (o.getDefinitions() == null || o.getDefinitions().options == null) return -1;
            String[] options = o.getDefinitions().options;
            for (int i = 0; i < Math.min(5, options.length); i++) if ("Open".equalsIgnoreCase(options[i]) && Native950ObjectNavigation.kind(o, i + 1) == Native950ObjectNavigation.Kind.DOOR) return i + 1;
            return -1;
        }
        private static boolean contains(List<int[]> nodes, int[] p) { return indexOf(nodes, p[0], p[1]) >= 0; }
        private static int indexOf(List<int[]> nodes, int x, int y) { for (int i = 0; i < nodes.size(); i++) if (nodes.get(i)[0] == x && nodes.get(i)[1] == y) return i; return -1; }
        private static int[] freeNear(int plane, int x, int y, int radius) {
            for (int r = 0; r <= radius; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++)
                if (World.isFloorFree(plane, x + dx, y + dy)) return new int[]{x + dx, y + dy};
            return null;
        }

        /** Walking length of the shared route finder's exact route, or -1. */
        static int pathLength(int plane, int sx, int sy, int tx, int ty) {
            int count = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, sx, sy, plane, 1, new FixedTileStrategy(tx, ty), false);
            if (count < 0 || RouteFinder.lastIsAlternative()) return -1;
            int[] bx = RouteFinder.getLastPathBufferX(), by = RouteFinder.getLastPathBufferY();
            int length = 0, cx = sx, cy = sy;
            for (int i = count - 1; i >= 0; i--) { length += Math.max(Math.abs(bx[i] - cx), Math.abs(by[i] - cy)); cx = bx[i]; cy = by[i]; }
            return length;
        }

        List<Integer> nearestNodes(int x, int y, int limit) {
            List<Integer> found = new ArrayList<>();
            for (int ring = 0; ring <= 4 && found.size() < limit * 3; ring++)
                for (int bx = (x >> 3) - ring; bx <= (x >> 3) + ring; bx++) for (int by = (y >> 3) - ring; by <= (y >> 3) + ring; by++) {
                    if (Math.max(Math.abs(bx - (x >> 3)), Math.abs(by - (y >> 3))) != ring) continue;
                    List<Integer> bucket = buckets.get(key(bx, by));
                    if (bucket != null) for (int i : bucket) if (component[i] == mainComponent) found.add(i);
                }
            found.sort((a, b) -> Integer.compare(Math.max(Math.abs(xs[a] - x), Math.abs(ys[a] - y)), Math.max(Math.abs(xs[b] - x), Math.abs(ys[b] - y))));
            return found.size() > limit ? found.subList(0, limit) : found;
        }

        /** A tile is reachable when a main-component node walks to it directly. */
        boolean reachable(WorldTile t) {
            if (t.getPlane() != plane) return false;
            for (int i : nearestNodes(t.getX(), t.getY(), 4)) {
                int cheb = Math.max(Math.abs(xs[i] - t.getX()), Math.abs(ys[i] - t.getY()));
                if (cheb == 0) return true;
                if (cheb <= 16 && pathLength(plane, xs[i], ys[i], t.getX(), t.getY()) >= 0) return true;
            }
            return false;
        }
        /** An object is usable when some free tile next to it is reachable. */
        boolean reachableNear(WorldObject o) {
            int sx = Math.max(1, o.getDefinitions().sizeX), sy = Math.max(1, o.getDefinitions().sizeY);
            for (int x = o.getX() - 1; x <= o.getX() + sx; x++) for (int y = o.getY() - 1; y <= o.getY() + sy; y++) {
                if (x >= o.getX() && x < o.getX() + sx && y >= o.getY() && y < o.getY() + sy) continue;
                if (World.isFloorFree(plane, x, y) && reachable(new WorldTile(x, y, plane))) return true;
            }
            return false;
        }

        /** Node path (A*) between two main-component nodes; empty when none. */
        List<Integer> path(int from, int to) {
            int n = xs.length;
            int[] g = new int[n], parent = new int[n];
            Arrays.fill(g, Integer.MAX_VALUE); Arrays.fill(parent, -1);
            PriorityQueue<int[]> open = new PriorityQueue<>((a, b) -> Integer.compare(a[1], b[1]));
            g[from] = 0; open.add(new int[]{from, heuristic(from, to)});
            boolean[] closed = new boolean[n];
            while (!open.isEmpty()) {
                int current = open.poll()[0];
                if (closed[current]) continue;
                if (current == to) break;
                closed[current] = true;
                for (int e = 0; e < edges[current].length; e++) {
                    int next = edges[current][e], cost = g[current] + costs[current][e];
                    if (cost < g[next]) { g[next] = cost; parent[next] = current; open.add(new int[]{next, cost + heuristic(next, to)}); }
                }
            }
            if (g[to] == Integer.MAX_VALUE) return Collections.emptyList();
            List<Integer> path = new ArrayList<>();
            for (int at = to; at != -1; at = parent[at]) path.add(at);
            Collections.reverse(path);
            return path;
        }
        private int heuristic(int a, int b) { return Math.max(Math.abs(xs[a] - xs[b]), Math.abs(ys[a] - ys[b])); }
        WorldObject door(int from, int to) {
            for (int e = 0; e < edges[from].length; e++) if (edges[from][e] == to) return doors[from][e];
            return null;
        }
    }

    static String describe(List<Native950LiveCity> cities) {
        StringBuilder out = new StringBuilder();
        for (Native950LiveCity c : cities) {
            int usable = 0; for (Site s : c.sites) if (s.usable) usable++;
            out.append(c.name).append(": nav ").append(c.nav == null ? 0 : c.nav.size()).append(" nodes/")
               .append(c.nav == null ? 0 : c.nav.edgeCount()).append(" edges, sites ").append(usable).append('/').append(c.sites.size()).append("; ");
        }
        return out.toString().toLowerCase(Locale.ROOT);
    }
}
