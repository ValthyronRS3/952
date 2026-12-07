package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.function.DoubleSupplier;

/**
 * SKILLS11 divination: the Hall of Memories (RS3 wiki "Hall of Memories", fetched 28 Sep 2026), the Divination training
 * dungeon below the Memorial to Guthix, level 70+.
 *
 * <p>What the wiki publishes, and this class implements exactly:
 * <ul>
 * <li>Access: "requiring level 70 Divination to access", through the pool at the Memorial to Guthix (object 111372,
 *     "Enter"); the pool in the Hall (111373) leads back up. Memory strand "Teleport" goes to the memorial (wiki pin 2264,3554).</li>
 * <li>First entry: "the Archivist will hand the player two memory jars (one empty, one full) and a memory-storage bot".</li>
 * <li>Memory jars ("Memory jar"): "A memory jar must be in the player's inventory to harvest"; empty jars come from the jar
 *     depot; "Full jars can be handed in at the unstable rift ... Players gain 3,400 experience per jar".</li>
 * <li>Energy memories (#Fill rates): XP 12/16/18/20/22/24 (faded, lustrous, brilliant, radiant, luminous, incandescent) at
 *     levels 70/70/80/85/90/95; fill per splash 1% (2% with the Edicts bot) / 1.4 / 1.8 / 2.3 / 2.9 / 3.8% of a jar.</li>
 * <li>Core memories: 24 XP, fill 1.4 / 1.8 / 2.3 / 2.9 / 3.8% (Aagi, Seren, Juna, Sword of Edicts, Cres), "each splash has a
 *     chance of failing, in which case the player is awarded half the experience and no progress is made towards filling jars";
 *     the bud stays open 2:30 ("Memory bud") and "minimum time cap of 30 seconds before it next spawns" (Patch Notes 18 June 2018).</li>
 * <li>Timing (#Tick manipulations): a splash every 1.8 s (3 ticks), faded memories every 3.0 s (5 ticks); offering to the
 *     unstable rift every 2.4 s (4 ticks); memories change position every 40 ticks.</li>
 * <li>Core memory fragments ("Core memory fragment"): captured, then placed on an empty plinth "for 1,000 Divination experience";
 *     six filled plinths open the memory bud.</li>
 * <li>Knowledge fragments ("Knowledge fragment"): "experience equal to 5x Divination level, up to 495 at level 99".</li>
 * <li>Memory-storage bots ("Template:Memory storage bots" and each bot page): Aagi/Seren/Juna/Edicts/Cres need 250 lustrous/
 *     brilliant/radiant/luminous/incandescent memories and pay 10,000/20,000/30,000/40,000/50,000 XP; afterwards generic bots
 *     need "50 of each type of memories excluding faded memories" and pay 10,000 XP. The next bot needs its Divination level
 *     (boostable). Perks: Aagi one more Memorial to Guthix effect, Seren +5 memory strands, Juna "Increased chance to spawn a
 *     chronicle fragment" (Dailyscape Overhaul, 16 March 2026), Edicts doubles the faded fill rate, Cres "+1 divine energy when
 *     converting".</li>
 * <li>Recollection butterflies: a 60-second blessing of recollection near one gives a chance of memory shards while harvesting.</li>
 * </ul>
 *
 * <p>Unpublished numbers (each marked {@code APPROX (wiki silent)} where it is used): the splash failure chance, the core
 * memory fragment spawn rate, the knowledge-overflow schedule, the recollection shard chance, the Juna chronicle bonus, how many
 * memories of each tier are out at once and how many jars the depot hands out.
 *
 * <p>Save: feature tag 155 (skills11 divination range 155-159), bounded, versioned; an unreadable field is ignored alone.
 */
public final class Native950DivinationHall {
    private Native950DivinationHall() { }

    // ------------------------------------------------------------------ cache identities (checked by name in verify())
    public static final int JAR_EMPTY = 42898, JAR_PARTIAL = 42899, JAR_FULL = 42900, CORE_FRAGMENT_ITEM = 42901;
    public static final int[] NAMED_BOTS = {42902, 42903, 42904, 42905, 42906};
    public static final int BACKUP_BOT = 42907, MEMORY_STRAND = 39486, MEMORY_SHARD = 39488;
    public static final int FADED = 25540, LUSTROUS = 25541, BRILLIANT = 25543, RADIANT = 25545, LUMINOUS = 25547, INCANDESCENT = 25549;
    public static final int[] CORE_MEMORIES = {25551, 25552, 25553, 25554, 25555};
    public static final int ARCHIVIST = 25556, CORE_FRAGMENT_NPC = 25563, KNOWLEDGE_FRAGMENT = 25564, BUTTERFLY = 25565;
    public static final int POOL_SURFACE = 111372, POOL_HALL = 111373, JAR_DEPOT = 111374, UNSTABLE_RIFT = 111375, PLINTH = 111376;
    public static final int HALL_REGION = (34 << 8) | 142;

    public static final int LEVEL = 70;
    /** "Players gain 3,400 experience per jar." */
    public static final double JAR_XP = 3400;
    /** Jar progress is kept in tenths of a percent: 1000 = a full jar. */
    public static final int JAR_UNITS = 1000;
    public static final double PLINTH_XP = 1000;
    public static final int SPLASH_TICKS = 3, FADED_TICKS = 5, RIFT_TICKS = 4, ROTATE_TICKS = 40;
    public static final int BUD_OPEN_TICKS = 250, BUD_COOLDOWN_TICKS = 50, BLESSING_TICKS = 100;

