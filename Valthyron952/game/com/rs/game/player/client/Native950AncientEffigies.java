package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import java.util.function.IntUnaryOperator;

/** Ancient effigies37088939: persistent pair per instance, four boosted-level stages, exact unmodified reward XP. */
public final class Native950AncientEffigies {
 static final int FIRST=18778,LAST=18781,LAMP=18782,ANTIQUE=18783;
 static final int[][] PAIRS={{Skills.CRAFTING,Skills.AGILITY},{Skills.CONSTRUCTION,Skills.THIEVING},{Skills.FIREMAKING,Skills.COOKING},{Skills.FISHING,Skills.FARMING},{Skills.FLETCHING,Skills.WOODCUTTING},{Skills.HERBLORE,Skills.HUNTER},{Skills.SMITHING,Skills.MINING},{Skills.RUNECRAFTING,Skills.SUMMONING}};
 static IntUnaryOperator random=com.rs.utils.Utils::random;private static Object verified;
 private Native950AncientEffigies(){}
 static boolean effigy(int id){return id>=FIRST&&id<=LAST;}
 public static void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/ancient-effigies-950.properties");verified=Cache.STORE;}
 static int pair(Item item){return item!=null&&effigy(item.getId())&&item.getAmount()==1&&Native950ItemState.supported(item)&&item.getCharges()>=1&&item.getCharges()<=8?item.getCharges()-1:-1;}
 static Item initialized(int id,int pair){if(!effigy(id)||pair<0||pair>=8)throw new IllegalArgumentException();Item item=new Item(id);item.setCharges(pair+1);item.generateUUID();return item;}
 /** First observation fixes the preference permanently. Each individual remains non-stacking in the bank. */
 static void initialize(Item item){if(item!=null&&effigy(item.getId())&&item.getAmount()==1&&Native950Nexus.ordinary(item)){item.setCharges(random.applyAsInt(8)+1);item.generateUUID();}}
 static void observe(Player p){if(p==null||!p.isNative950()||p.getInventory()==null||Cache.STORE==null||!Cache.isFlatReadOnly())return;for(Item item:p.getInventory().items.getItems())initialize(item);}
 static boolean handles(int id,String option){return effigy(id)&&"Investigate".equalsIgnoreCase(option)||(id==LAMP||id==ANTIQUE)&&"Rub".equalsIgnoreCase(option);}
 static int first(Player p){for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item!=null&&effigy(item.getId())&&item.getAmount()==1&&Native950ItemState.supported(item))return slot;}return -1;}
 static boolean minas(NPC npc){return npc!=null&&npc.getId()==5931&&npc.getPlane()==1&&npc.getX()>=3255&&npc.getX()<=3269&&npc.getY()>=3444&&npc.getY()<=3464&&!npc.hasFinished()&&World.getNPCs().get(npc.getIndex())==npc;}
 static boolean handlesNpc(Player p,NPC npc,int option){return option==1&&minas(npc)&&first(p)>=0;}
 static boolean beside(Player p,NPC npc){return minas(npc)&&p.getPlane()==npc.getPlane()&&p.withinDistance(npc,3);}
 static void talk(Player p,NPC npc){int slot=first(p);if(slot<0||!beside(p,npc))return;Item selected=p.getInventory().getItem(slot);initialize(selected);Native950ItemState state=Native950ItemState.capture(selected);
  p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Donate your first ancient effigy for a 5,000 XP lamp?","Donate the effigy","Keep it");}public void run(int face,int button){boolean yes=button==OPTION_1;end();if(yes&&beside(player,npc)&&player.getInventory().getItem(slot)==selected&&state.equals(Native950ItemState.capture(selected)))donate(player,npc,slot);}public void finish(){}});
 }
 static boolean donate(Player p,NPC npc,int slot){if(!Native950RunePouches.live(p)||!beside(p,npc)||slot!=first(p))return false;Item source=p.getInventory().getItem(slot);Item output=new Item(ANTIQUE);Native950Containers c=Native950Skilling.containers(p);Native950FeatureState before=Native950FeatureState.stored(p);if(!Native950GraceOfTheElves.commit(p,c.prepareItemExchange(new int[]{slot},new int[]{source.getId()},new int[]{1},new Item[]{output}),before,before,new Item[]{source},new Item[]{output},()->beside(p,npc)&&p.getInventory().getItem(slot)==source&&slot==first(p),()->{}))return false;p.sendMessage("Historian Minas accepts the effigy and gives you an antique lamp. It grants 5,000 XP in a skill at level 50 or above.");return true;}
 static void item(Player p,int slot,int id,String option){if(!handles(id,option)||!Native950RunePouches.live(p)||slot<0||slot>=28)return;Item source=p.getInventory().getItem(slot);if(source==null||source.getId()!=id||source.getAmount()!=1)return;verify();if(id==LAMP||id==ANTIQUE){lamp(p,slot,id);return;}initialize(source);int pair=pair(source);if(pair<0)return;
  final Native950ItemState state=Native950ItemState.capture(source);int level=91+2*(id-FIRST);p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Nourish the effigy (level "+level+")",Native950Dnd.skillName(PAIRS[pair][0]),Native950Dnd.skillName(PAIRS[pair][1]),"Cancel");}public void run(int face,int button){int choice=button==OPTION_1?0:button==OPTION_2?1:-1;end();if(choice>=0&&player.getInventory().getItem(slot)==source&&state.equals(Native950ItemState.capture(source)))nourish(player,slot,PAIRS[pair][choice]);}public void finish(){}});
 }
 static boolean nourish(Player p,int slot,int skill){if(!Native950RunePouches.live(p)||slot<0||slot>=28)return false;Item source=p.getInventory().getItem(slot);int pair=pair(source);if(pair<0||skill!=PAIRS[pair][0]&&skill!=PAIRS[pair][1])return false;int stage=source.getId()-FIRST,level=91+stage*2;if(p.getSkills().getLevel(skill)<level){p.sendMessage("The effigy requires level "+level+" "+Native950Dnd.skillName(skill)+". Visible boosts can help.");return false;}if(p.isXpLocked()||p.getSkills().getXp(skill)>=Skills.MAXIMUM_EXP){p.sendMessage("You cannot receive experience in that skill right now.");return false;}
  int next=random.applyAsInt(7);if(next>=pair)next++;Item output=stage==3?new Item(LAMP):initialized(source.getId()+1,next);Native950Containers c=Native950Skilling.containers(p);Native950FeatureState before=Native950FeatureState.stored(p);double xp=15000+5000*stage;
  if(!Native950GraceOfTheElves.commit(p,c.prepareItemExchange(new int[]{slot},new int[]{source.getId()},new int[]{1},new Item[]{output}),before,before,new Item[]{source},new Item[]{output},()->p.getInventory().getItem(slot)==source&&!p.isXpLocked()&&p.getSkills().getXp(skill)<Skills.MAXIMUM_EXP,()->p.getSkills().addNative950RewardXp(skill,xp)))return false;
  p.sendMessage("The effigy grants you "+(int)xp+" "+Native950Dnd.skillName(skill)+" experience."+(stage==3?" It crumbles, revealing a dragonkin lamp.":" Its preferred memories have changed."));return true;
 }
 static double lampXp(int level){return lampXp(Skills.ATTACK,level);}
 static double lampXp(int skill,int level){if(level<30)return Skills.getXPForLevel(skill,level+1)-Skills.getXPForLevel(skill,level);return Math.floor((level*(double)level*level-2D*level*level+100D*level)/20D);}
 static void lamp(Player p,int slot,int id){Item held=p.getInventory().getItem(slot);if(!Native950Nexus.ordinary(held))return;Native950DndSkillChoice.open(p,slot,id,"Choose a skill.",Native950Dnd.SKILLS,skill->claimLamp(p,slot,id,skill));}
 static boolean claimLamp(Player p,int slot,int id,int skill){if(!Native950RunePouches.live(p)||slot<0||slot>=28||(id!=LAMP&&id!=ANTIQUE)||skill<0||skill>=Skills.SKILL_COUNT)return false;Item source=p.getInventory().getItem(slot);if(source==null||source.getId()!=id||source.getAmount()!=1||!Native950Nexus.ordinary(source))return false;int level=p.getSkills().getLevelForXp(skill);if(id==ANTIQUE&&level<50){p.sendMessage("Choose a skill at level 50 or above.");return false;}if(p.isXpLocked()||p.getSkills().getXp(skill)>=Skills.MAXIMUM_EXP||skill==Skills.INVENTION&&!Native950InventionTutorial.mayGainXp(p))return false;double xp=id==ANTIQUE?5000:lampXp(skill,level);Native950Containers c=Native950Skilling.containers(p);Native950FeatureState before=Native950FeatureState.stored(p);
  if(!Native950GraceOfTheElves.commit(p,c.prepareItemExchange(new int[]{slot},new int[]{id},new int[]{1},new Item[0]),before,before,new Item[]{source},new Item[0],()->p.getInventory().getItem(slot)==source&&!p.isXpLocked()&&p.getSkills().getLevelForXp(skill)==level&&p.getSkills().getXp(skill)<Skills.MAXIMUM_EXP&&(skill!=Skills.INVENTION||Native950InventionTutorial.mayGainXp(p)),()->p.getSkills().addNative950RewardXp(skill,xp)))return false;
  p.sendMessage("You gain "+(int)xp+" "+Native950Dnd.skillName(skill)+" experience... but at what cost?");if(id==LAMP&&Native950QuestRegistry.status(p,292)==2&&Native950Dnd.get(p,"effigy.effy")==0&&random.applyAsInt(100)==0){Native950Dnd.put(p,"effigy.effy",1);Native950Dnd.give(p,42459,1);p.sendMessage("<col=00ff00>You have unlocked Effy!</col>");}return true;
 }
}
