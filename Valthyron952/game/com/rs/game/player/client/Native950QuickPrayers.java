package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Prayer.QuickPrayerPrest;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

/**
 * Quick prayers for a native 950 player: the action-bar prayer button (1430:18, ops "Turn Quick
 * Prayers On" / "Select Quick Prayers"), the "Activate Quick Prayers" and "Select quick-prayers"
 * controls of both prayer lists, and the preset editor (interface 1890), routed onto the existing
 * {@link Prayer} preset model with the 950 catalogue translation of {@link Native950PrayerSlots}.
 *
 * <p>Evidence (client scripts of this cache, decoded with the saved 947-to-950 opcode map):
 * <ul>
 * <li>2300 is 1430:18's onOp: op 1 flips varbit 5941 locally after testing preset 0's varps
 *     7058/7059 and its book (6799 vs varbit 16789); op 2 does nothing client-side, so the server
 *     owns "Select Quick Prayers". 2299/2303 paint the button from 5941 and 16789.</li>
 * <li>12006 picks the grid's book: for 1890:38 from varbit 36830 (the selected preset) through
 *     6799 (varbits 36842+index), otherwise from 16789. 12233 creates the rows as catalogue-row
 *     children and 12004 gives 1890:38's rows the op "Toggle".</li>
 * <li>6805/6807 read a preset's prayers from the varp pair 7058+2i / 7059+2i, bit = the prayer
 *     struct's param 6670 (6808): bit &lt;= 31 in the low varp, bit - 32 in the high one.</li>
 * <li>8051/8050 name the action-bar preset from varbits 36829 (count) and varps 7054..7056
 *     (name slots of enum 8657, four per varp, eight bits each).</li>
 * </ul>
 * The row-to-engine translation and the 3/4, 5/6 entry swap are the ones the prayer lists use.
 *
 * <p>Persistence: feature tag {@value #TAG} (this stream's allocation - renumber at merge time if
 * another stream took 17) holds the presets, the selected preset, the left-click option and the
 * last-used preset in at most {@value #MAX_BYTES} bytes; a malformed field decodes to no presets.
 */
public final class Native950QuickPrayers {
    /** Feature tag of the saved quick-prayer presets. */
    public static final int TAG = 17;
    static final int MAX_PRESETS = 10;
    /**
     * Layout version 1 held five prayer bytes per preset, enough for the 38 curse numbers the 910
     * engine had. Version 2 carries six (the curse book now has 45 engine prayers, so bit 44 has
     * to fit) and one trailing byte of codex unlocks; version 1 fields still decode.
     */
    static final int VERSION = 2, VERSION_1 = 1;
    static final int PRAYER_BYTES_V1 = 5, PRAYER_BYTES = 6, CODEX_BYTES = 1;
    static final int MAX_BYTES = 5 + MAX_PRESETS * (2 + PRAYER_BYTES) + CODEX_BYTES;

