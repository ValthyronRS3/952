import com.google.gson.*;import com.rs.cache.Cache;import com.rs.cache.loaders.NPCDefinitions;import com.rs.game.player.client.Native950IdValidity;import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;
/** Every NPC placed in this world whose 950 definition carries a shop-like option. */
public final class MerchantInventoryProbe{
 static final Set<String> SHOP_OPTIONS=new HashSet<>(Arrays.asList("Trade","Shop","Buy","Browse","Trade-with","Buy-items","Sell","Exchange","Store","Buy-runes","Trade-Co-op","Trade-Drinks"));
 static final class Placement{int id;Set<String> sources=new TreeSet<>();int count;int x,y,plane;String verdict="";}
 static boolean num(String s){return s.matches("-?[0-9]+");}
 public static void main(String[]a)throws Exception{Cache.initFlatReadOnly(Paths.get(a[0]));String wt=a[1];Map<Integer,Placement> placed=new TreeMap<>();
  Native950IdValidity validity=Native950IdValidity.get();
  JsonArray rows=new JsonParser().parse(new InputStreamReader(new FileInputStream(wt+"/data/npcs/spawns.json"),StandardCharsets.UTF_8)).getAsJsonArray();
  for(JsonElement e:rows){JsonObject o=e.getAsJsonObject();int id=o.get("npcId").getAsInt();JsonObject loc=o.getAsJsonObject("location");Placement p=placed.computeIfAbsent(id,k->new Placement());p.id=id;p.count++;p.sources.add("spawns.json");if(p.x==0){p.x=loc.get("x").getAsInt();p.y=loc.get("y").getAsInt();p.plane=loc.get("z").getAsInt();}
   p.verdict=validity.verdict(Native950IdValidity.Kind.NPC,id).name();}
  try(DirectoryStream<Path> dir=Files.newDirectoryStream(Paths.get(wt,"resources","native950"),"*-npcs-950.tsv")){for(Path t:dir){String area=t.getFileName().toString().replace("-npcs-950.tsv","");
   for(String line:Files.readAllLines(t,StandardCharsets.UTF_8)){if(line.startsWith("#")||line.trim().isEmpty())continue;String[] f=line.split("\t");if(f.length<4||!num(f[0]))continue;
    int c=1;while(c+2<f.length&&!(num(f[c])&&num(f[c+1])&&num(f[c+2])))c++;if(c+2>=f.length)continue;
    int id=Integer.parseInt(f[0]);Placement p=placed.computeIfAbsent(id,k->new Placement());p.id=id;p.count++;p.sources.add("tsv:"+area);if(p.x==0){p.x=Integer.parseInt(f[c]);p.y=Integer.parseInt(f[c+1]);p.plane=Integer.parseInt(f[c+2]);}}}}
  int merchants=0;PrintWriter out=new PrintWriter(new OutputStreamWriter(new FileOutputStream(a[2]),StandardCharsets.UTF_8));
  out.println("npcId\tname\toptionSlot\toption\tmenu\tsources\tcount\tx\ty\tplane\tverdict\tmorph");
  for(Placement p:placed.values()){NPCDefinitions d;try{d=NPCDefinitions.getNPCDefinitions(p.id);}catch(Exception ex){continue;}if(d==null||d.name==null||d.menuOptions==null)continue;
   int slot=-1;String opt=null;for(int i=0;i<5;i++){String o=d.menuOptions[i];if(o!=null&&SHOP_OPTIONS.contains(o)){slot=i+1;opt=o;break;}}if(slot<0)continue;
   boolean spawnsOnly=p.sources.size()==1&&p.sources.contains("spawns.json");if(spawnsOnly&&!(p.verdict.equals("SAME")||p.verdict.equals("RESTYLED")))continue;
   merchants++;out.println(p.id+"\t"+d.name+"\t"+slot+"\t"+opt+"\t"+Arrays.toString(d.menuOptions)+"\t"+p.sources+"\t"+p.count+"\t"+p.x+"\t"+p.y+"\t"+p.plane+"\t"+p.verdict+"\t"+(d.transformTo!=null));}
  out.close();System.out.println("placed ids="+placed.size()+" merchants="+merchants+" -> "+a[2]);}}
