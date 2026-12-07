package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.utils.Utils;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Item examine text keyed by 950 item id, from the RS3 wiki's item infoboxes.
 *
 * <p>The 910 engine keyed its examine text by item NAME ({@code data/items/itemExamines.json}, 16,003 of
 * the 950 cache's 34,536 distinct names) and printed it after a green {@code GE: <cache value> gp}
 * prefix, so a Rune platebody read "Provides excellent protection." where the wiki infobox of id 45543
 * says "A rune platebody.". {@code resources/native950/item-examines-950.tsv} carries the wiki's text for
 * 32,458 ids whose 950 cache name equals the infobox name, plus 3,711 ids that share an exact 950 name
 * with wiki rows that all agree ({@code tools/economy_wiki_tables_950.py}); the file is SHA-256 pinned
 * in {@code economy-950.properties}.
 *
 * <p>Rules from the wiki's "Examine" page, "Value and stacking": noted items read "Swap this note at any
 * bank for the equivalent item." and stacks "bigger than 100,000" read "[exact number of items] x [item
 * name]". The page says those two rules are the examine popup's; the chat line here follows the same
 * text. The page also says the chatbox shows the GE price (Ironman: the High Level Alchemy value); that
 * line is not printed, because its retail wording is not established (see the round-6 economy report).
 *
 * <p>Returns null when the table has nothing for an item, so the caller keeps its own fallback.
 */
public final class Native950ItemExamines {

    static final String TABLE = "item-examines-950.tsv";
    /** Wiki "Examine": stacks bigger than this read "N x name." */
    static final int STACK_TEXT_THRESHOLD = 100_000;
    static final String NOTE_TEXT = "Swap this note at any bank for the equivalent item.";

    private static volatile Map<Integer, String> table;
    private static volatile boolean unavailable;

    private Native950ItemExamines() { }

    /** The table, loaded once; empty (and logged once) when the pinned resource cannot be read. */
    static Map<Integer, String> table() {
        Map<Integer, String> t = table;
        if (t != null) return t;
        synchronized (Native950ItemExamines.class) {
            if (table != null) return table;
            Map<Integer, String> loaded = new HashMap<Integer, String>(1 << 16);
            try {
                String text = new String(Native950ShopEconomy.pinnedResource(TABLE), StandardCharsets.UTF_8);
                int start = 0;
                while (start < text.length()) {
                    int end = text.indexOf('\n', start);
                    if (end < 0) end = text.length();
                    if (end > start && text.charAt(start) != '#') {
                        int a = text.indexOf('\t', start), b = a < 0 ? -1 : text.indexOf('\t', a + 1);
                        if (a < 0 || b < 0 || b > end) throw new IllegalStateException("Malformed examine row at " + start);
                        loaded.put(Integer.valueOf(Integer.parseInt(text.substring(start, a))), text.substring(b + 1, end));
                    }
                    start = end + 1;
                }
            } catch (RuntimeException failure) {
                if (!unavailable) System.out.println("[Valthyron952] Wiki item examines unavailable: " + failure.getMessage());
                unavailable = true;
                loaded.clear();
            }
            table = loaded;
            return loaded;
        }
    }

    /** The wiki examine of id {@code itemId} alone, or null. */
    public static String byId(int itemId) {
        return itemId < 0 ? null : table().get(Integer.valueOf(itemId));
    }

    /** The chat text for examining {@code item}, or null when the table has nothing for it. */
    public static String examine(Item item) {
        if (item == null) return null;
        ItemDefinitions d = item.getDefinitions();
        if (d == null) return null;
        String name = d.getName();
        if (item.getAmount() > STACK_TEXT_THRESHOLD) return Utils.formatNumber(item.getAmount()) + " x " + name + ".";
        if (d.isNoted()) return NOTE_TEXT;
        return byId(item.getId());
    }

    /** Rows loaded (tests, diagnostics). */
    public static int size() { return table().size(); }
}