    static final int EDITOR = 1890, EDITOR_COMPONENTS = 102, ROOT = 1477;
    static final int OVERLAY_KEY = 1040;
    static final String OVERLAY_NAME = "Central Interface (Overlay)";
    static final int ACTION_BAR = 1430, ACTION_BAR_BUTTON = 18;
    /**
     * Ops of 1430:18: 1 and 2 as the component definition lists them; 3..10 are the eight preset
     * names script 8051 writes onto the button ("Preset - <name>" for presets 0..7 of the current
     * book), the same sub-options the 910 orb handler mapped.
     */
    static final int OP_TOGGLE = 1, OP_SELECT = 2, OP_FIRST_PRESET = 3, OP_LAST_PRESET = 10;
    /** Controls on the prayer window (1458) and the Powers page (1457). */
    static final int BOOK_ACTIVATE = 19, BOOK_SELECT = 27, BOOK_FILTER = 33, BOOK_ACTIVE_ONLY = 48;
    static final int FACE_ACTIVATE = 51, FACE_SELECT = 30, FACE_FILTER = 36, FACE_ACTIVE_ONLY = 44;
    /** Editor controls; 4/6/7 follow the 910 handler for the preset list and are not click-verified live. */
    static final int PRESET_SELECT = 4, PRESET_DELETE = 6, PRESET_EDIT = 7, PRESET_LIST = 10, CLOSE = 21, NAME_CREATE = 23,
            GRID_DECORATION = 37, GRID = 38, CREATE = 48, TYPE_PRAYERS = 53, TYPE_CURSES = 54, CANCEL_CREATE = 62,
            SAVE = 76, LEFT_THIS = 81, CANCEL_EDIT = 86, LEFT_LAST = 90, NAME_EDIT = 99;
    /**
     * The 910 engine's drop-down answer component on the root. No 950 pick packet is bound, so a
     * created or saved preset still takes name slot 1.
     *
     * <p><b>Round 3 re-derivation. Round 2's reasoning here was wrong and is replaced.</b> It
     * argued that because no component of 1477:892..902 carries an op in the cache, no pick can
     * produce an IF_BUTTON. That does not follow: the drop-down's rows are not cache components at
     * all. Client script 10435 builds them with {@code cc_create} (947 opcode 0x691) and gives each
     * one op 1 "Select" at runtime with {@code cc_setop} (0x83c), then hooks client script 13126 on
     * it with {@code cc_setonop} (0x006a). A component's static ops say nothing about the ops it
     * carries while the list is open. Of those three mnemonics only {@code 0x83c cc_setop} is
     * attested (the 947 name table in AstraNXT's {@code dump_native947_cs2.py}); 0x691 and 0x006a
     * are read off the operand shape, and nothing below depends on them - the gate in the next
     * paragraph is the client binary itself.
     *
     * <p>What the chain really is: 1890:23 and 1890:99 (the name field of the create form and of
     * the edit form) carry the op "Select" and no hook of their own; 10423 is the onLoadHook of
     * their sibling containers 1890:55 and 1890:97, parameterised
     * {@code [10423, 1890:22, 1890:23, 8657, "Select a name", 0]} and
     * {@code [10423, 1890:98, 1890:99, 8657, "Edit preset name", 0]}. 10423 -&gt; 10427 -&gt; 10431
     * -&gt; 3376 builds the generic drop-down, gives the field op 1 "View options" and hooks
     * 10434 -&gt; 10435 on it. 10435 picks one of three root sets by a layout switch - 1477:892,
     * 896, 897, 895, 893, 892, 902, 894, or 906:159.. , or 744:361.. - puts one text child per row
     * under the second (1477:897) and the clickable overlays under the third (1477:898), and
     * records the pick with client-variable writes (setvar 1211904 / 1212160 / 1212416, i.e. varps
     * 4734/4735/4736).
     *
     * <p><b>What actually gates the packet</b> (950 client, disassembled): the interface-action
     * dispatcher reaches its IF_BUTTON writer (0x1401a9980, called from 0x1401a9929) only after
     * 0x1401a1070 looks the acting component up in a two-level runtime table - keyed by
     * {@code (interface &lt;&lt; 16) | component} and then by the sub-slot, the three u16s at the
     * menu record's +0x18/+0x1a/+0x1c - and 0x1401a9812 tests bit {@code option} of the mask it
     * finds. With that bit clear no packet is written at all. That same table is what the server's
     * own IF_SETEVENTS packet writes: its parser 0x140107970 hands the mask, the slot range and the
     * component hash to 0x1401a0d90, which walks the identical {@code [obj+0x118]} bucket array and
     * {@code [obj+0x120]} size that the reader walks. So whether a drop-down pick reaches the
     * server is the server's own choice - it would have to unlock op 1 over the row containers'
     * sub-slot range.
     *
     * <p><b>What is still missing, exactly.</b> Two things, and neither may be guessed. (1) The
     * sub-slot a clicked row reports is the index of a dynamically created child of 1477:898, and
     * 10435 creates a variable number of children per row there (a "Select" overlay, an
     * "Expand/Collapse" overlay for a category head, a status graphic), so the index equals the
     * enum row only if every row of enum 8657 is a plain selectable leaf - which depends on scripts
     * 13129 and 10454 that this pass could not evaluate for these arguments. (2) Nothing shows that
     * retail's server unlocks that range at all; the name may simply stay client-side. Unlocking a
     * range and reading a slot whose meaning is unverified would set the wrong preset name, which
     * is worse than leaving the name at slot 1, so no packet and no range is bound here.
     *
     * <p>The branch below is kept as an inert, bounded guard rather than deleted: it fires only
     * while the editor is open with a name pick pending, and validates the slot against enum 8657.
     */
    static final int DROPDOWN_COMPONENT = 822;
    static final int NAMES_ENUM = 8657;
    static final int ROW_EVENTS = 2, FIRST_ROW = 0, LAST_ROW = 44, FIRST_PRESET_ROW = 0, LAST_PRESET_ROW = 9;
    static final int LEFT_CLICK_LAST_USED = -1337;

