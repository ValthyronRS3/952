package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import com.rs.utils.data.parsers.misc.pojos.ShopPojo;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * Explicit current-cache shop menu slots; no global merchant-name or compressed-menu guessing.
 *
 * <p>{@code resources/native950/shops-950.json} names every routed NPC id, its 950 name, the label
 * of its shop option (Trade unless the row says otherwise: Coeden's and Haf's "Shop", Gabooty's
 * "Trade-Co-op") and the {@code data/items/shops.json} store it opens. Batch 2 (the wiki harvest,
 * {@code tools/harvest_shops_wiki_950.py}) routes 251 identities into stores 2000 and up; the
 * definitions of every routed NPC, every stocked item, the price enums and the currency scripts are
 * SHA-256 pinned in {@code shops-batch2-950.properties} next to batch 1's
 * {@code shop-coverage-950.properties}, and both are verified before the first shop opens.
 */
public final class Native950Shops {
 private static final Object OPENING=new Object();
 private static Object verifiedStore;
 private static final Map<Integer,Row> NPCS=new LinkedHashMap<>();
 private static Row[] rows;
 private static Properties batch2,round2Pins,round3Pins;
 /** Batch 1 pins: six scripts, two enums, 24 NPC and 152 item definitions. */
 static final int BATCH1_PINS=184;
 static final String BATCH2_PINS="/native950/shops-batch2-950.properties";
 /** Round 2 (stream shopsfix): the merchant and items the wiki-id name map added, disjoint from batch 2's pins. */
 static final String ROUND2_PINS="/native950/shopsfix-950.properties";
 /** Round 3 (stream shops3): the zemomark merchant and rows, disjoint from batch 2's and round 2's pins. */
 static final String ROUND3_PINS="/native950/shops3-950.properties";
 private static final class Row {int[] npcIds;String npcName,name,option;int shopId;com.rs.utils.data.parsers.misc.pojos.ShopItem[] items;transient ShopViewer normal,iron;}
 private Native950Shops(){}
 private static String label(Row r){return r.option==null||r.option.isEmpty()?"Trade":r.option;}
 public static boolean handles(NPC n,int option){if(n==null||!n.isNative950()||option<1||option>5)return false;load();Row r=NPCS.get(n.getId());return r!=null&&label(r).equals(n.getNative950MenuOption(option));}
 private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
 private static boolean near(Player p,NPC n,int option){return ready(p)&&handles(n,option)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,2)
  &&Native950NpcReach.canInteract(p,n);} // r7 reach: shopkeepers are served across their counter
 public static void interact(Player p,NPC n,int option){
  if(!near(p,n,option)||p.getTemporaryAttributtes().containsKey(OPENING))return;
  if((n.getId()==20285||n.getId()==20286)&&Native950QuestRegistry.status(p,204)!=2){p.sendMessage("Complete Plague's End to use the Meilyr Clan Store.");return;}
  String questRefusal=Native950QuestHooks.shopRefusal(p,n);if(questRefusal!=null){p.sendMessage(questRefusal);return;} // QUESTS100: a store a quest unlocks
  if(Native950HerbloreRowan.granny(n.getId())&&!Native950HerbloreRowan.introduced(p)){Native950HerbloreRowan.introduction(p,n);return;} // SKILLS15 herblore: Granny Rowan's services follow her introduction
  verifyCacheBindings();
  int npcId=n.getId(),mode=Native950ShopTransactions.accountMode(p);Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),dialogue=p.getDialogueManager().getDialogue();WorldTile origin=new WorldTile(p),npcOrigin=new WorldTile(n);
  p.getTemporaryAttributtes().put(OPENING,Boolean.TRUE);
  try{
   boolean permit=option==1?p.getControlerManager().processNPCClick1(n):option==2?p.getControlerManager().processNPCClick2(n):option==3?p.getControlerManager().processNPCClick3(n):option==4?p.getControlerManager().processNPCClick4(n):option==5?p.getControlerManager().processNPCClick5(n):false;
   if(!permit||n.getId()!=npcId||mode!=Native950ShopTransactions.accountMode(p)||!near(p,n,option)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||p.getDialogueManager().getDialogue()!=dialogue||!origin.matches(p)||!npcOrigin.matches(n))return;
   p.stopAll(true,true);
   if(n.getId()!=npcId||mode!=Native950ShopTransactions.accountMode(p)||!near(p,n,option)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||p.getDialogueManager().getDialogue()!=null||!origin.matches(p)||!npcOrigin.matches(n))return;
   Row r=NPCS.get(n.getId());
   // Facing is locked only once the screen is actually up: a refused open, or a callback that
   // closed the screen while it was being built, must not leave the player turned to the merchant.
   if(r.shopId!=0){if(ShopsDataParser.openShop(p,r.shopId))bound(p,n,Native950ShopUi.viewing(p));return;}
   boolean iron=p.isIronMan()||p.isHCIronMan()||p.isNoviceIronMan()||p.isExpertIronMan()||p.isIntermediateIronMan();ShopViewer opened=iron?r.iron:r.normal;opened.addPlayer(p);bound(p,n,opened);
  }finally{p.getTemporaryAttributtes().remove(OPENING);}
 }
 /** Binds the merchant and locks facing, but only while {@code shop} is the screen the player ended up with. */
 private static void bound(Player p,NPC n,ShopViewer shop){if(shop==null||Native950ShopUi.viewing(p)!=shop)return;Native950ShopTransactions.bindMerchant(p,n);Native950FaceLock.lock(p,n);Native950AchievementShops.opened(p,n,shop);}
 public static void restoreStock(){if(rows!=null)for(Row r:rows)if(r.normal!=null){r.normal.restoreItems();r.iron.restoreItems();}}
 static int[] merchantIds(){load();int[] ids=new int[NPCS.size()];int i=0;for(int id:NPCS.keySet())ids[i++]=id;return ids;}
 /** The store key the roster opens for {@code npcId}, or -1 when the NPC is not a routed merchant. */
 public static int shopId(int npcId){load();Row r=NPCS.get(npcId);return r==null?-1:r.shopId;}
 /** The 1-based menu slot carrying the merchant's shop option, or -1. */
 static int option(int id){load();Row r=NPCS.get(id);String want=r==null?"Trade":label(r);NPCDefinitions n=NPCDefinitions.getNPCDefinitions(id);for(int i=0;i<5;i++)if(want.equals(n.menuOptions[i]))return i+1;return -1;}
 /** Routing metadata is cache-free: unrelated NPC clicks must not initialize shop item definitions. */
 private static synchronized void load(){
  if(rows!=null)return;try(InputStream in=Native950Shops.class.getResourceAsStream("/native950/shops-950.json")){
   if(in==null)throw new IllegalStateException("Missing merchant roster");Gson gson=new Gson();Row[] parsed=gson.fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),Row[].class);
   for(Row r:parsed){if(r.npcIds==null||r.npcName==null)throw new IllegalStateException("Invalid merchant row");
    for(int id:r.npcIds)if(NPCS.put(id,r)!=null)throw new IllegalStateException("Duplicate merchant "+id);
   }rows=parsed;
  }catch(Exception e){NPCS.clear();throw new IllegalStateException("Cannot load950 merchants",e);}
 }
 static String pinKey(int index,int archive,int file){return index+"."+archive+"."+file;}
 /** True when the batch-2 pin file (already verified) carries the definition {@code index.archive.file}. */
 static boolean pinned(int index,int archive,int file){String key=pinKey(index,archive,file);return batch2!=null&&batch2.containsKey(key)||round2Pins!=null&&round2Pins.containsKey(key)||round3Pins!=null&&round3Pins.containsKey(key);}
 static String sha256(byte[] raw)throws Exception{StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));return hash.toString();}
 private static void verifyPins(Properties pins,String what)throws Exception{
  for(String key:pins.stringPropertyNames()){String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
   if(raw==null)throw new IllegalStateException("Missing "+what+" asset "+key);if(!pins.getProperty(key).equals(sha256(raw)))throw new IllegalStateException("Changed "+what+" asset "+key);}
 }
 public static synchronized void verifyCacheBindings(){
  if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Current950 cache required");load();Properties pins=new Properties(),second=new Properties(),round2=new Properties(),round3=new Properties();
  try(InputStream in=Native950Shops.class.getResourceAsStream("/native950/shop-coverage-950.properties");InputStream in2=Native950Shops.class.getResourceAsStream(BATCH2_PINS);InputStream in3=Native950Shops.class.getResourceAsStream(ROUND2_PINS);InputStream in4=Native950Shops.class.getResourceAsStream(ROUND3_PINS)){
   if(in==null)throw new IllegalStateException("Missing merchant pins");pins.load(in);if(pins.size()!=BATCH1_PINS)throw new IllegalStateException("Incomplete merchant pins");
   verifyPins(pins,"merchant");
   if(in2==null)throw new IllegalStateException("Missing batch-2 merchant pins");second.load(in2);verifyPins(second,"batch-2 merchant");
   if(in3==null)throw new IllegalStateException("Missing round-2 merchant pins");round2.load(in3);verifyPins(round2,"round-2 merchant");
   for(String key:round2.stringPropertyNames())if(second.containsKey(key))throw new IllegalStateException("Round-2 pin "+key+" repeats a batch-2 pin");
   if(in4==null)throw new IllegalStateException("Missing round-3 merchant pins");round3.load(in4);verifyPins(round3,"round-3 merchant");
   for(String key:round3.stringPropertyNames())if(second.containsKey(key)||round2.containsKey(key))throw new IllegalStateException("Round-3 pin "+key+" repeats an earlier pin");
   // Every routed identity must be pinned, together with the currency scripts and price enums the transactions reproduce.
   for(int id:NPCS.keySet())if(!second.containsKey(pinKey(18,id>>>7,id&127))&&!round2.containsKey(pinKey(18,id>>>7,id&127))&&!round3.containsKey(pinKey(18,id>>>7,id&127)))throw new IllegalStateException("Unpinned merchant "+id);
   for(int script:new int[]{2720,6077,12750,12649,1425})if(!second.containsKey(pinKey(12,script,0)))throw new IllegalStateException("Unpinned shop script "+script);
   for(int e:new int[]{731,732,733,1441})if(!second.containsKey(pinKey(17,e>>>8,e&255)))throw new IllegalStateException("Unpinned price enum "+e);
   for(int item:new int[]{995,6529,6306})if(!second.containsKey(pinKey(19,item>>>8,item&255)))throw new IllegalStateException("Unpinned currency item "+item);
   // Round 3's two client currency codes: 4 magic beans (31337) and 5 zemomark (34338), script 12750.
   for(int item:new int[]{31337,34338})if(!round3.containsKey(pinKey(19,item>>>8,item&255)))throw new IllegalStateException("Unpinned round-3 currency item "+item);
   for(Map.Entry<Integer,Row> e:NPCS.entrySet()){NPCDefinitions n=NPCDefinitions.getNPCDefinitions(e.getKey());if(n.transformTo!=null||!e.getValue().npcName.equals(n.name)||option(e.getKey())<1)throw new IllegalStateException("Merchant identity drift "+e.getKey());}
  }catch(Exception e){throw new IllegalStateException("Merchant cache verification failed",e);}
  batch2=second;round2Pins=round2;round3Pins=round3;
  // The stock grid holds what container 139 declares; a store the wiki has outgrown must be
  // declared, not silently cut short.
  Native950ShopStockLimits.verify();
  // Wiki "Shop": rune and broad-arrowhead rows refresh at the daily reset, not 1% a minute.
  Native950ShopRestock.verify();
  // Round 6 (economy): no Convert-only ids, withheld rows, free samples on their retail containers, guide prices.
  Native950ShopEconomy.verify();
  // Round 7 (uifix): the window frame's close 1265:217 and the title-bearing frame builder 8420.
  Native950UiFix.verifyCacheBindings();
  // Only verified ordinary shop entry/preflight can initialize priced stock.
  Gson gson=new Gson();for(Row r:rows)if(r.shopId==0&&r.normal==null){ShopPojo pojo=gson.fromJson(gson.toJson(r),ShopPojo.class);r.normal=new ShopViewer(pojo);r.iron=new ShopViewer((ShopPojo)pojo.clone());}
  verifiedStore=Cache.STORE;
 }
}
