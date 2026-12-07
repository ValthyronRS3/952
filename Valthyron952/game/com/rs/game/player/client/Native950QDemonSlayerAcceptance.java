package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.List;

import static com.rs.game.player.client.Native950QDemonSlayer.*;

/**
 * Demon Slayer (key 2) start to finish through {@link Native950QuestAcceptanceKit}, every step a real encrypted input in the
 * wiki Quick guide's order: Gideon Bede's offer (Not Right Now, the requirement gate, Accept), the church trapdoor into the
 * private Silverlight Crypt, the spirits, the Trial of the Mind (a wrong answer, then the right five), the Trial of Faith
 * (a fall off the invisible path, then all seventeen steps), the Trial of the Body (ten skeletons in waves of 2/3/5 through
 * native combat), the barrier, the altar (full backpack refused, then Silverlight), the ladder, Gideon's scroll, the temple
 * trapdoor into the private Zamorakian Crypt (a lost Silverlight handed back), nine cultists behind three barriers, Denath's
 * summoning, the escape barrier, Delrith (refused unarmed, one blast taken inside Gideon's dome, the rest outside it), the
 * collapse back to the church, the reward held for five free spaces, completion, the lamp, post-quest lines, malformed rows.
 */
public final class Native950QDemonSlayerAcceptance {
    static final String REWARD_LINES = "3 Quest Points<br>The holy sword, Silverlight<br>3 Combat XP lamps (100 XP each)<br>Avernic wand and book";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Demon Slayer", KEY, new WorldTile(3250, 3480, 0), k -> {
            Native950QDemonSlayer q = (Native950QDemonSlayer) Native950QuestRegistry.implementation(KEY);
            // ---- A: pins ran in main(); B: nothing is authored in the open world, Gideon already stands in the church ------------
            k.populate(r -> q.populateRegion(r) + Native950QuestSpawns.ensure(q, r), 0, GIDEON_TILE, TEMPLE_TRAPDOOR_TILE);
            k.liveWorld(GIDEON_TILE, TEMPLE_TRAPDOOR_TILE);
            k.expectPlacedOnce(GIDEON, GIDEON_TILE);
            NPC gideon = k.npc(GIDEON, GIDEON_TILE);
            WorldObject trapdoor = k.object(CHURCH_TRAPDOOR, 3250, 3476, 0), templeTrapdoor = k.object(TEMPLE_TRAPDOOR, 3254, 3386, 0),
                    scroll = k.object(SCROLL_MULTI, 3250, 3483, 0);
            int qp = k.questPoints();

            // ---- C: nothing before the start -------------------------------------------------------------------------------
            k.mark().object(trapdoor, "Climb down").expectTranscript("me: I shouldn't go about breaking into church basements uninvited.").dialogue()
                    .expectStage(0).check(Native950Instances.of(k.p()) == null, "no crypt before the quest").expectNoReward();
            k.object(templeTrapdoor, "Climb down").expectLine("I shouldn't go about breaking into church basements uninvited.").dialogue().expectStage(0);
            k.expectForm(scroll, -1).objectAs(scroll, 1, SCROLL).expectRejected().expectStage(0);    // G: a forged Read of the scroll no client draws yet
            k.at(3250, 3481, 0).expectVisible(gideon, true);

            // ---- D: Not Right Now, the shared requirement gate, a walked-away answer, Accept ---------------------------------------
            k.talk(gideon).expectTranscript("npc: In the name of Saradomin, I beseech you - assist me!").expectMenu("Accept Quest", "Not Right Now")
                    .choose("Not Right Now").dialogue().expectLine("Alas, then all is lost, and Varrock shall burn...").expectNoDialogue().expectStage(0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); def.skills.add(new int[]{Skills.ATTACK, 99});
            try { k.talk(gideon, "Accept Quest").expectRequirementRefusal(); } finally { def.skills.clear(); }
            k.expectStage(0);
            k.talk(gideon).walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            k.at(3250, 3481, 0).talk(gideon, "Accept Quest").expectTranscript("npc: You'll help?", "npc: I am pursuing Denath",
                    "npc: Climb down the trapdoor to the south").expectStage(STARTED).expectStatus(1)
                    .expectMenu("Who are you?", "Tell me about Denath.", "Tell me about Delrith.", "Tell me about Silverlight.", "Goodbye.");
            k.replay().expectRejected().expectStage(STARTED);
            k.dialogue("Tell me about Silverlight.").expectLine("Why have you not already retrieved Silverlight?")
                    .expectMenu("Who are you?", "Tell me about Denath.", "Tell me about Delrith.", "Tell me about Silverlight.", "Goodbye.")
                    .dialogue("Goodbye.").expectNoDialogue();
            k.relog();

            // ---- E1: the trapdoor, the spirits ---------------------------------------------------------------------------------
            k.object(trapdoor, "Climb down");
            Native950Instances.Instance crypt = Native950Instances.of(k.p());
            k.check(crypt != null && crypt.containsTile(k.p()), "the trapdoor enters a private copy of the Silverlight Crypt, at " + k.p());
            k.check(crypt.tileOf(Native950QDemonSlayerSilverlight.ENTRY).matches(k.p()), "arrived beside the crypt ladder");
            NPC body = k.npc(SPIRIT_BODY, in(crypt, 2591, 5966)), mind = k.npc(SPIRIT_MIND, in(crypt, 2593, 5966)), faith = k.npc(SPIRIT_FAITH, in(crypt, 2592, 5967));
            k.talk(body).expectTranscript("npc: Welcome.", "npc: Welcome.", "npc: Welcome.")
                    .expectMenu("I come seeking Silverlight.", "Who are you?", "Aah! That's creepy!", "Goodbye.")
                    .dialogue("Who are you?").expectLine("We protect the holy sword.").expectMenu("I come seeking Silverlight.", "Who are you?", "Aah! That's creepy!", "Goodbye.");
            k.expectFails("stage 2 before the spirits are asked", () -> k.expectStage(SPIRITS));
            k.dialogue("I come seeking Silverlight.").expectTranscript("npc: If you wish to wield Silverlight, you must pass the three trials.",
                    "npc: The Trial of the Body, in the west.", "npc: Seek us there when you are ready.").expectNoDialogue().expectStage(SPIRITS, 0);
            k.replay().expectRejected().expectStage(SPIRITS, 0);                   // G: the consumed answer cannot be replayed
            k.check(!World.containsNPC(body) && !World.containsNPC(mind) && !World.containsNPC(faith), "the spirits teleported away to their chambers");
            relogOutside(k).expectStage(SPIRITS, 0);

