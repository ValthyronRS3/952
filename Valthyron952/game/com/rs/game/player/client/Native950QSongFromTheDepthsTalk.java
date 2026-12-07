package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QSongFromTheDepths.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Song from the Depths - Lucille, Raptor, Remora dialogues (wiki Quick guide paths). */
final class Native950QSongFromTheDepthsTalk {
    private final Native950QSongFromTheDepths q;

    Native950QSongFromTheDepthsTalk(Native950QSongFromTheDepths q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    // ================================================================= Lucille
    void lucille(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> lucilleStart(p), guard);
        else if (s == STARTED || s == DREAMING) start(p, () -> lucillePotion(p), guard);
        else if (s >= CAVE && s < ESCAPED) start(p, () -> steps(
                say(LUCILLE, "You're still dreaming? Please - save Waylan from the Raptor."),
                perform(() -> q.givePotion(p)), END), guard);
        else if (s == ESCAPED) start(p, () -> lucilleFinish(p), guard);
        else if (s >= COMPLETE) start(p, () -> lucillePost(p), guard);
        else start(p, () -> steps(say(LUCILLE, "Please help my husband..."), END), guard);
    }

    private List<Step> lucilleStart(Player p) {
        return steps(
                say(LUCILLE, "They won't wake - Waylan and the others. The same dream: woods, cricket legs... nonsense."),
                say(LUCILLE, "The Raptor came. I gave him a restless sleep potion. He's... not gentle. I'm afraid for them."),
                menu("Select an Option", labels("I'll help.", "Not my problem."),
                        steps(me("I'll help."),
                                accept(p, KEY, "Song from the Depths",
                                        steps(say(LUCILLE, "Thank you! Take this potion - drink it here, then follow the souls."),
                                                perform(() -> q.givePotion(p)), END),
                                        steps(me("On second thought..."), say(LUCILLE, "Please reconsider."), END))),
                        steps(me("Not my problem."), say(LUCILLE, "Then leave us to our misery."), END)),
                END);
    }

    private List<Step> lucillePotion(Player p) {
        return steps(
                say(LUCILLE, "Drink the restless sleep potion here in the house, then follow the men's souls to the cave."),
                perform(() -> q.givePotion(p)), END);
    }

    private List<Step> lucilleFinish(Player p) {
        return steps(
                me("The Siren Remora woke the souls - but the Queen Black Dragon killed her as we escaped."),
                say(LUCILLE, "Waylan! He's stirring... thank you. Take this - and never forget what you saw."),
                perform(() -> {
                    p.sendMessage("You unlock music tracks and access to the grotworm cave.");
                    Native950QuestRewards.complete(p, q, ESCAPED, q.questFlags(p), REWARD, () -> q.at(p, ESCAPED));
                }), END);
    }

    private List<Step> lucillePost(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(LUCILLE, "Your reward is still waiting."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(say(LUCILLE, "Waylan's himself again. We owe you everything."), END);
    }

    // ================================================================= Waylan
    void waylan(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) >= COMPLETE) {
            start(p, () -> steps(say(WAYLAN, "What a nightmare... thank you."), END), guard);
            return;
        }
        start(p, () -> steps(
                say(WAYLAN, "...wending through the willows... cricket legs..."),
                me("(He's fast asleep.)"), END), guard);
    }

    // ================================================================= Raptor
    void raptor(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == CAVE) start(p, () -> raptorCave(p), guard);
        else if (s == BELLY || s == REMORA) start(p, () -> raptorBelly(p), guard);
        else if (s >= ESCAPED) start(p, () -> steps(
                say(RAPTOR, "The dragon dies by my hand. Go."), END), guard);
        else start(p, () -> steps(say(RAPTOR, "Out of my way."), END), guard);
    }

    private List<Step> raptorCave(Player p) {
        return steps(
                say(RAPTOR, "You're too late. Waylan's gone. You can't stop me."),
                me("Lucille sent me. We can still save them."),
                say(RAPTOR, "Hnh. The Voice calls. I'll follow - try to keep up."),
                menu("Select an Option", labels("Follow him through the door."),
                        steps(perform(() -> {
                            if (q.at(p, CAVE)) q.advance(p, CAVE, MAZE);
                            p.sendMessage("The Raptor storms through the door. You follow into the maze.");
                            p.setNextWorldTile(MAZE_START);
                        }), END)),
                END);
    }

    void raptorDoor(Player p) {
        start(p, () -> raptorCave(p), () -> true);
    }

    private List<Step> raptorBelly(Player p) {
        if (q.at(p, BELLY)) {
            return steps(
                    say(RAPTOR, "I'll kill the Siren. She lured them here."),
                    menu("Select an Option", labels("We need her to escape!", "Stand down."),
                            steps(me("We need her to escape!"),
                                    say(RAPTOR, "...Fine. Burst the cyst. Then we leave."),
                                    perform(() -> {
                                        q.giveEscapeGear(p);
                                        p.sendMessage("You seize the coral crossbow and burst Remora's prison!");
                                        p.sendMessage("The dragon vomits you out. Remora finds her necklace - then dragonfire takes her.");
                                        p.sendMessage("The Raptor's shield holds. You grab the necklace and teleport free.");
                                        if (q.at(p, BELLY)) q.advance(p, BELLY, REMORA);
                                        if (q.at(p, REMORA)) {
                                            q.advance(p, REMORA, ESCAPED);
                                            p.setNextWorldTile(SURFACE_OUT);
                                        }
                                    }), END),
                            steps(me("Stand down."), say(RAPTOR, "Convince me properly."), END)),
                    END);
        }
        return steps(
                say(RAPTOR, "Tell Lucille. I'll hunt the dragon."),
                perform(() -> {
                    q.giveEscapeGear(p);
                    if (q.at(p, REMORA)) {
                        q.advance(p, REMORA, ESCAPED);
                        p.setNextWorldTile(SURFACE_OUT);
                    }
                }), END);
    }

    // ================================================================= Siren / Remora
    void siren(Player p, NPC n) {
        sirenApproach(p);
    }

    void sirenApproach(Player p) {
        if (!q.at(p, BELLY)) return;
        start(p, () -> remora(p), () -> true);
    }

    private List<Step> remora(Player p) {
        return steps(
                say(SIREN_NPC, "My island... the sea... why do you look so strange?"),
                me("You're not on an island. You're trapped inside a dragon."),
                say(SIREN_NPC, "Impossible. I am Remora. My song keeps the shore safe."),
                menu("Select an Option", labels("Sing - and see the truth.", "Look around you."),
                        steps(me("Sing - and see the truth."), act(() -> remora2(p))),
                        steps(me("Look around you."), act(() -> remora2(p)))),
                END);
    }
    private List<Step> remora2(Player p) {
        return steps(
                say(SIREN_NPC, "Awaken... awaken from the deep..."),
                say(SIREN_NPC, "The souls - they're free! And I... this cyst... free me, and I'll help you leave."),
                menu("Select an Option", labels("I'll free you.", "The Raptor wants you dead."),
                        steps(me("I'll free you."),
                                say(SIREN_NPC, "Take the coral crossbow. Burst the sac."),
                                perform(() -> p.sendMessage("Talk to the Raptor - persuade him, then burst the cyst.")), END),
                        steps(me("The Raptor wants you dead."),
                                say(SIREN_NPC, "Then make him see reason. Without me, none of you leave."),
                                perform(() -> p.sendMessage("Talk to the Raptor.")), END)),
                END);
    }
}
