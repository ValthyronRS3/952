package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.util.*;
import java.util.function.IntUnaryOperator;

/** Wiki Crystal tree37179106 / shard36609040 / geode37128444; actual seven mapped trees.
 * Shard ring placement and the unpublished base geode chance are approximations, documented in the audit.
 */
public final class Native950CrystalTrees {
    static final long PERIOD=7_200_000L,LIFE=720_000L,REGROW=39_000L;
    static final int[][] CENTRES={{2408,3474},{2576,3600},{2741,3457},{2929,3332},{2743,3193},{2579,3047},{2416,3180}};
    static IntUnaryOperator random=com.rs.utils.Utils::random;
    private static long period=Long.MIN_VALUE;
    private static int selected=-1;
    private static WorldObject original,active;
    private static final Map<String,Shard> shards=new LinkedHashMap<>();
    private static Object verified;
    static final class Shard { final WorldObject full;WorldObject depleted;long life,regrow;Shard(WorldObject full){this.full=full;} }
    private Native950CrystalTrees() {}
    public static void verify(){if(verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/crystal-trees-950.properties");verified=Cache.STORE;}
    /** Stable pseudorandom per-world rotation: restarting within a UTC window cannot reroll the tree. */
    static int index(long now){long window=Math.floorDiv(now,PERIOD);long seed=Long.getLong("valthyron952.crystalTreeSeed",950L);return new Random(window*0x9e3779b97f4a7c15L^seed).nextInt(CENTRES.length);}
    private static String key(WorldTile t){return t.getPlane()+":"+t.getX()+":"+t.getY();}
    public static void tick(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return;
        long now=Native950Dnd.now(),window=Math.floorDiv(now,PERIOD);
        if(window!=period){rotate(window,index(now));}
        for(Shard s:shards.values()){
            if(s.depleted!=null&&s.regrow<=now){if(World.getObjectWithType(s.depleted,10)==s.depleted){World.spawnObject(s.full);s.depleted=null;s.life=0;s.regrow=0;}}
            else if(s.depleted==null&&s.life>0&&s.life<=now&&World.getObjectWithType(s.full,10)==s.full){s.depleted=new WorldObject(s.full.getId()+3,10,s.full.getRotation(),s.full);s.regrow=now+REGROW;World.spawnObject(s.depleted);}
        }
    }
    static void rotate(long window,int next){
        verify();
        for(Shard s:shards.values()){WorldObject owned=s.depleted==null?s.full:s.depleted;if(World.getObjectWithType(owned,10)==owned)World.removeObject(owned);}
        shards.clear();if(active!=null&&World.getObjectWithType(active,10)==active)World.spawnObject(original);
        active=null;original=null;selected=next;period=window;int[] c=CENTRES[next];WorldTile tile=new WorldTile(c[0],c[1],0);World.getRegion(tile.getRegionId(),true);
        WorldObject tree=World.getObjectWithType(tile,10);
        if(tree==null||tree.getId()!=87533)throw new IllegalStateException("Mapped crystal tree is absent at "+c[0]+","+c[1]);
        original=tree;active=new WorldObject(87535,10,tree.getRotation(),tree);World.spawnObject(active);
        // Shards outside the mapped5x5 blocked tree base, with cardinal access gaps.
        for(int dx=-2;dx<=4;dx++)for(int dy=-2;dy<=4;dy++){
            if(dx!=-2&&dx!=4&&dy!=-2&&dy!=4||dx==1||dy==1)continue;
            WorldTile at=new WorldTile(c[0]+dx,c[1]+dy,0);World.getRegion(at.getRegionId(),true);
            if(World.getObjectWithType(at,10)!=null||!World.isFloorFree(0,at.getX(),at.getY(),1))continue;
            WorldObject shard=new WorldObject(87536+Math.floorMod(dx+dy,3),10,0,at);World.spawnObject(shard);shards.put(key(shard),new Shard(shard));
        }
    }
    public static boolean currentShard(WorldObject object){
        if(object==null)return false;tick();Shard s=shards.get(key(object));return s!=null&&s.depleted==null&&s.full==object&&World.getObjectWithType(object,10)==object;
    }
    // No log is produced; a bonus geode can fall to the ground when collection cannot fit.
    public static boolean canChop(Player p,WorldObject object){return currentShard(object);}
    public static void chopped(WorldObject object){if(currentShard(object)){Shard s=shards.get(key(object));if(s.life==0)s.life=Native950Dnd.now()+LIFE;}}
    public static boolean handles(WorldObject object,int option){if(object==null||option!=5||object.getPlane()!=0||object.getId()!=87533&&object.getId()!=87535)return false;for(int[] c:CENTRES)if(object.getX()==c[0]&&object.getY()==c[1])return true;return false;}
    static void look(Player p,WorldObject object){tick();if(!handles(object,5)||!Native950Woodcutting.current(object)||!p.withinDistance(object,16))return;
        if(object==active)p.sendMessage("This tree points to the heavens.");else {int[] c=CENTRES[selected];String ns=c[1]>object.getY()?"north":c[1]<object.getY()?"south":"",ew=c[0]>object.getX()?"east":c[0]<object.getX()?"west":"";p.sendMessage("The tree leans slightly toward the "+ns+(!ns.isEmpty()&&!ew.isEmpty()?"-":"")+ew+".");}}
    static WorldTile arrival(){tick();int[] c=CENTRES[selected];for(int[] d:new int[][]{{-3,1},{5,1},{1,-3},{1,5}}){WorldTile tile=new WorldTile(c[0]+d[0],c[1]+d[1],0);if(World.isFloorFree(0,tile.getX(),tile.getY(),1))return tile;}throw new IllegalStateException("No crystal-tree portal arrival");}
    /** Unpublished base rate uses the existing bird-nest approximation, 1/256 per chop attempt. */
    public static void rollGeode(Player p){int chance=100+Native950WoodcuttingBoosts.nestPercent(p);if(random.applyAsInt(25600)>=chance)return;
        if(!Native950WoodcuttingBox.collect(p,29558))World.addGroundItem(new Item(29558),new WorldTile(p),p,true,30,0,false);
        Native950LeaguesGlobal.crystalGeode(p);
        p.sendMessage("<col=fe0000>A geode falls out of the crystal tree.");
    }
    static Collection<Shard> allShards(){tick();return Collections.unmodifiableCollection(shards.values());}
}
