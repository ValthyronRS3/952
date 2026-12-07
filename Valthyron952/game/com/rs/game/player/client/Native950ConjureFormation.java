package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Bounded deterministic closest clear footprint, including familiars and other owners' spirits. */
final class Native950ConjureFormation {
    static boolean overlap(WorldTile a,int size,WorldTile b,int otherSize){
        return a.getPlane()==b.getPlane()&&a.getX()<b.getX()+otherSize&&a.getX()+size>b.getX()
                &&a.getY()<b.getY()+otherSize&&a.getY()+size>b.getY();
    }
    static boolean clear(Player owner,NPC self,WorldTile tile,int size){
        if(tile.getX()<0||tile.getY()<0||tile.getX()+size>16384||tile.getY()+size>16384
                ||overlap(tile,size,owner,owner.getSize())||!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY(),size))return false;
        for(NPC other:World.getNPCs())if(other!=self&&!other.hasFinished()&&!other.isDead()&&(overlap(tile,size,other,other.getSize())||other.getNextWorldTile()!=null&&overlap(tile,size,other.getNextWorldTile(),other.getSize())))return false;
        for(Player other:World.getPlayers())if(other!=owner&&!other.hasFinished()&&other.isActive()&&(overlap(tile,size,other,other.getSize())||other.getNextWorldTile()!=null&&overlap(tile,size,other.getNextWorldTile(),other.getSize())))return false;
        return true;
    }
    static WorldTile find(Player owner,NPC self,int size){
        List<int[]> candidates=new ArrayList<>();
        for(int x=-5;x<=5;x++)for(int y=-5;y<=5;y++)if(x!=0||y!=0)candidates.add(new int[]{x,y});
        Collections.sort(candidates,(a,b)->{int d=Math.abs(a[0])+Math.abs(a[1])-Math.abs(b[0])-Math.abs(b[1]);
            return d!=0?d:a[0]!=b[0]?a[0]-b[0]:a[1]-b[1];});
        for(int[] offset:candidates){WorldTile tile=new WorldTile(owner.getX()+offset[0],owner.getY()+offset[1],owner.getPlane());if(clear(owner,self,tile,size))return tile;}
        return null;
    }
    private Native950ConjureFormation(){}
}
