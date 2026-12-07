package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QHeartstealer.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Heartstealer dialogues: Caelyn, Annette, Thessalia, gala cast, curator pickpocket. */
final class Native950QHeartstealerTalk {
    private final Native950QHeartstealer q;

    Native950QHeartstealerTalk(Native950QHeartstealer q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void caelyn(Player p, NPC n) {
        start(p, () -> caelynScript(p, n.getId()), near(p, n));
    }

    private List<Step> caelynScript(Player p, int id) {
        if (q.stage(p) >= COMPLETE) return postCaelyn(p, id);
        if (q.stage(p) == STARTED && q.flag(p, RUBY)) return finish(p, id);
        if (q.stage(p) == STARTED && q.prepDone(p) && !q.flag(p, HEIST)) return heistBrief(p, id);
        if (q.stage(p) == STARTED && !q.flag(p, PLANS) && Native950QuestExchange.owns(p, PLANS_ITEM)) return handPlans(p, id);
        if (q.stage(p) == STARTED && !q.flag(p, PLANS) && !Native950QuestExchange.owns(p, PAPER)) return plansPaper(p, id);
        if (q.stage(p) == STARTED && !q.flag(p, BOMBS)) return bombsHint(p, id);
        if (q.stage(p) == STARTED) return midCaelyn(p, id);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                say(id, "Annette and I plan to steal the Heart of Gielinor from the Varrock Museum gala. Will you help?"),
                menu("Select an Option", labels("Yes, I'll help.", "No, not right now."),
                        steps(me("Yes, I'll help."),
                                accept(p, KEY, "Heartstealer",
                                        steps(say(id, "Splendid! Annette will stay here while you prepare three things: masks, smoke bombs, and gala plans."),
                                                say(ANNETTE, "I'll keep watch. Don't take all day."),
                                                perform(() -> q.refreshGuide(p)), END),
                                        steps(me("On second thought..."), END))),
                        steps(me("No, not right now."),
                                say(id, "Come back when you're ready for a real heist."), END)));
    }

    private List<Step> midCaelyn(Player p, int id) {
        return steps(say(id, "Get those masks, bombs and plans - any order you like."), END);
    }

    private List<Step> bombsHint(Player p, int id) {
        return steps(
                me("How do I make the smoke bombs?"),
                say(id, "Use the powder, parts crate, workbench and barrel of fish upstairs - in the right order!"),
                END);
    }

