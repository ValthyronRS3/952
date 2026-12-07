package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.TreeMap;

/**
 * Stream npcanim: regenerate resources/native950/npcanim-950.properties - the SHA-256 of every raw
 * definition the shipped attack-animation rows depend on (NPC index 18, struct index 22, sequence
 * index 20, carrier item index 19). Read-only against the cache; writes one properties file.
 *
 * Usage: NpcAnimPinGenerator &lt;cache&gt; &lt;out.properties&gt;
 */
public final class NpcAnimPinGenerator {
    private NpcAnimPinGenerator() { }

    static String hash(byte[] data) throws Exception {
        StringBuilder out = new StringBuilder(64);
        for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", b & 255));
        return out.toString();
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        TreeMap<String, String> pins = new TreeMap<String, String>();
        InputStream in = NpcAnimPinGenerator.class.getResourceAsStream("/native950/npcanim-attacks-950.tsv");
        if (in == null) throw new IllegalStateException("Missing npcanim-attacks-950.tsv on the classpath");
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        int rows = 0;
        for (String line; (line = reader.readLine()) != null; ) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            String[] p = line.split("\t", -1);
            if (p.length != 9) throw new IllegalStateException("Malformed row: " + line);
            int npcId = Integer.parseInt(p[0]), struct = Integer.parseInt(p[2]);
            int attack = Integer.parseInt(p[3]), block = Integer.parseInt(p[4]), itemId = Integer.parseInt(p[5]);
            rows++;
            byte[] npcRaw = Cache.STORE.getIndexes()[18].getFile(npcId >>> 7, npcId & 127);
            if (npcRaw == null) throw new IllegalStateException("No NPC definition " + npcId);
            pins.put("npc." + npcId, hash(npcRaw));
            byte[] structRaw = Cache.STORE.getIndexes()[22].getFile(struct / 32, struct & 31);
            if (structRaw == null) throw new IllegalStateException("No struct " + struct);
            pins.put("struct." + struct, hash(structRaw));
            for (int sequence : new int[] {attack, block}) {
                byte[] seqRaw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127);
                if (seqRaw == null) throw new IllegalStateException("No sequence " + sequence);
                pins.put("seq." + sequence, hash(seqRaw));
            }
            byte[] itemRaw = Cache.STORE.getIndexes()[19].getFile(itemId >>> 8, itemId & 255);
            if (itemRaw == null) throw new IllegalStateException("No item " + itemId);
            pins.put("item." + itemId, hash(itemRaw));
            // Sanity: the live cache must already agree with every number the row asserts.
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(npcId);
            Object pointer = npc.clientScriptData == null ? null : npc.clientScriptData.get(Integer.valueOf(2816));
            RS3GeneralRequirementMap map = RS3GeneralRequirementMap.getMap(struct);
            ItemDefinitions item = ItemDefinitions.getItemDefinitions(itemId);
            Object item686 = item.clientScriptData == null ? null : item.clientScriptData.get(Integer.valueOf(686));
            System.out.println(npcId + "\t" + npc.name + "\t2816=" + pointer + "\t2914=" + map.getValues().get(Long.valueOf(2914))
                    + "\t2917=" + map.getValues().get(Long.valueOf(2917)) + "\titem=" + item.getName() + " 686=" + item686);
            if (!(pointer instanceof Integer) || ((Integer) pointer).intValue() != struct)
                throw new IllegalStateException("NPC " + npcId + " parameter 2816 is not struct " + struct);
            if (!Integer.valueOf(attack).equals(map.getValues().get(Long.valueOf(2914))))
                throw new IllegalStateException("Struct " + struct + " parameter 2914 is not " + attack);
            if (!Integer.valueOf(block).equals(map.getValues().get(Long.valueOf(2917))))
                throw new IllegalStateException("Struct " + struct + " parameter 2917 is not " + block);
        }
        reader.close();
        PrintWriter out = new PrintWriter(args[1], "ISO-8859-1");
        out.println("# Stream npcanim (TOP50 round 4). SHA-256 of every raw definition the shipped attack");
        out.println("# animation rows depend on: the creature (index 18), the weapon struct it names in");
        out.println("# parameter 2816 (index 22), its attack and block sequences (index 20) and the named");
        out.println("# carrier item whose own parameter 686 is the same struct (index 19).");
        out.println("# Generated by tools/npcanim/NpcAnimPinGenerator.java against the read-only 950 cache.");
        for (java.util.Map.Entry<String, String> e : pins.entrySet()) out.println(e.getKey() + "=" + e.getValue());
        out.close();
        System.out.println("rows=" + rows + " pins=" + pins.size());
    }
}
