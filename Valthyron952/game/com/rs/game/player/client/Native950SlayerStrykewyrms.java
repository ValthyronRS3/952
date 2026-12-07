package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * SKILLS11 slayer: strykewyrm mounds ([[Strykewyrm]], [[Ice strykewyrm]], [[Desert strykewyrm]], [[Jungle strykewyrm]],
 * [[Lava strykewyrm]]) and the fungi that are dormant [[Mutated zygomite]]s (Pick).
 *
 * <p>Retail: a strykewyrm waits as a "Mound" (Investigate); investigating it makes the wyrm burst out and fight the
 * investigator alone. "Strykewyrms can only be fought alone, and the player cannot acquire a new strykewyrm target
 * until their current one despawns or is killed"; "the strykewyrm will despawn if it cannot see their target"; since
 * 28 November 2022 jungle, desert and ice strykewyrms "can now be killed without a slayer task" (RS3 wiki
 * [[Strykewyrm]], update history). The Slayer level (73 / 77 / 93 / 94) is the wyrm's own gate.</p>
 *
 * <p>Here the mound stays standing (it is a placed table row this class does not own) and is busy while its wyrm
 * lives; the wyrm is a native-combat creature with its wiki row, provoked onto the investigator. Its burrow special
 * attack is an encounter script this engine does not have (listed as "not done - engine").</p>
 */
public final class Native950SlayerStrykewyrms {
    private Native950SlayerStrykewyrms() { }

    /** Mound id -> the wyrm that emerges (950 cache names "Mound" / "... strykewyrm"; param 50 families 105/104/103). */
    static final Map<Integer, Integer> MOUNDS;
    static {
        Map<Integer, Integer> m = new HashMap<>();
        m.put(9462, 9463);   // Ice strykewyrm (Slayer 93)
        m.put(9464, 9465);   // Desert strykewyrm (Slayer 77)
        m.put(9466, 9467);   // Jungle strykewyrm (Slayer 73)
        m.put(2417, 20630);  // Lava strykewyrm (Slayer 94), Wilderness south of the Lava Maze
        // [[Mutated zygomite]]: "appear as fungi until provoked (by the "pick" option)"; Zanaris, level 58 / 65.
        m.put(3344, 3346);
        m.put(3345, 3347);
        MOUNDS = Collections.unmodifiableMap(m);
    }
    /** How far (tiles) the wyrm follows before it "cannot see" its target and burrows away. */
    static final int LEASH = 16;

    private static final Map<Player, NPC> BY_PLAYER = new IdentityHashMap<>();
    private static final Map<NPC, NPC> BY_MOUND = new IdentityHashMap<>();
    private static final Map<NPC, Player> OWNER = new IdentityHashMap<>();

    /** The wyrm id a placed mound stands for, or the id itself. */
    public static int combatForm(int npcId) {
        Integer wyrm = MOUNDS.get(npcId);
        return wyrm == null ? npcId : wyrm;
    }
    /** Native950PlacedCreatureIndex hook: a placed mound is the placement of its wyrm for the Slayer pool. */
    static Native950PlacedCreatureIndex.Placement combatPlacement(Native950PlacedCreatureIndex.Placement row) {
        Integer wyrm = row == null ? null : MOUNDS.get(row.npcId);
        return wyrm == null ? row : new Native950PlacedCreatureIndex.Placement(wyrm, row.x, row.y, row.plane, row.source);
    }

    public static boolean handles(NPC npc, int option) {
        return npc != null && npc.isNative950() && !npc.hasFinished() && MOUNDS.containsKey(npc.getId())
                && ("Investigate".equalsIgnoreCase(npc.getNative950MenuOption(option))
                    || "Pick".equalsIgnoreCase(npc.getNative950MenuOption(option)));
    }

    /** The wyrm this player is fighting, or null. */
    public static synchronized NPC wyrmOf(Player player) {
        NPC wyrm = BY_PLAYER.get(player);
        return wyrm == null || wyrm.hasFinished() ? null : wyrm;
    }

