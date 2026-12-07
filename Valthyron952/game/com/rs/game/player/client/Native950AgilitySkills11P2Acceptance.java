package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import io.netty.buffer.*;
import java.util.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 agility acceptance (29 Sep 2026). Reuses the pass-1 fixture (real encrypted clicks, real ticks, the collision
 * route finder, 1x XP) and checks, against the current RS3 wiki:
 * <ul>
 * <li>pins: every id pass 1 added is SHA-256 pinned and verified against the 2721 cache;</li>
 * <li>the pass-1 XP conflicts re-decided for the newer obstacle infoboxes (Edgeville stones 7.5, Shilo 1.3, grapple column 0);</li>
 * <li>every pass-2 shortcut row ("List of current shortcuts") crossed through the router at its wiki level and XP - including
 *     the God Wars Dungeon boulder, whose Agility action is the SECOND option [Lift, Squeeze past] (opcode 48) - with its
 *     quest gate (Priest in Peril is native, so enforced), grapple rule and a level refusal;</li>
 * </ul>
 * FAILS on master f15ca7d: none of the pass-2 rows, the option-2 route or the pins exist there.
 */
public final class Native950AgilitySkills11P2Acceptance {

 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950Agility.verifyCacheBindings();
  Native950AgilityCourses.rolls=Native950AgilitySkills11Acceptance.ALWAYS_PASS;
  Native950World.getInstance().execute(()->{try(Native950AgilitySkills11Acceptance.Fixture f=new Native950AgilitySkills11Acceptance.Fixture()){new Native950AgilitySkills11P2Acceptance(f).check();}return null;}).get(900,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS: SKILLS11P2 agility");
  System.exit(0);
 }

 final Native950AgilitySkills11Acceptance.Fixture f;final Player p;
 Native950AgilitySkills11P2Acceptance(Native950AgilitySkills11Acceptance.Fixture f){this.f=f;this.p=f.p;}

 void check(){
  pins();
  conflicts();
  shortcuts();
  dorgeshKaan();
  musicians();
  serenity();
  toys();
  insigniaAndPyramid();
  cape();
 }

 // ---- helpers ------------------------------------------------------------------------------------------------------
 static final int[] OBJECT_OPCODES={34,48,24,41,73,79};
 void click(WorldObject o,int option){ByteBuf bytes=Unpooled.buffer(10);bytes.writeByte((OBJECT_OPCODES[option-1]+f.clientCipher.getAsInt())&255);
  bytes.writeByte(o.getY()+128);bytes.writeByte(o.getY()>>>8);bytes.writeInt(o.getId());bytes.writeByte(o.getX()>>>8);bytes.writeByte(o.getX()+128);bytes.writeByte(0);
  f.channel.writeInbound(bytes);f.channel.runPendingTasks();require(f.transport.drainActions(f.input::handle)==1,"Encrypted object click not routed");f.clicks++;}

 /** The option index (1-based) whose label is the row's option, on the definition the client draws. */
 static int optionOf(Native950AgilityCourses.Obstacle row,WorldObject o){
  String[] options=row.shown(o).options;for(int i=0;i<options.length;i++)if(row.option.equalsIgnoreCase(options[i]))return i+1;return -1;
 }

