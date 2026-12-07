package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * big8 PASS 2 (arc): the kami loot tables and kami jars (RS3 wiki "&lt;kind&gt; bakami jar" / "&lt;kind&gt; orokami jar",
 * <i>Kami</i>, <i>Spirited Away</i>).
 *
 * <p>Pass 1 invented the loot (one item of a guessed list, 1-10 of it, masks 1 in 100). The sixteen jar pages publish
 * the real tables - rows, quantities, noted forms and rarities, masks included - kept in
 * {@code resources/native950/arc/arc-kami-loot-950.tsv}. "All kami will grant Hunter experience and an item from
 * their drop table when caught"; Sensei Seaworth's double-loot choice means "the loot table is rolled twice".
 *
 * <p><b>Jars.</b> "They may be caught barehanded or in an impling jar": carrying an impling jar (11260) the catch
 * fills it, giving the kind's jar (38772-38787, [Loot]); looting rolls the table once and gives the impling jar back
 * 9 times in 10. Jars sell at Spirited Away (Seaworth's Trade, container 814).
 */
final class Native950ArcKamiLoot {
    static final String TABLE = "/native950/arc/arc-kami-loot-950.tsv";
    static final int IMPLING_JAR = 11260, FIRST_JAR = 38772, LAST_JAR = 38787;

    static final class Row {
        final int item, min, max, num, den; final boolean noted; final String name;
        Row(int item, String name, int min, int max, boolean noted, int num, int den) {
            this.item = item; this.name = name; this.min = min; this.max = max; this.noted = noted; this.num = num; this.den = den;
        }
        double p() { return (double) num / den; }
    }

    private static List<Row>[] table;
    private static double[] jarBack;

    private Native950ArcKamiLoot() { }

    @SuppressWarnings("unchecked")
    static synchronized List<Row>[] table() {
        if (table != null) return table;
        List<Row>[] rows = new List[16];
        double[] back = new double[16];
        for (int i = 0; i < 16; i++) rows[i] = new ArrayList<>();
        try (InputStream in = Native950ArcKamiLoot.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing " + TABLE);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                int kind = Integer.parseInt(c[0]), item = Integer.parseInt(c[1]);
                Row row = new Row(item, c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4]), "1".equals(c[5]), Integer.parseInt(c[6]), Integer.parseInt(c[7]));
                if (item == IMPLING_JAR) back[kind] = row.p(); else rows[kind].add(row);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        for (int i = 0; i < 16; i++) {
            double sum = 0; for (Row row : rows[i]) sum += row.p();
            if (rows[i].isEmpty() || Math.abs(sum - 1.0) > 0.01 || back[i] <= 0) throw new IllegalStateException("Kami loot table " + i + " sums to " + sum);
        }
        table = rows; jarBack = back;
        return rows;
    }

    /** Cache identity: every loot row names its 950 item. */
    static void verifyCacheBindings() {
        for (List<Row> rows : table()) for (Row r : rows) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(r.item);
            String cacheName = d == null ? null : d.getName();
            if (cacheName == null || !cacheName.equals(r.name))
                throw new IllegalStateException("Kami loot item " + r.item + " is not " + r.name + " (" + cacheName + ")");
        }
    }

    /** One roll of kind {@code kind}'s table (0-7 bakami, 8-15 orokami). */
    static Item roll(int kind) {
        List<Row> rows = table()[kind];
        double pick = Native950ArcGathering.random.applyAsInt(1_000_000) / 1_000_000.0, at = 0;
        Row chosen = rows.get(rows.size() - 1);
        for (Row r : rows) { at += r.p(); if (pick < at) { chosen = r; break; } }
        int amount = chosen.min + (chosen.max > chosen.min ? Native950ArcGathering.random.applyAsInt(chosen.max - chosen.min + 1) : 0);
        int id = chosen.item;
        if (chosen.noted) { int note = Native950ArcMerchants.noted(id); if (note < 0) note = ItemDefinitions.getItemDefinitions(id).getCertId(); if (note > 0) id = note; }
        return new Item(id, amount);
    }

    /** Merges rolls into backpack-sized items (a non-stackable row of 2 is two items). */
    static Item[] expand(List<Item> rolls) {
        List<Item> out = new ArrayList<>();
        for (Item i : rolls) {
            if (ItemDefinitions.getItemDefinitions(i.getId()).isStackable() || i.getAmount() == 1) out.add(i);
            else for (int k = 0; k < i.getAmount(); k++) out.add(new Item(i.getId(), 1));
        }
        return out.toArray(new Item[0]);
    }

    static boolean isJar(int id) { return id >= FIRST_JAR && id <= LAST_JAR; }

    /** "Loot" on a kami jar: one roll, and the impling jar back 9 in 10. */
    static boolean loot(Player p, int slot, int jar) {
        if (!isJar(jar)) return false;
        int kind = jar - FIRST_JAR;
        List<Item> rolls = new ArrayList<>();
        rolls.add(roll(kind));
        table();
        if (Native950ArcGathering.random.applyAsInt(1_000_000) < (int) Math.round(jarBack[kind] * 1_000_000)) rolls.add(new Item(IMPLING_JAR, 1));
        Item[] out = expand(rolls);
        if (!Native950Skilling.canExchangeSlot(p, slot, jar, 1, out)) { p.sendMessage("You need more backpack space to loot the jar."); return false; }
        if (!Native950Skilling.exchangeSlot(p, slot, jar, 1, out)) return false;
        p.sendMessage("You release the spirit and find " + describe(rolls.get(0)) + " in the jar.");
        return true;
    }

    static String describe(Item i) { return i.getAmount() + " x " + ItemDefinitions.getItemDefinitions(i.getId()).getName(); }
}
