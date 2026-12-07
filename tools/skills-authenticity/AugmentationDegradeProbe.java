package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
public final class AugmentationDegradeProbe {
 public static void main(String[] args)throws Exception{Cache.initFlatReadOnly(Paths.get(args[0]));for(int n:new int[]{4151,4712,4708,4720,4749,11724,32645,6739,22482,26579,25654,20135,46182,39648,39649})row(n);System.exit(0);}
 static void row(int n){ItemDefinitions d=Native950CacheItems.definition(n);if(d==null)return;System.out.print(n+" "+d.name+" ");for(int key:new int[]{3382,3384,3110,1327,3792,2195,5527,5551,5525,5772,5520,5449}){int v=d.getCSOpcode(key,0);if(v!=0)System.out.print(key+"="+v+" ");}System.out.println();for(int key:new int[]{3382,1327,3792}){int next=d.getCSOpcode(key,0);if(next>0&&next!=n){ItemDefinitions x=Native950CacheItems.definition(next);System.out.println(" NEXT "+next+" "+x.name+" "+key+"="+x.getCSOpcode(key,0)+" 3384="+x.getCSOpcode(3384,0)+" 5527="+x.getCSOpcode(5527,0));int last=x.getCSOpcode(key,0);if(last>0&&last!=n&&last!=next){ItemDefinitions y=Native950CacheItems.definition(last);System.out.println(" LAST "+last+" "+y.name+" "+key+"="+y.getCSOpcode(key,0)+" 3384="+y.getCSOpcode(3384,0)+" 5527="+y.getCSOpcode(5527,0));}}}}
}