 /** One obstacle through an encrypted click on the row's own option; returns the Agility XP gained. */
 double run(Native950AgilityCourses.Obstacle row){
  WorldObject object=f.find(row.id,row.x,row.y,row.plane);
  require(object.getType()==row.type&&object.getRotation()==row.rotation,"Wrong shape for "+row.id+" at "+row.x+","+row.y);
  int option=optionOf(row,object);
  require(option>=1&&Native950Agility.handles(object,option),"Missing binding "+row.id+" at "+row.x+","+row.y+" option "+option+" "+Arrays.toString(row.shown(object).options));
  f.walk(row.entry);
  WorldTile entry=Native950Agility.approach(p,object);
  require(entry!=null&&entry.matches(row.entry),"Wrong entrance for "+row.id+": "+entry+" expected "+row.entry);
  double before=p.getSkills().getXp(Skills.AGILITY);
  click(object,option);
  for(int t=0;t<120&&!p.getActionManager().hasSkillWorking();t++)f.tick();
  require(p.getActionManager().hasSkillWorking(),"Obstacle did not start "+row.id+"@"+row.x+","+row.y+" at "+p+" expected "+row.entry+" msgs "+f.last());
  for(int t=0;t<120&&p.getActionManager().hasSkillWorking();t++)f.tick();
  f.tick();
  require(!p.getActionManager().hasSkillWorking()&&row.end.matches(p),"Movement failed "+row.id+" at "+p+" expected "+row.end);
  require(!p.isLocked(),"Cleanup failed "+row.id);
  return p.getSkills().getXp(Skills.AGILITY)-before;
 }
 /** Clicks the row's option from its entrance and expects a refusal (no action, no XP, the given message). */
 void refused(Native950AgilityCourses.Obstacle row,String message){
  WorldObject object=f.find(row.id,row.x,row.y,row.plane);
  f.relocate(row.entry);double before=p.getSkills().getXp(Skills.AGILITY);int n=f.messages.size();
  click(object,optionOf(row,object));
  for(int t=0;t<6;t++)f.tick();
  require(!p.getActionManager().hasSkillWorking()&&row.entry.matches(p),"Not refused "+row.id+" at "+p);
  require(p.getSkills().getXp(Skills.AGILITY)==before,"Refused crossing paid XP "+row.id);
  boolean seen=false;for(int i=n;i<f.messages.size();i++)if(f.messages.get(i).equals(message))seen=true;
  require(seen,"Expected \""+message+"\" for "+row.id+", got "+f.messages.subList(n,f.messages.size()));
 }
 List<Native950AgilityCourses.Obstacle> p2Rows(){
  Set<String> keys=new LinkedHashSet<>();
  for(String[] r:Native950AgilityAssets.rows("agility-shortcuts-skills11p2-950.tsv"))keys.add(r[2]+"@"+r[3]+","+r[4]+","+r[5]+">"+r[12]+","+r[13]+","+r[14]);
  List<Native950AgilityCourses.Obstacle> out=new ArrayList<>();
  for(Native950AgilityCourses.Obstacle row:Native950AgilityCourses.OBSTACLES)
   if(row.course==Native950AgilityCourses.SHORTCUT&&keys.contains(row.id+"@"+row.x+","+row.y+","+row.plane+">"+row.entry.getX()+","+row.entry.getY()+","+row.entry.getPlane()))out.add(row);
  require(out.size()==keys.size(),"P2 rows loaded "+out.size()+" of "+keys.size());
  return out;
 }
 Native950AgilityCourses.Obstacle p2(int id,int entryX,int entryY){
  for(Native950AgilityCourses.Obstacle r:p2Rows())if(r.id==id&&r.entry.getX()==entryX&&r.entry.getY()==entryY)return r;
  throw new AssertionError("No P2 row "+id+" from "+entryX+","+entryY);
 }
 void near(double got,double want,String what){require(Math.abs(got-want)<1e-6,what+" paid "+got+" expected "+want);}

 // ---- checks -------------------------------------------------------------------------------------------------------
 /** P1: pass 1 left its object/sequence/item/NPC ids unpinned; every one is now SHA-256 pinned and verified. */
 void pins(){
  String[] keys={"object.12573","object.95626","object.5132","object.5139","object.10851","object.10855","object.3617","object.3608",
   "object.9303","object.112525","object.99391","item.6970","item.4179","item.2996","npc.3123","npc.1664","npc.437","npc.1055",
   "sequence.5713","sequence.5748","object.35390","object.84715","varbit.9547"};
  for(String k:keys){int d=k.indexOf('.');require(Native950AgilityAssets.pinned(k.substring(0,d),Integer.parseInt(k.substring(d+1))),"Not pinned: "+k);}
  System.out.println("PASS pins: "+keys.length+" sampled pass-1/pass-2 ids pinned and verified (Native950Agility.verifyCacheBindings)");
 }

 /** P1: the three pass-1 wiki conflicts now follow the obstacle infoboxes, which are the more recently corrected source. */
 void conflicts(){
  Native950AgilityCourses.Obstacle edge=null,shilo=null,column=null;
  for(Native950AgilityCourses.Obstacle r:Native950AgilityCourses.OBSTACLES){if(r.course!=Native950AgilityCourses.SHORTCUT)continue;
   if(r.id==127964)edge=r;if(r.id==10536)shilo=r;if(r.id==251)column=r;}
  near(edge.xp,7.5,"Edgeville Dungeon stepping stone row");near(shilo.xp,1.3,"Shilo Village stepping stone row");near(column.xp,0,"Grapple column row");
  f.level(15);near(run(edge),7.5,"Stepping Stone (Edgeville Dungeon)");
  f.level(32);near(run(shilo),1.3,"Stepping stone (Shilo Village)");
  System.out.println("PASS conflicts: Edgeville stones 7.5 (not 20), Shilo stone 1.3 (not 1.5), grapple column 0 (not 15)");
 }

