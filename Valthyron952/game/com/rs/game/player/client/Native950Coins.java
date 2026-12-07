package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemsContainerDefinitions;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Properties;

/**
 * Coin amounts above the signed 32-bit limit, as the current game has them since the
 * <i>Max Cash Update &amp; Community Hit List: First Strike</i> (12 June 2023).
 *
 * <p><b>Wiki rules</b> (RS3 wiki <i>Coins</i> "Maximum limits", <i>Money pouch</i>, <i>Stackable items</i>):
 * <ul>
 * <li>backpack and bank coin stacks stay at {@link #STACK_MAX} = 2,147,483,647 ("The maximum amount that can be held in
 *     the inventory or bank remain unchanged");</li>
 * <li>the money pouch, Grand Exchange offers and the trade window hold up to {@link #MAX} =
 *     2,147,483,649,147,483,647 = (2^31-1) x 10^9 + (2^31-1).</li>
 * </ul>
 * That odd maximum is the representation itself: the pouch is two ordinary int stacks, base coins (995) and the
 * 1B coin (54830), which the wiki's Coins trivia describes as a hidden coin worth one billion.
 *
 * <p><b>Client</b> (950 CS2, cache 2721): script 5567 computes the pouch as
 * {@code inv_total(623, 54830) * 1e9 + inv_total(623, 995)}; 17402/17403 do the same for the trade offer containers
 * 90 + 626. Scripts 17370 / 17372 / 17373 turn the long into text and pick the stack colour - the server never sends a
 * colour, it only has to send the right two stacks. {@link #colour} and {@link #stackText} mirror those scripts so
 * server-authored text (the Hero Summary readout) matches what the client draws itself.
 */
public final class Native950Coins {

    /** Base coins. */
    public static final int COINS = 995;
    /** The 1B coin: one of them is {@link #BILLION} coins. */
    public static final int BILLION_COIN = 54830;
    public static final long BILLION = 1_000_000_000L;
    /** Largest ordinary stack (backpack, bank, ground, one trade slot): signed 32-bit. */
    public static final int STACK_MAX = Integer.MAX_VALUE;
    /** Money pouch / GE / trade maximum, 2,147,483,649,147,483,647 (wiki <i>Coins</i>; client script 1544 pushes it). */
    public static final long MAX = (long) Integer.MAX_VALUE * BILLION + Integer.MAX_VALUE;
    public static final String MAX_TEXT = "2,147,483,649,147,483,647";

    /** Colour tiers (wiki <i>Coins</i> / <i>Stackable items</i> table; client script 17373). RGB. */
    public static final int YELLOW = 0xFFFF00, WHITE = 0xFFFFFF, GREEN = 0x1EFF00, BLUE = 0x6698FF, PURPLE = 0xA335EE,
            ORANGE = 0xFF8000;
    /** Lower bound of each tier after yellow: 100K, 10M, 10B, 10T, 10Q (the wiki's "From" column). */
    public static final long WHITE_FROM = 100_000L, GREEN_FROM = 10_000_000L, BLUE_FROM = 10_000_000_000L,
            PURPLE_FROM = 10_000_000_000_000L, ORANGE_FROM = 10_000_000_000_000_000L;

    private Native950Coins() { }

    /** A pouch/offer total clamped into {@code 0..MAX}; corrupted negatives read as empty. */
    public static long clamp(long total) { return total < 0 ? 0 : total > MAX ? MAX : total; }

    /** {@code a + b} saturating at {@link #MAX} (both non-negative). Never overflows. */
    public static long add(long a, long b) {
        a = clamp(a); b = clamp(b);
        return b > MAX - a ? MAX : a + b;
    }

    /** Room left under {@link #MAX}; never negative. */
    public static long room(long total) { return MAX - clamp(total); }

    /**
     * The two stacks that represent {@code total}: {@code [base coins, 1B coins]}. Canonical: the base stack is below
     * one billion unless the 1B stack is itself full (then the base stack takes the last 2^31-1). Both fit an int.
     */
    public static int[] split(long total) {
        long t = clamp(total);
        long billions = Math.min(t / BILLION, Integer.MAX_VALUE);
        long base = t - billions * BILLION;
        return new int[] {(int) base, (int) billions};
    }

