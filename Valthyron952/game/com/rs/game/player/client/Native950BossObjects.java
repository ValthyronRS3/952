package com.rs.game.player.client;

import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Pinned, battle-owned arena objects with boss-clock expiry and idempotent teardown. */
final class Native950BossObjects {
    interface Handle { void remove(); void replace(int id); void animate(int sequence); WorldObject object(); boolean live(); }
    private static final Map<Native950BossBattle,List<Owned>> OBJECTS=new IdentityHashMap<Native950BossBattle,List<Owned>>();
    private static final Map<Native950BossBattle,List<Hidden>> HIDDEN=new IdentityHashMap<>();
    /** Hide an existing pinned map object until this battle closes. No guessed empty object definition. */
    static Handle hide(Native950BossBattle battle,int expectedId,int type,WorldTile sourceTile){
        if(battle==null||battle.closed()||sourceTile==null)throw new IllegalArgumentException("A map hide needs a live battle");
        requireAllowed(battle,"LOC",expectedId);
        WorldTile tile=battle.tile(sourceTile);
        if(tile==null||battle.arena()==null||!battle.arena().contains(tile)||type<0||type>=Region.OBJECT_SLOTS.length)throw new IllegalArgumentException("Map hide lies outside its arena");
        World.getRegion(tile.getRegionId(),true);
        WorldObject original=World.getObjectWithSlot(tile,Region.OBJECT_SLOTS[type]);
        if(original==null||original.getId()!=expectedId||original.getType()!=type||World.isSpawnedObject(original))throw new IllegalStateException("Map hide expected original "+expectedId+" at "+tile);
        for(List<Hidden> rows:HIDDEN.values())for(Hidden h:rows)if(!h.removed&&h.object==original)throw new IllegalStateException("Map object already hidden by a battle");
        Hidden h=new Hidden(battle,original);HIDDEN.computeIfAbsent(battle,b->new ArrayList<>()).add(h);battle.mutateObject(()->{if(!battle.closed()&&!h.removed){if(World.getObjectWithSlot(original,Region.OBJECT_SLOTS[type])!=original)throw new IllegalStateException("Map hide lost its original");World.removeObject(original);h.installed=true;}});return h;
    }
    private static final class Hidden implements Handle{
        final Native950BossBattle battle;final WorldObject object;boolean removed,installed;
        Hidden(Native950BossBattle b,WorldObject o){battle=b;object=o;}
        public void remove(){if(removed)return;removed=true;List<Hidden> rows=HIDDEN.get(battle);if(rows!=null){rows.remove(this);if(rows.isEmpty())HIDDEN.remove(battle);}battle.mutateObject(()->{if(installed&&(battle.instance()==null||!battle.instance().released())&&World.getObjectWithSlot(object,Region.OBJECT_SLOTS[object.getType()])==null)World.spawnObject(object);});}
        public void replace(int id){throw new IllegalStateException("Restore a hidden map object before replacing it");}
        public void animate(int sequence){throw new IllegalStateException("A hidden map object cannot animate");}
        public WorldObject object(){return object;}public boolean live(){return !removed&&installed&&!battle.closed();}
    }
    private Native950BossObjects() { }

