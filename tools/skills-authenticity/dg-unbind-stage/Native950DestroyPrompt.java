package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Objects;
import java.util.Properties;

/**
 * The paired 950 confirm-destroy box, cache group 3/1183, attached to the dialogue-box host
 * 1477:751 that {@link Native950Dialogues} already uses for the chatbox family.
 *
 * <p>Why 1183 and not a generic options dialogue: the 950 cache authors this group with three
 * buttons whose text is "All" (file 6, authored hidden), "Yes" (file 7) and "No" (file 8), and
 * whose right-click captions are "Destroy", "Destroy" and "Stop". That is the confirm-destroy
 * screen, it is the same group id the 910 engine addressed, and its button row is the only place
 * in the whole cache where those three captions appear together.
 *
 * <p>What is inferred rather than proven: the roles of its runtime text fields. Files 1, 4 and 5
 * carry no authored text, so their contents come from whoever opens the group. Component 1 is the
 * one large text area (400x50, two lines) and was the 910 engine's message line; components 4 and
 * 5 are a matched pair at the same origin (x=90, y=-6) differing only in width, so they overlap
 * and exactly one of them may carry text: 5 is 164 wide and ends at x=254, one pixel before the
 * "All" button at x=255, while 4 is 229 wide and runs to x=319, just short of "Yes" at x=324. The
 * narrow one is therefore the variant used while All is shown and the wide one the variant used
 * while it is hidden. Files 13, 14 and 16 (a gold text field and two graphics) are left alone
 * because nothing proves what they show.
 *
 * <p>Answering is <b>not</b> an IF_BUTTON. The raw component bytes of 3/1183/6, /7 and /8 all
 * carry native optionMask 1 (the pause bit), zero authored menu ops and a pauseText
 * ("Destroy", "Destroy", "Stop") - byte for byte the same shape as the chatbox continue target
 * 1186:8 / 1184:15 ("Continue") on this very host, and as the Make-X target 1370:30 ("Select").
 * Those are pause buttons: the client submits them as dialogue opcode 101 with slot -1. Writing
 * op1 mask 2 over that authored mask leaves a component with no op text and no pause bit, which
 * the client cannot click at all - the exact failure {@code Native950ProductionInterface}
 * documents for 1370:30. The three buttons are therefore armed with mask 1 and answered only over
 * the dialogue transport; an ordinary interface action naming this group is stale or forged and
 * cancels instead.
 */
public final class Native950DestroyPrompt {

    public static final int ROOT = 1477;
    public static final int HOST = 751; // Struct 21303/3505, Dialogue Box slot 1006.
    public static final int INTERFACE = 1183;
    /** Runtime text fields: the message line and the two width variants of the caption line. */
    public static final int MESSAGE = 1, CAPTION_WIDE = 4, CAPTION_NARROW = 5;
    /** The authored button row, left to right. ALL is authored hidden and revealed per request. */
    public static final int ALL = 6, YES = 7, NO = 8;
    /** The native optionMask those three carry in the cache: bit 0, the pause/continue bit. */
    public static final int PAUSE_EVENTS = 1;
    /** What an unoffered button is given instead, so no stale arming can survive a reopen. */
    public static final int NO_EVENTS = 0;

    private static volatile boolean verified;
    private java.util.function.BooleanSupplier customGuard;
    private Runnable customCommit;
    static Native950DestroyPrompt shared(Player p) {
        return p==null||p.getInterfaceManager()==null?null:p.getInterfaceManager().getNative950DestroyPrompt();
    }

    /** Executes a confirmed destruction; the session owns the container and the republish. */
    public interface Committer { void commit(Native950InventoryDestroy.Plan plan, boolean all); }

    private final Player player;
    private final Channel channel;
    private final Committer committer;
    private final Runnable verifier;
    private Native950InventoryDestroy.Plan pending;
    private int openedAtTile;

