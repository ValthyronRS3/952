package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import com.rs.network.io.InputStream;import java.nio.file.*;import java.util.*;
/** SKILLS11 construction: dumps struct params (s<id>) and item params (i<id>). Read-only. */
public final class ConstructionFortStructProbe {
 static Map<Integer,Object> struct(int id){byte[] b=Cache.STORE.getIndexes()[22].getFile(id>>>5,id&31);Map<Integer,Object> p=new TreeMap<>();if(b==null)return p;InputStream in=new InputStream(b,true);
  for(;;){int op=in.readUnsignedByte();if(op==0)break;if(op!=249){p.put(-op,"?");break;}int c=in.readUnsignedByte();for(int n=0;n<c;n++){int t=in.readUnsignedByte();int k=in.read24BitInt();p.put(k,t==1?in.readString():in.readInt());}}return p;}
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int i=1;i<a.length;i++){String s=a[i];int id=Integer.parseInt(s.substring(1));
   if(s.charAt(0)=='o'){ObjectDefinitions o=ObjectDefinitions.getObjectDefinitions(id);System.out.println("object "+id+" "+o.name+" size "+o.sizeX+"x"+o.sizeY+" opts "+Arrays.toString(o.options));continue;}
   if(s.charAt(0)=='s')System.out.println("struct "+id+" "+struct(id));
   else{ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println("item "+id+" "+d.name+" "+(d.clientScriptData==null?null:new TreeMap<>(d.clientScriptData)));}}
  System.exit(0);}
}
