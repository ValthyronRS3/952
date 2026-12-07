package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/**
 * Stream death2 (#7 round 2, verify follow-up): the gravestone's on-screen countdown, bound.
 *
 * <h2>Why this is no longer a refusal</h2>
 * The round-2 report recorded the timer HUD as unbindable because client script <b>17114</b> reads the
 * packed variable {@code 0x02032F00}, which is domain 2 (a client variable), and this tree refuses varc
 * transport ("no varc has a verified 910-to-950 correspondence"). That is true of 17114 - and irrelevant,
 * because the client writes that variable <i>itself</i>. Interface <b>1483</b> component <b>0</b> declares
 * {@code varpTransmit [10748]} with {@code onVarpTransmit [17112]}, and script 17112 is:
 *
 * <pre>
 *   getvarbit 0x00CCBC00        // varbit 52412
 *   push 0; (compare); branch   // nothing to show when it is zero
 *   getvarbit 0x00CCBC00
 *   push 30; multiply
 *   setvar 0x02032F00           // the client variable 17114 reads
 *   push 2435; push ""; push 97189888 (1483:0); ...
 *   gosub 17113                 // the client's own per-frame countdown
 * </pre>
 *
 * So the server side of this HUD is one ordinary <b>varbit</b> write. 17113 decrements the client variable
 * on its own and calls 17114, which divides by 50 for seconds, formats m:ss and calls 17116 to draw
 * interface 1483 components 1/4/5/6/9/10 with sprite 24190 and the label
 * "Time until gravestone collapses". {@code varbit 52412 * 30 / 50 == varbit * 0.6s}, so the varbit is the
 * remaining time in <b>game ticks</b> - exactly what {@link Native950Gravestones} already counts down.
 *
 * <h2>Where it mounts</h2>
 * The same derivation every other slot in {@code resources/native950/ui-bindings-950.json} uses:
 * enum <b>7716</b> key <b>1010</b> -&gt; struct <b>21312</b>, whose param 3493 names it <b>"Death Status"</b>,
 * param 3505 = 96797292 = <b>1477:620</b> (attach) and param 3503 = 96797290 = <b>1477:618</b> (wrapper).
 * The key is not a guess either: interface 1483 component 1 carries
 * {@code onLoad [8420, 97189890, 97189895, 97189891, -1, "", 21259, 1010]} - it declares slot key 1010
 * itself, the same shape as the action bar's {@code 8109(1003)}. Because that onLoad hook runs the slot's
 * own layout helpers, no geometry script is sent (the action-bar precedent in {@code Native950StatsUi}),
 * and nothing here writes to a saved client layout preset.
 *
 * <h2>What is still not bound</h2>
 * The HUD's own option <b>"Go to grave"</b> (1483:4, no client {@code onOp}, so the click reaches the
 * server) is answered with the grave's location and remaining time in the chatbox: this tree has no
 * verified world-map marker or waypoint packet, and inventing one would be a guess. The grave loot box and
 * the hint icon remain unestablished.
 */
public final class Native950GraveTimerHud {
    /** The HUD interface, its root window and the derived "Death Status" slot. */
    public static final int INTERFACE = 1483, ROOT = 1477, SLOT_KEY = 1010, SLOT_STRUCT = 21312;
    public static final int ATTACH = 620, WRAPPER = 618;
    /** 1483:4 publishes the single op "Go to grave"; the client declares no onOp for it. */
    public static final int GO_TO_GRAVE = 4;
    /** The timer itself: varbit 52412 = varp 10748 bits 21..31 (11 bits, 0..2047), in game ticks. */
    public static final int TIMER_VARBIT = 52412, TIMER_VARP = 10748, TIMER_MAX = 2047;
    static final int SLOT_ENUM = 7716, ATTACH_PARAM = 3505, WRAPPER_PARAM = 3503, NAME_PARAM = 3493;
    static final int TIMER_START_BIT = 21, TIMER_END_BIT = 31;
    static final String SLOT_NAME = "Death Status";
    /** Pin kinds this class owns inside the stream's shared pin file. */
    static final String[] PIN_KINDS = { "iface", "struct", "slotenum", "varbit", "script" };
    private static final String PINS = "/native950/death2-950.properties";
    private static final int COMPONENTS = 11;
    private static Object verified;
    private Native950GraveTimerHud() { }

