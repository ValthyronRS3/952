package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.data.parsers.misc.pojos.ShopCurrency;

/**
 * The currencies the 950 shop screen (interface 1265) can itself print, bound to the client's
 * currency codes.
 *
 * <p>The client never asks the server what a shop trades in: varp 306 carries a currency CODE.
 * Script 2720 (Buy price) reads it, script 6077 (Sell price) takes it as its first argument
 * (6074/6089/6093 pass {@code varp306, item, varp304}), script 12750 turns it into the amount the
 * player holds and enum 200 into the icon. Script 12750's switch, read from the cache:
 * <ul>
 * <li>0 coins (script 17401), 1 trading sticks ({@code inv_getnum(93, 6306)}), 2 tokkul (varp
 * 6526), 3 varp 6527, 4 magic beans (item 31337), 5 zemomark (item 34338), 6 varp 6528, 7 varp
 * 6529; anything else prints 0.</li>
 * <li>Code 2 prices: enum 731 when it holds a positive price, otherwise 1.5 times the value
 * (2720: {@code scale(3, 2, value)}); the Sell tab reads enum 732 when it has the item. Enum 731 is
 * 14 rune entries and carries every one of the wiki's eight TzHaar-Mej-Roh rune store rows at the
 * wiki's price (fire rune 26, body rune 24, chaos rune 210, death rune 465), which fixes code 2 as
 * Tokkul. Enums 923 and 11621 name the item currencies
 * ("TokKul", "trade stick(s)", "piece(s) of eight", "magic bean(s)", "zemomark(s)", "chime(s)").</li>
 * <li>Code 1 has no fixed-price enum: the Buy and Sell tabs print the default coin formula, which
 * is what the wiki lists for Gabooty (tribal top 300 sticks, bought back for 90 = 30%).</li>
 * </ul>
 *
 * <p><b>Round 3 prices codes 4 and 5, and routes a store for 5.</b> Script 12750's switch was re-decoded from this cache with
 * the opcode map in {@code protocol-analysis/ui-scripts-950-evidence.json}: its eight cases are
 * 0 -> {@code gosub 17401}, 1 -> {@code inv_getnum(93, 6306)}, 2 -> varp 6526, 3 -> varp 6527,
 * 4 -> {@code inv_getnum(93, 31337)}, 5 -> {@code inv_getnum(93, 34338)}, 6 -> varp 6528,
 * 7 -> varp 6529. Items 31337 and 34338 are "Magic beans" and "Zemomark" in the 950 cache. Codes 4
 * and 5 therefore read the BACKPACK, exactly as trading sticks do: the header is right as soon as
 * the backpack frame is, and there is no balance varp to publish and no {@link #held} display
 * problem to have. Buy prices: script 2720 gives code 4 its own fixed-price enum (3295) and code 5
 * no branch at all, so a zemomark shop charges the default value rule. Sell prices: script 6077
 * zeroes the percentage for code 5 when the item's param 2195 is 35, which
 * {@link Native950ShopPrices#sell(int, int)} reproduces.
 *
 * <p><b>Which stores use them.</b> Code 5 is routed: NPC 20858 Xuan opens "Xuan's Fresh Produce",
 * whose five wiki rows are priced by the client exactly as the wiki lists them
 * ({@code reports/r3-shops3-prices.tsv}). Code 4 has <b>no merchant in this world</b> and is
 * deliberately not routed. Item 31337 is the wiki's {@code Magic beans (Treasure Hunter)}, not the
 * player-owned farm's "Beans" (item 43968), and enum 3295's 24 fixed prices - a hoe at 750 and 23
 * farming seeds - are Martin the Master Gardener's promotional reward shop, item for item and price
 * for price as the wiki publishes it. Martin (NPC 3299) carries no shop option in the 950 cache
 * ({@code [Talk to, null, Pickpocket, null, null]}), so the currency is priced and supported but
 * nothing opens a store in it; the two Farmers' Markets are NOT code-4 shops and are left unrouted
 * rather than bound to the wrong currency.
 *
 * <p>Still bounded on purpose: codes 3, 6 and 7 read saved balances this server does not keep, and
 * Chronotes, Dungeoneering tokens, Slayer points and every other wiki currency are not 1265 codes
 * at all - their stores use other interfaces. Tokkul's held amount is a varp the client reads
 * (6526), so the server publishes the backpack count there for display; the transaction itself
 * moves item 6529.
 */
public final class Native950ShopCurrencies {

    /** Client currency codes carried in varp 306 (script 12750 switch). */
    static final int COINS_CODE = 0, TRADING_STICKS_CODE = 1, TOKKUL_CODE = 2;

    /** The two codes round 3 bound: script 12750 reads both straight out of the backpack. */
    static final int MAGIC_BEANS_CODE = 4, ZEMOMARK_CODE = 5;

    /** What the server sends in varp 306 for a coin shop: the live-tested default path of 2720/6077. */
    static final int COINS_VARP_VALUE = -1;

    /** Varp script 12750 reads for the held Tokkul (case 2). Display only; the item is 6529. */
    static final int TOKKUL_BALANCE_VARP = 6526;

    /** Items 950 knows as shop currencies (enums 923/11621) plus coins and chimes: never sold to a shop. */
    private static final int[] CURRENCY_ITEMS = {995, 6529, 6306, 8951, 31337, 34338, 37753};

