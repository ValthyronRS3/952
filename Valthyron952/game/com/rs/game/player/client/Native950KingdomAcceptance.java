package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

/**
 * NPCSPAWNS3 kingdom: Managing Miscellania against the real 950 cache.
 * Usage: {@code Native950KingdomAcceptance <cache dir>}.
 * <ol>
 * <li>cache bindings: Ghrim 3119/3120 and the wrapper 1375, interface 391's component texts and Add/Remove labels, the
 *     kingdom varbits' bit ranges, the Deposit/Withdraw script 1117 limits, the world-table row;</li>
 * <li>the wiki arithmetic: salary rule, daily drain and approval decay, storeroom cap, maximum-day yields;</li>
 * <li>a live player: Ghrim's options, the Manage screen, subject arrows, coffers deposit/withdraw, a collection to the bank,
 *     and the feature-tag round trip.</li>
 * </ol>
 */
public final class Native950KingdomAcceptance {
    private Native950KingdomAcceptance() { }
    static int checks;
    static void require(boolean ok, String what) { if (!ok) throw new AssertionError(what); checks++; }

    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        cache();
        arithmetic();
        Native950World.getInstance().execute(() -> { live(); return null; }).get(240, TimeUnit.SECONDS);
        System.out.println("PASS Managing Miscellania: " + checks + " checks");
        System.exit(0);
    }

    // ------------------------------------------------------------------ cache
    static String strings(int group, int comp) {
        byte[] d = Cache.STORE.getIndexes()[3].getFile(group, comp);
        StringBuilder out = new StringBuilder(), cur = new StringBuilder();
        for (byte b : d) { int c = b & 255; if (c >= 32 && c < 127) cur.append((char) c); else { if (cur.length() >= 3) out.append('[').append(cur).append(']'); cur.setLength(0); } }
        if (cur.length() >= 3) out.append('[').append(cur).append(']');
        return out.toString();
    }
    static void cache() throws Exception {
        NPCDefinitions before = NPCDefinitions.getNPCDefinitions(3119), after = NPCDefinitions.getNPCDefinitions(Native950KingdomUi.GHRIM);
        require("Advisor Ghrim".equals(before.name) && "Advisor Ghrim".equals(after.name), "Ghrim ids");
        require("Collect".equals(after.menuOptions[2]) && "Manage".equals(after.menuOptions[3]) && "Talk to".equals(after.menuOptions[0]), "3120 ops");
        require(before.menuOptions[2] == null && before.menuOptions[3] == null, "3119 has no kingdom ops");
        NPCDefinitions wrapper = NPCDefinitions.getNPCDefinitions(1375);
        require(wrapper.varId == 2236 && wrapper.transformTo[wrapper.transformTo.length - 1] == 3120 && wrapper.transformTo[0] == 3119, "wrapper 1375 -> 3120 past the quest");
        IComponentDefinitions[] comps = IComponentDefinitions.getInterface(Native950KingdomUi.IFACE);
        require(comps != null && comps.length > 200, "interface 391");
        String[][] texts = {{"5", "Fishing"}, {"7", "Wood"}, {"13", "Mining"}, {"18", "Herbs"}, {"33", "Idle"}, {"45", "Hardwood"}, {"49", "Farm"}, {"66", "Coffers"},
                {"183", "Deposit"}, {"189", "Withdraw"}};
        for (String[] t : texts) require(t[1].equals(comps[Integer.parseInt(t[0])].text), "391:" + t[0] + " " + t[1]);
        require(strings(391, 162).contains("[Kingdom of Miscellania]"), "391 title");
        for (int[] arrow : Native950KingdomUi.ARROWS) {
            require(strings(391, arrow[0]).contains("[Add]"), "Add at 391:" + arrow[0]);
            require(strings(391, arrow[1]).contains("[Remove]"), "Remove at 391:" + arrow[1]);
        }
        require(strings(391, Native950KingdomUi.COOKED).contains("Cooked or raw fish?"), "cooked toggle");
        require(strings(391, Native950KingdomUi.MAHOGANY).contains("Mahogany, Teak or both?") && strings(391, Native950KingdomUi.BOTH).contains("Mahogany, Teak or both?"), "hardwood type");
        require(strings(391, Native950KingdomUi.HERBS).contains("Herbs or Flax?") && strings(391, Native950KingdomUi.FLAX).contains("Herbs or Flax?"), "herbs/flax");
        require(strings(391, Native950KingdomUi.DEPOSIT).contains("[Select]") && strings(391, Native950KingdomUi.WITHDRAW).contains("[Select]"), "deposit/withdraw buttons");
        require(strings(391, Native950KingdomUi.CLOSE).contains("[Close]"), "close");
        int[][] varbits = {{10057, 2238, 18, 24}, {10059, 2239, 0, 26}, {10060, 2239, 27, 27}, {10067, 2240, 0, 3}, {10068, 2240, 4, 7},
                {10069, 2240, 8, 11}, {10070, 2240, 12, 15}, {10085, 2241, 0, 3}, {10086, 2241, 4, 7}, {10087, 2241, 8, 9}, {10088, 2241, 10, 10}, {12425, 2515, 0, 9}};
        for (int[] v : varbits) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(v[0]);
            require(d.baseVar == v[1] && d.startBit == v[2] && d.endBit == v[3], "varbit " + v[0]);
        }
        String s1117 = new String(Cache.STORE.getIndexes()[12].getFile(1117, 0), StandardCharsets.ISO_8859_1);
        require(s1117.contains("Specify the value to deposit below.") && s1117.contains("Specify the value to withdraw below."), "script 1117 prompts");
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
            if (q.name.equals(Native950Kingdom.THRONE) || q.name.equals(Native950Kingdom.ROYAL)) require(!Native950QuestRegistry.implemented(q.key), q.name + " not native (gate waived)");
        try (InputStream in = Native950KingdomAcceptance.class.getResourceAsStream("/native950/world-4-7-npcs-950.tsv");
             Scanner sc = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
            String tsv = sc.next();
            require(tsv.contains("\n3120\t2499\t3857\t1\t0\tAdvisor Ghrim\tworld-4-7\n") && !tsv.contains("\n3119\t"), "world table places Ghrim 3120");
        }
    }

    // ------------------------------------------------------------------ wiki arithmetic
    static void arithmetic() {
        require(Native950Kingdom.salary(750_000, true) == 75_000 && Native950Kingdom.salary(500_000, false) == 50_000, "salary maximum");
        require(Native950Kingdom.salary(100_000, true) == 10_005 && Native950Kingdom.salary(3, true) == 3, "salary 10% + 5");
        Native950Kingdom.State s = new Native950Kingdom.State();
        s.coffers = 7_500_000; s.approval = 127; s.day = 100;
        Native950Kingdom.advance(s, true, 101);
        require(s.coffers == 7_425_000 && s.approval == 126 && s.points == 75_000L * 127, "one royal day");
        Native950Kingdom.State pre = new Native950Kingdom.State();
        pre.coffers = 500_000; pre.approval = 40; pre.day = 0;
        Native950Kingdom.advance(pre, false, 5);
        require(pre.approval == 31, "decay 3/day to the 31 floor");
        s.approval = 127; s.points = 75_000L * 127; s.workers[Native950Kingdom.MINING] = 10;
        List<Item> coal = Native950Kingdom.rewards(s, true, new Random(1));
        require(count(coal, Native950Kingdom.COAL) == 546 && gems(coal) == 3, "546 coal + 3 gems a full day (wiki table)");
        s.workers[Native950Kingdom.MINING] = 0; s.workers[Native950Kingdom.WOOD] = 10;
        List<Item> maple = Native950Kingdom.rewards(s, true, new Random(1));
        require(count(maple, Native950Kingdom.MAPLE) == 892 && nests(maple) == 8, "892 maple + 8 nests (wiki)");
        Native950Kingdom.State one = new Native950Kingdom.State();
        one.approval = 127; one.points = 50_000L * 127; one.workers[Native950Kingdom.WOOD] = 10;
        require(count(Native950Kingdom.rewards(one, false, new Random(1)), Native950Kingdom.MAPLE) == 594, "594 maple before Royal Trouble (wiki)");
        s.workers[Native950Kingdom.WOOD] = 0; s.workers[Native950Kingdom.FISHING] = 10;
        List<Item> fish = Native950Kingdom.rewards(s, true, new Random(1));
        require(count(fish, Native950Kingdom.RAW_TUNA) == 440 && count(fish, Native950Kingdom.RAW_SWORDFISH) == 131 && count(fish, Native950Kingdom.CASKET) == 4, "fishing day");
        s.workers[Native950Kingdom.FISHING] = 0; s.workers[Native950Kingdom.HERBS] = 10; s.flax = true;
        List<Item> flax = Native950Kingdom.rewards(s, true, new Random(1));
        require(count(flax, Native950Kingdom.FLAX) == 1250 && flax.size() >= 2, "1250 flax + 2 herb seeds");
        s.flax = false;
        long herbs = 0; for (Item it : Native950Kingdom.rewards(s, true, new Random(1))) for (int[] h : Native950Kingdom.HERB_MIX) if (h[0] == it.getId()) herbs += it.getAmount();
        require(herbs == 61, "61 herbs");
        s.workers[Native950Kingdom.HERBS] = 0; s.workers[Native950Kingdom.HARDWOOD] = 10;
        s.hardwood = Native950Kingdom.TEAK; require(count(Native950Kingdom.rewards(s, true, new Random(1)), Native950Kingdom.TEAK_LOGS) == 301, "301 teak");
        s.hardwood = Native950Kingdom.MAHOGANY; require(count(Native950Kingdom.rewards(s, true, new Random(1)), Native950Kingdom.MAHOGANY_LOGS) == 223, "223 mahogany");
        s.workers[Native950Kingdom.HARDWOOD] = 0; s.workers[Native950Kingdom.FARM] = 10;
        long seeds = 0; for (Item it : Native950Kingdom.rewards(s, true, new Random(1))) seeds += it.getAmount();
        require(seeds >= 470 && seeds <= 500, "farm seed day ~ the wiki's 480-500 (" + seeds + ")");
        Native950Kingdom.State full = new Native950Kingdom.State();
        full.coffers = 5_000_000; full.approval = 100; full.points = 228L * 75_000 * 127; full.day = 0;
        Native950Kingdom.advance(full, true, 3);
        require(full.coffers == 5_000_000 && full.approval == 100, "full storerooms: no salary, no decay");
        require(Native950Kingdom.assign(s, false, Native950Kingdom.FARM, 1) != null, "farm needs Royal Trouble");
        byte[] raw = Native950Kingdom.encode(s);
        require(Native950Kingdom.validSaved(raw) && java.util.Arrays.equals(raw, Native950Kingdom.encode(Native950Kingdom.decode(raw))), "encode round trip");
        raw[4] = 11; require(!Native950Kingdom.validSaved(raw), "11 on one resource rejected");
    }
    static long count(List<Item> items, int id) { long n = 0; for (Item it : items) if (it.getId() == id) n += it.getAmount(); return n; }
    static long gems(List<Item> items) { long n = 0; for (int[] g : Native950Kingdom.GEMS) n += count(items, g[0]); return n; }
    static long nests(List<Item> items) {
        long n = 0; for (int id : new int[]{5070, 5071, 5072, 5073, 5074, 11966}) n += count(items, id); return n;
    }

    // ------------------------------------------------------------------ live player
    static void live() throws Exception {
        long[] now = {20_000L * Native950Kingdom.DAY_MS + 3_600_000L};
        Native950Kingdom.clock = () -> now[0];
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
            Player p = f.player;
            WorldTile ghrimTile = new WorldTile(2499, 3857, 1);
            World.getRegion(ghrimTile.getRegionId(), true);
            NPC ghrim = Native950Dnd.spawnNpc(Native950KingdomUi.GHRIM, ghrimTile, 0);
            p.setLocation(new WorldTile(2499, 3856, 1)); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion(); f.run(2);
            int talk = -1, manage = -1, collect = -1;
            for (int o = 1; o <= 5; o++) {
                String label = ghrim.getNative950MenuOption(o);
                if ("Talk to".equals(label)) talk = o; else if ("Manage".equals(label)) manage = o; else if ("Collect".equals(label)) collect = o;
            }
            require(talk > 0 && manage > 0 && collect > 0, "Ghrim's native menu has Talk to / Collect / Manage");
            require(Native950KingdomUi.handlesNpc(ghrim, manage) && Native950KingdomUi.handlesNpc(ghrim, collect) && Native950KingdomUi.handlesNpc(ghrim, talk), "Ghrim's options claimed");
            require(Native950Kingdom.throne(p) && Native950Kingdom.royal(p), "quests waived (not native)");
            Native950Kingdom.State s = Native950Kingdom.state(p);
            require(s.coffers == 10_000 && s.approval == 96 && s.assigned() == 0, "a new regent: 10,000 coins, 75% approval");
            Native950KingdomUi.interactNpc(p, ghrim, manage);
            f.drain();
            require(Native950KingdomUi.isOpen(p), "Manage opens interface 391");
            for (int i = 0; i < 11; i++) Native950KingdomUi.click(p, Native950KingdomUi.ARROWS[Native950Kingdom.MINING][0]);
            require(Native950Kingdom.state(p).workers[Native950Kingdom.MINING] == 10, "10 per resource cap");
            for (int i = 0; i < 6; i++) Native950KingdomUi.click(p, Native950KingdomUi.ARROWS[Native950Kingdom.FARM][0]);
            require(Native950Kingdom.state(p).workers[Native950Kingdom.FARM] == 5 && Native950Kingdom.state(p).assigned() == 15, "15 subjects in all");
            Native950KingdomUi.click(p, Native950KingdomUi.ARROWS[Native950Kingdom.FARM][1]);
            Native950KingdomUi.click(p, Native950KingdomUi.COOKED);
            Native950KingdomUi.click(p, Native950KingdomUi.TEAK);
            s = Native950Kingdom.state(p);
            require(s.workers[Native950Kingdom.FARM] == 4 && s.cooked && s.hardwood == Native950Kingdom.TEAK, "Remove, cooked, teak");
            Native950KingdomUi.click(p, Native950KingdomUi.ARROWS[Native950Kingdom.FARM][1]);
            for (int i = 0; i < 4; i++) Native950KingdomUi.click(p, Native950KingdomUi.ARROWS[Native950Kingdom.FARM][1]);
            p.getInventory().addItem(995, 1_000_000);
            p.setMoneyPouchValue(0);
            Native950KingdomUi.click(p, Native950KingdomUi.DEPOSIT);
            require(Native950KingdomUi.amount(p, true, 800_000) != null && Native950Kingdom.state(p).coffers == 810_000, "deposit 800,000");
            require(p.getInventory().getAmountOf(995) == 200_000, "coins taken from the backpack");
            Native950KingdomUi.amount(p, true, 7_000_000);
            require(Native950Kingdom.state(p).coffers == 1_010_000 && p.getInventory().getAmountOf(995) == 0, "deposit limited by coins held");
            Native950KingdomUi.amount(p, false, 10_000);
            require(Native950Kingdom.state(p).coffers == 1_000_000 && p.getMoneyPouchValue() == 10_000, "withdraw to the pouch");
            Native950KingdomUi.click(p, Native950KingdomUi.CLOSE);
            require(!Native950KingdomUi.isOpen(p), "Close");
            now[0] += 2 * Native950Kingdom.DAY_MS;
            s = Native950Kingdom.state(p);
            require(s.coffers == 850_000 && s.approval == 94 && s.points == 75_000L * 96 + 75_000L * 95, "two midnights: 75,000 a day, -1 approval a day");
            for (int id = 0; id < 28; id++) p.getInventory().items.set(id, null);
            String said = Native950Kingdom.collect(p, new Random(7));
            s = Native950Kingdom.state(p);
            long expected = (long) (54.6 * ((75_000.0 * 96 + 75_000.0 * 95) / 127 * 10 / 15 / 5000));
            require(said.startsWith("Your subjects' gatherings") && s.points == 0 && s.lastCollect >= 0, "collect: " + said);
            require(p.getBank().getItem(Native950Kingdom.COAL) != null && p.getBank().getItem(Native950Kingdom.COAL).getAmount() == expected, "coal banked (" + expected + ")");
            require(Native950Kingdom.collect(p, new Random(7)).contains("not gathered anything"), "nothing twice");
            Native950FeatureState saved = Native950FeatureState.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes(Native950FeatureState.stored(p)))));
            require(java.util.Arrays.equals(saved.get(Native950Kingdom.TAG), Native950Kingdom.encode(s)), "feature tag 170 survives a save");
            int approval = Native950Kingdom.state(p).approval;
            p.setLocation(new WorldTile(3217, 3258, 0));
            require(Native950Kingdom.gathered(p, Native950Kingdom.COAL) == 0, "no approval for coal off the island");
            p.setLocation(new WorldTile(2530, 3890, 0));
            require(Native950Kingdom.gathered(p, Native950Kingdom.COAL) == 1 && Native950Kingdom.state(p).approval == approval + 1, "Miscellania coal +1 approval");
            p.setLocation(new WorldTile(2610, 3870, 0));
            require(Native950Kingdom.gathered(p, Native950Kingdom.TEAK_LOGS) == 1, "Etceteria teak +1 approval");
            Native950Kingdom.adjustApproval(p, 500);
            p.setLocation(new WorldTile(2530, 3890, 0));
            require(Native950Kingdom.state(p).approval == 127 && Native950Kingdom.gathered(p, Native950Kingdom.COAL) == 0, "no gain past 100%");
            Native950Dnd.despawnNpc(ghrim);
        } finally {
            Native950Kingdom.clock = System::currentTimeMillis;
        }
    }
    static byte[] bytes(Native950FeatureState state) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        state.encode(new java.io.DataOutputStream(out));
        return out.toByteArray();
    }
}
