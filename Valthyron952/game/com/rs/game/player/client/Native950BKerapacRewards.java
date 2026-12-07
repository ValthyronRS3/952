package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/**
 * Kerapac's three loot piles ("Kerapac, the bound" 37182367, Drops): one pile per trio member, the leftover duo pile to the top
 * damager, all three to a solo player. Each pile: resonant anima of Jas, a unique roll (normal 1/256 of three; hard 1/400 staff
 * piece in shaft-gem-symbol order, else 1/180 of three) or one common row, the per-pile tertiaries, one charm stack and the
 * threshold pet roll. Tables live in {@code loot.tsv} / {@code rates.tsv}.
 */
final class Native950BKerapacRewards {
    static final String KEY = Native950BKerapacMechanics.KEY;
    static final int SHAFT = 51782, GEM = 51779, SYMBOL = 51776, MASK = 51862, KERRY_STRUCT = 45453, EFFIGY = 18778;
    static final int[] TRISKELION = {28547, 28548, 28549};
    static final Map<String, List<Row>> TABLES = new LinkedHashMap<String, List<Row>>();
    static final Map<String, int[]> RATES = new HashMap<String, int[]>();
    static {
        for (Map<String, String> r : Native950BossDataTable.load(KEY, "loot.tsv")) {
            Row row = new Row(Native950BossDataTable.integer(r, "item"), Native950BossDataTable.integer(r, "lowNormal"), Native950BossDataTable.integer(r, "highNormal"),
                    Native950BossDataTable.integer(r, "lowHard"), Native950BossDataTable.integer(r, "highHard"), Native950BossDataTable.integer(r, "weight"));
            TABLES.computeIfAbsent(Native950BossDataTable.required(r, "table"), k -> new ArrayList<Row>()).add(row);
        }
        for (Map<String, String> r : Native950BossDataTable.load(KEY, "rates.tsv"))
            RATES.put(Native950BossDataTable.required(r, "name"), new int[]{Native950BossDataTable.integer(r, "numerator"), Native950BossDataTable.integer(r, "denominator")});
        int common = 0;
        for (Row row : TABLES.get("common")) common += row.weight;
        if (common != 100) throw new IllegalStateException("Kerapac common table weights must total 100: " + common);
    }
    static final class Row {
        final int item, lowNormal, highNormal, lowHard, highHard, weight;
        Row(int item, int ln, int hn, int lh, int hh, int w) { this.item = item; lowNormal = ln; highNormal = hn; lowHard = lh; highHard = hh; weight = w; }
        Item roll(boolean hard, Native950BossRandom r) { return new Item(item, r.between(hard ? lowHard : lowNormal, hard ? highHard : highNormal)); }
    }
    private Native950BKerapacRewards() { }

    static double rate(String name) { int[] r = RATES.get(name); if (r == null) throw new IllegalArgumentException("Missing Kerapac rate " + name); return (double) r[0] / r[1]; }
    static int number(String name) { int[] r = RATES.get(name); if (r == null) throw new IllegalArgumentException("Missing Kerapac rate " + name); return r[0]; }
    static Row find(String table, int item) { for (Row r : TABLES.get(table)) if (r.item == item) return r; throw new IllegalArgumentException("Missing Kerapac row " + item); }

    static Native950BossLoot.Policy policy(Native950BKerapacEncounter e) {
        return Native950BossLoot.Policy.custom((battle, npc, kit) -> allocate(e, kit));
    }

    static void allocate(Native950BKerapacEncounter e, Native950BossLoot.Kit kit) {
        List<Player> ranked = new ArrayList<Player>(kit.ranking().keySet());
        if (ranked.isEmpty()) return;
        if(!e.battle.practice())for(Player p:ranked){
            if(!e.achievementLightning.contains(p)){
                Native950AchievementEvents.mark(p,2998,0);
                if(e.hard)Native950AchievementEvents.mark(p,2999,0);
            }
            if(e.hard&&!e.achievementThread.contains(p))Native950AchievementEvents.mark(p,3000,0);
            if(!e.achievementWarp.contains(p)){Native950AchievementEvents.mark(p,3001,0);if(e.hard)Native950AchievementEvents.mark(p,3049,0);}
            Native950LeaguesVarrock.kerapac(p);
        }
        int[] owners = Native950BKerapacMechanics.pileOwners(ranked.size());
        int[] at = e.npc == null ? Native950BKerapacEncounter.LANDING : e.sw();
        Set<Player> petGiven = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
        for (int i = 0; i < owners.length; i++) {
            if (owners[i] < 0) continue;
            Player p = ranked.get(owners[i]);
            int[] spot = e.freeNear(at[0] + i, at[1] - 1, 1);
            WorldTile tile = e.real(spot);
            List<Item> pile = pile(e.hard, p, kit, petGiven);
            kit.dropAt(p, tile, pile);
        }
    }

