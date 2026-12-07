package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;

/**
 * BIG8 Archaeology: [[Collections]] and [[collectors]] (RS3 wiki, fetched 27 Sep 2026).
 *
 * <p>Each of the 79 collections belongs to one collector (option 5 "Archaeology collection" on the collector's
 * 950 NPC). Handing in a restored artefact that the collection still lacks pays its base chronote value
 * ([[Chronotes]]: "chronotes for each artefact handed in, as well as a set bonus of 100%"). When the last artefact
 * is in, the collection pays its completion bonus (the collection page's {@code collectionCompletionChronotesBonus},
 * which already carries Velucia's 1.25x), its recurring reward, and on the first completion its first-time reward;
 * then it resets so it can be completed again ("Every non-quest collection may be completed an unlimited number of
 * times"). Tetracompass pieces are given in order left, right, dial, needle (collection pages' drop note); a reward
 * group marked 1/n gives one of its items at random.</p>
 *
 * <p>APPROXIMATION: the retail collection interface is not bound; each collector opens a chooser listing their
 * collections with progress, and choosing one hands in every missing artefact carried in the backpack.
 * Rows: {@code resources/native950/archaeology-collections-950.tsv} (tools/archaeology_collections_build.py).</p>
 */
public final class Native950ArchaeologyCollections {
    public static final String OPTION = "Archaeology collection";
    public static final int CHRONOTES = 49430;
    static final int[] TETRA_PIECES = {49952, 49953, 49954, 49955};

    public static final class Collection {
        public final String name, collector;
        public final int level, id, bonus;
        public final int[] artefacts;
        final int[][] first, recurring; // {id, qty, pickOne}
        Collection(String name, String collector, int level, int id, int bonus, int[] artefacts, int[][] first, int[][] recurring) {
            this.name = name; this.collector = collector; this.level = level; this.id = id; this.bonus = bonus;
            this.artefacts = artefacts; this.first = first; this.recurring = recurring;
        }
        public int full() { return (1 << artefacts.length) - 1; }
    }

    private static List<Collection> rows;
    private Native950ArchaeologyCollections() { }

