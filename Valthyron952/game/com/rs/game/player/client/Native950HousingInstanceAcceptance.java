package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950DynamicScene;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;

/** Disposable real-cache checks for shared POH scenes; no sockets or character stores. */
public final class Native950HousingInstanceAcceptance {
    private static int checks;
    public static void main(String[] args) throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("cache required");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Player owner=player("pohinstanceowner",1,3222,3218), guest=player("pohinstanceguest",2,3223,3218);
        WorldTile ownerBack=new WorldTile(owner), guestBack=new WorldTile(guest);
        try {
            Native950Instances.Template t=Native950Instances.Template.local("housing-instance-acceptance",new WorldTile(12,12,0),
                new Native950Instances.Copy(241,632,1,1,0,1,1,0,0),
                new Native950Instances.Copy(241,632,1,1,0,2,1,0,0));
            Native950Instances.Instance i=Native950Instances.enter(owner,t);
            eq(Native950Instances.savedPositionOf(owner),ownerBack,"pending owner entry checkpoints outside");
            arrive(owner);
            require(Native950Instances.join(guest,i),"guest admitted to same scene");
            eq(Native950Instances.savedPositionOf(guest),guestBack,"pending guest entry checkpoints own outside tile");
            arrive(guest);
            require(i.players().size()==2 && Native950Instances.of(guest)==i && Native950Instances.ownedBy(guest)==null,"membership differs from ownership");
            require(!Native950Instances.join(guest,i),"duplicate admission rejected");
            require(Native950Instances.scene(guest,7)!=null,"guest gets dynamic scene");
            require(i.palette().entry(0,1,1)==i.palette().entry(0,2,1),"same source chunk copied twice");
            require(i.entryTile().getXInRegion()==12,"destination-local entry is exact");
            require(!World.isFloorFree(0,i.localTile(0,0,0).getX(),i.localTile(0,0,0).getY()),"unmapped border remains blocked");
            Native950InstanceRegion original=i.region();
            try {Native950Instances.rebuild(i,t,r->{throw new IllegalStateException("expected invalid furniture");});throw new AssertionError("invalid build accepted");}
            catch(IllegalStateException expected){require(expected.getMessage().contains("expected"),"invalid decorator rejected");}
            require(i.region()==original && World.getRegions().get(i.regionId())==original,"failed rebuild keeps old region");
            Native950Instances.rebuild(i,t,r->{
                WorldTile tile=i.localTile(12,12,0);
                r.forceGetRegionMap().getMasks()[0][12][12]|=0x40000;
            });
            // Blocked entry must be rejected before publication, so the path above must not complete.
            throw new AssertionError("blocked entry accepted");
        } catch (IllegalStateException blockedEntry) {
            require(blockedEntry.getMessage().contains("entry is blocked"),"blocked replacement entry rejected");
            Native950Instances.Instance i=Native950Instances.of(owner);
            Native950InstanceRegion before=i.region();
            Native950Instances.rebuild(i,i.template(),r->{});
            require(i.region()!=before,"prepared region atomically replaces old region");
            require(i.region().getPlayerIndexes().contains(1)&&i.region().getPlayerIndexes().contains(2),"member region indexes survive rebuild");
            require(owner.consumeNative950MapRefresh()&&guest.consumeNative950MapRefresh(),"all members request scene refresh");
            Native950Instances.onLogout(guest);
            eq(guest,guestBack,"guest logout returns independently");
            require(!i.released()&&Native950Instances.of(guest)==null&&Native950Instances.of(owner)==i,"guest logout keeps owner's house");
            require(Native950Instances.join(guest,i),"guest can revisit");arrive(guest);
            Native950Instances.onLogout(owner);
            eq(owner,ownerBack,"owner logout returns owner");eq(guest,guestBack,"owner logout evacuates guest");
            require(i.released()&&Native950Instances.of(owner)==null&&Native950Instances.of(guest)==null,"owner logout clears all membership");
            require(World.getRegions().get(i.regionId())==null,"owner logout releases scene");
            // Test owner teleport/death after member admission but before guest movement.
            i=Native950Instances.enter(owner,i.template());arrive(owner);require(Native950Instances.join(guest,i),"second pending guest admitted");
            owner.setLocation(new WorldTile(3225,3218,0));World.updateEntityRegion(owner);Native950Instances.sweep(owner);
            eq(guest,guestBack,"owner departure cancels pending guest entry");require(guest.getNextWorldTile()==null,"pending guest cannot arrive in released scene");
            require(owner.getX()==3225,"owner departure preserves chosen outside destination");
            require(Native950Instances.liveCount()==0,"no live scenes leaked");
        } finally {Native950Instances.releaseAll();World.removeNative950Player(owner);World.removeNative950Player(guest);}
        System.out.println("PASS: "+checks+" housing instance checks: shared scene, guest checkpoints, atomic collision refresh, member indexes, logout and owner departure safety.");
        System.exit(0);
    }
    private static Player player(String name,int index,int x,int y){Player p=Player.createNative950(name,new WorldTile(x,y,0),new EmbeddedChannel());p.setActive(true);p.setRunning(true);World.addNative950Player(p,index);World.updateEntityRegion(p);return p;}
    private static void arrive(Player p){p.setLocation(p.getNextWorldTile());p.setNextWorldTile(null);World.updateEntityRegion(p);p.loadMapRegions();}
    private static void eq(WorldTile a,WorldTile b,String why){require(a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane(),why);}
    private static void require(boolean b,String why){if(!b)throw new AssertionError(why);checks++;}
}
