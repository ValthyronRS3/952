package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.function.DoubleSupplier;

/**
 * SKILLS15 agility: the Hefin Agility Course's own systems (RS3 wiki "Hefin Agility Course" #Velocity system, #Shortcuts,
 * #Rewards; "Window (Hefin Agility Course)"; "Light creature"; "Hefin course multiplier"; "The Voice of the Elders").
 *
 * <ul>
 * <li><b>Velocity HUD</b>: cache interface 1550 (components: 3 "Time:", 4 the time text that client script 10921 drives from
 *     client var 7416, 7-13 the velocity bar CS 5905 fills from varbit 25931 (0..100), 14/16 the [Select] toggle whose tooltip
 *     CS 5906 reads varbit 25980, the "Checkpoint: x/6" and "Completed laps: n" (or "200+", varbit 25015) tooltip CS 10753
 *     reads from varbits 25926/25932). Mounted on the HUD Overlays layout slot (enum 7716 key 1005 -> struct 21302: wrapper
 *     1477:637, host 1477:639; the slot the Serenity post HUD 1551 uses; slot choice INFERRED).</li>
 * <li><b>Velocity</b>: "a velocity bar will slowly fill after every obstacle traversed. When the bar is filled, the next obstacle
 *     will be traversed automatically ... draining the entire bar"; "Players can freely toggle it on or off".</li>
 * <li><b>Shortcuts</b>: "At the end of every lap, two shortcuts have a chance of spawning ... They disappear as soon as another
 *     lap is completed": the window 94052 (varbit 25927: 0 closed 94054, 1 open 94053 [Leap through]) after Traverse cliff,
 *     landing "right before the Slide down Zip line section", and the light creature 20276 [Merge with] on the cathedral roof
 *     "at the zip line section" that finishes the lap; chat lines "A window shortcut has opened in the Hefin mountain." /
 *     "A light creature has appeared on the roof of the Hefin cathedral." (Window (Hefin Agility Course) #Mechanics).</li>
 * <li><b>Rewards</b>: "After every lap, players have a chance to obtain a reward from a light creature" - the light creature
 *     20275 [Claim reward from, -, Claim book from, Toggle cutscenes] at the start (wiki NPC pin 2176,3399); The Voice of the
 *     Elders "A page is received every 20 laps, until all 8 pages have been received by lap 160" ("If having difficulty
 *     obtaining book check retrieve option at Light creature at beginning of course").</li>
 * <li><b>Hefin course multiplier</b> (32616): "Complete a lap of the Hefin Agility Course with this in your inventory, and you
 *     will receive 1.2x XP. The multiplier is destroyed in the process."</li>
 * </ul>
 * APPROX (wiki silent): velocity +9 per obstacle (full after twelve obstacles = two laps; the wiki: with the Voice of Seren "the
 * Velocity bar will be completely filled in one lap"); each shortcut 1 in 8 per lap; a reward 1 in 4 laps; reward rarity words
 * mapped to weights (Common 16, Uncommon 6, Rare 2, Very rare 1). LIMIT: the Voice of Seren rotation, the Hefin emotes and the
 * "of the Hefin" title are not native systems.
 */
public final class Native950AgilityHefin {
    private Native950AgilityHefin() { }

    static final int HUD = 1550, HUD_HOST = 639, HUD_WRAPPER = 637, TOGGLE = 16;
    static final int VB_CHECKPOINT = 25926, VB_VELOCITY = 25931, VB_LAPS = 25932, VB_LAPS200 = 25015, VB_TOGGLE = 25980, VB_WINDOW = 25927;
    static final int VARC_TIMER = 7416;
    static final int WINDOW = 94052, WINDOW_OPEN = 94053, ROOF_CREATURE = 20276, REWARD_CREATURE = 20275;
    static final int MULTIPLIER = 32616, VOICE_OF_THE_ELDERS = 32617;
    static final WorldTile WINDOW_TILE = new WorldTile(2172, 3436, 1);
    /** The Leap through landing: the zip line's entrance ("landing right before the Slide down Zip line section"). */
    static final WorldTile WINDOW_LANDING = new WorldTile(2189, 3444, 2);
    /** The roof light creature: beside the zip line on the cathedral roof (APPROX tile: the zip line entrance's neighbour). */
    static final WorldTile ROOF_TILE = new WorldTile(2190, 3444, 2);
    /** The rewards light creature (wiki NPC map pin "npcid:20275,x:2176,y:3399", map plane 0 = engine plane 1 here). */
    static final WorldTile REWARD_TILE = new WorldTile(2176, 3399, 1);
    static final int VELOCITY_STEP = 9, SHORTCUT_ONE_IN = 8, REWARD_ONE_IN = 4, PAGE_LAPS = 20, PAGES = 8;

