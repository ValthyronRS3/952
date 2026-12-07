package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.TreeMap;

/** Regional production receipts. Station tasks require the actual station used by the action. */
final class Native950AchievementCrafting {
 static boolean area(WorldTile t,int x1,int y1,int x2,int y2,int plane){return t!=null&&t.getPlane()==plane&&t.getX()>=x1&&t.getX()<=x2&&t.getY()>=y1&&t.getY()<=y2;}
 static boolean at(WorldObject o,int id,int x,int y,int plane){return o!=null&&o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==plane;}
 static void station(Player p,WorldObject o,Native950Production.Recipe recipe,Native950AchievementLumbridgeProduction.Receipt receipt){
  station(p,o,recipe);if(receipt!=null)receipt.completed();
 }
 static void station(Player p,WorldObject o,Native950Production.Recipe recipe){
  for(Item output:recipe.produced()){
   int id=output.getId();
   if(recipe.skill==Skills.CRAFTING){
    if(id==5376&&at(o,85047,3031,3294,0))mark(p,667,0);
    if(id==20053&&at(o,3198,3093,3284,0))mark(p,806,0);
    if(id==1714&&at(o,113261,3226,3256,0))mark(p,835,0);
    if(id==20762&&at(o,94179,2281,3348,1))mark(p,646,0);
    if(id==1791&&o.getId()==2642&&area(o,3085,3408,3088,3411,0))mark(p,944,0);
    if(id==1923&&at(o,11601,3084,3407,0))mark(p,944,1);
   }
   if(recipe.skill==Skills.SMITHING&&id==2&&at(o,113261,3688,3479,0))mark(p,870,0);
   if(recipe.skill==Skills.COOKING&&id==18789&&at(o,10093,2674,3667,0))mark(p,712,0);
   if(recipe.skill==Skills.SUMMONING&&id==12063&&at(o,28725,3295,9311,0))mark(p,528,0);
  }
 }
 static void smithed(Player p,WorldObject o,int id){
  Native950AchievementRegionalChains.smithed(p,o,id);
  if(at(o,113258,3112,9689,0)){if(id==45449)mark(p,825,0);if(id==45489)mark(p,837,0);}
  if(id==45513&&at(o,113258,3228,3436,0))mark(p,978,0);
 }
 static void produced(Player p,int skill,Item output){
  int id=output.getId();
  if(skill==Skills.FLETCHING&&(id==4160||id==13280)&&area(p,3357,2991,3360,2995,0))mark(p,533,0);
  if(skill==Skills.HERBLORE&&id==11509&&area(p,2500,3487,2503,3490,0))mark(p,733,0);
  if(skill==Skills.CRAFTING&&id==229&&area(p,2614,3658,2624,3668,0)){
   TreeMap<Integer,Integer> state=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(Native950AchievementEvents.TAG));
   int key=709<<16|65535,count=Math.min(3,state.getOrDefault(key,0)+output.getAmount());
   state.put(key,count);Native950FeatureState.put(p,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(state));
   if(count==3)mark(p,709,0);
  }
  if(!area(p,3400,3150,3839,3695,0))return;
  if(skill==Skills.CRAFTING&&id>=3327&&id<=3343&&(id&1)==1)mark(p,844,0);
  if(skill==Skills.HERBLORE&&id>=7660&&id<=7666&&(id&1)==0)mark(p,866,0);
  if(skill==Skills.FLETCHING&&(id==21582||id==33669))mark(p,883,0);
 }
 static void mark(Player p,int task,int step){Native950AchievementEvents.mark(p,task,step);}
 private Native950AchievementCrafting(){}
}
