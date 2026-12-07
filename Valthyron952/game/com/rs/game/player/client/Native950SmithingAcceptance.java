package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cores.CoresManager;import com.rs.game.World;import com.rs.game.WorldTile;import com.rs.game.WorldObject;
import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.Skills;import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;import com.rs.network.protocol.modern950.Native950Packets;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;import io.netty.channel.embedded.EmbeddedChannel;import io.netty.util.ReferenceCountUtil;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Paired950 anvil metadata, every admitted atomic recipe, and original engine action/collision proof. */
public final class Native950SmithingAcceptance {
 private static int ticks,frames,stats,gauges;
 public static void main(String[] a)throws Exception{
  require(a.length==1,"Usage: Native950SmithingAcceptance <950-cache>");require(NativeCacheVerification.isEnforced(),"Verification disabled");
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{Native950Smithing.verifyCacheBindings();try(Fixture f=new Fixture()){check(f);}return null;}).get(120,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS:"+Native950Smithing.ROW_COUNT+" paired950 anvil recipes, all atomic material/output/XP exchanges, ten metal-family action loops plus upgrades; "+ticks+" engine ticks, "+frames+" encrypted native frames, "+stats+" stat updates, "+gauges+" gauge updates/removals. No save/listener/authentication.");
  System.out.println("LIMIT: native menu/animation/gauge pixels remain a manual check; metal-bank rows, double bars and the save round-trip of unfinished items are proven by Native950SmithingSkills11Acceptance.");
 }
 private static Native950Production.Recipe find(int output){for(Native950Production.Recipe r:Native950Smithing.recipes())if(r.produced()[0].getId()==output)return r;throw new AssertionError("Missing product "+output);}
 private static int input(Native950Production.Recipe r,int id){for(Item i:r.consumed())if(i.getId()==id)return i.getAmount();return 0;}
 private static void check(Fixture f){
  List<Native950Production.Recipe> rows=Native950Smithing.recipes();require(rows.size()==Native950Smithing.ROW_COUNT,"Recipe count");
  require(input(find(1205),2349)==2&&find(1205).xp==30,"Old bronze dagger recipe leaked through");
  require(find(39).produced()[0].getAmount()==75&&find(39).xp==15,"Wrong current arrowhead batch");
  require(find(45543).level==50&&input(find(45543),2363)==5,"Wrong current rune platebody identity");
  require(input(find(45554),45549)==1&&input(find(45554),44844)==2,"Upgrade omitted previous product");
  // Fourth pass: primal forging, elder rune/primal armour spikes and the burial roster.
  require(find(57203).level==100&&input(find(57203),57435)==1&&find(57203).xp==1400,"Primal armoured boots row");
  require(find(57172).level==100&&input(find(57172),44797)==1&&input(find(57172),57435)==2&&find(57172).xp==2800,"Primal ore box row");
  require(find(58094).produced()[0].getAmount()==75&&find(58094).xp==700&&find(58083).produced()[0].getAmount()==50,"Primal ammunition batches");
  require(find(47071).tools().length==0&&find(47071).produced()[0].getAmount()==1000&&find(47071).level==90&&find(47071).xp==500,"Elder rune armour spikes row");
  require(find(57389).tools().length==0&&find(57389).produced()[0].getAmount()==1000,"Primal armour spikes row");
  require(find(44853).label.startsWith("Burial: ")&&input(find(44853),44850)==1&&find(44853).xp==680,"Adamant burial dagger row");
  require(find(46848).xp==1920&&input(find(46848),46845)==1,"Rune burial full helm row");
  require(find(45685).xp==32000&&input(find(45685),45680)==1,"Elder rune burial full helm row");
  require(find(45435).consumed().length==5&&find(45435).xp==4080,"Adamant burial set row");
  require(find(57437).xp==268800&&find(57437).consumed().length==5,"Primal burial set row");
  int primal=0,burial=0,sets=0;
  for(Native950Production.Recipe r:rows){if(r.level==100&&!r.label.startsWith("Burial: "))primal++;if(r.label.startsWith("Burial: ")){burial++;if(r.consumed().length==5)sets++;}}
  // SKILLS11: +10 primal metal-bank rows (+4/+5), 24 metal-bank rows in all.
  require(primal==66&&burial==113&&sets==7,"Fourth-pass roster shape "+primal+"/"+burial+"/"+sets);
  metals();
  WorldObject anvil=f.station(11497);require(Native950Smithing.accepts(anvil,1)&&!Native950Smithing.accepts(anvil,2),"Anvil cache operation mismatch");
  require(Native950Smithing.stationKind(anvil)==187&&Native950Smithing.forgeKind(anvil)==0,"Ordinary anvil station kind");
  require(!Native950Smithing.isStation(new WorldObject(3531,10,0,anvil)),"Decorative anvil accepted");
  Native950SmithingMasterwork.setFlags(f.p,Native950SmithingMasterwork.ELDER_BITS|Native950SmithingMasterwork.PRIMAL_BITS); // SKILLS11P2 smithing: Aetherium achievements for the gated masterwork rows
  for(Native950Production.Recipe r:rows){f.clear();f.level(Skills.SMITHING,110);f.materials(r,1);double xp=f.xp(Skills.SMITHING);if(Native950Smithing.row(r.produced()[0].getId()).gate==Native950SmithingSkills15.GATE&&Native950SmithingSkills15.refusal(f.p,Native950Smithing.row(r.produced()[0].getId()))!=null)continue; /* SKILLS15 smithing: quest-gated special rows (The Knight's Sword is native) are covered by Native950SmithingSkills15Acceptance */ if(Native950Smithing.row(r.produced()[0].getId()).gate>=4&&Native950Smithing.row(r.produced()[0].getId()).gate!=Native950SmithingSkills15.GATE){require(r.refusal(f.p)!=null&&!r.complete(f.p)&&f.xp(Skills.SMITHING)==xp,"New masterwork rows require their earned achievement");continue;}require(r.complete(f.p),"Atomic recipe failed "+r.label);f.verify(r,xp);require(Native950MetalBank.balances(f.p).isEmpty(),"Metal bank bars left "+r.label);f.drain();}
  System.out.println("PASS: every existing current-cache recipe exchanges its exact bars/base products for exact output, preserves hammer and awards Smithing XP; new bow rows refuse without earned Fletch Quest");
  Set<Integer> levels=new HashSet<>();List<Native950Production.Recipe> actions=new ArrayList<>();
  for(Native950Production.Recipe r:rows)if(r.level<100&&!r.label.startsWith("Burial: ")&&levels.add(r.level))actions.add(r);
  actions.add(find(45554));actions.add(find(45543));actions.add(find(57203));actions.add(find(47071));actions.add(find(57172));
  for(Native950Production.Recipe r:actions){f.clear();f.beside(anvil);f.level(Skills.SMITHING,110);f.level(Skills.FIREMAKING,110);f.materials(r,1);double xp=f.xp(Skills.SMITHING);
   require(!Native950Smithing.choices(f.p,anvil).isEmpty(),"No native selection choices");require(Native950Smithing.startStation(f.p,anvil,r,1),"Anvil refused "+r.label);
   int bound=3000;while(f.p.getActionManager().hasSkillWorking()&&bound-->0)f.run(1);require(bound>0,"Anvil did not finish "+r.label);f.verify(r,xp);
  }
  require(Native950Smithing.choices(f.p,anvil).size()==Native950SmithingAssets.CORE_ROWS+57+Native950SmithingAssets.SKILLS11_ROWS+Native950SmithingAssets.SKILLS11P2_ROWS+Native950SmithingAssets.MASTERWORK_BOW_ROWS+Native950SmithingAssets.MASTERWORK_ARMOUR_ROWS+Native950SmithingMasterwork.ANVIL_CHOICES+Native950SmithingSkills15.ANVIL_CHOICES,"Ordinary anvil roster size"); // SKILLS11P2 smithing: +23 masterwork rows, +12 instant masterwork choices // SKILLS15 smithing: +31 special rows, +13 instant rows
  heat(f,anvil);forge(f,anvil);burialStation(f,anvil);
  Native950Production.Recipe bronze=find(1205);f.clear();f.beside(anvil);f.level(Skills.SMITHING,110);f.materials(bronze,1);double xp=f.xp(Skills.SMITHING);
  // SKILLS11 (Unfinished smithing item): Begin Project consumes the bars into 47068 at once; cancelling keeps that item.
  require(Native950Smithing.startStation(f.p,anvil,bronze,1),"Cancellation setup");f.p.getActionManager().forceStop();f.run(4);
  require(f.amount(2349)==0&&f.amount(1205)==0&&f.amount(Native950SmithingUnfinished.ID)==1&&f.xp(Skills.SMITHING)==xp&&Native950SmithingProject.of(f.p).progress()==0,"Cancelled forging must keep an untouched unfinished item");
  World.removeObject(anvil);require(!Native950Smithing.resumeProject(f.p,anvil),"Removed anvil resumed");f.run(4);require(f.amount(1205)==0&&f.xp(Skills.SMITHING)==xp,"Removed anvil still produced");World.spawnObject(anvil);
  f.p.setLocation(new WorldTile(anvil.getX()+8,anvil.getY()+8,0));require(!Native950Smithing.resumeProject(f.p,anvil)&&!Native950Smithing.startStation(f.p,anvil,bronze,1),"Remote anvil started");f.beside(anvil);
  require(Native950Smithing.resumeProject(f.p,anvil),"Movement setup");f.run(2);int moved=Native950SmithingProject.of(f.p).progress();require(moved>0,"Resume did not strike");
  f.p.setLocation(new WorldTile(anvil.getX()+8,anvil.getY()+8,0));f.run(4);require(f.amount(1205)==0&&Native950SmithingProject.of(f.p).progress()==moved,"Walked-away forge kept striking");
  f.beside(anvil);f.clear();f.level(Skills.SMITHING,1);f.materials(find(45549),1);require(!Native950Smithing.startStation(f.p,anvil,find(45549),1)&&f.amount(Native950SmithingUnfinished.ID)==0,"Level1 forged elder rune");
  // The tool belt milestone supplies hammer 2347, so a tool-less scenario must empty the belt row too.
  f.clear();f.level(Skills.SMITHING,110);f.materials(bronze,1);f.p.getInventory().items.set(f.p.getInventory().items.lookupSlot(2347),null);
  require(Native950Smithing.startStation(f.p,anvil,bronze,1),"Tool belt hammer was not accepted without a backpack hammer");f.p.getActionManager().forceStop();
  f.clear();f.materials(bronze,1);f.p.getInventory().items.set(f.p.getInventory().items.lookupSlot(2347),null);
  Native950Toolbelt.state(f.p).remove(2347);require(!Native950Toolbelt.has(f.p,2347),"Tool belt hammer not cleared for the tool-less check");
  require(!Native950Smithing.startStation(f.p,anvil,bronze,1)&&f.amount(2349)==2,"Missing hammer accepted");
  Native950Toolbelt.state(f.p).put(2347,2347);require(Native950Toolbelt.has(f.p,2347),"Tool belt hammer not restored");
  require(gauges>0&&stats>0,"Native gauges or XP updates absent");System.out.println("PASS: real anvil collision/options, original action cadence and heat/work, movement/removal/cancellation/level/tool guards");
 }
 /** Pure milestone/formula table from smithing-metals-950.tsv (RS3 wiki Heat and Smithing). */
 private static void metals(){
  require(Native950SmithingMetals.all().size()==11,"Eleven core metals");
  require(Native950SmithingMetals.forBar(2349).level==1&&Native950SmithingMetals.forBar(57435).level==100,"Metal levels");
  require(Native950SmithingMetals.unbonusedHeatCap(1,1)==306&&Native950SmithingMetals.unbonusedHeatCap(99,99)==894
    &&Native950SmithingMetals.unbonusedHeatCap(110,110)==960,"Un-bonused heat cap 300+3S+3F");
  require(Native950SmithingMetals.maximumHeat(44844,110,110)==1060,"Elder rune cap at 110/110 must be 1060");
  require(Native950SmithingMetals.materialBonus(2349,3)==0&&Native950SmithingMetals.materialBonus(2349,4)==50
    &&Native950SmithingMetals.materialBonus(2349,110)==50,"Bronze has no +100 heat tier");
  require(Native950SmithingMetals.materialBonus(2351,10)==0&&Native950SmithingMetals.materialBonus(2351,11)==50
    &&Native950SmithingMetals.materialBonus(2351,15)==100,"Iron heat bonus milestones");
  require(Native950SmithingMetals.baseProgress(2349,7)==10&&Native950SmithingMetals.baseProgress(2349,8)==11
    &&Native950SmithingMetals.baseProgress(44844,98)==10&&Native950SmithingMetals.baseProgress(44844,99)==11,"Extra base progress milestones");
  require(Native950SmithingMetals.progressPerStrike(2349,1,900,900)==20&&Native950SmithingMetals.progressPerStrike(2349,1,600,900)==20
    &&Native950SmithingMetals.progressPerStrike(2349,1,599,900)==16&&Native950SmithingMetals.progressPerStrike(2349,1,300,900)==16
    &&Native950SmithingMetals.progressPerStrike(2349,1,299,900)==13&&Native950SmithingMetals.progressPerStrike(2349,1,1,900)==13
    &&Native950SmithingMetals.progressPerStrike(2349,1,0,900)==10,"Progress multipliers on thirds of the un-bonused cap");
  require(Native950SmithingMetals.progressPerStrike(2349,1,1000,900)==20,"A boosted cap keeps the same absolute thresholds");
  require(Native950SmithingMetals.basicHeatPerTick(110,110)==160&&Native950SmithingMetals.basicHeatPerTick(1,1)==51,"Heat per tick formula");
  require(Native950SmithingMetals.basicHeatPerTick(99,99)*6==Native950SmithingMetals.unbonusedHeatCap(99,99),"Six ticks must refill the un-bonused cap");
  require(Native950SmithingMetals.reheatTicks(2349,1)==6&&Native950SmithingMetals.reheatTicks(2349,3)==4&&Native950SmithingMetals.reheatTicks(2349,7)==2,"Bronze reheat milestones");
  require(!Native950SmithingMetals.startsAtFullHeat(2349,5)&&Native950SmithingMetals.startsAtFullHeat(2349,6),"Bronze creation at full heat at level 6");
  require(!Native950SmithingMetals.startsAtFullHeat(44844,97)&&Native950SmithingMetals.startsAtFullHeat(44844,98),"Elder rune creation at full heat at level 98");
  require(Native950SmithingMetals.doubleBarLevel(2349)==9&&Native950SmithingMetals.doubleBarLevel(57435)==103,"Double bar milestones");
  System.out.println("PASS: per-metal heat/progress/smelting milestone table matches the wiki Heat and Smithing tables");
 }
 /** Retail heat cadence: cold or full start, 10 heat per strike, base 10/11 progress on 2-tick strikes. */
 private static void heat(Fixture f,WorldObject anvil){
  Native950Production.Recipe bronze=find(1205);
  f.clear();f.beside(anvil);f.level(Skills.SMITHING,1);f.level(Skills.FIREMAKING,1);f.materials(bronze,1);
  require(Native950Smithing.startStation(f.p,anvil,bronze,1),"Cold bronze start refused");
  Native950SmithingProject project=Native950SmithingProject.of(f.p);
  require(project!=null&&project.heat()==0&&project.maximumHeat()==306&&project.required()==200,"Level 1 bronze must begin cold at a 306 cap");
  f.run(2);project=Native950SmithingProject.of(f.p);require(project.progress()==10,"Cold strike must grant base 10 progress, got "+project.progress());
  int ticks=2;while(f.p.getActionManager().hasSkillWorking()&&ticks<200){f.run(1);ticks++;}
  require(f.amount(1205)==1&&ticks==40,"Cold bronze dagger must take 20 strikes over 40 ticks, took "+ticks);
  f.clear();f.beside(anvil);f.level(Skills.SMITHING,6);f.materials(bronze,1);
  require(Native950Smithing.startStation(f.p,anvil,bronze,1),"Full-heat bronze start refused");
  project=Native950SmithingProject.of(f.p);
  require(project.heat()==project.maximumHeat()&&project.maximumHeat()==371,"Level 6 bronze must begin at a full 371 cap, got "+project.maximumHeat());
  f.run(2);project=Native950SmithingProject.of(f.p);require(project.progress()==20&&project.heat()==361,"High heat must double base progress and cost 10 heat, got "+project.progress()+"/"+project.heat());
  ticks=2;while(f.p.getActionManager().hasSkillWorking()&&ticks<200){f.run(1);ticks++;}
  require(f.amount(1205)==1&&ticks==20,"Full-heat bronze dagger must take 10 strikes over 20 ticks, took "+ticks);
  f.clear();f.beside(anvil);f.level(Skills.SMITHING,110);f.level(Skills.FIREMAKING,110);f.materials(bronze,1);
  require(Native950Smithing.startStation(f.p,anvil,bronze,1),"Max-level bronze start refused");
  project=Native950SmithingProject.of(f.p);require(project.maximumHeat()==1010,"Bronze cap at 110/110 is 960+50, got "+project.maximumHeat());
  f.run(2);require(Native950SmithingProject.of(f.p).progress()==22,"Base 11 progress past the metal's extra-progress level");
  f.p.getActionManager().forceStop();
  System.out.println("PASS: retail initial heat, 10-heat strikes, x2/x1.6/x1.3/x1 multipliers and the +1 base progress milestone");
 }
 /** Forge objects: Heat reheats the live project in 6/4/2 ticks and Begin Project starts one at full heat. */
 private static void forge(Fixture f,WorldObject anvil){
  WorldObject forge=f.station(113259);
  require(Native950Smithing.isForge(forge)&&Native950Smithing.forgeKind(forge)==187&&Native950Smithing.stationKind(forge)==0,"Forge 113259 not admitted");
  require(Native950Smithing.isHeatOption(forge,1)&&Native950Smithing.accepts(forge,1)&&Native950Smithing.accepts(forge,4),"Forge Heat/Open smithing interface options");
  Native950Production.Recipe bronze=find(1205);
  f.clear();f.beside(forge);f.level(Skills.SMITHING,1);f.level(Skills.FIREMAKING,1);f.materials(bronze,1);
  require(!Native950Smithing.reheat(f.p,forge),"Reheat without a project");
  require(Native950Smithing.startStation(f.p,forge,bronze,1),"Begin Project at a forge refused");
  Native950SmithingProject project=Native950SmithingProject.of(f.p);
  require(project!=null&&project.heat()==project.maximumHeat()&&!f.p.getActionManager().hasSkillWorking(),"A forge must hand over a full-heat project without forging");
  f.beside(anvil);require(Native950Smithing.resumeProject(f.p,anvil),"Anvil did not resume the forge project");
  f.run(2);require(Native950SmithingProject.of(f.p).progress()==20,"Resumed forge project lost its heat");
  f.p.getActionManager().forceStop();
  int carried=Native950SmithingProject.of(f.p).progress();
  f.beside(forge);project=Native950SmithingProject.of(f.p);project.heat=0;project.save(f.p);
  require(Native950Smithing.reheat(f.p,forge),"Forge refused to heat the project");
  int ticks=0;while(f.p.getActionManager().hasSkillWorking()&&ticks<40){f.run(1);ticks++;}
  project=Native950SmithingProject.of(f.p);
  require(project.heat()==project.maximumHeat()&&ticks==6,"Reheat at level 1 must take six ticks, took "+ticks);
  require(project.progress()==carried,"Reheating must not change progress");
  f.level(Skills.SMITHING,3);project=Native950SmithingProject.of(f.p);project.heat=0;project.save(f.p);
  require(Native950Smithing.reheat(f.p,forge),"Forge refused the 33% faster reheat");
  ticks=0;while(f.p.getActionManager().hasSkillWorking()&&ticks<40){f.run(1);ticks++;}
  require(ticks==4,"Reheat at the 33% milestone must take four ticks, took "+ticks);
  f.level(Skills.SMITHING,7);project=Native950SmithingProject.of(f.p);project.heat=0;project.save(f.p);
  require(Native950Smithing.reheat(f.p,forge),"Forge refused the 66% faster reheat");
  ticks=0;while(f.p.getActionManager().hasSkillWorking()&&ticks<40){f.run(1);ticks++;}
  require(ticks==2,"Reheat at the 66% milestone must take two ticks, took "+ticks);
  f.beside(anvil);require(Native950Smithing.resumeProject(f.p,anvil),"Anvil did not resume after reheating");
  int bound=400;while(f.p.getActionManager().hasSkillWorking()&&bound-->0)f.run(1);
  require(f.amount(1205)==1&&f.amount(2349)==0&&Native950SmithingProject.of(f.p)==null,"Walking anvil->forge->anvil did not finish the dagger");
  f.clear();
  System.out.println("PASS: forge Heat reheats a live project in 6/4/2 ticks, Begin Project at a forge starts at full heat and an anvil resumes it");
 }
 /** Burial anvils serve only the burial roster and their products are taken away for burial. */
 private static void burialStation(Fixture f,WorldObject anvil){
  WorldObject burialAnvil=f.station(113268);
  require(Native950Smithing.stationKind(burialAnvil)==188&&Native950Smithing.accepts(burialAnvil,1),"Burial anvil not admitted");
  f.clear();f.beside(burialAnvil);f.level(Skills.SMITHING,110);f.level(Skills.FIREMAKING,110);
  require(Native950Smithing.choices(f.p,burialAnvil).size()==113,"Burial anvil roster size");
  Native950Production.Recipe dagger=find(1205),burialDagger=find(44853);
  f.materials(dagger,1);require(!Native950Smithing.startStation(f.p,burialAnvil,dagger,1),"Ordinary row accepted at a burial anvil");
  f.clear();f.materials(burialDagger,1);f.beside(anvil);require(!Native950Smithing.startStation(f.p,anvil,burialDagger,1),"Burial row accepted at an ordinary anvil");
  f.beside(burialAnvil);double xp=f.xp(Skills.SMITHING);
  require(Native950Smithing.startStation(f.p,burialAnvil,burialDagger,1),"Burial anvil refused its own row");
  int bound=600;while(f.p.getActionManager().hasSkillWorking()&&bound-->0)f.run(1);
  require(bound>0&&f.amount(44850)==0&&f.amount(44853)==0,"Burial dagger must consume the +2 dagger and leave no item");
  double rate=(f.xp(Skills.SMITHING)-xp)/680.0;require(rate>0,"Burial dagger XP");
  Native950Production.Recipe set=find(45435);f.clear();f.materials(set,1);xp=f.xp(Skills.SMITHING);
  require(Native950Smithing.startStation(f.p,burialAnvil,set,1),"Burial anvil refused the adamant set");
  bound=1200;while(f.p.getActionManager().hasSkillWorking()&&bound-->0)f.run(1);
  require(bound>0&&f.amount(45435)==0,"Burial set must leave no item");
  double earned=f.xp(Skills.SMITHING)-xp;
  // Burial equipment: a set gives "an additional 5% experience" over param 2697's plain sum of its five pieces.
  require(Math.abs(earned-4080*1.05*rate)<0.01,"Burial sets must include the wiki's +5% set bonus, got "+earned+" against "+4080*1.05*rate);
  f.clear();
  System.out.println("PASS: burial anvil station gating, burial item destruction, burial XP and the +5% burial set bonus");
 }
 private static final class Fixture implements AutoCloseable{
  final int[] in={9,5,0,3},out={59,55,50,53};final Native950Isaac cipher=new Native950Isaac(out);final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(in),new Native950Isaac(out),Thread.currentThread());
  final EmbeddedChannel channel=new EmbeddedChannel(transport);final Player p;final List<WorldObject> objects=new ArrayList<>();
  Fixture(){p=Player.createNative950("smith-proof",new WorldTile(3217,3258,0),channel);p.setActive(true);Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
   Map<Integer,Native950ItemCatalog.Entry> entries=new HashMap<>();for(Native950Production.Recipe r:Native950Smithing.recipes()){for(Item i:r.consumed())entries.put(i.getId(),Native950Smithing.itemEntry(i.getId()));for(Item i:r.produced())entries.put(i.getId(),Native950Smithing.itemEntry(i.getId()));for(int id:r.tools())entries.put(id,Native950Smithing.itemEntry(id));}entries.put(Native950SmithingUnfinished.ID,Native950Smithing.itemEntry(Native950SmithingUnfinished.ID));
   Native950Skilling.attach(p,new Native950Containers(p,new Native950ItemCatalog(new ArrayList<>(entries.values()))));clear();p.resetMasks();drain();
  }
  WorldObject station(int id){
   for(int y=3255;y<3290;y++)for(int x=3205;x<3250;x++){
    WorldObject o=new WorldObject(id,10,0,x,y,0);boolean clear=true;
    for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++)if(!World.isFloorFree(0,x+dx,y+dy,1))clear=false;
    if(!clear)continue;World.spawnObject(o);objects.add(o);beside(o);return o;
   }throw new AssertionError("Cannot place station "+id);
  }
  void beside(WorldObject o){p.resetWalkSteps();for(int dx=-1;dx<=o.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=o.getDefinitions().sizeY;dy++){if(!World.isFloorFree(0,o.getX()+dx,o.getY()+dy,1))continue;p.setLocation(new WorldTile(o.getX()+dx,o.getY()+dy,0));World.updateEntityRegion(p);p.resetMasks();if(Native950Mining.current(o)&&Native950Mining.inReach(p,o))return;}throw new AssertionError("Station adjacency "+o.getId()+" current="+Native950Mining.current(o));}
  void level(int skill,int n){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,n));p.getSkills().setLevelWithoutRefresh(skill,n);}
  double xp(int skill){return p.getSkills().getXp(skill);}
  void clear(){p.getActionManager().forceStop();p.resetWalkSteps();p.resetMasks();for(int i=0;i<28;i++)p.getInventory().items.set(i,null);Native950FeatureState.put(p,Native950MetalBank.TAG,null);}
  int amount(int id){return p.getInventory().items.getNumberOf(id);}
  void give(int id,int n){require(Native950Skilling.giveItem(p,id,n),"Cannot provide "+id+"x"+n);}
  // SKILLS11: the metal-bank rows need up to 80 bars; bars beyond a backpack's worth go into the metal bank.
  void materials(Native950Production.Recipe r,int n){for(Item i:r.consumed()){if(i.getAmount()*n>20&&Native950MetalBank.material(i.getId()))require(Native950MetalBank.credit(p,i.getId(),i.getAmount()*n),"Cannot bank "+i.getId());else give(i.getId(),i.getAmount()*n);}for(int tool:r.tools())if(amount(tool)==0)give(tool,1);}
  void run(int n){for(int i=0;i<n;i++){ticks++;p.processEntity();p.processEntityUpdate();if(!p.getNextHitBars().isEmpty()){Native950Hitbars.Result bars=Native950Hitbars.fromRunningCache(p);require(bars.refusals()==0,"Smithing gauge refused");gauges+=bars.playerBars().size();}channel.write(Native950Packets.tickEnd());drain();p.resetMasks();}}
  void verify(Native950Production.Recipe r,double xp){require(amount(r.produced()[0].getId())==r.produced()[0].getAmount(),"Output quantity "+r.label);for(Item i:r.consumed())require(amount(i.getId())==0,"Unconsumed material "+r.label+":"+i.getId());for(int tool:r.tools())require(amount(tool)==1,"Lost tool "+r.label);require(r.xp==0?this.xp(r.skill)==xp:this.xp(r.skill)>xp,"XP "+r.label);require(!p.getActionManager().hasSkillWorking(),"Finished recipe kept running");}
  void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try{require(message instanceof ByteBuf,"Non-byte transport");ByteBuf b=(ByteBuf)message;while(b.isReadable()){int op=(b.readUnsignedByte()-cipher.getAsInt())&255;if(op>=128)op=((op-128)<<8)|((b.readUnsignedByte()-cipher.getAsInt())&255);ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==op){kind=k;break;}require(kind!=null,"Unknown950 output "+op);int len=kind.size();if(len==-1)len=b.readUnsignedByte();else if(len==-2)len=b.readUnsignedShort();require(len>=0&&len<=b.readableBytes(),"Invalid950 output length");b.skipBytes(len);frames++;if(kind==ServerPacket.UPDATE_STAT)stats++;}}finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"Transport failed");}
  public void close(){p.getActionManager().forceStop();for(WorldObject o:objects)World.removeObject(o);Native950Skilling.detach(p);World.removeNative950Player(p);drain();channel.finishAndReleaseAll();}
 }
 private static void require(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
