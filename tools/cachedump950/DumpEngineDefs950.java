package com.rs.cache.loaders;

import com.rs.cache.Cache;
import com.rs.cache.modern.FlatCacheRepository;
import com.rs.network.io.InputStream;
import java.io.BufferedWriter;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

/**
 * Read-only full definition dump of items, NPCs, objects, sequences (animations) and render
 * animations (BAS) from the 950 flat cache, using the engine's own strict 950 decoders (the
 * ones derived from the 950 client; every record must end exactly on its terminator).
 *
 * <p>Each definition is written as one JSON object per line. Fields are the engine's decoded
 * fields, and only those that differ from a definition decoded from an empty record are
 * written, so defaults are left out. Nothing is written to the cache.
 *
 * <p>Usage: DumpEngineDefs950 &lt;flat cache&gt; &lt;output dir&gt; [type ...]
 */
public final class DumpEngineDefs950 {
    private interface Decoder { Object decode(int id, byte[] data) throws Exception; }

    private final FlatCacheRepository cache;
    private final Path out;
    private final Map<String, Object> report = new LinkedHashMap<>();
    private final List<Map<String, Object>> errors = new ArrayList<>();

    private DumpEngineDefs950(Path cachePath, Path out) throws Exception {
        this.cache = new FlatCacheRepository(cachePath);
        Cache.initFlatReadOnly(cachePath);
        this.out = out;
        Files.createDirectories(out);
        report.put("generatedUtc", Instant.now().toString());
        report.put("cache", cachePath.toAbsolutePath().normalize().toString());
    }

    // ------------------------------------------------------------------------------ decoders

    private static final Constructor<ObjectDefinitions> OBJECT_CTOR;
    private static final Method OBJECT_LOOP;
    private static final Field OBJECT_ID;
    static {
        try {
            OBJECT_CTOR = ObjectDefinitions.class.getDeclaredConstructor();
            OBJECT_CTOR.setAccessible(true);
            OBJECT_LOOP = ObjectDefinitions.class.getDeclaredMethod("readValueLoop", InputStream.class);
            OBJECT_LOOP.setAccessible(true);
            OBJECT_ID = ObjectDefinitions.class.getDeclaredField("id");
            OBJECT_ID.setAccessible(true);
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** Same path as ObjectDefinitions.getObjectDefinitions on the flat cache, minus the global cache map. */
    private static ObjectDefinitions decodeObject(int id, byte[] data) throws Exception {
        ObjectDefinitions def = OBJECT_CTOR.newInstance();
        OBJECT_ID.setInt(def, id);
        try {
            OBJECT_LOOP.invoke(def, new InputStream(data, true));
        } catch (InvocationTargetException e) {
            throw (Exception) e.getCause();
        }
        return def;
    }

    private static Decoder decoderFor(String type) {
        switch (type) {
            case "items": return (id, d) -> ItemDefinitions.decodeStrict947(id, d, null);
            case "npcs": return (id, d) -> NPCDefinitions.decodeStrict947(id, d, null);
            case "objects": return DumpEngineDefs950::decodeObject;
            case "sequences": return (id, d) -> AnimationDefinitions.decodeStrict947(id, d, null);
            case "bas": return (id, d) -> RenderAnimDefinitions.decodeStrict947(id, d, null);
            default: throw new IllegalArgumentException(type);
        }
    }

    // index, config group (-1 = whole index), id shift
    private static int[] source(String type) {
        switch (type) {
            case "items": return new int[] {19, -1, 8};
            case "npcs": return new int[] {18, -1, 7};
            case "objects": return new int[] {16, -1, 8};
            case "sequences": return new int[] {20, -1, 7};
            case "bas": return new int[] {2, 32, 0};
            default: throw new IllegalArgumentException(type);
        }
    }

    // ------------------------------------------------------------------------------- fields

    /** Engine bookkeeping that is not cache data. */
    private static final Set<String> SKIP = new HashSet<>(Arrays.asList("loaded", "id"));

    private static List<Field> fields(Class<?> c) {
        List<Field> out = new ArrayList<>();
        for (Field f : c.getDeclaredFields()) {
            int m = f.getModifiers();
            if (Modifier.isStatic(m) || f.isSynthetic() || SKIP.contains(f.getName())) continue;
            f.setAccessible(true);
            out.add(f);
        }
        return out;
    }

    // --------------------------------------------------------------------------------- json

    private static void str(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (ch < 0x20) b.append(String.format("\\u%04x", (int) ch));
                    else b.append(ch);
            }
        }
        b.append('"');
    }

