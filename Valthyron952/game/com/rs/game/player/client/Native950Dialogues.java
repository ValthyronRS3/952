package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

/**
 * Presents the existing DialogueManager's current page on the paired 947 cache.
 *
 * <p><b>The option page contract (round 7, decoded from the 950 client's own scripts).</b> Server
 * RUNCLIENTSCRIPT 5589 {@code (count, title, label1..label5)} calls 3882 with the five row layers
 * 1188:8/13/18/23/28 (optionMask 1: a click is dialogue opcode 101 naming that layer, slot -1) and
 * the five label texts 1188:6/33/35/37/39 (the text child inside each row). 3882 first un-hides all
 * five rows, then {@code switch (count)} has cases <b>2, 3 and 4 only</b>: each writes that many
 * labels and hides the rows after them (count 2 hides 18/23/28, 3 hides 23/28, 4 hides 28). Every
 * other count, <b>1 included</b>, takes the default branch - the five-row layout - which writes all
 * five label texts (the four the server sends empty) and hides nothing, spacing the rows for the
 * count it was given. So a one-option page draws "1. label" over four blank but clickable rows that
 * report 1188:13/18/23/28, and the client cannot draw a one-row menu at all. Key 1 always answers
 * 1188:8; keys 2-5 answer their row only while it is not hidden (script 5593).
 *
 * <p>So for count 2..5 row k (0-based) reports component {@code 8 + 5k}, exactly the rows
 * {@link #acceptsResponse} accepts, and the server never sends count 1: {@link #options} with one
 * option renders that option as the player's own line with Continue (interface 1191), and the
 * Continue is answered to the dialogue as a click on row 1 (1188:8), so a legacy or native
 * dialogue's state machine sees exactly the click it asked for.
 */
public final class Native950Dialogues {
    private static final int ROOT = 1477;
    private static final int HOST = 751; // Struct 21303/3505, Dialogue Box slot 1006.
    /** The five option row layers, 1188:8/13/18/23/28; row k answers {@code OPTION_ROWS[k]}. */
    public static final int[] OPTION_ROWS = { 8, 13, 18, 23, 28 };
    /** The label text inside each row, in row order (script 3882's fourth to eighth arguments). */
    public static final int[] OPTION_LABELS = { 6, 33, 35, 37, 39 };
    /** Script 3882's own cases; any other count falls into the five-row default. */
    public static final int MIN_DRAWN_OPTIONS = 2, MAX_DRAWN_OPTIONS = 5;
    private static volatile boolean verified;
    private final Player player;
    private final Channel channel;
    private final Runnable cancelQuantity;
    private final Runnable verifier;
    private int renderedInterface = -1;
    private long revision;
    private int optionCount;
    private boolean responsePending;
    /** True while a one-option choice is on screen as the player's line (see {@link #options}). */
    private boolean singleChoice;
    /** The page the last consumed response is routed to the dialogue as (see {@link #routedComponentId}). */
    private int routedInterface = -1, routedComponent = -1;

    public Native950Dialogues(Player player, Channel channel, Runnable cancelQuantity) {
        this(player, channel, cancelQuantity, Native950Dialogues::verify);
    }

    Native950Dialogues(Player player, Channel channel, Runnable cancelQuantity, Runnable verifier) {
        this.player = Objects.requireNonNull(player, "player");
        this.channel = Objects.requireNonNull(channel, "channel");
        this.cancelQuantity = Objects.requireNonNull(cancelQuantity, "cancelQuantity");
        this.verifier = Objects.requireNonNull(verifier, "verifier");
    }

    public static boolean supports(int interfaceId) {
        return interfaceId == 1184 || interfaceId == 1191 || interfaceId == 1188 || interfaceId == 1186;
    }

    public boolean isOpen() { return renderedInterface != -1; }
    public boolean isOpen(int interfaceId) { return isOpen() && renderedInterface == interfaceId; }
    public int interfaceId() { return renderedInterface; }
    /** Changes whenever the shared surface is replaced, including by another UI owner. */
    public long revision() { return revision; }
    public void cancelInput() { cancelQuantity.run(); }

    /** Raw chatbox bridge; options are armed only after options() writes their visible rows. */
    public void open(int interfaceId) {
        if (!supports(interfaceId)) throw new IllegalArgumentException("Unverified 947 dialogue interface " + interfaceId);
        mount(interfaceId);
    }

