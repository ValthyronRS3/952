package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cores.CoresManager;import com.rs.game.World;import com.rs.game.WorldTile;import com.rs.game.WorldObject;
import com.rs.game.item.Item;import com.rs.game.player.Equipment;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;import com.rs.network.protocol.modern950.Native950Packets;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;import io.netty.channel.embedded.EmbeddedChannel;import io.netty.util.ReferenceCountUtil;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/**
 * SKILLS11 Smithing wiki pass (RS3 wiki, fetched 28 Sep 2026): metal-bank +4/+5 rows, the persistent unfinished smithing item
 * with per-strike experience and a save round-trip, the double bar chance, ring of forging, blacksmith's outfit,
 * smelting gauntlets, the Smithing cape reheat perk and the smithing autoheater. Every scenario fails on master (9158f99).
 */
public final class Native950SmithingSkills11Acceptance {
 private static int ticks,frames;private static double rate;
 public static void main(String[] a)throws Exception{
  require(a.length==1,"Usage: Native950SmithingSkills11Acceptance <950-cache>");require(NativeCacheVerification.isEnforced(),"Verification disabled");
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{Native950Smithing.verifyCacheBindings();try(Fixture f=new Fixture()){check(f);}return null;}).get(300,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS: SKILLS11 smithing - "+ticks+" engine ticks, "+frames+" encrypted native frames.");
 }
 private static Native950Production.Recipe smith(int product){Native950Production.Recipe r=Native950Smithing.recipeFor(product);require(r!=null,"Missing smithing row "+product);return r;}
 private static Native950Production.Recipe smelt(int bar){for(Native950Production.Recipe r:Native950Smelting.recipes())if(r.produced()[0].getId()==bar)return r;throw new AssertionError("Missing furnace row "+bar);}
 private static void check(Fixture f){
  require(Native950SmithingBoosts.drifted().isEmpty(),"Smithing boost ids drifted from their cache names: "+Native950SmithingBoosts.drifted());
  f.level(Skills.SMITHING,110);f.level(Skills.FIREMAKING,110);
  double before=f.xp(Skills.SMITHING);f.p.getSkills().addXp(Skills.SMITHING,100);rate=(f.xp(Skills.SMITHING)-before)/100;require(rate>0,"No XP rate");
  WorldObject anvil=f.station(113262),forge=f.station(113259),furnace=f.station(113261);
  metalBankRows(f,anvil);unfinished(f,anvil,forge);doubleBars(f,furnace);ring(f,furnace);equipment(f,anvil,forge);blastFurnace(f);
 }
 /** Smithing "Upgrading smithed equipment": elder rune platebody + 5 = platebody + 4 and 80 elder rune bars, 8,000 progress, 80,000 XP. */
 private static void metalBankRows(Fixture f,WorldObject anvil){
  require(Native950Smithing.ROW_COUNT==896+23+7+2+43&&Native950Smithing.recipes().size()==896+23+7+2+43, // SKILLS15 smithing: +43 special rows
  "Roster must be 702+170+24 rows (+23 masterwork,7 bow and2 armour rows)");
  Native950Production.Recipe plate=smith(45742);
  require(plate.level==90&&plate.xp==80000&&f.input(plate,44844)==80&&f.input(plate,45737)==1,"Elder rune platebody + 5 row (wiki: 80 bars, 80,000 XP)");
  require(smith(57429).xp==89600&&f.input(smith(57429),57435)==64,"Primal 2h sword + 5 row (64 bars)");
  require(smith(46455).xp==20000&&f.input(smith(46455),44840)==40,"Necronium platebody + 4 row (wiki: 40 bars, 20,000 XP)");
  f.clear();f.beside(anvil);f.give(45737,1);f.give(2347,1);Native950MetalBank.credit(f.p,44844,85);
  require(Native950Smithing.choices(f.p,anvil).stream().anyMatch(c->c.recipe()==plate),"Metal-bank row not offered at the anvil");
  double xp=f.xp(Skills.SMITHING);
  require(Native950Smithing.startStation(f.p,anvil,plate,1),"Anvil refused the metal-bank row");
  require(Native950MetalBank.amount(f.p,44844)==5&&f.amount(45737)==0&&f.amount(Native950SmithingUnfinished.ID)==1,"Begin Project must debit exactly 80 bars from the metal bank");
  f.work(6000);
  require(f.amount(45742)==1&&f.amount(Native950SmithingUnfinished.ID)==0,"Elder rune platebody + 5 not made");
  require(near(f.xp(Skills.SMITHING)-xp,80000*rate),"Elder rune platebody + 5 must pay exactly 80,000 XP, got "+(f.xp(Skills.SMITHING)-xp));
  System.out.println("PASS: +4/+5 metal-bank rows admitted (24); elder rune platebody + 5 debits 80 banked bars and pays 80,000 XP");
 }
 /** Unfinished smithing item: materials consumed at Begin Project, XP per strike, first item worked, survives save/load. */
 private static void unfinished(Fixture f,WorldObject anvil,WorldObject forge){
  Native950Production.Recipe plate=smith(45543);require(plate.xp==1200&&f.input(plate,2363)==5,"Rune platebody row (wiki: 5 bars, 1,200 XP)");
  f.clear();f.beside(anvil);f.give(2363,10);f.give(2347,1);double xp=f.xp(Skills.SMITHING);
  require(Native950Smithing.startStation(f.p,anvil,plate,2),"Rune platebody start");
  require(f.amount(2363)==0&&f.amount(Native950SmithingUnfinished.ID)==2,"Two outputs must be two unfinished items and consume all ten bars");
  f.run(2);Native950SmithingProject first=Native950SmithingProject.of(f.p);
  require(first.slot()==0&&first.progress()==22,"The first unfinished item must take the strike (22 progress at high heat, base 11)");
  // XP per strike, proportional to progress: 1,200 x 22 / 3,000 = 8.8.
  require(near(f.xp(Skills.SMITHING)-xp,8.8*rate),"First strike must pay 8.8 XP, got "+(f.xp(Skills.SMITHING)-xp));
  f.run(40);f.p.getActionManager().forceStop();
  Native950SmithingProject mid=Native950SmithingProject.of(f.p);int progress=mid.progress(),heat=mid.heat();double paid=f.xp(Skills.SMITHING)-xp;
  require(progress>22&&progress<3000,"Mid-project state");
  String examine=Native950SmithingUnfinished.examine(f.p,f.p.getInventory().getItem(mid.slot()));
  require(examine.startsWith("An unfinished rune platebody. Heat: "+heat+"/")&&examine.contains("Progress: "+progress+"/3000"),"Examine text "+examine);
  // Log out and back in: RAM save codec round trip of the containers, then a fresh backpack restored from it.
  f.relog();
  Native950SmithingProject back=Native950SmithingProject.of(f.p);
  require(back!=null&&back.progress()==progress&&back.heat()==heat&&f.amount(Native950SmithingUnfinished.ID)==2,"Unfinished items must survive the save round trip ("+(back==null?"none":back.progress()+"/"+back.heat())+")");
  f.beside(anvil);require(Native950Smithing.resumeProject(f.p,anvil),"Anvil did not resume the restored item");
  f.work(4000);
  require(f.amount(45543)==2&&f.amount(Native950SmithingUnfinished.ID)==0,"Both platebodies must be finished one after the other: "+f.amount(45543)+" made, "+f.amount(Native950SmithingUnfinished.ID)+" left, "+(Native950SmithingProject.of(f.p)==null?"":Native950SmithingProject.of(f.p).progress()+"")+" msgs "+f.messages);
  require(near(f.xp(Skills.SMITHING)-xp,2400*rate),"Two rune platebodies across a relog must pay exactly 2,400 XP, got "+(f.xp(Skills.SMITHING)-xp)+" (paid before relog "+paid+")");
  // Forge Begin Project: full heat, the materials are consumed at once, then the item can be banked.
  f.clear();f.beside(forge);f.give(2363,5);f.give(2347,1);
  require(Native950Smithing.startStation(f.p,forge,plate,1)&&f.amount(2363)==0&&Native950SmithingProject.of(f.p).heat()==Native950SmithingProject.of(f.p).maximumHeat(),"Forge must begin a full-heat item");
  Item held=f.p.getInventory().getItem(Native950SmithingProject.of(f.p).slot());Native950ItemState state=Native950ItemState.capture(held);
  require(!state.isEmpty()&&Native950SmithingUnfinished.marked(state.materialize(Native950SmithingUnfinished.ID,1)),"Unfinished item state must be a savable per-instance state");
  f.clear();
  System.out.println("PASS: Begin Project consumes bars into one 47068 per output, per-strike XP (8.8 = 1,200 x 22/3,000), first item worked, examine text, save/relog round trip, exact 2,400 XP total");
 }
 /** Smithing "Double bar chance": 10% from the milestone level, extra bar(s) to the metal bank, no extra XP. */
 private static void doubleBars(Fixture f,WorldObject furnace){
  Native950Production.Recipe rune=smelt(2363);require(rune.level==50&&rune.xp==10,"Rune bar row (wiki: level 50, 10 XP)");
  require(Native950SmithingMetals.doubleBarLevel(2363)==57&&Native950SmithingMetals.doubleBarLevel(57435)==103,"Double bar milestones (wiki 57 / 103)");
  f.level(Skills.SMITHING,57);Native950SmithingBoosts.random=new FixedRandom(99);
  require(Native950SmithingBoosts.doubleBarChance(f.p,2363)==100,"10% at the milestone");
  f.clear();f.beside(furnace);f.materials(rune,1);double xp=f.xp(Skills.SMITHING);
  require(Native950Smelting.start(f.p,furnace,rune,1),"Furnace start");f.work(40);
  require(f.amount(2363)==1&&Native950MetalBank.amount(f.p,2363)==1,"Roll 99 < 100 must send one extra rune bar to the metal bank");
  require(near(f.xp(Skills.SMITHING)-xp,10*rate),"The extra bar gives no XP");
  require(f.sawMessage("You manage to make 1 extra bar! It has been sent to your metal bank."),"Double bar message");
  Native950SmithingBoosts.random=new FixedRandom(100);f.clear();f.materials(rune,1);require(Native950Smelting.start(f.p,furnace,rune,1),"Furnace restart");f.work(40);
  require(f.amount(2363)==1&&Native950MetalBank.amount(f.p,2363)==0,"Roll 100 must not double");
  f.level(Skills.SMITHING,56);Native950SmithingBoosts.random=new FixedRandom(0);require(Native950SmithingBoosts.doubleBarChance(f.p,2363)==0,"No chance below the milestone");
  require(Native950SmithingBoosts.doubleBarChance(f.p,2355)==0,"Silver has no double bar (wiki N/A)");
  f.level(Skills.SMITHING,103);Native950SmithingBoosts.random=new FixedRandom(0);
  Native950Production.Recipe primal=smelt(57435);f.clear();f.materials(primal,1);require(Native950Smelting.start(f.p,furnace,primal,1),"Primal start");f.work(40);
  require(f.amount(57435)==5&&Native950MetalBank.amount(f.p,57435)==5,"Primal double bar must send five extra bars");
  require(f.sawMessage("You manage to make 5 extra bars! They've been sent to your metal bank."),"Primal double bar message");
  // Modified blacksmith's helmet +1%, Varrock armour 3 +2% on rune.
  f.clear();f.level(Skills.SMITHING,57);f.wear(Equipment.SLOT_HAT,32280);f.wear(Equipment.SLOT_CHEST,11758);
  require(Native950SmithingBoosts.doubleBarChance(f.p,2363)==100+10+20,"Helmet +1% and Varrock armour 3 +2% on rune");
  require(Native950SmithingBoosts.doubleBarChance(f.p,44844)==10,"Varrock armour 3 does not cover elder rune (below 92 only the helmet counts)");
  f.unwear();Native950SmithingBoosts.random=new Random(7);f.level(Skills.SMITHING,110);
  System.out.println("PASS: double bar chance 10% at 57 (rune) / 103 (primal x5) to the metal bank with the wiki messages, no XP, helmet +1%, Varrock armour tiers");
 }
 /** Ring of forging: one iron ore per iron bar, 140 account charges, then the ring disintegrates. */
 private static void ring(Fixture f,WorldObject furnace){
  Native950Production.Recipe iron=smelt(2351);require(f.input(iron,440)==2&&iron.xp==2,"Iron bar row (wiki: 2 iron ore, 2 XP)");
  Native950SmithingBoosts.random=new FixedRandom(999);f.clear();f.beside(furnace);f.give(440,1);f.wear(Equipment.SLOT_RING,2568);
  require(Native950Smelting.start(f.p,furnace,iron,1),"Ring smelt start");f.work(40);
  require(f.amount(2351)==1&&f.amount(440)==0&&Native950SmithingBoosts.ringCharges(f.p)==1,"Ring of forging must smelt an iron bar from one ore and use one charge");
  Native950FeatureState.put(f.p,Native950SmithingBoosts.TAG,new byte[]{1,(byte)139});f.give(440,1);
  require(Native950Smelting.start(f.p,furnace,iron,1),"Last-charge start");f.work(40);
  require(f.amount(2351)==2&&f.p.getEquipment().getItem(Equipment.SLOT_RING)==null&&Native950SmithingBoosts.ringCharges(f.p)==0,"The 140th bar must disintegrate the ring and reset the account counter");
  require(!Native950SmithingBoosts.validSaved(new byte[]{1,(byte)140})&&Native950SmithingBoosts.validSaved(new byte[]{1,5}),"Tag 145 validation");
  f.clear();f.unwear();
  System.out.println("PASS: ring of forging - 1 iron ore per bar, 140 account-wide charges (tag 145), disintegrates on the last");
 }
 /** Blacksmith's outfit +6%, smelting gauntlets deposit, Smithing cape +5 base progress, autoheater 30% for 5 coal. */
 private static void equipment(Fixture f,WorldObject anvil,WorldObject forge){
  for(int[] w:new int[][]{{Equipment.SLOT_HAT,25195},{Equipment.SLOT_CHEST,25196},{Equipment.SLOT_LEGS,25197},{Equipment.SLOT_FEET,25198},{Equipment.SLOT_HANDS,25199}})f.wear(w[0],w[1]);
  require(Native950SmithingBoosts.outfitPercent(f.p)==6,"Full blacksmith's outfit is 6%");
  f.wear(Equipment.SLOT_HANDS,776);require(Native950SmithingBoosts.outfitPercent(f.p)==6&&Native950SmithingBoosts.depositsBars(f.p),"Smelting gauntlets count as the gloves and deposit bars");
  Native950Production.Recipe dagger=smith(1205);f.clear();f.beside(anvil);f.give(2349,2);f.give(2347,1);double xp=f.xp(Skills.SMITHING);
  require(Native950Smithing.startStation(f.p,anvil,dagger,1),"Outfit dagger");f.work(400);
  require(f.amount(1205)==1&&near(f.xp(Skills.SMITHING)-xp,dagger.xp*1.06*rate),"Outfit must add exactly 6% to the dagger's "+dagger.xp+" XP, got "+(f.xp(Skills.SMITHING)-xp));
  Native950Production.Recipe bronze=smelt(2349);f.clear();f.beside(anvil);f.materials(bronze,1);
  WorldObject furnace=f.station(113261);Native950SmithingBoosts.random=new FixedRandom(999);
  require(Native950Smelting.start(f.p,furnace,bronze,1),"Gauntlet smelt");f.work(40);
  require(f.amount(2349)==0&&Native950MetalBank.amount(f.p,2349)==1,"Smelting gauntlets must deposit the bar into the metal bank");
  f.unwear();
  // Smithing cape: reheating arms "+5 base progress" for the next strike (bronze at 110: (11 + 5) x 2 = 32).
  f.clear();f.beside(forge);f.give(2349,2);f.give(2347,1);f.wear(Equipment.SLOT_CAPE,9795);
  require(Native950Smithing.startStation(f.p,forge,dagger,1),"Cape forge begin");Native950SmithingProject p=Native950SmithingProject.of(f.p);p.heat=p.maximumHeat/2;p.save(f.p);
  require(Native950Smithing.reheat(f.p,forge),"Cape reheat");f.work(20);require(Native950SmithingUnfinished.capeBonus(f.p.getInventory().getItem(p.slot())),"Reheat with the cape must arm the perk");
  f.beside(anvil);require(Native950Smithing.resumeProject(f.p,anvil),"Cape resume");f.run(2);
  require(Native950SmithingProject.of(f.p).progress()==32&&!Native950SmithingUnfinished.capeBonus(f.p.getInventory().getItem(p.slot())),"Cape strike must be (11+5) x 2 = 32 once");
  f.run(2);require(Native950SmithingProject.of(f.p).progress()==54,"The following strike is back to 22");
  f.p.getActionManager().forceStop();f.unwear();
  // Autoheater: at 0% heat, 5 coal from the metal bank sets the heat back to 30%.
  f.clear();f.beside(anvil);f.give(2349,2);f.give(2347,1);f.give(47069,1);Native950MetalBank.credit(f.p,453,7);
  require(Native950Smithing.startStation(f.p,anvil,dagger,1),"Autoheater start");f.p.getActionManager().forceStop();
  p=Native950SmithingProject.of(f.p);p.heat=10;p.save(f.p);require(Native950Smithing.resumeProject(f.p,anvil),"Autoheater resume");f.run(2);
  p=Native950SmithingProject.of(f.p);require(p.heat()==p.maximumHeat()*30/100&&Native950MetalBank.amount(f.p,453)==2,"Autoheater must refill 30% heat for 5 coal, heat "+p.heat()+"/"+p.maximumHeat());
  f.p.getActionManager().forceStop();f.clear();
  System.out.println("PASS: blacksmith's outfit +6% (gauntlets count), smelting gauntlets deposit to the metal bank, Smithing cape +5 base progress after reheating, autoheater 30% for 5 coal");
 }
 /** Blast Furnace on the real Keldagrim objects: no coal, 17.5/30/37.5/50 XP per bar, fee, cooling, red zone. */
 private static void blastFurnace(Fixture f){
  require(Native950BlastFurnace.verified(),"Blast Furnace cache bindings");
  Native950BlastFurnace.rng=new FixedRandom(999); // SKILLS11P2: no random belt/pipe breakage in this scenario
  WorldObject belt=f.mapObject(9100,1943,4967),pedals=f.mapObject(9097,1947,4966),coke=f.mapObject(9088,1950,4964),stove=f.mapObject(9085,1948,4963),
   pump=f.mapObject(9090,1950,4961),sink=f.mapObject(9143,1942,4956),dispenser=f.mapObject(9092,1940,4963);
  f.clear();f.level(Skills.SMITHING,60);f.level(Skills.AGILITY,30);f.level(Skills.FIREMAKING,30);f.level(Skills.STRENGTH,30);
  f.give(451,5);f.give(952,12);f.give(1925,1);double xp=f.xp(Skills.SMITHING);
  f.beside(belt);require(Native950BlastFurnace.accepts(f.p,belt,1),"Belt option");Native950BlastFurnace.use(f.p,belt,1);
  require(f.amount(451)==0&&Native950BlastFurnace.state(f.p).belt.get(2363)==5,"Put-ore-on must load 5 runite ore without any coal");
  f.beside(pedals);Native950BlastFurnace.use(f.p,pedals,1);f.work(20);require(Native950BlastFurnace.state(f.p).pot.get(2363)==5&&Native950BlastFurnace.state(f.p).belt.isEmpty(),"Pedals must move the ore into the pot");
  f.beside(coke);Native950BlastFurnace.use(f.p,coke,1);require(f.amount(6448)==12,"Coke collected with each spade");
  f.beside(stove);Native950BlastFurnace.use(f.p,stove,1);require(Native950BlastFurnace.FURNACE.coke==12&&f.amount(952)==12,"Stove refuelled with 12 spadefuls"); /* SKILLS15 smithing: the stove is the shared furnace (team play) */
  f.beside(pump);Native950BlastFurnace.use(f.p,pump,1);f.work(40);
  require(Native950BlastFurnace.state(f.p).dispenser.get(2363)==5&&Native950BlastFurnace.state(f.p).dispenserState==Native950BlastFurnace.POURING,"Pumping to green must pour 5 rune bars (the dispenser pours first)"); /* SKILLS15 smithing: the cache's pouring form 9094 (varbit 3622 = 1, loc animation 2440) precedes the hot form; the old instant-HOT pin skipped it */
  for(int i=0;i<=Native950BlastFurnace.POUR_TICKS;i++){f.run(1);com.rs.game.tasks.WorldTasksManager.processTasks();} /* this fixture's run() ticks the player only; the pour is a WorldTask */
  require(Native950BlastFurnace.state(f.p).dispenserState==Native950BlastFurnace.HOT,"The poured bars sit hot after "+Native950BlastFurnace.POUR_TICKS+" ticks");
  require(near(f.xp(Skills.SMITHING)-xp,5*50*rate),"Blast Furnace rune bars must give 50 XP each, got "+(f.xp(Skills.SMITHING)-xp));
  require(Native950BlastFurnace.matches(dispenser,9095,f.p)&&!Native950BlastFurnace.matches(dispenser,9093,f.p),"Dispenser multiloc must draw the Cool form");
  f.beside(dispenser);Native950BlastFurnace.use(f.p,dispenser,1);require(Native950BlastFurnace.state(f.p).dispenserState==Native950BlastFurnace.HOT,"Hot bars cooled without water");
  f.beside(sink);Native950BlastFurnace.use(f.p,sink,1);require(f.amount(1929)==1,"Sink fills the bucket");
  f.beside(dispenser);Native950BlastFurnace.use(f.p,dispenser,1);Native950BlastFurnace.use(f.p,dispenser,1);require(Native950SmithingSkills15Ui.open(f.p)==28,"Take opens the Bar Stock interface 28");Native950BlastFurnace.take(f.p,2363,28); /* SKILLS15 smithing: Take is the retail Bar Stock interface (Take All), not a chat substitute */
  require(f.amount(2363)==5&&Native950BlastFurnace.state(f.p).dispenserState==Native950BlastFurnace.EMPTY&&f.amount(1925)==1,"Cool then Take must give the 5 bars: bars="+f.amount(2363)+" state="+Native950BlastFurnace.state(f.p).dispenserState+" buckets="+f.amount(1925)+"/"+f.amount(1929)+" free="+f.p.getInventory().getFreeSlots()+" msgs="+f.messages.subList(Math.max(0,f.messages.size()-4),f.messages.size()));
  // Red zone: pumping a hot stove with nothing to smelt burns for 20% of maximum life points.
  f.p.setHitpoints(f.p.getMaxHitpoints());int hp=f.p.getHitpoints();f.beside(pump);Native950BlastFurnace.use(f.p,pump,1);f.work(40);f.run(2);
  require(f.p.getHitpoints()<=hp-(int)(f.p.getMaxHitpoints()*0.2)+1&&f.p.getHitpoints()<hp,"Red zone must deal 20% of maximum life points ("+hp+" -> "+f.p.getHitpoints()+")");
  f.p.setHitpoints(f.p.getMaxHitpoints());
  // Fee: below 60 Smithing, 2,500 coins for ten minutes; a ring of charos (a) halves it.
  f.clear();f.level(Skills.SMITHING,55);Native950BlastFurnace.state(f.p).accessUntil=0;f.give(451,1);f.beside(belt);
  Native950BlastFurnace.use(f.p,belt,1);require(f.amount(451)==1,"Level 55 without coins must be refused");
  // SKILLS11P2: the fee is paid to the Blast Furnace Foreman (wiki "Blast Furnace Foreman"), never taken at the belt.
  f.give(995,5000);f.wear(Equipment.SLOT_RING,6465);Native950BlastFurnace.use(f.p,belt,1);require(f.amount(451)==1&&f.amount(995)==5000,"The belt must not take the fee");
  require(Native950BlastFurnace.payFee(f.p),"Foreman fee");Native950BlastFurnace.use(f.p,belt,1);
  require(f.amount(451)==0&&f.amount(995)==3750,"Ring of charos (a) must halve the fee to 1,250 coins");
  f.unwear();f.clear();f.level(Skills.SMITHING,110);Native950BlastFurnace.state(f.p).belt.clear();
  System.out.println("PASS: Blast Furnace on the Keldagrim objects - no coal, belt/pedals/coke/stove/pump/cool/take, 50 XP per rune bar, dispenser multiloc varbit 3622, red zone 20% LP, 2,500 (1,250) coin fee under 60");
 }
 private static boolean near(double a,double b){return Math.abs(a-b)<0.001;}
 private static final class FixedRandom extends Random{final int v;FixedRandom(int v){this.v=v;}@Override public int nextInt(int bound){return Math.min(v,bound-1);}}
 private static final class Fixture implements AutoCloseable{
  final int[] in={9,5,0,3},out={59,55,50,53};final Native950Isaac cipher=new Native950Isaac(out);final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
  final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player p;final List<WorldObject> objects=new ArrayList<>();final List<String> messages=new ArrayList<>();
  Fixture(){p=Player.createNative950("smith11proof",new WorldTile(3217,3258,0),channel);Native950Interactions.ensureLegacyFields(p);p.setActive(true);Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
   Map<Integer,Native950ItemCatalog.Entry> entries=new HashMap<>();
   for(Native950Production.Recipe r:Native950Smithing.recipes()){for(Item i:r.consumed())entries.put(i.getId(),Native950Smithing.itemEntry(i.getId()));for(Item i:r.produced())entries.put(i.getId(),Native950Smithing.itemEntry(i.getId()));for(int id:r.tools())entries.put(id,Native950Smithing.itemEntry(id));}
   for(Native950Production.Recipe r:Native950Smelting.recipes()){for(Item i:r.consumed())entries.putIfAbsent(i.getId(),entry(i.getId()));for(Item i:r.produced())entries.putIfAbsent(i.getId(),entry(i.getId()));}
   entries.put(Native950SmithingUnfinished.ID,Native950Smithing.itemEntry(Native950SmithingUnfinished.ID));
   for(int id:new int[]{47069,453,440,451,952,6448,1925,1929,995})entries.putIfAbsent(id,entry(id));
   for(int[] w:new int[][]{{2568,Equipment.SLOT_RING},{776,Equipment.SLOT_HANDS},{25195,Equipment.SLOT_HAT},{25196,Equipment.SLOT_CHEST},{25197,Equipment.SLOT_LEGS},{25198,Equipment.SLOT_FEET},{25199,Equipment.SLOT_HANDS},{32280,Equipment.SLOT_HAT},{11758,Equipment.SLOT_CHEST},{9795,Equipment.SLOT_CAPE},{6465,Equipment.SLOT_RING}}){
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
