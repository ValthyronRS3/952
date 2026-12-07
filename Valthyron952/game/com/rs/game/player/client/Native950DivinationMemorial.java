package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS11P2 divination: the Memorial to Guthix Distraction and Diversion (RS3 wiki "Memorial to Guthix", "Engram",
 * "Template:Engram benefits and charging", "Memory strand", "Orla Fairweather", "Fountain of energy", "Echo plinth",
 * "Guthixian butterfly", "Memory-storage bot (Aagi)", "Memory-storage bot (Seren)", all fetched 29 Sep 2026).
 *
 * <p>What is implemented, with the wiki value it follows:
 * <ul>
 *   <li><b>Site</b>: Orla Fairweather (npc 23784, "Talk to" / "Give memory strands", wiki pin 2289,3554), the twelve echo
 *       plinths (npc 23937 "Check", the twelve wiki pins) and the fountain of energy (multiloc 106252 at 2268,3553, varbit
 *       34752: children 106254 "Investigate" before, 106253 "Direct / Prestige / Unlock-Selection" after).</li>
 *   <li><b>Tutorial</b> (Memorial to Guthix#Tutorial): Orla gives 80 memory strands and the Naragi engram; charge it with
 *       500 pale energy and return; check an empty echo plinth; check the echo; return; investigate the butterfly statue;
 *       activate Harmony of Naragun at the fountain; return to Orla. Completing it lets you collect engrams.</li>
 *   <li><b>Engrams</b>: the twelve map multilocs (106297..106330, varbits 34740..34751, child 1 "Collect") at the wiki
 *       pins, checked against the 2721 map; items 39462..39473 and charged 39474..39485; "Check" shows the cost and
 *       charges; "Teleport" to the memorial (the fountain after the first prestige). Collecting an engram the first time in
 *       a prestige spawns a Guthixian butterfly (npc 23917).</li>
 *   <li><b>Charging</b> (Memorial to Guthix#Charging): strands and energy per engram, 140% the second time, 180% after.</li>
 *   <li><b>Hand-in</b>: Orla takes charged engrams, adds the echo and pays Divination XP (68,769.1 at 99 - see
 *       {@link #engramXp}); the first hand-in of each engram unlocks its buff and unlocks the selection.</li>
 *   <li><b>Buffs</b> (Memorial to Guthix#Buffs, #Prestige): chosen with "Direct"; 1 active after the first echo, 2/3/4 after
 *       prestige 1/2/3+, +1 with the Aagi bot (max 5). Locked until the weekly reset (Wednesday 00:00 UTC) unless an echo is
 *       added for the first time, the player prestiges, or 1,000 strands are spent on "Unlock-Selection".</li>
 *   <li><b>Prestige</b>: all twelve echoes in; the echoes clear, buffs stay unlocked/active; Divination XP (40,512 at 99);
 *       a Guthixian butterfly; costs rise as above; strand gathering rises.</li>
 *   <li><b>Memory strands</b> (Memory strand#Gathering): from Divination experience outside Daemonheim, once per minute
 *       with a 20% chance, 17-31 strands, the upper limit +4 per prestige except the fourth (47 at 5+), +5 on both limits
 *       with the Seren bot perk in the Hall of Memories. Kept in the currency pouch balance (cap 10,000, wiki messages).
 *       Orla's rewards: 1,000 on first completion (before prestiging), 1,000 at 99, 120 and 200M after one prestige;
 *       "Give memory strands" after the first prestige: 1,000 strands = a medium XP lamp.</li>
 *   <li><b>Guthixian butterflies</b> (Guthixian butterfly#Experience): XP in the lowest-experience skill, 6/16/22 x level
 *       (&lt;30 / 30-79 / 80+), half for Invention; the all-99 rule; Orla toggles the XP off.</li>
 * </ul>
 * Save: feature tag 157 (divination range 155-159), versioned, bounded; a corrupt payload is dropped alone.
 */
public final class Native950DivinationMemorial {
    private Native950DivinationMemorial() { }

    // ------------------------------------------------------------------ cache identities (verify())
    public static final int ORLA = 23784, ECHO_PLINTH = 23937, BUTTERFLY = 23917, STRAND = 39486;
    public static final int FOUNTAIN = 106252, FOUNTAIN_ACTIVE = 106253, FOUNTAIN_BEFORE = 106254, FOUNTAIN_VARBIT = 34752;
    /** Varbit 34752 value 5 selects child 106253 (Direct / Prestige / Unlock-Selection); 0-4 select 106254 (Investigate). */
    public static final int FOUNTAIN_ACTIVE_VALUE = 5;
    public static final int MEMORIAL_REGION = (35 << 8) | 55;
    public static final WorldTile ORLA_TILE = new WorldTile(2289, 3554, 0), FOUNTAIN_ARRIVAL = new WorldTile(2266, 3553, 0);
    /** Echo plinth wiki pins (Echo plinth infobox map). */
    public static final int[][] PLINTHS = {{2261, 3552}, {2261, 3555}, {2269, 3544}, {2269, 3563}, {2271, 3550}, {2271, 3557},
            {2273, 3543}, {2273, 3564}, {2274, 3550}, {2274, 3557}, {2277, 3544}, {2277, 3563}};

    /** The twelve engrams in the wiki's energy order; ordinal = save bit. */
    public enum Engram {
        NARAGI("Naragi", "Harmony of Naragun", 39462, 39474, 106297, 34740, 1993, 6007, 2, 29313, "Pale", 500, 80, 1, 23938),
        ELDER_SWORD("Elder Sword", "Time-worn Memories", 39463, 39475, 106300, 34741, 2676, 2648, 0, 29314, "Flickering", 400, 100, 10, 23941),
        SWORD_OF_EDICTS("Sword of Edicts", "Decree of Mortality", 39471, 39483, 106324, 34749, 3144, 3710, 0, 29315, "Bright", 450, 120, 20, 23965),
        GUARDIANS_OF_GUTHIX("Guardians of Guthix", "Guardian of Life", 39472, 39484, 106327, 34750, 3242, 9499, 2, 29316, "Glowing", 500, 140, 30, 23968),
        WORLD_GATE("World Gate", "Ethereal Connection", 39466, 39478, 106309, 34744, 2376, 3374, 0, 29317, "Sparkling", 400, 160, 40, 23950),
        DRUID("Druid", "Shared Knowledge", 39467, 39479, 106312, 34745, 2923, 3480, 0, 29318, "Gleaming", 350, 180, 50, 23953),
        BALANCE_ELEMENTAL("Balance Elemental", "Abyssal Transit", 39473, 39485, 106330, 34751, 3038, 3399, 0, 29319, "Vibrant", 500, 200, 60, 23971),
        SHEEP("Sheep", "Wisp Herder", 39469, 39481, 106318, 34747, 3203, 3292, 0, 29320, "Lustrous", 300, 220, 70, 23959),
        TIME("Time", "Sempiternal Souvenirs", 39470, 39482, 106321, 34748, 2555, 3440, 0, 29321, "Brilliant", 250, 240, 80, 23962),
        FAIRY("Fairy", "Fairy Fire", 39464, 39476, 106303, 34742, 2438, 4444, 0, 29322, "Radiant", 300, 260, 85, 23944),
        GNOME("Gnome", "Argento's Kindness", 39465, 39477, 106306, 34743, 2530, 3148, 0, 29323, "Luminous", 250, 280, 90, 23947),
        STONE_OF_JAS("Stone of Jas", "Stored Power", 39468, 39480, 106315, 34746, 1699, 5606, 0, 29324, "Incandescent", 150, 300, 95, 23956);

        public final String name, buff, energyName; public final int item, charged, object, varbit, x, y, plane, energy, baseEnergy, baseStrands, level, echoNpc;
        Engram(String name, String buff, int item, int charged, int object, int varbit, int x, int y, int plane, int energy, String energyName,
               int baseEnergy, int baseStrands, int level, int echoNpc) {
            this.name = name; this.buff = buff; this.item = item; this.charged = charged; this.object = object; this.varbit = varbit;
            this.x = x; this.y = y; this.plane = plane; this.energy = energy; this.energyName = energyName; this.baseEnergy = baseEnergy;
            this.baseStrands = baseStrands; this.level = level; this.echoNpc = echoNpc;
        }
        public int bit() { return 1 << ordinal(); }
        /** Wiki "Cost by prestige": the first charge x1, the second x1.4, every later one x1.8 (values are exact integers). */
        public int energyCost(int prestige) { return scaled(baseEnergy, prestige); }
        public int strandCost(int prestige) { return scaled(baseStrands, prestige); }
        static int scaled(int base, int prestige) { return prestige <= 0 ? base : prestige == 1 ? base * 14 / 10 : base * 18 / 10; }
        public static Engram ofItem(int id) { for (Engram e : values()) if (e.item == id || e.charged == id) return e; return null; }
        public static Engram ofObject(int id) { for (Engram e : values()) if (e.object == id) return e; return null; }
    }
    public static final int ALL_ECHOES = (1 << 12) - 1;

    // ------------------------------------------------------------------ numbers (wiki)
    /** "Upon handing in a charged engram, players receive up to 68,769.1 experience in Divination at level 99." */
    public static final double ENGRAM_XP_99 = 68769.1;
    /** "Each Prestige itself gives another 40,512 experience" (at 99). */
    public static final double PRESTIGE_XP_99 = 40512;
    public static final int TUTORIAL_STRANDS = 80, REWARD_STRANDS = 1000, UNLOCK_COST = 1000, STRAND_BATCH = 1000, POUCH_CAP = 10000;
    public static final int MAX_BUFFS = 5, MAX_PRESTIGE = 250;
    /** "strands can be obtained once per minute in batches of 17-31 strands at a time with a 20% chance". */
    public static final long STRAND_INTERVAL_MS = 60_000L;
    public static final double STRAND_CHANCE = 0.20;
    public static final int STRAND_MIN = 17, STRAND_MAX = 31, SEREN_BONUS = 5;
    /** 200,000,000 XP; virtual 120 = 104,273,167 XP (Orla Fairweather). */
    public static final double XP_120 = 104_273_167, XP_200M = 200_000_000;
    /** APPROX (wiki silent: "Butterflies only last a short time"): 60 seconds. */
    public static final int BUTTERFLY_TICKS = 100;

    // ------------------------------------------------------------------ tutorial stages (Memorial to Guthix#Tutorial)
    public static final int T_NONE = 0, T_CHARGE = 1, T_PLINTH = 2, T_ECHO = 3, T_RETURN_ECHO = 4, T_STATUE = 5, T_FOUNTAIN = 6,
            T_RETURN_BUFF = 7, T_DONE = 8;

    // ------------------------------------------------------------------ test seams
    static DoubleSupplier random = () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble();
    static LongSupplier clock = Utils::currentTimeMillis;

    // ------------------------------------------------------------------ persisted state (tag 157)
    public static final int TAG = 157, VERSION = 2, MAX_BYTES = 64;
    private static final String KEY = "native950.divination.memorial";

    public static final class State {
        public int tutorial, prestige;
        /** Echoes handed in during the current prestige (bit per Engram). */
        public int echoes;
        /** Engrams picked up this prestige (the butterfly is spawned only the first time). */
        public int collected;
        /** Buffs unlocked forever (first hand-in of each engram) and buffs active now. */
        public int unlocked, active;
        /** Plinth index (0-11) -> engram ordinal + 1, 4 bits each; 0 = empty. */
        public long plinths;
        /** Two bits per display: blue0, green1, gold2; native colour variants. */
        public int colours;
        /** Weekly-reset index the selection is locked for; -1 = free. */
        public int lockWeek = -1;
        /** Currency pouch memory strands. */
        public int pouch;
        /** bit0 completion reward, bit1 level 99, bit2 level 120, bit3 200M; bit4 butterfly XP off. */
        public int flags;
        public byte[] encode() {
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(b);
                out.writeByte(VERSION); out.writeByte(tutorial); out.writeShort(prestige); out.writeShort(echoes); out.writeShort(collected);
                out.writeShort(unlocked); out.writeShort(active); out.writeLong(plinths); out.writeInt(lockWeek); out.writeInt(pouch); out.writeByte(flags); out.writeInt(colours);
                return b.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        public static State decode(byte[] bytes) throws IOException {
            if (bytes == null || bytes.length < 1 || bytes.length > MAX_BYTES) throw new IOException("Memorial to Guthix state length");
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
            int version = in.readUnsignedByte();
            if (version != 1 && version != VERSION) throw new IOException("Memorial to Guthix state version");
            State s = new State();
            s.tutorial = in.readUnsignedByte(); s.prestige = in.readUnsignedShort(); s.echoes = in.readUnsignedShort(); s.collected = in.readUnsignedShort();
            s.unlocked = in.readUnsignedShort(); s.active = in.readUnsignedShort(); s.plinths = in.readLong(); s.lockWeek = in.readInt();
            s.pouch = in.readInt(); s.flags = in.readUnsignedByte();
            if (version >= 2) s.colours = in.readInt();
            else for (int i = 0; i < 12; i++) if (((s.plinths >>> (4*i)) & 15) > 0) s.colours |= Math.min(2,s.prestige) << (2*i);
            if (s.tutorial > T_DONE || s.prestige > MAX_PRESTIGE || (s.echoes & ~ALL_ECHOES) != 0 || (s.collected & ~ALL_ECHOES) != 0
                    || (s.unlocked & ~ALL_ECHOES) != 0 || (s.active & ~s.unlocked) != 0 || Integer.bitCount(s.active) > MAX_BUFFS
                    || s.pouch < 0 || s.pouch > POUCH_CAP || s.lockWeek < -1 || (s.flags & ~31) != 0 || (s.plinths >>> 48) != 0 || (s.colours >>> 24) != 0)
                throw new IOException("Memorial to Guthix state range");
            for (int i = 0; i < 12; i++) if (((s.plinths >>> (4 * i)) & 15) > 12) throw new IOException("Memorial to Guthix plinth");
            for (int i = 0; i < 12; i++) if (((s.colours >>> (2*i)) & 3) > 2) throw new IOException("Memorial echo colour");
            if (in.available() != 0) throw new IOException("Memorial to Guthix trailing state");
            return s;
        }
    }
    public static boolean validSaved(byte[] data) { try { State.decode(data); return true; } catch (IOException bad) { return false; } }
    public static State state(Player p) {
        Object cached = p.getTemporaryAttributtes().get(KEY);
        if (cached instanceof State) return (State) cached;
        State s;
        try { byte[] bytes = Native950FeatureState.stored(p).get(TAG); s = bytes == null ? new State() : State.decode(bytes); }
        catch (IOException corrupt) { s = new State(); }
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    static void save(Player p, State s) {
        p.getTemporaryAttributtes().put(KEY, s); Native950FeatureState.put(p, TAG, s.encode());
        p.getTemporaryAttributtes().remove(VARS_SENT);
        publishStrands(p, s); // SKILLS15 divination
    }
    /** SKILLS15 divination: Memory strand "Up to 10,000 memory strands can be kept in the currency pouch" - the pouch row 2255
     *  balance lives in client varbit 34807 (cache script 14966 via currency-pouch-950.tsv); it is now sent whenever the
     *  balance is saved, so the backpack pouch popup and favourites strip show the live count (before: only on opening 1790). */
    static final int STRAND_VARBIT = 34807;
    static void publishStrands(Player p, State s) {
        if (p == null || s == null || !p.isNative950() || p.getRealChannel() == null) return;
        Native950ArcVars.varbit(p, STRAND_VARBIT, Math.max(0, Math.min(POUCH_CAP, s.pouch)));
    }

    // ------------------------------------------------------------------ rules
    /** RS3 weekly reset: Wednesday 00:00 UTC (1970-01-07 was the first Wednesday). */
    public static int week(long millis) { return (int) Math.floorDiv(Math.floorDiv(millis, 86_400_000L) - 6, 7L); }
    public static boolean selectionLocked(State s) { return s.lockWeek >= 0 && s.lockWeek == week(clock.getAsLong()); }
    /** Memorial to Guthix#Prestige table: 1 after the first echo, 2/3 after prestige 1/2, 4 at 3+, +1 with Aagi (max 5). */
    public static int buffSlots(State s, boolean aagi) {
        if (s.unlocked == 0) return 0;
        int base = Math.min(4, s.prestige + 1);
        return Math.min(MAX_BUFFS, base + (aagi ? 1 : 0));
    }
    public static int buffSlots(Player p) { return buffSlots(state(p), Native950DivinationHall.aagiPerk(p)); }
    public static boolean active(Player p, Engram buff) { return p != null && (state(p).active & buff.bit()) != 0; }
    /**
     * Engram hand-in XP. The wiki publishes only the level-99 value (68,769.1) and says it scales with the Divination level.
     * APPROX (wiki silent on the curve): the level-99 value scaled by the standard XP-lamp curve ({@link Native950XpLamps}),
     * capped at 99 ("up to 68,769.1 ... at level 99"). Exact at 99.
     */
    public static double engramXp(int level) { return scaledXp(ENGRAM_XP_99, level); }
    /** Prestige XP: 40,512 at 99 (wiki); APPROX below 99 on the same lamp curve. */
    public static double prestigeXp(int level) { return scaledXp(PRESTIGE_XP_99, level); }
    static double scaledXp(double at99, int level) {
        int l = Math.max(1, Math.min(99, level));
        if (l == 99) return at99;
        return Math.floor(at99 * Native950XpLamps.reward(Skills.DIVINATION, l, 0) / Native950XpLamps.reward(Skills.DIVINATION, 99, 0) * 10.0 + 1e-6) / 10.0;
    }
    /** "Every 1,000 strands exchanged gives the same experience as a medium XP lamp." */
    public static double strandBatchXp(int level) { return Native950XpLamps.reward(Skills.DIVINATION, level, 1); }
    /** Guthixian butterfly#Experience: 6/16/22 x level for level &lt;30 / 30-79 / 80+. */
    public static double butterflyXp(int level) { return (level < 30 ? 6 : level < 80 ? 16 : 22) * level; }
    /** Memory strand#Gathering: 17 to 31 + 4 per prestige (not the fourth), +5 both ends with the Seren perk. */
    public static int strandLow(boolean seren) { return STRAND_MIN + (seren ? SEREN_BONUS : 0); }
    public static int strandHigh(int prestige, boolean seren) {
        int steps = Math.min(prestige, 5); if (steps >= 4) steps--;
        return STRAND_MAX + 4 * steps + (seren ? SEREN_BONUS : 0);
    }

    // ------------------------------------------------------------------ strands (currency pouch balance + backpack items)
    public static int strands(Player p) { return state(p).pouch + p.getInventory().getAmountOf(STRAND); }
    static boolean spendStrands(Player p, State s, int amount) {
        if (strands(p) < amount) return false;
        int fromPouch = Math.min(s.pouch, amount);
        int fromPack = amount - fromPouch;
        if (fromPack > 0 && !Native950Skilling.exchange(p, new Item[]{new Item(STRAND, fromPack)}, new Item[0])) return false;
        s.pouch -= fromPouch;
        return true;
    }
    /** Adds strands to the currency pouch; returns how many fitted. */
    static int addStrands(Player p, State s, int amount) {
        int room = POUCH_CAP - s.pouch;
        int added = Math.max(0, Math.min(room, amount));
        s.pouch += added;
        return added;
    }
    private static final String LAST_ROLL = "native950.divination.memorial.strandRoll";
    /**
     * Memory strand#Gathering, called whenever Divination experience is awarded by this skill's native content
     * (Native950DivinationBoosts.experience). Returns the strands found (0 most of the time).
     */
    public static int gatherStrands(Player p) {
        if (p == null || !p.isNative950()) return 0;
        long now = clock.getAsLong();
        Object last = p.getTemporaryAttributtes().get(LAST_ROLL);
        if (!(last instanceof Long)) { p.getTemporaryAttributtes().put(LAST_ROLL, now); return 0; }
        if (now - (Long) last < STRAND_INTERVAL_MS) return 0;
        p.getTemporaryAttributtes().put(LAST_ROLL, now);
        if (random.getAsDouble() >= STRAND_CHANCE) return 0;
        State s = state(p);
        // Seren: "increased memory strand gain whilst in the Hall of Memories" (Memory-storage bot (Seren)).
        boolean seren = Native950DivinationHall.serenPerk(p) && Native950DivinationHall.inHall(p);
        int low = strandLow(seren), high = strandHigh(s.prestige, seren);
        int found = low + (int) Math.min(high - low, Math.floor(random.getAsDouble() * (high - low + 1)));
        if (Native950LeagueRelics.divineDruid(p)) found *= 10;
        if (s.pouch >= POUCH_CAP) {
            p.sendMessage("<col=ff0000>You found some memory strands, but your currency pouch is full. Spend some of those you have before gathering more!</col>");
            return 0;
        }
        int added = addStrands(p, s, found); save(p, s);
        p.sendMessage("<col=3cb71e>You currently have " + String.format(Locale.ROOT, "%,d", s.pouch) + " memory strands. You can use these in the Memorial to Guthix.</col>");
        return added;
    }

    // ------------------------------------------------------------------ verification
    private static Boolean verified;
    public static synchronized boolean verified() {
        if (verified != null) return verified;
        try { verify(); verified = true; } catch (RuntimeException drift) { verified = false; }
        return verified;
    }
    public static void verify() {
        npc(ORLA, "Orla Fairweather", "Talk to"); npc(ECHO_PLINTH, "Echo plinth", "Check"); npc(BUTTERFLY, "Guthixian butterfly", "Catch");
        item(STRAND, "Memory strand"); npc(ORLA_DRAYNOR, "Orla Fairweather", "Talk to");
        item(CAPE, "Divination cape"); item(CAPE_T, "Divination cape (t)"); item(HOOD, "Divination hood"); item(MASTER_CAPE, "Divination master cape");
        object(FOUNTAIN_ACTIVE, "Fountain of energy", "Direct"); object(FOUNTAIN_BEFORE, "Fountain of energy", "Investigate");
        ObjectDefinitions f = ObjectDefinitions.getObjectDefinitions(FOUNTAIN);
        if (f == null || f.configFileId != FOUNTAIN_VARBIT || f.transforms == null || f.transforms.length <= FOUNTAIN_ACTIVE_VALUE
                || f.transforms[FOUNTAIN_ACTIVE_VALUE] != FOUNTAIN_ACTIVE || f.transforms[0] != FOUNTAIN_BEFORE)
            throw new IllegalStateException("Fountain of energy multiloc changed");
        for (Engram e : Engram.values()) {
            item(e.item, "\"" + e.name + " engram\""); item(e.charged, e.name + " engram (charged)");
            item(e.energy, e.energyName + " energy");
            npc(e.echoNpc, e.name, "Check");
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(e.object);
            if (d == null || d.configFileId != e.varbit || d.transforms == null || d.transforms.length < 2) throw new IllegalStateException("engram multiloc " + e.object);
            object(d.transforms[1], e.name + " engram", "Collect");
        }
    }
    private static void item(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || !name.equals(d.getName())) throw new IllegalStateException("Memorial item " + id + " is not " + name);
    }
    private static void npc(int id, String name, String option) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null || !name.equals(d.getName()) || d.menuOptions == null || !option.equals(d.menuOptions[0])) throw new IllegalStateException("Memorial npc " + id + " is not " + name);
    }
    private static void object(int id, String name, String option) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || !name.equals(d.name) || d.options == null || !option.equals(d.options[0])) throw new IllegalStateException("Memorial object " + id + " is not " + name);
    }

    // ------------------------------------------------------------------ world (Orla, plinths, butterflies)
    private static boolean populated;
    private static NPC orla;
    private static final List<NPC> PLINTH_NPCS = new ArrayList<>();
    private static final Map<NPC, Object[]> BUTTERFLIES = new LinkedHashMap<>();
    public static synchronized void populate(int region) {
        if (region != MEMORIAL_REGION || populated || !verified()) return;
        populated = true;
        orla = Native950DivinationHall.place(ORLA, ORLA_TILE, 0);
        for (int[] t : PLINTHS) PLINTH_NPCS.add(Native950DivinationHall.place(ECHO_PLINTH, new WorldTile(t[0], t[1], 0), 0));
    }
    static synchronized void resetWorld() {
        Native950DivinationEchoes.resetWorld();
        if (orla != null && !orla.hasFinished()) World.removeNative950Npc(orla);
        for (NPC n : PLINTH_NPCS) if (!n.hasFinished()) World.removeNative950Npc(n);
        for (NPC n : BUTTERFLIES.keySet()) if (!n.hasFinished()) World.removeNative950Npc(n);
        PLINTH_NPCS.clear(); BUTTERFLIES.clear(); orla = null; populated = false;
    }
    public static synchronized NPC orla() { return orla; }
    public static synchronized List<NPC> plinths() { return new ArrayList<>(PLINTH_NPCS); }
    public static synchronized List<NPC> butterflies(Player owner) {
        List<NPC> out = new ArrayList<>();
        for (Map.Entry<NPC, Object[]> e : BUTTERFLIES.entrySet()) if (!e.getKey().hasFinished() && e.getValue()[0] == owner) out.add(e.getKey());
        return out;
    }
    /** Spawns a Guthixian butterfly beside {@code p} that only {@code p} can catch. */
    static synchronized NPC spawnButterfly(Player p) {
        for (int[] step : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
            WorldTile t = p.transform(step[0], step[1], 0);
            if (!World.isFloorFree(t.getPlane(), t.getX(), t.getY())) continue;
            NPC n = Native950DivinationHall.place(BUTTERFLY, t, 0);
            BUTTERFLIES.put(n, new Object[]{p, BUTTERFLY_TICKS});
            p.sendMessage("A Guthixian butterfly appears.");
            return n;
        }
        return null;
    }
    /** Harmony of Naragun: "Guthixian butterflies will spawn instead of chronicles" - one at a time, else a chronicle. */
    public static boolean harmonyReplacesChronicle(Player p) {
        if (!active(p, Engram.NARAGI) || !verified()) return false;
        if (!butterflies(p).isEmpty()) return false;
        return spawnButterfly(p) != null;
    }
    /** Ages the butterflies owned by {@code owner} by one tick (each owner's tick runs once per world tick). */
    static synchronized void tickButterflies(Player owner) {
        for (java.util.Iterator<Map.Entry<NPC, Object[]>> it = BUTTERFLIES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<NPC, Object[]> e = it.next();
            if (e.getValue()[0] != owner && !(e.getValue()[0] instanceof Player && ((Player) e.getValue()[0]).hasFinished())) continue;
            int left = (Integer) e.getValue()[1] - 1; e.getValue()[1] = left;
            if (e.getKey().hasFinished() || left <= 0) { if (!e.getKey().hasFinished()) World.removeNative950Npc(e.getKey()); it.remove(); }
        }
    }
    /** Per-player tick seam (Native950DivinationHall.tick): butterfly lifetimes and the multiloc varbits. */
    public static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        tickButterflies(p);
        Native950DivinationBuffs.tick(p);
        Native950DivinationMemorialUi.tick(p);
        Native950DivinationEchoes.tick(p);
        if (p.getTemporaryAttributtes().get(VARS_SENT) == null) sendVars(p);
    }
    private static final String VARS_SENT = "native950.divination.memorial.vars";
    /** Publishes the fountain and engram multiloc varbits for this player. */
    public static void sendVars(Player p) {
        if (p.getRealChannel() == null || !verified()) return;
        State s = state(p);
        p.getTemporaryAttributtes().put(VARS_SENT, Boolean.TRUE);
        p.getRealChannel().write(Native950Packets.varbitSmall(FOUNTAIN_VARBIT, s.tutorial >= T_FOUNTAIN ? FOUNTAIN_ACTIVE_VALUE : 0));
        for (Engram e : Engram.values()) p.getRealChannel().write(Native950Packets.varbitSmall(e.varbit, collectable(s, e) ? 1 : 0));
    }
    /** The engram's "Collect" child shows while the engram can be picked up in this prestige. */
    static boolean collectable(State s, Engram e) {
        return s.tutorial >= T_DONE && (s.echoes & e.bit()) == 0 && (e != Engram.NARAGI || s.prestige >= 1);
    }

    // ------------------------------------------------------------------ routing claims (via Native950DivinationHall)
    /** A click on a drawn multiloc form (fountain 106253/106254, engram "Collect"/examine children) resolves to the map parent. */
    public static boolean matches(WorldObject o, int clickedId) {
        if (o == null) return false;
        if (o.getId() == FOUNTAIN) return clickedId == FOUNTAIN_ACTIVE || clickedId == FOUNTAIN_BEFORE;
        Engram e = Engram.ofObject(o.getId());
        return e != null && (clickedId == e.object + 1 || clickedId == e.object + 2);
    }
    public static boolean handlesObject(WorldObject o, int option) {
        if (o == null || !verified()) return false;
        if (o.getId() == FOUNTAIN) return option == 1 || option == 3 || option == 4;
        return option == 1 && Engram.ofObject(o.getId()) != null;
    }
    public static boolean handlesNpc(NPC n, int option) {
        if (n == null || !n.isNative950() || !verified()) return false;
        if (n.getId() == ORLA) return option == 1 || option == 3;
        if (n.getId() == ORLA_DRAYNOR) return option == 1;
        if (Native950DivinationBuffs.handlesNpc(n, option)) return true;
        return Native950DivinationEchoes.handles(n,option) || (n.getId() == ECHO_PLINTH || n.getId() == BUTTERFLY) && option == 1;
    }
    public static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        if (id == STRAND) return "Add to Currency Pouch".equalsIgnoreCase(option);
        if (Native950DivinationBuffs.handlesItem(id, option)) return true;
        Engram e = Engram.ofItem(id);
        return e != null && ("Check".equalsIgnoreCase(option) || "Teleport".equalsIgnoreCase(option));
    }

    // ------------------------------------------------------------------ objects
    public static boolean object(Player p, WorldObject o, int option) {
        if (!handlesObject(o, option) || !p.isNative950()) return false;
        if (o.getId() == FOUNTAIN) {
            if (option == 3) return prestige(p);
            if (option == 4) return unlockSelection(p);
            return fountain(p);
        }
        return collect(p, Engram.ofObject(o.getId()));
    }
    static boolean holds(Player p, Engram e) {
        return p.getInventory().containsItem(e.item, 1) || p.getInventory().containsItem(e.charged, 1)
                || (p.getBank() != null && (p.getBank().getItem(e.item) != null || p.getBank().getItem(e.charged) != null));
    }
    /** Engram "Collect": after the tutorial, once per prestige (reclaimable if destroyed); the first pickup spawns a butterfly. */
    static boolean collect(Player p, Engram e) {
        State s = state(p);
        if (s.tutorial < T_DONE) { p.sendMessage("You should speak to Orla Fairweather at the Memorial to Guthix before collecting engrams."); return false; }
        if (!collectable(s, e)) { p.sendMessage("You have already added this engram's echo to the memorial."); return false; }
        if (holds(p, e)) { p.sendMessage("You already have this engram."); return false; }
        if (!Native950Skilling.giveItems(p, new Item[]{new Item(e.item, 1)})) { p.sendMessage("You need a free backpack slot to take the engram."); return false; }
        boolean first = (s.collected & e.bit()) == 0;
        s.collected |= e.bit(); save(p, s);
        p.sendMessage("You collect the " + e.name + " engram.");
        if (first) spawnButterfly(p);
        return true;
    }
    static boolean fountain(Player p) {
        State s = state(p);
        if (s.tutorial < T_FOUNTAIN) {
            if (s.tutorial == T_STATUE) {
                s.tutorial = T_FOUNTAIN; save(p, s); sendVars(p);
                p.sendMessage("You investigate the butterfly statue. The energy of the pool gathers around it: it is now a fountain of energy.");
                return true;
            }
            p.sendMessage("This appears to be a font of control for all the energy stored here.");
            return true;
        }
        direct(p, 0);
        return true;
    }
    /** Direct opens the native selector; only its final confirmation changes the complete active set. */
    static void direct(Player p, int page) { Native950DivinationMemorialUi.open(p); }
    static boolean confirmSelection(Player p, byte[] expected, int selected) {
        State current = state(p);
        if (!java.util.Arrays.equals(expected, current.encode()) || selectionLocked(current) || selected == 0
                || (selected & ~current.unlocked) != 0 || Integer.bitCount(selected) > buffSlots(p)) return false;
        State next;
        try { next = State.decode(expected); } catch (IOException bad) { return false; }
        next.active = selected; next.lockWeek = week(clock.getAsLong());
        if (next.tutorial == T_FOUNTAIN) next.tutorial = T_RETURN_BUFF;
        Native950FeatureState before = Native950FeatureState.stored(p), after;
        try { after = before.with(TAG, next.encode()); } catch (IllegalArgumentException full) { return false; }
        if (Native950FeatureState.stored(p) != before || !java.util.Arrays.equals(expected, state(p).encode())) return false;
        after.commit(p); p.getTemporaryAttributtes().put(KEY, next); p.getTemporaryAttributtes().remove(VARS_SENT);
        return true;
    }
    /** Activates or deactivates one buff, honouring the slot count and the weekly lock. Returns true on a change. */
    public static boolean toggle(Player p, Engram e) {
        State s = state(p);
        if ((s.unlocked & e.bit()) == 0 || selectionLocked(s)) return false;
        if ((s.active & e.bit()) != 0) {
            if (selectionLocked(s)) { p.sendMessage("Your selection is locked until the weekly reset. You can unlock it at the fountain for 1,000 memory strands."); return false; }
            s.active &= ~e.bit(); save(p, s);
            p.sendMessage(e.buff + " is no longer active.");
            return true;
        }
        if (Integer.bitCount(s.active) >= buffSlots(p)) {
            p.sendMessage("You can only have " + buffSlots(p) + " effect" + (buffSlots(p) == 1 ? "" : "s") + " active at a time.");
            return false;
        }
        s.active |= e.bit(); s.lockWeek = week(clock.getAsLong());
        if (s.tutorial == T_FOUNTAIN) s.tutorial = T_RETURN_BUFF;
        save(p, s);
        p.sendMessage(e.buff + " is now active.");
        return true;
    }
    /** Maintenance options preserve the full saved state until the player's anchored confirmation. */
    static boolean unlockSelection(Player p) { return Native950DivinationMemorialUi.request(p, false); }
    static boolean prestige(Player p) { return Native950DivinationMemorialUi.request(p, true); }
    static boolean confirmMaintenance(Player p, byte[] expected, boolean prestige) {
        if (!java.util.Arrays.equals(expected, state(p).encode())) return false;
        State next;
        try { next = State.decode(expected); } catch (IOException bad) { return false; }
        if (next.tutorial < T_FOUNTAIN) return false;
        if (prestige) {
            if (next.echoes != ALL_ECHOES) { p.sendMessage("You still need to charge " + (12 - Integer.bitCount(next.echoes)) + " engrams and hand them in to Orla before you can prestige."); return false; }
            next.prestige = Math.min(MAX_PRESTIGE, next.prestige + 1);
            next.echoes = 0; next.collected = 0; next.plinths = 0; next.colours = 0; next.lockWeek = -1;
        } else {
            if (!selectionLocked(next) || next.pouch < UNLOCK_COST) return false;
            next.pouch -= UNLOCK_COST; next.lockWeek = -1;
        }
        Native950FeatureState before = Native950FeatureState.stored(p), after;
        try { after = before.with(TAG, next.encode()); } catch (IllegalArgumentException full) { return false; }
        after.commit(p); p.getTemporaryAttributtes().put(KEY, next); p.getTemporaryAttributtes().remove(VARS_SENT);
        if (prestige) {
            if (next.prestige == MAX_PRESTIGE) p.sendMessage("You have hit the prestige limit. Congratulations! You may continue to prestige, but your level will not increase.");
            p.getSkills().addXp(Skills.DIVINATION, prestigeXp(p.getSkills().getLevelForXp(Skills.DIVINATION)));
            spawnButterfly(p);
            p.sendMessage("You rise up in prestige. Your prestige is now " + next.prestige + ". You can now have " + buffSlots(p) + " effects active at once.");
        } else p.sendMessage("You spend 1,000 memory strands. You can now change your selection.");
        return true;
    }

    // ------------------------------------------------------------------ NPCs
    public static boolean interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(n, option)) return false;
        if (n.getId() == ORLA) return option == 3 ? giveStrands(p) : talk(p, n);
        if (n.getId() == ORLA_DRAYNOR) return capeSeller(p, n);
        if (n.getId() == Native950DivinationBuffs.DIVINE_FIRE_SPIRIT) return Native950DivinationBuffs.interact(p, n);
        if (n.getId() == BUTTERFLY) return catchButterfly(p, n);
        return checkPlinth(p, n);
    }
    static boolean talk(Player p, NPC n) {
        State s = state(p);
        if (Native950DivinationEngramHandIn.eligible(p)) return Native950DivinationEngramHandIn.open(p, n);
        List<Step> script = new ArrayList<>();
        switch (s.tutorial) {
            case T_NONE: {
                if (!Native950Skilling.canGiveItems(p, new Item[]{new Item(Engram.NARAGI.item, 1)})) {
                    script.add(say(ORLA, "Welcome to the Memorial to Guthix. Make some room in your pack and I will show you what we do here.")); break;
                }
                Native950Skilling.giveItems(p, new Item[]{new Item(Engram.NARAGI.item, 1)});
                addStrands(p, s, TUTORIAL_STRANDS); s.tutorial = T_CHARGE; save(p, s);
                script.add(say(ORLA, "Welcome to the Memorial to Guthix. Engrams hold echoes of Guthix's memories. Take this Naragi engram and these 80 memory strands."));
                script.add(say(ORLA, "Check the engram to charge it with 500 pale energy and the strands, then bring it back to me."));
                break;
            }
            case T_CHARGE: {
                if (!holds(p, Engram.NARAGI) && Native950Skilling.giveItems(p, new Item[]{new Item(Engram.NARAGI.item, 1)}))
                    script.add(say(ORLA, "You've lost the engram? Here is the Naragi engram again."));
                script.add(say(ORLA, "Charge the Naragi engram with " + Engram.NARAGI.energyCost(0) + " pale energy and " + Engram.NARAGI.strandCost(0) + " memory strands, then return to me."));
                break;
            }
            case T_PLINTH: script.add(say(ORLA, "Assign the echo to one of the plinths surrounding the pool. Check an empty echo plinth.")); break;
            case T_ECHO: script.add(say(ORLA, "Check the echo on the plinth to see Guthix's memory.")); break;
            case T_RETURN_ECHO:
                s.tutorial = T_STATUE; save(p, s);
                script.add(say(ORLA, "Now investigate the butterfly statue at the west end of the pool.")); break;
            case T_STATUE: script.add(say(ORLA, "Investigate the butterfly statue at the west end of the pool.")); break;
            case T_FOUNTAIN: script.add(say(ORLA, "Direct the fountain of energy to activate the Harmony of Naragun.")); break;
            case T_RETURN_BUFF:
                s.tutorial = T_DONE; save(p, s); sendVars(p);
                script.add(say(ORLA, "Well done. Now find the other engrams hidden around Gielinor. Check the plinths for hints, charge the engrams and bring them to me."));
                break;
            default: {
                script.add(menuFor(p, n));
            }
        }
        Native950Dnd.talk(p, n, script);
        return true;
    }
    static boolean hasCharged(Player p) { for (Engram e : Engram.values()) if (p.getInventory().containsItem(e.charged, 1)) return true; return false; }
    static Step menuFor(Player p, NPC n) {
        State s = state(p);
        boolean off = (s.flags & 16) != 0;
        return menu("Orla Fairweather", labels("Claim memory strand rewards.", off ? "Turn butterfly experience on." : "Turn butterfly experience off.", "Goodbye."),
                steps(perform(() -> claimRewards(p))),
                steps(perform(() -> { State t = state(p); t.flags ^= 16; save(p, t); p.sendMessage((t.flags & 16) != 0 ? "Guthixian butterflies will no longer give you experience." : "Guthixian butterflies will give you experience again."); })),
                steps(END));
    }
    /** Permanent completion entitlement survives prestige; no claim flag precedes its saved payout. */
    static int claimRewards(Player p) {
        if (!Native950QuestExchange.ready(p)) return 0;
        Native950FeatureState before = Native950FeatureState.stored(p);
        byte[] saved = before.get(TAG); if (saved != null && !validSaved(saved)) return 0;
        State current = state(p), next;
        byte[] expected = current.encode();
        try { next = State.decode(expected); } catch (IOException bad) { return 0; }
        int flags = 0;
        if ((next.flags & 1) == 0 && next.unlocked == ALL_ECHOES) flags |= 1;
        if (next.prestige >= 1) {
            double xp = p.getSkills().getXp(Skills.DIVINATION);
            if ((next.flags & 2) == 0 && p.getSkills().getLevelForXp(Skills.DIVINATION) >= 99) flags |= 2;
            if ((next.flags & 4) == 0 && xp >= XP_120) flags |= 4;
            if ((next.flags & 8) == 0 && xp >= XP_200M) flags |= 8;
        }
        int claimed = Integer.bitCount(flags) * REWARD_STRANDS;
        if (claimed == 0) { p.sendMessage("Orla has no memory strands for you right now."); return 0; }
        // The Wiki requires pouch space but does not specify partial-claim ordering. Preserve the entire
        // eligible bundle on a capacity shortfall, so no entitlement can be lost through clamping.
        if (claimed > POUCH_CAP - next.pouch) {
            p.sendMessage("Make room for " + String.format(Locale.ROOT, "%,d", claimed) + " memory strands in your currency pouch, then speak to Orla again. Your rewards remain unclaimed.");
            return 0;
        }
        next.pouch += claimed; next.flags |= flags;
        Native950FeatureState after;
        try { after = before.with(TAG, next.encode()); if (!Native950FarmingPlanterPurchase.saveFits(p, after, TAG)) return 0; }
        catch (IllegalArgumentException full) { return 0; }
        if (Native950FeatureState.stored(p) != before || state(p) != current || !java.util.Arrays.equals(expected, current.encode())) return 0;
        after.commit(p); save(p, next);
        p.sendMessage("Orla gives you " + String.format(Locale.ROOT, "%,d", claimed) + " memory strands. You currently have " + String.format(Locale.ROOT, "%,d", next.pouch) + " memory strands.");
        return claimed;
    }
    /** "Give memory strands" (prestige 1+): each 1,000 strands = a medium XP lamp. APPROX: every whole batch at once. */
    static boolean giveStrands(Player p) {
        State s = state(p);
        if (s.prestige < 1) { p.sendMessage("Orla will only take memory strands once you have risen up in prestige."); return false; }
        int batches = strands(p) / STRAND_BATCH;
        if (batches < 1) { p.sendMessage("You need at least 1,000 memory strands to give to Orla."); return false; }
        if (!spendStrands(p, s, batches * STRAND_BATCH)) return false;
        save(p, s);
        double xp = strandBatchXp(p.getSkills().getLevelForXp(Skills.DIVINATION)) * batches;
        p.getSkills().addXp(Skills.DIVINATION, xp);
        p.sendMessage("You give Orla " + String.format(Locale.ROOT, "%,d", batches * STRAND_BATCH) + " memory strands and gain " + String.format(Locale.ROOT, "%,.1f", xp) + " Divination experience.");
        return true;
    }
    static synchronized boolean catchButterfly(Player p, NPC n) {
        Object[] owner = BUTTERFLIES.get(n);
        if (owner == null || n.hasFinished()) return false;
        if (owner[0] != p) { p.sendMessage("This butterfly is not yours to catch."); return false; }
        if (!Native950Divination.npcReach(p, n)) return false;
        BUTTERFLIES.remove(n); World.removeNative950Npc(n);
        State s = state(p);
        if ((s.flags & 16) != 0) { p.sendMessage("You manage to catch the butterfly."); return true; }
        int skill = butterflySkill(p);
        int level = p.getSkills().getLevelForXp(skill);
        double xp = butterflyXp(level) * (skill == Skills.INVENTION ? 0.5 : 1.0);
        p.getSkills().addXp(skill, xp);
        p.sendMessage("You manage to catch the butterfly and gain " + String.format(Locale.ROOT, "%,.1f", xp) + " " + Skills.SKILL_NAME[skill] + " experience.");
        return true;
    }
    /**
     * Guthixian butterfly#Rewards: the skill with the lowest experience; with every skill at 99+, the lowest-experience
     * skill among those that go to 120 and are below 120; otherwise the lowest-experience skill.
     */
    public static int butterflySkill(Player p) {
        boolean all99 = true;
        for (int s = 0; s < Skills.SKILL_COUNT; s++) if (p.getSkills().getLevelForXp(s) < 99) { all99 = false; break; }
        int best = -1; double xp = Double.MAX_VALUE;
        if (all99) for (int s = 0; s < Skills.SKILL_COUNT; s++)
            if (Skills.getLevelCap(s) >= 120 && p.getSkills().getLevelForXp(s) < 120 && p.getSkills().getXp(s) < xp) { xp = p.getSkills().getXp(s); best = s; }
        if (best >= 0) return best;
        for (int s = 0; s < Skills.SKILL_COUNT; s++) if (p.getSkills().getXp(s) < xp) { xp = p.getSkills().getXp(s); best = s; }
        return best;
    }
    /** Paired1821 controls the exact plinth chosen; display colour and echo are saved together. */
    static boolean checkPlinth(Player p, NPC n) { return Native950DivinationEchoes.check(p,n); }
    static boolean changeEcho(Player p, byte[] expected, int index, int echo, int colour) {
        if (index < 0 || index >= 12 || echo < -1 || echo >= 12 || colour < 0 || colour > 2
                || !java.util.Arrays.equals(expected,state(p).encode())) return false;
        State next;
        try { next = State.decode(expected); } catch (IOException bad) { return false; }
        if (echo >= 0) {
            if ((next.echoes & (1 << echo)) == 0 || colour > Math.min(2,next.prestige)) return false;
            for (int i=0;i<12;i++) if (i != index && Native950DivinationEchoes.echo(next,i) == echo) return false;
        }
        next.plinths = (next.plinths & ~(15L << (4*index))) | ((long)(echo+1) << (4*index));
        next.colours = (next.colours & ~(3 << (2*index))) | ((echo < 0 ? 0 : colour) << (2*index));
        if (echo >= 0 && next.tutorial == T_PLINTH) next.tutorial = T_ECHO;
        Native950FeatureState before = Native950FeatureState.stored(p), after;
        try { after = before.with(TAG,next.encode()); } catch (IllegalArgumentException full) { return false; }
        after.commit(p);p.getTemporaryAttributtes().put(KEY,next);p.getTemporaryAttributtes().remove(VARS_SENT);return true;
    }
    /** Existing brief memory narration; the full retail Guthix monologues and voice track remain unbound. */
    static void watchEcho(Player p, int index) {
        State s=state(p);int held=Native950DivinationEchoes.echo(s,index);if(held<0)return;
        Engram e=Engram.values()[held];p.sendMessage("You watch the echo of the "+e.name+" engram: a memory of Guthix plays out above the plinth.");
        if(s.tutorial==T_ECHO){s.tutorial=T_RETURN_ECHO;save(p,s);p.sendMessage("You should return to Orla Fairweather.");}
    }

    // ------------------------------------------------------------------ Divination cape seller (Orla Fairweather, Draynor)
    /** Orla Fairweather south of Draynor jail (npc 18196) sells the capes; the Memorial Orla does not (wiki Orla Fairweather). */
    public static final int ORLA_DRAYNOR = 18196, CAPE = 29185, CAPE_T = 29186, HOOD = 29187, MASTER_CAPE = 31284, COINS = 995;
    public static final int CAPE_PRICE = 99000, MASTER_PRICE = 120000;
    static boolean capeSeller(Player p, NPC n) {
        int level = p.getSkills().getLevelForXp(Skills.DIVINATION);
        if (level < 99) {
            Native950Dnd.talk(p, n, steps(say(ORLA_DRAYNOR, "When you have mastered Divination, come back and I will sell you a cape to show it off.")));
            return true;
        }
        boolean master = p.getSkills().getXp(Skills.DIVINATION) >= XP_120;
        Native950Dnd.talk(p, n, steps(say(ORLA_DRAYNOR, "You're a master diviner! Would you like a cape to show it?"),
                master ? menu("Orla Fairweather", labels("Divination cape and hood (99,000 coins).", "Divination master cape (120,000 coins).", "No thanks."),
                        steps(perform(() -> buyCape(p, false))), steps(perform(() -> buyCape(p, true))), steps(END))
                        : menu("Orla Fairweather", labels("Divination cape and hood (99,000 coins).", "No thanks."), steps(perform(() -> buyCape(p, false))), steps(END))));
        return true;
    }
    /** 99,000 for the cape (trimmed with more than one 99) and hood; 120,000 for the master cape at 104,273,167 XP. */
    public static boolean buyCape(Player p, boolean master) {
        int price = master ? MASTER_PRICE : CAPE_PRICE;
        if (master ? p.getSkills().getXp(Skills.DIVINATION) < XP_120 : p.getSkills().getLevelForXp(Skills.DIVINATION) < 99) return false;
        if (p.getInventory().getAmountOf(COINS) < price) { p.sendMessage("You need " + String.format(Locale.ROOT, "%,d", price) + " coins to buy that."); return false; }
        int nines = 0; for (int s = 0; s < Skills.SKILL_COUNT; s++) if (p.getSkills().getLevelForXp(s) >= 99) nines++;
        Item[] goods = master ? new Item[]{new Item(MASTER_CAPE, 1)} : new Item[]{new Item(nines > 1 ? CAPE_T : CAPE, 1), new Item(HOOD, 1)};
        if (!Native950Skilling.exchange(p, new Item[]{new Item(COINS, price)}, goods)) { p.sendMessage("You need more backpack space for that."); return false; }
        p.sendMessage("Orla hands you the " + ItemDefinitions.getItemDefinitions(goods[0].getId()).getName() + (master ? "." : " and hood."));
        return true;
    }

    // ------------------------------------------------------------------ items
    public static boolean item(Player p, int slot, int id, String option) {
        if (!handlesItem(id, option)) return false;
        if (Native950DivinationBuffs.handlesItem(id, option)) return Native950DivinationBuffs.search(p, option) > 0;
        if (id == STRAND) {
            State s = state(p); int held = p.getInventory().getAmountOf(STRAND);
            int fit = Math.min(held, POUCH_CAP - s.pouch);
            if (fit <= 0) { p.sendMessage("Your currency pouch cannot hold any more memory strands."); return false; }
            if (!Native950Skilling.exchange(p, new Item[]{new Item(STRAND, fit)}, new Item[0])) return false;
            s.pouch += fit; save(p, s);
            p.sendMessage("<col=3cb71e>You currently have " + String.format(Locale.ROOT, "%,d", s.pouch) + " memory strands. You can use these in the Memorial to Guthix.</col>");
            return true;
        }
        Engram e = Engram.ofItem(id);
        if ("Teleport".equalsIgnoreCase(option)) return teleport(p);
        if (id == e.charged) { p.sendMessage("The " + e.name + " engram is charged. Take it to Orla Fairweather at the Memorial to Guthix."); return true; }
        return Native950DivinationEngramCharge.check(p, slot, e);
    }
    /** Engram / strand teleport: the memorial entrance, or the fountain of energy after the first prestige. */
    public static boolean teleport(Player p) {
        if (Native950Thieving.underCombat(p)) { p.sendMessage("You can't teleport while in combat."); return false; }
        boolean fountain = state(p).prestige >= 1;
        return Native950DivinationHall.move(p, fountain ? FOUNTAIN_ARRIVAL : Native950DivinationHall.STRAND_ARRIVAL, "You teleport to the Memorial to Guthix.");
    }
    /** Uncharged engram Check retains the Wiki's dialogue and captures its exact source. */
    static boolean check(Player p, Engram e) {
        return Native950DivinationEngramCharge.check(p, Native950QuestExchange.findOrdinary(p, e.item), e);
    }
    /** A single transaction exchanges the original engram, energy and pouch/backpack strands. */
    public static boolean charge(Player p, Engram e) {
        return Native950DivinationEngramCharge.charge(p, Native950QuestExchange.findOrdinary(p, e.item), e);
    }

}