    /** One harvestable memory kind of the Hall (energy memories first, then the five core memories). */
    public enum Memory {
        FADED(Native950DivinationHall.FADED, 70, 12, 10, -1, false),
        LUSTROUS(Native950DivinationHall.LUSTROUS, 70, 16, 14, 0, false),
        BRILLIANT(Native950DivinationHall.BRILLIANT, 80, 18, 18, 1, false),
        RADIANT(Native950DivinationHall.RADIANT, 85, 20, 23, 2, false),
        LUMINOUS(Native950DivinationHall.LUMINOUS, 90, 22, 29, 3, false),
        INCANDESCENT(Native950DivinationHall.INCANDESCENT, 95, 24, 38, 4, false),
        AAGI(25551, 70, 24, 14, -1, true),
        SEREN(25552, 80, 24, 18, -1, true),
        JUNA(25553, 85, 24, 23, -1, true),
        EDICTS(25554, 90, 24, 29, -1, true),
        CRES(25555, 95, 24, 38, -1, true);
        /** npc id (the size-1 form; energy memories also have a size-2 form at npc+1). */
        public final int npc, level; public final double xp; public final int fill, botType; public final boolean core;
        Memory(int npc, int level, double xp, int fill, int botType, boolean core) {
            this.npc = npc; this.level = level; this.xp = xp; this.fill = fill; this.botType = botType; this.core = core;
        }
        public static Memory of(int npcId) {
            for (Memory m : values()) if (m.npc == npcId || (!m.core && m != FADED && m.npc + 1 == npcId)) return m;
            return null;
        }
        public int ticks() { return this == FADED ? FADED_TICKS : SPLASH_TICKS; }
    }

    /** Named bots in hand-in order: required memory kind, requirement, reward (wiki bot pages). */
    public static final Memory[] BOT_MEMORY = {Memory.LUSTROUS, Memory.BRILLIANT, Memory.RADIANT, Memory.LUMINOUS, Memory.INCANDESCENT};
    public static final int NAMED_BOT_TARGET = 250, BACKUP_BOT_TARGET = 50;
    public static final double[] NAMED_BOT_XP = {10000, 20000, 30000, 40000, 50000};
    public static final double BACKUP_BOT_XP = 10000;
    public static final String[] BOT_NAME = {"Aagi", "Seren", "Juna", "Edicts", "Cres"};

    // ------------------------------------------------------------------ geometry (2721 map probe, tools/DivinationHallDumpProbe.java)
    public static final WorldTile HALL_ARRIVAL = new WorldTile(2207, 9102, 0), SURFACE_ARRIVAL = new WorldTile(2272, 3548, 0),
            STRAND_ARRIVAL = new WorldTile(2264, 3554, 0), ARCHIVIST_TILE = new WorldTile(2204, 9104, 0), BUD_TILE = new WorldTile(2207, 9116, 0);
    static final int[][] PLINTHS = {{2195, 9131}, {2196, 9132}, {2197, 9133}, {2218, 9133}, {2219, 9132}, {2220, 9131}};
    static final int[][] BUTTERFLIES = {{2194, 9117}, {2221, 9117}};
    /** Faded memories "only staying within the vicinity of the bud" (wiki pin 2205,9112 and free tiles beside the bud). */
    static final int[][] FADED_TILES = {{2205, 9112}, {2208, 9113}, {2210, 9118}, {2206, 9119}};
    /** Free tiles beside the pillars (111420), deactivated automatons (111414-111419) and generators (111413). */
    static final int[][] HOTSPOTS = {
            {2204, 9106}, {2220, 9113}, {2226, 9117}, {2218, 9117}, {2197, 9121}, {2220, 9104}, {2210, 9133}, {2195, 9110}, {2200, 9105},
            {2211, 9121}, {2222, 9122}, {2204, 9127}, {2201, 9122}, {2217, 9102}, {2197, 9126}, {2190, 9115}, {2218, 9112}, {2222, 9112},
            {2219, 9125}, {2211, 9106}, {2218, 9121}, {2202, 9113}, {2213, 9127}, {2188, 9118}, {2187, 9111}, {2201, 9129}, {2215, 9105},
            {2193, 9106}, {2197, 9112}};
    /** APPROX (wiki silent): memories of each energy tier out at once; the wiki only says they "swirl around generators, pillars and automatons". */
    public static final int PER_TIER = 2;

    // ------------------------------------------------------------------ test seams
    static DoubleSupplier random = () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble();
    static boolean roll(double chance) { return random.getAsDouble() < chance; }
    /** Test seam: hold the 40-tick rotation so a scripted harvest keeps its target. */
    static boolean holdRotation;

    // ------------------------------------------------------------------ persisted state (tag 155)
    public static final int TAG = 155, VERSION = 1, MAX_BYTES = 64;
    private static final String KEY = "native950.divination.hall";

    public static final class State {
        public boolean welcomed, botIssued;
        /** Current partial jar, in tenths of a percent. */
        public int jarProgress;
        /** Named bots handed in (0..5); 5 = generic bots from now on. */
        public int botsDone;
        /** Memories credited to the current bot per energy tier (lustrous..incandescent). */
        public final int[] botCount = new int[5];
        public int backupBots;
        /** Bit per core memory read (Aagi..Cres) - the "Guthix and the Chamber of Secrets" achievement. */
        public int coresSeen;
        public byte[] encode() {
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(b);
                out.writeByte(VERSION); out.writeByte((welcomed ? 1 : 0) | (botIssued ? 2 : 0)); out.writeShort(jarProgress); out.writeByte(botsDone);
                for (int c : botCount) out.writeShort(c);
                out.writeInt(backupBots); out.writeByte(coresSeen);
                return b.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        public static State decode(byte[] bytes) throws IOException {
            if (bytes == null || bytes.length < 1 || bytes.length > MAX_BYTES) throw new IOException("Hall of Memories state length");
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
            if (in.readUnsignedByte() != VERSION) throw new IOException("Hall of Memories state version");
            State s = new State(); int flags = in.readUnsignedByte(); s.welcomed = (flags & 1) != 0; s.botIssued = (flags & 2) != 0;
            s.jarProgress = in.readUnsignedShort(); s.botsDone = in.readUnsignedByte();
            for (int i = 0; i < 5; i++) s.botCount[i] = in.readUnsignedShort();
            s.backupBots = in.readInt(); s.coresSeen = in.readUnsignedByte();
            if (s.jarProgress >= JAR_UNITS || s.botsDone > 5 || s.backupBots < 0 || (flags & ~3) != 0 || s.coresSeen > 31) throw new IOException("Hall of Memories state range");
            for (int c : s.botCount) if (c > NAMED_BOT_TARGET) throw new IOException("Hall of Memories bot count");
            if (in.available() != 0) throw new IOException("Hall of Memories trailing state");
            return s;
        }
    }
    /** FeatureState validation seam: a corrupt Hall field is dropped alone. */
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
    static void save(Player p, State s) { p.getTemporaryAttributtes().put(KEY, s); Native950FeatureState.put(p, TAG, s.encode()); }