    /** Client varbits and varps the quick-prayer scripts read (all declared in ui-bindings-950.json). */
    static final int QUICK_ON = 5941, BOOK = 16789, FILTER = 45115, ACTIVE_ONLY = 45116,
            PRESET_COUNT = 36829, PRESET_SELECTED = 36830, PRESET_BOOK_BASE = 36842;
    static final int NAMES_BASE = 7054, NAME_VARPS = 3, BITS_BASE = 7058;
    static final int CODEX_BASE = 34890, RAPID_RENEWAL_UNLOCK = 2369, KNIGHT_WAVES = 11319;

    /** Preset bit (struct param 6670) per catalogue row, measured from this cache and re-read by {@link #verify()}. */
    static final int[] NORMAL_PRESET_BITS = {0, 1, 2, 3, 4, 5, 6, 23, 22, 7, 8, 9, 16, 10, 11, 12, 25, 13, 14, 15, 17, 19, 18, 21, 20, 24, 27, 26};
    static final int[] CURSE_PRESET_BITS = {0, 1, 2, 20, 3, 22, 4, 27, 26, 5, 38, 39, 6, 7, 8, 9, 44, 10, 11, 21, 12, 23, 13, 29, 30,
            14, 40, 15, 41, 16, 33, 31, 17, 32, 34, 18, 28, 19, 25, 24, 42, 35, 36, 37, 43};
    private static final long PRESET_BIT_PARAM = 6670L, FIRST_TIER = 2964L;

    private static final Object KEY = new Object();
    private static Object verifiedStore;
    private static boolean verified;
    private static String problem = "not verified";
    private static int attach = -1, wrapper = -1, nameSlots = -1;

    private final Player player;
    private final Channel channel;
    private boolean editorOpen, namePending;
    private int pendingType, pendingNameSlot = -1, editing = -1;

    public Native950QuickPrayers(Player player, Channel channel) {
        this.player = Objects.requireNonNull(player);
        this.channel = Objects.requireNonNull(channel);
        player.getTemporaryAttributtes().put(KEY, this);
    }

    /** The adapter of a native player's live session, or null. */
    static Native950QuickPrayers of(Player player) {
        Object value = player == null ? null : player.getTemporaryAttributtes().get(KEY);
        return value instanceof Native950QuickPrayers ? (Native950QuickPrayers) value : null;
    }

    public boolean isEditorOpen() { return editorOpen; }

    // ------------------------------------------------------------------ session

    /** Restores the saved presets and publishes every quick-prayer variable; once per session. */
    public void bootstrap() {
        Prayer prayer = player.getPrayer();
        if (prayer == null) return;
        byte[] saved = Native950FeatureState.stored(player).get(TAG);
        if (saved != null) {
            try {
                Restored restored = decode(saved);
                prayer.restorePresets(restored.presets, restored.selected, restored.leftClick, restored.lastUsed);
                for (int i = 0; i < Prayer.CODEX_COUNT; i++)
                    if ((restored.codex >> i & 1) != 0) prayer.unlockCodexPrayer(i);
            } catch (IllegalArgumentException corrupt) {
                System.out.println("[Valthyron952] Quick-prayer presets of " + player.getUsername() + " refused: " + corrupt.getMessage());
                prayer.restorePresets(new ArrayList<QuickPrayerPrest>(), 0, LEFT_CLICK_LAST_USED, 0);
            }
        }
        prayer.initNative();
    }

    /** Session end: forget the editor; the wire is gone. */
    public void close() { editorOpen = false; namePending = false; editing = -1; pendingNameSlot = -1; pendingType = 0; }

    // ------------------------------------------------------------------ routing

    /**
     * The action-bar prayer button, the editor and a pending name pick. Returns true for anything
     * this adapter owns, including stale editor clicks, so nothing falls through to another adapter.
     */
    public boolean handle(InterfaceAction action) {
        int face = action.interfaceId();
        if (face == ACTION_BAR && action.componentId() == ACTION_BAR_BUTTON) {
            if (!ready()) return true;
            if (action.option() == OP_TOGGLE) toggle();
            else if (action.option() == OP_SELECT) openEditor();
            else if (action.option() >= OP_FIRST_PRESET && action.option() <= OP_LAST_PRESET) toggle(action.option() - OP_FIRST_PRESET);
            return true;
        }
        if (face == ROOT && action.componentId() == DROPDOWN_COMPONENT && namePending && editorOpen) {
            if (!ready()) return true;
            namePending = false;
            if (action.slot() >= 1 && action.slot() < nameSlots) pendingNameSlot = action.slot();
            return true;
        }
        if (face != EDITOR) return false;
        if (!editorOpen || !ready()) return true;
        if (player.getInterfaceManager().getInterfaceParentId(EDITOR) != (ROOT << 16 | attach)) return true;
        editor(action);
        return true;
    }

