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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BIG8 PASS 2 Archaeology: [[Mysteries]] (RS3 wiki, fetched 28 Sep 2026). The 52 mysteries are the cache's DB table 92
 * ({@code mysteries-950.tsv}); client script 14584 decides each one's journal state, and this class keeps the server
 * copy of exactly the vars it reads.
 *
 * <p>Built: the finds that solve mysteries ({@code lore-950.tsv}) - lore pages ("Each page will be received only once",
 * found while excavating the hotspots the wiki drop tables list, kept in the Archaeology journal: client varps
 * 9205/9206/9207/9564/11732) and the ten Daemonheim memory objects (varp 11733 once handed to Skaldrun). The twenty
 * lore mysteries (Queen of the Icyene, Fall and Rise, Decimation, ... Cult Classic) are solved by speaking to the dig
 * site manager once every page is found; Eyes in Their Stars also completes on its four Founder's journal pages
 * (script 14584 counts it solved then); A New Home / A New Form by handing the memory objects to Skaldrun; Secrets of
 * the Monolith with Mysterious Monolith: Existence; Writings on the Walls by studying the five strange writings,
 * researching them, and studying them again. Each solve pays the wiki's Archaeology XP and counts toward Mystery
 * Solver (1/2/5/10/15/20/25/30), which the qualifications need (1/10/15/20).</p>
 *
 * <p>The site managers' "Mysteries" option (Dr Nabanik, Vanescula, Movario, Gee'ka, Zanik, Mr Mordaut, Jimmy,
 * Skaldrun, Utu) lists that dig site's mysteries and solves the ready ones. The 950 map places no Vanescula, Jimmy,
 * Skaldrun or Utu: this class places them (Vanescula on her wiki tile, the other three beside the dig site's
 * fast-travel landing, since their wiki tiles are world-map display coordinates of instanced areas).</p>
 *
 * <p>Puzzle mysteries driven step by step: Breaking the Seal and Fallen Angels (Native950ArchaeologyMysterySteps), so
 * 27 of the 52 can be solved. Not built: the other 25 puzzle mysteries (Prison Break, Time Served, The Everlight,
 * Dagon Bye, ...) - their steps need scenery, NPC dialogue and cutscenes the port does not drive yet; their completion
 * varbits are carried (Progress ext 2 steps) so a later port only has to advance them. APPROXIMATION: page rates are not published ("Uncommon"/"Rare"); this port
 * rolls 1/50 and 1/200 per successful excavation.</p>
 */
public final class Native950ArchaeologyMysteries {
    public static final int MYSTERIOUS_CITY = 3775, SECRETS_OF_THE_MONOLITH = 2889, WRITINGS_ON_THE_WALLS = 2890;
    static final String MYSTERIES = "/native950/archaeology/mysteries-950.tsv", FINDS = "/native950/archaeology/lore-950.tsv";
    /** Script 13039: lore bit b lives in LORE_VARPS[b / 32], bit b % 32. Script 18966: memory bit b in varp 11733. */
    static final int[] LORE_VARPS = {9205, 9206, 9207, 9564, 11732};
    static final int MEMORY_VARP = 11733, WRITINGS_VARBIT = 46695;
    static final int UNCOMMON = 50, RARE = 200;
    /** Mystery Solver I..VIII. */
    static final int[] SOLVER = {1, 2, 5, 10, 15, 20, 25, 30};
    /** Writings on the Walls: studied again after the research (Progress.mysteryFlags bits 0-4). */
    static final int FLAG_WRITING_AGAIN = 0;

    enum Kind { LORE, PAGES, MEMORY, RESEARCH, WRITINGS, VAR }

    static final class Mystery {
        final int row, index, level, xp, varbit, value, manager; final boolean atLeast; final String name, site; final Kind kind; final int[] finds;
        Mystery(int row, int index, String name, String site, int level, int xp, Kind kind, int varbit, int value, boolean atLeast, int[] finds, int manager) {
            this.row = row; this.index = index; this.name = name; this.site = site; this.level = level; this.xp = xp; this.kind = kind;
            this.varbit = varbit; this.value = value; this.atLeast = atLeast; this.finds = finds; this.manager = manager;
        }
        boolean memory() { return kind == Kind.MEMORY; }
    }
    static final class Find {
        final boolean memory; final int bit, item; final String name; final String[] hotspots; final boolean[] rare;
        Find(boolean memory, int bit, int item, String name, String[] hotspots, boolean[] rare) {
            this.memory = memory; this.bit = bit; this.item = item; this.name = name; this.hotspots = hotspots; this.rare = rare;
        }
    }