    // ------------------------------------------------------------------ perks consumed by the rest of the skill
    public static boolean aagiPerk(Player p) { return p != null && state(p).botsDone >= 1; }
    public static boolean serenPerk(Player p) { return p != null && state(p).botsDone >= 2; }
    public static boolean junaPerk(Player p) { return p != null && state(p).botsDone >= 3; }
    public static boolean edictsPerk(Player p) { return p != null && state(p).botsDone >= 4; }
    /** Cres: "Increases all divine energy gains by one when converting." */
    public static boolean cresPerk(Player p) { return p != null && state(p).botsDone >= 5; }
    /** APPROX (wiki silent): Juna's "increased chance to spawn a chronicle fragment" has no published size; +25% here. */
    public static int chronicleOdds(Player p, int base) { return junaPerk(p) ? Math.max(1, base * 4 / 5) : base; }

    public static int fill(Player p, Memory m) { return m == Memory.FADED && edictsPerk(p) ? 20 : m.fill; }
    /** Knowledge fragment: 5x Divination level, "up to 495 at level 99". */
    public static double knowledgeXp(int level) { return 5.0 * Math.max(1, Math.min(99, level)); }
    /**
     * APPROX (wiki silent): the failure chance of a splash. The wiki only says failures exist, give half experience and no jar
     * progress, fall with Divination level, and are "lower than the chance for the same tier of energy memory" for core
     * memories. 70% success at the memory's level, +3% per level above it (energy memories reach 100% 10 levels above);
     * core memories +10%, floored at 20% below their full-XP level.
     */
    public static double successChance(int level, Memory m) {
        double c = 0.70 + 0.03 * (level - m.level) + (m.core ? 0.10 : 0);
        return Math.max(0.20, Math.min(1.0, c));
    }

    // ------------------------------------------------------------------ geography
    public static boolean inHall(WorldTile t) { return t != null && t.getPlane() == 0 && t.getX() >= 2176 && t.getX() <= 2239 && t.getY() >= 9088 && t.getY() <= 9151; }

    // ------------------------------------------------------------------ world state (shared by every player on the world)
    static final class Spawned { final NPC npc; final Memory memory; int life; Spawned(NPC npc, Memory memory, int life) { this.npc = npc; this.memory = memory; this.life = life; } }
    private static final List<Spawned> MEMORIES = new ArrayList<>();
    private static final List<NPC> FRAGMENTS = new ArrayList<>();
    private static final Map<NPC, Integer> KNOWLEDGE = new LinkedHashMap<>();
    private static final boolean[] PLINTH_FILLED = new boolean[6];
    /** SKILLS11P2: the map plinth each index replaced with its "Active" form 111377 (wiki Plinth (Hall of Memories) id2). */
    public static final int PLINTH_ACTIVE = 111377;
    private static final WorldObject[] PLINTH_MAP = new WorldObject[6];
    /** Shows plinth {@code i} active (a fragment placed) or restores the inactive map object. */
    static void plinthScenery(int i, boolean active) {
        WorldObject base = PLINTH_MAP[i];
        if (base == null) return;
        World.spawnObject(active ? new WorldObject(PLINTH_ACTIVE, base.getType(), base.getRotation(), base) : base);
        if (!active) PLINTH_MAP[i] = null;
    }
    static void clearPlinths() { for (int i = 0; i < PLINTH_FILLED.length; i++) { PLINTH_FILLED[i] = false; plinthScenery(i, false); } }
    private static NPC archivist, budMemory;
    private static final List<NPC> BUTTERFLY_NPCS = new ArrayList<>();
    private static int worldTicks, budTicks, budCooldown, overflowTicks, nextOverflow = -1;
    private static boolean populated;
    private static WorldTask ticker;

    /** Called from {@link Native950Divination#populateRegion}: places the Archivist, the butterflies and starts the Hall's clock. */
    public static synchronized void populate(int region) {
        if (region != HALL_REGION || populated || !verified()) return;
        populated = true;
        archivist = place(ARCHIVIST, ARCHIVIST_TILE, 0);
        for (int[] b : BUTTERFLIES) BUTTERFLY_NPCS.add(place(BUTTERFLY, new WorldTile(b[0], b[1], 0), Native950World.DATA_WANDER_RADIUS));
        rotate();
        // APPROX (wiki silent): "Roughly once per hour" a knowledge overflow; the first one comes 10-60 minutes after start-up.
        nextOverflow = 1000 + (int) (random.getAsDouble() * 5000);
        ticker = new WorldTask() { @Override public void run() { worldTick(); } };
        WorldTasksManager.schedule(ticker, 0, 0);
    }
    /** Test seam: forget the world state so an acceptance can populate a clean Hall. */
    static synchronized void resetWorld() {
        if (ticker != null) ticker.stop();
        ticker = null;
        for (Spawned s : MEMORIES) remove(s.npc);
        for (NPC n : FRAGMENTS) remove(n);
        for (NPC n : KNOWLEDGE.keySet()) remove(n);
        for (NPC n : BUTTERFLY_NPCS) remove(n);
        remove(archivist); remove(budMemory);
        MEMORIES.clear(); FRAGMENTS.clear(); KNOWLEDGE.clear(); BUTTERFLY_NPCS.clear(); archivist = null; budMemory = null;
        clearPlinths(); worldTicks = budTicks = budCooldown = overflowTicks = 0; nextOverflow = -1; populated = false;
    }
    private static void remove(NPC n) { if (n != null && !n.hasFinished()) World.removeNative950Npc(n); }

    static NPC place(int id, WorldTile tile, int wander) {
        World.getRegion(tile.getRegionId(), true);
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        NPC npc = NPC.createNative950(id, new WorldTile(tile), Math.max(1, d.size));
        World.addNative950Npc(npc);
        try { World.updateEntityRegion(npc); if (wander > 0 && (d.movementCapabilities & NPC.NORMAL_WALK) != 0) npc.setNative950Wander(wander); }
        catch (RuntimeException failure) { World.removeNative950Npc(npc); throw failure; }
        return npc;
    }

