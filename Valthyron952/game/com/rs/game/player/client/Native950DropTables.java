package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;

/**
 * RS3 monster drops for placed attackable identities, from the wiki tables harvested into
 * {@code resources/native950/drops-950.tsv} (page, revision id, section and printed rarity per row).
 *
 * <p>Model (runescape.wiki/w/Drops, /w/Drop_table, /w/Rare_drop_table): every ALWAYS row drops; PRE rows are
 * tried in wiki order and the first hit replaces the main roll; otherwise the MAIN table is rolled once (or
 * the page's declared roll count) and any probability the page does not assign is "nothing"; each TERTIARY
 * group is rolled once, rows inside one group being "similarly classed" and mutually exclusive. Charms are
 * not in this table ({@link Native950SummoningCharms}); the sealed easy clue row is exposed through
 * {@link #easyClue(int)} and dropped by {@link Native950Clues}, which owns the soft cap of 25.</p>
 *
 * <p>Identities with no usable wiki table keep the 910 table in {@link Native950NpcDrops} and are listed in
 * the resource's {@code F} records with the reason. Every item and NPC the table binds is SHA-256 pinned in
 * {@code drops-950.properties} and checked against the selected cache before the first roll.</p>
 */
public final class Native950DropTables {
    public static final String RESOURCE = "/native950/drops-950.tsv";
    public static final String PINS = "/native950/drops-950.properties";
    /** Sealed clue scroll (easy): runescape.wiki/w/Sealed_clue_scroll_(easy), 950 item 42006. */
    public static final int EASY_CLUE = 42006;

    public enum Kind { ALWAYS, PRE, MAIN, TERT }

    /** Random source; tests substitute a scripted sequence. */
    public interface Rolls {
        /** Uniform in [0, 1). */
        double unit();
        /** Uniform integer in [low, high]. */
        int between(int low, int high);
    }

    public static final Rolls LIVE = new Rolls() {
        public double unit() { return ThreadLocalRandom.current().nextDouble(); }
        public int between(int low, int high) { return low >= high ? low : ThreadLocalRandom.current().nextInt(low, high + 1); }
    };

    public static final class Row {
        public final Kind kind;
        public final String group, name, section, rarity;
        public final int itemId, low, high;
        final int[][] choices;
        /** Exact numerator/denominator when the wiki value is a fraction; {@code chance} is their quotient. */
        public final long numerator, denominator;
        public final double chance;
        Row(Kind kind, String group, int itemId, int low, int high, int[][] choices, long numerator, long denominator,
                double chance, String name, String section, String rarity) {
            this.kind = kind; this.group = group; this.itemId = itemId; this.low = low; this.high = high;
            this.choices = choices; this.numerator = numerator; this.denominator = denominator; this.chance = chance;
            this.name = name; this.section = section; this.rarity = rarity;
        }
        public boolean nothing() { return itemId == 0; }
    }

    public static final class Table {
        public final String key, page, group, timestamp, mainScale;
        public final long revid;
        public final int mainRolls;
        final List<Row> always = new ArrayList<Row>(), pre = new ArrayList<Row>(), main = new ArrayList<Row>();
        final Map<String, List<Row>> tertiary = new LinkedHashMap<String, List<Row>>();
        Table(String key, String page, long revid, String timestamp, String group, int mainRolls, String mainScale) {
            this.key = key; this.page = page; this.revid = revid; this.timestamp = timestamp; this.group = group;
            this.mainRolls = mainRolls; this.mainScale = mainScale;
        }
        public List<Row> rows() {
            List<Row> out = new ArrayList<Row>(always); out.addAll(pre); out.addAll(main);
            for (List<Row> g : tertiary.values()) out.addAll(g);
            return Collections.unmodifiableList(out);
        }
        public double mainTotal() { double t = 0; for (Row r : main) t += r.chance; return t; }
        public int tertiaryGroups() { return tertiary.size(); }
    }

    static final class Data {
        final Map<Integer, Table> byNpc = new HashMap<Integer, Table>();
        final Map<Integer, String> fallback = new HashMap<Integer, String>();
        final Map<String, Table> byKey = new LinkedHashMap<String, Table>();
    }

    private static final Data DATA = load();
    private static final Properties PIN = loadPins();
    private static volatile Object verifiedStore;

    private Native950DropTables() { }

