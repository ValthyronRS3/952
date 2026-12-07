package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Shared General/lieutenant owner, using current wiki maxima and bounded legacy timing approximations. */
class Native950Gwd1Encounter implements Native950BossEncounter { // BOSSAUTH gwd1: not final - Native950BGwdGeneralEncounter replaces the role-0 callbacks of Graardor, Zilyana and K'ril
    static final class Family {
        final Native950Gwd1Room room;final Native950BossBattle battle;final NPC[] npcs=new NPC[4];final long[] deadAt=new long[4];
        Native950AchievementGwd1.Trace achievement=new Native950AchievementGwd1.Trace();
        Native950BGwdGeneralEncounter brain; // BOSSAUTH gwd1: the gwd1 general of this room (null for Kree'arra), Native950Gwd1HardMechanics.begin delegates to it
        Family(Native950Gwd1Room room,Native950BossBattle battle){this.room=room;this.battle=battle;battle.setState(this);}
        void guards(boolean onAttack){for(int i=1;i<4;i++)if(npcs[i]!=null&&npcs[i].isDead()&&(!onAttack||battle.hardMode()||room.faction==2)&&(!onAttack||Native950BossClock.now()-deadAt[i]>=120)){Native950BossFight f=battle.fight(npcs[i]);if(f!=null)f.respawn();}}
    }
    private final Family family;private final int role;private final Native950Gwd1HardMechanics hard;private long firstAttack=-1,lastPrayerSmash=-1000;private int turns;
    Native950Gwd1Encounter(Family family,int role){this.family=family;this.role=role;hard=role==0&&family.battle.hardMode()?new Native950Gwd1HardMechanics(family):null;}
    public void attached(Native950BossFight f){
        Native950BossDefences.Builder d=Native950BossDefences.builder().stunImmune(true).bindImmune(true).poisonImmune(role==0||family.room.faction==2&&role!=3);
        if(role==0)hud(f);if(family.room.faction==2)d.immune(0);f.setDefences(d.build());f.setRespawn(role==0?Native950BossFight.Respawn.ENGINE:Native950BossFight.Respawn.MODULE);
    }
    public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){return current!=null&&eligible.contains(current)?current:f.nearest(eligible);}
    private boolean reach(Native950BossFight f,Player p){if(p==null)return false;return role==0?(family.room.faction==2?f.distance(p)==0||f.lineOfSight(p,7):f.distance(p)<=1):f.profile().damageType==0?f.distance(p)<=1:f.distance(p)==0||f.lineOfSight(p,7);}
    public boolean move(Native950BossFight f){return hard!=null&&hard.held()||f.target()==null||reach(f,f.target());}
    public boolean wantsIdleTicks(Native950BossFight f){return hard!=null;}
    public boolean tick(Native950BossFight f){
        if(role==0&&family.achievement.started)for(Player member:f.battle().roster().members())Native950AchievementGwd1.equipment(family.achievement,member);
        if(hard!=null&&hard.tick(f))return false;
        if(f.npc().isDead()||f.state()==Native950BossFight.State.HIDDEN||f.npc().isStunned()||f.now()<f.nextAttackTick())return false;
        Player p=f.target();if(p==null||!reach(f,p))return false;
        if(firstAttack<0)firstAttack=f.now();f.setNextAttack(f.profile().attackSpeed);f.face(p);turns++;
        if(role>0){f.animate(f.profile().attackAnimation());int god=family.room.faction,projectile=god==0?(role==2?1203:role==3?1206:0):god==1?(role==2?1227:role==3?1188:0):god==2?(role==1?1199:role==2?1190:0):(role==2?1209:role==3?1213:0);int cast=god==0&&role==2?1202:god==1?(role==2?1184:role==3?1187:0):god==3&&role==2?1208:0;if(cast>0)f.graphic(cast);Native950BossAttack auto=Native950BossAttack.of(Native950BossAttack.Type.values()[f.profile().damageType]).name("Bodyguard attack").range(0,Native950CombatUnits.npcMaxHitLifePoints(f.profile())).build();if(projectile>0)f.projectileHit(p,auto,projectile,Native950BossPresentation.Geometry.DEFAULT);else f.hit(p,auto);return false;}
        family.guards(true);int god=family.room.faction;boolean hard=family.battle.hardMode();String[] cries=CRIES[god];if(cries.length>0&&f.random().chance(0.1))f.say(cries[f.random().between(0,cries.length-1)]);
        if(hard)for(Player below:f.eligible())if(f.distance(below)==0)f.hit(below,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Standing-under bind").range(250,250).hardness(Native950BossAttack.Hardness.HARD).binds(3).build());
        if(this.hard!=null&&this.hard.attack(f))return false;
        if(god==0){boolean ranged=f.random().unit()<1.0/3;f.animate(ranged?17391:17389);if(ranged)f.graphic(1200);if(ranged)for(Player q:f.eligible())hit(f,q,1,hard?1500:1676,"Ranged shockwave",1);else hit(f,p,0,3000,"Melee arm thrust",0);}
        else if(god==1){boolean magic=f.random().unit()<0.5;f.animate(magic?6967:6964);if(magic)for(Player q:f.eligible()){f.graphic(q,1194);hit(f,q,2,hard?1990:2200,"Lightning",0);}else hit(f,p,0,hard?1900:1800,"Sword slash",0);}
        else if(god==2){if(f.engaged().isEmpty()&&f.distance(p)<=1){f.animate(17396);hit(f,p,0,hard?1500:1676,"Melee",0);}else{f.animate(17397);int style=f.random().unit()<0.5?1:2;for(Player q:f.eligible())f.projectileHit(q,Native950BossAttack.of(Native950BossAttack.Type.values()[style]).name(style==1?"Ranged tornado":"Magic tornado").range(0,hard?(style==1?3000:700):1080).onLand(l->{Player victim=l.target();/* BOSSAUTH zaros: */Native950BKreeArra.tornadoImpact(f,victim,style);int dx=Integer.signum(victim.getX()-f.npc().getCoordFaceX(f.npc().getSize())),dy=Integer.signum(victim.getY()-f.npc().getCoordFaceY(f.npc().getSize()));WorldTile to=victim.transform(dx,dy,0);if(family.battle.arena().contains(to)&&Native950BossAreas.floorFree(to,1)){WorldTile origin=new WorldTile(victim);Native950ForceMovement.Plan before=victim.getNextNative950ForceMovement();f.knockback(victim,to,1);if(victim.getNextNative950ForceMovement()!=before)Native950AchievementGwd1.tornadoQueued(family,victim,origin,victim.getNextNative950ForceMovement());}}).build(),style==1?1197:1198,Native950BossPresentation.Geometry.DEFAULT);}}
        else {boolean smash=!hard&&f.now()-firstAttack>=33&&f.now()-lastPrayerSmash>=33&&f.random().unit()<(p.getPrayer().getPrayerpoints()>0?0.2:0.1);
            if(smash){family.achievement.prayerSmashes++;lastPrayerSmash=f.now();f.say("YARRRRRRR!");f.animate(14968);List<Player> close=new ArrayList<>();for(Player q:f.eligible())if(q.withinDistance(p,1))close.add(q);if(!close.isEmpty())f.splitHit(close,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Prayer destruction").range(0,6600).hardness(Native950BossAttack.Hardness.SOFT).onLand(l->f.drainPrayer(l.target(),l.target().getPrayer().getPrayerpoints()/2)).build());}
            else{boolean magic=f.random().unit()<1.0/3;f.animate(magic?14962:14963);if(magic){Native950BossAttack.Builder a=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Orange flame shockwave").range(0,1500);if(f.random().unit()<0.2)a.poisons(450);f.graphic(1210);f.projectileHit(p,a.build(),1211,Native950BossPresentation.Geometry.DEFAULT);}else hit(f,p,0,1500,"Twin scimitar slice",0);}}
        return false;
    }
    /** Wiki "Quotes" battle cries (Bandos, Saradomin, Armadyl, Zamorak); the rate is unpublished (10% per attack). Specials said later in the tick replace them. */
    private static final String[][] CRIES={
        {"Death to our enemies!","Brargh!","Break their bones!","Split their skulls!","We feast on the bones of our enemies tonight!","CHAAARGE!","Crush them underfoot!","All glory to Bandos!","GRRRAAAAAR!","For the glory of Big High War God!"},
        {"Death to the enemies of the light!","Slay the evil ones!","Saradomin lend me strength!","All praise Saradomin!","May Saradomin be my sword!","Good will always triumph!","Forward! Our allies are with us!","Saradomin is with us!","In the name of Saradomin!","Attack! Find the Godsword!"},
        {},
        {"Attack them, you dogs!","Attack!","Forward!","Death to Saradomin's dogs!","Kill them, you cowards!","The Dark One will have their souls!","Zamorak curse them!","Rend them limb from limb!","No retreat!","Flay them all!"}};
    private static void hit(Native950BossFight f,Player p,int style,int max,String name,int delay){Native950BossAttack a=Native950BossAttack.of(Native950BossAttack.Type.values()[style]).name(name).range(0,max).build();if(delay==0)f.hit(p,a);else f.hitLater(p,a,delay);}
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){if(hard!=null)hard.incoming(f,hit);}
    public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){return hard==null?0:hard.lethal(f,hit);}
    private void hud(Native950BossFight f){int[] normal={4929,4931,4935,4933};Native950BossHud.track(f.battle(),f.npc(),normal[family.room.faction]+(family.battle.hardMode()?1:0));Native950BossHud.mode(f.battle(),family.battle.hardMode()?2:1);}
    public void died(Native950BossFight f,Player killer){if(role==0&&family.room.faction==2)Native950BKreeArra.died(f); /* BOSSAUTH zaros */ if(role==0){if(hard!=null)for(Player p:f.eligible())if(hard.lightningAt(p,f.now())&&Native950RangedMagicAbilityExpansion.insideSunshine(p))family.achievement.sunshineLightning=true;Native950BossHud.untrack(f.battle(),f.npc());}family.deadAt[role]=f.now();if(role>0)Native950AchievementGwd1.guardDied(family,role);if(hard!=null)hard.died(f);}
    public void respawned(Native950BossFight f){firstAttack=-1;lastPrayerSmash=-1000;turns=0;if(hard!=null)hard.reset(f);if(role==0){hud(f);family.battle.resetParticipants();family.guards(false);}}
    public void reset(Native950BossFight f){firstAttack=-1;lastPrayerSmash=-1000;turns=0;if(hard!=null)hard.reset(f);f.heal(f.maxLifePoints());}
}
