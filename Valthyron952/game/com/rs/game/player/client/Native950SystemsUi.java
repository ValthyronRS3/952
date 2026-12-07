package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * Round-6 stream "systemsui": the owner of small client surfaces that used to be dead clicks, and the one
 * hook the interaction router calls for them.
 *
 * <ul>
 * <li>World-map button 1465:11 ops 2-5 (script 1331 labels): op 3 "World Select" answers with the single
 *     local world, op 4 opens {@link Native950SkyboxUi}, op 5 toggles High Contrast. Op 2 "Clear Marker" is
 *     only labelled while varp 2807 is set, which this server never does, so a click on it is ignored.</li>
 * <li>The Social page's Friends Chat face 1109 and Clan face 1440: their server-bound buttons answer that the
 *     feature is not available instead of failing silently. The view toggles 1440:90/143/145/147 are pure
 *     client scripts and stay client-owned.</li>
 * <li>{@link #sentence} keeps router rejections from ending in "..".</li>
 * </ul>
 */
public final class Native950SystemsUi {
    public static final int MAP_BUTTON_INTERFACE = 1465, MAP_BUTTON = 11;
    public static final int OP_CLEAR_MARKER = 2, OP_WORLD_SELECT = 3, OP_SKYBOX = 4, OP_HIGH_CONTRAST = 5;
    public static final int FRIENDS_CHAT = 1109, CLAN = 1440;
    static final int[] FRIENDS_CHAT_BUTTONS = {7, 13, 38, 39, 42, 48, 55, 62};
    static final int[] CLAN_BUTTONS = {22, 29, 51, 72, 79, 86, 100, 108, 116, 124, 132, 140, 157, 165, 173};
    static final int[] CLAN_VIEW_TOGGLES = {90, 143, 145, 147};
    public static final String WORLD_SELECT_REPLY = "World 1 is the only local world currently available.";
    public static final String FRIENDS_CHAT_REPLY = "This Friends Chat control is not available yet. Join Chat and channel messages are supported.";
    public static final String CLAN_REPLY = "Clans are not available on this server.";
    private static volatile Object verifiedStore;

    private Native950SystemsUi() { }

    /** A rejection reason as one sentence: append a full stop only when it has no terminal punctuation. */
    public static String sentence(String reason) {
        if (reason == null || reason.isEmpty()) return ".";
        char last = reason.charAt(reason.length() - 1);
        return last == '.' || last == '!' || last == '?' ? reason : reason + ".";
    }

    /**
     * Claims this stream's interface actions. {@code cleanup} is the router's ordinary "a new action begins"
     * teardown; it runs only before a new window opens.
     */
    public static boolean handle(Player p, InterfaceAction a, Runnable cleanup) {
        if (a.interfaceId() == MAP_BUTTON_INTERFACE && a.componentId() == MAP_BUTTON) return mapButton(p, a, cleanup);
        if (Native950SkyboxUi.handle(p, a)) return true;
        return social(p, a);
    }

    private static boolean mapButton(Player p, InterfaceAction a, Runnable cleanup) {
        if (a.slot() != -1 || a.itemId() != -1) return false;
        switch (a.option()) {
            case OP_CLEAR_MARKER:
                return true; // never labelled here: the marker varp 2807 is never set by this server
            case OP_WORLD_SELECT:
                p.sendMessage(WORLD_SELECT_REPLY);
                return true;
            case OP_SKYBOX:
                if (p.isLocked() || p.closeInterfaceLocked || p.isDead() || p.getNextWorldTile() != null
                        || p.isNative950ForceMovementActive()) {
                    p.sendMessage("You cannot open the skybox settings right now.");
                    return true;
                }
                verifyCacheBindings(); // refuse before tearing anything down if the cache drifted
                cleanup.run();
                p.resetWalkSteps(); p.setRouteEvent(null);
                Native950SkyboxUi.open(p);
                return true;
            case OP_HIGH_CONTRAST:
                verifyCacheBindings();
                Native950SkyboxUi.toggleHighContrast(p);
                return true;
            default:
                return false;
        }
    }

    private static boolean social(Player p, InterfaceAction a) {
        int face = a.interfaceId();
        if (face != FRIENDS_CHAT && face != CLAN) return false;
        if (p.getInterfaceManager().getInterfaceParentId(face) == -1) return false; // not mounted: stale
        if (face == CLAN && contains(CLAN_VIEW_TOGGLES, a.componentId())) return true;
        if (!contains(face == FRIENDS_CHAT ? FRIENDS_CHAT_BUTTONS : CLAN_BUTTONS, a.componentId())) return false;
        p.sendMessage(face == FRIENDS_CHAT ? FRIENDS_CHAT_REPLY : CLAN_REPLY);
        return true;
    }

    /** Login republish of this stream's persisted state and the exit menu's combat flag. */
    public static void bootstrap(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return;
        if (Cache.STORE != null && Cache.isFlatReadOnly()) verifyCacheBindings();
        Native950SkyboxUi.bootstrap(p);
        Native950ExitUi.publishCombatFlag(p, true);
    }

    /** Once per world tick, after movement. */
    public static void tick(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return;
        Native950SkyboxUi.tick(p);
        Native950ExitUi.publishCombatFlag(p, false);
    }

    public static void closeModal(Player p) { Native950SkyboxUi.closeModal(p); }

    private static boolean contains(int[] values, int value) {
        for (int v : values) if (v == value) return true;
        return false;
    }

    /** SHA-256 pins plus the decoded facts the code relies on; a drifted cache refuses before any state changes. */
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("systemsui requires the paired 950 cache");
        Properties pins = new Properties();
        try (InputStream in = Native950SystemsUi.class.getResourceAsStream("/native950/systemsui-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing systemsui cache bindings");
            pins.load(in);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String key : pins.stringPropertyNames()) {
                String[] f = key.split("\\.");
                byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
                if (raw == null) throw new IllegalStateException("Missing systemsui cache file " + key);
                StringBuilder hex = new StringBuilder();
                for (byte b : digest.digest(raw)) hex.append(String.format("%02x", b & 255));
                NativeCacheVerification.requireBinding("systemsui", key, pins.getProperty(key), hex.toString());
            }
        } catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new IllegalStateException("Cannot verify systemsui cache bindings", e); }
        // Decoded facts, not only bytes: the overlay slot, the list sizes, the Curtsy struct and every var's home.
        if (ClientScriptMap.getMap(7716).getIntValue(Native950SkyboxUi.SLOT_KEY) != Native950SkyboxUi.SLOT_STRUCT)
            throw new IllegalStateException("Changed skybox window slot");
        GeneralRequirementMap slot = GeneralRequirementMap.getMap(Native950SkyboxUi.SLOT_STRUCT);
        if (slot.getIntValue(3505) != ((Native950SkyboxUi.ROOT << 16) | Native950SkyboxUi.HOST)
                || slot.getIntValue(3503) != ((Native950SkyboxUi.ROOT << 16) | Native950SkyboxUi.WRAPPER))
            throw new IllegalStateException("Changed skybox window host");
        if (ClientScriptMap.getMap(Native950SkyboxUi.SKYBOX_ENUM).getSize() != 20
                || ClientScriptMap.getMap(Native950SkyboxUi.FILTER_ENUM).getSize() != 16)
            throw new IllegalStateException("Changed skybox or filter list");
        if (!"Curtsy".equals(GeneralRequirementMap.getMap(1789).getStringValue(1419))
                || !"Bow".equals(GeneralRequirementMap.getMap(1783).getStringValue(1419)))
            throw new IllegalStateException("Changed Bow/Curtsy emote structs");
        int[][] homes = {
                {28041, 8259, 0, 15}, {42883, 8259, 16, 28}, {42884, 8259, 29, 30}, {42885, 8259, 31, 31},
                {42898, 8264, 0, 7}, {42899, 8264, 8, 15}, {42900, 8264, 16, 23}, {42901, 8264, 24, 31},
                {42902, 8265, 0, 7}, {42903, 8265, 8, 15}, {42904, 8265, 16, 23}, {42905, 8265, 24, 31},
                {42906, 8266, 0, 7}, {42907, 8266, 8, 27}, {42908, 8267, 0, 9}, {42909, 8267, 10, 21},
                {55460, 11718, 15, 15}, {50890, 10348, 0, 0}, {50891, 10348, 1, 1}, {50892, 10348, 2, 2},
                {50893, 10348, 3, 3}, {1899, 689, 4, 4}};
        for (int[] home : homes) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(home[0]);
            if (d.baseVar != home[1] || d.startBit != home[2] || d.endBit != home[3])
                throw new IllegalStateException("Changed varbit " + home[0]);
        }
        Native950UiFix.verifyCacheBindings(); // r7 uifix: the skybox rows' cache-derived overrides
        verifiedStore = Cache.STORE;
    }
}
