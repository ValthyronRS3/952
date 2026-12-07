import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Magic dump tool. Reads the standard spellbook out of the read-only 950 cache and
 * writes the tables and SHA-256 pins the runtime verifies:
 *
 *   resources/native950/magic-spells-950.tsv        every standard-book spell struct
 *   resources/native950/magic-bolts-950.tsv         Enchant Crossbow Bolt recipes (enum 6761 + bakriminel)
 *   resources/native950/magic-fourthpass-950.properties   pins for every id the runtime binds
 *
 * The jewellery and bone tables are hand-authored from the wiki (Enchantment spells, Bones to
 * Bananas) and this tool only pins and name-checks their ids.
 *
 * Usage: s4_probe magic tools/MagicFourthPassProbe.java MagicFourthPassProbe &lt;worktree&gt;
 */
public class MagicFourthPassProbe {

    // Rune parameter -> rune item id (dumps/items.txt).
    static final int[][] RUNE_PARAMS = {
        {2898, 556}, {2900, 555}, {2899, 557}, {2901, 554}, {2902, 558}, {2903, 559},
        {2904, 562}, {2905, 560}, {2906, 565}, {2907, 566}, {2908, 9075}, {2909, 561},
        {2910, 564}, {2911, 563}, {2912, 21773}
    };

    /** Lvl-1..6 Enchant: spell struct, base jewellery, product (RuneScape Wiki, Enchantment spells). */
    static final int[][] ENCHANTS = {
        // Lvl-1 Enchant (struct 14742)
        {1, 1637, 2550}, {1, 1656, 3853}, {1, 1694, 1727}, {1, 11072, 11074},
        {1, 39322, 39354}, {1, 39326, 39360}, {1, 39324, 39357}, {1, 39328, 39363},
        {1, 39816, 39818},
        // Lvl-2 Enchant (14754)
        {2, 1639, 2552}, {2, 1658, 5521}, {2, 1696, 1729}, {2, 11076, 11079},
        {2, 6041, 6040},
        {2, 39332, 39366}, {2, 39336, 39372}, {2, 39334, 39369}, {2, 39338, 39375},
        // Lvl-3 Enchant (14765)
        {3, 1641, 2568}, {3, 1660, 11194}, {3, 1698, 1725}, {3, 11085, 11088},
        {3, 39342, 39378}, {3, 39346, 39384}, {3, 39344, 39381}, {3, 39348, 39387},
        // Lvl-4 Enchant (14772)
        {4, 1643, 2570}, {4, 1662, 11090}, {4, 1700, 1731}, {4, 11092, 11095},
        // Lvl-5 Enchant (14785)
        {5, 1645, 20659}, {5, 1664, 11105}, {5, 1702, 1712}, {5, 11115, 11118},
        {5, 56406, 56418}, {5, 56408, 56412}, {5, 56410, 56416}, {5, 56404, 56414},
        // Lvl-6 Enchant (14797)
        {6, 6575, 39808}, {6, 6577, 11128}, {6, 6581, 6585}, {6, 11130, 11133},
        {6, 31857, 31869}, {6, 31859, 31872}, {6, 31863, 31875}, {6, 31865, 31878},
        {6, 39810, 39812}, {6, 44546, 44548}, {6, 50460, 50462}
    };
    static final int[] ENCHANT_STRUCTS = {0, 14742, 14754, 14765, 14772, 14785, 14797};

    /** Bones the two conversion spells accept: Prayer value param 238 &lt;= big bones (150). */
    static final int[] BONES = {526, 528, 530, 532, 2859, 3125, 3183, 3185, 3186, 3187};

    /** Unpowered orb, obelisk object and the orb the spell produces (Charge Orb spells). */
    static final int[][] ORBS = {
        {14783, 2152, 573, 3088, 3569, 0}, // Charge Air Orb
        {14771, 2151, 571, 2844, 3422, 0}, // Charge Water Orb
        {14775, 29415, 575, 3085, 9933, 0}, // Charge Earth Orb
        {14780, 74862, 569, 2819, 9828, 0}  // Charge Fire Orb
    };

