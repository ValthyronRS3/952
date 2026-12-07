package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.player.*;
import java.util.*;

/** Actual authored climbs and exact applied arrivals for Wiki36854755/36881225. */
final class Native950AchievementFaladorClimbs {
    private static final Object PENDING=new Object();
    static final int[][] CASTLE={{11727,10,0,2983,3351,2},{100173,10,3,2994,3341,2},{100174,10,0,2957,3338,2}};
    static final int[][] GUILD={{2113,10,1,3019,3338,0,3019,9737},{2113,10,2,3018,3339,0,3017,9739},{2113,10,3,3019,3340,0,3019,9741},{2113,10,0,3020,3339,0,3021,9739}};
    static boolean match(WorldObject o,int[]r){return o!=null&&o.getId()==r[0]&&o.getType()==r[1]&&o.getRotation()==r[2]&&o.getX()==r[3]&&o.getY()==r[4]&&o.getPlane()==r[5];}
    private static final class Trip {
        final WorldTile from,target;final WorldObject source,identity;final Object channel,controller;final long generation;final int task;
        int observations;boolean queued;
        Trip(Player p,WorldObject source,WorldTile target,int task){from=new WorldTile(p);this.source=source;identity=World.getObjectWithType(source,source.getType());this.target=target;this.task=task;channel=p.getRealChannel();controller=p.getControlerManager().getControler();generation=p.getNative950TeleportArrivalGeneration()+1;}
    }
    static void climbing(Player p,WorldObject source,WorldTile target){
        p.getTemporaryAttributtes().remove(PENDING);if(!Native950AchievementMoleEntry.live(p)||p.isLocked()||Native950Instances.of(p)!=null||!Native950Mining.current(source)||!Native950Mining.inReach(p,source))return;
        int task=0;for(int[]r:CASTLE)if(match(source,r)&&target.getPlane()==3&&target.getX()>=r[3]-3&&target.getX()<=r[3]+5&&target.getY()>=r[4]-3&&target.getY()<=r[4]+5)task=655;
        for(int[]r:GUILD)if(match(source,r)&&target.getPlane()==0&&target.getX()==r[6]&&target.getY()==r[7]&&p.getSkills().getLevel(Skills.MINING)>=60)task=683;
        if(task!=0)p.getTemporaryAttributtes().put(PENDING,new Trip(p,source,target,task));
    }
    static void arrived(Player p){
        Object v=p.getTemporaryAttributtes().get(PENDING);if(!(v instanceof Trip))return;Trip t=(Trip)v;
        if(!Native950AchievementMoleEntry.live(p)||p.getRealChannel()!=t.channel||p.getControlerManager().getControler()!=t.controller||Native950Instances.of(p)!=null){p.getTemporaryAttributtes().remove(PENDING);return;}
        if(p.getNative950TeleportArrivalGeneration()<t.generation){
            WorldTile queued=p.getNextWorldTile();boolean source=t.from.matches(p)&&World.getObjectWithType(t.source,t.source.getType())==t.identity&&Native950Mining.current(t.source);
            if(source&&++t.observations<=4&&(queued==t.target||queued==null&&!t.queued)){t.queued|=queued==t.target;return;}
        }
        p.getTemporaryAttributtes().remove(PENDING);
        if(!p.hasNative950TeleportArrival(t.generation,t.target)||!t.target.matches(p)||World.getObjectWithType(t.source,t.source.getType())!=t.identity||!Native950Mining.current(t.source))return;
        verify();try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> rows=Native950AchievementEvents.decode(before.get(301));rows.put(t.task<<16,1);Native950FeatureState after=before.with(301,Native950AchievementEvents.encode(rows));if(!Native950FarmingPlanterPurchase.saveFits(p,after,301))return;after.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not fit in saved storage.");}
    }
    static void verify(){Native950QuestPinFile.verify("/native950/achievement-falador-climbs-pins.properties");int[]ids={655,683},bits={15767,15797};for(int i=0;i<ids.length;i++){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(ids[i]);if(d==null||d.removed||d.completion.size()!=1)throw new IllegalStateException("Falador climb task changed");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{bits[i]}))throw new IllegalStateException("Falador climb task condition changed "+ids[i]);}}
    private Native950AchievementFaladorClimbs(){}
}
