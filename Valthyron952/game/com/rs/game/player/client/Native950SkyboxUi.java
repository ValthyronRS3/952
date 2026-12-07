package com.rs.game.player.client;

import com.rs.cache.loaders.ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * The retail "Skybox and filters" window (interface 623) and the High Contrast toggle, both reached from
 * the world-map button 1465:11 (op 4 and op 5; script 1331 labels them "Skybox and Filter Settings" and
 * "Toggle High Contrast Mode").
 *
 * <p>Every fact below is read from the 950 cache and pinned in {@code systemsui-950.properties}:
 * <ul>
 * <li>623:28's onLoad 8420 names window slot key 1040, which enum 7716 maps to struct 38865 "Central
 *     Interface (Overlay)": attach 1477:731, wrapper 1477:729.</li>
 * <li>State is server-owned (no script in index 12 writes these varbits): varp 8259 holds varbits 28041
 *     (skybox, enum 15005 row), 42883 (filter, enum 15006 row), 42884 (tab 0/1/2) and 42885 (apply saved data
 *     on login); varps 8264-8267 hold the twelve Advanced values 42898-42909; varp 11718 bit 15 is 55460.</li>
 * <li>Script 2875 builds the selected tab's rows as children of 623:37 with op1 "Select" (script 10899), one
 *     child per enum row in key order, so the IF_BUTTON slot is the enum key. Script 2873 locks skybox rows
 *     8-10 and 14-19 behind quest/unlock varbits this server never sets, and 10899 gives a locked row no op.</li>
 * <li>Tabs are 623:43/45/47 (script 2876), the apply-on-login checkbox is 623:67 (script 10416 over 42885) and
 *     the close button 623:41 runs script 29 -> 1187 -> 675, i.e. a CLOSE_MODAL.</li>
 * </ul>
 *
 * <p>r7 uifix: the varbits only drive the page. The sky itself is an ENVIRONMENT_OVERRIDE the server sends
 * ({@link Native950Environment} composes it, {@link Native950UiFix} holds the evidence): the skybox rows with a
 * cache-derived skybox (3 Midday, 4 Throne, 5 Menaphos (Desert), 7 Goshima, 11 Shattered Worlds, 12 Paterdomus)
 * and the filter rows with a cache-identified colour-remap LUT (5 Goshima, 14 Colour Invert, 15 Greyscale) send
 * it; every other row is recorded, answered as not available, and the map's own sky or colours stay.
 *
 * <p>The choices persist in save feature tag 22 and are republished at login. What is not ported: the
 * Advanced tab's twelve value buttons and its Save / Load buttons send a bare op1 "Select" with no client
 * prompt, so the value entry and what Save/Load store are server-authored and unknown; they answer with a
 * message and their stored values are only kept and republished.
 */
public final class Native950SkyboxUi {
    public static final int FEATURE_TAG = 22;
    public static final int INTERFACE = 623, ROOT = 1477, HOST = 731, WRAPPER = 729;
    public static final int SLOT_KEY = 1040, SLOT_STRUCT = 38865;
    public static final int SKYBOX_ENUM = 15005, FILTER_ENUM = 15006;
    public static final int ROWS = 37, TAB_SKYBOX = 43, TAB_FILTERS = 45, TAB_ADVANCED = 47, APPLY_ON_LOGIN = 67, CLOSE = 41;
    /** Advanced value buttons (sun RGB, sun ambient, fog RGB, fog depth, volumetric RGB and density) and Save/Load. */
    static final int[] ADVANCED_BUTTONS = {51, 54, 57, 61, 72, 76, 80, 88, 93, 97, 101, 109, 49, 65, 69};
    public static final int SKYBOX = 28041, FILTER = 42883, TAB = 42884, APPLY = 42885, HIGH_CONTRAST = 55460;
    /** The persisted varbits, in the tag-22 order, and each one's bit width in the 950 cache (2/69). */
    static final int[] VARBITS = {28041, 42883, 42884, 42885, 42898, 42899, 42900, 42901, 42902, 42903,
            42904, 42905, 42906, 42907, 42908, 42909, 55460};
    static final int[] WIDTHS = {16, 13, 2, 1, 8, 8, 8, 8, 8, 8, 8, 8, 8, 20, 10, 12, 1};
    /** Script 2873's switch table: the skybox rows that stay locked while their unlock vars are unset. */
    static final int[] LOCKED_SKYBOXES = {8, 9, 10, 14, 15, 16, 17, 18, 19};
    static final int VERSION = 1, SAVED_LENGTH = 1 + VARBITS.length * 4;
    static final long CLOSE_GRACE_MILLIS = 1500L;
    private static final Object KEY = new Object();

