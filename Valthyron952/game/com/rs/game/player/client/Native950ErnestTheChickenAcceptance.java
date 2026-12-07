package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.rs.game.player.client.Native950ErnestTheChicken.*;

/**
 * Ernest the Chicken end to end on the paired 950 cache and map, through encrypted client inputs only:
 * Veronica, the top-floor professor, poison on fish food, the fountain's piranhas, the compost heap and the
 * grimy-key door, the candle sconce, the basement ladder, the wiki's own lever solution door by door (levers
 * and doors read back as varps 2184/2186), the oil can, the exit lever, the hand-over and the completion
 * pipeline; a second character proves the saved pending reward. Every stage is saved and restored through the
 * real codec in memory.
 */
public final class Native950ErnestTheChickenAcceptance {
    private static int checks, relogs, inputs;
    private static final List<NPC> placed = new ArrayList<>();
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950ErnestTheChicken.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS Ernest the Chicken: " + checks + " checks, " + inputs + " encrypted inputs, " + relogs
                + " in-memory save/relog rounds; Veronica, Oddenstein, poisoned fish food and the fountain, compost key and locked door, sconce, "
                + "the wiki lever solution over varps 2184/2186, oil can, exit lever, 4 QP with 3,000 coins/10 eggs/300 feathers, saved pending reward, completion after a walk-away mid-narration");
    }
    private static NPC find(int id, WorldTile near) {
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getPlane() == near.getPlane() && n.withinDistance(near, 3)) return n;
        throw new AssertionError("NPC " + id + " not placed near " + near);
    }
    private static WorldObject object(int id, int x, int y, int plane, int slot) {
        WorldTile t = new WorldTile(x, y, plane); World.getRegion(t.getRegionId(), true);
        WorldObject o = World.getObjectWithSlot(t, slot); check(o != null && o.getId() == id, "map object " + id + " at " + t + " slot " + slot + " got " + o); return o;
    }
    private static int through(Native950QuestTestFixture f, int max) {
        int pages = 0;
        while (f.player.getDialogueManager().hasDialogue() && f.dialogue() != 1188 && pages < max) { f.cont(); pages++; }
        return pages;
    }
    private static void finish(Native950QuestTestFixture f) { through(f, 40); check(!f.player.getDialogueManager().hasDialogue(), "conversation ends"); }
    private static boolean routes(Player p, int x, int y) {
        int n = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), 1, new FixedTileStrategy(x, y), false);
        return n >= 0 && !RouteFinder.lastIsAlternative();
    }
    private static int leverVarp(Native950QuestTestFixture f) { Integer v = f.varps.get(LEVER_VARP); return v == null ? 0 : v; }
    private static int doorVarp(Native950QuestTestFixture f) { Integer v = f.varps.get(DOOR_VARP); return v == null ? 0 : v; }
    /** Pull lever {@code index} (0 = A) with the form the client currently draws. */
    private static void pull(Native950QuestTestFixture f, WorldObject[] levers, int index) {
        int[] l = LEVERS[index]; boolean up = (leverVarp(f) >> (index + 1) & 1) != 0;
        f.approach(levers[index]); f.objectClick(levers[index], 1, up ? l[5] : l[4]); f.run(2);
        check((leverVarp(f) >> (index + 1) & 1) == (up ? 0 : 1), "lever " + (char) ('A' + index) + " toggles on the wire: varp 2184 = " + leverVarp(f));
        check(f.said("You pull lever " + (char) ('A' + index) + (up ? " down." : " up.")) && f.said("You hear a clunk."), "lever line " + (char) ('A' + index));
    }
    /** Walk through door {@code number} from the side the player is on, with the door's open form. */
    private static void through(Native950QuestTestFixture f, WorldObject[] doors, int number) {
        int[] d = DOORS[number - 1];
        int bit = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(d[4]).startBit;
        check((doorVarp(f) >> bit & 1) == 1, "door " + number + " is open on the wire (varp 2186 = " + doorVarp(f) + ")");
        WorldTile a = new WorldTile(d[7], d[8], 0), b = new WorldTile(d[9], d[10], 0);
        // The router walks the player to the side tile it can reach (Native950ErnestTheChicken.approach); the door itself cannot be routed through.
        WorldTile from = f.player.matches(a) || routes(f.player, a.getX(), a.getY()) ? a : b;
        check(f.player.matches(from) || routes(f.player, from.getX(), from.getY()), "door " + number + ": a side is reachable from " + f.player);
        WorldTile to = from == a ? b : a;
        check(f.player.matches(to) || !routes(f.player, to.getX(), to.getY()), "door " + number + ": the far side is walled off from " + f.player);
        f.objectClick(doors[number - 1], 1, d[6]); f.run(12);
        check(f.player.getX() == to.getX() && f.player.getY() == to.getY(), "door " + number + " passes " + from + " -> " + to + ", now " + f.player);
        f.player.unlock(); // Player.lock is wall-clock (600 ms a tick); the fixture's ticks run faster than that
    }

    private static void run() throws Exception {
        Native950QuestTestFixture f = null;
        try {
            // ---- population ----------------------------------------------------------------------------------
            java.util.Set<Integer> regions = new java.util.TreeSet<>();
            for (WorldTile t : new WorldTile[]{VERONICA_TILE, ODDENSTEIN_TILE, CHICKEN_TILE}) { regions.add(t.getRegionId()); World.getRegion(t.getRegionId(), true); }
            int count = 0; for (int r : regions) count += Native950ErnestTheChicken.populateRegion(r);
            check(count == 3, "Veronica, Oddenstein and the chicken placed: " + count);
            int again = 0; for (int r : regions) again += Native950ErnestTheChicken.populateRegion(r);
            check(again == 0, "population is idempotent");
            NPC veronica = find(VERONICA, VERONICA_TILE), oddenstein = find(ODDENSTEIN, ODDENSTEIN_TILE), chicken = find(CHICKEN, CHICKEN_TILE);
            placed.add(veronica); placed.add(oddenstein); placed.add(chicken);
            WorldObject fountain = object(FOUNTAIN, 3087, 3334, 0, 2), compost = object(COMPOST, 3085, 3360, 0, 2), keyDoor = object(KEY_DOOR, 3107, 3368, 0, 0),
                    sconce = object(SCONCE, 3097, 3360, 0, 1), exitLever = object(EXIT_LEVER, 3096, 3357, 0, 1), ladderDown = object(133, 3092, 3362, 0, 2),
                    ladderUp = object(32015, 3117, 9754, 0, 2), topLadder = object(47574, 3105, 3363, 1, 2);
            WorldObject[] levers = new WorldObject[LEVERS.length], doors = new WorldObject[DOORS.length];
            for (int i = 0; i < LEVERS.length; i++) levers[i] = object(LEVERS[i][0], LEVERS[i][1], LEVERS[i][2], 0, 1);
            for (int i = 0; i < DOORS.length; i++) doors[i] = object(DOORS[i][1], DOORS[i][2], DOORS[i][3], 0, 2);

            f = new Native950QuestTestFixture("ernest-probe", new WorldTile(3110, 3332, 0));
            Player p = f.player;
            check(Native950QuestRegistry.implemented(QUEST_KEY) && Native950QuestCatalog.get(QUEST_KEY).points == 4, "registry owns catalogue key 5, 4 QP");
            int qp = Native950QuestRegistry.questPoints(p);

            // ---- stage 0: Veronica ---------------------------------------------------------------------------
            f.talk(oddenstein); f.cont(); check(f.dialogue() == 1188, "pre-quest professor: machine/house menu"); f.choose(2); finish(f); check(stage(p) == 0, "the professor does not start the quest");
            f.move(3110, 3332, 0);
            f.talk(veronica); through(f, 10); check(f.dialogue() == 1188, "accept menu after Veronica's three pages");
            f.choose(2); finish(f); check(stage(p) == 0, "Not Right Now");
            f.talk(veronica); through(f, 10); f.choose(1);
            check(stage(p) == STARTED && f.varps.get(QUEST_VARP) == STARTED, "Accept: varp 2183 = 1 on the wire");
            finish(f);
            f = relog(f, STARTED); p = f.player;

            // ---- stage 1: the top floor ------------------------------------------------------------------------
            f.approach(topLadder); f.objectClick(topLadder, 1, 47574); f.run(4);
            check(p.getPlane() == 2, "the plane-1 ladder climbs to the top floor: " + p);
            f.sync(); check(f.view.canInteract(p, chicken.getIndex()), "the chicken (multi-NPC 3290) is drawn before completion");
            f.talk(oddenstein); check(f.dialogue() == 1184, "professor greets"); through(f, 5); check(f.dialogue() == 1188, "three-way menu");
            f.choose(1); through(f, 20); check(f.dialogue() == 1188, "Veronica/change menu");
            f.choose(1); through(f, 40);
            check(stage(p) == BRIEFED && f.varps.get(QUEST_VARP) == BRIEFED, "the professor's brief reaches stage 2 on the wire");
            finish(f);
            f = relog(f, BRIEFED); p = f.player;
            f.move(3110, 3332, 0); f.talk(veronica); f.cont(); check(f.dialogue() == 1191 && f.text(1191, 10) != null && f.text(1191, 10).contains("he's a chicken"), "Veronica's stage-2 exchange"); finish(f);

            // ---- the pressure gauge ------------------------------------------------------------------------------
            f.give(FISH_FOOD, 2); f.give(POISON, 1);
            f.useItemOnItem(POISON, FISH_FOOD);
            check(f.amount(POISONED_FOOD) == 1 && f.amount(POISON) == 0 && f.amount(FISH_FOOD) == 1 && f.said("You poison the fish food."), "poison on fish food");
            f.approach(fountain);
            int hp = p.getHitpoints();
            f.objectClick(fountain, 1, FOUNTAIN); f.run(2); through(f, 5);
            check(f.said("Something in the water bites you.") && p.getHitpoints() == hp - 1 && f.amount(GAUGE) == 0, "piranhas bite for 10 LP (one engine unit) and keep the gauge");
            finish(f);
            f.useItemOnObject(FISH_FOOD, fountain); f.run(3);
            check(f.amount(FISH_FOOD) == 0 && f.said("Now they seem hungrier than ever!") && (Native950QuestProgress.flags(p, QUEST_KEY) & POISONED) == 0, "plain fish food feeds them");
            f.useItemOnObject(POISONED_FOOD, fountain); f.run(3);
            check(f.amount(POISONED_FOOD) == 0 && f.said("...then die and float to the surface.") && (Native950QuestProgress.flags(p, QUEST_KEY) & POISONED) != 0, "poisoned fish food kills them");
            f = relog(f, BRIEFED); p = f.player;
            check((Native950QuestProgress.flags(p, QUEST_KEY) & POISONED) != 0, "dead piranhas survive the relog");
            f.approach(fountain); f.objectClick(fountain, 1, FOUNTAIN); f.run(2); through(f, 5);
            check(f.amount(GAUGE) == 1 && f.said("You retrieve the pressure gauge from the fountain."), "Search retrieves the gauge");
            finish(f);
            f.give(1511, 1); f.run(2); f.useItemOnObject(1511, fountain); f.run(3); check(f.dialogue() == 1191, "'I don't think I want to use that water any more.'"); finish(f);
            while (com.rs.game.player.client.Native950Skilling.consumeItem(p, 1511, 1)) { }

            // ---- the rubber tube ----------------------------------------------------------------------------------
            f.move(3107, 3369, 0);
            check(!routes(p, 3110, 3366), "the tube room is closed from the corridor");
            f.objectClick(keyDoor, 1, KEY_DOOR); f.run(3);
            check(f.said("The door is locked.") && !routes(p, 3110, 3366), "no key: 'The door is locked.'");
            f.approach(compost); f.objectClick(compost, 1, COMPOST); f.run(3);
            check(f.amount(KEY) == 1 && f.said("...and find a small key."), "the compost heap yields the grimy key");
            f.objectClick(compost, 1, COMPOST); f.run(3); check(f.amount(KEY) == 1 && f.said("...and find nothing of interest."), "only one key");
            f.move(3107, 3369, 0); f.objectClick(keyDoor, 1, KEY_DOOR); f.run(3);
            check(routes(p, 3110, 3366), "the grimy key opens the door");
            f.give(TUBE, 1);
            f.move(3110, 3367, 2); f.talk(oddenstein); f.cont(); check(f.text(1191, 10) != null && f.text(1191, 10).contains("rubber tube and the pressure gauge"), "two parts: " + f.text(1191, 10));
            f.cont(); check(f.text(1184, 10) != null && f.text(1184, 10).contains("still need my oil can"), "the professor asks for the oil can"); finish(f);

            // ---- the secret wall and the lever puzzle -----------------------------------------------------------------
            f.move(3097, 3360, 0);
            check(!routes(p, 3094, 3361), "the secret room is walled off");
            f.objectClick(sconce, 1, SCONCE); f.run(3);
            check(p.getX() == 3096 && p.getY() == 3360, "the candle sconce opens the wall: " + p);
            f.approach(ladderDown); f.objectClick(ladderDown, 1, 133); f.run(4);
            check(Native950ErnestTheChicken.inBasement(p), "the bedroom ladder leads to the IQ-testing room: " + p);
            f.frames.clear(); f.varps.remove(LEVER_VARP); f.varps.remove(DOOR_VARP);
            check(!routes(p, 3108, 9762) && !routes(p, 3095, 9755), "the closed doors wall off the north rooms and the oil-can corridor");
            // A locked door is not "Open"-able, whatever form the client claims.
            f.move(3101, 9755, 0); f.objectClick(doors[8], 1, DOORS[8][6]); f.run(3); check(p.getX() == 3101, "door 9 stays shut at the start");
            // The wiki cheat sheet, step by step.
            pull(f, levers, 0); pull(f, levers, 1);
            f.move(3108, 9757, 0); through(f, doors, 1); pull(f, levers, 3); f.move(3108, 9759, 0); through(f, doors, 1);
            pull(f, levers, 0); pull(f, levers, 1);
            f.move(3102, 9757, 0); through(f, doors, 3); f.move(3101, 9760, 0); through(f, doors, 4); f.move(3097, 9762, 0); through(f, doors, 5);
            pull(f, levers, 4); pull(f, levers, 5);
            f.move(3099, 9765, 0); through(f, doors, 6); through(f, doors, 7);
            pull(f, levers, 2);
            f.move(3106, 9765, 0); through(f, doors, 7); through(f, doors, 6);
            pull(f, levers, 4);
            f.move(3101, 9765, 0); through(f, doors, 6);
            f.move(3102, 9764, 0); through(f, doors, 8); through(f, doors, 3);
            check(doorVarp(f) == Native950ErnestTheChicken.doorMask(0b101100), "the solution state opens doors 3, 6, 8 and 9 only");
            check((doorVarp(f) >> com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(DOORS[1][4]).startBit & 1) == 0, "door 2 never opens");
            f.move(3101, 9755, 0); through(f, doors, 9);
            FloorItem can = null;
            for (FloorItem item : World.getRegion(OIL_TILE.getRegionId()).getGroundItemsSafe()) if (item.getId() == OIL_CAN && p.getUsername().equals(item.getOwner())) can = item;
            check(can != null && !can.isPublicTransferAllowed() && can.getTile().matches(OIL_TILE), "the oil can lies at the corridor's end, private to the player");
            f.move(3092, 9755, 0); f.pickup(can); check(f.amount(OIL_CAN) == 1, "encrypted Take collects the oil can");
            f.move(3101, 9755, 0); through(f, doors, 9);
            f.move(3117, 9753, 0); f.objectClick(ladderUp, 1, 32015); f.run(4); f.run(2);
            check(!Native950ErnestTheChicken.inBasement(p) && leverVarp(f) == 0 && doorVarp(f) == 0, "leaving the basement resets the levers on the wire: " + p + " 2184=" + leverVarp(f));
            f.move(3096, 3357, 0); f.objectClick(exitLever, 1, EXIT_LEVER); f.run(3);
            check(p.getX() == 3097 && p.getY() == 3357 && f.said("The lever opens a secret door."), "the lever beside the empty bookcase opens the wall back");
            f = relog(f, BRIEFED); p = f.player;
            check(f.amount(OIL_CAN) == 1 && f.amount(GAUGE) == 1 && f.amount(TUBE) == 1, "the three parts survive the relog");

            // ---- completion -----------------------------------------------------------------------------------------
            f.move(3110, 3365, 2); f.frames.clear();
            f.talk(oddenstein); through(f, 30);
            check(stage(p) == COMPLETE && status(p) == 2 && f.amount(OIL_CAN) + f.amount(GAUGE) + f.amount(TUBE) == 0, "the professor takes all three parts");
            check(f.amount(COINS) == 3000 && f.amount(EGG) == 10 && f.amount(FEATHER) == 300 && Native950QuestProgress.flags(p, QUEST_KEY) == REWARDED, "3,000 coins, 10 eggs, 300 feathers");
            check(Native950QuestRegistry.questPoints(p) == qp + 4 && f.varps.get(1297) != null && f.varps.get(1297) == qp + 4, "4 quest points on the wire");
            check(f.varps.get(QUEST_VARP) == COMPLETE, "varp 2183 = 3");
            check(Native950QuestCompletion.isOpen(p) && "Ernest the Chicken".equals(f.text(859, 11)) && "4 Quest Points<br>3,000 coins<br>10 eggs<br>300 feathers".equals(f.text(859, 20)), "completion screen: " + f.text(859, 20));
            check(f.audio().contains(Native950QuestR6Pins.QUEST_COMPLETE_3) && f.said("Congratulations! You have completed: 'Ernest the Chicken' - Complete this quest.")
                    && f.said("Ernest hands you 3,000 coins, 10 eggs and 300 feathers."), "jingle and chat lines");
            f.button(859, 44, 1, -1, -1); check(!Native950QuestCompletion.isOpen(p), "Continue closes the screen");
            f.sync(); check(!f.view.canInteract(p, chicken.getIndex()), "the chicken is gone for this player (3290 at varp 3)");
            f = relog(f, COMPLETE); p = f.player;
            f.move(3110, 3332, 0); f.talk(veronica); check(f.text(1184, 10) != null && f.text(1184, 10).contains("Thank you for rescuing Ernest."), "Veronica's post-quest line"); finish(f);

            // ---- a second character: the reward waits for room --------------------------------------------------------
            f.close(); inputs += f.inputs;
            f = new Native950QuestTestFixture("ernest-two", new WorldTile(3110, 3365, 2)); p = f.player;
            Native950QuestProgress.set(p, QUEST_KEY, BRIEFED, 0); Native950ErnestTheChicken.publish(p);
            f.give(TUBE, 1); f.give(GAUGE, 1); f.give(OIL_CAN, 1); f.give(1511, 25);
            f.move(3110, 3365, 2); f.talk(oddenstein); through(f, 30);
            check(stage(p) == COMPLETE && Native950QuestProgress.flags(p, QUEST_KEY) == 0 && f.amount(EGG) == 0 && f.amount(COINS) == 0, "completion with no room keeps the reward pending");
            check("4 Quest Points<br>3,000 coins<br>10 eggs<br>300 feathers<br>Collect your reward from Professor Oddenstein after making room.".equals(f.text(859, 20)), "the screen says where the reward waits");
            f.button(859, 44, 1, -1, -1);
            f = relog(f, COMPLETE); p = f.player;
            f.move(3110, 3365, 2); f.talk(oddenstein); through(f, 5); check(f.amount(EGG) == 0, "still no room: nothing paid"); finish(f);
            while (Native950Skilling.consumeItem(p, 1511, 1)) { }
            f.talk(oddenstein); through(f, 5);
            check(f.amount(EGG) == 10 && f.amount(COINS) == 3000 && f.amount(FEATHER) == 300 && Native950QuestProgress.flags(p, QUEST_KEY) == REWARDED, "the saved reward is paid exactly once");
            finish(f);
            f.talk(oddenstein); check(f.dialogue() == 1188, "post-quest menu once rewarded"); f.choose(1); through(f, 10); finish(f);
            check(f.amount(EGG) == 10, "no second payment");
            for (int[] row : new int[][]{{4, 0}, {3, 1}, {1, 2}, {2, 3}}) {
                Native950QuestProgress.set(p, QUEST_KEY, row[0], row[1]); Native950ErnestTheChicken.publish(p); f.drain();
                check(status(p) != 2 && !Native950QuestRegistry.start(p, QUEST_KEY) && f.varps.get(QUEST_VARP) != COMPLETE, "malformed row " + row[0] + "/" + row[1] + " is never complete");
            }

            // ---- verify-fix: a third character walks off during the narration after the hand-over -------------------------
            f.close(); inputs += f.inputs;
            f = new Native950QuestTestFixture("ernest-three", new WorldTile(3110, 3365, 2)); p = f.player;
            Native950QuestProgress.set(p, QUEST_KEY, BRIEFED, 0); Native950ErnestTheChicken.publish(p);
            f.give(TUBE, 1); f.give(GAUGE, 1); f.give(OIL_CAN, 1);
            int qp3 = Native950QuestRegistry.questPoints(p);
            f.move(3110, 3365, 2); f.talk(oddenstein);
            for (int i = 0; i < 4 && stage(p) != COMPLETE && p.getDialogueManager().hasDialogue(); i++) f.cont();
            check(stage(p) == COMPLETE && p.getDialogueManager().hasDialogue() && !Native950QuestCompletion.isOpen(p), "the parts are handed over while the narration is still running");
            f.frames.clear(); f.varps.clear();
            f.move(3110, 3360, 2); f.run(2);
            check(!p.getDialogueManager().hasDialogue(), "walking away ends the narration");
            check(Native950QuestCompletion.isOpen(p) && "Ernest the Chicken".equals(f.text(859, 11)), "the completion screen still opens after a walk-away");
            check(f.varps.get(1297) != null && f.varps.get(1297) == qp3 + 4 && f.varps.get(QUEST_VARP) != null && f.varps.get(QUEST_VARP) == COMPLETE, "4 quest points and varp 2183 = 3 reach the client after a walk-away");
            check(f.audio().contains(Native950QuestR6Pins.QUEST_COMPLETE_3) && f.said("Congratulations! You have completed: 'Ernest the Chicken' - Complete this quest."), "jingle and achievement line after a walk-away");
            check(f.amount(COINS) == 3000 && f.amount(EGG) == 10 && f.amount(FEATHER) == 300 && Native950QuestProgress.flags(p, QUEST_KEY) == REWARDED, "Ernest's reward is paid after a walk-away");
            int screens = f.count(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.IF_OPENSUB);
            f.run(3); check(f.count(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.IF_OPENSUB) == screens, "the walk-away completion runs once");
        } finally {
            if (f != null) { inputs += f.inputs; f.close(); }
            for (NPC n : placed) { Native950World.getInstance().removeAuthoredNpc(n); if (World.containsNPC(n)) World.removeNative950Npc(n); }
            placed.clear();
        }
    }

    private static Native950QuestTestFixture relog(Native950QuestTestFixture old, int expected) throws Exception {
        int stage = stage(old.player), flags = Native950QuestProgress.flags(old.player, QUEST_KEY); inputs += old.inputs;
        Native950QuestTestFixture next = old.relog(old.player.getUsername());
        check(stage(next.player) == stage && stage == expected && Native950QuestProgress.flags(next.player, QUEST_KEY) == flags, "relog keeps stage " + expected + " and flags " + flags);
        check(next.varps.get(QUEST_VARP) != null && next.varps.get(QUEST_VARP) == expected, "relog publishes varp 2183 = " + expected);
        relogs++; return next;
    }
}