    /** The prayer lists' own quick-prayer, filter and active-only controls; called by the prayer book adapter. */
    static boolean handleBookControl(Player player, InterfaceAction action) {
        Native950QuickPrayers quick = of(player);
        if (quick == null) return false;
        boolean book = action.interfaceId() == Native950PrayerBook.BOOK_FACE;
        int component = action.componentId(), option = action.option();
        if (component == (book ? BOOK_ACTIVATE : FACE_ACTIVATE) && option == 1) { if (quick.ready()) quick.toggle(); return true; }
        if (component == (book ? BOOK_SELECT : FACE_SELECT) && option == 2) { if (quick.ready()) quick.openEditor(); return true; }
        if (component == (book ? BOOK_FILTER : FACE_FILTER) && option == 1) { if (quick.ready()) player.getPrayer().toggleFilter(); return true; }
        if (component == (book ? BOOK_ACTIVE_ONLY : FACE_ACTIVE_ONLY) && option == 1) { if (quick.ready()) player.getPrayer().toggleShowActivePrayersOnly(); return true; }
        return false;
    }

    private boolean ready() {
        return player.isNative950() && player.isActive() && !player.hasFinished() && !player.isDead() && !player.isLocked()
                && player.getRealChannel() == channel && player.getPrayer() != null;
    }

    /** "Turn Quick Prayers On" / "Turn prayers off": the existing preset switch, one tick later like a row click. */
    void toggle() {
        if (!verifyCacheBindings()) { message("Quick prayers are not available on this cache yet."); return; }
        player.getPrayer().delaySwitchQuickPrayers();
    }

    /** One of the button's named presets (ops 3..10): the existing preset switch for that index. */
    void toggle(int preset) {
        if (!verifyCacheBindings()) { message("Quick prayers are not available on this cache yet."); return; }
        if (preset < 0 || preset >= MAX_PRESETS) return;
        player.getPrayer().delaySwitchQuickPrayers(preset);
    }

    // ------------------------------------------------------------------ editor

    /** Mounts the preset editor into the overlay slot and unlocks its dynamic rows. */
    void openEditor() {
        if (!verifyCacheBindings()) { message("The quick-prayer editor is not available on this cache yet."); return; }
        if (player.closeInterfaceLocked) return;
        Prayer prayer = player.getPrayer();
        if (!editorOpen) {
            channel.write(Native950Packets.openSub(ROOT, attach, EDITOR, true));
            player.getInterfaceManager().registerNativeOpen(EDITOR, ROOT, attach);
            channel.write(Native950Packets.hideInterface(ROOT, wrapper, false));
            channel.write(Native950Packets.interfaceEvents(EDITOR, GRID, FIRST_ROW, LAST_ROW, ROW_EVENTS));
            for (int list : new int[] {PRESET_SELECT, PRESET_DELETE, PRESET_EDIT, PRESET_LIST})
                channel.write(Native950Packets.interfaceEvents(EDITOR, list, FIRST_PRESET_ROW, LAST_PRESET_ROW, ROW_EVENTS));
            editorOpen = true;
        }
        namePending = false; pendingNameSlot = -1; pendingType = 0; editing = -1;
        prayer.refreshCurrentPreset();
        prayer.refreshPresetsPrayers();
        prayer.refreshPresets();
    }

    /** Closes the editor (its Close button, the modal X or a replacement). */
    public boolean closeEditor() {
        if (!editorOpen) return false;
        editorOpen = false; namePending = false; pendingNameSlot = -1; pendingType = 0; editing = -1;
        if (channel.isActive()) {
            channel.write(Native950Packets.closeSub(ROOT, attach));
            channel.write(Native950Packets.hideInterface(ROOT, wrapper, true));
        }
        player.getInterfaceManager().unregisterNativeOpen(EDITOR);
        return true;
    }

    /** Prayer.openPrayerPresetsInterface for a native player: open, or refresh an open editor. */
    public static void open(Player player) {
        Native950QuickPrayers quick = of(player);
        if (quick != null && quick.ready()) quick.openEditor();
    }