    /** One loot pile for {@code p}. */
    static List<Item> pile(boolean hard, Player p, Native950BossLoot.Kit kit, Set<Player> petGiven) {
        Native950BossRandom r = kit.random();
        List<Item> items = new ArrayList<Item>();
        items.add(TABLES.get("always").get(0).roll(hard, r));
        Item unique = null;
        if (hard) {
            if (r.chance(rate("staffHard"))) unique = new Item(staffPiece(p, kit, r));
            else if (r.chance(rate("uniqueHard"))) unique = new Item(TABLES.get("unique").get(r.between(0, 2)).item);
        } else if (r.chance(rate("uniqueNormal"))) unique = new Item(TABLES.get("unique").get(r.between(0, 2)).item);
        items.add(unique != null ? unique : common(hard, r)); // "If the roll fails, a common drop will be given instead."
        if (r.chance(rate(hard ? "manuscriptHard" : "manuscriptNormal"))) items.add(find("tertiary", 51815).roll(hard, r));
        if (r.chance(rate(hard ? "rerollHard" : "rerollNormal"))) items.add(new Item(53278));
        if (r.chance(rate("clue"))) items.add(new Item(42009));
        if (r.chance(rate("triskelion"))) { int f = TRISKELION[0]; for (int id : TRISKELION) if (!kit.owns(p, id)) { f = id; break; } items.add(new Item(f)); }
        if (r.chance(Native950BKerapacMechanics.effigyChance(effigies(p), (int) Math.round(1D / rate("effigy"))))) items.add(new Item(EFFIGY));
        if (r.chance(rate("staffCosmetic"))) items.add(new Item(63085));
        Item charm = charm(r);
        if (charm != null) items.add(charm);
        if (!petGiven.contains(p) && !Native950BossPets.owned(p, KERRY_STRUCT) && !Native950BossPets.hasToken(p, MASK)) {
            int kills = Native950BossKillCount.kills(p, KEY) + Native950BossKillCount.hardModeKills(p, KEY);
            int denominator = (int) Math.round(1D / rate(hard ? "petHard" : "petNormal"));
            if (r.chance(Native950BKerapacMechanics.petChance(kills, denominator, number("petThreshold")))) { items.add(new Item(MASK)); petGiven.add(p); }
        }
        return items;
    }
    static Item common(boolean hard, Native950BossRandom r) {
        int roll = r.between(0, 99);
        for (Row row : TABLES.get("common")) { if (roll < row.weight) return row.roll(hard, r); roll -= row.weight; }
        throw new IllegalStateException("Kerapac common table");
    }
    static int staffPiece(Player p, Native950BossLoot.Kit kit, Native950BossRandom r) {
        int[] ids = {SHAFT, GEM, SYMBOL};
        int[] counts = new int[3];
        for (int i = 0; i < 3; i++) counts[i] = Native950BossRecords.collected(p, ids[i]);
        return ids[Native950BKerapacMechanics.staffPiece(counts, r.between(0, 2))];
    }
    /** "Up to three stacks are received per kill": one weighted stack of five per pile (CharmDropTable per 1000). */
    static Item charm(Native950BossRandom r) {
        int roll = r.between(0, 999999);
        String[] names = {"charmGold", "charmGreen", "charmCrimson", "charmBlue"};
        int[] ids = Native950SummoningCharms.CHARM_IDS;
        for (int i = 0; i < 4; i++) { int w = RATES.get(names[i])[0]; if (roll < w) return new Item(ids[i], number("charmQuantity")); roll -= w; }
        return null;
    }
    static int effigies(Player p) {
        int n = p.getInventory().getAmountOf(EFFIGY);
        for (Item[] tab : p.getBank().bankTabs) for (Item i : tab) if (i != null && i.getId() == EFFIGY) n += i.getAmount();
        return n;
    }
}
