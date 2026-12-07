package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.tasks.WorldTasksManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950CraftingProteanAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}static boolean equal(double a,double b){return Math.abs(a-b)<.005;}
 static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getControlerManager().removeControlerWithoutCheck();f.clear();for(int i=0;i<f.player.getEquipment().getItems().getItems().length;i++)f.player.getEquipment().getItems().set(i,null);f.player.getBank().bankTabs=new Item[][]{new Item[0]};Native950FeatureState.put(f.player,199,null);Native950FeatureState.put(f.player,188,null);f.player.getTemporaryAttributtes().remove("native950.portableCrafter");f.player.getTemporaryAttributtes().remove("native950.production.portableAttunement");f.level(Skills.CRAFTING,99);Native950PortableCrafter.rolls=()->99;}
 static void near(Native950ProductionUiAcceptance.Fixture f,WorldObject o){Native950ProductionProteansAcceptance.near(f,o);}
 static void make(Native950ProductionUiAcceptance.Fixture f,int id,int count){check(f.menu().isNativeOpen(),"Hide uses native Make-X");check(f.menu().selectedDisplayId()==Native950CraftingProtean.display(id,f.player.getSkills().getLevelForXp(Skills.CRAFTING)),"Correct native hide tier proxy");f.nativeButton(1371,20,count-1,-1);f.response(1370,30);check(f.player.getActionManager().getAction() instanceof Native950CraftingProtean.Training,"Encrypted Make invokes hide training");}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){Native950CraftingProtean.verify();core(f);portable(f);boosts(f);refusals(f);}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" protean hide checks: Wiki curve, native menu, timing, crafter configuration, savings, stale custody and boost limits");}
 static void core(Native950ProductionUiAcceptance.Fixture f){
  int[] levels={1,24,25,44,45,56,57,79,80,88,89,90,92,93,99,100,110};double[] expected={29.8,85.9,88.4,134.8,137.3,164.1,166.6,220.4,267.2,290.8,293.7,296.6,302,305.4,323,326,355.3};
  for(int i=0;i<levels.length;i++){reset(f);f.level(Skills.CRAFTING,levels[i]);f.give(33740,1);f.run(2);double xp=f.xp(Skills.CRAFTING);f.button(33740,1);make(f,33740,1);f.run(4);check(f.amount(33740)==1,"Hide waits four ticks at level"+levels[i]);f.run(1);check(f.amount(33740)==0&&equal(f.xp(Skills.CRAFTING)-xp,expected[i]),"Wiki exact or documented approximate level"+levels[i]+" award "+(f.xp(Skills.CRAFTING)-xp));check(f.amount(Native950CraftingProtean.display(33740,levels[i]))==0,"Hide proxy is never an output item");}
  for(int level:new int[]{1,25,45,57,80,99}){reset(f);f.level(Skills.CRAFTING,level);f.give(56644,1);f.run(2);double xp=f.xp(Skills.CRAFTING);f.button(56644,1);make(f,56644,1);f.run(5);check(f.amount(56644)==0&&equal(f.xp(Skills.CRAFTING)-xp,Math.floor(Native950CraftingProtean.XP[level-1]*11+.00001)/10),"Unstable is 110 percent truncated to one decimal");}
  reset(f);f.level(Skills.CRAFTING,79);f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,99);f.give(33740,1);f.run(2);double xp=f.xp(Skills.CRAFTING);f.button(33740,1);make(f,33740,1);f.run(5);check(equal(f.xp(Skills.CRAFTING)-xp,220.4),"Temporary boosts do not unlock level80 XP jump");
 }
 static void portable(Native950ProductionUiAcceptance.Fixture f){
  reset(f);WorldObject o=f.station(106594);Native950ProductionPortables.spawn(o);near(f,o);
  String[] labels={"Craft","Cut Gems","Clay Crafting","Tan Leather"};
  for(int row=0;row<4;row++){int before=Native950ProductionPortables.remaining(o);f.object(o,5);f.run(2);check(f.menu().isOpen(),"Actual Configure exposes four choices");f.choose(row);if(row==3)f.choose(0);check(o.getId()==106594+row&&labels[row].equals(o.getDefinitions().options[0]),"Configuration updates real native left-click "+labels[row]);check(Native950ProductionPortables.remaining(o)==before&&World.getObjectWithType(o,10)==o,"Configuration keeps exact object and expiry");}
  f.give(33740,2);f.run(2);double xp=f.xp(Skills.CRAFTING);f.useObject(33740,f.slot(33740),(1473<<16)|5,o);f.run(2);make(f,33740,1);f.run(5);check(f.amount(33740)==1&&equal(f.xp(Skills.CRAFTING)-xp,323*1.1),"Item-on-crafter ignores configured Tan mode and adds ten-percent XP");
  reset(f);near(f,o);f.give(33740,2);f.run(2);Native950PortableCrafter.rolls=()->9;f.object(o,2);f.run(2);make(f,33740,1);xp=f.xp(Skills.CRAFTING);f.run(5);check(f.amount(33740)==2&&equal(f.xp(Skills.CRAFTING)-xp,323*1.1),"Configured secondary Craft discovers hides and ten-percent retention");
  for(boolean brooch:new boolean[]{false,true}){reset(f);near(f,o);f.give(56644,1);f.run(2);if(brooch)f.player.getEquipment().getItems().set(17,new Item(50462));Native950PortableCrafter.rolls=()->19;f.useObject(56644,f.slot(56644),(1473<<16)|5,o);f.run(2);make(f,56644,1);f.run(5);check(f.amount(56644)==(brooch?1:0),"Brooch doubles hide retention to twenty percent");}
  reset(f);near(f,o);f.object(o,5);f.run(2);World.removeObject(o);WorldObject replacement=new WorldObject(o);World.spawnObject(replacement);int prior=o.getId();f.choose(0);check(o.getId()==prior&&World.getObjectWithType(o,10)==replacement,"Stale Configure cannot replace a newer station");World.removeObject(replacement);World.spawnObject(o);
  f.object(o,5);f.run(2);f.player.setLocation(new WorldTile(f.player.getX()+2,f.player.getY(),f.player.getPlane()));f.choose(0);check(o.getId()==prior,"Moved player cannot commit configuration");near(f,o);
  for(int i=0;i<502;i++)WorldTasksManager.processTasks();check(World.getObjectWithType(o,10)!=o&&Native950ProductionPortables.remaining(o)==0,"Configured portable expires on original lifecycle");
 }
 static void boosts(Native950ProductionUiAcceptance.Fixture f){
  reset(f);f.give(33740,125);Native950ProteanBoosts.State s=new Native950ProteanBoosts.State();s.power=1000;s.prolong=2;Native950ProteanBoosts.save(f.player,s);f.button(33740,1);check(f.menu().maximumQuantity()==120,"Prolonger offers120 hides");make(f,33740,120);f.run(3);check(f.amount(33740)==125,"Powerup does not complete hide before fourth tick");f.run(1);check(f.amount(33740)==124,"Powerup first hide takes four ticks");f.run(119*4);check(f.amount(33740)==5&&!f.player.getActionManager().hasSkillWorking(),"Captured prolonged batch120 completes after timer expires");
  reset(f);f.give(56644,1);for(int[] row:new int[][]{{0,32281},{4,25186},{7,25187},{10,25188},{9,25189}})f.player.getEquipment().getItems().set(row[0],new Item(row[1]));f.run(2);double xp=f.xp(Skills.CRAFTING);f.button(56644,1);make(f,56644,1);f.run(5);check(equal(f.xp(Skills.CRAFTING)-xp,355.3*1.06),"Unstable hide receives full artisan outfit six percent");
 }
 static void refusals(Native950ProductionUiAcceptance.Fixture f){
  reset(f);f.give(33740,1);f.give(229,27);f.run(2);f.button(33740,1);make(f,33740,1);f.run(5);check(f.amount(33740)==0&&f.amount(229)==27,"Full backpack trains without invented output or thread requirement");
  reset(f);f.give(33740,1);f.run(2);f.button(33740,1);f.player.getInventory().items.set(f.slot(33740),new Item(33740));double xp=f.xp(Skills.CRAFTING);f.response(1370,30);f.run(6);check(f.amount(33740)==1&&xp==f.xp(Skills.CRAFTING),"Same-ID replacement invalidates pending Make");
  for(boolean mutate:new boolean[]{false,true}){reset(f);f.give(33740,1);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){if(mutate)player.getInventory().items.set(player.getInventory().items.lookupSlot(id),new Item(id));return mutate;}});xp=f.xp(Skills.CRAFTING);f.button(33740,1);make(f,33740,1);f.run(5);check(f.amount(33740)==1&&xp==f.xp(Skills.CRAFTING),"Controller veto or mutation preserves material and XP");}
 }
}
