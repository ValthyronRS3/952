package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;
/** Wiki Rimmington housing cast. Existing authored Alfred is reused; no legacy House engine. */
public final class Native950HousingEntrances {
 private static final int[][] ROWS={{4247,2950,3230},{22673,2948,3227}};
 private static Object verified;
 private Native950HousingEntrances(){}
 public static boolean isAuthoredRow(int id,int x,int y,int plane){if(plane!=0)return false;for(int[] r:ROWS)if(r[0]==id&&r[1]==x&&r[2]==y)return true;return false;}
 public static synchronized void verify(){if(Cache.STORE==verified&&verified!=null)return;
  if(!Cache.isFlatReadOnly())throw new IllegalStateException("Housing entrances need current cache");
  try(InputStream in=Native950HousingEntrances.class.getResourceAsStream("/native950/housing-entrances-950.properties")){
   if(in==null)throw new IllegalStateException("Missing housing entrance pins");Properties pins=new Properties();pins.load(in);
   for(String key:pins.stringPropertyNames()){String[] a=key.split("\\.");byte[] b=Cache.STORE.getIndexes()[Integer.parseInt(a[0])].getFile(Integer.parseInt(a[1]),Integer.parseInt(a[2]));if(b==null)throw new IllegalStateException("Missing housing asset "+key);StringBuilder hex=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(b))hex.append(String.format("%02x",v&255));if(!pins.getProperty(key).equals(hex.toString()))throw new IllegalStateException("Changed housing asset "+key);}
  }catch(Exception e){throw new IllegalStateException("Unverified housing entrances",e);}verified=Cache.STORE;
 }
 public static int populateRegion(int region){int added=0;for(int[] row:ROWS){WorldTile tile=new WorldTile(row[1],row[2],0);if(tile.getRegionId()!=region)continue;verify();boolean present=false;for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==row[0]&&n.getPlane()==0&&n.withinDistance(tile,8)){present=true;break;}if(present)continue;World.getRegion(region).quickLoad();if(!World.isFloorFree(0,row[1],row[2]))throw new IllegalStateException("Housing entrance anchor is blocked");NPC n=NPC.createNative950Diagnostic(row[0],tile);if(Native950AuthoredSources.placeAuthored(n,null,0,"housing"))added++;}return added;}
}
