package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.*;

/** Wiki36635683: a paid carpet trip completes512 only after that exact movement arrives. */
final class Native950AchievementCarpet {
    private static final Object PENDING=new Object();
    static final class Receipt {
        final Object channel,controller;final WorldTile to,scheduled;final long generation;
        Receipt(Player p,WorldTile to){channel=p.getRealChannel();controller=p.getControlerManager().getControler();this.to=new WorldTile(to);scheduled=p.getNextWorldTile();generation=p.getNative950TeleportArrivalGeneration()+1;}
    }
    static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    static void departed(Player p,WorldTile from,WorldTile to,Object channel,Object controller){
        p.getTemporaryAttributtes().remove(PENDING);
        if(!live(p)||!from.matches(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||p.getNextWorldTile()==null||!to.matches(p.getNextWorldTile())||Native950Instances.of(p)!=null)return;
        boolean destination=false;for(Native950MagicCarpets.Stop s:Native950MagicCarpets.STOPS)if(to.matches(s.arrival))destination=true;
        if(destination)p.getTemporaryAttributtes().put(PENDING,new Receipt(p,to));
    }
    static void arrived(Player p){
        Object value=p.getTemporaryAttributtes().get(PENDING);if(!(value instanceof Receipt))return;Receipt r=(Receipt)value;
        if(p.getNative950TeleportArrivalGeneration()<r.generation&&p.getNextWorldTile()==r.scheduled)return;
        p.getTemporaryAttributtes().remove(PENDING);
        if(!live(p)||r.channel!=p.getRealChannel()||r.controller!=p.getControlerManager().getControler()||Native950Instances.of(p)!=null||!p.hasNative950TeleportArrival(r.generation,r.scheduled)||!r.to.matches(p))return;
        verify();try{
            Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> entries=Native950AchievementEvents.decode(before.get(301));entries.put(512<<16,1);
            Native950FeatureState after=before.with(301,Native950AchievementEvents.encode(entries));if(!Native950FarmingPlanterPurchase.saveFits(p,after,301))return;
            after.commit(p);Native950AchievementEvents.publish(p);
        }catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not be saved because your optional storage is full.");}
    }
    static void verify(){
        Native950QuestPinFile.verify("/native950/achievement-carpet-pins.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(512);
        if(d==null||d.removed||!"Don't You Dare Close Your Eyes".equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed carpet achievement");
        Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{17752}))throw new IllegalStateException("Changed carpet achievement condition");
    }
    private Native950AchievementCarpet(){}
}