    static DoubleSupplier rolls = () -> Native950AgilityCourses.rolls.getAsDouble();

    // ---- per-player state (transient except the lap counter and the toggle flag bit) -------------------------------
    static final class State { int velocity, checkpoint; boolean window, roof, reward, autoNext; NPC roofCreature; }
    private static final Object KEY = new Object();
    static State state(Player p) {
        Object s = p.getTemporaryAttributtes().get(KEY);
        if (s instanceof State) return (State) s;
        State created = new State(); p.getTemporaryAttributtes().put(KEY, created); return created;
    }
    /** The velocity toggle: bit 0 of the spare flags slot (Native950AgilityProgress.P2_FLAGS) set = OFF, so the default is on. */
    static boolean velocityOn(Player p) { return (Native950AgilityProgress.laps(p, Native950AgilityProgress.P2_FLAGS) & 1) == 0; }
    static void setVelocity(Player p, boolean on) {
        int flags = Native950AgilityProgress.laps(p, Native950AgilityProgress.P2_FLAGS);
        Native950AgilityProgress.set(p, Native950AgilityProgress.P2_FLAGS, on ? flags & ~1 : flags | 1);
    }

    /** Course bounds: the Hefin district from the walkway to the tower top (planes 1-2). */
    static boolean onCourse(WorldTile t) {
        return t != null && (t.getPlane() == 1 || t.getPlane() == 2) && t.getX() >= 2160 && t.getX() <= 2200 && t.getY() >= 3395 && t.getY() <= 3455;
    }

    // ---- HUD ---------------------------------------------------------------------------------------------------------
    private static void send(Player p, Native950Packets.Packet packet) { if (p.getRealChannel() != null && p.getRealChannel().isActive()) p.getRealChannel().write(packet); }
    static boolean mounted(Player p) { return p.getInterfaceManager().getInterfaceParentId(HUD) == ((1477 << 16) | HUD_HOST); }

    private static Object verified;
    /** The 950 interface 1550 still has its "Time:" (3) and "Velocity:" (17) labels and the [Select] toggle (16); the ids are pinned. */
    static synchronized void verify() {
        if (verified == com.rs.cache.Cache.STORE && verified != null) return;
        com.rs.cache.loaders.IComponentDefinitions[] c = com.rs.cache.loaders.IComponentDefinitions.getInterface(HUD);
        if (c == null || c.length < 18 || !"Time:".equals(c[3].text) || !"Velocity:".equals(c[17].text))
            throw new IllegalStateException("950 interface 1550 is no longer the Hefin velocity HUD");
        for (String k : new String[] { "varbit.25926", "varbit.25927", "varbit.25931", "varbit.25932", "varbit.25015", "varbit.25980", "object.94052", "object.94053", "npc.20275", "npc.20276", "item.32616", "item.32617" }) {
            int d = k.indexOf('.');
            if (!Native950AgilityAssets.pinned(k.substring(0, d), Integer.parseInt(k.substring(d + 1)))) throw new IllegalStateException("Changed 950 Hefin asset " + k);
        }
        verified = com.rs.cache.Cache.STORE;
    }

    static void open(Player p) {
        if (mounted(p) || Native950AgilitySerenity.onPost(p)) return;
        verify();
        send(p, Native950Packets.openSub(1477, HUD_HOST, HUD, true)); p.getInterfaceManager().registerNativeOpen(HUD, 1477, HUD_HOST);
        send(p, Native950Packets.hideInterface(1477, HUD_WRAPPER, false));
        send(p, Native950Packets.interfaceEvents(HUD, TOGGLE, -1, -1, 2));
        publish(p);
    }
    static void close(Player p) {
        if (!mounted(p)) return;
        send(p, Native950Packets.closeSub(1477, HUD_HOST)); p.getInterfaceManager().unregisterNativeOpen(HUD);
        send(p, Native950Packets.hideInterface(1477, HUD_WRAPPER, true));
    }

    /** Writes a varbit into its base varp (server copy) and sends that varp directly. */
    static void varbit(Player p, int varbit, int value) {
        p.getVarsManager().setVarBit(varbit, value);
        int base = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(varbit).baseVar;
        send(p, Native950Packets.varp(base, p.getVarsManager().getValue(base)));
    }

