package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QTheBloodPact.*;

/**
 * The Blood Pact start to finish through {@link Native950QuestAcceptanceKit}: every Quick-guide step as an encrypted client
 * input in wiki order (Xenia's offer, the catacombs and the entrance scene, Xenia below ground, Kayle's arrow and the bronze
 * dagger, Kayle defeated through native combat and killed, his chargebow, the tomb door, Caitlin defeated across the chasm
 * with the chargebow, the winch and the spear walls, Caitlin spared, her staff, the west stairs with and without a magic
 * weapon, Reese's challenge, Reese defeated with the staff and killed, Ilona untied, the finale with the missing weapons and
 * the lamp), varbit 10826 on the wire after each, relogs, refusals, the full-backpack reward, the lamp, post-quest Xenia and
 * Wizard Ilona, the inscription shortcut, and malformed rows. The cultists are defeated, never killed by a hit: the fights
 * run the kit's combat loop until the module's tick kneels the cultist ({@link #fight}).
 */
public final class Native950QTheBloodPactAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>100 Attack, Strength, Defence, Ranged and Magic XP lamp<br>Reese's main-hand and off-hand sword<br>"
            + "Kayle's chargebow (requires no arrows)<br>Caitlin's staff (requires no air runes)<br>Access to the Lumbridge Catacombs dungeon";
    static final WorldTile ENTRANCE_SIDE = new WorldTile(3246, 3198, 0);

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "The Blood Pact", KEY, new WorldTile(XENIA_TILE.getX() + 1, XENIA_TILE.getY(), 0), k -> {
            Native950QTheBloodPact m = Native950QTheBloodPact.module();
            k.check(m != null, "The Blood Pact is the registered module for key 170");

            // ---- A/B: the post-quest Xenia, rescued Ilona, Wizard Ilona and tied Ilona placed once; Xenia 11476 stands in the Lumbridge table
            k.populate(r -> Native950QuestSpawns.ensure(m, r), 4, XENIA_TILE, WIZARD_ILONA_TILE, ILONA_TIED_TILE);
            k.liveWorld(XENIA_TILE, ARRIVAL);
            k.expectPlacedOnce(XENIA_GRAVE, XENIA_TILE).expectPlacedOnce(XENIA_POST, XENIA_TILE).expectPlacedOnce(ILONA, ILONA_TILE)
                    .expectPlacedOnce(ILONA_TIED, ILONA_TIED_TILE);
            NPC xenia = k.npc(XENIA_GRAVE, XENIA_TILE), xeniaPost = k.npc(XENIA_POST, XENIA_TILE), ilona = k.npc(ILONA, ILONA_TILE),
                    tied = k.npc(ILONA_TIED, ILONA_TIED_TILE);
            WorldObject entrance = k.object(ENTRANCE, ENTRANCE_TILE.getX(), ENTRANCE_TILE.getY(), 0), exit = k.object(EXIT, 3877, 5525, 1),
                    inscription = k.object(INSCRIPTION_MULTI, 3874, 5527, 1), winch = k.object(WINCH, 3871, 5534, 1),
                    westDown = k.object(WEST_STAIRS_DOWN, 3858, 5533, 1), tombStairs = k.object(TOMB_STAIRS, 3865, 5524, 0);
            int qp = k.questPoints();

            // ---- C: nothing before the start ------------------------------------------------------------------------------
            k.expectVisible(xenia, true).expectVisible(xeniaPost, false).expectVisible(ilona, false);
            k.mark().at(ENTRANCE_SIDE).object(entrance, "Enter").expectLine("Hey! I want to talk to you!").expectStage(0).expectNoReward();
            k.check(k.p().getPlane() == 0, "the catacombs stay shut before the quest");
            k.dialogue();

            // ---- D: Xenia's offer: questions, decline, the requirement gate, a walked-away answer, Accept ---------------------
            k.talk(xenia).expectLine("I'm glad you've come by. I need some help.").expectMenu("What help do you need?", "Who are you?", "How did you know who I am?");
            k.dialogue("Who are you?").expectLine("I helped found the Champions' Guild").expectMenu("What help do you need?", "Who are you?", "How did you know who I am?");
            k.dialogue("How did you know who I am?").expectLine("Oh, I have my ways.");
            k.dialogue("What help do you need?").expectLine("it's not a tea party.").expectMenu("I'll help you.", "I need to know more before I help you.", "Who are you?", "How did you know who I am?");
            k.dialogue("I need to know more before I help you.", "Who did they kidnap?").expectLine("A young woman named Ilona.");
            k.dialogue("Is there a reward if I help you?").expectLine("you'll be able to keep them if we succeed.");
            k.dialogue("Enough questions.").expectLine("So, will you help me, adventurer?").expectMenu("I'll help you.", "I need to know more before I help you.", "Who are you?", "How did you know who I am?");
            k.dialogue("I'll help you.").expectMenu("Accept Quest", "Not Right Now");
            k.dialogue("Not Right Now").expectStage(0).expectStatus(0).expectNoDialogue();
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); int[] fake = {Skills.COOKING, 99}; def.skills.add(fake);
            try { k.talk(xenia, "What help do you need?", "I'll help you.", "Accept Quest").expectRequirementRefusal(); } finally { def.skills.remove(fake); }
            k.talk(xenia, "What help do you need?", "I'll help you.").expectMenu("Accept Quest", "Not Right Now");
            k.walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 10 before Accept", () -> k.expectStage(STARTED));
            k.talk(xenia, "What help do you need?", "I'll help you.", "Accept Quest").expectLine("I knew you would!")
                    .expectLine("You head down the stairs, and I'll follow.").expectStage(STARTED).expectStatus(1).expectVarbit(VARBIT, STARTED);
            k.replay().expectRejected().expectStage(STARTED);
            k.relog();
            k.talk(xenia).expectLine("When you're ready, head down into the catacombs and I'll follow.");

            // ---- 1. the catacombs: the entrance scene; Xenia follows below ----------------------------------------------------
            k.expectFails("stage 12 before the catacombs", () -> k.expectStage(ENTERED));
            k.at(ENTRANCE_SIDE).object(entrance, "Enter");
            settle(k);
            k.check(k.p().matches(ARRIVAL), "down in the catacombs, at " + k.p());
            for (int i = 0; i < 10 && !k.conversing(); i++) k.tick(1);
            drive(k).expectLine("We made a blood pact, Kayle!").expectLine("Kayle, you stay here. Guard the door.")
                    .expectLine("Looks like there's a guard in the room ahead.").expectStage(ENTERED).expectVarbit(VARBIT, ENTERED);
            k.tick(2);
            NPC below = actor(k, m, Native950QTheBloodPactWorld.XENIA_TAG);
            k.check(below != null && below.getId() == XENIA_BELOW && below.withinDistance(k.p(), 3), "Xenia follows the player below ground");
            k.expectVisible(xenia, false);
            k.talk(below).expectLine("There's a guard in the room ahead.").expectMenu("What's the plan of attack?", "What's a blood pact?", "Let's get on with this.");
            k.dialogue("What's the plan of attack?").expectLine("get close to them and attack with melee.");
            k.dialogue("Let's get on with this.").expectNoDialogue();
            k.relog(); k.expectStage(ENTERED); k.tick(3);
            k.check(actor(k, m, Native950QTheBloodPactWorld.XENIA_TAG) != null, "Xenia rejoins after a relog");

            // ---- 2. proceed north: Kayle's arrow; the bronze dagger -----------------------------------------------------------
            k.expectFails("stage 14 before the hall", () -> k.expectStage(STRUCK));
            k.walkTo(3877, 5531);
            for (int i = 0; i < 10 && !k.conversing(); i++) k.tick(1);
            drive(k).expectLine("he fires an arrow").expectLine("Equip this bronze dagger, then talk to me again.");
            k.expectStage(STRUCK).expectVarbit(VARBIT, STRUCK).expectItem(BRONZE_DAGGER, 1);
            k.item(BRONZE_DAGGER, "Wield").expectWorn(BRONZE_DAGGER);
            below = actor(k, m, Native950QTheBloodPactWorld.XENIA_TAG);
            k.p().setHitpoints(k.p().getMaxHitpoints() / 2);
            k.talk(below).expectLine("I'll follow you, but I'll stay out of combat.").expectLine("You're badly wounded! Eat some food, quickly...");
            drive(k).expectLine("Xenia gives you 4 pieces of cooked meat.").expectItem(COOKED_MEAT, 4);
            k.dialogue("Tell me more about melee combat.").expectLine("you can use your fists.");
            k.dialogue("I can handle this.").expectNoDialogue();
            k.p().setHitpoints(k.p().getMaxHitpoints());

            // ---- 3. Kayle defeated, then killed; his chargebow ------------------------------------------------------------------
            k.tick(2);
            NPC kayle = actor(k, m, Native950QTheBloodPactWorld.KAYLE_TAG);
            k.check(kayle != null && kayle.getId() == KAYLE, "Kayle fights in his hall");
            k.giveSkills(Skills.ATTACK, 30, Skills.STRENGTH, 30, Skills.DEFENCE, 30, Skills.RANGE, 30, Skills.MAGIC, 30, Skills.HITPOINTS, 30);
            k.expectFails("stage 16 before the fight", () -> k.expectStage(KAYLE_BEATEN));
            fight(k, m, kayle, KAYLE_BEATEN);
            k.expectStage(KAYLE_BEATEN).expectVarbit(VARBIT, KAYLE_BEATEN);
            NPC kneel = actor(k, m, Native950QTheBloodPactWorld.KAYLE_TAG);
            k.check(kneel != null && kneel.getId() == KAYLE_DOWN, "Kayle kneels (9629) at one life point");
            WorldObject hallDoor = door(k, TOMB_DOOR_HALL, TOMB_DOOR_HALL_TILE);
            openFrom(k, hallDoor, HALL_SIDE).expectMessage("You must deal with the ranger before you advance further into the catacombs.");
            k.check(k.p().matches(HALL_SIDE), "the tomb door stays shut before Kayle's fate");
            k.talk(kneel).expectLine("Are - are you going to kill me?");
            k.dialogue("I have some questions.", "Who are the others?").expectLine("Reese is the leader.");
            k.dialogue("What were you planning to do down here?").expectLine("power over life and death.");
            k.dialogue("And you just went along with this?").expectLine("he could curse me.");
            k.dialogue("Enough questions.").expectLine("Are - are you going to kill me now?");
            k.expectFails("stage 20 before Kayle's fate", () -> k.expectStage(KAYLE_DONE));
            drive(k, "Yes. Now die!").expectLine("Kayle dies, leaving his chargebow on the floor.").expectLine("It's a pity you had to kill that man")
                    .expectLine("You should use a ranged weapon to defeat magic-users.");
            k.expectStage(KAYLE_DONE, 0).expectVarbit(VARBIT, KAYLE_DONE);
            k.relog(); k.expectStage(KAYLE_DONE, 0); k.tick(2);
            k.check(actor(k, m, Native950QTheBloodPactWorld.KAYLE_TAG) == null, "Kayle is gone");
            below = actor(k, m, Native950QTheBloodPactWorld.XENIA_TAG);
            k.talk(below).expectLine("You'll need to pick up the bow and equip it before you can attack the second cultist.");
            k.dialogue("I can handle this.");
            k.pickup(CHARGEBOW).expectItem(CHARGEBOW, 1);
            k.talk(below).expectLine("You'll need to equip the bow before you can attack the second cultist.");
            k.dialogue("Tell me more about ranged combat.").expectLine("low power magical arrows.");
            k.dialogue("I can handle this.");
            k.item(CHARGEBOW, "Wield").expectWorn(CHARGEBOW);

            // ---- 4. the tomb door; Caitlin across the chasm; the winch --------------------------------------------------------
            openFrom(k, hallDoor, HALL_SIDE); settle(k);
            k.check(k.p().matches(GALLERY_SIDE), "the tomb door lets the player into the middle gallery, at " + k.p());
            k.tick(2);
            NPC caitlin = actor(k, m, Native950QTheBloodPactWorld.CAITLIN_TAG);
            k.check(caitlin != null && caitlin.getId() == CAITLIN, "Caitlin attacks from the west gallery");
            k.check(Native950QTheBloodPactWorld.spearWall(SPEAR_WALL_TILES[0]) != null && Native950QTheBloodPactWorld.spearWall(SPEAR_WALL_TILES[1]) != null,
                    "the spear walls close the galleries' south ends");
            k.walkTo(3870, 5534);
            k.object(winch, "Operate").expectMessage("You can't operate the winch while you are under attack.").expectStage(KAYLE_DONE);
            k.walkTo(3870, 5538);                                                                     // the doorway: 8 tiles, beyond the chargebow's reach
            fight(k, m, caitlin, CAITLIN_BEATEN);
            k.check(k.p().getX() >= 3868 && k.p().getX() <= 3871 && k.p().getX() - 3862 <= 7, "the Attack walked the player into range in the middle gallery, across the chasm, at " + k.p());
            for (int i = 0; i < 10 && !k.conversing(); i++) k.tick(1);
            drive(k).expectLine("There should be a winch nearby.");
            k.expectStage(CAITLIN_BEATEN).expectVarbit(VARBIT, CAITLIN_BEATEN);
            k.relog(); k.expectStage(CAITLIN_BEATEN); k.tick(2);
            k.object(winch, "Operate").expectStage(GATES_OPEN).expectVarbit(VARBIT, GATES_OPEN);
            k.check(Native950QTheBloodPactWorld.spearWall(SPEAR_WALL_TILES[0]) == null && Native950QTheBloodPactWorld.spearWall(SPEAR_WALL_TILES[1]) == null,
                    "the winch lowers both spear walls");

            // ---- 5. round the corridor to Caitlin; spared; her staff --------------------------------------------------------------
            k.walkTo(3870, 5530); k.walkTo(3862, 5530); k.walkTo(3862, 5538);
            NPC caitlinDown = actor(k, m, Native950QTheBloodPactWorld.CAITLIN_TAG);
            k.check(caitlinDown != null && caitlinDown.getId() == CAITLIN_DOWN, "Caitlin kneels (9627)");
            k.talk(caitlinDown).expectLine("What are you waiting for? Finish me!");
            k.dialogue("I have some questions.", "Who are the others?").expectLine("I heard you killed him and I can't say I mind.");
            k.dialogue("Enough questions.").expectLine("All right. Now finish me!");
            drive(k, "I'm not killing you. Just give me your stuff and get out of here.").expectLine("Caitlin stands up and leaves the catacombs")
                    .expectLine("I'm glad you didn't have to kill her.").expectLine("I think the third cultist was a swordsman.");
            k.expectStage(CAITLIN_DONE, CAITLIN_SPARED).expectVarbit(VARBIT, CAITLIN_DONE);
            k.relog(); k.expectStage(CAITLIN_DONE, CAITLIN_SPARED); k.tick(2);

            // ---- 6. the west stairs: Xenia's warning without a magic weapon; the staff; down ----------------------------------------
            k.walkTo(3860, 5532);
            k.object(westDown, "Climb down").expectLine("The last cultist is a melee fighter");
            k.dialogue("Stay where you are.").expectNoDialogue();
            k.check(k.p().getPlane() == 1, "the player stayed upstairs");
            k.walkTo(3862, 5538);
            k.pickup(STAFF).expectItem(STAFF, 1);
            below = actor(k, m, Native950QTheBloodPactWorld.XENIA_TAG);
            k.talk(below).expectLine("To cast combat spells, you need a magic weapon").expectLine("You should wield the cultist's staff.");
            k.dialogue("Who was Dragith Nurn?").expectLine("I discovered his secret...");
            k.dialogue("I can handle this.");
            k.item(STAFF, "Wield").expectWorn(STAFF);
            k.expectFails("stage 34 before the stairs", () -> k.expectStage(REESE_FIGHT));
            k.walkTo(3860, 5532);
            k.object(westDown, "Climb down"); settle(k);
            k.check(k.p().getPlane() == 0, "down the west stairs, at " + k.p());

            // ---- 7. Reese: the challenge, the fight, his death ----------------------------------------------------------------------
            for (int i = 0; i < 10 && !k.conversing(); i++) k.tick(1);
            drive(k).expectLine("The potion is complete.").expectMenu("My name's " + k.p().getDisplayName() + ". I'm an adventurer.",
                    "I'm " + k.p().getDisplayName() + ". Don't worry, Ilona, I'm here to rescue you.",
                    "I'm the one who defeated your lackeys. Think you can do better?", "I'm your worst nightmare, Zamorakian scum!");
            drive(k, "I'm the one who defeated your lackeys. Think you can do better?").expectLine("he will smile on me when I offer him your blood!");
            k.expectStage(REESE_FIGHT, CAITLIN_SPARED).expectVarbit(VARBIT, REESE_FIGHT);
            k.npc(tied, "Untie").expectMessage("You'll need to deal with Reese first.").expectStage(REESE_FIGHT);
            k.tick(2);
            NPC reese = actor(k, m, Native950QTheBloodPactWorld.REESE_TAG);
            k.check(reese != null && reese.getId() == REESE, "Reese fights in his chamber");
            fight(k, m, reese, REESE_BEATEN);
            k.expectStage(REESE_BEATEN).expectVarbit(VARBIT, REESE_BEATEN);
            NPC reeseDown = actor(k, m, Native950QTheBloodPactWorld.REESE_TAG);
            k.check(reeseDown != null && reeseDown.getId() == REESE_DOWN, "Reese kneels (9625)");
            k.talk(reeseDown).expectLine("You've beaten me, adventurer.");
            drive(k, "Time for you to die!").expectLine("Reese dies. The fake tomb of Dragith Nurn breaks").expectLine("Help! Untie me so we can get out of here!");
            k.expectStage(REESE_DEAD, CAITLIN_SPARED).expectVarbit(VARBIT, REESE_DEAD);
            k.walkTo(3865, 5525);
            k.object(tombStairs, "Climb down").expectMessage("You should take the prisoner to the surface and speak to Xenia before you venture deeper into the dungeon.");
            k.relog(); k.expectStage(REESE_DEAD, CAITLIN_SPARED);

            // ---- 8. Ilona untied; the finale at the surface (the swords Xenia retrieves; the lamp needs room) ---------------------
            k.expectFails("stage 55 before Ilona", () -> k.expectStage(RESCUED));
            k.npc(tied, "Untie").expectMenu("Yes, rescue Ilona.", "No.");
            k.dialogue("No.").expectStage(REESE_DEAD);
            k.npc(tied, "Untie"); k.dialogue("Yes, rescue Ilona.");
            settle(k);
            k.expectStage(RESCUED, CAITLIN_SPARED).expectVarbit(VARBIT, RESCUED);
            k.check(Native950QTheBloodPactWorld.surface(k.p()), "back at the graveyard with Ilona, at " + k.p());
            for (int i = 0; i < 10 && !k.conversing(); i++) k.tick(1);
            k.fill(0);
            drive(k).expectLine("Thank the gods. We're out.").expectLine("I took the liberty of retrieving the weapons you missed.")
                    .expectLine("You don't have room in your inventory to receive 2 of your rewards.");
            k.expectMenu("I'm ready for my reward.", "What should I do now?", "You weren't really wounded, were you?", "What will happen in the catacombs now?");
            k.dialogue("What should I do now?").expectLine("swarming with undead creatures.");
            k.mark();
            k.dialogue("I'm ready for my reward.").expectLine("I want to give you an experience lamp. Speak to me again when you have space to take it.");
            k.expectStage(RESCUED).expectNoReward();
            k.unfill();
            k.expectVisible(xenia, true).expectVisible(ilona, true);
            k.talk(ilona).expectLine("You saved my life, whoever you are.");
            drive(k).expectMenu("I'm ready for my reward.", "What should I do now?", "You weren't really wounded, were you?", "What will happen in the catacombs now?");
            k.check(k.p().getInventory().containsItem(SWORD, 1) && k.p().getInventory().containsItem(OFFHAND, 1), "Xenia handed over Reese's two swords");
            k.dialogue("You weren't really wounded, were you?", "So how did I do?").expectLine("You're a hero.");
            k.mark();
            k.dialogue("Back to my other questions...", "I'm ready for my reward.").expectLine("Farewell, adventurer.");
            drive(k);
            k.expectCompleted(qp, REWARD_LINES);
            k.expectStage(COMPLETE, CAITLIN_SPARED | Native950QuestRewards.DELIVERED).expectVarbit(VARBIT, COMPLETE).expectItem(LAMP, 1);
            k.relog().expectVar(1297, qp + def.points);

            // ---- I: the lamp ---------------------------------------------------------------------------------------------------------
            k.mark();
            k.item(LAMP, "Rub").expectMenu("Gain <col=ff0000>100</col> Attack, Defence, Strength, Ranged and Magic XP.", "Cancel.");
            k.dialogue("Cancel.").expectItem(LAMP, 1);
            k.item(LAMP, "Rub"); drive(k, "Gain <col=ff0000>100</col> Attack, Defence, Strength, Ranged and Magic XP.");
            k.expectItem(LAMP, 0).expectXp(Skills.ATTACK, 100).expectXp(Skills.DEFENCE, 100).expectXp(Skills.STRENGTH, 100).expectXp(Skills.RANGE, 100).expectXp(Skills.MAGIC, 100)
                    .expectStage(COMPLETE, CAITLIN_SPARED | LAMP_RUBBED | Native950QuestRewards.DELIVERED);

            // ---- J: post-quest Xenia (no second lamp; the lost swords), Wizard Ilona, the inscription shortcut ---------------------------
            k.expectVisible(xenia, false).expectVisible(xeniaPost, true).expectVisible(ilona, false);
            k.take(SWORD);
            k.mark();
            k.talk(xeniaPost).expectLine("Hello again, adventurer.").expectMenu("I've got a question about my adventure in the catacombs...", "I've lost some of the cultists' weapons.", "I think I'll go now.");
            drive(k, "I've lost some of the cultists' weapons.").expectLine("one of my contacts in the Champions' Guild found them");
            k.expectItem(SWORD, 1).expectItem(LAMP, 0);
            k.talk(xeniaPost).expectMenu("I've got a question about my adventure in the catacombs...", "I think I'll go now.");
            k.dialogue("I think I'll go now.").expectLine("Farewell, adventurer.");
            NPC wizard = k.npc(WIZARD_ILONA, WIZARD_ILONA_TILE);
            k.at(WIZARD_ILONA_TILE.getX() + 1, WIZARD_ILONA_TILE.getY(), 1).expectVisible(wizard, true);
            k.talk(wizard).expectLine("Adventurer! It's good to see you again!");
            k.dialogue("Ilona! How are you doing?").expectLine("I'm studying elemental battle spells.");
            k.at(3875, 5527, 1).object(inscription, "Climb down"); settle(k);
            k.check(k.p().getPlane() == 0, "the inscription is a staircase after the quest, at " + k.p());
            k.at(3876, 5526, 1).object(exit, "Exit"); settle(k);
            k.check(k.p().matches(SURFACE), "the catacombs' exit leads to the graveyard, at " + k.p());

            // ---- K: malformed rows -----------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{STRUCK, KAYLE_SPARED}, new int[]{KAYLE_DONE, CAITLIN_SPARED}, new int[]{11, 0}, new int[]{COMPLETE + 1, 0},
                    new int[]{RESCUED, LAMP_RUBBED});

            k.summary("every Quick-guide step of The Blood Pact through real inputs: Xenia's offer and questions, the entrance scene, Xenia following below,"
                    + " Kayle's arrow and the bronze dagger, Kayle defeated and killed, the chargebow, the tomb door, Caitlin defeated across the chasm, the winch,"
                    + " Caitlin spared, the staff, the west stairs, Reese challenged, defeated and killed, Ilona untied, the finale's swords and the full-backpack"
                    + " lamp, the lamp's 500 XP, post-quest Xenia and Wizard Ilona, the inscription shortcut, relogs, refusals and malformed rows");
        });
    }

    // ================================================================================================ helpers
    static NPC actor(Native950QuestAcceptanceKit k, Native950QTheBloodPact m, int tag) { return Native950QTheBloodPactWorld.actor(m, k.p(), tag); }

    /** The tomb door this module places on {@code tile} (type 10). */
    static WorldObject door(Native950QuestAcceptanceKit k, int id, WorldTile tile) {
        WorldObject o = World.getObjectWithSlot(tile, com.rs.game.Region.OBJECT_SLOTS[10]);
        k.check(o != null && o.getId() == id, "tomb door " + id + " stands on " + tile);
        return o;
    }

    /** A door opened from {@code side}: a real walk there, then the encrypted option from that tile. */
    static Native950QuestAcceptanceKit openFrom(Native950QuestAcceptanceKit k, WorldObject door, WorldTile side) {
        k.at(side).walkTo(side.getX(), side.getY());
        step(k);
        k.f.objectClick(door, 1, door.getId());
        k.check(k.decoded() instanceof com.rs.network.protocol.modern950.Native950Actions.ObjectAction, "the door click decodes");
        return k.tick(3);
    }

    /**
     * Attack (option 2, a real NPC click from where the player stands: the router walks into weapon range) and the kit's
     * combat loop (the player healed every tick) until the module's tick has defeated the cultist ({@code stage}).
     */
    static void fight(Native950QuestAcceptanceKit k, Native950QTheBloodPact m, NPC n, int stage) {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        k.check(combat.supports(n), "the cultist " + n.getId() + " is registered with the native combat owner");
        combat.attach(k.p());
        k.f.sync();
        step(k);
        k.f.npcClick(n, 2);
        k.check(k.decoded() instanceof com.rs.network.protocol.modern950.Native950Actions.NpcAction
                && ((com.rs.network.protocol.modern950.Native950Actions.NpcAction) k.decoded()).option() == 2, "Attack decodes on the cultist");
        for (int i = 0; i < 900 && k.stage() < stage; i++) {
            k.p().setHitpoints(k.p().getMaxHitpoints());
            List<NPC> roster = worldNpcs();
            k.f.worldTick(combat::beforeMovement, () -> { for (NPC r : roster) r.processNative950Movement(); combat.afterMovement(); });
            for (NPC r : roster) r.resetMasks();
        }
        k.check(k.stage() == stage, "the fight with " + n.getId() + " ended in its defeat (stage " + k.stage() + ", life points " + n.getHitpoints() + ", player at " + k.p() + ", npc at " + n + ", target " + combat.engagedTarget(k.p()) + ")");
        k.check(World.getNPCs().contains(n) == false || n.hasFinished(), "the fighter left for its kneeling form");
    }
    @SuppressWarnings("unchecked")
    private static List<NPC> worldNpcs() {
        try { Field roster = Native950World.class.getDeclaredField("npcs"); roster.setAccessible(true); return new ArrayList<>((List<NPC>) roster.get(Native950World.getInstance())); }
        catch (ReflectiveOperationException e) { throw new AssertionError("Native950World.npcs: " + e, e); }
    }

    /** The kit's dialogue() plus the item box (1189, Continue 1189:20) it stops at. */
    static Native950QuestAcceptanceKit drive(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 300 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1189) { k.respond(1189, 20, -1); continue; }
            if (face == 1188) { if (used == choices.length) break; k.choose(choices[used++]); continue; }
            k.cont();
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used);
    }

    /** Ticks until a move (stairs, ladder, door, teleport) has landed and no lock remains, at most ~8 s. */
    static Native950QuestAcceptanceKit settle(Native950QuestAcceptanceKit k) {
        k.tick(3);
        for (int i = 0, quiet = 0; i < 80 && quiet < 2; i++) {
            boolean busy = k.p().isLocked() || k.p().hasWalkSteps() || k.p().getNextWorldTile() != null;
            quiet = busy ? 0 : quiet + 1;
            if (k.p().isLocked()) try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            k.tick(1);
        }
        return k;
    }

    /** The kit's private step(): starts a step so "since the step" expectations see only this input's output. */
    static void step(Native950QuestAcceptanceKit k) {
        try { java.lang.reflect.Method mm = Native950QuestAcceptanceKit.class.getDeclaredMethod("step"); mm.setAccessible(true); mm.invoke(k); }
        catch (ReflectiveOperationException e) { throw new AssertionError("kit step(): " + e, e); }
    }

    static BooleanSupplier never() { return () -> false; }
}