 /** P1: the remaining "List of current shortcuts" rows, every one crossed through the router at its wiki level and XP. */
 void shortcuts(){
  List<Native950AgilityCourses.Obstacle> rows=p2Rows();
  p.getSkills().set(Skills.RANGE,99);p.getSkills().set(Skills.STRENGTH,99);
  f.equip(Equipment.SLOT_WEAPON,9174);f.equip(Equipment.SLOT_ARROWS,9419);
  // Priest in Peril is native: the statue refuses eastbound until it is complete.
  Native950QuestProgress.clear(p,Native950AgilitySkills11P2.PRIEST_IN_PERIL);
  Native950AgilityCourses.Obstacle statue=p2(102085,3422,3480);f.level(65);
  refused(statue,"You need to have completed Priest in Peril to enter Morytania.");
  Native950QuestProgress.set(p,Native950AgilitySkills11P2.PRIEST_IN_PERIL,60,0);
  require(Native950QuestRegistry.status(p,Native950AgilitySkills11P2.PRIEST_IN_PERIL)==2,"Priest in Peril not complete");
  // One level below: refused (Gemstone cavern crevice, 94).
  Native950AgilityCourses.Obstacle crevice=p2(106643,2974,8979);f.level(93);f.relocate(crevice.entry);
  require(!Native950Agility.start(p,f.find(crevice.id,crevice.x,crevice.y,crevice.plane),crevice.entry),"Level 93 used the level-94 crevice");
  // The God Wars Dungeon boulder is routed on its SECOND option, and option 1 (Lift, Strength) is not an Agility row.
  Native950AgilityCourses.Obstacle boulder=p2(35390,2908,3708);WorldObject rock=f.find(boulder.id,boulder.x,boulder.y,boulder.plane);
  require(optionOf(boulder,rock)==2&&Native950Agility.handles(rock,2)&&!Native950Agility.handles(rock,1),"GWD boulder is not an option-2 Agility row");
  // SKILLS15 agility: Troll Stronghold became native after pass 2 (Native950QuestRegistry.implemented(113)), so its rows are
  // now enforced: refused before the quest, crossed after it (the pinned ungated crossing predates the native quest).
  Native950AgilityCourses.Obstacle handholds=p2(26323,2928,3757);f.level(60);
  Native950QuestProgress.clear(p,Native950AgilitySkills11P2.TROLL_STRONGHOLD);
  refused(handholds,"You need to have completed Troll Stronghold to use this shortcut.");
  Native950AgilitySkills15Acceptance.completeQuest(p,Native950AgilitySkills11P2.TROLL_STRONGHOLD);
  int driven=0,optionTwo=0;double total=0;Set<String> objects=new LinkedHashSet<>();
  for(Native950AgilityCourses.Obstacle row:rows){
   World.getRegion(row.entry.getRegionId(),true);World.getRegion(row.end.getRegionId(),true);
   require(World.isFloorFree(row.entry.getPlane(),row.entry.getX(),row.entry.getY(),1),"Blocked entrance "+row.id+" "+row.entry);
   require(World.isFloorFree(row.end.getPlane(),row.end.getX(),row.end.getY(),1),"Blocked endpoint "+row.id+" "+row.end);
   f.level(row.level);f.relocate(row.entry);
   if(optionOf(row,f.find(row.id,row.x,row.y,row.plane))==2)optionTwo++;
   double gained=run(row);driven++;total+=gained;objects.add(row.id+"@"+row.x+","+row.y);
   near(gained,row.xp,"Shortcut "+row.id+"@"+row.x+","+row.y+" from "+row.entry);
  }
  require(optionTwo==2,"Expected both GWD boulder directions on option 2, got "+optionTwo);
  // Wiki values of a sample of the new rows.
  near(p2(12127,2400,4402).level,46,"Jutting wall west level");near(p2(12127,2408,4396).level,66,"Jutting wall east level");
  near(p2(84715,1064,652).xp,10,"Monastery 60");near(p2(84715,1096,625).xp,15,"Monastery 70");near(p2(84715,1130,611).xp,20,"Monastery 80");near(p2(84715,1149,688).xp,25,"Monastery 90");
  near(p2(78599,3221,9556).xp,3,"Lumbridge Swamp Caves stepping stone");near(p2(34889,2930,3681).xp,8,"Trollheim/Wilderness cliffside");
  near(p2(20420,3433,9495).level,79,"Kalphite tunnel 79");near(p2(20419,3427,9503).level,55,"Kalphite tunnel 55");
  f.equip(Equipment.SLOT_WEAPON,-1);f.equip(Equipment.SLOT_ARROWS,-1);
  System.out.println("PASS pass-2 shortcuts: "+objects.size()+" objects, "+driven+" routed crossings ("+optionTwo+" on option 2), "+total+" XP, PiP gate, level gate");
 }

