package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/** Vorago's accepted challenge owns party history; only the final maul owns rotation progress.
 * Wiki revisions and exact cache bindings: temp/achievements-20261002/vorago-mastery/audit.txt. */
final class Native950AchievementVorago {
    private static final String KEY="vorago";
    private static final Item[] NOTHING=new Item[0];
    static final Native950AchievementBossSpeed.Rule[] SPEED={
        new Native950AchievementBossSpeed.Rule(KEY,3836,510,false,false,4),
        new Native950AchievementBossSpeed.Rule(KEY,3837,435,false,false,2),
        new Native950AchievementBossSpeed.Rule(KEY,3838,390,false,false,2),
        new Native950AchievementBossSpeed.Rule(KEY,3839,840,true,false,7),
        new Native950AchievementBossSpeed.Rule(KEY,3840,660,true,false,4),
        new Native950AchievementBossSpeed.Rule(KEY,3841,570,true,false,4)
    };
    static final class Trace {
        boolean started,overflow;long startedAt=-1;
        final Set<Player> members=Collections.newSetFromMap(new IdentityHashMap<Player,Boolean>());
        void observe(Player p){if(p==null||members.contains(p))return;if(members.size()>=200)overflow=true;else members.add(p);}
    }
    static void started(Native950BVoragoEncounter e){
        if(e.achievement.started)return;
        e.achievement.started=true;e.achievement.startedAt=Native950BossClock.now();
        for(Player p:e.battle.roster().atStart())e.achievement.observe(p);
    }
    static void assisted(Native950BVoragoEncounter e,Player p){if(e.achievement.started)e.achievement.observe(p);}
    static boolean partyAtMost(Native950BVoragoEncounter e,Player p,int maximum){
        Trace t=e.achievement;
        return t.started&&!t.overflow&&t.members.contains(p)&&t.members.size()<=maximum;
    }
    private static boolean owner(Native950BVoragoEncounter e){
        return e!=null&&!e.battle.closed()&&e.achievement.started&&e.achievement.startedAt>=0&&e.battle.state(Object.class)==e
                &&e.battle.key()!=null&&KEY.equals(e.battle.key().key)&&e.npc!=null&&e.fight!=null
                &&e.fight.npc()==e.npc&&e.fight.encounter()==e&&Native950BossBattle.of(e.npc)==e.battle;
    }
    private static boolean present(Native950BVoragoEncounter e,Player p){
        return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&e.players().contains(p);
    }
    /** This is reached from the shared accepted, ranked manual-completion receipt. */
    static void completed(Player p,Native950BossBattle b){
        Object state=b==null?null:b.state(Object.class);if(!(state instanceof Native950BVoragoEncounter))return;
        Native950BVoragoEncounter e=(Native950BVoragoEncounter)state;
        if(!owner(e)||b.practice()||!e.complete||e.phase!=(e.hard()?11:5)||!present(e,p)
                ||!Native950BossLoot.ranking(b,e.npc).containsKey(p))return;
        // A floor relocation may reset the generic combat ledger. The challenge clock never restarts.
        long ticks=b.recordTicks()<0?-1:Native950BossClock.now()-e.achievement.startedAt;
        for(Native950AchievementBossSpeed.Rule rule:SPEED)if(e.hard()==rule.hard&&rule.within(ticks)&&partyAtMost(e,p,rule.maxParty))
            Native950AchievementEvents.mark(p,rule.task,0);
        if(e.hard()){
            if(partyAtMost(e,p,3))Native950AchievementEvents.mark(p,3868,0);
            if(partyAtMost(e,p,2))Native950AchievementEvents.mark(p,3869,0);
            if(partyAtMost(e,p,1))Native950AchievementEvents.mark(p,3870,0);
        }else{
            if(partyAtMost(e,p,2))Native950AchievementEvents.mark(p,3864,0);
            if(partyAtMost(e,p,1))Native950AchievementEvents.mark(p,3865,0);
        }
    }
    private static boolean finalMaul(Native950BVoragoEncounter e,Player p){
        return owner(e)&&!e.complete&&!e.transition&&e.phase==(e.hard()?11:5)
                &&e.push>=(e.hard()?14:7)&&e.rotation>=0&&e.rotation<6&&present(e,p);
    }
    /** Preflight progress before the exact maul is consumed; no callback follows the inventory claim. */
    static boolean consumeFinalMaul(Native950BVoragoEncounter e,Player p){
        if(!finalMaul(e,p))return false;
        Native950Containers containers=Native950Skilling.containers(p);if(containers==null)return false;
        int slot=p.getInventory().items.lookupSlot(28606);if(slot<0)return false;
        Item maul=p.getInventory().getItem(slot);int amount=maul.getAmount();
        if(!containers.canExchangeSlot(slot,maul,28606,amount,1,NOTHING))return false;
        Native950FeatureState before=Native950FeatureState.stored(p);
        if(!p.getControlerManager().canDeleteInventoryItem(28606,1)||!finalMaul(e,p)
                ||Native950FeatureState.stored(p)!=before)return false;
        Native950FeatureState next=before;
        if(!e.battle.practice())try{
            int progressSlot=e.hard()?2:1,mask=mask(p,progressSlot);
            if(mask<0)throw new IllegalArgumentException("Invalid saved maul rotations");
            next=Native950BossState.apply(next,KEY,progressSlot,new byte[]{(byte)(mask|1<<e.rotation)});
            if(e.hard()){
                int[] old=partyMasks(p);if(old==null)throw new IllegalArgumentException("Invalid saved maul party evidence");
                if(partyAtMost(e,p,2))old[0]|=1<<e.rotation;
                if(partyAtMost(e,p,1))old[1]|=1<<e.rotation;
                if(old[0]!=0||old[1]!=0)next=Native950BossState.apply(next,KEY,3,new byte[]{1,(byte)old[0],(byte)old[1]});
            }
        }catch(IllegalArgumentException full){p.sendMessage("Your Vorago progress could not be saved. Your maul has been retained.");return false;}
        if(!containers.exchangeSlot(slot,maul,28606,amount,1,NOTHING))return false;
        if(next!=before)next.commit(p);
        publish(p);return true;
    }
    private static int mask(Player p,int slot){
        byte[] bytes=Native950BossState.get(p,KEY,slot);
        return bytes==null?0:bytes.length==1&&(bytes[0]&255)<=63?bytes[0]&63:-1;
    }
    private static int[] partyMasks(Player p){
        byte[] bytes=Native950BossState.get(p,KEY,3);if(bytes==null)return new int[2];
        if(bytes.length!=3||bytes[0]!=1||(bytes[1]&255)>63||(bytes[2]&255)>63)return null;
        int duo=bytes[1]&63,solo=bytes[2]&63,hard=mask(p,2);
        return hard>=0&&(solo&~duo)==0&&(duo&~hard)==0?new int[]{duo,solo}:null;
    }
    static void publish(Player p){
        int hard=Math.max(0,mask(p,2));int[] party=partyMasks(p);if(party==null)party=new int[2];
        Native950AchievementSources.value(p,3871,0,hard!=0?1:0);
        for(int rotation=0;rotation<6;rotation++){
            Native950AchievementSources.value(p,3872,rotation,(hard>>>rotation)&1);
            Native950AchievementSources.value(p,3873,rotation,(party[0]>>>rotation)&1);
            Native950AchievementSources.value(p,3874,rotation,(party[1]>>>rotation)&1);
        }
    }
    private Native950AchievementVorago(){}
}
