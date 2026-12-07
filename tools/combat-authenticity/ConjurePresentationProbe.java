package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.Paths;
public final class ConjurePresentationProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{35216,35256,24724,36213,35206,35251,24727,36214,35219,35204,35249,35257,36200}) {
   HexPresentationProbe.sequence(id);
   AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);
   if(d.anIntArray2139!=null)for(int frame:d.anIntArray2139)HexPresentationProbe.pin(48,frame>>>16,frame&65535);
   else if(d.modernInt25>=0)HexPresentationProbe.pin(56,d.modernInt25,0);
  }
  for(int id:new int[]{7815,7819,7811,5187,7818})HexPresentationProbe.spot(id);
  // Include the effect SEQs' own frame/Animaya dependencies as well as the actors'.
  for(int id:HexPresentationProbe.sequences){
   AnimationDefinitions d=AnimationDefinitions.getAnimationDefinitions(id);
   if(d.anIntArray2139!=null)for(int frame:d.anIntArray2139)HexPresentationProbe.pin(48,frame>>>16,frame&65535);
   else if(d.modernInt25>=0)HexPresentationProbe.pin(56,d.modernInt25,0);
  }
  System.out.println("PASS conjure presentation dependencies "+HexPresentationProbe.sequences.size()+" sequences, "+HexPresentationProbe.spots.size()+" spots, "+HexPresentationProbe.sounds.size()+" sounds");System.exit(0);
 }
}