    public Native950DestroyPrompt(Player player, Channel channel, Committer committer) {
        this(player, channel, committer, Native950DestroyPrompt::verify);
    }

    Native950DestroyPrompt(Player player, Channel channel, Committer committer, Runnable verifier) {
        this.player = Objects.requireNonNull(player, "player");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.committer = Objects.requireNonNull(committer, "committer");
        this.verifier = Objects.requireNonNull(verifier, "verifier");
        if(player.getInterfaceManager()!=null)player.getInterfaceManager().setNative950DestroyPrompt(this);
    }

    public boolean isOpen() { return pending != null; }
    public Native950InventoryDestroy.Plan plan() { return pending; }

    /** Reuse the original destroy presentation for a saved bind, with a separate guarded commit. */
    void openGuarded(int id, String name, String message, java.util.function.BooleanSupplier guard, Runnable commit) {
        Objects.requireNonNull(guard); Objects.requireNonNull(commit);
        if (!guard.getAsBoolean()) return;
        open(new Native950InventoryDestroy.Plan(-1,id,name,message,1,false,null));
        customGuard=guard; customCommit=commit;
    }

    /** Render the confirmation. A cache mismatch must refuse before anything is written. */
    public void open(Native950InventoryDestroy.Plan plan) {
        Objects.requireNonNull(plan, "plan");
        verifier.run();
        close();
        pending = plan;
        openedAtTile = player.getTileHash();
        channel.write(Native950Packets.openSub(ROOT, HOST, INTERFACE, false));
        // The shared chatbox wrapper is hidden by quantity-input teardown; reacquire it the same
        // way the dialogue bridge does before laying the group out.
        channel.write(Native950Packets.hideInterface(ROOT, 748, false));
        player.getInterfaceManager().registerNativeOpen(INTERFACE, ROOT, HOST);
        channel.write(Native950Packets.interfaceText(INTERFACE, MESSAGE, plan.message));
        // 4 and 5 sit on top of each other; writing both draws the name twice. Exactly one width
        // variant carries it - the narrow one only reaches the All button's left edge.
        int caption = plan.offersAll ? CAPTION_NARROW : CAPTION_WIDE;
        int unused = plan.offersAll ? CAPTION_WIDE : CAPTION_NARROW;
        channel.write(Native950Packets.interfaceText(INTERFACE, caption, plan.name));
        channel.write(Native950Packets.interfaceText(INTERFACE, unused, ""));
        channel.write(Native950Packets.hideInterface(INTERFACE, caption, false));
        channel.write(Native950Packets.hideInterface(INTERFACE, unused, true));
        channel.write(Native950Packets.hideInterface(INTERFACE, ALL, !plan.offersAll));
        channel.write(Native950Packets.hideInterface(INTERFACE, YES, false));
        channel.write(Native950Packets.hideInterface(INTERFACE, NO, false));
        // Mask 1 restores the cache's own pause bit; mask 2 (op1) would leave a component with no
        // op text and no pause bit, which the client cannot click at all. See the class comment.
        channel.write(Native950Packets.interfaceEvents(INTERFACE, ALL, -1, -1,
                plan.offersAll ? PAUSE_EVENTS : NO_EVENTS));
        channel.write(Native950Packets.interfaceEvents(INTERFACE, YES, -1, -1, PAUSE_EVENTS));
        channel.write(Native950Packets.interfaceEvents(INTERFACE, NO, -1, -1, PAUSE_EVENTS));
        // Same order the live-verified Make-X frame uses: arm, then lay out. 1364 does not clear
        // events - 1370:30 keeps mask 1 across exactly this sequence in the running client.
        channel.write(Native950Packets.runClientScript(1364));
        // The chatbox is a confirmation, not a substitute for the message: repeat the warning in
        // chat so the player still reads it if the group renders differently than derived above.
        player.sendMessage(plan.message);
    }