 // ---- Dorgesh-Kaan Agility Course ----------------------------------------------------------------------------------
 Native950AgilityCourses.Obstacle dk(int stage,int x){
  for(Native950AgilityCourses.Obstacle r:Native950AgilityCourses.OBSTACLES)
   if(r.course==Native950AgilityDorgeshKaan.COURSE&&r.stage==stage&&(x<0||r.x==x)&&(stage!=90||r.entry.getPlane()==p.getPlane()))return r;
  throw new AssertionError("No Dorgesh-Kaan row "+stage+" x "+x);
 }
 double xp(int skill){return p.getSkills().getXp(skill);}
 double route(int from,int to){double g=0;for(int s=from;s<=to;s++)g+=run(dk(s,-1));return g;}

 /**
  * Dorgesh-Kaan Agility Course: an Agility-route lap is 380 out + 380 back + 4,740 from Turgall = 5,500; a grapple-route lap is
  * 54 + 108 Agility, 54 + 54 + 1,142 = 1,250 Ranged and 108 Strength; heavy parts cannot come back by grapple; a cable fall drops
  * the player to the lower level for 100 LP and destroys the part; a mithril grapple can break (1/25).
  */
 void dorgeshKaan(){
  f.clearInventory();f.equip(Equipment.SLOT_WEAPON,-1);f.equip(Equipment.SLOT_ARROWS,-1);
  f.level(80);p.getSkills().set(Skills.RANGE,80);p.getSkills().set(Skills.STRENGTH,80);p.setHitpoints(p.getMaxHitpoints());
  require(Native950AgilityCourses.course(Native950AgilityCourses.DORGESH_KAAN).required==80,"Dorgesh-Kaan level");
  f.relocate(new WorldTile(2742,5239,2));
  com.rs.game.npc.NPC turgall=com.rs.game.npc.NPC.createNative950Diagnostic(Native950AgilityDorgeshKaan.TURGALL,new WorldTile(2741,5241,2));
  int helpOption=-1;for(int o=1;o<=5;o++)if(Native950AgilitySkills11.handlesNpc(turgall,o)&&"Help".equalsIgnoreCase(turgall.getNative950MenuOption(o)))helpOption=o;
  require(helpOption>0,"Turgall Help not claimed");
  Native950AgilitySkills11.interactNpc(p,turgall,helpOption,null);
  require(p.getInventory().containsItem(Native950AgilityDorgeshKaan.SPANNER,1),"Turgall gave no spanner");
  int heavy=Native950AgilityDorgeshKaan.HEAVY[Native950AgilityDorgeshKaan.requested(p,true)];
  // Below 80: refused.
  Native950AgilityCourses.Obstacle cable=dk(0,-1);f.level(79);f.relocate(cable.entry);
  require(!Native950Agility.start(p,f.find(cable.id,cable.x,cable.y,cable.plane),cable.entry),"Level 79 used the Dorgesh-Kaan course");
  f.level(80);f.relocate(new WorldTile(2742,5239,2));
  double a0=xp(Skills.AGILITY);int walked=f.relocations;
  run(dk(90,2742));
  near(route(0,7),380,"Agility Course Route out");
  run(dk(90,2702));                                       // down to the south-west generator
  WorldObject boiler=f.find(Native950AgilityDorgeshKaan.BOILER,2702,5190,2);
  click(boiler,1);for(int t=0;t<12&&!p.getInventory().containsItem(heavy,1);t++)f.tick();
  require(p.getInventory().containsItem(heavy,1),"No heavy part from the boiler: "+f.last());
  Native950AgilityCourses.Obstacle up=null;for(Native950AgilityCourses.Obstacle r:Native950AgilityCourses.OBSTACLES)if(r.course==17&&r.stage==90&&r.id==22650&&r.x==2702)up=r;
  run(up);
  // A heavy part cannot come back on the grapple route.
  p.getSkills().set(Skills.RANGE,80);f.equip(Equipment.SLOT_WEAPON,9174);f.equip(Equipment.SLOT_ARROWS,9419);
  Native950AgilityCourses.Obstacle pylonBack=dk(30,-1);f.relocate(pylonBack.entry);
  require(!Native950Agility.start(p,f.find(pylonBack.id,pylonBack.x,pylonBack.y,pylonBack.plane),pylonBack.entry),"Heavy part carried on the grapple route");
  f.equip(Equipment.SLOT_WEAPON,-1);f.equip(Equipment.SLOT_ARROWS,-1);
  f.relocate(up.end);
  near(route(10,17),380,"Agility Course Route back");
  run(dk(90,2742));                                       // down to Turgall
  Native950AgilitySkills11.interactNpc(p,turgall,helpOption,null);
  require(!p.getInventory().containsItem(heavy,1),"Turgall kept no part");
  near(xp(Skills.AGILITY)-a0,5500,"Dorgesh-Kaan Agility-route lap (380 + 380 + 4,740)");
  require(f.relocations==walked,"The Agility-route lap was not walked: "+(f.relocations-walked)+" relocations");
  require(Native950AgilityProgress.laps(p,Native950AgilityCourses.DORGESH_KAAN)==1,"Dorgesh-Kaan delivery not counted");
  // Ranged Grapple Route both ways with a delicate part: 162 Agility, 1,250 Ranged, 108 Strength.
  int delicate=Native950AgilityDorgeshKaan.DELICATE[Native950AgilityDorgeshKaan.requested(p,false)];
  f.equip(Equipment.SLOT_WEAPON,9174);f.equip(Equipment.SLOT_ARROWS,9419);
  double a1=xp(Skills.AGILITY),r1=xp(Skills.RANGE),s1=xp(Skills.STRENGTH);walked=f.relocations;
  run(dk(90,2742));
  near(route(20,22),54,"Grapple route out");
  run(dk(90,2702));
  WorldObject console=f.find(Native950AgilityDorgeshKaan.CONSOLE,2701,5191,2);
  click(console,1);for(int t=0;t<12&&!p.getInventory().containsItem(delicate,1);t++)f.tick();
  require(p.getInventory().containsItem(delicate,1),"No delicate part from the console: "+f.last());
  run(up);
  near(route(30,32),108,"Grapple route back");
  run(dk(90,2742));
  Native950AgilitySkills11.interactNpc(p,turgall,helpOption,null);
  require(f.relocations==walked,"The grapple lap was not walked: "+(f.relocations-walked)+" relocations");
  near(xp(Skills.AGILITY)-a1,162,"Grapple lap Agility");near(xp(Skills.RANGE)-r1,1250,"Grapple lap Ranged");near(xp(Skills.STRENGTH)-s1,108,"Grapple lap Strength");
  // A mithril grapple can break (1/25).
  Native950AgilityCourses.rolls=Native950AgilitySkills11Acceptance.ALWAYS_FAIL;
  Native950AgilityDorgeshKaan.pylon(p);Native950AgilityCourses.rolls=Native950AgilitySkills11Acceptance.ALWAYS_PASS;
  require(p.getEquipment().getItem(Equipment.SLOT_ARROWS)==null,"Mithril grapple did not break on a 1/25 roll");
  f.equip(Equipment.SLOT_WEAPON,-1);
  // A cable fall: lower level, about 100 LP, the carried part destroyed.
  p.getInventory().addItem(heavy,1);p.setHitpoints(p.getMaxHitpoints());int hp=p.getHitpoints();
  Native950AgilityCourses.Obstacle back=dk(17,-1);f.relocate(back.entry);
  Native950AgilityCourses.rolls=Native950AgilitySkills11Acceptance.ALWAYS_FAIL;
  require(Native950Agility.start(p,f.find(back.id,back.x,back.y,back.plane),back.entry),"Failing cable did not start");
  for(int t=0;t<6;t++)f.tick();
  Native950AgilityCourses.rolls=Native950AgilitySkills11Acceptance.ALWAYS_PASS;
  require(p.getPlane()==0,"Cable fall did not drop to the lower level: "+p);
  require(hp-p.getHitpoints()==10,"Cable fall dealt "+(hp-p.getHitpoints())+" hit points, expected 10 (100 LP)");
  require(!p.getInventory().containsItem(heavy,1),"The part survived the fall");
  p.setHitpoints(p.getMaxHitpoints());
  System.out.println("PASS Dorgesh-Kaan: Agility lap 380+380+4740=5500, grapple lap 162 A / 1250 R / 108 S, level 80, heavy part refused on the grapple, fall to the lower level, grapple break");
 }

