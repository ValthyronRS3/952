package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.*;

/** Modern Tutorial Island (map714), admitted only at the authenticated new-profile boundary.
 * RS3 Wiki current tutorial and 17 November2025 Lumbridge update. Retail lesson skips are
 * deliberately unavailable: this server requires each new account to complete the course. */
public final class Native950TutorialIsland {
 public static final int TAG=221;
 public static final WorldTile START=new WorldTile(3800,4259,0);
 public enum Lesson {LOG,FIRE,SHRIMP_CAUGHT,SHRIMP_BURNT,SHRIMP_COOKED,WATER,DOUGH,BREAD,COPPER,TIN,BAR,DAGGER}
 static final int APPEARANCE=0,REGINALD=1,START_DOOR=2,BRYNNA=3,LOG=4,FIRE=5,FISH=6,BURN=7,
  RETRY=8,COOK=9,SURVIVAL_DONE=10,SURVIVAL_GATE=11,CHEF=12,WATER=13,DOUGH=14,BREAD=15,CHEF_DONE=16,
  QUEST=17,QUEST_LIST=18,QUEST_DONE=19,MINE=20,TIN=21,COPPER=22,MINER_SMELT=23,SMELT=24,
  MINER_SMITH=25,SMITH=26,MINER_DONE=27,COMBAT=28,EQUIP=29,KILL=30,COMBAT_DONE=31,
  FINANCE=32,BANK=33,BANK_DONE=34,PRAYER=35,PRAYER_BOOK=36,PRAYER_DONE=37,
  MAGIC=38,MAGIC_BOOK=39,MAGIC_DONE=40,LEAVE=41,DONE=42;
 private static final String SHOWN="native950.tutorialIsland.shown";
 private static final int[][] TUTORS={{25273,3798,4259},{25274,3807,4250},{25275,3779,4236},{25276,3791,4275},
  {25277,3665,4311},{25278,3679,4322},{25279,3826,4273},{25280,3827,4259},{25281,3845,4241},
  {31406,3836,4237},{25284,3825,4277},{25285,3808,4242},{25282,3683,4321},{25282,3687,4325},{25282,3691,4328}};
 private Native950TutorialIsland(){}
 public static void verify(){Native950QuestPinFile.verify("/native950/tutorial-island-flow-950.properties");Native950TutorialIslandLessons.verify();Native950TutorialAppearance.verify();Native950QuestPinFile.verify("/native950/tutorial-game-mode-950.properties");Native950QuestPinFile.verify("/native950/tutorial-tracker-950.properties");Native950TutorialCombat.profile();}
 static boolean valid(byte[] s){return s!=null&&s.length==5&&s[0]==1&&s[1]>=0&&s[1]<=DONE&&s[2]>=0&&s[2]<=2&&s[3]>=0&&s[3]<=2&&s[4]>=0&&s[4]<=2;}
 static byte[] state(Player p){return Native950FeatureState.stored(p).get(TAG);}
 public static int phase(Player p){if(p==null||!p.isNative950())return DONE;byte[] s=state(p);return s==null?DONE:valid(s)?s[1]:-1;}
 public static boolean active(Player p){return phase(p)!=DONE;}
 public static void initializeNewAccount(Player p){if(state(p)!=null)throw new IllegalStateException("Tutorial admission repeated");Native950FeatureState.put(p,TAG,new byte[]{1,0,0,0,0});}
 /** Leagues worlds do not run the island. A profile already on it is finished and sent to Lumbridge. */
 public static void skip(Player p){if(p==null||!active(p))return;set(p,DONE);p.getTemporaryAttributtes().remove(SHOWN);if(onIsland(p))p.setNextWorldTile(new WorldTile(3222,3222,0));}
 static void set(Player p,int next){byte[] s=state(p);if(!valid(s)||next<0||next>DONE)return;s[1]=(byte)next;Native950FeatureState.put(p,TAG,s);publish(p);}
 static void advance(Player p,int expected,int next){if(phase(p)==expected)set(p,next);}
 public static boolean onIsland(WorldTile t){return t!=null&&t.getPlane()==0&&(t.getX()>=3770&&t.getX()<=3860&&t.getY()>=4220&&t.getY()<=4290||t.getX()>=3650&&t.getX()<=3705&&t.getY()>=4295&&t.getY()<=4340);}
 public static void afterLogin(Player p){restart952(p);if(!active(p))return;tick(p);publish(p);tutors952();}
 /** 952 diagnostic: where each island tutor row stands right now, or that it is absent. */
 static void tutors952(){if(!Lenient952.lenient())return;StringBuilder b=new StringBuilder("[Valthyron952] Tutorial Island tutors:");
  for(int[] row:TUTORS){NPC found=null;for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==row[0]&&Math.abs(n.getX()-row[1])<=12&&Math.abs(n.getY()-row[2])<=12){found=n;break;}
   b.append(' ').append(row[0]).append('@').append(row[1]).append(',').append(row[2]).append(found==null?"=ABSENT":"=at "+found.getX()+","+found.getY()+","+found.getPlane());}
  System.out.println(b);}
 /** 952: accounts named in tutorial-restart.txt (project root, one name per line) are put back at
  * the start of the island course (character creator first) on their next login; the name is
  * then removed from the file. A leading "!" starts after the creator, at Reginald. */
 static void restart952(Player p){
  if(!Lenient952.lenient()||p==null||!p.isNative950())return;
  try{java.nio.file.Path file=java.nio.file.Paths.get(System.getProperty("valthyron952.tutorialRestart","../../tutorial-restart.txt"));
   if(!java.nio.file.Files.isRegularFile(file))return;
   List<String> names=new ArrayList<>(java.nio.file.Files.readAllLines(file,java.nio.charset.StandardCharsets.UTF_8));boolean found=false,creator=true;
   for(Iterator<String> i=names.iterator();i.hasNext();){String name=i.next().trim();boolean plain=name.startsWith("!");if(plain)name=name.substring(1).trim();if(name.equalsIgnoreCase(p.getUsername())){i.remove();found=true;creator=!plain;}}
   if(!found)return;
   java.nio.file.Files.write(file,names,java.nio.charset.StandardCharsets.UTF_8);
   Native950FeatureState.put(p,TAG,new byte[]{1,(byte)(creator?APPEARANCE:REGINALD),0,0,0});p.getTemporaryAttributtes().remove(SHOWN);
   p.getActionManager().forceStop();p.resetWalkSteps();p.setNextWorldTile(new WorldTile(3800,4259,0));
   System.out.println("[Valthyron952] "+p.getUsername()+" restarted Tutorial Island (tutorial-restart.txt)");
  }catch(java.io.IOException|RuntimeException failure){System.out.println("[Valthyron952] tutorial-restart.txt ignored: "+failure);}
 }
 public static void tick(Player p){
  if(!active(p)||!p.isActive()||p.hasFinished()||p.isDead())return;
  if(!onIsland(p)){System.out.println("[Valthyron952] Tutorial Island: "+p.getUsername()+" left the island bounds at "+p.getX()+","+p.getY()+","+p.getPlane()+" in phase "+phase(p)+"; returned to the checkpoint");p.getActionManager().forceStop();p.resetWalkSteps();p.setNextWorldTile(checkpoint(p));}
  if(phase(p)==APPEARANCE){p.setRouteEvent(null);p.resetWalkSteps();
   // 952: the character creator is pinned to the 950 cache. When it cannot open on this cache the
   // player would stay in the appearance phase for good, which refuses every walk and NPC click.
   // With the pins advisory the creator alone is passed over: the player keeps the default look
   // and the island course carries on from Reginald.
   try{Native950TutorialAppearance.tick(p);if(!Native950TutorialAppearance.isOpen(p))Native950TutorialAppearance.open(p,()->phase(p)==APPEARANCE,()->{if(Native950TutorialAdmission.restoreHud(p))advance(p,APPEARANCE,REGINALD);});}
   catch(RuntimeException failure){if(!Lenient952.lenient())throw failure;
    System.out.println("[Valthyron952] Character creator passed over for "+p.getUsername()+": it cannot open on this cache ("+failure+"). Tutorial Island continues from Reginald.");
    set(p,REGINALD);p.sendMessage("The character creator is not available on this client yet. Talk to Reginald to begin.");}
   return;}
  if(phase(p)==EQUIP&&p.getEquipment().getWeaponId()==1205)advance(p,EQUIP,KILL);
  publish(p);
 }
 static WorldTile checkpoint(Player p){int s=phase(p);return s<=START_DOOR?START:s<=SURVIVAL_GATE?new WorldTile(3807,4251,0):s<=CHEF_DONE?new WorldTile(3780,4236,0):s<=QUEST_DONE?new WorldTile(3789,4273,0):s<=MINER_DONE?new WorldTile(3666,4311,0):s<=COMBAT_DONE?new WorldTile(3690,4317,0):s<=BANK_DONE?new WorldTile(3826,4273,0):s<=PRAYER_DONE?new WorldTile(3828,4259,0):new WorldTile(3845,4242,0);}
 public static boolean allowed(Player p,Lesson l){int s=phase(p);if(!active(p)||s<0||!onIsland(p)||p.isDead())return false;
  switch(l){case LOG:return s>=LOG&&s<=QUEST_DONE;case FIRE:return s>=FIRE&&s<=QUEST_DONE;
   case SHRIMP_CAUGHT:return s>=FISH&&s<=QUEST_DONE;case SHRIMP_BURNT:return s==BURN;
   case SHRIMP_COOKED:return s>=RETRY&&s<=QUEST_DONE;case WATER:return s>=WATER&&s<=BREAD;case DOUGH:return s>=DOUGH&&s<=BREAD;case BREAD:return s==BREAD;
   case TIN:case COPPER:return s>=TIN&&s<=SMITH;case BAR:return s>=SMELT&&s<=SMITH;case DAGGER:return s==SMITH;default:return false;}
 }
 public static void completed(Player p,Lesson l,int item){if(!allowed(p,l))return;int s=phase(p);byte[] b=state(p);
  switch(l){case LOG:if(item==42297)advance(p,LOG,FIRE);break;case FIRE:advance(p,FIRE,FISH);break;
   case SHRIMP_CAUGHT:if(item==42298){if(s==FISH)set(p,BURN);else if(s==RETRY)set(p,COOK);}break;
   case SHRIMP_BURNT:if(item==42299)set(p,RETRY);break;case SHRIMP_COOKED:if(item==315&&(s==RETRY||s==COOK))set(p,SURVIVAL_DONE);break;
   case WATER:if(item==42302)advance(p,WATER,DOUGH);break;case DOUGH:if(item==2307)advance(p,DOUGH,BREAD);break;
   case BREAD:if(item==2309)advance(p,BREAD,CHEF_DONE);break;
   case TIN:if(item==438&&b[2]<2){b[2]++;Native950FeatureState.put(p,TAG,b);if(b[2]==2&&s==TIN)set(p,b[3]==2?MINER_SMELT:COPPER);}break;
   case COPPER:if(item==436&&b[3]<2){b[3]++;Native950FeatureState.put(p,TAG,b);if(b[2]==2&&b[3]==2&&(s==TIN||s==COPPER))set(p,MINER_SMELT);}break;
   case BAR:if(item==2349&&s==SMELT){b[4]++;Native950FeatureState.put(p,TAG,b);if(b[4]==2)set(p,MINER_SMITH);}break;
   case DAGGER:if(item==1205)advance(p,SMITH,MINER_DONE);break;
  }publish(p);
 }
 static String instruction(Player p){int s=phase(p);String[] a={"Design your character and confirm your appearance.","Talk to Reginald.","Open the door and meet Brynna.","Talk to Brynna by the pond.","Chop a tree to collect logs.","Light your logs to make a fire.","Net shrimp from the pond.","Use raw shrimp on your fire.","Your first shrimp burnt. Catch another shrimp and try again.","Cook the raw shrimp on a fire.","Talk to Brynna about your cooked shrimp.","Open the gate and follow the path to the master chef.","Talk to the master chef.","Fill your bucket at the sink.","Use the water on your flour and make bread dough.","Bake your dough on the range.","Show the master chef your bread.","Talk to the quest guide.","Open Adventures > Quests to view the Quest List.","Talk to the quest guide, then descend the ladder.","Talk to the mining instructor.","Mine two tin ore.","Mine two copper ore.","Talk to the mining instructor about smelting.","Deposit your ores at the furnace and smelt two bronze bars.","Talk to the mining instructor about smithing.","Make a bronze dagger: begin the project, heat it at the forge and work it on the anvil.","Show the mining instructor your bronze dagger.","Talk to the combat instructor.","Wield your bronze dagger from your backpack.","Attack and defeat a giant rat.","Talk to the combat instructor, then climb the ladder.","Talk to the financial advisor.","Open the bank booth or talk to the banker.","Close your bank and talk to the financial advisor.","Talk to the prayer instructor.","Open Powers > Prayers to view your prayers.","Talk to the prayer instructor.","Talk to the magic instructor.","Open Powers > Magic to view spells and abilities.","Talk to the magic instructor about Home Teleport.","Open the Lodestone Network and Home Teleport to Lumbridge.","Tutorial Island complete."};return s<0?"Your saved tutorial progress needs attention.":a[s];}
 static void publish(Player p){if(!active(p)||!p.isActive()||p.getRealChannel()==null)return;try{Native950TutorialIslandTracker.publish(p);}catch(RuntimeException failure){if(!Lenient952.lenient())throw failure;Lenient952.stepFailed("Native950TutorialIslandTracker.publish",failure);}String text=instruction(p);if(text.equals(p.getTemporaryAttributtes().get(SHOWN)))return;p.getTemporaryAttributtes().put(SHOWN,text);p.sendMessage("Tutorial Island: "+text);}
 public static void panelOpened(Player p,int menu,int page){if(menu==3&&page==2)advance(p,QUEST_LIST,QUEST_DONE);if(menu==2&&page==6)advance(p,PRAYER_BOOK,PRAYER_DONE);if(menu==2&&page==3)advance(p,MAGIC_BOOK,MAGIC_DONE);}
 public static void bankOpened(Player p){advance(p,BANK,BANK_DONE);}
 public static boolean mayAttack(Player p,NPC n){if(!active(p))return true;int s=phase(p);return s>=KILL&&s<=PRAYER_DONE&&n!=null&&n.getId()==25282&&onIsland(n)&&(s>KILL||p.getEquipment().getWeaponId()==1205);}
 public static void onNpcDeath(Player p,NPC n){if(p!=null&&n!=null&&n.getId()==25282&&onIsland(n)&&n.isDead())advance(p,KILL,COMBAT_DONE);}
 public static boolean mayTeleport(Player p,WorldTile arrival){if(!active(p))return true;return phase(p)==LEAVE&&arrival!=null&&arrival.getX()==3233&&arrival.getY()==3221&&arrival.getPlane()==0;}
 public static boolean prepareDeparture(Player p,WorldTile arrival){return !active(p)||mayTeleport(p,arrival)&&Native950TutorialIslandLessons.finish(p);}
 public static void teleported(Player p,WorldTile arrival){if(active(p)&&mayTeleport(p,arrival)){set(p,DONE);p.getTemporaryAttributtes().remove(SHOWN);Native950TutorialIslandTracker.clear(p);p.sendMessage("Welcome to Lumbridge! You have completed Tutorial Island.");}}
 public static boolean handlesNpc(NPC n,int option){return n!=null&&option==1&&onIsland(n)&&(n.getId()>=25273&&n.getId()<=25281||n.getId()==31406);}
 public static void interact(Player p,NPC n){if(!active(p)||phase(p)==APPEARANCE)return;int s=phase(p),id=n.getId(),next=s;String[] words={instruction(p)};Item[] gifts=new Item[0];
  if(id==31406){words=new String[]{"I am Iroh. Ironman adventurers gather their own supplies, and Group Ironman teams share that challenge with their group.","This world currently offers Standard mode. Your character is a Standard adventurer; the other game modes are not available here yet."};}
  else if(id==25273&&s==REGINALD){next=START_DOOR;words=new String[]{"Welcome to Gielinor. The instructors on this island will teach you the skills you need to begin your adventures.","Click the ground to move and drag the camera to look around. Open the door and follow the path to Brynna."};}
  else if(id==25274&&s==BRYNNA){next=LOG;words=new String[]{"I am Brynna. Let's learn how to gather wood, make fire and prepare food.","Your tool belt has the tools you need. Click a tree to chop it, then choose Light on the logs in your backpack."};}
  else if(id==25274&&s==SURVIVAL_DONE){next=SURVIVAL_GATE;words=new String[]{"Well done! Food restores life points when you are hurt. Your skills improve as you practise.","Go through the gate and meet the master chef. He will show you how to bake bread."};}
  else if(id==25275&&s==CHEF){next=WATER;gifts=new Item[]{new Item(42303),new Item(42300)};words=new String[]{"I am Lev, the master chef. Ranges are better for cooking than open fires. Let's bake some bread.","Take this bucket and flour. Fill the bucket at the sink, mix the water with the flour, then bake the dough on my range."};}
  else if(id==25275&&s==CHEF_DONE){next=QUEST;words=new String[]{"That is a fine loaf. Keep food with you when you go adventuring; eating it can heal you during a fight.","Leave through the door and follow the path to the quest guide."};}
  else if(id==25276&&s==QUEST){next=QUEST_LIST;words=new String[]{"Quests introduce you to the people and stories of Gielinor. They can reward you with experience, items and access to new places.","Open the Quest List in Adventures. Its colours show quests you have not started, are working on, or have completed."};}
  else if(id==25276&&s==QUEST_DONE){next=MINE;words=new String[]{"The quest journal explains your next task and the requirements for each quest. Speak to people you meet to discover new adventures.","Go down the ladder to learn Mining and Smithing."};}
  else if(id==25277&&s==MINE){next=TIN;words=new String[]{"Mining supplies the ores used in Smithing. Your tool belt already holds a pickaxe.","Mine two tin ore and two copper ore, then talk to me again."};}
  else if(id==25277&&s==MINER_SMELT){next=SMELT;words=new String[]{"Tin and copper combine to make bronze. Deposit the ores into your metal bank at the furnace.","Select bronze bars in the furnace's smelting interface and smelt two bars."};}
  else if(id==25277&&s==MINER_SMITH){next=SMITH;words=new String[]{"Now select the bronze dagger in the smithing interface and begin a project. Heat your unfinished dagger at the forge and hammer it on the anvil.","If it cools, return it to the forge. Bring me the finished main-hand bronze dagger."};}
  else if(id==25277&&s==MINER_DONE){next=COMBAT;words=new String[]{"You made your first weapon. Better metals become available as your Smithing level rises.","Pass through the gate and speak to the combat instructor."};}
  else if(id==25278&&s==COMBAT){next=EQUIP;words=new String[]{"I am Vannaka. A weapon will help you survive your first fight. Wield your bronze dagger from your backpack.","Attack a giant rat. You will keep fighting until it dies or you stop. Eat food if you need to recover life points."};if(!owns(p,1205))gifts=new Item[]{new Item(1205)};}
  else if(id==25278&&s==COMBAT_DONE){next=FINANCE;words=new String[]{"You defeated your first monster. Ranged and Magic offer other ways to fight, which you can learn on the mainland.","Climb the ladder, then speak to the financial advisor about your bank."};}
  else if(id==25279&&s==FINANCE){next=BANK;words=new String[]{"You can earn coins through skills, combat, quests and trading. Coins are stored in your money pouch.","Your backpack has limited space. Open the nearby bank to store items safely, then come back to me."};}
  else if(id==25279&&s==BANK_DONE){next=PRAYER;words=new String[]{"Banks share your stored items, so you can retrieve them at any bank. Look for their symbol on the map.","Leave through the door and visit the prayer instructor."};}
  else if(id==25280&&s==PRAYER){next=PRAYER_BOOK;words=new String[]{"Prayer calls on spiritual power to help you in battle. Open Powers and select Prayers to see what you can use."};}
  else if(id==25280&&s==PRAYER_DONE){next=MAGIC;words=new String[]{"Active prayers use prayer points. An altar restores those points. Bury bones to gain Prayer experience and unlock more prayers.","Treat other adventurers with courtesy. Continue south and speak to the magic instructor."};}
  else if(id==25281&&s==MAGIC){next=MAGIC_BOOK;words=new String[]{"Magic provides combat spells, teleports and other useful powers. Many spells consume runes.","Open Powers and select Magic to inspect your spells and abilities."};}
  else if(id==25281&&s==MAGIC_DONE){next=LEAVE;words=new String[]{"Home Teleport lets you travel freely to an activated lodestone. I have lifted the island's teleport restriction for you.","Open the Lodestone Network and select Lumbridge to begin your adventures on the mainland."};}
  if(id==25275&&s>=WATER&&s<=BREAD&&!owns(p,2307)&&!owns(p,2309)){
   List<Item> replacements=new ArrayList<>();if(!owns(p,42300))replacements.add(new Item(42300));
   if(!owns(p,42302)&&!owns(p,42303))replacements.add(new Item(42303));
   if(!replacements.isEmpty()){gifts=replacements.toArray(new Item[0]);next=owns(p,42302)?DOUGH:WATER;words=new String[]{"Here are the ingredients you need. Fill your bucket, mix the water and flour, then bake the dough on the range."};}
  }
  if(id==25278&&(s==EQUIP||s==KILL)&&!owns(p,1205)){next=EQUIP;gifts=new Item[]{new Item(1205)};words=new String[]{"Here is another bronze dagger. Wield it, then defeat a giant rat."};}
  p.getDialogueManager().startDialogue(new Tutor(n,s,next,words,gifts));
 }
 static boolean owns(Player p,int id){return p.getInventory().containsItem(id,1)||p.getBank().containsItem(id,1)||p.getEquipment().getWeaponId()==id;}
 static final class Tutor extends Dialogue {
  final NPC npc;final int expected,next;final String[] pages;final Item[] gifts;int page;Object channel;
  Tutor(NPC n,int s,int next,String[] pages,Item[] gifts){npc=n;expected=s;this.next=next;this.pages=pages;this.gifts=gifts;}
  public void start(){channel=player.getRealChannel();sendNPCDialogue(npc.getId(),NORMAL,pages[0]);}
  public void run(int face,int component){if(phase(player)!=expected||player.getRealChannel()!=channel||!World.containsNPC(npc)||npc.hasFinished()||!player.withinDistance(npc,8)){end();return;}
   if(++page<pages.length){sendNPCDialogue(npc.getId(),NORMAL,pages[page]);return;}
   if(gifts.length>0&&!Native950InventionItems.exchange(player,new int[0],new int[0],new int[0],gifts,()->phase(player)==expected&&player.getRealChannel()==channel&&player.getDialogueManager().getDialogue()==this&&World.containsNPC(npc)&&player.withinDistance(npc,8))){player.sendMessage("Make room in your backpack and speak to me again.");end();return;}
   end();advance(player,expected,next);
  }
  public void finish(){}
 }
 public static boolean handlesObject(Player p,WorldObject o,int op){if(!active(p)||o==null||op!=1||!onIsland(o))return false;switch(o.getId()){case 110897:case 110898:case 110899:case 110900:case 110907:case 110908:case 110911:case 110912:case 110945:case 110946:case 110947:case 110948:case 141387:return true;default:return false;}}
 public static void object(Player p,WorldObject o,int op){if(!handlesObject(p,o,op))return;int required;WorldTile destination=null;switch(o.getId()){
  case 110897:required=START_DOOR;destination=new WorldTile(p.getX()<=3801?3803:3801,4259,0);break;
  case 110907:case 110908:required=SURVIVAL_GATE;destination=new WorldTile(p.getX()<=3793?3794:3792,4244,0);break;
  case 110898:required=QUEST;destination=new WorldTile(p.getX()<=3776?3777:3775,4242,0);break;
  case 110945:required=MINE;destination=ladderLanding(110947,3672,4326);break;case 110947:p.sendMessage("Use the ladder near Vannaka's rat pit to leave this cave.");return;
  case 110911:case 110912:required=COMBAT;destination=new WorldTile(p.getX()<=3668?3670:3667,o.getY(),0);break; // 952 map: this gate is at 3668,4312-4313
  case 110948:required=FINANCE;destination=ladderLanding(110946,3811,4266);break;case 110946:required=FINANCE;destination=ladderLanding(110948,3698,4314);break;
  case 141387:required=COMBAT;destination=new WorldTile(p.getX()<=3681?3682:3681,4321,0);break;
  case 110899:required=PRAYER;destination=new WorldTile(p.getX()<=3833?3835:3833,4276,0);break;
  case 110900:required=MAGIC;destination=new WorldTile(3826,p.getY()<=4254?4255:4253,0);break;
  default:return;}
  if(phase(p)<required){p.sendMessage(instruction(p));return;}if(destination==null){p.sendMessage("That way is blocked.");return;}World.getRegion(destination.getRegionId(),true);if(!World.isFloorFree(0,destination.getX(),destination.getY())){p.sendMessage("That way is blocked.");return;}
  if(o.getId()>=110945&&o.getId()<=110948){p.resetWalkSteps();p.setNextWorldTile(destination);return;}
  if(!walkDoor(p,o,destination))return;
  if(o.getId()==110897)advance(p,START_DOOR,BRYNNA);if(o.getId()==110907||o.getId()==110908)advance(p,SURVIVAL_GATE,CHEF);
 }
 /** Doorways use the ordinary object swing and clipped walking queue. Only ladders change the world tile. */
 private static boolean walkDoor(Player p,WorldObject door,WorldTile destination){
  if(p.isLocked()||p.getNextWorldTile()!=null||World.getObjectWithType(door,door.getType())!=door)return false;
  if(!World.isSpawnedObject(door)){
   boolean gate=door.getId()==110907||door.getId()==110908||door.getId()==110911||door.getId()==110912;
   boolean opened=gate?com.rs.network.packet.impl.ObjectHandler.handleGate(p,door,6000L):com.rs.network.packet.impl.ObjectHandler.handleDoor(p,door,6000L);
   if(!opened){p.sendMessage("That door will not budge.");return false;}
  }
  int segments=com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new com.rs.game.route.strategy.FixedTileStrategy(destination.getX(),destination.getY()),false);
  if(segments<0||com.rs.game.route.RouteFinder.lastIsAlternative()){p.sendMessage("That way is blocked.");return false;}
  int[] xs=com.rs.game.route.RouteFinder.getLastPathBufferX(),ys=com.rs.game.route.RouteFinder.getLastPathBufferY();int x=p.getX(),y=p.getY(),steps=0;
  for(int i=segments-1;i>=0;i--){steps+=Math.max(Math.abs(xs[i]-x),Math.abs(ys[i]-y));x=xs[i];y=ys[i];}
  if(steps>8){p.sendMessage("That way is blocked.");return false;}
  p.resetWalkSteps();p.setRouteEvent(null);p.setNextFaceEntity(null);
  for(int i=segments-1;i>=0;i--)if(!p.addWalkSteps(xs[i],ys[i],25,true)){p.resetWalkSteps();return false;}
  return true;
 }
 /** The opposite ladder's footprint clips its nominal tile. Use a reachable adjacent floor tile
  * in the actual paired map; never teleport into the ladder or through a surrounding wall. */
 static WorldTile ladderLanding(int id,int x,int y){WorldTile anchor=new WorldTile(x,y,0);World.getRegion(anchor.getRegionId(),true);WorldObject target=null;
  for(int slot=0;slot<4;slot++){WorldObject o=World.getObjectWithSlot(anchor,slot);if(o!=null&&o.getId()==id){target=o;break;}}if(target==null)return null;
  for(int radius=1;radius<=5;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
   if(Math.max(Math.abs(dx),Math.abs(dy))!=radius||!World.isFloorFree(0,x+dx,y+dy))continue;
   int path=com.rs.game.route.RouteFinder.findRoute(0,x+dx,y+dy,0,1,new com.rs.game.route.strategy.ObjectStrategy(target),false);
   if(path==0&&!com.rs.game.route.RouteFinder.lastIsAlternative())return new WorldTile(x+dx,y+dy,0);
  }return null;
 }
 public static void populateRegion(int region){for(int[] row:TUTORS){WorldTile t=new WorldTile(row[1],row[2],0);if(t.getRegionId()!=region)continue;Native950QuestPinFile.verify("/native950/tutorial-island-flow-950.properties");boolean exists=false;for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==row[0]&&n.matches(t)){exists=true;break;}if(!exists)Native950World.getInstance().addAuthoredNpc(NPC.createNative950Diagnostic(row[0],t),null,0);}}
}
