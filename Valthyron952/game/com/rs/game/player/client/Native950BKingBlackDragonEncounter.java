package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Stationary KBD rotation; effects and prayer resolve when the breath lands. */
final class Native950BKingBlackDragonEncounter implements Native950BossEncounter {
    private static final Native950BossAttacks ATTACKS=Native950BossAttacks.load(Native950BKingBlackDragon.KEY);
    private static final String[] NAMES={"Dragonfire","Freezing breath","Shocking breath","Poisonous breath"};
    private static final int[][] FX={{17786,3441,3442},{17783,3438,3439},{17784,3432,3433},{17785,3435,3436}};
    public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(Native950BKingBlackDragon.KEY,50));f.setRespawn(Native950BossFight.Respawn.ENGINE);Native950BossHud.track(f.battle(),f.npc(),39639);}
    public void died(Native950BossFight f,Player credited){Native950BossHud.untrack(f.battle(),f.npc());}
    public void respawned(Native950BossFight f){Native950BossHud.track(f.battle(),f.npc(),39639);}
    public boolean move(Native950BossFight f){if(f.target()!=null)f.face(f.target());return true;}
    public boolean tick(Native950BossFight f){
        Player p=f.target();if(p==null||f.now()<f.nextAttackTick()||!f.lineOfSight(p,Native950KingBlackDragon.BREATH_RANGE))return false;
        f.setNextAttack(ATTACKS.cooldownTicks("Melee"));
        String name=ATTACKS.pick(f.random(),f.inMelee(p)?"inReach":"outOfReach");
        if("Melee".equals(name)){f.animate(f.random().chance(0.5)?17781:17782);f.hit(p,ATTACKS.attack(name));return false;}
        for(int n=0;n<NAMES.length;n++)if(NAMES[n].equals(name)){
            f.animate(FX[n][0]);f.graphic(FX[n][1]);
            f.projectileHit(p,ATTACKS.attack(name),FX[n][2],Native950BossPresentation.Geometry.DEFAULT);return false;
        }
        throw new IllegalStateException("Unknown KBD attack "+name);
    }
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){Player p=hit.source();if(p!=null&&Native950BKingBlackDragon.inside(p)&&Boolean.TRUE.equals(p.getTemporaryAttributtes().get(Native950KingBlackDragon.BONUS_KEY)))hit.setLifePoints(hit.lifePoints()*Native950KingBlackDragon.WILDERNESS_BONUS);}
}
