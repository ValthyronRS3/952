package com.rs.game.player.client;
import com.rs.cache.Cache;import java.nio.file.*;
/**
 * Dumps the raw STAT definition group (flat index 28, group 9) so the Construction level cap can be
 * read straight from the bytes. Opcode 1 is an unsigned short cap. Read-only.
 */
public final class Native950ConstructionStatDefProbe {
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  for(int file=0;file<29;file++){
   byte[] b;try{b=Cache.STORE.getIndexes()[28].getFile(9,file);}catch(Exception e){System.out.println(file+" ERR "+e);continue;}
   if(b==null){System.out.println(file+" null");continue;}
   StringBuilder hex=new StringBuilder();for(byte v:b)hex.append(String.format("%02x",v&255));
   int cap=-1,p=0;
   while(p<b.length){int op=b[p++]&255;if(op==0)break;
    if(op==1){cap=((b[p]&255)<<8)|(b[p+1]&255);p+=2;}
    else break;}
   System.out.println("stat "+file+" len="+b.length+" cap(op1)="+cap+" bytes="+hex);
  }
 }
}
