package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;

/** Mandatory Doc introduction. Wiki tutorial37144100/transcript37111955 and five Doc item pages.
 * Only proven client stages5/55/80/105 are projected; internal receipts use an independent saved phase.
 * Native1708,1370/1371, augmentation confirmation, Check and1712 own all skill interaction.
 * Tutorial arrows/cameras and automatic spoken interjections are not yet bound. */
public final class Native950InventionTutorial {
 static final int TAG=219, DONE=15, FLOWERS=2468, AUG_FLOWERS=36599, PALE=29313;
 static final int[] JUNK={36369,36370,36371,36372,36373};
 static final int[][] GAINS={{0,150},{10,150},{2,15,1,67,7,67,28,12},{15,67,24,10},{13,7,38,3}};
 private static final String XP="native950.invention.tutorialAward", BUSY="native950.invention.tutorialReceipt";
 private Native950InventionTutorial(){}
 static boolean valid(byte[] b){return b!=null&&b.length==4&&b[0]==1&&b[1]>=1&&b[1]<=DONE&&b[2]>=0&&b[2]<=31&&b[3]>=0&&b[3]<=1;}
 /** Existing characters retain their already earned access. Never persist a new-player marker at bootstrap. */
 static int phase(Player p){
  if(p==null||!p.isNative950()||Cache.STORE==null)return DONE;
  byte[] b=Native950FeatureState.stored(p).get(TAG);if(b!=null)return valid(b)?b[1]:-1;
  if(p.getSkills().getXp(Skills.INVENTION)>0||Native950ChargePack.installed(p))return migrated(p);
  for(byte n:Native950InventionDiscovery.snapshot(p))if(n!=0)return migrated(p);
  for(int n:Native950Invention.materials(p))if(n>0)return migrated(p);
  return 0;
 }
 static int migrated(Player p){try{Native950FeatureState.put(p,TAG,new byte[]{1,DONE,31,1});}catch(IllegalArgumentException full){/* Existing earned access is retained until a checkpoint has space. */}return DONE;}
 static byte[] state(Player p){byte[] b=Native950FeatureState.stored(p).get(TAG);return valid(b)?b:new byte[]{1,1,0,0};}
 static void set(Player p,int phase){byte[] b=state(p);b[1]=(byte)phase;Native950FeatureState.put(p,TAG,b);Native950InventionGuild.publish(p);}
 static boolean active(Player p){int n=phase(p);return n>0&&n<DONE;}
 static int clientStage(Player p){int n=phase(p);return n==DONE?105:n<=0?0:n<=4?5:n<=10?55:80;}
 static boolean tools(Player p){int n=phase(p);return n>=2;}
 static String access(Player p){int n=phase(p);if(n==DONE)return null;if(n<0)return "Your saved Invention tutorial cannot be read.";
  if(n==0)return "Speak to Doc in the Invention Guild to begin learning Invention.";
  if(p.isXpLocked())return "Enable experience gains before continuing the Invention tutorial.";
  return Native950InventionGuild.inGuild(p)?null:"Return to Doc in the Invention Guild to continue your tutorial.";
 }
 static String step(Player p,boolean allowed){String why=access(p);if(why!=null)return why;return phase(p)==DONE||allowed?null:"Finish Doc's current lesson first. Speak to him for guidance.";}
 static String discoveryRefusal(Player p,int id){int n=phase(p);return step(p,n==1&&id==3||n==5&&id==1||n==11&&id==0);}
 static String manufactureRefusal(Player p,int id){int n=phase(p);return step(p,n==3&&id==36389||n==7&&id==36725||n==12&&id==36719);}
 static String augmentRefusal(Player p,int id){return step(p,phase(p)==9&&id==FLOWERS);}
 static String gizmoRefusal(Player p,int id){return step(p,phase(p)==13&&id==36719);}
 public static boolean mayGainXp(Player p){return Boolean.TRUE.equals(p.getTemporaryAttributtes().get(XP))||phase(p)==DONE;}
 static double award(Player p,double xp){if(!active(p))return p.getSkills().addXp(Skills.INVENTION,xp);
  p.getTemporaryAttributtes().put(XP,Boolean.TRUE);try{return p.getSkills().addNative950RewardXp(Skills.INVENTION,xp);}finally{p.getTemporaryAttributtes().remove(XP);}}
 static double discovered(Player p,int id,double normal){int n=phase(p);double xp=award(p,n==1?200:n==5?250:n==11?400:normal);
  if(n==1&&id==3)set(p,2);else if(n==5&&id==1)set(p,6);else if(n==11&&id==0)set(p,12);return xp;}
 static void manufactured(Player p,int id){int n=phase(p);if(n==3&&id==36389)set(p,4);else if(n==7&&id==36725)set(p,8);else if(n==12&&id==36719)set(p,13);}
 static void installed(Player p){if(phase(p)==4){award(p,150);set(p,5);p.sendMessage("Talk to Doc about augmenting equipment, then discover an augmentor.");}}
 static void augmented(Player p,int id){if(phase(p)==9&&id==FLOWERS){set(p,10);p.sendMessage("Right-click your augmented flowers and choose Check.");}}
 /** Transcript explicitly reaches level3 after inspecting the flowers. Its numeric XP award is absent.
  * Reconcile only the missing amount to the proven level, once; do not invent a generic Check reward. */
 static void checked(Player p,int id){if(phase(p)==10&&id==AUG_FLOWERS){double missing=Skills.getXPForLevel(Skills.INVENTION,3)-p.getSkills().getXp(Skills.INVENTION);if(missing>0)award(p,missing);set(p,11);p.sendMessage("Discover the Gizmo blueprint at the workbench.");}}
 static boolean protectedItem(Player p,int id){return active(p)&&(junkIndex(id)>=0||id==36389||id==36725||id==FLOWERS||id==AUG_FLOWERS||id==36719||id==36720);}
 static void built(Player p,int id){if(phase(p)==13&&id==36719){set(p,14);p.sendMessage("You may install the gizmo on your flowers, or keep it. Speak to Doc to finish.");}}
 static boolean doc(int id){return id==22151||id==22152||id==22153||id==25106;}
 static boolean handlesNpc(NPC n,int option){
  if(n==null||!doc(n.getId())||option<1)return false;
  String label=null;
  try{label=n.getNative950MenuOption(option);}catch(RuntimeException ignored){label=null;}
  if(label!=null)return label.equalsIgnoreCase("Talk to")||label.equalsIgnoreCase("Talk-to")||label.equalsIgnoreCase("Tutorials");
  return option==1||option==4;
 }
 static boolean owns(Player p,int id){if(p.getInventory().containsItem(id,1)||p.getBank().containsItem(id,1))return true;
  for(Item i:p.getEquipment().getItems().getItems())if(i!=null&&i.getId()==id)return true;return false;}
 static boolean give(Player p,byte[] next,Item...items){if(Boolean.TRUE.equals(p.getTemporaryAttributtes().get(BUSY)))return false;
  Native950FeatureState before=Native950FeatureState.stored(p);try{before.with(TAG,next);}catch(IllegalArgumentException full){p.sendMessage("Your tutorial progress could not be saved.");return false;}
  Object action=p.getActionManager().getAction(),dialogue=p.getDialogueManager().getDialogue(),central=Native950InventionScreens.central(p),channel=p.getRealChannel();
  p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
   if(!Native950InventionItems.exchange(p,new int[0],new int[0],new int[0],items,()->Native950FeatureState.stored(p)==before&&p.getActionManager().getAction()==action&&p.getDialogueManager().getDialogue()==dialogue&&Native950InventionScreens.central(p)==central&&p.getRealChannel()==channel&&Native950Invention.baseRequirement(p)==null&&!p.isXpLocked()&&Native950InventionGuild.inGuild(p))){p.sendMessage("Make room in your backpack, then try again.");return false;}
   Native950FeatureState.put(p,TAG,next);Native950InventionGuild.publish(p);return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 static void interact(Player p,NPC npc,int option){if(!handlesNpc(npc,option))return;
  if(!Native950InventionGuild.inGuild(p)){p.sendMessage("Doc teaches Invention inside the Invention Guild, north-east of Falador.");return;}
  String why=Native950Invention.baseRequirement(p);if(why==null&&p.isXpLocked()&&phase(p)!=DONE)why="Enable experience gains before beginning this lesson.";
  if(why!=null){Native950PofDialogue.open(p,Native950PofDialogue.npcPage(22153,why));return;}int n=phase(p);if(n<0){p.sendMessage(access(p));return;}
  if(n==0){try{Native950FeatureState.put(p,TAG,new byte[]{1,1,0,0});}catch(IllegalArgumentException full){p.sendMessage("Your tutorial progress could not be saved.");return;}n=1;Native950InventionGuild.publish(p);}
  if(n==6&&state(p)[3]==0){byte[] b=state(p);b[3]=1;if(!give(p,b,new Item(PALE,2000)))return;}
  if(n==8){byte[] b=state(p);b[1]=9;if(!give(p,b,new Item(FLOWERS,1)))return;n=9;}
  if(n==14){byte[] b=state(p);b[1]=DONE;if(!give(p,b,new Item(36374,3)))return;n=DONE;}
  if(n==1||(n==DONE&&!Native950InventionDiscovery.discoveredId(p,3))){Native950PofDialogue.open(p,
    Native950PofDialogue.npcPage(22153,"I'm Doc. I want a machine that runs on divine energy, and I need somewhere to store it."),
    Native950PofDialogue.npcPage(22153,"Use Discover on my workbench. The charge pack is the first project on the left."),
    Native950PofDialogue.npcPage(22153,"Choose five modules, prototype them, then put them in the right order. That discovers the blueprint."));return;}
  String[] tips={"", "Divine energy can power inventions. Use Discover on my workbench, then solve the charge pack blueprint.",
   "I've added inventor's tools and a materials bag to your tool belt. Search the parts bin, then drag the timber and clothes onto your backpack's Invention icon.",
   "You have the materials. Choose Manufacture on the workbench and make a charge pack.",
   "Add the charge pack to your tool belt using its backpack option.",
   "Discover the augmentor blueprint at the workbench. It will let us improve equipment.",
   "Take the broken dagger, cracked orb and broken longbow from my parts bin. Disassemble them; the pale energy will power your augmentor.",
   "Use the workbench to manufacture an augmentor.", "", "Use your augmentor on these purple flowers, then confirm the augmentation.",
   "Choose Check on your augmented flowers to inspect their item level.", "Discover the Gizmo blueprint at the workbench.",
   "Manufacture a weapon gizmo shell at the workbench.", "Choose Add materials on your weapon gizmo shell. Select materials on its perk board and create a gizmo.",
   "", "You've learned the basics of Invention. Discover more blueprints as your level grows."};
  Native950PofDialogue.open(p,Native950PofDialogue.npcPage(22153,tips[n]));
 }
 static void partsBin(Player p,WorldObject o){int n=phase(p);if(n!=2&&n!=6){p.sendMessage("There is nothing more you need from the parts bin.");return;}
  String why=access(p);if(why!=null){p.sendMessage(why);return;}byte[] b=state(p);List<Item> items=new ArrayList<>();
  for(int i=n==2?0:2;i<(n==2?2:5);i++)if((b[2]&(1<<i))==0&&!owns(p,JUNK[i]))items.add(new Item(JUNK[i],1));
  if(items.isEmpty()){p.sendMessage("Disassemble the parts you have already taken.");return;}verify();give(p,b,items.toArray(new Item[0]));
 }
 static int junkIndex(int id){for(int i=0;i<JUNK.length;i++)if(JUNK[i]==id)return i;return -1;}
 static boolean disassemble(Player p,int id){return disassemble(p,id,p.getInventory().items.lookupSlot(id));}
 static boolean disassemble(Player p,int id,int slot){int index=junkIndex(id);if(index<0||slot<0||slot>=28)return false;
  return p.getActionManager().setAction(new LessonDisassembly(p,index,slot));}
 static final class LessonDisassembly extends Action {
  final int index,slot;final Item selected;final byte[] before;final WorldTile origin;final Object channel,controller;boolean committing;
  LessonDisassembly(Player p,int i,int slot){index=i;this.slot=slot;selected=p.getInventory().getItem(slot);before=Native950FeatureState.stored(p).get(TAG);origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();}
  boolean valid(Player p){int n=phase(p);return selected!=null&&p.getInventory().getItem(slot)==selected&&selected.getId()==JUNK[index]&&selected.getAmount()==1&&Native950ItemState.supported(selected)&&Native950ItemState.capture(selected).isEmpty()&&Arrays.equals(before,Native950FeatureState.stored(p).get(TAG))&&(n==2&&index<2||n==6&&index>=2&&state(p)[3]==1)&&(state(p)[2]&(1<<index))==0&&access(p)==null&&Native950Invention.disassemblyReady(p)&&origin.matches(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&!p.isUnderCombat();}
  public boolean start(Player p){verify();if(!valid(p)){p.sendMessage("Continue Doc's current lesson before disassembling these parts.");return false;}setActionDelay(p,1);return true;}
  public boolean process(Player p){return valid(p)&&p.getActionManager().getAction()==this;}
  public int processWithDelay(Player p){if(committing||!process(p))return -1;
   int[] stock=Native950Invention.materials(p);for(int i=0;i<GAINS[index].length;i+=2)if(stock[GAINS[index][i]]>Native950Invention.materialCap(GAINS[index][i])-GAINS[index][i+1])return -1;
   committing=true;try{if(!Native950InventionItems.exchange(p,new int[]{slot},new int[]{JUNK[index]},new int[]{1},new Item[0],()->process(p)&&p.getInventory().getItem(slot)==selected&&Arrays.equals(stock,Native950Invention.materials(p))))return -1;
    for(int i=0;i<GAINS[index].length;i+=2)stock[GAINS[index][i]]+=GAINS[index][i+1];Native950Invention.restoreMaterials(p,stock);award(p,30);
    byte[] b=state(p);b[2]|=1<<index;if(b[1]==2&&(b[2]&3)==3)b[1]=3;else if(b[1]==6&&b[2]==31)b[1]=7;Native950FeatureState.put(p,TAG,b);Native950InventionGuild.publish(p);
    p.setNextAnimation(new Animation(27997));p.sendMessage("You recover the materials from Doc's parts.");return -1;
   }finally{committing=false;}
  }
  public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,1);}
 }
 static void verify(){Native950QuestPinFile.verify("/native950/invention-tutorial-950.properties");}
 static void populateRegion(int region){if(region!=((96<<8)|16))return;verify();for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&handlesNpc(n,1)&&n.getRegionId()==region)return;
  NPC doc=NPC.createNative950Diagnostic(22153,new WorldTile(6167,1045,0));Native950World.getInstance().addAuthoredNpc(doc,null,0);}
 static List<Native950ItemCatalog.Entry> itemEntries(){verify();List<Native950ItemCatalog.Entry> out=new ArrayList<>();for(int id:new int[]{36369,36370,36371,36372,36373,36374,FLOWERS,AUG_FLOWERS}){com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(id);out.add(new Native950ItemCatalog.Entry(id,d.name,d.isStackable(),d.inventoryOptions));}return out;}
}
