package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Native950InstanceRegion;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * BOSSAUTH sanctum: The Barrows: Rise of the Six authenticity acceptance - real encrypted sessions, real ticks, boss RNG
 * pinned per scenario. Every check reads only state master also has (the brothers' mode/special/side fields, positions,
 * the decoded wire), so on master each scenario fails by name. Wiki: The Barrows: Rise of the Six rev 37152307,
 * /Strategies rev 37017021; the 950 boss-guide structs 30581-30608; cache locs 88087/88089/87993 and interface 312.
 */
public final class Native950BRiseOfTheSixAuthenticityAcceptance {
    static int checks;
    static final Map<String, String> FAILED = new LinkedHashMap<String, String>();
    static void check(boolean v, String why) { if (!v) throw new AssertionError(why); System.out.println("ok " + (++checks) + " " + why); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    interface Body { void run() throws Exception; }
    /** Optional second argument: run only the scenarios whose name contains it (iteration aid). */
    static String only;
    static void scenario(String name, Body body) {
        if (only != null && !name.contains(only)) return;
        System.out.println("== scenario: " + name);
        try { body.run(); System.out.println("ok scenario: " + name); }
        catch (Throwable t) { t.printStackTrace(System.out); FAILED.put(name, String.valueOf(t)); System.out.println("FAIL scenario: " + name + " -> " + t); }
        finally { try { leave(); } catch (Throwable ignored) { } }
    }

    /** MUSIC frames (950 native 107: the index-40 archive as a plain big-endian int first) written since frame {@code from}. */
    static List<Integer> music(int from) {
        List<Integer> out = new ArrayList<Integer>();
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind == ServerPacket.MUSIC && frame.body.length >= 4)
                out.add(((frame.body[0] & 255) << 24) | ((frame.body[1] & 255) << 16) | ((frame.body[2] & 255) << 8) | (frame.body[3] & 255));
        }
        return out;
    }

    /** A headbar in an NPC_INFO hit block since frame {@code from}: {bars=1, id, cycle 0, delay 0, fill+128, no size}; fill -1 = any. */
    static boolean headbar(int from, int bar, int fill) {
        for (int f = from; f < a.frames.size(); f++) {
            Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
            if (frame.kind != ServerPacket.NPC_INFO) continue;
            byte[] b = frame.body;
            for (int i = 0; i + 5 < b.length; i++)
                if (b[i] == 1 && b[i + 1] == (byte) bar && b[i + 2] == 0 && b[i + 3] == 0 && b[i + 5] == 0 && (fill < 0 || b[i + 4] == (byte) (fill + 128))) return true;
        }
        return false;
    }

    static Native950World world;
    static Native950BossSeamAcceptance.Client a;
    static Native950BRiseOfTheSix module;

    public static void main(String[] args) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            only = args.length > 1 ? args[1] : null;
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            world = Native950World.getInstance();
            world.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-rots-auth-"));
            world.execute(() -> { run(store); return null; }).get(900, TimeUnit.SECONDS);
            if (!FAILED.isEmpty()) { System.out.println("FAIL Native950BRiseOfTheSixAuthenticityAcceptance: " + FAILED.size() + " scenario(s) " + FAILED.keySet()); System.exit(1); }
            System.out.println("PASS Native950BRiseOfTheSixAuthenticityAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void run(Native950SaveStore store) throws Exception {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(.2));
        module = (Native950BRiseOfTheSix) Native950BossRegistry.module("rise-of-the-six");
        check(module != null, "RotS module registered");
        module.verifyCacheBindings();
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC banker = NPC.createNative950Diagnostic(394, new WorldTile(3217, 3257, 0));
        world.addAuthoredNpc(banker, null, 0);
        a = new Native950BossSeamAcceptance.Client(world, "rotsauth", 1, new int[]{41, 3, 7, 11}, module.portalDestination(), content, store, banker);
        Player p = a.player;
        for (int skill : new int[]{Skills.RANGE, Skills.ATTACK, Skills.STRENGTH, Skills.HITPOINTS, Skills.DEFENCE, Skills.PRAYER, Skills.MAGIC})
            Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277));
        p.getAppearence().generateAppearenceData();
        p.getCombatDefinitions().setAutoRetaliate(false);
        // player hits are pinned (accurate, enough to finish a 10-HP brother); the brothers' RNG is pinned per scenario
        world.nativeCombat().rollsForTest(new Native950MeleeCombat.Rolls() { public boolean accurate(long attack, long defence) { return true; } public int damage(int max) { return 10000; } public double round() { return 0; } });
        tick(3);

        scenario("attacks.tsv carries the wiki numbers", () -> {
            Native950BossAttacks t = Native950BossAttacks.load("rise-of-the-six");
            Object[][] expected = {{"meleeAutoMax", 1296}, {"rangedAutoMax", 864}, {"magicAutoMax", 864}, {"dharokMax", 3150}, {"meleeAutoTicks", 5},
                {"rangedMagicAutoTicks", 2}, {"defeatHeal", 5000}, {"reviveLifePoints", 25000}, {"reviveTicks", 50}, {"hurricaneMax", 2500},
                {"hurricaneTicks", 10}, {"turretMax", 1500}, {"turretRange", 3}, {"wallSlamMax", 3000}, {"throwMax", 2500}, {"bombardMax", 2000},
                {"dashExplosionMin", 4800}, {"dashExplosionMax", 8000}, {"portalEntryStep", 500}, {"portalEntryCap", 1500}, {"pitMax", 400},
                {"pitHeal", 500}, {"impaleMin", 400}, {"impaleMax", 500}, {"impaleRip", 1000}, {"whackHit", 250}, {"greatestAxeTicks", 17},
                {"deathcopterWindowTicks", 33}, {"escapeTicks", 50}, {"gasMax", 1200}, {"collapseMax", 1200}, {"flightPercent", 90}, {"maxPlayers", 4}};
            for (Object[] e : expected) check(t.constant((String) e[0]) == (Integer) e[1], "attacks.tsv " + e[0] + " = " + e[1]);
        });

        scenario("the Well's Jump in opens the instance window for struct 24181 (Shadow realm); Start pays one totem", () -> {
            a.move(new WorldTile(3541, 3311, 0)); tick(2);
            WorldObject well = Native950BossSeamAcceptance.objectAt(87997, new WorldTile(3542, 3311, 0));
            check(well != null, "the Well (87997) at 3542,3311");
            int mark = a.frames.size();
            a.give(30004, 1);
            int totems = a.player.getInventory().items.getNumberOf(30004);
            a.object(well, 1, 87997); tick(4);
            check(Native950BossInstanceWindow.isOpen(a.player) && Native950BossInstanceWindowAcceptance.varp(a, 5144, mark) == 24181, "Jump in mounts the instance window 1591 on instance struct 24181 (varp 5144)");
            a.clearSaid();
            Native950BossInstanceWindowAcceptance.startSolo(a); tick(4);
            check(module.of(a.player) != null && a.player.getInventory().items.getNumberOf(30004) == totems - 1, "Start creates the encounter and consumes one Barrows totem");
            check(a.said("Welcome to your session against: Shadow realm."), "the session line names the struct (\"Shadow realm\")");
        });

        scenario("the dungeon plays The Price is Wight", () -> {
            int mark = a.frames.size();
            Native950RotsRun run = fight(.2);
            check(music(mark).contains(1880), "the tunnel and the arena play The Price is Wight (track 1208, archive 1880): " + music(mark));
        });

        scenario("a revived melee brother spins on his next attack, not on revival", () -> {
            Native950RotsRun run = fight(.2);
            Native950RotsEncounter dharok = run.actors[1];
            for (Native950RotsEncounter x : run.actors) x.npc.setHitpoints(4000);
            defeat(dharok);
            check((run.defeated & 2) != 0, "Dharok defeated");
            for (int n = 0; n < 52 && run.defeated != 0; n++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); }
            check(run.defeated == 0 && dharok.npc.getId() == 18540, "30 seconds later the shadow bond revives Dharok");
            check(dharok.npc.getHitpoints() * 10 == 25000, "revived with 25,000 life points");
            check(dharok.mode != 1, "Dharok does not spin on the revival tick (mode " + dharok.mode + ")");
            WorldTile next = Native950BossSeamAcceptance.nearestFree(new WorldTile(dharok.npc.getX() - 1, dharok.npc.getY(), dharok.npc.getPlane()));
            a.move(next);
            dharok.fight().setTarget(a.player); dharok.fight().setNextAttack(0);
            boolean spun = false;
            for (int n = 0; n < 6 && !spun; n++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); spun = dharok.mode == 1; }
            check(spun, "his next attack is the Hurricane spin");
        });

        scenario("Throw stalls the next special attack in line", () -> {
            Native950RotsRun run = fight(.1);                                   // every chance roll succeeds: Karil is thrown
            Native950RotsEncounter karil = run.actors[3];
            karil.special = 1; karil.attacks = 4; karil.mode = 0;
            WorldTile near = Native950BossSeamAcceptance.nearestFree(new WorldTile(karil.npc.getX() - 2, karil.npc.getY(), karil.npc.getPlane()));
            a.move(near);
            WorldTile before = new WorldTile(karil.npc);
            karil.fight().setTarget(a.player); karil.fight().setNextAttack(0);
            for (int n = 0; n < 4 && karil.attacks != 0; n++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); }
            check(karil.attacks == 0, "Karil reached his special");
            tick(1);
            check(karil.special == 1 && karil.mode == 0, "the Throw took the special's place and Bombard stays next in line (special " + karil.special + ", mode " + karil.mode + ")");
            check(!karil.npc.matches(before), "Karil was tossed to a nearby tile");
        });

        scenario("Guthan's third special throws Ahrim, Karil or Verac", () -> {
            Native950RotsRun run = fight(.2);
            Native950RotsEncounter guthan = run.actors[2];
            Map<Integer, WorldTile> before = new LinkedHashMap<Integer, WorldTile>();
            for (int o : new int[]{0, 3, 5}) before.put(o, new WorldTile(run.actors[o].npc));
            guthan.special = 2; guthan.attacks = 4; guthan.mode = 0;
            WorldTile next = Native950BossSeamAcceptance.nearestFree(new WorldTile(guthan.npc.getX() - 1, guthan.npc.getY(), guthan.npc.getPlane()));
            a.move(next);
            guthan.fight().setTarget(a.player); guthan.fight().setNextAttack(0);
            for (int n = 0; n < 4 && guthan.attacks != 0; n++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); }
            check(guthan.attacks == 0, "Guthan reached his third special");
            // SKILLS15 coordinator-triage: the brothers may walk during the four attack ticks (the fight runs on the live map and movement),
            // so the "where the thrown brother stood" tiles are taken right before the special tick, not at the scenario start - the
            // thrower teleports to the tile the thrown brother held at the throw (Native950RotsEncounter.thrownByPartner). Same assertion.
            for (int o : new int[]{0, 3, 5}) before.put(o, new WorldTile(run.actors[o].npc));
            tick(1);
            int thrown = -1;
            for (Map.Entry<Integer, WorldTile> e : before.entrySet()) if (!run.actors[e.getKey()].npc.matches(e.getValue())) thrown = e.getKey();
            check(thrown >= 0, "one of Ahrim, Karil and Verac was thrown");
            check(guthan.npc.matches(before.get(thrown)), "Guthan Surged over to where the thrown brother stood");
        });

        scenario("Turret of Fire / Lightning Conductor: the first spinner takes the north spot", () -> {
            Native950RotsRun run = fight(.2);
            Native950RotsEncounter karil = run.actors[3], ahrim = run.actors[0];
            karil.spin(karil.fight(), 15, true); tick(1);
            WorldTile k = run.normal(karil.npc);
            check(k.getY() == 5912, "Karil, spinning first, takes the northern spot (" + k + ")");
            ahrim.spin(ahrim.fight(), 15, true); tick(1);
            WorldTile h = run.normal(ahrim.npc);
            check(ahrim.side != karil.side || h.getY() == 5904, "Ahrim, spinning second on the same side, takes the southern spot (" + h + ")");
        });

        scenario("Ahrim: Shadow Pits (Teleport/normal) at random, then the one not used", () -> {
            Native950RotsRun run = fight(.6);                                   // chance(.5) is false: the normal pit comes first
            Native950RotsEncounter ahrim = run.actors[0];
            WorldTile near = Native950BossSeamAcceptance.nearestFree(new WorldTile(ahrim.npc.getX() - 2, ahrim.npc.getY(), ahrim.npc.getPlane()));
            a.move(near);
            ahrim.special = 1; ahrim.attacks = 4; ahrim.mode = 0;
            int pits = run.pits.size();
            ahrim.fight().setTarget(a.player); ahrim.fight().setNextAttack(0);
            for (int n = 0; n < 4 && ahrim.attacks != 0; n++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); }
            check(ahrim.attacks == 0 && ahrim.mode == 0 && run.pits.size() == pits + 1, "the second special is the normal Shadow Pit this time (mode " + ahrim.mode + ", pits " + pits + " -> " + run.pits.size() + ")");
            ahrim.attacks = 4; ahrim.fight().setTarget(a.player); ahrim.fight().setNextAttack(0);
            int jump = a.frames.size();
            for (int n = 0; n < 6 && ahrim.attacks != 0; n++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); }
            check(ahrim.mode == 8, "the third special is the other variant: the Telejump to the pillar (mode " + ahrim.mode + ")");
            check(npcSeq(jump, 21917) && npcSpot(jump, 2873), "the Telejump plays 21917 with spot 2873 (guide 30584)");
        });

        scenario("no empowerment hop while Karil is Shadow Dashing", () -> {
            Native950RotsRun run = fight(.2);
            Native950RotsEncounter karil = run.actors[3];
            int side = run.actors[0].side;
            karil.mode = 9; karil.dashes = 0; karil.until = Long.MAX_VALUE;
            WorldTile other = run.tile(new WorldTile(side == 0 ? 2338 : 2321, 5907, 0));
            a.move(other);
            tick(3);
            boolean stayed = true; for (Native950RotsEncounter x : run.actors) if (x != karil && x.side == 1 - side) stayed = false;
            check(stayed, "the brothers do not hop while Karil is dashing");
            karil.clear();
            tick(3);
            boolean hopped = true; for (Native950RotsEncounter x : run.actors) if (x.side != 1 - side) hopped = false;
            check(hopped, "once the dash ends they hop to the occupied side");
        });

        scenario("Shadow Drag: random health trigger, no invented chat line", () -> {
            Native950RotsRun run = fight(.2);
            Native950RotsEncounter dragger = run.actors[run.dragBrother];
            a.clearSaid();
            dragger.npc.setHitpoints(dragger.npc.getMaxHitpoints() * 45 / 100);
            tick(2);
            check(!run.shadow, "45 % is above this attempt's random trigger (scripted draw 32 %): no drag yet");
            dragger.npc.setHitpoints(dragger.npc.getMaxHitpoints() * 30 / 100);
            tick(2);
            check(run.shadow, "below the trigger the team is dragged into the Shadow Realm");
            check(!a.said("drag you into the Shadow Realm"), "no chat line the wiki does not have");
        });

        scenario("auto-attacks play each brother's sequence", () -> {
            Native950RotsRun run = fight(.2);
            // Ahrim 18288, Dharok 37373, Guthan 37379, Karil 18232, Torag 37369, Verac 37369 (see Native950RotsEncounter AUTO_SEQ)
            int[] expected = {18288, 37373, 37379, 18232, 37369, 37369};
            for (Native950RotsEncounter x : run.actors) {
                boolean ranged = x.ordinal == 0 || x.ordinal == 3;
                a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(x.npc.getX() - (ranged ? 3 : 1), x.npc.getY(), x.npc.getPlane())));
                int mark = a.frames.size();
                x.clear(); x.attacks = 0; x.fight().setTarget(a.player); x.fight().setNextAttack(0);
                boolean seen = false;
                for (int n = 0; n < 4 && !seen; n++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); seen = npcSeq(mark, expected[x.ordinal]); }
                check(seen && x.attacks == 1, Native950RotsRun.NAMES[x.ordinal] + "'s auto-attack plays sequence " + expected[x.ordinal] + " (attacks " + x.attacks + ")");
                x.clear(); x.fight().setNextAttack(100000);
            }
        });

        scenario("specials play the boss-guide sequences and spots", () -> {
            Native950RotsRun run = fight(.2);
            Native950RotsEncounter dharok = run.actors[1], guthan = run.actors[2], karil = run.actors[3], torag = run.actors[4], verac = run.actors[5];
            // Greatest Axe (guide 30588): 21940 + 4406
            int mark = special(dharok, 1);
            check(dharok.mode == 2 && npcSeq(mark, 21940) && npcSpot(mark, 4406), "Greatest Axe: Dharok plays 21940 with spot 4406");
            dharok.clear();
            // Hurricane (guide 30590): 21941 + 4415, replayed every tick while he spins
            mark = special(dharok, 0);
            check(dharok.mode == 1 && npcSeq(mark, 21941) && npcSpot(mark, 4415), "Hurricane: Dharok plays 21941 with spot 4415");
            int again = a.frames.size(); tick(1);
            check(dharok.mode == 1 && npcSeq(again, 21941), "the Hurricane spin loops (21941 again the next tick)");
            dharok.clear(); tick(1);
            // Wall Slam (guide 30589): 21948; he lands on the area the player was in, 4 ticks later (the slam sound at 3.8 ticks)
            mark = special(dharok, 2);
            WorldTile slammed = new WorldTile(a.player);
            check(dharok.mode == 7 && npcSeq(mark, 21948), "Wall Slam: Dharok plays 21948");
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(slammed.getX() - 4, slammed.getY(), slammed.getPlane())));
            for (int n = 0; n < 5 && dharok.mode == 7; n++) tick(1);
            tick(1);                                              // a scripted teleport lands on the next movement pass
            check(dharok.mode == 0 && dharok.npc.matches(slammed), "Dharok slams down on the area the player was in (" + new WorldTile(dharok.npc) + " vs " + slammed + ", refusals " + run.battle.refusalReasons() + ")");
            dharok.fight().setNextAttack(100000);
            // Lightning Conductor (guide 30597): 21911 + 4408, replayed every 4 ticks
            mark = special(karil, 0);
            check(karil.mode == 1 && npcSeq(mark, 21911) && npcSpot(mark, 4408), "Lightning Conductor: Karil plays 21911 with spot 4408");
            again = a.frames.size(); tick(4);
            check(karil.mode == 1 && npcSeq(again, 21911), "the Lightning Conductor spin loops (21911 again after 4 ticks)");
            karil.clear(); tick(1);
            // Bombard (guide 30598): 18224 + 4410 on Karil
            mark = special(karil, 1);
            check(karil.mode == 8 && npcSeq(mark, 18224) && npcSpot(mark, 4410), "Bombard: Karil plays 18224 with spot 4410 on the pillar");
            karil.clear(); karil.fight().setNextAttack(100000); tick(1);
            // Portal Dash (guide 30596): each dash plays 21917 + 4414 on Karil
            mark = special(karil, 2);
            for (int n = 0; n < 2 && run.clouds.isEmpty(); n++) tick(1);
            check(karil.mode == 9 && !run.clouds.isEmpty() && npcSeq(mark, 21917) && npcSpot(mark, 4414), "Portal Dash: Karil dashes with 21917 and spot 4414, leaving a shadow cloud");
            karil.clear(); karil.fight().setNextAttack(100000); tick(1);
            // Whack (guide 30603): 21935, replayed while the player is pinned
            mark = special(torag, 1);
            check(torag.mode == 3 && npcSeq(mark, 21935), "Whack: Torag plays 21935");
            again = a.frames.size(); tick(2);
            check(torag.mode == 3 && npcSeq(again, 21935), "Torag keeps pummelling (21935 again 2 ticks later)");
            torag.clear(); torag.fight().setNextAttack(100000); tick(1);
            // Impale (guide 30592): 21944, and Guthan is spearless (18542) only after the throw
            mark = special(guthan, 1);
            check(guthan.mode == 4 && npcSeq(mark, 21944) && guthan.npc.getId() == 18541, "Impale: Guthan plays 21944 and still holds the spear on the throw tick");
            a.player.setNextWorldTile(Native950BossSeamAcceptance.nearestFree(new WorldTile(guthan.npc.getX() - 4, guthan.npc.getY(), guthan.npc.getPlane())));
            tick(1);
            check(guthan.mode == 4 && guthan.npc.getId() == 18542, "the spear has left his hands the next tick (18542, mode " + guthan.mode + ")");
            guthan.clear(); guthan.fight().transform(18541, true); guthan.fight().setNextAttack(100000); tick(1);
            // Deathcopter (guide 30607): with an idle Guthan or Torag on his side, Verac takes to the air spinning 21942
            mark = special(verac, 0);
            for (int n = 0; n < 2 && verac.mode != 1; n++) tick(1);
            check(verac.mode == 1 && npcSeq(mark, 21942) && !npcSeq(mark, 21941), "Deathcopter: Verac tracks with 21942 (not the Hurricane)");
            verac.clear(); verac.fight().setNextAttack(100000); tick(1);
            // Throw (guide 30594): Guthan Surges over (spot 3537) and throws (21929); the thrown brother flies (21930)
            mark = special(guthan, 2);
            check(npcSeq(mark, 21929) && npcSpot(mark, 3537) && npcSeq(mark, 21930), "Throw: Guthan surges (3537) and throws (21929); the thrown brother plays 21930");
        });

        scenario("Ahrim's Flight concludes: he comes down after flightTicks", () -> {
            Native950RotsRun run = fight(.2);
            Native950RotsEncounter ahrim = run.actors[0];
            int flightTicks = Native950BossAttacks.load("rise-of-the-six").constant("flightTicks");
            int mark = a.frames.size();
            ahrim.npc.setHitpoints(ahrim.npc.getMaxHitpoints() * 80 / 100);
            tick(2);
            check(ahrim.flight && ahrim.npc.getId() == 18539 && npcSeq(mark, 21926), "below 90 % Ahrim takes the air (18539, 21926)");
            int down = a.frames.size();
            for (int n = 0; n < flightTicks + 2 && ahrim.flight; n++) tick(1);
            check(!ahrim.flight && ahrim.npc.getId() == 18538 && npcSeq(down, 21927), "he comes down after " + flightTicks + " ticks (18538, 21927)");
            tick(3);
            check(!ahrim.flight, "and does not take the air again at once");
        });

        scenario("defeats, the victory cutscene, the chest and the tunnel countdown", () -> {
            Native950RotsRun run = fight(.2);
            a.clearSaid();
            for (Native950RotsEncounter x : run.actors) x.npc.setHitpoints(4000);
            defeat(run.actors[1]);
            int timer = a.frames.size();
            check(a.said("As you defeat Dharok the Wretched, the shadow engulfs the remaining wights!"), "the defeat line names the brother");
            tick(3);
            check(headbar(timer, 5, -1), "the revive timer (headbar 5, blue turning orange) shows over the defeated brother");
            for (Native950RotsEncounter x : run.actors) if ((run.defeated & (1 << x.ordinal)) == 0) {
                if (x.ordinal == 0) { a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(841)); a.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 1000)); }
                else a.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1277));
                a.player.getAppearence().generateAppearenceData();
                x.flight = true;
                defeat(x);
            }
            for (int n = 0; n < 4 && !run.won; n++) tick(1);
            check(run.won, "all six defeated");
            long won = run.wonAt;
            int mark = a.frames.size();
            check(run.chest == null, "no chest while the cutscene plays");
            Map<Integer, Long> seen = new LinkedHashMap<Integer, Long>();
            int pillars = 0;
            for (int n = 0; n < 16 && run.chest == null; n++) {
                tick(1);
                for (int f = mark; f < a.frames.size(); f++) {
                    Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
                    if (frame.kind != ServerPacket.LOC_ANIM || frame.body.length < 5) continue;
                    int seq = ((frame.body[3] & 255) << 24) | ((frame.body[4] & 255) << 16) | ((frame.body[1] & 255) << 8) | (frame.body[2] & 255);
                    if (seq == 21960) pillars++;
                    if (!seen.containsKey(seq)) seen.put(seq, Native950BossClock.now() - won);
                }
                mark = a.frames.size();
            }
            check(seen.containsKey(21960) && seen.get(21960) == 2 && pillars == 2, "both pillars play the collapse 21960 two ticks after the kill (" + seen + ", " + pillars + ")");
            check(seen.containsKey(21958) && seen.get(21958) == 5, "the portal swirl plays the engulf 21958 five ticks after the kill (" + seen + ")");
            check(run.chest != null && run.chest.live() && Native950BossClock.now() - won == 13, "the chest appears as the cutscene ends (tick " + (Native950BossClock.now() - won) + ")");
            check(!a.said("The shadow bond is broken"), "no chat line the wiki does not have");
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(run.chest.object().getX() - 1, run.chest.object().getY(), run.chest.object().getPlane())));
            a.object(run.chest.object(), 1, 87996); tick(4);
            int opened = a.frames.size();
            a.move(run.session.instance().entryTile()); tick(2);
            boolean overlay = false;
            for (int f = opened; f < a.frames.size(); f++) {
                Native950BossSeamAcceptance.Frame frame = a.frames.get(f);
                if (frame.kind == ServerPacket.IF_OPENSUB && frame.body.length > 17 && ((((frame.body[17] & 255) << 8) | ((frame.body[16] - 128) & 255)) == 312)) overlay = true;
            }
            check(run.escaping.containsKey(a.player) && overlay, "leaving the arena starts the tunnel's 30-second countdown, interface 312 (\"Total collapse in:\")");
            check(!a.said("The tunnels are collapsing"), "the countdown is the interface, not an invented chat line");
            WorldObject rope = null;
            for (Native950InstanceRegion region : run.session.instance().regions().values())
                for (WorldObject o : Native950RotsRun.objects(region)) if (o.getId() == 87998 && o.getPlane() == 0) rope = o;
            check(rope != null, "the rope exit is in the tunnel");
            a.object(rope, 1, 87998); tick(5);
            check(module.of(a.player) == null && Native950BossHud.shownOverlay(a.player) != 312, "the rope leaves the instance and the countdown closes");
        });
    }

    // ------------------------------------------------------------------ helpers
    /** NPC_INFO since frame {@code from} carries the 950 animation block of {@code seq} (Native950BNakatraVisualsAcceptance's independent pattern). */
    static boolean npcSeq(int from, int seq) {
        byte[] needle = Native950BNakatraVisualsAcceptance.npcAnimation(seq);
        for (int f = from; f < a.frames.size(); f++) { Native950BossSeamAcceptance.Frame frame = a.frames.get(f); if (frame.kind == ServerPacket.NPC_INFO && Native950BNakatraVisualsAcceptance.contains(frame.body, needle)) return true; }
        return false;
    }
    /** NPC_INFO since frame {@code from} carries a spotanim addition of {@code spot}. */
    static boolean npcSpot(int from, int spot) {
        byte[] needle = Native950BNakatraVisualsAcceptance.npcSpot(spot);
        for (int f = from; f < a.frames.size(); f++) { Native950BossSeamAcceptance.Frame frame = a.frames.get(f); if (frame.kind == ServerPacket.NPC_INFO && Native950BNakatraVisualsAcceptance.contains(frame.body, needle)) return true; }
        return false;
    }
    /** Brings brother {@code x} to the special {@code which} of his rotation with the player next to him; returns the frame mark before it. */
    static int special(Native950RotsEncounter x, int which) {
        boolean ranged = x.ordinal == 0 || x.ordinal == 3;
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(x.npc.getX() - (ranged ? 3 : 1), x.npc.getY(), x.npc.getPlane())));
        int mark = a.frames.size();
        x.special = which; x.attacks = 4; x.mode = 0;
        x.fight().setTarget(a.player); x.fight().setNextAttack(0);
        for (int n = 0; n < 4 && x.attacks != 0; n++) { a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1); }
        check(x.attacks == 0, Native950RotsRun.NAMES[x.ordinal] + " reached special " + which + " (mode " + x.mode + ")");
        x.fight().setNextAttack(100000);
        return mark;
    }
    /** A fresh started encounter with the boss RNG pinned to {@code unit}; every brother on the player's (west) side, idle. */
    static Native950RotsRun fight(double unit) {
        Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(unit));
        a.give(30004, 1);
        module.create(a.player, false);
        tick(3);
        Native950RotsRun run = module.of(a.player);
        check(run != null, "an encounter was created (totem paid)");
        boolean chasm = run.map.rooms.get(0).sy == 756;   // the two boss-entrance variants keep their pads in different rooms
        WorldTile pad = run.session.instance().tileOf(new WorldTile(chasm ? 2435 : 2436, chasm ? 6058 : 6076, 0));
        a.move(pad); tick(2);
        check(run.opened, "the pad opens the barriers");
        a.move(run.tile(new WorldTile(2327, 5907, 0)));
        WorldObject portal = Native950BossSeamAcceptance.objectAt(87994, run.tile(new WorldTile(2328, 5906, 0)));
        a.object(portal, 2, 87994); tick(4);
        check(run.started && run.actors[5] != null, "Quick-start awakens the six");
        for (Native950RotsEncounter x : run.actors) { x.clear(); x.fight().setNextAttack(100000); }
        tick(2);
        for (Native950RotsEncounter x : run.actors) { x.clear(); x.fight().setNextAttack(100000); }
        return run;
    }
    static void defeat(Native950RotsEncounter actor) {
        Native950RotsRun run = actor.run;
        actor.clear(); actor.fight().setNextAttack(100000);
        actor.npc.setHitpoints(10);
        tick(2);                                              // the Shadow-Drag brother may drag the team here
        actor.clear(); actor.fight().setNextAttack(100000);
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(actor.npc.getX() - 1, actor.npc.getY(), actor.npc.getPlane())));
        tick(1);
        a.npc(actor.npc, 2);
        for (int n = 0; n < 40 && (run.defeated & (1 << actor.ordinal)) == 0; n++) {
            a.player.setHitpoints(a.player.getMaxHitpoints()); tick(1);
            if (n % 4 == 3 && (run.defeated & (1 << actor.ordinal)) == 0 && world.nativeCombat().engagedTarget(a.player) != actor.npc) a.npc(actor.npc, 2);
        }
        check((run.defeated & (1 << actor.ordinal)) != 0, "an encrypted Attack defeats brother " + actor.ordinal + " (mode " + actor.mode + " side " + actor.side + "/" + run.side(a.player) + " hp " + actor.npc.getHitpoints() + " at " + actor.npc + " player " + a.player + " target " + world.nativeCombat().engagedTarget(a.player) + " msgs " + a.messages() + " status " + Native950BossStatus.attackRefusal(a.player) + "/" + Native950BossStatus.walkRefusal(a.player) + " untargetable " + actor.fight().untargetable() + ")");
        tick(1);
    }
    static void leave() {
        if (a == null || Native950BossInstances.of(a.player) == null) return;
        Native950BossInstances.leave(a.player);
        tick(3);
        a.player.setHitpoints(a.player.getMaxHitpoints());
    }
}
