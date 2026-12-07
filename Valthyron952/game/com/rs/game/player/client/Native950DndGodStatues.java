package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * God Statues (RS3 wiki "God Statues", "Copernicus Glyph", "Fanatic (God Statues)", fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>Monthly (1st, 00:00 UTC): at each of the five sites (Taverley, Falador, Canifis, Gu'Tanoth, Prifddinas) the
 *       player may build one statue of Juna, Zilyana, K'ril Tsutsaroth, Graardor or Queen Glarial.</li>
 *   <li>The site is the cache multiloc driven by its own varbit (varp 3500: Taverley 17687, Falador 60099, Canifis 17689,
 *       Gu'Tanoth 17690, Prifddinas 24942): 0 = the rough stone block, 1 = work in progress, 2 + 5 x god + quality =
 *       the finished statue (quality by Construction level: basic 1, sturdy 32, fine 52, expert 72, masterpiece 90).</li>
 *   <li>Each statue gives Construction XP equal to a large XP lamp. Praying at the site's proper statue gives Prayer XP
 *       equal to a medium lamp (level capped at 99); a wrong statue calls up a fanatic of the site's god (difficulty by
 *       Slayer level 1/25/50/75) whose death gives Slayer XP equal to a medium lamp. Rewards are not affected by bonus
 *       XP (addNative950RewardXp).</li>
 *   <li>A statue built at the same site in four different months earns that site's sculpting chisel.</li>
 * </ul>
 * APPROXIMATION: the scaffolding puzzle interface (five pillars checked by Copernicus) is not bound; erecting the
 * scaffold is ten building actions at the block while the site's scaffold varbit shows the scaffolding. The 60-achievement /
 * tutorial / Let Them Eat Pie entry requirement is not checked.
 */
public final class Native950DndGodStatues implements Native950BossModule {
    static final String KEY = "dnd:god-statues", DND = "statues";
    static final int COPERNICUS = 16678, BUILD_SWINGS = 10;
    static final String[] GODS = {"Juna", "Zilyana", "K'ril Tsutsaroth", "Graardor", "Queen Glarial"};
    static final String[] GOD_OF = {"Guthix", "Saradomin", "Zamorak", "Bandos", "Seren"};
    static final int[] QUALITY_LEVELS = {1, 32, 52, 72, 90};
    static final String[] QUALITY = {"basic", "sturdy", "fine", "expert", "masterpiece"};

    static final class Site {
        final String name; final int multiloc, varbit, scaffoldVarbit, god, chisel; final WorldTile tile; final int[] fanatics;
        Site(String name, int multiloc, int x, int y, int plane, int varbit, int scaffoldVarbit, int god, int chisel, int... fanatics) {
            this.name = name; this.multiloc = multiloc; tile = new WorldTile(x, y, plane); this.varbit = varbit; this.scaffoldVarbit = scaffoldVarbit;
            this.god = god; this.chisel = chisel; this.fanatics = fanatics;
        }
    }
    static final Site[] SITES = {
        new Site("Taverley", 81948, 2929, 3456, 0, 17687, 17705, 0, 26575, 16681, 16685, 16689, 16693),
        new Site("Falador", 134462, 3029, 3415, 0, 60099, 60101, 1, 26574, 16682, 16686, 16690, 16694),
        new Site("Canifis", 81950, 3524, 3506, 0, 17689, 17706, 2, 26573, 16683, 16687, 16691, 16695),
        new Site("Gu'Tanoth", 81951, 2538, 3063, 0, 17690, 17707, 3, 26576, 16684, 16688, 16692, 16696),
        new Site("Prifddinas", 93234, 2108, 3360, 1, 24942, 24945, 4, 32271, 20096, 20097, 20098, 20099),
    };

    /** Fanatics called up this session: NPC -> {site index, owner hash}. */
    final java.util.Map<NPC, String> fanatics = new java.util.IdentityHashMap<>();

    Native950DndGodStatues() { }
    static Native950DndGodStatues live() { return Native950BSysDistractions.activity(Native950DndGodStatues.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(COPERNICUS, "Copernicus Glyph");
        Native950Dnd.requireObject(81953, "Rough stone block"); Native950Dnd.requireObject(81960, "Statue of Juna"); Native950Dnd.requireObject(81965, "Statue of Zilyana");
        Native950Dnd.requireObject(81970, "Statue of K'ril Tsutsaroth"); Native950Dnd.requireObject(81975, "Statue of Graardor"); Native950Dnd.requireObject(93237, "Statue of Queen Glarial");
        Native950Dnd.requireItem(26575, "Sculpting chisel (Guthix)"); Native950Dnd.requireItem(32271, "Sculpting chisel (Seren)");
        Native950Dnd.requireNpc(16681, "Guthixian votary"); Native950Dnd.requireNpc(16696, "Bandosian shaman"); Native950Dnd.requireNpc(20099, "Trahaearn automaton mk IV");
    }

    public int[] npcIds() {
        List<Integer> ids = new ArrayList<>(); ids.add(COPERNICUS);
        for (Site s : SITES) for (int f : s.fanatics) ids.add(f);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }
    public int[] objectIds() { int[] ids = new int[SITES.length]; for (int i = 0; i < ids.length; i++) ids[i] = SITES[i].multiloc; return ids; }

    static Site site(WorldObject o) { if (o == null) return null; for (Site s : SITES) if (s.multiloc == o.getId() && s.tile.matches(o)) return s; return null; }
    static int index(Site s) { for (int i = 0; i < SITES.length; i++) if (SITES[i] == s) return i; return -1; }

    // ------------------------------------------------------------------ per-player monthly state

    static long month() { return Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, Native950Dnd.now()); }
    /** The site's varbit value this month for this player (0 when not built this month). */
    static int value(Player p, Site s) {
        String k = "statue." + index(s);
        return Native950Dnd.get(p, k + ".month", Long.MIN_VALUE) == month() ? (int) Native950Dnd.get(p, k + ".value") : 0;
    }
    static void setValue(Player p, Site s, int value) {
        String k = "statue." + index(s);
        Native950Dnd.put(p, k + ".month", month());
        Native950Dnd.put(p, k + ".value", value);
        publish(p, s);
    }
    static int godOf(int value) { return value >= 2 ? (value - 2) / 5 : -1; }

    static void publish(Player p, Site s) {
        try {
            p.getVarsManager().sendVarBit(s.varbit, value(p, s));
            p.getVarsManager().sendVarBit(s.scaffoldVarbit, value(p, s) == 1 ? 1 : 0);
        } catch (RuntimeException unbound) { System.out.println("[dnd] god statue varbit not sent: " + unbound); }
    }
    public void onLogin(Player p) { for (Site s : SITES) publish(p, s); }

    // ------------------------------------------------------------------ interactions

    public boolean handlesNpc(Player p, NPC n, int option) {
        return n != null && n.getId() == COPERNICUS && (Native950Dnd.isOption(n, option, "Talk to") || Native950Dnd.isOption(n, option, "Build scaffold"));
    }
    public void interactNpc(Player p, NPC n, int option) {
        Site nearest = null; int best = Integer.MAX_VALUE;
        for (Site s : SITES) if (s.tile.getPlane() == n.getPlane()) { int d = Math.abs(s.tile.getX() - n.getX()) + Math.abs(s.tile.getY() - n.getY()); if (d < best) { best = d; nearest = s; } }
        if (nearest == null || best > 20) { p.sendMessage("Copernicus Glyph has nothing to build here."); return; }
        talkAbout(p, n, nearest);
    }

    public boolean matches(WorldObject o, int clickedId, Player p) { return site(o) != null; }

    public boolean acceptsObject(Player p, WorldObject o, int option) { return site(o) != null && (option == 1 || option == 3); }

    public void useObject(Player p, WorldObject o, int option) {
        Site s = site(o);
        int v = value(p, s);
        if (v >= 2) { pray(p, s, o); return; }
        if (v == 1 || option == 3) { build(p, s, o); return; }
        talkAbout(p, null, s);
    }

    void talkAbout(Player p, NPC n, Site s) {
        int v = value(p, s);
        if (v >= 2) { Native950Dnd.talk(p, n, steps(say(COPERNICUS, "Your statue of " + GODS[godOf(v)] + " stands proud here this month. Come back next month and we can build another."))); return; }
        if (v == 1) { Native950Dnd.talk(p, n, steps(say(COPERNICUS, "The scaffolding is up. Get building!"))); return; }
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (int g = 0; g < GODS.length; g++) {
            final int god = g;
            labels.add("Statue of " + GODS[g]);
            branches.add(steps(perform(() -> choose(p, s, god))));
        }
        Native950Dnd.talk(p, n, steps(say(COPERNICUS, "Welcome! The people of " + s.name + " worship " + GOD_OF[s.god] + ". Which statue shall we build here this month?"),
                Native950Dnd.menuOf("Build a statue of...", labels, branches)));
    }

    /** Chooses the statue and puts the scaffolding up (value 1: work in progress). */
    boolean choose(Player p, Site s, int god) {
        if (value(p, s) != 0) return false;
        Native950Dnd.put(p, "statue." + index(s) + ".god", god);
        setValue(p, s, 1);
        p.sendMessage("You and Copernicus put up the scaffolding for a statue of " + GODS[god] + ". Build it at the stone block.");
        return true;
    }

    void build(Player p, Site s, WorldObject o) {
        if (value(p, s) == 0) { talkAbout(p, null, s); return; }
        p.getActionManager().setAction(new Build(this, s, o));
    }

    static int quality(Player p) {
        int level = p.getSkills().getLevel(Skills.CONSTRUCTION), q = 0;
        for (int i = 0; i < QUALITY_LEVELS.length; i++) if (level >= QUALITY_LEVELS[i]) q = i;
        return q;
    }

    static final class Build extends Action {
        final Native950DndGodStatues module; final Site site; final WorldObject o; int swings;
        Build(Native950DndGodStatues module, Site site, WorldObject o) { this.module = module; this.site = site; this.o = o; }
        @Override public boolean start(Player p) { if (value(p, site) != 1) return false; p.setNextFaceWorldTile(o); p.setNextAnimation(new Animation(898)); setActionDelay(p, 3); return true; }
        @Override public boolean process(Player p) { return value(p, site) == 1 && Native950Mining.inReach(p, o); }
        @Override public int processWithDelay(Player p) {
            p.setNextAnimation(new Animation(898));
            if (++swings < BUILD_SWINGS) return 3;
            module.complete(p, site);
            return -1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); }
    }

    /** The statue is finished: large-lamp Construction XP, monthly use, chisel progress. */
    void complete(Player p, Site s) {
        int god = (int) Native950Dnd.get(p, "statue." + index(s) + ".god");
        int q = quality(p);
        setValue(p, s, 2 + god * 5 + q);
        double xp = Native950XpLamps.reward(Skills.CONSTRUCTION, p.getSkills().getLevelForXp(Skills.CONSTRUCTION), 2);
        p.getSkills().addNative950RewardXp(Skills.CONSTRUCTION, xp);
        Native950Dnd.put(p, "statue." + index(s) + ".prayed", 0);
        Native950Dnd.use(p, DND, Native950Dnd.Period.MONTHLY);
        long months = Native950Dnd.add(p, "statue." + index(s) + ".months", 1);
        p.sendMessage("You finish a " + QUALITY[q] + " statue of " + GODS[god] + " in " + s.name + ".");
        if (months == 4 && Native950Dnd.get(p, "statue.chisel." + index(s)) == 0) {
            Native950Dnd.put(p, "statue.chisel." + index(s), 1);
            Native950Dnd.give(p, s.chisel, 1);
            p.sendMessage("Copernicus gives you a " + Native950Dnd.itemName(s.chisel) + " for your dedication.");
        }
    }

    void pray(Player p, Site s, WorldObject o) {
        int v = value(p, s), god = godOf(v);
        String k = "statue." + index(s) + ".prayed";
        if (Native950Dnd.get(p, k) != 0) { p.sendMessage("You have already been rewarded at this statue this month."); return; }
        p.setNextAnimation(new Animation(645));
        if (god == s.god) {
            Native950Dnd.put(p, k, 1);
            double xp = Native950XpLamps.reward(Skills.PRAYER, Math.min(99, p.getSkills().getLevelForXp(Skills.PRAYER)), 1);
            p.getSkills().addNative950RewardXp(Skills.PRAYER, xp);
            p.sendMessage("Your prayer " + (s.god == 0 ? "honours" : "pleases") + " " + GOD_OF[s.god] + ".");
            return;
        }
        for (java.util.Map.Entry<NPC, String> e : fanatics.entrySet()) if (e.getValue().equals(p.getUsername() + "#" + index(s)) && !e.getKey().hasFinished()) { p.sendMessage("A fanatic is already here!"); return; }
        int slayer = p.getSkills().getLevel(Skills.SLAYER), tier = slayer >= 75 ? 3 : slayer >= 50 ? 2 : slayer >= 25 ? 1 : 0;
        WorldTile at = Native950DndEvilTree.freeNear(o.transform(1, -2, 0), 3);
        if (at == null) at = new WorldTile(p);
        NPC fan = Native950Dnd.spawnNpc(s.fanatics[tier], at, 0);
        fanatics.put(fan, p.getUsername() + "#" + index(s));
        try { Native950World.getInstance().nativeCombat().provoke(p, fan); } catch (RuntimeException | LinkageError headless) { }
        p.sendMessage("A " + GOD_OF[s.god] + " fanatic appears, enraged by your statue of " + GODS[god] + "!");
    }

    public String attackRefusal(Player p, NPC n) {
        String owner = fanatics.get(n);
        return owner != null && !owner.startsWith(p.getUsername() + "#") ? "This fanatic is not after you." : null;
    }

    public void onNpcDeath(Player credited, NPC n) {
        String owner = fanatics.remove(n);
        if (owner == null || credited == null || !owner.startsWith(credited.getUsername() + "#")) return;
        int site = Integer.parseInt(owner.substring(owner.indexOf('#') + 1));
        String k = "statue." + site + ".prayed";
        if (Native950Dnd.get(credited, k) != 0) return;
        Native950Dnd.put(credited, k, 1);
        double xp = Native950XpLamps.reward(Skills.SLAYER, credited.getSkills().getLevelForXp(Skills.SLAYER), 1);
        credited.getSkills().addNative950RewardXp(Skills.SLAYER, xp);
        credited.sendMessage("You defeat the fanatic.");
    }

    public void worldCleared() { fanatics.clear(); }

    public String describe(Player p) { StringBuilder b = new StringBuilder("God Statues:"); for (Site s : SITES) b.append(' ').append(s.name).append('=').append(p == null ? 0 : value(p, s)); return b.toString(); }
}
