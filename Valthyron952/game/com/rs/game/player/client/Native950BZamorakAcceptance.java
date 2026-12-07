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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * BOSSES10 zamorak acceptance: real sessions on embedded channels with encrypted client inputs (object/NPC clicks,
 * dialogue replies, the enrage text input) and real production ticks. Fixtures shorten only what the scenario does not
 * test (player damage is applied through the combat owner's ability-hit path, the player's life points are topped up).
 * Wiki numbers asserted: Module:Zamorak LP pools and thresholds, channeller pools, grey bar, Choking, rotation, rewards.
 */
public final class Native950BZamorakAcceptance {
    static int checks;
    static final List<String> failed = new ArrayList<String>();
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Player p, int n) { for (int i = 0; i < n; i++) { p.setHitpoints(p.getMaxHitpoints()); tick(1); } }
    static void safe(List<Native950BossSeamAcceptance.Client> cs, int n) { for (int i = 0; i < n; i++) { for (Native950BossSeamAcceptance.Client c : cs) c.player.setHitpoints(c.player.getMaxHitpoints()); tick(1); } }
    static void reply(Native950BossSeamAcceptance.Client a, int component) { Native950BAraxxorAcceptance.reply(a, component); }
    interface Body { void run() throws Exception; }
    static void scenario(String name, Body body) {
        System.out.println("== " + name);
        try { body.run(); } catch (Throwable t) { t.printStackTrace(System.out); failed.add(name + ": " + t); }
    }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            final long seed = Long.getLong("zamorak.seed", 20260927L);
            System.out.println("boss random seed " + seed);
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.seeded(seed));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-zamorak-acceptance-"));
            w.execute(() -> { run(w, store); return null; }).get(1500, TimeUnit.SECONDS);
            if (!failed.isEmpty()) { System.out.println("FAIL Native950BZamorakAcceptance: " + failed.size() + " scenario(s): " + failed); System.exit(1); }
            System.out.println("PASS Native950BZamorakAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable failure) { failure.printStackTrace(); System.exit(1); }
    }

    static Native950BZamorak module() {
        Native950BossModule m = Native950BossRegistry.module("zamorak");
        check(m instanceof Native950BZamorak, "Zamorak module 152 registered " + Native950BossRegistry.failures());
        return (Native950BZamorak) m;
    }

    static void gear(Player p) {
        for (int skill = 0; skill < 25; skill++) Native950KingBlackDragonAcceptance.level(p, skill, 99);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(861));
        p.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10000));
        p.getAppearence().generateAppearenceData();
        p.getCombatDefinitions().setAutoRetaliate(false);
    }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        final Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "zam-a", 1, new int[]{19, 29, 31, 37}, Native950BZamorak.OUTSIDE, content, store, bank);
        final Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(w, "zam-b", 2, new int[]{23, 29, 41, 43}, new WorldTile(1760, 1339, 0), content, store, bank);
        try {
            gear(a.player); gear(b.player);
            final Native950BZamorak m = module();
            scenario("identity, pins, profiles and presentation", () -> {
                m.verifyCacheBindings();
                check(true, "83 cache pins, 8 profile rows, 20 presentation rows and every spawn tile verified");
                check(Native950BossKey.of("zamorak").kills(23762) && !Native950BossKey.of("zamorak").kills(31010), "kill id 23762 (the size-1 copy 31010 is not a kill id)");
                check(Native950BossProfiles.profile("zamorak", 23762).hp == 30000, "normal-mode profile 300,000 LP");
            });
            scenario("normal mode: entrance, channellers, six phases, kill, rewards", () -> normalMode(m, a));
            scenario("hard mode 100%: specials, Infernus, Choking, hexes and the phase-7 last stand", () -> hardMode(m, a));
            scenario("story mode: 150,000 LP, 90% less damage, safe death", () -> storyMode(m, a));
            scenario("group: two players scale pools and both earn credit", () -> group(m, a, b));
            scenario("escape and rejoin keep the running encounter", () -> {
                Native950World w2 = Native950World.getInstance();
                Native950BZamorakFight f = enter(m, a, 13, "150");
                check(f.enrage == 150, "150% encounter");
                killChannellers(w2, f, a);
                f.pauseUntil = Long.MAX_VALUE;
                int lp = f.fight.lifePoints();
                WorldObject rift = Native950BossSeamAcceptance.objectAt(Native950BZamorak.RIFT, f.tile(Native950BZamorakArena.RIFT));
                a.move(f.tile(new WorldTile(1536, 1749, 0))); safe(a.player, 2);
                a.object(rift, 2, Native950BZamorak.RIFT); safe(a.player, 4);
                reply(a, 8); safe(a.player, 8);   // BOSSAUTH zamorak: "LEAVE COMPLETELY?" -> "Yes, I want to leave the Zamorakian Undercity"
                check(Native950Instances.of(a.player) == null && m.run(a.player) == null, "the rift's Escape leaves the encounter");
                safe(a.player, 3);
                WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BZamorak.ENTRANCE, Native950BZamorak.ENTRANCE_TILE);
                a.object(door, 1, Native950BZamorak.ENTRANCE); safe(a.player, 5);
                reply(a, 23); safe(a.player, 8);   // BOSSAUTH zamorak: "Join an encounter" rejoins the last encounter
                Native950BZamorakFight back = m.run(a.player);
                check(back == f && back.stage == Native950BZamorakFight.Stage.FIGHT && back.fight.lifePoints() == lp && back.enrage == 150, "Rejoin returns to the same encounter (150%, " + lp + " LP)");
                Native950BossInstances.leave(a.player); safe(a.player, 3);
            });
            scenario("outside chest and hygiene", () -> {
                if (Native950Instances.of(a.player) != null) { Native950BossInstances.leave(a.player); safe(a.player, 3); }
                if (!a.player.matches(Native950BZamorak.OUTSIDE)) a.move(Native950BZamorak.OUTSIDE);
                safe(a.player, 3);
                WorldObject chest = Native950BossSeamAcceptance.objectAt(Native950BZamorak.CHEST, Native950BZamorak.CHEST_TILE);
                check(chest != null, "outside Elite Dungeon chest multiloc 124307 at 1764,1337");
                a.clearInventory();
                while (!Native950BossRewardContainers.contents(a.player, "zamorak").isEmpty()) { Native950BZamorakRewards.collect(a.player); a.clearInventory(); }
                a.clearSaid();
                a.object(chest, 1, Native950BZamorak.CHEST_PLAIN); safe(a.player, 4);
                check(a.player.getDialogueManager().hasDialogue(), "chest Search offers Collect boss loot");
                reply(a, 8); safe(a.player, 2);
                check(a.said("You have no boss loot to collect."), "empty container answers the collect request");
                a.object(chest, 3, Native950BZamorak.CHEST_PLAIN); safe(a.player, 4);
                check(a.player.getDialogueManager().hasDialogue(), "chest Teleport opens the Zamorak encounter menu");
                a.player.getDialogueManager().finishDialogue();
                check(Native950BossHooks.failures().isEmpty(), "no isolated boss hook failures " + Native950BossHooks.failures());
                a.healthy("end"); b.healthy("end");
            });
        } finally {
            w.releaseForTest(a.session); a.released = true;
            w.releaseForTest(b.session); b.released = true;
        }
    }

    // ================================================================= helpers
    static Native950BZamorakFight enter(Native950BZamorak m, Native950BossSeamAcceptance.Client a, int option, String enrage) {
        if (Native950Instances.of(a.player) != null) { Native950BossInstances.leave(a.player); safe(a.player, 3); }
        if (!a.player.matches(Native950BZamorak.OUTSIDE)) a.move(Native950BZamorak.OUTSIDE);
        safe(a.player, 3);   // a movement input right after a server-side teleport is dropped by the native walk queue
        WorldObject door = Native950BossSeamAcceptance.objectAt(Native950BZamorak.ENTRANCE, Native950BZamorak.ENTRANCE_TILE);
        check(door != null, "real Zamorakian Undercity entrance 124285 at 1762,1343");
        a.object(door, 1, Native950BZamorak.ENTRANCE); safe(a.player, 5);
        check(a.player.getDialogueManager().hasDialogue(), "entrance opens the Zamorak encounter choices (player walked to its west side " + a.player.getX() + "," + a.player.getY() + ")");
        // BOSSAUTH zamorak: Transcript:The Zamorakian Undercity - Normal mode (8) / Story mode (13) / Enrage mode (18) -> the 720
        // "Choose initial enrage." window, row 3 "Select custom enrage" -> "Enter the enrage you would like to start at:".
        if (enrage != null) {
            reply(a, 18); safe(a.player, 3);
            check(Native950OptionSelector.isOpen(a.player), "Enrage mode opens the 720 enrage window");
            Native950BZamorakAuthenticityAcceptance.select720(a, 2); safe(a.player, 3);
            a.text(enrage); safe(a.player, 6);
        } else { reply(a, option); safe(a.player, 7); }
        Native950BZamorakFight f = m.run(a.player);
        check(f != null, "an instance was built for " + a.name);
        return f;
    }

    static boolean alive(Native950BZamorakFight f, NPC n) {
        if (n == null || n.isDead() || n.hasFinished()) return false;
        Native950BossFight fx = f.battle.fight(n);
        return fx == null || !fx.hidden() && fx.state() != Native950BossFight.State.DYING;
    }
    static NPC npc(Native950BZamorakFight f, int id) { if (id == Native950BZamorakFight.WITCH) return f.mech.witch; for (NPC n : f.battle.npcs()) if (n.getId() == id && alive(f, n)) return n; return null; }
    static int count(Native950BZamorakFight f, int id) { int n = 0; for (NPC x : f.battle.npcs()) if (x.getId() == id && alive(f, x)) n++; return n; }

    static void hit(Native950World w, Native950BossSeamAcceptance.Client a, NPC n, int lifePoints) {
        w.nativeCombat().abilityHit(a.player, n, lifePoints / 10, false, Hit.HitLook.MAGIC_DAMAGE, 2);
    }

    /** Hits until the NPC dies (player-side outgoing modifiers such as Choking reduce each hit). */
    static void kill(Native950World w, Native950BossSeamAcceptance.Client a, NPC n) {
        int guard = 0;
        boolean dead = false;
        while (n != null && !dead && guard++ < 12) { w.nativeCombat().abilityHit(a.player, n, n.getMaxHitpoints() + 1, false, Hit.HitLook.MAGIC_DAMAGE, 2); dead = n.isDead() || n.hasFinished(); safe(a.player, 1); }
        safe(a.player, 2);
        check(dead, "killed " + (n == null ? "null" : n.getId()));
    }

    /** The witch fights only inside Infernus (her leash): step in beside her, kill her, step back to the crater arrival. */
    static void killWitch(Native950World w, Native950BZamorakFight f, Native950BossSeamAcceptance.Client a) {
        NPC witch = f.mech.witch;
        check(witch != null && f.mech.witchAlive, "a channeler waits in Infernus");
        a.move(f.tile(new WorldTile(1542, 1637, 0)));
        kill(w, a, witch);
        check(!f.mech.witchAlive, "the Infernus channeler is dead");
        a.move(f.tile(Native950BZamorakArena.ARRIVAL));
    }

    static void killChannellers(Native950World w, Native950BZamorakFight f, Native950BossSeamAcceptance.Client a) {
        for (NPC c : new ArrayList<NPC>(f.channellers)) { hit(w, a, c, c.getMaxHitpoints() * 10 + 10); safe(a.player, 1); }
        safe(a.player, 4);
    }

    static void chargePad(Native950BZamorakFight f, Native950BossSeamAcceptance.Client a, int pad) {
        int phase = f.phase;
        WorldTile t = Native950BZamorakArena.PADS[pad];
        a.move(f.tile(new WorldTile(t.getX(), t.getY() - 1, 0)));
        a.walk(f.tile(t).getX(), f.tile(t).getY());
        safe(a.player, f.c("padChargeTicks") + 3);
        check(f.phase == phase + 1 && f.bar == Native950BZamorakFight.Bar.RED && f.mech.padPhase[pad] == phase + 1,
            "standing on pad " + (pad + 1) + " (" + Native950BZamorakArena.LETTERS[pad] + ") charges it: phase " + f.phase + ", red bar " + f.shieldLp
            + " [bar=" + f.bar + " witch=" + f.mech.witchAlive + " rod=" + f.mech.rodActive + " at=" + f.source(a.player) + " stage=" + f.stage + "]");
    }

    static void breakShield(Native950World w, Native950BZamorakFight f, Native950BossSeamAcceptance.Client a) {
        int guard = 0;
        while (f.bar == Native950BZamorakFight.Bar.RED && guard++ < 20) { hit(w, a, f.boss, 32500); safe(a.player, 1); }
        check(f.bar == Native950BZamorakFight.Bar.GREEN, "the red bar breaks into the green (actual health) bar");
    }

    static void downToThreshold(Native950World w, Native950BZamorakFight f, Native950BossSeamAcceptance.Client a) {
        int floor = f.floor();
        int guard = 0;
        while (!f.atThreshold && guard++ < 40) { hit(w, a, f.boss, Math.min(32000, f.fight.lifePoints() - floor + 10)); safe(a.player, 1); }
        check(f.fight.lifePoints() == floor && f.atThreshold, "phase " + f.phase + " stops at its threshold " + floor + " (lp " + f.fight.lifePoints() + ")");
        hit(w, a, f.boss, 10000); safe(a.player, 2);
        check(f.bar == Native950BZamorakFight.Bar.GREY && f.fight.lifePoints() == floor, "the next hit calls HEED MY CALL: grey bar, health held at " + floor);
    }

    // ================================================================= scenarios
    static void normalMode(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950World w = Native950World.getInstance();
        Native950BZamorakFight f = enter(m, a, 8, null);
        check(f.mode == Native950BZamorakRules.Mode.NORMAL && f.enrage == 0, "Normal mode encounter");
        check(a.player.matches(f.tile(Native950BZamorakArena.ARRIVAL)), "arrival inside the copied crater");
        check(count(f, Native950BZamorakFight.CHANNELLER) == 6, "six chaos witch channellers stand at the pads");
        for (NPC c : f.channellers) check(c.getMaxHitpoints() * 10 == 7500, "solo channeller has 7,500 LP");
        check(npc(f, Native950BZamorakFight.DORMANT) != null && f.boss == null, "Zamorak waits (NPC 23164) until the channellers fall");
        check(npc(f, Native950BZamorakFight.SWORD) != null, "Sword of Edicts placed");
        killChannellers(w, f, a);
        check(f.stage == Native950BZamorakFight.Stage.FIGHT && f.boss != null && f.boss.getId() == 23762, "last channeller down: Zamorak (23762) engages");
        check(f.fight.maxLifePoints() == 300000 && f.phaseOneLp == 300000, "normal-mode pool 300,000 LP");
        check(f.bar == Native950BZamorakFight.Bar.GREY && f.shieldMax == 75000, "grey secondary bar 75,000 (Module grey_LP)");
        f.pauseUntil = Long.MAX_VALUE;   // fixture: the rotation is exercised in the hard-mode scenario
        hit(w, a, f.boss, 20000); safe(a.player, 1);
        check(f.fight.lifePoints() == 300000 && f.shieldLp < 75000, "hits on the grey bar leave Zamorak's health untouched (absorbed)");
        int dented = f.shieldLp;
        safe(a.player, 10);
        check(f.shieldLp > dented, "the grey bar regenerates every tick");
        chargePad(f, a, 0);
        breakShield(w, f, a);
        downToThreshold(w, f, a);
        NPC witch = npc(f, Native950BZamorakFight.WITCH);
        check(witch != null && f.mech.witchAlive && witch.getMaxHitpoints() * 10 == 33000, "HEED MY CALL: a 33,000 LP channeler appears in Infernus");
        a.clearSaid();
        WorldTile pad = Native950BZamorakArena.PADS[1];
        a.move(f.tile(pad)); safe(a.player, 3);
        check(a.said(Native950BZamorakMechanics.BLOCKED) && f.mech.padPhase[1] == 0, "pads refuse while the witch lives (transcript message)");
        WorldObject rift = Native950BossSeamAcceptance.objectAt(Native950BZamorak.RIFT, f.tile(Native950BZamorakArena.RIFT));
        check(rift != null, "the crater rift 124301 exists in the instance copy");
        a.move(f.tile(new WorldTile(1536, 1749, 0)));
        a.object(rift, 1, Native950BZamorak.RIFT); safe(a.player, 8);
        check(f.inInfernus(a.player) && f.mech.chokingStacks(a.player) == 1, "rift Enter moves the player into Infernus with one Choking stack");
        int before = a.player.getHitpoints();
        tick(6);
        check(a.player.getHitpoints() < before, "Choking deals damage every 5 ticks in Infernus");
        kill(w, a, witch);
        check(!f.mech.witchAlive, "the witch dies");
        WorldObject portal = Native950BossSeamAcceptance.objectAt(Native950BZamorakFight.PORTAL, f.tile(Native950BZamorakArena.INFERNUS_PORTAL));
        check(portal != null, "Infernus east portal 124299 placed");
        a.object(portal, 1, Native950BZamorakFight.PORTAL); safe(a.player, 8);
        check(f.inCrater(a.player), "the east portal returns the player to the crater");
        chargePad(f, a, 1);
        for (int phase = 2; phase <= 6; phase++) {
            breakShield(w, f, a);
            if (phase < 6) {
                downToThreshold(w, f, a);
                killWitch(w, f, a);
                check(!f.mech.witchAlive, "phase " + phase + " witch killed");
                chargePad(f, a, phase);
            }
        }
        check(f.phase == 6 && f.mech.padOrder.size() == 6, "all six runes charged in order " + f.mech.padOrder);
        int kc = Native950BossKillCount.kills(a.player, "zamorak");
        a.clearSaid();
        int guard = 0;
        while (!f.complete() && guard++ < 20) { hit(w, a, f.boss, 32000); safe(a.player, 1); }
        safe(a.player, 6);
        check(f.complete(), "phase 6 to zero banishes Zamorak below 100% enrage (no phase 7)");
        check(Native950BossKillCount.kills(a.player, "zamorak") == kc + 1, "kill count +1");
        check(a.said("You have killed 1 Zamorak, Lord of Chaos in solo mode."), "wiki kill message (solo mode)");
        List<Item> loot = Native950BossRewardContainers.contents(a.player, "zamorak");
        Set<Integer> wiki = new HashSet<Integer>();
        for (Native950BZamorakRewards.Row r : Native950BZamorakRewards.rows()) { wiki.add(r.itemId); wiki.add(Native950BZamorakRewards.noted(r.itemId, 2).getId()); }
        for (int id : new int[]{53388, 53444, 53375, 53378, 53381, 53384, 53332, 53334, 53336, 53454, 63081}) wiki.add(id);
        check(!loot.isEmpty(), "personal loot in the World Guardian's treasure " + loot);
        for (Item i : loot) check(wiki.contains(i.getId()), "loot item " + i.getId() + " x" + i.getAmount() + " is on the wiki tables");
        WorldObject treasure = Native950BossSeamAcceptance.objectAt(Native950BZamorakFight.TREASURE, f.tile(Native950BZamorakArena.TREASURE));
        check(treasure != null, "World Guardian's treasure 124310 appears by the Sword of Edicts");
        a.clearInventory();
        a.move(f.tile(new WorldTile(1534, 1736, 0)));
        a.object(treasure, 1, Native950BZamorakFight.TREASURE); safe(a.player, 6);
        check(Native950BossRewardContainers.contents(a.player, "zamorak").isEmpty(), "Search collects every reward (left " + Native950BossRewardContainers.contents(a.player, "zamorak") + ", said " + a.messages() + ")");
    }

    static void hardMode(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950World w = Native950World.getInstance();
        Native950BZamorakFight f = enter(m, a, 13, "100");
        check(f.mode == Native950BZamorakRules.Mode.HARD && f.enrage == 100, "native enrage input starts a 100% hard-mode encounter");
        killChannellers(w, f, a);
        check(f.fight.maxLifePoints() == 375000 && f.shieldMax == 85000, "100%: 375,000 LP and an 85,000 grey bar (Module)");
        f.pauseUntil = Long.MAX_VALUE;
        chargePad(f, a, 0);
        check(f.autosToSpecial == 5, "phase 1: first special after five auto-attacks");
        // rotation, phase 1: Flames -> Tomb -> Destruction
        f.pauseUntil = 0; f.autosToSpecial = 0; f.fight.setNextAttack(0);
        a.move(f.tile(new WorldTile(1536, 1734, 0)));
        safe(a.player, 2);
        check(f.lastSpecial == Native950BZamorakRules.Special.FLAMES && !f.mech.flames.isEmpty(), "first special: Flames of Zamorak lays black flames (" + f.mech.flames.size() + ")");
        check(f.autosToSpecial == 10, "ten auto-attacks between specials under the red bar");
        double shrouded = f.mech.outgoing(a.player, 1000, true);
        check(shrouded < 1000, "Shrouded in flames reduces damage to Zamorak 1% per flame (" + shrouded + ")");
        long flame = f.mech.flames.iterator().next();
        a.move(f.tile(new WorldTile((int) (flame >> 16), (int) (flame & 0xffff), 0))); safe(a.player, 2);
        check(f.mech.flameStacks.containsKey(a.player), "walking over a flame picks up Flames of Zamorak");
        f.pauseUntil = Long.MAX_VALUE;
        int hp = a.player.getHitpoints();
        tick(f.c("flamesEruptionTicks") + 1);
        check(!f.mech.flameStacks.containsKey(a.player) && a.player.getHitpoints() < hp, "the flames erupt 10 seconds after the first stack");
        a.player.setHitpoints(a.player.getMaxHitpoints());
        // Infernal Tomb
        f.pauseUntil = 0; f.autosToSpecial = 0; f.fight.setNextAttack(0);
        a.move(f.tile(new WorldTile(1536, 1734, 0)));
        safe(a.player, 1);
        check(f.lastSpecial == Native950BZamorakRules.Special.TOMB && f.mech.tombSymbol.containsKey(a.player), "second special: Infernal Tomb marks the player with a rune symbol");
        f.pauseUntil = Long.MAX_VALUE;
        safe(a.player, f.c("tombDelayTicks") + 3);
        check(f.inInfernus(a.player) && f.mech.decimating && count(f, Native950BZamorakFight.DEMON) == 1, "dragged into Infernus; a Chaos Demon spawns and Decimate charges");
        WorldObject portal = Native950BossSeamAcceptance.objectAt(Native950BZamorakFight.PORTAL, f.tile(Native950BZamorakArena.INFERNUS_PORTAL));
        a.clearSaid();
        a.object(portal, 1, Native950BZamorakFight.PORTAL); safe(a.player, 4);
        check(f.inInfernus(a.player) && a.said("You must step into your own rune symbol"), "the portal cannot be used to escape the Tomb");
        int symbol = f.mech.tombSymbol.get(a.player);
        a.move(f.tile(Native950BZamorakArena.SYMBOLS[symbol])); safe(a.player, 3);
        check(f.inCrater(a.player) && !f.mech.tombActive, "stepping into the matching symbol escapes Infernus");
        // Decimate: one stun per player past half charge launches it early
        check(f.mech.decimating, "Decimate is still charging after the escape");
        while (f.mech.decimating && f.now() - f.mech.decimateStart < f.c("decimateFullTicks") / 2) safe(a.player, 1);
        int hpBefore = a.player.getHitpoints();
        check(Native950BossCombat.applyStatus(a.player, f.boss, Native950BossFight.StatusKind.STUN, 3), "Zamorak can be stunned while charging Decimate");
        safe(a.player, 0); tick(2);
        check(!f.mech.decimating, "a stun past half charge releases Decimate (FEEL THE RAGE OF A GOD)");
        check(f.boss.isStunImmune(), "stun immunity returns after Decimate");
        a.player.setHitpoints(Math.max(hpBefore, a.player.getHitpoints()));
        // Rune of Destruction blocks pads and Infernus
        f.pauseUntil = 0; f.autosToSpecial = 0; f.fight.setNextAttack(0);
        safe(a.player, 1);
        check(f.lastSpecial == Native950BZamorakRules.Special.DESTRUCTION && f.mech.rodActive, "third special: Rune of Destruction");
        f.pauseUntil = Long.MAX_VALUE;
        check(f.mech.enterRefusal(a.player) != null, "no Infernus while the Rune of Destruction is laid");
        safe(a.player, f.c("rodTicks") + 1);
        check(!f.mech.rodActive, "the Rune of Destruction ends");
        // Adrenaline Cage in phase 2
        breakShield(w, f, a);
        downToThreshold(w, f, a);
        killWitch(w, f, a);
        chargePad(f, a, 1);
        check(f.autosToSpecial >= 1 && f.autosToSpecial <= 5, "phases 2-6: first red special after 1-5 autos (" + f.autosToSpecial + ")");
        f.pauseUntil = 0; f.autosToSpecial = 0; f.fight.setNextAttack(0); f.lastSpecial = Native950BZamorakRules.Special.TOMB;
        safe(a.player, 1);
        check(f.lastSpecial == Native950BZamorakRules.Special.CAGE && !a.player.getPrayer().hasPrayersOn(), "phase 2 after the Tomb: Adrenaline Cage (prayers dropped)");
        f.pauseUntil = Long.MAX_VALUE;
        safe(a.player, 8);
        // hexes: Twinshot (pad 1) is active from phase 1 with 2 stacks in phase 2
        check(f.mech.hexStacks(Native950BZamorakMechanics.PAD_B) == 2 && f.mech.hexStacks(Native950BZamorakMechanics.PAD_E1) == 1, "hex stacks follow the rune-pad calculator");
        // through phases 3..6 then the last stand
        for (int pad = 2; pad <= 5; pad++) {
            breakShield(w, f, a);
            downToThreshold(w, f, a);
            killWitch(w, f, a);
            chargePad(f, a, pad);
            if (pad == Native950BZamorakMechanics.PAD_H) check(npc(f, Native950BZamorakFight.LIFEWEAVER) != null && npc(f, Native950BZamorakFight.PROTECTOR) != null, "Coven hex: Lifeweaver and Protector appear");
            if (pad == Native950BZamorakMechanics.PAD_V) check(f.mech.traps.size() >= 6, "Chaos Traps hex lays traps on every pad and around the crater");
        }
        a.move(f.tile(Native950BZamorakArena.SWORD.transform(0, 3, 0)));
        a.npc(npc(f, Native950BZamorakFight.SWORD), 1); safe(a.player, 3);
        check(f.mech.swordActive(a.player), "Check on the Sword of Edicts siphons its defensive power (V edict)");
        check(f.mech.innerChaos(a.player) == false || f.mech.padActive(Native950BZamorakMechanics.PAD_H), "Inner Chaos only with the H rune active");
        breakShield(w, f, a);
        a.clearSaid();
        int guard = 0;
        while (f.stage == Native950BZamorakFight.Stage.FIGHT && guard++ < 20) { hit(w, a, f.boss, 32000); safe(a.player, 1); }
        safe(a.player, 3);
        check(f.stage == Native950BZamorakFight.Stage.LAST_STAND && f.inLastStand(a.player), "100%: phase 6 at zero starts the last stand in Infernus");
        check(f.fight.maxLifePoints() == 100000, "phase-7 pool 100,000 LP at 100%");
        check(count(f, Native950BZamorakFight.RUNE) == 6 && count(f, Native950BZamorakFight.DEMON) >= 1, "six runes and a fixated Chaos Demon");
        safe(a.player, f.c("autoSpeed") * 2 + 2);
        check(f.mech.last == Native950BZamorakMechanics.Last.CHARGING && f.mech.required.size() == 2, "after two magic attacks Zamorak charges; solo disrupts two runes " + f.mech.required);
        safe(a.player, 4);
        check(f.mech.charge > 0, "the world-ending charge grows (" + f.mech.charge + ")");
        for (int k = 0; k < 2; k++) {
            int rune = f.mech.required.get(k), before = f.mech.disruptions[rune], tries = 0;
            while (f.mech.disruptions[rune] == before && tries++ < 6) { hit(w, a, f.mech.runes[rune], 13000); safe(a.player, 1); }
            check(f.mech.disruptions[rune] == before + 1 && f.mech.progress == k + 1, "rune " + Native950BZamorakArena.LETTERS[rune] + " disrupted in order (" + (k + 1) + "/2)");
            safe(a.player, 1);
            check(!f.mech.runes[rune].isDead() && f.mech.runes[rune].getMaxHitpoints() * 10 > 12500, "the rune revives with more life points (" + f.mech.runes[rune].getMaxHitpoints() * 10 + ")");
        }
        check(f.mech.last == Native950BZamorakMechanics.Last.STUMBLE && !f.fight.invulnerable(), "disrupting the runes in order severs the connection: Zamorak can be struck");
        int kc = Native950BossKillCount.kills(a.player, "zamorak");
        guard = 0;
        while (!f.complete() && guard++ < 20) { hit(w, a, f.boss, 32000); safe(a.player, 1); }
        safe(a.player, 6);
        check(f.complete() && f.inCrater(a.player), "the last stand ends: banished, back in the crater");
        check(Native950BossKillCount.kills(a.player, "zamorak") == kc + 1, "hard-mode kill credited once");
        check(a.said("Your highest Zamorak enrage has increased by 100, bringing your highest achieved enrage to 100 for solo encounters."), "wiki enrage progression message");
        check(Native950BZamorakRewards.get(a.player, Native950BZamorakRewards.BEST_SOLO) == 100, "best solo enrage saved");
        a.clearInventory();
        Native950BZamorakRewards.collect(a.player);
    }

    static void storyMode(Native950BZamorak m, Native950BossSeamAcceptance.Client a) {
        Native950World w = Native950World.getInstance();
        Native950BZamorakFight f = enter(m, a, 13, null);   // BOSSAUTH zamorak: Story mode is the transcript's second option
        check(f.mode == Native950BZamorakRules.Mode.STORY, "Story mode encounter");
        killChannellers(w, f, a);
        check(f.fight.maxLifePoints() == 150000, "story mode: 150,000 LP");
        check(Math.abs(Native950BZamorakRules.damageScale(f.mode, f.enrage) - 0.1) < 1e-9, "story mode: 90% less damage");
        check(m.safeDeath(a.player) != null, "story mode deaths are safe");
        Native950BossInstances.leave(a.player); safe(a.player, 3);
    }

    static void group(Native950BZamorak m, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        Native950World w = Native950World.getInstance();
        List<Native950BossSeamAcceptance.Client> both = new ArrayList<Native950BossSeamAcceptance.Client>();
        both.add(a); both.add(b);
        Native950BZamorakFight f = enter(m, a, 8, null);
        check(Native950BossInstances.join(b.player, "zamorak", a.player.getUsername()), "second player joins the encounter");
        safe(both, 4);
        check(f.team == 2, "team size 2");
        for (NPC c : f.channellers) check(c.getMaxHitpoints() * 10 == 15000, "duo channeller has 15,000 LP");
        for (NPC c : new ArrayList<NPC>(f.channellers)) { hit(w, a, c, 8000); hit(w, b, c, 8000); safe(both, 1); }
        safe(both, 4);
        check(f.phaseOneLp == 600000 && f.fight.maxLifePoints() == 600000 && f.shieldMax == 150000, "duo pools: 600,000 LP, 150,000 grey bar");
        f.pauseUntil = Long.MAX_VALUE;
        chargePad(f, a, 5);
        int ka = Native950BossKillCount.kills(a.player, "zamorak"), kb = Native950BossKillCount.kills(b.player, "zamorak");
        for (int phase = 1; phase <= 6; phase++) {
            int guard = 0;
            while (f.bar == Native950BZamorakFight.Bar.RED && guard++ < 20) { hit(w, a, f.boss, 32500); hit(w, b, f.boss, 32500); safe(both, 1); }
            if (phase < 6) {
                guard = 0;
                while (f.bar == Native950BZamorakFight.Bar.GREEN && guard++ < 60) { hit(w, a, f.boss, 32000); hit(w, b, f.boss, 32000); safe(both, 1); }
                killWitch(w, f, a);
                int pad = -1; for (int i = 0; i < 6; i++) if (f.mech.padPhase[i] == 0) { pad = i; break; }
                chargePad(f, a, pad);
            }
        }
        int guard = 0;
        while (!f.complete() && guard++ < 60) { hit(w, a, f.boss, 32000); hit(w, b, f.boss, 32000); safe(both, 1); }
        safe(both, 6);
        check(f.complete(), "duo kill");
        check(Native950BossKillCount.kills(a.player, "zamorak") == ka + 1 && Native950BossKillCount.kills(b.player, "zamorak") == kb + 1, "both damaging players earn one kill");
        check(!Native950BossRewardContainers.contents(b.player, "zamorak").isEmpty() && !Native950BossRewardContainers.contents(a.player, "zamorak").isEmpty(), "both players get personal loot");
        check(b.said("in group mode."), "group kill message");
        a.clearInventory(); b.clearInventory();
        Native950BZamorakRewards.collect(a.player); Native950BZamorakRewards.collect(b.player);
        Native950BossInstances.leave(b.player); Native950BossInstances.leave(a.player); safe(both, 3);
    }
}
