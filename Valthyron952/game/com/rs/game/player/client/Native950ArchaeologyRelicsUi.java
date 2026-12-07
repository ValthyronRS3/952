package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRow;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/**
 * BIG8 PASS 2 Archaeology: the retail Relic Powers window (interface 691, 800x450) at the mysterious monolith and,
 * with an Archaeology cape, at a bank (RS3 wiki [[Relic powers]]: "Wearing the Archaeology cape or the Archaeology
 * master cape allows the player to modify their relic powers at banks").
 *
 * <p>The cache draws it (scripts 14847/14849 and their callees, decoded 28 Sep 2026): enum 14090 lists the 33 powers
 * as DB rows of table 94 (column 0 relic id, 1 name, 2 description, 5 monolith energy, 9 relic item); unlocked powers
 * are bit {@code relic id} of varp 9312 (ids 0-31) / 11743 (32-63) (script 14603); loadout L slot S (1-3) is varbit
 * 57207 + 4L + (S-1) holding the relic id, 0 = empty (14614/19772); the active loadout is varbit 57205 (19819/19820);
 * the loadout being viewed is varp 12086 (the tabs' own script 19821 sets it client-side). The energy limit is computed
 * by script 14620: 150, +100/+150/+100 when research rows 2922/2923/2924 (table 90 column 0 = 38/39/40) have their bit
 * in varp 9299/9300/11741 (script 14630), +150 when Mysterious City's varbit 48164 reads 6 (script 14584).</p>
 *
 * <p>Buttons enabled (op 1): tabs 17/20/23/26 (view loadout), slots 35/130/131 (select that slot), list 65 slots 0-32
 * (select a power, enum key), 71 (Harness Power / Unharness Power, the label script 14856 chooses exactly as
 * {@link #harnessLabel}), 193/194 (Activate Loadout), 88 close. APPROXIMATION: the unharness confirmation popup (73/75)
 * is not shown; the click unharnesses straight away. Loadout tabs beyond the player's loadout count are hidden.</p>
 */
public final class Native950ArchaeologyRelicsUi implements Native950ArchaeologyUi.Screen {
    public static final int FACE = 691, CLOSE = 88, LIST = 65, HARNESS = 71, ACTIVATE = 194, ACTIVATE_FRAME = 193;
    static final int[] TABS = {17, 20, 23, 26}, TAB_TEXT = {19, 22, 25, 27}, SLOTS = {35, 130, 131};
    public static final int VARP_UNLOCKED_LO = 9312, VARP_UNLOCKED_HI = 11743, VARP_VIEWED = 12086, VARBIT_ACTIVE = 57205, VARBIT_SLOT = 57207;
    public static final int[] VARP_RESEARCH = {9299, 9300, 11741};
    public static final int VARBIT_MYSTERIOUS_CITY = 48164, ENUM = 14090;
    static final Native950ArchaeologyRelicsUi INSTANCE = new Native950ArchaeologyRelicsUi();

    public int face() { return FACE; }
    public int width() { return 800; }
    public int height() { return 450; }
    public int closeComponent() { return CLOSE; }

    // ----------------------------------------------------------------- cache rows
    private static Object store;
    private static int[] keyToIndex, indexToId, idToIndex;
    /** Builds enum key -> pass-1 power index and power index <-> cache relic id, joined on the relic item (column 9). */
    static synchronized void load() {
        if (store == Cache.STORE && keyToIndex != null) return;
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(ENUM);
        int n = Native950ArchaeologyRelics.POWERS.size();
        int[] k2i = new int[64], i2id = new int[n], id2i = new int[64];
        Arrays.fill(k2i, -1); Arrays.fill(i2id, -1); Arrays.fill(id2i, -1);
        for (Map.Entry<Long, Object> e : m.getValues().entrySet()) {
            if (!(e.getValue() instanceof Integer) || e.getKey() < 0 || e.getKey() >= 64) continue;
            DBRow row = DBRow.getDBRow((Integer) e.getValue());
            if (row == null || row.data == null || row.data.length < 10 || row.data[0] == null || row.data[9] == null) continue;
            int id = (Integer) row.data[0][0], item = (Integer) row.data[9][0];
            Native950ArchaeologyRelics.Power power = Native950ArchaeologyRelics.byRelic(item);
            if (power == null || id < 0 || id >= 64) continue;
            k2i[e.getKey().intValue()] = power.index; i2id[power.index] = id; id2i[id] = power.index;
            if (row.data[5] != null && (Integer) row.data[5][0] != power.energy) throw new IllegalStateException("Relic energy changed: " + power.name);
        }
        for (int i = 0; i < n; i++) if (i2id[i] < 0) throw new IllegalStateException("Relic missing from enum 14090: " + Native950ArchaeologyRelics.POWERS.get(i).name);
        keyToIndex = k2i; indexToId = i2id; idToIndex = id2i; store = Cache.STORE;
    }
    /** Cache relic id (table 94 column 0) of a pass-1 power index. */
    public static int relicId(int index) { load(); return index < 0 || index >= indexToId.length ? 0 : indexToId[index]; }
    public static int indexOfRelicId(int id) { load(); return id <= 0 || id >= idToIndex.length ? -1 : idToIndex[id]; }
    public static int indexOfKey(int key) { load(); return key < 0 || key >= keyToIndex.length ? -1 : keyToIndex[key]; }

