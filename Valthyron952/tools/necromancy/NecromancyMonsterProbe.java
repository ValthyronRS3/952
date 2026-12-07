import com.rs.cache.Cache;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.game.player.client.Native950NpcCombatCatalog;
import com.rs.game.player.client.Native950NpcCombatProfile;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Read-only: which wiki-recommended Necromancy training monsters the current basic combat catalogue admits. */
public final class NecromancyMonsterProbe {
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));
  com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
  System.out.println("AUTHORED combatDefs="+com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.getDefinitions().size()+" stats="+com.rs.utils.data.parsers.npcs.NPCStatsDataParser.getDefinitions().size());
  Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
 }
 static void run(){
  int[] ids={41,288,951,1017,1401,1402,2313,73,74,75,76,1826,2714,3622,90,91,92,93,1471,2036,2037,2715,3151,4384,4385,4386,103,104,491,1541,1549,2716,2931,4387,4388,
   158,1052,1053,1218,1618,1619,1880,1881,1926,1927,1928,1929,1930,1931,4381,4382,4383,82,83,84,677,1604,1605,1612,1613,1615,4230,1648,2783,
   30425,30426,30017,30020,30019,30166,30167,30260,30261};
  for(int id:ids){
   Native950NpcCombatCatalog.Resolution r=Native950NpcCombatCatalog.inspectRunningCache(id);
   Native950NpcCombatProfile p=r.profile;
   com.rs.cache.loaders.NPCDefinitions d=com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);
   System.out.println("MONSTER "+id+" '"+(d==null?"?":d.name)+"' cb="+(d==null?-1:d.combatLevel)+" verdict="+Native950IdValidity.get().verdict(Native950IdValidity.Kind.NPC,id)+
     (p==null?" REFUSED: "+r.reason:" ok hpEngine="+p.hp+" (LP "+(p.hp*10)+") maxHit="+p.maxHit+" speed="+p.attackSpeed+" atk="+p.attackLevel+" def="+p.defenceLevel+" size="+p.size));
  }
 }
}
