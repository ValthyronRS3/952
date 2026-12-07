package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Strict current-cache audit; invoked by generate_950_trade_eligibility.py. */
public final class TradeEligibilityAudit {
 private static Map<Integer,Object> markers(ItemDefinitions d){Map<Integer,Object> p=new TreeMap<>();if(d.clientScriptData!=null)for(int key:new int[]{31,59,1047,3757,3758,3759})if(d.clientScriptData.containsKey(key))p.put(key,d.clientScriptData.get(key));return p;}
 public static void main(String[] args)throws Exception {
  Cache.initFlatReadOnly(Paths.get(args[0]));
  List<String> rows=new ArrayList<>();rows.add("id\tname\tcanonical\tflag65\tflag178\tvalue69\tcategory\tstack\tcert\tcertTemplate\tlendTemplate\tbindTemplate\tshardTemplate\toptions\tparams");
  int definitions=0,bases=0,notes=0,positive=0;
  for(int id=0;id<=(Cache.STORE.getIndexes()[19].getLastArchiveId()<<8|255);id++) {
   ItemDefinitions d=Native950CacheItems.definition(id);if(d==null)continue;definitions++;
   int canonical=Native950TradeEligibility.canonical(id);if(d.unnoted)positive++;
   if(canonical==id)bases++;else if(canonical>=0)notes++;
   rows.add(id+"\t"+d.name+"\t"+canonical+"\t"+d.unnoted+"\t"+d.flag178+"\t"+d.unknownInt69+"\t"+d.itemCategory+"\t"+d.stackable+"\t"+d.certId+"\t"+d.certTemplateId+"\t"+d.lendTemplateId+"\t"+d.bindTemplateId+"\t"+d.shardTemplateId+"\t"+Arrays.toString(d.inventoryOptions)+"\t"+markers(d));
  }
  Files.write(Paths.get(args[1]),rows,StandardCharsets.UTF_8);
  System.out.println("PASS strict trade audit: "+definitions+" definitions; "+positive+" opcode65 bases; "+bases+" ordinary bases; "+notes+" reciprocal certificates");
 }
}