    private Native950SkyboxUi() { }

    /** Live per-player state: the persisted values plus the window's open bookkeeping. */
    static final class State {
        final int[] values = new int[VARBITS.length];
        boolean open; int openedAt; long openedMillis;
    }

    static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s = new State();
        int[] saved = decode(Native950FeatureState.stored(p).get(FEATURE_TAG));
        if (saved != null) System.arraycopy(saved, 0, s.values, 0, saved.length);
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }

    private static int slot(int varbit) {
        for (int i = 0; i < VARBITS.length; i++) if (VARBITS[i] == varbit) return i;
        throw new IllegalArgumentException("Not a skybox varbit " + varbit);
    }

    static int value(Player p, int varbit) {
        for (int i = 0; i < VARBITS.length; i++) if (VARBITS[i] == varbit) return state(p).values[i];
        throw new IllegalArgumentException("Not a skybox varbit " + varbit);
    }

    // ---- persistence (tag 22) ------------------------------------------------------------------

    /** Bounded encoding: a version byte then one int per varbit, each inside its cache bit width. */
    static byte[] encode(int[] values) {
        boolean empty = true;
        for (int v : values) if (v != 0) empty = false;
        if (empty) return null; // an all-default player carries no tag
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(SAVED_LENGTH);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            for (int i = 0; i < VARBITS.length; i++) {
                if (!valid(i, values[i])) throw new IllegalArgumentException("Invalid skybox value " + VARBITS[i] + "=" + values[i]);
                out.writeInt(values[i]);
            }
            return bytes.toByteArray();
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }

    /** Null for an absent, foreign-version or out-of-bounds field; the player then keeps the defaults. */
    static int[] decode(byte[] data) {
        if (data == null || data.length != SAVED_LENGTH) return null;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readUnsignedByte() != VERSION) return null;
            int[] values = new int[VARBITS.length];
            for (int i = 0; i < VARBITS.length; i++) {
                values[i] = in.readInt();
                if (!valid(i, values[i])) return null;
            }
            return values;
        } catch (IOException corrupt) { return null; }
    }

    static boolean valid(int index, int value) {
        if (value < 0 || value >= (1 << WIDTHS[index])) return false;
        if (VARBITS[index] == SKYBOX) return value < ClientScriptMapSizes.skyboxes();
        if (VARBITS[index] == FILTER) return value < ClientScriptMapSizes.filters();
        if (VARBITS[index] == TAB) return value <= 2;
        return true;
    }

    /** The enum sizes are cache facts; a unit test without a cache uses the pinned 950 sizes. */
    static final class ClientScriptMapSizes {
        static int skyboxes() { return sized(SKYBOX_ENUM, 20); }
        static int filters() { return sized(FILTER_ENUM, 16); }
        private static int sized(int id, int pinned) {
            if (com.rs.cache.Cache.STORE == null) return pinned;
            return ClientScriptMap.getMap(id).getSize();
        }
    }

    private static void set(Player p, int varbit, int value) {
        State s = state(p);
        for (int i = 0; i < VARBITS.length; i++) {
            if (VARBITS[i] != varbit) continue;
            if (!valid(i, value)) return;
            s.values[i] = value;
            // The client redraws 623 from its own onVarpTransmit (623:30/32 on varp 8259).
            p.getRealChannel().write(value <= 255 ? Native950Packets.varbitSmall(varbit, value) : Native950Packets.varbitLarge(varbit, value));
            Native950FeatureState.put(p, FEATURE_TAG, encode(s.values));
            return;
        }
    }

    /**
     * Login: republish every persisted value so the tab, contrast and Advanced values survive a relog.
     * r7 integration: the RS3 wiki ("Skyboxes and filters") says a custom skybox saved in the Advanced tab can be
     * "loaded upon logging in" - the window's "apply saved data on login" checkbox, varbit 42885. So a chosen
     * skybox and filter come back at login only when that box is ticked; otherwise the session starts on the map's
     * own sky and the choice is cleared. This also guarantees an ENVIRONMENT_OVERRIDE the client might reject is
     * never re-sent at every login unless the player asked for it.
     */
    public static void bootstrap(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        State s = state(p);
        int sky = slot(SKYBOX), filter = slot(FILTER);
        if (s.values[slot(APPLY)] != 1 && (s.values[sky] != 0 || s.values[filter] != 0)) {
            s.values[sky] = 0;
            s.values[filter] = 0;
            Native950FeatureState.put(p, FEATURE_TAG, encode(s.values));
            System.out.println("[Valthyron952] Skybox and filter reset at login for player " + p.getIndex()
                    + " (apply saved data on login is off)");
        }
        for (int i = 0; i < VARBITS.length; i++) {
            if (s.values[i] == 0) continue; // a fresh client already holds 0
            p.getRealChannel().write(s.values[i] <= 255 ? Native950Packets.varbitSmall(VARBITS[i], s.values[i])
                    : Native950Packets.varbitLarge(VARBITS[i], s.values[i]));
        }
    }

    // ---- the world-map button ------------------------------------------------------------------

    /** Op 5 of 1465:11: flip varbit 55460 and keep it. */
    static void toggleHighContrast(Player p) {
        int next = value(p, HIGH_CONTRAST) == 1 ? 0 : 1;
        set(p, HIGH_CONTRAST, next);
        System.out.println("[Valthyron952] High contrast mode " + (next == 1 ? "on" : "off") + " for player " + p.getIndex());
    }

    public static boolean isOpen(Player p) {
        return p != null && p.getTemporaryAttributtes().get(KEY) instanceof State && state(p).open
                && p.getInterfaceManager().getInterfaceParentId(INTERFACE) == ((ROOT << 16) | HOST);
    }

    /** Op 4 of 1465:11. The caller has already retired movement and other modals. */
    static void open(Player p) {
        Native950SystemsUi.verifyCacheBindings();
        State s = state(p);
        if (isOpen(p)) return;
        p.getRealChannel().write(Native950Packets.openSub(ROOT, HOST, INTERFACE, false));
        p.getInterfaceManager().registerNativeOpen(INTERFACE, ROOT, HOST);
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
        // The rows are CS2-created children of 623:37; like the emote grid, their slot range is armed here.
        p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE, ROWS, 0, 19, 2));
        for (int component : new int[] {TAB_SKYBOX, TAB_FILTERS, TAB_ADVANCED, APPLY_ON_LOGIN, CLOSE})
            p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE, component, -1, -1, 2));
        for (int component : ADVANCED_BUTTONS)
            p.getRealChannel().write(Native950Packets.interfaceEvents(INTERFACE, component, -1, -1, 2));
        // The page draws from varp 8259; make sure the client holds this player's values before 2875 runs.
        for (int i = 0; i < 4; i++)
            p.getRealChannel().write(s.values[i] <= 255 ? Native950Packets.varbitSmall(VARBITS[i], s.values[i])
                    : Native950Packets.varbitLarge(VARBITS[i], s.values[i]));
        s.open = true; s.openedAt = p.getTileHash(); s.openedMillis = Utils.currentTimeMillis();
        System.out.println("[Valthyron952] Skybox and filters opened for player " + p.getIndex());
    }

    public static void close(Player p) {
        if (p == null || !(p.getTemporaryAttributtes().get(KEY) instanceof State)) return;
        State s = state(p);
        if (!s.open) return;
        s.open = false;
        if (p.getInterfaceManager().getInterfaceParentId(INTERFACE) != ((ROOT << 16) | HOST)) return;
        p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
        if (p.getRealChannel() == null) return;
        p.getRealChannel().write(Native950Packets.closeSub(ROOT, HOST));
        p.getRealChannel().write(Native950Packets.hideInterface(ROOT, WRAPPER, true));
    }

    /** The window's own X arrives as CLOSE_MODAL; ignore the echo some opens produce while settling. */
    static void closeModal(Player p) {
        if (!isOpen(p)) return;
        if (Utils.currentTimeMillis() - state(p).openedMillis >= CLOSE_GRACE_MILLIS) close(p);
    }

    /** Walking away, dying or losing the ability to act closes the window; nothing else changes. */
    static void tick(Player p) {
        if (!(p.getTemporaryAttributtes().get(KEY) instanceof State) || !state(p).open) return;
        if (!isOpen(p) || !p.isActive() || p.hasFinished() || p.isDead() || p.isLocked()
                || p.getTileHash() != state(p).openedAt || p.getNextWorldTile() != null) close(p);
    }

    /** Clicks on 623 while it is open. Anything else naming 623 is stale and is consumed. */
    static boolean handle(Player p, InterfaceAction a) {
        if (a.interfaceId() != INTERFACE) return false;
        if (!isOpen(p) || a.option() != 1 || a.itemId() != -1) return true;
        int component = a.componentId();
        if (component == CLOSE) { close(p); return true; }
        if (component == TAB_SKYBOX || component == TAB_FILTERS || component == TAB_ADVANCED) {
            if (a.slot() != -1) return true;
            set(p, TAB, component == TAB_SKYBOX ? 0 : component == TAB_FILTERS ? 1 : 2);
            return true;
        }
        if (component == APPLY_ON_LOGIN) {
            if (a.slot() != -1) return true;
            set(p, APPLY, value(p, APPLY) == 1 ? 0 : 1);
            return true;
        }
        if (component == ROWS) {
            int tab = value(p, TAB), row = a.slot();
            if (tab == 0) {
                if (row < 0 || row >= ClientScriptMapSizes.skyboxes() || row == value(p, SKYBOX)) return true;
                if (locked(row)) { p.sendMessage("You have not unlocked that skybox."); return true; }
                set(p, SKYBOX, row);
                // r7 uifix: the client draws nothing from 28041; the sky arrives in ENVIRONMENT_OVERRIDE.
                int[] sky = Native950UiFix.sky(row);
                System.out.println("[Valthyron952] Skybox row " + row + " chosen for player " + p.getIndex()
                        + (sky != null ? ": override skybox " + sky[1] + (sky[0] >= 0 ? ", sky texture " + sky[0] : ", map sky texture kept")
                                : row == 0 ? ": map sky restored" : ": no derived override"));
                if (row != 0 && sky == null) p.sendMessage(SKYBOX_UNAVAILABLE);
                Native950Environment.refresh(p);
            } else if (tab == 1) {
                if (row < 0 || row >= ClientScriptMapSizes.filters() || row == value(p, FILTER)) return true;
                set(p, FILTER, row);
                // r7 uifix repair: a filter is a colour-remap LUT in bit 17 of the same override.
                int remap = Native950UiFix.remap(row);
                System.out.println("[Valthyron952] Filter row " + row + " chosen for player " + p.getIndex()
                        + (remap >= 0 ? ": colour remap sprite " + remap + " weight " + Native950UiFix.remapWeight(row) : row == 0 ? ": map colours restored" : ": no derived override"));
                if (row != 0 && remap < 0) p.sendMessage(FILTER_UNAVAILABLE);
                Native950Environment.refresh(p);
            }
            return true;
        }
        for (int button : ADVANCED_BUTTONS) if (component == button) {
            p.sendMessage("Advanced skybox settings are not available on this server yet.");
            return true;
        }
        return true;
    }

    static final String SKYBOX_UNAVAILABLE = "This skybox is not available on this server yet.";
    static final String FILTER_UNAVAILABLE = "This filter is not available on this server yet.";

    /** r7 uifix: the chosen skybox row when the server can show it (a cache-derived override exists), else 0. */
    static int shownSkybox(Player p) {
        if (p == null) return 0;
        int row = value(p, SKYBOX);
        return row != 0 && Native950UiFix.sky(row) != null ? row : 0;
    }

    /** r7 uifix repair: the chosen filter row when the server can show it (a cache-identified LUT exists), else 0. */
    static int shownFilter(Player p) {
        if (p == null) return 0;
        int row = value(p, FILTER);
        return row != 0 && Native950UiFix.remap(row) >= 0 ? row : 0;
    }

    static boolean locked(int row) {
        for (int locked : LOCKED_SKYBOXES) if (locked == row) return true;
        return false;
    }
}
