package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.List;
import java.util.Properties;
import java.util.function.Function;
/** Server and native Make-X use the same saved Heart faction reputation for refined anima armour. */
final class Native950CraftingAnima {
 private Native950CraftingAnima(){}
 private static final int[] VARBITS={30870,30864,30871,30865}; // Zaros, Seren, Zamorak, Sliske
 private static Object verified;
 static int faction(int product){
  switch(product){case 37036:case 37039:case 37042:return 0;case 37054:case 37057:case 37060:return 1;case 37045:case 37048:case 37051:return 2;case 37063:case 37066:case 37069:return 3;default:return -1;}
 }
 static Function<Player,String> gate(int product){
  final int faction=faction(product);if(faction<0)return null;
  return p->Native950BSysHeartOfGielinor.reputation(p,faction)>=750?null:
   "You need 750 "+Native950BSysHeartOfGielinor.GODS[faction]+" reputation to craft this refined anima armour.";
 }
 static void publish(Player p,List<Native950ProductionMenu.Choice> choices){
  boolean relevant=false;for(Native950ProductionMenu.Choice c:choices){Native950Production.Recipe r=c.recipe();if(r!=null&&r.produced().length>0&&faction(r.produced()[0].getId())>=0){relevant=true;break;}}
  if(!relevant||p==null||!p.isNative950()||p.getRealChannel()==null)return;verify();
  // Actual13-bit slices preserve all unrelated high bits in both native base varps.
  for(int f=0;f<VARBITS.length;f++)p.getVarsManager().setVarBit(VARBITS[f],Native950BSysHeartOfGielinor.reputation(p,f));
  // These are verified native IDs; the legacy sendConfig allow-list does not contain them.
  p.getRealChannel().write(Native950Packets.varp(6203,p.getVarsManager().getValue(6203)));
  p.getRealChannel().write(Native950Packets.varp(6204,p.getVarsManager().getValue(6204)));
 }
 private static synchronized void verify(){
  if(Cache.STORE!=null&&verified==Cache.STORE)return;
  if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Anima UI requires native cache");
  Properties pins=new Properties();try(InputStream in=Native950CraftingAnima.class.getResourceAsStream("/native950/crafting-anima-ui-950.properties")){
   if(in==null)throw new IllegalStateException("Missing anima UI pins");pins.load(in);
   for(String key:pins.stringPropertyNames()){String[] at=key.split("\\.");int index=Integer.parseInt(at[1]),group=Integer.parseInt(at[2]),file=Integer.parseInt(at[3]);byte[] raw=Cache.STORE.getIndexes()[index].getFile(group,file);if(raw==null)throw new IllegalStateException("Missing anima UI "+key);StringBuilder hash=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",v&255));if(!hash.toString().equals(pins.getProperty(key)))throw new IllegalStateException("Changed anima UI "+key);}
  }catch(java.io.IOException|java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}verified=Cache.STORE;
 }
}