    /** True when {@code kind} is one of the pin prefixes this class verifies. */
    static boolean ownsPin(String kind) {
        for (String owned : PIN_KINDS) if (owned.equals(kind)) return true;
        return false;
    }

    // ------------------------------------------------------------------ cache identity

    /**
     * Re-hashes every pinned definition and re-derives the slot, the varbit and the component count from
     * the cache, so cache drift refuses the HUD instead of mounting it somewhere else.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("The grave timer HUD requires the paired 950 cache");
        if (verified == Cache.STORE) return;
        Properties pins = new Properties();
        try (InputStream in = Native950GraveTimerHud.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 death2 bindings " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision"))) throw new IllegalStateException("death2 bindings are not revision 950");
        int hudPins = 0;
        for (String key : pins.stringPropertyNames()) {
            int split = key.indexOf('.');
            if (split < 0) continue;
            String kind = key.substring(0, split);
            if (!ownsPin(kind)) continue;
            byte[] raw = file(kind, key.substring(split + 1));
            if (raw == null || !pins.getProperty(key).equals(sha256(raw)))
                throw new IllegalStateException("Changed 950 death2 definition " + key);
            hudPins++;
        }
        if (hudPins != COMPONENTS + 7) throw new IllegalStateException("The 950 grave timer HUD is missing pins: " + hudPins);
        if (Cache.STORE.getIndexes()[3].getLastFileId(INTERFACE) + 1 != COMPONENTS)
            throw new IllegalStateException("950 interface " + INTERFACE + " no longer has " + COMPONENTS + " components");
        RS3ClientScriptMap slots = RS3ClientScriptMap.getMap(SLOT_ENUM);
        Object struct = slots == null ? null : slots.getValue(SLOT_KEY);
        if (!(struct instanceof Integer) || ((Integer) struct).intValue() != SLOT_STRUCT)
            throw new IllegalStateException("950 enum " + SLOT_ENUM + " key " + SLOT_KEY + " no longer resolves to struct " + SLOT_STRUCT);
        RS3GeneralRequirementMap slot = RS3GeneralRequirementMap.getMap(SLOT_STRUCT);
        if (slot == null || !SLOT_NAME.equals(slot.getValue(NAME_PARAM))
                || !hash(slot.getValue(ATTACH_PARAM), ROOT, ATTACH) || !hash(slot.getValue(WRAPPER_PARAM), ROOT, WRAPPER))
            throw new IllegalStateException("950 struct " + SLOT_STRUCT + " is no longer the " + SLOT_NAME + " slot at " + ROOT + ":" + ATTACH);
        VarBitDefinitions timer = VarBitDefinitions.getClientVarpBitDefinitions(TIMER_VARBIT);
        if (timer.baseVar != TIMER_VARP || timer.startBit != TIMER_START_BIT || timer.endBit != TIMER_END_BIT)
            throw new IllegalStateException("950 varbit " + TIMER_VARBIT + " is no longer varp " + TIMER_VARP + " bits "
                    + TIMER_START_BIT + ".." + TIMER_END_BIT);
        verified = Cache.STORE;
    }

    private static boolean hash(Object packed, int interfaceId, int component) {
        return packed instanceof Integer && ((Integer) packed).intValue() == ((interfaceId << 16) | component);
    }

    private static byte[] file(String kind, String id) {
        if ("iface".equals(kind)) {
            int dot = id.indexOf('.');
            if (dot < 0) throw new IllegalStateException("Malformed interface pin " + id);
            return Cache.STORE.getIndexes()[3].getFile(Integer.parseInt(id.substring(0, dot)), Integer.parseInt(id.substring(dot + 1)));
        }
        int value = Integer.parseInt(id);
        if ("struct".equals(kind)) return Cache.STORE.getIndexes()[22].getFile(value / 32, value & 31);
        if ("slotenum".equals(kind)) return Cache.STORE.getIndexes()[17].getFile(value >>> 8, value & 255);
        if ("varbit".equals(kind)) return Cache.STORE.getIndexes()[2].getFile(69, value);
        if ("script".equals(kind)) return Cache.STORE.getIndexes()[12].getFile(value, 0);
        throw new IllegalStateException("Unexpected death2 HUD binding kind " + kind);
    }

    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    // ------------------------------------------------------------------ the HUD itself

    private static boolean usable(Player player) {
        return player != null && player.isNative950() && player.isActive() && !player.hasFinished()
                && player.getRealChannel() != null && player.getRealChannel().isActive();
    }

    /**
     * Mounts the HUD in the Death Status slot and shows {@code ticks} on it. Every failure is swallowed:
     * this runs inside the death path, where a cosmetic HUD must never be able to change what happens to
     * the character's items (its caller turns a thrown exception into "no gravestone could be placed").
     */
    public static void open(Player player, int ticks) {
        if (!usable(player)) return;
        try {
            verifyCacheBindings();
            player.getPackets().sendInterface(true, (ROOT << 16) | ATTACH, INTERFACE);
            player.getPackets().sendHideIComponent(ROOT, WRAPPER, false);
            player.getPackets().sendHideIComponent(ROOT, ATTACH, false);
            update(player, ticks);
        } catch (RuntimeException refused) {
            System.out.println("[Valthyron952] Grave timer HUD not shown: " + refused);
        }
    }

