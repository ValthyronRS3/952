package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/**
 * BOSSAV av-telos (shared foundation, replaces the C0 no-op skeleton; DECISIONS #5): the retail 950 boss HUD.
 *
 * <h2>What the client has</h2>
 * <ul>
 *   <li><b>The boss health bar slot.</b> Enum 7716 key {@value #BAR_KEY} -&gt; struct {@value #BAR_SLOT_STRUCT}, param 3493
 *       "Boss Health &amp; Activity Progress Bar", wrapper (3503) 1477:{@value #BAR_WRAPPER}, attach (3505)
 *       1477:{@value #BAR_ATTACH}; the wrapper declares the key itself ({@code onLoad [8409, 1051]}).</li>
 *   <li><b>The bar, interface {@value #BAR_INTERFACE}.</b> Its roots run 17543 (bar, via the 1171 template map 18321) and
 *       17548. Everything is keyed by <b>player varp {@value #VARP_STRUCT}</b> = a "boss bar" struct: 17548 returns while it is
 *       -1; 18324 switches on it to show the phase element (17549: onVarpTransmit(17552) on varp {@value #VARP_PHASE},
 *       "Phase: " + (value + 1)) and the mode element (17550: onVarpTransmit(17553) on varp {@value #VARP_MODE}; e.g.
 *       "Enrage: n%" for Araxxor 32142/32143, Raksha, Zamorak; Normal/Hard/Challenge for the default case), the counter
 *       (17555/17557 on varps {@value #VARP_COUNTER_A}/{@value #VARP_COUNTER_B}, e.g. Araxxor "Burn:"/"Acidity level:") and
 *       the phase markers (8859 = 1 -&gt; 18326 with thresholds 8853..8857).</li>
 *   <li><b>The health.</b> 17544 registers onVarpTransmit(17545) on varps 10937..10943: 17545 draws
 *       {@code varbit 53292 * 100 / varbit 53294} (current / maximum life points; 25-bit slices of varps 10937/10938), a
 *       second bar 53295/53296 (colour param 8862) and a third 53297/53298. 1181:47's timer (17547) prints the numbers.</li>
 *   <li><b>The boss structs.</b> Param 8849 names the boss, 8850 its base life points, 8853..8857 the phase marks, 8865 the
 *       HUD interface the server opens for it (1181, or a boss HUD such as Telos 1770), 8866 its Beasts struct. The client
 *       never reads 8850/8865/8866 - they are server configuration, which this class applies: 8865 != 1181 is opened as a HUD
 *       overlay next to the bar.</li>
 *   <li><b>HUD overlays.</b> Enum 7716 key {@value #OVERLAY_KEY} -&gt; struct {@value #OVERLAY_SLOT_STRUCT} "HUD Overlays",
 *       wrapper 1477:{@value #OVERLAY_WRAPPER}, attach 1477:{@value #OVERLAY_ATTACH}.</li>
 * </ul>
 * Slots, interface components, scripts and var definitions are pinned in {@value #PINS} and re-hashed by
 * {@link #verifyCacheBindings()}, so a changed cache refuses the HUD instead of drawing it wrong.
 *
 * <h2>API (world thread; every call is scoped to one battle and its boss's presentation.tsv rows)</h2>
 * <ul>
 *   <li>{@link #track(Native950BossBattle, NPC, int)} - show {@code npc}'s life points on the bar with boss struct
 *       {@code hudStruct} (a {@code HUD} row); {@link #track(Native950BossBattle, NPC)} uses the boss's first HUD row.</li>
 *   <li>{@link #untrack}, {@link #phase} (0-based), {@link #enrage}/{@link #mode} (varp 10950), {@link #counters},
 *       {@link #bar(Native950BossBattle, int, int, int)} (second/third bar), {@link #close(Native950BossBattle)}.</li>
 *   <li>{@link #refreshAll()} runs once per combat pass (hook in {@code Native950BossCombat.afterMovement}): every member of
 *       a tracking battle (roster and damage participants, standing in the arena) gets the HUD and the diff of its values;
 *       anyone who stopped being a member, and every member of a closed battle, gets it closed.</li>
 * </ul>
 */
