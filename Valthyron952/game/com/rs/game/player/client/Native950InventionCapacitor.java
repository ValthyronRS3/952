package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BIG8P2 invention: the XP Capacitor 5000 (RS3 wiki "XP Capacitor 5000"), four items: inactive 49977, charging 49978,
 * charged 49979 (tradeable), used 49981.
 * <ul>
 * <li>"Activate" on the inactive capacitor starts charging it ("The player can own at most one charging capacitor at a
 * time"). While it is carried, "whenever an item gains item experience, 50% of it is stored in the capacitor instead";
 * items already at 1,000,000 item XP still fill it. At 100,000 charges it becomes the charged capacitor.</li>
 * <li>"Activate" on a charged capacitor makes it the used capacitor with 100,000 charges; while carried it "will grant a
 * player using it double item experience until the capacitor is empty. One charge equals one item experience." Items at
 * the maximum do not deplete it. When empty it is destroyed: "Your XP capacitor runs out of charge and breaks down in
 * your hands."</li>
 * <li>A charging capacitor takes priority: "the used capacitor will not lose charges and will not grant the doubled Item
 * XP".</li>
 * </ul>
 * Charges are the item's own charge count (saved with the item by {@link Native950ItemState}); fractions of an item XP
 * point are carried per session.
 */
public final class Native950InventionCapacitor {
    public static final int INACTIVE = 49977, CHARGING = 49978, CHARGED = 49979, USED = 49981, FULL = 100000;
    private static final String FRACTION = "native950.invention.capacitorFraction";

    private Native950InventionCapacitor() {}

    public static boolean handlesItem(int id, String option) {
        return (id == INACTIVE || id == CHARGED) && "Activate".equalsIgnoreCase(option)
                || (id == CHARGING || id == USED) && "Check charges".equalsIgnoreCase(option);
    }

    static int slotOf(Player p, int id) {
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && it.getId() == id) return i; }
        return -1;
    }

    static boolean ownsCharging(Player p) {
        if (slotOf(p, CHARGING) >= 0) return true;
        try { return p.getBank() != null && p.getBank().containsItem(CHARGING, 1); } catch (RuntimeException unavailable) { return false; }
    }

    /** Replace the capacitor in {@code slot} with {@code id} carrying {@code charges}. */
    static void become(Player p, int slot, int id, int charges) {
        Item next = new Item(id, 1);
        if (charges > 0) { next.setCharges(charges); next.setAttributes(new ConcurrentHashMap<>()); }
        p.getInventory().items.set(slot, next);
        p.getInventory().refresh(slot);
    }

    public static void item(Player p, int slot, int id, String option) {
        Item it = p.getInventory().getItem(slot);
        if (it == null || it.getId() != id) return;
        if (id == CHARGING || id == USED) {
            p.sendMessage("Your " + Native950Production.name(id) + " has " + it.getCharges() + " charges.");
            return;
        }
        if (id == INACTIVE) {
            if (ownsCharging(p)) { p.sendMessage("You can only own one charging XP capacitor at a time."); return; }
            become(p, slot, CHARGING, 0);
            p.getTemporaryAttributtes().remove(FRACTION);
            p.sendMessage("You activate the XP Capacitor 5000 (inactive). Levelling weapons, armour, and tools with invention will split the item experience between the capacitor and your augmented items.");
            return;
        }
        if (id == CHARGED) {
            become(p, slot, USED, FULL);
            p.sendMessage("You activate the XP Capacitor 5000 (charged).");
        }
    }

    /**
     * The item XP an augmented item actually receives when it earns {@code gain} (it already has {@code current}):
     * half with a charging capacitor (the other half charges it), double (up to the charges left) with a used one.
     */
    public static double adjust(Player p, double current, double gain) {
        if (p == null || !(gain > 0)) return gain;
        int charging = slotOf(p, CHARGING);
        if (charging >= 0) {
            Item cap = p.getInventory().getItem(charging);
            Object carried = p.getTemporaryAttributtes().get(FRACTION);
            double stored = gain * 0.5 + (carried instanceof Double ? (Double) carried : 0);
            int whole = (int) Math.floor(stored);
            p.getTemporaryAttributtes().put(FRACTION, stored - whole);
            int charges = cap.getCharges() + whole;
            if (charges >= FULL) {
                become(p, charging, CHARGED, 0);
                p.getTemporaryAttributtes().remove(FRACTION);
                p.sendMessage("Your XP Capacitor 5000 is fully charged.");
            } else if (whole > 0) become(p, charging, CHARGING, charges);
            return gain * 0.5;
        }
        int used = slotOf(p, USED);
        if (used < 0 || current >= 1000000) return gain;
        Item cap = p.getInventory().getItem(used);
        int extra = (int) Math.min(cap.getCharges(), Math.floor(gain));
        if (extra <= 0) return gain;
        int left = cap.getCharges() - extra;
        if (left <= 0) {
            p.getInventory().items.set(used, null); p.getInventory().refresh(used);
            p.sendMessage("<col=ff0000>Your XP capacitor runs out of charge and breaks down in your hands.</col>");
        } else become(p, used, USED, left);
        return gain + extra;
    }
}
