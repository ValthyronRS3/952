import com.rs.cache.Cache;
import java.nio.file.*;
import java.util.*;
public class AbilityParamUses {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Set<Integer> wanted=new HashSet<>(Arrays.asList(9411,9412,9413,2920,2933,2940));
  for(int id=0;id<22000;id++){
   byte[] raw=Cache.STORE.getIndexes()[12].getFile(id,0);if(raw==null)continue;
   for(int p=0;p+7<=raw.length;p++)if(raw[p]==3&&raw[p+1]==0x34&&raw[p+2]==0){
    int value=(raw[p+3]&255)<<24|(raw[p+4]&255)<<16|(raw[p+5]&255)<<8|(raw[p+6]&255);
    if(wanted.contains(value))System.out.println(value+"\t"+id+"\t"+p);
   }
  }
  System.exit(0);
 }
}
