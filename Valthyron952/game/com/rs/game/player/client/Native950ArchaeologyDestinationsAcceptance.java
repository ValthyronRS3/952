package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.filestore.io.InputStream;
import com.rs.game.*;
import com.rs.utils.Utils;
import java.nio.file.Paths;
/** Reads actual950 map rectangles, terrain and DB86; never starts a listener or saves an account. */
public final class Native950ArchaeologyDestinationsAcceptance {
 private static int checks;
 static void check(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 static void at(WorldTile t,int x,int y,int p,String why){check(t!=null&&t.getX()==x&&t.getY()==y&&t.getPlane()==p,why);}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950ArchaeologyDestinations.verify();
  at(map(28,4418,3443),3714,1651,0,"Moonrise Wiki display converts through actual world-map section");
  at(map(28,3921,4259),5457,2339,0,"Orthen Wiki display converts through actual world-map section");
  at(map(28,3920,4266),5456,2346,0,"Sharrigan same native coordinate frame");
  at(map(735,1784,1296),1784,1296,0,"Senntisten map735 is native and must not receive a guessed offset");
  int[][] expected={{3336,3378,0},{3345,3194,0},{3271,3505,0},{3697,3207,0},{1784,1296,0},{2680,3403,0},{2409,2825,0},{5457,2339,0},{3428,3699,0},{3714,1651,0}};
  for(int i=0;i<expected.length;i++){int[] e=expected[i];String name=Native950ArchaeologyDestinations.SITES[i];WorldTile t=Native950ArchaeologyDestinations.site(name);at(t,e[0],e[1],e[2],"Exact published entrance "+name);terrain(t,name);}
  int[] levels={5,42,20,70,76,90,60,73,52};String[] names={"Kharid-et","Everlight","Infernal Source","Stormguard Citadel","Warforge","Orthen","Senntisten","Daemonheim","Moonrise"};check(Native950ArchaeologyMapUi.count()==9,"Nine actual DB86 site cards");for(int i=0;i<levels.length;i++)check(names[i].equals(Native950ArchaeologyMapUi.name(i))&&levels[i]==Native950ArchaeologyMapUi.level(i),"Authored level requirement "+names[i]);
  int[][] collectors={{3342,3384,0},{3183,3417,0},{2962,3346,0},{2923,9701,0},{2991,700,2},{2548,2852,0},{3213,2957,0},{2893,3415,0},{3088,3254,0},{5456,2346,0},null,{3257,3454,2},{2957,3511,0}};
  for(int i=0;i<collectors.length;i++){WorldTile t=Native950ArchaeologyDestinations.collector(i);int[] e=collectors[i];if(e==null){check(t==null,"Unlisted Giles has no invented destination");continue;}at(t,e[0],e[1],e[2],"Collector legacy index "+i);terrain(t,"collector "+i);}
  check(Native950ArchaeologyDestinations.site("Missing Dig Site")==null&&Native950ArchaeologyDestinations.site(null)==null,"Unknown names do not fall back to an unrelated excavation");check(Native950ArchaeologyDestinations.collector(-1)==null&&Native950ArchaeologyDestinations.collector(13)==null,"Unknown collector indices refused");
  System.out.println("PASS native Archaeology destinations: "+checks+" checks; ten entrance anchors, twelve collector arrivals, paired map transforms, current Lowse interior, collision-safe nearby landing and nine exact native level gates.");System.exit(0);
 }
 static void terrain(WorldTile t,String label){int arc=Utils.getMapArchiveId(t.getX()>>6,t.getY()>>6);check(arc>=0&&Cache.STORE.getIndexes()[5].fileExists(arc,0),"Actual map archive "+label);World.getRegion(t.getRegionId(),true);WorldTile free=Native950ArchaeologyTravel.landing(t);check(World.isFloorFree(free.getPlane(),free.getX(),free.getY(),1)&&free.getPlane()==t.getPlane()&&Math.abs(free.getX()-t.getX())<=8&&Math.abs(free.getY()-t.getY())<=8,"Reachable collision-safe landing "+label);}
 static WorldTile map(int file,int displayX,int displayY){byte[] data=Cache.STORE.getIndexes()[23].getFile(0,file);InputStream in=new InputStream(data);in.readString();in.readString();in.readInt();in.readInt();in.readUnsignedByte();in.readUnsignedByte();in.readUnsignedByte();int count=in.readUnsignedByte();WorldTile result=null;
  for(int i=0;i<count;i++){int plane=in.readUnsignedByte(),sx=in.readUnsignedShort(),sy=in.readUnsignedShort(),ex=in.readUnsignedShort(),ey=in.readUnsignedShort(),dx=in.readUnsignedShort(),dy=in.readUnsignedShort(),dex=in.readUnsignedShort(),dey=in.readUnsignedShort();if(displayX>=dx&&displayX<=dex&&displayY>=dy&&displayY<=dey){check(ex-sx==dex-dx&&ey-sy==dey-dy,"Authored source/display rectangles same size");result=new WorldTile(sx+displayX-dx,sy+displayY-dy,plane);}}
  check(in.getOffset()==data.length,"Exact world-map record consumption "+file);return result;
 }
}