    private static void json(StringBuilder b, Object v, int depth) throws IllegalAccessException {
        if (v == null) { b.append("null"); return; }
        if (v instanceof String) { str(b, (String) v); return; }
        if (v instanceof Character) { str(b, v.toString()); return; }
        if (v instanceof Boolean || v instanceof Integer || v instanceof Long || v instanceof Short || v instanceof Byte) {
            b.append(v); return;
        }
        if (v instanceof Float || v instanceof Double) {
            double d = ((Number) v).doubleValue();
            if (Double.isNaN(d) || Double.isInfinite(d)) str(b, v.toString()); else b.append(v);
            return;
        }
        if (v instanceof Enum) { str(b, ((Enum<?>) v).name()); return; }
        if (v.getClass().isArray()) {
            b.append('[');
            int n = Array.getLength(v);
            for (int i = 0; i < n; i++) { if (i > 0) b.append(','); json(b, Array.get(v, i), depth + 1); }
            b.append(']');
            return;
        }
        if (v instanceof Map) {
            b.append('{');
            boolean first = true;
            Map<?, ?> m = (Map<?, ?>) v;
            List<Object> keys = new ArrayList<>(m.keySet());
            keys.sort((x, y) -> (x instanceof Number && y instanceof Number)
                    ? Long.compare(((Number) x).longValue(), ((Number) y).longValue()) : String.valueOf(x).compareTo(String.valueOf(y)));
            for (Object k : keys) {
                if (!first) b.append(',');
                first = false;
                str(b, String.valueOf(k)); b.append(':'); json(b, m.get(k), depth + 1);
            }
            b.append('}');
            return;
        }
        if (v instanceof Collection) {
            b.append('[');
            boolean first = true;
            for (Object o : (Collection<?>) v) { if (!first) b.append(','); first = false; json(b, o, depth + 1); }
            b.append(']');
            return;
        }
        if (depth > 4) { str(b, v.toString()); return; }
        // A small value object (e.g. a decoded sub-record): its own non-static fields.
        b.append('{');
        boolean first = true;
        for (Field f : fields(v.getClass())) {
            if (!first) b.append(',');
            first = false;
            str(b, f.getName()); b.append(':'); json(b, f.get(v), depth + 1);
        }
        b.append('}');
    }

    // ---------------------------------------------------------------------------- items

    private final Map<Integer, ItemDefinitions> items = new HashMap<>();

    private String itemName(int id, Set<Integer> chain) {
        ItemDefinitions d = items.get(id);
        if (d == null || !chain.add(id)) return null;
        String name = d.getName();
        if (d.certTemplateId != -1) name = itemName(d.certId, chain);
        if (d.lendTemplateId != -1) name = itemName(d.lendId, chain);
        if (d.bindTemplateId != -1) name = itemName(d.bindId, chain);
        if (d.shardTemplateId != -1) { ItemDefinitions s = items.get(d.shardId); name = s == null ? null : s.shardName; }
        return name;
    }

    private static String variant(ItemDefinitions d) {
        List<String> v = new ArrayList<>();
        if (d.certTemplateId != -1) v.add("noted of " + d.certId);
        if (d.lendTemplateId != -1) v.add("lent of " + d.lendId);
        if (d.bindTemplateId != -1) v.add("bound of " + d.bindId);
        if (d.shardTemplateId != -1) v.add("shard of " + d.shardId);
        return String.join("; ", v);
    }

    // ------------------------------------------------------------------ field -> opcode map

