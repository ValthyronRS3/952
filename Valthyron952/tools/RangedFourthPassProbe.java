import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.network.io.InputStream;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Ranged data generator (read-only 950 cache).
 *
 * Emits, next to the worktree resources:
 *   ranged-weapons-950.tsv           every base ranged weapon row the runtime resolver accepts
 *   ranged-ammunition-950.tsv        every base slot-13 ammunition row
 *   ranged-fourthpass-950.properties SHA-256 pins for those items plus the weapon structs and sequences
 *
 * Index/shift conventions: item 19 (id>>>8 / id&255), struct 22 (id>>>5 / id&31),
 * sequence 20 (id>>>7 / id&127).
 */
public class RangedFourthPassProbe {
    static final int MAX_ITEM = 65535;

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

    static int rangedRequirement(ItemDefinitions d) {
        for (int pair = 0; pair < 6; pair++)
            if (p(d, 749 + pair * 2, -1) == 4) return p(d, 750 + pair * 2, 0);
        return 0;
    }

    static String clean(String s) { return s == null ? "" : s.replace('\t', ' ').trim(); }

    /** Legacy poisoned variants carry the suffix in their name; the cache has no poison flag. */
    static boolean poisoned(String name) {
        String n = clean(name).toLowerCase(Locale.ROOT);
        return n.endsWith("(p)") || n.endsWith("(p+)") || n.endsWith("(p++)");
    }

