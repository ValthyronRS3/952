package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;
/** Read-only cache identity proof. No follower is spawned and no profile is loaded. */
public final class Native950SkillingPetProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Set<String> names=new HashSet<>();
  for(Native950SkillingPets.Pet pet:Native950SkillingPets.Pet.values()){
   Native950ItemCatalog.Entry e=Native950CacheItems.entry(pet.item);
   if(e==null||!e.name.equalsIgnoreCase(pet.name+" pet")||e.stackable)throw new AssertionError("Wrong pet item "+pet.item);
   int inspect=0;for(int i=1;i<=5;i++)if("Inspect".equalsIgnoreCase(e.option(i)))inspect=i;
   if(inspect==0)throw new AssertionError("No Inspect option "+pet.item);
   System.out.println("ITEM "+pet.item+" "+e.name+" Inspect="+inspect);names.add(pet.name.toLowerCase(Locale.ROOT));
  }
  int found=0;
  for(int id=0;id<com.rs.utils.Utils.getNPCDefinitionsSize();id++){
   byte[] raw=Cache.STORE.getIndexes()[18].getFile(id>>>7,id&127);if(raw==null)continue;
   NPCDefinitions d;try{d=NPCDefinitions.decodeStrict947(id,raw,null);}catch(RuntimeException unsupported){continue;}
   if(d.name!=null&&names.contains(d.name.toLowerCase(Locale.ROOT))){
    System.out.println("NPC "+id+" "+d.name+" render="+d.renderEmote);found++;
   }
  }
  System.out.println("PASS 29 pet item identities; matching NPC rows="+found+"; NPC rows are evidence only, no follower admission.");
 }
}
