package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.WeakHashMap;
import java.util.Map;

/**
 * Hunter cape revision37090015: activation takes one tick; the following two ticks allow one
 * instant box, marasamaw or tortle lay/reset. Together activation and placement take two ticks.
 * The short-lived effect is never saved and weak player keys cannot retain a logged-out character.
 */
public final class Native950HunterCape {
    /** Hunter cape, Hunter cape (t), Hunter master cape (by name in dumps/items.txt). */
    static final int[] CAPES = {9948, 9949, 31283};
    private static final Map<Player, Long> ARMED = new WeakHashMap<Player, Long>();
    static java.util.function.LongSupplier clock = () -> com.rs.game.World.currentTime;
    static final long ACTIVATION_TICKS=1, WINDOW_TICKS=2;
    private Native950HunterCape() { }

    static boolean isCape(int id) { for (int c : CAPES) if (c == id) return true; return false; }
    public static boolean handlesItem(int itemId, String option) { return isCape(itemId) && "Activate".equalsIgnoreCase(option); }

    /** Activate: needs 99 Hunter (the cape's own requirement). */
    public static boolean activate(Player p, int itemId) {
        if (p == null || !p.isNative950() || !p.isActive() || p.hasFinished() || p.isDead() || !isCape(itemId)) return false;
        Item worn=p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if(!p.getInventory().containsItem(itemId,1)&&(worn==null||worn.getId()!=itemId))return false;
        if (p.getSkills().getLevelForXp(Skills.HUNTER) < 99) { p.sendMessage("You need level 99 Hunter to use this cape."); return false; }
        ARMED.put(p, clock.getAsLong());
        p.sendMessage("Your next box trap, marasamaw plant or tortle trap will be set up instantly.");
        return true;
    }
    static boolean armed(Player p) {
        Long started=ARMED.get(p);if(started==null)return false;
        long elapsed=clock.getAsLong()-started;
        if(elapsed<0||elapsed>=ACTIVATION_TICKS+WINDOW_TICKS){ARMED.remove(p);return false;}
        return true;
    }

    /** One armed activation is used by the next lay of these three trap kinds. */
    static boolean useInstant(Player p, Native950HunterCreatures.Trap trap) {
        if (trap != Native950HunterCreatures.Trap.BOX && trap != Native950HunterCreatures.Trap.MARASAMAW && trap != Native950HunterCreatures.Trap.TORTLE) return false;
        if(!armed(p)||clock.getAsLong()-ARMED.get(p)<ACTIVATION_TICKS)return false;
        ARMED.remove(p);return true;
    }
    static void forget() { ARMED.clear(); }

    /** The worn cape (for tests / diagnostics). */
    static boolean worn(Player p) { Item cape = p.getEquipment().getItem(Equipment.SLOT_CAPE); return cape != null && isCape(cape.getId()); }
}