final class Native950BossHud {
    static final int ROOT = 1477, SLOT_ENUM = 7716;
    static final int BAR_KEY = 1051, BAR_SLOT_STRUCT = 48240, BAR_WRAPPER = 688, BAR_ATTACH = 571;
    static final int OVERLAY_KEY = 1005, OVERLAY_SLOT_STRUCT = 21302, OVERLAY_WRAPPER = 637, OVERLAY_ATTACH = 639;
    static final int BAR_INTERFACE = 1181;
    static final int VARP_STRUCT = 10946, VARP_PHASE = 10949, VARP_MODE = 10950, VARP_COUNTER_A = 10947, VARP_COUNTER_B = 10948;
    static final int VARBIT_LIFE = 53292, VARBIT_MAX = 53294, VARBIT_SECOND = 53295, VARBIT_SECOND_MAX = 53296, VARBIT_THIRD = 53297, VARBIT_THIRD_MAX = 53298;
    static final int NAME_PARAM = 8849, BASE_LIFE_PARAM = 8850, INTERFACE_PARAM = 8865, BEASTS_PARAM = 8866;
    /**
     * BOSSAUTH citadel: a boss-bar struct whose param 8990 names a second boss struct gets a second bar. CS2 17548 (onLoad)
     * shows 1181:1 for it, 17545 paints that second instance of the bar template from the LINKED struct with player varps
     * {@value #VARP_LINKED_LIFE} (current) / {@value #VARP_LINKED_MAX} (maximum life points), 18324's tail draws the linked
     * struct's phase marks (8853..8857 when 8859 = 1) and 18325 hides the bar while either varp is -1. Zemouregal & Vorkath:
     * 49042 (8990 = 49043, Vorkath, marks 75 / 50).
     */
    static final int LINK_PARAM = 8990, VARP_LINKED_LIFE = 11535, VARP_LINKED_MAX = 11536;
    /** The 25-bit varbit slices (0..24) hold life points up to this. */
    static final int MAX_VALUE = (1 << 25) - 1;
    static final String PINS = "/native950/bosses/boss-hud-950.properties";

    private Native950BossHud() { }

    // ------------------------------------------------------------------ per battle configuration
    private static final class Config {
        int struct = -1; NPC tracked;
        // These are client globals. Send neutral values on a new encounter so a previous boss cannot leak them.
        int phase, mode, counterA, counterB;
        final int[] second = {0, 0}, third = {0, 0};
        int overlay = -1;
        boolean closed;
        java.util.function.IntSupplier life, max; // BOSSAV av-gwd2: a shared health pool's numbers (Twin Furies)
        // BOSSAUTH vorago: per-viewer bars (null = the single tracked NPC, unchanged for every other boss)
        java.util.function.Function<Player, NPC> perViewer; java.util.function.ToIntFunction<NPC> perViewerStruct;
        NPC linked; boolean linking; // BOSSAUTH citadel: the NPC behind the struct's linked (param 8990) bar; -1/-1 once it is gone
        int thirdColour = Integer.MIN_VALUE; // BOSSAUTH zamorak: varp 10945 (bar-3 colour override); MIN_VALUE = never set by this boss
    }
    private static final Map<Native950BossBattle, Config> CONFIGS = new WeakHashMap<Native950BossBattle, Config>();

    // ------------------------------------------------------------------ per viewer state (what this client was sent)
    private static final class Shown {
        Native950BossBattle battle;
        int barStruct = -1, overlay = -1;
        final Map<Integer, Integer> varps = new HashMap<Integer, Integer>(), varbits = new HashMap<Integer, Integer>();
        final Set<Integer> playerOverlays = new LinkedHashSet<Integer>(), buffs = new LinkedHashSet<Integer>();
    }
    private static final Map<Player, Shown> SHOWN = new WeakHashMap<Player, Shown>();
    private static Object verified;

