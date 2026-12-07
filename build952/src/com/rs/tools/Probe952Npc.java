package com.rs.tools;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * NpcType (index 18) decode survey for a cache: how many definitions the strict decoder accepts,
 * which opcodes stop it, and (with ids on the command line) the raw bytes and opcode trace of
 * individual definitions.
 */
public final class Probe952Npc {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[18];
        if (args.length > 1) {
            for (int a = 1; a < args.length; a++) {
                int id = Integer.parseInt(args[a]);
                byte[] data = index.getFile(id >>> 7, id & 0x7f);
                StringBuilder hex = new StringBuilder();
                for (byte b : data) hex.append(String.format("%02x ", b & 255));
                StringBuilder trace = new StringBuilder();
                String result;
                try { NPCDefinitions d = NPCDefinitions.decodeStrict947(id, data, trace); result = "OK name=" + d.name; }
                catch (Throwable t) { result = "FAIL " + t.getMessage(); }
                System.out.println("NPC " + id + " len=" + data.length + " " + result + "\n  trace " + trace + "\n  " + hex);
            }
            return;
        }
        int ok = 0, fail = 0, missing = 0;
        Map<String, Integer> reasons = new TreeMap<String, Integer>();
        int groups = index.getLastArchiveId();
        for (int id = 0; id < (groups + 1) * 128; id++) {
            byte[] data;
            try { data = index.getFile(id >>> 7, id & 0x7f); } catch (Throwable t) { data = null; }
            if (data == null) { missing++; continue; }
            try { NPCDefinitions.decodeStrict947(id, data, null); ok++; }
            catch (Throwable t) {
                fail++;
                String m = String.valueOf(t.getMessage()).replaceAll("npc \\d+", "npc").replaceAll(" at \\d+", "");
                if (t.getMessage() == null) m = t.getClass().getSimpleName();
                reasons.merge(m, 1, Integer::sum);
            }
        }
        System.out.println("SUMMARY ok=" + ok + " failed=" + fail + " missing=" + missing);
        for (Map.Entry<String, Integer> e : reasons.entrySet()) System.out.println("  " + e.getValue() + "  " + e.getKey());
    }
}
