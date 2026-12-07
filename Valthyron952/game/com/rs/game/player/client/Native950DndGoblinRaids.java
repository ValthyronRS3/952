package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Goblin Raids (RS3 wiki "Goblin Raids", "Goblin Raider", "Hollowtoof", "Commander Yodri", fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>Every 30 minutes ten Goblin Raiders and Hollowtoof raid one of the twelve wiki sites (farm, forest or mine).
 *       Raiders shout "Got one!" as they plunder; each shout adds a raided item (seeds / logs and wood spirits / ores) that
 *       the raider drops on death.</li>
 *   <li>When all ten raiders are dead Hollowtoof becomes attackable (15957 -> 15958) and drops raider equipment, with a
 *       1/512 chance per gud raider piece. With combat level 22+ he can be intimidated into handing over raider
 *       equipment once per raid.</li>
 *   <li>Commander Yodri and the Black Guard arrive when the raid is beaten or after five minutes (the raiders flee). Yodri
 *       stores 20 resources per raider a player killed (at most 100 per raid) and pays them from the site type's table
 *       (farm: potato/barley/marigold seed 1/3 each; forest: noted yew 2/10, noted willow 8/10; mine: coal stone spirit
 *       3/10, iron stone spirit 3/10, noted clay 4/10).</li>
 * </ul>
 * APPROXIMATIONS: raiders shout every 20 ticks on average; the mine raiders' own plunder is copper/tin ore (the wiki names
 * only the farm and forest plunder); the Hollowtoof damage-share rule for gud equipment is simplified to the killer.
 */
public final class Native950DndGoblinRaids implements Native950BossModule {
    static final String KEY = "dnd:goblin-raids";
    static final int RAIDER = 15956, HOLLOWTOOF_TALK = 15957, HOLLOWTOOF = 15958, BLACK_GUARD = 15959, YODRI = 15960;
    static final int CADENCE = 3000, FLEE_TICKS = 500, RAIDERS = 10;
    static final int[] RAIDER_GEAR = {25351, 25352, 25353}, GUD_GEAR = {34828, 34830, 34832};
    static final String FARM = "farm", FOREST = "forest", MINE = "mine";
    static final Object[][] SITES = {
        {"in the Taverley mine", MINE, 2873, 3502}, {"to the north of the Crafting Guild", FOREST, 2923, 3308}, {"to the north of Draynor", FOREST, 3088, 3305},
        {"in Draynor wheat field", FARM, 3120, 3278}, {"at the farm north of Port Sarim", FARM, 3054, 3291}, {"in the Lumbridge farm", FARM, 3256, 3307},
        {"at the Lumbridge Swamp copper mine", MINE, 3228, 3149}, {"at the mine west of Port Sarim", MINE, 2974, 3237}, {"in the Taverley wheat field", FARM, 2896, 3398},
        {"to the south of Varrock", FOREST, 3250, 3366}, {"to the west of Varrock", FOREST, 3166, 3400}, {"to the north of the Champions' Guild", MINE, 3179, 3370},
    };
    /** Plunder a raider picks up by site type. */
    static int[] plunder(String type) { return FARM.equals(type) ? new int[]{5318, 5305, 5096} : FOREST.equals(type) ? new int[]{1511, 54915, 54916} : new int[]{436, 438, 434}; }

    boolean active; long tick, nextRaid = -1, fleeAt; int site = -1; boolean schedule = true;
    final List<NPC> raiders = new ArrayList<>();
    final Map<NPC, List<Integer>> loot = new IdentityHashMap<>();
    final Map<String, Integer> kills = new HashMap<>();
    final Set<String> intimidated = new HashSet<>();
    NPC hollowtoof, yodri;
    final List<NPC> guards = new ArrayList<>();
    Native950BossRandom random;