    private static List<Mystery> mysteries;
    private static List<Find> finds;
    private Native950ArchaeologyMysteries() { }

    // ------------------------------------------------------------------ data
    static synchronized List<Mystery> mysteries() {
        if (mysteries != null) return mysteries;
        List<Mystery> out = new ArrayList<>();
        for (String[] c : rows(MYSTERIES)) {
            int[] f; if ("-".equals(c[10])) f = new int[0]; else { String[] s = c[10].split(","); f = new int[s.length]; for (int i = 0; i < s.length; i++) f[i] = Integer.parseInt(s[i]); }
            out.add(new Mystery(Integer.parseInt(c[0]), Integer.parseInt(c[1]), c[2], c[3], Integer.parseInt(c[4]), Integer.parseInt(c[5]), Kind.valueOf(c[6]),
                    Integer.parseInt(c[7]), Integer.parseInt(c[8]), "ge".equals(c[9]), f, Integer.parseInt(c[11])));
        }
        if (out.size() != 52) throw new IllegalStateException("Expected the 52 mysteries of DB table 92, found " + out.size());
        return mysteries = Collections.unmodifiableList(out);
    }
    static synchronized List<Find> finds() {
        if (finds != null) return finds;
        List<Find> out = new ArrayList<>();
        for (String[] c : rows(FINDS)) {
            String[] src = c[4].split("\\|"); String[] names = new String[src.length]; boolean[] rare = new boolean[src.length];
            for (int i = 0; i < src.length; i++) { int k = src[i].lastIndexOf(':'); names[i] = src[i].substring(0, k); rare[i] = "R".equals(src[i].substring(k + 1)); }
            out.add(new Find("M".equals(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]), c[3], names, rare));
        }
        return finds = Collections.unmodifiableList(out);
    }
    private static List<String[]> rows(String resource) {
        List<String[]> out = new ArrayList<>();
        try (InputStream in = Native950ArchaeologyMysteries.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) if (!line.isEmpty() && line.charAt(0) != '#') out.add(line.split("\t"));
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return out;
    }
    static Mystery byRow(int row) { for (Mystery m : mysteries()) if (m.row == row) return m; return null; }
    static Mystery byName(String name) { for (Mystery m : mysteries()) if (m.name.equals(name)) return m; return null; }
    static Find find(boolean memory, int bit) { for (Find f : finds()) if (f.memory == memory && f.bit == bit) return f; return null; }
    static Find findByItem(int item) { for (Find f : finds()) if (f.item == item) return f; return null; }
    static Mystery mysteryOf(Find f) {
        for (Mystery m : mysteries()) if (m.memory() == f.memory && (m.kind != Kind.VAR || !f.memory)) for (int b : m.finds) if (b == f.bit) return m;
        return null;
    }

    // ------------------------------------------------------------------ state
    public static boolean solved(Player p, int row) { Mystery m = byRow(row); return m != null && solved(Native950ArchaeologyState.progress(p), m); }
    static boolean solved(Native950ArchaeologyState.Progress s, Mystery m) {
        if (s.solved(m.index)) return true;
        return m.kind == Kind.VAR && m.varbit >= 0 && (m.atLeast ? s.step(m.index) >= m.value : s.step(m.index) == m.value) && m.value > 0;
    }
    public static int solvedCount(Player p) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p); int n = 0;
        for (Mystery m : mysteries()) if (solved(s, m)) n++;
        return n;
    }
    static boolean has(Native950ArchaeologyState.Progress s, Find f) { return f.memory ? (s.memoryFound & (1 << f.bit)) != 0 || (s.memoryGiven & (1 << f.bit)) != 0 : s.lore(f.bit); }
    static int found(Native950ArchaeologyState.Progress s, Mystery m) {
        int n = 0;
        for (int b : m.finds) if (m.memory() ? (s.memoryGiven & (1 << b)) != 0 : s.lore(b)) n++;
        return n;
    }
    /** Every page found (or memory object handed in) and not yet solved. */
    static boolean ready(Native950ArchaeologyState.Progress s, Mystery m) {
        if (solved(s, m)) return false;
        switch (m.kind) {
            case LORE: case PAGES: case MEMORY: return m.finds.length > 0 && found(s, m) == m.finds.length;
            case RESEARCH: return s.done(Native950ArchaeologyResearch.MONOLITH_FIRST);
            case WRITINGS: return (s.mysteryFlags & 31L << FLAG_WRITING_AGAIN) == 31L << FLAG_WRITING_AGAIN;
            default: return false;
        }
    }
    static String status(Native950ArchaeologyState.Progress s, Mystery m) {
        if (solved(s, m)) return "solved";
        if (ready(s, m)) return "ready to solve";
        if (m.kind == Kind.LORE || m.kind == Kind.PAGES || m.kind == Kind.MEMORY)
            return m.memory() ? found(s, m) + "/" + m.finds.length + " memory objects handed in" : found(s, m) + "/" + m.finds.length + " pages found";
        return s.step(m.index) > 0 ? "in progress" : "not yet uncovered";
    }

    // ------------------------------------------------------------------ finding pages
    /** Package-private for the acceptance: 0 = the wiki-less default (1/50, 1/200); n forces a 1/n roll. */
    static int testDenominator = 0;
    /**
     * One roll per successful excavation at {@code site}: a lore page or memory object this hotspot drops and the player
     * has not found yet. Returns the item to add to the excavation's rewards, or -1.
     */
    static int roll(Player p, Native950ArchaeologyData.Hotspot site, boolean success) {
        if (p == null || site == null || !success) return -1;
        int special = Native950ArchaeologyMysterySteps.roll(p, site, success); // Fallen Angels' icyene remains
        if (special > 0) return special;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        List<Find> open = new ArrayList<>(); boolean rare = true;
        for (Find f : finds()) {
            if (has(s, f) || p.getInventory().items.getNumberOf(f.item) > 0) continue;
            for (int i = 0; i < f.hotspots.length; i++) if (f.hotspots[i].equals(site.name)) { open.add(f); rare &= f.rare[i]; break; }
        }
        if (open.isEmpty()) return -1;
        int denominator = testDenominator > 0 ? testDenominator : rare ? RARE : UNCOMMON;
        denominator = Native950LeagueRelics.loreDenominator(p, denominator);
        if (com.rs.utils.Utils.random(denominator) != 0) return -1;
        return open.get(com.rs.utils.Utils.random(open.size())).item;
    }
    /** After the excavation handed {@code item} over: log it in the journal (varps) and name the mystery it belongs to. */
    static void found(Player p, int item) {
        Native950ArchaeologyMysterySteps.found(p, item);
        Find f = findByItem(item);
        if (f == null) return;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (has(s, f)) return;
        Mystery m = mysteryOf(f);
        boolean first = m != null && found(s, m) == 0 && (m.memory() ? (s.memoryFound & bits(m)) == 0 : true);
        if (f.memory) s.memoryFound |= 1 << f.bit; else s.findLore(f.bit);
        Native950ArchaeologyState.store(p, s);
        sync(p);
        p.sendMessage("<col=00ff00>You find " + f.name + ".</col>" + (f.memory ? " Skaldrun might know what to do with it." : " It is copied into your Archaeology journal."));
        if (m == null) return;
        if (first) p.sendMessage("<col=ffff00>You have uncovered a mystery: " + m.name + ".</col>");
        if (ready(s, m)) p.sendMessage("You have everything for " + m.name + ". Speak to " + managerName(m) + " about the mystery.");
    }
    static int bits(Mystery m) { int b = 0; for (int x : m.finds) b |= 1 << x; return b; }

    // ------------------------------------------------------------------ solving
    static boolean solve(Player p, Mystery m) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (!ready(s, m)) return false;
        if (p.getSkills().getLevel(Skills.ARCHAEOLOGY) < m.level) { p.sendMessage("You need an Archaeology level of " + m.level + " to solve " + m.name + "."); return false; }
        return finish(p, m);
    }
    /** Marks {@code m} solved once: the wiki's Archaeology XP and the Mystery Solver milestone. Puzzle steps call it on their last step. */
    static boolean finish(Player p, Mystery m) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (s.solved(m.index)) return false;
        s.mysteries |= 1L << m.index;
        if (m.kind == Kind.WRITINGS) s.steps[m.index] = 2;
        Native950ArchaeologyState.store(p, s);
        if (m.xp > 0) { p.getSkills().addXp(Skills.ARCHAEOLOGY, m.xp); Native950SkillingPets.experience(p, Skills.ARCHAEOLOGY, m.xp); }
        sync(p);
        p.sendMessage("<col=ffff00>Mystery solved: " + m.name + "!</col>" + (m.xp > 0 ? " (" + String.format(java.util.Locale.ROOT, "%,d", m.xp) + " Archaeology XP)" : ""));
        int after = solvedCount(p);
        for (int i = 0; i < SOLVER.length; i++) if (SOLVER[i] == after)
            p.sendMessage("<col=ffff00>Achievement: Mystery Solver " + roman(i + 1) + " (" + after + "/52).</col>");
        return true;
    }
    static String roman(int n) { return new String[]{"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII"}[n]; }

    /** Special research seam: Mysterious Monolith: Existence completes Secrets of the Monolith. */
    static void researchCompleted(Player p, int index) {
        if (index != Native950ArchaeologyResearch.MONOLITH_FIRST) return;
        Mystery m = byRow(SECRETS_OF_THE_MONOLITH);
        if (m != null) solve(p, m);
    }
    /** Strange writing seam: the first study uncovers Writings on the Walls; once all five researches are done, studying each again completes it. */
    static boolean writing(Player p, int k, boolean researched) {
        Mystery m = byRow(WRITINGS_ON_THE_WALLS);
        if (m == null || k < 0 || k > 4) return false;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (solved(s, m)) return false;
        if (s.step(m.index) == 0) { s.steps[m.index] = 1; Native950ArchaeologyState.store(p, s); Native950ArchaeologyUi.varbit(p, WRITINGS_VARBIT, 1);
            p.sendMessage("<col=ffff00>You have uncovered a mystery: " + m.name + ".</col>"); }
        if (!researched) return false;
        for (int i = 0; i < 5; i++) if (!s.done(Native950ArchaeologyResearchData.WRITING_RESEARCH + i)) {
            p.sendMessage("Your team should finish researching every strange writing before you study them again."); return true; }
        s = Native950ArchaeologyState.progress(p);
        if ((s.mysteryFlags & 1L << (FLAG_WRITING_AGAIN + k)) != 0) { p.sendMessage("You have already studied this writing again."); return true; }
        s.mysteryFlags |= 1L << (FLAG_WRITING_AGAIN + k); Native950ArchaeologyState.store(p, s);
        int again = Long.bitCount(s.mysteryFlags & 31L << FLAG_WRITING_AGAIN);
        p.sendMessage("You study the writing again with your team's findings in mind (" + again + "/5).");
        if (again == 5) solve(p, m);
        return true;
    }

    /** Once per session: journal vars, and a Secrets of the Monolith earned before mysteries existed. */
    static void login(Player p) {
        Mystery secrets = byRow(SECRETS_OF_THE_MONOLITH);
        if (secrets != null && ready(Native950ArchaeologyState.progress(p), secrets)) solve(p, secrets);
        sync(p);
    }

    // ------------------------------------------------------------------ vars
    /** Journal state for script 14584: lore bits, handed-in memory objects, puzzle steps. */
    static void sync(Player p) {
        if (p == null) return;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        for (int i = 0; i < LORE_VARPS.length; i++) {
            int word = 0;
            for (int b = 0; b < 32; b++) if (s.lore(i * 32 + b)) word |= 1 << b;
            Native950ArchaeologyUi.varp(p, LORE_VARPS[i], word);
        }
        Native950ArchaeologyUi.varp(p, MEMORY_VARP, s.memoryGiven);
        for (Mystery m : mysteries()) if (m.varbit >= 0 && s.step(m.index) > 0) Native950ArchaeologyUi.varbit(p, m.varbit, s.step(m.index));
    }

    // ------------------------------------------------------------------ site managers
    static final String OPTION = "Mysteries";
    public static boolean handles(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5) return false;
        if (site(npc.getId()) == null) return false;
        try { return OPTION.equals(npc.getNative950MenuOption(option)); } catch (RuntimeException unavailable) { return false; }
    }
    static String site(int npcId) { for (Mystery m : mysteries()) if (m.manager == npcId && !"Monolith".equals(m.site)) return m.site; return null; }
    static String managerName(Mystery m) { return manager(m.site); }
    static String manager(String site) {
        switch (site) {
            case "Kharid-et": return "Dr Nabanik"; case "Everlight": return "Vanescula Drakan"; case "Infernal Source": return "Movario";
            case "Stormguard Citadel": return "Gee'ka"; case "Warforge": return "Zanik"; case "Orthen": return "Mr Mordaut";
            case "Senntisten": return "Jimmy"; case "Daemonheim": return "Skaldrun"; case "Moonrise": return "Utu";
            default: return "Acting Guildmaster Reiniger";
        }
    }
    /** "Mysteries": hand in carried memory objects (Skaldrun), then list the site's mysteries; ready ones are solved from the list. */
    public static void interact(Player p, NPC npc, Native950ProductionMenu menu) {
        String site = site(npc.getId());
        if (site == null) return;
        if ("Daemonheim".equals(site)) handIn(p);
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>(Native950ArchaeologyMysterySteps.choices(p, site));
        for (Mystery m : mysteries()) {
            if (!site.equals(m.site)) continue;
            final Mystery mystery = m;
            String line = m.name + " (level " + m.level + "): " + status(s, m);
            choices.add(ready(s, m) ? new Native950ProductionMenu.Choice("Solve " + line, () -> solve(p, mystery))
                    : new Native950ProductionMenu.Choice(line, () -> p.sendMessage(mystery.name + ": " + status(Native950ArchaeologyState.progress(p), mystery) + ".")));
        }
        p.sendMessage(manager(site) + " talks you through the " + site + " mysteries (" + countAt(s, site) + " solved).");
        if (menu != null) menu.openChoices(site + " mysteries", choices);
        else for (Mystery m : mysteries()) if (site.equals(m.site) && ready(s, m)) solve(p, m);
    }
    static int countAt(Native950ArchaeologyState.Progress s, String site) { int n = 0; for (Mystery m : mysteries()) if (site.equals(m.site) && solved(s, m)) n++; return n; }
    /** Skaldrun takes each carried memory object ("I should take this to Skaldrun"); varp 11733 records it. */
    static int handIn(Player p) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p); int given = 0;
        for (Find f : finds()) {
            if (!f.memory || (s.memoryGiven & (1 << f.bit)) != 0 || p.getInventory().items.getNumberOf(f.item) <= 0) continue;
            int before = p.getInventory().items.getNumberOf(f.item);
            p.getInventory().deleteItem(f.item, 1);
            if (p.getInventory().items.getNumberOf(f.item) >= before) continue;
            s.memoryGiven |= 1 << f.bit; s.memoryFound |= 1 << f.bit; given++;
            p.sendMessage("Skaldrun takes the " + f.name + ". \"This remembers something...\"");
        }
        if (given > 0) { Native950ArchaeologyState.store(p, s); sync(p); }
        return given;
    }

    // ------------------------------------------------------------------ manager placement
    /** {npc id, dig site, wiki x, y, plane} - 0 x means "beside the dig site's fast-travel landing". */
    static final Object[][] PLACED = {{26939, "Everlight Dig Site", 3696, 3209, 0}, {22441, "Senntisten Dig Site", 0, 0, 0},
            {4661, "Daemonheim Dig Site", 0, 0, 0}, {22529, "Moonrise Dig Site", 0, 0, 0}};
    private static final Map<Integer, WorldTile> placedTiles = new HashMap<>();
    private static final Map<Integer, NPC> placedNpcs = new HashMap<>();
    static WorldTile anchor(Object[] row) {
        if ((Integer) row[2] > 0) return new WorldTile((Integer) row[2], (Integer) row[3], (Integer) row[4]);
        WorldTile site = Native950ArchaeologyTravel.site((String) row[1]);
        return site == null ? null : new WorldTile(site.getX() + 3, site.getY() + 3, site.getPlane());
    }
    /** Region seam (Native950Archaeology.populateRegion): places each missing manager once, on the nearest free tile of its anchor's region. */
    static synchronized int populateRegion(int region) {
        int placed = 0;
        for (Object[] row : PLACED) {
            int id = (Integer) row[0];
            if (placedNpcs.containsKey(id)) continue;
            WorldTile at = anchor(row);
            if (at == null || at.getRegionId() != region) continue;
            WorldTile tile = free(at, region);
            if (tile == null) continue;
            NPC n = NPC.createNative950Diagnostic(id, tile);
            placedTiles.put(id, tile);
            try {
                if (Native950World.getInstance() != null && Native950World.getInstance().hasAuthoredNpcCapacity()) Native950World.getInstance().addAuthoredNpc(n, null, 0);
                else { World.addNative950Npc(n); World.updateEntityRegion(n); }
            } catch (RuntimeException refused) { placedTiles.remove(id); continue; }
            placedNpcs.put(id, n); placed++;
        }
        return placed;
    }
    static WorldTile free(WorldTile at, int region) {
        World.getRegion(region, true);
        for (int r = 0; r <= 6; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            int x = at.getX() + dx, y = at.getY() + dy;
            if (((x >> 6) << 8 | (y >> 6)) != region) continue;
            if (World.isFloorFree(at.getPlane(), x, y, 1)) return new WorldTile(x, y, at.getPlane());
        }
        return null;
    }
    /** Authored-source audit (Native950AuthoredSources): the managers this class placed, on the tiles it chose. */
    public static synchronized boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        WorldTile t = placedTiles.get(npcId);
        return t != null && t.getX() == x && t.getY() == y && t.getPlane() == plane;
    }
    static synchronized NPC placed(int npcId) { return placedNpcs.get(npcId); }
    static synchronized void forget() { placedTiles.clear(); placedNpcs.clear(); }
}
