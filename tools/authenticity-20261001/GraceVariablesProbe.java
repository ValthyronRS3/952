package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.VarBitDefinitions;import com.rs.cache.loaders.ItemDefinitions;import java.nio.file.Paths;
public class GraceVariablesProbe {
 public static void main(String[] args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));
  for(int id:new int[]{30214,35985,52157,25054,25055}){VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(id);System.out.println(id+" domain="+d.varDomain+" base="+d.baseVar+" start="+d.startBit+" end="+d.endBit);}
  for(int id:new int[]{44546,53920}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.getName()+" "+d.clientScriptData);}
  System.exit(0);
 }
}

