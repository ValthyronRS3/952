package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.combat.rs2.ClassicBonuses;
import com.rs.game.player.combat.rs2.ClassicItemBonusResolver;
import com.rs.game.player.combat.rs2.RS2BonusDatabase;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Fourth-pass Ranged audit probe: ordinary ranged armour, its cache requirements/params and the
 * defence value Native950CombatStyles.loadout derives for it today (same branch order as loadout). */
public class RangedArmourProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int[] ids={1167,1129,1059,1063,1095,1061, 41208,1131,25875,41210,25821, 1169,1133,25877,1097,25823,
            10954,10956,10958, 25857,25859,25865,25861,25863, 6326,6322,6330,6324,6328,
            12936,1135,1065,1099,41212, 12943,2499,2487,2493,41213, 12950,2501,2489,2495, 12957,2503,2491,2497,
            24388,24382,24376,24379,41197, 2581,2577, 3749, 10077, 6131,6133,6135, 27157,27161,27159,27165,27163,
            4732,4736,4738, 11718,11720,11722,25016,25010, 13870, 20147,20151,20155,24974,24989, 26346,26347,26348,
            29854,29857,29860, 43155,43158,43161, 56104,56090,56108, 56080,56082,56084, 48033,48037, 60652,60640,
            60565,60583,60558,60572,60551, 10498,10499,20068};
        System.out.println("id\tname\tsha256\tslot\treqs\tparam23\tparam2870\tparam4\tparam643\tparam2866\tparam2867\tparam2868\tclassicName\tclassic(crush/range)Def\tfallbackTierDef\ttodayDefence");
        for(int id:ids){
            ItemDefinitions d=Native950CacheItems.definition(id);
            Native950EquipmentTypes.Type t=null;try{t=Native950EquipmentTypes.resolve(id);}catch(RuntimeException e){}
            String classicName=Native950MeleeEquipment.classicName(id,d.name);
            ClassicBonuses classic=RS2BonusDatabase.lookup2009scape(classicName);
            String fallback="-";int today=0;
            if(classic!=null)today=classic.crushDef;
            else if(t!=null&&t.slot!=Equipment.SLOT_WEAPON&&t.requirements.containsKey(Skills.DEFENCE)){
                ClassicBonuses f=ClassicItemBonusResolver.armourFromTier(t.slot,d.getType(),0,t.requirements.get(Skills.DEFENCE),false);
                fallback=f.crushDef+"/"+f.rangeDef;today=f.crushDef;
            }
            System.out.println(id+"\t"+d.name+"\t"+hash(19,id>>>8,id&255)+"\t"+d.equipSlot+"\t"+(t==null?"UNRESOLVED":t.requirements)
                +"\t"+d.getCSOpcode(23,-1)+"\t"+d.getCSOpcode(2870,-1)+"\t"+d.getCSOpcode(4,-1)+"\t"+d.getCSOpcode(643,-1)
                +"\t"+d.getCSOpcode(2866,-1)+"\t"+d.getCSOpcode(2867,-1)+"\t"+d.getCSOpcode(2868,-1)
                +"\t"+classicName+"\t"+(classic==null?"-":classic.crushDef+"/"+classic.rangeDef)+"\t"+fallback+"\t"+today);
        }
    }
    static String hash(int index,int group,int file){
        byte[] data=Cache.STORE.getIndexes()[index].getFile(group,file);
        if(data==null)return "missing";
        try{StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))out.append(String.format("%02x",b&255));return out.toString();}
        catch(Exception e){throw new RuntimeException(e);}
    }
}