            // ---- E2: the Trial of the Mind (a wrong answer ends it; then the quick guide's answers) ----------------------------------
            k.object(trapdoor, "Climb down");
            crypt = Native950Instances.of(k.p());
            mind = k.npc(SPIRIT_MIND, in(crypt, 2610, 5983));
            // round 2: EVERY wrong answer of the transcript's tree, at every one of the five questions, ends the trial with the
            // spirit's own line and changes nothing (MIND clear, the spirit still in its chamber)
            for (String[] wrong : MIND_WRONG) {
                k.mark().talk(mind, (Object[]) java.util.Arrays.copyOf(wrong, wrong.length - 1)).expectNoDialogue();
                lastLine(k, "npc: " + wrong[wrong.length - 1]).expectNoLine("Your mind is focused").expectStage(SPIRITS, 0);
                k.check(World.containsNPC(mind) && mind.matches(in(crypt, 2610, 5983)), "after '" + wrong[wrong.length - 2] + "' the Spirit of the Mind stays in its chamber");
            }
            k.mark().talk(mind, "No").expectNoDialogue().expectStage(SPIRITS, 0);
            k.talk(mind, "Yes", "I seek Silverlight.", "A sword that slays demons.", "A powerful demon threatens Varrock.", "Delrith.", "Gideon Bede.")
                    .expectTranscript("npc: Your mind is focused.", "npc: You have completed the trial.").expectNoDialogue().expectStage(SPIRITS, MIND);
            k.check(!World.containsNPC(mind), "the Spirit of the Mind teleported to Silverlight's chamber");
            mind = k.npc(SPIRIT_MIND, in(crypt, 2596, 5983));
            k.talk(mind).expectLine("You have completed my trial.<br>Visit the other spirits, and complete theirs.").expectStage(SPIRITS, MIND);

            // ---- E3: the Trial of Faith (the step, a fall, then the invisible path) ------------------------------------------------
            faith = k.npc(SPIRIT_FAITH, in(crypt, 2593, 5993));
            k.talk(faith, "Yes").expectTranscript("npc: The Trial of Faith is simple.", "me: How can I do that?", "npc: I will tell you the path you must walk.");
            k.talk(faith).expectLine("Step out into the chasm from the step behind me.");
            walk(k, crypt, 2592, 5994).expectMessage(Native950QDemonSlayerSilverlight.CALM).expectMessage("Spirit of the Faith: Step into the chasm.");
            walk(k, crypt, 2592, 5995).expectMessage("You feel your feet pass through thin air...").expectMessage("Spirit of the Faith: Step north.");
            walk(k, crypt, 2592, 5996); walk(k, crypt, 2592, 5997).expectMessage("Spirit of the Faith: Step east.");
            walk(k, crypt, 2591, 5997).tick(2);                                   // a step west, off the invisible path
            k.check(in(crypt, 2592, 5993).matches(k.p()), "the fall put the player back on the southern side, at " + k.p())
                    .expectMessage(Native950QDemonSlayerSilverlight.CALM_FADES).expectStage(SPIRITS, MIND);
            for (int i = 0; i < Native950QDemonSlayerSilverlight.PATH.length; i++) {
                int[] step = Native950QDemonSlayerSilverlight.PATH[i];
                walk(k, crypt, step[0], step[1]);
                if (i >= 1 && i <= 15) k.expectMessage("Spirit of the Faith: " + Native950QDemonSlayerSilverlight.direction(step, Native950QDemonSlayerSilverlight.PATH[i + 1]));
            }
            k.expectLine("You will not fall on your way back. Walk where you please, for your faith is strong.").dialogue().expectStage(SPIRITS, MIND | FAITH);
            walk(k, crypt, 2592, 6001);                                         // "You will not fall on your way back"
            k.check(in(crypt, 2592, 6001).matches(k.p()), "after the trial the chasm holds the player anywhere");
            relogOutside(k).expectStage(SPIRITS, MIND | FAITH);

            // ---- E4: the Trial of the Body: ten skeletons, 2 then 3 then 5 ----------------------------------------------------------
            k.object(trapdoor, "Climb down");
            crypt = Native950Instances.of(k.p());
            body = k.npc(SPIRIT_BODY, in(crypt, 2574, 5983));
            k.check(k.npcs(BONE_PILE, in(crypt, 2574, 5983), 12).size() == 10, "ten bone piles lie beside the Spirit of the Body");
            k.talk(body, "Yes").expectTranscript("npc: The Trial of the Body is to clean up these bones.", "me: That's it?", "npc: Don't underestimate the trial...",
                    "npc: ...manual labour can be hard work.").expectStage(SPIRITS, MIND | FAITH);
            k.talk(body).expectLine("There are still some bones for you to clean up!");
            // the skeletons fight back (wiki max_ranged 4.8, aggressive): a passive player takes a real hit from the risen wave
            k.check(Native950CombatUnits.npcMaxHitLifePoints(Native950QDemonSlayerSilverlight.skeletonProfile()) == 4, "a skeleton's native maximum is 4 life points");
            takesHit(k, crypt, "a risen skeleton", 900, false);
            k.expectStage(SPIRITS, MIND | FAITH);
            // round 2: "They are immobile and attack with ranged" (wiki): out of their reach, provoked, they stay on their bone piles
            walk(k, crypt, 2580, 5982);
            immobile(k, crypt, standing(k, crypt, SKELETON), 25);
            // round 2: a real death in the crypt (a skeleton's shot at a 1-LP player), the respawn and the session sweep
            walk(k, crypt, 2574, 5983);
            diesInCrypt(k, crypt, "a risen skeleton", 900);
            k.expectStage(SPIRITS, MIND | FAITH);
            k.object(trapdoor, "Climb down");
            crypt = Native950Instances.of(k.p());
            body = k.npc(SPIRIT_BODY, in(crypt, 2574, 5983));
            k.check(k.npcs(BONE_PILE, in(crypt, 2574, 5983), 12).size() == 10 && standing(k, crypt, SKELETON).isEmpty(), "after the death the re-entered crypt lays the ten bone piles again");
            k.tick(1).check(Native950DeathPolicy.SAFE_AREA.equals(Native950DeathPolicy.safeDeathReason(k.p(), com.rs.utils.Utils.currentTimeMillis())), "the re-entered Silverlight Crypt is safe again");
            k.talk(body, "Yes").expectLine("...manual labour can be hard work.").expectStage(SPIRITS, MIND | FAITH);
            int[] waves = {2, 3, 5}; int killed = 0;
            for (int w = 0; w < waves.length; w++) {
                List<NPC> risen = standing(k, crypt, SKELETON);
                k.check(risen.size() == waves[w], "wave " + (w + 1) + " raised " + waves[w] + " skeletons, got " + risen.size());
                for (NPC s : risen) {
                    k.kill(s).tick(2); killed++;
                    if (killed < 10) k.expectStage(SPIRITS, MIND | FAITH | (killed << BODY_SHIFT));
                }
            }
            k.tick(2).expectLine("You have completed the trial.<br>I will wait for you in Silverlight's chamber.").dialogue().expectStage(TRIALS_PASSED, 0);
            relogOutside(k).expectStage(TRIALS_PASSED, 0);