    /**
     * quests100 protocol pass: the chatbox item box, interface {@value #ITEM_BOX} ("You have just been
     * handed this item!"). Text 1189:3; the object goes onto the 64x64 model 1189:7 through the
     * server-invoked client script 3449 {@code (obj, zoom)} = {@code if_setobject(obj, 0, 1189:7)} then
     * {@code if_setmodelzoom(zoom, 1189:7)}; Continue is the pause component 1189:20 (its onLoad 5584
     * drives the 80x20 button 1189:16), the same shape as the message box 1186:8/4. Not reachable through
     * {@link #open}: the legacy item-dialogue bridge stays refused, only this writer mounts 1189.
     * Evidence and pins: {@link Native950QuestPresentation}, reports/quests100-protocol.md.
     */
    public void item(int itemId, int zoom, boolean continueEnabled, String text) {
        if (itemId < 0 || zoom < 0) throw new IllegalArgumentException("Item box needs an item and a nonnegative zoom");
        Native950QuestPresentation.verifyItemBoxBindings(); // 1189 + script 3449 only, not the jingle/music pins
        Native950Packets.Packet content = Native950Packets.interfaceText(ITEM_BOX, 3, Objects.requireNonNull(text, "text"));
        Native950Packets.Packet model = Native950Packets.runClientScript(Native950QuestPresentation.ITEM_BOX_SCRIPT, itemId, zoom);
        mount(ITEM_BOX);
        channel.write(content);
        channel.write(model);
        setContinue(continueEnabled, 16, 20);
    }

    /** The chatbox item box; see {@link #item}. */
    public static final int ITEM_BOX = 1189;

    private void mount(int interfaceId) {
        verifier.run(); // Cache mismatch must not close an input, change state or write a packet.
        revision++;
        cancelInput();
        channel.write(Native950Packets.openSub(ROOT, HOST, interfaceId, false));
        // Quantity teardown hides this shared wrapper. Script 1364's dialogue
        // branch changes its input property (0x8BE), not its hidden flag.
        // Reacquire visibility after cancellation and before refreshing layout.
        channel.write(Native950Packets.hideInterface(ROOT, 748, false));
        player.getInterfaceManager().registerNativeOpen(interfaceId, ROOT, HOST);
        renderedInterface = interfaceId;
        optionCount = 0;
        singleChoice = false;
        responsePending = interfaceId != 1188;
        refresh();
    }

    public void speech(boolean playerSpeech, int entityId, int animationId, String title,
                       boolean continueEnabled, String... texts) {
        int interfaceId = playerSpeech ? 1191 : 1184;
        if (!playerSpeech && entityId < 0) throw new IllegalArgumentException("NPC id must be nonnegative");
        if (animationId < -1) throw new IllegalArgumentException("Animation id must be -1 or nonnegative");
        Native950Packets.Packet name = Native950Packets.interfaceText(interfaceId, 4, title);
        Native950Packets.Packet text = Native950Packets.interfaceText(interfaceId, 10, join(texts));
        open(interfaceId);
        if (playerSpeech) channel.write(name);
        channel.write(text);
        // Head setters remain isolated from the legacy packet facade. Their
        // paired-cache scripts are verified alongside the presentation below.
        renderHead(playerSpeech, entityId, animationId, interfaceId);
        // The portrait script writes the NPC's own cache name into the title. Write ours after it.
        if (!playerSpeech) channel.write(name);
        setContinue(continueEnabled, 11, 15);
    }

    private void renderHead(boolean playerSpeech, int entityId, int animationId, int interfaceId) {
        int hash = (interfaceId << 16) | 8;
        if (playerSpeech) {
            channel.write(Native950Packets.interfacePlayerHead(interfaceId, 8));
            // 2374 supplies default animation 9806. Always replace it, including -1
            // when the shared dialogue explicitly asks for no animation.
            channel.write(Native950Packets.runClientScript(16429, animationId, hash));
            return;
        }
        channel.write(Native950Packets.runClientScript(2374, hash, entityId));
        // The old expression ids (9843 happy, 9847 normal, and the rest of that block) are
        // dungeon-boss NPC ids in this cache, and those bosses have no chathead. Applying one
        // replaces the speaker: the cook's happy line becomes Lexicus Runewright and a blank head.
        // 2374 already plays the portrait's own talk animation, so the expression is not sent.
    }

