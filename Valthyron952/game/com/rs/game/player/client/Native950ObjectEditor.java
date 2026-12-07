package com.rs.game.player.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.utils.DataPaths;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * Local developer object editing in the real client viewport. Commands are reached only through
 * the existing loopback/devTools gate. Edits use Region's ordinary object/collision ledger.
 * The versioned native file is separate from legacy customObjectSpawns: all 23 shapes and explicit
 * removal records cannot be represented by that loader's six-shape enum.
 */
public final class Native950ObjectEditor {
    private static final String FILE = "map/native950ObjectEdits.json";
    private static final Object SESSION = new Object();
    private static final int MAX_EDITS = 512, MAX_UNDO = 100;
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, Row> rows;
    private Native950ObjectEditor() { }

    static final class Document { int version = 1; Row[] edits; }
    static final class Row {
        int id, x, y, plane, type, rotation, baseId, baseType, baseRotation;
        String pin, basePin;
        WorldObject object() { return id < 0 ? null : new WorldObject(id,type,rotation,x,y,plane); }
        WorldTile tile() { return new WorldTile(x,y,plane); }
        int slot() { return Region.OBJECT_SLOTS[type]; }
        String key() { return x + ":" + y + ":" + plane + ":" + slot(); }
    }
    private static final class Edit {
        final WorldTile tile; final int slot; final WorldObject before, after; final Row prior;
        Edit(WorldTile tile,int slot,WorldObject before,WorldObject after,Row prior) {
            this.tile=new WorldTile(tile);this.slot=slot;this.before=copy(before);this.after=copy(after);this.prior=prior;
        }
    }
    private static final class Session {
        WorldTile selected; WorldObject selectedObject; int slot; final Deque<Edit> undo = new ArrayDeque<>();
    }
    private static Session session(Player p) {
        Object value=p.getTemporaryAttributtes().get(SESSION);
        if(value instanceof Session)return (Session)value;
        Session s=new Session();p.getTemporaryAttributtes().put(SESSION,s);return s;
    }
    private static WorldObject copy(WorldObject o) { return o==null?null:new WorldObject(o); }

