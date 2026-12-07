package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Real-cache integration of every authored worker and its native activity. */
public final class Native950LumbridgeBotsAcceptance {
 private static int checks;
 private static void check(boolean value,String description){checks++;if(!value)throw new AssertionError(description);}
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"true");
  System.setProperty(Native950Lumbridge.OVERLAY_PROPERTY,"true");
  System.clearProperty(Native950LumbridgeBots.STARTUP_PROPERTY);
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950World world=Native950World.getInstance();
  world.execute(()->{world.manualTicksForTest(true);return null;}).get(30,TimeUnit.SECONDS);
  world.execute(()->{
   Native950LumbridgeBots population=world.lumbridgeBots();
   check(population.start()==20,"Twenty workers admitted");
   check(population.start()==20&&world.bots().count()==20,"Repeated start is idempotent");
   java.util.Set<Integer> levels=new java.util.HashSet<>();
   for(Native950LumbridgeBots.Worker w:population.workers()){
    levels.add(w.api().player().getSkills().getCombatLevelWithSummoning());
    int worn=0;for(com.rs.game.item.Item item:w.api().player().getEquipment().getItems().getItems())if(item!=null)worn++;
    check(worn>=3,w.role.key+" starts with a validated outfit");
   }
   check(levels.size()>=12,"Population has at least twelve different starting combat levels");
   for(int i=0;i<3000;i++)world.tickForTest();
   System.out.println(population.status());
   for(Native950LumbridgeBots.Worker w:population.workers())System.out.println("WORKER "+w.role.key+" "+w.role.description+" starts="+w.starts+" cycles="+w.cycles+" moved="+w.moved+" xp="+(w.xp()-w.initialXp)+" failures="+w.failures+" pos="+w.api().player().getX()+","+w.api().player().getY()+" step="+w.routeStep+" walks="+w.api().player().getWalkSteps().size()+" pendingDoor="+(w.pendingDoor==null?"none":w.pendingDoor.getId())+" locked="+w.api().player().isLocked()+" next="+w.nextAttempt+" refusal="+(w.recipe==null?"":w.recipe.refusal(w.api().player())));
   check(world.bots().count()==20&&world.bots().failures()==0,"All workers survive native world processing without callback failures");
   for(Native950LumbridgeBots.Worker w:population.workers()){
    check(w.api().player().getAppearence().getNative950WithheldBodies()==0,w.role.key+" has a valid native appearance");
    check(w.starts>0,w.role.key+" starts a real native activity");
    check(w.xp()>w.initialXp,w.role.key+" earns native activity XP");
    check(w.cycles>=1,w.role.key+" repeats the supply/work loop");
    check(w.bankDeposits>0&&w.bankWithdrawals>0,w.role.key+" deposits goods and withdraws supplies at a real bank");
    if(w.role.job==Native950LumbridgeBots.Job.CRAFT||w.role.job==Native950LumbridgeBots.Job.FLETCH){
     check(w.home.withinDistance(w.bank,4),w.role.key+" works beside the bank chest");
     Native950Containers.Snapshot bank=w.api().containers().bankSnapshot();int goods=0;
     for(int slot=0;slot<bank.ids.length;slot++)if(bank.ids[slot]==w.role.product)goods+=bank.amounts[slot];
     check(goods>0,w.role.key+" retains completed goods in the bank");
     int input=w.recipe.consumed()[0].getId(),held=0;
     for(int slot=0;slot<bank.ids.length;slot++)if(bank.ids[slot]==input)held+=bank.amounts[slot];
     for(com.rs.game.item.Item item:w.api().player().getInventory().getItems().getItems())if(item!=null&&item.getId()==input)held+=item.getAmount();
     check(held<w.kit.get(input)*201,w.role.key+" draws down finite supplies instead of replenishing them");
    }else check(w.moved>=3,w.role.key+" commutes through the world");
   }
   long unrelated=world.bots().spawn("visitor",new WorldTile(3222,3222,0),Native950BotScript.idle());
   check(population.stop()==20&&world.bots().count()==1,"Stopping this population preserves unrelated bots");
   check(population.stop()==0,"Stopping twice is safe");world.bots().despawn(unrelated);
   check(population.start()==20,"Population can restart with fresh scripts");population.stop();
   check(world.bots().count()==0&&world.reservedSlots()==0,"All population ownership cleaned up");
   return null;
  }).get(240,TimeUnit.SECONDS);
  System.out.println("PASS Native950LumbridgeBotsAcceptance: "+checks+" checks");
 }
}
