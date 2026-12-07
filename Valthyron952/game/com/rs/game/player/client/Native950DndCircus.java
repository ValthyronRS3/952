package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Balthazar Beauregard's Big Top Bonanza (RS3 wiki page of that name and Module:Rotations/js circus data, fetched
 * 27 Sep 2026). Weekly (Wednesday reset).
 *
 * <ul>
 *   <li>The Big Top moves every Wednesday through the wiki's thirteen cities (rotation start 25 March 2026, 7 days each).
 *       The ticket vendor ("Go to") there hands out a circus ticket and takes the player into the 950 Big Top
 *       (3532-3570, 5574-5616); tearing the ticket leaves.</li>
 *   <li>Performances, each once a week: Magic (10 casts: levitate / elemental / alchemy-teleport objects, levels 10-99),
 *       Ranged (10 shots from the level 10-99 shooting spots), Agility (10 tightrope tricks or juggles from the changing
 *       room), Firemaking (6 fire-breathing solutions + 6 flaming poi, levels 74-95) and Thieving (5 magic tricks, 50-90).
 *       XP is the wiki table's, scored once per trick level per performance; a failed trick scores nothing. A trick above
 *       the player's level gives the XP of a trick at half the player's level (Magic/Ranged/Agility) or 40 levels below
 *       it (Thieving); Firemaking tricks cannot "barely succeed". Back to the Freezer's x1.5 applies only when that quest
 *       is complete in this port.</li>
 * </ul>
 * APPROXIMATIONS: the success chance is 95% at or below the trick's level, 2% less per level above it (at least 20%)
 * (unpublished); tricks are chosen in chatbox menus where retail uses the tightrope/solution interfaces; the circus score,
 * costume rewards, audience requests and the ranged ammunition choice are not modelled; the Firemaker's Curse / Some Like
 * It Cold requirements are waived (not ported).
 */
public final class Native950DndCircus implements Native950BossModule {
    static final String KEY = "dnd:circus";
    static final int VENDOR = 8088, TICKET = 13663, RINGMASTER = 8085, SERA = 14775, TEDDY = 15663;
    static final WorldTile INSIDE = new WorldTile(3551, 5596, 0);
    static final long ROTATION_START = java.time.ZonedDateTime.of(2026, 3, 25, 0, 0, 0, 0, java.time.ZoneOffset.UTC).toInstant().toEpochMilli();
    static final Object[][] CITIES = {{"Al Kharid", 3313, 3206}, {"Varrock - north of Gertrude's house", 3144, 3424}, {"Seers' Village", 2689, 3475},
        {"Edgeville", 3118, 3504}, {"Draynor Village", 3098, 3213}, {"Varrock - east of Saradomin Statue, on King's Road", 3300, 3467},
        {"Tree Gnome Stronghold", 2444, 3381}, {"Taverley", 2891, 3470}, {"Rimmington", 2950, 3234}, {"Lumbridge", 3210, 3276},
        {"Wendlewick", 4232, 3326}, {"Catherby", 2791, 3456}, {"Falador", 3027, 3349}};

