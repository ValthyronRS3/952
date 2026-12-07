package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;

/**
 * BIG8 PASS 2 Archaeology: the retail collection interface (656, the same collection window the boss log uses) for the
 * collectors' "Archaeology collection" option (RS3 wiki [[Collections]]: "the interface used to hand-in artefacts").
 *
 * <p>Decoded from the 950 cache (28 Sep 2026): varp 9212 is the collector's DB row (table 83, column 7 = its
 * collections), varp 9213 the selected collection; script 14772 lists the collections and 14773 draws the selected one
 * from table 84 (column 4 name, column 13 artefacts in slot order). Each artefact's "contributed" flag is its own varbit
 * (script 14499 and one callee per collection, extracted into {@code archaeology/collections-ui-950.tsv}); when every
 * flag is set the button reads "Claim" instead of "Contribute All" (script 14501). Artefact slots are 656:20 children
 * (op 2 "Contribute", op 10 "Examine"), the collection list is 656:31, the Contribute All / Claim button 656:22-25,
 * close 656:27.</p>
 *
 * <p>Model (unchanged from pass 1, see {@link Native950ArchaeologyCollections}): contributing pays the artefact's base
 * chronotes at once; "Claim" pays the completion bonus and the first-time / recurring rewards and resets the collection.
 * Museum - Training Weapons (row 2659) has no per-artefact varbit in this cache (its state is tutorial varbit 46463), so
 * it cannot show as contributed here.</p>
 */
public final class Native950ArchaeologyCollectionsUi implements Native950ArchaeologyUi.Screen {
    public static final int FACE = 656, LIST = 31, SLOTS = 20, CLOSE = 27, VARP_COLLECTOR = 9212, VARP_SELECTED = 9213;
    static final int[] BUTTONS = {22, 23, 24, 25};
    static final Native950ArchaeologyCollectionsUi INSTANCE = new Native950ArchaeologyCollectionsUi();

    public int face() { return FACE; }
    public int width() { return 650; }
    public int height() { return 450; }
    public int closeComponent() { return CLOSE; }
    public int host() { return 731; }
    public int wrapper() { return 729; }

    // --------------------------------------------------------------------- data
    static final class Row { int row; int[] items; final Map<Integer, Integer> varbits = new HashMap<>(); String name; }
    private static Map<Integer, int[]> collectors;
    static Map<Integer, Row> rows;
    static synchronized void load() {
        if (rows != null) return;
        Map<Integer, int[]> c = new LinkedHashMap<>(); Map<Integer, Row> r = new HashMap<>();
        try (BufferedReader in = new BufferedReader(Native950ArchaeologyAssets.reader("archaeology/collections-ui-950.tsv"))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] f = line.split("\t", -1);
                if (f[0].equals("C")) c.put(Integer.parseInt(f[1]), ints(f[2]));
                else if (f[0].equals("A")) { Row x = r.computeIfAbsent(Integer.parseInt(f[1]), k -> new Row()); x.row = Integer.parseInt(f[1]); x.items = ints(f[4]); x.name = f[5]; }
                else if (f[0].equals("V")) r.computeIfAbsent(Integer.parseInt(f[1]), k -> new Row()).varbits.put(Integer.parseInt(f[2]), Integer.parseInt(f[3]));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        collectors = c; rows = r;
    }
    private static int[] ints(String s) { String[] p = s.split(";"); int[] o = new int[p.length]; for (int i = 0; i < p.length; i++) o[i] = Integer.parseInt(p[i].trim()); return o; }

    /** The collector DB row (table 83) whose collections are exactly this collector's pass-1 collections. */
    static int collectorRow(String collector) {
        load();
        Set<Integer> mine = new HashSet<>();
        for (Native950ArchaeologyCollections.Collection c : Native950ArchaeologyCollections.of(collector)) mine.add(c.id);
        if (mine.isEmpty()) return -1;
        // Velucia keeps her Museum collections in row 2786 and Training Weapons in its own row 2768: take the row
        // that holds the most of this collector's collections and nothing of anyone else's.
        int best = -1, bestSize = 0;
        for (Map.Entry<Integer, int[]> e : collectors.entrySet()) {
            boolean all = true; for (int v : e.getValue()) all &= mine.contains(v);
            if (all && e.getValue().length > bestSize) { best = e.getKey(); bestSize = e.getValue().length; }
        }
        return best;
    }
    static int[] collections(int collectorRow) { load(); int[] v = collectors.get(collectorRow); return v == null ? new int[0] : v; }
    static Native950ArchaeologyCollections.Collection collection(int row) {
        for (Native950ArchaeologyCollections.Collection c : Native950ArchaeologyCollections.all()) if (c.id == row) return c;
        return null;
    }
    /** Slot i of the artefact grid (table 84 column 13 order) -> restored artefact. */
    static int item(int row, int slot) { load(); Row r = rows.get(row); return r == null || slot < 0 || slot >= r.items.length ? -1 : r.items[slot]; }

