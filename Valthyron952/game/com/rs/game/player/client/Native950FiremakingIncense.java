package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS15 firemaking: burning incense sticks (the herbed sticks' cached backpack options "Light" and "Overload") and the
 * shared, read-only effect API every other skill and system queries.
 *
 * <h2>Rules (wiki <i>Incense sticks</i> #Timer, #Potency, #Multiple effects; <i>Transcript:Incense sticks</i>)</h2>
 * <ul>
 *   <li>"When initially lit, incense has a base timer of ten minutes. More incense can be lit at any time to add ten
 *   minutes per incense to the timer, capping at sixty minutes." - {@link #TICKS_PER_STICK} 1,000 ticks, {@link #MAX_TICKS}
 *   6,000.</li>
 *   <li>"When lit, incense begins at potency level 1. Every ten minutes, the potency increases by 1 up to a cap of potency
 *   level 4, multiplying the effect of the incense by the potency."</li>
 *   <li>"incense can be 'overloaded' via a right-click option. This consumes six incense and skips straight to potency
 *   level 4, but only provides ten minutes of the effect (which can be extended with more incense, as normal)."</li>
 *   <li>Limit by Firemaking level: 1 effect, 2 at 71, 3 at 95; "Attempting to activate any incense sticks beyond the
 *   player's max limit will prompt the player to choose which one they wish to override."</li>
 *   <li>"The effects from incense sticks are not cleared upon death." / "The timer does not decrease while logged out."
 *   The burn state is saved in this skill's paused-effects record (feature tag 181, {@link Native950FiremakingState}
 *   version 2) and counts down in game ticks, so offline time never consumes it.</li>
 *   <li>"It is possible to boost the level requirement for all stages of creating as well as lighting incense" - the
 *   current (boostable) level is checked against each stick's own cache level (param 2645).</li>
 *   <li>Transcript: lighting with over 50 minutes left asks "Use the incense sticks anyway?" after "Your burner is almost
 *   full and you won't receive the full benefits of extending that incense's timer." (Yes sets the timer to 60
 *   minutes); overloading at potency 4 says "Your burner is already at max potency."</li>
 *   <li>22 January 2024 patch: "Added a 15 second reminder that incense sticks will run out, in line with potion
 *   effects." - {@link #REMINDER_TICKS} 25 ticks.</li>
 *   <li>The incense burner "is automatically found on the tool belt" (Incense burner (tool belt)), so no burner item is
 *   required.</li>
 * </ul>
 *
 * <h2>Client presentation (all CACHE-PROVEN, pinned in firemaking-incense-950.properties)</h2>
 * Each herb has a buff-bar struct 6938-6955 (param 4677 = the stick, 2794 its name, 8110 = 1 stack flag, 8112 = 1
 * countdown). Its countdown is written by CS4252 into varc 6543-6560 (read back by CS11073) and its stack number - the
 * potency - is read by CS11077 from varbits 43692-43709 (the same varbits client helper CS3154 maps per burner type).
 *
 * <h2>Effects ({@code Template:Incense sticks effects}; the per-level value is cache struct param 5196 in tenths of a
 * percent, cross-checked here against the template and the CS6345 tooltip text)</h2>
 * Guam 10 % extra regular log; Tarromin 25 % bank ashes when a new fire is lit (wired in {@link Native950Firemaking});
 * Marrentill -12.5 % poison damage; Harralander +25 % run energy while resting; Ranarr +1 Prayer bonus; Toadflax 12.5 %
 * avoid an Agility failure; Spirit weed +10 % familiar special move point recovery; Irit -25 % poison damage (Marrentill
 * and Irit stack multiplicatively); Wergali 0.5 % auto string / feather; Avantoe 5 % auto-bait; Kwuarm +2.5 % weapon
 * poison damage; Bloodweed 2.5 % double bloodwood logs; Snapdragon +50 % stat restore; Cadantine 2.5 % no tree / material
 * cache depletion; Lantadyme +30 s to potion timers of 6 minutes or more; Dwarf weed 2 % bank gathered items / drops;
 * Torstol x1.005 XP gain per level (multiplicative: "Despite the in-game description and tooltip, torstol incense sticks
 * do not increase base XP gain"); Fellstalk x1.01 elite-creature spawn chance per level (compounding: 1 %, 2.01 %,
 * 3.03 %, 4.06 % - Fellstalk incense sticks#Effect).
 *
 * <h2>Stated approximations</h2>
 * (1) the override prompt is the native options dialogue with the active effects' names (the wiki shows an
 * "interface to override effects" whose wording is not transcribed; no dedicated interface text exists in the 950
 * cache) - {@code // APPROX (wiki silent)}; (2) overloading an already burning herb adds the overload's ten minutes to the
 * remaining time (capped at 60) - the wiki only says it "only provides ten minutes"; (3) the reminder and the low-level /
 * too-few-sticks wording are not transcribed; (4) no animation or sound is sent: no 950 sequence holds the burner or a
 * stick (scan of every sequence's hand items) - a LIMIT, not a fake.
 */
public final class Native950FiremakingIncense {
    /** Ten minutes of 600 ms ticks; one stick's worth and one potency step. */
    public static final int TICKS_PER_STICK = 1000, POTENCY_STEP_TICKS = 1000;
    /** Sixty-minute cap and the "over 50 minutes" confirmation threshold (Transcript:Incense sticks). */
    public static final int MAX_TICKS = 6000, CONFIRM_ABOVE_TICKS = 5000;
    public static final int MAX_POTENCY = 4, OVERLOAD_STICKS = 6;
    /** Fifteen seconds (22 January 2024 patch). */
    public static final int REMINDER_TICKS = 25;
    /** Firemaking levels for a second and third simultaneous effect (Incense sticks#Multiple effects). */
    public static final int SECOND_EFFECT_LEVEL = 71, THIRD_EFFECT_LEVEL = 95;
    private static final String PINS = "/native950/firemaking-incense-950.properties";
    private static final Object KEY = new Object();
    /** Rolls 0..9999 for every chance effect; an acceptance seam. */
    public static IntUnaryOperator rolls = com.rs.utils.Utils::random;

    /**
     * The 18 burner types in the client's own order (CS3152-3157 / CS6343 cases 1..18). {@code value} is the per-level
     * effect in the struct's own unit (tenths of a percent; Ranarr: Prayer bonus points; Lantadyme: seconds, see
     * {@link #LANTADYME_SECONDS_PER_LEVEL}).
     */
    public enum Herb {
        GUAM(47699, 6938, 43703, 100, "Guam"), TARROMIN(47700, 6939, 43704, 250, "Tarromin"),
        MARRENTILL(47701, 6940, 43692, 125, "Marrentill"), HARRALANDER(47702, 6941, 43693, 250, "Harralander"),
        RANARR(47703, 6942, 43694, 1, "Ranarr"), TOADFLAX(47704, 6943, 43705, 125, "Toadflax"),
        SPIRIT_WEED(47705, 6944, 43695, 100, "Spirit weed"), IRIT(47706, 6945, 43696, 250, "Irit"),
        WERGALI(47707, 6946, 43706, 5, "Wergali"), AVANTOE(47708, 6947, 43697, 50, "Avantoe"),
        KWUARM(47709, 6948, 43707, 25, "Kwuarm"), BLOODWEED(47710, 6949, 43708, 25, "Bloodweed"),
        SNAPDRAGON(47711, 6950, 43698, 500, "Snapdragon"), CADANTINE(47712, 6951, 43709, 25, "Cadantine"),
        LANTADYME(47713, 6952, 43699, 2, "Lantadyme"), DWARF_WEED(47714, 6953, 43700, 20, "Dwarf weed"),
        TORSTOL(47715, 6954, 43701, 5, "Torstol"), FELLSTALK(47716, 6955, 43702, 10, "Fellstalk");
        public final int stick, struct, potencyVarbit, value;
        public final String herb;
        Herb(int stick, int struct, int potencyVarbit, int value, String herb) {
            this.stick = stick; this.struct = struct; this.potencyVarbit = potencyVarbit; this.value = value; this.herb = herb;
        }
        /** Client burner type (CS6343: 1 = Guam .. 18 = Fellstalk). */
        public int burnerType() { return ordinal() + 1; }
        public static Herb forStick(int item) {
            for (Herb h : values()) if (h.stick == item) return h;
            return null;
        }
    }
    /** Lantadyme: "increases potion timers by 30 seconds, up to a maximum 2 minute increase" (Template). */
    public static final int LANTADYME_SECONDS_PER_LEVEL = 30;
    /** "Applies to potions with a duration of 6 minutes or more" (Template). */
    public static final int LANTADYME_MIN_POTION_TICKS = 600;

    private Native950FiremakingIncense() { }

    // ------------------------------------------------------------------ state

    /** One burning herb: remaining ticks, potency and the ticks spent at the current potency. */
    static final class Burn {
        int remaining, potency, potencyTicks;
        boolean reminded;
        Burn(int remaining, int potency, int potencyTicks) { this.remaining = remaining; this.potency = potency; this.potencyTicks = potencyTicks; }
    }
    static final class State {
        final EnumMap<Herb, Burn> burns = new EnumMap<Herb, Burn>(Herb.class);
        WorldTask task;
    }
    static State state(Player p) {
        Object s = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return s instanceof State ? (State) s : null;
    }
    private static State ensure(Player p) {
        State s = state(p);
        if (s == null) { s = new State(); p.getTemporaryAttributtes().put(KEY, s); }
        return s;
    }

    // ------------------------------------------------------------------ shared read-only API

    /** 0 when the herb is not burning, else 1..4. */
    public static int potency(Player p, Herb herb) {
        State s = state(p);
        Burn b = s == null || herb == null ? null : s.burns.get(herb);
        return b == null || b.remaining <= 0 ? 0 : b.potency;
    }
    public static boolean active(Player p, Herb herb) { return potency(p, herb) > 0; }
    /** Remaining burn time in ticks (0 when not burning). */
    public static int remainingTicks(Player p, Herb herb) {
        State s = state(p);
        Burn b = s == null || herb == null ? null : s.burns.get(herb);
        return b == null ? 0 : Math.max(0, b.remaining);
    }
    /** The herbs currently burning, in burner order. */
    public static List<Herb> burning(Player p) {
        List<Herb> out = new ArrayList<Herb>();
        State s = state(p);
        if (s != null) for (Map.Entry<Herb, Burn> e : s.burns.entrySet()) if (e.getValue().remaining > 0) out.add(e.getKey());
        return out;
    }
    /** Chance in basis points (0..10000) of a chance-type herb: potency x per-level tenths of a percent x 10. */
    public static int chanceBasisPoints(Player p, Herb herb) { return potency(p, herb) * herb.value * 10; }
    /** One roll for a chance-type herb; false (and no roll) when it is not burning. */
    public static boolean roll(Player p, Herb herb) {
        int chance = chanceBasisPoints(p, herb);
        return chance > 0 && Math.floorMod(rolls.applyAsInt(10000), 10000) < chance;
    }
    /** Woodcutting: "a 10% chance to get an additional log while woodcutting regular trees" per level. */
    public static boolean guamExtraLog(Player p) { return roll(p, Herb.GUAM); }
    /** Woodcutting: "a 2.5% chance to get double logs when cutting bloodwood trees" per level. */
    public static boolean bloodweedExtraLog(Player p) { return roll(p, Herb.BLOODWEED); }
    /** Woodcutting / Archaeology: "a 2.5% chance to not exhaust a tree or a material cache" per level. */
    public static boolean cadantineNoDeplete(Player p) { return roll(p, Herb.CADANTINE); }
    /** Agility: "a 12.5% chance to avoid failing an Agility obstacle" per level. */
    public static boolean toadflaxAvoidFail(Player p) { return roll(p, Herb.TOADFLAX); }
    /** Agility agent's name for {@link #toadflaxAvoidFail}: true when the roll saved the failure (nothing else is consumed). */
    public static boolean agilityFailureSaved(Player p) { return toadflaxAvoidFail(p); }
    /** Fletching: "a 0.5% chance to automatically string a bow ... or add feathers when fletching arrow shafts" per level. */
    public static boolean wergaliAutoFinish(Player p) { return roll(p, Herb.WERGALI); }
    /** Hunter: "a 5% chance to automatically bait Hunter traps" per level. */
    public static boolean avantoeAutoBait(Player p) { return roll(p, Herb.AVANTOE); }
    /** Gathering / drops: "a 2% chance to bank dropped or gathered items" per level. */
    public static boolean dwarfWeedBank(Player p) { return roll(p, Herb.DWARF_WEED); }
    /** Firemaking: "a 25% chance to automatically bank ashes gained from burning logs" per level (owned here). */
    public static boolean tarrominBankAshes(Player p) { return roll(p, Herb.TARROMIN); }
    /** Poison damage factor: Marrentill -12.5 % and Irit -25 % per level, multiplicative ("81.25%" example). */
    public static double poisonDamageFactor(Player p) {
        return (1 - potency(p, Herb.MARRENTILL) * Herb.MARRENTILL.value / 1000.0)
                * (1 - potency(p, Herb.IRIT) * Herb.IRIT.value / 1000.0);
    }
    /** Weapon poison damage factor: Kwuarm +2.5 % per level. */
    public static double weaponPoisonFactor(Player p) { return 1 + potency(p, Herb.KWUARM) * Herb.KWUARM.value / 1000.0; }
    /** Ranarr: "+1 Prayer bonus" per level. */
    public static int prayerBonus(Player p) { return potency(p, Herb.RANARR) * Herb.RANARR.value; }
    /** Harralander: run energy replenishment +25 % per level while resting. */
    public static double restRunEnergyFactor(Player p) { return 1 + potency(p, Herb.HARRALANDER) * Herb.HARRALANDER.value / 1000.0; }
    /** Snapdragon: "restores stats 50% faster" per level. */
    public static double statRestoreFactor(Player p) { return 1 + potency(p, Herb.SNAPDRAGON) * Herb.SNAPDRAGON.value / 1000.0; }
    /** Spirit weed: familiar special move point recovery +10 % per level. */
    public static double familiarPointsFactor(Player p) { return 1 + potency(p, Herb.SPIRIT_WEED) * Herb.SPIRIT_WEED.value / 1000.0; }
    /** Lantadyme: +30 s (50 ticks) per level to a potion whose base duration is 6 minutes or more. */
    public static int potionExtensionTicks(Player p, int baseTicks) {
        return baseTicks < LANTADYME_MIN_POTION_TICKS ? 0 : potency(p, Herb.LANTADYME) * LANTADYME_SECONDS_PER_LEVEL * 10 / 6;
    }
    /** Torstol: x1.005 per level on gained XP (multiplicative, not base XP). */
    public static double xpFactor(Player p) { return 1 + potency(p, Herb.TORSTOL) * Herb.TORSTOL.value / 1000.0; }
    /** Fellstalk: x1.01 per level on an elite creature's spawn chance, compounding. */
    public static double eliteSpawnFactor(Player p) { return Math.pow(1 + Herb.FELLSTALK.value / 1000.0, potency(p, Herb.FELLSTALK)); }

    // ------------------------------------------------------------------ item options

    /** The herbed sticks' cached "Light" and "Overload" backpack options. */
    public static boolean handles(int itemId, String option) {
        return ("Light".equalsIgnoreCase(option) || "Overload".equalsIgnoreCase(option)) && Herb.forStick(itemId) != null && available();
    }
    /** Effects allowed at once: 1, 2 from Firemaking 71, 3 from 95 (boostable, like lighting itself). */
    public static int limit(Player p) {
        int level = p.getSkills().getLevel(Skills.FIREMAKING);
        return level >= THIRD_EFFECT_LEVEL ? 3 : level >= SECOND_EFFECT_LEVEL ? 2 : 1;
    }
    /** The stick's own Firemaking level (cache param 2645): "requiring level N Firemaking to create and use". */
    public static int level(Herb herb) { return ItemDefinitions.getItemDefinitions(herb.stick).getCSOpcode(2645, 1); }

    public static boolean item(Player p, int slot, int itemId, String option) {
        Herb herb = Herb.forStick(itemId);
        if (p == null || !p.isNative950() || herb == null || !available()) return false;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return true;
        boolean overload = "Overload".equalsIgnoreCase(option);
        if (p.getSkills().getLevel(Skills.FIREMAKING) < level(herb)) {
            // APPROX (wiki silent): the low-level refusal is not transcribed.
            p.getPackets().sendGameMessage("You need a Firemaking level of " + level(herb) + " to burn these incense sticks.");
            return true;
        }
        if (overload) {
            if (potency(p, herb) >= MAX_POTENCY) { p.getPackets().sendGameMessage("Your burner is already at max potency."); return true; }
            if (held.getAmount() < OVERLOAD_STICKS) {
                // APPROX (wiki silent): "This consumes six incense" - the shortfall wording is not transcribed.
                p.getPackets().sendGameMessage("You need " + OVERLOAD_STICKS + " incense sticks to overload them.");
                return true;
            }
        }
        if (!active(p, herb) && burning(p).size() >= limit(p)) {
            p.getDialogueManager().startDialogue(new OverrideDialogue(slot, held, herb, overload));
            return true;
        }
        if (!overload && remainingTicks(p, herb) > CONFIRM_ABOVE_TICKS) {
            p.getDialogueManager().startDialogue(new FullBurnerDialogue(slot, held, herb));
            return true;
        }
        apply(p, slot, held, herb, overload, null);
        return true;
    }

    /** Consumes the stick(s) from the exact slot, then changes the burn; nothing changes if the slot moved. */
    static boolean apply(Player p, int slot, Item held, Herb herb, boolean overload, Herb replaced) {
        Item now = p.getInventory().getItem(slot);
        if (now != held || now.getId() != herb.stick) return false;
        boolean league = Native950LeagueRelics.superheated(p) && !overload;
        int amount = overload ? OVERLOAD_STICKS : 1;
        if (!Native950Skilling.exchangeSlot(p, slot, herb.stick, amount, new Item[0])) return false;
        State s = ensure(p);
        if (replaced != null) remove(p, s, replaced);
        Burn b = s.burns.get(herb);
        if (b == null || b.remaining <= 0) {
            b = new Burn(league ? MAX_TICKS : TICKS_PER_STICK, overload || league ? MAX_POTENCY : 1, 0);
            s.burns.put(herb, b);
        } else if (overload) {
            b.potency = MAX_POTENCY; b.potencyTicks = 0;
            b.remaining = Math.min(MAX_TICKS, b.remaining + TICKS_PER_STICK); // APPROX (wiki silent): see class doc (2).
        } else if (league) {
            b.potency = MAX_POTENCY; b.potencyTicks = 0; b.remaining = MAX_TICKS;
        } else b.remaining = Math.min(MAX_TICKS, b.remaining + TICKS_PER_STICK);
        b.reminded = false;
        publish(p, herb, b);
        startTicking(p, s);
        return true;
    }
    /** Transcript Yes: "(The incense buff timer is set to 60 minutes.)" */
    static boolean fill(Player p, int slot, Item held, Herb herb) {
        Item now = p.getInventory().getItem(slot);
        if (now != held || now.getId() != herb.stick || !active(p, herb)) return false;
        if (!Native950Skilling.exchangeSlot(p, slot, herb.stick, 1, new Item[0])) return false;
        State s = ensure(p);
        Burn b = s.burns.get(herb);
        b.remaining = MAX_TICKS; b.reminded = false;
        publish(p, herb, b);
        startTicking(p, s);
        return true;
    }
    private static void remove(Player p, State s, Herb herb) {
        s.burns.remove(herb);
        Native950BuffBar.clear(p, herb.struct);
        potencyVarbit(p, herb, 0);
    }

    // ------------------------------------------------------------------ ticking

    private static void startTicking(final Player p, final State s) {
        if (s.task != null && !s.task.isCancelled()) return;
        s.task = new WorldTask() {
            @Override public void run() {
                if (state(p) != s || !p.isActive() || p.hasFinished()) { stop(); return; }
                tick(p, s);
                if (s.burns.isEmpty()) { s.task = null; stop(); }
            }
        };
        WorldTasksManager.schedule(s.task, 0, 0);
    }
    /** One game tick of every burning herb. */
    static void tick(Player p, State s) {
        for (Herb herb : new ArrayList<Herb>(s.burns.keySet())) {
            Burn b = s.burns.get(herb);
            b.remaining--;
            if (b.remaining <= 0) { remove(p, s, herb); continue; }
            if (b.potency < MAX_POTENCY && ++b.potencyTicks >= POTENCY_STEP_TICKS) {
                b.potency++; b.potencyTicks = 0;
                potencyVarbit(p, herb, b.potency);
            }
            if (b.remaining == REMINDER_TICKS && !b.reminded) {
                b.reminded = true;
                // APPROX (wiki silent): the reminder exists (22 Jan 2024 patch); its wording is not transcribed.
                p.getPackets().sendGameMessage("<col=EB2F2F>Your " + herb.herb.toLowerCase() + " incense is about to burn out.");
            }
        }
    }

    // ------------------------------------------------------------------ presentation

    private static void publish(Player p, Herb herb, Burn b) {
        if (!drive()) return;
        Native950BuffBar.show(p, herb.struct, b.remaining);
        potencyVarbit(p, herb, b.potency);
    }
    private static void potencyVarbit(Player p, Herb herb, int potency) {
        if (p == null || !p.isNative950()) return;
        try { p.getVarsManager().setVarBit(herb.potencyVarbit, potency); } catch (RuntimeException absent) { return; }
        Channel channel = p.getRealChannel();
        if (channel != null && channel.isActive()) channel.write(Native950Packets.varbitSmall(herb.potencyVarbit, potency));
    }
    /** Makes the 18 incense structs driven buff-bar entries; their side, countdown flag and sort keys come from the struct. */
    private static synchronized boolean drive() {
        try {
            verifyCacheBindings();
            for (Herb h : Herb.values()) if (!Native950BuffBar.driven(h.struct)) Native950BuffBar.driveBoss(h.struct);
            return true;
        } catch (RuntimeException refused) {
            System.out.println("[Valthyron952] Incense buff entries refused: " + refused);
            return false;
        }
    }

    // ------------------------------------------------------------------ save / login / death

    /** Saved bytes appended to {@link Native950FiremakingState} version 2: count, then herb, remaining, potency, potencyTicks. */
    static byte[] encode(Player p) {
        State s = state(p);
        List<Herb> herbs = burning(p);
        ByteBuffer out = ByteBuffer.allocate(1 + herbs.size() * 6);
        out.put((byte) herbs.size());
        for (Herb h : herbs) {
            Burn b = s.burns.get(h);
            out.put((byte) h.burnerType()).putShort((short) Math.min(MAX_TICKS, b.remaining)).put((byte) b.potency)
                    .putShort((short) Math.min(POTENCY_STEP_TICKS - 1, b.potencyTicks));
        }
        return out.array();
    }
    /** Strict check of the appended block (length, ranges, no duplicates). */
    static boolean valid(byte[] data, int offset) {
        if (data == null || offset >= data.length) return false;
        int count = data[offset] & 255;
        if (count > Herb.values().length || data.length != offset + 1 + count * 6) return false;
        boolean[] seen = new boolean[Herb.values().length + 1];
        ByteBuffer in = ByteBuffer.wrap(data, offset + 1, count * 6);
        for (int i = 0; i < count; i++) {
            int type = in.get() & 255, remaining = in.getShort(), potency = in.get() & 255, steps = in.getShort();
            if (type < 1 || type > Herb.values().length || seen[type] || remaining < 1 || remaining > MAX_TICKS
                    || potency < 1 || potency > MAX_POTENCY || steps < 0 || steps >= POTENCY_STEP_TICKS) return false;
            seen[type] = true;
        }
        return true;
    }
    /** Packet-free restore (login and the death reset); {@link #pushRestored} publishes once the HUD exists. */
    static void restore(Player p, byte[] data, int offset) {
        if (p == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        if (!valid(data, offset)) return;
        int count = data[offset] & 255;
        if (count == 0) return;
        State s = ensure(p);
        ByteBuffer in = ByteBuffer.wrap(data, offset + 1, count * 6);
        for (int i = 0; i < count; i++) {
            Herb h = Herb.values()[(in.get() & 255) - 1];
            s.burns.put(h, new Burn(in.getShort(), in.get() & 255, in.getShort()));
        }
    }
    /** Republishes every burning herb on the mounted buff bar and resumes the countdown (next tick, after the HUD mount). */
    public static void pushRestored(final Player p) {
        final State s = state(p);
        if (s == null || s.burns.isEmpty()) return;
        s.task = null;
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (state(p) != s || !p.isActive() || p.hasFinished()) return;
                for (Map.Entry<Herb, Burn> e : s.burns.entrySet()) publish(p, e.getKey(), e.getValue());
                startTicking(p, s);
            }
        });
    }
    /** Test and dev seam. */
    public static void forget(Player p) {
        State s = state(p);
        if (s == null) return;
        for (Herb h : new ArrayList<Herb>(s.burns.keySet())) remove(p, s, h);
        if (s.task != null) s.task.stop();
        p.getTemporaryAttributtes().remove(KEY);
    }

    // ------------------------------------------------------------------ dialogues

    /** Base for both prompts: they act on the exact stick stack that was clicked, by the same channel and controller. */
    private abstract static class StickDialogue extends Dialogue {
        final int slot; final Item held; final Herb herb;
        Channel owner; Object controller;
        StickDialogue(int slot, Item held, Herb herb) { this.slot = slot; this.held = held; this.herb = herb; }
        void bind() { owner = player.getRealChannel(); controller = player.getControlerManager().getControler(); }
        boolean alive() {
            return player.getDialogueManager().getDialogue() == this && player.isActive() && !player.hasFinished()
                    && !player.isDead() && !player.isLocked() && owner == player.getRealChannel()
                    && controller == player.getControlerManager().getControler() && player.getInventory().getItem(slot) == held;
        }
        void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }
        @Override public void finish() { }
    }
    /** Transcript:Incense sticks "Light": over 50 minutes left. */
    static final class FullBurnerDialogue extends StickDialogue {
        FullBurnerDialogue(int slot, Item held, Herb herb) { super(slot, held, herb); }
        @Override public void start() {
            bind();
            if (!alive()) { closeOwned(); return; }
            stage = 0;
            Native950QuestPresentation.itemDialogue(player, herb.stick, "Your burner is almost full and you won't receive the full benefits of extending that incense's timer.");
        }
        @Override public void run(int interfaceId, int componentId) {
            if (!alive()) { closeOwned(); return; }
            if (stage == 0) { stage = 1; sendOptionsDialogue("Use the incense sticks anyway?", "Yes", "No"); return; }
            if (interfaceId != 1188 || (componentId != OPTION_1 && componentId != OPTION_2)) return;
            if (componentId == OPTION_1) fill(player, slot, held, herb);
            closeOwned();
        }
    }
    /** "prompt the player to choose which one they wish to override" (Incense sticks#Multiple effects). */
    static final class OverrideDialogue extends StickDialogue {
        final boolean overload;
        List<Herb> choices;
        OverrideDialogue(int slot, Item held, Herb herb, boolean overload) { super(slot, held, herb); this.overload = overload; }
        @Override public void start() {
            bind();
            choices = burning(player);
            if (!alive() || choices.isEmpty()) { closeOwned(); return; }
            String[] options = new String[Math.min(4, choices.size() + 1)];
            for (int i = 0; i < options.length - 1; i++) options[i] = "Override " + choices.get(i).herb.toLowerCase() + " incense";
            options[options.length - 1] = "Cancel";
            // APPROX (wiki silent): the override interface's title is not transcribed.
            sendOptionsDialogue("Choose an incense effect to override", options);
        }
        @Override public void run(int interfaceId, int componentId) {
            if (!alive()) { closeOwned(); return; }
            if (interfaceId != 1188) return;
            int index = componentToOption(componentId) - 1;
            if (index >= 0 && index < choices.size() && index < 3 && active(player, choices.get(index)) && !active(player, herb))
                apply(player, slot, held, herb, overload, choices.get(index));
            closeOwned();
        }
    }

    // ------------------------------------------------------------------ cache identity

    private static Object verifiedStore;
    /** True while every pinned identity of this system matches the running cache. */
    public static boolean available() {
        try { verifyCacheBindings(); return true; } catch (RuntimeException refused) { return false; }
    }
    /**
     * Pins (SHA-256) plus the meaning of every id: the stick's options and level, the struct's stick/name/flags and
     * per-level value (param 5196, cross-checked with Template:Incense sticks effects), and the herb order of the
     * client's burner types.
     */
    public static synchronized void verifyCacheBindings() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("Incense requires the paired 950 cache");
        if (verifiedStore == Cache.STORE) return;
        Native950QuestPinFile.verify(PINS);
        for (Herb h : Herb.values()) {
            ItemDefinitions stick = ItemDefinitions.getItemDefinitions(h.stick);
            if (stick == null || !(h.herb + " incense sticks").equals(stick.getName()) || !stick.isStackable()
                    || stick.inventoryOptions == null || !"Light".equals(stick.inventoryOptions[0]) || !"Overload".equals(stick.inventoryOptions[1]))
                throw new IllegalStateException("Incense stick identity changed: " + h);
            RS3GeneralRequirementMap struct = RS3GeneralRequirementMap.getMap(h.struct);
            if (struct == null || struct.getIntValue(4677) != h.stick || !(h.herb + " Incense:").equals(struct.getValue(2794))
                    || struct.getIntValue(8110) != 1 || struct.getIntValue(8112) != 1 || struct.getIntValue(8109) != 0
                    || (h != Herb.LANTADYME && struct.getIntValue(5196) != h.value))
                throw new IllegalStateException("Incense buff struct changed: " + h.struct);
        }
        verifiedStore = Cache.STORE;
    }
}