    static final String MAGIC = "magic", RANGED = "ranged", AGILITY = "agility", FIRE = "fire", POI = "poi", THIEVING = "thieving";
    static final int[] TEN_LEVELS = {10, 20, 30, 40, 50, 60, 70, 80, 90, 99};
    static final double[] MAGIC_XP = {970, 2055, 2059, 2133, 2206, 2647, 2794, 3088, 3525, 3529};
    static final double[] RANGED_XP = {687.5, 1455, 1458.5, 1510.5, 1562.5, 1875, 1979, 2187.5, 2495, 2500};
    static final double[] AGILITY_XP = {350, 578, 805.5, 1033.5, 1261, 1489, 1716.5, 1944.5, 2172, 2400};
    static final double[] JUGGLE_XP = {350, 578, 805.5, 1033.5, 1261, 1489, 1716.5, 1944, 2172, 2400};
    static final int[] FIRE_LEVELS = {74, 78, 82, 87, 91, 95};
    static final double[] FIRE_XP = {2580, 2830, 3080, 3330, 3580, 3830};
    static final String[] SOLUTIONS = {"Salt solution", "Berry solution", "Copper solution", "Blurite solution", "Elemental solution", "Rubium solution"};
    static final String[] POIS = {"Twig's Try", "The Lazy Lina", "Isis Spiral", "The Flint Fling", "Spinning Sera", "The Big 'E'"};
    static final int[] THIEF_LEVELS = {50, 60, 70, 80, 90};
    static final double[] THIEF_XP = {2206, 2647, 2794, 3088, 3525};
    static final String[] THIEF_TRICKS = {"Pretend Levitate", "Card Trick", "Flowers from Sleeves", "Rabbit from Hat", "Water Tank"};
    static final String[] ACROBAT = {"Small hop", "One-leg balance", "Twirl", "Handstand", "Cartwheel", "Small leap", "No-hand cartwheel", "Forward roll", "Large leap", "Backflip"};
    static final String[] JUGGLE = {"Balls", "Plates", "Eggs", "Knives", "Spades", "Tuna", "Soap", "Cannon balls", "Torches", "Chinchompas"};
    /** Magic objects {id, level}. */
    static final int[][] MAGIC_OBJECTS = {{38649, 10}, {38650, 20}, {38651, 30}, {38652, 40}, {38653, 50}, {38639, 10}, {38640, 20}, {38641, 30}, {38642, 40}, {38643, 50},
        {38654, 60}, {38655, 70}, {38656, 80}, {38657, 90}, {38658, 99}};
    static final int CHANGING_ROOM = 38552;

    long week = Long.MIN_VALUE; int city = -1;
    NPC vendor, sera, teddy;
    Native950BossRandom random;

