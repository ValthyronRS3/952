package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.security.MessageDigest;
import java.util.Objects;

/** Current-cache prayer rows: script1236 ->7819 ->1237 ->12233 creates each catalog row
 * under1457:16 /1458:40;12004 assigns operation1. PrayerSlots supplies the verified state
 * bits and legacy engine translation. Quick prayer presets and action-bar dragging remain unavailable. */
public final class Native950PrayerBook {

    /** Powers menu, Prayers page, as declared in navigation-950.properties. */
    private static final int MENU = 2, PAGE = 6;

    static final int FACE = 1457, SLOTS = 16;
    static final int BOOK_FACE = 1458, BOOK_SLOTS = 40;
    static final int FIRST_SLOT = 0, LAST_SLOT = 44;
    static final int[] FACE_LISTS = {SLOTS}, BOOK_LISTS = {BOOK_SLOTS};
    /** Activate is operation1. No inherited drag/target flags are necessary for activation. */
    static final int SLOT_EVENTS = 2;

    /** Enum 7716 key of the prayer window's root slot, and the name its struct must carry. */
    static final int PRAYER_WINDOW_KEY = 4;
    static final String PRAYER_WINDOW_NAME = "Prayers";
    static final int ROOT = 1477;

    /** Raw index-3 file 0 of {@link #FACE} in this cache. */
    private static final String FACE_SHA256 =
            "10f5176db1166469ccfb055687f3682efe1d92a5d21d93347efa9b9297fc4f71";
    static final int FACE_COMPONENTS = 56;

    /** Raw index-3 file 0 of {@link #BOOK_FACE} in this cache, as pinned in ui-bindings-950.json. */
    private static final String BOOK_SHA256 =
            "e6244517899a81adb8143e85c7c4504535144683faa93cbb62945a9709879b99";
    static final int BOOK_COMPONENTS = 54;

    private static Object faceStore, bookStore;
    private static boolean faceVerified, bookVerified;
    private static int windowAttach = -1;

    private final Player player;
    private final Channel channel;
    private boolean open, bookUnlocked;

    public Native950PrayerBook(Player player, Channel channel) {
        this.player = Objects.requireNonNull(player);
        this.channel = Objects.requireNonNull(channel);
    }

    public boolean isOpen() { return open; }

    public void opened(int menu, int page) {
        if (menu != MENU || page != PAGE || !verifyCacheBindings()) return;
        open = true;
        unlockRows(FACE, SLOTS, SLOT_EVENTS);
    }

    /** Only the actual dynamic action parent is armed. */
    private void unlockRows(int face, int component, int mask) {
        channel.write(Native950Packets.interfaceEvents(face, component, FIRST_SLOT, LAST_SLOT, mask));
    }

    /**
     * Mounts the prayer window into its slot and unlocks its rows. Runs once per session from
     * {@code Native950Interactions.bootstrap}, after the frontend's UI bootstrap has opened the root.
     */
    public void bootstrap() {
        if (bookUnlocked) return;
        if (!verifyBookBindings()) {
            System.out.println("[Valthyron952] Prayer window not mounted: its slot or interface did not verify against this cache");
            return;
        }
        if (!Native950PrayerSlots.verify())
            System.out.println("[Valthyron952] Prayer catalogue translation refused: " + Native950PrayerSlots.problem());
        bookUnlocked = true;
        channel.write(Native950Packets.openSub(ROOT, windowAttach & 65535, BOOK_FACE, true));
        player.getInterfaceManager().registerNativeOpen(BOOK_FACE, ROOT, windowAttach & 65535);
        unlockRows(BOOK_FACE, BOOK_SLOTS, SLOT_EVENTS);
    }

    public void closed(int menu, int page) {
        if (menu != MENU || page != PAGE || !open) return;
        open = false;
        unlockRows(FACE, SLOTS, 0);
    }

    /**
     * Routes a click on either prayer list. Returns true for anything on these faces so an unhandled
     * control cannot fall through to another adapter.
     */
    public boolean handle(InterfaceAction action) {
        boolean book = action.interfaceId() == BOOK_FACE && bookUnlocked;
        boolean menu = action.interfaceId() == FACE && open;
        if (!book && !menu) return false;
        if (!player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead()
                || player.isLocked() || player.closeInterfaceLocked || player.getRealChannel() != channel) return true;
        int expected = book ? windowAttach : (1448 << 16) | 3;
        if (player.getInterfaceManager().getInterfaceParentId(action.interfaceId()) != expected) return true;
        if (!isList(book ? BOOK_LISTS : FACE_LISTS, action.componentId()) || action.option() != 1 || action.itemId() != -1) {
            // "Activate Quick Prayers", "Select quick-prayers", Filter and Show Active-Only belong
            // to the quick-prayer adapter; anything else on these faces is refused, not guessed.
            if (Native950QuickPrayers.handleBookControl(player, action)) return true;
            channel.write(Native950Packets.gameMessage(0,
                    "That prayer control is not available yet. You can activate and deactivate prayers."));
            return true;
        }
        int row = action.slot();
        if (row < FIRST_SLOT || row > LAST_SLOT) return true;
        if (!Native950PrayerSlots.verify()) {
            channel.write(Native950Packets.gameMessage(0, "Prayers are not available on this cache yet."));
            return true;
        }
        boolean curses = player.getPrayer().isAncientCurses();
        String name = Native950PrayerSlots.name(curses, row);
        int engine = Native950PrayerSlots.engineIndex(curses, row);
        System.out.println("[Valthyron952] Prayer row " + row + " (" + (curses ? "curses" : "normal") + ") = "
                + name + " -> engine prayer " + engine);
        if (engine < 0) {
            channel.write(Native950Packets.gameMessage(0,
                    (name == null ? "That prayer" : name) + " is not available yet."));
            return true;
        }
        if (!player.getControlerManager().processButtonClick(action.interfaceId(), action.componentId(), row, -1,
                com.rs.network.packet.PacketRepository.ACTION_BUTTON1_PACKET)) return true;
        player.getPrayer().delayUsePrayer(entryNumber(curses, engine), false);
        return true;
    }

