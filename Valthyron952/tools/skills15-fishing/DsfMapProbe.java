import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 fishing: dump every named object in the Deep Sea Fishing hub regions (and any region list given). */
public class DsfMapProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Field objects = Region.class.getDeclaredField("objects");
        objects.setAccessible(true);
        int x0=Integer.parseInt(args[1]),y0=Integer.parseInt(args[2]),x1=Integer.parseInt(args[3]),y1=Integer.parseInt(args[4]);
        boolean all=args.length>5&&args[5].equals("all");
        Set<Integer> regions=new TreeSet<Integer>();
        for(int x=x0;x<=x1;x+=8)for(int y=y0;y<=y1;y+=8)regions.add(((x>>6)<<8)|(y>>6));
        for(int rid:regions){
            Region region;
            try{region=World.getRegion(rid,true);}catch(Throwable t){System.out.println("ERR "+rid+" "+t);continue;}
            Object map=objects.get(region);
            if(!(map instanceof Map)){System.out.println("region "+rid+" no objects map");continue;}
            int n=0;
            List<WorldObject> list=new ArrayList<WorldObject>();
            for(Object v:((Map<?,?>)map).values())list.add((WorldObject)v);
            System.out.println("region "+rid+" objects="+list.size());
            Collections.sort(list,new Comparator<WorldObject>(){public int compare(WorldObject a,WorldObject b){return a.getId()!=b.getId()?a.getId()-b.getId():(a.getX()!=b.getX()?a.getX()-b.getX():a.getY()-b.getY());}});
            for(WorldObject o:list){
                if(o.getX()<x0||o.getX()>x1||o.getY()<y0||o.getY()>y1)continue;
                ObjectDefinitions d;try{d=ObjectDefinitions.getObjectDefinitions(o.getId());}catch(RuntimeException e){continue;}
                if(d==null)continue;
                boolean interactive=false;if(d.options!=null)for(String s:d.options)if(s!=null&&!s.equals("null"))interactive=true;
                if(!all&&!interactive)continue;
                System.out.println(o.getId()+"\t"+d.name+"\t"+Arrays.toString(d.options)+"\t"+o.getX()+","+o.getY()+","+o.getPlane()+"\ttype="+o.getType()+"\trot="+o.getRotation()+"\tsize="+d.getSizeX()+"x"+d.getSizeY());
            }
        }
    }
}
