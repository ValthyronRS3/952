package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

import static com.rs.game.player.client.Native950QWitchsHouse.*;

/**
 * Witch's House start to finish through {@link Native950QuestAcceptanceKit}, every step a real encrypted input, in the
 * Quick guide's order: Harvey's start (both refusals, the requirement gate, a walked-away and a replayed answer, Accept);
 * the potted plant's key and the locked front door; the cellar stairs, the crates (nothing, then leather gloves; a full
 * backpack finds nothing), the electrified gate (bare hands, armoured gloves, leather gloves), the cupboard's magnet;
 * the cheese from the table, the cheese on the mouse hole (the drawn multiloc form; a forged form and a wrong item
 * refused), the magnet on the mouse, the garden door; Nora's patrol catching a player who walks in front of her (and
 * taking the shed key she found), the hedge-covered route to the fountain behind her back, the shed key, the shed; the
 * shapeshifter's four forms killed through native combat (the glare on a mid-fight grab, a relog restarting the chain),
 * the ball, a catch on the way out keeping it, Harvey's completion (screen, QP, Constitution XP), the XP-locked owed
 * path and its claim, the post-quest Harvey and the re-locked doors; malformed rows; a relog after every stage.
 *
 * <p>Kit gaps worked around here (reports/quests10/witchs-house.md, Friction): the kit neither continues nor records the
 * item box 1189 ({@link #drive}); its object clicks stand on the first free tile, so doors are clicked from where the
 * player stands ({@link #clickHere}); its item-on-object sends the map id, so the mouse hole is used with the id the
 * client draws ({@link #useDrawn}); its ticks do not move world NPCs, so Nora's patrol is stepped with the world's own
 * movement call ({@link #patrol}).
 */
public final class Native950QWitchsHouseAcceptance {
    static final String REWARD_LINES = "4 Quest Points<br>6,325 Constitution XP";
    static final int HARD_LEATHER_GLOVES = 25875, ICE_GLOVES = 1580, IRON_SCIMITAR = 1323, PORCH_DOOR = 24686;
    private static final Charset CP1252 = Charset.forName("windows-1252");
    private static final List<String> ITEMS = new ArrayList<>();
    private static int itemMark;

