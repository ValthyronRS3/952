package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/** Actual cache manufacture root 10738/10739, with stored components owned by the Invention action. */
public final class Native950InventionManufactureUi {
    private Native950InventionManufactureUi() {}

    public static boolean open(Player player, WorldObject station) {
        if (!Native950Invention.reach(player, station)) return false;
        String why = Native950Invention.requirement(player);
        if (why != null) { player.sendMessage(why); return true; }
        Native950ProductionMenu menu = player.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) return false;
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        for (Native950Invention.Recipe recipe : Native950Invention.recipes()) {
            choices.add(Native950ProductionMenu.Choice.nativeProduct(Native950Production.name(recipe.product), recipe.product,
                () -> maximum(player, station, recipe), () -> refusal(player, station, recipe),
                amount -> Native950Invention.startManufacture(player, station, recipe, amount)));
        }
        Native950InventionScreens.closeAll(player);
        Native950InventionClientVars.sync(player);
        menu.openChoices("Manufacture", choices);
        return menu.isNativeOpen();
    }

    static String refusal(Player player, WorldObject station, Native950Invention.Recipe recipe) {
        if (!Native950Invention.reach(player, station)) return "Move beside the inventor's workbench first.";
        String why = Native950Invention.requirement(player);
        if (why != null) return why;
        why=Native950InventionTutorial.manufactureRefusal(player,recipe.product);if(why!=null)return why;
        if(Native950InternalArmour.supported(recipe.product)&&!Native950InventionDiscovery.discoveredId(player,1))return "Discover the augmentor blueprint first.";
        if (!Native950InventionDiscovery.discoveredId(player, recipe.blueprintId))
            return "You have not discovered the blueprint for that yet.";
        if (player.getSkills().getLevel(Skills.INVENTION) < recipe.level)
            return "You need Invention level " + recipe.level + ".";
        why = Native950Invention.ownershipRefusal(player, recipe.product);
        if (why != null) return why;
        int[] stock = Native950Invention.materials(player);
        for (int i = 0; i < stock.length; i++) if (stock[i] < recipe.componentCosts[i])
            return "You need " + recipe.componentCosts[i] + " " + Native950Invention.materialName(i) + ".";
        List<Item> ingredients = new ArrayList<>();
        for (Item input : recipe.inputs) ingredients.add(input);
        if (recipe.alternatives.length > 0) {
            Item selected = null;
            for (Item alternative : recipe.alternatives)
                if (player.getInventory().containsItem(alternative.getId(), alternative.getAmount())) { selected = alternative; break; }
            if (selected == null) return "You need suitable divine energy in your backpack.";
            ingredients.add(selected);
        }
        Item[] output = {new Item(recipe.product, recipe.quantity)};
        boolean fits = ingredients.isEmpty() ? Native950Skilling.containers(player).canReceiveItems(output)
            : Native950Skilling.canExchange(player, ingredients.toArray(new Item[0]), output);
        return fits ? null : "You need the physical ingredients and backpack space for the product.";
    }

    static int maximum(Player player, WorldObject station, Native950Invention.Recipe recipe) {
        if (refusal(player, station, recipe) != null) return 0;
        int maximum = Native950InventionTutorial.active(player)||Native950Invention.uniqueManufacture(recipe.product) ? 1 : 60;
        int[] stock = Native950Invention.materials(player);
        for (int i = 0; i < stock.length; i++) if (recipe.componentCosts[i] > 0)
            maximum = Math.min(maximum, stock[i] / recipe.componentCosts[i]);
        for (Item input : recipe.inputs)
            maximum = Math.min(maximum, player.getInventory().getAmountOf(input.getId()) / input.getAmount());
        if (recipe.alternatives.length > 0) {
            long alternatives = 0;
            for (Item input : recipe.alternatives) alternatives += player.getInventory().getAmountOf(input.getId()) / input.getAmount();
            maximum = (int)Math.min(maximum, alternatives);
        }
        return maximum;
    }
}
