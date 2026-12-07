package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/**
 * BIG8 PASS 2 Archaeology: the retail Research Management window (interface 693, 720x520) at the research notes in the
 * Archaeology Campus (RS3 wiki [[Research]]), replacing the pass-1 chooser.
 *
 * <p>The cache draws it (scripts 14876 onLoad, 14880/14893/14894/14895 lists and detail, 14897 durations, 14902/14905
 * team management; decoded 28 Sep 2026). What it reads, and this class therefore publishes:</p>
 * <ul>
 * <li>Research lists: enum 14093 (9 general expeditions) and 14094 (63 special research) of DB table 90 rows; a row is
 *     listed when its table-90 index (column 0) has its "discovered" bit in varp 9297/9298/11740 (script 14629) and, for
 *     special research, not its "completed" bit in varp 9299/9300/11741 (14630).</li>
 * <li>Qualification varbit 46468 (2 Assistant .. 5 Guildmaster): team size 2-5 (14662), researcher tiers (14670).</li>
 * <li>The team (team 1, varp 9287 = 1): researcher ids in varbits 46618-46622 (14656), researcher unlock varbits
 *     46852 Eduardo, 46853 Katarina, 46854 Dorian, 46855 Alpheus/Eliza, 46856 Anna Jones, 46857 Elissa, 46858 Asgarnia
 *     (14673; the dig-site managers and Tali are achievement checks the port cannot answer - LIVE check).</li>
 * <li>The expedition in flight (slot 1): status 46617 (1 away, 2 report available; 14649/14895), research index 46623,
 *     duration index 46624, the level it left with 46625, client timer slot 46626 (this class uses slot 8, which the
 *     ports never take: their ships use 1-4) whose end minute - 22,000,000 is varbit 16990 (7632).</li>
 * <li>Server-driven selection varps 9284 (list enum), 9285 (row), 9286 (duration index) mirrored into varcs 6757-6759
 *     (14878 on transmit).</li>
 * </ul>
 * <p>Buttons enabled (op 1): general list 71 and special list 77 (slot = enum key, "Select"), durations 191 (slot =
 * duration index 0-5 = 1/2/4/8/12/24 hours), 193 (Research / Terminate / View Report, as 14895 labels it), researcher
 * rows 168/169/170/171/183 (slot = index in tier enums 14496-14500, "Info"), 110 (Assign / Unassign), 64 close.
 * APPROXIMATION: "Terminate" recalls the team with no report and no refund (the wiki says nothing on terminating).</p>
 */
public final class Native950ArchaeologyResearchUi implements Native950ArchaeologyUi.Screen {
    public static final int FACE = 693, CLOSE = 64, GENERAL = 71, SPECIAL = 77, DURATIONS = 191, ACTION = 193, ASSIGN = 110;
    public static final int ENUM_GENERAL = 14093, ENUM_SPECIAL = 14094;
    static final int[] TIER_ROWS = {168, 169, 170, 171, 183}, TIER_ENUMS = {14496, 14497, 14498, 14499, 14500};
    public static final int[] VARPS = {9299, 9300, 11741}, DISCOVERED = {9297, 9298, 11740};
    public static final int VARBIT_RANK = 46468, VARBIT_STATUS = 46617, VARBIT_INDEX = 46623, VARBIT_DURATION = 46624, VARBIT_LEVEL = 46625,
            VARBIT_TIMER = 46626, TIMER_SLOT = 8, VARBIT_TIMER_END = 16990, VARP_TEAM = 9287, VARP_LIST = 9284, VARP_ROW = 9285, VARP_DURATION = 9286;
    static final int[] VARBIT_TEAM = {46618, 46619, 46620, 46621, 46622};
    static final long TIMER_EPOCH_MINUTES = 22_000_000L;
    /** Table-91 DB row -> researcher id (column 0), from the cache dump (the engine's DBRow decoder refuses some rows). */
    static final int[][] RESEARCHER_ROWS = {{2931, 1}, {2932, 2}, {2933, 5}, {2934, 3}, {2935, 4}, {2936, 6}, {2937, 7}, {14674, 8}, {2938, 9}, {2939, 10},
            {2940, 11}, {2941, 12}, {2942, 13}, {2943, 14}, {2944, 15}, {2945, 16}, {2946, 17}, {2947, 18}, {2948, 19}, {2949, 20}, {3713, 21}};
    /** Researcher id -> the plain unlock varbit script 14673 reads. */
    static final int[][] UNLOCK_VARBITS = {{5, 46852}, {3, 46853}, {4, 46854}, {6, 46855}, {7, 46855}, {13, 46856}, {15, 46857}, {14, 46858}};
    /** Special research the port treats as known without studying (Native950ArchaeologyResearch.known). */
    static final Native950ArchaeologyResearchUi INSTANCE = new Native950ArchaeologyResearchUi();
    /** Research rows 2922-2924 (Mysterious Monolith: Existence / Architecture / Symbology): table 90 column 0. */
    static final int[] MONOLITH_INDEX = {38, 39, 40};

