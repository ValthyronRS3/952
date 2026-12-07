package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import java.util.List;

/** Converts the native preview's centre coordinate to the saved southwest anchor.
 * WIN64 950 0x1403a9a90 derives the inclusive object bounds; 0x1403aa870 subtracts
 * min + ceil((max-min)/2) from every object before adding the coordinate sent by
 * opcode128. Rooms include offset floor meshes and multi-tile doorways, so derive
 * their bounds from the same geometry that is sent to the client.
 */
final class Native950HousingPlacement {
    private Native950HousingPlacement() { }

    static int[] roomOffset(int kind,int style,boolean stairs,int rotation){
        List<WorldObject> objects=Native950HousingScene.roomObjects(
            new Native950HousingState.Room(1,kind,0,0,0,rotation,0,stairs,new int[4]),style);
        int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,maxY=Integer.MIN_VALUE;
        for(WorldObject object:objects){
            ObjectDefinitions def=object.getDefinitions();
            int width=(object.getRotation()&1)==0?def.sizeX:def.sizeY;
            int height=(object.getRotation()&1)==0?def.sizeY:def.sizeX;
            minX=Math.min(minX,object.getX());minY=Math.min(minY,object.getY());
            maxX=Math.max(maxX,object.getX()+width-1);maxY=Math.max(maxY,object.getY()+height-1);
        }
        if(objects.isEmpty())throw new IllegalArgumentException("Empty room preview");
        return new int[]{minX+(maxX-minX+1)/2,minY+(maxY-minY+1)/2};
    }

    static int[] furnitureOffset(Native950HousingCatalog.Furniture furniture,int rotation){
        // Wall decorations follow the client's wall snapping path, which reports the wall tile.
        if(furniture.wallDecoration)return new int[]{0,0};
        return new int[]{furniture.width(rotation)/2,furniture.height(rotation)/2};
    }
}
