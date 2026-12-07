package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Evil Tree (RS3 wiki "Evil Tree", "Evil root", "Evil tree kindling", "Evil tree (normal)" .. "Evil elder tree",
 * "Leprechaun (Evil Tree)", fetched 27 Sep 2026; no participation limit since the Dailyscape Overhaul).
 *
 * <ul>
 *   <li>A strange sapling sprouts every 2 hours at one of the wiki's sprouting locations, as one of the seven tree
 *       types (Woodcutting/Farming/Firemaking requirements per the wiki table).</li>
 *   <li>Stage 1: seedling, two saplings and two young trees; 5 minutes without nurturing. Nurturing speeds it up and gives
 *       the table's Farming XP each time the sapling advances a stage while the player nurtures it.</li>
 *   <li>Stage 2: the grown tree with four evil roots. Chopping a root gives the root XP; when it is severed every player
 *       chopping it gets one evil tree kindling (at most 200 owned). Roots regrow after 2 minutes (1 minute when another
 *       root is also down). While all four roots stand, the tree cannot be reached. Chopping the tree gives the tree XP;
 *       lighting kindling at its base (8 fires per player) gives the "burning tree" XP once per fire; fires keep
 *       damaging the tree. Lightning: at 10 minutes the tree drops to 50%, at 20 minutes to 25%, at 30 minutes it dies.</li>
 *   <li>Stage 3: the fallen tree stays 10 minutes. "Take-rewards" once per participant: noted logs and coins scaled by the
 *       player's reward percentage up to the wiki's maximum-reward table, a tree seed or bird's nest, rare easy clue /
 *       key half; and the log-banking buff (the table's buff duration x reward %, at least 2 minutes). Spare kindling
 *       burns on the fallen tree for the bonfire XP (wiki kindling table, 270.4 cap).</li>
 *   <li>The leprechaun beside the tree explains it, hands out a bronze hatchet and tinderbox, and buys kindling at 25 coins.</li>
 * </ul>
 * APPROXIMATIONS (no published numbers): the tree has 300 damage points; a successful chop deals 1 and each fire 1
 * every 50 ticks; 60 points of a player's own damage is a 100% reward; the chop success chance is
 * 0.25 + hatchet power / 1000 + (level - requirement) / 200 (at most 0.9); a root needs 5 successful chops; tree type
 * is uniform. The bird's-nest/seed pick, rare rolls and the buff's felling/nest bonuses are not modelled beyond the
 * log banking.
 */
public final class Native950DndEvilTree implements Native950BossModule {
    static final String KEY = "dnd:evil-tree";

    /** One evil tree type (wiki "Requirements", "Experience" and "Maximum rewards" tables). */
    static final class Type {
        final String name; final int[] alive; final int fallen, log, maxLogs, maxCoins, buffMinutes, wc, farm, fm;
        final double nurtureXp, burnXp, rootXp, treeXp;
        Type(String name, int[] alive, int fallen, int log, int maxLogs, int maxCoins, int buffMinutes, int wc, int farm, int fm,
             double nurtureXp, double burnXp, double rootXp, double treeXp) {
            this.name = name; this.alive = alive; this.fallen = fallen; this.log = log; this.maxLogs = maxLogs; this.maxCoins = maxCoins;
            this.buffMinutes = buffMinutes; this.wc = wc; this.farm = farm; this.fm = fm;
            this.nurtureXp = nurtureXp; this.burnXp = burnXp; this.rootXp = rootXp; this.treeXp = treeXp;
        }
    }
    static final Type[] TYPES = {
        new Type("Evil tree", new int[]{11434, 11435, 11436}, 14839, 1511, 12, 253, 6, 1, 1, 1, 20, 200, 3, 15.1),
        new Type("Evil oak tree", new int[]{11437, 11438, 11439}, 14840, 1521, 24, 422, 10, 15, 7, 15, 45, 300, 6.4, 32.4),
        new Type("Evil willow tree", new int[]{11440, 11441, 11442}, 14841, 1519, 226, 1127, 14, 30, 15, 30, 66, 450, 9.1, 45.7),
        new Type("Evil maple tree", new int[]{11443, 11444, 11915}, 14842, 1517, 136, 2292, 18, 45, 22, 45, 121.5, 675, 11.1, 55.8),
        new Type("Evil yew tree", new int[]{11916, 11917, 11918}, 14843, 1515, 27, 4639, 22, 60, 30, 60, 172.5, 1012.5, 17.5, 87.5),
        new Type("Evil magic tree", new int[]{11919, 11920, 11921}, 14844, 1513, 17, 9028, 26, 75, 37, 75, 311.5, 1517.5, 25, 125),
        new Type("Evil elder tree", new int[]{11922, 11923, 11924}, 14845, 29556, 16, 17064, 30, 90, 45, 90, 730, 2600.5, 32.5, 162.5),
    };
    static final int[] GROWTH = {11391, 11392, 11393, 11394, 11395};
    static final int ROOT = 11426, KINDLING = 14666, LEPRECHAUN = 418, TINDERBOX = 590, BRONZE_HATCHET = 1351, COINS = 995;
    static final int[] SEEDS = {5312, 5313, 5314, 5315, 5316};
    static final int[] NESTS = {5070, 5071, 5072, 5073, 5074};
    static final int CLUE_EASY = 42006, TOOTH_HALF = 985, LOOP_HALF = 987;
    /** 2 hours between sprouts; 2 minutes after world boot before the first (wiki Adventures / D&Ds). */
    static final int CADENCE = 12000, START_DELAY = 200, STAGE_TICKS = 100, FALLEN_TICKS = 1000, MAX_ALIVE = 3000, HP = 300, FULL_REWARD = 60;
    static final int ROOT_HP = 5, FIRE_INTERVAL = 50, MAX_FIRES = 8, MAX_KINDLING = 200, SWING = 4;

    /** Sprouting locations (wiki "List of locations"), the hint the spirit trees give. */
    static final class Site {
        final String hint; final WorldTile pin;
        Site(String hint, int x, int y) { this.hint = hint; pin = new WorldTile(x, y, 0); }
    }
    static final List<Site> SITES = Collections.unmodifiableList(java.util.Arrays.asList(
        new Site("close to a collection of yew trees", 2757, 3429),
        new Site("close to a dungeon entrance, and within a tropical jungle", 2756, 2699),
        new Site("close to a dungeon entrance, and within a tropical jungle", 2737, 3159),
        new Site("close to a large collection of willow trees", 2708, 3509),
        new Site("close to a large collection of willow trees", 3092, 3232),
        new Site("close to a mine on the outskirts of a city", 2724, 3333),
        new Site("close to a large collection of willow trees", 2398, 3431),
        new Site("close to a mine on the outskirts of a city", 2925, 3375),
        new Site("close to a Runecrafting altar", 3053, 3459),
        new Site("close to a Runecrafting altar", 2833, 3020),
        new Site("close to the home of 'Legends'", 2720, 3413),
        new Site("close to the town you call Yanille", 2606, 3121),
        new Site("close to the town you call Yanille", 2523, 3107),
        new Site("close to the village you call 'Seers'", 2668, 3490),
        new Site("close to the village you humans call 'Draynor'", 3093, 3304),
        new Site("in a location with rare trees and ogres nearby", 2371, 3055),
        new Site("in a location with rare trees and ogres nearby", 2460, 2850),
        new Site("in the lands inhabited by elves", 2207, 3172),
        new Site("in the lands inhabited by elves", 2295, 3129),
        new Site("just outside of the city you call Varrock", 3335, 3475),
        new Site("just outside of the city you call Varrock", 3221, 3514),
        new Site("north as the crow flies from Seers' Village", 2695, 3635),
        new Site("north as the crow flies from the market of Ardougne", 2653, 3412),
        new Site("on the island known as Karamja", 2909, 2895),
        new Site("to the south of a tree gnome settlement", 2450, 3348),
        new Site("close to the village you humans call 'Wendlewick'", 4307, 3264),
        new Site("close to the village you humans call 'Amberfell'", 4439, 3409)));

    enum Stage { GROWING, ALIVE, FALLEN }

    /** Per-player share of one tree. */
    static final class Share { int points, fires; boolean nurturedThisStage, claimed; }

    /** The current evil tree. */
    static final class Tree {
        final Site site; final Type type; final WorldTile corner; Stage stage = Stage.GROWING;
        int growthStage, growth, hp = HP; long grownAt = -1, fallenAt = -1; int lightning;
        WorldObject object; NPC leprechaun;
        final WorldObject[] roots = new WorldObject[4]; final int[] rootHp = new int[4]; final long[] rootBackAt = new long[4];
        final Map<String, Share> shares = new HashMap<>();
        Tree(Site site, Type type, WorldTile corner) { this.site = site; this.type = type; this.corner = corner; }
        WorldTile centre() { return corner.transform(1, 1, 0); }
        Share share(String name) { return shares.computeIfAbsent(name, k -> new Share()); }
        int percent(String name) { Share s = shares.get(name); return s == null ? 0 : Math.min(100, s.points * 100 / FULL_REWARD); }
        WorldTile rootTile(int i) { switch (i) { case 0: return corner.transform(1, 3, 0); case 1: return corner.transform(3, 1, 0); case 2: return corner.transform(1, -1, 0); default: return corner.transform(-1, 1, 0); } }
        boolean anyRootDown() { for (WorldObject r : roots) if (r == null) return true; return false; }
    }

    private long tick;
    long nextSprout = -1;
    Tree tree;
    Native950BossRandom random;

    Native950DndEvilTree() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndEvilTree live() { return Native950BSysDistractions.activity(Native950DndEvilTree.class); }
    long tick() { return tick; }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        for (Type t : TYPES) { for (int id : t.alive) Native950Dnd.requireObject(id, t.name); Native950Dnd.requireObject(t.fallen, "Fallen tree"); }
        Native950Dnd.requireObject(GROWTH[0], "Seedling"); Native950Dnd.requireObject(GROWTH[1], "Sapling"); Native950Dnd.requireObject(GROWTH[2], "Sapling");
        Native950Dnd.requireObject(GROWTH[3], "Young tree"); Native950Dnd.requireObject(GROWTH[4], "Young tree");
        Native950Dnd.requireObject(ROOT, "Evil root");
        Native950Dnd.requireItem(KINDLING, "Evil tree kindling"); Native950Dnd.requireNpc(LEPRECHAUN, "Leprechaun");
        Native950Dnd.requireItem(29556, "Elder logs"); Native950Dnd.requireItem(CLUE_EASY, "Sealed clue scroll (easy)");
    }

    public int[] objectIds() {
        List<Integer> ids = new ArrayList<>();
        for (Type t : TYPES) { for (int id : t.alive) ids.add(id); ids.add(t.fallen); }
        for (int id : GROWTH) ids.add(id);
        ids.add(ROOT);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public int[] npcIds() { return new int[]{LEPRECHAUN}; }

    // ------------------------------------------------------------------ world

    public void worldTick() {
        tick++;
        // First schedule after world boot: sprout in 2 minutes, then every 2 hours.
        if (nextSprout < 0) nextSprout = tick + START_DELAY;
        if (tick >= nextSprout) { sprout(); nextSprout = tick + (tree == null ? 100 : CADENCE); }
        Tree t = tree;
        if (t == null) return;
        switch (t.stage) {
            case GROWING:
                if (++t.growth >= STAGE_TICKS) advance(t);
                break;
            case ALIVE:
                alive(t);
                break;
            case FALLEN:
                if (tick - t.fallenAt >= FALLEN_TICKS) clear();
                break;
        }
    }

    Tree sprout() {
        clear();
        List<Site> shuffled = new ArrayList<>(SITES);
        Native950BossRandom r = random();
        for (int attempt = 0; attempt < 8 && !shuffled.isEmpty(); attempt++) {
            Site s = shuffled.remove(r.between(0, shuffled.size() - 1));
            Tree t = plant(s, TYPES[r.between(0, TYPES.length - 1)]);
            if (t != null) return t;
        }
        return null;
    }

    /** Plants a sapling of {@code type} at {@code site} (scheduler and test seam). */
    Tree plant(Site site, Type type) {
        clear();
        WorldTile corner = placement(site.pin);
        if (corner == null) return null;
        Tree t = new Tree(site, type, corner);
        tree = t;
        show(t, GROWTH[0], true);
        WorldTile lep = freeNear(corner.transform(4, 0, 0), 3);
        if (lep != null) t.leprechaun = Native950Dnd.spawnNpc(LEPRECHAUN, lep, 0);
        announce(t);
        return t;
    }

    /** World chat news line and Discord webhook when a strange sapling sprouts. */
    private void announce(Tree t) {
        if (t == null || t.site == null || t.centre() == null) return;
        String hint = t.site.hint;
        int x = t.centre().getX(), y = t.centre().getY();
        World.sendWorldMessage("<img=6><col=00FF00>News (" + Native950Discord.worldLabel()
                + "): A strange sapling (" + t.type.name + ") has sprouted " + hint
                + " at (" + x + ", " + y + ").</col>", false);
        Native950Discord.evilTree(t.type.name, hint, x, y);
    }

    /** A 5x5 free area (the 3x3 tree and its ring of root tiles) whose south-west tree corner is near the pin. */
    static WorldTile placement(WorldTile pin) {
        try { World.getRegion(pin.getRegionId(), true); } catch (RuntimeException unavailable) { return null; }
        for (int r = 0; r <= 4; r++)
            for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                int x = pin.getX() + dx - 1, y = pin.getY() + dy - 1;
                if (World.isFloorFree(0, x - 1, y - 1, 5) && World.getObjectWithType(new WorldTile(x + 1, y + 1, 0), 10) == null) return new WorldTile(x, y, 0);
            }
        return null;
    }

    static WorldTile freeNear(WorldTile t, int radius) {
        for (int r = 0; r <= radius; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++)
            if (Math.max(Math.abs(dx), Math.abs(dy)) == r && World.isFloorFree(t.getPlane(), t.getX() + dx, t.getY() + dy)) return t.transform(dx, dy, 0);
        return null;
    }

    private void show(Tree t, int id, boolean small) {
        if (t.object != null) World.removeObject(t.object);
        WorldTile at = small ? t.centre() : t.corner;
        if (!small) // players standing where the 3x3 tree appears step out of its way
            for (Player p : Native950Dnd.playersNear(t.centre(), 1)) {
                WorldTile out = null;
                for (int dx = -1; dx <= 3 && out == null; dx++) for (int dy = -1; dy <= 3 && out == null; dy++)
                    if ((dx == -1 || dx == 3 || dy == -1 || dy == 3) && World.isFloorFree(0, t.corner.getX() + dx, t.corner.getY() + dy)) out = t.corner.transform(dx, dy, 0);
                if (out != null) { p.resetWalkSteps(); p.setNextWorldTile(out); }
            }
        t.object = new WorldObject(id, 10, 0, at.getX(), at.getY(), at.getPlane());
        World.spawnObject(t.object);
    }

    private void advance(Tree t) {
        t.growth = 0;
        for (Map.Entry<String, Share> e : t.shares.entrySet()) {
            if (!e.getValue().nurturedThisStage) continue;
            e.getValue().nurturedThisStage = false;
            Player p = online(e.getKey());
            if (p != null) Native950Dnd.xp(p, Skills.FARMING, t.type.nurtureXp);
        }
        t.growthStage++;
        if (t.growthStage < GROWTH.length) { show(t, GROWTH[t.growthStage], t.growthStage < 3); return; }
        // Fully grown: the evil tree and its four roots.
        t.stage = Stage.ALIVE; t.grownAt = tick;
        show(t, t.type.alive[0], false);
        for (int i = 0; i < 4; i++) growRoot(t, i);
        for (Player p : Native950Dnd.playersNear(t.centre(), 12)) if (p.getActionManager().getAction() instanceof Work) p.getActionManager().forceStop();
    }

    static Player online(String name) {
        for (Player p : World.getPlayers()) if (p != null && name.equals(p.getUsername())) return p;
        return null;
    }

    private void growRoot(Tree t, int i) {
        WorldTile at = t.rootTile(i);
        t.roots[i] = new WorldObject(ROOT, 10, 0, at.getX(), at.getY(), at.getPlane());
        t.rootHp[i] = ROOT_HP;
        t.rootBackAt[i] = -1;
        World.spawnObject(t.roots[i]);
        for (Player p : Native950Dnd.playersNear(at, 1)) {
            if (p.getActionManager().getAction() instanceof Work) p.getActionManager().forceStop();
            p.sendMessage("You are hit by an emerging root.");
        }
    }

    private void alive(Tree t) {
        long age = tick - t.grownAt;
        for (int i = 0; i < 4; i++) if (t.roots[i] == null && t.rootBackAt[i] >= 0 && tick >= t.rootBackAt[i]) growRoot(t, i);
        if (age % FIRE_INTERVAL == 0) {
            for (Share s : t.shares.values()) if (s.fires > 0) { s.points += s.fires; t.hp -= s.fires; }
        }
        if (t.lightning == 0 && age >= 1000) { t.lightning = 1; if (t.hp > HP / 2) { t.hp = HP / 2; strike(t); } }
        if (t.lightning == 1 && age >= 2000) { t.lightning = 2; if (t.hp > HP / 4) { t.hp = HP / 4; strike(t); } }
        if (age >= MAX_ALIVE) { t.hp = 0; strike(t); }
        if (t.hp <= 0) { fall(t); return; }
        int form = t.hp > HP * 2 / 3 ? 0 : t.hp > HP / 3 ? 1 : 2;
        if (t.object != null && t.object.getId() != t.type.alive[form]) show(t, t.type.alive[form], false);
    }

    private void strike(Tree t) {
        for (Player p : Native950Dnd.playersNear(t.centre(), 12)) {
            p.sendMessage("The evil tree is struck by lightning!");
            if (p.getActionManager().getAction() instanceof Work) p.getActionManager().forceStop();
        }
    }

    private void fall(Tree t) {
        t.stage = Stage.FALLEN; t.fallenAt = tick; t.hp = 0;
        for (int i = 0; i < 4; i++) { if (t.roots[i] != null) World.removeObject(t.roots[i]); t.roots[i] = null; }
        show(t, t.type.fallen, false);
        for (Player p : Native950Dnd.playersNear(t.centre(), 12)) {
            if (p.getActionManager().getAction() instanceof Work) p.getActionManager().forceStop();
            p.sendMessage("The evil tree has been felled!");
        }
    }

    void clear() {
        rootChoppers.clear();
        Tree t = tree;
        if (t == null) return;
        if (t.object != null) World.removeObject(t.object);
        for (int i = 0; i < 4; i++) if (t.roots[i] != null) World.removeObject(t.roots[i]);
        Native950Dnd.despawnNpc(t.leprechaun);
        tree = null;
    }

    public void worldCleared() { clear(); tick = 0; nextSprout = -1; }

    public void onLogout(Player p) {
        Tree t = tree;
        if (t != null) { Share s = t.shares.get(p.getUsername()); if (s != null) s.fires = 0; } // fires go out on logout; the reward % stays
        Native950Dnd.put(p, "eviltree.buffMs", buffRemaining(p));
    }
    public void onLogin(Player p) {
        long left = Native950Dnd.get(p, "eviltree.buffMs");
        if (left > 0) p.getTemporaryAttributtes().put(BUFF, com.rs.utils.Utils.currentTimeMillis() + left);
    }

    // ------------------------------------------------------------------ objects

    int[] kind(WorldObject o) {
        if (o == null) return null;
        int id = o.getId();
        for (int i = 0; i < GROWTH.length; i++) if (GROWTH[i] == id) return new int[]{0, i};
        if (id == ROOT) return new int[]{1, 0};
        for (Type t : TYPES) { for (int a : t.alive) if (a == id) return new int[]{2, 0}; if (t.fallen == id) return new int[]{3, 0}; }
        return null;
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        int[] k = kind(o);
        if (k == null || tree == null) return false;
        String label = Native950Dnd.objectOption(o, option);
        return label != null && ("Nurture".equalsIgnoreCase(label) || "Inspect".equalsIgnoreCase(label) || "Chop".equalsIgnoreCase(label)
                || "Light fire".equalsIgnoreCase(label) || "Take-rewards".equalsIgnoreCase(label) || "Burn-Kindling".equalsIgnoreCase(label));
    }

    public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        int[] k = kind(o);
        return k != null && itemId == KINDLING && (k[0] == 2 || k[0] == 3);
    }

    public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        int[] k = kind(o);
        if (k == null) return;
        if (k[0] == 2) light(p, tree); else burn(p, tree);
    }

    public void useObject(Player p, WorldObject o, int option) {
        Tree t = tree;
        String label = Native950Dnd.objectOption(o, option);
        if (t == null || label == null) return;
        int[] k = kind(o);
        if ("Inspect".equalsIgnoreCase(label)) { p.sendMessage(inspect(p, t)); return; }
        switch (k[0]) {
            case 0: start(p, new Work(this, t, Work.NURTURE, -1)); break;
            case 1: {
                int root = -1; for (int i = 0; i < 4; i++) if (t.roots[i] != null && t.roots[i].matches(o)) root = i;
                if (root >= 0) start(p, new Work(this, t, Work.ROOT, root));
                break;
            }
            case 2:
                if ("Light fire".equalsIgnoreCase(label)) light(p, t); else start(p, new Work(this, t, Work.CHOP, -1));
                break;
            case 3:
                if ("Take-rewards".equalsIgnoreCase(label)) claim(p, t); else burn(p, t);
                break;
        }
    }

    String inspect(Player p, Tree t) {
        if (t.stage == Stage.GROWING) return "This is a strange sapling. It will grow into " + article(t.type.name) + " before long.";
        if (t.stage == Stage.FALLEN) return "The tree is dead. Your share of the reward is " + t.percent(p.getUsername()) + "%.";
        return "The " + t.type.name.toLowerCase() + " has " + (t.hp * 100 / HP) + "% of its health left. Your share of the reward is " + t.percent(p.getUsername()) + "%.";
    }
    static String article(String name) { return (name.startsWith("Evil o") || name.startsWith("Evil e") ? "an " : "an ") + name.toLowerCase(); }

    private void start(Player p, Work w) {
        String why = w.refusal(p);
        if (why != null) { p.sendMessage(why); return; }
        p.getActionManager().setAction(w);
    }

    static boolean hasTinderbox(Player p) { return p.getInventory().containsItem(TINDERBOX, 1) || Native950Toolbelt.has(p, TINDERBOX); }

    void light(Player p, Tree t) {
        if (t == null || t.stage != Stage.ALIVE) return;
        if (p.getSkills().getLevel(Skills.FIREMAKING) < t.type.fm) { p.sendMessage("You need a Firemaking level of " + t.type.fm + " to set this tree alight."); return; }
        if (!t.anyRootDown()) { p.sendMessage("The roots block your way to the tree."); return; }
        if (!hasTinderbox(p)) { p.sendMessage("You need a tinderbox to light the kindling."); return; }
        Share s = t.share(p.getUsername());
        if (s.fires >= MAX_FIRES) { p.sendMessage("You have already lit every fire you can around the base of this tree."); return; }
        if (!Native950Dnd.take(p, KINDLING, 1)) { p.sendMessage("You need some evil tree kindling to set the tree alight."); return; }
        s.fires++;
        p.setNextAnimation(new Animation(733));
        Native950Dnd.xp(p, Skills.FIREMAKING, t.type.burnXp);
        p.sendMessage("You set part of the evil tree alight.");
    }

    /** Bonfire XP per kindling by Firemaking level (wiki "Evil tree kindling": 234.7 at 62, +~2.96 a level, 270.4 cap). */
    static double bonfireXp(int level) { return Math.max(1, Math.min(270.4, Math.round((234.7 + (level - 62) * 2.9636) * 10) / 10.0)); }

    void burn(Player p, Tree t) {
        if (t == null || t.stage != Stage.FALLEN) return;
        if (Native950Dnd.carried(p, KINDLING) < 1) { p.sendMessage("You don't have any kindling to burn."); return; }
        start(p, new Work(this, t, Work.BURN, -1));
    }

    void claim(Player p, Tree t) {
        if(t==null||t!=tree||t.stage!=Stage.FALLEN)return;
        Share s = t.shares.get(p.getUsername());
        if (s == null || s.points <= 0) { p.sendMessage("You didn't help to defeat the evil tree, so there are no rewards for you."); return; }
        if (s.claimed) { p.sendMessage("You have already claimed your reward from this tree."); return; }
        s.claimed = true;
        reward(p, t.type, t.percent(p.getUsername()), random());
        Native950AchievementEvents.mark(p,2933,0);
    }

    /** The fallen-tree reward for {@code percent}% (wiki "Items" and "Maximum rewards"). */
    static void reward(Player p, Type type, int percent, Native950BossRandom r) {
        int pct = Math.max(1, Math.min(100, percent));
        int logs = Math.max(1, (int) Math.round(type.maxLogs * pct / 100.0));
        int coins = Math.max(1, (int) Math.round(type.maxCoins * pct / 100.0));
        ItemDefinitions log = Native950CacheItems.definition(type.log);
        int noted = log != null && log.certId > 0 ? log.certId : type.log;
        Native950Dnd.give(p, noted, logs);
        Native950Dnd.give(p, COINS, coins);
        if (r.chance(0.5D)) Native950Dnd.give(p, NESTS[r.between(0, NESTS.length - 1)], 1);
        else {
            int tier = 0; for (int i = 0; i < TYPES.length; i++) if (TYPES[i] == type) tier = i;
            Native950Dnd.give(p, SEEDS[r.between(0, Math.min(SEEDS.length - 1, Math.max(0, tier - 1)))], 1);
        }
        if (r.between(1, 20) == 1) Native950Dnd.give(p, CLUE_EASY, 1);
        if (r.between(1, 50) == 1) Native950Dnd.give(p, r.chance(0.5D) ? TOOTH_HALF : LOOP_HALF, 1);
        long buff = Math.max(2 * 60_000L, Math.round(type.buffMinutes * 60_000L * pct / 100.0));
        p.getTemporaryAttributtes().put(BUFF, com.rs.utils.Utils.currentTimeMillis() + Math.max(buff, buffRemaining(p)));
        Native950Dnd.add(p, "eviltree.felled", 1);
        p.sendMessage("You claim your reward (" + pct + "%): " + logs + " noted " + Native950Dnd.itemName(type.log).toLowerCase() + " and " + coins + " coins. Your logs will be sent to your bank for the next " + (buff / 60_000L) + " minutes.");
    }

    // ------------------------------------------------------------------ the log-banking buff

    private static final Object BUFF = new Object();
    static long buffRemaining(Player p) {
        Object until = p.getTemporaryAttributtes().get(BUFF);
        return until instanceof Long ? Math.max(0, (Long) until - com.rs.utils.Utils.currentTimeMillis()) : 0;
    }
    public static boolean hasBuff(Player p) { return p != null && p.isNative950() && buffRemaining(p) > 0; }

    /** Woodcutting hook: while the Evil Tree buff lasts a chopped log is escorted to the bank. False when not banked. */
    public static boolean bankLog(Player p, int logId) {
        if (!hasBuff(p) || logId <= 0) return false;
        com.rs.game.player.Bank bank = p.getBank();
        ItemDefinitions d = Native950CacheItems.definition(logId);
        if (bank == null || d == null || !Native950Banking.bankable(d)) return false;
        if (bank.getItem(logId) == null && !bank.hasBankSpace()) { p.sendMessage("Your bank is too full to hold any more logs."); return false; }
        bank.addItem(new com.rs.game.item.Item(logId, 1), false);
        p.sendMessage("Your log is magically escorted to your bank.", true);
        return true;
    }

    // ------------------------------------------------------------------ actions

    /** Nurture, chop a root, chop the tree or burn kindling on the fallen tree: one attempt every 4 ticks. */
    static final class Work extends Action {
        static final int NURTURE = 0, ROOT = 1, CHOP = 2, BURN = 3;
        final Native950DndEvilTree module; final Tree tree; final int kind, root;
        Work(Native950DndEvilTree module, Tree tree, int kind, int root) { this.module = module; this.tree = tree; this.kind = kind; this.root = root; }
        WorldObject target() { return kind == ROOT ? tree.roots[root] : tree.object; }
        String refusal(Player p) {
            Type t = tree.type;
            if (module.tree != tree) return "The evil tree has gone.";
            switch (kind) {
                case NURTURE:
                    if (tree.stage != Stage.GROWING) return "It has already grown.";
                    return p.getSkills().getLevel(Skills.FARMING) < t.farm ? "You need a Farming level of " + t.farm + " to nurture this sapling." : null;
                case ROOT: case CHOP:
                    if (tree.stage != Stage.ALIVE) return "There is nothing to chop.";
                    if (kind == ROOT && tree.roots[root] == null) return "That root has already been chopped down.";
                    if (kind == CHOP && !tree.anyRootDown()) return "The roots block your way to the tree.";
                    if (p.getSkills().getLevel(Skills.WOODCUTTING) < t.wc) return "You need a Woodcutting level of " + t.wc + " to chop this.";
                    return Native950Woodcutting.bestHatchet(p) == null ? "You need a hatchet to chop this." : null;
                default:
                    if (tree.stage != Stage.FALLEN) return "There is no bonfire to burn kindling on.";
                    return Native950Dnd.carried(p, KINDLING) < 1 ? "You don't have any kindling to burn." : null;
            }
        }
        private boolean check(Player p) { WorldObject o = target(); return o != null && refusal(p) == null && !p.isDead() && !p.hasFinished() && Native950Mining.inReach(p, o); }
        private int anim(Player p) {
            if (kind == NURTURE) return 2291;
            if (kind == BURN) return 733;
            return Native950Woodcutting.animation(Native950Woodcutting.bestHatchet(p));
        }
        @Override public boolean start(Player p) {
            if (!check(p)) { String why = refusal(p); if (why != null) p.sendMessage(why); return false; }
            int a = anim(p); if (a >= 0) p.setNextAnimation(new Animation(a));
            p.setNextFaceWorldTile(target());
            setActionDelay(p, SWING - 1);
            return true;
        }
        @Override public boolean process(Player p) { return check(p); }
        @Override public int processWithDelay(Player p) {
            if (!check(p)) return -1;
            int a = anim(p); if (a >= 0) p.setNextAnimation(new Animation(a));
            if (!module.attempt(p, this)) return -1;
            return SWING - 1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 2); }
    }

    static double chopChance(Player p, Type t) {
        Native950WoodcuttingTables.Hatchet h = Native950Woodcutting.bestHatchet(p);
        int power = h == null ? 0 : h.power(p.getSkills().getLevelForXp(Skills.WOODCUTTING));
        return Math.min(0.9, 0.25 + power / 1000.0 + (p.getSkills().getLevel(Skills.WOODCUTTING) - t.wc) / 200.0);
    }

    /** One attempt; false stops the action. */
    boolean attempt(Player p, Work w) {
        Tree t = w.tree; Share s = t.share(p.getUsername());
        switch (w.kind) {
            case Work.NURTURE:
                s.nurturedThisStage = true;
                t.growth += SWING; // a nurturer doubles the growth rate
                if (t.growth >= STAGE_TICKS) advance(t);
                return t.stage == Stage.GROWING;
            case Work.ROOT:
                if (!random().chance(chopChance(p, t.type))) return true;
                Native950Dnd.xp(p, Skills.WOODCUTTING, t.type.rootXp);
                currentRootChoppers(t, w.root).add(p.getUsername());
                if (--t.rootHp[w.root] > 0) return true;
                sever(t, w.root);
                return false;
            case Work.CHOP:
                if (!random().chance(chopChance(p, t.type))) return true;
                Native950Dnd.xp(p, Skills.WOODCUTTING, t.type.treeXp);
                s.points++; t.hp--;
                if (t.hp <= 0) fall(t);
                return t.stage == Stage.ALIVE;
            default:
                if (!Native950Dnd.take(p, KINDLING, 1)) return false;
                Native950Dnd.xp(p, Skills.FIREMAKING, bonfireXp(p.getSkills().getLevel(Skills.FIREMAKING)));
                return Native950Dnd.carried(p, KINDLING) > 0;
        }
    }

    private final Map<Integer, Set<String>> rootChoppers = new HashMap<>();
    private Set<String> currentRootChoppers(Tree t, int root) { return rootChoppers.computeIfAbsent(System.identityHashCode(t) * 4 + root, k -> new HashSet<>()); }

    private void sever(Tree t, int root) {
        World.removeObject(t.roots[root]);
        t.roots[root] = null;
        int down = 0; for (WorldObject r : t.roots) if (r == null) down++;
        t.rootBackAt[root] = tick + (down > 1 ? 100 : 200);
        Set<String> choppers = currentRootChoppers(t, root);
        for (String name : choppers) {
            Player p = online(name);
            if (p == null || !p.withinDistance(t.rootTile(root), 2)) continue;
            long owned = Native950Dnd.carried(p, KINDLING) + (p.getBank().getItem(KINDLING) == null ? 0 : p.getBank().getItem(KINDLING).getAmount());
            if (owned >= MAX_KINDLING) { p.sendMessage("You have reached your limit of 200 kindling, burn them on the evil tree to receive more."); continue; }
            if (Native950Skilling.giveItem(p, KINDLING, 1)) p.sendMessage("You get some evil tree kindling.");
            if (p.getActionManager().getAction() instanceof Work && ((Work) p.getActionManager().getAction()).kind == Work.ROOT
                    && ((Work) p.getActionManager().getAction()).root == root) p.getActionManager().forceStop();
        }
        choppers.clear();
    }

    // ------------------------------------------------------------------ the leprechaun

    public boolean handlesNpc(Player p, NPC n, int option) {
        Tree t = tree;
        return n != null && n.getId() == LEPRECHAUN && t != null && t.leprechaun == n && Native950Dnd.isOption(n, option, "Talk to");
    }

    public void interactNpc(Player p, NPC n, int option) {
        Tree t = tree;
        if (t == null) return;
        Native950Dnd.talk(p, n, steps(say(LEPRECHAUN, "Aye, 'tis an evil " + t.type.name.toLowerCase().replace("evil ", "") + " sprouted here. Help me be rid of it and there's treasure in it for ye!"),
                menu("Select an option", labels("How do I kill it?", "I need a hatchet and a tinderbox.", "I'd like to sell my kindling.", "Goodbye."),
                        steps(say(LEPRECHAUN, "Nurture the sapling while it grows. Once it's grown, chop the roots for kindling, then chop the tree and set its base alight."),
                              say(LEPRECHAUN, "When it falls, take your share of the rewards from it. The more ye did, the more ye get!")),
                        steps(perform(() -> tools(p))),
                        steps(perform(() -> sellKindling(p))),
                        steps(me("Goodbye.")))));
    }

    static void tools(Player p) {
        if (Native950Woodcutting.bestHatchet(p) == null) Native950Dnd.give(p, BRONZE_HATCHET, 1);
        if (!hasTinderbox(p)) Native950Dnd.give(p, TINDERBOX, 1);
        p.sendMessage("The leprechaun makes sure you have a hatchet and a tinderbox.");
    }

    static int sellKindling(Player p) {
        int n = Native950Dnd.carried(p, KINDLING);
        if (n <= 0) { p.sendMessage("You don't have any kindling to sell."); return 0; }
        Native950Dnd.take(p, KINDLING, n);
        Native950Dnd.give(p, COINS, n * 25);
        p.sendMessage("The leprechaun buys your " + n + " kindling for " + (n * 25) + " coins.");
        return n;
    }

    // ------------------------------------------------------------------ hints

    /** Spirit tree / tracker hint: where and how the current tree is, or when the next one sprouts. */
    String hint() {
        Tree t = tree;
        if (t == null) return "Evil Tree: the next evil tree sprouts in about " + Native950Dnd.duration(Math.max(0, nextSprout - tick) * 600L) + ".";
        String what = t.stage == Stage.GROWING ? "a strange sapling is growing" : t.stage == Stage.ALIVE ? "an " + t.type.name.toLowerCase() + " is alive" : "a fallen evil tree awaits";
        return "Evil Tree: " + what + "; it can be found " + t.site.hint + ".";
    }

    /** The spirit trees' evil-tree hint (sent as a message when a spirit tree is talked to). */
    static String spiritTreeHint() { Native950DndEvilTree t = live(); return t == null ? null : "The spirit tree whispers: " + t.hint(); }

    public String describe(Player p) {
        Tree t = tree;
        return t == null ? "Evil Tree: none" : "Evil Tree: " + t.type.name + " " + t.stage + " at " + t.corner.getX() + "," + t.corner.getY() + " hp " + t.hp;
    }
}
