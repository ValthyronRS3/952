package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.ForceMovement;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.*;

/** Shooting Star Wiki revisions37062617/37119622/36977020/37004627. Durable D&D state owns progress. */
final class Native950AchievementShootingStar {
    static final int PET=30477, STARGAZER=32556;
    static void verify(){Native950QuestPinFile.verify("/native950/achievement-shooting-star-950.properties");}
    private static final Object LANDING=new Object();
    private static final class Landing {final Native950ForceMovement.Plan plan;final io.netty.channel.Channel channel;
        Landing(Player p){plan=p.getNextNative950ForceMovement();channel=p.getRealChannel();}}
    static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
        &&!p.isLocked()&&!p.closeInterfaceLocked&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    static void publish(Player p){
        Native950AchievementSources.value(p,3618,0,Native950Dnd.get(p,"star.struck"));
        Native950AchievementSources.value(p,3619,0,Native950Dnd.get(p,"star.found")>0?1:0);
        Native950AchievementSources.value(p,3620,0,Native950Dnd.get(p,"star.sprites")>=10?1:0);
        Native950AchievementSources.value(p,3621,0,Math.min(3,Native950Dnd.get(p,"star.telescope")));
        Native950AchievementSources.value(p,3621,1,Native950Dnd.get(p,"star.title"));
        Native950AchievementSources.value(p,3621,2,Native950Dnd.get(p,"star.pet"));
    }
    static boolean ownsTitle(Player p,int struct){return struct==STARGAZER&&Native950Dnd.get(p,"star.title")==1;}
    static boolean ownsPet(Player p,int struct){return struct==PET&&Native950Dnd.get(p,"star.pet")==1;}
    static int petNpc(Player p,int struct,int normal){return struct==PET&&Native950Dnd.get(p,"star.sprites")>=10&&Native950Dnd.get(p,"star.retro")==1?31510:normal;}
    static boolean toggleRetro(Player p){
        if(!ready(p)||!ownsPet(p,PET)||Native950Dnd.get(p,"star.sprites")<10)return false;
        Map<String,Long> state=Native950Dnd.state(p);state.put("star.retro",state.getOrDefault("star.retro",0L)==1?0L:1L);
        try{Native950FeatureState next=Native950FeatureState.stored(p).with(Native950Dnd.TAG,Native950Dnd.encode(state));
            if(!Native950FarmingPlanterPurchase.saveFits(p,next,Native950Dnd.TAG))return false;next.commit(p);return true;
        }catch(IllegalArgumentException full){return false;}
    }
    /** A 4x4 impact centred on the 2x2 star. Only a committed displacement grants the title.
     * Two ticks and player knockback20338 are provisional presentation; Wiki specifies no duration/sequence. */
    static void landed(Native950DndShootingStar.Star s){
        for(Player p:Native950Dnd.playersNear(s.tile,4)){
            if(!ready(p)||p.getActionManager().getAction()!=null||p.getDialogueManager().getDialogue()!=null
                ||p.getInterfaceManager().containsScreenInter()||p.getInterfaceManager().containsChatBoxInter()
                ||p.getNextForceMovement()!=null||p.isNative950ForceMovementActive()||p.getPlane()!=s.tile.getPlane()
                ||p.getX()<s.tile.getX()-1||p.getX()>s.tile.getX()+2||p.getY()<s.tile.getY()-1||p.getY()>s.tile.getY()+2)continue;
            WorldTile to=escape(p,s.tile);if(to==null)continue;
            Map<String,Long> state=Native950Dnd.state(p);state.put("star.struck",1L);
            Native950FeatureState next;
            try{next=Native950FeatureState.stored(p).with(Native950Dnd.TAG,Native950Dnd.encode(state));
                if(!Native950FarmingPlanterPurchase.saveFits(p,next,Native950Dnd.TAG))continue;
            }catch(IllegalArgumentException full){continue;}
            p.resetWalkSteps();p.setRouteEvent(null);p.setNextAnimation(new Animation(20338));
            int dx=to.getX()-p.getX(),dy=to.getY()-p.getY();
            int direction=Math.abs(dx)>Math.abs(dy)?dx>0?ForceMovement.EAST:ForceMovement.WEST:dy>0?ForceMovement.NORTH:ForceMovement.SOUTH;
            p.setNextForceMovement(new ForceMovement(to,2,direction));
            if(p.getNextNative950ForceMovement()!=null)p.getTemporaryAttributtes().put(LANDING,new Landing(p));
            p.sendMessage("The falling star knocks you out of its way!");
        }
    }
    static void arrived(Player p,Native950ForceMovement.Plan plan){
        Object receipt=p.getTemporaryAttributtes().remove(LANDING);if(!(receipt instanceof Landing))return;
        Landing landing=(Landing)receipt;if(plan==null||landing.plan!=plan||p.getRealChannel()!=landing.channel||!landing.channel.isActive()
            ||!p.isActive()||p.hasFinished()||p.isDead()||!(plan.finalTile().matches(p)||p.getNextWorldTile()!=null&&plan.finalTile().matches(p.getNextWorldTile())))return;
        try{Map<String,Long> state=Native950Dnd.state(p);state.put("star.struck",1L);
            Native950FeatureState next=Native950FeatureState.stored(p).with(Native950Dnd.TAG,Native950Dnd.encode(state));
            if(!Native950FarmingPlanterPurchase.saveFits(p,next,Native950Dnd.TAG))return;next.commit(p);publish(p);
        }catch(IllegalArgumentException full){p.sendMessage("Your star landing could not be saved. Please try again later.");}
    }
    private static WorldTile escape(Player p,WorldTile tile){
        WorldTile best=null;int distance=Integer.MAX_VALUE;
        for(int dx=-2;dx<=3;dx++)for(int dy=-2;dy<=3;dy++){
            if(dx!=-2&&dx!=3&&dy!=-2&&dy!=3)continue;
            WorldTile t=tile.transform(dx,dy,0);int d=Math.max(Math.abs(t.getX()-p.getX()),Math.abs(t.getY()-p.getY()));
            if(d<distance&&World.isFloorFree(t.getPlane(),t.getX(),t.getY())){best=t;distance=d;}
        }
        return best;
    }
    private Native950AchievementShootingStar(){}
}
