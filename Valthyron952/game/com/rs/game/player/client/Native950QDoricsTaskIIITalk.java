package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QDoricsTaskIII.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Doric's Task III - Doric's offer and the Goblin Village generals, from Transcript:Doric's Task III. */
final class Native950QDoricsTaskIIITalk {
    private final Native950QDoricsTaskIII q;

    Native950QDoricsTaskIIITalk(Native950QDoricsTaskIII q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void doric(Player p, NPC n) {
        start(p, () -> doricScript(p, n.getId()), near(p, n));
    }

    private List<Step> doricScript(Player p, int id) {
        if (Native950QuestRewards.owed(p, q))
            return steps(say(id, "You still have a reward to collect from the goblin generals."), END);
        int s = q.stage(p);
        if (s == STARTED) return progress(p, id);
        if (s >= ORDERED && s < COMPLETE)
            return steps(say(id, "The generals from the Goblin Village north of here are waiting on those weapons. Don't keep a customer waiting."), END);
        if (s >= COMPLETE)
            return steps(say(id, "Business is picking up. I'll have more work when you're ready."), END);
        if (p.getSkills().getLevelForXp(Skills.SMITHING) < SMITHING_LEVEL)
            return steps(say(id, "Not yet. Business is taking a bit longer than planned to get up to speed. You should practice your Smithing in the mean time and come back to see us later."),
                    box("You need level 30 Smithing to start the next task."), END);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                say(id, "Now that you mention it I might. I've got an extra special customer you can have the pleasure of dealing with."),
                me("This sounds ominous."),
                say(id, "The generals from the Goblin Village north of here have made it known that they would like to purchase some weapons from us. Head up there and find out what they want."),
                accept(p, KEY, "Doric's Task III (miniquest)",
                        steps(say(id, "Remember - good customer service!"),
                                perform(() -> q.refreshGuide(p))),
                        steps(say(id, "Oh, well if you change your mind let me know."), END)),
                END);
    }

    private List<Step> progress(Player p, int id) {
        return steps(
                say(id, "The generals from the Goblin Village north of here have made it known that they would like to purchase some weapons from us. Head up there and find out what they want."),
                END);
    }

    void generals(Player p, NPC n) {
        start(p, () -> generalsScript(p), near(p, n));
    }

    private List<Step> generalsScript(Player p) {
        if (Native950QuestRewards.owed(p, q))
            return steps(
                    say(BENTNOZE, "Human make goblins happy so we give you useless junk as reward."),
                    perform(() -> q.claimReward(p)), END);
        int s = q.stage(p);
        if (s >= COMPLETE)
            return steps(say(BENTNOZE, "Human already make goblins happy. Go away now."), END);
        // Archaeology preamble from the transcript, then Doric's Tasks on "No."
        return steps(
                say(BENTNOZE, "You here about archaeologies?"),
                say(WARTFACE, "About our artefact collections?"),
                menu("Talk about Archaeology?", labels("Yes.", "No."),
                        steps(me("Yes."), END),
                        s == STARTED ? takeOrder(p) : delivery(p)));
    }

    private List<Step> takeOrder(Player p) {
        return steps(
                me("I hear you wanted some weapons from Doric?"),
                say(BENTNOZE, "Who Doric? Is he tasty?"),
                say(WARTFACE, "No idiot, he the little dwarf man who make the pokey weapons."),
                say(BENTNOZE, "He make the pokey weapons? How does he do that?"),
                say(WARTFACE, "He does the bash-bash with his hammer to make them. Seems silly to me, why not just kill someone and take them?"),
                me("Excuse me... I was told you might want to order some weapons."),
                say(BENTNOZE, "We do? I guess goblins could do with more things to kill people with."),
                me("What type of weapons do you want?"),
                say(WARTFACE, "Mithril!"),
                me("Mithril?"),
                say(WARTFACE, "Mithril! It's fun to say!"),
                say(BENTNOZE, "Yes, I'd like mithril longswords!"),
                say(WARTFACE, "You stupid goblin? Mithril warhammers are what we need for fighting."),
                say(BENTNOZE, "No, you want a big stabber to swing around."),
                say(WARTFACE, "Big hammer to bash people with, you mean?"),
                me("Stop arguing! What would you like to order?"),
                say(BENTNOZE, "Longswords!"),
                say(WARTFACE, "Warhammers!"),
                say(BENTNOZE, "Wartface don't know what he talking about. Let Bentnoze talk to smelly human in peace."),
                me("Enough! How about I smith a mithril longsword and a mithril warhammer to keep you both happy?"),
                say(WARTFACE, "That good plan, human. Even if Bentnoze don't know what he talking about."),
                say(BENTNOZE, "That pretty good. But make my longsword better than Wartface's warhammer."),
                say(WARTFACE, "No! Make my warhammer betterer than Bentnoze's longsword!"),
                say(BENTNOZE, "No! Make my longsword bettererer than-"),
                me("Stop squabbling you two! I'll smith a mithril longsword +1 and a mithril warhammer +1, and that's the end of it!"),
                act(() -> {
                    if (!q.takeOrder(p)) return steps(END);
                    return handList(p, true);
                }),
                END);
    }