 // ---- resting beside a musician -----------------------------------------------------------------------------------
 /** Energy #Musicians: "Listening To a Musician - 25 seconds to restore from 0-100" at level 1 (resting 35 s). */
 void musicians(){
  f.level(1);f.relocate(new WorldTile(3222,3218,0));
  com.rs.game.npc.NPC musician=com.rs.game.npc.NPC.createNative950Diagnostic(29,new WorldTile(3223,3218,0));
  require(Native950AgilitySkills11.handlesNpc(musician,1),"Musician Listen to not claimed");
  p.setRunEnergy(0);
  Native950AgilitySkills11.interactNpc(p,musician,1,null);
  require(Native950AgilityRest.listening(p),"Not listening to the musician: "+f.last());
  for(int t=0;t<10;t++)f.tick();
  int listened=p.getRunEnergy();
  p.getActionManager().forceStop();require(!p.isResting(),"Still resting after stop");
  p.setRunEnergy(0);require(Native950AgilityRest.toggle(p)==null,"Toggle Rest refused");
  for(int t=0;t<10;t++)f.tick();
  int rested=p.getRunEnergy();p.getActionManager().forceStop();
  // 10 ticks = 6 s: musician 6/25 = 24%, rest 6/35 = 17% (floor of the accumulated per-tick rate).
  require(listened==24&&rested==17,"Musician "+listened+"% / rest "+rested+"% in 10 ticks at level 1, expected 24 / 17");
  p.setRunEnergy(100);
  System.out.println("PASS musicians: Listen to rests at the musician rate (24% vs 17% resting in 6 s at level 1)");
 }