    /** Inverse of {@link #split}: base + billions x 1e9, exactly as client script 5567 computes it. */
    public static long join(long base, long billions) {
        if (base < 0 || billions < 0 || base > Integer.MAX_VALUE || billions > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Coin stacks out of range");
        return billions * BILLION + base;
    }

    /** Stack text colour for {@code amount} (client script 17373; negative/zero -> yellow like the script's first test). */
    public static int colour(long amount) {
        if (amount < WHITE_FROM) return YELLOW;
        if (amount < GREEN_FROM) return WHITE;
        if (amount < BLUE_FROM) return GREEN;
        if (amount < PURPLE_FROM) return BLUE;
        if (amount < ORANGE_FROM) return PURPLE;
        return ORANGE;
    }

    /** The wiki's colour name for a tier, for messages and tests. */
    public static String colourName(long amount) {
        switch (colour(amount)) {
            case YELLOW: return "yellow";
            case WHITE: return "white";
            case GREEN: return "green";
            case BLUE: return "blue";
            case PURPLE: return "purple";
            default: return "orange";
        }
    }

    /**
     * The truncated stack label (client script 17370, wiki "Truncation convention"): exact below 100K, then K / M / B / T /
     * Q, always rounded DOWN, wrapped in its colour tag - e.g. 15,900,000 -> {@code <col=1EFF00>15M</col>}.
     */
    public static String stackLabel(long amount) {
        if (amount < 0) return "";
        String digits; String suffix;
        if (amount < WHITE_FROM) { digits = Long.toString(amount); suffix = ""; }
        else if (amount < GREEN_FROM) { digits = Long.toString(amount / 1_000L); suffix = "K"; }
        else if (amount < BLUE_FROM) { digits = Long.toString(amount / 1_000_000L); suffix = "M"; }
        else if (amount < PURPLE_FROM) { digits = Long.toString(amount / BILLION); suffix = "B"; }
        else if (amount < ORANGE_FROM) { digits = Long.toString(amount / 1_000_000_000_000L); suffix = "T"; }
        else { digits = Long.toString(amount / 1_000_000_000_000_000L); suffix = "Q"; }
        return "<col=" + String.format(Locale.US, "%06X", colour(amount)) + ">" + digits + suffix + "</col>";
    }

    /**
     * Client script 17372 {@code tostring_long_maxchars_localised(value, maxChars, colourise)}: the grouped number while
     * it has at most {@code maxChars + 1} digits, otherwise divided by 1000 until it fits and suffixed K / M / B / T / Q
     * ("Lots!" past Q); optionally wrapped in {@code <col=hex>} using script 17373's tier of the untruncated value.
     * Script 8276 (Hero Summary 1446:22) and 14425 (517:18) call it with (pouch, 9, 1).
     */
    public static String stackText(long value, int maxChars, boolean colourise) {
        if (maxChars % 3 != 0 || maxChars > 15) maxChars = 3;
        boolean negative = value < 0;
        long magnitude = negative ? -value : value;
        long original = magnitude;
        int billions = (int) Math.min(magnitude / BILLION, Integer.MAX_VALUE);
        int rest = (int) (magnitude % BILLION);
        int exponent = billions > 0 ? digitsMinusOne(1_000_000_000) + digitsMinusOne(billions) : digitsMinusOne(rest);
        int steps = 0;
        while (exponent > maxChars) { magnitude /= 1000; exponent -= 3; steps++; }
        long shown = negative ? -magnitude : magnitude;
        String grouped = String.format(Locale.US, "%,d", shown);
        String text;
        switch (steps) {
            case 0: text = grouped; break;
            case 1: text = grouped + "K"; break;
            case 2: text = grouped + "M"; break;
            case 3: text = grouped + "B"; break;
            case 4: text = grouped + "T"; break;
            case 5: text = grouped + "Q"; break;
            default: text = "Lots!"; break;
        }
        if (!colourise) return text;
        return "<col=" + Integer.toHexString(colour(original)) + ">" + text + "</col>";
    }

    /** Client script 17374: floor(log10(n)) for 0 <= n (0 for n < 10). */
    static int digitsMinusOne(int n) {
        if (n >= 10_000_000) return n >= 1_000_000_000 ? 9 : n >= 100_000_000 ? 8 : 7;
        if (n >= 10_000) return n >= 1_000_000 ? 6 : n >= 100_000 ? 5 : 4;
        if (n >= 1_000) return 3;
        if (n >= 100) return 2;
        return n >= 10 ? 1 : 0;
    }

    /** "1,234 coins" / "One coin" style exact amount, grouped like the rest of the engine's messages. */
    public static String exact(long amount) { return String.format(Locale.US, "%,d", amount); }

    // ---- cache bindings --------------------------------------------------------------------------------------------
    static final String PINS = "/native950/coins-950.properties";
    /** Inventories that hold coins as the two stacks [995, 54830]: the money pouch and the trade coin extension. */
    public static final int POUCH_INV = 623, TRADE_EXTENSION_INV = 626;
    private static final Properties PROPERTIES = new Properties();
    private static Object verifiedStore;

    /**
     * Pins the client scripts that read the two stacks and colour the long (5567, 17402, 17403, 17370, 17372, 17373,
     * 8276, 5560, 20907), the two 2-slot inventories, the 1B coin and the trade "Add from pouch" button, and checks
     * the facts themselves: both inventories have exactly 2 slots and the 1B coin authors "Add to pouch".
     */
    public static synchronized boolean verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The 950 coin representation requires the paired flat cache");
        if (verifiedStore == Cache.STORE) return true;
        if (PROPERTIES.isEmpty()) load();
        boolean valid = true;
        for (String key : PROPERTIES.stringPropertyNames()) {
            String[] words = key.split("[.]");
            int index = Integer.parseInt(words[0]), group = Integer.parseInt(words[1]), file = Integer.parseInt(words[2]);
            byte[] data = Cache.STORE.getIndexes()[index].getFile(group, file);
            if (data == null) throw new IllegalStateException("Missing coins cache file " + key);
            valid &= NativeCacheVerification.requireBinding("950 coins", index + "/" + group + "/" + file,
                    PROPERTIES.getProperty(key).trim(), sha256(data));
        }
        for (int inv : new int[] {POUCH_INV, TRADE_EXTENSION_INV}) {
            ItemsContainerDefinitions def = ItemsContainerDefinitions.getItemsContainerDefinitions(inv);
            valid &= NativeCacheVerification.requireBinding("950 coins", "inv " + inv + " size", "2",
                    String.valueOf(def == null ? -1 : def.length));
        }
        Native950ItemCatalog.Entry billion = Native950CacheItems.entry(BILLION_COIN);
        valid &= NativeCacheVerification.requireBinding("950 coins", "item 54830 option 1", "Add to pouch",
                billion == null ? "<missing>" : String.valueOf(billion.option(1)));
        verifiedStore = Cache.STORE;
        return valid;
    }

    private static void load() {
        try (InputStream in = Native950Coins.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 coins cache bindings");
            PROPERTIES.load(in);
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("Cannot read the 950 coins cache bindings", unreadable);
        }
    }

    private static String sha256(byte[] data) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
