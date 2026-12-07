package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.List;

/** Only the appropriate combat-triangle style damages each King; Necromancy is immune on all three. */
final class Native950BDagannothKingEncounter implements Native950BossEncounter {
    private static final Native950BossAttacks ATTACKS=Native950BossAttacks.load(Native950BDagannothKings.KEY);
    private final int id;
    Native950BDagannothKingEncounter(int id){if(id<2881||id>2883)throw new IllegalArgumentException("Not a Dagannoth King");this.id=id;}
    public void attached(Native950BossFight f){
        Native950BossDefences.Builder defence=Native950BossDefences.builder().stunImmune(id!=2883).bindImmune(id!=2883);
        if(id==2881)defence.immune(1,2,3);else if(id==2882)defence.immune(0,2,3);else defence.immune(0,1,3);
        f.setDefences(defence.build());f.setRespawn(Native950BossFight.Respawn.ENGINE);
    }
    public Player selectTarget(Native950BossFight f,List<Player> eligible,Player current,Native950BossFight.Threat threat){
        if(current!=null&&eligible.contains(current))return current;
        List<Player> noticed=new ArrayList<Player>();for(Player p:eligible)if(f.distance(p)<=7)noticed.add(p);
        return f.nearest(noticed);
    }
    private boolean reach(Native950BossFight f,Player p){int d=f.distance(p);return d>=0&&(id==2883?d<=1:d==0||f.lineOfSight(p,7));}
    public boolean move(Native950BossFight f){Player p=f.target();return p==null||reach(f,p);}
    public boolean tick(Native950BossFight f){
        if(f.state()==Native950BossFight.State.DYING||f.state()==Native950BossFight.State.HIDDEN||f.npc().isDead()||f.npc().isStunned()||f.now()<f.nextAttackTick())return false;
        Player primary=f.target();if(primary==null||!reach(f,primary))return false;
        String name=id==2881?"Dagannoth Supreme":id==2882?"Dagannoth Prime":"Dagannoth Rex";
        f.setNextAttack(ATTACKS.cooldownTicks(name));f.face(primary);f.animate(f.profile().attackAnimation());Native950BDagannothKingFx.attack(f,id); // BOSSAUTH vorago: guide effect spot
        if(id==2882){Native950BDagannothKingFx.shot(f,id,primary,ATTACKS.telegraphTicks(name));f.hitLater(primary,ATTACKS.attack(name),ATTACKS.telegraphTicks(name));return false;}
        // Exact secondary target sets are undocumented: see LIMIT/APX rows in this module's report.
        for(Player p:f.eligible())if(reach(f,p)){
            if(id==2883)f.hit(p,ATTACKS.attack(name));else{Native950BDagannothKingFx.shot(f,id,p,ATTACKS.telegraphTicks(name));f.hitLater(p,ATTACKS.attack(name),ATTACKS.telegraphTicks(name));}
        }
        return false;
    }
}
