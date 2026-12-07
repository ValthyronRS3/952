import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import com.rs.game.*;
import com.rs.game.player.client.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
public final class SheepShearerPinProbe {
    public static void main(String[] args)throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        StringBuilder out=new StringBuilder("# Paired950 Sheep Shearer, generated from raw cache definitions.\r\n");
        pin(out,2,35,173);for(int id:new int[]{758,8876})pin(out,18,id>>>7,id&127);
        for(int id:new int[]{995,1735,1737,1759,1760})pin(out,19,id>>>8,id&255);
        pin(out,16,2644>>>8,2644&255);pin(out,16,5707>>>8,5707&255);
        if(args.length>1)Files.write(Paths.get(args[1]),out.toString().getBytes("UTF-8"));else System.out.print(out);
        WorldTile fred=new WorldTile(3206,3290,0);World.getRegion(fred.getRegionId(),true);
        System.out.println("Fred current floor "+World.isFloorFree(0,3206,3290,1));
        World.getRegion(new WorldTile(3209,3212,1).getRegionId(),true);
        for(int x=3205;x<3215;x++)for(int y=3206;y<3218;y++)for(int plane=0;plane<3;plane++){
            WorldObject o=World.getObjectWithSlot(new WorldTile(x,y,plane),2);
            if(o!=null&&o.getDefinitions().name.toLowerCase().contains("spinning"))System.out.println("Wheel "+o.getId()+" "+x+","+y+","+plane+" type"+o.getType()+" rot"+o.getRotation()+" options="+Arrays.toString(o.getDefinitions().options));
        }
    }
    static void pin(StringBuilder out,int index,int archive,int file)throws Exception {
        byte[] raw=Cache.STORE.getIndexes()[index].getFile(archive,file);if(raw==null)throw new IllegalStateException("Missing pin");
        StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
        out.append(index+"."+archive+"."+file+"="+hash+"\r\n");
    }
}
