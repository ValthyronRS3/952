package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * Dairy churns (objects whose option 1 is "Churn"): milk into cream, butter or a cheese wheel, and
 * the cream/butter upgrades. Eight game ticks per item, the bucket comes back for milk, and there
 * is no failure chance (RS wiki: Dairy churn).
 */
public final class Native950Churning {
    private Native950Churning() { }

    public static boolean isChurnOption(String option) { return "Churn".equalsIgnoreCase(option); }

    public static boolean isChurn(WorldObject object) {
        if (object == null || object.getType() < 0 || object.getType() > 22) return false;
        try {
            ObjectDefinitions d = object.getDefinitions();
            if (!d.loaded || d.transforms != null || d.name == null || "null".equalsIgnoreCase(d.name)) return false;
            if (d.options != null) for (String option : d.options) if (isChurnOption(option)) return true;
            return false;
        } catch (RuntimeException missing) { return false; }
    }

    public static boolean accepts(WorldObject object, int option) {
        if (!isChurn(object) || option < 1 || option > 5) return false;
        String[] options = object.getDefinitions().options;
        return options != null && option <= options.length && isChurnOption(options[option - 1]);
    }

    public static boolean acceptsItem(WorldObject object, int itemId) {
        if (!isChurn(object)) return false;
        for (Native950CookingTable.Churn churn : Native950CookingTable.churns()) if (churn.input == itemId) return true;
        return false;
    }

    static Native950Production.Recipe recipe(Native950CookingTable.Churn churn) {
        // ActionManager waits the recipe delay and then processes: 8 wiki ticks per item is delay 7.
        return new Native950Production.Recipe("Churn " + Native950Production.name(churn.product), Skills.COOKING,
                churn.level, churn.xp, -1, Math.max(0, churn.ticks - 1), new Item[]{new Item(churn.input, 1)}, churn.outputs());
    }

    public static List<Native950ProductionMenu.Choice> choices(Player player, WorldObject object) {
        return choices(player, object, 0);
    }

    /** {@code onlyInput} limits the menu to one material, for the item-on-churn route. */
    public static List<Native950ProductionMenu.Choice> choices(Player player, WorldObject object, int onlyInput) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        if (player == null || !isChurn(object)) return choices;
        for (Native950CookingTable.Churn churn : Native950CookingTable.churns()) {
            if (onlyInput > 0 && churn.input != onlyInput) continue;
            if (!player.getInventory().containsItem(churn.input, 1)) continue;
            String gate = creamCheeseGate(player, churn);
            if (gate != null) continue; // hide gated cream-cheese rows until Chef's Assistant unlocks them
            final Native950Production.Recipe recipe = recipe(churn);
            choices.add(new Native950ProductionMenu.Choice(
                    "Churn " + Native950Production.name(churn.product) + " (level " + churn.level + ")", recipe,
                    n -> start(player, object, churn.record, n)));
        }
        return choices;
    }

    public static boolean start(Player player, WorldObject object, int recordId, int quantity) {
        Native950CookingTable.Churn churn = Native950CookingTable.churnFor(recordId);
        if (player == null || !player.isNative950() || churn == null || quantity < 1 || quantity > 10000
                || !isChurn(object) || !inReach(player, object)) return false;
        String gate = creamCheeseGate(player, churn);
        if (gate != null) { player.sendMessage(gate); return false; }
        final WorldTile origin = new WorldTile(player);
        final WorldObject station = object;
        return player.getActionManager().setAction(new Native950ProductionAction(recipe(churn), quantity) {
            @Override protected boolean complete(Player p){
                if(!super.complete(p))return false;
                Native950AchievementCrafting.station(p,station,recipe);
                Item[] made=recipe.produced();
                if(made.length>0)Native950LeaguesLumbridge.butter(p,station.getX(),station.getY(),station.getPlane(),made[0].getId());
                return true;
            }
            @Override protected boolean environment(Player p) {
                return p.matches(origin) && inReach(p, station);
            }
        });
    }

    static boolean inReach(Player p, WorldObject object) {
        return Native950Production.Recipe.ready(p) && object != null && isChurn(object)
                && p.getNextWalkDirection() == -1 && Native950Mining.current(object) && Native950Mining.inReach(p, object);
    }

    /** Cream cheese records 47425/47427/47429/47431 need Chef's Assistant churn unlock. */
    static String creamCheeseGate(Player player, Native950CookingTable.Churn churn) {
        if (churn == null) return null;
        int id = churn.record;
        if (id != 47425 && id != 47427 && id != 47429 && id != 47431) return null;
        return Native950CookingSkills15.creamCheeseChurnRefusal(player);
    }
}
