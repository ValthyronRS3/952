package com.rs.game.player.client;

import com.rs.cache.loaders.DBRow;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofState.Animal;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.io.ByteArrayOutputStream;
import java.util.Map;

/**
 * The obj vars a checked farm animal carries on the 950 client (RS3 keeps its stats in item variables; the client's own
 * scripts read them: 999-1008 the item hover lines, 4196/1009 the Add/Remove Animals cards, 359/15453 the favourite star).
 *
 * <p>Evidence (28 Sep 2026, notes/pof/probes2): the varbits of domain 5 (obj vars) 41801-41814 and 48837 slice three obj
 * vars; the client scripts give their meaning:
 * <pre>
 * objvar 1: 41801 [0..2] (not read by any client script; 0) | 41802 name index [3..7] (enum of dbrow col 42, male/female)
 *           | 41803 gender [8] (0 male, 1 female) | 41804 age in minutes [9..28] (compared with species dbrow cols 8/9/10/7)
 *           | 41806 stages with produce to gather [29..31] (card sparkle; 1009 refuses a removal while it is non-zero)
 * objvar 2: 41807 trait slot 1 [0..4] (enum 14342) | 41810 health [5..11] | 41811 happiness [12..18] | 41812 weight [19..29]
 *           | 41805 shiny [30] (15449 picks the shiny display code) | 48837 favourite [31]
 * objvar 3: 41813 speed [0..10] | 41814 attractiveness [11..21] | 41808 trait slot 2 [22..26] (enum 14343)
 *           | 41809 trait slot 3 [27..31] (enum 14344)
 * </pre>
 * Trait values 28/29/30 stand for the species' own traits (species dbrow cols 39/40/41, e.g. rabbits' Owsla/Chief/Fearless).
 *
 * <p>Wire: the 950 UPDATE_INV_FULL parser (0x1400fd060, disassembled 28 Sep) reads a flags byte after the container id;
 * bit 1 makes every slot carry {@code u8 count} and {@code count x (u16 BE var id, i32 BE value)} after its amount.
 * {@link Native950Packets#inventoryFull} never sets it; {@link #inventory} does, for the farm's own containers and for the
 * backpack when it holds checked animals.
 */
public final class Native950PofObjVars {
    private Native950PofObjVars() { }

    public static final int BACKPACK = 93, BARN = 859;
    /** Pen inventories by pass-1 pen index (cache pen dbrows, table 39 col 6): Manor 851-857, Anachronia 879/880/877/878/881. */
    public static final int[] PEN_INV = {851, 852, 853, 854, 855, 856, 857, 879, 880, 877, 878, 881};
    static final int P_SPECIES_ROW = 7452, P_TRAIT_NAME = 7456, P_TRAIT_TEXT = 7457, P_NPC_ANIM = 3857, P_NPC_ZOOM = 7479;
    static final int[] TRAIT_ENUMS = {14342, 14343, 14344};
    static final int DISPLAY_ENUM = 14311;

    public static int penOfInv(int inv) { for (int p = 0; p < PEN_INV.length; p++) if (PEN_INV[p] == inv) return p; return -1; }

    // ------------------------------------------------------------------ cache lookups

