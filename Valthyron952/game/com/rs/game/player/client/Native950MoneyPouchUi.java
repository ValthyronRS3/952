package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.DBRow;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Properties;

/**
 * The money pouch the player can actually see and click: the always-visible coin counter under the
 * backpack, and the pouch button's menu.
 *
 * <h2>Where it lives</h2>
 *
 * The wiki puts it exactly where the client does - "the amount of coins in the pouch is visible at
 * the bottom of the inventory pane" (<i>Money pouch</i>). In the 950 cache that row of icons is a
 * single component, <b>1473:9</b>, which the client expands into one <i>actor</i> per row of
 * enum <b>5136</b>; each row is a DB row in {@code 2/41} carrying the icon's name, sprite, tooltip
 * and menu options. {@code HANDOFF-950.md} already records this for the Invention icon
 * ("backpack 1473:9 uses enum 5134/type 2 -&gt; enum 5136/row 0 -&gt; DB row 1012"), and
 * {@link Native950InventionUi} drives that row today.
 *
 * <pre>  enum 5136  actor 0 -> row 1012  Invention Materials   ops [Invention Materials]
 *             actor 1 -> row 1013  Currencies            ops [Check Currency Pouch, View All Currency]
 *             actor 2 -> row 1014  Wealth Evaluator      ops [Wealth Evaluator]
 *             actor 3 -> row 6976  Toggle Dragging       ops [Toggle]
 *             actor 4 -> row 1015  Price Checker         ops [Price Checker, Examine Money Pouch,
 *                                                             Withdraw Money Pouch]
 *             actor 5 -> row 1016  (unnamed)             ops none</pre>
 *
 * Actor 4 is the money pouch, and its three options are the three the wiki lists: "Price checker
 * (default) ... Examine money pouch ... Withdraw money pouch".
 *
 * <h2>Why the button sent nothing</h2>
 *
 * 1473:9's authored {@code optionMask} is <b>0</b> and it carries no menu ops of its own - the ops
 * live in the DB rows, and the event mask that makes an actor submit a click is the server's to
 * send. This port armed exactly one slot, the Invention row's, so every other actor - the pouch
 * included - was rendered and inert. Nothing overwrote a cache-authored mask here (the Destroy
 * failure mode); there was simply never a mask at all. {@link #armPackets()} adds the pouch row.
 *
 * <h2>Which slot the pouch is</h2>
 *
 * {@code protocol-analysis/toolbelt-950.md} records the packing from the NXT binary: "Native
 * constructor 0x1401d7ecd reads actor+0x100/child+0x104 and packs positive actors as
 * {@code ((actor+15)<<8)|child}", written as the wire slot by the IF_BUTTON writer. The two
 * bindings this port already ships instantiate it: the Invention row is actor 0 child 1 and arrives
 * as plain slot <b>1</b>; the equipment footer's tool belt is actor 2 child 1 and is accepted as
 * <b>4353</b> = {@code ((2+15)<<8)|1}. Child 1 is the clickable background in both
 * ({@code HANDOFF-950.md}: "script 16557 mode 0 selects child1 (background) ...; child2 is
 * decorative"). So the pouch, actor 4 child 1, is slot {@code ((4+15)<<8)|1} = <b>4865</b>.
 *
 * <p>{@link #slot()} does not hard-code that: it re-derives the actor from enum 5136 by finding the
 * row that carries the Withdraw option, so a cache that reorders the strip moves the binding with
 * it and a cache that removes the row fails the pin instead of arming a wrong slot. The packing
 * rule itself is read from the client analysis above and is <b>derived, not proven here</b> - if it
 * is wrong the button stays inert exactly as it is today, which is the same safe failure the
 * Destroy fix left behind: no packet, no withdrawal, nothing lost.
 *
 * <h2>Why the counter read 0</h2>
 *
 * 1473:9 declares {@code invTransmitList = [623]} with {@code onInvTransmit = script 11047}: the
 * client redraws the counter when <b>container 623</b> changes, and 623 is the very container the
 * 910 {@code MoneyPouch.refresh()} writes. This port never sent it, so the counter sat at its
 * initial 0 no matter what the pouch held. {@link #counterPacket(int)} sends it.
 *
 * <p>The previous pass concluded the opposite - "no component transmitting container 623" - from a
 * scan that called {@code IComponentDefinitions.getInterface}, which throws for every component
 * whose format byte is not 255 and therefore skipped every 950 group. {@code tools/PouchContainerScan.java}
 * redoes it over raw bytes and finds seven: 517:18, 1446:22 (the Hero Summary field this port
 * already drives by IF_SETTEXT), 1473:9, 1474:12, 1666:0, 1666:1 and 1920:10. One container update
 * refreshes all of them, so the Hero Summary keeps working and gains a second, cache-native path.
 */
