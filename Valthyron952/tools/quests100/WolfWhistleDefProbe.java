package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/** Wolf Whistle probe: NPC/item definitions the quest relies on (names, menus, heads, lamp params). */
public final class WolfWhistleDefProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{6988, 6970, 15055, 15056, 15057, 6893, 15058, 15059, 15060, 15061, 15062, 6829, 6990, 15075, 15076, 15077, 15078, 15079, 15080}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + " " + d.name + " opts " + Arrays.toString(d.menuOptions) + " heads " + Arrays.toString(d.headModels)
                    + " transformTo " + Arrays.toString(d.transformTo) + " level " + d.combatLevel);
        }
        for (int id : new int[]{23066, 23067, 23068, 23069, 23070, 41541, 12158}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item " + id + " " + d.name + " inv " + Arrays.toString(d.inventoryOptions) + " stack " + d.isStackable()
                    + " p58 " + d.getCSOpcode(58, 0) + " p124 " + d.getCSOpcode(124, 0) + " p4242 " + d.getCSOpcode(4242, -1) + " quest " + d.getCSOpcode(59, 0));
        }
        for (int id : new int[]{15075, 15076, 15077, 15078, 15079, 15080}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("troll " + id + " params " + d.clientScriptData + " size " + d.size);
            try { System.out.println("  bossProfile " + Native950QuestKills.bossProfile(id, 1650, 7, 7, Native950CombatStyles.MELEE, 1)); } catch (Throwable t) { System.out.println("  bossProfile refused: " + t); }
        }
        for (int id : new int[]{12334, 12335, 12336}) {
            VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(id);
            System.out.println("varbit " + id + " base " + v.baseVar + " bits " + v.startBit + "-" + v.endBit);
        }
    }
}
