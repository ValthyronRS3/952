package com.rs.game.player.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.*;

/**
 * Fourth-pass gap probe. Read-only.
 *  mode "table"    : re-validates invention-disassembly-950.json against the wiki junk/XP formulae using the
 *                    wiki's truncate-to-1-decimal rounding (the earlier probe truncated to 2 decimals).
 *  mode "products" : lists every item the current Native950Invention.decode() contract would accept, marking
 *                    the 8 that the shipped PRODUCTS array actually registers.
 *  mode "dbcols"   : dumps DB-row columns 0..31 for blueprint/material rows, hunting for a stored discovery XP.
 *  mode "enums"    : dumps the small Invention enums (10744, 11269, 10743 sizes).
 */
public class Native950InventionGapProbe {
    static final int[] SHIPPED = {36389, 36719, 36721, 36723, 36725, 36730, 36390, 41073};

    static String safeMaterial(int idx){try{return InventionDefinitions.getMaterialName(idx);}catch(Exception e){return "?";}}

    static double trunc1(double v) { return Math.floor(v * 10.0 + 1e-9) / 10.0; }

    static double wikiJunk(int level, boolean ammo) {
        int L = level;
        if (ammo) L = Math.max(L / 2, 1);
        if (L >= 90 && !ammo) return 0;
        if (L < 75 || ammo) return trunc1(100 - 1.1 * L);
        double[] f = {4.2, 3.8, 3.4, 3.0, 2.7, 2.3, 2.0, 1.7, 1.4, 1.2, 1.0, 0.8, 0.6, 0.4, 0.3};
        return f[L - 75];
    }

    /** Inverse of the wiki junk curve: the item level implied by a stored junk chance, or -1. */
    static int levelForJunk(double junk) {
        for (int L = 1; L <= 120; L++) if (Math.abs(wikiJunk(L, false) - junk) < 0.0501) return L;
        return -1;
    }

    static double wikiXp(int level, int goodness) { return Math.max(trunc1(0.03 * level * goodness), 0.1); }

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode = a.length > 1 ? a[1] : "all";

        if (mode.equals("all") || mode.equals("table")) {
            System.out.println("=== TABLE vs wiki (trunc-to-1-decimal)");
            JsonArray rows = new JsonParser().parse(new InputStreamReader(
                    Native950InventionGapProbe.class.getResourceAsStream("/native950/invention-disassembly-950.json"),
                    StandardCharsets.UTF_8)).getAsJsonArray();
            int total = 0, junkLinear = 0, junkCurve = 0, junkZero = 0, junkAmmo = 0, junkNone = 0;
            int xpGood = 0, xpNormal = 0, xpOther = 0, batched = 0, weightSum100 = 0;
            Map<Integer, Integer> levelHist = new TreeMap<Integer, Integer>();
            List<String> bad = new ArrayList<String>();
            for (JsonElement e : rows) {
                JsonObject o = e.getAsJsonObject();
                JsonObject d = o.getAsJsonObject("data");
                int id = o.get("itemId").getAsInt();
                double junk = d.get("junkChance").getAsDouble(), xp = d.get("xp").getAsDouble();
                int req = d.get("requiredQuantity").getAsInt();
                total++;
                if (req > 1) batched++;
                int L = levelForJunk(junk);
                if (L < 0) {
                    // try the ammunition curve
                    for (int c = 1; c <= 120 && L < 0; c++) if (Math.abs(wikiJunk(c, true) - junk) < 0.0501) { L = c; junkAmmo++; }
                    if (L < 0) junkNone++;
                } else if (junk == 0) junkZero++;
                else if (L < 75) junkLinear++; else junkCurve++;
                if (L > 0) {
                    levelHist.put(L, (levelHist.containsKey(L) ? levelHist.get(L) : 0) + 1);
                    if (Math.abs(wikiXp(L, 10) - xp) < 0.0011) xpGood++;
                    else if (Math.abs(wikiXp(L, 1) - xp) < 0.0011) xpNormal++;
                    else { xpOther++; if (bad.size() < 30) bad.add("XPMISS " + id + " " + o.get("name").getAsString() + " junk=" + junk + " L=" + L + " xp=" + xp + " want " + wikiXp(L, 1) + "/" + wikiXp(L, 10)); }
                }
                double w = 0;
                for (JsonElement c : d.getAsJsonArray("components")) w += c.getAsJsonObject().get("chance").getAsDouble();
                if (Math.abs(w - 1.0) < 1e-6) weightSum100++;
            }
            System.out.println("rows=" + total + " batched(req>1)=" + batched
                    + " junkLinear=" + junkLinear + " junkCurve75to89=" + junkCurve + " junkZero=" + junkZero
                    + " junkAmmoCurve=" + junkAmmo + " junkUnmatched=" + junkNone
                    + " xpGoodG10=" + xpGood + " xpNormalG1=" + xpNormal + " xpUnmatched=" + xpOther
                    + " weightsSumTo1=" + weightSum100);
            for (String s : bad) System.out.println(s);
            System.out.println("level histogram (implied item level -> rows)");
            for (Map.Entry<Integer, Integer> en : levelHist.entrySet()) System.out.println("L " + en.getKey() + " " + en.getValue());
        }

