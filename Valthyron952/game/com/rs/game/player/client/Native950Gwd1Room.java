package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Skills;

/** Cache geometry and current wiki identities for the four God Wars Dungeon armies. */
final class Native950Gwd1Room {
    static final Native950Gwd1Room[] ALL={
        new Native950Gwd1Room(0,"general-graardor","General Graardor",6260,17098,Skills.STRENGTH,26425,2862,5357,2863,5357,2861,5357,26289,2869,5372,15307,19586,2840,5336,56,
            new int[]{2864,5353,2876,5371},new int[][]{{6260,2872,5358},{6261,2866,5358},{6263,2870,5354},{6265,2868,5362}}),
        new Native950Gwd1Room(1,"commander-zilyana","Commander Zilyana",6247,17084,Skills.AGILITY,26427,2923,5257,2923,5256,2923,5259,26287,2922,5241,19427,19594,2896,5232,48,
            new int[]{2915,5243,2931,5256},new int[][]{{6247,2922,5249},{6248,2927,5248},{6250,2919,5248},{6252,2926,5253}}),
        new Native950Gwd1Room(2,"kree-arra","Kree'arra",6222,17095,Skills.RANGE,26426,2835,5294,2835,5295,2828,5291,26288,2818,5301,19429,19588,2808,5272,56,
            new int[]{2820,5296,2838,5308},new int[][]{{6222,2832,5302},{6223,2837,5303},{6225,2828,5299},{6227,2833,5297}}),
        new Native950Gwd1Room(3,"kril-tsutsaroth","K'ril Tsutsaroth",6203,17093,Skills.HITPOINTS,26428,2925,5333,2925,5332,2925,5336,26286,2937,5322,19428,19587,2904,5312,40,
            new int[]{2918,5318,2936,5331},new int[][]{{6203,2921,5322},{6204,2919,5327},{6206,2932,5328},{6208,2921,5319}})
    };
    final int faction,id,hard,skill,door,altar,normalStruct,hardStruct,baseX,baseY,copySize;
    final String key,name;final WorldTile doorTile,entry,lobby,altarTile;final int[][] spawns;final Native950BossAreas.Area area;
    Native950Gwd1Room(int faction,String key,String name,int id,int hard,int skill,int door,int dx,int dy,int ex,int ey,int lx,int ly,int altar,int ax,int ay,int normalStruct,int hardStruct,int baseX,int baseY,int copySize,int[] bounds,int[][] spawns){
        this.faction=faction;this.key=key;this.name=name;this.id=id;this.hard=hard;this.skill=skill;this.door=door;this.altar=altar;this.normalStruct=normalStruct;this.hardStruct=hardStruct;this.baseX=baseX;this.baseY=baseY;this.copySize=copySize;this.spawns=spawns;
        doorTile=tile(dx,dy);entry=tile(ex,ey);lobby=tile(lx,ly);altarTile=tile(ax,ay);area=Native950BossAreas.union(Native950BossAreas.rect(bounds[0],bounds[1],bounds[2],bounds[3],0),Native950BossAreas.rect(ex,ey,ex,ey,0));
    }
    static WorldTile tile(int x,int y){return new WorldTile(x,y,0);}
    static Native950Gwd1Room byKey(String key){for(Native950Gwd1Room r:ALL)if(r.key.equals(key))return r;return null;}
}