    private void editor(InterfaceAction action) {
        Prayer prayer = player.getPrayer();
        int component = action.componentId(), slot = action.slot(), option = action.option();
        if (option != 1 || action.itemId() != -1) return;
        switch (component) {
            case CLOSE: closeEditor(); return;
            case PRESET_SELECT:
            case PRESET_EDIT:
                if (slot < 0 || slot >= prayer.getPrayerPresets().size()) return;
                prayer.selectPreset(slot);
                editing = component == PRESET_EDIT ? slot : -1;
                return;
            case PRESET_DELETE:
                if (slot < 0 || slot >= prayer.getPrayerPresets().size()) return;
                editing = -1; namePending = false; pendingNameSlot = -1;
                prayer.deletePreset(slot);
                return;
            case NAME_CREATE:
            case NAME_EDIT:
                namePending = true; // the client's drop-down (script 10423 over enum 8657) supplies the pick
                return;
            case TYPE_PRAYERS: pendingType = 0; return;
            case TYPE_CURSES: pendingType = 1; return;
            case CANCEL_CREATE:
            case CANCEL_EDIT:
                editing = -1; namePending = false; pendingNameSlot = -1; pendingType = 0;
                return;
            case CREATE: {
                int nameSlot = pendingNameSlot > 0 ? pendingNameSlot : 1;
                boolean curses = pendingType == 1;
                pendingNameSlot = -1; namePending = false; pendingType = 0; editing = -1;
                prayer.createPreset(nameSlot, curses);
                return;
            }
            case SAVE: {
                int index = editing >= 0 ? editing : prayer.getSelectedPresetIndex();
                int nameSlot = pendingNameSlot > 0 ? pendingNameSlot : 1;
                pendingNameSlot = -1; namePending = false; editing = -1;
                prayer.editPreset(index, nameSlot);
                return;
            }
            case LEFT_THIS:
            case LEFT_LAST: {
                int index = editing >= 0 ? editing : prayer.getSelectedPresetIndex();
                prayer.editLeftClickOption(component == LEFT_LAST ? LEFT_CLICK_LAST_USED : index);
                return;
            }
            case GRID: gridToggle(slot); return;
            default: return;
        }
    }

    /** A row of the editor grid toggles that catalogue row in the selected preset. */
    private void gridToggle(int row) {
        Prayer prayer = player.getPrayer();
        if (row < FIRST_ROW || row > LAST_ROW || prayer.getPrayerPresets().isEmpty()) {
            if (prayer.getPrayerPresets().isEmpty()) message("Create a preset before selecting prayers for it.");
            return;
        }
        QuickPrayerPrest preset = prayer.getPrayerPresets().get(prayer.getSelectedPresetIndex());
        boolean curses = preset.isAncientcurses();
        if (!Native950PrayerSlots.verify()) { message("Prayers are not available on this cache yet."); return; }
        String name = Native950PrayerSlots.name(curses, row);
        int engine = Native950PrayerSlots.engineIndex(curses, row);
        System.out.println("[Valthyron952] Quick-prayer grid row " + row + " (" + (curses ? "curses" : "normal") + ") = " + name
                + " -> engine prayer " + engine + " preset " + prayer.getSelectedPresetIndex());
        if (engine < 0) { message((name == null ? "That prayer" : name) + " is not available yet."); return; }
        prayer.delayUsePrayer(Native950PrayerBook.entryNumber(curses, engine), true);
    }

    private void message(String text) { channel.write(Native950Packets.gameMessage(0, text)); }

    // ------------------------------------------------------------------ client variables

    /** The bit a preset stores an engine prayer at, or -1 when the catalogue has no such row. */
    public static int presetBit(boolean curses, int engine) {
        int row = Native950PrayerSlots.catalogueRow(curses, engine);
        int[] bits = curses ? CURSE_PRESET_BITS : NORMAL_PRESET_BITS;
        return row < 0 || row >= bits.length ? -1 : bits[row];
    }

    /** The varp pair {low, high} of one preset (bits 0..31, 32..63), as scripts 6805/6807 read them. */
    public static int[] presetVarps(QuickPrayerPrest preset) {
        int low = 0, high = 0;
        if (preset != null) {
            boolean[] on = preset.getOnPrayers();
            for (int engine = 0; engine < on.length; engine++) {
                if (!on[engine]) continue;
                int bit = presetBit(preset.isAncientcurses(), engine);
                if (bit < 0) continue;
                if (bit <= 31) low |= 1 << bit; else high |= 1 << (bit - 32);
            }
        }
        return new int[] {low, high};
    }

