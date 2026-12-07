package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;

/** SKILLS11 slayer: cache facts a native combat row must agree with, one line per id. */
public final class SlayerRowDraftProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String[] range = a[i].split("-");
            int from = Integer.parseInt(range[0]), to = range.length > 1 ? Integer.parseInt(range[1]) : from;
            for (int id = from; id <= to; id++) {
                byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                if (raw == null) { System.out.println("ID\t" + id + "\t<none>"); continue; }
                NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
                StringBuilder o = new StringBuilder();
                if (d.menuOptions != null) for (String s : d.menuOptions) if (s != null) o.append(s).append('|');
                java.util.Map<Integer,Object> p = d.clientScriptData == null ? new java.util.HashMap<Integer,Object>() : d.clientScriptData;
                System.out.println("ID\t" + id + "\t" + d.name + "\t" + d.combatLevel + "\tsize=" + d.size
                        + "\tp14=" + p.get(14) + "\tp26=" + p.get(26) + "\tp2865=" + p.get(2865)
                        + "\tp29=" + p.get(29) + "\tp4=" + p.get(4) + "\tp3=" + p.get(3)
                        + "\tp641=" + p.get(641) + "\tp643=" + p.get(643) + "\tp965=" + p.get(965)
                        + "\tp50=" + p.get(50) + "\ttransform=" + (d.transformTo != null)
                        + "\tsafe=" + Native950IdValidity.get().verdict(Native950IdValidity.Kind.NPC, id)
                        + "\topts=" + o);
            }
        }
    }
}
