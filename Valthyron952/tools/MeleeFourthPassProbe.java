import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.network.io.InputStream;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass melee data generator (read-only 950 cache).
 *
 * Emits, next to the worktree resources:
 *   melee-weapons-950.tsv     every base melee weapon the runtime resolver accepts
 *   melee-armour-950.tsv      every base melee-class armour/defence-bearing worn row
 *   melee-fourthpass-950.properties  SHA-256 pins for those items plus structs, sequences and NPCs
 *
 * Index/shift conventions: item 19 (id>>>8 / id&255), struct 22 (id>>>5 / id&31),
 * sequence 20 (id>>>7 / id&127), npc 18 (id>>>7 / id&127).
 */
public class MeleeFourthPassProbe {
    static final int MAX_ITEM = 65535, MAX_NPC = 40000;
    /** Every creature named by resources/native950/melee-training-npcs-950.tsv, plus the goblin variants. */
    static final int[] PINNED_NPCS = {1, 41, 49, 60, 81, 86, 87, 90, 110, 111, 112, 117, 125, 446, 1017, 1218,
            1265, 1582, 1583, 1584, 1585, 1586, 1587, 1588, 1615, 2605, 2606, 2607, 2608, 2609, 2685, 4291,
            4381, 4382, 4383, 4400, 4404, 4406, 4688, 4689, 4690, 4691, 4692, 4693, 6275, 7873, 12353, 12354,
            12355, 12357};

    static Map<Integer, Integer> struct(int id) {
        byte[] raw = Cache.STORE.getIndexes()[22].getFile(id >>> 5, id & 31);
        Map<Integer, Integer> values = new TreeMap<Integer, Integer>();
        if (raw == null) return values;
        InputStream in = new InputStream(raw, true);
        for (int op; (op = in.readUnsignedByte()) != 0; ) {
            if (op != 249) return values;
            int count = in.readUnsignedByte();
            for (int i = 0; i < count; i++) {
                int type = in.readUnsignedByte(), key = in.read24BitInt();
                if (type == 0) values.put(key, in.readInt()); else in.readString();
            }
        }
        return values;
    }

