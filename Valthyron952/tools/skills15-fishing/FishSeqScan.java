import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 fishing: every sequence whose left/right hand item is one of the given items, with its frame sounds (raw). */
public class FishSeqScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> items=new HashSet<Integer>();
        for(String s:args[1].split(","))items.add(Integer.valueOf(s.trim()));
        int max=Cache.STORE.getIndexes()[20].getLastArchiveId()*128+128;
        for(int id=0;id<max;id++){
            byte[] raw=Cache.STORE.getIndexes()[20].getFile(id>>>7,id&127);
            if(raw==null)continue;
            AnimationDefinitions d;
            try{d=AnimationDefinitions.getAnimationDefinitions(id);}catch(Throwable t){continue;}
            if(d==null)continue;
            if(!items.contains(d.leftHandItem)&&!items.contains(d.rightHandItem))continue;
            System.out.println("seq\t"+id+"\tleft="+d.leftHandItem+"\tright="+d.rightHandItem+"\tframes="+(d.anIntArray2139==null?-1:d.anIntArray2139.length)+"\tms="+d.getEmoteTime()+"\tsounds:"+sounds(d));
        }
    }
    static String sounds(AnimationDefinitions d){
        StringBuilder sb=new StringBuilder();
        if(d.handledSounds!=null)for(int f=0;f<d.handledSounds.length;f++){
            int[] v=d.handledSounds[f];if(v==null||v.length==0)continue;
            int first=v[0]>>>8;
            sb.append(" f").append(f).append(":").append(first).append(Cache.STORE.getIndexes()[14].archiveExists(first)?"":"(NOARCH)").append("/").append(v[0]&255);
            if(v.length>1){sb.append("[");for(int i=1;i<v.length;i++){sb.append(v[i]);if(i+1<v.length)sb.append(",");}sb.append("]");}
        }
        return sb.length()==0?" none":sb.toString();
    }
}
