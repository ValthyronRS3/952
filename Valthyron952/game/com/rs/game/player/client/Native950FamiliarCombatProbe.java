package com.rs.game.player.client;
import com.rs.cache.*;import com.rs.cache.loaders.*;import com.rs.game.npc.combat.*;import com.rs.utils.data.parsers.npcs.*;import com.rs.utils.data.parsers.npcs.pojos.*;import java.nio.file.*;import java.util.*;
public final class Native950FamiliarCombatProbe{
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));NPCCombatDefinitionsDataParser.init();NPCStatsDataParser.init();
  Native950Familiars.verifyCacheBindings();
  for(Native950Familiars.Profile p:Native950Familiars.profiles()){
   NPCDefinitions d=NPCDefinitions.decodeStrict947(p.npcId,Cache.STORE.getIndexes()[18].getFile(p.npcId>>>7,p.npcId&127),null);
   NPCCombatDefinition c=NPCCombatDefinitionsDataParser.getDefinitions().get(p.npcId);NPCStats s=NPCStatsDataParser.getDefinitions().get(p.npcId);
   System.out.println(p.pouchId+"\t"+p.npcId+"\t"+p.name+"\tsize="+d.size+" render="+d.renderEmote+" level="+d.combatLevel+"\tparams="+new TreeMap<>(d.clientScriptData)
    +"\tcombat="+(c==null?"null":c.getHitpoints()+","+c.getMaxHit()+","+c.attackStyle+","+c.getAttackDelay()+","+c.getAttackAnim()+",bound="+Native950NpcCombatAnimations.durationCycles(c.getAttackAnim())+",compatible="+Native950NpcCombatAnimations.compatibleWithRender(d.renderEmote,c.getAttackAnim()))+"\tstats="+s);
  }
  for(int id:new int[]{6829,8293,7810,8183,8190,7694,8068,8069,8070,8189}){
   byte[] raw=Cache.STORE.getIndexes()[20].getFile(id>>>7,id&127);AnimationDefinitions d=AnimationDefinitions.decodeStrict947(id,raw,null);
   System.out.println("sequence="+id+" cycles="+Native950NpcCombatAnimations.durationCycles(id)+" modern="+d.modernInt26b+" frameLengths="+Arrays.toString(d.anIntArray2153));
  }
 }
}
