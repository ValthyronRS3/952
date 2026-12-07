package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/** Native 950 housing scene: current DB geometry on a 48x48 plot in the authored coastal landscape.
 * Legacy House/DynamicRegion decoding is never invoked. A prepared region validates collision
 * before the service commits furniture custody or room costs. Owner and guests share one scene.
 * Wall/floor material variants beyond the default need a separate cosmetic binding audit;
 * floor meshes and all room shapes are taken directly from the current DB369/enum records.
 */
public final class Native950HousingScene {
    public static final String TEMPLATE="player-owned-house-2026";
    public static final int SIZE=48;
    // The paired cache's complete island, including the mountain north of the plots and
    // an ocean border on all four sides. Copying only the buildable grass cuts off that scenery.
    public static final int SOURCE_X=3904,SOURCE_Y=1984,SCENE_SIZE=320;
    public static final int PLOT_OFFSET_X=152,PLOT_OFFSET_Y=200;
    // Preserve each source plane and height field, then replace only the north plot's scenery.
    public static final int GRASS_CHUNK_X=507,GRASS_CHUNK_Y=273;
    private static final int WALL=137476;
    /** Doorway/window/wall and staircase multi-locs (varp12914: 0 normal, 1 the white build-mode hotspot). */
    public static final int DOORWAY=138985,WINDOW=138991,SOLID=138988,STAIRS_BOTTOM=138994,STAIRS_MIDDLE=138997,STAIRS_TOP=139000,BUILD_VARP=12914;
    private static final Set<Integer> MULTI=new HashSet<Integer>(Arrays.asList(DOORWAY,WINDOW,SOLID,STAIRS_BOTTOM,STAIRS_MIDDLE,STAIRS_TOP));
    private Native950HousingScene() { }
    public static final class Prepared {
        final Native950Instances.Prepared scene;
        final Native950HousingState state;
        final Native950Homesteads.Live estate;final Map<String,Native950HousingState> houses;
        public WorldTile entryTile(){return scene.entryTile();}
        public void validate(Player player){scene.validate(player);if(estate!=null)Native950Homesteads.validateEdit(player,this);}
        Prepared(Native950Instances.Prepared scene,Native950HousingState state){this(scene,state,null,null);}
        Prepared(Native950Instances.Prepared scene,Native950HousingState state,Native950Homesteads.Live estate,Map<String,Native950HousingState> houses){this.scene=scene;this.state=state;this.estate=estate;this.houses=houses;}
    }
    public static Native950Instances.Instance instance(Player p){Native950Instances.Instance i=Native950Instances.of(p);return i!=null&&!i.released()&&(TEMPLATE.equals(i.template().name)||Native950Homesteads.TEMPLATE.equals(i.template().name))?i:null;}
    public static boolean inside(Player p){Native950Instances.Instance i=instance(p);return i!=null&&(i.containsTile(p)||i.containsTile(p.getNextWorldTile()));}
    public static boolean isInside(Player p){return inside(p);}
    public static Player owner(Player p){if(Native950Homesteads.inside(p))return Native950Homesteads.owner(p);Native950Instances.Instance i=instance(p);if(i==null)return null;for(Player v:i.players())if(i.isOwner(v))return v;return null;}
    public static int baseX(Player p){if(Native950Homesteads.inside(p))return Native950Homesteads.baseX(p);Native950Instances.Instance i=instance(p);return i==null?-1:(i.regionId()>>8)*64+PLOT_OFFSET_X;}
    public static int baseY(Player p){if(Native950Homesteads.inside(p))return Native950Homesteads.baseY(p);Native950Instances.Instance i=instance(p);return i==null?-1:(i.regionId()&255)*64+PLOT_OFFSET_Y;}
    public static int localX(Player p){return p.getX()-baseX(p);}
    public static int localY(Player p){return p.getY()-baseY(p);}
    public static WorldTile returnTile(Player p){Native950Instances.Instance i=instance(p);return i==null?null:i.returnTile(p);}
    public static Prepared prepare(final Player owner,final Native950HousingState state){
        if(owner==null||state==null||!state.owned)throw new IllegalArgumentException("An owned house is required");
        if(Native950Homesteads.inside(owner))return Native950Homesteads.prepareEdit(owner,state);
        Native950Instances.Instance prior=Native950Instances.of(owner);
        if(prior!=null&&(instance(owner)!=prior||!prior.isOwner(owner)))throw new IllegalStateException("Leave the other instance before entering a house");
        Native950HousingCatalog.verifyCacheBindings();
        final List<WorldObject> objects=objects(state);
        final boolean[][][] floor=footprints(state);
        List<Native950Instances.Copy> copies=new ArrayList<Native950Instances.Copy>();
        for(int z=0;z<4;z++)copies.add(Native950Instances.Copy.dungeon(SOURCE_X/8,SOURCE_Y/8,SCENE_SIZE/8,SCENE_SIZE/8,z,0,0,z,0));
        IllegalStateException blockedPortal=null;
        for(boolean portal:new boolean[]{true,false}){
            int[] entry=entry(state,objects,floor,portal);
            Native950Instances.Template template=Native950Instances.Template.local(TEMPLATE,new WorldTile(entry[0]+PLOT_OFFSET_X,entry[1]+PLOT_OFFSET_Y,entry[2]),copies.toArray(new Native950Instances.Copy[0]));
            try{
                final int[] anchor={-1,-1};
                Native950Instances.Prepared scene=Native950Instances.prepare(owner,template,region->{
                    // Preparation visits the southwest map square first. Every following square
                    // shares that plot origin, so rooms crossing a square edge stay contiguous.
                    if(anchor[0]<0){anchor[0]=region.getBaseChunkX()*8;anchor[1]=region.getBaseChunkY()*8;}
                    for(int z=1;z<4;z++)for(int x=0;x<64;x++){
                        Arrays.fill(region.forceGetRegionMap().getMasks()[z][x],-1);
                        Arrays.fill(region.forceGetRegionMapClipedOnly().getMasks()[z][x],-1);
                    }
                    decoratePlot(region,anchor[0]+PLOT_OFFSET_X,anchor[1]+PLOT_OFFSET_Y,state,true);
                    // Region's legacy wall clipper only handles an anchor. Modern closed doorways and
                    // garden walls can cover several tiles; regenerate each additional wall segment.
                    for(WorldObject placed:region.getSpawnedObjects())extendWallCollision(region,placed);
                });
                return new Prepared(scene,state);
            }catch(IllegalStateException blocked){
                // A portal-side tile that the prepared collision still blocks falls back to open ground.
                if(!portal||!String.valueOf(blocked.getMessage()).contains("entry is blocked"))throw blocked;blockedPortal=blocked;
            }
        }
        throw blockedPortal;
    }
    public static Native950Instances.Instance install(Player owner,Prepared prepared){
        if(prepared==null)throw new IllegalArgumentException("Prepared house required");
        prepared.validate(owner);Native950Instances.Instance i=Native950Instances.install(owner,prepared.scene);
        if(prepared.estate!=null)Native950Homesteads.installed(prepared);else syncAlfred(i,prepared.state);return i;
    }
    public static Native950Instances.Instance enter(Player owner,Native950HousingState state){return install(owner,prepare(owner,state));}
    public static void refresh(Player owner,Native950HousingState state){install(owner,prepare(owner,state));}
    public static boolean visit(Player guest,Player owner){Native950Instances.Instance i=instance(owner);return i!=null&&i.isOwner(owner)&&Native950Instances.join(guest,i);}