    // ------------------------------------------------------------------ API
    /** C0 API: the boss's first HUD row. A boss with no HUD row keeps the standard hitbar (a counted refusal). */
    static void track(Native950BossBattle b, NPC npc) {
        if (b == null) return;
        List<Integer> rows = Native950BossPresentation.ids(b.owner().key(), "HUD");
        if (rows.isEmpty()) { b.recordRefusal("presentation:unlisted:HUD", 1); return; }
        track(b, npc, rows.get(0));
    }
    /** Shows {@code npc}'s life points on the retail bar under boss struct {@code hudStruct} (an allow-listed HUD row). */
    static void track(Native950BossBattle b, NPC npc, int hudStruct) {
        track(b, npc, hudStruct, true);
    }
    /** The main bar can be used while a boss-specific auxiliary overlay's variables remain unverified. */
    static void track(Native950BossBattle b, NPC npc, int hudStruct, boolean customOverlay) {
        if (b == null || b.closed() || npc == null) return;
        if (Native950BossBattle.of(npc) != b) { b.recordRefusal("presentation:foreign-entity:HUD", 1); return; }
        if (!Native950BossPresentation.allows(b.owner().key(), "HUD", hudStruct)) { b.recordRefusal("presentation:unlisted:HUD:" + hudStruct, 1); return; }
        verifyCacheBindings();
        Config c = config(b);
        if (c.closed || (c.tracked != null && c.tracked != npc)) {
            c = new Config();
            synchronized (CONFIGS) { CONFIGS.put(b, c); }
        }
        c.struct = hudStruct; c.tracked = npc; c.closed = false;
        c.overlay = -1;
        int iface = hudInterface(hudStruct);
        if (customOverlay && iface != BAR_INTERFACE && iface > 0) {
            if (Native950BossPresentation.allows(b.owner().key(), "IFACE", iface)) c.overlay = iface;
            else b.recordRefusal("presentation:unlisted:IFACE:" + iface, 1);
        }
    }
    /**
     * BOSSAUTH vorago: a battle of several independent bosses (the Dagannoth Kings: one boss-bar struct per King, 4917-4919) shows
     * each viewer the bar of the NPC {@code npcFor} names for that viewer (null: no bar for them), under the allow-listed HUD struct
     * {@code structFor} gives that NPC. A battle that never calls this keeps the single tracked NPC (no change for other bosses).
     */
    static void trackPerViewer(Native950BossBattle b, java.util.function.Function<Player, NPC> npcFor, java.util.function.ToIntFunction<NPC> structFor) {
        if (b == null || b.closed() || npcFor == null || structFor == null) return;
        List<Integer> rows = Native950BossPresentation.ids(b.owner().key(), "HUD");
        if (rows.isEmpty()) { b.recordRefusal("presentation:unlisted:HUD", 1); return; }
        verifyCacheBindings();
        Config c = config(b);
        c.struct = rows.get(0); c.tracked = null; c.closed = false; c.overlay = -1; c.perViewer = npcFor; c.perViewerStruct = structFor;
    }
    static void untrack(Native950BossBattle b, NPC npc) {
        Config c = b == null ? null : CONFIGS.get(b);
        if (c == null || (npc != null && c.tracked != npc)) return;
        c.closed = true; c.tracked = null;
    }
    /** C0 API: the retail bar prints "Phase: n" only, so a trailing number in {@code text} is the (1-based) phase. */
    static void phaseText(Native950BossBattle b, String text) {
        if (text == null) return;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)\\s*$").matcher(text.trim());
        if (m.find()) phase(b, Integer.parseInt(m.group(1)) - 1);
        else if (b != null) b.recordRefusal("presentation:hud-phase-text", 1);
    }
    /** Varp {@value #VARP_PHASE}: the 0-based phase index ("Phase: " + (index + 1)). */
    static void phase(Native950BossBattle b, int index) { Config c = live(b); if (c != null && index >= 0) c.phase = index; }
    /** C0 API: varp {@value #VARP_MODE} for the structs whose 17553 case prints "Enrage: n%". */
    static void enrage(Native950BossBattle b, int percent) { mode(b, Math.max(0, percent)); }
    /** Varp {@value #VARP_MODE}: the struct's own meaning (enrage percent, 1 Normal / 2 Hard / 3 Challenge, team size...). */
    static void mode(Native950BossBattle b, int value) { Config c = live(b); if (c != null) c.mode = value; }
    /** Varps {@value #VARP_COUNTER_A}/{@value #VARP_COUNTER_B}: the struct's counter element (17555/17557). */
    static void counters(Native950BossBattle b, int a, int bValue) { Config c = live(b); if (c != null) { c.counterA = a; c.counterB = bValue; } }
    /** The second (2) or third (3) bar: current/maximum (varbits 53295/53296, 53297/53298); max 0 hides it. */
    static void bar(Native950BossBattle b, int which, int current, int max) {
        Config c = live(b); if (c == null) return;
        if (which != 2 && which != 3) throw new IllegalArgumentException("The boss HUD has bars 2 and 3 besides the health bar");
        int[] slot = which == 2 ? c.second : c.third;
        slot[0] = clamp(current); slot[1] = clamp(max);
    }
    /**
     * BOSSAUTH citadel: shows {@code npc}'s life points on the tracked struct's linked bar (param {@value #LINK_PARAM}); a null
     * or departed NPC hides it (varps {@value #VARP_LINKED_LIFE}/{@value #VARP_LINKED_MAX} = -1, CS2 18325). Refused (counted)
     * when the tracked struct names no linked struct.
     */
    static void linked(Native950BossBattle b, NPC npc) {
        Config c = live(b); if (c == null) return;
        RS3GeneralRequirementMap s = c.struct < 0 ? null : RS3GeneralRequirementMap.getMap(c.struct);
        Object link = s == null ? null : s.getValue(LINK_PARAM);
        if (!(link instanceof Integer) || (Integer) link < 0) { b.recordRefusal("presentation:hud-unlinked:" + c.struct, 1); return; }
        if (npc != null && Native950BossBattle.of(npc) != b) { b.recordRefusal("presentation:foreign-entity:HUD", 1); return; }
        c.linked = npc; c.linking = true;
    }
    /**
     * BOSSAUTH zamorak: CS2 17545 draws bar 3 (varbits 53297/53298) in place of the life bar, coloured by the struct's param
     * 8861 unless player varp {@value #VARP_THIRD_COLOUR} is not -1 (the same script reads varp 10944 for the life bar). A boss
     * that colours its bar 3 per state (Zamorak's grey/red secondary bar) sets it here; -1 restores the struct colour. The
     * varp is a client global, so it is sent only for battles that set it and reset to -1 when their bar closes.
     */
    static void thirdColour(Native950BossBattle b, int rgb) { Config c = live(b); if (c != null) c.thirdColour = rgb < 0 ? -1 : rgb & 0xffffff; }
    static final int VARP_THIRD_COLOUR = 10945;
    /** BOSSAV av-gwd2: the bar shows these life points instead of the tracked NPC's own (a pool several NPCs share). */
    static void lifeSource(Native950BossBattle b, java.util.function.IntSupplier life, java.util.function.IntSupplier max) { Config c = live(b); if (c != null) { c.life = life; c.max = max; } }
    /** Closes the HUD for every viewer of this battle (also automatic when the battle closes). */
    static void close(Native950BossBattle b) { Config c = b == null ? null : CONFIGS.get(b); if (c != null) { c.closed = true; c.tracked = null; } }

    /** The boss struct this battle's bar shows, or -1. */
    static int struct(Native950BossBattle b) { Config c = b == null ? null : CONFIGS.get(b); return c == null || c.closed ? -1 : c.struct; }
    /** What one viewer currently has: the bar's struct or -1. */
    static int shownStruct(Player p) { Shown s = SHOWN.get(p); return s == null ? -1 : s.barStruct; }
    static int shownOverlay(Player p) { Shown s = SHOWN.get(p); return s == null ? -1 : s.overlay; }
    static Integer sentVarp(Player p, int id) { Shown s = SHOWN.get(p); return s == null ? null : s.varps.get(id); }
    static Integer sentVarbit(Player p, int id) { Shown s = SHOWN.get(p); return s == null ? null : s.varbits.get(id); }

    // ------------------------------------------------------------------ player overlays (Native950BossPresentation.overlay)
    /** An allow-listed IFACE row opened for one member in the HUD overlay slot (closed with the battle or on leaving it). */
    static void openOverlay(Player p, Native950BossBattle b, int iface) {
        if (p == null || b == null || !p.isNative950()) return;
        verifyCacheBindings();
        Shown s = shown(p);
        if (s.battle != b) { closeAll(p, s); s.battle = b; }
        if (s.overlay == iface || s.playerOverlays.contains(iface)) return;
        if (s.overlay >= 0) closeOverlaySlot(p, s);
        mountOverlay(p, iface); s.overlay = iface; s.playerOverlays.add(iface);
    }
    static void closeOverlay(Player p, int iface) {
        Shown s = p == null ? null : SHOWN.get(p);
        if (s == null || s.overlay != iface) return;
        s.playerOverlays.remove(iface);
        closeOverlaySlot(p, s);
    }

    // ------------------------------------------------------------------ boss buff/debuff bar entries (Native950BossPresentation.buff)
    /** Shows an allow-listed, driven buff struct on a member's bar; removed with {@link #clearBuff} or when the player leaves. */
    static void buff(Player p, Native950BossBattle b, int struct, int ticks) {
        if (p == null || b == null) return;
        Shown s = shown(p);
        if (s.battle != b) { closeAll(p, s); s.battle = b; }
        Native950BuffBar.show(p, struct, ticks);
        s.buffs.add(struct);
    }
    static void clearBuff(Player p, int struct) {
        Shown s = p == null ? null : SHOWN.get(p);
        if (s == null || !s.buffs.remove(struct)) return;
        Native950BuffBar.clear(p, struct);
    }
    static Set<Integer> shownBuffs(Player p) { Shown s = SHOWN.get(p); return s == null ? Collections.<Integer>emptySet() : Collections.unmodifiableSet(new LinkedHashSet<Integer>(s.buffs)); }

    // ------------------------------------------------------------------ per tick
    /** Once per combat pass: open/refresh/close every viewer's HUD. Isolated per viewer. */
    static void refreshAll() {
        Map<Player, Native950BossBattle> wanted = new IdentityHashMap<Player, Native950BossBattle>();
        List<Native950BossBattle> battles;
        synchronized (CONFIGS) { battles = new ArrayList<Native950BossBattle>(CONFIGS.keySet()); }
        for (Native950BossBattle b : battles) {
            Config c = CONFIGS.get(b);
            if (c == null) continue;
            if (b.closed()) { c.closed = true; c.tracked = null; }
            if (c.closed || c.struct < 0) continue;
            for (Player p : viewers(b)) if (!wanted.containsKey(p)) wanted.put(p, b);
        }
        for (Map.Entry<Player, Native950BossBattle> e : wanted.entrySet()) {
            try { refresh(e.getKey(), e.getValue(), CONFIGS.get(e.getValue())); }
            catch (RuntimeException failure) { Native950BossHooks.failed(e.getValue(), "hud.refresh", failure); }
        }
        List<Player> stale = new ArrayList<Player>();
        for (Map.Entry<Player, Shown> e : new ArrayList<Map.Entry<Player, Shown>>(SHOWN.entrySet())) {
            Player p = e.getKey(); Shown s = e.getValue();
            if (p == null || s == null) continue;
            Native950BossBattle keep = wanted.get(p);
            boolean stillMember = s.battle != null && !s.battle.closed() && member(p, s.battle);
            if (keep == null && !stillMember) stale.add(p);
            else if (keep == null) {                                          // the battle stopped tracking: its bar and HUD overlay go, player overlays/buffs stay
                if (s.barStruct >= 0) closeBar(p, s);
                if (s.overlay >= 0 && !s.playerOverlays.contains(s.overlay)) closeOverlaySlot(p, s);
            }
        }
        for (Player p : stale) {
            Shown s = SHOWN.get(p);
            try { closeAll(p, s); } catch (RuntimeException failure) { Native950BossHooks.failed(s == null ? null : s.battle, "hud.close", failure); }
            SHOWN.remove(p);
        }
        synchronized (CONFIGS) { CONFIGS.keySet().removeIf(b -> b.closed()); }
    }

    private static void refresh(Player p, Native950BossBattle b, Config c) {
        if (c == null || !p.isNative950() || p.getRealChannel() == null) return;
        Shown s = shown(p);
        if (s.battle != b) { closeAll(p, s); s.battle = b; }
        NPC npc = c.tracked;
        int struct = c.struct;
        if (c.perViewer != null) { // BOSSAUTH vorago: this viewer's own boss (per-viewer bars); none = no bar for them
            npc = c.perViewer.apply(p);
            struct = npc == null || npc.hasFinished() ? -1 : c.perViewerStruct.applyAsInt(npc);
            if (struct < 0 || !Native950BossPresentation.allows(b.owner().key(), "HUD", struct)) { if (s.barStruct >= 0) closeBar(p, s); return; }
        }
        int max = 0, life = 0;
        if (c.life != null && c.max != null) { max = c.max.getAsInt(); life = c.life.getAsInt(); } // BOSSAV av-gwd2: shared pool
        else if (npc != null && !npc.hasFinished()) {
            Native950BossFight f = b.fight(npc);
            max = f != null ? f.maxLifePoints() : npc.getMaxHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
            life = f != null ? f.lifePoints() : npc.getHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
        }
        max = clamp(max); life = Math.min(clamp(life), max);
        boolean opening = s.barStruct != struct;
        if (opening && s.barStruct >= 0) closeBar(p, s);
        // the struct and the numbers first: 17548/17544 read them in onLoad
        varp(p, s, VARP_STRUCT, struct);
        varbit(p, s, VARBIT_MAX, max);
        varbit(p, s, VARBIT_LIFE, life);
        if (c.phase >= 0) varp(p, s, VARP_PHASE, c.phase);
        if (c.mode != Integer.MIN_VALUE) varp(p, s, VARP_MODE, c.mode);
        if (c.counterA != Integer.MIN_VALUE) varp(p, s, VARP_COUNTER_A, c.counterA);
        if (c.counterB != Integer.MIN_VALUE) varp(p, s, VARP_COUNTER_B, c.counterB);
        if (c.second[1] >= 0) { varbit(p, s, VARBIT_SECOND_MAX, c.second[1]); varbit(p, s, VARBIT_SECOND, Math.min(c.second[0], c.second[1])); }
        if (c.third[1] >= 0) { varbit(p, s, VARBIT_THIRD_MAX, c.third[1]); varbit(p, s, VARBIT_THIRD, Math.min(c.third[0], c.third[1])); }
        if (c.linking) { // BOSSAUTH citadel: the linked (param 8990) bar - its NPC's life points, or hidden once it is gone
            int linkedMax = -1, linkedLife = -1;
            NPC other = c.linked;
            if (other != null && !other.hasFinished()) {
                Native950BossFight lf = b.fight(other);
                linkedMax = clamp(lf != null ? lf.maxLifePoints() : other.getMaxHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP);
                linkedLife = Math.min(linkedMax, clamp(lf != null ? lf.lifePoints() : other.getHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP));
            }
            varp(p, s, VARP_LINKED_MAX, linkedMax);
            varp(p, s, VARP_LINKED_LIFE, linkedLife);
        }
        if (c.thirdColour != Integer.MIN_VALUE) varp(p, s, VARP_THIRD_COLOUR, c.thirdColour); // BOSSAUTH zamorak
        if (opening) {
            write(p, Native950Packets.openSub(ROOT, BAR_ATTACH, BAR_INTERFACE, true));
            p.getInterfaceManager().registerNativeOpen(BAR_INTERFACE, ROOT, BAR_ATTACH);
            write(p, Native950Packets.hideInterface(ROOT, BAR_WRAPPER, false));
            write(p, Native950Packets.hideInterface(ROOT, BAR_ATTACH, false));
            s.barStruct = struct;
        }
        if (c.overlay >= 0 && s.overlay != c.overlay) {
            if (s.overlay >= 0) closeOverlaySlot(p, s);
            mountOverlay(p, c.overlay); s.overlay = c.overlay;
        } else if (c.overlay < 0 && s.overlay >= 0 && !s.playerOverlays.contains(s.overlay)) {
            closeOverlaySlot(p, s);
        }
    }

    private static void closeAll(Player p, Shown s) {
        if (p == null || s == null) return;
        if (s.barStruct >= 0) closeBar(p, s);
        if (s.overlay >= 0) closeOverlaySlot(p, s);
        s.playerOverlays.clear();
        for (Integer struct : s.buffs) Native950BuffBar.clear(p, struct);
        s.buffs.clear();
        s.varps.clear(); s.varbits.clear();
        s.battle = null;
    }
    private static void closeBar(Player p, Shown s) {
        write(p, Native950Packets.closeSub(ROOT, BAR_ATTACH));
        if (p.isNative950()) p.getInterfaceManager().unregisterNativeOpen(BAR_INTERFACE);
        write(p, Native950Packets.varp(VARP_STRUCT, -1));          // 17548: nothing is drawn while the struct varp is -1
        s.varps.put(VARP_STRUCT, -1);
        Integer colour = s.varps.get(VARP_THIRD_COLOUR);            // BOSSAUTH zamorak: a bar-3 colour override must not outlive its bar
        if (colour != null && colour.intValue() != -1) { write(p, Native950Packets.varp(VARP_THIRD_COLOUR, -1)); s.varps.put(VARP_THIRD_COLOUR, -1); }
        s.barStruct = -1;
    }
    private static void mountOverlay(Player p, int iface) {
        write(p, Native950Packets.openSub(ROOT, OVERLAY_ATTACH, iface, true));
        p.getInterfaceManager().registerNativeOpen(iface, ROOT, OVERLAY_ATTACH);
        write(p, Native950Packets.hideInterface(ROOT, OVERLAY_WRAPPER, false));
        write(p, Native950Packets.hideInterface(ROOT, OVERLAY_ATTACH, false));
    }
    private static void closeOverlaySlot(Player p, Shown s) {
        write(p, Native950Packets.closeSub(ROOT, OVERLAY_ATTACH));
        if (p.isNative950()) p.getInterfaceManager().unregisterNativeOpen(s.overlay);
        s.playerOverlays.remove(s.overlay);
        s.overlay = -1;
    }

    // ------------------------------------------------------------------ helpers
    private static Config config(Native950BossBattle b) { synchronized (CONFIGS) { Config c = CONFIGS.get(b); if (c == null) CONFIGS.put(b, c = new Config()); return c; } }
    private static Config live(Native950BossBattle b) { Config c = b == null ? null : CONFIGS.get(b); return c == null || c.closed || b.closed() ? null : c; }
    private static Shown shown(Player p) { Shown s = SHOWN.get(p); if (s == null) SHOWN.put(p, s = new Shown()); return s; }
    private static int clamp(int v) { return v < 0 ? 0 : v > MAX_VALUE ? MAX_VALUE : v; }
    /** Members who see the HUD: roster and damage participants, native, online, inside the battle's arena (when it has one). */
    private static List<Player> viewers(Native950BossBattle b) {
        Set<Player> all = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
        all.addAll(b.roster().members()); all.addAll(b.participants().keySet());
        List<Player> out = new ArrayList<Player>();
        for (Player p : all) if (member(p, b)) out.add(p);
        return out;
    }
    private static boolean member(Player p, Native950BossBattle b) {
        return p != null && b != null && !b.closed() && p.isNative950() && !p.hasFinished() && p.getRealChannel() != null
                && (b.arena() == null || b.arena().contains(p)) && (b.roster().contains(p) || b.participants().containsKey(p));
    }
    private static void varp(Player p, Shown s, int id, int value) {
        Integer old = s.varps.put(id, value);
        if (old == null || old.intValue() != value) write(p, Native950Packets.varp(id, value));
    }
    private static void varbit(Player p, Shown s, int id, int value) {
        Integer old = s.varbits.put(id, value);
        if (old == null || old.intValue() != value) write(p, Native950Packets.varbitLarge(id, value));
    }
    private static boolean write(Player p, Native950Packets.Packet packet) {
        if (p == null || !p.isNative950() || !Native950PacketDispatcher.isTransportAttached(p.getRealChannel())) return false;
        p.getRealChannel().write(packet); return true;
    }
    /** The HUD interface the boss struct names (param 8865), defaulting to the generic bar. */
    static int hudInterface(int struct) {
        RS3GeneralRequirementMap s = RS3GeneralRequirementMap.getMap(struct);
        Object v = s == null ? null : s.getValue(INTERFACE_PARAM);
        return v instanceof Integer ? ((Integer) v).intValue() : BAR_INTERFACE;
    }

    // ------------------------------------------------------------------ verification
    /** HUD rows: the struct must still be a boss-bar struct (param 8849 names the boss). */
    static void verifyStruct(int struct) {
        RS3GeneralRequirementMap s = RS3GeneralRequirementMap.getMap(struct);
        if (s == null || !(s.getValue(NAME_PARAM) instanceof String))
            throw new IllegalStateException("950 struct " + struct + " is not a boss health bar struct (no param " + NAME_PARAM + ")");
    }
    /** The two slots resolve through enum 7716 as derived, and every pinned asset (interface, scripts, vars) is unchanged. */
    static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("The boss HUD requires the paired 950 cache");
        if (verified == Cache.STORE) return;
        Native950QuestPinFile.verify(PINS);
        slot(BAR_KEY, BAR_SLOT_STRUCT, "Boss Health & Activity Progress Bar", BAR_WRAPPER, BAR_ATTACH);
        slot(OVERLAY_KEY, OVERLAY_SLOT_STRUCT, "HUD Overlays", OVERLAY_WRAPPER, OVERLAY_ATTACH);
        verified = Cache.STORE;
    }
    private static void slot(int key, int struct, String name, int wrapper, int attach) {
        RS3ClientScriptMap slots = RS3ClientScriptMap.getMap(SLOT_ENUM);
        Object resolved = slots == null ? null : slots.getValue(key);
        if (!(resolved instanceof Integer) || ((Integer) resolved).intValue() != struct)
            throw new IllegalStateException("950 enum " + SLOT_ENUM + " key " + key + " no longer resolves to struct " + struct);
        RS3GeneralRequirementMap slot = RS3GeneralRequirementMap.getMap(struct);
        Object w = slot == null ? null : slot.getValue(3503), a = slot == null ? null : slot.getValue(3505);
        if (slot == null || !name.equals(slot.getValue(3493)) || !(w instanceof Integer) || ((Integer) w).intValue() != ((ROOT << 16) | wrapper)
                || !(a instanceof Integer) || ((Integer) a).intValue() != ((ROOT << 16) | attach))
            throw new IllegalStateException("950 struct " + struct + " is no longer the " + name + " slot at " + ROOT + ":" + attach);
    }
}
