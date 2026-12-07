package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.actions.Action;import java.util.*;
/** Wiki36637087: own Standard Camelot spell, with committed runes and actual arrival. */
final class Native950AchievementCamelot {
    private static final Object PENDING=new Object(),PAYING=new Object();
    static final class Cast {
        final Player p;final Action action;final WorldTile from,arrival;final Object channel,controller,instance;
        Cast(Player p,Action action,WorldTile arrival){this.p=p;this.action=action;this.arrival=arrival;from=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();instance=Native950Instances.of(p);}
        boolean current(boolean active){return Native950AchievementMoleEntry.live(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&instance==Native950Instances.of(p)&&from.matches(p)&&p.getNextWorldTile()==null&&!p.hasTeleported()&&p.getSkills().getLevel(Skills.MAGIC)>=45&&Native950MagicBooks.active(p)==Native950MagicBooks.STANDARD&&(!active||p.getActionManager().getAction()==action);}
        boolean pay(Item[] runes){
            if(!current(true)||p.getTemporaryAttributtes().containsKey(PAYING))return false;
            Native950Containers.EquipmentChange plan=Native950RunePouchCosts.plan(p,runes,new Item[0]);if(plan==null)return false;
            p.getTemporaryAttributtes().put(PAYING,Boolean.TRUE);
            try{if(!p.getControlerManager().processMagicTeleport(arrival))return false;for(Item i:runes)if(!p.getControlerManager().canDeleteInventoryItem(i.getId(),i.getAmount()))return false;
                return current(true)&&Native950Skilling.containers(p)==plan.container&&plan.commit().moved>0;
            }finally{p.getTemporaryAttributtes().remove(PAYING);}
        }
        void departed(WorldTile request){if(!Native950AchievementMoleEntry.live(p)||!from.matches(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||p.getActionManager().getAction()!=action||request==null||!arrival.matches(request))return;p.getTemporaryAttributtes().put(PENDING,new Arrival(this,request));}
    }
    private static final class Arrival {final Cast cast;final WorldTile request;final long generation;Arrival(Cast c,WorldTile r){cast=c;request=r;generation=c.p.getNative950TeleportArrivalGeneration()+1;}}
    static Cast starting(Player p,Action action,Native950Magic.Spell spell,WorldTile arrival){if(spell.struct!=14763)return null;verify();Cast c=new Cast(p,action,arrival);return c.current(false)?c:null;}
    static void arrived(Player p){Object v=p.getTemporaryAttributtes().get(PENDING);if(!(v instanceof Arrival))return;Arrival a=(Arrival)v;
        if(p.getNative950TeleportArrivalGeneration()<a.generation&&p.getNextWorldTile()==a.request)return;p.getTemporaryAttributtes().remove(PENDING);
        Cast c=a.cast;if(!Native950AchievementMoleEntry.live(p)||c.channel!=p.getRealChannel()||c.controller!=p.getControlerManager().getControler()||!p.hasNative950TeleportArrival(a.generation,a.request)||!a.request.matches(p))return;
        try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> rows=Native950AchievementEvents.decode(before.get(301));rows.put(912<<16,1);Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(rows));if(!Native950FarmingPlanterPurchase.saveFits(p,next,301))return;next.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not fit in saved storage.");}
    }
    static void verify(){Native950QuestPinFile.verify("/native950/achievement-camelot-pins.properties");Native950Magic.Spell s=Native950Magic.spell(14763);if(s.book!=0||s.level!=45||s.x!=2757||s.y!=3478||s.plane!=0)throw new IllegalStateException("Camelot spell changed");Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(912).completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{15913}))throw new IllegalStateException("Camelot task changed");}
    private Native950AchievementCamelot(){}
}
