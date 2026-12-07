package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.player.controllers.Controller;import com.rs.game.player.content.ItemConstants;import com.rs.game.player.content.shops.ShopViewer;import com.rs.game.tasks.WorldTasksManager;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;import com.rs.utils.data.parsers.misc.ShopsDataParser;import com.rs.utils.data.parsers.misc.pojos.*;import io.netty.buffer.*;import io.netty.util.ReferenceCountUtil;import java.nio.file.Paths;import java.lang.reflect.*;import java.util.*;import java.util.concurrent.TimeUnit;
/**
 * Real cached merchants, ISAAC click paths and transaction conservation under hostile callbacks.
 *
 * <p>Batch 2 onwards: every routed merchant (253 identities, 193 wiki stores) opens from its real shop menu
 * slot and sells its first affordable row at the client's price for its currency; the Lumbridge
 * shopkeeper's Talk-to dialogue lands on the same store as Trade; Tokkul and trading-stick stores
 * trade end to end with refusals; sell-back rules (specialty lists, wiki buy=not, currency items,
 * general-store free slots) hold; personalised shelves restock over real scheduler ticks and never
 * touch another viewer's shelf; the batch-1 conservation checks are kept, read against the
 * player's own shelf.
 */
public final class Native950ShopSafetyAcceptance {
 static int checks,inputs;static Native950NpcView view;
 static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950Shops.verifyCacheBindings();
  // The 910 dialogues (GeneralStore, Bob, Aubury...) are registered at boot by the production classpath scanner (Native950Bootstrap "Scanner.scan"); the Talk-to route below needs the same registry.
  Native950World.getInstance().execute(()->{ShopsDataParser.init();com.rs.Scanner.scan();try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){view=new Native950NpcView(null,null);Field nf=Native950Interactions.class.getDeclaredField("npcView");nf.setAccessible(true);nf.set(f.input,view);run(f);view.close();}return null;}).get(600,TimeUnit.SECONDS);
  Field frames=Native950ProductionThirdPassAcceptance.class.getDeclaredField("frames");frames.setAccessible(true);System.out.println("PASS native shops: "+checks+" checks, "+inputs+" real ISAAC inputs, "+frames.getInt(null)+" decoded frames; "+Native950Shops.merchantIds().length+" merchant identities opened from their real menu slots, coin/Tokkul/trading-stick/zemomark trades at the client's prices, personalised shelves with real-tick restock, wiki sell-back rules, isolated iron stock, atomic transfers and stale callback refusals.");
 }
 static void button(Native950ProductionThirdPassAcceptance.Fixture f,int face,int component,int option,int slot,int id){int[] codes={18,122,89,100,81,126,49,66,31,59};int h=(face<<16)|component;ByteBuf b=Unpooled.buffer(10);b.writeByte((codes[option-1]+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(slot);f.send(b);inputs++;f.drain();}
 static void npcClick(Native950ProductionThirdPassAcceptance.Fixture f,NPC n,int option){int[] codes={60,92,27,107,13};ByteBuf b=Unpooled.buffer(4);b.writeByte((codes[option-1]+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);inputs++;f.run(3);}
 static void clear(Native950ProductionThirdPassAcceptance.Fixture f){f.player.getControlerManager().forceStop();f.player.unlock();f.player.setIronMan(false);f.player.closeInterfaces();f.clear();f.player.setMoneyPouchValue(0);}
 static ShopViewer open(Native950ProductionThirdPassAcceptance.Fixture f,int id){check(ShopsDataParser.openShop(f.player,id),"canonical shop opens "+id);f.drain();return Native950ShopUi.viewing(f.player);}
 /** The stock-grid slot holding {@code id} on the player's own shelf. */
 static int slot(Native950ProductionThirdPassAcceptance.Fixture f,ShopViewer s,int id){for(int i=0;i<s.getStoreSize();i++)if(s.nativeStockItemId(f.player,i)==id)return i;throw new AssertionError("no stock "+id);}
 static ShopItem stock(Native950ProductionThirdPassAcceptance.Fixture f,ShopViewer s,int slot){return s.nativeStock(f.player,slot);}
 /** A well-formed one-shelf saved block (tag 21) naming one store key and one main row, written now. */
 static byte[] shelfBlock(int key,int slot,int amount)throws Exception{
  java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();java.io.DataOutputStream out=new java.io.DataOutputStream(bytes);
  out.writeByte(Native950ShopShelves.VERSION);out.writeLong(com.rs.utils.Utils.currentTimeMillis());out.writeByte(1);
  out.writeShort(key);out.writeByte(1);out.writeByte(slot);out.writeInt(amount);out.writeByte(0);
  if(Native950ShopShelves.VERSION>=3)out.writeByte(0); // SKILLS15 coordinator-triage: version 3 blocks carry a paced-row count (Native950ShopShelves.decode, in the 3 Oct baseline); the helper predates it and this stage never ran on master (the census check before it failed), so the EOFException was latent
  out.flush();
  byte[] block=bytes.toByteArray();Native950ShopShelves.validateSaved(block);return block;}
 static long money(Native950ProductionThirdPassAcceptance.Fixture f){return(long)f.amount(995)+f.player.getMoneyPouchValue();}
 static long funds(Native950ProductionThirdPassAcceptance.Fixture f,Native950ShopCurrencies.Family family){return family.coins()?money(f):f.amount(family.itemId);}
 /** Stock-container (139) updates the fixture has decoded so far. */
 static int stockUpdates(Native950ProductionThirdPassAcceptance.Fixture f){int n=0;for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket c:f.captured)if(c.kind==ServerPacket.UPDATE_INV_FULL&&c.body.length>=2&&((((c.body[0]&255)<<8)|(c.body[1]&255))==139))n++;return n;}
 /** Reads the frames waiting on the wire the way the fixture does, keeping every varp (small and large) by id. */
 static Map<Integer,Integer> drainVarps(Native950ProductionThirdPassAcceptance.Fixture f){Map<Integer,Integer> out=new HashMap<>();f.channel.flush();f.channel.runPendingTasks();Object message;
  while((message=f.channel.readOutbound())!=null)try{ByteBuf bytes=(ByteBuf)message;
   while(bytes.isReadable()){int opcode=(bytes.readUnsignedByte()-f.cipher.getAsInt())&255;if(opcode>=128)opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-f.cipher.getAsInt())&255);
    ServerPacket kind=null;for(ServerPacket row:ServerPacket.values())if(row.opcode()==opcode){kind=row;break;}check(kind!=null,"unknown 950 opcode "+opcode);int length=kind.size();if(length==-1)length=bytes.readUnsignedByte();else if(length==-2)length=bytes.readUnsignedShort();
    int at=bytes.readerIndex();
    if(kind==ServerPacket.VARP_SMALL&&length==3)out.put(((bytes.getUnsignedByte(at+2)-128)&255)|(bytes.getUnsignedByte(at+1)<<8),(int)bytes.getByte(at));
    if(kind==ServerPacket.VARP_LARGE&&length==6){int id=((bytes.getUnsignedByte(at)-128)&255)|(bytes.getUnsignedByte(at+1)<<8);int value=(bytes.getUnsignedByte(at+2)<<8)|bytes.getUnsignedByte(at+3)|(bytes.getUnsignedByte(at+4)<<24)|(bytes.getUnsignedByte(at+5)<<16);out.put(id,value);f.varps.put(id,value);}
    bytes.skipBytes(length);}
  }finally{ReferenceCountUtil.release(message);}
  return out;}
 /** One restock minute of the real scheduler: exactly one Native950ShopStock cycle lands inside RESTOCK_TICKS calls. */
 static void restockMinute(){int cycles=Native950ShopStock.cyclesRun();for(int t=0;t<Native950ShopStock.RESTOCK_TICKS;t++)WorldTasksManager.processTasks();check(Native950ShopStock.cyclesRun()==cycles+1,"one restock cycle per "+Native950ShopStock.RESTOCK_TICKS+" scheduler ticks");}
 static NPC place(Native950ProductionThirdPassAcceptance.Fixture f,int id){Player p=f.player;NPC n=NPC.createNative950Diagnostic(id,new WorldTile(3218,3258,0));Native950World.getInstance().addAuthoredNpc(n,null,0);p.setLocation(new WorldTile(3217,3258,0));World.updateEntityRegion(p);p.resetMasks();view.synchronize(p,f.channel,15,true);f.drain();return n;}
 static void run(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
  Player p=f.player;
  // This suite exercises transaction conservation. Dedicated DropSocialSettingsAcceptance
  // covers native warning confirmation, cancellation and stale quotes at retail defaults.
  check(Native950GameSettings.set(p,41749,Integer.MAX_VALUE)&&Native950GameSettings.set(p,41750,Integer.MAX_VALUE),"transaction fixture configures explicit warning thresholds");
  // Every routed merchant is presented through NPC_INFO, clicked at its real shop slot, and sells its first affordable row at the client's price for its currency, from the player's own shelf.
  // One counter per client currency code (script 12750's switch is 0..7), so a store in a newly
  // bound currency is counted rather than thrown out of bounds.
  int opened=0,bought=0,skipped=0,soldTo=0;int[] families=new int[8];int[] merchants=Native950Shops.merchantIds();
  for(int id:merchants){
   clear(f);if(Native950HerbloreRowan.granny(id))Native950HerbloreSkills15Acceptance.grannyMerchant(p,id);/* SKILLS15 herblore: Granny Rowan trades from tier 2 (26136) / tier 3 (26137), after her introduction */NPC n=place(f,id);
   try{int option=Native950Shops.option(id);check(option>=1,"merchant "+id+" has its shop option in the cache menu");
    check(Native950Shops.handles(n,option)&&(option==1||!Native950Shops.handles(n,1)),"only the shop slot is claimed "+id);
    if(id==20285||id==20286){Native950FarmingSpiritTreesAcceptance.quest(p,204,false);npcClick(f,n,option);check(Native950ShopUi.viewing(p)==null,"Meilyr requires Plague's End "+id);Native950FarmingSpiritTreesAcceptance.quest(p,204,true);}
    npcClick(f,n,option);ShopViewer shop=Native950ShopUi.viewing(p);check(shop!=null,"merchant shop opens "+id+" slot "+option+" present="+World.containsNPC(n)+" dead="+n.isDead()+" cant="+n.isCantInteract()+" published="+view.canInteract(p,n.getIndex())+" pos="+p+" npc="+n+" locked="+p.isLocked()+" steps="+p.hasWalkSteps());opened++;
    check(Native950ShopTransactions.available(p,shop),"owned shop active "+id);check(ShopsDataParser.shopForNpc(id)==Native950Shops.shopId(id)&&Native950Shops.shopId(id)>=2000,"dialogue and Trade name the same retail store "+id);
    Native950ShopCurrencies.Family family=Native950ShopCurrencies.of(shop.nativeCurrency());check(family!=null,"routed store trades in a client currency "+id);families[family.code]++;
    int funds=family.coins()?10000000:1000000;f.give(family.itemId,funds);
    int pick=-1;for(int i=0;i<shop.getStoreSize()&&pick<0;i++){ShopItem row=stock(f,shop,i);if(row==null||row.getAmount()<=0)continue;String name=Native950CacheItems.definition(row.getId()).getName().toLowerCase();if(name.contains("cape")||name.contains("hood")||com.rs.game.activites.halloween.ClueScrollDistributor.isClueScroll(row.getId())||family.buyPrice(row.getId())>funds)continue;pick=i;}
    if(pick<0){
     // Wiki "Shop": specialist shops keep 0-stock placeholder rows they still buy. Prove the sale instead.
     int row=-1;for(int i=0;i<shop.getStoreSize()&&row<0;i++){ShopItem r=stock(f,shop,i);if(r!=null&&r.getAmount()==0&&!r.isNoBuyback())row=i;}
     if(row>=0){int item=shop.nativeStockItemId(p,row);f.give(item,1);long had=funds(f,family);button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(item),item);check(f.amount(item)==0&&funds(f,family)-had==family.sellPrice(item)&&stock(f,shop,row).getAmount()==1,"a 0-stock specialist row buys its item at the Sell-tab price "+id+" item "+item);soldTo++;}
     skipped++;continue;}
    int item=shop.nativeStockItemId(p,pick),before=f.amount(item),shelf=stock(f,shop,pick).getAmount();ShopItem shared=shop.nativeStock(pick);int sharedAmount=shared==null?-1:shared.getAmount();long had=funds(f,family);
    button(f,1265,20,2,pick,item);
    check(f.amount(item)==before+1&&had-funds(f,family)==family.buyPrice(item),"first affordable row buys at the client's "+family.name+" price "+id+" item "+item+" price "+family.buyPrice(item)+" paid "+(had-funds(f,family))+" got "+(f.amount(item)-before));
    check(stock(f,shop,pick).getAmount()==shelf-1&&(shared==null||shared.getAmount()==sharedAmount),"purchase moves the player's shelf, never the shared 910 stock "+id);bought++;
    if(id==583){int eye=slot(f,shop,221);had=money(f);button(f,1265,20,2,eye,221);check(f.amount(221)==1&&had-money(f)==3,"Betty's eye of newt costs three coins");}
   }finally{p.closeInterfaces();World.removeNative950Npc(n);}
  }
  check(opened==merchants.length&&opened>=253,"every routed merchant opened: "+opened+" of "+merchants.length);
  check(bought==240+2+3/* SKILLS15 herblore: Granny Rowan 26136/26137 (store 3550); SKILLS15 crafting: +3 on b/crafting (Crafting Guild Supplies 2732/2733, store 2200) */&&skipped==17&&soldTo==8,/* NPCSPAWNS3 fixes: +2 routed stores (Fremennik Fishmonger 2196, Island Fishmonger 2197) */"240 stores sold their first affordable row; the 17 without one are the eight wiki 0-stock specialist buyers (each bought a listed item), the eight cape shops and (round 6) Ye Olde Tea Shoppe, whose only row, Cup of tea, is withheld (cache value 1, wiki 10): bought "+bought+" skipped "+skipped+" soldTo "+soldTo);
  check(families[0]>=248&&families[2]==3&&families[1]==1&&families[5]==1&&families[4]==0,"coin, Tokkul (3), trading-stick (1) and zemomark (1) merchants all routed, and no store claims magic beans: "+Arrays.toString(families));
  // The player's own shelves are bounded; the world's shared Milk Shop shelf belongs to nobody and sits outside that budget.
  check(Native950ShopStock.shelvesOf(p).size()<=Native950ShopStock.PLAYER_SHELVES,"one player's live shelves are bounded: "+Native950ShopStock.shelvesOf(p).size());
  check(Native950ShopStock.shelves()<=Native950ShopStock.PLAYER_SHELVES+Native950ShopRestock.sharedStores().size(),"live shelves in total are bounded: "+Native950ShopStock.shelves());
  check(Native950ShopStock.scheduled(),"the restock task is registered once shelves exist");
  // Drift and unsupported menu slots do not become shops.
  NPC banker=NPC.createNative950Diagnostic(553,new WorldTile(3218,3258,0));check(!Native950Shops.handles(banker,3),"old Aubury553 remains banker");check(!Native950Shops.handles(NPC.createNative950Diagnostic(519,new WorldTile(3218,3258,0)),1),"Talk is not Trade");
  check(!Native950Shops.handles(NPC.createNative950Diagnostic(6988,new WorldTile(3218,3258,0)),3),"Pikkupstix stays with the native summoning shop");
  // Talk-to on the Lumbridge shopkeeper: the 910 GeneralStore dialogue, driven by real inputs, lands on the store Trade opens.
  clear(f);NPC keeper=place(f,520);
  try{npcClick(f,keeper,Native950Shops.option(520));ShopViewer byTrade=Native950ShopUi.viewing(p);check(byTrade!=null&&Native950Shops.shopId(520)==2100,"shopkeeper Trade opens the Lumbridge General Store");p.closeInterfaces();f.drain();
   npcClick(f,keeper,1);f.run(2);check(p.getDialogueManager().hasDialogue(),"encrypted Talk-to opens the shopkeeper dialogue");
   check(p.getNative950Dialogues().interfaceId()==1184,"shopkeeper greets on 1184, got "+p.getNative950Dialogues().interfaceId());f.response(1184,15);inputs++;f.drain();
   check(p.getNative950Dialogues().interfaceId()==1188,"shopkeeper offers options on 1188");f.response(1188,8);inputs++;f.drain();
   check(Native950ShopUi.viewing(p)==byTrade,"'I'd like to see your goods' opens the same store as Trade");
   f.give(995,1000);int pot=slot(f,byTrade,1931);long had=money(f);button(f,1265,20,2,pot,1931);check(f.amount(1931)==1&&had-money(f)==Native950ShopPrices.buy(1931),"the dialogue-opened store trades");
  }finally{p.closeInterfaces();World.removeNative950Npc(keeper);}
  // The stores below were already visited by the merchant loop; start them from base stock again (shelves are in-memory test state).
  clear(f);Native950ShopStock.reset();check(Native950ShopStock.shelves()==0,"every shelf forgotten");
  // Tokkul: TzHaar-Mej-Roh's Rune Store (2170). The client prints the price from varp 306 = 2 and the held amount from varp 6526.
  f.give(6529,1000);f.drain();check(ShopsDataParser.openShop(p,2170),"Tokkul rune store opens");Map<Integer,Integer> varps=drainVarps(f);ShopViewer tz=Native950ShopUi.viewing(p);
  check(tz.nativeCurrency()==ShopCurrency.TOKKUL&&Integer.valueOf(2).equals(varps.get(306))&&Integer.valueOf(1000).equals(varps.get(6526)),"opening a Tokkul store sends currency code 2 in varp 306 and the held 1000 Tokkul in varp 6526: "+varps.get(306)+"/"+varps.get(6526));
  int fire=slot(f,tz,554);check(stock(f,tz,fire).isNoBuyback()&&stock(f,tz,fire).getAmount()==7000,"fire rune row: 7000 stock, buy=not (wiki)");
  check(Native950ShopPrices.buy(554,2)==26&&Native950ShopPrices.buy(6568,2)==90000&&Native950ShopPrices.buy(562,2)==210,"Tokkul prices: fire rune 26 (enum 731), obsidian cape 90000 (value 60000 x 3/2), chaos rune 210");
  button(f,1265,20,2,fire,554);check(f.amount(554)==1&&f.amount(6529)==974&&p.getMoneyPouchValue()==0,"a fire rune costs 26 Tokkul from the backpack; the pouch is untouched");
  check(Integer.valueOf(974).equals(f.varps.get(6526)),"the held Tokkul is republished after the trade: "+f.varps.get(6526));
  button(f,1265,20,6,fire,554);check(f.amount(554)==38&&f.amount(6529)==12&&stock(f,tz,fire).getAmount()==6962,"Buy 500 buys the 37 runes 974 Tokkul afford");
  int chaos=slot(f,tz,562);button(f,1265,20,2,chaos,562);check(f.amount(562)==0&&f.amount(6529)==12&&stock(f,tz,chaos).getAmount()==2100,"a chaos rune (210 Tokkul) is refused with 12 Tokkul; nothing moves");
  button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(554),554);check(f.amount(554)==38&&f.amount(6529)==12&&stock(f,tz,fire).getAmount()==6962,"the TzHaar store never buys runes back (wiki buy=not)");
  button(f,1265,20,2,f.slot(6529),6529);check(f.amount(6529)==12,"Tokkul itself is currency, never stock");
  p.closeInterfaces();f.drain();
  // Trading sticks: Gabooty's Cooperative (2054), opened from his real Trade-Co-op slot.
  clear(f);f.give(6306,1000);f.give(1625,5);f.give(1349,1);NPC gabooty=place(f,2520);
  try{int option=Native950Shops.option(2520);check(option==3&&"Trade-Co-op".equals(gabooty.getNative950MenuOption(option)),"Gabooty's shop option is Trade-Co-op in slot 3");
   npcClick(f,gabooty,option);ShopViewer coop=Native950ShopUi.viewing(p);check(coop!=null&&coop.nativeCurrency()==ShopCurrency.TRADING_STICKS,"Trade-Co-op opens the trading-stick store");
   check(Native950ShopPrices.buy(6313,1)==500&&Native950ShopPrices.sell(1625,1)==6&&Native950ShopPrices.sell(6313,1)==150,"stick prices follow the default client formula: opal machete 500/150, uncut opal 6 (wiki 500/150, 6)");
   int machete=slot(f,coop,6313);button(f,1265,20,2,machete,6313);check(f.amount(6313)==1&&f.amount(6306)==500&&stock(f,coop,machete).getAmount()==9,"an opal machete costs 500 trading sticks");
   button(f,1265,32,1,-1,-1);int opal=slot(f,coop,1625);check(stock(f,coop,opal).getAmount()==0,"the uncut opal row starts at the wiki's 0 stock");
   button(f,1265,20,2,f.slot(1625),1625);check(f.amount(1625)==4&&f.amount(6306)==506&&stock(f,coop,opal).getAmount()==1,"an uncut opal sells for 6 trading sticks into the store's own row");
   button(f,1265,20,7,f.slot(1625),1625);check(f.amount(1625)==0&&f.amount(6306)==530&&stock(f,coop,opal).getAmount()==5,"Sell All sells the other four at 6 each");
   button(f,1265,20,2,f.slot(1349),1349);check(f.amount(1349)==1&&f.amount(6306)==530,"Gabooty buys only what he stocks: an iron hatchet is refused");
   restockMinute();check(stock(f,coop,opal).getAmount()==4,"sold-in stock decays by max(1, 5/100) = 1 per minute towards the wiki base of 0");
  }finally{p.closeInterfaces();World.removeNative950Npc(gabooty);}
  // Zemomark, client currency code 5 (round 3): Xuan's Fresh Produce (2195). Script 12750's case 5
  // is inv_getnum(93, 34338), so the CLIENT counts the backpack itself and the server publishes only
  // the code in varp 306 - no balance varp, and therefore no held()/displayed() problem to have.
  clear(f);Native950ShopStock.reset();f.give(34338,1000);f.drain();
  check(ShopsDataParser.openShop(p,2195),"Xuan's zemomark store opens");Map<Integer,Integer> zemo=drainVarps(f);ShopViewer produce=Native950ShopUi.viewing(p);
  check(produce!=null&&produce.nativeCurrency()==ShopCurrency.ZEMOMARK&&Native950Shops.shopId(20858)==2195,"Xuan (20858) routes to the zemomark store 2195");
  check(Integer.valueOf(5).equals(zemo.get(306)),"a zemomark store sends currency code 5 in varp 306: "+zemo.get(306));
  check(!zemo.containsKey(6526)&&!zemo.containsKey(6527)&&!zemo.containsKey(6528)&&!zemo.containsKey(6529),"code 5 publishes no balance varp: the client reads the backpack");
  check(Native950ShopPrices.buy(1942,5)==16&&Native950ShopPrices.sell(1942,5)==4&&Native950ShopPrices.buy(1957,5)==12&&Native950ShopPrices.buy(34462,5)==100,"the client's code-5 prices are the wiki's own: raw potato 16/4, onion 12, Doogle leaves 100");
  check(Native950ShopPrices.sell(311,0)==13&&Native950ShopPrices.sell(311,5)==1,"script 6077 zeroes the sell percentage for a code-5 item whose param 2195 is 35 (tools): harpoon 13 coins but 1 zemomark");
  int potato=slot(f,produce,1942);button(f,1265,20,2,potato,1942);
  check(f.amount(1942)==1&&f.amount(34338)==984&&p.getMoneyPouchValue()==0&&stock(f,produce,potato).getAmount()==0,"a raw potato costs 16 zemomarks from the backpack; the pouch is untouched");
  button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(1942),1942);
  check(f.amount(1942)==0&&f.amount(34338)==988&&stock(f,produce,potato).getAmount()==1,"Xuan buys the potato back for the client's 4 zemomarks, into its own row");
  button(f,1265,20,2,f.slot(34338),34338);check(f.amount(34338)==988,"a zemomark is currency, never stock");
  // Magic beans, code 4: priced but deliberately unrouted. Enum 3295 is Martin the Master Gardener's
  // promotional reward shop (a hoe and 23 farming seeds), not the player-owned farm, whose beans are
  // item 43968; Martin carries no shop option in the 950 cache, so no store claims the code.
  check(Native950ShopPrices.buy(31348,4)==750&&Native950ShopPrices.buy(5295,4)==14&&Native950ShopPrices.buy(5315,4)==500,"code 4 prices come from enum 3295: hoe 750, ranarr seed 14, yew seed 500 magic beans (wiki)");
  check(Native950ShopCurrencies.of(ShopCurrency.MAGIC_BEANS)!=null&&Native950ShopCurrencies.of(ShopCurrency.MAGIC_BEANS).itemId==31337,"magic beans price as client code 4 with the client's own item 31337");
  p.closeInterfaces();f.drain();
  // Restock over real scheduler ticks, on the viewer's own shelf, with the grid re-sent while the store is open.
  clear(f);f.give(995,100000);ShopViewer bob=open(f,2019);int hatchet=slot(f,bob,1349);check(bob.nativeBaseAmount(hatchet)==10&&stock(f,bob,hatchet).getAmount()==10,"Bob stocks 10 iron hatchets (wiki)");
  button(f,1265,20,3,hatchet,1349);check(f.amount(1349)==5&&money(f)==100000-5*1260&&stock(f,bob,hatchet).getAmount()==5,"Buy 5 leaves 5 on the shelf");
  int updates=stockUpdates(f);restockMinute();f.drain();check(stock(f,bob,hatchet).getAmount()==6,"a restock minute adds max(1, 10/100) = 1 hatchet");check(stockUpdates(f)>updates,"the live viewer's stock is re-sent after the restock");
  for(int minute=0;minute<4;minute++)restockMinute();check(stock(f,bob,hatchet).getAmount()==10,"four more minutes return the shelf to base");restockMinute();check(stock(f,bob,hatchet).getAmount()==10,"a shelf at base stays at base");
  int sharedHatchet=bob.nativeStock(hatchet).getAmount();check(sharedHatchet==10,"the shared 910 stock never moved");
  p.closeInterfaces();f.drain();check(!Native950ShopTransactions.available(p,bob),"a closed store is stale for its viewer");button(f,1265,20,2,hatchet,1349);check(f.amount(1349)==5,"a stale grid click buys nothing");
  check(Native950ShopStock.has(p,bob),"the shelf outlives the screen");restockMinute();check(!Native950ShopStock.has(p,bob),"an unobserved shelf back at base is dropped by the next cycle");
  // Per-store restock rules (round 3). Wiki "Shop" update history, Patch Notes (26 June 2017): ten
  // routed stores "reset at 00:00 game time" instead of creeping 1% a minute.
  clear(f);Native950ShopStock.reset();f.give(995,1000000);
  // SKILLS15 coordinator-triage: the test clock is installed BEFORE the store opens. A shelf anchors its day
  // receipt (Native950ShopStock.Shelf.dailyDay) to the clock it is created under, and advanceDaily treats a
  // clock behind that receipt as a backwards adjustment (no reset), so a seam set to 2020 after the shelf was
  // created under the real wall clock could never reach "a new UTC day" (same latent fault as the known
  // Native950WeeklyShopAcceptance "live midnight" row). The expectation itself is unchanged and is the wiki's:
  // Shop, update history, 26 June 2017 - "The stock of the following shops now reset at 00:00 game time".
  final long[] clock={1_600_000_000_000L};
  Native950ShopRestock.clock(new java.util.function.LongSupplier(){public long getAsLong(){return clock[0];}});
  ShopViewer gerrant=open(f,2061);
  check(Native950ShopRestock.refreshesDailyStore(gerrant)&&Native950ShopRestock.dailyStores().size()==12/* NPCSPAWNS3 fixes: + Fremennik Fishmonger, Island Fishmonger */,"Gerrant's Fishy Business is one of the twelve declared whole-store daily resets");
  check(!Native950ShopRestock.refreshesDailyStore(bob),"a store the wiki does not list keeps the 1%-a-minute rule");
  int gnet=slot(f,gerrant,303);check(gerrant.nativeBaseAmount(gnet)==10&&stock(f,gerrant,gnet).getAmount()==10,"Gerrant stocks 10 small fishing nets (wiki)");
  check(!Native950ShopRestock.refreshesDaily(303),"a small fishing net is not one of the daily ITEM rows - the rule here is the store's");
  button(f,1265,20,3,gnet,303);check(f.amount(303)==5&&stock(f,gerrant,gnet).getAmount()==5,"Buy 5 leaves 5 on the shelf");
  restockMinute();restockMinute();restockMinute();
  check(stock(f,gerrant,gnet).getAmount()==5,"three minutes inside one day add nothing back to a daily-reset store");
  clock[0]+=Native950ShopRestock.DAY_MILLIS;restockMinute();
  check(stock(f,gerrant,gnet).getAmount()==10,"the first cycle of a new UTC day puts the whole store back to base");
  Native950ShopRestock.clock(null);p.closeInterfaces();f.drain();
  // Wiki "Shop", Personalised shops: the Milk Shop is the one store whose stock "is still shared
  // amongst all players on a given world", so its shelf belongs to the world, not to the character.
  clear(f);Native950ShopStock.reset();f.give(995,100000);
  ShopViewer milk=open(f,2158);check(Native950ShopRestock.sharedStock(milk)&&Native950ShopRestock.sharedStores().size()==1,"the Milk Shop is the one declared shared-stock store");
  check(!Native950ShopRestock.sharedStock(gerrant),"every other store stays personalised");
  int bucket=slot(f,milk,1927);check(milk.nativeBaseAmount(bucket)==200&&stock(f,milk,bucket).getAmount()==200,"the Milk Shop stocks 200 buckets of milk (wiki)");
  button(f,1265,20,4,bucket,1927);check(f.amount(1927)==10&&stock(f,milk,bucket).getAmount()==190,"Buy 10 leaves 190 on the shared shelf");
  check(Native950ShopStock.shelvesOf(p).isEmpty(),"a shared shelf belongs to no character, so nothing is saved for it");
  Native950ShopStock.forget(p);
  check(Native950ShopStock.has(p,milk)&&stock(f,milk,bucket).getAmount()==190,"forgetting the character's shelves leaves the world's Milk Shop shelf alone");
  // A character saved BEFORE the store became world-shared still names it in tag 21; restoring that
  // block on login must not write one character's rows into the shelf the whole world trades against.
  Native950ShopShelves.restore(p,shelfBlock(2158,bucket,5));
  check(stock(f,milk,bucket).getAmount()==190,"a saved Milk Shop shelf is dropped on restore, never applied to the world's shared shelf: "+stock(f,milk,bucket).getAmount());
  p.closeInterfaces();f.drain();clear(f);f.give(995,100000);
  ShopViewer control=open(f,2019);int controlSlot=slot(f,control,1349);button(f,1265,20,2,controlSlot,1349);
  check(stock(f,control,controlSlot).getAmount()==9,"the control store's shelf moved");Native950ShopStock.forget(p);
  check(!Native950ShopStock.has(p,control)&&stock(f,control,controlSlot).getAmount()==10,"a personalised shelf IS forgotten with the character, which is the difference");
  p.closeInterfaces();f.drain();Native950ShopStock.reset();
  // A MID-SESSION feature checkpoint must not rebuild the live shelves. Native950LifeSigns commits
  // its cooldown with capture(player).with(TAG, ...) and then stores the snapshot; storing it by way
  // of restore() would run Native950ShopShelves.restore, which begins by forgetting every live
  // shelf and rebuilds only the ones the saved block's 48-shelf / 4,096-byte bounds held.
  clear(f);Native950ShopStock.reset();f.give(995,100000);
  ShopViewer checkpoint=open(f,2019);int cs=slot(f,checkpoint,1349);
  button(f,1265,20,2,cs,1349);check(stock(f,checkpoint,cs).getAmount()==9,"the shelf moved before the checkpoint");
  Native950ShopStock.Shelf live=Native950ShopStock.shelf(p,checkpoint);
  Native950FeatureState.capture(p).with(Native950ShopShelves.TAG,new byte[]{9,9,9}).commit(p);
  check(Native950ShopStock.shelf(p,checkpoint)==live&&stock(f,checkpoint,cs).getAmount()==9,"a mid-session checkpoint leaves the live shelf object and its amounts alone");
  check(Native950ShopTransactions.available(p,checkpoint),"and leaves the open screen tradeable");
  p.closeInterfaces();f.drain();Native950ShopStock.reset();
  // Sell caps: a general store takes sold items only into its free slots (container 139 holds 40; Lumbridge lists 13 paid rows since round 6 moved its 4 free samples to the Free! section and restored the paid tinderbox and hammer), then refuses.
  clear(f);List<Integer> spare=new ArrayList<>();for(int store:new int[]{2019,2076,2026,2022}){ShopViewer source=open(f,store);for(ShopItem row:source.getMainStock())if(!spare.contains(row.getId()))spare.add(row.getId());p.closeInterfaces();f.drain();}
  ShopViewer lumbridge=open(f,2100);int free=lumbridge.getStoreSize()-lumbridge.getMainStock().length;check(lumbridge.isGeneralStore()&&free==27,"Lumbridge General Store has 27 free slots, got "+free);
  List<Integer> sold=new ArrayList<>();for(int id:spare){if(sold.size()>free)break;boolean listed=false;for(ShopItem row:lumbridge.getMainStock())if(row.getId()==id)listed=true;if(listed||!ItemConstants.isTradeable(new Item(id)))continue;sold.add(id);f.give(id,1);}
  check(sold.size()==free+1,"fixture holds "+sold.size()+" distinct sellable items for "+free+" free slots");
  button(f,1265,32,1,-1,-1);long paid=0;for(int i=0;i<free;i++){int id=sold.get(i);long had=money(f);button(f,1265,20,2,f.slot(id),id);check(f.amount(id)==0&&money(f)-had==Native950ShopPrices.sell(id),"sold item "+i+" lands in a free slot at 30% of value");paid+=money(f)-had;}
  int last=sold.get(free);long had=money(f);button(f,1265,20,2,f.slot(last),last);check(f.amount(last)==1&&money(f)==had,"the "+(free+1)+"th distinct item is refused: no free slot");
  check(lumbridge.nativeSaleSlot(p,last)<0&&lumbridge.nativeSaleSlot(p,sold.get(0))>=0,"a listed sold item still has its slot; a new one has none");
  restockMinute();check(lumbridge.nativeSaleSlot(p,last)>=0,"sold-in singles decay away after a minute, freeing the slot");button(f,1265,20,2,f.slot(last),last);check(f.amount(last)==0,"and the refused item now sells");
  check(paid>0&&money(f)==paid+Native950ShopPrices.sell(last),"proceeds are exactly the Sell-tab prices");p.closeInterfaces();f.drain();
  // Wiki sell-back rules on coin stores: buy=not rows, specialty lists, listed rows.
  clear(f);f.give(15363,1);f.give(1349,1);ShopViewer aemad=open(f,2000);button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(15363),15363);check(f.amount(15363)==1&&money(f)==0,"Aemad never buys the vial of water pack (wiki buy=not)");
  button(f,1265,20,2,f.slot(1349),1349);check(f.amount(1349)==0&&money(f)==37&&stock(f,aemad,slot(f,aemad,1349)).getAmount()==11,"Aemad buys the listed iron hatchet at 37 into its row");p.closeInterfaces();f.drain();
  clear(f);f.give(1349,1);f.give(554,10);f.give(6529,10);ShopViewer aubury=open(f,2012);button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(1349),1349);check(f.amount(1349)==1&&money(f)==0,"a rune shop refuses a hatchet (not listed)");
  int fireRow=slot(f,aubury,554);int fireBase=stock(f,aubury,fireRow).getAmount();button(f,1265,20,7,f.slot(554),554);check(f.amount(554)==0&&money(f)==10L*Native950ShopPrices.sell(554)&&stock(f,aubury,fireRow).getAmount()==fireBase+10,"Aubury buys listed fire runes at the Sell-tab price");
  button(f,1265,20,2,f.slot(6529),6529);check(f.amount(6529)==10,"a currency item is refused as stock");p.closeInterfaces();f.drain();
  // Skill capes: the client's flat prices, and a 99 cape needs the level (a plain cape as much as a trimmed one).
  check(Native950ShopPrices.buy(9765)==99000&&Native950ShopPrices.buy(9766)==99000&&Native950ShopPrices.buy(31274)==120000&&Native950ShopPrices.buy(9767)==5000,"script 2720 prints 99,000 for Runecrafting capes, 120,000 for the master cape, and the hood's value");
  clear(f);f.give(995,300000);ShopViewer capes=open(f,2137);int rcCape=slot(f,capes,9765);button(f,1265,20,2,rcCape,9765);check(f.amount(9765)==0&&money(f)==300000,"a Runecrafting cape is refused below 99");
  f.level(com.rs.game.player.Skills.RUNECRAFTING,99);button(f,1265,20,2,rcCape,9765);check(f.amount(9765)==1&&money(f)==300000-99000,"at 99 the cape sells for the printed 99,000");p.closeInterfaces();f.drain();
  // Batch-1 conservation checks, read against the player's own shelf.
  clear(f);f.give(995,5000);final int[] adds={0};p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){adds[0]++;return false;}});ShopViewer shop=open(f,1);int ax=slot(f,shop,1349),before=stock(f,shop,ax).getAmount();button(f,1265,20,2,ax,1349);check(adds[0]==1&&f.amount(995)==5000&&f.amount(1349)==0&&stock(f,shop,ax).getAmount()==before,"RED case: refused add preserves coins and stock");
  clear(f);f.give(995,1000);p.setMoneyPouchValue(1000);shop=open(f,1);ax=slot(f,shop,1349);before=stock(f,shop,ax).getAmount();button(f,1265,20,2,ax,1349);check(f.amount(995)==0&&p.getMoneyPouchValue()==740&&f.amount(1349)==1&&stock(f,shop,ax).getAmount()==before-1,"single purchase splits backpack and pouch exactly");
  button(f,1265,32,1,-1,-1);long cash=money(f);button(f,1265,20,2,f.slot(1349),1349);check(f.amount(1349)==0&&money(f)-cash==37,"sell pays current script price37");
  clear(f);f.give(1511,27);f.give(995,1260);shop=open(f,1);button(f,1265,20,2,slot(f,shop,1349),1349);check(f.amount(1511)==27&&f.amount(1349)==1&&money(f)==0,"full bag cash deletion frees exact purchase slot");
  clear(f);f.give(1511,26);f.give(995,10000);shop=open(f,1);button(f,1265,20,4,slot(f,shop,1349),1349);check(f.amount(1349)==1&&money(f)==8740,"partial nonstack purchase debits only one product that fits");
  /* COINS64: the pouch is full at the wiki maximum 2,147,483,649,147,483,647; at 2,147,483,647 it still takes the proceeds */
  clear(f);f.give(1349,28);p.setMoneyPouchValue(Native950Coins.MAX);shop=open(f,1);button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(1349),1349);check(f.amount(1349)==27&&f.amount(995)==37&&p.getMoneyPouchValue()==Native950Coins.MAX,"full pouch sale uses item-freed backpack slot");
  clear(f);f.give(1349,1);p.setMoneyPouchValue(Integer.MAX_VALUE);shop=open(f,1);button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(1349),1349);check(f.amount(1349)==0&&f.amount(995)==0&&p.getMoneyPouchValue()==Integer.MAX_VALUE+37L,"a 2,147,483,647 pouch takes sale proceeds past the int limit");
  clear(f);f.give(995,1);shop=open(f,1);ax=slot(f,shop,1349);before=stock(f,shop,ax).getAmount();button(f,1265,20,7,ax,1349);check(money(f)==1&&f.amount(1349)==0&&stock(f,shop,ax).getAmount()==before,"insufficient money preserves all");
  clear(f);f.give(1511,28);p.setMoneyPouchValue(10000);shop=open(f,1);ax=slot(f,shop,1349);button(f,1265,20,2,ax,1349);check(p.getMoneyPouchValue()==10000&&f.amount(1349)==0,"full inventory no debit");
  clear(f);f.give(995,5000);shop=open(f,1);ax=slot(f,shop,1349);button(f,1265,20,2,ax,1267);check(money(f)==5000&&f.amount(1349)==0,"forged item claim rejected");
  final ShopViewer[] active={null};final int[] pick={0};final int[] nested={0};
  clear(f);f.give(995,5000);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){nested[0]++;check(!Native950ShopTransactions.buy(player,active[0],pick[0],1),"reentrant buy refused");return true;}});active[0]=open(f,1);pick[0]=slot(f,active[0],1349);button(f,1265,20,2,pick[0],1349);check(nested[0]==1&&f.amount(1349)==1&&money(f)==3740,"reentrant callback has one debit/product");
  clear(f);f.give(995,5000);final int coinSlot=f.slot(995);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.getInventory().items.set(coinSlot,new Item(995,5000));return true;}});shop=open(f,1);ax=slot(f,shop,1349);before=stock(f,shop,ax).getAmount();button(f,1265,20,2,ax,1349);check(money(f)==5000&&f.amount(1349)==0&&stock(f,shop,ax).getAmount()==before,"same-ID coin replacement cancels planned purchase");
  clear(f);f.give(1349,1);final int source=f.slot(1349);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){player.getInventory().items.set(source,new Item(1349));return true;}});shop=open(f,1);button(f,1265,32,1,-1,-1);button(f,1265,20,2,source,1349);check(f.amount(1349)==1&&money(f)==0,"same-ID replacement sale cannot credit");
  clear(f);f.give(995,5000);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){player.lock();return true;}});shop=open(f,1);button(f,1265,20,2,slot(f,shop,1349),1349);check(f.amount(1349)==0&&money(f)==5000,"callback lock cancels debit");
  clear(f);f.give(995,5000);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){player.setMoneyPouchValue(123);return true;}});shop=open(f,1);button(f,1265,20,2,slot(f,shop,1349),1349);check(f.amount(1349)==0&&f.amount(995)==5000&&p.getMoneyPouchValue()==123,"callback pouch replacement retained without stale debit");
  clear(f);f.give(995,5000);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){ShopsDataParser.openShop(player,16);return true;}});shop=open(f,1);button(f,1265,20,2,slot(f,shop,1349),1349);check(Native950ShopUi.viewing(p)!=shop&&f.amount(1349)==0&&money(f)==5000,"callback replacement shop remains active");
  clear(f);f.give(1349,1);f.player.getInventory().getItem(f.slot(1349)).setCharges(42);shop=open(f,1);button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(1349),1349);check(f.amount(1349)==1&&money(f)==0&&p.getInventory().getItem(f.slot(1349)).getCharges()==42,"typed modified sale refused");
  clear(f);f.give(1786,600);shop=open(f,1);button(f,1265,32,1,-1,-1);button(f,1265,20,6,f.slot(1786),1786);check(f.amount(1786)==100&&money(f)==2000&&stock(f,shop,slot(f,shop,1785)).getAmount()==500,"notes sell atomically into unnoted stock");
  clear(f);f.give(1349,1);f.give(995,Integer.MAX_VALUE);p.setMoneyPouchValue(Native950Coins.MAX);shop=open(f,1);button(f,1265,32,1,-1,-1);button(f,1265,20,7,f.slot(1349),1349);check(f.amount(1349)==1&&money(f)==Integer.MAX_VALUE+Native950Coins.MAX,"both coin ceilings (backpack 2,147,483,647 and pouch maximum, COINS64) refuse sale without overflow");
  clear(f);f.give(995,5000);shop=open(f,1);p.setLocation(new WorldTile(3217,3259,0));button(f,1265,20,2,slot(f,shop,1349),1349);check(money(f)==5000&&f.amount(1349)==0,"movement invalidates shop owner");p.setLocation(new WorldTile(3217,3258,0));
  clear(f);f.give(995,5000);check(ShopsDataParser.openShopByNpc(p,538),"canonical NPC mapping opens normal store");ShopViewer normal=Native950ShopUi.viewing(p);int normalStock=stock(f,normal,0).getAmount();p.closeInterfaces();p.setIronMan(true);check(ShopsDataParser.openShopByNpc(p,538),"iron NPC mapping adds offset only once");ShopViewer iron=Native950ShopUi.viewing(p);check(iron!=normal&&stock(f,iron,0)!=stock(f,normal,0),"iron stock is a separate store and shelf");button(f,1265,20,2,0,iron.nativeStockItemId(p,0));check(stock(f,normal,0).getAmount()==normalStock&&stock(f,iron,0).getAmount()==normalStock-1,"iron purchase cannot deplete normal stock");
  // Merchant policy is run once at the real sparse cache option; stale actors never open a shop.
  for(int caseId=0;caseId<5;caseId++){
   clear(f);p.setLocation(new WorldTile(3217,3258,0));World.updateEntityRegion(p);p.resetMasks();final int test=caseId;final int[] calls={0};NPC n=NPC.createNative950Diagnostic(519,new WorldTile(3218,3258,0));Native950World.getInstance().addAuthoredNpc(n,null,0);
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processNPCClick3(NPC target){calls[0]++;if(test==0)return false;if(test==1)player.setLocation(new WorldTile(3217,3259,0));if(test==2)World.removeNative950Npc(target);if(test==3)player.setIronMan(true);if(test==4)Native950Shops.interact(player,target,3);return true;}});
   try{view.synchronize(p,f.channel,15,true);f.drain();npcClick(f,n,3);check(calls[0]==1,"merchant controller invoked once "+test);check((Native950ShopUi.viewing(p)!=null)==(test==4),"veto/movement/removal/mode guards; nested open once "+test);
    if(test==4){ShopViewer owned=Native950ShopUi.viewing(p);f.give(995,10000);int stockAt=stock(f,owned,0).getAmount();World.removeNative950Npc(n);button(f,1265,20,2,0,owned.nativeStockItemId(p,0));check(f.amount(995)==10000&&stock(f,owned,0).getAmount()==stockAt,"removed merchant invalidates existing shop");}
   }finally{p.closeInterfaces();World.removeNative950Npc(n);}
  }
  // A slot-5 merchant (Aleck, Trade in the fifth slot) is gated by the new processNPCClick5 policy.
  clear(f);p.setLocation(new WorldTile(3217,3258,0));World.updateEntityRegion(p);p.resetMasks();final int[] fifth={0};NPC aleck=NPC.createNative950Diagnostic(5110,new WorldTile(3218,3258,0));Native950World.getInstance().addAuthoredNpc(aleck,null,0);
  p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processNPCClick5(NPC target){fifth[0]++;return false;}});
  try{view.synchronize(p,f.channel,15,true);f.drain();check(Native950Shops.option(5110)==5,"Aleck's Trade is the fifth menu slot");npcClick(f,aleck,5);check(fifth[0]==1&&Native950ShopUi.viewing(p)==null,"a controller's processNPCClick5 veto keeps a slot-5 store closed");}finally{p.closeInterfaces();World.removeNative950Npc(aleck);}
  clear(f);p.setLocation(new WorldTile(3217,3258,0));World.updateEntityRegion(p);f.give(995,5000);final ShopViewer[] changed={null};final int[] changedSlot={0};p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){changed[0].nativeSetStock(player,changedSlot[0],new ShopItem(1265,9,10));return true;}});changed[0]=open(f,1);changedSlot[0]=slot(f,changed[0],1349);ShopItem original=stock(f,changed[0],changedSlot[0]);button(f,1265,20,2,changedSlot[0],1349);check(f.amount(995)==5000&&f.amount(1349)==0&&changed[0].nativeStockItemId(p,changedSlot[0])==1265,"callback stock identity replacement retained without debit");changed[0].nativeSetStock(p,changedSlot[0],original);
  for(int mutate=0;mutate<2;mutate++){
   clear(f);f.give(995,5000);final int test=mutate;final ShopViewer[] same={null};final int[] sameSlot={0};p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){ShopItem item=same[0].nativeStock(player,sameSlot[0]);if(test==0)item.setAmount(item.getAmount()-1);else item.setPrice(item.getPrice()+1);return true;}});same[0]=open(f,1);sameSlot[0]=slot(f,same[0],1349);ShopItem reference=stock(f,same[0],sameSlot[0]);int count=reference.getAmount(),price=reference.getPrice();button(f,1265,20,2,sameSlot[0],1349);check(f.amount(1349)==0&&money(f)==5000&&stock(f,same[0],sameSlot[0])==reference,"same-reference stock mutation cancels purchase "+test);check(reference.getAmount()==count-(test==0?1:0)&&reference.getPrice()==price+(test==1?1:0),"legitimate stock mutation retained "+test);reference.setAmount(count);reference.setPrice(price);
  }
  // Two viewers of one store: each trades on its own shelf; a purchase by one during the other's callback changes nothing for the other.
  clear(f);f.give(995,5000);final Player[] other={null};final ShopViewer[] shared={null};final int[] sharedSlot={0};p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){check(Native950ShopTransactions.buy(other[0],shared[0],sharedSlot[0],1),"other buyer completes during callback");return true;}});shared[0]=open(f,1);sharedSlot[0]=slot(f,shared[0],1349);before=stock(f,shared[0],sharedSlot[0]).getAmount();final int sharedBefore=shared[0].nativeStock(sharedSlot[0]).getAmount();
  io.netty.channel.embedded.EmbeddedChannel secondChannel=new io.netty.channel.embedded.EmbeddedChannel();Player second=Player.createNative950("shop-second-buyer",new WorldTile(p),secondChannel);second.setActive(true);Native950World.installVarpSink(second);World.addNative950Player(second,2);Native950Containers secondItems=new Native950Containers(second,new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());Native950Skilling.attach(second,secondItems);other[0]=second;
  try{check(Native950Skilling.giveItem(second,995,5000),"second buyer has own funds");check(ShopsDataParser.openShop(second,1)&&Native950ShopUi.viewing(second)==shared[0],"both view the same store object");int theirs=shared[0].nativeStock(second,sharedSlot[0]).getAmount();check(theirs==shared[0].nativeBaseAmount(sharedSlot[0])&&shared[0].nativeStock(second,sharedSlot[0])!=stock(f,shared[0],sharedSlot[0]),"a new viewer starts a shelf of its own at base stock: "+theirs+" vs first viewer's "+before);
   button(f,1265,20,2,sharedSlot[0],1349);check(f.amount(1349)==1&&money(f)==3740&&stock(f,shared[0],sharedSlot[0]).getAmount()==before-1,"the first buyer's purchase completes on its own shelf despite the other's trade in the callback");
   check(second.getInventory().items.getNumberOf(1349)==1&&second.getInventory().items.getNumberOf(995)==3740&&shared[0].nativeStock(second,sharedSlot[0]).getAmount()==theirs-1,"the second buyer has exactly one product/debit on its own shelf");
   check(shared[0].nativeStock(sharedSlot[0]).getAmount()==sharedBefore,"the shared 910 stock is untouched by both");}
  finally{second.closeInterfaces();Native950Skilling.detach(second);World.removeNative950Player(second);secondChannel.finishAndReleaseAll();}
  // A viewer that disappears without its close event (logout with interfaces locked, or a close event
  // another feature replaced) must not pin its shelf - or its Player - for ever: the next restock
  // cycle forgets the stale viewer and drops the untouched shelf, so the shelf bounds still hold.
  clear(f);Native950ShopStock.reset();
  io.netty.channel.embedded.EmbeddedChannel lostChannel=new io.netty.channel.embedded.EmbeddedChannel();Player lost=Player.createNative950("shop-lost-viewer",new WorldTile(p),lostChannel);lost.setActive(true);Native950World.installVarpSink(lost);World.addNative950Player(lost,2);
  Native950Skilling.attach(lost,new Native950Containers(lost,new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops()));
  try{check(ShopsDataParser.openShop(lost,1),"the lost viewer opens a store");ShopViewer abandoned=Native950ShopUi.viewing(lost);
   check(abandoned!=null&&Native950ShopStock.has(lost,abandoned),"the lost viewer has a shelf of its own");
   lost.setFinished(true);restockMinute();
   check(!Native950ShopStock.has(lost,abandoned),"a finished viewer's untouched shelf is forgotten by the next cycle");
   check(Native950ShopStock.shelves()==0,"no shelf is left pinned by a viewer that never closed the screen");}
  finally{Native950Skilling.detach(lost);World.removeNative950Player(lost);lostChannel.finishAndReleaseAll();}
  clear(f);p.setMoneyPouchValue(5000);final int[] pouchCalls={0};p.getControlerManager().startControler(new Controller(){public void start(){}public boolean processMoneyPouch(){pouchCalls[0]++;return false;}});shop=open(f,1);button(f,1265,20,2,slot(f,shop,1349),1349);check(pouchCalls[0]==1&&money(f)==5000&&f.amount(1349)==0,"pouch debit veto preserves everything");
  clear(f);f.give(1349,1);p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});shop=open(f,1);before=stock(f,shop,slot(f,shop,1349)).getAmount();button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(1349),1349);check(f.amount(1349)==1&&money(f)==0&&stock(f,shop,slot(f,shop,1349)).getAmount()==before,"sale item debit veto creates no stock or coins");
  clear(f);f.give(995,5000);shop=open(f,1);p.setIronMan(true);button(f,1265,20,2,slot(f,shop,1349),1349);check(money(f)==5000&&f.amount(1349)==0,"account mode change invalidates open stock");
  clear(f);f.give(995,10000);shop=open(f,184);before=stock(f,shop,0).getAmount();button(f,1265,20,2,0,shop.nativeStockItemId(p,0));check(money(f)==10000&&stock(f,shop,0).getAmount()==before,"unsupported currency refuses rather than using coin exchange");
  clear(f);f.give(995,10000000);shop=open(f,50);int master=shop.nativeStockItemId(p,0);Map<Integer,Integer> req=Native950EquipmentTypes.requirements(Native950CacheItems.definition(master));check(req!=null&&req.containsValue(120),"current master cape has cache120 requirement");button(f,1265,20,2,0,master);check(f.amount(master)==0&&money(f)==10000000,"master cape refuses below actual XP requirement");for(Map.Entry<Integer,Integer> e:req.entrySet())f.level(e.getKey(),e.getValue());button(f,1265,20,2,0,master);check(f.amount(master)==1&&money(f)==10000000-Native950ShopPrices.buy(master),"master cape purchase accepts virtual120 XP");
  p.closeInterfaces();Native950Containers containers=Native950Skilling.containers(p);Native950Save snapshot=Native950PlayerBinder.capture(p,containers.saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane()),1234);byte[] encoded=Native950SaveStore.encode(snapshot);Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,encoded,snapshot.username());check(Arrays.equals(snapshot.inventoryIds(),loaded.inventoryIds())&&Arrays.equals(snapshot.inventoryAmounts(),loaded.inventoryAmounts()),"purchase inventory survives real save codec");long savedMoney=money(f);clear(f);containers.restore(loaded);Native950PlayerBinder.restore(p,loaded);check(f.amount(master)==1&&money(f)==savedMoney,"binder restores saved shop item and coin total");
  shelvesPersist(f);stockGridLimits(f);tokkulHeaderShowsModifiedStacks(f);
  p.closeInterfaces();p.setIronMan(false);f.drain();
 }
 /**
  * Feature tag 21: a personalised shelf survives a logout, and the restock the player missed is
  * applied on the way back in (wiki "General stores": the clock runs whether or not they are there).
  */
 static void shelvesPersist(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
  Player p=f.player;clear(f);f.give(995,1000000);
  ShopViewer shop=open(f,2001); // Al Kharid General Store: a general store, so it has free slots too
  int row=-1;for(int i=0;i<shop.getMainStock().length&&row<0;i++)if(stock(f,shop,i).getAmount()>=5)row=i;
  check(row>=0,"the general store has a row to buy from");
  int item=shop.nativeStockItemId(p,row),base=stock(f,shop,row).getAmount();
  button(f,1265,20,2,row,item);button(f,1265,20,2,row,item);
  check(stock(f,shop,row).getAmount()==base-2,"two purchases moved the shelf");
  f.give(1349,1);button(f,1265,32,1,-1,-1);button(f,1265,20,2,f.slot(1349),1349);
  int soldSlot=shop.nativeSaleSlot(p,1349);check(soldSlot>=shop.getMainStock().length&&stock(f,shop,soldSlot)!=null,"the hatchet went into a free general slot");
  byte[] block=Native950ShopShelves.capture(p);check(block!=null&&block.length<=Native950ShopShelves.MAX_BYTES,"the shelf block is present and bounded");
  Native950ShopShelves.validateSaved(block);
  // Logout and back: the shelf is gone from memory and comes back from the block.
  p.closeInterfaces();Native950ShopStock.forget(p);
  check(stock(f,shop,row).getAmount()==base,"a forgotten shelf starts at base stock again");
  Native950ShopShelves.restore(p,block);
  check(stock(f,shop,row).getAmount()==base-2&&stock(f,shop,soldSlot)!=null&&stock(f,shop,soldSlot).getId()==1349,
   "the saved shelf came back with the purchase and the sold-in row");
  // The same block, written an hour earlier: one restock step a minute is applied on the way in.
  byte[] older=block.clone();long then=com.rs.utils.Utils.currentTimeMillis()-60L*Native950ShopShelves.MINUTE_MILLIS;
  for(int i=0;i<8;i++)older[1+i]=(byte)(then>>>(56-8*i));
  Native950ShopStock.forget(p);Native950ShopShelves.restore(p,older);
  check(stock(f,shop,row).getAmount()==base,"an hour away restocked the shelf to base");
  check(stock(f,shop,soldSlot)==null||stock(f,shop,soldSlot).getAmount()<1,"an hour away decayed the sold-in row");
  // A block older than the catch-up window restores nothing: every row has converged.
  byte[] ancient=block.clone();long old=com.rs.utils.Utils.currentTimeMillis()-(Native950ShopShelves.MAX_CATCHUP_MINUTES+10L)*Native950ShopShelves.MINUTE_MILLIS;
  for(int i=0;i<8;i++)ancient[1+i]=(byte)(old>>>(56-8*i));
  Native950ShopStock.forget(p);Native950ShopShelves.restore(p,ancient);
  check(!Native950ShopStock.has(p,shop)&&stock(f,shop,row).getAmount()==base,"a month away leaves every shelf at base and saves nothing");
  // A malformed block is refused whole and changes nothing.
  byte[] corrupt=block.clone();corrupt[0]=(byte)(Native950ShopShelves.VERSION+1);
  boolean refused=false;try{Native950ShopShelves.validateSaved(corrupt);}catch(java.io.IOException expected){refused=true;}
  check(refused,"a block with an unknown version is refused");
  Native950ShopStock.forget(p);Native950ShopShelves.restore(p,corrupt);
  check(stock(f,shop,row).getAmount()==base,"a refused block leaves the shelf at base rather than half applied");
  // The envelope carries it: capture -> feature state -> restore.
  Native950ShopStock.forget(p);Native950ShopShelves.restore(p,block);
  Native950FeatureState state=Native950FeatureState.capture(p);
  check(state.get(Native950ShopShelves.TAG)!=null,"the character's feature state carries tag "+Native950ShopShelves.TAG);
  Native950ShopStock.forget(p);state.restore(p);
  check(stock(f,shop,row).getAmount()==base-2,"the feature-state round trip restored the shelf");
  clear(f);Native950ShopStock.forget(p);
  System.out.println("PASS: personalised shelves survive a logout under feature tag "+Native950ShopShelves.TAG+", catch up the restock they missed, and refuse a malformed block whole");
 }
 /** The 40-row stock grid is declared, checked against the cache, and announced to the player once. */
 static void stockGridLimits(Native950ProductionThirdPassAcceptance.Fixture f){
  Player p=f.player;clear(f);
  check(Native950ShopStockLimits.capacity()==40,"container 139's own length is the grid capacity");
  Native950ShopStockLimits.Limit warriors=Native950ShopStockLimits.limit(2177);
  check(warriors!=null&&warriors.shown==40&&warriors.wikiRows==120&&warriors.hidden()==80,"the Warriors' Guild Armoury declares its 80 hidden rows");
  Native950ShopStockLimits.Limit ali=Native950ShopStockLimits.limit(2003);
  check(ali!=null&&ali.shown==39,"a general store keeps one grid slot free for what a player sells it");
  int truncated=0;for(Native950ShopStockLimits.Limit limit:Native950ShopStockLimits.limits().values())if(limit.hidden()>0)truncated++;
  check(Native950ShopStockLimits.limits().size()==7&&truncated==5,"seven stores fill the grid, five of them have more on the wiki");
  // Round 3: the manifest carries every hidden row's 950 id, so the truncation is named in game.
  check(warriors.hiddenIds.length==80&&ali.hiddenIds.length==8,"every hidden row is declared by id, not just counted");
  int hiddenIds=0;for(Native950ShopStockLimits.Limit limit:Native950ShopStockLimits.limits().values())hiddenIds+=limit.hiddenIds.length;
  // Round 6: Lowe's Archery Emporium moved its 5 free samples to the Free! section, so 5 hidden rows came back: 127 -> 122.
  check(hiddenIds==122,"the five truncated stores declare all 122 hidden rows by id: "+hiddenIds);
  for(Native950ShopStockLimits.Limit limit:Native950ShopStockLimits.limits().values())
   for(int id:limit.hiddenIds)check(Native950CacheItems.definition(id).getName()!=null&&!Native950CacheItems.definition(id).getName().isEmpty(),"hidden row "+id+" of store "+limit.shopId+" is a real 950 item");
  check(Native950ShopStockLimits.names(ali).equals("Menap headgear, Menaphite top, Menaphite robe and 5 more"),"the message names the first hidden rows and counts the rest: "+Native950ShopStockLimits.names(ali));
  ShopViewer shop=open(f,2177);check(shop.getStoreSize()==40,"the truncated store ships exactly the grid's rows");
  check(Native950ShopStockLimits.toldAbout(p,2177),"a truncated store tells the player its list is longer than the window");
  check(!Native950ShopStockLimits.announce(p,shop),"and not again in the same session");
  ShopViewer plain=open(f,2001);check(plain!=null&&Native950ShopStockLimits.limit(2001)==null&&!Native950ShopStockLimits.announce(p,plain),"a store that fits says nothing");
  // Store names are not unique: 8 and 108 are also "Lowe's Archery Emporium" and show all 23 of
  // their rows. The declared store is selected by its key, not by the name it happens to share.
  ShopViewer twin=open(f,8);
  check(twin!=null&&twin.getName().equals(ShopsDataParser.viewerFor(2099).getName()),"store 8 shares declared store 2099's name");
  check(Native950ShopStockLimits.declaredFor(twin)==null,"a store that only shares a declared store's name is not the declared store");
  check(Native950ShopStockLimits.declaredFor(ShopsDataParser.viewerFor(2099))==Native950ShopStockLimits.limit(2099),"the declared store still resolves by its own key");
  clear(f);
  System.out.println("PASS: the stock grid's 40 rows come from container 139, every store that fills it is declared, and the five truncated stores name their hidden rows");
 }
 /** The header prints what the player is carrying, including a stack the purchase path will refuse. */
 static void tokkulHeaderShowsModifiedStacks(Native950ProductionThirdPassAcceptance.Fixture f){
  Player p=f.player;clear(f);Native950ShopCurrencies.Family tokkul=Native950ShopCurrencies.of(com.rs.utils.data.parsers.misc.pojos.ShopCurrency.TOKKUL);
  f.give(tokkul.itemId,900);check(Native950ShopCurrencies.held(p,tokkul)==900&&Native950ShopCurrencies.displayed(p,tokkul)==900,"an ordinary stack counts the same either way");
  p.getInventory().getItem(f.slot(tokkul.itemId)).setCharges(42);
  check(Native950ShopCurrencies.held(p,tokkul)==-1,"the purchase path still refuses a modified currency stack");
  check(Native950ShopCurrencies.displayed(p,tokkul)==900,"the header shows the 900 the player is carrying, not 0");
  f.drain();check(ShopsDataParser.openShop(p,2170),"the Tokkul store opens");Map<Integer,Integer> varps=drainVarps(f);
  check(Integer.valueOf(900).equals(varps.get(Native950ShopCurrencies.TOKKUL_BALANCE_VARP)),
   "the published balance varp carries the 900 the player is holding: "+varps.get(Native950ShopCurrencies.TOKKUL_BALANCE_VARP));
  clear(f);
  System.out.println("PASS: a typed Tokkul stack prints its real amount in the shop header and is still refused at the till");
 }
}
