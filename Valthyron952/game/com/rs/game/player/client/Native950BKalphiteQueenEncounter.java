package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Both Kalphite Queens: per-life form state, style immunity, cocoon adds and final-form death. */
final class Native950BKalphiteQueenEncounter implements Native950BossEncounter {
    final Native950BKalphiteQueenBase module;
    final Native950BossAttacks attacks;
    private boolean changing;
    private int generation;
    Native950BKalphiteQueenEncounter(Native950BKalphiteQueenBase module){this.module=module;attacks=Native950BossAttacks.load(module.key());}
    public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(module.key(),f.npc().getId()));f.setRespawn(Native950BossFight.Respawn.ENGINE);hud(f);}
    private void hud(Native950BossFight f){Native950BossHud.track(f.battle(),f.npc(),module.exiled?4916:4915);Native950BossHud.phase(f.battle(),f.npc().getId()==module.first?0:1);}
    static boolean immune(int form,int first,int style,Native950BossFight.Kind kind){return kind!=Native950BossFight.Kind.FAMILIAR&&(form==first?(style==1||style==2):style==0);}
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){
        if(changing){hit.setLifePoints(0);return;}
        if(immune(f.npc().getId(),module.first,hit.style(),hit.kind()))hit.setLifePoints(0);
        if((!module.exiled||f.battle().instance()!=null)&&f.random().chance(1.0/attacks.constant("cocoonChanceDenominator")))hatch(f);
    }
    public int lethal(Native950BossFight f,Native950BossFight.Incoming hit){
        if(f.npc().getId()!=module.first)return 0;
        changing=true;final int token=++generation;f.setUntargetable(true);f.setInvulnerable(true);Native950BossDamage.cancelAll(f);f.animate(24276);
        f.battle().after(attacks.constant("collapseTicks"),"queen moult",b->{
            if(token!=generation||f.npc().hasFinished())return;
            f.transform(module.second,false);f.graphic(1055);Native950BossHud.phase(b,1);
            b.after(attacks.constant("moultTicks"),"queen airborne",b2->{if(token==generation){changing=false;f.setUntargetable(false);f.setInvulnerable(false);f.setNextAttack(1);}});
        });
        return 10;
    }
    public boolean move(Native950BossFight f){
        if(f.target()!=null)f.face(f.target());
        // The queen only approaches if her ranged attacks cannot reach; never walks closer merely to bite.
        return changing||f.target()==null||f.lineOfSight(f.target(),attacks.constant("range"));
    }
    public boolean tick(Native950BossFight f){
        Player p=f.target();if(changing||p==null||f.now()<f.nextAttackTick()||!f.lineOfSight(p,attacks.constant("range")))return false;
        boolean first=f.npc().getId()==module.first;
        String name=attacks.pick(f.random(),f.distance(p)<=1?"inReach":"outOfReach");f.setNextAttack(attacks.cooldownTicks(name));
        if("Bite".equals(name)){f.animate(first?24275:24277);f.hit(p,attacks.attack(name));}
        else if("Spines".equals(name)){
            f.animate(first?24282:24284);List<Player> targets=new ArrayList<>();targets.add(p);
            for(Player other:f.eligible())if(other!=p&&distance(p,other)<=attacks.constant("bounceRadius"))targets.add(other);
            for(Player target:targets)f.projectileHit(target,attacks.attack(name),288,Native950BossPresentation.Geometry.DEFAULT);
        }else{
            f.animate(first?24281:24285);f.graphic(first?278:279);Set<Player> hit=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
            lightning(f,f.npc(),p,hit,generation);
        }
        return false;
    }
    private void lightning(Native950BossFight f,WorldTile from,Player target,Set<Player> hit,int token){
        if(token!=generation||target==null||!hit.add(target))return;
        int delay=Native950BossPresentation.projectile(from,target,280,Native950BossPresentation.Geometry.DEFAULT);
        f.hitLater(target,attacks.attack("Lightning"),Math.max(attacks.telegraphTicks("Lightning"),delay));
        f.battle().after(Math.max(1,delay),"lightning bounce",b->{
            if(token!=generation||f.npc().isDead())return;
            Player next=null;int nearest=attacks.constant("bounceRadius")+1;
            for(Player other:f.eligible())if(!hit.contains(other)){int d=distance(target,other);if(d<nearest){nearest=d;next=other;}}
            if(next!=null)lightning(f,new WorldTile(target),next,hit,token);
        });
    }
    static int distance(WorldTile a,WorldTile b){return a.getPlane()==b.getPlane()?Math.max(Math.abs(a.getX()-b.getX()),Math.abs(a.getY()-b.getY())):Integer.MAX_VALUE;}
    static int footprintDistance(WorldTile a,int size,WorldTile b,int width,int height){
        if(a.getPlane()!=b.getPlane())return Integer.MAX_VALUE;
        return Math.max(Math.max(0,Math.max(a.getX()-b.getX()-width+1,b.getX()-a.getX()-size+1)),Math.max(0,Math.max(a.getY()-b.getY()-height+1,b.getY()-a.getY()-size+1)));
    }
    private void hatch(Native950BossFight f){
        List<int[]> near=new ArrayList<>();
        for(int[] row:module.cocoons){WorldTile c=f.battle().tile(new WorldTile(row[0],row[1],0));if(c!=null&&footprintDistance(f.npc(),5,c,(row[2]&1)==1?3:1,(row[2]&1)==1?1:3)<=attacks.constant("cocoonRange"))near.add(row);}
        if(near.isEmpty())return;int[] row=near.get(f.random().between(0,near.size()-1));
        WorldTile source=workerTile(f.battle(),row[0],row[1]);if(source==null)return;
        NPC worker=f.battle().spawn(1156,source,new Native950BKalphiteQueenGuard(module.key(),1156));
        Native950BossFight add=f.battle().fight(worker);if(add!=null&&f.target()!=null)add.aggress(f.target());
    }
    private static WorldTile workerTile(Native950BossBattle b,int x,int y){
        for(int radius=1;radius<=4;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
            WorldTile tile=new WorldTile(x+dx,y+dy,0),mapped=b.tile(tile);if(mapped!=null&&Native950BossAreas.floorFree(mapped,2))return tile;
        }return null;
    }
    public void died(Native950BossFight f,Player credited){
        generation++;changing=false;Native950BossHud.untrack(f.battle(),f.npc());
        for(NPC n:f.battle().npcs())if(n!=f.npc()&&(n.getId()==1156||!module.exiled)){
            Native950BossFight add=f.battle().fight(n);if(add!=null)add.setRespawn(Native950BossFight.Respawn.NEVER);if(!n.isDead())f.battle().kill(n,true);
        }
    }
    public void respawned(Native950BossFight f){
        generation++;changing=false;f.transform(module.first,false);f.setUntargetable(false);f.setInvulnerable(false);f.battle().resetParticipants();hud(f);
        for(NPC n:f.battle().npcs())if(n!=f.npc()&&(n.getId()==1156||!module.exiled))f.battle().remove(n);
        if(!module.exiled)module.spawnGuards(f.battle());
    }
    public void reset(Native950BossFight f){
        if(f.npc().isDead())return;generation++;changing=false;Native950BossDamage.cancelAll(f);f.setUntargetable(false);f.setInvulnerable(false);
        if(f.npc().getId()!=module.first)f.transform(module.first,false);else f.setProfile(Native950BossProfiles.profile(module.key(),module.first),false);
        f.battle().resetParticipants();hud(f);
    }
}
