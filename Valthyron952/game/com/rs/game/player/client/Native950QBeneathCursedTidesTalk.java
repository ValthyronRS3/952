package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QBeneathCursedTides.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Beneath Cursed Tides - Myrtle, Vannaka, tutors, fish, Terrova, Hector. */
final class Native950QBeneathCursedTidesTalk {
    private final Native950QBeneathCursedTides q;

    Native950QBeneathCursedTidesTalk(Native950QBeneathCursedTides q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void myrtle(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> myrtleStart(p), guard);
        else if (s == STARTED) start(p, () -> steps(
                say(MYRTLE, "Have you spoken to Vannaka yet? He's south of Edgeville bank."), END), guard);
        else if (s == VANNAKA) start(p, () -> myrtleAfterVannaka(p), guard);
        else if (s == READY || s == SURFACE) start(p, () -> myrtleDiveOrFinish(p, n), guard);
        else if (s >= SHOWDOWN && s < COMPLETE) start(p, () -> myrtleDiveOrFinish(p, n), guard);
        else if (s >= COMPLETE) start(p, () -> myrtlePost(p), guard);
        else if (s >= DIVED && s < SURFACE) start(p, () -> steps(
                say(MYRTLE_DIVE, "I'll wait up here. Break that curse!"),
                menu("Select an Option", labels("Dive again.", "Stay on the surface."),
                        steps(me("Dive again."), perform(() -> p.setNextWorldTile(UNDER_START)), END),
                        steps(me("Stay on the surface."), END)), END), guard);
        else start(p, () -> steps(say(MYRTLE, "Find me at Mudskipper Point when you're ready to dive."), END), guard);
    }

    private List<Step> myrtleStart(Player p) {
        return steps(
                say(MYRTLE, "My mentor Terrova vanished with Tutorial Island. I'm terrified of deep water - will you help?"),
                menu("Select an Option", labels("I'll help.", "Not interested."),
                        steps(me("I'll help."),
                                accept(p, KEY, "Beneath Cursed Tides",
                                        steps(say(MYRTLE, "Talk to Vannaka near Edgeville. He taught combat on the island."), END),
                                        steps(me("On second thought..."), say(MYRTLE, "Please reconsider."), END))),
                        steps(me("Not interested."), say(MYRTLE, "Then Terrova remains lost..."), END)),
                END);
    }

    private List<Step> myrtleAfterVannaka(Player p) {
        return steps(
                say(MYRTLE, "Vannaka will meet us at Mudskipper Point. What's the plan then?"),
                menu("Select an Option", labels("What's the plan then?", "How do I get to Mudskipper Point?"),
                        steps(me("What's the plan then?"),
                                say(MYRTLE, "We dive, break the curse, and save the tutors."),
                                perform(() -> { if (q.at(p, VANNAKA)) q.advance(p, VANNAKA, READY); }),
                                say(MYRTLE, "Meet me at Mudskipper Point - fairy ring AIQ, or south of Port Sarim."), END),
                        steps(me("How do I get to Mudskipper Point?"),
                                say(MYRTLE, "Fairy ring AIQ is fastest. Or run south from the Port Sarim lodestone."),
                                perform(() -> { if (q.at(p, VANNAKA)) q.advance(p, VANNAKA, READY); }), END)),
                END);
    }

    private List<Step> myrtleDiveOrFinish(Player p, NPC n) {
        int s = q.stage(p);
        if (s == SURFACE || s == SHOWDOWN) {
            return steps(
                    say(MYRTLE_DIVE, "You did it! The tutors are free - take these rewards."),
                    perform(() -> {
                        if (q.at(p, SHOWDOWN)) q.advance(p, SHOWDOWN, SURFACE);
                        Native950QuestRewards.complete(p, q, SURFACE, q.questFlags(p), REWARD, () -> q.at(p, SURFACE));
                    }),
                    END);
        }
        return steps(
                say(MYRTLE_DIVE, "Ready to dive to the sunken island? Unequip weapons and dismiss followers."),
                menu("Select an Option", labels("Sounds perfect, let's do this!", "Not yet."),
                        steps(me("Sounds perfect, let's do this!"),
                                menu("Diving method", labels("Underwater breathing spell.", "Diving apparatus.", "Fishbowl helmet."),
                                        steps(me("Underwater breathing spell."), perform(() -> dive(p)), END),
                                        steps(me("Diving apparatus."), perform(() -> dive(p)), END),
                                        steps(me("Fishbowl helmet."), perform(() -> dive(p)), END)), END),
                        steps(me("Not yet."), END)),
                END);
    }