public final class Native950MoneyPouchUi {

    /** The backpack icon strip, and the Loadout page's copy of it. */
    public static final int STRIP_INTERFACE = 1473, STRIP_COMPONENT = 9, LOADOUT_INTERFACE = 1474, LOADOUT_COMPONENT = 12;

    /** The enum listing the strip's rows in actor order. */
    public static final int STRIP_ENUM = 5136;

    /** The money-pouch DB row in table 2/41. */
    public static final int POUCH_ROW = 1015;

    /** The client script the strip runs when container 623 changes. */
    public static final int REDRAW_SCRIPT = 11047;

    /** The money-pouch container the counter is drawn from. */
    public static final int CONTAINER = 623;

    /** Cache option indexes on the pouch row, in the order the DB row lists them. */
    public static final int OP_PRICE_CHECKER = 1, OP_EXAMINE = 2, OP_WITHDRAW = 3;

    /** The captions the DB row authors, matched before any of them is honoured. */
    public static final String PRICE_CHECKER = "Price Checker", EXAMINE = "Examine Money Pouch",
            WITHDRAW = "Withdraw Money Pouch";

    /** Ops 1..3 only. No drag bit: the wiki's drag-to-alch shortcut is not ported. */
    public static final int EVENT_MASK = (1 << OP_PRICE_CHECKER) | (1 << OP_EXAMINE) | (1 << OP_WITHDRAW);

    /** The clickable subchild of a strip actor; child 2 is decorative. */
    private static final int CLICK_CHILD = 1;

    static final String PINS = "/native950/money-pouch-ui-950.properties";

    private static final Properties PROPERTIES = new Properties();
    private static Object verifiedStore;
    private static int resolvedSlot = -1;
    private static boolean resolved;
    private static Object resolvedStore;

    private Native950MoneyPouchUi() { }

    /**
     * The client's packing of a dynamic strip actor into the wire slot of an interface action.
     * Actor 0 is not packed; see the class comment for the source.
     */
    public static int packSlot(int actor, int child) {
        if (actor < 0 || child < 0) return -1;
        return actor > 0 ? ((actor + 15) << 8) | child : child;
    }

    /**
     * The wire slot the pouch icon's clicks arrive on, derived from the cache rather than assumed:
     * the actor is whichever enum-5136 row carries the Withdraw caption.
     *
     * @return the slot, or -1 when this cache has no such row (the button is then never armed).
     */
    public static synchronized int slot() {
        if (resolved && resolvedStore == Cache.STORE) return resolvedSlot;
        int actor = pouchActor();
        resolvedSlot = actor < 0 ? -1 : packSlot(actor, CLICK_CHILD);
        resolvedStore = Cache.STORE;
        resolved = true;
        return resolvedSlot;
    }

    /**
     * The enum-5136 actor whose DB row carries the Withdraw option, or -1.
     *
     * <p>A cache that cannot answer is -1, not an exception: this is reached from the interface
     * router on every button click, and "there is no pouch icon in this cache" must leave the click
     * unclaimed rather than break every other button with it.
     */
    static int pouchActor() {
        try {
            if (Cache.STORE == null) return -1;
            ClientScriptMap strip = ClientScriptMap.getMap(STRIP_ENUM);
            if (strip == null) return -1;
            for (int actor = 0; actor < 32; actor++) {
                Object row = strip.getValue(actor);
                if (!(row instanceof Integer)) continue;
                if (option((Integer) row, OP_WITHDRAW, WITHDRAW)) return actor;
            }
        } catch (RuntimeException unreadable) { return -1; }
        return -1;
    }

    /** True when DB row {@code row} authors {@code caption} at 1-based option {@code index}. */
    static boolean option(int row, int index, String caption) {
        DBRow def;
        try { def = DBRow.getDBRow(row); } catch (RuntimeException unreadable) { return false; }
        if (def == null) return false;
        Object[] ops = def.getDataInIndex(4);
        // Field 4 is a flat (flag, caption) pair list, so option N's caption is at 2N-1.
        int at = index * 2 - 1;
        return ops != null && at < ops.length && caption.equalsIgnoreCase(String.valueOf(ops[at]));
    }

    /** True for a click on the pouch icon: the strip component, its derived slot, no item. */
    public static boolean isPouchIcon(Native950Actions.InterfaceAction action) {
        if (action == null) return false;
        int slot = slot();
        return slot >= 0 && action.interfaceId() == STRIP_INTERFACE && action.componentId() == STRIP_COMPONENT
                && action.slot() == slot && action.itemId() == -1;
    }

