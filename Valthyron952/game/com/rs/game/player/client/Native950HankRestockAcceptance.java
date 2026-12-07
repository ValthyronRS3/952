package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.Utils;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import com.rs.utils.data.parsers.misc.pojos.ShopItem;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real encrypted Hank purchases and complete in-memory saves; stock depletion and time are fixtures. */
public final class Native950HankRestockAcceptance {
 static int checks;
 static final long HOUR=3600000L,DAY=24*HOUR;
 static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
 static void advance(long millis){Utils.advanceClockForTests(millis);}
 static void until(long time){long now=Utils.currentTimeMillis();if(time>now)advance(time-now);}
 static int slot(Native950QuestTestFixture f,ShopViewer s,int id){return Native950AchievementShopsAcceptance.slot(f,s,id);}
 static int amount(Native950QuestTestFixture f,ShopViewer s,int at){return s.nativeStock(f.player,at).getAmount();}
 static void stock(Native950QuestTestFixture f,ShopViewer s,int at,int count){ShopItem old=s.nativeStock(f.player,at);s.nativeSetStock(f.player,at,new ShopItem(old.getId(),count,old.getPrice(),old.isNoBuyback()));}
 static Native950ShopStock.Shelf shelf(Native950QuestTestFixture f,ShopViewer s){return Native950ShopStock.shelf(f.player,s);}
 static Native950QuestTestFixture fixture(String name)throws Exception{return Native950AchievementProductionChainsAcceptance.fixture(name,3196,3254);}
 static void purchaseAndRelog(boolean iron)throws Exception{
  Native950ShopStock.reset();Native950QuestTestFixture f=fixture("pacedhank");NPC n=Native950AchievementShopsAcceptance.npc(8864,3195,3254);
  try{
   if(iron)f.player.setIronMan(true);f.give(995,500000);
   ShopViewer s=Native950AchievementShopsAcceptance.open(f,n);int packs=slot(f,s,43412),feathers=slot(f,s,314);
   check(ShopsDataParser.keyOf(s)==(iron?3199:2199),"Authentic Hank store or iron clone");
   check(Native950ShopRestock.pacedMinutes(s,43412)==720,"Pinned pack cadence follows clone");
   Native950AchievementShopsAcceptance.buy(f,s,43412,3);
   long firstAnchor=shelf(f,s).pacedAt.get(packs);Native950AchievementShopsAcceptance.buy(f,s,43412,3);
   check(shelf(f,s).pacedAt.get(packs)==firstAnchor,"Additional purchase preserves existing restock interval");
   check(amount(f,s,packs)==10,"Encrypted ten-pack purchase creates deficit");
   long anchor=shelf(f,s).pacedAt.get(packs);check(anchor<=Utils.currentTimeMillis(),"Purchase establishes clock anchor");
   Native950ShopStock.cycle();check(amount(f,s,packs)==10,"Minute cycle cannot refill twelve-hour packs");
   until(anchor+11*HOUR);f=f.relog("pacedhalf");if(iron)f.player.setIronMan(true);
   check(amount(f,s,packs)==10&&shelf(f,s).pacedAt.get(packs)==anchor,"Full codec relog preserves eleven-hour remainder");
   f=f.relog("pacedagain");if(iron)f.player.setIronMan(true);check(amount(f,s,packs)==10&&shelf(f,s).pacedAt.get(packs)==anchor,"Repeated relog cannot reset or accelerate timer");
   until(anchor+12*HOUR);Native950ShopStock.cycle();check(amount(f,s,packs)==11,"First real twelve-hour interval adds exactly one pack");
   Native950ShopStock.cycle();check(amount(f,s,packs)==11,"Repeated same-time cycle cannot duplicate pack");
   s=Native950AchievementShopsAcceptance.open(f,n);until(anchor+25*HOUR);byte[] raw=Native950ShopShelves.capture(f.player);
   check(amount(f,s,packs)==12&&shelf(f,s).pacedAt.get(packs)==anchor+24*HOUR,"Save settles complete intervals while preserving one-hour remainder");
   check(shelf(f,s).refreshPending,"Capture marks open shelf for next-cycle refresh");
   f.frames.clear();Native950ShopStock.cycle();f.drain();check(!shelf(f,s).refreshPending&&f.frames.stream().anyMatch(frame->frame.kind==com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.UPDATE_INV_FULL),"Next online cycle publishes captured stock to live viewer");
   Native950ShopShelves.restore(f.player,raw);Native950ShopStock.cycle();
   check(amount(f,s,packs)==12&&shelf(f,s).pacedAt.get(packs)==anchor+24*HOUR,"Restore plus online cycle cannot double settle");
   Native950ShopShelves.restore(f.player,raw);check(amount(f,s,packs)==12,"Repeated same checkpoint restoration is deterministic");
   Native950ShopStock.Shelf h=shelf(f,s);long before=h.pacedAt.get(packs);
   check(!Native950ShopStock.advancePaced(h,packs,before-1)&&h.pacedAt.get(packs)==before&&amount(f,s,packs)==12,"Clock rollback does not rewind pack receipt");
   stock(f,s,packs,20);check(!h.pacedAt.containsKey(packs),"Full stock clears unused restock time");
   advance(3*DAY);Native950ShopStock.cycle();s=Native950AchievementShopsAcceptance.open(f,n);Native950AchievementShopsAcceptance.buy(f,s,43412,2);
   check(amount(f,s,packs)==19&&shelf(f,s).pacedAt.get(packs)>before,"New purchase starts new interval after idle full stock");
   Native950ShopStock.cycle();check(amount(f,s,packs)==19,"Idle time at full stock cannot fund immediate refill");
   ShopViewer other=ShopsDataParser.viewerFor(iron?2199:3199);check(other.nativeStock(f.player,packs).getAmount()==20,"Standard and iron shelves do not share deficit");
   stock(f,s,feathers,0);Native950ShopStock.Shelf live=shelf(f,s);long day=live.dailyDay;
   check(Native950ShopStock.advanceDaily(live,day+1)&&amount(f,s,feathers)==500,"One crossed day adds inferred five hundred feathers");
   check(!Native950ShopStock.advanceDaily(live,day+1)&&amount(f,s,feathers)==500,"One boundary grants only once");
   check(!Native950ShopStock.advanceDaily(live,day)&&amount(f,s,feathers)==500,"Backwards day cannot issue grant");
   Native950ShopStock.advanceDaily(live,day+7);check(amount(f,s,feathers)==3500,"Seven daily increments reach cache cap");
   Native950ShopStock.advanceDaily(live,day+99);check(amount(f,s,feathers)==3500,"Long absence cannot exceed feather cap");
  }finally{World.removeNative950Npc(n);f.close();Native950ShopStock.reset();}
 }
 static byte[] block(int version,long saved,int packSlot,int packAmount,int featherSlot,int featherAmount,int[] paced,long[] anchors)throws Exception{
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
  out.writeByte(version);out.writeLong(saved);out.writeByte(1);out.writeShort(2199);out.writeByte(2);
  int a=Math.min(packSlot,featherSlot),b=Math.max(packSlot,featherSlot);out.writeByte(a);out.writeInt(a==packSlot?packAmount:featherAmount);out.writeByte(b);out.writeInt(b==packSlot?packAmount:featherAmount);out.writeByte(0);
  if(version>=3){out.writeByte(paced.length);for(int i=0;i<paced.length;i++){out.writeByte(paced[i]);out.writeLong(anchors[i]);}}
  out.flush();return bytes.toByteArray();
 }
 static void offlineAndBoundaries()throws Exception{
  Native950ShopStock.reset();Native950QuestTestFixture f=fixture("offlinehank");
  try{
   ShopViewer s=ShopsDataParser.viewerFor(2199);int packs=slot(f,s,43412),feathers=slot(f,s,314);long now=Utils.currentTimeMillis();
   for(int version:new int[]{1,2,3}){
    byte[] raw=block(version,now-8*DAY,packs,0,feathers,0,new int[]{packs},new long[]{now-8*DAY});Native950ShopShelves.restore(f.player,raw);
    check(amount(f,s,packs)==16,"Eight-day absence yields sixteen packs, legacy/current version "+version);
    check(amount(f,s,feathers)==3500,"Offline weekly feathers reach cap version "+version);
    long anchor=shelf(f,s).pacedAt.get(packs);byte[] upgraded=Native950ShopShelves.capture(f.player);
    check(Native950ShopShelves.decode(upgraded).version==3,"Legacy checkpoint upgrades to v3 "+version);
    Native950ShopShelves.restore(f.player,upgraded);check(amount(f,s,packs)==16&&shelf(f,s).pacedAt.get(packs)==anchor,"Legacy anchor survives next save "+version);
   }
   Native950ShopShelves.restore(f.player,block(3,now-10*DAY,packs,0,feathers,0,new int[]{packs},new long[]{now-10*DAY}));
   check(amount(f,s,packs)==20&&!shelf(f,s).pacedAt.containsKey(packs),"Ten-day absence fills packs and discards anchor");
   long boundary=(Math.floorDiv(Utils.currentTimeMillis(),DAY)+1)*DAY;until(boundary-5000);
   stock(f,s,feathers,0);stock(f,s,packs,0);byte[] prior=Native950ShopShelves.capture(f.player);
   until(boundary+100);Native950ShopShelves.restore(f.player,prior);check(amount(f,s,feathers)==500,"Offline midnight grants exactly one daily increment");
   Native950ShopStock.cycle();check(amount(f,s,feathers)==500,"First online cycle after restore does not repeat midnight");
   byte[] settled=Native950ShopShelves.capture(f.player);Native950ShopShelves.restore(f.player,settled);Native950ShopStock.cycle();check(amount(f,s,feathers)==500,"Repeated capture and restore keeps daily receipt");
   stock(f,s,feathers,0);boundary+=DAY;until(boundary+100);byte[] midnight=Native950ShopShelves.capture(f.player);
   check(amount(f,s,feathers)==500,"Save before first daily cycle settles accrued feathers");
   Native950ShopShelves.restore(f.player,midnight);Native950ShopStock.cycle();check(amount(f,s,feathers)==500,"Captured midnight cannot lose or duplicate daily addition");
   f=f.relog("midnightsave");check(amount(f,s,feathers)==500,"Whole character codec keeps midnight receipt");
   long future=Utils.currentTimeMillis()+DAY;Native950ShopShelves.restore(f.player,block(3,future,packs,0,feathers,0,new int[]{packs},new long[]{future}));
   byte[] rolledBack=Native950ShopShelves.capture(f.player);Native950ShopShelves.validateSaved(rolledBack);
   check(Native950ShopShelves.decode(rolledBack).savedAt>=future,"Capture behind restored anchor keeps valid conservative timestamp");
   Native950ShopShelves.restore(f.player,rolledBack);Native950ShopStock.cycle();
   check(amount(f,s,packs)==0&&amount(f,s,feathers)==0&&shelf(f,s).pacedAt.get(packs)==future,"Rollback capture and restore cannot accelerate paced or daily stock");
   until(future+12*HOUR);Native950ShopStock.cycle();check(amount(f,s,packs)==1,"Restored future anchor resumes only after its own complete interval");
  }finally{f.close();Native950ShopStock.reset();}
 }
 static void rejected(byte[] b,String why)throws Exception{try{Native950ShopShelves.validateSaved(b);throw new AssertionError("Accepted "+why);}catch(IOException expected){check(true,why);}}
 static void codec()throws Exception{
  long now=Utils.currentTimeMillis();byte[] valid=block(3,now,15,1,5,0,new int[]{15},new long[]{now-1});
  Native950ShopShelves.validateSaved(valid);check(true,"Current paced codec accepted");
  for(int version:new int[]{1,2}){Native950ShopShelves.validateSaved(block(version,now,15,1,5,0,new int[0],new long[0]));check(true,"Legacy codec accepted "+version);}
  for(int end=0;end<valid.length;end++)rejected(Arrays.copyOf(valid,end),"Truncated v3 byte "+end);
  rejected(Arrays.copyOf(valid,valid.length+1),"Trailing codec byte rejected");
  byte[] bad=valid.clone();bad[0]=4;rejected(bad,"Unknown codec version rejected");
  rejected(block(3,now,15,1,5,0,new int[]{15},new long[]{-1}),"Negative anchor rejected");
  rejected(block(3,now,15,1,5,0,new int[]{15},new long[]{now+1}),"Future anchor beyond checkpoint rejected");
  rejected(block(3,now,15,1,5,0,new int[]{9},new long[]{now}),"Anchor without saved stock row rejected");
  rejected(block(3,now,15,1,5,0,new int[]{15,15},new long[]{now,now}),"Duplicate anchor row rejected");
  rejected(block(3,now,15,1,5,0,new int[]{15,5},new long[]{now,now}),"Descending anchor rows rejected");
  rejected(block(3,now,15,1,5,0,new int[]{5,15,16},new long[]{now,now,now}),"Excess anchor count rejected");
 }
 public static void main(String[] args){try{
  System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950ShopRestock.clock(Utils::currentTimeMillis);
  Native950World.getInstance().execute(()->{ShopsDataParser.init();purchaseAndRelog(false);purchaseAndRelog(true);offlineAndBoundaries();codec();return null;}).get(600,TimeUnit.SECONDS);
  System.out.println("PASS Native950HankRestockAcceptance "+checks+" checks");System.exit(0);
 }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