    public void options(String title, String... options) {
        Objects.requireNonNull(options, "options");
        if (options.length < 1 || options.length > MAX_DRAWN_OPTIONS)
            throw new IllegalArgumentException("A dialogue requires between one and five options");
        Object[] args = new Object[] {options.length, Objects.requireNonNull(title, "title"), "", "", "", "", ""};
        for (int i = 0; i < options.length; i++) {
            String option = Objects.requireNonNull(options[i], "option " + i);
            if (option.isEmpty()) throw new IllegalArgumentException("A visible option must not be empty");
            args[i + 2] = option;
        }
        if (options.length < MIN_DRAWN_OPTIONS) {
            // Round 7: script 3882 has no one-row layout (see the class comment); the one choice is
            // the player's own line, and its Continue answers row 1.
            singleChoiceLine(options[0]);
            return;
        }
        Native950Packets.Packet render = Native950Packets.runClientScript(5589, args);
        open(1188);
        channel.write(render);
        optionCount = options.length;
        responsePending = true;
    }

    private void singleChoiceLine(String option) {
        String name = player.getDisplayName();
        speech(true, -1, com.rs.game.player.dialogue.Dialogue.NORMAL, name == null ? "" : name, true, option);
        optionCount = 1;
        singleChoice = true;
    }

    /** True while a one-option choice is on screen as the player's line (its Continue is row 1). */
    public boolean singleChoice() { return singleChoice && isOpen(1191); }

    public void message(boolean continueEnabled, String text) {
        Native950Packets.Packet content = Native950Packets.interfaceText(1186, 3, text);
        open(1186);
        channel.write(content);
        setContinue(continueEnabled, 4, 8);
    }

    private void setContinue(boolean enabled, int graphic, int hitTarget) {
        channel.write(Native950Packets.hideInterface(renderedInterface, graphic, !enabled));
        channel.write(Native950Packets.hideInterface(renderedInterface, hitTarget, !enabled));
        responsePending = enabled;
    }

    /** Server-bound opcode 15 must name an actually visible, unconsumed static target. */
    public boolean acceptsResponse(int interfaceId, int componentId, int slot) {
        return refusal(interfaceId, componentId, slot) == null;
    }

    /**
     * Round 7: why this response is refused, or null when it answers the page on screen. The reason
     * is logged for every refused dialogue input, so a live log shows whether a click arrived.
     */
    public String refusal(int interfaceId, int componentId, int slot) {
        if (!isOpen()) return "no dialogue page is on screen";
        if (!isOpen(interfaceId)) return "the page on screen is " + renderedInterface + ", not " + interfaceId;
        if (!responsePending) return "this page was already answered";
        if (slot != -1) return "slot " + slot + " is not the static -1 a dialogue row sends";
        if (interfaceId == 1188) {
            int row = optionRow(componentId);
            if (row < 0) return "1188:" + componentId + " is not an option row (8/13/18/23/28)";
            if (row >= optionCount) return "option row " + (row + 1) + " is not shown (this page has " + optionCount + " options)";
            return null;
        }
        int target = interfaceId == 1186 ? 8 : interfaceId == ITEM_BOX ? 20 : 15;
        return componentId == target ? null : interfaceId + ":" + componentId + " is not this page's Continue (" + interfaceId + ":" + target + ")";
    }

    /** What an accepted response means, for the input log: "option 2 of 3", "Continue", ... */
    public String describe(int interfaceId, int componentId) {
        if (interfaceId == 1188) return "option " + (optionRow(componentId) + 1) + " of " + optionCount;
        if (singleChoice && interfaceId == 1191) return "Continue on the one-choice line = option 1 of 1";
        return "Continue";
    }

    /** Row index of an option layer (8 + 5k), or -1. */
    public static int optionRow(int componentId) {
        if (componentId < OPTION_ROWS[0] || (componentId - OPTION_ROWS[0]) % 5 != 0) return -1;
        int row = (componentId - OPTION_ROWS[0]) / 5;
        return row < OPTION_ROWS.length ? row : -1;
    }

    public boolean consumeResponse(int interfaceId, int componentId, int slot) {
        if (!acceptsResponse(interfaceId, componentId, slot)) return false;
        responsePending = false; // Retire this page before entering arbitrary Dialogue.run code.
        // A one-option choice was drawn as the player's line: its Continue is the click on row 1.
        boolean choice = singleChoice && interfaceId == 1191;
        routedInterface = choice ? 1188 : interfaceId;
        routedComponent = choice ? OPTION_ROWS[0] : componentId;
        return true;
    }

    /** The page the last consumed response is answered to the dialogue as (1188:8 for a one-choice line). */
    public int routedInterfaceId() { return routedInterface; }
    public int routedComponentId() { return routedComponent; }

    public void close() {
        revision++;
        int previous = renderedInterface;
        renderedInterface = -1;
        optionCount = 0;
        singleChoice = false;
        responsePending = false;
        if (previous == -1) return;
        player.getInterfaceManager().unregisterNativeOpen(previous);
        // The explicit native close is independent of the legacy closeInterfaceLocked flag.
        channel.write(Native950Packets.closeSub(ROOT, HOST));
        refresh();
    }

