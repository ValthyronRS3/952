package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QStolenHearts.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Het scales: nine weights, one heavier; find it in two weighings (dialogue UI).
 */
final class Native950QStolenHeartsPuzzle {
    private final Native950QStolenHearts q;

    Native950QStolenHeartsPuzzle(Native950QStolenHearts q) { this.q = q; }

    void inspect(Player p) {
        if (!q.valid(p) || q.stage(p) < SCROLL || q.stage(p) >= WEIGHT) {
            p.sendMessage("The scales are locked in place.");
            return;
        }
        if (Native950QuestExchange.owns(p, WEIGHT_ITEM)) {
            p.sendMessage("You already have the heavy weight.");
            return;
        }
        ensurePuzzle(p);
        BooleanSupplier guard = () -> q.valid(p) && q.stage(p) >= SCROLL && q.stage(p) < WEIGHT;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> menuRoot(p), guard));
    }

    private void ensurePuzzle(Player p) {
        if (p.getTemporaryAttributtes().get(ATTR_HEAVY) instanceof Integer) return;
        p.getTemporaryAttributtes().put(ATTR_HEAVY, ThreadLocalRandom.current().nextInt(9));
        p.getTemporaryAttributtes().put(ATTR_WEIGHS, 0);
        p.getTemporaryAttributtes().put(ATTR_CANDIDATES, new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8});
    }

    private List<Step> menuRoot(Player p) {
        int weighs = intAttr(p, ATTR_WEIGHS);
        return steps(me("Het's scales. Nine weights - one is heavier. I may weigh twice."),
                menu("Select an Option", labels(
                        weighs == 0 ? "First weighing: three vs three" : "Second weighing: one vs one",
                        "Reset puzzle",
                        "Take the heavy weight (if known)",
                        "Leave"),
                        steps(act(() -> weighs == 0 ? firstWeigh(p) : secondWeigh(p))),
                        steps(perform(() -> {
                            p.getTemporaryAttributtes().remove(ATTR_HEAVY);
                            p.getTemporaryAttributtes().remove(ATTR_WEIGHS);
                            p.getTemporaryAttributtes().remove(ATTR_CANDIDATES);
                            p.getTemporaryAttributtes().remove("sh-known");
                            p.sendMessage("The scales reset.");
                            ensurePuzzle(p);
                        }), END),
                        steps(perform(() -> takeHeavy(p)), END),
                        steps(me("Leave."), END)),
                END);
    }

    private List<Step> firstWeigh(Player p) {
        int heavy = intAttr(p, ATTR_HEAVY);
        int result;
        if (heavy <= 2) result = -1;
        else if (heavy <= 5) result = 1;
        else result = 0;
        p.getTemporaryAttributtes().put(ATTR_WEIGHS, 1);
        int[] cands = result < 0 ? new int[]{0, 1, 2} : result > 0 ? new int[]{3, 4, 5} : new int[]{6, 7, 8};
        p.getTemporaryAttributtes().put(ATTR_CANDIDATES, cands);
        String tip = result < 0 ? "The left pan sinks - the heavy weight is among the left three."
                : result > 0 ? "The right pan sinks - the heavy weight is among the right three."
                : "The pans balance - the heavy weight is among the three left aside.";
        return steps(me("I place weights 1-3 on the left and 4-6 on the right."),
                perform(() -> p.sendMessage(tip)),
                act(() -> menuRoot(p)));
    }

    private List<Step> secondWeigh(Player p) {
        Object o = p.getTemporaryAttributtes().get(ATTR_CANDIDATES);
        if (!(o instanceof int[]) || ((int[]) o).length < 3) {
            return steps(me("I should reset the puzzle and start again."), END);
        }
        int[] c = (int[]) o;
        int heavy = intAttr(p, ATTR_HEAVY);
        int result;
        if (heavy == c[0]) result = -1;
        else if (heavy == c[1]) result = 1;
        else result = 0;
        p.getTemporaryAttributtes().put(ATTR_WEIGHS, 2);
        int known = result < 0 ? c[0] : result > 0 ? c[1] : c[2];
        p.getTemporaryAttributtes().put("sh-known", known);
        String tip = result < 0 ? "Left sinks - that weight is heaviest."
                : result > 0 ? "Right sinks - that weight is heaviest."
                : "They balance - the one set aside is heaviest.";
        return steps(me("I weigh one candidate against another, leaving the third aside."),
                perform(() -> p.sendMessage(tip)),
                act(() -> menuRoot(p)));
    }

    private void takeHeavy(Player p) {
        int weighs = intAttr(p, ATTR_WEIGHS);
        Object known = p.getTemporaryAttributtes().get("sh-known");
        if (weighs < 2 || !(known instanceof Integer)) {
            p.sendMessage("You haven't identified the heavy weight yet.");
            return;
        }
        if (!p.getInventory().hasFreeSlots()) {
            p.sendMessage("You need inventory space.");
            return;
        }
        int heavy = intAttr(p, ATTR_HEAVY);
        if ((Integer) known != heavy) {
            p.sendMessage("That isn't the heavy one.");
            return;
        }
        p.getInventory().addItem(new Item(WEIGHT_ITEM, 1));
        p.getTemporaryAttributtes().remove(ATTR_HEAVY);
        p.getTemporaryAttributtes().remove(ATTR_WEIGHS);
        p.getTemporaryAttributtes().remove(ATTR_CANDIDATES);
        p.getTemporaryAttributtes().remove("sh-known");
        if (q.at(p, SCROLL)) q.advance(p, SCROLL, WEIGHT);
        p.sendMessage("You take the heavy weight.");
    }

    void placeWeight(Player p) {
        if (!q.at(p, WEIGHT) || !Native950QuestExchange.owns(p, WEIGHT_ITEM)) {
            p.sendMessage("You need the heavy weight.");
            return;
        }
        p.getInventory().deleteItem(WEIGHT_ITEM, 1);
        if (!p.getInventory().hasFreeSlots()) {
            p.getInventory().addItem(new Item(WEIGHT_ITEM, 1));
            p.sendMessage("You need space for the Kharid-ib.");
            return;
        }
        p.getInventory().addItem(new Item(KHARID_IB, 1));
        p.sendMessage("The display swaps - the Kharid-ib is yours. Guards flood the vault!");
        p.sendMessage("Osman: Caught red-handed!");
        if (q.advance(p, WEIGHT, CAUGHT)) {
            p.setNextWorldTile(OSMAN_TILE);
        }
    }

    private static int intAttr(Player p, String key) {
        Object v = p.getTemporaryAttributtes().get(key);
        return v instanceof Integer ? (Integer) v : 0;
    }
}
