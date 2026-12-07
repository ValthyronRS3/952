package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/** Gunnar's Ground probe: NPC/item/object definitions and varbits the quest relies on. */
public final class GunnarsGroundDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{1168, 1175, 2863, 2646, 2647, 2648, 2651, 2864, 2865, 2866, 2867, 2869, 2870, 2871, 637, 6298, 3323, 2872, 2873, 2874, 2875, 2876, 2877, 2878, 3089, 3090, 3091, 3254}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + " " + d.name + " opts " + Arrays.toString(d.menuOptions) + " heads " + Arrays.toString(d.headModels)
                    + " varbit " + d.varbitId + " varp " + d.varId + " transformTo " + Arrays.toString(d.transformTo) + " level " + d.combatLevel + " size " + d.size + " params " + d.clientScriptData);
        }
        for (int id : new int[]{19770, 19771, 19772, 19773, 19774, 19775, 19776, 19777, 1755, 1635, 2572}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item " + id + " " + d.name + " inv " + Arrays.toString(d.inventoryOptions) + " stack " + d.isStackable()
                    + " p58 " + d.getCSOpcode(58, 0) + " p124 " + d.getCSOpcode(124, 0) + " p4242 " + d.getCSOpcode(4242, -1) + " p59 " + d.getCSOpcode(59, 0) + " lamp " + Native950QuestLamps.isRewardLamp(id) + " cert " + d.certId + "/" + d.certTemplateId);
        }
        for (int id = 9186; id <= 9200; id++) {
            VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(id);
            System.out.println("varbit " + id + " base " + v.baseVar + " bits " + v.startBit + "-" + v.endBit);
        }
        int[] locs = {69645, 69646, 69647, 69691, 69692, 69693, 69697, 69698, 69699, 69702, 69703, 69704, 69711, 69712, 69713, 69824, 69825, 69826,
                5640, 5641, 5642, 5643, 5651, 5652, 5658, 5659, 5660, 5661, 5664, 5665, 5666, 5668, 5669, 5670, 5673, 5674, 5675, 5676, 5677, 5678, 5679, 5680, 5681, 5682, 5683, 5684, 5685, 5688};
        for (int id : locs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("loc " + id + " " + d.name + " opts " + Arrays.toString(d.options) + " varbit " + d.configFileId + " varp " + d.configId + " transforms " + Arrays.toString(d.transforms));
        }
    }
}
