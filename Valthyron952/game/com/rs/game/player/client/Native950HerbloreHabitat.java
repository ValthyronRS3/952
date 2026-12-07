package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import io.netty.channel.Channel;
import java.util.*;

/** Personal Common, Amphibious, Igneous and Carrion jadinkos from actual planted Habitat requirements.
 * The ten parent actors and their per-player transform bits are authored by the paired cache.
 * Potion-dependent and tracking species, the Habitat tour and god combinations remain separate work.
 * Wandering (two tiles) and respawn (the existing Hunter timer) retain server policy: Wiki gives no exact timing.
 */
public final class Native950HerbloreHabitat {
    static final int PATCH=56685, X=2957, Y=2911;
    static final int[][] HOMES={{13109,2972,2925},{13110,2947,2924},{13111,2954,2931},{13112,2951,2932},{13113,2953,2934},
        {13114,2967,2923},{13115,2957,2921},{13116,2960,2926},{13117,2957,2917},{13118,2956,2924}};
    static final int[][] EXTRA={{13124,2946,2936,1,16155,1},{13128,2947,2933,1,16159,1},{13121,2950,2928,1,16152,1},{13123,2971,2927,1,16154,1},{13122,2971,2922,1,16153,1},{13129,2950,2920,1,16160,1},{13126,2964,2917,1,16157,1},{13127,2962,2916,1,16158,1},{13125,2965,2912,1,16156,1},{13136,2948,2884,2,16165,2},{13140,2948,2893,2,16169,2},{13133,2948,2897,2,16162,2},{13141,2955,2891,2,16170,2},{13138,2956,2895,2,16167,2},{13135,2964,2901,2,16164,2},{13134,2967,2898,2,16163,2},{13139,2968,2900,2,16168,2},{13137,2969,2897,2,16166,2},{13148,2946,2887,3,16175,1},{13152,2948,2886,3,16179,1},{13146,2949,2891,3,16173,1},{13147,2950,2886,3,16174,1},{13153,2956,2890,3,16180,1},{13151,2959,2893,3,16178,1},{13150,2963,2909,3,16177,1},{13145,2965,2895,3,16172,1},{13149,2970,2899,3,16176,1}};
    static final int[] CHILDREN={13119,13130,13143,13154},LEVELS={70,77,74,78};
    private static final Native950HunterCreatures.Row[] ROWS=new Native950HunterCreatures.Row[4];
    private static final Map<Player,Pool> POOLS=new IdentityHashMap<>();
    private static final Map<NPC,Slot> OWNED=new IdentityHashMap<>();
    private static Native950HunterCreatures.Row common;
    private Native950HerbloreHabitat() { }
    static void verify(){Native950QuestPinFile.verify("/native950/herblore-habitat-common-950.properties");}
    static boolean parent(int id){return id>=13109&&id<=13118||id>=13121&&id<=13129||id>=13133&&id<=13141||id>=13145&&id<=13153;}
    static int[] home(int i){return i<10?HOMES[i]:EXTRA[i-10];}
    static int kind(int i){return i<10?0:EXTRA[i-10][3];}
    static int bit(int i){return i<10?16141+i:EXTRA[i-10][4];}
    static int form(int i){return i<10?1:EXTRA[i-10][5];}
    static WorldObject patch(){World.getRegion(new WorldTile(X,Y,0).getRegionId(),true);WorldObject o=World.getObjectWithId(new WorldTile(X,Y,0),PATCH);return o!=null&&o.getType()==10&&o.getRotation()==3?o:null;}
    static boolean nearby(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive()
        &&p.getIndex()>0&&World.getPlayers().get(p.getIndex())==p&&p.getPlane()==0&&Math.abs(p.getX()-X)<=64&&Math.abs(p.getY()-Y)<=64&&!p.isAtDynamicRegion();}
    static boolean attracted(Player p){if(!nearby(p))return false;WorldObject o=patch();if(o==null)return false;Native950Farming.Plot a=Native950Farming.plot(p,o);
        return a.x==X&&a.y==Y&&a.plane==0&&!a.dead()&&!a.diseased()&&(a.seedId==19922||a.seedId==19927||a.seedId==19932);}
    static boolean crop(Player p,int id,int x,int y,int seed){WorldObject o=World.getObjectWithId(new WorldTile(x,y,0),id);if(o==null)return false;Native950Farming.Plot a=Native950Farming.plot(p,o);return a.x==x&&a.y==y&&a.plane==0&&a.seedId==seed&&!a.dead()&&!a.diseased()&&!a.chopped();}
    static boolean attracted(Player p,int species){if(!attracted(p))return false;if(species==0)return true;int feature=Native950HabitatFeatures.feature(p);Native950Farming.Plot flower=Native950Farming.plot(p,patch());
        if(species==1)return flower.seedId==19932&&feature==1&&crop(p,56562,2947,2905,19937);
        if(species==2)return flower.seedId==19932&&feature==4&&crop(p,56562,2947,2905,19937)&&crop(p,56667,2946,2912,5285);
        if(species==3)return flower.seedId==19927&&feature==7&&crop(p,56562,2947,2905,19942);return false;}
    private static final class Pool {final Player owner;final Channel channel;final Slot[] slots=new Slot[10+EXTRA.length];Pool(Player p){owner=p;channel=p.getRealChannel();for(int i=0;i<slots.length;i++)slots[i]=new Slot(this,i);}}
    private static final class Slot {final Pool pool;final int index;NPC actor;int remaining,published=-1;Slot(Pool p,int i){pool=p;index=i;}}
    static boolean current(Pool pool){return pool!=null&&POOLS.get(pool.owner)==pool&&pool.channel==pool.owner.getRealChannel()&&attracted(pool.owner);}
    public static boolean nativeDefinition(NPC n){Slot s=OWNED.get(n);if(s==null||s.actor!=n||!n.isNative950()||n.hasFinished()||!current(s.pool))return false;
        if(!attracted(s.pool.owner,kind(s.index)))return false;int[] h=home(s.index);return n.getId()==h[0]&&n.getPlane()==0&&Math.abs(n.getX()-h[1])<=2&&Math.abs(n.getY()-h[2])<=2;}
    public static boolean visible(Player viewer,NPC n){if(n==null)return true;Slot s=OWNED.get(n);return s==null?!(parent(n.getId())&&n.getPlane()==0&&Math.abs(n.getX()-X)<=64&&Math.abs(n.getY()-Y)<=64):s.pool.owner==viewer&&nativeDefinition(n);}
    static boolean isCommon(Native950HunterCreatures.Row row){return row!=null&&row==common;}
    static boolean isHabitat(Native950HunterCreatures.Row row){for(Native950HunterCreatures.Row r:ROWS)if(row!=null&&row==r)return true;return false;}
    static Native950HunterCreatures.Row common(){common=row(0);return common;}
    static Native950HunterCreatures.Row row(int kind){if(ROWS[kind]==null){Native950HunterCreatures.Row r=Native950HunterCreatures.forNpc(CHILDREN[kind]);if(r==null||r.level!=LEVELS[kind]+10)throw new IllegalStateException("Habitat jadinko cache roster changed");ROWS[kind]=new Native950HunterCreatures.Row(r.name,r.npcIds.clone(),r.trap,LEVELS[kind],r.xp,r.summoning,r.multiAgility,r.bait,r.baitRequired,r.caught,r.rewards);}if(kind==0)common=ROWS[0];return ROWS[kind];}
    static Native950HunterCreatures.Row creature(NPC n,Player owner,Native950HunterCreatures.Trap trap){if(n==null)return null;
        if(OWNED.containsKey(n)||parent(n.getId())&&n.getPlane()==0&&Math.abs(n.getX()-X)<=64&&Math.abs(n.getY()-Y)<=64){Slot s=OWNED.get(n);return s!=null&&(owner==null||s.pool.owner==owner)&&nativeDefinition(n)&&(trap==null||trap==Native950HunterCreatures.Trap.MARASAMAW)?row(kind(s.index)):null;}
        return trap==null?Native950HunterCreatures.forNpc(n.getId()):Native950HunterCreatures.forNpc(n.getId(),trap);}
    static void tick(Player p){if(!attracted(p)){onLogout(p);return;}verify();Native950HabitatFeatures.verify();Pool pool=POOLS.get(p);if(pool!=null&&pool.channel!=p.getRealChannel()){onLogout(p);pool=null;}if(pool==null){pool=new Pool(p);POOLS.put(p,pool);}
        for(Slot s:pool.slots){boolean active=attracted(p,kind(s.index));int value=active?form(s.index):0;if(s.published!=value){Native950DndTrackerVars.send(p,bit(s.index),value);s.published=value;}if(!active){remove(s);s.remaining=0;continue;}if(s.actor!=null&&!nativeDefinition(s.actor)){remove(s);s.remaining=0;}if(s.actor!=null)continue;if(s.remaining>0&&--s.remaining>0)continue;
            int[] h=home(s.index);NPCDefinitions d=NPCDefinitions.getNPCDefinitions(h[0]);NPC n=NPC.createNative950(h[0],new WorldTile(h[1],h[2],0),d.size);s.actor=n;OWNED.put(n,s);
            try{Native950World.getInstance().addAuthoredNpc(n,null,2);}catch(RuntimeException e){remove(s);throw e;}}
    }
    /** Returns true for a managed actor, including a stale one, so it never falls into generic global respawn. */
    static boolean captured(NPC n,int delay){Slot s=OWNED.get(n);if(s==null)return parent(n.getId())&&n.getPlane()==0&&Math.abs(n.getX()-X)<=64&&Math.abs(n.getY()-Y)<=64;if(!nativeDefinition(n))return true;remove(s);s.remaining=Math.max(1,delay);return true;}
    static NPC actor(Player p,int index){Pool s=POOLS.get(p);return s==null?null:s.slots[index].actor;}
    static void remove(Slot s){NPC n=s.actor;s.actor=null;if(n==null)return;OWNED.remove(n);Native950World.getInstance().removeAuthoredNpc(n);if(World.containsNPC(n))World.removeNative950Npc(n);}
    public static void onLogout(Player p){Pool pool=POOLS.remove(p);if(pool==null)return;for(Slot s:pool.slots)remove(s);if(p.getRealChannel()==pool.channel&&pool.channel.isActive())for(int i=0;i<pool.slots.length;i++)Native950DndTrackerVars.send(p,bit(i),0);}
    static void sweep(){for(Player p:new ArrayList<>(POOLS.keySet()))if(!current(POOLS.get(p)))onLogout(p);}
    static void reset(){for(Player p:new ArrayList<>(POOLS.keySet()))onLogout(p);}
}
