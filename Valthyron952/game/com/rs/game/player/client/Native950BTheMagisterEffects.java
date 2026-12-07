package com.rs.game.player.client;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;
/** Soul drain owns only the HPReduction increment applied inside the Magister encounter. */
final class Native950BTheMagisterEffects {
 private static final Map<Player,Integer> BASE=new WeakHashMap<>();
 static int drained(Player p){Integer base=BASE.get(p);return base==null?0:Math.max(0,p.getHPReduction()-base);}
 static void drain(Player p,int stacks){BASE.putIfAbsent(p,p.getHPReduction());p.addHPReduction(stacks);if(p.getHitpoints()>p.getMaxHitpoints())p.setHitpoints(Math.max(1,p.getMaxHitpoints()));}
 static int restore(Player p,int stacks,boolean heal){int n=Math.min(drained(p),stacks);if(n>0){p.removeHPReduction(n);if(heal)p.heal(n*10);}return n;}
 static void clearDrain(Player p){int n=drained(p);BASE.remove(p);if(n>0)p.removeHPReduction(n);}
 static void clearAll(){for(Player p:new ArrayList<>(BASE.keySet()))clearDrain(p);}
 static int foodHeal(Player p,int engineHeal,boolean percentMax){if(drained(p)==0||percentMax)return engineHeal;return Math.min(engineHeal,Math.max(0,(p.getSkills().getLevel(Skills.HITPOINTS)-p.getHPReduction())*25/10));}
 static double corruption(Player p){return 1+Math.max(0,p.getSophanemCorruption())*.01;}
 static void corrupt(Player p,int stacks){p.setSophanemCorruption(Math.min(50,Math.max(0,p.getSophanemCorruption())+stacks));}
 // BOSSAUTH araxxor: the debuff bar entries of the wiki statuses "Soul drained" (Infobox Buff id 23175 = buff struct 23175) and "Corrupted"
 // (id 23174 = struct 23174), both debuffs (8109 = 1) with stacks (8110 = 1) and no timer. Corrupted's stack number is varbit 36217 (script
 // 11077 case 23174); Soul drained's is the client's own Constitution base - current level (case 23175), which the engine's max-LP reduction
 // does not lower, so that entry shows no number (LIMIT). Synced once per tick from the Magister's playerTick; battle-scoped (the HUD clears
 // the entries when the player leaves the battle).
 static final int SOUL_DRAINED=23175,CORRUPTED=23174,CORRUPTED_STACKS=36217;
 private static final class Icons{java.lang.ref.WeakReference<Native950BossBattle> battle;boolean soul;int corrupt;}
 private static final Map<Player,Icons> ICONS=new WeakHashMap<>();
 static void icons(Player p){Native950BossBattle b=Native950BossBattle.ofMember(p);Icons s=ICONS.get(p);if(s==null)ICONS.put(p,s=new Icons());
  if(s.battle==null||s.battle.get()!=b){s.battle=new java.lang.ref.WeakReference<Native950BossBattle>(b);s.soul=false;s.corrupt=0;}if(b==null||b.closed())return;
  boolean soul=drained(p)>0;int corrupt=Math.max(0,Math.min(50,p.getSophanemCorruption()));
  if(soul&&!s.soul)s.soul=Native950BossPresentation.buff(p,SOUL_DRAINED,0);else if(!soul&&s.soul){Native950BossPresentation.clearBuff(p,SOUL_DRAINED);s.soul=false;}
  if(corrupt>0&&corrupt!=s.corrupt){Native950BossPresentation.var(p,CORRUPTED_STACKS,corrupt,true);if(s.corrupt>0||Native950BossPresentation.buff(p,CORRUPTED,0))s.corrupt=corrupt;}
  else if(corrupt==0&&s.corrupt>0){Native950BossPresentation.clearBuff(p,CORRUPTED);Native950BossPresentation.var(p,CORRUPTED_STACKS,0,true);s.corrupt=0;}}
 static void clearIcons(Player p){Icons s=ICONS.remove(p);if(s==null)return;if(s.soul)Native950BossPresentation.clearBuff(p,SOUL_DRAINED);if(s.corrupt>0)Native950BossPresentation.clearBuff(p,CORRUPTED);}
 private Native950BTheMagisterEffects(){}
}
