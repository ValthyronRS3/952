package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.player.*;
import com.rs.game.player.content.agility.GnomeAgility;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.buffer.*;
import io.netty.util.ReferenceCountUtil;
import com.rs.network.modern.*;
import com.rs.network.protocol.modern950.*;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.util.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Agility acceptance: exact wiki experience for every lap the 950 client can run, the new
 * Burthorpe / advanced Gnome / advanced Barbarian / Hefin courses over their real scenery and collision
 * routes, the level gates (including Hefin's unboostable 77), the failure engine and the run-energy
 * rates. Every obstacle is entered through an encrypted client click routed by Native950Interactions.
 */
public final class Native950AgilityFourthPassAcceptance {

 static final java.util.function.DoubleSupplier ALWAYS_PASS=new java.util.function.DoubleSupplier(){public double getAsDouble(){return 0;}};
 static final java.util.function.DoubleSupplier ALWAYS_FAIL=new java.util.function.DoubleSupplier(){public double getAsDouble(){return 1;}};

 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950Agility.verifyCacheBindings();
  Native950AgilityCourses.rolls=ALWAYS_PASS;
  Native950World.getInstance().execute(()->{try(Fixture f=new Fixture()){f.check();}return null;}).get(300,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS: Gnome 130, Barbarian 350+10, Wilderness 571.4+15, Burthorpe 139.2, advanced Gnome 1773, advanced Barbarian 1930, Hefin 1200, Anachronia 28000 and Het's Oasis 2045 laps, 46 shortcut crossings, level gates, failure engine and run-energy rates");
 }

 static final class Fixture implements AutoCloseable {
  final int[] incoming={9,5,0,8},outgoing={59,55,50,58};
  final Native950Isaac clientCipher=new Native950Isaac(incoming),cipher=new Native950Isaac(outgoing);
  final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
  final EmbeddedChannel channel=new EmbeddedChannel(transport);
  final Native950EntityFrames entities=new Native950EntityFrames();
  Native950Interactions input;int frames,clicks;double rate;
  final Player p=Player.createNative950("agility4",new WorldTile(2474,3437,0),channel);

  Fixture(){p.setActive(true);p.setRunning(true);p.setRunHidden(true);Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
   Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
   input=new Native950Interactions(p,channel,new Native950Content(new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops(),bank),null,null);
   input.bootstrap();p.getAppearence().generateAppearenceData();
   for(Native950Packets.Packet packet:entities.admit(p,new Native950World.SceneConfig(p.getX(),p.getY(),0,1,7,0,0,0),Collections.singletonList(p)))channel.write(packet);
   drain();p.resetMasks();
   // The account rate is owned by Skills; measure it once so laps can be asserted against wiki base XP.
   double before=p.getSkills().getXp(Skills.AGILITY);p.getSkills().addXp(Skills.AGILITY,100);
   rate=(p.getSkills().getXp(Skills.AGILITY)-before)/100.0;require(rate>0,"Account experience rate must be positive");
  }

  WorldObject find(int id,int x,int y,int plane){
   for(WorldObject o:World.getRegion(new WorldTile(x,y,plane).getRegionId(),true).getObjects().values())
    if(o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==plane)return o;
   throw new AssertionError("Missing actual scenery "+id+" at "+x+","+y+","+plane);
  }
  void level(int level){p.getSkills().setXp(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,level));p.getSkills().set(Skills.AGILITY,level);}
  void relocate(WorldTile tile){input.walking();p.getActionManager().forceStop();p.resetWalkSteps();p.setNextWorldTile(tile);tick();tick();p.loadMapRegions();p.setClientHasLoadedMapRegion();}
  void walk(WorldTile entry){
   if(entry.matches(p))return;
   require(p.getPlane()==entry.getPlane(),"Entrance plane wrong: "+p+" -> "+entry);
   int n=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new FixedTileStrategy(entry.getX(),entry.getY()),false);
   require(n>=0&&!RouteFinder.lastIsAlternative(),"No collision approach from "+p+" to "+entry);
   int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
   for(int i=n-1;i>=0;i--)p.addWalkSteps(xs[i],ys[i],128-p.getWalkSteps().size(),true);
   for(int i=0;i<80&&(p.hasWalkSteps()||!entry.matches(p)||p.getNextWalkDirection()!=-1);i++)tick();
   tick();require(entry.matches(p),"Failed approach "+entry+" current "+p);
  }

  /** Runs one obstacle through an encrypted click and returns the experience the player actually gained. */
  double run(Native950AgilityCourses.Obstacle row){
   WorldObject object=find(row.id,row.x,row.y,row.plane);
   require(Native950Agility.handles(object,1),"Missing course binding "+row.id);
   WorldTile entry=Native950Agility.approach(p,object);
   require(entry!=null&&entry.matches(row.entry),"Wrong entrance for "+row.id+": "+entry+" expected "+row.entry);
   require(World.isFloorFree(row.end.getPlane(),row.end.getX(),row.end.getY(),1),"Blocked endpoint "+row.id+" "+row.end);
   walk(entry);
   double before=p.getSkills().getXp(Skills.AGILITY);
   click(object);
   for(int t=0;t<120&&!p.getActionManager().hasSkillWorking();t++)tick();
   require(p.getActionManager().hasSkillWorking()&&entry.matches(p),"Approach failed "+row.id+" at "+p+" expected "+entry);
   if(row.render!=-1)require(p.getAppearence().getRenderEmote()==row.render,"Incorrect render override "+row.id);
   for(int t=0;t<120&&p.getActionManager().hasSkillWorking();t++)tick();
   require(!p.getActionManager().hasSkillWorking()&&row.end.matches(p),"Movement failed "+row.id+" at "+p+" expected "+row.end);
   require(!p.isLocked()&&p.getRun(),"Cleanup failed "+row.id);
   require(p.getAppearence().getNative950WithheldBodies()==0,"Appearance withheld "+row.id);
   return p.getSkills().getXp(Skills.AGILITY)-before;
  }

  List<Native950AgilityCourses.Obstacle> rows(int course){
   List<Native950AgilityCourses.Obstacle> out=new ArrayList<>();
   for(Native950AgilityCourses.Obstacle row:Native950AgilityCourses.OBSTACLES)if(row.course==course)out.add(row);
   return out;
  }

  /**
   * One lap in table order: the first row of every lap stage plus every neutral link. Alternative
   * placements of the same obstacle (the two Burthorpe balancing-ledge objects, for example) carry the
   * same stage and are walked only once.
   */
  List<Native950AgilityCourses.Obstacle> lap(int course){
   List<Native950AgilityCourses.Obstacle> out=new ArrayList<>();Set<Integer> seen=new HashSet<>();
   for(Native950AgilityCourses.Obstacle row:rows(course))if(row.stage<0||seen.add(row.stage))out.add(row);
   return out;
  }

  void check(){
   gnome();
   liveCourses();
   burthorpe();
   advancedGnome();
   advancedBarbarian();
   hefin();
   anachronia();
   hets();
   shortcuts();
   failure();
   runEnergy();
  }

  /** Gnome Stronghold Agility Course/Obstacles: 10/10/7.5/10/7.5/10/10 plus a 65 lap bonus = 130. */
  void gnome(){
   level(1);relocate(new WorldTile(2474,3437,0));
   int[][] stages={{69526,2474,3435,0},{69383,2473,3425,0},{69508,2473,3421,1},{2312,2478,3420,2},{69507,2487,3420,2},{69384,2485,3426,0},{69378,2483,3431,0}};
   double[] expected={10,10,7.5,10,7.5,10,10+65};
   int laps=p.getLapsRan(),recorded=Native950AgilityProgress.laps(p,Native950AgilityProgress.GNOME_BASIC);
   double total=0;
   for(int step=0;step<stages.length;step++){
    int[] r=stages[step];WorldObject o=find(r[0],r[1],r[2],r[3]);
    WorldTile entry=Native950Agility.approach(p,o);walk(entry);
    double before=p.getSkills().getXp(Skills.AGILITY);
    click(o);
    for(int t=0;t<120&&!p.getActionManager().hasSkillWorking();t++)tick();
    require(p.getActionManager().hasSkillWorking(),"Gnome stage did not start "+step);
    for(int t=0;t<80&&p.getActionManager().hasSkillWorking();t++)tick();
    double gained=p.getSkills().getXp(Skills.AGILITY)-before;total+=gained;
    require(Math.abs(gained-expected[step]*rate)<1e-6,"Gnome stage "+step+" paid "+gained+" expected "+expected[step]*rate);
   }
   require(Math.abs(total-130*rate)<1e-6,"Gnome lap paid "+total+" expected "+130*rate);
   require(p.getLapsRan()==laps+1,"Gnome lap not counted");
   require(Native950AgilityProgress.laps(p,Native950AgilityProgress.GNOME_BASIC)==recorded+1,"Gnome lap not recorded per course");
   // The wiki lists only the forward direction; the reverse rope and reverse pipe are not obstacles.
   GnomeAgility.setGnomeStage(p,2);
   require(Native950Agility.complete(p,3,new WorldTile(2483,3420,2))==0,"Reverse balancing rope paid experience");
   require(GnomeAgility.getGnomeStage(p)==-1,"Reverse rope kept lap progress");
   System.out.println("PASS Gnome basic lap 130 base experience");
  }

  /** The two pre-existing courses at their corrected wiki values. */
  void liveCourses(){
   level(60);relocate(new WorldTile(2552,3561,0));Native950AgilitySkills15Acceptance.completeQuest(p,279);// SKILLS15 agility: the entrance pipe needs the native Bar Crawl miniquest
   double barbarian=0;
   for(int index:new int[]{0,2,4,5,6,7,9,10})barbarian+=run(Native950AgilityCourses.OBSTACLES.get(index));
   require(Math.abs(barbarian-360*rate)<1e-6,"Barbarian lap paid "+barbarian+" expected "+360*rate+" (350 lap + 10 entry pipe)");
   require(Native950AgilityProgress.laps(p,Native950AgilityCourses.BARBARIAN)==1,"Barbarian lap not recorded");
   relocate(new WorldTile(2998,3915,0));
   double wilderness=0;
   for(int index:new int[]{11,13,15,16,17,18})wilderness+=run(Native950AgilityCourses.OBSTACLES.get(index));
   require(Math.abs(wilderness-586.4*rate)<1e-6,"Wilderness lap paid "+wilderness+" expected "+586.4*rate+" (571.4 lap + 15 gate)");
   require(Native950AgilityProgress.laps(p,Native950AgilityCourses.WILDERNESS)==1,"Wilderness lap not recorded");
   System.out.println("PASS Barbarian 360 and Wilderness 586.4 base experience per routed lap");
  }

  /** Burthorpe Agility Course/Obstacles: seven obstacles of 9.2 plus a 74.8 lap bonus = 139.2. */
  void burthorpe(){
   level(1);relocate(new WorldTile(2922,3578,0));
   double total=0;
   for(Native950AgilityCourses.Obstacle row:lap(Native950AgilityCourses.BURTHORPE))total+=run(row);
   require(Math.abs(total-139.2*rate)<1e-6,"Burthorpe lap paid "+total+" expected "+139.2*rate);
   require(Native950AgilityProgress.laps(p,Native950AgilityCourses.BURTHORPE)==1,"Burthorpe lap not recorded");
   // Cancelling mid-obstacle must return the player to the entrance without paying anything.
   relocate(new WorldTile(2922,3578,0));
   Native950AgilityCourses.Obstacle beam=lap(Native950AgilityCourses.BURTHORPE).get(0);
   WorldObject object=find(beam.id,beam.x,beam.y,beam.plane);
   double xp=p.getSkills().getXp(Skills.AGILITY);
   require(Native950Agility.start(p,object,beam.entry),"Burthorpe restart refused");
   tick();tick();p.getActionManager().forceStop();tick();tick();
   require(beam.entry.matches(p)&&p.getSkills().getXp(Skills.AGILITY)==xp&&!p.isLocked()&&p.getRun(),"Burthorpe cancel stranded the player, paid experience or kept the lock");
   System.out.println("PASS Burthorpe lap 139.2 base experience and cancellation safety");
  }

  /** Gnome Stronghold Agility Course "Advanced course": 4 x 220 plus an 893 lap bonus. */
  void advancedGnome(){
   int course=Native950AgilityCourses.GNOME_ADVANCED;
   level(84);relocate(new WorldTile(2472,3420,2));
   Native950AgilityCourses.Obstacle tree=lap(course).get(0);
   require(!Native950Agility.start(p,find(tree.id,tree.x,tree.y,tree.plane),tree.entry),"Level 84 entered the advanced Gnome course");
   level(85);
   double total=0;
   for(Native950AgilityCourses.Obstacle row:lap(course))total+=run(row);
   require(Math.abs(total-1773*rate)<1e-6,"Advanced Gnome lap paid "+total+" expected "+1773*rate);
   require(Native950AgilityProgress.laps(p,course)==1,"Advanced Gnome lap not recorded");
   System.out.println("PASS advanced Gnome lap 1773 base experience (1,800.5 with the three shared basic obstacles)");
  }

  /** Barbarian Outpost Agility Course/Advanced: 150 x5, 152 for the roof and a 1,028 lap bonus. */
  void advancedBarbarian(){
   int course=Native950AgilityCourses.BARBARIAN_ADVANCED;
   level(89);relocate(new WorldTile(2538,3542,0));
   Native950AgilityCourses.Obstacle wall=lap(course).get(0);
   require(!Native950Agility.start(p,find(wall.id,wall.x,wall.y,wall.plane),wall.entry),"Level 89 entered the advanced Barbarian course");
   level(90);
   double total=0;
   for(Native950AgilityCourses.Obstacle row:lap(course))total+=run(row);
   require(Math.abs(total-1930*rate)<1e-6,"Advanced Barbarian lap paid "+total+" expected "+1930*rate);
   require(Native950AgilityProgress.laps(p,course)==1,"Advanced Barbarian lap not recorded");
   System.out.println("PASS advanced Barbarian lap 1930 base experience (2,000 with the shared ropeswing and log)");
  }

  /** Hefin Agility Course: level 77 with boosts explicitly excluded, XP scaled in five-level bands. */
  void hefin(){
   int course=Native950AgilityCourses.HEFIN;
   relocate(new WorldTile(2176,3402,1));
   p.getSkills().setXp(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,70));p.getSkills().set(Skills.AGILITY,77);
   Native950AgilityCourses.Obstacle walkway=lap(course).get(0);
   require(!Native950Agility.start(p,find(walkway.id,walkway.x,walkway.y,walkway.plane),walkway.entry),"A boosted level 77 entered the unboostable Hefin course");
   level(77);
   double total=0;
   for(Native950AgilityCourses.Obstacle row:lap(course)){
    // Merge round 2: stage 5 is the "Merge with light creature" NPC, not scenery, so it has no
    // map object to click; it is driven below.
    if(row.stage==Native950AgilityCourses.HEFIN_LIGHT_STAGE)continue;
    total+=run(row);
   }
   total+=lightCreature();
   require(Math.abs(total-1200*rate)<1e-6,"Hefin lap paid "+total+" expected "+1200*rate);
   require(Native950AgilityProgress.laps(p,course)==1,"Hefin lap not recorded");
   System.out.println("PASS Hefin lap 1200 base experience at level 77 (all six retail obstacles)");
  }

  /**
   * The sixth Hefin obstacle. The wiki calls it "Merge with light creature"; the only two NPCs in
   * this cache carrying a "Merge with" option are 20274 and 20276 (both "Light creature"), and NPC
   * 2021, which reports/agility.md named, carries Travel options instead. The interaction is fenced
   * to the lap-end tile, which this also proves by refusing the same creature moved away from it.
   */
  double lightCreature(){
   WorldTile home=Native950AgilityCourses.HEFIN_LIGHT_TILE;
   com.rs.game.npc.NPC light=com.rs.game.npc.NPC.createNative950Diagnostic(
     Native950AgilityCourses.HEFIN_LIGHT_NPCS[0],new WorldTile(home));
   Native950World.getInstance().addAuthoredNpc(light,null,0);
   int option=-1;
   for(int i=1;i<=5;i++)if(Native950AgilityCourses.handlesLightCreature(light,i))option=i;
   require(option>0,"No Merge-with option on the Hefin light creature");
   relocate(new WorldTile(home.getX()-1,home.getY(),home.getPlane()));
   double before=p.getSkills().getXp(Skills.AGILITY);
   require(Native950AgilityCourses.mergeLightCreature(p,light,option),"Light creature merge refused");
   double paid=p.getSkills().getXp(Skills.AGILITY)-before;
   require(paid>0,"The sixth Hefin obstacle paid nothing");
   World.removeNative950Npc(light);
   return paid;
  }

  /**
   * Het's Oasis Agility Course: 1,015 obstacle experience plus a 1,030 lap bonus, the four
   * fallen-masonry obstacles reached through their published varbit children, and a failed lap that
   * pays 1 experience for the failed obstacle and 1% less lap bonus per stack.
   */
  void hets(){
   int course=Native950AgilityCourses.HETS;
   level(64);relocate(new WorldTile(3338,3242,0));
   Native950AgilityCourses.Obstacle first=lap(course).get(0);
   require(first.child==122444,"The first Het's obstacle must be the cleared fallen masonry");
   require(!Native950Agility.start(p,find(first.id,first.x,first.y,first.plane),first.entry),"Level 64 entered Het's Oasis");
   level(65);
   double total=0;
   for(Native950AgilityCourses.Obstacle row:lap(course)){relocate(row.entry);total+=run(row);}
   require(Math.abs(total-2045*rate)<1e-6,"Het's Oasis lap paid "+total+" expected "+2045*rate);
   require(Native950AgilityProgress.laps(p,course)==1,"Het's Oasis lap not recorded");
   require(Native950AgilityCourses.hetsFails(p)==0,"Failure stacks survived the lap");
   // One failed obstacle: 1 experience instead of 75 and a lap bonus of 1,030 - 10.3.
   Native950AgilityCourses.rolls=ALWAYS_FAIL;
   List<Native950AgilityCourses.Obstacle> rows=lap(course);
   double failed=0;
   for(int index=0;index<rows.size();index++){
    Native950AgilityCourses.Obstacle row=rows.get(index);
    if(index==1)Native950AgilityCourses.rolls=ALWAYS_PASS;
    relocate(row.entry);failed+=run(row);
    if(index==0)require(Native950AgilityCourses.hetsFails(p)==1,"A failed Het's obstacle added no stack");
   }
   require(Math.abs(failed-(2045-75+1-10.3)*rate)<1e-6,"Failed Het's lap paid "+failed+" expected "+(2045-75+1-10.3)*rate);
   require(Native950AgilityProgress.laps(p,course)==2,"Failed Het's lap was not a lap");
   System.out.println("PASS Het's Oasis lap 2045 base experience, masonry children and the 1%-per-fail lap bonus");
  }

  /** The forward (island order) row of one Anachronia obstacle index. */
  Native950AgilityCourses.Obstacle forward(int index){
   for(Native950AgilityCourses.Obstacle row:rows(Native950AgilityCourses.ANACHRONIA))if(row.stage==index)return row;
   throw new AssertionError("No Anachronia row for obstacle "+index);
  }

  /**
   * Anachronia Agility Course: 52 obstacles at 22 experience each in either direction, seven section
   * bonuses and a 21,736 island bonus for 28,000 per lap, with the published 200/240 success chart.
   */
  void anachronia(){
   int course=Native950AgilityCourses.ANACHRONIA;
   List<Native950AgilityCourses.Obstacle> all=rows(course);
   require(all.size()==2*Native950AgilityAnachronia.OBSTACLES,"Expected both directions of 52 obstacles, found "+all.size());
   // Every row must name real scenery with reachable endpoints in both directions.
   for(Native950AgilityCourses.Obstacle row:all){
    WorldObject object=find(row.id,row.x,row.y,row.plane);
    require(object.getType()==row.type&&object.getRotation()==row.rotation,"Wrong shape for "+row.id);
    require(Native950Agility.handles(object,1),"Anachronia row not routed "+row.id);
    // The island is far larger than one region: both endpoints may sit outside the obstacle's own.
    World.getRegion(row.entry.getRegionId(),true);World.getRegion(row.end.getRegionId(),true);
    require(World.isFloorFree(row.entry.getPlane(),row.entry.getX(),row.entry.getY(),1),"Blocked entrance "+row.id+" "+row.entry);
    require(World.isFloorFree(row.end.getPlane(),row.end.getX(),row.end.getY(),1),"Blocked endpoint "+row.id+" "+row.end);
    require(Native950AgilityAnachronia.section(row.stage)>=0,"Obstacle index out of range "+row.stage);
    require(row.level==Native950AgilityAnachronia.level(Native950AgilityAnachronia.section(row.stage)),"Wrong level gate "+row.id);
   }
   // Section F requires 50: a level 30 player is refused at its first obstacle.
   Native950AgilityCourses.Obstacle novice=forward(Native950AgilityAnachronia.firstObstacle(1));
   level(30);relocate(novice.entry);
   require(!Native950Agility.start(p,find(novice.id,novice.x,novice.y,novice.plane),novice.entry),"Level 30 entered the level 50 section");
   // Section A (the six northern beginner obstacles) pays 6 x 22 + 168 = 300 on its own.
   double sectionA=0;
   for(int index=Native950AgilityAnachronia.firstObstacle(6);index<Native950AgilityAnachronia.OBSTACLES;index++){
    Native950AgilityCourses.Obstacle row=forward(index);relocate(row.entry);sectionA+=run(row);
   }
   require(Math.abs(sectionA-300*rate)<1e-6,"Anachronia section A paid "+sectionA+" expected "+300*rate);
   require(Native950AgilityAnachronia.lapProgress(p)==1<<6,"Section A did not register for the island lap");
   Native950AgilityAnachronia.reset(p);
   // A failed obstacle is still traversed for full experience and costs 5% of current life points.
   Native950AgilityCourses.Obstacle first=forward(0);
   level(85);relocate(first.entry);
   Native950AgilityCourses.rolls=ALWAYS_FAIL;
   int hitpoints=p.getHitpoints(),expected=hitpoints-(int)Math.floor(hitpoints*0.05);
   double gained=run(first);
   require(Math.abs(gained-22*rate)<1e-6,"Failed Anachronia obstacle paid "+gained+" expected "+22*rate);
   require(p.getHitpoints()==expected,"Failed Anachronia obstacle took "+(hitpoints-p.getHitpoints())+" expected "+(hitpoints-expected));
   require(Native950AgilityAnachronia.sectionProgress(p,0)==1,"A failed obstacle was not counted as traversed");
   Native950AgilityCourses.rolls=ALWAYS_PASS;
   Native950AgilityAnachronia.reset(p);
   // The whole island: 1,144 obstacle experience, 5,120 of section bonuses and 21,736 for the lap.
   double total=0;
   for(int index=0;index<Native950AgilityAnachronia.OBSTACLES;index++){
    Native950AgilityCourses.Obstacle row=forward(index);relocate(row.entry);total+=run(row);
   }
   require(Math.abs(total-28000*rate)<1e-6,"Anachronia island lap paid "+total+" expected "+28000*rate);
   require(Native950AgilityAnachronia.lapProgress(p)==0,"Island lap did not reset the section record");
   require(Native950AgilityProgress.laps(p,course)==1,"Anachronia lap not recorded" );
   require(p.getInventory().getAmountOf(47925)==10,"Routed island lap did not award ten codex pages" );
   System.out.println("PASS Anachronia: 104 routed rows, section A 300, forced failure, island lap 28000 base experience");
  }

  /**
   * Every Agility shortcut row: a real crossing at its wiki level and experience, in both directions,
   * refused below the level and never touching any course's lap state.
   */
  void shortcuts(){
   int course=Native950AgilityCourses.SHORTCUT;
   List<Native950AgilityCourses.Obstacle> all=rows(course);
   // SKILLS11P2 agility: the pass-2 rows (quest gates, varbit rubble) are driven by Native950AgilitySkills11P2Acceptance.
   Set<String> p2=new HashSet<>();for(String[] r:Native950AgilityAssets.rows("agility-shortcuts-skills11p2-950.tsv"))p2.add(r[2]+"@"+r[3]+","+r[4]+","+r[5]);
   all.removeIf(r->p2.contains(r.id+"@"+r.x+","+r.y+","+r.plane));
   require(all.size()>=40,"Expected the shortcut table, found "+all.size()+" rows");
   Set<String> crossings=new LinkedHashSet<>();
   for(Native950AgilityCourses.Obstacle row:all){
    require(row.stage==-1,"Shortcut rows must not join a lap: "+row.id);
    require(row.level>=1&&row.level<=99,"Shortcut level out of range "+row.id);
    WorldObject object=find(row.id,row.x,row.y,row.plane);
    require(object.getType()==row.type&&object.getRotation()==row.rotation,"Wrong shape for shortcut "+row.id);
    require(Native950Agility.handles(object,1),"Shortcut not routed "+row.id);
    World.getRegion(row.entry.getRegionId(),true);World.getRegion(row.end.getRegionId(),true);
    require(World.isFloorFree(row.entry.getPlane(),row.entry.getX(),row.entry.getY(),1),"Blocked shortcut entrance "+row.id+" "+row.entry);
    require(World.isFloorFree(row.end.getPlane(),row.end.getX(),row.end.getY(),1),"Blocked shortcut endpoint "+row.id+" "+row.end);
    crossings.add(row.id+"@"+row.x+","+row.y);
   }
   // Drive one crossing of every distinct shortcut object, both directions where the table has them.
   // SKILLS11 agility: the grapple shortcuts need Ranged/Strength and a mithril grapple with a crossbow.
   p.getSkills().set(Skills.RANGE,99);p.getSkills().set(Skills.STRENGTH,99);
   p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new com.rs.game.item.Item(9174,1));p.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new com.rs.game.item.Item(9419,1));
   Set<String> driven=new LinkedHashSet<>();
   double total=0;int used=0;
   for(Native950AgilityCourses.Obstacle row:all){
    if(!driven.add(row.id+"@"+row.x+","+row.y+"->"+row.end))continue;
    level(row.level);relocate(row.entry);
    double gained=run(row);used++;
    require(Math.abs(gained-row.xp*rate)<1e-6,"Shortcut "+row.id+" paid "+gained+" expected "+row.xp*rate);
    total+=gained;
   }
   require(used==all.size(),"Every shortcut row must be walked once, walked "+used+" of "+all.size());
   // A shortcut above the player's level is refused.
   Native950AgilityCourses.Obstacle high=null;
   for(Native950AgilityCourses.Obstacle row:all)if(high==null||row.level>high.level)high=row;
   level(high.level-1);relocate(high.entry);
   require(!Native950Agility.start(p,find(high.id,high.x,high.y,high.plane),high.entry),"Shortcut used below its level "+high.id);
   System.out.println("PASS "+crossings.size()+" Agility shortcut objects, "+all.size()+" routed directions, "+total/rate+" base experience");
  }

  /** A failed Wilderness obstacle costs life points, pays nothing and keeps the player where they were. */
  void failure(){
   level(60);relocate(new WorldTile(3004,3937,0));
   Native950AgilityCourses.Obstacle pipe=Native950AgilityCourses.OBSTACLES.get(13);
   run(pipe);
   require(Native950AgilityCourses.stage(p,Native950AgilityCourses.WILDERNESS)==0,"Wilderness pipe did not open the lap");
   Native950AgilityCourses.Obstacle rope=Native950AgilityCourses.OBSTACLES.get(15);
   walk(rope.entry);
   Native950AgilityCourses.rolls=ALWAYS_FAIL;
   int hitpoints=p.getHitpoints();double xp=p.getSkills().getXp(Skills.AGILITY);
   WorldObject object=find(rope.id,rope.x,rope.y,rope.plane);
   require(Native950Agility.start(p,object,rope.entry),"Failing ropeswing refused to start");
   for(int t=0;t<10&&p.getActionManager().hasSkillWorking();t++)tick();
   require(Native950AgilitySkills15.landing(rope)!=null&&Native950AgilitySkills15.landing(rope).matches(p),"Failed ropeswing did not drop the player into the pit: "+p); // SKILLS15 agility: the pinned "stays on the entry tile" was the documented approximation #10; the wiki sends a failed Wilderness ropeswing "to the pit below" (Wilderness Agility Course; Wilderness Agility Course Pit).
   require(p.getHitpoints()<hitpoints,"Failed ropeswing dealt no damage");
   // r6 skillingfix: the published pit formula is in life points (engine HP x 10); round 5 added the +8 as engine HP (80 LP).
   int pitLp=Native950AgilityFailure.damage(rope.fail,hitpoints*10,p.hasSkull()),dealt=hitpoints-p.getHitpoints();
   require(dealt==pitLp/10||(pitLp%10!=0&&dealt==pitLp/10+1),"Failed ropeswing dealt "+dealt+" engine HP; the wiki formula gives "+pitLp+" life points");
   require(p.getHitpoints()>=1,"Failed ropeswing killed the player");
   require(p.getSkills().getXp(Skills.AGILITY)==xp,"Failed ropeswing paid experience");
   require(!p.isLocked()&&p.getRun(),"Failed ropeswing kept the lock or hid running");
   require(Native950AgilityCourses.stage(p,Native950AgilityCourses.WILDERNESS)==0,"A failed obstacle discarded the earlier lap progress");
   Native950AgilityCourses.rolls=ALWAYS_PASS;relocate(rope.entry); // SKILLS15 agility: back up the pit ladder for the retry
   double gained=run(rope);
   require(Math.abs(gained-20*rate)<1e-6,"Retried ropeswing paid "+gained+" expected "+20*rate);
   require(Native950AgilityCourses.stage(p,Native950AgilityCourses.WILDERNESS)==1,"Retried ropeswing did not advance the lap");
   System.out.println("PASS failure engine: damage, fall into the pit, no experience, lap position retained for the retry");
  }

  /** Energy page endpoints, reachable through the same helper the Player hooks call. */
  void runEnergy(){
   require(Math.abs(Native950RunEnergy.runTicks(1,0)*0.6-86)<1e-6,"Level 1 run duration");
   require(Math.abs(Native950RunEnergy.runTicks(99,0)*0.6-120)<1e-6,"Level 99 run duration");
   require(Math.abs(Native950RunEnergy.recoveryTicks(1,false,false)*0.6-75)<1e-6,"Level 1 recovery");
   require(Math.abs(Native950RunEnergy.recoveryTicks(99,true,false)*0.6-15)<1e-6,"Level 99 resting recovery");
   p.setRunEnergy(100);int start=p.getRunEnergy();
   for(int i=0;i<200;i++)p.drainRunEnergy();
   require(p.getRunEnergy()<start,"Draining did not consume energy");
   System.out.println("PASS run-energy rates and the live Player drain hook");
  }

  void click(WorldObject o){ByteBuf bytes=Unpooled.buffer(10);bytes.writeByte((34+clientCipher.getAsInt())&255);
   bytes.writeByte(o.getY()+128);bytes.writeByte(o.getY()>>>8);bytes.writeInt(o.getId());bytes.writeByte(o.getX()>>>8);bytes.writeByte(o.getX()+128);bytes.writeByte(0);
   channel.writeInbound(bytes);channel.runPendingTasks();require(transport.drainActions(input::handle)==1,"Encrypted course click not routed");clicks++;}
  void tick(){int x=p.getX(),y=p.getY(),plane=p.getPlane();input.beginTick();p.processEntity();p.processEntityUpdate();input.afterMovement();
   entities.beginFrames(Collections.singletonList(p));entities.encode(new Native950Frames.Frame(p,channel,Collections.singletonList(p),Collections.emptyList(),null,false,7,x,y,plane));
   channel.write(Native950Packets.tickEnd());drain();p.resetMasks();p.setClientHasLoadedMapRegion();}
  void drain(){channel.flush();channel.runPendingTasks();Object message;while((message=channel.readOutbound())!=null)try{
   require(message instanceof ByteBuf,"Non-byte950 output");ByteBuf b=(ByteBuf)message;while(b.isReadable()){
    int op=(b.readUnsignedByte()-cipher.getAsInt())&255;if(op>=128)op=((op-128)<<8)|((b.readUnsignedByte()-cipher.getAsInt())&255);
    ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==op){kind=k;break;}require(kind!=null,"Unknown950 output");int len=kind.size();if(len==-1)len=b.readUnsignedByte();else if(len==-2)len=b.readUnsignedShort();require(len>=0&&len<=b.readableBytes(),"Malformed950 output");b.skipBytes(len);frames++;
   }}finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"Agility transport failed");}
  public void close(){System.out.println("Fourth-pass Agility routed clicks="+clicks+" frames="+frames);input.close();entities.release(p);World.removeNative950Player(p);channel.finishAndReleaseAll();}
 }
 static void require(boolean b,String message){if(!b)throw new AssertionError(message);}
}
