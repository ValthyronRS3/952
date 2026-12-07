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
 * BIG8P2 "dnd": Goebie Supply Runs (RS3 wiki "Supply run", "Quercy", "Querci", "Supply rock", "Goebie supplies",
 * "World window", "Mazcab"; fetched 28 Sep 2026). Pass 1 missed the hosts: the 950 cache names them "Acca Otot"
 * (21398) / "Acca Kanatah" (21399) as villages' chiefs, and the run's own NPCs are Querci (21408, Kanatah,
 * "Toggle-participation") and Quercy (21407, Otot, "Give-supplies").
 *
 * <p><b>Getting there</b>: the world window (97272) at the desert goebie camp (3086,2869) "Pass through" and the Mazcab
 * portal (97808, 4314,780) "Enter" (wiki "World window": the matching portal on Mazcab leads back to the camp). Neither
 * was routed natively, so this module carries both.
 *
 * <p><b>The run</b> (wiki "Supply run"): every 12 hours at about 00:05 and 12:05 UTC for 20 minutes the rock by Querci
 * (map 97810 at 4384,780) becomes the supply rock (97811, "Take supply"); it holds 250 supplies. Each take gives one
 * goebie supplies (35207). A player may deliver up to 10 a day ("The adventurer may deliver up to 10 goebie supplies
 * daily"); Quercy offers a choice between the run's two skills - one pair per run: Agility/Crafting, Farming/Herblore
 * or Hunter/Woodcutting - and pays s x (L^2/2 - L + 50) XP for s supplies at level L. At 10: "You've successfully handed
 * in all you can for today. PvP has been toggled off." Carried supplies vanish when the run ends and on logout.
 * Ironman accounts cannot take part.
 *
 * <p>APPROXIMATION: the run's safe PvP (players flagged by taking supplies may attack each other; a kill drops only the
 * victim's supplies) is not modelled - this engine has no native player-versus-player combat. Taking supplies flags the
 * player (message and the tracker), dying while flagged is safe and loses only the carried supplies.
 */
final class Native950DndSupplyRun implements Native950BossModule {
    static final String KEY = "dnd:supplyrun", DND = "supplyrun";
    static final int QUERCY = 21407, QUERCI = 21408, SUPPLIES = 35207, SUPPLIES_NOTED = 35208;
    static final int ROCK = 97810, SUPPLY_ROCK = 97811, WORLD_WINDOW = 97272, PORTAL = 97808;
    static final WorldTile ROCK_TILE = new WorldTile(4384, 780, 0), QUERCI_TILE = new WorldTile(4382, 782, 0), QUERCY_TILE = new WorldTile(4172, 928, 0);
    static final WorldTile WINDOW_TILE = new WorldTile(3086, 2869, 0), PORTAL_TILE = new WorldTile(4314, 780, 0);
    static final WorldTile MAZCAB_ARRIVAL = new WorldTile(4315, 782, 0), CAMP_ARRIVAL = new WorldTile(3088, 2870, 0);
    static final int DAILY_CAP = 10, ROCK_SUPPLIES = 250, START_MINUTE = 5, RUN_MINUTES = 20;
    static final int[][] PAIRS = {{Skills.AGILITY, Skills.CRAFTING}, {Skills.FARMING, Skills.HERBLORE}, {Skills.HUNTER, Skills.WOODCUTTING}};
    /** Tracker varbit (script 13784: "supplies handed in today", done at 10). */
    static final int TRACKER_VARBIT = 28796, TRACKER_VARP = 5789;

    NPC quercy, querci;
    boolean active; long runIndex = Long.MIN_VALUE; int left, pair;
    WorldObject rock;
    Native950BossRandom random;
    boolean schedule = true;

    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndSupplyRun live() { return Native950BSysDistractions.activity(Native950DndSupplyRun.class); }

    static {
        Native950DndTrackerVars.register(TRACKER_VARBIT, TRACKER_VARP, p -> Math.min(DAILY_CAP, handedToday(p)));
    }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(QUERCY, "Quercy"); Native950Dnd.requireNpc(QUERCI, "Querci");
        Native950Dnd.requireItem(SUPPLIES, "Goebie supplies");
        Native950Dnd.requireObject(ROCK, "Rock"); Native950Dnd.requireObject(SUPPLY_ROCK, "Supply rock");
        Native950Dnd.requireObject(WORLD_WINDOW, "World window"); Native950Dnd.requireObject(PORTAL, "Portal");
        if (com.rs.cache.Cache.STORE == null) return;
        com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(TRACKER_VARBIT);
        if (d.baseVar != TRACKER_VARP || d.endBit - d.startBit != 3) throw new IllegalStateException("supply run tracker varbit moved");
    }

    public int[] npcIds() { return new int[]{QUERCY, QUERCI}; }
    public int[] objectIds() { return new int[]{SUPPLY_ROCK, ROCK, WORLD_WINDOW, PORTAL}; }
    public int[] itemIds() { return new int[]{SUPPLIES}; }

    // ------------------------------------------------------------------ schedule

    /** The 12-hour run window containing {@code ms}, or MIN_VALUE outside the 20 minutes after hh:05 (hh = 0, 12). */
    static long runAt(long ms) {
        long minute = Math.floorDiv(ms, 60_000L);
        long half = Math.floorDiv(minute, 720L), into = minute - half * 720L;
        return into >= START_MINUTE && into < START_MINUTE + RUN_MINUTES ? half : Long.MIN_VALUE;
    }

    public void worldTick() {
        if (quercy == null || quercy.hasFinished()) quercy = spawn(QUERCY, QUERCY_TILE);
        if (querci == null || querci.hasFinished()) querci = spawn(QUERCI, QUERCI_TILE);
        if (!schedule) return;
        long run = runAt(Native950Dnd.now());
        if (run != Long.MIN_VALUE && (!active || run != runIndex)) start(run);
        else if (run == Long.MIN_VALUE && active) end();
    }

    static NPC spawn(int id, WorldTile t) {
        try { World.getRegion(t.getRegionId(), true); } catch (RuntimeException unavailable) { return null; }
        return Native950Dnd.spawnNpc(id, t, 0);
    }

    void start(long run) {
        try { World.getRegion(ROCK_TILE.getRegionId(), true); } catch (RuntimeException unavailable) { return; }
        rock = new WorldObject(SUPPLY_ROCK, 10, 0, ROCK_TILE.getX(), ROCK_TILE.getY(), 0);
        World.spawnObject(rock);
        active = true; runIndex = run; left = ROCK_SUPPLIES; pair = random().between(0, PAIRS.length - 1);
        for (Player p : World.getPlayers()) if (p != null && p.isNative950() && onMazcab(p)) p.sendMessage("<col=2FBD2F>A goebie supply run has begun at Kanatah.</col>");
    }

    void end() {
        active = false;
        if (rock != null) { World.spawnObject(new WorldObject(ROCK, 10, 0, ROCK_TILE.getX(), ROCK_TILE.getY(), 0)); rock = null; }
        for (Player p : World.getPlayers()) if (p != null && p.isNative950()) dropSupplies(p, "The supply run has ended and your goebie supplies crumble away.");
    }

    public void worldCleared() { end(); quercy = null; querci = null; runIndex = Long.MIN_VALUE; left = 0; }

    static boolean onMazcab(WorldTile t) { return t.getX() >= 4096 && t.getX() < 4480 && t.getY() >= 704 && t.getY() < 1024; }

    // ------------------------------------------------------------------ per player

    static long today() { return Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, Native950Dnd.now()); }
    static int handedToday(Player p) { return Native950Dnd.get(p, "supplyrun.day", Long.MIN_VALUE) == today() ? (int) Native950Dnd.get(p, "supplyrun.handed") : 0; }
    static int carried(Player p) { return Native950Dnd.carried(p, SUPPLIES) + Native950Dnd.carried(p, SUPPLIES_NOTED); }
    static boolean flagged(Player p) { return Native950Dnd.get(p, "supplyrun.flag") != 0; }

    static void dropSupplies(Player p, String message) {
        int n = Native950Dnd.carried(p, SUPPLIES), noted = Native950Dnd.carried(p, SUPPLIES_NOTED);
        if (n > 0) p.getInventory().deleteItem(SUPPLIES, n);
        if (noted > 0) p.getInventory().deleteItem(SUPPLIES_NOTED, noted);
        if (flagged(p)) Native950Dnd.put(p, "supplyrun.flag", 0);
        if ((n > 0 || noted > 0) && message != null) p.sendMessage(message);
    }

    /** "Take supply" on the supply rock. */
    boolean take(Player p) {
        if (!active || rock == null) { p.sendMessage("There are no supplies here right now."); return false; }
        if (p.isIronMan()) { p.sendMessage("As an Ironman, you cannot take part in supply runs."); return false; }
        if (handedToday(p) + carried(p) >= DAILY_CAP) { p.sendMessage("You can't deliver any more supplies today."); return false; }
        if (left <= 0) { p.sendMessage("The supply rock is empty."); return false; }
        if (!Native950Skilling.hasSpace(p, SUPPLIES, 1)) { p.sendMessage("You don't have enough inventory space."); return false; }
        p.setNextAnimation(new Animation(827));
        Native950Skilling.giveItem(p, SUPPLIES, 1); left--;
        if (!flagged(p)) { Native950Dnd.put(p, "supplyrun.flag", 1); p.sendMessage("<col=2FBD2F>You are now flagged for safe PvP.</col>"); }
        else p.sendMessage("You take some goebie supplies from the rock.");
        return true;
    }

    /** Quercy's hand-in: the XP choice for the carried supplies (capped at 10 a day). */
    void giveSupplies(Player p, NPC n) {
        int have = carried(p), room = DAILY_CAP - handedToday(p);
        if (have == 0) { Native950Dnd.talk(p, n, steps(say(QUERCY, "Bring me goebie supplies from Kanatah while a supply run is on, and I will reward you."))); return; }
        if (room <= 0) {
            dropSupplies(p, null);
            Native950Dnd.talk(p, n, steps(say(QUERCY, "You've already brought me all I can take from you today. Thank you!")));
            return;
        }
        final int count = Math.min(have, room);
        final int[] skills = PAIRS[pair];
        Native950Dnd.talk(p, n, steps(say(QUERCY, "Supplies! Wonderful. I can teach you a little in return - which would you prefer?"),
                menu("Choose a skill", labels(Native950Dnd.skillName(skills[0]), Native950Dnd.skillName(skills[1])),
                        steps(perform(() -> handIn(p, count, skills[0]))), steps(perform(() -> handIn(p, count, skills[1]))))));
    }

    static double xp(int supplies, int level) { return supplies * (level * (double) level / 2.0D - level + 50.0D); }

    boolean handIn(Player p, int count, int skill) {
        int room = DAILY_CAP - handedToday(p);
        count = Math.min(count, Math.min(room, carried(p)));
        if (count <= 0) return false;
        int plain = Math.min(count, Native950Dnd.carried(p, SUPPLIES));
        if (plain > 0) p.getInventory().deleteItem(SUPPLIES, plain);
        if (count - plain > 0) p.getInventory().deleteItem(SUPPLIES_NOTED, count - plain);
        int total = handedToday(p) + count;
        Native950Dnd.put(p, "supplyrun.day", today()); Native950Dnd.put(p, "supplyrun.handed", total);
        double gained = p.getSkills().addNative950RewardXp(skill, xp(count, p.getSkills().getLevelForXp(skill)));
        p.sendMessage(String.format(java.util.Locale.ROOT, "You hand in %d goebie supplies and gain %,.1f %s XP.", count, gained, Native950Dnd.skillName(skill)));
        if (total >= DAILY_CAP) {
            dropSupplies(p, null);
            Native950Dnd.put(p, "supplyrun.flag", 0);
            Native950Dnd.use(p, DND, Native950Dnd.Period.DAILY);
            p.sendMessage("<col=2FBD2F>You've successfully handed in all you can for today. PvP has been toggled off.</col>");
        }
        Native950DndTrackerVars.refresh(p);
        return true;
    }

    // ------------------------------------------------------------------ hooks

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null || (n.getId() != QUERCY && n.getId() != QUERCI) || !onMazcab(n)) return false;
        return option == 1 || option == 3;
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == QUERCY) {
            if (option == 3) { giveSupplies(p, n); return; }
            Native950Dnd.talk(p, n, steps(say(QUERCY, "Welcome to Otot! Every twelve hours a supply run starts at Kanatah. Bring me the goebie supplies from their supply rock and I'll reward you with experience."),
                    say(QUERCY, "You can deliver up to ten supplies a day. Anyone carrying supplies is fair game while the run lasts, so watch yourself in the Nemi forest.")));
            return;
        }
        if (option == 3) {
            if (!flagged(p)) { p.sendMessage("You are not taking part in a supply run."); return; }
            dropSupplies(p, "You leave your supplies with Querci.");
            p.sendMessage("<col=2FBD2F>PvP has been toggled off.</col>");
            return;
        }
        String when = active ? "A supply run is on right now - take supplies from the rock beside me and carry them to Quercy in Otot."
                : "The next supply run starts in " + Native950Dnd.duration(untilNext(Native950Dnd.now())) + ".";
        Native950Dnd.talk(p, n, steps(say(QUERCI, when)));
    }

    static long untilNext(long ms) {
        long minute = Math.floorDiv(ms, 60_000L), into = Math.floorMod(minute, 720L);
        long wait = into < START_MINUTE ? START_MINUTE - into : 720 - into + START_MINUTE;
        return wait * 60_000L - Math.floorMod(ms, 60_000L);
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option != 1) return false;
        if (o.getId() == SUPPLY_ROCK) return o.matches(ROCK_TILE);
        if (o.getId() == WORLD_WINDOW) return o.matches(WINDOW_TILE);
        return o.getId() == PORTAL && o.matches(PORTAL_TILE);
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (o.getId() == SUPPLY_ROCK) { take(p); return; }
        if (o.getId() == WORLD_WINDOW) { p.setNextWorldTile(MAZCAB_ARRIVAL); p.sendMessage("You pass through the world window."); return; }
        p.setNextWorldTile(CAMP_ARRIVAL);
    }

    public void onLogout(Player p) { dropSupplies(p, null); }
    public void onLogin(Player p) { dropSupplies(p, null); }

    public String safeDeath(Player p) { return flagged(p) && onMazcab(p) ? "A supply run is safe: you lose only the goebie supplies you were carrying." : null; }
    public void onPlayerDeath(Player p) { if (flagged(p)) dropSupplies(p, null); }

    public String describe(Player p) { return "Supply run: " + (active ? "active, " + left + " supplies left, pair " + pair : "next in " + Native950Dnd.duration(untilNext(Native950Dnd.now()))); }
}
