package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Bread, plain pizza and cake used to have their own baking loop. The fourth pass folded them into
 * {@link Native950CookingTable} (range only, wiki burn-stop levels 37/68/74, wiki cadence, cake tin
 * returned, no 0.4 experience multiplier); this class now only exposes that view for the
 * third-pass acceptance program.
 */
final class Native950Baking {
    private Native950Baking() { }
    /** Products baked on a range from a prepared dough; the order is the historical one. */
    private static final int[] BAKED = {2309, 2289, 1891};

    static final class Food {
        final Native950Production.Recipe recipe;
        final int raw, product, stopBurning;
        Food(Native950CookingTable.Row row) {
            this.raw = row.raw; this.product = row.product; this.stopBurning = row.stopRange;
            this.recipe = new Native950Production.Recipe("Bake " + Native950Production.name(row.product),
                    Skills.COOKING, row.level, row.xp, 897, row.ticks,
                    new Item[]{new Item(row.raw, 1)}, row.outputs(false));
        }
    }

    static List<Food> foods() {
        List<Food> list = new ArrayList<Food>();
        for (int product : BAKED) {
            Native950CookingTable.Row row = Native950CookingTable.forProduct(product);
            if (row != null) list.add(new Food(row));
        }
        return Collections.unmodifiableList(list);
    }

    static Food forRaw(int id) { for (Food food : foods()) if (food.raw == id) return food; return null; }
}
