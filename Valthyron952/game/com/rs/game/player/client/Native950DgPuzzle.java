package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * One challenge room of a generated floor (RuneScape Wiki, <i>Dungeoneering/Puzzles</i>). A subclass owns one puzzle type;
 * the floor routes the room's claimed objects, NPCs and item uses here, ticks it once per world tick and ends it with
 * the floor. Everything is expressed in the puzzle template's own coordinates (the cache room at chunk
 * {@code (type.chunkX, 528 + 2 * order + 16 * theme)}) and turned by the room's rotation.
 *
 * <p>Shared rules: "Skill-based puzzles have their skill requirements capped to the party's level, so they will always be
 * solvable by at least one person in the party" - a critical-path room asks the party's best level minus 0-9, a bonus room
 * 30-106 (30-100 for Prayer and Summoning), as the original engine did. The May 2026 remaster caps the listed skill
 * puzzles at the party's best base level and the skill's non-virtual cap, including bonus rooms. A skill task pays (level x 5) + 10 experience for
 * the first four uses of that skill in the room and "10% as much in Dungeoneering" (Dungeoneering#Skills). Solving unlocks
 * every puzzle door of the room.</p>
 * World thread only.
 */
abstract class Native950DgPuzzle {
    /** NPCs spawned by puzzles, for click routing. */
    static final Map<NPC, Native950DgPuzzle> NPCS = new IdentityHashMap<NPC, Native950DgPuzzle>();

    final Native950DgFloor f;
    final Native950DgFloor.RoomState rs;
    final int type, order, theme;
    boolean solved;
    private final int[] requirement = new int[Skills.SKILL_NAME.length], xpCount = new int[Skills.SKILL_NAME.length];
    final List<NPC> npcs = new ArrayList<NPC>();
    Random random;

    Native950DgPuzzle(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) {
        this.f = f; this.rs = rs; this.type = type; this.order = order; this.theme = f.theme;
    }

    // ------------------------------------------------------------------ lifecycle (subclasses)
    /** The room was revealed: build the puzzle's dynamic state. */
    abstract void open();
    /** Whether the floor may put its ordinary room monsters in this challenge room. */
    boolean monsters() { return true; }
    boolean claimsObject(WorldObject o, int option) { return false; }
    void object(Player p, WorldObject o, int option) { }
    /** The tile to stand on to use the object, or null for the ordinary reach. */
    WorldTile approach(Player p, WorldObject o) { return null; }
    boolean claimsNpc(NPC n, int option) { return NPCS.get(n) == this; }
    void npc(Player p, NPC n, int option) { }
    boolean claimsItemOnObject(WorldObject o, int itemId) { return false; }
    void itemOnObject(Player p, WorldObject o, int slot, int itemId) { }
    boolean claimsItemOnNpc(NPC n, int itemId) { return false; }
    void itemOnNpc(Player p, NPC n, int slot, int itemId) { }
    boolean claimsItem(Player p, int itemId, String option) { return false; }
    /** An item thrown at an object from a distance (vile fish onto the ferret's island): no walk to the object first. */
    boolean throwsAt(Player p, WorldObject o, int itemId) { return false; }
    void throwAt(Player p, WorldObject o, int slot, int itemId) { }
    void item(Player p, int slot, int itemId, String option) { }
    void tick() { }
    String completeMessage() { return "You hear a clunk as the doors unlock."; }
    void end() {
        for (NPC n : new ArrayList<NPC>(npcs)) removeNpc(n);
        npcs.clear();
    }

    // ------------------------------------------------------------------ geometry
    int rotation() { return f.placement[rs.room.x][rs.room.y].rotation; }
    /** World tile of a template tile. */
    WorldTile tile(int tx, int ty) { int[] l = Native950DgRooms.local(tx, ty, rotation()); return f.tile(rs.room, l[0], l[1]); }
    /** Template tile of a world tile of this room (the inverse rotation), or null outside it. */
    int[] template(WorldTile t) {
        if (f.roomAt(t) != rs.room) return null;
        int lx = t.getX() - f.base.getX() - rs.room.x * 16, ly = t.getY() - f.base.getY() - rs.room.y * 16;
        return Native950DgRooms.local(lx, ly, (4 - rotation()) & 3);
    }
    boolean at(WorldTile t, int tx, int ty) { int[] p = template(t); return p != null && p[0] == tx && p[1] == ty; }
    /** The object of this slot type whose anchor is at the template tile (sizes 1x1). */
    WorldObject objectAt(int tx, int ty, int slotType) { return World.getObjectWithType(tile(tx, ty), slotType); }
    /** Spawns an object at its template anchor with a template-relative rotation (sizes turned with the room). */
    WorldObject spawn(int id, int slotType, int rot, int tx, int ty) {
        com.rs.cache.loaders.ObjectDefinitions d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id);
        int sx = d == null ? 1 : Math.max(1, d.getSizeX()), sy = d == null ? 1 : Math.max(1, d.getSizeY());
        int[] l = Native950DgRooms.local(tx, ty, rotation(), sx, sy, rot);
        WorldObject o = new WorldObject(id, slotType, (rot + rotation()) & 3, f.tile(rs.room, l[0], l[1]));
        World.spawnObject(o);
        return o;
    }
    WorldObject replace(WorldObject o, int id) {
        if (o == null) return null;
        WorldObject next = new WorldObject(id, o.getType(), o.getRotation(), o);
        World.spawnObject(next);
        return next;
    }
    boolean inRoom(Player p) { return p != null && f.roomAt(p) == rs.room && f.contains(p); }
    List<Player> inRoom() { List<Player> out = new ArrayList<Player>(); for (Player m : f.members) if (inRoom(m)) out.add(m); return out; }
    void message(String text) { for (Player m : inRoom()) m.sendMessage(text); }

    // ------------------------------------------------------------------ NPCs
    /** A non-combat puzzle NPC (tiles, statues, ghosts, ferrets); its cache definition must exist. */
    NPC spawnNpc(int id, int tx, int ty) {
        com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);
        if (d == null) throw new IllegalStateException("Missing puzzle NPC " + id);
        NPC npc = NPC.createNative950(id, tile(tx, ty), Math.max(1, d.size));
        World.addNative950Npc(npc); World.updateEntityRegion(npc); npc.enableNative950Movement();
        Native950World.getInstance().nativeNpcs().add(npc);
        npcs.add(npc); NPCS.put(npc, this);
        return npc;
    }
    /** Native NPCs cannot transform: a new NPC of the other id takes this one's tile. */
    NPC replaceNpc(NPC old, int id) {
        com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);
        NPC npc = NPC.createNative950(id, new WorldTile(old), Math.max(1, d == null ? 1 : d.size));
        removeNpc(old);
        World.addNative950Npc(npc); World.updateEntityRegion(npc); npc.enableNative950Movement();
        Native950World.getInstance().nativeNpcs().add(npc);
        npcs.add(npc); NPCS.put(npc, this);
        return npc;
    }
    void removeNpc(NPC n) {
        NPCS.remove(n); npcs.removeIf(x -> x == n);
        Native950World.getInstance().nativeNpcs().remove(n);
        if (!n.hasFinished()) World.removeNative950Npc(n);
    }
    static Native950DgPuzzle ofNpc(NPC n) { return n == null ? null : NPCS.get(n); }

    // ------------------------------------------------------------------ skills
    int requirement(int skill) {
        if (requirement[skill] == 0) {
            if (rs.room.crit()) {
                int best = 1;
                for (Player m : f.members) best = Math.max(best, m.getSkills().getLevelForXp(skill));
                requirement[skill] = Math.max(1, best - random().nextInt(10));
            } else requirement[skill] = 30 + random().nextInt((skill == Skills.SUMMONING || skill == Skills.PRAYER ? 100 : 106) - 30 + 1);
            if (remasteredRequirement()) {
                int best = 1;
                for (Player m : f.members) best = Math.max(best, m.getSkills().getLevelForXp(skill));
                requirement[skill] = Math.min(requirement[skill], Math.min(best, Skills.getLevelCap(skill)));
            }
        }
        return requirement[skill];
    }
    /** Implemented members of the Wiki's explicit 23-puzzle May 11, 2026 list. */
    private boolean remasteredRequirement() {
        switch (type) {
            case Native950DgPuzzles.FLIP_TILES:
            case Native950DgPuzzles.POLTERGEIST:
            case Native950DgPuzzles.UNHAPPY_GHOST:
            case Native950DgPuzzles.FREMENNIK_CAMP:
            case Native950DgPuzzles.FLOWER_ROOTS:
            case Native950DgPuzzles.RETURN_THE_FLOW:
            case Native950DgPuzzles.COLOURED_RECESS:
            case Native950DgPuzzles.THREE_STATUES:
            case Native950DgPuzzles.FISHING_FERRET: return true;
            default: return false;
        }
    }
    boolean has(Player p, int skill) { return p.getSkills().getLevel(skill) >= requirement(skill); }
    /** "You need a <Skill> level of N to ..." refusal, or null when the player has it. */
    String need(Player p, int skill, String action) {
        return has(p, skill) ? null : "You need a " + Skills.SKILL_NAME[skill] + " level of " + requirement(skill) + " to " + action + ".";
    }
    void xp(Player p, int skill) { xp(p, skill, 4); }
    /** As {@link #xp(Player, int)} for the first {@code uses} uses of the skill in this room. */
    void xp(Player p, int skill, int uses) {
        if (xpCount[skill] >= uses) return;
        xpCount[skill]++;
        double xp = requirement(skill) * 5 + 10;
        p.getSkills().addXp(skill, xp);
        p.getSkills().addXp(Skills.DUNGEONEERING, xp * 0.1);
    }
    void hurt(Player p, double fraction) { p.applyHit(new Hit(p, (int) (p.getMaxHitpoints() * fraction), Hit.HitLook.REGULAR_DAMAGE)); }
    Random random() { return random != null ? random : f.random; }

    void solve() {
        if (solved) return;
        solved = true;
        for (int d = 0; d < 4; d++) if (rs.room.door(d) == Native950DgLayout.DOOR_PUZZLE) rs.cleared[d] = true;
        String m = completeMessage();
        if (m != null) message(m);
    }

    /**
     * A tool. Dungeoneering/Tool belt: "The tool belt comes stocked with all the tools a player needs in Daemonheim" (pickaxe,
     * hatchet, knife, hammer, chisel, fly fishing rod, needle, tinderbox), so inside a floor every basic tool is at hand;
     * outside, the Daemonheim tool or its surface equivalent (backpack, worn or surface tool belt).
     */
    static boolean hasTool(Player p, int dungeonId, int surfaceId) {
        return Native950DgFloor.of(p) != null || p.getInventory().containsItem(dungeonId, 1) || p.getEquipment().getWeaponId() == dungeonId
                || surfaceId > 0 && (p.getInventory().containsItem(surfaceId, 1) || p.getEquipment().getWeaponId() == surfaceId
                || Native950Toolbelt.has(p, surfaceId));
    }
}
