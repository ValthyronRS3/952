package com.rs.game.player.client;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
public final class Native950DgFishingRemasterAcceptance {
 public static void main(String[] args){
  System.setProperty("dg.only","fishingguard,puzzles");System.setProperty("dg.puzzles","13");System.setProperty("dg.puzzleThemes","all");
  Native950DgPass2Acceptance.main(args);
 }
 static void check(boolean ok,String label){Native950DgPass2Acceptance.check(ok,label);}
 static void tick(Player p,int n){Native950DgPass2Acceptance.safe(p,n);}
 static void party(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b){
  Player pa=a.player,pb=b.player;
  a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));tick(pa,1);
  check(Native950DgParty.form(pa).startsWith("You form")&&Native950DgParty.invite(pa,pb.getDisplayName()).startsWith("You invite")&&Native950DgParty.accept(pb).startsWith("You join"),"Two real party members join for repeated-fishing verification");
  Native950DgPuzzles.forced=Native950DgPuzzles.FISHING_FERRET;
  Native950DgFloor floor=null;Native950DgFloor.RoomState room=null;
  for(long seed=100;seed<140&&room==null;seed++){
   a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));tick(pa,1);
   Native950Dungeoneering.startFloor(pa,1,Native950DungeoneeringRewards.COMPLEXITY_HIGH,Native950DungeoneeringRewards.MEDIUM,Native950DgParty.members(pa),-1,seed);tick(pa,2);
   floor=Native950DgPass2Acceptance.floor(pa);
   if(floor!=null)for(Native950DgFloor.RoomState candidate:floor.rooms.values())if(candidate.puzzle!=null){room=candidate;break;}
   if(room==null){Native950Dungeoneering.travel(pb);Native950Dungeoneering.travel(pa);tick(pa,2);}
  }
  check(floor!=null&&room!=null&&Native950DgPass2Acceptance.floor(pb)==floor,"The actual two-person floor contains a fishing-ferret room");
  floor.reveal(room);Native950DgPuzzleFishingFerret z=(Native950DgPuzzleFishingFerret)room.puzzle;
  WorldObject spot=Native950DgPuzzleSolvers.first(floor,room,10,Native950DgPuzzleFishingFerret.SPOT[floor.theme]);
  WorldObject fire=Native950DgPuzzleSolvers.first(floor,room,10,Native950DgPuzzleFishingFerret.FIRE);
  z.random=new java.util.Random(){@Override public int nextInt(int bound){return bound==8?1:0;}};
  for(Native950BossSeamAcceptance.Client c:new Native950BossSeamAcceptance.Client[]{a,b}){
   c.give(Native950DgPuzzleFishingFerret.FEATHER,40);double before=c.player.getSkills().getXp(Skills.FISHING);
   Native950DgPuzzleSolvers.click(c,floor,spot,1);tick(c.player,8);c.player.getActionManager().forceStop();
   check(c.amount(Native950DgPuzzleFishingFerret.RAW)>=3&&c.player.getSkills().getXp(Skills.FISHING)==before+z.requirement(Skills.FISHING)*5+10,"Each party member receives their own first-catch reward exactly once: "+c.player.getDisplayName());
  }
  for(int mode=0;mode<6;mode++){
   final int policy=mode;final WorldObject original=spot;
   int caught=a.amount(17374),feathers=a.amount(17796),level=pa.getSkills().getLevel(Skills.FISHING);double beforeXp=pa.getSkills().getXp(Skills.FISHING);
   pa.getControlerManager().startControler(new Controller(){public void start(){}
    public boolean canAddInventoryItem(int id,int amount){
     if(id!=17374)return true;if(policy==0)return false;
     if(policy==1)player.setLocation(new WorldTile(player).transform(1,0,0));
     if(policy==2)World.spawnObject(new WorldObject(original.getId(),original.getType(),original.getRotation(),original));
     if(policy==3)player.getSkills().set(Skills.FISHING,0);
     if(policy==4)player.getInterfaceManager().registerNativeOpen(1243,1477,736);
     if(policy==5){int s=player.getInventory().items.lookupSlot(17796);Item old=player.getInventory().getItem(s);player.getInventory().items.set(s,new Item(17796,old.getAmount()));}
     return true;
    }});
   Native950DgPuzzleSolvers.click(a,floor,spot,1);tick(pa,5);
   check(a.amount(17374)==caught&&a.amount(17796)==feathers&&pa.getSkills().getXp(Skills.FISHING)==beforeXp,"Repeated catch rejects callback refusal/replacement mode"+mode);
   pa.getActionManager().forceStop();pa.getControlerManager().removeControlerWithoutCheck();pa.getSkills().set(Skills.FISHING,level);
   pa.getInterfaceManager().unregisterNativeOpen(1243);World.spawnObject(original);
  }
  int empty=0;for(Item i:pa.getInventory().items.getItems())if(i==null)empty++;
  a.give(17375,empty);int feathers=a.amount(17796),caught=a.amount(17374);
  Native950DgPuzzleSolvers.click(a,floor,spot,1);tick(pa,8);
  check(a.amount(17374)==caught&&a.amount(17796)==feathers&&pa.getActionManager().getAction()==null,"A full backpack cannot start repeat fishing or consume a feather");
  pa.getInventory().deleteItem(17375,empty);
  for(int mode=0;mode<3;mode++){
   final int policy=mode;int raw=a.amount(17374),cooked=a.amount(17375);double xp=pa.getSkills().getXp(Skills.COOKING);
   pa.getControlerManager().startControler(new Controller(){public void start(){}
    public boolean canDeleteInventoryItem(int id,int amount){
     if(id!=17374)return true;if(policy==0)return false;
     if(policy==1)player.setLocation(new WorldTile(player).transform(1,0,0));
     if(policy==2){int s=player.getInventory().items.lookupSlot(17374);player.getInventory().items.set(s,new Item(17374));}
     return true;
    }});
   Native950DgPuzzleSolvers.click(a,floor,fire,1);
   check(a.amount(17374)==raw&&a.amount(17375)==cooked&&pa.getSkills().getXp(Skills.COOKING)==xp,"Cooking rejects exact-source/callback mutation mode"+mode);
   pa.getControlerManager().removeControlerWithoutCheck();
  }
  int raw=a.amount(17374),cooked=a.amount(17375);double xp=pa.getSkills().getXp(Skills.COOKING);
  pa.getSkills().set(Skills.COOKING,z.requirement(Skills.COOKING));z.random=new java.util.Random(){@Override public int nextInt(int bound){return bound-1;}};
  Native950DgPuzzleSolvers.click(a,floor,fire,1);
  check(a.amount(17374)==raw-1&&a.amount(17375)==cooked&&pa.getSkills().getXp(Skills.COOKING)==xp,"A burned vile fish disappears atomically without output or XP");
  Native950Dungeoneering.travel(pb);Native950Dungeoneering.travel(pa);tick(pa,3);Native950DgParty.leave(pb);Native950DgParty.leave(pa);
  Native950DgPuzzles.forced=null;check(floor.ended,"Repeated fishing stops when the actual party floor ends");
  for(Player p:new Player[]{pa,pb})for(int skill=0;skill<Skills.SKILL_NAME.length;skill++)Native950KingBlackDragonAcceptance.level(p,skill,99);
 }
}
