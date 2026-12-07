package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.*;
public final class Native950ProductionEnumSearch {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Set<Integer> wanted=new LinkedHashSet<>();for(int i=1;i<args.length;i++)wanted.add(Integer.parseInt(args[i]));
  for(int id:wanted){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("ITEM "+id+" "+d.name+" "+d.clientScriptData);}
  com.rs.cache.filestore.store.Index idx=Cache.STORE.getIndexes()[17];
  for(int group:idx.getTable().getValidArchiveIds())for(int file:idx.getTable().getArchives()[group].getValidFileIds()){
   int id=(group<<8)|file;RS3ClientScriptMap map=RS3ClientScriptMap.getMap(id);Map<Long,Object> vals=map.getValues();if(vals==null)continue;List<Object> matches=new ArrayList<>();
   for(Object value:vals.values())if(wanted.contains(value))matches.add(value);
   if(!matches.isEmpty())System.out.println("ENUM "+id+" key="+map.keyType+" value="+map.valueType+" size="+vals.size()+" matches="+matches+(vals.size()<110?" entries="+new TreeMap<>(vals):""));
  }
 }
}