    /**
     * Pushes the remaining ticks. {@code VarsManager.setVarBit} writes them into varp 10748 and sends the
     * whole varp, which is the transmit 1483:0 listens for; the client counts down between updates itself.
     */
    public static void update(Player player, int ticks) {
        if (!usable(player)) return;
        int value = ticks < 0 ? 0 : ticks > TIMER_MAX ? TIMER_MAX : ticks;
        // sendVarBit, not setVarBit: only the sending form pushes the recomputed varp, and the varp
        // transmit is what runs 1483:0's hook. It still sends only when the value actually changes.
        try { player.getVarsManager().sendVarBit(TIMER_VARBIT, value); }
        catch (RuntimeException refused) { System.out.println("[Valthyron952] Grave timer not sent: " + refused); }
    }

    /** Clears the timer and unmounts the HUD: called for every way a grave can end. */
    public static void close(Player player) {
        if (player == null) return;
        try {
            if (player.isNative950() && player.getVarsManager() != null) player.getVarsManager().sendVarBit(TIMER_VARBIT, 0);
            if (!usable(player)) return;
            player.getPackets().closeInterface(ROOT, ATTACH);
            player.getPackets().sendHideIComponent(ROOT, WRAPPER, true);
        } catch (RuntimeException refused) {
            System.out.println("[Valthyron952] Grave timer HUD not closed: " + refused);
        }
    }

    /** The timer value this player's client currently holds (the acceptance reads it back). */
    public static int shown(Player player) {
        return player == null || player.getVarsManager() == null ? 0 : player.getVarsManager().getBitValue(TIMER_VARBIT);
    }

    // ------------------------------------------------------------------ routing

    /** True for the HUD's own "Go to grave" button, whatever state the grave is in. */
    public static boolean handles(InterfaceAction action) {
        return action != null && action.interfaceId() == INTERFACE && action.componentId() == GO_TO_GRAVE
                && action.option() == 1 && action.slot() == -1 && action.itemId() == -1;
    }

    /**
     * "Go to grave": the cache publishes the op but this tree has no verified world-map marker or
     * waypoint packet, so the answer is the verified chatbox - where the grave is and how long it has.
     */
    public static boolean handle(Player player, InterfaceAction action) {
        if (!handles(action)) return false;
        if (!usable(player)) return true;
        int ticks = Native950Gravestones.ticksLeft(player);
        if (ticks <= 0) { player.sendMessage("You have no gravestone standing."); return true; }
        com.rs.game.npc.NPC marker = Native950Gravestones.marker(player);
        int seconds = ticks * 3 / 5;
        player.sendMessage("Your gravestone stands at " + (marker == null ? "the place you fell" : marker.getX() + ", " + marker.getY())
                + " and has " + (seconds / 60) + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60) + " left.");
        return true;
    }
}
