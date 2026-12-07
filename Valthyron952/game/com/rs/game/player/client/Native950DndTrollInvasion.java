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
 * Troll Invasion (RS3 wiki "Troll Invasion", "Captain Jute", "Reward book" and the troll pages, fetched 27 Sep 2026).
 * Monthly reward (1st, 00:00 UTC).
 *
 * <ul>
 *   <li>Captain Jute (Burthorpe, "Start-fighting") sends the player into the 950 Troll Invasion arena (supply table at
 *       1768,4126). Normal: the wiki's 20 waves ending with Cliff; hard (after one normal win): the wiki's 7 waves.
 *       Every troll of a wave must die before the next one comes. Each troll type uses the variant whose level fits the
 *       player's combat level (eight variants 1-70; runts and karambwans 1-35; Cliff 7-91); troll fathers bring three
 *       runts. The trolls are provoked onto the player.</li>
 *   <li>A safe D&D: death ends the run without item loss and the player returns to Burthorpe.</li>
 *   <li>The first play each month earns a reward book from Captain Jute ("Rewards"), worth
 *       8 x (waves reached / waves in the mode) x (L^2 - 2L + 100) XP in the skill chosen when it is read (L = that
 *       skill's level); the best run of the month counts.</li>
 * </ul>
 * <p><b>Repair mode</b> (pass 2; wiki "Troll Invasion" / "Repair", "Details and success chance"): the gatehouse parts ARE
 * placed in this arena copy - walls 9747/9768/9770/9981-9985 (broken forms 9576/9578/9580/9583/9592 "Repair"),
 * barricades 9074/9075/9244/9245 (broken 9257 "Repair"), oil drums 9573 "Fill", the oil well 9575 "Fill bucket" and the
 * ballista 10241 - so "Start-repairing" is built: ten minutes (or 1,500 trolls) with the provided hammer, tinderbox and
 * oil buckets; each repair rolls the wiki's success chart (skill level, three time regimes) and heals the gate (walls
 * and barricades 6%, ballista 5%), then a Defence roll kills 10 trolls; oil needs a Strength roll (a failed carry
 * spills the bucket). XP: 10 Construction (wall, ballista), 10 Crafting (barricade), 10 Firemaking (ammo). The retail
 * status HUD (interface 500 in the root's "HUD Overlays" slot, script 4697 on client vars 1540-1547) is bound. The book
 * counts trolls killed / 1,500. APPROXIMATIONS (not published): a part breaks every 20 ticks, the gate loses 1% per
 * broken part every 10 ticks (the run ends if it falls), a troll special every 150 ticks for 50 ticks; the ballista has
 * no menu option in this cache, so it is repaired / lit by using the hammer / tinderbox on it; broken-wall forms are
 * paired to wall pieces by id order; the morale boosts (interface 551) are not bound.
 * NOT BUILT: troll special attacks in combat mode (ranger boulder, wizard teleport/vines, dynamite, summoner familiars,
 * karambwan disease, Cliff's stun) - the trolls fight with their cache combat profiles; the archers' volley; the supply
 * table's five restores per wave.
 * APPROXIMATION: the arena is shared, not instanced; the trolls enter from the north-western path.
 */
public final class Native950DndTrollInvasion implements Native950BossModule {
    static final String KEY = "dnd:troll-invasion", DND = "troll";
    static final int JUTE = 13697, JUTE_INSIDE = 13699, BOOK = 20935, SUPPLY_TABLE = 9270;
    static final WorldTile START = new WorldTile(1765, 4124, 0), OUTSIDE = new WorldTile(2875, 3563, 0);
    static final int MOUNTAIN = 0, RANGER = 1, KARAMBWAN = 2, GENERAL = 3, WIZARD = 4, FATHER = 5, RUNT = 6, SUMMONER = 7, DYNAMITE = 8, CLIFF = 9;
    static final int[][] VARIANTS = {
        {11255, 11278, 11316, 11330, 11382, 11406, 11407, 11410}, {13652, 13653, 13654, 13657, 13658, 13659, 13660, 13661},
        {13662, 13663, 13664, 13665, 13666, 13667, 13668, 13669}, {11533, 11540, 11680, 12278, 12280, 12291, 12295, 12297},
        {12299, 12305, 12309, 12316, 12374, 12418, 12434, 12435}, {13686, 13687, 13688, 13689, 13690, 13691, 13692, 13693},
        {12880, 12881, 12882, 12883, 12884, 12885, 12901, 12902}, {13670, 13671, 13672, 13673, 13674, 13675, 13676, 13677},
        {13713, 13714, 13715, 13716, 13717, 13718, 13719, 13720}, {12921, 15114, 15114, 15114, 15114, 15114, 15114, 15114}};
    static final int[][] LEVELS = {{1, 11, 21, 30, 40, 50, 60, 70}, {1, 5, 11, 15, 21, 25, 30, 35}, {7, 16, 28, 37, 49, 58, 70, 81}};
    /** Wiki "Wave list", normal version (20 waves). */
    static final int[][] NORMAL = {{MOUNTAIN}, {RANGER}, {RANGER, MOUNTAIN}, {RANGER, MOUNTAIN, MOUNTAIN}, {KARAMBWAN}, {MOUNTAIN, KARAMBWAN},
        {RANGER, MOUNTAIN, KARAMBWAN}, {GENERAL}, {GENERAL, RANGER, MOUNTAIN}, {GENERAL, GENERAL, RANGER}, {WIZARD}, {WIZARD, MOUNTAIN, KARAMBWAN},
        {WIZARD, RANGER, MOUNTAIN, KARAMBWAN}, {DYNAMITE, FATHER}, {FATHER, GENERAL, MOUNTAIN, KARAMBWAN}, {WIZARD, FATHER, RANGER, MOUNTAIN, KARAMBWAN},
        {DYNAMITE, SUMMONER}, {DYNAMITE, WIZARD, SUMMONER, FATHER, RANGER, MOUNTAIN, KARAMBWAN}, {DYNAMITE, WIZARD, FATHER, RANGER, MOUNTAIN, KARAMBWAN}, {CLIFF}};
    /** Wiki "Wave list", hard version (7 waves). */
    static final int[][] HARD = {{RANGER, RANGER, RANGER, MOUNTAIN, MOUNTAIN, MOUNTAIN, MOUNTAIN},
        {KARAMBWAN, KARAMBWAN, KARAMBWAN, RANGER, MOUNTAIN, MOUNTAIN}, {WIZARD, GENERAL, GENERAL, GENERAL, RANGER, RANGER, MOUNTAIN},
        {WIZARD, WIZARD, GENERAL, FATHER, KARAMBWAN, KARAMBWAN, RANGER, MOUNTAIN, MOUNTAIN}, {FATHER, FATHER, WIZARD, GENERAL, KARAMBWAN, KARAMBWAN, RANGER, MOUNTAIN, MOUNTAIN},
        {SUMMONER, SUMMONER, DYNAMITE, FATHER, WIZARD, KARAMBWAN, RANGER, MOUNTAIN}, {CLIFF, DYNAMITE, FATHER, WIZARD, KARAMBWAN, RANGER, MOUNTAIN}};

    /** One player's run. */
    static final class Run { boolean hard; int wave; final List<NPC> trolls = new ArrayList<>(); long nextWaveAt = -1; }

    final Map<String, Run> runs = new HashMap<>();
    long tick;
    NPC juteInside;
    Native950BossRandom random;

    Native950DndTrollInvasion() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndTrollInvasion live() { return Native950BSysDistractions.activity(Native950DndTrollInvasion.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(JUTE, "Captain Jute"); Native950Dnd.requireItem(BOOK, "Reward book"); Native950Dnd.requireObject(SUPPLY_TABLE, "Supply table");
        Native950Dnd.requireNpc(VARIANTS[MOUNTAIN][0], "Mountain troll"); Native950Dnd.requireNpc(VARIANTS[RANGER][7], "Troll ranger");
        Native950Dnd.requireNpc(VARIANTS[KARAMBWAN][0], "Poorly Cooked Karambwan"); Native950Dnd.requireNpc(VARIANTS[GENERAL][0], "Troll general");
        Native950Dnd.requireNpc(VARIANTS[WIZARD][0], "Wizard"); Native950Dnd.requireNpc(VARIANTS[FATHER][0], "Troll father"); Native950Dnd.requireNpc(VARIANTS[RUNT][0], "Troll runt");
        Native950Dnd.requireNpc(VARIANTS[SUMMONER][0], "Summoner"); Native950Dnd.requireNpc(VARIANTS[DYNAMITE][0], "Dynamite"); Native950Dnd.requireNpc(VARIANTS[CLIFF][0], "Cliff");
    }

    public int[] npcIds() {
        List<Integer> ids = new ArrayList<>(); ids.add(JUTE); ids.add(JUTE_INSIDE);
        for (int[] v : VARIANTS) for (int id : v) if (!ids.contains(id)) ids.add(id);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public int[] itemIds() { return new int[]{BOOK}; }

    static boolean inArena(WorldTile t) { return t.getPlane() == 0 && t.getX() >= 1740 && t.getX() <= 1800 && t.getY() >= 4100 && t.getY() <= 4150; }

    /** The variant of {@code type} whose level best fits the player's combat level. */
    static int variant(int type, int combat) {
        int[] lv = type == RUNT || type == KARAMBWAN ? LEVELS[1] : type == CLIFF ? LEVELS[2] : LEVELS[0];
        int target = type == RUNT || type == KARAMBWAN ? combat / 4 : combat / 2;
        int best = 0; for (int i = 0; i < lv.length; i++) if (lv[i] <= Math.max(1, target)) best = i;
        return VARIANTS[type][best];
    }

    // ------------------------------------------------------------------ runs

    boolean start(Player p, boolean hard) {
        if (runs.containsKey(p.getUsername())) return false;
        Native950DndTrollRepair rep = Native950DndTrollRepair.live();
        if (rep != null && rep.runs.containsKey(p.getUsername())) return false;
        if (hard && Native950Dnd.get(p, "troll.normalWins") == 0) { p.sendMessage("You must defend Burthorpe on the normal difficulty first."); return false; }
        Run r = new Run(); r.hard = hard; r.nextWaveAt = tick + 5;
        runs.put(p.getUsername(), r);
        Native950Dnd.use(p, DND, Native950Dnd.Period.MONTHLY);
        Native950Dnd.put(p, "troll.playMonth", Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, Native950Dnd.now()));
        p.getActionManager().forceStop(); p.resetWalkSteps();
        World.getRegion(START.getRegionId(), true);
        p.setNextWorldTile(new WorldTile(START));
        if (juteInside == null || juteInside.hasFinished()) { WorldTile j = Native950DndEvilTree.freeNear(START.transform(3, -2, 0), 3); if (j != null) juteInside = Native950Dnd.spawnNpc(JUTE_INSIDE, j, 0); }
        p.sendMessage("The trolls are coming! Defend Burthorpe" + (hard ? " (hard)." : "."));
        return true;
    }

    public void worldTick() {
        tick++;
        if (runs.isEmpty()) return;
        for (Map.Entry<String, Run> e : new ArrayList<>(runs.entrySet())) {
            Player p = Native950DndEvilTree.online(e.getKey());
            Run r = e.getValue();
            if (p == null) { end(null, e.getKey(), r, false); continue; }
            r.trolls.removeIf(n -> n.hasFinished() || n.isDead());
            if (r.nextWaveAt >= 0 && tick >= r.nextWaveAt) { spawnWave(p, r); r.nextWaveAt = -1; }
            else if (r.nextWaveAt < 0 && r.trolls.isEmpty()) waveCleared(p, r);
        }
    }

    int[][] waves(Run r) { return r.hard ? HARD : NORMAL; }

    void spawnWave(Player p, Run r) {
        int[] wave = waves(r)[r.wave];
        int combat = p.getSkills().getCombatLevelWithSummoning();
        Native950BossRandom rnd = random();
        for (int type : wave) {
            spawnTroll(p, r, type, combat, rnd);
            if (type == FATHER) for (int i = 0; i < 3; i++) spawnTroll(p, r, RUNT, combat, rnd);
        }
        p.sendMessage("Wave " + (r.wave + 1) + " of " + waves(r).length + " approaches!");
    }

    private void spawnTroll(Player p, Run r, int type, int combat, Native950BossRandom rnd) {
        WorldTile t = Native950DndEvilTree.freeNear(new WorldTile(rnd.between(1752, 1760), rnd.between(4134, 4140), 0), 4);
        if (t == null) t = Native950DndEvilTree.freeNear(START.transform(-6, 6, 0), 5);
        if (t == null) return;
        NPC n = Native950Dnd.spawnNpc(variant(type, combat), t, 0);
        r.trolls.add(n);
        try { Native950World.getInstance().nativeCombat().provoke(p, n); } catch (RuntimeException | LinkageError headless) { }
    }

    void waveCleared(Player p, Run r) {
        r.wave++;
        record(p, r);
        if (r.wave >= waves(r).length) { if (!r.hard) Native950Dnd.add(p, "troll.normalWins", 1); p.sendMessage("You have defended Burthorpe! The trolls retreat."); end(p, p.getUsername(), r, true); return; }
        r.nextWaveAt = tick + 5;
    }

    /** Keeps the month's best fraction of waves (in thousandths) for the reward book. */
    void record(Player p, Run r) {
        long month = Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, Native950Dnd.now());
        int frac = r.wave * 1000 / waves(r).length;
        if (Native950Dnd.get(p, "troll.bestMonth", Long.MIN_VALUE) != month) { Native950Dnd.put(p, "troll.bestMonth", month); Native950Dnd.put(p, "troll.best", 0); }
        if (frac > Native950Dnd.get(p, "troll.best")) Native950Dnd.put(p, "troll.best", frac);
    }

    void end(Player p, String name, Run r, boolean leave) {
        runs.remove(name);
        for (NPC n : r.trolls) Native950Dnd.despawnNpc(n);
        r.trolls.clear();
        if (p != null && leave) { p.getActionManager().forceStop(); p.setNextWorldTile(new WorldTile(OUTSIDE)); }
    }

    public void onPlayerDeath(Player p) { Run r = runs.get(p.getUsername()); if (r != null) { end(p, p.getUsername(), r, false); p.sendMessage("The trolls overwhelm you. Captain Jute's men drag you to safety."); } }
    public void onLogout(Player p) { Run r = runs.get(p.getUsername()); if (r != null) end(p, p.getUsername(), r, false); if (inArena(p)) p.setLocation(new WorldTile(OUTSIDE)); }
    public String safeDeath(Player p) { return inArena(p) ? "You died in the Troll Invasion, a safe activity: you keep your items." : null; }
    public WorldTile respawnTile(Player p) { return inArena(p) ? new WorldTile(OUTSIDE) : null; }
    public String attackRefusal(Player p, NPC n) {
        for (Map.Entry<String, Run> e : runs.entrySet()) if (e.getValue().trolls.contains(n)) return e.getKey().equals(p.getUsername()) ? null : "Those trolls are attacking someone else.";
        return null;
    }

    public void worldCleared() { runs.clear(); juteInside = null; }

    // ------------------------------------------------------------------ Captain Jute and the reward book

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == JUTE) return Native950Dnd.isOption(n, option, "Talk to") || Native950Dnd.isOption(n, option, "Start-fighting") || Native950Dnd.isOption(n, option, "Rewards") || Native950Dnd.isOption(n, option, "Start-repairing");
        return n.getId() == JUTE_INSIDE && (Native950Dnd.isOption(n, option, "Leave") || Native950Dnd.isOption(n, option, "Talk to"));
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() == JUTE_INSIDE) { Run r = runs.get(p.getUsername()); if (r != null) end(p, p.getUsername(), r, true); else p.setNextWorldTile(new WorldTile(OUTSIDE)); return; }
        if (Native950Dnd.isOption(n, option, "Rewards")) { reward(p); return; }
        if (Native950Dnd.isOption(n, option, "Start-repairing")) { Native950DndTrollRepair rep = Native950DndTrollRepair.live(); if (rep != null) rep.start(p); return; }
        boolean hardOk = Native950Dnd.get(p, "troll.normalWins") > 0;
        Native950Dnd.talk(p, n, steps(say(JUTE, "The trolls are attacking Burthorpe! Will you help us drive them back?"),
                hardOk ? menu("Defend Burthorpe", labels("Fight: normal (20 waves).", "Fight: hard (7 waves).", "Repair the gatehouse.", "I'd like my reward.", "Not now."),
                        steps(perform(() -> start(p, false))), steps(perform(() -> start(p, true))), steps(perform(() -> repair(p))), steps(perform(() -> reward(p))), steps())
                       : menu("Defend Burthorpe", labels("Fight the trolls.", "Repair the gatehouse.", "I'd like my reward.", "Not now."),
                        steps(perform(() -> start(p, false))), steps(perform(() -> repair(p))), steps(perform(() -> reward(p))), steps())));
    }

    /** Pass 2: the repair version (Native950DndTrollRepair). */
    static void repair(Player p) { Native950DndTrollRepair rep = Native950DndTrollRepair.live(); if (rep != null) rep.start(p); }

    /** The month's reward book (once a month, after playing this month). */
    boolean reward(Player p) {
        long month = Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, Native950Dnd.now());
        if (Native950Dnd.get(p, "troll.playMonth", Long.MIN_VALUE) != month) { p.sendMessage("Captain Jute: Help us fight the trolls this month first."); return false; }
        if (Native950Dnd.get(p, "troll.bookMonth", Long.MIN_VALUE) == month) { p.sendMessage("Captain Jute: You've already had your reward this month."); return false; }
        if (!Native950Skilling.hasSpace(p, BOOK, 1)) { p.sendMessage("You need a free backpack space."); return false; }
        long best = Native950Dnd.get(p, "troll.bestMonth", Long.MIN_VALUE) == month ? Native950Dnd.get(p, "troll.best") : 0;
        Native950Dnd.put(p, "troll.bookMonth", month);
        Native950Dnd.put(p, "troll.book", Math.max(1, best));
        Native950Skilling.giveItem(p, BOOK, 1);
        p.sendMessage("Captain Jute hands you a reward book.");
        return true;
    }

    /** Wiki reward-book formula: 8 x (waves reached / waves) x (L^2 - 2L + 100). */
    static double bookXp(int level, long fracThousandths) { return 8.0 * (fracThousandths / 1000.0) * (level * level - 2 * level + 100); }

    public boolean handlesItem(Player p, int id, String option) { return id == BOOK && "Read".equalsIgnoreCase(option); }

    public void useInventory(Player p, int slot, int id, String option) {
        Native950DndSkillChoice.open(p, slot, id, "Choose a skill for the reward book.", Native950Dnd.SKILLS, skill -> readBook(p, skill)); // pass 2: retail skill screen
    }

    static boolean readBook(Player p, int skill) {
        if (!Native950Dnd.take(p, BOOK, 1)) return false;
        long frac = Math.max(1, Native950Dnd.get(p, "troll.book"));
        double xp = bookXp(p.getSkills().getLevelForXp(skill), frac);
        p.getSkills().addNative950RewardXp(skill, xp);
        Native950Dnd.put(p, "troll.book", 0);
        p.sendMessage(String.format(java.util.Locale.ROOT, "You read the book and gain %.1f %s experience.", xp, Skills.SKILL_NAME[skill]));
        return true;
    }

    public String describe(Player p) { Run r = p == null ? null : runs.get(p.getUsername()); return r == null ? "Troll Invasion: no run" : "Troll Invasion: wave " + (r.wave + 1) + (r.hard ? " (hard)" : ""); }
}