    static synchronized void worldTick() {
        worldTicks++;
        if (worldTicks % ROTATE_TICKS == 0 && !holdRotation) rotate();
        // Core memory in the bud: open 2:30, then the plinths clear and a 30-second cap runs before the next one.
        if (budMemory != null && --budTicks <= 0) { remove(budMemory); budMemory = null; clearPlinths(); budCooldown = BUD_COOLDOWN_TICKS; }
        if (budCooldown > 0) budCooldown--;
        if (budMemory == null && budCooldown == 0 && filledPlinths() == PLINTH_FILLED.length) openBud();
        for (Iterator<NPC> it = FRAGMENTS.iterator(); it.hasNext(); ) { NPC n = it.next(); if (n.hasFinished()) it.remove(); }
        for (Iterator<Map.Entry<NPC, Integer>> it = KNOWLEDGE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<NPC, Integer> e = it.next();
            if (e.getKey().hasFinished()) { it.remove(); continue; }
            if (e.getValue() <= 1) { remove(e.getKey()); it.remove(); } else e.setValue(e.getValue() - 1);
        }
        // APPROX (wiki silent): the overflow lasts "a minute and 50 seconds" (183 ticks) in waves; a wave of 3 every 20 ticks, 20 ticks' life.
        if (nextOverflow > 0 && --nextOverflow == 0) startOverflow();
        if (overflowTicks > 0) {
            if (overflowTicks % 20 == 0) spawnKnowledgeWave(3);
            if (--overflowTicks == 0) nextOverflow = 6000;
        }
    }
    public static synchronized void startOverflow() {
        overflowTicks = 183;
        for (Player p : World.getPlayers()) if (p != null && p.isNative950() && inHall(p)) p.sendMessage("The ground shakes as fragments of knowledge spring from the memory bud!");
        spawnKnowledgeWave(3);
    }
    static void spawnKnowledgeWave(int count) {
        List<int[]> tiles = new ArrayList<>(Arrays.asList(new int[][]{{2205, 9114}, {2209, 9115}, {2206, 9120}, {2210, 9121}, {2204, 9116}, {2211, 9117}}));
        for (int i = 0; i < count && !tiles.isEmpty(); i++) {
            int[] t = tiles.remove((int) (random.getAsDouble() * tiles.size()));
            if (!World.isFloorFree(0, t[0], t[1])) continue;
            KNOWLEDGE.put(place(KNOWLEDGE_FRAGMENT, new WorldTile(t[0], t[1], 0), 0), 20);
        }
    }
    /** Every 40 ticks the memories take new hotspots; faded memories stay beside the bud. */
    static synchronized void rotate() {
        for (Spawned s : MEMORIES) remove(s.npc);
        MEMORIES.clear();
        List<int[]> free = new ArrayList<>(Arrays.asList(HOTSPOTS));
        Collections.shuffle(free, new Random((long) (random.getAsDouble() * Long.MAX_VALUE)));
        int at = 0;
        for (Memory m : new Memory[]{Memory.LUSTROUS, Memory.BRILLIANT, Memory.RADIANT, Memory.LUMINOUS, Memory.INCANDESCENT})
            for (int i = 0; i < PER_TIER && at < free.size(); i++) {
                int[] t = free.get(at++);
                MEMORIES.add(new Spawned(place(m.npc, new WorldTile(t[0], t[1], 0), 0), m, ROTATE_TICKS));
            }
        int[] f = FADED_TILES[(int) (random.getAsDouble() * FADED_TILES.length) % FADED_TILES.length];
        MEMORIES.add(new Spawned(place(FADED, new WorldTile(f[0], f[1], 0), 0), Memory.FADED, ROTATE_TICKS));
    }
    static int filledPlinths() { int n = 0; for (boolean b : PLINTH_FILLED) if (b) n++; return n; }
    static void openBud() {
        Memory core = Memory.values()[Memory.AAGI.ordinal() + (int) (random.getAsDouble() * 5) % 5];
        budMemory = place(core.npc, BUD_TILE, 0); budTicks = BUD_OPEN_TICKS;
        for (Player p : World.getPlayers()) if (p != null && p.isNative950() && inHall(p)) p.sendMessage("The memory bud opens, revealing a core memory of " + NPCDefinitions.getNPCDefinitions(core.npc).getName() + ".");
    }
    // Diagnostic accessors for acceptance programs.
    public static synchronized List<NPC> memories(Memory m) { List<NPC> out = new ArrayList<>(); for (Spawned s : MEMORIES) if (s.memory == m && !s.npc.hasFinished()) out.add(s.npc); return out; }
    public static synchronized NPC archivist() { return archivist; }
    public static synchronized NPC budMemory() { return budMemory; }
    public static synchronized List<NPC> knowledgeFragments() { return new ArrayList<>(KNOWLEDGE.keySet()); }
    public static synchronized List<NPC> coreFragments() { return new ArrayList<>(FRAGMENTS); }
    public static synchronized List<NPC> butterflies() { return new ArrayList<>(BUTTERFLY_NPCS); }
    public static synchronized boolean plinthFilled(int i) { return PLINTH_FILLED[i]; }
    public static synchronized int budCooldown() { return budCooldown; }
    static synchronized void forceBudTicks(int ticks) { budTicks = ticks; }

