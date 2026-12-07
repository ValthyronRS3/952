package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QDoricsTaskIV.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Doric's Task IV - Doric's offer and Suak at the Artisans' Workshop, from Transcript:Doric's Task IV. */
final class Native950QDoricsTaskIVTalk {
    private final Native950QDoricsTaskIV q;

    Native950QDoricsTaskIVTalk(Native950QDoricsTaskIV q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void doric(Player p, NPC n) {
        start(p, () -> doricScript(p, n.getId()), near(p, n));
    }

    private List<Step> doricScript(Player p, int id) {
        if (Native950QuestRewards.owed(p, q))
            return steps(say(id, "You still have a reward to collect from Suak at the Artisans' Workshop."), END);
        int s = q.stage(p);
        if (s == STARTED || s == READY) return progress(p, id);
        if (s >= COMPLETE)
            return steps(say(id, "Business is picking up. I'll have more work when you're ready."), END);
        if (p.getSkills().getLevelForXp(Skills.SMITHING) < SMITHING_LEVEL)
            return steps(say(id, "Not yet. Business is taking a bit longer than planned to get up to speed. You should practice your Smithing in the mean time and come back to see us later."),
                    box("You need level 40 Smithing to start the next task."), END);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                say(id, "You might think being a smith is all fun and games, but there's a serious side to the business."),
                say(id, "You see, one of the tasks we have is designing the burial armour of dwarves who have passed on."),
                say(id, "I would like you, as our business partner, to visit the Artisans' Workshop and learn the art of creating this armour."),
                say(id, "We create the weapons with which wars are waged; I think it's vital for every smith to understand what that means."),
                me("I understand."),
                say(id, "I'd like you to head to the Artisans' Workshop and practice the art of creating burial armour. What do you say?"),
                accept(p, KEY, "Doric's Task IV (miniquest)",
                        steps(say(id, "I'm glad. If you make a set of adamant burial armour you'll be rewarded for your time and hopefully you'll learn a deeper lesson in the process."),
                                say(id, "The dwarven smith Suak at the Artisans' Workshop will be able to answer any other questions you have. I'll see you soon."),
                                act(() -> {
                                    q.refreshGuide(p);
                                    return handList(p, id, true);
                                })),
                        steps(say(id, "Oh, well if you change your mind let me know."), END)),
                END);
    }

    private List<Step> progress(Player p, int id) {
        List<Step> lines = new ArrayList<Step>();
        lines.add(say(id, "Have you forgotten? Head to the Artisans' Workshop and smith an adamant burial set there, then talk to the dwarven smith Suak near the burial anvils."));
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

    void suak(Player p, NPC n) {
        start(p, () -> suakScript(p, n.getId()), near(p, n));
    }

    private List<Step> suakScript(Player p, int id) {
        if (Native950QuestRewards.owed(p, q))
            return steps(say(id, "You're good. Come back when you want to honour dead and learn to smith."),
                    perform(() -> q.claimReward(p)), END);
        int s = q.stage(p);
        if (s >= COMPLETE)
            return steps(say(id, "You're good. Come back when you want to honour dead and learn to smith."), END);
        if (s == READY) return finishTalk(p, id);
        return beforeTalk(p, id);
    }

    private List<Step> beforeTalk(Player p, int id) {
        return steps(
                me("Hey, what's going on here?"),
                say(id, "You make burial armour for fallen ancestors."),
                me("Actually that's why Doric sent me here. To help you with making burial armours."),
                say(id, "Doric a good man. But less talk. More smithing.<br>You still need to make an adamant burial armour set."),
                menu("Select an Option", labels(
                        "What is burial armour?",
                        "How can I make burial armour?",
                        "Tell me more about yourself.",
                        "What's up with the suits of armour?",
                        "What do I get from this?"),
                        steps(me("What is burial armour?"),
                                say(id, "Dead dwarves need armour for afterlife work. You make it. They take it."), END),
                        howTo(p, id),
                        steps(me("Tell me more about yourself."),
                                say(id, "Suak smith. Suak teach. Suak talk little."), END),
                        steps(me("What's up with the suits of armour?"),
                                say(id, "Ancestors visit when burial set is done. Then they leave with armour."), END),
                        steps(me("What do I get from this?"),
                                say(id, "Respect. Experience. Honour for dead."), END)));
    }

    private List<Step> howTo(Player p, int id) {
        return steps(
                me("How can I make burial armour?"),
                say(id, "You smith full set of adamant armour (or better). Helm, body, legs, gauntlets and boots."),
                say(id, "Then you upgrade each piece until it is best."),
                say(id, "Then smith them into burial armour set at burial anvil."),
                say(id, "It is simple."),
                say(id, "But slow."),
                say(id, "Like wife of Suak!"),
                say(id, "Or you are lazy. You buy fully upgraded armour. You smith burial armour set."),
                say(id, "Suak does not like the lazy smith."),
                END);
    }

    private List<Step> finishTalk(Player p, int id) {
        return steps(
                me("Hey, what's going on here?"),
                say(id, "You make burial armour for fallen ancestors."),
                me("I've made the burial armour set you wanted, Suak."),
                say(id, "You're good. Come back when you want to honour dead and learn to smith."),
                perform(() -> {
                    if (!q.finish(p)) p.sendMessage("Suak can't reward you right now.");
                }),
                END);
    }

    void readList(Player p) {
        start(p, () -> steps(
                box("DORIC & SON ORDER FORM<br>Customer: Suak (Artisans' Workshop)<br>Items required: 1 adamant burial set"),
                END), () -> backpack(p, TASK_LIST));
    }
}
