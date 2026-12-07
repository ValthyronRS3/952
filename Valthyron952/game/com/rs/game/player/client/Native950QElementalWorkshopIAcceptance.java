package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.rs.game.player.client.Native950QElementalWorkshopI.*;
import static com.rs.game.player.client.Native950QElementalWorkshopIRooms.*;

/**
 * Elemental Workshop I start to finish through {@link Native950QuestAcceptanceKit}, every step a real encrypted input in
 * Quick-guide order: the Seers' Village bookcase (book found, carried, no space), the book's Cut-open refused before the
 * start, the odd-looking wall shut without the key, the book's Read offer (Not Right Now, a walked-away answer, the
 * requirement gate, Accept), the book text, Cut-open (key; and with a full backpack the key dropped), the knife on a
 * book, the wall opened with the key from the anvil house and walked through, the staircase down (navigation rows) and
 * the first-descent remark; the water controls and the wheel's lever (gates reset, then the wheel starts), the crates
 * (leather once, a needle, nothing), the bellows (lever before the fix, the fix refused without thread or needle, fixed,
 * pumping); an elemental rock mined into a private level-44 earth elemental killed through native combat, its ore and
 * rock picked up; the boxes' stone bowl, the lava trough, the furnace lit, coal refused, the ore smelted with four coal;
 * the workbench refusing without the book and without a hammer, then the shield completing the quest (screen, QP, XP);
 * post-quest storage, a second elemental, a second shield without the book, the shield wielded (refused before);
 * an XP-locked completion owed and paid once; a vetoed smith; furnace not hot enough; stale forms, replays; malformed rows;
 * relog after every stage.
 */