            // ---- E5: the spirits break the barrier; the altar (a full backpack first) ------------------------------------------------
            k.object(trapdoor, "Climb down");
            crypt = Native950Instances.of(k.p());
            WorldObject altar = k.object(ALTAR_SEALED, in(crypt, 2590, 5981).getX(), in(crypt, 2590, 5981).getY(), 0);
            k.expectFails("Silverlight cannot be taken through the barrier", () -> k.object(altar, "Take Silverlight from"));
            body = k.npc(SPIRIT_BODY, in(crypt, 2588, 5983));
            k.talk(body).expectTranscript("npc: You passed the Trial of the Body", "npc: You passed the Trial of the Mind", "npc: You passed the Trial of Faith",
                    "me: There it is...Silverlight.<br>Finally!").expectStage(BARRIER_BROKEN, 0);
            // wiki update history (14 August 2017): "Dying in either crypt is now considered a safe death."
            k.check(Native950DeathPolicy.SAFE_AREA.equals(Native950DeathPolicy.safeDeathReason(k.p(), com.rs.utils.Utils.currentTimeMillis())), "a death in the Silverlight Crypt is safe");
            relogOutside(k).expectStage(BARRIER_BROKEN, 0);                      // E: stage 4 survives a relog; only populate() rebuilds the altar
            k.object(trapdoor, "Climb down");
            crypt = Native950Instances.of(k.p());
            WorldTile altarAt = in(crypt, 2590, 5981);
            k.check(k.npcs(SPIRIT_BODY, altarAt, 12).isEmpty() && k.npcs(SPIRIT_MIND, altarAt, 12).isEmpty(), "the spirits left after breaking the barrier");
            WorldObject open = k.object(ALTAR_OPEN, altarAt.getX(), altarAt.getY(), 0);   // the re-entered copy draws the open altar 82189
            k.fill(0).mark().object(open, "Take Silverlight from").expectFace(1189).expectText(1189, 3, "You don't have room in your backpack to take Silverlight.").respond(1189, 20, -1).expectNoDialogue()
                    .expectStage(BARRIER_BROKEN, 0).expectItem(SILVERLIGHT, 0).expectNoReward();
            k.unfill().object(open, "Take Silverlight from").expectFace(1189).expectText(1189, 3, "You have claimed Silverlight!").respond(1189, 20, -1).expectNoDialogue()
                    .expectItem(SILVERLIGHT, 1).expectStage(SILVERLIGHT_CLAIMED, 0).expectVarbit(QUEST_VARBIT, SILVERLIGHT_CLAIMED);
            WorldObject empty = k.object(ALTAR_EMPTY, altarAt.getX(), altarAt.getY(), 0);
            k.objectAs(empty, 1, ALTAR_OPEN).expectRejected().expectItem(SILVERLIGHT, 1).expectStage(SILVERLIGHT_CLAIMED, 0);   // a stale click on the old form

            // ---- E6: back up the ladder; Gideon is gone, his scroll is there -------------------------------------------------------------
            WorldObject ladder = k.object(CRYPT_LADDER, in(crypt, 2592, 5959).getX(), in(crypt, 2592, 5959).getY(), 0);
            k.object(ladder, "Climb up");
            k.check(!crypt.containsTile(k.p()) && k.p().getPlane() == 0 && k.p().withinDistance(CHURCH_TRAPDOOR_TILE, 2), "the ladder returns to the church trapdoor, at " + k.p());
            Native950Instances.sweep(k.p());                                     // the session's per-tick sweep (not run by the fixture)
            k.check(crypt.released(), "the crypt copy is released once its owner left");
            k.at(3250, 3481, 0).expectVisible(gideon, false).expectForm(scroll, SCROLL);
            Native950QuestTestFixture stranger = k.viewer("dsstranger", 3251, 3480, 0);
            k.expectNpcVisible(stranger, gideon, true);                           // 19501's table is per viewer: a stage-0 player beside him still sees him
            k.object(trapdoor, "Climb down").expectLine("I already claimed Silverlight. No reason to go back down there.").dialogue();
            k.object(templeTrapdoor, "Climb down").expectLine("I shouldn't go about breaking into church basements uninvited.").dialogue().expectStage(SILVERLIGHT_CLAIMED, 0);
            k.check(!Native950DeathPolicy.SAFE_AREA.equals(Native950DeathPolicy.safeDeathReason(k.p(), com.rs.utils.Utils.currentTimeMillis()))
                    && k.p().getTemporaryAttributtes().get(SAFE_DEATH) == null, "outside the crypt the safe-death declaration is gone");
            k.relog();