    /** The IF_SETEVENTS that makes the pouch icon's three options submit. */
    public static Native950Packets.Packet[] armPackets() {
        int slot = slot();
        if (slot < 0) return new Native950Packets.Packet[0];
        return new Native950Packets.Packet[] {
            Native950Packets.interfaceEvents(STRIP_INTERFACE, STRIP_COMPONENT, slot, slot, EVENT_MASK)
        };
    }

    /**
     * The container update that redraws every money-pouch readout the cache binds, the backpack
     * counter included. An empty pouch is an empty slot: {@code inventoryFull} refuses a real item
     * id with amount 0.
     */
    public static Native950Packets.Packet counterPacket(long total) {
        // COINS64: the pouch is TWO stacks in inv 623 (cache inv config: size 2) - base coins 995 and the 1B coin
        // 54830 - and client script 5567 reads it as inv_total(623,54830)*1e9 + inv_total(623,995). Scripts
        // 17370/17372/17373 then pick the label and the colour tier (yellow/white/green/blue/purple/orange) from that
        // long, so this container is the whole of the server's part in the stack colour. Empty slots are -1/0.
        int[] stacks = Native950Coins.split(total);
        return Native950Packets.inventoryFull(CONTAINER, false,
                new int[] {stacks[0] > 0 ? Native950MoneyPouch.COINS : -1, stacks[1] > 0 ? Native950Coins.BILLION_COIN : -1},
                new int[] {stacks[0], stacks[1]});
    }

    /** Client script 20907(long delta, int flag): the floating +/- figure over the pouch (flag 0 = the ordinary strips). */
    public static final int FIGURE_SCRIPT = 20907;

    /**
     * COINS64: the pouch's gain/loss figure. 20907 -> 20908 -> 3878 prints "+" and the 17370 label in the amount's colour
     * tier, or "-" in red (0xFF0000); 20910 covers the Long.MIN_VALUE "Lots" case. The wiki's Money pouch page describes
     * the icon glowing gold on a gain and red on a spend, with a small coloured figure showing the change.
     */
    public static Native950Packets.Packet figurePacket(long delta) {
        return Native950Packets.runClientScript(FIGURE_SCRIPT, delta, 0);
    }

    /** The 910 engine's own Examine wording, which the wiki does not publish. */
    public static String examineMessage(long total) {
        return "Your money pouch currently contains " + String.format(Locale.US, "%,d", Native950Coins.clamp(total))
                + " coins.";
    }

    /** Verifies every cache file this binding reads, and that the strip still names the pouch row. */
    public static synchronized boolean verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The 950 money-pouch UI requires the paired flat cache");
        if (verifiedStore == Cache.STORE) return true;
        if (PROPERTIES.isEmpty()) load();
        boolean valid = true;
        for (String key : PROPERTIES.stringPropertyNames()) {
            String[] words = key.split("\\.");
            int index = Integer.parseInt(words[0]), group = Integer.parseInt(words[1]), file = Integer.parseInt(words[2]);
            byte[] data = Cache.STORE.getIndexes()[index].getFile(group, file);
            if (data == null) throw new IllegalStateException("Missing money-pouch UI cache file " + key);
            valid &= NativeCacheVerification.requireBinding("950 money-pouch UI",
                    index + "/" + group + "/" + file, PROPERTIES.getProperty(key), sha256(data));
        }
        // The row must still author all three options the wiki lists, at the indexes this code
        // routes, or nothing is armed at all.
        int actor = pouchActor();
        valid &= NativeCacheVerification.requireBinding("950 money-pouch UI", "enum 5136 pouch actor",
                String.valueOf(POUCH_ROW), String.valueOf(actor < 0 ? -1
                        : ClientScriptMap.getMap(STRIP_ENUM).getValue(actor)));
        valid &= NativeCacheVerification.requireBinding("950 money-pouch UI", "2/41/1015 options",
                PRICE_CHECKER + "|" + EXAMINE + "|" + WITHDRAW,
                (option(POUCH_ROW, OP_PRICE_CHECKER, PRICE_CHECKER) ? PRICE_CHECKER : "?") + "|"
                        + (option(POUCH_ROW, OP_EXAMINE, EXAMINE) ? EXAMINE : "?") + "|"
                        + (option(POUCH_ROW, OP_WITHDRAW, WITHDRAW) ? WITHDRAW : "?"));
        verifiedStore = Cache.STORE;
        return valid;
    }

    private static void load() {
        try (InputStream in = Native950MoneyPouchUi.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 money-pouch UI cache bindings");
            PROPERTIES.load(in);
        } catch (java.io.IOException unreadable) {
            throw new IllegalStateException("Cannot read the 950 money-pouch UI cache bindings", unreadable);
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
