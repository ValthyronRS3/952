package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.concurrent.TimeUnit;

/** Real Region ledger, encrypted object update frames, and disposable persistence only. */
public final class Native950ObjectEditorAcceptance {
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
                Native950ObjectsView view=new Native950ObjectsView(Thread.currentThread(),packet->f.channel.write(packet));
                WorldTile empty=null;
                for(int x=3210;x<3230&&empty==null;x++)for(int y=3252;y<3270&&empty==null;y++){
                    WorldTile tile=new WorldTile(x,y,0);
                    if(World.isFloorFree(0,x,y)&&World.getObjectWithSlot(tile,2)==null)empty=tile;
                }
                require(empty!=null,"No empty editor fixture tile");
                f.player.setLocation(empty);World.updateEntityRegion(f.player);f.player.resetMasks();f.run(2);
                view.refresh(f.player);f.drain();f.output.clear();
                String added=command(f,"add","1341","10","0");
                require(added.startsWith("Placed"),added);
                WorldObject first=World.getObjectWithSlot(empty,2);
                require(first!=null&&first.getId()==1341,"Editor did not place selected cache object");
                view.refresh(f.player);f.drain();
                require(f.count(ServerPacket.LOC_ADD_CHANGE)>0,"Placement emitted no encrypted LOC_ADD_CHANGE");
                require(command(f,"rotate","1").startsWith("Rotation"),"Editor rotation refused");
                require(World.getObjectWithSlot(empty,2).getRotation()==1,"Rotation not applied");
                require(command(f,"rotate","4").startsWith("Object edit refused"),"Invalid rotation accepted");
                require(World.getObjectWithSlot(empty,2).getRotation()==1,"Refusal changed the world");
                persistence();
                require(command(f,"remove").startsWith("Removed"),"Removal refused");
                require(World.getObjectWithSlot(empty,2)==null,"Removal left object in scene");
                view.refresh(f.player);f.drain();
                require(f.count(ServerPacket.LOC_DEL)>0,"Removal emitted no encrypted LOC_DEL");
                require(command(f,"undo").startsWith("Undid"),"Undo removal refused");
                require(World.getObjectWithSlot(empty,2).getRotation()==1,"Undo removal lost object rotation");
                require(command(f,"undo").startsWith("Undid"),"Undo rotation refused");
                require(World.getObjectWithSlot(empty,2).getRotation()==0,"Undo rotation did not restore orientation");
                require(command(f,"undo").startsWith("Undid"),"Undo placement refused");
                require(World.getObjectWithSlot(empty,2)==null,"Undo placement retained object");

                WorldTile doorTile=new WorldTile(3207,3217,0);
                World.getRegion(doorTile.getRegionId(),true);
                WorldObject door=World.getObjectWithSlot(doorTile,0);
                require(door!=null&&door.getId()==12348,"Map original door changed");
                int originalMask=World.getMask(0,doorTile.getX(),doorTile.getY());
                f.player.setLocation(new WorldTile(3207,3216,0));World.updateEntityRegion(f.player);f.player.resetMasks();f.run(2);
                require(command(f,"select","0","1","0").startsWith("Selected"),"Select map original failed");
                require(command(f,"remove").startsWith("Removed"),"Removing map original failed");
                require(World.getObjectWithSlot(doorTile,0)==null,"Map original remained after removal");
                require(command(f,"undo").startsWith("Undid"),"Undo original removal failed");
                require(World.getObjectWithSlot(doorTile,0)==door,"Undo did not restore the actual original instance");
                require(World.getMask(0,doorTile.getX(),doorTile.getY())==originalMask,"Undo lost original collision");
                require(Native950ObjectEditor.snapshot().isEmpty(),"Undo left persistence overrides behind");
            }
            return null;
        }).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: editor add/select/rotate/remove/undo, original collision restoration, encrypted LOC frames,"
                +" atomic persistence roundtrip/previous backup, cache-pin corruption refusal; no live data file changed.");
    }
    private static void persistence()throws Exception {
        Path dir=Files.createTempDirectory("native950-editor-");
        Path file=dir.resolve("edits.json"),previous=dir.resolve("edits.json.previous");
        try {
            Collection<Native950ObjectEditor.Row> rows=Native950ObjectEditor.snapshot();
            Native950ObjectEditor.save(file,rows);
            require(Native950ObjectEditor.read(file).size()==1,"Saved edit roundtrip failed");
            Native950ObjectEditor.save(file,rows);
            require(Files.exists(previous),"Previous committed edit file was not backed up");
            String content=new String(Files.readAllBytes(file),StandardCharsets.UTF_8);
            String actual=rows.iterator().next().pin;
            Files.write(file,content.replace(actual,"bad-cache-pin").getBytes(StandardCharsets.UTF_8));
            try{Native950ObjectEditor.read(file);throw new AssertionError("Corrupt cache pin accepted");}
            catch(java.io.IOException expected){}
        } finally { Files.deleteIfExists(file);Files.deleteIfExists(previous);Files.deleteIfExists(dir); }
    }
    private static String command(Native950ProductionUiAcceptance.Fixture f,String...args) {
        return Native950ObjectEditor.command(f.player,args);
    }
    private static void require(boolean condition,String message) {if(!condition)throw new IllegalStateException(message);}
}