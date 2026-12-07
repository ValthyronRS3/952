import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.client.Native950HerbloreWater;
import java.nio.file.Paths;

/** Current installed-map evidence for common bank chests and the existing water-source census. */
public final class UtilitySceneProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        System.setProperty("native950.legacySpawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] samples={{20607,3003,9679},{21301,2334,3808},{42192,2213,2860},{43807,3362,3358},
            {79036,3215,3257},{83634,2447,3085},{85341,3061,3339},{89398,2592,1063},{90271,2992,9702},
            {92225,2537,3572},{96775,3188,9770},{97884,4321,825},{100955,6169,1052},{102510,1948,4957},
            {104002,3815,1951},{106235,2280,3559},{114750,3299,10132},{115427,3363,3397},{127271,1150,1804}};
        for(int[] sample:samples) find("BANK",sample[0],sample[1],sample[2]);
        for(Native950HerbloreWater.Source source:Native950HerbloreWater.sources()) find("WATER",source.id,source.x,source.y);
        System.exit(0);
    }
    static void find(String kind,int id,int x,int y){
        int region=(x>>6)<<8|y>>6, count=0;
        java.util.Map<?,WorldObject> objects=World.getRegion(region,true).getObjects();
        if(objects==null){System.out.println(kind+"\t"+id+"\tSAMPLE REGION NOT LOADED "+region);return;}
        for(WorldObject object:objects.values()) if(object.getId()==id){
            System.out.println(kind+"\t"+id+"\t"+object.getDefinitions().name+"\t"+object.getX()+","+object.getY()+","+object.getPlane()+"\ttype="+object.getType()+"\trotation="+object.getRotation());count++;
        }
        if(count==0)System.out.println(kind+"\t"+id+"\tNO PLACEMENT IN SAMPLE REGION "+region);
    }
}
