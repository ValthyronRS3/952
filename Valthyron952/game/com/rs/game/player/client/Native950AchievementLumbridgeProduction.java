package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import io.netty.channel.Channel;
import java.util.TreeMap;

/** Successful native station production, never a menu selection or a generic item grant. */
final class Native950AchievementLumbridgeProduction {
    static void verify() {
        Native950QuestPinFile.verify("/native950/achievement-lumbridge-production-950.properties");
        int[] tasks={793,811,834}, bits={15457,15461,15489};
        for(int i=0;i<tasks.length;i++) {
            Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(tasks[i]).completion.get(0);
            if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.ids[0]!=bits[i]||c.target!=1)
                throw new IllegalStateException("Lumbridge production achievement cache drift");
        }
    }
    static Receipt capture(Player p,Action action,WorldObject station,Native950Production.Recipe recipe) {
        if(p==null||action==null||station==null||recipe==null||!Native950QuestExchange.ready(p)||p.getActionManager().getAction()!=action)return null;
        Item[] output=recipe.produced();if(output.length!=1||output[0].getAmount()!=1)return null;
        int task=0,id=output[0].getId();
        if(recipe.skill==Skills.CRAFTING&&id==1931&&recipe.usesInput(1787)&&recipe.label.startsWith("Fire pottery:")
                &&Native950Crafting.recipes().contains(recipe)&&Native950Crafting.inReach(p,station))task=793;
        if(recipe.skill==Skills.SMITHING&&(id==2353||id==2355)&&Native950Smelting.recipes().contains(recipe)
                &&Native950AchievementCrafting.at(station,113261,3226,3256,0)&&Native950Instances.of(p)==null
                &&Native950Smelting.inReach(p,station))task=id==2353?811:834;
        if(task==0||Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).getOrDefault(task<<16,0)>0)return null;
        verify();return new Receipt(p,action,station,task);
    }
    static final class Receipt {
        private final Player p;private final Action action;private final WorldObject station,identity;
        private final int task;private final Channel channel;private final Object controller;private final WorldTile from;
        private boolean used;
        private Receipt(Player p,Action action,WorldObject station,int task) {
            this.p=p;this.action=action;this.station=station;this.task=task;
            identity=World.getObjectWithType(station,station.getType());channel=p.getRealChannel();controller=p.getControlerManager().getControler();from=new WorldTile(p);
        }
        void completed() {
            if(used)return;used=true;
            if(!Native950QuestExchange.ready(p)||p.getActionManager().getAction()!=action||channel!=p.getRealChannel()
                    ||controller!=p.getControlerManager().getControler()||!from.matches(p)||identity==null
                    ||World.getObjectWithType(station,station.getType())!=identity||!Native950Mining.current(station)
                    ||!Native950Mining.inReach(p,station))return;
            try {
                Native950FeatureState before=Native950FeatureState.stored(p);
                TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(before.get(301));journal.put(task<<16,1);
                Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(journal));
                if(!Native950FarmingPlanterPurchase.saveFits(p,next,301))return;
                next.commit(p);Native950AchievementEvents.publish(p);
            }catch(IllegalArgumentException full){p.sendMessage("Your item was made, but your achievement progress could not fit in saved storage. Try again after freeing saved storage.");}
        }
    }
    private Native950AchievementLumbridgeProduction(){}
}
