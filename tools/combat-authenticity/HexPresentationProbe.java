package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.GraphicDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Read-only typed spell -> sequence -> graphic -> sequence/sound dependency census. */
public class HexPresentationProbe {
    static final Set<Integer> sequences=new TreeSet<>(),spots=new TreeSet<>(),sounds=new TreeSet<>();
    static void pin(int index,int group,int file)throws Exception{
        byte[] raw=Cache.STORE.getIndexes()[index].getFile(group,file);
        if(raw==null)throw new IllegalStateException("Missing "+index+"/"+group+"/"+file);
        System.out.println("PIN "+index+"."+group+"."+file+"="+Native950AbilityPresentation.hex(MessageDigest.getInstance("SHA-256").digest(raw)));
    }
    static void sequence(int id)throws Exception{
        if(id<=0||!sequences.add(id))return;pin(20,id>>>7,id&127);
        AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);
        System.out.println("SEQ "+id+" failure="+d.decodeFailure+" params="+d.clientScriptData+" sounds="+Arrays.deepToString(d.handledSounds));
        if(d.decodeFailure!=null)throw new IllegalStateException(d.decodeFailure);
        if(d.handledSounds!=null)for(int[] row:d.handledSounds)if(row!=null)for(int i=0;i<row.length;i++){
            int sound=i==0?row[i]>>>8:row[i];if(sound>0&&sounds.add(sound))pin(14,sound,0);
        }
        if(d.clientScriptData!=null)for(int key:new int[]{2920,2933,2940}){Object v=d.clientScriptData.get(key);if(v instanceof Integer)spot((Integer)v);}
    }
    static void spot(int id)throws Exception{
        if(id<=0||!spots.add(id))return;pin(21,id>>>8,id&255);GraphicDefinitions d=GraphicDefinitions.getGraphicDefinitions(id);
        System.out.println("SPOT "+id+" model="+d.modelId+" sequence="+d.emoteId);
        if(d.modelId>0)pin(47,d.modelId,0);sequence(d.emoteId);
    }
    public static void main(String[] args)throws Exception{
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for(int id:new int[]{14739,14792,14745,14787,14749,14784,14750,14766,14791,44912}){
            pin(22,id>>>5,id&31);GeneralRequirementMap d=GeneralRequirementMap.getMap(id);
            System.out.println("SPELL "+id+" "+d.getValue(2794));
            for(int key:new int[]{2914,2919})sequence(d.getIntValue(key));
            for(int key:new int[]{2920,2933,2940})spot(d.getIntValue(key));
        }
        System.out.println("PASS hex presentation census "+sequences.size()+" sequences, "+spots.size()+" spots, "+sounds.size()+" sounds");System.exit(0);
    }
}
