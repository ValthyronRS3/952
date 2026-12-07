package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.lang.reflect.*;import java.util.*;
/** Read-only paired NPC role, BAS and sequence dependency census. */
public final class Guthix25Probe {
 public static void main(String[] args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));
  NPCDefinitions n=NPCDefinitions.getNPCDefinitions(16980);System.out.println("NPC16980 name="+n.name+" models="+Arrays.toString(n.models)+" BAS="+n.renderEmote+" opts="+Arrays.toString(n.menuOptions)+" failure="+n.decodeFailure+" params="+n.clientScriptData);
  RenderAnimDefinitions b=RenderAnimDefinitions.getRenderAnimDefinitions(n.renderEmote);for(Field f:b.getClass().getFields()){if(Modifier.isStatic(f.getModifiers()))continue;Object v=f.get(b);System.out.println("BAS "+f.getName()+"="+(v instanceof int[]?Arrays.toString((int[])v):v));}
  OnslaughtPresentationPins.pin(18,16980>>>7,16980&127);OnslaughtPresentationPins.pin(2,32,n.renderEmote);for(int model:n.models)OnslaughtPresentationPins.pin(47,model,0);
  for(int seq:new int[]{b.standAnimation,b.walkAnimation,b.runAnimation,b.moveType1Anim,b.rotate180Animation,b.rotate90Animation,b.rotate90CounterAnimation,b.runRotate180Animation,b.runRotate90Animation,b.runRotate90CounterAnimation})if(seq>0)OnslaughtPresentationPins.sequence(seq);
  if(b.loopAnimations!=null)for(int seq:b.loopAnimations)OnslaughtPresentationPins.sequence(seq);
  OnslaughtPresentationPins.pin(22,19253>>>5,19253&31);OnslaughtPresentationPins.pin(12,15411,0);OnslaughtPresentationPins.pin(12,42,0);
  StringBuilder out=new StringBuilder("# Guthix's Blessing19253 currentWiki explicitNPC16980 paired actor/model/BAS chain.\ncount="+OnslaughtPresentationPins.pins.size()+"\n");for(Map.Entry<String,String> e:OnslaughtPresentationPins.pins.entrySet())out.append(e.getKey()).append('=').append(e.getValue()).append('\n');Files.writeString(Paths.get(args[1]),out);System.out.println("PASS "+OnslaughtPresentationPins.pins.size()+" pins; seq="+OnslaughtPresentationPins.seqs+" spots="+OnslaughtPresentationPins.spots+" audio="+OnslaughtPresentationPins.sounds+" frames="+OnslaughtPresentationPins.frames+" bases="+OnslaughtPresentationPins.bases);System.exit(0);
 }
}
