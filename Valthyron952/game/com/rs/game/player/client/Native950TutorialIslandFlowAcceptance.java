package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.player.Skills;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Actual cache terrain, native NPC conversations, bank and management screens, and Home Teleport.
 * Lesson receipts and fresh-profile admission have separate full-action acceptance programs. */
public final class Native950TutorialIslandFlowAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void phase(Native950QuestTestFixture f,int n){check(Native950TutorialIsland.phase(f.player)==n,"expectedphase"+n+" actual"+Native950TutorialIsland.phase(f.player)+" "+f.messages());}
 static void setup(Native950QuestTestFixture f,int phase){Native950FeatureState.put(f.player,221,new byte[]{1,(byte)phase,2,2,2});f.player.getTemporaryAttributtes().remove("native950.tutorialIsland.shown");}
 static NPC npc(int id){for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==id&&Native950TutorialIsland.onIsland(n))return n;throw new AssertionError("npc"+id);}
 static void talk(Native950QuestTestFixture f,int id){f.talk(npc(id));check(f.player.getDialogueManager().getDialogue() instanceof Native950TutorialIsland.Tutor,"genuine tutorroute "+id+" "+f.messages());int guard=0;while(f.player.getDialogueManager().hasDialogue()&&guard++<10){f.cont();f.run(1);}check(guard<10,"dialogue terminated");}
 static WorldObject object(int id,int x,int y){WorldTile t=new WorldTile(x,y,0);World.getRegion(t.getRegionId(),true);for(int slot=0;slot<4;slot++){WorldObject o=World.getObjectWithSlot(t,slot);if(o!=null&&o.getId()==id)return o;}throw new AssertionError("cache object "+id+" at"+x+","+y);}
 static void click(Native950QuestTestFixture f,WorldObject o){f.approach(o);f.objectClick(o,1,o.getId());f.run(5);}
 static void page(Native950QuestTestFixture f,int menu,int number){f.button(1431,0,1,menu,-1);f.run(1);f.button(1477,715,1,number*4-1,-1);f.run(1);}
 static void run()throws Exception{
  for(int r:new int[]{15170,15426,14659}){World.getRegion(r,true);Native950TutorialIsland.populateRegion(r);}
  for(int id=25273;id<=25281;id++)check(npc(id)!=null,"all nine tutors "+id);
  check(npc(25285).getX()==3808&&npc(25285).getY()==4242,"authored fishing target");
  check(new Native950RegionMusicCatalog().lookup(15170).archiveId==33928,"current Newbie Melody audio");
  try(Native950QuestTestFixture f=new Native950QuestTestFixture("islandflow",Native950TutorialIsland.START)){
   Player p=f.player;check(!Native950TutorialIsland.active(p),"absent marker leaves oldprofile alone");Native950TutorialIsland.initializeNewAccount(p);phase(f,0);
   setup(f,1);talk(f,25273);phase(f,2);click(f,object(110897,3802,4259));phase(f,3);check(p.getX()==3803,"start door crossing");
   click(f,object(110907,3793,4244));phase(f,3);check(p.getX()>=3793,"early gate keeps tutorial lesson");
   talk(f,25274);phase(f,4);Native950TutorialIsland.completed(p,Native950TutorialIsland.Lesson.BREAD,2309);phase(f,4);
   setup(f,11);click(f,object(110907,3793,4244));phase(f,12);
   talk(f,25275);phase(f,13);check(f.amount(42300)==1&&f.amount(42303)==1,"chef supplies exactly once");talk(f,25275);check(f.amount(42300)==1&&f.amount(42303)==1,"repeat no duplicate supplies");
   p.getInventory().items.set(f.slot(42300),null);talk(f,25275);check(f.amount(42300)==1&&f.amount(42303)==1,"lost flour recovery");
   setup(f,17);talk(f,25276);phase(f,18);page(f,3,2);phase(f,19);
   check(Native950TutorialIsland.allowed(p,Native950TutorialIsland.Lesson.LOG)&&Native950TutorialIsland.allowed(p,Native950TutorialIsland.Lesson.SHRIMP_COOKED),"earlier gathering remains available before cave entry");
   Native950TutorialIsland.completed(p,Native950TutorialIsland.Lesson.SHRIMP_COOKED,315);phase(f,19);talk(f,25276);phase(f,20);
   click(f,object(110945,3792,4271));check(p.withinDistance(new WorldTile(3672,4326,0),3),"cave ladder down "+p+" "+f.messages());
   click(f,object(110947,3672,4326));check(p.getX()<3705&&p.getY()>4295,"mining entrance ladder is one way");
   setup(f,28);click(f,object(110911,3678,4310));check(p.getX()==3679,"mining gate crossing");talk(f,25278);phase(f,29);check(f.amount(1205)==1,"lost weapon recovery");
   f.run(2);int equip=0;for(int op=1;op<=8;op++)if(Native950InventoryMenu.equipmentCacheOption(p,1205,op)>0){equip=op;break;}check(equip>0,"cache-native dagger wield operation");f.itemOption(f.slot(1205),equip);f.run(1);Native950TutorialIsland.tick(p);phase(f,30);check(Native950TutorialIsland.mayAttack(p,npc(25282)),"equipped native weapon admits rat");
   setup(f,31);talk(f,25278);phase(f,32);click(f,object(110948,3695,4333));check(p.withinDistance(new WorldTile(3815,4278,0),3),"combat ladder up "+p+" "+f.messages());
   talk(f,25279);phase(f,33);WorldObject booth=object(110956,3825,4276);f.approach(booth);f.objectClick(booth,2,booth.getId());f.run(5);phase(f,34);check(p.getInterfaceManager().containsInterface(517),"real bank517");f.closeModal();f.run(1);talk(f,25279);phase(f,35);
   click(f,object(110899,3834,4276));talk(f,25280);phase(f,36);page(f,2,6);phase(f,37);talk(f,25280);phase(f,38);
   click(f,object(110900,3826,4254));talk(f,25281);phase(f,39);page(f,2,3);phase(f,40);
   check(!Native950LodestoneTeleport.start(p,new WorldTile(3233,3221,0)),"no exit before last instructor conversation");talk(f,25281);phase(f,41);
   talk(f,31406);phase(f,41);check(npc(31406).getX()==3836&&npc(31406).getY()==4237,"optional game-mode tutor at authored anchor");
   f.give(42297,1);f.give(42298,1);f.give(42299,1);
   f.button(1465,34,1,-1,-1);f.run(1);check(p.getInterfaceManager().containsInterface(1092),"native lodestone map");
   f.button(1092,20,1,-1,-1);f.run(1);phase(f,41);check(Native950TutorialIsland.onIsland(p),"wrong lodestone blocked");
   f.button(1092,17,1,-1,-1);for(int i=0;i<80&&Native950TutorialIsland.active(p);i++)f.run(1);
   f.run(14);phase(f,42);check(p.getX()==3233&&p.getY()==3221,"Home Teleport really reaches Lumbridge");
   check(f.amount(42297)==0&&f.amount(42298)==0&&f.amount(42299)==0&&f.amount(42300)==0&&f.amount(42303)==0,"departure removes only tutorial variant identities");
   check(f.amount(1511)==1&&f.amount(317)==1&&f.amount(323)==1&&f.amount(1933)==1&&f.amount(1925)==1,"real Home Teleport keeps and converts carried supplies");
   byte[] state=Native950FeatureState.stored(p).get(221);check(state!=null&&state[1]==42,"completion persists");
   Native950FeatureState.put(p,221,new byte[]{99});check(Native950TutorialIsland.active(p)&&Native950TutorialIsland.phase(p)==-1,"unknownversion staysincomplete");
  }
 }
 public static void main(String[]a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS Tutorial Island flow "+checks+" checks");}
}
