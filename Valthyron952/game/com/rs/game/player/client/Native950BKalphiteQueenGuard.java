package com.rs.game.player.client;
import com.rs.game.player.Player;
/** Bodyguards retain their ordinary individual rewards; summoned workers are suppressed by battle policy. */
final class Native950BKalphiteQueenGuard implements Native950BossEncounter {
    final String key;final int id;final Native950BossProfiles.Row row;
    Native950BKalphiteQueenGuard(String key,int id){this.key=key;this.id=id;row=Native950BossProfiles.row(key,id);}
    public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(key,id));f.setRespawn(Native950BossFight.Respawn.ENGINE);}
    public boolean tick(Native950BossFight f){
        Player p=f.target();if(p==null||f.now()<f.nextAttackTick()||!f.lineOfSight(p,row.primaryStyle==0?1:7))return false;
        f.setNextAttack(row.speedTicks);f.animate(row.attackAnim);
        Native950BossAttack attack=Native950BossAttack.of(row.primaryStyle==0?Native950BossAttack.Type.MELEE:Native950BossAttack.Type.MAGIC).name(row.form).range(0,row.maxLifePoints[row.primaryStyle]).accuracy(Native950BossAttack.Accuracy.ROLL).prayer(.5).build();
        if(row.primaryStyle==2)f.projectileHit(p,attack,2731,Native950BossPresentation.Geometry.DEFAULT);
        else f.hit(p,attack);
        return false;
    }
}
