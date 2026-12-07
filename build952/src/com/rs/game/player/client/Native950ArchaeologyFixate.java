package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRow;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;

/**
 * RS3 Wiki Fixate and Fixate charge token (revisions 36942857/37186774).
 * Cache enum6740 row206 = struct43909. CS14969/14971/14975 read varp9563 (tokens),
 * varbit47447 (daily uses), varbit47450 (artefact table89 index). CS14974 reads
 * outfit varp6621=33; CS2759 reads ownership bits47015..47019. A native choice
 * standalone selector and confirmation select the artefact; the spellbook supplies the target cursor and tooltip.
 */
public final class Native950ArchaeologyFixate {
    public static final int SPELL = 43909, ROW = 206, TOKEN = 50684, MAX_TOKENS = 50;
    static final int TOKENS_VARP = 9563, USES_VARBIT = 47447, TARGET_VARBIT = 47450, OUTFIT_VARP = 6621;
    // Progress.flags: 0..4 ownership; 8..15 hat teleport; 16..19 Hands of Glory; 24..28 qualifications.
    private static final int OWNED_SHIFT = 0, OWNED_MASK = 31 << OWNED_SHIFT;
    private static final Map<Channel, Boolean> SESSIONS = Collections.synchronizedMap(new WeakHashMap<Channel, Boolean>());
    private static Map<Integer, Integer> indexes = Collections.emptyMap(); // 952: never null when verify() is refused
    private static Object verified;
    private Native950ArchaeologyFixate() { }

