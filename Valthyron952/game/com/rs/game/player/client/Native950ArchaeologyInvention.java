package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * BIG8 PASS 2 Archaeology: augmented mattocks and their tool-gizmo perks at excavation (RS3 wiki [[Mattocks]]
 * "Augmentation", the perk pages, and [[Equipment level]]#Skilling; fetched 28 Sep 2026). Excavation code calls the
 * ready Invention helpers ({@link Native950InventionTools#use} for the divine charge, {@link Native950InventionTools#award}
 * for the 28.8% mattock item XP and Prosper, {@link Native950InventionPerks#toolChance} for the ranks) - the Invention
 * code itself is not changed.
 *
 * <ul>
 * <li>Augmentable: dragon, crystal, Imcando, Time and Space and Guildmaster Tony's mattocks (precision/focus of the
 *     unaugmented mattock, [[Mattocks]] table).</li>
 * <li>Honed: material chance x (1 + 2%/rank) - "applies to successful action, that is material rate".</li>
 * <li>Hasty: 1%/rank triple excavation progress "at the cost of not receiving a material" (at a cache the material is lost).</li>
 * <li>Preservationist: 1%/rank the discovered artefact is the restored one; only the discovery XP is given.</li>
 * <li>Furnace: 5%/rank a gathered material is consumed for double experience ("only applies to gathered materials").</li>
 * <li>Imp Souled: 3%/rank (at least 30 prayer, costs 30) materials go to the material storage container, a damaged
 *     artefact to the bank ("the perk can also bank newly excavated damaged artefacts").</li>
 * <li>Fortune: 0.5%/rank the gathered materials are doubled into the bank.</li>
 * <li>Refined: 5%/rank a material cache does not deplete; Scraps: one more material when a cache depletes.</li>
 * <li>Charitable: 1%/rank a copy of a gathered material or soil appears at the feet of a player within 4 squares.</li>
 * </ul>
 * Every chance is x1.1 on a level-20 mattock (the helpers apply it).
 */
public final class Native950ArchaeologyInvention {
    /** Augmented mattock id -> unaugmented mattock id. */
    static final int[][] AUGMENTED = {{49569, 49566}, {49572, 49571}, {49575, 49574}, {49582, 49581}, {49586, 49584}};

    private Native950ArchaeologyInvention() { }

    public static int base(int id) { for (int[] a : AUGMENTED) if (a[0] == id) return a[1]; return -1; }
    public static boolean augmented(int id) { return base(id) > 0; }

    /** The wielded augmented mattock item when {@code mattockId} is it, else null. */
    static Item tool(Player p, int mattockId) {
        if (p == null || !augmented(mattockId)) return null;
        Item held = p.getEquipment().getItem(3);
        return held != null && held.getId() == mattockId ? Native950InventionTools.selected(p, mattockId) : null;
    }
    /** Divine charge for one excavation attempt; an augmented mattock without power refuses (Invention helper message). */
    static boolean charge(Player p, int mattockId) {
        if (!augmented(mattockId)) return true;
        Item held = tool(p, mattockId);
        return held != null && Native950InventionTools.use(p, mattockId, held);
    }
    static boolean roll(Player p, Item tool, int perk, double perRank) {
        double chance = tool == null ? 0 : Native950InventionPerks.toolChance(p, tool, perk, perRank);
        return chance > 0 && com.rs.utils.Utils.RANDOM.nextDouble() < chance;
    }
    /** Honed: the success (material) chance in ten-thousandths, x (1 + 2%/rank). */
    static int honed(Player p, Item tool, int chance) {
        double c = tool == null ? 0 : Native950InventionPerks.toolChance(p, tool, Native950InventionPerks.HONED, 0.02);
        return c <= 0 ? chance : (int) Math.min(10000, Math.round(chance * (1 + c)));
    }
    static boolean hasty(Player p, Item tool) {
        if (!roll(p, tool, Native950InventionPerks.HASTY, 0.01)) return false;
        p.sendMessage("<col=00ff00>Your Hasty perk helps you make faster progress on your excavation!</col>");
        return true;
    }
    /** Preservationist: the restored artefact in place of the damaged one, or -1. */
    static int preservationist(Player p, Item tool, int damaged) {
        int restored = restoredOf(damaged);
        if (restored < 1 || !roll(p, tool, Native950InventionPerks.PRESERVATIONIST, 0.01)) return -1;
        p.sendMessage("<col=00ff00>Your Preservationist perk helps you to find a perfectly preserved artefact!</col>");
        return restored;
    }
    private static Map<Integer, Integer> restored;
    static synchronized int restoredOf(int damaged) {
        if (restored == null || restored.isEmpty()) {
            Map<Integer, Integer> out = new HashMap<>();
            for (Native950Production.Recipe r : Native950Archaeology.recipes())
                for (Item in : r.consumed()) if (Native950Archaeology.materialSlot(in.getId()) < 0) out.put(in.getId(), r.produced()[0].getId());
            restored = out;
        }
        Integer v = restored.get(damaged);
        return v == null ? -1 : v;
    }

    /**
     * Applies Furnace, Imp Souled, Fortune and Charitable to one excavation's rewards (materials, soil, artefact).
     * Removes from {@code rewards} what the perks consume or transport; returns the experience multiplier (2 on Furnace).
     */
    static double afterExcavation(Player p, Item tool, List<Item> rewards) {
        if (tool == null || rewards.isEmpty()) return 1;
        double mult = 1;
        Item material = null;
        for (Item i : rewards) if (Native950Archaeology.materialSlot(i.getId()) >= 0) { material = i; break; }
        if (material != null && roll(p, tool, Native950InventionPerks.FURNACE, 0.05)) {
            rewards.remove(material);
            p.sendMessage("<col=00ff00>Your furnace perk consumes a material and gives you extra XP.</col>");
            mult = 2;
            material = null;
        }
        if (!rewards.isEmpty() && p.getPrayer().getPrayerpoints() >= 30 && roll(p, tool, Native950InventionPerks.IMP_SOULED, 0.03)) {
            boolean moved = false;
            for (Iterator<Item> it = rewards.iterator(); it.hasNext(); ) {
                Item i = it.next();
                if (Native950Archaeology.materialSlot(i.getId()) >= 0 && toStorage(p, i.getId(), i.getAmount())) {
                    it.remove(); moved = true;
                    p.sendMessage("<col=00ff00>Your imp-souled perk transports your items to your Archaeology material storage: " + Native950Production.name(i.getId()) + "</col>");
                } else if (Native950ArchaeologyWorkbench.isDamaged(i.getId())) {
                    it.remove(); moved = true; Native950InventionToolPerks.bank(p, i.getId(), i.getAmount());
                    p.sendMessage("<col=00ff00>Your imp-souled perk transports your items to your bank: " + Native950Production.name(i.getId()) + "</col>");
                }
            }
            if (moved) p.getPrayer().drainPrayer(30, true);
        }
        List<Item> materials = new ArrayList<>();
        for (Item i : rewards) if (Native950Archaeology.materialSlot(i.getId()) >= 0) materials.add(i);
        if (!materials.isEmpty() && roll(p, tool, Native950InventionPerks.FORTUNE, 0.005))
            for (Item i : materials) {
                Native950InventionToolPerks.bank(p, i.getId(), i.getAmount());
                p.sendMessage("<col=00ff00>Your Fortune perk has doubled the following item and sent it to your bank: " + i.getAmount() + " x " + Native950Production.name(i.getId()) + ".</col>");
            }
        for (Item i : rewards) {
            boolean soil = Native950ArchaeologyItems.isSoil(i.getId());
            if ((soil || Native950Archaeology.materialSlot(i.getId()) >= 0) && roll(p, tool, Native950InventionPerks.CHARITABLE, 0.01)) { charitable(p, i.getId()); break; }
        }
        return mult;
    }
    /** Charitable: the same item appears at the feet of a random other player within four squares. */
    static void charitable(Player p, int id) {
        List<Player> near = new ArrayList<>();
        try {
            for (Player o : World.getPlayers()) if (o != null && o != p && o.isActive() && o.getPlane() == p.getPlane() && Math.abs(o.getX() - p.getX()) <= 4 && Math.abs(o.getY() - p.getY()) <= 4) near.add(o);
        } catch (RuntimeException unavailable) { return; }
        if (near.isEmpty()) return;
        Player to = near.get(com.rs.utils.Utils.random(near.size()));
        World.addGroundItem(new Item(id, 1), new WorldTile(to), to, true, 60);
        p.sendMessage("<col=00fe00>Your charitable perk caused an item to appear at " + to.getDisplayName() + "'s feet.</col>");
        to.sendMessage("<col=00ff00>" + p.getDisplayName() + "'s charitable perk caused an item to appear at your feet: " + Native950Production.name(id) + "</col>");
    }
    /** Refined: the cache survives this depletion. */
    static boolean refined(Player p, Item tool) { return roll(p, tool, Native950InventionPerks.REFINED, 0.05); }
    /** Scraps: one more material as the cache depletes (backpack, else the floor). */
    static void scraps(Player p, Item tool, int material) {
        if (tool == null || Native950InventionPerks.toolRank(p, tool, Native950InventionPerks.SCRAPS) == 0) return;
        Native950InventionToolPerks.giveOrDrop(p, material, 1);
        p.sendMessage("<col=00ff00>Your Scraps perk gives you an extra material as the cache depletes!</col>");
    }
    /** Mattock item XP (28.8% of the action's base XP) and Prosper, through the Invention helper. */
    static void award(Player p, Item tool, double baseXp) {
        if (tool != null && baseXp > 0) Native950InventionTools.award(p, tool, Skills.ARCHAEOLOGY, baseXp);
    }

    /** Material storage container deposit (Imp Souled, signs of the porter): false when a new type would exceed capacity. */
    public static boolean toStorage(Player p, int id, int amount) {
        int slot = Native950Archaeology.materialSlot(id);
        if (slot < 0 || amount < 1) return false;
        int[] stock = Native950Archaeology.materials(p);
        if (Native950ArchaeologyGuild.capacityFull(p, stock, slot)) return false;
        stock[slot] = (int) Math.min(Integer.MAX_VALUE, (long) stock[slot] + amount);
        Native950Archaeology.restoreMaterials(p, stock);
        return true;
    }
}
