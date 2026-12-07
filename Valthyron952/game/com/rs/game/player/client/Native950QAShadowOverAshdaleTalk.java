package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QAShadowOverAshdale.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** A Shadow over Ashdale - Gudrik / Lucy (wiki Quick guide). */
final class Native950QAShadowOverAshdaleTalk {
    private final Native950QAShadowOverAshdale q;

    Native950QAShadowOverAshdaleTalk(Native950QAShadowOverAshdale q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void travel(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == STARTED || s == ISLAND || (s >= VICTORY && s < COMPLETE) || s >= COMPLETE) {
            start(p, () -> steps(
                    say(GUDRIK, "Ready for Ashdale?"),
                    menu("Select an Option", labels("Travel to Ashdale.", "Not now."),
                            steps(me("Travel to Ashdale."),
                                    perform(() -> {
                                        if (q.at(p, STARTED)) q.advance(p, STARTED, ISLAND);
                                        p.setNextWorldTile(ASHDALE_LAND);
                                        p.sendMessage("You arrive at Ashdale under cover of night...");
                                    }), END),
                            steps(me("Not now."), END)),
                    END), guard);
        } else {
            start(p, () -> steps(say(GUDRIK, "You're already investigating. Godspeed."), END), guard);
        }
    }

    void gudrik(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> gudrikStart(p), guard);
        else if (s == STARTED) start(p, () -> steps(
                say(GUDRIK, "The supply ships come back full. Ashdale is deserted - an evil aura hangs over it."),
                say(GUDRIK, "Speak to me again when you're ready to travel by night."), END), guard);
        else if (s == VICTORY) start(p, () -> gudrikFinish(p), guard);
        else if (s >= COMPLETE) start(p, () -> gudrikPost(p), guard);
        else start(p, () -> steps(say(GUDRIK, "Find out what's wrong with Ashdale. Use Travel to Ashdale when you need the boat."), END), guard);
    }

    private List<Step> gudrikStart(Player p) {
        return steps(
                say(GUDRIK, "Friend! The ships ferrying supplies to Ashdale return with cargo still aboard."),
                say(GUDRIK, "The island looks deserted. I'm too old to investigate - will you go?"),
                menu("Select an Option", labels("I'll help.", "Not interested."),
                        steps(me("I'll help."),
                                accept(p, KEY, "A Shadow over Ashdale",
                                        steps(say(GUDRIK, "Thank you. Talk to me again and we'll sail by night."), END),
                                        steps(me("On second thought..."), say(GUDRIK, "Ashdale needs someone."), END))),
                        steps(me("Not interested."), say(GUDRIK, "If you change your mind, I'll be here."), END)),
                END);
    }

    private List<Step> gudrikFinish(Player p) {
        return steps(
                me("I defeated Agoroth and freed Ashdale's people."),
                say(GUDRIK, "Crassians... beneath the island! You've done Port Sarim - and Ashdale - a great service."),
                menu("Select an Option", labels("Ask for a reward.", "Just glad to help."),
                        steps(me("Ask for a reward."),
                                say(GUDRIK, "You'll need seven free backpack spaces."),
                                perform(() -> Native950QuestRewards.complete(p, q, VICTORY, q.questFlags(p), REWARD, () -> q.at(p, VICTORY))),
                                END),
                        steps(me("Just glad to help."),
                                say(GUDRIK, "All the same - take your due."),
                                perform(() -> Native950QuestRewards.complete(p, q, VICTORY, q.questFlags(p), REWARD, () -> q.at(p, VICTORY))),
                                END)),
                END);
    }

    private List<Step> gudrikPost(Player p) {
        List<String> opts = new java.util.ArrayList<String>();
        if (Native950QuestRewards.owed(p, q)) opts.add("Collect quest reward.");
        if (!q.flag(p, CHESTS_CLAIMED) && !(q.flag(p, CHEST1) && q.flag(p, CHEST2) && q.flag(p, CHEST3)))
            opts.add("Claim missed chest loot.");
        opts.add("Travel to Ashdale.");
        opts.add("Goodbye.");
        String[] labels = opts.toArray(new String[0]);
        @SuppressWarnings("unchecked")
        List<Step>[] branches = new List[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final String lab = labels[i];
            if (lab.startsWith("Collect")) {
                branches[i] = steps(me(lab), perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
            } else if (lab.startsWith("Claim")) {
                branches[i] = steps(me(lab), perform(() -> claimChests(p)), END);
            } else if (lab.startsWith("Travel")) {
                branches[i] = steps(me(lab), perform(() -> {
                    p.setNextWorldTile(ASHDALE_LAND);
                    p.sendMessage("You sail to Ashdale.");
                }), END);
            } else {
                branches[i] = steps(me(lab), END);
            }
        }
        return steps(say(GUDRIK, "Ashdale owes you its dawn."),
                menu("Select an Option", labels, branches), END);
    }

    private void claimChests(Player p) {
        if (q.flag(p, CHESTS_CLAIMED)) { p.sendMessage("You already claimed the chest loot."); return; }
        if (q.flag(p, CHEST1) && q.flag(p, CHEST2) && q.flag(p, CHEST3)) {
            p.sendMessage("You already looted every chest during the quest.");
            q.addFlag(p, CHESTS_CLAIMED);
            return;
        }
        if (p.getInventory().getFreeSlots() < 6) { p.sendMessage("You need inventory space for the chest rewards."); return; }
        // 757 coins, 4 sapphires, 1 emerald total - grant missing portion as the full set if none looted
        p.getInventory().addItem(new Item(COINS, 757));
        p.getInventory().addItem(new Item(SAPPHIRE, 4));
        p.getInventory().addItem(new Item(EMERALD, 1));
        q.setFlags(p, q.questFlags(p) | CHEST1 | CHEST2 | CHEST3 | CHESTS_CLAIMED);
        p.sendMessage("Gudrik hands you the treasure from the Ashdale chests.");
    }

    void lucy(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == ISLAND) start(p, () -> lucyIntro(p), guard);
        else if (s == LUCY) start(p, () -> steps(
                say(LUCY_NPC, "The storm drain behind the house - that should get you under the island."), END), guard);
        else if (s == VICTORY) start(p, () -> lucyVictory(p), guard);
        else if (s >= COMPLETE) start(p, () -> steps(
                say(LUCY_NPC, "Thank you for saving us!"), END), guard);
        else start(p, () -> steps(say(LUCY_NPC, "Please - find the others!"), END), guard);
    }

    private List<Step> lucyIntro(Player p) {
        return steps(
                say(LUCY_NPC, "Who-? Oh! Thank the gods. Horrible creatures took everyone!"),
                say(LUCY_NPC, "I hid in the attic. They dragged people under the island, I think."),
                menu("Select an Option", labels("How do I get under the island?", "Stay hidden."),
                        steps(me("How do I get under the island?"),
                                say(LUCY_NPC, "The sewers - storm drain just west of here."),
                                perform(() -> { if (q.at(p, ISLAND)) q.advance(p, ISLAND, LUCY); }), END),
                        steps(me("Stay hidden."), say(LUCY_NPC, "I will. Please hurry."),
                                perform(() -> { if (q.at(p, ISLAND)) q.advance(p, ISLAND, LUCY); }), END)),
                END);
    }

    private List<Step> lucyVictory(Player p) {
        return steps(
                say(LUCY_NPC, "You did it! The sun's out - everyone's free!"),
                menu("Select an Option", labels("Return to Port Sarim.", "I'll look around first."),
                        steps(me("Return to Port Sarim."),
                                perform(() -> {
                                    p.setNextWorldTile(GUDRIK_TILE);
                                    p.sendMessage("Lucy sees you back to Gudrik.");
                                }),
                                say(GUDRIK, "Welcome back. Tell me everything - and ask for your reward when ready."), END),
                        steps(me("I'll look around first."), say(LUCY_NPC, "Take your time. Speak to me when you want to leave."), END)),
                END);
    }
}
