package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * The Crafting Guild's two guild doors (RS3 wiki "Guild door", id 133375 at 2935,3292 - the entrance - and 2938,3272 -
 * towards the cow pen): "They close automatically behind the player, and cannot be used if the player has less than
 * 40 Crafting." The generic door handler would swing them open for everybody, so they are claimed here and the player
 * alone is moved through. Lines from Transcript:Guild door. Crafting wiki pass, 26 Sep 2026.
 */
public final class Native950CraftingGuild {
    private Native950CraftingGuild(){}

    static final int GUILD_DOOR=133375,LEVEL=40;
    static final String REFUSAL="Sorry, only experienced crafters are allowed in here. You must be level 40 or above to enter.";
    static final String WELCOME="Welcome to the Guild of Master Craftsmen.";
    /** {door x, door y, rotation, inside x, inside y, outside x, outside y, axis (0 x, 1 y), last inside coordinate}. */
    static final int[][] DOORS={{2935,3292,3,2935,3291,2935,3292,1,3291},{2938,3272,0,2937,3272,2938,3272,0,2937}};

    private static int[] door(WorldObject o){
        if(o==null||o.getId()!=GUILD_DOOR||o.getType()!=0||o.getPlane()!=0)return null;
        for(int[] d:DOORS)if(o.getX()==d[0]&&o.getY()==d[1]&&o.getRotation()==d[2])return d;
        return null;
    }
    public static boolean handlesObject(WorldObject o,int option){return option==1&&door(o)!=null;}

    /** Moves the player to the other side; entering needs Crafting 40, leaving never does. */
    public static boolean useObject(Player p,WorldObject o,int option){
        int[] d=door(o);
        if(d==null||option!=1||!Native950Production.Recipe.ready(p)||!Native950Mining.current(o))return false;
        WorldTile inside=new WorldTile(d[3],d[4],0),outside=new WorldTile(d[5],d[6],0);
        boolean entering=(d[7]==0?p.getX():p.getY())>d[8];
        if(!p.matches(inside)&&!p.matches(outside)&&!Native950Mining.inReach(p,o))return false;
        if(entering&&p.getSkills().getLevel(Skills.CRAFTING)<LEVEL){p.sendMessage("Master Crafter: "+REFUSAL);return false;}
        WorldTile to=entering?inside:outside;
        World.getRegion(to.getRegionId(),true);
        if(!World.isFloorFree(0,to.getX(),to.getY(),1))return false;
        p.useStairs(-1,to,0,1);
        if(entering){p.sendMessage("Master Crafter: "+WELCOME);Native950LeaguesGlobal.craftingGuild(p);}
        return true;
    }
}