    // ------------------------------------------------------------------ routing claims
    public static boolean handlesObject(WorldObject o, int option) {
        if (Native950DivinationMemorial.handlesObject(o, option)) return true; // SKILLS11P2: fountain of energy, engrams
        if (o == null || option != 1) return false;
        int id = o.getId();
        if (id != POOL_SURFACE && id != POOL_HALL && id != JAR_DEPOT && id != UNSTABLE_RIFT && id != PLINTH) return false;
        return verified() && firstOption(ObjectDefinitions.getObjectDefinitions(id).options) != null;
    }
    public static boolean handlesNpc(NPC n, int option) {
        if (Native950DivinationMemorial.handlesNpc(n, option)) return true; // SKILLS11P2: Orla, echo plinths, Guthixian butterflies
        if (n == null || !n.isNative950() || !verified()) return false;
        int id = n.getId();
        if (Memory.of(id) != null) return option == 1 || (option == 3 && Memory.of(id).core);
        if (id == ARCHIVIST) return option == 1 || option == 3 || option == 4;
        return (id == CORE_FRAGMENT_NPC || id == KNOWLEDGE_FRAGMENT) && option == 1;
    }
    /** Harvest and capture targets need the contact reach every other Divination target uses. */
    public static boolean contactTarget(NPC n, int option) { return option == 1 && handlesNpc(n, option) && n.getId() != ARCHIVIST && n.getId() != Native950DivinationMemorial.ORLA; }
    public static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        if (Native950DivinationMemorial.handlesItem(id, option)) return true; // SKILLS11P2: engram Check/Teleport, strand pouch
        if (Native950DivinationPorter.handlesItem(id, option)) return true; // SKILLS11P2: sign of the porter Check items
        if ("Check".equalsIgnoreCase(option)) return id == JAR_PARTIAL || id == BACKUP_BOT || isNamedBot(id);
        if ("Teleport".equalsIgnoreCase(option)) return id == MEMORY_STRAND;
        if ("Inspect".equalsIgnoreCase(option)) return id == CORE_FRAGMENT_ITEM;
        return false;
    }
    static boolean isNamedBot(int id) { for (int b : NAMED_BOTS) if (b == id) return true; return false; }
    private static String firstOption(String[] options) { return options == null || options.length == 0 ? null : options[0]; }

