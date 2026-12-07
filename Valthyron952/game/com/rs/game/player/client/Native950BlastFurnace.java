package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.Hit;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.*;

/**
 * SKILLS11: the Blast Furnace in Keldagrim (RS3 wiki "Blast Furnace", fetched 28 Sep 2026), operated solo on the real
 * map objects (map probe tools/skills11/BlastFurnaceScan.java: conveyor belt 9100 @1943,4967, pedals 9097 @1947,4966,
 * coke 9088 @1950,4964, stove 9085 @1948,4963, pump 9090 @1950,4961, temperature gauge 9089 @1945,4961, sink 9143
 * @1942,4956, bar dispenser multiloc 9092 @1940,4963 driven by varbit 3622 -> 9093 Search / 9094 pouring / 9095 Cool / 9096 Take).
 *
 * <p>Wiki rules implemented: steel, mithril, adamant and rune bars "without using secondary ore (coal or luminite)"; 60
 * Smithing (non-boostable) or a fee of 2,500 coins for 10 minutes, halved by a worn ring of charos (a), expiring on logout;
 * Firemaking 30 to refuel, Strength 30 to pump, Agility 30 to pedal; "maximum of 28 ore per player"; "A player cannot add
 * ore if there are 28 bars of the same type in the bar dispenser" with "You should check and see if the other bars have
 * smelted before adding more."; a spade (not the tool belt's) carries coke; about 30 spadefuls fit the stove; bars are made
 * "as soon as the needle reaches green"; pumping in the red zone deals 20% of maximum life points and stops the pump; the
 * dispenser's bars are cooled with a bucket of water before they can be taken; experience 17.5 / 30 / 37.5 / 50 per steel /
 * mithril / adamant / rune bar ("Experience" table).
 *
 * <p>APPROX (wiki silent): the gauge only moves while the pump is worked (+10/+6/+3 temperature per tick on a hot/warm/cold
 * stove, green from 60, red from 80 on a 0-100 gauge), the furnace cools completely when pumping stops, pedalling takes one
 * 3-tick cycle, and the stove burns one spadeful per {@link #BURN_TICKS} ticks (wiki: it "constantly burns through them whether
 * the pumps are being operated or not"; the rate is silent). SKILLS15 smithing: the stove's grate is the world-shared loc
 * 9085/9086/9087 (cold/warm/hot, {@link #syncStove}) and the dispenser shows its pouring form 9094 (the loc's own animation 2440)
 * for {@link #POUR_TICKS} ticks before the bars sit hot.
 * SKILLS11P2: drive belt/cog/pipe breakage (world-shared broken forms 9103/9105/9117/9121, Crafting 30 + hammer, 50 Crafting
 * XP), the other-skill experience table (Agility 2/s pedalling, Strength 4/s pumping, Firemaking 5 per load), the Foreman's
 * fee (Talk to) and Ordan's free unnoting of ores up to runite. Break chances are APPROX (wiki: "occasionally").
 * SKILLS15: the machinery is shared (see {@link Shared}); ore, belt, pot and dispenser stay per player; helpers earn "1 xp/bar loaded
 * (by any other person)"; the dispenser varbits are written natively; Take opens the Bar Stock interface 28, Read opens the
 * temperature gauge interface 30, and the Foreman talks through his transcript (plan interface 29, fee, blast fusion hammer).
 */
