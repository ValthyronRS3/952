package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;

/**
 * Per-player private quest NPCs shared by the stream-quests owners: Grubfoot in the armour a player
 * handed the goblin generals, Count Draynor for the player who opened his coffin. A private NPC is
 * published and interactable only for its owner; it is retired when the owner logs out, leaves the
 * plane or wanders more than eighteen tiles away, when its lifetime expires, or a few ticks after it
 * dies so the combat owner's death frame is still seen. Nothing here respawns.
 */
final class Native950QuestNpcs {
    private static final int DEATH_LINGER_TICKS = 6, LEAVE_DISTANCE = 18;
    private static final Map<NPC, Player> OWNERS = new IdentityHashMap<>();
    private static final Map<Player, Map<Integer, NPC>> BY_OWNER = new IdentityHashMap<>();
    private static final Map<NPC, Long> EXPIRY = new IdentityHashMap<>(), DEAD_SINCE = new IdentityHashMap<>();
    private static final Map<NPC, Integer> LEAVE_DISTANCES = new IdentityHashMap<>();
    private static long tick;
    private Native950QuestNpcs() { }

    static long tick() { return tick; }

    /**
     * Summons this owner's private NPC under {@code tag}, or returns the live one when it already has
     * that definition. Null when the authored population is saturated or the tile is blocked; callers
     * refuse cleanly rather than throw.
     */
    static NPC summon(Player owner, int tag, int npcId, WorldTile tile, Native950NpcCombatProfile profile, int lifetimeTicks) {
        return summon(owner, tag, npcId, tile, profile, lifetimeTicks, LEAVE_DISTANCE);
    }

    /** Area-owned activities can retain private actors while the player moves inside their larger arena. */
    static NPC summon(Player owner, int tag, int npcId, WorldTile tile, Native950NpcCombatProfile profile, int lifetimeTicks, int leaveDistance) {
        if (leaveDistance < LEAVE_DISTANCE || leaveDistance > 128) throw new IllegalArgumentException("Private NPC leave distance");
        NPC existing = find(owner, tag);
        if (existing != null && World.containsNPC(existing) && !existing.hasFinished() && !existing.isDead() && existing.getId() == npcId) return existing;
        if (existing != null) remove(owner, tag);
        if (owner == null || tile == null || !Native950World.getInstance().hasAuthoredNpcCapacity()
                || !World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY(), 1)) return null;
        NPC npc = NPC.createNative950Diagnostic(npcId, tile);
        // Publication must already know this is a private actor: an authored public row may use the same id and tile.
        // Combat registration has no quest callbacks; BY_OWNER is installed only once world publication succeeds.
        OWNERS.put(npc, owner);
        boolean published = false;
        try {
            Native950World.getInstance().addAuthoredNpc(npc, profile, 0);
            LEAVE_DISTANCES.put(npc, leaveDistance);
            BY_OWNER.computeIfAbsent(owner, k -> new HashMap<Integer, NPC>()).put(tag, npc);
            if (lifetimeTicks > 0) EXPIRY.put(npc, tick + lifetimeTicks);
            published = true;
            return npc;
        } finally {
            if (!published) {
                Map<Integer, NPC> row = BY_OWNER.get(owner);
                if (row != null && row.get(tag) == npc) { row.remove(tag); if (row.isEmpty()) BY_OWNER.remove(owner); }
                drop(npc);
            }
        }
    }
    static NPC find(Player owner, int tag) { Map<Integer, NPC> owned = BY_OWNER.get(owner); return owned == null ? null : owned.get(tag); }
    static Player owner(NPC npc) { return npc == null ? null : OWNERS.get(npc); }
    static boolean owned(NPC npc) { return npc != null && OWNERS.containsKey(npc); }
    static void remove(Player owner, int tag) {
        Map<Integer, NPC> owned = BY_OWNER.get(owner); if (owned == null) return;
        NPC npc = owned.remove(tag); if (owned.isEmpty()) BY_OWNER.remove(owner);
        if (npc != null) drop(npc);
    }
    private static void drop(NPC npc) {
        OWNERS.remove(npc); EXPIRY.remove(npc); DEAD_SINCE.remove(npc); LEAVE_DISTANCES.remove(npc);
        Native950World.getInstance().removeAuthoredNpc(npc);
        if (World.containsNPC(npc)) World.removeNative950Npc(npc);
    }
    /** Both NPC publication paths consult this: a private NPC exists only for its owner. */
    static boolean visible(Player viewer, NPC npc) { if (!Native950QuestHooks.visible(viewer, npc)) return false; if (!Native950BossHooks.visible(viewer, npc)) return false; /* BOSSES C0 H25 */ Player owner = npc == null ? null : OWNERS.get(npc); return owner == null || owner == viewer; }
    static void onLogout(Player p) { Map<Integer, NPC> owned = BY_OWNER.remove(p); if (owned != null) for (NPC npc : new ArrayList<>(owned.values())) drop(npc); }
    static int count() { return OWNERS.size(); }

    static void worldTick() {
        tick++;
        Native950QuestHooks.worldTick();
        for (Map.Entry<Player, Map<Integer, NPC>> row : new ArrayList<>(BY_OWNER.entrySet())) {
            Player p = row.getKey();
            boolean gone = p == null || !p.isActive() || p.hasFinished() || p.getRealChannel() == null || !p.getRealChannel().isActive();
            for (Map.Entry<Integer, NPC> e : new ArrayList<>(row.getValue().entrySet())) {
                NPC npc = e.getValue(); Long expiry = EXPIRY.get(npc);
                boolean retire = gone || !World.containsNPC(npc) || npc.hasFinished() || expiry != null && tick >= expiry
                        || p.getPlane() != npc.getPlane() || !p.withinDistance(npc, LEAVE_DISTANCES.getOrDefault(npc, LEAVE_DISTANCE));
                if (!retire && npc.isDead()) {
                    Long since = DEAD_SINCE.get(npc);
                    if (since == null) DEAD_SINCE.put(npc, tick); else if (tick - since >= DEATH_LINGER_TICKS) retire = true;
                }
                if (retire) remove(p, e.getKey());
            }
        }
    }
}
