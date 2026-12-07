import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.security.MessageDigest;
/** Resolve reviewed item ids to requested note forms and pin exact 950 drop assets. Never changes probabilities. */
public final class BossDropPinGen {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Path dir=Paths.get(args[1]);List<String> rows=Files.readAllLines(dir.resolve("drops-draft.tsv"),StandardCharsets.UTF_8);List<String> specs=Files.readAllLines(dir.resolve("drop-identity-draft.tsv"),StandardCharsets.UTF_8);Properties pins=new Properties();
  for(int at=1;at<specs.size();at++){String[] s=specs.get(at).split("\t",-1);int row=Integer.parseInt(s[0]),id=Integer.parseInt(s[1]);boolean noted=Boolean.parseBoolean(s[3]);ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d.isNoted()!=noted){id=d.certId;if(id<0)throw new IllegalStateException("No requested note form for "+s[1]);d=ItemDefinitions.getItemDefinitions(id);}if(d.isNoted()!=noted||!"@cache".equals(s[2])&&!s[2].equalsIgnoreCase(d.getName()))throw new IllegalStateException("Changed drop identity "+Arrays.toString(s)+" actual="+id+":"+d.getName()+" noted="+d.isNoted());String[] values=rows.get(row).split("\t",-1);values[4]=Integer.toString(id);values[9]=d.getName();rows.set(row,String.join("\t",values));pins.setProperty("item."+id,hash(Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255)));}
  if(args.length!=6)throw new IllegalArgumentException("cache directory npcId tableId wikiPage displayName");int npc=Integer.parseInt(args[2]);pins.setProperty("npc."+npc,hash(Cache.STORE.getIndexes()[18].getFile(npc>>>7,npc&127)));rows.add("N\t"+npc+"\t"+args[3]+"\t1\t"+args[4]+"\t"+args[5]);Files.write(dir.resolve("drops.tsv"),rows,StandardCharsets.UTF_8);try(java.io.Writer w=Files.newBufferedWriter(dir.resolve("drops.properties"),StandardCharsets.UTF_8)){pins.store(w,"Current-cache identities for reviewed wiki drop rows");}System.out.println("Verified "+(specs.size()-1)+" rows; pinned "+pins.size()+" distinct assets");System.exit(0);
 }
 private static String hash(byte[] bytes)throws Exception{if(bytes==null)throw new IllegalStateException("Missing drop asset");StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))s.append(String.format("%02x",b&255));return s.toString();}
}