    private static boolean isList(int[] lists, int component) {
        for (int list : lists) if (list == component) return true;
        return false;
    }

    /**
     * The number {@code Prayer.usePrayer} must receive to act on engine prayer {@code engine}.
     * For the normal book that method swaps 3 with 4 and 5 with 6 on the way in - it expects the 910
     * client's row, and those two pairs were displayed the other way round there - so the swap is
     * applied here first and cancels out.
     */
    static int entryNumber(boolean curses, int engine) {
        if (curses) return engine;
        switch (engine) {
            case 3: return 4;
            case 4: return 3;
            case 5: return 6;
            case 6: return 5;
            default: return engine;
        }
    }

    /** The Powers face this adapter addresses must be the interface it was written against. */
    static synchronized boolean verifyCacheBindings() {
        if (faceStore == Cache.STORE && faceStore != null) return faceVerified;
        faceStore = Cache.STORE; faceVerified = false;
        try {
            if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
            if (com.rs.utils.Utils.getInterfaceDefinitionsComponentsSize(FACE) != FACE_COMPONENTS) return false;
            faceVerified = pinned(FACE, FACE_SHA256) && verifiedUi();
        } catch (Exception unavailable) {
            faceVerified = false;
        }
        return faceVerified;
    }

    /**
     * The prayer window must be the interface pinned here, and its slot must be the one the cache
     * itself names "Prayers" with an attach on the root - read from enum 7716, never a literal.
     */
    static synchronized boolean verifyBookBindings() {
        if (bookStore == Cache.STORE && bookStore != null) return bookVerified;
        bookStore = Cache.STORE; bookVerified = false; windowAttach = -1;
        try {
            if (Cache.STORE == null || !Cache.isFlatReadOnly()) return false;
            if (com.rs.utils.Utils.getInterfaceDefinitionsComponentsSize(BOOK_FACE) != BOOK_COMPONENTS) return false;
            if (!pinned(BOOK_FACE, BOOK_SHA256) || !verifiedUi()) return false;
            GeneralRequirementMap slot = GeneralRequirementMap.getMap(ClientScriptMap.getMap(7716).getIntValue(PRAYER_WINDOW_KEY));
            if (slot == null || !PRAYER_WINDOW_NAME.equals(slot.getStringValue(3493))) return false;
            int attach = slot.getIntValue(3505), wrapper = slot.getIntValue(3503);
            if (attach >>> 16 != ROOT || wrapper >>> 16 != ROOT || (attach & 65535) == 65535) return false;
            if ((attach & 65535) >= com.rs.utils.Utils.getInterfaceDefinitionsComponentsSize(ROOT)) return false;
            windowAttach = attach;
            bookVerified = true;
        } catch (Exception unavailable) {
            bookVerified = false;
        }
        return bookVerified;
    }

    /** The root component the prayer window mounts into, or -1 when it did not verify. */
    static synchronized int windowAttach() { return verifyBookBindings() ? windowAttach : -1; }

    private static boolean verifiedUi() throws Exception {
        java.util.Properties pins = new java.util.Properties();
        try (java.io.InputStream in = Native950PrayerBook.class.getResourceAsStream("/native950/prayer-ui-950.properties")) {
            if (in == null) return false; pins.load(in);
            for (String key : pins.stringPropertyNames()) {
                String[] fields = key.split("\\.");
                byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(fields[0])]
                        .getFile(Integer.parseInt(fields[1]), Integer.parseInt(fields[2]));
                if (raw == null || !pins.getProperty(key).equals(hex(MessageDigest.getInstance("SHA-256").digest(raw)))) return false;
            }
        }
        return true;
    }

    private static boolean pinned(int interfaceId, String sha256) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[3].getFile(interfaceId, 0);
        return raw != null && sha256.equals(hex(MessageDigest.getInstance("SHA-256").digest(raw)));
    }

    private static String hex(byte[] data) {
        StringBuilder out = new StringBuilder();
        for (byte value : data) out.append(String.format("%02x", value & 255));
        return out.toString();
    }
}
