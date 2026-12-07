package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.agility.Agility;
import com.rs.game.player.content.agility.BarbarianOutpostAgility;
import com.rs.game.player.content.agility.WildernessCourseAgility;
import com.rs.network.packet.impl.ObjectHandler;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Every Agility course the 950 client can reach apart from the basic Gnome Stronghold course (which
 * keeps its own class and its own 910 lap attribute). The obstacle rows live in
 * {@code resources/native950/agility-courses-950.tsv}; every level, XP and lap bonus in that file is
 * the RS3 wiki value cited in {@code reports/agility.md}, and every id/coordinate/type/rotation was
 * re-found in the paired 950 map and SHA-256 pinned.
 */
final class Native950AgilityCourses {
    private Native950AgilityCourses() { }

    static final int BARBARIAN = 1, WILDERNESS = 2, BURTHORPE = 3, GNOME_ADVANCED = 4, BARBARIAN_ADVANCED = 5, HEFIN = 6, ANACHRONIA = 7, HETS = 8, SHORTCUT = 9;
    /** SKILLS11 agility: courses added by Native950AgilitySkills11 (rows in agility-courses-skills11-950.tsv). */
    static final int APE_ATOLL = 10, WEREWOLF = 11, PYRAMID = 12, BRIMHAVEN = 13;
    /** SKILLS11P2 agility: Dorgesh-Kaan Agility Course (Native950AgilityDorgeshKaan; rows in agility-dorgeshkaan-skills11p2-950.tsv). */
    static final int DORGESH_KAAN = Native950AgilityDorgeshKaan.COURSE;

    /**
     * Het's Oasis "fallen masonry" varbits. Each of the four parents shows a cleared obstacle at
     * state 1; the wiki allows a player to clear them before Eye of Het I, so the port publishes them
     * as cleared (Het's Oasis Agility Course, "Clearing the course").
     */
    static final int[] MASONRY_VARBITS = { 50890, 50891, 50892, 50893 };
    static final int WALK = 0, CLIMB = 1, STONES = 2, HOPS = 3;

    /** Wilderness sword 2/3/4: +5% on the lap bonus, equipped or in the backpack. */
    private static final int[] WILDERNESS_SWORDS = { 37905, 37906, 37907 };
    /** Agility cape/master cape: the perk removes every course failure. */

    static final class Course {
        final int id, lastStage, required, noFail, chartLow, chartHigh;
        final double lapBonus;
        final String name;
        Course(int id, String name, int lastStage, double lapBonus, int required, int noFail) {
            this(id, name, lastStage, lapBonus, required, noFail, 0, 0);
        }
        Course(int id, String name, int lastStage, double lapBonus, int required, int noFail, int chartLow, int chartHigh) {
            this.id = id; this.name = name; this.lastStage = lastStage; this.lapBonus = lapBonus;
            this.required = required; this.noFail = noFail; this.chartLow = chartLow; this.chartHigh = chartHigh;
        }
    }

    private static final Map<Integer, Course> COURSES = new LinkedHashMap<>();
    static {
        // lastStage, lap bonus, level requirement, level at which the course can no longer be failed.
        put(new Course(BARBARIAN, "Barbarian Outpost", 5, 180, 35, 93));
        put(new Course(WILDERNESS, "Wilderness", 4, 498.9, 52, 99));
        put(new Course(BURTHORPE, "Burthorpe", 6, 74.8, 1, 10));
        put(new Course(GNOME_ADVANCED, "advanced Gnome Stronghold", 3, 893, 85, 89));
        put(new Course(BARBARIAN_ADVANCED, "advanced Barbarian Outpost", 5, 1028, 90, 93));
        put(new Course(HEFIN, "Hefin", 5, 720, 77, 0));
        // Anachronia has no ordered lap: its sections and island lap are kept by Native950AgilityAnachronia,
        // and it is the one course whose failure chance the wiki publishes as a success chart (200/240 at 30).
        put(new Course(ANACHRONIA, "Anachronia", -1, 0, Native950AgilityAnachronia.LEVEL[0], 0,
                Native950AgilityAnachronia.SUCCESS_LOW, Native950AgilityAnachronia.SUCCESS_HIGH));
        put(new Course(HETS, "Het's Oasis", 15, 1030, 65, 94));
        // Agility shortcuts are single crossings: every row is a stage -1 entrance with its own experience.
        put(new Course(SHORTCUT, "Agility shortcut", -1, 0, 1, 0));
        // SKILLS11 agility: Ape Atoll (lap bonus 205, no failures from 70), Werewolf (the 264 stick reward is paid by the
        // Agility Trainer, not as a lap bonus), Agility Pyramid (no ordered lap; the doorway pays 700).
        put(new Course(APE_ATOLL, "Ape Atoll", 5, 205, 48, 70));
        put(new Course(WEREWOLF, "Werewolf", 10, 0, 60, 80));
        put(new Course(PYRAMID, "Agility Pyramid", -1, 0, 30, Native950AgilitySkills11.PYRAMID_NO_FAIL));
        put(new Course(BRIMHAVEN, "Brimhaven Agility Arena", -1, 0, 1, 99));
        // SKILLS11P2 agility: Dorgesh-Kaan - no ordered lap; Turgall pays per delivered part (Native950AgilityDorgeshKaan).
        put(new Course(DORGESH_KAAN, "Dorgesh-Kaan", -1, 0, 80, 99));
    }
    private static void put(Course c) { COURSES.put(c.id, c); }
    static Course course(int id) { return COURSES.get(id); }

