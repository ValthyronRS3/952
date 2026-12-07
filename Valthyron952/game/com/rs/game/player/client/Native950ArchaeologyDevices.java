package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * BIG8 PASS 2 Archaeology backpack devices and drinks (RS3 wiki, fetched 28 Sep 2026).
 *
 * <ul>
 * <li>[[Auto-screener v1.080]] (50161 active / 50245 inactive; Activate / Deactivate / Check): "While excavating, the
 *     device can automatically turn gathered soil into archaeology materials. Each screened soil drains 3.33 energy
 *     from the player's charge pack ... 900 soil per divine charge, and gives the player materials just as it would
 *     at the screening station" - "the auto-screener will only yield materials available at the specific excavation
 *     hotspot"; no artefacts, no experience. Its blueprint is the Guild shop unlock (Invention blueprint 152).</li>
 * <li>[[Cup of soil tea]] (50147, Drink): "restores 375 life points and temporarily boosts the player's Archaeology
 *     level by 2"; made by using a cup of tea on the soils (Cooking 20, 5 XP; the cache's own production record: cup
 *     of tea 1978 + ancient gravel, fiery brimstone, saltwater mud, aerated sediment, earthen clay).</li>
 * </ul>
 */
public final class Native950ArchaeologyDevices {
    public static final int AUTO_SCREENER = 50161, AUTO_SCREENER_OFF = 50245, SOIL_TEA = 50147, CUP_OF_TEA = 1978, EMPTY_CUP = 1980;
    static final int[] TEA_SOILS = {49517, 49521, 49519, 49523, 49525};
    /** 3.33 charge per screened soil: a divine charge (3,000 charge) screens 900 soil. */
    static final long SCREEN_UNITS = Native950ChargePack.UNIT * 3000L / 900L;
    static final int AUTO_SCREENER_BLUEPRINT = 152;
    private Native950ArchaeologyDevices() { }

    public static boolean handles(int itemId, String option) {
        if (option == null) return false;
        if (itemId == AUTO_SCREENER) return option.equals("Deactivate") || option.equals("Check");
        if (itemId == AUTO_SCREENER_OFF) return option.equals("Activate") || option.equals("Check");
        return itemId == SOIL_TEA && option.equals("Drink");
    }
    public static boolean item(Player p, int slot, int itemId, String option) {
        if (option.equals("Check")) { p.sendMessage("The auto-screener is " + (itemId == AUTO_SCREENER ? "active" : "inactive") + "; your charge pack holds "
                + (long) Native950ChargePack.charges(p) + " charge (3.33 per soil screened)."); return true; }
        if (itemId == AUTO_SCREENER || itemId == AUTO_SCREENER_OFF) {
            int to = itemId == AUTO_SCREENER ? AUTO_SCREENER_OFF : AUTO_SCREENER;
            if (!Native950Skilling.exchange(p, new Item[]{new Item(itemId, 1)}, new Item[]{new Item(to, 1)})) return false;
            p.sendMessage(to == AUTO_SCREENER ? "You activate the auto-screener." : "You deactivate the auto-screener.");
            return true;
        }
        return drinkSoilTea(p);
    }

