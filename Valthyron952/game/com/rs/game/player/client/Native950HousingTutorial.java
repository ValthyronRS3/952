package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/** Current There's No Place Like Home... tutorial (Wiki/current cache quest key370,definition532). */
public final class Native950HousingTutorial {
 public static final int QUEST=370,COMPLETE=11,CHAIR=61880,LOG=63211,PLANK=63212,LAMP=63209,SUPPLIES=63210,PAINTING=62467;
 static final int ALFRED=14862,ESTATE=4247,HOUSE_PORTAL=139151,SAWMILL=139148,WORKBENCH=139147,STORAGE=139146;
 static final WorldTile ALFRED_TILE=new WorldTile(2953,3228,0),ESTATE_TILE=new WorldTile(2950,3230,0),
         PORTAL_TILE=new WorldTile(2937,3221,0),PORTAL_EXIT=Native950HousingTeleport.PORTAL,
         SAWMILL_TILE=new WorldTile(2942,3219,0),WORKBENCH_TILE=new WorldTile(2941,3229,0),STORAGE_TILE=new WorldTile(2939,3220,0);
 private static final Item[] NONE=new Item[0];
 private Native950HousingTutorial(){}
 public static int nativeStage(int stage){return stage>=11?100:stage>=9?45:stage==8?40:stage>=6?30:stage==5?25:stage==4?20:stage==3?15:stage==2?10:stage==1?5:0;}
 public static Native950QuestRegistry.Native950Quest registryEntry(){return new Native950QuestRegistry.Native950Quest(){
  public int key(){return QUEST;}public int status(Player p){int stage=Native950HousingState.get(p).tutorialStage;return stage>=COMPLETE?2:stage>0?1:0;}
  public boolean start(Player p){Native950HousingState s=Native950HousingState.get(p);if(s.tutorialStage!=0)return false;s.withTutorial(1).commit(p);publish(p);return true;}
  public void publish(Player p){Native950HousingTutorial.publish(p);}
  public List<String> journal(Player p){return Arrays.asList("There's No Place Like Home...",instruction(Native950HousingState.get(p)),"Start: Alfred Stonemason, Rimmington.","Rewards: 1 Quest Point, Construction XP lamp, construction supplies and a painting.");}
 };}
 public static void publish(Player p){
  if(p==null||com.rs.cache.Cache.STORE==null||p.getVarsManager()==null)return;
  int stage=nativeStage(Native950HousingState.get(p).tutorialStage);
  Native950QuestProgress.set(p,QUEST,stage,0);p.getVarsManager().setVarBit(61434,stage);p.getVarsManager().setVar(1297,Native950QuestRegistry.questPoints(p));
  // setVarBit only updates server memory. Publish the quest's verified base varp too:
  // native spell visibility690/16260 needs61434>=100 to replace paid House Teleport.
  Native950QuestCatalog.Quest definition=Native950QuestCatalog.get(QUEST);
  if(definition!=null)Native950QuestRegistry.sendState(p,definition);
  refreshGuide(p);
 }
 public static void refreshGuide(Player p){
  if(p==null)return;
  Native950HousingState s=Native950HousingState.get(p);
  int ts=s.tutorialStage;
  if(ts<=0||ts>=COMPLETE){Native950QuestGuide.clearIfOwned(p,QUEST);return;}
  Native950QuestGuide.aimResolved(p,QUEST,Native950HousingTutorial::guideTarget);
 }
 static Native950QuestGuide.Target guideTarget(Player p){
  Native950HousingState s=Native950HousingState.get(p);
  switch(s.tutorialStage){
   case 0:return Native950QuestGuide.Target.npc(ALFRED_TILE,"Speak to Alfred Stonemason in Rimmington.",ALFRED,22768);
   case 1:return Native950QuestGuide.Target.npc(ESTATE_TILE,"Speak to the estate agent for your free plot.",ESTATE,6715,20105);
   case 2:return Native950QuestGuide.Target.object(PORTAL_TILE,HOUSE_PORTAL,"Enter your house and remove the broken furniture and cobwebs.");
   case 3:return Native950QuestGuide.Target.npc(PORTAL_EXIT,"Meet Alfred outside the house portal.",ALFRED,22768);
   case 4:return Native950QuestGuide.Target.object(SAWMILL_TILE,SAWMILL,"Make two quest planks at the Rimmington sawmill.");
   case 5:return Native950QuestGuide.Target.object(WORKBENCH_TILE,WORKBENCH,"Make a crude wooden chair at the furniture workbench.");
   case 6:return Native950QuestGuide.Target.object(STORAGE_TILE,STORAGE,"Deposit your tutorial chair in furniture storage beside the portal.");
   case 7:return Native950QuestGuide.Target.object(PORTAL_TILE,HOUSE_PORTAL,"Enter the house, turn on build mode and place your stored chair.");
   case 8:return Native950QuestGuide.Target.tile(PORTAL_EXIT,"Move your placed chair to a new position in build mode.");
   case 9:return Native950QuestGuide.Target.tile(PORTAL_EXIT,"Add a square room or a doorway from the room picker.");
   case 10:
    if(s.counter("tutorial_door")==0)
     return Native950QuestGuide.Target.tile(PORTAL_EXIT,"Edit a doorway and choose a window or solid wall.");
    return Native950QuestGuide.Target.npc(PORTAL_EXIT,"Leave the house and speak to Alfred to complete the tutorial.",ALFRED,22768);
   default:return null;
  }
 }
 public static boolean handlesNpc(NPC n,int option){if(n==null||!n.isNative950()||option<1||option>5)return false;int id=n.getId();String op=n.getNative950MenuOption(option);if((id==4247||id==20105)&&"Redecorate".equalsIgnoreCase(op))return true;return (id==14862||id==22768||id==4247||id==6715||id==20105)&&("Talk-to".equalsIgnoreCase(op)||"Talk to".equalsIgnoreCase(op));}
 public static void interact(Player p,NPC n,int option){if(!handlesNpc(n,option)||!Native950NpcReach.canInteract(p,n))return;Native950HousingState s=Native950HousingState.get(p);boolean estate=n.getId()==4247||n.getId()==6715||n.getId()==20105;
  if(estate){if(s.owned){estateAgent(p,n,"Redecorate".equalsIgnoreCase(n.getNative950MenuOption(option)));return;}if(s.tutorialStage==0){say(p,n.getId(),"Alfred Stonemason can help you get started with your new home. Speak to him first.");return;}
   Native950HousingState next=grant(s);
   if(Native950Housing.commit(p,s,next,NONE,NONE,false)){publish(p);say(p,n.getId(),"Here is your free house plot. Go through the house portal and meet Alfred inside.");}return;
  }
  if(s.tutorialStage==0){registryEntry().start(p);say(p,n.getId(),"Welcome! The estate agent nearby will give you a plot of land. Speak to him, then meet me inside your house.");return;}
  if(s.tutorialStage==3){if(Native950Housing.commit(p,s,s.withTutorial(4).withCounter("tutorial_logs",1),NONE,new Item[]{new Item(LOG,2)},false)){publish(p);say(p,n.getId(),"Use these two logs at the sawmill. Then make a chair at the furniture workbench.");}return;}
  if(s.tutorialStage==4&&p.getInventory().getNumberOf(LOG)<1&&p.getInventory().getNumberOf(PLANK)<2){say(p,n.getId(),"I have already provided logs. Bring two ordinary logs and I can prepare them for this lesson.");if(p.getInventory().containsItem(1511,2))Native950Housing.commit(p,s,s.withCounter("tutorial_replacement",s.counter("tutorial_replacement")+1),new Item[]{new Item(1511,2)},new Item[]{new Item(LOG,2)},false);return;}
  if(s.tutorialStage>=5&&s.tutorialStage<=7&&p.getInventory().getNumberOf(PLANK)<2&&p.getInventory().getNumberOf(CHAIR)==0&&s.stored(CHAIR)==0&&!placedChair(s)){
   Native950Housing.commit(p,s,s.withTutorial(5),NONE,new Item[]{new Item(PLANK,2)},false);say(p,n.getId(),"Here are replacement planks. Use the furniture workbench to make the tutorial chair.");publish(p);return;}
  if(s.tutorialStage==10&&s.counter("tutorial_door")!=0&&!Native950HousingScene.isInside(p)){
   Native950HousingState next=s.withTutorial(COMPLETE);if(Native950Housing.commit(p,s,next,NONE,new Item[]{new Item(LAMP,1),new Item(SUPPLIES,1),new Item(PAINTING,1)},false)){publish(p);Native950QuestCompletion.show(p,"There's No Place Like Home...","1 Quest Point<br>250 Construction XP lamp<br>Construction supplies<br>There's No Place Like Home painting<br>Access to housing and House Teleport");}return;
  }
  say(p,n.getId(),instruction(s));
 }
 /** Estate agent's free plot: Alfred's square room, the seven pieces of junk the lesson removes (wiki transcript:
  * "Seven arrows start pointing towards the furniture" - four broken pieces and three cobwebs, native keys253..259)
  * and the house portal every house keeps (House portal (wood): moved or rotated, never removed). */
 static Native950HousingState grant(Native950HousingState s){
  Native950HousingState next=s.withOwned(true).withTutorial(2);next=next.putRoom(new Native950HousingState.Room(next.nextId(),1,20,20,0,0,0,false,new int[4]));
  int[] junk={62451,62453,62455,62457};for(int i=0;i<4;i++)next=next.putFurniture(new Native950HousingState.Furniture(next.nextId(),junk[i],22+(i%2)*2,22+(i/2)*2,0,0));
  int[][] webs={{62459,20,26,0},{62461,21,27,1},{62463,27,21,2}};for(int[] w:webs)next=next.putFurniture(new Native950HousingState.Furniture(next.nextId(),w[0],w[1],w[2],0,w[3]));
  if(!hasHousePortal(next))next=next.putFurniture(new Native950HousingState.Furniture(next.nextId(),61881,23,14,0,2));
  return next;
 }
 static boolean hasHousePortal(Native950HousingState s){for(Native950HousingState.Furniture f:s.furniture())if(Native950HousingPortals.houseExitPortal(Native950HousingCatalog.furniture(f.itemId)))return true;return false;}
 public static boolean junk(int item){return item>=62451&&item<=62463&&(item&1)==1;}
 /** Wiki Estate agent: after the rework he changes house styles and the default portal exit location, for a fee. */
 private static void estateAgent(final Player p,NPC n,boolean redecorate){
  if(redecorate){Native950HousingFurniture.message(p,"The estate agent's house style catalogue is not available yet; your house keeps its current style.");return;}
  List<Native950ProductionMenu.Choice> c=new ArrayList<Native950ProductionMenu.Choice>();
  c.add(new Native950ProductionMenu.Choice("Change my house's default exit portal",()->Native950HousingCosmetics.exitLocationMenu(p)));
  c.add(new Native950ProductionMenu.Choice("Redecorate my house",()->estateAgent(p,null,true)));
  Native950ConstructionRewardShop.conversation(p,n,c);
  Native950HousingFurniture.menu(p,"Welcome to the Gielinorian Housing Agency! What can I do for you?",c);
 }
 /** NPC chathead line (transcript speakers: Alfred Stonemason and the estate agent). */
 private static void say(Player p,final int npc,final String text){p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendNPCDialogue(npc,9827,text);}public void run(int face,int component){end();}public void finish(){}});}
 private static void say(Player p,final String text){p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendDialogue(text);}public void run(int face,int component){end();}public void finish(){}});}
 public static String instruction(Native950HousingState s){switch(s.tutorialStage){case 0:return "Speak to Alfred Stonemason in Rimmington.";case 1:return "Speak to the estate agent to receive your free plot.";case 2:return "Enter your house, select House Controls > Remove Furniture and click the broken furniture and cobwebs.";case 3:return "Meet Alfred outside the house portal to learn how to make furniture.";case 4:return "Make two quest planks at the Rimmington sawmill.";case 5:return "Use the furniture workbench to make a crude wooden chair. You need a hammer and saw, including tools on your tool belt.";case 6:return "Deposit your tutorial chair in furniture storage beside the portal.";case 7:return "Enter the house, turn on build mode and place your stored chair.";case 8:return "Click your chair in build mode and move it to a new position.";case 9:return "Add a square room from the room picker or a doorway.";case 10:return s.counter("tutorial_door")==0?"Edit a doorway and choose a window or solid wall.":"Leave the house and speak to Alfred to complete the tutorial.";default:return "Your house is ready. Use House Controls to build, and the storage outside to manage your furniture.";}}
 private static boolean placedChair(Native950HousingState s){for(Native950HousingState.Furniture f:s.furniture())if(f.itemId==CHAIR)return true;return false;}
 public static void afterChange(Player p){Native950HousingState s=Native950HousingState.get(p);int next=s.tutorialStage;
  if(next==2){boolean junk=false;for(Native950HousingState.Furniture f:s.furniture())junk|=junk(f.itemId);if(!junk){next=3;Native950Housing.leave(p);}}
  else if(next==6&&s.stored(CHAIR)>0)next=7;else if(next==7&&placedChair(s))next=8;
  if(next!=s.tutorialStage){s.withTutorial(next).commit(p);publish(p);p.sendMessage(instruction(Native950HousingState.get(p)));Native950HousingUi.refresh(p);}
 }
 public static void movedChair(Player p,int itemId){Native950HousingState s=Native950HousingState.get(p);if(s.tutorialStage==8&&itemId==CHAIR){s.withTutorial(9).commit(p);publish(p);p.sendMessage(instruction(Native950HousingState.get(p)));}}
 public static void addedRoom(Player p){Native950HousingState s=Native950HousingState.get(p);if(s.tutorialStage==9){s.withTutorial(10).commit(p);publish(p);p.sendMessage(instruction(Native950HousingState.get(p)));}}
 public static void editedDoor(Player p,int mode){Native950HousingState s=Native950HousingState.get(p);if(s.tutorialStage==10&&mode!=0){s.withCounter("tutorial_door",1).commit(p);p.sendMessage(instruction(Native950HousingState.get(p)));refreshGuide(p);}}
 public static boolean handlesStation(Player p,WorldObject o){int stage=Native950HousingState.get(p).tutorialStage;return o!=null&&((stage==4&&o.getId()==139148)||(stage==5&&o.getId()==139147));}
 public static void station(final Player p,final WorldObject o){if(!handlesStation(p,o)||!Native950Mining.inReach(p,o)||!Native950Mining.current(o))return;final boolean saw=o.getId()==139148;
  final Native950Production.Recipe recipe=new Native950Production.Recipe(saw?"Quest plank":"Tutorial chair",Skills.CONSTRUCTION,1,saw?3:1,saw?-1:3683,Native950Skilling.cadence(saw?2:3),new Item[]{new Item(saw?LOG:PLANK,saw?1:2)},new Item[]{new Item(saw?PLANK:CHAIR,1)},saw?new int[0]:new int[]{2347,8794});
  p.getActionManager().setAction(new Native950ProductionAction(recipe,saw?2:1){
   protected boolean environment(Player player){return handlesStation(player,o)&&Native950Mining.current(o)&&Native950Mining.inReach(player,o)&&!player.hasWalkSteps()&&player.getNextWalkDirection()==-1&&!player.hasTeleported();}
   protected boolean complete(Player player){Native950HousingState s=Native950HousingState.get(player);int next=saw&&player.getInventory().getNumberOf(PLANK)<1?4:saw?5:6;if(!Native950Housing.commit(player,s,s.withTutorial(next),recipe.consumed(),recipe.produced(),false))return false;player.getSkills().addXp(Skills.CONSTRUCTION,recipe.xp);if(next!=s.tutorialStage){publish(player);player.sendMessage(instruction(Native950HousingState.get(player)));}return true;}
  });
 }
 public static boolean handlesItem(int id,String option){return id==LAMP&&"Rub".equalsIgnoreCase(option)||id==SUPPLIES&&"Open".equalsIgnoreCase(option)||Native950HousingCosmetics.handlesPlan(id,option)||Native950HousingTea.drinkable(id)&&"Drink".equalsIgnoreCase(option);}
 public static void item(Player p,int slot,int id){Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=id)return;if(Native950HousingCosmetics.handlesPlan(id,"Learn")){Native950HousingCosmetics.learnPlan(p,slot,id);return;}if(Native950HousingTea.drinkable(id)){Native950HousingTea.drink(p,slot,id);return;}if(id==LAMP){if(Native950Skilling.exchangeSlot(p,slot,LAMP,1,NONE))p.getSkills().addXp(Skills.CONSTRUCTION,250);return;}if(id==SUPPLIES){int[] base={960,3420,8790};Item[] outputs=new Item[4];for(int i=0;i<3;i++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(base[i]);int note=d.getCertId();if(note<=0)return;outputs[i]=new Item(note,i==0?25:5);}outputs[3]=new Item(4820,50);if(!Native950Skilling.exchangeSlot(p,slot,SUPPLIES,1,outputs))p.sendMessage("Make enough room in your backpack to open the supplies.");}}
}
