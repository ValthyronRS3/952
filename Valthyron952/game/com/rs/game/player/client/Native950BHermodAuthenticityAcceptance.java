package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * BOSSAUTH citadel: Hermod, the Spirit of War - the authenticity fixes on the wire (evidence in
 * temp/bossauth/status/citadel-report.md): "The Spirit of War" (track 1572) plays in his instance; melee, ranged and magic
 * hits show the "Immune" hitsplat ("Immune will appear when hits land", Strategies rev 37163991; hitmark 324 = "Immune" text,
 * no symbol); his smash lines also appear in the chatbox as "Hermod: <line>" in #893143 / #9f9 (Transcript rev 36235842).
 * O' rule: framework classes, ids and data only; on master every scenario fails by name.
 */
public final class Native950BHermodAuthenticityAcceptance {
    static final String KEY = "hermod";
    static final int HERMOD = 30163, DOORWAY = 127142, MUSIC_ARCHIVE = 81806;
    static final WorldTile DOOR = new WorldTile(861, 1745, 1), OUTSIDE = new WorldTile(864, 1743, 1), BEFORE = new WorldTile(864, 1744, 1);
    static final String[] FIRST_LINES = {"Grrr..", "Ooorh!", "Pr..arf!"};
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static Native950BossSeamAcceptance.Client a;

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); System.out.println("ok " + checks + " " + why); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        try { body.run(); System.out.println("PASS scenario: " + name); }
        catch (Throwable t) { failed.add(name); System.out.println("FAIL scenario: " + name + " -> " + t); t.printStackTrace(System.out); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.3));
            Native950World world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-hermod-auth-"));
            world.execute(() -> { run(world, store); return null; }).get(1200, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BHermodAuthenticityAcceptance: failed scenarios " + failed); System.exit(1); }
            System.out.println("PASS Native950BHermodAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void healed(int n) { for (int i = 0; i < n; i++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); } }
    static String describe() { Native950BossModule m = Native950BossRegistry.module(KEY); return m == null ? "no module" : m.describe(a.player); }
    static int step() { Matcher m = Pattern.compile("step (\\d+)").matcher(describe()); return m.find() ? Integer.parseInt(m.group(1)) : -1; }
    static NPC hermod(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || s.battle() == null || s.battle().closed()) return null;
        for (NPC n : s.battle().npcs()) if (n.getId() == HERMOD && !n.isDead() && !n.hasFinished()) return n;
        return null;
    }

    static void run(Native950World world, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "hermodauth", 1, new int[]{61, 67, 71, 73}, OUTSIDE, content, store, bank);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try {
            for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(a.player, skill, 99);
            a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277));
            a.player.getAppearence().generateAppearenceData();
            a.player.getCombatDefinitions().setAutoRetaliate(false);

            scenario("music: \"The Spirit of War\" (track 1572, archive 81806) plays in Hermod's instance", () -> {
                a.move(BEFORE);
                WorldObject door = Native950BossSeamAcceptance.objectAt(DOORWAY, DOOR);
                check(door != null, "Chamber doorway 127142");
                a.object(door, 1, DOORWAY); tick(3);
                if (a.player.getNative950Dialogues().isOpen(1188)) { Native950BRasialAuthenticityAcceptance.reply(a, 8); tick(4); }
                int from = a.frames.size();
                Native950BossInstanceWindowAcceptance.startOpen(a); tick(5);
                Native950BossInstances.Session s = Native950BossInstances.of(a.player);
                check(s != null && KEY.equals(s.key()), "Hermod's instance");
                healed(2);
                check(Native950BRasialAuthenticityAcceptance.music(a, from).contains(MUSIC_ARCHIVE), "MUSIC archive 81806 \"The Spirit of War\": " + Native950BRasialAuthenticityAcceptance.music(a, from));
            });

            scenario("immune: melee, ranged and magic hits show the \"Immune\" hitsplat (hitmark 324), Necromancy lands", () -> {
                NPC h = hermod(a.player);
                check(h != null, "Hermod present");
                Hit.HitLook[] looks = {Hit.HitLook.MELEE_DAMAGE, Hit.HitLook.RANGE_DAMAGE, Hit.HitLook.MAGIC_DAMAGE};
                for (int style = 0; style < 3; style++) {
                    int before = h.getHitpoints();
                    world.nativeCombat().abilityHit(a.player, h, 100, false, looks[style], style);
                    List<Integer> marks = Native950BRasialAuthenticityAcceptance.hitmarks(h, a.player);
                    check(h.getHitpoints() == before && marks.contains(324), "style " + style + ": 0 damage shown as the Immune hitmark 324 " + marks);
                    healed(1);
                }
                world.nativeCombat().abilityHit(a.player, h, 100, false, Hit.HitLook.MAGIC_DAMAGE, Native950CombatStyles.NECROMANCY);
                List<Integer> marks = Native950BRasialAuthenticityAcceptance.hitmarks(h, a.player);
                check(!marks.contains(324) && !marks.isEmpty(), "Necromancy is not Immune: " + marks);
                healed(1);
                world.nativeCombat().cancelAttack(a.player);
            });

            scenario("smash lines: overhead and in the chatbox as \"Hermod: <line>\" in #893143 / #9f9", () -> {
                a.clearSaid();
                for (int i = 0; i < 80 && step() < 5; i++) healed(1);
                check(step() >= 5, "Hermod reached his first smash (rotation step 4): " + describe());
                healed(2);
                boolean said = false;
                for (String first : FIRST_LINES) said |= a.said("<col=893143>Hermod</col>: <col=99ff99>" + first + "</col>");
                check(said, "a transcript smash line in the chatbox: " + a.messages());
            });

            check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
            a.healthy("after Hermod's authenticity checks");
        } finally {
            world.releaseForTest(a.session);
            a.released = true;
        }
    }
}