 // ---- serenity posts ---------------------------------------------------------------------------------------------
 /** Serenity posts: 75 Agility; matched pose 9.9 XP every 2 ticks at 75 (19.3 at 99), any other pose a tenth. */
 void serenity(){
  WorldObject post=f.find(Native950AgilitySerenity.POST,2193,3403,1);
  WorldTile stand=Native950AgilitySerenity.stand(post);World.getRegion(post.getRegionId(),true);
  require(World.isFloorFree(1,stand.getX(),stand.getY(),1),"The serenity post's bank tile is blocked "+stand);
  f.level(74);f.relocate(stand);click(post,1);for(int t=0;t<4;t++)f.tick();
  require(Native950AgilitySerenity.balancing(p)==null,"Level 74 balanced on a serenity post");
  f.level(75);click(post,1);for(int t=0;t<3;t++)f.tick();
  Native950AgilitySerenity.Balance b=Native950AgilitySerenity.balancing(p);
  require(b!=null&&new WorldTile(2193,3403,1).matches(p),"Not balancing on the post: "+p+" "+f.last());
  require(Native950AgilitySerenity.pose(p,b.hefin),"Pose not set");
  double before=xp(Skills.AGILITY);for(int t=0;t<4;t++)f.tick();
  near(xp(Skills.AGILITY)-before,2*9.9,"Serenity post, matching pose, level 75, 4 ticks");
  require(Native950AgilitySerenity.pose(p,(b.hefin+1)%4),"Pose not changed");
  before=xp(Skills.AGILITY);for(int t=0;t<4;t++)f.tick();
  near(xp(Skills.AGILITY)-before,2*0.99,"Serenity post, other pose, level 75, 4 ticks");
  near(Native950AgilitySerenity.xp(99,true),19.3,"Serenity post at 99");
  p.getActionManager().forceStop();
  System.out.println("PASS serenity posts: level 75 gate, 9.9 per 2 ticks matched, 0.99 unmatched, 19.3 at 99");
 }

