package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * BIG8P2 "dnd": the Effigy Incubator and its effigies (RS3 wiki "Effigy Incubator", "Vicendithas",
 * "Transcript:Vicendithas", "Incubator hatch", "Effigy remnant", "Effigy casing", "Enriched dragonflesh",
 * "Dragonflesh", "Incubator Points", "The Effigy Incubator Reward Shop", "Volatile effigy", "Effigy lamp",
 * "Effigy star", "Dragonkin lamp", "Dragonkin lamp/XP", "Dragonkin star"; fetched 28 Sep 2026).
 *
 * <p><b>Map</b> (cache): the laboratory inside Kerapac's statue on Anachronia is on plane 1 at x 5505-5562,
 * y 2955-2992. The statue's door is the multiloc 117958 (5407,2404) on the Sins of the Father varbit 15817 (values
 * 5-10 show "Door"/"Enter"; the tracker scripts 4719/3715 read 15817 &gt;= 10 as the miniquest done) - the miniquest is
 * not ported, so the varbit is published as done (quest-gated content stays open until the quest exists natively).
 * Inside: Vicendithas (27234: Talk to, Set up incubator, Open shop, Hand in Materials), the lever 117979, the incubator
 * hatch multiloc 117973 (varbit 47801: 0 "Interact", 1 "Interact with"), twelve material hotspot tiles (117966 empty
 * spot, 117967 dragonflesh/Crafting, 117968 anima nuggets/Runecrafting, 117969 scrap metal/Smithing, 117970
 * nicknacks/Invention), the effigy casings 117971 and two Kerapac's workbenches 117972; the exit door 117963.
 *
 * <p><b>The D&amp;D</b>: once a month (tracker varbit 15893) the lever starts five minutes (the valve calibration's
 * valves have no interactive form in this cache, so "Set up incubator" calibrates at once - APPROXIMATION). While it
 * runs, hotspots give enriched materials (50495-50498; level 85 in the hotspot's skill, not boostable; about 30 a
 * minute, 1 per 2 ticks), effigy remnants (27230-27233, "Harvest") give two per action and sometimes an uncharged
 * effigy, the casings give one casing a 9 seconds (the wiki's "10 effigy casings (1 minute 30 seconds)"). Outside a
 * session hotspots give ordinary materials (50500-50503), one incubator point each at "Hand in Materials". Hotspots
 * change every minute. The workbench turns 20 enriched materials + 1 casing into an uncharged effigy (2,500 XP in the
 * material's skill). The hatch takes uncharged effigies; effigies put in during the five minutes are doubled; they are
 * collected charged ("(empty)") from Vicendithas, sometimes with a starved ancient effigy. Leaving the laboratory
 * trades enriched materials, casings and uncharged effigies to Vicendithas for a point each. Points (cap 100,000) buy
 * effigies at 200 (ten a month) and the pets at 5,000 once Effy is owned.
 *
 * <p><b>Effigies</b>: an (empty) effigy activates on the first XP in one of its four skills and becomes full after 60,000
 * XP (stored on the item as tenths, like the port's urns); effigies take priority over urns. Volatile/explosive: Cooking,
 * Fishing, Mining, Woodcutting; erratic/unstable: Divination, Farming, Hunter, Runecrafting. "Crack" gives an effigy
 * lamp (volatile/erratic) or star (explosive/unstable), 1/10 a dragonkin lamp/star. Lamps and stars pay the medium XP
 * lamp amount in one of the four skills; dragonkin ones pay floor((L^3 - 2L^2 + 100L)/20) (below 30: the gap to the next
 * level) in any skill, with a 1/100 Effy roll; the skill is chosen on the retail skill screen ({@link Native950DndSkillChoice}).
 * Distraction-and-diversion rewards do not fill effigies (wiki: D&amp;D XP
 * excluded, Shooting Star included). APPROXIMATIONS: stars pay ordinary XP (no bonus-XP pool is ported); remnant spawn
 * chance (1/100 gathers), remnant life (50 ticks after the first harvest), charging time (10 ticks), starved effigy
 * chance (1/20 collections) and the point value of traded casings/uncharged effigies (1 each) are not published.
 */
final class Native950DndEffigy implements Native950BossModule {
    static final String KEY = "dnd:effigy", DND = "effigy";
    static final int VICENDITHAS = 27234, LEVER = 117979, HATCH = 117973, CASINGS = 117971, WORKBENCH = 117972, EXIT_DOOR = 117963, STATUE_DOOR = 117958;
    static final int EMPTY_SPOT = 117966, CASING = 50499, STARVED_EFFIGY = 18778, DRAGONKIN_LAMP = 18782, DRAGONKIN_STAR = 50532, EFFY = 42459;
    static final int QUEST_VARBIT = 15817, DONE_VARBIT = 15893, HATCH_VARBIT = 47801, VARP = 9535;
    static final WorldTile LAB_ARRIVAL = new WorldTile(5514, 2971, 1), OUTSIDE = new WorldTile(5409, 2404, 0), DOOR_TILE = new WorldTile(5407, 2404, 0);
    static final WorldTile VICENDITHAS_TILE = new WorldTile(5526, 2979, 1), LEVER_TILE = new WorldTile(5525, 2974, 1), HATCH_TILE = new WorldTile(5525, 2976, 1), CASINGS_TILE = new WorldTile(5544, 2975, 1);
    static final int SESSION_TICKS = 500, ROTATE_TICKS = 100, GATHER_TICKS = 2, CASING_TICKS = 15, CONSTRUCT_TICKS = 5, CHARGE_TICKS = 10, REMNANT_LIFE = 50;
    static final int MATERIALS_PER_EFFIGY = 20, MONTHLY_SHOP_EFFIGIES = 10, POINT_CAP = 100_000, FULL_TENTHS = 600_000;
    static final int[][] HOTSPOT_TILES = {{5545, 2963}, {5555, 2974}, {5548, 2971}, {5556, 2986}, {5539, 2988}, {5548, 2979},
            {5542, 2974}, {5558, 2978}, {5542, 2981}, {5548, 2988}, {5550, 2965}, {5559, 2975}};

    /** A material hotspot kind: its object, skill, enriched and ordinary item, remnant NPC. */
    enum Material {
        DRAGONFLESH(117967, Skills.CRAFTING, 50495, 50500, 27230, "Crafting"), ANIMA(117968, Skills.RUNECRAFTING, 50496, 50501, 27231, "Runecrafting"),
        SCRAP(117969, Skills.SMITHING, 50497, 50502, 27232, "Smithing"), NICKNACKS(117970, Skills.INVENTION, 50498, 50503, 27233, "Invention");
        final int object, skill, enriched, ordinary, remnant; final String skillName;
        Material(int object, int skill, int enriched, int ordinary, int remnant, String skillName) { this.object = object; this.skill = skill; this.enriched = enriched; this.ordinary = ordinary; this.remnant = remnant; this.skillName = skillName; }
        static Material of(int object) { for (Material m : values()) if (m.object == object) return m; return null; }
        static Material byEnriched(int item) { for (Material m : values()) if (m.enriched == item) return m; return null; }
    }

    /** An effigy family: its items, material, the four skills it learns and what it cracks into. */
    enum Effigy {
        VOLATILE("Volatile", 50504, 50508, 50509, 50510, Material.DRAGONFLESH, 50528, false, Skills.COOKING, Skills.FISHING, Skills.MINING, Skills.WOODCUTTING),
        ERRATIC("Erratic", 50505, 50514, 50515, 50516, Material.ANIMA, 50529, false, Skills.DIVINATION, Skills.FARMING, Skills.HUNTER, Skills.RUNECRAFTING),
        EXPLOSIVE("Explosive", 50506, 50511, 50512, 50513, Material.SCRAP, 50530, true, Skills.COOKING, Skills.FISHING, Skills.MINING, Skills.WOODCUTTING),
        UNSTABLE("Unstable", 50507, 50517, 50518, 50519, Material.NICKNACKS, 50531, true, Skills.DIVINATION, Skills.FARMING, Skills.HUNTER, Skills.RUNECRAFTING);
        final String name; final int uncharged, empty, charged, full, reward; final Material material; final boolean star; final int[] skills;
        Effigy(String name, int uncharged, int empty, int charged, int full, Material material, int reward, boolean star, int... skills) {
            this.name = name; this.uncharged = uncharged; this.empty = empty; this.charged = charged; this.full = full; this.material = material; this.reward = reward; this.star = star; this.skills = skills;
        }
        boolean learns(int skill) { for (int s : skills) if (s == skill) return true; return false; }
        static Effigy byMaterial(Material m) { for (Effigy e : values()) if (e.material == m) return e; return null; }
        static Effigy byItem(int id) { for (Effigy e : values()) if (e.uncharged == id || e.empty == id || e.charged == id || e.full == id || e.reward == id) return e; return null; }
    }

    static final class Hotspot {
        final WorldTile tile; int type, rot; Material material; WorldObject object;
        Hotspot(WorldTile tile) { this.tile = tile; }
    }
    static final class Remnant { final NPC npc; final Material material; long diesAt = Long.MAX_VALUE; Remnant(NPC npc, Material m) { this.npc = npc; this.material = m; } }

    final List<Hotspot> hotspots = new ArrayList<>();
    final List<Remnant> remnants = new ArrayList<>();
    NPC vicendithas;
    long tick, nextRotate;
    boolean spawn = true;
    Native950BossRandom random;

    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndEffigy live() { return Native950BSysDistractions.activity(Native950DndEffigy.class); }

    static {
        Native950DndTrackerVars.register(DONE_VARBIT, VARP, p -> Native950Dnd.used(p, DND, Native950Dnd.Period.MONTHLY) > 0 ? 1 : 0);
        Native950DndTrackerVars.register(QUEST_VARBIT, VARP, p -> Native950Dnd.questDone(p, "Sins of the Father") ? 10 : 0);
    }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(VICENDITHAS, "Vicendithas");
        Native950Dnd.requireObject(LEVER, "Lever"); Native950Dnd.requireObject(CASINGS, "Effigy casings"); Native950Dnd.requireObject(WORKBENCH, "Kerapac's workbench");
        Native950Dnd.requireObject(EXIT_DOOR, "Door"); Native950Dnd.requireObject(EMPTY_SPOT, "Empty spot"); Native950Dnd.requireObject(117961, "Door");
        Native950Dnd.requireObject(117975, "Incubator hatch"); Native950Dnd.requireObject(117976, "Incubator hatch");
        String[] mat = {"Dragonflesh (Crafting)", "Anima nuggets (Runecrafting)", "Scrap metal (Smithing)", "Nicknacks (Invention)"};
        String[] enriched = {"Enriched dragonflesh", "Enriched anima nugget", "Enriched scrap metal", "Enriched nicknacks"};
        String[] ordinary = {"Dragonflesh", "Anima nugget", "Scrap metal", "Nicknacks"};
        String[] remnant = {"Effigy remnant (Crafting)", "Effigy remnant (Runecrafting)", "Effigy remnant (Smithing)", "Effigy remnant (Invention)"};
        for (Material m : Material.values()) {
            Native950Dnd.requireObject(m.object, mat[m.ordinal()]); Native950Dnd.requireItem(m.enriched, enriched[m.ordinal()]);
            Native950Dnd.requireItem(m.ordinary, ordinary[m.ordinal()]); Native950Dnd.requireNpc(m.remnant, remnant[m.ordinal()]);
        }
        for (Effigy e : Effigy.values()) {
            Native950Dnd.requireItem(e.uncharged, e.name + " effigy (uncharged)"); Native950Dnd.requireItem(e.empty, e.name + " effigy (empty)");
            Native950Dnd.requireItem(e.charged, e.name + " effigy"); Native950Dnd.requireItem(e.full, e.name + " effigy (full)");
            Native950Dnd.requireItem(e.reward, e.star ? "Effigy star" : "Effigy lamp");
        }
        Native950Dnd.requireItem(CASING, "Effigy casing"); Native950Dnd.requireItem(STARVED_EFFIGY, "Starved ancient effigy");
        Native950Dnd.requireItem(DRAGONKIN_LAMP, "Dragonkin lamp"); Native950Dnd.requireItem(DRAGONKIN_STAR, "Dragonkin star"); Native950Dnd.requireItem(EFFY, "Effy");
        for (Pet pet : Pet.values()) Native950Dnd.requireItem(pet.item, pet.name);
        if (com.rs.cache.Cache.STORE == null) return;
        com.rs.cache.loaders.ObjectDefinitions door = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(STATUE_DOOR);
        if (door.configFileId != QUEST_VARBIT || door.transforms == null || door.transforms.length < 11 || door.transforms[10] != 117961) throw new IllegalStateException("effigy lab door multiloc moved");
        com.rs.cache.loaders.ObjectDefinitions hatch = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(HATCH);
        if (hatch.configFileId != HATCH_VARBIT || hatch.transforms == null || hatch.transforms[0] != 117975 || hatch.transforms[1] != 117976) throw new IllegalStateException("incubator hatch multiloc moved");
        for (int v : new int[]{QUEST_VARBIT, DONE_VARBIT, HATCH_VARBIT})
            if (com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(v).baseVar != VARP) throw new IllegalStateException("effigy varbit " + v + " moved");
    }

    public int[] npcIds() { return new int[]{VICENDITHAS, 27230, 27231, 27232, 27233}; }
    public int[] objectIds() {
        return new int[]{LEVER, HATCH, CASINGS, WORKBENCH, EXIT_DOOR, STATUE_DOOR, 117961, EMPTY_SPOT, 117967, 117968, 117969, 117970};
    }
    public int[] itemIds() {
        List<Integer> ids = new ArrayList<>();
        for (Effigy e : Effigy.values()) { ids.add(e.charged); ids.add(e.full); ids.add(e.reward); }
        ids.add(DRAGONKIN_LAMP); ids.add(DRAGONKIN_STAR);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }

    static boolean inLab(WorldTile t) { return t.getPlane() == 1 && t.getX() >= 5505 && t.getX() <= 5562 && t.getY() >= 2955 && t.getY() <= 2992; }

    // ------------------------------------------------------------------ world

    public void worldTick() {
        tick++;
        if (!spawn) return;
        if (vicendithas == null || vicendithas.hasFinished()) vicendithas = Native950DndHerbyWerby.spawnAt(VICENDITHAS, VICENDITHAS_TILE, 0);
        if (hotspots.isEmpty()) setUp();
        if (!hotspots.isEmpty() && tick >= nextRotate) { rotate(); nextRotate = tick + ROTATE_TICKS; }
        for (int i = remnants.size() - 1; i >= 0; i--) {
            Remnant r = remnants.get(i);
            if (r.npc.hasFinished() || tick >= r.diesAt) { Native950Dnd.despawnNpc(r.npc); remnants.remove(i); }
        }
    }

    void setUp() {
        try { World.getRegion(new WorldTile(5540, 2975, 1).getRegionId(), true); } catch (RuntimeException unavailable) { return; }
        for (int[] xy : HOTSPOT_TILES) {
            WorldTile t = new WorldTile(xy[0], xy[1], 1);
            Hotspot h = new Hotspot(t);
            WorldObject o = null;
            for (int type : new int[]{10, 11}) { WorldObject c = World.getObjectWithType(t, type); if (c != null) o = c; }
            h.type = o == null ? 10 : o.getType(); h.rot = o == null ? 0 : o.getRotation();
            h.object = o; h.material = o == null ? null : Material.of(o.getId());
            hotspots.add(h);
        }
    }

    /** Every hotspot becomes one of the four materials or an empty spot. */
    void rotate() {
        for (Hotspot h : hotspots) {
            int pick = random().between(0, 4);
            h.material = pick == 4 ? null : Material.values()[pick];
            h.object = new WorldObject(h.material == null ? EMPTY_SPOT : h.material.object, h.type, h.rot, h.tile.getX(), h.tile.getY(), 1);
            World.spawnObject(h.object);
        }
    }

    Hotspot hotspotAt(WorldObject o) { for (Hotspot h : hotspots) if (h.tile.getX() == o.getX() && h.tile.getY() == o.getY() && o.getPlane() == 1) return h; return null; }
    Remnant remnant(NPC n) { for (Remnant r : remnants) if (r.npc == n) return r; return null; }

    public void worldCleared() { vicendithas = null; remnants.clear(); hotspots.clear(); nextRotate = 0; }

    // ------------------------------------------------------------------ per player

    static final Object SESSION = new Object();
    long sessionEnds(Player p) { Object v = p.getTemporaryAttributtes().get(SESSION); return v instanceof Long ? (Long) v : -1; }
    boolean inSession(Player p) { return tick < sessionEnds(p); }
    static int points(Player p) { return (int) Native950Dnd.get(p, "effigy.points"); }
    static void addPoints(Player p, int n) { if (n > 0) Native950Dnd.put(p, "effigy.points", Math.min(POINT_CAP, points(p) + n)); }
    static boolean calibrated(Player p) { return Native950Dnd.get(p, "effigy.calibrated") != 0; }

    /** "Set up incubator" (calibration; see the class note). */
    void setUpIncubator(Player p, NPC n) {
        if (calibrated(p)) { Native950Dnd.talk(p, n, steps(say(VICENDITHAS, "The incubator is already calibrated. Pull the lever when you are ready."))); return; }
        Native950Dnd.put(p, "effigy.calibrated", 1);
        Native950Dnd.talk(p, n, steps(say(VICENDITHAS, "Very well. The valves are set - yellow, orange and green. The incubator is calibrated; pull the lever to begin.")));
    }

    /** The lever: five minutes of the incubator, once a month. */
    boolean pull(Player p) {
        if (inSession(p)) { p.sendMessage("The incubator is already running."); return false; }
        if (!calibrated(p)) { p.sendMessage("The incubator needs to be calibrated first. Speak to Vicendithas."); return false; }
        if (!Native950Dnd.available(p, DND, Native950Dnd.Period.MONTHLY, 1)) { p.sendMessage("You have already powered the Effigy Incubator this month."); return false; }
        boolean skilled = false; for (Material m : Material.values()) skilled |= p.getSkills().getLevelForXp(m.skill) >= 85;
        if (!skilled) { p.sendMessage("You need level 85 in Crafting, Runecrafting, Smithing or Invention to use the incubator."); return false; }
        p.setNextAnimation(new Animation(827));
        Native950Dnd.use(p, DND, Native950Dnd.Period.MONTHLY);
        p.getTemporaryAttributtes().put(SESSION, tick + SESSION_TICKS);
        p.sendMessage("<col=ff9900>The Effigy Incubator hums into life. You have five minutes.</col>");
        return true;
    }

    public void playerTick(Player p) {
        long ends = sessionEnds(p);
        if (ends >= 0 && tick >= ends) { p.getTemporaryAttributtes().remove(SESSION); p.sendMessage("<col=ff9900>The Effigy Incubator winds down.</col>"); }
    }

    /** Gathering at a hotspot, a remnant or the casings: one Action that repeats. */
    final class Gather extends com.rs.game.player.actions.Action {
        final Hotspot hotspot; final Remnant remnant; final boolean casings;
        Gather(Hotspot hotspot, Remnant remnant, boolean casings) { this.hotspot = hotspot; this.remnant = remnant; this.casings = casings; }
        Material material() { return remnant != null ? remnant.material : hotspot == null ? null : hotspot.material; }
        // a delay of n = one action every n + 1 ticks (ActionManager)
        @Override public boolean start(Player p) { if (!check(p)) return false; setActionDelay(p, (casings ? CASING_TICKS : GATHER_TICKS) - 1); p.setNextAnimation(new Animation(827)); return true; }
        @Override public boolean process(Player p) { return check(p); }
        boolean check(Player p) {
            if (!inLab(p)) return false;
            if (casings) { if (!inSession(p)) { p.sendMessage("The casings can only be gathered while the incubator is running."); return false; } return true; }
            Material m = material();
            if (m == null) { p.sendMessage("There is nothing to gather here right now."); return false; }
            if (remnant != null && (remnant.npc.hasFinished() || !inSession(p))) return false;
            if (p.getSkills().getLevelForXp(m.skill) < 85) { p.sendMessage("You need level 85 " + m.skillName + " to gather these materials."); return false; }
            return true;
        }
        @Override public int processWithDelay(Player p) {
            p.setNextAnimation(new Animation(827));
            if (casings) { Native950Dnd.give(p, CASING, 1); return CASING_TICKS - 1; }
            Material m = material();
            if (inSession(p)) {
                int amount = remnant != null ? 2 : 1;
                Native950Dnd.give(p, m.enriched, amount);
                if (remnant != null) {
                    if (remnant.diesAt == Long.MAX_VALUE) remnant.diesAt = tick + REMNANT_LIFE;
                    if (random().chance(0.05D)) { Native950Dnd.give(p, Effigy.byMaterial(m).uncharged, 1); p.sendMessage("The remnant sheds an uncharged effigy!"); }
                } else if (random().chance(0.01D)) spawnRemnant(m, hotspot.tile);
            } else Native950Dnd.give(p, m.ordinary, 1);
            return GATHER_TICKS - 1;
        }
        @Override public void stop(Player p) { setActionDelay(p, 1); }
    }

    void spawnRemnant(Material m, WorldTile near) {
        WorldTile t = Native950DndEvilTree.freeNear(near, 3);
        if (t == null) return;
        NPC n = Native950Dnd.spawnNpc(m.remnant, t, 0);
        remnants.add(new Remnant(n, m));
        for (Player p : Native950Dnd.playersNear(near, 20)) if (inLab(p)) p.sendMessage("<col=ff9900>An effigy remnant has appeared!</col>");
    }

    /** Kerapac's workbench: 20 enriched + 1 casing -> an uncharged effigy (2,500 XP). {@code only} = make-all of one kind. */
    int construct(Player p, Effigy only, boolean all) {
        int made = 0;
        for (int guard = 0; guard < 100; guard++) {
            Effigy pick = null;
            for (Effigy e : Effigy.values()) {
                if (only != null && e != only) continue;
                if (Native950Dnd.carried(p, e.material.enriched) >= MATERIALS_PER_EFFIGY && p.getSkills().getLevelForXp(e.material.skill) >= 85) { pick = e; break; }
            }
            if (pick == null || Native950Dnd.carried(p, CASING) < 1) break;
            if (!Native950Skilling.hasSpace(p, pick.uncharged, 1) && Native950Dnd.carried(p, pick.material.enriched) > MATERIALS_PER_EFFIGY) break;
            Native950Dnd.take(p, pick.material.enriched, MATERIALS_PER_EFFIGY); Native950Dnd.take(p, CASING, 1);
            Native950Skilling.giveItem(p, pick.uncharged, 1);
            p.getSkills().addXp(pick.material.skill, 2500);
            made++;
            if (!all) break;
        }
        if (made == 0) p.sendMessage("You need 20 enriched materials of one kind, an effigy casing and level 85 in its skill.");
        else { p.setNextAnimation(new Animation(898)); p.sendMessage("You construct " + made + " uncharged effig" + (made == 1 ? "y." : "ies.")); }
        return made;
    }

    /** The incubator hatch: uncharged effigies go in (doubled during the five minutes); charged ones come back via Vicendithas. */
    int deposit(Player p) {
        int n = 0;
        for (Effigy e : Effigy.values()) {
            int have = Native950Dnd.carried(p, e.uncharged);
            if (have == 0) continue;
            Native950Dnd.take(p, e.uncharged, have);
            int count = inSession(p) ? have * 2 : have;
            Native950Dnd.add(p, "effigy.hatch." + e.name(), count);
            n += have;
        }
        if (n == 0) { p.sendMessage("You do not have any uncharged effigies to incubate."); return 0; }
        Native950Dnd.put(p, "effigy.readyAt", Native950Dnd.now() + CHARGE_TICKS * 600L);
        p.sendMessage("You place " + n + " uncharged effig" + (n == 1 ? "y" : "ies") + " into the incubator" + (inSession(p) ? "; the running incubator doubles them." : "."));
        publishHatch(p);
        return n;
    }

    static int incubating(Player p) { int n = 0; for (Effigy e : Effigy.values()) n += (int) Native950Dnd.get(p, "effigy.hatch." + e.name()); return n; }
    static void publishHatch(Player p) { Native950DndTrackerVars.send(p, HATCH_VARBIT, incubating(p) > 0 ? 1 : 0); }

    /** Vicendithas hands over charged effigies once they are ready. */
    int collect(Player p) {
        if (incubating(p) == 0) return 0;
        if (Native950Dnd.now() < Native950Dnd.get(p, "effigy.readyAt")) { p.sendMessage("Your effigies are still charging."); return 0; }
        int n = 0;
        for (Effigy e : Effigy.values()) {
            int count = (int) Native950Dnd.get(p, "effigy.hatch." + e.name());
            if (count <= 0) continue;
            Native950Dnd.give(p, e.empty, count); Native950Dnd.put(p, "effigy.hatch." + e.name(), 0); n += count;
        }
        if (random().chance(0.05D)) { Native950Dnd.give(p, STARVED_EFFIGY, 1); p.sendMessage("A starved ancient effigy tumbles out with them."); }
        p.sendMessage("Vicendithas hands you " + n + " charged effig" + (n == 1 ? "y." : "ies."));
        publishHatch(p);
        return n;
    }

    /** "Hand in Materials" and leaving: ordinary materials, leftover enriched ones, casings and uncharged effigies -> points. */
    int handIn(Player p, boolean leaving) {
        int total = 0;
        for (Material m : Material.values()) {
            int a = Native950Dnd.carried(p, m.ordinary); if (a > 0) { Native950Dnd.take(p, m.ordinary, a); total += a; }
            if (leaving || !inSession(p)) { int b = Native950Dnd.carried(p, m.enriched); if (b > 0) { Native950Dnd.take(p, m.enriched, b); total += b; } }
        }
        if (leaving) {
            int c = Native950Dnd.carried(p, CASING); if (c > 0) { Native950Dnd.take(p, CASING, c); total += c; }
            for (Effigy e : Effigy.values()) { int u = Native950Dnd.carried(p, e.uncharged); if (u > 0) { Native950Dnd.take(p, e.uncharged, u); total += u; } }
        }
        addPoints(p, total);
        if (total > 0) p.sendMessage("Vicendithas takes " + total + " material" + (total == 1 ? "" : "s") + " for " + total + " incubator point" + (total == 1 ? "" : "s") + ". You have " + points(p) + ".");
        return total;
    }

    // ------------------------------------------------------------------ shop

    enum Pet {
        JEFFY("Jeffy", 50520), GEFFY("Geffy", 50522), LEFFY("Leffy", 50524), SEFFY("Seffy", 50526);
        final String name; final int item; Pet(String name, int item) { this.name = name; this.item = item; }
    }

    static long month() { return Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, Native950Dnd.now()); }
    static int boughtThisMonth(Player p) { return Native950Dnd.get(p, "effigy.shopMonth", Long.MIN_VALUE) == month() ? (int) Native950Dnd.get(p, "effigy.shopBought") : 0; }

    boolean buyEffigy(Player p, Effigy e) {
        if (boughtThisMonth(p) >= MONTHLY_SHOP_EFFIGIES) { p.sendMessage("Sold out: you can buy ten effigies a month."); return false; }
        if (points(p) < 200) { p.sendMessage("You need 200 incubator points."); return false; }
        Native950Dnd.put(p, "effigy.points", points(p) - 200);
        Native950Dnd.put(p, "effigy.shopMonth", month()); Native950Dnd.put(p, "effigy.shopBought", boughtThisMonth(p) + 1);
        Native950Dnd.give(p, e.empty, 1);
        return true;
    }

    boolean buyPet(Player p, Pet pet) {
        if (Native950Dnd.get(p, "effigy.effy") == 0) { p.sendMessage("You must own Effy to unlock this pet."); return false; }
        if (Native950Dnd.get(p, "effigy.pet." + pet.name()) != 0) { p.sendMessage("You already own " + pet.name + "."); return false; }
        if (points(p) < 5000) { p.sendMessage("You need 5,000 incubator points."); return false; }
        Native950Dnd.put(p, "effigy.points", points(p) - 5000); Native950Dnd.put(p, "effigy.pet." + pet.name(), 1);
        Native950Dnd.give(p, pet.item, 1);
        return true;
    }

    List<Step> shop(Player p) {
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (Effigy e : Effigy.values()) { labels.add(e.name + " effigy (200)"); branches.add(steps(perform(() -> buyEffigy(p, e)))); }
        for (Pet pet : Pet.values()) { labels.add(pet.name + " (5,000)"); branches.add(steps(perform(() -> buyPet(p, pet)))); }
        return steps(Native950DndHerbyWerby.pages("Effigy Incubator Reward Shop - " + points(p) + " points", labels, branches, 0));
    }

    // ------------------------------------------------------------------ effigies: filling, cracking, lamps

    /** Suppresses effigy filling while a D&amp;D pays its reward (wiki: D&amp;D XP does not fill effigies). */
    static final ThreadLocal<Boolean> REWARD = ThreadLocal.withInitial(() -> false);

    /** Skills.addXp hook: {@code xp} in {@code skill} fills the first charged effigy that learns it, else activates an empty one. */
    static void gained(Player p, int skill, double xp) {
        if (p == null || !p.isNative950() || xp <= 0 || REWARD.get() || p.getInventory() == null) return;
        int tenths = (int) Math.round(xp * 10);
        for (int guard = 0; guard < 4 && tenths > 0; guard++) {
            int slot = -1; Effigy kind = null;
            for (int s = 0; s < 28 && slot < 0; s++) {
                Item it = p.getInventory().getItem(s);
                if (it == null) continue;
                for (Effigy e : Effigy.values()) if (it.getId() == e.charged && e.learns(skill)) { slot = s; kind = e; break; }
            }
            if (slot < 0) {
                slot=Native950BroochOfTheGods.restoreEffigy(p,skill);
                if(slot==-1)return;
                if(slot>=0)kind=Effigy.byItem(p.getInventory().getItem(slot).getId());
            }
            if (slot < 0) {
                for (Effigy e : Effigy.values()) {
                    if (!e.learns(skill) || Native950Dnd.carried(p,e.empty)==0&&!Native950BroochOfTheGods.available(p,e.empty)) continue;
                    boolean activated=Native950Dnd.carried(p,e.empty)>0
                        ? Native950Skilling.exchange(p,new Item[]{new Item(e.empty)},new Item[]{new Item(e.charged)})
                        : Native950BroochOfTheGods.activate(p,e.empty,e.charged);
                    if(!activated)return;
                    slot = p.getInventory().getItems().lookupSlot(e.charged); kind = e;
                    p.sendMessage("Your " + e.name.toLowerCase() + " effigy begins to absorb knowledge.");
                    break;
                }
            }
            if (slot < 0) return;
            Item effigy = p.getInventory().getItem(slot);
            int add = Math.min(FULL_TENTHS - effigy.getCharges(), tenths);
            effigy.setCharges(effigy.getCharges() + add); effigy.generateUUID(); tenths -= add;
            if (effigy.getCharges() >= FULL_TENTHS) {
                p.getInventory().getItems().set(slot, new Item(kind.full, 1));
                p.sendMessage("<col=ff9900>Your " + kind.name.toLowerCase() + " effigy is full of knowledge. Crack it open!</col>");
            }
            p.getInventory().refresh(slot);
        }
    }

    /** True while a charged or empty effigy would take this skill's XP (effigies take priority over urns). */
    static boolean filling(Player p, int skill) {
        if (p == null || p.getInventory() == null) return false;
        for (Effigy e : Effigy.values()) if (e.learns(skill) && (Native950Dnd.carried(p, e.charged) > 0 || Native950Dnd.carried(p, e.empty) > 0 || Native950BroochOfTheGods.available(p,e.empty))) return true;
        return false;
    }

    static double dragonkinXp(int skill, int level) {
        return Native950AncientEffigies.lampXp(skill,level);
    }

    void crack(Player p, int slot, Effigy e) {
        Item it = p.getInventory().getItem(slot);
        if (it == null || it.getId() != e.full) return;
        boolean dragonkin = random().chance(0.1D);
        int reward = dragonkin ? (e.star ? DRAGONKIN_STAR : DRAGONKIN_LAMP) : e.reward;
        p.getInventory().getItems().set(slot, new Item(reward, 1)); p.getInventory().refresh(slot);
        p.sendMessage("You crack open the effigy and find " + (dragonkin ? "a dragonkin " + (e.star ? "star" : "lamp") : "an effigy " + (e.star ? "star" : "lamp")) + " inside.");
    }

    /** Lamps and stars: the retail skill screen (interface 1263) limited to the item's skills. */
    void useReward(Player p, int slot, int id) {
        Effigy e = Effigy.byItem(id);
        boolean dragonkin = id == DRAGONKIN_LAMP || id == DRAGONKIN_STAR;
        int[] skills = dragonkin ? Native950Dnd.SKILLS : e.skills;
        Native950DndSkillChoice.open(p, slot, id, dragonkin ? "Choose a skill." : "Choose one of the effigy's skills.", skills, skill -> {
            Item now = p.getInventory().getItem(slot);
            if (now == null || now.getId() != id) return;
            int level = p.getSkills().getLevelForXp(skill);
            double xp = dragonkin ? dragonkinXp(skill, level) : Native950XpLamps.reward(skill, level, 1);
            p.getInventory().deleteItem(slot, now);
            double got = p.getSkills().addNative950RewardXp(skill, xp);
            if (dragonkin) {
                p.sendMessage("As you focus on your chosen memories, you feel a burning malevolence in the back of your mind. You have gained new insight into " + Native950Dnd.skillName(skill) + "... but at what cost?");
                if (Native950Dnd.get(p, "effigy.effy") == 0 && random().chance(0.01D)) {
                    Native950Dnd.put(p, "effigy.effy", 1); Native950Dnd.give(p, EFFY, 1);
                    p.sendMessage("<col=00FF00>You have unlocked Effy!</col>");
                }
            }
            p.sendMessage(String.format(java.util.Locale.ROOT, "You gain %,.1f %s XP.", got, Native950Dnd.skillName(skill)));
        });
    }

    // ------------------------------------------------------------------ hooks

    public boolean handlesItem(Player p, int id, String option) {
        Effigy e = Effigy.byItem(id);
        if (e != null && id == e.charged) return "Check level".equalsIgnoreCase(option);
        if (e != null && id == e.full) return "Crack".equalsIgnoreCase(option);
        if (e != null && id == e.reward) return "Rub".equalsIgnoreCase(option) || "Choose skill".equalsIgnoreCase(option);
        if (id == DRAGONKIN_LAMP) return "Rub".equalsIgnoreCase(option);
        if (id == DRAGONKIN_STAR) return "Gain xp".equalsIgnoreCase(option);
        return false;
    }

    public void useInventory(Player p, int slot, int id, String option) {
        Effigy e = Effigy.byItem(id);
        if (e != null && id == e.charged) {
            Item it = p.getInventory().getItem(slot);
            int pct = it == null ? 0 : (int) (100L * it.getCharges() / FULL_TENTHS);
            p.sendMessage("Your " + e.name.toLowerCase() + " effigy is " + pct + "% full (" + String.format(java.util.Locale.ROOT, "%,.1f", it == null ? 0 : it.getCharges() / 10.0) + " / 60,000 XP).");
            return;
        }
        if (e != null && id == e.full) { crack(p, slot, e); return; }
        useReward(p, slot, id);
    }

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (n == null) return false;
        if (n.getId() == VICENDITHAS) return inLab(n) && option >= 1 && option <= 5 && option != 2;
        return remnant(n) != null && option == 1;
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (n.getId() != VICENDITHAS) {
            Remnant r = remnant(n);
            if (r != null) p.getActionManager().setAction(new Gather(null, r, false));
            return;
        }
        if (option == 3) { setUpIncubator(p, n); return; }
        if (option == 4) { Native950Dnd.talk(p, n, shop(p)); return; }
        if (option == 5) { if (handIn(p, false) == 0) p.sendMessage("You have no materials to hand in."); return; }
        if (collect(p) > 0) return;
        Native950Dnd.talk(p, n, steps(say(VICENDITHAS, "What do you want?"),
                menu("Choose an option", labels("Who are you?", "How does the incubator work?", "Nothing."),
                        steps(say(VICENDITHAS, "Have you forgotten already? Is the human memory so quick to delete itself? I am Vicendithas, a dragonkin of the Dactyl and the person assisting you with this effigy incubator.")),
                        steps(say(VICENDITHAS, "Calibrate the incubator with me, then pull the lever. For five minutes the hotspots here yield enriched materials; twenty of one kind and a casing make an effigy at the workbench."),
                                say(VICENDITHAS, "Place your uncharged effigies in the hatch - before the time runs out, and the incubator doubles them - and collect them from me once they are charged.")),
                        steps())));
    }

    public String examineNpc(Player p, NPC n) { return remnant(n) != null ? "A self-aware ancient effigy. But at what cost?" : null; }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option < 1) return false;
        int id = o.getId();
        if (id == STATUE_DOOR || id == 117961) return option == 1 && o.matches(DOOR_TILE);
        if (!inLab(o)) return false;
        if (id == EXIT_DOOR || id == LEVER || id == CASINGS || id == HATCH || id == 117975 || id == 117976) return option == 1;
        if (id == WORKBENCH) return option >= 1 && option <= 5;
        return (id == EMPTY_SPOT || Material.of(id) != null) && option == 1 && hotspotAt(o) != null;
    }

    /** Multiloc clicks: the client sends the drawn form (door 117961, hatch 117975/117976) for the placed parent. */
    public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null) return false;
        if (o.getId() == STATUE_DOOR) return clickedId == 117961 && o.matches(DOOR_TILE);
        return o.getId() == HATCH && (clickedId == 117975 || clickedId == 117976) && inLab(o);
    }

    /** The statue door's own tile is walled by floor decoration on every side: it is used from the step east of it. */
    public WorldTile approach(Player p, WorldObject o, int option) {
        return o != null && (o.getId() == STATUE_DOOR || o.getId() == 117961) ? OUTSIDE : null;
    }

    public void useObject(Player p, WorldObject o, int option) {
        int id = o.getId();
        if (id == STATUE_DOOR || id == 117961) {
            if (!Native950Dnd.questDone(p, "Sins of the Father")) { p.sendMessage("You must complete Sins of the Father before being able to use the Effigy Incubator."); return; }
            p.setNextWorldTile(LAB_ARRIVAL); return;
        }
        if (id == EXIT_DOOR) { leave(p); p.setNextWorldTile(OUTSIDE); return; }
        if (id == LEVER) { pull(p); return; }
        if (id == HATCH || id == 117975 || id == 117976) { deposit(p); return; }
        if (id == CASINGS) { p.getActionManager().setAction(new Gather(null, null, true)); return; }
        if (id == WORKBENCH) { construct(p, option == 1 ? null : Effigy.values()[option - 2], option != 1); return; } // Construct, Make-all volatile/erratic/explosive/unstable
        Hotspot h = hotspotAt(o);
        if (h != null) p.getActionManager().setAction(new Gather(h, null, false));
    }

    /** Leaving the laboratory: session ends; leftover enriched materials, casings and uncharged effigies are traded for points. */
    void leave(Player p) { handIn(p, true); p.getTemporaryAttributtes().remove(SESSION); }

    public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (inLab(new WorldTile(fromX, fromY, fromPlane)) && !inLab(p)) leave(p);
    }

    public void onLogout(Player p) { if (inLab(p)) leave(p); }
    public void onLogin(Player p) { publishHatch(p); }

    /** A monthly token for the Effigy Incubator: another five minutes this month (the calibration is kept). */
    static void tokenReset(Player p) { Native950DndTrackerVars.refresh(p); }

    public String describe(Player p) { StringBuilder b = new StringBuilder("Effigy Incubator: hotspots "); for (Hotspot h : hotspots) b.append(h.material == null ? '-' : h.material.name().charAt(0)); return b.toString(); }
}