public final class Native950QElementalWorkshopIAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>5,000 Crafting XP<br>5,000 Smithing XP<br>Access to the Elemental Workshop<br>Elemental shield and the ability to make them";
    static final int RUNE_SCIMITAR = 1277;
    static final WorldTile OUTSIDE_HOUSE = new WorldTile(2713, 3484, 0), ARRIVAL = new WorldTile(2713, 9887, 0), STAIRS_UP_ARRIVAL = new WorldTile(2709, 3498, 0);
    private static final Charset CP1252 = Charset.forName("windows-1252");
    private static final List<String> ITEMS = new ArrayList<>();
    private static int itemMark;

    // ---- item-box aware conversation driver (Imp Catcher's: the kit neither continues nor records 1189) ----------------------------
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
            if (face == 1184 || face == 1191 || face == 1186) { k.cont(); continue; }
            break;
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used + " (menu " + k.menu() + ")");
    }
    static void markItems() { itemMark = ITEMS.size(); }
    static Native950QuestAcceptanceKit expectItemBox(Native950QuestAcceptanceKit k, String text) {
        for (int i = itemMark; i < ITEMS.size(); i++) if (ITEMS.get(i).equals(text)) return k.check(true, "");
        return k.check(false, "item box '" + text + "' since the step, got " + ITEMS.subList(itemMark, ITEMS.size()));
    }
    /** An object option by label, then the conversation it opened (item boxes included). */
    static Native950QuestAcceptanceKit objectDrive(Native950QuestAcceptanceKit k, WorldObject o, String option, Object... choices) { markItems(); k.object(o, option); return drive(k, choices); }
    static Native950QuestAcceptanceKit itemDrive(Native950QuestAcceptanceKit k, int id, String option, Object... choices) { markItems(); k.item(id, option); return drive(k, choices); }

    // ---- inputs from where the player stands -------------------------------------------------------------------------------------------
    private static Method stepMethod;
    /** The kit's step window (what "since the step" expectations look at) for an input the kit has no wrapper for. */
    static void step(Native950QuestAcceptanceKit k) throws Exception {
        if (stepMethod == null) { stepMethod = Native950QuestAcceptanceKit.class.getDeclaredMethod("step"); stepMethod.setAccessible(true); }
        stepMethod.invoke(k);
    }
    /** A stairs/door move locks the player in wall-clock time (Player.lock: ticks x 600 ms); wait it out as one live tick would. */
    static void unlocked(Native950QuestAcceptanceKit k) throws Exception {
        for (int i = 0; i < 60 && k.p().isLocked(); i++) Thread.sleep(50);
        k.tick(1).check(!k.p().isLocked(), "the move's lock has expired");
    }
    /** Object option {@code option} on the form {@code drawn}, clicked from the tile the player stands on (the router walks itself). */
    static Native950QuestAcceptanceKit clickHere(Native950QuestAcceptanceKit k, WorldObject o, int option, int drawn) throws Exception {
        unlocked(k); step(k);
        k.f.objectClick(o, option, drawn);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).objectId() == drawn && ((Native950Actions.ObjectAction) a).option() == option
                && ((Native950Actions.ObjectAction) a).x() == o.getX() && ((Native950Actions.ObjectAction) a).y() == o.getY(), "object option " + option + " on " + drawn + " decoded");
        k.tick(6);
        unlocked(k);
        return k;
    }
    /**
     * Item on a multiloc as the client sends it: the id it draws (opcode 90, the fixture's layout with the drawn child id),
     * from a tile beside the object.
     */
    static Native950QuestAcceptanceKit useDrawn(Native950QuestAcceptanceKit k, int item, WorldObject o, int drawn) throws Exception {
        k.f.approach(o); step(k);
        int slot = k.f.slot(item), hash = (1473 << 16) | 5; ByteBuf b = Unpooled.buffer(19); b.writeByte((90 + k.f.clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeShort(slot);
        b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeMediumLE(item); b.writeIntLE(drawn);
        b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); k.f.send(b);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ItemOnObjectAction && ((Native950Actions.ItemOnObjectAction) a).sourceItemId() == item
                && ((Native950Actions.ItemOnObjectAction) a).objectId() == drawn, "item " + item + " on drawn " + drawn + " decoded");
        return k.tick(k.settle);
    }
    /** A row checked against the server and the client: stage, flags, and the varp 2675 value on the wire. */
    static Native950QuestAcceptanceKit row(Native950QuestAcceptanceKit k, int stage, int flags, int varp) {
        return k.check(k.stage() == stage && k.flags() == flags, "row " + stage + "/" + flags + ", got " + k.stage() + "/" + k.flags()).expectVar(QUEST_VARP, varp);
    }
    /** A stage word built from bits. */
    static int stage(int... bits) { int s = 0; for (int b : bits) s |= b; return s; }

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, NAME, KEY, new WorldTile(2715, 3481, 0), k -> {
            Native950QElementalWorkshopI q = Native950QElementalWorkshopI.module();
            k.check(q != null, "Elemental Workshop I is the registered module for key 37");
            Native950QElementalWorkshopI.verifyStatusScript();

            // ---- B: the module authors no NPC; the standing elemental rocks (world-5-19 table) are used, never duplicated ----------------
            WorldTile westRoom = new WorldTile(2698, 9890, 0), rockTile = new WorldTile(2703, 9894, 0);
            k.populate(region -> Native950QuestSpawns.ensure(q, region), 0, westRoom, BOOKCASE_TILE);
            k.liveWorld(westRoom, BOOKCASE_TILE, WALL_WEST_TILE);
            k.check(k.npcs(ELEMENTAL_ROCK, rockTile, 0).size() == 1, "exactly one elemental rock stands on its wiki pin 2703,9894");
            int rocks = k.npcs(ELEMENTAL_ROCK, new WorldTile(2715, 9890, 0), 40).size();
            k.check(rocks >= 40, "the workshop's elemental rocks stand in the live world (world-5-19), found " + rocks);
            NPC rock = k.npcs(ELEMENTAL_ROCK, rockTile, 0).get(0);

            WorldObject bookcase = k.object(BOOKCASE, 2716, 3481, 0), wallWest = k.object(WALL_WEST, 2709, 3495, 0), wallEast = k.object(WALL_EAST, 2710, 3495, 0);
            WorldObject stairsDown = k.object(STAIRS_DOWN, 2710, 3497, 0), stairsUp = k.object(STAIRS_UP, 2714, 9887, 0);
            WorldObject westControl = k.object(CONTROL_WEST, 2713, 9908, 0), eastControl = k.object(CONTROL_EAST, 2726, 9908, 0),
                    wheel = k.object(WHEEL, 2719, 9907, 0), machinery = k.object(MACHINERY, 2720, 9909, 0), wheelLever = k.object(WHEEL_LEVER, 2722, 9906, 0);
            WorldObject bellows = k.object(BELLOWS, 2734, 9882, 0), bellowsLever = k.object(BELLOWS_LEVER, 2734, 9887, 0);
            WorldObject furnace = k.object(FURNACE, 2725, 9874, 0), fire = k.object(FURNACE_FIRE, 2724, 9875, 0), trough = k.object(18521, 2716, 9871, 0);
            WorldObject boxes = k.object(BOXES, 2724, 9894, 0), crateLeather = k.object(CRATE_LEATHER, 2717, 9894, 0), crateNeedle = k.object(CRATE_NEEDLE, 2700, 9887, 0),
                    crateEmpty = k.object(CRATE_3400, 2713, 9898, 0), workbench = k.object(WORKBENCH, 2717, 9887, 0);
            int qp = k.questPoints();

            // ---- C: nothing before the start ------------------------------------------------------------------------------------------------
            k.check(q.journal(k.p()).equals(Arrays.asList("Search the shelves in a house in Seers' Village for an old book.", "You will need to defeat a level 44 earth elemental.")),
                    "the journal before the start is cache params 7814 + 7816: " + q.journal(k.p()));
            k.expectStatus(0);
            // the bookcase: no space, found, carried
            k.at(2715, 3481, 0).fill(0);
            k.mark(); objectDrive(k, bookcase, "Search"); expectItemBox(k, BOOK_NO_SPACE).expectItem(BATTERED_BOOK, 0).expectNoReward();
            k.unfill(); objectDrive(k, bookcase, "Search"); expectItemBox(k, BOOK_FOUND).expectItem(BATTERED_BOOK, 1).expectStage(0);
            objectDrive(k, bookcase, "Search"); expectItemBox(k, BOOK_CARRIED).expectItem(BATTERED_BOOK, 1);
            // cutting it open before the start is refused
            k.item(BATTERED_BOOK, "Cut-open").expectMessage(CUT_REFUSED).expectItem(BATTERED_BOOK, 1).expectItem(SLASHED_BOOK, 0).expectStage(0);
            // the odd-looking wall without a key: shut (walked to from the street, clicked from the anvil house)
            k.at(OUTSIDE_HOUSE).walkTo(2709, 3495);
            clickHere(k, wallWest, 1, WALL_WEST).expectMessage(WALL_LOCKED).check(k.p().matches(WALL_WEST_TILE), "the wall stays shut, at " + k.p());

            // ---- D: the book's offer: Not Right Now, a walked-away answer, the requirement gate, Accept ----------------------------------
            itemDrive(k, BATTERED_BOOK, "Read").expectMenu("Accept Quest", "Not Right Now");
            k.choose("Not Right Now"); drive(k); k.expectNoDialogue().expectStage(0);
            itemDrive(k, BATTERED_BOOK, "Read").expectMenu("Accept Quest", "Not Right Now");
            k.walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.check(k.p().getSkills().getLevelForXp(Skills.SMITHING) < 20, "a fresh character lacks the cache's skill requirements");
            itemDrive(k, BATTERED_BOOK, "Read", "Accept Quest").expectRequirementRefusal().expectStage(0);
            k.meetRequirements();
            k.expectFails("started before Accept", () -> k.expectVarbit(VB_STARTED, 1));
            itemDrive(k, BATTERED_BOOK, "Read").expectMenu("Accept Quest", "Not Right Now");
            k.choose("Accept Quest").expectStage(B_STARTED, 0).expectStatus(1).expectVar(QUEST_VARP, B_STARTED).expectVarbit(VB_STARTED, 1).expectVarbit(VB_COMPLETE, 0);
            k.replay().expectRejected().expectStage(B_STARTED, 0);
            drive(k).expectChat(BOOK_PARTS, BOOK_FLIP).expectTranscript("box: <p=1>" + BOOK_PAGES[0], "box: <p=1>" + BOOK_PAGES[5]).expectNoDialogue();
            k.check(q.journal(k.p()).get(0).equals("Cut open the book to get a battered key."), "the journal opens with the Quick guide's first step: " + q.journal(k.p()));
            k.relog();
            // reading again: no offer, the book
            itemDrive(k, BATTERED_BOOK, "Read").expectChat(BOOK_PARTS, BOOK_FLIP).expectTranscript("box: <p=1>" + BOOK_PAGES[0]).expectNoDialogue().expectStage(B_STARTED, 0);

            // ---- E1: Cut-open: the slashed book and the key ----------------------------------------------------------------------------------
            k.item(BATTERED_BOOK, "Cut-open").expectChat(CUT_1, CUT_2).expectItem(BATTERED_BOOK, 0).expectItem(SLASHED_BOOK, 1).expectItem(BATTERED_KEY, 1);
            k.check(q.journal(k.p()).get(0).startsWith("<str>"), "the journal strikes the cut once the key is out");
            // a second book from the shelf, cut with a full backpack: the key drops to the floor (Transcript); then a knife on a third book
            k.at(2715, 3481, 0); objectDrive(k, bookcase, "Search"); expectItemBox(k, BOOK_CARRIED);   // the slashed book is "a copy"
            k.give(BATTERED_BOOK, 1).fill(0);
            k.item(BATTERED_BOOK, "Cut-open").expectChat(CUT_1, CUT_2, CUT_DROP).expectItem(SLASHED_BOOK, 2).expectItem(BATTERED_KEY, 1);
            // the area-loot window would take over with another takeable item near the shelf: a plain Take, as with the setting off
            k.unfill(); Native950AreaLoot.setEnabled(k.p(), false);
            k.pickup(BATTERED_KEY).expectItem(BATTERED_KEY, 2); Native950AreaLoot.setEnabled(k.p(), true);
            k.give(BATTERED_BOOK, 1).give(KNIFE, 1).use(KNIFE, BATTERED_BOOK).expectChat(CUT_1, CUT_2).expectItem(SLASHED_BOOK, 3).expectItem(BATTERED_KEY, 3).expectItem(KNIFE, 1);
            k.take(KNIFE).take(BATTERED_KEY).take(SLASHED_BOOK).give(SLASHED_BOOK, 1).give(BATTERED_KEY, 1).expectItem(SLASHED_BOOK, 1).expectItem(BATTERED_KEY, 1);
            // a lost key: the shelf again (slashed book carried, no key anywhere)
            k.take(BATTERED_KEY); objectDrive(k, bookcase, "Search"); expectItemBox(k, KEY_FOUND).expectItem(BATTERED_KEY, 1);
            k.relog();

            // ---- E2: the odd-looking wall with the key, the staircase down, the first-descent remark ----------------------------------------
            k.at(OUTSIDE_HOUSE).walkTo(2709, 3495);
            clickHere(k, wallWest, 1, WALL_WEST).expectMessage(WALL_OPEN).check(k.p().matches(new WorldTile(2709, 3496, 0)), "through the wall to the stairs, at " + k.p());
            k.expectFails("the descent remark before the stairs", () -> k.expectStage(B_STARTED, F_DESCENDED));
            step(k); k.f.objectClick(stairsDown, 1, STAIRS_DOWN);
            for (int i = 0; i < 20 && !inWorkshop(k.p()); i++) k.tick(1);
            unlocked(k);
            k.check(k.p().matches(ARRIVAL), "the staircase (navigation row 3415) lands at 2713,9887, at " + k.p());
            for (int i = 0; i < 5 && !k.conversing(); i++) k.tick(1);
            k.expectTranscript("me: " + DESCENT_LINE).expectStage(B_STARTED, F_DESCENDED); drive(k); k.expectNoDialogue();
            k.relog(); k.tick(3).expectNoDialogue();                                                          // once only
            // the way back up and out again (the wall lets the player out without a key from the stairs side), then down
            step(k); k.f.objectClick(stairsUp, 1, STAIRS_UP);
            for (int i = 0; i < 20 && k.p().getY() > 6400; i++) k.tick(1);
            unlocked(k); k.check(k.p().matches(STAIRS_UP_ARRIVAL), "up the staircase (navigation row 3416) to 2709,3498, at " + k.p());
            k.take(BATTERED_KEY).walkTo(2710, 3496);
            clickHere(k, wallEast, 1, WALL_EAST).check(k.p().matches(WALL_EAST_TILE), "out through the east leaf without the key, at " + k.p());
            clickHere(k, wallEast, 1, WALL_EAST).expectMessage(WALL_LOCKED).check(k.p().matches(WALL_EAST_TILE), "and not back in without it");
            k.give(BATTERED_KEY, 1); clickHere(k, wallEast, 1, WALL_EAST).expectMessage(WALL_OPEN).check(k.p().matches(new WorldTile(2710, 3496, 0)), "the east leaf with the key");
            step(k); k.f.objectClick(stairsDown, 1, STAIRS_DOWN);
            for (int i = 0; i < 20 && !inWorkshop(k.p()); i++) k.tick(1);
            unlocked(k); k.tick(2).expectNoDialogue().check(k.p().matches(ARRIVAL), "down again");

            // ---- E3: the water controls and the wheel (north room) ---------------------------------------------------------------------------
            k.walkTo(2719, 9903).expectForm(eastControl, CONTROL_OFF).expectForm(westControl, CONTROL_OFF).expectForm(wheel, WHEEL_STILL).expectForm(machinery, MACHINERY_STILL);
            k.object(eastControl, "Turn").expectMessage(HANDLE).expectStage(B_STARTED | B_CONTROL_EAST, F_DESCENDED).expectVarbit(VB_CONTROL_EAST, 1).expectForm(eastControl, CONTROL_ON);
            k.objectAs(eastControl, 1, CONTROL_OFF).expectRejected().expectStage(B_STARTED | B_CONTROL_EAST, F_DESCENDED);   // a form this client no longer draws
            k.object(wheelLever, "Pull").expectChat(LEVER, GATES_RESET).expectStage(B_STARTED, F_DESCENDED).expectVarbit(VB_CONTROL_EAST, 0).expectForm(wheel, WHEEL_STILL);
            k.expectFails("the wheel turning with one control", () -> k.expectVarbit(VB_WHEEL, 1));
            k.object(eastControl, "Turn").expectVarbit(VB_CONTROL_EAST, 1);
            k.object(westControl, "Turn").expectMessage(HANDLE).expectVarbit(VB_CONTROL_WEST, 1).expectForm(westControl, CONTROL_ON);
            k.object(westControl, "Turn").expectVarbit(VB_CONTROL_WEST, 0);                                // red again
            k.object(westControl, "Turn").expectVarbit(VB_CONTROL_WEST, 1);
            k.object(wheelLever, "Pull").expectChat(LEVER, WHEEL_STARTS).expectStage(B_STARTED | B_CONTROL_WEST | B_CONTROL_EAST | B_WHEEL, F_DESCENDED)
                    .expectVarbit(VB_WHEEL, 1).expectForm(wheel, WHEEL_TURNING).expectForm(machinery, MACHINERY_TURNING);
            int water = B_STARTED | B_CONTROL_WEST | B_CONTROL_EAST | B_WHEEL;
            k.relog().expectVarbit(VB_WHEEL, 1);

            // ---- E4: leather from the crate north-west of the hatch (once), the needle crate, an empty crate --------------------------------
            k.walkTo(2717, 9893);
            k.object(crateLeather, "Search").expectMessage(FOUND_LEATHER).expectItem(LEATHER, 1).expectStage(water, F_DESCENDED | F_LEATHER);
            k.object(crateLeather, "Search").expectMessage(EMPTY).expectItem(LEATHER, 1);
            k.take(LEATHER).object(crateLeather, "Search").expectMessage(EMPTY).expectItem(LEATHER, 0);      // "Once"
            k.give(LEATHER, 1);
            k.object(crateEmpty, "Search").expectMessage(EMPTY).expectNoChat(FOUND_NEEDLE);
            k.walkTo(2700, 9886).object(crateNeedle, "Search").expectMessage(FOUND_NEEDLE).expectItem(NEEDLE, 1);
            k.object(crateNeedle, "Search").expectMessage(EMPTY).expectItem(NEEDLE, 1);
            int leather = F_DESCENDED | F_LEATHER;

            // ---- E5: the bellows (east room): the lever before the fix, the fix refused, fixed, pumping -----------------------------------------
            k.walkTo(2713, 9887).walkTo(2733, 9887);
            k.object(bellowsLever, "Pull").expectChat(LEVER, BELLOWS_HOLE, BELLOWS_NEED_FIX).expectStage(water, leather);
            k.object(bellows, "Fix").expectMessage(FIX_NEEDS).expectItem(LEATHER, 1).expectStage(water, leather);       // no thread
            Integer beltNeedle = Native950Toolbelt.state(k.p()).remove(NEEDLE);
            k.take(NEEDLE).give(THREAD, 1).object(bellows, "Fix").expectMessage(FIX_NEEDS).expectItem(THREAD, 1);         // no needle anywhere
            k.give(NEEDLE, 1).object(bellows, "Fix").expectMessage(FIXED).expectItem(LEATHER, 0).expectItem(THREAD, 0).expectItem(NEEDLE, 1)
                    .expectStage(water | B_BELLOWS, leather).expectVarbit(VB_BELLOWS, 1).expectForm(bellows, BELLOWS_FIXED);
            if (beltNeedle != null) Native950Toolbelt.state(k.p()).put(NEEDLE, beltNeedle);
            k.objectAs(bellows, 1, BELLOWS_BROKEN).expectRejected().expectStage(water | B_BELLOWS, leather);              // the Fix form is gone
            k.give(LEATHER, 1); useDrawn(k, LEATHER, bellows, BELLOWS_FIXED).expectMessage(ALREADY_FIXED).expectItem(LEATHER, 1); k.take(LEATHER);
            k.expectFails("pumping before the lever", () -> k.expectStage(water | B_BELLOWS, leather | F_PUMPING));
            k.object(bellowsLever, "Pull").expectChat(LEVER, BELLOWS_PUMP).expectStage(water | B_BELLOWS, leather | F_PUMPING);
            int machines = water | B_BELLOWS, pumping = leather | F_PUMPING;
            k.check(q.journal(k.p()).get(3).startsWith("<str>"), "the journal strikes the bellows step");
            k.relog();

            // ---- E6: an elemental rock becomes this player's earth elemental; killed through native combat; the ore -----------------------
            k.walkTo(2713, 9887).walkTo(2704, 9894);
            Native950QuestTestFixture stranger = k.viewer("ewstranger", 2705, 9894, 0);
            k.expectVisible(rock, true).expectNpcVisible(stranger, rock, true);
            k.mark(); k.npc(rock, "Mine");
            NPC elemental = Native950QuestKills.find(k.p(), q, ELEMENTAL_TAG);
            k.check(elemental != null && elemental.getId() == EARTH_ELEMENTAL && Native950QuestNpcs.owner(elemental) == k.p(), "a private earth elemental rose from the rock");
            k.f.sync(); k.expectVisible(elemental, true).expectVisible(rock, false).expectNpcVisible(stranger, elemental, false).expectNpcVisible(stranger, rock, true);
            k.check(elemental.getNextForceTalk() != null && ELEMENTAL_SHOUT.equals(elemental.getNextForceTalk().getText()), "the elemental shouts 'Grr... Ge'roff us!'");
            // the rock this client no longer draws: a forged Mine is refused and no second elemental rises
            long refused = k.rejections(); k.f.npcClick(rock, 1); k.tick(2);
            k.check(k.rejections() > refused && Native950QuestKills.find(k.p(), q, ELEMENTAL_TAG) == elemental, "a forged Mine on the hidden rock is refused");
            k.level(Skills.ATTACK, 50).level(Skills.STRENGTH, 50).level(Skills.DEFENCE, 50).equip(RUNE_SCIMITAR);
            elemental = Native950QuestKills.find(k.p(), q, ELEMENTAL_TAG); k.f.sync();
            k.kill(elemental);
            k.tick(2).check(k.groundItemPresent(ORE) && k.groundItemPresent(ROCK), "the ore elemental dropped elemental ore and a rock");
            // two drops: the Take opens the area-loot window (Native950AreaLoot, the live default), whose Loot all takes both
            k.tryPickup(ORE).expectOpened(Native950AreaLoot.ROOT, Native950AreaLoot.HOST, Native950AreaLoot.INTERFACE);
            k.button(Native950AreaLoot.INTERFACE, 21, 1, -1, -1).tick(1).expectItem(ORE, 1).expectItem(ROCK, 1).take(ROCK);
            k.tick(8).expectVisible(rock, true);                                                              // the rock stands again once the elemental is gone
            k.check(q.journal(k.p()).get(5).startsWith("<str>"), "the journal strikes the elemental once the ore is held");
            k.relog();

            // ---- E7: the stone bowl (boxes), the lava trough, the furnace lit ---------------------------------------------------------------------
            k.walkTo(2713, 9887).walkTo(2724, 9893);
            k.object(boxes, "Search").expectMessage(FOUND_BOWL).expectItem(STONE_BOWL, 1);
            k.object(boxes, "Search").expectMessage(EMPTY).expectItem(STONE_BOWL, 1);
            k.walkTo(2720, 9888).walkTo(2724, 9876).expectForm(furnace, FURNACE_COLD).expectForm(fire, -1);
            useDrawn(k, ORE, furnace, FURNACE_COLD).expectMessage(FURNACE_COLD_LINE).expectItem(ORE, 1);
            useDrawn(k, STONE_BOWL, furnace, FURNACE_COLD).expectMessage(FURNACE_COLD_LINE).expectItem(STONE_BOWL, 1);
            k.walkTo(2716, 9872).use(STONE_BOWL, trough).expectMessage(LAVA_FILLED).expectItem(STONE_BOWL, 0).expectItem(LAVA_BOWL, 1);
            k.give(ORE, 1); k.use(ORE, trough).expectMessage(NOTHING).expectItem(ORE, 2); k.take(ORE).give(ORE, 1);
            useDrawn(k, LAVA_BOWL, furnace, FURNACE_COLD).expectChat(LAVA_EMPTIED, FURNACE_BURSTS).expectItem(LAVA_BOWL, 0).expectItem(STONE_BOWL, 1)
                    .expectStage(machines | B_FURNACE, pumping).expectVarbit(VB_FURNACE, 1).expectForm(furnace, FURNACE_LIT).expectForm(fire, FIRE);
            k.use(STONE_BOWL, trough); useDrawn(k, LAVA_BOWL, furnace, FURNACE_LIT).expectChat(LAVA_EMPTIED, FURNACE_ALREADY).expectStage(machines | B_FURNACE, pumping);
            int lit = machines | B_FURNACE;
            k.relog();

            // ---- E8: coal refused, then the ore with four coal ------------------------------------------------------------------------------------
            k.give(COAL, 3);
            markItems(); useDrawn(k, COAL, furnace, FURNACE_LIT); drive(k); expectItemBox(k, COAL_TOO_HOT).expectItem(COAL, 3);
            useDrawn(k, ORE, furnace, FURNACE_LIT).expectMessage(NEED_COAL).expectItem(ORE, 1).expectItem(COAL, 3);
            k.give(COAL, 1).mark();
            useDrawn(k, ORE, furnace, FURNACE_LIT).expectChat(ORE_PLACED, BAR_TAKEN).expectItem(ORE, 0).expectItem(COAL, 0).expectItem(BAR, 1).expectXp(Skills.SMITHING, 7.5);
            k.relog();

            // ---- E9: the workbench: no book, no hammer, then the shield completes the quest -------------------------------------------------------
            k.walkTo(2720, 9888).walkTo(2716, 9888);
            k.take(SLASHED_BOOK).bank(SLASHED_BOOK, 1);
            k.object(workbench, "Smith").expectMessage(NEED_BOOK).expectItem(BAR, 1).expectStage(lit, pumping);
            k.give(SHIELD, 1).item(SHIELD, "Wield").expectMessage(SHIELD_LOCKED).expectNotWorn(SHIELD); k.take(SHIELD);   // before completion (param 743)
            k.give(BATTERED_BOOK, 1);
            Integer beltHammer = Native950Toolbelt.state(k.p()).remove(HAMMER);
            k.object(workbench, "Smith").expectMessage(NEED_HAMMER).expectItem(BAR, 1).expectStage(lit, pumping);
            if (beltHammer != null) Native950Toolbelt.state(k.p()).put(HAMMER, beltHammer); else k.give(HAMMER, 1);
            k.vetoAdds(() -> k.object(workbench, "Smith")).expectItem(BAR, 1).expectItem(SHIELD, 0).expectStage(lit, pumping);   // all or nothing
            k.check(q.journal(k.p()).get(6).startsWith("<str>") && !q.journal(k.p()).get(7).startsWith("<str>"), "the journal: only the shield left: " + q.journal(k.p()));
            k.expectFails("complete before the shield", () -> k.expectStatus(2));
            k.mark(); k.object(workbench, "Smith").expectMessage(SHIELD_MADE).expectItem(BAR, 0).expectItem(SHIELD, 1);
            k.expectCompleted(qp, REWARD_LINES);
            row(k, B_COMPLETE, pumping | (lit & MACHINE) | Native950QuestRewards.DELIVERED, lit | B_COMPLETE).expectVarbit(VB_COMPLETE, 1).expectVarbit(VB_STARTED, 1).expectVarbit(VB_WHEEL, 1);
            k.expectXp(Skills.CRAFTING, 5000).expectXp(Skills.SMITHING, 5020);
            k.check(q.journal(k.p()).equals(java.util.Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>")), "the journal says complete");
            k.relog().expectVar(1297, qp + 1).expectStatus(2).expectVar(QUEST_VARP, lit | B_COMPLETE);
            k.mark().tick(5).expectNoReward();                                                               // no second reward

            // ---- I/J: after the quest ----------------------------------------------------------------------------------------------------------------
            k.item(SHIELD, "Wield").expectWorn(SHIELD);
            k.take(BATTERED_BOOK).walkTo(2717, 9893);
            k.object(crateLeather, "Search").expectMessage(EMPTY).expectItem(STONE_BOWL, 1);               // a bowl is already carried
            k.take(STONE_BOWL);
            k.object(crateLeather, "Search").expectMessage(FOUND_BOWL).expectItem(STONE_BOWL, 1).expectItem(LEATHER, 0);   // a stone bowl after the quest
            k.walkTo(2700, 9886).object(crateNeedle, "Search").expectMessage(FOUND_THREAD).expectItem(THREAD, 1);
            // a second elemental, a second bar, a second shield without the book
            k.walkTo(2704, 9894).npc(rock, "Mine");
            elemental = Native950QuestKills.find(k.p(), q, ELEMENTAL_TAG); k.check(elemental != null, "a rock still rises after the quest"); k.f.sync();
            k.kill(elemental).tick(2).tryPickup(ORE).button(Native950AreaLoot.INTERFACE, 21, 1, -1, -1).tick(1).expectItem(ORE, 1).expectItem(ROCK, 1).take(ROCK);
            k.give(COAL, 4).walkTo(2713, 9887).walkTo(2724, 9876);
            k.mark(); useDrawn(k, ORE, furnace, FURNACE_LIT).expectItem(BAR, 1).expectXp(Skills.SMITHING, 7.5);
            k.walkTo(2720, 9888).walkTo(2716, 9888);
            k.mark(); k.object(workbench, "Smith").expectMessage(SHIELD_MADE).expectItem(SHIELD, 1).expectItem(BAR, 0).expectXp(Skills.SMITHING, 20).expectXp(Skills.CRAFTING, 0)
                    .expectVar(QUEST_VARP, lit | B_COMPLETE);
            row(k, B_COMPLETE, pumping | (lit & MACHINE) | Native950QuestRewards.DELIVERED, lit | B_COMPLETE);
            k.check(k.questPoints() == qp + 1, "still one quest point");
            // the shelf after the quest hands out the slashed book
            k.take(SHIELD).at(2715, 3481, 0); objectDrive(k, bookcase, "Search"); expectItemBox(k, BOOK_BANKED);
            k.relog();

            // ---- H: an XP-locked completion: the quest completes, the XP waits, then is paid exactly once -------------------------------------------
            k.stage(lit, pumping).give(BAR, 1).give(SLASHED_BOOK, 1).at(2716, 9888, 0);
            int qpStaged = k.questPoints();
            k.p().setXpLocked(true);
            k.mark(); k.object(workbench, "Smith").expectMessage(SHIELD_MADE).expectItem(SHIELD, 1);
            k.expectCompleted(qpStaged, REWARD_LINES + "<br>" + "Your quest experience will be added once your experience is unlocked.")
                    .expectXp(Skills.CRAFTING, 0);
            row(k, B_COMPLETE, pumping | (lit & MACHINE), lit | B_COMPLETE);
            k.tick(3); row(k, B_COMPLETE, pumping | (lit & MACHINE), lit | B_COMPLETE).check(Native950QuestRewards.owed(k.p(), q), "the quest XP is owed while XP is locked");
            k.mark(); k.p().setXpLocked(false); k.tick(2);
            row(k, B_COMPLETE, pumping | (lit & MACHINE) | Native950QuestRewards.DELIVERED, lit | B_COMPLETE)
                    .expectXp(Skills.CRAFTING, 5000).expectXp(Skills.SMITHING, 5000).expectMessage("quest experience has been added");
            k.mark().tick(5).expectXp(Skills.CRAFTING, 0);

            // ---- the furnace "needs to be hotter" while the bellows do not pump (staged) ------------------------------------------------------------
            k.stage(B_STARTED | B_FURNACE | B_WHEEL, F_DESCENDED).give(ORE, 1).give(COAL, 4).at(2724, 9876, 0);
            useDrawn(k, ORE, furnace, FURNACE_LIT).expectMessage(NOT_HOT_ENOUGH).expectItem(ORE, 1).expectItem(COAL, 4);

            // ---- K: malformed saved rows ------------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{1, 0}, new int[]{B_STARTED | 1 << 19, 0}, new int[]{B_STARTED | 1 << 2, 0}, new int[]{B_STARTED, 1 << 5},
                    new int[]{B_STARTED, F_PUMPING}, new int[]{0, F_DESCENDED}, new int[]{B_COMPLETE, 1 << 6}, new int[]{B_COMPLETE, F_PUMPING},
                    new int[]{B_STARTED | B_COMPLETE >>> 1, 0});
            // a bare completed row (what a fixture marking every quest complete at MAX_STAGE writes) is legal, complete, and published with bit 1
            k.stage(B_COMPLETE, 0).expectStatus(2).expectVar(QUEST_VARP, B_COMPLETE | B_STARTED);
            k.summary("bookcase (no space/found/carried/lost key), Cut-open refused before the start, wall shut without the key; Read: Not Right Now, walked-away answer, "
                    + "requirement gate, Accept (varp 2675 bit 1 = client status script 2193's 'started'), book text; Cut-open (+ full backpack drop, knife); wall opened "
                    + "with the key and walked through both ways, stairs down/up (navigation rows), first-descent remark once; controls/lever (gates reset, wheel starts, "
                    + "stale control form refused); leather once, needle, empty crate; bellows lever before fix, fix refused without thread/needle, fixed, stale Fix form "
                    + "refused, pumping; rock mined into a private earth elemental (hidden rock for its owner only) killed through native combat, ore + rock dropped; stone "
                    + "bowl, lava trough, furnace lit, coal refused, ore smelted with 4 coal (+7.5 XP); workbench refused without book/hammer, vetoed smith all-or-nothing, "
                    + "shield completes the quest (bit 20, " + qp + " -> " + (qp + 1) + " QP, 5,000 Crafting + 5,000 Smithing XP); shield wield refused before, worn after; post-quest "
                    + "storage (bowl, thread), second elemental/bar/shield without the book; XP-locked completion owed then paid once; not-hot-enough furnace; malformed rows; "
                    + ITEMS.size() + " item boxes answered with 1189:20");
        });
    }
}
