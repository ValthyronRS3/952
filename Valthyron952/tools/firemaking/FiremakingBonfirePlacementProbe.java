import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.Map;

/**
 * Loads the regions around each permanent bonfire's published tile and reports whether the 950 map
 * actually carries the object there. Wiki tiles: Fire pit (Menaphos) 3152,2788; Bonfire (Tower of
 * Voices) 2197,3370; Bonfire (Max Guild) 2267,3301; Fire (Mazcab) 4311,824. Yeti Town and Hollow Hill
 * publish no tile, so those ids are scanned for across the loaded regions instead.
 */
public final class FiremakingBonfirePlacementProbe {
    static final int[][] SITES={{110273,3152,2788},{110274,3152,2788},{110269,2197,3370},{110270,2197,3370},
        {110271,2267,3301},{110272,2267,3301},{110279,4311,824},{110280,4311,824}};
    static final int[] SCANNED={43897,43898,110269,110270,110271,110272,110273,110274,110279,110280,136973,136974,136975};
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for(int[] site:SITES) {
            WorldTile tile=new WorldTile(site[1],site[2],0);
            World.getRegion(tile.getRegionId(),true);
            boolean found=false;
            for(int plane=0;plane<4&&!found;plane++)
                for(int dx=-8;dx<=8&&!found;dx++)
                    for(int dy=-8;dy<=8&&!found;dy++) {
                        WorldTile at=new WorldTile(site[1]+dx,site[2]+dy,plane);
                        World.getRegion(at.getRegionId(),true);
                        for(int type=0;type<23;type++) {
                            WorldObject object=World.getObjectWithType(at,type);
                            if(object!=null&&object.getId()==site[0]) {
                                System.out.println("FOUND object "+site[0]+" at "+object.getX()+","+object.getY()+","+object.getPlane()+" type="+object.getType());
                                found=true;break;
                            }
                        }
                    }
            if(!found)System.out.println("ABSENT object "+site[0]+" near "+site[1]+","+site[2]);
        }
        // Control: a known Lumbridge tree proves the region loader really carries map objects here.
        WorldTile control=new WorldTile(3228,3267,0);
        Map<Short,WorldObject> lumbridge=World.getRegion(control.getRegionId(),true).getObjects();
        System.out.println("control region "+control.getRegionId()+" object count="+(lumbridge==null?-1:lumbridge.size()));
        // Broad scan of every region the sites touch, so an object placed a little away is still reported.
        System.out.println("--- region scan ---");
        for(int[] site:SITES) {
            int regionId=new WorldTile(site[1],site[2],0).getRegionId();
            Map<Short,WorldObject> objects=World.getRegion(regionId,true).getObjects();
            if(objects==null){System.out.println("region "+regionId+" has no object map");continue;}
            for(WorldObject object:objects.values())
                for(int id:SCANNED)
                    if(object.getId()==id)
                        System.out.println("region "+regionId+" carries "+id+" at "+object.getX()+","+object.getY()+","+object.getPlane());
        }
    }
}
