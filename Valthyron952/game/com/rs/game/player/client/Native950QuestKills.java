package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Kill-based quest steps (FRAMEWORK 12, P10). Called from a module's {@link Native950QuestModule#onNpcDeath},
 * which {@code Native950MeleeCombat}'s death reward path reaches for every combat style through
 * {@link Native950QuestHooks#onNpcDeath}. It runs inside the combat tick: no dialogue, no blocking.
 */
final class Native950QuestKills {
    /** Private-NPC tags are shared by every quest per owner; quest modules use {@link #tag} (never 1 or 2, Grubfoot's and the Count's). */
    static final int TAG_BASE = 1000, TAGS_PER_QUEST = 16;
    private static final Map<NPC, Set<Integer>> CREDITED = new IdentityHashMap<>();
    private Native950QuestKills() { }

    /**
     * True exactly once per corpse and quest: the credited killer is a live native player on the corpse's plane
     * within 32 tiles, and the corpse is one of {@code npcIds} (Witch's Potion's rules).
     */
    static boolean creditOnce(Native950QuestModule m, Player killer, NPC npc, int... npcIds) {
        if (m == null || killer == null || npc == null || !killer.isNative950() || !killer.isActive() || killer.hasFinished() || killer.isDead()
                || !npc.isDead() || !World.containsNPC(npc) || killer.getPlane() != npc.getPlane() || !killer.withinDistance(npc, 32)) return false;
        boolean listed = npcIds == null || npcIds.length == 0;
        for (int id : npcIds) if (npc.getId() == id) listed = true;
        if (!listed) return false;
        return CREDITED.computeIfAbsent(npc, k -> new HashSet<Integer>()).add(m.key());
    }

    /** Forgets corpses that respawned or left the world (called every world tick by the hooks). */
    static void worldTick() {
        for (Iterator<Map.Entry<NPC, Set<Integer>>> it = CREDITED.entrySet().iterator(); it.hasNext(); ) {
            NPC n = it.next().getKey();
            if (n == null || n.hasFinished() || !World.containsNPC(n) || !n.isDead()) it.remove();
        }
    }

    /** This quest's private-NPC tag for {@code localTag} 0..15. */
    static int tag(Native950QuestModule m, int localTag) {
        if (localTag < 0 || localTag >= TAGS_PER_QUEST) throw new IllegalArgumentException("local tag 0.." + (TAGS_PER_QUEST - 1));
        return TAG_BASE + m.key() * TAGS_PER_QUEST + localTag;
    }

    /**
     * Summons the owner's private boss under this quest's tag and makes it fight the owner. Null (and a message)
     * when it cannot rise now: saturated population, a blocked tile, or a combat refusal.
     */
    static NPC summonBoss(Player owner, Native950QuestModule m, int localTag, int npcId, WorldTile tile, Native950NpcCombatProfile profile) {
        NPC boss = Native950QuestNpcs.summon(owner, tag(m, localTag), npcId, tile, profile, 0);
        if (boss == null) { owner.sendMessage("Nothing stirs. Try again in a moment."); return null; }
        String refusal = Native950World.getInstance().nativeCombat().provoke(owner, boss);
        if (refusal != null) { owner.sendMessage(refusal); return boss; }
        return boss;
    }
    /** Summons a private non-combat encounter NPC (no provoke). */
    static NPC summon(Player owner, Native950QuestModule m, int localTag, int npcId, WorldTile tile, int lifetimeTicks) {
        return Native950QuestNpcs.summon(owner, tag(m, localTag), npcId, tile, null, lifetimeTicks);
    }
    static NPC find(Player owner, Native950QuestModule m, int localTag) {
        if (localTag < 0 || localTag >= TAGS_PER_QUEST) return null;
        return Native950QuestNpcs.find(owner, tag(m, localTag));
    }
    /** Removes a private NPC tag. Out-of-range tags are ignored so logout/clear sweeps never throw. */
    static void retire(Player owner, Native950QuestModule m, int localTag) {
        if (localTag < 0 || localTag >= TAGS_PER_QUEST) return;
        Native950QuestNpcs.remove(owner, tag(m, localTag));
    }

    /** The credited killer owns this private NPC under this quest's tag. */
    static boolean ownedKill(Player killer, NPC npc, Native950QuestModule m, int localTag) {
        return killer != null && npc != null && Native950QuestNpcs.owner(npc) == killer && Native950QuestNpcs.find(killer, tag(m, localTag)) == npc;
    }

    /**
     * A boss profile from the cache's own combat params (Count Draynor's recipe): 641 max hit x100, 14 attack
     * speed, 29 accuracy, 2865 armour, 26 combat class, 2848 weakness; life points, attack and defence from the
     * wiki ({@code lifePoints} in wiki units, ten per engine point); never respawns; no guessed animations.
     */
    static Native950NpcCombatProfile bossProfile(int npcId, int lifePoints, int attack, int defence, int style, int range) {
        NPCDefinitions n = NPCDefinitions.getNPCDefinitions(npcId);
        return new Native950NpcCombatProfile(npcId, n.size, n.combatLevel, Math.max(1, lifePoints / 10), attack, defence, param(n, 641) / 100, param(n, 14), 1, 100000, -1, -1, -1,
                (int) Math.round(param(n, 29) / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                (int) Math.round(param(n, 2865) / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                n.name, true, true, true, 0, param(n, 2865), param(n, 29), param(n, 26), param(n, 2848), null, style, Math.max(1, range), false);
    }
    private static int param(NPCDefinitions n, int key) {
        Object v = n.clientScriptData == null ? null : n.clientScriptData.get(key);
        if (!(v instanceof Integer)) throw new IllegalStateException("NPC " + n.getId() + " lacks combat parameter " + key);
        return (Integer) v;
    }
    /** The catalogue profile (the one ordinary creatures fight with), or null when the cache cannot describe it. */
    static Native950NpcCombatProfile catalogProfile(int npcId) { return Native950NpcCombatCatalog.inspectRunningCache(npcId).profile; }

    /**
     * Increments a kill counter held in {@code mask} bits of the quest flags (shift = the mask's lowest bit),
     * capped at {@code max}, and commits it at the current stage; returns the new count, or -1 when the row
     * is not valid.
     */
    static int bump(Player p, Native950QuestBase q, int mask, int max) {
        if (!q.valid(p)) return -1;
        int shift = Integer.numberOfTrailingZeros(mask), flags = q.flags(p), count = (flags & mask) >>> shift;
        if (count >= max) return count;
        int next = count + 1;
        q.set(p, q.stage(p), (flags & ~mask) | ((next << shift) & mask));
        return next;
    }
    static int count(Player p, Native950QuestBase q, int mask) { return (q.flags(p) & mask) >>> Integer.numberOfTrailingZeros(mask); }
}
