package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.player.Player;
import java.util.*;

/** Wiki36694362: actual admission and arrival through the modern Falador plant roots. */
final class Native950AchievementMoleEntry {
    private static final Object PENDING=new Object();
    private static final class Receipt {
        final Object channel,controller;final Native950BossInstances.Session session;
        final WorldTile request;final long generation;
        Receipt(Player p,Native950BossInstances.Session s){channel=p.getRealChannel();controller=p.getControlerManager().getControler();session=s;request=p.getNextWorldTile();generation=p.getNative950TeleportArrivalGeneration()+1;}
    }
    static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    static void entered(Player p){
        p.getTemporaryAttributtes().remove(PENDING);Native950BossInstances.Session s=Native950BossInstances.of(p);
        if(!live(p)||s==null||!Native950BGiantMole.KEY.equals(s.key())||!p.withinDistance(Native950BGiantMole.ROOTS,5)||p.getPlane()!=0||p.getNextWorldTile()==null||!s.instance().tileOf(Native950BGiantMole.ARRIVAL).matches(p.getNextWorldTile()))return;
        p.getTemporaryAttributtes().put(PENDING,new Receipt(p,s));
    }
    static void arrived(Player p){
        Object value=p.getTemporaryAttributtes().get(PENDING);if(!(value instanceof Receipt))return;Receipt r=(Receipt)value;
        if(p.getNative950TeleportArrivalGeneration()<r.generation&&p.getNextWorldTile()==r.request)return;
        p.getTemporaryAttributtes().remove(PENDING);
        if(!live(p)||p.getRealChannel()!=r.channel||p.getControlerManager().getControler()!=r.controller||Native950BossInstances.of(p)!=r.session||!p.hasNative950TeleportArrival(r.generation,r.request)||!r.request.matches(p)||!r.session.instance().containsTile(p))return;
        verify();try{
            Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> rows=Native950AchievementEvents.decode(before.get(301));rows.put(657<<16,1);
            Native950FeatureState after=before.with(301,Native950AchievementEvents.encode(rows));if(!Native950FarmingPlanterPurchase.saveFits(p,after,301))return;
            after.commit(p);Native950AchievementEvents.publish(p);
        }catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not be saved because your optional storage is full.");}
    }
    static void verify(){
        Native950QuestPinFile.verify("/native950/achievement-mole-entry-pins.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(657);
        if(d==null||d.removed||!"Sniffing Out the Mole".equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed Mole entry achievement");
        Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{15769}))throw new IllegalStateException("Changed Mole entry condition");
    }
    private Native950AchievementMoleEntry(){}
}
