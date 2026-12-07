package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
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
 * Rush of Blood (RS3 wiki "Rush of Blood", "Reward book (Rush of Blood)", fetched 27 Sep 2026). Weekly (Wednesday).
 *
 * <ul>
 *   <li>Morvran's Dungeon (the cage in the Iorwerth district, 2195,3325 plane 1, leads down to the 950 arena at
 *       2201-2221, 9690-9704 plane 1). Morvran (21550, beside the arena) starts a reward run (once a week) or a trial run
 *       at Bronze (Slayer 85), Silver (90), Gold (95) or Platinum (99).</li>
 *   <li>Passing the energy barrier starts ten minutes of waves drawn from the wiki's per-tier lists (Bronze waves 1-10 /
 *       11+, Silver 1-5 / 6-10 / 11+, Gold 1-5 / 6-10 / 11+, Platinum all from the last list). A wave is cleared when its
 *       monsters die; death ends the run with the waves cleared so far. It is safe.</li>
 *   <li>Reward runs: every kill gives Slayer XP; when the time is up the reward chest holds the reward book (Read: XP in
 *       a chosen skill); the first 20-wave clear on any tier gives a 50,000 Slayer XP lamp.</li>
 * </ul>
 * APPROXIMATIONS: the wiki publishes the reward book only at level 99 with 20 waves (Bronze 7,500, Silver 13,153,
 * Platinum 23,294; Gold interpolated as 18,224), so the book pays that anchor x waves/20 x (L^2 - 2L + 100) / 9,703
 * (the level curve of the other D&D reward books); a kill's Slayer XP is its life points / 10; the chest's share of
 * monster drops is not modelled (the monsters drop their ordinary loot); monster forms are the first attackable cache
 * id of each wiki name; quest requirements are waived (not ported); the arena is shared, not instanced.
 */
