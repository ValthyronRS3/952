package com.rs.game.player.client;

import com.rs.cache.Cache;

import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Stream abilities3 (#9 round 3): the 950 <b>buff and debuff bars</b>, bound.
 *
 * <h2>Why this is no longer a refusal</h2>
 * Round 2 recorded the buff overlays as unbindable because "no component or script for them was
 * derived". Both are in this cache and are derived in
 * {@code reports/r3-abilities3-audit-2026-09-21.md}; this class is the binding.
 *
 * <h3>Where it mounts</h3>
 * The same derivation every bound HUD in {@code resources/native950/ui-bindings-950.json} uses.
 * Enum <b>7716</b> key <b>1009</b> -&gt; struct <b>21313</b>, whose param 3493 names it
 * <b>"Buff Bar"</b>, param 3503 = 96797286 = <b>1477:614</b> (wrapper) and 3505 = 96797288 =
 * <b>1477:616</b> (attach); key <b>1038</b> -&gt; struct <b>35747</b>, <b>"Debuff Bar"</b>, wrapper
 * 1477:610 and attach 1477:612. The two wrappers declare their own keys - 1477:614 carries
 * {@code onLoad [8409, 1009]} and 1477:610 {@code onLoad [8409, 1038]} - so the mount points are
 * derived, not chosen. Client setting script <b>6731</b> hides or shows exactly those four
 * components with the strings "Buff timers will no longer be displayed." and "... will now be
 * displayed.", which is what confirms the pair.
 *
 * <h3>What mounts there</h3>
 * The client's own buff-bar self test, script <b>11428</b>, prints "Testing buff bar" for component
 * hash 18612242 and "Testing debuff bar" for 19070977: <b>284:18</b> and <b>291:1</b>. Interface
 * {@value #BUFF_INTERFACE} is the buff bar and {@value #DEBUFF_INTERFACE} the debuff bar; each has
 * {@value #ENTRIES} 29x29 slot components carrying {@code onLoad [11422, prev, self, next]} and a
 * head carrying {@code onLoad [11421, -1, first, self]}, i.e. the client keeps its own doubly linked
 * free and active lists in component-scoped variables 8100..8108. Nothing on the server allocates a
 * slot.
 *
 * <h3>What an entry is</h3>
 * A <b>struct</b>, not a component. {@code 10624(struct, active)} adds or removes one: it resolves
 * param 2961 through 9101 and calls 10625 (-&gt; 11293 -&gt; 11095, which reads param
 * {@value #SIDE_PARAM} to pick the bar) or 15426. Nothing in that path needs an active component
 * from the caller, so it is an ordinary RUNCLIENTSCRIPT.
 *
 * <h3>The countdown</h3>
 * {@code 11073(struct)} returns the buff's own client variable and the client draws
 * {@code thatVariable - clock()} in 20 ms units ({@value #CYCLES_PER_TICK} per game tick). The
 * server cannot know the client's clock and does not need to: script <b>{@value #DURATION_SCRIPT}
 * (struct, ticks)</b> writes {@code clock() + ticks * 30} into exactly that variable. Anticipation
 * is not one of its keys - its bar variable is written by <b>{@value #DERIVE_SCRIPT}</b> from the
 * start stamp <b>{@value #START_SCRIPT}</b> records - so both routes are supported here and each
 * driven buff names the one it uses.
 *
 * <h3>Stacks</h3>
 * {@code 11077(struct)} is the stack switch and for <b>{@value #BLOODLUST}</b> ("Bloodlust", param
 * {@value #STACK_PARAM} = 1) it reads <b>player varp {@value #BLOODLUST_VARP}</b> - an ordinary
 * server varp write.
 *
 * <h3>What is deliberately not driven</h3>
 * Dismember (44244) and Combust (14729) carry {@code 8109 = 1}: they are entries on the
 * <i>victim's</i> debuff bar, so a bleed or burn this server applies to a creature has no entry on
 * the player's own bar. Fury (14701) is not a bar entry at all: struct 14701 carries no 8109, no
 * 8112 and no 8114/8115 sort keys. {@code 11073} does give 14701 a case, sharing varc 3746 with
 * Assault, but with no 8109 and no 8112 the client has nothing to draw; it is left off and stated.
 */
public final class Native950BuffBar {
    /** The HUD root and the slot table every bound slot is derived from. */
    public static final int ROOT = 1477, SLOT_ENUM = 7716;
    public static final int NAME_PARAM = 3493, WRAPPER_PARAM = 3503, ATTACH_PARAM = 3505;
    /** enum 7716 key 1009 "Buff Bar" -> struct 21313 -> wrapper 1477:614, attach 1477:616. */
    public static final int BUFF_KEY = 1009, BUFF_SLOT_STRUCT = 21313, BUFF_WRAPPER = 614, BUFF_ATTACH = 616;
    /** enum 7716 key 1038 "Debuff Bar" -> struct 35747 -> wrapper 1477:610, attach 1477:612. */
    public static final int DEBUFF_KEY = 1038, DEBUFF_SLOT_STRUCT = 35747, DEBUFF_WRAPPER = 610, DEBUFF_ATTACH = 612;
    public static final int BUFF_INTERFACE = 284, BUFF_HEAD = 18, BUFF_COMPONENTS = 69;
    public static final int DEBUFF_INTERFACE = 291, DEBUFF_HEAD = 1, DEBUFF_COMPONENTS = 52;
    /** Slot components per bar: 284:19..68 and 291:2..51. */
    public static final int ENTRIES = 50;
    /** Struct params the client's own painters read (10884 sprite, 10885 name, 10886 text, 10887 arc). */
    public static final int SIDE_PARAM = 8109, CATEGORY_PARAM = 8114, PRIORITY_PARAM = 8115,
            TIMER_PARAM = 8112, STACK_PARAM = 8110;
    public static final int SIDE_BUFF = 0, SIDE_DEBUFF = 1;
    /** 10624(struct, active): add or remove. 4252(struct, ticks): clock() + ticks*30 into the bar variable. */
    public static final int TOGGLE_SCRIPT = 10624, DURATION_SCRIPT = 4252, START_SCRIPT = 6570, DERIVE_SCRIPT = 9379;
    public static final int CYCLES_PER_TICK = 30;
    /** The four entries this stream drives, and the timer route each one's cache scripts give it. */
    public static final int BLOODLUST = 52791, BERSERK = 52793, ANTICIPATION = 14710,
            FLURRY = 14684, ASSAULT = 14704;
    public static final int NECROSIS = 48333, RESIDUAL_SOUL = 48334, SKELETON = 48335,
            ZOMBIE = 48336, GHOST = 48337, LIVING_DEATH = 48339, BONE_SHIELD = 48340,
            THREADS = 48341, DEATH_INVOCATION = 48342, DARKNESS = 48343, SPLIT_SOUL = 48347,
            LORD_OF_BONES = 49073, PHANTOM = 32349, SPECTRAL_SCYTHE = 39622, BLOOD_SIPHON = 48309;
    /** Native stack readers and dynamic Living Death sprite/name selector. */
    private static final int RAGE_VARP = 10997, VALOUR_VARP = 11823, BONE_MODE_VARP = 11065, LIVING_VARP = 11059;
    /** 11077(52791) reads this player varp for the Bloodlust stack count. */
    public static final int BLOODLUST_VARP = 12655;
    /** Current combat status structs; timer writer and reader pairs are independently decoded. */
    public static final int ANIMA_CHARGED = 52778, FLOW = 46308, GREATER_FLOW = 46309,
            SEARING_WINDS = 52801, SHADOW_IMBUED = 52802, CHANNELLED_MIGHT = 45563,
            BLAST_INFUSED = 52779, TSUNAMI = 48283, GLACIAL_EMBRACE = 44066,
            BLOOD_TITHE = 44820, FROST_SURGE_COOLDOWN = 44068, DRACOLICH_INFUSION = 49070,
            ECLIPSED_SOUL = 50228;
    public static final int GLACIAL_VARP = 9912, BLOOD_TITHE_VARP = 9913;
    public static final int DEATH_SPARK = 48350, SOUL_REAVE = 52064;
    public static final int DEATH_SPARK_VARP = 11085, SOUL_REAVE_VARP = 12291;
    public static final int DEATH_GRASP_COOLDOWN=48348,DEATH_ESSENCE_COOLDOWN=48349,SOUL_CRUSH_COOLDOWN=52063,
            DEATH_ESSENCE=48351,SOUL_CRUSH=52065;
    public static final int METEOR_STRIKE=52776,GREATER_FURY=49534,ENDLESS_ASSAULT=40939,GREATER_BARGE_READY=40938;
    public static final int EQUILIBRIUM=14662,ASYLUM_SURGEON=44793;
    public static final int TRANSFIGURE=24189,REPRISAL=33650,TRANSFIGURE_IMMUNITY=35749;
    public static final int HAVOC=46213,INGENUITY=37216,RAMPAGE=47053,INSTABILITY=45447,INSTABILITY_COOLDOWN=49540,SURGING_STORM=51669;
    public static final int IGNEOUS_SHOWDOWN_COOLDOWN=51667;
    public static final int ANIMATE_DEAD=44040,ANIMATE_DEAD_REDUCTION_VARP=9911;
    public static final int DISRUPTION_SHIELD=14865,VENGEANCE=39026,VENGEANCE_COOLDOWN=39029;
    /** CS11077 divides the pending modern life points by the native maximum-LP helper2915. */
    public static final int TRANSFIGURE_HEAL_VARP=6500;
    /** Firemaking buff-bar structs (wiki Bonfire Boost Active id 31989, Firelighter buff id 6957). */
    public static final int BONFIRE_BOOST = 31989, FIRELIGHTER = 6957;
    /** CS2 11077 reads varp8422/8423 for these two stack-only skilling structs. */
    public static final int FIRE_SPIRIT = 49132, DIVINE_FIRE_SPIRIT = 49133;
    public static final int FIRE_SPIRIT_VARP = 8422, DIVINE_FIRE_SPIRIT_VARP = 8423;
    /** CS11077 reads varbit48179; CS4252 and CS11073 write/read timer varc6826. */
    /** Memory Overflow: CS4252 writes and CS11073 reads timer varc6902. */
    public static final int MEMORY_OVERFLOW = 32590;
    public static final int SCRIMSHAW_ACTIVE = 28638;
    public static final int ARTIFICERS_MEASURE = 44879, ARTIFICERS_STACK_VARBIT = 48179;
    /** Timer routes. NONE: no countdown. DURATION: script 4252. ABILITY: 6570's own case. START_THEN_DERIVE: 6570 + 9379. */
    public static final int ROUTE_NONE = 0, ROUTE_DURATION = 1, ROUTE_ABILITY = 2, ROUTE_START_THEN_DERIVE = 3;
    private static final String PINS = "/native950/buff-bar-950.properties";
    private static final Object KEY = new Object();
    private static Object verified;
    /** struct -> {side, timer route}. Every entry is asserted against the cache in verifyCacheBindings(). */
    private static final Map<Integer, int[]> DRIVEN = new LinkedHashMap<Integer, int[]>();
    static {
        // tools/combat-authenticity/ranged_magic_buff_evidence.py proves CS4252/11073 agreement.
        for(int struct:new int[]{ANIMA_CHARGED,FLOW,GREATER_FLOW,SEARING_WINDS,SHADOW_IMBUED,
                CHANNELLED_MIGHT,BLAST_INFUSED,TSUNAMI,GLACIAL_EMBRACE,BLOOD_TITHE,DRACOLICH_INFUSION,ECLIPSED_SOUL,
                METEOR_STRIKE,GREATER_FURY,ENDLESS_ASSAULT})
            DRIVEN.put(struct,new int[]{SIDE_BUFF,ROUTE_DURATION});
        DRIVEN.put(GREATER_BARGE_READY,new int[]{SIDE_BUFF,ROUTE_NONE});
        for(int struct:new int[]{EQUILIBRIUM,ASYLUM_SURGEON})DRIVEN.put(struct,new int[]{SIDE_DEBUFF,ROUTE_DURATION});
        DRIVEN.put(REPRISAL,new int[]{SIDE_BUFF,ROUTE_ABILITY});
        DRIVEN.put(28179,new int[]{SIDE_BUFF,ROUTE_ABILITY}); // Ice Asylum: CS6570 owns its authored36-tick deadline
        DRIVEN.put(TRANSFIGURE_IMMUNITY,new int[]{SIDE_BUFF,ROUTE_DURATION});
        DRIVEN.put(HAVOC,new int[]{SIDE_BUFF,ROUTE_DURATION});
        DRIVEN.put(INGENUITY,new int[]{SIDE_BUFF,ROUTE_DURATION});
        DRIVEN.put(RAMPAGE,new int[]{SIDE_BUFF,ROUTE_DURATION});
        DRIVEN.put(INSTABILITY,new int[]{SIDE_BUFF,ROUTE_DURATION});
        DRIVEN.put(INSTABILITY_COOLDOWN,new int[]{SIDE_DEBUFF,ROUTE_DURATION});
        DRIVEN.put(IGNEOUS_SHOWDOWN_COOLDOWN,new int[]{SIDE_DEBUFF,ROUTE_DURATION});
        DRIVEN.put(ANIMATE_DEAD,new int[]{SIDE_BUFF,ROUTE_DURATION});
        DRIVEN.put(DISRUPTION_SHIELD,new int[]{SIDE_BUFF,ROUTE_NONE});
        DRIVEN.put(VENGEANCE,new int[]{SIDE_BUFF,ROUTE_NONE});
        DRIVEN.put(VENGEANCE_COOLDOWN,new int[]{SIDE_DEBUFF,ROUTE_DURATION});
        DRIVEN.put(SURGING_STORM,new int[]{SIDE_BUFF,ROUTE_NONE});
        // Transfigure's own countdown reader3903 has no proven client-clock writer. Do not
        // substitute its cooldown3898: only the independently verified pending-heal varp is sent.
        DRIVEN.put(FROST_SURGE_COOLDOWN,new int[]{SIDE_DEBUFF,ROUTE_DURATION});
        DRIVEN.put(DEATH_SPARK,new int[]{SIDE_BUFF,ROUTE_NONE});
        DRIVEN.put(SOUL_REAVE,new int[]{SIDE_BUFF,ROUTE_NONE});
        for(int struct:new int[]{DEATH_GRASP_COOLDOWN,DEATH_ESSENCE_COOLDOWN,SOUL_CRUSH_COOLDOWN})
            DRIVEN.put(struct,new int[]{SIDE_DEBUFF,ROUTE_DURATION});
        for(int struct:new int[]{DEATH_ESSENCE,SOUL_CRUSH})DRIVEN.put(struct,new int[]{SIDE_BUFF,ROUTE_DURATION});
        // BGH:4252/11073 match species timers in native varcs6581..6589.
        for(int id:new int[]{30522,30758,30759,30821,30828,30964,31386,31562,31918})DRIVEN.put(id,new int[]{SIDE_DEBUFF,ROUTE_DURATION});
        DRIVEN.put(BLOODLUST, new int[] { SIDE_BUFF, ROUTE_NONE });
        DRIVEN.put(FIRE_SPIRIT, new int[] { SIDE_BUFF, ROUTE_NONE });
        DRIVEN.put(29340, new int[] { SIDE_BUFF, ROUTE_DURATION }); // Guthix cache: CS4252/11073 varc4625
        DRIVEN.put(43721, new int[] { SIDE_BUFF, ROUTE_DURATION }); // Luminite: CS4252/11073 varc6645
        DRIVEN.put(MEMORY_OVERFLOW, new int[] { SIDE_BUFF, ROUTE_DURATION });
        DRIVEN.put(SCRIMSHAW_ACTIVE, new int[] { SIDE_BUFF, ROUTE_DURATION }); // CS4252/11073 varc4244
        DRIVEN.put(6899, new int[] { SIDE_BUFF, ROUTE_DURATION }); // Protean powerup: CS4252/11073 varc6295
        DRIVEN.put(47460, new int[] { SIDE_BUFF, ROUTE_DURATION }); // Protean prolonger: CS4252/11073 varc7155
        DRIVEN.put(ARTIFICERS_MEASURE, new int[] { SIDE_BUFF, ROUTE_DURATION });
        DRIVEN.put(DIVINE_FIRE_SPIRIT, new int[] { SIDE_BUFF, ROUTE_NONE });
        DRIVEN.put(50212, new int[] { SIDE_BUFF, ROUTE_NONE }); // SKILLS15 runecrafting: Runic attuner - Attunement (no timer; stacks = varbit 55992 energy)
        DRIVEN.put(52318, new int[] { SIDE_DEBUFF, ROUTE_DURATION }); // SKILLS15 runecrafting: Wicked - blocks Savvy runecrafting for 1 minute after a wicked hood altar teleport
        DRIVEN.put(BERSERK, new int[] { SIDE_BUFF, ROUTE_DURATION });
        DRIVEN.put(ANTICIPATION, new int[] { SIDE_BUFF, ROUTE_START_THEN_DERIVE });
        for(int struct:new int[]{14711,14713,14714,14716,14719,14720,14721,19252,45045,45340})DRIVEN.put(struct,new int[]{SIDE_BUFF,ROUTE_ABILITY});
        DRIVEN.put(14717,new int[]{SIDE_BUFF,ROUTE_DURATION});
        DRIVEN.put(3636,new int[]{SIDE_BUFF,ROUTE_DURATION}); // current Revenge buff (ability14718 is not its native timer row)
        DRIVEN.put(37214,new int[]{SIDE_BUFF,ROUTE_DURATION}); // Limitless buff, distinct from ability37203
        DRIVEN.put(25028,new int[]{SIDE_BUFF,ROUTE_START_THEN_DERIVE});
        // Current status revisions36999689/36999932: self entries were removed
        // on4March2024 in favour of the Channel Bar. Target variants are separate.
        DRIVEN.put(BLOOD_SIPHON, new int[] { SIDE_BUFF, ROUTE_ABILITY });
        for (int entry : new int[] { NECROSIS, BONE_SHIELD })
            DRIVEN.put(entry, new int[] { SIDE_BUFF, ROUTE_NONE });
        for (int entry : new int[] { RESIDUAL_SOUL, SKELETON, ZOMBIE, GHOST, LIVING_DEATH,
                THREADS, DEATH_INVOCATION, DARKNESS, SPLIT_SOUL, LORD_OF_BONES, PHANTOM, SPECTRAL_SCYTHE })
            DRIVEN.put(entry, new int[] { SIDE_BUFF, ROUTE_DURATION });
        // Firemaking (26 Sep 2026 wiki pass): Bonfire Boost Active (struct 31989, 2794 "Bonfire Boost Active") and the
        // firelighter buff (6957). Script 11073 reads varc 4982 / 6561 for them and 4252 writes those same varcs.
        for (int entry : new int[] { BONFIRE_BOOST, FIRELIGHTER })
            DRIVEN.put(entry, new int[] { SIDE_BUFF, ROUTE_DURATION });
        // QUICKWINS: Powerburst potion cooldown (wiki Infobox Buff id 920, Debuff, timer).
        DRIVEN.put(Native950Powerbursts.COOLDOWN_STRUCT, new int[] { SIDE_DEBUFF, ROUTE_DURATION });
        // BOSSES10-VIS kezalam: Sanctum of Rebirth buffs - Divine Protection 50063 (stacks: 11077 reads varp 11774),
        // Recently Resurrected 50064 and Resurrection Sickness 50065 (timers: 4252 and 11073 share each var).
        DRIVEN.put(50063, new int[] { SIDE_BUFF, ROUTE_NONE }); DRIVEN.put(50064, new int[] { SIDE_BUFF, ROUTE_DURATION }); DRIVEN.put(50065, new int[] { SIDE_DEBUFF, ROUTE_DURATION });
        // Luck timers: CS4252 / CS11073 share varcs for structs33985 and34527.
        DRIVEN.put(33985, new int[] { SIDE_BUFF, ROUTE_DURATION });
        DRIVEN.put(34527, new int[] { SIDE_BUFF, ROUTE_DURATION });
        DRIVEN.put(45036, new int[] { SIDE_BUFF, ROUTE_DURATION }); // BOSSES10-VIS raksha: Inner power (11073 case -> varc 6869; stacks: 11077 case -> varp 9668)
    }
    private Native950BuffBar() { }

    private static final class State {
        final Channel owner;
        /** struct -> the tick count last published with it; absent means the entry is off. */
        final Map<Integer, Integer> shown = new LinkedHashMap<Integer, Integer>();
        final Map<Integer, Long> expiry = new LinkedHashMap<Integer, Long>();
        final Map<Integer, Integer> necromancyVars = new LinkedHashMap<Integer, Integer>();
        int stacks = -1;
        boolean mounted;
        boolean bonfire;
        State(Player p) { owner = p.getRealChannel(); }
    }
    private static State state(Player p) {
        Object s = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return s instanceof State ? (State) s : null;
    }
    private static boolean live(Player p, State s) {
        return s != null && p.isNative950() && p.isActive() && !p.hasFinished()
                && s.owner != null && s.owner == p.getRealChannel() && s.owner.isActive();
    }
    static void attach(Player p) { if (p != null && p.isNative950()) p.getTemporaryAttributtes().put(KEY, new State(p)); }
    static void close(Player p) { if (p != null) p.getTemporaryAttributtes().remove(KEY); }

    /** True for a struct this stream is allowed to publish; anything else is refused rather than guessed. */
    public static boolean driven(int struct) { return DRIVEN.containsKey(struct); }
    /** BOSSAUTH fronts: boss-driven structs that carry no param 8114 (default category 0). */
    private static final java.util.Set<Integer> DEFAULT_CATEGORY = java.util.Collections.synchronizedSet(new java.util.HashSet<Integer>());
    /**
     * BOSSAV av-telos: a boss presentation BUFF row (a pinned struct) becomes a driven entry. Its bar side (8109), countdown
     * flag (8112 -> ROUTE_DURATION, else ROUTE_NONE), sort keys (8114/8115) and name (2794) come from the struct itself and pass
     * the same checks {@link #verifyCacheBindings} applies to the fixed rows; a stack number (8110) is the struct's own 11077
     * case, written by the boss as an allow-listed VARBIT/VARP row.
     */
    static synchronized void driveBoss(int struct) {
        RS3GeneralRequirementMap buff = RS3GeneralRequirementMap.getMap(struct);
        if (buff == null || buff.getValues() == null) throw new IllegalStateException("950 boss buff struct " + struct + " is absent");
        if (!(buff.getValue(2794) instanceof String)) throw new IllegalStateException("950 boss buff struct " + struct + " has no name");
        // BOSSAUTH fronts: a struct with NO 8114 at all sorts in param 8114's verified default category 0, exactly like the fixed
        // EQUILIBRIUM / ASYLUM_SURGEON rows (Arch-Glacor's Freezing Blood 45584 is one); an explicit 8114 must still be > 0.
        boolean defaultCategory = buff.getValue(CATEGORY_PARAM) == null;
        if (!defaultCategory && param(buff, CATEGORY_PARAM) <= 0 || param(buff, PRIORITY_PARAM) <= 0) throw new IllegalStateException("950 boss buff struct " + struct + " has no sort keys");
        if (defaultCategory) DEFAULT_CATEGORY.add(struct);
        int side = buff.getValue(SIDE_PARAM) == null ? SIDE_BUFF : param(buff, SIDE_PARAM);
        if (side != SIDE_BUFF && side != SIDE_DEBUFF) throw new IllegalStateException("950 boss buff struct " + struct + " names no bar side");
        int[] row = { side, param(buff, TIMER_PARAM) == 1 ? ROUTE_DURATION : ROUTE_NONE };
        int[] old = DRIVEN.get(struct);
        if (old != null && (old[0] != row[0] || old[1] != row[1])) throw new IllegalStateException("950 buff struct " + struct + " is already driven differently");
        if (old == null) DRIVEN.put(struct, row);
    }
    public static int side(int struct) { int[] row = DRIVEN.get(struct); return row == null ? -1 : row[0]; }
    public static int route(int struct) { int[] row = DRIVEN.get(struct); return row == null ? -1 : row[1]; }
    /** The tick count last published for this entry, or -1 when it is not on the bar. */
    public static int shown(Player p, int struct) {
        State s = state(p);
        Integer ticks = s == null ? null : s.shown.get(struct);
        return ticks == null ? -1 : ticks.intValue();
    }
    /** The Bloodlust stack count last published to varp {@value #BLOODLUST_VARP}, or -1. */
    public static int stacks(Player p) { State s = state(p); return s == null ? -1 : s.stacks; }
    public static boolean mounted(Player p) {
        State s = state(p);
        return live(p, s) && s.mounted
                && p.getInterfaceManager().getInterfaceParentId(BUFF_INTERFACE) == ((ROOT << 16) | BUFF_ATTACH)
                && p.getInterfaceManager().getInterfaceParentId(DEBUFF_INTERFACE) == ((ROOT << 16) | DEBUFF_ATTACH);
    }

    /** After the HUD mount: both bars in their derived slots, with the wrappers shown and nothing on them. */
    public static void bootstrap(Player p) {
        State s = state(p);
        if (!live(p, s)) return;
        try {
            verifyCacheBindings();
            mount(p, s, BUFF_ATTACH, BUFF_WRAPPER, BUFF_INTERFACE);
            mount(p, s, DEBUFF_ATTACH, DEBUFF_WRAPPER, DEBUFF_INTERFACE);
            s.mounted = true;
            s.shown.clear();
            s.expiry.clear();
            s.necromancyVars.clear();
            s.stacks = -1;
            publishStacks(p, s, 0);
            Native950HunterBigGameBuffs.tick(p);
        } catch (RuntimeException refused) {
            System.out.println("[Valthyron952] Buff bar not mounted: " + refused);
        }
    }
    private static void mount(Player p, State s, int attach, int wrapper, int face) {
        s.owner.write(Native950Packets.openSub(ROOT, attach, face, true));
        p.getInterfaceManager().registerNativeOpen(face, ROOT, attach);
        s.owner.write(Native950Packets.hideInterface(ROOT, wrapper, false));
        s.owner.write(Native950Packets.hideInterface(ROOT, attach, false));
    }

    /**
     * Publishes one entry. {@code ticks} above zero also publishes its countdown through the route
     * this struct's own cache scripts provide; zero means "no countdown" (a stack buff). Republishing
     * the same entry with the same tick count sends nothing, so a per-tick refresh is free.
     */
    public static void show(Player p, int struct, int ticks) {
        State s = state(p);
        if (!live(p, s) || !s.mounted || !driven(struct)) return;
        Integer already = s.shown.get(struct);
        if (already != null && already.intValue() == ticks) return;
        int limit = struct == 43721 ? Integer.MAX_VALUE/CYCLES_PER_TICK : struct == SCRIMSHAW_ACTIVE ? 144000 : 30000; // up to 24 combined hours
        int bounded = ticks < 0 ? 0 : ticks > limit ? limit : ticks;
        if (bounded > 0) timer(p, s, struct, bounded);
        if (already == null) s.owner.write(Native950Packets.runClientScript(TOGGLE_SCRIPT, struct, 1));
        s.shown.put(struct, bounded);
    }
    /** Publish a server-clock expiry only when it changes; client scripts own the countdown. */
    public static void until(Player p, int struct, long expiry) {
        State s = state(p);
        if (!live(p, s) || !s.mounted || !driven(struct)) return;
        long remaining = expiry - Native950Abilities.clock(p);
        if (remaining <= 0) { clear(p, struct); return; }
        Long prior = s.expiry.get(struct);
        if (prior != null && prior.longValue() == expiry && s.shown.containsKey(struct)) return;
        int ticks = (int) Math.min(struct == 43721 ? Integer.MAX_VALUE/CYCLES_PER_TICK : struct == SCRIMSHAW_ACTIVE ? 144000 : 30000, remaining);
        // A changed deadline may have the same remaining duration after an extension/reset.
        if (s.shown.containsKey(struct)) { timer(p, s, struct, ticks); s.shown.put(struct, ticks); }
        else show(p, struct, ticks);
        s.expiry.put(struct, expiry);
    }
    /** These counts come from 11077 and the dynamic Living Death painter, not guessed sprites. */
    public static void necromancyCounts(Player p, int rage, int valour, int boneMode, boolean living) {
        State s = state(p);
        if (!live(p, s) || !s.mounted) return;
        necromancyVar(p, s, RAGE_VARP, Math.max(0, Math.min(25, rage)));
        necromancyVar(p, s, VALOUR_VARP, Math.max(0, Math.min(25, valour)));
        necromancyVar(p, s, BONE_MODE_VARP, boneMode == 1 ? 48326 : boneMode == 2 ? 48327 : 0);
        necromancyVar(p, s, LIVING_VARP, living ? 48324 : -1);
    }
    /** Native CS11077 reads these two player variables, independently of the chosen spell. */
    public static void magicCounts(Player p,int glacial,int bloodTithe) {
        State s=state(p);if(!live(p,s)||!s.mounted)return;
        necromancyVar(p,s,GLACIAL_VARP,Math.max(0,Math.min(5,glacial)));
        necromancyVar(p,s,BLOOD_TITHE_VARP,Math.max(0,Math.min(12,bloodTithe)));
    }
    /** Publishes the evidenced pending-heal input. Transfigure's unverified timer/icon stays off. */
    public static void transfigure(Player p,int pendingHealLifePoints) {
        State s=state(p);if(!live(p,s)||!s.mounted)return;
        necromancyVar(p,s,TRANSFIGURE_HEAL_VARP,Math.max(0,pendingHealLifePoints));
    }
    /** CS11077(44040) reads server varp9911 directly, in modern life points. */
    public static void animateDeadReduction(Player p,int lifePoints) {
        State s=state(p);if(!live(p,s))return;
        necromancyVar(p,s,ANIMATE_DEAD_REDUCTION_VARP,Math.max(0,lifePoints));
    }
    /** CS6570(14865) owns the spell's start/end stamps, separate from its untimed armed icon. */
    public static void disruptionCast(Player p){
        State s=state(p);if(!live(p,s)||!s.mounted)return;
        s.owner.write(Native950Packets.runClientScript(START_SCRIPT,DISRUPTION_SHIELD,0,100,1,1));
    }
    /** CS11077 reads these raw weapon counters, then the native painter derives their display. */
    public static void necromancyWeaponCounts(Player p,int spark,int reave) {
        State s=state(p);if(!live(p,s)||!s.mounted)return;
        necromancyVar(p,s,DEATH_SPARK_VARP,Math.max(0,Math.min(5,spark)));
        necromancyVar(p,s,SOUL_REAVE_VARP,Math.max(0,Math.min(4,reave)));
    }
    private static void necromancyVar(Player p, State s, int id, int value) {
        Integer old = s.necromancyVars.put(id, value);
        if (old != null && old.intValue() == value) return;
        p.getVarsManager().setVar(id, value);
        s.owner.write(Native950Packets.varp(id, value));
    }
    private static void timer(Player p, State s, int struct, int ticks) {
        switch (route(struct)) {
            case ROUTE_DURATION:
                s.owner.write(Native950Packets.runClientScript(DURATION_SCRIPT, struct, ticks));
                break;
            case ROUTE_ABILITY:
                // 6570(struct, start, end, setStart, setEnd): the case writes clock() and
                // clock() + (end-start)*30 into the ability's own pair, and the channel rows also
                // write the shared bar variable from their own 8884 x 8885 hit table.
                int cooldown=Native950ActionBar.nativeCooldown(p,struct);
                s.owner.write(Native950Packets.runClientScript(START_SCRIPT, struct, 0, cooldown<0?ticks:cooldown, Native950ActionBar.hasStarted(p,struct)?0:1, 1));
                break;
            case ROUTE_START_THEN_DERIVE:
                s.owner.write(Native950Packets.runClientScript(START_SCRIPT, struct, 0, 0, Native950ActionBar.hasStarted(p,struct)?0:1, 0));
                s.owner.write(Native950Packets.runClientScript(DERIVE_SCRIPT, struct, 0, ticks+Native950ActionBar.elapsed(p,struct)));
                break;
            default:
                break;
        }
    }
    /** Removes one entry; sending nothing when it is not on the bar. */
    public static void clear(Player p, int struct) {
        State s = state(p);
        if (!live(p, s)) return;
        s.expiry.remove(struct);
        if (s.shown.remove(struct) == null) return;
        s.owner.write(Native950Packets.runClientScript(TOGGLE_SCRIPT, struct, 0));
    }
    /** CS11077(3636) reads varbit1898; it belongs to the Revenge buff, not its ability row. */
    public static void revengeStacks(Player p,int stacks){State s=state(p);if(!live(p,s)||!s.mounted)return;
        int count=Math.max(0,Math.min(10,stacks));p.getVarsManager().setVarBit(1898,count);s.owner.write(Native950Packets.varbitSmall(1898,count));}
    /** BOSSES10-VIS kezalam: Divine Protection's stack count - 11077 case 50063 reads player varp 11774 (as Bloodlust's 12655). */
    public static void divineProtection(Player p, int stacks) {
        State s = state(p);
        if (!live(p, s) || !s.mounted) return;
        int value = stacks < 0 ? 0 : stacks > 255 ? 255 : stacks;
        s.owner.write(Native950Packets.varp(11774, value));   // written directly, like the other buff-bar varps
        if (value > 0) show(p, 50063, 0); else clear(p, 50063);
    }
    /** Wiki: spirit XP stacks are shown only while adding logs to a bonfire, and are not spent by hiding. */
    public static void fireSpiritStacks(Player p, boolean active) {
        State s = state(p);
        if (!live(p, s) || !s.mounted) return;
        s.bonfire = active;
        refreshFireSpiritStacks(p);
    }
    /** Refresh after collecting a spirit or consuming a log; collection away from a bonfire stays hidden. */
    public static void refreshFireSpiritStacks(Player p) {
        State s = state(p);
        if (!live(p, s) || !s.mounted) return;
        int ordinary = s.bonfire ? Native950FireSpirit.boostedLogs(p) : 0;
        int divine = s.bonfire ? Native950DivinationBuffs.divineLogs(p) : 0;
        // These variables are not general client settings: the paired stack-switch cases name them.
        necromancyVar(p, s, FIRE_SPIRIT_VARP, Math.max(0, ordinary));
        necromancyVar(p, s, DIVINE_FIRE_SPIRIT_VARP, Math.max(0, divine));
        if (ordinary > 0) show(p, FIRE_SPIRIT, 0); else clear(p, FIRE_SPIRIT);
        if (divine > 0) show(p, DIVINE_FIRE_SPIRIT, 0); else clear(p, DIVINE_FIRE_SPIRIT);
    }
    /** The Bloodlust stack count: varp {@value #BLOODLUST_VARP} plus the entry itself. */
    public static void bloodlust(Player p, int count) {
        State s = state(p);
        if (!live(p, s) || !s.mounted) return;
        publishStacks(p, s, count);
        if (count > 0) show(p, BLOODLUST, 0); else clear(p, BLOODLUST);
    }
    private static void publishStacks(Player p, State s, int count) {
        int value = count < 0 ? 0 : count > 255 ? 255 : count;
        if (s.stacks == value) return;
        s.stacks = value;
        p.getVarsManager().setVar(BLOODLUST_VARP, value);
        s.owner.write(Native950Packets.varp(BLOODLUST_VARP, value));
    }
    /** Death, logout and life signs: every entry this stream owns comes off the bar. */
    public static void reset(Player p) {
        State s = state(p);
        if (s == null) return;
        if (live(p, s) && s.mounted) {
            for (Integer struct : new java.util.ArrayList<Integer>(s.shown.keySet()))
                s.owner.write(Native950Packets.runClientScript(TOGGLE_SCRIPT, struct.intValue(), 0));
            publishStacks(p, s, 0);
            magicCounts(p,0,0);
            necromancyWeaponCounts(p,0,0);
            animateDeadReduction(p,0);
        }
        s.shown.clear();
        s.expiry.clear();
        s.necromancyVars.clear();
        s.bonfire = false;
    }

    // ------------------------------------------------------------------ cache identity

    /**
     * Re-derives both slots, both interfaces and every driven entry's own params from the cache and
     * re-hashes every pinned definition, so cache drift refuses the bars instead of drawing the
     * wrong thing somewhere else.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly())
            throw new IllegalStateException("The buff bar requires the paired 950 cache");
        if (verified == Cache.STORE) return;
        Native950QuestPinFile.verify("/native950/ranged-magic-buffs-950.properties");
        Native950QuestPinFile.verify("/native950/constitution-status-950.properties");
        Native950QuestPinFile.verify("/native950/fsoa-combat-950.properties");
        Native950QuestPinFile.verify("/native950/luck-potions-950.properties");
        Native950QuestPinFile.verify("/native950/ice-asylum-presentation-950.properties");
        Properties pins = new Properties();
        try (InputStream in = Native950BuffBar.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing 950 buff bar bindings " + PINS);
            pins.load(in);
        } catch (java.io.IOException failure) { throw new IllegalStateException(failure); }
        if (!"950".equals(pins.getProperty("revision"))) throw new IllegalStateException("buff bar bindings are not revision 950");
        int counted = 0;
        for (String key : pins.stringPropertyNames()) {
            int split = key.indexOf('.');
            if (split < 0) continue;
            byte[] raw = file(key.substring(0, split), key.substring(split + 1));
            if (raw == null || !pins.getProperty(key).equals(sha256(raw)))
                throw new IllegalStateException("Changed 950 buff bar definition " + key);
            counted++;
        }
        if (counted < BUFF_COMPONENTS + DEBUFF_COMPONENTS)
            throw new IllegalStateException("The 950 buff bar is missing pins: " + counted);
        slot(BUFF_KEY, BUFF_SLOT_STRUCT, "Buff Bar", BUFF_WRAPPER, BUFF_ATTACH);
        slot(DEBUFF_KEY, DEBUFF_SLOT_STRUCT, "Debuff Bar", DEBUFF_WRAPPER, DEBUFF_ATTACH);
        components(BUFF_INTERFACE, BUFF_COMPONENTS, BUFF_HEAD);
        components(DEBUFF_INTERFACE, DEBUFF_COMPONENTS, DEBUFF_HEAD);
        for (Map.Entry<Integer, int[]> entry : DRIVEN.entrySet()) {
            int struct = entry.getKey().intValue();
            RS3GeneralRequirementMap buff = RS3GeneralRequirementMap.getMap(struct);
            if (buff == null) throw new IllegalStateException("950 buff struct " + struct + " is absent");
            if ((struct == LIVING_DEATH && buff.getValue(SIDE_PARAM) == null ? SIDE_BUFF : param(buff, SIDE_PARAM)) != entry.getValue()[0])
                throw new IllegalStateException("950 buff struct " + struct + " changed bar side");
            // These two pinned native cooldowns use param8114's verified default category0.
            boolean defaultCategory=struct==EQUILIBRIUM||struct==ASYLUM_SURGEON||DEFAULT_CATEGORY.contains(struct); // BOSSAUTH fronts: + boss rows without 8114
            if ((defaultCategory?param(buff,CATEGORY_PARAM)!=0:param(buff, CATEGORY_PARAM)<=0) || param(buff, PRIORITY_PARAM) <= 0)
                throw new IllegalStateException("950 buff struct " + struct + " lost its sort keys");
            boolean timed = entry.getValue()[1] != ROUTE_NONE;
            if ((param(buff, TIMER_PARAM) == 1) != timed)
                throw new IllegalStateException("950 buff struct " + struct + " changed its countdown flag");
            if (!(buff.getValue(2794) instanceof String) && !(struct == LIVING_DEATH
                    && param(buff, 8116) == 1 && param(buff, 8118) == 1))
                throw new IllegalStateException("950 buff struct " + struct + " has no name");
        }
        // Bloodlust alone carries the stack flag, and 11077 reads it from an ordinary player varp.
        RS3GeneralRequirementMap bloodlust = RS3GeneralRequirementMap.getMap(BLOODLUST);
        if (param(bloodlust, STACK_PARAM) != 1 || !"Bloodlust".equals(bloodlust.getValue(2794)))
            throw new IllegalStateException("950 struct " + BLOODLUST + " is no longer the Bloodlust stack buff");
        int[] spirits = {FIRE_SPIRIT, DIVINE_FIRE_SPIRIT};
        String[] spiritNames = {"Fire spirit bonus XP", "Divine fire spirit bonus XP"};
        for (int i = 0; i < spirits.length; i++) {
            RS3GeneralRequirementMap spirit = RS3GeneralRequirementMap.getMap(spirits[i]);
            if (param(spirit, STACK_PARAM) != 1 || !spiritNames[i].equals(spirit.getValue(2794)))
                throw new IllegalStateException("Changed spirit XP stack buff " + spirits[i]);
            if (pins.getProperty("struct." + spirits[i]) == null)
                throw new IllegalStateException("Missing spirit XP buff pin " + spirits[i]);
        }
        RS3GeneralRequirementMap artificer = RS3GeneralRequirementMap.getMap(ARTIFICERS_MEASURE);
        if (param(artificer, STACK_PARAM) != 1 || !"Artificer's Measure".equals(artificer.getValue(2794))
                || pins.getProperty("struct." + ARTIFICERS_MEASURE) == null || pins.getProperty("varbit." + ARTIFICERS_STACK_VARBIT) == null)
            throw new IllegalStateException("Changed Artificer's Measure stack/timer binding");
        if (pins.getProperty("struct." + MEMORY_OVERFLOW) == null
                || !String.valueOf(RS3GeneralRequirementMap.getMap(MEMORY_OVERFLOW).getValue(2794)).startsWith("Memory Overflow -"))
            throw new IllegalStateException("Changed Memory Overflow timer binding");
        verified = Cache.STORE;
    }
    private static void slot(int key, int struct, String name, int wrapper, int attach) {
        RS3ClientScriptMap slots = RS3ClientScriptMap.getMap(SLOT_ENUM);
        Object resolved = slots == null ? null : slots.getValue(key);
        if (!(resolved instanceof Integer) || ((Integer) resolved).intValue() != struct)
            throw new IllegalStateException("950 enum " + SLOT_ENUM + " key " + key + " no longer resolves to struct " + struct);
        RS3GeneralRequirementMap slot = RS3GeneralRequirementMap.getMap(struct);
        if (slot == null || !name.equals(slot.getValue(NAME_PARAM))
                || !hash(slot.getValue(WRAPPER_PARAM), ROOT, wrapper) || !hash(slot.getValue(ATTACH_PARAM), ROOT, attach))
            throw new IllegalStateException("950 struct " + struct + " is no longer the " + name + " slot at " + ROOT + ":" + attach);
    }
    private static void components(int face, int count, int head) {
        if (Cache.STORE.getIndexes()[3].getLastFileId(face) + 1 != count)
            throw new IllegalStateException("950 interface " + face + " no longer has " + count + " components");
        if (Cache.STORE.getIndexes()[3].getFile(face, head) == null)
            throw new IllegalStateException("950 interface " + face + " has no head component " + head);
        if (Cache.STORE.getIndexes()[3].getFile(face, head + ENTRIES) == null)
            throw new IllegalStateException("950 interface " + face + " no longer has " + ENTRIES + " entry slots");
    }
    private static boolean hash(Object packed, int face, int component) {
        return packed instanceof Integer && ((Integer) packed).intValue() == ((face << 16) | component);
    }
    private static int param(RS3GeneralRequirementMap map, int key) {
        Object v = map == null ? null : map.getValue(key);
        return v instanceof Integer ? ((Integer) v).intValue() : 0;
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
        if ("script".equals(kind)) return Cache.STORE.getIndexes()[12].getFile(value, 0);
        if ("varbit".equals(kind)) return Cache.STORE.getIndexes()[2].getFile(69, value);
        throw new IllegalStateException("Unexpected buff bar binding kind " + kind);
    }
    private static String sha256(byte[] raw) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