    /** Preset names, four per varp and eight bits each, in varps 7054..7056 (varbits 36832..36841). */
    public static int[] nameVarps(List<QuickPrayerPrest> presets) {
        int[] values = new int[NAME_VARPS];
        for (int index = 0; index < presets.size() && index < MAX_PRESETS; index++) {
            QuickPrayerPrest preset = presets.get(index);
            if (preset == null) continue;
            values[index / 4] |= (preset.getNameSlot() & 255) << (8 * (index % 4));
        }
        return values;
    }

    /**
     * Sends the presets' names, books and every slot's prayer bits (a deleted preset's slot goes
     * back to zero); the count and selection go with Prayer.refreshCurrentPreset.
     */
    public static void refreshPresets(Player player, Prayer prayer) {
        List<QuickPrayerPrest> presets = prayer.getPrayerPresets();
        int[] names = nameVarps(presets);
        for (int i = 0; i < names.length; i++) player.getPackets().sendConfig(NAMES_BASE + i, names[i]);
        for (int index = 0; index < MAX_PRESETS; index++) {
            QuickPrayerPrest preset = index < presets.size() ? presets.get(index) : null;
            player.getPackets().sendConfigByFile(PRESET_BOOK_BASE + index, preset != null && preset.isAncientcurses() ? 1 : 0);
            sendBits(player, prayer, index);
        }
        persist(player, prayer);
    }

    /** Sends one preset's prayer bits in the layout scripts 6805/6807 read. */
    public static void refreshPreset(Player player, Prayer prayer, int index) {
        if (index < 0 || index >= MAX_PRESETS) return;
        sendBits(player, prayer, index);
        persist(player, prayer);
    }

    private static void sendBits(Player player, Prayer prayer, int index) {
        List<QuickPrayerPrest> presets = prayer.getPrayerPresets();
        int[] values = presetVarps(index < presets.size() ? presets.get(index) : null);
        player.getPackets().sendConfig(BITS_BASE + index * 2, values[0]);
        player.getPackets().sendConfig(BITS_BASE + index * 2 + 1, values[1]);
    }

    // ------------------------------------------------------------------ persistence (feature tag 17)

    static final class Restored {
        final List<QuickPrayerPrest> presets; final int selected, leftClick, lastUsed;
        /** Codex unlocks, packed as {@link Native950QuickPrayers#codexMask(Prayer)} packs them. */
        final int codex;
        Restored(List<QuickPrayerPrest> presets, int selected, int leftClick, int lastUsed) {
            this(presets, selected, leftClick, lastUsed, 0);
        }
        Restored(List<QuickPrayerPrest> presets, int selected, int leftClick, int lastUsed, int codex) {
            this.presets = presets; this.selected = selected; this.leftClick = leftClick; this.lastUsed = lastUsed;
            this.codex = codex;
        }
    }

    /** Writes the presets into the character's feature state; absent when there is nothing to keep. */
    public static void persist(Player player, Prayer prayer) {
        if (!player.isNative950()) return;
        byte[] encoded = encode(prayer.getPrayerPresets(), prayer.getSelectedPresetIndex(), prayer.getLeftClickOption(), prayer.getLastUsed(), codexMask(prayer));
        try {
            Native950FeatureState.put(player, TAG, encoded);
        } catch (IllegalArgumentException full) {
            player.sendMessage("Your quick-prayer presets could not be saved: the character's saved state is full.");
        }
    }

    /** The six codex-unlock flags packed low bit first, in {@code Prayer.CODEX_PRAYERS} order. */
    public static int codexMask(Prayer prayer) {
        boolean[] flags = prayer == null ? null : prayer.getCodexPrayers();
        int mask = 0;
        if (flags != null)
            for (int i = 0; i < flags.length && i < Prayer.CODEX_COUNT; i++) if (flags[i]) mask |= 1 << i;
        return mask;
    }

    public static byte[] encode(List<QuickPrayerPrest> presets, int selected, int leftClick, int lastUsed) {
        return encode(presets, selected, leftClick, lastUsed, 0);
    }