    /** The species dbrow (table 29) of a breed: the checked item's param 7452. */
    static int speciesRow(Breed b) {
        Object v = param(ItemDefinitions.getItemDefinitions(b.checked).clientScriptData, P_SPECIES_ROW);
        return v instanceof Integer ? (Integer) v : -1;
    }
    static Object param(Map<Integer, Object> data, int key) { return data == null ? null : data.get(key); }
    static int rowInt(int row, int col, int fallback) {
        if (row < 0) return fallback;
        try {
            Object[] v = DBRow.getDBRow(row).getDataInIndex(col);
            return v != null && v.length > 0 && v[0] instanceof Integer ? (Integer) v[0] : fallback;
        } catch (RuntimeException missing) { return fallback; }
    }
    static String rowString(int row, int col) {
        if (row < 0) return "";
        try { Object[] v = DBRow.getDBRow(row).getDataInIndex(col); return v != null && v.length > 0 && v[0] instanceof String ? (String) v[0] : ""; }
        catch (RuntimeException missing) { return ""; }
    }
    static int rowInt(int row, int col, int index, int fallback) {
        if (row < 0) return fallback;
        try {
            Object[] v = DBRow.getDBRow(row).getDataInIndex(col);
            return v != null && v.length > index && v[index] instanceof Integer ? (Integer) v[index] : fallback;
        } catch (RuntimeException missing) { return fallback; }
    }
    static String structName(int struct) {
        if (struct <= 0) return "";
        RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
        Object v = m == null ? null : m.getValue(P_TRAIT_NAME);
        return v == null ? "" : String.valueOf(v);
    }
    static String structText(int struct) {
        if (struct <= 0) return "";
        RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
        Object v = m == null ? null : m.getValue(P_TRAIT_TEXT);
        return v == null ? "" : String.valueOf(v);
    }

    /** The objvar value (0 none) the client's trait enum of {@code slot} uses for our trait id, for this breed's species. */
    public static int traitValue(Breed b, int slot, int trait) {
        if (trait == 0 || Native950PofData.trait(trait) == null) return 0;
        String name = Native950PofData.trait(trait).name;
        RS3ClientScriptMap e = RS3ClientScriptMap.getMap(TRAIT_ENUMS[slot]);
        if (e == null) return 0;
        int row = speciesRow(b);
        for (Map.Entry<Long, Object> entry : e.getValues().entrySet()) {
            int value = entry.getKey().intValue(), struct = entry.getValue() instanceof Integer ? (Integer) entry.getValue() : -1;
            if (value >= 28 && value <= 30) struct = rowInt(row, 39 + value - 28, -1);
            if (struct > 0 && name.equalsIgnoreCase(structName(struct))) return value;
        }
        return 0;
    }
    /** The trait struct the client shows for our trait in {@code slot} (-1 none): the value's enum entry or species column. */
    public static int traitStruct(Breed b, int slot, int trait) {
        int value = traitValue(b, slot, trait);
        if (value == 0) return -1;
        if (value >= 28 && value <= 30) return rowInt(speciesRow(b), 39 + value - 28, -1);
        RS3ClientScriptMap e = RS3ClientScriptMap.getMap(TRAIT_ENUMS[slot]);
        return e == null ? -1 : e.getIntValue(value);
    }

    /** Age thresholds in minutes (species dbrow cols 8 egg->child, 9 child->adolescent, 10 adolescent->adult, 7 adult->elder). */
    public static int[] thresholds(Breed b) {
        int row = speciesRow(b);
        return new int[]{rowInt(row, 8, 0), rowInt(row, 9, 0), rowInt(row, 10, 0), rowInt(row, 7, 0)};
    }
    /** The client-side age (minutes) that makes the client's stage text match our stage, plus the minutes grown in it. */
    public static int ageMinutes(Animal a) {
        Breed b = a.breedDef();
        int[] t = thresholds(b);
        int start = a.stage <= Native950PofData.EGG ? 0 : t[a.stage - 1];
        int end = a.stage >= Native950PofData.ELDER ? Math.max(start, (1 << 20) - 1) : t[a.stage];
        long grown = a.age / 60_000L;
        long age = start + grown;
        if (end > start && age >= end) age = end - 1;
        return (int) Math.max(0, Math.min((1 << 20) - 1, age));
    }

    /** Male and female name enums (species dbrow col 42) -> the animal's name. */
    public static String name(Animal a) {
        int row = speciesRow(a.breedDef());
        int e = rowInt(row, 42, a.female ? 1 : 0, -1);
        if (e < 0) return a.breedDef().name;
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(e);
        Object v = m == null ? null : m.getValue(a.name);
        return v == null ? (m == null ? a.breedDef().name : m.getDefaultStringValue()) : String.valueOf(v);
    }

