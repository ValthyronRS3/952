package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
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
 * SKILLS11 agility acceptance (28 Sep 2026). Real encrypted object clicks, real ticks and the collision route finder,
 * exact RS3 wiki experience:
 * <ul>
 * <li>every new shortcut crossing ("Shortcuts" table level and XP), refused one level below;</li>
 * <li>Ape Atoll Agility Course: unboostable 48, greegree rule, a 615 lap, the tropical-tree fall to the start bank;</li>
 * <li>Werewolf Agility Course: trapdoor, 5 stones + 3 hurdles + pipe + skull slope + deathslide (486) and the stick
 *     handed to the Agility Trainer (264) = 750, the deathslide headgear rule and its 180/160/140 fall;</li>
 * <li>Agility Pyramid: a full ascent of 1,500 including the five stone blocks, one pyramid top, 1,000 coins from Simon,
 *     "You find nothing at the top of the pyramid." on a second claim, a ledge fall to the level below;</li>
 * <li>Brimhaven Agility Arena: 200-coin fee, every clickable crossing at its wiki XP, a cracked plank, floor spikes
 *     (24 XP, level 20), ticket dispensers (first tag starts, the next active one pays a ticket), the ticket exchange;</li>
 * <li>agile legs after 250 perfect advanced Gnome laps from a gnome trainer; nimble outfit 6% and brawling gloves 50%.</li>
 * </ul>
 * FAILS on master: none of these rows, courses, NPC handlers or boosts exist there.
 */
public final class Native950AgilitySkills11Acceptance {

 static final java.util.function.DoubleSupplier ALWAYS_PASS=()->0,ALWAYS_FAIL=()->0.999;

 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950Agility.verifyCacheBindings();
  Native950AgilityCourses.rolls=ALWAYS_PASS;
  Native950World.getInstance().execute(()->{try(Fixture f=new Fixture()){f.check();}return null;}).get(600,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS: SKILLS11 agility - shortcut census, Ape Atoll 615, Werewolf 750, Agility Pyramid 1500, Brimhaven Agility Arena, agile legs, nimble/brawling boosts");
  System.exit(0);
 }

 static final class Fixture implements AutoCloseable {
  final int[] incoming={9,5,0,8},outgoing={59,55,50,58};
  final Native950Isaac clientCipher=new Native950Isaac(incoming),cipher=new Native950Isaac(outgoing);
  final Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(incoming),new Native950Isaac(outgoing),Thread.currentThread());
  final EmbeddedChannel channel=new EmbeddedChannel(transport);
  final Native950EntityFrames entities=new Native950EntityFrames();
  Native950Interactions input;int frames,clicks,relocations;double rate;
  final Player p=Player.createNative950("agility11",new WorldTile(2474,3437,0),channel);