    private void refresh() { channel.write(Native950Packets.runClientScript(1364)); }

    private static String join(String[] texts) {
        Objects.requireNonNull(texts, "texts");
        StringBuilder out = new StringBuilder();
        for (String text : texts) {
            if (out.length() != 0) out.append(' ');
            out.append(Objects.requireNonNull(text, "text"));
        }
        return out.toString();
    }

    public static synchronized void verify() {
        if (verified) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Dialogues require the paired flat cache");
        pin(22, 665, 23, "4fdadb153a12b370035505ea798bf4716b9a5a6a0d9001c7456c2971df033be5");
        pin(3, ROOT, 748, "0e94e506e5f4dd60c2e118afa49553b46bbbb07ee7fb8a5c38b891ac2ad55774");
        pin(3, ROOT, HOST, "1bd34965bb816c6aaf01d58d980ecc90b70a1757a6d7dbe3c1e63cd955779c31");
        pinInterface(1184, 16, "c4667e3879888ca48d4e439a53ce215dcf0afcf3c6cb4dce147de391e54b8a11");
        pinInterface(1191, 16, "fe68ec70c122b3a011cc38d482c61ef764090b56189cf8de891ed1765b4670d0");
        pinInterface(1188, 41, "da7ff93f528b98a35ccd11ef7d1496f5795c45e63d585f8ca6d17f3823708ea1");
        pinInterface(1186, 9, "3832cc587e75ae99aba21e8cb3af753af01a930df9aa82641cf75a46f3b8d261");
        pin(12, 1364, 0, "16d4b49e4b4a1b845b2999bbf8ba92d2356ec342a7cc7505c920925af71dccfb");
        pin(12, 14163, 0, "9fd03df12ddfd6d63a5b0cecbdf298121e716437e285b994db63dec4787d8422");
        pin(12, 5589, 0, "80a1d5c25dcb40dd79145e063c23ad5050caa69863af7fb36f056b344100436f");
        pin(12, 3882, 0, "9689fde71a7483a0a549e5fb2b37a369d37c5b2d8a7a9f0d2a20cd091a76fdc4");
        pin(12, 5592, 0, "582d0d823da06ff6c6f4dd1a4d30ca4410db8966ed524fe7394138fd3bade03e");
        pin(12, 5593, 0, "73e6d9e51e0b17f1b4c876cc8c31a887378ed2b57d2209d56f5a70100b41bd87");
        pin(12, 7800, 0, "6c63ec9695fe706f0ca28fc8dc1a8bc97ebf47b8dccab182d30f915d18f4689f");
        pin(12, 5584, 0, "f433fb95a6536135ed28af0df24aa95d0f6aea148c4d4d84b7c4ccf6516faf56");
        pin(12, 5585, 0, "8448a1e58fcbea04b288c71e0af2c508fab54b6ba1cca302cfc11836e9e17275");
        pin(12, 2374, 0, "facfe3d301e90a505cd8dd43fc08ca4e22e5877a61158be4e750c64ca7307af4");
        pin(12, 16429, 0, "8eaa6f73a7142d657745079cddbcad3a6c2265f2d65cf0dd45f6a21b12ca7cb6");
        verified = true;
    }

    private static void pinInterface(int interfaceId, int count, String expected) {
        MessageDigest digest = digest();
        for (int file = 0; file < count; file++) digest.update(file(3, interfaceId, file));
        requireDigest(digest, expected, "interface " + interfaceId);
    }

    private static void pin(int index, int group, int file, String expected) {
        MessageDigest digest = digest();
        digest.update(file(index, group, file));
        requireDigest(digest, expected, index + "/" + group + "/" + file);
    }

    private static byte[] file(int index, int group, int file) {
        byte[] data = Cache.STORE.getIndexes()[index].getFile(group, file);
        if (data == null) throw new IllegalStateException("Missing dialogue cache file " + index + "/" + group + "/" + file);
        return data;
    }

    private static MessageDigest digest() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    private static void requireDigest(MessageDigest digest, String expected, String binding) {
        StringBuilder actual = new StringBuilder();
        for (byte value : digest.digest()) actual.append(String.format("%02x", value & 255));
        // Routed through the shared gate so a stale 947-era pin can be downgraded to a
        // report during the 950 port instead of blocking login entirely.
        NativeCacheVerification.requireBinding("Dialogues", binding, expected, actual.toString());
    }
}