    private void dive(Player p) {
        if (Native950Familiars.current(p) != null) {
            p.sendMessage("Dismiss your follower before diving.");
            return;
        }
        if (q.at(p, READY)) q.advance(p, READY, DIVED);
        p.setNextWorldTile(UNDER_START);
        p.sendMessage("You dive beneath the cursed tides to sunken Tutorial Island.");
    }

    private List<Step> myrtlePost(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(MYRTLE, "Collect your reward when you have backpack space."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(say(MYRTLE, "The tutors are starting fresh. Visit the Giant Oyster monthly for a treat!"), END);
    }

    void vannaka(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == STARTED) start(p, () -> steps(
                say(VANNAKA_Q, "Tutorial Island... I left before it sank. Myrtle's plan needs a combat instructor."),
                menu("Select an Option", labels("Talk about Beneath Cursed Tides.", "Never mind."),
                        steps(me("Talk about Beneath Cursed Tides."),
                                say(VANNAKA_Q, "I'll meet you both at Mudskipper Point."),
                                perform(() -> { if (q.at(p, STARTED)) q.advance(p, STARTED, VANNAKA); }), END),
                        steps(me("Never mind."), END)), END), guard);
        else if (s == SMITH || s == COMBAT) start(p, () -> vannakaCombat(p), guard);
        else start(p, () -> steps(say(VANNAKA_Q, "Keep moving. Break that curse."), END), guard);
    }

    private List<Step> vannakaCombat(Player p) {
        return steps(
                say(VANNAKA_ISLAND, "You can wield a two-handed sword in one hand - just as I did."),
                menu("Select an Option", labels("Sure, I'm up for a challenge.", "Let's get on with the task."),
                        steps(me("Sure, I'm up for a challenge."),
                                say(VANNAKA_ISLAND, "Open the gate and begin combat training on the sword and shield."), END),
                        steps(me("Let's get on with the task."),
                                say(VANNAKA_ISLAND, "Open the gate and begin combat training."), END)),
                END);
    }

