package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.*;
import java.util.*;

/** Offline native ability inventory. A mapped row is not a behavioral or client-visual pass. */
public final class Native950CombatCoverageAudit {
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950AbilityBook.verify();
  Map<Integer,String> owners=new TreeMap<>();for(Ability a:Native950AbilityBook.all())owners.put(a.struct,"canonical "+a.bookName()+" row"+a.row);
  for(Class<?> type:new Class<?>[]{Native950MeleeAbilityExpansion.class,Native950RangedMagicAbilityExpansion.class})for(Field f:type.getDeclaredFields())
   if(Modifier.isStatic(f.getModifiers())&&f.getType()==Ability.class){f.setAccessible(true);Ability a=(Ability)f.get(null);owners.put(a.struct,type.getSimpleName()+"."+f.getName());}
  for(int id:new int[]{48303,48305,48307,32342,48312,48313})owners.put(id,"Necromancy dynamic command/recast resolver");
  Map<Integer,List<String>> membership=new TreeMap<>();Map<String,Object> books=new LinkedHashMap<>();
  for(int book:new int[]{1,3,4,5,6,29}){int enumId=Native950AbilityBook.enumOf(book);Map<Long,Object> entries=RS3ClientScriptMap.getMap(enumId).getValues();List<Map<String,Object>> rows=new ArrayList<>();
   for(Long key:new TreeSet<Long>(entries.keySet())){Object value=entries.get(key);if(!(value instanceof Integer)||(Integer)value<=0)continue;int id=(Integer)value;RS3GeneralRequirementMap d=RS3GeneralRequirementMap.getMap(id);if(!(d.getValue(2799) instanceof Integer))continue;
    membership.computeIfAbsent(id,k->new ArrayList<>()).add("enum"+enumId+" row"+key);Map<String,Object> row=new LinkedHashMap<>();row.put("row",key);row.put("struct",id);row.put("name",d.getValue(2794));row.put("registeredNativeAbility",Native950AbilityBook.byRow(book,key.intValue())!=null);row.put("runtimeOwner",owners.get(id));rows.add(row);
   }books.put(Integer.toString(book),rows);
  }
  List<Map<String,Object>> shapes=new ArrayList<>();Index structs=Cache.STORE.getIndexes()[22];
  for(int group=0;group<=structs.getLastArchiveId();group++){if(!structs.archiveExists(group))continue;for(int file:structs.getTable().getArchives()[group].getValidFileIds()){
    int id=group*32+file;RS3GeneralRequirementMap d=RS3GeneralRequirementMap.getMap(id);if(!(d.getValue(2794) instanceof String)||!(d.getValue(2793) instanceof Integer)||!(d.getValue(2799) instanceof Integer))continue;
    Map<String,Object> row=new LinkedHashMap<>();row.put("struct",id);row.put("name",d.getValue(2794));row.put("key",d.getValue(2793));row.put("tier",d.getValue(2799));row.put("level",d.getValue(2807));row.put("cooldown",d.getValue(2796));row.put("nativeBookMembership",membership.get(id));row.put("runtimeOwner",owners.get(id));row.put("sourceMapped",owners.containsKey(id));row.put("behaviorTestedByThisTool",false);row.put("clientVisualTestedByThisTool",false);row.put("sha256",Native950QuestPinFile.sha(structs.getFile(group,file)));shapes.add(row);
  }}
  Map<String,Object> result=new LinkedHashMap<>();result.put("revision",950);result.put("scope","All typed name/key/tier index22 definitions; six native book enums including Defence and Constitution. Missing cooldown does not exclude a shape. Inventory is not behavioral/visual acceptance.");result.put("books",books);result.put("definitions",shapes);result.put("registeredCanonicalRows",Native950AbilityBook.all().size());result.put("mappedDefinitions",owners.size());
  Files.write(Paths.get(args[1]),new GsonBuilder().setPrettyPrinting().serializeNulls().create().toJson(result).getBytes(StandardCharsets.UTF_8));System.out.println("PASS inventory "+shapes.size()+" shaped definitions; "+owners.size()+" mapped canonical/alternative definitions across6books");
 }
}
