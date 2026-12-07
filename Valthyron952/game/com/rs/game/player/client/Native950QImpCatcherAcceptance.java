package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950DynamicScene;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QImpCatcher.*;

/**
 * Imp Catcher start to finish through {@link Native950QuestAcceptanceKit}, every step a real encrypted input: Mizgog's
 * start (Goodbye, the requirement gate, a walked-away answer, Not Right Now, Accept, the note in all three branches),
 * reading the note, Grayzag, the fake beads; a bowl filled at the Lumbridge Castle sink and heated on a range (the
 * castle range refused before Cook's Assistant); the phlegmatic imp's remedies, a vetoed and a real hand-over of the
 * hot water, the vomit, a full backpack at the pile, a forged pile form, the bead, a destroyed bead reclaimed; the
 * choleric imp's fight (a private level-5 imp killed through native combat), an abandoned fight reset, the yield; the
 * melancholic imp's wrong answers, a walked-away cure resumed, the bead; the sanguine imp's race in its instance (lost
 * once standing still, then won by running the sixteen checkpoints); Mizgog's completion (screen, QP, desk, rewards,
 * lamp), post-quest lines and his amulet shop; a staged vetoed completion whose reward is owed, refused with a full
 * backpack and claimed once; malformed rows; relog after every stage.
 *
 * <p>Round-1 verification fixes: the way up is the Wizards' Tower beam (ground floor -> Mizgog's floor, the floor above
 * and back, top floor and bottom floor; object-navigation-950.tsv rows), the stale Mizgog 706 is never drawn, the fight is
 * won at level 1 with a bronze sword wielded through Wield, "Yes." at the nausea menu narrates the vomiting sound, a range
 * off the quest route (Varrock 24284) heats the bowl, Grayzag's "Is that your demon?", and the race's REBUILD_REGION and
 * checkpoint LOC_ADD_CHANGE / LOC_DEL are read off the wire through the session's own object view.
 *
 * <p>Round-2 verification fixes: after the quest Grayzag's "Well, yes, actually." returns to his menu (Transcript:Imp
 * Catcher, {{Tact|previous}}), and the bowl helper yields both uses to the skilling layer once it routes them.
 *
 * <p>Kit gap worked around here (reports/quests100/imp-catcher.md, Friction): the kit neither continues nor records
 * the chatbox item box (1189) that {@code Native950QuestScript.item} shows, so conversations are driven by
 * {@link #drive}, which answers 1189 with its real Continue (opcode 101 on 1189:20) and records the box's text.
 */