    static String hash(byte[] data) {
        if (data == null) return "missing";
        try {
            StringBuilder out = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", b & 255));
            return out.toString();
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    static int p(ItemDefinitions d, int key, int fallback) {
        Object v = d.clientScriptData == null ? null : d.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : fallback;
    }

    static boolean wearable(ItemDefinitions d) {
        if (d.inventoryOptions == null) return false;
        for (String o : d.inventoryOptions)
            if ("Wield".equalsIgnoreCase(o) || "Wear".equalsIgnoreCase(o) || "Equip".equalsIgnoreCase(o)) return true;
        return false;
    }

    static boolean baseRow(ItemDefinitions d) {
        return d.certTemplateId < 0 && d.lendTemplateId < 0 && d.bindTemplateId < 0 && d.shardTemplateId < 0 && !d.noted;
    }

    static String reqs(ItemDefinitions d) {
        StringBuilder sb = new StringBuilder();
        for (int pair = 0; pair < 6; pair++) {
            int skill = p(d, 749 + pair * 2, -1), level = p(d, 750 + pair * 2, 0);
            if (skill >= 0 && level > 0) { if (sb.length() > 0) sb.append(','); sb.append(skill).append(':').append(level); }
        }
        return sb.length() == 0 ? "-" : sb.toString();
    }

    static String clean(String s) { return s == null ? "" : s.replace('\t', ' ').trim(); }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Path out = Paths.get(args[1]);
        Files.createDirectories(out);
        Map<String, String> pins = new TreeMap<String, String>(new Comparator<String>() {
            public int compare(String a, String b) {
                String[] x = a.split("\\."), y = b.split("\\.");
                int k = x[0].compareTo(y[0]);
                return k != 0 ? k : Integer.compare(Integer.parseInt(x[1]), Integer.parseInt(y[1]));
            }
        });
        Set<Integer> structs = new TreeSet<Integer>(), sequences = new TreeSet<Integer>();
        int weapons = 0, armour = 0, refusedStruct = 0, refusedType = 0;
        PrintWriter w = new PrintWriter(Files.newBufferedWriter(out.resolve("melee-weapons-950.tsv")));
        PrintWriter a = new PrintWriter(Files.newBufferedWriter(out.resolve("melee-armour-950.tsv")));
        w.println("# Base melee weapon rows of the 950 cache (cert/lent/bound/shard copies excluded).");
        w.println("# hand: main|off|two. damage is cache param 641 (tenths of a life point); off-hand rows store");
        w.println("# the main-hand figure and the client halves it. type: 5 stab, 6 slash, 7 crush.");
        w.println("id\tname\thand\tstruct\tspeed\trange\taccuracy\tdamage641\ttype\tattackAnim\tblockAnim\trequirements");
        a.println("# Base worn non-weapon rows of the 950 cache that carry a combat contribution");
        a.println("# (cert/lent/bound/shard copies excluded). class: 1 melee (2821), 2 ranged (2822),");
        a.println("# 3 magic (2823), 0 hybrid/class-less. armour = param 2870 (tenths), strength = param 641");
        a.println("# (tenths), life = param 1326 (life points), prayer = param 2946.");
        a.println("id\tname\tslot\tclass\ttier4596\tarmour2870\tstrength641\tlife1326\tprayer2946\trequirements");
        for (int id = 0; id <= MAX_ITEM; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (d == null || !d.loaded || d.name == null || "null".equalsIgnoreCase(d.name)) continue;
            if (d.clientScriptData == null || !wearable(d) || !baseRow(d)) continue;
            boolean meleeWeapon = p(d, 2825, 0) == 1 && (d.equipSlot == 3 || d.equipSlot == 5);
            if (meleeWeapon) {
                int st = p(d, 686, -1);
                if (st < 0) { refusedStruct++; continue; }
                Map<Integer, Integer> s = struct(st);
                int anim = s.containsKey(2914) ? s.get(2914) : -1, block = s.containsKey(2917) ? s.get(2917) : -1;
                int type = p(d, 2853, s.containsKey(2853) ? s.get(2853) : -1);
                if (anim < 0 || block < 0 || type < 5 || type > 7) { refusedType++; continue; }
                structs.add(st); sequences.add(anim); sequences.add(block);
                boolean two = d.equipSlot == 3 && (d.getEquipType() == 5 || d.getEquipType2() == 5);
                String hand = d.equipSlot == 5 ? "off" : two ? "two" : "main";
                w.println(id + "\t" + clean(d.name) + "\t" + hand + "\t" + st + "\t" + p(d, 14, 4) + "\t"
                        + Math.max(1, p(d, 13, 1)) + "\t" + p(d, 3267, 0) + "\t" + p(d, 641, 0) + "\t" + type
                        + "\t" + anim + "\t" + block + "\t" + reqs(d));
                pins.put("item." + id, hash(Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255)));
                weapons++;
            } else if (d.equipSlot != 3) {
                int klass = p(d, 2821, 0) == 1 ? 1 : p(d, 2822, 0) == 1 ? 2 : p(d, 2823, 0) == 1 ? 3 : 0;
                if (klass == 0 && p(d, 641, 0) == 0 && p(d, 1326, 0) == 0) continue;
                a.println(id + "\t" + clean(d.name) + "\t" + d.equipSlot + "\t" + klass + "\t" + p(d, 4596, -1)
                        + "\t" + p(d, 2870, 0) + "\t" + p(d, 641, 0) + "\t" + p(d, 1326, 0) + "\t" + p(d, 2946, 0)
                        + "\t" + reqs(d));
                pins.put("item." + id, hash(Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255)));
                armour++;
            }
        }
        w.close(); a.close();
        // The two melee-flagged staff-like structs are refused by the runtime; pin them as evidence.
        structs.add(14937); structs.add(14938);
        for (int st : structs) pins.put("struct." + st, hash(Cache.STORE.getIndexes()[22].getFile(st >>> 5, st & 31)));
        // Unarmed punch/block plus the player death pose already used by the loop.
        sequences.add(422); sequences.add(425); sequences.add(836);
        for (int sq : sequences) pins.put("sequence." + sq, hash(Cache.STORE.getIndexes()[20].getFile(sq >>> 7, sq & 127)));
        for (int n : PINNED_NPCS) pins.put("npc." + n, hash(Cache.STORE.getIndexes()[18].getFile(n >>> 7, n & 127)));
        PrintWriter pw = new PrintWriter(Files.newBufferedWriter(out.resolve("melee-fourthpass-950.properties")));
        pw.println("# Raw 950 definition pins for the fourth-pass melee tables (melee-weapons-950.tsv,");
        pw.println("# melee-armour-950.tsv), the weapon structs, their attack/block sequences and the");
        pw.println("# creatures used by the melee acceptance programs. Generated by tools/MeleeFourthPassProbe.java.");
        for (Map.Entry<String, String> e : pins.entrySet()) pw.println(e.getKey() + "=" + e.getValue());
        pw.close();
        System.out.println("weapons=" + weapons + " armour=" + armour + " structs=" + structs.size()
                + " sequences=" + sequences.size() + " npcs=" + PINNED_NPCS.length + " pins=" + pins.size()
                + " refusedNoStruct=" + refusedStruct + " refusedType=" + refusedType);
        System.out.println("structs=" + structs);
        System.out.println("sequences=" + sequences);
        // Distinct NPC affinity/style evidence for the acceptance report.
        for (int n : PINNED_NPCS) {
            NPCDefinitions def = NPCDefinitions.getNPCDefinitions(n);
            if (def == null || def.clientScriptData == null) continue;
            System.out.println("npc " + n + " " + def.name + " " + new TreeMap<Integer, Object>(def.clientScriptData));
        }
    }
}