 // ---- clockwork toys and silverhawk feathers ---------------------------------------------------------------------------
 /** Toy mouse 3 XP (chart 60/250), clockwork suit 12.5 XP even on a failed catch (level 30, chart 180/250), silverhawk charges. */
 void toys(){
  f.clearInventory();f.level(1);f.relocate(new WorldTile(3222,3218,0));
  require(Native950AgilityToys.handlesItem(7767,com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(7767).inventoryOptions[0]),"Toy mouse Wind not claimed");
  p.getInventory().addItem(7767,1);int slot=p.getInventory().getItems().getThisItemSlot(7767);
  Native950AgilityToys.item(p,slot,7767,"Wind");require(p.getInventory().containsItem(7769,1),"Toy mouse not wound");
  com.rs.game.npc.NPC mouse=Native950AgilityToys.release(p,p.getInventory().getItems().getThisItemSlot(7769),false);
  require(mouse!=null&&!p.getInventory().containsItem(7769,1),"Toy mouse not released");
  require(Native950AgilitySkills11.handlesNpc(mouse,1),"Toy mouse Pick-up not claimed");
  double before=xp(Skills.AGILITY);Native950AgilitySkills11.interactNpc(p,mouse,1,null);
  near(xp(Skills.AGILITY)-before,3,"Toy mouse catch");require(p.getInventory().containsItem(7767,1)&&mouse.hasFinished(),"Toy mouse not caught back");
  near(Native950AgilityToys.success(false,1),Native950AgilityFailure.chartSuccess(1,60,250),"Toy mouse chart");
  // Clockwork suit: level 30; a failed catch still pays 12.5.
  p.getInventory().addItem(10596,1);com.rs.game.npc.NPC suit=Native950AgilityToys.release(p,p.getInventory().getItems().getThisItemSlot(10596),true);
  f.level(29);before=xp(Skills.AGILITY);Native950AgilitySkills11.interactNpc(p,suit,1,null);
  require(xp(Skills.AGILITY)==before&&!suit.hasFinished(),"Level 29 caught the clockwork suit");
  f.level(30);Native950AgilityCourses.rolls=Native950AgilitySkills11Acceptance.ALWAYS_FAIL;before=xp(Skills.AGILITY);
  Native950AgilitySkills11.interactNpc(p,suit,1,null);Native950AgilityCourses.rolls=Native950AgilitySkills11Acceptance.ALWAYS_PASS;
  near(xp(Skills.AGILITY)-before,12.5,"Clockwork suit failed catch");require(!suit.hasFinished(),"A failed catch removed the suit");
  before=xp(Skills.AGILITY);Native950AgilitySkills11.interactNpc(p,suit,1,null);
  near(xp(Skills.AGILITY)-before,12.5,"Clockwork suit catch");require(suit.hasFinished()&&p.getInventory().containsItem(10595,1),"Clockwork suit not caught back");
  // Silverhawk feathers: one charge each; a minute of running spends one for 10% of a small XP lamp (rounded down).
  f.clearInventory();p.getInventory().addItem(30920,1);p.getInventory().addItem(30915,5);
  Native950AgilityToys.item(p,p.getInventory().getItems().getThisItemSlot(30915),30915,"Charge boots");
  require(Native950AgilityToys.charges(p)==5&&!p.getInventory().containsItem(30915,1),"Silverhawk boots not charged: "+Native950AgilityToys.charges(p));
  p.getInventory().deleteItem(30920,1);f.equip(Equipment.SLOT_FEET,30920);
  near(Native950AgilityToys.chargeXp(1),Math.floor(Native950XpLamps.reward(Skills.AGILITY,1,0)*0.1),"Silverhawk charge XP at 1");
  f.level(50);double charge=Native950AgilityToys.chargeXp(50);
  for(int i=0;i<Native950AgilityToys.RUN_TICKS_PER_CHARGE-1;i++)Native950AgilityToys.tickRunning(p);
  before=xp(Skills.AGILITY);p.setRun(true);p.addWalkSteps(p.getX()+4,p.getY(),8,false);f.tick();f.tick();p.resetWalkSteps();
  near(xp(Skills.AGILITY)-before,charge,"A minute of running in charged silverhawk boots (level 50)");
  require(Native950AgilityToys.charges(p)==4,"Charge not spent: "+Native950AgilityToys.charges(p));
  f.equip(Equipment.SLOT_FEET,-1);Native950AgilityProgress.set(p,Native950AgilityToys.SILVERHAWK_SLOT,0);
  System.out.println("PASS toys: toy mouse 3, clockwork suit 12.5 (level 30, pays on a failed catch), silverhawk charge "+charge+" XP at 50");
 }

