package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * SKILLS11 construction: Fort Forinthry building (RS3 wiki "Fort Forinthry" section Constructing, "Fort Forinthry
 * blueprints", "Construction hotspot", "Optimal Construction hotspot", "Perfect Build (status)", the building tier
 * templates, "Fort Forinthry/Walls and gates", "Eternal reinforcement", "Fort Forinthry lodestone", "Side gate",
 * "Eastern border wall").
 *
 * <p>The fort is already in the 950 map as multilocs (the wiki's own trivia: "the first full scale area built using
 * purely multilocs"): each building's scenery follows one varbit (0 = unbuilt, 1..3 = tier), each wall/gate one varbit
 * (0/1), and every Construction hotspot is its own multiloc on its own varbit (0 hidden, 1 = 125060 Construction hotspot,
 * 2 = 125061 Optimal Construction hotspot). This class keeps the per-player fort state (feature tag {@link #TAG}) and
 * publishes those varbits, so the player sees their own fort exactly as retail's per-player multilocs do.
 *
 * <p>Flow (wiki): "Check plans" on the blueprints table (125059) lists the blueprints; starting one takes the materials
 * (noted or unnoted), yields no experience and adds the building's hotspots, one of them optimal. Building at a hotspot
 * gains progress and experience every 1.8 seconds (3 ticks); 80% of the experience is spread over the progress, the
 * remaining 20% is paid on the last batch. The optimal hotspot gives 40% more progress, keeps the Perfect Build bonus
 * (+3% base experience per 5% of Perfect Build, starting at 100% = +60%) and moves about every 30 seconds; a regular
 * hotspot depletes Perfect Build. The Workshop raises hotspot experience by 5/10/15% per tier. Only one blueprint at a
 * time; scrapping returns nothing. Buildings need their previous tier; a finished tier can be rebuilt for experience.
 */
public final class Native950ConstructionFort {
    private Native950ConstructionFort() { }

    /** Feature-state tag (SKILLS11 construction range 135-139). */
    public static final int TAG = 135, VERSION = 1, MAX_BYTES = 1024;
    static final int BLUEPRINTS = 125059, HOTSPOT = 125060, OPTIMAL = 125061;
    /** Progress units per batch: cache param 8760 / wiki batches (walls 800 / 160, lodestone 250 / 50, eternal 5600 / 1120). */
    static final int PROGRESS_REGULAR = 5;
    /** "Interacting with the optimal hotspot ... increases progress ... by 40%" (wiki): 5 x 1.4. */
    static final int PROGRESS_OPTIMAL = 7;
    /** "Experience and progress is gained continuously in 1.8-second intervals." */
    static final int BATCH_TICKS = 3;
    /** "The location of the optimal hotspot changes randomly with it typically staying in place for about 30 seconds." */
    static final int OPTIMAL_TICKS = 50;
    /** Test seam: acceptances pin the optimal hotspot (RNG) by raising this; production keeps {@link #OPTIMAL_TICKS}. */
    static int optimalTicks = OPTIMAL_TICKS;
    /** APPROX (wiki silent on the rate): a regular-hotspot batch removes 1% of Perfect Build. */
    static final int PERFECT_DECAY = 1;
    /**
     * Until the fort's quest line (New Foundations onwards) exists, the local server can show every player a fully
     * rebuilt fort, as retail's "Fort Forinthry (tier 3)": each building at tier 3, every wall and gate, the lodestone,
     * the side gate and the eastern border wall standing (user request 3 Oct 2026). The default lives in {@link State#tier},
     * so the buildings' amenities, benefits and NPCs come with the look; a player's own builds are still saved as they
     * are, and finished tiers can be rebuilt for experience as in retail. Off unless the JVM property
     * {@code valthyron952.fort.prebuilt} is true (Start-950Server.ps1 passes it), so the construction acceptances keep
     * testing the build-up from an empty fort.
     */
    /**
     * Read on every call so a late {@code -Dvalthyron952.fort.prebuilt=true} (or a test toggle) is
     * honoured. A static field would freeze the value at first class load.
     */
    static boolean prebuilt() { return Boolean.getBoolean("valthyron952.fort.prebuilt"); }
    /** The highest tier a site reaches: 3 for a building, 1 for a wall, gate or miscellaneous build. */
    static int fullTier(String site) { Site s = SITES.get(site); return s == null ? 0 : s.building() ? 3 : 1; }

    /** Construction build animation the furniture code already uses (APPROX retained from the 910 port). */
    static final int ANIMATION = 3683;
    static final int HAMMER = 2347, SAW = 8794, CRYSTAL_SAW = 9625;

    // ------------------------------------------------------------------ data

    public static final class Site {
        public final String key, name; public final int varbit; public final int[] hotspots;
        Site(String key, String name, int varbit, int[] hotspots) { this.key = key; this.name = name; this.varbit = varbit; this.hotspots = hotspots; }
        public boolean building() { return plan(key, 1) != null && plan(key, 1).kind == Kind.BUILDING; }
    }
    public enum Kind { BUILDING, WALL, MISC, ETERNAL }
    public static final class Plan {
        public final int item, tier, level, progress; public final Kind kind; public final String site, name; public final double xp;
        public final int[][] materials; // {unnoted, noted, qty}
        public final String[] requires;
        Plan(String[] f) {
            item = Integer.parseInt(f[1]); kind = Kind.valueOf(f[2].toUpperCase()); site = f[3]; tier = Integer.parseInt(f[4]);
            name = f[5]; level = Integer.parseInt(f[6]); xp = Double.parseDouble(f[7]); progress = Integer.parseInt(f[8]);
            String[] m = f[9].split(";"); materials = new int[m.length][];
            for (int i = 0; i < m.length; i++) {
                String[] q = m[i].split("x"); String[] ids = q[0].split("/");
                materials[i] = new int[] { Integer.parseInt(ids[0]), Integer.parseInt(ids[1]), Integer.parseInt(q[1]) };
            }
            requires = "-".equals(f[10]) ? new String[0] : f[10].split(",");
            if (item < 1 || level < 1 || xp <= 0 || progress < PROGRESS_REGULAR || name.isEmpty()) throw new IllegalArgumentException("Bad fort plan " + item);
        }
        /** Wiki batches at a regular hotspot. */
        public int batches() { return (progress + PROGRESS_REGULAR - 1) / PROGRESS_REGULAR; }
    }

    private static final Map<String, Site> SITES = new LinkedHashMap<>();
    private static final Map<Integer, Plan> PLANS = new LinkedHashMap<>();
    static {
        for (String[] f : Native950ConstructionAssets.rows("construction-fort-950.tsv")) {
            if (f[0].equals("site")) {
                String[] h = f[4].split(","); int[] ids = new int[h.length];
                for (int i = 0; i < h.length; i++) ids[i] = Integer.parseInt(h[i]);
                SITES.put(f[1], new Site(f[1], f[2], Integer.parseInt(f[3]), ids));
            } else if (f[0].equals("plan")) { Plan p = new Plan(f); PLANS.put(p.item, p); }
            else throw new IllegalStateException("Unknown fort row " + f[0]);
        }
        for (Plan p : PLANS.values()) if (p.kind != Kind.ETERNAL && !SITES.containsKey(p.site)) throw new IllegalStateException("Fort plan without site " + p.item);
    }

    public static List<Plan> plans() { return Collections.unmodifiableList(new ArrayList<>(PLANS.values())); }
    public static Plan plan(int item) { return PLANS.get(item); }
    public static Site site(String key) { return SITES.get(key); }
    public static List<Site> sites() { return Collections.unmodifiableList(new ArrayList<>(SITES.values())); }
    static Plan plan(String site, int tier) { for (Plan p : PLANS.values()) if (p.site.equals(site) && p.tier == tier) return p; return null; }
    /** Hotspot base object id -> owning site. */
    static Site hotspotSite(int objectId) { for (Site s : SITES.values()) for (int h : s.hotspots) if (h == objectId) return s; return null; }
    static boolean isHotspot(int objectId) { return hotspotSite(objectId) != null; }
    static int[] objectIds() {
        List<Integer> ids = new ArrayList<>(); ids.add(BLUEPRINTS);
        for (Site s : SITES.values()) for (int h : s.hotspots) ids.add(h);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }

    /**
     * Re-checks every row against the cache: plan level (2645), XP x10 (2697), progress (8760), materials (direct inputs
     * 2655../2665.. or the alternative structs in 2675..), the blueprint/hotspot object names, and every hotspot's
     * multiloc varbit and forms. Returns the list of mismatches (empty = bound).
     */
    public static List<String> verifyCacheBindings() {
        List<String> problems = new ArrayList<>();
        if (!"Fort Forinthry blueprints".equals(name(BLUEPRINTS))) problems.add("125059 is " + name(BLUEPRINTS));
        if (!"Construction hotspot".equals(name(HOTSPOT)) || !"Optimal Construction hotspot".equals(name(OPTIMAL))) problems.add("hotspot forms");
        for (Site s : SITES.values()) {
            for (int h : s.hotspots) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(h);
                // Single-hotspot sites (lodestone, side gate) have no optimal form: [-1, 125060].
                if (d.transforms == null || d.transforms.length < 2 || d.transforms[1] != HOTSPOT
                        || (s.hotspots.length > 1 && (d.transforms.length < 3 || d.transforms[2] != OPTIMAL)))
                    problems.add("hotspot " + h + " forms");
            }
            if (VarBitDefinitions.getClientVarpBitDefinitions(s.varbit) == null) problems.add("site varbit " + s.varbit);
        }
        for (Plan p : PLANS.values()) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(p.item);
            int level = d.getCSOpcode(2645, 0), xp10 = d.getCSOpcode(2697, 0), progress = d.getCSOpcode(8760, 0);
            if (level != p.level) problems.add(p.item + " level cache " + level + " table " + p.level);
            if (Math.round(p.xp * 10) != xp10) problems.add(p.item + " xp cache " + xp10 / 10.0 + " table " + p.xp);
            if (progress != p.progress) problems.add(p.item + " progress cache " + progress + " table " + p.progress);
            Map<Integer, Integer> cache = new LinkedHashMap<>();
            for (int i = 0; i < 10; i++) {
                int in = d.getCSOpcode(2655 + i, 0), n = d.getCSOpcode(2665 + i, 0);
                if (in > 0 && n > 0) cache.put(unnoted(in), n);
                int alt = d.getCSOpcode(2675 + i, 0);
                if (alt > 0) { Map<Integer, Object> st = Native950ConstructionStructs.params(alt); Object a = st.get(2655), q = st.get(2665);
                    if (a instanceof Integer && q instanceof Integer) cache.put(unnoted((Integer) a), (Integer) q); }
            }
            Map<Integer, Integer> table = new LinkedHashMap<>();
            for (int[] m : p.materials) table.put(m[0], m[2]);
            if (!cache.equals(table)) problems.add(p.item + " materials cache " + cache + " table " + table);
            for (int[] m : p.materials) {
                ItemDefinitions noted = ItemDefinitions.getItemDefinitions(m[1]);
                if (noted.certId != m[0]) problems.add(p.item + " noted form " + m[1] + " of " + m[0]);
            }
        }
        return problems;
    }
    private static String name(int object) { ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(object); return d == null ? null : d.name; }
    private static int unnoted(int id) { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); return d != null && d.isNoted() ? d.certId : id; }

    // ------------------------------------------------------------------ state (feature tag 135)

    public static final class State {
        final Map<String, Integer> built = new LinkedHashMap<>();
        int active; int progress; int perfect; String target; // target site of the active plan (eternal: the chosen tier-3 site)
        transient int optimal = -1, optimalAge;
        /** The tier this player built themselves (what is saved). */
        int stored(String site) { Integer v = built.get(site); return v == null ? 0 : v; }
        /** The tier the fort shows and works at: the player's own, or the full tier while {@link #prebuilt()}. */
        public int tier(String site) { int own = stored(site); return prebuilt() ? Math.max(own, fullTier(site)) : own; }
        public int active() { return active; }
        public int progress() { return progress; }
        public int perfect() { return perfect; }
        public String target() { return target; }
        byte[] encode() {
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
                out.writeByte(VERSION); out.writeByte(built.size());
                for (Map.Entry<String, Integer> e : built.entrySet()) { out.writeUTF(e.getKey()); out.writeByte(e.getValue()); }
                out.writeInt(active); out.writeInt(progress); out.writeByte(perfect); out.writeUTF(target == null ? "" : target);
                return bytes.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static State decode(byte[] data) throws IOException {
            State s = new State();
            if (data == null) return s;
            if (data.length > MAX_BYTES) throw new IOException("Fort state too large");
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            if (in.readUnsignedByte() != VERSION) throw new IOException("Unknown fort state version");
            int n = in.readUnsignedByte();
            for (int i = 0; i < n; i++) {
                String key = in.readUTF(); int tier = in.readUnsignedByte();
                if (!SITES.containsKey(key) || tier > 3) throw new IOException("Bad fort site " + key);
                s.built.put(key, tier);
            }
            s.active = in.readInt(); s.progress = in.readInt(); s.perfect = in.readUnsignedByte(); String t = in.readUTF();
            s.target = t.isEmpty() ? null : t;
            if (s.active != 0 && (!PLANS.containsKey(s.active) || s.target == null || !SITES.containsKey(s.target)
                    || s.progress < 0 || s.progress >= PLANS.get(s.active).progress || s.perfect > 100)) throw new IOException("Bad fort blueprint");
            if (in.available() != 0) throw new IOException("Trailing fort state");
            return s;
        }
    }
    /** Feature-state validation hook: true when the saved block decodes. */
    public static boolean validSaved(byte[] data) { try { State.decode(data); return true; } catch (IOException | RuntimeException bad) { return false; } }

    private static final Object KEY = new Object();
    public static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s;
        try { s = State.decode(Native950FeatureState.stored(p).get(TAG)); } catch (IOException | RuntimeException corrupt) { s = new State(); }
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    static void save(Player p, State s) {
        Native950FeatureState.put(p, TAG, s.built.isEmpty() && s.active == 0 ? null : s.encode());
    }
    /** Test/login seam: drops the cached state so the next read decodes the feature tag again. */
    static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); }

    // ------------------------------------------------------------------ varbits

    /** Writes a varbit into the player's varp and pushes the whole varp to the 950 client (the native varp writer). */
    static void varbit(Player p, int varbit, int value) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(varbit);
        if (d == null || d.baseVar < 0) return;
        p.getVarsManager().setVarBit(varbit, value);
        int varp = p.getVarsManager().getValue(d.baseVar);
        if (p.getRealChannel() != null)
            p.getRealChannel().write(varp >= -128 && varp <= 127 ? com.rs.network.protocol.modern950.Native950Packets.varpSmall(d.baseVar, varp)
                    : com.rs.network.protocol.modern950.Native950Packets.varp(d.baseVar, varp));
    }
    static int hotspotVarbit(int hotspot) { return ObjectDefinitions.getObjectDefinitions(hotspot).configFileId; }

    /** Login: every site's built state and the active blueprint's hotspots. */
    public static void publish(Player p) {
        State s = state(p);
        Site active = s.active == 0 ? null : SITES.get(s.target);
        if (active != null && s.optimal < 0 && active.hotspots.length > 1) s.optimal = ThreadLocalRandom.current().nextInt(active.hotspots.length);
        for (Site site : SITES.values()) varbit(p, site.varbit, s.tier(site.key));
        publishScenery(p, s);
        showHotspots(p, s);
    }

    /** Wall ladders: grass until the walls stand ("Ladder (Fort Forinthry)": both ladders, 0 grass / 1 ladder). */
    static final int LADDERS = 52529;
    /** Rear gate leaves: 0 rock, 1 closed gates, 2 open ("Gates (Fort Forinthry)"); the rear gate site draws the wall around them. */
    static final int REAR_GATE_LEAVES = 52520;
    /** Woodcutters' Grove: a large boulder until the Grove reaches tier 3, then the elder tree (forms 0-2 boulder, 3 tree). */
    static final int ELDER_TREE = 52992;
    /** The Guardhouse's three trophy stands: 0 planks, 1 empty stand ("Trophy stand"; mounting trophies is the Raptor's reward). */
    static final int[] TROPHY_STANDS = {52823, 52824, 52825};
    /** Wall spikes on the northern perimeter, built in Unwelcome Guests ("Wall spikes": 1 building supplies, 2 spikes). */
    static final int[] WALL_SPIKES = {52846, 52847, 52848, 52849, 52850, 52851};

    /**
     * Fort scenery that has its own varbit but belongs to the buildings (950.1 map multilocs, probe
     * temp/livebots/tools/FortMultilocs.java): the ladders once every New Foundations wall and gate stands, the rear
     * gate's leaves once it is built, the trophy stands in a built Guardhouse, the spikes once a building that needs
     * Unwelcome Guests stands (Guardhouse, eastern border wall or Grove), and the elder tree at Grove tier 3.
     */
    static void publishScenery(Player p, State s) {
        boolean walls = true;
        for (Plan plan : PLANS.values()) if (plan.kind == Kind.WALL && !plan.site.equals("borderwall") && s.tier(plan.site) < 1) walls = false;
        scenery(p, LADDERS, walls ? 1 : 0);
        scenery(p, REAR_GATE_LEAVES, s.tier("reargate") > 0 ? 1 : 0);
        int guardhouse = s.tier("guardhouse");
        for (int v : TROPHY_STANDS) scenery(p, v, guardhouse > 0 ? 1 : 0);
        boolean unwelcomeGuests = guardhouse > 0 || s.tier("borderwall") > 0 || s.tier("grove") > 0;
        for (int v : WALL_SPIKES) scenery(p, v, unwelcomeGuests ? 2 : 0);
        scenery(p, ELDER_TREE, s.tier("grove") >= 3 ? 3 : 0);
    }
    /** Sends a scenery varbit unless it stays at the client's default 0 (an unbuilt fort's login is unchanged). */
    private static void scenery(Player p, int varbit, int value) {
        int now;
        try { now = p.getVarsManager().getBitValue(varbit); } catch (RuntimeException unknown) { now = -1; }
        if (value != 0 || now != 0) varbit(p, varbit, value);
    }
    private static void showHotspots(Player p, State s) {
        Site target = s.active == 0 ? null : SITES.get(s.target);
        for (Site site : SITES.values()) for (int i = 0; i < site.hotspots.length; i++) {
            int v = 0;
            if (site == target) v = target.hotspots.length > 1 && i == s.optimal ? 2 : 1;
            varbit(p, hotspotVarbit(site.hotspots[i]), v);
        }
    }

    // ------------------------------------------------------------------ blueprints

    /** Refusal line for starting {@code plan}, or null. */
    public static String refusal(Player p, Plan plan) {
        State s = state(p);
        if (s.active != 0) return "You are already working on a blueprint. Scrap it at the blueprints table to start another.";
        // "Boosts can be used to meet Construction level requirements ... invisible boosts do not work."
        if (p.getSkills().getLevel(Skills.CONSTRUCTION) < plan.level)
            return "You need a Construction level of " + plan.level + " to start this blueprint.";
        for (String r : plan.requires) {
            String why = requirement(p, s, r);
            if (why != null) return why;
        }
        if (plan.kind == Kind.BUILDING && plan.tier > 1 && s.tier(plan.site) < plan.tier - 1)
            return "You must build " + plan(plan.site, plan.tier - 1).name + " first.";
        if ((plan.kind == Kind.WALL || plan.kind == Kind.MISC) && s.tier(plan.site) > 0) return "You have already built the " + plan.name + ".";
        for (int[] m : plan.materials) if (held(p, m) < m[2])
            return "You need " + m[2] + " x " + ItemDefinitions.getItemDefinitions(m[0]).getName() + " to start this blueprint.";
        return null;
    }
    private static String requirement(Player p, State s, String r) {
        if (r.startsWith("quest:")) return questGate(p, r.substring(6));
        if (r.equals("tier3")) { for (Site site : SITES.values()) if (site.building() && s.tier(site.key) >= 3) return null;
            return "You must have built at least one tier 3 building first."; }
        int at = r.indexOf(">=");
        if (at > 0) { String key = r.substring(0, at); int need = Integer.parseInt(r.substring(at + 2));
            if (s.tier(key) < need) { Plan first = plan(key, need); return "You must build " + (first == null ? SITES.get(key).name : first.name) + " first."; } return null; }
        throw new IllegalStateException("Unknown fort requirement " + r);
    }
    /**
     * Quest gates (standing rule): New Foundations, Murder on the Border, Unwelcome Guests, Dead and Buried and Ancient
     * Awakening are not native quests yet, so the gate is coded here and open. Switch on by returning a refusal once the
     * quest exists (the wiki's gates: New Foundations nearly complete for everything but Workshop tier 1; Murder on the
     * Border started for the Kitchen; Unwelcome Guests for the Guardhouse, eastern border wall and Grove; Dead and Buried
     * for the Ranger's Workroom; Ancient Awakening complete for the Botanist's Workbench).
     */
    static String questGate(Player p, String quest) { return null; }

    static int held(Player p, int[] m) { return p.getInventory().items.getNumberOf(m[0]) + p.getInventory().items.getNumberOf(m[1]); }

    /** Starts a blueprint: takes the materials (unnoted first, then noted), no experience, and shows the hotspots. */
    public static boolean start(Player p, Plan plan) { return start(p, plan, () -> true); }
    private static final Object STARTING = new Object();
    static boolean start(Player p, Plan plan, java.util.function.BooleanSupplier current) {
        if (plan == null || PLANS.get(plan.item) != plan || !current.getAsBoolean()
                || p.getTemporaryAttributtes().containsKey(STARTING)) return false;
        p.getTemporaryAttributtes().put(STARTING, Boolean.TRUE);
        try { return startPrepared(p, plan, current); }
        finally { p.getTemporaryAttributtes().remove(STARTING); }
    }
    private static boolean startPrepared(Player p, Plan plan, java.util.function.BooleanSupplier current) {
        String why = refusal(p, plan);
        if (why != null) { p.sendMessage(why); return false; }
        State s = state(p);
        String target = plan.site;
        if (plan.kind == Kind.ETERNAL) { // "If several buildings have been upgraded to tier 3, one of them will be picked at random."
            List<String> t3 = new ArrayList<>();
            for (Site site : SITES.values()) if (site.building() && s.tier(site.key) >= 3) t3.add(site.key);
            target = t3.get(ThreadLocalRandom.current().nextInt(t3.size()));
        }
        List<Item> take = new ArrayList<>();
        for (int[] m : plan.materials) {
            int loose = Math.min(m[2], p.getInventory().items.getNumberOf(m[0]));
            if (loose > 0) take.add(new Item(m[0], loose));
            if (m[2] - loose > 0) take.add(new Item(m[1], m[2] - loose));
        }
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers == null) return false;
        Native950FeatureState before = Native950FeatureState.stored(p), after;
        if (!validSaved(before.get(TAG))) return false;
        byte[] previous = s.encode();
        State next;
        try { next = State.decode(previous); } catch (IOException invalid) { return false; }
        next.active = plan.item; next.progress = 0; next.perfect = 100; next.target = target;
        Site site = SITES.get(target);
        next.optimal = site.hotspots.length > 1 ? ThreadLocalRandom.current().nextInt(site.hotspots.length) : -1;
        try { after = before.with(TAG, next.encode()); }
        catch (IllegalArgumentException full) { p.sendMessage("Your saved project data has no room for this blueprint."); return false; }
        List<Integer> slots = new ArrayList<>(), ids = new ArrayList<>(), amounts = new ArrayList<>();
        for (Item material : take) {
            int left = material.getAmount();
            for (int slot = 0; slot < 28 && left > 0; slot++) {
                Item held = p.getInventory().getItem(slot);
                if (held == null || held.getId() != material.getId() || !Native950ItemState.capture(held).isEmpty()) continue;
                int amount = Math.min(left, held.getAmount());
                slots.add(slot); ids.add(held.getId()); amounts.add(amount); left -= amount;
            }
            if (left != 0) return false;
        }
        Native950Containers.EquipmentChange change = containers.prepareItemExchange(
                slots.stream().mapToInt(Integer::intValue).toArray(), ids.stream().mapToInt(Integer::intValue).toArray(),
                amounts.stream().mapToInt(Integer::intValue).toArray(), new Item[0]);
        if (change.result.moved == 0) return false;
        Object controller = p.getControlerManager().getControler();
        io.netty.channel.Channel channel = p.getRealChannel();
        com.rs.game.WorldTile origin = new com.rs.game.WorldTile(p);
        for (Item material : take) if (!p.getControlerManager().canDeleteInventoryItem(material.getId(), material.getAmount())) return false;
        if (!current.getAsBoolean() || Native950Skilling.containers(p) != containers || Native950FeatureState.stored(p) != before
                || state(p) != s || !java.util.Arrays.equals(previous, s.encode()) || refusal(p, plan) != null
                || controller != p.getControlerManager().getControler() || channel != p.getRealChannel() || !origin.matches(p)
                || change.commit().moved == 0) return false;
        s.active = next.active; s.progress = 0; s.perfect = 100; s.target = next.target; s.optimalAge = 0; s.optimal = next.optimal;
        after.commit(p);
        showHotspots(p, s);
        p.sendMessage("You start the " + plan.name + " blueprint. Build at the Construction hotspots to make progress.");
        return true;
    }

    /** "It is possible to scrap any progress to start on a new blueprint. Scrapping a blueprint does not return any resources." */
    public static boolean scrap(Player p) {
        State s = state(p);
        if (s.active == 0) return false;
        Plan plan = PLANS.get(s.active);
        s.active = 0; s.progress = 0; s.perfect = 0; s.target = null; s.optimal = -1;
        p.getActionManager().forceStop();
        save(p, s); showHotspots(p, s);
        p.sendMessage("You scrap the " + plan.name + " blueprint.");
        return true;
    }

    /** Blueprints the table lists now: next and finished building tiers (repeatable), unbuilt walls/misc, eternal. */
    public static List<Plan> listed(Player p) {
        State s = state(p);
        List<Plan> out = new ArrayList<>();
        for (Plan plan : PLANS.values()) {
            switch (plan.kind) {
                case BUILDING: if (plan.tier <= s.tier(plan.site) + 1) out.add(plan); break;
                case WALL: case MISC: if (s.tier(plan.site) == 0) out.add(plan); break; // removed from the table once built (wiki update notes)
                default: out.add(plan);
            }
        }
        return out;
    }

    /** Retail Check plans uses Make-X; the active-project scrap prompt remains an NPC-style confirmation. */
    public static void openTable(Player p) { Native950ConstructionFortUi.openNearby(p); }
    public static void openTable(Player p, WorldObject table) { Native950ConstructionFortUi.open(p, table); }
    static String describe(Plan plan) {
        StringBuilder sb = new StringBuilder();
        for (int[] m : plan.materials) { if (sb.length() > 0) sb.append(", "); sb.append(m[2]).append(" x ").append(ItemDefinitions.getItemDefinitions(m[0]).getName()); }
        return sb.toString();
    }
    // ------------------------------------------------------------------ building

    /** True when this hotspot is shown for this player (their active blueprint's site). */
    public static boolean hotspotShown(Player p, WorldObject o) {
        State s = state(p);
        Site site = hotspotSite(o.getId());
        return s.active != 0 && site != null && site.key.equals(s.target);
    }
    static boolean optimalAt(State s, WorldObject o) {
        Site site = SITES.get(s.target);
        if (site == null || s.optimal < 0 || site.hotspots.length < 2) return false;
        return site.hotspots[s.optimal] == o.getId();
    }
    /** The form the client draws for a hotspot base loc (125060 / 125061) or -1 when hidden. */
    static int shownForm(Player p, WorldObject o) {
        if (!hotspotShown(p, o)) return -1;
        return optimalAt(state(p), o) ? OPTIMAL : HOTSPOT;
    }

    static boolean hasTools(Player p) {
        boolean hammer = p.getInventory().containsItem(HAMMER, 1) || Native950Toolbelt.has(p, HAMMER);
        boolean saw = p.getInventory().containsItem(SAW, 1) || p.getInventory().containsItem(CRYSTAL_SAW, 1)
                || Native950Toolbelt.has(p, SAW) || Native950Toolbelt.has(p, CRYSTAL_SAW);
        return hammer && saw;
    }

    /** "Build" at a hotspot. */
    public static boolean build(Player p, WorldObject o) {
        if (!hotspotShown(p, o)) { p.sendMessage("Nothing interesting happens."); return false; }
        if (!hasTools(p)) { p.sendMessage("You need a hammer and a saw to build here."); return false; }
        p.setNextFaceWorldTile(o);
        return p.getActionManager().setAction(new BuildAction(o));
    }

    /** Workshop bonus to hotspot experience: +5% / +10% / +15% by tier (Template:Workshop tiers). */
    static double workshopBonus(State s) { return 0.05 * s.tier("workshop"); }
    /** Perfect Build: +3% base experience for every 5% of the status (wiki, since 13 July 2026). */
    static double perfectBonus(State s) { return 0.03 * (s.perfect / 5); }
    public static double multiplier(State s) { return 1 + perfectBonus(s) + workshopBonus(s); }

    /** One batch at hotspot {@code o}; returns true while the blueprint is still unfinished. */
    static boolean batch(Player p, WorldObject o) {
        State s = state(p);
        Plan plan = PLANS.get(s.active);
        if (plan == null || !hotspotShown(p, o)) return false;
        boolean optimal = optimalAt(s, o);
        Site site = SITES.get(s.target);
        // A regular hotspot depletes Perfect Build; the optimal one keeps it ("does not restore any lost bonus").
        if (!optimal && site.hotspots.length > 1) s.perfect = Math.max(0, s.perfect - PERFECT_DECAY);
        int gain = Math.min(optimal ? PROGRESS_OPTIMAL : PROGRESS_REGULAR, plan.progress - s.progress);
        double mult = multiplier(s) * Native950ConstructionOutfit.multiplier(p); // outfit/chisel: experience-boosting equipment
        s.progress += gain;
        double xp = 0.8 * plan.xp * gain / plan.progress * mult;
        boolean done = s.progress >= plan.progress;
        if (done) xp += 0.2 * plan.xp * mult; // "The remaining 20% are awarded on the last building tick"
        p.getSkills().addXp(Skills.CONSTRUCTION, xp);
        Native950SkillingPets.experience(p, Skills.CONSTRUCTION, xp);
        if (done) { finish(p, s, plan); return false; }
        save(p, s);
        return true;
    }

    private static void finish(Player p, State s, Plan plan) {
        String target = s.target;
        if (plan.kind != Kind.ETERNAL) {
            int now = Math.max(s.stored(target), plan.tier);
            s.built.put(target, now);
        }
        s.active = 0; s.progress = 0; s.perfect = 0; s.target = null; s.optimal = -1;
        save(p, s);
        Site site = SITES.get(target);
        varbit(p, site.varbit, s.tier(target));
        publishScenery(p, s);
        showHotspots(p, s);
        Native950ConstructionFortAmenities.publish(p); // SKILLS11P2: amenities that follow a second varbit
        p.sendMessage("You finish constructing the " + plan.name + ".");
    }

    /** Player tick: moves the optimal hotspot about every 30 seconds while a multi-hotspot blueprint is active. */
    public static void tick(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (!(o instanceof State)) return;
        State s = (State) o;
        if (s.active == 0) return;
        Site site = SITES.get(s.target);
        if (site == null || site.hotspots.length < 2) return;
        if (++s.optimalAge < optimalTicks) return;
        s.optimalAge = 0;
        int next = ThreadLocalRandom.current().nextInt(site.hotspots.length - 1);
        if (next >= s.optimal) next++;
        s.optimal = next;
        showHotspots(p, s);
    }

    static final class BuildAction extends Action {
        private final WorldObject hotspot;
        BuildAction(WorldObject hotspot) { this.hotspot = hotspot; }
        @Override public boolean start(Player p) { p.setNextAnimation(new Animation(ANIMATION)); setActionDelay(p, BATCH_TICKS); return true; }
        @Override public boolean process(Player p) { return hotspotShown(p, hotspot) && hasTools(p); }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            if (!batch(p, hotspot)) return -1;
            p.setNextAnimation(new Animation(ANIMATION));
            return Native950Skilling.cadence(BATCH_TICKS);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }
}
