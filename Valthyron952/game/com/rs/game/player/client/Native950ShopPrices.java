package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;

/**
 * Prices in a shop, worked out the way the 950 client works out the prices it prints.
 *
 * <p>The client never asks the server what something costs. The Buy tab prints what client script
 * 2720 computes and the Sell tab what script 6077 computes, both from the item's cache value, item
 * params and enums, and from the CURRENCY CODE the server puts in varp 306 (2720 reads the varp;
 * 6077 takes it as its first argument: scripts 6074/6089/6093 call {@code 6077(varp306, item,
 * varp304)}). The server priced on its own - the value to buy, half the value to sell - so a live
 * test saw a glassblowing pipe (value 16) listed at 4 coins on the Sell tab, was told the shop
 * would buy it for 8, and was paid 8.
 *
 * <p>Script 2720 (Buy), read from the paired 950 cache in this order:
 * <ol>
 * <li>a noted item becomes its unnoted form;</li>
 * <li>currency code 2 (Tokkul): enum 731's price when it holds a positive one (fire rune 26, body
 * rune 24, chaos rune 210, death rune 465 - the wiki's TzHaar-Mej-Roh rows);</li>
 * <li>currency code 4 (magic beans): enum 3295's price when positive - Martin the Master Gardener's
 * promotional reward shop, which has no merchant in this world, so no store is routed to it;</li>
 * <li>any code: enum 733's price when positive (steel nails 52, value 3), unless the stock container
 * is 41 (this server always sends 139);</li>
 * <li>item param 258 or 259 equal to 1 (skill capes): a flat 99,000, or 120,000 when param 4244
 * is 1;</li>
 * <li>container 786 or 41 special lists (never sent);</li>
 * <li>otherwise the value, times 3/2 for code 2, then ten times over when item param 7801 is
 * positive (iron hatchet 1,260, value 126; the same hatchet in Tokkul would be 1,890); at least 1.</li>
 * </ol>
 *
 * <p>Script 6077 (Sell): a noted item becomes its unnoted form; for code 2 enum 732's entry when the
 * item has one; then enum 1441's price when positive (staff of air 20, spirit shards 25); otherwise
 * the percentage of the value, rounded down, at least 1. The percentage is 30 unless the script
 * changes it: for currency code 6 it comes from script 12652 plus enums 11746/11747 keyed by the
 * stock container, which this server never sends, and for code 5 (zemomark) it is zeroed when the
 * item's param 2195 is 35, which is reproduced here (instructions 88-99). Neither
 * the tenfold rule nor enum 733 feeds the Sell tab, which is why a shop buys an iron hatchet back
 * for 37 and Gabooty buys a tribal top (300 sticks) back for 90.
 *
 * <p>The RuneScape Wiki agrees on every row checked: Bob's Brilliant Axes lists the iron hatchet at
 * 1,260 to buy and 37 to sell, the general store article pays 0.3 times the value rounded down,
 * steel nails cost 52 in stores, and TzHaar-Hur-Tel's obsidian cape (value 60,000) costs 90,000
 * Tokkul. Left out on purpose: the branches for codes 4, 5 and 6 beyond what is written above and
 * for stock containers 41 and 786, because this server sends none of those values; and any cache
 * other than the paired 950 cache, where only the value rules apply.
 */
public final class Native950ShopPrices {

    /** Fixed buy prices read by script 2720, and fixed sell prices read by script 6077, for coins. */
    static final int BUY_PRICE_ENUM = 733, SELL_PRICE_ENUM = 1441;

    /** Fixed Tokkul buy and sell prices (script 2720 / 6077, currency code 2). */
    static final int TOKKUL_BUY_PRICE_ENUM = 731, TOKKUL_SELL_PRICE_ENUM = 732;

    /** Item param that makes script 2720 charge ten times the value. */
    static final int TENFOLD_PARAM = 7801;

    /** Item params that make script 2720 charge a flat skill-cape price, and the one that raises it. */
    static final int SKILLCAPE_PARAM = 258, SKILLCAPE_PARAM_ALT = 259, MASTER_CAPE_PARAM = 4244;

    /** The flat prices script 2720 prints for skill capes. */
    static final int SKILLCAPE_PRICE = 99000, MASTER_CAPE_PRICE = 120000;

    /** The share of the value script 6077 pays, in percent. */
    static final int SELL_PERCENT = 30;