    static Handle place(Native950BossBattle battle,int id,int type,int rotation,WorldTile sourceTile,int lifetimeTicksOr0) {
        if(battle==null || battle.closed())throw new IllegalStateException("An arena object needs an open battle");
        if(type<0 || type>=Region.OBJECT_SLOTS.length || rotation<0 || rotation>3 || lifetimeTicksOr0<0)
            throw new IllegalArgumentException("Invalid arena object shape, rotation or lifetime");
        requireAllowed(battle,"LOC",id);
        WorldTile tile=battle.tile(sourceTile);
        if(tile==null)throw new IllegalArgumentException("Arena object source lies outside the instance");
        return placeAt(battle,id,type,rotation,tile,lifetimeTicksOr0);
    }
    /** A rotated object anchor already resolved by its palette, bounded to the owning battle and instance. */
    static Handle placeAt(Native950BossBattle battle,int id,int type,int rotation,WorldTile tile,int lifetimeTicksOr0){
        if(battle==null||battle.closed()||tile==null||battle.arena()==null||!battle.arena().contains(tile)||battle.instance()!=null&&!battle.instance().containsTile(tile))throw new IllegalArgumentException("Object anchor is outside its live battle");
        if(type<0||type>=Region.OBJECT_SLOTS.length||rotation<0||rotation>3||lifetimeTicksOr0<0)throw new IllegalArgumentException("Invalid arena object placement");
        requireAllowed(battle,"LOC",id);
        final Owned owned=new Owned(battle,new WorldObject(id,type,rotation,tile));
        List<Owned> rows=OBJECTS.get(battle);
        if(rows==null)OBJECTS.put(battle,rows=new ArrayList<Owned>());
        rows.add(owned);
        try {
            battle.mutateObject(() -> owned.install());
            if(lifetimeTicksOr0>0)owned.expiry=battle.after(lifetimeTicksOr0,"arena object "+id,b -> owned.remove());
        } catch(RuntimeException|Error failure) { owned.remove(); throw failure; }
        return owned;
    }
    static void battleClosed(Native950BossBattle battle) {
        List<Hidden> hidden=HIDDEN.get(battle);if(hidden!=null)for(Hidden h:new ArrayList<>(hidden))h.remove();
        List<Owned> rows=OBJECTS.get(battle);
        if(rows!=null)for(Owned owned:new ArrayList<Owned>(rows))owned.remove();
    }
    private static void requireAllowed(Native950BossBattle battle,String kind,int id) {
        if(id<0 || !Native950BossPresentation.allows(battle.owner().key(),kind,id))
            throw new IllegalArgumentException("Unpinned "+kind+" "+id+" for "+battle.owner().key());
    }
    private static final class Owned implements Handle {
        final Native950BossBattle battle;
        WorldObject object, previous;
        Native950BossBattle.Timer expiry;
        boolean removed, installed;
        Owned(Native950BossBattle battle,WorldObject object){this.battle=battle;this.object=object;}
        int slot(){return Region.OBJECT_SLOTS[object.getType()];}
        boolean scenePresent(){return battle.instance()==null || !battle.instance().released();}
        void install(){
            if(removed || battle.closed() || !scenePresent())return;
            World.getRegion(object.getRegionId(),true);
            previous=World.getObjectWithSlot(object,slot());
            // Two arena handles must never restore each other's stale overlays.
            for(List<Owned> rows:OBJECTS.values())for(Owned other:rows)
                if(other!=this && other.installed && !other.removed && other.object==previous)
                    throw new IllegalStateException("Arena object slot is already owned by a battle: previous="+previous.getId()+" next="+object.getId()+" tile="+object);
            World.spawnObject(object);installed=true;
        }
        public void remove(){
            if(removed)return;removed=true;
            if(expiry!=null)expiry.cancel();
            List<Owned> rows=OBJECTS.get(battle);
            if(rows!=null){rows.remove(this);if(rows.isEmpty())OBJECTS.remove(battle);}
            battle.mutateObject(() -> {
                if(!installed || !scenePresent())return;
                if(World.getObjectWithSlot(object,slot())!=object)return;
                World.removeObject(object);
                // World.removeObject restores original map objects itself. Restore any prior authored object too.
                if(previous!=null && World.getObjectWithSlot(previous,slot())!=previous)World.spawnObject(previous);
                installed=false;
            });
        }
        public void replace(int id){
            if(removed || battle.closed())throw new IllegalStateException("Arena object was removed");
            requireAllowed(battle,"LOC",id);
            battle.mutateObject(() -> {
                if(removed || battle.closed() || !scenePresent())return;
                if(installed && World.getObjectWithSlot(object,slot())!=object)throw new IllegalStateException("Arena object lost its slot");
                WorldObject replacement=new WorldObject(id,object.getType(),object.getRotation(),object);
                World.spawnObject(replacement);object=replacement;installed=true;
            });
        }
        public void animate(int sequence){
            if(!live())throw new IllegalStateException("Arena object is not live");
            requireAllowed(battle,"LOCSEQ",sequence);
            Native950BossPresentation.locAnim(object,sequence);
        }
        public WorldObject object(){return object;}
        public boolean live(){return !removed && installed && !battle.closed() && scenePresent() && World.getObjectWithSlot(object,slot())==object;}
    }
}