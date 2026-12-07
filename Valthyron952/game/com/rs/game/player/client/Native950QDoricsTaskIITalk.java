package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QDoricsTaskII.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Doric's Task II - Doric, Denulth and the cannon repair, from Transcript:Doric's Task II. */
final class Native950QDoricsTaskIITalk {
    private final Native950QDoricsTaskII q;

    Native950QDoricsTaskIITalk(Native950QDoricsTaskII q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void doric(Player p, NPC n) {
        start(p, () -> doricScript(p, n.getId()), near(p, n));
    }

    private List<Step> doricScript(Player p, int id) {
        if (Native950QuestRewards.owed(p, q))
            return steps(say(id, "You still have a reward to collect from Commander Denulth."), END);
        int s = q.stage(p);
        if (s == AFTER_CHAINS) return teach(p, id);
        if (s == TAUGHT) return taughtRemind(p, id);
        if (s == HAVE_PART) return steps(box("Following Doric's instructions, you've smithed a cannon barrel part. You need to take it to Commander Denulth in Burthorpe."), END);
        if (s == STARTED) return progress(p, id);
        if (s >= COMPLETE) return steps(say(id, "Business is picking up. I'll have more work when you're ready."), END);
        if (p.getSkills().getLevelForXp(Skills.SMITHING) < SMITHING_LEVEL)
            return steps(say(id, "Not yet. Business is taking a bit longer than planned to get up to speed. You should practice your Smithing in the mean time and come back to see us later."),
                    box("You need level 20 Smithing to start the next task."), END);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                say(id, "How would you like to help Burthorpe take the fight to the trolls and stop them killing any more innocents?"),
                accept(p, KEY, "Doric's Task II (miniquest)",
                        steps(say(id, "That's the attitude to have! I know you have history with them so I thought who better than you?"),
                                me("So, what do I need to do?"),
                                say(id, "Commander Denulth is looking to lead another assault on the trolls to drive them back from Burthorpe."),
                                say(id, "The Commander has asked us to provide some equipment that his troops need: 2 steel chainbodies."),
                                me("I can do that."),
                                say(id, "Good. If you do well, Commander Denulth will consider setting up a regular order with us."),
                                act(() -> {
                                    q.refreshGuide(p);
                                    return handList(p, id, true);
                                })),
                        steps(say(id, "Oh, well if you change your mind let me know."), END)),
                END);
    }

    private List<Step> progress(Player p, int id) {
        List<Step> lines = new ArrayList<Step>();
        lines.add(say(id, "Commander Denulth is looking to lead another assault on the trolls to drive them back from Burthorpe."));
        lines.add(say(id, "The Commander has asked us to provide some equipment that his troops need: 2 steel chainbodies."));
        lines.add(me("I'll start working on it right away!"));
        if (!Native950QuestExchange.owns(p, TASK_LIST)) {
            lines.add(me("I lost an item you gave me."));
            lines.add(act(() -> handList(p, id, false)));
        }
        lines.add(END);
        return lines;
    }

    private List<Step> teach(Player p, int id) {
        return steps(
                me("Doric, do you know how to repair a cannon barrel?"),
                say(id, "Aye, with 2 bronze bars and an anvil I can't see any problem with fixing one up."),
                me("Good, because we need to fix one up for Denulth right away. Can you show me how?"),
                say(id, "Of course I can, my little apprentice."),
                box("Doric quickly shows you the technique for repairing a cannon."),
                perform(() -> q.advanceTo(p, TAUGHT)),
                say(id, "And that's how you fix one up. Make sure to use my anvil, though, as it's designed especially to deal with these unusual orders."),
                me("Thanks, Doric."),
                END);
    }