    /**
     * Script 6077's one currency-specific sell rule this server can reach: for currency code 5
     * (zemomark) the percentage is set to zero when the item's param {@value #ZEMOMARK_ZERO_PARAM}
     * equals {@value #ZEMOMARK_ZERO_PARAM_VALUE}, so the shop pays the floor of 1.
     */
    static final int ZEMOMARK_ZERO_PARAM = 2195, ZEMOMARK_ZERO_PARAM_VALUE = 35;

    /** The currency code of an ordinary coin shop: varp 306 is -1 once a shop has opened. */
    static final int COINS = -1;

    /** Currency codes with their own price branches in the scripts. */
    static final int TOKKUL = 2, MAGIC_BEANS = 4, ZEMOMARK = 5;

    private Native950ShopPrices() { }

    /** What a coin shop charges for one of {@code itemId}. */
    public static int buy(int itemId) {
        return buy(itemId, COINS);
    }

    /** What a coin shop pays for one of {@code itemId}. */
    public static int sell(int itemId) {
        return sell(itemId, COINS);
    }

    /** What a shop whose varp 306 carries {@code currencyCode} charges for one of {@code itemId}. */
    public static int buy(int itemId, int currencyCode) {
        int item = unnoted(itemId);
        if (currencyCode == TOKKUL) {
            int fixed = fixed(TOKKUL_BUY_PRICE_ENUM, item);
            if (fixed > 0) return fixed;
        }
        if (currencyCode == MAGIC_BEANS) {
            int fixed = fixed(3295, item);
            if (fixed > 0) return fixed;
        }
        int fixed = fixed(BUY_PRICE_ENUM, item);
        if (fixed > 0) return fixed;
        if (pairedCache() && (param(item, SKILLCAPE_PARAM) == 1 || param(item, SKILLCAPE_PARAM_ALT) == 1))
            return param(item, MASTER_CAPE_PARAM) == 1 ? MASTER_CAPE_PRICE : SKILLCAPE_PRICE;
        long price = value(item);
        if (currencyCode == TOKKUL) price = price * 3 / 2;
        if (pairedCache() && param(item, TENFOLD_PARAM) > 0) price *= 10;
        return atLeastOne(price);
    }

    /** What a shop whose varp 306 carries {@code currencyCode} pays for one of {@code itemId}. */
    public static int sell(int itemId, int currencyCode) {
        int item = unnoted(itemId);
        if (currencyCode == TOKKUL) {
            int fixed = fixed(TOKKUL_SELL_PRICE_ENUM, item);
            if (fixed != -1) return fixed;
        }
        int fixed = fixed(SELL_PRICE_ENUM, item);
        if (fixed > 0) return fixed;
        int percent = SELL_PERCENT;
        // Script 6077, instructions 88-99: for currency code 5 an item whose param 2195 is 35 has
        // its percentage zeroed, so the sale falls to the script's own floor of one unit.
        if (currencyCode == ZEMOMARK && param(item, ZEMOMARK_ZERO_PARAM) == ZEMOMARK_ZERO_PARAM_VALUE) percent = 0;
        return atLeastOne((long) value(item) * percent / 100);
    }

    /** True for an item script 2720 prices as a skill cape (param 258 or 259 equal to 1). */
    static boolean isSkillCape(int itemId) {
        int item = unnoted(itemId);
        return pairedCache() && (param(item, SKILLCAPE_PARAM) == 1 || param(item, SKILLCAPE_PARAM_ALT) == 1);
    }

    private static boolean pairedCache() {
        return Cache.STORE != null && Cache.isFlatReadOnly();
    }

    private static int unnoted(int itemId) {
        ItemDefinitions definitions = ItemDefinitions.getItemDefinitions(itemId);
        if (definitions != null && definitions.isNoted() && definitions.getCertId() > 0) return definitions.getCertId();
        return itemId;
    }

    /** The item's cache value, as the scripts read it: no minimum is applied until the end. */
    private static int value(int itemId) {
        ItemDefinitions definitions = ItemDefinitions.getItemDefinitions(itemId);
        return definitions == null ? 0 : Math.max(0, definitions.getValue());
    }

    private static int param(int itemId, int param) {
        ItemDefinitions definitions = ItemDefinitions.getItemDefinitions(itemId);
        return definitions == null ? 0 : definitions.getCSOpcode(param, 0);
    }

    /** The enum's price for the item, or -1 when it has none (all four price enums default to -1). */
    private static int fixed(int enumId, int itemId) {
        if (!pairedCache()) return -1;
        ClientScriptMap prices = ClientScriptMap.getMap(enumId);
        return prices == null ? -1 : prices.getIntValue(itemId);
    }

    private static int atLeastOne(long price) {
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, price));
    }
}
