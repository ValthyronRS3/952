import com.rs.cache.Cache;
import com.rs.cache.loaders.DBRow;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.*;
import java.util.*;
public final class FixateCacheProbe {
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  List<String> lines=new ArrayList<>();lines.add("# Fixate tooltip: DB table89 column0 index, column5 damaged, column6 restored. Paired revision950.");
  int last=Cache.STORE.getIndexes()[2].getLastFileId(41);
  for(int id=0;id<=last;id++){
   byte[] raw=Cache.STORE.getIndexes()[2].getFile(41,id);
   if(raw==null||raw.length<2||(raw[0]&255)!=4||(raw[1]&255)!=89)continue;
   DBRow row=DBRow.getDBRow(id);
   if(row.data!=null&&row.data.length>6&&row.data[0]!=null&&row.data[5]!=null&&row.data[6]!=null)
    lines.add(row.data[0][0]+"\t"+row.data[5][0]+"\t"+row.data[6][0]+"\t"+id);
  }
  Files.write(Paths.get(args[1]),lines,java.nio.charset.StandardCharsets.UTF_8);
  System.out.println("Artefact mappings: "+(lines.size()-1));
  for(int id:new int[]{47447,47450,47015,47016,47017,47018,47019}){
   VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(id);
   System.out.println("varbit "+id+" base="+d.baseVar+" domain="+d.varDomain);
  }
 }
}
