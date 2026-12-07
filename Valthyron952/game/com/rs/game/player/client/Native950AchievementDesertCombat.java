package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Wiki Ice-Cold Killer37180674: the admitted Ice Burst basic must actually freeze a desert enemy. */
final class Native950AchievementDesertCombat {
    static boolean desert(WorldTile t){return t!=null&&t.getPlane()==0&&t.getX()>=3136&&t.getX()<=3519&&t.getY()>=2688&&t.getY()<=3135;}
    static boolean live(Player p,NPC n){return p!=null&&n!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&!n.hasFinished()&&!n.isDead()&&World.getNPCs().get(n.getIndex())==n;}
    /** Capture before status callbacks; null means this successful status cannot satisfy this task. */
    static Runnable freezing(Player p,NPC n,Native950Magic.Spell spell,boolean basic){
        if(!basic||spell==null||spell.struct!=14811||!live(p,n)||!desert(p)||!desert(n)||Native950Instances.of(p)!=null||Native950QuestRegistry.status(p,30)!=2)return null;
        if(!"Ice Burst".equals(spell.name)||spell.level!=70||spell.book!=Native950MagicBooks.ANCIENT)throw new IllegalStateException("Changed Ice Burst binding");
        final Channel channel=p.getRealChannel();final Object controller=p.getControlerManager().getControler();final WorldTile from=new WorldTile(p),target=new WorldTile(n);final int index=n.getIndex();
        final Native950BossFight fight=Native950BossCombat.fight(n);final Native950BossBattle battle=Native950BossBattle.of(n);
        return ()->{Runnable award=()->{
            if(!live(p,n)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!from.matches(p)||!target.matches(n)||n.getIndex()!=index||!n.isFrozen()||Native950QuestRegistry.status(p,30)!=2||Native950Instances.of(p)!=null||Native950BossCombat.fight(n)!=fight||fight!=null&&Native950AchievementImpact.failed(fight))return;
            verify();try{Native950FeatureState old=Native950FeatureState.stored(p);TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(old.get(301));journal.put(540<<16,1);Native950FeatureState next=old.with(301,Native950AchievementEvents.encode(journal));if(!Native950FarmingPlanterPurchase.saveFits(p,next,301))return;next.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not be saved because your optional storage is full.");}
        };if(!Native950AchievementImpact.afterReceipts(battle,award))award.run();};
    }
    static void verify(){Native950QuestPinFile.verify("/native950/achievement-desert-combat-pins.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(540);Native950AchievementDefinitions.Condition c=d.completion.get(0);if(d.removed||!"Ice-Cold Killer".equals(d.name)||c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{17780}))throw new IllegalStateException("Changed Ice-Cold Killer condition");}
    private Native950AchievementDesertCombat(){}
}