    /** One supported currency: its engine enum, client code, item and (for Tokkul) the display varp. */
    public static final class Family {
        public final ShopCurrency currency;
        public final int code, itemId, balanceVarp;
        public final String name;
        Family(ShopCurrency currency, int code, int itemId, int balanceVarp, String name) {
            this.currency = currency; this.code = code; this.itemId = itemId; this.balanceVarp = balanceVarp; this.name = name;
        }
        public boolean coins() { return code == COINS_CODE; }
        /** The value the server sends in varp 306 for this family. */
        public int varpValue() { return coins() ? COINS_VARP_VALUE : code; }
        /** What the Buy tab prints for one {@code itemId} in this currency. */
        public int buyPrice(int itemId) { return Native950ShopPrices.buy(itemId, code); }
        /** What the Sell tab prints for one {@code itemId} in this currency. */
        public int sellPrice(int itemId) { return Native950ShopPrices.sell(itemId, code); }
    }

    private static final Family COINS = new Family(ShopCurrency.GP, COINS_CODE, 995, -1, "coins");
    private static final Family TOKKUL = new Family(ShopCurrency.TOKKUL, TOKKUL_CODE, 6529, TOKKUL_BALANCE_VARP, "Tokkul");
    private static final Family TRADING_STICKS = new Family(ShopCurrency.TRADING_STICKS, TRADING_STICKS_CODE, 6306, -1, "trading sticks");
    private static final Family MAGIC_BEANS = new Family(ShopCurrency.MAGIC_BEANS, MAGIC_BEANS_CODE, 31337, -1, "magic beans");
    private static final Family ZEMOMARK = new Family(ShopCurrency.ZEMOMARK, ZEMOMARK_CODE, 34338, -1, "zemomarks");

    private Native950ShopCurrencies() { }

    /** The family for a shop's currency, or null when native transactions cannot price it. */
    public static Family of(ShopCurrency currency) {
        if (currency == ShopCurrency.GP) return COINS;
        if (currency == ShopCurrency.TOKKUL) return TOKKUL;
        if (currency == ShopCurrency.TRADING_STICKS) return TRADING_STICKS;
        if (currency == ShopCurrency.MAGIC_BEANS) return MAGIC_BEANS;
        if (currency == ShopCurrency.ZEMOMARK) return ZEMOMARK;
        return null;
    }

    public static boolean supported(ShopCurrency currency) { return of(currency) != null; }

    /** The family whose client code is {@code code}, or null. */
    static Family byCode(int code) {
        return code == COINS_CODE ? COINS : code == TOKKUL_CODE ? TOKKUL : code == TRADING_STICKS_CODE ? TRADING_STICKS
                : code == MAGIC_BEANS_CODE ? MAGIC_BEANS : code == ZEMOMARK_CODE ? ZEMOMARK : null;
    }

    /** Every family native transactions can price, in client-code order (tests, boot checks). */
    static Family[] families() { return new Family[]{COINS, TRADING_STICKS, TOKKUL, MAGIC_BEANS, ZEMOMARK}; }

    /** True for any item a shop treats as money rather than stock. */
    public static boolean isCurrencyItem(int itemId) {
        for (int id : CURRENCY_ITEMS) if (id == itemId) return true;
        return false;
    }

    /** Ordinary units of the family's item in the backpack; -1 when any stack is modified. */
    static int held(Player player, Family family) {
        long total = 0;
        for (com.rs.game.item.Item item : player.getInventory().items.getItems()) {
            if (item == null || item.getId() != family.itemId) continue;
            if (!Native950ItemState.supported(item) || !Native950ItemState.capture(item).isEmpty()) return -1;
            total += item.getAmount();
        }
        return total > Integer.MAX_VALUE ? -1 : (int) total;
    }

    /**
     * Every unit of the family's item in the backpack, modified stacks included, for the header.
     *
     * <p>{@link #held} answers a different question - what can be <b>spent</b> - and returns -1 as
     * soon as one stack carries {@code Native950ItemState} metadata, because the transaction path
     * refuses to move a typed or charged stack. Publishing that -1 as the balance printed 0 for a
     * player who was plainly carrying the currency. The header now says what the player holds; the
     * purchase path still refuses the modified stack, with its own message.
     */
    static int displayed(Player player, Family family) {
        long total = 0;
        for (com.rs.game.item.Item item : player.getInventory().items.getItems()) {
            if (item == null || item.getId() != family.itemId || item.getAmount() <= 0) continue;
            total += item.getAmount();
            if (total >= Integer.MAX_VALUE) return Integer.MAX_VALUE;
        }
        total += Native950CurrencyPouch.shopBalance(player, family.itemId); // CURRENCYPOUCH: backpack + pouch (varp 6526 is the pouch's Tokkul)
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    /**
     * Publishes the held amount the client prints for a varp-backed family (Tokkul: varp 6526).
     * The value is derived from the backpack on every call and never saved.
     */
    static void publishBalance(Player player, Family family) {
        if (family == null || family.balanceVarp < 0 || player == null || !player.isNative950()) return;
        player.getPackets().sendConfig(family.balanceVarp, displayed(player, family));
    }

    /** The value varp 306 carries for this shop: -1 for coins (the live-tested path), else the client code. */
    public static int varpValue(ShopViewer shop) {
        Family family = shop == null ? null : of(shop.nativeCurrency());
        return family == null ? COINS_VARP_VALUE : family.varpValue();
    }

    /**
     * After the shop screen is built for a native player: a non-coin shop gets its currency code in
     * varp 306 (the screen's last write left -1 there) and the held balance the client prints.
     * Coin shops are left exactly as the live test saw them.
     */
    public static void publish(Player player, ShopViewer shop) {
        if (player == null || !player.isNative950() || shop == null) return;
        Family family = of(shop.nativeCurrency());
        if (family == null || family.coins()) return;
        player.getPackets().sendConfig(306, family.varpValue());
        publishBalance(player, family);
    }
}