    /** Investigate: returns the refusal, or null when the wyrm emerged and attacks the player. World thread. */
    public static synchronized String investigate(Player player, NPC mound) {
        if (player == null || !handles(mound, 1) && !MOUNDS.containsKey(mound == null ? -1 : mound.getId()))
            return "Nothing interesting happens.";
        int wyrmId = MOUNDS.get(mound.getId());
        String kind = wyrmId == 3346 || wyrmId == 3347 ? "zygomite" : "strykewyrm";
        if (wyrmOf(player) != null) return "You are already fighting a " + kind + ".";
        NPC busy = BY_MOUND.get(mound);
        if (busy != null && !busy.hasFinished()) return "Someone else is already fighting that " + kind + ".";
        com.rs.cache.loaders.NPCDefinitions definition = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(wyrmId);
        int required = Native950Slayer.requiredLevel(wyrmId, definition == null ? null : definition.name);
        if (player.getSkills().getLevelForXp(Skills.SLAYER) < required)
            return "You need a Slayer level of " + required + " to fight this " + kind + ".";
        NPC wyrm = NPC.createNative950Diagnostic(wyrmId, new WorldTile(mound.getX(), mound.getY(), mound.getPlane()));
        try {
            World.addNative950Npc(wyrm);
            World.updateEntityRegion(wyrm);
            Native950World.getInstance().nativeNpcs().add(wyrm);
            Native950World.getInstance().nativeCombat().register(wyrm);
        } catch (RuntimeException failure) { remove(wyrm); throw failure; }
        if (wyrm.getNative950CombatProfile() == null) { remove(wyrm); return "The " + kind + " cannot be fought right now."; }
        BY_PLAYER.put(player, wyrm); BY_MOUND.put(mound, wyrm); OWNER.put(wyrm, player);
        String refusal = Native950World.getInstance().nativeCombat().provoke(player, wyrm);
        if (refusal != null) { remove(wyrm); return refusal; }
        // APPROX (wiki silent on the exact chat line): short neutral messages.
        player.sendMessage(kind.equals("zygomite") ? "The fungus awakens!" : "The strykewyrm bursts out of the ground!");
        watch(wyrm);
        return null;
    }

    /** Native950Slayer.onDeath: a killed wyrm leaves after its death animation. */
    static synchronized void died(NPC npc) {
        if (npc == null || !OWNER.containsKey(npc)) return;
        final NPC wyrm = npc;
        WorldTasksManager.schedule(new WorldTask() { @Override public void run() { remove(wyrm); } }, 4);
    }

    /** Burrows away when its target left, died or went out of sight (wiki: despawns if it cannot see its target). */
    private static void watch(final NPC wyrm) {
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                synchronized (Native950SlayerStrykewyrms.class) {
                    Player owner = OWNER.get(wyrm);
                    if (owner == null || wyrm.hasFinished()) { stop(); return; }
                    if (wyrm.isNative950DeathVisible()) return; // dying: died() removes it
                    if (!owner.isActive() || owner.hasFinished() || owner.isDead() || owner.getPlane() != wyrm.getPlane()
                            || !owner.withinDistance(wyrm, LEASH)) {
                        if (owner.isActive() && !owner.hasFinished()) owner.sendMessage("The strykewyrm burrows away.");
                        remove(wyrm); stop();
                    }
                }
            }
        }, 2, 2);
    }

    static synchronized void remove(NPC wyrm) {
        if (wyrm == null) return;
        Player owner = OWNER.remove(wyrm);
        if (owner != null && BY_PLAYER.get(owner) == wyrm) BY_PLAYER.remove(owner);
        BY_MOUND.values().removeIf(v -> v == wyrm);
        try { Native950World.getInstance().nativeNpcs().remove(wyrm); } catch (RuntimeException ignored) { }
        if (!wyrm.hasFinished()) World.removeNative950Npc(wyrm);
    }
}