    public int face() { return FACE; }
    public int width() { return 720; }
    public int height() { return 520; }
    public int closeComponent() { return CLOSE; }

    /** Per-window selection. */
    static final class Selection { int list = -1, row = -1, duration = 0, researcher = -1; }

    // --------------------------------------------------------------------- cache enums
    private static Object store;
    private static int[] general, special;
    private static int[][] tiers;
    static synchronized void load() {
        if (store == Cache.STORE && general != null) return;
        general = keys(ENUM_GENERAL); special = keys(ENUM_SPECIAL);
        tiers = new int[TIER_ENUMS.length][];
        for (int t = 0; t < TIER_ENUMS.length; t++) tiers[t] = keys(TIER_ENUMS[t]);
        store = Cache.STORE;
    }
    private static int[] keys(int enumId) {
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(enumId);
        if (m == null || m.getValues() == null) throw new IllegalStateException("Research enum " + enumId + " is missing");
        int n = 0; for (Long k : m.getValues().keySet()) n = Math.max(n, k.intValue() + 1);
        int[] out = new int[n]; Arrays.fill(out, -1);
        for (Map.Entry<Long, Object> e : m.getValues().entrySet()) if (e.getValue() instanceof Integer) out[e.getKey().intValue()] = (Integer) e.getValue();
        return out;
    }
    static Native950ArchaeologyResearchData.Research research(int list, int key) {
        load();
        int[] rows = list == 0 ? general : list == 1 ? special : null;
        if (rows == null || key < 0 || key >= rows.length || rows[key] < 0) return null;
        for (Native950ArchaeologyResearchData.Research r : Native950ArchaeologyResearchData.all()) if (r.dbRow == rows[key]) return r;
        return null;
    }
    static int researcherOf(int tier, int key) {
        load();
        if (tier < 0 || tier >= tiers.length || key < 0 || key >= tiers[tier].length) return -1;
        for (int[] rr : RESEARCHER_ROWS) if (rr[0] == tiers[tier][key]) return rr[1];
        return -1;
    }
    static int site(Native950ArchaeologyResearchData.Research r) {
        if (r == null || !r.general) return -1;
        for (int s = 0; s < Native950ArchaeologyResearch.SITES.length; s++) if (r.name.equals(Native950ArchaeologyResearch.SITES[s] + " Dig Site")) return s;
        return -1;
    }