public final class Native950DndRushOfBlood implements Native950BossModule {
    static final String KEY = "dnd:rush-of-blood", DND = "rushofblood";
    static final int MORVRAN = 21550, BOOK = 32193, LAMP = 32283, CAGE_IN = 93052, CAGE_OUT = 92813, BARRIER = 93065, CHEST = 92817, RUN_TICKS = 1000;
    static final WorldTile ENTRANCE = new WorldTile(2209, 9710, 1), ARENA = new WorldTile(2211, 9700, 1), OUTSIDE = new WorldTile(2196, 3328, 1);
    static final String[] TIERS = {"Bronze", "Silver", "Gold", "Platinum"};
    static final int[] TIER_SLAYER = {85, 90, 95, 99};
    static final double[] BOOK_AT_99 = {7500, 13153, 18224, 23294};
    /** Wave groups: each entry is "count name; count name". A..D = the wiki lists. */
    static final String[] LIST_A = {"3 Abyssal demon", "6 Baby black dragon", "5 Dagannoth", "2 Exiled kalphite paragon;2 Exiled kalphite soldier", "3 Exiled kalphite worker",
        "5 Greater demon", "4 Grotworm", "1 Ket-Zek", "4 Rorarius", "1 Tok-Xil", "5 TzHaar-Hur", "1 TzHaar-Ket;1 TzHaar-Mej;2 TzHaar-Xil", "4 Vyrewatch", "1 Yt-MejKot"};
    static final String[] LIST_B = {"5 Aquanite", "4 Aviansie", "4 Black demon", "1 Capsarius;2 Gladius", "3 Dagannoth sentinel", "3 Death spawn;3 Nechryael",
        "2 Exiled kalphite guardian;1 Exiled kalphite marauder", "3 Iron dragon", "5 Mutated jadinko baby", "1 Vyrelady;1 Vyrelord"};
    static final String[] LIST_C = {"4 Black dragon", "4 Dagannoth guardian", "4 Dark beast", "3 Desert strykewyrm", "4 Mature grotworm", "2 Mithril dragon",
        "5 Mutated jadinko guard", "3 Steel dragon", "5 TokHaar-Hur", "1 TokHaar-Ket;1 TokHaar-Mej;1 TokHaar-Xil", "2 TokHaar-Ket Champion", "1 TokHaar-Ket-Zek",
        "1 TokHaar-Tok-Xil", "1 TokHaar-Yt-MejKot", "4 Waterfiend"};
    static final String[] LIST_D = {"1 Adamant dragon", "2 Airut", "1 Automaton generator;1 Automaton guardian", "1 Bladed muspah;1 Force muspah", "1 Celestial dragon",
        "3 Ice strykewyrm", "1 Ganodermic beast;2 Ganodermic runt", "1 Kal'gerion demon", "5 Mutated jadinko male", "1 Tormented demon", "1 Glacor"};
    /** Candidate cache ids per wiki monster name (dumps/npcs.txt); the first one with an Attack option is used. */
    static final Map<String, int[]> CANDIDATES = new HashMap<>();
    static {
        Object[][] rows = {{"Abyssal demon", 1615, 4230, 9086, 21502, 22496}, {"Baby black dragon", 3376, 25748}, {"Dagannoth", 1338, 1340, 1342, 2455, 2456},
            {"Exiled kalphite paragon", 16704}, {"Exiled kalphite soldier", 16703}, {"Exiled kalphite worker", 16700, 16702}, {"Greater demon", 83, 4698, 4699, 4700, 4701},
            {"Grotworm", 15462, 15495}, {"Ket-Zek", 2743, 2744, 15192, 16271}, {"Rorarius", 17144, 22262, 22297}, {"Tok-Xil", 2631, 2632, 2739, 2740},
            {"TzHaar-Hur", 2600, 2601, 2602, 2603}, {"TzHaar-Ket", 2611, 2614, 2615, 2616}, {"TzHaar-Mej", 2591, 2592, 2594}, {"TzHaar-Xil", 2605, 2606, 2607},
            {"Vyrewatch", 3630, 3631, 4782, 4837, 4838}, {"Yt-MejKot", 2741, 2742, 15191}, {"Aquanite", 9172, 21499, 24684}, {"Aviansie", 6232, 6233, 6234, 6235},
            {"Black demon", 84, 677, 4702, 4703}, {"Capsarius", 17146, 22260, 22295}, {"Gladius", 17145, 22259, 22294}, {"Dagannoth sentinel", 9089, 14467, 14468},
            {"Death spawn", 1614, 10703}, {"Nechryael", 1613, 10702, 21501}, {"Exiled kalphite guardian", 16705}, {"Exiled kalphite marauder", 16706, 17156},
            {"Iron dragon", 1591, 10776, 10777}, {"Mutated jadinko baby", 13820}, {"Vyrelady", 4810, 4811, 4812, 14120}, {"Vyrelord", 4822, 4823, 4824, 14128},
            {"Black dragon", 54, 4673, 4674, 4675}, {"Dagannoth guardian", 9092}, {"Dark beast", 2783, 21498, 24639}, {"Desert strykewyrm", 9465},
            {"Mature grotworm", 15463}, {"Mithril dragon", 5363, 8424, 21201}, {"Mutated jadinko guard", 13821}, {"Steel dragon", 1592, 3590, 19101},
            {"TokHaar-Hur", 15183, 15201, 17117}, {"TokHaar-Ket", 15186, 15204, 16211, 17120}, {"TokHaar-Mej", 15185, 15203, 17118}, {"TokHaar-Xil", 15184, 15202, 16210, 17119},
            {"TokHaar-Ket Champion", 15187, 16212, 17121}, {"TokHaar-Ket-Zek", 15207, 16264, 17124}, {"TokHaar-Tok-Xil", 15205, 16262, 17122},
            {"TokHaar-Yt-MejKot", 15206, 16263, 17123}, {"Waterfiend", 5361, 9054, 9056, 9057}, {"Adamant dragon", 8969, 21135, 21202}, {"Airut", 18621, 18622, 21344},
            {"Automaton generator", 16905, 16908, 16956}, {"Automaton guardian", 16907, 16910, 16954}, {"Bladed muspah", 19152, 23689}, {"Force muspah", 19151, 21558, 23683},
            {"Celestial dragon", 19109, 19110}, {"Ice strykewyrm", 9463}, {"Ganodermic beast", 14696, 14697}, {"Ganodermic runt", 14698, 14699},
            {"Kal'gerion demon", 14973, 14974, 14975, 14976, 14977}, {"Mutated jadinko male", 13822}, {"Tormented demon", 8349, 8350, 8351}, {"Glacor", 14301, 28450}};
        for (Object[] r : rows) { int[] ids = new int[r.length - 1]; for (int i = 1; i < r.length; i++) ids[i - 1] = (Integer) r[i]; CANDIDATES.put((String) r[0], ids); }
    }
    private static final Map<String, Integer> RESOLVED = new HashMap<>();