    private List<Step> taughtRemind(Player p, int id) {
        if (backpack(p, CANNON_PART))
            return steps(box("Following Doric's instructions, you've smithed a cannon barrel part. You need to take it to Commander Denulth in Burthorpe."), END);
        return steps(
                me("Doric, do you know how to repair a cannon barrel?"),
                say(id, "Aye, with 2 bronze bars and an anvil I can't see any problem with fixing one up."),
                me("Good, because we need to fix one up for Denulth right away. Can you show me how?"),
                say(id, "Of course I can, my little apprentice."),
                box("Doric quickly shows you the technique for repairing a cannon."),
                say(id, "And that's how you fix one up. Make sure to use my anvil, though, as it's designed especially to deal with these unusual orders."),
                me("Thanks, Doric."),
                END);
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

    void denulth(Player p, NPC n) {
        start(p, () -> denulthScript(p, n.getId()), near(p, n));
    }

    private List<Step> denulthScript(Player p, int id) {
        if (Native950QuestRewards.owed(p, q))
            return steps(say(id, "Thank you for your assistance with the trolls. We can finally work on driving them away from town again. Take this as a reward."),
                    perform(() -> q.claimReward(p)), END);
        int s = q.stage(p);
        if (s >= COMPLETE)
            return steps(say(id, "Thank you for your assistance with the trolls. We can finally work on driving them away from town again."), END);
        if (s == HAVE_PART && q.repaired(p))
            return steps(say(id, "Thank you for your assistance with the trolls. We can finally work on driving them away from town again. Take this as a reward."),
                    perform(() -> {
                        if (!q.finish(p)) p.sendMessage("Denulth can't reward you right now.");
                    }), END);
        if (s == HAVE_PART || s == TAUGHT)
            return partTalk(p, id);
        if (s == AFTER_CHAINS)
            return steps(say(id, "Yes, the cannon on the roof of Burthorpe castle west of here needs repairing. Talk to Doric. He'll know how to fix it."),
                    me("I'll ask him right away."), END);
        return chainTalk(p, id);
    }

    private List<Step> chainTalk(Player p, int id) {
        return steps(say(id, "You have my armour? Hand it over, let me look at it."),
                act(() -> chainAnswer(p, id)));
    }

    private List<Step> chainAnswer(Player p, int id) {
        int held = countOrdinary(p, STEEL_CHAINBODY);
        if (q.stage(p) == STARTED && q.smithCount(p) >= 2 && Native950QuestExchange.ordinaryHeld(p, STEEL_CHAINBODY, 2))
            return steps(
                    me("Yes, I have them here."),
                    say(id, "Perfect! I'll get one of the men to distribute these to the troops and we'll drive those trolls back."),
                    say(id, "You can tell Doric he has an order from me."),
                    perform(() -> {
                        if (!q.deliverChains(p)) p.sendMessage("Denulth can't take those chainbodies right now.");
                    }),
                    say(GUARD, "Commander! We've got a problem! The trolls took out one of our cannons."),
                    say(id, "This is all we need! Without the cannon, we don't have the cover we need to advance on their position."),
                    say(GUARD, "What should I do? The barrel's ruined."),
                    say(id, "Nothing. Go back to your post."),
                    say(GUARD, "Yes, Commander."),
                    say(id, "For you however...I have another task."),
                    say(id, "We need the cannon barrel repaired. Head back to Doric. He'll know how to fix it."),
                    me("I'll see what I can do."),
                    END);
        if (held > 0)
            return steps(
                    me("Yes, I have them here."),
                    say(id, "What's this? We're fighting trolls here! Come back when you have some you've made yourself."),
                    box("You still need to make the following:<br>steel chainbodies: 2"),
                    END);
        return steps(
                me("Nope, I forgot to bring them with me."),
                END);
    }

    private List<Step> partTalk(Player p, int id) {
        if (backpack(p, CANNON_PART) && !q.repaired(p))
            return steps(say(id, "Yes, the cannon on the roof of Burthorpe castle west of here needs repairing. Talk to Doric. He'll know how to fix it."),
                    me("Actually I have the part here."),
                    say(id, "Well, what are you waiting for? Get up to the roof of the watchtower and fix the cannon!"),
                    END);
        return steps(say(id, "Yes, the cannon on the roof of Burthorpe castle west of here needs repairing. Talk to Doric. He'll know how to fix it."),
                me("I'll ask him right away."), END);
    }

    void smithPart(Player p, WorldObject anvil) {
        if (!doricAnvil(anvil) || !q.valid(p)) return;
        int s = q.stage(p);
        if (s != TAUGHT && s != HAVE_PART) return;
        if (backpack(p, CANNON_PART)) {
            start(p, () -> steps(say(DORIC, "You already have a cannon part. We dinnae any more."), END), () -> true);
            return;
        }
        if (!Native950QuestExchange.ordinaryHeld(p, BRONZE_BAR, 2)) {
            p.sendMessage("You need 2 bronze bars in your backpack to make a cannon part.");
            return;
        }
        if (!p.getInventory().hasFreeSlots() && countOrdinary(p, BRONZE_BAR) == 2) {
            // two bars become one part: net free slot appears; still ok if exactly 2 bars fill slots
        }
        boolean ok = Native950QuestExchange.exchange(p, new Item[]{new Item(BRONZE_BAR, 2)}, new Item[]{new Item(CANNON_PART, 1)},
                () -> q.word(p),
                () -> q.valid(p) && (q.stage(p) == TAUGHT || q.stage(p) == HAVE_PART) && !backpack(p, CANNON_PART)
                        && Native950QuestExchange.ordinaryHeld(p, BRONZE_BAR, 2),
                () -> {
                    if (q.stage(p) == TAUGHT) q.set(p, HAVE_PART, 0);
                    p.getSkills().addXp(Skills.SMITHING, PART_XP);
                });
        if (!ok) {
            p.sendMessage("You need 2 bronze bars in your backpack to make a cannon part.");
            return;
        }
        p.sendMessage("You smith a cannon part on Doric's anvil.");
        q.refreshGuide(p);
    }

    void readList(Player p) {
        start(p, () -> steps(
                box("DORIC & SON ORDER FORM<br>Customer: Commander Denulth (Burthorpe)<br>Items required: 2 steel chainbodies"),
                END), () -> backpack(p, TASK_LIST));
    }
}
