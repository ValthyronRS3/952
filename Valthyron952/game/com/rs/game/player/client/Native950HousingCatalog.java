package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** July 2026 housing catalog; identities and geometry are extracted from the paired 950 DB tables.
 * Furniture table 370 and room table 369 replace every pre-rework hotspot/room-function assumption.
 * Wiki rules and derivation: reports/housing-current-rules-2026-09-23.md.
 */
public final class Native950HousingCatalog {
    public static final int PLOT_SIZE=48, STORAGE_TYPES=750;
    private Native950HousingCatalog() { }
    public static final class Furniture {
        public final int dbRow,key,nativeId,itemId,objectId,shape,layer,width,height,category,subCategory,subcategory,limit,level;
        public final boolean floorDecoration,wallDecoration,tree,outdoorsOnly,tutorial;
        public final String name;
        Furniture(String[] c) {
            dbRow=i(c[0]);key=nativeId=i(c[1]);itemId=i(c[2]);objectId=i(c[3]);shape=i(c[4]);
            width=i(c[5]);height=i(c[6]);category=i(c[7]);subCategory=subcategory=i(c[8]);limit=i(c[9]);level=i(c[10]);
            outdoorsOnly=tree=i(c[11])==1;tutorial=i(c[12])==1;name=c[13];
            floorDecoration=shape==22;wallDecoration=shape>=4&&shape<=8;layer=floorDecoration?3:wallDecoration?1:2;
            if(width<1||height<1||width>48||height>48||key<1||shape<0||shape>22)throw new IllegalStateException("Invalid furniture row "+dbRow);
        }
        public int width(int rotation){return (rotation&1)==0?width:height;}
        public int height(int rotation){return (rotation&1)==0?height:width;}
        /** Cauldron variants share a maximum of five; nexus/portal variants share a maximum of one. */
        public String limitGroup(){
            if(itemId==62407||itemId==62409||itemId==62411)return "cauldron";
            if(itemId==62469||itemId==62471||itemId==62473||itemId==62475||itemId==63650)return "nexus";
            if(itemId==61881||itemId==61883||itemId==61885||itemId==61887||itemId==63646)return "exitportal";
            return "furniture-"+key;
        }
    }
    public static final class Room {
        public final int dbRow,id,kind,level,price,cost,width,height,size;
        public final String name;
        public final int[] floorRectangles,wallSegments,diagonalWalls,outerCorners,innerCorners,diagonalCorners,doorways,floorModels,stairs;
        Room(String[] c){
            dbRow=i(c[0]);id=kind=i(c[1]);level=i(c[2]);price=cost=i(c[3]);width=height=size=i(c[4]);name=c[5];
            floorRectangles=ints(c[6]);wallSegments=ints(c[7]);diagonalWalls=ints(c[8]);outerCorners=ints(c[9]);
            innerCorners=ints(c[10]);diagonalCorners=ints(c[11]);doorways=ints(c[12]);floorModels=ints(c[13]);stairs=ints(c[14]);
            if(floorRectangles.length==0||floorRectangles.length%4!=0||doorways.length%6!=0||wallSegments.length%8!=0)
                throw new IllegalStateException("Invalid room geometry "+id);
        }
        public boolean contains(int x,int y){
            if(x<0||y<0||x>=size||y>=size)return false;
            for(int n=0;n<floorRectangles.length;n+=4)if(x>=floorRectangles[n]&&y>=floorRectangles[n+1]&&x<=floorRectangles[n+2]&&y<=floorRectangles[n+3])return true;
            return false;
        }
        public boolean contains(int x,int y,int rotation){
            switch(rotation&3){case 1:return contains(size-1-y,x);case 2:return contains(size-1-x,size-1-y);case 3:return contains(y,size-1-x);default:return contains(x,y);}
        }
        public int usableSquares(){int n=0;for(int x=0;x<size;x++)for(int y=0;y<size;y++)if(contains(x,y))n++;return n;}
    }
    public static final class Style {
        public final int id,price;public final String name,quest;
        Style(int id,String name,int price,String quest){this.id=id;this.name=name;this.price=price;this.quest=quest;}
    }
    private static final Map<Integer,Furniture> ITEMS=new LinkedHashMap<Integer,Furniture>(),KEYS=new LinkedHashMap<Integer,Furniture>(),LOCS=new LinkedHashMap<Integer,Furniture>();
    private static final Map<Integer,Room> ROOMS=new LinkedHashMap<Integer,Room>();
    static {
        for(String[] c:rows("housing-furniture-950.tsv")){Furniture f=new Furniture(c);if(ITEMS.put(f.itemId,f)!=null||KEYS.put(f.key,f)!=null)throw new IllegalStateException("Duplicate housing furniture identity");LOCS.put(f.objectId,f);}
        for(String[] c:rows("housing-rooms-950.tsv")){Room r=new Room(c);if(ROOMS.put(r.id,r)!=null)throw new IllegalStateException("Duplicate room");}
        if(ITEMS.size()!=608||ROOMS.size()!=12)throw new IllegalStateException("Incomplete housing catalog");
    }
    public static Furniture furniture(int itemId){return ITEMS.get(itemId);}
    public static Furniture furnitureByKey(int key){return KEYS.get(key);}
    public static Furniture furnitureByObject(int objectId){return LOCS.get(objectId);}
    public static List<Furniture> furniture(){return Collections.unmodifiableList(new ArrayList<Furniture>(ITEMS.values()));}
    public static Room room(int kind){return ROOMS.get(kind);}
    public static List<Room> rooms(){return Collections.unmodifiableList(new ArrayList<Room>(ROOMS.values()));}
    /** Wiki Build mode limits, independently exposed for boundary tests. Base room limit is marked unverified on Wiki. */
    public static int roomLimit(int level){return level>=120?25:level>=90?20:level>=60?15:level>=30?10:5;}
    public static int furnitureLimit(int level){return level>=115?500:level>=110?400:level>=95?300:level>=80?200:level>=65?150:level>=50?100:level>=35?75:level>=20?50:25;}
    /** Highest zero-based floor, never a basement in the reworked system. */
    public static int maxFloor(int level){return level>=70?2:level>=30?1:0;}
    public static int nexusCapacity(int itemId){switch(itemId){case 62469:return 5;case 62471:return 10;case 62473:return 15;case 62475:case 63650:return 43;default:return 0;}}
    public static int cauldronMinutes(int itemId){switch(itemId){case 62407:return 12;case 62409:return 30;case 62411:return 60;default:return 0;}}
    public static int jewelleryTier(int itemId){switch(itemId){case 62595:return 1;case 62597:return 2;case 62599:return 3;default:return 0;}}
    private static Object verifiedStore;
    public static synchronized void verifyCacheBindings(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly()||verifiedStore==Cache.STORE)return;
        Properties pins=new Properties();try(InputStream in=resource("housing-catalog-950.properties")){pins.load(in);}catch(IOException e){throw new IllegalStateException(e);}
        for(String key:pins.stringPropertyNames()){
            String[] part=key.split("\\.");int id=i(part[1]),index,group,file;
            if("row".equals(part[0])){index=2;group=41;file=id;}else {index="item".equals(part[0])?19:16;group=id>>>8;file=id&255;}
            byte[] raw=Cache.STORE.getIndexes()[index].getFile(group,file);
            if(raw==null||!pins.getProperty(key).equals(hash(raw)))throw new IllegalStateException("Housing cache binding changed: "+key);
        }
        verifiedStore=Cache.STORE;
    }
    private static String hash(byte[] raw){try{StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));return h.toString();}catch(Exception e){throw new IllegalStateException(e);}}
    private static List<String[]> rows(String name){List<String[]> out=new ArrayList<String[]>();try(BufferedReader r=new BufferedReader(new InputStreamReader(resource(name),StandardCharsets.UTF_8))){String s;while((s=r.readLine())!=null)if(!s.trim().isEmpty()&&!s.startsWith("#"))out.add(s.split("\t",-1));}catch(IOException e){throw new IllegalStateException(e);}return out;}
    private static InputStream resource(String name){InputStream in=Native950HousingCatalog.class.getResourceAsStream("/native950/"+name);if(in==null)throw new IllegalStateException("Missing housing catalog "+name);return in;}
    private static int i(String s){return Integer.parseInt(s);}
    private static int[] ints(String s){if(s.isEmpty())return new int[0];String[] a=s.split(",");int[] out=new int[a.length];for(int n=0;n<a.length;n++)out[n]=i(a[n]);return out;}
}
