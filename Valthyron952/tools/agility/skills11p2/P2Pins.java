import com.rs.cache.Cache;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * SKILLS11P2 agility: SHA-256 pins for every cache identity the agility tables and pass-1/pass-2 classes use that
 * agility-fourthpass-950.properties / agility-assets-950.properties do not pin yet. Args: cache, then extra
 * "kind.id" keys. Reads every resources/native950/agility-*.tsv (object id col 3, render col 20, animation col 21).
 */
public class P2Pins {
 static byte[] raw(String kind,int id){
  try{
   if(kind.equals("bas"))return Cache.STORE.getIndexes()[2].getFile(32,id);
   if(kind.equals("varbit"))return Cache.STORE.getIndexes()[2].getFile(69,id);
   int index=kind.equals("object")?16:kind.equals("item")?19:kind.equals("npc")?18:20;
   int shift=index==16||index==19?8:7;
   return Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
  }catch(Throwable t){return null;}
 }
 public static void main(String[] a)throws Exception{
  Cache.initFlatReadOnly(Paths.get(a[0]));
  Set<String> have=new HashSet<>();
  for(String f:new String[]{"resources/native950/agility-fourthpass-950.properties","resources/native950/agility-assets-950.properties"}){
   Properties p=new Properties();try(InputStream in=new FileInputStream(f)){p.load(in);}have.addAll(p.stringPropertyNames());}
  TreeSet<String> need=new TreeSet<>(Comparator.comparing((String s)->s.substring(0,s.indexOf('.'))).thenComparingInt(s->Integer.parseInt(s.substring(s.indexOf('.')+1))));
  try(DirectoryStream<Path> ds=Files.newDirectoryStream(Paths.get("resources/native950"),"agility-*.tsv")){
   for(Path f:ds)for(String line:Files.readAllLines(f)){
    if(line.isEmpty()||line.startsWith("#"))continue;String[] r=line.split("\t");if(r.length<22)continue;
    int id=Integer.parseInt(r[2]);if(id>=0)need.add("object."+id);
    if(!r[19].equals("-1"))need.add("bas."+r[19]);if(!r[20].equals("-1"))need.add("sequence."+r[20]);
    if(r.length>24&&!r[24].equals("-"))need.add("object."+r[24]);
   }}
  for(int i=1;i<a.length;i++)need.add(a[i]);
  for(String k:need){if(have.contains(k))continue;
   String kind=k.substring(0,k.indexOf('.'));int id=Integer.parseInt(k.substring(k.indexOf('.')+1));
   byte[] d=raw(kind,id);if(d==null||d.length==0){System.err.println("MISSING "+k);continue;}
   StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(d))h.append(String.format("%02x",b&255));
   System.out.println(k+"="+h);}
 }
}
