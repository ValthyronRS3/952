package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.security.MessageDigest;

/** Exact, bidirectional cave links whose identities and approaches are proved against the 950 map. */
public final class Native950ObjectTransitions {
    private Native950ObjectTransitions() { }
    // The third cave opening (126999) is the NPC-only Trollgrav and is deliberately not linked.
    private static final Link[] LINKS = {
        new Link(126997,1135,1707,1,1,1133,1707,126998,1155,2024,0,3,1160,2026,
            "3c069a64e025b14875b11370cc6cee1b76c510001169ff97424ceaf2d4804c83"),
        new Link(126998,1155,2024,0,3,1160,2026,126997,1135,1707,1,1,1133,1707,
            "32dcf2e62ea4241e7837a2475aab3d373b566a8cbe8b80ca100954ba94d26dd5")
    };
    private static boolean verified;
    public static boolean accepts(WorldObject object,int option) { return option==1&&link(object)!=null; }
    public static WorldTile approach(WorldObject object,int option) {
        Link link=option==1?link(object):null;
        return link==null?null:new WorldTile(link.approachX,link.approachY,link.plane);
    }
    public static String use(Player player,WorldObject object,int option) {
        Link link=option==1?link(object):null;
        if(link==null)return "That passage is unavailable.";
        if(!player.isNative950()||!player.isActive()||player.hasFinished()||player.isDead()||player.isLocked()
                ||!Native950Mining.current(object)||!player.matches(approach(object,option)))
            return "Stand beside the cave opening before entering.";
        verifyCacheBindings();
        WorldTile target=new WorldTile(link.arrivalX,link.arrivalY,link.targetPlane);
        World.getRegion(target.getRegionId(),true);
        WorldObject other=World.getObjectWithSlot(new WorldTile(link.targetX,link.targetY,link.targetPlane),2);
        if(other==null||other.getId()!=link.targetId||other.getType()!=10||other.getRotation()!=link.targetRotation
                ||!World.isFloorFree(target.getPlane(),target.getX(),target.getY(),1))
            return "The other end of this passage is unavailable.";
        player.useStairs(-1,target,0,1);
        return null;
    }
    private static Link link(WorldObject object) {
        if(object==null||object.getType()!=10)return null;
        for(Link link:LINKS)if(object.getId()==link.id&&object.getX()==link.x&&object.getY()==link.y
                &&object.getPlane()==link.plane&&object.getRotation()==link.rotation)return link;
        return null;
    }
    public static synchronized void verifyCacheBindings() {
        if(verified)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Read-only 950 cache required");
        try {
            for(Link link:LINKS){
                byte[] raw=Cache.STORE.getIndexes()[16].getFile(link.id>>>8,link.id&255);
                if(raw==null||!link.sha256.equals(hex(MessageDigest.getInstance("SHA-256").digest(raw))))
                    throw new IllegalStateException("Cave opening identity changed: "+link.id);
                String[] options=com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(link.id).options;
                if(options==null||!"Enter".equals(options[0]))throw new IllegalStateException("Cave option changed");
            }
            verified=true;
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private static String hex(byte[] bytes){StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format("%02x",b&255));return s.toString();}
    private static final class Link {
        final int id,x,y,plane,rotation,approachX,approachY,targetId,targetX,targetY,targetPlane,targetRotation,arrivalX,arrivalY;
        final String sha256;
        Link(int id,int x,int y,int plane,int rotation,int approachX,int approachY,
                int targetId,int targetX,int targetY,int targetPlane,int targetRotation,int arrivalX,int arrivalY,String sha256){
            this.id=id;this.x=x;this.y=y;this.plane=plane;this.rotation=rotation;this.approachX=approachX;this.approachY=approachY;
            this.targetId=targetId;this.targetX=targetX;this.targetY=targetY;this.targetPlane=targetPlane;
            this.targetRotation=targetRotation;this.arrivalX=arrivalX;this.arrivalY=arrivalY;this.sha256=sha256;
        }
    }
}