    static void publish(Player p) {
        if (com.rs.cache.Cache.STORE == null || !p.isNative950()) return; // the HUD and its varbits exist only for a native client on the 950 cache
        State s = state(p);
        int laps = Native950AgilityProgress.laps(p, Native950AgilityCourses.HEFIN);
        varbit(p, VB_CHECKPOINT, Math.min(6, s.checkpoint));
        varbit(p, VB_VELOCITY, Math.min(100, s.velocity));
        varbit(p, VB_LAPS, Math.min(200, laps));
        varbit(p, VB_LAPS200, laps >= 200 ? 1 : 0);
        varbit(p, VB_TOGGLE, velocityOn(p) ? 1 : 0);
        varbit(p, VB_WINDOW, s.window ? 1 : 0);
    }
    /** "A timer ... showing the amount of time a player takes to complete a lap (this resets after each lap)". */
    static void resetTimer(Player p) { send(p, Native950Packets.varcSmall(VARC_TIMER, 0)); }

    /** Interface 1550:16 [Select] toggles velocity. */
    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != HUD) return false;
        if (!mounted(p) || a.componentId() != TOGGLE || a.option() != 1) return true;
        setVelocity(p, !velocityOn(p));
        if (!velocityOn(p)) state(p).velocity = 0;
        publish(p);
        return true;
    }

    // ---- course hooks ------------------------------------------------------------------------------------------------

    /** Per tick (Native950AgilitySkills11.tick): mount/unmount the HUD with the course area; run a full velocity bar. */
    static void tick(Player p) {
        sweep();
        if (p == null || !p.isNative950()) return;
        boolean on = onCourse(p) && p.getSkills().getLevelForXp(Skills.AGILITY) >= 77;
        if (on && !mounted(p)) { open(p); resetTimer(p); }
        else if (!on && mounted(p)) close(p);
        State s = state(p);
        if (s.autoNext && !p.isLocked() && !p.getActionManager().hasSkillWorking() && p.getNextWorldTile() == null && !p.hasWalkSteps()) {
            s.autoNext = false;
            autoTraverse(p);
        }
    }

    /** Called when a Hefin obstacle (stage 0-4) is completed: checkpoint and velocity. */
    static void obstacleDone(Player p, Native950AgilityCourses.Obstacle row) {
        State s = state(p);
        s.checkpoint = Math.min(6, row.stage + 1);
        if (velocityOn(p)) {
            s.velocity = Math.min(100, s.velocity + VELOCITY_STEP); // APPROX (wiki silent on the fill rate)
            if (s.velocity >= 100) s.autoNext = true;
        }
        publish(p);
    }

    /** "When the bar is filled, the next obstacle will be traversed automatically ... draining the entire bar." */
    static void autoTraverse(Player p) {
        State s = state(p);
        // "If the velocity bar is filled, shortcuts will be used."
        if (s.window && p.matches(new WorldTile(2169, 3439, 1))) { s.window = false; s.velocity = 0; leapWindow(p); publish(p); return; }
        for (Native950AgilityCourses.Obstacle row : Native950AgilityCourses.OBSTACLES) {
            if (row.course != Native950AgilityCourses.HEFIN || row.id < 0 || !row.entry.matches(p)) continue;
            WorldObject o = World.getObjectWithType(new WorldTile(row.x, row.y, row.plane), row.type);
            if (o == null || o.getId() != row.id) continue;
            if (Native950AgilityCourses.start(p, o, new WorldTile(row.entry))) { s.velocity = 0; publish(p); }
            return;
        }
    }

    /** Multiplies a Hefin award while a course multiplier is in the backpack ("you will receive 1.2x XP"). */
    static double multiplier(Player p) { return p.getInventory() != null && p.getInventory().containsItem(MULTIPLIER, 1) ? 1.2 : 1; }

    /** A Hefin lap was completed: timer, checkpoint, multiplier, shortcuts and the reward roll. */
    static void lapDone(Player p) {
        State s = state(p);
        s.checkpoint = 0;
        if (p.getInventory().containsItem(MULTIPLIER, 1)) p.getInventory().deleteItem(MULTIPLIER, 1); // "The multiplier is destroyed in the process."
        // "They disappear as soon as another lap is completed, regardless of whether or not they were used during that lap."
        s.window = false; removeRoofCreature(s);
        if (rolls.getAsDouble() < 1.0 / SHORTCUT_ONE_IN) { s.window = true; p.sendMessage("A window shortcut has opened in the Hefin mountain."); }
        // The roof shortcut exists only when its light creature can stand on the roof (diagnostic NPCs need the paired 950 cache;
        // a JUnit run without the cache keeps the roll but places nothing).
        if (rolls.getAsDouble() < 1.0 / SHORTCUT_ONE_IN && placeRoofCreature(p, s)) { s.roof = true; p.sendMessage("A light creature has appeared on the roof of the Hefin cathedral."); }
        if (!s.reward && rolls.getAsDouble() < 1.0 / REWARD_ONE_IN) s.reward = true;
        resetTimer(p);
        publish(p);
    }

    /** Roof creatures by owner, so one whose owner logged out is removed by the next sweep. */
    private static final java.util.Map<NPC, Player> ROOF = new java.util.IdentityHashMap<>();
    static void sweep() {
        java.util.List<NPC> stale = new java.util.ArrayList<>();
        synchronized (ROOF) { for (java.util.Map.Entry<NPC, Player> e : ROOF.entrySet()) if (e.getKey().hasFinished() || e.getValue().hasFinished() || !e.getValue().isActive() || state(e.getValue()).roofCreature != e.getKey()) stale.add(e.getKey()); for (NPC n : stale) ROOF.remove(n); }
        for (NPC n : stale) if (!n.hasFinished()) n.finish();
    }
    private static boolean placeRoofCreature(Player p, State s) {
        if (!com.rs.cache.Cache.isFlatReadOnly()) return false; // NPC.createNative950Diagnostic would throw without the cache
        NPC n = NPC.createNative950Diagnostic(ROOF_CREATURE, new WorldTile(ROOF_TILE));
        if (!Native950AuthoredSources.placeAuthored(n, null, 0, "agilityHefin")) return false;
        s.roofCreature = n; synchronized (ROOF) { ROOF.put(n, p); }
        return true;
    }
    private static void removeRoofCreature(State s) {
        s.roof = false;
        if (s.roofCreature != null && !s.roofCreature.hasFinished()) s.roofCreature.finish();
        s.roofCreature = null;
    }

    /** The window multiloc 94052 drawn as 94053 [Leap through] while this player's window shortcut is open. */
    static boolean handlesObject(Player p, WorldObject o, int option) {
        return o != null && o.getId() == WINDOW && WINDOW_TILE.matches(o) && option == 1 && p != null && state(p).window;
    }
    static boolean matches(WorldObject o, int clickedId) { return o != null && o.getId() == WINDOW && WINDOW_TILE.matches(o) && clickedId == WINDOW_OPEN; }
    /** The free tile beside the window footprint (5x2) nearest the player. */
    static WorldTile approach(Player p, WorldObject o) {
        WorldTile best = null; int distance = Integer.MAX_VALUE;
        for (int x = o.getX() - 1; x <= o.getX() + 5; x++) for (int y = o.getY() - 1; y <= o.getY() + 2; y++) {
            boolean inside = x >= o.getX() && x <= o.getX() + 4 && y >= o.getY() && y <= o.getY() + 1;
            if (inside || !World.isFloorFree(o.getPlane(), x, y, 1)) continue;
            int d = Math.abs(x - p.getX()) + Math.abs(y - p.getY());
            if (d < distance) { distance = d; best = new WorldTile(x, y, o.getPlane()); }
        }
        return best;
    }
    static boolean start(Player p, WorldObject o, WorldTile entry) {
        if (!handlesObject(p, o, 1) || entry == null || !entry.matches(p) || p.isLocked()) return false;
        if (p.getSkills().getLevelForXp(Skills.AGILITY) < 77) return false;
        state(p).window = false; // used once
        return leapWindow(p);
    }

    /** Leap through the open window: lands at the zip line entrance; the skipped Scale cathedral / Vault roof pay nothing. */
    static boolean leapWindow(Player p) {
        State s = state(p);
        p.resetWalkSteps(); p.setNextFaceWorldTile(WINDOW_TILE);
        p.setNextWorldTile(new WorldTile(WINDOW_LANDING));
        // After Traverse cliff (stage 1) the lap continues from "roof vaulted" so the zip line and the light creature still
        // complete it; a leap from anywhere else is not a lap.
        if (Native950AgilityCourses.stage(p, Native950AgilityCourses.HEFIN) == 1) Native950AgilityCourses.stage(p, Native950AgilityCourses.HEFIN, 3);
        else Native950AgilityCourses.clear(p, Native950AgilityCourses.HEFIN);
        s.checkpoint = 4; publish(p);
        return true;
    }

    /** The roof light creature: "may be used to finish the course. No experience is rewarded for the skipped section, but experience is rewarded for finishing the course." */
    static boolean mergeRoof(Player p, NPC npc) {
        State s = state(p);
        if (!s.roof || s.roofCreature != npc || !npc.withinDistance(p, 1)) return false;
        Native950AgilityCourses.stage(p, Native950AgilityCourses.HEFIN, 4); // the zip line is skipped
        double xp = Native950AgilityCourses.complete(p, Native950AgilityCourses.HEFIN, Native950AgilityCourses.HEFIN_LIGHT_STAGE);
        if (xp > 0) Native950AgilityBoosts.award(p, xp);
        p.setNextWorldTile(new WorldTile(2176, 3402, 1));
        p.sendMessage("You merge with the light creature and drift back to the start of the course."); // local text (as the lap-end creature)
        return true;
    }

    // ---- the rewards light creature (20275) -----------------------------------------------------------------------------

    /** Hefin Agility Course #Main drop: {item, rarity weight}. Worker's outfit pieces are skipped when already owned. */
    static final int[][] REWARDS = {
        {7479, 16}, {9475, 16},                         // Spicy stew (Common), Mint cake (Common)
        {32618, 16}, {32619, 16}, {32621, 16}, {32620, 16}, // Prifddinian worker's robes/trousers/boots/gloves (Common)
        {32616, 6},                                     // Hefin course multiplier (the item page: "an uncommon reward")
        {32606, 2}, {32607, 2}, {32608, 2}, {32262, 2}, // shadow cores, corrupted ore (Rare)
        {23757, 2}, {23737, 2},                         // Small XP lamp (Agility), Small XP lamp (Prayer) (Rare)
        {3034, 2},                                      // Agility potion (3) (Rare; dumps/items.txt 3034)
        {32264, 1}, {7218, 1},                          // Crystal acorn, Summer pie (Very rare)
    };

    static boolean handlesNpc(NPC npc, int option) {
        if (npc == null) return false;
        String op = npc.getNative950MenuOption(option);
        if (npc.getId() == REWARD_CREATURE) return "Claim reward from".equalsIgnoreCase(op) || "Claim book from".equalsIgnoreCase(op);
        return npc.getId() == ROOF_CREATURE && "Merge with".equalsIgnoreCase(op);
    }

    static void interact(Player p, NPC npc, int option) {
        String op = npc.getNative950MenuOption(option);
        if (npc.getId() == ROOF_CREATURE) { if (!mergeRoof(p, npc)) p.sendMessage("Nothing interesting happens."); return; }
        if ("Claim book from".equalsIgnoreCase(op)) { claimBook(p); return; }
        claimReward(p);
    }

    static boolean owns(Player p, int item) {
        if (p.getInventory().containsItem(item, 1) || Native950AgilitySkills11.wearing(p, item)) return true;
        try { return p.getBank() != null && p.getBank().getNumberOf(item) > 0; } catch (RuntimeException unavailable) { return false; }
    }

    static int rollReward(Player p) {
        int total = 0;
        for (int[] r : REWARDS) if (!(r[0] >= 32618 && r[0] <= 32621 && owns(p, r[0]))) total += r[1];
        double roll = rolls.getAsDouble() * total;
        for (int[] r : REWARDS) {
            if (r[0] >= 32618 && r[0] <= 32621 && owns(p, r[0])) continue;
            if ((roll -= r[1]) < 0) return r[0];
        }
        return REWARDS[0][0];
    }

    static boolean claimReward(Player p) {
        State s = state(p);
        if (!s.reward) { p.sendMessage("The light creature has nothing for you right now."); return false; } // local text
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space to claim your reward."); return false; } // local text
        int item = rollReward(p);
        s.reward = false;
        p.getInventory().addItem(new Item(item, 1));
        p.sendMessage("The light creature gives you a reward."); // local text
        return true;
    }

    /** "A page is received every 20 laps, until all 8 pages have been received by lap 160." */
    static int pages(Player p) { return Math.min(PAGES, Native950AgilityProgress.laps(p, Native950AgilityCourses.HEFIN) / PAGE_LAPS); }

    static boolean claimBook(Player p) {
        if (pages(p) == 0) { p.sendMessage("The light creature has no book for you yet."); return false; } // local text
        if (owns(p, VOICE_OF_THE_ELDERS)) { p.sendMessage("You already have The Voice of the Elders."); return false; } // local text
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space for the book."); return false; } // local text
        p.getInventory().addItem(new Item(VOICE_OF_THE_ELDERS, 1));
        p.sendMessage("The light creature gives you The Voice of the Elders (" + pages(p) + " of 8 chapters)."); // local text
        return true;
    }

    /** "It is not possible to leave the course by any means other than finishing it ... teleportation is not allowed" (but it is near the start). */
    static String teleportRefusal(Player p) {
        if (p == null || !onCourse(p) || Native950AgilityCourses.stage(p, Native950AgilityCourses.HEFIN) < 0) return null;
        return "You can't teleport away from the Hefin Agility Course."; // local text
    }
}
