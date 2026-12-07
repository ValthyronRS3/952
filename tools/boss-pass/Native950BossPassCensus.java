package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Reproducible inventory. Manifest presence is deliberately not called live-client fidelity. */
public final class Native950BossPassCensus {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950BossRegistry.verifyModules();
  Native950EliteBossVisuals.verify();
  List<String> lines=new ArrayList<>();
  lines.add("module\tloaded\tprofileForms\tHUDStructs\tsequenceRows\tsequencesWithAudio\tuniqueSequenceSounds\tdirectSoundRows\tspotRows\tprojectileRows");
  int total=0,loaded=0;Set<Integer> allSounds=new TreeSet<>();
  for(Object[] row:Native950BossModuleTable.ROWS){String key=(String)row[1];if(Native950BossModuleTable.isSystemKey(key))continue;total++;
   boolean present=Native950BossRegistry.module(key)!=null;if(present)loaded++;
   List<Integer> sequences=Native950BossPresentation.ids(key,"SEQ");Set<Integer> sounds=new TreeSet<>();int audible=0;
   for(int sequence:sequences){AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(sequence);if(d.decodeFailure!=null)throw new AssertionError(key+" sequence "+sequence);boolean hasSound=false;
    if(d.handledSounds!=null)for(int[] frame:d.handledSounds)if(frame!=null&&frame.length>0){hasSound=true;for(int i=0;i<frame.length;i++){int id=i==0?frame[i]>>>8:frame[i];byte[] raw=Cache.STORE.getIndexes()[14].getFile(id,0);if(raw==null||raw.length==0)throw new AssertionError(key+" missing sound "+id);sounds.add(id);}}
    if(hasSound)audible++;
   }
   allSounds.addAll(sounds);
   lines.add(key+"\t"+present+"\t"+(Native950BossProfiles.hasData(key)?Native950BossProfiles.rows(key).size():0)+"\t"+Native950BossPresentation.ids(key,"HUD")+"\t"+sequences.size()+"\t"+audible+"\t"+sounds.size()+"\t"+Native950BossPresentation.ids(key,"SOUND").size()+"\t"+Native950BossPresentation.ids(key,"SPOT").size()+"\t"+Native950BossPresentation.ids(key,"PROJ").size());
  }
  Files.write(Paths.get(args[1]),lines,StandardCharsets.UTF_8);
  System.out.println("PASS Boss census: "+loaded+" / "+total+" module rows loaded; all loaded module data/cache bindings verified; "+allSounds.size()+" distinct sequence sound archives exist");
  System.out.println("Absent table entries: "+Native950BossRegistry.absent());
  System.exit(0);
 }
}