    public static byte[] encode(List<QuickPrayerPrest> presets, int selected, int leftClick, int lastUsed, int codexMask) {
        boolean empty = presets.isEmpty() && selected == 0 && leftClick == LEFT_CLICK_LAST_USED && lastUsed == 0 && codexMask == 0;
        if (empty) return null;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        try {
            out.writeByte(VERSION);
            out.writeByte(leftClick == LEFT_CLICK_LAST_USED ? 255 : Math.max(0, Math.min(MAX_PRESETS - 1, leftClick)));
            out.writeByte(Math.max(0, Math.min(MAX_PRESETS - 1, selected)));
            out.writeByte(Math.max(0, Math.min(MAX_PRESETS - 1, lastUsed)));
            int count = Math.min(MAX_PRESETS, presets.size());
            out.writeByte(count);
            for (int index = 0; index < count; index++) {
                QuickPrayerPrest preset = presets.get(index);
                out.writeByte(preset == null ? 1 : Math.max(1, Math.min(255, preset.getNameSlot())));
                out.writeByte(preset != null && preset.isAncientcurses() ? 1 : 0);
                byte[] bits = new byte[PRAYER_BYTES];
                if (preset != null) {
                    boolean[] on = preset.getOnPrayers();
                    for (int engine = 0; engine < on.length && engine < PRAYER_BYTES * 8; engine++)
                        if (on[engine]) bits[engine / 8] |= 1 << (engine % 8);
                }
                out.write(bits);
            }
            out.writeByte(codexMask & ((1 << Prayer.CODEX_COUNT) - 1));
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        return bytes.toByteArray();
    }

    /** Fails closed: any bound violation refuses the whole field. */
    public static Restored decode(byte[] data) {
        if (data == null || data.length == 0) return new Restored(new ArrayList<QuickPrayerPrest>(), 0, LEFT_CLICK_LAST_USED, 0);
        if (data.length > MAX_BYTES) throw new IllegalArgumentException("quick-prayer field too long");
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            int version = in.readUnsignedByte();
            if (version != VERSION && version != VERSION_1) throw new IllegalArgumentException("unknown quick-prayer version");
            int prayerBytes = version == VERSION_1 ? PRAYER_BYTES_V1 : PRAYER_BYTES;
            int left = in.readUnsignedByte(), selected = in.readUnsignedByte(), lastUsed = in.readUnsignedByte(), count = in.readUnsignedByte();
            int codex = 0;
            if (count > MAX_PRESETS || selected >= MAX_PRESETS || lastUsed >= MAX_PRESETS || (left != 255 && left >= MAX_PRESETS))
                throw new IllegalArgumentException("quick-prayer indices out of range");
            List<QuickPrayerPrest> presets = new ArrayList<QuickPrayerPrest>(count);
            for (int index = 0; index < count; index++) {
                int name = in.readUnsignedByte(), book = in.readUnsignedByte();
                if (name < 1 || book > 1) throw new IllegalArgumentException("quick-prayer preset header out of range");
                byte[] bits = new byte[prayerBytes];
                in.readFully(bits);
                QuickPrayerPrest preset = new QuickPrayerPrest(name, book == 1);
                boolean[] on = preset.getOnPrayers();
                for (int engine = 0; engine < prayerBytes * 8; engine++) {
                    boolean set = (bits[engine / 8] >> (engine % 8) & 1) != 0;
                    if (!set) continue;
                    if (engine >= on.length) throw new IllegalArgumentException("quick-prayer bit beyond the book");
                    on[engine] = true;
                }
                presets.add(preset);
            }
            if (version != VERSION_1) {
                codex = in.readUnsignedByte();
                if (codex >= 1 << Prayer.CODEX_COUNT) throw new IllegalArgumentException("quick-prayer codex mask out of range");
            }
            if (in.available() != 0) throw new IllegalArgumentException("quick-prayer trailing bytes");
            if (!presets.isEmpty() && selected >= presets.size()) selected = presets.size() - 1;
            if (presets.isEmpty()) selected = 0;
            return new Restored(presets, selected, left == 255 ? LEFT_CLICK_LAST_USED : left, lastUsed, codex);
        } catch (IOException truncated) {
            throw new IllegalArgumentException("quick-prayer field truncated");
        }
    }

    // ------------------------------------------------------------------ verification

    public static synchronized String problem() { return problem; }

    /** The overlay slot's attach component once verified; -1 otherwise. */
    static synchronized int attach() { return verifyCacheBindings() ? attach : -1; }
    static synchronized int wrapper() { return verifyCacheBindings() ? wrapper : -1; }

