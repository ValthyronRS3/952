package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSES10 kezalam: Kezalam's loot (wiki "Kezalam, the Wanderer" rev 37170886, Template:Sanctum of Rebirth common drops
 * rev 36960822, loot.tsv). Every damaging participant receives a personal roll set into the Sanctum of Rebirth Treasure
 * (reward container, DECISIONS addendum 8). Luck tiers are not modelled (LIMIT).
 */
final class Native950BKezalamLoot {
    static final String KEY = Native950BKezalam.KEY;
    static final class Row { final String group, name; final int item, low, high, weight, denominator; Row(Map<String, String> m) {
        group = m.get("group"); name = m.get("name"); item = Integer.parseInt(m.get("itemId")); low = Integer.parseInt(m.get("low"));
        high = Integer.parseInt(m.get("high")); weight = Integer.parseInt(m.get("weight")); denominator = Integer.parseInt(m.get("denominator"));
        if (low > high || weight < 1 || denominator < 1 || item < 0) throw new IllegalArgumentException("Bad Kezalam loot row " + name); } }
    static final List<Row> ROWS = load();
    private Native950BKezalamLoot() { }

    private static List<Row> load() {
        List<Row> rows = new ArrayList<Row>();
        for (Map<String, String> m : Native950BossDataTable.load(KEY, "loot.tsv")) rows.add(new Row(m));
        for (String g : new String[]{"relic", "common", "rare"}) {
            int total = 0, denominator = -1;
            for (Row r : rows) if (r.group.equals(g)) { total += r.weight; if (denominator < 0) denominator = r.denominator; else if (denominator != r.denominator) throw new IllegalStateException("Mixed denominators in " + g); }
            if (total != denominator) throw new IllegalStateException("Kezalam " + g + " table weights " + total + " != " + denominator);
        }
        return Collections.unmodifiableList(rows);
    }
    static List<Row> group(String g) { List<Row> out = new ArrayList<Row>(); for (Row r : ROWS) if (r.group.equals(g)) out.add(r); return out; }
    static Row weighted(String g, Native950BossRandom random) {
        List<Row> rows = group(g);
        int roll = random.between(0, rows.get(0).denominator - 1);
        for (Row r : rows) { if (roll < r.weight) return r; roll -= r.weight; }
        throw new IllegalStateException("weighted roll fell through " + g);
    }
    static Row named(String g, int item) { for (Row r : group(g)) if (r.item == item) return r; throw new IllegalArgumentException("No " + g + " row " + item); }
    static Item item(Row r, Native950BossRandom random) { return new Item(r.item, random.between(r.low, r.high)); }

    /** One player's loot for one kill. {@code killNumber} = this player's Kezalam kill count including this kill. */
    static List<Item> roll(Native950BossRandom random, boolean hard, int killNumber, boolean beastBookUnlocked) {
        Native950BossAttacks a = Native950BossAttacks.load(KEY);
        List<Item> items = new ArrayList<Item>();
        // Unique: "There is a 1/125 chance of rolling the unique table" (hard mode 1/100), then a 1/2 roll for each item.
        if (random.between(0, a.constant(hard ? "uniqueRateHard" : "uniqueRate") - 1) == 0) items.add(item(weighted("unique", random), random));
        // Relic: "There is a guaranteed chance of rolling the relic table."
        items.add(item(weighted("relic", random), random));
        // Common: "a guaranteed chance of rolling two times on the common table" (hard mode four times).
        int rolls = a.constant(hard ? "commonRollsHard" : "commonRolls");
        for (int i = 0; i < rolls; i++) {
            Row r = weighted("common", random);
            if (r.item == 0) r = weighted("rare", random);
            items.add(item(r, random));
        }
        // Tertiary rows.
        Row manuscript = named("tertiary", 57127), head = named("tertiary", 63500), book = named("tertiary", 57122);
        if (random.between(0, manuscript.denominator - 1) == 0) items.add(new Item(manuscript.item, 1));
        if (!beastBookUnlocked) {
            int denominator = beastBookDenominator(book.denominator, killNumber);
            if (random.between(0, denominator - 1) == 0) items.add(new Item(book.item, 1));
        }
        if (random.between(0, head.denominator - 1) == 0) items.add(new Item(head.item, 1));
        return merge(items);
    }
    /** "Starting from the second kill, the denominator is decreased by 1 for every kill until the drop becomes guaranteed at 16 kills." */
    static int beastBookDenominator(int base, int killNumber) { return Math.max(1, base - Math.max(0, killNumber - 1)); }
    static List<Item> merge(List<Item> items) {
        LinkedHashMap<Integer, Integer> m = new LinkedHashMap<Integer, Integer>();
        for (Item i : items) m.merge(i.getId(), i.getAmount(), Integer::sum);
        List<Item> out = new ArrayList<Item>();
        for (Map.Entry<Integer, Integer> e : m.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        return out;
    }

    static Native950BossLoot.Policy policy(Native950BKezalamEncounter e) {
        return Native950BossLoot.Policy.custom((battle, npc, kit) -> {
            for (Player p : kit.ranking().keySet()) {
                int kills = Native950BossKillCount.kills(p, KEY) + Native950BossKillCount.hardModeKills(p, KEY);
                boolean unlocked = Native950BKezalamSanctum.flag(p, Native950BKezalamSanctum.FLAG_BEAST_BOOK) || kit.owns(p, 57122);
                List<Item> items = roll(kit.random(), battle.hardMode(), kills, unlocked);
                for (Item i : items) if (i.getId() == 57122) Native950BKezalamSanctum.setFlag(p, Native950BKezalamSanctum.FLAG_BEAST_BOOK, true);
                kit.award(p, items, Native950BossLoot.Destination.CONTAINER);
            }
        });
    }
}
