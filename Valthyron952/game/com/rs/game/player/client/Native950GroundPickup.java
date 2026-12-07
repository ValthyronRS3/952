package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.route.Flags;
import java.util.List;

/** Owner-thread transfer between the original Region floor list and Player inventory. */
final class Native950GroundPickup {
    private Native950GroundPickup() { }
    private static boolean mayTakeOwner(Player player,FloorItem item) {
        if(!item.hasOwner() || player.getUsername().equalsIgnoreCase(item.getOwner()) || player.isOwner())return true;
        if(item.getAttributes()!=null)return false;
        if(player.isGroupIronman()) {
            Player owner=World.getPlayer(item.getOwner());
            return owner!=null && player.canGimInteractWith(owner);
        }
        return !(player.isIronMan() || player.isHCIronMan() || player.isNoviceIronMan()
                || player.isExpertIronMan() || player.isIntermediateIronMan() || player.isKingOfTheSkillGameMode());
    }
    static Native950Containers.Result take(Player player,Native950Containers containers,FloorItem item) {
        if(item==null)return Native950Containers.Result.STALE;
        return take(player,containers,item,World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe());
    }
    static Native950Containers.Result take(Player player,Native950Containers containers,FloorItem item,List<FloorItem> pile) {
        return take(player,containers,item,pile,-1);
    }
    /** QUICKWINS area loot: visible, owner-takeable and on this plane (no pickup legality beyond the ordinary Take). */
    static boolean mayTake(Player player,FloorItem item) {
        return item!=null && item.isNative950() && player!=null && Native950GroundItemsView.visibleTo(player,item) && mayTakeOwner(player,item)
                && item.getTile().getPlane()==player.getPlane();
    }
    /** QUICKWINS area loot: the ordinary Take with the adjacency rule replaced by the 15x15 area-loot grid. */
    static Native950Containers.Result takeInArea(Player player,Native950Containers containers,FloorItem item,int radius) {
        if(item==null)return Native950Containers.Result.STALE;
        return take(player,containers,item,World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe(),radius);
    }
    private static Native950Containers.Result take(Player player,Native950Containers containers,FloorItem item,List<FloorItem> pile,int areaRadius) {
        if(item!=null&&Native950DgHunter.tier(item.getId())>=0)return Native950DgHunter.pickup(player,containers,item,pile,areaRadius);
        if(item==null || !item.isNative950() || player==null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead()
                || player.isLocked() || player.isNative950ForceMovementActive() || player.getNextWorldTile()!=null
                || Boolean.TRUE.equals(player.getTemporaryAttributtes().get("teleporting"))
                || (areaRadius<0 ? !reaches(player.getX(),player.getY(),player.getPlane(),item.getTile())
                        : item.getTile().getPlane()!=player.getPlane() || Math.abs(item.getTile().getX()-player.getX())>areaRadius
                                || Math.abs(item.getTile().getY()-player.getY())>areaRadius)
                || !Native950GroundItemsView.visibleTo(player,item)
                || !mayTakeOwner(player,item) || !player.getControlerManager().canTakeItem(item)
                || !Native950QuestHooks.canTake(player,item) // QUESTS100: a quest module may refuse this Take (it says why)
                || !player.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount())
                || !pile.stream().anyMatch(candidate -> candidate==item))return Native950Containers.Result.STALE;
        Native950Containers.Result result=Native950DgJournals.take(player,containers,item);
        if(result==null)result=Native950CraftingMeasure.pickup(player,containers,item);
        if(result==null)result=Native950CraftingGemBags.pickup(player,item);
        if(result==null)result=Native950HerbloreBag.pickup(player,item);
        if(result==null)result=containers.receiveGroundItem(item);
        if(result.moved>0) {
            // No other world action runs between inventory commit and this identity removal.
            // Session ground views publish the resulting delta; WorldTasks expiry sees the same list.
            pile.removeIf(candidate -> candidate==item);
            Native950RuneMetrics.pickup(player,item.getId(),result.moved);
            Native950QuestHooks.taken(player,item); // QUESTS100: the Take committed
            Native950DivinationPorter.pickedUp(player,item.getId(),result.moved); // SKILLS11P2 divination: sign of the porter "Other" items
        }
        return result;
    }
    /**
     * True for a tile whose collision is known and that a character cannot stand on (a table, crate,
     * drawers, counter or blocking floor decoration). World item spawns sit on such tiles (the Lumbridge
     * bronze dagger on Sigmund's drawers, the mill's empty pot on its table); they are taken from one
     * step away. A tile with no collision map at all (-1) is not adjacent-only: nothing can route there.
     */
    static boolean adjacentOnly(WorldTile tile) {
        int mask=World.getMask(tile.getPlane(),tile.getX(),tile.getY());
        return mask!=-1 && (mask & (Flags.FLOOR_BLOCKSWALK|Flags.FLOORDECO_BLOCKSWALK|Flags.OBJ))!=0;
    }
    /** Largest footprint the scenery search walks back to find; no decoded 950 scenery slot object is wider. */
    static final int MAX_OBJECT_SIZE=8;
    /**
     * The reach rule shared by the Take route and the pickup transaction: the exact tile, or, only for an
     * adjacent-only tile, one step away with no wall or corner between the two tiles, or - when the item
     * stands on a single piece of scenery wider than that - any tile touching that scenery
     * ({@link #reachesScenery}). Ordinary floor keeps the exact-tile rule, so drops and loot are unchanged.
     */
    static boolean reaches(int x,int y,int plane,WorldTile tile) {
        if(tile==null)return false;
        if(tile.getPlane()==plane && tile.getX()==x && tile.getY()==y)return true;
        if(tile.getPlane()!=plane || !adjacentOnly(tile))return false;
        int dx=tile.getX()-x,dy=tile.getY()-y;
        if(Math.abs(dx)<=1 && Math.abs(dy)<=1)return edgeClear(plane,x,y,dx,dy);
        return reachesScenery(x,y,plane,tile);
    }
    /**
     * The one decoded scenery object an unwalkable item tile stands on, or null. An object's own tile is
     * its south-west corner, so anchors are searched from the item's tile back through
     * {@link #MAX_OBJECT_SIZE} tiles; only the floor slot (types 9-21) counts, because that is the family
     * whose footprint a character walks around - a wall or a floor decoration is not something an item
     * stands on top of - and only a definition that actually clips.
     */
    static WorldObject standsOn(WorldTile tile) {
        for(int ox=tile.getX();ox>tile.getX()-MAX_OBJECT_SIZE;ox--)
            for(int oy=tile.getY();oy>tile.getY()-MAX_OBJECT_SIZE;oy--) {
                WorldObject object=World.getObjectWithSlot(new WorldTile(ox,oy,tile.getPlane()),Region.OBJECT_SLOT_FLOOR);
                if(object==null || object.getX()!=ox || object.getY()!=oy)continue;
                ObjectDefinitions definitions=object.getDefinitions();
                if(definitions==null || definitions.getClipType()==0)continue;
                boolean turned=object.getRotation()==1 || object.getRotation()==3;
                int sizeX=turned?definitions.getSizeY():definitions.getSizeX(),sizeY=turned?definitions.getSizeX():definitions.getSizeY();
                if(tile.getX()<ox+sizeX && tile.getY()<oy+sizeY)return object;
            }
        return null;
    }
    /**
     * True when the character stands on a tile touching the scenery the item stands on. The wiki's own
     * Wine of Zamorak update history records that the respawn trap "only worked on the exact spot where
     * the wine respawns, the other side of the table did not cause you to be hurt", so a spawn on a table,
     * counter or crate is taken from any side of that piece of scenery and not only from one step away.
     * The wall test is unchanged: no wall or corner may stand between the character and the scenery.
     */
    static boolean reachesScenery(int x,int y,int plane,WorldTile tile) {
        WorldObject object=standsOn(tile);
        if(object==null)return false;
        ObjectDefinitions definitions=object.getDefinitions();
        boolean turned=object.getRotation()==1 || object.getRotation()==3;
        int sizeX=turned?definitions.getSizeY():definitions.getSizeX(),sizeY=turned?definitions.getSizeX():definitions.getSizeY();
        int x0=object.getX(),y0=object.getY(),x1=x0+sizeX-1,y1=y0+sizeY-1;
        if(x>=x0 && x<=x1 && y>=y0 && y<=y1)return false;      // inside the footprint: nothing stands there
        if(x<x0-1 || x>x1+1 || y<y0-1 || y>y1+1)return false;  // not touching it
        int nearX=Math.min(Math.max(x,x0),x1),nearY=Math.min(Math.max(y,y0),y1);
        return edgeClear(plane,x,y,Integer.signum(nearX-x),Integer.signum(nearY-y));
    }
    /**
     * World.checkWalkStep's size-1 wall and corner tests with every walk-blocking bit ignored: the item's
     * tile (and, on a diagonal, the two table tiles the reach passes between - the mill's empty pot sits in
     * the middle of a three-tile table) may be solid, but no wall may stand between the character and the item.
     */
    static boolean edgeClear(int plane,int x,int y,int dx,int dy) {
        int dest=World.getMask(plane,x+dx,y+dy);
        int wx=dx<0?Flags.WALLOBJ_EAST:Flags.WALLOBJ_WEST;   // on a tile west/east of the character, the wall facing it
        int wy=dy<0?Flags.WALLOBJ_NORTH:Flags.WALLOBJ_SOUTH; // on a tile south/north of the character, the wall facing it
        if(dy==0)return (dest&wx)==0;
        if(dx==0)return (dest&wy)==0;
        int corner=dx<0?(dy<0?Flags.CORNEROBJ_NORTHEAST:Flags.CORNEROBJ_SOUTHEAST):(dy<0?Flags.CORNEROBJ_NORTHWEST:Flags.CORNEROBJ_SOUTHWEST);
        int beside=World.getMask(plane,x+dx,y),above=World.getMask(plane,x,y+dy);
        int besideToDest=dy<0?Flags.WALLOBJ_SOUTH:Flags.WALLOBJ_NORTH,aboveToDest=dx<0?Flags.WALLOBJ_WEST:Flags.WALLOBJ_EAST;
        return (dest&(wx|wy|corner))==0 && (beside&(wx|besideToDest))==0 && (above&(wy|aboveToDest))==0;
    }
}
