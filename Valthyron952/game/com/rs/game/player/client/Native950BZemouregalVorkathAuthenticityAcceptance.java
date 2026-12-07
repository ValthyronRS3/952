package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH citadel: Zemouregal & Vorkath - the authenticity fixes on the wire (evidence in temp/bossauth/status/citadel-report.md):
 * <ul>
 *   <li>the statue's Inspect opens the instance window 1591 (struct 47892: up to 10 players, no spawn speed, its practice row
 *       labelled "Story mode"; the Hard box switches to 47893) - wiki: "Can choose between 3 different modes when starting";</li>
 *   <li>the boss HUD 49042 carries Vorkath's linked bar (struct 49043 via param 8990: varps 11535/11536) and the "Power: n%"
 *       counter (varps 10947/10948, CS2 17557); Zemouregal's Empowerment is the debuff 49071 with its count in varp 11534;</li>
 *   <li>Zemouregal's lines appear in the chatbox in #FFFF00 / #99FF99 and are voiced (wiki sound_id); "Battle of Forinthry"
 *       plays from the boss phase; the siege begins with a transcript siege line, not an invented broadcast; a Necromancy
 *       wielder hears his "If using Necromancy" taunts;</li>
 *   <li>the transcripts' pop-ups: the #0f0 nexus message at 100 combined kills and the unclaimed-loot warning on leaving are
 *       repeated in the compact centre pop-up (CS2 1211); the statue and Sofia answer in the transcripts' words.</li>
 * </ul>
 * O' rule: framework classes, ids and data plus the master acceptance's helpers; on master every scenario fails by name.
 */