    /** True when data[0:k] followed by a terminator decodes with nothing left over. */
    private static boolean prefixDecodes(Decoder decoder, int id, byte[] data, int k) {
        byte[] p = Arrays.copyOf(data, k + 1);
        p[k] = 0;
        try {
            decoder.decode(id, p);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Records which opcode sets which engine field. A prefix of a record that ends on an opcode
     * boundary decodes exactly; a prefix cut inside a field consumes the added terminator and then
     * fails reading the next opcode. Each opcode's bytes are then decoded on their own and compared
     * with the empty definition.
     */
    private static void mapOpcodes(Decoder decoder, int id, byte[] data, List<Field> fs, Map<Field, Object> defaults,
                                   Map<String, TreeMap<Integer, Integer>> fieldOps) throws IllegalAccessException {
        if (data.length < 2 || data.length > 1500) return;
        List<Integer> bounds = new ArrayList<>();
        bounds.add(0);
        for (int k = 1; k < data.length - 1; k++) if (prefixDecodes(decoder, id, data, k)) bounds.add(k);
        bounds.add(data.length - 1);
        for (int i = 0; i + 1 < bounds.size(); i++) {
            int a = bounds.get(i), z = bounds.get(i + 1);
            byte[] seg = Arrays.copyOfRange(data, a, z + 1);
            seg[seg.length - 1] = 0;
            Object one;
            try { one = decoder.decode(id, seg); } catch (Throwable t) { continue; }
            int opcode = data[a] & 255;
            for (Field f : fs) {
                if (Objects.deepEquals(f.get(one), defaults.get(f))) continue;
                fieldOps.computeIfAbsent(f.getName(), x -> new TreeMap<>()).merge(opcode, 1, Integer::sum);
            }
        }
    }

    private static final java.util.regex.Pattern OBFUSCATED =
            java.util.regex.Pattern.compile("^(an?[A-Z][A-Za-z]*\\d+|unknown\\w*|flag\\d+|aBool\\d+)$");

    /** Output name: engine name, prefixed with its opcode(s) when the engine name says nothing. */
    private static String outName(String field, Map<String, TreeMap<Integer, Integer>> fieldOps) {
        if (!OBFUSCATED.matcher(field).matches()) return field;
        TreeMap<Integer, Integer> ops = fieldOps.get(field);
        if (ops == null || ops.isEmpty()) return field;
        StringBuilder b = new StringBuilder("op");
        int n = 0;
        for (int op : ops.keySet()) { if (n++ > 0) b.append('_'); b.append(op); if (n == 4) { b.append("_etc"); break; } }
        return b.append('_').append(field).toString();
    }

    // ----------------------------------------------------------------------------- dump

    private void dump(String type) throws Exception {
        long t0 = System.currentTimeMillis();
        int[] src = source(type);
        Decoder decoder = decoderFor(type);
        Object blank = decoder.decode(0, new byte[] {0});
        List<Field> fs = fields(blank.getClass());
        Map<Field, Object> defaults = new LinkedHashMap<>();
        for (Field f : fs) defaults.put(f, f.get(blank));

        // Raw records in id order.
        TreeMap<Integer, byte[]> raw = new TreeMap<>();
        FlatCacheRepository.Index index = cache.getIndexes().get(src[0]);
        if (src[1] >= 0) {
            raw.putAll(cache.readGroup(src[0], src[1]));
        } else {
            for (FlatCacheRepository.Group g : index.getGroups().values()) {
                Map<Integer, byte[]> files = cache.readGroup(src[0], g.id);
                for (Map.Entry<Integer, byte[]> e : files.entrySet()) raw.put(g.id << src[2] | e.getKey(), e.getValue());
            }
        }
        Map<Integer, Object> decoded = new TreeMap<>();
        Map<Integer, String> failed = new TreeMap<>();
        for (Map.Entry<Integer, byte[]> e : raw.entrySet()) {
            try {
                decoded.put(e.getKey(), decoder.decode(e.getKey(), e.getValue()));
            } catch (Throwable t) {
                Throwable c = t;
                StringBuilder why = new StringBuilder();
                while (c != null) { if (why.length() > 0) why.append(" -> "); why.append(c.getClass().getSimpleName()).append(": ").append(c.getMessage()); c = c.getCause(); }
                failed.put(e.getKey(), why.toString());
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("type", type); err.put("id", e.getKey()); err.put("reason", why.toString());
                errors.add(err);
            }
        }
        if (type.equals("items")) for (Map.Entry<Integer, Object> e : decoded.entrySet()) items.put(e.getKey(), (ItemDefinitions) e.getValue());

        Map<String, TreeMap<Integer, Integer>> fieldOps = new TreeMap<>();
        long tMap = System.currentTimeMillis();
        for (Map.Entry<Integer, byte[]> e : raw.entrySet())
            if (decoded.containsKey(e.getKey())) mapOpcodes(decoder, e.getKey(), e.getValue(), fs, defaults, fieldOps);
        Map<Field, String> names = new LinkedHashMap<>();
        for (Field f : fs) names.put(f, outName(f.getName(), fieldOps));
        System.out.printf("%-12s field/opcode map in %.1f s%n", type, (System.currentTimeMillis() - tMap) / 1000.0);

        Map<String, Integer> fieldUse = new TreeMap<>();
        try (BufferedWriter w = Files.newBufferedWriter(out.resolve(type + ".jsonl"), StandardCharsets.UTF_8)) {
            StringBuilder b = new StringBuilder(4096);
            for (Map.Entry<Integer, byte[]> e : raw.entrySet()) {
                int id = e.getKey();
                b.setLength(0);
                b.append("{\"id\":").append(id);
                Object def = decoded.get(id);
                if (def == null) {
                    b.append(",\"decodeError\":"); str(b, failed.get(id));
                    StringBuilder hex = new StringBuilder();
                    for (byte x : e.getValue()) hex.append(String.format("%02x", x & 255));
                    b.append(",\"raw\":"); str(b, hex.toString());
                } else {
                    if (def instanceof ItemDefinitions) {
                        ItemDefinitions d = (ItemDefinitions) def;
                        String v = variant(d);
                        if (!v.isEmpty()) {
                            String n = itemName(id, new HashSet<Integer>());
                            b.append(",\"resolvedName\":"); json(b, n, 0);
                            b.append(",\"variant\":"); str(b, v);
                        }
                    }
                    for (Field f : fs) {
                        Object value = f.get(def);
                        if (Objects.deepEquals(value, defaults.get(f))) continue;
                        b.append(','); str(b, names.get(f)); b.append(':'); json(b, value, 0);
                        fieldUse.merge(names.get(f), 1, Integer::sum);
                    }
                }
                b.append("}\n");
                w.write(b.toString());
            }
        }
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("source", src[0] + "/" + (src[1] >= 0 ? Integer.toString(src[1]) : "*"));
        entry.put("decoder", blank.getClass().getName());
        entry.put("records", raw.size());
        entry.put("errors", failed.size());
        entry.put("file", type + ".jsonl");
        entry.put("recordsPerField", fieldUse);
        Map<String, Object> opMap = new LinkedHashMap<>();
        for (Field f : fs) {
            TreeMap<Integer, Integer> ops = fieldOps.get(f.getName());
            if (ops == null && !fieldUse.containsKey(names.get(f))) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("engineField", f.getName());
            row.put("javaType", f.getType().getSimpleName());
            row.put("setByOpcodes", ops == null ? Collections.emptyMap() : ops);
            opMap.put(names.get(f), row);
        }
        entry.put("fields", opMap);
        entry.put("seconds", (System.currentTimeMillis() - t0) / 1000.0);
        report.put(type, entry);
        System.out.printf("%-12s %7d records %5d errors%n", type, raw.size(), failed.size());
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) throw new IllegalArgumentException("Usage: DumpEngineDefs950 <950-flat-cache> <output-dir> [type ...]");
        DumpEngineDefs950 d = new DumpEngineDefs950(Paths.get(args[0]), Paths.get(args[1]));
        List<String> types = args.length > 2 ? Arrays.asList(args).subList(2, args.length)
                : Arrays.asList("items", "npcs", "objects", "sequences", "bas");
        for (String t : types) d.dump(t);
        d.report.put("errorCount", d.errors.size());
        d.report.put("errors", d.errors.size() > 2000 ? d.errors.subList(0, 2000) : d.errors);
        String name = args.length > 2 ? "dump-report-engine-partial.json" : "dump-report-engine.json";
        Files.write(d.out.resolve(name), (new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
                .toJson(d.report) + "\n").getBytes(StandardCharsets.UTF_8));
    }
}
