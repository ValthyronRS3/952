import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;import java.nio.file.*;import java.util.*;
public class SmithMbProbe{public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
 int mode=a.length>1?Integer.parseInt(a[1]):0;
 if(mode==0){for(int id=0;id<70000;id++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d==null||!d.loaded||d.clientScriptData==null)continue;
  if(d.certTemplateId>=0||d.lendTemplateId>=0)continue;boolean mb=false;for(int i=0;i<10;i++)if(d.getCSOpcode(2655+i,0)==47066)mb=true;if(!mb)continue;dump(d);}}
 else for(int i=2;i<a.length;i++)dump(ItemDefinitions.getItemDefinitions(Integer.parseInt(a[i])));
}
static void dump(ItemDefinitions d){StringBuilder s=new StringBuilder(d.id+" "+d.name+" lvl="+d.getCSOpcode(2645,0)+" xp="+d.getCSOpcode(2697,-1)+" prog="+d.getCSOpcode(7801,0)+" up="+d.getCSOpcode(7804,0)+" st="+d.getCSOpcode(2646,0)+" cat="+d.getCSOpcode(2640,0)+"/"+d.getCSOpcode(2641,0)+" q="+d.getCSOpcode(2653,1)+" tool="+d.getCSOpcode(2650,0)+" quest="+d.getCSOpcode(2642,0)+" 2698="+d.getCSOpcode(2698,0)+" in=");
 for(int i=0;i<10;i++){int in=d.getCSOpcode(2655+i,0);if(in>0)s.append(in+"x"+d.getCSOpcode(2665+i,0)+" ");}
 for(int i=0;i<10;i++){int st=d.getCSOpcode(2675+i,0);if(st>0){RS3GeneralRequirementMap m=RS3GeneralRequirementMap.getMap(st);s.append("S"+st+"["+m.getIntValue(2656)+"x"+m.getIntValue(2666)+"] ");}}
 if(d.clientScriptData!=null)s.append(" params="+d.clientScriptData);System.out.println(s);}}
