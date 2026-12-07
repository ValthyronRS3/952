package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
/** Real timed trees, powered gizmos, shared lifetime and encrypted original Woodcutting action. */
public final class Native950WoodcuttingTimedAcceptance {
 static int checks; static long now=100000;
 static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 static final class Roll extends Random {final double value;int calls;Roll(double value){this.value=value;}public double nextDouble(){calls++;return value;}public int nextInt(int n){return n-1;}}
 static void power(Native950QuestTestFixture f,int rank,double xp){
  f.level(Skills.WOODCUTTING,110);f.level(Skills.INVENTION,120);Native950InventionDiscovery.discoverAll(f.player);
  Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
  Item axe=Native950InventionPerksAcceptance.augmented(6739,xp,Native950InventionPerksAcceptance.perk(Native950InventionPerks.REFINED,rank));
  f.player.getEquipment().getItems().set(3,axe);
  check(Native950InventionToolPerks.tool(f.player,Skills.WOODCUTTING)==axe,"Exact powered augmented axe");
 }
 static void reset(WorldObject t){Native950Woodcutting.expireTimedLife(t);Native950Woodcutting.timedLifeExpired(t);}
 static void chop(Native950QuestTestFixture f,WorldObject t){f.input.walking();f.approach(t);f.run(4);double before=f.xp(Skills.WOODCUTTING);int count=f.amount(58250);f.objectClick(t,1,t.getId());for(int i=0;i<500&&f.xp(Skills.WOODCUTTING)==before;i++)f.run(1);f.input.walking();check(f.xp(Skills.WOODCUTTING)>before&&f.amount(58250)==count+1,"Encrypted chop yields one ordinary log and XP");}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{LongSupplier old=Native950Woodcutting.timedClock;Random rng=Native950InventionToolPerks.random;java.util.function.IntUnaryOperator s15=Native950WoodcuttingSkills15.random;Native950WoodcuttingSkills15.random=b->b-1;/* SKILLS15 woodcutting: no Perfect Cut / leaves / clue rolls in these exact-XP checks */
   try(Native950QuestTestFixture f=new Native950QuestTestFixture("timed-one",new WorldTile(2324,3582,0));Native950QuestTestFixture other=new Native950QuestTestFixture("timed-two",new WorldTile(2324,3582,0),2)){
    Native950Woodcutting.timedClock=()->now;WorldObject t=Native950WoodcuttingMasterworkAcceptance.tree();f.approach(t);other.approach(t);power(f,4,0);power(other,4,0);reset(t);
    Roll roll=new Roll(0);Native950InventionToolPerks.random=roll;
    check(Native950Woodcutting.timedLifeSeconds(t)==300,"Unstarted life300 seconds");f.objectClick(t,5,t.getId());f.run(2);check(roll.calls==0&&Native950Woodcutting.timedLifeSeconds(t)==300,"Identify never starts/rolls life");
    chop(f,t);check(Native950Woodcutting.timedLifeSeconds(t)==300,"First successful log starts five minutes");int calls=roll.calls;now+=299000;
    check(!Native950Woodcutting.timedLifeExpired(other.player,t)&&roll.calls==calls&&Native950Woodcutting.timedLifeSeconds(t)==1,"Second player cannot roll until tree expires");
    now+=1000;for(int n=0;n<5;n++){Native950QuestTestFixture actor=(n&1)==0?f:other;chop(actor,t);check(Native950Woodcutting.current(t)&&Native950Woodcutting.timedLifeSeconds(t)==30,"Exactly30 seconds from extension "+n);calls=roll.calls;check(!Native950Woodcutting.timedLifeExpired((n&1)==0?other.player:f.player,t)&&roll.calls==calls,"Shared life prevents duplicate extension in same interval "+n);now+=30000;}
    other.frames.clear();chop(other,t);check(!Native950Woodcutting.current(t),"Sixth expiry actually produces native stump despite guaranteed Refined");check(!other.frames.stream().anyMatch(x->new String(x.body,java.nio.charset.StandardCharsets.ISO_8859_1).contains("Your refined perk prevented")),"Forced fall sends no false Refined activation message");World.spawnObject(t);check(Native950Woodcutting.timedLifeSeconds(t)==300,"Regrown tree clears extension history");
    // Every rank retains the existing precise rate, including the level20 10% multiplier.
    for(int rank=1;rank<=4;rank++)for(int high=0;high<2;high++){
     power(f,rank,high==0?0:1000000);double chance=rank*.05*(high==0?1:1.1);check(Math.abs(Native950InventionPerks.toolChance(f.player,f.player.getEquipment().getItem(3),Native950InventionPerks.REFINED,.05)-chance)<.000001,"Rank/item-level chance "+rank+"/"+high);
     reset(t);Native950Woodcutting.expireTimedLife(t);Native950InventionToolPerks.random=new Roll(chance-.000001);check(!Native950Woodcutting.timedLifeExpired(f.player,t)&&Native950Woodcutting.timedLifeSeconds(t)==30,"Roll below threshold extends "+rank+"/"+high);
     reset(t);Native950Woodcutting.expireTimedLife(t);Native950InventionToolPerks.random=new Roll(chance);check(Native950Woodcutting.timedLifeExpired(f.player,t),"Exact threshold fails "+rank+"/"+high);
    }
    power(f,4,0);Native950InventionToolPerks.random=new Roll(0);reset(t);Native950Woodcutting.expireTimedLife(t);Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,0).encode());check(Native950Woodcutting.timedLifeExpired(f.player,t),"Unpowered augmented tool never extends");
    power(f,4,0);Item held=f.player.getEquipment().getItem(3);f.player.getEquipment().getItems().set(3,null);f.player.getInventory().items.set(27,held);reset(t);Native950Woodcutting.expireTimedLife(t);check(Native950Woodcutting.timedLifeExpired(f.player,t),"Backpack-only perk never extends");f.player.getInventory().items.set(27,null);
    // Exact scene identity: stale equal-id sources neither inherit nor reset the replacement's life.
    reset(t);Native950Woodcutting.expireTimedLife(t);WorldObject replacement=new WorldObject(t.getId(),t.getType(),t.getRotation(),t);World.spawnObject(replacement);check(Native950Woodcutting.timedLifeSeconds(replacement)==300,"Equivalent replacement starts independently");check(!Native950Woodcutting.timedLifeExpired(f.player,t)&&Native950Woodcutting.timedLifeSeconds(t)==0,"Stale source cannot expire/extend new tree");Native950Woodcutting.timedLifeExpired(replacement);now+=12000;check(Native950Woodcutting.timedLifeSeconds(replacement)==288,"Replacement keeps its own start");Native950Woodcutting.expireTimedLife(t);check(Native950Woodcutting.timedLifeSeconds(replacement)==288,"Stale test/source hook cannot reset replacement");reset(replacement);World.spawnObject(t);reset(t);
    WorldObject normal=new WorldObject(1276,10,0,t.getX()+10,t.getY(),t.getPlane());World.spawnObject(normal);power(f,4,0);Native950Woodcutting.expireTimedLife(normal);check(!Native950Woodcutting.timedLifeExpired(f.player,normal),"Ordinary tree excluded from timed path");World.removeObject(normal);
   }finally{Native950Woodcutting.timedClock=old;Native950InventionToolPerks.random=rng;Native950WoodcuttingSkills15.random=s15;}return null;
  }).get(240,TimeUnit.SECONDS);
  System.out.println("PASS: "+checks+" eternal timed-tree checks: encrypted shared chops, Refined30s/cap5, exact rates, powered ownership and replacement lifecycle");
 }
}