    static final class Obstacle {
        final int id, x, y, plane, type, rotation, course, stage, level, movement, render, animation, duration, fail;
        /** Varbit child the client actually shows (Het's Oasis fallen masonry), or -1 for a plain object. */
        final int child;
        final boolean boostable;
        final double xp;
        final String option;
        final WorldTile entry, end;
        final List<WorldTile> path;
        Obstacle(String[] r) {
            course = Integer.parseInt(r[0]); stage = Integer.parseInt(r[1]); id = Integer.parseInt(r[2]);
            x = Integer.parseInt(r[3]); y = Integer.parseInt(r[4]); plane = Integer.parseInt(r[5]);
            type = Integer.parseInt(r[6]); rotation = Integer.parseInt(r[7]); option = r[8];
            level = Integer.parseInt(r[9]); boostable = Integer.parseInt(r[10]) != 0; xp = Double.parseDouble(r[11]);
            entry = new WorldTile(Integer.parseInt(r[12]), Integer.parseInt(r[13]), Integer.parseInt(r[14]));
            end = new WorldTile(Integer.parseInt(r[15]), Integer.parseInt(r[16]), Integer.parseInt(r[17]));
            movement = r[18].equals("WALK") ? WALK : r[18].equals("CLIMB") ? CLIMB : r[18].equals("STONES") ? STONES : HOPS;
            render = Integer.parseInt(r[19]); animation = Integer.parseInt(r[20]); duration = Integer.parseInt(r[21]);
            fail = Native950AgilityFailure.mode(r[22]);
            child = r.length > 24 && !r[24].equals("-") ? Integer.parseInt(r[24]) : -1;
            List<WorldTile> hops = new ArrayList<>();
            if (!r[23].equals("-")) for (String hop : r[23].split(";")) {
                String[] parts = hop.split(",");
                hops.add(new WorldTile(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2])));
            }
            hops.add(end);
            path = Collections.unmodifiableList(hops);
        }
        boolean matches(WorldObject o) {
            return o != null && id == o.getId() && x == o.getX() && y == o.getY() && plane == o.getPlane()
                    && type == o.getType() && rotation == o.getRotation();
        }
        /** The definition whose options the client shows for this row: the varbit child when there is one. */
        com.rs.cache.loaders.ObjectDefinitions shown(WorldObject o) {
            return child == -1 ? o.getDefinitions() : com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(child);
        }
    }

    // ---------------------------------------------------------------- Hefin light creature
    /**
     * The sixth Hefin obstacle, "Merge with light creature" (Hefin Agility Course), added at merge
     * round 2. Without it a lap paid five obstacles plus the lap bonus - 1,120 of the retail 1,200
     * at level 77.
     *
     * <p>reports/agility.md prescribed <b>NPC 2021</b>. That is wrong for this cache and the id is
     * not used here: 2021 is the Lumbridge Swamp Caves light creature and carries
     * {@code [Travel, -, Travel across cavern, Travel into cavern, -]}. A sweep of every NPC in the
     * 950 file found exactly two with a "Merge with" option - <b>20274</b> and <b>20276</b>, both
     * named "Light creature" - so both are admitted and the one placed at the lap end is 20274.
     * The interaction is additionally fenced to the lap-end tile, so a "Merge with" light creature
     * anywhere else (the Hall of Memories carries the same option) never pays Agility experience.</p>
     */
    static final int[] HEFIN_LIGHT_NPCS = { 20274, 20276 };
    static final int HEFIN_LIGHT_STAGE = 5;
    /** SKILLS15 agility: the top of the Hefin Tower, "Light creature (Hefin Agility Course)" map pin 2186,3415 plane 2 (was a guessed 2177,3400,1). */
    static final WorldTile HEFIN_LIGHT_TILE = new WorldTile(2186, 3415, 2);
    /** Where the lap resumes: the entry tile of Hefin stage 0. */
    private static final WorldTile HEFIN_LAP_START = new WorldTile(2176, 3402, 1);
    private static final java.util.Set<Integer> HEFIN_POPULATED = new java.util.HashSet<>();

    static final List<Obstacle> OBSTACLES;
    static {
        List<Obstacle> rows = new ArrayList<>();
        for (String[] r : Native950AgilityAssets.rows("agility-courses-950.tsv")) rows.add(new Obstacle(r));
        for (String[] r : Native950AgilityAssets.rows("agility-anachronia-950.tsv")) rows.add(new Obstacle(r));
        for (String[] r : Native950AgilityAssets.rows("agility-hets-950.tsv")) rows.add(new Obstacle(r));
        for (String[] r : Native950AgilityAssets.rows("agility-shortcuts-950.tsv")) rows.add(new Obstacle(r));
        // SKILLS11 agility: shortcut census and the Ape Atoll / Werewolf / Agility Pyramid course tables.
        for (String[] r : Native950AgilityAssets.rows("agility-shortcuts-skills11-950.tsv")) rows.add(new Obstacle(r));
        for (String[] r : Native950AgilityAssets.rows("agility-courses-skills11-950.tsv")) rows.add(new Obstacle(r));
        // SKILLS11P2 agility: the remaining "List of current shortcuts" rows placed by probe (incl. an option-2 obstacle).
        for (String[] r : Native950AgilityAssets.rows("agility-shortcuts-skills11p2-950.tsv")) rows.add(new Obstacle(r));
        for (String[] r : Native950AgilityAssets.rows("agility-dorgeshkaan-skills11p2-950.tsv")) rows.add(new Obstacle(r));
        for (String[] r : Native950AgilityAssets.rows("agility-shortcuts-skills15-950.tsv")) rows.add(new Obstacle(r)); // SKILLS15 agility: Yanille rocks/ledge/monkey bars, Edgeville crevice, Cairn Isle and Death Plateau rocks
        // The sixth Hefin obstacle is an NPC, not a map object, so it has no row in the scenery
        // table. Object id -1 can never match a WorldObject, which keeps it out of every object
        // route; it exists so the ordered-lap bookkeeping in complete(...) has a stage 5 to award.
        rows.add(new Obstacle(new String[] {
                String.valueOf(HEFIN), String.valueOf(HEFIN_LIGHT_STAGE), "-1",
                String.valueOf(HEFIN_LIGHT_TILE.getX()), String.valueOf(HEFIN_LIGHT_TILE.getY()), String.valueOf(HEFIN_LIGHT_TILE.getPlane()),
                "-1", "0", "Merge with", "77", "0", "1.0",
                String.valueOf(HEFIN_LIGHT_TILE.getX()), String.valueOf(HEFIN_LIGHT_TILE.getY()), String.valueOf(HEFIN_LIGHT_TILE.getPlane()),
                String.valueOf(HEFIN_LAP_START.getX()), String.valueOf(HEFIN_LAP_START.getY()), "1",
                "WALK", "-1", "-1", "0", "NONE", "-" }));
        OBSTACLES = Collections.unmodifiableList(rows);
    }

    private static boolean isHefinLightNpc(int id) {
        for (int known : HEFIN_LIGHT_NPCS) if (known == id) return true;
        return false;
    }

    /** True for the light creature standing at the Hefin lap end, on its "Merge with" option. */
    static boolean handlesLightCreature(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5 || !isHefinLightNpc(npc.getId())) return false;
        if (npc.getPlane() != HEFIN_LIGHT_TILE.getPlane()
                || Math.abs(npc.getX() - HEFIN_LIGHT_TILE.getX()) > 2
                || Math.abs(npc.getY() - HEFIN_LIGHT_TILE.getY()) > 2) return false;
        return "Merge with".equalsIgnoreCase(npc.getNative950MenuOption(option));
    }

    /** Finishes the lap: the sixth obstacle's experience plus the lap bonus, then back to the start. */
    static boolean mergeLightCreature(Player p, NPC npc, int option) {
        if (p == null || !p.isNative950() || !handlesLightCreature(npc, option)) return false;
        Course c = course(HEFIN);
        if (p.getSkills().getLevelForXp(Skills.AGILITY) < c.required) {
            p.sendMessage("You need an Agility level of " + c.required + " to use the " + c.name + " course.");
            return false;
        }
        if (Math.abs(p.getX() - npc.getX()) > 1 || Math.abs(p.getY() - npc.getY()) > 1
                || p.getPlane() != npc.getPlane()) return false;
        p.resetWalkSteps(); p.setRouteEvent(null); Native950FaceLock.lock(p,npc);
        double xp = complete(p, HEFIN, HEFIN_LIGHT_STAGE);
        if (xp > 0) Native950AgilityBoosts.award(p, xp); // SKILLS11 agility
        p.setNextWorldTile(new WorldTile(HEFIN_LAP_START));
        p.sendMessage("You merge with the light creature and drift back to the start of the course.");
        return true;
    }

    /** True for the authored light-creature row, so the world roster audit can source it. */
    public static boolean isAuthoredLightCreature(int id, int x, int y, int plane) {
        return isHefinLightNpc(id) && x == HEFIN_LIGHT_TILE.getX() && y == HEFIN_LIGHT_TILE.getY()
                && plane == HEFIN_LIGHT_TILE.getPlane();
    }

    /** The region the authored light creature stands in, for the roster audit's region loading. */
    public static int lightCreatureRegion() {
        return ((HEFIN_LIGHT_TILE.getX() >> 6) << 8) + (HEFIN_LIGHT_TILE.getY() >> 6);
    }

    /**
     * Live hook: {@code Native950World.drainSpawnRegions} calls this as each map region finishes
     * loading, beside the Archaeology, Invention, Divination and Necromancy placements.
     */
    public static synchronized int populateRegion(int regionId) {
        if (regionId != lightCreatureRegion() || com.rs.cache.Cache.STORE == null
                || !com.rs.cache.Cache.isFlatReadOnly()) return 0;
        com.rs.cache.loaders.NPCDefinitions d =
                com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(HEFIN_LIGHT_NPCS[0]);
        if (d == null || d.decodeFailure != null || d.size < 1 || d.size > 255) return 0;
        for (NPC existing : com.rs.game.World.getNPCs())
            if (existing != null && isHefinLightNpc(existing.getId())
                    && existing.getX() == HEFIN_LIGHT_TILE.getX()
                    && existing.getY() == HEFIN_LIGHT_TILE.getY()
                    && existing.getPlane() == HEFIN_LIGHT_TILE.getPlane()) return 0;
        NPC npc = NPC.createNative950Diagnostic(HEFIN_LIGHT_NPCS[0], new WorldTile(HEFIN_LIGHT_TILE));
        if (!Native950AuthoredSources.placeAuthored(npc, null, 0, "agilityCourses")) return 0;
        HEFIN_POPULATED.add(Integer.valueOf(regionId));
        System.out.println("[Valthyron952] region " + regionId + ": Hefin light creature placed");
        return 1;
    }

    static boolean handles(WorldObject o) { return handles(o, 1); }

    /**
     * SKILLS11P2 agility: a row claims the menu option whose label is its own option, so an obstacle whose Agility action
     * is not the first option (God Wars Dungeon boulder: [Lift, Squeeze past]) routes through the same engine.
     */
    static boolean handles(WorldObject o, int option) {
        if (option < 1 || option > 5) return false;
        // Brimhaven Dungeon spiky-pit stones: every Jump-from stone in the chain shares the same crossing.
        // Only the two bank ends are table rows; the middle stones still publish Jump-from and must route.
        if (brimhavenPitStone(o)) {
            Native950Agility.verifyCacheBindings();
            String[] options = o.getDefinitions() == null ? null : o.getDefinitions().options;
            return options != null && options.length >= option && "Jump-from".equalsIgnoreCase(options[option - 1]);
        }
        for (Obstacle row : OBSTACLES) if (row.matches(o)) {
            Native950Agility.verifyCacheBindings();
            String[] options = row.shown(o).options;
            if (options != null && options.length >= option && row.option.equalsIgnoreCase(options[option - 1])) return true;
        }
        return false;
    }

    /**
     * Brimhaven Dungeon "spiky pit" stepping stones (Shortcuts / Points of No Return). The map places six
     * Jump-from stones; the shortcut table only authors the two bank ends. Any stone in the pit is the same
     * crossing, started from the bank the player is already standing on.
     */
    private static boolean brimhavenPitStone(WorldObject o) {
        if (o == null || o.getPlane() != 0 || o.getType() != 22) return false;
        int id = o.getId(), x = o.getX(), y = o.getY();
        if (id != 77570 && id != 77571 && id != 77572) return false;
        return x >= 2647 && x <= 2649 && y >= 9558 && y <= 9561;
    }

    private static boolean brimhavenPitCrossing(Obstacle row) {
        if (row == null || row.course != SHORTCUT || row.plane != 0) return false;
        return (row.id == 77572 && row.x == 2647 && row.y == 9558)
                || (row.id == 77570 && row.x == 2649 && row.y == 9561);
    }

    /** True when some row matches the object on the option it is drawn with (any option). */
    private static boolean handlesAny(WorldObject o) {
        for (int option = 1; option <= 5; option++) if (handles(o, option)) return true;
        return false;
    }

    /**
     * True when {@code clickedId} is the varbit child this map object is published as, so a click on
     * the cleared Het's Oasis obstacle resolves to the masonry parent the map actually holds.
     */
    static boolean matchesChild(WorldObject o, int clickedId) {
        for (Obstacle row : OBSTACLES) if (row.child == clickedId && row.matches(o)) return true;
        return false;
    }

    /** Publishes the Het's Oasis fallen masonry as cleared for one native player. */
    static void publishVariables(Player p) {
        for (int varbit : MASONRY_VARBITS) {
            if (!Native950AgilityAssets.pinned("varbit", varbit)) return;
            p.getVarsManager().sendVarBit(varbit, 1);
        }
        Native950AgilitySkills11P2.publishVariables(p); // SKILLS11P2 agility: Observatory plant
    }

    static Obstacle select(Player p, WorldObject o) {
        if (p == null || !handlesAny(o)) return null; // SKILLS11P2 agility: option-N rows
        Obstacle best = null; int distance = Integer.MAX_VALUE;
        // Pit stones: ignore the clicked id and pick the authored bank-end row whose entry is closest.
        // That lets a north-bank click on the south stone (or any middle stone) start the north->south hop
        // instead of pathfinding across the pit to the far entry.
        if (brimhavenPitStone(o)) {
            for (Obstacle row : OBSTACLES) if (brimhavenPitCrossing(row) && row.entry.getPlane() == p.getPlane()) {
                int next = Math.abs(row.entry.getX() - p.getX()) + Math.abs(row.entry.getY() - p.getY());
                if (next < distance) { best = row; distance = next; }
            }
            return best;
        }
        for (Obstacle row : OBSTACLES) if (row.matches(o) && row.entry.getPlane() == p.getPlane()) {
            int next = Math.abs(row.entry.getX() - p.getX()) + Math.abs(row.entry.getY() - p.getY());
            if (next < distance) { best = row; distance = next; }
        }
        return best;
    }

    static WorldTile approach(Player p, WorldObject o) { Obstacle row = select(p, o); return row == null ? null : new WorldTile(row.entry); }

    /** The level a row's requirement is measured against; Hefin ignores boosts per its wiki page. */
    static int effectiveLevel(Player p, Obstacle row) {
        return row.boostable ? p.getSkills().getLevel(Skills.AGILITY) : p.getSkills().getLevelForXp(Skills.AGILITY);
    }

    static boolean start(Player p, WorldObject o, WorldTile entry) {
        Obstacle row = select(p, o);
        if (row == null || !p.isNative950() || entry == null || !entry.matches(row.entry) || !entry.matches(p) || !Native950Mining.current(o)) return false;
        String refusal = Native950AgilitySkills11.refusal(p, row); // SKILLS11 agility: greegree, ring of charos, deathslide headgear
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (effectiveLevel(p, row) < row.level) { Agility.hasLevel(p, row.level); return false; }
        // A failed route must never strand the player inside blocked scenery.
        World.getRegion(row.end.getRegionId(), true); // SKILLS11 agility: long climbs (pyramid, rubble, trapdoor) land outside the loaded map
        if (!World.isFloorFree(row.end.getPlane(), row.end.getX(), row.end.getY(), p.getSize()) && !Native950AgilitySkills11.landsOnScenery(row)) return false;
        return p.getActionManager().setAction(new CourseAction(o, row));
    }

    // ---- lap state -------------------------------------------------------------------------------

    private static String key(int course) { return "Native950AgilityCourse" + course; }
    private static final String HETS_FAILS = "Native950AgilityHetsFails";

    /**
     * Het's Oasis Agility Course: "Each failed obstacle adds 1 stack. Upon completing the course, the
     * lap bonus XP is reduced by 1% per stack." The tally is bounded by the sixteen obstacles of a lap.
     */
    static int hetsFails(Player p) {
        Integer stacks = (Integer) p.getTemporaryAttributtes().get(HETS_FAILS);
        return stacks == null ? 0 : Math.max(0, Math.min(course(HETS).lastStage + 1, stacks));
    }
    static void addHetsFail(Player p) { p.getTemporaryAttributtes().put(HETS_FAILS, hetsFails(p) + 1); }

    static int stage(Player p, int course) {
        if (course == BARBARIAN) return BarbarianOutpostAgility.getStage(p);
        if (course == WILDERNESS) return WildernessCourseAgility.getStage(p);
        Integer stage = (Integer) p.getTemporaryAttributtes().get(key(course));
        return stage == null ? -1 : stage;
    }
    static void clear(Player p, int course) {
        if (course == BARBARIAN) BarbarianOutpostAgility.removeStage(p);
        else if (course == WILDERNESS) WildernessCourseAgility.removeStage(p);
        else p.getTemporaryAttributtes().remove(key(course));
        // A lap that ends (finished or abandoned) never carries its failure stacks into the next one.
        if (course == HETS) p.getTemporaryAttributtes().remove(HETS_FAILS);
        Native950AgilitySkills11.clearFailure(p, course); // SKILLS11 agility: perfect-lap tracking
    }
    static void stage(Player p, int course, int stage) {
        if (course == BARBARIAN) BarbarianOutpostAgility.setStage(p, stage);
        else if (course == WILDERNESS) WildernessCourseAgility.setStage(p, stage);
        else p.getTemporaryAttributtes().put(key(course), stage);
    }

    // ---- rewards ---------------------------------------------------------------------------------

    private static boolean carries(Player p, int[] ids) {
        for (int id : ids) {
            if (p.getEquipment() != null && p.getEquipment().getItems() != null && p.getEquipment().getItems().containsOne(new com.rs.game.item.Item(id, 1))) return true;
            if (p.getInventory() != null && p.getInventory().containsItem(id, 1)) return true;
        }
        return false;
    }

    /**
     * Hefin scales both the per-obstacle XP and the lap bonus in five-level bands and ignores boosts
     * (Hefin Agility Course). index 0 = level 77, 4 = level 97.
     */
    private static final double[] HEFIN_OBSTACLE = { 80, 93.33, 106.66, 120, 133.33 };
    private static final double[] HEFIN_LAP = { 720, 840, 960, 1080, 1200 };
    static int hefinBand(int baseLevel) {
        return baseLevel >= 97 ? 4 : baseLevel >= 92 ? 3 : baseLevel >= 87 ? 2 : baseLevel >= 82 ? 1 : 0;
    }
    static double obstacleXp(Player p, Obstacle row) {
        if (row.course != HEFIN) return row.xp;
        return HEFIN_OBSTACLE[hefinBand(p.getSkills().getLevelForXp(Skills.AGILITY))];
    }
    /** Wilderness sword 2 or better, equipped or in the backpack: +5% base experience on the lap bonus. */
    static double wildernessLapBonus(boolean sword) {
        double base = course(WILDERNESS).lapBonus;
        return sword ? Math.round(base * 1.05 * 10) / 10.0 : base;
    }
    /** Het's Oasis: the 1,030 lap bonus loses 1% (10.3) for every obstacle failed during the lap. */
    static double hetsLapBonus(int fails) {
        double bonus = course(HETS).lapBonus * (1 - 0.01 * Math.max(0, Math.min(course(HETS).lastStage + 1, fails)));
        return Math.round(bonus * 10) / 10.0;
    }
    static double lapBonus(Player p, Course c) {
        if (c.id == HEFIN) return HEFIN_LAP[hefinBand(p.getSkills().getLevelForXp(Skills.AGILITY))];
        if (c.id == WILDERNESS) return wildernessLapBonus(carries(p, WILDERNESS_SWORDS));
        if (c.id == HETS) return hetsLapBonus(hetsFails(p));
        return c.lapBonus;
    }

    // ---- failure ---------------------------------------------------------------------------------

    /** Roll source; the acceptance program pins it so a routed lap is deterministic. */
    static java.util.function.DoubleSupplier rolls = new java.util.function.DoubleSupplier() {
        public double getAsDouble() { return ThreadLocalRandom.current().nextDouble(); }
    };

    /** True when the obstacle is failed this attempt. The Agility cape perk removes every failure. */
    static boolean fails(Player p, Obstacle row) {
        if (row.fail == Native950AgilityFailure.NONE) return false;
        if (Native950SkillcapePerks.agility(p) || Native950LeagueRelics.goldenTouch(p)) return false;
        if (Native950AgilitySkills11.owns(row.course)) return Native950AgilitySkills11.fails(p, row) // SKILLS11 agility
                && (row.course == BRIMHAVEN && Native950AgilityArena.unsafePlank(row) || !Native950AgilitySkills15.saved(p)); // SKILLS15 agility: toadflax incense (not the cracked plank)
        Course c = course(row.course);
        int level = p.getSkills().getLevel(Skills.AGILITY);
        double published = Native950AgilitySkills15.success(p, row); // SKILLS15 agility: the obstacle page's published success chart
        double success = !Double.isNaN(published) ? published : c.chartLow > 0 ? Native950AgilityFailure.chartSuccess(level, c.chartLow, c.chartHigh)
                : Native950AgilityFailure.rampSuccess(level, c.required, c.noFail);
        boolean failed = rolls.getAsDouble() >= success && !Native950AgilitySkills15.saved(p); // SKILLS15 agility: toadflax incense
        if (failed) Native950AgilitySkills11.noteFailure(p, row.course); // SKILLS11 agility: agile legs/top count perfect laps
        return failed;
    }

    /** Wiki life points to engine hit points (10 LP each); a remainder rounds up with probability remainder/10. */
    private static int engineHitpointsFromWikiLifePoints(int lifePoints) {
        if (lifePoints <= 0) return 0;
        int whole = lifePoints / 10, remainder = lifePoints % 10;
        return remainder > 0 && com.rs.utils.Utils.random(10) < remainder ? whole + 1 : whole;
    }

    static void hurt(Player p, Obstacle row) {
        // r6 skillingfix: the published formulas ("floor(lp/7.75)+8") are in life points; the engine counts one hit
        // point per ten, so evaluate on life points and convert back (round 5 added +8 engine = 80 LP).
        int damage = engineHitpointsFromWikiLifePoints(Native950AgilityFailure.damage(row.fail, p.getHitpoints() * 10, p.hasSkull()));
        damage = Math.min(damage, Math.max(0, p.getHitpoints() - 1));
        if (damage <= 0) return;
        // Native life points/display are owned here, as in Native950Thieving.
        p.setHitpoints(p.getHitpoints() - damage);
        p.getNextHits().add(new Hit(p, damage, Hit.HitLook.REGULAR_DAMAGE, 0));
        p.addHitBars();
        p.refreshHitPoints();
    }

    // ---- completion ------------------------------------------------------------------------------

    /** Canonical row for a course stage; used by the unit tests and by {@link #complete(Player,int,int)}. */
    static Obstacle row(int course, int stage) {
        for (Obstacle row : OBSTACLES) if (row.course == course && row.stage == stage) return row;
        return null;
    }

    static double complete(Player p, int course, int stage) {
        Obstacle row = row(course, stage);
        return row == null ? 0 : complete(p, row, false);
    }

    /**
     * Awards a finished obstacle and maintains the ordered lap state. Every obstacle pays its own XP;
     * the lap bonus is added on the course's last stage and only when every earlier stage was done in
     * order, exactly as the wiki describes for skipped or failed obstacles.
     */
    static double complete(Player p, Obstacle row, boolean failedButPassed) {
        if (Native950AgilitySkills11.owns(row.course)) return Native950AgilitySkills11.complete(p, row, failedButPassed); // SKILLS11 agility
        Course c = course(row.course);
        // Anachronia keeps a set of traversed obstacles per section instead of an ordered lap, and a
        // failed obstacle is still traversed for full experience (only the 5% life-point hit differs).
        if (row.course == ANACHRONIA) { Native950AchievementAgility.crossed(p,row); return row.xp + Native950AgilityAnachronia.traverse(p, row.stage); }
        if (row.stage == -2) return obstacleXp(p, row);      // neutral link inside a lap
        if (row.stage < 0) { clear(p, row.course); return obstacleXp(p, row); }
        int previous = stage(p, row.course);
        double xp = obstacleXp(p, row) * (row.course == HEFIN ? Native950AgilityHefin.multiplier(p) : 1); // SKILLS15 agility: Hefin course multiplier "1.2x XP"
        if (failedButPassed && row.fail == Native950AgilityFailure.PASS_NOLAP) { clear(p, row.course); return xp; }
        // Het's Oasis: a failed obstacle is still traversed, pays 1 XP and costs 1% of the lap bonus.
        if (failedButPassed && row.fail == Native950AgilityFailure.PASS_ONE_XP) {
            xp = 1; addHetsFail(p); p.sendMessage("You fail the obstacle.");
        }
        if (row.stage == c.lastStage) {
            // The bonus is read before clear(), which retires the lap state and the failure stacks.
            double bonus = previous == c.lastStage - 1 ? lapBonus(p, c) * (c.id == HEFIN ? Native950AgilityHefin.multiplier(p) : 1) : 0; // SKILLS15 agility: Hefin course multiplier
            boolean perfect = !Native950AgilitySkills11.failedThisLap(p, row.course); // SKILLS11 agility
            clear(p, row.course);
            if (previous == c.lastStage - 1) {
                xp += Native950LeagueRelics.lap(p, Native950AgilitySkills11P2.lapBonus(p, bonus)); // SKILLS11P2 agility: collector's insignia
                p.addLapsRan();
                Native950AgilityProgress.recordLap(p, c.id);
                if (c.id == BURTHORPE) Native950LeaguesGlobal.burthorpeLap(p);
                if (c.id == WILDERNESS) Native950LeaguesGlobal.wildernessLap(p);
                if (c.id == HEFIN) Native950LeaguesGlobal.hefinLap(p);
                if (c.id == HETS) Native950LeaguesDesert.hetsLap(p);
                Native950AgilitySkills11.perfectLap(p, c.id, perfect); // SKILLS11 agility: agile legs/top
                String lapText = Native950AgilitySkills15.lapMessage(p, c.id, "You have completed the " + c.name + " Agility course."); // SKILLS15 agility: Burthorpe transcript
                if (lapText != null) p.sendMessage(lapText);
                if (c.id == HEFIN) Native950AgilityHefin.lapDone(p); // SKILLS15 agility: Hefin timer, shortcuts, reward roll, multiplier
            }
        } else if (row.stage == 0) stage(p, row.course, 0);
        else if (previous == row.stage - 1) stage(p, row.course, row.stage);
        else clear(p, row.course);
        if (row.course == HEFIN && row.stage >= 0 && row.stage < c.lastStage) Native950AgilityHefin.obstacleDone(p, row); // SKILLS15 agility: checkpoint + velocity
        return xp;
    }

    /**
     * Wilderness Agility Course gates 65365/65367: "the player will automatically try to cross the ridge when opening
     * either gate". Swing the leaf open, walk the ridge, then let the temporary spawn restore the closed leaf.
     */
    private static boolean wildernessGate(Obstacle row) {
        return row != null && row.course == WILDERNESS && (row.id == 65365 || row.id == 65367);
    }

    /** One tick per ridge tile, then two ticks to clear the doorway before the leaf shuts (Cooks' Guild pattern). */
    private static long wildernessGateOpenMillis(Obstacle row) {
        int tiles = Math.max(Math.abs(row.end.getX() - row.entry.getX()), Math.abs(row.end.getY() - row.entry.getY()));
        return Math.max(1, tiles) * 600L + 1200L;
    }

    private static final class CourseAction extends Action {
        final WorldObject object; final Obstacle row;
        Object controller; boolean running, started, done, ownTeleport, failedPass, refused, gateOpen;
        int ticks, stoneX, hop;
        /** SKILLS15 agility: exact-move presentation (Native950AgilitySkills15.forced) and per-hop exact moves for stones. */
        final boolean forced; boolean forceOwned, keepLap; int forceDue = -1; WorldTile forceTarget;
        CourseAction(WorldObject object, Obstacle row) { this.object = object; this.row = row; stoneX = row.entry.getX(); forced = Native950AgilitySkills15.forced(row); }

        public boolean start(Player p) {
            if (p.isLocked() || p.isDead() || !p.isActive() || p.hasFinished() || p.hasWalkSteps() || p.getNextWalkDirection() != -1
                    || p.hasTeleported() || p.getNextWorldTile() != null || p.isNative950ForceMovementActive() || p.getNextForceMovement() != null) return false;
            // SKILLS15 agility: Wilderness stepping stones roll their failure on the third stone ("The players can only fail on the third stone").
            // Wilderness gates: roll first so a failed open can shut quickly; a successful open stays until the ridge walk ends.
            boolean failNow = Native950AgilitySkills15.failHop(row) == 0 && fails(p, row);
            if (wildernessGate(row)) {
                long openFor = failNow && !Native950AgilityFailure.passesAnyway(row.fail) ? 2400L : wildernessGateOpenMillis(row);
                gateOpen = ObjectHandler.handleDoor(p, object, openFor);
            }
            if (failNow) {
                if (Native950AgilitySkills11.applyFall(p, row)) { refused = true; started = true; setActionDelay(p, 2); return true; } // SKILLS11 agility
                if (!Native950AgilityFailure.passesAnyway(row.fail)) {
                    // The obstacle is not traversed: the player keeps their lap position (SKILLS15 agility: a published fall
                    // drops them into the pit / onto the ground below instead of leaving them on the entry tile).
                    hurt(p, row);
                    String text = Native950AgilitySkills15.message(row, "fail");
                    p.sendMessage(text != null ? text : "You lose your footing and fail to cross the obstacle.");
                    WorldTile landing = Native950AgilitySkills15.landing(row);
                    if (landing != null) {
                        int lap = stage(p, row.course);
                        if (lap >= 0) stage(p, row.course, Native950AgilitySkills15.stageAfterFall(row, lap));
                        p.resetWalkSteps(); p.setNextWorldTile(landing);
                    }
                    refused = true; started = true; setActionDelay(p, 2);
                    return true;
                }
                failedPass = true;
            }
            Native950AchievementAgility.started(p,row);
            controller = p.getControlerManager().getControler(); running = p.getRun(); started = true; p.lock(); p.setRunHidden(false);
            p.setNextFaceWorldTile(row.end); setActionDelay(p, 0);
            Native950AgilitySkills15.send(p, row, "start"); // SKILLS15 agility: transcript start text
            if (row.render != -1) p.getAppearence().setRenderEmote(row.render);
            // SKILLS15 agility: stones/hops play their jump on every hop (below), not once more in place before the first.
            if (row.animation != -1 && row.movement != STONES && row.movement != HOPS) p.setNextAnimation(new Animation(row.animation));
            if (row.movement == WALK) p.addWalkSteps(row.end.getX(), row.end.getY(), 32, false);
            if (forced) { // SKILLS15 agility: exact move with the obstacle sequence; the rope plays its own loc animation
                int loc = Native950AgilitySkills15.locAnimation(row);
                if (loc != -1) Native950QuestPresentation.locAnim(object, loc);
                force(p, Native950AgilitySkills15.forceDelay(row), row.end, Native950AgilitySkills15.forceArrival(row));
            }
            return true;
        }

        /** SKILLS15 agility: one exact move; the server endpoint arrives through the native force-movement schedule. */
        private void force(Player p, int delay, WorldTile to, int arrive) {
            forceOwned = true; forceTarget = new WorldTile(to); forceDue = ticks + arrive;
            p.setNextForceMovement(Native950AgilitySkills15.exactMove(new WorldTile(p), delay, to, arrive));
        }
        /** A pending/arrived endpoint this action's own exact move produced (the start tile at the first arrival, or the target). */
        private boolean ownForceTile(WorldTile t) { return forceOwned && t != null && (forceTarget != null && forceTarget.matches(t) || row.entry.matches(t) || expectedTile().matches(t)); }

        public boolean process(Player p) {
            if (refused) return false;
            // A swung-open wilderness gate is a temporary spawn; the map original is gone until the timer restores it.
            if (!p.isActive() || p.hasFinished() || p.isDead() || ticks > 50 || (!gateOpen && !Native950Mining.current(object))
                    || controller != p.getControlerManager().getControler() || !forceOwned && (p.isNative950ForceMovementActive() || p.getNextForceMovement() != null)) return false;
            if (p.getNextWorldTile() != null && (!ownTeleport || !expectedTile().matches(p.getNextWorldTile())) && !ownForceTile(p.getNextWorldTile()) && !keepLap) return false;
            if (p.hasTeleported() && (!ownTeleport || !expectedTile().matches(p)) && !ownForceTile(p) && !keepLap) return false;
            if (p.getPlane() != row.entry.getPlane() && (!ownTeleport && !forceOwned || p.getPlane() != row.end.getPlane() && p.getPlane() != expectedTile().getPlane())) return false; // SKILLS15 agility: an exact move may change plane (Hefin cathedral)
            return effectiveLevel(p, row) >= row.level;
        }

        /** Where the player must stand right now: the last hop/stone this action teleported them to. */
        private WorldTile expectedTile() {
            if (row.movement == STONES) return new WorldTile(stoneX, row.entry.getY(), row.entry.getPlane());
            if (row.movement == HOPS) return hop == 0 ? row.entry : row.path.get(Math.min(hop - 1, row.path.size() - 1));
            return row.end;
        }

        /**
         * SKILLS15 agility: an exact move that has not arrived by two ticks after its arrival tick (no native scheduler, e.g. a
         * headless fixture) is completed with a plain reposition; live, the scheduled arrival puts the player there first.
         * Returns true while the caller must wait.
         */
        private boolean awaitForce(Player p) {
            if (forceTarget == null || forceTarget.matches(p)) { forceTarget = null; return false; }
            if (ticks >= forceDue + 2) { ownTeleport = true; p.setNextWorldTile(forceTarget); }
            return true;
        }

        /** SKILLS15 agility: the Wilderness stepping stones fail on the third stone - damage, back to the start of the stones. */
        private boolean hopFails(Player p, int hopNumber) {
            if (hopNumber != Native950AgilitySkills15.failHop(row) || !fails(p, row)) return false;
            hurt(p, row);
            Native950AgilitySkills15.send(p, row, "fail");
            keepLap = true; ownTeleport = true; forceTarget = null;
            p.setNextWorldTile(new WorldTile(row.entry));
            return true;
        }

        public int processWithDelay(Player p) {
            if (refused) return -1;
            ticks++;
            if (p.hasWalkSteps() || p.getNextWalkDirection() != -1 || p.hasTeleported() || p.getNextWorldTile() != null) return 0;
            if (forced) { if (awaitForce(p)) return 0; }
            else if (row.movement == CLIMB && !ownTeleport && ticks >= row.duration) { ownTeleport = true; p.setNextWorldTile(row.end); return 0; }
            if (row.movement == HOPS && (hop < row.path.size() || forceTarget != null)) {
                if (forceTarget != null && awaitForce(p)) return 0;
                if (hop < row.path.size()) {
                    if (!expectedTile().matches(p)) return -1;
                    if (row.animation != -1) p.setNextAnimation(new Animation(row.animation));
                    WorldTile next = row.path.get(hop);
                    hop++;
                    if (hopFails(p, hop)) return -1;
                    if (row.animation != -1 && next.getPlane() == p.getPlane() && Math.max(Math.abs(next.getX() - p.getX()), Math.abs(next.getY() - p.getY())) <= 2)
                        force(p, 0, next, 1); // SKILLS15 agility: each stone is an exact hop with the jump sequence
                    else { ownTeleport = true; p.setNextWorldTile(next); }
                    return 0;
                }
            }
            if (row.movement == STONES && (stoneX > row.end.getX() || forceTarget != null)) {
                if (forceTarget != null && awaitForce(p)) return 0;
                if (stoneX > row.end.getX()) {
                    if (!expectedTile().matches(p)) return -1;
                    stoneX--; hop++;
                    p.setNextAnimation(new Animation(row.animation));
                    if (hopFails(p, hop)) return -1;
                    force(p, 0, expectedTile(), 1); // SKILLS15 agility: exact hop instead of a teleport per stone
                    return 0;
                }
            }
            if (!row.end.matches(p)) return 0;
            done = true;
            if (!failedPass) Native950AchievementAgility.shortcut(p, row);
            if (failedPass) { hurt(p, row); p.sendMessage("You stumble across the obstacle."); }
            else Native950AgilitySkills15.send(p, row, "success"); // SKILLS15 agility: transcript success text
            double xp = complete(p, row, failedPass);
            if (xp > 0) Native950AgilityBoosts.course(p, row, xp); // Separate Anachronia obstacle/section/lap charge awards.
            return -1;
        }

        private boolean ownedPosition(Player p) {
            if (row.movement == CLIMB) return row.entry.matches(p) || row.end.matches(p);
            if (row.movement == HOPS) { for (WorldTile tile : row.path) if (tile.matches(p)) return true; return row.entry.matches(p); }
            if (p.getPlane() != row.entry.getPlane()) return false;
            int minX = Math.min(row.entry.getX(), row.end.getX()), maxX = Math.max(row.entry.getX(), row.end.getX());
            int minY = Math.min(row.entry.getY(), row.end.getY()), maxY = Math.max(row.entry.getY(), row.end.getY());
            return p.getX() >= minX && p.getX() <= maxX && p.getY() >= minY && p.getY() <= maxY;
        }

        public void stop(Player p) {
            if (!started || refused) return;
            // Interrupting a crawl/balance must not strand the player inside blocked scenery.
            // An unrelated teleport or controller transition retains its own destination.
            WorldTile pending = p.getNextWorldTile();
            if (!done && !keepLap && p.isActive() && !p.hasFinished() && !p.isDead() && controller == p.getControlerManager().getControler()
                    && ownedPosition(p) && (pending == null || ownTeleport && expectedTile().matches(pending) || ownForceTile(pending)))
                p.setNextWorldTile(row.entry);
            p.resetWalkSteps(); if (row.render != -1) p.getAppearence().setRenderEmote(-1);
            p.setRunHidden(running); if (!keepLap) p.setNextAnimation(new Animation(-1)); p.unlock(); // SKILLS15 agility: a third-stone fall keeps its jump
            if (!done && !keepLap) clear(p, row.course);
        }
    }
}
