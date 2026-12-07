package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QItsSnowBother.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** It's Snow Bother - Santa, Head snow imp, representatives, deliveries. */
final class Native950QItsSnowBotherTalk {
    private final Native950QItsSnowBother q;

    Native950QItsSnowBotherTalk(Native950QItsSnowBother q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void santa(Player p, NPC n) {
        start(p, () -> santaScript(p, n.getId()), near(p, n));
    }

    private List<Step> santaScript(Player p, int id) {
        if (q.stage(p) >= COMPLETE) return postSanta(p, id);
        if (q.stage(p) == STARTED && q.deliverCount(q.questFlags(p)) >= 5) return finish(p, id);
        if (q.stage(p) == STARTED) return midSanta(p, id);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        if (!Native950ChristmasEvents.isActive())
            return steps(say(id, "The Christmas Village season isn't running right now. Come back when the festivities are on!"), END);
        return steps(
                me("SANTA!"),
                box("Santa looks down and checks over his list."),
                say(id, "Christmas spirit is fading in Falador, Lumbridge and Varrock. Will you help my snow imps fix it?"),
                menu("Select an Option", labels("Yes, I'll help.", "No, not right now."),
                        steps(me("Yes, I'll help."),
                                accept(p, KEY, "It's Snow Bother",
                                        steps(say(id, "Splendid! My Head snow imp will show you the Christmas spirit map."),
                                                say(SNOW_IMP, "Follow me - we have decorations to make and cities to cheer up!"),
                                                perform(() -> q.begin(p)), END),
                                        steps(me("On second thought..."), END))),
                        steps(me("No, not right now."),
                                say(id, "Come back when you're ready to spread cheer."), END)));
    }

    private List<Step> midSanta(Player p, int id) {
        return steps(say(id, "Keep working with the Head snow imp - the cities need their spirit back."), END);
    }

    private List<Step> finish(Player p, int id) {
        return steps(
                me("I've delivered the presents."),
                say(id, "Ho ho ho! You've saved Christmas across Gielinor."),
                perform(() -> q.finish(p)),
                END);
    }

    private List<Step> postSanta(Player p, int id) {
        return steps(say(id, "Thank you again for restoring the Christmas spirit."), END);
    }

    void snowImp(Player p, NPC n) {
        start(p, () -> impScript(p, n.getId()), near(p, n));
    }

    private List<Step> impScript(Player p, int id) {
        int f = q.questFlags(p);
        if (q.deliverCount(f) >= 5)
            return steps(say(id, "That is every present delivered. Santa is waiting for you in the village."), END);
        if (q.flag(p, REQUEST))
            return steps(say(id, "Check Santa's sack to see who still needs a present, then talk to them with the sack in your backpack."), END);
        if (allCitiesDone(f))
            return steps(say(id, "The representatives are cheering! Investigate the Christmas spirit map and take Santa's request."), END);
        if (q.flag(p, BENCH))
            return steps(say(id, "Search each city's sleigh, gather snow from the piles, then add the missing decorations."), END);
        return steps(say(id, "Investigate the Christmas spirit map in the village, or chat with a city representative."), END);
    }

    void representative(Player p, NPC n) {
        start(p, () -> repScript(p, n.getId()), near(p, n));
    }

    private List<Step> repScript(Player p, int id) {
        return steps(
                say(id, "Santa's imps are trying to restore Christmas spirit. The decoration bench east of Diango's workshop is the place to start."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    void investigateMap(Player p) {
        start(p, () -> mapScript(p), () -> q.at(p, STARTED));
    }

    private List<Step> mapScript(Player p) {
        if (allCitiesDone(q.questFlags(p)))
            return steps(
                    box("The map glows as Falador, Lumbridge and Varrock shine with spirit again."),
                    say(REP_FAL, "We did it! Grab Santa's request from the table."),
                    perform(() -> q.refreshGuide(p)),
                    END);
        return steps(
                box("The map shows Christmas spirit draining from Falador, Lumbridge and Varrock."),
                say(SNOW_IMP, "Try the decoration bench near Diango's workshop, or ask a representative for a hint."),
                perform(() -> q.refreshGuide(p)),
                END);
    }

    void createBench(Player p) {
        start(p, () -> benchScript(p), () -> q.at(p, STARTED));
    }

    private List<Step> benchScript(Player p) {
        if (q.flag(p, BENCH))
            return steps(
                    say(SNOW_IMP, "The bench needs real snow from the cities. Meet me in Falador, Lumbridge and Varrock!"),
                    END);
        return steps(
                box("You wrestle with ribbons and glue, but the decoration falls apart."),
                say(SNOW_IMP, "Without city snow this will never stick. Search each city's sleigh and bring back snow!"),
                perform(() -> q.addFlag(p, BENCH)),
                END);
    }

    void checkSack(Player p) {
        start(p, () -> sackScript(p), () -> q.at(p, STARTED) && q.flag(p, REQUEST));
    }

    private List<Step> sackScript(Player p) {
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        int f = q.questFlags(p);
        for (Recipient r : RECIPIENTS) {
            if (delivered(f, r.slot)) continue;
            labels.add(r.label);
            final int slot = r.slot;
            branches.add(steps(
                    perform(() -> setSelectedSlot(p, slot)),
                    say(SNOW_IMP, "Take a present to " + r.label + "."),
                    perform(() -> q.refreshGuide(p)),
                    END));
        }
        if (labels.isEmpty())
            return steps(say(SNOW_IMP, "Everyone on the list has had a present. Talk to Santa."), END);
        int n = Math.min(5, labels.size());
        String[] pick = new String[n];
        List<Step>[] branchArr = new List[n];
        for (int i = 0; i < n; i++) {
            pick[i] = labels.get(i);
            branchArr[i] = branches.get(i);
        }
        return steps(
                say(SNOW_IMP, "Who should get the next present?"),
                menu("Select an Option", pick, branchArr),
                END);
    }

    void deliver(Player p, NPC n, int slot) {
        start(p, () -> deliverScript(p, n.getId(), slot), near(p, n));
    }

    private List<Step> deliverScript(Player p, int id, int slot) {
        if (selectedSlot(p) < 0) setSelectedSlot(p, slot);
        else if (selectedSlot(p) != slot)
            return steps(say(id, "I was expecting someone else. Check your sack for the right recipient."), END);
        if (delivered(q.questFlags(p), slot))
            return steps(say(id, "You already gave me a present, thank you!"), END);
        return steps(
                me("I have a present for you from Santa."),
                perform(() -> {
                    if (!q.deliverPresent(p, slot))
                        p.sendMessage("You cannot deliver that present right now.");
                }),
                say(id, "Oh! How thoughtful - merry Christmas!"),
                perform(() -> {
                    if (q.deliverCount(q.questFlags(p)) >= 5)
                        p.sendMessage("The Head snow imp says: return to Santa in the Christmas Village.");
                    q.refreshGuide(p);
                }),
                END);
    }
}
