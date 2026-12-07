package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QChefsAssistant.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Chef's Assistant - Head Chef, Phil/Delphie, delivery cooks. */
final class Native950QChefsAssistantTalk {
    private final Native950QChefsAssistant q;

    Native950QChefsAssistantTalk(Native950QChefsAssistant q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void headChef(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> offer(p), guard);
        else if (s >= COMPLETE) start(p, () -> post(p), guard);
        else if (s == DELIVER && q.flag(p, D_ALL)) start(p, () -> finish(p), guard);
        else if (s == DELIVER) start(p, () -> steps(
                say(HEAD_CHEF, "Still delivering? Mess Sergeant Ramsey, the Lumbridge cook, and the Jolly Boar cook."),
                END), guard);
        else if (s == MIX) {
            if (Native950QuestExchange.owns(p, CHEESECAKE)) start(p, () -> takeCake(p), guard);
            else start(p, () -> steps(
                    say(HEAD_CHEF, "Mix the cake tin - biscuits, cream cheese, pot of cream. With love and care!"), END), guard);
        } else if (s == PARTIAL) start(p, () -> checkIngredients(p), guard);
        else if (s == CHEESE || (s >= FIXED && Native950QuestExchange.owns(p, CREAM_CHEESE)))
            start(p, () -> takeCheese(p), guard);
        else if (s >= STARTED && s < CHEESE) start(p, () -> steps(
                say(HEAD_CHEF, "Phil and Delphie in Falador - south of the Party Room - make the cream cheese."),
                END), guard);
        else start(p, () -> steps(say(HEAD_CHEF, "Yes, chef?"), END), guard);
    }

    private List<Step> offer(Player p) {
        return steps(
                say(HEAD_CHEF, "You helped the Lumbridge cook with a cake, yes? I need a new recipe - cheesecake!"),
                say(HEAD_CHEF, "CAKES needs a leader. Help me perfect it?"),
                menu("Select an Option", labels("Accept Quest", "Not Right Now"),
                        steps(me("Accept Quest"),
                                accept(p, KEY, "Chef's Assistant",
                                        steps(say(HEAD_CHEF, "Yes, chef! First, cream cheese from Phil and Delphie in Falador."),
                                                perform(() -> {
                                                    q.give(p, INGREDIENTS, "The Head Chef gives you a cheesecake ingredients list.");
                                                    q.refreshGuide(p);
                                                }), END),
                                        steps(me("Changed my mind."), END))),
                        steps(me("Not Right Now"), END)),
                END);
    }

    private List<Step> takeCheese(Player p) {
        return steps(
                say(HEAD_CHEF, "Cream cheese! Perfect. Now the rest of the list - cream, biscuits, cake tin."),
                perform(() -> {
                    if (q.stage(p) < PARTIAL) q.set(p, PARTIAL, q.questFlags(p));
                    q.refreshGuide(p);
                }),
                box("You can now make biscuits and cheesecake. Keep the cream cheese for mixing."),
                END);
    }

    private List<Step> checkIngredients(Player p) {
        boolean cream = Native950QuestExchange.owns(p, CREAM);
        boolean biscuits = Native950QuestExchange.owns(p, BISCUITS);
        boolean tin = Native950QuestExchange.owns(p, CAKE_TIN);
        boolean cheese = Native950QuestExchange.owns(p, CREAM_CHEESE);
        if (cream && biscuits && tin && cheese) {
            return steps(
                    say(HEAD_CHEF, "Everything! Mix the cake tin - with love and care."),
                    perform(() -> { q.advanceTo(p, MIX); }),
                    END);
        }
        String miss = (!cheese ? "cream cheese, " : "") + (!cream ? "pot of cream, " : "")
                + (!biscuits ? "biscuits (flour+butter dough on a range), " : "") + (!tin ? "cake tin (upstairs), " : "");
        if (miss.endsWith(", ")) miss = miss.substring(0, miss.length() - 2);
        final String need = miss;
        return steps(say(HEAD_CHEF, "Still need: " + need + "."), END);
    }

    private List<Step> takeCake(Player p) {
        return steps(
                say(HEAD_CHEF, "Buttery biscuit base! Take this to the CAKES society - list inside."),
                perform(() -> {
                    q.give(p, DELIVERY_LIST, "You receive a cheesecake delivery list.");
                    if (q.stage(p) < DELIVER) q.set(p, DELIVER, q.questFlags(p));
                    q.refreshGuide(p);
                }),
                END);
    }

