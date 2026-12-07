package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BIG8P2 invention: the B.A.N.K. Stander (RS3 wiki "B.A.N.K. Stander", cave goblin technology tree). Held in the backpack
 * or worn in the pocket slot, it "gains 3.33% charge every 10 game ticks" while the player stands one space from a bank,
 * "reaching full charge after 300 game ticks", and at 100% it explodes, "giving 5 sets of 25 random common parts
 * (excluding crystal) and 4 sets of 1 uncommon component (excluding refined)" plus "a 1% chance of giving 1 rare
 * component"; materials already at the storage cap are simply not received. The equipped one charges first, otherwise
 * the first in the backpack. The manufactured item is 37705; once charging it is 37407 with its progress (0-30 steps of
 * 10 ticks) as item charges.
 *
 * <p>APPROXIMATION: "one space from a bank" is a bank booth, bank chest or bank counter object adjacent to the player (the
 * wiki's rule of thumb is the life-point-healing bank tiles, which the native server does not model); the bank-screen
 * pause is not modelled.
 */
public final class Native950InventionBankStander {
    public static final int NEW = 37705, CHARGING = 37407, STEPS = 30;
    static final String[] COMMON = {"Base parts", "Blade parts", "Clear parts", "Connector parts", "Cover parts", "Crafted parts",
            "Deflecting parts", "Delicate parts", "Flexible parts", "Head parts", "Magic parts", "Metallic parts", "Organic parts",
            "Padded parts", "Plated parts", "Simple parts", "Smooth parts", "Spiked parts", "Spiritual parts", "Stave parts", "Tensile parts"};
    static final String[] UNCOMMON = {"Dextrous components", "Direct components", "Enhancing components", "Ethereal components",
            "Evasive components", "Healthy components", "Heavy components", "Imbued components", "Light components", "Living components",
            "Offcut components", "Pious components", "Powerful components", "Precious components", "Precise components",
            "Protective components", "Sharp components", "Strong components", "Stunning components", "Subtle components",
            "Swift components", "Variable components"};
    static final String[] RARE = {"Armadyl components", "Ascended components", "Avernic components", "Bandos components",
            "Brassican components", "Clockwork components", "Corporeal components", "Culinary components", "Cywir components",
            "Dragonfire components", "Ecliptic components", "Explosive components", "Faceted components", "Fortunate components",
            "Fungal components", "Harnessed components", "Ilujankan components", "Knightly components", "Manufactured components",
            "Noxious components", "Oceanic components", "Pestiferous components", "Resilient components", "Rumbling components",
            "Saradomin components", "Seren components", "Shadow components", "Shifting components", "Silent components",
            "Third-age components", "Undead components", "Zamorak components", "Zaros components"};
    private static final String TICKS = "native950.invention.bankStanderTicks";
    static Random random = new Random();
    private static int[][] slots;

    private Native950InventionBankStander() {}

    /** Material storage slots for the three lists (by the cache's material names). */
    static synchronized int[][] slots() {
        if (slots != null) return slots;
        String[][] lists = {COMMON, UNCOMMON, RARE};
        int[][] out = new int[3][];
        for (int l = 0; l < 3; l++) {
            List<Integer> found = new ArrayList<>();
            for (String name : lists[l]) for (int s = 0; s < Native950Invention.MATERIAL_SLOTS; s++)
                if (name.equalsIgnoreCase(Native950Invention.materialName(s))) { found.add(s); break; }
            out[l] = found.stream().mapToInt(Integer::intValue).toArray();
        }
        if (out[0].length != COMMON.length || out[1].length != UNCOMMON.length || out[2].length == 0)
            throw new IllegalStateException("B.A.N.K. Stander material names changed: " + out[0].length + "/" + out[1].length + "/" + out[2].length);
        slots = out;
        return slots;
    }

    public static boolean handlesItem(int id, String option) {
        return (id == NEW || id == CHARGING) && "Check charges".equalsIgnoreCase(option);
    }

    public static void check(Player p, int slot, int id) {
        Item it = p.getInventory().getItem(slot);
        int steps = it == null || it.getId() != CHARGING ? 0 : it.getCharges();
        p.sendMessage("Your B.A.N.K. Stander is " + String.format(Locale.ROOT, "%.2f", steps * 100.0 / STEPS) + "% charged.");
    }

    static boolean nearBank(Player p) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            if (dx == 0 && dy == 0) continue;
            int x = p.getX() + dx, y = p.getY() + dy;
            Region r = World.getRegion(((x >> 6) << 8) | (y >> 6), false);
            if (r == null) continue;
            WorldObject o = r.getObjectWithSlot(p.getPlane(), x & 63, y & 63, Region.OBJECT_SLOT_FLOOR);
            if (o == null) continue;
            ObjectDefinitions d = o.getDefinitions();
            String name = d == null || d.name == null ? "" : d.name.toLowerCase(Locale.ROOT);
            if (name.equals("bank booth") || name.equals("bank chest") || name.equals("bank counter") || name.equals("bank")) return true;
        }
        return false;
    }

    /** The stander that charges: the pocket one first, otherwise the first in the backpack. -1 none, 100+17 the pocket. */
    static int active(Player p) {
        Item pocket = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
        if (pocket != null && (pocket.getId() == NEW || pocket.getId() == CHARGING)) return 100 + Equipment.SLOT_POCKET;
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && (it.getId() == NEW || it.getId() == CHARGING)) return i; }
        return -1;
    }

    /** Per session tick (from the charge-pack tick): one step every 10 ticks beside a bank. */
    public static void tick(Player p) {
        if (p == null || !p.isNative950() || p.hasFinished() || p.isDead()) return;
        int at = active(p);
        if (at < 0) { p.getTemporaryAttributtes().remove(TICKS); return; }
        if (!nearBank(p)) return;
        Object v = p.getTemporaryAttributtes().get(TICKS);
        int ticks = (v instanceof Integer ? (Integer) v : 0) + 1;
        if (ticks < 10) { p.getTemporaryAttributtes().put(TICKS, ticks); return; }
        p.getTemporaryAttributtes().put(TICKS, 0);
        step(p, at);
    }

    static void step(Player p, int at) {
        Item device = at >= 100 ? p.getEquipment().getItem(at - 100) : p.getInventory().getItem(at);
        int steps = (device.getId() == CHARGING ? device.getCharges() : 0) + 1;
        if (steps >= STEPS) { explode(p, at); return; }
        Item next = new Item(CHARGING, 1); next.setCharges(steps); next.setAttributes(new ConcurrentHashMap<>());
        if (at >= 100) { p.getEquipment().getItems().set(at - 100, next); p.getEquipment().refresh(at - 100); }
        else { p.getInventory().items.set(at, next); p.getInventory().refresh(at); }
    }

    static void explode(Player p, int at) {
        if (at >= 100) { p.getEquipment().getItems().set(at - 100, null); p.getEquipment().refresh(at - 100); }
        else { p.getInventory().items.set(at, null); p.getInventory().refresh(at); }
        int[][] s = slots();
        int[] add = new int[Native950Invention.MATERIAL_SLOTS];
        for (int i = 0; i < 5; i++) add[s[0][random.nextInt(s[0].length)]] += 25;
        for (int i = 0; i < 4; i++) add[s[1][random.nextInt(s[1].length)]] += 1;
        if (random.nextInt(100) == 0) add[s[2][random.nextInt(s[2].length)]] += 1;
        int[] stock = Native950Invention.materials(p);
        Native950Invention.addCapped(stock, add);
        Native950Invention.restoreMaterials(p, stock);
        Native950InventionClientVars.sync(p);
        p.sendMessage("Your B.A.N.K. Stander is fully charged and breaks down into Invention materials.");
    }
}
