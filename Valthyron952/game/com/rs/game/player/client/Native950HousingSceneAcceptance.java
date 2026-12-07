package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.player.Player;import io.netty.channel.embedded.EmbeddedChannel;import java.nio.file.Paths;
/** Exhaustive current catalog geometry checks; disposable actors, no profile reads/writes. */
public final class Native950HousingSceneAcceptance {
 static int checks;static void check(boolean b,String message){if(!b)throw new AssertionError(message);checks++;}
 static long firstPrepareNanos,totalEditNanos,maxEditNanos;static int edits;
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Native950HousingCatalog.verifyCacheBindings();verifyPlotTerrain();verifyLandscapeTerrain();Native950World.getInstance().execute(()->{Player p=Player.createNative950("housing-scene-acceptance",new WorldTile(3222,3218,0),new EmbeddedChannel());p.setActive(true);p.setRunning(true);World.addNative950Player(p,1);World.updateEntityRegion(p);
  try{
   boolean checkedScenery=false;
   for(Native950HousingCatalog.Room d:Native950HousingCatalog.rooms())for(int rotation=0;rotation<4;rotation++){
    Native950HousingState.Room room=new Native950HousingState.Room(1,d.kind,16,16,0,rotation,0,true,new int[4]);
    Native950HousingState s=Native950HousingState.EMPTY.withOwned(true).putRoom(room);
    long prepareStarted=System.nanoTime();Native950HousingScene.Prepared ready=Native950HousingScene.prepare(p,s);long prepareNanos=System.nanoTime()-prepareStarted;
    if(firstPrepareNanos==0)firstPrepareNanos=prepareNanos;else{totalEditNanos+=prepareNanos;maxEditNanos=Math.max(maxEditNanos,prepareNanos);edits++;}
    Native950Instances.Instance i=Native950HousingScene.install(p,ready);
    if(p.getNextWorldTile()!=null){p.setLocation(p.getNextWorldTile());p.setNextWorldTile(null);World.updateEntityRegion(p);p.loadMapRegions();}
    if(!checkedScenery){verifyLandscape(p,i);checkedScenery=true;}
    check(spawned(i).size()>4,"Room walls missing "+d.name+" rotation "+rotation);
    verifyFloor(room,Native950HousingScene.roomObjects(room,0));
    java.util.List<com.rs.network.protocol.modern950.Native950Packets.Packet> floorFrames=new java.util.ArrayList<>();
    Native950ObjectsView floorView=new Native950ObjectsView(Thread.currentThread(),floorFrames::add);floorView.refresh(p);
    int publishedFloorCount=0;for(WorldObject floorObject:spawned(i))if(floorObject.getType()==22){publishedFloorCount++;
     check(World.getObjectWithSlot(floorObject,3)==floorObject,"floor survives authoritative object slot lookup");
     byte[] expected=com.rs.network.protocol.modern950.Native950Packets.objectAdd(floorObject.getId(),22,floorObject.getRotation(),floorObject.getX()&7,floorObject.getY()&7).payload();
     boolean sent=false;for(com.rs.network.protocol.modern950.Native950Packets.Packet frame:floorFrames)if(frame.type()==com.rs.network.protocol.modern950.Native950Packets.objectAdd(floorObject.getId(),22,floorObject.getRotation(),floorObject.getX()&7,floorObject.getY()&7).type()&&java.util.Arrays.equals(expected,frame.payload()))sent=true;
     check(sent,"floor is published as an actual LOC_ADD_CHANGE packet");
    }check(publishedFloorCount==1,"floor is in the prepared scene for "+d.name+" rotation "+rotation+" actual="+publishedFloorCount);
    check(Native950HousingScene.baseX(p)==(i.regionId()>>8)*64+152&&Native950HousingScene.baseY(p)==(i.regionId()&255)*64+200,"saved north plot retains its authored landscape position");
    check(!World.isFloorFree(1,Native950HousingScene.baseX(p)+2,Native950HousingScene.baseY(p)+2),"unsupported upper floor blocked");
    check(Native950HousingScene.previewRoom(p,d.kind,true).size()>4,"room ghost preview has geometry");
   }
   verifyAcrossSquares(p);
   // Both halves of a two-tile south doorway must obey the chosen door mode.
   for(int mode=0;mode<=2;mode++){
    Native950HousingState.Room room=new Native950HousingState.Room(1,1,16,16,0,0,0,false,new int[]{mode,0,0,0});
    Native950HousingState s=Native950HousingState.EMPTY.withOwned(true).putRoom(room);
    Native950HousingScene.refresh(p,s);
    int bx=Native950HousingScene.baseX(p)+16,by=Native950HousingScene.baseY(p)+16;
    check(World.checkWalkStep(0,bx+3,by,0,-1,1)==(mode==0),"first doorway tile mode "+mode);
    check(World.checkWalkStep(0,bx+4,by,0,-1,1)==(mode==0),"second doorway tile mode "+mode);
    WorldObject doorway=World.getObjectWithSlot(new WorldTile(bx+3,by,0),0);
    check(doorway.getId()==(mode==0?Native950HousingScene.DOORWAY:mode==1?Native950HousingScene.WINDOW:Native950HousingScene.SOLID)&&doorway.getDefinitions().configId==Native950HousingScene.BUILD_VARP,"doorway is the build-mode multi-loc for mode "+mode);
    com.rs.cache.loaders.ObjectDefinitions shown=com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(doorway.getDefinitions().transforms[0]);
    int facade=shown.models[0][0];
    check(facadeContains(facade,100,700)==(mode==2),"window mode has a real opening; solid wall fills it");
    check(facadeContains(facade,450,700),"all doorway modes retain their side jamb");
   }
   Native950HousingState s=Native950HousingState.EMPTY.withOwned(true).putRoom(new Native950HousingState.Room(1,1,20,20,0,0,0,false,new int[4])).withTutorial(2);
   Native950HousingScene.refresh(p,s);
   check(Native950HousingScene.instance(p).npcs().size()==1,"tutorial Alfred appears");
   Object alfred=Native950HousingScene.instance(p).npcs().get(0);
   WorldTile alfredTile=(WorldTile)alfred,arrival=Native950HousingScene.instance(p).entryTile();
   check(alfredTile.getY()==arrival.getY()&&alfredTile.getX()>arrival.getX()&&alfredTile.getX()<=arrival.getX()+8,"Alfred spawns beside the plot arrival rather than in the southwest ocean square");
   Native950HousingScene.refresh(p,s.withTutorial(3));
   check(Native950HousingScene.instance(p).npcs().get(0)==alfred,"Alfred preserves stable identity on edits");
   Native950HousingScene.refresh(p,s.withTutorial(11));
   check(Native950HousingScene.instance(p).npcs().isEmpty(),"Alfred leaves after tutorial");
   Native950HousingScene.Prepared first=Native950HousingScene.prepare(p,s.withTutorial(11));
   Native950HousingScene.refresh(p,s.withTutorial(11));
   try{Native950HousingScene.install(p,first);throw new AssertionError("stale preparation accepted");}catch(IllegalStateException expected){check(true,"stale prepared edit refused");}
   Native950Instances.releaseAll();
   for(Native950HousingCatalog.Furniture d:Native950HousingCatalog.furniture()){
    Native950HousingState furnitureState=Native950HousingState.EMPTY.withOwned(true).putFurniture(new Native950HousingState.Furniture(1,d.itemId,0,0,0,0));
    check(Native950HousingScene.objects(furnitureState).get(0).getId()==d.objectId,"Furniture binding "+d.name);
   }
  }finally{Native950Instances.releaseAll();World.removeNative950Player(p);}
  return null;}).get(60,java.util.concurrent.TimeUnit.SECONDS);
  System.out.println("Landscape preparation ms: initial="+(firstPrepareNanos/1000000L)+" edits="+edits+" mean="+(totalEditNanos/Math.max(1,edits)/1000000L)+" max="+(maxEditNanos/1000000L));
  System.out.println("PASS: "+checks+" housing scene checks; complete coastal scenery, multi-square overlays, all room shapes x4rotations, floor bounds, preview geometry and furniture definitions.");System.exit(0);
 }
 static java.util.List<WorldObject> spawned(Native950Instances.Instance i){java.util.List<WorldObject> objects=new java.util.ArrayList<>();for(Native950InstanceRegion region:i.regions().values())objects.addAll(region.getSpawnedObjects());return objects;}
 /** Every chunk of the landscape reaches the client; only the player's own plot is replaced. */
 static void verifyLandscape(Player p,Native950Instances.Instance i){
  check(i.regions().size()==25&&i.template().widthChunks==40&&i.template().heightChunks==40,"all 25 authored map squares are allocated");
  com.rs.network.protocol.modern950.Native950DynamicScene.Palette palette=i.palette();
  for(int z=0;z<4;z++)for(int x=0;x<40;x++)for(int y=0;y<40;y++){
   int entry=palette.entry(z,x,y);
   check(entry==com.rs.network.protocol.modern950.Native950DynamicScene.paletteEntry(488+x,248+y,z,0),"coast, mountain, plot and upper planes use contiguous source chunks");
  }
  int preserved=0;
  for(int rx=61;rx<=65;rx++)for(int ry=31;ry<=35;ry++){
   Region source=World.getRegion((rx<<8)|ry,true);if(source.getAllObjects()==null)continue;
   for(WorldObject original:source.getAllObjects()){
    if(original.getX()>=4056&&original.getX()<4104&&original.getY()>=2184&&original.getY()<2232)continue;
    int slot=Region.OBJECT_SLOTS[original.getType()];
    if(source.getObjectWithSlot(original.getPlane(),original.getXInRegion(),original.getYInRegion(),slot)!=original)continue;
    WorldTile at=i.localTile(original.getX()-3904,original.getY()-1984,original.getPlane());
    WorldObject copy=World.getObjectWithSlot(at,slot);
    check(copy!=null&&copy.getId()==original.getId()&&copy.getType()==original.getType()&&copy.getRotation()==original.getRotation(),"authored scenery outside the house plot is preserved");preserved++;
   }
  }
  check(preserved>18000,"coastal scenery is populated, not just a larger grass rectangle");
  WorldObject portal=World.getObjectWithSlot(i.localTile(168,167,0),2);
  check(portal!=null&&portal.getId()==139140,"authored Homestead portal remains beside the central hub");
  check(Native950Housing.accepts(p,portal,2)&&Native950Housing.accepts(p,portal,3),"private house residents can use the restored portal exit and visit options");
  for(int z=1;z<4;z++){WorldTile unsupported=i.localTile(120,250,z);check(!World.isFloorFree(z,unsupported.getX(),unsupported.getY()),"unbuilt upper landscape planes cannot be walked on");}
 }
 /** The private plot crosses a map-square edge at local plot x40. Rooms and furniture must not repeat per square. */
 static void verifyAcrossSquares(Player p){
  Native950HousingState state=Native950HousingState.EMPTY.withOwned(true)
      .putRoom(new Native950HousingState.Room(1,1,36,16,0,0,0,false,new int[4]))
      .putRoom(new Native950HousingState.Room(2,1,36,16,1,0,0,false,new int[4]));
  Native950HousingCatalog.Furniture furniture=null;for(Native950HousingCatalog.Furniture d:Native950HousingCatalog.furniture())if(d.shape==10&&d.width<=2&&d.height<=2){furniture=d;break;}
  check(furniture!=null,"small furniture fixture exists");
  state=state.putFurniture(new Native950HousingState.Furniture(3,furniture.itemId,44,30,0,0));byte[] before=state.encode();
  Native950HousingScene.refresh(p,state);Native950Instances.Instance i=Native950HousingScene.instance(p);int bx=Native950HousingScene.baseX(p),by=Native950HousingScene.baseY(p);
  java.util.Map<String,WorldObject> expected=new java.util.LinkedHashMap<>();for(WorldObject local:Native950HousingScene.objects(state))expected.put(local.getPlane()+":"+local.getX()+":"+local.getY()+":"+Region.OBJECT_SLOTS[local.getType()],local);
  check(spawned(i).size()==expected.size(),"house overlay is emitted once across map squares");
  java.util.Set<Integer> squares=new java.util.HashSet<>();
  for(WorldObject local:expected.values()){WorldTile at=new WorldTile(bx+local.getX(),by+local.getY(),local.getPlane());WorldObject actual=World.getObjectWithSlot(at,Region.OBJECT_SLOTS[local.getType()]);
   check(actual!=null&&actual.getId()==local.getId()&&actual.getType()==local.getType()&&actual.getRotation()==local.getRotation(),"saved room or furniture exists at its unchanged plot coordinates");squares.add(at.getRegionId());}
  check(squares.size()==2,"room and furniture actually span two map squares");
  check(World.checkWalkStep(1,bx+39,by+19,1,0,1),"supported upper room remains walkable across the map-square seam");
  check(!World.isFloorFree(1,bx+44,by+19),"upper floor ends at the room boundary");
  check(java.util.Arrays.equals(before,state.encode()),"landscape rebuild preserves durable house contents");
 }
 /** Independent cache terrain evidence: the mountain is present and the perimeter is ocean, not missing chunks. */
 static void verifyLandscapeTerrain(){
  int oceanBorder=0,maxHeight=0;
  for(int rx=61;rx<=65;rx++)for(int ry=31;ry<=35;ry++){
   byte[] raw=Cache.STORE.getIndexes()[5].getFile(com.rs.utils.Utils.getMapArchiveId(rx,ry),3);
   check(raw!=null,"authored coastal map square exists");com.rs.network.io.InputStream in=new com.rs.network.io.InputStream(raw,true);
   check(in.readInt()==0x6a616778&&in.readUnsignedByte()==1,"modern landscape terrain format");
   for(int z=0;z<4;z++)for(int x=0;x<64;x++)for(int y=0;y<64;y++){
    int flags=in.readUnsignedByte(),overlay=-1,height=-1;if((flags&1)!=0){in.readUnsignedByte();overlay=in.readUnsignedSmart();}
    if((flags&2)!=0)in.readUnsignedByte();if((flags&4)!=0)in.readUnsignedSmart();if((flags&8)!=0)height=in.readUnsignedShort();
    if(z!=0)continue;maxHeight=Math.max(maxHeight,height);int wx=rx*64+x,wy=ry*64+y;
    if(wx==3904||wx==4223||wy==1984||wy==2303){check(overlay==112,"complete landscape ends in authored ocean");oceanBorder++;}
   }
  }
  check(oceanBorder==1276&&maxHeight==504,"entire coastal perimeter and mountain peak are retained");
 }
 /** Test actual facade triangles at eye level, independently of guessed loc IDs or names. */
 static boolean facadeContains(int model,int z,int y){
  byte[] raw=Cache.STORE.getIndexes()[47].getFile(model,0);java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(raw).order(java.nio.ByteOrder.LITTLE_ENDIAN);
  b.position(9);int flags=b.get()&255,format=b.get()&255;b.getShort();int vertices=b.getInt();
  check(raw[1]==5&&flags==1&&format==0,"known modern static doorway geometry");
  int[][] xyz=new int[vertices][3];for(int n=0;n<vertices;n++)for(int a=0;a<3;a++)xyz[n][a]=b.getShort();
  b.position(b.position()+vertices*14);boolean contains=false;
  for(int mesh=0;mesh<(raw[3]&255);mesh++){b.get();b.getInt();b.getShort();b.get();int n=b.getShort()&65535;int[] ids=new int[n];for(int i=0;i<n;i++)ids[i]=b.getShort()&65535;
   for(int i=0;i<n;i+=3){int[] a=xyz[ids[i]],c=xyz[ids[i+1]],d=xyz[ids[i+2]];double det=(c[1]-d[1])*(a[2]-d[2])+(d[2]-c[2])*(a[1]-d[1]);if(det==0)continue;
    double first=((c[1]-d[1])*(z-d[2])+(d[2]-c[2])*(y-d[1]))/det,second=((d[1]-a[1])*(z-d[2])+(a[2]-d[2])*(y-d[1]))/det;
    if(first>=0&&second>=0&&first+second<=1)contains=true;
   }
  }return contains;
 }
 /** Inspect primary OB3 mesh coordinates, not merely shape22 or an internally-consistent packet. */
 static void verifyFloor(Native950HousingState.Room room,java.util.List<WorldObject> objects){
  int count=0;for(WorldObject o:objects)if(o.getType()==22){count++;check(o.getPlane()==room.z,"floor is on the occupied plane, not floating above it");
   com.rs.cache.loaders.ObjectDefinitions d=o.getDefinitions();int model=-1;for(int n=0;n<d.shapes.length;n++)if(d.shapes[n]==22)model=d.models[n][0];
   byte[] raw=Cache.STORE.getIndexes()[47].getFile(model,0);java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(raw).order(java.nio.ByteOrder.LITTLE_ENDIAN);
   check(raw[1]==5,"verified OB3v5 floor geometry");b.position(9);int flags=b.get()&255,format=b.get()&255;b.getShort();int vertices=b.getInt();check((flags&1)!=0&&format==0&&vertices>=4&&vertices<100000,"bounded concrete floor vertices");
   int[] min={Integer.MAX_VALUE,Integer.MAX_VALUE,Integer.MAX_VALUE},max={Integer.MIN_VALUE,Integer.MIN_VALUE,Integer.MIN_VALUE};for(int n=0;n<vertices;n++)for(int axis=0;axis<3;axis++){int value=b.getShort();min[axis]=Math.min(min[axis],value);max[axis]=Math.max(max[axis],value);}
   check(max[1]-min[1]<=4&&max[0]-min[0]>=2048&&max[2]-min[2]>=2048,"flat whole-room floor, not a vertical wall tile");
   Native950HousingCatalog.Room shape=Native950HousingCatalog.room(room.kind);int minTileX=shape.size,minTileY=shape.size,maxTileX=0,maxTileY=0;
   for(int x=0;x<shape.size;x++)for(int y=0;y<shape.size;y++)if(shape.contains(x,y,room.rotation)){minTileX=Math.min(minTileX,x);minTileY=Math.min(minTileY,y);maxTileX=Math.max(maxTileX,x+1);maxTileY=Math.max(maxTileY,y+1);}
   int lx=min[0],ux=max[0],ly=min[2],uy=max[2];switch(o.getRotation()){case 1:lx=min[2];ux=max[2];ly=-max[0];uy=-min[0];break;case 2:lx=-max[0];ux=-min[0];ly=-max[2];uy=-min[2];break;case 3:lx=-max[2];ux=-min[2];ly=min[0];uy=max[0];break;}
   int width=(o.getRotation()&1)==0?d.sizeX:d.sizeY,height=(o.getRotation()&1)==0?d.sizeY:d.sizeX;
   int cx=(o.getX()-room.x)*512+width*256,cy=(o.getY()-room.y)*512+height*256;
   check(cx+lx==minTileX*512&&cx+ux==maxTileX*512&&cy+ly==minTileY*512&&cy+uy==maxTileY*512,"rotated mesh bounds and native anchor cover exactly the room footprint: "+shape.name+" rotation "+room.rotation);

  }check(count==1,"exactly one native floor mesh per room");
 }
 /** Collision-free does not mean visually empty: the old plot had opaque overlays on upper planes. */
 static void verifyPlotTerrain(){
  int sx=Native950HousingScene.GRASS_CHUNK_X*8,sy=Native950HousingScene.GRASS_CHUNK_Y*8;
  for(int rx=sx>>6;rx<=(sx+47)>>6;rx++)for(int ry=sy>>6;ry<=(sy+47)>>6;ry++){
   byte[] raw=Cache.STORE.getIndexes()[5].getFile(com.rs.utils.Utils.getMapArchiveId(rx,ry),3);
   com.rs.network.io.InputStream in=new com.rs.network.io.InputStream(raw,true);
   check(in.readInt()==0x6a616778&&in.readUnsignedByte()==1,"modern source terrain format");int paintedUpper=0;
   for(int z=0;z<4;z++)for(int x=0;x<64;x++)for(int y=0;y<64;y++){
    int flags=in.readUnsignedByte(),overlay=-1,underlay=-1;
    if((flags&1)!=0){in.readUnsignedByte();overlay=in.readUnsignedSmart();}
    if((flags&2)!=0)in.readUnsignedByte();if((flags&4)!=0)underlay=in.readUnsignedSmart();if((flags&8)!=0)in.readUnsignedShort();
    int wx=rx*64+x,wy=ry*64+y;
    if(z>0&&wx>=sx&&wx<sx+48&&wy>=sy&&wy<sy+48&&(overlay>=0||underlay>=0))paintedUpper++;
   }
   check(paintedUpper==0,"plot upper planes must not contain a solid terrain canopy");
  }
 }

}
