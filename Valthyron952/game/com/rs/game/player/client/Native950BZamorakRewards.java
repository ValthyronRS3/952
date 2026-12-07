package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950BZamorakRules.Band;
import com.rs.game.player.client.Native950BZamorakRules.Mode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BOSSES10 zamorak: rewards of a completed encounter (wiki "Zamorak, Lord of Chaos" rev 37188711, sections Drops and
 * Drop mechanics). Every participant who damaged the encounter gets personal loot into the World Guardian's treasure
 * (a reward container, tag 41): common loot bought with the enrage's points (1/13 per section, costs from loot.tsv), a
 * signature roll (rewards.tsv chance with bad luck mitigation at 100 %+), the tertiary Jewels of Zamorak (1/300 solo,
 * 1/500 group, threshold 100, not in story mode) and Zamorak's Edict runes (1/500).
 *
 * <p>Saved per player (module 152 slot 0, ten ints): 0 best solo enrage, 1 best group enrage, 2 last chosen enrage,
 * 3 solo kills, 4 group kills, 5 dry kills, 6 mitigation, 7 bow-piece mask, 8 last mode. Slot 15 is the framework's KC
 * record. Budget 128 bytes.
 */
final class Native950BZamorakRewards {
    static final String KEY = Native950BZamorakRules.KEY;
    static final int SLOT = 0, BEST_SOLO = 0, BEST_GROUP = 1, LAST_ENRAGE = 2, KILLS_SOLO = 3, KILLS_GROUP = 4, DRY = 5, MITIGATION = 6, BOW = 7, LAST_MODE = 8;
    static final int JEWELS = 53454, EDICT_RUNES = 63081, CODEX_LOST = 53388, CHAOS_ROAR = 53444;
    static final int[] HAVOC = {53375, 53378, 53381, 53384};
    static final int[] BOW_PIECES = {53332, 53334, 53336};
    static final int PET_STRUCT = 46288;

    private Native950BZamorakRewards() { }

    // ------------------------------------------------------------------ state
    static int get(Player p, int index) { return Native950BossState.getInt(p, KEY, SLOT, index); }
    static void put(Player p, int index, int value) {
        if (!Native950BossState.setInt(p, KEY, SLOT, index, value)) throw new IllegalStateException("Zamorak progress could not be saved");
    }

    // ------------------------------------------------------------------ loot table (loot.tsv)
    static final class Row {
        final String section; final int itemId, low, high, cost, share;
        Row(String section, int itemId, int low, int high, int cost, int share) { this.section = section; this.itemId = itemId; this.low = low; this.high = high; this.cost = cost; this.share = share; }
    }
    private static List<Row> rows;
    static synchronized List<Row> rows() {
        if (rows == null) {
            List<Row> out = new ArrayList<Row>();
            for (Map<String, String> m : Native950BossDataTable.load(KEY, "loot.tsv"))
                out.add(new Row(Native950BossDataTable.required(m, "section"), Native950BossDataTable.integer(m, "itemId"), Native950BossDataTable.integer(m, "low"),
                    Native950BossDataTable.integer(m, "high"), Native950BossDataTable.integer(m, "cost"), Native950BossDataTable.integer(m, "share")));
            rows = Collections.unmodifiableList(out);
        }
        return rows;
    }
    static List<String> sections() {
        List<String> out = new ArrayList<String>();
        for (Row r : rows()) if (!out.contains(r.section)) out.add(r.section);
        return out;
    }

    /**
     * "These points are then spent when rolling on the common loot table. There is an equal 1/13 chance of hitting each
     * section". A section costing more than the points left is re-drawn among the affordable ones (APX-zamorak-19).
     */
    static List<Item> commonLoot(int points, Native950BossRandom random) {
        Map<Integer, Integer> out = new LinkedHashMap<Integer, Integer>();
        List<String> sections = sections();
        int left = points, guard = 0;
        while (left > 0 && guard++ < 1000) {
            List<String> affordable = new ArrayList<String>();
            for (String s : sections) if (cost(s) <= left) affordable.add(s);
            if (affordable.isEmpty()) break;
            String s = sections.get(random.between(0, sections.size() - 1));
            if (cost(s) > left) s = affordable.get(random.between(0, affordable.size() - 1));
            left -= cost(s);
            Row r = pick(s, random);
            int amount = random.between(r.low, r.high);
            Integer before = out.get(r.itemId);
            out.put(r.itemId, (before == null ? 0 : before) + amount);
        }
        List<Item> items = new ArrayList<Item>();
        for (Map.Entry<Integer, Integer> e : out.entrySet()) items.add(noted(e.getKey(), e.getValue()));
        return items;
    }

    /** Stacks of non-stackable drops (raw rocktail 30-45, accursed ashes 10-12 ...) are given as banknotes, as boss loot is. */
    static Item noted(int id, int amount) {
        if (amount <= 1 || Cache.STORE == null) return new Item(id, amount);
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return !d.isStackable() && !d.isNoted() && d.certId > 0 ? new Item(d.certId, amount) : new Item(id, amount);
    }
    static int cost(String section) { for (Row r : rows()) if (r.section.equals(section)) return r.cost; throw new IllegalArgumentException(section); }
    static Row pick(String section, Native950BossRandom random) {
        int total = 0; for (Row r : rows()) if (r.section.equals(section)) total += r.share;
        int roll = random.between(1, total);
        for (Row r : rows()) if (r.section.equals(section) && (roll -= r.share) <= 0) return r;
        throw new IllegalStateException("empty section " + section);
    }

