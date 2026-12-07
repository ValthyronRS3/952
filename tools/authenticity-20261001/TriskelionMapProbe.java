import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.player.client.*;import java.nio.file.Paths;
public class TriskelionMapProbe{public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));World.getRegion(new WorldTile(2787,3585,0).getRegionId(),true);World.getRegion(new WorldTile(2787,3580,0).getRegionId(),true);for(int y=3588;y>=3579;y--){String s=""+y+" ";for(int x=2783;x<=2791;x++)s+=World.isFloorFree(0,x,y,1)?".":"#";System.out.println(s);}System.exit(0);}}

