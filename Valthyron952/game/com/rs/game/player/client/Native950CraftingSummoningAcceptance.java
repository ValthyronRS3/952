package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Full paired-cache production audit with original engine scheduling and native output framing. */
public final class Native950CraftingSummoningAcceptance {
 private static int ticks,frames,stats;
 public static void main(String[] a)throws Exception{
  require(a.length==1,"Usage: Native950CraftingSummoningAcceptance <950-cache>");require(NativeCacheVerification.isEnforced(),"Verification disabled");
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{Native950Crafting.verifyCacheBindings();Native950Summoning.verifyCacheBindings();try(Fixture f=new Fixture()){check(f);}return null;}).get(120,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS: "+Native950Crafting.recipes().size()+" Crafting and "+Native950Summoning.recipes().size()+" Summoning recipes; "+ticks+" original engine ticks, "+frames+" decoded native frames, "+stats+" stat updates. No account save, listener, or authentication.");
  System.out.println("LIMIT: live client menu and animation pixels require manual verification; familiar summon/control is not part of this port.");
 }
 private static Native950Production.Recipe find(List<Native950Production.Recipe> rows,int output){for(Native950Production.Recipe r:rows)if(r.produced()[0].getId()==output)return r;throw new AssertionError("Missing product "+output);}
 private static int input(Native950Production.Recipe r,int id){for(Item i:r.consumed())if(i.getId()==id)return i.getAmount();return 0;}
 private static boolean inventoryFamily(String family){for(String known:Native950Crafting.INVENTORY_FAMILIES)if(known.equals(family+":"))return true;return false;}
 /** Fourth-pass mechanics: thread cadence, the semi-precious crush roll, tanner prices and gates. */
 private static void checkFourthPass(Fixture f,WorldObject pottery,WorldObject oven,NPC ellis,NPC sbott){
  Native950Production.Recipe boots=find(Native950Crafting.recipes(),1061),hardGloves=find(Native950Crafting.recipes(),25875);
  require(boots.tools().length==1&&boots.tools()[0]==1733,"Plain leather still demands thread");
  require(hardGloves.tools().length==2&&Native950CraftingFourthPass.usesThread(hardGloves),"Hard leather lost its thread tool");
  require(Native950CraftingFourthPass.threadUses(boots)==5&&Native950CraftingFourthPass.threadUses(hardGloves)==4,"Thread spool cadence");
  f.clear();f.give(1733,1);f.give(1734,1);f.give(1741,6);
  require(Native950Crafting.startInventory(f.p,boots,5),"Five leather boots");f.run(40);
  require(f.amount(1061)==5&&f.amount(1734)==1,"Plain leather consumed a thread reel");
  f.clear();f.give(1733,1);f.give(1734,1);f.give(1743,6);
  require(Native950Crafting.startInventory(f.p,hardGloves,4),"Four hard leather gloves");f.run(40);
  require(f.amount(25875)==4&&f.amount(1734)==0,"Hard leather spool did not run out after four uses");
  f.clear();
  // Crush roll: below 50 the interpolation decides, at 50 and above it is overridden to succeed.
  require(Native950CraftingFourthPass.interpolate(128,250,1)==128&&Native950CraftingFourthPass.interpolate(128,250,99)==250,"Skilling success interpolation");
  require(!Native950CraftingFourthPass.cutSucceeds(1625,1,2550000)&&Native950CraftingFourthPass.cutSucceeds(1625,1,0),"Opal crush roll");
  require(Native950CraftingFourthPass.cutSucceeds(1625,50,2550000),"Level50 did not force a successful cut");
  require(Native950CraftingFourthPass.cutSucceeds(1601,1,2550000),"Diamond must never crush");
  f.level(Skills.CRAFTING,1);f.give(1755,1);f.give(1625,20);
  require(Native950Crafting.startInventory(f.p,find(Native950Crafting.recipes(),1609),20),"Level1 opal cutting");f.run(80);
  require(f.amount(1625)==0&&f.amount(1609)+f.amount(Native950CraftingFourthPass.CRUSHED_GEM)==20,"Opal cutting lost gems");
  require(f.amount(Native950CraftingFourthPass.CRUSHED_GEM)>0,"No opal crushed in 20 cuts at level1");
  f.level(Skills.CRAFTING,99);
  // Secondary Runecrafting gate carried by param2641/2646 on the magic armour books, wands and orbs.
  Native950Production.Recipe book=find(Native950Crafting.recipes(),25662);
  require(book.requirementSkill()==Skills.RUNECRAFTING&&book.requirementLevel()==10,"Imphide book Runecrafting gate");
  f.clear();f.level(Skills.RUNECRAFTING,1);f.materials(book,1);
  require(!Native950Crafting.startInventory(f.p,book,1),"Runecrafting1 sewed an imphide book");
  f.level(Skills.RUNECRAFTING,99);require(Native950Crafting.startInventory(f.p,book,1),"Runecrafting99 refused an imphide book");f.run(8);
  // The spool-exhausting completion adds thread to the row, and must keep the gate while it does.
  f.clear();f.level(Skills.RUNECRAFTING,1);f.materials(book,1);Native950CraftingAction.setThreadLeft(f.p,1);
  require(!Native950Crafting.startInventory(f.p,book,1),"Last use of a thread spool bypassed the Runecrafting gate");
  f.clear();f.level(Skills.RUNECRAFTING,99);
  // Tanning: coins are an ordinary input, the dearer tanner's own records cost more, and XP stays 0.
  Native950Production.Recipe plain=find(Native950CraftingFourthPass.tanning(2824),1741),dear=find(Native950CraftingFourthPass.tanning(1041),1741);
  require(input(plain,995)==0&&input(dear,995)==2,"Tanner price rows");
  require(Native950CraftingFourthPass.tanning(32553).size()==12&&input(find(Native950CraftingFourthPass.tanning(32553),1741),995)==0,"Free tanner rows");
  f.clear();f.level(Skills.CRAFTING,99);f.give(1753,2);f.beside(sbott);
  Native950Production.Recipe green=find(Native950CraftingFourthPass.tanning(1041),1745);
  require(!Native950CraftingFourthPass.startTanning(f.p,sbott,green,1),"Tanned green hide without coins");
  f.give(995,45);double xp=f.xp(Skills.CRAFTING);
  require(Native950CraftingFourthPass.startTanning(f.p,sbott,green,1),"Sbott green dragon leather");f.run(8);
  require(f.amount(1745)==1&&f.amount(1753)==1&&f.amount(995)==0&&f.xp(Skills.CRAFTING)==xp,"Tanning exchange or XP");
  require(!Native950CraftingFourthPass.startTanning(f.p,ellis,green,1),"Sbott's dearer record accepted at another tanner");
  // The urn chain runs end to end on the wheel and the oven, then the rune step in the backpack.
  f.clear();f.give(1761,2);f.beside(pottery);
  require(Native950Crafting.startStation(f.p,pottery,find(Native950Crafting.recipes(),20319),1),"Urn forming");f.run(8);
  require(f.amount(20319)==1&&f.amount(1761)==0,"Cracked fishing urn (unfired)");
  f.beside(oven);require(Native950Crafting.startStation(f.p,oven,find(Native950Crafting.recipes(),20320),1),"Urn firing");f.run(10);
  require(f.amount(20320)==1&&f.amount(20319)==0,"Cracked fishing urn (no rune)");
  f.give(555,1);double fishing=f.xp(Skills.FISHING),crafting=f.xp(Skills.CRAFTING);
  Native950Production.Recipe rune=find(Native950Crafting.recipes(),20322);
  require(Native950Crafting.inventoryRecipes(20320,"Add water rune").contains(rune),"Urn rune backpack option not routed");
  require(Native950Crafting.startInventory(f.p,rune,1),"Urn rune step");f.run(6);
  require(f.amount(20322)==1&&f.amount(555)==0,"Cracked fishing urn (empty)");
  require(f.xp(Skills.FISHING)>fishing&&f.xp(Skills.CRAFTING)==crafting,"Urn rune experience went to the wrong skill");
  System.out.println("PASS: thread spools of five and four, opal crush roll and its level-50 override, Runecrafting-gated books, tanner prices with 0 XP, urn form/fire/rune chain");
 }
 private static void check(Fixture f){
  List<Native950Production.Recipe> crafting=Native950Crafting.recipes(),summoning=Native950Summoning.recipes();
  require(crafting.size()==Native950Crafting.EXPECTED_RECIPES,"Crafting count changed: "+crafting.size()); /* SKILLS15 crafting: 726 + 9 wiki rows */require(summoning.size()==Native950Summoning.EXPECTED_RECIPES,"Summoning count changed: "+summoning.size());
  Native950Production.Recipe imphide=find(crafting,25845),wolf=find(summoning,12047),spider=find(summoning,12428);
  require(imphide.level==12&&input(imphide,25545)==2&&imphide.xp==20,"Stale910 imphide record");
  require(input(find(summoning,12025),12155)==1&&input(find(summoning,12093),12155)==1,"Legacy missing empty-pouch bug returned");
  require(find(summoning,12063)!=null&&find(summoning,12780)!=null&&find(summoning,12810)!=null,"Wrong or noted legacy pouch ids");
  int variants=0;for(Native950Production.Recipe r:summoning)if(r.produced()[0].getId()==12824)variants++;require(variants==3,"Titan scroll alternate pouch conversion records missing");
  require(spider.level==10&&spider.xp==0.2&&spider.produced()[0].getAmount()==10,"Stale spider scroll level/XP");
  require(input(find(crafting,10980),1775)==1,"Light orb bypassed empty-glass stage");
  System.out.println("PASS: current950 prerequisites/ingredients override stale910 enum rows; true unstrung symbols and empty light orbs");
  WorldObject furnace=f.station(11010),wheel=f.station(2644),pottery=f.station(2642),oven=f.station(2643),obelisk=f.station(67036);
  WorldObject potters=f.station(3200),useOven=f.station(94063),loom=f.station(787),sand=f.station(1344);
  require(Native950Crafting.accepts(wheel,2)&&!Native950Crafting.accepts(wheel,1),"Spin option not matched to cache");
  require(Native950Crafting.accepts(pottery,1)&&Native950Crafting.accepts(oven,1)&&Native950Crafting.accepts(furnace,1),"Station option bindings");
  // Fourth pass: "Potter's wheel", ovens whose option is "Use", looms and sand pits are retail stations.
  require(Native950Crafting.accepts(potters,1)&&Native950Crafting.accepts(useOven,1),"Potter's wheel / Use oven not admitted");
  require(Native950Crafting.accepts(loom,2)&&!Native950Crafting.accepts(loom,1),"Loom Weave option not matched to cache");
  require(Native950Crafting.accepts(sand,1),"Sand pit Get-sand-from option not matched to cache");
  require(!Native950Crafting.isStation(new WorldObject(14335,10,0,3217,3258,0)),"Clan Citadel loom admitted as a station");
  require(Native950Summoning.accepts(obelisk,1)&&Native950Summoning.isRenewOption(obelisk,2),"Obelisk Renew-points is not routed separately from infusion");
  NPC ellis=f.npc(2824),sbott=f.npc(1041),reuben=f.npc(32553);
  require(Native950CraftingFourthPass.isTanner(ellis,1)&&!Native950CraftingFourthPass.isTanner(ellis,2),"Tan hide option not matched to cache");
  f.level(Skills.CRAFTING,99);f.level(Skills.SUMMONING,99);f.level(Skills.RUNECRAFTING,99);
  for(Native950Production.Recipe r:crafting){
   if(Native950CraftingWikiPass.added(r))continue; // Crafting wiki pass rows: Native950CraftingWikiPassAcceptance
   if(Native950CraftingSkills15.added(r))continue; // SKILLS15 crafting rows: Native950CraftingSkills15Acceptance
   f.clear();f.materials(r,1);double xp=f.xp(r.skill);boolean started;
   String family=r.label.substring(0,r.label.indexOf(':'));
   int reward=Native950CraftingFourthPass.rewardSkill(r);double rewardBefore=reward<0?0:f.xp(reward);
   if(family.startsWith("Tan")){NPC tanner=family.equals("Tan dear")?sbott:family.equals("Tan free")?reuben:ellis;f.beside(tanner);started=Native950CraftingFourthPass.startTanning(f.p,tanner,r,1);}
   else if(inventoryFamily(family))started=Native950Crafting.startInventory(f.p,r,1);
   else{WorldObject o=family.equals("Spin")?wheel:family.equals("Pottery")?pottery:family.equals("Fire pottery")?oven:family.equals("Weave")?loom:family.equals("Sand")?sand:furnace;f.beside(o);started=Native950Crafting.startStation(f.p,o,r,1);}
   require(started,"Could not start "+r.label);f.run(14);f.verify(r,xp);
   if(reward>=0)require(f.xp(reward)>rewardBefore&&Native950CraftingFourthPass.rewardXp(r)==1.0,"Urn rune step did not award its own skill: "+r.label);
  }
  checkFourthPass(f,pottery,oven,ellis,sbott);
  for(Native950Production.Recipe r:summoning){f.clear();f.beside(obelisk);f.materials(r,1);double xp=f.xp(r.skill);require(Native950Summoning.start(f.p,obelisk,r,1),"Could not infuse "+r.label);f.run(10);f.verify(r,xp);}
  System.out.println("PASS: every admitted recipe runs its actual material exchange once, retains tools, awards original Skills XP, and stops at the selected amount");
  f.clear();f.beside(obelisk);f.materials(wolf,2);double xp=f.xp(Skills.SUMMONING);
  require(Native950Summoning.start(f.p,obelisk,wolf,2),"Cancellation setup");f.p.getActionManager().forceStop();f.run(10);require(f.amount(12047)==0&&f.xp(Skills.SUMMONING)==xp,"Cancelled infusion awarded rewards");
  require(Native950Summoning.start(f.p,obelisk,wolf,2),"Removal setup");World.removeObject(obelisk);f.run(10);require(f.amount(12047)==0&&f.xp(Skills.SUMMONING)==xp,"Removed obelisk awarded rewards");World.spawnObject(obelisk);
  f.p.setLocation(new WorldTile(obelisk.getX()+8,obelisk.getY()+8,0));require(!Native950Summoning.start(f.p,obelisk,wolf,1),"Remote infusion started");f.beside(obelisk);
  f.p.getInventory().items.set(f.p.getInventory().items.lookupSlot(12183),null);require(!Native950Summoning.start(f.p,obelisk,wolf,1),"Missing shards accepted");
  f.clear();f.materials(find(summoning,12093),1);f.level(Skills.SUMMONING,1);require(!Native950Summoning.start(f.p,obelisk,find(summoning,12093),1),"Level1 infused yak");
  f.level(Skills.CRAFTING,1);f.clear();f.materials(imphide,1);require(!Native950Crafting.startInventory(f.p,imphide,1),"Level1 crafted imphide hood");
  f.level(Skills.CRAFTING,99);f.clear();f.beside(furnace);Native950Production.Recipe gold=find(crafting,1635);f.materials(gold,1);xp=f.xp(Skills.CRAFTING);
  require(Native950Crafting.startStation(f.p,furnace,gold,1),"Furnace distance setup");f.p.setLocation(new WorldTile(furnace.getX()+8,furnace.getY()+8,0));f.run(10);require(f.amount(1635)==0&&f.xp(Skills.CRAFTING)==xp,"Remote furnace continued production");
  System.out.println("PASS: no rewards after cancellation, removed station, movement away, missing shards, or insufficient skill; real object-option contracts");
 }
 private static final class Fixture implements AutoCloseable{
  final int[] in={9,5,0,3},out={59,55,50,53};final Native950Isaac cipher=new Native950Isaac(out);final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
  final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player p;final List<WorldObject> objects=new ArrayList<>();final List<NPC> npcs=new ArrayList<>();
  Fixture(){p=Player.createNative950("craft-summon",new WorldTile(3217,3258,0),channel);p.setActive(true);Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
   Map<Integer,Native950ItemCatalog.Entry> entries=new HashMap<>();for(List<Native950Production.Recipe> list:Arrays.asList(Native950Crafting.recipes(),Native950Summoning.recipes()))for(Native950Production.Recipe r:list){for(Item i:r.consumed())entries.put(i.getId(),Native950CraftingAssets.entry(i.getId(),new String[5]));for(Item i:r.produced())entries.put(i.getId(),Native950CraftingAssets.entry(i.getId(),new String[5]));for(int id:r.tools())entries.put(id,Native950CraftingAssets.entry(id,new String[5]));}
   entries.put(Native950CraftingFourthPass.CRUSHED_GEM,Native950CraftingAssets.entry(Native950CraftingFourthPass.CRUSHED_GEM,new String[5]));
   Native950Skilling.attach(p,new Native950Containers(p,new Native950ItemCatalog(new ArrayList<>(entries.values()))));clear();p.resetMasks();drain();
  }
  WorldObject station(int id){
   for(int y=3255;y<3290;y++)for(int x=3205;x<3250;x++){
    WorldObject o=new WorldObject(id,10,0,x,y,0);boolean clear=true;
    for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++)if(!World.isFloorFree(0,x+dx,y+dy,1))clear=false;
    if(!clear)continue;World.spawnObject(o);objects.add(o);beside(o);return o;
   }throw new AssertionError("Cannot place station "+id);
  }
  NPC npc(int id){
   for(int y=3255;y<3290;y++)for(int x=3205;x<3250;x++){
    if(!World.isFloorFree(0,x,y,1))continue;
    NPC n=NPC.createNative950Diagnostic(id,new WorldTile(x,y,0));Native950World.getInstance().addDiagnosticNpc(n);npcs.add(n);return n;
   }throw new AssertionError("Cannot place NPC "+id);
  }
  void beside(NPC n){
   p.resetWalkSteps();
   for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){
    if(!World.isFloorFree(0,n.getX()+dx,n.getY()+dy,1))continue;
    p.setLocation(new WorldTile(n.getX()+dx,n.getY()+dy,0));World.updateEntityRegion(p);p.resetMasks();return;
   }throw new AssertionError("NPC adjacency "+n.getId());
  }
  void beside(WorldObject o){p.resetWalkSteps();for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++){if(!World.isFloorFree(0,o.getX()+dx,o.getY()+dy,1))continue;p.setLocation(new WorldTile(o.getX()+dx,o.getY()+dy,0));World.updateEntityRegion(p);p.resetMasks();if(Native950Mining.current(o)&&Native950Mining.inReach(p,o))return;}throw new AssertionError("Station adjacency "+o.getId()+" current="+Native950Mining.current(o));}
  void level(int skill,int n){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,n));p.getSkills().setLevelWithoutRefresh(skill,n);}
  double xp(int skill){return p.getSkills().getXp(skill);}
  // Independent recipe scenarios start from a fresh spool; saved-spool continuity has its own acceptance.
  void clear(){p.getActionManager().forceStop();p.resetWalkSteps();p.resetMasks();for(int i=0;i<28;i++)p.getInventory().items.set(i,null);p.getTemporaryAttributtes().remove(Native950CraftingAction.THREAD_KEY);Native950FeatureState.put(p,Native950CraftingAction.THREAD_TAG,null);}
  int amount(int id){return p.getInventory().items.getNumberOf(id);}
  void give(int id,int n){require(Native950Skilling.giveItem(p,id,n),"Cannot provide "+id+"x"+n);}
  void materials(Native950Production.Recipe r,int n){for(Item i:r.consumed())give(i.getId(),i.getAmount()*n);for(int tool:r.tools())if(amount(tool)==0)give(tool,1);}
  void run(int n){for(int i=0;i<n;i++){ticks++;p.processEntity();p.processEntityUpdate();channel.write(Native950Packets.tickEnd());drain();p.resetMasks();}}
  void verify(Native950Production.Recipe r,double xp){require(amount(r.produced()[0].getId())==r.produced()[0].getAmount(),"Output quantity "+r.label);for(Item i:r.consumed())require(amount(i.getId())==0,"Unconsumed material "+r.label+":"+i.getId());for(int tool:r.tools())require(amount(tool)==1,"Lost tool "+r.label);require(r.xp==0?this.xp(r.skill)==xp:this.xp(r.skill)>xp,"XP "+r.label);require(!p.getActionManager().hasSkillWorking(),"Finished recipe kept running");}
  void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try{require(message instanceof ByteBuf,"Non-byte transport");ByteBuf b=(ByteBuf)message;while(b.isReadable()){int op=(b.readUnsignedByte()-cipher.getAsInt())&255;if(op>=128)op=((op-128)<<8)|((b.readUnsignedByte()-cipher.getAsInt())&255);ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==op){kind=k;break;}require(kind!=null,"Unknown950 output "+op);int len=kind.size();if(len==-1)len=b.readUnsignedByte();else if(len==-2)len=b.readUnsignedShort();require(len>=0&&len<=b.readableBytes(),"Invalid950 output length");b.skipBytes(len);frames++;if(kind==ServerPacket.UPDATE_STAT)stats++;}}finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"Transport failed");}
  public void close(){p.getActionManager().forceStop();for(WorldObject o:objects)World.removeObject(o);for(NPC n:npcs)World.removeNative950Npc(n);Native950Skilling.detach(p);World.removeNative950Player(p);channel.finishAndReleaseAll();}
 }
 private static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
