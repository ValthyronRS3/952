package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * Round 5, stream {@code retaliate}: the auto-retaliate toggle, bound both ways.
 *
 * <h2>The live defect</h2>
 * The player reported that the toggle "does not seem to change anything, my character auto
 * retaliates no matter what I toggle". The state itself was never broken:
 * {@link Native950CombatSettings} stores it as bit 3 of one saved byte and
 * {@code Native950MeleeCombat} reads it in the one place a creature's attack can make the player
 * fight back. What was missing was the <b>inbound</b> wire: no server route consumed the click, so
 * the click changed nothing; and nothing republished varp 462 after a server-side change through
 * {@code ;;nxt retaliate}. Login was <b>already</b> publishing the server's value - see
 * {@link #publish(Player)} - so "the server never told the client what it held" was only ever true
 * of the moment after a change, not of login.
 *
 * <h2>The control, from the cache</h2>
 * Interface <b>1430</b> (the HUD strip) carries the button under container 1430:55:
 * <ul>
 * <li><b>1430:56</b> - the sprite. {@code varpTransmit [462]}, {@code onVarpTransmit [8130, self]}.</li>
 * <li><b>1430:58</b> - the hover host, {@code onMouseRepeat [8799, "Toggle Auto-Retaliate", ...]}.</li>
 * <li><b>1430:59</b> - the clickable sprite: <b>{@code optionMask 2}</b>, {@code ops ["Toggle"]},
 *     {@code onOp [8129, 93716536]} where {@code 93716536 == (1430 << 16) | 56}.</li>
 * </ul>
 * The cache authors the option mask itself, so the client submits IF_BUTTON1 without any server
 * {@code IF_SETEVENTS} - and it already did. The live capture
 * {@code temp/top50/live-session-2026-09-22.log} line 959 records
 * {@code Interface action 1430:59 option=1 slot=-1 item=-1} reaching the server mid-fight and
 * falling through every registered handler into {@code Native950Interactions.button}'s trace. This
 * class is therefore a <b>routing</b> fix, and that log line is the proof that the click arrives.
 *
 * <h2>Polarity: {@value #ON} means on</h2>
 * Client script <b>8129</b> (1430:59's {@code onOp}) flips varp 462 <i>locally</i> between 0 and 1
 * and redraws through 8131; that local flip is why the button looked like it worked. Script
 * <b>8131</b> initialises its labels to "Auto-retaliate disabled" with sprites 18617/18853/18854
 * and replaces them with "Auto-retaliate enabled" and 18618/20253/20254 when
 * {@code varp462 != 1}. The branch reading is not assumed: {@code tools/retaliate/branch_calibration.py}
 * shows over all 21,098 decodable 950 scripts that {@code 0x647} forms 205 three-or-more-constant
 * dispatch chains (the control being script 1741, whose arms are the documented run-orb values
 * 0/1/3/4 of varp 463, with the 0 arm assigning exactly the static graphics of 1465:19 and 1465:16)
 * while {@code 0x412} forms none and spends 63.1% of its comparisons on {@code -1}, the
 * {@code x != -1} guard idiom. So {@code 0x647} is equality, {@code 0x412} is its complement, and
 * <b>varp 462 == 0 is ON, 1 is OFF</b> - the polarity
 * {@code resources/native950/ui-bindings-950.json} and {@code CombatDefinitions.refreshAutoRelatie}
 * already carry.
 *
 * <h2>What is routed</h2>
 * Every option the cache authors for this state, so a control the server mounts later needs no
 * second fix. Only <b>1430:59</b> is reachable in the deployed build; the rest are recorded with
 * their evidence and refused nothing:
 * <table>
 * <tr><td>1430:59 op 1</td><td>"Toggle" - the HUD button. <b>Proven live.</b></td></tr>
 * <tr><td>1503:50 op 1</td><td>"Auto Retaliate" on the Legacy combat panel (onOp 9876). Its child
 *     sprite 1503:51 carries the same onOp but <b>no</b> option mask of its own, so the click belongs
 *     to the parent; it is pinned as evidence and deliberately not routed.</td></tr>
 * <tr><td>1616:10 op 2</td><td>"Toggle Auto Retaliate"; <b>no</b> client onOp, so only the server can move it.</td></tr>
 * <tr><td>1923:12 / 1923:74 op 1</td><td>"Toggle Auto Retaliate" (1923:12 redraws through 13896).</td></tr>
 * </table>
 * Interfaces 1503, 1616 and 1923 are not mounted by the Native950 layer today.
 *
 * <h2>What is NOT bound</h2>
 * The combat-experience selection that shares the same saved byte. Its only surface in this cache
 * is the Legacy panel 1503:37/41/45 ("Select", tooltips "Gain Strength XP in combat." and
 * "Gain Defence XP in combat."), whose script 9880 switches on the equipped weapon's class and
 * reads bit {@code index} of varbit <b>1906</b> (varp 627 bits 0..3), <b>1907</b> (4..5),
 * <b>1908</b> (6..7) or <b>53220</b> (30..31). That is a per-weapon-class bitmask, not the flat
 * five-bit selection {@link Native950CombatSettings} stores, and 1503 is not mounted. Interface
 * 1945, the window behind 1430:256 op 6 "Combat Settings", is the Revolution action-bar window
 * (1945:17 "Revolution Action Bar:", 1945:20 {@code varpTransmit [10160]}), as
 * {@code reports/r3-abilities3-2026-09-21.md} section 7 found. Both are refused here rather than
 * approximated; see {@code reports/r5-retaliate-2026-09-22.md}.
 */
public final class Native950AutoRetaliate {

    /** The player variable every retaliate readout in this cache listens on. */
    public static final int VARP = 462;
    /** Script 8131: {@code varp462 != 1} draws "Auto-retaliate enabled". */
    public static final int ON = 0, OFF = 1;

    /** The HUD button: interface, the clickable sprite, and the sprite that listens on {@link #VARP}. */
    public static final int FACE = 1430, TOGGLE = 59, SPRITE = 56, HOVER = 58, CONTAINER = 55;
    /** 1430:59's client-side handler and the component id it is given. */
    static final int TOGGLE_SCRIPT = 8129, SPRITE_SCRIPT = 8130, REDRAW_SCRIPT = 8131;

    /**
     * Every {interface, component, option} the cache authors for this state. Ordered with the one
     * reachable control first; {@link #handles} is a linear scan over six rows.
     */
    static final int[][] CONTROLS = {
        { 1430, 59, 1 }, { 1503, 50, 1 }, { 1616, 10, 2 }, { 1923, 12, 1 }, { 1923, 74, 1 },
    };
    /** The op label the cache gives each row above, at index {@code option - 1}. */
    static final String[] LABELS = { "Toggle", "Auto Retaliate",
        "Toggle Auto Retaliate", "Toggle Auto Retaliate", "Toggle Auto Retaliate" };
    /** Every definition {@code tools/retaliate/RetaliatePinProbe.java} writes: 10 components, 6 scripts. */
    static final int PIN_COUNT = 16;

    private static final String PINS = "/native950/retaliate-950.properties";
    private static Object verified, refused;

    private Native950AutoRetaliate() { }

    // ------------------------------------------------------------------ cache identity

    /**
     * Re-hashes every pinned definition AND re-derives the authored option masks, op labels and
     * varp transmit lists, so a cache that moved the button refuses the binding instead of routing
     * a click on something else.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The auto-retaliate binding requires the paired 950 cache");
        if (verified == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950AutoRetaliate.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 retaliate bindings " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision")))
            throw new IllegalStateException("retaliate bindings are not revision 950");
        int counted = 0;
        for (String key : pins.stringPropertyNames()) {
            if ("revision".equals(key)) continue;
            byte[] raw = file(key);
            if (raw == null || !pins.getProperty(key).equals(sha256(raw)))
                throw new IllegalStateException("Changed 950 retaliate definition " + key);
            counted++;
        }
        if (counted != PIN_COUNT)
            throw new IllegalStateException("The 950 retaliate binding is missing pins: " + counted);
        for (int row = 0; row < CONTROLS.length; row++) {
            int face = CONTROLS[row][0], component = CONTROLS[row][1], option = CONTROLS[row][2];
            IComponentDefinitions definitions = component(face, component);
            if ((settings(definitions) & (1 << option)) == 0)
                throw new IllegalStateException("950 component " + face + ":" + component
                        + " no longer authors option " + option + " (mask 0x"
                        + Integer.toHexString(settings(definitions)) + ")");
            if (definitions.ops == null || definitions.ops.length < option || !LABELS[row].equals(definitions.ops[option - 1]))
                throw new IllegalStateException("950 component " + face + ":" + component + " option " + option
                        + " is no longer \"" + LABELS[row] + "\"");
        }
        // The HUD button's own identity: the click handler, the component it redraws, and the fact
        // that the sprite beside it is what listens on varp 462.
        IComponentDefinitions toggle = component(FACE, TOGGLE);
        if (toggle.onOptHook == null || toggle.onOptHook.length != 2
                || !Integer.valueOf(TOGGLE_SCRIPT).equals(toggle.onOptHook[0])
                || !Integer.valueOf((FACE << 16) | SPRITE).equals(toggle.onOptHook[1]))
            throw new IllegalStateException("950 component " + FACE + ":" + TOGGLE
                    + " no longer redraws " + FACE + ":" + SPRITE + " through script " + TOGGLE_SCRIPT);
        IComponentDefinitions sprite = component(FACE, SPRITE);
        if (sprite.varpTransmitList == null || sprite.varpTransmitList.length != 1 || sprite.varpTransmitList[0] != VARP)
            throw new IllegalStateException("950 component " + FACE + ":" + SPRITE + " no longer listens on varp " + VARP);
        if (sprite.onVarpTransmitHook == null || sprite.onVarpTransmitHook.length == 0
                || !Integer.valueOf(SPRITE_SCRIPT).equals(sprite.onVarpTransmitHook[0]))
            throw new IllegalStateException("950 component " + FACE + ":" + SPRITE
                    + " no longer redraws through script " + SPRITE_SCRIPT);
        verified = Cache.STORE;
    }

    /**
     * The same verification as a boolean, complained about once per cache. A cache that moved the
     * button must stop this class routing clicks rather than toggle combat state from whatever now
     * sits at 1430:59; publishing varp 462 stays allowed, because the varp itself is declared in the
     * binding table and does not depend on the component layout.
     */
    static synchronized boolean bound() {
        if (Cache.STORE == null) return false;
        if (verified == Cache.STORE) return true;
        if (refused == Cache.STORE) return false;
        try { verifyCacheBindings(); return true; }
        catch (RuntimeException failure) {
            refused = Cache.STORE;
            System.out.println("[Valthyron952] Auto-retaliate binding refused: " + failure);
            return false;
        }
    }

    private static IComponentDefinitions component(int face, int component) {
        IComponentDefinitions[] definitions = IComponentDefinitions.getInterface(face);
        IComponentDefinitions found = definitions != null && component < definitions.length ? definitions[component] : null;
        if (found == null) throw new IllegalStateException("950 component " + face + ":" + component + " is absent");
        return found;
    }

    private static int settings(IComponentDefinitions definitions) {
        return definitions.activeProperties == null ? 0 : definitions.activeProperties.settings;
    }

    private static byte[] file(String key) {
        String[] parts = key.split("\\.");
        if (parts.length == 3 && "iface".equals(parts[0]))
            return Cache.STORE.getIndexes()[3].getFile(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
        if (parts.length == 2 && "script".equals(parts[0]))
            return Cache.STORE.getIndexes()[12].getFile(Integer.parseInt(parts[1]), 0);
        throw new IllegalStateException("Unexpected retaliate binding key " + key);
    }

    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    // ------------------------------------------------------------------ state

    /** The server's authoritative setting, the same one {@code Native950MeleeCombat} gates on. */
    public static boolean enabled(Player player) {
        return player != null && player.getCombatDefinitions() != null
                && player.getCombatDefinitions().isAutoRetaliate();
    }

    /** The value {@link #VARP} must carry for {@code enabled}: script 8131's own test. */
    public static int varpValue(boolean enabled) { return enabled ? ON : OFF; }

    private static boolean usable(Player player) {
        return player != null && player.isNative950() && player.isActive() && !player.hasFinished()
                && player.getPackets() != null;
    }

    /**
     * Publishes the server's setting onto varp 462, which is what 1430:56, 1503:50, 1923:12 and the
     * Legacy readouts redraw from. Called after every routed click and after every
     * {@code ;;nxt retaliate}, so the drawn state is never the client's own guess. A toggle that
     * draws the wrong state is as bad as one that does nothing.
     *
     * <p><b>Login is NOT this class's job and never was.</b> {@code Native950Session.ready} calls
     * {@code sendNative950LoginState()} immediately after {@code Native950Interactions.bootstrap()}
     * returns, and that burst has published varp 462 through
     * {@code CombatDefinitions.refreshAutoRelatie()} - with this same polarity - since long before
     * round 5; its javadoc already recorded "varp 462, where 1 means OFF". Round 5 first added a
     * second publish from inside the UI bootstrap and claimed the login direction was missing; the
     * verify pass removed it, because it was a duplicate that also landed BEFORE the point this
     * codebase deliberately picked for the var burst ("the stat and vital burst runs AFTER the UI
     * bootstrap has attached the panels ... the action-bar bars redraw from their varp/varbit
     * transmit hooks"). The acceptance's login and relogin checks still pass with no hook at all,
     * which is how that was established; they stand as a regression guard on the existing burst.
     * {@code ;;nxt combatxp} needs no publish either: it preserves the retaliate bit rather than
     * changing it.
     */
    public static void publish(Player player) {
        if (!usable(player)) return;
        try { player.getPackets().sendConfig(VARP, varpValue(enabled(player))); }
        catch (RuntimeException refused) { System.out.println("[Valthyron952] Auto-retaliate not published: " + refused); }
    }

    /** Sets the saved bit and republishes it. The single entry point for every server-side change. */
    public static void set(Player player, boolean on) {
        if (player == null || player.getCombatDefinitions() == null) return;
        player.getCombatDefinitions().setAutoRetaliate(on);
        publish(player);
    }

    // ------------------------------------------------------------------ routing

    /** True for any option the cache authors for this state, and only with no slot and no item. */
    public static boolean handles(InterfaceAction action) {
        if (action == null || action.slot() != -1 || action.itemId() != -1) return false;
        for (int[] control : CONTROLS)
            if (action.interfaceId() == control[0] && action.componentId() == control[1]
                    && action.option() == control[2]) return true;
        return false;
    }

    /**
     * Flips the saved bit and echoes the server's new value back on varp 462.
     *
     * <p>The echo is not redundant. For 1430:59, 1503:50/51 and 1923:12 the client has already
     * flipped its own copy through scripts 8129/9876, so the echo normally re-asserts the value the
     * client just drew and nothing flickers; when the two disagree the server's value wins, which
     * is the only way a stale client can be corrected. For 1616:10 op 2 and 1923:74 the cache
     * authors no {@code onOp} at all, so this echo is the only thing that can redraw them.
     *
     * <p>The chatbox line is this server's own addition, not retail's: retail redraws the button
     * and says nothing. It is kept because it is the one signal that distinguishes "the click
     * reached the server" from "the client flipped its own sprite", which is exactly the confusion
     * that produced the live report.
     */
    public static boolean handle(Player player, InterfaceAction action) {
        if (!handles(action) || !bound()) return false;
        if (player == null || player.getCombatDefinitions() == null) return true;
        boolean next = !enabled(player);
        set(player, next);
        if (player.isNative950()) player.sendMessage("Auto-retaliate is now " + (next ? "on" : "off") + ".");
        System.out.println("[Valthyron952] Auto-retaliate " + (next ? "on" : "off") + " from "
                + action.interfaceId() + ":" + action.componentId() + " option=" + action.option()
                + " (varp " + VARP + "=" + varpValue(next) + ")");
        return true;
    }
}
