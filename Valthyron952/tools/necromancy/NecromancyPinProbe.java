import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.player.client.Native950CacheItems;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Regenerates resources/native950/necromancy-fourthpass-950.properties: a SHA-256 pin for every
 * cache record the Necromancy fourth pass depends on. Index shifts follow the existing readers:
 * item 19/8, npc 18/7, object 16/8, sequence 20/7, struct 22/5.
 */
public final class NecromancyPinProbe {
    static final TreeMap<String, String> pins = new TreeMap<String, String>();
    static final List<String> missing = new ArrayList<String>();

    static String sha(int index, int id, int shift) {
        try {
            byte[] b = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (b == null) return null;
            StringBuilder s = new StringBuilder();
            for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
            return s.toString();
        } catch (Exception e) { return null; }
    }
    static void pin(String kind, int index, int shift, int... ids) {
        for (int id : ids) {
            String hash = sha(index, id, shift);
            if (hash == null) { missing.add(kind + "." + id); continue; }
            pins.put(kind + "." + id, hash);
        }
    }
    static void items(int... ids) { pin("item", 19, 8, ids); }
    static void npcs(int... ids) { pin("npc", 18, 7, ids); }
    static void objects(int... ids) { pin("object", 16, 8, ids); }
    static void structs(int... ids) { pin("struct", 22, 5, ids); }
    static void sequences(int... ids) { pin("sequence", 20, 7, ids); }
    static int[] range(int from, int to) {
        int[] r = new int[to - from + 1];
        for (int i = 0; i < r.length; i++) r[i] = from + i;
        return r;
    }

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));

        // --- Death Skull weapons: base tier plus every upgrade record (main hand and off hand).
        items(55502, 55503, 55504, 55506, 55508, 55510, 55512, 55514, 55516, 55518,
              55520, 55522, 55524, 55526, 55532, 55534, 55540, 55542);
        // --- Deathwarden robes tiers 10..90 and Deathdealer robes tiers 70..90 (unnoted rows).
        items(55341, 55342, 55343, 55344, 55345);
        for (int base : new int[]{55346, 55356, 55366, 55376, 55386, 55396, 55410, 55424})
            items(base, base + 2, base + 4, base + 6, base + 8);
        for (int base : new int[]{55438, 55452, 55466})
            items(base, base + 2, base + 4, base + 6, base + 8);
        // --- Materials.
        items(55336);                                    // Ectoplasm
        items(range(55337, 55340));                      // spirit / bone / flesh / miasma runes
        items(range(55594, 55601));                      // ghostly inks and necroplasm
        items(55602, 55604, 55606, 55608, 55610, 55612); // unensouled and ensouled bars
        items(55614, 55616, 55618, 55620, 55621, 55622); // ensouled cloth and thread
        items(55623, 55625, 55627, 55629, 55631);        // mementos (communion focuses)
        items(range(55634, 55666));                      // candles, glyph records, light records
        items(55667, 55191, 55222, 56141, 56142);        // impure essence, hermodic plate, soul urn, nexus
        // --- Ritual focuses and inputs from older content.
        // Both ourg bones are greater-communion focuses: 14793 (General Graardor) and 4834
        // (Zogre Flesh Eaters), each worth 16 souls - Template:Communion Ritual lists both.
        items(526, 532, 534, 6812, 536, 6729, 30209, 14793, 4834, 35008, 51858, 48075, 18830, 35010);
        items(7936, 4286, 592, 227, 30363, 1734, 33, 2355, 1607);
        // --- Ensoul material focuses: spider silk, mystic and subjugation pieces, wool, algarum.
        items(25835, 25837, 25839, 25841, 25843);
        items(4089, 4091, 4093, 4095, 4097);
        items(24992, 24995, 24998, 25004, 25007);
        // Ensoul material turns the four seasonal wools into ensouled thread (Template:Ensoul
        // Ritual); plain wool and a ball of wool are not focuses and stay pinned only as history.
        items(43977, 43975, 43981, 43979);
        items(1737, 1759, 29864);
        // --- Smelting inputs for the unensouled bars.
        items(2349, 2351, 2353, 2361, 2363, 44838, 44840, 44842);

        // --- Structs: vial alternative, metal-bank alternatives, weapon profiles, set tables,
        //     previous-tier alternatives and the glyph alteration descriptions.
        structs(25676);
        structs(43261, 43262, 43263, 43265, 43266, 43267, 43268, 43269);
        structs(48358, 48359);
        structs(range(48398, 48419));
        structs(range(48426, 48437));
        structs(range(48438, 48449));

        // --- City of Um population and the ritual-site spot/glyph/light creatures.
        npcs(30303, 30304, 30306, 30308, 30314, 30425, 30426);
        npcs(30265, 30266, 30267);
        npcs(range(30430, 30500));
        // --- Scenery: soul forge, furnace, anvils, bank, ritual site, well, chest, storage, shop.
        objects(127311, 127312, 127313, 127271, 126520, 126833, 126834, 126997);
        objects(127273, 127314, 127315, 127316, 127317, 127318, 127319, 127375, 127225);
        objects(range(127320, 127368));
        objects(128807, 127376);
        // --- Sequences used by the auto-attack profile and the ritual/forge loops.
        sequences(35449, 18292, 35454, 32626, 22143);

        StringBuilder out = new StringBuilder();
        out.append("# Necromancy (skill 28) fourth-pass cache bindings for revision 950.\n");
        out.append("# Regenerate with: s4_probe necromancy tools/necromancy/NecromancyPinProbe.java NecromancyPinProbe\n");
        out.append("# Index shifts: item 19/8, npc 18/7, object 16/8, sequence 20/7, struct 22/5.\n");
        out.append("revision=950\n");
        for (Map.Entry<String, String> e : pins.entrySet())
            out.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        System.out.println(out);
        System.out.println("### PINS=" + pins.size() + " MISSING=" + missing.size() + " " + missing);
    }
}
