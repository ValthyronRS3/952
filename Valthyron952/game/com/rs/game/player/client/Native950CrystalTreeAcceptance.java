package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

public final class Native950CrystalTreeAcceptance {
 static int checks;static long now=1000;
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}
  System.out.println("PASS Native950CrystalTreeAcceptance: "+checks+" mapped rotations, chopping, regrowth, loot and portal checks");System.exit(0);
 }
 static void run()throws Exception{
  LongSupplier clock=Native950Dnd.clock;java.util.function.IntUnaryOperator geodes=Native950CrystalTrees.random;
  try(Native950QuestTestFixture f=new Native950QuestTestFixture("crystal-tree-audit",new WorldTile(2405,3475,0))){
   Native950Dnd.clock=()->now;Native950CrystalTrees.random=n->n-1;
   Native950Woodcutting.verifyCacheBindings();
   for(int i=0;i<7;i++){
    Native950CrystalTrees.rotate(0,i);int[] c=Native950CrystalTrees.CENTRES[i];WorldObject tree=World.getObjectWithType(new WorldTile(c[0],c[1],0),10);
    check(tree!=null&&tree.getId()==87535,"Mapped active tree "+i);check(Native950CrystalTrees.allShards().size()>0,"Mapped site has usable shard tiles "+i);
    WorldTile arrival=Native950CrystalTrees.arrival();check(World.isFloorFree(0,arrival.getX(),arrival.getY(),1),"Safe mapped portal arrival "+i);
    check(Native950CrystalTrees.index(0)==Native950CrystalTrees.index(7199999),"Location stable through full UTC window "+i);
    for(int j=0;j<7;j++)if(j!=i){int[] d=Native950CrystalTrees.CENTRES[j];World.getRegion(new WorldTile(d[0],d[1],0).getRegionId(),true);check(World.getObjectWithType(new WorldTile(d[0],d[1],0),10).getId()==87533,"Only one active tree "+i+"/"+j);}
   }
   Native950CrystalTrees.rotate(0,0);Native950CrystalTrees.Shard shard=Native950CrystalTrees.allShards().iterator().next();WorldObject t=shard.full;
   f.level(Skills.WOODCUTTING,93);f.give(6739,1);f.approach(t);f.run(2);double xp=f.xp(Skills.WOODCUTTING);f.objectClick(t,1,t.getId());f.run(8);check(f.xp(Skills.WOODCUTTING)==xp,"Level93 cannot chop shards");
   f.player.getSkills().setLevelWithoutRefresh(Skills.WOODCUTTING,94);f.objectClick(t,1,t.getId());for(int i=0;i<500&&f.xp(Skills.WOODCUTTING)==xp;i++)f.run(1);f.input.walking();
   check(Math.abs(f.xp(Skills.WOODCUTTING)-xp-350)<.01,"Boosted94 real encrypted chop gives exactly350XP");check(shard.life==now+720000,"First successful chop starts12-minute shard lifetime");
   now+=719999;Native950CrystalTrees.tick();check(Native950CrystalTrees.currentShard(t),"Shard remains active before lifetime expires");now++;Native950CrystalTrees.tick();check(!Native950CrystalTrees.currentShard(t)&&shard.depleted!=null,"Expired shard becomes cache-pinned depleted model");
   now+=38999;Native950CrystalTrees.tick();check(shard.depleted!=null,"Shard remains depleted for full39 seconds");now++;Native950CrystalTrees.tick();check(Native950CrystalTrees.currentShard(t)&&shard.life==0,"Shard regrows with a fresh lifetime");
   Native950CrystalTrees.chopped(t);now=7200000;Native950CrystalTrees.tick();check(!Native950CrystalTrees.currentShard(t),"New UTC period retires old exact shard instances");
   f.level(Skills.WOODCUTTING,94);check(Native950SkillPortals.refusal(f.player,1)==null,"Skill portal admits base94 Woodcutting");
   Native950FeatureState.put(f.player,224,new byte[]{1,1,0});WorldTile target=Native950CrystalTrees.arrival();check(Native950SkillPortals.teleport(f.player,0,()->true,true),"Active tree portal starts");f.run(8);check(target.matches(f.player),"Portal arrives beside current mapped tree");
   check(Native950Woodcutting.itemEntry(29558)!=null,"Crystal geode exposes actual Shatter and Shatter-all menu");
   f.give(29558,1);int slot=-1;for(int i=0;i<28;i++)if(f.player.getInventory().getItem(i)!=null&&f.player.getInventory().getItem(i).getId()==29558){slot=i;break;}
   java.util.function.IntUnaryOperator rng=Native950CrystalGeodes.random;Native950CrystalGeodes.random=n->0;try{f.itemOption(slot,1);f.run(2);check(f.amount(29558)==0&&f.amount(32206)==1,"Encrypted Shatter returns current crystal weapon seed, not legacy seed");}finally{Native950CrystalGeodes.random=rng;}
   for(int rare=0;rare<1000;rare++)check(Native950CrystalGeodes.reward(f.player,rare,0)==(rare<2?32206:rare<7?28547:1623),"Exact rare outcome boundary "+rare);
   int[] gems=new int[5];for(int n=0;n<20;n++){int id=Native950CrystalGeodes.reward(f.player,999,n);gems[id==1623?0:id==1621?1:id==1619?2:id==1617?3:4]++;}check(Arrays.equals(gems,new int[]{3,3,6,6,2}),"Gem relative weights3:3:6:6:2");
   f.give(28547,1);f.player.getBank().bankTabs=new Item[][]{new Item[]{new Item(28548)}};check(Native950CrystalGeodes.fragment(f.player)==28549,"Fragments awarded in order across inventory and bank");
   f.drain();check(f.transport.terminalFailure()==null,"Healthy encrypted crystal tree transport");
  }finally{Native950Dnd.clock=clock;Native950CrystalTrees.random=geodes;}
 }
}
