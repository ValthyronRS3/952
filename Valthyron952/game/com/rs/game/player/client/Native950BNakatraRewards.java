package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nakatra's rewards from {@code R/bosses/nakatra/loot.tsv} (wiki "Nakatra, Devourer Eternal" rev 37176423 Drops sections,
 * Template:Sanctum of Rebirth common drops rev 36960822). Every damaging participant gets their own roll set in the
 * Sanctum of Rebirth Treasure chest ("After defeating a boss, their loot is accordingly placed in the Sanctum of Rebirth
 * Treasure chest"; per-player rolls APX-nakatra-group-loot). The pet token (Nefthys' tooth) is rolled by the framework
 * from pets.properties for every recipient.
 */
final class Native950BNakatraRewards {
    static final class Row {
        final String group; final int item, low, high, numerator, denominator;
        Row(Map<String, String> m) {
            group = Native950BossDataTable.required(m, "group");
            item = Native950BossDataTable.integer(m, "itemId"); low = Native950BossDataTable.integer(m, "low"); high = Native950BossDataTable.integer(m, "high");
            numerator = Native950BossDataTable.integer(m, "numerator"); denominator = Native950BossDataTable.integer(m, "denominator");
            if (Long.parseLong(Native950BossDataTable.required(m, "revid")) <= 0 || numerator < 0 || denominator < 1 || numerator > denominator || low > high)
                throw new IllegalStateException("Bad Nakatra loot row " + m);
        }
        Item roll(Native950BossRandom r) { return item < 0 ? null : new Item(item, r.between(low, high)); }
    }

    static final Map<String, List<Row>> TABLE = load();

    private static Map<String, List<Row>> load() {
        Map<String, List<Row>> out = new LinkedHashMap<String, List<Row>>();
        for (Map<String, String> m : Native950BossDataTable.load(Native950BNakatra.KEY, "loot.tsv")) {
            Row r = new Row(m);
            out.computeIfAbsent(r.group, k -> new ArrayList<Row>()).add(r);
        }
        for (String g : new String[]{"relic", "common", "commonRare", "scripture", "weapon", "rate", "rateHard", "weaponRate", "weaponRateHard", "shardHard", "commonRolls", "commonRollsHard", "tertiary", "journal"})
            if (!out.containsKey(g)) throw new IllegalStateException("Nakatra loot group missing: " + g);
        return Collections.unmodifiableMap(out);
    }

    private Native950BNakatraRewards() { }

    static Row one(String group) { return TABLE.get(group).get(0); }

    /** Weighted pick from a group whose rows share one denominator scale (mixed /1000 and /2000 rows are normalised). */
    static Row pick(String group, Native950BossRandom r) {
        List<Row> rows = TABLE.get(group);
        long lcm = 1;
        for (Row row : rows) lcm = lcm(lcm, row.denominator);
        long total = 0;
        for (Row row : rows) total += (long) row.numerator * (lcm / row.denominator);
        if (total != lcm) throw new IllegalStateException("Nakatra loot group " + group + " does not total 1: " + total + "/" + lcm);
        long roll = r.between(0, (int) lcm - 1);
        for (Row row : rows) { roll -= (long) row.numerator * (lcm / row.denominator); if (roll < 0) return row; }
        throw new IllegalStateException("unreachable");
    }

    static long lcm(long a, long b) { return a / gcd(a, b) * b; }
    static long gcd(long a, long b) { return b == 0 ? a : gcd(b, a % b); }

    static boolean chance(Row rate, Native950BossRandom r) { return r.chance((double) rate.numerator / rate.denominator); }

    /**
     * One player's loot. {@code kills} = this player's Nakatra kills before this one (normal + hard), used by Death and
     * Devourers: "Starting from the second kill, the denominator is decreased by 1 for every kill until the drop becomes
     * guaranteed at 16 kills".
     */
    static List<Item> roll(boolean hard, int kills, boolean hasJournal, Native950BossRandom r) {
        List<Item> items = new ArrayList<Item>();
        if (chance(one(hard ? "rateHard" : "rate"), r)) items.add(pick("scripture", r).roll(r));
        if (chance(one(hard ? "weaponRateHard" : "weaponRate"), r)) items.add(pick("weapon", r).roll(r));
        if (hard && chance(one("shardHard"), r)) items.add(one("shardHard").roll(r));
        items.add(pick("relic", r).roll(r));
        int rolls = one(hard ? "commonRollsHard" : "commonRolls").low;
        for (int i = 0; i < rolls; i++) {
            Row row = pick("common", r);
            items.add(row.item < 0 ? pick("commonRare", r).roll(r) : row.roll(r));
        }
        for (Row t : TABLE.get("tertiary")) if (r.chance((double) t.numerator / t.denominator)) items.add(t.roll(r));
        if (!hasJournal) {
            Row journal = one("journal");
            int killNumber = kills + 1;
            int denominator = Math.max(1, journal.denominator - Math.max(0, killNumber - 1));
            if (r.chance(1.0D / denominator)) items.add(journal.roll(r));
        }
        return merge(items);
    }

    static List<Item> merge(List<Item> items) {
        Map<Integer, Integer> amounts = new LinkedHashMap<Integer, Integer>();
        for (Item i : items) if (i != null && i.getAmount() > 0) amounts.merge(i.getId(), i.getAmount(), Integer::sum);
        List<Item> out = new ArrayList<Item>();
        for (Map.Entry<Integer, Integer> e : amounts.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        return out;
    }

    /** The battle's loot policy: every ranked (damaging, present) player gets their own chest contents. */
    static Native950BossLoot.Policy policy() {
        return Native950BossLoot.Policy.custom((battle, killed, kit) -> {
            for (Player p : kit.ranking().keySet()) {
                int kills = Native950BossKillCount.kills(p, Native950BNakatra.KEY) + Native950BossKillCount.hardModeKills(p, Native950BNakatra.KEY);
                List<Item> items = roll(battle.hardMode(), kills, kit.owns(p, Native950BNakatra.DEATH_AND_DEVOURERS), kit.random());
                kit.award(p, items, Native950BossLoot.Destination.CONTAINER);
            }
        });
    }
}