    private List<Step> plansPaper(Player p, int id) {
        return steps(
                me("How do I get the gala plans?"),
                say(id, "Sketch a decoy, then pickpocket Curator Haig Halen on the museum ground floor."),
                perform(() -> q.givePaper(p)),
                box("Caelyn gives you paper and crayons."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    private List<Step> handPlans(Player p, int id) {
        return steps(
                me("I stole the gala plans."),
                perform(() -> {
                    if (!q.givePlans(p)) p.sendMessage("Caelyn can't take those right now.");
                }),
                say(id, "Perfect. When all three jobs are done, meet me outside the museum."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    private List<Step> heistBrief(Player p, int id) {
        return steps(
                me("I'm ready for the heist."),
                say(id, "Meet me outside the Varrock Museum. I'll give you the scarlet mask."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    private List<Step> finish(Player p, int id) {
        return steps(
                me("I've got the Heart of Gielinor."),
                say(id, "Annette! It seems our guest beat you to it..."),
                say(ANNETTE, "Fine. I suppose they earned the title."),
                perform(() -> q.finish(p)),
                END);
    }

    private List<Step> postCaelyn(Player p, int id) {
        if (!q.flag(p, LAMP_CLAIMED) && p.isDonator() && p.getSkills().getLevel(Skills.THIEVING) >= 20) {
            return steps(
                    me("Do you have a reward for me?"),
                    say(id, "Take this Thieving lamp - you've earned it."),
                    perform(() -> q.claimLamp(p)),
                    END);
        }
        return steps(say(id, "Wear the Scarlet Thief title with pride."), END);
    }

    void annette(Player p, NPC n) {
        start(p, () -> annetteScript(p, n.getId()), near(p, n));
    }

    private List<Step> annetteScript(Player p, int id) {
        if (q.stage(p) == STARTED && q.flag(p, RUBY)) return finish(p, id);
        return offer(p, id);
    }

    void thessalia(Player p, NPC n) {
        start(p, () -> thessaliaScript(p, n.getId()), near(p, n));
    }

    private List<Step> thessaliaScript(Player p, int id) {
        return steps(
                me("Buy masquerade masks for Caelyn."),
                say(id, "Masquerade masks? Here you are - Caelyn knows quality."),
                perform(() -> {
                    if (!q.giveMasks(p)) p.sendMessage("Thessalia can't give you the masks right now.");
                }),
                box("Thessalia gives you masquerade masks."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    void caelynGala(Player p, NPC n) {
        start(p, () -> caelynGalaScript(p, n.getId()), near(p, n));
    }

    private List<Step> caelynGalaScript(Player p, int id) {
        if (!q.flag(p, HEIST)) {
            return steps(
                    me("I'm ready to infiltrate the gala."),
                    perform(() -> {
                        if (!q.giveScarletMask(p)) p.sendMessage("You need backpack space for the scarlet mask.");
                    }),
                    say(id, "Wear that scarlet mask and talk to me again."),
                    END);
        }
        if (!q.wearingScarlet(p)) {
            return steps(say(id, "You need to wear the scarlet mask first."), END);
        }
        return steps(
                me("I'm ready to infiltrate the gala."),
                say(id, "Good luck. I'll create a distraction upstairs later."),
                perform(() -> q.enterGala(p)),
                END);
    }

    void bartender(Player p, NPC n) {
        start(p, () -> steps(
                say(BARTENDER, "What'll it be?"),
                perform(() -> q.addFlag(p, TOK_BAR)),
                box("The bartender slips you a drink token."),
                perform(() -> q.refreshGuide(p)),
                END), near(p, n));
    }

    void pickAttendee(Player p, NPC n) {
        start(p, () -> steps(
                box("You lift a dance token from a gala guest."),
                perform(() -> q.addFlag(p, TOK_PICK)),
                perform(() -> q.refreshGuide(p)),
                END), () -> q.at(p, STARTED) && q.flag(p, ENTERED) && q.flag(p, TOK_BAR));
    }

    void masked(Player p, NPC n) {
        start(p, () -> steps(
                me("Care for a dance?"),
                say(MASKED, "You win this round!"),
                perform(() -> q.addFlag(p, TOK_DANCE)),
                perform(() -> q.refreshGuide(p)),
                END), near(p, n));
    }

    void mordaut(Player p, NPC n) {
        start(p, () -> steps(
                me("I brought cheese."),
                say(MORDAUT, "Splendid! A cheese token for you."),
                perform(() -> q.addFlag(p, TOK_MORD)),
                perform(() -> q.refreshGuide(p)),
                END), near(p, n));
    }

    void dwarf(Player p, NPC n) {
        start(p, () -> dwarfScript(p), near(p, n));
    }

    private List<Step> dwarfScript(Player p) {
        if (q.tokensDone(p) && !q.flag(p, DISTRACT)) {
            return steps(
                    me("I have your tokens."),
                    say(DWARF, "Grand! I'll cause a scene - you slip downstairs."),
                    perform(() -> q.distractBasement(p)),
                    END);
        }
        return steps(
                say(DWARF, "Bring me four tokens: drink, pickpocket, dance and cheese."),
                END);
    }

    void pickCurator(Player p, NPC n) {
        if (!Native950QuestReach.nearNpc(p, n)) return;
        start(p, () -> steps(
                box("You pick the curator's pocket."),
                perform(() -> {
                    if (!q.stealPlans(p)) p.sendMessage("You can't carry the plans right now.");
                }),
                say(CURATOR, "A rat! Or was it you?"),
                perform(() -> q.refreshGuide(p)),
                END), near(p, n));
    }

    void rubyReveal(Player p) {
        start(p, () -> steps(
                say(ANNETTE, "So you are the real Heartstealer after all."),
                box("You clutch the Heart of Gielinor."),
                perform(() -> {
                    q.addFlag(p, RUBY);
                    p.setNextWorldTile(CAELYN_TILE);
                    q.refreshGuide(p);
                }),
                END), () -> q.at(p, STARTED));
    }
}
