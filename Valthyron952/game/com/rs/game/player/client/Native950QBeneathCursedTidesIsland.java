package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QBeneathCursedTides.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Sunken Tutorial Island interactions: survival, chef, smith, combat, bank, showdown, oyster. */
final class Native950QBeneathCursedTidesIsland {
    private final Native950QBeneathCursedTides q;

    Native950QBeneathCursedTidesIsland(Native950QBeneathCursedTides q) { this.q = q; }

    private static void dlg(Player p, java.util.function.Supplier<List<Step>> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, () -> true));
    }

    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == SURFACE_OBJ) {
            if (q.stage(p) >= SHOWDOWN && q.stage(p) < COMPLETE) {
                if (q.at(p, SHOWDOWN)) q.advance(p, SHOWDOWN, SURFACE);
                p.setNextWorldTile(MUD_TILE);
                p.sendMessage("You swim to the surface at Mudskipper Point.");
            }
            return;
        }
        if (id == BOTTLE_OBJ) {
            q.addFlag(p, BOTTLE);
            p.sendMessage("You read the message and find a key in the base.");
            return;
        }
        if (id == DOOR || id == DOOR_WEST) {
            if (!q.flag(p, BOTTLE) && q.stage(p) == DIVED) {
                p.sendMessage("You need the key from the message in a bottle.");
                return;
            }
            q.addFlag(p, DOOR_OPEN);
            p.setNextWorldTile(SURVIVAL_TILE);
            p.sendMessage("You open the door onto the sunken path.");
            return;
        }
        if (id == SEAWEED_OBJ) {
            q.give(p, STRONG_SEAWEED, "You cut some strong seaweed.");
            q.addFlag(p, SEAWEED);
            return;
        }
        if (id == TREE) {
            if (!q.flag(p, SEAWEED)) { p.sendMessage("You need strong seaweed first."); return; }
            q.give(p, SOGGY_BRANCH, "You snag a soggy branch from the dead tree.");
            q.addFlag(p, BRANCH);
            return;
        }
        if (id == BOULDER_OBJ) {
            if (!q.flag(p, BRANCH)) { p.sendMessage("You need a soggy branch as a lever."); return; }
            q.addFlag(p, BOULDER);
            p.sendMessage("You push the boulder into the hole. The steam vent burns hotter.");
            return;
        }
        if (id == STEAM || id == STEAM_B) { cookVent(p, option); return; }
        if (id == TASTY_OBJ) {
            if (!q.flag(p, MUSIC)) { p.sendMessage("The jellyfish won't let you near. Play the music box first."); return; }
            q.give(p, TASTY_SEAWEED, "You gather tasty seaweed.");
            q.addFlag(p, TASTY);
            return;
        }
        if (id == TABLE || id == TABLE_B) { prepareSalad(p); return; }
        if (id == STAIRS_DOWN || id == LADDER_DOWN) {
            p.setNextWorldTile(MINE_TILE);
            p.sendMessage("You climb down into the mines.");
            return;
        }
        if (id == LADDER_UP) {
            p.setNextWorldTile(BANK_TILE);
            p.sendMessage("You climb up near the bank.");
            if (q.at(p, SMITH) && q.flag(p, TRAIN)) q.advance(p, SMITH, COMBAT);
            return;
        }
        if (id == GATE || id == GATE_B) {
            p.sendMessage("You open the gate.");
            return;
        }
        if (id == ROCK_CU || id == ROCK_SN) { mine(p, id); return; }
        if (id == FURNACE || id == FURNACE_LIT || id == FURNACE_DONE) { furnace(p, id, option); return; }
        if (id == PUMP) {
            if (!q.flag(p, CLOSED)) { p.sendMessage("Close the furnace doors first."); return; }
            q.addFlag(p, PUMPED);
            p.sendMessage("You operate the pump.");
            return;
        }
        if (id == ANVIL) {
            if (!q.flag(p, BAR) && !Native950QuestExchange.owns(p, BAR_ITEM)) {
                p.sendMessage("You need a bronzish bar.");
                return;
            }
            if (Native950QuestExchange.owns(p, BAR_ITEM)) p.getInventory().deleteItem(BAR_ITEM, 1);
            q.give(p, KNIFE_ITEM, "You smith a bronze butter knife.");
            q.addFlag(p, KNIFE);
            return;
        }
        if (id == TRAINING) { beginTraining(p); return; }
        if (id == MEMO) {
            p.sendMessage("Memo: Remember the banker's birth year for the vault.");
            return;
        }
        if (id == DIARY) {
            p.sendMessage("Diary: Born in year 139 of the Fifth Age...");
            return;
        }
        if (id == CALENDAR) {
            p.sendMessage("Calendar: circled date - 139.");
            return;
        }
        if (id == VAULT_HEIST || id == VAULT_ENTER) {
            dlg(p, () -> steps(
                    menu("Vault keypad", labels("Enter 139.", "Enter 913.", "Enter 319."),
                            steps(me("Enter 139."),
                                    perform(() -> {
                                        q.addFlag(p, VAULT);
                                        p.sendMessage("The vault swings open. Birth year 139!");
                                    }), END),
                            steps(me("Enter 913."), box("Wrong code."), END),
                            steps(me("Enter 319."), box("Wrong code."), END)),
                    END));
            return;
        }
        if (id == CORAL || id == ANCHOR || id == CANNON) { searchScenery(p, id); return; }
        if (id == CHURCH) {
            p.setNextWorldTile(CHURCH_TILE);
            p.sendMessage("You enter the sunken chapel.");
            return;
        }
        if (id == SPELL_OBJ) { channel(p); return; }
        if (id == OYSTER || id == OYSTER_CHECK) { oyster(p, id, option); return; }
    }

    private void cookVent(Player p, int option) {
        if (Native950QuestExchange.owns(p, RAW)) {
            p.getInventory().deleteItem(RAW, 1);
            if (q.flag(p, BOULDER) && q.flag(p, BOILED) && !q.flag(p, BURNT)) {
                q.give(p, BURNT_SHRIMP, "Extreme heat burns the shrimp.");
                q.addFlag(p, BURNT);
            } else {
                q.give(p, BOILED_SHRIMP, "You boil the shrimp on the steam vent.");
                q.addFlag(p, BOILED);
            }
            return;
        }
        if (Native950QuestExchange.owns(p, BOILED_SHRIMP) && q.flag(p, BOULDER) && !q.flag(p, BURNT)) {
            p.getInventory().deleteItem(BOILED_SHRIMP, 1);
            q.give(p, BURNT_SHRIMP, "You burn the boiled shrimp on the extreme heat.");
            q.addFlag(p, BURNT);
            return;
        }
        p.sendMessage("Cook raw shrimp here. After the boulder is pushed, burn one on extreme heat.");
    }

    private void prepareSalad(Player p) {
        if (!q.flag(p, TASTY) && !Native950QuestExchange.owns(p, TASTY_SEAWEED)) {
            p.sendMessage("You need tasty seaweed.");
            return;
        }
        int done = salad(q.questFlags(p));
        if (done >= 3) { p.sendMessage("The salad is already prepared."); return; }
        String[] recipes = {
                "Something sweet, sour, and spicy.",
                "Something mellow yet sour with bitter undertones.",
                "Something spicy, salty, and bitter."
        };
        String[][] answers = {
                {"Sweet", "Sour", "Spicy"},
                {"Mellow", "Sour", "Bitter"},
                {"Spicy", "Salty", "Bitter"}
        };
        final int recipe = done;
        dlg(p, () -> steps(
                box(recipes[recipe]),
                menu("First taste", labels(answers[recipe][0], "Wrong", "Nope"),
                        steps(me(answers[recipe][0]),
                                menu("Second taste", labels(answers[recipe][1], "Wrong", "Nope"),
                                        steps(me(answers[recipe][1]),
                                                menu("Third taste", labels(answers[recipe][2], "Wrong", "Nope"),
                                                        steps(me(answers[recipe][2]), perform(() -> {
                                                            if (Native950QuestExchange.owns(p, TASTY_SEAWEED) && recipe == 0)
                                                                p.getInventory().deleteItem(TASTY_SEAWEED, 1);
                                                            int next = recipe + 1;
                                                            q.setFlags(p, withSalad(q.questFlags(p), next));
                                                            if (next >= 3) q.addFlag(p, SALAD);
                                                            p.sendMessage("Course " + next + " of 3 prepared.");
                                                        }), END),
                                                        steps(me("Wrong"), END),
                                                        steps(me("Nope"), END)), END),
                                        steps(me("Wrong"), END),
                                        steps(me("Nope"), END)), END),
                        steps(me("Wrong"), END),
                        steps(me("Nope"), END)),
                END));
    }

    void playMusicBox(Player p) {
        dlg(p, () -> steps(
                menu("Music box", labels("Turn first handle.", "Turn second handle.", "Turn third handle."),
                        steps(me("Turn first handle."),                 box("A short RS2 snippet plays - wrong order."), END),
                        steps(me("Turn second handle."),
                                menu("Next", labels("Turn first handle.", "Turn second handle.", "Turn third handle."),
                                        steps(me("Turn first handle."), END),
                                        steps(me("Turn second handle."), END),
                                        steps(me("Turn third handle."),
                                                menu("Last", labels("Turn first handle.", "Turn second handle.", "Turn third handle."),
                                                        steps(me("Turn first handle."),
                                                                perform(() -> {
                                                                    q.addFlag(p, MUSIC);
                                                                    p.sendMessage("The jellyfish drifts aside. Gather the tasty seaweed!");
                                                                }), END),
                                                        steps(me("Turn second handle."), END),
                                                        steps(me("Turn third handle."), END)), END)), END),
                        steps(me("Turn third handle."), END)),
                END));
    }

    private void mine(Player p, int rockId) {
        if (rockId == ROCK_CU || (!q.flag(p, COPPER) && rockId == ROCK_SN && q.flag(p, COPPER))) {
            // copper first preferentially
        }
        if (!q.flag(p, COPPER)) {
            q.give(p, ORE_CU, "You mine soggy copper ore.");
            q.addFlag(p, COPPER);
            return;
        }
        if (!q.flag(p, TIN)) {
            q.give(p, ORE_SN, "You mine soggy tin ore.");
            q.addFlag(p, TIN);
            return;
        }
        p.sendMessage("You already have the soggy ores.");
    }

    private void furnace(Player p, int id, int option) {
        if (id == FURNACE || (id == FURNACE && option == 1)) {
            if (Native950QuestExchange.owns(p, ORE_CU) && Native950QuestExchange.owns(p, ORE_SN)) {
                p.getInventory().deleteItem(ORE_CU, 1);
                p.getInventory().deleteItem(ORE_SN, 1);
                q.addFlag(p, ORES_IN);
                p.sendMessage("You put the soggy ores in the furnace.");
                return;
            }
            if (option == 2 || "Close doors".equalsIgnoreCase(optName(id, option))) {
                if (!q.flag(p, ORES_IN)) { p.sendMessage("Put the ores in first."); return; }
                q.addFlag(p, CLOSED);
                p.sendMessage("You close the furnace doors.");
                return;
            }
            p.sendMessage("Put soggy copper and tin in the furnace, then Close doors.");
            return;
        }
        if (id == FURNACE_LIT) {
            if (option == 1) { // Light
                if (!q.flag(p, PUMPED)) { p.sendMessage("Operate the pump first."); return; }
                q.addFlag(p, LIT);
                p.sendMessage("You light the furnace.");
                return;
            }
            if (option == 2) { // Open doors - after lit should become done; if not lit, just note
                p.sendMessage("You open the furnace doors.");
                return;
            }
        }
        if (id == FURNACE_DONE || (q.flag(p, LIT) && q.flag(p, ORES_IN))) {
            q.give(p, BAR_ITEM, "You take a bronzish bar.");
            q.addFlag(p, BAR);
            return;
        }
        // Close doors via option 2 on cold furnace already handled; Light path via pump then lit object
        if (q.flag(p, CLOSED) && !q.flag(p, PUMPED)) {
            p.sendMessage("Operate the pump, then light the furnace.");
        } else if (q.flag(p, PUMPED) && !q.flag(p, LIT)) {
            q.addFlag(p, LIT);
            p.sendMessage("You light the furnace. Take the bronzish bar when ready.");
        } else if (q.flag(p, LIT) && !q.flag(p, BAR)) {
            q.give(p, BAR_ITEM, "You take a bronzish bar.");
            q.addFlag(p, BAR);
        }
    }

    private static String optName(int id, int option) {
        try {
            String[] opts = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id).options;
            if (opts != null && option >= 1 && option <= opts.length) return opts[option - 1];
        } catch (Exception ignored) { }
        return "";
    }

    private void beginTraining(Player p) {
        dlg(p, () -> steps(
                box("Blindfolded training begins! Click the water bubbles and rat heads."),
                perform(() -> {
                    Object t = p.getTemporaryAttributtes().get(ATTR_TRAIN);
                    int n = (t instanceof Integer ? (Integer) t : 0) + 1;
                    p.getTemporaryAttributtes().put(ATTR_TRAIN, n);
                    if (n >= 5) {
                        q.addFlag(p, TRAIN);
                        if (q.at(p, SMITH)) q.advance(p, SMITH, COMBAT);
                        p.sendMessage("The giant sea rats fall. Climb the ladder to the north-east.");
                        p.setNextWorldTile(BANK_TILE);
                    } else {
                        p.sendMessage("Training progress " + n + "/5.");
                    }
                }), END));
    }

    private void searchScenery(Player p, int id) {
        Object hint = p.getTemporaryAttributtes().get(ATTR_HINT);
        boolean match = false;
        if (hint instanceof String) {
            String h = (String) hint;
            if (id == ANCHOR && h.contains("anchor")) match = true;
            if (id == CANNON && h.contains("cannon")) match = true;
            if (id == CORAL && h.contains("coral")) match = true;
        }
        // coral is the deterministic snitch location
        if (id == CORAL) match = true;
        if (!match) {
            p.sendMessage("You search but find nothing.");
            return;
        }
        q.give(p, PRAYER_BOOK, "You find Brother Brace's Prayer Book!");
    }

    void catchShrimp(Player p) {
        if (q.stage(p) != DIVED && q.stage(p) != SURVIVAL) return;
        if (!q.flag(p, RAW1)) {
            q.give(p, RAW, "You catch a raw shrimp.");
            q.addFlag(p, RAW1);
            return;
        }
        if (!q.flag(p, RAW2)) {
            q.give(p, RAW, "You catch another raw shrimp.");
            q.addFlag(p, RAW2);
            return;
        }
        q.give(p, RAW, "You catch another shrimp.");
    }

    void attackChicken(Player p) {
        if (q.stage(p) != BRACE && q.stage(p) != MAGIC) return;
        q.addFlag(p, CHICKEN);
        p.sendMessage("You bubble the chicken with a strike of air. Talk to Terrova.");
    }

    void channel(Player p) {
        Object c = p.getTemporaryAttributtes().get(ATTR_CHANNEL);
        int n = (c instanceof Integer ? (Integer) c : 0) + 1;
        p.getTemporaryAttributtes().put(ATTR_CHANNEL, n);
        p.sendMessage("You channel Myrtle's spell (" + Math.min(n, 8) + "/8).");
        if (n >= 8) {
            Object r = p.getTemporaryAttributtes().get(ATTR_REPEL);
            int rep = r instanceof Integer ? (Integer) r : 0;
            if (rep < 3) {
                p.sendMessage("Repel more Crassians before the spell peaks!");
                return;
            }
            p.sendMessage("The meters fill! Finish Hector Vivian!");
            if (q.at(p, MAGIC)) q.advance(p, MAGIC, SHOWDOWN);
        }
    }

    void repel(Player p) {
        Object r = p.getTemporaryAttributtes().get(ATTR_REPEL);
        int n = (r instanceof Integer ? (Integer) r : 0) + 1;
        p.getTemporaryAttributtes().put(ATTR_REPEL, n);
        p.sendMessage("You repel a Crassian into a bubble (" + n + ").");
    }

    void pushBeam(Player p) {
        p.sendMessage("You push the beam back toward Hector. Keep channelling!");
        channel(p);
    }

    void finishHector(Player p) {
        Object c = p.getTemporaryAttributtes().get(ATTR_CHANNEL);
        int ch = c instanceof Integer ? (Integer) c : 0;
        if (ch < 8 && q.stage(p) < SHOWDOWN) {
            p.sendMessage("The spell isn't ready yet. Channel and repel first.");
            return;
        }
        if (q.at(p, MAGIC)) q.advance(p, MAGIC, SHOWDOWN);
        p.sendMessage("You trap Hector in a bubble. 'I would have gotten away too if it weren't for you meddling-'");
        p.sendMessage("Swim to the surface and talk to Myrtle.");
    }

    void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        int id = o.getId();
        if ((id == OYSTER || id == OYSTER_CHECK) && itemId == CUCUMBER) {
            oysterFeed(p);
            return;
        }
        if ((id == STEAM || id == STEAM_B) && (itemId == RAW || itemId == BOILED_SHRIMP)) {
            cookVent(p, 1);
            return;
        }
        if ((id == TABLE || id == TABLE_B) && itemId == TASTY_SEAWEED) {
            prepareSalad(p);
            return;
        }
        if ((id == FURNACE || id == FURNACE_LIT) && (itemId == ORE_CU || itemId == ORE_SN)) {
            furnace(p, FURNACE, 1);
        }
    }

    private void oyster(Player p, int id, int option) {
        if (id == OYSTER_CHECK || option == 1 && id == OYSTER_CHECK) {
            Object ms = p.getTemporaryAttributtes().get(ATTR_OYSTER_MS);
            long last = ms instanceof Long ? (Long) ms : 0L;
            if (System.currentTimeMillis() - last < 28L * 24 * 60 * 60 * 1000 && q.flag(p, OYSTER_CLAIMED)) {
                p.sendMessage("The oyster isn't ready. Check again next month.");
                return;
            }
            p.sendMessage("The Giant Oyster looks hungry. Feed it a sea cucumber.");
            return;
        }
        oysterFeed(p);
    }

    private void oysterFeed(Player p) {
        Object ms = p.getTemporaryAttributtes().get(ATTR_OYSTER_MS);
        long last = ms instanceof Long ? (Long) ms : 0L;
        if (q.flag(p, OYSTER_CLAIMED) && System.currentTimeMillis() - last < 28L * 24 * 60 * 60 * 1000) {
            p.sendMessage("You've already fed the oyster this month.");
            return;
        }
        if (!Native950QuestExchange.owns(p, CUCUMBER)) {
            // grant cucumber from fishing spot approximation
            q.give(p, CUCUMBER, "You find a sea cucumber nearby and feed the oyster.");
        } else {
            p.getInventory().deleteItem(CUCUMBER, 1);
        }
        p.getTemporaryAttributtes().put(ATTR_OYSTER_MS, System.currentTimeMillis());
        q.addFlag(p, OYSTER_CLAIMED);
        if (!p.isXpLocked()) {
            p.getSkills().addNative950RewardXp(com.rs.game.player.Skills.FISHING, 2500);
            p.getSkills().addNative950RewardXp(com.rs.game.player.Skills.FARMING, 2500);
        }
        p.getInventory().addItem(new Item(995, 1000));
        p.sendMessage("The Giant Oyster rewards you with Fishing and Farming XP, plus some coins from the clue tables.");
    }
}