    static final int[] EXTRA_ITEMS = {
        995, 567, 1963, 6883,
        554, 555, 556, 557, 558, 559, 560, 561, 562, 563, 564, 565, 566, 9075, 21773,
        4694, 4695, 4696, 4697, 4698, 4699,
        1379, 1381, 1383, 1385, 1387, 1389, 1391, 1393, 1395, 1397, 1399, 1401, 1403, 1405, 1407,
        3053, 3054, 6562, 6563, 11736, 11738, 21777, 41885
    };

    static final TreeMap<String, String> PINS = new TreeMap<String, String>();

    static String sha(byte[] b) throws Exception {
        StringBuilder h = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) h.append(String.format("%02x", v & 255));
        return h.toString();
    }
    static byte[] file(int index, int id, int shift) {
        return Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
    }
    static void pin(String kind, int index, int id, int shift) throws Exception {
        byte[] b = file(index, id, shift);
        if (b == null) { System.out.println("MISSING " + kind + "." + id); return; }
        PINS.put(kind + "." + id, sha(b));
    }
    static int sp(RS3GeneralRequirementMap m, int key) {
        Object v = m.getValues() == null ? null : m.getValues().get((long) key);
        return v instanceof Integer ? (Integer) v : -1;
    }
    static String ss(RS3GeneralRequirementMap m, int key) {
        Object v = m.getValues() == null ? null : m.getValues().get((long) key);
        return v instanceof String ? (String) v : "";
    }
    static int ip(ItemDefinitions d, int key) {
        Object v = d.clientScriptData == null ? null : d.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : -1;
    }
    static String name(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d == null || d.name == null ? "?" : d.name;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Path worktree = Paths.get(args.length > 1 ? args[1]
                : "C:\\Users\\developer\\Desktop\\950RevTest\\temp\\skills4\\wt\\magic");
        Path resources = worktree.resolve("resources").resolve("native950");

        // ---- spells -------------------------------------------------------------------------
        RS3ClientScriptMap book = RS3ClientScriptMap.getMap(6740);
        TreeSet<Integer> structs = new TreeSet<Integer>();
        for (Object v : book.getValues().values()) if (v instanceof Integer) structs.add((Integer) v);
        pin("enum", 17, 6740, 8);
        pin("enum", 17, 6761, 8);

        List<String> rows = new ArrayList<String>();
        TreeSet<Integer> sequences = new TreeSet<Integer>();
        for (int id : structs) {
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(id);
            if (m.getValues() == null || m.getValues().isEmpty()) continue;
            int spellbook = sp(m, 2871);
            if (spellbook != 0) continue; // standard spellbook only (1 ancient, 2 lunar, 3 every book)
            String spellName = ss(m, 2794);
            if (spellName.isEmpty()) continue;
            int level = sp(m, 2807), type = sp(m, 2880), category = sp(m, 5542);
            int element = sp(m, 2873), autocast = sp(m, 2874), cooldown = sp(m, 2796);
            int damage10 = sp(m, 2877), scaleCap = sp(m, 2879), xp10 = sp(m, 2891);
            int members = sp(m, 2809), anim = sp(m, 2914), alt = sp(m, 2919), graphic = sp(m, 2920);
            int onItem = sp(m, 2875), backpack = sp(m, 2876), noTarget = sp(m, 2913);
            int tile = sp(m, 2941);
            int plane = tile <= 0 ? -1 : tile >>> 28, tx = tile <= 0 ? -1 : (tile >> 14) & 16383,
                    ty = tile <= 0 ? -1 : tile & 16383;
            StringBuilder runes = new StringBuilder();
            for (int[] pair : RUNE_PARAMS) {
                int count = sp(m, pair[0]);
                runes.append('\t').append(count < 0 ? 0 : count);
            }
            rows.add(id + "\t" + spellName + "\t" + spellbook + "\t" + category + "\t" + type + "\t" + level
                    + "\t" + (members < 0 ? 0 : members) + "\t" + (element < 0 ? 0 : element)
                    + "\t" + (autocast < 0 ? 0 : autocast) + "\t" + (cooldown < 0 ? 0 : cooldown)
                    + "\t" + (damage10 < 0 ? 0 : damage10) + "\t" + (scaleCap < 0 ? 0 : scaleCap)
                    + "\t" + (xp10 < 0 ? 0 : xp10) + runes
                    + "\t" + anim + "\t" + alt + "\t" + graphic
                    + "\t" + (onItem == 1 ? 1 : 0) + "\t" + (backpack == 1 ? 1 : 0) + "\t" + (noTarget == 1 ? 1 : 0)
                    + "\t" + plane + "\t" + tx + "\t" + ty
                    + "\t" + (sp(m, 2872) == 1 ? 1 : 0)
                    + "\t" + (sp(m, 2883) == 1 ? 1 : 0) + "\t" + Math.max(0, sp(m, 2884))
                    + "\t" + (sp(m, 2886) == 1 ? 1 : 0) + "\t" + Math.max(0, sp(m, 8115)));
            pin("struct", 22, id, 5);
            if (anim >= 0) sequences.add(anim);
            if (alt >= 0) sequences.add(alt);
        }
        for (int id : sequences) pin("sequence", 20, id, 7);

        PrintWriter spellFile = new PrintWriter(Files.newBufferedWriter(
                resources.resolve("magic-spells-950.tsv"), StandardCharsets.ISO_8859_1));
        spellFile.println("# Standard-spellbook spells of the 950 cache, generated by tools/MagicFourthPassProbe.java.");
        spellFile.println("# Source: enum 6740 (spell slot -> struct) and the struct params the RuneScape Wiki");
        spellFile.println("# Infobox Spell |id= field points at: 2794 name, 2871 book, 5542 category (10 combat,");
        spellFile.println("# 2 skilling, 1 teleport), 2880 type (0 combat, 1 teleport, 2 skilling, 4 home, 5 ability),");
        spellFile.println("# 2807 level, 2809 members, 2873 element, 2874 autocast, 2796 cooldown ticks,");
        spellFile.println("# 2877 base damage x10, 2879 damage scale cap, 2891 cast XP x10, 2898-2912 rune counts,");
        spellFile.println("# 2914/2919 cast sequences, 2920 graphic, 2875 cast-on-item, 2876 backpack item,");
        spellFile.println("# 2913 no target, 2941 packed arrival tile (plane<<28 | x<<14 | y) and 2872, the flag");
        spellFile.println("# the cache sets on exactly the twenty air/water/earth/fire Strike-to-Surge rows and on");
        spellFile.println("# no other DAMAGING combat spell (Slayer Dart, Divine Storm, Storm of Armadyl and Crumble");
        spellFile.println("# Undead all omit it), which with 2874/2877 makes it the elemental-ladder discriminator;");
        spellFile.println("# the cache also sets 2872 on the nine curses and binds and on three skilling rows. The");
        spellFile.println("# last four columns are 2883/2884 (bind flag and the ticks a creature is held) and");
        spellFile.println("# 2886/8115 (curse flag and the seconds its debuff lasts).");
        spellFile.println("struct\tname\tbook\tcategory\ttype\tlevel\tmembers\telement\tautocast\tcooldown\tdamage10\tscaleCap\txp10"
                + "\tair\twater\tearth\tfire\tmind\tbody\tchaos\tdeath\tblood\tsoul\tastral\tnature\tcosmic\tlaw\tarmadyl"
                + "\tanim\taltAnim\tgraphic\tonItem\tbackpackItem\tnoTarget\tplane\tx\ty\tbasic"
                + "\tbind\tfreezeTicks\tcurse\tcurseSeconds");
        for (String row : rows) spellFile.println(row);
        spellFile.close();
        System.out.println("spells written: " + rows.size());

        // ---- enchant crossbow bolt ---------------------------------------------------------
        RS3ClientScriptMap bolts = RS3ClientScriptMap.getMap(6761);
        TreeSet<Integer> products = new TreeSet<Integer>();
        for (Object v : bolts.getValues().values()) if (v instanceof Integer) products.add((Integer) v);
        System.out.println("enum 6761 products: " + products);
        // Bakriminel enchanted bolts carry the same recipe params but are not listed in the enum.
        for (int id = 0; id < 70000; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (RuntimeException skip) { continue; }
            if (d == null || !d.loaded || d.name == null || d.isNoted()) continue;
            if (ip(d, 2696) != 4 || ip(d, 2640) != 4) continue;  // production skill/category 4 = Magic
            if (ip(d, 2645) < 1 || ip(d, 2697) < 0) continue;
            if (!d.name.toLowerCase(Locale.ROOT).contains("bolts (e)")) continue;
            products.add(id);
        }
        PrintWriter boltFile = new PrintWriter(Files.newBufferedWriter(
                resources.resolve("magic-bolts-950.tsv"), StandardCharsets.ISO_8859_1));
        boltFile.println("# Enchant Crossbow Bolt recipes, generated by tools/MagicFourthPassProbe.java.");
        boltFile.println("# Every enchanted-bolt item carries its own recipe: 2640/2696 category and skill (4 =");
        boltFile.println("# Magic in the cache's own production numbering, 19 = Fletching), 2645 level,");
        boltFile.println("# 2697 XP x10, 2653 output count, 2655+n inputs, 2665+n input amounts. Enum 6761 lists");
        boltFile.println("# the eleven ordinary products; the bakriminel rows carry the same params.");
        boltFile.println("product\tname\tbase\tlevel\txp10\tcount\tair\twater\tearth\tfire\tmind\tbody\tchaos\tdeath\tblood\tsoul\tastral\tnature\tcosmic\tlaw\tarmadyl");
        int boltRows = 0;
        for (int product : products) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(product);
            if (d == null || !d.loaded) continue;
            int level = ip(d, 2645), xp10 = ip(d, 2697), count = ip(d, 2653);
            int base = -1;
            Map<Integer, Integer> runes = new LinkedHashMap<Integer, Integer>();
            for (int n = 0; n < 10; n++) {
                int input = ip(d, 2655 + n), amount = ip(d, 2665 + n);
                if (input < 1 || amount < 1) continue;
                boolean rune = false;
                for (int[] pair : RUNE_PARAMS) if (pair[1] == input) rune = true;
                if (rune) runes.put(input, amount); else if (base < 0) base = input;
            }
            if (base < 0 || level < 1 || xp10 < 0 || count < 1) { System.out.println("bolt row skipped " + product); continue; }
            StringBuilder cost = new StringBuilder();
            for (int[] pair : RUNE_PARAMS) {
                Integer amount = runes.get(pair[1]);
                cost.append('\t').append(amount == null ? 0 : amount.intValue());
            }
            boltFile.println(product + "\t" + d.name + "\t" + base + "\t" + level + "\t" + xp10 + "\t" + count + cost);
            pin("item", 19, product, 8);
            pin("item", 19, base, 8);
            boltRows++;
        }
        boltFile.close();
        System.out.println("bolt recipes written: " + boltRows);

        // ---- lectern tablets ------------------------------------------------------------------
        // Enum 681 is the cache's own production-category -> skill map and sends category 4 to skill 6
        // (Magic); every one of the 49 lectern products of enum 8083 carries 2640 = 4, so tablet making
        // is a Magic method, not a Construction one. Level 2645, experience 2697 x10 and the soft clay
        // plus runes in 2655+n / 2665+n are read exactly like every other production record. Params
        // 2641-2644 with values 2646-2649 are extra requirement type/value pairs (the lectern tier and,
        // on the Ancient and Lunar rows, their spellbook quest) that this pass does not decode.
        pin("enum", 17, 8083, 8);
        pin("sequence", 20, 3652, 7);
        RS3ClientScriptMap lecternProducts = RS3ClientScriptMap.getMap(8083);
        PrintWriter tabletFile = new PrintWriter(Files.newBufferedWriter(
                resources.resolve("magic-tablets-950.tsv"), StandardCharsets.ISO_8859_1));
        tabletFile.println("# Lectern tablet recipes, generated by tools/MagicFourthPassProbe.java from enum 8083.");
        tabletFile.println("# Production category and skill 2640/2696 = 4, which enum 681 maps to skill 6 Magic.");
        tabletFile.println("# level 2645, xp10 2697, then the inputs of 2655+n / 2665+n (always soft clay 1761 plus");
        tabletFile.println("# the spell's runes). gated = the record carries an extra requirement type in 2641-2644.");
        tabletFile.println("product	name	level	xp10	gated	inputs");
        int tabletRows = 0, skippedTablets = 0;
        for (Object value : new TreeMap<Long, Object>(lecternProducts.getValues()).values()) {
            if (!(value instanceof Integer)) continue;
            int product = (Integer) value;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(product);
            if (d == null || !d.loaded || d.name == null) continue;
            int level = ip(d, 2645), xp10 = ip(d, 2697);
            if (ip(d, 2640) != 4 || ip(d, 2696) != 4 || level < 1 || xp10 < 0) { skippedTablets++; continue; }
            StringBuilder inputs = new StringBuilder();
            for (int n = 0; n < 10; n++) {
                int input = ip(d, 2655 + n), amount = ip(d, 2665 + n);
                if (input < 1 || amount < 1) continue;
                if (inputs.length() > 0) inputs.append(',');
                inputs.append(input).append('x').append(amount);
            }
            if (inputs.length() == 0) { skippedTablets++; continue; }
            boolean gated = ip(d, 2641) > 0 || ip(d, 2642) > 0 || ip(d, 2643) > 0 || ip(d, 2644) > 0;
            tabletFile.println(product + "	" + d.name + "	" + level + "	" + xp10 + "	"
                    + (gated ? 1 : 0) + "	" + inputs);
            pin("item", 19, product, 8);
            for (int n = 0; n < 10; n++) { int input = ip(d, 2655 + n); if (input > 0) pin("item", 19, input, 8); }
            tabletRows++;
        }
        tabletFile.close();
        System.out.println("tablet recipes written: " + tabletRows + " (skipped " + skippedTablets + ")");

        PrintWriter lecternFile = new PrintWriter(Files.newBufferedWriter(
                resources.resolve("magic-lecterns-950.tsv"), StandardCharsets.ISO_8859_1));
        lecternFile.println("# Every 950 object named exactly \"Lectern\". The server has no player-owned house, so");
        lecternFile.println("# it cannot tell a house lectern from scenery; soft clay on any of them makes tablets.");
        lecternFile.println("object	name");
        int lecterns = 0;
        for (int id = 0; id < 140000; id++) {
            ObjectDefinitions o;
            try { o = ObjectDefinitions.getObjectDefinitions(id); } catch (RuntimeException skip) { continue; }
            if (o == null || !o.loaded || o.name == null || !"Lectern".equals(o.name)) continue;
            lecternFile.println(id + "	" + o.name);
            pin("object", 16, id, 8);
            lecterns++;
        }
        lecternFile.close();
        System.out.println("lectern objects written: " + lecterns);

        // ---- jewellery ----------------------------------------------------------------------
        PrintWriter enchantFile = new PrintWriter(Files.newBufferedWriter(
                resources.resolve("magic-enchanting-950.tsv"), StandardCharsets.ISO_8859_1));
        enchantFile.println("# Lvl-1..6 Enchant jewellery, from the RuneScape Wiki 'Enchantment spells' table and");
        enchantFile.println("# the item ids of dumps/items.txt; every id is pinned in magic-fourthpass-950.properties.");
        enchantFile.println("# The cache groups the bases by item param 4800 but stores no product link.");
        enchantFile.println("spell\tstruct\tbase\tbaseName\tproduct\tproductName");
        for (int[] row : ENCHANTS) {
            enchantFile.println(row[0] + "\t" + ENCHANT_STRUCTS[row[0]] + "\t" + row[1] + "\t" + name(row[1])
                    + "\t" + row[2] + "\t" + name(row[2]));
            pin("item", 19, row[1], 8);
            pin("item", 19, row[2], 8);
        }
        enchantFile.close();
        System.out.println("enchant rows written: " + ENCHANTS.length);

        // ---- bones ---------------------------------------------------------------------------
        PrintWriter boneFile = new PrintWriter(Files.newBufferedWriter(
                resources.resolve("magic-bones-950.tsv"), StandardCharsets.ISO_8859_1));
        boneFile.println("# Bones that Bones to Bananas and Bones to Peaches convert: 'any bones up to and");
        boneFile.println("# including big bones' (RuneScape Wiki, Bones to Bananas, 4 November 2019 update), i.e.");
        boneFile.println("# every unnoted bone with a Bury option whose Prayer value (item param 238) is at most");
        boneFile.println("# the 150 of big bones. The duplicate Dungeoneering/minigame copies are excluded.");
        boneFile.println("bone\tname\tprayerValue10");
        for (int id : BONES) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            boneFile.println(id + "\t" + d.name + "\t" + ip(d, 238));
            pin("item", 19, id, 8);
        }
        boneFile.close();

        // ---- objects, orbs and the remaining item pins -----------------------------------------
        for (int[] orb : ORBS) {
            pin("object", 16, orb[1], 8);
            pin("item", 19, orb[2], 8);
            ObjectDefinitions o = ObjectDefinitions.getObjectDefinitions(orb[1]);
            ItemDefinitions produced = ItemDefinitions.getItemDefinitions(orb[2]);
            System.out.println("orb spell=" + orb[0] + " object=" + orb[1] + " (" + (o == null ? "?" : o.name)
                    + ") product=" + orb[2] + " (" + produced.name + ") level=" + ip(produced, 2645)
                    + " xp10=" + ip(produced, 2697) + " tile=" + orb[3] + "," + orb[4] + "," + orb[5]);
        }
        for (int id : EXTRA_ITEMS) pin("item", 19, id, 8);
        // Superheat: every ore and bar the furnace rows use.
        for (com.rs.game.player.client.Native950Production.Recipe recipe
                : com.rs.game.player.client.Native950Smelting.recipes()) {
            for (com.rs.game.item.Item input : recipe.consumed()) pin("item", 19, input.getId(), 8);
            for (com.rs.game.item.Item output : recipe.produced()) pin("item", 19, output.getId(), 8);
        }
        // Teleport and skilling-cast sequences the runtime plays outside the spell structs.
        // Teleport rise/land and the 910 enchant sequences the enchant structs do not carry.
        for (int id : new int[] {8939, 8941, 719, 720, 721}) pin("sequence", 20, id, 7);

        PrintWriter pinFile = new PrintWriter(Files.newBufferedWriter(
                resources.resolve("magic-fourthpass-950.properties"), StandardCharsets.ISO_8859_1));
        pinFile.println("# SHA-256 of the raw 950 definition bytes for every id the Magic fourth pass binds.");
        pinFile.println("# Generated by tools/MagicFourthPassProbe.java. Index/shift per kind: item 19/8,");
        pinFile.println("# object 16/8, sequence 20/7, enum 17/8, struct 22/5.");
        for (Map.Entry<String, String> entry : PINS.entrySet())
            pinFile.println(entry.getKey() + "=" + entry.getValue());
        pinFile.close();
        System.out.println("pins written: " + PINS.size());
    }
}