    // --------------------------------------------------------------------- vars
    /** Research indices (table 90 column 0) this player has completed. */
    static Set<Integer> completed(Player p) {
        Set<Integer> out = new TreeSet<>();
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        for (int i = 0; i < 128; i++) if (s.done(i)) out.add(i);
        for (int i = 0; i < MONOLITH_INDEX.length; i++) if ((s.researchEarly & (1 << i)) != 0) out.add(MONOLITH_INDEX[i]);
        return out;
    }
    /** Completed bits (varps 9299/9300/11741): the relic window's energy limit and this window's lists read them. */
    public static void syncCompleted(Player p) {
        int[] v = new int[VARPS.length];
        for (int idx : completed(p)) if (idx >= 0 && idx < 32 * VARPS.length) v[idx / 32] |= 1 << (idx % 32);
        for (int i = 0; i < VARPS.length; i++) Native950ArchaeologyUi.varp(p, VARPS[i], v[i]);
    }
    /** Every var the window reads (safe any time; the journal's research tab reads the same ones). */
    public static void sync(Player p) {
        if (p == null || !p.isNative950()) return;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        int rank = Native950ArchaeologyGuild.rank(p), level = p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY);
        Native950ArchaeologyTutorial.sync(p);
        int[] d = new int[DISCOVERED.length];
        for (Native950ArchaeologyResearchData.Research r : Native950ArchaeologyResearchData.all()) {
            boolean known = r.general ? rank >= Native950ArchaeologyState.ASSISTANT
                    : s.discovered(r.index) || s.done(r.index) || Native950ArchaeologyResearch.known(p, s, r, rank);
            if (known && r.index >= 0 && r.index < 32 * d.length) d[r.index / 32] |= 1 << (r.index % 32);
        }
        for (int i = 0; i < d.length; i++) Native950ArchaeologyUi.varp(p, DISCOVERED[i], d[i]);
        syncCompleted(p);
        Native950ArchaeologyUi.varp(p, VARP_TEAM, 1);
        List<Native950ArchaeologyResearchData.Researcher> team = Native950ArchaeologyResearch.team(p);
        for (int i = 0; i < VARBIT_TEAM.length; i++) Native950ArchaeologyUi.varbit(p, VARBIT_TEAM[i], i < team.size() ? team.get(i).id : 0);
        for (int[] u : UNLOCK_VARBITS) {
            Native950ArchaeologyResearchData.Researcher r = Native950ArchaeologyResearchData.researcher(u[0]);
            boolean open = r != null && (r.recruitItem < 0 || (s.researchers & (1 << r.id)) != 0);
            if (u[0] == 7) continue; // Eliza shares Alpheus's varbit
            Native950ArchaeologyUi.varbit(p, u[1], open ? 1 : 0);
        }
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        boolean away = Native950ArchaeologyResearch.busy(f);
        int index = -1, duration = 0;
        if (away && f.researchIndex >= 0) index = f.researchIndex;
        else if (away && f.researchSite >= 0) {
            Native950ArchaeologyResearchData.Research g = Native950ArchaeologyResearchData.general(Native950ArchaeologyResearch.SITES[f.researchSite]);
            index = g == null ? -1 : g.index;
            duration = Math.max(0, Arrays.binarySearch(Native950ArchaeologyResearch.HOURS, f.researchHours));
        }
        Native950ArchaeologyUi.varbit(p, VARBIT_STATUS, !away ? 0 : f.researchEnd <= System.currentTimeMillis() ? 2 : 1);
        Native950ArchaeologyUi.varbit(p, VARBIT_INDEX, Math.max(0, index));
        Native950ArchaeologyUi.varbit(p, VARBIT_DURATION, duration);
        Native950ArchaeologyUi.varbit(p, VARBIT_LEVEL, away ? f.researchTeam : 0);
        Native950ArchaeologyUi.varbit(p, VARBIT_TIMER, away ? TIMER_SLOT : 0);
        Native950ArchaeologyUi.varbit(p, VARBIT_TIMER_END, away ? (int) Math.min(0x7fffff, Math.max(0, f.researchEnd / 60_000L - TIMER_EPOCH_MINUTES)) : 0);
    }

    public void publish(Player p, Native950ArchaeologyUi.View v) {
        load();
        sync(p);
        Selection sel = selection(v);
        Native950ArchaeologyUi.varp(p, VARP_LIST, sel.list == 0 ? ENUM_GENERAL : sel.list == 1 ? ENUM_SPECIAL : -1);
        Native950ArchaeologyUi.varp(p, VARP_ROW, sel.row);
        Native950ArchaeologyUi.varp(p, VARP_DURATION, sel.duration);
        v.write(Native950Packets.interfaceEvents(FACE, GENERAL, 0, general.length - 1, 2));
        v.write(Native950Packets.interfaceEvents(FACE, SPECIAL, 0, special.length - 1, 2));
        v.write(Native950Packets.interfaceEvents(FACE, DURATIONS, 0, Native950ArchaeologyResearch.HOURS.length - 1, 2));
        v.write(Native950Packets.interfaceEvents(FACE, ACTION, -1, -1, 2));
        v.write(Native950Packets.interfaceEvents(FACE, ASSIGN, -1, -1, 2));
        for (int t = 0; t < TIER_ROWS.length; t++) v.write(Native950Packets.interfaceEvents(FACE, TIER_ROWS[t], 0, tiers[t].length - 1, 2));
    }
    static Selection selection(Native950ArchaeologyUi.View v) {
        if (!(v.data instanceof Selection)) v.data = new Selection();
        return (Selection) v.data;
    }

    /** Research notes "Manage": the retail window; false (caller falls back to the chooser) when the client is not live. */
    public static boolean open(Player p) {
        Native950ArchaeologyUi.View before = Native950ArchaeologyUi.view(p);
        boolean ok = Native950ArchaeologyUi.open(p, INSTANCE);
        Native950ArchaeologyUi.View v = Native950ArchaeologyUi.view(p);
        if (ok && v != null && v != before) {
            Selection sel = selection(v);
            Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
            if (Native950ArchaeologyResearch.busy(f)) { // show the expedition in flight
                int idx = f.researchIndex;
                if (idx < 0 && f.researchSite >= 0) { Native950ArchaeologyResearchData.Research g = Native950ArchaeologyResearchData.general(Native950ArchaeologyResearch.SITES[f.researchSite]); idx = g == null ? -1 : g.index; }
                locate(sel, idx);
            }
            INSTANCE.publish(p, v);
        }
        return ok;
    }
    static void locate(Selection sel, int index) {
        load();
        for (int list = 0; list < 2; list++) {
            int[] rows = list == 0 ? general : special;
            for (int k = 0; k < rows.length; k++) { Native950ArchaeologyResearchData.Research r = research(list, k); if (r != null && r.index == index) { sel.list = list; sel.row = k; return; } }
        }
    }

    // --------------------------------------------------------------------- buttons
    public boolean button(Player p, Native950ArchaeologyUi.View v, Native950Actions.InterfaceAction a) {
        Selection sel = selection(v);
        int c = a.componentId(), slot = a.slot();
        if (c == GENERAL || c == SPECIAL) {
            int list = c == GENERAL ? 0 : 1;
            if (research(list, slot) != null) { sel.list = list; sel.row = slot; }
        } else if (c == DURATIONS) {
            if (slot >= 0 && slot < Native950ArchaeologyResearch.HOURS.length) sel.duration = slot;
        } else if (c == ACTION) {
            action(p, sel);
        } else if (c == ASSIGN) {
            assign(p, sel.researcher);
        } else {
            for (int t = 0; t < TIER_ROWS.length; t++) if (c == TIER_ROWS[t]) { int id = researcherOf(t, slot); if (id > 0) sel.researcher = id; }
        }
        Native950ArchaeologyUi.refresh(p, FACE);
        return true;
    }
    /** The detail button: Research (nothing away), Terminate (away), View Report (back). */
    static boolean action(Player p, Selection sel) {
        Native950ArchaeologyState.Field f = Native950ArchaeologyState.field(p);
        if (Native950ArchaeologyResearch.busy(f)) {
            if (f.researchEnd <= System.currentTimeMillis()) return Native950ArchaeologyResearch.collect(p);
            return Native950ArchaeologyResearch.terminate(p);
        }
        Native950ArchaeologyResearchData.Research r = research(sel.list, sel.row);
        if (r == null) { p.sendMessage("Select potential research from the lists on the left first."); return false; }
        if (p.getSkills().getLevelForXp(Skills.ARCHAEOLOGY) < r.level) { p.sendMessage("You need an Archaeology level of " + r.level + " to research that."); return false; }
        if (r.general) return Native950ArchaeologyResearch.startGeneral(p, site(r), Native950ArchaeologyResearch.HOURS[Math.max(0, Math.min(Native950ArchaeologyResearch.HOURS.length - 1, sel.duration))]);
        return Native950ArchaeologyResearch.startResearch(p, r);
    }
    /** Assign / Unassign the researcher selected in the team management panel (recruiting an artefact researcher first). */
    static boolean assign(Player p, int id) {
        Native950ArchaeologyResearchData.Researcher r = Native950ArchaeologyResearchData.researcher(id);
        if (r == null) { p.sendMessage("Select a researcher from the list on the left first."); return false; }
        for (Native950ArchaeologyResearchData.Researcher t : Native950ArchaeologyResearch.team(p)) if (t.id == id) return Native950ArchaeologyResearch.removeFromTeam(p, id);
        if (!Native950ArchaeologyResearchData.unlocked(p, r) && r.recruitItem >= 0 && Native950ArchaeologyResearchData.eligible(p, r)) Native950ArchaeologyResearch.recruit(p, r);
        if (!Native950ArchaeologyResearchData.unlocked(p, r)) { p.sendMessage(r.name + " cannot join your team yet" + (r.requirement.isEmpty() ? "." : " (" + r.requirement + ").")); return false; }
        return Native950ArchaeologyResearch.addToTeam(p, id);
    }
}