        if (mode.equals("all") || mode.equals("products")) {
            System.out.println("=== PRODUCTS accepted by the current decode() contract (2640==27 && 2696==27)");
            Set<Integer> shipped = new HashSet<Integer>();
            for (int s : SHIPPED) shipped.add(s);
            int max = com.rs.utils.Utils.getItemDefinitionsSize();
            int accepted = 0, blocked = 0;
            for (int id = 0; id < max; id++) {
                ItemDefinitions d;
                try { d = ItemDefinitions.getItemDefinitions(id); } catch (Exception ex) { continue; }
                if (d == null || !d.loaded || d.name == null || d.name.equals("null")) continue;
                if (d.getCSOpcode(2640, 0) != 27 || d.getCSOpcode(2696, 0) != 27) continue;
                int level = d.getCSOpcode(2645, 0), qty = d.getCSOpcode(2653, 1);
                double inv = d.getCSOpcode(2697, -1) / 10.0;
                StringBuilder why = new StringBuilder();
                if (level < 1 || level > 120) why.append("level=").append(level).append(' ');
                if (qty < 1 || qty > 1000) why.append("qty=").append(qty).append(' ');
                if (inv < 0) why.append("xp=").append(inv).append(' ');
                // secondary XP skills the decoder tolerates: 26 divination, 11 crafting
                for (int i = 1; i < 3; i++) {
                    int t = d.getCSOpcode(2696 + i * 2, 0);
                    if (t != 0 && t != 26 && t != 11) why.append("xpskill").append(t).append(' ');
                }
                boolean materialOk = true;
                for (int i = 0; i < 10; i++) {
                    int item = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
                    if (item == 0) continue;
                    if (amount < 1 || amount > 100000) { why.append("amt").append(amount).append(' '); materialOk = false; }
                    if (item == 36365) {
                        int mi = InventionDefinitions.getMaterialIndex(d.getCSOpcode(5456 + i, -1));
                        if (mi < 0 || mi >= 128) { why.append("mat?").append(' '); materialOk = false; }
                    }
                }
                int struct = d.getCSOpcode(2675, 0);
                if (struct != 0) {
                    RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
                    int alts = 0;
                    for (int i = 0; i < 10; i++) if (m.getIntValue(2655 + i) > 0 && m.getIntValue(2665 + i) > 0) alts++;
                    if (alts == 0) why.append("noalts ");
                }
                // blueprint requirement, if any
                int bp = -1;
                for (int i = 0; i < 5; i++) if (d.getCSOpcode(2640 + i, 0) == 63) bp = d.getCSOpcode(2645 + i, 0);
                String state = why.length() == 0 ? "OK" : "REJECT[" + why.toString().trim() + "]";
                if (why.length() == 0) accepted++; else blocked++;
                System.out.println("D " + (shipped.contains(id) ? "SHIPPED " : "MISSING ") + state
                        + " | " + id + " | " + d.name + " | lvl=" + level + " qty=" + qty + " invXp=" + inv
                        + " bpRow=" + bp + (bp >= 0 ? "(bp#" + InventionDefinitions.getBluePrintIndex(bp) + ")" : "")
                        + " stack=" + d.isStackable() + " mat=" + materialOk);
            }
            System.out.println("acceptedByContract=" + accepted + " rejected=" + blocked + " shippedToday=" + SHIPPED.length);
        }

