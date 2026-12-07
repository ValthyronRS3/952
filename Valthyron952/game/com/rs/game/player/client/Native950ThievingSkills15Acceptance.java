package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 thieving acceptance: real encrypted client input through a real session and real ticks
 * ({@link Native950QuestTestFixture}), RNG pinned, every cache id verified by the module's own verifyCacheBindings.
 * Sections: pyramid plunder (entrance, guardian mummy, HUD 713 + varbits, spear trap, urns, chest, sarcophagus, doors,
 * room gate, clock, exits), the thieving table fixes, the stun presentation, lock-outs and the Thieves' Guild training floor
 * (population, volunteers, hanky points and their weekly claim, Mark 2, wall safes, cell doors, practice chests, coshing, music).
 */
public final class Native950ThievingSkills15Acceptance {
    static int checks;
    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String only = args.length > 1 ? args[1] : "all";
        Native950World.getInstance().execute(() -> { run(only); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS Native950ThievingSkills15Acceptance: " + checks + " checks");
        System.exit(0);
    }

    static void run(String only) throws Exception {
        new Native950BSysThieving().verifyCacheBindings();
        check(Native950BossRegistry.module(Native950BSysThieving.KEY) != null, "sys:thieving module 214 is registered from the module table");
        if (only.equals("all") || only.equals("pp")) pyramidPlunder();
        if (only.equals("all") || only.equals("chest")) chests();
        if (only.equals("all") || only.equals("stun")) stun();
        if (only.equals("all") || only.equals("lockout")) lockOut();
        if (only.equals("all") || only.equals("guild")) guild();
        if (only.equals("all") || only.equals("spawns")) spawns();
    }

    // ------------------------------------------------------------------ helpers
    /** Success on every 10,000 roll, nothing rare (1/800 ibis, 1/1000 sceptre, ...), no swarm/mummy (room/9), first pool entry. */
    static final java.util.function.IntUnaryOperator OK = b -> b == 9 || b == 10 ? b - 1 : b >= 100 && b != 10000 ? 1 : 0;
    /** Engine ticks with the module hooks' world tick. useStairs locks by wall-clock time, which a fast fixture tick does not
     *  advance, so a finished teleport's lock is lifted here (the move itself already happened on its tick). */
    static void tick(Native950QuestTestFixture f, int n) {
        for (int i = 0; i < n; i++) { f.run(1); Native950BossHooks.worldTick(); if (f.player.getNextWorldTile() == null && !f.player.hasTeleported()) f.player.unlock(); }
    }
    /** One fixture tick that records the player's queued hit bars before the masks reset: type*1000+fill, -type for a removal. */
    static java.util.List<Integer> barTick(Native950QuestTestFixture f) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        f.input.beginTick(); f.player.processEntity(); f.player.processEntityUpdate(); f.input.afterMovement();
        com.rs.game.tasks.WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick(); Native950BossHooks.worldTick();
        for (com.rs.game.hitbar.HitBar b : f.player.getNextHitBars())
            out.add(b instanceof com.rs.game.hitbar.impl.MiningHitBar && ((com.rs.game.hitbar.impl.MiningHitBar) b).isRemoval() ? -b.getType() : b.getType() * 1000 + b.getPercentage());
        f.channel.write(com.rs.network.protocol.modern950.Native950Packets.tickEnd()); f.drain(); f.player.resetMasks();
        return out;
    }
    static WorldObject obj(int id, int x, int y) {
        WorldTile t = new WorldTile(x, y, 0); World.getRegion(t.getRegionId(), true);
        WorldObject o = World.getObjectWithId(t, id);
        check(o != null, "cache placement " + id + " at " + x + "," + y);
        return o;
    }
    /** The client model's value: the last VARBIT frame for the id, else the bits of the last VARP frame of its base. */
    static int varbit(Native950QuestTestFixture f, int id) {
        Integer direct = f.varbits.get(id);
        if (direct != null) return direct;
        com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(id);
        Integer v = f.varps.get(d.baseVar);
        if (v == null) return -1;
        return (v >>> d.startBit) & ((1 << (d.endBit - d.startBit + 1)) - 1);
    }
    static int drawn(Native950QuestTestFixture f, WorldObject o) {
        com.rs.cache.loaders.ObjectDefinitions d = o.getDefinitions();
        int v = varbit(f, d.configFileId);
        return d.transforms[Math.max(0, v)];
    }
    static void click(Native950QuestTestFixture f, WorldObject o, int option) {
        f.approach(o); f.objectClick(o, option, o.getDefinitions().transforms == null ? o.getId() : drawn(f, o)); tick(f, 3);
    }

