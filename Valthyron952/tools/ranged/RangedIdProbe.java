package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Fourth-pass Ranged audit probe: full parameter maps and pins for explicitly referenced ids. */
public class RangedIdProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int[] ids={24456,25435,25438,39053,39055,10498,10499,20068,33719,33720,33721,33722,10146,10147,10148,10149,48892,48893,48894,48895,10142,10143,10144,10145,
            32231,32233,32655,32656,37075,37078,37265,37269,44178,61661,61687,36877,36879,9433,21581,33667,28575,33668,15241,15243,4740,35705,10158,10159,25601,25602,2866,4773,4778,4783,4788,4793,4798,4803,
            24303,24304,8880,8882,14684,4734,25918,25895,35703,35704,6522,48095,48097,48099,40993,9705,9706,10033,10034,60463,60791,36391,25202,19830,33534,15597,23043,18373,32228,32230,32653,20171,20173,37632,
            2883,4827,11235,13405,15701,865,25898,29543,29544,63315,63316,63337,63321,63323,58046,58055,58064,63339,63340,63341,63342,63343,63344,63345,63346,63347,63348,63349,63350,63351,63352,63353,63354,63355,63356,63357,63358,63359,63360,63361,63362,63363,63364,63365,63366,63367,63368,63369,63370,
            841,839,843,845,847,849,851,853,855,857,859,861,29611,29614,29634,18331,18332,10280,10282,10284,837,767,9174,9176,9177,9179,9181,9183,9185,13081,25917,25919,25921,25923,25925,25927,25929,25932,33500,44365,63309,63310,63311,63312,63313,63314,
            25881,25883,25885,25887,25889,25891,25894,33498,44366,27168,27170,
            806,807,808,3093,809,810,811,11230,30574,43068,864,863,865,869,866,867,868,31375,800,801,802,803,804,805,825,826,827,828,829,830,35115,35116,21364,13879,13883,13953,13957,39139,39143,
            25909,25910,25911,25912,25913,25914,25915,25916,30575,43069,25897,25896,25899,25900,25901,25902,31376,25903,25904,25905,25906,25907,25908,
            882,884,886,888,890,892,11212,29617,34235,31737,47501,19152,19157,19162,4160,21640,21645,21650,21655,41575,52289,52299,53038,53043,53049,53055,53060,53065,58036,63269,63274,63279,63284,78,
            877,879,880,881,9139,9140,9141,9142,9143,9144,9145,9335,9336,9337,9338,9339,9340,9341,9342,9236,9237,9238,9239,9240,9241,9242,9243,9244,9245,13083,13280,24116,24336,28463,28464,28465,31868,31881,35989,42748,41634,41623,58041,63289,63294,63299,63304,21660,21665,21670,21675};
        for(int id:ids){
            ItemDefinitions d=null;String err="";
            try{d=Native950CacheItems.definition(id);}catch(RuntimeException e){err=e.toString();}
            if(d==null){System.out.println(id+"\tNULL\t"+err);continue;}
            Native950EquipmentTypes.Type t=null;try{t=Native950EquipmentTypes.resolve(id);}catch(RuntimeException e){}
            String profile;try{Native950CombatStyles.Profile p=Native950CombatStyles.profile(id);profile="profile(style="+p.style+",tier="+p.tier+",speed="+p.speed+",range="+p.range+",ammo="+p.ammoFamily+")";}catch(RuntimeException e){profile="no-profile:"+e.getMessage();}
            System.out.println(id+"\t"+d.name+"\tsha="+hash(19,id>>>8,id&255)+"\tslot="+d.equipSlot+"\ttype="+d.getEquipType()+"/"+d.getEquipType2()+"\tstack="+d.stackable+"\tcert="+d.certTemplateId+"\tlend="+d.lendTemplateId+"\tbind="+d.bindTemplateId+"\tops="+Arrays.toString(d.inventoryOptions)+"\teqType="+(t!=null)+"\treqs="+Native950EquipmentTypes.requirements(d)+"\t"+profile+"\tparams="+new TreeMap<>(d.clientScriptData==null?Collections.<Integer,Object>emptyMap():d.clientScriptData));
        }
    }
    static String hash(int index,int group,int file){
        byte[] data=Cache.STORE.getIndexes()[index].getFile(group,file);
        if(data==null)return "missing";
        try{StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))out.append(String.format("%02x",b&255));return out.toString();}
        catch(Exception e){throw new RuntimeException(e);}
    }
}