  Fixture(){p.setActive(true);p.setRunning(true);p.setRunHidden(true);Native950World.installVarpSink(p);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();
   Native950Content.BankUi bank=new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList());
   input=new Native950Interactions(p,channel,new Native950Content(new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops(),bank),null,null);
   input.bootstrap();p.getAppearence().generateAppearenceData();
   for(Native950Packets.Packet packet:entities.admit(p,new Native950World.SceneConfig(p.getX(),p.getY(),0,1,7,0,0,0),Collections.singletonList(p)))channel.write(packet);
   drain();p.resetMasks();
   double before=p.getSkills().getXp(Skills.AGILITY);p.getSkills().addXp(Skills.AGILITY,100);
   rate=(p.getSkills().getXp(Skills.AGILITY)-before)/100.0;require(Math.abs(rate-1)<1e-9,"Native XP must be exactly 1x, rate "+rate);
  }

  WorldObject find(int id,int x,int y,int plane){
   for(WorldObject o:World.getRegion(new WorldTile(x,y,plane).getRegionId(),true).getObjects().values())
    if(o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==plane)return o;
   WorldObject spawned=World.getObjectWithId(new WorldTile(x,y,plane),id); // an opened trapdoor is a spawned object
   if(spawned!=null&&spawned.getX()==x&&spawned.getY()==y)return spawned;
   throw new AssertionError("Missing actual scenery "+id+" at "+x+","+y+","+plane+" msgs "+last());
  }
  void level(int level){p.getSkills().setXp(Skills.AGILITY,Skills.getXPForLevel(Skills.AGILITY,level));p.getSkills().set(Skills.AGILITY,level);}
  void relocate(WorldTile tile){input.walking();p.getActionManager().forceStop();p.resetWalkSteps();p.setNextWorldTile(new WorldTile(tile));tick();tick();p.loadMapRegions();p.setClientHasLoadedMapRegion();}
  /** Walks with the collision route finder; relocates (counted) only when the entrance is on another plane or unreachable. */
  void walk(WorldTile entry){
   if(entry.matches(p))return;
   if(p.getPlane()==entry.getPlane()&&Math.abs(p.getX()-entry.getX())<60&&Math.abs(p.getY()-entry.getY())<60){
    int n=RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new FixedTileStrategy(entry.getX(),entry.getY()),false);
    if(n>=0&&!RouteFinder.lastIsAlternative()){
     int[] xs=RouteFinder.getLastPathBufferX(),ys=RouteFinder.getLastPathBufferY();
     for(int i=n-1;i>=0;i--)p.addWalkSteps(xs[i],ys[i],128-p.getWalkSteps().size(),true);
     for(int i=0;i<120&&(p.hasWalkSteps()||!entry.matches(p)||p.getNextWalkDirection()!=-1);i++)tick();
     tick();if(entry.matches(p))return;
    }
   }
   relocations++;System.out.println("  (relocated "+p+" -> "+entry+")");relocate(entry);
  }

  /** One obstacle through an encrypted click; returns the Agility experience actually gained. */
  double run(Native950AgilityCourses.Obstacle row){
   WorldObject object=find(row.id,row.x,row.y,row.plane);
   require(object.getType()==row.type&&object.getRotation()==row.rotation,"Wrong shape for "+row.id+" at "+row.x+","+row.y);
   require(Native950Agility.handles(object,1),"Missing course binding "+row.id+" at "+row.x+","+row.y+" option "+Arrays.toString(object.getDefinitions().options));
   walk(row.entry);
   WorldTile entry=Native950Agility.approach(p,object);
   require(entry!=null&&entry.matches(row.entry),"Wrong entrance for "+row.id+": "+entry+" expected "+row.entry);
   double before=p.getSkills().getXp(Skills.AGILITY);
   click(object);
   for(int t=0;t<120&&!p.getActionManager().hasSkillWorking();t++)tick();
   require(p.getActionManager().hasSkillWorking(),"Obstacle did not start "+row.id+" at "+p+" expected "+row.entry+" msgs "+last());
   for(int t=0;t<120&&p.getActionManager().hasSkillWorking();t++)tick();
   tick();
   require(!p.getActionManager().hasSkillWorking()&&row.end.matches(p),"Movement failed "+row.id+" at "+p+" expected "+row.end);
   require(!p.isLocked(),"Cleanup failed "+row.id);
   return p.getSkills().getXp(Skills.AGILITY)-before;
  }
  List<String> messages=new ArrayList<>();
  String last(){return messages.isEmpty()?"-":messages.get(messages.size()-1);}

  List<Native950AgilityCourses.Obstacle> rows(int course){
   List<Native950AgilityCourses.Obstacle> out=new ArrayList<>();
   for(Native950AgilityCourses.Obstacle row:Native950AgilityCourses.OBSTACLES)if(row.course==course)out.add(row);
   return out;
  }
  Native950AgilityCourses.Obstacle row(int course,int id,int x,int y,int plane){
   for(Native950AgilityCourses.Obstacle r:rows(course))if(r.id==id&&r.x==x&&r.y==y&&r.plane==plane)return r;
   throw new AssertionError("No row "+course+" "+id+"@"+x+","+y);
  }
  Native950AgilityCourses.Obstacle first(int course,int stage){
   for(Native950AgilityCourses.Obstacle r:rows(course))if(r.stage==stage)return r;
   throw new AssertionError("No row "+course+" stage "+stage);
  }
  void near(double got,double want,String what){require(Math.abs(got-want)<1e-6,what+" paid "+got+" expected "+want);}

  void check(){
   shortcuts();
   apeAtoll();
   werewolf();
   pyramid();
   brimhaven();
   agile();
   boosts();
   rest();
   System.out.println("routed clicks="+clicks+" relocations="+relocations);
  }

  /** Shortcuts, "List of current shortcuts": every new row crossed at its wiki level for its wiki XP. */
  void shortcuts(){
   Set<String> keys=new HashSet<>();
   for(String[] r:Native950AgilityAssets.rows("agility-shortcuts-skills11-950.tsv"))keys.add(r[2]+"@"+r[3]+","+r[4]+","+r[5]+">"+r[12]+","+r[13]+","+r[14]);
   require(keys.size()>=60,"Expected the SKILLS11 shortcut rows, found "+keys.size());
   // Grapple shortcuts: 99 Ranged/Strength, a mithril grapple and a crossbow (checked for refusal below).
   p.getSkills().set(Skills.RANGE,99);p.getSkills().set(Skills.STRENGTH,99);
   equip(Equipment.SLOT_WEAPON,9174);equip(Equipment.SLOT_ARROWS,9419);
   int driven=0;Set<String> objects=new LinkedHashSet<>();double total=0;
   for(Native950AgilityCourses.Obstacle row:rows(Native950AgilityCourses.SHORTCUT)){
    if(!keys.contains(row.id+"@"+row.x+","+row.y+","+row.plane+">"+row.entry.getX()+","+row.entry.getY()+","+row.entry.getPlane()))continue;
    World.getRegion(row.entry.getRegionId(),true);World.getRegion(row.end.getRegionId(),true);
    require(World.isFloorFree(row.entry.getPlane(),row.entry.getX(),row.entry.getY(),1),"Blocked shortcut entrance "+row.id+" "+row.entry);
    require(World.isFloorFree(row.end.getPlane(),row.end.getX(),row.end.getY(),1),"Blocked shortcut endpoint "+row.id+" "+row.end);
    level(row.level);relocate(row.entry);
    double gained=run(row);driven++;total+=gained;objects.add(row.id+"@"+row.x+","+row.y);
    near(gained,row.xp,"Shortcut "+row.id+"@"+row.x+","+row.y);
   }
   require(driven==keys.size(),"Drove "+driven+" of "+keys.size()+" shortcut rows");
   // Without the grapple, or below the Ranged requirement, the grapple shortcut is refused.
   Native950AgilityCourses.Obstacle lum=row(Native950AgilityCourses.SHORTCUT,241,3246,3180,0);
   level(8);relocate(lum.entry);equip(Equipment.SLOT_ARROWS,-1);
   require(!Native950Agility.start(p,find(lum.id,lum.x,lum.y,lum.plane),lum.entry),"Grappled without a grapple");
   equip(Equipment.SLOT_ARROWS,9419);p.getSkills().set(Skills.RANGE,36);
   require(!Native950Agility.start(p,find(lum.id,lum.x,lum.y,lum.plane),lum.entry),"Grappled with 36 Ranged");
   p.getSkills().set(Skills.RANGE,99);equip(Equipment.SLOT_WEAPON,-1);equip(Equipment.SLOT_ARROWS,-1);
   // One level below: refused, no movement (Kuradal's Dungeon gap, 90).
   Native950AgilityCourses.Obstacle gap=row(Native950AgilityCourses.SHORTCUT,47237,1641,5261,0);
   level(89);relocate(gap.entry);
   require(!Native950Agility.start(p,find(gap.id,gap.x,gap.y,gap.plane),gap.entry),"Level 89 used the level-90 Kuradal gap");
   // Brimhaven spiky pit: every Jump-from stone (including middles) starts from the bank the player stands on.
   WorldObject middle=find(77571,2647,9559,0), farSouth=find(77572,2647,9558,0);
   require(Native950Agility.handles(middle,1),"Middle Brimhaven stepping stone was not Jump-from");
   level(12);relocate(new WorldTile(2649,9563,0));
   WorldTile fromNorth=Native950Agility.approach(p,farSouth);
   require(fromNorth!=null&&fromNorth.getX()==2649&&fromNorth.getY()==9562,
           "North-bank click on the south stone must approach the north entry, not path across the pit: "+fromNorth);
   relocate(new WorldTile(2647,9555,0));
   WorldTile fromSouth=Native950Agility.approach(p,middle);
   require(fromSouth!=null&&fromSouth.getX()==2647&&fromSouth.getY()==9557,
           "South-bank click on a middle stone must approach the south entry: "+fromSouth);
   System.out.println("PASS shortcuts: "+objects.size()+" objects, "+driven+" crossings, "+total+" XP, level gate");
  }

  void clearInventory(){p.getInventory().getItems().reset();p.getInventory().refresh();}
  void equip(int slot,int id){p.getEquipment().getItems().set(slot,id<0?null:new Item(id,1));p.getEquipment().refresh(slot);}

  /** Ape Atoll Agility Course: 45+45+45+65+105+105 + 205 lap bonus = 615; 48 not boostable; greegree; falls. */
  void apeAtoll(){
   int c=Native950AgilityCourses.APE_ATOLL;
   Native950AgilityCourses.Obstacle stone=first(c,0);
   level(47);p.getSkills().set(Skills.AGILITY,50);relocate(stone.entry);equip(Equipment.SLOT_WEAPON,Native950AgilitySkills11.NINJA_GREEGREE);
   require(!Native950Agility.start(p,find(stone.id,stone.x,stone.y,stone.plane),stone.entry),"Boosted level 47 used the Ape Atoll course");
   level(48);equip(Equipment.SLOT_WEAPON,-1);
   require(!Native950Agility.start(p,find(stone.id,stone.x,stone.y,stone.plane),stone.entry),"Human form used the Ape Atoll course");
   equip(Equipment.SLOT_WEAPON,Native950AgilitySkills11.SMALL_NINJA_GREEGREE);
   level(70);
   double total=0;int laps=Native950AgilityProgress.laps(p,c);
   double[] expected={45,45,45,65,105,105+205};
   for(int s=0;s<=5;s++){double g=run(first(c,s));near(g,expected[s],"Ape Atoll stage "+s);total+=g;}
   near(total,615,"Ape Atoll lap");
   require(Native950AgilityProgress.laps(p,c)==laps+1,"Ape Atoll lap not recorded");
   // Fall from the tropical tree: washed back to the start bank, lap cleared, no XP, damage.
   level(50);relocate(stone.entry);run(stone);
   Native950AgilityCourses.Obstacle tree=first(c,1);walk(tree.entry);
   Native950AgilityCourses.rolls=ALWAYS_FAIL;int hp=p.getHitpoints();double xp=p.getSkills().getXp(Skills.AGILITY);
   require(Native950Agility.start(p,find(tree.id,tree.x,tree.y,tree.plane),tree.entry),"Failing tree did not start");
   for(int t=0;t<6;t++)tick();
   Native950AgilityCourses.rolls=ALWAYS_PASS;
   require(Native950AgilitySkills11.APE_START_BANK.matches(p),"Tree fall landed at "+p);
   require(p.getHitpoints()<hp&&p.getSkills().getXp(Skills.AGILITY)==xp,"Tree fall damage/XP wrong");
   require(Native950AgilityCourses.stage(p,c)==-1,"Tree fall kept the lap");
   equip(Equipment.SLOT_WEAPON,-1);p.setHitpoints(p.getMaxHitpoints());
   System.out.println("PASS Ape Atoll: 615 lap, unboostable 48, greegree rule, waterfall fall");
  }

  /** Werewolf Agility Course: 90 + 81 + 22 + 35 + 258 = 486, + Give-stick 264 = 750. */
  void werewolf(){
   int c=Native950AgilityCourses.WEREWOLF;
   level(60);p.getSkills().set(Skills.STRENGTH,80);
   // The trapdoor's Open is object navigation (5131 -> 5132); its Climb-down is the course entrance row.
   Native950AgilityCourses.Obstacle trap=row(c,5132,3543,3462,0);
   equip(Equipment.SLOT_RING,4202); // SKILLS15 agility: "the player has to wear a ring of charos to be allowed to climb-down the trapdoor" (Werewolf Agility Course) - the pinned ring-free entry was wrong
   relocate(trap.entry);click(find(5131,3543,3462,0));
   for(int t=0;t<6;t++)tick();
   near(run(trap),0,"Trapdoor");
   Native950AgilityCourses.Obstacle firstStone=first(c,0);
   level(59);walk(firstStone.entry);
   require(!Native950Agility.start(p,find(firstStone.id,firstStone.x,firstStone.y,firstStone.plane),firstStone.entry),"Level 59 used the Werewolf course");
   level(60);
   double total=0;
   for(int s=0;s<=4;s++){double g=run(first(c,s));near(g,18,"Stepping stone "+s);total+=g;}
   FloorItem stick=Native950AgilitySkills11.groundStick(p);
   require(stick!=null,"The Agility Boss threw no stick");
   for(int s=5;s<=8;s++){double g=run(first(c,s));near(g,s<=7?27:22,"Werewolf stage "+s);total+=g;}
   // Take stick (0 XP): the ground item is the player's own.
   require(stick.isNative950()&&stick.getOwner()!=null,"The stick is not this player's native ground item");
   walk(new WorldTile(stick.getTile()));
   Native950Containers containers;
   try{java.lang.reflect.Field fc=Native950Interactions.class.getDeclaredField("containers");fc.setAccessible(true);containers=(Native950Containers)fc.get(input);}catch(ReflectiveOperationException e){throw new AssertionError(e);}
   require(Native950GroundPickup.take(p,containers,stick)!=Native950Containers.Result.STALE,"Could not take the stick");
   require(Native950AgilitySkills11.carriesStick(p),"Stick not in the backpack");
   {double g9=run(first(c,9));near(g9,35,"Skull slope");total+=g9;}
   Native950AgilityCourses.Obstacle slide=first(c,10);
   equip(Equipment.SLOT_HAT,1153);walk(slide.entry);
   require(!Native950Agility.start(p,find(slide.id,slide.x,slide.y,slide.plane),slide.entry),"Deathslide allowed with a helmet");
   equip(Equipment.SLOT_HAT,Native950AgilitySkills11.NIMBLE_HEADWEAR);
   double g=run(slide);equip(Equipment.SLOT_HAT,-1);
   near(g,258*1.01,"Deathslide (nimble headwear +1%)");total+=258;
   near(total,486,"Werewolf obstacles");
   NPC trainer=NPC.createNative950Diagnostic(Native950AgilitySkills11.AGILITY_TRAINER,new WorldTile(3528,9867,0));
   require(Native950AgilitySkills11.handlesNpc(trainer,1),"Agility Trainer Give-Stick not claimed");
   double before=p.getSkills().getXp(Skills.AGILITY);
   Native950AgilitySkills11.interactNpc(p,trainer,1,null);
   near(p.getSkills().getXp(Skills.AGILITY)-before,264,"Give-stick");
   require(!Native950AgilitySkills11.carriesStick(p),"Stick kept after giving it");
   require(Native950Achievements.complete(p,878),"Actual completed-lap stick hand-in earns They'll Just Throw It Away Again");
   near(total+264,750,"Werewolf lap");
   require(Native950AgilityProgress.laps(p,c)==1,"Werewolf lap not recorded");
   // A deathslide fall pays one of 180/160/140 and costs life points.
   for(int s=8;s<=9;s++)run(first(c,s));
   Native950AgilityCourses.rolls=ALWAYS_FAIL;p.getSkills().set(Skills.STRENGTH,1);int hp=p.getHitpoints();
   g=run(slide);Native950AgilityCourses.rolls=ALWAYS_PASS;
   require(g==180||g==160||g==140,"Deathslide fall paid "+g);
   require(p.getHitpoints()<hp,"Deathslide fall dealt no damage");
   p.setHitpoints(p.getMaxHitpoints());
   // Never fails at 80 Agility + 80 Strength + <= 2 kg.
   level(80);p.getSkills().set(Skills.STRENGTH,80);
   require(Native950AgilitySkills11.success(p,slide)==1||Native950AgilitySkills11.weight(p)>2,"80/80 light player can fail the deathslide");
   System.out.println("PASS Werewolf: 486 course + 264 stick = 750, stick drop, trainer, headgear rule, 180/160/140 fall");
  }

  /** Agility Pyramid: 271 + 248 + 148 + 90 + 743 = 1,500 per ascent; one pyramid top; Simon pays 1,000 coins. */
  void pyramid(){
   int c=Native950AgilityCourses.PYRAMID;
   level(29);relocate(new WorldTile(3354,2830,0));
   Native950AgilityCourses.Obstacle stairs=row(c,10857,3354,2831,0);
   require(!Native950Agility.start(p,find(stairs.id,stairs.x,stairs.y,stairs.plane),stairs.entry),"Level 29 climbed the Agility Pyramid");
   level(99);clearInventory();
   double start=p.getSkills().getXp(Skills.AGILITY);
   int[][] route={
    {10857,3354,2831,0},
    {10865,3354,2849,1},{10860,3364,2851,1},{10868,3375,2845,1},{10882,3370,2831,1},{10886,3362,2831,1},{10857,3356,2833,1},
    {10884,3356,2837,2},{10859,3356,2847,2},{10861,3360,2849,2},{10860,3372,2839,2},{10865,3370,2833,2},{10859,3364,2833,2},{10857,3358,2835,2},
    {10865,3358,2839,3},{10888,3358,2843,3},{10859,3370,2841,3},{10868,3370,2835,3},{10857,3360,2837,3},
    {10859,3040,4697,2},{10865,3042,4701,2},{10859,3048,4695,2},{10865,3047,4693,2},{10857,3042,4695,2},
    {10851,3043,4697,3},{10859,3046,4697,3},{10855,3045,4696,3},
   };
   double[] levelXp=new double[6];int level=0;
   double before=p.getSkills().getXp(Skills.AGILITY);
   for(int[] r:route){
    Native950AgilityCourses.Obstacle o=row(c,r[0],r[1],r[2],r[3]);
    run(o);
   }
   double total=p.getSkills().getXp(Skills.AGILITY)-start;
   near(total,1500,"Agility Pyramid ascent");
   require(p.getInventory().containsItem(Native950AgilitySkills11.PYRAMID_TOP,1),"No pyramid top");
   require(Native950AgilityProgress.laps(p,c)==1,"Pyramid ascent not recorded");
   NPC simon=NPC.createNative950Diagnostic(Native950AgilitySkills11.SIMON_TEMPLETON,new WorldTile(3348,2827,0));
   require(Native950AgilitySkills11.handlesNpc(simon,1),"Simon Templeton Talk-to not claimed");
   int coins=p.getInventory().getNumberOf(995);
   Native950AgilitySkills11.interactNpc(p,simon,1,null);
   require(p.getInventory().getNumberOf(995)-coins==1000&&!p.getInventory().containsItem(Native950AgilitySkills11.PYRAMID_TOP,1),"Simon did not pay 1,000 coins for the top");
   require(Native950Achievements.complete(p,525),"Successful Simon sale did not award All Square");
   // One top per ascent.
   require(Native950AgilitySkills11.claimTop(p),"Top not available after the doorway");
   boolean second=Native950AgilitySkills11.claimTop(p);tick();
   require(!second&&last().contains("You find nothing at the top of the pyramid."),"Second top in one ascent: "+last());
   // A failed ledge on level 2 drops the player to level 1 with 100 life points of damage.
   Native950AgilityCourses.Obstacle ledge=row(c,10860,3372,2839,2);
   level(30);relocate(ledge.entry);Native950AgilityCourses.rolls=ALWAYS_FAIL;int hp=p.getHitpoints();
   require(Native950Agility.start(p,find(ledge.id,ledge.x,ledge.y,ledge.plane),ledge.entry),"Failing ledge did not start");
   for(int t=0;t<5;t++)tick();Native950AgilityCourses.rolls=ALWAYS_PASS;
   require(p.getPlane()==1&&Native950AgilitySkills11.pyramidBelow(2).matches(p),"Ledge fall landed at "+p);
   require(hp-p.getHitpoints()==Math.min(10,hp-1),"Ledge fall dealt "+(hp-p.getHitpoints())+" engine HP, expected 10 (100 life points)");
   p.setHitpoints(p.getMaxHitpoints());
   System.out.println("PASS Agility Pyramid: 1500 ascent with 5 stone blocks, pyramid top, Simon 1000 coins, one top per ascent, ledge fall");
  }

  /** Brimhaven Agility Arena: fee, every clickable crossing at its wiki XP, a hazard corridor, tickets and the exchange. */
  void brimhaven(){
   int c=Native950AgilityCourses.BRIMHAVEN;
   level(1);clearInventory();p.getInventory().addItem(995,250);
   Native950AgilityCourses.Obstacle ladder=row(c,3617,2809,3194,0);
   relocate(ladder.entry);
   require(!Native950Agility.start(p,find(ladder.id,ladder.x,ladder.y,ladder.plane),ladder.entry),"Entered the arena without paying");
   NPC izzy=NPC.createNative950Diagnostic(Native950AgilityArena.CAPN_IZZY,new WorldTile(2807,3191,0));
   require(Native950AgilitySkills11.handlesNpc(izzy,3),"Cap'n Izzy Pay not claimed");
   Native950AgilitySkills11.interactNpc(p,izzy,3,null);
   require(p.getInventory().getNumberOf(995)==50,"Entry fee was not 200 coins");
   near(run(ladder),0,"Arena ladder");
   require(Native950AgilityArena.inArena(p),"Not in the arena: "+p);
   double total=0;int crossings=0,unsafe=0;
   for(Native950AgilityCourses.Obstacle r:rows(c)){
    if(r.stage==-1)continue;
    if(Native950AgilityArena.unsafePlank(r)){unsafe++;continue;}
    level(r.level);relocate(r.entry);
    double g=run(r);near(g,r.xp,"Arena "+r.id+"@"+r.x+","+r.y+" from "+r.entry);total+=g;crossings++;
   }
   require(crossings>=50&&unsafe==6,"Arena crossings "+crossings+" unsafe plank rows "+unsafe);
   // A cracked plank always breaks: damage, no crossing, no XP.
   Native950AgilityCourses.Obstacle cracked=null;for(Native950AgilityCourses.Obstacle r:rows(c))if(Native950AgilityArena.unsafePlank(r)){cracked=r;break;}
   relocate(cracked.entry);int hp=p.getHitpoints();double xp=p.getSkills().getXp(Skills.AGILITY);
   require(Native950Agility.start(p,find(cracked.id,cracked.x,cracked.y,cracked.plane),cracked.entry),"Cracked plank did not start");
   for(int t=0;t<4;t++)tick();
   require(cracked.entry.matches(p)&&p.getHitpoints()<hp&&p.getSkills().getXp(Skills.AGILITY)==xp,"Cracked plank did not break");
   p.setHitpoints(p.getMaxHitpoints());
   // Floor spikes (level 20, 24 XP) between the fourth and fifth platforms of the middle row.
   level(20);relocate(new WorldTile(2796,9568,3));before();walk(new WorldTile(2803,9568,3));
   near(gained(),24,"Floor spikes");
   level(19);relocate(new WorldTile(2796,9568,3));hp=p.getHitpoints();before();
   p.addWalkSteps(2803,9568,16,true);for(int t=0;t<12;t++)tick();
   require(p.getX()<2799&&p.getHitpoints()<hp&&gained()==0,"Level 19 crossed the level-20 floor spikes: "+p);
   p.setHitpoints(p.getMaxHitpoints());
   // Tickets: the first tag starts a run, the next active dispenser within its window pays one ticket.
   long w=1000;Native950AgilityArena.clock=()->w*Native950AgilityArena.WINDOW_MILLIS+5;
   WorldTile first=Native950AgilityArena.active(w);
   WorldObject d1=findAny(Native950AgilityArena.DISPENSER_IDS,first);
   level(40);relocate(Native950AgilityArena.approach(p,d1));click(d1);for(int t=0;t<3;t++)tick();
   require(p.getInventory().getNumberOf(Native950AgilityArena.TICKET)==0&&messages.contains("You get tickets by tagging more than one pillar in a row. Tag the next pillar!"),"First tag: "+last());
   require(!Native950Achievements.complete(p,745),"First tag without a ticket cannot earn Just the Ticket");
   Native950AgilityArena.clock=()->(w+1)*Native950AgilityArena.WINDOW_MILLIS+5;
   WorldObject d2=findAny(Native950AgilityArena.DISPENSER_IDS,Native950AgilityArena.active(w+1));
   require(!Native950AgilityArena.active(w+1).matches(first),"The arrow stayed on the same pillar");
   relocate(Native950AgilityArena.approach(p,d2));click(d2);for(int t=0;t<3;t++)tick();
   require(p.getInventory().getNumberOf(Native950AgilityArena.TICKET)==1,"No ticket for the second pillar: "+last());
   require(Native950Achievements.complete(p,745),"Actual ticket claim earns Just the Ticket");
   click(d2);for(int t=0;t<3;t++)tick();
   require(p.getInventory().getNumberOf(Native950AgilityArena.TICKET)==1,"Tagged the same pillar twice");
   // Skip one window: the previous two tags must not count toward the next streak.
   for(int i=3;i<=32;i++){
    final long window=w+i;Native950AgilityArena.clock=()->window*Native950AgilityArena.WINDOW_MILLIS+5;
    WorldObject dispenser=findAny(Native950AgilityArena.DISPENSER_IDS,Native950AgilityArena.active(window));
    relocate(Native950AgilityArena.approach(p,dispenser));click(dispenser);for(int t=0;t<3;t++)tick();
    require(Native950Achievements.complete(p,405)==(i==32),"Thirty actual consecutive tags, with missed-window reset, step "+i);
   }
   // Restore the two tickets expected by the existing shop transaction below.
   p.getInventory().deleteItem(Native950AgilityArena.TICKET,p.getInventory().getNumberOf(Native950AgilityArena.TICKET)-1);
   // Ticket exchange delivers physical lamps; Rub is checked by the native shop/lamp acceptance.
   p.getInventory().addItem(Native950AgilityArena.TICKET,1);
   NPC jackie=NPC.createNative950Diagnostic(Native950AgilityArena.PIRATE_JACKIE,new WorldTile(2811,3191,0));
   require(Native950AgilitySkills11.handlesNpc(jackie,3),"Pirate Jackie Trade not claimed");
   before();require(Native950AgilityArena.buyXp(p,0),"Small lamp refused");near(gained(),0,"Unrubbed small lamp");require(p.getInventory().getNumberOf(43254)==1,"No physical small lamp");
   equip(Equipment.SLOT_HANDS,11140);before();require(Native950AgilityArena.buyXp(p,0),"Small lamp refused");near(gained(),0,"Unrubbed small lamp with gloves");require(p.getInventory().getNumberOf(43254)==2,"No second physical lamp");
   equip(Equipment.SLOT_HANDS,-1);Native950AgilityArena.clock=System::currentTimeMillis;
   System.out.println("PASS Brimhaven Agility Arena: 200-coin fee, "+crossings+" crossings ("+total+" XP), cracked plank, floor spikes 24 and level 20, tickets, physical lamp exchange");
  }
  double mark;void before(){mark=p.getSkills().getXp(Skills.AGILITY);}double gained(){return p.getSkills().getXp(Skills.AGILITY)-mark;}
  WorldObject findAny(int[] ids,WorldTile t){for(int id:ids)try{return find(id,t.getX(),t.getY(),t.getPlane());}catch(AssertionError next){}throw new AssertionError("No dispenser at "+t);}

  /** Agile legs: 250 perfect advanced Gnome laps, collected from a gnome trainer (Agile legs). */
  void agile(){
   int slot=Native950AgilityProgress.PERFECT_GNOME_ADVANCED;
   NPC trainer=NPC.createNative950Diagnostic(Native950AgilitySkills11.GNOME_TRAINER,new WorldTile(2474,3420,2));
   require(Native950AgilitySkills11.handlesNpc(trainer,1),"Gnome trainer Talk-to not claimed");
   clearInventory();
   boolean early=Native950AgilitySkills11.claimAgile(p,Native950AgilityCourses.GNOME_ADVANCED);tick();
   require(!early&&last().contains("Your lap count is only 0"),"Early claim: "+last());
   Native950AgilityProgress.set(p,slot,249);
   // A lap with a failed obstacle does not count.
   Native950AgilitySkills11.noteFailure(p,Native950AgilityCourses.GNOME_ADVANCED);
   Native950AgilitySkills11.perfectLap(p,Native950AgilityCourses.GNOME_ADVANCED,!Native950AgilitySkills11.failedThisLap(p,Native950AgilityCourses.GNOME_ADVANCED));
   require(Native950AgilityProgress.laps(p,slot)==249,"An imperfect lap counted");
   // A real routed perfect lap of the advanced Gnome course makes 250.
   Native950AgilitySkills11.clearFailure(p,Native950AgilityCourses.GNOME_ADVANCED);
   level(85);relocate(new WorldTile(2472,3420,2));
   Set<Integer> seen=new HashSet<>();
   for(Native950AgilityCourses.Obstacle r:rows(Native950AgilityCourses.GNOME_ADVANCED))if(r.stage<0||seen.add(r.stage))run(r);
   require(Native950AgilityProgress.laps(p,slot)==250,"Perfect lap count "+Native950AgilityProgress.laps(p,slot));
   require(messages.contains("You've completed 250 perfect laps! Speak to a gnome trainer for your reward."),"No 250-lap message");
   require(Native950AgilitySkills11.claimAgile(p,Native950AgilityCourses.GNOME_ADVANCED)&&p.getInventory().containsItem(Native950AgilitySkills11.AGILE_LEGS,1),"Agile legs not given");
   require(!Native950AgilitySkills11.claimAgile(p,Native950AgilityCourses.GNOME_ADVANCED),"Second pair of agile legs");
   System.out.println("PASS agile legs after 250 perfect advanced Gnome laps");
  }

  /** Nimble outfit 1%/piece + 1% set = 6%; brawling gloves (Agility) +50% multiplicative, 439 uses. */
  void boosts(){
   for(int s:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET})equip(s,-1);
   near(Native950AgilityBoosts.experience(p,100),100,"No outfit");
   equip(Equipment.SLOT_HAT,36894);near(Native950AgilityBoosts.experience(p,100),101,"One nimble piece");
   equip(Equipment.SLOT_CHEST,36893);equip(Equipment.SLOT_LEGS,36892);equip(Equipment.SLOT_HANDS,36891);equip(Equipment.SLOT_FEET,30920);
   near(Native950AgilityBoosts.experience(p,100),104,"Silverhawk boots cannot invent unowned nimble boots");
   equip(Equipment.SLOT_FEET,36890);near(Native950AgilityBoosts.experience(p,100),106,"Full nimble outfit records its boots");
   equip(Equipment.SLOT_FEET,30920);
   near(Native950AgilityBoosts.experience(p,100),106,"Nimble set with silverhawk boots");
   equip(Equipment.SLOT_HANDS,13849);
   near(Native950AgilityBoosts.experience(p,100),100*1.04*1.5,"Four nimble pieces + brawling gloves");
   int left=Native950AgilityBoosts.gloveUsesLeft(p);double before=p.getSkills().getXp(Skills.AGILITY);
   Native950AgilityBoosts.award(p,10);
   near(p.getSkills().getXp(Skills.AGILITY)-before,10*1.04*1.5,"Boosted award");
   require(Native950AgilityBoosts.gloveUsesLeft(p)==left-1,"Glove use not consumed");
   for(int s:new int[]{Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET})equip(s,-1);
   System.out.println("PASS nimble outfit 6% and brawling gloves (Agility) 50%");
  }

  /** Run orb "Toggle Rest": varp 463 = 3 and the wiki rest recovery (0:15 for a full bar at level 99). */
  void rest(){
   level(99);relocate(new WorldTile(3222,3218,0));
   p.setRunEnergy(0);for(int t=0;t<10;t++)tick();int walking=p.getRunEnergy();
   p.setRunEnergy(0);
   require(Native950AgilityRest.toggle(p)==null&&p.isResting(),"Rest refused");
   for(int t=0;t<10;t++)tick();int resting=p.getRunEnergy();
   require(p.isResting(),"Rest ended by itself");
   double expected=10*Native950RunEnergy.recoverPerTick(99,true,false);
   require(Math.abs(resting-expected)<=1.0,"Rested energy "+resting+" expected about "+expected);
   require(resting>walking*3,"Resting ("+resting+") is not faster than standing ("+walking+")");
   require(Native950AgilityRest.toggle(p)==null&&!p.isResting(),"Toggle Rest did not stand the player up");
   p.setRunEnergy(100);
   System.out.println("PASS run orb Toggle Rest: "+resting+"% in 10 ticks resting vs "+walking+"% standing at level 99");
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
    ServerPacket kind=null;for(ServerPacket k:ServerPacket.values())if(k.opcode()==op){kind=k;break;}require(kind!=null,"Unknown950 output");int len=kind.size();if(len==-1)len=b.readUnsignedByte();else if(len==-2)len=b.readUnsignedShort();require(len>=0&&len<=b.readableBytes(),"Malformed950 output");
    if(kind==ServerPacket.MESSAGE_GAME){byte[] body=new byte[len];b.readBytes(body);int at=(body[0]&255)<128?1:2;at+=4;int flags=body[at++]&255;
     if((flags&1)!=0){while(body[at]!=0)at++;at++;}if((flags&2)!=0){while(body[at]!=0)at++;at++;}int end=at;while(end<body.length&&body[end]!=0)end++;
     messages.add(new String(body,at,end-at,java.nio.charset.Charset.forName("windows-1252")));}
    else b.skipBytes(len);frames++;
   }}finally{ReferenceCountUtil.release(message);}channel.checkException();require(transport.terminalFailure()==null,"Agility transport failed");}
  public void close(){System.out.println("SKILLS11 Agility routed clicks="+clicks+" frames="+frames);input.close();entities.release(p);World.removeNative950Player(p);channel.finishAndReleaseAll();}
 }
 static void require(boolean b,String message){if(!b)throw new AssertionError(message);}
}
