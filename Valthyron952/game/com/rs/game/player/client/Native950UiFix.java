package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * Round 7 stream "uifix": the cache facts behind the skybox and filter rows the server can show and the shop
 * window's close button, pinned in {@code uifix-950.properties}.
 *
 * <h2>What makes the 950 client change the sky (read from the client, 22 Sep 2026)</h2>
 * <ul>
 * <li>The client's scripts for interface 623 only draw: 2875/2876/5910 read varbits 28041 (skybox row),
 * 42883 (filter row), 42884 (tab), 42885 and 42898-42909 and label the rows from enums 15005/15006; a row
 * click is a plain IF_BUTTON1 on 623:37. No script in index 12 writes those varbits or applies anything,
 * and the client binary contains no immediate 28041, 42883, 8259, 55460, 11718, 15005 or 15006, so the
 * renderer never reads them. The server has to send the sky.</li>
 * <li>The only server packet that reaches the renderer's environment is ENVIRONMENT_OVERRIDE (opcode 209,
 * handler 0x140108970, parser 0x1404025A0, applied over the map's environment by 0x1402F2A50). Its bit 16
 * is a u16 skybox config id (index 2 archive 29, 196 configs) written to environment+0x1D0, and bit 15 a
 * u16 sky texture written to environment+0x20C, which the sky pass at 0x140302889 loads in place of the
 * default sky texture.</li>
 * <li>The map's own environment (index 5, file 6 of each map square, 227 bytes, decoder 0x1402F2460)
 * carries the same two fields at bytes 194 and 196. Nothing in the cache ties a 623 row to an id: enum
 * 15005 holds only the names. Each row below is therefore taken from the environment of the place the wiki
 * names for it (the stream report and {@code reports/r7-uifix-skybox-filter-derivation.txt} give the
 * evidence); every other row stays unshown.</li>
 * </ul>
 *
 * <h2>What a filter is (repair pass)</h2>
 * Bits 17-19 of the same override are three colour-remap slots (u16 id + f32 weight; parser loop 0x140402B90,
 * applier 0x1402F2F60 -> environment+0x218 ids / +0x250 weights), the arrays the map decoder fills through
 * 0x1403FE650 on environment+0x210 (slot 0; the second of the square's two pairs wins) and the shader samples as
 * sColourRemapTex1-3 / uColourRemapWeightings. Every one of the 127 remap ids the map squares use is an index-8
 * sprite of 256x16 RGB, i.e. a 16^3 lookup table (x = 16*b + r, y = g). Three filter rows have a LUT the cache
 * identifies by content or place; the others stay unshown.
 */
public final class Native950UiFix {
    static final String PINS = "/native950/uifix-950.properties";
    /**
     * enum 15005 rows with a cache-derived override: row, map archive (index 5, file 6), skybox config, sky texture
     * (-1 = not sent: the place's squares disagree on it, so the map's own texture stays).
     */
    static final int[][] SKY_ROWS = {
            {3, 6829, 148, 13612},   // Midday: Taverley 45,53 ("A bright day with clouds found in Taverley.")
            {4, 25256, 98, 13813},   // Throne: 40,197, the ring round the Children of Mah throne room (41,197)
            {5, 5426, 106, 13803},   // Menaphos (Desert): Menaphos 50,42 (the lodestone square)
            {7, 23206, 93, 13812},   // Goshima: 38,181, the island (wiki pins, mapid 28 -> game via world map 28)
            {11, 13231, 104, -1},    // Shattered Worlds: 47,103; config 104 is shared by all seven world templates
            {12, 6965, 163, 13810}}; // Paterdomus: 53,54, the only square that uses config 163
    static final String[] SKY_ROW_NAMES = {"Midday", "Throne", "Menaphos (Desert)", "Goshima", "Shattered Worlds", "Paterdomus"};
    /** enum 15006 rows with a cache-identified colour-remap LUT: row, index-8 sprite, weight (per mille). */
    static final int[][] FILTER_ROWS = {
            {5, 28655, 700},    // Goshima: the island's own remap (38..40,180..181, weight 0.70), used nowhere else
            {14, 16902, 1000},  // Colour Invert: the only LUT that is exactly 255 - identity
            {15, 16903, 1000}}; // Greyscale: the only LUT with R = G = B in all 4096 entries
    static final String[] FILTER_ROW_NAMES = {"Goshima", "Colour Invert", "Greyscale"};
    static final int GOSHIMA_ARCHIVE = 23206;
    /** Offsets of the skybox (environment+0x1D0), sky texture (+0x20C) and effective remap pair in file 6. */
    static final int ENV_LENGTH = 227, ENV_SKYBOX_AT = 194, ENV_TEXTURE_AT = 196, ENV_REMAP_AT = 205, ENV_REMAP_WEIGHT_AT = 207;
    /** An index-8 LUT sprite: u8 0, u8 0, u16 width 256, u16 height 16, 256*16 RGB, u16 0x8001. */
    static final int LUT_LENGTH = 6 + 256 * 16 * 3 + 2;
    /** 1265:217, the shop window frame's own "Close" (the fourth component 1265:7's onLoad 8420 names). */
    public static final int SHOP_FRAME_CLOSE = 217;
    private static volatile Object verifiedStore;

    private Native950UiFix() { }

    /** {sky texture or -1, skybox config} for a skybox row the server can show, or null. */
    static int[] sky(int row) {
        for (int[] r : SKY_ROWS) if (r[0] == row) return new int[] {r[3], r[2]};
        return null;
    }

    /** The colour-remap sprite of a filter row the server can show, or -1. */
    static int remap(int row) {
        for (int[] r : FILTER_ROWS) if (r[0] == row) return r[1];
        return -1;
    }

    /** The weight that goes with {@link #remap(int)}. */
    static float remapWeight(int row) {
        for (int[] r : FILTER_ROWS) if (r[0] == row) return r[2] / 1000f;
        return 0f;
    }

    /** SHA-256 pins plus the decoded facts; a drifted cache refuses before anything is sent. */
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("uifix requires the paired 950 cache");
        Properties pins = new Properties();
        try (InputStream in = Native950UiFix.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing uifix cache bindings");
            pins.load(in);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String key : pins.stringPropertyNames()) {
                String[] f = key.split("\\.");
                byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
                if (raw == null) throw new IllegalStateException("Missing uifix cache file " + key);
                StringBuilder hex = new StringBuilder();
                for (byte b : digest.digest(raw)) hex.append(String.format("%02x", b & 255));
                NativeCacheVerification.requireBinding("uifix", key, pins.getProperty(key), hex.toString());
            }
        } catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new IllegalStateException("Cannot verify uifix cache bindings", e); }
        ClientScriptMap names = ClientScriptMap.getMap(Native950SkyboxUi.SKYBOX_ENUM);
        for (int i = 0; i < SKY_ROWS.length; i++) {
            int[] r = SKY_ROWS[i];
            if (!SKY_ROW_NAMES[i].equals(names.getStringValue(r[0])))
                throw new IllegalStateException("enum 15005 row " + r[0] + " is no longer " + SKY_ROW_NAMES[i]);
            ByteBuffer b = environment(r[1]);
            if (b.getShort(ENV_SKYBOX_AT) != r[2] || r[3] >= 0 && b.getShort(ENV_TEXTURE_AT) != r[3])
                throw new IllegalStateException("Map environment " + r[1] + " no longer selects skybox " + r[2] + " / texture " + r[3]);
            if (Cache.STORE.getIndexes()[2].getFile(29, r[2]) == null) throw new IllegalStateException("Missing skybox config " + r[2]);
        }
        ClientScriptMap filters = ClientScriptMap.getMap(Native950SkyboxUi.FILTER_ENUM);
        for (int i = 0; i < FILTER_ROWS.length; i++) {
            int[] r = FILTER_ROWS[i];
            if (!FILTER_ROW_NAMES[i].equals(filters.getStringValue(r[0])))
                throw new IllegalStateException("enum 15006 row " + r[0] + " is no longer " + FILTER_ROW_NAMES[i]);
            byte[] lut = Cache.STORE.getIndexes()[8].getFile(r[1], 0);
            if (!isLut(lut)) throw new IllegalStateException("Sprite " + r[1] + " is no longer a 256x16 colour-remap LUT");
        }
        byte[] invert = Cache.STORE.getIndexes()[8].getFile(16902, 0), grey = Cache.STORE.getIndexes()[8].getFile(16903, 0);
        for (int e = 0; e < 4096; e++) {
            int x = e & 255, g = e >> 8, p = 6 + e * 3;
            int[] identity = {(x & 15) * 17, g * 17, (x >> 4) * 17};
            for (int c = 0; c < 3; c++) if ((invert[p + c] & 255) != 255 - identity[c])
                throw new IllegalStateException("Sprite 16902 is no longer the exact colour inversion");
            if (grey[p] != grey[p + 1] || grey[p + 1] != grey[p + 2])
                throw new IllegalStateException("Sprite 16903 is no longer pure greyscale");
        }
        ByteBuffer goshima = environment(GOSHIMA_ARCHIVE);
        if (goshima.getShort(ENV_REMAP_AT) != 28655 || Math.round(goshima.getFloat(ENV_REMAP_WEIGHT_AT) * 1000) != 700)
            throw new IllegalStateException("Goshima's map environment no longer remaps through sprite 28655 at 0.70");
        verifiedStore = Cache.STORE;
    }

    private static ByteBuffer environment(int archive) {
        byte[] env = Cache.STORE.getIndexes()[5].getFile(archive, 6);
        if (env == null || env.length != ENV_LENGTH) throw new IllegalStateException("Changed map environment " + archive);
        return ByteBuffer.wrap(env);
    }

    static boolean isLut(byte[] d) {
        return d != null && d.length == LUT_LENGTH && d[0] == 0 && d[1] == 0 && d[2] == 1 && d[3] == 0 && d[4] == 0 && d[5] == 16;
    }
}