    /** The NPC the client shows for the animal: enum 14311 of the breed's display code. */
    public static int displayNpc(Animal a) {
        int code = a.code();
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(DISPLAY_ENUM);
        return m == null || code <= 0 ? -1 : m.getIntValue(code);
    }
    static int npcParam(int npc, int key, int fallback) {
        if (npc < 0) return fallback;
        try { Object v = param(NPCDefinitions.getNPCDefinitions(npc).clientScriptData, key); return v instanceof Integer ? (Integer) v : fallback; }
        catch (RuntimeException missing) { return fallback; }
    }

    // ------------------------------------------------------------------ packing

    /** Weight, speed and attractiveness on the client's 0-2,047 scales (15450: 2,047 = "the heaviest it can be"). */
    public static int[] stats(Animal a) {
        int[] body = Native950PofItems.physique(a);
        int weightBase = Math.max(1, Native950PofItems.physique(baseline(a))[0]);
        int weight = (int) Math.max(0, Math.min(2047, body[0] * 1024L / weightBase));
        int speed = Math.max(0, Math.min(2047, body[1] * 16));
        return new int[]{weight, speed, Math.max(0, Math.min(2047, body[2]))};
    }
    private static Animal baseline(Animal a) { Animal c = a.copy(); c.traits[0] = c.traits[1] = c.traits[2] = 0; return c; }

    /** The three obj var words of a checked animal (index 0 = objvar 1). */
    public static int[] words(Animal a) {
        Breed b = a.breedDef();
        int produce = Math.max(0, Math.min(7, a.stage - a.claimed));
        int v1 = (a.name & 31) << 3 | (a.female ? 1 : 0) << 8 | (ageMinutes(a) & 0xFFFFF) << 9 | produce << 29;
        int[] s = stats(a);
        int v2 = traitValue(b, 0, a.traits[0]) & 31 | (a.health & 127) << 5 | (a.happiness & 127) << 12 | (s[0] & 2047) << 19
                | (a.shiny ? 1 : 0) << 30 | (a.favourite ? 1 : 0) << 31;
        int v3 = s[1] & 2047 | (s[2] & 2047) << 11 | (traitValue(b, 1, a.traits[1]) & 31) << 22 | (traitValue(b, 2, a.traits[2]) & 31) << 27;
        return new int[]{v1, v2, v3};
    }
    /** One varbit of a word set (the client's own slicing), for tests. */
    public static int bits(int[] words, int objvar, int lo, int hi) {
        int w = words[objvar - 1];
        return hi >= 31 && lo == 0 ? w : (w >>> lo) & ((1 << (hi - lo + 1)) - 1);
    }

    // ------------------------------------------------------------------ packets

