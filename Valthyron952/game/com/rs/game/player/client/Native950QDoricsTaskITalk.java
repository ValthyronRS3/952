package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QDoricsTaskI.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Doric's Task I - Doric's offer and Aksel's delivery, from Transcript:Doric's Task I. */
final class Native950QDoricsTaskITalk {
    private final Native950QDoricsTaskI q;

    Native950QDoricsTaskITalk(Native950QDoricsTaskI q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void doric(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> doricScript(p, n.getId()), guard);
    }

    private List<Step> doricScript(Player p, int id) {
        if (Native950QuestRewards.owed(p, q))
            return steps(say(id, "You still have a reward to collect from that task."),
                    perform(() -> q.claimReward(p)), END);
        int s = q.stage(p);
        if (s == STARTED || s == READY) return progress(p, id);
        if (s >= COMPLETE) return steps(say(id, "Business is picking up. I'll have more work when you're ready."), END);
        if (p.getSkills().getLevelForXp(Skills.SMITHING) < SMITHING_LEVEL)
            return steps(say(id, "Not yet. Business is taking a bit longer than planned to get up to speed. You should practice your Smithing in the mean time and come back to see us later."),
                    box("You need level 10 Smithing to start the next task."), END);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                say(id, "I do, actually, and I bet it would be right up your street. But before I let you loose on our customers, I have some very specific rules."),
                me("I'm listening."),
                say(id, "You must smith the items yourself; I don't want you heading to the Grand Exchange or buying them from other people."),
                say(id, "We need to guarantee a top-quality service, and that means only selling products made by our own hands. Do you understand?"),
                me("Make all the times myself. Got it."),
                say(id, "Now, are you ready for your first order?"),
                accept(p, KEY, "Doric's Task I (miniquest)",
                        steps(say(id, "Aksel at the Artisans' Workshop has made a special request. If you can make an iron full helm +1 and deliver it to him, he will reward you for your time."),
                                act(() -> {
                                    q.refreshGuide(p);
                                    return handList(p, id, true);
                                })),
                        steps(say(id, "Oh, well if you change your mind let me know."), END)),
                END);
    }

    private List<Step> progress(Player p, int id) {
        List<Step> lines = new ArrayList<Step>();
        lines.add(say(id, "Aksel at the Artisans' Workshop has made a special request. If you can make an iron full helm +1 and deliver it to him, he will reward you for your time."));
        lines.add(me("I'll start working on it right away!"));
        if (!Native950QuestExchange.owns(p, TASK_LIST)) {
            lines.add(me("I lost an item you gave me."));
            lines.add(act(() -> handList(p, id, false)));
        }
        lines.add(END);
        return lines;
    }

    private List<Step> handList(Player p, int id, boolean first) {
        if (Native950QuestExchange.owns(p, TASK_LIST)) return steps(END);
        String noRoom = first
                ? "If you want a note with the details, you'll need some space in your inventory."
                : "You don't have any space to hold it, though. Come back to me once you have room.";
        if (!p.getInventory().hasFreeSlots()) return steps(say(id, noRoom), END);
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(TASK_LIST, 1)},
                () -> q.word(p),
                () -> q.valid(p) && q.stage(p) >= STARTED && q.stage(p) < COMPLETE
                        && !Native950QuestExchange.owns(p, TASK_LIST) && p.getInventory().hasFreeSlots(),
                () -> { });
        if (!ok) return steps(say(id, noRoom), END);
        if (first) return steps(item(TASK_LIST, "Doric gives you a task list."), END);
        return steps(item(TASK_LIST, "Doric gives you a task list."),
                say(id, "Thankfully, one of our workers found it. Be more careful next time."), END);
    }

    void aksel(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> akselScript(p, n.getId()), guard);
    }

    private List<Step> akselScript(Player p, int id) {
        if (Native950QuestRewards.owed(p, q))
            return steps(say(id, "Here you go then."), perform(() -> q.claimReward(p)), END);
        int s = q.stage(p);
        if (s >= COMPLETE)
            return steps(say(id, "That iron full helm was excellent work. I have nothing else for you just now."), END);
        return steps(say(id, "Ah, it's good to see you again. Do you have the iron full helm +1 I asked for?"),
                act(() -> helmAnswer(p, id)));
    }

    private List<Step> helmAnswer(Player p, int id) {
        boolean held = backpack(p, HELM_PLUS);
        if (q.stage(p) == READY && Native950QuestExchange.ordinaryHeld(p, HELM_PLUS, 1))
            return steps(
                    me("Yes I have it right here."),
                    say(id, "Excellent work there; just exquisite."),
                    me("No problem."),
                    me("Can I have my reward now? Doric said you'd have something."),
                    say(id, "Here you go then."),
                    perform(() -> {
                        if (!q.finish(p)) p.sendMessage("Aksel can't take that helm right now.");
                    }),
                    END);
        if (q.stage(p) == STARTED && held)
            return steps(
                    me("Yes I have it right here."),
                    say(id, "Are you sure this was made by Doric & Son? It doesn't look that impressive. Can you guarantee this is the top quality product promised to me?"),
                    box("You still need to make the following:<br>iron full helm +1: 1"),
                    END);
        return steps(
                me("Err...no, I forgot. I'll get it now."),
                say(id, "Good, remember: I need an iron full helm +1."),
                END);
    }

    void readList(Player p) {
        start(p, () -> steps(
                box("DORIC & SON ORDER FORM<br>Customer: Aksel (Artisan's Workshop)<br>Items required: 1 iron full helm +1"),
                END), () -> backpack(p, TASK_LIST));
    }
}
