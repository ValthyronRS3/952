package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cores.CoresManager;import com.rs.game.World;import com.rs.game.WorldTile;import com.rs.game.WorldObject;
import com.rs.game.item.Item;import com.rs.game.player.Equipment;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;import com.rs.network.protocol.modern950.Native950Packets;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;import io.netty.channel.embedded.EmbeddedChannel;import io.netty.util.ReferenceCountUtil;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/**
 * SKILLS11P2 Smithing wiki pass (RS3 wiki, fetched 29 Sep 2026): the masterwork chain end to end (alloy bars at a furnace,
 * folding to a glorious bar, masterwork plate project, lined/unfinished pieces, riveting, the Aetherium gate and a final
 * masterwork piece), a masterwork metal-bank row (2h sword pommel), trimmed pieces, alloy armour spikes, the scroll of
 * efficiency, the advanced autoheater's overheat mode, the Artisans' Workshop and Blast Furnace additions.
 * Every scenario fails on master f15ca7d (no masterwork rows, no Native950SmithingMasterwork/Workshop classes).
 */
public final class Native950SmithingSkills11P2Acceptance {
 private static int ticks,frames;private static double rate;
 public static void main(String[] a)throws Exception{
  require(a.length==1,"Usage: Native950SmithingSkills11P2Acceptance <950-cache>");require(NativeCacheVerification.isEnforced(),"Verification disabled");
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{Native950Smithing.verifyCacheBindings();try(Fixture f=new Fixture()){check(f);}return null;}).get(600,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS: SKILLS11P2 smithing - "+ticks+" engine ticks, "+frames+" encrypted native frames.");
 }
 private static Native950Production.Recipe smith(int product){Native950Production.Recipe r=Native950Smithing.recipeFor(product);require(r!=null,"Missing smithing row "+product);return r;}
 private static Native950Production.Recipe smelt(int bar){for(Native950Production.Recipe r:Native950Smelting.recipes())if(r.produced()[0].getId()==bar)return r;throw new AssertionError("Missing furnace row "+bar);}
 private static Native950ProductionMenu.Choice choice(Fixture f,WorldObject anvil,int product){for(Native950ProductionMenu.Choice c:Native950Smithing.choices(f.p,anvil))if(c.recipe()!=null&&c.recipe().produced()[0].getId()==product)return c;throw new AssertionError("Missing anvil choice "+product);}
 private static void check(Fixture f){
  f.level(Skills.SMITHING,99);f.level(Skills.FIREMAKING,99);
  double before=f.xp(Skills.SMITHING);f.p.getSkills().addXp(Skills.SMITHING,100);rate=(f.xp(Skills.SMITHING)-before)/100;require(rate>0,"No XP rate");
  WorldObject anvil=f.station(113262),furnace=f.station(113261);
  roster(f,anvil);alloys(f,furnace);folding(f,anvil);plates(f,anvil);pieces(f,anvil);weaponRow(f,anvil);beneficial(f,anvil);workshop(f);blastFurnace(f);death(f);spikes(f);
 }
 /** The 23 masterwork project rows against the wiki recipes; every product has a real forge-UI path. */
 private static void roster(Fixture f,WorldObject anvil){
  require(Native950Smithing.ROW_COUNT==928+43&&Native950Smithing.recipes().size()==928+43,"Roster must be 702+170+24+23+7+2 rows (+43 SKILLS15)"); // SKILLS15 smithing: +43 special rows
  Native950Production.Recipe plate=smith(45993);require(plate.level==99&&plate.xp==10&&f.input(plate,45991)==1,"Masterwork melee plate (wiki: glorious bar, 10 XP)");
  require(Native950Smithing.row(45993).progress==10000&&Native950Smithing.row(45995).progress==10000&&Native950Smithing.row(45997).progress==10000&&Native950Smithing.row(45999).progress==1000,"Plate/curved/untempered 10,000 progress, armour piece 1,000 (wiki)");
  Native950Production.Recipe rivets=smith(46003);require(rivets.xp==75&&rivets.produced()[0].getAmount()==10&&f.input(rivets,2353)==1&&Native950Smithing.row(46003).progress==300,"Masterwork rivets (wiki: steel bar -> 10, 300 progress, 75 XP)");
  Native950Production.Recipe trim=smith(46036);require(trim.xp==100&&f.input(trim,44844)==1&&f.input(trim,46032)==1&&f.input(trim,46034)==1,"Masterwork melee armour trim (wiki: 100 XP)");
  Native950Production.Recipe body=smith(46053);require(body.xp==500&&f.input(body,45970)==1&&f.input(body,46036)==5,"Trimmed masterwork melee platebody (wiki: 5 trims, 500 XP)");
  Native950Production.Recipe spikes=smith(47872);require(spikes.xp==100&&spikes.produced()[0].getAmount()==1000&&f.input(spikes,47071)==1000&&f.input(spikes,45984)==1,"Armour spikes (alloy) (wiki: 1,000 spikes + concentrated alloy bar, 100 XP)");
  Native950Production.Recipe pommel=smith(57446);require(pommel.level==110&&pommel.xp==10&&f.input(pommel,2357)==2&&f.input(pommel,57444)==1,"Masterwork sword pommel (wiki: 2 gold bars + primed glorious bar, 110, 10 XP)");
  require(smith(57462).xp==200&&smith(57462).level==110,"Masterwork 2h sword (wiki: 200 XP)");
  for(Native950ProductionMenu.Choice c:Native950Smithing.choices(f.p,anvil))require(Native950ForgeUi.pathForProduct(c.recipe().produced()[0].getId(),false)!=null,"No forge UI path for "+c.label);
  for(int id:new int[]{45984,45986,45988,57444})require(Native950ForgeUi.pathForProduct(id,true)!=null,"No furnace UI path for "+id);
  System.out.println("PASS: 23 masterwork rows (plate chain, rivets, trims, trimmed pieces, alloy spikes, 2h sword parts) match the wiki; all have forge UI paths");
 }
 /** Concentrated/enriched/immaculate alloy bars at a furnace from the metal bank: 99 Smithing, 10 XP, 4 ticks, no double bars. */
 private static void alloys(Fixture f,WorldObject furnace){
  Native950Production.Recipe conc=smelt(45984),enr=smelt(45986),imm=smelt(45988);
  require(conc.level==99&&conc.xp==10&&conc.consumed().length==10&&enr.xp==10&&f.input(enr,45984)==5&&f.input(imm,45986)==10,"Alloy furnace rows (wiki)");
  require(Native950Smelting.smeltingTicks(45984,99)==4,"Alloy bars take 4 ticks");
  f.clear();f.beside(furnace);for(int bar:Native950SmithingMasterwork.CORE_BARS)Native950MetalBank.credit(f.p,bar,5);
  f.level(Skills.SMITHING,98);require(conc.refusal(f.p)!=null,"98 Smithing must be refused");f.level(Skills.SMITHING,99);
  Native950SmithingBoosts.random=new FixedRandom(0);f.wear(Equipment.SLOT_HAT,32280);
  double xp=f.xp(Skills.SMITHING);int t0=ticks;require(Native950Smelting.start(f.p,furnace,conc,5),"Concentrated alloy start");f.work(100);
  require(f.amount(45984)==5&&Native950MetalBank.amount(f.p,44844)==0&&Native950MetalBank.amount(f.p,45984)==0,"Five concentrated alloy bars from the metal bank, no extra bar even with the modified helmet");
  require(near(f.xp(Skills.SMITHING)-xp,50*1.01*rate),"5 x 10 XP (+1% for the modified helmet as an outfit piece), got "+(f.xp(Skills.SMITHING)-xp));
  require(ticks-t0<=5*4+3,"Four ticks per alloy bar, took "+(ticks-t0));
  f.unwear();xp=f.xp(Skills.SMITHING);require(Native950Smelting.start(f.p,furnace,enr,1),"Enriched start");f.work(40);
  require(f.amount(45986)==1&&f.amount(45984)==0&&near(f.xp(Skills.SMITHING)-xp,10*rate),"Enriched alloy bar from 5 concentrated, 10 XP");
  Native950MetalBank.credit(f.p,45986,9);require(Native950Smelting.start(f.p,furnace,imm,1),"Immaculate start");f.work(40);
  require(f.amount(45988)==1&&f.amount(45986)==0&&Native950MetalBank.amount(f.p,45986)==0,"Immaculate alloy bar from 10 enriched");
  Native950SmithingBoosts.random=new Random(7);f.clear();
  System.out.println("PASS: alloy bars smelted from the metal bank - concentrated (10 core bars), enriched (5), immaculate (10); 10 XP, 4 ticks, no double bars");
 }
 /** Partially folded alloy bar: 1,001 folds in sets of 60 at an anvil, 1 XP each, then a glorious bar; the count survives saving. */
 private static void folding(Fixture f,WorldObject anvil){
  f.clear();f.beside(anvil);f.give(45988,1);f.give(2347,1);double xp=f.xp(Skills.SMITHING);
  require(Native950Smithing.useItem(f.p,anvil,45988),"Immaculate bar on the anvil must start folding");f.work(400);
  Item bar=f.p.getInventory().getItem(Native950SmithingMasterwork.slot(f.p,45990));
  require(f.amount(45988)==0&&bar!=null&&Native950SmithingMasterwork.counter(bar)==60,"One set is 60 folds");
  require(near(f.xp(Skills.SMITHING)-xp,60*rate),"60 folds = 60 XP");
  require("This Partially folded alloy bar has been folded 60 times".equals(Native950SmithingMasterwork.examine(bar)),"Examine: "+Native950SmithingMasterwork.examine(bar));
  Native950ItemState state=Native950ItemState.capture(bar);require(!state.isEmpty()&&Native950SmithingMasterwork.counter(state.materialize(45990,1))==60,"Fold count must be savable per-instance state");
  int sets=1;while(f.amount(45991)==0&&sets<30){f.beside(anvil);require(Native950Smithing.resumeProject(f.p,anvil),"Anvil click must continue folding");f.work(400);sets++;}
  require(f.amount(45991)==1&&f.amount(45990)==0&&sets==17,"1,001 folds = 17 sets then a glorious bar ("+sets+")");
  require(near(f.xp(Skills.SMITHING)-xp,1001*rate),"Folding must pay exactly 1,001 XP, got "+(f.xp(Skills.SMITHING)-xp));
  f.clear();
  System.out.println("PASS: folding - 60 folds per action, 1 XP each, 17 sets = 1,001 folds -> glorious bar, fold count persists on the item");
 }
 /** Masterwork plate: a 10,000 progress project; masterwork has no heat bonuses and starts cold at an anvil. */
 private static void plates(Fixture f,WorldObject anvil){
  f.clear();f.beside(anvil);f.give(45991,1);f.give(2347,1);double xp=f.xp(Skills.SMITHING);
  require(Native950Smithing.startStation(f.p,anvil,smith(45993),1)&&f.amount(45991)==0,"Plate project begun");
  f.run(2);Native950SmithingProject p=Native950SmithingProject.of(f.p);
  require(p.progress()==10&&p.heat()==0&&p.maximumHeat()==300+3*99+3*99,"Masterwork: cold start, base 10, no material bonus (heat "+p.heat()+"/"+p.maximumHeat()+", progress "+p.progress()+")");
  f.work(3000);require(f.amount(45993)==1,"Masterwork melee plate not made");
  require(near(f.xp(Skills.SMITHING)-xp,10*rate),"Plate must pay exactly 10 XP over 10,000 progress, got "+(f.xp(Skills.SMITHING)-xp));
  f.clear();f.beside(anvil);f.give(45997,1);f.give(2347,1);xp=f.xp(Skills.SMITHING);
  require(Native950Smithing.startStation(f.p,anvil,smith(45999),1),"Armour piece begun");f.work(400);
  require(f.amount(45999)==1&&near(f.xp(Skills.SMITHING)-xp,10*rate),"Masterwork melee armour piece: 1,000 progress, 10 XP");
  f.clear();
  System.out.println("PASS: masterwork plate 10,000 progress / 10 XP from a glorious bar (cold, base 10, cap 894 at 99/99); armour piece 1,000 / 10 XP");
 }
 /** Lining, combining, riveting, the Aetherium gate and the final piece; then a trimmed piece. */
 private static void pieces(Fixture f,WorldObject anvil){
  f.clear();f.beside(anvil);f.give(45999,2);f.give(1741,2);double xp=f.xp(Skills.SMITHING);
  choice(f,anvil,46001).start(2);f.work(40);require(f.amount(46001)==2&&f.amount(1741)==0&&near(f.xp(Skills.SMITHING)-xp,20*rate),"Two lined pieces, 10 XP each");
  f.p.getInventory().deleteItem(46001,1);xp=f.xp(Skills.SMITHING);choice(f,anvil,46022).start(1);f.work(40);
  require(f.amount(46022)==1&&f.amount(46001)==0&&near(f.xp(Skills.SMITHING)-xp,10*rate),"Unfinished masterwork gloves from one lined piece, 10 XP");
  f.give(46003,12);xp=f.xp(Skills.SMITHING);int slot=Native950SmithingMasterwork.slot(f.p,46022);
  require(Native950SmithingMasterwork.handlesOption(46022,"Apply Rivets")&&Native950SmithingMasterwork.option(f.p,slot,46022,"Apply Rivets"),"Apply Rivets");
  f.run(5);Item partial=f.p.getInventory().getItem(slot);
  require(partial.getId()==46024&&Native950SmithingMasterwork.counter(partial)==1&&f.amount(46003)==11,"First rivet makes the partially riveted gloves ("+partial.getId()+")");
  f.work(100);require(f.amount(46025)==1&&f.amount(46003)==2&&near(f.xp(Skills.SMITHING)-xp,10*rate),"Ten rivets, one every 5 ticks, 1 XP each -> unfinished riveted gloves");
  Native950ProductionMenu.Choice gloves=choice(f,anvil,45960);
  require(gloves.recipe().refusal(f.p)!=null&&gloves.recipe().refusal(f.p).contains("It Should Have Been Called Aetherium"),"Final piece must need the achievement");
  // The achievement: make the elder rune gauntlets + 5 at the anvil (a real project) and the other four +5 pieces.
  Native950SmithingBoosts.random=new FixedRandom(999);
  f.give(45830,1);Native950MetalBank.credit(f.p,44844,16);f.give(2347,1);require(Native950Smithing.startStation(f.p,anvil,smith(45835),1),"Gauntlets + 5 begun");f.work(4000);
  require(f.amount(45835)==1&&Native950SmithingMasterwork.aetheriumProgress(f.p)==1&&!Native950SmithingMasterwork.aetherium(f.p),"Gauntlets + 5 count 1/5");
  for(int id:new int[]{45680,45742,45711,45804})Native950SmithingMasterwork.completed(f.p,Native950Smithing.row(id));
  require(Native950SmithingMasterwork.aetherium(f.p)&&f.sawMessage("It Should Have Been Called Aetherium"),"All five +5 pieces unlock masterwork armour");
  xp=f.xp(Skills.SMITHING);gloves.start(1);f.work(40);
  require(f.amount(45960)==1&&f.amount(46025)==0&&near(f.xp(Skills.SMITHING)-xp,100*rate),"Masterwork melee gloves: 100 XP");
  f.give(46036,1);xp=f.xp(Skills.SMITHING);require(Native950Smithing.startStation(f.p,anvil,smith(46043),1),"Trimmed gloves begun");f.work(1000);
  require(f.amount(46043)==1&&f.amount(45960)==0&&near(f.xp(Skills.SMITHING)-xp,100*rate),"Trimmed masterwork melee gloves: 1 trim, 100 XP");
  Native950SmithingBoosts.random=new Random(7);f.clear();
  System.out.println("PASS: lined (10 XP) -> unfinished gloves (10 XP) -> 10 rivets (1 XP each, 5 ticks) -> Aetherium gate (elder rune +5 set) -> masterwork gloves (100 XP) -> trimmed (100 XP)");
 }
 /** A masterwork metal-bank row (2h sword pommel: 2 gold bars + primed glorious bar), one masterwork piece at a time. */
 private static void weaponRow(Fixture f,WorldObject anvil){
  WorldObject furnace=f.station(113261);f.level(Skills.SMITHING,110);f.clear();f.beside(furnace);
  Native950MetalBank.credit(f.p,45991,1);Native950MetalBank.credit(f.p,57435,100);Native950Production.Recipe primed=smelt(57444);double xp=f.xp(Skills.SMITHING);
  require(primed.level==110&&f.input(primed,57435)==100,"Primed glorious bar (wiki: glorious + 100 primal bars, 110)");
  require(Native950Smelting.start(f.p,furnace,primed,1),"Primed start");f.work(40);require(f.amount(57444)==1&&near(f.xp(Skills.SMITHING)-xp,10*rate),"Primed glorious bar, 10 XP");
  f.p.getInventory().deleteItem(57444,1);Native950MetalBank.credit(f.p,57444,2);Native950MetalBank.credit(f.p,2357,4);f.give(2347,1);f.beside(anvil);
  require(Native950Smithing.startStation(f.p,anvil,smith(57446),2),"Pommel begun from the metal bank");f.p.getActionManager().forceStop();
  require(f.amount(Native950SmithingUnfinished.ID)==1&&Native950MetalBank.amount(f.p,2357)==2&&Native950MetalBank.amount(f.p,57444)==1,"Only one masterwork piece at a time; its bars come from the metal bank");
  require("You may only work on one masterwork piece at a time.".equals(smith(57447).refusal(f.p)),"Second masterwork piece refused: "+smith(57447).refusal(f.p));
  Native950SmithingProject p=Native950SmithingProject.of(f.p);p.progress=9990;p.save(f.p);require(Native950Smithing.resumeProject(f.p,anvil),"Resume pommel");f.work(40);
  require(f.amount(57446)==1,"Masterwork sword pommel made");
  f.level(Skills.SMITHING,99);f.clear();
  System.out.println("PASS: masterwork metal-bank row admitted - primed glorious bar (110), sword pommel from 2 banked gold bars + 1 primed glorious bar, one masterwork piece at a time");
 }
 /** Scroll of efficiency (2%/2.5% with the Orthen furnace core), advanced autoheater overheat (50 coal -> 60%), tag 146. */
 private static void beneficial(Fixture f,WorldObject anvil){
  f.clear();f.give(19670,1);int slot=Native950SmithingMasterwork.slot(f.p,19670);f.level(Skills.DUNGEONEERING,54);
  Native950SmithingMasterwork.option(f.p,slot,19670,"Read");require(f.amount(19670)==1&&!Native950SmithingMasterwork.efficient(f.p),"Scroll needs 55 Dungeoneering");
  f.level(Skills.DUNGEONEERING,55);Native950SmithingMasterwork.option(f.p,slot,19670,"Read");
  require(f.amount(19670)==0&&Native950SmithingMasterwork.efficient(f.p)&&f.sawMessage("The secret is yours! You now have a 2% chance to refund bars you've used to create your smithing items."),"Scroll read");
  Native950Production.Recipe dagger=smith(1205);f.beside(anvil);f.give(2349,2);f.give(2347,1);Native950SmithingBoosts.random=new FixedRandom(19);
  require(Native950Smithing.startStation(f.p,anvil,dagger,1),"Dagger");f.work(400);
  require(f.amount(1205)==1&&Native950MetalBank.amount(f.p,2349)==2&&f.sawMessage("Your Efficient Smithing trait allows you to save: 2 x Bronze bar"),"Roll 19 < 20 refunds both bars");
  Native950FeatureState.put(f.p,Native950MetalBank.TAG,null);Native950SmithingBoosts.random=new FixedRandom(20);f.give(2349,2);
  require(Native950Smithing.startStation(f.p,anvil,dagger,1),"Dagger 2");f.work(400);require(Native950MetalBank.amount(f.p,2349)==0,"Roll 20 is not under 2%");
  f.wear(Equipment.SLOT_SHIELD,50806);f.give(2349,2);require(Native950Smithing.startStation(f.p,anvil,dagger,1),"Dagger 3");f.work(400);
  require(Native950MetalBank.amount(f.p,2349)==2,"Orthen furnace core raises the chance to 2.5%");f.unwear();
  // Advanced autoheater: Change mode -> overheat: 50 coal for 60% heat.
  f.clear();f.beside(anvil);f.give(2349,2);f.give(2347,1);f.give(47871,1);Native950MetalBank.credit(f.p,453,55);
  Native950SmithingMasterwork.option(f.p,Native950SmithingMasterwork.slot(f.p,47871),47871,"Change mode");require(Native950SmithingMasterwork.overheat(f.p),"Overheat mode on");
  require(Native950Smithing.startStation(f.p,anvil,dagger,1),"Overheat start");f.p.getActionManager().forceStop();
  Native950SmithingProject p=Native950SmithingProject.of(f.p);p.heat=10;p.save(f.p);require(Native950Smithing.resumeProject(f.p,anvil),"Overheat resume");f.run(2);
  p=Native950SmithingProject.of(f.p);require(p.heat()==p.maximumHeat()*60/100&&Native950MetalBank.amount(f.p,453)==5,"Overheat must refill 60% heat for 50 coal, heat "+p.heat()+"/"+p.maximumHeat());
  f.p.getActionManager().forceStop();
  require(Native950SmithingMasterwork.validSaved(new byte[]{1,0,0,0x0C,0x1F})&&!Native950SmithingMasterwork.validSaved(new byte[]{1,0,0,0x10,0})&&!Native950SmithingMasterwork.validSaved(new byte[]{2,0,0,0,1}),"Tag 146 validation");
  Native950SmithingBoosts.random=new Random(7);f.clear();
  System.out.println("PASS: scroll of efficiency (55/55, 2% per bar, 2.5% with the Orthen furnace core, wiki message), advanced autoheater overheat 50 coal -> 60%, tag 146");
 }
 /** Artisans' Workshop: respect per 10,000 XP on completion, burst pipes, Egil's rewards, luminite injector, Solemn Smith. */
 private static void workshop(Fixture f){
  require(Native950SmithingWorkshop.verified(),"Workshop pipe multilocs / Egil cache bindings");
  WorldObject anvil=f.mapObject(113262,3043,3334),pipe=f.mapObject(113228,3043,3343);
  Native950FeatureState.put(f.p,Native950SmithingWorkshop.TAG,null);Native950SmithingWorkshop.resetInjector();
  // Respect: rune platebody (1,200 XP) inside the workshop = 0.12% (1,200 of 10,000 per 1%); no burst (roll 999).
  Native950SmithingBoosts.random=new FixedRandom(999);f.clear();f.beside(anvil);require(Native950SmithingWorkshop.inWorkshop(f.p),"Anvil tile is inside the workshop");
  f.give(2363,5);f.give(2347,1);require(Native950Smithing.startStation(f.p,anvil,smith(45543),1),"Workshop rune platebody");f.work(4000);
  require(f.amount(45543)==1&&Native950SmithingWorkshop.respectXp(f.p)==1200,"Respect after 1,200 XP must be 0.12% (1,200 units), got "+Native950SmithingWorkshop.respectXp(f.p));
  f.clear();f.beside(anvil);f.give(45997,1);f.give(2347,1);require(Native950Smithing.startStation(f.p,anvil,smith(45999),1),"Workshop armour piece");f.work(400);
  require(f.amount(45999)==1&&Native950SmithingWorkshop.respectXp(f.p)==1200,"Masterwork components give no respect");
  Native950SmithingWorkshop.save(f.p,999000,0);f.clear();f.beside(anvil);f.give(2363,5);f.give(2347,1);Native950Smithing.startStation(f.p,anvil,smith(45543),1);f.work(4000);
  require(Native950SmithingWorkshop.respectXp(f.p)==1000000&&Native950SmithingWorkshop.respectPercent(f.p)==100&&f.sawMessage("100% respect"),"Respect is capped at 100%, extra lost, with the green message");
  // Burst pipes: roll 0 bursts pipe 0 on completion; the pipe draws its burst form for this player only (varbit 43053).
  Native950SmithingWorkshop.save(f.p,0,0);Native950SmithingBoosts.random=new FixedRandom(0);f.clear();f.beside(anvil);f.give(2349,2);f.give(2347,1);
  require(Native950Smithing.startStation(f.p,anvil,smith(1205),1),"Workshop dagger");f.work(400);
  require(Native950SmithingWorkshop.burst(f.p)==1&&f.p.getVarsManager().getBitValue(43053)==1,"Pipe 0 must burst (varbit 43053 = 1)");
  require(Native950BlastFurnace.matches(pipe,113230,f.p)&&!Native950BlastFurnace.matches(pipe,113229,f.p)&&Native950BlastFurnace.accepts(f.p,pipe,1),"The client clicks the Burst pipe form (113230)");
  int before=Native950SmithingWorkshop.respectXp(f.p);double xp=f.xp(Skills.SMITHING);f.beside(pipe);int t0=ticks;Native950BlastFurnace.use(f.p,pipe,1);f.work(20);
  require(Native950SmithingWorkshop.burst(f.p)==0&&f.p.getVarsManager().getBitValue(43053)==0,"Mend repairs the pipe");
  require(near(f.xp(Skills.SMITHING)-xp,2*99*rate),"Mend gives 2 x Smithing level = 198 XP, got "+(f.xp(Skills.SMITHING)-xp));
  require(Native950SmithingWorkshop.respectXp(f.p)-before==435,"A pipe is ~1/23 of 1% respect");
  f.level(Skills.SMITHING,49);Native950SmithingWorkshop.burstOne(f.p);Native950BlastFurnace.use(f.p,pipe,1);f.run(6);require(Native950SmithingWorkshop.burst(f.p)!=0,"Mend needs 50 Smithing");f.level(Skills.SMITHING,99);
  // Egil's rewards: Repair expert (15%) adds 50 XP per pipe; Solemn Smith tiers are bought in order.
  Native950SmithingWorkshop.save(f.p,200000,0);
  require(!Native950SmithingWorkshop.buyUnlock(f.p,"Solemn Smith II",40,1<<3,1<<2),"Solemn Smith II needs I");
  require(Native950SmithingWorkshop.buyUnlock(f.p,"Repair expert",15,Native950SmithingWorkshop.UNLOCK_EXPERT,0)&&Native950SmithingWorkshop.respectPercent(f.p)==5,"Repair expert costs 15%");
  require(Native950SmithingWorkshop.buyUnlock(f.p,"Quick repairs",5,Native950SmithingWorkshop.UNLOCK_QUICK,0)&&Native950SmithingWorkshop.respectXp(f.p)==0,"Quick repairs costs 5%");
  require(Native950SmithingWorkshop.rewards(f.p).size()==9,"Egil offers 9 rewards (Quick repairs, Repair expert, Solemn Smith I-V, luminite injector, outfit piece)");
  f.p.getSkills().addXp(Skills.SMITHING,0);xp=f.xp(Skills.SMITHING);Native950SmithingWorkshop.setBurst(f.p,1);t0=ticks;Native950BlastFurnace.use(f.p,pipe,1);f.work(20);
  require(near(f.xp(Skills.SMITHING)-xp,(2*99+50)*rate)&&ticks-t0<=3,"Repair expert: 248 XP; Quick repairs halves the mend ("+(ticks-t0)+" ticks)");
  Native950SmithingWorkshop.save(f.p,1000000,0);require(Native950SmithingWorkshop.buyUnlock(f.p,"Solemn Smith I",20,1<<2,0)&&Native950SmithingWorkshop.burialSetBonus(f.p)==0.01,"Solemn Smith I");
  Item set=Native950SmithingUnfinished.create(45435,0);Native950SmithingProject view=Native950SmithingProject.view(f.p,set);
  require(near(view.totalXp,4080*1.06),"Burial set with Solemn Smith I: +5% +1% = "+view.totalXp);
  f.clear();Native950SmithingWorkshop.save(f.p,1000000,Native950SmithingWorkshop.saved(f.p)[1]);require(Native950SmithingWorkshop.buyItem(f.p,44837,100)&&Native950SmithingWorkshop.respectXp(f.p)==0&&f.amount(44837)==1,"Luminite injector costs 100%: "+f.amount(44837)+" respect "+Native950SmithingWorkshop.respectXp(f.p)+" "+f.messages.subList(Math.max(0,f.messages.size()-3),f.messages.size()));
  // Luminite injector: +1 base progress per swing inside the workshop (bronze at 99: (11+1) x 2 = 24).
  f.beside(anvil);Native950SmithingMasterwork.option(f.p,Native950SmithingMasterwork.slot(f.p,44837),44837,"Activate");
  require(f.amount(44837)==0&&Native950SmithingWorkshop.injectorActive()&&Native950SmithingWorkshop.injectorRemainingMs()>4*60000,"Activation adds five minutes");
  require(f.p.getVarsManager().getBitValue(43053)==2,"Pipes draw their luminite form while the injector runs");
  f.give(2349,2);f.give(2347,1);Native950SmithingBoosts.random=new FixedRandom(999);require(Native950Smithing.startStation(f.p,anvil,smith(1205),1),"Injector dagger");f.run(2);
  require(Native950SmithingProject.of(f.p).progress()==24,"Injector strike must be (11+1) x 2 = 24, got "+Native950SmithingProject.of(f.p).progress());
  f.p.getActionManager().forceStop();Native950SmithingWorkshop.resetInjector();
  require(Native950SmithingWorkshop.validSaved(new byte[]{1,0,0,0,1,0,0,0,0})&&!Native950SmithingWorkshop.validSaved(new byte[]{1,0,0x0F,0x42,0x41,0,0,0,0})&&!Native950SmithingWorkshop.validSaved(new byte[]{1,0,0,0,0,0,0x08,0,0}),"Tag 147 validation"); /* SKILLS15 smithing: bits 7-18 are the new reward unlocks; bit 19 is the first unknown bit */
  Native950FeatureState.put(f.p,Native950SmithingWorkshop.TAG,null);Native950SmithingBoosts.random=new Random(7);f.clear();
  System.out.println("PASS: Artisans' Workshop - respect 1% per 10,000 XP on completion (capped, masterwork components excluded), per-player burst pipes (varbits 43053-43058, 2 x level XP, +50 Repair expert, Quick repairs), Egil's rewards, Solemn Smith +1% burial sets, luminite injector +1 base progress");
 }
 /** Blast Furnace extras: other-skill XP, drive belt/pipe breakage and Crafting repairs, the foreman's fee, Ordan's unnoting. */
 private static void blastFurnace(Fixture f){
  require(Native950BlastFurnace.verified(),"Blast Furnace cache bindings incl. the broken forms");
  WorldObject belt=f.mapObject(9100,1943,4967),pedals=f.mapObject(9097,1947,4966),coke=f.mapObject(9088,1950,4964),stove=f.mapObject(9085,1948,4963),pump=f.mapObject(9090,1950,4961);
  f.clear();f.level(Skills.SMITHING,60);f.level(Skills.AGILITY,30);f.level(Skills.FIREMAKING,30);f.level(Skills.STRENGTH,30);f.level(Skills.CRAFTING,30);
  Native950BlastFurnace.rng=new FixedRandom(999);f.give(451,5);f.give(952,12);f.give(2347,1);
  f.beside(belt);Native950BlastFurnace.use(f.p,belt,1);
  // Drive belt breaks on the pedal cycle (roll 0): the ore stays on the belt, the broken form 9103 is drawn, 3.6 Agility XP.
  Native950BlastFurnace.rng=new FixedRandom(0);double agility=f.xp(Skills.AGILITY);f.beside(pedals);Native950BlastFurnace.use(f.p,pedals,1);f.work(20);
  require(near(f.xp(Skills.AGILITY)-agility,3.6*rate),"Pedalling: 2 XP a second = 3.6 per 3-tick cycle, got "+(f.xp(Skills.AGILITY)-agility));
  require(Native950BlastFurnace.broken[0]!=null&&Native950BlastFurnace.state(f.p).belt.get(2363)==5,"The drive belt breaks and the ore stays on the belt");
  WorldObject broken=f.mapObjectAny(9103,1944,4967);require(broken!=null,"Broken drive belt 9103 must replace 9102");
  Native950BlastFurnace.rng=new FixedRandom(999);f.beside(pedals);Native950BlastFurnace.use(f.p,pedals,1);f.work(20);
  require(Native950BlastFurnace.state(f.p).belt.get(2363)==5&&f.sawMessage("needs repairing"),"A broken belt does not move");
  double crafting=f.xp(Skills.CRAFTING);f.beside(broken);require(Native950BlastFurnace.accepts(f.p,broken,1),"Repair option on the broken belt");Native950BlastFurnace.use(f.p,broken,1);
  require(Native950BlastFurnace.broken[0]==null&&near(f.xp(Skills.CRAFTING)-crafting,50*rate)&&f.mapObjectAny(9102,1944,4967)!=null,"Repair: 50 Crafting XP and the whole drive belt back");
  f.beside(pedals);Native950BlastFurnace.use(f.p,pedals,1);f.work(20);require(Native950BlastFurnace.state(f.p).pot.get(2363)==5,"Repaired belt moves the ore");
  // Firemaking 5 XP per spadeful; Strength 4 XP a second while pumping.
  f.beside(coke);Native950BlastFurnace.use(f.p,coke,1);double fm=f.xp(Skills.FIREMAKING);f.beside(stove);Native950BlastFurnace.use(f.p,stove,1);
  require(near(f.xp(Skills.FIREMAKING)-fm,12*5*rate),"Refuelling 12 spadefuls = 60 Firemaking XP");
  // A pipe bursts on the first pump tick (roll 0): the gauge does not rise until it is repaired.
  Native950BlastFurnace.rng=new FixedRandom(0);double str=f.xp(Skills.STRENGTH);f.beside(pump);Native950BlastFurnace.use(f.p,pump,1);f.run(3);f.p.getActionManager().forceStop();
  require(Native950BlastFurnace.broken[2]!=null&&Native950BlastFurnace.state(f.p).pot.get(2363)==5,"A pipe bursts while pumping and no bars are made");
  require(f.xp(Skills.STRENGTH)-str>=2*2.4*rate-0.001,"Pumping pays 2.4 Strength XP a tick");
  Native950BlastFurnace.rng=new FixedRandom(999);WorldObject pipe=f.mapObjectAny(9117,1943,4961);f.beside(pipe);Native950BlastFurnace.use(f.p,pipe,1);
  require(Native950BlastFurnace.broken[2]==null,"Pipes repaired");
  double smith=f.xp(Skills.SMITHING);f.beside(pump);Native950BlastFurnace.use(f.p,pump,1);f.work(40);
  require(Native950BlastFurnace.state(f.p).dispenser.get(2363)==5&&near(f.xp(Skills.SMITHING)-smith,250*rate),"After repairs the bars pour (5 x 50 XP)");
  Native950BlastFurnace.state(f.p).dispenser.clear();Native950BlastFurnace.setDispenser(f.p,Native950BlastFurnace.state(f.p),Native950BlastFurnace.EMPTY);
  // The foreman's fee (Talk to) under 60 Smithing.
  f.clear();f.level(Skills.SMITHING,59);Native950BlastFurnace.state(f.p).accessUntil=0;
  require(Native950BlastFurnace.foremanChoices(f.p).size()==2&&Native950BlastFurnace.foremanChoices(f.p).get(0).label.contains("2,500"),"Foreman offers ten minutes for 2,500 coins");
  f.give(995,2500);Native950BlastFurnace.foremanChoices(f.p).get(0).start(1);require(f.amount(995)==0&&Native950BlastFurnace.access(f.p),"Fee paid to the foreman");
  // Ordan unnotes ore for free.
  f.clear();final int ordan=2564;
  {f.give(452,10);int slot=-1;for(int i=0;i<28;i++){Item it=f.p.getInventory().getItem(i);if(it!=null&&it.getId()==452)slot=i;}
   require(Native950BlastFurnace.ordan(f.p,ordan,slot,452)&&f.amount(451)==10&&f.amount(452)==0,"Ordan unnotes 10 runite ore");
   f.give(2364,1);slot=-1;for(int i=0;i<28;i++){Item it=f.p.getInventory().getItem(i);if(it!=null&&it.getId()==2364)slot=i;}
   require(Native950BlastFurnace.ordan(f.p,ordan,slot,2364)&&f.amount(2364)==1,"Ordan only unnotes ore");
  }
  f.level(Skills.SMITHING,99);Native950BlastFurnace.rng=new Random(3);f.clear();
  System.out.println("PASS: Blast Furnace extras - Agility 3.6/cycle, Firemaking 5/spadeful, Strength 2.4/tick, drive belt/pipe breakage (9103/9117 drawn) with 50 Crafting XP repairs, foreman's fee, Ordan unnoting");
 }
 /** Unfinished smithing item: "If players die with an unfinished smithing item, it will be destroyed and cannot be reclaimed." */
 private static void death(Fixture f){
  WorldObject anvil=f.station(113262);f.clear();f.beside(anvil);f.give(2349,2);f.give(2347,1);
  require(Native950Smithing.startStation(f.p,anvil,smith(1205),1),"Dagger begun");f.p.getActionManager().forceStop();
  require(Native950SmithingUnfinished.marked(f.p.getInventory().getItem(Native950SmithingProject.of(f.p).slot())),"Unfinished item held");
  Native950DeathLedger.Preview preview=Native950DeathLedger.preview(f.p,3);boolean destroyed=false;
  for(Item i:preview.neverKept)destroyed|=i.getId()==Native950SmithingUnfinished.ID;
  for(Native950DeathLedger.Row r:preview.rows)require(r.id!=Native950SmithingUnfinished.ID,"The unfinished item must never be reclaimable");
  require(destroyed,"Death must destroy the unfinished smithing item (kept-on-death rule 'never')");
  f.clear();
  System.out.println("PASS: death destroys an unfinished smithing item (never kept, not reclaimable)");
 }
 /** Armour spikes: damage = Smithing level, x2 with a shield, x1.5 (floored) with a defender; melee weapon + melee torso/legs. */
 private static void spikes(Fixture f){
  f.clear();f.unwear();f.level(Skills.SMITHING,99);f.give(47071,1000);
  require(Native950SmithingSpikes.carried(f.p)!=null&&Native950SmithingSpikes.carried(f.p).getAmount()==1000,"Spikes carried in the backpack");
  f.wear(Equipment.SLOT_WEAPON,45530);f.wear(Equipment.SLOT_CHEST,45543);f.wear(Equipment.SLOT_LEGS,45541);
  require(Native950SmithingSpikes.meleeOnly(f.p)&&Native950SmithingSpikes.meleeArmour(f.p,Equipment.SLOT_CHEST)&&Native950SmithingSpikes.meleeArmour(f.p,Equipment.SLOT_LEGS),"Rune longsword + rune platebody/platelegs qualify (melee class param 2821): "+Native950SmithingSpikes.meleeOnly(f.p)+"/"+Native950SmithingSpikes.meleeArmour(f.p,Equipment.SLOT_CHEST)+"/"+Native950SmithingSpikes.meleeArmour(f.p,Equipment.SLOT_LEGS)+"");
  require(Native950SmithingSpikes.damage(f.p)==99,"No shield: damage = Smithing level (99)");
  f.wear(Equipment.SLOT_SHIELD,45546);require(Native950SmithingSpikes.damage(f.p)==198,"Shield doubles (198, wiki table)");
  f.wear(Equipment.SLOT_SHIELD,8850);require(Native950SmithingSpikes.damage(f.p)==148,"Defender: 99 x 1.5 rounded down = 148 (wiki table)");
  f.level(Skills.SMITHING,90);require(Native950SmithingSpikes.damage(f.p)==135,"Level 90 with a defender = 135 (wiki table)");
  f.unwear();f.level(Skills.SMITHING,99);f.clear();
  System.out.println("PASS: armour spikes - Smithing-level damage, x2 shield, x1.5 defender (wiki table), melee-only and melee torso/legs conditions");
 }
 private static boolean near(double a,double b){return Math.abs(a-b)<0.001;}
 private static final class FixedRandom extends Random{final int v;FixedRandom(int v){this.v=v;}@Override public int nextInt(int bound){return Math.min(v,bound-1);}}
 private static final class Fixture implements AutoCloseable{
  final int[] in={9,5,0,3},out={59,55,50,53};final Native950Isaac cipher=new Native950Isaac(out);final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
  final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player p;final List<WorldObject> objects=new ArrayList<>();final List<String> messages=new ArrayList<>();
  Fixture(){p=Player.createNative950("smith11p2proof",new WorldTile(3217,3258,0),channel);Native950Interactions.ensureLegacyFields(p);p.setActive(true);Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
   Map<Integer,Native950ItemCatalog.Entry> entries=new HashMap<>();
   for(Native950Production.Recipe r:Native950Smithing.recipes()){for(Item i:r.consumed())entries.put(i.getId(),Native950Smithing.itemEntry(i.getId()));for(Item i:r.produced())entries.put(i.getId(),Native950Smithing.itemEntry(i.getId()));for(int id:r.tools())entries.put(id,Native950Smithing.itemEntry(id));}
   for(Native950Production.Recipe r:Native950Smelting.recipes()){for(Item i:r.consumed())entries.putIfAbsent(i.getId(),entry(i.getId()));for(Item i:r.produced())entries.putIfAbsent(i.getId(),entry(i.getId()));}
   entries.put(Native950SmithingUnfinished.ID,Native950Smithing.itemEntry(Native950SmithingUnfinished.ID));
   for(int id:new int[]{47069,47871,453,440,451,952,6448,1925,1929,995,19670,44837,32276,452,2364,47071,1741,45990,45991,46001,46003,46007,46009,46010,46012,46014,46015,46017,46019,46020,46022,46024,46025,46027,46029,46030,45955,45960,45965,45970,45975,2357,57444,57435})entries.putIfAbsent(id,entry(id));
   for(int[] w:new int[][]{{2568,Equipment.SLOT_RING},{776,Equipment.SLOT_HANDS},{25195,Equipment.SLOT_HAT},{25196,Equipment.SLOT_CHEST},{25197,Equipment.SLOT_LEGS},{25198,Equipment.SLOT_FEET},{25199,Equipment.SLOT_HANDS},{32280,Equipment.SLOT_HAT},{11758,Equipment.SLOT_CHEST},{9795,Equipment.SLOT_CAPE},{6465,Equipment.SLOT_RING},{50806,Equipment.SLOT_SHIELD},{45530,Equipment.SLOT_WEAPON},{45543,Equipment.SLOT_CHEST},{45541,Equipment.SLOT_LEGS},{45546,Equipment.SLOT_SHIELD},{8850,Equipment.SLOT_SHIELD}}){
    ItemDefinitions d=ItemDefinitions.getItemDefinitions(w[0]);entries.put(w[0],new Native950ItemCatalog.Entry(w[0],d.name,false,new String[]{null,"Wear",null,null,null},w[1],2));}
   entries.values().removeIf(Objects::isNull);
   Native950Skilling.attach(p,new Native950Containers(p,new Native950ItemCatalog(new ArrayList<>(entries.values()))));clear();p.resetMasks();drain();
  }
  static Native950ItemCatalog.Entry entry(int id){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);return new Native950ItemCatalog.Entry(id,d.name,d.isStackable(),new String[5]);}
  WorldObject station(int id){
   for(int y=3255;y<3290;y++)for(int x=3205;x<3250;x++){
    WorldObject o=new WorldObject(id,10,0,x,y,0);boolean clear=true;
    for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++)if(!World.isFloorFree(0,x+dx,y+dy,1))clear=false;
    if(!clear)continue;World.spawnObject(o);objects.add(o);beside(o);return o;
   }throw new AssertionError("Cannot place station "+id);
  }
  void beside(WorldObject o){p.resetWalkSteps();for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++){if(!World.isFloorFree(0,o.getX()+dx,o.getY()+dy,1))continue;p.setLocation(new WorldTile(o.getX()+dx,o.getY()+dy,0));World.updateEntityRegion(p);p.resetMasks();if(Native950Mining.current(o)&&Native950Mining.inReach(p,o))return;}throw new AssertionError("Station adjacency "+o.getId());}
  void level(int skill,int n){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,n));p.getSkills().setLevelWithoutRefresh(skill,n);}
  double xp(int skill){return p.getSkills().getXp(skill);}
  void clear(){p.getActionManager().forceStop();p.resetWalkSteps();p.resetMasks();for(int i=0;i<28;i++)p.getInventory().items.set(i,null);Native950FeatureState.put(p,Native950MetalBank.TAG,null);}
  WorldObject mapObject(int id,int x,int y){World.getRegion(new WorldTile(x,y,0).getRegionId(),true);for(WorldObject o:World.getRegion(new WorldTile(x,y,0).getRegionId()).getAllObjects())if(o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==0)return o;throw new AssertionError("Missing map object "+id+" at "+x+","+y);}
  WorldObject mapObjectAny(int id,int x,int y){return World.getObjectWithId(new WorldTile(x,y,0),id);}
  void wear(int slot,int id){p.getEquipment().getItems().set(slot,new Item(id,1));}
  void unwear(){for(int i=0;i<p.getEquipment().getItems().getSize();i++)p.getEquipment().getItems().set(i,null);}
  int amount(int id){return p.getInventory().items.getNumberOf(id);}
  int input(Native950Production.Recipe r,int id){for(Item i:r.consumed())if(i.getId()==id)return i.getAmount();return 0;}
  void give(int id,int n){require(Native950Skilling.giveItem(p,id,n),"Cannot provide "+id+"x"+n);}
  void materials(Native950Production.Recipe r,int n){for(Item i:r.consumed())give(i.getId(),i.getAmount()*n);for(int tool:r.tools())if(amount(tool)==0)give(tool,1);}
  void work(int bound){while(p.getActionManager().hasSkillWorking()&&bound-->0)run(1);require(bound>0,"Action did not finish");}
  /** RAM save codec round trip of the containers (Native950SaveStore), then the backpack restored into a cleared player. */
  void relog(){
   try{Native950Containers c=Native950Skilling.containers(p);unwear();Native950Save save=c.saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane());
    java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
    Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(save),save.username());
    p.getActionManager().forceStop();for(int i=0;i<28;i++)p.getInventory().items.set(i,null);Native950FeatureState.put(p,Native950MetalBank.TAG,null);
    c.restore(restored);
   }catch(ReflectiveOperationException|java.io.IOException e){throw new AssertionError(e);}
  }
  boolean sawMessage(String text){drain();for(String m:messages)if(m.contains(text))return true;return false;}
  void run(int n){for(int i=0;i<n;i++){ticks++;p.processEntity();p.processEntityUpdate();p.getNextHitBars().clear();channel.write(Native950Packets.tickEnd());drain();p.resetMasks();}}
  void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try{require(message instanceof ByteBuf,"Non-byte transport");ByteBuf b=(ByteBuf)message;while(b.isReadable()){int op=(b.readUnsignedByte()-cipher.getAsInt())&255;if(op>=128)op=((op-128)<<8)|((b.readUnsignedByte()-cipher.getAsInt())&255);ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==op){kind=k;break;}require(kind!=null,"Unknown950 output "+op);int len=kind.size();if(len==-1)len=b.readUnsignedByte();else if(len==-2)len=b.readUnsignedShort();require(len>=0&&len<=b.readableBytes(),"Invalid950 output length");
    if(kind==ServerPacket.MESSAGE_GAME){byte[] raw=new byte[len];b.getBytes(b.readerIndex(),raw);messages.add(new String(raw,java.nio.charset.StandardCharsets.ISO_8859_1));}b.skipBytes(len);frames++;}}finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"Transport failed");}
  public void close(){p.getActionManager().forceStop();for(WorldObject o:objects)World.removeObject(o);Native950Skilling.detach(p);World.removeNative950Player(p);drain();channel.finishAndReleaseAll();}
 }
 private static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
