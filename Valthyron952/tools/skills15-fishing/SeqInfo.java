import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import java.nio.file.Paths;
/** SKILLS15 fishing: sequence facts with raw frame sound tables (seq=..), spot anims (spot=..). */
public class SeqInfo {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) { String[] kv = a[i].split("=", 2); for (String s : kv[1].split(",")) { int id = Integer.parseInt(s.trim());
            if (kv[0].equals("seq")) { byte[] raw = Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127); if (raw == null) { System.out.println("seq " + id + " ABSENT"); continue; }
                AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(id);
                System.out.println("seq\t" + id + "\tleft=" + d.leftHandItem + "\tright=" + d.rightHandItem + "\tframes=" + (d.anIntArray2139 == null ? -1 : d.anIntArray2139.length) + "\tms=" + d.getEmoteTime() + "\tsounds:" + sounds(d)); }
            else { byte[] raw = Cache.STORE.getIndexes()[21].getFile(id >>> 8, id & 255); if (raw == null) { System.out.println("spot " + id + " ABSENT"); continue; }
                GraphicDefinitions d = GraphicDefinitions.getGraphicDefinitions(id); System.out.println("spot\t" + id + "\tmodel=" + d.modelId + "\tseq=" + d.emoteId); } } }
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