    // ------------------------------------------------------------------ signature
    /** 12.5-22.5 % bow piece, 36 % havoc (9 % each), 16.5 % Chaos Roar, the rest codex of lost knowledge (per band). */
    static int unique(Player p, Band band, Native950BossRandom random) {
        int roll = random.between(0, 999);
        if (roll < band.bowPermille) return bowPiece(p, random);
        roll -= band.bowPermille;
        if (roll < 360) return HAVOC[roll / 90];
        roll -= 360;
        if (roll < 165) return CHAOS_ROAR;
        return CODEX_LOST;
    }

    /** "Random part of the bow dropped first, then the next roll on this table guarantees one of the other two pieces, followed by the third." */
    static int bowPiece(Player p, Native950BossRandom random) {
        int mask = p == null ? 0 : get(p, BOW);
        List<Integer> missing = new ArrayList<Integer>();
        for (int i = 0; i < 3; i++) if ((mask & (1 << i)) == 0) missing.add(i);
        if (missing.isEmpty()) { missing.add(0); missing.add(1); missing.add(2); mask = 0; }
        int piece = missing.get(random.between(0, missing.size() - 1));
        mask |= 1 << piece;
        if (mask == 7) mask = 0;
        if (p != null) put(p, BOW, mask);
        return BOW_PIECES[piece];
    }

    /** One player's signature roll; updates the dry-kill counter and mitigation (only kills at 100 %+ build mitigation). */
    static boolean signature(Player p, Band band, Native950BossRandom random) {
        int dry = get(p, DRY), mitigation = get(p, MITIGATION);
        int denominator = Native950BZamorakRules.signatureDenominator(band, mitigation);
        boolean hit = random.chance(1.0 / denominator);
        if (hit) { put(p, DRY, 0); put(p, MITIGATION, 0); }
        else if (band.decrement > 0) { put(p, MITIGATION, Native950BZamorakRules.mitigationAfterDry(band, dry, mitigation)); put(p, DRY, dry + 1); }
        return hit;
    }

    // ------------------------------------------------------------------ allocation (custom loot policy)
    static void allocate(Native950BZamorakFight z, Native950BossLoot.Kit kit) {
        Band band = Native950BZamorakRules.band(z.mode, z.enrage);
        boolean solo = z.team <= 1;
        for (Player p : kit.ranking().keySet()) {
            List<Item> loot = new ArrayList<Item>(commonLoot(band.points, kit.random()));
            if (signature(p, band, kit.random())) loot.add(new Item(unique(p, band, kit.random()), 1));   // green-spore animation: LIMIT
            if (z.mode != Mode.STORY && !Native950BossPets.owned(p, PET_STRUCT) && !Native950BossPets.hasToken(p, JEWELS)) {
                double chance = Native950BossPets.chanceWithThreshold(Native950BossKillCount.kills(p, KEY), 0, solo ? 300 : 500, 100);
                if (kit.random().chance(Math.min(1, chance))) loot.add(new Item(JEWELS, 1));
            }
            if (kit.random().chance(1 / 500.0)) loot.add(new Item(EDICT_RUNES, 1));
            kit.award(p, loot, Native950BossLoot.Destination.CONTAINER);
        }
    }

    // ------------------------------------------------------------------ completion messages and enrage progression
    static void completed(Native950BZamorakFight z, List<Player> team, long ticks) {
        boolean solo = z.team <= 1;
        for (Player p : team) {
            int kills = get(p, solo ? KILLS_SOLO : KILLS_GROUP) + 1;
            put(p, solo ? KILLS_SOLO : KILLS_GROUP, kills);
            if (z.mode == Mode.HARD) {
                int index = solo ? BEST_SOLO : BEST_GROUP, best = get(p, index);
                if (z.enrage > best) {
                    put(p, index, z.enrage);
                    p.sendMessage("<col=ffff00>Your highest Zamorak enrage has increased by " + (z.enrage - best) + ", bringing your highest achieved enrage to "
                        + z.enrage + " for " + (solo ? "solo" : "group") + " encounters.</col>");
                }
            }
            p.sendMessage("<col=2dba14>Completion Time:</col> " + time(ticks));
            p.sendMessage("You have killed " + kills + " Zamorak, Lord of Chaos in " + (solo ? "solo" : "group") + " mode.");
            Native950LeaguesVarrock.zamorak(p, z.mode == Mode.HARD, z.enrage, solo);
        }
    }

    static String time(long ticks) {
        long ms = Math.max(0, ticks) * 600L;
        long minutes = ms / 60000L, seconds = (ms / 1000L) % 60L, tenths = (ms / 100L) % 10L;
        return String.format("%d:%02d.%d", minutes, seconds, tenths);
    }

    /** Collect everything from the World Guardian's treasure (inside the arena or "Collect boss loot" outside). */
    static void collect(Player p) {
        if (Native950BossRewardContainers.contents(p, KEY).isEmpty()) { p.sendMessage("You have no boss loot to collect."); return; }
        Native950BossRewardContainers.claimAvailable(p, KEY, Native950BossLoot.Destination.BACKPACK);
        if (!Native950BossRewardContainers.contents(p, KEY).isEmpty()) p.sendMessage("Make room in your backpack to collect the rest of your rewards.");
    }
}
