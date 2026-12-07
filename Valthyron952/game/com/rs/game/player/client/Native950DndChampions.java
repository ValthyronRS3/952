package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Champion's Challenge (RS3 wiki "Champion's Challenge", "Larxus", "Champion's scroll", fetched 27 Sep 2026).
 *
 * <ul>
 *   <li>Creatures of the thirteen races drop their champion's scroll 1 time in 5,000 (the droppers are every 950 NPC
 *       with a wiki dropper name, resources/native950/dnd/champion-scroll-droppers-950.tsv).</li>
 *   <li>Larxus (Champions' Guild basement) takes a scroll and unlocks that champion for good; each unlocked champion
 *       can then be fought once a week in the arena for equal Constitution and Slayer XP (the wiki table, 385 imp ..
 *       8,683 lesser demon). The Leprechaun Champion needs no scroll. Leon d'Cour challenges the player after ten
 *       lower champions have been beaten; Glophren after all thirteen and Leon. A weekly reset token resets every
 *       champion.</li>
 * </ul>
 * APPROXIMATIONS: the per-champion equipment rules are not enforced; the champions fight with their cache combat
 * profiles; the 33 quest point requirement to enter the guild is not checked here; the scroll enhancer is not built.
 */
public final class Native950DndChampions implements Native950BossModule {
    static final String KEY = "dnd:champions", DND = "champions";
    static final int LARXUS = 3050, SCROLL_CHANCE = 5000;
    static final WorldTile ARENA = new WorldTile(3175, 9766, 0), CHAMPION_TILE = new WorldTile(3166, 9766, 0), BACK = new WorldTile(3187, 9764, 0);

    static final class Champion {
        final String key, name; final int npc, scroll; final double xp;
        Champion(String key, String name, int npc, int scroll, double xp) { this.key = key; this.name = name; this.npc = npc; this.scroll = scroll; this.xp = xp; }
    }
    static final Champion[] CHAMPIONS = {
        new Champion("leprechaun", "Leprechaun Champion", 8993, -1, 446), new Champion("imp", "Imp Champion", 3062, 6803, 385),
        new Champion("goblin", "Goblin Champion", 3060, 6801, 532), new Champion("skeleton", "Skeleton Champion", 3065, 6806, 648),
        new Champion("zombie", "Zombie Champion", 3066, 6807, 802), new Champion("hobgoblin", "Hobgoblin Champion", 3061, 6802, 997),
        new Champion("giant", "Giant Champion", 3058, 6800, 1245), new Champion("banshee", "Banshee Champion", 8986, 15355, 1584),
        new Champion("ghoul", "Ghoul Champion", 3059, 6799, 2001), new Champion("earthwarrior", "Earth Warrior Champion", 3057, 6798, 2538),
        new Champion("aberrant", "Aberrant Spectre Champion", 8987, 15356, 3232), new Champion("jogre", "Jogre Champion", 3063, 6804, 5288),
        new Champion("mummy", "Mummy Champion", 8988, 15357, 6771), new Champion("lesserdemon", "Lesser Demon Champion", 3064, 6805, 8683),
        new Champion("leon", "Leon d'Cour", 3067, -1, 10845), new Champion("glophren", "Glophren", 767, -1, 13927)};
    static final Map<Integer, Champion> DROPPERS = loadDroppers();

    static Map<Integer, Champion> loadDroppers() {
        Map<Integer, Champion> out = new HashMap<>();
        try (InputStream in = Native950DndChampions.class.getResourceAsStream("/native950/dnd/champion-scroll-droppers-950.tsv")) {
            if (in == null) return out;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] cols = line.split("\t");
                Champion c = champion(cols[0]);
                if (c == null || cols.length < 2) continue;
                for (String id : cols[1].split(",")) if (!id.isEmpty()) out.put(Integer.parseInt(id), c);
            }
        } catch (Exception broken) { throw new IllegalStateException("champion scroll droppers", broken); }
        return out;
    }

    static Champion champion(String key) { for (Champion c : CHAMPIONS) if (c.key.equals(key)) return c; return null; }

    final Map<String, NPC> duels = new HashMap<>();
    final Map<NPC, Champion> fighting = new HashMap<>();
    Native950BossRandom random;

    Native950DndChampions() { }
    private Native950BossRandom random() { return random != null ? random : Native950BossRandom.live(); }
    static Native950DndChampions live() { return Native950BSysDistractions.activity(Native950DndChampions.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(LARXUS, "Larxus");
        for (Champion c : CHAMPIONS) { Native950Dnd.requireNpc(c.npc, c.name); if (c.scroll > 0) Native950Dnd.requireItem(c.scroll, c.name + "'s scroll"); }
        if (DROPPERS.size() < 700) throw new IllegalStateException("champion scroll droppers: " + DROPPERS.size());
    }

    public int[] npcIds() {
        List<Integer> ids = new ArrayList<>(DROPPERS.keySet()); ids.add(LARXUS);
        for (Champion c : CHAMPIONS) if (!ids.contains(c.npc)) ids.add(c.npc);
        int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i); return out;
    }

    // ------------------------------------------------------------------ state

    static boolean unlocked(Player p, Champion c) {
        if ("leprechaun".equals(c.key)) return true;
        if ("leon".equals(c.key)) return lowerWins(p) >= 10;
        if ("glophren".equals(c.key)) return lowerWins(p) >= 13 && Native950Dnd.get(p, "champ.leon.won") != 0;
        return Native950Dnd.get(p, "champ." + c.key + ".unlocked") != 0;
    }
    static int lowerWins(Player p) { int n = 0; for (int i = 1; i <= 13; i++) if (Native950Dnd.get(p, "champ." + CHAMPIONS[i].key + ".won") != 0) n++; return n; }
    static boolean foughtThisWeek(Player p, Champion c) {
        long w = Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now());
        return Native950Dnd.get(p, "champ." + c.key + ".week", Long.MIN_VALUE) == w;
    }

    /** A weekly reset token: every champion can be fought again this week. */
    static void tokenReset(Player p) { for (Champion c : CHAMPIONS) Native950Dnd.put(p, "champ." + c.key + ".week", 0); }

    // ------------------------------------------------------------------ scrolls

    public void onNpcDeath(Player credited, NPC n) {
        Champion won = fighting.remove(n);
        if (won != null) { victory(credited, won); return; }
        Champion c = DROPPERS.get(n.getId());
        if (c == null || credited == null || n.getId() == c.npc) return;
        if (random().between(1, SCROLL_CHANCE) != 1) return;
        if (Native950Dnd.get(credited, "champ." + c.key + ".unlocked") != 0) return;
        World.addGroundItem(new Item(c.scroll, 1), new WorldTile(n), credited, true, 60, 0, false);
        credited.sendMessage("<col=ff0000>You have been challenged! A " + c.name + "'s scroll falls to the ground.");
    }

    // ------------------------------------------------------------------ Larxus and the duels

    public boolean handlesNpc(Player p, NPC n, int option) { return n != null && n.getId() == LARXUS && (Native950Dnd.isOption(n, option, "Talk to") || Native950Dnd.isOption(n, option, "Fight")); }

    public void interactNpc(Player p, NPC n, int option) {
        int handed = handInScrolls(p);
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        for (Champion c : CHAMPIONS) if (unlocked(p, c) && !foughtThisWeek(p, c)) { labels.add(c.name); branches.add(steps(perform(() -> duel(p, c)))); }
        List<Step> script = steps(say(LARXUS, handed > 0 ? "Excellent, " + handed + " new challenge" + (handed == 1 ? "" : "s") + " accepted! Who will you face?" : "Welcome to the Champion's Challenge. Who will you face?"));
        if (labels.isEmpty()) script.add(say(LARXUS, "There is no champion left for you to face this week."));
        else script.add(pages(labels, branches, 0));
        Native950Dnd.talk(p, n, script);
    }

    private Step pages(List<String> labels, List<List<Step>> branches, int from) {
        List<String> l = new ArrayList<>(); List<List<Step>> b = new ArrayList<>();
        int shown = labels.size() - from > 5 ? 4 : labels.size() - from;
        for (int i = 0; i < shown; i++) { l.add(labels.get(from + i)); b.add(branches.get(from + i)); }
        if (from + shown < labels.size()) { final int next = from + shown; l.add("More..."); b.add(steps(act(() -> steps(pages(labels, branches, next))))); }
        return Native950Dnd.menuOf("Choose a champion", l, b);
    }

    static int handInScrolls(Player p) {
        int n = 0;
        for (Champion c : CHAMPIONS) if (c.scroll > 0 && Native950Dnd.carried(p, c.scroll) > 0) {
            Native950Dnd.take(p, c.scroll, 1);
            Native950Dnd.put(p, "champ." + c.key + ".unlocked", 1);
            n++;
        }
        return n;
    }

    boolean duel(Player p, Champion c) {
        if (!unlocked(p, c) || foughtThisWeek(p, c)) return false;
        NPC old = duels.remove(p.getUsername());
        if (old != null) { fighting.remove(old); Native950Dnd.despawnNpc(old); }
        World.getRegion(ARENA.getRegionId(), true);
        NPC champ = Native950Dnd.spawnNpc(c.npc, Native950DndEvilTree.freeNear(CHAMPION_TILE, 3), 0);
        duels.put(p.getUsername(), champ); fighting.put(champ, c);
        p.getActionManager().forceStop(); p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(ARENA));
        try { Native950World.getInstance().nativeCombat().provoke(p, champ); } catch (RuntimeException | LinkageError headless) { }
        p.sendMessage("The " + c.name + " steps into the arena.");
        return true;
    }

    void victory(Player p, Champion c) {
        if (p == null) return;
        duels.remove(p.getUsername());
        long w = Native950Dnd.periodIndex(Native950Dnd.Period.WEEKLY, Native950Dnd.now());
        if (Native950Dnd.used(p, DND, Native950Dnd.Period.WEEKLY) == 0) Native950Dnd.use(p, DND, Native950Dnd.Period.WEEKLY);
        Native950Dnd.put(p, "champ." + c.key + ".week", w);
        Native950Dnd.put(p, "champ." + c.key + ".won", 1);
        p.getSkills().addNative950RewardXp(Skills.HITPOINTS, c.xp);
        p.getSkills().addNative950RewardXp(Skills.SLAYER, c.xp);
        p.sendMessage("You defeat the " + c.name + " and gain " + c.xp + " Constitution and Slayer experience.");
        if (c.scroll > 0 && lowerWins(p) == 10 && Native950Dnd.get(p, "champ.leon.won") == 0) p.sendMessage("<col=ff0000>Leon d'Cour has challenged you to a duel!");
        if ((c.scroll > 0 || "leon".equals(c.key)) && lowerWins(p) >= 13 && Native950Dnd.get(p, "champ.leon.won") != 0 && Native950Dnd.get(p, "champ.glophren.won") == 0)
            p.sendMessage("<col=ff0000>Glophren has challenged you to a duel!");
        p.setNextWorldTile(new WorldTile(BACK));
    }

    static boolean inArena(WorldTile t) { return t.getPlane() == 0 && t.getX() >= 3158 && t.getX() <= 3180 && t.getY() >= 9750 && t.getY() <= 9780; }
    public String attackRefusal(Player p, NPC n) {
        if (!fighting.containsKey(n)) return null;
        NPC mine = duels.get(p.getUsername());
        return mine == n ? null : "That champion is dueling someone else.";
    }
    public void onLogout(Player p) { NPC d = duels.remove(p.getUsername()); if (d != null) { fighting.remove(d); Native950Dnd.despawnNpc(d); } }
    public void worldCleared() { duels.clear(); fighting.clear(); }
    public String describe(Player p) { return "Champions: " + (p == null ? 0 : lowerWins(p)) + " lower champions beaten"; }
}
