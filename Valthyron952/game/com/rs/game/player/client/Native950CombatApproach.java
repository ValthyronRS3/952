package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;

/** Resolves opposing engine approaches before either actor consumes its queued steps. */
final class Native950CombatApproach {
    private Native950CombatApproach() { }

    /**
     * Both routes were computed against the other actor's pre-movement position. If the
     * NPC's next footprint would cover the player's destination, let the player's approach
     * finish against the stationary NPC this tick. Otherwise both actors keep moving.
     * Call only for engine follow, never an encounter's scripted movement.
     */
    static void reserveContact(NPC npc,Player player) {
        if(npc==null||player==null||npc.getPlane()!=player.getPlane()||!npc.hasWalkSteps()||!player.hasWalkSteps())return;
        WorldTile destination=destination(player);
        int x=npc.getX(),y=npc.getY(),remaining=npc.getRun()?2:1,first=-1;
        for(Object[] step:npc.getWalkSteps()){
            if(remaining--<=0)break;int direction=(Integer)step[0];
            if(first!=-1&&!runningPair(first,direction))break;first=direction;
            x+=Utils.DIRECTION_DELTA_X[direction];y+=Utils.DIRECTION_DELTA_Y[direction];
            if(overlap(x,y,npc.getSize(),destination.getX(),destination.getY(),player.getSize())){
                npc.resetWalkSteps();return;
            }
        }
    }
    private static WorldTile destination(Player player){
        int x=player.getX(),y=player.getY(),remaining=player.getRun()&&player.getRunEnergy()>0?2:1,first=-1;
        if(player.isLocked()||player.isFrozen()||player.isStunned())return new WorldTile(player);
        for(Object[] step:player.getWalkSteps()){
            if(remaining--<=0)break;int direction=(Integer)step[0];
            if(first!=-1&&!runningPair(first,direction))break;first=direction;
            x+=Utils.DIRECTION_DELTA_X[direction];y+=Utils.DIRECTION_DELTA_Y[direction];
        }
        return new WorldTile(x,y,player.getPlane());
    }
    /** Entity.processMovement permits only a representable two-step running direction. */
    private static boolean runningPair(int first,int next){return Utils.getPlayerRunningDirection(
            Utils.DIRECTION_DELTA_X[first]+Utils.DIRECTION_DELTA_X[next],Utils.DIRECTION_DELTA_Y[first]+Utils.DIRECTION_DELTA_Y[next])!=-1;}
    private static boolean overlap(int ax,int ay,int as,int bx,int by,int bs){
        return ax<bx+bs&&bx<ax+as&&ay<by+bs&&by<ay+as;
    }
}
