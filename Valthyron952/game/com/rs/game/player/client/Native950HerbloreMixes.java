package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.Pots;
import com.rs.utils.Utils;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SKILLS11 herblore: drinking barbarian mixes (the 26 mix recipes are rows of the cache-driven Herblore table, group "mix").
 *
 * <p>RS3 wiki "Barbarian mix" (read 28 Sep 2026): "All mixes that only require roe will heal 300 life points per dose. All mixes
 * that require caviar heal 600 life points per dose, with an exception of energy and combat mixes ... Apart from healing, all
 * potions have the same effect as their corresponding normal potion ... Barbarian mixes do not drain adrenaline when drunk."
 * Per-mix heal values: Template:Barbarian Potions table. "If the player drinks all doses or empties the potion, it will become a
 * regular empty vial" (Attack mix). The base effect is the ordinary potion's own {@link Pots} effect, looked up through the
 * two-dose base potion the cache record consumes, so the mix and its potion can never drift apart.</p>
 */
public final class Native950HerbloreMixes {
    private Native950HerbloreMixes() { }

    public static final int VIAL = 229;

    /** One mix: its two ids, the two-dose potion its record consumes, and the wiki heal in life points. */
    public static final class Mix {
        public final String name; public final int two, one, base, healLp;
        Mix(String name, int two, int one, int base, int healLp) { this.name = name; this.two = two; this.one = one; this.base = base; this.healLp = healLp; }
    }

    private static final Map<Integer, Mix> BY_ID = new LinkedHashMap<Integer, Mix>();
    private static final Map<String, Mix> BY_NAME = new LinkedHashMap<String, Mix>();
    private static void add(String name, int two, int one, int base, int healLp) {
        Mix m = new Mix(name, two, one, base, healLp);
        BY_ID.put(two, m); BY_ID.put(one, m); BY_NAME.put(name, m);
    }
    static {
        // name, (2), (1), base potion (2) consumed by the cache record (param 2655), heal LP (Template:Barbarian Potions table)
        add("Attack mix", 11429, 11431, 123, 300);
        add("Ranging mix", 27496, 27498, 27508, 300);
        add("Magic mix", 27500, 27502, 27516, 300);
        add("Relicym's mix", 11437, 11439, 4846, 300);
        add("Strength mix", 11443, 11441, 117, 300);
        add("Defence mix", 11457, 11459, 135, 600);
        add("Antipoison mix", 11433, 11435, 177, 300);
        add("Restore mix", 11449, 11451, 129, 300);
        add("Energy mix", 11453, 11455, 3012, 300);
        add("Agility mix", 11461, 11463, 3036, 600);
        add("Combat mix", 11445, 11447, 9743, 300);
        add("Prayer mix", 11465, 11467, 141, 600);
        add("Super attack mix", 11469, 11471, 147, 600);
        add("Super antipoison mix", 11473, 11475, 183, 600);
        add("Fishing mix", 11477, 11479, 153, 600);
        add("Super energy mix", 11481, 11483, 3020, 600);
        add("Hunting mix", 11517, 11519, 10002, 600);
        add("Super strength mix", 11485, 11487, 159, 600);
        add("Magic essence mix", 11489, 11491, 9023, 600);
        add("Super restore mix", 11493, 11495, 3028, 600);
        add("Super defence mix", 11497, 11499, 165, 600);
        add("Antipoison+ mix", 11501, 11503, 5947, 600);
        add("Antifire mix", 11505, 11507, 2456, 600);
        add("Super ranging mix", 11509, 11511, 171, 600);
        add("Super magic mix", 11513, 11515, 3044, 600);
        add("Zamorak mix", 11521, 11523, 191, 600);
    }

    public static Map<String, Mix> all() { return Collections.unmodifiableMap(BY_NAME); }
    public static Mix mix(int id) { return BY_ID.get(id); }
    public static boolean handles(int id, String option) { return "Drink".equalsIgnoreCase(option) && BY_ID.containsKey(id); }

    /** Cache identity: every id carries its mix name with the right dose, and the base names a two-dose potion. */
    public static void verifyCacheBindings() {
        for (Mix m : BY_NAME.values()) {
            check(m.two, m.name + " (2)"); check(m.one, m.name + " (1)");
            ItemDefinitions base = Native950CacheItems.definition(m.base);
            if (base == null || base.name == null || !base.name.endsWith("(2)")) throw new IllegalStateException("Changed 950 mix base " + m.base);
            ItemDefinitions record = ItemDefinitions.getItemDefinitions(m.two);
            if (record.getCSOpcode(2655, 0) != m.base) throw new IllegalStateException("Changed 950 mix record " + m.two);
        }
    }
    private static void check(int id, String name) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null || !name.equals(d.name)) throw new IllegalStateException("Changed 950 mix " + id + " (" + name + ")");
    }

    /** Backpack "Drink": the base potion's effect plus the mix heal; (2) -> (1) -> empty vial. Null on success. */
    public static String drink(Player p, int slot, int id) {
        Mix m = BY_ID.get(id);
        if (p == null || m == null) return "That is not a barbarian mix.";
        if (p.isDead() || p.isLocked() || p.hasFinished()) return "You cannot drink right now.";
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != id || held.getAmount() != 1) return "The item in that slot has changed.";
        if (p.getPotDelay() > Utils.currentTimeMillis()) return "You need to wait a moment before drinking again.";
        Pots.Pot pot = Pots.getPot(m.base);
        if (pot == null) return "Drinking that item is not available yet.";
        if (!p.getControlerManager().canPot(pot)) return "You cannot drink that here.";
        if (!pot.getEffect().canDrink(p)) return "That potion cannot be drunk right now.";
        boolean last = id == m.one;
        if (!Native950Skilling.exchangeSlot(p, slot, id, 1, new Item[]{new Item(last ? VIAL : m.one, 1)})) return "You cannot drink right now.";
        p.addPotDelay(Native950PotionEffects.DRINK_DELAY_MILLIS);
        Pots.applyStoredDose(p, pot);
        p.heal(m.healLp / Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP);
        p.refreshHitPoints();
        if (!p.isCantDoDefenceEmote()) p.setNextAnimationForce(new Animation(p.isUnderCombat() ? 18003 : 18000));
        p.getPackets().sendSound(4580, 0, 1);
        p.sendMessage("You drink some of your " + m.name.toLowerCase() + ".", true);
        p.sendMessage(last ? "You finish the last of your potion and are left with an empty vial." : "You have 1 dose remaining.", true);
        return null;
    }
}
