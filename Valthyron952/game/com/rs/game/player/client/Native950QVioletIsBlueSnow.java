package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;

import static com.rs.game.player.client.Native950QVioletIsBlue.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Land of Snow interactions - portal, house searches, syrup, fireflies, snowmen, ice, sled, lamps. */
final class Native950QVioletIsBlueSnow {
    private final Native950QVioletIsBlue q;

    Native950QVioletIsBlueSnow(Native950QVioletIsBlue q) { this.q = q; }

    private static void dlg(Player p, java.util.function.Supplier<List<Step>> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, () -> true));
    }

    void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == PORTAL_IN) {
            if (Native950QVioletIsBlueToo.ownsPortal(p)) return;
            if (q.stage(p) == 0) {
                p.sendMessage("Talk to Violet first.");
                return;
            }
            p.setNextWorldTile(SNOW_LAND);
            p.sendMessage("You enter the Land of Snow. Run north to Violet's house.");
            return;
        }
        if (id == PORTAL_OUT) {
            if (Native950QVioletIsBlueToo.ownsPortal(p)) return;
            p.setNextWorldTile(PORTAL_TILE);
            p.sendMessage("You exit to White Wolf Mountain.");
            return;
        }
        if (id == DOOR_KNOCK) {
            dlg(p, () -> steps(
                    box("You knock. Trevor opens the door."),
                    menu("Select an Option", labels("We're here for Violet!", "Never mind."),
                            steps(me("We're here for Violet!"),
                                    perform(() -> {
                                        q.addFlag(p, HOUSE);
                                        p.setNextWorldTile(HOUSE_TILE);
                                        p.sendMessage("Talk to Violet in the north room for letter fetches.");
                                    }), END),
                            steps(me("Never mind."), END)),
                    END));
            return;
        }
        if (id == DOOR_EXIT) {
            p.setNextWorldTile(PATH);
            p.sendMessage("You leave the house.");
            return;
        }
        if (id == TOYBOX || id == BED || id == WARDROBE) { searchFurniture(p, id); return; }
        if (id == BUCKET_FROZEN) {
            q.give(p, BUCKET, "You chip an empty bucket free of the ice.");
            return;
        }
        if (id == MAPLE || id == MAPLE_SPILE || id == MAPLE_STICKY) {
            if (id == MAPLE && !Native950QuestExchange.owns(p, MAPLE_LOGS) && !Native950QuestExchange.owns(p, SPILE)) {
                q.give(p, MAPLE_LOGS, "You investigate and take maple logs. Investigate them to make a spile.");
                return;
            }
            if (id == MAPLE) {
                q.give(p, MAPLE_LOGS, "More maple logs.");
                return;
            }
            p.sendMessage("Use the spile, then the empty bucket, on the maple tree.");
            return;
        }
        if (id == LEANING) {
            q.addFlag(p, TREES);
            p.sendMessage("You check the leaning trees along the path.");
            return;
        }
        if (id == BUSH) {
            catchFirefly(p);
            return;
        }
        if (id == ICY_SNOW) {
            Object o2 = p.getTemporaryAttributtes().get(ATTR_SNOWBALLS);
            int n = (o2 instanceof Integer ? (Integer) o2 : 0) + 5;
            p.getTemporaryAttributtes().put(ATTR_SNOWBALLS, n);
            q.give(p, SNOWBALL, "You scoop icy snow (heads stock " + Math.min(n, 15) + ").");
            return;
        }
        if (id == SNOW_PILE) {
            for (int i = 0; i < 5 && p.getInventory().hasFreeSlots(); i++)
                p.getInventory().addItem(new Item(SNOWBALL, 1));
            p.sendMessage("You collect snowballs.");
            return;
        }
        if (id == CRATE_ABANDON) {
            if (q.stage(p) >= COMPLETE) { thawFromScenery(p, 20, IMP1); return; }
            q.give(p, CARROT, "You find carrots.");
            q.give(p, TOP_HAT, "You find top hats.");
            q.give(p, COAL, "You find coal.");
            return;
        }
        if (id == TREE_PRUNE) {
            q.give(p, BRANCH, "You prune branches from the tree.");
            return;
        }
        if (id == MELTED) { buildSnowman(p); return; }
        if (id == ICY_WATER) {
            q.give(p, BARREL, "You haul a barrel from the icy water.");
            return;
        }
        if (id == ICE_POND || id == FIRE || id == ROTTEN || id == CRATE_SLED || id == SIGN || id == OPEN_SPACE || id == SLED_OBJ) {
            sledPart(p, id);
            return;
        }
        if (id == WELL) { thawFromScenery(p, 40, IMP2); return; }
        if (id == BARREL_IMP) { thawFromScenery(p, 60, IMP3); return; }
        if (id == CART) { thawFromScenery(p, 80, IMP4); return; }
    }

    private void searchFurniture(Player p, int id) {
        char letter = q.currentLetter(p);
        int item = Native950QVioletIsBlueTalk.itemFor(letter);
        // also offer common finds from that furniture
        int[] extras = id == TOYBOX ? new int[]{BOOTS, FIGURE, SCARF, CARVING, TOY_LION}
                : id == WARDROBE ? new int[]{UNICORN, WITCH, MITTENS, TOY_LION}
                : new int[]{EMPTY_JAR, SOCK, YOYO, 44577};
        dlg(p, () -> {
            String[] labels = new String[Math.min(4, extras.length) + 1];
            @SuppressWarnings("unchecked")
            List<Step>[] branches = new List[labels.length];
            for (int i = 0; i < labels.length - 1; i++) {
                final int give = extras[i];
                String nm = ItemDefinitionsSafe(give);
                labels[i] = "Take " + nm;
                branches[i] = steps(me(labels[i]), perform(() -> q.give(p, give, "You take " + nm + ".")), END);
            }
            labels[labels.length - 1] = "Take nothing";
            branches[branches.length - 1] = steps(me("Take nothing"), END);
            // ensure letter item offered
            labels[0] = "Take " + ItemDefinitionsSafe(item);
            final int letterItem = item;
            branches[0] = steps(me(labels[0]), perform(() -> q.give(p, letterItem, "You take " + ItemDefinitionsSafe(letterItem) + ".")), END);
            return steps(box("You rummage around..."), menu("Select an Option", labels, branches), END);
        });
    }

    private static String ItemDefinitionsSafe(int id) {
        try { return com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getName(); }
        catch (Exception e) { return "item"; }
    }

    void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        int id = o.getId();
        if ((id == MAPLE || id == MAPLE_SPILE) && itemId == SPILE) {
            p.getInventory().deleteItem(SPILE, 1);
            p.sendMessage("You drive the spile into the maple tree.");
            return;
        }
        if ((id == MAPLE_SPILE || id == MAPLE_STICKY || id == MAPLE) && itemId == BUCKET) {
            if (Native950QuestExchange.exchange(p, new Item[]{new Item(BUCKET, 1)}, new Item[]{new Item(SYRUP_BUCKET, 1)},
                    () -> q.word(p), () -> true, () -> q.addFlag(p, SYRUP)))
                p.sendMessage("You collect a bucket of syrup.");
        }
    }

    void catchFirefly(Player p) {
        if (flies(q.questFlags(p)) >= 10) {
            p.sendMessage("You have enough fireflies.");
            return;
        }
        int n = flies(q.questFlags(p)) + 1;
        q.setFlags(p, withFlies(q.questFlags(p), n));
        if (n >= 10 && Native950QuestExchange.owns(p, JAR_EMPTY)) {
            p.getInventory().deleteItem(JAR_EMPTY, 1);
            q.give(p, JAR_FLIES, "Your jar fills with fireflies!");
        }
        p.sendMessage("Fireflies: " + n + "/10.");
    }

    void putHead(Player p) {
        if (!Native950QuestExchange.owns(p, SNOWBALL) && heads(q.questFlags(p)) >= 15) {
            p.sendMessage("The golems already have heads.");
            return;
        }
        if (Native950QuestExchange.owns(p, SNOWBALL)) p.getInventory().deleteItem(SNOWBALL, 1);
        int n = heads(q.questFlags(p)) + 1;
        if (n > 15) n = 15;
        q.setFlags(p, withHeads(q.questFlags(p), n));
        p.sendMessage("Heads placed: " + n + "/15.");
        if (n >= 15) {
            q.addFlag(p, HEADS_DONE);
            p.sendMessage("All golems headed! Talk to Violet, then build snowmen.");
        }
    }

    private void buildSnowman(Player p) {
        if (!q.flag(p, HEADS_DONE)) {
            p.sendMessage("Finish the golem heads first.");
            return;
        }
        // consume a bit of materials if present
        if (Native950QuestExchange.owns(p, SNOWBALL)) p.getInventory().deleteItem(SNOWBALL, 1);
        if (Native950QuestExchange.owns(p, COAL)) p.getInventory().deleteItem(COAL, 1);
        int n = snowmen(q.questFlags(p)) + 1;
        if (n > 5) n = 5;
        q.setFlags(p, withSnowmen(q.questFlags(p), n));
        if (!p.isXpLocked()) p.getSkills().addNative950RewardXp(Skills.CONSTRUCTION, 24);
        p.sendMessage("Snowman built (" + n + "). Talk to Violet after each.");
        if (n >= 5) {
            q.addFlag(p, SNOW_DONE);
            p.sendMessage("Snowmen done! Head north to the ice.");
        }
    }

    void pushViolet(Player p, int option) {
        if (option == 3) {
            p.sendMessage("Puzzle reset.");
            return;
        }
        if (!q.flag(p, SNOW_DONE)) {
            p.sendMessage("Finish the snowmen first.");
            return;
        }
        q.addFlag(p, ICE);
        p.sendMessage("You nudge Violet along the ice path. Maze clear - talk to her, then build a sled!");
    }

    private void sledPart(Player p, int id) {
        if (id == SIGN) {
            q.give(p, YETI_SIGN, "You chop down the Yeti village sign.");
            bumpSled(p);
            return;
        }
        if (id == OPEN_SPACE) {
            if (sled(q.questFlags(p)) < 4) {
                p.sendMessage("Gather more sled parts first (ice, fire, barrel, crate, sign).");
                return;
            }
            bumpSled(p);
            if (sled(q.questFlags(p)) >= 5)
                p.sendMessage("The sled is assembled! Talk to Violet to name it.");
            else p.sendMessage("You add materials to the open space.");
            return;
        }
        if (id == ROTTEN) q.give(p, BARREL_PARTS, "You salvage barrel parts.");
        bumpSled(p);
        p.sendMessage("Sled parts: " + sled(q.questFlags(p)) + "/5.");
    }

    private void bumpSled(Player p) {
        int n = sled(q.questFlags(p)) + 1;
        if (n > 5) n = 5;
        q.setFlags(p, withSled(q.questFlags(p), n));
    }

    void rubLamp(Player p, int slot, int id) {
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked."); return; }
        int[] skills = new int[Skills.SKILL_COUNT];
        for (int i = 0; i < skills.length; i++) skills[i] = i;
        Native950DndSkillChoice.open(p, slot, id, "Choose a skill for XP", skills, skill -> {
            double xp = 10000;
            if (skill == Skills.INVENTION || skill == Skills.ARCHAEOLOGY || skill == Skills.NECROMANCY) xp = 5000;
            final double amount = xp;
            boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> q.word(p),
                    () -> !p.isXpLocked(),
                    () -> p.getSkills().addNative950RewardXp(skill, amount));
            if (done) p.sendMessage("The lamp grants you " + (long) amount + " " + Skills.SKILL_NAME[skill] + " XP.");
        });
    }

    void thawImp(Player p, int slot, int id) {
        int need = id == IMP_A ? 20 : id == IMP_B ? 40 : id == IMP_C ? 60 : 80;
        int flag = id == IMP_A ? IMP1 : id == IMP_B ? IMP2 : id == IMP_C ? IMP3 : IMP4;
        thaw(p, slot, id, need, flag);
    }

    private void thawFromScenery(Player p, int need, int flag) {
        if (q.stage(p) < COMPLETE) return;
        int imp = need == 20 ? IMP_A : need == 40 ? IMP_B : need == 60 ? IMP_C : IMP_D;
        thaw(p, -1, imp, need, flag);
    }

    private void thaw(Player p, int slot, int id, int need, int flag) {
        if (q.flag(p, flag)) { p.sendMessage("You already thawed this snow impling."); return; }
        for (int s = 0; s < Skills.SKILL_COUNT; s++) {
            if (s == Skills.INVENTION || s == Skills.ARCHAEOLOGY || s == Skills.NECROMANCY) continue;
            if (p.getSkills().getLevelForXp(s) < need) {
                p.sendMessage("You need level " + need + " in all non-elite skills.");
                return;
            }
        }
        final double xp = id == IMP_A ? 2000 : id == IMP_B ? 8000 : id == IMP_C ? 30000 : 50000;
        if (slot >= 0) {
            if (!Native950QuestExchange.owns(p, id)) return;
            int[] skills = new int[Skills.SKILL_COUNT];
            for (int i = 0; i < skills.length; i++) skills[i] = i;
            Native950DndSkillChoice.open(p, slot, id, "Choose a skill for the thawed impling", skills, skill -> {
                final double grant = (skill == Skills.INVENTION || skill == Skills.ARCHAEOLOGY || skill == Skills.NECROMANCY)
                        ? xp / 2 : xp;
                boolean done = Native950QuestExchange.exchangeSlot(p, slot, id, new Item[0], () -> q.word(p),
                        () -> !p.isXpLocked() && !q.flag(p, flag),
                        () -> {
                            q.addFlag(p, flag);
                            p.getSkills().addNative950RewardXp(skill, grant);
                        });
                if (done) p.sendMessage("You thaw the snow impling for " + (long) grant + " XP.");
            });
            return;
        }
        q.addFlag(p, flag);
        if (!p.isXpLocked()) p.getSkills().addNative950RewardXp(Skills.HITPOINTS, xp);
        p.sendMessage("You thaw the snow impling for " + (long) xp + " XP.");
    }
}