    private static Boolean verified;
    /** Every id this class uses must still carry its wiki name in the live cache. */
    public static synchronized boolean verified() {
        if (verified != null) return verified;
        try { verify(); verified = true; } catch (RuntimeException drift) { verified = false; }
        return verified;
    }
    public static void verify() {
        item(JAR_EMPTY, "Memory jar (empty)"); item(JAR_PARTIAL, "Memory jar"); item(JAR_FULL, "Memory jar (full)"); item(CORE_FRAGMENT_ITEM, "Core memory fragment");
        for (int i = 0; i < 5; i++) item(NAMED_BOTS[i], "Memory-storage bot (" + BOT_NAME[i] + ")");
        item(BACKUP_BOT, "Memory-storage bot"); item(MEMORY_STRAND, "Memory strand"); item(MEMORY_SHARD, "Memory shard");
        String[] names = {"Faded memories", "Lustrous memories", "Brilliant memories", "Radiant memories", "Luminous memories", "Incandescent memories",
                "Aagi", "Seren", "Juna", "Sword of Edicts", "Cres"};
        for (Memory m : Memory.values()) npc(m.npc, names[m.ordinal()], "Harvest");
        npc(ARCHIVIST, "The Archivist", "Talk to"); npc(CORE_FRAGMENT_NPC, "Core memory fragment", "Capture"); npc(KNOWLEDGE_FRAGMENT, "Knowledge fragment", "Capture");
        npc(BUTTERFLY, "Recollection butterfly", null);
        object(POOL_SURFACE, "Pool", "Enter"); object(POOL_HALL, "Pool", "Enter"); object(JAR_DEPOT, "Jar depot", "Take-from");
        object(UNSTABLE_RIFT, "Unstable rift", "Offer-memory"); object(PLINTH, "Plinth", "Interact");
    }
    private static void item(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || !name.equals(d.getName())) throw new IllegalStateException("Hall of Memories item " + id + " is not " + name);
    }
    private static void npc(int id, String name, String option) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null || !name.equals(d.getName()) || (option != null && (d.menuOptions == null || !option.equals(d.menuOptions[0]))))
            throw new IllegalStateException("Hall of Memories npc " + id + " is not " + name);
    }
    private static void object(int id, String name, String option) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || !name.equals(d.name) || !option.equals(firstOption(d.options))) throw new IllegalStateException("Hall of Memories object " + id + " is not " + name);
    }

    // ------------------------------------------------------------------ objects
    public static boolean object(Player p, WorldObject o, int option) {
        if (!handlesObject(o, option) || !p.isNative950()) return false;
        if (Native950DivinationMemorial.handlesObject(o, option)) return Native950DivinationMemorial.object(p, o, option);
        switch (o.getId()) {
            case POOL_SURFACE: return enter(p);
            case POOL_HALL: return move(p, SURFACE_ARRIVAL, "You climb out of the pool and return to the Memorial to Guthix.");
            case JAR_DEPOT: return takeJars(p);
            case UNSTABLE_RIFT: return p.getActionManager().setAction(new OfferJars(o));
            case PLINTH: return placeFragment(p, o);
            default: return false;
        }
    }
    static boolean enter(Player p) {
        if (p.getSkills().getLevel(Skills.DIVINATION) < LEVEL) { p.sendMessage("You need a Divination level of " + LEVEL + " to enter the Hall of Memories."); return false; }
        Native950Divination.populateRegion(HALL_REGION);
        if (!move(p, HALL_ARRIVAL, "You enter the pool and descend into the Hall of Memories.")) return false;
        State s = state(p);
        if (!s.welcomed) welcome(p, s);
        return true;
    }
    /** First entry: "two memory jars (one empty, one full) and a memory-storage bot (Aagi)". */
    static boolean welcome(Player p, State s) {
        Item[] gift = {new Item(JAR_EMPTY, 1), new Item(JAR_FULL, 1), new Item(NAMED_BOTS[0], 1)};
        if (!Native950Skilling.canGiveItems(p, gift)) { p.sendMessage("The Archivist has something for you. Make room for three items and speak to the Archivist."); return false; }
        if (!Native950Skilling.giveItems(p, gift)) return false;
        s.welcomed = true; s.botIssued = true; s.botsDone = 0; Arrays.fill(s.botCount, 0); save(p, s);
        p.sendMessage("The Archivist hands you an empty memory jar, a full memory jar and a memory-storage bot (Aagi).");
        return true;
    }
    static boolean move(Player p, WorldTile to, String message) {
        World.getRegion(to.getRegionId(), true);
        if (!p.getControlerManager().processObjectTeleport(to)) return false;
        p.getActionManager().forceStop(); if (p.getNative950Combat() != null) p.getNative950Combat().stop(p);
        p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(new WorldTile(to));
        if (message != null) p.sendMessage(message);
        return true;
    }
    /** Memory strand "Teleport": to the Memorial to Guthix (wiki pin of the strand teleport, 2264,3554). */
    public static boolean strandTeleport(Player p) {
        // SKILLS11P2: after the first prestige the strand teleport goes to the fountain of energy (Memorial to Guthix#Prestige).
        return Native950DivinationMemorial.teleport(p);
    }
    /** APPROX (wiki silent on the amount): the depot fills every free backpack slot with empty jars. */
    static boolean takeJars(Player p) {
        int free = p.getInventory().getFreeSlots();
        if (free <= 0) { p.sendMessage("You have no room for any memory jars."); return false; }
        if (!Native950Skilling.giveItem(p, JAR_EMPTY, free)) return false;
        p.sendMessage("You take " + free + " empty memory jar" + (free == 1 ? "" : "s") + " from the depot.");
        return true;
    }
    static synchronized boolean placeFragment(Player p, WorldObject o) {
        int index = -1;
        for (int i = 0; i < PLINTHS.length; i++) if (PLINTHS[i][0] == o.getX() && PLINTHS[i][1] == o.getY()) index = i;
        if (index < 0) return false;
        if (PLINTH_FILLED[index] || budMemory != null) { p.sendMessage("This plinth already holds a core memory fragment."); return false; }
        if (!p.getInventory().containsItem(CORE_FRAGMENT_ITEM, 1)) { p.sendMessage("You need a core memory fragment to place on the plinth."); return false; }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(CORE_FRAGMENT_ITEM, 1)}, new Item[0])) return false;
        PLINTH_FILLED[index] = true;
        PLINTH_MAP[index] = o; plinthScenery(index, true); // SKILLS11P2: the plinth shows its active form
        p.getSkills().addXp(Skills.DIVINATION, Native950DivinationBoosts.experience(p, PLINTH_XP));
        p.sendMessage("You place the core memory fragment on the plinth. (" + filledPlinths() + "/6)");
        if (filledPlinths() == PLINTH_FILLED.length && budCooldown == 0) openBud();
        return true;
    }

    /** Unstable rift "Offer-memory": one full jar every 2.4 seconds for 3,400 experience. */
    static final class OfferJars extends Action {
        final WorldObject rift; boolean stopped;
        OfferJars(WorldObject rift) { this.rift = rift; }
        boolean valid(Player p) { return !stopped && Native950Mining.current(rift) && Native950Mining.inReach(p, rift) && Native950Runecrafting.stationary(p) && !Native950Thieving.underCombat(p); }
        @Override public boolean start(Player p) {
            if (!p.getInventory().containsItem(JAR_FULL, 1)) { p.sendMessage("You don't have any full memory jars to offer."); return false; }
            if (!valid(p)) return false;
            p.setNextFaceWorldTile(rift); setActionDelay(p, 1); return true;
        }
        @Override public boolean process(Player p) { return valid(p) && p.getInventory().containsItem(JAR_FULL, 1); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            if (!Native950Skilling.exchange(p, new Item[]{new Item(JAR_FULL, 1)}, new Item[0])) return -1;
            p.getSkills().addXp(Skills.DIVINATION, Native950DivinationBoosts.experience(p, JAR_XP));
            p.setNextAnimation(new Animation(21234)); p.setNextGraphics(new Graphics(4240));
            if (!p.getInventory().containsItem(JAR_FULL, 1)) { p.sendMessage("You have offered all of your full memory jars to the rift."); return -1; }
            return RIFT_TICKS;
        }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); }
    }

    // ------------------------------------------------------------------ NPCs
    public static boolean interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(n, option)) return false;
        if (Native950DivinationMemorial.handlesNpc(n, option)) return Native950DivinationMemorial.interactNpc(p, n, option);
        Memory m = Memory.of(n.getId());
        if (m != null) {
            if (option == 3) return inspectCore(p, m);
            return p.getActionManager().setAction(new Harvest(n, m));
        }
        if (n.getId() == KNOWLEDGE_FRAGMENT) return captureKnowledge(p, n);
        if (n.getId() == CORE_FRAGMENT_NPC) return captureCoreFragment(p, n);
        if (n.getId() == ARCHIVIST) {
            if (option == 3) return checkRecovery(p);
            if (option == 4) return archive(p);
            return talk(p, n);
        }
        return false;
    }
    static boolean inspectCore(Player p, Memory m) {
        State s = state(p); int bit = 1 << (m.ordinal() - Memory.AAGI.ordinal());
        boolean first = (s.coresSeen & bit) == 0; s.coresSeen |= bit; save(p, s);
        p.sendMessage("You watch Guthix's memory of " + NPCDefinitions.getNPCDefinitions(m.npc).getName() + " play out.");
        if (first && s.coresSeen == 31) p.sendMessage("You have learned about all five core memories.");
        return true;
    }
    static synchronized boolean captureKnowledge(Player p, NPC n) {
        if (!KNOWLEDGE.containsKey(n) || n.hasFinished() || !Native950Divination.npcReach(p, n)) return false;
        KNOWLEDGE.remove(n); remove(n);
        p.getSkills().addXp(Skills.DIVINATION, Native950DivinationBoosts.experience(p, knowledgeXp(p.getSkills().getLevel(Skills.DIVINATION))));
        p.sendMessage("You capture the knowledge fragment.");
        return true;
    }
    static synchronized boolean captureCoreFragment(Player p, NPC n) {
        if (!FRAGMENTS.contains(n) || n.hasFinished() || !Native950Divination.npcReach(p, n)) return false;
        if (!Native950Skilling.giveItems(p, new Item[]{new Item(CORE_FRAGMENT_ITEM, 1)})) { p.sendMessage("You have no room for the core memory fragment."); return false; }
        FRAGMENTS.remove(n); remove(n);
        p.sendMessage("You capture the core memory fragment.");
        return true;
    }
    /** APPROX (wiki silent): core memory fragments "behave similar to chronicle fragments": 1/60 per successful Hall splash, beside the player. */
    public static final int CORE_FRAGMENT_ODDS = 60;
    static synchronized NPC spawnCoreFragment(Player p) {
        if (FRAGMENTS.size() >= 3) return null;
        for (int[] step : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}}) {
            WorldTile t = p.transform(step[0], step[1], 0);
            if (!World.isFloorFree(t.getPlane(), t.getX(), t.getY())) continue;
            NPC n = place(CORE_FRAGMENT_NPC, t, 0); FRAGMENTS.add(n);
            p.sendMessage("A core memory fragment breaks away from the memory!");
            return n;
        }
        return null;
    }

    static boolean talk(Player p, NPC n) {
        State s = state(p);
        String line;
        if (!s.welcomed) line = welcome(p, s) ? "Recovery unit! Take these jars and this storage bot. Fill the jars from Guthix's memories and offer them to the rift."
                : "Recovery unit, make room in your pack and I will give you jars and a storage bot.";
        else if (!s.botIssued || !hasBot(p, s)) line = issueBot(p, s);
        else line = "Fill your memory jars from the memories around the hall and offer them to the unstable rift. Bring charged storage bots to me.";
        p.getDialogueManager().startDialogue(new Line(n.getId(), line));
        return true;
    }
    /** The bot item the player should hold now. */
    public static int currentBotItem(State s) { return s.botsDone < 5 ? NAMED_BOTS[s.botsDone] : BACKUP_BOT; }
    static boolean hasBot(Player p, State s) { return p.getInventory().containsItem(currentBotItem(s), 1); }
    static String issueBot(Player p, State s) {
        final int id=currentBotItem(s),need=s.botsDone<5?BOT_MEMORY[s.botsDone].level:LEVEL;
        if(Native950QuestExchange.owns(p,id))return "How do you expect me to analyse the recovery process if you don't have the bot with you?";
        if(p.getSkills().getLevel(Skills.DIVINATION)<need)return "You need a Divination level of "+need+" before I can give you the next memory-storage bot.";
        final byte[] before=s.encode();final State next;
        try{next=State.decode(before);}catch(IOException impossible){return "Your memory-storage recovery data is unavailable.";}
        Arrays.fill(next.botCount,0);next.botIssued=true;
        boolean given=Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(id,1)},()->0,
                ()->Arrays.equals(before,state(p).encode())&&!Native950QuestExchange.owns(p,id)&&p.getSkills().getLevel(Skills.DIVINATION)>=need,
                ()->save(p,next));
        if(!given)return "Make room in your pack for a memory-storage bot.";
        return "Take this memory-storage bot. It recovers data while you harvest memories in this hall.";
    }
    static boolean checkRecovery(Player p) { return Native950DivinationHallUi.open(p,archivist()); }
    public static String botProgress(State s) {
        if (s.botsDone < 5) return "Memory-storage bot (" + BOT_NAME[s.botsDone] + "): " + s.botCount[s.botsDone] + "/" + NAMED_BOT_TARGET + " "
                + BOT_MEMORY[s.botsDone].name().toLowerCase(Locale.ROOT) + " memories recovered.";
        StringBuilder b = new StringBuilder("Memory-storage bot:");
        for (int i = 0; i < 5; i++) b.append(i == 0 ? " " : ", ").append(BOT_MEMORY[i].name().toLowerCase(Locale.ROOT)).append(' ').append(s.botCount[i]).append('/').append(BACKUP_BOT_TARGET);
        return b.append('.').toString();
    }
    public static boolean botCharged(State s) {
        if (s.botsDone < 5) return s.botCount[s.botsDone] >= NAMED_BOT_TARGET;
        for (int c : s.botCount) if (c < BACKUP_BOT_TARGET) return false;
        return true;
    }
    /** Archivist "Archive": hand in a charged bot; the reward and the next bot per the wiki bot pages. */
    static boolean archive(Player p) {
        State s = state(p);
        if (!s.botIssued || !hasBot(p, s)) { p.sendMessage("You have no memory-storage bot to hand in."); return false; }
        if (!botCharged(s)) { p.sendMessage("Your memory-storage bot has not finished recovering data. " + botProgress(s)); return false; }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(currentBotItem(s), 1)}, new Item[0])) return false;
        double xp;
        if (s.botsDone < 5) {
            xp = NAMED_BOT_XP[s.botsDone];
            p.sendMessage("The Archivist recovers Guthix's memory of " + (s.botsDone == 3 ? "the Sword of Edicts" : BOT_NAME[s.botsDone]) + ". " + perkMessage(s.botsDone));
            s.coresSeen |= 1 << s.botsDone; s.botsDone++;
        } else { xp = BACKUP_BOT_XP; s.backupBots++; p.sendMessage("The Archivist archives the backup data. You have handed in " + s.backupBots + " memory-storage bot" + (s.backupBots == 1 ? "" : "s") + "."); }
        Arrays.fill(s.botCount, 0); s.botIssued = false; save(p, s);
        p.getSkills().addXp(Skills.DIVINATION, Native950DivinationBoosts.experience(p, xp));
        String next = issueBot(p, s);
        if (!s.botIssued) p.sendMessage(next);
        return true;
    }
    static String perkMessage(int bot) {
        switch (bot) {
            case 0: return "You can now have one more Memorial to Guthix effect active at a time.";
            case 1: return "You now gain more memory strands.";
            case 2: return "You now have an increased chance to spawn a chronicle fragment.";
            case 3: return "Faded memories now fill your memory jars twice as fast.";
            default: return "You now gain an extra divine energy when converting memories.";
        }
    }

    /** Harvest a Hall memory: needs a jar, pays the wiki XP and jar fill per splash. */
    static final class Harvest extends Action {
        final NPC npc; final Memory memory; final WorldTile anchor; boolean stopped;
        Harvest(NPC npc, Memory memory) { this.npc = npc; this.memory = memory; this.anchor = new WorldTile(npc); }
        boolean valid(Player p, boolean tell) {
            if (stopped || npc.hasFinished() || !npc.matches(anchor) || !Native950Runecrafting.stationary(p) || Native950Thieving.underCombat(p) || !Native950Divination.npcReach(p, npc)) return false;
            if (!memory.core && p.getSkills().getLevel(Skills.DIVINATION) < memory.level) { if (tell) p.sendMessage("You need a Divination level of " + memory.level + " to harvest from these memories."); return false; }
            if (!p.getInventory().containsItem(JAR_EMPTY, 1) && !p.getInventory().containsItem(JAR_PARTIAL, 1)) { if (tell) p.sendMessage("You need an empty memory jar to harvest these memories. Take some from the jar depot."); return false; }
            return true;
        }
        @Override public boolean start(Player p) { if (!valid(p, true)) return false; animate(p); setActionDelay(p, memory.ticks()); return true; }
        @Override public boolean process(Player p) { return valid(p, true); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            splash(p, npc, memory);
            animate(p);
            return valid(p, false) ? memory.ticks() : -1;
        }
        void animate(Player p) { p.setNextAnimation(new Animation(21231)); p.setNextFaceEntity(npc); }
        @Override public void stop(Player p) { stopped = true; p.setNextAnimation(new Animation(-1)); p.setNextFaceEntity(null); }
    }
    /** One splash: success (full XP, jar fill, bot credit, byproduct rolls) or failure (half XP only). Returns true on success. */
    static boolean splash(Player p, NPC target, Memory m) {
        int level = p.getSkills().getLevel(Skills.DIVINATION);
        boolean success = roll(successChance(level, m));
        double xp = success ? m.xp : m.xp / 2;
        p.getSkills().addXp(Skills.DIVINATION, Native950DivinationBoosts.experience(p, xp));
        Native950Urns.fill(p, Skills.DIVINATION, m.level, xp); Native950SkillingPets.timed(p, Skills.DIVINATION, m.ticks());
        p.setNextGraphics(new Graphics(4235));
        if (!success) return false;
        fillJar(p, fill(p, m));
        State s = state(p);
        if (m.botType >= 0 && s.botIssued && hasBot(p, s)) {
            int cap = s.botsDone < 5 ? (s.botsDone == m.botType ? NAMED_BOT_TARGET : 0) : BACKUP_BOT_TARGET;
            if (s.botCount[m.botType] < cap) {
                s.botCount[m.botType]++; save(p, s);
                if (botCharged(s)) p.sendMessage("Your memory-storage bot is fully charged. Hand it to the Archivist.");
            }
        }
        if (blessed(p) && roll(RECOLLECTION_SHARD_CHANCE) && Native950Skilling.giveItems(p, new Item[]{new Item(MEMORY_SHARD, 1)})) p.sendMessage("You find a small fragment of a memory.");
        if (!m.core && (int) (random.getAsDouble() * CORE_FRAGMENT_ODDS) == 0) spawnCoreFragment(p);
        return true;
    }
    /** Adds {@code units} to the partial jar, turning empty jars into partial ones and full ones as it goes. */
    static void fillJar(Player p, int units) {
        State s = state(p);
        if (!p.getInventory().containsItem(JAR_PARTIAL, 1)) {
            s.jarProgress = 0;
            if (!Native950Skilling.exchange(p, new Item[]{new Item(JAR_EMPTY, 1)}, new Item[]{new Item(JAR_PARTIAL, 1)})) { save(p, s); return; }
        }
        s.jarProgress += units;
        while (s.jarProgress >= JAR_UNITS) {
            if (!Native950Skilling.exchange(p, new Item[]{new Item(JAR_PARTIAL, 1)}, new Item[]{new Item(JAR_FULL, 1)})) { s.jarProgress = JAR_UNITS - 1; break; }
            s.jarProgress -= JAR_UNITS;
            p.sendMessage("Your memory jar is full.");
            // "1 jar + 17% on 2nd jar": the overflow carries into the next empty jar, and is lost if there is none.
            if (s.jarProgress > 0 && !Native950Skilling.exchange(p, new Item[]{new Item(JAR_EMPTY, 1)}, new Item[]{new Item(JAR_PARTIAL, 1)})) s.jarProgress = 0;
        }
        save(p, s);
    }

    // ------------------------------------------------------------------ recollection butterflies
    /** APPROX (wiki silent): the shard chance while blessed; 5% per successful splash here. */
    public static final double RECOLLECTION_SHARD_CHANCE = 0.05;
    private static final String BLESSING = "native950.divination.recollection";
    static boolean blessed(Player p) {
        Object until = p.getTemporaryAttributtes().get(BLESSING);
        return until instanceof Integer && (Integer) until > worldTicks;
    }
    /** Per-player tick seam (Native950Interactions.beginTick): butterflies bless players who come close. */
    public static void tick(Player p) {
        Native950DivinationPorter.tick(p);
        Native950DivinationLocations.tick();
        Native950DivinationCacheBoost.tick(p);
        Native950DivinationMemorial.tick(p); // SKILLS11P2: memorial butterflies and multiloc varbits
        if (p == null || !p.isNative950() || !populated || !inHall(p)) return;
        synchronized (Native950DivinationHall.class) {
            for (NPC b : BUTTERFLY_NPCS) if (!b.hasFinished() && p.withinDistance(b, 2)) {
                if (!blessed(p)) p.sendMessage("By being in close proximity to the butterfly, the dust grants a blessing of recollection");
                p.getTemporaryAttributtes().put(BLESSING, worldTicks + BLESSING_TICKS);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ items
    public static boolean item(Player p, int slot, int id, String option) {
        if (!handlesItem(id, option)) return false;
        if (Native950DivinationMemorial.handlesItem(id, option)) return Native950DivinationMemorial.item(p, slot, id, option);
        if (Native950DivinationPorter.handlesItem(id, option)) return Native950DivinationPorter.checkItems(p);
        if (id == MEMORY_STRAND) return strandTeleport(p);
        if (id == CORE_FRAGMENT_ITEM) { p.sendMessage("A fragment of a core memory that can be placed onto a plinth within the Hall of Memories."); return true; }
        State s = state(p);
        if (id == JAR_PARTIAL) { p.sendMessage("Your memory jar is " + String.format(Locale.ROOT, "%.1f", s.jarProgress / 10.0) + "% full."); return true; }
        if (id != currentBotItem(s)) { p.sendMessage("This memory-storage bot holds no recovered data."); return true; }
        p.sendMessage(botProgress(s));
        return true;
    }

    /** Continue-only NPC chat line. */
    static final class Line extends Dialogue {
        final int npc; final String text;
        Line(int npc, String text) { this.npc = npc; this.text = text; }
        @Override public void start() { sendNPCDialogue(npc, NORMAL, text); }
        @Override public void run(int interfaceId, int componentId) { end(); }
        @Override public void finish() { }
    }
}
