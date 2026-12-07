package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.rs.game.player.client.Native950QLetThemEatPie.*;

/**
 * Let Them Eat Pie start to finish through {@link Native950QuestAcceptanceKit}, every Quick-guide step as a real encrypted
 * input in the wiki's order: the bait barrel and the ground bait, wheat from the field, the watermill's stairs, hopper, controls
 * and flour bin, the pie shell, the crayfish buried by walking into the flax field, the kebbit hole, then (the Quick guide's own
 * order, uninterrupted) the pie made, baked in the Pick and Lute's oven and shown to Nails in ONE talk; the detours on staged rows
 * (the lost crust, the uncooked pie at 9, another range, a banked pie); Foppish Pierre pickpocketed through the Thieving skill,
 * the spiced pie, the Pick and Lute's spiral stairs, Rolo's serving scene (interrupted and resumed), the fade downstairs (and a
 * relog there), the chest and the seal (with room first, then the full-backpack case), the forged letter, Pierre, and the
 * completion with a full backpack (XP now, pies and spices later) and with room (everything at once); the pouch's +50 life
 * points on food, carried and worn. Round 2: the animal pen and the wheat field bury the crayfish too; Head Farmer Jones's store
 * gives its one free raw potato through Trade; every lost-item replacement Nails hands back; the Cooking-below-10 question.
 *
 * <p>Kit gap worked around here (reported): the kit's {@code cont()}/{@code dialogue()} do not answer the 1189 item box and its
 * transcript does not record the box's text, so {@link #pages} drives every page and records each item box (1189:3) itself.
 */
public final class Native950QLetThemEatPieAcceptance {
    static final List<String> BOXES = new ArrayList<>();
    static final String REWARD_LINES = "1 Quest Point<br>100 Cooking XP<br>150 Thieving XP<br>Pouch of expensive spices (+50 lifepoints from all food when worn or carried)<br>5 meat pies";
    static final WorldTile FLAX = new WorldTile(2885, 3472, 0), WHEAT_FIELD = new WorldTile(2895, 3398, 0), MILL = new WorldTile(2893, 3426, 0);
    /** A range away from the Pick and Lute ("You can also cook it on any other range"): map object 2728 "Range", south of Taverley. */
    static final WorldTile OTHER_RANGE = new WorldTile(2844, 3367, 0);