    public static Table table(int npcId) { return DATA.byNpc.get(npcId); }
    /** Why an identity has no wiki table (the harvest's reason), or null when it has one or was never placed. */
    public static String fallbackReason(int npcId) { return DATA.fallback.get(npcId); }
    public static int tableCount() { return DATA.byKey.size(); }
    public static int npcCount() { return DATA.byNpc.size(); }
    public static int fallbackCount() { return DATA.fallback.size(); }

    /** The easy-clue tertiary row of this identity's wiki table (numerator/denominator exact), or null. */
    public static Row easyClue(int npcId) {
        Table t = DATA.byNpc.get(npcId);
        if (t == null) return null;
        for (List<Row> g : t.tertiary.values()) for (Row r : g) if (r.itemId == EASY_CLUE) return r;
        for (Row r : t.pre) if (r.itemId == EASY_CLUE) return r;
        return null;
    }

    /**
     * One kill's loot from a wiki table. The easy clue is not emitted here (its owner applies the soft cap), and a
     * tertiary group that rolls the clue therefore yields nothing else, preserving the group's exclusivity.
     */
    public static List<Item> roll(Table table, Rolls random, boolean doubleDrops) {
        List<Item> out = new ArrayList<Item>();
        if (table == null || random == null) return out;
        for (Row r : table.always) emit(out, r, random, doubleDrops);
        boolean preHit = false;
        for (Row r : table.pre) {
            // A pre-rolled easy clue (a few pages mark it "Rolls separately, first") is rolled by the clue owner.
            if (r.itemId == EASY_CLUE) continue;
            if (random.unit() < r.chance) { emit(out, r, random, doubleDrops); preHit = true; break; }
        }
        if (!preHit) for (int i = 0; i < table.mainRolls; i++) {
            Row hit = pick(table.main, random.unit());
            if (hit != null) emit(out, hit, random, doubleDrops);
        }
        for (List<Row> group : table.tertiary.values()) {
            Row hit = pick(group, random.unit());
            if (hit != null) emit(out, hit, random, doubleDrops);
        }
        return out;
    }

    private static Row pick(List<Row> rows, double u) {
        double c = 0;
        for (Row r : rows) { c += r.chance; if (u < c) return r; }
        return null;
    }

    private static void emit(List<Item> out, Row r, Rolls random, boolean doubleDrops) {
        if (r.itemId <= 0 || r.itemId == EASY_CLUE) return;
        int amount;
        if (r.choices != null) {
            int[] c = r.choices[random.between(0, r.choices.length - 1)];
            amount = random.between(c[0], c[1]);
        } else amount = random.between(r.low, r.high);
        if (doubleDrops && amount <= Integer.MAX_VALUE / 2) amount *= 2;
        if (amount > 0) out.add(new Item(r.itemId, amount));
    }

    /** True when this item id is pinned by the drop table and the selected cache still matches the pin. */
    public static boolean pinnedItem(int id) {
        if (PIN.getProperty("item." + id) == null) return false;
        verifyCacheBindings();
        return true;
    }

    /** True when this NPC id is bound by the drop table and the selected cache still matches the pin. */
    public static boolean pinnedNpc(int id) {
        if (PIN.getProperty("npc." + id) == null) return false;
        verifyCacheBindings();
        return true;
    }