    /** Arguments after ";;nxt objedit"; no caller-supplied filesystem path is accepted. */
    public static String command(Player player,String[] args) {
        if(!Native950Production.Recipe.ready(player))return "Stand still before editing objects.";
        try {
            load(); Session s=session(player);
            if(args.length==0)return "Object editor: add <id> [shape] [rotation], select [dx dy slot], rotate <0-3>, remove, undo, save. Select uses offsets from your tile.";
            switch(args[0]) {
                case "add": {
                    if(args.length<2||args.length>4)return "Usage: ;;nxt objedit add <id> [shape] [rotation]";
                    int id=Integer.parseInt(args[1]),shape=args.length>2?Integer.parseInt(args[2]):-1;
                    int rotation=args.length>3?Integer.parseInt(args[3]):0;
                    ObjectDefinitions d=definition(id);
                    shape=Native950DiagnosticSpawns.selectShape(d.shapes,d.models,shape);
                    validateObject(id,shape,rotation,player.getX(),player.getY(),player.getPlane());
                    int slot=Region.OBJECT_SLOTS[shape];
                    WorldObject before=current(player,slot);
                    if(before!=null)return "Select and remove the existing object before placing another in its slot.";
                    edit(s,player,slot,new WorldObject(id,shape,rotation,player));
                    return "Placed object "+id+"; use rotate, remove, undo or save.";
                }
                case "select": {
                    if(args.length!=1&&args.length!=4)return "Usage: ;;nxt objedit select [dx dy slot]";
                    int dx=args.length==1?0:Integer.parseInt(args[1]),dy=args.length==1?0:Integer.parseInt(args[2]);
                    int slot=args.length==1?2:Integer.parseInt(args[3]);
                    if(Math.abs(dx)>16||Math.abs(dy)>16||slot<0||slot>3)return "Select offsets must be -16..16 and slot 0..3.";
                    WorldTile tile=new WorldTile(player.getX()+dx,player.getY()+dy,player.getPlane());
                    WorldObject selected=current(tile,slot);
                    if(selected==null)return "No object occupies that scene slot.";
                    s.selected=tile;s.selectedObject=copy(selected);s.slot=slot;
                    return "Selected "+selected.getDefinitions().name+" ("+selected.getId()+"), shape "+selected.getType()+", rotation "+selected.getRotation()+".";
                }
                case "rotate": {
                    if(args.length!=2)return "Usage: ;;nxt objedit rotate <0-3>";
                    WorldObject selected=selected(player,s);
                    int rotation=Integer.parseInt(args[1]);
                    validateObject(selected.getId(),selected.getType(),rotation,selected.getX(),selected.getY(),selected.getPlane());
                    edit(s,selected,s.slot,new WorldObject(selected.getId(),selected.getType(),rotation,selected));
                    return "Rotation set to "+rotation+".";
                }
                case "remove": {
                    if(args.length!=1)return "Usage: ;;nxt objedit remove";
                    WorldObject selected=selected(player,s);edit(s,selected,s.slot,null);
                    return "Removed the selected object; undo restores it.";
                }
                case "undo": {
                    if(args.length!=1)return "Usage: ;;nxt objedit undo";
                    if(s.undo.isEmpty())return "There is no object edit to undo.";
                    Edit edit=s.undo.peek();
                    if(!same(current(edit.tile,edit.slot),edit.after))return "That object changed after your edit; undo refused.";
                    apply(edit.tile,edit.slot,edit.before);s.undo.pop();
                    String key=key(edit.tile,edit.slot);
                    if(edit.prior==null)rows.remove(key);else rows.put(key,edit.prior);
                    s.selected=new WorldTile(edit.tile);s.selectedObject=copy(edit.before);s.slot=edit.slot;
                    return "Undid the last object edit.";
                }
                case "save":
                    if(args.length!=1)return "Usage: ;;nxt objedit save";
                    save(DataPaths.path(FILE),rows.values());
                    return "Saved "+rows.size()+" object edits. They will load with their regions after restart.";
                default:return "Unknown editor command. Use ;;nxt objedit.";
            }
        } catch(Exception invalid) { return "Object edit refused: "+invalid.getMessage(); }
    }
    private static WorldObject selected(Player player,Session s) {
        if(s.selected==null||s.selected.getPlane()!=player.getPlane()||!player.withinDistance(s.selected,16))
            throw new IllegalArgumentException("Select a nearby object first");
        WorldObject o=current(s.selected,s.slot);
        if(o==null||!same(o,s.selectedObject))throw new IllegalArgumentException("The selected object changed; select it again");
        return o;
    }
    private static void edit(Session s,WorldTile tile,int slot,WorldObject desired) {
        String key=key(tile,slot);
        if(!rows.containsKey(key)&&rows.size()>=MAX_EDITS)throw new IllegalStateException("Editor limit is "+MAX_EDITS+" changed slots");
        WorldObject before=current(tile,slot);
        Row prior=rows.get(key), row=row(tile,slot,desired,before);
        apply(tile,slot,desired);
        if(s.undo.size()==MAX_UNDO)s.undo.removeLast();
        s.undo.push(new Edit(tile,slot,before,desired,prior));
        s.selected=new WorldTile(tile);s.selectedObject=copy(desired);s.slot=slot;
        WorldObject original=original(tile,slot);
        if(same(original,desired))rows.remove(key);else rows.put(key,row);
    }
    private static Row row(WorldTile tile,int slot,WorldObject desired,WorldObject before) {
        WorldObject base=original(tile,slot);
        Row r=new Row();r.id=desired==null?-1:desired.getId();r.x=tile.getX();r.y=tile.getY();r.plane=tile.getPlane();
        r.type=desired!=null?desired.getType():before.getType();r.rotation=desired!=null?desired.getRotation():before.getRotation();
        r.baseId=base==null?-1:base.getId();r.baseType=base==null?-1:base.getType();r.baseRotation=base==null?-1:base.getRotation();
        r.pin=r.id<0?"":pin(r.id);r.basePin=base==null?"":pin(base.getId());return r;
    }
    private static String key(WorldTile tile,int slot) { return tile.getX()+":"+tile.getY()+":"+tile.getPlane()+":"+slot; }
    private static WorldObject current(WorldTile tile,int slot) {
        if(tile.getX()<0||tile.getY()<0||tile.getX()>16383||tile.getY()>16383)throw new IllegalArgumentException("Tile outside the map");
        return World.getRegion(tile.getRegionId(),true).getObjectWithSlot(tile.getPlane(),tile.getXInRegion(),tile.getYInRegion(),slot);
    }
    private static WorldObject original(WorldTile tile,int slot) {
        WorldObject[] originals=World.getRegion(tile.getRegionId(),true).getAllObjects(tile.getPlane(),tile.getXInRegion(),tile.getYInRegion());
        if(originals!=null)for(WorldObject object:originals)if(object!=null&&Region.OBJECT_SLOTS[object.getType()]==slot)return object;
        return null;
    }
    /** Region.spawnObject first restores a removed original, so restore that baseline explicitly. */
    private static void apply(WorldTile tile,int slot,WorldObject desired) {
        Region region=World.getRegion(tile.getRegionId(),true);
        WorldObject removed=region.getRemovedObjectWithSlot(tile.getPlane(),tile.getXInRegion(),tile.getYInRegion(),slot);
        if(removed!=null)World.spawnObject(removed);
        WorldObject actual=current(tile,slot);
        if(same(actual,desired))return;
        if(desired==null) { if(actual!=null)World.removeObject(actual); }
        else {
            WorldObject base=original(tile,slot);
            // Use the actual original instance when restoring it, so Region retires its override ledger.
            World.spawnObject(same(base,desired)?base:new WorldObject(desired));
        }
        if(!same(current(tile,slot),desired))throw new IllegalStateException("Region did not retain the requested edit");
    }
    private static boolean same(WorldObject a,WorldObject b) {
        return a==null||b==null?a==b:a.getId()==b.getId()&&a.getType()==b.getType()&&a.getRotation()==b.getRotation()
                &&a.matches(b);
    }
    private static ObjectDefinitions definition(int id) {
        if(id<0||Cache.STORE.getIndexes()[16].getFile(id>>>8,id&255)==null)throw new IllegalArgumentException("Missing object definition "+id);
        ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(id);
        if(!d.loaded||d.transforms!=null)throw new IllegalArgumentException("Use a concrete cache object, not variable forms");
        return d;
    }
    private static void validateObject(int id,int type,int rotation,int x,int y,int plane) {
        if(type<0||type>22||rotation<0||rotation>3||plane<0||plane>3)throw new IllegalArgumentException("Invalid shape, rotation or plane");
        ObjectDefinitions d=definition(id);
        Native950DiagnosticSpawns.selectShape(d.shapes,d.models,type);
        int w=(rotation&1)==0?d.sizeX:d.sizeY,h=(rotation&1)==0?d.sizeY:d.sizeX;
        if(!Native950DiagnosticSpawns.fits(new WorldTile(x,y,plane),w,h))throw new IllegalArgumentException("Object footprint is outside the map");
    }
    private static String pin(int id) {
        try {
            byte[] raw=Cache.STORE.getIndexes()[16].getFile(id>>>8,id&255);
            if(raw==null)throw new IllegalArgumentException("Missing definition "+id);
            StringBuilder result=new StringBuilder();
            for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))result.append(String.format("%02x",b&255));
            return result.toString();
        } catch(java.security.NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
    static Collection<Row> snapshot() throws java.io.IOException { load(); return new ArrayList<>(rows.values()); }
    private static void load() throws java.io.IOException {
        if(rows!=null)return;
        rows=read(DataPaths.path(FILE));
    }
    static Map<String,Row> read(Path path) throws java.io.IOException {
        Map<String,Row> loaded=new LinkedHashMap<>();
        if(!Files.exists(path))return loaded;
        if(Files.size(path)>1024*1024)throw new java.io.IOException("Object edit file exceeds 1 MiB");
        Document d=JSON.fromJson(new String(Files.readAllBytes(path),StandardCharsets.UTF_8),Document.class);
        if(d==null||d.version!=1||d.edits==null||d.edits.length>MAX_EDITS)throw new java.io.IOException("Invalid object edit document");
        for(Row r:d.edits) {
            if(r==null||r.type<0||r.type>22||r.rotation<0||r.rotation>3||r.x<0||r.x>16383||r.y<0||r.y>16383
                    ||r.plane<0||r.plane>3||r.id< -1||r.baseId< -1)
                throw new java.io.IOException("Invalid object edit row");
            if(r.id>=0) { validateObject(r.id,r.type,r.rotation,r.x,r.y,r.plane);if(!pin(r.id).equals(r.pin))throw new java.io.IOException("Edited object cache identity changed"); }
            if(r.baseId>=0&&(r.baseType<0||r.baseType>22||Region.OBJECT_SLOTS[r.baseType]!=r.slot()
                    ||r.baseRotation<0||r.baseRotation>3||!pin(r.baseId).equals(r.basePin)))throw new java.io.IOException("Original object identity changed");
            if(loaded.put(r.key(),r)!=null)throw new java.io.IOException("Duplicate edited scene slot");
        }
        return loaded;
    }
    static void save(Path path,Collection<Row> rows) throws java.io.IOException {
        Document d=new Document();d.edits=rows.toArray(new Row[rows.size()]);
        byte[] bytes=(JSON.toJson(d).replace("\r\n","\n").replace("\n","\r\n")+"\r\n").getBytes(StandardCharsets.UTF_8);
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path temporary=Files.createTempFile(path.toAbsolutePath().getParent(),"object-edits-",".tmp");
        try {
            Files.write(temporary,bytes);
            // Preserve the last committed file before replacing it; writing is triggered only by save.
            if(Files.exists(path))Files.copy(path,path.resolveSibling(path.getFileName()+".previous"),StandardCopyOption.REPLACE_EXISTING);
            try { Files.move(temporary,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
            catch(AtomicMoveNotSupportedException unsupported) { Files.move(temporary,path,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporary); }
    }
    public static int populateRegion(int regionId) {
        try {
            load();int added=0;
            for(Row r:rows.values())if(r.tile().getRegionId()==regionId) {
                WorldObject base=original(r.tile(),r.slot());
                if(r.baseId<0?base!=null:base==null||base.getId()!=r.baseId||base.getType()!=r.baseType||base.getRotation()!=r.baseRotation)
                    throw new IllegalStateException("Original map placement changed for editor slot "+r.key());
                apply(r.tile(),r.slot(),r.object());added++;
            }
            return added;
        } catch(Exception invalid) {
            System.err.println("[Valthyron952] Object editor persistence refused: "+invalid.getMessage());return 0;
        }
    }
}