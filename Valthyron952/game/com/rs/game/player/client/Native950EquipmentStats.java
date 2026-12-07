package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Equipment Stats for the native950 Loadout page (scripts8461/8463/8465, interface1463).
 * All values come from current-cache equipment and native combat helpers. Publishing never
 * adopts the legacy bonus table or changes the player's maximum health. */
public final class Native950EquipmentStats {
    public static final int[] VARPS = {1037,1038,1039,11308,715,3561,717,716,3562,718,
            711,3563,3596,712,713,714,11217,3531,3532};
    private Native950EquipmentStats() { }

    public static void publish(Player player) {
        if(player==null||!player.isNative950()||player.hasFinished()||player.getEquipment()==null)return;
        if(player.getRealChannel()==null||!player.getRealChannel().isActive())return;
        if(player.getPrayer()!=null)player.getPrayer().refreshNativeDamageBuffDisplay();
        Native950EquipmentCombatStats.publish(player);
    }
}
