package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** New, verified normal-mode trilogy progress; the older chest counter is not achievement evidence. */
final class Native950AchievementTrilogy {
    static final int TASK=1563, BIT=43518, WORD=4;
    private static final String KEY=Native950BSysEliteDungeons.KEY;
    static final class Receipt {
        final Native950BossFight fight;final int dungeon;
        final Map<Player,Channel> recipients=new IdentityHashMap<>();
        final Set<Player> consumed=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        private Receipt(Native950BossFight f,int dungeon,Collection<Player> players){
            fight=f;this.dungeon=dungeon;
            for(Player p:players)if(present(p,f))recipients.put(p,p.getRealChannel());
        }
        boolean accepts(Player p,int leg,Native950BossFight f){return leg==dungeon&&f==fight&&!consumed.contains(p)
            &&recipients.containsKey(p)&&recipients.get(p)==p.getRealChannel()&&present(p,f);}
    }
    static void verify(){
        Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(TASK);
        if(d==null||d.completion.size()!=1)throw new IllegalStateException("Changed trilogy achievement");
        Native950AchievementDefinitions.Condition c=d.completion.get(0);
        if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{BIT}))
            throw new IllegalStateException("Changed trilogy achievement binding");
    }
    private static boolean present(Player p,Native950BossFight f){
        if(p==null||f==null||!p.isNative950()||!p.isActive()||p.isDead()||p.hasFinished()||p.getRealChannel()==null
            ||!p.getRealChannel().isActive()||f.battle().closed()||f.battle().practice()||Native950AchievementImpact.failed(f)
            ||Native950BossBattle.of(f.npc())!=f.battle()||Native950QuestRegistry.status(p,224)!=2)return false;
        Native950BossInstances.Session s=Native950BossInstances.of(p);
        return s!=null&&s.battle()==f.battle()&&f.encounter().arena(f).contains(p)
            &&Native950BossLoot.ranking(f.battle(),f.npc()).containsKey(p);
    }
    static Receipt seiryu(Native950AminishiSeiryu s){
        if(s==null||s.f==null||s.f.encounter()!=s||s.run.seiryu!=s||s.run.progress.story||!s.started||s.done||!s.down
            ||s.crystalsDead!=3||s.crystalReceipts!=7||(s.run.progress.bosses&4)!=0)return null;
        for(NPC n:s.crystals)if(n==null||!n.isDead())return null;
        return new Receipt(s.f,1,s.achievement.eligible());
    }
    static Receipt laboratory(Native950LaboratoryBoss e){
        if(!(e instanceof Native950LaboratoryDragon)||e.run.dragon!=e||e.f==null||e.f.encounter()!=e||e.run.progress.story
            ||!e.started||e.done||!e.f.npc().isDead()||(e.run.progress.bosses&4)!=0)return null;
        return new Receipt(e.f,2,Native950BossLoot.ranking(e.run.battle,e.f.npc()).keySet());
    }
    static Receipt reef(Native950ShadowReefBoss e){
        if(!(e instanceof Native950ShadowReefAmbassador)||e.run.ambassador!=e||e.f==null||e.f.encounter()!=e||e.run.progress.story
            ||!e.started||e.done||!e.f.npc().isDead()||(e.run.progress.bosses&4)!=0)return null;
        return new Receipt(e.f,3,Native950BossLoot.ranking(e.run.battle,e.f.npc()).keySet());
    }
    private static Receipt receipt(Native950BossFight f){
        if(f==null)return null;Native950BossEncounter e=f.encounter();
        if(e instanceof Native950AminishiSeiryu)return ((Native950AminishiSeiryu)e).trilogy;
        if(e instanceof Native950LaboratoryBoss)return ((Native950LaboratoryBoss)e).trilogy;
        if(e instanceof Native950ShadowReefBoss)return ((Native950ShadowReefBoss)e).trilogy;
        return null;
    }
    static int stage(Player p){return Native950BossState.getInt(p,KEY,0,WORD);}
    private static void word(byte[] data,int index,int value){int o=index*4;data[o]=(byte)(value>>>24);data[o+1]=(byte)(value>>>16);data[o+2]=(byte)(value>>>8);data[o+3]=(byte)value;}
    private static Native950FeatureState plan(Player p,int dungeon){
        int old=Native950BSysEliteDungeons.trilogy(p),next=dungeon==1?1:dungeon==2&&old==1?2:0;
        byte[] prior=Native950BossState.get(p,KEY,0),row=prior==null?new byte[20]:Arrays.copyOf(prior,Math.max(20,prior.length));
        word(row,2,next);int verified=stage(p);word(row,WORD,dungeon==1?1:dungeon==2&&verified==1?2:0);
        Native950FeatureState result=Native950BossState.apply(Native950FeatureState.stored(p),KEY,0,row);
        if(dungeon==3&&old==2&&verified==2){
            verify();TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(result.get(Native950AchievementEvents.TAG));
            journal.put(TASK<<16,1);result=result.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(journal));
        }
        return result;
    }
    /** Refuse an undeliverable achievement envelope before creating the final chest reward. */
    static boolean preflight(Player p,int dungeon,Native950BossFight f){
        if(f!=null&&f.battle().practice())return false;
        Receipt r=receipt(f);if(r==null)return true;
        if(!r.accepts(p,dungeon,f))return false;
        try{plan(p,dungeon);return true;}catch(IllegalArgumentException full){return false;}
    }
    /** Chest custody, both sequence resets and the achievement share one bounded feature commit. */
    static boolean reward(Native950ShadowReefRun run,Player p,com.rs.game.WorldTile tile,com.rs.game.item.Item chest){
        Native950BossFight f=run.ambassador==null?null:run.ambassador.f;Receipt r=receipt(f);
        if(r==null){
            if(Native950ShadowReefLoot.award(run,p,tile,chest,true,26062)==0)return false;
            if(!Native950BSysEliteDungeons.completed(p,3))throw new IllegalStateException("Reef trilogy completion could not be saved");return true;
        }
        if(!r.accepts(p,3,f))return false;
        Native950FeatureState next;try{next=plan(p,3);}catch(IllegalArgumentException full){return false;}
        int received=Native950BSysEliteDungeons.awardPlanned(p,run.KEY,tile,chest,run.battle.random(),next);
        if(received==0)return false;r.consumed.add(p);Native950BossRecords.recordDrop(p,26062,chest.getId(),received);return true;
    }
    /** Normal legs1/2 and an out-of-order leg3; a rewarding leg3 must use the atomic reward path. */
    static boolean completed(Player p,int dungeon,Native950BossFight f){
        if(f!=null&&f.battle().practice())return false;
        Receipt r=receipt(f);
        // Preserve old chest behavior for old saves and isolated reward callers; never mint proof from it.
        if(r==null)return Native950BSysEliteDungeons.completed(p,dungeon);
        if(!r.accepts(p,dungeon,f))return false;
        boolean reward=dungeon==3&&Native950BSysEliteDungeons.trilogy(p)==2;
        if(reward)return false;
        try{plan(p,dungeon).commit(p);r.consumed.add(p);return reward;}
        catch(IllegalArgumentException full){p.sendMessage("Your verified Elite Dungeon sequence could not be saved.");return false;}
    }
    private Native950AchievementTrilogy(){}
}