            // ---- E7: the scroll -----------------------------------------------------------------------------------------------------------
            k.object(scroll, "Read").expectLine("Hero,<br><br>I have located Denath.").walkTo(3250, 3479);   // F: a walk away closes the scroll
            k.check(!k.conversing(), "walking away closed the scroll").expectStage(SILVERLIGHT_CLAIMED, 0);
            k.object(scroll, "Read").expectLine("Hero,<br><br>I have located Denath.");
            k.p().setNextWorldTile(new WorldTile(3250, 3479, 0)); k.tick(2);   // moved away by a teleport, not a walk: the scroll's own guard
            k.check(k.conversing() && !k.p().withinDistance(scroll, 1), "the scroll is still open after a teleport away, at " + k.p());
            for (int i = 0; i < 3 && k.conversing(); i++) k.cont();
            k.expectStage(SILVERLIGHT_CLAIMED, 0).expectNoDialogue();
            k.object(scroll, "Read").dialogue().expectLine("Hero,<br><br>I have located Denath. He seeks to summon Delrith right here in Varrock!")
                    .expectLine("Denath is beneath the Temple of Zamorak, in the south east part of Varrock.").expectLine("Make haste,<br><br>Gideon Bede")
                    .expectStage(SCROLL_READ, 0).expectForm(scroll, SCROLL);
            k.relog();

            // ---- E8: the temple trapdoor (Silverlight lost and handed back), nine cultists ---------------------------------------------
            k.take(SILVERLIGHT);
            k.object(templeTrapdoor, "Climb down");
            Native950Instances.Instance temple = Native950Instances.of(k.p());
            k.check(temple != null && temple.containsTile(k.p()), "the trapdoor enters a private copy of the Zamorakian Crypt");
            k.tick(1).dialogue().expectTranscript("npc: Take care, hero.<br>This place is likely crawling with Denath's fanatics.", "me: I lost Silverlight...",
                    "npc: I know. It was returned to me.<br>This time, take better care of it.").expectItem(SILVERLIGHT, 1);
            NPC crypted = k.npc(GIDEON_CRYPT, in(temple, 2671, 5964));
            k.talk(crypted).expectLine("Not now, adventurer!<br>We must stop Denath!");
            k.check(Native950DeathPolicy.SAFE_AREA.equals(Native950DeathPolicy.safeDeathReason(k.p(), com.rs.utils.Utils.currentTimeMillis())), "a death in the Zamorakian Crypt is safe");
            // the cultists are aggressive and cast for up to 8.8 life points (wiki): a passive player takes a real hit
            k.check(Native950CombatUnits.npcMaxHitLifePoints(Native950QDemonSlayerTemple.cultistProfile(CULTIST[0])) == 8, "a cultist's native maximum is 8 life points");
            walk(k, temple, 2672, 5970);                                           // within casting reach of the first cultist (it need not move)
            takesHit(k, temple, "a cultist", 900, false);
            // round 2: a real death in the Zamorakian Crypt (a cultist's spell at a 1-LP player), the respawn and the sweep:
            // Silverlight kept (a safe death), and the declaration does not outlive the crypt
            diesInCrypt(k, temple, "a cultist", 900);
            k.expectStage(SCROLL_READ, 0).expectOwned(SILVERLIGHT, 1);
            k.object(templeTrapdoor, "Climb down"); temple = Native950Instances.of(k.p());
            k.tick(1).dialogue().expectLine("Take care, hero.").expectNoLine("I lost Silverlight");
            k.check(Native950DeathPolicy.SAFE_AREA.equals(Native950DeathPolicy.safeDeathReason(k.p(), com.rs.utils.Utils.currentTimeMillis())), "the re-entered Zamorakian Crypt is safe again");
            // the cultists are fought with the handed-back Silverlight (an unarmed level-1 player needs ~300 swings per cultist,
            // at the edge of the kit's 900-tick kill loop: the pre-fix acceptance failed 1 run in 3 there)
            k.item(SILVERLIGHT, "Wield").expectWorn(SILVERLIGHT);
            k.expectStage(SCROLL_READ, 0);
            for (int room = 0; room < 3; room++) {
                WorldObject barrier = barrier(temple, room);
                k.check(barrier != null, "barrier " + (room + 1) + " stands before its room is cleared");
                for (int c = 0; c < 3; c++) {
                    int[] at = Native950QDemonSlayerTemple.CULTIST_AT[room][c];
                    k.kill(k.npc(CULTIST[c], in(temple, at[0], at[1]))).tick(2);
                }
                k.tick(2).expectStage(SCROLL_READ, 3 * (room + 1)).check(barrier(temple, room) == null, "barrier " + (room + 1) + " disappeared");
                int[] g = Native950QDemonSlayerTemple.GIDEON_AT[room + 1];
                crypted = k.npc(GIDEON_CRYPT, in(temple, g[0], g[1]));
                k.talk(crypted).expectLine(room == 0 ? "That takes care of them!" : room == 1 ? "Is there no end to these extremists?" : "That's the last of them.");
                if (room == 0) {                                                     // F: a relog mid-crypt keeps the cleared room
                    relogOutside(k).expectStage(SCROLL_READ, 3);
                    k.object(templeTrapdoor, "Climb down"); temple = Native950Instances.of(k.p());
                    k.tick(1).dialogue().check(barrier(temple, 0) == null && barrier(temple, 1) != null, "after the relog barrier 1 is down and barrier 2 stands");
                    k.check(standing(k, temple, CULTIST[0]).size() + standing(k, temple, CULTIST[1]).size() + standing(k, temple, CULTIST[2]).size() == 6, "six cultists remain");
                }
            }