    /** The first candidate id of {@code name} with an Attack option in the 950 cache. */
    static synchronized int form(String name) {
        Integer cached = RESOLVED.get(name);
        if (cached != null) return cached;
        int chosen = -1;
        for (int id : CANDIDATES.getOrDefault(name, new int[0])) {
            try {
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                boolean attack = false; if (d != null && d.menuOptions != null) for (String o : d.menuOptions) attack |= "Attack".equalsIgnoreCase(o);
                if (attack && name.equalsIgnoreCase(d.getName())) { chosen = id; break; }
            } catch (RuntimeException ignored) { }
        }
        RESOLVED.put(name, chosen);
        return chosen;
    }

    static final class Run { int tier; boolean reward; int wave, cleared; long endsAt = -1; boolean started; final List<NPC> monsters = new ArrayList<>(); boolean pending; }
    final Map<String, Run> runs = new HashMap<>();
    long tick;
    Native950BossRandom random;

    Native950DndRushOfBlood() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndRushOfBlood live() { return Native950BSysDistractions.activity(Native950DndRushOfBlood.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(MORVRAN, "Morvran"); Native950Dnd.requireItem(BOOK, "Reward book"); Native950Dnd.requireItem(LAMP, "Slayer XP lamp");
        Native950Dnd.requireObject(CAGE_IN, "Cage"); Native950Dnd.requireObject(BARRIER, "Energy barrier"); Native950Dnd.requireObject(CHEST, "Chest");
        for (String name : CANDIDATES.keySet()) if (form(name) < 0) throw new IllegalStateException("Rush of Blood: no attackable form of " + name);
    }

    public int[] npcIds() {
        List<Integer> ids = new ArrayList<>(); ids.add(MORVRAN);
        for (int[] c : CANDIDATES.values()) for (int id : c) if (!ids.contains(id)) ids.add(id);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public int[] objectIds() { return new int[]{CAGE_IN, CAGE_OUT, BARRIER, CHEST}; }
    public int[] itemIds() { return new int[]{BOOK, LAMP}; }

    static boolean inArena(WorldTile t) { return t.getPlane() == 1 && t.getX() >= 2200 && t.getX() <= 2222 && t.getY() >= 9689 && t.getY() <= 9704; }
    static boolean inDungeon(WorldTile t) { return t.getPlane() == 1 && t.getX() >= 2196 && t.getX() <= 2226 && t.getY() >= 9684 && t.getY() <= 9716; }

    static String[] list(int tier, int wave) {
        switch (tier) {
            case 0: return wave <= 10 ? LIST_A : LIST_B;
            case 1: return wave <= 5 ? LIST_A : wave <= 10 ? LIST_B : LIST_C;
            case 2: return wave <= 5 ? LIST_B : wave <= 10 ? LIST_C : LIST_D;
            default: return LIST_D;
        }
    }

    // ------------------------------------------------------------------ Morvran, the cages, the barrier

    public boolean acceptsObject(Player p, WorldObject o, int option) { int id = o == null ? -1 : o.getId(); return id == CAGE_IN || id == CAGE_OUT || id == BARRIER || id == CHEST; }

    public void useObject(Player p, WorldObject o, int option) {
        switch (o.getId()) {
            case CAGE_IN: p.getActionManager().forceStop(); p.setNextWorldTile(new WorldTile(ENTRANCE)); return;
            case CAGE_OUT: abandon(p); p.setNextWorldTile(new WorldTile(OUTSIDE)); return;
            case BARRIER: begin(p); return;
            default: chest(p);
        }
    }

    public boolean handlesNpc(Player p, NPC n, int option) { return n != null && n.getId() == MORVRAN && Native950Dnd.isOption(n, option, "Talk to"); }

    public void interactNpc(Player p, NPC n, int option) {
        if (runs.containsKey(p.getUsername())) { Native950Dnd.talk(p, n, steps(say(MORVRAN, "Your challenge is set. Pass the barrier when you are ready."))); return; }
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (int t = 0; t < 4; t++) {
            final int tier = t;
            labels.add(TIERS[t] + " (Slayer " + TIER_SLAYER[t] + ")");
            branches.add(steps(menu(TIERS[t] + " challenge", labels("Reward run.", "Trial run."), steps(perform(() -> setUp(p, tier, true))), steps(perform(() -> setUp(p, tier, false))))));
        }
        Native950Dnd.talk(p, n, steps(say(MORVRAN, "So you want to test yourself in my arena? Choose your challenge."), Native950Dnd.menuOf("Choose a challenge", labels, branches)));
    }

    boolean setUp(Player p, int tier, boolean reward) {
        if (p.getSkills().getLevelForXp(Skills.SLAYER) < TIER_SLAYER[tier]) { p.sendMessage("You need a Slayer level of " + TIER_SLAYER[tier] + " for the " + TIERS[tier] + " challenge."); return false; }
        if (reward && !Native950Dnd.available(p, DND, Native950Dnd.Period.WEEKLY, 1)) { p.sendMessage("You have already done a reward run this week. You may do a trial run."); return false; }
        Run r = new Run(); r.tier = tier; r.reward = reward;
        runs.put(p.getUsername(), r);
        p.sendMessage("Pass the energy barrier to begin the " + TIERS[tier] + (reward ? " reward" : " trial") + " run.");
        return true;
    }

    boolean begin(Player p) {
        Run r = runs.get(p.getUsername());
        if (r == null) { p.sendMessage("Speak to Morvran first."); return false; }
        if (r.started) { p.setNextWorldTile(new WorldTile(ARENA)); return true; }
        r.started = true; r.endsAt = tick + RUN_TICKS; r.wave = 0;
        if (r.reward) Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        p.getActionManager().forceStop(); p.setNextWorldTile(new WorldTile(ARENA));
        nextWave(p, r);
        return true;
    }

    // ------------------------------------------------------------------ waves

    public void worldTick() {
        tick++;
        for (Map.Entry<String, Run> e : new ArrayList<>(runs.entrySet())) {
            Run r = e.getValue();
            if (!r.started || r.pending) continue;
            Player p = Native950DndEvilTree.online(e.getKey());
            if (p == null) { finish(null, e.getKey(), r); continue; }
            r.monsters.removeIf(n -> n.hasFinished() || n.isDead());
            if (tick >= r.endsAt) { p.sendMessage("Time is up! " + r.cleared + " waves cleared."); finish(p, e.getKey(), r); continue; }
            if (r.monsters.isEmpty()) { r.cleared++; nextWave(p, r); }
        }
    }

    void nextWave(Player p, Run r) {
        r.wave++;
        String[] l = list(r.tier, r.wave);
        String group = l[random().between(0, l.length - 1)];
        for (String part : group.split(";")) {
            String[] cn = part.trim().split(" ", 2);
            int count = Integer.parseInt(cn[0]); int id = form(cn[1]);
            if (id < 0) continue;
            for (int i = 0; i < count; i++) {
                WorldTile t = Native950DndEvilTree.freeNear(new WorldTile(random().between(2203, 2219), random().between(9690, 9702), 1), 3);
                if (t == null) continue;
                NPC n = Native950Dnd.spawnNpc(id, t, 0);
                r.monsters.add(n);
                try { Native950World.getInstance().nativeCombat().provoke(p, n); } catch (RuntimeException | LinkageError headless) { }
            }
        }
        p.sendMessage("Wave " + r.wave + ": " + group.replace(";", ", ") + ".");
    }

    public void onNpcDeath(Player credited, NPC n) {
        if (credited == null) return;
        Run r = runs.get(credited.getUsername());
        if (r == null || !r.monsters.contains(n)) return;
        if (r.reward) credited.getSkills().addXp(Skills.SLAYER, Math.max(1, n.getMaxHitpoints()) / 10.0);
    }

    /** The run ends: monsters leave, the chest holds the rewards (reward runs). */
    void finish(Player p, String name, Run r) {
        for (NPC n : r.monsters) Native950Dnd.despawnNpc(n);
        r.monsters.clear();
        r.pending = true;
        if (p == null) { runs.remove(name); return; }
        if (r.reward) { Native950Dnd.put(p, "rob.bookTier", r.tier + 1); Native950Dnd.put(p, "rob.bookWaves", Math.min(20, r.cleared)); }
        if (r.cleared >= 20 && Native950Dnd.get(p, "rob.lamp") == 0) Native950Dnd.put(p, "rob.lamp", 1);
        long best = Native950Dnd.get(p, "rob.best" + r.tier);
        if (r.cleared > best) Native950Dnd.put(p, "rob.best" + r.tier, r.cleared);
        p.getActionManager().forceStop();
        if (inArena(p)) p.setNextWorldTile(new WorldTile(ENTRANCE));
        p.sendMessage("Search the chest for your rewards.");
    }

    void chest(Player p) {
        Run r = runs.get(p.getUsername());
        if (r != null && !r.pending) { p.sendMessage("The chest won't open until your time is up."); return; }
        runs.remove(p.getUsername());
        boolean any = false;
        if (Native950Dnd.get(p, "rob.bookTier") != 0 && Native950Dnd.carried(p, BOOK) == 0) { Native950Dnd.give(p, BOOK, 1); any = true; }
        if (Native950Dnd.get(p, "rob.lamp") == 1) { Native950Dnd.give(p, LAMP, 1); Native950Dnd.put(p, "rob.lamp", 2); any = true; }
        if (!any) p.sendMessage("The chest is empty.");
    }

    void abandon(Player p) { Run r = runs.get(p.getUsername()); if (r != null && r.started && !r.pending) finish(p, p.getUsername(), r); }

    public void onPlayerDeath(Player p) { Run r = runs.get(p.getUsername()); if (r != null && r.started && !r.pending) finish(p, p.getUsername(), r); }
    public void onLogout(Player p) { abandon(p); if (inDungeon(p)) p.setLocation(new WorldTile(OUTSIDE)); }
    public String safeDeath(Player p) { return inArena(p) ? "Rush of Blood is a safe activity: you keep your items." : null; }
    public WorldTile respawnTile(Player p) { return inArena(p) ? new WorldTile(ENTRANCE) : null; }
    public String attackRefusal(Player p, NPC n) {
        for (Map.Entry<String, Run> e : runs.entrySet()) if (e.getValue().monsters.contains(n)) return e.getKey().equals(p.getUsername()) ? null : "Those monsters are someone else's challenge.";
        return null;
    }
    public void worldCleared() { runs.clear(); }

    // ------------------------------------------------------------------ the reward book

    /** Book XP: the tier's level-99 20-wave anchor x waves/20 x (L^2 - 2L + 100) / 9,703. */
    static double bookXp(int tier, int waves, int level) { return BOOK_AT_99[tier] * Math.min(20, waves) / 20.0 * (level * level - 2.0 * level + 100) / 9703.0; }

    public boolean handlesItem(Player p, int id, String option) { return id == BOOK && "Read".equalsIgnoreCase(option) || id == LAMP && "Rub".equalsIgnoreCase(option); }
    public void useInventory(Player p, int slot, int id, String option) {
        if (id == LAMP) { if (Native950Dnd.take(p, LAMP, 1)) { p.getSkills().addNative950RewardXp(Skills.SLAYER, 50_000); p.sendMessage("You rub the lamp and gain 50,000 Slayer experience."); } return; }
        Native950DndSkillChoice.open(p, slot, id, "Choose a skill for the reward book.", Native950Dnd.SKILLS, skill -> readBook(p, skill)); // pass 2: retail skill screen
    }
    static boolean readBook(Player p, int skill) {
        int tier = (int) Native950Dnd.get(p, "rob.bookTier") - 1;
        if (tier < 0 || !Native950Dnd.take(p, BOOK, 1)) return false;
        double xp = bookXp(tier, (int) Native950Dnd.get(p, "rob.bookWaves"), p.getSkills().getLevelForXp(skill));
        p.getSkills().addNative950RewardXp(skill, xp);
        Native950Dnd.put(p, "rob.bookTier", 0); Native950Dnd.put(p, "rob.bookWaves", 0);
        p.sendMessage(String.format(java.util.Locale.ROOT, "You read the book and gain %.1f %s experience.", xp, Skills.SKILL_NAME[skill]));
        return true;
    }

    public String describe(Player p) { Run r = p == null ? null : runs.get(p.getUsername()); return r == null ? "Rush of Blood: idle" : "Rush of Blood: " + TIERS[r.tier] + " wave " + r.wave; }
}
