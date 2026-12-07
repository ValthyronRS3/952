package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ParamTypeDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * DIALOGUE-UI: the boss instance window (interface 1591) over the real encrypted seam. The King Black Dragon's
 * "Private encounter" (the generic route) opens it with script 11053's defaults; every row's -/+, the typed "Select"
 * numbers, the practice/hard-mode boxes, Protection (PIN, Friends only, Friends Chat only), Start, a PIN-protected Join
 * by a second player, the remembered preferences on the next open, Rejoin and Close; Kerapac's hard-mode box swaps the
 * struct (45397 -> 45398) and Starts a hard-mode instance.
 */
public final class Native950BossInstanceWindowAcceptance {
    private static int checks;
    static final WorldTile EDGE = new WorldTile(3051, 3521, 0), A_AT = new WorldTile(3051, 3520, 0), B_AT = new WorldTile(3052, 3520, 0);
    static final WorldTile KBD_ARRIVAL = new WorldTile(2273, 4681, 0), KBD_EXIT = new WorldTile(2273, 4680, 0);

    public static void main(String[] args) throws Exception {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "true");
            System.clearProperty(Native950SpawnScope.PROPERTY);
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init(); NPCSpawnsDataParser.init();
            contract();
            Native950World world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-instance-window-"));
            world.execute(() -> { run(world, store); return null; }).get(600, TimeUnit.SECONDS);
            System.out.println("PASS Native950BossInstanceWindowAcceptance: " + checks + " checks; 1591 defaults, rows, prompts, protection, PIN join, preferences, rejoin, hard-mode struct");
            System.exit(0);
        } catch (Throwable failure) {
            System.out.println("FAIL Native950BossInstanceWindowAcceptance after " + checks + " checks: " + failure);
            failure.printStackTrace(System.out);
            System.exit(1);
        }
    }

    /** The cache facts the window is written against. */
    static void contract() {
        Native950BossInstanceWindow.verify();
        check(true, "the 1591 pins (interface, scripts 11053-11059/8420/17396, varbits, varps, params, 71 structs) match the cache");
        int[][] defaults = {{3387, 100}, {3814, 0}, {3042, 0}, {4090, 1}, {4826, 0}, {3345, -1}, {7426, 0}, {7433, 0}};
        for (int[] d : defaults)
            check(ParamTypeDefinitions.getParamTypeDefinitions(d[0]).getUnknown1() == d[1], "param " + d[0] + " defaults to " + d[1]);
        check("King Black Dragon".equals(Native950BossInstanceWindow.name(30558)) && Native950BossInstanceWindow.param(30558, 3387) == 200
                && Native950BossInstanceWindow.param(30558, 3042) == 1 && Native950BossInstanceWindow.param(30558, 4090) == 1, "struct 30558: King Black Dragon, 200 players, adjustable speed and combat");
        check(Native950BossInstanceWindow.param(45397, 3345) == 45398 && "Kerapac (HM)".equals(Native950BossInstanceWindow.name(45398))
                && Native950BossInstanceWindow.hardRow(45397), "Kerapac pairs its hard-mode struct 45398");
        check(!Native950BossInstanceWindow.hardRow(37267) && !Native950BossInstanceWindow.hardRow(30558), "Arch-Glacor hides its hard-mode row (7426); KBD has none");
        check(Native950BossInstanceWindow.param(15307, 3387) == 100 && Native950BossInstanceWindow.param(28799, 3814) == 2, "GWD1 generals take the default 100 players; Araxxor is fixed at 2");
        check(!Native950BossInstanceWindow.practiceRow(51838) && Native950BossInstanceWindow.practiceRow(30558), "Amascut hides the practice row (7433)");
        check(Native950BossInstanceWindow.name(45594) == null, "Arch-Glacor's spec struct 45594 is not an instance struct (its route keeps the chat fallback)");
    }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.1));
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0)); world.addAuthoredNpc(banker, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "biwa", 1, new int[]{31, 5, 9, 3}, A_AT, content, store, banker);
        Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(world, "biwb", 2, new int[]{33, 7, 11, 5}, B_AT, content, store, banker);
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.HITPOINTS, Skills.DEFENCE, Skills.RANGE, Skills.MAGIC, Skills.PRAYER})
            Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
        tick(3);
        int cbA = a.player.getSkills().getCombatLevelWithSummoning(), cbB = b.player.getSkills().getCombatLevelWithSummoning();
        check(cbA > 100 && cbB >= 3 && cbB < cbA, "owner level " + cbA + ", joiner level " + cbB);
        WorldObject edge = Native950BossSeamAcceptance.objectAt(77834, EDGE);
        check(edge != null && "Private encounter".equals(edge.getDefinitions().options[2]), "Edgeville artefact 77834 offers Private encounter");

        // -- the generic route: Private encounter -> 1591 with 11053's defaults
        int from = a.frames.size();
        a.object(edge, 3, edge.getId()); tick(3);
        check(Native950BossInstanceWindow.isOpen(a.player) && Native950InventionScreens.isOpen(a.player, 1591), "Private encounter opens the instance window in the central slot");
        check(Native950BossInstances.of(a.player) == null && !a.player.getNative950Dialogues().isOpen(1188), "no instance and no chat menu yet");
        check(varp(a, 5144, from) == 30558, "varp 5144 names the King Black Dragon struct");
        check(varp(a, 5142, from) == pack(200, cbA, 0, false, false), "defaults: 200 players, min combat = the owner's level, Standard speed: " + varp(a, 5142, from));
        check(varp(a, 5143, from) == 0 && varp(a, 5140, from) == 0, "FFA, nothing remembered yet");

        // -- rows
        press(a, 20); check(settings(a) == pack(199, cbA, 0, false, false), "max players -1");
        press(a, 21); press(a, 21); check(settings(a) == pack(200, cbA, 0, false, false), "max players stops at the struct's 200");
        press(a, 68); check(prompting(a), "Select asks for the max players in the chatbox");
        count(a, 2); check(settings(a) == pack(2, cbA, 0, false, false) && !prompting(a), "typed 2 players");
        press(a, 24); check(settings(a) == pack(2, cbA - 1, 0, false, false), "min combat -1");
        press(a, 25); press(a, 25); check(settings(a) == pack(2, cbA, 0, false, false), "min combat stops at the owner's level");
        press(a, 77); count(a, 999); check(settings(a) == pack(2, cbA, 0, false, false), "a typed level above the owner's is capped");
        press(a, 77); count(a, 3); check(settings(a) == pack(2, 3, 0, false, false), "typed min combat 3");
        press(a, 29); check(settings(a) == pack(2, 3, 1, false, false), "spawn speed Fast");
        press(a, 28); press(a, 28); check(settings(a) == pack(2, 3, 2, false, false), "spawn speed wraps to Fastest");
        a.clearSaid(); press(a, 109);
        check(settings(a) == pack(2, 3, 2, false, false) && a.said("Practice mode is not available for this boss."), "KBD's spec has no practice: the box refuses honestly");
        press(a, 4); check(varp(a, 5144, from) == 30558 && settings(a) == pack(2, 3, 2, false, false), "KBD has no hard mode: the box does nothing");
        press(a, 33); check(prompting(a), "Protection + from FFA asks for a PIN (none remembered)");
        count(a, 4321); check(protection(a) == 4321, "PIN 4321");
        press(a, 33); check(protection(a) == 10000, "Friends only");
        press(a, 33); check(protection(a) == 15000, "Friends Chat only");
        press(a, 33); check(protection(a) == 0, "wraps to FFA");
        press(a, 32); check(protection(a) == 15000, "- wraps back to Friends Chat only");
        press(a, 96); count(a, 0); check(protection(a) == 15000 && a.said("A PIN must be a number from 1 to 9999."), "an out-of-range PIN is refused");
        press(a, 96); count(a, 4321); check(protection(a) == 4321, "Select types the PIN");

        // -- Start
        press(a, 56); tick(3);
        Native950BossInstances.Session s = Native950BossInstances.of(a.player);
        check(s != null && "king-black-dragon".equals(s.key()) && !Native950BossInstanceWindow.isOpen(a.player), "Start closes the window and creates the KBD instance");
        Native950BossInstances.Settings st = s.settings();
        check(st.maxPlayers == 2 && st.minCombat == 3 && st.spawnSpeed == 2 && st.protection == Native950BossInstances.Protection.PIN && st.pin == 4321
                && !st.hardMode && !st.practice, "the instance carries the window's settings");
        int[] prefs = Native950BossInstanceWindow.preferences(a.player);
        check(prefs[0] == pack(2, 3, 2, false, false) && prefs[1] == 4321, "Start remembered the choices (varps 5140/5141, boss save)");

        // -- a second player joins by name; the PIN is asked for and checked
        b.object(edge, 4, edge.getId()); tick(3); b.text("biwa"); tick(2);
        check(Native950BossInstanceWindow.prompt(b.player) != null, "joining a PIN-protected instance asks for its PIN");
        b.clearSaid(); count(b, 1111); tick(1);
        check(Native950BossInstances.of(b.player) == null && b.said("That PIN is incorrect."), "a wrong PIN is refused");
        b.object(edge, 4, edge.getId()); tick(3); b.text("biwa"); tick(2); count(b, 4321); tick(3);
        check(Native950BossInstances.of(b.player) == s, "the right PIN admits the second player");

        // -- leave, reopen: 11053 restores the remembered choices; Rejoin
        a.move(s.instance().tileOf(KBD_ARRIVAL)); tick(2);
        WorldObject exit = Native950BossSeamAcceptance.objectAt(1817, s.instance().tileOf(KBD_EXIT));
        a.object(exit, 1, 1817); tick(3);
        check(Native950BossInstances.of(a.player) == null, "the owner left the instance");
        a.move(A_AT); from = a.frames.size(); a.object(edge, 3, edge.getId()); tick(3);
        check(Native950BossInstanceWindow.isOpen(a.player) && varp(a, 5142, from) == pack(2, 3, 2, false, false) && varp(a, 5143, from) == 4321
                && varp(a, 5140, from) == pack(2, 3, 2, false, false) && varp(a, 5141, from) == 4321, "reopening restores the remembered settings");
        press(a, 118); tick(3);
        check(Native950BossInstances.of(a.player) == s && !Native950BossInstanceWindow.isOpen(a.player), "Rejoin re-enters the last instance");
        a.move(s.instance().tileOf(KBD_ARRIVAL)); tick(2); a.object(Native950BossSeamAcceptance.objectAt(1817, s.instance().tileOf(KBD_EXIT)), 1, 1817); tick(3);

        // -- Friends only refuses a stranger; Close; walking away closes the window
        a.move(A_AT); a.object(edge, 3, edge.getId()); tick(3);
        press(a, 33); check(protection(a) == 10000, "Friends only");
        press(a, 56); tick(3);
        Native950BossInstances.Session friends = Native950BossInstances.of(a.player);
        check(friends != null && friends != s && friends.settings().protection == Native950BossInstances.Protection.FRIENDS, "a Friends-only instance replaces the last one");
        b.move(B_AT); b.clearSaid(); b.object(edge, 4, edge.getId()); tick(3); b.text("biwa"); tick(3);
        check(Native950BossInstances.of(b.player) == null && b.said("no joinable private instance"), "Friends only refuses a player off the owner's Friends List");
        b.object(edge, 3, edge.getId()); tick(3);
        check(Native950BossInstanceWindow.isOpen(b.player), "the second player's own window");
        press(b, 51); check(!Native950BossInstanceWindow.isOpen(b.player) && !Native950InventionScreens.isOpen(b.player, 1591), "Close unmounts the window");
        b.object(edge, 3, edge.getId()); tick(3); check(Native950BossInstanceWindow.isOpen(b.player), "reopened");
        b.walk(B_AT.getX() + 2, B_AT.getY() - 2); tick(3);
        check(!Native950BossInstanceWindow.isOpen(b.player), "walking away retires the window");

        // -- Kerapac: the hard-mode box swaps the struct; a hard-mode Start
        Native950BossSeamAcceptance.Client c = new Native950BossSeamAcceptance.Client(world, "biwc", 3, new int[]{35, 9, 13, 7}, Native950BKerapac.OUTSIDE, content, store, banker);
        tick(2);
        WorldObject gate = Native950BossSeamAcceptance.objectAt(Native950BKerapac.GATEWAY, Native950BKerapac.GATEWAY_TILE);
        from = c.frames.size(); c.object(gate, 1, Native950BKerapac.GATEWAY); tick(4);
        int cbC = c.player.getSkills().getCombatLevelWithSummoning();
        check(Native950BossInstanceWindow.isOpen(c.player) && varp(c, 5144, from) == 45397 && varp(c, 5142, from) == pack(3, cbC, 0, false, false),
                "Kerapac's Enter opens the window: struct 45397, 3 players");
        press(c, 4); check(varp(c, 5144, from) == 45398 && settings(c) == pack(3, cbC, 0, true, false), "the hard-mode box switches to struct 45398");
        press(c, 109); check(settings(c) == pack(3, cbC, 0, true, false), "practice stays clear in hard mode (11053 greys the box)");
        press(c, 4); check(varp(c, 5144, from) == 45397 && settings(c) == pack(3, cbC, 0, false, false), "and back to 45397");
        c.clearSaid(); press(c, 29); check(settings(c) == pack(3, cbC, 0, false, false) && c.said("Standard speed"), "Kerapac's spec keeps the Standard speed");
        press(c, 4); press(c, 56); tick(3);
        Native950BossInstances.Session k = Native950BossInstances.of(c.player);
        check(k != null && Native950BKerapac.KEY.equals(k.key()) && k.settings().hardMode, "Start creates a hard-mode Kerapac instance");

        // -- the KBD owner's remembered choices carry over, but Kerapac's encounter keeps the Standard speed
        Native950BossInstances.leave(a.player); tick(3);
        check(Native950BossInstances.of(a.player) == null, "the owner left the Friends-only instance");
        a.move(Native950BKerapac.OUTSIDE); tick(2);
        from = a.frames.size(); a.object(gate, 1, Native950BKerapac.GATEWAY); tick(4);
        check(Native950BossInstanceWindow.isOpen(a.player) && varp(a, 5144, from) == 45397 && settings(a) == pack(2, 3, 0, false, false),
                "remembered 2 players / min combat 3 carry over; the remembered Fastest shows as Kerapac's Standard: " + settings(a));
        press(a, 51);

        check(Native950BossHooks.failures().isEmpty(), "boss hooks isolated no failure: " + Native950BossHooks.failures());
        a.healthy("after the instance window"); b.healthy("after joining"); c.healthy("after Kerapac");
        for (Native950BossSeamAcceptance.Client x : new Native950BossSeamAcceptance.Client[]{a, b, c}) { world.releaseForTest(x.session); x.released = true; }
    }

    // ------------------------------------------------------------------ helpers (also used by other boss acceptances)

    /** Waits (up to 20 ticks, for the walk to the entrance) until the entrance's instance window is up. */
    static void awaitWindow(Native950BossSeamAcceptance.Client a) {
        for (int i = 0; i < 20 && !Native950BossInstanceWindow.isOpen(a.player); i++) tick(1);
        Native950BossSeamAcceptance.check(Native950BossInstanceWindow.isOpen(a.player), a.name + ": the entrance opened the instance window");
    }

    /** Presses Start with the window's defaults (an encrypted IF_BUTTON 1591:56); the caller ticks. */
    static void start(Native950BossSeamAcceptance.Client a) { awaitWindow(a); a.button(1591, 56, 1, -1, -1); }

    /** What the old chat menu's "Solo encounter." chose: types 1 player, then Start. */
    static void startSolo(Native950BossSeamAcceptance.Client a) {
        awaitWindow(a); press(a, 68); if (prompting(a)) count(a, 1); a.button(1591, 56, 1, -1, -1);
    }

    /** What the old default instance allowed (no combat floor): types min combat 1, then Start. */
    static void startOpen(Native950BossSeamAcceptance.Client a) {
        awaitWindow(a); press(a, 77); if (prompting(a)) count(a, 1); a.button(1591, 56, 1, -1, -1);
    }

    static void press(Native950BossSeamAcceptance.Client a, int component) { a.button(1591, component, 1, -1, -1); tick(1); }

    static void count(Native950BossSeamAcceptance.Client a, long value) {
        ByteBuf body = Unpooled.buffer(8); body.writeLong(value); a.send(120, body); tick(1);
    }

    static boolean prompting(Native950BossSeamAcceptance.Client a) { return Native950BossInstanceWindow.prompt(a.player) != null; }

    static int settings(Native950BossSeamAcceptance.Client a) { return varp(a, 5142, 0); }
    static int protection(Native950BossSeamAcceptance.Client a) { return varp(a, 5143, 0); }

    /** The last VARP_LARGE value the client received for {@code id} since frame {@code from}, or MIN_VALUE. */
    static int varp(Native950BossSeamAcceptance.Client a, int id, int from) {
        int value = Integer.MIN_VALUE;
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != ServerPacket.VARP_LARGE || f.body.length != 6) continue;
            int varp = ((f.body[1] & 255) << 8) | ((f.body[0] - 128) & 255);
            if (varp == id) value = ((f.body[4] & 255) << 24) | ((f.body[5] & 255) << 16) | ((f.body[2] & 255) << 8) | (f.body[3] & 255);
        }
        return value;
    }

    static int pack(int max, int combat, int speed, boolean hard, boolean practice) {
        return (max & 511) | (combat & 255) << 9 | (speed & 3) << 17 | (hard ? 1 << 19 : 0) | (practice ? 1 << 20 : 0);
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
}