    static synchronized void verify() {
        if (verified == Cache.STORE && verified != null) return;
        if (!Cache.isFlatReadOnly() || RS3ClientScriptMap.getMap(6740).getIntValue(ROW) != SPELL)
            throw new IllegalStateException("Fixate spell row differs from the paired 950 cache");
        Native950ItemCatalog.Entry e = Native950CacheItems.entry(TOKEN);
        if (e == null || !"Fixate charge token".equals(e.name) || !"Redeem".equals(e.option(1)) || !"Redeem all".equals(e.option(3)))
            throw new IllegalStateException("Fixate charge token differs from the paired cache");
        Map<Integer, Integer> out = new HashMap<>();
        try (BufferedReader in = new BufferedReader(Native950ArchaeologyAssets.reader("archaeology/fixate-artefacts-950.tsv"))) {
            for (String line; (line = in.readLine()) != null;) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] c = line.split("\t");
                int index = Integer.parseInt(c[0]), damaged = Integer.parseInt(c[1]), restored = Integer.parseInt(c[2]);
                DBRow row = DBRow.getDBRow(Integer.parseInt(c[3]));
                if (row.data == null || row.data.length <= 6 || row.data[0] == null || row.data[5] == null || row.data[6] == null
                        || !Integer.valueOf(index).equals(row.data[0][0]) || !Integer.valueOf(damaged).equals(row.data[5][0])
                        || !Integer.valueOf(restored).equals(row.data[6][0]) || out.put(damaged, index) != null)
                    throw new IllegalStateException("Changed Fixate artefact row: " + c[3]);
            }
        } catch (IOException e1) { throw new IllegalStateException(e1); }
        if (out.size() < 200) throw new IllegalStateException("Incomplete Fixate artefact map");
        for (int[] pin : new int[][]{{47447,9241},{47450,9449},{47015,9367},{47016,9367},{47017,9367},{47018,9367},{47019,9367}}) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(pin[0]);
            if (d == null || d.varDomain != 0 || d.baseVar != pin[1]) throw new IllegalStateException("Changed Fixate varbit: " + pin[0]);
        }
        indexes = Collections.unmodifiableMap(out); verified = Cache.STORE;
    }
    public static Native950ItemCatalog.Entry tokenEntry() { verify(); return Native950CacheItems.entry(TOKEN); }
    static boolean owns(Player p, int id) {
        return p.getInventory().containsItem(id, 1) || p.getBank().containsItem(id, 1)
                || p.getEquipment().getItems().containsOne(new Item(id, 1));
    }
    static int ownedMask(Player p, Native950ArchaeologyState.Progress s) {
        int mask = (s.flags >>> OWNED_SHIFT) & 31;
        for (int i = 0; i < 5; i++) if (owns(p, Native950ArchaeologyBoosts.MASTER[i])) mask |= 1 << i;
        if (mask != ((s.flags >>> OWNED_SHIFT) & 31)) {
            s.flags = (s.flags & ~OWNED_MASK) | (mask << OWNED_SHIFT); Native950ArchaeologyState.store(p, s);
        }
        return mask;
    }
    static int today() { return (int) Math.floorDiv(System.currentTimeMillis(), 86400000L); }
    /** Soft daily reset: once on a new connection, never while standing online across midnight. */
    static void login(Player p) {
        if (!Native950ArchaeologyFixateUi.validProgress(Native950FeatureState.stored(p).get(80))) return;
        Channel channel = p.getRealChannel();
        if (channel == null || SESSIONS.put(channel, Boolean.TRUE) != null) return;
        resetDay(p, today());
    }
    static void resetDay(Player p, int day) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (day > s.fixateDay) { s.fixateDay = day; s.fixateUses = 0; Native950ArchaeologyState.store(p, s); }
    }
    static int daily(Player p, Native950ArchaeologyState.Progress s) { return ownedMask(p, s) == 31 ? Math.max(0, 3 - s.fixateUses) : 0; }
    public static int charges(Player p) {
        if (!Native950ArchaeologyFixateUi.validProgress(Native950FeatureState.stored(p).get(80))) return 0;
        login(p); Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        return s.fixateCharges + daily(p, s);
    }
    static boolean visible(Player p) { return Native950ArchaeologyState.progress(p).fixateCharges > 0 || Native950ArchaeologyBoosts.fullMaster(p); }
    public static void sync(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null || !p.getRealChannel().isActive()) return;
        // Cache-free protocol/unit sessions cannot render a spellbook. Keep the ordinary tick seam inert there.
        if (!Cache.isFlatReadOnly()) return;
        if (!Native950ArchaeologyFixateUi.validProgress(Native950FeatureState.stored(p).get(80))) return;
        verify(); login(p);
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        int owned = ownedMask(p, s);
        Native950ArchaeologyUi.varp(p, TOKENS_VARP, s.fixateCharges);
        Native950ArchaeologyUi.varbit(p, USES_VARBIT, s.fixateUses);
        Integer index = indexes.get(s.fixateArtefact);
        Native950ArchaeologyUi.varbit(p, TARGET_VARBIT, index == null ? 0 : index);
        for (int i = 0; i < 5; i++) Native950ArchaeologyUi.varbit(p, 47015 + i, (owned >>> i) & 1);
        if (Native950ArchaeologyBoosts.fullMaster(p)) Native950ArchaeologyUi.varp(p, OUTFIT_VARP, 33);
        else if (p.getVarsManager().getValue(OUTFIT_VARP) == 33) Native950ArchaeologyUi.varp(p, OUTFIT_VARP, 0);
    }
    static boolean handlesItem(int id, String option) { return id == TOKEN && ("Redeem".equals(option) || "Redeem all".equals(option)); }
    static boolean redeem(Player p, int slot, String option) {
        if (!live(p)) return false;
        verify(); login(p);
        Item item = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (item == null || item.getId() != TOKEN) return false;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        boolean uncapped = Native950LeagueRelics.antiquarian(p) && Native950LeagueRelics.effect(p, 61596);
        int amount = uncapped ? ("Redeem all".equals(option) ? item.getAmount() : 1)
                : Math.min(MAX_TOKENS - s.fixateCharges, "Redeem all".equals(option) ? item.getAmount() : 1);
        if (!uncapped && amount <= 0) { p.sendMessage("You already have the maximum of 50 stored Fixate charges."); return true; }
        if (!Native950Skilling.exchangeSlot(p, slot, TOKEN, amount, new Item[0])) return false;
        s.fixateCharges += amount; Native950ArchaeologyState.store(p, s); sync(p);
        p.sendMessage("You add " + amount + " Fixate charge" + (amount == 1 ? "" : "s") + "."); return true;
    }
    static boolean live(Player p) { return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked() && !p.closeInterfaceLocked && p.getNextWorldTile() == null; }
    static boolean source(Player p, int face, int grid, int row) {
        return row == ROW && grid == 1 && Native950SpellTargets.isSpellSource((face << 16) | grid) && Native950SpellTargets.mounted(p, face);
    }
    static void arm(Player p, int face, int grid) {
        if (grid != 1 || !Native950SpellTargets.isSpellSource((face << 16) | grid)) return;
        verify(); sync(p);
        p.getRealChannel().write(Native950Packets.interfaceEvents(face, grid, ROW, ROW, 2 | 4 | Native950SpellTargets.OBJECT));
    }
    /** Native right-click Clear; selecting a target is owned by the client target cursor. */
    static boolean click(Player p, int face, int grid, int row, int structure, int option) {
        if (structure != SPELL) return false;
        if (!live(p) || !source(p, face, grid, row)) return true;
        if (option == 2) { Native950ArchaeologyFixateUi.openClear(p,()->p.getControlerManager().processButtonClick(face,grid,row,-1,PacketRepository.ACTION_BUTTON2_PACKET)); return true; }
        if (!p.getControlerManager().processButtonClick(face,grid,row,-1,PacketRepository.ACTION_BUTTON1_PACKET)) return true;
        if (!visible(p) || charges(p) <= 0) Native950ArchaeologyFixateUi.noEnergy(p);
        else p.sendMessage("Cast Fixate on an excavation hotspot, then choose an artefact.");
        return true;
    }
    static void clear(Player p) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        s.fixateArtefact = -1; Native950ArchaeologyState.store(p, s); sync(p);
        p.sendMessage("You clear your current fixation.");
    }
    /** Consumes only Fixate-origin frames, including stale/forged targets. */
    static boolean target(Player p, Native950Actions.ItemOnObjectAction a) {
        if (!Native950SpellTargets.isSpellSource(a.sourceHash()) || a.sourceSlot() != ROW) return false;
        int face = a.sourceHash() >>> 16;
        if (!live(p) || !source(p, face, 1, ROW) || a.sourceItemId() != -1) return true;
        WorldObject o = World.getObjectWithId(new WorldTile(a.x(), a.y(), p.getPlane()), a.objectId());
        Native950ArchaeologyData.Hotspot site = o == null ? null : Native950Archaeology.hotspot(o);
        if (!targetAllowed(p,o,site)) return true;
        Native950ArchaeologyFixateUi.open(p,o,()->p.getControlerManager().processButtonClick(face,1,ROW,-1,PacketRepository.ACTION_BUTTON1_PACKET));
        return true;
    }
    static boolean targetAllowed(Player p, WorldObject o, Native950ArchaeologyData.Hotspot site) {
        if (!live(p) || o == null || site == null || !Native950Mining.current(o) || o.getPlane() != p.getPlane()
                || Math.abs(o.getX() - p.getX()) > Native950SpellTargets.RANGE || Math.abs(o.getY() - p.getY()) > Native950SpellTargets.RANGE) {
            if (p != null) p.sendMessage("Cast Fixate on a nearby excavation hotspot. It does not work on material caches.");
            return false;
        }
        if (!visible(p) || charges(p) <= 0) { Native950ArchaeologyFixateUi.noEnergy(p); return false; }
        return true;
    }
    static boolean choose(Player p, WorldObject o, int artefact) {
        Native950ArchaeologyData.Hotspot site = o == null ? null : Native950Archaeology.hotspot(o);
        if (!targetAllowed(p, o, site) || !contains(site.artefacts, artefact)) return false;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (daily(p, s) > 0) s.fixateUses++; else if (s.fixateCharges > 0) s.fixateCharges--; else return false;
        s.fixateArtefact = artefact; Native950ArchaeologyState.store(p, s); sync(p);
        p.sendMessage("Your next discovery at this hotspot will be " + Native950Production.name(artefact) + "."); return true;
    }
    private static boolean contains(int[] ids, int id) { for (int i : ids) if (i == id) return true; return false; }
    static int preferred(Player p, Native950ArchaeologyData.Hotspot site) {
        int chosen = Native950ArchaeologyState.progress(p).fixateArtefact;
        return chosen > 0 && contains(site.artefacts, chosen) ? chosen : -1;
    }
    /** Called only after the discovered artefact reaches the player; a failed payout keeps the fixation. */
    static void discovered(Player p, int artefact) {
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        if (s.fixateArtefact != artefact) return;
        s.fixateArtefact = -1; Native950ArchaeologyState.store(p, s); sync(p);
    }
}
