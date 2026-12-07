package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Familiarisation (RS3 wiki "Familiarisation", "Pikkenmix", "Pikkupstix", "Box of summoning ingredients",
 * "Charm drop enhancer", fetched 27 Sep 2026). Weekly (Wednesday reset).
 *
 * <ul>
 *   <li>Every 2 hours one small obelisk becomes active for 20 minutes with Pikkenmix beside it; Pikkupstix ("Find Obelisk")
 *       gives the wiki hint for it.</li>
 *   <li>Talking to Pikkenmix projects the player into the Spirit Plane (the 950 map around 3713,5568) as one of the twelve
 *       wiki forms. Piles of raw shards ("Take") are scattered around; two familiar types hunt the player from the start
 *       and one more joins every three minutes, up to six (the wiki's per-form table). A hunter within two squares drains
 *       mental focus. The trip ends at 60 piles, at 0 focus, or after 20 minutes.</li>
 *   <li>Pikkenmix or Pikkupstix then offers a box of summoning ingredients (two noted rolls from the wiki table, the
 *       amount scaled by piles collected) or a charm drop enhancer (triple charms for 40 seconds per pile, at most 40
 *       minutes). Only one of each can be owned; at most 30 piles carry over unclaimed.</li>
 * </ul>
 * APPROXIMATIONS: the player keeps their own appearance (the native appearance block has no NPC-transform yet); the
 * focus drain is 5 per tick near a hunter from 100; the box's roll weights are unknown (uniform); the triple-charms
 * buff is recorded (Native950DndFamiliarisation.tripleCharms) but no charm-drop code reads it yet; underground obelisks
 * on separate map ids are left out.
 */
public final class Native950DndFamiliarisation implements Native950BossModule {
    static final String KEY = "dnd:familiarisation", DND = "familiarisation";
    static final int PIKKENMIX = 9492, PIKKUPSTIX = 6988, SHARDS = 9494, BOX = 15501, ENHANCER = 34836;
    static final int CADENCE = 12000, ACTIVE_TICKS = 2000, TRIP_TICKS = 2000, MAX_PILES = 60, CARRY = 30;
    static final WorldTile PLANE = new WorldTile(3713, 5568, 0);
    static final Object[][] OBELISKS = {
        {"A camp in the woods with a catapult nearby.", 2178, 3135}, {"A farming patch, dock, castle, et cetera", 2605, 3854},
        {"A rotten town south of a corrupted, shady village.", 3478, 3252}, {"Near the ever-flagging war.", 2462, 3086},
        {"This one is mostly harmless.", 3751, 2967}, {"Between a temple and a lycanthropic town.", 3451, 3490},
        {"I spoke to a tree within sight of people crossing a log.", 2457, 3441}, {"I hope the tortured souls in the jail use the chapel.", 3000, 3192},
        {"An oasis, restored yet in ruin.", 3305, 3244}, {"I hope the villagers' defences hold against those zombies.", 2820, 2966},
        {"Northern barbarians have a cosy home.", 2672, 3639}, {"North of the city of sickness.", 2526, 3359},
        {"Next to a bridge south of great expanses of danger.", 3127, 3515}, {"Near a village of long-eared people.", 2306, 3196},
        {"North of a fountain of green.", 3660, 3536}, {"Pass through to thirst.", 3301, 3111}, {"Purple rippling near flying rugs.", 3333, 3000},
        {"Seaside infested with Barbarians.", 2516, 3590}, {"South of the city of sickness.", 2532, 3254}, {"South of the market village.", 3094, 3221},
        {"Sun, sand, freshly-picked fruit and pretty music.", 2852, 3438}, {"Surrounded by jungle, with drakolith near.", 2850, 3027},
        {"The land of the moon people.", 2110, 3916}, {"The stench of fish is strong here.", 2593, 3421}, {"Within sight of a fishing boat.", 2625, 3155},
        {"Yes it is ... no it's not. Yeah, 'tis so!", 2318, 3805}, {"You must dodge the rocks to reach the summit.", 2890, 3676},
        {"He's near some monkeys, I hope they don't fall in the volcano.", 2846, 3160}, {"Near a cave with knights and worms.", 2990, 3234},
        {"A dungeon of beasts that crawl near the barbarians.", 2786, 9991}, {"Beware the spider's bite, beneath a rocky city.", 3164, 9896},
        {"Travel through demons and dwarves of chaos, but mind the axes!", 2889, 9786}, {"Under a white city and through the scorpions.", 3031, 9823},
        {"Beneath a huge tree in the darkness and roots.", 2455, 9916}, {"What a magical land ..in spite of the talking sheep.", 2405, 4443},
    };
    /** Player forms and the two familiars that hunt each from the start (wiki "Oppositions"); ids of the Familiarisation hunters. */
    static final String[] FORMS = {"thorny snail", "compost mound", "giant chinchompa", "void spinner", "evil turnip", "spirit coraxatrice",
            "spirit larupia", "stranger plant", "adamant minotaur", "giant ent", "ice titan", "pack yak"};
    static final int[][] OPPONENTS = {{9482, 9470}, {9490, 9483}, {9488, 9480}, {9485, 9474}, {9473, 9469}, {9478, 9479},
            {9468, 9476}, {9491, 9484}, {9486, 9489}, {9475, 9487}, {9477, 9471}, {9472, 9481}};
    static final int FIRST_HUNTER = 9468, LAST_HUNTER = 9491;
    /** Box of summoning ingredients rows {noted item, min, max} (wiki "Rewards table"). */
    static final int[][] BOX_LOOT = {{2362, 9, 9}, {1439, 46, 85}, {8432, 20, 42}, {1964, 305, 482}, {2350, 118, 126}, {3115, 39, 200}, {1784, 105, 194}, {12154, 4, 12}, {9976, 55, 117}, {250, 51, 72}, {44804, 47, 47}, {12110, 23, 48}, {6033, 11, 359}, {6156, 3, 4}, {1441, 5, 21}, {1443, 8, 10}, {6723, 119, 176}, {9737, 7, 42}, {1636, 215, 261}, {10100, 5, 7}, {6980, 5, 171}, {10163, 22, 68}, {312, 71, 312}, {12157, 48, 256}, {2352, 112, 128}, {47073, 146, 204}, {1938, 227, 2277}, {10104, 2, 6}, {10096, 7, 22}, {6011, 9, 11}, {2360, 29, 29}, {10118, 7, 16}, {1934, 205, 431}, {3139, 4, 26}, {6319, 3, 13}, {2133, 11, 410}, {9979, 74, 172}, {2139, 100, 304}, {3227, 27, 187}, {2135, 275, 871}, {384, 19, 33}, {2463, 4, 18}, {10021, 33, 45}, {2364, 1, 3}, {6288, 4, 17}, {6292, 14, 36}, {2354, 35, 49}, {47075, 27, 48}, {2151, 102, 118}, {3364, 18, 40}, {591, 153, 545}, {7940, 4, 5}, {238, 23, 29}, {3326, 13, 66}, {572, 25, 42}, {1445, 5, 75}, {5934, 9, 39}, {2860, 25, 116}, {10819, 107, 200}};

    /** One player's trip to the Spirit Plane. */
    static final class Trip { int form, focus = 100, piles, ticks; final List<Integer> hunting = new ArrayList<>(); }

    long tick, nextActive = -1, activeUntil = -1; int obelisk = -1;
    NPC pikkenmix;
    final List<NPC> piles = new ArrayList<>();
    final Map<String, List<NPC>> hunters = new HashMap<>();
    final Map<String, Trip> trips = new HashMap<>();
    Native950BossRandom random; boolean schedule = true;

    Native950DndFamiliarisation() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndFamiliarisation live() { return Native950BSysDistractions.activity(Native950DndFamiliarisation.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(PIKKENMIX, "Pikkenmix"); Native950Dnd.requireNpc(PIKKUPSTIX, "Pikkupstix"); Native950Dnd.requireNpc(SHARDS, "Raw shards");
        Native950Dnd.requireNpc(9469, "Thorny snail"); Native950Dnd.requireNpc(9491, "Pack yak");
        Native950Dnd.requireItem(BOX, "Box of summoning ingredients"); Native950Dnd.requireItem(ENHANCER, "Charm drop enhancer");
    }

    public int[] npcIds() { return new int[]{PIKKENMIX, 9493, PIKKUPSTIX, SHARDS}; }
    public int[] itemIds() { return new int[]{BOX, ENHANCER}; }

    // ------------------------------------------------------------------ the schedule

    boolean active() { return activeUntil >= 0 && tick < activeUntil; }

    public void worldTick() {
        tick++;
        if (schedule && nextActive < 0) nextActive = tick + random().between(200, CADENCE);
        if (schedule && tick >= nextActive) { boolean placed = activate(random().between(0, OBELISKS.length - 1)); nextActive = tick + (placed ? CADENCE : 100); }
        if (activeUntil >= 0 && tick >= activeUntil) deactivate();
        if (trips.isEmpty()) return;
        for (Player p : World.getPlayers()) if (p != null && trips.containsKey(p.getUsername())) tripTick(p);
    }

    /** Obelisk {@code index} becomes active for 20 minutes with Pikkenmix beside it. */
    boolean activate(int index) {
        deactivate();
        Object[] o = OBELISKS[index];
        WorldTile at = new WorldTile((Integer) o[1], (Integer) o[2], 0);
        try { World.getRegion(at.getRegionId(), true); } catch (RuntimeException ignored) { return false; }
        WorldTile t = Native950DndEvilTree.freeNear(at.transform(1, 0, 0), 4);
        if (t == null) return false;
        pikkenmix = Native950Dnd.spawnNpc(PIKKENMIX, t, 0);
        obelisk = index; activeUntil = tick + ACTIVE_TICKS;
        return true;
    }

    void deactivate() {
        Native950Dnd.despawnNpc(pikkenmix); pikkenmix = null; activeUntil = -1;
    }

    public void worldCleared() { pikkenmix = null; tick = 0; nextActive = activeUntil = -1; obelisk = -1; piles.clear(); hunters.clear(); trips.clear(); }

    // ------------------------------------------------------------------ the Spirit Plane

    static boolean inPlane(WorldTile t) { return t.getPlane() == 0 && Math.abs(t.getX() - PLANE.getX()) <= 28 && Math.abs(t.getY() - PLANE.getY()) <= 28; }

    WorldTile randomFree() {
        Native950BossRandom r = random();
        for (int i = 0; i < 30; i++) {
            int x = PLANE.getX() + r.between(-24, 24), y = PLANE.getY() + r.between(-24, 24);
            if (World.isFloorFree(0, x, y)) return new WorldTile(x, y, 0);
        }
        return Native950DndEvilTree.freeNear(PLANE, 6);
    }

    void ensurePiles() {
        World.getRegion(PLANE.getRegionId(), true);
        piles.removeIf(NPC::hasFinished);
        while (piles.size() < 80) { WorldTile t = randomFree(); if (t == null) break; piles.add(Native950Dnd.spawnNpc(SHARDS, t, 0)); }
    }

    boolean enter(Player p) {
        if (!active()) { p.sendMessage("Pikkenmix isn't ready to send anyone to the Spirit Plane right now."); return false; }
        if (!Native950Dnd.available(p, DND, Native950Dnd.Period.WEEKLY, 1)) { p.sendMessage("You have already visited the Spirit Plane this week."); return false; }
        Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        Trip trip = new Trip();
        trip.form = random().between(0, FORMS.length - 1);
        trip.hunting.add(OPPONENTS[trip.form][0]); trip.hunting.add(OPPONENTS[trip.form][1]);
        trips.put(p.getUsername(), trip);
        ensurePiles();
        List<NPC> mine = new ArrayList<>();
        for (int id : trip.hunting) for (int i = 0; i < 3; i++) { WorldTile t = randomFree(); if (t != null) mine.add(Native950Dnd.spawnNpc(id, t, 6)); }
        hunters.put(p.getUsername(), mine);
        p.getActionManager().forceStop(); p.resetWalkSteps();
        p.setNextWorldTile(Native950DndEvilTree.freeNear(PLANE, 3));
        p.sendMessage("You project your mind into the Spirit Plane in the form of a " + FORMS[trip.form] + ". Collect the raw shards and avoid the familiars that see through your disguise!");
        return true;
    }

    void tripTick(Player p) {
        Trip t = trips.get(p.getUsername());
        if (t == null) return;
        t.ticks++;
        if (t.ticks % 300 == 0 && t.hunting.size() < 6) {
            int next = FIRST_HUNTER + random().between(0, LAST_HUNTER - FIRST_HUNTER);
            if (!t.hunting.contains(next)) {
                t.hunting.add(next);
                List<NPC> mine = hunters.get(p.getUsername());
                for (int i = 0; i < 3; i++) { WorldTile w = randomFree(); if (w != null && mine != null) mine.add(Native950Dnd.spawnNpc(next, w, 6)); }
                p.sendMessage("Another kind of familiar begins to see through your disguise!");
            }
        }
        List<NPC> mine = hunters.get(p.getUsername());
        if (mine != null) for (NPC n : mine) if (!n.hasFinished() && n.getPlane() == p.getPlane() && p.withinDistance(n, 2)) { t.focus -= 5; break; }
        if (t.piles >= MAX_PILES || t.focus <= 0 || t.ticks >= TRIP_TICKS) leave(p, t);
    }

    boolean takePile(Player p, NPC pile) {
        Trip t = trips.get(p.getUsername());
        if (t == null || !piles.contains(pile)) return false;
        t.piles++;
        piles.remove(pile); Native950Dnd.despawnNpc(pile);
        WorldTile w = randomFree(); if (w != null) piles.add(Native950Dnd.spawnNpc(SHARDS, w, 0));
        p.sendMessage("You gather a pile of raw shards. (" + t.piles + "/" + MAX_PILES + ")", true);
        if (t.piles >= MAX_PILES) leave(p, t);
        return true;
    }

    void leave(Player p, Trip t) {
        trips.remove(p.getUsername());
        List<NPC> mine = hunters.remove(p.getUsername());
        if (mine != null) for (NPC n : mine) Native950Dnd.despawnNpc(n);
        long carried = Native950Dnd.get(p, "familiarisation.piles");
        Native950Dnd.put(p, "familiarisation.piles", Math.min(MAX_PILES, Math.min(CARRY, carried) + t.piles));
        p.getActionManager().forceStop();
        WorldTile back = pikkenmix != null ? Native950DndEvilTree.freeNear(new WorldTile(pikkenmix), 2) : new WorldTile(2929, 3446, 0);
        p.setNextWorldTile(back != null ? back : new WorldTile(2929, 3446, 0));
        p.sendMessage(t.focus <= 0 ? "You lose focus and your mind returns to your body." : "Your mind returns to your body with " + t.piles + " piles of raw shards.");
    }

    public void onLogout(Player p) { Trip t = trips.get(p.getUsername()); if (t != null) { leave(p, t); p.setLocation(new WorldTile(2929, 3446, 0)); } }

    // ------------------------------------------------------------------ NPCs

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == SHARDS) return piles.contains(n) && Native950Dnd.isOption(n, option, "Take");
        if (n.getId() == PIKKUPSTIX) return Native950Dnd.isOption(n, option, "Find Obelisk");
        return (n.getId() == PIKKENMIX || n.getId() == 9493) && (Native950Dnd.isOption(n, option, "Talk to") || Native950Dnd.isOption(n, option, "Exchange"));
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == SHARDS) { takePile(p, n); return; }
        if (n.getId() == PIKKUPSTIX) {
            if (Native950Dnd.get(p, "familiarisation.piles") > 0) Native950Dnd.talk(p, n, steps(say(PIKKUPSTIX, "Ah, you've brought back raw shards from the Spirit Plane!"), rewardMenu(p, PIKKUPSTIX)));
            else Native950Dnd.talk(p, n, steps(say(PIKKUPSTIX, hint())));
            return;
        }
        long piles = Native950Dnd.get(p, "familiarisation.piles");
        if (piles > 0) { Native950Dnd.talk(p, n, steps(rewardMenu(p, n.getId()))); return; }
        Native950Dnd.talk(p, n, steps(say(n.getId(), "Would you like to project your mind into the Spirit Plane and gather raw shards for us?"),
                menu("Enter the Spirit Plane?", labels("Yes.", "No."), steps(perform(() -> enter(p))), steps())));
    }

    String hint() {
        if (!active()) return "I expect he's off somewhere relaxing. He's been quite busy lately.";
        return (String) OBELISKS[obelisk][0];
    }

    Step rewardMenu(Player p, int npc) {
        long piles = Native950Dnd.get(p, "familiarisation.piles");
        return menu("Reward for " + piles + " piles of raw shards", labels("A box of summoning ingredients.", "Triple charms (charm drop enhancer).", "Not yet."),
                steps(perform(() -> claim(p, true))), steps(perform(() -> claim(p, false))), steps());
    }

    static boolean owns(Player p, int id) { return Native950Dnd.carried(p, id) > 0 || p.getBank().containsItem(id, 1); }

    static boolean claim(Player p, boolean box) {
        long piles = Native950Dnd.get(p, "familiarisation.piles");
        if (piles <= 0) return false;
        int item = box ? BOX : ENHANCER;
        if (owns(p, item)) { p.sendMessage("You already have one of those; use it before claiming another."); return false; }
        if (!Native950Skilling.hasSpace(p, item, 1)) { p.sendMessage("You need a free backpack space."); return false; }
        Native950Skilling.giveItem(p, item, 1);
        Native950Dnd.put(p, box ? "familiarisation.box" : "familiarisation.enhancer", piles);
        Native950Dnd.put(p, "familiarisation.piles", 0);
        return true;
    }

    // ------------------------------------------------------------------ reward items

    public boolean handlesItem(Player p, int id, String option) { return (id == BOX && "Open".equalsIgnoreCase(option)) || (id == ENHANCER && "Tear".equalsIgnoreCase(option)); }

    public void useInventory(Player p, int slot, int id, String option) {
        if (id == BOX) openBox(p, random()); else tear(p);
    }

    static boolean openBox(Player p, Native950BossRandom r) {
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space."); return false; }
        long piles = Math.max(1, Native950Dnd.get(p, "familiarisation.box"));
        if (!Native950Dnd.take(p, BOX, 1)) return false;
        double scale = Math.min(1.0, piles / (double) MAX_PILES) * Math.min(1.0, p.getSkills().getLevelForXp(Skills.SUMMONING) / 99.0);
        for (int roll = 0; roll < 2; roll++) {
            int[] row = BOX_LOOT[r.between(0, BOX_LOOT.length - 1)];
            int amount = row[1] + (int) Math.round((row[2] - row[1]) * scale);
            Native950Dnd.give(p, row[0], Math.max(1, amount));
        }
        Native950Dnd.put(p, "familiarisation.box", 0);
        return true;
    }

    /** Triple charms for 40 seconds per pile, at most 40 minutes (kept across logout as remaining time). */
    static boolean tear(Player p) {
        long piles = Math.max(1, Native950Dnd.get(p, "familiarisation.enhancer"));
        if (!Native950Dnd.take(p, ENHANCER, 1)) return false;
        long ms = Math.min(40 * 60_000L, piles * 40_000L);
        Native950Dnd.put(p, "familiarisation.tripleUntil", Native950Dnd.now() + ms);
        Native950Dnd.put(p, "familiarisation.enhancer", 0);
        p.sendMessage("Triple charm drops are active for the next " + (ms / 60_000L) + " minutes.");
        return true;
    }

    /** True while the triple-charms buff is active (for a charm-drop hook). */
    public static boolean tripleCharms(Player p) { return p != null && Native950Dnd.get(p, "familiarisation.tripleUntil") > Native950Dnd.now(); }

    public String describe(Player p) { return "Familiarisation: " + (active() ? "active at " + OBELISKS[obelisk][0] : "inactive"); }
}