    /** Same family split the runtime uses; see Native950RangedWeapons. */
    static String family(ItemDefinitions d, int struct) {
        switch (struct) {
            case 14939: return "arrow";
            case 14940: return "charge";
            case 14941: case 14942: return "bolt";
            case 14943: case 14944: case 14945: case 14946:
                return d.isStackable() ? "thrown" : "powered";
            case 14947: return "chinchompa";
            case 31925: return "powered";
            default: return "-";
        }
    }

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
        int weapons = 0, ammo = 0;
        PrintWriter w = new PrintWriter(Files.newBufferedWriter(out.resolve("ranged-weapons-950.tsv")));
        PrintWriter m = new PrintWriter(Files.newBufferedWriter(out.resolve("ranged-ammunition-950.tsv")));
        w.println("# Base ranged weapon rows of the 950 cache (cert/lent/bound/shard copies excluded).");
        w.println("# hand: main|off|two. family from the weapon struct (param 686): arrow 14939 (needs");
        w.println("# arrows), charge 14940 (supplies its own), bolt 14941/14942 (needs bolts), thrown");
        w.println("# 14943-14946 stackable (is its own ammunition), powered 14943-14946 non-stackable and");
        w.println("# 31925 (no ammunition), chinchompa 14947. accuracy = param 4, damage = param 643");
        w.println("# (tenths of a life point), tier = param 23 else the Ranged requirement.");
        w.println("id\tname\thand\tstruct\tfamily\tspeed\trange\ttier\taccuracy\tdamage643\tprojectile2940\tattackAnim\tblockAnim\trequirements");
        m.println("# Base slot-13 ammunition rows of the 950 cache (cert/lent/bound/shard copies excluded).");
        m.println("# kind: arrow|bolt|other (cache name, overridden per id by ranged-ammunition-rules-950.tsv).");
        m.println("# tier = param 23 else the Ranged requirement; damage = param 643 (tenths of a life point);");
        m.println("# projectile = param 2940; flag31 = param 31 (1 = untradeable/bound row, 2 = special).");
        m.println("# Legacy poisoned (p)/(p+)/(p++) variants are excluded entirely: weapon poison is a buff");
        m.println("# rather than an item property since the Evolution of Combat (Weapon poison).");
        m.println("id\tname\tkind\ttier\tdamage643\tprojectile2940\tflag31\trequirements");
        for (int id = 0; id <= MAX_ITEM; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (d == null || !d.loaded || d.name == null || "null".equalsIgnoreCase(d.name)) continue;
            if (d.clientScriptData == null || !wearable(d) || !baseRow(d)) continue;
            if (p(d, 2826, 0) == 1 && (d.equipSlot == 3 || d.equipSlot == 5)) {
                int st = p(d, 686, -1);
                if (st < 0) continue;
                Map<Integer, Integer> s = struct(st);
                int anim = s.containsKey(2914) ? s.get(2914) : -1, block = s.containsKey(2917) ? s.get(2917) : -1;
                if (anim < 0 || block < 0) continue;
                String family = family(d, st);
                if ("-".equals(family)) continue;
                if (poisoned(d.name)) continue;
                int speed = p(d, 14, -1), range = p(d, 13, -1);
                int tier = p(d, 23, rangedRequirement(d));
                if (speed <= 0 || range <= 0 || tier <= 0) continue;
                com.rs.game.player.client.Native950EquipmentTypes.Type type =
                        com.rs.game.player.client.Native950EquipmentTypes.resolve(id);
                if (type == null || type.transform != com.rs.game.player.client.Native950EquipmentTypes.Transform.NONE)
                    continue;
                structs.add(st); sequences.add(anim); sequences.add(block);
                boolean two = d.equipSlot == 3 && type.twoHanded;
                String hand = d.equipSlot == 5 ? "off" : two ? "two" : "main";
                w.println(id + "\t" + clean(d.name) + "\t" + hand + "\t" + st + "\t" + family + "\t" + speed
                        + "\t" + range + "\t" + tier + "\t" + p(d, 4, 0) + "\t" + p(d, 643, 0)
                        + "\t" + p(d, 2940, -1) + "\t" + anim + "\t" + block + "\t" + reqs(d));
                pins.put("item." + id, hash(Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255)));
                weapons++;
            } else if (d.equipSlot == 13) {
                int projectile = p(d, 2940, -1);
                if (projectile <= 0) continue;
                com.rs.game.player.client.Native950EquipmentTypes.Type type =
                        com.rs.game.player.client.Native950EquipmentTypes.resolve(id);
                if (type == null || type.transform != com.rs.game.player.client.Native950EquipmentTypes.Transform.NONE)
                    continue;
                if (poisoned(d.name)) continue;
                String lower = clean(d.name).toLowerCase(Locale.ROOT);
                String kind = lower.contains("arrow") && !lower.contains("arrowhead") ? "arrow"
                        : lower.contains("bolt") && !lower.contains("bolt tip") ? "bolt" : "other";
                m.println(id + "\t" + clean(d.name) + "\t" + kind + "\t" + p(d, 23, rangedRequirement(d))
                        + "\t" + p(d, 643, 0) + "\t" + projectile + "\t" + p(d, 31, 0) + "\t" + reqs(d));
                pins.put("item." + id, hash(Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255)));
                ammo++;
            }
        }
        w.close(); m.close();
        for (int st : structs) pins.put("struct." + st, hash(Cache.STORE.getIndexes()[22].getFile(st >>> 5, st & 31)));
        for (int sq : sequences) pins.put("sequence." + sq, hash(Cache.STORE.getIndexes()[20].getFile(sq >>> 7, sq & 127)));
        // Ava's devices: the ammunition-collecting capes, worn in the back slot.
        for (int device : new int[]{10498, 10499, 20068})
            pins.put("item." + device, hash(Cache.STORE.getIndexes()[19].getFile(device >>> 8, device & 255)));
        PrintWriter pw = new PrintWriter(Files.newBufferedWriter(out.resolve("ranged-fourthpass-950.properties")));
        pw.println("# Raw 950 definition pins for the fourth-pass Ranged tables (ranged-weapons-950.tsv,");
        pw.println("# ranged-ammunition-950.tsv), the ranged weapon structs, their attack/block sequences");
        pw.println("# and the three Ava's devices. Generated by tools/RangedFourthPassProbe.java.");
        for (Map.Entry<String, String> e : pins.entrySet()) pw.println(e.getKey() + "=" + e.getValue());
        pw.close();
        System.out.println("weapons=" + weapons + " ammunition=" + ammo + " structs=" + structs.size()
                + " sequences=" + sequences.size() + " pins=" + pins.size());
        System.out.println("structs=" + structs);
        System.out.println("sequences=" + sequences);
        for (int id : new int[]{841, 839, 861, 11235, 19830, 15597, 23043, 32228, 20171, 39053, 9174, 9185,
                25917, 25881, 25891, 4734, 25918, 15241, 10156, 8880, 14684, 24303, 2883, 4827, 35703,
                10146, 10149, 806, 864, 800, 825, 10033, 10034, 60791, 36391, 48095, 32231, 37075, 44178,
                882, 884, 886, 888, 890, 892, 11212, 29617, 58036, 877, 9140, 9141, 9142, 9143, 9144, 8882,
                4740, 10158, 15243, 35705, 35989, 24304, 2866, 4773, 24116, 10142, 10145, 2581, 11720, 29857,
                10498, 10499, 20068}) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (d == null || !d.loaded) { System.out.println("id " + id + " missing"); continue; }
            System.out.println("id " + id + " " + d.name + " slot=" + d.equipSlot + " stack=" + d.stackable
                    + " type=" + d.getEquipType() + "/" + d.getEquipType2()
                    + " params=" + new TreeMap<Integer, Object>(d.clientScriptData == null
                        ? new HashMap<Integer, Object>() : d.clientScriptData));
        }
    }
}
