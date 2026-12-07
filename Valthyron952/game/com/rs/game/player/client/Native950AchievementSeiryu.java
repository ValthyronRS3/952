package com.rs.game.player.client;

import com.rs.game.Entity;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Current Seiryu attempt receipts; completion is freeing the serpent, not killing its body. */
final class Native950AchievementSeiryu {
    static final int[][] TASKS={{1494,41035},{1495,41037},{1496,41038},{3884,57600},{3885,57601}};
    final Native950AminishiSeiryu owner;
    private boolean tendrilDamage,handHit;
    private final Map<Player,Integer> climbs=new IdentityHashMap<>();
    private final Map<Player,WorldTile> arriving=new IdentityHashMap<>();
    private final ArrayDeque<Long> kills=new ArrayDeque<>();
    Native950AchievementSeiryu(Native950AminishiSeiryu owner){this.owner=owner;}
    void clear(){tendrilDamage=handHit=false;climbs.clear();arriving.clear();kills.clear();}
    static void verify(){for(int[] row:TASKS){
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(row[0]);
        if(d==null||d.completion.size()!=1)throw new IllegalStateException("Changed Seiryu achievement "+row[0]);
        Native950AchievementDefinitions.Condition c=d.completion.get(0);
        if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{row[1]}))
            throw new IllegalStateException("Changed Seiryu achievement binding "+row[0]);
    }}
    void climbed(Player p,WorldTile destination){arriving.put(p,new WorldTile(destination));}
    void observe(){for(Iterator<Map.Entry<Player,WorldTile>> it=arriving.entrySet().iterator();it.hasNext();){
        Map.Entry<Player,WorldTile> e=it.next();Player p=e.getKey();
        if(e.getValue().matches(p)){climbs.put(p,climbs.getOrDefault(p,0)+1);it.remove();}
        else if(p.getNextWorldTile()==null||!e.getValue().matches(p.getNextWorldTile()))it.remove();
    }}
    Native950BossFight.Result impact(Player p,boolean hand,Native950BossAttack attack){
        return Native950AchievementImpact.resolve(owner.f,()->{
            Native950BossFight.Result hit=owner.f.hit(p,attack);
            if(owner.started&&!owner.done&&hit!=null&&hit.applied()&&!hit.missed()){
                if(hit.lifePoints()>0)tendrilDamage=true;if(hand)handHit=true;
            }return hit;
        });
    }
    void enigma(Native950BossFight add){
        if(!owner.started||owner.done||!owner.run.progress.group||Native950AchievementImpact.failed(owner.f))return;
        Set<Player> present=owner.achievement.participants();
        boolean contributed=false;for(Player p:Native950BossLoot.ranking(owner.run.battle,add.npc()).keySet())if(present.contains(p))contributed=true;
        if(!contributed)return;
        long now=owner.f.now();while(!kills.isEmpty()&&(kills.peekFirst()<now-10||kills.peekFirst()>now))kills.removeFirst();
        kills.addLast(now);if(kills.size()<18)return;verify();
        for(Player p:present)Native950AchievementEvents.mark(p,1495,0);
    }
    void completed(){
        Native950AminishiRun run=owner.run;
        if(!owner.started||owner.done||!owner.down||owner.crystalsDead!=3||owner.crystalReceipts!=7
            ||run.progress.story||run.battle.practice()||run.battle.closed()||(run.progress.bosses&4)!=0
            ||Native950BossBattle.of(owner.f.npc())!=run.battle||Native950AchievementImpact.failed(owner.f))return;
        observe();verify();Set<Player> eligible=owner.achievement.eligible();
        for(Player p:eligible){
            if(!tendrilDamage)Native950AchievementEvents.mark(p,1494,0);
            if(!handHit)Native950AchievementEvents.mark(p,3884,0);
            if(!run.progress.group&&run.session.members().size()==1&&eligible.size()==1
                &&climbs.getOrDefault(p,0)<=1&&solo(owner.f.npc(),p)){
                boolean alone=true;for(NPC crystal:owner.crystals)if(crystal==null||!crystal.isDead()||!solo(crystal,p))alone=false;
                if(alone)Native950AchievementEvents.mark(p,3885,0);
            }
        }
    }
    private static boolean solo(NPC npc,Player p){for(Map.Entry<Entity,Integer> damage:npc.getReceivedDamage().entrySet())
        if(damage.getKey() instanceof Player&&damage.getKey()!=p&&damage.getValue()!=null&&damage.getValue()>0)return false;return true;}
}