public final class Native950BlastFurnace {
    private Native950BlastFurnace() { }
    static final int BELT = 9100, PEDALS = 9097, COKE = 9088, STOVE = 9085, PUMP = 9090, GAUGE = 9089, SINK = 9143, DISPENSER = 9092;
    static final int DISPENSER_VARBIT = 3622, EMPTY = 0, POURING = 1, HOT = 2, COOL = 3;
    /**
     * SKILLS15 smithing: the stove's grate forms (wiki Blast Furnace "Stove": "The colour of the grate on top of the stove indicates
     * the amount of coke" - Cold "around 0-2 spadefuls", Warm "around 3-11 spadefuls", Hot "around 12+ spadefuls"; Strategies:
     * "until the colour of the three lines on top of the stove is red"). CACHE-PROVEN order (probes/smithing/StoveForms.java): the
     * three "Stove|Refuel" locs share model 9049; the map's 9085 recolours the grate 5958 -> 7975 (hue 7, lightness 39: dark, cold),
     * 9086 keeps the model's orange (warm) and 9087 recolours it to 3005 (hue 2, saturation 7, lightness 61: red, hot). The grate
     * is one world-shared loc, like the broken machine parts.
     */
    static final int STOVE_WARM = 9086, STOVE_HOT = 9087, STOVE_X = 1948, STOVE_Y = 4963;
    /** APPROX (wiki: the stove "constantly burns through them whether the pumps are being operated or not"; rate silent): one spadeful per 5 ticks. */
    static final int BURN_TICKS = 5;
    /** APPROX (wiki silent): the dispenser shows its pouring form (9094, loc animation 2440) for 3 ticks before the bars sit hot. */
    static final int POUR_TICKS = 3;
    static final int SPADE = 952, SPADEFUL = 6448, BUCKET = 1925, WATER = 1929, COINS = 995, CHAROS_A = 6465;
    static final int FEE = 2500, ACCESS_MS = 10 * 60 * 1000, CAPACITY = 28, STOVE_CAPACITY = 30, GREEN = 60, RED = 80;
    /** {ore, bar, Smithing level, XP x10} (Blast Furnace "Experience"; Smithing smelting levels). */
    static final int[][] BARS = {{440, 2353, 20, 175}, {447, 2359, 30, 300}, {449, 2361, 40, 375}, {451, 2363, 50, 500}};
    private static final Object KEY = new Object();
    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        NAMES.put(SPADE, "Spade"); NAMES.put(SPADEFUL, "Spadeful of coke"); NAMES.put(BUCKET, "Bucket"); NAMES.put(WATER, "Bucket of water");
        NAMES.put(COINS, "Coins"); NAMES.put(CHAROS_A, "Ring of charos (a)"); NAMES.put(440, "Iron ore"); NAMES.put(447, "Mithril ore");
        NAMES.put(449, "Adamantite ore"); NAMES.put(451, "Runite ore"); NAMES.put(2353, "Steel bar"); NAMES.put(2359, "Mithril bar");
        NAMES.put(2361, "Adamant bar"); NAMES.put(2363, "Rune bar");
    }
    private static final Map<Integer, String> OBJECTS = new HashMap<>();
    static {
        OBJECTS.put(BELT, "Conveyor belt|Put-ore-on"); OBJECTS.put(PEDALS, "Pedals|Pedal"); OBJECTS.put(COKE, "Coke|Collect");
        OBJECTS.put(STOVE, "Stove|Refuel"); OBJECTS.put(PUMP, "Pump|Operate"); OBJECTS.put(GAUGE, "Temperature gauge|Read"); OBJECTS.put(SINK, "Sink|Fill");
        OBJECTS.put(STOVE_WARM, "Stove|Refuel"); OBJECTS.put(STOVE_HOT, "Stove|Refuel"); // SKILLS15 smithing: the grate's warm and hot forms
        OBJECTS.put(9103, "Drive belt|Repair"); OBJECTS.put(9105, "Cogs|Repair"); OBJECTS.put(9117, "Pipes|Repair"); OBJECTS.put(9121, "Pipes|Repair"); // SKILLS11P2
    }
    private static Boolean verified;

    static final class State {
        final Map<Integer, Integer> belt = new LinkedHashMap<>(), pot = new LinkedHashMap<>(), dispenser = new LinkedHashMap<>();
        int dispenserState; long accessUntil; boolean pumping; // SKILLS15: coke and temperature live in the shared FURNACE
        int ore() { int n = 0; for (int v : belt.values()) n += v; for (int v : pot.values()) n += v; return n; }
    }
    /**
     * SKILLS15 smithing: the Blast Furnace machinery is shared by everyone inside (wiki Blast Furnace: "The Blast Furnace is more
     * efficient when used by a team as multiple players can assume different roles"; Foreman: "The blast furnace will only work if
     * there is a group of people keeping it going"). Stove coke, temperature and the pump are one machine; anyone pedalling moves
     * everyone's belt ore into the pot; when the needle reaches green every player's pot is smelted. Workers (anyone who pedalled,
     * pumped, refuelled or repaired within {@link #WORKER_MS}) gain "1 xp/bar loaded (by any other person)" (Experience table;
     * Foreman: "everyone working the furnace will get a bit of experience at smithing whenever anyone smelts ore in it").
     */
    static final class Shared { int coke, temperature; final Map<Player, Long> workers = new WeakHashMap<>(); }
    static final Shared FURNACE = new Shared();
    /** SKILLS15 smithing: the map's cold stove and the warm/hot form currently spawned over it (null = the map's). */
    static WorldObject stoveMap, stoveSpawned;
    static WorldTask burner;
    static int stoveForm(int coke) { return coke >= 12 ? 2 : coke >= 3 ? 1 : 0; }
    static boolean stoveLoc(int id) { return id == STOVE || id == STOVE_WARM || id == STOVE_HOT; }
    /** SKILLS15 smithing: wiki Blast Furnace infobox "music = Have a Blast" (track 325, "This track unlocks during Blast Furnace."); the furnace square 1920-1983 x 4928-4991 (region 7757) has no name in the regional list. */
    static final int MUSIC_REGION = 7757;
    public static String areaMusic(int regionId) { return regionId == MUSIC_REGION ? "Have a Blast" : null; }
    static WorldObject mapObject(int id, int x, int y) {
        com.rs.game.Region r = com.rs.game.World.getRegion(new com.rs.game.WorldTile(x, y, 0).getRegionId(), true);
        List<WorldObject> all = r.getAllObjects();
        if (all != null) for (WorldObject o : all) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == 0) return o;
        return null;
    }
    /** Swaps the world-shared grate loc to the form the coke level names; everyone's scene receives it (LOC_ADD_CHANGE). */
    static synchronized void syncStove() {
        int form = stoveForm(FURNACE.coke);
        if (stoveMap == null && (stoveMap = mapObject(STOVE, STOVE_X, STOVE_Y)) == null) return;
        int current = stoveSpawned == null ? 0 : stoveSpawned.getId() == STOVE_HOT ? 2 : 1;
        if (current == form) return;
        if (form == 0) { com.rs.game.World.spawnObject(stoveMap); stoveSpawned = null; return; }
        WorldObject o = new WorldObject(stoveMap); o.setId(form == 2 ? STOVE_HOT : STOVE_WARM);
        com.rs.game.World.spawnObject(o); stoveSpawned = o;
    }
    /** The stove burns coke on its own: one spadeful per {@link #BURN_TICKS} ticks until it is empty (then the task ends). */
    static synchronized void burn() {
        if (burner != null || FURNACE.coke <= 0) return;
        burner = new WorldTask() { @Override public void run() { synchronized (Native950BlastFurnace.class) { if (FURNACE.coke > 0) FURNACE.coke--; syncStove(); if (FURNACE.coke <= 0) { stop(); burner = null; } } } };
        WorldTasksManager.schedule(burner, BURN_TICKS - 1, BURN_TICKS - 1);
    }
    /** APPROX (wiki silent): a worker counts as helping for one minute after their last machine action. */
    static final long WORKER_MS = 60_000L;
    static java.util.function.LongSupplier clock = System::currentTimeMillis;
    static long tick() { return clock.getAsLong(); }
    static void worked(Player p) { synchronized (FURNACE) { FURNACE.workers.put(p, tick()); } }
    static boolean inside(Player p) { return p != null && p.getPlane() == 0 && p.getX() >= 1930 && p.getX() <= 1960 && p.getY() >= 4950 && p.getY() <= 4975; }
    /** Everyone currently inside the Blast Furnace whose furnace state exists. */
    static List<Player> present() {
        List<Player> out = new ArrayList<>();
        for (Player o : com.rs.game.World.getPlayers()) if (o != null && !o.hasFinished() && inside(o) && o.getTemporaryAttributtes().get(KEY) instanceof State) out.add(o);
        return out;
    }
    static State state(Player p) {
        Object v = p.getTemporaryAttributtes().get(KEY);
        if (v instanceof State) return (State) v;
        State s = new State(); p.getTemporaryAttributtes().put(KEY, s); return s;
    }

    /** Every item and object name, the multiloc's varbit and its four forms, checked against the 2721 cache. */
    static synchronized boolean verified() {
        if (verified != null) return verified;
        boolean ok = true;
        try {
            for (Map.Entry<Integer, String> e : NAMES.entrySet()) ok &= e.getValue().equals(ItemDefinitions.getItemDefinitions(e.getKey()).getName());
            for (Map.Entry<Integer, String> e : OBJECTS.entrySet()) {
                String[] want = e.getValue().split("\\|"); ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(e.getKey());
                ok &= want[0].equals(d.name) && d.options != null && want[1].equals(d.options[0]);
            }
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(DISPENSER);
            ok &= d.configFileId == DISPENSER_VARBIT && Arrays.equals(d.transforms, new int[]{9093, 9094, 9095, 9096, -1});
            String[] forms = {"Search", null, "Cool", "Take"};
            for (int i = 0; i < 4; i++) { ObjectDefinitions f = ObjectDefinitions.getObjectDefinitions(9093 + i); ok &= "Bar dispenser".equals(f.name) && Objects.equals(forms[i], f.options[0]); }
        } catch (RuntimeException unavailable) { ok = false; }
        verified = ok;
        return ok;
    }

    static boolean ours(WorldObject o) { return o != null && (OBJECTS.containsKey(o.getId()) || o.getId() == DISPENSER) && o.getPlane() == 0 && o.getX() >= 1930 && o.getX() <= 1960 && o.getY() >= 4950 && o.getY() <= 4975; }
    public static boolean accepts(Player p, WorldObject o, int option) {
        if (Native950SmithingWorkshop.accepts(p, o, option)) return true; // SKILLS11P2: Artisans' Workshop burst pipes share these hooks
        if (p == null || !p.isNative950() || option != 1 || !ours(o) || !verified()) return false;
        return o.getId() != DISPENSER || state(p).dispenserState != POURING;
    }
    /** The dispenser multiloc: the client names the form it draws (9093-9096) for this player's varbit. */
    public static boolean matches(WorldObject o, int id, Player p) {
        if (Native950SmithingWorkshop.pipe(o) >= 0) return Native950SmithingWorkshop.matches(o, id, p); // SKILLS11P2: burst pipe multilocs
        if (o != null && stoveLoc(o.getId()) && stoveLoc(id) && o.getX() == STOVE_X && o.getY() == STOVE_Y && o.getPlane() == 0) return true; // SKILLS15 smithing: a click naming the grate form the client last drew still means the stove after it changed
        return o != null && o.getId() == DISPENSER && p != null && ours(o) && id == 9093 + Math.min(3, state(p).dispenserState);
    }
    static boolean near(Player p, WorldObject o) { return Native950Production.Recipe.ready(p) && Native950Mining.current(o) && Native950Mining.inReach(p, o); }

    public static void use(Player p, WorldObject o, int option) {
        if (Native950SmithingWorkshop.pipe(o) >= 0) { Native950SmithingWorkshop.use(p, o); return; } // SKILLS11P2: mend a burst pipe
        if (!accepts(p, o, option) || !near(p, o)) return;
        p.setNextFaceWorldTile(o);
        switch (o.getId()) {
            case BELT: putOre(p); break;
            case PEDALS: pedal(p, o); break;
            case COKE: collectCoke(p); break;
            case STOVE: case STOVE_WARM: case STOVE_HOT: refuel(p); break; // SKILLS15 smithing: the grate's three forms
            case PUMP: pump(p, o); break;
            case GAUGE: Native950SmithingSkills15Ui.openGauge(p); p.sendMessage(gauge(FURNACE)); break; // SKILLS15: interface 30 (the needle reading stays a message: LIMIT)
            case SINK: fill(p); break;
            case 9103: case 9105: case 9117: case 9121: repair(p, o); break; // SKILLS11P2: broken parts
            default: dispenser(p); break;
        }
    }

    static int realLevel(Player p, int skill) { return p.getSkills().getLevelForXp(skill); }

    // ------------------------------------------------------------------ SKILLS11P2: other-skill XP and broken parts
    /** Blast Furnace "Experience" (other skills): Agility 2/s pedalling, Strength 4/s pumping, Firemaking 5 per load, Crafting 50 per repair. */
    static final double AGILITY_XP_PER_SECOND = 2, STRENGTH_XP_PER_SECOND = 4, FIREMAKING_XP_PER_LOAD = 5, REPAIR_XP = 50;
    static final int PEDAL_TICKS = 3;
    /** Break chances in [0,1000): APPROX (wiki: "occasionally break") 2% per pedal cycle (belt or cogs), 1% per pump tick (a pipe). */
    static final int BELT_BREAK = 20, PIPE_BREAK = 10;
    static java.util.Random rng = new java.util.Random();
    /** {whole id, broken id, x, y}: drive belt, cogs, west pipes, east pipes (map probe tools/skills11p2/BfPartsScan.java). */
    static final int[][] PARTS = {{9102, 9103, 1944, 4967}, {9104, 9105, 1945, 4967}, {9116, 9117, 1943, 4961}, {9120, 9121, 1947, 4961}};
    /** The broken replacements currently spawned (world-shared, like the furnace's machinery); null = working. */
    static final WorldObject[] broken = new WorldObject[4];
    static String belt(Player p) { return broken[0] != null ? "drive belt" : broken[1] != null ? "cogs" : null; }
    static WorldObject mapPart(int i) {
        com.rs.game.Region r = com.rs.game.World.getRegion(new com.rs.game.WorldTile(PARTS[i][2], PARTS[i][3], 0).getRegionId(), true);
        List<WorldObject> all = r.getAllObjects();
        if (all != null) for (WorldObject o : all) if (o.getId() == PARTS[i][0] && o.getX() == PARTS[i][2] && o.getY() == PARTS[i][3] && o.getPlane() == 0) return o;
        return null;
    }
    static synchronized boolean breakPart(int i) {
        if (broken[i] != null) return false;
        WorldObject whole = mapPart(i);
        if (whole == null) return false;
        WorldObject b = new WorldObject(PARTS[i][1], whole.getType(), whole.getRotation(), whole.getX(), whole.getY(), 0);
        com.rs.game.World.spawnObject(b);broken[i] = b;return true;
    }
    static int part(WorldObject o) { if (o != null) for (int i = 0; i < 4; i++) if (o.getId() == PARTS[i][1] && o.getX() == PARTS[i][2] && o.getY() == PARTS[i][3]) return i; return -1; }
    /** "These can be fixed with a hammer on the tool belt. 50 Crafting experience is awarded for each fix"; Crafting 30. */
    static boolean repair(Player p, WorldObject o) {
        int i = part(o);
        if (i < 0 || broken[i] == null) return false;
        if (p.getSkills().getLevel(Skills.CRAFTING) < 30) { p.sendMessage("You need level 30 Crafting to repair this."); return false; }
        if (!p.getInventory().containsItem(2347, 1) && !Native950Toolbelt.has(p, 2347)) { p.sendMessage("You need a hammer to repair this."); return false; }
        synchronized (Native950BlastFurnace.class) {
            if (broken[i] == null) return false;
            WorldObject whole = mapPart(i);
            if (whole != null) com.rs.game.World.spawnObject(whole); else com.rs.game.World.removeObject(broken[i]);
            broken[i] = null;
        }
        p.setNextAnimation(new Animation(898));worked(p);
        p.getSkills().addXp(Skills.CRAFTING, REPAIR_XP);
        p.sendMessage("You repair the " + (i == 0 ? "drive belt" : i == 1 ? "cogs" : "pipes") + "."); // APPROX text
        return true;
    }

    // ------------------------------------------------------------------ SKILLS11P2: Ordan and the foreman
    static final int ORDAN = 2564, FOREMAN = 2553;
    /** Ordan "can unnote ores (up to and including Runite) used on him, for free". */
    static final int[] ORES = {436, 438, 440, 442, 444, 453, 447, 449, 44820, 451};
    /** One marked hook in Native950Interactions.completeItemOnNpc: noted ore on Ordan. True = handled. */
    public static boolean ordan(Player p, com.rs.game.npc.NPC npc, int slot, int itemId) {
        return npc != null && ordan(p, npc.getId(), slot, itemId);
    }
    static boolean ordan(Player p, int npcId, int slot, int itemId) {
        if (p != null && npcId == FOREMAN && Native950SmithingSkills15Foreman.itemOnForeman(p, itemId)) return true; // SKILLS15: hammer trade-in
        if (p == null || npcId != ORDAN) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(itemId);
        int base = d == null || d.certTemplateId < 0 ? -1 : d.certId;
        boolean ore = false; for (int id : ORES) ore |= id == base;
        if (!ore) { p.sendMessage("Ordan only unnotes ore, up to and including runite."); return true; } // APPROX text
        Item held = p.getInventory().getItem(slot);
        int n = held == null || held.getId() != itemId ? 0 : (held.getAmount() <= p.getInventory().getFreeSlots() + 1 ? held.getAmount() : p.getInventory().getFreeSlots());
        if (n <= 0) { p.sendMessage("You don't have enough backpack space."); return true; }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(itemId, n)}, fill(base, n))) return true;
        p.sendMessage("Ordan unnotes " + n + " " + ItemDefinitions.getItemDefinitions(base).getName().toLowerCase(Locale.ROOT) + " for you."); // APPROX text
        return true;
    }
    static boolean handlesNpc(com.rs.game.npc.NPC npc, int option) {
        if (npc == null || npc.getId() != FOREMAN || option < 1 || option > 5) return false;
        String op = npc.getNative950MenuOption(option);
        return op != null && op.toLowerCase(Locale.ROOT).startsWith("talk");
    }
    static List<Native950ProductionMenu.Choice> foremanChoices(Player p) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        if (realLevel(p, Skills.SMITHING) >= 60) return choices;
        Item ring = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_RING);
        int fee = ring != null && ring.getId() == CHAROS_A ? FEE / 2 : FEE;
        choices.add(new Native950ProductionMenu.Choice("Pay " + String.format(Locale.ROOT, "%,d", fee) + " coins to use the furnace for ten minutes", () -> payFee(p)));
        choices.add(new Native950ProductionMenu.Choice("No thanks.", () -> { }));
        return choices;
    }
    static void interactNpc(Player p, com.rs.game.npc.NPC npc, Native950ProductionMenu menu) {
        if (Native950SmithingSkills15Foreman.talk(p, npc)) return; // SKILLS15: Transcript:Blast Furnace Foreman (plan interface 29, fee, blast fusion hammer)
        List<Native950ProductionMenu.Choice> choices = foremanChoices(p);
        if (choices.isEmpty() || menu == null) { p.sendMessage("The foreman nods: you know your way around a furnace."); return; } // APPROX text
        menu.openChoices("Blast Furnace Foreman", choices);
    }

    /** 60 Smithing (not boostable), or paid access: 2,500 coins for 10 minutes, 1,250 with a ring of charos (a). */
    static boolean access(Player p) {
        State s = state(p);
        if (realLevel(p, Skills.SMITHING) >= 60 || System.currentTimeMillis() < s.accessUntil) return true;
        // SKILLS11P2: the fee is paid to the Blast Furnace Foreman ("He will, however, allow players without the requirements
        // to use it for 2500 coins per 10 minutes"), not taken at the belt.
        p.sendMessage("You need level 60 Smithing to use the Blast Furnace. The foreman will let you use it for ten minutes for a fee.");
        return false;
    }
    /** SKILLS11P2: the Blast Furnace Foreman's fee (Talk to). */
    static boolean payFee(Player p) {
        State s = state(p);
        if (realLevel(p, Skills.SMITHING) >= 60) { p.sendMessage("You're skilled enough to use the furnace without paying."); return false; } // APPROX text
        if (System.currentTimeMillis() < s.accessUntil) { p.sendMessage("You've already paid to use the furnace."); return false; } // APPROX text
        Item ring = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_RING);
        int fee = ring != null && ring.getId() == CHAROS_A ? FEE / 2 : FEE;
        if (!p.getInventory().containsItem(COINS, fee) || !Native950Skilling.exchange(p, new Item[]{new Item(COINS, fee)}, new Item[0])) {
            p.sendMessage("You need level 60 Smithing to use the Blast Furnace, or " + String.format(Locale.ROOT, "%,d", fee) + " coins for ten minutes' use.");
            return false;
        }
        s.accessUntil = System.currentTimeMillis() + ACCESS_MS;
        p.sendMessage("You pay " + String.format(Locale.ROOT, "%,d", fee) + " coins to use the Blast Furnace for ten minutes.");
        return true;
    }

    static int[] row(int oreOrBar) { for (int[] r : BARS) if (r[0] == oreOrBar || r[1] == oreOrBar) return r; return null; }

    static boolean putOre(Player p) {
        if (!access(p)) return false;
        State s = state(p);int moved = 0;boolean full = false;
        for (int[] r : BARS) {
            if (p.getSkills().getLevel(Skills.SMITHING) < r[2]) continue;
            int carried = p.getInventory().items.getNumberOf(r[0]);if (carried == 0) continue;
            if (s.dispenser.getOrDefault(r[1], 0) >= CAPACITY) { full = true; continue; }
            int take = Math.min(carried, CAPACITY - s.ore());
            if (take <= 0) break;
            if (!Native950Skilling.exchange(p, new Item[]{new Item(r[0], take)}, new Item[0])) continue;
            s.belt.merge(r[1], take, Integer::sum);moved += take;
        }
        if (full && moved == 0) { p.sendMessage("You should check and see if the other bars have smelted before adding more."); return false; }
        if (moved == 0) { p.sendMessage(s.ore() >= CAPACITY ? "The furnace is full; smelt what is already inside first." : "You have no ore here that the Blast Furnace can smelt."); return false; }
        p.setNextAnimation(new Animation(827));
        p.sendMessage("You put the ore on the conveyor belt.");
        return true;
    }

    static boolean pedal(Player p, WorldObject o) {
        if (realLevel(p, Skills.AGILITY) < 30) { p.sendMessage("You need level 30 Agility to work the pedals."); return false; }
        return p.getActionManager().setAction(new Action() {
            @Override public boolean start(Player player) { boolean any = !state(player).belt.isEmpty(); for (Player o : present()) any |= !state(o).belt.isEmpty(); if (!any) { player.sendMessage("There is no ore on the conveyor belt."); return false; } setActionDelay(player, 2); return true; } // SKILLS15: anyone's ore
            @Override public boolean process(Player player) { return near(player, o); }
            @Override public int processWithDelay(Player player) {
                State s = state(player);
                // SKILLS11P2: "Agility - Pedal the conveyor belt - 2 xp/second" (one 3-tick cycle = 1.8 seconds).
                player.getSkills().addXp(Skills.AGILITY, PEDAL_TICKS * 0.6 * AGILITY_XP_PER_SECOND);
                worked(player); pedalEnergy(player); // SKILLS15: worker; "Pedalling drains run energy for those with lower Agility levels"
                if (belt(player) != null) { player.sendMessage("The conveyor belt won't move: the " + belt(player) + " needs repairing."); return -1; } // APPROX text
                if (rng.nextInt(1000) < BELT_BREAK) { int part = rng.nextInt(2); breakPart(part); player.sendMessage(part == 0 ? "The drive belt breaks!" : "The cogs break!"); return -1; } // APPROX chance/text
                // SKILLS15: the belt is one machine - pedalling carries every player's ore into their share of the pot.
                for (Player o : present()) { if (o == player) continue; State os = state(o); boolean moved = !os.belt.isEmpty(); for (Map.Entry<Integer, Integer> e : os.belt.entrySet()) os.pot.merge(e.getKey(), e.getValue(), Integer::sum); os.belt.clear(); if (moved) o.sendMessage("The ore drops into the melting pot."); }
                for (Map.Entry<Integer, Integer> e : s.belt.entrySet()) s.pot.merge(e.getKey(), e.getValue(), Integer::sum);
                s.belt.clear();player.sendMessage("The ore drops into the melting pot.");return -1;
            }
            @Override public void stop(Player player) { setActionDelay(player, 1); }
        });
    }

    static boolean collectCoke(Player p) {
        if (!p.getInventory().containsItem(SPADE, 1)) { p.sendMessage("You need a spade in your backpack to collect coke."); return false; }
        int spades = p.getInventory().items.getNumberOf(SPADE);
        return Native950Skilling.exchange(p, new Item[]{new Item(SPADE, spades)}, fill(SPADEFUL, spades));
    }
    private static Item[] fill(int id, int n) { Item[] out = new Item[n]; for (int i = 0; i < n; i++) out[i] = new Item(id, 1); return out; }

    static boolean refuel(Player p) {
        if (realLevel(p, Skills.FIREMAKING) < 30) { p.sendMessage("You need level 30 Firemaking to refuel the stove."); return false; }
        Shared s = FURNACE;int n = Math.min(p.getInventory().items.getNumberOf(SPADEFUL), STOVE_CAPACITY - s.coke); // SKILLS15: shared stove
        if (n <= 0) { p.sendMessage(s.coke >= STOVE_CAPACITY ? "The stove is full of coke." : "You need a spadeful of coke to refuel the stove."); return false; }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(SPADEFUL, n)}, fill(SPADE, n))) return false;
        s.coke += n;syncStove();burn();p.setNextAnimation(new Animation(832));p.sendMessage(stove(s));worked(p); // SKILLS15 smithing: grate form, constant burn
        p.getSkills().addXp(Skills.FIREMAKING, n * FIREMAKING_XP_PER_LOAD); // SKILLS11P2: "Shovel coke into the stove - 5 xp / load"
        return true;
    }
    static String stove(Shared s) {
        return s.coke <= 2 ? "There's not much coke in the stove." : s.coke <= 11 ? "There's a fair amount of coke in the stove." : "There's lots of coke in the stove.";
    }
    static String gauge(Shared s) {
        return s.temperature >= RED ? "The needle is in the red zone!" : s.temperature >= GREEN ? "The needle is in the green zone." : s.temperature > 0 ? "The needle is rising towards the green zone." : "The furnace is cold.";
    }

    static boolean pump(Player p, WorldObject o) {
        if (realLevel(p, Skills.STRENGTH) < 30) { p.sendMessage("You need level 30 Strength to operate the pump."); return false; }
        return p.getActionManager().setAction(new Pump(o));
    }
    static final class Pump extends Action {
        final WorldObject pump; int ticks;
        Pump(WorldObject pump) { this.pump = pump; }
        @Override public boolean start(Player p) { state(p).pumping = true; setActionDelay(p, 0); return true; }
        @Override public boolean process(Player p) { return near(p, pump); }
        @Override public int processWithDelay(Player p) {
            State s = state(p);Shared fs = FURNACE;ticks++;worked(p);
            p.setNextAnimation(new Animation(2432));
            p.getSkills().addXp(Skills.STRENGTH, 0.6 * STRENGTH_XP_PER_SECOND); // SKILLS11P2: "Strength - Pumping - 4 xp/second"
            // SKILLS11P2: a broken drive belt or pipe: "the furnace temperature ... does not increase even when pumped".
            if (rng.nextInt(1000) < PIPE_BREAK && broken[2] == null && broken[3] == null) { breakPart(2 + rng.nextInt(2)); p.sendMessage("A pipe bursts!"); } // APPROX chance/text
            if (belt(p) != null || broken[2] != null || broken[3] != null) { if (ticks % 5 == 1) p.sendMessage("The furnace isn't heating up: something needs repairing."); return 0; } // APPROX text
            boolean fresh = true; for (Player o : present()) if (o != p && state(o).pumping) { fresh = o.getIndex() > p.getIndex(); if (!fresh) break; } // SKILLS15: one furnace heats once per tick - the lowest-index pumper drives it
            if (fresh) { if (fs.coke <= 0) fs.temperature = Math.max(0, fs.temperature - 5);
            else fs.temperature += fs.coke >= 12 ? 10 : fs.coke >= 3 ? 6 : 3; } // SKILLS15 smithing: the stove burns on its own (burn()), not per pump tick
            if (fs.temperature >= RED) {
                p.applyHit(new Hit(p, (int) (p.getMaxHitpoints() * 0.2), Hit.HitLook.REGULAR_DAMAGE));
                p.sendMessage("The furnace is too hot! You are burned by the escaping air and stop pumping.");
                return -1;
            }
            if (fs.temperature >= GREEN && anyPot(p)) { for (Player o : present()) if (o != p && !state(o).pot.isEmpty()) smelt(o, state(o)); if (!s.pot.isEmpty()) smelt(p, s); return -1; } // SKILLS15: every player's pot pours
            return 0;
        }
        @Override public void stop(Player p) { State s = state(p); s.pumping = false; boolean other = false; for (Player o : present()) other |= o != p && state(o).pumping; if (!other) FURNACE.temperature = 0; p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); } // SKILLS15: the furnace cools when nobody pumps
    }
    /** All ore in the pot becomes bars in the dispenser with the Blast Furnace experience; the bars start hot. */
    static void smelt(Player p, State s) {
        double xp = 0; int before = 0; for (int v : s.dispenser.values()) before += v; // SKILLS15: bars poured this time
        for (Map.Entry<Integer, Integer> e : s.pot.entrySet()) {
            int[] r = row(e.getKey());int room = CAPACITY - s.dispenser.getOrDefault(e.getKey(), 0), made = Math.min(room, e.getValue());
            if (made <= 0) continue;
            s.dispenser.merge(e.getKey(), made, Integer::sum);xp += made * r[3] / 10.0;
            Native950SmithingBoosts.superheatedBars(p, e.getKey(), made);
        }
        int bars = 0; for (int v : s.dispenser.values()) bars += v; bars -= before;
        s.pot.clear();
        if (xp > 0) Native950ProductionGloves.award(p,Skills.SMITHING,Native950SmithingBoosts.experience(p,xp));
        helpers(p, bars); // SKILLS15: "Smithing - Help use the Blast Furnace - 1 xp/bar loaded (by any other person)"
        setDispenser(p, s, POURING); // SKILLS15 smithing: the dispenser's pouring form 9094 (loc animation 2440) before the bars sit hot
        WorldTasksManager.schedule(new WorldTask() { @Override public void run() { if (!p.hasFinished() && s.dispenserState == POURING) setDispenser(p, s, HOT); } }, POUR_TICKS - 1);
        p.sendMessage("The molten metal pours into the bar dispenser. Cool the bars with a bucket of water.");
    }
    static void setDispenser(Player p, State s, int value) { s.dispenserState = value; p.getVarsManager().setVarBit(DISPENSER_VARBIT, value); publish(p, s); }
    // ------------------------------------------------------------------ SKILLS15 smithing
    /** Bar Stock varbits (interface 28, script 2041): steel 3629, mithril 3630, adamant 3631, rune 3632 (varps 1310/1311, 8 bits each). */
    static final int[][] STOCK_VARBITS = {{2353, 3629}, {2359, 3630}, {2361, 3631}, {2363, 3632}};
    /** Writes the dispenser form (3622) and the four bar counts on the native channel (the legacy varbit route is id-map dependent). */
    static void publish(Player p, State s) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return;
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitLarge(DISPENSER_VARBIT, s.dispenserState));
        for (int[] v : STOCK_VARBITS) { int n = Math.min(255, s.dispenser.getOrDefault(v[0], 0)); try { p.getVarsManager().setVarBit(v[1], n); } catch (RuntimeException ignore) { }
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitLarge(v[1], n)); }
    }
    static boolean anyPot(Player p) { if (!state(p).pot.isEmpty()) return true; for (Player o : present()) if (!state(o).pot.isEmpty()) return true; return false; }
    /** 1 Smithing XP per bar to every other recent worker. */
    static void helpers(Player owner, int bars) {
        if (bars <= 0) return; long now = tick(); List<Player> paid = new ArrayList<>();
        synchronized (FURNACE) { for (Map.Entry<Player, Long> e : FURNACE.workers.entrySet()) if (e.getKey() != owner && now - e.getValue() <= WORKER_MS && inside(e.getKey()) && !e.getKey().hasFinished()) paid.add(e.getKey()); }
        for (Player h : paid) Native950ProductionGloves.award(h, Skills.SMITHING, Native950SmithingBoosts.experience(h, bars));
    }
    /** APPROX (wiki: "Pedalling drains run energy for those with lower Agility levels", amount silent): floor((99 - Agility) / 20)% per cycle. */
    static int pedalDrain(int agility) { return Math.max(0, (99 - agility) / 20); }
    static void pedalEnergy(Player p) { int d = pedalDrain(p.getSkills().getLevel(Skills.AGILITY)); if (d > 0) p.setRunEnergy(Math.max(0, p.getRunEnergy() - d)); }
    /** Bar Stock "Take 1" / "Take All" (interface 28): takes cooled bars of one kind into the backpack. */
    static int take(Player p, int bar, int wanted) {
        State s = state(p); if (s.dispenserState != COOL) { p.sendMessage(s.dispenserState == HOT ? "The bars are still hot. You need a bucket of water to cool them." : "The bar dispenser is empty."); return 0; }
        int have = s.dispenser.getOrDefault(bar, 0), n = Math.min(Math.min(have, wanted), Native950Skilling.containers(p) == null ? 0 : p.getInventory().getFreeSlots());
        if (have <= 0) return 0;
        if (n <= 0) { p.sendMessage("You don't have enough backpack space to take any bars."); return 0; }
        if (!Native950Skilling.giveItem(p, bar, n)) return 0;
        if (n == have) s.dispenser.remove(bar); else s.dispenser.put(bar, have - n);
        setDispenser(p, s, s.dispenser.isEmpty() ? EMPTY : COOL);
        return n;
    }

    static boolean fill(Player p) {
        if (!p.getInventory().containsItem(BUCKET, 1)) { p.sendMessage("You need an empty bucket."); return false; }
        return Native950Skilling.exchange(p, new Item[]{new Item(BUCKET, 1)}, new Item[]{new Item(WATER, 1)});
    }

    static boolean dispenser(Player p) {
        State s = state(p);
        if (s.dispenserState == HOT) {
            if (!p.getInventory().containsItem(WATER, 1) || !Native950Skilling.exchange(p, new Item[]{new Item(WATER, 1)}, new Item[]{new Item(BUCKET, 1)})) {
                p.sendMessage("The bars are still hot. You need a bucket of water to cool them.");return false;
            }
            setDispenser(p, s, COOL);p.sendMessage("You cool the bars down.");return true;
        }
        if (s.dispenserState == COOL && Native950SmithingSkills15Ui.openBarStock(p)) return true; // SKILLS15: interface 28 Bar Stock
        if (s.dispenserState == COOL) {
            int taken = 0;
            for (Map.Entry<Integer, Integer> e : new ArrayList<>(s.dispenser.entrySet())) {
                int n = Math.min(e.getValue(), Native950Skilling.containers(p) == null ? 0 : p.getInventory().getFreeSlots());
                if (n <= 0 || !Native950Skilling.giveItem(p, e.getKey(), n)) continue;
                taken += n;if (n == e.getValue()) s.dispenser.remove(e.getKey()); else s.dispenser.put(e.getKey(), e.getValue() - n);
            }
            if (s.dispenser.isEmpty()) setDispenser(p, s, EMPTY);
            if (taken == 0) { p.sendMessage("You don't have enough backpack space to take any bars."); return false; }
            p.sendMessage("You take " + taken + " bar" + (taken == 1 ? "" : "s") + " from the bar dispenser.");return true;
        }
        if (s.dispenser.isEmpty()) p.sendMessage("The bar dispenser is empty.");
        else { StringBuilder b = new StringBuilder("The bar dispenser holds:"); for (Map.Entry<Integer, Integer> e : s.dispenser.entrySet()) b.append(' ').append(e.getValue()).append(" x ").append(NAMES.get(e.getKey())).append(';'); p.sendMessage(b.toString()); }
        return true;
    }
}
