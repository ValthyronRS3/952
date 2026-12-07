package com.rs.game.player.client;

import com.rs.game.Animation;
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
 * Big Chinchompa (RS3 wiki "Big Chinchompa", "Nest (Big Chinchompa)", "Nyriki Tapio", "Mieliki Tapio",
 * "Reward Shop (Big Chinchompa)", "Hunter XP lamp (Big Chinchompa)", fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>At half past every hour Nyriki opens a chinchompa cave at one of the eleven wiki Hunter areas; a game lasts 20
 *       minutes or until the plutonial chinchompa falls asleep. A player may join two games a day (daily reset).</li>
 *   <li>The 950 cavern (nest 74534 at 1366,5974, sixteen branch multilocs 74540-74555 on varp 1570, rope ladder, moth
 *       jars, protea flowers) is on the map. Soporith moths fly around it ("Catch", Hunter level per colour) and a
 *       branch shakes for each player (varbits 4884-4899) - catching it gives the best moth the player can catch.</li>
 *   <li>The moth jar holds 15. "Empty-jar" at the nest: each moth gives its Hunter XP and competence points (wiki moth
 *       table); points are capped at 1,500 per game and 20,000 held; the chinchompa's drowsiness rises with the points.
 *       Moths still in a jar when the game ends are paid out.</li>
 *   <li>Nyriki/Mieliki "Rewards": protea flower 1, noted swamp toad 12, noted flax 2, swamp tar 4, Hunter XP lamp 1,000
 *       (5,000 Hunter XP when rubbed).</li>
 * </ul>
 * APPROXIMATIONS: the drowsiness bar fills at 4,000 points (unpublished); moths are shared rather than instanced; a
 * flying moth is caught 65% of the time; the protea flower's auto-catch and the private hunting grounds (quota tickets)
 * are not built; the game runs on the player's own world, not a dedicated one.
 */
public final class Native950DndBigChinchompa implements Native950BossModule {
    static final String KEY = "dnd:big-chinchompa", DND = "bigchin";
    static final int ENTRANCE = 74618, NEST = 74534, LADDER = 74531, JARS = 74532, PROTEA = 74533, MOTH_JAR = 24949, PROTEA_ITEM = 24948;
    static final int NYRIKI = 15751, NYRIKI_STATIC = 15750, MIELIKI = 15752, CHINCHOMPA = 15753, HUNTER_LAMP = 47324;
    static final int FIRST_MOTH = 15755, JAR_SIZE = 15, GAME_POINT_CAP = 1500, HELD_CAP = 20000, SLEEP = 4000, GAME_TICKS = 2000;
    /** Moth colour: Hunter level, XP, points (index = NPC id - 15755). */
    static final int[] MOTH_LEVEL = {1, 13, 26, 39, 52, 65, 78, 91};
    static final double[] MOTH_XP = {15, 50, 150, 250, 300, 320, 400, 450};
    static final int[] MOTH_POINTS = {1, 2, 5, 8, 12, 15, 18, 21};
    static final int BRANCH_VARBIT = 4884;
    static final int[][] BRANCHES = {{74540, 1370, 5978}, {74541, 1365, 5964}, {74542, 1358, 5966}, {74543, 1356, 5972}, {74544, 1355, 5979}, {74545, 1357, 5987},
            {74546, 1354, 5993}, {74547, 1365, 5993}, {74548, 1372, 5997}, {74549, 1378, 5996}, {74550, 1385, 5995}, {74551, 1385, 5985}, {74552, 1388, 5978},
            {74553, 1387, 5972}, {74554, 1386, 5966}, {74555, 1378, 5963}};
    static final WorldTile ARRIVAL = new WorldTile(1372, 5968, 0);
    static final int[][] CAVES = {{2556, 2930}, {2498, 2937}, {2449, 3221}, {2402, 3364}, {2332, 3630}, {2299, 3150}, {2716, 3784}, {3543, 3434}, {3412, 3087}, {2955, 2923}, {2775, 3006}};
    static final String[] CAVE_NAMES = {"the jungle north of Oo'glog", "the jungle south-west of the Feldip Hills", "the lava area north of the Observatory",
            "the woodlands south of the Gnome Stronghold", "the grassy area south of the Piscatoris Fishing Colony", "the magic trees south-west of Lletya",
            "the icy Hunter area north-east of Rellekka", "the Morytanian swamp south-east of Canifis", "the desert east of the Dominion Tower",
            "the jadinko habitat south-east of Shilo Village", "the sandy area west of Shilo Village"};

    /** One player's part in the current game. */
    static final class Share { final List<Integer> jar = new ArrayList<>(); int points; long game; }

    boolean active; long tick, endsAt, lastHour = -1, gameId; int drowsiness, cave = -1;
    WorldObject entrance; NPC nyriki, chinchompa;
    final List<NPC> moths = new ArrayList<>();
    final Map<String, Share> shares = new HashMap<>();
    final Map<String, Integer> shaking = new HashMap<>();
    Native950BossRandom random;
    boolean schedule = true;

    Native950DndBigChinchompa() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndBigChinchompa live() { return Native950BSysDistractions.activity(Native950DndBigChinchompa.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireObject(ENTRANCE, "Chinchompa cave"); Native950Dnd.requireObject(NEST, "Nest"); Native950Dnd.requireObject(JARS, "Moth jars");
        Native950Dnd.requireNpc(NYRIKI, "Nyriki Tapio"); Native950Dnd.requireNpc(MIELIKI, "Mieliki Tapio"); Native950Dnd.requireNpc(CHINCHOMPA, "Plutonial chinchompa");
        Native950Dnd.requireNpc(FIRST_MOTH, "Red soporith moth"); Native950Dnd.requireNpc(FIRST_MOTH + 7, "Black soporith moth");
        Native950Dnd.requireItem(MOTH_JAR, "Moth jar"); Native950Dnd.requireItem(PROTEA_ITEM, "Protea flower"); Native950Dnd.requireItem(HUNTER_LAMP, "Hunter XP lamp");
        for (int[] b : BRANCHES) Native950Dnd.requireObject(b[0] == 74540 ? 74561 : 74557, "Shaking branch");
    }

    public int[] npcIds() { return new int[]{NYRIKI, NYRIKI_STATIC, MIELIKI, 15755, 15756, 15757, 15758, 15759, 15760, 15761, 15762}; }
    public int[] objectIds() {
        int[] ids = new int[6 + BRANCHES.length]; ids[0] = ENTRANCE; ids[1] = NEST; ids[2] = LADDER; ids[3] = JARS; ids[4] = PROTEA; ids[5] = 74620;
        for (int i = 0; i < BRANCHES.length; i++) ids[6 + i] = BRANCHES[i][0];
        return ids;
    }
    public int[] itemIds() { return new int[]{MOTH_JAR, HUNTER_LAMP}; }

    // ------------------------------------------------------------------ the schedule

    public void worldTick() {
        tick++;
        long now = Native950Dnd.now();
        long hour = now / 3_600_000L; int minute = (int) ((now / 60_000L) % 60);
        if (schedule && !active && minute >= 30 && minute < 50 && hour != lastHour) {
            lastHour = hour; start(random().between(0, CAVES.length - 1));
            // Loading/restarting during the window must not extend the hunt past hh:50.
            endsAt = tick + (hour * 3_600_000L + 3_000_000L - now + 599L) / 600L;
        }
        if (!active) return;
        if (tick >= endsAt || drowsiness >= SLEEP) { end(); return; }
        if (tick % 15 == 0) for (Player p : inCave()) shake(p);
        for (int i = 0; i < moths.size(); i++) if (moths.get(i).hasFinished()) moths.set(i, spawnMoth());
    }

    List<Player> inCave() {
        List<Player> out = new ArrayList<>();
        for (Player p : World.getPlayers()) if (p != null && p.isNative950() && !p.hasFinished() && inCavern(p)) out.add(p);
        return out;
    }
    static boolean inCavern(WorldTile t) { return t.getPlane() == 0 && t.getX() >= 1350 && t.getX() <= 1393 && t.getY() >= 5958 && t.getY() <= 6001; }

    /** Opens a game at cave {@code index}. */
    void start(int index) {
        end();
        active = true; gameId++; cave = index; endsAt = tick + GAME_TICKS; drowsiness = 0; shares.clear(); shaking.clear();
        WorldTile at = new WorldTile(CAVES[index][0], CAVES[index][1], 0);
        try { World.getRegion(at.getRegionId(), true); } catch (RuntimeException ignored) { }
        WorldTile free = Native950DndEvilTree.freeNear(at, 3);
        if (free != null) {
            entrance = new WorldObject(ENTRANCE, 10, 0, free.getX(), free.getY(), 0);
            World.spawnObject(entrance);
            WorldTile by = Native950DndEvilTree.freeNear(free.transform(1, 1, 0), 3);
            if (by != null) nyriki = Native950Dnd.spawnNpc(NYRIKI, by, 0);
        }
        World.getRegion(ARRIVAL.getRegionId(), true);
        chinchompa = Native950Dnd.spawnNpc(CHINCHOMPA, new WorldTile(1370, 5978, 0), 0);
        for (int i = 0; i < 20; i++) moths.add(spawnMoth());
        for (Player p : World.getPlayers()) if (p != null && p.isNative950() && !p.hasFinished() && p.getSkills().getLevelForXp(Skills.HUNTER) >= 1)
            if (p.withinDistance(at, 32)) p.sendMessage("You hear a disturbance from below.");
    }

    NPC spawnMoth() {
        Native950BossRandom r = random();
        for (int attempt = 0; attempt < 20; attempt++) {
            int x = r.between(1354, 1389), y = r.between(5962, 5997);
            if (x >= 1365 && x <= 1378 && y >= 5973 && y <= 5986) continue; // the nest
            if (!World.isFloorFree(0, x, y)) continue;
            return Native950Dnd.spawnNpc(FIRST_MOTH + r.between(0, 7), new WorldTile(x, y, 0), 4);
        }
        return Native950Dnd.spawnNpc(FIRST_MOTH, ARRIVAL.transform(2, 2, 0), 4);
    }

    /** Time up or the chinchompa sleeps: jars are paid out and everyone climbs out. */
    void end() {
        if (!active) return;
        active = false;
        for (Player p : inCave()) {
            empty(p, true);
            publishBranch(p, -1);
            p.sendMessage(drowsiness >= SLEEP ? "The plutonial chinchompa falls fast asleep!" : "Nyriki calls time on the hunt.");
            p.getActionManager().forceStop();
            p.setNextWorldTile(exitTile());
        }
        if (entrance != null) World.removeObject(entrance);
        entrance = null;
        Native950Dnd.despawnNpc(nyriki); nyriki = null;
        Native950Dnd.despawnNpc(chinchompa); chinchompa = null;
        for (NPC m : moths) Native950Dnd.despawnNpc(m);
        moths.clear();
    }

    WorldTile exitTile() {
        if (cave < 0) return new WorldTile(2484, 3394, 1);
        WorldTile t = Native950DndEvilTree.freeNear(new WorldTile(CAVES[cave][0], CAVES[cave][1] - 2, 0), 3);
        return t != null ? t : new WorldTile(CAVES[cave][0], CAVES[cave][1], 0);
    }

    public void worldCleared() { end(); shares.clear(); shaking.clear(); tick = endsAt = 0; lastHour = -1; cave = -1; }

    // ------------------------------------------------------------------ per player

    Share share(Player p) {
        Share s = shares.computeIfAbsent(p.getUsername(), k -> new Share());
        s.game = gameId; return s;
    }

    static int bestMoth(Player p) {
        int level = p.getSkills().getLevel(Skills.HUNTER), best = 0;
        for (int i = 0; i < MOTH_LEVEL.length; i++) if (level >= MOTH_LEVEL[i]) best = i;
        return best;
    }

    void shake(Player p) {
        if (shaking.containsKey(p.getUsername())) return;
        int b = random().between(0, BRANCHES.length - 1);
        shaking.put(p.getUsername(), b);
        publishBranch(p, b);
    }

    void publishBranch(Player p, int branch) {
        try { for (int i = 0; i < BRANCHES.length; i++) p.getVarsManager().setVarBit(BRANCH_VARBIT + i, i == branch ? 1 : 0); p.getVarsManager().forceSendVarBit(BRANCH_VARBIT, branch == 0 ? 1 : 0); }
        catch (RuntimeException unbound) { System.out.println("[dnd] branch varbit not sent: " + unbound); }
    }

    boolean enter(Player p) {
        if (!active) { p.sendMessage("The cave entrance has collapsed."); return false; }
        Share s = shares.get(p.getUsername());
        if (s == null || s.game != gameId) {
            if (!Native950Dnd.available(p, DND, Native950Dnd.Period.DAILY, 2)) { p.sendMessage("You have already joined two Big Chinchompa games today."); return false; }
            Native950Dnd.use(p, DND, Native950Dnd.Period.DAILY);
            share(p);
        }
        if (Native950Dnd.carried(p, MOTH_JAR) == 0) Native950Dnd.give(p, MOTH_JAR, 1);
        p.getActionManager().forceStop(); p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(ARRIVAL));
        p.sendMessage("You climb down into the plutonial chinchompa's lair. Catch soporith moths and empty your jar into the nest.");
        return true;
    }

    boolean catchMoth(Player p, int tier) {
        if (Native950Dnd.carried(p, MOTH_JAR) == 0) { p.sendMessage("You need a moth jar to keep moths in."); return false; }
        Share s = share(p);
        if (s.jar.size() >= JAR_SIZE) { p.sendMessage("Your moth jar is full. Empty it into the nest."); return false; }
        s.jar.add(tier);
        p.setNextAnimation(new Animation(5209));
        p.sendMessage("You catch a " + mothName(tier) + ". (" + s.jar.size() + "/" + JAR_SIZE + ")", true);
        return true;
    }

    static String mothName(int tier) { return new String[]{"red", "orange", "yellow", "green", "blue", "purple", "grey", "black"}[tier] + " soporith moth"; }

    /** Pays out the jar: XP per moth, points (capped per game and held), drowsiness. */
    int empty(Player p, boolean atEnd) {
        Share s = shares.get(p.getUsername());
        if (s == null || s.jar.isEmpty()) { if (!atEnd) p.sendMessage("Your moth jar is empty."); return 0; }
        double xp = 0; int points = 0;
        for (int tier : s.jar) { xp += MOTH_XP[tier]; points += MOTH_POINTS[tier]; }
        int n = s.jar.size();
        s.jar.clear();
        int allowed = Math.max(0, Math.min(points, GAME_POINT_CAP - s.points));
        s.points += allowed;
        long held = Native950Dnd.get(p, "bigchin.points");
        int kept = (int) Math.max(0, Math.min(allowed, HELD_CAP - held));
        Native950Dnd.put(p, "bigchin.points", held + kept);
        drowsiness += points;
        xp *= 1.0 + Native950HunterBoosts.experiencePercent(p) / 100.0;
        Native950Dnd.xp(p, Skills.HUNTER, xp);
        p.sendMessage("You empty " + n + " moth" + (n == 1 ? "" : "s") + " into the nest and earn " + kept + " competence points. The chinchompa grows drowsier (" + Math.min(100, drowsiness * 100 / SLEEP) + "%).");
        return kept;
    }

    // ------------------------------------------------------------------ routing

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null) return false;
        int id = o.getId();
        if ((id == ENTRANCE || id == 74620) && entrance != null && entrance.matches(o)) return true;
        if (!inCavern(o)) return false;
        if (id == NEST || id == LADDER || id == JARS || id == PROTEA) return true;
        for (int[] b : BRANCHES) if (b[0] == id) return true;
        return false;
    }

    public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null || !inCavern(o)) return false;
        for (int[] b : BRANCHES) if (b[0] == o.getId()) return true;
        return false;
    }

    public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == ENTRANCE || id == 74620) { enter(p); return; }
        if (id == NEST) { empty(p, false); return; }
        if (id == LADDER) { empty(p, true); p.setNextWorldTile(exitTile()); return; }
        if (id == JARS) { if (Native950Dnd.carried(p, MOTH_JAR) == 0) Native950Dnd.give(p, MOTH_JAR, 1); else p.sendMessage("You already have a moth jar."); return; }
        if (id == PROTEA) { Native950Dnd.give(p, PROTEA_ITEM, 1); return; }
        for (int i = 0; i < BRANCHES.length; i++) if (BRANCHES[i][0] == id) {
            Integer shake = shaking.get(p.getUsername());
            if (!active || shake == null || shake != i) { p.sendMessage("Nothing is hatching from this branch."); return; }
            int tier = bestMoth(p);
            if (tier > 0 && random().chance(0.5D)) tier--;
            if (catchMoth(p, tier)) { shaking.remove(p.getUsername()); publishBranch(p, -1); }
            return;
        }
    }

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        int id = n.getId();
        if (id >= FIRST_MOTH && id <= FIRST_MOTH + 7) return moths.contains(n) && Native950Dnd.isOption(n, option, "Catch");
        if (id == NYRIKI || id == NYRIKI_STATIC || id == MIELIKI) return Native950Dnd.isOption(n, option, "Talk to") || Native950Dnd.isOption(n, option, "Rewards") || Native950Dnd.isOption(n, option, "Teleport");
        return false;
    }

    public void interactNpc(Player p, NPC n, int option) {
        int id = n.getId();
        if (id >= FIRST_MOTH && id <= FIRST_MOTH + 7) {
            int tier = id - FIRST_MOTH;
            if (p.getSkills().getLevel(Skills.HUNTER) < MOTH_LEVEL[tier]) { p.sendMessage("You need a Hunter level of " + MOTH_LEVEL[tier] + " to catch a " + mothName(tier) + "."); return; }
            if (!random().chance(0.65D)) { p.sendMessage("The moth flutters out of your reach.", true); return; }
            if (catchMoth(p, tier)) { moths.remove(n); Native950Dnd.despawnNpc(n); moths.add(spawnMoth()); }
            return;
        }
        if (Native950Dnd.isOption(n, option, "Rewards")) { Native950Dnd.talk(p, n, steps(shop(p, id))); return; }
        if (Native950Dnd.isOption(n, option, "Teleport")) { if (active) enter(p); else p.sendMessage("There is no game running."); return; }
        String when = active ? "A game is running now, " + (cave >= 0 ? "in " + CAVE_NAMES[cave] : "") + "." : "The next game starts at half past the hour.";
        Native950Dnd.talk(p, n, steps(say(id, "We're studying the plutonial chinchompas! Catch soporith moths in their lair and feed them to the chinchompa to put it to sleep. " + when),
                menu("Select an option", labels("Rewards", "Take me to the cave.", "Goodbye."),
                        steps(shop(p, id)),
                        steps(perform(() -> { if (active) enter(p); else p.sendMessage("There is no game running."); })),
                        steps())));
    }

    /** Reward Shop (Big Chinchompa) "Other": {name, item, points, amount}. Tickets are left out (no private hunting grounds). */
    static final Object[][] STOCK = {{"Protea flower", PROTEA_ITEM, 1, 1}, {"Swamp toad (noted)", 2151, 12, 1}, {"Flax (noted)", 1780, 2, 1}, {"Swamp tar", 1939, 4, 1}, {"Hunter XP lamp", HUNTER_LAMP, 1000, 1}};

    Step shop(Player p, int npc) {
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (Object[] row : STOCK) { labels.add(row[0] + " (" + row[2] + ")"); branches.add(steps(perform(() -> buy(p, (Integer) row[1], (Integer) row[2])))); }
        return Native950Dnd.menuOf("Competence points: " + Native950Dnd.get(p, "bigchin.points"), labels, branches);
    }

    static boolean buy(Player p, int item, int cost) {
        long pts = Native950Dnd.get(p, "bigchin.points");
        if (pts < cost) { p.sendMessage("You need " + cost + " competence points for that."); return false; }
        if (!Native950Skilling.hasSpace(p, item, 1)) { p.sendMessage("You don't have enough inventory space."); return false; }
        Native950Dnd.put(p, "bigchin.points", pts - cost);
        Native950Skilling.giveItem(p, item, 1);
        return true;
    }

    public boolean handlesItem(Player p, int id, String option) { return (id == MOTH_JAR && "Check".equalsIgnoreCase(option)) || (id == HUNTER_LAMP && "Rub".equalsIgnoreCase(option)); }

    public void useInventory(Player p, int slot, int id, String option) {
        if (id == HUNTER_LAMP) {
            if (!Native950Dnd.take(p, HUNTER_LAMP, 1)) return;
            p.getSkills().addNative950RewardXp(Skills.HUNTER, 5000);
            p.sendMessage("You receive 5,000 Hunter XP from the lamp.");
            return;
        }
        Share s = shares.get(p.getUsername());
        p.sendMessage("Your moth jar holds " + (s == null ? 0 : s.jar.size()) + " moth" + (s != null && s.jar.size() == 1 ? "" : "s") + ". You have " + Native950Dnd.get(p, "bigchin.points") + " competence points.");
    }

    public void onLogout(Player p) { if (inCavern(p)) p.setLocation(exitTile()); }

    public String describe(Player p) { return "Big Chinchompa: " + (active ? "game in " + CAVE_NAMES[cave] + ", drowsiness " + drowsiness : "idle"); }
}
