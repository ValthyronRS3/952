package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;

/**
 * SKILLS15 agility acceptance (4 Oct 2026). Real encrypted object clicks through Native950Interactions, real ticks including the
 * native scheduler (so the native force-movement arrivals happen the live way), decrypted server frames and the player's own
 * update masks. Only master APIs and literal wiki values are used, so the same program compiles against master and FAILS there.
 * <ul>
 * <li>published obstacle success charts (Barbarian log balance 180/260, Wilderness ridge 60/250) instead of the 75% ramp;</li>
 * <li>failure consequences: the Wilderness ropeswing drops into the pit, the Barbarian ropeswing into the spike pit, the
 *     Wilderness stepping stones fail only on the third stone; transcript chat lines;</li>
 * <li>presentation: the rope swing is an exact move (FORCE_MOVEMENT mask) with sequence 751 and loc animation 497 (LOC_ANIM),
 *     every Wilderness stone an exact hop with 741;</li>
 * <li>gates: the Werewolf trapdoor needs a worn ring of charos; Troll Stronghold rows enforced (native quest);</li>
 * <li>Dojo Mojo rolls on an ordinary course lap; the collector's insignia boosts each Anachronia section bonus; the Burthorpe
 *     lap transcript line.</li>
 * </ul>
 */
public final class Native950AgilitySkills15Acceptance {

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0])); Native950Agility.verifyCacheBindings();
        Native950World.getInstance().execute(() -> {
            try (Native950QuestTestFixture f = new Native950QuestTestFixture("agility15", new WorldTile(2552, 3561, 0))) {
                new Native950AgilitySkills15Acceptance(f).check();
            }
            return null;
        }).get(900, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: SKILLS15 agility (" + checks + " checks)");
        System.exit(0);
    }

    static int checks;
    static void require(boolean ok, String what) { if (!ok) throw new AssertionError(what); checks++; }

    final Native950QuestTestFixture f; final Player p;
    Native950AgilitySkills15Acceptance(Native950QuestTestFixture f) { this.f = f; this.p = f.player; }

    void check() throws Exception {
        charts();
        falls();
        presentation();
        gates();
        pet();
        insignia();
        burthorpe();
        hefin();
        shortcuts();
        incense();
    }

    // ---- engine ----------------------------------------------------------------------------------------------------
    int tick;
    /** tick -> first sequence id of the player's ANIMATION mask; ticks whose mask carried FORCE_MOVEMENT. */
    final Map<Integer, Integer> sequences = new HashMap<>(); final Set<Integer> forced = new HashSet<>();

    /** One world tick in Native950World order: the native scheduler first (force-movement arrivals), then input and the player. */
    void tick() {
        CoresManager.getNative950Scheduler().tick();
        f.input.beginTick(); p.processEntity(); p.processEntityUpdate(); f.input.afterMovement();
        capture();
        WorldTasksManager.processTasks();
        f.channel.write(Native950Packets.tickEnd()); f.drain(); p.resetMasks(); tick++;
    }
    void ticks(int n) { for (int i = 0; i < n; i++) tick(); }
    void capture() {
        Native950PlayerMasks.Builder b = Native950EntityMasks.playerMasks(p);
        if (b == null) return;
        Native950PlayerMasks.Update u = b.build();
        if ((u.maskBits() & Native950PlayerMasks.FORCE_MOVEMENT) != 0) forced.add(tick);
        if ((u.maskBits() & Native950PlayerMasks.ANIMATION) != 0) sequences.put(tick, firstSequence(u));
    }
    static int firstSequence(Native950PlayerMasks.Update u) {
        try {
            Field a = Native950PlayerMasks.Update.class.getDeclaredField("animation"); a.setAccessible(true);
            Object anim = a.get(u); Field s = anim.getClass().getDeclaredField("sequences"); s.setAccessible(true);
            return ((int[]) s.get(anim))[0];
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    /** LOC_ANIM frames since {@code mark}: {sequence, offsetX, offsetY}. */
    List<int[]> locAnims(int mark) {
        List<int[]> out = new ArrayList<>();
        for (int i = mark; i < f.frames.size(); i++) {
            Native950QuestTestFixture.Frame fr = f.frames.get(i);
            if (fr.kind != ServerPacket.LOC_ANIM) continue;
            byte[] b = fr.body;
            int seq = (u(b[1]) << 8) | u(b[2]) | (u(b[3]) << 24) | (u(b[4]) << 16);
            int off = (-b[6]) & 255;
            out.add(new int[] { seq, off >> 4, off & 15 });
        }
        return out;
    }
    static int u(byte b) { return b & 255; }

    void level(int lv) { f.level(Skills.AGILITY, lv); p.getSkills().set(Skills.AGILITY, lv); }
    void heal() { p.setHitpoints(p.getMaxHitpoints()); }
    void move(WorldTile t) { p.getActionManager().forceStop(); f.move(t.getX(), t.getY(), t.getPlane()); }

    WorldObject find(int id, int x, int y, int plane) {
        for (WorldObject o : World.getRegion(new WorldTile(x, y, plane).getRegionId(), true).getObjects().values())
            if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == plane) return o;
        WorldObject spawned = World.getObjectWithId(new WorldTile(x, y, plane), id); // a transformed loc (the opened trapdoor)
        if (spawned != null) return spawned;
        throw new AssertionError("Missing scenery " + id + " at " + x + "," + y + "," + plane);
    }
    Native950AgilityCourses.Obstacle row(int course, int id, int entryX, int entryY) {
        for (Native950AgilityCourses.Obstacle r : Native950AgilityCourses.OBSTACLES)
            if (r.course == course && r.id == id && r.entry.getX() == entryX && r.entry.getY() == entryY) return r;
        throw new AssertionError("No row " + course + "/" + id + " from " + entryX + "," + entryY);
    }
    static int optionOf(Native950AgilityCourses.Obstacle row, WorldObject o) {
        String[] options = row.shown(o).options;
        for (int i = 0; i < options.length; i++) if (row.option.equalsIgnoreCase(options[i])) return i + 1;
        return -1;
    }
    /** Click a row's option from its entry tile; ticks until the action ends; returns the Agility XP gained. */
    double click(Native950AgilityCourses.Obstacle row) {
        WorldObject o = find(row.id, row.x, row.y, row.plane);
        if (!row.entry.matches(p)) move(row.entry);
        double before = p.getSkills().getXp(Skills.AGILITY);
        f.objectClick(o, optionOf(row, o), row.child == -1 ? o.getId() : row.child);
        for (int t = 0; t < 4 && !p.getActionManager().hasSkillWorking(); t++) tick();
        for (int t = 0; t < 60 && p.getActionManager().hasSkillWorking(); t++) tick();
        tick();
        return p.getSkills().getXp(Skills.AGILITY) - before;
    }
    int messageMark() { return f.messages().size(); }
    boolean saidSince(int mark, String text) { List<String> m = f.messages(); for (int i = mark; i < m.size(); i++) if (m.get(i).equals(text)) return true; return false; }
    List<String> since(int mark) { List<String> m = f.messages(); return m.subList(Math.min(mark, m.size()), m.size()); }
    static void rolls(DoubleSupplier r) { Native950AgilityCourses.rolls = r; }

    /** Completes a quest in the native store the way the quest kit does (catalogue completion value). */
    static void completeQuest(Player p, int key) {
        int[] row = Native950QuestAcceptanceKit.finishedRow(key); // the quest kit's own finished row (module completedState)
        if (row == null) throw new AssertionError("No finished row for quest " + key);
        Native950QuestProgress.set(p, key, row[0], row[1]);
        if (Native950QuestRegistry.implemented(key) && Native950QuestRegistry.status(p, key) != 2) throw new AssertionError("Quest fixture " + key + " not complete");
    }

    // ---- checks ----------------------------------------------------------------------------------------------------

    /**
     * Log balance (Barbarian Outpost Agility Course) #Success chance low 180 / high 260: at level 35 the chance is
     * (floor(180*64/98)+floor(260*34/98))/255 = 207/255 = 0.812, so a 0.78 roll crosses (the old ramp's 75% failed it).
     * Gate (Wilderness Agility Course) "Crossing the ridge" 60/250 at 52: 158/255 = 0.620, so a 0.70 roll falls off the ridge
     * ("You lose your footing and fall into the wolf pit."), which the old unfailable gate never did.
     */
    void charts() {
        // Account XP rate (Skills) is measured once so wiki base XP stays comparable under any configured rate.
        double beforeRate = p.getSkills().getXp(Skills.AGILITY);
        p.getSkills().addXp(Skills.AGILITY, 100);
        double rate = (p.getSkills().getXp(Skills.AGILITY) - beforeRate) / 100.0;
        require(rate > 0, "Account experience rate must be positive");
        level(35); heal(); rolls(() -> 0.78);
        Native950AgilityCourses.Obstacle log = row(1, 43595, 2551, 3546);
        double xp = click(log);
        require(log.end.matches(p) && Math.abs(xp - 30 * rate) < 1e-6, "Barbarian log at 35 with a 0.78 roll crossed (chart 0.812) - at " + p + " xp " + xp);
        level(52); heal(); rolls(() -> 0.70);
        Native950AgilityCourses.Obstacle gate = row(2, 65365, 2998, 3915);
        int hp = p.getHitpoints(), mark = messageMark();
        xp = click(gate);
        require(gate.entry.matches(p) && xp == 0 && p.getHitpoints() < hp, "Wilderness ridge at 52 with a 0.70 roll fails (chart 0.620): at " + p + " hp " + p.getHitpoints() + "/" + hp);
        require(saidSince(mark, "You lose your footing and fall into the wolf pit."), "Ridge failure transcript line, got " + since(mark));
        // A failed open still swings the leaf; wait for the short restore before the successful retry.
        for (int t = 0; t < 8; t++) {
            try { if (Native950Mining.current(find(gate.id, gate.x, gate.y, gate.plane))) break; } catch (AssertionError missing) { }
            tick();
        }
        rolls(() -> 0.0); heal(); mark = messageMark();
        WorldObject closed = find(gate.id, gate.x, gate.y, gate.plane);
        if (!gate.entry.matches(p)) move(gate.entry);
        double before = p.getSkills().getXp(Skills.AGILITY);
        f.objectClick(closed, optionOf(gate, closed), closed.getId());
        for (int t = 0; t < 4 && !p.getActionManager().hasSkillWorking(); t++) tick();
        boolean sawOpen = false;
        for (int t = 0; t < 60 && p.getActionManager().hasSkillWorking(); t++) {
            tick();
            if (!Native950Mining.current(closed)) {
                WorldObject opened = World.getObjectWithId(new WorldTile(gate.x, gate.y + 1, gate.plane), gate.id);
                if (opened != null && opened.getRotation() == closed.getRotation() + 1) sawOpen = true;
            }
        }
        tick();
        xp = p.getSkills().getXp(Skills.AGILITY) - before;
        require(sawOpen, "Wilderness gate did not swing open for the ridge crossing");
        require(gate.end.matches(p) && Math.abs(xp - 15 * rate) < 1e-6, "Ridge crossed for 15 XP");
        require(saidSince(mark, "You go through the gate and try to edge over the ridge...") && saidSince(mark, "You skilfully balance across the ridge."),
                "Ridge transcript lines, got " + since(mark));
        for (int t = 0; t < 24; t++) {
            try { if (Native950Mining.current(find(gate.id, gate.x, gate.y, gate.plane))) break; } catch (AssertionError missing) { }
            tick();
        }
        require(Native950Mining.current(find(gate.id, gate.x, gate.y, gate.plane)), "Wilderness gate did not close behind the player");
        System.out.println("PASS charts: Barbarian log 180/260 and Wilderness ridge 60/250 published success charts");
    }

    /** Wilderness Agility Course: ropeswing failure drops into the pit; the stepping stones fail only on the third stone. */
    void falls() {
        level(52); heal();
        Native950AgilityCourses.Obstacle pipe = row(2, 65362, 3004, 3937);
        rolls(() -> 0.0); click(pipe);
        require(Native950AgilityCourses.stage(p, 2) == 0, "pipe opened the lap");
        Native950AgilityCourses.Obstacle rope = row(2, 64696, 3005, 3951);
        rolls(() -> 0.99); int hp = p.getHitpoints(), mark = messageMark();
        click(rope);
        require(p.matches(new WorldTile(3004, 10354, 0)), "Failed Wilderness ropeswing lands in the Wilderness Agility Course Pit, at " + p);
        require(p.getHitpoints() < hp && saidSince(mark, "You slip and fall to the pit below."), "Pit fall damage and transcript line " + since(mark));
        require(Native950AgilityCourses.stage(p, 2) == 0, "A pit fall keeps the lap position for the retry");
        rolls(() -> 0.0); heal(); move(rope.entry); mark = messageMark();
        click(rope);
        require(rope.end.matches(p) && saidSince(mark, "You skilfully swing across."), "Retried ropeswing transcript line " + since(mark));
        Native950AgilityCourses.Obstacle stones = row(2, 64699, 3002, 3960);
        rolls(() -> 0.99); heal(); hp = p.getHitpoints(); mark = messageMark();
        int start = tick; click(stones);
        require(stones.entry.matches(p) && p.getHitpoints() < hp, "Stones failure returns to the start of the stones with damage, at " + p);
        require(saidSince(mark, "You carefully start crossing the stepping stones...") && saidSince(mark, "... but you lose your footing and fall into the lava."),
                "Stones transcript lines (start, then the third-stone failure), got " + since(mark));
        int hops = 0; for (int t : sequences.keySet()) if (t >= start && sequences.get(t) == 741) hops++;
        require(hops == 3, "The stones failed on the third stone: " + hops + " jumps");
        require(Native950AgilityCourses.stage(p, 2) == 1, "The stones failure keeps the lap position");
        rolls(() -> 0.0); heal(); mark = messageMark(); start = tick;
        click(stones);
        require(stones.end.matches(p) && saidSince(mark, "... and reach the other side safely."), "Stones crossed with the success line " + since(mark));
        hops = 0; int hopForces = 0;
        for (int t : sequences.keySet()) if (t >= start && sequences.get(t) == 741) { hops++; if (forced.contains(t)) hopForces++; }
        require(hops == 6 && hopForces == 6, "Six stones, each an exact hop with 741: " + hops + " jumps, " + hopForces + " exact moves");
        Native950AgilityCourses.Obstacle barbRope = row(1, 43526, 2551, 3556);
        level(35); heal(); rolls(() -> 0.99); move(barbRope.entry);
        click(barbRope);
        require(p.matches(new WorldTile(2549, 9951, 0)), "Failed Barbarian ropeswing lands in the spike pit beside the ladder, at " + p);
        rolls(() -> 0.0);
        System.out.println("PASS falls: Wilderness pit, Barbarian spike pit, third-stone failure, transcript lines");
    }

    /** Barbarian ropeswing: exact move with 751 and the rope's own swing (LOC_ANIM 497), arriving through the native schedule. */
    void presentation() {
        level(35); heal(); rolls(() -> 0.0);
        Native950AgilityCourses.Obstacle rope = row(1, 43526, 2551, 3556);
        move(rope.entry);
        int frameMark = f.frames.size(), start = tick;
        WorldObject o = find(rope.id, rope.x, rope.y, rope.plane);
        f.objectClick(o, optionOf(rope, o), o.getId());
        int arrived = -1;
        for (int t = 0; t < 12; t++) { tick(); if (arrived < 0 && rope.end.matches(p)) arrived = tick; }
        boolean swing = false, exact = false;
        for (int t = start; t < tick; t++) { if (Integer.valueOf(751).equals(sequences.get(t))) swing = true; if (forced.contains(t)) exact = true; }
        require(swing && exact, "Rope swing carries sequence 751 and a FORCE_MOVEMENT mask");
        boolean ropeAnim = false;
        for (int[] l : locAnims(frameMark)) if (l[0] == 497 && l[1] == (o.getX() & 7) && l[2] == (o.getY() & 7)) ropeAnim = true;
        require(ropeAnim, "LOC_ANIM 497 played on the rope at " + o.getX() + "," + o.getY());
        require(arrived > start && arrived - start <= 5, "The exact move arrived through the native schedule in " + (arrived - start) + " ticks");
        System.out.println("PASS presentation: rope swing exact move 751 + LOC_ANIM 497, stones exact hops 741");
    }

    /** Werewolf Agility Course: "the player has to wear a ring of charos to be allowed to climb-down the trapdoor". */
    void gates() {
        level(60); heal(); rolls(() -> 0.0);
        Native950AgilityCourses.Obstacle trap = row(11, 5132, 3544, 3462);
        p.getEquipment().getItems().set(Equipment.SLOT_RING, null); p.getEquipment().refresh(Equipment.SLOT_RING);
        move(trap.entry);
        WorldObject closed = find(5131, 3543, 3462, 0); // the trapdoor's Open (5131 -> 5132) is object navigation
        int open = messageMark();
        f.objectClick(closed, 1, closed.getId()); ticks(6);
        if (World.getObjectWithId(new WorldTile(3543, 3462, 0), 5132) == null)
            throw new AssertionError("Trapdoor did not open: " + since(open) + " at " + p + " rejected=" + f.input.snapshot().rejectedActions);
        int mark = messageMark();
        WorldObject o = find(trap.id, trap.x, trap.y, trap.plane);
        f.objectClick(o, optionOf(trap, o), o.getId()); ticks(4);
        require(trap.entry.matches(p) && saidSince(mark, "The werewolf guarding the trapdoor will not let you pass without a ring of charos."),
                "Trapdoor refused without the ring: " + p + " " + since(mark));
        p.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(4202, 1)); p.getEquipment().refresh(Equipment.SLOT_RING);
        click(trap);
        require(trap.end.matches(p), "Trapdoor used with a ring of charos, at " + p);
        p.getEquipment().getItems().set(Equipment.SLOT_RING, null); p.getEquipment().refresh(Equipment.SLOT_RING);
        // Barbarian Outpost Agility Course: "Access to the course requires the completion of the Bar Crawl (miniquest) and 35 Agility
        // (boostable) to squeeze through the obstacle pipe which gives 10 Agility experience" - the inward pipe refuses until the
        // native miniquest 279 is complete (the outpost gate itself belongs to Native950QBarCrawl).
        level(60); heal();
        Native950AgilityCourses.Obstacle pipe = row(1, 20210, 2552, 3561);
        require(Native950QuestRegistry.implemented(279) && Native950QuestRegistry.status(p, 279) != 2, "Bar Crawl is native and still incomplete in this fixture");
        mark = messageMark();
        double xp = click(pipe);
        require(pipe.entry.matches(p) && xp == 0 && saidSince(mark, "You need to have completed the Bar Crawl miniquest to use the Barbarian Outpost Agility Course."),
                "Entrance pipe refused without Bar Crawl: " + p + " xp " + xp + " " + since(mark));
        completeQuest(p, 279);
        xp = click(pipe);
        require(pipe.end.matches(p) && Math.abs(xp - 10) < 1e-6, "Entrance pipe squeezed through after Bar Crawl for 10 XP, at " + p + " xp " + xp);
        System.out.println("PASS gates: Werewolf trapdoor needs a worn ring of charos; Barbarian pipe needs the Bar Crawl miniquest");
    }

    /** Skilling pets: "Agility differs slightly in that the chance is generated upon completing a course lap". */
    void pet() {
        level(1); heal(); rolls(() -> 0.0); f.clearInventory();
        Native950SkillingPets.binding(p, true, () -> 0.0);
        int[][] lap = { {69526, 2474, 3436, 0}, {69383, 2473, 3426, 0}, {69508, 2473, 3423, 1}, {2312, 2477, 3420, 2}, {69507, 2486, 3420, 2}, {69384, 2485, 3425, 0}, {69378, 2483, 3430, 0} };
        int[][] obj = { {69526, 2474, 3435, 0}, {69383, 2473, 3425, 0}, {69508, 2473, 3421, 1}, {2312, 2478, 3420, 2}, {69507, 2487, 3420, 2}, {69384, 2485, 3426, 0}, {69378, 2483, 3431, 0} };
        for (int i = 0; i < lap.length; i++) {
            require(f.amount(38113) == 0, "No Dojo Mojo before the lap ends (obstacle " + i + ")");
            move(new WorldTile(lap[i][1], lap[i][2], lap[i][3]));
            WorldObject o = find(obj[i][0], obj[i][1], obj[i][2], obj[i][3]);
            f.objectClick(o, 1, o.getId());
            for (int t = 0; t < 4 && !p.getActionManager().hasSkillWorking(); t++) tick();
            for (int t = 0; t < 30 && p.getActionManager().hasSkillWorking(); t++) tick();
            tick();
        }
        require(f.amount(38113) == 1, "A Gnome Stronghold lap rolled Dojo Mojo (pinned roll 0.0)");
        Native950SkillingPets.binding(p, true, () -> 1.0);
        f.clearInventory();
        System.out.println("PASS pet: Dojo Mojo rolled on an ordinary course lap");
    }

    /** Anachronia patch 21 Oct 2019: the collector's insignia bonus triggers "at the end of each of the seven segments". */
    void insignia() {
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(31924, 1)); p.getEquipment().refresh(Equipment.SLOT_POCKET);
        Native950AgilityAnachronia.reset(p);
        double reward = 0;
        int first = Native950AgilityAnachronia.firstObstacle(6);
        for (int k = 0; k < 6; k++) reward = Native950AgilityAnachronia.traverse(p, first + k);
        require(Math.abs(reward - 184.8) < 1e-6 || Math.abs(reward - 176.4) < 1e-6, "Section A bonus with the insignia is 168 x 1.10 / 1.05, got " + reward);
        p.getEquipment().getItems().set(Equipment.SLOT_POCKET, null); p.getEquipment().refresh(Equipment.SLOT_POCKET);
        Native950AgilityAnachronia.reset(p);
        System.out.println("PASS insignia: Anachronia section bonus " + reward + " (168 base)");
    }

    /** A varbit as the client derives it from the last varp frame of its base varp. */
    int varbit(int id) {
        com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(id);
        Integer v = f.varps.get(d.baseVar);
        return v == null ? -1 : (v >>> d.startBit) & ((1 << (d.endBit - d.startBit + 1)) - 1);
    }
    /** A CLIENT_SETVARC_SMALL frame for {@code id} since {@code mark}. */
    boolean varcSent(int mark, int id) {
        for (int i = mark; i < f.frames.size(); i++) {
            Native950QuestTestFixture.Frame fr = f.frames.get(i);
            if (fr.kind != ServerPacket.CLIENT_SETVARC_SMALL) continue;
            byte[] b = fr.body;
            for (int a = 0; a + 1 < b.length; a++) {
                int lo = u(b[a]), hi = u(b[a + 1]);
                if ((lo | hi << 8) == id || (hi | lo << 8) == id || (((lo - 128) & 255) | hi << 8) == id || (((hi - 128) & 255) | lo << 8) == id) return true;
            }
        }
        return false;
    }
    com.rs.game.npc.NPC spawn(int id, WorldTile t) {
        com.rs.game.npc.NPC n = com.rs.game.npc.NPC.createNative950Diagnostic(id, new WorldTile(t));
        Native950World.getInstance().addAuthoredNpc(n, null, 0);
        return n;
    }
    int option(com.rs.game.npc.NPC n, String label) { for (int i = 1; i <= 5; i++) if (label.equalsIgnoreCase(n.getNative950MenuOption(i))) return i; throw new AssertionError("No " + label + " on " + n.getId()); }
    List<Native950AgilityCourses.Obstacle> hefinRows() {
        List<Native950AgilityCourses.Obstacle> out = new ArrayList<>();
        for (int s = 0; s <= 4; s++) for (Native950AgilityCourses.Obstacle r : Native950AgilityCourses.OBSTACLES) if (r.course == 6 && r.stage == s && r.id > 0) { out.add(r); break; }
        return out;
    }
    double merge(com.rs.game.npc.NPC light) {
        double before = p.getSkills().getXp(Skills.AGILITY);
        f.sync(); // the NPC view must hold the creature before the client can click it
        f.npcClick(light, option(light, "Merge with")); ticks(3);
        return p.getSkills().getXp(Skills.AGILITY) - before;
    }

    /**
     * Hefin Agility Course: the velocity HUD 1550 (mounted on 1477:639, varbits 25926 checkpoint / 25931 velocity / 25932 laps /
     * 25980 toggle, timer client var 7416 reset per lap), exact moves along the five scenery obstacles, the zip line landing on
     * the Hefin Tower top beside light creature 20274, a full velocity bar traversing the next obstacle by itself, the
     * lap-end shortcut lines ("A window shortcut has opened in the Hefin mountain." / "A light creature has appeared on the
     * roof of the Hefin cathedral."), the window leap to the zip line, and the rewards light creature 20275.
     */
    void hefin() {
        p.getSkills().setXp(Skills.AGILITY, Skills.getXPForLevel(Skills.AGILITY, 77)); level(77); heal(); rolls(() -> 0.99);
        f.clearInventory();
        com.rs.game.npc.NPC light = spawn(20274, new WorldTile(2186, 3415, 2)), reward = spawn(20275, new WorldTile(2176, 3399, 1));
        try {
            List<Native950AgilityCourses.Obstacle> rows = hefinRows();
            require(rows.size() == 5, "five Hefin scenery obstacles");
            move(new WorldTile(2176, 3402, 1));
            ticks(2);
            require(f.opened(1477, 639, 1550), "Velocity HUD 1550 mounted on the HUD Overlays slot 1477:639");
            int start = tick; double lap1 = click(rows.get(0));
            boolean move = false, seq = false;
            for (int t = start; t < tick; t++) { if (forced.contains(t)) move = true; if (Integer.valueOf(24587).equals(sequences.get(t))) seq = true; }
            require(move && seq, "Leap across walkway: sequence 24587 with an exact move");
            require(varbit(25926) == 1 && varbit(25931) == 9 && varbit(25980) == 1, "Checkpoint 1/6, velocity 9, velocity on: " + varbit(25926) + "/" + varbit(25931) + "/" + varbit(25980));
            for (int i = 1; i < 5; i++) { double g = click(rows.get(i)); require(Math.abs(g - 80) < 1e-6 && rows.get(i).end.matches(p), "Hefin obstacle " + i + " paid " + g + " at " + p + " expected " + rows.get(i).end + " msgs " + since(Math.max(0, messageMark() - 3))); lap1 += g; }
            require(p.matches(new WorldTile(2187, 3415, 2)), "The zip line lands on the Hefin Tower top beside the light creature, at " + p);
            int mark = f.frames.size();
            lap1 += merge(light);
            require(Math.abs(lap1 - 1200) < 1e-6, "Hefin lap at 77 pays 1,200, got " + lap1);
            require(varcSent(mark, 7416), "The lap timer (client var 7416) restarts at the lap end");
            require(varbit(25932) == 1 && varbit(25926) == 0, "Completed laps 1, checkpoint reset: " + varbit(25932) + "/" + varbit(25926));
            // Lap 2 and the first two obstacles of lap 3: twelve obstacles fill the bar (+9 each); the third starts by itself.
            move(new WorldTile(2176, 3402, 1));
            for (int i = 0; i < 5; i++) click(rows.get(i));
            merge(light);
            move(new WorldTile(2176, 3402, 1));
            click(rows.get(0));
            int beforeAuto = tick;
            click(rows.get(1));
            for (int t = 0; t < 20 && !rows.get(2).end.matches(p); t++) tick();
            require(rows.get(2).end.matches(p) && varbit(25931) < 100, "A full velocity bar traversed Scale cathedral by itself and drained, at " + p + " velocity " + varbit(25931));
            f.button(1550, 16, 1, -1, -1); ticks(1);
            require(varbit(25980) == 0, "1550:16 [Select] turns velocity off");
            f.button(1550, 16, 1, -1, -1); ticks(1);
            require(varbit(25980) == 1, "and on again");
            click(rows.get(3)); click(rows.get(4));
            rolls(() -> 0.0); int lines = messageMark();
            merge(light);
            require(saidSince(lines, "A window shortcut has opened in the Hefin mountain.") && saidSince(lines, "A light creature has appeared on the roof of the Hefin cathedral."),
                    "Shortcut lines at the lap end, got " + since(lines));
            require(varbit(25927) == 1, "The window 94052 is drawn open (varbit 25927 = 1 -> 94053 Leap through)");
            boolean roof = false; for (com.rs.game.npc.NPC n : World.getNPCs()) if (n != null && n.getId() == 20276 && !n.hasFinished() && n.getPlane() == 2) roof = true;
            require(roof, "The roof light creature 20276 appeared on the cathedral roof");
            move(new WorldTile(2177, 3399, 1));
            f.sync(); f.npcClick(reward, option(reward, "Claim reward from")); ticks(3);
            require(f.amount(7479) == 1, "The rewards light creature gave the rolled reward (Spicy stew at roll 0)");
            rolls(() -> 0.99);
            move(new WorldTile(2176, 3402, 1));
            click(rows.get(0)); click(rows.get(1));
            com.rs.game.WorldObject window = find(94052, 2172, 3436, 1);
            f.objectClick(window, 1, 94053);
            for (int t = 0; t < 20 && !p.matches(new WorldTile(2189, 3444, 2)); t++) tick();
            require(p.matches(new WorldTile(2189, 3444, 2)), "Leap through the window lands at the zip line, at " + p);
            double rest = click(rows.get(4)) + merge(light);
            require(Math.abs(rest - (80 + 80 + 720)) < 1e-6, "Window lap: zip line 80 + light creature 80 + lap bonus 720 (skipped sections pay nothing), got " + rest);
            System.out.println("PASS hefin: HUD 1550 + varbits, exact moves, tower-top landing, velocity auto-traverse, shortcuts, window leap, rewards creature");
        } finally { World.removeNative950Npc(light); World.removeNative950Npc(reward); rolls(() -> 0.0); }
    }

    /** The shortcut rows this pass added (agility-shortcuts-skills15-950.tsv): every one crossed by click at its wiki level and XP. */
    void shortcuts() {
        heal(); rolls(() -> 0.0);
        Set<String> keys = new LinkedHashSet<>();
        for (String[] r : Native950AgilityAssets.rows("agility-shortcuts-skills15-950.tsv")) keys.add(r[2] + "@" + r[3] + "," + r[4] + ">" + r[12] + "," + r[13]);
        int driven = 0; double total = 0;
        for (Native950AgilityCourses.Obstacle r : Native950AgilityCourses.OBSTACLES) {
            if (r.course != 9 || !keys.contains(r.id + "@" + r.x + "," + r.y + ">" + r.entry.getX() + "," + r.entry.getY())) continue;
            level(r.level); move(r.entry);
            double xp = click(r);
            require(r.end.matches(p) && Math.abs(xp - r.xp) < 1e-6, "Shortcut " + r.id + "@" + r.x + "," + r.y + " from " + r.entry + " -> " + p + " paid " + xp + " expected " + r.xp);
            driven++; total += xp;
        }
        require(driven == keys.size(), "Drove " + driven + " of " + keys.size() + " new shortcut rows");
        Native950AgilityCourses.Obstacle ledge = row(9, 2303, 2580, 9512);
        level(39); move(ledge.entry);
        click(ledge);
        require(ledge.entry.matches(p), "Level 39 refused the level-40 Yanille balancing ledge");
        System.out.println("PASS shortcuts: " + driven + " new crossings (Yanille rocks/ledge/monkey bars, Edgeville crevice, Cairn Isle and Death Plateau rocks), " + total + " XP, level gate");
    }

    /** Toadflax incense: "12.5% per potency (up to 50% at maximum potency) chance to prevent failure" - a failed roll is saved. */
    void incense() {
        level(35); heal(); rolls(() -> 0.99);
        Native950AgilityCourses.Obstacle log = row(1, 43595, 2551, 3546);
        incenseHook(pl -> true);
        try {
            int hp = p.getHitpoints(); double xp = click(log);
            require(log.end.matches(p) && p.getHitpoints() == hp && Math.abs(xp - 30) < 1e-6, "A failed log balance roll saved by toadflax incense crosses for 30 XP, at " + p);
        } finally { incenseHook(null); }
        heal();
        double unsaved = click(log); // the same 0.99 roll without incense fails the log (chart 0.812)
        rolls(() -> 0.0);
        require(unsaved == 0 && !log.end.matches(p), "Without burning toadflax incense nothing is saved: xp " + unsaved + " at " + p);
        System.out.println("PASS incense: a failure saved by the toadflax incense predicate");
    }

    /** Sets the branch's toadflax-incense test seam by name, so this program compiles against master too (and fails there). */
    static void incenseHook(java.util.function.Predicate<Player> hook) {
        try {
            Field f = Class.forName("com.rs.game.player.client.Native950AgilitySkills15").getDeclaredField("incenseHook");
            f.setAccessible(true); f.set(null, hook);
        } catch (ReflectiveOperationException absent) { throw new AssertionError("No toadflax incense predicate seam (Native950AgilitySkills15.incenseHook)", absent); }
    }

    /** Transcript:Burthorpe Agility Course: "You have completed one lap of the course." on the first lap ever. */
    void burthorpe() {
        level(1); heal(); rolls(() -> 0.0);
        int mark = messageMark(); double total = 0;
        Set<Integer> seen = new HashSet<>();
        for (Native950AgilityCourses.Obstacle r : Native950AgilityCourses.OBSTACLES) {
            if (r.course != 3 || r.stage >= 0 && !seen.add(r.stage)) continue;
            total += click(r);
        }
        require(Math.abs(total - 139.2) < 1e-6, "Burthorpe lap 139.2, got " + total);
        require(saidSince(mark, "You have completed one lap of the course."), "Burthorpe first-lap transcript line, got " + since(mark));
        System.out.println("PASS burthorpe: lap 139.2 and the first-lap transcript line");
    }
}