    /** Copies of this item lying on the ground for this player in the 3x3 regions around them (the kit's floorItem finds one). */
    static int lying(Native950QuestAcceptanceKit k, int id) {
        int n = 0, rx = k.p().getX() >> 6, ry = k.p().getY() >> 6;
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++)
            for (com.rs.game.item.floor.FloorItem f : com.rs.game.World.getRegion(((rx + dx) << 8) | (ry + dy)).getGroundItemsSafe())
                if (f != null && f.getId() == id && f.hasOwner() && k.p().getUsername().equalsIgnoreCase(f.getOwner())) n += f.getAmount();
        return n;
    }
    /** Eats one meat pie through the real backpack "Eat" and returns the life points it restored (engine units). */
    static int bite(Native950QuestAcceptanceKit k) {
        k.p().addFoodDelay(-60_000);                                                      // setup: the previous bite's wall-clock delay is over
        k.p().setHitpoints(Math.max(1, k.p().getMaxHitpoints() - 60));                    // setup: room for any bite plus the bonus
        int before = k.p().getHitpoints();
        k.give(MEAT_PIE, 1).item(MEAT_PIE, "Eat").expectMessage("You eat the meat pie.");
        return k.p().getHitpoints() - before;
    }

    /** Continues every page (NPC, player, message and item boxes), taking the next choice at each menu; records the item boxes. */
    static Native950QuestAcceptanceKit pages(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 400 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); }
            else if (face == 1189) itemBox(k);
            else if (face == 1184 || face == 1191 || face == 1186) k.cont();
            else break;
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used + " (menu " + k.menu() + ")");
    }
    /** Continue on the 1189 item box (component 20) through the real transport, checked against the decoder. */
    static void itemBox(Native950QuestAcceptanceKit k) {
        BOXES.add(k.f.text(1189, 3));
        k.f.cont();
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.DialogueClickAction && ((Native950Actions.DialogueClickAction) a).interfaceId() == 1189
                && ((Native950Actions.DialogueClickAction) a).componentId() == 20, "the item box Continue decodes as 1189:20, got " + a);
    }
    static Native950QuestAcceptanceKit talk(Native950QuestAcceptanceKit k, NPC n, Object... choices) { k.open(n); return pages(k, choices); }
    /** The "Asking Nails Newton" question offered only below Cooking level 10 (Transcript: {{Topt|...|cond=Cooking level lower than 10:}}). */
    static final String COOKING_Q = "What happens if I'm not skilled enough to cook pies?";
    /** At the open option menu: {@code label} is offered (or not). */
    static Native950QuestAcceptanceKit offers(Native950QuestAcceptanceKit k, String label, boolean offered) {
        boolean open = k.f.dialogue() == 1188;
        return k.check(open && k.menu().contains(label) == offered, "'" + label + "' " + (offered ? "offered" : "not offered") + " at " + k.stage() + "/" + k.flags()
                + " with Cooking " + k.p().getSkills().getLevelForXp(Skills.COOKING) + ", menu " + k.menu() + " (dialogue " + k.f.dialogue() + ")");
    }
    /** Walks one tile (a real ground click) inside a burial area with a raw crayfish at stage 6: it is buried and dug up manky. */
    static void bury(Native950QuestAcceptanceKit k, int x, int y, int toX, int toY) {
        k.at(x, y, 0).give(RAW_CRAYFISH, 1).walkTo(toX, toY).expectMessage("Some time passes...");
        pages(k); box(k, "You dig up the crayfish a while later, and find it disgustingly moist with decay.");
        k.expectItem(RAW_CRAYFISH, 0).expectItem(MANKY_CRAYFISH, 1).expectStage(SHELL, 0);
    }
    static Native950QuestAcceptanceKit box(Native950QuestAcceptanceKit k, String text) {
        for (String b : BOXES) if (b != null && b.contains(text)) { BOXES.clear(); return k.check(true, ""); }
        return k.check(false, "item box '" + text + "' shown, got " + BOXES);
    }

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Let Them Eat Pie", QUEST_KEY, new WorldTile(2882, 3445, 0), k -> {
            Native950QLetThemEatPie q = (Native950QLetThemEatPie) Native950QuestRegistry.implementation(QUEST_KEY);
            com.rs.utils.data.parsers.misc.ShopsDataParser.init();       // setup: the live boot's store load (Native950Bootstrap), which the kit's world skips
            // ---- A/B: pins ran in main(); Kepple's two forms placed once; everyone else is the live Taverley table -----------------
            k.populate(region -> Native950QuestSpawns.ensure(q, region), 2, KEPPLE_TILE);
            k.liveWorld(NAILS_TILE, PIERRE_TILE, ROLO_TILE, BARREL_TILE, HOLE_NORTH_TILE, FLAX, WHEAT_FIELD, MILL);
            k.expectPlacedOnce(NAILS, NAILS_TILE).expectPlacedOnce(PIERRE, PIERRE_TILE).expectPlacedOnce(ROLO, ROLO_TILE).expectPlacedOnce(CHAIR, ROLO_TILE)
                    .expectPlacedOnce(KEPPLE, KEPPLE_TILE).expectPlacedOnce(KEPPLE_AFTER, KEPPLE_TILE);
            NPC nails = k.npc(NAILS, NAILS_TILE), pierre = k.npc(PIERRE, PIERRE_TILE), rolo = k.npc(ROLO, ROLO_TILE), chair = k.npc(CHAIR, ROLO_TILE),
                    kepple = k.npc(KEPPLE, KEPPLE_TILE), traumatised = k.npc(KEPPLE_AFTER, KEPPLE_TILE);
            WorldTile jonesTile = new WorldTile(2889, 3468, 0);                                     // Head Farmer Jones: the Taverley city table
            k.expectPlacedOnce(HEAD_FARMER_JONES, jonesTile);
            NPC jones = k.npc(HEAD_FARMER_JONES, jonesTile);
            WorldObject barrel = k.object(BARREL, 2907, 3411, 0), hopper = k.object(HOPPER_OBJECT, 2893, 3426, 1), controls = k.object(CONTROLS, 2894, 3425, 1),
                    bin = k.object(FLOUR_BIN, 2893, 3424, 0), chest = k.object(CHEST, 2895, 3443, 1), holeNorth = k.object(HOLE_NORTH, 2873, 3488, 0),
                    holeSouth = k.object(HOLE_SOUTH, 2868, 3475, 0), oven = k.object(OVEN_WEST, 2897, 3440, 0), wheat = k.object(67268, 2891, 3398, 0),
                    millUp = k.object(66637, 2890, 3426, 0), millDown = k.object(66638, 2890, 3426, 1), pubUp = k.object(7104, 2888, 3443, 0), pubDown = k.object(7107, 2890, 3442, 1);
            int qp = k.questPoints();

            // ---- C: before the start: Rolo drawn (not his chair), the first Kepple, an inert barrel; nothing moves ------------------
            k.at(2894, 3443, 1).expectVisible(rolo, true).expectVisible(chair, false).expectVisible(kepple, true).expectVisible(traumatised, false);
            k.mark();
            talk(k, rolo).expectTranscript("me: Hello!", "npc: Do you have my pie?", "me: No, I don't have your pie.", "so why would they send a serving",
                    "npc: Fetch the head of this establishment! I will have your job for embarrassing me!").expectStage(0);
            talk(k, kepple, "What are you doing here?", "I think I'm done here.").expectTranscript("npc: Hello? Hello? What kind of low-class greeting is this?",
                    "Salutations, ", "npc: Turning a healthy profit!", "npc: Very well, it was...nice talking to you.");
            k.object(chest, "Open").expectLine("I don't want to get caught by Rolo stealing his stuff. I'd better wait for a better opportunity.");
            pages(k);
            talk(k, pierre).expectTranscript("npc: Oh, are you addressing...me?", "npc: I'm sorry, I can't hear it when poor people are upset. Toodle-pip.");
            k.at(2906, 3411, 0).expectForm(barrel, BARREL_INERT).objectAs(barrel, 1, BARREL_SEARCH).expectRejected().expectItem(BAIT, 0);
            // the Hunter holes' Inspect is not the quest's before it starts (left to the Hunter tracking owner)
            k.check(!q.acceptsObject(k.p(), holeSouth, 1), "the quest does not claim the hole's Inspect at stage 0");
            k.object(holeSouth, "Inspect").expectNoChat("You don't need a stinking potato right now.").expectNoDialogue();
            k.expectStage(0).expectNoReward();

            // ---- D: Not Right Now, the requirement gate, a walked-away answer, then Accept through the real menu ---------------------
            k.open(nails); pages(k).expectMenu("Accept Quest", "Not Right Now").expectTranscript("npc: Hey, you looking for work?", "npc: You in, or not?");
            k.choose("Not Right Now"); pages(k).expectTranscript("me: Sorry, but no.", "npc: Well that was pretty blunt. I'll be waiting here if you change your mind.").expectStage(0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(QUEST_KEY); def.skills.add(new int[]{Skills.COOKING, 99});
            try { k.open(nails); pages(k, "Accept Quest"); k.expectRequirementRefusal(); } finally { def.skills.clear(); }
            k.open(nails); pages(k); k.walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 5 before Accept", () -> k.expectStage(STARTED));
            k.level(Skills.COOKING, 1).open(nails); pages(k, "Accept Quest", "What do you need me to do again?");
            offers(k, COOKING_Q, true); pages(k, COOKING_Q, "I'd best get on with it then.");       // Cooking below 10: the "bung" answer, then back to the menu
            k.expectStage(STARTED, 0).expectStatus(1).expectVarbit(13240, STARTED)
                    .expectTranscript("me: You know what, that sounds like a good plan.", "npc: Upstairs there is a hopper.", "npc: You know what? That's not a problem.",
                            "npc: So just bung it in the oven until the top goes a little bit crispy and you're fine.", "me: You know what, that does make a lot of sense.",
                            "npc: Ok, see you about.");
            box(k, "You can find some fishing bait on the way to the wheat field.");
            k.replay().expectRejected().expectStage(STARTED);
            k.relog();
            k.level(Skills.COOKING, 10); talk(k, nails); offers(k, COOKING_Q, false); pages(k, "I'd best get on with it then."); k.level(Skills.COOKING, 1); // Cooking 10: not asked

            // ---- the pie shell: bait (barrel and ground), wheat, hopper, controls, flour bin -----------------------------------------
            k.at(2906, 3411, 0).expectForm(barrel, BARREL_SEARCH).object(barrel, "Search");
            pages(k); box(k, "You gather some fishing bait from the bait barrel."); k.expectItem(BAIT, 1);
            k.object(barrel, "Search"); pages(k); k.expectItem(BAIT, 1).expectTranscript("You already have enough fishing bait in your inventory to make maggoty flour.");
            k.pickup(BAIT).expectItem(BAIT, 2);                                        // the ground bait by the barrel (worldSpawns)
            k.at(2892, 3426, 0).object(millUp, "Climb"); pages(k, "Climb up"); k.tick(2).check(k.p().getPlane() == 1, "the watermill stairs lead up, plane " + k.p().getPlane());
            k.use(BAIT, hopper); pages(k); k.expectTranscript("You should add some wheat to the hopper first.").expectStage(STARTED, 0);
            k.object(controls, "Operate").expectMessage("Nothing interesting happens.").expectStage(STARTED, 0);
            k.at(2892, 3398, 0).object(wheat, "Pick").expectItem(WHEAT, 1);
            k.at(2890, 3428, 1);
            k.vetoDeletes(() -> k.object(hopper, "Investigate"));
            pages(k); k.expectStage(STARTED, 0).expectItem(WHEAT, 1).expectItem(BAIT, 2);                 // a vetoed removal changes nothing
            k.expectFails("the hopper filled before Investigate", () -> k.expectStage(STARTED, HOPPER));
            k.object(hopper, "Investigate").expectChat("You put the wheat in the hopper.", "You put the fishing bait in the hopper.");
            pages(k); box(k, "You put the fishing bait in the hopper.");
            k.expectStage(STARTED, HOPPER).expectItem(WHEAT, 0).expectItem(BAIT, 1).expectTranscript("me: Well, I'd best pull that lever and mush this stuff before anyone notices.");
            k.use(BAIT, hopper); pages(k); k.expectTranscript("There are enough maggots in there for now.").expectItem(BAIT, 1);
            k.object(controls, "Operate").expectMessage("You operate the hopper. The wheat slides down the chute.");
            pages(k); k.expectStage(STARTED, MILLED).expectVarbit(FLOUR_BIN_VARBIT, 1).expectForm(bin, BIN_FULL);
            k.object(controls, "Operate"); pages(k); k.expectTranscript("You don't want this mess contaminating the flour downstairs.");
            k.relog().expectVarbit(FLOUR_BIN_VARBIT, 1).expectForm(bin, BIN_FULL);
            k.at(2891, 3427, 1).object(millDown, "Climb"); pages(k, "Climb down"); k.tick(2).check(k.p().getPlane() == 0, "the watermill stairs lead down, plane " + k.p().getPlane());
            k.objectAs(bin, 1, BIN_EMPTY).expectRejected().expectItem(MAGGOTY_FLOUR, 0);                  // a form this client does not draw
            k.fill(0).object(bin, "Take-flour").expectMessage("You don't have enough inventory space.").expectItem(MAGGOTY_FLOUR, 0).expectStage(STARTED, MILLED).unfill();
            k.object(bin, "Take-flour"); pages(k); box(k, "You fill a pot with the disgusting mix of shredded maggots and flour.");
            k.expectItem(MAGGOTY_FLOUR, 1).expectStage(STARTED, 0).expectVarbit(FLOUR_BIN_VARBIT, 0).expectForm(bin, BIN_EMPTY);
            k.expectFails("the pie shell before Nails takes the flour", () -> k.expectStage(SHELL));
            talk(k, nails); offers(k, COOKING_Q, true); pages(k, "I'd best get on with it then.");
            k.expectTranscript("me: I have the flour you wanted here.", "npc: But first, let me take care of that flour for ya!",
                    "me: Urgh...This is not going to be pretty...");
            box(k, "Nails crafts a rather disgusting pie shell for you.");
            k.expectStage(SHELL, 0).expectItem(MAGGOTY_FLOUR, 0).expectItem(PIE_SHELL, 1);
            k.relog();

            // ---- the filling: Rolo refuses the shell; the crayfish is buried by walking into the flax field -----------------------------
            talk(k, rolo).expectTranscript("me: Uh, I have this pie shell.", "npc: This is an empty pie shell that has lumps in it!");
            // before Nails asks for a potato the holes answer with the transcript's line (stages 5-6 claim Inspect)
            k.object(holeSouth, "Inspect").expectMessage("You don't need a stinking potato right now.").expectStage(SHELL, 0).expectItem(STINKING_POTATO, 0);
            k.at(2885, 3469, 0).walkTo(2885, 3470).expectNoDialogue().expectItem(MANKY_CRAYFISH, 0);       // no crayfish: nothing happens
            k.at(2885, 3469, 0).give(RAW_CRAYFISH, 1);
            k.walkTo(2885, 3470).expectMessage("Some time passes...");
            pages(k); box(k, "You dig up the crayfish a while later, and find it disgustingly moist with decay.");
            k.expectItem(RAW_CRAYFISH, 0).expectItem(MANKY_CRAYFISH, 1).expectStage(SHELL, 0);
            // the other two "Crayfish burying area" polygons ("the flax field, wheat field or the animal pen"), each with a fresh crayfish;
            // just south of the animal pen (outside every polygon) nothing happens
            k.take(MANKY_CRAYFISH).at(2884, 3480, 0).give(RAW_CRAYFISH, 1).walkTo(2885, 3480).expectNoDialogue().expectItem(RAW_CRAYFISH, 1).expectItem(MANKY_CRAYFISH, 0).take(RAW_CRAYFISH);
            bury(k, 2885, 3485, 2885, 3486);                                                             // inside the animal pen
            k.take(MANKY_CRAYFISH);
            bury(k, 2893, 3395, 2894, 3395);                                                             // inside the wheat field
            k.use(MANKY_CRAYFISH, PIE_SHELL).expectMessage("You don't need to make a terrible pie right now.").expectItem(PIE_SHELL, 1).expectItem(MANKY_CRAYFISH, 1);
            talk(k, nails); offers(k, COOKING_Q, true); pages(k, "I'd best get on with it then.");
            k.expectTranscript("me: Well they aren't biting too well. Look at this little feller!", "npc: Oh, Saradomin... That thing stinks!",
                    "npc: If you don't have a potato then Head Farmer Jones might well have one you can use.", "npc: Kebbit burrows are full of hair")
                    .expectNoLine("I have a crop of potatoes growing");                          // no potato crop in the Taverley patch
            k.expectStage(POTATO, 0).expectItem(PIE_SHELL, 1);
            k.relog();

            // ---- the Quick guide's own order, uninterrupted: inspect a hole, make the pie, cook it at the pub, ONE talk to Nails ------------
            k.object(holeSouth, "Inspect").expectMessage("Nothing interesting happens.").expectItem(STINKING_POTATO, 0).expectStage(POTATO, 0); // no potato yet
            // "(Optional) trade with Head Farmer Jones to receive a free raw potato": his store's Free! section (Take 1), one potato only
            k.npc(jones, "Trade");
            com.rs.game.player.content.shops.ShopViewer store = Native950ShopUi.viewing(k.p());
            k.check(store != null, "Head Farmer Jones's Trade opens his store");
            int potatoCell = -1;
            for (int s = 0; s < 8 && potatoCell < 0; s++) if (Native950FreeSamples.itemAt(k.p(), store, s) == RAW_POTATO) potatoCell = s;
            k.check(potatoCell >= 0, "his store's Free! section offers a raw potato");
            int coins = k.f.amount(995);
            k.button(1265, Native950FreeSamples.FREE_GRID, 2, potatoCell, RAW_POTATO).expectItem(RAW_POTATO, 1).expectItem(995, coins);          // free
            k.button(1265, Native950FreeSamples.FREE_GRID, 2, potatoCell, RAW_POTATO).expectItem(RAW_POTATO, 1)            // one only: the cell is empty now
                    .check(Native950FreeSamples.itemAt(k.p(), store, potatoCell) == -1, "Jones's free raw potato is taken");
            k.button(1265, 217, 1, -1, -1).check(Native950ShopUi.viewing(k.p()) == null, "the store window's X (1265:217) closes it");
            k.object(holeSouth, "Inspect");
            pages(k); box(k, "With great reluctance you push the poor, innocent potato in the hole");
            k.expectItem(RAW_POTATO, 0).expectItem(STINKING_POTATO, 1).expectTranscript("me: Or I could go see Nails for more information maybe...").expectStage(POTATO, 0);
            k.give(RAW_POTATO, 1).use(RAW_POTATO, holeNorth).expectMessage("You don't need any more stinking potatoes right now.").expectItem(RAW_POTATO, 1).take(RAW_POTATO);
            k.use(STINKING_POTATO, MANKY_CRAYFISH); pages(k); box(k, "You squish the crayfish and the potato into the pie crust and force the top on.");
            k.expectStage(POTATO, ASSEMBLED).expectItem(UNCOOKED_PIE, 1).expectItem(PIE_SHELL, 0).expectItem(MANKY_CRAYFISH, 0).expectItem(STINKING_POTATO, 0);
            talk(k, rolo).expectTranscript("me: I have this pie here. Do you want it?", "the fish just winked at me.");
            k.at(2898, 3440, 0).use(UNCOOKED_PIE, oven); pages(k); box(k, "You recover the terrible pie from the oven. The stench of it is nauseating.");
            k.expectStage(POTATO, ASSEMBLED | COOKED).expectItem(TERRIBLE_PIE, 1).expectItem(UNCOOKED_PIE, 0);
            k.use(TERRIBLE_PIE, oven); pages(k); box(k, "there is no point in burning it by putting it back in the oven.");
            talk(k, rolo).expectTranscript("me: Here, I have your pie for you.", "npc: Get it away from me, you ragamuffin, before I give you a thrashing!");
            talk(k, nails).expectTranscript("npc: How is that pie coming along?", "me: Hey Nails, check this pie out!", "npc: One of Rolo's fellow merchants, Foppish Pierre",
                    "Then you can take it up to Rolo and see if he swallows it.").expectNoLine("I shoved the potato").expectNoLine("stick the crayfish and potato inside the shell");
            k.expectStage(SPICES, 0).expectItem(TERRIBLE_PIE, 1);
            k.relog();

            // ---- detours on staged rows: the uncooked pie at 9, the lost crust, "any other range", a banked pie -------------------------------
            k.take(TERRIBLE_PIE).stage(POTATO, ASSEMBLED).give(UNCOOKED_PIE, 1);             // assembled before the potato talk, not cooked yet
            talk(k, nails); offers(k, COOKING_Q, true); pages(k, "I'd best get on with it then.");
            k.expectTranscript("npc: How is that pie coming along?", "npc: Well this is pretty simple.",
                    "me: That sounds like a plan. One thing before I go.").expectNoLine("I shoved the potato");
            k.expectStage(BAKE, ASSEMBLED);
            k.take(UNCOOKED_PIE).stage(POTATO, 0).give(MANKY_CRAYFISH, 1).give(STINKING_POTATO, 1);   // the crust lost before the potato talk
            k.expectFails("the lost crust replaced before Nails is asked", () -> k.expectItem(PIE_SHELL, 1));
            talk(k, nails, "I'd best get on with it then.").expectTranscript("me: I lost the maggoty pie crust...", "npc: Oh, that's no problem.",
                    "me: I shoved the potato down a kebbit hole. Here it is.", "npc: Now you have everything", "Because my nose hairs are bleaching.");
            box(k, "Nails roots around in his pack and hands you the lost item.");
            k.expectStage(BAKE, 0).expectItem(PIE_SHELL, 1);
            k.use(MANKY_CRAYFISH, PIE_SHELL); pages(k); box(k, "You squish the crayfish and the potato into the pie crust");
            k.expectStage(BAKE, ASSEMBLED);
            k.level(Skills.COOKING, 10); talk(k, nails, "What do you need me to do again?"); offers(k, COOKING_Q, false); // Cooking 10: not asked at 10 either
            pages(k, "I'd best get on with it then.").expectTranscript("npc: How is that pie coming along?",
                    "npc: Well this is pretty simple.", "npc: Well this is pretty simple.", "npc: Ok, see you about.").expectStage(BAKE, ASSEMBLED);
            k.level(Skills.COOKING, 1);
            WorldObject otherRange = k.object(2728, OTHER_RANGE.getX(), OTHER_RANGE.getY(), 0);
            k.use(UNCOOKED_PIE, otherRange); pages(k); box(k, "You recover the terrible pie from the oven. The stench of it is nauseating.");
            k.expectStage(BAKE, ASSEMBLED | COOKED).expectItem(TERRIBLE_PIE, 1).expectItem(UNCOOKED_PIE, 0);
            k.take(TERRIBLE_PIE).bank(TERRIBLE_PIE, 1);                                        // banked: a reminder, no transition
            talk(k, nails, "I'd best get on with it then.").expectTranscript("npc: How is that pie coming along?", "npc: Yea. Then bring it to me so I can have a look, ok?",
                    "npc: Ok, see you about.").expectNoLine("Hey Nails, check this pie out!").expectStage(BAKE, ASSEMBLED | COOKED);
            k.p().getBank().removeItem(new com.rs.game.item.Item(TERRIBLE_PIE, 1)); k.check(k.banked(TERRIBLE_PIE) == 0, "the pie left the bank");
            k.give(TERRIBLE_PIE, 1);
            talk(k, nails).expectTranscript("me: Hey Nails, check this pie out!", "npc: Guh...that thing stinks!").expectStage(SPICES, 0);

            // ---- lost items: every replacement Nails hands back ("I lost the ..."), through real talks on staged rows ---------------------------
            k.take(TERRIBLE_PIE).stage(POTATO, 0).give(PIE_SHELL, 1).give(STINKING_POTATO, 1);          // 9, potato made: the manky crayfish lost
            talk(k, nails, "I'd best get on with it then.").expectTranscript("npc: How is that pie coming along?", "me: I lost the manky crayfish...",
                    "npc: Oh, that's no problem. One of the other thieves in the tavern found the manky crayfish and gave it to me.",
                    "me: I shoved the potato down a kebbit hole. Here it is.", "npc: Now you have everything", "Because my nose hairs are bleaching.");
            box(k, "Nails roots around in his pack and hands you the lost item.");
            k.expectStage(BAKE, 0).expectItem(MANKY_CRAYFISH, 1).expectItem(PIE_SHELL, 1).expectItem(STINKING_POTATO, 1);
            k.take(STINKING_POTATO).fill(0);                                                            // 10: the stinking potato lost, no room for it
            talk(k, nails, "I'd best get on with it then.").expectTranscript("npc: How is that pie coming along?", "me: I lost the stinking potato...",
                    "npc: Well you seem to have no space to take the stinking potato back, even if I did have it.", "Because my nose hairs aren't bleaching.");
            k.expectStage(BAKE, 0).expectItem(STINKING_POTATO, 0).unfill();
            talk(k, nails, "I'd best get on with it then.").expectTranscript("me: I lost the stinking potato...",
                    "npc: Oh, that's no problem. One of the other thieves in the tavern found the stinking potato and gave it to me.", "Because my nose hairs are bleaching.");
            box(k, "Nails roots around in his pack and hands you the lost item.");
            k.expectStage(BAKE, 0).expectItem(STINKING_POTATO, 1).expectItem(RAW_POTATO, 0);
            k.take(PIE_SHELL).take(MANKY_CRAYFISH).take(STINKING_POTATO).stage(POTATO, ASSEMBLED);      // 9, assembled: the uncooked pie lost
            talk(k, nails, "I'd best get on with it then.").expectTranscript("npc: How is that pie coming along?", "me: I lost the terrible pie...",
                    "npc: Oh, that's no problem. One of the other thieves in the tavern found the terrible pie and gave it to me.", "npc: Well this is pretty simple.");
            box(k, "Nails roots around in his pack and hands you the lost item.");
            k.expectStage(BAKE, ASSEMBLED).expectItem(UNCOOKED_PIE, 1).expectItem(TERRIBLE_PIE, 0);
            k.take(UNCOOKED_PIE).stage(BAKE, ASSEMBLED | COOKED);                                       // 10, cooked: the terrible pie lost
            talk(k, nails).expectTranscript("npc: How is that pie coming along?", "me: I lost the terrible pie...",
                    "npc: Oh, that's no problem. One of the other thieves in the tavern found the terrible pie and gave it to me.", "me: Hey Nails, check this pie out!",
                    "npc: One of Rolo's fellow merchants");
            box(k, "Nails roots around in his pack and hands you the lost item.");
            k.expectStage(SPICES, 0).expectItem(TERRIBLE_PIE, 1).expectItem(UNCOOKED_PIE, 0);
            talk(k, nails); offers(k, COOKING_Q, false).check(k.menu().contains("Why is Pierre carrying spices on himself?"), "11: Pierre's question offered");
            pages(k, "I'd best get on with it then.").expectTranscript("npc: That was quick. How did it go?", "npc: Ok, see you about.");
            k.take(TERRIBLE_PIE).fill(0);                                                               // 11: the pie lost, no room - one of his dozen waits
            talk(k, nails).expectTranscript("me: I'm sorry. I lost the pie.", "npc: That's terrible. We'll have to use one of the dozen or so I perfected that recipe on.",
                    "npc: Oh, uh...it has nothing to do with the advances in forensic investigation.",
                    "npc: Anyway, you need to go make some space in your backpack. I'll just clean my fingerprints off the pie");
            k.expectStage(SPICES, 0).expectItem(TERRIBLE_PIE, 0).unfill();
            talk(k, nails).expectTranscript("me: I'm sorry. I lost the pie.", "npc: Here, this one hasn't got my dabs all over it. Good luck!").expectNoLine("make some space");
            box(k, "Nails hands you a pie while wearing some thick gloves.");
            k.expectStage(SPICES, 0).expectItem(TERRIBLE_PIE, 1).expectItem(UNCOOKED_PIE, 0);
            k.take(TERRIBLE_PIE).stage(STOLEN, 0).give(QUEST_SPICES, 1);                                // 13, spices stolen: the pie lost
            talk(k, nails).expectTranscript("me: I'm sorry. I lost the pie.", "npc: Here, this one hasn't got my dabs all over it. Good luck!");
            box(k, "Nails hands you a pie while wearing some thick gloves.");
            k.expectStage(STOLEN, 0).expectItem(TERRIBLE_PIE, 1).expectItem(QUEST_SPICES, 1);
            k.take(TERRIBLE_PIE).take(QUEST_SPICES).stage(STOLEN, SPICED).fill(0);                      // 13, spiced: the mouth-watering pie lost, no room
            talk(k, nails).expectTranscript("me: You wouldn't happen to have seen that spiced pie, would you?", "npc: You mean this one?",
                    "npc: Yes, I have it with me. But you need some space to take it back.", "npc: I'm not sure. It's kind of hazy.");
            k.expectStage(STOLEN, SPICED).expectItem(SPICED_PIE, 0).unfill();
            talk(k, nails).expectTranscript("me: You wouldn't happen to have seen that spiced pie, would you?", "npc: You mean this one?",
                    "me: How...where did you find this?", "npc: I...don't...know?");
            box(k, "Nails hands you the same spiced pie you lost earlier.");
            k.expectStage(STOLEN, SPICED).expectItem(SPICED_PIE, 1).expectItem(TERRIBLE_PIE, 0);
            k.take(SPICED_PIE).stage(SPICES, 0).give(TERRIBLE_PIE, 1);                                  // back to the main path's row: 11, the pie held
            k.relog();

            // ---- attentive serving: Pierre's pocket (the Thieving skill's own attempt), the spiced pie ----------------------------------
            k.level(Skills.THIEVING, 50).mark();
            double thieving = k.f.xp(Skills.THIEVING);
            k.give(995, 10).fill(0).npc(pierre, "Pickpocket").tick(6);                       // full backpack: "The expensive spices fall to the floor."
            k.expectMessage("You attempt to pick the foppish pierre's pocket.").expectMessage("You successfully ").expectMessage("The expensive spices fall to the floor.");
            pages(k); box(k, "You manage to lift the container of spices from Pierre's pocket.");
            k.expectStage(STOLEN, 0).expectItem(QUEST_SPICES, 0).check(k.f.xp(Skills.THIEVING) > thieving, "the pickpocket paid its own Thieving XP");
            k.check(lying(k, QUEST_SPICES) == 1, "one spices on the floor, got " + lying(k, QUEST_SPICES));
            BOXES.clear();                                                                    // still on the floor: Pierre's pocket is the ordinary target
            k.npc(pierre, "Pickpocket").tick(6).expectNoChat("The expensive spices fall to the floor.").expectNoDialogue()
                    .check(BOXES.isEmpty(), "no second spices box").check(lying(k, QUEST_SPICES) == 1, "still one spices on the floor, got " + lying(k, QUEST_SPICES));
            k.walkAway().expectStage(STOLEN, 0);
            k.unfill().pickup(QUEST_SPICES).expectItem(QUEST_SPICES, 1).check(lying(k, QUEST_SPICES) == 0, "no spices left on the floor");
            k.take(QUEST_SPICES);                                                             // lost before the pie is spiced: Pierre's pocket again
            talk(k, nails, "I'd best get on with it then.").expectTranscript("npc: That was quick. How did it go?", "npc: Just go and nick them off him");
            k.npc(pierre, "Pickpocket").tick(6).expectMessage("You successfully ");
            pages(k); box(k, "You manage to lift the container of spices from Pierre's pocket.");
            k.expectStage(STOLEN, 0).expectItem(QUEST_SPICES, 1);
            BOXES.clear();                                                                    // holding them: his pocket is the ordinary Thieving target again
            k.npc(pierre, "Pickpocket").tick(6).expectMessage("You successfully ").expectItem(QUEST_SPICES, 1).expectNoDialogue()
                    .check(BOXES.isEmpty(), "no second spices box").walkAway().expectStage(STOLEN, 0);
            talk(k, pierre).expectTranscript("npc: You there! Oik! I need your assistance!", "npc: I'm ruined! Ruined!");
            k.use(QUEST_SPICES, TERRIBLE_PIE); pages(k); box(k, "With a few dashes of spice, the pie seems a lot more appealing.");
            k.expectStage(STOLEN, SPICED).expectItem(SPICED_PIE, 1).expectItem(TERRIBLE_PIE, 0).expectItem(QUEST_SPICES, 0);
            talk(k, nails, "Why is Pierre carrying spices on himself?", "I'd best get on with it then.")
                    .expectTranscript("npc: Is this about what to do next? Because all you need to do is go up and give the pie to Rolo.", "npc: Spices are big business, my friend!");
            k.relog();

            // ---- Rolo: the pie is served (the scene is interrupted after the name menu opens, then resumed) ------------------------------
            k.at(2888, 3445, 0).object(pubUp, "Climb-up").check(k.p().getPlane() == 1, "the Pick and Lute's spiral stairs lead up");
            k.open(rolo); for (int i = 0; i < 12 && k.f.dialogue() != 1188; i++) k.cont();
            k.expectMenu("Squishy Crust Belly Filler", "Crayfish a la Manque", "Pomme de Kebbit Pie").expectStage(SERVED, 0).expectItem(SPICED_PIE, 0);
            k.walkAway().expectNoDialogue().expectStage(SERVED, 0);
            k.relog().expectStage(SERVED, 0);
            talk(k, rolo, "Crayfish a la Manque").expectTranscript("npc: What is this?", "me: Uh...we call it a crayfish a la manque.",
                    "npc: A crayfish a la manque eh? Let's see what it tastes like...").expectNoLine("Five...four...three...two...");
            k.expectStage(EATING, 2).expectFails("Rolo carted away before he has eaten", () -> k.expectStage(SEAL, CARTED));
            // "Screen fades out and in, showing the player downstairs": the countdown opens on the Pick and Lute's ground floor
            k.tick(2).check(k.p().matches(PUB_DOWNSTAIRS), "the fade moves the player downstairs, at " + k.p())
                    .check(k.conversing() && k.f.dialogue() == 1191, "the countdown opens downstairs (player page), face " + k.f.dialogue());
            // interrupted downstairs (a relog): Rolo, still at his table at 20 beside the arrogant Kepple, starts eating again
            k.relog().expectStage(EATING, 2).check(k.p().getPlane() == 0, "the relog keeps the player downstairs");
            k.at(2888, 3445, 0).object(pubUp, "Climb-up").check(k.p().getPlane() == 1, "back up the spiral stairs");
            k.at(2894, 3443, 1).expectVisible(rolo, true).expectVisible(chair, false).expectVisible(kepple, true).expectVisible(traumatised, false);
            talk(k, rolo).expectTranscript("npc: A crayfish a la manque eh? Let's see what it tastes like...").expectNoLine("npc: What is this?").expectStage(EATING, 2);
            k.tick(2).check(k.p().matches(PUB_DOWNSTAIRS), "moved downstairs again, at " + k.p());
            pages(k, "I think I've had enough, thanks.").expectTranscript("me: Five...four...three...two...", "npc: Blooooogh!", "me: Hahahahahaha! Sounds like...",
                    "me: I SAID...Sounds like the pie has done the trick.", "me: I should check back with Nails and let him know");
            box(k, "WARNING: The sound effects only get worse from here.");
            k.tick(2).expectStage(SEAL, CARTED).check(k.p().getPlane() == 0 && k.p().getX() == BEFORE_NAILS.getX() && k.p().getY() == BEFORE_NAILS.getY(),
                    "the scene ends before Nails Newton, at " + k.p());
            // right after the scene, before Nails is told: Rolo carted away (his chair), Kepple traumatised; the chest waits for the Nails talk
            k.at(2894, 3443, 1).expectVisible(rolo, false).expectVisible(chair, true).expectVisible(kepple, false).expectVisible(traumatised, true);
            k.object(chest, "Open"); pages(k);
            k.expectTranscript("me: I should check back with Nails and let him know").expectStage(SEAL, CARTED).expectItem(SEAL_ITEM, 0).expectVarbit(CHEST_VARBIT, 0);
            k.relog().expectStage(SEAL, CARTED);
            k.expectFails("the seal step open before Nails hears of Rolo", () -> k.expectStage(SEAL, 0));
            talk(k, nails, "What do you need me to do again?", "I'd best get on with it then.").expectTranscript("npc: Well, Rolo certainly won't be causing any more trouble",
                    "npc: Don't! Don't even talk about that. I'm still queasy", "npc: Go upstairs and get Rolo's seal for me.");
            k.expectStage(SEAL, 0).at(2906, 3411, 0).expectForm(barrel, BARREL_INERT);
            k.relog();

            // ---- the seal: Rolo gone, Kepple traumatised, the chest (with room, then a full backpack), the forged letter ---------------------
            // the fixture sends no PLAYER_INFO, so the force-chat is read from the player's mask inside the tick that sets it
            String[] heard = {null};
            k.at(2888, 3445, 0); k.settle = 0; k.object(pubUp, "Climb-up"); k.settle = 3;
            for (int i = 0; i < 4 && heard[0] == null; i++)
                k.f.worldTick(() -> { }, () -> { com.rs.game.ForceTalk t = k.p().getNextForceTalk(); if (t != null) heard[0] = t.getText(); });
            k.tick(1).check(k.p().getPlane() == 1, "the spiral stairs lead up").check("Urgh...that smell!".equals(heard[0]),
                    "the player says 'Urgh...that smell!' on reaching the upper floor, got " + heard[0]);
            k.at(2894, 3443, 1).expectVisible(rolo, false).expectVisible(chair, true).expectVisible(kepple, false).expectVisible(traumatised, true);
            Native950QuestTestFixture stranger = k.viewer("piestranger", 2894, 3444, 1);             // a player who never started: Rolo and the first Kepple
            k.expectNpcVisible(stranger, rolo, true).expectNpcVisible(stranger, chair, false).expectNpcVisible(stranger, kepple, true).expectNpcVisible(stranger, traumatised, false);
            talk(k, traumatised).expectTranscript("npc: I saw it. I saw all of it...", "me: Bye! Going away now! Have fun!");
            k.object(chest, "Open"); pages(k); box(k, "You pick the lock on the chest and take the seal from the chest.");   // the Quick guide's path: room for it
            k.expectStage(SEAL, SEAL_FOUND | CHEST_OPEN).expectVarbit(CHEST_VARBIT, 1).expectForm(chest, CHEST_OPENED).expectItem(SEAL_ITEM, 1);
            k.object(chest, "Search").expectMessage("The chest is empty.").expectItem(SEAL_ITEM, 1);
            k.object(chest, "Close").expectStage(SEAL, SEAL_FOUND).expectVarbit(CHEST_VARBIT, 0).expectForm(chest, CHEST_SHUT);
            k.take(SEAL_ITEM).stage(SEAL, 0).expectVarbit(CHEST_VARBIT, 0);                  // the full-backpack first open, on a restaged row
            k.fill(0).object(chest, "Open"); pages(k); k.expectTranscript("You pick the lock on the chest and find a seal, but you need some free space to take it.");
            k.expectStage(SEAL, SEAL_FOUND | CHEST_OPEN).expectVarbit(CHEST_VARBIT, 1).expectForm(chest, CHEST_OPENED).expectItem(SEAL_ITEM, 0);
            k.object(chest, "Search").expectMessage("You have found a replacement seal, but you need some free space to take it.").unfill();
            k.objectAs(chest, 1, CHEST_SHUT).expectRejected().expectItem(SEAL_ITEM, 0);                    // the stale shut form
            k.object(chest, "Search"); pages(k); box(k, "You take the seal from the chest."); k.expectItem(SEAL_ITEM, 1);
            k.object(chest, "Search").expectMessage("The chest is empty.").expectItem(SEAL_ITEM, 1);
            k.object(chest, "Close").expectStage(SEAL, SEAL_FOUND).expectVarbit(CHEST_VARBIT, 0).expectForm(chest, CHEST_SHUT);
            k.at(2891, 3443, 1).object(pubDown, "Climb-down").check(k.p().getPlane() == 0, "the spiral stairs lead down");
            talk(k, nails).expectTranscript("me: I have the seal for you!", "npc: Done! Now just take it to Pierre and we're home free!");
            box(k, "Nails hands you a letter with a seal, with an emblem that you instantly recognise.");
            k.expectStage(LETTER, 0).expectItem(SEAL_ITEM, 0).expectItem(FORGED_LETTER, 1).expectVarbit(CHEST_VARBIT, 0);
            k.item(FORGED_LETTER, "Read"); pages(k); box(k, "You can't open this letter to read it without breaking the seal.");
            k.take(FORGED_LETTER);
            talk(k, pierre).expectTranscript("npc: Yes? What do you want?", "npc: Look, if you don't have a message for me, then I don't have any time for you.").expectStage(LETTER, 0);
            talk(k, nails).expectTranscript("me: Could I get another copy of that letter, please?", "npc: Just keep a better hold of this one");
            box(k, "Nails hands you another copy of the letter.");
            k.expectItem(FORGED_LETTER, 1);
            talk(k, pierre).expectTranscript("me: Urgent message for you, sir.", "npc: What madness is this?", "me: Well that worked. I should go and tell Nails.");
            k.expectStage(TOLD, 0).expectItem(FORGED_LETTER, 0);
            k.relog();

            // ---- H/I: completion with a full backpack: the XP now, the spices and the pies wait with Nails --------------------------------
            k.fill(5).mark();
            talk(k, nails).expectTranscript("me: He bought it!", "npc: Good point! But for now, let's celebrate!", "npc: I have some pies for you by the way");
            k.expectStage(COMPLETE, PIES | Native950QuestRewards.DELIVERED).expectXp(Skills.COOKING, 100).expectXp(Skills.THIEVING, 150)
                    .expectItem(MEAT_PIE, 0).expectItem(REWARD_SPICES, 0);
            k.expectCompleted(qp, REWARD_LINES + "<br>Nails Newton holds the rest of your reward: make room, then talk to him.");
            k.relog().expectVar(1297, qp + 1);
            k.unfill().fill(2).mark();
            talk(k, nails, "I'd best get on with it then.").expectTranscript("npc: I have that spice-pouch you took from Pierre.", "npc: Here, you should have it.",
                    "npc: On which note, here, have these pies as a reward.", "npc: Ok, see you about.");
            k.expectItem(REWARD_SPICES, 1).expectItem(MEAT_PIE, 1).expectStage(COMPLETE, 4 | Native950QuestRewards.DELIVERED).expectXp(Skills.COOKING, 0);
            k.unfill().mark();
            talk(k, nails, "Do you know what happened to Rolo?", "I'd best get on with it then.").expectTranscript("me: Hello Nails, how are things going?",
                    "npc: On which note, here, have these pies as a reward.", "npc: Apparently they have confined him to an iron bowel.");
            k.expectItem(MEAT_PIE, 5).expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectStatus(2);
            // the pouch of expensive spices: +50 life points (5 engine units) on every bite while carried or worn, nothing without it
            int plain = Native950CookingFood.heal(Native950CookingFood.row(MEAT_PIE), k.p());
            k.check(plain > 0, "a meat pie bite heals, " + plain);
            int carried = bite(k); k.check(carried == plain + SPICE_BONUS, "a bite with the pouch carried heals " + (plain + SPICE_BONUS) + ", got " + carried);
            k.take(REWARD_SPICES).equip(REWARD_SPICES);
            int worn = bite(k); k.check(worn == plain + SPICE_BONUS, "a bite with the pouch worn heals " + (plain + SPICE_BONUS) + ", got " + worn);
            k.worn(REWARD_SPICES, "Remove").expectNotWorn(REWARD_SPICES).expectItem(REWARD_SPICES, 1);
            k.take(REWARD_SPICES).bank(REWARD_SPICES, 1);
            int without = bite(k); k.check(without == plain, "a bite with the pouch in the bank heals " + plain + ", got " + without);
            k.p().getBank().removeItem(new com.rs.game.item.Item(REWARD_SPICES, 1)); k.check(k.banked(REWARD_SPICES) == 0, "the pouch left the bank");
            k.give(REWARD_SPICES, 1).take(2331);                                            // the pouch back in the backpack; the half pies eaten away
            k.expectItem(MEAT_PIE, 5).expectItem(REWARD_SPICES, 1);
            // ---- J: post-quest - no second reward, Pierre's woe, the traumatised Kepple ---------------------------------------------------------
            k.mark();
            talk(k, nails, "I'd best get on with it then.").expectTranscript("me: Hello Nails, how are things going?").expectNoLine("have these pies").expectNoReward();
            talk(k, pierre).expectTranscript("npc: Ruined! I'm ruined!", "npc: Thank you, uneducated and filthy stranger. You may have saved my life!");
            k.take(REWARD_SPICES).bank(REWARD_SPICES, 1).mark();
            talk(k, nails, "I'd best get on with it then.").expectTranscript("me: Hello Nails, how are things going?").expectNoReward().expectOwned(REWARD_SPICES, 1);

            // ---- I: the other completion path: room for everything at once (a fresh row staged at stage 35) ---------------------------------
            for (int id : new int[]{MEAT_PIE}) k.take(id);
            k.stage(TOLD, 0).mark();
            int before = k.questPoints();
            talk(k, nails).expectTranscript("me: He bought it!").expectNoLine("I have some pies for you");
            k.expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(REWARD_SPICES, 1).expectItem(MEAT_PIE, 5)
                    .expectXp(Skills.COOKING, 100).expectXp(Skills.THIEVING, 150);
            k.expectCompleted(before, REWARD_LINES);

            // ---- K: malformed saved rows ----------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{COMPLETE, 6}, new int[]{STARTED, 3}, new int[]{7, 0}, new int[]{SEAL, CHEST_OPEN}, new int[]{SERVED, 1},
                    new int[]{EATING, 0}, new int[]{EATING, 4}, new int[]{SEAL, CARTED | SEAL_FOUND}, new int[]{41, 0}, new int[]{POTATO, COOKED}, new int[]{SHELL, 1});
            k.summary("Nails' offer, Not Right Now, requirement gate, Accept; bait barrel + ground bait, wheat, watermill stairs, hopper (veto, wrong order), controls, "
                    + "flour bin (full backpack, stale form); shell; holes' Inspect unclaimed at 0 and answered at 6; Cooking-below-10 question offered at 5, 6, 9 and 10 (answered at 5), "
                    + "not with Cooking 10 (5, 10) nor at 11; crayfish buried by walking into the flax field, the animal pen and the wheat field (nothing just "
                    + "outside the pen); Head Farmer Jones's Trade: his store's one free raw potato; Quick-guide order uninterrupted (hole without and with a "
                    + "potato, pie made, pub oven, ONE Nails talk 9 -> 11); staged detours (uncooked pie at 9, lost crust, another range, banked pie); every "
                    + "lost-item replacement from Nails (manky crayfish at 9, stinking potato at 10 without then with room, uncooked pie at 9, terrible pie at 10, "
                    + "a dozen-pie at 11 without then with room and at 13, the spiced pie at 13 without then with room); Pierre pickpocketed via the Thieving skill (full backpack: spices to the floor, no second spices while they "
                    + "lie there; lost spices re-stolen; ordinary pocket after); spiced pie; Rolo scene interrupted at the name menu + relog, fade downstairs before the "
                    + "countdown, relog downstairs + resumed from Rolo; chair and traumatised Kepple right after the scene, chest refused until Nails is told; Kepple both "
                    + "forms and Rolo/chair per viewer stage (a stage-0 stranger still sees Rolo); upstairs force-chat; chest (room first, then full backpack, stale "
                    + "form, close); forged letter lost and replaced; completion owed-then-claimed in two parts and all-at-once; the pouch's +50 LP per bite carried "
                    + "and worn, none banked; " + qp + " -> " + (qp + 1) + " QP; 11 malformed rows");
        });
    }
}
