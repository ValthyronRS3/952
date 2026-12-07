package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Wiki Plank box revision37103774: carried planks first, then stored planks, including sawmill refining. */
public final class Native950ConstructionMaterials {
    private Native950ConstructionMaterials() { }
    static int plank(Native950ConstructionTables.Row row) {
        if (row == null || (row.family != Native950ConstructionTables.Family.FURNITURE && row.family != Native950ConstructionTables.Family.REFINED)) return -1;
        int found = -1;
        for (Item input : row.recipe.consumed()) if (Native950ConstructionPlankBox.slot(input.getId()) >= 0) {
            if (found > 0 && found != input.getId()) return -1;
            found = input.getId();
        }
        return found;
    }
    static int required(Native950ConstructionTables.Row row) { int id = plank(row), n = 0; for (Item input : row.recipe.consumed()) if (input.getId() == id) n += input.getAmount(); return n; }
    public static int maximum(Player p, Native950Production.Recipe recipe) {
        if (p == null) return 0;
        Native950ConstructionTables.Row row = Native950ConstructionTables.row(recipe);
        int plank = plank(row);
        if (plank < 0) return recipe.maximumByMaterials(p);
        Native950Production.Recipe rest = recipe.without(plank);
        int other = rest == recipe ? 10000 : rest.maximumByMaterials(p);
        return Math.min(other, (p.getInventory().items.getNumberOf(plank) + Native950ConstructionPlankBox.held(p, plank)) / required(row));
    }
    public static String refusal(Player p, Native950Production.Recipe recipe) {
        Native950ConstructionTables.Row row = Native950ConstructionTables.row(recipe);
        if (row == null) return recipe.refusal(p);
        int level = p == null ? 0 : row.family == Native950ConstructionTables.Family.FURNITURE ? Native950Construction.effectiveLevel(p) : p.getSkills().getLevel(recipe.skill);
        return refusal(p, row, level);
    }
    static final class Piece {
        final Native950ConstructionTables.Row row;
        final int plank, boxed;
        final Item[] inputs;
        Piece(Player p, Native950ConstructionTables.Row row) {
            this.row = row; plank = plank(row);
            int needed = required(row), loose = Math.min(needed, p.getInventory().items.getNumberOf(plank));
            boxed = needed - loose;
            List<Item> list = new ArrayList<>();
            for (Item input : row.recipe.consumed(p)) {
                if (input.getId() != plank) list.add(input);
                else if (loose > 0) { list.add(new Item(plank, loose)); loose = 0; }
            }
            inputs = list.toArray(new Item[0]);
        }
    }
    static String refusal(Player p, Native950ConstructionTables.Row row, int level) {
        int plank = plank(row);
        if (plank < 0 || p == null || p.getInventory().items.getNumberOf(plank) >= required(row)) return row.recipe.refusal(p, level);
        if (!Native950Production.Recipe.ready(p)) return "Finish moving or your current interaction before making this.";
        if (p.getInventory().items.getNumberOf(plank) + Native950ConstructionPlankBox.held(p, plank) < required(row)) return "You need " + required(row) + " " + Native950Production.name(plank) + " in your backpack and carried plank box.";
        if (level < row.level) return "You need level " + row.level + " Construction to make " + row.name + ".";
        Native950Production.Recipe rest = row.recipe.without(plank);
        if (rest != row.recipe) {
            int loose = Math.min(required(row), p.getInventory().items.getNumberOf(plank));
            if (loose > 0) rest = rest.withExtraInput(new Item(plank, loose));
            String reason = rest.refusal(p, level);
            if (reason != null) return reason;
        } else {
            // These cache rows consume only planks. Keep the shared recipe's tool and secondary-skill gates.
            if (row.recipe.gated()) return row.recipe.refusal(p, level);
            if (row.recipe.secondarySkill() >= 0 && p.getSkills().getLevel(row.recipe.secondarySkill()) < row.recipe.secondaryLevel()) return "You need a higher secondary skill level to make this.";
            if (row.recipe.requirementSkill() >= 0 && p.getSkills().getLevel(row.recipe.requirementSkill()) < row.recipe.requirementLevel()) return "You need a higher secondary skill level to make this.";
            for (int tool : row.recipe.tools()) if (!p.getInventory().containsItem(tool, 1) && !Native950Toolbelt.has(p, tool)
                    && !Native950FletchingPerks.substitutes(p, tool) && !Native950SmithingHammer.substitutes(p, row.recipe.skill, tool)
                    && !Native950CraftingChisel.substitutes(p, tool)) return "You need " + Native950Production.name(tool) + " in your backpack or tool belt.";
        }
        Piece piece = new Piece(p, row);
        if (prepare(p, piece.inputs, outputs(p, row, piece.inputs)) == null) return "Your backpack cannot hold the result. Free some space or reduce an existing stack.";
        return null;
    }
    static Item[] outputs(Player p, Native950ConstructionTables.Row row, Item[] inputs) {
        return Native950DropSocialSettings.productionOutputs(p, row.recipe.skill, inputs, row.recipe.produced());
    }
    /** Exact ordinary source slots and all outputs are captured before invoking controller callbacks. */
    private static Native950Containers.EquipmentChange prepare(Player p, Item[] inputs, Item[] outputs) {
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null) return null;
        Map<Integer, Integer> required = new LinkedHashMap<>();
        for (Item input : inputs) required.put(input.getId(), required.getOrDefault(input.getId(), 0) + input.getAmount());
        for (Item held : p.getInventory().items.getItems()) if (held != null && required.containsKey(held.getId()) && !Native950ItemState.capture(held).isEmpty()) return null;
        List<Integer> slots = new ArrayList<>(), ids = new ArrayList<>(), counts = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : required.entrySet()) {
            int need = entry.getValue();
            for (int slot = 0; slot < 28 && need > 0; slot++) {
                Item held = p.getInventory().getItem(slot);
                if (held == null || held.getId() != entry.getKey()) continue;
                int count = Math.min(need, held.getAmount()); slots.add(slot); ids.add(held.getId()); counts.add(count); need -= count;
            }
            if (need > 0) return null;
        }
        List<Item> products = new ArrayList<>();
        for (Item output : outputs) {
            if (c.itemType(output.getId()).stackable) products.add(new Item(output));
            else { if (output.getAmount() > 28) return null; for (int i = 0; i < output.getAmount(); i++) products.add(new Item(output.getId())); }
        }
        Native950Containers.EquipmentChange plan = slots.isEmpty() && products.isEmpty() ? c.prepareStateCheck()
                : c.prepareItemExchange(ints(slots), ints(ids), ints(counts), products.toArray(new Item[0]));
        return plan.result.moved == 0 ? null : plan;
    }
    private static int[] ints(List<Integer> values) { int[] result = new int[values.size()]; for (int i = 0; i < result.length; i++) result[i] = values.get(i); return result; }
    static boolean exchange(Player p, Piece piece, Item[] inputs, int saved, int level) {
        int retainedBox = Math.min(saved, piece.boxed), retainedLoose = saved - retainedBox;
        List<Item> spent = new ArrayList<>();
        for (Item input : inputs) { int n = input.getAmount(); if (input.getId() == piece.plank) n -= retainedLoose; if (n > 0) spent.add(new Item(input.getId(), n)); }
        Item[] consumed = spent.toArray(new Item[0]), produced = outputs(p, piece.row, inputs);
        Native950Containers c = Native950Skilling.containers(p);
        Native950Containers.EquipmentChange plan = prepare(p, consumed, produced);
        if (plan == null) return false;
        Native950ConstructionPlankBox.State box = Native950ConstructionPlankBox.state(p);
        byte[] before = box.encode(), stored = Native950FeatureState.stored(p).get(Native950ConstructionPlankBox.TAG);
        Object controller = p.getControlerManager().getControler();
        for (Item input : consumed) if (!p.getControlerManager().canDeleteInventoryItem(input.getId(), input.getAmount())) return false;
        if (piece.boxed > retainedBox && !p.getControlerManager().canDeleteInventoryItem(piece.plank, piece.boxed - retainedBox)) return false;
        for (Item output : produced) if (!p.getControlerManager().canAddInventoryItem(output.getId(), output.getAmount())) return false;
        if (Native950Skilling.containers(p) != c || controller != p.getControlerManager().getControler() || refusal(p, piece.row, level) != null
                || !Arrays.equals(before, Native950ConstructionPlankBox.state(p).encode()) || !Arrays.equals(stored, Native950FeatureState.stored(p).get(Native950ConstructionPlankBox.TAG))
                || (piece.boxed > 0 && Native950ConstructionPlankBox.held(p, piece.plank) < piece.boxed)) return false;
        if (plan.commit().moved == 0) return false;
        if (piece.boxed > retainedBox) Native950ConstructionPlankBox.take(p, piece.plank, piece.boxed - retainedBox);
        return true;
    }
}
