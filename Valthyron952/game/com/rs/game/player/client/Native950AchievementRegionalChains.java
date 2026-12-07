package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/** Region-scoped crafting checklists, plus the ordered Wilderness potion stages in the cache. */
final class Native950AchievementRegionalChains {
 static boolean seers(WorldTile p){return p!=null&&p.getPlane()<=1&&Native950AchievementCrafting.area(p,2690,3420,2748,3500,p.getPlane());}
 static boolean elven(WorldTile p){return p!=null&&p.getPlane()<=1&&Native950AchievementCrafting.area(p,2176,3072,2431,3455,p.getPlane());}
 static boolean wild(WorldTile p){return Native950AchievementCrafting.area(p,2944,3520,3391,4031,0);}
 static void picked(Player p,WorldTile plant,int product){
  if(product==1779){if(seers(plant))mark(p,932,0);if(elven(plant))mark(p,611,0);}
 }
 static void chopped(Player p,WorldTile tree,int log){if(log==1515&&elven(tree))mark(p,611,2);}
 static void harvested(Player p,WorldTile patch,int product){
  if(product==37975&&wild(patch))for(int task:new int[]{1009,1019,1028})ordered(p,task,0);
  if(Native950AchievementCrafting.area(patch,3400,3150,3839,3695,0)){if(product==21626||product==21624)mark(p,889,0);if(product==21622)mark(p,889,1);}
  if(product==1942&&pieCounty(patch))mark(p,930,2);
 }
 static boolean input(Item[] items,int id){if(items!=null)for(Item i:items)if(i!=null&&i.getId()==id&&i.getAmount()>0)return true;return false;}
 static boolean nardah(WorldTile p){return Native950AchievementCrafting.area(p,3380,2900,3455,2965,0);}
 static boolean lumbridge(WorldTile p){return p!=null&&p.getPlane()<=1&&Native950AchievementCrafting.area(p,3180,3200,3263,3327,p.getPlane());}
 static boolean kitchen(WorldTile p){return Native950AchievementCrafting.area(p,3210,3212,3215,3218,0);}
 static boolean cookingGuild(WorldTile p){return p!=null&&p.getPlane()<=2&&Native950AchievementCrafting.area(p,3140,3440,3149,3456,p.getPlane());}
 static boolean varrock(WorldTile p){return Native950AchievementCrafting.area(p,3136,3392,3327,3583,0);}
 static boolean lastCall(WorldTile p){return p!=null&&(p.getPlane()==1||p.getPlane()==3)&&Native950AchievementCrafting.area(p,1121,1765,1133,1779,p.getPlane());}
 static boolean rangingGuild(WorldTile p){return Native950AchievementCrafting.area(p,2655,3410,2690,3440,0);}
 static boolean prif(WorldTile p){return Native950AchievementCrafting.area(p,2112,3264,2303,3519,1);}
 static boolean pieCounty(WorldTile p){return seers(p)||Native950AchievementCrafting.area(p,2784,3392,2865,3480,0);}
 static void fished(Player p,int fish){
  if(fish==331&&Native950AchievementCrafting.area(p,2688,3501,2751,3551,0))mark(p,930,0);
  if(fish==359&&Native950AchievementFishing.catherby(p))mark(p,930,1);
 }
 static boolean crossbowTown(WorldTile p){return Native950AchievementCrafting.area(p,2544,3072,2647,3135,0)||Native950AchievementCrafting.area(p,2700,3264,2751,3319,0);}
 static void mined(Player p,int item){if(item==32847&&prif(p))mark(p,651,0);}
 static boolean has(Player p,int task,int step){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).containsKey(task<<16|step);}
 static boolean stages(Player p,int task,int count){
  java.util.Map<Integer,Integer> saved=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
  for(int n=0;n<count;n++)if(!saved.containsKey(task<<16|n))return false;return true;
 }
 static void sheared(Player p,WorldTile sheep){if(lumbridge(sheep))mark(p,838,2);}
 static void smithed(Player p,WorldTile anvil,int product){if(product==9380&&seers(anvil))mark(p,931,0);if(product==63351&&varrock(anvil))mark(p,995,0);if(product==63365&&crossbowTown(anvil))mark(p,507,4);}
 static void cooked(Player p,com.rs.game.WorldObject station,int raw,int product){
  if(cookingGuild(station)&&raw==7216&&product==7218&&has(p,993,1)&&has(p,993,2)&&has(p,993,3))mark(p,993,0);
  if(nardah(station)){if(raw==1863&&product==1865)mark(p,534,1);if(raw==1859&&product==1861)mark(p,534,2);}
  if(kitchen(station)&&station.getId()==114&&raw==1889&&product==1891)mark(p,839,1);
  if(product==9436&&crossbowTown(station))mark(p,507,1);
  if(raw==7196&&product==7198&&pieCounty(station)&&stages(p,930,6))mark(p,930,6);
 }
 static void drank(Player p,com.rs.game.player.content.Pots.Pot potion){
  if(potion==com.rs.game.player.content.Pots.Pot.EXTREME_RANGE_POTION&&rangingGuild(p)&&stages(p,933,2))mark(p,933,2);
 }
 static void sawmill(Player p,com.rs.game.WorldObject station,Native950Production.Recipe recipe){
  if(Native950Sawmill.stationId(station)!=Native950Sawmill.FORT_SAWMILL)return;
  for(Item product:recipe.produced()){if(product.getId()==960)mark(p,938,0);if(product.getId()==54862)mark(p,969,0);}
 }
 static void made(Player p,int skill,Item[] inputs,Item product){
  int id=product.getId();
  if(skill==Skills.FLETCHING&&id==29736&&input(inputs,29556)&&has(p,648,0))mark(p,648,1);
  if(skill==Skills.COOKING&&pieCounty(p)){if(id==1953)mark(p,930,3);if(id==2315&&input(inputs,1953))mark(p,930,4);if(id==7196)mark(p,930,5);}
  if(skill==Skills.HERBLORE&&Native950AchievementCrafting.area(p,3400,3150,3839,3695,0)){if(id==21628&&input(inputs,21624)&&input(inputs,227))mark(p,889,2);if(id==21632&&input(inputs,21628)&&input(inputs,21622))mark(p,889,3);}
  if(crossbowTown(p)){
   if(skill==Skills.CRAFTING&&id==9438&&input(inputs,9436))mark(p,507,2);
   if(skill==Skills.FLETCHING){if(id==25483&&input(inputs,1513))mark(p,507,3);if(id==63377&&input(inputs,25483)&&input(inputs,63365))mark(p,507,5);if(id==63313&&input(inputs,63377)&&input(inputs,9438))mark(p,507,6);}
  }
  if(prif(p)){
   if(skill==Skills.CRAFTING&&id==32845&&input(inputs,32847))mark(p,651,1);
   if(skill==Skills.CRAFTING&&id==32843&&input(inputs,32845))mark(p,651,2);
   if(skill==Skills.HERBLORE&&id==32970&&input(inputs,32843))mark(p,651,3);
  }
  if(skill==Skills.FLETCHING&&id==63299&&product.getAmount()>=10&&input(inputs,63351)&&input(inputs,314)&&varrock(p))mark(p,995,1);
  if(skill==Skills.HERBLORE&&id==15333&&lastCall(p))mark(p,3460,0);
  if(skill==Skills.HERBLORE&&id==10145&&input(inputs,1939)&&has(p,610,0)&&Native950AchievementCrafting.area(p,2200,3008,2399,3071,0))mark(p,610,1);
  if(skill==Skills.COOKING){
   if(cookingGuild(p)){if(id==1953)mark(p,993,1);if(id==2315&&input(inputs,1953))mark(p,993,2);if(id==7216)mark(p,993,3);}
   if(nardah(p)){if(id==1863)mark(p,534,0);if(id==1871)mark(p,534,3);if(id==1875)mark(p,534,4);if(id==1881)mark(p,534,5);if(id==1885)mark(p,534,6);}
   if(kitchen(p)){if(id==1889)mark(p,839,0);if(id==1897&&input(inputs,1973))mark(p,839,2);}
  }
  if(seers(p)){
   if(skill==Skills.FLETCHING){if(id==9192&&input(inputs,1601))mark(p,931,1);if(id==9143&&input(inputs,9380)&&input(inputs,314))mark(p,931,2);if(id==9340&&input(inputs,9143)&&input(inputs,9192))mark(p,931,3);}
   if(skill==Skills.MAGIC&&id==9243&&input(inputs,9340)&&stages(p,931,4))mark(p,931,4);
  }
  if(rangingGuild(p)&&skill==Skills.HERBLORE){if(id==169)mark(p,933,0);if(id==15325&&input(inputs,169)&&input(inputs,12539))mark(p,933,1);}
  if(lumbridge(p)){
   if(skill==Skills.SMITHING&&id==2357)mark(p,838,0);
   if(skill==Skills.CRAFTING){if(id==1603&&input(inputs,1619))mark(p,838,1);if(id==1759&&input(inputs,1737))mark(p,838,3);if(id==1679)mark(p,838,4);if(id==1698&&input(inputs,1679)&&input(inputs,1759))mark(p,838,5);}
   if(skill==Skills.MAGIC&&id==1725&&input(inputs,1698))mark(p,838,6);
  }
  if(skill==Skills.CRAFTING&&id==1777&&input(inputs,1779)){if(seers(p))mark(p,932,1);if(elven(p))mark(p,611,1);}
  if(skill==Skills.FLETCHING){
   if(seers(p)){if(id==70&&input(inputs,1513))mark(p,932,2);if(id==859&&input(inputs,70)&&input(inputs,1777))mark(p,932,3);}
   if(elven(p)){if(id==66&&input(inputs,1515))mark(p,611,3);if(id==855&&input(inputs,66)&&input(inputs,1777))mark(p,611,4);}
  }
  if(!wild(p)||skill!=Skills.HERBLORE)return;
  if(id==37973&&input(inputs,37953)&&input(inputs,227))for(int task:new int[]{1009,1019,1028})ordered(p,task,1);
  if(id==37914&&input(inputs,1615))ordered(p,1009,2);
  if(id==37963&&input(inputs,37973)&&input(inputs,37914))ordered(p,1009,3);
  if(id==37957&&input(inputs,37973)&&input(inputs,10148))ordered(p,1019,2);
  if(id==37969&&input(inputs,37973)&&input(inputs,34159))ordered(p,1028,2);
 }
 static void ordered(Player p,int task,int step){
  if(step>0&&!Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG)).containsKey(task<<16|step-1))return;
  Native950AchievementEvents.atLeast(p,task,step,step+1);
 }
 static void mark(Player p,int task,int step){Native950AchievementEvents.mark(p,task,step);}
 private Native950AchievementRegionalChains(){}
}

