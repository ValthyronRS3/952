package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;
/** Current repeat encounter; missing wiki numerical rules are listed in bork/LIMITATIONS.md. */
final class Native950BBorkEncounter implements Native950BossEncounter {
 static final String KEY=Native950BBork.KEY;
 static final Native950BossAttacks ATTACKS=Native950BossAttacks.load(KEY);
 private boolean summoned;
 public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(KEY,7134));f.setRespawn(Native950BossFight.Respawn.NEVER);}
 public boolean tick(Native950BossFight f){
  if(!summoned&&f.lifePoints()<=22500&&!f.npc().isDead()){summoned=true;f.animate(8757);f.graphic(1315);f.say("Come to my aid, brothers!");f.setNextAttack(2);f.battle().after(2,"Bork summons legions",b->{if(f.npc().isDead())return;int count=0;for(int[] d:new int[][]{{-1,0},{3,0},{0,-1},{0,3},{3,3},{-1,-1},{-2,1},{1,4}}){WorldTile tile=new WorldTile(f.npc().getX()+d[0],f.npc().getY()+d[1],f.npc().getPlane());if(!b.arena().contains(tile)||!Native950BossAreas.floorFree(tile,1))continue;WorldTile source=b.instance()==null?tile:Native950BossAreas.sourceOf(b.instance(),tile);NPC add=b.spawn(7135,source,new Legion());Native950BossPresentation.graphic(add,1314,b);Native950BossPresentation.say(add,count%2==0?"For Bork!":"Die, human!",b);if(++count==3)break;}f.say("Destroy the intruder, my legions!");});return false;}
  Player p=f.target();if(p!=null&&f.now()>=f.nextAttackTick()&&f.inMelee(p)){f.face(p);f.animate(8754);f.hitLater(p,ATTACKS.attack("Bork melee"),1);f.setNextAttack(4);}return false;
 }
 public void died(Native950BossFight f,Player credit){
  Native950BossBattle b=f.battle();for(NPC n:b.npcs())if(n!=f.npc()){if(n.getId()==7137){Native950BossPresentation.animate(n,8939,b);Native950BossPresentation.graphic(n,1576,b);Native950BossFight mage=b.fight(n);if(mage!=null){mage.setUntargetable(true);mage.setNextAttack(1000);}b.after(3,"Elite leaves Bork chamber",bb->{if(Native950BossBattle.of(n)==bb)bb.remove(n);});}else if(n.getId()==7135)b.remove(n);}
  for(Player p:members(b)){p.sendMessage("Congratulations! You have slain Bork!");Dialogue.sendDialogue(p,"Something is shaking the whole cavern! You should get out of here quick!");}
  for(int delay:new int[]{30,60,90})b.after(delay,"Bork cavern falling rocks",bb->{for(Player p:members(bb))if(!p.isDead()&&bb.arena().contains(p)){p.sendMessage("You are hit by falling rocks! Look out!");bb.hazardHit(p,ATTACKS.attack("Collapse"));}});
  b.after(120,"Bork cavern forced exit",bb->{for(Player p:new ArrayList<Player>(members(bb))){p.sendMessage("I'm getting out of here!");Native950BossInstances.leave(p);}});
 }
 private static List<Player> members(Native950BossBattle b){return b.session()==null?b.roster().members():b.session().members();}
 static final class Elite implements Native950BossEncounter {
  private final NPC bork;Elite(NPC bork){this.bork=bork;}
  public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(KEY,7137));f.setInvulnerable(true);f.setRespawn(Native950BossFight.Respawn.NEVER);f.setNextAttack(33);}
  public boolean move(Native950BossFight f){return true;}
  public String attackRequested(Native950BossFight f,Player p){p.sendMessage("Your weapon has no effect on him.");return null;}
  public boolean tick(Native950BossFight f){Player p=f.target();if(!bork.isDead()&&p!=null&&f.now()>=f.nextAttackTick()&&f.lineOfSight(p,15)){f.face(p);f.hitLater(p,ATTACKS.attack("Elite magic"),1);f.setNextAttack(33);}return false;}
 }
 static final class Legion implements Native950BossEncounter {
  public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(KEY,7135));f.setRespawn(Native950BossFight.Respawn.NEVER);}
  public boolean tick(Native950BossFight f){Player p=f.target();if(p==null||f.now()<f.nextAttackTick()||!f.lineOfSight(p,7))return false;f.face(p);boolean melee=f.inMelee(p);if(melee)f.animate(8760);for(int i=0;i<(melee?3:1);i++)f.hitLater(p,ATTACKS.attack(melee?"Legion melee":"Legion ranged"),melee?1:2);f.setNextAttack(4);return false;}
  public void died(Native950BossFight f,Player p){if(p==null||f.battle().practice())return;int roll=f.random().between(1,11);Native950BossLoot.dropExtra(f.battle(),p,new WorldTile(f.npc()),roll<=7?12158:roll<=10?12159:12160,1+Native950PotionBuffs.extraCharms(p));}
 }
}
