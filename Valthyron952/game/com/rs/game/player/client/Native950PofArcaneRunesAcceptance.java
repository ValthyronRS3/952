package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.controllers.Controller;import java.util.*;
/** Earned farm pen perk projected through actual Daemonheim altar Make-X receipts. */
public final class Native950PofArcaneRunesAcceptance {
 static int checks;static void check(boolean b,String why){if(!b)throw new AssertionError(why);System.out.println("arcane "+(++checks)+" "+why);}
 public static void main(String[]a){Native950DgRunecraftingAcceptance.main(a);}
 static Native950PofState farm(Native950BossSeamAcceptance.Client c,int count){
  Player p=c.player;p.getActionManager().forceStop();p.getControlerManager().removeControlerWithoutCheck();c.clearInventory();p.setLocation(new WorldTile(5200,2374,0));
  Native950PofState s=new Native950PofState();s.tutorial=Native950PofTutorial.DONE;s.builtMask=(1<<9)|(1<<10);Native950PofState.save(p,s);
  Native950KingBlackDragonAcceptance.level(p,Skills.FARMING,120);
  int breed=Native950PofData.breeds(Native950PofData.ARCANE,0).get(0).index;
  for(int n=0;n<count;n++){
   Native950PofState.Animal animal=Native950PofRetailAcceptance.animal(breed,false,Native950PofData.ADULT);
   check(Native950Pof.giveAnimal(p,Native950PofItems.item(animal)),"Backpack receives checked adult animal");int slot=p.getInventory().items.lookupSlot(Native950PofItems.item(animal).getId());
   check(Native950Pof.addToPen(p,s,9+n,slot),"Actual animal item moves into owned large pen");
   c.give(Native950PofData.FARM_TOTEM,1);Native950Pof.totem(p,s,9+n,1);check(c.amount(Native950PofData.FARM_TOTEM)==0&&s.pens[9+n].totem,"Actual totem item is consumed by installation");
  }
  check(Native950PofPerks.arcaneElements(p)==0,"Adult animals do not give elder perk");
  long now=Native950Pof.now();s.updated=now;Native950PofFarm.advance(s,now+Native950PofData.SPECIES[Native950PofData.ARCANE].stageMillis(Native950PofData.ADULT),new Random(19));
  Native950PofState.save(p,s);check(Native950PofPerks.arcaneElements(p)==count,"Natural adult-to-elder growth grants tier "+count);
  Native950PofState.forget(p);check(Native950PofPerks.arcaneElements(p)==count,"Saved pen data restores tier "+count);return Native950PofState.of(p);
 }
 static void select(Native950BossSeamAcceptance.Client c,WorldObject altar,int id){Native950DgRunecraftingAcceptance.open(c,altar,1);Native950DgRunecraftingAcceptance.select(c,id);Native950DgRunecraftingAcceptance.make(c);}
 static void run(Native950BossSeamAcceptance.Client c)throws Exception{
  Player p=c.player;
  for(int tier=0;tier<=2;tier++){
   farm(c,tier);
   Native950Save saved=Native950Skilling.containers(p).saveSnapshot("dg-p2-a",5200,2374,0).withSkillProgress(Native950SkillProgress.capture(p));java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);
   Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),"dg-p2-a");
   check(saved.changedSections(restored).isEmpty()&&Native950PofPerks.tier(Native950PofState.decode(restored.skillProgress().features().get(70)),Native950PofPerks.Perk.ARCANE_ELEMENTS)==tier,"Whole character codec preserves earned farm tier "+tier);
   Native950DgFloor f=Native950DgTasksAcceptance.start(c,1,1,0,Collections.singletonList(p));WorldObject altar=Native950DgRunecraftingAcceptance.altar(f);
   for(int id:new int[]{17780,17781,17782,17783,17784,61418,27707}){
    Native950DgRunecrafting.Product r=Native950DgRunecrafting.product(id);Native950DgRunecraftingAcceptance.reset(c,altar);c.give(r.materials[0],r.rune()?7:1);Native950DgRunecraftingAcceptance.ticks(p,1);
    double xp=p.getSkills().getXp(Skills.RUNECRAFTING);select(c,altar,id);Native950DgRunecraftingAcceptance.ticks(p,r.firstTicks+(r.rune()?r.ticks:0));
    int multiplier=r.rune()?1+110/r.step+(r.elemental()?tier:0):1;
    check(c.amount(id)==(r.rune()?7:1)*multiplier,"Tier "+tier+" exact eligible/excluded output "+id);
    check(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-r.xp*(r.rune()?7:1))<.00001,"No bonus XP for extra runes "+id);
   }
   Native950DgTasksAcceptance.leave(c);
  }
  for(int mode=0;mode<5;mode++){
   final Native950PofState s=farm(c,mode==1?1:2);Native950DgFloor f=Native950DgTasksAcceptance.start(c,1,1,0,Collections.singletonList(p));WorldObject altar=Native950DgRunecraftingAcceptance.altar(f);
   Native950DgRunecraftingAcceptance.reset(c,altar);c.give(17776,5);Native950DgRunecraftingAcceptance.ticks(p,1);final int policy=mode;
   p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(id==17780){
    if(policy==0)s.pens[10].totem=false;
    if(policy==1){s.pens[10].totem=true;s.pens[10].animals.add(s.pens[9].animals.get(0).copy());}
    if(policy==2)s.pens[9].animals.clear();
    if(policy==3)player.getActionManager().getAction().processWithDelay(player);
    Native950PofState.save(player,s);if(policy==4)Native950FeatureState.put(player,70,new byte[]{99,1,9});
   }return true;}});
   double xp=p.getSkills().getXp(Skills.RUNECRAFTING);select(c,altar,17780);
   // Inspect fault-injected opaque custody before the session's independent strict save check.
   if(mode==4){Native950DgRunecraftingAcceptance.ticks(p,1);p.getActionManager().getAction().processWithDelay(p);}else Native950DgRunecraftingAcceptance.ticks(p,2);
   check(c.amount(17780)==(mode==3?65:0)&&c.amount(17776)==(mode==3?0:5),"Perk callback loss/gain/reentry custody "+mode);
   check(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING)-xp-(mode==3?.5:0))<.00001,"Callback XP remains atomic "+mode);
   if(mode==4){check(Arrays.equals(new byte[]{99,1,9},Native950FeatureState.stored(p).get(70)),"Unknown farm bytes are preserved after refused action");Native950PofState.save(p,s);}
   p.getControlerManager().removeControlerWithoutCheck();Native950DgTasksAcceptance.leave(c);
  }
  Native950PofState.save(p,new Native950PofState());System.out.println("PASS Native950PofArcaneRunesAcceptance: "+checks+" checks");
 }
}