    // --------------------------------------------------------------------- vars
    /** Sends every artefact flag of every collection of this collector (1 = contributed this round). */
    static void sync(Player p, int collectorRow) {
        load();
        Map<Integer, Native950ArchaeologyState.CollectionRow> state = Native950ArchaeologyState.collections(p);
        for (int row : collections(collectorRow)) {
            Row r = rows.get(row); Native950ArchaeologyCollections.Collection c = collection(row);
            if (r == null || c == null) continue;
            Native950ArchaeologyState.CollectionRow s = state.get(row);
            for (int i = 0; i < c.artefacts.length; i++) {
                Integer varbit = r.varbits.get(c.artefacts[i]);
                if (varbit != null) Native950ArchaeologyUi.varbit(p, varbit, s != null && (s.mask & (1 << i)) != 0 ? 1 : 0);
            }
        }
    }
    public void publish(Player p, Native950ArchaeologyUi.View v) {
        int collector = v.tab, n = collections(collector).length;
        sync(p, collector);
        if (collector == 2768) Native950ArchaeologyTutorial.sync(p); // Training Weapons draws Claim from tutorial varbit 46463
        Native950ArchaeologyUi.varp(p, VARP_COLLECTOR, collector);
        Native950ArchaeologyUi.varp(p, VARP_SELECTED, Math.max(0, Math.min(n - 1, v.selected)));
        v.write(Native950Packets.interfaceEvents(FACE, LIST, 0, Math.max(0, n - 1), 2));
        v.write(Native950Packets.interfaceEvents(FACE, SLOTS, 0, 15, 2 | 4 | 1024));
        for (int c : BUTTONS) v.write(Native950Packets.interfaceEvents(FACE, c, -1, -1, 2));
        v.write(Native950Packets.runClientScript(14772, 1));
    }

    /** Opens the collector's collections; false when this collector has no bound row (the chooser stays). */
    static boolean openTraining(Player p){return Native950ArchaeologyUi.open(p,new Opening(2768));}
    public static boolean open(Player p, String collector) {
        int row = collectorRow(collector);
        if (row < 0 || !Native950ArchaeologyUi.live(p)) return false;
        Native950ArchaeologyUi.close(p);
        Native950ArchaeologyUi.View before = Native950ArchaeologyUi.view(p);
        // the collector row rides in View.tab and the selected collection in View.selected
        if (!Native950ArchaeologyUi.open(p, new Opening(row))) return false;
        return Native950ArchaeologyUi.view(p) != before;
    }
    /** A one-shot screen wrapper that seeds the view with the collector row before the first publish. */
    private static final class Opening implements Native950ArchaeologyUi.Screen {
        final int row; Opening(int row) { this.row = row; }
        public int face() { return FACE; } public int width() { return 650; } public int height() { return 450; }
        public int closeComponent() { return CLOSE; } public int host() { return 731; } public int wrapper() { return 729; }
        public void publish(Player p, Native950ArchaeologyUi.View v) { if (v.selected < 0) { v.tab = row; v.selected = 0; } INSTANCE.publish(p, v); }
        public boolean button(Player p, Native950ArchaeologyUi.View v, Native950Actions.InterfaceAction a) { return INSTANCE.button(p, v, a); }
    }

    // --------------------------------------------------------------------- buttons
    public boolean button(Player p, Native950ArchaeologyUi.View v, Native950Actions.InterfaceAction a) {
        int[] list = collections(v.tab);
        if (a.componentId() == LIST) {
            if (a.slot() >= 0 && a.slot() < list.length) { v.selected = a.slot(); Native950ArchaeologyUi.varp(p, VARP_SELECTED, v.selected); v.write(Native950Packets.runClientScript(14772, 1)); }
            return true;
        }
        if (v.selected < 0 || v.selected >= list.length) return true;
        Native950ArchaeologyCollections.Collection c = collection(list[v.selected]);
        if (c == null) return true;
        if (a.componentId() == SLOTS) {
            int item = item(c.id, a.slot());
            if (item < 0 || a.itemId() != -1 && a.itemId() != item) return true;
            if (a.option() == 10) { p.sendMessage(Native950Production.name(item) + ": " + Native950Archaeology.chronoteValue(item) + " chronotes to a collector."); return true; }
            if (a.option() == 2) { Native950ArchaeologyCollections.contribute(p, c, item); refresh(p, v); }
            return true;
        }
        for (int b : BUTTONS) if (a.componentId() == b) {
            if (Native950ArchaeologyCollections.complete(p, c)) Native950ArchaeologyCollections.claim(p, c);
            else Native950ArchaeologyCollections.contribute(p, c, -1);
            refresh(p, v);
            return true;
        }
        return true;
    }
    static void refresh(Player p, Native950ArchaeologyUi.View v) { sync(p, v.tab); v.write(Native950Packets.runClientScript(14772, 1)); }
}
