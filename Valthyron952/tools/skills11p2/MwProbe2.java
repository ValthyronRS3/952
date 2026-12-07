import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import java.nio.file.*;import java.util.*;
public final class MwProbe2{public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 for(int id=0;id<70000;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded||d.clientScriptData==null||d.certTemplateId>=0)continue;
  if(d.getCSOpcode(2640,0)!=14)continue;boolean mb=false;for(int i=0;i<10;i++)if(d.getCSOpcode(2655+i,0)==47066)mb=true;
  if(!(d.getCSOpcode(2642,0)>0&&mb)&&!(id>=45950&&id<=46100)&&!(id>=47060&&id<=47080))continue;
  TreeMap<Integer,Object> m=new TreeMap<>(d.clientScriptData);StringBuilder s=new StringBuilder();
  for(Map.Entry<Integer,Object> e:m.entrySet())if(e.getKey()>=2600&&e.getKey()<2720||e.getKey()>=7760&&e.getKey()<7820)s.append(e.getKey()).append('=').append(e.getValue()).append(' ');
  System.out.println(id+" "+d.name+" | "+s);}
 for(int sid:new int[]{43231,43232,43263,43270}){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(sid);System.out.println("struct "+sid+" "+m.getValues());}
 for(int id:new int[]{46031,46032,46033,46034,46035,1741,47066,47067,47070,47072}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.name);}
}}
