import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Map;
import java.util.TreeMap;

/**
 * Read-only round-2 prayers probe.
 *
 * <p>{@code icons} - every 950 NPC definition's opcode-102 head-icon (sprite group, file) pairs,
 * with a histogram of the sprite groups actually used, so the prayer/skull head-icon groups are
 * taken from the cache rather than inherited from the 910 source. Also prints the sprite index's
 * file counts for the groups it finds.
 *
 * <p>{@code necro} - the prayer-catalogue rows the previous pass refused by name (the Necromancy
 * rows and the codex prayers): struct id, name, tier flag, Prayer level, extra skill requirement
 * and the preset bit, for both books.
 *
 * <p>{@code pins} - SHA-256 pins for everything this stream binds.
 *
 * Usage: t5_probe prayers2 tools/prayer/PrayerIconProbe.java PrayerIconProbe [icons|necro|pins]
 */
public class PrayerIconProbe {

    static final int SPRITES_INDEX = 8;
    static final long TIER_FLAG = 2961L, TIER1 = 2964L, TIER2 = 2966L, TIER3 = 2968L,
            TIER2_LEVEL = 2965L, TIER3_LEVEL = 2967L, NAME = 2794L, LEVEL = 2807L,
            EXTRA_SKILL = 6743L, EXTRA_LEVEL = 6744L, REFUSAL = 2808L, PRESET_BIT = 6670L;

    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String mode = args.length > 1 ? args[1] : "icons";
        if (mode.equals("icons")) icons();
        else if (mode.equals("iconmap")) iconmap(args.length > 2 ? Integer.parseInt(args[2]) : 440);
        else if (mode.equals("necro")) necro();
        else if (mode.equals("params")) params(args);
        else if (mode.equals("items")) items(args);
        else if (mode.equals("iface")) iface(args);
        else pins();
        System.exit(0);
    }

    static void icons() {
        TreeMap<Integer, Integer> groups = new TreeMap<Integer, Integer>();
        TreeMap<Integer, String> firstUser = new TreeMap<Integer, String>();
        TreeMap<Integer, Integer> maxFile = new TreeMap<Integer, Integer>();
        int scanned = 0, withIcons = 0;
        int size = Utils.getNPCDefinitionsSize();
        for (int id = 0; id < size; id++) {
            NPCDefinitions definition;
            try { definition = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (definition == null || definition.headIconsArchiveIds == null) continue;
            scanned++;
            boolean any = false;
            for (int slot = 0; slot < definition.headIconsArchiveIds.length; slot++) {
                int group = definition.headIconsArchiveIds[slot];
                if (group < 0) continue;
                any = true;
                Integer count = groups.get(group);
                groups.put(group, count == null ? 1 : count + 1);
                int file = definition.headIconsFileIds[slot];
                Integer best = maxFile.get(group);
                if (best == null || file > best) maxFile.put(group, file);
                if (!firstUser.containsKey(group))
                    firstUser.put(group, id + " \"" + definition.name + "\" slot " + slot + " file " + file);
            }
            if (any) withIcons++;
        }
        System.out.println("npc definitions with an opcode-102 record: " + scanned + ", of which with a real icon: " + withIcons);
        for (Map.Entry<Integer, Integer> entry : groups.entrySet()) {
            int group = entry.getKey();
            int files = -1;
            try { files = Cache.STORE.getIndexes()[SPRITES_INDEX].getLastFileId(group); } catch (RuntimeException absent) { }
            System.out.println("  sprite group " + group + ": used " + entry.getValue() + " times, highest file id "
                    + maxFile.get(group) + ", sprite index lastFileId " + files + ", first user npc " + firstUser.get(group));
        }
    }

    /** Which creatures wear each file of one head-icon sprite group; the file id is the icon. */
    static void iconmap(int group) {
        TreeMap<Integer, StringBuilder> users = new TreeMap<Integer, StringBuilder>();
        TreeMap<Integer, Integer> counts = new TreeMap<Integer, Integer>();
        int size = Utils.getNPCDefinitionsSize();
        for (int id = 0; id < size; id++) {
            NPCDefinitions definition;
            try { definition = NPCDefinitions.getNPCDefinitions(id); } catch (RuntimeException broken) { continue; }
            if (definition == null || definition.headIconsArchiveIds == null) continue;
            for (int slot = 0; slot < definition.headIconsArchiveIds.length; slot++) {
                if (definition.headIconsArchiveIds[slot] != group) continue;
                int file = definition.headIconsFileIds[slot];
                Integer count = counts.get(file);
                counts.put(file, count == null ? 1 : count + 1);
                StringBuilder names = users.get(file);
                if (names == null) users.put(file, names = new StringBuilder());
                if (names.length() < 90) names.append(names.length() == 0 ? "" : ", ").append(definition.name).append("(").append(id).append(")");
            }
        }
        for (Map.Entry<Integer, StringBuilder> entry : users.entrySet())
            System.out.println("group " + group + " file " + entry.getKey() + ": " + counts.get(entry.getKey()) + " npcs - " + entry.getValue());
    }

    /** Component counts of the named interfaces, for a drop-down hash check. */
    static void iface(String[] args) {
        for (int i = 2; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            int size = -1;
            try { size = Utils.getInterfaceDefinitionsComponentsSize(id); } catch (RuntimeException absent) { }
            System.out.println("interface " + id + " components=" + size
                    + " files=" + Cache.STORE.getIndexes()[3].getLastFileId(id));
            if (args.length > i + 1 && args[i + 1].startsWith("@")) {
                String[] wanted = args[++i].substring(1).split(",");
                com.rs.cache.loaders.IComponentDefinitions[] face = com.rs.cache.loaders.IComponentDefinitions.getInterface(id);
                for (String one : wanted) {
                    int component = Integer.parseInt(one);
                    com.rs.cache.loaders.IComponentDefinitions row = component < face.length ? face[component] : null;
                    System.out.println("  " + id + ":" + component + " -> " + (row == null ? "ABSENT"
                            : "type=" + row.type + " ops=" + java.util.Arrays.toString(row.ops)
                              + " onOptHook=" + (row.onOptHook == null ? "none" : java.util.Arrays.toString(row.onOptHook))));
                }
            }
        }
    }

    /** Inventory option names and the SHA-256 pin of the named items. */
    static void items(String[] args) throws Exception {
        for (int i = 2; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            com.rs.cache.loaders.ItemDefinitions definition = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id);
            byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
            System.out.println("item " + id + " \"" + (definition == null ? null : definition.getName()) + "\" options="
                    + java.util.Arrays.toString(definition == null ? null : definition.inventoryOptions)
                    + " ground=" + java.util.Arrays.toString(definition == null ? null : definition.groundOptions)
                    + " stackable=" + (definition != null && definition.isStackable())
                    + "\n  item." + id + "=" + sha(raw));
        }
    }

    /** Every param of the named structs, so an unlock/availability parameter is found, not guessed. */
    static void params(String[] args) {
        for (int i = 2; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            GeneralRequirementMap struct = GeneralRequirementMap.getMap(id);
            System.out.println("struct " + id + " -> " + (struct == null ? "ABSENT" : new TreeMap<Object, Object>(struct.getValues()).toString()));
        }
    }

    static void necro() {
        for (int book = 0; book < 2; book++) {
            int enumId = book == 0 ? 6759 : 6760;
            ClientScriptMap map = ClientScriptMap.getMap(enumId);
            System.out.println("=== enum " + enumId + " size " + map.getSize());
            for (int row = 0; row < map.getSize(); row++) {
                GeneralRequirementMap base = GeneralRequirementMap.getMap(map.getIntValue(row));
                boolean tiered = base.getValues().containsKey(TIER_FLAG) && base.getIntValue(TIER_FLAG) == 1;
                GeneralRequirementMap named = tiered ? GeneralRequirementMap.getMap(base.getIntValue(TIER1)) : base;
                StringBuilder line = new StringBuilder();
                line.append("row ").append(row).append(" struct ").append(base.getId())
                        .append(" \"").append(named == null ? null : named.getStringValue(NAME)).append("\"")
                        .append(tiered ? " TIERED" : "")
                        .append(" bit=").append(base.getValues().containsKey(PRESET_BIT) ? base.getIntValue(PRESET_BIT) : -1);
                appendRequirement(line, " base", base);
                if (tiered) {
                    appendTier(line, base, TIER1, -1);
                    appendTier(line, base, TIER2, base.getIntValue(TIER2_LEVEL));
                    appendTier(line, base, TIER3, base.getIntValue(TIER3_LEVEL));
                }
                System.out.println(line);
            }
        }
    }

    private static void appendTier(StringBuilder line, GeneralRequirementMap base, long key, int at) {
        if (!base.getValues().containsKey(key)) return;
        GeneralRequirementMap tier = GeneralRequirementMap.getMap(base.getIntValue(key));
        if (tier == null) return;
        line.append(" | tier").append(at < 0 ? "" : "@" + at).append(" ").append(tier.getId())
                .append(" \"").append(tier.getStringValue(NAME)).append("\"");
        appendRequirement(line, "", tier);
    }

    private static void appendRequirement(StringBuilder line, String prefix, GeneralRequirementMap map) {
        if (map == null) return;
        if (map.getValues().containsKey(LEVEL)) line.append(prefix).append(" prayer=").append(map.getIntValue(LEVEL));
        if (map.getValues().containsKey(EXTRA_SKILL))
            line.append(" skill").append(map.getIntValue(EXTRA_SKILL)).append("=").append(map.getIntValue(EXTRA_LEVEL));
        if (map.getValues().containsKey(REFUSAL)) line.append(" refusal=\"").append(map.getStringValue(REFUSAL)).append("\"");
    }

    /** The prayer-r2 pin file, in the project's index.group.file form. */
    static final int[] PIN_ITEMS = {39584, 57156, 57544};
    static final int[] PIN_SPRITES = {439, 440};
    static final int[] PIN_STRUCTS = {
        48364, 48365, 48366, 48367,   // Decay and its three tiers
        48360, 48361, 48362, 48363,   // Hand of Judgement and its three tiers
        48369, 48368, 50228, 50077,   // Protect from Necromancy, Sanctity, Eclipsed Soul, Divine Rage
        48370, 48371, 48372,          // Sap Necromancy Attack/Strength, Deflect Necromancy
        48373, 48374, 48375, 48376,   // Leech Necromancy Attack/Strength, Sorrow, Ruination
        32278, 29241                  // Superheat Form, Chronicle Attraction
    };

    static void pins() throws Exception {
        System.out.println("# Round-2 prayers stream (2026-09-21): SHA-256 pins of every cache file the Necromancy");
        System.out.println("# prayer rows, the codex unlock route, the two Seren skilling curses and the overhead");
        System.out.println("# head-icon block depend on. Generated by tools/prayer/PrayerIconProbe.java pins and");
        System.out.println("# re-hashed at startup by Native950PrayerPins.verify().");
        System.out.println("# 8.<group>.0 sprite groups (439 skull, 440 prayer/curse overheads),");
        System.out.println("# 19.<id>>>>8>.<id&255> item definitions (the three codices),");
        System.out.println("# 22.<id>>>>5>.<id&31> prayer-catalogue structs.");
        for (int group : PIN_SPRITES) {
            byte[] raw = file(SPRITES_INDEX, group, 0);
            System.out.println("8." + group + ".0=" + sha(raw));
        }
        for (int id : PIN_ITEMS) {
            byte[] raw = file(19, id >>> 8, id & 255);
            System.out.println("19." + (id >>> 8) + "." + (id & 255) + "=" + sha(raw));
        }
        for (int id : PIN_STRUCTS) {
            byte[] raw = file(22, id >>> 5, id & 31);
            System.out.println("22." + (id >>> 5) + "." + (id & 31) + "=" + sha(raw));
        }
    }

    static byte[] file(int index, int group, int child) {
        try { return Cache.STORE.getIndexes()[index].getFile(group, child); }
        catch (RuntimeException absent) { return null; }
    }

    static String sha(byte[] bytes) throws Exception {
        if (bytes == null) return null;
        StringBuilder text = new StringBuilder();
        for (byte value : MessageDigest.getInstance("SHA-256").digest(bytes)) text.append(String.format("%02x", value & 255));
        return text.toString();
    }
}
