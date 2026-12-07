package com.rs.game.player.client;
import com.rs.game.Animation;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.content.Pots;
import com.rs.utils.Utils;
import java.util.*;

/** One-dose dungeon consumers. Current combat/skilling formulas include Necromancy/Archaeology/Invention.
 * Dungeon weapon poison retains the existing native damage model: its conflicting Wiki damage figures
 * do not establish a replacement formula. Its documented15% proc and150/300/600s duration are separate.
 */
final class Native950DgPotions {
 static final Object BUSY=new Object();
 private static final Map<Player,Native950DgFloor> OVERLOADS=new IdentityHashMap<>();
 static int tier(int id){if(id==61359)return 0;if(id==61361)return 1;if(id==61363||id==61365)return 2;return id>=17606?2:id>=17582?1:0;}
 static String kind(int id){Native950DgHerblore.Row r=Native950DgHerblore.row(id);if(r==null||r.category<6865)return "";return r.name.toLowerCase(Locale.ROOT).replaceFirst("^(weak |strong )","");}
 static boolean drink(Player p,int slot,int id){Native950DgHerblore.Row r=Native950DgHerblore.row(id);if(r==null||r.category<6865||!Native950DgHerblore.floor(p,false))return false;
  if(p.getTemporaryAttributtes().containsKey(BUSY)||p.getPotDelay()>Utils.currentTimeMillis())return false;
  Item i=slot<0||slot>=28?null:p.getInventory().getItem(slot);if(!Native950DgHerblore.material(i)||i.getId()!=id)return false;
  Native950DgHerblore.Context c=new Native950DgHerblore.Context(p);c.first=slot;final Object action=p.getActionManager().getAction(),dialogue=p.getDialogueManager().getDialogue(),central=Native950InventionScreens.central(p);final WorldTile origin=new WorldTile(p);
  java.util.function.BooleanSupplier current=()->c.environment(p,false)&&c.held(p)&&origin.matches(p)&&action==p.getActionManager().getAction()&&dialogue==p.getDialogueManager().getDialogue()&&central==Native950InventionScreens.central(p)&&p.getPotDelay()<=Utils.currentTimeMillis();
  Pots.Pot pot=Pots.getPot(id);if(pot==null)return false;p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);
  try{if(!p.getControlerManager().canPot(pot)||!current.getAsBoolean())return false;
   if(!Native950DgHerblore.exchange(p,c,new int[]{id},new Item[]{new Item(Native950DgHerblore.VIAL)},current))return false;
   p.addPotDelay(Native950PotionEffects.DRINK_DELAY_MILLIS);apply(p,id);p.setNextAnimationForce(new Animation(p.isUnderCombat()?18003:18000));
   p.sendMessage(kind(id).contains("weapon poison")?"You apply the weapon poison.":"You drink the "+r.name.toLowerCase(Locale.ROOT)+".");return true;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 static void boost(Player p,int[] skills,int percent,int flat){for(int sk:skills){int current=p.getSkills().getLevel(sk),base=p.getSkills().getLevelForXp(sk);p.getSkills().set(sk,Native950PotionEffects.boost(current,base,percent,flat));}}
 static void apply(Player p,int id){String k=kind(id);int tier=tier(id),combatPercent=new int[]{8,12,15}[tier],combatFlat=tier+1;
  if(k.equals("overload")){Native950PotionEffects.startOverload(p,Native950PotionEffects.OVERLOAD);Native950PotionEffects.applyOverload(p);OVERLOADS.put(p,Native950DgFloor.of(p));return;}
  if(k.equals("magic potion")){boost(p,new int[]{Skills.MAGIC},combatPercent,combatFlat);return;}
  if(k.equals("ranged potion")){boost(p,new int[]{Skills.RANGE},combatPercent,combatFlat);return;}
  if(k.equals("melee potion")){boost(p,new int[]{Skills.ATTACK,Skills.STRENGTH},combatPercent,combatFlat);return;}
  if(k.equals("necromancy potion")){boost(p,new int[]{Skills.NECROMANCY},combatPercent,combatFlat);return;}
  if(k.equals("defence potion")){boost(p,new int[]{Skills.DEFENCE},combatPercent,combatFlat);return;}
  if(k.equals("stat restore potion")){int percent=new int[]{12,17,24}[tier],flat=new int[]{5,7,10}[tier];for(int sk=0;sk<Skills.SKILL_COUNT;sk++)if(sk!=Skills.PRAYER&&sk!=Skills.SUMMONING){int cur=p.getSkills().getLevel(sk),base=p.getSkills().getLevelForXp(sk);p.getSkills().set(sk,Native950PotionEffects.restore(cur,base,percent,flat));}return;}
  if(k.equals("rejuvenation potion")){int percent=new int[]{8,15,22}[tier],flat=new int[]{40,70,100}[tier];p.getPrayer().restorePrayer(Native950PotionEffects.amount(p.getSkills().getLevelForXp(Skills.PRAYER)*10,percent,flat));
   int cur=p.getSkills().getLevel(Skills.SUMMONING),base=p.getSkills().getLevelForXp(Skills.SUMMONING);p.getSkills().set(Skills.SUMMONING,Math.min(base,cur+Native950PotionEffects.amount(base*10,percent,flat)/10));return;}
  if(k.equals("cure potion")){long millis=new long[]{300000,600000,1200000}[tier];p.getPoison().reset();p.setPoisonImmune(Math.max(p.getPoisonImmune(),Utils.currentTimeMillis()+millis));if(p.getFireImmune()<Utils.currentTimeMillis()+millis)p.addFireImmune(millis);return;}
  if(k.equals("weapon poison")){Native950WeaponPoison.dungeonDose(p,tier+1);return;}
  int[] skills;
  if(k.equals("gatherer's potion"))skills=new int[]{Skills.WOODCUTTING,Skills.MINING,Skills.FISHING,Skills.DIVINATION,Skills.ARCHAEOLOGY};
  else if(k.equals("artisan's potion"))skills=new int[]{Skills.SMITHING,Skills.CRAFTING,Skills.FLETCHING,Skills.CONSTRUCTION,Skills.FIREMAKING,Skills.INVENTION};
  else if(k.equals("naturalist's potion"))skills=new int[]{Skills.COOKING,Skills.FARMING,Skills.HERBLORE,Skills.RUNECRAFTING};
  else if(k.equals("survivalist's potion"))skills=new int[]{Skills.AGILITY,Skills.HUNTER,Skills.THIEVING,Skills.SLAYER};
  else throw new IllegalStateException("Unimplemented dungeon potion "+id+" "+k);
  boost(p,skills,new int[]{2,4,6}[tier],new int[]{3,4,6}[tier]);
 }
 static void leave(Player p){if(OVERLOADS.remove(p)!=null)Native950PotionEffects.endOverload(p);Native950WeaponPoison.leaveDungeon(p);}
}
