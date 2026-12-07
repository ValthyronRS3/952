package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ClientScriptMap;import com.rs.network.io.InputStream;
import java.nio.file.Paths;import java.util.*;
/** Read-only: dumps Invention DB rows (index 2 group 41) with typed columns, for perks and materials. */
public class Native950InventionPerkDbProbe{
 static String row(int id){byte[] b=Cache.STORE.getIndexes()[2].getFile(41,id);if(b==null)return null;InputStream s=new InputStream(b);StringBuilder o=new StringBuilder();
  try{for(;;){int op=s.readUnsignedByte();if(op==0)break;if(op==4){o.append(" T"+s.readUnsignedByte());continue;}if(op!=3){o.append(" op"+op+"?");break;}int cols=s.readUnsignedByte();
   for(int c=s.readUnsignedByte();c!=255;c=s.getRemaining()>0?s.readUnsignedByte():255){int len=s.readUnsignedByte();int[] t=new int[len];for(int i=0;i<len;i++)t[i]=s.readUnsignedSmart();
    int n=s.readUnsignedSmart();o.append(" c"+c+"<"+Arrays.toString(t)+">=");List<String> vals=new ArrayList<>();
    for(int k=0;k<n;k++){StringBuilder tup=new StringBuilder("(");for(int i=0;i<len;i++){if(i>0)tup.append(',');if(t[i]==36)tup.append(s.readString());else if(t[i]==35||t[i]==110)tup.append(s.readLong()+"L");else tup.append(s.readInt());}vals.add(tup.append(')').toString());}
    o.append(String.join("",vals));}
  }}catch(Exception e){o.append(" EXC "+e);}return o.toString();}
 public static void main(String[] a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));int from=Integer.parseInt(a[1]),to=Integer.parseInt(a[2]);
  String only=System.getProperty("tables");for(int i=from;i<=to;i++){String r=row(i);if(r==null)continue;if(only!=null){boolean keep=false;for(String t:only.split(","))if(r.startsWith(" T"+t+" "))keep=true;if(!keep)continue;}System.out.println("R "+i+" |"+r);}
  if(a.length>3){ClientScriptMap m=ClientScriptMap.getMap(Integer.parseInt(a[3]));System.out.println("enum size "+m.getSize());for(int i=0;i<m.getSize();i++)System.out.println("E "+i+"="+m.getIntValue(i));}
 }}