    Native950DndGoblinRaids() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndGoblinRaids live() { return Native950BSysDistractions.activity(Native950DndGoblinRaids.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(RAIDER, "Goblin Raider"); Native950Dnd.requireNpc(HOLLOWTOOF, "Hollowtoof"); Native950Dnd.requireNpc(HOLLOWTOOF_TALK, "Hollowtoof");
        Native950Dnd.requireNpc(YODRI, "Commander Yodri"); Native950Dnd.requireItem(25351, "Raider axe"); Native950Dnd.requireItem(34832, "Gud raider shield");
        Native950Dnd.requireItem(44801, "Iron stone spirit"); Native950Dnd.requireItem(54916, "Oak wood spirit");
    }

    public int[] npcIds() { return new int[]{RAIDER, HOLLOWTOOF_TALK, HOLLOWTOOF, YODRI}; }

    // ------------------------------------------------------------------ the raid

    public void worldTick() {
        tick++;
        if (schedule && nextRaid < 0) nextRaid = tick + random().between(100, CADENCE);
        if (schedule && tick >= nextRaid) { boolean placed = start(random().between(0, SITES.length - 1)); nextRaid = tick + (placed ? CADENCE : 100); }
        if (!active) return;
        raiders.removeIf(n -> n.hasFinished() && !loot.containsKey(n));
        if (tick % 20 == 0) shout();
        if (tick >= fleeAt) { finish(true); }
    }

    WorldTile siteTile(int index) { return new WorldTile((Integer) SITES[index][2], (Integer) SITES[index][3], 0); }

    /** A raid begins at site {@code index}. */
    boolean start(int index) {
        clear();
        WorldTile centre = siteTile(index);
        try { World.getRegion(centre.getRegionId(), true); } catch (RuntimeException unavailable) { return false; }
        site = index; active = true; fleeAt = tick + FLEE_TICKS; kills.clear(); intimidated.clear();
        Native950BossRandom r = random();
        for (int i = 0; i < RAIDERS; i++) {
            WorldTile t = Native950DndEvilTree.freeNear(centre.transform(r.between(-5, 5), r.between(-5, 5), 0), 4);
            if (t == null) continue;
            NPC n = Native950Dnd.spawnNpc(RAIDER, t, 4);
            raiders.add(n); loot.put(n, new ArrayList<>());
        }
        WorldTile ht = Native950DndEvilTree.freeNear(centre, 4);
        if (ht != null) hollowtoof = Native950Dnd.spawnNpc(HOLLOWTOOF_TALK, ht, 0);
        if (raiders.isEmpty()) { clear(); return false; }
        return true;
    }

    void shout() {
        List<NPC> alive = new ArrayList<>(); for (NPC n : raiders) if (!n.hasFinished() && !n.isDead()) alive.add(n);
        if (alive.isEmpty()) return;
        NPC n = alive.get(random().between(0, alive.size() - 1));
        int[] items = plunder((String) SITES[site][1]);
        loot.computeIfAbsent(n, k -> new ArrayList<>()).add(items[random().between(0, items.length - 1)]);
        try { n.setNextForceTalk(new com.rs.game.ForceTalk("Got one!")); } catch (RuntimeException | LinkageError noTalk) { }
    }

    int raidersLeft() { int n = 0; for (NPC r : raiders) if (!r.hasFinished() && !r.isDead()) n++; return n; }

    public void onNpcDeath(Player credited, NPC n) {
        if (n.getId() == RAIDER && loot.containsKey(n)) {
            List<Integer> items = loot.remove(n);
            WorldTile at = new WorldTile(n);
            for (int id : items) World.addGroundItem(new Item(id, 1), at, credited, true, 60, 0, false);
            if (credited != null) kills.merge(credited.getUsername(), 1, Integer::sum);
            raiders.remove(n);
            if (raidersLeft() == 0 && hollowtoof != null && hollowtoof.getId() == HOLLOWTOOF_TALK) wakeHollowtoof();
            return;
        }
        if (n.getId() == HOLLOWTOOF && n == hollowtoof) {
            if (credited != null) {
                WorldTile at = new WorldTile(n);
                Native950BossRandom r = random();
                World.addGroundItem(new Item(RAIDER_GEAR[r.between(0, 2)], 1), at, credited, true, 60, 0, false);
                for (int gud : GUD_GEAR) if (r.between(1, 512) == 1) World.addGroundItem(new Item(gud, 1), at, credited, true, 60, 0, false);
            }
            hollowtoof = null;
            finish(false);
        }
    }

    void wakeHollowtoof() {
        WorldTile at = new WorldTile(hollowtoof);
        Native950Dnd.despawnNpc(hollowtoof);
        hollowtoof = Native950Dnd.spawnNpc(HOLLOWTOOF, at, 0);
        try { hollowtoof.setNextForceTalk(new com.rs.game.ForceTalk("You'll pay for that, humie!")); } catch (RuntimeException | LinkageError noTalk) { }
    }

    /** The Black Guard arrives: the rewards are stored with Yodri, the raiders flee. */
    void finish(boolean fled) {
        if (!active) return;
        active = false;
        String type = (String) SITES[site][1];
        for (Map.Entry<String, Integer> e : kills.entrySet()) {
            Player p = Native950DndEvilTree.online(e.getKey());
            if (p == null) continue;
            int resources = Math.min(100, 20 * e.getValue());
            Native950Dnd.add(p, "goblinraid." + type, resources);
            p.sendMessage("Commander Yodri has " + resources + " resources for you for your help against the goblins.");
        }
        for (NPC n : raiders) Native950Dnd.despawnNpc(n);
        raiders.clear(); loot.clear();
        if (hollowtoof != null) Native950Dnd.despawnNpc(hollowtoof);
        hollowtoof = null;
        WorldTile centre = siteTile(site);
        Native950Dnd.despawnNpc(yodri);
        for (NPC g : guards) Native950Dnd.despawnNpc(g);
        guards.clear();
        WorldTile y = Native950DndEvilTree.freeNear(centre, 4);
        if (y != null) yodri = Native950Dnd.spawnNpc(YODRI, y, 0);
        for (int i = 0; i < 3; i++) { WorldTile g = Native950DndEvilTree.freeNear(centre.transform(i - 1, 2, 0), 3); if (g != null) guards.add(Native950Dnd.spawnNpc(BLACK_GUARD, g, 2)); }
        if (fled) for (Player p : Native950Dnd.playersNear(centre, 16)) p.sendMessage("The Black Guard arrive and the goblin raiders flee!");
    }

    void clear() {
        for (NPC n : raiders) Native950Dnd.despawnNpc(n);
        raiders.clear(); loot.clear();
        Native950Dnd.despawnNpc(hollowtoof); hollowtoof = null;
        Native950Dnd.despawnNpc(yodri); yodri = null;
        for (NPC g : guards) Native950Dnd.despawnNpc(g);
        guards.clear();
        active = false;
    }

    public void worldCleared() { raiders.clear(); loot.clear(); hollowtoof = null; yodri = null; guards.clear(); active = false; tick = 0; nextRaid = -1; fleeAt = 0; site = -1; }

    // ------------------------------------------------------------------ NPCs

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == HOLLOWTOOF_TALK) return n == hollowtoof && Native950Dnd.isOption(n, option, "Talk to");
        return n.getId() == YODRI && Native950Dnd.isOption(n, option, "Talk to");
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == HOLLOWTOOF_TALK) { intimidate(p); return; }
        long pending = Native950Dnd.get(p, "goblinraid.farm") + Native950Dnd.get(p, "goblinraid.forest") + Native950Dnd.get(p, "goblinraid.mine");
        if (pending == 0) { Native950Dnd.talk(p, n, steps(say(YODRI, "Help us fight off the goblin raiders and I'll pay you from the Black Guard's stores."))); return; }
        Native950Dnd.talk(p, n, steps(say(YODRI, "You helped us drive off the goblins. Here are the resources I owe you."), perform(() -> claim(p, random()))));
    }

    boolean intimidate(Player p) {
        if (p.getSkills().getCombatLevelWithSummoning() < 22) { p.sendMessage("Hollowtoof laughs at you."); return false; }
        if (!intimidated.add(p.getUsername())) { p.sendMessage("Hollowtoof won't be intimidated by you again."); return false; }
        Native950Dnd.give(p, RAIDER_GEAR[random().between(0, 2)], 1);
        p.sendMessage("You intimidate Hollowtoof into handing over some of his equipment.");
        return true;
    }

    /** Pays every stored resource from its site-type table. */
    static int claim(Player p, Native950BossRandom r) {
        int paid = 0;
        for (String type : new String[]{FARM, FOREST, MINE}) {
            int n = (int) Native950Dnd.get(p, "goblinraid." + type);
            if (n <= 0) continue;
            Map<Integer, Integer> out = new HashMap<>();
            for (int i = 0; i < n; i++) {
                int roll = r.between(0, 9), id;
                if (FARM.equals(type)) id = new int[]{5318, 5305, 5096}[r.between(0, 2)];
                else if (FOREST.equals(type)) id = roll < 2 ? 1516 : 1520;
                else id = roll < 3 ? 44804 : roll < 6 ? 44801 : 435;
                out.merge(id, 1, Integer::sum);
            }
            for (Map.Entry<Integer, Integer> e : out.entrySet()) Native950Dnd.give(p, e.getKey(), e.getValue());
            Native950Dnd.put(p, "goblinraid." + type, 0);
            paid += n;
        }
        return paid;
    }

    public String describe(Player p) { return "Goblin Raids: " + (active ? "raiding " + SITES[site][0] + ", " + raidersLeft() + " raiders" : "quiet"); }
}
