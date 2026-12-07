package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import java.util.*;

/** The armour requirement spans an entire visit; the three deaths share a bounded kill window. */
final class Native950AchievementDagannoth {
    static final class Trace {
        final Map<Player,Boolean> yak=new IdentityHashMap<Player,Boolean>();
        final Map<Player,long[]> deaths=new IdentityHashMap<Player,long[]>();
    }
    static Trace trace(Native950BossBattle b){
        if(b==null||b.closed())return null;Object state=b.state(Object.class);
        return state instanceof Trace?(Trace)state:null;
    }
    static void entered(Player p){
        Native950BossInstances.Session s=Native950BossInstances.of(p);Trace t=s==null?null:trace(s.battle());
        if(t!=null){t.yak.put(p,yak(p));t.deaths.remove(p);}
    }
    static boolean yak(Player p){
        return p.getEquipment().getChestId()==10822&&p.getEquipment().getLegsId()==10824&&p.getEquipment().getShieldId()==10826;
    }
    static void equipment(Player p){
        if(p==null||!p.isNative950())return;
        Native950BossInstances.Session s=Native950BossInstances.of(p);Trace t=s==null?null:trace(s.battle());
        if(t!=null&&Boolean.TRUE.equals(t.yak.get(p))&&!yak(p))t.yak.put(p,false);
    }
    static int colour(int weapon){return weapon==27412?0:weapon==27414?1:weapon==27413?2:weapon==27495?3:-1;}
    static boolean withinFive(long[] ticks){
        if(ticks==null||ticks.length!=3)return false;
        long first=Long.MAX_VALUE,last=-1;
        for(long t:ticks){if(t<0)return false;first=Math.min(first,t);last=Math.max(last,t);}
        return last-first<=8; // 8 game ticks = 4.8 seconds; 9 ticks exceed the five-second limit.
    }
    static void completed(Player p,Native950BossBattle b,NPC killed){
        Trace t=trace(b);
        if(p==null||t==null||killed==null||b.practice()||b.startTick()<0||!b.soloAttempt(p)||!Native950AchievementBossSpeed.privateSolo(b))return;
        int king=killed.getId()-2881;if(king<0||king>=3)return;
        if(Boolean.TRUE.equals(t.yak.get(p))&&yak(p))Native950AchievementEvents.mark(p,1284,0);
        int colour=colour(p.getEquipment().getWeaponId());
        if(king==0&&colour>=0)Native950AchievementEvents.mark(p,1285,colour);
        long[] deaths=t.deaths.get(p);if(deaths==null){deaths=new long[]{-1,-1,-1};t.deaths.put(p,deaths);}
        deaths[king]=Native950BossClock.now();
        if(withinFive(deaths))Native950AchievementEvents.mark(p,1286,0);
    }
    private Native950AchievementDagannoth(){}
}
