package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/**
 * BOSSES10 amascut: the treasure (wiki "Amascut, the Devourer" revid 37182388, "Drops" and "Drop mechanics"). Each kill makes
 * five loot piles, split by team size (base tank first, then top damage); each pile rolls the potions, supplies, salvage and
 * miscellaneous tables once, the rare table at its enrage chance and the three unique tables. Loot is kept in the treasure
 * chest (reward custody, tag 41) and claimed from the arena chest or the chest outside the Golden Palace.
 */
final class Native950BAmascutRewards {
    private Native950BAmascutRewards() { }

    static final class Row { final String table, mode, name, rarity; final int item, low, high; Row(String t, String m, int i, String n, int lo, int hi, String r) { table = t; mode = m; item = i; name = n; low = lo; high = hi; rarity = r; } }
    static final List<Row> ROWS = load();

    static List<Row> load() {
        List<Row> rows = new ArrayList<>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BAmascut.KEY, "loot.tsv"))
            rows.add(new Row(Native950BossDataTable.required(m, "table"), Native950BossDataTable.required(m, "mode"), Native950BossDataTable.integer(m, "item"),
                Native950BossDataTable.required(m, "name"), Native950BossDataTable.integer(m, "qtyLow"), Native950BossDataTable.integer(m, "qtyHigh"), Native950BossDataTable.required(m, "rarity")));
        return Collections.unmodifiableList(rows);
    }

    static String mode(int enrage) {
        switch (Native950BAmascutData.column(enrage)) {
            case 0: return "normal"; case 1: return "e100"; case 2: return "e500"; case 3: return "e750"; case 4: return "e1000"; default: return "e2000";
        }
    }
    static List<Row> rows(String table, int enrage) {
        String mode = mode(enrage);
        List<Row> out = new ArrayList<>();
        for (Row r : ROWS) if (r.table.equals(table) && r.mode.equals(mode)) out.add(r);
        return out;
    }
    static Row tertiary(int item, int enrage) {
        String mode = enrage > 0 ? "Hard_mode" : "normal";
        for (Row r : ROWS) if (r.table.equals("tertiary") && r.mode.equals(mode) && r.item == item) return r;
        throw new IllegalStateException("Missing Amascut tertiary " + item);
    }
    /** "n/d" -> probability. */
    static double fraction(String rarity) {
        String[] f = rarity.split("/");
        if (f.length != 2) throw new IllegalArgumentException("Not a fraction: " + rarity);
        return Double.parseDouble(f[0].replace(",", "")) / Double.parseDouble(f[1].replace(",", ""));
    }

    static void verify() {
        for (String t : new String[]{"potions", "supplies", "salvage", "misc", "rare", "weapon", "nexus"})
            for (int enrage : Native950BAmascutData.COLUMNS) if (rows(t, enrage).isEmpty()) throw new IllegalStateException("Amascut loot table " + t + " empty for " + enrage);
    }

    static Item roll(Row r, Native950BossRandom random) { return new Item(r.item, random.between(r.low, r.high)); }
    static Row uniform(List<Row> rows, Native950BossRandom random) { return rows.get(random.between(0, rows.size() - 1)); }
    static Row weighted(List<Row> rows, Native950BossRandom random) {
        double total = 0; for (Row r : rows) total += fraction(r.rarity);
        double roll = random.unit() * total;
        for (Row r : rows) { roll -= fraction(r.rarity); if (roll < 0) return r; }
        return rows.get(rows.size() - 1);
    }

    /** One loot pile: "4 common sub-tables, as well as the chance to receive unique rewards". */
    static List<Item> pile(int enrage, Native950BossRandom random) {
        List<Item> items = new ArrayList<>();
        for (String t : new String[]{"potions", "supplies", "salvage", "misc"}) items.add(roll(uniform(rows(t, enrage), random), random));
        if (random.chance(1D / Native950BAmascutData.value("rareDenominator", enrage))) items.add(roll(weighted(rows("rare", enrage), random), random));
        if (random.chance(1D / Native950BAmascutData.value("weaponDenominator", enrage))) items.add(roll(weighted(rows("weapon", enrage), random), random));
        int shard = Native950BAmascutData.value("shardDenominator", enrage);
        if (shard > 0 && random.chance(1D / shard)) items.add(new Item(57128, 1));
        if (random.chance(1D / Native950BAmascutData.value("nexusDenominator", enrage))) items.add(new Item(59358, 1));
        return items;
    }

    /** Piles per player: 5 players 1 each; 4 players base tank 2; 3 players base tank 2 and top damage 2; 2 players base 3, other 2. */
    static Map<Player, Integer> piles(List<Player> team, Player base, List<Player> byDamage) {
        Map<Player, Integer> out = new LinkedHashMap<>();
        for (Player p : team) out.put(p, 1);
        if (team.isEmpty()) return out;
        if (base == null || !team.contains(base)) base = byDamage.isEmpty() ? team.get(0) : byDamage.get(0);
        int extra = 5 - team.size();
        List<Player> order = new ArrayList<>();
        order.add(base);
        for (Player p : byDamage) if (!order.contains(p) && team.contains(p)) order.add(p);
        for (Player p : team) if (!order.contains(p)) order.add(p);
        if (team.size() == 1) { out.put(base, 5); return out; }
        if (team.size() == 2) { out.put(base, 3); out.put(order.get(1), 2); return out; }
        for (int i = 0; i < extra; i++) out.merge(order.get(i % order.size()), 1, Integer::sum);
        return out;
    }

    static void allocate(Native950BAmascutEncounter e, Native950BossLoot.Kit kit) {
        Map<Player, Integer> ranking = kit.ranking();
        List<Player> byDamage = new ArrayList<>(ranking.keySet());
        byDamage.removeIf(p -> ranking.getOrDefault(p, 0) <= 0);
        byDamage.sort((a, b) -> Integer.compare(ranking.getOrDefault(b, 0), ranking.getOrDefault(a, 0)));
        List<Player> team = new ArrayList<>(byDamage.subList(0, Math.min(5, byDamage.size())));
        Player base = null; int most = -1;
        for (Map.Entry<Player, Integer> t : e.tankTicks.entrySet()) if (team.contains(t.getKey()) && t.getValue() > most) { most = t.getValue(); base = t.getKey(); }
        Map<Player, Integer> piles = piles(team, base, byDamage);
        for (Map.Entry<Player, Integer> entry : piles.entrySet()) {
            Player p = entry.getKey();
            List<Item> items = new ArrayList<>();
            for (int i = 0; i < entry.getValue(); i++) items.addAll(pile(e.enrage, kit.random()));
            // Tertiary: Memoirs "Only dropped if not already unlocked"; Amascut's crown 1/500. The pet (Amascut's promise) is rolled by the framework.
            if (!kit.owns(p, 59321)) items.add(new Item(59321, 1));
            if (kit.random().chance(fraction(tertiary(63084, e.enrage).rarity))) items.add(new Item(63084, 1));
            if (e.enrage >= 2000 && !kit.owns(p, 59319)) items.add(new Item(59319, 1));   // "Unlocked automatically after defeating Amascut, the Devourer at 2,000% enrage"
            kit.award(p, merge(items), Native950BossLoot.Destination.CONTAINER);
        }
    }

    static List<Item> merge(List<Item> items) {
        Map<Integer, Integer> by = new LinkedHashMap<>();
        for (Item i : items) by.merge(i.getId(), i.getAmount(), Integer::sum);
        List<Item> out = new ArrayList<>();
        for (Map.Entry<Integer, Integer> m : by.entrySet()) out.add(new Item(m.getKey(), m.getValue()));
        return out;
    }

    // ------------------------------------------------------------------ the chests
    static void search(Player p) {
        List<Item> stored = Native950BossRewardContainers.contents(p, Native950BAmascut.KEY);
        if (stored.isEmpty()) { p.sendMessage("The chest is empty."); refreshChest(p); return; }
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Amascut, the Devourer's Treasure", "Take to backpack", "Send to bank", "Cancel"); }
            public void run(int i, int c) {
                end();
                if (c == OPTION_1) Native950BossRewardContainers.claimAvailable(p, Native950BAmascut.KEY, Native950BossLoot.Destination.BACKPACK);
                else if (c == OPTION_2) Native950BossRewardContainers.claimAvailable(p, Native950BAmascut.KEY, Native950BossLoot.Destination.BANK);
                refreshChest(p);
            }
            public void finish() { }
        });
    }

    /** The chest outside the palace appears while the player has loot stored ("can also store loot from multiple kills"). */
    static void refreshChest(Player p) {
        if (p == null || !p.isNative950()) return;
        Native950BossLairState.set(p, Native950BAmascut.CHEST_BIT, Native950BossRewardContainers.contents(p, Native950BAmascut.KEY).isEmpty() ? 0 : 1);
    }
}
