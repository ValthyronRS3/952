package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS11P2 herblore: the Flash Powder Factory (RS3 wiki "Flash Powder Factory", "Flash Factory Reward Shop", "Brian
 * points", "Mixer machine", "Reagent machine", "Charge machine", "Catalyst machine", "Catalytic powder", "Refining
 * apparatus", "Fallen rubble", "Pressure door", "Botanist's outfit"; fetched 29 Sep 2026) - the source of the botanist's
 * outfit whose Herblore bonus pass 1 built. Carried by the D&amp;D system row (sys:distractions) like Herby Werby.
 *
 * <p><b>Entry</b>: Brian O'Richard (14706: Talk to, Quick start, Claim rewards) in the Rogues' Den (wiki shop map: 3038,
 * 4968, 0). Requirements "75 Thieving, 75 Agility, 50 Herblore"; "Stat-boosting items cannot be used" (base levels are read);
 * "Players cannot enter the factory with a summoning familiar or pet or while skulled". The arena is the cache template
 * (map 488: region 12110, plane 1 - mixers 64637 at 3028/3048 x 5014/5034, reagent multilocs 64642-64649, charge multilocs
 * 64657-64664, catalyst machine at 3038,5024, obstacles 64665-64672, pressure doors 64674/64675).</p>
 *
 * <p><b>Play</b>: "Players start with 6 catalytic powder" (+3 with factory trousers), "three" refining apparatus, the two
 * empty pressure flasks and a sealed funnel. Fill flask (a) at the active reagent machine A and (b) at the active B ("Only
 * one each type of reagent machines will be active at a time"), then "Mix powder" at a mixer with a catalytic powder:
 * "A minimum of 100 points ... for each batch", plus the additive bonuses - charge ("a 10% bonus for 100 seconds. Two
 * machines are active at a time and are unique to each player ... The maximum bonus is 20%"), apparatus ("a maximum of 6
 * ... for 15% bonus", 2.5% each), residue ("increases by 1% for every batch"), factory outfit ("an extra 10% bonus if the
 * bonus by the above means is equivalent to a score of 120 or more"). The catalyst machine gives more powder ("Only two can
 * be taken at a time ... can't take any more for another 1.5 minutes"; the Unlock success is the wiki's Thieving chart,
 * low 0 / high 255). "Each game takes 15 minutes (+2 with the factory top) or until the player uses up all of their
 * catalytic powder"; "The quickest way to leave is to abandon (drop) a piece of equipment". Score -&gt; Brian points:
 * "multiplying the player's score by 0.1428 ... rounding down ... a maximum of 180 Brian points ... per game"; points
 * cap 50,000 (Brian points infobox).</p>
 *
 * <p><b>Rubble</b> (Fallen rubble): appears "only ... in the rooms with the Mixer Machine and the rooms with the Reagent
 * machine (A)"; "Each time a player crosses an obstacle, the chance of rubble spawning is increased"; loot catalytic powder
 * 1-3 or refining apparatus (Common), a rogue piece "1/1,000 ... 1/100 ... wearing either the rogue or factory mask", which
 * also "reduces the chance to find nothing by 15%". <b>Rewards</b>: the Flash Factory Reward Shop prices (factory outfit
 * 2,000/3,000/2,500/1,500/1,500, rogue kit 35, botanist's outfit 1,000/1,000/1,000/500/500, mask add-on 1,000, Thieving
 * 1,750 XP and Agility 950 XP per 10 points in four sizes).</p>
 *
 * <p><b>APPROXIMATIONS</b> (wiki silent or not portable): one shared arena instead of shard instances; every pressure door
 * opens on "Open" (the call-button / clockwise lock cycle is not built) and every obstacle is always crossed (4 ticks, no
 * failure - obstacle failure rates are unpublished); pickpocketing other players is not built; the Herblore XP per batch is
 * "scaled based on your Herblore level" (update history) with no published value - one XP per Herblore level is used; the
 * active reagent machines move after every batch; rubble odds per obstacle crossing (1/8) and the nothing / powder /
 * apparatus split (40/30/30, 25/37.5/37.5 with the mask) are chosen; bought experience is added directly instead of as a
 * lamp; the "reclaim" of outfit pieces is not built (a piece already owned is refused).</p>
 */
final class Native950HerbloreFlashFactory implements Native950BossModule {
    static final String KEY = "dnd:flashpowderfactory";
    static final int BRIAN = 14706;
    static final WorldTile BRIAN_TILE = new WorldTile(3038, 4968, 0), EXIT_TILE = new WorldTile(3039, 4966, 0);
    static final int PLANE = 1, ARENA_X0 = 3013, ARENA_X1 = 3063, ARENA_Y0 = 4999, ARENA_Y1 = 5049;
    static final int EMPTY_A = 22950, EMPTY_B = 22951, FULL_A = 22952, FULL_B = 22953, CATALYTIC = 22954, FUNNEL = 22955, APPARATUS = 22956;
    static final int[] FACTORY_OUTFIT = {22959, 22958, 22960, 22961, 22962}; // mask, top, trousers, gloves, boots
    static final int[] ROGUE = {5554, 5553, 5555, 5556, 5557}; // mask, top, trousers, gloves, boots
    static final int ROGUE_KIT = 5558, MASK_ADD_ON = 34919;
    static final int[] GAME_ITEMS = {EMPTY_A, EMPTY_B, FULL_A, FULL_B, CATALYTIC, FUNNEL, APPARATUS};
    static final int MIXER = 64637, CATALYST = 64650, CATALYST_MAP = 64651, RUBBLE = 64694;
    /** Reagent machine multilocs {base id, varbit, x, y}; A shows its active child at value 1, B at value 2. */
    static final int[][] REAGENT_A = {{64642, 5549, 3038, 5044}, {64644, 5551, 3018, 5024}, {64647, 5554, 3058, 5024}, {64649, 5556, 3038, 5004}};
    static final int[][] REAGENT_B = {{64643, 5550, 3038, 5034}, {64645, 5552, 3028, 5024}, {64646, 5553, 3048, 5024}, {64648, 5555, 3038, 5014}};
    static final int A_ACTIVE = 1, B_ACTIVE = 2;
    /** Charge machine multilocs {base id, varbit, x, y}; value 1 = the charged "Charge-funnel" child. */
    static final int[][] CHARGE = {{64657, 5558, 3028, 5044}, {64658, 5559, 3048, 5044}, {64659, 5560, 3018, 5034}, {64660, 5561, 3058, 5034},
            {64661, 5562, 3018, 5014}, {64662, 5563, 3058, 5014}, {64663, 5564, 3028, 5004}, {64664, 5565, 3048, 5004}};
    static final int[][] MIXERS = {{3028, 5014}, {3028, 5034}, {3048, 5014}, {3048, 5034}};
    static final WorldTile CATALYST_TILE = new WorldTile(3038, 5024, PLANE);
    static final int[] OBSTACLES = {64665, 64666, 64667, 64668, 64669, 64670, 64671, 64672}, DOORS = {64674, 64675};
    static final int CALL_FIRST = 64677, CALL_LAST = 64692;
    static final int GAME_TICKS = 1500, TOP_TICKS = 200, CHARGE_TICKS = 166, CATALYST_COOLDOWN = 150, CROSS_TICKS = 4;
    static final int START_POWDER = 6, TROUSERS_POWDER = 3, START_APPARATUS = 3, MAX_APPARATUS = 6, POINT_CAP = 180, BANK_CAP = 50000;
    static final double POINT_RATE = 0.1428;
    /** Test seam: uniform [0,1) rolls. */
    static DoubleSupplier rolls = Math::random;

    // ------------------------------------------------------------------ state

    /** One running game (temporary: a logout ends the game and pays its points). */
    static final class Game {
        int score, batches, activeA, activeB; long startTick, endTick, catalystReady; final int[] charges = {-1, -1};
        final long[] chargeUntil = new long[2]; final List<Integer> charged = new ArrayList<>();
    }
    static final String GAME = "skills11p2.flashFactory";
    static Game game(Player p) { Object g = p == null ? null : p.getTemporaryAttributtes().get(GAME); return g instanceof Game ? (Game) g : null; }
    static int points(Player p) { return (int) Native950Dnd.get(p, "flash.points"); }

    long tick;
    NPC brian;
    boolean spawn = true;
    final List<WorldObject> rubble = new ArrayList<>();
    final java.util.Map<WorldObject, Integer> rubbleSearches = new java.util.IdentityHashMap<>();

    static Native950HerbloreFlashFactory live() { return Native950BSysDistractions.activity(Native950HerbloreFlashFactory.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(BRIAN, "Brian O'Richard");
        Native950Dnd.requireObject(MIXER, "Mixer machine"); Native950Dnd.requireObject(CATALYST, "Catalyst machine"); Native950Dnd.requireObject(RUBBLE, "Fallen rubble");
        Native950Dnd.requireObject(64638, "Reagent machine (A)"); Native950Dnd.requireObject(64640, "Reagent machine (B)"); Native950Dnd.requireObject(64654, "Charge machine");
        String[] obstacles = {"Glowing Void", "Gear wheels", "Energy field", "Inconvenient wall", "Unstable floor", "Counterweights", "Poorly stacked boxes", "Vent chamber"};
        for (int i = 0; i < OBSTACLES.length; i++) Native950Dnd.requireObject(OBSTACLES[i], obstacles[i]);
        for (int d : DOORS) Native950Dnd.requireObject(d, "Pressure Door");
        String[] items = {"Empty pressure flask (a)", "Empty pressure flask (b)", "Full pressure flask (a)", "Full pressure flask (b)", "Catalytic powder", "Sealed funnel", "Refining apparatus"};
        for (int i = 0; i < GAME_ITEMS.length; i++) Native950Dnd.requireItem(GAME_ITEMS[i], items[i]);
        String[] factory = {"Factory mask", "Factory top", "Factory trousers", "Factory gloves", "Factory boots"};
        for (int i = 0; i < 5; i++) Native950Dnd.requireItem(FACTORY_OUTFIT[i], factory[i]);
        String[] rogue = {"Rogue mask", "Rogue top", "Rogue trousers", "Rogue gloves", "Rogue boots"};
        for (int i = 0; i < 5; i++) Native950Dnd.requireItem(ROGUE[i], rogue[i]);
        Native950Dnd.requireItem(ROGUE_KIT, "Rogue kit"); Native950Dnd.requireItem(MASK_ADD_ON, "Botanist's mask add-on");
        if (com.rs.cache.Cache.STORE == null) return;
        for (int[][] set : new int[][][]{REAGENT_A, REAGENT_B, CHARGE}) for (int[] m : set)
            if (com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(m[0]).configFileId != m[1]) throw new IllegalStateException("Flash Powder Factory multiloc " + m[0] + " moved off varbit " + m[1]);
    }

    public int[] npcIds() { return new int[]{BRIAN}; }
    public int[] objectIds() {
        List<Integer> ids = new ArrayList<>();
        ids.add(MIXER); ids.add(CATALYST); ids.add(RUBBLE);
        for (int[][] set : new int[][][]{REAGENT_A, REAGENT_B, CHARGE}) for (int[] m : set) ids.add(m[0]);
        for (int o : OBSTACLES) ids.add(o);
        for (int d : DOORS) ids.add(d);
        for (int c = CALL_FIRST; c <= CALL_LAST; c++) ids.add(c);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public int[] itemIds() { return new int[]{EMPTY_A, EMPTY_B, FULL_A, FULL_B, CATALYTIC, FUNNEL, APPARATUS, MASK_ADD_ON}; }

    static boolean inArena(WorldTile t) { return t != null && t.getPlane() == PLANE && t.getX() >= ARENA_X0 && t.getX() <= ARENA_X1 && t.getY() >= ARENA_Y0 && t.getY() <= ARENA_Y1; }

    // ------------------------------------------------------------------ world

    public void worldTick() {
        tick++;
        if (!spawn) return;
        if (brian == null || brian.hasFinished()) brian = Native950DndHerbyWerby.spawnAt(BRIAN, BRIAN_TILE, 0);
        WorldObject cat = World.getObjectWithType(CATALYST_TILE, 10);
        if (cat != null && cat.getId() == CATALYST_MAP) World.spawnObject(new WorldObject(CATALYST, 10, cat.getRotation(), CATALYST_TILE.getX(), CATALYST_TILE.getY(), PLANE));
    }
    public void worldCleared() { brian = null; rubble.clear(); rubbleSearches.clear(); }

    public void playerTick(Player p) {
        Game g = game(p);
        if (g == null) return;
        if (!inArena(p) && tick > g.startTick + 2) { end(p, g, false); return; }
        if (tick >= g.endTick) { p.sendMessage("Your time in the factory is up."); end(p, g, true); return; }
        for (int i = 0; i < 2; i++) if (g.charges[i] >= 0 && g.chargeUntil[i] > 0 && tick >= g.chargeUntil[i]) g.chargeUntil[i] = 0;
    }

    // ------------------------------------------------------------------ entry and exit

    static String entryRefusal(Player p) {
        if (p.getSkills().getLevelForXp(Skills.THIEVING) < 75 || p.getSkills().getLevelForXp(Skills.AGILITY) < 75 || p.getSkills().getLevelForXp(Skills.HERBLORE) < 50)
            return "You need 75 Thieving, 75 Agility and 50 Herblore to work in the factory.";
        if (Native950Familiars.activeNpc(p) != null) return "You can't take a familiar into the factory.";
        if (p.hasSkull()) return "You can't enter the factory while skulled.";
        for (int id : GAME_ITEMS) if (Native950Dnd.carried(p, id) > 0) return "You already have factory equipment.";
        if (p.getInventory().getItems().getFreeSlots() < 7) return "You need 7 free backpack spaces for the factory equipment.";
        return null;
    }

    void start(Player p) {
        String refusal = entryRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        Game g = new Game();
        g.startTick = tick;
        g.endTick = tick + GAME_TICKS + (worn(p, FACTORY_OUTFIT[1]) ? TOP_TICKS : 0);
        int powder = START_POWDER + (worn(p, FACTORY_OUTFIT[2]) ? TROUSERS_POWDER : 0);
        if (!Native950Skilling.giveItems(p, new Item[]{new Item(CATALYTIC, powder), new Item(EMPTY_A, 1), new Item(EMPTY_B, 1), new Item(FUNNEL, 1),
                new Item(APPARATUS, 1), new Item(APPARATUS, 1), new Item(APPARATUS, 1)})) { p.sendMessage("You need 7 free backpack spaces for the factory equipment."); return; }
        p.getTemporaryAttributtes().put(GAME, g);
        g.activeA = pick(REAGENT_A.length, -1); g.activeB = pick(REAGENT_B.length, -1);
        g.charges[0] = pick(CHARGE.length, -1); g.charges[1] = pick(CHARGE.length, g.charges[0]);
        publish(p, g);
        int[][] corners = {{3016, 5002}, {3060, 5002}, {3016, 5046}, {3060, 5046}};
        int[] c = corners[pick(4, -1)];
        WorldTile arrival = Native950DndEvilTree.freeNear(new WorldTile(c[0], c[1], PLANE), 3);
        p.setNextWorldTile(arrival != null ? arrival : new WorldTile(3038, 5047, PLANE));
        p.sendMessage("You enter the Flash Powder Factory. Collect reagents A and B and mix flash powder at the mixers.");
    }

    /** A random index in [0, n) other than {@code not} (when n > 1). */
    static int pick(int n, int not) {
        int i = Math.min(n - 1, Math.max(0, (int) (rolls.getAsDouble() * n)));
        return i == not && n > 1 ? (i + 1) % n : i;
    }

    /** Game over: the factory equipment goes, the score becomes Brian points, the player is put out by Brian. */
    void end(Player p, Game g, boolean move) {
        p.getTemporaryAttributtes().remove(GAME);
        for (int id : GAME_ITEMS) { int n = Native950Dnd.carried(p, id); if (n > 0) p.getInventory().deleteItem(id, n); }
        clearVarbits(p);
        int earned = Math.min(POINT_CAP, (int) Math.floor(g.score * POINT_RATE));
        int total = Math.min(BANK_CAP, points(p) + earned);
        Native950Dnd.put(p, "flash.points", total);
        p.sendMessage("Your score of " + g.score + " earns you " + earned + " Brian points. You now have " + total + ".");
        if (move) p.setNextWorldTile(EXIT_TILE);
    }

    // ------------------------------------------------------------------ varbits (per player multilocs)

    static void publish(Player p, Game g) {
        for (int i = 0; i < REAGENT_A.length; i++) Native950ConstructionFort.varbit(p, REAGENT_A[i][1], i == g.activeA ? A_ACTIVE : 0);
        for (int i = 0; i < REAGENT_B.length; i++) Native950ConstructionFort.varbit(p, REAGENT_B[i][1], i == g.activeB ? B_ACTIVE : 0);
        for (int i = 0; i < CHARGE.length; i++) Native950ConstructionFort.varbit(p, CHARGE[i][1], i == g.charges[0] || i == g.charges[1] ? 1 : 0);
    }
    static void clearVarbits(Player p) {
        for (int[][] set : new int[][][]{REAGENT_A, REAGENT_B, CHARGE}) for (int[] m : set) Native950ConstructionFort.varbit(p, m[1], 0);
    }

    // ------------------------------------------------------------------ scoring

    static boolean worn(Player p, int id) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item i : p.getEquipment().getItems().getItems()) if (i != null && i.getId() == id) return true;
        return false;
    }
    static boolean fullFactoryOutfit(Player p) { for (int id : FACTORY_OUTFIT) if (!worn(p, id)) return false; return true; }

    /** The additive bonus of one batch (0.20 = 20%). */
    double bonus(Player p, Game g) {
        int charges = 0;
        for (int i = 0; i < 2; i++) if (g.chargeUntil[i] > tick) charges++;
        double b = 0.10 * charges + 0.025 * Math.min(MAX_APPARATUS, Native950Dnd.carried(p, APPARATUS)) + 0.01 * g.batches;
        if (fullFactoryOutfit(p) && Math.floor(100 * (1 + b)) >= 120) b += 0.10;
        return b;
    }

    // ------------------------------------------------------------------ hooks

    public boolean handlesNpc(Player p, NPC n, int option) { return n != null && n.getId() == BRIAN && (option == 1 || option == 3 || option == 4); }

    public void interactNpc(Player p, NPC n, int option) {
        if (option == 3) { start(p); return; }
        if (option == 4) { Native950Dnd.talk(p, n, shop(p)); return; }
        Native950Dnd.talk(p, n, steps(say(BRIAN, "Welcome to the Flash Powder Factory! Make flash powder for me and I'll pay you in Brian points."),
                menu("What would you like to do?", labels("Start a game.", "Claim rewards.", "Nothing, thanks."),
                        steps(perform(() -> start(p))), shop(p), steps())));
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option != 1) return false;
        int id = o.getId();
        if (id == MIXER || id == CATALYST || id == RUBBLE || reagent(o) != null || charge(o) >= 0) return inArena(o);
        for (int x : OBSTACLES) if (x == id) return inArena(o);
        for (int d : DOORS) if (d == id) return inArena(o);
        return id >= CALL_FIRST && id <= CALL_LAST && inArena(o);
    }

    /** The client clicks a multiloc by the child it draws (64638/64640 active reagent, 64654 charged machine). */
    public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null || (reagent(o) == null && charge(o) < 0)) return false;
        int[] children = o.getDefinitions().transforms;
        if (children != null) for (int child : children) if (child == clickedId && child > 0) return true;
        return false;
    }

    static int[] reagent(WorldObject o) {
        for (int[] m : REAGENT_A) if (m[0] == o.getId() && o.getX() == m[2] && o.getY() == m[3]) return m;
        for (int[] m : REAGENT_B) if (m[0] == o.getId() && o.getX() == m[2] && o.getY() == m[3]) return m;
        return null;
    }
    static int charge(WorldObject o) { for (int i = 0; i < CHARGE.length; i++) if (CHARGE[i][0] == o.getId() && o.getX() == CHARGE[i][2] && o.getY() == CHARGE[i][3]) return i; return -1; }

    public void useObject(Player p, WorldObject o, int option) {
        Game g = game(p);
        int id = o.getId();
        for (int x : OBSTACLES) if (x == id) { cross(p, o, true); return; }
        for (int d : DOORS) if (d == id) { cross(p, o, false); return; }
        if (id >= CALL_FIRST && id <= CALL_LAST) { p.sendMessage("The pressure doors are already unlocked."); return; }
        if (id == RUBBLE) { search(p, o); return; }
        if (g == null) { p.sendMessage("You need to be playing a game to use that."); return; }
        if (id == MIXER) { mix(p, g); return; }
        if (id == CATALYST) { unlock(p, g); return; }
        int[] r = reagent(o);
        if (r != null) { fill(p, g, r); return; }
        int c = charge(o);
        if (c >= 0) chargeFunnel(p, g, c);
    }

    void fill(Player p, Game g, int[] machine) {
        boolean a = false; for (int[] m : REAGENT_A) a |= m == machine;
        int index = indexOf(a ? REAGENT_A : REAGENT_B, machine);
        if (index != (a ? g.activeA : g.activeB)) { p.sendMessage("This reagent machine isn't active."); return; }
        int empty = a ? EMPTY_A : EMPTY_B, full = a ? FULL_A : FULL_B;
        int slot = p.getInventory().getItems().lookupSlot(empty);
        if (slot < 0) { p.sendMessage("You need an empty pressure flask (" + (a ? "a" : "b") + ") to fill."); return; }
        if (!Native950Skilling.exchangeSlot(p, slot, empty, 1, new Item[]{new Item(full, 1)})) return;
        p.setNextAnimation(new Animation(832));
        p.sendMessage("You fill the pressure flask with reagent " + (a ? "A." : "B."));
    }
    static int indexOf(int[][] set, int[] row) { for (int i = 0; i < set.length; i++) if (set[i] == row) return i; return -1; }

    void mix(Player p, Game g) {
        if (Native950Dnd.carried(p, FULL_A) == 0 || Native950Dnd.carried(p, FULL_B) == 0 || Native950Dnd.carried(p, CATALYTIC) == 0) {
            p.sendMessage("You need both reagents and some catalytic powder to make flash powder."); return;
        }
        double b = bonus(p, g);
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.exchangeItems(new Item[]{new Item(FULL_A, 1), new Item(FULL_B, 1), new Item(CATALYTIC, 1)}, new Item[]{new Item(EMPTY_A, 1), new Item(EMPTY_B, 1)})) return;
        int gained = (int) Math.floor(100 * (1 + b) + 1e-9);
        g.score += gained; g.batches++;
        p.setNextAnimation(new Animation(363));
        // APPROX (wiki: "scaled based on your Herblore level", value unpublished): one Herblore XP per level.
        p.getSkills().addXp(Skills.HERBLORE, p.getSkills().getLevelForXp(Skills.HERBLORE));
        p.sendMessage("You make a batch of flash powder worth " + gained + " points. Score: " + g.score + ".");
        g.activeA = pick(REAGENT_A.length, g.activeA); g.activeB = pick(REAGENT_B.length, g.activeB);
        publish(p, g);
        if (Native950Dnd.carried(p, CATALYTIC) == 0) { p.sendMessage("You have used up all of your catalytic powder."); end(p, g, true); }
    }

    /** Wiki Thieving success chart (low 0, high 255): the standard skilling curve. */
    static double unlockChance(int thieving) {
        int level = Math.max(1, Math.min(99, thieving));
        return Math.min(1.0, (1 + Math.floor((0 * (99 - level) + 255 * (level - 1)) / 98.0)) / 256.0);
    }

    void unlock(Player p, Game g) {
        if (tick < g.catalystReady) { p.sendMessage("The catalyst machine needs time to refill before you can take more."); return; }
        p.setNextAnimation(new Animation(881));
        if (rolls.getAsDouble() >= unlockChance(p.getSkills().getLevel(Skills.THIEVING))) { p.sendMessage("You fail to unlock the catalyst machine."); return; }
        if (!Native950Skilling.giveItem(p, CATALYTIC, 2)) return;
        g.catalystReady = tick + CATALYST_COOLDOWN;
        p.sendMessage("You unlock the catalyst machine and take two catalytic powder.");
    }

    void chargeFunnel(Player p, Game g, int machine) {
        int slot = g.charges[0] == machine ? 0 : g.charges[1] == machine ? 1 : -1;
        if (slot < 0) { p.sendMessage("This charge machine is drained."); return; }
        if (Native950Dnd.carried(p, FUNNEL) == 0) { p.sendMessage("You need your sealed funnel to hold the charge."); return; }
        g.chargeUntil[slot] = tick + CHARGE_TICKS;
        // The drained machine goes dark and another one charges up (two at a time, unique to the player).
        g.charges[slot] = pick(CHARGE.length, -1);
        while (g.charges[slot] == g.charges[1 - slot] || g.charges[slot] == machine) g.charges[slot] = (g.charges[slot] + 1) % CHARGE.length;
        publish(p, g);
        p.sendMessage("You charge your funnel: +10% for 100 seconds.");
    }

    /** Obstacles and pressure doors: across to the far side, through the object's centre. */
    void cross(Player p, WorldObject o, boolean obstacle) {
        com.rs.cache.loaders.ObjectDefinitions d = o.getDefinitions();
        int sx = (o.getRotation() & 1) == 0 ? d.sizeX : d.sizeY, sy = (o.getRotation() & 1) == 0 ? d.sizeY : d.sizeX;
        double cx = o.getX() + (sx - 1) / 2.0, cy = o.getY() + (sy - 1) / 2.0;
        int tx = (int) Math.round(2 * cx - p.getX()), ty = (int) Math.round(2 * cy - p.getY());
        WorldTile dest = Native950DndEvilTree.freeNear(new WorldTile(tx, ty, o.getPlane()), 2);
        if (dest == null) { p.sendMessage("You can't get past that from here."); return; }
        p.setNextAnimation(new Animation(obstacle ? 839 : 832));
        p.lock(CROSS_TICKS);
        p.setNextWorldTile(dest);
        if (obstacle) maybeRubble(p);
    }

    void maybeRubble(Player p) {
        if (rubble.size() >= 2 || rolls.getAsDouble() >= 0.125) return;
        // "only ... in the rooms with the Mixer Machine and the rooms with the Reagent machine (A)".
        List<int[]> rooms = new ArrayList<>();
        for (int[] m : MIXERS) rooms.add(m);
        for (int[] m : REAGENT_A) rooms.add(new int[]{m[2], m[3]});
        int[] room = rooms.get(Math.min(rooms.size() - 1, (int) (rolls.getAsDouble() * rooms.size())));
        WorldTile at = Native950DndEvilTree.freeNear(new WorldTile(room[0] + 2, room[1] + 2, PLANE), 2);
        if (at == null) return;
        WorldObject r = new WorldObject(RUBBLE, 10, 0, at.getX(), at.getY(), PLANE);
        World.spawnObject(r);
        rubble.add(r); rubbleSearches.put(r, 0);
    }

    void search(Player p, WorldObject o) {
        WorldObject r = null;
        for (WorldObject x : rubble) if (x.getX() == o.getX() && x.getY() == o.getY() && x.getPlane() == o.getPlane()) r = x;
        if (r == null) return;
        boolean mask = worn(p, FACTORY_OUTFIT[0]) || worn(p, ROGUE[0]);
        p.setNextAnimation(new Animation(832));
        double roll = rolls.getAsDouble();
        if (roll < (mask ? 0.01 : 0.001)) {
            int piece = ROGUE[Math.min(4, (int) (rolls.getAsDouble() * 5))];
            if (Native950Skilling.giveItem(p, piece, 1)) p.sendMessage("You find a piece of rogue equipment in the rubble!");
        } else {
            double nothing = mask ? 0.25 : 0.40, split = (1 - nothing) / 2;
            double r2 = rolls.getAsDouble();
            if (r2 < nothing || game(p) == null) p.sendMessage("You find nothing but useless rock.");
            else if (r2 < nothing + split) { int n = 1 + Math.min(2, (int) (rolls.getAsDouble() * 3)); Native950Skilling.giveItem(p, CATALYTIC, n); p.sendMessage("You find " + n + " catalytic powder in the rubble."); }
            else if (Native950Dnd.carried(p, APPARATUS) < MAX_APPARATUS && Native950Skilling.giveItem(p, APPARATUS, 1)) p.sendMessage("You find a set of refining apparatus in the rubble.");
            else p.sendMessage("You find nothing but useless rock.");
        }
        int used = rubbleSearches.getOrDefault(r, 0) + 1;
        // "Sometimes one set of rubble can be searched a few times, up to seven."
        if (used >= 1 + Math.min(6, (int) (rolls.getAsDouble() * 7))) { World.removeObject(r); rubble.remove(r); rubbleSearches.remove(r); }
        else rubbleSearches.put(r, used);
    }

    // ------------------------------------------------------------------ items

    public boolean handlesItem(Player p, int id, String option) {
        for (int g : GAME_ITEMS) if (g == id) return "Abandon".equalsIgnoreCase(option) || "Drop".equalsIgnoreCase(option);
        return false;
    }
    public void useInventory(Player p, int slot, int id, String option) {
        Game g = game(p);
        if (g == null) { for (int x : GAME_ITEMS) { int n = Native950Dnd.carried(p, x); if (n > 0) p.getInventory().deleteItem(x, n); } return; }
        p.sendMessage("You abandon your factory equipment and leave the game.");
        end(p, g, true);
    }
    public boolean handlesPair(Player p, int a, int b) {
        return (a == MASK_ADD_ON && b == Native950HerbloreBoosts.BOTANIST[0]) || (b == MASK_ADD_ON && a == Native950HerbloreBoosts.BOTANIST[0]);
    }
    /** Botanist's mask add-on: "combine with the botanist's mask to create the modified botanist's mask" (Botanist's outfit). */
    public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.exchangeItems(new Item[]{new Item(MASK_ADD_ON, 1), new Item(Native950HerbloreBoosts.BOTANIST[0], 1)}, new Item[]{new Item(Native950HerbloreBoosts.MODIFIED_MASK, 1)})) return false;
        p.sendMessage("You attach the add-on to your botanist's mask.");
        return true;
    }

    public void onLogout(Player p) { Game g = game(p); if (g != null) end(p, g, true); }
    public String teleportRefusal(Player p, WorldTile destination) { return game(p) != null && !inArena(destination) ? "You can't teleport out of the factory; abandon your equipment to leave." : null; }

    // ------------------------------------------------------------------ Flash Factory Reward Shop

    enum Offer {
        FACTORY_MASK("Factory mask", 22959, 2000, -1, 0), FACTORY_TOP("Factory top", 22958, 3000, -1, 0), FACTORY_TROUSERS("Factory trousers", 22960, 2500, -1, 0),
        FACTORY_GLOVES("Factory gloves", 22961, 1500, -1, 0), FACTORY_BOOTS("Factory boots", 22962, 1500, -1, 0), ROGUE_KIT("Rogue kit", 5558, 35, -1, 0),
        BOTANIST_MASK("Botanist's mask", 25190, 1000, -1, 0), BOTANIST_TOP("Botanist's top", 25191, 1000, -1, 0), BOTANIST_TROUSERS("Botanist's trousers", 25192, 1000, -1, 0),
        BOTANIST_GLOVES("Botanist's gloves", 25194, 500, -1, 0), BOTANIST_BOOTS("Botanist's boots", 25193, 500, -1, 0), ADD_ON("Botanist's mask add-on", 34919, 1000, -1, 0),
        THIEVING_SMALL("Small Thieving XP (1,750)", -1, 10, Skills.THIEVING, 1750), THIEVING_MEDIUM("Medium Thieving XP (17,500)", -1, 100, Skills.THIEVING, 17500),
        THIEVING_LARGE("Large Thieving XP (175,000)", -1, 1000, Skills.THIEVING, 175000), THIEVING_HUGE("Huge Thieving XP (1,750,000)", -1, 10000, Skills.THIEVING, 1750000),
        AGILITY_SMALL("Small Agility XP (950)", -1, 10, Skills.AGILITY, 950), AGILITY_MEDIUM("Medium Agility XP (9,500)", -1, 100, Skills.AGILITY, 9500),
        AGILITY_LARGE("Large Agility XP (95,000)", -1, 1000, Skills.AGILITY, 95000), AGILITY_HUGE("Huge Agility XP (950,000)", -1, 10000, Skills.AGILITY, 950000);
        final String name; final int item, cost, skill, xp;
        Offer(String name, int item, int cost, int skill, int xp) { this.name = name; this.item = item; this.cost = cost; this.skill = skill; this.xp = xp; }
    }

    static boolean owns(Player p, int item) {
        return Native950Dnd.carried(p, item) > 0 || worn(p, item) || (p.getBank() != null && p.getBank().getItem(item) != null);
    }

    /** Buy one offer; null on success, else the refusal. */
    static String buy(Player p, Offer o) {
        int have = points(p);
        if (have < o.cost) return "You need " + o.cost + " Brian points for that; you have " + have + ".";
        if (o.item > 0 && o.item != ROGUE_KIT && owns(p, o.item)) return "You already own a " + o.name + ".";
        if (o.item > 0 && !Native950Skilling.giveItem(p, o.item, 1)) return "You don't have enough backpack space.";
        Native950Dnd.put(p, "flash.points", have - o.cost);
        if (o.skill >= 0) p.getSkills().addXp(o.skill, o.xp);
        p.sendMessage("You spend " + o.cost + " Brian points on " + o.name + ". You have " + (have - o.cost) + " left.");
        return null;
    }

    static List<Step> shop(Player p) {
        return steps(perform(() -> p.sendMessage("You have " + points(p) + " Brian points.")),
                menu("Flash Factory rewards", labels("Factory outfit", "Botanist's outfit", "Thieving experience", "Agility experience", "Nothing"),
                        page(p, Offer.FACTORY_MASK, Offer.FACTORY_TOP, Offer.FACTORY_TROUSERS, Offer.FACTORY_GLOVES, Offer.FACTORY_BOOTS, Offer.ROGUE_KIT),
                        page(p, Offer.BOTANIST_MASK, Offer.BOTANIST_TOP, Offer.BOTANIST_TROUSERS, Offer.BOTANIST_GLOVES, Offer.BOTANIST_BOOTS, Offer.ADD_ON),
                        page(p, Offer.THIEVING_SMALL, Offer.THIEVING_MEDIUM, Offer.THIEVING_LARGE, Offer.THIEVING_HUGE),
                        page(p, Offer.AGILITY_SMALL, Offer.AGILITY_MEDIUM, Offer.AGILITY_LARGE, Offer.AGILITY_HUGE),
                        steps()));
    }

    /** A menu of up to four offers plus "More..." for the rest. */
    @SuppressWarnings("unchecked")
    static List<Step> page(Player p, Offer... offers) {
        int shown = offers.length <= 5 ? offers.length : 4;
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (int i = 0; i < shown; i++) {
            final Offer o = offers[i];
            labels.add(o.name + " (" + o.cost + ")");
            branches.add(steps(perform(() -> { String r = buy(p, o); if (r != null) p.sendMessage(r); })));
        }
        if (shown < offers.length) { labels.add("More..."); branches.add(page(p, java.util.Arrays.copyOfRange(offers, shown, offers.length))); }
        return steps(menu("Choose a reward", labels.toArray(new String[0]), branches.toArray(new List[0])));
    }

    public String describe(Player p) {
        Game g = game(p);
        return g == null ? "Flash Powder Factory: " + points(p) + " Brian points" : "Flash Powder Factory: score " + g.score + ", batches " + g.batches + ", ends in " + (g.endTick - tick) + " ticks";
    }
}
