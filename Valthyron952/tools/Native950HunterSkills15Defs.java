package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.*;

/**
 * SKILLS15 hunter: one-shot 950 definition dump. Args: cache obj=a,b-c npc=.. item=.. seq=.. spot=.. sound=..
 * Prints name/options/varbit/varp/transforms/loc animation (objects), name/options/size/varbit/transforms/render/params
 * (NPCs), name/options/params (items), frame sounds (sequences), model/sequence (spot animations).
 */
public class Native950HunterSkills15Defs {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String[] kv = a[i].split("=", 2); if (kv.length != 2 || kv[1].isEmpty()) continue;
            for (String part : kv[1].split(",")) {
                int lo, hi;
                if (part.contains("-")) { String[] r = part.split("-"); lo = Integer.parseInt(r[0]); hi = Integer.parseInt(r[1]); }
                else lo = hi = Integer.parseInt(part.trim());
                for (int id = lo; id <= hi; id++) {
                    try {
                        switch (kv[0]) {
                            case "obj": obj(id); break;
                            case "npc": npc(id); break;
                            case "item": item(id); break;
                            case "seq": SkillFxLike.seq(id); break;
                            case "spot": SkillFxLike.spot(id); break;
                            case "sound": System.out.println("sound\t" + id + "\tindex14=" + Cache.STORE.getIndexes()[14].archiveExists(id)); break;
                            default: break;
                        }
                    } catch (RuntimeException e) { System.out.println(kv[0] + "\t" + id + "\tERROR " + e); }
                }
            }
        }
    }
    static void obj(int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        System.out.println("obj\t" + id + "\t'" + d.name + "'\t" + Arrays.toString(d.options) + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId
                + "\ttf=" + Arrays.toString(d.transforms) + "\tanim=" + Arrays.toString(d.objectAnimation) + "\tsize=" + d.sizeX);
    }
    static void npc(int id) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        System.out.println("npc\t" + id + "\t'" + d.name + "'\t" + Arrays.toString(d.menuOptions) + "\tsize=" + d.size + "\tcb=" + d.combatLevel
                + "\tvarbit=" + d.varbitId + "\tvarp=" + d.varId + "\ttf=" + Arrays.toString(d.transformTo) + "\trender=" + d.renderEmote
                + "\tparams=" + (d.clientScriptData == null ? "{}" : new TreeMap<>(d.clientScriptData).toString()));
    }
    static void item(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        System.out.println("item\t" + id + "\t'" + d.name + "'\tinv=" + Arrays.toString(d.inventoryOptions) + "\tground=" + Arrays.toString(d.groundOptions)
                + "\tstack=" + d.isStackable() + "\tcert=" + d.certTemplateId + "\tparams=" + (d.clientScriptData == null ? "{}" : new TreeMap<>(d.clientScriptData).toString()));
    }
    static final class SkillFxLike {
        static void seq(int id) {
            byte[] raw = Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127);
            if (raw == null) { System.out.println("seq\t" + id + "\tABSENT"); return; }
            AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(id);
            StringBuilder sb = new StringBuilder();
            int frames = d.anIntArray2139 == null ? -1 : d.anIntArray2139.length;
            if (d.handledSounds != null) for (int f = 0; f < d.handledSounds.length; f++) {
                int[] v = d.handledSounds[f]; if (v == null || v.length == 0) continue;
                for (int x : v) { int sound = x >>> 8; sb.append(" f").append(f).append(":").append(sound).append(Cache.STORE.getIndexes()[14].archiveExists(sound) ? "" : "(NOARCH)"); }
            }
            System.out.println("seq\t" + id + "\tframes=" + frames + "\tms=" + d.getEmoteTime() + "\tleft=" + d.leftHandItem + "\tright=" + d.rightHandItem
                    + (d.decodeFailure == null ? "" : "\tDECODE_FAIL " + d.decodeFailure) + "\tsounds:" + (sb.length() == 0 ? " none" : sb.toString()));
        }
        static void spot(int id) {
            byte[] raw = Cache.STORE.getIndexes()[21].getFile(id >>> 8, id & 255);
            if (raw == null) { System.out.println("spot\t" + id + "\tABSENT"); return; }
            GraphicDefinitions d = GraphicDefinitions.getGraphicDefinitions(id);
            System.out.println("spot\t" + id + "\tmodel=" + d.modelId + "\tseq=" + d.emoteId + "\tverified=" + Native950PlayerEffects.isVerifiedGraphic(id));
        }
    }
}
