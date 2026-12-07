package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.util.*;
import static com.rs.game.player.client.Native950TutorialIsland.Lesson;

/** Modern2018 island lessons. Dialogue/stages belong to TutorialIsland; completed receipts alone advance them.
 * Tutorial action durations and accelerated WC/Fishing XP have no published numeric source: ordinary four-tick
 * gathering/cooking, two-tick mixing and ordinary baseXP are explicit conservative policies. */
public final class Native950TutorialIslandLessons {
 public static final int LOG=42297, RAW=42298, BURNT=42299, FLOUR=42300, POT=42301, WATER=42302, BUCKET=42303;
 public static final int SHRIMP=315, DOUGH=2307, BREAD=2309, FIRE=110942;
 private static final Map<WorldObject,Player> FIRES=new IdentityHashMap<>();
 private static Object verified;
 // Exact paired-cache placements: trunkId,x,y,rotation,upperCanopyId. Map files are pinned with the definitions.
 // 952: regenerated from cache 2779 (tree on plane 0, its crown one tile south-west on plane 1).
 private static final int[][] CANOPIES={
  {110926,3774,4229,2,84030},
  {110926,3779,4268,2,84039},
  {110926,3792,4283,0,84030},
  {110926,3803,4264,0,40303},
  {110926,3804,4240,1,84030},
  {110926,3812,4252,2,84030},
  {110926,3812,4260,3,84030},
  {110926,3820,4238,0,84056},
  {110926,3829,4225,0,84039},
  {110926,3842,4277,2,40303},
  {110926,3853,4235,0,38789},
  {110927,3781,4283,0,84033},
  {110927,3786,4230,3,84040},
  {110927,3851,4244,3,39136},
  {110928,3800,4272,3,84032},
  {110928,3802,4220,3,84032},
  {110928,3803,4228,0,84032},
  {110928,3804,4235,0,84032},
  {110928,3836,4227,3,84058},
  {110928,3845,4265,1,38791},
  {110928,3849,4229,0,38791},
  {110928,3853,4260,0,40313},
  {110929,3787,4243,0,84059},
  {110929,3792,4249,1,84042},
  {110929,3803,4250,1,84032},
  {110929,3810,4255,2,78754},
  {110930,3772,4232,3,84050},
  {110930,3776,4248,1,84050},
  {110930,3788,4239,3,78753},
  {110930,3789,4250,0,84060},
  {110930,3808,4221,0,84060},
  {110930,3815,4246,1,78753},
  {110930,3816,4259,1,84050},
  {110930,3819,4253,2,84060},
  {110930,3823,4235,1,84050},
  {110930,3834,4282,1,84051},
  {110930,3852,4232,3,40320},
  {110931,3781,4252,3,84052},
  {110931,3784,4232,2,84035},
  {110931,3800,4240,2,84044},
  {110931,3805,4243,1,84044},
  {110931,3809,4265,2,84044},
  {110931,3811,4226,1,84035},
  {110931,3822,4284,0,84044},
  {110931,3837,4257,0,84062},
  {110931,3847,4261,1,38842},
  {110932,3771,4222,2,84045},
  {110932,3781,4266,1,84045},
  {110932,3784,4254,2,84063},
  {110932,3796,4247,2,84063},
  {110932,3797,4231,3,84045},
  {110932,3805,4275,0,84045},
  {110932,3814,4280,0,84063},
  {110932,3826,4286,1,84063},
  {110932,3833,4271,1,84045},
  {110932,3837,4279,0,84063},
  {110932,3841,4281,3,39100},
  {110932,3852,4239,0,40300},
  {110933,3771,4227,0,84065},
  {110933,3777,4279,0,84065},
  {110933,3778,4246,2,84038},
  {110933,3778,4262,2,84038},
  {110933,3796,4281,3,84037},
  {110933,3799,4234,1,84046},
  {110933,3836,4242,0,84038},
 };
 static boolean upperCanopy(WorldObject crown,int viewerPlane){
  if(viewerPlane!=0||crown==null||crown.getPlane()!=1||crown.getType()!=10)return false;
  for(int[] row:CANOPIES)if(crown.getX()==row[1]-1&&crown.getY()==row[2]-1&&crown.getRotation()==row[3]&&crown.getId()==row[4])return true;
  return false;
 }
 private static WorldObject canopy(WorldObject tree){
  if(!tree(tree))return null;
  for(int[] row:CANOPIES)if(tree.getId()==row[0]&&tree.getX()==row[1]&&tree.getY()==row[2]&&tree.getRotation()==row[3]){
   WorldTile tile=new WorldTile(row[1]-1,row[2]-1,1);World.getRegion(tile.getRegionId(),true);
   WorldObject crown=World.getObjectWithType(tile,10);if(crown==null||crown.getId()!=row[4]||crown.getRotation()!=row[3])return null;
   WorldObject[] originals=World.getRegion(tile.getRegionId()).getAllObjects(1,tile.getX()&63,tile.getY()&63);
   if(originals!=null)for(WorldObject original:originals)if(original==crown)return crown;
   return null;
  }
  return null;
 }
 private static void fell(WorldObject tree){
  final WorldObject crown=canopy(tree),stump=new WorldObject(tree.getId()+8,tree.getType(),tree.getRotation(),tree);
  final int treeId=tree.getId(),crownId=crown==null?-1:crown.getId(),crownRotation=crown==null?-1:crown.getRotation();
  World.spawnObject(stump);if(crown!=null)World.removeObject(crown);
  WorldTasksManager.schedule(new WorldTask(){public void run(){
   if(!current(stump))return;
   World.removeObject(stump);
   if(current(tree)&&tree.getId()==treeId&&crown!=null&&crown.getId()==crownId&&crown.getRotation()==crownRotation&&World.getObjectWithType(crown,10)==null)World.spawnObject(crown);
  }},14);
 }
 private Native950TutorialIslandLessons(){}
 public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/tutorial-island-lessons-950.properties");verified=Cache.STORE;}
 static boolean surface(WorldTile t){return t!=null&&t.getPlane()==0&&t.getX()>=3770&&t.getX()<=3860&&t.getY()>=4220&&t.getY()<=4290;}
 static boolean cave(WorldTile t){return t!=null&&t.getPlane()==0&&t.getX()>=3648&&t.getX()<=3705&&t.getY()>=4295&&t.getY()<=4340;}
 static boolean current(WorldObject o){return o!=null&&World.getObjectWithType(o,o.getType())==o;}
 static boolean tree(WorldObject o){return o!=null&&surface(o)&&o.getId()>=110926&&o.getId()<=110933&&(o.getType()==10||o.getType()==11);}
 static boolean sink(WorldObject o){return o!=null&&o.getId()==110943&&surface(o);}
 static boolean range(WorldObject o){return o!=null&&o.getId()==110944&&surface(o);}
 static boolean fire(WorldObject o){FIRES.keySet().removeIf(f->!current(f));return o!=null&&o.getId()==FIRE&&surface(o)&&FIRES.containsKey(o)&&current(o);}
 static boolean ready(Player p){return Native950TutorialIsland.active(p)&&Native950QuestExchange.ready(p)&&!p.hasWalkSteps()&&p.getNextWorldTile()==null&&!p.isUnderCombat();}
 static boolean free(Player p){return ready(p)&&p.getActionManager().getAction()==null&&!p.getDialogueManager().hasDialogue()&&Native950ArchaeologyUi.view(p)==null&&Native950InventionScreens.central(p)==null;}
 public static boolean handlesObject(Player p,WorldObject o,int option){boolean ok=Native950TutorialIsland.active(p)&&option==1&&(tree(o)||sink(o)||range(o));
  // 952: a tutorial tree that is refused says why in the console (cache 2779 has trees the 950 table lacks).
  if(!ok&&o!=null&&option==1&&o.getId()>=110926&&o.getId()<=110933)System.out.println("[Valthyron952] Tutorial tree "+o.getId()+" at "+o.getX()+","+o.getY()+","+o.getPlane()+" type "+o.getType()+" not handled: tutorial active="+Native950TutorialIsland.active(p)+" phase="+Native950TutorialIsland.phase(p)+" onSurface="+surface(o));
  return ok;}
 public static boolean object(Player p,WorldObject o,int option){if(!handlesObject(p,o,option))return false;verify();if(!free(p)||!current(o)||!Native950Mining.inReach(p,o))return true;
  if(tree(o)){if(Native950TutorialIsland.allowed(p,Lesson.LOG))start(p,new Work(p,Lesson.LOG,o,null,-1,-1));else why952(p,Lesson.LOG,null);return true;}
  if(sink(o)){int s=Native950QuestExchange.findOrdinary(p,BUCKET);if(s<0)p.sendMessage("You need an empty bucket to fill with water.");else use(p,s,o);return true;}
  int s=Native950QuestExchange.findOrdinary(p,DOUGH);if(s<0)s=Native950QuestExchange.findOrdinary(p,RAW);
  if(s<0)p.sendMessage("You don't have any cooking ingredients. Talk to the master chef to learn how to bake bread.");else use(p,s,o);return true;
 }
 public static boolean handlesNpc(Player p,NPC n,int option){return Native950TutorialIsland.active(p)&&option==1&&n!=null&&n.getId()==25285&&surface(n);}
 public static boolean npc(Player p,NPC n,int option){if(!handlesNpc(p,n,option))return false;verify();if(free(p)&&Native950TutorialIsland.allowed(p,Lesson.SHRIMP_CAUGHT)&&World.containsNPC(n)&&!n.hasFinished()&&p.withinDistance(n,2))start(p,new Work(p,Lesson.SHRIMP_CAUGHT,null,n,-1,-1));else why952(p,Lesson.SHRIMP_CAUGHT,n);return true;}
 /** 952: says why a lesson action was refused instead of doing nothing. */
 static void why952(Player p,Lesson l,WorldTile target){int s=Native950TutorialIsland.phase(p);String m=!ready(p)?"You can't do that right now.":p.getActionManager().getAction()!=null?null:p.getDialogueManager().hasDialogue()?"Finish the conversation first.":!Native950TutorialIsland.allowed(p,l)?(s<Native950TutorialIsland.LOG?"Talk to the survival expert first.":s==Native950TutorialIsland.LOG?"Chop down a tree first.":s==Native950TutorialIsland.FIRE?"Light a fire first: click the logs in your backpack and choose Light.":"You can't do that at this point of the tutorial."):target!=null&&!p.withinDistance(target,2)?"You need to stand next to it.":"Nothing interesting happens.";if(m!=null)p.sendMessage(m);System.out.println("[Valthyron952] Tutorial lesson "+l+" refused for "+p.getUsername()+" in phase "+s+" at "+p.getX()+","+p.getY()+(m==null?" (busy)":": "+m));}
 public static boolean handlesItem(Player p,int id,String option){return Native950TutorialIsland.active(p)&&(id==LOG&&("Light".equalsIgnoreCase(option)||"Craft".equalsIgnoreCase(option))||(id==WATER||id==FLOUR)&&"Empty".equalsIgnoreCase(option));}
 public static boolean item(Player p,int slot,String option){Item i=slot>=0&&slot<28?p.getInventory().getItem(slot):null;if(i==null||!handlesItem(p,i.getId(),option))return false;verify();if(!free(p))return true;
  if(i.getId()==LOG){if("Craft".equalsIgnoreCase(option)){p.sendMessage("After you leave Tutorial Island, you'll be able to use your Fletching skill to craft bows and arrows. For now, choose Light.");return true;}if(Native950TutorialIsland.allowed(p,Lesson.FIRE)){if(!clearFire(p))p.sendMessage("You can't light a fire here.");else start(p,new Work(p,Lesson.FIRE,null,null,slot,-1));}return true;}
  final Item selected=i;int next=i.getId()==WATER?BUCKET:POT;
  Native950QuestExchange.exchangeSlot(p,slot,i.getId(),new Item[]{new Item(next)},()->0,()->free(p)&&p.getInventory().getItem(slot)==selected,()->{});return true;
 }
 public static boolean pair(Player p,int a,int b){if(!Native950TutorialIsland.active(p)||a<0||a>=28||b<0||b>=28||a==b)return false;Item x=p.getInventory().getItem(a),y=p.getInventory().getItem(b);if(x==null||y==null||!(x.getId()==FLOUR&&y.getId()==WATER||x.getId()==WATER&&y.getId()==FLOUR))return false;verify();if(free(p)&&Native950TutorialIsland.allowed(p,Lesson.DOUGH))start(p,new Work(p,Lesson.DOUGH,null,null,a,b));return true;}
 public static boolean handlesUse(Player p,int id,WorldObject o){return Native950TutorialIsland.active(p)&&(sink(o)&&(id==BUCKET||id==WATER||id==FLOUR)||(range(o)||fire(o))&&(id==RAW||id==SHRIMP||id==BURNT||id==DOUGH||id==LOG));}
 public static boolean use(Player p,int slot,WorldObject o){Item i=slot>=0&&slot<28?p.getInventory().getItem(slot):null;if(i==null||!handlesUse(p,i.getId(),o))return false;verify();if(!free(p)||!current(o)||!Native950Mining.inReach(p,o))return true;
  if(sink(o)){if(i.getId()==FLOUR){p.sendMessage("Use a bucket of water on the flour to make dough.");return true;}if(i.getId()==WATER){p.sendMessage("The bucket is already full of water.");return true;}if(Native950TutorialIsland.allowed(p,Lesson.WATER))start(p,new Work(p,Lesson.WATER,o,null,slot,-1));return true;}
  if(i.getId()==LOG){p.sendMessage("You can't cook that on this fire.");return true;}if(i.getId()==BURNT){p.sendMessage("It can't get any more burnt!");return true;}
  if(i.getId()==DOUGH){if(!range(o)){p.sendMessage("You need to bake bread on a range.");return true;}if(Native950TutorialIsland.allowed(p,Lesson.BREAD))openBread(p,o,slot);return true;}
  Lesson lesson=Native950TutorialIsland.allowed(p,Lesson.SHRIMP_BURNT)?Lesson.SHRIMP_BURNT:Lesson.SHRIMP_COOKED;
  if(Native950TutorialIsland.allowed(p,lesson))start(p,new Work(p,i.getId()==SHRIMP?Lesson.SHRIMP_BURNT:lesson,o,null,slot,-1));return true;
 }
 static void openBread(Player p,WorldObject o,int slot){final Item selected=p.getInventory().getItem(slot);Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return;
  menu.openChoices("Bake bread",Collections.singletonList(Native950ProductionMenu.Choice.nativeProduct("Bread",BREAD,
   ()->current(o)&&Native950Mining.inReach(p,o)&&p.getInventory().getItem(slot)==selected&&Native950TutorialIsland.allowed(p,Lesson.BREAD)?1:0,
   ()->current(o)&&Native950Mining.inReach(p,o)&&p.getInventory().getItem(slot)==selected&&Native950TutorialIsland.allowed(p,Lesson.BREAD)?null:"Your dough or range has changed.",
   n->{if(n==1&&free(p)&&current(o)&&p.getInventory().getItem(slot)==selected)start(p,new Work(p,Lesson.BREAD,o,null,slot,-1));})));
 }
 static void start(Player p,Work action){if(free(p))p.getActionManager().setAction(action);}
 static boolean clearFire(WorldTile t){return surface(t)&&World.isFloorFree(t.getPlane(),t.getX(),t.getY(),1)&&World.getObjectWithSlot(t,2)==null;}
 public static void mined(Player p,int ore){if(!cave(p))return;if(ore==436)Native950TutorialIsland.completed(p,Lesson.COPPER,ore);else if(ore==438)Native950TutorialIsland.completed(p,Lesson.TIN,ore);}
 public static void produced(Player p,int skill,Item[] in,Item[] out){if(skill!=Skills.SMITHING||!cave(p)||in==null||out==null)return;boolean a=false,b=false;for(Item i:in){a|=i!=null&&i.getId()==436;b|=i!=null&&i.getId()==438;}if(a&&b)for(Item i:out)if(i!=null&&i.getId()==2349)for(int n=0;n<i.getAmount();n++)Native950TutorialIsland.completed(p,Lesson.BAR,2349);}
 public static void smithed(Player p,int id){if(id==1205&&cave(p))Native950TutorialIsland.completed(p,Lesson.DAGGER,id);}
 /** Departure keeps possessions and converts the seven non-tradeable teaching variants together.
  * Uses the native mapped-value container plan: backpack, bank and equipment publish without callbacks
  * between them, unchanged item identities/metadata survive, and an overflowing bank merge changes nothing. */
 public static boolean finish(Player p){
  if(p==null||!p.isNative950()||Native950TutorialIsland.phase(p)!=Native950TutorialIsland.LEAVE)return false;
  verify();Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
  try{
   Native950Containers.PresetChange plan=c.new PresetChange(Native950TutorialIslandLessons::departureId);int changed=0;
   for(int slot=0;slot<plan.nextInventory.length;slot++){Item i=plan.nextInventory[slot];if(i==null)continue;int id=departureId(i.getId());if(id!=i.getId()){
    if(!Native950ItemState.capture(i).isEmpty())return departureRefused(p);plan.nextInventory[slot]=new Item(id,i.getAmount());changed++;
   }}
   List<Item> rows=new ArrayList<>();Map<Integer,Integer> targets=new HashMap<>();
   for(Item i:plan.nextBank){if(i==null)return departureRefused(p);int id=departureId(i.getId());boolean converted=id!=i.getId();
    if(converted){if(!Native950ItemState.capture(i).isEmpty())return departureRefused(p);i=new Item(id,i.getAmount());changed++;}
    boolean ordinary=Native950ItemState.capture(i).isEmpty();Integer earlier=ordinary&&departureTarget(id)?targets.get(id):null;
    if(earlier!=null){Item previous=rows.get(earlier);long count=(long)previous.getAmount()+i.getAmount();if(count>Integer.MAX_VALUE)return departureRefused(p);rows.set(earlier,new Item(id,(int)count));}
    else{if(ordinary&&departureTarget(id))targets.put(id,rows.size());rows.add(i);}
   }
   if(changed==0)return true;plan.nextBank=rows.toArray(new Item[0]);plan.result=Native950Containers.Result.consumed(changed);
   if(plan.commit().moved!=changed)return departureRefused(p);p.getInventory().refresh();return true;
  }catch(IllegalArgumentException|IllegalStateException invalid){return departureRefused(p);}
 }
 static int departureId(int id){switch(id){case LOG:return 1511;case RAW:return 317;case BURNT:return 323;case FLOUR:return 1933;case POT:return 1931;case WATER:return 1929;case BUCKET:return 1925;default:return id;}}
 private static boolean departureTarget(int id){return id==1511||id==317||id==323||id==1933||id==1931||id==1929||id==1925;}
 private static boolean departureRefused(Player p){p.sendMessage("Your tutorial supplies could not be converted safely. Withdraw some supplies from any full bank stack, then try Home Teleport again.");return false;}
 /** Exact documented six capped skills only: combat skills, including initial Constitution10, are not reduced. */
 public static double capXp(Player p,int skill,double value){if(!Native950TutorialIsland.active(p))return value;switch(skill){case Skills.WOODCUTTING:case Skills.FIREMAKING:case Skills.FISHING:case Skills.COOKING:case Skills.MINING:case Skills.SMITHING:return Math.max(0,Math.min(value,Skills.getXPForLevel(skill,3)-p.getSkills().getXp(skill)));default:return value;}}
 static final class Work extends Action {
  final Player owner;final Lesson lesson;final WorldObject object;final NPC npc;final WorldTile origin,source;final int objectId,objectType,rotation,npcId,npcIndex,a,b,aid,bid,animation,ticks,skill;final double xp;final Item first,second;final Object channel,controller,dialogue;boolean stopped,busy;
  Work(Player p,Lesson lesson,WorldObject o,NPC n,int a,int b){owner=p;this.lesson=lesson;object=o;npc=n;origin=new WorldTile(p);source=o!=null?new WorldTile(o):n!=null?new WorldTile(n):null;objectId=o==null?-1:o.getId();objectType=o==null?-1:o.getType();rotation=o==null?-1:o.getRotation();npcId=n==null?-1:n.getId();npcIndex=n==null?-1:n.getClientIndex();this.a=a;this.b=b;first=a<0?null:p.getInventory().getItem(a);second=b<0?null:p.getInventory().getItem(b);aid=first==null?-1:first.getId();bid=second==null?-1:second.getId();channel=p.getRealChannel();controller=p.getControlerManager().getControler();dialogue=p.getDialogueManager().getDialogue();
   switch(lesson){case LOG:animation=Native950Woodcutting.animation(Native950Woodcutting.bestHatchet(p));ticks=4;skill=Skills.WOODCUTTING;xp=25;break;case FIRE:animation=733;ticks=4;skill=Skills.FIREMAKING;xp=40;break;case SHRIMP_CAUGHT:animation=621;ticks=4;skill=Skills.FISHING;xp=10;break;case SHRIMP_BURNT:animation=897;ticks=4;skill=Skills.COOKING;xp=0;break;case SHRIMP_COOKED:animation=897;ticks=4;skill=Skills.COOKING;xp=30;break;case BREAD:animation=897;ticks=4;skill=Skills.COOKING;xp=40;break;case DOUGH:animation=-1;ticks=2;skill=Skills.COOKING;xp=1;break;default:animation=-1;ticks=1;skill=Skills.COOKING;xp=0;}
  }
  boolean valid(Player p){if(stopped||p!=owner||!ready(p)||!origin.matches(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||dialogue!=p.getDialogueManager().getDialogue()||!Native950TutorialIsland.allowed(p,lesson)||Native950ArchaeologyUi.view(p)!=null||Native950InventionScreens.central(p)!=null)return false;
   if(object!=null&&(!current(object)||object.getId()!=objectId||object.getType()!=objectType||object.getRotation()!=rotation||!source.matches(object)||!Native950Mining.inReach(p,object)))return false;
   if(npc!=null&&(!World.containsNPC(npc)||npc.hasFinished()||npc.isDead()||npc.getId()!=npcId||!source.matches(npc)||!p.withinDistance(npc,2)))return false;
   if(a>=0&&(p.getInventory().getItem(a)!=first||first==null||first.getId()!=aid||first.getAmount()!=1||!Native950QuestExchange.ordinary(first)))return false;
   if(b>=0&&(p.getInventory().getItem(b)!=second||second==null||second.getId()!=bid||second.getAmount()!=1||!Native950QuestExchange.ordinary(second)))return false;
   return lesson!=Lesson.FIRE||clearFire(origin);
  }
  public boolean start(Player p){if(!valid(p)||animation<0&&lesson==Lesson.LOG)return false;if(object!=null)p.faceObject(object);if(npc!=null)p.setNextFaceEntity(npc);if(animation>=0)p.setNextAnimation(new Animation(animation));setActionDelay(p,ticks-1);return true;}
  public boolean process(Player p){return p.getActionManager().getAction()==this&&valid(p);}
  int result(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}
  int output(){switch(lesson){case LOG:return LOG;case SHRIMP_CAUGHT:return RAW;case SHRIMP_BURNT:return BURNT;case SHRIMP_COOKED:return SHRIMP;case WATER:return WATER;case DOUGH:return DOUGH;case BREAD:return BREAD;default:return -1;}}
  public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return result(p);busy=true;try{final int output=output();Item[] out=lesson==Lesson.FIRE?new Item[0]:lesson==Lesson.DOUGH?new Item[]{new Item(DOUGH),new Item(POT),new Item(BUCKET)}:new Item[]{new Item(output)};boolean moved;
   Runnable receipt=()->{if(xp>0)p.getSkills().addXp(skill,xp);if(lesson==Lesson.LOG){fell(object);}if(lesson==Lesson.FIRE){WorldObject f=new WorldObject(FIRE,10,0,origin);FIRES.put(f,p);World.spawnObjectTemporary(f,120000);p.addWalkSteps(p.getX()-1,p.getY(),1);}p.sendMessage(message(lesson));Native950TutorialIsland.completed(p,lesson,output);};
   if(b>=0){Native950Containers c=Native950Skilling.containers(p);Native950Containers.EquipmentChange plan=c==null?null:c.prepareItemExchange(new int[]{a,b},new int[]{aid,bid},new int[]{1,1},out);moved=plan!=null&&plan.result.moved>0;for(int id:new int[]{aid,bid})if(moved)moved=p.getControlerManager().canDeleteInventoryItem(id,1)&&process(p);for(Item i:out)if(moved)moved=p.getControlerManager().canAddInventoryItem(i.getId(),1)&&process(p);moved=moved&&process(p)&&plan.commit().moved>0;if(moved)receipt.run();}
   else if(a>=0)moved=Native950QuestExchange.exchangeSlot(p,a,aid,out,()->0,()->process(p),receipt);
   else moved=Native950QuestExchange.exchange(p,new Item[0],out,()->0,()->process(p),receipt);
   if(!moved&&process(p))p.sendMessage("You need more backpack space, or your lesson has changed.");return result(p);
  }finally{busy=false;}}
  public void stop(Player p){stopped=true;p.setNextAnimation(new Animation(-1));if(p==owner&&npcIndex!=-1&&p.getLastFaceEntity()==npcIndex)p.setNextFaceEntity(null);}
 }
 static String message(Lesson l){switch(l){case LOG:return "You get some logs.";case FIRE:return "The fire catches and the logs begin to burn.";case SHRIMP_CAUGHT:return "You catch some raw shrimp.";case SHRIMP_BURNT:return "You accidentally burn the shrimp!";case SHRIMP_COOKED:return "You successfully cook the shrimp.";case WATER:return "You fill the bucket from the sink.";case DOUGH:return "You mix the water and flour to make some bread dough.";case BREAD:return "You bake the bread.";default:return "";}}
}
