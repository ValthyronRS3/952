package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.Skills;
import com.rs.network.io.InputStream;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Fourth-pass Ranged audit probe: dumps every ranged weapon, ammunition item and weapon struct in the 950 cache. */
public class RangedCacheProbe {
    static Map<Integer,Map<Integer,Integer>> structCache=new HashMap<>();
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String outDir=a[1];
        int max=Integer.parseInt(a.length>2?a[2]:"63500");
        PrintWriter weapons=new PrintWriter(outDir+"/ranged-weapons-cache-950.tsv","UTF-8");
        PrintWriter ammo=new PrintWriter(outDir+"/ranged-ammo-cache-950.tsv","UTF-8");
        PrintWriter structs=new PrintWriter(outDir+"/ranged-structs-cache-950.tsv","UTF-8");
        PrintWriter params=new PrintWriter(outDir+"/ranged-sample-params-950.txt","UTF-8");
        weapons.println("id\tname\tsha256\tslot\thide1\thide2\ttwoHanded\tstackable\tcert\tlend\tbind\tshard\tparam23tier\tparam14speed\tparam13range\tparam2940\tparam31\tparam686struct\tanim2914\tblock2917\tweaponStyle2853\treqs\ttypeResolved\tprofileNow\tprofileDetail\tallParams");
        ammo.println("id\tname\tsha256\tslot\tstackable\tcert\tparam23tier\tparam2940\tparam31\treqs\ttypeResolved\tmatchesArrow\tmatchesBolt\tallParams");
        Set<Integer> structIds=new TreeSet<>();
        for(int id=0;id<=max;id++){
            ItemDefinitions d;
            try{d=Native950CacheItems.definition(id);}catch(RuntimeException e){continue;}
            if(d==null||d.name==null||d.name.equalsIgnoreCase("null"))continue;
            boolean ranged=d.getCSOpcode(2826)==1;
            if(ranged&&(d.equipSlot==3||d.equipSlot==5)){
                int struct=d.getCSOpcode(686,-1);
                Map<Integer,Integer> sp=struct>=0?struct(struct):Collections.<Integer,Integer>emptyMap();
                if(struct>=0)structIds.add(struct);
                String profile,detail="";
                try{Native950CombatStyles.Profile p=Native950CombatStyles.profile(id);profile="yes";detail="style="+p.style+",tier="+p.tier+",speed="+p.speed+",range="+p.range+",anim="+p.animation+",ammoFamily="+p.ammoFamily;}
                catch(RuntimeException e){profile="no";detail=e.getMessage();}
                Native950EquipmentTypes.Type t=null;try{t=Native950EquipmentTypes.resolve(id);}catch(RuntimeException e){}
                Map<Integer,Integer> reqs=Native950EquipmentTypes.requirements(d);
                weapons.println(id+"\t"+d.name+"\t"+hash(19,id>>>8,id&255)+"\t"+d.equipSlot+"\t"+d.getEquipType()+"\t"+d.getEquipType2()+"\t"+(d.equipSlot==3&&(d.getEquipType()==5||d.getEquipType2()==5))+"\t"+d.stackable+"\t"+d.certTemplateId+"\t"+d.lendTemplateId+"\t"+d.bindTemplateId+"\t"+d.shardTemplateId
                    +"\t"+d.getCSOpcode(23,-1)+"\t"+d.getCSOpcode(14,-1)+"\t"+d.getCSOpcode(13,-1)+"\t"+d.getCSOpcode(2940,-1)+"\t"+d.getCSOpcode(31,-1)+"\t"+struct
                    +"\t"+sp.getOrDefault(2914,-1)+"\t"+sp.getOrDefault(2917,-1)+"\t"+sp.getOrDefault(2853,-1)+"\t"+reqs+"\t"+(t!=null)+"\t"+profile+"\t"+detail+"\t"+intParams(d));
            }
            if(d.equipSlot==13){
                Native950EquipmentTypes.Type t=null;try{t=Native950EquipmentTypes.resolve(id);}catch(RuntimeException e){}
                Map<Integer,Integer> reqs=Native950EquipmentTypes.requirements(d);
                ammo.println(id+"\t"+d.name+"\t"+hash(19,id>>>8,id&255)+"\t"+d.equipSlot+"\t"+d.stackable+"\t"+d.certTemplateId+"\t"+d.getCSOpcode(23,-1)+"\t"+d.getCSOpcode(2940,-1)+"\t"+d.getCSOpcode(31,-1)+"\t"+reqs+"\t"+(t!=null)
                    +"\t"+Native950CombatStyles.matchesAmmo(d,1)+"\t"+Native950CombatStyles.matchesAmmo(d,2)+"\t"+intParams(d));
            }
        }
        structs.println("struct\tsha256\tparams");
        for(int s:structIds){structs.println(s+"\t"+hash(22,s>>>5,s&31)+"\t"+new TreeMap<>(struct(s)));}
        for(int id:new int[]{841,839,845,847,861,859,853,855,837,9174,9183,9185,25916,25917,25918,25920,25922,25924,25926,882,884,886,888,890,892,877,9140,9142,9144,9145,806,807,864,800,825,10033,10034,10156,11959,25202,4212,4214,9705,8880,8882,19143,19146,19149,19152,19155,19158,25207,25210}){
            ItemDefinitions d=null;try{d=Native950CacheItems.definition(id);}catch(RuntimeException e){}
            if(d==null){params.println(id+"\tnull");continue;}
            params.println(id+"\t"+d.name+"\tslot="+d.equipSlot+"\ttype="+d.getEquipType()+"/"+d.getEquipType2()+"\tstack="+d.stackable+"\tops="+Arrays.toString(d.inventoryOptions)+"\tparams="+allParams(d));
        }
        weapons.close();ammo.close();structs.close();params.close();
        System.out.println("done structs="+structIds);
    }
    static String intParams(ItemDefinitions d){
        if(d.clientScriptData==null)return "{}";
        TreeMap<Integer,Object> m=new TreeMap<>();
        for(Map.Entry<Integer,Object> e:d.clientScriptData.entrySet())if(e.getValue() instanceof Integer)m.put(e.getKey(),e.getValue());
        return m.toString();
    }
    static String allParams(ItemDefinitions d){
        if(d.clientScriptData==null)return "{}";
        return new TreeMap<>(d.clientScriptData).toString();
    }
    static Map<Integer,Integer> struct(int struct){
        if(structCache.containsKey(struct))return structCache.get(struct);
        byte[] raw=Cache.STORE.getIndexes()[22].getFile(struct>>>5,struct&31);
        Map<Integer,Integer> values=new HashMap<>();
        if(raw!=null){
            InputStream in=new InputStream(raw,true);
            for(int op;(op=in.readUnsignedByte())!=0;){
                if(op!=249)break;
                int count=in.readUnsignedByte();
                for(int i=0;i<count;i++){int type=in.readUnsignedByte(),key=in.read24BitInt();
                    if(type==0)values.put(key,in.readInt());else if(type==1)in.readString();else break;}
            }
        }
        structCache.put(struct,values);return values;
    }
    static String hash(int index,int group,int file){
        byte[] data=Cache.STORE.getIndexes()[index].getFile(group,file);
        if(data==null)return "missing";
        try{StringBuilder out=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))out.append(String.format("%02x",b&255));return out.toString();}
        catch(Exception e){throw new RuntimeException(e);}
    }
}
