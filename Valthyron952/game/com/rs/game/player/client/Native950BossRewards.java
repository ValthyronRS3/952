package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Completed native encounter rewards. Practice, add suppression and manual credit never fall into ordinary rewards. */
final class Native950BossRewards {
    private static final Map<NPC,Boolean> PAID=Collections.synchronizedMap(new WeakHashMap<NPC,Boolean>());
    private static final Map<Native950BossBattle,Boolean> MANUAL_PAID=Collections.synchronizedMap(new WeakHashMap<Native950BossBattle,Boolean>());
    private static final Map<Native950BossBattle,java.util.Set<Player>> SLAYER_PAID=new WeakHashMap<Native950BossBattle,java.util.Set<Player>>();
    static boolean claimSlayerCompletion(Native950BossBattle battle,NPC npc,Player p){
        if(battle==null||battle.closed()||battle.practice()||!battle.manualCredit()||battle.key()==null||!battle.key().kills(npc.getId())||Native950BossBattle.of(npc)!=battle||!MANUAL_PAID.containsKey(battle)||!Native950BossLoot.ranking(battle,npc).containsKey(p))return false;
        java.util.Set<Player> paid=SLAYER_PAID.get(battle);if(paid==null){paid=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Player,Boolean>());SLAYER_PAID.put(battle,paid);}return paid.add(p);
    }
    private Native950BossRewards() { }
    static void reset(Native950BossBattle battle){MANUAL_PAID.remove(battle);SLAYER_PAID.remove(battle);}
    static void respawned(NPC npc) { if(npc!=null)PAID.remove(npc); }
    static boolean handles(NPC npc) {
        Native950BossBattle battle=Native950BossBattle.of(npc);
        return battle!=null&&!battle.closed()&&(battle.practice()||manualTarget(battle,npc)||battle.addRewards(npc.getId())!=Native950BossBattle.AddRewards.ORDINARY||battle.key()!=null&&(battle.key().kills(npc.getId())||battle.key().alsoCredits.containsKey(npc.getId())));
    }
    static void death(NPC npc,Player credited) {
        Native950BossBattle battle=Native950BossBattle.of(npc);
        if(battle==null||battle.closed()||battle.practice()||battle.addRewards(npc.getId())==Native950BossBattle.AddRewards.NONE)return;
        if(npc==null||!npc.isDead()||battle.key()==null)return;
        boolean tasksOnly=manualTarget(battle,npc);if(tasksOnly&&battle.addRewards(npc.getId())!=Native950BossBattle.AddRewards.TASKS_ONLY)return;
        synchronized(PAID){if(PAID.put(npc,Boolean.TRUE)!=null)return;}
        pay(battle,npc,credited,false,tasksOnly);
    }
    static void kill(Native950BossBattle battle,NPC killed,Player credited) {
        if(battle==null||battle.closed()||battle.practice()||battle.key()==null||!battle.manualCredit())return;
        if(killed!=null&&(Native950BossBattle.of(killed)!=battle||!battle.key().kills(killed.getId())))return;
        synchronized(MANUAL_PAID){if(MANUAL_PAID.put(battle,Boolean.TRUE)!=null)return;}
        pay(battle,killed,credited,true,false);
    }
    private static boolean manualTarget(Native950BossBattle battle,NPC npc){return battle.manualCredit()&&battle.key()!=null&&battle.key().kills(npc.getId());}
    private static void achievementsAfterReceipts(Player player,Native950BossBattle battle,NPC killed){
        final long generation=battle.attemptGeneration();
        final io.netty.channel.Channel channel=player.getRealChannel();
        final Object instance=Native950Instances.of(player);
        Runnable completion=()->{
            if(battle.closed()||battle.practice()||battle.attemptGeneration()!=generation||player.hasFinished()
                    ||!player.isNative950()||!player.isActive()||channel==null||channel!=player.getRealChannel()||!channel.isActive()
                    ||Native950Instances.of(player)!=instance||battle.arena()!=null&&!battle.arena().contains(player))return;
            achievements(player,battle,killed);
        };
        if(!Native950AchievementImpact.afterReceipts(battle,completion))achievements(player,battle,killed);
    }
    private static void achievements(Player player,Native950BossBattle battle,NPC killed){
        Native950AchievementBossSpeed.completed(player,battle);
        Native950AchievementGwd1.completed(player,battle);
        Native950AchievementHeart.completed(player,battle);
        Native950AchievementCombat.completed(player,battle,killed);
        Native950AchievementSolak.completed(player,battle);
        Native950AchievementDagannoth.completed(player,battle,killed);
        Native950AchievementAraxxor.completed(player,battle);
        Native950AchievementQbd.completed(player,battle,killed);
        Native950AchievementKalphiteKing.completed(player,battle,killed);
        Native950AchievementNex.completed(player,battle,killed);
    }
    private static void pay(Native950BossBattle battle,NPC killed,Player credited,boolean manualCompletion,boolean tasksOnly) {
        Map<Player,Integer> eligible=Native950BossLoot.ranking(battle,killed);
        if(eligible.isEmpty())return;
        Player winner=eligible.keySet().iterator().next();
        for(Player player:eligible.keySet()) {
            if(!tasksOnly&&(killed==null||battle.key().kills(killed.getId()))){
                Native950BossKillCount.record(player,battle.key(),battle.hardMode(),battle.recordTicks());
                if(killed!=null&&killed.getId()==25662)Native950LeaguesGlobal.blackStoneDragon(player);
                if(killed!=null&&killed.getId()==26062)Native950LeaguesGlobal.ambassador(player);
                achievementsAfterReceipts(player,battle,killed);
            }
            Native950RuneMetrics.kill(player);
            if(killed!=null){
                if(manualCompletion)Native950Slayer.onBossCompletion(player,killed,battle);else Native950Slayer.onDeath(player,killed);
                if(killed.isDead()){Native950Dungeoneering.onNpcDeath(player,killed);
                Native950WarriorsGuild.onDeath(player,killed);
                Native950WitchsPotion.onNpcDeath(player,killed);
                Native950VampyreSlayer.onNpcDeath(player,killed);
                Native950QuestHooks.onNpcDeath(player,killed);}
                String credit=battle.key().alsoCredits.get(killed.getId());
                Native950BossKey additional=credit==null?null:Native950BossKey.of(credit);
                if(!tasksOnly&&additional!=null&&(additional.beastsStruct<0||additional.beastsStruct!=battle.key().beastsStruct))Native950BossKillCount.record(player,additional,false,battle.recordTicks());
            }
        }
        if(!tasksOnly&&(killed==null||battle.key().kills(killed.getId())))Native950BossLoot.drop(battle,killed,winner);
        if(killed!=null){if(killed.isDead()&&battle.addRewards(killed.getId())==Native950BossBattle.AddRewards.ORDINARY){Native950Clues.onDeath(winner,killed);Native950MediumClues.onDeath(winner,killed);}Native950BossHooks.onNpcDeath(winner,killed);}
    }
}