 // ---- collector's insignia, Agility Pyramid reward/warning ------------------------------------------------------------
 void insigniaAndPyramid(){
  f.clearInventory();f.equip(Equipment.SLOT_POCKET,Native950AgilitySkills11P2.COLLECTORS_INSIGNIA);
  near(Native950AgilitySkills11P2.lapBonus(p,205),225.5,"Charged insignia on the Ape Atoll 205 lap bonus (+10%)");
  require(Native950CollectorsInsignia.remaining(p,Native950CollectorsInsignia.active(p))==199,"Insignia activation not counted on the item");
  Native950CollectorsInsignia.setRemaining(p,Native950CollectorsInsignia.active(p),0);
  near(Native950AgilitySkills11P2.lapBonus(p,205),215.3,"Uncharged insignia (+5%)");
  // A routed Ape Atoll lap with the charged insignia: 410 obstacles + 225.5.
  Native950CollectorsInsignia.setRemaining(p,Native950CollectorsInsignia.active(p),200);
  f.equip(Equipment.SLOT_WEAPON,Native950AgilitySkills11.NINJA_GREEGREE);f.level(70);
  double before=xp(Skills.AGILITY);
  for(int s=0;s<=5;s++)for(Native950AgilityCourses.Obstacle r:Native950AgilityCourses.OBSTACLES)if(r.course==Native950AgilityCourses.APE_ATOLL&&r.stage==s){run(r);break;}
  near(xp(Skills.AGILITY)-before,410+225.5,"Ape Atoll lap with a charged collector's insignia");
  f.equip(Equipment.SLOT_WEAPON,-1);f.equip(Equipment.SLOT_POCKET,-1);
  // Agility Pyramid: the doorway warns once when the top was not claimed.
  near(Native950AgilitySkills11P2.pyramidTopCoins(p),1000,"Simon pays 1,000 per top without the elite Desert achievements");
  require(Native950AgilitySkills11P2.pyramidLeaveWarning(p,true,false)!=null,"No warning when leaving without the top");
  require(Native950AgilitySkills11P2.pyramidLeaveWarning(p,true,false)==null,"The second doorway use was refused");
  require(Native950AgilitySkills11P2.pyramidLeaveWarning(p,true,true)==null,"Warned although the top was claimed");
  System.out.println("PASS insignia +10%/+5% on lap bonuses (Ape Atoll lap 635.5), pyramid leave warning, Simon 1,000");
 }

 /** Agility cape: 99,000 (92,000 with a ring of charos (a)) from Cap'n Izzy No-Beard at 99 Agility, with the hood. */
 void cape(){
  f.clearInventory();f.level(98);
  com.rs.game.npc.NPC izzy=com.rs.game.npc.NPC.createNative950Diagnostic(Native950AgilityArena.CAPN_IZZY,new WorldTile(2807,3191,0));
  int talk=-1;for(int o=1;o<=5;o++)if("Talk to".equalsIgnoreCase(izzy.getNative950MenuOption(o)))talk=o;
  require(talk>0&&Native950AgilitySkills11.handlesNpc(izzy,talk),"Cap'n Izzy Talk to not claimed");
  p.getInventory().addItem(995,200000);
  require(!Native950AgilityCape.buyCape(p),"Level 98 bought the Agility cape");
  f.level(99);
  require(Native950AgilityCape.buyCape(p)&&p.getInventory().getAmountOf(995)==101000,"Agility cape not sold for 99,000");
  require(p.getInventory().containsItem(Native950AgilityCape.CAPE,1)&&p.getInventory().containsItem(Native950AgilityCape.HOOD,1),"No cape and hood");
  f.equip(Equipment.SLOT_RING,Native950AgilityCape.RING_OF_CHAROS_A);
  require(Native950AgilityCape.buyCape(p)&&p.getInventory().getAmountOf(995)==9000,"Ring of charos (a) price is not 92,000");
  f.equip(Equipment.SLOT_RING,-1);f.clearInventory();
  System.out.println("PASS Agility cape: Cap'n Izzy Talk to, 99 required, 99,000 / 92,000 with a ring of charos (a), cape + hood");
 }

 static void require(boolean b,String message){if(!b)throw new AssertionError(message);}
}