            // ---- E9: Denath's summoning, the escape barrier, Delrith ---------------------------------------------------------------------
            WorldTile room3 = in(temple, 2642, 5985), arena = in(temple, 2642, 5988);
            k.at(room3.getX(), room3.getY(), 0).walkTo(arena.getX(), arena.getY());
            k.expectTranscript("npc: Arise, O mighty Delrith.").check(Native950QuestScene.active(k.p()), "the summoning is a scene (no walking, no world clicks)");
            k.dialogue().expectTranscript("npc: Denath!<br>Stop!").expectLine("Denath destroys the Tome of Demonology.").expectLine("Hahaha! The demon is unbound!")
                    .expectLine("Denath teleports away.").expectLine("I hope you brought Silverlight, hero! Steel yourself!").expectStage(SCROLL_READ, CULTISTS | DENATH_SEEN);
            for (int i = 0; i < 14; i++) { k.tick(1); if (k.conversing()) k.dialogue(); }
            NPC delrith = k.npc(DELRITH, in(temple, 2641, 5998));
            k.check(!Native950QuestScene.active(k.p()), "the scene ended with the fight");
            WorldObject escape = k.object(ESCAPE_BARRIER, in(temple, 2641, 5987).getX(), in(temple, 2641, 5987).getY(), 0);
            // round 2 (wiki): "If you run low on health during the fight and have no food, you may restore it by leaving and
            // re-entering the arena." The low life points are staged; escaping alone restores nothing, re-entering does.
            int lowLp = Math.max(1, k.p().getMaxHitpoints() / 4);
            k.p().setHitpoints(lowLp); k.p().refreshHitPoints();
            k.object(escape, "Escape through");
            k.check(room3.matches(k.p()) && !World.containsNPC(delrith), "escaping interrupts the fight: back in the previous chamber, Delrith gone");
            k.check(k.p().getHitpoints() == lowLp, "escaping alone restores nothing: " + k.p().getHitpoints() + "/" + k.p().getMaxHitpoints());
            k.walkTo(arena.getX(), arena.getY());                                 // the summoning was seen: Delrith rises at once
            k.check(k.p().getHitpoints() == k.p().getMaxHitpoints(), "re-entering the arena restores the life points: " + k.p().getHitpoints() + "/" + k.p().getMaxHitpoints());
            delrith = k.npc(DELRITH, in(temple, 2641, 5998));
            NPC shield = k.npc(GIDEON_ARENA, in(temple, 2637, 5994));
            k.worn(SILVERLIGHT, "Remove").expectNotWorn(SILVERLIGHT).expectItem(SILVERLIGHT, 1);
            k.npc(delrith, "Attack").expectMessage("I'd better wield Silverlight first.");
            int delrithFull = delrith.getHitpoints();
            k.check(Native950CombatUnits.npcMaxHitLifePoints(Native950QDemonSlayerTemple.delrithProfile()) == 8, "Delrith's native maximum is 8 life points");
            takesHit(k, temple, "Delrith (aggressive) against a player without Silverlight", 4000, true);   // the player auto-retaliates unarmed
            k.check(delrith.getHitpoints() == delrithFull, "without Silverlight the player's retaliation leaves Delrith untouched (" + delrith.getHitpoints() + "/" + delrithFull + ")");
            k.check(Native950QuestHooks.damage(k.p(), delrith, 1, Hit.HitLook.MELEE_DAMAGE) == 0, "an unarmed melee hit deals 0");
            k.item(SILVERLIGHT, "Wield").expectWorn(SILVERLIGHT);
            k.check(Native950QuestHooks.damage(k.p(), delrith, 1, Hit.HitLook.MELEE_DAMAGE) == 1 && Native950QuestHooks.damage(k.p(), delrith, 1, Hit.HitLook.MAGIC_DAMAGE) == 0
                    && Native950QuestHooks.damage(k.p(), delrith, 1, Hit.HitLook.RANGE_DAMAGE) == 0 && Native950QuestHooks.damage(k.p(), delrith, 1, Hit.HitLook.REFLECTED_DAMAGE) == 0,
                    "with Silverlight only a melee hit reaches Delrith (attacked with melee only; magic, ranged and reflected hits deal 0)");
            fightUntil(k, delrith, () -> charging(k, 0), true);                 // "PREPARE TO BE INCINERATED!"
            int hp = k.p().getHitpoints();
            k.check(hp == k.p().getMaxHitpoints(), "full life points before the first blast");
            WorldTile dome = in(temple, 2638, 5995);
            k.walkTo(dome.getX(), dome.getY()).tick(10).expectMessage(Native950QDemonSlayerTemple.SHIELDED);
            k.check(k.p().getHitpoints() == hp - hp / 5, "inside Gideon's dome the blast takes 20% of the current life points: " + hp + " -> " + k.p().getHitpoints());
            k.expectFails("the full force inside the dome", () -> k.check(k.p().getHitpoints() == 1, "dropped to 1 life point"));
            k.check(!World.containsNPC(shield), "Gideon teleported clockwise from the south-west marking");
            NPC shieldNw = k.npc(GIDEON_ARENA, in(temple, 2637, 6003));
            fightUntil(k, delrith, () -> charging(k, 1), false);                // the second charge, fought without a refill, beside Delrith
            k.check(Math.max(Math.abs(k.p().getX() - shieldNw.getX()), Math.abs(k.p().getY() - shieldNw.getY())) > 1, "the player stays outside the dome, at " + k.p());
            k.check(k.p().getHitpoints() > 1, "the player has life points to lose: " + k.p().getHitpoints());
            k.tick(10).expectMessage(Native950QDemonSlayerTemple.FULL_FORCE).check(k.p().getHitpoints() == 1, "outside the dome the blast leaves 1 life point, got " + k.p().getHitpoints());
            k.expectFails("20% only outside the dome", () -> k.check(k.p().getHitpoints() > 1, "kept more than 1 life point"));
            k.kill(delrith).tick(1).expectStage(DELRITH_SLAIN, 0);
            for (int i = 0; i < 4 && !k.conversing(); i++) k.tick(1);
            k.expectLine("Delrith is defeated, but this place is coming apart!").dialogue().tick(2);
            k.check(k.p().matches(BEFORE_GIDEON), "the collapse brings the player back in front of Gideon, at " + k.p());
            Native950Instances.sweep(k.p());
            k.object(templeTrapdoor, "Climb down").expectLine("I've slain Delrith. I don't need to go back down here.").dialogue();
            k.object(trapdoor, "Climb down").expectLine("I already claimed Silverlight. No reason to go back down there.").expectNoLine("I've slain Delrith").dialogue();
            k.check(k.p().getTemporaryAttributtes().get(SAFE_DEATH) == null, "back in the church the safe-death declaration is gone");
            k.relog();

