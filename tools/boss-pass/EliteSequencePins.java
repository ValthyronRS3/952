import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
public final class EliteSequencePins {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));
  for(String key:new String[]{"dragonkin-laboratory","the-shadow-reef"}) {
   Path path=Paths.get(args[1],key,"presentation.tsv");List<String> rows=new ArrayList<>(Files.readAllLines(path,StandardCharsets.UTF_8));
   int[][] roles=key.equals("dragonkin-laboratory")?new int[][]{{32171,28243}}:new int[][]{{1254,28245},{626,28246},{6752,28831},{26706,28836},{26711,28846},{273,28886}};
   for(int[] role:roles){byte[] raw=Cache.STORE.getIndexes()[20].getFile(role[0]>>>7,role[0]&127);StringBuilder sha=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))sha.append(String.format("%02x",b&255));String prefix="SEQ\t"+role[0]+"\t";if(rows.stream().anyMatch(r->r.startsWith(prefix)))throw new IllegalStateException("Duplicate "+prefix);rows.add(prefix+sha+"\ta\tCache 2721 Beasts guide "+role[1]+" param 4835; "+RS3GeneralRequirementMap.getMap(role[1]).getValue(4832)+"\tLive actor skeleton/frame/audio verified by Native950EliteBossVisuals; embedded sequence audio");}
   Files.write(path,rows,StandardCharsets.UTF_8);
  }System.exit(0);
 }
}