    // ---- item-box aware conversation driver (kit gap K1) ---------------------------------------------------------------
    private static String itemText(Native950QuestAcceptanceKit k) {
        List<Native950QuestTestFixture.Frame> frames = k.f.frames;
        for (int i = frames.size() - 1; i >= 0; i--) {
            Native950QuestTestFixture.Frame fr = frames.get(i);
            if (fr.kind == ServerPacket.IF_SETTEXT && fr.body.length >= 5 && Native950QuestTestFixture.be(fr.body, 0) == (1189 << 16 | 3))
                return new String(fr.body, 4, fr.body.length - 5, CP1252);
        }
        return "";
    }
    static Native950QuestAcceptanceKit drive(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 250 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1189) { ITEMS.add(itemText(k)); k.respond(1189, 20, -1); continue; }
            if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); continue; }
            if (face == 1184 || face == 1191 || face == 1186) {
                if (face == 1191 && k.p().getNative950Dialogues().singleChoice() && used < choices.length) used++;
                k.cont(); continue;
            }
            break;
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used + " (menu " + k.menu() + ")");
    }
    static Native950QuestAcceptanceKit talk(Native950QuestAcceptanceKit k, NPC n, Object... choices) { itemMark = ITEMS.size(); k.open(n); return drive(k, choices); }
    static Native950QuestAcceptanceKit expectItemBox(Native950QuestAcceptanceKit k, String text) {
        for (int i = itemMark; i < ITEMS.size(); i++) if (ITEMS.get(i).equals(text)) return k.check(true, "");
        return k.check(false, "item box '" + text + "' since the step, got " + ITEMS.subList(itemMark, ITEMS.size()));
    }

    // ---- inputs from where the player stands (kit gap K4) ----------------------------------------------------------------
    /** A move (door, stairs) locks the player for wall-clock time the fixture's fast ticks never reach: wait it out. */
    static void unlocked(Native950QuestAcceptanceKit k) {
        for (int i = 0; i < 80 && k.p().isLocked(); i++) try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        k.check(!k.p().isLocked(), "the player is no longer locked by the last move");
    }
    /** Ticks until the router's walk and the action have resolved (2 idle ticks), waiting out any lock. */
    static Native950QuestAcceptanceKit settle(Native950QuestAcceptanceKit k) {
        k.tick(2);
        for (int i = 0, quiet = 0; i < 80 && quiet < 2; i++) {
            boolean busy = k.p().isLocked() || k.p().hasWalkSteps() || k.p().getRouteEvent() != null || k.p().getNextWorldTile() != null;
            quiet = busy ? 0 : quiet + 1;
            if (k.p().isLocked()) try { Thread.sleep(60); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            k.tick(1);
        }
        unlocked(k);
        return k;
    }
    /** Option {@code option} of {@code o} (the drawn id {@code drawn}) clicked from where the player stands. */
    static Native950QuestAcceptanceKit clickHere(Native950QuestAcceptanceKit k, WorldObject o, int option, int drawn) {
        unlocked(k); itemMark = ITEMS.size(); step(k);
        k.f.objectClick(o, option, drawn);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).objectId() == drawn && ((Native950Actions.ObjectAction) a).option() == option
                && ((Native950Actions.ObjectAction) a).x() == o.getX() && ((Native950Actions.ObjectAction) a).y() == o.getY(), "object option " + option + " on " + drawn + " decoded");
        settle(k);
        return drive(k);
    }
    static Native950QuestAcceptanceKit clickHere(Native950QuestAcceptanceKit k, WorldObject o, int option) { return clickHere(k, o, option, o.getId()); }
    /** Item on object as the client sends it: the id it DRAWS for that object (a multiloc's current form), from where the player stands. */
    /** Item-on-NPC on an NPC the action itself retires (the mouse runs into its hole): the index is read before the input. */
    static Native950QuestAcceptanceKit useOnRetiring(Native950QuestAcceptanceKit k, int item, NPC n) {
        int index = n.getIndex();
        k.f.approachNpc(n); step(k); k.f.useItemOnNpc(item, n);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ItemOnNpcAction && ((Native950Actions.ItemOnNpcAction) a).sourceItemId() == item
                && ((Native950Actions.ItemOnNpcAction) a).index() == index, "item " + item + " on NPC index " + index + " decoded");
        return k.tick(1);
    }
    static Native950QuestAcceptanceKit useDrawn(Native950QuestAcceptanceKit k, int item, WorldObject o, int drawn) {
        unlocked(k); itemMark = ITEMS.size();
        int slot = -1, hash = (1473 << 16) | 5;
        for (int i = 0; i < 28 && slot < 0; i++) if (k.p().getInventory().getItem(i) != null && k.p().getInventory().getItem(i).getId() == item) slot = i;
        k.check(slot >= 0, "item " + item + " is in the backpack");
        step(k);
        ByteBuf b = Unpooled.buffer(19); b.writeByte((90 + k.f.clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeShort(slot);
        b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeMediumLE(item); b.writeIntLE(drawn);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); k.f.send(b);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ItemOnObjectAction && ((Native950Actions.ItemOnObjectAction) a).sourceItemId() == item
                && ((Native950Actions.ItemOnObjectAction) a).objectId() == drawn && ((Native950Actions.ItemOnObjectAction) a).x() == o.getX(), "item " + item + " on drawn " + drawn + " decoded");
        settle(k);
        return drive(k);
    }
    /** The shock landed: exactly {@code damage} below {@code max}, give or take the few points natural regeneration returns meanwhile. */
    static boolean lost(Native950QuestAcceptanceKit k, int max, int damage) { int hp = k.p().getHitpoints(); return hp <= max - damage + 20 && hp >= max - damage; }
    static void standsOn(Native950QuestAcceptanceKit k, WorldTile t, String what) {
        k.check(k.p().getX() == t.getX() && k.p().getY() == t.getY() && k.p().getPlane() == t.getPlane(), what + ": expected " + t + ", at " + k.p());
    }
    /** Walks in short legs (the kit's walk gives up after 96 ticks), each leg a real ground click. */
    static void walk(Native950QuestAcceptanceKit k, int... xy) { unlocked(k); for (int i = 0; i < xy.length; i += 2) k.walkTo(xy[i], xy[i + 1]); }

    /** The kit's private step(): starts a step so "since the step" expectations see only this input's output (kit gap K9). */
    static void step(Native950QuestAcceptanceKit k) {
        try { java.lang.reflect.Method m = Native950QuestAcceptanceKit.class.getDeclaredMethod("step"); m.setAccessible(true); m.invoke(k); }
        catch (ReflectiveOperationException e) { throw new AssertionError("kit step(): " + e, e); }
    }

    // ---- Nora's patrol: the world's own NPC movement call, which the kit's ticks do not run --------------------------------
    /** World ticks (the module's patrol in the quest tick), each followed by Nora's own movement step, until {@code until} holds after a tick. */
    static void patrolUntil(Native950QuestAcceptanceKit k, NPC nora, java.util.function.BooleanSupplier until, String what) {
        for (int i = 0; i < 120; i++) { k.tick(1); if (until.getAsBoolean()) return; nora.processNative950Movement(); }
        k.check(false, "Nora's patrol never reached: " + what + " (at " + nora + ")");
    }

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Witch's House", KEY, new WorldTile(2924, 3353, 0), k -> {
            Native950QWitchsHouse q = Native950QWitchsHouse.module();
            k.check(q != null, "Witch's House is the registered module for key 109");
            int[] rolls = {0};
            IntUnaryOperator liveRoll = Native950QWitchsHouse.roll;
            Native950QWitchsHouse.roll = bound -> Math.min(bound - 1, rolls[0]);   // RNG pinned: the crate row the test asks for

            // ---- A: pins ran in main(). B: Harvey-with-ball placed once; the standing NPCs used, never duplicated --------------
            k.populate(region -> Native950QuestSpawns.ensure(q, region), 1, HARVEY_TILE);
            k.liveWorld(HARVEY_TILE, FRONT_OUT, STAIRS_UP_TILE);
            k.expectPlacedOnce(HARVEY, HARVEY_TILE).expectPlacedOnce(HARVEY_BALL, HARVEY_TILE).expectPlacedOnce(NORA, new WorldTile(WEST_END, LANE_Y, 0));
            NPC harvey = k.npc(HARVEY, HARVEY_TILE), harveyBall = k.npc(HARVEY_BALL, HARVEY_TILE), nora = k.npc(NORA, new WorldTile(WEST_END, LANE_Y, 0));
            k.check(q.nora() == nora, "the module drives the Taverley table's Nora T. Hagg");
            WorldObject plant = k.object(POTTED_PLANT, PLANT_TILE.getX(), PLANT_TILE.getY(), 0), front = k.object(FRONT_DOOR, FRONT_DOOR_TILE.getX(), FRONT_DOOR_TILE.getY(), 0),
                    down = k.object(STAIRS_DOWN, STAIRS_DOWN_TILE.getX(), STAIRS_DOWN_TILE.getY(), 0), up = k.object(STAIRS_UP, STAIRS_UP_TILE.getX(), STAIRS_UP_TILE.getY(), 0),
                    crate = k.object(CRATE, 2773, 9755, 0), gateSouth = k.object(GATE_SOUTH, GATE_SOUTH_TILE.getX(), GATE_SOUTH_TILE.getY(), 0),
                    cupboard = k.object(CUPBOARD, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 0), porchDoor = k.object(PORCH_DOOR, 2894, 3367, 0),
                    hole = k.object(MOUSE_HOLE, MOUSE_HOLE_TILE.getX(), MOUSE_HOLE_TILE.getY(), 0), gardenDoor = k.object(GARDEN_DOOR, GARDEN_DOOR_TILE.getX(), GARDEN_DOOR_TILE.getY(), 0),
                    fountain = k.object(FOUNTAIN, FOUNTAIN_TILE.getX(), FOUNTAIN_TILE.getY(), 0), shedDoor = k.object(SHED_DOOR, SHED_DOOR_TILE.getX(), SHED_DOOR_TILE.getY(), 0);
            k.check(k.floorItem(BALL) != null, "the ball lies in the shed (world spawn 2928,3361)");
            int qp = k.questPoints();

            // ---- C: nothing before the start; Harvey drawn unhappy, the ball-holding Harvey hidden -----------------------------
            k.at(HARVEY_TILE.getX() - 1, HARVEY_TILE.getY() - 1, 0).expectVisible(harvey, true).expectVisible(harveyBall, false);
            k.mark().object(plant, "Look under").expectMessage("You didn't find anything interesting.").expectItem(HOUSE_KEY, 0).expectStage(0);
            k.at(FRONT_OUT); clickHere(k, front, 1).expectMessage("This door is locked."); standsOn(k, FRONT_OUT, "a locked front door before the quest");
            k.expectNoReward();

            // ---- D: start: both refusals, the requirement gate, stale answers, Accept --------------------------------------------
            talk(k, harvey, "Well, if you're not going to answer, I'll go.").expectTranscript("me: Hello, young man.", "The boy sobs.", "The boy sniffs slightly.").expectStage(0);
            talk(k, harvey, "What's the matter?", "Not Right Now").expectLine("She's locked the ball in her shed!").expectLine("me: Get it back yourself.")
                    .expectLine("You're a meany!").expectLine("The boy starts crying again.").expectStage(0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); int[] pushed = {Skills.COOKING, 99};
            def.skills.add(pushed);
            try { talk(k, harvey, "What's the matter?", "Accept Quest"); k.expectStage(0).expectStatus(0); } finally { def.skills.remove(pushed); }
            k.open(harvey); k.cont().cont().choose("What's the matter?").cont().cont();
            k.walkAway().rawChoose(1).expectRejected().expectStage(0);                                         // G: an Accept after walking off
            talk(k, harvey, "What's the matter?", "Accept Quest").expectLine("me: Okay, I'll see what I can do.").expectLine("Thanks, mister!").expectStage(STARTED).expectStatus(1).expectQuestVars();
            k.replay().expectRejected().expectStage(STARTED);                                                    // G: the Accept replayed
            k.relog().expectStage(STARTED);
            talk(k, harvey).expectTranscript("Have you got my ball back yet?", "me: Not yet.", "Well, it's in the shed in that garden.");

            // ---- E1: the house key under the potted plant; the front door ------------------------------------------------------------
            k.expectFails("the garden door unlocked before the magnet", () -> k.expectStage(GARDEN_OPEN));
            k.at(FRONT_OUT); clickHere(k, front, 1).expectMessage("This door is locked."); standsOn(k, FRONT_OUT, "no key, the door stays shut");
            clickHere(k, plant, 1); expectItemBox(k, "You find a key hidden under the flower pot."); k.expectItem(HOUSE_KEY, 1);
            clickHere(k, plant, 1).expectMessage("You're already carrying the front door key.").expectItem(HOUSE_KEY, 1);
            k.at(FRONT_OUT); clickHere(k, front, 1); standsOn(k, FRONT_IN, "the house key opens the front door");
            k.relog().expectStage(STARTED).expectItem(HOUSE_KEY, 1);

            // ---- E2: the cellar: stairs, crates, the electrified gate, the cupboard's magnet ---------------------------------------------
            k.giveSkills(Skills.ATTACK, 50, Skills.STRENGTH, 50, Skills.DEFENCE, 50);   // setup: the wiki recommends combat 40-49 (the wolf form)
            walk(k, 2898, 3374); clickHere(k, down, 1); standsOn(k, CELLAR_ARRIVAL, "Climb down the stairs");
            rolls[0] = 0; clickHere(k, crate, 1).expectMessage("You search the boxes but find nothing.").expectItem(LEATHER_GLOVES, 0);
            rolls[0] = 20; k.fill(0); clickHere(k, crate, 1).expectMessage("You search the boxes but find nothing.").expectItem(LEATHER_GLOVES, 0); k.unfill();
            rolls[0] = 4; clickHere(k, crate, 1).expectMessage("You find an old cabbage in the bottom of one of the boxes!").expectItem(CABBAGE, 1);
            rolls[0] = 20; clickHere(k, crate, 1).expectMessage("You find a pair of leather gloves in the bottom of one of the boxes!").expectItem(LEATHER_GLOVES, 1);
            walk(k, 2771, 9756);
            k.level(Skills.HITPOINTS, 50);                                                            // 500 LP: the 190-damage shock must not kill
            int max = k.p().getMaxHitpoints(); k.p().setHitpoints(max);
            clickHere(k, gateSouth, 1).expectMessage("As your bare hands touch the gate you feel a shock.");
            k.check(lost(k, max, max / 5), "bare hands: hit for a fifth of max life points (" + max + " -> " + k.p().getHitpoints() + ")");
            standsOn(k, new WorldTile(2771, 9756, 0), "the gate stays shut");
            k.p().setHitpoints(max); k.equip(HARD_LEATHER_GLOVES);
            clickHere(k, gateSouth, 1).expectMessage("As your armoured hands touch the gate you feel a shock.").expectMessage("You should find some gloves that don't conduct electricity.");
            k.check(lost(k, max, 120), "armoured gloves: hit for 120 (" + max + " -> " + k.p().getHitpoints() + ")");
            standsOn(k, new WorldTile(2771, 9756, 0), "the gate stays shut for armoured gloves");
            k.p().setHitpoints(max); k.equip(ICE_GLOVES);
            clickHere(k, gateSouth, 1).expectMessage("As your armoured hands touch the gate you feel a shock.");
            k.check(lost(k, max, 190), "ice gloves: hit for 190 (" + max + " -> " + k.p().getHitpoints() + ")");
            standsOn(k, new WorldTile(2771, 9756, 0), "the gate stays shut for ice gloves");
            k.p().setHitpoints(max); k.item(LEATHER_GLOVES, "Wear").expectWorn(LEATHER_GLOVES);
            clickHere(k, gateSouth, 1); standsOn(k, new WorldTile(2770, 9756, 0), "leather gloves pass the gate");
            k.check(k.p().getHitpoints() == max, "no shock through leather gloves");
            clickHere(k, cupboard, 1);
            WorldObject open = k.object(CUPBOARD_OPEN, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 0);
            clickHere(k, open, 1); expectItemBox(k, "You find a magnet in the cupboard."); k.expectItem(MAGNET, 1);
            clickHere(k, open, 1).expectMessage("You don't find anything interesting.").expectItem(MAGNET, 1);
            clickHere(k, open, 2); k.object(CUPBOARD, CUPBOARD_TILE.getX(), CUPBOARD_TILE.getY(), 0);
            clickHere(k, gateSouth, 1); standsOn(k, new WorldTile(2771, 9756, 0), "back through the gate");
            clickHere(k, up, 1); standsOn(k, HOUSE_ARRIVAL, "Climb up the stairs");
            k.relog().expectStage(STARTED).expectItem(MAGNET, 1);

            // ---- E3: the cheese, the mouse, the magnet -------------------------------------------------------------------------------
            walk(k, 2894, 3375); k.pickup(CHEESE).expectItem(CHEESE, 1);
            walk(k, 2894, 3368); clickHere(k, porchDoor, 1); walk(k, 2894, 3367);
            useDrawn(k, CHEESE, hole, MOUSE_HOLE_FORM_2).expectRejected().expectItem(CHEESE, 1);              // G: a form this client does not draw
            useDrawn(k, CABBAGE, hole, MOUSE_HOLE_FORM).expectMessage("Nothing interesting happens.").expectItem(CABBAGE, 1);
            k.expectFails("a mouse out before the cheese", () -> k.check(q.mouse(k.p()) != null, "mouse"));
            useDrawn(k, CHEESE, hole, MOUSE_HOLE_FORM).expectLine("A mouse runs out of a hole.").expectItem(CHEESE, 0);
            NPC mouse = q.mouse(k.p());
            k.check(mouse != null && mouse.getId() == MOUSE, "the cheese lured the mouse out");
            k.use(CABBAGE, mouse).expectMessage("Nothing interesting happens.").expectStage(STARTED);
            k.vetoDeletes(() -> k.use(MAGNET, mouse)); k.expectStage(STARTED).expectItem(MAGNET, 1);    // H: a vetoed hand-over changes nothing
            itemMark = ITEMS.size(); useOnRetiring(k, MAGNET, mouse); drive(k);
            k.expectLine("You attach the magnet to the mouse's harness.").expectStage(GARDEN_OPEN).expectItem(MAGNET, 0).expectQuestVars();
            k.check(q.mouse(k.p()) == null, "the mouse ran back into its hole");
            k.relog().expectStage(GARDEN_OPEN);

            // ---- E4: the garden: caught walking in front of Nora (the shed key she found is lost), then the route behind her back --------
            k.at(PORCH); clickHere(k, gardenDoor, 1); standsOn(k, GARDEN_STEP, "the garden door opens after the magnet");
            k.check(q.noraDirection() == 1 && nora.getX() == WEST_END, "Nora starts at the west statue walking east, at " + nora);
            k.give(SHED_KEY, 1);   // setup: as if found in the fountain - the main page says a caught player must fetch it again
            walk(k, 2894, 3360);
            boolean caught = false;
            for (int x = 2895; x <= 2924 && !caught; x++) {
                k.walkTo(x, 3360); k.tick(3);
                caught = k.p().matches(OUTSIDE);
            }
            k.check(caught, "walking the south path in front of Nora gets the player caught and sent outside, at " + k.p());
            k.expectStage(GARDEN_OPEN).expectItem(SHED_KEY, 0).expectItem(HOUSE_KEY, 1);
            // Nora walks to the east statue, turns, and comes back towards the house: her back is to the shed and the fountain court
            patrolUntil(k, nora, () -> q.noraDirection() == -1 && nora.getX() == EAST_END, "turned at the east statue");
            patrolUntil(k, nora, () -> q.noraDirection() == -1 && nora.getX() == WEST_END + 2, "walking west two tiles from the west statue");
            k.at(PORCH); clickHere(k, gardenDoor, 1); standsOn(k, GARDEN_STEP, "back in the garden");
            walk(k, 2894, 3360, 2910, 3360, 2925, 3360, 2925, 3366, 2910, 3366, 2901, 3366, 2901, 3368);
            k.check(k.p().getX() == 2901 && k.p().getY() == 3368, "the hedge-covered path to the fountain behind her back, at " + k.p());
            clickHere(k, fountain, 2); expectItemBox(k, "You discover a secret compartment with a small key inside, which you take."); k.expectItem(SHED_KEY, 1);
            clickHere(k, fountain, 2).expectMessage("You've already retrieved the shed key from here. There is nothing else in the fountain.").expectItem(SHED_KEY, 1);
            k.relog().expectStage(GARDEN_OPEN);
            walk(k, 2901, 3366, 2915, 3366, 2925, 3366, 2925, 3364, 2926, 3364);
            k.take(SHED_KEY);
            clickHere(k, shedDoor, 1).expectMessage("The shed door is locked."); standsOn(k, SHED_OUT, "no shed key, the shed stays locked");
            k.give(SHED_KEY, 1);
            clickHere(k, shedDoor, 1); standsOn(k, SHED_IN, "the shed key opens the shed"); k.expectStage(SHED_OPEN).expectQuestVars();
            k.relog().expectStage(SHED_OPEN);

            // ---- E5: the ball and the shapeshifter -------------------------------------------------------------------------------
            k.give(IRON_SCIMITAR, 1).item(IRON_SCIMITAR, "Wield").expectWorn(IRON_SCIMITAR);
            k.tryPickup(BALL).expectMessage("A shapeshifter appears and knocks you back from the ball!").expectItem(BALL, 0).expectStage(FIGHTING, 0);
            NPC form = Native950QuestKills.find(k.p(), q, 0);
            k.check(form != null && form.getId() == EXPERIMENT[0], "the first form (the chicken, 897) rose in the shed");
            int attack = k.p().getSkills().getLevel(Skills.ATTACK);
            k.tryPickup(BALL).expectMessage("The shapeshifter glares at you. You feel slightly weakened.").expectItem(BALL, 0).expectStage(FIGHTING, 0);
            k.check(k.p().getSkills().getLevel(Skills.ATTACK) == attack - 1, "the glare drained Attack by one level");
            k.relog().expectStage(FIGHTING, 0);
            k.check(Native950QuestKills.find(k.p(), q, 0) == null, "the shapeshifter left with the relog (private NPC retired)");
            k.at(SHED_IN).tryPickup(BALL).expectMessage("A shapeshifter appears and knocks you back from the ball!").expectStage(FIGHTING, 0);
            String[] turns = {"The shapeshifter's body begins to deform...", "The shapeshifter's body begins to twist...", "The shapeshifter's body pulses..."};
            for (int f = 0; f < 4; f++) {
                NPC n = Native950QuestKills.find(k.p(), q, f);
                k.check(n != null && n.getId() == EXPERIMENT[f], "form " + (f + 1) + " (" + EXPERIMENT[f] + ") is up, got " + n);
                k.kill(n);
                if (f < 3) {
                    k.expectMessage(turns[f]).expectStage(FIGHTING, f + 1);
                    k.tick(1).expectMessage("The shapeshifter turns into a " + FORM_NAMES[f + 1] + "!");
                } else k.expectMessage("You finally defeat the shapeshifter.").expectStage(DEFEATED);
            }
            k.relog().expectStage(DEFEATED);
            k.at(SHED_IN).pickup(BALL).expectItem(BALL, 1).expectStage(BALL_TAKEN).expectQuestVars();
            k.relog().expectStage(BALL_TAKEN).expectItem(BALL, 1);

            // ---- E6: out of the garden: a catch keeps the ball (Quick guide) -------------------------------------------------------
            patrolUntil(k, nora, () -> q.noraDirection() == 1 && nora.getX() == WEST_END, "at the west statue, turned east");
            unlocked(k); clickHere(k, shedDoor, 1); standsOn(k, SHED_OUT, "out of the shed");
            walk(k, 2925, 3360);
            caught = false;
            for (int x = 2924; x >= 2896 && !caught; x--) { k.walkTo(x, 3360); k.tick(3); caught = k.p().matches(OUTSIDE); }
            k.check(caught, "walking west into Nora's view gets the player caught, at " + k.p());
            k.expectStage(BALL_TAKEN).expectItem(BALL, 1);

            // ---- I: Harvey takes his ball: completion, quest points, Constitution XP ------------------------------------------------
            k.mark(); talk(k, harvey);
            k.expectLine("me: Hi, I have got your ball back. It was MUCH harder than I thought it would be.");
            expectItemBox(k, "You give the ball back.");
            k.expectLine("Thank you so much!");
            k.expectCompleted(qp, REWARD_LINES).expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(BALL, 0).expectXp(Skills.HITPOINTS, REWARD_XP);
            k.relog().expectVar(1297, qp + 4).expectStage(COMPLETE, Native950QuestRewards.DELIVERED);

            // ---- J: post-quest: Harvey with his ball, the doors re-locked, nothing paid twice --------------------------------------------
            k.at(HARVEY_TILE.getX() - 1, HARVEY_TILE.getY() - 1, 0).expectVisible(harvey, false).expectVisible(harveyBall, true);
            k.mark(); talk(k, harveyBall).expectTranscript("Thank you for getting my ball back!", "me: You're welcome.").expectNoReward();
            k.at(FRONT_OUT); clickHere(k, front, 1).expectLine("me: It would be rude to break into this house."); standsOn(k, FRONT_OUT, "the house is shut after the quest");
            k.at(PORCH); clickHere(k, gardenDoor, 1).expectLine("me: That's strange, the witch must have installed a new security measure."); standsOn(k, PORCH, "the garden is shut after the quest");
            k.at(FRONT_OUT); clickHere(k, plant, 1).expectMessage("You're already carrying the front door key.");
            k.take(HOUSE_KEY); clickHere(k, plant, 1).expectMessage("You didn't find anything interesting.").expectItem(HOUSE_KEY, 0);

            // ---- H: XP locked at the hand-over: completed, the XP owed, claimed once at Harvey --------------------------------------
            k.stage(BALL_TAKEN, 0).give(BALL, 1);
            k.p().setXpLocked(true);
            k.mark(); talk(k, harvey);
            k.expectStage(COMPLETE, 0).expectItem(BALL, 0).expectXp(Skills.HITPOINTS, 0).expectMessage("Your experience is locked, so your quest reward waits until it is unlocked.");
            k.expectCompleted(qp, REWARD_LINES + "<br>Your reward is waiting: talk to Harvey to collect it.");
            k.check(Native950QuestRewards.owed(k.p(), q), "the Constitution XP is owed");
            k.relog().expectStage(COMPLETE, 0);
            k.p().setXpLocked(true);                                                                     // the lock is session state: set again on the relogged player
            talk(k, harveyBall); k.expectStage(COMPLETE, 0).expectXp(Skills.HITPOINTS, 0);                     // still locked: kept owed
            k.p().setXpLocked(false);
            k.mark(); talk(k, harveyBall).expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectXp(Skills.HITPOINTS, REWARD_XP);
            k.mark(); talk(k, harveyBall).expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectNoReward();

            // ---- K: malformed saved rows -----------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{COMPLETE + 1, 0}, new int[]{FIGHTING, 4}, new int[]{GARDEN_OPEN, 1});

            Native950QWitchsHouse.roll = liveRoll;
            k.summary("Harvey's start and refusals, the plant's key and the front door, the cellar's crates (RNG pinned), the electrified gate "
                    + "(bare, armoured, leather), the cupboard's magnet, cheese on the drawn mouse-hole form, the magnet on the mouse, the garden "
                    + "door, Nora catching a player in front of her (shed key lost) and the hedge route behind her back, the fountain's key, the "
                    + "shed, the four shapeshifter forms through native combat (glare, relog restart), the ball kept through a catch, completion "
                    + "with 6,325 Constitution XP, the XP-locked owed claim, post-quest Harvey and re-locked doors, malformed rows");
        });
    }
}