    // ------------------------------------------------------------------ Pyramid Plunder
    static void pyramidPlunder() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("ppthief", new WorldTile(3288, 2802, 0))) {
            Native950ThievingPyramidPlunder.rolls = OK; // every roll succeeds, no rare drops, no swarm/mummy, unless a section pins otherwise
            f.level(Skills.THIEVING, 99); f.level(Skills.STRENGTH, 99); f.level(Skills.HITPOINTS, 99); f.level(Skills.RUNECRAFTING, 99);
            f.player.heal(f.player.getMaxHitpoints());
            check(Native950BossHooks.populateRegion(new WorldTile(1942, 4495, 0).getRegionId()) == 1, "guardian mummy placed once in his lobby");
            check(Native950BossHooks.populateRegion(new WorldTile(1942, 4495, 0).getRegionId()) == 0, "a second populate places nothing");
            NPC mummy = null;
            for (NPC n : World.getNPCs()) if (n != null && n.getId() == Native950ThievingPyramidPlunder.GUARDIAN_MUMMY) mummy = n;
            check(mummy != null && mummy.matches(new WorldTile(1942, 4495, 0)), "guardian mummy 4476 stands at 1942,4495");

            // Entrance: "An anonymous looking door" multiloc 16543 (varbit 5122, form 16484 Search) puts the player in the lobby.
            WorldObject door = obj(16543, 3288, 2799);
            double xp = f.xp(Skills.THIEVING);
            click(f, door, 1); tick(f, 3);
            check(Native950ThievingPyramidPlunder.inLobby(f.player), "searching the anonymous door enters the lobby: " + f.player);
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 20) < 0.01, "door search awards 20 Thieving XP (wiki Thieving info)");

            // Start minigame before talking is refused with the transcript's red line.
            f.approachNpc(mummy); f.npcClick(mummy, 3); tick(f, 2);
            check(f.said("You should really find out what to do by talking to the guardian mummy first."), "quick start refused before the first talk");
            check(Native950ThievingPyramidPlunder.round(f.player) == null, "no round was started");

            // Talk -> "I know what I'm doing, so let's get on with it." starts the round in room 1.
            f.approachNpc(mummy); f.npcClick(mummy, 1); tick(f, 2);
            for (int i = 0; i < 7; i++) f.cont();
            check(f.dialogue() == 1188, "guardian mummy's Pyramid Plunder menu");
            f.choose(4); tick(f, 3);
            Native950ThievingPyramidPlunder.Round round = Native950ThievingPyramidPlunder.round(f.player);
            check(round != null && round.room == 1, "round started in room 1");
            check(f.player.matches(new WorldTile(1928, 4477, 0)), "player arrives at room 1's entrance: " + f.player);
            check(f.opened(1477, 639, 713), "HUD 713 mounted in the HUD overlay slot 1477:639");
            check(varbit(f, 5128) == 1 && varbit(f, 5127) == 21, "room 1 / level 21 varbits on the wire: server " + f.player.getVarsManager().getValue(1617) + " wire " + f.varps.get(1617) + " frames " + f.count(ServerPacket.VARP_LARGE) + "/" + f.count(ServerPacket.VARP_SMALL));
            int elapsed = varbit(f, 5126); tick(f, 5);
            check(varbit(f, 5126) == elapsed + 5, "varbit 5126 counts elapsed ticks for the clock script");

            // Spear trap: walking into it unpassed hurts and puts the player back.
            int hp = f.player.getHitpoints();
            f.player.addWalkSteps(1928, 4471, 10, false); tick(f, 6);
            check(f.player.getHitpoints() < hp, "an undisarmed spear trap damages the player");
            check(f.player.getY() > 4473, "the trap returns the player to the outside: " + f.player);
            WorldObject trap = obj(95671, 1927, 4473);
            xp = f.xp(Skills.THIEVING);
            f.move(1928, 4474, 0); f.objectClick(trap, 1, 95671); tick(f, 6);
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 10) < 0.01, "passing the trap gives 10 XP");
            check(f.player.getY() <= 4471, "a passed trap lets the player into the room: " + f.player);

            // Urn: check for snakes (20 XP, snake form), charm with a snake charm, then search (charmed 40 XP + artefact).
            WorldObject urn = obj(95646, 1927, 4468);
            f.give(Native950ThievingPyramidPlunder.SNAKE_CHARM, 1);
            xp = f.xp(Skills.THIEVING);
            click(f, urn, 2);
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 20) < 0.01 && varbit(f, 5105) == 2, "check for snakes: 20 XP and the snake form (95631)");
            click(f, urn, 3);
            check(varbit(f, 5105) == 3 && Math.abs(f.xp(Skills.THIEVING) - xp - 20) < 0.01, "charm snake: subdued form, no XP");
            int items = f.player.getInventory().getFreeSlots();
            click(f, urn, 1);
            check(varbit(f, 5105) == 1 && Math.abs(f.xp(Skills.THIEVING) - xp - 60) < 0.01, "charmed search: 40 XP, opened form");
            check(f.player.getInventory().getFreeSlots() == items - 1, "an artefact is looted");
            // A failed search bites (at least 50 life points) and leaves the urn closed.
            WorldObject urn2 = obj(95649, 1927, 4465);
            Native950ThievingPyramidPlunder.rolls = b -> b - 1;
            hp = f.player.getHitpoints();
            click(f, urn2, 1);
            check(f.player.getHitpoints() <= hp - 5 && varbit(f, 5108) == 0, "a snake bite deals at least 50 LP and the urn stays closed");
            Native950ThievingPyramidPlunder.rolls = OK;

            // Grand gold chest (roll 0 -> a swarm, so pin a non-swarm roll for the chance rolls of 9).
            Native950ThievingPyramidPlunder.rolls = OK;
            xp = f.xp(Skills.THIEVING);
            WorldObject chest = obj(95750, 1929, 4468);
            click(f, chest, 1);
            check(varbit(f, 5114) == 1 && Math.abs(f.xp(Skills.THIEVING) - xp - 40) < 0.01, "grand gold chest: 40 XP, opened form 95752");
            // Sarcophagus: Open (Strength 20 XP) then Search.
            double str = f.xp(Skills.STRENGTH);
            WorldObject sarc = obj(95746, 1928, 4464);
            click(f, sarc, 1); tick(f, 4);
            check(varbit(f, 5113) == 1 && Math.abs(f.xp(Skills.STRENGTH) - str - 20) < 0.01, "sarcophagus opens for 20 Strength XP");
            items = f.player.getInventory().getFreeSlots();
            click(f, sarc, 1);
            check(f.player.getInventory().getFreeSlots() == items - 1, "searching the opened sarcophagus loots an artefact");

            // Tomb doors: the per-world correct door opens to Enter; the others are dead ends; both give 40 XP.
            Native950ThievingPyramidPlunder.Room r1 = Native950ThievingPyramidPlunder.ROOMS[0];
            int correct = Native950ThievingPyramidPlunder.CORRECT[1];
            int wrong = (correct + 1) % 4;
            WorldObject wrongDoor = obj(r1.doors[wrong][2], r1.doors[wrong][0], r1.doors[wrong][1]);
            WorldObject rightDoor = obj(r1.doors[correct][2], r1.doors[correct][0], r1.doors[correct][1]);
            Native950ThievingPyramidPlunder.rolls = OK;
            xp = f.xp(Skills.THIEVING);
            click(f, wrongDoor, 1);
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 40) < 0.01 && f.said("dead end"), "a wrong tomb door is a dead end (40 XP)");
            click(f, rightDoor, 1);
            int doorVarbit = 5117 + Native950ThievingPyramidPlunder.door(r1.doors[correct][2]);
            check(varbit(f, doorVarbit) == 1, "the correct door shows its Enter form (95664)");
            click(f, rightDoor, 1); tick(f, 2);
            check(Native950ThievingPyramidPlunder.round(f.player).room == 2 && varbit(f, 5128) == 2 && varbit(f, 5127) == 31, "Enter moves to room 2 (varbits 2 / 31)");
            check(f.player.matches(new WorldTile(1954, 4477, 0)), "room 2 entrance: " + f.player);

            // Quick-leave tomb from the exit door ends the round outside, HUD closed.
            WorldObject exit = obj(95657, 1954, 4478);
            f.objectClick(exit, 2, 95657); tick(f, 3);
            check(Native950ThievingPyramidPlunder.round(f.player) == null, "quick-leave ends the round " + f.player + " " + f.messages().subList(Math.max(0, f.messages().size() - 4), f.messages().size()));
            check(f.count(ServerPacket.IF_CLOSESUB) > 0, "HUD closed");
            check(varbit(f, 5128) == 0, "room varbits cleared");

            // The clock: 500 ticks eject the player with the transcript lines.
            Native950ThievingPyramidPlunder.start(f.player); tick(f, 2);
            for (int i = 0; i < 500; i++) tick(f, 1);
            check(Native950ThievingPyramidPlunder.round(f.player) == null && f.said("Your time is up..."), "five minutes end the round");
            tick(f, 3);
            check(!Native950ThievingPyramidPlunder.inPyramid(f.player), "ejected outside the pyramid: " + f.player);

            // Room gate: hard Thieving levels (boosts ignored).
            f.level(Skills.THIEVING, 30);
            Native950ThievingPyramidPlunder.start(f.player); tick(f, 3);
            Native950ThievingPyramidPlunder.Round r = Native950ThievingPyramidPlunder.round(f.player);
            f.player.getSkills().setLevelWithoutRefresh(Skills.THIEVING, 40); // a boost to 40
            Native950ThievingPyramidPlunder.enterNext(f.player, r, r1); f.drain();
            check(r != null && r.room == 1 && f.said("You need a Thieving level of 31 to enter the next room."), "a boosted level cannot enter room 2: " + (r == null ? "no round" : r.room) + " " + f.messages().subList(Math.max(0, f.messages().size() - 3), f.messages().size()));
            Native950ThievingPyramidPlunder.leave(f.player, null); tick(f, 3);
            f.level(Skills.THIEVING, 99);
            System.out.println("pp: entrance, mummy, HUD, trap, urns, chest, sarcophagus, doors, exits, clock, gate");
        }
    }

    // ------------------------------------------------------------------ multi-step chests on the wire
    static void chests() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("chestthief", new WorldTile(3218, 3256, 0))) {
            f.level(Skills.THIEVING, 120);
            WorldObject chest = new WorldObject(135682, 10, 0, 3218, 3258, 0);
            World.spawnObject(chest);
            try {
                int varbit = chest.getDefinitions().configFileId;
                f.approach(chest);
                f.objectClick(chest, 1, chest.getDefinitions().transforms[0]);
                java.util.List<Integer> bars = new java.util.ArrayList<>();
                for (int i = 0; i < 4; i++) bars.addAll(barTick(f));
                check(Native950ThievingChests.step(f.player, chest) >= 1, "the encrypted Pick lock click starts the chest");
                check(varbit(f, varbit) == Native950ThievingChests.step(f.player, chest), "the chest step reaches the client on varbit " + varbit + ": wire " + varbit(f, varbit));
                for (int i = 0; i < 20; i++) bars.addAll(barTick(f));
                check(bars.contains(49 * 1000 + 16 * 255 / 100) || bars.contains(49 * 1000 + 33 * 255 / 100), "the blue progress gauge (hitbar 49) shows picked steps: " + bars);
                check(bars.contains(-49), "the gauge is removed when the chest opens: " + bars);
                check(Native950ThievingChests.step(f.player, chest) == Native950ThievingChests.LOOTED_STEP && varbit(f, varbit) == Native950ThievingChests.LOOTED_STEP,
                        "looted step on the wire");
                check(!f.said("(3/6)"), "the step count is a progress bar, not a chat line");
                System.out.println("chest: step varbits on the wire, progress bar");
            } finally { World.removeObject(chest); }
        }
    }

    // ------------------------------------------------------------------ wire frames with PLAYER_INFO / NPC_INFO
    static final Native950EntityFrames ENTITIES = new Native950EntityFrames();
    /** One fixture tick that also encodes this player's PLAYER_INFO and NPC_INFO; returns the frames it produced. */
    static java.util.List<Native950QuestTestFixture.Frame> frameTick(Native950QuestTestFixture f) {
        if (ENTITIES.viewport(f.player) == null) { // admit the fixture's player once (the Native950MiningAcceptance recipe)
            f.player.getAppearence().generateAppearenceData();
            Native950World.SceneConfig scene = new Native950World.SceneConfig(f.player.getX(), f.player.getY(), f.player.getPlane(), f.index, 7, 0, 0, 0);
            for (com.rs.network.protocol.modern950.Native950Packets.Packet packet : ENTITIES.admit(f.player, scene, java.util.Collections.singletonList(f.player))) f.channel.write(packet);
            f.drain();
        }
        int from = f.frames.size(), x = f.player.getX(), y = f.player.getY(), plane = f.player.getPlane();
        f.input.beginTick(); f.player.processEntity(); f.player.processEntityUpdate(); f.input.afterMovement();
        com.rs.game.tasks.WorldTasksManager.processTasks(); Native950QuestNpcs.worldTick(); Native950BossHooks.worldTick();
        ENTITIES.beginFrames(java.util.Collections.singletonList(f.player));
        ENTITIES.encode(new Native950Frames.Frame(f.player, f.channel, java.util.Collections.singletonList(f.player), java.util.Collections.<NPC>emptyList(), null, false, 7, x, y, plane));
        f.view.synchronize(f.player, f.channel, 7, false);
        f.channel.write(com.rs.network.protocol.modern950.Native950Packets.tickEnd()); f.drain(); f.player.resetMasks();
        for (NPC n : World.getNPCs()) if (n != null && n.withinDistance(f.player, 15)) n.resetMasks();
        return new java.util.ArrayList<>(f.frames.subList(from, f.frames.size()));
    }
    static boolean contains(byte[] hay, byte[] needle) { outer: for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; } return false; }
    static boolean any(java.util.List<Native950QuestTestFixture.Frame> fs, ServerPacket kind, byte[] needle) { for (Native950QuestTestFixture.Frame fr : fs) if (fr.kind == kind && contains(fr.body, needle)) return true; return false; }
    /** PLAYER_INFO spotanim record head: 128-slot, id+128, id>>>8 (Native950BAraxxorVisualsAcceptance's independent encoder). */
    static boolean playerSpot(java.util.List<Native950QuestTestFixture.Frame> fs, int id) { for (int s = 0; s < 4; s++) if (any(fs, ServerPacket.PLAYER_INFO, new byte[]{(byte) (128 - s), (byte) (id + 128), (byte) (id >>> 8)})) return true; return false; }
    static void smart(java.io.ByteArrayOutputStream o, int value) { int v = value == -1 ? 0x7FFF : value; o.write(v >>> 8 & 255); o.write(v & 255); }
    /** NPC_INFO / PLAYER_INFO sequence block: four inline sequence smarts then delay 0. */
    static byte[] seqBlock(int seq) { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); for (int i = 0; i < 4; i++) smart(o, seq); o.write(0); return o.toByteArray(); }

    // ------------------------------------------------------------------ caught pickpocketing: stun presentation
    static void stun() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("stunthief", new WorldTile(3222, 3220, 0))) {
            f.level(Skills.THIEVING, 1); f.level(Skills.HITPOINTS, 99); f.player.heal(f.player.getMaxHitpoints());
            NPC man = NPC.createNative950Diagnostic(1, new WorldTile(3222, 3222, 0));
            Native950World.getInstance().addAuthoredNpc(man, null, 0);
            try {
                f.approachNpc(man);
                Native950ThievingTables.Target data = Native950Thieving.target(man, 3);
                check(data != null && data.key.equals("MAN"), "Man 1 is a level-1 pickpocket target (option 3)");
                com.rs.game.player.actions.thieving.PickPocketAction action = new com.rs.game.player.actions.thieving.PickPocketAction(man,
                        new Native950Thieving.Journey(man, 3, data, b -> b - 1, b -> b - 1));
                check(f.player.getActionManager().setAction(action), "pickpocket started");
                java.util.List<Native950QuestTestFixture.Frame> seen = new java.util.ArrayList<>();
                for (int i = 0; i < 5; i++) seen.addAll(frameTick(f));
                check(f.said("You fail to pick the pocket and are stunned."), "caught and stunned");
                check(playerSpot(seen, Native950Thieving.STUN_GRAPHIC), "PLAYER_INFO carries the stun spot animation 80");
                check(any(seen, ServerPacket.PLAYER_INFO, seqBlock(424)), "PLAYER_INFO carries the stunned sequence 424");
                int attack = Native950NpcAttackAnimations.attackFor(1);
                check(any(seen, ServerPacket.NPC_INFO, seqBlock(attack >= 0 ? attack : Native950Thieving.PUNCH)), "NPC_INFO carries the target's attack sequence " + (attack >= 0 ? attack : 422));
                boolean talk = false;
                for (Native950QuestTestFixture.Frame fr : seen) if (fr.kind == ServerPacket.NPC_INFO && new String(fr.body, java.nio.charset.StandardCharsets.ISO_8859_1).contains("What do you think you're doing?")) talk = true;
                check(talk, "NPC_INFO carries the target's line");
                System.out.println("stun: spot 80, sequence 424, target attack sequence and line on the wire");
            } finally { man.finish(); }
        }
    }

    // ------------------------------------------------------------------ lock-outs
    static NPC spawnNpc(int id, int x, int y, int plane) {
        NPC n = NPC.createNative950Diagnostic(id, new WorldTile(x, y, plane));
        Native950World.getInstance().addAuthoredNpc(n, null, 0);
        return n;
    }
    /** One pickpocket attempt on {@code n} through the real Journey with the success roll pinned to fail or succeed. */
    static void attempt(Native950QuestTestFixture f, NPC n, boolean fail) {
        f.approachNpc(n);
        Native950ThievingTables.Target data = null; int option = -1;
        for (int o = 1; o <= 5 && data == null; o++) { data = Native950Thieving.target(n, o); option = o; }
        check(data != null, "pickpocket target " + n.getId());
        if (fail) { // past the fresh-target boost, so the pinned roll can fail (a 25% boost keeps any level at 100%)
            f.player.getTemporaryAttributtes().put("native950.thieving.target", n.getIndex() + ":" + n.getId());
            f.player.getTemporaryAttributtes().put("native950.thieving.attempts", 400);
        }
        com.rs.game.player.actions.thieving.PickPocketAction action = new com.rs.game.player.actions.thieving.PickPocketAction(n,
                new Native950Thieving.Journey(n, option, data, fail ? b -> b - 1 : b -> 0, b -> b - 1));
        f.player.getActionManager().setAction(action);
        tick(f, 4);
        f.player.getActionManager().forceStop(); f.player.unlock(); tick(f, 1);
    }
    static void lockOut() throws Exception {
        long[] now = {1_000_000L};
        Native950ThievingSkills15LockOut.clock = () -> now[0];
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("lockthief", new WorldTile(3222, 3220, 0))) {
            f.level(Skills.THIEVING, 99); f.level(Skills.HITPOINTS, 99); f.player.heal(f.player.getMaxHitpoints());
            Native950BuffBar.attach(f.player); Native950BuffBar.bootstrap(f.player); tick(f, 1); // a live login attaches the buff bar with the ability book
            check(Native950BuffBar.mounted(f.player), "the buff and debuff bars are mounted");
            // --- The Arc: Waiko islanders, three strikes, 30 s per-islander alert, 5 minutes, debuff 35828.
            NPC a = spawnNpc(23465, 3222, 3222, 0), b = spawnNpc(23466, 3224, 3222, 0), c = spawnNpc(23467, 3220, 3222, 0);
            try {
                attempt(f, a, true);
                check(f.said("You have raised this islander's suspicions. 1 out of 3 strikes."), "strike 1 line " + f.messages().subList(Math.max(0, f.messages().size() - 6), f.messages().size()));
                attempt(f, a, false);
                check(f.said("This islander is too alert to be pickpocketed right now."), "the islander who caught you is alert for 30 seconds");
                attempt(f, b, true);
                check(f.said("The islanders here are starting to notice your sneaky ways. 2 out of 3 strikes. They'll catch you next time."), "strike 2 line");
                double xp = f.xp(Skills.THIEVING);
                attempt(f, a, false);
                check(f.xp(Skills.THIEVING) > xp, "a second islander catching you lifts the first one's ban");
                attempt(f, c, true);
                check(f.said("The islanders here are wise to your thieving ways!"), "strike 3 line");
                check(Native950BuffBar.shown(f.player, 35828) > 0, "Waiko pickpocketing cooldown debuff (struct 35828) on the bar");
                xp = f.xp(Skills.THIEVING);
                attempt(f, b, false);
                check(f.xp(Skills.THIEVING) == xp && f.said("The Waiko islanders are alert to your thieving ways"), "all Waiko islanders refuse for 5 minutes");
                now[0] += 5 * 60_000L; tick(f, 2);
                check(f.said("Waiko's villagers have forgotten about your pickpocketing."), "forgotten after 5 minutes");
                check(Native950BuffBar.shown(f.player, 35828) < 0, "debuff removed");
                attempt(f, b, false);
                check(f.xp(Skills.THIEVING) > xp, "pickpocketing works again");
            } finally { a.finish(); b.finish(); c.finish(); }
            // --- Prifddinas: clan strikes, 20 minutes in tag 390, elf thieving reset token through the 720 window.
            NPC w1 = spawnNpc(20129, 3222, 3222, 0), w2 = spawnNpc(20131, 3224, 3222, 0), w3 = spawnNpc(20133, 3220, 3222, 0);
            try {
                attempt(f, w1, true);
                check(f.said("You have raised Clan Iorwerth suspicions. 1 out of 3 strikes."), "clan strike 1 line");
                attempt(f, w2, true);
                check(f.said("Clan Iorwerth is starting to notice your sneaky ways. 2 out of 3 strikes. They'll catch you the next time."), "clan strike 2 line");
                attempt(f, w3, true);
                check(f.said("Oh dear, they've caught you and they've warned the rest of clan Iorwerth."), "clan strike 3 line");
                check(Native950BuffBar.shown(f.player, 35822) > 0, "Iorwerth pickpocketing cooldown debuff (struct 35822)");
                Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(f.player);
                check(s.clanUnlock[0] == now[0] + 20 * 60_000L, "20-minute real-time lock saved in tag 390");
                now[0] += 10 * 60_000L; tick(f, 2);
                check(Native950ThievingSkills15LockOut.refusal(f.player, w1, Native950Thieving.target(w1, 1)) != null, "still locked after 10 minutes");
                f.give(Native950ThievingSkills15LockOut.RESET_TOKEN, 1);
                f.itemOption(f.slot(Native950ThievingSkills15LockOut.RESET_TOKEN), 1); tick(f, 2);
                check(Native950OptionSelector.isOpen(f.player), "Activate opens the 720 Select an option window");
                f.select(1); tick(f, 2);
                check(f.amount(Native950ThievingSkills15LockOut.RESET_TOKEN) == 0 && Native950ThievingSkills15LockOut.refusal(f.player, w1, Native950Thieving.target(w1, 1)) == null,
                        "the token resets Clan Iorwerth and is consumed");
                check(f.said("Clan Iorwerth has forgotten about your pickpocketing."), "reset line");
            } finally { w1.finish(); w2.finish(); w3.finish(); }
            // --- Rogues' Castle: one catch locks that floor for 200 logged-in ticks.
            NPC r0 = spawnNpc(187, 3284, 3929, 0), r0b = spawnNpc(187, 3286, 3929, 0), r1 = spawnNpc(187, 3288, 3931, 1);
            try {
                attempt(f, r0, true);
                check(f.said("You fail to pick the pocket and are stunned."), "a rogue stuns");
                f.player.unlock(); tick(f, 6); f.player.unlock();
                double xp = f.xp(Skills.THIEVING);
                attempt(f, r0b, false);
                check(f.xp(Skills.THIEVING) == xp && f.said("The rogues on the ground floor are watching you too closely."), "the ground floor's rogues refuse");
                attempt(f, r1, false);
                check(f.xp(Skills.THIEVING) > xp, "a rogue on another floor can still be pickpocketed");
                tick(f, 200);
                check(f.said("The rogues on the ground floor have forgotten about your actions."), "forgotten after 2 minutes of logged-in time");
            } finally { r0.finish(); r0b.finish(); r1.finish(); }
            System.out.println("lockout: Arc strikes/alert/5 min + debuff 35828, Prif clan strikes/20 min + debuff 35822 + reset token 720, Rogues' Castle floor");
        } finally { Native950ThievingSkills15LockOut.clock = System::currentTimeMillis; }
    }

    // ------------------------------------------------------------------ Thieves' Guild training floor
    static NPC npcById(int id) { for (NPC n : World.getNPCs()) if (n != null && n.getId() == id && !n.hasFinished()) return n; return null; }
    /** Continue through chat boxes until a menu (1188) is up or the conversation ends. */
    static void untilMenu(Native950QuestTestFixture f) {
        for (int i = 0; i < 12; i++) { int d = f.dialogue(); if (d == 1188 || d <= 0) return; f.cont(); tick(f, 1); }
    }
    static void finishDialogue(Native950QuestTestFixture f) {
        for (int i = 0; i < 12 && f.dialogue() > 0; i++) { if (f.dialogue() == 1188) f.choose(1); else f.cont(); tick(f, 1); }
    }
    /** Stand on a tile beside a wall decoration from which the engine's reach test accepts it (the fourth-pass safe recipe). */
    static boolean standBeside(Native950QuestTestFixture f, WorldObject o) {
        int[][] offsets = {{0, 0}, {0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int[] d : offsets) { f.move(o.getX() + d[0], o.getY() + d[1], o.getPlane()); if (Native950ThievingSkills15Guild.inReach(f.player, o)) return true; }
        return false;
    }
    static void guild() throws Exception {
        long[] now = {1_830_000_000_000L}; // Thu 29 Jan 2028 06:40 UTC (a Wednesday-00:00 week boundary lies 6 days 17 h ahead)
        Native950ThievingSkills15Guild.clock = () -> now[0];
        Native950ThievingSkills15Guild.rolls = b -> 0;
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("guildthief", new WorldTile(4764, 5790, 0))) {
            f.level(Skills.THIEVING, 50); f.level(Skills.HITPOINTS, 99); f.player.heal(f.player.getMaxHitpoints());
            int region = Native950ThievingSkills15Guild.REGION;
            check(new WorldTile(4768, 5792, 0).getRegionId() == region, "the expanded guild is map square 19034");
            check(Native950BossHooks.populateRegion(region) == 8, "the eight guild trainers and volunteers are placed on their wiki pins");
            check(Native950BossHooks.populateRegion(region) == 0, "a second populate places nothing");
            NPC volunteer = npcById(11282), trainer = npcById(11281), cosher = npcById(11288), advanced = npcById(11296);
            check(volunteer != null && volunteer.matches(new WorldTile(4762, 5796, 0)) && trainer != null && cosher != null && advanced != null, "volunteer 11282 at 4762,5796; trainer, coshing volunteer and advanced trainer placed");
            // Login inside the guild publishes this player's fresh practice chests/doors (form 1) and the hanky pouch varbit.
            f.frames.clear(); new Native950BSysThieving().onLogin(f.player); f.drain();
            check(varbit(f, 60458) == 1 && varbit(f, 60463) == 1 && varbit(f, 24572) == 1 && varbit(f, 55961) == 1, "fresh chests and cell doors are published as form 1 (Pick lock / locked)");
            check(varbit(f, 9047) == 0, "hanky points varbit 9047 starts at 0");
            check("Thieves' Guild IV".equals(new Native950RegionMusicCatalog().lookup(region).name) && "Tomb Raider".equals(new Native950RegionMusicCatalog().lookup(7749).name)
                    && "Tomb Raider".equals(new Native950RegionMusicCatalog().lookup(7750).name), "regional music: Thieves' Guild IV in the expanded guild, Tomb Raider in the pyramid and its lobby");

            // --- Pickpocketing volunteer at level 50: 51.3 XP (wiki table) and a blue hanky per success, auto-repeating.
            double xp = f.xp(Skills.THIEVING);
            f.approachNpc(volunteer); f.npcClick(volunteer, 3); tick(f, 4);
            f.player.getActionManager().forceStop(); tick(f, 1);
            double delta = f.xp(Skills.THIEVING) - xp; int k = (int) Math.round(delta / 51.3);
            check(f.said("You attempt to pick the volunteer's pocket."), "volunteer attempt line");
            check(k >= 1 && Math.abs(delta - k * 51.3) < 1.0e-6, "level-50 volunteer pays 51.3 XP per success: " + delta);
            check(Native950ThievingSkills15Guild.points(f.player) == k && varbit(f, 9047) == k, "one hanky point per success, published to varbit 9047: " + k);
            check(f.said("You retrieve a blue handkerchief and hand it back to the staff member.") && f.said("You gain a hanky point."), "blue hanky lines");
            check(Native950CurrencyPouch.balance(f.player, 40) == k, "the currency pouch reads row 2254 (currency 40) from varbit 9047");
            // A caught attempt: 1 life point, the standard stun, "Spotted you.".
            Native950ThievingSkills15Guild.rolls = b -> b - 1;
            f.approachNpc(volunteer); f.npcClick(volunteer, 3); tick(f, 4);
            check(f.said("You fail to pick the staff member's pocket.") && f.said("You've been stunned."), "caught by the volunteer: stunned (the tick helper lifts the wall-clock lock itself): " + f.messages().subList(Math.max(0, f.messages().size() - 6), f.messages().size()));
            tick(f, 6); f.player.unlock();
            Native950ThievingSkills15Guild.rolls = b -> 0;
            // The weekly cap at level 50: 4 x (10 + 5) = 60 points.
            check(Native950ThievingSkills15Guild.maxPoints(50) == 60 && Native950ThievingSkills15Guild.maxPoints(99) == 84 && Native950ThievingSkills15Guild.maxPoints(9) == 44, "hanky cap 4 x (10 + floor(level/9))");
            Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(f.player); s.hanky = 60; Native950ThievingSkills15State.write(f.player, s);
            f.approachNpc(trainer); f.npcClick(trainer, 3); tick(f, 4); f.player.getActionManager().forceStop(); tick(f, 1);
            check(f.said("You retrieve a blue handkerchief and hand it back to the trainer.") && f.said("You have reached the maximum number of hanky points allowed at your level.") && Native950ThievingSkills15Guild.points(f.player) == 60, "at the cap the hanky is refused with the red line");
            // --- Check-points: claim 60 points at level 50 = 2,700 XP (wiki table); the week then allows no more.
            xp = f.xp(Skills.THIEVING);
            f.approachNpc(volunteer); f.npcClick(volunteer, 4); tick(f, 2);
            untilMenu(f); check(f.dialogue() == 1188, "Check-points offers its three options");
            f.choose(2); tick(f, 1); finishDialogue(f);
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 2700) < 1.0e-6 && Native950ThievingSkills15Guild.points(f.player) == 0 && varbit(f, 9047) == 0, "claiming 60 points at level 50 pays 2,700 Thieving XP and empties the pouch row: " + (f.xp(Skills.THIEVING) - xp));
            s = Native950ThievingSkills15State.read(f.player); s.hanky = 10; Native950ThievingSkills15State.write(f.player, s);
            xp = f.xp(Skills.THIEVING);
            f.approachNpc(volunteer); f.npcClick(volunteer, 4); tick(f, 2); untilMenu(f); f.choose(2); tick(f, 1); finishDialogue(f);
            check(f.xp(Skills.THIEVING) == xp && Native950ThievingSkills15Guild.points(f.player) == 10, "the week's maximum was already claimed: nothing more is paid");
            now[0] += 7L * 86_400_000L; // next Wednesday has passed
            f.approachNpc(volunteer); f.npcClick(volunteer, 4); tick(f, 2); untilMenu(f); f.choose(2); tick(f, 1); finishDialogue(f);
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 450) < 1.0e-6 && Native950ThievingSkills15Guild.points(f.player) == 0, "a new week: 10 points pay 450 XP (2,700 x 10/60)");

            // --- Mark 2 dummy: refused above level 8; at level 1 it pays 8 XP a pick.
            WorldObject mark = obj(52317, 4761, 5792);
            f.approach(mark); f.objectClick(mark, 1, 52317); tick(f, 3);
            check(f.said("You're far too skilled to learn anything from this dummy."), "Mark 2 refuses a level-50 thief");
            f.level(Skills.THIEVING, 1); xp = f.xp(Skills.THIEVING);
            f.approach(mark); f.objectClick(mark, 1, 52317); tick(f, 4); f.player.getActionManager().forceStop(); tick(f, 1);
            delta = f.xp(Skills.THIEVING) - xp;
            check(delta >= 8 && Math.abs(delta - Math.round(delta / 8) * 8) < 1.0e-6 && f.said("You pick the dummy's pocket."), "Mark 2 pays 8 XP per pick at level 1: " + delta);
            f.level(Skills.THIEVING, 50);

            // --- Wall safe: 75 XP and a blue hanky; a failure is a rubber-spike stun with no damage.
            WorldObject safe = obj(52306, 4769, 5801);
            xp = f.xp(Skills.THIEVING); int points = Native950ThievingSkills15Guild.points(f.player);
            check(standBeside(f, safe), "a reachable tile beside the wall safe");
            f.objectClick(safe, 1, 52306); tick(f, 8); f.player.getActionManager().forceStop(); tick(f, 1);
            delta = f.xp(Skills.THIEVING) - xp;
            check(delta >= 75 && Math.abs(delta - Math.round(delta / 75) * 75) < 1.0e-6 && Native950ThievingSkills15Guild.points(f.player) == points + (int) Math.round(delta / 75), "wall safe: 75 XP and one hanky per crack: " + delta + " at " + f.player + " reach=" + Native950ThievingSkills15Guild.inReach(f.player, safe) + " ours=" + Native950ThievingSkills15Guild.ours(safe) + " " + f.messages().subList(Math.max(0, f.messages().size() - 4), f.messages().size()));
            Native950ThievingSkills15Guild.rolls = b -> b - 1;
            int hp = f.player.getHitpoints();
            f.objectClick(safe, 1, 52306); tick(f, 8);
            check(f.said("Rubber spikes spring from the floor and stun you.") && f.player.getHitpoints() == hp, "rubber spikes stun without damage");
            tick(f, 6); f.player.unlock();
            Native950ThievingSkills15Guild.rolls = b -> 0;

            // --- North cell door 135667 (4776,5789): seven picks from the corridor tile unlock it (210 XP), Open walks in and it re-locks.
            f.move(4776, 5788, 0); tick(f, 1);
            WorldObject door = obj(135667, 4776, 5789);
            check(World.isFloorFree(0, 4776, 5789) && World.isFloorFree(0, 4776, 5788), "the cell tile and the corridor tile are walkable");
            xp = f.xp(Skills.THIEVING);
            f.objectClick(door, 1, 52302); tick(f, 3 * 7 + 3);
            check(varbit(f, 24572) == 8 && f.said("You pick the lock and unlock the door."), "seven picks unlock the north door (form 8): " + varbit(f, 24572));
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 210) < 1.0e-6, "the north door pays 210 XP in seven chunks: " + (f.xp(Skills.THIEVING) - xp));
            f.objectClick(door, 1, 52303); tick(f, 3);
            check(f.player.matches(new WorldTile(4776, 5789, 0)) && varbit(f, 24572) == 1, "Open on the unlocked door walks into the cell and the door re-locks: " + f.player + " " + varbit(f, 24572));
            // --- Practice chest 135674 (4776,5790): six picks (60 XP) open it, Search gives the blue hanky, 45 s later it is fresh again.
            WorldObject chest = obj(135674, 4776, 5790);
            xp = f.xp(Skills.THIEVING); points = Native950ThievingSkills15Guild.points(f.player);
            f.objectClick(chest, 1, 52296); tick(f, 3 * 6 + 3);
            check(varbit(f, 60458) == 7 && f.said("You pick the last of the chest's locks and it swings open."), "six picks open the north chest (form 7): " + varbit(f, 60458));
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 60) < 1.0e-6, "the north chest pays 60 XP in six chunks: " + (f.xp(Skills.THIEVING) - xp));
            f.objectClick(chest, 1, 52297); tick(f, 2);
            check(f.said("There is a single blue handkerchief inside.") && Native950ThievingSkills15Guild.points(f.player) == points + 1 && varbit(f, 60458) == 0, "Search: one hanky point, the chest is emptied (form 0)");
            tick(f, 75);
            check(varbit(f, 60458) == 1, "the chest respawns 45 seconds later (form 1)");
            xp = f.xp(Skills.THIEVING);
            f.objectClick(door, 1, 52302); tick(f, 3);
            check(f.player.matches(new WorldTile(4776, 5788, 0)) && f.xp(Skills.THIEVING) == xp, "opening the door from inside walks out without experience");

            // --- Coshing: Loot/Knock-out gates, Lure dialogue, knock-out, three red hankies.
            f.move(4757, 5790, 0); tick(f, 1);
            f.approachNpc(cosher); f.npcClick(cosher, 3); tick(f, 2);
            check(f.said("You should knock him out before attempting to loot him."), "Loot before a knock-out is refused");
            f.approachNpc(cosher); f.npcClick(cosher, 5); tick(f, 2);
            check(f.dialogue() == 1191, "Knock-out without a rubber cosh: the player's own line");
            finishDialogue(f);
            f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_WEAPON, new Item(18644));
            f.approachNpc(cosher); f.npcClick(cosher, 5); tick(f, 2);
            check(f.dialogue() == 1191, "Knock-out before a lure: 'I need to divert his attention first.'");
            finishDialogue(f);
            f.approachNpc(cosher); f.npcClick(cosher, 4); tick(f, 2);
            check(f.dialogue() == 1191, "Lure: the player's distraction line");
            f.cont(); tick(f, 1);
            check(f.dialogue() == 1184, "the volunteer answers (Oh nooooo!)");
            f.cont(); tick(f, 1);
            check(Native950ThievingSkills15Guild.lured(f.player, cosher), "the volunteer is distracted");
            f.approachNpc(cosher); f.npcClick(cosher, 5); tick(f, 3);
            check(f.said("You smack the trainer over the head as politely as you can.") && Native950ThievingSkills15Guild.knockedOut(f.player, cosher), "knocked out");
            xp = f.xp(Skills.THIEVING); points = Native950ThievingSkills15Guild.points(f.player);
            for (int i = 0; i < 3; i++) { f.approachNpc(cosher); f.npcClick(cosher, 3); tick(f, 2); }
            double cosh = Native950ThievingSkills15Guild.coshXpTenths(50) / 10.0;
            check(Math.abs(cosh - 138.5) < 1.0e-9, "coshing XP at level 50 is 138.5 (wiki formula x 2.7)");
            check(Math.abs(f.xp(Skills.THIEVING) - xp - 3 * cosh) < 1.0e-6 && Native950ThievingSkills15Guild.points(f.player) == points + 12, "three loots: 3 x 138.5 XP and 12 hanky points: " + (f.xp(Skills.THIEVING) - xp) + " / " + (Native950ThievingSkills15Guild.points(f.player) - points));
            check(f.said("You empty the man's pocket and drape the red handkerchief over him.") && f.said("You gain 4 hanky points."), "red hanky lines");
            tick(f, 4);
            check(!Native950ThievingSkills15Guild.knockedOut(f.player, cosher), "the volunteer comes round");
            f.approachNpc(cosher); f.npcClick(cosher, 3); tick(f, 2);
            check(f.said("You should knock him out before attempting to loot him."), "an awake volunteer cannot be looted");
            System.out.println("guild: population, volunteer XP/hanky/cap, Check-points claim + weekly limit, Mark 2, wall safe, cell door, practice chest, coshing, music, pouch varbit");
        } finally { Native950ThievingSkills15Guild.clock = System::currentTimeMillis; Native950ThievingSkills15Guild.rolls = b -> java.util.concurrent.ThreadLocalRandom.current().nextInt(b); }
    }

    // ------------------------------------------------------------------ pinned pickpocket targets the world never placed
    static void spawns() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("spawnthief", new WorldTile(3340, 2950, 0))) {
            f.level(Skills.THIEVING, 99); f.level(Skills.HITPOINTS, 99); f.player.heal(f.player.getMaxHitpoints());
            int total = 0;
            for (int region : Native950ThievingSkills15Spawns.regions()) {
                int expected = Native950ThievingSkills15Spawns.rowsIn(region), placed = Native950BossHooks.populateRegion(region);
                check(placed == expected, "region " + region + " places its " + expected + " pinned targets: " + placed);
                check(Native950BossHooks.populateRegion(region) == 0, "a second populate of " + region + " places nothing");
                total += placed;
            }
            check(total == Native950ThievingSkills15Spawns.ROWS.length && total == 31, "31 pinned targets placed across " + Native950ThievingSkills15Spawns.regions().size() + " regions");
            int bound = 0;
            for (NPC n : World.getNPCs()) {
                if (n == null || n.hasFinished() || !Native950ThievingSkills15Spawns.authoredRow(n.getId(), n.getX(), n.getY(), n.getPlane())) continue;
                check(Native950Thieving.target(n, 3) != null, "placed " + n.getId() + " at " + n + " is a Pickpocket target (option 3)");
                check(World.isFloorFree(n.getPlane(), n.getX(), n.getY()), "placed " + n.getId() + " stands on floor: " + n);
                bound++;
            }
            check(bound == 31, "every placed NPC is a bound target: " + bound);
            // A real pickpocket through the Journey on a placed Menaphite Thug pays the table's base XP.
            NPC thug = null;
            for (NPC n : World.getNPCs()) if (n != null && n.getId() == 1905 && n.matches(new WorldTile(3338, 2950, 0))) thug = n;
            check(thug != null, "Menaphite Thug 1905 stands on the wiki pin 3338,2950");
            Native950ThievingTables.Target row = Native950Thieving.target(thug, 3);
            double xp = f.xp(Skills.THIEVING);
            attempt(f, thug, false);
            check(Math.abs(f.xp(Skills.THIEVING) - xp - row.baseXp) < 1.0e-6, "pickpocketing the placed thug pays the wiki row's " + row.baseXp + " XP: " + (f.xp(Skills.THIEVING) - xp));
            System.out.println("spawns: 31 wiki-pinned targets (Menaphite Thug, Monkey knife fighter, Goebie scavenger, dig-site archaeologists) placed once per region, bound, pickpocketable");
        }
    }
}