    /**
     * Every pinned file still hashes to its pin, the overlay slot is the one the cache names,
     * enum 8657 still holds the preset names, and every catalogue row's preset bit (param 6670)
     * is the one the table carries.
     */
    public static synchronized boolean verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return verified;
        verifiedStore = Cache.STORE; verified = false; attach = -1; wrapper = -1; nameSlots = -1;
        try {
            if (Cache.STORE == null || !Cache.isFlatReadOnly()) { problem = "no paired read-only cache"; return false; }
            if (!Native950PrayerSlots.verify()) { problem = "prayer catalogue: " + Native950PrayerSlots.problem(); return false; }
            if (com.rs.utils.Utils.getInterfaceDefinitionsComponentsSize(EDITOR) != EDITOR_COMPONENTS) { problem = "interface 1890 component count changed"; return false; }
            String pins = verifyPins();
            if (pins != null) { problem = pins; return false; }
            GeneralRequirementMap slot = GeneralRequirementMap.getMap(ClientScriptMap.getMap(7716).getIntValue(OVERLAY_KEY));
            if (slot == null || !OVERLAY_NAME.equals(slot.getStringValue(3493))) { problem = "enum 7716 key 1040 is not the overlay slot"; return false; }
            int a = slot.getIntValue(3505), w = slot.getIntValue(3503);
            if (a >>> 16 != ROOT || w >>> 16 != ROOT || (a & 65535) >= com.rs.utils.Utils.getInterfaceDefinitionsComponentsSize(ROOT)
                    || (w & 65535) >= com.rs.utils.Utils.getInterfaceDefinitionsComponentsSize(ROOT)) { problem = "overlay slot components are not on the root"; return false; }
            ClientScriptMap names = ClientScriptMap.getMap(NAMES_ENUM);
            if (names == null || names.getSize() < 2 || names.getStringValue(1) == null) { problem = "enum 8657 (preset names) did not decode"; return false; }
            String bits = checkBits(false, NORMAL_PRESET_BITS);
            if (bits == null) bits = checkBits(true, CURSE_PRESET_BITS);
            if (bits != null) { problem = bits; return false; }
            attach = a & 65535; wrapper = w & 65535; nameSlots = names.getSize() + 1;
            problem = null; verified = true;
        } catch (Exception failure) {
            problem = "quick prayers did not verify: " + failure;
            verified = false;
        }
        return verified;
    }

    private static String checkBits(boolean curses, int[] expected) {
        ClientScriptMap map = ClientScriptMap.getMap(curses ? Native950PrayerSlots.CURSES_ENUM : Native950PrayerSlots.NORMAL_ENUM);
        if (map == null || map.getSize() != expected.length) return "preset bit table length mismatch for " + (curses ? "curses" : "prayers");
        java.util.Set<Integer> seen = new java.util.HashSet<Integer>();
        for (int row = 0; row < expected.length; row++) {
            GeneralRequirementMap struct = GeneralRequirementMap.getMap(map.getIntValue(row));
            if (struct == null) return "row " + row + " has no struct";
            if (!struct.getValues().containsKey(PRESET_BIT_PARAM) && struct.getValues().containsKey(FIRST_TIER))
                struct = GeneralRequirementMap.getMap(struct.getIntValue(FIRST_TIER));
            if (struct == null || !struct.getValues().containsKey(PRESET_BIT_PARAM) || struct.getIntValue((int) PRESET_BIT_PARAM) != expected[row])
                return Native950PrayerSlots.name(curses, row) + "'s preset bit is not " + expected[row];
            if (!seen.add(expected[row])) return "preset bit " + expected[row] + " is used twice";
        }
        return null;
    }

    private static String verifyPins() throws Exception {
        Properties pins = new Properties();
        java.io.InputStream in = Native950QuickPrayers.class.getResourceAsStream("/native950/prayers-top50-950.properties");
        if (in == null) return "prayers-top50-950.properties is missing";
        try { pins.load(in); } finally { in.close(); }
        if (pins.isEmpty()) return "prayers-top50-950.properties is empty";
        for (String key : pins.stringPropertyNames()) {
            String[] fields = key.split("\\.");
            if (fields.length != 3) return "malformed pin " + key;
            byte[] raw = Cache.STORE.getIndexes()[Integer.parseInt(fields[0])].getFile(Integer.parseInt(fields[1]), Integer.parseInt(fields[2]));
            if (raw == null || !pins.getProperty(key).equals(hex(MessageDigest.getInstance("SHA-256").digest(raw)))) return "pin " + key + " does not match this cache";
        }
        return null;
    }

    private static String hex(byte[] data) {
        StringBuilder out = new StringBuilder();
        for (byte value : data) out.append(String.format("%02x", value & 255));
        return out.toString();
    }
}