    public static synchronized List<Collection> all() {
        if (rows != null) return rows;
        List<Collection> out = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(Native950ArchaeologyAssets.reader("archaeology-collections-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t", -1);
                if (c.length < 8) continue;
                int[] arts = ints(c[5]);
                if (arts.length == 0 || arts.length > 16) continue;
                out.add(new Collection(c[0], c[1], Integer.parseInt(c[2]), Integer.parseInt(c[3]), Integer.parseInt(c[4]), arts, rewards(c[6]), rewards(c[7])));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        rows = Collections.unmodifiableList(out);
        return rows;
    }
    private static int[] ints(String s) {
        if (s.trim().isEmpty()) return new int[0];
        String[] p = s.split(";"); int[] out = new int[p.length];
        for (int i = 0; i < p.length; i++) out[i] = Integer.parseInt(p[i].trim());
        return out;
    }
    private static int[][] rewards(String s) {
        if (s.trim().isEmpty()) return new int[0][];
        String[] p = s.split(";"); int[][] out = new int[p.length][];
        for (int i = 0; i < p.length; i++) {
            String r = p[i].trim(); boolean pick = r.endsWith("?"); if (pick) r = r.substring(0, r.length() - 1);
            String[] kv = r.split(":");
            out[i] = new int[]{Integer.parseInt(kv[0]), Integer.parseInt(kv[1]), pick ? 1 : 0};
        }
        return out;
    }
    public static Collection byName(String name) { for (Collection c : all()) if (c.name.equals(name)) return c; return null; }
    public static List<Collection> of(String collector) {
        List<Collection> out = new ArrayList<>();
        for (Collection c : all()) if (c.collector.equals(collector)) out.add(c);
        out.sort(Comparator.comparingInt((Collection c) -> c.level).thenComparing(c -> c.name));
        return out;
    }

    // --------------------------------------------------------------- NPC routing
    public static boolean handles(NPC npc, int option) {
        if (npc == null || Cache.STORE == null || option < 1 || option > 5) return false;
        String label;
        try { label = npc.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return false; }
        return OPTION.equals(label) && !of(collectorName(npc)).isEmpty();
    }
    static String collectorName(NPC npc) {
        String n;
        try { n = npc.getName(); } catch (RuntimeException unavailable) { return ""; }
        return n == null ? "" : n.trim();
    }
    public static void open(Player p, NPC npc, Native950ProductionMenu menu) {
        String who = collectorName(npc);
        if (Native950ArchaeologyCollectionsUi.open(p, who)) return; // BIG8P2: the retail collection interface 656
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        Map<Integer, Native950ArchaeologyState.CollectionRow> state = Native950ArchaeologyState.collections(p);
        for (Collection c : of(who)) {
            Native950ArchaeologyState.CollectionRow r = state.get(c.id);
            int have = r == null ? 0 : Integer.bitCount(r.mask), done = r == null ? 0 : r.completions;
            int carried = 0;
            for (int i = 0; i < c.artefacts.length; i++) if ((r == null || (r.mask & (1 << i)) == 0) && p.getInventory().containsItem(c.artefacts[i], 1)) carried++;
            String label = c.name + " (" + have + "/" + c.artefacts.length + (carried > 0 ? ", +" + carried + " carried" : "") + (done > 0 ? ", done x" + done : "") + ")";
            choices.add(new Native950ProductionMenu.Choice(label, () -> handIn(p, c)));
        }
        choices.add(new Native950ProductionMenu.Choice("Collection log (" + uniqueCompleted(p) + "/" + all().size() + " completed)", () -> log(p, who)));
        if (menu != null) menu.openChoices(who + "'s collections", choices);
    }
    static void log(Player p, String who) {
        Map<Integer, Native950ArchaeologyState.CollectionRow> state = Native950ArchaeologyState.collections(p);
        for (Collection c : of(who)) {
            Native950ArchaeologyState.CollectionRow r = state.get(c.id);
            StringBuilder missing = new StringBuilder();
            for (int i = 0; i < c.artefacts.length; i++) if (r == null || (r.mask & (1 << i)) == 0) {
                if (missing.length() > 0) missing.append(", ");
                missing.append(Native950Production.name(c.artefacts[i]));
            }
            p.sendMessage(c.name + " (level " + c.level + ", bonus " + c.bonus + " chronotes, completed " + (r == null ? 0 : r.completions) + "): "
                    + (missing.length() == 0 ? "all handed in" : "needs " + missing) + ".");
        }
    }

    // ------------------------------------------------------------------ hand-in
    /**
     * Hands in every carried artefact the collection still lacks; completes it when the last one arrives (the chooser
     * path). BIG8P2: now {@link #contribute} followed by {@link #claim}, the two steps of the retail interface.
     */
    public static boolean handIn(Player p, Collection c) {
        if (p == null || c == null) return false;
        boolean gave = contribute(p, c, -1) > 0;
        if (complete(p, c)) return claim(p, c) || gave;
        return gave;
    }
    /** True when every artefact of the collection has been contributed this round ("Claim" in the interface). */
    public static boolean complete(Player p, Collection c) {
        if(c.id==2659)return Native950ArchaeologyTutorial.stage(p)==70;
        Native950ArchaeologyState.CollectionRow row = Native950ArchaeologyState.collections(p).get(c.id);
        return row != null && row.mask == c.full();
    }
    /**
     * BIG8P2: contributes the carried artefacts the collection still lacks ({@code onlyItem} = one artefact, -1 = all),
     * paying each artefact's base chronotes. Returns the number contributed.
     */
    public static int contribute(Player p, Collection c, int onlyItem) {
        if (p == null || c == null) return 0;
        if(c.id==2659)return (onlyItem==-1||onlyItem==49742)&&Native950ArchaeologyTutorial.contribute(p)?1:0;
        Map<Integer, Native950ArchaeologyState.CollectionRow> state = Native950ArchaeologyState.collections(p);
        Native950ArchaeologyState.CollectionRow row = state.get(c.id);
        if (row == null) { row = new Native950ArchaeologyState.CollectionRow(); state.put(c.id, row); }
        List<Item> given = new ArrayList<>();
        int mask = row.mask; long chronotes = 0;
        for (int i = 0; i < c.artefacts.length; i++) {
            if ((mask & (1 << i)) != 0 || (onlyItem >= 0 && c.artefacts[i] != onlyItem) || !p.getInventory().containsItem(c.artefacts[i], 1)) continue;
            // the same artefact can appear twice in one collection only once; count what is carried
            int alreadyTaken = 0; for (Item g : given) if (g.getId() == c.artefacts[i]) alreadyTaken += g.getAmount();
            if (p.getInventory().getAmountOf(c.artefacts[i]) <= alreadyTaken) continue;
            given.add(new Item(c.artefacts[i], 1)); mask |= 1 << i;
            chronotes += Native950LeagueRelics.chronoteMult(p, Native950Archaeology.chronoteValue(c.artefacts[i]));
        }
        if (given.isEmpty()) {
            if (row.mask != c.full()) p.sendMessage("You are not carrying any restored artefacts that the " + c.name + " collection still needs.");
            return 0;
        }
        Item[] in = given.toArray(new Item[0]), out = chronotes > 0 ? new Item[]{new Item(CHRONOTES, (int) Math.min(Integer.MAX_VALUE, chronotes))} : new Item[0];
        if (!Native950Skilling.canExchange(p, in, out)) { p.sendMessage("You need a free backpack slot for the chronotes."); return 0; }
        if (!Native950Skilling.exchange(p, in, out)) return 0;
        row.mask = mask; Native950ArchaeologyState.storeCollections(p, state);
        p.sendMessage("You hand over " + given.size() + " artefact" + (given.size() == 1 ? "" : "s") + " for the " + c.name + " collection"
                + (chronotes > 0 ? " and receive " + chronotes + " chronotes" : "") + ".");
        if (mask == c.full()) p.sendMessage("The " + c.name + " collection is complete; claim your reward from the collector.");
        return given.size();
    }
    /** BIG8P2: pays the completion bonus and the first-time / recurring rewards of a complete collection, then resets it. */
    public static boolean claim(Player p, Collection c) {
        if (p == null || c == null) return false;
        if(c.id==2659)return Native950ArchaeologyTutorial.claim(p);
        Map<Integer, Native950ArchaeologyState.CollectionRow> state = Native950ArchaeologyState.collections(p);
        Native950ArchaeologyState.CollectionRow row = state.get(c.id);
        if (row == null || row.mask != c.full()) { p.sendMessage("Contribute every artefact of the " + c.name + " collection first."); return false; }
        boolean firstTime = row.completions == 0;
        List<Item> rewards = new ArrayList<>();
        Native950ArchaeologyState.Progress progress = Native950ArchaeologyState.progress(p);
        int tetraNext = progress.tetraNext;
        if (firstTime) tetraNext = add(rewards, c.first, tetraNext);
        tetraNext = add(rewards, c.recurring, tetraNext);
        if (c.bonus > 0) rewards.add(0, new Item(CHRONOTES, Native950LeagueRelics.chronoteMult(p, c.bonus)));
        Item casket = Native950LeagueRelics.ancientCasketReward(p);
        if (casket != null) rewards.add(casket);
        Item[] out = rewards.toArray(new Item[0]);
        if (out.length > 0 && !Native950Skilling.canGiveItems(p, out)) { p.sendMessage("You need more free backpack space for the collector's reward."); return false; }
        if (out.length > 0 && !Native950Skilling.giveItems(p, out)) return false; // exchange() refuses an empty input list
        row.mask = 0; row.completions = Math.min(65535, row.completions + 1);
        Native950ArchaeologyState.storeCollections(p, state);
        if (tetraNext != progress.tetraNext) { progress.tetraNext = tetraNext; Native950ArchaeologyState.store(p, progress); }
        p.sendMessage("<col=00ff00>You have completed the " + c.name + " collection" + (firstTime ? " for the first time" : "")
                + (c.bonus > 0 ? " and receive " + c.bonus + " bonus chronotes" : "") + ". Unique collections completed: " + uniqueCompleted(p) + ".</col>");
        return true;
    }
    private static int add(List<Item> out, int[][] rewards, int tetraNext) {
        List<int[]> pick = new ArrayList<>();
        for (int[] r : rewards) {
            if (r[2] == 1) { pick.add(r); continue; }
            if (r[0] == 0) { out.add(new Item(TETRA_PIECES[tetraNext & 3], r[1])); tetraNext = (tetraNext + 1) & 3; continue; }
            if (Native950CacheItems.definition(r[0]) != null) out.add(new Item(r[0], r[1]));
        }
        if (!pick.isEmpty()) { int[] r = pick.get(Utils.random(pick.size())); if (Native950CacheItems.definition(r[0]) != null) out.add(new Item(r[0], r[1])); }
        return tetraNext;
    }
    /** "Collectors Assemble" counts unique collections completed at least once. */
    public static int uniqueCompleted(Player p) {
        int n = 0;
        Map<Integer,Native950ArchaeologyState.CollectionRow> saved=Native950ArchaeologyState.collections(p);
        for(Collection c:all()){Native950ArchaeologyState.CollectionRow r=saved.get(c.id);if(c.id!=2659&&r!=null&&r.completions>0)n++;}
        return n;
    }
    public static int completions(Player p, String collection) {
        Collection c = byName(collection); if (c == null) return 0;
        Native950ArchaeologyState.CollectionRow r = Native950ArchaeologyState.collections(p).get(c.id);
        return r == null ? 0 : r.completions;
    }

    public static void verifyCacheBindings() {
        List<Collection> list = all();
        if (list.size() != 79) throw new IllegalStateException("Archaeology collections changed: " + list.size());
        for (Collection c : list) for (int id : c.artefacts)
            if (Native950CacheItems.definition(id) == null) throw new IllegalStateException("Collection artefact missing " + c.name + " " + id);
    }
}
