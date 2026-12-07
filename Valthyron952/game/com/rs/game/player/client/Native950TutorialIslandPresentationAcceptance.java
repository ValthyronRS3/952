package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.actions.Action;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Actual encrypted lesson clicks against the authored tree and fishing actors. */
public final class Native950TutorialIslandPresentationAcceptance {
 static int checks;
 static void check(boolean value,String text){checks++;if(!value)throw new AssertionError(text);System.out.println("OK "+checks+" "+text);}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950QuestTestFixture f=new Native950QuestTestFixture("tipresent",new WorldTile(3807,4248,0))){
   for(int rx=58;rx<=60;rx++)for(int ry=66;ry<=67;ry++){World.getRegion((rx<<8)|ry,true);Native950TutorialIsland.populateRegion((rx<<8)|ry);}
   if(args.length<2||!"fish".equals(args[1]))tree(f);if(args.length<2||!"tree".equals(args[1]))fish(f);
   check(f.inputs>=2&&f.decoded>10,"Actual encrypted lesson traffic");
  }return null;}).get(120,TimeUnit.SECONDS);
  check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler healthy");System.out.println("PASS Tutorial Island presentation "+checks+" checks.");
 }
 static WorldObject at(int x,int y,int plane){return World.getObjectWithType(new WorldTile(x,y,plane),10);}
 static void phase(Native950QuestTestFixture f,int phase){f.input.walking();f.clearInventory();Native950FeatureState.put(f.player,Native950TutorialIsland.TAG,new byte[]{1,(byte)phase,0,0,0});}
 static void chop(Native950QuestTestFixture f,WorldObject t){phase(f,Native950TutorialIsland.LOG);f.approach(t);f.objectClick(t,1,t.getId());for(int i=0;i<9&&f.amount(42297)==0;i++)f.run(1);check(f.amount(42297)==1,"Chop actually awards one tutorial log");}
 static void tree(Native950QuestTestFixture f)throws Exception{
  java.lang.reflect.Field field=Native950TutorialIslandLessons.class.getDeclaredField("CANOPIES");field.setAccessible(true);int[][] rows=(int[][])field.get(null);int mapped=0;
  for(int[] row:rows){WorldObject trunk=at(row[1],row[2],0),crown=at(row[1]-1,row[2]-1,1);if(trunk!=null&&trunk.getId()==row[0]&&trunk.getRotation()==row[3]&&crown!=null&&crown.getId()==row[4]&&crown.getRotation()==row[3]&&Native950TutorialIslandLessons.upperCanopy(crown,0))mapped++;}
  check(mapped==84,"All84 exact paired-cache trunk/canopy placements verified");
  List<Native950Packets.Packet> unrelated=new ArrayList<>();Native950ObjectsView foreign=new Native950ObjectsView(Thread.currentThread(),unrelated::add);
  foreign.publish(3776,4224,0,104,Arrays.asList(new Native950ObjectsView.Change(null,new WorldObject(84047,10,3,3815,4247,1)),new Native950ObjectsView.Change(null,new WorldObject(1,10,3,3809,4247,1))));
  check(unrelated.isEmpty(),"Unrelated upper-plane objects and same-ID wrong placements stay filtered");
  WorldObject t=at(3810,4248,0),c=at(3809,4247,1),near=at(3811,4248,1);check(t!=null&&t.getId()==110927&&t.getRotation()==3,"Authored tree110927 exact placement");check(c!=null&&c.getId()==84047&&c.getRotation()==3,"Authored matching upper canopy84047");
  System.out.println("Crown definition="+c.getDefinitions().name+" models="+Arrays.deepToString(c.getDefinitions().models));
  List<Native950Packets.Packet> packets=new ArrayList<>();Native950ObjectsView view=new Native950ObjectsView(Thread.currentThread(),packets::add);view.refresh(f.player);packets.clear();
  chop(f,t);check(at(3810,4248,0).getId()==110935,"Chopped trunk becomes matching stump");check(at(3809,4247,1)==null,"Chopping hides upper canopy");check(at(3811,4248,1)==near,"Adjacent canopy is untouched");view.refresh(f.player);
  check(packets.stream().anyMatch(p->p.type().name().contains("LOC_DEL"))&&packets.stream().anyMatch(p->p.type().opcode()==96&&(p.payload()[2]&255)==129),"Ground viewer receives LOC_DEL in upper plane1 zone");
  List<Native950Packets.Packet> latePackets=new ArrayList<>();new Native950ObjectsView(Thread.currentThread(),latePackets::add).refresh(f.player);check(latePackets.stream().anyMatch(p->p.type().name().contains("LOC_DEL")),"Late viewer also receives removed canopy");
  packets.clear();f.run(16);view.refresh(f.player);check(at(3810,4248,0)==t&&at(3809,4247,1)==c,"Trunk and original canopy regrow together");
  check(packets.stream().filter(p->p.type().name().contains("LOC_ADD")).count()>=2,"Regrowth republishes both native map objects");
  phase(f,Native950TutorialIsland.LOG);f.approach(t);f.objectClick(t,1,t.getId());f.run(1);f.input.walking();f.run(6);check(f.amount(42297)==0&&at(3810,4248,0)==t&&at(3809,4247,1)==c,"Cancelled chop leaves trunk and canopy intact");
  chop(f,t);World.spawnObject(c);WorldObject replacement=new WorldObject(c.getId(),c.getType(),c.getRotation(),c);World.spawnObject(replacement);f.run(16);check(at(3810,4248,0)==t&&at(3809,4247,1)==replacement,"Regrowth never overwrites another canopy replacement");World.removeObject(replacement);
  chop(f,t);f.run(16);check(at(3810,4248,0)==t&&at(3809,4247,1)==c,"Repeated chop and regrow restores original pair");
 }
 static NPC npc(int id){for(NPC n:World.getNPCs())if(n!=null&&!n.hasFinished()&&n.getId()==id&&Native950TutorialIsland.onIsland(n))return n;throw new AssertionError("Missing island actor "+id);}
 static Action cast(Native950QuestTestFixture f,NPC n){phase(f,Native950TutorialIsland.FISH);f.approachNpc(n);f.npcClick(n,1);f.run(1);Action a=f.player.getActionManager().getAction();check(a!=null&&f.player.getLastFaceEntity()==n.getClientIndex(),"Fishing faces the spot during the active lesson");return a;}
 static void fish(Native950QuestTestFixture f){NPC n=npc(25285);cast(f,n);f.run(7);check(f.amount(42298)==1,"Fishing produces one raw tutorial shrimp");check(f.player.getLastFaceEntity()==-1,"Completed fishing releases its facing target");
  cast(f,n);f.input.walking();check(f.player.getLastFaceEntity()==-1&&f.player.getNextFaceEntity()==-1,"Cancelling fishing publishes face-release before movement");f.player.addWalkSteps(f.player.getX()+1,f.player.getY(),1);f.run(7);check(f.player.getLastFaceEntity()==-1,"Walking after fishing does not relatch target");check(f.amount(42298)==0,"Cancelled fishing produces no shrimp");
  Action old=cast(f,n);NPC brynna=npc(25274);f.player.setNextFaceEntity(brynna);old.stop(f.player);check(f.player.getLastFaceEntity()==brynna.getClientIndex(),"Stale fishing stop preserves a later actor's facing");f.input.walking();f.player.setNextFaceEntity(null);
 }
}
