package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real modern-island actors, mapped objects and encrypted controls; no fabricated lesson receipts. */
public final class Native950TutorialIslandLessonsAcceptance {
 private static int checks;
 private static void check(boolean v,String m){checks++;if(!v)throw new AssertionError(m);System.out.println("OK "+checks+" "+m);}
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{journey();return null;}).get(180,TimeUnit.SECONDS);
  check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler remains healthy");System.out.println("PASS: Tutorial Island lessons "+checks+" checks.");
 }
 private static WorldObject object(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);WorldObject o=World.getObjectWithType(t,10);if(o==null||o.getId()!=id)o=World.getObjectWithType(t,0);check(o!=null&&o.getId()==id,"Actual mapped object "+id+" at "+x+","+y);return o;}
 private static NPC npc(int id){for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==id&&Native950TutorialIsland.onIsland(n))return n;throw new AssertionError("Missing authored tutor "+id);}
 private static void talk(Native950QuestTestFixture f,int id){f.talk(npc(id));check(f.player.getDialogueManager().hasDialogue(),"Native tutor dialogue "+id);for(int i=0;i<12&&f.player.getDialogueManager().hasDialogue();i++)f.cont();check(!f.player.getDialogueManager().hasDialogue(),"Tutor dialogue completes "+id);f.run(2);}
 private static void phase(Native950QuestTestFixture f,int expected){check(Native950TutorialIsland.phase(f.player)==expected,"Earned phase "+expected+" (actual "+Native950TutorialIsland.phase(f.player)+")");}
 private static void click(Native950QuestTestFixture f,WorldObject o,int opt){f.approach(o);f.objectClick(o,opt,o.getId());f.run(2);}
 private static void select(Native950QuestTestFixture f,int product,boolean smelt){int[] p=Native950ForgeUi.pathForProduct(product,smelt),m=Native950ForgeUi.materialPath(p[0],smelt);f.button(37,m[0],1,m[1],m[2]);f.button(37,p[1],1,p[2],p[3]);}
 private static void until(Native950QuestTestFixture f,int id,int amount,int max){for(int i=0;i<max&&f.amount(id)<amount;i++)f.run(1);check(f.amount(id)>=amount,"Actual output "+id+" x"+amount+(f.amount(id)<amount?"; messages "+f.messages():""));f.input.walking();f.run(1);}
 private static void journey()throws Exception{
  Native950TutorialIslandLessons.verify();
  Native950QuestTestFixture f=new Native950QuestTestFixture("tilessons",new WorldTile(3807,4251,0));try{
   // Appearance/admission are separately tested. The one starting fixture is immediately before Brynna.
   Native950FeatureState.put(f.player,Native950TutorialIsland.TAG,new byte[]{1,3,0,0,0});
   for(int rx=57;rx<=60;rx++)for(int ry=66;ry<=67;ry++){World.getRegion((rx<<8)|ry,true);Native950TutorialIsland.populateRegion((rx<<8)|ry);}
   talk(f,25274);phase(f,Native950TutorialIsland.LOG);
   WorldObject tree=object(110927,3810,4248);click(f,tree,1);until(f,42297,1,15);phase(f,Native950TutorialIsland.FIRE);
   check(f.xp(Skills.WOODCUTTING)>0,"Chopping awards real Woodcutting XP");
   f.move(3807,4247,0);WorldTile fireTile=new WorldTile(f.player);f.itemOption(f.slot(42297),2);f.run(8);phase(f,Native950TutorialIsland.FISH);
   WorldObject fire=World.getObjectWithType(fireTile,10);check(fire!=null&&fire.getId()==110942&&f.amount(42297)==0,"Light consumes tutorial log and creates authored fire");
   NPC fish=npc(25285);check(fish.getX()==3808&&fish.getY()==4242,"Fishing actor uses authored tracker anchor");f.approachNpc(fish);f.npcClick(fish,1);until(f,42298,1,15);phase(f,Native950TutorialIsland.BURN);
   f.approach(fire);f.useItemOnObject(42298,fire);until(f,42299,1,15);phase(f,Native950TutorialIsland.RETRY);
   int beforeInputs=f.inputs,beforeFrames=f.decoded;f=f.relog("tiresume");phase(f,Native950TutorialIsland.RETRY);check(f.amount(42299)==1&&!Native950TutorialIsland.allowed(f.player,Native950TutorialIsland.Lesson.SHRIMP_BURNT),"Real save/relogin preserves first burn and cannot repeat its mandatory lesson");
   talk(f,25274);f.approachNpc(fish);f.npcClick(fish,1);until(f,42298,1,15);
   f.approach(fire);f.useItemOnObject(42298,fire);until(f,315,1,15);phase(f,Native950TutorialIsland.SURVIVAL_DONE);
   talk(f,25274);phase(f,Native950TutorialIsland.SURVIVAL_GATE);click(f,object(110907,3793,4244),1);f.run(2);phase(f,Native950TutorialIsland.CHEF);
   talk(f,25275);phase(f,Native950TutorialIsland.WATER);check(f.amount(42303)==1&&f.amount(42300)==1,"Chef gives exact modern tutorial bucket and flour");
   // Empty is a genuine tutorial option. The teacher replaces lost essentials without giving duplicate buckets.
   f.itemOption(f.slot(42300),7);check(f.amount(42300)==0&&f.amount(42301)==1,"Empty flour preserves its empty pot");talk(f,25275);check(f.amount(42300)==1&&f.amount(42303)==1,"Chef replaces emptied flour without duplicating bucket");
   WorldObject sink=object(110943,3781,4238);f.approach(sink);f.useItemOnObject(42303,sink);until(f,42302,1,8);phase(f,Native950TutorialIsland.DOUGH);
   f.useItemOnItem(42302,42300);int replaced=f.slot(42300);f.player.getInventory().items.set(replaced,new Item(42300));f.run(4);check(f.amount(2307)==0&&f.amount(42300)==1&&f.amount(42302)==1,"Replacing exact flour during delayed mixing cancels without consuming either ingredient");phase(f,Native950TutorialIsland.DOUGH);f.useItemOnItem(42302,42300);until(f,2307,1,8);phase(f,Native950TutorialIsland.BREAD);check(f.amount(42303)==1&&f.amount(42300)==0&&f.amount(42302)==0,"Dough consumes exact flour/water and returns containers");
   WorldObject range=object(110944,3779,4233);f.approach(range);f.useItemOnObject(2307,range);f.run(2);check(f.player.getInterfaceManager().getNative950ProductionMenu().isNativeOpen(),"Bread opens native Make-X");f.response(1370,30);until(f,2309,1,15);phase(f,Native950TutorialIsland.CHEF_DONE);
   talk(f,25275);phase(f,Native950TutorialIsland.QUEST);talk(f,25276);phase(f,Native950TutorialIsland.QUEST_LIST);
   f.button(1431,0,1,3,-1);f.button(1477,715,1,7,-1);phase(f,Native950TutorialIsland.QUEST_DONE);f.button(1477,718,1,1,-1);talk(f,25276);phase(f,Native950TutorialIsland.MINE);
   click(f,object(110945,3792,4271),1);f.run(3);check(f.player.getX()<3700,"Quest ladder enters actual tutorial mine");talk(f,25277);phase(f,Native950TutorialIsland.TIN);
   click(f,object(113029,3670,4307),1);until(f,438,2,200);phase(f,Native950TutorialIsland.COPPER);
   click(f,object(113026,3659,4310),1);until(f,436,2,200);phase(f,Native950TutorialIsland.MINER_SMELT);
   talk(f,25277);phase(f,Native950TutorialIsland.SMELT);WorldObject furnace=object(110954,3662,4302);click(f,furnace,1);
   check(f.player.getInterfaceManager().containsInterface(37),"Tutorial furnace opens authored native forge37");select(f,2349,true);f.button(37,35,1,1,-1);f.button(37,163,1,-1,-1);until(f,2349,2,40);phase(f,Native950TutorialIsland.MINER_SMITH);
   talk(f,25277);phase(f,Native950TutorialIsland.SMITH);WorldObject anvil=object(113258,3659,4304);click(f,anvil,1);check(f.player.getInterfaceManager().containsInterface(37),"Tutorial anvil opens native forge37");select(f,1205,false);f.button(37,163,1,-1,-1);until(f,1205,1,300);phase(f,Native950TutorialIsland.MINER_DONE);
   check(f.amount(2349)==0,"Bronze dagger consumes both earned bronze bars");talk(f,25277);phase(f,Native950TutorialIsland.COMBAT);
   for(int skill:new int[]{Skills.WOODCUTTING,Skills.FIREMAKING,Skills.FISHING,Skills.COOKING,Skills.MINING,Skills.SMITHING}){f.player.getSkills().addXp(skill,100000);check(f.xp(skill)==Skills.getXPForLevel(skill,3),"Tutorial XP capped at level3 for skill "+skill);}
   double attack=f.xp(Skills.ATTACK);f.player.getSkills().addXp(Skills.ATTACK,200);check(f.xp(Skills.ATTACK)>attack+174,"Combat XP remains uncapped by tutorial gathering limits");
   check(f.inputs>35&&f.decoded>50,"Journey uses actual encrypted client/server traffic");System.out.println("Encrypted inputs="+(beforeInputs+f.inputs)+" frames="+(beforeFrames+f.decoded));f.run(5);
  }finally{f.close();}
 }
}
