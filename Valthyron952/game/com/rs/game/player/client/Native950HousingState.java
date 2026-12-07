package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.*;
import java.util.*;

/** Immutable, bounded post-July-2026 house and furniture custody, in the atomic character checkpoint. */
public final class Native950HousingState {
    public static final int TAG=33, VERSION=1, SIZE=48, MAX_ROOMS=25, MAX_FURNITURE=500, MAX_STORAGE=750;
    private static final int MAX_COUNTERS=128, MAX_BYTES=32768;
    public final boolean owned;
    public final int tutorialStage,style,landscape,access;
    public final long revision;
    private final int nextId;
    private final SortedMap<Integer,Integer> stored;
    private final SortedMap<Integer,Room> rooms;
    private final SortedMap<Integer,Furniture> furniture;
    private final SortedMap<String,Long> counters;
    public static final Native950HousingState EMPTY=new Native950HousingState(false,0,0,0,0,0,1,
        new TreeMap<Integer,Integer>(),new TreeMap<Integer,Room>(),new TreeMap<Integer,Furniture>(),new TreeMap<String,Long>());

    public static final class Room {
        public final int id,kind,x,y,z,rotation,floorStyle;
        public final boolean stairs;
        private final int[] doorModes;
        public Room(int id,int kind,int x,int y,int z,int rotation,int floorStyle,boolean stairs,int[] doors){
            identity(id); position(x,y,z,rotation); if(kind<0||kind>65535||floorStyle<0||floorStyle>65535)throw new IllegalArgumentException("Invalid room type");
            if(doors==null||doors.length!=4)throw new IllegalArgumentException("Four room edges required");
            for(int d:doors)if(d<0||d>2)throw new IllegalArgumentException("Invalid doorway");
            this.id=id;this.kind=kind;this.x=x;this.y=y;this.z=z;this.rotation=rotation;this.floorStyle=floorStyle;this.stairs=stairs;this.doorModes=doors.clone();
        }
        public int[] doors(){return doorModes.clone();}
        public int door(int edge){return doorModes[edge];}
        public Room at(int x,int y,int z,int rotation){return new Room(id,kind,x,y,z,rotation,floorStyle,stairs,doorModes);}
        public Room withDoor(int edge,int mode){int[] d=doors();d[edge]=mode;return new Room(id,kind,x,y,z,rotation,floorStyle,stairs,d);}
        public Room withFloor(int floor){return new Room(id,kind,x,y,z,rotation,floor,stairs,doorModes);}
    }
    public static final class Furniture {
        public final int id,itemId,x,y,z,rotation;
        public Furniture(int id,int itemId,int x,int y,int z,int rotation){
            identity(id);position(x,y,z,rotation);if(itemId<0||itemId>Native950ItemCatalog.MAX_ITEM_ID)throw new IllegalArgumentException("Invalid furniture item");
            this.id=id;this.itemId=itemId;this.x=x;this.y=y;this.z=z;this.rotation=rotation;
        }
        public Furniture at(int x,int y,int z,int rotation){return new Furniture(id,itemId,x,y,z,rotation);}
    }
    private Native950HousingState(boolean owned,int tutorial,int style,int landscape,int access,long revision,int next,
        Map<Integer,Integer> stored,Map<Integer,Room> rooms,Map<Integer,Furniture> furniture,Map<String,Long> counters){
        if(tutorial<0||tutorial>32||style<0||style>65535||landscape<0||landscape>65535||access<0||access>2||revision<0||next<1)
            throw new IllegalArgumentException("Invalid housing metadata");
        if(stored.size()>MAX_STORAGE||rooms.size()>MAX_ROOMS||furniture.size()>MAX_FURNITURE||counters.size()>MAX_COUNTERS)
            throw new IllegalArgumentException("Housing capacity exceeded");
        int largest=0;
        for(Map.Entry<Integer,Integer> e:stored.entrySet())if(e.getKey()<0||e.getKey()>Native950ItemCatalog.MAX_ITEM_ID||e.getValue()==null||e.getValue()<1)
            throw new IllegalArgumentException("Invalid stored furniture");
        for(Map.Entry<Integer,Room> e:rooms.entrySet()){if(e.getKey()!=e.getValue().id)throw new IllegalArgumentException("Room identity mismatch");largest=Math.max(largest,e.getKey());}
        for(Map.Entry<Integer,Furniture> e:furniture.entrySet()){if(e.getKey()!=e.getValue().id||rooms.containsKey(e.getKey()))throw new IllegalArgumentException("Furniture identity mismatch");largest=Math.max(largest,e.getKey());}
        if(next<=largest)throw new IllegalArgumentException("Reused house object identity");
        for(Map.Entry<String,Long> e:counters.entrySet())if(!validKey(e.getKey())||e.getValue()==null||e.getValue()<0)throw new IllegalArgumentException("Invalid house service state");
        this.owned=owned;this.tutorialStage=tutorial;this.style=style;this.landscape=landscape;this.access=access;this.revision=revision;this.nextId=next;
        this.stored=Collections.unmodifiableSortedMap(new TreeMap<Integer,Integer>(stored));
        this.rooms=Collections.unmodifiableSortedMap(new TreeMap<Integer,Room>(rooms));
        this.furniture=Collections.unmodifiableSortedMap(new TreeMap<Integer,Furniture>(furniture));
        this.counters=Collections.unmodifiableSortedMap(new TreeMap<String,Long>(counters));
    }
    private static void identity(int n){if(n<1||n==Integer.MAX_VALUE)throw new IllegalArgumentException("Invalid housing identity");}
    private static void position(int x,int y,int z,int rot){if(x<0||y<0||x>=SIZE||y>=SIZE||z<0||z>2||rot<0||rot>3)throw new IllegalArgumentException("Outside the housing plot");}
    private static boolean validKey(String key){return key!=null&&key.matches("[a-z][a-z0-9_]{0,63}");}
    private Native950HousingState copy(boolean own,int stage,int theme,int land,int privacy,int next,
        Map<Integer,Integer> s,Map<Integer,Room> r,Map<Integer,Furniture> f,Map<String,Long> c){
        if(revision==Long.MAX_VALUE)throw new IllegalStateException("Housing revision exhausted");
        return new Native950HousingState(own,stage,theme,land,privacy,revision+1,next,s,r,f,c);
    }
    public Map<Integer,Integer> storage(){return stored;}
    public List<Room> rooms(){return Collections.unmodifiableList(new ArrayList<Room>(rooms.values()));}
    public List<Furniture> furniture(){return Collections.unmodifiableList(new ArrayList<Furniture>(furniture.values()));}
    public Room room(int id){return rooms.get(id);}
    public Furniture furniture(int id){return furniture.get(id);}
    public int stored(int itemId){Integer n=stored.get(itemId);return n==null?0:n;}
    public int nextId(){return nextId;}
    public Map<String,Long> counters(){return counters;}
    public long counter(String key){Long n=counters.get(key);return n==null?0:n;}
    public Native950HousingState withOwned(boolean own){return copy(own,tutorialStage,style,landscape,access,nextId,stored,rooms,furniture,counters);}
    public Native950HousingState withTutorial(int stage){return copy(owned,stage,style,landscape,access,nextId,stored,rooms,furniture,counters);}
    public Native950HousingState withStyle(int theme,int land){return copy(owned,tutorialStage,theme,land,access,nextId,stored,rooms,furniture,counters);}
    public Native950HousingState withAccess(int privacy){return copy(owned,tutorialStage,style,landscape,privacy,nextId,stored,rooms,furniture,counters);}
    public Native950HousingState withCounter(String key,long value){if(!validKey(key)||value<0)throw new IllegalArgumentException("Invalid service counter");Map<String,Long> c=new TreeMap<String,Long>(counters);if(value==0)c.remove(key);else c.put(key,value);return copy(owned,tutorialStage,style,landscape,access,nextId,stored,rooms,furniture,c);}
    public Native950HousingState withStored(int itemId,int delta){long n=(long)stored(itemId)+delta;if(n<0||n>Integer.MAX_VALUE)throw new IllegalArgumentException("Furniture quantity unavailable");Map<Integer,Integer> s=new TreeMap<Integer,Integer>(stored);if(n==0)s.remove(itemId);else s.put(itemId,(int)n);return copy(owned,tutorialStage,style,landscape,access,nextId,s,rooms,furniture,counters);}
    public Native950HousingState putRoom(Room room){if(room==null||furniture.containsKey(room.id))throw new IllegalArgumentException("Invalid room");Map<Integer,Room> r=new TreeMap<Integer,Room>(rooms);r.put(room.id,room);return copy(owned,tutorialStage,style,landscape,access,Math.max(nextId,room.id+1),stored,r,furniture,counters);}
    public Native950HousingState removeRoom(int id){Map<Integer,Room> r=new TreeMap<Integer,Room>(rooms);if(r.remove(id)==null)throw new IllegalArgumentException("Room no longer exists");return copy(owned,tutorialStage,style,landscape,access,nextId,stored,r,furniture,counters);}
    /** Putting/replacing a placement never changes storage. Caller stages both custody changes before commit. */
    public Native950HousingState putFurniture(Furniture value){if(value==null||rooms.containsKey(value.id))throw new IllegalArgumentException("Invalid furniture");Map<Integer,Furniture> f=new TreeMap<Integer,Furniture>(furniture);f.put(value.id,value);return copy(owned,tutorialStage,style,landscape,access,Math.max(nextId,value.id+1),stored,rooms,f,counters);}
    /** A removal always returns the exact item to furniture storage; it is never destroyed. */
    public Native950HousingState removeFurniture(int id){Furniture old=furniture.get(id);if(old==null)throw new IllegalArgumentException("Furniture no longer exists");Map<Integer,Furniture> f=new TreeMap<Integer,Furniture>(furniture);f.remove(id);return copy(owned,tutorialStage,style,landscape,access,nextId,stored,rooms,f,counters).withStored(old.itemId,1);}
    public byte[] encode(){try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(bytes);
        o.writeByte(VERSION);o.writeBoolean(owned);o.writeByte(tutorialStage);o.writeShort(style);o.writeShort(landscape);o.writeByte(access);o.writeLong(revision);o.writeInt(nextId);
        o.writeShort(stored.size());for(Map.Entry<Integer,Integer> e:stored.entrySet()){o.writeInt(e.getKey());o.writeInt(e.getValue());}
        o.writeByte(rooms.size());for(Room r:rooms.values()){o.writeInt(r.id);o.writeShort(r.kind);o.writeByte(r.x);o.writeByte(r.y);o.writeByte(r.z);o.writeByte(r.rotation);o.writeShort(r.floorStyle);o.writeBoolean(r.stairs);for(int d:r.doorModes)o.writeByte(d);}
        o.writeShort(furniture.size());for(Furniture f:furniture.values()){o.writeInt(f.id);o.writeInt(f.itemId);o.writeByte(f.x);o.writeByte(f.y);o.writeByte(f.z);o.writeByte(f.rotation);}
        o.writeByte(counters.size());for(Map.Entry<String,Long> e:counters.entrySet()){o.writeUTF(e.getKey());o.writeLong(e.getValue());}o.flush();if(bytes.size()>MAX_BYTES)throw new IllegalArgumentException("House exceeds storage bound");return bytes.toByteArray();
    }catch(IOException impossible){throw new AssertionError(impossible);}}
    public static Native950HousingState decode(byte[] bytes)throws IOException {if(bytes==null)return EMPTY;if(bytes.length>MAX_BYTES)throw new IOException("Oversize house");
        try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));if(in.readUnsignedByte()!=VERSION)throw new IOException("Unsupported housing version");boolean own=in.readBoolean();int stage=in.readUnsignedByte(),style=in.readUnsignedShort(),land=in.readUnsignedShort(),privacy=in.readUnsignedByte();long revision=in.readLong();int next=in.readInt();
        Map<Integer,Integer>s=new TreeMap<Integer,Integer>();int n=in.readUnsignedShort();if(n>MAX_STORAGE)throw new IOException("Too much stored furniture");for(int i=0;i<n;i++){int id=in.readInt(),amount=in.readInt();if(s.put(id,amount)!=null)throw new IOException("Duplicate stored item");}
        Map<Integer,Room> r=new TreeMap<Integer,Room>();n=in.readUnsignedByte();if(n>MAX_ROOMS)throw new IOException("Too many rooms");for(int i=0;i<n;i++){int id=in.readInt(),kind=in.readUnsignedShort(),x=in.readUnsignedByte(),y=in.readUnsignedByte(),z=in.readUnsignedByte(),rot=in.readUnsignedByte(),floor=in.readUnsignedShort();boolean stairs=in.readBoolean();int[] doors=new int[4];for(int j=0;j<4;j++)doors[j]=in.readUnsignedByte();if(r.put(id,new Room(id,kind,x,y,z,rot,floor,stairs,doors))!=null)throw new IOException("Duplicate room");}
        Map<Integer,Furniture> f=new TreeMap<Integer,Furniture>();n=in.readUnsignedShort();if(n>MAX_FURNITURE)throw new IOException("Too much placed furniture");for(int i=0;i<n;i++){int id=in.readInt(),item=in.readInt();Furniture v=new Furniture(id,item,in.readUnsignedByte(),in.readUnsignedByte(),in.readUnsignedByte(),in.readUnsignedByte());if(f.put(id,v)!=null)throw new IOException("Duplicate furniture");}
        Map<String,Long> c=new TreeMap<String,Long>();n=in.readUnsignedByte();if(n>MAX_COUNTERS)throw new IOException("Too many service counters");for(int i=0;i<n;i++)if(c.put(in.readUTF(),in.readLong())!=null)throw new IOException("Duplicate service counter");if(in.available()!=0)throw new IOException("Trailing house data");return new Native950HousingState(own,stage,style,land,privacy,revision,next,s,r,f,c);
        }catch(IllegalArgumentException e){throw new IOException("Invalid house state",e);}}
    public static void validateSaved(byte[] bytes)throws IOException{decode(bytes);}
    public static Native950HousingState get(Player p){if(p==null)return EMPTY;try{return decode(Native950FeatureState.stored(p).get(TAG));}catch(IOException e){throw new IllegalStateException("House save is invalid; retained for recovery",e);}}
    public Native950FeatureState prepared(Player p){return Native950FeatureState.stored(p).with(TAG,encode());}
    public void commit(Player p){prepared(p).commit(p);}
}
