package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/** Witch's House probe: NPC/object/item/varbit definitions. Args: npc=..,.. obj=.. item=.. varbit=.. */
public final class WhDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] kv = args[a].split("=");
            for (String s : kv[1].split(",")) {
                int id = Integer.parseInt(s);
                if (kv[0].equals("npc")) {
                    NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                    System.out.println("npc " + id + " " + d.name + " opts " + Arrays.toString(d.menuOptions) + " heads " + Arrays.toString(d.headModels)
                            + " transformTo " + Arrays.toString(d.transformTo) + " varbit " + d.varbitId + " varp " + d.varId + " level " + d.combatLevel + " size " + d.size
                            + " params " + d.clientScriptData);
                } else if (kv[0].equals("obj")) {
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                    System.out.println("obj " + id + " " + d.name + " opts " + Arrays.toString(d.options) + " size " + d.getSizeX() + "x" + d.getSizeY()
                            + " transforms " + Arrays.toString(d.transforms) + " varbit " + d.configFileId + " varp " + d.configId + " anim " + d.objectAnimation
                            + " clip " + d.clipType + " proj " + d.projectileClip);
                } else if (kv[0].equals("item")) {
                    ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                    System.out.println("item " + id + " " + d.name + " inv " + Arrays.toString(d.inventoryOptions) + " ground " + Arrays.toString(d.groundOptions)
                            + " stack " + d.isStackable() + " equipSlot " + d.getEquipSlot() + " params " + d.clientScriptData);
                } else if (kv[0].equals("varbit")) {
                    VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(id);
                    System.out.println("varbit " + id + " base " + v.baseVar + " bits " + v.startBit + "-" + v.endBit);
                }
            }
        }
    }
}
