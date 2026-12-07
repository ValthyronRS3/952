package com.rs.game.player.client;

import com.rs.cache.Cache;

import java.nio.file.Paths;
import java.security.MessageDigest;

/**
 * COINS64: prints the SHA-256 pins for resources/native950/coins-950.properties - the client scripts that turn the
 * two-stack pouch / trade offer into a long and pick its label and colour, the two 2-slot inventory configs, the
 * 1B coin definition and the trade offer screen's "Add from pouch" button.
 * Usage: q_probe <wt> tools/CoinsPinProbe.java com.rs.game.player.client.CoinsPinProbe
 */
public final class CoinsPinProbe {
    private static final String[][] FILES = {
        {"12.5567.0", "script 5567: pouch = inv_total(623,54830)*1e9 + inv_total(623,995)"},
        {"12.17402.0", "script 17402: an offer's coins = inv_total(626,54830)*1e9 + inv_total(626,995) + inv_total(90,995)"},
        {"12.17403.0", "script 17403: the same for the partner's (secondary) containers"},
        {"12.17373.0", "script 17373: stack colour tier of a long (yellow/white/green/blue/purple/orange)"},
        {"12.17370.0", "script 17370: truncated K/M/B/T/Q label with its colour"},
        {"12.17372.0", "script 17372: tostring_long_maxchars_localised(value, maxChars, colourise)"},
        {"12.8276.0", "script 8276: Hero Summary 1446:22 pouch text = 17372(pouch, 9, 1)"},
        {"12.5560.0", "script 5560: backpack strip pouch counter from varc 6464 / 5567"},
        {"12.20907.0", "script 20907: the pouch +/- figure for a long delta"},
        {"2.5.623", "inv 623 (money pouch): size 2"},
        {"2.5.626", "inv 626 (trade coin extension): size 2"},
        {"19.214.46", "item 54830 Coins (the 1B coin): Add to pouch"},
        {"3.335.29", "trade offer 335:29 \"Add from pouch\""},
    };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (String[] row : FILES) {
            String[] k = row[0].split("\\.");
            byte[] data = Cache.STORE.getIndexes()[Integer.parseInt(k[0])].getFile(Integer.parseInt(k[1]), Integer.parseInt(k[2]));
            if (data == null) { System.out.println("# MISSING " + row[0]); continue; }
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) hex.append(String.format("%02x", b & 255));
            System.out.println("# " + row[0] + "  " + row[1]);
            System.out.println(row[0] + " = " + hex);
        }
    }
}