    void brynna(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, BOILED) && q.flag(p, BURNT) && Native950QuestExchange.owns(p, BOILED_SHRIMP)
                    && Native950QuestExchange.owns(p, BURNT_SHRIMP)) {
                return steps(
                        say(BRYNNA, "You burnt one AND boiled one? Shrimpin' ain't easy - but you've done it!"),
                        perform(() -> {
                            p.getInventory().deleteItem(BOILED_SHRIMP, 1);
                            p.getInventory().deleteItem(BURNT_SHRIMP, 1);
                            if (q.at(p, DIVED)) q.advance(p, DIVED, SURVIVAL);
                            p.setNextWorldTile(CHEF_TILE);
                            p.sendMessage("Brynna sends you west toward the Master Chef.");
                        }), END);
            }
            if (q.flag(p, BOILED) && !q.flag(p, BURNT)) {
                return steps(say(BRYNNA, "You didn't burn any? Bring me a burnt shrimp AND a boiled shrimp."), END);
            }
            return steps(
                    say(BRYNNA, "Catch shrimp with your bare hands, cut seaweed, chop a dead tree, push the boulder, then cook on the steam vent."),
                    END);
        }, guard);
    }

    void chef(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, TASTY) && salad(q.questFlags(p)) >= 3) {
                return steps(
                        say(CHEF_NPC, "Perfect salad! Head north and climb down to the mines."),
                        perform(() -> {
                            if (q.at(p, SURVIVAL)) q.advance(p, SURVIVAL, CHEF);
                            p.setNextWorldTile(MINE_TILE);
                        }), END);
            }
            if (!q.flag(p, MUSIC)) {
                return steps(
                        say(CHEF_NPC, "A jellyfish guards my tasty seaweed. Take my music box - play it: second, third, then first handle."),
                        perform(() -> q.give(p, MUSIC_BOX, "You receive Levs music box.")), END);
            }
            if (!q.flag(p, TASTY)) {
                return steps(say(CHEF_NPC, "Gather the tasty seaweed, then Prepare it on my large table - three recipes."), END);
            }
            return steps(say(CHEF_NPC, "Match the tastes on the large table. Three courses!"), END);
        }, guard);
    }

    void jelly(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(JELLY, "*wobble*"),
                say(JELLY, "Play music for me..."), END), guard);
    }

    void miner(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, KNIFE)) {
                return steps(
                        say(MINER, "A fine bronzish butter knife! East to Vannaka for combat training."),
                        perform(() -> {
                            if (q.at(p, CHEF)) q.advance(p, CHEF, SMITH);
                            p.setNextWorldTile(COMBAT_TILE);
                        }), END);
            }
            return steps(
                    say(MINER, "Mine soggy copper and tin, seal the furnace, pump, light it, take the bar, then smith a bronze butter knife on the anvil."),
                    menu("Select an Option", labels("Sure, I'm up for a challenge.", "Let's get on with the task."),
                            steps(me("Sure, I'm up for a challenge."), END),
                            steps(me("Let's get on with the task."), END)), END);
        }, guard);
    }

    void advisor(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, VAULT)) {
                return steps(
                        say(ADVISOR, "The vault is open! Onward to Brother Brace at the chapel."),
                        perform(() -> {
                            if (q.at(p, COMBAT)) q.advance(p, COMBAT, BANK);
                            p.setNextWorldTile(CHURCH_TILE);
                        }), END);
            }
            return steps(
                    say(ADVISOR, "The banker died with the PIN. Read the memo, diary, and calendar - then Perform heist on the vault."),
                    END);
        }, guard);
    }

    void brace(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, BOOK) || Native950QuestExchange.owns(p, PRAYER_BOOK)) {
                if (Native950QuestExchange.owns(p, PRAYER_BOOK)) {
                    return steps(
                            me("I found your prayer book."),
                            say(BRACE_NPC, "It held the key all along! Speak with Wizard Terrova to the south."),
                            perform(() -> {
                                p.getInventory().deleteItem(PRAYER_BOOK, 1);
                                q.addFlag(p, BOOK);
                                if (q.at(p, BANK)) q.advance(p, BANK, BRACE);
                                p.setNextWorldTile(MAGIC_TILE);
                            }), END);
                }
            }
            if (!q.flag(p, LIST_READ) && !Native950QuestExchange.owns(p, FRIEND_LIST)) {
                return steps(
                        say(BRACE_NPC, "I've lost my prayer book. Take my friend list - ask the fish."),
                        perform(() -> q.give(p, FRIEND_LIST, "You receive a friend list.")), END);
            }
            return steps(say(BRACE_NPC, "Ask every fish friend. One will slip and tell you where the book is."), END);
        }, guard);
    }

    void fish(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        // One of five fish gives the hint; use npc id to pick scenery
        int hint = (n.getId() - FISH_A); // 0..4
        String[] places = {"behind the anchor", "behind the sunken cannon", "behind the coral east of the church",
                "near the bank doors", "under the chapel pews"};
        String place = places[Math.max(0, Math.min(places.length - 1, hint))];
        boolean snitch = hint == 2; // coral fish always snitches for determinism
        start(p, () -> {
            if (!snitch) {
                return steps(say(n.getId(), "Who, me? I didn't see anything..."), END);
            }
            p.getTemporaryAttributtes().put(ATTR_HINT, place);
            return steps(
                    say(n.getId(), "Alright, alright! I saw the book " + place + "!"),
                    perform(() -> p.sendMessage("Search the " + place.replace("behind the ", "").replace("near the ", "") + ".")),
                    END);
        }, guard);
    }

    void terrova(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> {
            if (q.flag(p, CHICKEN)) {
                return steps(
                        say(TERROVA, "Competent magic - wait, who's that?!"),
                        say(HECTOR, "I am Hector Vivian! Vannaka was the last piece of my curse!"),
                        say(MYRTLE_DIVE, "Not while I channel against you!"),
                        perform(() -> {
                            if (q.at(p, BRACE)) q.advance(p, BRACE, MAGIC);
                            p.setNextWorldTile(SHOW_TILE);
                            p.getTemporaryAttributtes().put(ATTR_CHANNEL, 0);
                            p.getTemporaryAttributtes().put(ATTR_REPEL, 0);
                            p.sendMessage("Channel Myrtle's spell, Repel Crassians, then Finish Hector.");
                        }), END);
            }
            return steps(
                    say(TERROVA, "Cast a wind spell on my chickens - Attack one to bubble it."),
                    menu("Select an Option", labels("I certainly am.", "Can you give me some runes?"),
                            steps(me("I certainly am."), END),
                            steps(me("Can you give me some runes?"),
                                    say(TERROVA, "Just click the chicken - the spell is guided."), END)), END);
        }, guard);
    }

    void hector(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(
                say(HECTOR, "You meddling adventurers won't stop my curse!"),
                END), guard);
    }
}