        if (mode.equals("all") || mode.equals("tsv")) {
            System.out.println("=== TSV manufacture rows (tab separated)");
            System.out.println("itemId\tname\tinvLevel\tqty\tinvXpPerUnit\tsecondarySkillParam\tsecondaryXpPerUnit\tblueprintRow\tblueprintIndex\tticks5446\tstackable\tmaterials\titems\taltStruct\taltItems");
            int max = com.rs.utils.Utils.getItemDefinitionsSize();
            for (int id = 0; id < max; id++) {
                ItemDefinitions d;
                try { d = ItemDefinitions.getItemDefinitions(id); } catch (Exception ex) { continue; }
                if (d == null || !d.loaded || d.name == null || d.name.equals("null")) continue;
                if (d.getCSOpcode(2640, 0) != 27 || d.getCSOpcode(2696, 0) != 27) continue;
                if (d.name.startsWith("Augmented ")) continue;
                StringBuilder mats = new StringBuilder(), items = new StringBuilder();
                for (int i = 0; i < 10; i++) {
                    int item = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
                    if (item == 0) continue;
                    if (item == 36365) {
                        int mi = InventionDefinitions.getMaterialIndex(d.getCSOpcode(5456 + i, -1));
                        if (mats.length() > 0) mats.append(';');
                        mats.append(mi).append('x').append(amount).append('=').append(safeMaterial(mi));
                    } else {
                        if (items.length() > 0) items.append(';');
                        items.append(item).append('x').append(amount).append('=').append(ItemDefinitions.getItemDefinitions(item).name);
                    }
                }
                int struct = d.getCSOpcode(2675, 0);
                StringBuilder alts = new StringBuilder();
                if (struct != 0) {
                    RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
                    for (int i = 0; i < 10; i++) {
                        int item = m.getIntValue(2655 + i), amount = m.getIntValue(2665 + i);
                        if (item <= 0 || amount <= 0) continue;
                        if (alts.length() > 0) alts.append(';');
                        alts.append(item).append('x').append(amount).append('=').append(ItemDefinitions.getItemDefinitions(item).name);
                    }
                }
                // A type-63 requirement stores the blueprint's DB column-0 id in 2645+i; id 0 ("Gizmo") is legal.
                int bpId = -1;
                for (int i = 0; i < 5; i++) if (d.getCSOpcode(2640 + i, 0) == 63) bpId = d.getCSOpcode(2645 + i, 0);
                int sSkill = d.getCSOpcode(2698, 0), sXp = d.getCSOpcode(2699, 0);
                System.out.println(id + "\t" + d.name + "\t" + d.getCSOpcode(2645, 0) + "\t" + d.getCSOpcode(2653, 1)
                        + "\t" + (d.getCSOpcode(2697, -1) / 10.0) + "\t" + sSkill + "\t" + (sXp / 10.0)
                        + "\t" + bpId + "\t" + (bpId >= 0 ? InventionDefinitions.getBluePrintIndex(bpId) : -1)
                        + "\t" + d.getCSOpcode(5446, -1) + "\t" + d.isStackable()
                        + "\t" + mats + "\t" + items + "\t" + struct + "\t" + alts);
            }
        }

        if (mode.equals("all") || mode.equals("dbcols")) {
            System.out.println("=== DB row columns 0..31 for selected blueprint rows (hunting a stored discovery XP)");
            int[] rowsToDump = {205, 206, 207, 208, 209, 210, 211, 219, 262, 270, 275, 3421, 3423, 969};
            for (int r : rowsToDump) {
                InventionDefinitions d = InventionDefinitions.getData(r);
                StringBuilder s = new StringBuilder("DB " + r + " |");
                for (int c = 0; c < 32; c++) {
                    Object v;
                    try { v = d.getDataInIndex(c); } catch (Exception ex) { v = null; }
                    if (v != null) s.append(" c").append(c).append('=').append(v);
                }
                System.out.println(s);
            }
        }

        if (mode.equals("all") || mode.equals("enums")) {
            System.out.println("=== enum sizes");
            int[] ids = {10742, 10743, 10744, 11269, 10866, 10699};
            for (int id : ids) {
                ClientScriptMap m = ClientScriptMap.getMap(id);
                System.out.println("E " + id + " size=" + (m == null ? -1 : m.getSize()));
                if (m != null && m.getSize() > 0 && m.getSize() <= 40) {
                    StringBuilder s = new StringBuilder("   ");
                    for (int i = 0; i < m.getSize(); i++) s.append(i).append('=').append(m.getIntValue(i)).append(' ');
                    System.out.println(s);
                }
            }
        }
    }
}