    /** Overlay one plot across any number of prepared region squares. No packet or live-world mutation. */
    static void decoratePlot(Native950InstanceRegion region,int bx,int by,Native950HousingState state,boolean clear){
        boolean[][][] footprint=footprints(state);int rx=region.getBaseChunkX()*8,ry=region.getBaseChunkY()*8;
        if(bx+SIZE<=rx||by+SIZE<=ry||bx>=rx+64||by>=ry+64)return;
        if(clear&&region.getAllObjects()!=null)for(WorldObject o:new ArrayList<WorldObject>(region.getAllObjects()))if(o.getX()>=bx&&o.getX()<bx+SIZE&&o.getY()>=by&&o.getY()<by+SIZE)region.removeObject((Player)null,o,o.getPlane(),o.getXInRegion(),o.getYInRegion());
        for(int z=0;z<4;z++)for(int x=Math.max(bx,rx);x<Math.min(bx+SIZE,rx+64);x++)for(int y=Math.max(by,ry);y<Math.min(by+SIZE,ry+64);y++){
            int mask=z==0||z<3&&footprint[z][x-bx][y-by]?0:-1;
            region.forceGetRegionMap().getMasks()[z][x-rx][y-ry]=mask;region.forceGetRegionMapClipedOnly().getMasks()[z][x-rx][y-ry]=mask;
        }
        for(WorldObject o:objects(state)){int x=bx+o.getX(),y=by+o.getY();if(x<rx||x>=rx+64||y<ry||y>=ry+64)continue;
            WorldObject placed=new WorldObject(o.getId(),o.getType(),o.getRotation(),x,y,o.getPlane());region.spawnPreparedReplacement(placed);
        }
    }
    static void extendWallCollision(Native950InstanceRegion region,WorldObject o){
        if(o.getType()>3)return;ObjectDefinitions d=o.getDefinitions();if(d.clipType==0)return;
        int width=(o.getRotation()&1)==0?d.sizeX:d.sizeY,height=(o.getRotation()&1)==0?d.sizeY:d.sizeX;
        for(int dx=0;dx<width;dx++)for(int dy=0;dy<height;dy++){
            if(dx==0&&dy==0)continue;int x=o.getXInRegion()+dx,y=o.getYInRegion()+dy;

            if(!d.ignoreClipOnAlternativeRoute)region.forceGetRegionMap().addWall(o.getPlane(),x,y,o.getType(),o.getRotation(),d.projectileClip,true);
            if(d.projectileClip)region.forceGetRegionMapClipedOnly().addWall(o.getPlane(),x,y,o.getType(),o.getRotation(),true,!d.ignoreClipOnAlternativeRoute);
        }
    }
    private static void syncAlfred(Native950Instances.Instance i,Native950HousingState state){
        boolean needed=state.tutorialStage>=2&&state.tutorialStage<=10;
        NPC existing=null;for(NPC npc:i.npcs())if(npc.getId()==22768||npc.getId()==14862){existing=npc;break;}
        if(!needed){if(existing!=null)i.remove(existing);return;}
        if(existing!=null&&!existing.hasFinished())return;
        NPCDefinitions d=NPCDefinitions.getNPCDefinitions(22768);
        if(d==null||d.name==null||!d.name.toLowerCase(java.util.Locale.ROOT).contains("alfred"))return;
        WorldTile entry=i.entryTile();int ex=entry.getX()-(i.regionId()>>8)*64,ey=entry.getY()-(i.regionId()&255)*64;
        for(int n=1;n<=8;n++){int x=Math.min(PLOT_OFFSET_X+SIZE-1,ex+n),z=entry.getPlane();WorldTile t=i.localTile(x,ey,z);
            if(World.isFloorFree(z,t.getX(),t.getY())){i.spawnLocal(22768,x,ey,z);return;}}
    }
    private static boolean[][][] footprints(Native950HousingState state){
        boolean[][][] floor=new boolean[3][SIZE][SIZE];
        for(Native950HousingState.Room r:state.rooms()){
            Native950HousingCatalog.Room def=requireRoom(r.kind);
            for(int x=0;x<def.size;x++)for(int y=0;y<def.size;y++)if(def.contains(x,y,r.rotation)){
                int px=r.x+x,py=r.y+y;if(px<0||py<0||px>=SIZE||py>=SIZE)throw new IllegalArgumentException("Room extends outside the plot");
                floor[r.z][px][py]=true;
            }
        }
        return floor;
    }
    /** Arrival tile {x,y,plane}: beside the placed house portal when there is one (wiki House portal (wood): players
     * land north or south of it depending on its rotation), otherwise the historical open-ground search. */
    static int[] entry(Native950HousingState state,List<WorldObject> objects,boolean[][][] floor,boolean portal){
        boolean[][][] blocked=new boolean[3][SIZE][SIZE];
        for(WorldObject o:objects){if(o.getPlane()<0||o.getPlane()>2||o.getType()<9||o.getType()>11)continue;ObjectDefinitions d=o.getDefinitions();
            if(d.clipType==0)continue;int w=(o.getRotation()&1)==0?d.sizeX:d.sizeY,h=(o.getRotation()&1)==0?d.sizeY:d.sizeX;
            for(int dx=0;dx<w;dx++)for(int dy=0;dy<h;dy++){int x=o.getX()+dx,y=o.getY()+dy;if(x>=0&&y>=0&&x<SIZE&&y<SIZE)blocked[o.getPlane()][x][y]=true;}}
        if(portal)for(int[] t:Native950HousingPortals.houseArrivals(state)){int x=t[0],y=t[1],z=t[2];
            if(x>=1&&y>=1&&x<SIZE-1&&y<SIZE-1&&z>=0&&z<3&&!blocked[z][x][y]&&(z==0||floor[z][x][y]))return new int[]{x,y,z};}
        if(!blocked[0][24][18]&&!floor[0][24][18])return new int[]{24,18,0};
        for(int pass=0;pass<2;pass++)for(int y=1;y<SIZE-1;y++)for(int x=1;x<SIZE-1;x++)if(!blocked[0][x][y]&&(pass==1||!floor[0][x][y]))return new int[]{x,y,0};
        throw new IllegalArgumentException("The house needs a clear arrival tile");
    }
    /** Objects are plot-local, suitable both for native scene publication and ghost previews. */
    public static List<WorldObject> objects(Native950HousingState state){
        List<WorldObject> result=new ArrayList<WorldObject>();
        for(Native950HousingState.Room r:state.rooms())result.addAll(roomObjects(state,r,state.style));
        for(Native950HousingState.Furniture f:state.furniture()){
            Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);
            if(d==null)throw new IllegalArgumentException("Unknown housing furniture "+f.itemId);
            if(f.x+d.width(f.rotation)>SIZE||f.y+d.height(f.rotation)>SIZE)throw new IllegalArgumentException("Furniture extends outside the plot");
            result.add(object(Native950HousingBurners.objectId(state,f),d.shape,f.rotation,f.x,f.y,f.z));
        }
        return result;
    }
    public static List<WorldObject> previewRoom(Player p,int kind,boolean stairs){
        Player owner=owner(p);Native950HousingState state=Native950HousingState.get(owner==null?p:owner);
        return roomObjects(new Native950HousingState.Room(1,kind,0,0,0,0,0,stairs,new int[4]),state.style);
    }
    public static List<WorldObject> roomObjects(Native950HousingState.Room room,int style){return roomObjects(null,room,style);}
    /** The room directly below whose staircase rises into this room, or null. */
    public static Native950HousingState.Room stairsBelow(Native950HousingState s,Native950HousingState.Room r){
        if(s==null||r.z==0)return null;for(Native950HousingState.Room b:s.rooms())if(b.z==r.z-1&&b.stairs&&b.x==r.x&&b.y==r.y&&b.kind==r.kind&&b.rotation==r.rotation)return b;return null;
    }
    static List<WorldObject> roomObjects(Native950HousingState state,Native950HousingState.Room room,int style){
        Native950HousingCatalog.Room def=requireRoom(room.kind);
        List<WorldObject> result=new ArrayList<WorldObject>();
        // DB369 column16 is a whole-room FLOOR mesh, not a roof. Shape22 also contains
        // vertical half-walls (137494), so shape alone cannot identify a floor. The first
        // enum supplies the solid floor; the second has the 2x2 central opening (OB3 mesh
        // 145076 leaves the centre uncovered) that a staircase from the room BELOW rises through.
        if(def.floorModels.length!=4)throw new IllegalArgumentException("Missing room floor binding");
        boolean down=stairsBelow(state,room)!=null,up=room.stairs;
        Object floor=RS3ClientScriptMap.getMap(def.floorModels[down?1:0]).getValues().get((long)room.floorStyle);
        if(!(floor instanceof Integer))throw new IllegalArgumentException("Unknown floor style "+room.floorStyle);
        add(result,room,def,(Integer)floor,22,0,def.floorModels[2],def.floorModels[3],room.z);
        Set<String> doorway=new HashSet<String>();
        for(int n=0;n<def.doorways.length;n+=6){int[] d=def.doorways;int edge=d[n+5]-1;if(edge<0||edge>3)continue;
            doorway.add(d[n]+","+d[n+1]+","+d[n+4]);doorway.add(d[n+2]+","+d[n+3]+","+d[n+4]);
        }
        for(int n=0;n<def.wallSegments.length;n+=8){int[] d=def.wallSegments;int dx=Integer.signum(d[n+2]-d[n]),dy=Integer.signum(d[n+3]-d[n+1]);
            for(int k=0;k<d[n+4];k++){int x=d[n]+dx*k,y=d[n+1]+dy*k;if(!doorway.contains(x+","+y+","+d[n+5]))add(result,room,def,WALL,0,d[n+5],x,y,room.z);}}
        for(int n=0;n<def.diagonalWalls.length;n+=6){int[] d=def.diagonalWalls;int dx=Integer.signum(d[n+2]-d[n]),dy=Integer.signum(d[n+3]-d[n+1]);for(int k=0;k<d[n+4];k++)add(result,room,def,WALL,9,d[n+5],d[n]+dx*k,d[n+1]+dy*k,room.z);}
        for(int n=0;n<def.outerCorners.length;n+=3)add(result,room,def,WALL,2,def.outerCorners[n+2],def.outerCorners[n],def.outerCorners[n+1],room.z);
        for(int n=0;n<def.innerCorners.length;n+=3)add(result,room,def,WALL,2,def.innerCorners[n+2],def.innerCorners[n],def.innerCorners[n+1],room.z);
        for(int n=0;n<def.doorways.length;n+=6){int[] d=def.doorways;int edge=d[n+5]-1;if(edge<0||edge>3)continue;int mode=room.door(edge);int loc=mode==0?DOORWAY:mode==1?WINDOW:SOLID;add(result,room,def,loc,0,d[n+4],d[n],d[n+1],room.z);}
        // Bottom (up only), middle (up and down) or top (down only) of one spiral staircase.
        if((up||down)&&def.stairs.length>=2)add(result,room,def,up&&down?STAIRS_MIDDLE:up?STAIRS_BOTTOM:STAIRS_TOP,10,0,def.stairs[0],def.stairs[1],room.z);
        return result;
    }
    private static void add(List<WorldObject> out,Native950HousingState.Room r,Native950HousingCatalog.Room def,int id,int shape,int rotation,int x,int y,int plane){
        ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);int w=d.sizeX,h=d.sizeY;
        if((rotation&1)!=0){int q=w;w=h;h=q;}
        int[] xy=rotate(x,y,w,h,def.size,r.rotation);
        out.add(object(id,shape,(rotation+r.rotation)&3,r.x+xy[0],r.y+xy[1],plane));
    }
    public static int[] rotate(int x,int y,int width,int height,int size,int rotation){
        switch(rotation&3){case 1:return new int[]{y,size-x-width};case 2:return new int[]{size-x-width,size-y-height};case 3:return new int[]{size-y-height,x};default:return new int[]{x,y};}
    }
    private static WorldObject object(int id,int shape,int rotation,int x,int y,int z){
        ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
        if(!d.loaded||d.transforms!=null&&!MULTI.contains(id))throw new IllegalArgumentException("Unresolved housing location "+id);
        ObjectDefinitions shaped=d.transforms==null?d:ObjectDefinitions.getObjectDefinitions(d.transforms[0]);
        boolean supported=false;if(shaped.shapes!=null)for(byte s:shaped.shapes)if(s==shape)supported=true;
        if(!supported)throw new IllegalArgumentException("Location "+id+" does not support shape "+shape);
        return new WorldObject(id,shape,rotation,x,y,z);
    }
    private static Native950HousingCatalog.Room requireRoom(int kind){Native950HousingCatalog.Room d=Native950HousingCatalog.room(kind);if(d==null)throw new IllegalArgumentException("Unknown room shape "+kind);return d;}

    /** Maps an actual modern doorway to the durable room and primary edge (0..3). */
    public static int[] doorAt(Player p,WorldObject o){
        if(!inside(p)||o==null)return null;Player own=owner(p);if(own==null)return null;
        for(Native950HousingState.Room r:Native950HousingState.get(own).rooms()){
            if(r.z!=o.getPlane())continue;Native950HousingCatalog.Room d=requireRoom(r.kind);
            for(int n=0;n<d.doorways.length;n+=6){int edge=d.doorways[n+5]-1;if(edge<0||edge>3)continue;int rot=d.doorways[n+4];int[] xy=rotate(d.doorways[n],d.doorways[n+1],(rot&1)==0?1:2,(rot&1)==0?2:1,d.size,r.rotation);
                if(o.getX()==baseX(p)+r.x+xy[0]&&o.getY()==baseY(p)+r.y+xy[1])return new int[]{r.id,edge};
            }
        }return null;
    }
    /** Housing reach: wall-mounted furniture (shelves, tool storage, trophies, paintings: shapes 4-8) and walls are used from
     * the tile they are mounted on, which the shared ordinary-object reach excludes. */
    public static boolean inReach(Player p,WorldObject o){
        if(p!=null&&o!=null&&o.getType()>=0&&o.getType()<=8&&o.getType()!=1&&p.getPlane()==o.getPlane()&&!p.hasWalkSteps()&&p.getX()==o.getX()&&p.getY()==o.getY())return true;
        return Native950Mining.inReach(p,o);
    }
    /** The durable room whose staircase this live object is, or null. */
    public static Native950HousingState.Room stairsAt(Player p,WorldObject o){
        if(!inside(p)||o==null||o.getId()<STAIRS_BOTTOM||o.getId()>139002)return null;Player own=owner(p);if(own==null)return null;Native950HousingState s=Native950HousingState.get(own);
        for(Native950HousingState.Room r:s.rooms()){if(r.z!=o.getPlane()||!r.stairs&&stairsBelow(s,r)==null)continue;Native950HousingCatalog.Room d=requireRoom(r.kind);if(d.stairs.length<2)continue;
            int[] xy=rotate(d.stairs[0],d.stairs[1],2,2,d.size,r.rotation);if(o.getX()==baseX(p)+r.x+xy[0]&&o.getY()==baseY(p)+r.y+xy[1])return r;}
        return null;
    }
    /** Current object identity plus durable placement ID; a stale object from a scene rebuild is refused. */
    public static Native950HousingState.Furniture placement(Player p,WorldObject o){
        if(o==null||instance(p)==null||!instance(p).containsTile(o))return null;
        int slot=Region.OBJECT_SLOTS[o.getType()];
        if(World.getObjectWithSlot(o,slot)!=o)return null;
        Player own=owner(p);if(own==null)return null;
        for(Native950HousingState.Furniture f:Native950HousingState.get(own).furniture()){
            Native950HousingCatalog.Furniture d=Native950HousingCatalog.furniture(f.itemId);
            if(d!=null&&Native950HousingBurners.matches(d,o.getId())&&d.shape==o.getType()&&f.rotation==o.getRotation()
                    &&f.z==o.getPlane()&&baseX(p)+f.x==o.getX()&&baseY(p)+f.y==o.getY())return f;
        }return null;
    }

    public static boolean handleObject(Player p,WorldObject o,int option){
        if(!inside(p)||o==null)return false;
        if(o.getId()<STAIRS_BOTTOM||o.getId()>139002)return false;
        String name=option>=1&&option<=5?o.getDefinitions().options[option-1]:null;
        if(name==null||!name.toLowerCase(java.util.Locale.ROOT).contains("climb"))return false;
        int z=name.contains("top")?2:name.contains("bottom")?0:name.contains("down")?p.getPlane()-1:p.getPlane()+1;
        if(z<0||z>2){p.sendMessage("There is no floor in that direction.");return true;}
        // A staircase never teleports to unsupported air: use copied current-room collision only.
        for(int radius=1;radius<=4;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
            int x=o.getX()+dx,y=o.getY()+dy;if(x<baseX(p)||y<baseY(p)||x>=baseX(p)+SIZE||y>=baseY(p)+SIZE)continue;
            if(World.isFloorFree(z,x,y)){p.resetWalkSteps();p.setNextWorldTile(new WorldTile(x,y,z));return true;}}
        p.sendMessage("Build a supported room on that floor before using the stairs.");return true;
    }
}
