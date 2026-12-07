package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
/** Source geometry from 950 instance structs; all Heart encounters are on plane one. */
final class Native950HeartRoom {
 static final Native950HeartRoom[] ALL={
  new Native950HeartRoom(0,"vindicta-gorvek","Vindicta & Gorvek",22459,Skills.ATTACK,33236,33243,3072,6848,101909,3116,6899,101910,3111,6895,3113,6897,3110,6894,3117,6902,3101,6877,3088,6865,3111,6895),
  new Native950HeartRoom(1,"helwyr","Helwyr",22438,Skills.MAGIC,33239,33241,3264,6848,101897,3271,6902,101898,3279,6895,3278,6897,3281,6894,3271,6903,3292,6881,3280,6873,3303,6895),
  new Native950HeartRoom(2,"twin-furies","Twin Furies",22453,Skills.RANGE,33237,33240,3072,7040,101906,3126,7047,101907,3113,7060,3115,7060,3112,7061,3132,7043,3099,7076,3094,7062,3112,7080),
  new Native950HeartRoom(3,"gregorovic","Gregorovic",22442,Skills.PRAYER,33238,33242,3264,7040,101901,3278,7052,101902,3287,7063,3286,7062,3289,7065,3277,7053,3299,7075,3288,7064,3311,7087)};
 final int faction,id,skill,normalStruct,hardStruct,baseX,baseY,threshold,barrier,minX,minY,maxX,maxY;
 final String key,name;final WorldTile thresholdTile,barrierTile,lobby,entry,grave,home;final Native950BossAreas.Area arena;
 Native950HeartRoom(int f,String k,String n,int id,int skill,int ns,int hs,int bx,int by,int threshold,int tx,int ty,int barrier,int dx,int dy,int lx,int ly,int ex,int ey,int gx,int gy,int hx,int hy,int minX,int minY,int maxX,int maxY){
  faction=f;key=k;name=n;this.id=id;this.skill=skill;normalStruct=ns;hardStruct=hs;baseX=bx;baseY=by;this.threshold=threshold;this.barrier=barrier;
  thresholdTile=tile(tx,ty);barrierTile=tile(dx,dy);lobby=tile(lx,ly);entry=tile(ex,ey);grave=tile(gx,gy);home=tile(hx,hy);this.minX=minX;this.minY=minY;this.maxX=maxX;this.maxY=maxY;
  arena=Native950BossAreas.union(Native950BossAreas.rect(minX,minY,maxX,maxY,1),Native950BossAreas.rect(ex,ey,ex,ey,1));
 }
 static WorldTile tile(int x,int y){return new WorldTile(x,y,1);}
}
