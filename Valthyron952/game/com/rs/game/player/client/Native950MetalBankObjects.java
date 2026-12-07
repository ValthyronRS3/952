package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Wilderness;

/** The cache's direct Deposit-all / Withdraw-all menus at verified smithing stations. */
public final class Native950MetalBankObjects {
    private static final String DEPOSIT = "Deposit-all (into metal bank)";
    private static final String WITHDRAW = "Withdraw-all (from metal bank)";

    private Native950MetalBankObjects() { }

    /** Reuse the existing pinned station owners; a similarly named scenery object is insufficient. */
    private static boolean station(WorldObject object) {
        return Native950Smithing.isStation(object) || Native950Smithing.isForge(object)
                || Native950Smelting.isFurnace(object) && Native950Crafting.isStation(object);
    }

    private static String option(WorldObject object, int option) {
        if (object == null || option < 1 || option > 5) return null;
        String[] options = Native950SmithingWorkshopEffects.definition(object).options;
        return options == null || option > options.length ? null : options[option - 1];
    }

    public static boolean accepts(WorldObject object, int option) {
        String name = option(object, option);
        return (DEPOSIT.equalsIgnoreCase(name) || WITHDRAW.equalsIgnoreCase(name)) && station(object);
    }

    private static boolean ready(Player player, WorldObject object, int option) {
        return Native950Production.Recipe.ready(player) && player.getNextWalkDirection() == -1
                && accepts(object, option) && Native950Mining.current(object)
                && Native950Mining.inReach(player, object);
    }

    /** Called after approach and the controller's object hook. Transfers keep the shared metal-bank transaction. */
    public static void use(Player player, WorldObject object, int option) {
        if (!ready(player, object, option)) return;
        if (DEPOSIT.equalsIgnoreCase(option(object, option))) {
            // RS3 Metal bank: depositing is unavailable during Wilderness combat.
            if (Wilderness.isAtWild(player) && player.isUnderCombat()) {
                player.sendMessage("You cannot deposit into the metal bank during combat in the Wilderness.");
                return;
            }
            if (!Native950MetalBank.deposit(player, -1, Integer.MAX_VALUE, true))
                player.sendMessage("You have no ores or bars to deposit, or your metal bank is full.");
            return;
        }
        final WorldObject captured = new WorldObject(object);
        final Object controller = player.getControlerManager().getControler();
        Runnable withdraw = () -> {
            // Entering a PIN must not preserve access to a replaced station or one the player left.
            if (!ready(player, captured, option) || controller != player.getControlerManager().getControler()
                    || Native950BankPin.locked(player)) return;
            if (Wilderness.isAtWild(player))
                player.sendMessage("You cannot deposit these materials again during combat in the Wilderness.");
            if (!Native950MetalBank.withdrawAll(player))
                player.sendMessage("No materials could be withdrawn. Check your metal bank and backpack space.");
        };
        // Deposits never ask for a PIN; withdrawing retains the established bank PIN protection.
        if (!Native950BankHooks.pinGateAction(player, withdraw)) withdraw.run();
    }
}