    /** UPDATE_INV_FULL with the obj-var flag: ids/amounts per slot, vars[slot] = null or the three words. */
    public static Native950Packets.Packet inventory(int container, int[] ids, int[] amounts, int[][] vars) {
        if (ids.length != amounts.length || ids.length != vars.length) throw new IllegalArgumentException("inventory arrays differ");
        ByteArrayOutputStream out = new ByteArrayOutputStream(8 + ids.length * 20);
        out.write(container >>> 8); out.write(container); out.write(2); out.write(ids.length >>> 8); out.write(ids.length);
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i] < 0 ? -1 : ids[i], amount = id < 0 ? 0 : amounts[i];
            out.write((id + 1) >>> 16); out.write((id + 1) >>> 8); out.write(id + 1);
            if (amount < 255) out.write(amount); else { out.write(255); out.write(amount >>> 24); out.write(amount >>> 16); out.write(amount >>> 8); out.write(amount); }
            int[] v = id < 0 ? null : vars[i];
            if (v == null) { out.write(0); continue; }
            out.write(v.length);
            for (int k = 0; k < v.length; k++) {
                int var = k + 1, value = v[k];
                out.write(var >>> 8); out.write(var); out.write(value >>> 24); out.write(value >>> 16); out.write(value >>> 8); out.write(value);
            }
        }
        return Native950Packets.packet(ServerPacket.UPDATE_INV_FULL, out.toByteArray());
    }

    static void send(Player p, Native950Packets.Packet packet) { if (p != null && p.getRealChannel() != null) p.getRealChannel().write(packet); }

    /** A pen's (or the barn's) animals as the client's farm inventory. */
    public static Native950Packets.Packet animals(int container, java.util.List<Animal> animals, int size) {
        int n = Math.max(size, animals.size());
        int[] ids = new int[n], amounts = new int[n]; int[][] vars = new int[n][];
        for (int i = 0; i < n; i++) {
            if (i >= animals.size()) { ids[i] = -1; continue; }
            Animal a = animals.get(i); ids[i] = a.breedDef().checked; amounts[i] = 1; vars[i] = words(a);
        }
        return inventory(container, ids, amounts, vars);
    }

    /** Sends every pen inventory of the farm the player stands on (and the barn), with their obj vars. */
    public static void publishPens(Player p, Native950PofState s) {
        for (int pen = 0; pen < Native950PofData.PENS; pen++)
            send(p, animals(PEN_INV[pen], s.pens[pen].animals, Native950PofData.PEN_CAPACITY[pen]));
        send(p, animals(BARN, s.barn, 0));
    }

    /**
     * The backpack again with obj vars when it holds checked animals (item hover lines, Add/Remove cards). Called right after
     * the ordinary backpack frame; does nothing (sends nothing) when no checked animal is carried.
     */
    public static void afterBackpack(Player p, int[] ids, int[] amounts) {
        if (p == null || ids == null) return;
        int[][] vars = new int[ids.length][];
        boolean any = false;
        for (int slot = 0; slot < ids.length && slot < 28; slot++) {
            if (ids[slot] < 0 || !Native950PofData.isChecked(ids[slot])) continue;
            Animal a = Native950PofItems.animal(p.getInventory().getItem(slot));
            if (a == null) continue;
            vars[slot] = words(a); any = true;
        }
        if (!any) return;
        try { send(p, inventory(BACKPACK, ids, amounts, vars)); }
        catch (RuntimeException failure) { System.out.println("[Valthyron952] Farm animal obj vars not sent: " + failure); }
    }

    /** The backpack frame (ids/amounts/obj vars) as the player holds it now; null when no checked animal is carried. */
    public static Native950Packets.Packet backpack(Player p) {
        int[] ids = new int[28], amounts = new int[28]; int[][] vars = new int[28][];
        boolean any = false;
        for (int slot = 0; slot < 28; slot++) {
            Item it = p.getInventory().getItem(slot);
            if (it == null || it.getId() < 0 || it.getAmount() <= 0) { ids[slot] = -1; continue; }
            ids[slot] = it.getId(); amounts[slot] = it.getAmount();
            Animal a = Native950PofItems.animal(it);
            if (a != null) { vars[slot] = words(a); any = true; }
        }
        return any ? inventory(BACKPACK, ids, amounts, vars) : null;
    }

    /** Cache self-check: the obj var varbits sit where this class packs them. */
    public static void verify() {
        int[][] expect = {{41802, 1, 3, 7}, {41803, 1, 8, 8}, {41804, 1, 9, 28}, {41806, 1, 29, 31}, {41807, 2, 0, 4}, {41810, 2, 5, 11},
                {41811, 2, 12, 18}, {41812, 2, 19, 29}, {41805, 2, 30, 30}, {48837, 2, 31, 31}, {41813, 3, 0, 10}, {41814, 3, 11, 21},
                {41808, 3, 22, 26}, {41809, 3, 27, 31}};
        for (int[] e : expect) {
            com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(e[0]);
            if (d.varDomain != 5 || d.baseVar != e[1] || d.startBit != e[2] || d.endBit != e[3])
                throw new IllegalStateException("Farm animal obj var " + e[0] + " moved");
        }
        for (int e : TRAIT_ENUMS) if (RS3ClientScriptMap.getMap(e) == null) throw new IllegalStateException("Trait enum " + e);
    }

}