    private List<Step> delivery(Player p) {
        List<Step> lines = new ArrayList<Step>();
        lines.add(say(BENTNOZE, "You have our weapons? Goblins getting itchy for killing."));
        if (q.bothSmithed(p)
                && Native950QuestExchange.ordinaryHeld(p, LONGSWORD_PLUS, 1)
                && Native950QuestExchange.ordinaryHeld(p, WARHAMMER_PLUS, 1)) {
            lines.add(me("Yes I have them right here."));
            lines.add(say(WARTFACE, "Human make goblins happy with their gift."));
            lines.add(me("Actually, you still have to pay?"));
            lines.add(say(BENTNOZE, "Haha, silly human. No, I remember you definitely saying these were gifts for us."));
            lines.add(me("I didn't say that! Pay up now or I'll test these weapons on your sneaky hides."));
            lines.add(say(WARTFACE, "Big human have bad attitude. Look like we not recommend Doric to other goblin clans now."));
            lines.add(me("Please don't do that."));
            lines.add(say(BENTNOZE, "So you let us keep them?"));
            lines.add(me("Okay, but surely there is something you could give me in return."));
            lines.add(say(BENTNOZE, "Human make goblins happy so we give you useless junk as reward."));
            lines.add(box("The useless junk turns out to be a book detailing some old blacksmithing techniques. You read through it quickly."));
            lines.add(perform(() -> {
                if (!q.finish(p)) p.sendMessage("The generals can't take those weapons right now.");
            }));
            lines.add(END);
            return lines;
        }
        if (Native950QuestExchange.ordinaryHeld(p, LONGSWORD_PLUS, 1)
                && Native950QuestExchange.ordinaryHeld(p, WARHAMMER_PLUS, 1)
                && !q.bothSmithed(p)) {
            lines.add(me("Yes I have them right here."));
            lines.add(say(BENTNOZE, "These don't look like the ones we wanted."));
            lines.add(say(WARTFACE, "Yeah, it doesn't look like you made at all; you probably just bought them and tried to pass them off to us."));
            lines.add(box(needLine(p)));
            lines.add(me("Okay, you rumbled me. I'll go make some now."));
            lines.add(END);
            return lines;
        }
        lines.add(me("No, but I wanted to talk about something else."));
        if (!Native950QuestExchange.owns(p, TASK_LIST)) {
            lines.add(me("I lost an item you gave me."));
            lines.add(act(() -> handList(p, false)));
        }
        lines.add(END);
        return lines;
    }

    private static String needLine(Player p) {
        Native950QDoricsTaskIII q = Native950QDoricsTaskIII.module();
        boolean sword = q != null && q.longsword(p);
        boolean hammer = q != null && q.warhammer(p);
        StringBuilder b = new StringBuilder("You still need to make the following:<br>");
        if (!sword) b.append("mithril longsword +1: 1");
        if (!sword && !hammer) b.append("<br>");
        if (!hammer) b.append("mithril warhammer +1: 1");
        if (sword && hammer) b.append("mithril longsword +1: 1<br>mithril warhammer +1: 1");
        return b.toString();
    }

    private List<Step> handList(Player p, boolean first) {
        if (Native950QuestExchange.owns(p, TASK_LIST)) return steps(END);
        String noRoom = first
                ? "If you want a note with the details, you'll need some space in your inventory."
                : "You don't have any space to hold it, though. Come back once you have room.";
        if (!p.getInventory().hasFreeSlots()) return steps(say(BENTNOZE, noRoom), END);
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(TASK_LIST, 1)},
                () -> q.word(p),
                () -> q.valid(p) && q.stage(p) == ORDERED
                        && !Native950QuestExchange.owns(p, TASK_LIST) && p.getInventory().hasFreeSlots(),
                () -> { });
        if (!ok) return steps(say(BENTNOZE, noRoom), END);
        if (first) return steps(item(TASK_LIST, "The generals give you a task list."), END);
        return steps(item(TASK_LIST, "The generals give you a task list."),
                say(BENTNOZE, "Don't lose it again, human."), END);
    }

    void readList(Player p) {
        start(p, () -> steps(
                box("DORIC & SON ORDER FORM<br>Customer: Generals Bentnoze & Wartface (Goblin Village)<br>Items required: 1 mithril longsword +1, 1 mithril warhammer +1"),
                END), () -> backpack(p, TASK_LIST));
    }
}
