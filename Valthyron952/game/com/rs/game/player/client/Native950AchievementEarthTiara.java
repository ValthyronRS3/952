package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import java.util.*;
/** Cache965 requires base Runecrafting9, while the ordinary Earth tiara recipe itself requires1. */
final class Native950AchievementEarthTiara {
 static boolean mapped(Player p,WorldObject o){return Native950Instances.of(p)==null&&o!=null&&o.getId()==2481&&o.getType()==10&&o.getRotation()==2&&o.getX()==2657&&o.getY()==4840&&o.getPlane()==0;}
 static Native950FeatureState marked(Player p){try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> j=Native950AchievementEvents.decode(before.get(301));j.put(965<<16,1);Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(j));return Native950FarmingPlanterPurchase.saveFits(p,next,301)?next:null;}catch(IllegalArgumentException full){return null;}}
 static boolean bind(Player p,WorldObject o,Native950RunecraftingTiaras.Row row){
  if(row!=Native950RunecraftingTiaras.row(5535)||row.talisman!=1440||row.level!=1||row.xp!=32.5||!Native950Runecrafting.stationary(p)||!Native950Mining.current(o)||!Native950Mining.inReach(p,o))return false;
  WorldObject identity=World.getObjectWithType(o,o.getType());Native950FeatureState before=Native950FeatureState.stored(p);boolean earned=mapped(p,o)&&p.getSkills().getLevelForXp(Skills.RUNECRAFTING)>=9;Native950FeatureState after=earned?marked(p):before;if(after==null)return false;if(earned)verify();
  return Native950QuestExchange.exchange(p,new Item[]{new Item(5525),new Item(1440)},new Item[]{new Item(5535)},()->0,
   ()->Native950FeatureState.stored(p)==before&&Native950Runecrafting.stationary(p)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o)&&identity!=null&&World.getObjectWithType(o,o.getType())==identity&&p.getSkills().getLevel(Skills.RUNECRAFTING)>=row.level&&(!earned||mapped(p,o)&&p.getSkills().getLevelForXp(Skills.RUNECRAFTING)>=9&&marked(p)!=null),()->{
    p.getSkills().addXp(Skills.RUNECRAFTING,row.xp);
    if(earned){Native950FeatureState.stored(p).with(301,after.get(301)).commit(p);Native950AchievementEvents.publish(p);}
    p.setNextAnimation(new Animation(791));p.setNextGraphics(new Graphics(186,0,110));p.sendMessage("You bind the power of the altar into an earth tiara.");
   });
 }
 static void verify(){Native950QuestPinFile.verify("/native950/achievement-earth-tiara-pins.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(965);if(d==null||d.removed||!"Promised the Earth".equals(d.name)||d.completion.size()!=1||d.requirements.size()!=1)throw new IllegalStateException("Earth tiara achievement drift");Native950AchievementDefinitions.Condition c=d.completion.get(0),r=d.requirements.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{15593})||r.kind!=Native950AchievementDefinitions.Kind.SKILL||r.target!=9||!Arrays.equals(r.ids,new int[]{12}))throw new IllegalStateException("Earth tiara condition drift");}
 private Native950AchievementEarthTiara(){}
}