    Native950DndCircus() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndCircus live() { return Native950BSysDistractions.activity(Native950DndCircus.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(VENDOR, "Ticket vendor"); Native950Dnd.requireItem(TICKET, "Circus ticket"); Native950Dnd.requireNpc(RINGMASTER, "Ringmaster");
        Native950Dnd.requireObject(38649, "Rat (level 10 approx.)"); Native950Dnd.requireObject(38658, "Anvil (level 99 approx.)");
        Native950Dnd.requireObject(38523, "Shooting spot (level 10 approx.)"); Native950Dnd.requireObject(38548, "Shooting spot (level 99 approx.)");
        Native950Dnd.requireObject(CHANGING_ROOM, "Agility changing room"); Native950Dnd.requireNpc(SERA, "Sera"); Native950Dnd.requireNpc(TEDDY, "Teddy");
    }

    public int[] npcIds() { return new int[]{VENDOR, SERA, TEDDY}; }
    public int[] objectIds() {
        List<Integer> ids = new ArrayList<>(); for (int[] m : MAGIC_OBJECTS) ids.add(m[0]);
        for (int i = 38523; i <= 38532; i++) ids.add(i); for (int i = 38539; i <= 38548; i++) ids.add(i); ids.add(CHANGING_ROOM);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public int[] itemIds() { return new int[]{TICKET}; }

    static boolean inside(WorldTile t) { return t.getPlane() == 0 && t.getX() >= 3530 && t.getX() <= 3572 && t.getY() >= 5572 && t.getY() <= 5618; }

    /** The week's city index (13-week rotation from 25 March 2026). */
    static int cityFor(long ms) { long weeks = Math.floorDiv(ms - ROTATION_START, 7 * Native950Dnd.DAY_MS); return (int) Math.floorMod(weeks, CITIES.length); }

    public void worldTick() {
        long w = Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now());
        if (w == week) return;
        week = w;
        Native950Dnd.despawnNpc(vendor); vendor = null;
        city = cityFor(Native950Dnd.now());
        WorldTile at = new WorldTile((Integer) CITIES[city][1], (Integer) CITIES[city][2], 0);
        try { World.getRegion(at.getRegionId(), true); } catch (RuntimeException absent) { return; }
        WorldTile t = Native950DndEvilTree.freeNear(at, 4);
        if (t != null) vendor = Native950Dnd.spawnNpc(VENDOR, t, 0);
        World.getRegion(INSIDE.getRegionId(), true);
        if (sera == null) { WorldTile s = Native950DndEvilTree.freeNear(new WorldTile(3545, 5580, 0), 3); if (s != null) sera = Native950Dnd.spawnNpc(SERA, s, 0); }
        if (teddy == null) { WorldTile s = Native950DndEvilTree.freeNear(new WorldTile(3558, 5580, 0), 3); if (s != null) teddy = Native950Dnd.spawnNpc(TEDDY, s, 0); }
    }
    public void worldCleared() { vendor = null; sera = null; teddy = null; week = Long.MIN_VALUE; }

    // ------------------------------------------------------------------ weekly performance state

    static String k(String act, String what) { return "circus." + act + "." + what; }
    static int done(Player p, String act) {
        long w = Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now());
        return Native950Dnd.get(p, k(act, "week"), Long.MIN_VALUE) == w ? (int) Native950Dnd.get(p, k(act, "done")) : 0;
    }
    static long levelsScored(Player p, String act) {
        long w = Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now());
        return Native950Dnd.get(p, k(act, "week"), Long.MIN_VALUE) == w ? Native950Dnd.get(p, k(act, "levels")) : 0;
    }
    static int limit(String act) { return FIRE.equals(act) || POI.equals(act) ? 6 : THIEVING.equals(act) ? 5 : 10; }

    static double successChance(int level, int trick) { return Math.max(0.2, Math.min(0.95, 0.95 - Math.max(0, trick - level) * 0.02)); }

    /** One trick of performance {@code act} at {@code trickLevel}; returns the XP given (0 on a failure, a repeat level or the week's limit). */
    double perform(Player p, String act, int skill, int trickLevel, int[] levels, double[] xps) {
        int n = done(p, act);
        if (n >= limit(act)) { p.sendMessage("You have finished this performance for the week."); return -1; }
        long w = Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now());
        long scored = levelsScored(p, act);
        Native950Dnd.put(p, k(act, "week"), w);
        Native950Dnd.put(p, k(act, "done"), n + 1);
        Native950Dnd.put(p, k(act, "levels"), scored);
        Native950Dnd.use(p, "circus." + act, Native950Dnd.Period.WEEKLY);
        if (n == 0) Native950Dnd.use(p, "circus", Native950Dnd.Period.WEEKLY);
        int level = p.getSkills().getLevel(skill);
        if (!random().chance(successChance(level, trickLevel))) { p.sendMessage("The trick goes wrong! The audience boos."); finishIfDone(p, act, n + 1); return 0; }
        int scoreLevel = trickLevel;
        boolean fire = FIRE.equals(act) || POI.equals(act);
        if (trickLevel > level && !fire) scoreLevel = THIEVING.equals(act) ? level - 40 : level / 2;
        double xp = 0; int index = -1;
        for (int i = 0; i < levels.length; i++) if (levels[i] <= scoreLevel) index = i;
        int bit = -1; for (int i = 0; i < levels.length; i++) if (levels[i] == trickLevel) bit = i;
        if (index >= 0 && bit >= 0 && (scored & (1L << bit)) == 0) {
            xp = xps[index] * (Native950Dnd.questCompleted(p, "Back to the Freezer") ? 1.5 : 1.0);
            Native950Dnd.put(p, k(act, "levels"), scored | (1L << bit));
            Native950Dnd.xp(p, skill, xp);
        }
        p.sendMessage(xp > 0 ? "The audience applauds!" : "The audience claps politely.");
        finishIfDone(p, act, n + 1);
        return xp;
    }

    void finishIfDone(Player p, String act, int n) {
        if (n >= limit(act)) p.sendMessage("Balthazar Beauregard: That concludes your " + act + " performance for this week!");
    }

    // ------------------------------------------------------------------ routing

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == VENDOR) return n == vendor && Native950Dnd.isOption(n, option, "Go to");
        return (n == sera || n == teddy) && Native950Dnd.isOption(n, option, "Talk to");
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == VENDOR) { enter(p); return; }
        if (n == sera) {
            Native950Dnd.talk(p, n, steps(say(SERA, "Care to try some fire tricks?"),
                    menu("Firemaking performance", labels("Breathe fire.", "Spin flaming poi.", "Not now."),
                            steps(act(() -> steps(trickMenu(p, FIRE, Skills.FIREMAKING, SOLUTIONS, FIRE_LEVELS, FIRE_XP, 0)))),
                            steps(act(() -> steps(trickMenu(p, POI, Skills.FIREMAKING, POIS, FIRE_LEVELS, FIRE_XP, 0)))), steps())));
            return;
        }
        Native950Dnd.talk(p, n, steps(say(TEDDY, "Ready to amaze the crowd with some magic tricks?"), trickMenu(p, THIEVING, Skills.THIEVING, THIEF_TRICKS, THIEF_LEVELS, THIEF_XP, 0)));
    }

    boolean enter(Player p) {
        if (Native950Dnd.carried(p, TICKET) == 0 && !Native950Skilling.hasSpace(p, TICKET, 1)) { p.sendMessage("You need a free backpack space for your ticket."); return false; }
        if (Native950Dnd.carried(p, TICKET) == 0) Native950Skilling.giveItem(p, TICKET, 1);
        Native950Dnd.put(p, "circus.city", city);
        p.getActionManager().forceStop(); p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(INSIDE));
        p.sendMessage("Welcome to Balthazar Beauregard's Big Top Bonanza!");
        return true;
    }

    public boolean handlesItem(Player p, int id, String option) { return id == TICKET && "Tear".equalsIgnoreCase(option); }
    public void useInventory(Player p, int slot, int id, String option) { leave(p); }

    void leave(Player p) {
        Native950Dnd.take(p, TICKET, 1);
        int c = (int) Math.max(0, Math.min(CITIES.length - 1, Native950Dnd.get(p, "circus.city", city < 0 ? 0 : city)));
        WorldTile out = Native950DndEvilTree.freeNear(new WorldTile((Integer) CITIES[c][1], (Integer) CITIES[c][2], 0), 4);
        p.getActionManager().forceStop();
        p.setNextWorldTile(out != null ? out : new WorldTile(3222, 3218, 0));
    }
    public void onLogout(Player p) { if (inside(p)) { Native950Dnd.take(p, TICKET, Math.min(1, Native950Dnd.carried(p, TICKET))); p.setLocation(new WorldTile(3222, 3218, 0)); } }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || !inside(o)) return false;
        int id = o.getId();
        return id == CHANGING_ROOM || id >= 38523 && id <= 38532 || id >= 38539 && id <= 38548 || magicLevel(id) > 0;
    }

    static int magicLevel(int id) { for (int[] m : MAGIC_OBJECTS) if (m[0] == id) return m[1]; return -1; }
    static int rangedLevel(int id) { int i = id >= 38539 ? id - 38539 : id - 38523; return i >= 0 && i < 10 ? TEN_LEVELS[i] : -1; }

    public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == CHANGING_ROOM) {
            Native950Dnd.talk(p, steps(box("You change into your acrobat costume."), menu("Agility performance", labels("Tightrope tricks.", "Juggling.", "Not now."),
                    steps(act(() -> steps(trickMenu(p, AGILITY, Skills.AGILITY, ACROBAT, TEN_LEVELS, AGILITY_XP, 0)))),
                    steps(act(() -> steps(trickMenu(p, AGILITY, Skills.AGILITY, JUGGLE, TEN_LEVELS, JUGGLE_XP, 0)))), steps())));
            return;
        }
        int magic = magicLevel(id);
        p.setNextFaceWorldTile(o);
        if (magic > 0) { p.setNextAnimation(new Animation(711)); perform(p, MAGIC, Skills.MAGIC, magic, TEN_LEVELS, MAGIC_XP); return; }
        p.setNextAnimation(new Animation(426));
        perform(p, RANGED, Skills.RANGE, rangedLevel(id), TEN_LEVELS, RANGED_XP);
    }

    /** A paged trick menu; each pick performs that trick and re-opens the menu until the performance ends. */
    Step trickMenu(Player p, String act, int skill, String[] names, int[] levels, double[] xps, int from) {
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        int shown = Math.min(names.length - from, names.length - from > 5 ? 4 : 5);
        for (int i = from; i < from + shown; i++) {
            final int idx = i;
            labels.add(names[i] + " (" + levels[i] + ")");
            branches.add(steps(act(() -> {
                double r = perform(p, act, skill, levels[idx], levels, xps);
                return r < 0 || done(p, act) >= limit(act) ? null : steps(trickMenu(p, act, skill, names, levels, xps, 0));
            })));
        }
        if (from + shown < names.length) { final int next = from + shown; labels.add("More..."); branches.add(steps(act(() -> steps(trickMenu(p, act, skill, names, levels, xps, next))))); }
        return Native950Dnd.menuOf("Tricks left: " + (limit(act) - done(p, act)), labels, branches);
    }

    public String describe(Player p) { return "Circus: " + (city < 0 ? "?" : CITIES[city][0]); }
}
