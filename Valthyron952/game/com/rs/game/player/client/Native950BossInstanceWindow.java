package com.rs.game.player.client;

import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.nio.ByteBuffer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * DIALOGUE-UI: a boss's "Private encounter" on the retail instance window, interface 1591 ("Instance system"), instead of
 * a chatbox Solo/Group menu or a silent default instance. Evidence: wiki Instance, "Creating an instance with the King
 * Black Dragon" (Instance creation interface.png: Max players, Min combat, Spawn speed and Protection rows, the boss's
 * name and picture, Practice mode, Start / Join / Rejoin); the 950 cache: frame 8420 "Instance system" for slot 1007,
 * scripts 11053-11059 and 71 instance structs (param 3815 name; 3387 max players, default 100; 3814 a fixed player
 * count; 3042 spawn speed adjustable; 4090 min combat adjustable, default 1; 3345 the hard-mode struct; 4826 a hard-mode
 * struct; 7426 / 7433 hide the hard-mode / practice rows; 8574 the practice label, "Practice mode" or "Story mode").
 *
 * <p><b>Client contract.</b> No 1591 button has a client op script: every click reaches the server, which owns varp 5144
 * (the struct) and varps 5142/5143 (varbits 27138 max players, 27139 min combat, 27140 spawn speed 0-2, 27141 hard mode,
 * 27142 practice, 27143 protection: 0 FFA, 1-9999 a PIN, 10000 Friends only, 15000 Friends Chat only). Their transmit
 * scripts draw the window: 11053 (on 5144) names the boss, locks the max-players and protection rows for a fixed count
 * and the spawn-speed row unless it is adjustable, shows the hard-mode row and box (greying the practice box while hard
 * mode is ticked), hides or labels the practice row, and ALSO writes 27138-27140 and 27143 locally from the remembered
 * preferences in varps 5140/5141 (27145 max players, 27146 min combat, 27147 spawn speed, 27150 protection) - or, with
 * none, the struct's maximum and the player's own combat level (opcode 00d9, the varp 1000 level). {@link #restore} is
 * that script server-side, so both copies agree; a re-send one tick after any struct change covers the server's own
 * limits (the boss's player cap). 11055-11058 print the rows and 11059 draws the practice box. Varp 5144 is re-sent on
 * every open: the client marks a varp changed on every write, so the transmit scripts run for a freshly mounted window.
 *
 * <p>Buttons: -/+ (20/21, 24/25, 28/29, 32/33) step a row; "Select" (68, 77, 96) asks for the number in the chatbox
 * (88 steps the spawn speed); the boxes 4 and 109 toggle hard mode (switching to the paired struct) and practice; Start
 * (56) remembers the choices (the preferences live in the boss save, {@code sys:boss-instances}) and hands the settings
 * to the boss; Join (104) asks whose instance; Rejoin (118) re-enters the last one. Every click re-checks that the window
 * is still mounted on the same channel and that the player has not moved; a choice closes the window before it runs.
 */
final class Native950BossInstanceWindow {
    static final int FACE = 1591, WIDTH = 506, HEIGHT = 330;
    static final int INFO = 1, HARD_BOX = 4, MAX_LESS = 20, MAX_MORE = 21, COMBAT_LESS = 24, COMBAT_MORE = 25,
            SPEED_LESS = 28, SPEED_MORE = 29, GUARD_LESS = 32, GUARD_MORE = 33, DETAILS = 39, CLOSE = 51, START = 56,
            MAX_SELECT = 68, COMBAT_SELECT = 77, SPEED_SELECT = 88, GUARD_SELECT = 96, JOIN = 104, PRACTICE_BOX = 109, REJOIN = 118;
    static final int[] BUTTONS = {INFO, HARD_BOX, MAX_LESS, MAX_MORE, COMBAT_LESS, COMBAT_MORE, SPEED_LESS, SPEED_MORE, GUARD_LESS,
            GUARD_MORE, DETAILS, CLOSE, START, MAX_SELECT, COMBAT_SELECT, SPEED_SELECT, GUARD_SELECT, JOIN, PRACTICE_BOX, REJOIN};
    /** Varps: 5140/5141 the remembered preferences, 5142/5143 this window's settings, 5144 the instance struct. */
    static final int PREFERENCES = 5140, PREFERRED_PROTECTION = 5141, SETTINGS = 5142, PROTECTION = 5143, STRUCT = 5144;
    /** Varbit 27143 (script 11058): 0 FFA, 1-9999 a PIN, 10000 Friends only, 15000 Friends Chat only. */
    static final int FFA = 0, PIN_MAX = 9999, FRIENDS = 10000, FRIENDS_CHAT = 15000;
    static final int[] PROTECTIONS = {FFA, -1, FRIENDS, FRIENDS_CHAT};
    /** Instance struct params (their param-type defaults: 3387 -> 100, 4090 -> 1, 3345 -> -1, the rest 0). */
    static final int NAME = 3815, MAX_PLAYERS = 3387, FIXED_PLAYERS = 3814, SPEED_ADJUSTABLE = 3042, COMBAT_ADJUSTABLE = 4090,
            HARD_STRUCT = 4826, HARD_PAIR = 3345, HARD_ROW_HIDDEN = 7426, PRACTICE_ROW_HIDDEN = 7433;
    static final String PINS = "/native950/boss-instance-ui-950.properties";
    /** Script 11057's spawn speed names. */
    static final String[] SPEEDS = {"Standard", "Fast", "Fastest"};
    /** Boss save row of the instance system ({@code sys:boss-instances}) holding varps 5140 and 5141. */
    static final int PREFERENCE_SLOT = 0;
    static final long PROMPT_TICKS = 200L;
    static final String NO_REJOIN = "You have no live private instance of this boss to rejoin.";
    private static final Object KEY = new Object(), BUSY = new Object(), WORKING = new Object(), PROMPT = new Object();

    private Native950BossInstanceWindow() { }

    /** The client's copy of varps 5142/5143 for this login (a relog starts the client from zero). */
    static final class Working {
        final Channel channel; int max, combat, speed, protection; boolean hard, practice;
        Working(Channel channel) { this.channel = channel; }
        int settings() { return (max & 511) | (combat & 255) << 9 | (speed & 3) << 17 | (hard ? 1 << 19 : 0) | (practice ? 1 << 20 : 0); }
    }

    static final class View {
        final Native950BossInstanceSpec spec, hardSpec; final String joinKey; final int normalStruct, hardStruct;
        final Consumer<Native950BossInstances.Settings> starter; final BooleanSupplier ready;
        final WorldTile origin; final Channel channel; final Object controller; final Thread owner;
        Native950InventionScreens.Central central; int settle = 2;
        View(Player p, Native950BossInstanceSpec spec, Native950BossInstanceSpec hardSpec, String joinKey, int normalStruct, int hardStruct,
             Consumer<Native950BossInstances.Settings> starter, BooleanSupplier ready) {
            this.spec = spec; this.hardSpec = hardSpec; this.joinKey = joinKey; this.normalStruct = normalStruct; this.hardStruct = hardStruct;
            this.starter = starter; this.ready = ready;
            origin = new WorldTile(p); channel = p.getRealChannel(); controller = p.getControlerManager().getControler(); owner = Thread.currentThread();
        }
        int struct(Working w) { return w.hard && hardStruct >= 0 ? hardStruct : normalStruct; }
        /** The spec a Start with hard mode ticked uses. */
        Native950BossInstanceSpec spec(boolean hard) { return hard && hardSpec != null ? hardSpec : spec; }
    }

    /** A pending chatbox number for a "Select" button or for a PIN-protected join. */
    static final class Prompt {
        final int kind; final View view; final String key, owner; final Channel channel; final long opened;
        Prompt(Player p, int kind, View view, String key, String owner) {
            this.kind = kind; this.view = view; this.key = key; this.owner = owner; channel = p.getRealChannel(); opened = Native950BossClock.now();
        }
    }
    static final int ASK_MAX = 1, ASK_COMBAT = 2, ASK_PIN = 3, ASK_JOIN_PIN = 4;

    // ------------------------------------------------------------------ cache reads

    static int param(int struct, int param) {
        Object v = struct < 0 ? null : RS3GeneralRequirementMap.getMap(struct).getValue(param);
        if (v instanceof Integer) return (Integer) v;
        return param == MAX_PLAYERS ? 100 : param == COMBAT_ADJUSTABLE ? 1 : param == HARD_PAIR ? -1 : 0;
    }
    /** The boss name of an instance struct (param 3815), or null when {@code struct} is not one. */
    static String name(int struct) {
        Object v = struct < 0 ? null : RS3GeneralRequirementMap.getMap(struct).getValue(NAME);
        return v instanceof String ? (String) v : null;
    }
    static boolean hardRow(int struct) { return (param(struct, HARD_PAIR) != -1 || param(struct, HARD_STRUCT) == 1) && param(struct, HARD_ROW_HIDDEN) == 0; }
    static boolean practiceRow(int struct) { return param(struct, PRACTICE_ROW_HIDDEN) != 1; }
    static boolean speedAdjustable(View v, int struct) { return param(struct, SPEED_ADJUSTABLE) == 1 && v.spec(struct == v.hardStruct).spawnSpeeds(); }
    static boolean combatAdjustable(int struct) { return param(struct, COMBAT_ADJUSTABLE) == 1; }
    /** The players the window may offer: the struct's count (or its fixed count), never above the boss's own cap. */
    static int cap(View v, int struct) {
        int fixed = param(struct, FIXED_PLAYERS), max = fixed > 0 ? fixed : param(struct, MAX_PLAYERS);
        return Math.max(1, Math.min(max, v.spec(struct == v.hardStruct).maxPlayers()));
    }
    /** The displayed combat level (varp 1000; the client's opcode 00d9). */
    static int combat(Player p) { return Math.max(1, p.getSkills().getCombatLevelWithSummoning()); }

    static void verify() { Native950QuestPinFile.verify(PINS); }

    // ------------------------------------------------------------------ state

    static View view(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY); return v instanceof View ? (View) v : null; }
    static boolean isOpen(Player p) { View v = view(p); return v != null && owns(p, v); }
    static boolean owns(Player p, View v) { return v.central != null && v.central == Native950InventionScreens.central(p) && Native950InventionScreens.isOpen(p, FACE); }
    static boolean current(Player p, View v) {
        return view(p) == v && owns(p, v) && v.owner == Thread.currentThread() && v.channel == p.getRealChannel() && p.matches(v.origin)
                && v.controller == p.getControlerManager().getControler() && Native950InventionScreens.live(p) && !p.isLocked()
                && Native950Instances.of(p) == null && (v.ready == null || v.ready.getAsBoolean());
    }

    static Working working(Player p) {
        Object o = p.getTemporaryAttributtes().get(WORKING); Channel c = p.getRealChannel();
        if (o instanceof Working && ((Working) o).channel == c) return (Working) o;
        Working w = new Working(c); p.getTemporaryAttributtes().put(WORKING, w); return w;
    }

    /** Varps 5140 and 5141 as saved with the boss state (zero when nothing is remembered). */
    static int[] preferences(Player p) {
        byte[] row = Native950BossState.get(p, Native950BSysBossInstances.KEY, PREFERENCE_SLOT);
        if (row == null || row.length != 8) return new int[2];
        ByteBuffer in = ByteBuffer.wrap(row); return new int[] {in.getInt(), in.getInt()};
    }
    static boolean savePreferences(Player p, int preferences, int protection) {
        return Native950BossState.set(p, Native950BSysBossInstances.KEY, PREFERENCE_SLOT, ByteBuffer.allocate(8).putInt(preferences).putInt(protection).array());
    }

    // ------------------------------------------------------------------ open / render

    /**
     * Opens the window for {@code spec} (its instance struct; {@code hardSpec}, when not null, is the spec a hard-mode
     * Start uses); Start hands the settings to {@code starter}, which re-checks the boss's own entry rules. {@code joinKey}
     * names the sessions Join and Rejoin look for (null: the spec's key); {@code ready} (may be null) must keep holding
     * while the window is up. False when it cannot be shown - no instance struct, no live client, or another feature holds
     * the central slot - and the caller keeps its old route.
     */
    static boolean open(Player p, Native950BossInstanceSpec spec, Native950BossInstanceSpec hardSpec, String joinKey, BooleanSupplier ready,
                        Consumer<Native950BossInstances.Settings> starter) {
        if (p == null || spec == null || starter == null || !p.isNative950() || !Native950InventionScreens.live(p) || p.getTemporaryAttributtes().containsKey(BUSY)) return false;
        int normal = spec.instanceStruct();
        if (name(normal) == null || !Native950InventionScreens.centralFree(p) || Native950Instances.of(p) != null || ready != null && !ready.getAsBoolean()) return false;
        int hard = spec.instanceStructHard() >= 0 ? spec.instanceStructHard() : param(normal, HARD_PAIR);
        if (name(hard) == null || !hardRow(normal) || !(hardSpec != null ? hardSpec.hardModeAllowed() : spec.hardModeAllowed())) hard = -1;
        verify();
        cancelPrompt(p);
        Native950InventionScreens.openCentral(p, FACE, WIDTH, HEIGHT);
        View v = new View(p, spec, hardSpec, joinKey == null ? spec.key() : joinKey, normal, hard, starter, ready);
        v.central = Native950InventionScreens.central(p);
        p.getTemporaryAttributtes().put(KEY, v);
        for (int button : BUTTONS) send(p, Native950Packets.interfaceEvents(FACE, button, -1, -1, 2));
        Working w = working(p);
        w.hard = false; w.practice = false;
        restore(p, v, w);
        render(p, v, w, true);
        return true;
    }

    /** {@link #open} for a boss whose Join/Rejoin use the spec's own sessions and whose hard mode (if any) is the same spec. */
    static boolean open(Player p, Native950BossInstanceSpec spec, BooleanSupplier ready, Consumer<Native950BossInstances.Settings> starter) {
        return open(p, spec, null, null, ready, starter);
    }

    /**
     * Ticks the hard-mode and/or practice box of the window just opened (an entrance that named the mode, e.g. a
     * "Practice encounter" option), exactly as clicking them would; a box the window does not offer stays clear.
     */
    static void preset(Player p, boolean hard, boolean practice) {
        View v = view(p);
        if (v == null || !current(p, v)) return;
        Working w = working(p);
        if (hard && v.hardStruct >= 0 && !w.hard) { w.hard = true; restore(p, v, w); render(p, v, w, true); }
        if (practice && !w.hard && practiceRow(v.struct(w)) && v.spec(false).practiceAllowed()) { w.practice = true; render(p, v, w, false); }
    }

    /** Script 11053's setvarbits for the window's current struct, then the server's own limits. */
    static void restore(Player p, View v, Working w) {
        int struct = v.struct(w), fixed = param(struct, FIXED_PLAYERS), max = param(struct, MAX_PLAYERS);
        int[] saved = preferences(p);
        int preferredMax = saved[0] & 511, preferredCombat = saved[0] >>> 9 & 255, preferredSpeed = saved[0] >>> 17 & 3;
        if (fixed > 0) w.max = fixed;
        else if (preferredMax != 0) w.max = Math.min(preferredMax, max);
        else if (w.max == 0) w.max = max;
        if (combatAdjustable(struct)) {
            if (preferredCombat != 0) w.combat = Math.min(preferredCombat, combat(p));
            else if (w.combat == 0) w.combat = combat(p);
        } else w.combat = 0;
        if (param(struct, SPEED_ADJUSTABLE) == 1 && preferredSpeed != 0) w.speed = preferredSpeed;
        w.protection = saved[1] & 16383;
        if (w.hard) w.practice = false;
        clamp(p, v, w);
    }

    /** The server's limits on top of the client's: the boss's player cap, the owner's level, a supported speed. */
    static void clamp(Player p, View v, Working w) {
        int struct = v.struct(w);
        w.max = Math.max(1, Math.min(w.max, cap(v, struct)));
        if (combatAdjustable(struct)) w.combat = Math.max(1, Math.min(w.combat, combat(p)));
        if (w.speed > 2 || param(struct, SPEED_ADJUSTABLE) == 1 && !speedAdjustable(v, struct)) w.speed = 0; // shown as Start will use it
        if (w.protection > PIN_MAX && w.protection != FRIENDS && w.protection != FRIENDS_CHAT) w.protection = FFA;
    }

    /** Publishes the preferences and settings, then (on open or a struct change) the struct that runs 11053. */
    static void render(Player p, View v, Working w, boolean struct) {
        int[] saved = preferences(p);
        send(p, Native950Packets.varp(PREFERENCES, saved[0]));
        send(p, Native950Packets.varp(PREFERRED_PROTECTION, saved[1]));
        send(p, Native950Packets.varp(SETTINGS, w.settings()));
        send(p, Native950Packets.varp(PROTECTION, w.protection & 16383));
        if (struct) { send(p, Native950Packets.varp(STRUCT, v.struct(w))); v.settle = 2; }
    }

    // ------------------------------------------------------------------ buttons

    static boolean handle(Player p, Native950Actions.InterfaceAction a) { return click(p, a.interfaceId(), a.componentId(), a.option(), a.slot(), a.itemId()); }

    /** The decoded click (also the headless acceptances' seam). */
    static boolean click(Player p, int face, int component, int option, int slot, int item) {
        View v = view(p);
        if (v == null || face != FACE) return false;
        if (!owns(p, v)) { close(p); return false; }
        if (!current(p, v)) { close(p); return true; }
        if (option != 1 || slot != -1 || item != -1 || p.getTemporaryAttributtes().containsKey(BUSY)) return true;
        Working w = working(p);
        int struct = v.struct(w);
        switch (component) {
            case CLOSE: close(p); return true;
            case MAX_LESS: case MAX_MORE:
                if (param(struct, FIXED_PLAYERS) > 0) return true;
                w.max += component == MAX_MORE ? 1 : -1; break;
            case COMBAT_LESS: case COMBAT_MORE:
                if (!combatAdjustable(struct)) return true;
                w.combat += component == COMBAT_MORE ? 1 : -1; break;
            case SPEED_LESS: case SPEED_MORE: case SPEED_SELECT:
                if (!speedAdjustable(v, struct)) { if (param(struct, SPEED_ADJUSTABLE) == 1) p.sendMessage("This boss always respawns at the Standard speed."); return true; }
                w.speed = (w.speed + (component == SPEED_LESS ? 2 : 1)) % 3; break;
            case GUARD_LESS: case GUARD_MORE:
                if (param(struct, FIXED_PLAYERS) > 0) return true;
                return protection(p, v, w, component == GUARD_MORE ? 1 : -1);
            case MAX_SELECT:
                if (param(struct, FIXED_PLAYERS) > 0) return true;
                ask(p, new Prompt(p, ASK_MAX, v, null, null), "Enter the maximum number of players (1-" + cap(v, struct) + "):"); return true;
            case COMBAT_SELECT:
                if (!combatAdjustable(struct)) return true;
                ask(p, new Prompt(p, ASK_COMBAT, v, null, null), "Enter the minimum combat level (1-" + combat(p) + "):"); return true;
            case GUARD_SELECT:
                if (param(struct, FIXED_PLAYERS) > 0) return true;
                ask(p, new Prompt(p, ASK_PIN, v, null, null), "Enter a PIN for your instance (1-" + PIN_MAX + "):"); return true;
            case HARD_BOX:
                if (v.hardStruct < 0) return true;
                w.hard = !w.hard; restore(p, v, w); render(p, v, w, true); return true;
            case PRACTICE_BOX:
                if (!practiceRow(struct) || w.hard) return true;
                if (!v.spec(false).practiceAllowed()) { p.sendMessage("Practice mode is not available for this boss."); return true; }
                w.practice = !w.practice; break;
            case START: return start(p, v, w);
            case JOIN: case REJOIN: return join(p, v, component == REJOIN);
            default: return true; // Info / Details (the Adventures beast entry) are not bound
        }
        clamp(p, v, w);
        render(p, v, w, false);
        return true;
    }

    /** -/+ on Protection: FFA, a PIN (the remembered one, else the PIN prompt), Friends only, Friends Chat only. */
    static boolean protection(Player p, View v, Working w, int step) {
        int at = w.protection == FFA ? 0 : w.protection == FRIENDS ? 2 : w.protection == FRIENDS_CHAT ? 3 : 1;
        int next = (at + step + PROTECTIONS.length) % PROTECTIONS.length;
        if (next == 1) {
            int remembered = preferences(p)[1] & 16383;
            if (remembered < 1 || remembered > PIN_MAX) { ask(p, new Prompt(p, ASK_PIN, v, null, null), "Enter a PIN for your instance (1-" + PIN_MAX + "):"); return true; }
            w.protection = remembered;
        } else w.protection = PROTECTIONS[next];
        clamp(p, v, w);
        render(p, v, w, false);
        return true;
    }

    static boolean start(Player p, View v, Working w) {
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!p.getControlerManager().processButtonClick(FACE, START, -1, -1, PacketRepository.ACTION_BUTTON1_PACKET) || !current(p, v)) return true;
            clamp(p, v, w);
            int struct = v.struct(w);
            Native950BossInstances.Settings s = new Native950BossInstances.Settings();
            s.hardMode = w.hard && v.hardStruct >= 0;
            s.practice = !s.hardMode && w.practice && practiceRow(struct);
            s.maxPlayers = w.max;
            s.minCombat = combatAdjustable(struct) ? w.combat : 0;
            s.spawnSpeed = speedAdjustable(v, struct) ? w.speed : 0;
            if (cap(v, struct) <= 1 || w.protection == FFA) s.protection = Native950BossInstances.Protection.FFA;
            else if (w.protection == FRIENDS) s.protection = Native950BossInstances.Protection.FRIENDS;
            else if (w.protection == FRIENDS_CHAT) s.protection = Native950BossInstances.Protection.FRIENDS_CHAT;
            else { s.protection = Native950BossInstances.Protection.PIN; s.pin = w.protection; }
            remember(p, v, w, struct);
            close(p);
            try { v.starter.accept(s); }
            catch (IllegalArgumentException | IllegalStateException refused) { p.sendMessage(refused.getMessage()); } // the backend's settings checks
            return true;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY);
        }
    }

    /** The preferences 11053 restores next time: only what this boss let the player choose. */
    static void remember(Player p, View v, Working w, int struct) {
        int[] saved = preferences(p);
        int prefs = saved[0], protection = saved[1];
        if (param(struct, FIXED_PLAYERS) <= 0) prefs = prefs & ~511 | w.max & 511;
        if (combatAdjustable(struct)) prefs = prefs & ~(255 << 9) | (w.combat & 255) << 9;
        if (speedAdjustable(v, struct)) prefs = prefs & ~(3 << 17) | (w.speed & 3) << 17;
        if (cap(v, struct) > 1 && param(struct, FIXED_PLAYERS) <= 0) protection = protection & ~16383 | w.protection & 16383;
        if (prefs != saved[0] || protection != saved[1]) savePreferences(p, prefs, protection);
    }

    static boolean join(Player p, View v, boolean rejoin) {
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!p.getControlerManager().processButtonClick(FACE, rejoin ? REJOIN : JOIN, -1, -1, PacketRepository.ACTION_BUTTON1_PACKET) || !current(p, v)) return true;
            close(p);
            if (!rejoin) Native950BossInstanceUi.joinPrompt(p, v.joinKey);
            else if (!Native950BossInstances.rejoin(p, v.joinKey)) p.sendMessage(NO_REJOIN);
            return true;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY);
        }
    }

    // ------------------------------------------------------------------ chatbox numbers

    static void ask(Player p, Prompt prompt, String question) {
        cancelPrompt(p);
        Channel c = p.getRealChannel();
        if (c == null || !c.isActive()) return;
        p.getTemporaryAttributtes().put(PROMPT, prompt);
        c.write(Native950Packets.openSub(1477, Native950QuantityInput.FRAME_HOST, Native950QuantityInput.FRAME, true));
        c.write(Native950Packets.openSub(Native950QuantityInput.FRAME, Native950QuantityInput.INPUT_HOST, Native950QuantityInput.INPUT, true));
        c.write(Native950Packets.hideInterface(1477, 748, false));
        c.write(Native950Packets.runClientScript(17396, question));
    }

    /** A PIN-protected instance asks the joiner for its PIN (from the join-by-name prompt). */
    static void askPin(Player p, String key, String owner) { ask(p, new Prompt(p, ASK_JOIN_PIN, null, key, owner), "Enter the PIN for " + owner + "'s instance:"); }

    static Prompt prompt(Player p) { Object o = p == null ? null : p.getTemporaryAttributtes().get(PROMPT); return o instanceof Prompt ? (Prompt) o : null; }

    static boolean cancelPrompt(Player p) {
        Prompt prompt = prompt(p);
        if (prompt == null) return false;
        p.getTemporaryAttributtes().remove(PROMPT);
        Channel c = p.getRealChannel();
        if (c != null && c.isActive() && c == prompt.channel)
            for (Native950Packets.Packet packet : new Native950QuantityInput().cancelPackets()) c.write(packet);
        return true;
    }

    /** The chatbox number (CountDialogueAction); true when one of this window's prompts asked for it. */
    static boolean count(Player p, long value) {
        Prompt prompt = prompt(p);
        if (prompt == null) return false;
        cancelPrompt(p);
        if (prompt.channel != p.getRealChannel() || Native950BossClock.now() - prompt.opened > PROMPT_TICKS) { p.sendMessage("That input expired. Try again."); return true; }
        if (prompt.kind == ASK_JOIN_PIN) { joinWithPin(p, prompt, value); return true; }
        View v = prompt.view;
        if (v == null || !current(p, v)) return true;
        Working w = working(p);
        int struct = v.struct(w);
        if (prompt.kind == ASK_MAX) w.max = (int) Math.max(1, Math.min(value, cap(v, struct)));
        else if (prompt.kind == ASK_COMBAT) w.combat = (int) Math.max(1, Math.min(value, combat(p)));
        else if (value < 1 || value > PIN_MAX) { p.sendMessage("A PIN must be a number from 1 to " + PIN_MAX + "."); return true; }
        else w.protection = (int) value;
        clamp(p, v, w);
        render(p, v, w, false);
        return true;
    }

    static void joinWithPin(Player p, Prompt prompt, long value) {
        Native950BossInstances.Session session = Native950BossInstances.owned(prompt.owner, prompt.key);
        if (session == null) { p.sendMessage("That player has no joinable private instance of this boss."); return; }
        if (value != session.settings().pin) { p.sendMessage("That PIN is incorrect."); return; }
        if (!Native950BossInstances.join(p, prompt.key, prompt.owner, (int) value))
            p.sendMessage("That player has no joinable private instance of this boss.");
    }

    // ------------------------------------------------------------------ lifecycle

    /** Once per tick: retire a stale window; re-send the settings once the client has settled a struct change. */
    static void tick(Player p) {
        View v = view(p);
        if (v == null) return;
        if (!current(p, v)) { close(p); return; }
        if (v.settle > 0 && --v.settle == 0) render(p, v, working(p), false);
    }

    static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        Prompt prompt = prompt(p);
        if (prompt != null && prompt.view == v) cancelPrompt(p);
        if (owns(p, v)) Native950InventionScreens.closeCentral(p, FACE);
    }

    static void send(Player p, Native950Packets.Packet packet) { Native950InventionScreens.send(p, packet); }
}