            // ---- H/I: five free spaces, then the reward and the completion ---------------------------------------------------------------
            k.at(3250, 3481, 0).expectVisible(gideon, true).fill(4).mark().talk(gideon).expectTranscript("npc: Well done, hero.",
                    "npc: Return when you have space for five items, and I will reward you for your help!").expectStage(DELRITH_SLAIN, 0).expectNoReward();
            k.unfill().mark().vetoAdds(() -> k.talk(gideon));                     // H: five free spaces, but the backpack refuses the items
            k.expectLine("Here - you've certainly earned this!").expectCompleted(qp, REWARD_LINES + "<br>Make room for five items, then collect your reward from Gideon Bede.")
                    .expectStage(COMPLETE, 0).expectItem(LAMP, 0).expectItem(AVERNIC_WAND, 0).expectItem(AVERNIC_BOOK, 0)
                    .check(k.groundGainsSinceMark().isEmpty(), "the owed reward is not dropped at the player's feet: " + k.groundGainsSinceMark());
            k.relog().expectStage(COMPLETE, 0);                                   // the owed reward survives a relog
            k.at(3250, 3481, 0).fill(4).mark().talk(gideon).expectTranscript("npc: Return when you have space for five items, and I will reward you for your help!")
                    .expectNoLine("Here - you've certainly earned this!").expectStage(COMPLETE, 0).expectItem(LAMP, 0).expectItem(AVERNIC_WAND, 0).expectItem(AVERNIC_BOOK, 0);
            k.unfill();
            k.at(3250, 3481, 0).mark().talk(gideon).expectTranscript("npc: Here - you've certainly earned this!", "npc: I'm relieved that barrier I conjured actually worked.")
                    .expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectItem(LAMP, 3).expectItem(AVERNIC_WAND, 1).expectItem(AVERNIC_BOOK, 1);
            k.item(LAMP, "Rub").expectMenu("Attack", "Strength", "Defence", "Constitution", "More...").choose("Attack").tick(1).expectItem(LAMP, 2).expectXp(Skills.ATTACK, 100);
            k.relog().expectVar(1297, qp + 3);

            // ---- J: post-quest lines, a lost Silverlight replaced once, no second reward ------------------------------------------------
            k.at(3250, 3481, 0).mark().talk(gideon).expectTranscript("npc: I'm relieved that barrier I conjured actually worked.", "npc: Farewell, my friend.")
                    .expectNoLine("I lost Silverlight").expectNoReward();
            k.take(SILVERLIGHT).worn(SILVERLIGHT, "Remove").take(SILVERLIGHT);
            k.expectOwned(SILVERLIGHT, 0).talk(gideon).expectTranscript("me: I lost Silverlight...", "npc: I know. It was returned to me.", "npc: I'm relieved")
                    .expectOwned(SILVERLIGHT, 1);
            k.object(trapdoor, "Climb down").expectLine("I already claimed Silverlight. No reason to go back down there.").dialogue().expectStage(COMPLETE, Native950QuestRewards.DELIVERED);
            k.object(templeTrapdoor, "Climb down").expectLine("I've slain Delrith. I don't need to go back down here.").dialogue();
            // Gideon replaces the Avernic wand and book (wiki "Gideon Bede"), Silverlight first; nothing without space
            k.take(AVERNIC_WAND).take(AVERNIC_BOOK).expectOwned(AVERNIC_WAND, 0).expectOwned(AVERNIC_BOOK, 0);
            k.fill(1).mark().talk(gideon).expectMessage("You don't have enough inventory space.").expectOwned(AVERNIC_WAND, 0).expectOwned(AVERNIC_BOOK, 0);
            if (k.conversing()) k.dialogue();
            k.unfill();
            k.item(SILVERLIGHT, "Wield").expectWorn(SILVERLIGHT).worn(SILVERLIGHT, "Remove").take(SILVERLIGHT).expectOwned(SILVERLIGHT, 0);
            k.mark().talk(gideon).expectTranscript("me: I lost Silverlight...", "npc: I know. It was returned to me.")
                    .expectFace(1189).expectText(1189, 3, "Gideon Bede replaces your Avernic wand and book.").respond(1189, 20, -1).dialogue()
                    .expectLine("I'm relieved that barrier I conjured actually worked.").expectOwned(SILVERLIGHT, 1).expectOwned(AVERNIC_WAND, 1).expectOwned(AVERNIC_BOOK, 1);
            k.take(AVERNIC_BOOK).mark().talk(gideon).expectFace(1189).expectText(1189, 3, "Gideon Bede replaces your Avernic book.").respond(1189, 20, -1).dialogue()
                    .expectOwned(AVERNIC_WAND, 1).expectOwned(AVERNIC_BOOK, 1);
            k.mark().talk(gideon).expectTranscript("npc: I'm relieved", "npc: Farewell, my friend.").expectNoLine("replaces").expectOwned(AVERNIC_WAND, 1).expectOwned(AVERNIC_BOOK, 1)
                    .expectOwned(SILVERLIGHT, 1).expectItem(LAMP, 2).expectOwned(DARKLIGHT, 0);   // before Shadow of the Storm no Darklight is offered
            // round 2: Silverlight (dyed) 6745 is the player's Silverlight (no second sword); after Shadow of the Storm Gideon also
            // replaces Darklight, Silverlight first (wiki "Gideon Bede", "Shadow of the Storm"), in the same conversation
            k.take(SILVERLIGHT).give(SILVERLIGHT_DYED, 1).mark().talk(gideon).expectTranscript("npc: I'm relieved", "npc: Farewell, my friend.").expectNoLine("I lost Silverlight")
                    .expectOwned(SILVERLIGHT, 0).expectOwned(SILVERLIGHT_DYED, 1).expectOwned(DARKLIGHT, 0);
            k.take(SILVERLIGHT_DYED).setPrerequisitesComplete(SHADOW_OF_THE_STORM).expectOwned(SILVERLIGHT, 0).expectOwned(DARKLIGHT, 0);
            k.mark().talk(gideon).expectTranscript("me: I lost Silverlight...", "npc: I know. It was returned to me.")
                    .expectFace(1189).expectText(1189, 3, "Gideon Bede replaces your Darklight.").respond(1189, 20, -1).dialogue()
                    .expectLine("I'm relieved that barrier I conjured actually worked.").expectOwned(SILVERLIGHT, 1).expectOwned(DARKLIGHT, 1);
            k.take(DARKLIGHT).fill(0).mark().talk(gideon).expectMessage("You don't have enough inventory space.").expectOwned(DARKLIGHT, 0);
            if (k.conversing()) k.dialogue();
            k.unfill().mark().talk(gideon).expectFace(1189).expectText(1189, 3, "Gideon Bede replaces your Darklight.").respond(1189, 20, -1).dialogue()
                    .expectNoLine("I lost Silverlight").expectOwned(SILVERLIGHT, 1).expectOwned(DARKLIGHT, 1);
            k.mark().talk(gideon).expectTranscript("npc: I'm relieved", "npc: Farewell, my friend.").expectNoLine("replaces").expectOwned(DARKLIGHT, 1).expectOwned(SILVERLIGHT, 1);