    private List<Step> finish(Player p) {
        return steps(
                say(HEAD_CHEF, "They liked it? Wonderful! You're a true Chef's Assistant."),
                perform(() -> {
                    Native950QuestGuide.clear(p);
                    Native950QuestRewards.complete(p, q, DELIVER, q.questFlags(p) & ~Native950QuestRewards.DELIVERED, REWARD,
                            () -> q.at(p, DELIVER) && q.flag(p, D_ALL));
                }),
                box("Quest complete! You can make cheesecakes and biscuits."),
                END);
    }

    private List<Step> post(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(HEAD_CHEF, "Your rewards!"),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        if (!q.flag(p, POST_VAR)) {
            return steps(
                    say(HEAD_CHEF, "Cook every cheesecake flavour and I'll tip you another lamp."),
                    menu("Select an Option", labels("I've cooked them all.", "Not yet."),
                            steps(me("I've cooked them all."),
                                    perform(() -> {
                                        int[] flavours = {47387, 47393, 47399, 47405, 47411, 47417};
                                        for (int id : flavours) {
                                            if (!Native950QuestExchange.owns(p, id)) {
                                                p.sendMessage("Bring one of each cheesecake flavour in your backpack.");
                                                return;
                                            }
                                        }
                                        q.addFlag(p, POST_VAR);
                                        q.give(p, POST_LAMP, "The Head Chef gives you an 8,000 Cooking XP lamp.");
                                        int left = 25;
                                        while (left-- > 0 && p.getInventory().hasFreeSlots())
                                            p.getInventory().addItem(new Item(BISCUITS, 1));
                                    }), END),
                            steps(me("Not yet."), END)),
                    END);
        }
        return steps(say(HEAD_CHEF, "Keep those cheesecakes coming, chef!"), END);
    }

    private static String ItemDefinitionsSafe(int id) {
        try { return com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getName(); }
        catch (Exception e) { return "cheesecake"; }
    }

    void philDelphie(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int speak = n.getId() == DELPHIE ? DELPHIE : PHIL;
        start(p, () -> {
            int s = q.stage(p);
            if (s < STARTED) return steps(say(speak, "Our churn's broken. Shame."), END);
            if (s >= COMPLETE) return steps(say(speak, "Cream cheese forever!"), END);
            if (s == STARTED) {
                return steps(
                        say(speak, "Cream cheese? Churn's broken - need logs and a steel bar to Repair it."),
                        perform(() -> q.advanceTo(p, MET)),
                        END);
            }
            if (s == MET) return steps(say(speak, "Repair the broken dairy churn with logs and a steel bar."), END);
            if ((s == FIXED || s == LEGACY_FIXED) && Native950QuestExchange.owns(p, CREAM_CHEESE)) {
                return steps(
                        say(speak, "That's the stuff - take it to the Head Chef!"),
                        perform(() -> q.noteCreamCheese(p)),
                        END);
            }
            if (s == FIXED || s == LEGACY_FIXED) {
                return steps(
                        say(speak, "Nice repair! Churn a bucket of milk into cream cheese."),
                        END);
            }
            if (s == CHEESE || Native950QuestExchange.owns(p, CREAM_CHEESE)) {
                return steps(say(speak, "That's the stuff - take it to the Head Chef!"), END);
            }
            return steps(say(speak, "Churn milk into cream cheese, then see the Head Chef."), END);
        }, guard);
    }

    void delivery(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int id = n.getId();
        int bit = id == RAMSEY ? D_RAMSEY : id == LUMBRIDGE_COOK ? D_LUMBY : D_JOLLY;
        String who = id == RAMSEY ? "Mess Sergeant Ramsey" : "Cook";
        start(p, () -> {
            if (q.stage(p) < DELIVER) return steps(say(id, "Busy cooking."), END);
            if (q.flag(p, bit)) return steps(say(id, "Thanks again for the cheesecake."), END);
            if (!Native950QuestExchange.owns(p, CHEESECAKE)
                    && !Native950QuestExchange.owns(p, 47389)
                    && !Native950QuestExchange.owns(p, 47391)) {
                return steps(say(id, "Bring a cheesecake (or a slice)."), END);
            }
            return steps(
                    say(id, id == RAMSEY ? "It's raw! ...wait, it's delicious." : "Odd, but delicious."),
                    perform(() -> {
                        // Prefer already-nibbled cake (wiki patch); otherwise bite a whole one into 2/3.
                        if (Native950QuestExchange.owns(p, 47391)) p.getInventory().deleteItem(47391, 1);
                        else if (Native950QuestExchange.owns(p, 47389)) {
                            p.getInventory().deleteItem(47389, 1);
                            q.give(p, 47391, null);
                        } else if (Native950QuestExchange.owns(p, CHEESECAKE)) {
                            p.getInventory().deleteItem(CHEESECAKE, 1);
                            q.give(p, 47389, null);
                        }
                        q.noteDelivery(p, bit);
                    }),
                    me("One down."),
                    END);
        }, guard);
    }
}