public final class Native950QImpCatcherAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>875 Magic XP lamp<br>An amulet of accuracy<br>Access to Mizgog's amulet shop";
    static final int SINK = 45299, CASTLE_RANGE = 114, HOUSE_RANGE = 45319, RUN_ORB_INTERFACE = 1465, RUN_ORB_COMPONENT = 15;
    static final int ALL_TAKEN = 5 | 5 << 3 | 5 << 6 | 5 << 9;
    /** The Wizards' Tower beam: multilocs 79770 (ground floor), 79771 (first and second floors), 79772 (top floor), at 3101,3154. */
    static final int[] BEAM_BASES = {79770, 79771, 79771, 79772};
    static final int BEAM_X = 3101, BEAM_Y = 3154, ARRIVAL_X = 3102, ARRIVAL_Y = 3155;
    static final int VARROCK_RANGE = 24284, BRONZE_SWORD = 1277, NPC_BITS = 7;
    private static final Charset CP1252 = Charset.forName("windows-1252");
    /** Item-box pages seen by {@link #drive}, in order; {@link #itemMark} starts a step's window. */
    private static final List<String> ITEMS = new ArrayList<>();
    private static int itemMark;

    // ---- item-box aware conversation driver --------------------------------------------------------------------------------
    private static String itemText(Native950QuestAcceptanceKit k) {
        List<Native950QuestTestFixture.Frame> frames = k.f.frames;
        for (int i = frames.size() - 1; i >= 0; i--) {
            Native950QuestTestFixture.Frame fr = frames.get(i);
            if (fr.kind == ServerPacket.IF_SETTEXT && fr.body.length >= 5 && Native950QuestTestFixture.be(fr.body, 0) == (1189 << 16 | 3))
                return new String(fr.body, 4, fr.body.length - 5, CP1252);
        }
        return "";
    }
    /** As the kit's dialogue(), plus the item box: continued with 1189:20 and its text recorded. */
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
    static Native950QuestAcceptanceKit expectItemBox(Native950QuestAcceptanceKit k, String start) {
        for (int i = itemMark; i < ITEMS.size(); i++) if (ITEMS.get(i).startsWith(start)) return k.check(true, "");
        return k.check(false, "item box '" + start + "' since the step, got " + ITEMS.subList(itemMark, ITEMS.size()));
    }
    static Native950QuestAcceptanceKit take(Native950QuestAcceptanceKit k, WorldObject pile) { itemMark = ITEMS.size(); k.object(pile, "Take"); return drive(k); }

    // ---- the Wizards' Tower beam -----------------------------------------------------------------------------------------------
    /** The beam's option through a real encrypted object click on the form this client draws; the player arrives inside the beam. */
    static Native950QuestAcceptanceKit beam(Native950QuestAcceptanceKit k, WorldObject[] beams, String option, int toPlane) {
        int from = k.p().getPlane();
        k.object(beams[from], option);
        for (int i = 0; i < 4 && k.p().getPlane() == from; i++) k.tick(1);
        // useStairs locks the player for 600 ms of wall-clock time (Player.lock(ticks) = currentTimeMillis + ticks * 600), which
        // the fixture's fast ticks never reach: wait it out, as one live tick would, before the next real walk
        for (int i = 0; i < 40 && k.p().isLocked(); i++) try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        k.tick(1).check(!k.p().isLocked(), "the beam's lock has expired");
        return k.check(k.p().getPlane() == toPlane && k.p().getX() == ARRIVAL_X && k.p().getY() == ARRIVAL_Y,
                "beam '" + option + "' on plane " + from + " lands inside the beam on plane " + toPlane + ", at " + k.p());
    }

    // ---- what Native950Session.tickFrame publishes for the scene: the instance's REBUILD_REGION and the loc diff ------------------
    private static Native950ObjectsView objectsView;
    private static int frameMark;
    /** One session frame for this player: a pending map rebuild (REBUILD_REGION inside an instance) and the object view's diff. */
    static Native950QuestAcceptanceKit publishScene(Native950QuestAcceptanceKit k) {
        if (objectsView == null) objectsView = new Native950ObjectsView(Thread.currentThread(), packet -> k.f.channel.write(packet));
        Player p = k.p();
        if (p.consumeNative950MapRefresh()) {
            objectsView.beforeRebuild();
            Native950Packets.Packet dynamic = Native950Instances.scene(p, NPC_BITS);
            if (dynamic != null) k.f.channel.write(dynamic);
        }
        objectsView.refresh(p);
        k.f.drain();
        return k;
    }
    static void markFrames(Native950QuestAcceptanceKit k) { k.f.drain(); frameMark = k.f.frames.size(); }
    static List<Native950QuestTestFixture.Frame> framesSinceMark(Native950QuestAcceptanceKit k, ServerPacket kind) {
        List<Native950QuestTestFixture.Frame> out = new ArrayList<>();
        for (int i = frameMark; i < k.f.frames.size(); i++) if (k.f.frames.get(i).kind == kind) out.add(k.f.frames.get(i));
        return out;
    }
    /** The loc id of a LOC_ADD_CHANGE body (Native950Packets.objectAdd: offset, id>>>16, id>>>24, id, id>>>8, shape). */
    static int locId(byte[] b) { return (b[3] & 255) | (b[4] & 255) << 8 | (b[1] & 255) << 16 | (b[2] & 255) << 24; }
    static boolean checkpointAdded(Native950QuestAcceptanceKit k) {
        for (Native950QuestTestFixture.Frame fr : framesSinceMark(k, ServerPacket.LOC_ADD_CHANGE)) if (locId(fr.body) == CHECKPOINT) return true;
        return false;
    }

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Imp Catcher", KEY, new WorldTile(3110, 3148, 1), k -> {
            Native950QImpCatcher q = Native950QImpCatcher.module();
            k.check(q != null, "Imp Catcher is the registered module for key 7");
            com.rs.utils.data.parsers.misc.ShopsDataParser.init();   // the store table the live bootstrap loads (Native950Bootstrap)
            // ---- A: pins ran in main(). B: the eight imp rows placed once; the standing NPCs used, never duplicated ------------------------
            k.populate(region -> Native950QuestSpawns.ensure(q, region), 8, PHLEGMATIC_TILE, CHOLERIC_TILE, MELANCHOLIC_TILE, SANGUINE_START_TILE, SANGUINE_FINISH_TILE);
            k.liveWorld(MIZGOG_TILE, PHLEGMATIC_TILE, CHOLERIC_TILE, MELANCHOLIC_TILE, SANGUINE_START_TILE, new WorldTile(3205, 3215, 0), new WorldTile(3230, 3196, 0));
            k.expectPlacedOnce(MIZGOG, MIZGOG_TILE).expectPlacedOnce(GRAYZAG, GRAYZAG_TILE).expectPlacedOnce(PHLEGMATIC, PHLEGMATIC_TILE)
                    .expectPlacedOnce(HEALTHY, PHLEGMATIC_TILE).expectPlacedOnce(CHOLERIC, CHOLERIC_TILE).expectPlacedOnce(CALM, CHOLERIC_TILE)
                    .expectPlacedOnce(MELANCHOLIC, MELANCHOLIC_TILE).expectPlacedOnce(HAPPY, MELANCHOLIC_TILE).expectPlacedOnce(SANGUINE, SANGUINE_START_TILE)
                    .expectPlacedOnce(SANGUINE, SANGUINE_FINISH_TILE).expectPlacedOnce(RELAXED, SANGUINE_FINISH_TILE);
            NPC mizgog = k.npc(MIZGOG, MIZGOG_TILE.getX(), MIZGOG_TILE.getY(), 1), grayzag = k.npc(GRAYZAG, GRAYZAG_TILE.getX(), GRAYZAG_TILE.getY(), 1);
            NPC phlegmatic = k.npc(PHLEGMATIC, PHLEGMATIC_TILE.getX(), PHLEGMATIC_TILE.getY(), 0), healthy = k.npc(HEALTHY, PHLEGMATIC_TILE.getX(), PHLEGMATIC_TILE.getY(), 0);
            NPC choleric = k.npc(CHOLERIC, CHOLERIC_TILE.getX(), CHOLERIC_TILE.getY(), 0), calm = k.npc(CALM, CHOLERIC_TILE.getX(), CHOLERIC_TILE.getY(), 0);
            NPC melancholic = k.npc(MELANCHOLIC, MELANCHOLIC_TILE.getX(), MELANCHOLIC_TILE.getY(), 0), happy = k.npc(HAPPY, MELANCHOLIC_TILE.getX(), MELANCHOLIC_TILE.getY(), 0);
            NPC sanguine = k.npc(SANGUINE, SANGUINE_START_TILE.getX(), SANGUINE_START_TILE.getY(), 0), tired = k.npc(SANGUINE, SANGUINE_FINISH_TILE.getX(), SANGUINE_FINISH_TILE.getY(), 0),
                    relaxed = k.npc(RELAXED, SANGUINE_FINISH_TILE.getX(), SANGUINE_FINISH_TILE.getY(), 0);
            WorldObject[] piles = new WorldObject[IMPS];
            for (int imp = 0; imp < IMPS; imp++) piles[imp] = k.object(BEAD_LOCS[imp], BEAD_TILES[imp].getX(), BEAD_TILES[imp].getY(), 0);
            WorldObject desk = k.object(DESK, DESK_TILE.getX(), DESK_TILE.getY(), 1), sink = k.object(SINK, 3205, 3215, 0),
                    castleRange = k.object(CASTLE_RANGE, 3212, 3215, 0), houseRange = k.object(HOUSE_RANGE, 3230, 3196, 0),
                    varrockRange = k.object(VARROCK_RANGE, 3229, 3402, 0);
            WorldObject[] beams = new WorldObject[4];
            for (int plane = 0; plane < 4; plane++) beams[plane] = k.object(BEAM_BASES[plane], BEAM_X, BEAM_Y, plane);
            int qp = k.questPoints();

            // ---- C: nothing before the start: no imp is drawn, Grayzag's own lines, the desk without beads ------------------------------
            k.at(3185, 3167, 0).expectVisible(phlegmatic, false).expectVisible(healthy, false);
            k.at(3310, 3258, 0).expectVisible(choleric, false).expectVisible(calm, false);
            k.at(3127, 3408, 0).expectVisible(sanguine, false).expectVisible(tired, false).expectVisible(relaxed, false);
            k.at(3110, 3149, 1).expectForm(desk, DESK_EMPTY);
            k.check(q.journal(k.p()).equals(java.util.Arrays.asList("Talk to Wizard Mizgog on the first floor of the Wizards' Tower, south of Draynor.",
                    "Must be able to defeat one level 5 imp.")), "the journal before the start is cache params 7814 + 7816: " + q.journal(k.p()));
            k.mark(); talk(k, grayzag, "Oh, sorry.").expectTranscript("npc: Not now. I'm trying to concentrate on a very difficult spell!",
                    "menu: Choose an option: | Is that your demon? | Oh, sorry.").expectNoDialogue().expectStage(0).expectNoReward();
            talk(k, grayzag, "Is that your demon?", "Oh, sorry.").expectTranscript("npc: Did I summon it, do you mean?",
                    "menu: Select an Option | How did it get here, then? | Oh, sorry.").expectNoDialogue();

            // ---- the way up (Quick guide: Mizgog is on the first floor, "just southeast of the beam"): the tower's beam ------------------------
            k.at(3106, 3163, 0).walkTo(3104, 3159);
            beam(k, beams, "Ascend", 1);                                     // 79773 [Ascend, Top floor], drawn from multiloc 79770
            beam(k, beams, "Ascend", 2);                                     // 79774 [Stand-in, Ascend, Descend, Top floor, Bottom floor]
            // the legacy Mizgog 706 (data spawns, 3103,3163,2, a pre-2017 id with a Trade option) is never drawn, and a forged click is refused
            List<NPC> olds = k.npcs(OLD_MIZGOG, new WorldTile(3103, 3163, 2), 3);
            k.check(olds.size() == 1, "the legacy Mizgog 706 is in the world list (data spawns), got " + olds.size());
            NPC oldMizgog = olds.get(0);
            k.expectVisible(oldMizgog, false).check(!k.f.view.canInteract(k.p(), oldMizgog.getIndex()), "the client cannot click the legacy Mizgog");
            k.walkTo(3103, 3161);
            for (int option : new int[]{1, 3}) {
                long refused = k.rejections(); k.f.npcClick(oldMizgog, option); k.tick(2);
                k.check(k.rejections() > refused && !k.conversing() && Native950ShopUi.viewing(k.p()) == null, "a forged option " + option + " on the hidden 706 is refused");
            }
            // w1fix: the hide is the stale row's tile box on this floor, never the id: a 706 standing elsewhere (a merchant row the shop router
            // opens, Native950ShopSafetyAcceptance's 3218,3258) and one on the floor below the stale row are both drawn and clickable
            NPC lumbridge706 = k.spawn(OLD_MIZGOG, 3218, 3258, 0), below706 = k.spawn(OLD_MIZGOG, 3103, 3161, 1);
            k.check(!Native950QImpCatcher.staleMizgog(lumbridge706) && !Native950QImpCatcher.staleMizgog(below706) && Native950QImpCatcher.staleMizgog(oldMizgog),
                    "only the tower's top-floor 706 is the stale row");
            k.at(3217, 3258, 0).expectVisible(lumbridge706, true);
            k.at(3104, 3160, 1).expectVisible(below706, true);
            k.at(3103, 3161, 2).expectVisible(oldMizgog, false);
            for (NPC placed : new NPC[]{lumbridge706, below706}) { Native950World.getInstance().removeAuthoredNpc(placed); if (com.rs.game.World.containsNPC(placed)) com.rs.game.World.removeNative950Npc(placed); }
            beam(k, beams, "Descend", 1);
            k.walkTo(3110, 3148).check(k.p().withinDistance(MIZGOG_TILE, 1), "Wizard Mizgog is reached on foot from the beam");

            // ---- D: Goodbye, the requirement gate, a walked-away answer, Not Right Now, then Accept ----------------------------------------
            talk(k, mizgog, "Goodbye.").expectTranscript("npc: My beads! Where are my beads?", "menu: Choose an option: | Can I help you? | Goodbye.").expectNoDialogue().expectStage(0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); def.skills.add(new int[]{Skills.MAGIC, 99});
            try { talk(k, mizgog, "Can I help you?", "Accept Quest").expectRequirementRefusal().expectStage(0); } finally { def.skills.clear(); }
            talk(k, mizgog, "Can I help you?").expectMenu("Accept Quest", "Not Right Now").walkAway().rawChoose(1).expectRejected().expectStage(0);
            talk(k, mizgog, "Can I help you?", "Not Right Now").expectNoDialogue().expectStage(0);
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            talk(k, mizgog, "Can I help you?").expectLine("Could you get my beads back for me?").choose("Accept Quest").expectStage(STARTED, 0).expectStatus(1)
                    .expectVar(QUEST_VARP, STARTED);
            k.replay().expectRejected().expectStage(STARTED);
            drive(k).expectLine("Wizard Mizgog opens his mouth to elaborate").expectItem(MESSAGE, 1).expectNoDialogue();
            expectItemBox(k, "Wizard Mizgog quietly scribbles a note");
            for (int imp = 0; imp < IMPS; imp++) k.expectVarbit(VARBITS[imp], 1);
            k.check(q.journal(k.p()).containsAll(java.util.Arrays.asList(DESCRIPTION_1, DESCRIPTION_2, NOTE_LINES[PHLEG], NOTE_LINES[SANG])),
                    "the journal opens with param 5968 and Mizgog's note: " + q.journal(k.p()));
            k.relog();
            // the note: read it, lose it (rewritten), lose it with a full backpack (crumpled)
            k.item(MESSAGE, "Read").expectLine("Red - sanguine - air (SW Varrock)"); drive(k).expectLine("Seek out my beads at the four elemental altars.");
            k.take(MESSAGE); talk(k, mizgog, "I don't yet have them all.").expectLine("Come back when you have them all. I've lost a white bead, a red bead, a black bead, and a yellow bead.")
                    .expectItem(MESSAGE, 1);
            expectItemBox(k, "Wizard Mizgog notices you've lost his note.");
            k.take(MESSAGE).fill(0); talk(k, mizgog, "I don't yet have them all.").expectLine("tries to write you a secret message, but you don't have room").expectItem(MESSAGE, 0);
            k.unfill(); talk(k, mizgog, "I don't yet have them all.").expectItem(MESSAGE, 1);
            // Grayzag's quest line, and Grayzag's fake beads shown to Mizgog
            talk(k, grayzag, "Is that your demon?", "How did it get here, then?", "I'll find them.").expectTranscript("npc: You're an imbecile! Do you really think you'll find four beads",
                    "menu: Choose an option: | Is that your demon? | I'll find them.", "npc: Did I summon it, do you mean?", "menu: Select an Option | How did it get here, then? | Oh, sorry.",
                    "npc: It's been here longer than anyone remembers.", "npc: Every time it's destroyed it reappears", "menu: Choose an option: | Is that your demon? | I'll find them.")
                    .expectNoDialogue().expectStage(STARTED, 0);
            k.give(FAKE_BEADS[0], 1).give(FAKE_BEADS[3], 1); talk(k, mizgog, "I don't yet have them all.")
                    .expectTranscript("me: I've brought 2 beads. Are they yours?", "box: <p=1>Wizard Mizgog takes one look at the fake beads").expectStage(STARTED, 0);
            k.take(FAKE_BEADS[0]).take(FAKE_BEADS[3]);

            // ---- E1: the phlegmatic imp (water ruins) ------------------------------------------------------------------------------------------
            k.at(3185, 3167, 0).expectVisible(phlegmatic, true).expectVisible(healthy, false);
            Native950QuestTestFixture stranger = k.viewer("impstranger", 3183, 3167, 0);
            k.expectNpcVisible(stranger, phlegmatic, false);                               // a player who has not started does not see him
            talk(k, phlegmatic).expectTranscript("npc: *sniff* Oh, you'd better not come close, mate.", "box: <p=1>The imp sneezes loudly")
                    .expectMenu("What you need is some chicken soup.", "Honey's really good for a cold.", "Have you tried a bowl of hot water?");
            drive(k, "What you need is some chicken soup.").expectLine("I'm a vegetarian.").expectMenu("What you need is some chicken soup.", "Honey's really good for a cold.", "Have you tried a bowl of hot water?");
            drive(k, "Honey's really good for a cold.", "Have you tried a bowl of hot water?").expectLine("Now, where can I find a bowl of hot water?")
                    .expectStage(STARTED, with(0, PHLEG, 2)).expectVarbit(VARBITS[PHLEG], 2);
            k.check(q.journal(k.p()).contains(HOT_WATER_TEXT), "the journal names the bowl of hot water (param 3822)");
            k.expectFails("the phlegmatic bead before the hot water", () -> k.expectVarbit(VARBITS[PHLEG], 4));
            k.objectAs(piles[PHLEG], 1, BEAD_FORMS[PHLEG]).expectRejected().expectItem(PHLEGMATIC_BEAD, 0).expectVarbit(VARBITS[PHLEG], 2);   // Take before the cure
            talk(k, phlegmatic).expectTranscript("npc: Did you bring a bowl of hot water?", "me: No.");
            k.give(BOWL, 1).use(BOWL, phlegmatic).expectMessage("Nothing interesting happens.").expectItem(BOWL, 1);
            // ---- E2: a bowl of hot water: the bowl filled at the Lumbridge Castle sink, heated on a range ----------------------------------------
            k.use(BOWL, sink).tick(4).expectItem(BOWL_OF_WATER, 1).expectItem(BOWL, 0);
            k.use(BOWL_OF_WATER, castleRange).expectMessage(Native950CooksAssistant.STATION_REFUSAL).tick(5).expectItem(BOWL_OF_WATER, 1);   // Cook's Assistant not done
            k.use(BOWL_OF_WATER, houseRange).tick(5).expectItem(HOT_WATER, 1).expectItem(BOWL_OF_WATER, 0);
            // the wiki's other heat: a fire the player lights (normal logs + tinderbox through the backpack's Light option)
            k.give(BOWL, 1).use(BOWL, sink).tick(4).expectItem(BOWL_OF_WATER, 1).level(Skills.FIREMAKING, 30);
            k.at(3225, 3240, 0).give(1511, 1).give(590, 1).item(1511, "Light");
            WorldTile fireTile = new WorldTile(3225, 3240, 0);
            for (int i = 0; i < 20 && com.rs.game.World.getObjectWithSlot(fireTile, com.rs.game.Region.OBJECT_SLOT_FLOOR) == null; i++) k.tick(1);
            WorldObject fire = com.rs.game.World.getObjectWithSlot(fireTile, com.rs.game.Region.OBJECT_SLOT_FLOOR);
            k.check(fire != null && Native950Firemaking.isFireObject(fire), "a fire was lit at " + fireTile + ": " + fire);
            k.use(BOWL_OF_WATER, fire).tick(5).expectItem(HOT_WATER, 2).expectItem(BOWL_OF_WATER, 0).take(590);
            // any station the cooking router cooks on heats it, not only the ranges near the route: the Varrock range 24284
            k.give(BOWL, 1).use(BOWL, sink).tick(4).expectItem(BOWL_OF_WATER, 1);
            k.use(BOWL_OF_WATER, varrockRange).tick(5).expectItem(HOT_WATER, 3).expectItem(BOWL_OF_WATER, 0);
            // round 2: filling / heating a bowl is general skilling. The quest hooks run before the skilling modes, so the helper
            // owns a use exactly while the skilling layer does not route it, and steps aside the moment it does: with the
            // skilling predicate answering yes, a real encrypted use no longer reaches the helper (the router falls through
            // to the skilling modes, which today answer "not ported") and nothing is made
            k.check(Native950QuestHooks.acceptsItemOnObject(k.p(), sink, BOWL) == !Native950HerbloreWater.acceptsItem(sink, BOWL),
                    "the quest owns bowl-on-sink exactly while the water-source layer does not route it");
            k.check(Native950QuestHooks.acceptsItemOnObject(k.p(), varrockRange, BOWL_OF_WATER) == !Native950Cooking.supportsRaw(BOWL_OF_WATER),
                    "the quest owns bowl-of-water-on-range exactly while the cooking table has no bowl-of-water row");
            java.util.function.BiPredicate<WorldObject, Integer> skillingNow = Native950QImpCatcherWater.skilling;
            try {
                Native950QImpCatcherWater.skilling = (o, id) -> true;   // as if the skilling layer routed both uses
                k.check(!Native950QuestHooks.acceptsItemOnObject(k.p(), sink, BOWL) && !Native950QuestHooks.acceptsItemOnObject(k.p(), varrockRange, BOWL_OF_WATER),
                        "the helper yields both bowl uses to the skilling layer");
                k.give(BOWL, 1).use(BOWL, sink).expectRejected().expectMessage("has not been ported yet").tick(4).expectItem(BOWL, 1).expectItem(BOWL_OF_WATER, 0);
                k.give(BOWL_OF_WATER, 1).use(BOWL_OF_WATER, varrockRange).expectRejected().expectMessage("has not been ported yet").tick(5)
                        .expectItem(BOWL_OF_WATER, 1).expectItem(HOT_WATER, 3);
            } finally { Native950QImpCatcherWater.skilling = skillingNow; }
            k.take(BOWL).take(BOWL_OF_WATER).expectItem(BOWL, 0).expectItem(BOWL_OF_WATER, 0);
            k.check(Native950Skilling.consumeItem(k.p(), HOT_WATER, 1), "the third bowl is set aside"); k.tick(1).expectItem(HOT_WATER, 2);
            k.at(3185, 3167, 0).vetoDeletes(() -> { k.use(HOT_WATER, phlegmatic); drive(k); });
            k.expectItem(HOT_WATER, 2).expectStage(STARTED, with(0, PHLEG, 2));          // a vetoed hand-over keeps the bowls and the stage
            talk(k, phlegmatic).expectTranscript("me: Alright, hold your head over this bowl", "npc: Wow! Cheers, mate.", "npc: Oh, hang about. I've got a reward for you.")
                    .expectItem(HOT_WATER, 1).expectMenu("Yes.", "No.");
            expectItemBox(k, "The imp immerses his face in the steam until he feels better.");
            drive(k, "No.").expectTranscript("box: <p=1>The imp vomits out the phlegmatic bead.", "npc: Better out than in.")
                    .expectStage(STARTED, with(0, PHLEG, 4)).expectVarbit(VARBITS[PHLEG], 4).expectForm(piles[PHLEG], BEAD_FORMS[PHLEG]);
            k.expectVisible(phlegmatic, false).expectVisible(healthy, true).expectNpcVisible(stranger, healthy, false);
            k.check(q.journal(k.p()).contains("Take the Phlegmatic bead it drops."), "the journal: the Quick guide's 'Take the Phlegmatic bead it drops.'");
            k.relog();
            k.at(3185, 3167, 0); talk(k, healthy).expectLine("The white pill's in there too.");
            k.objectAs(piles[PHLEG], 1, BEAD_FORMS[CHOL]).expectRejected().expectItem(PHLEGMATIC_BEAD, 0);   // a form this client does not draw
            k.fill(0); take(k, piles[PHLEG]).expectMessage("You need a free space in your backpack.").expectItem(PHLEGMATIC_BEAD, 0).expectStage(STARTED, with(0, PHLEG, 4));
            k.unfill(); take(k, piles[PHLEG]).expectItem(PHLEGMATIC_BEAD, 1).expectStage(STARTED, with(0, PHLEG, 5)).expectVarbit(VARBITS[PHLEG], 5).expectForm(piles[PHLEG], -1);
            expectItemBox(k, "You retrieve the phlegmatic bead and reluctantly clean up");
            k.objectAs(piles[PHLEG], 1, BEAD_FORMS[PHLEG]).expectRejected().expectItem(PHLEGMATIC_BEAD, 1);  // the pile is gone: a replayed Take gives nothing
            talk(k, healthy).expectTranscript("me: So what are you doing in this swamp?", "npc: Summoner's orders, boss.");
            // a destroyed bead can be reclaimed from the pile (29 July 2024 update, the bead's own destroy text)
            k.item(PHLEGMATIC_BEAD, "Destroy").respond(Native950DestroyPrompt.INTERFACE, Native950DestroyPrompt.YES, -1).tick(1).expectItem(PHLEGMATIC_BEAD, 0);
            k.walkAway().expectVarbit(VARBITS[PHLEG], 4).expectForm(piles[PHLEG], BEAD_FORMS[PHLEG]).expectStage(STARTED, with(0, PHLEG, 5));
            take(k, piles[PHLEG]).expectItem(PHLEGMATIC_BEAD, 1).expectVarbit(VARBITS[PHLEG], 5).expectStage(STARTED, with(0, PHLEG, 5));
            k.relog();

            // ---- E3: the choleric imp (fire ruins): talk, fight, yield ------------------------------------------------------------------------
            int flags = k.flags();
            k.at(3310, 3258, 0).expectVisible(choleric, true).expectVisible(calm, false);
            k.expectFails("the choleric bead before the fight", () -> k.expectVarbit(VARBITS[CHOL], 3));
            k.objectAs(piles[CHOL], 1, BEAD_FORMS[CHOL]).expectRejected().expectItem(CHOLERIC_BEAD, 0).expectVarbit(VARBITS[CHOL], 1);   // Take before the fight
            talk(k, choleric).expectTranscript("npc: What are you looking at, sunshine?", "me: Nothing. I just came to ask about--",
                    "npc: Oh, I'm 'nothing', am I?", "me: What pointy sword? You're not carrying a--").expectNoDialogue()
                    .expectStage(STARTED, with(flags, CHOL, 2)).expectVarbit(VARBITS[CHOL], 2);
            NPC fighter = Native950QuestKills.find(k.p(), q, FIGHTER_TAG);
            k.check(fighter != null && fighter.getId() == FIGHTER && Native950QuestNpcs.owner(fighter) == k.p(), "a private level-5 choleric imp rose for this player");
            k.f.sync(); k.expectVisible(choleric, false).expectVisible(fighter, true).expectNpcVisible(stranger, fighter, false);
            // walking off abandons the fight: the fighter retires and the angry imp is back when the player returns
            k.at(3340, 3258, 0).tick(2).check(Native950QuestKills.find(k.p(), q, FIGHTER_TAG) == null, "the fighter retires once the player is 18+ tiles away");
            k.at(3311, 3258, 0).walkTo(3310, 3258).expectStage(STARTED, flags).expectVarbit(VARBITS[CHOL], 1).expectVisible(choleric, true);
            talk(k, choleric).expectNoDialogue().expectStage(STARTED, with(flags, CHOL, 2));
            fighter = Native950QuestKills.find(k.p(), q, FIGHTER_TAG); k.f.sync();
            // "Must be able to defeat one level 5 imp" (cache param 7816): a fresh level-1 character with a starter weapon wielded through Wield
            k.check(k.p().getSkills().getLevelForXp(Skills.ATTACK) == 1 && k.p().getSkills().getLevelForXp(Skills.STRENGTH) == 1
                    && k.p().getSkills().getLevelForXp(Skills.DEFENCE) == 1, "melee skills are still level 1");
            k.at(3311, 3258, 0).equip(BRONZE_SWORD);
            fighter = Native950QuestKills.find(k.p(), q, FIGHTER_TAG); k.check(fighter != null, "the fighter waits while the sword is wielded"); k.f.sync();
            k.kill(fighter).expectStage(STARTED, with(flags, CHOL, 3)).expectVarbit(VARBITS[CHOL], 3);
            k.tick(3).expectLine("I yield! Please, " + (k.p().getAppearence().isMale() ? "sir" : "miss") + ", no more!");     // the yield plays once the fight is over
            drive(k, "No.").expectTranscript("box: <p=1>The imp vomits out the choleric bead.", "npc: That scuffle got it outta me system.",
                    "me: I'm going to need a long hot bath after I finish this quest.").expectVarbit(VARBITS[CHOL], 4).expectStage(STARTED, with(flags, CHOL, 4));
            k.expectVisible(calm, true).expectVisible(choleric, false);
            k.relog();
            k.at(3310, 3258, 0); talk(k, calm).expectLine("I'd rather not go near that yellow bead again.");
            take(k, piles[CHOL]).expectItem(CHOLERIC_BEAD, 1).expectVarbit(VARBITS[CHOL], 5);
            expectItemBox(k, "You retrieve the choleric bead and, grumbling under your breath");
            k.at(3310, 3258, 0); talk(k, calm).expectTranscript("me: So, what's the story behind the choleric bead?", "npc: The summoner had me steal it.");
            k.relog();

            // ---- E4: the melancholic imp (earth ruins): wrong answers, a walked-away cure resumed ----------------------------------------------
            flags = k.flags();
            k.at(3304, 3479, 0).expectVisible(melancholic, true).expectVisible(happy, false);
            talk(k, melancholic, "Stop feeling sorry for yourself.").expectLine("Oh, you wouldn't understand.").expectNoDialogue().expectStage(STARTED, flags);
            talk(k, melancholic, "Why would he be disappointed?", "I guess you're that kind of idiot.").expectLine("I deserve to be trapped here forever.").expectStage(STARTED, flags);
            talk(k, melancholic, "Why would he be disappointed?", "Some days you'll have setbacks. Tomorrow is a new day.", "The only one you're hurting is yourself.")
                    .expectLine("I'm unimportant and worthless.").expectStage(STARTED, flags);
            talk(k, melancholic, "Why would he be disappointed?", "Some days you'll have setbacks. Tomorrow is a new day.", "Take your time. No one is rushing you to feel better.")
                    .expectMenu("Yes.", "No.").expectLine("A gurgling erupts from the imp's belly.").expectStage(STARTED, with(flags, MELAN, 3));
            k.walkAway().expectNoDialogue().expectStage(STARTED, with(flags, MELAN, 3)).expectVarbit(VARBITS[MELAN], 3);
            k.relog();
            k.at(3304, 3479, 0); talk(k, melancholic).expectTranscript("npc: Thank you. I appreciate your help.").expectMenu("Yes.", "No.");
            k.choose("Yes."); drive(k).expectTranscript("box: <p=1>A vomiting sound plays.", "box: <p=1>The imp vomits out the melancholic bead.",
                    "npc: Wow! I'm glad I got that out. I feel so much better.").expectNoDialogue()
                    .expectStage(STARTED, with(flags, MELAN, 4)).expectVarbit(VARBITS[MELAN], 4).expectVisible(happy, true);
            talk(k, happy).expectLine("I'm not touching that bead again.");
            take(k, piles[MELAN]).expectItem(MELANCHOLIC_BEAD, 1).expectVarbit(VARBITS[MELAN], 5);
            expectItemBox(k, "You retrieve the melancholic bead");
            k.at(3304, 3479, 0); talk(k, happy).expectTranscript("npc: Ta for lifting me spirits.", "me: So what made you so pensive?");
            k.relog();
            // three beads are not four: Mizgog offers only "I don't yet have them all." and nothing is taken
            k.at(3110, 3148, 1); talk(k, mizgog).expectMenu("I don't yet have them all.", "Goodbye.");
            k.choose("Goodbye.").expectNoDialogue().expectItem(PHLEGMATIC_BEAD, 1).expectItem(CHOLERIC_BEAD, 1).expectItem(MELANCHOLIC_BEAD, 1).expectStatus(1);

            // ---- E5: the sanguine imp (air ruins): the race, lost once, then won --------------------------------------------------------------
            flags = k.flags();
            k.at(3127, 3409, 0).expectVisible(sanguine, true).expectVisible(tired, false);
            talk(k, sanguine).expectTranscript("npc: Gotta-guard-the-bead", "me: I challenge you to race around the air altar.", "npc: I-accept! Last-one-there-is-an-extra-large-egg!")
                    .expectStage(STARTED, with(flags, SANG, 2)).expectVarbit(VARBITS[SANG], 2);
            Native950QImpCatcherRace race = Native950QImpCatcherRace.of(k.p());
            k.check(race != null && race.instance() != null, "the race built its private instance");
            k.tick(2).check(race.instance().containsTile(k.p()), "the player stands in the instance, at " + k.p());
            for (int i = 0; i < 10 && !race.started(); i++) k.tick(1);
            k.check(race.started(), "the countdown ended").expectMessage("On your marks...").expectMessage("Get set...").expectMessage("GO!");
            k.tick(4).check(race.impCheckpoints() == 1, "the imp reached his first checkpoint in 3 ticks");
            // leaving mid-race (a teleport out) calls it off: nothing changes, the square is released, and the imp waits
            k.at(3127, 3415, 0).tick(1).check(!Native950QImpCatcherRace.racing(k.p()), "the race is off once the player is outside");
            Native950Instances.sweep(k.p()); k.tick(1);
            k.check(race.instance().released(), "the abandoned square is released").expectStage(STARTED, with(flags, SANG, 2)).expectNoChat("You won the race!").expectNoChat("You lost the race!");
            k.check(q.journal(k.p()).contains("Race the imp around the altar 4 times."), "the journal says what the sanguine imp wants (Quick guide)");
            talk(k, sanguine).expectTranscript("me: I challenge you to race around the air altar.").expectNoDialogue();
            race = Native950QImpCatcherRace.of(k.p());
            for (int i = 0; i < 12 && (race == null || !race.started()); i++) k.tick(1);
            k.check(race != null && race.started() && race.instance().containsTile(k.p()), "the second race started in a fresh instance");
            k.tick(100).expectMessage("You lost the race!").check(race.impCheckpoints() == Native950QImpCatcherRace.TOTAL && race.playerCheckpoints() == 0, "the imp ran all 16");
            k.tick(2); Native950Instances.sweep(k.p()); k.tick(1);                      // the session's per-tick sweep releases the square
            k.check(race.instance().released() && !Native950QImpCatcherRace.racing(k.p()), "back outside, the instance released")
                    .expectStage(STARTED, with(flags, SANG, 2)).expectVarbit(VARBITS[SANG], 2);
            k.relog();
            // the rematch, running
            k.at(3127, 3409, 0);
            if (!k.p().getRun()) k.button(RUN_ORB_INTERFACE, RUN_ORB_COMPONENT, 1, -1, -1).tick(1);
            k.check(k.p().getRun(), "the run orb switched running on");
            publishScene(k); markFrames(k);                                            // the scene as the session last published it
            talk(k, sanguine).expectTranscript("me: I challenge you to race around the air altar.").expectNoDialogue();
            race = Native950QImpCatcherRace.of(k.p());
            k.check(race != null, "a new race started");
            k.tick(2); publishScene(k);
            // on the wire: the instance's REBUILD_REGION, whose palette copies the air ruins' chunks (388-393 x 423-428)
            List<Native950QuestTestFixture.Frame> rebuilds = framesSinceMark(k, ServerPacket.REBUILD_REGION);
            k.check(rebuilds.size() == 1, "one REBUILD_REGION on entering the instance, got " + rebuilds.size());
            Native950DynamicScene.Decoded scene = Native950DynamicScene.decode(rebuilds.get(0).body);
            int copied = 0, foreign = 0;
            for (int plane = 0; plane < 4; plane++) for (int x = 0; x < scene.width; x++) for (int y = 0; y < scene.height; y++) {
                int e = scene.entry(plane, x, y);
                if (e < 0) continue;
                int cx = (e >>> 14) & 0x3ff, cy = (e >>> 3) & 0x7ff;
                if (cx >= 388 && cx <= 393 && cy >= 423 && cy <= 428) copied++; else foreign++;
            }
            k.check(copied >= 36 && foreign == 0, "the REBUILD_REGION palette copies the 36 air-ruins chunks and nothing else, found " + copied + " / " + foreign);
            for (int i = 0; i < 14 && !race.started(); i++) k.tick(1);
            k.check(race.started(), "the countdown ended again");
            markFrames(k); publishScene(k);
            k.check(checkpointAdded(k), "GO: the first Checkpoint 106615 is published (LOC_ADD_CHANGE)");
            for (int c = 0; c < Native950QImpCatcherRace.TOTAL; c++) {
                WorldTile t = race.checkpoint(c);
                if (c == Native950QImpCatcherRace.TOTAL - 1) {
                    // the finish moves the winner out on the tick they reach it, so the last leg ends on the checkpoint's edge:
                    // up to two tiles short of it, then one step in (the kit's walkTo requires arriving where it aimed)
                    WorldTile shy = race.instance().tileOf(new WorldTile(3125, 3409, 0)), edge = race.instance().tileOf(new WorldTile(3126, 3410, 0));
                    k.walkTo(shy.getX(), shy.getY()).check(race.playerCheckpoints() == c, "two tiles short of the finish is not inside it");
                    t = edge;
                }
                markFrames(k);
                k.walkTo(t.getX(), t.getY()).expectMessage("Checkpoint " + (c + 1) + "/16");
                if (c < Native950QImpCatcherRace.TOTAL - 1) {
                    publishScene(k);
                    k.check(checkpointAdded(k) && !framesSinceMark(k, ServerPacket.LOC_DEL).isEmpty(),
                            "checkpoint " + (c + 1) + ": the reached Checkpoint is deleted (LOC_DEL) and the next one added (LOC_ADD_CHANGE 106615)");
                }
            }
            k.expectMessage("You won the race!").check(race.impCheckpoints() < Native950QImpCatcherRace.TOTAL, "won before the imp's sixteenth (" + race.impCheckpoints() + ")")
                    .expectStage(STARTED, with(flags, SANG, 3)).expectVarbit(VARBITS[SANG], 3);
            k.tick(2); Native950Instances.sweep(k.p()); k.tick(3);
            k.check(k.p().matches(Native950QImpCatcherRace.FINISH_RETURN), "out beside the tired imp, at " + k.p());
            k.expectLine("You've done... worn me out.").expectVisible(tired, true).expectVisible(sanguine, false);
            drive(k, "No.").expectTranscript("box: <p=1>The imp vomits out the sanguine bead.", "npc: Ah, that's better.").expectVarbit(VARBITS[SANG], 4).expectVisible(relaxed, true);
            k.relog();
            k.at(3124, 3397, 0); talk(k, relaxed).expectTranscript("npc: Ooh, mate. You're standing in puke.");
            take(k, piles[SANG]).expectItem(SANGUINE_BEAD, 1).expectVarbit(VARBITS[SANG], 5).expectStage(STARTED, ALL_TAKEN);
            expectItemBox(k, "You retrieve the sanguine bead");
            k.at(3124, 3397, 0); talk(k, relaxed).expectTranscript("me: So, how did you wind up with the sanguine bead?", "npc: Well, Wizard Grayzigzag summoned me");
            k.relog();

            // ---- I: the four beads to Mizgog (up the beam again): completion, screen, QP, desk, rewards, lamp ---------------------------------
            k.at(3106, 3163, 0).walkTo(3104, 3159); beam(k, beams, "Ascend", 1); k.walkTo(3110, 3148);
            k.expectFails("complete before the beads are handed over", () -> k.expectStatus(2));
            k.check(q.journal(k.p()).contains("Return and talk to Wizard Mizgog."), "the journal: 'Return and talk to Wizard Mizgog.' (Quick guide)");
            k.mark(); talk(k, mizgog, "I've got all four beads.").expectTranscript("menu: Choose an option: | I've got all four beads. | Goodbye.", "npc: Thank you! Give them here",
                    "box: <p=1>Mizgog places the four beads on their holder");
            expectItemBox(k, "You give the sanguine and choleric beads"); expectItemBox(k, "You give the melancholic and phlegmatic beads");
            k.expectCompleted(qp, REWARD_LINES).expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectVar(QUEST_VARP, COMPLETE).expectForm(desk, DESK_BEADS);
            for (int bead : BEADS) k.expectItem(bead, 0);
            k.expectItem(AMULET, 1).expectItem(LAMP, 1);
            k.item(LAMP, "Rub").expectMessage("The lamp grants you 875 Magic XP.").expectItem(LAMP, 0).expectXp(Skills.MAGIC, 875);
            k.relog().expectVar(1297, qp + 1).expectStatus(2);
            for (int imp = 0; imp < IMPS; imp++) k.expectVarbit(VARBITS[imp], 5);
            k.check(q.journal(k.p()).get(0).equals("<col=ffcc66>QUEST COMPLETE!</col>"), "the journal says complete: " + q.journal(k.p()));

            // ---- J: post-quest: Mizgog's shop, no second reward, Grayzag's own lines, the imps ---------------------------------------------------
            k.at(3110, 3148, 1).mark(); talk(k, mizgog).expectLine("What can I do for you, adventurer?").expectMenu("Do you have any more amulets of accuracy?", "Goodbye.");
            k.choose("Do you have any more amulets of accuracy?").tick(1).check(Native950ShopUi.viewing(k.p()) != null, "Mizgog's Amulets of Accuracy opened").expectNoReward();
            k.closeModal().tick(2);
            // round 2: "Well, yes, actually." goes back to the menu (Transcript:Imp Catcher, {{Tact|previous}}), then the demon node, then again
            k.mark(); talk(k, grayzag, "Well, yes, actually.").expectTranscript("npc: So you got the old fool his beads. Think you're clever do you?",
                    "menu: Choose an option: | Well, yes, actually. | Is that your demon? | Never mind.", "npc: You'd better watch your back",
                    "menu: Choose an option: | Well, yes, actually. | Is that your demon? | Never mind.")
                    .expectMenu("Well, yes, actually.", "Is that your demon?", "Never mind.").expectNoReward();
            drive(k, "Is that your demon?", "How did it get here, then?", "Well, yes, actually.", "Never mind.").expectTranscript("npc: Did I summon it, do you mean?",
                    "npc: Every time it's destroyed it reappears", "menu: Choose an option: | Well, yes, actually. | Is that your demon? | Never mind.",
                    "npc: You'd better watch your back", "menu: Choose an option: | Well, yes, actually. | Is that your demon? | Never mind.").expectNoDialogue().expectNoReward();
            talk(k, grayzag, "Is that your demon?", "How did it get here, then?", "Never mind.").expectTranscript("npc: Did I summon it, do you mean?",
                    "npc: Every time it's destroyed it reappears", "menu: Choose an option: | Well, yes, actually. | Is that your demon? | Never mind.").expectNoDialogue();
            // every other beam option, and the legacy 706 still hidden after the quest
            k.at(3104, 3156, 1); beam(k, beams, "Top floor", 3); beam(k, beams, "Bottom floor", 0); beam(k, beams, "Top floor", 3); beam(k, beams, "Descend", 2);
            k.expectVisible(oldMizgog, false);
            beam(k, beams, "Bottom floor", 0); beam(k, beams, "Ascend", 1); beam(k, beams, "Top floor", 3);
            k.at(3104, 3156, 2); beam(k, beams, "Ascend", 3); k.at(3104, 3156, 1); beam(k, beams, "Bottom floor", 0);
            k.at(3185, 3167, 0).mark(); talk(k, healthy).expectLine("Summoner's orders, boss.").expectNoReward();

            // ---- H: a vetoed completion (staged): the stage commits, the reward is owed, refused with a full backpack, claimed exactly once ----
            k.stage(STARTED, ALL_TAKEN); for (int bead : BEADS) k.give(bead, 1);
            int qpStaged = k.questPoints();
            k.at(3110, 3148, 1).vetoAdds(() -> talk(k, mizgog, "I've got all four beads."));
            k.expectCompleted(qpStaged, REWARD_LINES + "<br>Make room in your backpack, then collect your reward from Wizard Mizgog.")
                    .expectStage(COMPLETE, 0).expectItem(AMULET, 1).expectItem(LAMP, 0);
            for (int bead : BEADS) k.expectItem(bead, 0);
            k.relog().expectStage(COMPLETE, 0);
            k.fill(0).mark(); talk(k, mizgog).expectMessage("You need 2 free backpack spaces to collect your reward.").expectNoReward().expectStage(COMPLETE, 0);
            k.unfill(); talk(k, mizgog).expectItem(AMULET, 2).expectItem(LAMP, 1).expectStage(COMPLETE, Native950QuestRewards.DELIVERED);
            expectItemBox(k, "Wizard Mizgog hands you an amulet of accuracy and a Magic XP lamp.");
            k.mark(); talk(k, mizgog, "Goodbye.").expectLine("What can I do for you, adventurer?").expectNoReward();

            // ---- K: malformed saved rows ---------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{3, 0}, new int[]{COMPLETE, 1}, new int[]{STARTED, 1 << IMP_BITS}, new int[]{STARTED, with(0, MELAN, 2)},
                    new int[]{STARTED, with(0, PHLEG, 1)}, new int[]{0, 5});
            k.summary("Mizgog's start (Goodbye, gate, walk-away, Not Right Now, Accept, the note x3), Grayzag, fake beads; bowl filled + heated on a range and on a lit fire (castle range gated); "
                    + "phlegmatic remedies/veto/hot water/vomit/full backpack/forged form/bead/destroy+reclaim; choleric fight through native combat incl. an abandoned fight; "
                    + "melancholic wrong answers + resumed cure; sanguine race in its instance abandoned, lost, then won over 16 checkpoints; completion " + qp + " -> " + (qp + 1)
                    + " QP, desk 16170, amulet + 875 Magic XP lamp, shop 2108; staged veto -> owed -> refused full -> claimed once; 6 malformed rows; "
                    + ITEMS.size() + " item boxes answered with 1189:20; round 1: Wizards' Tower beam up/down/top/bottom on every floor, legacy Mizgog 706 never drawn "
                    + "(forged Talk-to/Trade refused), choleric fight won at level 1 with a wielded bronze sword, 'Yes.' narrates the vomiting sound, "
                    + "Varrock range 24284 heats the bowl, Grayzag's demon node before, during and after the quest, Mizgog with three beads offers no hand-over, forged Takes "
                    + "before the cure/fight refused, race on the wire: REBUILD_REGION of the 36 air-ruins chunks, LOC_ADD_CHANGE 106615 for all 16 checkpoints and LOC_DEL for the 15 left behind; journal from cache/wiki text; "
                    + "round 2: post-quest Grayzag's 'Well, yes, actually.' returns to his menu (twice, around the demon node), the bowl helper yields both uses "
                    + "to the skilling layer when it routes them (real encrypted uses refused, nothing made)");
        });
    }
}