            // ---- K: malformed rows -------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{5, 0}, new int[]{2, 7}, new int[]{2, 4}, new int[]{2, 80}, new int[]{7, 0x10}, new int[]{7, 10}, new int[]{9, 1}, new int[]{10, 0});
            k.summary("Not Right Now, requirement gate, Accept; spirits; Mind (wrong then right); Faith (a fall, then 17 steps); Body (10 skeletons 2/3/5); "
                    + "altar (full backpack, then Silverlight); scroll; 9 cultists / 3 barriers; summoning scene; escape; Delrith (unarmed refusal, dome, blasts); "
                    + "reward held for 5 spaces; " + qp + " -> " + (qp + 3) + " QP; lamp; lost Silverlight replaced; 8 malformed rows; "
                    + "round 1: skeleton/cultist/Delrith hits land on a passive player (Delrith unarmed too, left untouched), melee-only Delrith, "
                    + "dome blast = LP - LP/5, full force = 1 LP, safe crypt deaths, stage-4 relog altar, walked-away scroll, owed claim held for space, "
                    + "Avernic wand/book replaced once, church trapdoor line; "
                    + "round 2: a real death in each crypt (safe, then no safe-death declaration after the respawn and the sweep), all 10 wrong "
                    + "Mind answers, immobile skeletons, arena re-entry restores LP, dyed Silverlight owned, Darklight replaced after Shadow of the Storm");
        });
    }

    static WorldTile in(Native950Instances.Instance i, int x, int y) { return i.tileOf(new WorldTile(x, y, 0)); }

    /** Transcript "Talking to the Spirit of the Mind": each wrong answer's option chain, then the spirit's line that ends the trial. */
    static final String[][] MIND_WRONG = {
            {"Yes", "Graverobbing.", "Stealing the earthly possessions of the dead is not a purpose worthy of wielding Silverlight."},
            {"Yes", "I like hanging out in crypts.", "As...nice as that is for you, it is not the answer I seek."},
            {"Yes", "I seek Silverlight.", "A musical troupe.", "I cannot prove that there is not such a group.<br>However, your answer falls short."},
            {"Yes", "I seek Silverlight.", "A magical candle.", "Incorrect."},
            {"Yes", "I seek Silverlight.", "A sword that slays demons.", "Why *don't* you need a sword that slays demons?", "Wanting for the sake of wanting is shameful and ignoble. Incorrect."},
            {"Yes", "I seek Silverlight.", "A sword that slays demons.", "It will look nice in my weapon rack.", "Silverlight yields not to the vain."},
            {"Yes", "I seek Silverlight.", "A sword that slays demons.", "A powerful demon threatens Varrock.", "Zamorak.", "That is not correct."},
            {"Yes", "I seek Silverlight.", "A sword that slays demons.", "A powerful demon threatens Varrock.", "Gideon Bede.", "Incorrect."},
            {"Yes", "I seek Silverlight.", "A sword that slays demons.", "A powerful demon threatens Varrock.", "Delrith.", "Zamorak.", "That is incorrect."},
            {"Yes", "I seek Silverlight.", "A sword that slays demons.", "A powerful demon threatens Varrock.", "Delrith.", "Denath.", "Incorrect. Denath attempts to summon Delrith."}};

    /** The last dialogue page of the conversation is exactly {@code line}. */
    static Native950QuestAcceptanceKit lastLine(Native950QuestAcceptanceKit k, String line) {
        List<String> t = k.transcript();
        return k.check(!t.isEmpty() && t.get(t.size() - 1).equals(line), "the last dialogue page is '" + line + "', got " + (t.isEmpty() ? "nothing" : "'" + t.get(t.size() - 1) + "'"));
    }

    /**
     * Native combat ticks in world order with the player out of the risen skeletons' reach (life points refilled): a
     * provoked skeleton never steps off its bone pile. Proves {@code setCantFollowUnderCombat}: without it native combat
     * walks a retaliating NPC that is out of reach toward the player ({@code Native950MeleeCombat} follow).
     */
    static void immobile(Native950QuestAcceptanceKit k, Native950Instances.Instance i, List<NPC> risen, int ticks) {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        Player p = k.p();
        combat.attach(p);
        java.util.Map<NPC, WorldTile> at = new java.util.IdentityHashMap<>();
        for (NPC s : risen) at.put(s, new WorldTile(s));
        boolean engaged = false;
        for (int t = 0; t < ticks; t++) {
            p.setHitpoints(p.getMaxHitpoints());
            List<NPC> roster = i.npcs();
            k.f.worldTick(combat::beforeMovement, () -> { for (NPC m : roster) m.processNative950Movement(); combat.afterMovement(); });
            for (NPC m : roster) m.resetMasks();
            for (NPC s : risen) engaged |= s.isNative950CombatEngaged();
        }
        k.check(!risen.isEmpty() && engaged, "a risen skeleton was provoked while the player stood out of its reach (" + risen.size() + " standing)");
        for (NPC s : risen) k.check(s.matches(at.get(s)), "a skeleton stays on its bone pile (wiki: immobile): " + at.get(s) + " -> " + new WorldTile(s));
    }

    /**
     * A real death inside the crypt copy: the player (1 life point, passive) is killed by {@code killer} through native
     * combat ticks in world order, each followed by the session's instance sweep ({@code Native950Session} runs it after the
     * world tick); the native respawn moves them to the hub and the sweep releases the copy. The death must have been a
     * safe-area death, and after the respawn (and five more ticks) no safe-death declaration may remain: a later death
     * anywhere else is not safe.
     */
    static void diesInCrypt(Native950QuestAcceptanceKit k, Native950Instances.Instance i, String killer, int cap) {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        Player p = k.p();
        combat.attach(p);
        k.check(Native950DeathPolicy.SAFE_AREA.equals(Native950DeathPolicy.safeDeathReason(p, com.rs.utils.Utils.currentTimeMillis())), "before the death the crypt is a safe area");
        boolean auto = p.getCombatDefinitions().isAutoRetaliate();
        p.getCombatDefinitions().setAutoRetaliate(false);
        k.mark();
        p.setHitpoints(1); p.refreshHitPoints();
        int ticks = 0, diedAt = -1;
        try {
            for (; ticks < cap && !(diedAt >= 0 && i.released() && !i.containsTile(p)); ticks++) {
                List<NPC> roster = i.released() ? new java.util.ArrayList<NPC>() : new java.util.ArrayList<>(i.npcs());
                k.f.worldTick(combat::beforeMovement, () -> { for (NPC m : roster) m.processNative950Movement(); combat.afterMovement(); });
                for (NPC m : roster) m.resetMasks();
                if (diedAt < 0 && p.isDead()) diedAt = ticks;
                Native950Instances.sweep(p);                                         // the session's order: after the world tick
            }
        } finally { p.getCombatDefinitions().setAutoRetaliate(auto); }
        k.check(diedAt >= 0, killer + " killed the 1-LP player within " + cap + " ticks");
        k.expectMessage("Oh dear, you are dead!").expectMessage(Native950DeathPolicy.SAFE_AREA);
        k.check(i.released() && !i.containsTile(p) && Native950Instances.of(p) == null, "the respawn left the crypt and the sweep released it, at " + p);
        System.out.println("[demon-slayer] " + killer + ": died at tick " + diedAt + ", out and released at tick " + ticks + ", at " + p);
        for (int t = 0; t < 5; t++) { k.tick(1); Native950Instances.sweep(p); }
        Object attribute = p.getTemporaryAttributtes().get(SAFE_DEATH);
        String reason = Native950DeathPolicy.safeDeathReason(p, com.rs.utils.Utils.currentTimeMillis());
        k.check(attribute == null && !Native950DeathPolicy.SAFE_AREA.equals(reason),
                "after the respawn and the sweep no safe-death declaration remains (safedeath=" + attribute + ", reason=" + reason + ")");
        k.check(p.getHitpoints() == p.getMaxHitpoints(), "the respawn restored the life points: " + p.getHitpoints());
    }

    /** A real walk (opcode 88) to a source tile of the instance. */
    static Native950QuestAcceptanceKit walk(Native950QuestAcceptanceKit k, Native950Instances.Instance i, int x, int y) {
        WorldTile t = in(i, x, y); return k.walkTo(t.getX(), t.getY());
    }

    /** The logout the session performs (quest hooks, then the instance rules) before the save, then the kit's relog. */
    static Native950QuestAcceptanceKit relogOutside(Native950QuestAcceptanceKit k) throws Exception {
        Native950QuestHooks.onLogout(k.p());
        Native950Instances.onLogout(k.p());
        return k.relog();
    }

    static List<NPC> standing(Native950QuestAcceptanceKit k, Native950Instances.Instance i, int id) {
        List<NPC> out = new java.util.ArrayList<>();
        for (NPC n : i.npcs()) if (n.getId() == id && !n.isDead() && !n.hasFinished()) out.add(n);
        return out;
    }

    static WorldObject barrier(Native950Instances.Instance i, int room) {
        int[] b = Native950QDemonSlayerTemple.BARRIER_AT[room];
        WorldObject o = World.getObjectWithType(in(i, b[1], b[2]), 10);
        return o != null && o.getId() == b[0] ? o : null;
    }

    /** Delrith is charging his blast after {@code done} earlier ones ("PREPARE TO BE INCINERATED!"). */
    static boolean charging(Native950QuestAcceptanceKit k, int done) {
        Native950QDemonSlayerTemple c = Native950QDemonSlayerTemple.of(k.p());
        return c != null && c.specialsDone == done && c.special >= 0;
    }

    /**
     * Native combat ticks in the world's phase order with the player passive (auto-retaliate only when {@code retaliate}) and
     * NO life-point refill, until {@code attacker} (already provoked by the quest) lands a hit; the life points are then
     * restored. Proves the monster's cache maximum reaches the native roll (a store/100 profile never hits).
     */
    static void takesHit(Native950QuestAcceptanceKit k, Native950Instances.Instance i, String attacker, int cap, boolean retaliate) {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        Player p = k.p();
        combat.attach(p);
        boolean auto = p.getCombatDefinitions().isAutoRetaliate();
        p.getCombatDefinitions().setAutoRetaliate(retaliate);
        p.setHitpoints(p.getMaxHitpoints());
        int max = p.getMaxHitpoints(), ticks = 0;
        try {
            for (; ticks < cap && p.getHitpoints() == max && !p.isDead(); ticks++) {
                List<NPC> roster = i.npcs();
                k.f.worldTick(combat::beforeMovement, () -> { for (NPC m : roster) m.processNative950Movement(); combat.afterMovement(); });
                for (NPC m : roster) m.resetMasks();
            }
        } finally { p.getCombatDefinitions().setAutoRetaliate(auto); }
        int lost = max - p.getHitpoints();
        k.check(lost > 0 && !p.isDead(), attacker + " landed a hit on the player within " + cap + " ticks (lost " + lost + " after " + ticks + " ticks)");
        System.out.println("[demon-slayer] " + attacker + ": first hit after " + ticks + " ticks, " + lost + " engine life points");
        p.setHitpoints(max);
        p.refreshHitPoints();
    }

    /** The encrypted Attack, then native combat ticks (the kit's kill loop) until {@code stop} holds; {@code refill} keeps the player's life points full. */
    static void fightUntil(Native950QuestAcceptanceKit k, NPC n, java.util.function.BooleanSupplier stop, boolean refill) {
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        combat.attach(k.p());
        k.npc(n, "Attack");
        for (int i = 0; i < 400 && !stop.getAsBoolean() && !n.isDead(); i++) {
            if (refill) k.p().setHitpoints(k.p().getMaxHitpoints());
            k.f.worldTick(combat::beforeMovement, () -> { n.processNative950Movement(); combat.afterMovement(); });
            n.resetMasks();
        }
        k.check(stop.getAsBoolean() && !n.isDead(), "the fight reached its mark with Delrith alive (hp " + n.getHitpoints() + ")");
    }
}
