package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

/** NECROFEATURES: Warpbane, the passive of the ruinous weapons (cache passive param 8928 = struct 2908, carried by every
 * functional ruinous main hand, off-hand and two-hander, including the Necromancy ruinous guard 61464 and lantern 61466).
 * https://runescape.wiki/w/Warpbane : "increases damage against creatures of Daemonheim by 12% if ruinous weapons are
 * equipped in both hands (main+off-hands, or a two-handed weapon)".
 * Interpretations (wiki silent): a creature of Daemonheim is an NPC inside the player's current generated Dungeoneering
 * floor; like the other weapon damage passives here (Slayer helmet, Ek-ZekKil) it boosts direct hits, not damage over time. */
final class Native950Warpbane {
    static final int WARPBANE=2908;
    static final double MULTIPLIER=1.12;
    private Native950Warpbane(){}

    private static ItemDefinitions ruinous(Item item){
        if(item==null||item.getAmount()!=1)return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        return d!=null&&!d.isNoted()&&d.certTemplateId==-1&&d.getCSOpcode(8928,0)==WARPBANE?d:null;
    }
    static boolean bothHands(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        ItemDefinitions main=ruinous(p.getEquipment().getItem(Equipment.SLOT_WEAPON));
        if(main==null||main.equipSlot!=Equipment.SLOT_WEAPON)return false;
        Item off=p.getEquipment().getItem(Equipment.SLOT_SHIELD);
        if(off==null)return Equipment.isTwoHandedWeapon(main);
        ItemDefinitions offhand=ruinous(off);
        return offhand!=null&&offhand.equipSlot==Equipment.SLOT_SHIELD;
    }
    static boolean daemonheim(Player p,NPC n){
        if(n==null||!Native950DgTasks.inDungeon(p))return false;
        Native950Dungeoneering.Run run=Native950Dungeoneering.run(p);
        return Native950Dungeoneering.inRun(n,run)&&Native950Dungeoneering.inRun(p,run);
    }
    static double outgoingMultiplier(Player p,NPC n,boolean dot){return !dot&&bothHands(p)&&daemonheim(p,n)?MULTIPLIER:1;}
}
