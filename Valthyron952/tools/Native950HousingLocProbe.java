package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.util.*;import com.rs.network.io.InputStream;
public final class Native950HousingLocProbe {
 public static void main(String[] a)throws Exception {Cache.initFlatReadOnly(Paths.get(a[0]));
 for(int id=138000;id<140000;id++){byte[] raw=Cache.STORE.getIndexes()[16].getFile(id>>>8,id&255);if(raw==null)continue;ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);if(d.name==null||"null".equals(d.name))continue;
 System.out.println(id+"\t"+d.name+"\t"+d.sizeX+"x"+d.sizeY+"\tshapes="+Arrays.toString(d.shapes)+"\toptions="+Arrays.toString(d.options)+"\tparams="+params(raw));}
 }
 static Map<Integer,Object> params(byte[] b){for(int i=0;i<b.length-2;i++){if((b[i]&255)!=249)continue;try{InputStream s=new InputStream(Arrays.copyOfRange(b,i+1,b.length),true);int n=s.readUnsignedByte();Map<Integer,Object> m=new TreeMap<>();for(int j=0;j<n;j++){int type=s.readUnsignedByte();if(type>1)throw new Exception();int k=s.read24BitInt();Object v=type==1?s.readString():s.readInt();if(m.put(k,v)!=null)throw new Exception();}if(s.getRemaining()==1&&s.readUnsignedByte()==0)return m;}catch(Exception e){}}return Collections.emptyMap();}
}