    /** Every pinned item and NPC definition must hash exactly as harvested (index 19 items, index 18 NPCs). */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("Native950 drop tables require the selected read-only 950 cache");
        if (verifiedStore == Cache.STORE) return;
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            for (String key : PIN.stringPropertyNames()) {
                String[] p = key.split("\\.");
                int id = Integer.parseInt(p[1]);
                boolean item = p[0].equals("item");
                if (!item && !p[0].equals("npc")) throw new IllegalStateException("Unknown drop pin " + key);
                int index = item ? 19 : 18, shift = item ? 8 : 7;
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (raw == null) throw new IllegalStateException("Missing950 drop definition " + key);
                StringBuilder h = new StringBuilder();
                for (byte b : sha.digest(raw)) h.append(String.format("%02x", b & 255));
                if (!PIN.getProperty(key).equals(h.toString())) throw new IllegalStateException("Changed950 drop definition " + key);
            }
            for (Table t : DATA.byKey.values()) for (Row r : t.rows())
                if (r.itemId > 0 && PIN.getProperty("item." + r.itemId) == null)
                    throw new IllegalStateException("Unpinned drop item " + r.itemId + " in " + t.key);
            for (Integer npc : DATA.byNpc.keySet())
                if (PIN.getProperty("npc." + npc) == null) throw new IllegalStateException("Unpinned drop NPC " + npc);
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
        verifiedStore = Cache.STORE;
    }

    // ------------------------------------------------------------------------------------------ loading

    private static Properties loadPins() {
        Properties p = new Properties();
        try (InputStream in = Native950DropTables.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing " + PINS);
            p.load(in);
        } catch (IOException e) { throw new IllegalStateException(e); }
        return p;
    }

    private static Data load() {
        try (InputStream in = Native950DropTables.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException("Missing " + RESOURCE);
            return parse(new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (IOException e) { throw new IllegalStateException(e); }
    }

    static Data parse(BufferedReader reader) throws IOException { return parse(reader, true); }

    static Data parse(BufferedReader reader, boolean globalCatalogue) throws IOException {
        Data d = new Data();
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] f = line.split("\t", -1);
            switch (f[0]) {
                case "T": {
                    require(f.length == 10, line);
                    Table t = new Table(f[1], f[2], Long.parseLong(f[3]), f[4], f[5], Integer.parseInt(f[6]), f[7]);
                    require(t.mainRolls >= 1 && t.mainRolls <= 10 && d.byKey.put(t.key, t) == null, line);
                    break;
                }
                case "N": {
                    require(f.length == 6, line);
                    Table t = d.byKey.get(f[2]);
                    int npc = Integer.parseInt(f[1]);
                    require(t != null && npc > 0 && npc < 65535 && d.byNpc.put(npc, t) == null, line);
                    break;
                }
                case "R": {
                    require(f.length == 12, line);
                    Table t = d.byKey.get(f[1]);
                    require(t != null, line);
                    Kind kind = Kind.valueOf(f[2]);
                    int item = Integer.parseInt(f[4]), low = Integer.parseInt(f[5]), high = Integer.parseInt(f[6]);
                    int[][] choices = null;
                    if (!f[7].equals("-")) {
                        String[] c = f[7].split(";");
                        choices = new int[c.length][];
                        for (int i = 0; i < c.length; i++) {
                            String[] ab = c[i].split("-");
                            choices[i] = new int[]{Integer.parseInt(ab[0]), Integer.parseInt(ab[ab.length - 1])};
                            require(choices[i][0] >= 0 && choices[i][0] <= choices[i][1], line);
                        }
                    }
                    long num = 0, den = 0; double chance;
                    if (f[8].contains("/")) {
                        String[] nd = f[8].split("/");
                        num = Long.parseLong(nd[0]); den = Long.parseLong(nd[1]);
                        require(den > 0 && num >= 0 && num <= den, line);
                        chance = (double) num / (double) den;
                    } else chance = Double.parseDouble(f[8]);
                    require(chance >= 0 && chance <= 1 && low >= 0 && high >= low && item >= 0 && item < 65535, line);
                    require(item > 0 || kind == Kind.MAIN, line);
                    Row r = new Row(kind, f[3], item, low, high, choices, num, den, chance, f[9], f[10], f[11]);
                    if (kind == Kind.ALWAYS) { require(chance == 1, line); t.always.add(r); }
                    else if (kind == Kind.PRE) t.pre.add(r);
                    else if (kind == Kind.MAIN) t.main.add(r);
                    else {
                        List<Row> g = t.tertiary.get(f[3]);
                        if (g == null) t.tertiary.put(f[3], g = new ArrayList<Row>());
                        g.add(r);
                    }
                    break;
                }
                case "F": {
                    require(f.length == 5, line);
                    d.fallback.put(Integer.parseInt(f[1]), f[3] + ": " + f[4]);
                    break;
                }
                default: throw new IllegalStateException("Unknown drop record " + line);
            }
        }
        for (Table t : d.byKey.values()) {
            require(t.mainTotal() <= 1 + 1e-9, "main table over 1: " + t.key);
            for (List<Row> g : t.tertiary.values()) {
                double s = 0; boolean clue = false;
                for (Row r : g) { s += r.chance; clue |= r.itemId == EASY_CLUE; }
                require(s <= 1 + 1e-9, "tertiary group over 1: " + t.key);
                // The clue owner rolls the easy clue alone; a shared group would break exclusivity.
                require(!clue || g.size() == 1, "easy clue shares a tertiary group in " + t.key);
            }
        }
        require(!globalCatalogue || (d.byKey.size() >= 600 && d.byNpc.size() >= 1200), "drop table truncated");
        return d;
    }

    private static void require(boolean ok, String what) {
        if (!ok) throw new IllegalStateException("Malformed950 drop table: " + what);
    }
}
