package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The Arc's commodity merchants (RS3 wiki store pages: <i>Bamboo Market 101</i>, <i>Fish Oil Sales</i>,
 * <i>Salty Goods</i>, <i>Torts R Us</i>, <i>Tang Chufang</i>, <i>Power of the Ancestors</i>, <i>Terri's Merry Berry
 * Bar</i>, <i>Ani's Seed Store by the Sea Shore</i>, <i>Big Bada Bamboo</i>, <i>Sweet Goods</i>, <i>The Junk of One
 * Cyclops</i>): {@code resources/native950/arc/arc-merchants-950.tsv} holds what each merchant pays per item at each
 * Commodity sell price increase tier, and the free stock (Wushanko fishing bait, tortle traps).
 *
 * <p>PASS 2: "Trade" opens the retail shop screen ({@link Native950ArcShop}: interface 1265 in client currency code 6,
 * the retail stock containers, the Free! rows); this table is the wiki cross-check of the prices the client prints
 * ({@link Native950ArcShop#auditAgainstWiki}) and the list of Arc resources the deposit box and contracts use.
 */
final class Native950ArcMerchants {
    static final String TABLE = "/native950/arc/arc-merchants-950.tsv";

    static final class Row {
        final int npc, item, freeStock; final String name; final int[] price; final boolean free;
        Row(int npc, int item, String name, int[] price, boolean free, int freeStock) {
            this.npc = npc; this.item = item; this.name = name; this.price = price; this.free = free; this.freeStock = freeStock;
        }
    }

    private static Map<Integer, List<Row>> byNpc;

    private Native950ArcMerchants() { }

    static synchronized Map<Integer, List<Row>> table() {
        if (byNpc != null) return byNpc;
        Map<Integer, List<Row>> map = new LinkedHashMap<>();
        try (InputStream in = Native950ArcMerchants.class.getResourceAsStream(TABLE)) {
            if (in == null) throw new IllegalStateException("Missing " + TABLE);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                boolean free = "FREE".equals(c[3]);
                int[] price = free ? new int[3] : new int[]{Integer.parseInt(c[3]), Integer.parseInt(c[4]), Integer.parseInt(c[5])};
                map.computeIfAbsent(Integer.parseInt(c[0]), k -> new ArrayList<>())
                        .add(new Row(Integer.parseInt(c[0]), Integer.parseInt(c[1]), c[2], price, free, Integer.parseInt(c[6])));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        byNpc = Collections.unmodifiableMap(map);
        return byNpc;
    }

    static boolean isMerchant(int npcId) { return table().containsKey(npcId); }

    /** What this merchant pays for one {@code item} at the player's commodity tier, or -1. */
    static int price(Player p, int npcId, int item) {
        List<Row> rows = table().get(npcId);
        if (rows == null) return -1;
        int tier = Native950ArcState.get(p).commodityTier;
        for (Row r : rows) if (r.item == item && !r.free) return r.price[tier];
        return -1;
    }

    /** The noted form of {@code item}, or -1. */
    static int noted(int item) {
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(item);
            int cert = d == null ? -1 : d.getCertId();
            if (cert <= 0) return -1;
            ItemDefinitions n = ItemDefinitions.getItemDefinitions(cert);
            return n != null && n.isNoted() ? cert : -1;
        } catch (RuntimeException absent) { return -1; }
    }

    /**
     * "Talk to" (PASS 2): the merchant's conversation. Pass 1 sold everything from here; the retail way to trade is
     * the shop screen ({@link Native950ArcShop}, "Trade"), which the conversation offers.
     */
    static void talk(Player p, NPC npc) {
        int id = npc.getId();
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ArcState s = Native950ArcState.get(p);
            String opener = s.tradedToday >= s.dailyCap() ? "You have traded all the chimes the market allows today. Come back after the daily reset."
                    : "Chimes for your goods, friend. You can still earn " + Native950ArcChimes.format(s.dailyCap() - s.tradedToday) + " chimes through trade today.";
            return steps(say(id, opener),
                    menu("Select an option", labels("Let's trade.", "What do you buy?", "Nothing, thanks."),
                            steps(perform(() -> { if (p.withinDistance(npc, 4) && !npc.hasFinished()) Native950ArcShop.trade(p, npc); })),
                            steps(say(id, buys(id))),
                            steps(END)));
        }, () -> p.withinDistance(npc, 4) && !npc.hasFinished()));
    }

    static String buys(int npcId) {
        StringBuilder out = new StringBuilder("I buy ");
        int n = 0;
        List<Row> rows = table().get(npcId);
        for (Row r : rows) if (!r.free) { if (n++ > 0) out.append(", "); out.append(r.name.replace(" (The Arc)", "").toLowerCase()); if (n >= 8) { out.append(" and more"); break; } }
        return out.append('.').toString();
    }
}
