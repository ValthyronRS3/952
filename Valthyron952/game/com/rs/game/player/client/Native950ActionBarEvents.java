package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * The event masks the 950 client needs before an action bar drag can start, and the oracle that
 * re-derives every one of them from the cache.
 *
 * <p><b>Why this class exists.</b> Two live sessions
 * (temp/top50/live-session-2026-09-21.log, -2026-09-22.log) showed the user dragging abilities onto
 * the action bar with <em>no</em> client packet of any kind arriving, before and after round 4's
 * fix. The action bar's own components are armed by the cache and are correct; the Powers ability
 * rows are armed by the server, and the server was sending a mask that the client's begin-drag gate
 * does not accept.
 *
 * <p><b>The mask layout, disassembled from rs2client.exe</b> - see
 * reports/r5-abardrag-drag-gate-derivation.md for the walk, the addresses and the whole-cache
 * census. Round 4 derived this by analogy instead and shipped a build on which the drag still did
 * not start.
 * <ul>
 * <li>bit 0 is the pause/continue button and bits 1..10 are options 1..10: the client's own click
 *     gate is {@code lea ecx,[op+1]; shr edx,cl; test dl,1} at 950 {@code 0x14016a752};</li>
 * <li>bits 11..17 are the seven-bit use-on window ({@code test dword [rax],0x3f800} at
 *     {@code 0x14019f723}, {@code shr edx,0xb; and edx,0x7f} at {@code 0x1401d1797});</li>
 * <li><b>bits 18..20 are the drag parent depth and bit 23 makes the drag rootless.</b> The
 *     begin-drag gate at {@code 0x1401aa780} is
 *     {@code test ecx,0x1c0000; jne begin; shr ecx,0x17; test cl,1; jne begin} and nothing else:
 *     a component is a drag <em>source</em> exactly when one of those two holds, and the root
 *     resolver {@code 0x1401ab880} reads bit 23 first ({@code shr eax,0x17}) and otherwise walks
 *     {@code (mask >> 18) & 7} parents;</li>
 * <li><b>bit 21 is the <em>drop</em> bit</b>, not the drag bit: {@code shr ecx,0x15; test cl,1} at
 *     {@code 0x1401a4fe9} is the only test that makes a component the drop target
 *     ({@code [state+0x2b8]}), which is the field the opcode 12 writer {@code 0x1401abe30} reads
 *     as the packet's target - its source comes from {@code [state+0x288]}, written by the
 *     begin-drag gate above.</li>
 * </ul>
 *
 * <p>So {@code 1430:65+13k} ({@value #SLOT_DROP_EVENTS}) and {@code 1430:66+13k}
 * ({@value #SLOT_USE_EVENTS}) were never the problem: a bar slot is a drop host and bit 21 is
 * exactly right for one. What was missing was a drag source at the other end.
 *
 * <p>A Powers ability row is a <b>dynamic</b> child of its page's grid: interfaces 1449, 1450,
 * 1456, 1459 and 1880 author twelve components each and not one of them carries a mask, an op or a
 * drag field, and {@code xrefs 0x1401a0d90} shows no CS2 opcode can write the runtime event map
 * either - only the two packet parsers do - so the row's entire mask arrives in the server's
 * IF_SETEVENTS. It therefore needs {@value #POWERS_ROW_EVENTS}: option 1 so the row can still be
 * clicked, and bit 23 so the drag starts and is rootless, which is what a drag that has to leave
 * the Powers window and land on interface 1430 requires. A depth would bind the drag to an
 * ancestor inside the book instead; the report says why bit 23, which no cache component authors,
 * is nevertheless the client's own spelling for a server-armed row.
 *
 * <p><b>What the client does next</b> (decoded with tools/verify_950_ui_scripts.py):
 * {@code 1430:66+13k.onDragComplete [7001, self, +5, +6]} runs 7001 -&gt; 7002 -&gt; 7972 -&gt;
 * 11790 -&gt; <b>11793</b>, and 11793 writes the slot with CS2 {@code pop_var} into varp
 * {@code 739+slot} and varp {@code 823+slot} - the same varps {@code Native950ActionBar.publish}
 * writes - before 7680/7686 redraw it, so part of what the user sees after a drop is the client's
 * own write.
 *
 * <p>Client opcode 12 is emitted <em>as well</em>: the release handler {@code 0x1401aaac0} calls
 * the root resolver at {@code 0x1401ab2cf} and then, at {@code 0x1401ab2e8}, the opcode 12 writer
 * {@code 0x1401abe30} whenever the resolver produced a root or reported the drag rootless - which
 * is the same condition that let the drag begin in the first place. {@code Native950Actions}
 * already decodes that frame byte for byte and {@code Native950ActionBar.drag} routes it. If it
 * nevertheless does not arrive, {@code Native950ActionBar.handle} says so out loud when a slot the
 * server believes is empty is clicked, instead of ignoring it.
 */
public final class Native950ActionBarEvents {
    private static final String PINS = "/native950/actionbar-950.properties";
    /**
     * Bit 21: the component may <b>receive</b> a drop. Client {@code 0x1401a4fe9}. This is the bit
     * round 4 mistook for the drag bit; it is why that round changed nothing.
     */
    public static final int DROP_TARGET = 0x200000;
    /** Bits 18..20: the drag parent depth, non-zero for a bounded drag. Client {@code 0x1401aa787}. */
    public static final int DRAG_DEPTH = 0x1c0000;
    /**
     * Bit 23: the component may be <b>dragged</b>, and the drag is rootless - no parent walk, so it
     * is not bound to any ancestor and can be dropped on another interface. Client
     * {@code 0x1401aa78f} (begin drag) and {@code 0x1401ab907} (root resolver).
     */
    public static final int DRAG_SOURCE = 1 << 23;
    /** {@code 1430:65+13k} as the cache authors it: the drop host, drop bit and no options. */
    public static final int SLOT_DROP_EVENTS = DROP_TARGET;
    /** {@code 1430:66+13k} as the cache authors it: the "Use" sprite, drop bit and option 1. */
    public static final int SLOT_AUTHORED_USE_EVENTS = DROP_TARGET | 2;
    /** The unlocked bar also grants the verified rootless drag-source bit, retaining its drop and click gates. */
    public static final int SLOT_USE_EVENTS = SLOT_AUTHORED_USE_EVENTS | DRAG_SOURCE;
    /**
     * A Powers ability row the server supports: option 1 so it can be clicked, bit 23 so it can be
     * picked up and carried out of the book onto the action bar.
     */
    public static final int POWERS_ROW_EVENTS = DRAG_SOURCE | 2;
    /**
     * Combat spell rows: option 1 + option 2 + drag source. Wiki Autocast - standard book left-click is Autocast and
     * right-click Cast; Ancient swaps those defaults. CS2 8426/6995 fills the op texts when the matching bits are armed
     * (see Native950AnimateDead mask 6 for the two-option pattern).
     */
    public static final int SPELL_COMBAT_EVENTS = POWERS_ROW_EVENTS | 4;
    /** Every other row of a Powers grid: no option and no drag, so it cannot be half-placed. */
    public static final int POWERS_ROW_CLEARED = 0;
    /** The gear sprite of the main bar and its authored option mask (options 1..9 plus the drop bit). */
    public static final int MENU = 256, MENU_EVENTS = 0x2003fe;
    /**
     * {@code 1430:254} Choose Option for Action Bar Preset 1..18: option n is bit n
     * ({@code ((1&lt;&lt;18)-1)&lt;&lt;1} = {@code 0x7fffe}). Left-click (option 1) flicks to the
     * next bar; options 2..18 jump. Cache arrow strips keep their authored jump bits plus option 1.
     */
    public static final int BAR_NUMBER_EVENTS = ((1 << 18) - 1) << 1;
    /** {@code 1430:258} prev arrow: cache 0x1c0 (ops 16..18) plus option 1 for cycle. */
    public static final int BAR_PREV_EVENTS = 0x1c0 | 2;
    /** {@code 1430:259} next arrow: cache 0x7c0 (ops 11..15) plus option 1 for cycle. */
    public static final int BAR_NEXT_EVENTS = 0x7c0 | 2;
    /** {@code 1430:260}/{@code 261} jump strips: cache 0x7c0 (ops 6..10 -> bars 6..10 / 1..5). */
    public static final int BAR_JUMP_EVENTS = 0x7c0;
    /** The nine options the cache authors on {@link #MENU}, in order. */
    public static final String[] MENU_OPS = {"Action Bar Settings", "Auto-setup Action Bar",
            "Clear Action Bar", "Share Action Bar", "---", "Combat Settings",
            "Combat Mode: Full manual", "Combat Mode: Revolution", "Combat Mode: Classic"};
    /** The client-side drag-complete entry point authored on every slot's "Use" sprite. */
    public static final int ON_DRAG_COMPLETE = 7001;
    /** The Powers surfaces and the grid each one's own onLoad hook resolves to through 8422/8423. */
    public static final int[] POWERS_FACE = {1449, 1450, 1456, 1459, 1880};
    public static final int[] POWERS_GRID = {1, 3, 1, 1, 1};
    /** Components every Powers page authors, all of them mask-free. */
    public static final int POWERS_COMPONENTS = 12;
    /** The docked Powers panel and the arguments of its own onLoad hook 1449:6. */
    public static final int SIDEBAR = 1449, SIDEBAR_LOADER = 8422;
    public static final int[] SIDEBAR_LOAD_ARGS = {(1449 << 16) | 7, (1449 << 16) | 8, (1449 << 16) | 11, 12};
    private static Object verified;

    private Native950ActionBarEvents() { }

    /**
     * Arms the fourteen unlocked slots as drag sources as well as drop targets. The Use sprite
     * retains its authored option 1 and onDragComplete 7001 hook, so moving a slot does not remove
     * ordinary click/keybind activation. The cache-authored mask is verified separately below.
     */
    static void armBar(Channel owner) {
        if (owner == null) return;
        for (int slot = 0; slot < Native950ActionBar.SLOTS; slot++) {
            owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE,
                    Native950ActionBar.FIRST_DROP + Native950ActionBar.STRIDE * slot, -1, -1, SLOT_DROP_EVENTS));
            owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE,
                    Native950ActionBar.FIRST_USE + Native950ActionBar.STRIDE * slot, -1, -1, SLOT_USE_EVENTS));
        }
        // Wiki Changing action bars / Lock: number (left-click flick, right-click 1..18), arrows + jump strips, lock, gear.
        owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE, MENU, -1, -1, MENU_EVENTS));
        owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE, Native950ActionBar.BAR_NUMBER, -1, -1, BAR_NUMBER_EVENTS));
        owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE, Native950ActionBar.BAR_PREV, -1, -1, BAR_PREV_EVENTS));
        owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE, Native950ActionBar.BAR_NEXT, -1, -1, BAR_NEXT_EVENTS));
        owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE, Native950ActionBar.BAR_JUMP_HI, -1, -1, BAR_JUMP_EVENTS));
        owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE, Native950ActionBar.BAR_JUMP_LO, -1, -1, BAR_JUMP_EVENTS));
        owner.write(Native950Packets.interfaceEvents(Native950ActionBar.FACE, Native950ActionBar.BAR_LOCK, -1, -1, 2));
    }

    /**
     * Re-derives every authored mask this contract depends on and re-hashes every pinned
     * definition, so a cache that moved the slots, dropped the drag bit or changed the menu options
     * refuses the bar instead of arming the wrong component.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The action bar requires the paired 950 cache");
        if (verified == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950ActionBarEvents.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 action bar bindings " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision")))
            throw new IllegalStateException("action bar bindings are not revision 950");
        int counted = 0;
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            byte[] raw = file(key);
            if (raw == null || !pins.getProperty(key).equals(sha256(raw)))
                throw new IllegalStateException("Changed 950 action bar definition " + key);
            counted++;
        }
        if (counted < 2 * Native950ActionBar.SLOTS + 1)
            throw new IllegalStateException("The 950 action bar is missing pins: " + counted);
        IComponentDefinitions[] bar = IComponentDefinitions.getInterface(Native950ActionBar.FACE);
        if (bar == null) throw new IllegalStateException("950 interface 1430 is absent");
        if ((POWERS_ROW_EVENTS & (DRAG_DEPTH | DRAG_SOURCE)) == 0)
            throw new IllegalStateException("The Powers row mask carries no drag source: the 950"
                    + " begin-drag gate at 0x1401aa780 accepts only bits 18..20 or bit 23");
        // Round 2: the (hash, slot) key those masks are addressed to is now derived from the cache,
        // not assumed - script 8423 pre-creates children 0..263 on every Powers grid and script 8426
        // fills child i from enum key i. See Native950PowersRows.
        Native950PowersRows.verifyCacheBindings();
        for (int slot = 0; slot < Native950ActionBar.SLOTS; slot++) {
            int drop = Native950ActionBar.FIRST_DROP + Native950ActionBar.STRIDE * slot;
            mask(bar, drop, SLOT_DROP_EVENTS);
            IComponentDefinitions use = mask(bar, Native950ActionBar.FIRST_USE + Native950ActionBar.STRIDE * slot, SLOT_AUTHORED_USE_EVENTS);
            if (use.onDragCompleteHook == null || use.onDragCompleteHook.length == 0
                    || !Integer.valueOf(ON_DRAG_COMPLETE).equals(use.onDragCompleteHook[0]))
                throw new IllegalStateException("950 action bar slot " + (slot + 1)
                        + " no longer completes its drag through script " + ON_DRAG_COMPLETE);
            // The "Use" sprite is a CHILD of the drop host, so it is the innermost component under
            // the cursor and therefore the one a click is delivered on. If the cache ever inverts
            // that nesting the click would land on the drop host, which authors no option at all.
            if (use.parentLayer != ((Native950ActionBar.FACE << 16) | drop))
                throw new IllegalStateException("950 component 1430:"
                        + (Native950ActionBar.FIRST_USE + Native950ActionBar.STRIDE * slot)
                        + " is no longer a child of the drop host 1430:" + drop);
        }
        IComponentDefinitions menu = mask(bar, MENU, MENU_EVENTS);
        if (menu.ops == null || menu.ops.length != MENU_OPS.length)
            throw new IllegalStateException("950 component 1430:" + MENU + " no longer carries nine options");
        for (int op = 0; op < MENU_OPS.length; op++)
            if (!MENU_OPS[op].equals(menu.ops[op]))
                throw new IllegalStateException("950 component 1430:" + MENU + " option " + (op + 1)
                        + " is no longer \"" + MENU_OPS[op] + "\"");
        if (menu.onOptHook != null)
            throw new IllegalStateException("950 component 1430:" + MENU + " gained a client-side onOp hook");
        for (int page = 0; page < POWERS_FACE.length; page++) {
            IComponentDefinitions[] powers = IComponentDefinitions.getInterface(POWERS_FACE[page]);
            if (powers == null || powers.length != POWERS_COMPONENTS)
                throw new IllegalStateException("950 Powers interface " + POWERS_FACE[page]
                        + " no longer authors " + POWERS_COMPONENTS + " components");
            IComponentDefinitions grid = powers[POWERS_GRID[page]];
            if (grid == null) throw new IllegalStateException("950 Powers grid " + POWERS_FACE[page]
                    + ":" + POWERS_GRID[page] + " is absent");
            if (settings(grid) != 0 || grid.ops != null)
                throw new IllegalStateException("950 Powers grid " + POWERS_FACE[page] + ":"
                        + POWERS_GRID[page] + " now authors its own events; the server mask would be overridden");
        }
        IComponentDefinitions sidebar = IComponentDefinitions.getInterface(SIDEBAR)[6];
        if (sidebar == null || sidebar.onLoadHook == null
                || sidebar.onLoadHook.length != 1 + SIDEBAR_LOAD_ARGS.length
                || !Integer.valueOf(SIDEBAR_LOADER).equals(sidebar.onLoadHook[0]))
            throw new IllegalStateException("950 component 1449:6 no longer loads through " + SIDEBAR_LOADER);
        for (int i = 0; i < SIDEBAR_LOAD_ARGS.length; i++)
            if (!Integer.valueOf(SIDEBAR_LOAD_ARGS[i]).equals(sidebar.onLoadHook[i + 1]))
                throw new IllegalStateException("950 component 1449:6 changed its own loader argument " + i);
        verified = Cache.STORE;
    }

    private static IComponentDefinitions mask(IComponentDefinitions[] face, int component, int expected) {
        IComponentDefinitions c = component < face.length ? face[component] : null;
        if (c == null) throw new IllegalStateException("950 component 1430:" + component + " is absent");
        if (settings(c) != expected)
            throw new IllegalStateException("950 component 1430:" + component + " authors mask 0x"
                    + Integer.toHexString(settings(c)) + ", not 0x" + Integer.toHexString(expected));
        return c;
    }

    private static int settings(IComponentDefinitions c) {
        return c.activeProperties == null ? 0 : c.activeProperties.settings;
    }

    private static byte[] file(String key) {
        String[] parts = key.split("\\.");
        if (parts.length == 3 && "iface".equals(parts[0]))
            return Cache.STORE.getIndexes()[3].getFile(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        if (parts.length == 2 && "script".equals(parts[0]))
            return Cache.STORE.getIndexes()[12].getFile(Integer.parseInt(parts[1]), 0);
        throw new IllegalStateException("Unexpected action bar binding key " + key);
    }

    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
