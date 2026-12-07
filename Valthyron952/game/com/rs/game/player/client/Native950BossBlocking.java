package com.rs.game.player.client;
import com.rs.game.Entity;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.route.Flags;import java.util.*;
/** Explicit live boss footprints layered over route buffers; cached map collision is never changed. */
public final class Native950BossBlocking {
 private static final Set<NPC> BLOCKERS=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());
 private Native950BossBlocking(){}
 static synchronized void set(NPC n,boolean on){if(on)BLOCKERS.add(n);else BLOCKERS.remove(n);}
 private static synchronized List<NPC> snapshot(){return new ArrayList<NPC>(BLOCKERS);}
 private static boolean active(NPC n){Native950BossFight f=Native950BossCombat.fight(n);return f!=null&&!n.isDead()&&!n.hasFinished()&&!f.hidden();}
 private static boolean intersects(int x,int y,int size,NPC n){return x<n.getX()+n.getSize()&&x+size>n.getX()&&y<n.getY()+n.getSize()&&y+size>n.getY();}
 /** The actor already underneath a newly moved boss may leave its body. */
 public static boolean canStep(Entity actor,int fromX,int fromY,int toX,int toY){if(!(actor instanceof Player)||!((Player)actor).isNative950())return true;for(NPC n:snapshot())if(active(n)&&n.getPlane()==actor.getPlane()&&!intersects(fromX,fromY,actor.getSize(),n)&&intersects(toX,toY,actor.getSize(),n))return false;return true;}
 /** Called after the route finder has copied static masks; the next request starts from fresh masks. */
 public static void overlay(int[][] clip,int plane,int baseX,int baseY,int originX,int originY,int size){for(NPC n:snapshot()){if(!active(n)||n.getPlane()!=plane||intersects(originX,originY,size,n))continue;for(int x=Math.max(0,n.getX()-baseX);x<Math.min(clip.length,n.getX()+n.getSize()-baseX);x++)for(int y=Math.max(0,n.getY()-baseY);y<Math.min(clip[x].length,n.getY()+n.getSize()-baseY);y++)clip[x][y]|=Flags.OBJ;}}
}