    /**
     * An ordinary interface action never answers this box: its buttons are cache pause targets
     * with no authored op, so an IF_BUTTON naming 1183 is stale or forged. Any interface action
     * cancels instead. Returning false after a cancel lets the original action run, which is what
     * clicking something else while the box is open does.
     */
    public boolean handle(Native950Actions.InterfaceAction action) {
        if (pending == null) return false;
        if (action.interfaceId() != INTERFACE) { close(); return false; }
        close();
        return true;
    }

    /** The armed transport: mask 1 makes 6/7/8 pause buttons, so a click is dialogue opcode 101. */
    public boolean handle(Native950Actions.DialogueClickAction action) {
        if (pending == null) return false;
        if (action.interfaceId() != INTERFACE) { close(); return false; }
        if (action.slot() != -1) { close(); return true; }
        return answer(action.componentId());
    }

    private boolean answer(int component) {
        Native950InventoryDestroy.Plan plan = pending;
        if (component != ALL && component != YES && component != NO) { close(); return true; }
        if (component == ALL && !plan.offersAll) { close(); return true; }
        java.util.function.BooleanSupplier guard=customGuard; Runnable commit=customCommit;
        boolean current=guard==null||guard.getAsBoolean();
        close();
        if (component == NO) return true;
        if (commit!=null) { if(current&&guard.getAsBoolean())commit.run(); }
        else committer.commit(plan, component == ALL);
        return true;
    }

    /** Walking, teleporting, dying or losing the ability to act cancels without destroying. */
    public void tick() {
        if (pending == null) return;
        if (customGuard!=null&&!customGuard.getAsBoolean()) { close();return; }
        if (!player.isActive() || player.hasFinished() || player.isDead() || player.isLocked()
                || player.isNative950ForceMovementActive() || player.getNextWorldTile() != null
                || player.hasWalkSteps() || player.getTileHash() != openedAtTile
                // Another chatbox page taking the dialogue host replaces this group in the
                // client; the pending plan must not outlive the box the player answered on.
                || player.getInterfaceManager() == null
                || player.getInterfaceManager().getInterfaceParentId(INTERFACE) != ((ROOT << 16) | HOST)) close();
    }

    public void close() {
        if (pending == null) return;
        pending = null; customGuard=null; customCommit=null;
        if (player.getInterfaceManager() == null) return;
        if (player.getInterfaceManager().getInterfaceParentId(INTERFACE) != ((ROOT << 16) | HOST)) return;
        player.getInterfaceManager().unregisterNativeOpen(INTERFACE);
        channel.write(Native950Packets.closeSub(ROOT, HOST));
        channel.write(Native950Packets.runClientScript(1364));
    }

    public void verifyBeforeOpen() { if (Cache.STORE != null && Cache.isFlatReadOnly()) verify(); }

    public static synchronized void verify() {
        if (verified) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("The destroy prompt requires the paired 950 cache");
        Properties pins = new Properties();
        try (InputStream in = Native950DestroyPrompt.class.getResourceAsStream("/native950/destroy-option-950.properties")) {
            if (in == null) throw new IllegalStateException("Missing 950 destroy-option cache bindings");
            pins.load(in);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String key : pins.stringPropertyNames()) {
                String[] words = key.split("\\.");
                int index = Integer.parseInt(words[0]), group = Integer.parseInt(words[1]), file = Integer.parseInt(words[2]);
                byte[] data = Cache.STORE.getIndexes()[index].getFile(group, file);
                if (data == null) throw new IllegalStateException("Missing destroy-option cache file " + key);
                StringBuilder hex = new StringBuilder();
                for (byte b : digest.digest(data)) hex.append(String.format("%02x", b & 255));
                NativeCacheVerification.requireBinding("DestroyPrompt", key, pins.getProperty(key), hex.toString());
            }
        } catch (RuntimeException e) { throw e; }
        catch (Exception e) { throw new IllegalStateException("Cannot verify the 950 destroy option", e); }
        verified = true;
    }
}