    /** "Harness Power" / "Unharness Power" / "Unavailable" exactly as script 14856 labels button 71. */
    static String harnessLabel(Player p, int loadout, int index) {
        if (index < 0 || !Native950ArchaeologyRelics.unlocked(p, index)) return "Unavailable";
        for (int v : Native950ArchaeologyState.relics(p).loadouts[loadout]) if (v == index) return "Unharness Power";
        return "Harness Power";
    }

    // --------------------------------------------------------------------- publish
    /** Sends every var the window (and the journal's relic tab) reads. Safe to call any time. */
    public static void sync(Player p) {
        if (p == null || !p.isNative950()) return;
        load();
        Native950ArchaeologyState.Relics r = Native950ArchaeologyState.relics(p);
        int lo = 0, hi = 0;
        for (int i = 0; i < Native950ArchaeologyRelics.POWERS.size(); i++) if ((r.unlocked & (1L << i)) != 0) {
            int id = indexToId[i];
            if (id < 32) lo |= 1 << id; else hi |= 1 << (id - 32);
        }
        Native950ArchaeologyUi.varp(p, VARP_UNLOCKED_LO, lo); Native950ArchaeologyUi.varp(p, VARP_UNLOCKED_HI, hi);
        for (int l = 0; l < 4; l++) for (int s = 0; s < 3; s++) {
            int v = r.loadouts[l][s];
            Native950ArchaeologyUi.varbit(p, VARBIT_SLOT + 4 * l + s, v < 0 ? 0 : indexToId[v]);
        }
        Native950ArchaeologyUi.varbit(p, VARBIT_ACTIVE, r.active);
        Native950ArchaeologyResearchUi.syncCompleted(p);
        // DEVIATION (pass 1): Mysterious City is not ported, its +150 monolith energy is granted at level 120; the
        // window computes the limit itself, so the city's completion varbit mirrors that grant.
        Native950ArchaeologyUi.varbit(p, VARBIT_MYSTERIOUS_CITY, Native950ArchaeologyMysteries.solved(p, Native950ArchaeologyMysteries.MYSTERIOUS_CITY)
                || p.getSkills().getLevel(com.rs.game.player.Skills.ARCHAEOLOGY) >= 120 ? 6 : 0);
    }
    public void publish(Player p, Native950ArchaeologyUi.View v) {
        sync(p);
        Native950ArchaeologyUi.varp(p, VARP_VIEWED, v.tab);
        int loadouts = Native950ArchaeologyRelics.loadouts(p);
        for (int l = 0; l < 4; l++) {
            v.write(Native950Packets.hideInterface(FACE, TABS[l], l >= loadouts));
            v.write(Native950Packets.interfaceEvents(FACE, TABS[l], -1, -1, l < loadouts ? 2 : 0));
        }
        for (int c : SLOTS) v.write(Native950Packets.interfaceEvents(FACE, c, -1, -1, 2));
        v.write(Native950Packets.interfaceEvents(FACE, LIST, 0, 32, 2));
        v.write(Native950Packets.interfaceEvents(FACE, HARNESS, -1, -1, 2));
        v.write(Native950Packets.interfaceEvents(FACE, ACTIVATE, -1, -1, 2));
        v.write(Native950Packets.interfaceEvents(FACE, ACTIVATE_FRAME, -1, -1, 2));
    }

    public static boolean open(Player p) {
        Native950ArchaeologyUi.View before = Native950ArchaeologyUi.view(p);
        boolean ok = Native950ArchaeologyUi.open(p, INSTANCE);
        Native950ArchaeologyUi.View v = Native950ArchaeologyUi.view(p);
        if (ok && v != null && v != before) { v.tab = Native950ArchaeologyState.relics(p).active; Native950ArchaeologyUi.varp(p, VARP_VIEWED, v.tab); }
        return ok;
    }

    // --------------------------------------------------------------------- buttons
    public boolean button(Player p, Native950ArchaeologyUi.View v, Native950Actions.InterfaceAction a) {
        int c = a.componentId();
        for (int l = 0; l < 4; l++) if (c == TABS[l]) {
            if (l < Native950ArchaeologyRelics.loadouts(p)) { v.tab = l; v.selectedSlot = -1; }
            return true;
        }
        for (int s = 0; s < 3; s++) if (c == SLOTS[s]) {
            v.selectedSlot = s;
            int idx = Native950ArchaeologyState.relics(p).loadouts[v.tab][s];
            if (idx >= 0) v.selected = idx;
            return true;
        }
        if (c == LIST) {
            int idx = indexOfKey(a.slot());
            if (idx >= 0) { v.selected = idx; v.selectedSlot = -1; }
            return true;
        }
        if (c == HARNESS) { harness(p, v); Native950ArchaeologyUi.refresh(p, FACE); return true; }
        if (c == ACTIVATE || c == ACTIVATE_FRAME) {
            if (v.tab != Native950ArchaeologyState.relics(p).active) Native950ArchaeologyRelics.activate(p, v.tab);
            Native950ArchaeologyUi.refresh(p, FACE);
            return true;
        }
        return true;
    }
    static void harness(Player p, Native950ArchaeologyUi.View v) {
        int idx = v.selected;
        String label = harnessLabel(p, v.tab, idx);
        if ("Unavailable".equals(label)) { p.sendMessage("Offer the relic at the monolith to unlock that power first."); return; }
        if ("Unharness Power".equals(label)) { Native950ArchaeologyRelics.unharnessFrom(p, idx, v.tab); return; }
        Native950ArchaeologyRelics.harnessInto(p, idx, v.tab, v.selectedSlot);
    }
}
