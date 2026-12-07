package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Penguin Hide and Seek (RS3 wiki "Penguin Hide and Seek", "Penguin Hide and Seek/Spawn locations",
 * "Map:Penguin Hide and Seek", "Spy Club", "Penguin spy device", fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>Weekly (Wednesday 00:00 UTC): eleven disguised penguins spawn - five at 1-point locations and six at 2-point
 *       locations (the Spawn locations page) - plus the polar bear agent in one of the wells (1 point). The week's
 *       choice is seeded by the week, so every restart in a week shows the same penguins.</li>
 *   <li>"Spy-on" a penguin once a week for its points; "Inspect" the well that holds the polar bear (the well's
 *       multiloc shows Inspect through varbit 4167 only for players who still have to find it). Points are capped at
 *       250.</li>
 *   <li>Chuck's Spy Club (Ardougne Zoo, "Hide-n-Seek"): 10,000 coins per point or XP lamps for 1/2/4/8 points; the
 *       penguin spy device is free. APPROXIMATION: the Spy Club UI is a chatbox menu, and the lamps given are the
 *       standard small/medium/large/huge XP lamps (the wiki's "event" lamps give the same experience, LampXP x1, but are
 *       not in this port's lamp catalogue).</li>
 *   <li>Penguin spy device: Hint lists this week's hints for the penguins the player has not spied; Scan says whether a
 *       penguin is within 20 squares; Inspect counts this week's finds.</li>
 * </ul>
 * NOT BUILT: agents 001-007 (the wiki lists their spawn areas by name only), the Shadow Realm penguin (ring of
 * visibility), Zap, the holiday disguises. Quest gates on locations are not enforced (the quests are mostly not ported).
 */
public final class Native950DndPenguins implements Native950BossModule {
    static final String KEY = "dnd:penguins", DND = "penguins";
    static final int CHUCK = 8678, SPY_DEVICE = 50533, COINS = 995, MAX_POINTS = 250, BEAR_VARBIT = 4167, BEAR_HIDDEN = 6;
    static final int[] LAMPS = {23713, 23714, 23715, 23716};
    /** Disguise NPC by name (Penguin (Penguin Hide and Seek) infobox). */
    static int disguise(String name) {
        String n = name.toLowerCase();
        return n.endsWith("barrel") ? 8104 : n.endsWith("bush") ? 8105 : n.endsWith("cactus") ? 8107 : n.endsWith("crate") ? 8108 : n.endsWith("rock") ? 8109 : 8110;
    }

    static final class Spawn {
        final String name, hint; final int points; final WorldTile tile;
        Spawn(String name, int points, int x, int y, String hint) { this.name = name; this.points = points; tile = new WorldTile(x, y, 0); this.hint = hint; }
    }
    static final Object[][] ROWS = {
        {"Zanaris toadstool", 1, 2420, 4472, "located in the fairy realm."},
        {"Smoky Well cactus", 1, 3252, 2963, "located in the south of the Kharidian desert."},
        {"Lumbridge toadstool", 1, 3211, 3156, "located in the south of the kingdom of Misthalin."},
        {"Draynor crate", 1, 3116, 3335, "located around a village between a great tower and a vampyre's manor."},
        {"Fort Forinthry crate", 1, 3314, 3551, "located in or around Fort Forinthry."},
        {"Mudskipper bush", 1, 2989, 3121, "located near the mud skippers."},
        {"Death Plateau rock", 1, 2867, 3606, "located where the Imperial Guard train."},
        {"White Wolf rock", 1, 2859, 3506, "located near a mountain of wolves."},
        {"Entrana barrel", 1, 2810, 3383, "located where no weapons may go."},
        {"Musa Point crate", 1, 2869, 3156, "located where banana smugglers dwell."},
        {"Brimhaven bush", 1, 2740, 3233, "located where banana smugglers dwell."},
        {"Central Karamja bush", 1, 2847, 3059, "located deep in the jungle."},
        {"East Karamja bush", 1, 2938, 2978, "located deep in the jungle."},
        {"Rellekka rock", 1, 2675, 3717, "located between Fremennik and barbarians."},
        {"Gnome Stronghold bush", 1, 2386, 3454, "located near a big tree surrounded by short people."},
        {"Gnome Maze bush", 1, 2513, 3154, "located south of Ardougne."},
        {"Castle Wars bush", 1, 2458, 3095, "located south of Ardougne."},
        {"Witchaven rock", 1, 2733, 3283, "located near the coast, east of Ardougne."},
        {"McGrubor's Wood bush", 1, 2633, 3501, "located in the east of the kingdom of Kandarin."},
        {"Feldip rock", 1, 2606, 3006, "located around Feldip Hills, near Gu'Tanoth."},
        {"Port Khazard barrel", 1, 2662, 3152, "located south of Ardougne."},
        {"Eagles' Peak bush", 1, 2311, 3519, "located where eagles fly."},
        {"Observatory crate", 1, 2440, 3206, "located south of Ardougne."},
        {"Ice Mountain rock", 1, 3013, 3501, "located around the Ice Mountain region."},
        {"Lighthouse rock", 1, 2524, 3625, "located between Fremennik and barbarians."},
        {"Northwest Ardougne bush", 1, 2398, 3361, "located north of Ardougne."},
        {"Wizards' Tower bush", 1, 3103, 3132, "located where wizards study."},
        {"Barbarian Outpost bush", 1, 2532, 3588, "located near the Barbarian Outpost."},
        {"Goblin Village bush", 1, 2949, 3510, "located around the Ice Mountain region."},
        {"Digsite rock", 1, 3339, 3424, "located in the north of the kingdom of Misthalin."},
        {"Mage Training Arena bush", 1, 3349, 3310, "located around the Al Kharid region, north of Shantay Pass."},
        {"Al Kharid cactus", 1, 3311, 3163, "located around the Al Kharid region, north of Shantay Pass."},
        {"KQ Lair cactus", 1, 3257, 3055, "located in the north of the Kharidian desert."},
        {"Shrine of Inanna bush", 1, 4223, 3169, "located somewhere on Havenhythe."},
        {"Lletya toadstool", 2, 2314, 3174, "located near the pointy-eared ones."},
        {"Tyras Catapult toadstool", 2, 2181, 3172, "located near the pointy-eared ones."},
        {"Elf Camp toadstool", 2, 2219, 3227, "located near the pointy-eared ones."},
        {"North Sophanem cactus", 2, 3276, 2797, "located in a city of plagues within the desert."},
        {"South Sophanem cactus", 2, 3294, 2682, "located in a city of plagues within the desert."},
        {"Southeast Castle Wars rock", 2, 2438, 3050, "located around Feldip Hills, near Gu'Tanoth."},
        {"Port Phasmatys barrel", 2, 3654, 3491, "located near the city of ghosts."},
        {"Canifis crate", 2, 3637, 3486, "located near a town of werewolves."},
        {"Canifis bush", 2, 3600, 3487, "located near a town of werewolves."},
        {"Mort Myre bush", 2, 3472, 3392, "located where bloodsuckers rule."},
        {"Mort Myre toadstool", 2, 3416, 3438, "located where bloodsuckers rule."},
        {"Lava Maze rock", 2, 3108, 3837, "located in the Wilderness."},
        {"North of KBD rock", 2, 3019, 3866, "located in the Wilderness."},
        {"Scorpion Pit rock", 2, 3236, 3927, "located in the Wilderness."},
        {"Southeast Wilderness Crater rock", 2, 3169, 3650, "located in the Wilderness."},
        {"Lunar Isle rock", 2, 2118, 3942, "located on a large crescent island."},
        {"Neitiznot bush", 2, 2353, 3834, "located on islands where brothers quarrel."},
        {"Jatizso bush", 2, 2355, 3848, "located on islands where brothers quarrel."},
        {"Neitiznot rock", 2, 2357, 3797, "located on islands where brothers quarrel."},
        {"Jatizso rock", 2, 2413, 3846, "located on islands where brothers quarrel."},
        {"Miscellania bush", 2, 2534, 3871, "located on an island, etc."},
        {"Ape Atoll bush", 2, 2802, 2806, "located where monkeys rule."},
        {"Ape Atoll barrel", 2, 2751, 2700, "located where monkeys rule."},
        {"Mos Le'Harmless barrel", 2, 3738, 3001, "located where pirates feel mostly harmless."},
        {"Dragontooth crate", 2, 3824, 3562, "located near the island of Dragontooth."},
        {"North of Nardah cactus", 2, 3433, 3000, "located in the north of the Kharidian desert."},
        {"South of KBD rock", 2, 2991, 3824, "located in the Wilderness."},
        {"Mort Myre rock", 2, 3545, 3439, "located where bloodsuckers rule."},
        {"Tirannwn rock", 2, 2284, 3265, "located near the pointy-eared ones."},
        {"Southwest Castle Wars rock", 2, 2340, 3064, "located around Feldip Hills, near Gu'Tanoth."},
        {"Feldip bush", 2, 2578, 2909, "located near some ogres in South Feldip Hills."},
        {"Piscatoris crate", 2, 2322, 3658, "located where fishers colonise."},
        {"Desert TARDIS cactus", 2, 3281, 2908, "located in the south of the Kharidian desert."},
    };
    static final List<Spawn> SPAWNS = Collections.unmodifiableList(spawns());
    private static List<Spawn> spawns() { List<Spawn> s = new ArrayList<>(); for (Object[] r : ROWS) s.add(new Spawn((String) r[0], (Integer) r[1], (Integer) r[2], (Integer) r[3], (String) r[4])); return s; }

    /** Polar bear wells: {name, map multiloc id, x, y, varbit 4167 value that shows its Inspect form, that form}. */
    static final Object[][] WELLS = {
        {"Rellekka", 43094, 2668, 3660, 0, 43100}, {"Varrock", 43095, 3270, 3406, 1, 43101}, {"Rimmington", 43096, 2956, 3205, 2, 43102},
        {"Musa Point", 43097, 2916, 3142, 3, 43103}, {"Ardougne", 43098, 2641, 3352, 4, 43104}, {"Falador", 43099, 2985, 3314, 5, 43105},
    };

    /** This week's penguins (indices into SPAWNS) and bear well (index into WELLS). */
    long week = Long.MIN_VALUE;
    int[] chosen = new int[0];
    int bear = -1;
    final List<NPC> penguins = new ArrayList<>();
    final List<Integer> penguinSpawn = new ArrayList<>();

    Native950DndPenguins() { }
    static Native950DndPenguins live() { return Native950BSysDistractions.activity(Native950DndPenguins.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        for (int id : new int[]{8104, 8105, 8107, 8108, 8109, 8110}) Native950Dnd.requireNpc(id, id == 8104 ? "Barrel" : id == 8105 ? "Bush" : id == 8107 ? "Cactus" : id == 8108 ? "Crate" : id == 8109 ? "Rock" : "Toadstool");
        Native950Dnd.requireNpc(CHUCK, "Chuck");
        Native950Dnd.requireItem(SPY_DEVICE, "Penguin spy device");
        Native950Dnd.requireItem(LAMPS[0], "Small XP lamp"); Native950Dnd.requireItem(LAMPS[3], "Huge XP lamp");
        for (Object[] w : WELLS) Native950Dnd.requireObject((Integer) w[5], "Well");
    }

    public int[] npcIds() { return new int[]{8104, 8105, 8106, 8107, 8108, 8109, 8110, CHUCK}; }
    public int[] objectIds() { int[] ids = new int[WELLS.length]; for (int i = 0; i < ids.length; i++) ids[i] = (Integer) WELLS[i][1]; return ids; }
    public int[] itemIds() { return new int[]{SPY_DEVICE}; }

    // ------------------------------------------------------------------ the week

    /** The week's choice: five 1-point and six 2-point penguins and one well, seeded by the week index. */
    static int[][] choose(long weekIndex) {
        Random r = new Random(0x5049474eL ^ weekIndex * 31L);
        List<Integer> one = new ArrayList<>(), two = new ArrayList<>();
        for (int i = 0; i < SPAWNS.size(); i++) (SPAWNS.get(i).points == 1 ? one : two).add(i);
        Collections.shuffle(one, r); Collections.shuffle(two, r);
        int[] out = new int[11];
        for (int i = 0; i < 5; i++) out[i] = one.get(i);
        for (int i = 0; i < 6; i++) out[5 + i] = two.get(i);
        return new int[][]{out, {r.nextInt(WELLS.length)}};
    }

    public void worldTick() {
        long w = Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now());
        if (w != week) rotate(w);
    }

    void rotate(long w) {
        for (NPC n : penguins) Native950Dnd.despawnNpc(n);
        penguins.clear(); penguinSpawn.clear();
        week = w;
        int[][] c = choose(w);
        chosen = c[0]; bear = c[1][0];
        for (int i : chosen) {
            Spawn s = SPAWNS.get(i);
            WorldTile t = Native950DndEvilTree.freeNear(loaded(s.tile), 3);
            if (t == null) continue;
            try { penguins.add(Native950Dnd.spawnNpc(disguise(s.name), t, 5)); penguinSpawn.add(i); }
            catch (RuntimeException unplaceable) { /* the location's map is absent from this cache */ }
        }
        for (Player p : World.getPlayers()) if (p != null && p.isNative950() && !p.hasFinished()) publishBear(p);
    }

    private static WorldTile loaded(WorldTile t) { try { World.getRegion(t.getRegionId(), true); } catch (RuntimeException ignored) { } return t; }

    public void worldCleared() { penguins.clear(); penguinSpawn.clear(); week = Long.MIN_VALUE; }

    /** Index into SPAWNS of a spawned penguin, or -1. */
    int spawnOf(NPC n) { int at = penguins.indexOf(n); return at < 0 ? -1 : penguinSpawn.get(at); }

    // ------------------------------------------------------------------ per-player weekly state

    static long mask(Player p) { return Native950Dnd.get(p, "penguins.week", Long.MIN_VALUE) == currentWeek() ? Native950Dnd.get(p, "penguins.mask") : 0L; }
    static long currentWeek() { return Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now()); }
    static void mark(Player p, int bit) {
        long m = mask(p) | (1L << bit);
        Native950Dnd.put(p, "penguins.week", currentWeek());
        Native950Dnd.put(p, "penguins.mask", m);
    }
    static int points(Player p) { return (int) Native950Dnd.get(p, "penguins.points"); }
    static void addPoints(Player p, int n) {
        int now = Math.min(MAX_POINTS, points(p) + n);
        Native950Dnd.put(p, "penguins.points", now);
    }
    /** Bit of the polar bear in the weekly mask. */
    static final int BEAR_BIT = 63;

    boolean spied(Player p, int spawn) { return (mask(p) & (1L << spawn)) != 0; }

    // ------------------------------------------------------------------ penguins

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == CHUCK) return Native950Dnd.isOption(n, option, "Talk to") || Native950Dnd.isOption(n, option, "Hide-n-Seek");
        return penguins.contains(n) && Native950Dnd.isOption(n, option, "Spy-on");
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == CHUCK) { chuck(p, n, Native950Dnd.isOption(n, option, "Hide-n-Seek")); return; }
        spy(p, n);
    }

    boolean spy(Player p, NPC n) {
        int spawn = spawnOf(n);
        if (spawn < 0) return false;
        p.setNextFaceWorldTile(n);
        if (spied(p, spawn)) { p.sendMessage("You've already spied on this penguin this week."); return false; }
        Spawn s = SPAWNS.get(spawn);
        mark(p, spawn);
        addPoints(p, s.points);
        Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        Native950Dnd.add(p, "penguins.total", 1);
        p.sendMessage("You spy on the penguin, and it doesn't notice you. You gain " + s.points + " penguin point" + (s.points == 1 ? "" : "s") + ". (" + found(p) + " found this week; " + points(p) + " points)");
        return true;
    }

    int found(Player p) { long m = mask(p) & ~(1L << BEAR_BIT); return Long.bitCount(m); }

    // ------------------------------------------------------------------ the polar bear

    /** Sets varbit 4167 so only this week's well shows Inspect, and only until the bear has been found. */
    void publishBear(Player p) {
        int value = bear < 0 || (mask(p) & (1L << BEAR_BIT)) != 0 ? BEAR_HIDDEN : (Integer) WELLS[bear][4];
        try { p.getVarsManager().sendVarBit(BEAR_VARBIT, value); } catch (RuntimeException headless) { System.out.println("[dnd] bear varbit not sent: " + headless); }
    }
    public void onLogin(Player p) { if (week == currentWeek()) publishBear(p); }

    public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null || bear < 0) return false;
        return o.getId() == (Integer) WELLS[bear][1] && clickedId == (Integer) WELLS[bear][5];
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        return o != null && bear >= 0 && o.getId() == (Integer) WELLS[bear][1] && option == 1;
    }

    public void useObject(Player p, WorldObject o, int option) {
        if ((mask(p) & (1L << BEAR_BIT)) != 0) { p.sendMessage("You've already found the polar bear agent this week."); return; }
        mark(p, BEAR_BIT);
        addPoints(p, 1);
        Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        publishBear(p);
        p.sendMessage("You find a polar bear agent hiding in the well! You gain 1 penguin point. (" + points(p) + " points)");
    }

    // ------------------------------------------------------------------ Chuck and the Spy Club

    void chuck(Player p, NPC n, boolean shop) {
        if (shop) { Native950Dnd.talk(p, n, steps(spyClub(p))); return; }
        Native950Dnd.talk(p, n, steps(say(CHUCK, "Psst! We need agents to spy on the penguins hiding all over the land. Find them, and I'll reward you."),
                menu("Select an option", labels("Open the Spy Club.", "Can I have a penguin spy device?", "How many penguins have I found?", "Goodbye."),
                        steps(spyClub(p)),
                        steps(perform(() -> device(p))),
                        steps(act(() -> steps(say(CHUCK, "You've found " + found(p) + " penguin" + (found(p) == 1 ? "" : "s") + " this week and have " + points(p) + " penguin points."))))  ,
                        steps(me("Goodbye.")))));
    }

    static void device(Player p) {
        if (Native950Dnd.carried(p, SPY_DEVICE) > 0 || p.getBank().containsItem(SPY_DEVICE, 1)) { p.sendMessage("You already have a penguin spy device."); return; }
        Native950Dnd.give(p, SPY_DEVICE, 1);
        p.sendMessage("Chuck hands you a penguin spy device.");
    }

    Step spyClub(Player p) {
        return menu("Penguin points: " + points(p), labels("Small XP lamp (1 point)", "Medium XP lamp (2 points)", "Large XP lamp (4 points)", "Huge XP lamp (8 points)", "10,000 coins (1 point)"),
                steps(perform(() -> buyLamp(p, 0))), steps(perform(() -> buyLamp(p, 1))), steps(perform(() -> buyLamp(p, 2))), steps(perform(() -> buyLamp(p, 3))),
                steps(perform(() -> buyCoins(p, 1))));
    }

    static boolean buyLamp(Player p, int size) {
        int cost = 1 << size;
        if (points(p) < cost) { p.sendMessage("You need " + cost + " penguin point" + (cost == 1 ? "" : "s") + " for that."); return false; }
        if (!Native950Skilling.hasSpace(p, LAMPS[size], 1)) { p.sendMessage("You don't have enough inventory space."); return false; }
        Native950Dnd.put(p, "penguins.points", points(p) - cost);
        Native950Skilling.giveItem(p, LAMPS[size], 1);
        return true;
    }

    static boolean buyCoins(Player p, int pts) {
        if (points(p) < pts) { p.sendMessage("You don't have enough penguin points."); return false; }
        Native950Dnd.put(p, "penguins.points", points(p) - pts);
        Native950Dnd.give(p, COINS, 10_000 * pts);
        return true;
    }

    // ------------------------------------------------------------------ the spy device

    public boolean handlesItem(Player p, int id, String option) {
        return id == SPY_DEVICE && ("Hint".equalsIgnoreCase(option) || "Scan".equalsIgnoreCase(option) || "Inspect".equalsIgnoreCase(option) || "Zap".equalsIgnoreCase(option));
    }

    public void useInventory(Player p, int slot, int id, String option) {
        if ("Hint".equalsIgnoreCase(option)) { for (String line : hints(p)) p.sendMessage(line); return; }
        if ("Inspect".equalsIgnoreCase(option)) { p.sendMessage("You have found " + found(p) + " of " + chosen.length + " penguins this week and have " + points(p) + " penguin points."); return; }
        if ("Zap".equalsIgnoreCase(option)) { p.sendMessage("The Zap function has not been unlocked on your device."); return; }
        NPC near = null;
        for (NPC n : penguins) if (!n.hasFinished() && n.getPlane() == p.getPlane() && p.withinDistance(n, 20)) near = n;
        p.sendMessage(near == null ? "The device detects no penguins nearby." : "The device beeps: there is a penguin spy nearby!");
    }

    List<String> hints(Player p) {
        List<String> out = new ArrayList<>();
        int k = 1;
        for (int i : chosen) {
            Spawn s = SPAWNS.get(i);
            out.add(k++ + ": " + (spied(p, i) ? "<col=00ff00>Found</col> - " : "") + "A penguin is " + s.hint + " (" + s.points + " point" + (s.points == 1 ? "" : "s") + ")");
        }
        return out;
    }

    public String describe(Player p) { return "Penguins: week " + week + ", " + penguins.size() + " spawned, bear in the " + (bear < 0 ? "?" : WELLS[bear][0]) + " well"; }
}