public final class Native950BZemouregalVorkathAuthenticityAcceptance {
    static final String KEY = "zemouregal-vorkath";
    static final int VORKATH = 30690, ZEMOUREGAL = 30692, STATUE = 128574, STATUE_CHILD = 128575, MUSIC_ARCHIVE = 82315;
    static final List<Integer> TRANSITION_VOICES = Arrays.asList(56925, 56954, 56924);
    static final List<Integer> SIEGE_VOICES = Arrays.asList(56931, 56917, 56950);
    static final String[] TRANSITION_LINES = {"Oh for crying out loud, I'm not the target you dumb beast!", "You dare to resist me, you abomination?", "Obey your master, you dumb puppet."};
    static final String[] SIEGE_LINES = {"Rise, my loyal ones, and destroy this rathole!", "Make ready to bid this squalid hovel farewell!", "YES, all lesser beings shall quiver in my wrath!"};
    /** Transcript "If using Necromancy" and their wiki voice ids (File: pages, Bucket sound_id). */
    static final String[] NECROMANCY_LINES = {"I'll show you what a REAL necromancer can do, charlatan!", "You call yourself a Necromancer? Farcical!", "Your minions are laughable!", "When I strike you down, the power of the First Necromancer shall finally be mine!", "I see I owe you thanks for vanquishing Rasial, he stood in my way for too long!"};
    static final List<Integer> NECROMANCY_VOICES = Arrays.asList(56912, 56952, 56960, 56946, 56909);
    static final int DEATH_GUARD = 55502;
    static final String NEXUS_TEXT = "Congratulations! You've defeated Zemouregal 100 times. You've earned Zemouregal's Nexus. Claim your spoils from Sof\u00eda or the commemorative statue.";
    static final String UNCLAIMED_TEXT = "You have unclaimed loot to be collected from the commemorative statue.";
    static int checks;
    static final List<String> failed = new ArrayList<String>();

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("PASS scenario: " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("FAIL scenario: " + name + " -> " + t); t.printStackTrace(System.out); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true"); System.setProperty(Native950World.SPAWNS_PROPERTY, "true"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance(); world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-zv-auth-"));
            world.execute(() -> { run(world, store); return null; }).get(1800, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BZemouregalVorkathAuthenticityAcceptance: failed scenarios " + failed); System.exit(1); }
            System.out.println("PASS Native950BZemouregalVorkathAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Player p, int n) { Native950BZemouregalVorkathAcceptance.safe(p, n); }
    static int varp(Native950BossSeamAcceptance.Client a, int id) { return Native950BossInstanceWindowAcceptance.varp(a, id, 0); }
    static String line(String text) { return "<col=ffff00>Zemouregal</col>: <col=99ff99>" + text + "</col>"; }
    static String field(Player p, String name) { return Native950BZemouregalVorkathAcceptance.field(p, name); }
    static NPC npc(Player p, int id) { return Native950BZemouregalVorkathAcceptance.npc(p, id); }
    /** Phase 4: line Zemouregal's own cycle up so his next action is a basic attack (step 0 -> 1: Necromancy), now. */
    static void basic(Player p, Native950BossFight zf, Native950BZemouregalVorkathZemouregal zem) {
        zem.step = 0; zem.queued.clear(); zem.souls = 0; zem.pausedUntil = 0;
        zf.setNextAttack(0);
        safe(p, 1);
    }
    static boolean taunted(Native950BossSeamAcceptance.Client a) { for (String l : NECROMANCY_LINES) if (a.said(line(l))) return true; return false; }
    /** The text of every compact centre pop-up (RUNCLIENTSCRIPT 1211: string body, ints) since {@code from}. */
    static List<String> popups(Native950BossSeamAcceptance.Client a, int from) { return scriptStrings(a, 1211, from); }
    /** The string argument of every RUNCLIENTSCRIPT {@code script} call since {@code from} (110: the chatbox text prompt). */
    static List<String> scriptStrings(Native950BossSeamAcceptance.Client a, int script, int from) {
        List<String> out = new ArrayList<String>();
        for (int i = from; i < a.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = a.frames.get(i);
            if (f.kind != com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.RUNCLIENTSCRIPT) continue;
            java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(f.body);
            StringBuilder types = new StringBuilder(); byte t;
            while ((t = b.get()) != 0) types.append((char) t);
            String text = null;
            for (int k = types.length() - 1; k >= 0; k--) {
                char c = types.charAt(k);
                if (c == 's') { int start = b.position(); while (b.get() != 0) { } text = new String(f.body, start, b.position() - start - 1, java.nio.charset.Charset.forName("windows-1252")); }
                else if (c == 'l') b.getLong();
                else b.getInt();
            }
            if (b.remaining() >= 4 && b.getInt() == script && text != null) out.add(text);
        }
        return out;
    }
    /** Inspect on the statue and wait for the window (no Start). */
    static void inspect(Native950BossSeamAcceptance.Client a) {
        a.move(Native950BZemouregalVorkathAcceptance.TOWN_HALL);
        WorldObject statue = Native950BossSeamAcceptance.objectAt(STATUE, Native950BZemouregalVorkathAcceptance.STATUE_TILE);
        check(statue != null, "commemorative statue 128574 at 3310,3563");
        a.object(statue, 1, STATUE_CHILD); tick(3);
    }
    /**
     * Negative-control aid: when an earlier entry scenario failed and left no instance, enter by whatever route this build
     * offers (the window, or the old chat chooser: 8 story / 18 hard) so every later scenario fails on its own assertion.
     */
    static void ensure(Native950BossSeamAcceptance.Client c, boolean hard) {
        if (Native950BossInstances.of(c.player) != null) return;
        inspect(c);
        if (Native950BossInstanceWindow.isOpen(c.player)) {
            Native950BossInstanceWindowAcceptance.press(c, hard ? 4 : 109);
            Native950BossInstanceWindowAcceptance.startOpen(c); tick(3);
        } else if (c.player.getNative950Dialogues().isOpen(1188)) { Native950BZemouregalVorkathAcceptance.reply(c, hard ? 18 : 8); tick(3); }
        System.out.println("  (fallback entry for " + c.name + ": " + Native950BZemouregalVorkathAcceptance.describe(c.player) + ")");
    }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0)); world.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(world, "zvautha", 1, new int[]{3, 5, 7, 11}, Native950BZemouregalVorkathAcceptance.TOWN_HALL, content, store, bank);
        Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(world, "zvauthb", 2, new int[]{13, 17, 19, 23}, Native950BZemouregalVorkathAcceptance.TOWN_HALL, content, store, bank);
        try {
            Native950BZemouregalVorkathAcceptance.prepare(a.player); Native950BZemouregalVorkathAcceptance.prepare(b.player);

            scenario("entry: Inspect opens the 1591 window on struct 47892 (10 players, no spawn speed, Story mode row); the Hard box switches to 47893; Start builds hard mode", () -> {
                inspect(a);
                check(Native950BossInstanceWindow.isOpen(a.player) && Native950BossInstances.of(a.player) == null, "Inspect opens the instance window, no instance yet");
                check(varp(a, 5144) == 47892, "varp 5144 = struct 47892 \"Zemouregal & Vorkath\"");
                Native950BossInstanceWindowAcceptance.press(a, 29);
                check((Native950BossInstanceWindowAcceptance.settings(a) >>> 17 & 3) == 0, "no spawn speed selection (struct has no 3042)");
                Native950BossInstanceWindowAcceptance.press(a, 4);
                check(varp(a, 5144) == 47893, "the Hard mode box switches the window to struct 47893 \"(HM)\"");
                Native950BossInstanceWindowAcceptance.startOpen(a); tick(3);
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                check(s != null && KEY.equals(s.key()) && s.settings().hardMode && "HARD".equals(field(a.player, "mode")), "Start: the hard-mode battle " + Native950BZemouregalVorkathAcceptance.describe(a.player));
            });

            scenario("entry: the window's Story mode box starts story mode - never a practice battle", () -> {
                inspect(b);
                check(Native950BossInstanceWindow.isOpen(b.player), "the window is open for b");
                Native950BossInstanceWindowAcceptance.press(b, 109);
                check((Native950BossInstanceWindowAcceptance.settings(b) >>> 20 & 1) == 1, "the Story mode box (the window's practice row, label 8574) is ticked");
                Native950BossInstanceWindowAcceptance.startOpen(b); tick(3);
                Native950BossInstances.Session s = Native950BossInstances.of(b.player);
                check(s != null && KEY.equals(s.key()) && "STORY".equals(field(b.player, "mode")), "Story mode " + Native950BZemouregalVorkathAcceptance.describe(b.player));
                check(!s.settings().practice && s.battle() != null && !s.battle().practice(), "the story battle is not a practice battle");
            });

            scenario("siege: the gate starts the siege with one of Zemouregal's transcript siege lines (chat + voice), no invented broadcast", () -> {
                ensure(b, false);
                int from = b.frames.size();
                b.clearSaid();
                Native950BZemouregalVorkathAcceptance.begin(b);
                check("SIEGE".equals(field(b.player, "stage")), "story mode: the siege phase");
                boolean said = false;
                for (String l : SIEGE_LINES) said |= b.said(line(l));
                check(said, "a siege line in the chatbox: " + b.messages());
                boolean voiced = false;
                for (int v : Native950BRasialAuthenticityAcceptance.voices(b, from)) voiced |= SIEGE_VOICES.contains(v);
                check(voiced, "voiced (56931 / 56917 / 56950): " + Native950BRasialAuthenticityAcceptance.voices(b, from));
                check(!b.said("march on Fort Forinthry"), "no invented march broadcast");
            });

            scenario("HUD: Vorkath's linked bar (varps 11535/11536), \"Power: 75%\" (10947 = 75, 10948 = 100) and \"Battle of Forinthry\"", () -> {
                ensure(a, true);
                int from = a.frames.size();
                Native950BZemouregalVorkathAcceptance.begin(a);
                safe(a.player, 2);
                check("BOSS".equals(field(a.player, "stage")), "hard mode: straight to the boss phase");
                NPC v = npc(a.player, VORKATH);
                check(v != null && varp(a, 10946) == 49042, "boss bar struct 49042");
                check(varp(a, 11536) == v.getMaxHitpoints() * 10 && varp(a, 11535) == v.getHitpoints() * 10,
                    "Vorkath's bar: " + varp(a, 11535) + " / " + varp(a, 11536) + " = his " + v.getHitpoints() * 10 + " / " + v.getMaxHitpoints() * 10);
                check(varp(a, 10947) == 75 && varp(a, 10948) == 100, "Power: 75% (" + varp(a, 10947) + "/" + varp(a, 10948) + ")");
                check(Native950BRasialAuthenticityAcceptance.music(a, from).contains(MUSIC_ARCHIVE), "MUSIC 82315 \"Battle of Forinthry\": " + Native950BRasialAuthenticityAcceptance.music(a, from));
            });

            scenario("Empowerment: Vorkath's attacks put the debuff 49071 on the player with its stack count in varp 11534", () -> {
                int from = a.frames.size();
                a.move(Native950BZemouregalVorkathAcceptance.mapped(a.player, 1213, 2186));
                safe(a.player, 12);
                int stacks = Native950BZemouregalVorkathAcceptance.intField(a.player, "empowerment");
                check(stacks > 0, "Vorkath stacked Zemouregal's Empowerment: " + stacks);
                check(Native950BRasialAuthenticityAcceptance.hasScript(a, 10624, from, 49071, 1), "debuff bar entry 10624(49071, 1)");
                check(varp(a, 11534) == stacks, "varp 11534 carries the stack count " + varp(a, 11534) + " = " + stacks);
            });

            scenario("phase 2: the power counter steps to 100 %, Zemouregal's transition line in the chatbox (#FFFF00/#99FF99) and voiced", () -> {
                NPC v = npc(a.player, VORKATH);
                int from = a.frames.size();
                a.clearSaid();
                v.setHitpoints(v.getMaxHitpoints() * 74 / 100);
                safe(a.player, 3);
                check("2".equals(field(a.player, "phase")), "phase 2");
                check(varp(a, 10947) == 100, "Power: 100% (" + varp(a, 10947) + ")");
                boolean said = false;
                for (String l : TRANSITION_LINES) said |= a.said(line(l));
                check(said, "a transition line in the chatbox: " + a.messages());
                boolean voiced = false;
                for (int id : Native950BRasialAuthenticityAcceptance.voices(a, from)) voiced |= TRANSITION_VOICES.contains(id);
                check(voiced, "voiced (56925 / 56954 / 56924): " + Native950BRasialAuthenticityAcceptance.voices(a, from));
                check(varp(a, 11535) < varp(a, 11536), "Vorkath's bar shows his lost life points: " + varp(a, 11535) + " / " + varp(a, 11536));
            });

            scenario("phase 4: Vorkath's bar is hidden (varps 11535/11536 = -1) once he flies off", () -> {
                NPC v = npc(a.player, VORKATH);
                v.setHitpoints(v.getMaxHitpoints() * 49 / 100);
                safe(a.player, 3);
                v = npc(a.player, VORKATH);
                v.setHitpoints(1);
                world.nativeCombat().abilityHit(a.player, v, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
                safe(a.player, 12);
                check("true".equals(field(a.player, "vorkathGone")) && npc(a.player, VORKATH) == null, "Vorkath flew off " + Native950BZemouregalVorkathAcceptance.describe(a.player));
                check(varp(a, 11535) == -1 && varp(a, 11536) == -1, "his bar is hidden: " + varp(a, 11535) + " / " + varp(a, 11536));
            });

            scenario("If using Necromancy: Zemouregal's basic attack on a Necromancy wielder carries a transcript Necromancy taunt (chat + voice); a bow user hears none", () -> {
                Native950BossBattle battle = Native950BossInstances.of(a.player).battle();
                NPC z = npc(a.player, ZEMOUREGAL);
                Native950BossFight zf = battle.fight(z);
                Native950BZemouregalVorkathZemouregal zem = (Native950BZemouregalVorkathZemouregal) zf.encounter();
                placement: for (int radius = 4; radius <= 7; radius++) for (int[] d : new int[][]{{1,0},{-1,0},{0,1},{0,-1},{1,1},{-1,-1},{1,-1},{-1,1}}) {
                    WorldTile at = new WorldTile(z.getX() + d[0] * radius, z.getY() + d[1] * radius, z.getPlane());
                    if (!battle.arena().contains(at) || !Native950BossAreas.floorFree(at, 1) || !z.clipedProjectile(at, false)) continue;
                    a.move(at); safe(a.player, 1);
                    if (zf.lineOfSight(a.player, 8)) break placement;
                }
                check(zf.lineOfSight(a.player, 8), "a stands in Zemouregal's attack range");
                a.clearSaid(); int from = a.frames.size();
                basic(a.player, zf, zem);
                check(!taunted(a), "a shortbow user hears no Necromancy taunt: " + a.messages());
                check(Native950CombatStyles.classify(Native950CacheItems.definition(DEATH_GUARD)) == Native950CombatStyles.NECROMANCY, "Death guard 55502 is a Necromancy weapon (item param 8898)");
                a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, new com.rs.game.item.Item(DEATH_GUARD));
                a.clearSaid(); from = a.frames.size();
                basic(a.player, zf, zem);
                check(taunted(a), "a Necromancy taunt in the chatbox (#FFFF00 / #99FF99): " + a.messages());
                boolean voiced = false;
                for (int v : Native950BRasialAuthenticityAcceptance.voices(a, from)) voiced |= NECROMANCY_VOICES.contains(v);
                check(voiced, "voiced (56912 / 56952 / 56960 / 56946 / 56909): " + Native950BRasialAuthenticityAcceptance.voices(a, from));
                a.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, new com.rs.game.item.Item(861));
            });

            scenario("100 combined kills: the #0f0 nexus message is repeated in a #0f0 pop-up (CS2 1211)", () -> {
                while (Native950BZemouregalVorkathRewards.combinedKills(a.player) < 99) Native950BossKillCount.record(a.player, Native950BossKey.of(KEY), true, -1);
                check(Native950BZemouregalVorkathRewards.combinedKills(a.player) == 99, "setup: 99 combined kills");
                NPC z = npc(a.player, ZEMOUREGAL);
                a.clearSaid(); int from = a.frames.size();
                z.setHitpoints(1);
                world.nativeCombat().abilityHit(a.player, z, 100, false, Hit.HitLook.RANGE_DAMAGE, 1);
                safe(a.player, 4);
                check("DONE".equals(field(a.player, "stage")), "Zemouregal falls: " + Native950BZemouregalVorkathAcceptance.describe(a.player));
                String earned = "<col=00ff00>" + NEXUS_TEXT + "</col>";
                check(a.said(earned), "the #0f0 game message: " + a.messages());
                check(popups(a, from).contains(earned), "repeated in a #0f0 pop-up: " + popups(a, from));
            });

            scenario("Sofia's Quick leave with unclaimed loot: the #EB2F2F message is repeated in a pop-up", () -> {
                NPC sofia = npc(a.player, Native950BZemouregalVorkathAcceptance.SOFIA);
                check(sofia != null && Native950BZemouregalVorkathRewards.unclaimed(a.player), "Sofia stands in the arena and the spoils are unclaimed");
                a.clearSaid(); int from = a.frames.size();
                a.npc(sofia, 4);
                for (int i = 0; i < 20 && Native950BossInstances.of(a.player) != null; i++) safe(a.player, 1);   // walks to her first
                check(Native950BossInstances.of(a.player) == null, "Quick leave leaves the battle");
                check(a.said("<col=eb2f2f>" + UNCLAIMED_TEXT + "</col>"), "the #EB2F2F game message: " + a.messages());
                check(popups(a, from).contains(UNCLAIMED_TEXT), "repeated in a pop-up: " + popups(a, from));
            });

            Native950BossSeamAcceptance.Client c = new Native950BossSeamAcceptance.Client(world, "zvauthc", 3, new int[]{29, 31, 37, 41}, Native950BZemouregalVorkathAcceptance.TOWN_HALL, content, store, bank);
            scenario("statue transcript: \"Claim your loot before continuing.\", \"You find a casket next to the statue.\", \"You do not have a battle to rejoin.\"", () -> {
                Native950BossInstances.leave(b.player); tick(3);
                check(Native950BossRewardContainers.deposit(b.player, KEY, java.util.Collections.singletonList(new com.rs.game.item.Item(56071, 1))), "setup: an unclaimed normal casket");
                b.clearSaid();
                inspect(b);
                check(b.said("Claim your loot before continuing.") && Native950BossInstances.of(b.player) == null, "Inspect with unclaimed loot: " + b.messages());
                WorldObject statue = Native950BossSeamAcceptance.objectAt(STATUE, Native950BZemouregalVorkathAcceptance.STATUE_TILE);
                b.object(statue, 3, STATUE_CHILD); tick(3);
                check(b.count("Claim your loot before continuing.") == 2 && Native950BossInstances.of(b.player) == null, "Rejoin with unclaimed loot: the same line");
                b.object(statue, 4, STATUE_CHILD); tick(3);
                check(b.said("You find a casket next to the statue.") && b.player.getInventory().containsItem(56071, 1), "statue Claim loot: \"You find a casket next to the statue.\" " + b.messages());
                c.move(Native950BZemouregalVorkathAcceptance.TOWN_HALL);
                c.object(statue, 3, STATUE_CHILD); tick(3);
                check(c.said("You do not have a battle to rejoin."), "Rejoin without a battle: " + c.messages());
            });

            scenario("statue Join instance: \"Enter the name of a player in a battle you wish to join.\"; a name without a battle: \"That player is offline, or has privacy mode enabled.\"", () -> {
                WorldObject statue = Native950BossSeamAcceptance.objectAt(STATUE, Native950BZemouregalVorkathAcceptance.STATUE_TILE);
                c.move(Native950BZemouregalVorkathAcceptance.TOWN_HALL);
                c.clearSaid(); int from = c.frames.size();
                c.object(statue, 2, STATUE_CHILD); tick(3);
                check(scriptStrings(c, 110, from).contains("Enter the name of a player in a battle you wish to join."), "the transcript's join prompt: " + scriptStrings(c, 110, from));
                c.text("zvnobody"); tick(3);
                check(c.said("That player is offline, or has privacy mode enabled.") && Native950BossInstances.of(c.player) == null, "a name without a battle: " + c.messages());
            });

            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("after the Zemouregal & Vorkath authenticity checks"); b.healthy("story player"); c.healthy("statue player");
            world.releaseForTest(c.session); c.released = true;
        } finally {
            for (Native950BossSeamAcceptance.Client x : new Native950BossSeamAcceptance.Client[]{a, b}) { world.releaseForTest(x.session); x.released = true; }
        }
    }
}
