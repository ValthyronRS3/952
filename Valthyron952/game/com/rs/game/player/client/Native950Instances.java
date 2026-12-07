package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Native950InstanceRegion;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950DynamicScene;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Owner, lifetime and address space for instanced map squares on the native 950 world.
 *
 * <p>An instance is <b>one map square</b> ({@link Native950InstanceRegion}) whose chunks are copied
 * from the real world map, published to an owner and explicitly admitted guests by the derived {@code REBUILD_REGION}
 * packet ({@link Native950DynamicScene}). The same palette drives both sides, so the client's
 * scene and the server's collision can never disagree about which source chunk a tile came from.
 *
 * <h2>Ownership</h2>
 * One owner per instance and at most one instance membership per player. Guests carry their own return tiles and checkpoints; owner departure evacuates every guest before releasing the square. Everything that can separate a
 * player from an instance releases it:
 * <ul>
 * <li><b>leave</b> - {@link #leave(Player)} walks the owner back to the tile they entered from;</li>
 * <li><b>logout or disconnect</b> - {@link #onLogout(Player)} from {@code Native950Session.close},
 *     which also moves the saved position back outside, so a relogin never resumes inside a square
 *     that no longer exists;</li>
 * <li><b>death, teleport, lodestone, anything else that moves the player</b> - {@link #sweep(Player)}
 *     runs every tick from the session and releases the instance as soon as the owner is no longer
 *     standing in its region, so no content has to remember to call anything;</li>
 * <li><b>a fresh world</b> - {@link #releaseAll()}, which walks every live owner back outside
 *     before it frees their square. Nothing wires it to a shutdown hook today; the two acceptance
 *     programs call it, and it is safe to call at any time.</li>
 * </ul>
 *
 * <h2>What is saved</h2>
 * An instance square exists only while the instance does, and the login path refuses a saved
 * position whose map square has no group in cache index 5 ({@code Native950World.attachOnWorld}) -
 * which is exactly what an instance square is, by {@link #allocate()}. A checkpoint taken while
 * the owner stands inside one would therefore lock that character out of the world on the next
 * login, and a kill or a crash can take a checkpoint at any tick. So nothing ever checkpoints an
 * instance tile: {@link #savedPositionOf(Player)} substitutes the tile the owner will be put back
 * on, and {@code Native950Interactions.saveSnapshot} is the one place that asks. The engine's
 * live position is untouched - only what is written to the profile changes.
 *
 * <h2>Leaks</h2>
 * Releasing an instance removes its NPCs through the authored-population channel that already
 * exists ({@code Native950World.addAuthoredNpc} / {@code removeAuthoredNpc}) rather than a second
 * roster, drops the {@link Native950InstanceRegion} out of {@code World.getRegions()} - which takes
 * its ground items and objects with it - and frees the map square for the next instance. A square
 * is only ever allocated where the 950 cache has <b>no map group at all</b>, so an instance can
 * never be laid over live world content, and a crash that skipped a release would at worst leak a
 * void square rather than corrupt a real one.
 *
 * <p>World thread only, like the other native world registries.
 */
public final class Native950Instances {

    /** Region X of the first square that may hold an instance. 0 and 127 are left alone. */
    private static final int MIN_REGION_X = 1;
    private static final int MAX_REGION_X = 126;
    private static final int MIN_REGION_Y = 1;
    private static final int MAX_REGION_Y = 254;

    private static final Map<String, Instance> BY_OWNER = new LinkedHashMap<String, Instance>();
    private static final Map<String, Instance> BY_MEMBER = new LinkedHashMap<String, Instance>();
    private static final Map<Integer, Instance> BY_REGION = new LinkedHashMap<Integer, Instance>();

    private Native950Instances() { }

    // ------------------------------------------------------------------ template

    /** One rectangle of source chunks copied into the instance square. */
    public static final class Copy {
        public final int sourceChunkX, sourceChunkY, widthChunks, heightChunks;
        public final int sourcePlane, destinationPlane, rotation;
        public final int destinationChunkX, destinationChunkY;

        public Copy(int sourceChunkX, int sourceChunkY, int widthChunks, int heightChunks,
                    int sourcePlane, int destinationChunkX, int destinationChunkY,
                    int destinationPlane, int rotation) {
            this(sourceChunkX,sourceChunkY,widthChunks,heightChunks,sourcePlane,destinationChunkX,destinationChunkY,destinationPlane,rotation,8);
        }
        /** Multi-square source copy; dimensions bounded to four squares per axis. */
        public static Copy extended(int sx,int sy,int w,int h,int sp,int dx,int dy,int dp,int r) {
            return new Copy(sx,sy,w,h,sp,dx,dy,dp,r,32);
        }
        /** Continuous Elite Dungeon maps may span up to six map squares per axis. */
        public static Copy dungeon(int sx,int sy,int w,int h,int sp,int dx,int dy,int dp,int r) {
            return new Copy(sx,sy,w,h,sp,dx,dy,dp,r,48);
        }
        private Copy(int sourceChunkX,int sourceChunkY,int widthChunks,int heightChunks,int sourcePlane,
                     int destinationChunkX,int destinationChunkY,int destinationPlane,int rotation,int maximum) {
            if (widthChunks < 1 || heightChunks < 1)
                throw new IllegalArgumentException("A copy must cover at least one chunk");
            if (destinationChunkX < 0 || destinationChunkY < 0
                    || destinationChunkX + widthChunks > maximum
                    || destinationChunkY + heightChunks > maximum)
                throw new IllegalArgumentException("A copy exceeds its destination chunk bounds");
            if (sourcePlane < 0 || sourcePlane > 3 || destinationPlane < 0 || destinationPlane > 3)
                throw new IllegalArgumentException("Planes 0..3 required");
            if (rotation < 0 || rotation > 3) throw new IllegalArgumentException("Rotation 0..3 required");
            this.sourceChunkX = sourceChunkX; this.sourceChunkY = sourceChunkY;
            this.widthChunks = widthChunks; this.heightChunks = heightChunks;
            this.sourcePlane = sourcePlane; this.destinationPlane = destinationPlane;
            this.rotation = rotation;
            this.destinationChunkX = destinationChunkX; this.destinationChunkY = destinationChunkY;
        }

        /** True when this copy's source rectangle contains that world tile. */
        public boolean contains(WorldTile tile) {
            if (tile.getPlane() != sourcePlane) return false;
            int chunkX = tile.getX() >> 3, chunkY = tile.getY() >> 3;
            return chunkX >= sourceChunkX && chunkX < sourceChunkX + widthChunks
                    && chunkY >= sourceChunkY && chunkY < sourceChunkY + heightChunks;
        }
    }

    /** A named instance layout: what to copy, and where a player entering it stands. */
    public static final class Template {
        public final String name;
        private final List<Copy> copies;
        private final WorldTile entry;
        private final boolean localEntry;
        public final int widthChunks,heightChunks;
        /** Shared scenes survive their owner's departure while guests remain; timed scenes also survive when empty. */
        public final boolean sharedLifetime;
        /** Timed scenes are kept until their owner expires them through {@link Native950Instances#expire(Instance)}. */
        public final boolean timedLifetime;

        public Template(String name, WorldTile entry, Copy... copies) {
            this(name, entry, false, copies);
        }

        /** Destination-local entry avoids ambiguous repeated source chunks (POH floors). */
        public static Template local(String name, WorldTile localEntry, Copy... copies) {
            return new Template(name, localEntry, true, copies);
        }

        public static Template shared(String name,WorldTile localEntry,Copy... copies) {
            return new Template(name,localEntry,true,true,copies);
        }
        /**
         * A rejoinable, content-timed scene. Membership is shared, and the empty square remains allocated until its
         * owner expires it. The boss clock, rather than wall time or a world scheduler, owns that lifetime.
         */
        public static Template timed(String name, WorldTile localEntry, Copy... copies) {
            return new Template(name, localEntry, true, true, true, copies);
        }
        /**
         * Timed scene whose address space is fixed up front ({@code widthChunks}/{@code heightChunks},
         * multiples of 8). Unmapped chunks stay {@link Native950DynamicScene#SKIP} until
         * {@link Native950Instances#materialize(Instance, Copy...)} fills them - Daemonheim fog of war.
         */
        public static Template timedBounded(String name, WorldTile localEntry, int widthChunks, int heightChunks, Copy... copies) {
            return new Template(name, localEntry, true, true, true, widthChunks, heightChunks, copies);
        }
        private Template(String name, WorldTile entry, boolean localEntry, Copy... copies) {
            this(name,entry,localEntry,false,copies);
        }
        private Template(String name, WorldTile entry, boolean localEntry,boolean sharedLifetime, Copy... copies) {
            this(name, entry, localEntry, sharedLifetime, false, copies);
        }
        private Template(String name, WorldTile entry, boolean localEntry, boolean sharedLifetime,
                         boolean timedLifetime, Copy... copies) {
            this(name, entry, localEntry, sharedLifetime, timedLifetime, -1, -1, copies);
        }
        private Template(String name, WorldTile entry, boolean localEntry, boolean sharedLifetime,
                         boolean timedLifetime, int boundWidthChunks, int boundHeightChunks, Copy... copies) {
            if (name == null || name.isEmpty()) throw new IllegalArgumentException("A template needs a name");
            if (copies == null || copies.length == 0)
                throw new IllegalArgumentException("A template must copy at least one rectangle");
            if (timedLifetime && !sharedLifetime)
                throw new IllegalArgumentException("A timed template must have shared membership");
            this.name = name;
            this.copies = Collections.unmodifiableList(new ArrayList<Copy>(java.util.Arrays.asList(copies)));
            if (entry == null) throw new IllegalArgumentException("An entry tile is required");
            this.entry = new WorldTile(entry);
            this.localEntry = localEntry;this.sharedLifetime=sharedLifetime;this.timedLifetime=timedLifetime;
            int width=0,height=0;
            for(Copy c:this.copies){width=Math.max(width,c.destinationChunkX+c.widthChunks);height=Math.max(height,c.destinationChunkY+c.heightChunks);}
            int autoW=(width+7)/8*8, autoH=(height+7)/8*8;
            if (boundWidthChunks < 0) { widthChunks = autoW; heightChunks = autoH; }
            else {
                if (boundWidthChunks < 8 || boundHeightChunks < 8 || (boundWidthChunks & 7) != 0 || (boundHeightChunks & 7) != 0)
                    throw new IllegalArgumentException("Bounded template dimensions must be multiples of 8");
                if (boundWidthChunks < autoW || boundHeightChunks < autoH)
                    throw new IllegalArgumentException("Bounded template is smaller than its copies");
                widthChunks = boundWidthChunks; heightChunks = boundHeightChunks;
            }
            boolean covered = false;
            for (Copy copy : this.copies) {
                if (!localEntry && copy.contains(this.entry)) covered = true;
                if (localEntry && entry.getPlane() == copy.destinationPlane
                        && entry.getX() >= copy.destinationChunkX * 8
                        && entry.getY() >= copy.destinationChunkY * 8
                        && entry.getX() < (copy.destinationChunkX + copy.widthChunks) * 8
                        && entry.getY() < (copy.destinationChunkY + copy.heightChunks) * 8) covered = true;
            }
            if (!covered)
                throw new IllegalArgumentException("The entry tile " + entry.getX() + "," + entry.getY()
                        + "," + entry.getPlane() + " of template " + name + " is outside every copied rectangle");
        }

        public List<Copy> copies() { return copies; }
        public WorldTile entry() { return new WorldTile(entry); }
        public boolean hasLocalEntry() { return localEntry; }
        public boolean isTimed() { return timedLifetime; }
    }

    // ------------------------------------------------------------------ instance

    public static final class Instance {
        private final String owner;
        private Template template;
        private final int regionId;
        private Native950InstanceRegion region;
        private Map<Integer,Native950InstanceRegion> regions;
        private WorldTile returnTile;
        private final List<NPC> npcs = new ArrayList<NPC>();
        private final Map<String, Member> members = new LinkedHashMap<String, Member>();
        private boolean released;

        private Instance(String owner, Template template, int regionId,
                         Map<Integer,Native950InstanceRegion> regions, WorldTile returnTile) {
            this.owner = owner; this.template = template; this.regionId = regionId;
            this.regions=regions;this.region=regions.get(regionId); this.returnTile = new WorldTile(returnTile);
        }

        public String owner() { return owner; }
        public Template template() { return template; }
        public int regionId() { return regionId; }
        public Native950InstanceRegion region() { return region; }
        public WorldTile returnTile() { return new WorldTile(returnTile); }
        public void setReturnTile(Player player,WorldTile tile){
            if(released||!contains(player))throw new IllegalStateException("Live instance member required");validateReturnTile(tile);
            members.put(key(player),new Member(player,tile));if(isOwner(player))returnTile=new WorldTile(tile);
        }
        public boolean released() { return released; }
        public List<NPC> npcs() { return Collections.unmodifiableList(new ArrayList<NPC>(npcs)); }

        /** The palette exactly as the client will be told it. */
        public Native950DynamicScene.Palette palette() {
            Native950DynamicScene.Palette palette=new Native950DynamicScene.Palette(region.getBaseChunkX(),region.getBaseChunkY(),template.widthChunks,template.heightChunks);
            for(Native950InstanceRegion r:regions.values())for(int z=0;z<4;z++)for(int x=0;x<8;x++)for(int y=0;y<8;y++){
                int e=r.paletteEntry(z,x,y);if(e==Native950DynamicScene.SKIP)continue;
                palette.put(z,r.getBaseChunkX()-region.getBaseChunkX()+x,r.getBaseChunkY()-region.getBaseChunkY()+y,
                    Native950DynamicScene.entryChunkX(e),Native950DynamicScene.entryChunkY(e),Native950DynamicScene.entryPlane(e),Native950DynamicScene.entryRotation(e));
            }return palette;
        }
        public boolean containsTile(WorldTile tile){return tile!=null&&regions.containsKey(tile.getRegionId());}
        public Map<Integer,Native950InstanceRegion> regions(){return Collections.unmodifiableMap(regions);}
        public Native950InstanceRegion regionAt(WorldTile tile){return tile==null?null:regions.get(tile.getRegionId());}

        /** Where the owner stands when they enter. */
        public WorldTile entryTile() { return template.hasLocalEntry()
                ? localTile(template.entry().getX(), template.entry().getY(), template.entry().getPlane())
                : tileOf(template.entry()); }

        public WorldTile localTile(int x, int y, int plane) {
            if (x < 0 || x >= template.widthChunks*8 || y < 0 || y >= template.heightChunks*8 || plane < 0 || plane > 3)
                throw new IllegalArgumentException("Local instance coordinate outside 64x64x4");
            return new WorldTile((regionId >> 8) * 64 + x, (regionId & 255) * 64 + y, plane);
        }
        public boolean isOwner(Player player) { return player != null && owner.equals(key(player)); }
        public boolean contains(Player player) { return player != null && members.containsKey(key(player)); }
        public List<Player> players() {
            List<Player> result = new ArrayList<Player>();
            for (Member member : members.values()) result.add(member.player);
            return Collections.unmodifiableList(result);
        }
        public WorldTile returnTile(Player player) {
            Member member = player == null ? null : members.get(key(player));
            return member == null ? null : new WorldTile(member.returnTile);
        }

        /**
         * Maps a tile of the SOURCE map to the tile it became inside this instance.
         *
         * @return null when no copied rectangle covers that source tile
         */
        public WorldTile tileOf(WorldTile source) {
            if (source == null) return null;
            for (Copy copy : template.copies()) {
                if (!copy.contains(source)) continue;
                int chunkOffsetX = (source.getX() >> 3) - copy.sourceChunkX;
                int chunkOffsetY = (source.getY() >> 3) - copy.sourceChunkY;
                int[] rotated = com.rs.game.DynamicRegion.translate(source.getX() & 7, source.getY() & 7, copy.rotation);
                int destinationChunkX = region.getBaseChunkX() + copy.destinationChunkX + chunkOffsetX;
                int destinationChunkY = region.getBaseChunkY() + copy.destinationChunkY + chunkOffsetY;
                return new WorldTile((destinationChunkX << 3) + rotated[0],
                        (destinationChunkY << 3) + rotated[1], copy.destinationPlane);
            }
            return null;
        }

        /**
         * Places an NPC inside this instance through the authored-population channel, at the tile
         * one source tile became. Refuses anything the ordinary authored path refuses.
         *
         * @return the NPC, or null when the source tile is outside the instance
         */
        public NPC spawn(int npcId, WorldTile sourceTile) {
            WorldTile tile = tileOf(sourceTile);
            return tile == null ? null : spawnAt(npcId,tile);
        }
        public NPC spawnLocal(int npcId,int x,int y,int plane) { return spawnAt(npcId,localTile(x,y,plane)); }
        /** QUESTS100: the same placement with a quest combat profile (a boss from Native950QuestKills.bossProfile). */
        public NPC spawn(int npcId, WorldTile sourceTile, Native950NpcCombatProfile profile) {
            WorldTile tile = tileOf(sourceTile);
            return tile == null ? null : spawnAt(npcId,tile,profile);
        }
        private NPC spawnAt(int npcId,WorldTile tile) { return spawnAt(npcId,tile,null); }
        private NPC spawnAt(int npcId,WorldTile tile,Native950NpcCombatProfile profile) {
            if (released) throw new IllegalStateException("Instance " + regionId + " has been released");
            NPC npc=NPC.createNative950Diagnostic(npcId,tile);
            Native950World.getInstance().addAuthoredNpc(npc,profile,0);npcs.add(npc);return npc;
        }
        public void remove(NPC npc) {
            if(npc==null||!npcs.remove(npc))return;
            Native950World.getInstance().removeAuthoredNpc(npc);World.removeNative950Npc(npc);
        }
    }

    // ------------------------------------------------------------------ registry

    /** The instance this player belongs to, as owner or admitted guest, or null. */
    public static Instance of(Player player) {
        if (player == null) return null;
        return BY_MEMBER.get(key(player));
    }

    /** Only instances the player owns; of(player) also includes guest membership. */
    public static Instance ownedBy(Player player) { return player == null ? null : BY_OWNER.get(key(player)); }

    private static final class Member {
        final Player player; final WorldTile returnTile;
        Member(Player player, WorldTile returnTile) { this.player = player; this.returnTile = new WorldTile(returnTile); }
    }

    /** The instance that owns this region, or null. */
    public static Instance byRegion(int regionId) { return BY_REGION.get(Integer.valueOf(regionId)); }

    /** True when the player is standing inside the instance they belong to. */
    public static boolean inside(Player player) {
        Instance instance = of(player);
        return instance != null && instance.containsTile(player);
    }

    public static int liveCount() { return live().size(); }

    /** Every live instance, oldest first. */
    public static List<Instance> live() { return Collections.unmodifiableList(new ArrayList<Instance>(new java.util.LinkedHashSet<Instance>(BY_REGION.values()))); }

    // ------------------------------------------------------------------ lifecycle

    /**
     * Builds the template into a free map square, registers it to this player and starts them
     * walking into it. The caller keeps the returned instance to spawn its contents.
     *
     * @throws IllegalStateException when the player already owns an instance, or no square is free
     */
    public static Instance enter(Player player, Template template) {
        return enter(player, template, null);
    }

    /** A decorator mutates a prepared region without publishing packets; ownership begins only after validation. */
    public static Instance enter(Player player, Template template,
                                 java.util.function.Consumer<Native950InstanceRegion> decorator) {
        if (of(player) != null) throw new IllegalStateException("Player already belongs to an instance");
        return install(player, prepare(player, template, decorator));
    }

    /** Fully built, unpublished replacement used by transactional housing edits. */
    public static final class Prepared {
        private final Player owner;
        private final Instance previous;
        private final Map<Integer,Native950InstanceRegion> previousRegions;
        private final Template template;
        private final int regionId;
        private final Map<Integer,Native950InstanceRegion> regions;
        private final WorldTile entry;
        private boolean installed;
        private Prepared(Player owner, Instance previous, Template template, int regionId,
                         Map<Integer,Native950InstanceRegion> regions, WorldTile entry) {
            this.owner=owner;this.previous=previous;this.previousRegions=previous==null?null:previous.regions;this.template=template;this.regionId=regionId;
            this.regions=regions;this.entry=new WorldTile(entry);
        }
        public void validate(Player player){
            if(installed||owner!=player||of(player)!=previous||previous!=null&&previous.regions!=previousRegions)throw new IllegalStateException("Stale or foreign prepared instance");
            if(previous==null)for(int id:regions.keySet())if(BY_REGION.containsKey(id)||!reusable(id))throw new IllegalStateException("Prepared region was allocated by another owner");
        }
        public WorldTile entryTile() { return new WorldTile(entry); }
        public WorldTile localTile(int x,int y,int z){if(x<0||y<0||x>=template.widthChunks*8||y>=template.heightChunks*8||z<0||z>3)throw new IllegalArgumentException("Prepared coordinate outside instance");return new WorldTile((regionId>>8)*64+x,(regionId&255)*64+y,z);}
        public boolean floorFree(WorldTile tile){Native950InstanceRegion region=tile==null?null:regions.get(tile.getRegionId());return region!=null&&Native950Instances.floorFree(region,tile);}
    }

    public static Prepared prepare(Player player, Template template,
                                   java.util.function.Consumer<Native950InstanceRegion> decorator) {
        if (player == null || template == null) throw new IllegalArgumentException("player and template required");
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Instancing requires the read-only 950 cache");
        if (!player.isNative950()) throw new IllegalStateException("Native 950 player required");
        Instance previous=of(player);
        if(previous!=null&&!previous.isOwner(player)&&!previous.template.sharedLifetime)throw new IllegalStateException("A guest cannot edit another owner's scene");
        if(previous!=null&&(previous.template.widthChunks!=template.widthChunks||previous.template.heightChunks!=template.heightChunks))throw new IllegalStateException("An active instance cannot change address-space bounds");
        int regionId=previous==null?allocate(template.widthChunks/8,template.heightChunks/8):previous.regionId;
        Map<Integer,Native950InstanceRegion> regions=build(regionId,template,decorator);
        Instance probe=new Instance(key(player),template,regionId,regions,new WorldTile(player));
        WorldTile entry=probe.entryTile();requireFree(probe.regionAt(entry),entry);
        return new Prepared(player,previous,template,regionId,regions,entry);
    }

    /** No cache reads, definitions or collision calculation: publish a fully validated prepared scene. */
    public static Instance install(Player player, Prepared prepared) {
        if(prepared==null)throw new IllegalArgumentException("Prepared scene required");prepared.validate(player);
        Instance instance=prepared.previous;
        if(instance==null){
            for(int id:prepared.regions.keySet())if(BY_REGION.containsKey(id)||!reusable(id))throw new IllegalStateException("Prepared region was allocated by another owner");
            instance=new Instance(key(player),prepared.template,prepared.regionId,prepared.regions,new WorldTile(player));
            for(Map.Entry<Integer,Native950InstanceRegion> e:instance.regions.entrySet()){World.getRegions().put(e.getKey(),e.getValue());BY_REGION.put(e.getKey(),instance);}
            instance.members.put(key(player),new Member(player,instance.returnTile));
            if(!instance.template.sharedLifetime)BY_OWNER.put(instance.owner,instance);BY_MEMBER.put(instance.owner,instance);
            player.setNextWorldTile(prepared.entry);player.loadMapRegions();
        }else{
            for(Map.Entry<Integer,Native950InstanceRegion> e:prepared.regions.entrySet()){
                Native950InstanceRegion old=instance.regions.get(e.getKey()),next=e.getValue();
                if(old.getPlayerIndexes()!=null)for(int index:old.getPlayerIndexes())next.addPlayerIndex(index);
                if(old.getNPCsIndexes()!=null)for(int index:old.getNPCsIndexes())next.addNPCIndex(index);
                if(old.getGroundItems()!=null)next.getGroundItemsSafe().addAll(old.getGroundItems());
            }
            instance.template=prepared.template;instance.regions=prepared.regions;instance.region=prepared.regions.get(instance.regionId);
            for(Map.Entry<Integer,Native950InstanceRegion> e:instance.regions.entrySet())World.getRegions().put(e.getKey(),e.getValue());
            for(Member member:instance.members.values()){
                Player viewer=member.player;
                if(instance.containsTile(viewer)){
                    viewer.resetWalkSteps();
                    if(!floorFree(instance.regionAt(viewer),viewer))viewer.setNextWorldTile(prepared.entry);
                    viewer.loadMapRegions();
                }else if(instance.containsTile(viewer.getNextWorldTile())){
                    viewer.setNextWorldTile(prepared.entry);viewer.loadMapRegions();
                }
            }
        }
        prepared.installed=true;return instance;
    }

    private static Map<Integer,Native950InstanceRegion> build(int regionId, Template template,
                                                  java.util.function.Consumer<Native950InstanceRegion> decorator) {
        Map<Integer,Native950InstanceRegion> regions=new LinkedHashMap<Integer,Native950InstanceRegion>();
        for(int x=0;x<template.widthChunks/8;x++)for(int y=0;y<template.heightChunks/8;y++){
            int id=((regionId>>8)+x)<<8|((regionId&255)+y);regions.put(id,new Native950InstanceRegion(id));
        }
        for(Copy copy:template.copies())for(int x=0;x<copy.widthChunks;x++)for(int y=0;y<copy.heightChunks;y++){
            int sourceRegion=((copy.sourceChunkX+x)>>3)<<8|((copy.sourceChunkY+y)>>3);
            if(regions.containsKey(sourceRegion)||BY_REGION.containsKey(sourceRegion))throw new IllegalArgumentException("Instance templates must copy cache world regions");
            int dx=copy.destinationChunkX+x,dy=copy.destinationChunkY+y;
            int id=((regionId>>8)+(dx>>3))<<8|((regionId&255)+(dy>>3));
            regions.get(id).mapChunk(copy.destinationPlane,dx&7,dy&7,copy.sourceChunkX+x,copy.sourceChunkY+y,copy.sourcePlane,copy.rotation);
        }
        for(Native950InstanceRegion region:regions.values())region.linkRegions(regions);
        for(Native950InstanceRegion region:regions.values())region.quickLoad();
        for(Native950InstanceRegion region:regions.values())if(decorator!=null)decorator.accept(region);
        // Replaying after all terrain is loaded preserves cross-square object/wall collision.
        for(Native950InstanceRegion region:regions.values())region.clearObjectCollision();
        for(Native950InstanceRegion region:regions.values())region.replayObjectCollision();
        for(Native950InstanceRegion region:regions.values())region.replayLargeWallCollision();
        return regions;
    }

    private static void requireFree(Native950InstanceRegion region, WorldTile tile) {
        if (region == null || tile == null || !floorFree(region, tile))
            throw new IllegalStateException("Instance entry is blocked by the prepared collision");
    }
    /** Exit checkpoints must be ordinary cached world tiles, never another temporary instance. */
    public static void validateReturnTile(WorldTile tile){
        if(tile==null||tile.getPlane()<0||tile.getPlane()>3||BY_REGION.containsKey(tile.getRegionId()))throw new IllegalArgumentException("An ordinary return tile is required");
        int archive=com.rs.utils.Utils.getMapArchiveId(tile.getRegionId()>>8,tile.getRegionId()&255);
        com.rs.cache.filestore.store.Index maps=Cache.STORE.getIndexes()[5];
        if(!maps.fileExists(archive,0)&&!maps.fileExists(archive,3))throw new IllegalArgumentException("Return tile has no cache map");
        World.getRegion(tile.getRegionId(),true);if(!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY()))throw new IllegalArgumentException("Return tile is blocked");
    }
    private static boolean floorFree(Native950InstanceRegion region, WorldTile tile) {
        int mask = region.getMask(tile.getPlane(), tile.getXInRegion(), tile.getYInRegion());
        // Same floor predicate used by World.isFloorFree (directional wall flags do not block standing).
        return (mask & 0x200000) == 0 && (mask & 0x40000) == 0 && (mask & 0x100) == 0;
    }

    /** Enters the owner's existing scene; the guest has an independent return/checkpoint tile. */
    public static boolean join(Player guest, Instance instance) {
        if (guest == null || !guest.isNative950() || instance == null || instance.released
                || BY_REGION.get(instance.regionId) != instance || of(guest) != null) return false;
        Member owner=instance.members.get(instance.owner);
        if(!instance.template.sharedLifetime&&(owner==null||(!instance.containsTile(owner.player)&&!instance.containsTile(owner.player.getNextWorldTile()))))return false;
        requireFree(instance.regionAt(instance.entryTile()),instance.entryTile());
        Member member = new Member(guest, new WorldTile(guest));
        instance.members.put(key(guest), member);
        BY_MEMBER.put(key(guest), instance);
        guest.setNextWorldTile(instance.entryTile());
        guest.loadMapRegions();
        return true;
    }

    /**
     * Maps additional source chunks into a live instance (Daemonheim room reveal). Previously SKIP
     * destinations receive terrain and template objects; every member then rebuilds their scene so the
     * minimap gains only the newly opened rooms.
     */
    public static void materialize(Instance instance, Copy... added) {
        if (instance == null || instance.released || BY_REGION.get(instance.regionId) != instance)
            throw new IllegalArgumentException("Live instance required");
        if (added == null || added.length == 0) return;
        java.util.LinkedHashSet<Native950InstanceRegion> touched = new java.util.LinkedHashSet<Native950InstanceRegion>();
        for (Copy copy : added) {
            if (copy.destinationChunkX < 0 || copy.destinationChunkY < 0
                    || copy.destinationChunkX + copy.widthChunks > instance.template.widthChunks
                    || copy.destinationChunkY + copy.heightChunks > instance.template.heightChunks)
                throw new IllegalArgumentException("Materialized copy exceeds instance bounds");
            for (int x = 0; x < copy.widthChunks; x++) for (int y = 0; y < copy.heightChunks; y++) {
                int sourceRegion = ((copy.sourceChunkX + x) >> 3) << 8 | ((copy.sourceChunkY + y) >> 3);
                if (instance.regions.containsKey(sourceRegion) || BY_REGION.containsKey(sourceRegion))
                    throw new IllegalArgumentException("Instance templates must copy cache world regions");
                int dx = copy.destinationChunkX + x, dy = copy.destinationChunkY + y;
                int id = ((instance.regionId >> 8) + (dx >> 3)) << 8 | ((instance.regionId & 255) + (dy >> 3));
                Native950InstanceRegion region = instance.regions.get(id);
                if (region == null) throw new IllegalStateException("Materialize destination region missing: " + id);
                int prior = region.paletteEntry(copy.destinationPlane, dx & 7, dy & 7);
                region.mapChunk(copy.destinationPlane, dx & 7, dy & 7,
                        copy.sourceChunkX + x, copy.sourceChunkY + y, copy.sourcePlane, copy.rotation);
                if (prior == Native950DynamicScene.SKIP)
                    region.loadMappedChunk(copy.destinationPlane, dx & 7, dy & 7);
                touched.add(region);
            }
        }
        for (Native950InstanceRegion region : touched) {
            region.clearObjectCollision();
            region.replayObjectCollision();
            region.replayLargeWallCollision();
        }
        List<Copy> merged = new ArrayList<Copy>(instance.template.copies());
        for (Copy c : added) merged.add(c);
        instance.template = Template.timedBounded(instance.template.name, instance.template.entry(),
                instance.template.widthChunks, instance.template.heightChunks,
                merged.toArray(new Copy[0]));
        for (Member member : instance.members.values()) {
            Player viewer = member.player;
            if (viewer == null || !viewer.isNative950() || viewer.hasFinished()) continue;
            viewer.setForceNextMapLoadRefresh(true);
            viewer.loadMapRegions();
        }
    }

    /**
     * Prepares all terrain, objects and collision off-world, then swaps the complete square once.
     * A failed decorator/entry validation leaves the old scene and every member untouched.
     */
    public static void rebuild(Instance instance, Template template,
                               java.util.function.Consumer<Native950InstanceRegion> decorator) {
        if (instance == null || instance.released || BY_REGION.get(instance.regionId) != instance)
            throw new IllegalArgumentException("Live instance required");
        if (template == null) throw new IllegalArgumentException("An instance template is required");
        if (instance.template.timedLifetime != template.timedLifetime
                || instance.template.sharedLifetime != template.sharedLifetime)
            throw new IllegalArgumentException("An instance rebuild cannot change its lifetime type");
        Member owner=instance.members.get(instance.owner);
        if(owner==null)throw new IllegalStateException("Instance has no owner");
        install(owner.player,prepare(owner.player,template,decorator));
    }

    /**
     * Walks the owner back out. The square itself is released by {@link #sweep} on the tick the
     * owner actually arrives outside; it is not released here, because while the owner is still
     * standing in it every {@code World.updateEntityRegion} re-registers them in that region and
     * would resurrect the id the moment it was freed. Safe to call when they own no instance.
     */
    public static boolean leave(Player player) {
        Instance instance = of(player);
        if (instance == null) return false;
        player.setNextWorldTile(instance.returnTile(player));
        return true;
    }

    /**
     * Called every tick by the session. Releases the instance the moment its owner is no longer
     * standing in it - death, teleport, lodestone, a developer command - without every one of
     * those having to know instances exist. The owner is NOT moved: they already left.
     */
    public static void sweep(Player player) {
        Instance instance = of(player);
        if (instance == null) return;
        if (instance.containsTile(player)) return;
        // The tick a player enters, their position is still outside: setNextWorldTile has not
        // been applied yet. Only release once they have actually been inside.
        if (player.getNextWorldTile() != null
                && instance.containsTile(player.getNextWorldTile())) return;
        if (instance.isOwner(player)&&!instance.template.sharedLifetime) release(instance);
        else {
            instance.members.remove(key(player)); BY_MEMBER.remove(key(player));
            if(instance.members.isEmpty()&&!instance.template.timedLifetime)release(instance);
        }
    }

    /**
     * The tile a checkpoint must write for this player.
     *
     * <p>Their own position, except while they are standing in - or stepping into - the instance
     * they own, when it is the tile {@link #leave(Player)} and {@link #onLogout(Player)} would put
     * them back on. An instance square has no group in cache index 5 (that is the only kind of
     * square {@link #allocate()} takes), and {@code Native950World.attachOnWorld} refuses a saved
     * position whose square has no group, so a profile that recorded an instance tile could not
     * log in again. A clean logout already moves the owner out before the final checkpoint; this
     * is what makes an UNCLEAN one - a kill, a crash, a failed tick - harmless as well, because
     * every checkpoint in between recorded the tile outside.
     *
     * <p>Never null for a non-null player, and never an instance tile.
     */
    public static WorldTile savedPositionOf(Player player) {
        if (player == null) return null;
        Instance instance = of(player);
        if (instance == null || instance.released) return new WorldTile(player);
        if (!instance.containsTile(player)
                && (player.getNextWorldTile() == null
                        || !instance.containsTile(player.getNextWorldTile())))
            return new WorldTile(player);
        return instance.returnTile(player);
    }

    /**
     * Logout or disconnect. The owner's saved position is moved back outside first: a save taken
     * inside a square that is about to stop existing would put them in the void on relogin.
     */
    public static void onLogout(Player player) {
        Instance instance = of(player);
        if (instance == null) return;
        if (instance.isOwner(player)&&!instance.template.sharedLifetime) release(instance);
        else {
            evacuate(instance, instance.members.get(key(player)));
            instance.members.remove(key(player)); BY_MEMBER.remove(key(player));
            if(instance.members.isEmpty()&&!instance.template.timedLifetime)release(instance);
        }
    }

    /** Move before removal so the engine cannot resurrect a released void square next tick. */
    private static void evacuate(Instance instance, Member member) {
        if (member == null) return;
        Player player = member.player;
        boolean pending = player.getNextWorldTile() != null && instance.containsTile(player.getNextWorldTile());
        if (instance.containsTile(player) || pending) {
            WorldTile target = player.getNextWorldTile();
            // Preserve a teleport/death already aimed outside; otherwise use this member's return.
            if (target == null || instance.containsTile(target)) target = member.returnTile;
            player.resetWalkSteps();
            player.setNextWorldTile(null);
            // DGMAP: movement never sees this; Native950EntityFrames publishes it as a teleport from
            // the tile the client holds, or the client stays on the instance tile (28 Sep void bug).
            player.setLocation(target);
            World.updateEntityRegion(player);
            player.loadMapRegions();
        }
    }

    /**
     * Releases every live instance; for world shutdown and for a fresh acceptance world.
     *
     * <p>Each owner who is still standing inside is walked back out first, exactly as
     * {@link #onLogout} does, so this can be called with players in the world without leaving one
     * standing on a square that no longer exists.
     */
    public static int releaseAll() {
        int released = 0;
        for (Instance instance : live()) { release(instance); released++; }
        return released;
    }

    /** The live player who owns this instance, or null when they are no longer in the world. */
    private static Player ownerOf(Instance instance) {
        for (Player player : World.getPlayers()) {
            if (player == null) continue;
            if (instance.owner.equals(key(player))) return player;
        }
        return null;
    }

    /**
     * Removes the instance's NPCs, drops its region and frees the square. Idempotent.
     *
     * <p>Order matters: the NPCs leave the world before the region does, so nothing is left
     * holding an index inside a region that is no longer reachable.
     */
    public static void release(Instance instance) {
        if (instance == null || instance.released) return;
        instance.released = true;
        for (Member member : new ArrayList<Member>(instance.members.values())) {
            evacuate(instance, member);
            BY_MEMBER.remove(key(member.player));
        }
        instance.members.clear();
        for (NPC npc : new ArrayList<NPC>(instance.npcs)) {
            Native950World.getInstance().removeAuthoredNpc(npc);
            World.removeNative950Npc(npc);
        }
        instance.npcs.clear();
        if(BY_OWNER.get(instance.owner)==instance)BY_OWNER.remove(instance.owner);
        for(int id:instance.regions.keySet()){BY_REGION.remove(id);World.getRegions().remove(id);}
    }

    /** Expires a timed content instance and releases its square. */
    public static void expire(Instance instance) {
        if (instance == null) return;
        if (!instance.template.timedLifetime)
            throw new IllegalArgumentException("Only a timed instance can expire through the timed-instance API");
        release(instance);
    }

    // ------------------------------------------------------------------ the wire

    /**
     * The dynamic scene for this player's instance, or null when they are not in one.
     *
     * @param npcBits the session's NPC index bit width, the same value the static rebuild uses
     */
    public static Native950Packets.Packet scene(Player player, int npcBits) {
        Instance instance = of(player);
        if (instance == null) return null;
        if (!instance.containsTile(player)) return null;
        return Native950DynamicScene.rebuildRegion(player.getChunkX(), player.getChunkY(),
                npcBits, instance.palette());
    }

    // ------------------------------------------------------------------ allocation

    /**
     * The first map square that has no group in cache index 5 at all and that nothing else holds.
     *
     * <p>A square the cache never defines is exactly what {@code Region.loadNative950RegionMap}
     * treats as a void square: no terrain, no locations, no spawn rows, nothing to overwrite. That
     * is the only place an instance may go. {@code MapBuilder.findEmptyRegionHash} does NOT make
     * this check - it only asks {@code DynamicArea} - which is why this allocator exists instead.
     */
    static int allocate() {return allocate(1,1);}
    private static int allocate(int width,int height) {
        com.rs.cache.filestore.store.Index index=Cache.STORE.getIndexes()[5];
        for(int rx=MIN_REGION_X;rx+width-1<=MAX_REGION_X;rx++)for(int ry=MIN_REGION_Y;ry+height-1<=MAX_REGION_Y;ry++){
            boolean free=true;
            for(int x=0;free&&x<width;x++)for(int y=0;free&&y<height;y++){
                int id=((rx+x)<<8)|(ry+y),archive=com.rs.utils.Utils.getMapArchiveId(rx+x,ry+y);
                free=!BY_REGION.containsKey(id)&&!com.rs.game.MapBuilder.regionExists(id)&&!index.fileExists(archive,3)&&!index.fileExists(archive,0)&&reusable(id);
            }
            if(free){for(int x=0;x<width;x++)for(int y=0;y<height;y++)World.getRegions().remove(((rx+x)<<8)|(ry+y));return rx<<8|ry;}
        }throw new IllegalStateException("No contiguous free map squares are available for a new instance");
    }

    /**
     * True when this id holds nothing but the world's own empty placeholder for a void square.
     * An instance region, a subclass with its own contents, or a region anyone is standing in is
     * never taken.
     */
    private static boolean reusable(int regionId) {
        com.rs.game.Region existing = World.getRegions().get(Integer.valueOf(regionId));
        if (existing == null) return true;
        if (existing.getClass() != com.rs.game.Region.class) return false;
        List<Integer> players = existing.getPlayerIndexes();
        List<Integer> npcs = existing.getNPCsIndexes();
        return (players == null || players.isEmpty()) && (npcs == null || npcs.isEmpty())
                && (existing.getAllObjects() == null || existing.getAllObjects().isEmpty());
    }

    private static String key(Player player) {
        String name = player.getUsername();
        return name == null ? "" : name.toLowerCase().replace(' ', '_');
    }
}