    // ------------------------------------------------------------------ cup of soil tea
    static boolean drinkSoilTea(Player p) {
        if (!Native950Skilling.exchange(p, new Item[]{new Item(SOIL_TEA, 1)}, new Item[]{new Item(EMPTY_CUP, 1)})) return false;
        p.heal(37 + (com.rs.utils.Utils.random(2) == 0 ? 1 : 0)); // 375 life points; one engine unit is ten
        int base = p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY), now = p.getSkills().getLevel(Skills.ARCHAEOLOGY);
        if (now < base + 2) { p.getSkills().set(Skills.ARCHAEOLOGY, base + 2); }
        p.sendMessage("You drink the cup of soil tea. It tastes earthy.");
        return true;
    }
    public static boolean handlesUse(int a, int b) { return teaPair(a, b) || teaPair(b, a); }
    static boolean teaPair(int a, int b) { if (a != CUP_OF_TEA) return false; for (int s : TEA_SOILS) if (s == b) return true; return false; }
    /** Using a cup of tea on one of the soils brews the soil tea from one of each of the five soils. */
    public static boolean brew(Player p) {
        if (p.getSkills().getLevel(Skills.COOKING) < 20) { p.sendMessage("You need a Cooking level of 20 to make a cup of soil tea."); return false; }
        Item[] in = new Item[TEA_SOILS.length + 1]; in[0] = new Item(CUP_OF_TEA, 1);
        for (int i = 0; i < TEA_SOILS.length; i++) in[i + 1] = new Item(TEA_SOILS[i], 1);
        if (!Native950Skilling.exchange(p, in, new Item[]{new Item(SOIL_TEA, 1)})) {
            p.sendMessage("You need a cup of tea with ancient gravel, fiery brimstone, saltwater mud, aerated sediment and earthen clay."); return false;
        }
        p.getSkills().addXp(Skills.COOKING, 5.0);
        p.sendMessage("You stir the soils into the tea.");
        return true;
    }

    // ------------------------------------------------------------------ auto-screener at excavation
    /**
     * Auto-screens the soils among one excavation's rewards when an active auto-screener is carried and the charge pack
     * has power: each soil is removed and rolled with the screening station's formula against the hotspot's own
     * materials. Returns the number of soils screened.
     */
    static int autoScreen(Player p, Native950ArchaeologyData.Hotspot site, List<Item> rewards) {
        if (p == null || site == null || !p.getInventory().containsItem(AUTO_SCREENER, 1)) return 0;
        int screened = 0, level = p.getSkills().getLevel(Skills.ARCHAEOLOGY);
        boolean powered = true;
        List<Item> keep = new ArrayList<>(), made = new ArrayList<>();
        for (Item it : rewards) {
            if (!powered || !Native950ArchaeologyItems.isSoil(it.getId())) { keep.add(it); continue; }
            if (!drain(p, SCREEN_UNITS)) { powered = false; keep.add(it); p.sendMessage("Your charge pack has run out of power for the auto-screener."); continue; }
            screened++;
            if (!Native950Archaeology.screeningYields(level, com.rs.utils.Utils.random(2550000))) continue;
            int id = Native950Archaeology.roll(site.materials, site.materialWeights, site.materialTotal, com.rs.utils.Utils.random(site.materialTotal));
            if (id > 0) made.add(new Item(id, 1));
        }
        rewards.clear(); rewards.addAll(keep); rewards.addAll(made);
        return screened;
    }
    /** Wiki: "This also applies to material caches; any soil obtained from caches will be screened for only the material
     * available at the cache." */
    static int autoScreenCache(Player p, int material, List<Item> rewards) {
        if (p == null || material <= 0 || !p.getInventory().containsItem(AUTO_SCREENER, 1)) return 0;
        int screened = 0, level = p.getSkills().getLevel(Skills.ARCHAEOLOGY);
        boolean powered = true;
        List<Item> keep = new ArrayList<>(), made = new ArrayList<>();
        for (Item it : rewards) {
            if (!powered || !Native950ArchaeologyItems.isSoil(it.getId())) { keep.add(it); continue; }
            if (!drain(p, SCREEN_UNITS)) { powered = false; keep.add(it); p.sendMessage("Your charge pack has run out of power for the auto-screener."); continue; }
            screened++;
            if (Native950Archaeology.screeningYields(level, com.rs.utils.Utils.random(2550000))) made.add(new Item(material, 1));
        }
        rewards.clear(); rewards.addAll(keep); rewards.addAll(made);
        return screened;
    }
    /** A raw charge-pack drain (the device is not an augmented item, so {@code Native950ChargePack.spend} does not apply). */
    static boolean drain(Player p, long units) {
        byte[] raw = Native950FeatureState.stored(p).get(Native950ChargePack.TAG);
        Native950ChargePack.Balance b = Native950ChargePack.Balance.decode(raw);
        if (!b.valid || !b.installed || b.units < units) return false;
        Native950FeatureState.put(p, Native950ChargePack.TAG, new Native950ChargePack.Balance(true, b.units - units).encode());
        return true;
    }
    /** A Guild purchase unlocks the project; the player must still discover it at the workbench. */
    static void discoverBlueprint(Player p) {
        Native950InventionUnlocks.publish(p);
        p.sendMessage("You can now discover the auto-screener v1.080 at an inventor's workbench.");
    }
}
