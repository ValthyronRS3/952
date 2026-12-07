package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * SKILLS11 necromancy: deathshead moths (wiki: Deathshead moth; Rituals#Ritual disturbances: "there is
 * a chance that when a ritual is completed, a deathshead moth spawns. It can be caught to gain
 * Necromancy experience").
 *
 * <p>Experience for the n-th moth: 6n for moths 1-29, 16n for 30-79, 22n for 80-120 ("The total
 * amount of experience gained from catching 120 deathshead moths is 136,410"), not affected by
 * experience boosts. "One moth can be obtained for every Necromancy level, up until the player's
 * current level", and none spawn once 120 have been caught. Catching uses the Hunter success curve the
 * wiki gives (low 180, high 255): a failed attempt is retried automatically. The count is saved in the
 * Necromancy progress block (feature tag 141).</p>
 */
public final class Native950NecromancyMoth {
    public static final int MOTH = 30419, MAX_MOTHS = 120, LOW = 180, HIGH = 255;
    /** APPROX (wiki silent): chance of a moth after a completed ritual, and how long it stays. */
    static final double SPAWN_CHANCE = 0.10D;
    static final int LIFETIME_TICKS = 100, RETRY_TICKS = 3;
    private static final Object KEY = new Object();
    private static final Map<NPC, Player> OWNED = new IdentityHashMap<NPC, Player>();

    private Native950NecromancyMoth() { }

    static final class State { NPC moth; long born, clock, nextTry; boolean catching; }
    static State state(Player player) {
        Object found = player.getTemporaryAttributtes().get(KEY);
        if (found instanceof State) return (State) found;
        State made = new State();
        player.getTemporaryAttributtes().put(KEY, made);
        return made;
    }

    /** Experience for the n-th moth caught (wiki table; capped at 2,640 for mask moths past 120). */
    public static int experience(int n) {
        if (n < 1) return 0;
        if (n <= 29) return 6 * n;
        if (n <= 79) return 16 * n;
        return Math.min(2640, 22 * n);
    }
    /** Hunter success chance out of 256 (the wiki's Hunter success calculator, low 180 / high 255). */
    public static double catchChance(int hunterLevel) {
        int level = Math.max(1, Math.min(99, hunterLevel));
        int value = (int) Math.floor(LOW * (99 - level) / 98.0D) + (int) Math.floor(HIGH * (level - 1) / 98.0D) + 1;
        return Math.min(256, value) / 256.0D;
    }
    public static boolean eligible(Player player) {
        int caught = Native950NecromancyStorage.mothsCaught(player);
        return caught < MAX_MOTHS && caught < player.getSkills().getLevelForXp(Skills.NECROMANCY);
    }

    static void afterRitual(Player player) {
        if (!eligible(player) || state(player).moth != null) return;
        if (Native950NecromancyDisturbances.random.nextDouble() >= SPAWN_CHANCE) return;
        spawn(player);
    }
    /** Spawns the player's moth beside the ritual platform (also used by acceptance). */
    public static NPC spawn(Player player) {
        return spawn(player, new WorldTile(1036 + Native950NecromancyDisturbances.random.nextInt(5), 1769, 1));
    }
    /** SKILLS11P2 necromancy: the same moth at a chosen tile (the modified ritualist's mask spawns it by the player). */
    public static NPC spawn(Player player, WorldTile at) {
        State state = state(player);
        if (state.moth != null || !Native950NecromancyAssets.npc(MOTH)) return state.moth;
        NPC npc = null;
        try {
            npc = NPC.createNative950Diagnostic(MOTH, at);
            World.addNative950Npc(npc);
            World.updateEntityRegion(npc);
            Native950World.getInstance().nativeNpcs().add(npc);
            OWNED.put(npc, player);
            state.moth = npc;
            state.born = state.clock;
            player.sendMessage("A deathshead moth flutters over the ritual site.");
        } catch (RuntimeException unavailable) {
            if (npc != null) remove(state, npc);
        }
        return state.moth;
    }
    private static void remove(State state, NPC npc) {
        OWNED.remove(npc);
        Native950World.getInstance().nativeNpcs().remove(npc);
        if (!npc.hasFinished()) World.removeNative950Npc(npc);
        if (state.moth == npc) { state.moth = null; state.catching = false; }
    }

    public static boolean handles(NPC npc) { return npc != null && OWNED.containsKey(npc); }

    /** "Catch": the first attempt now, retries every few ticks until it lands. */
    public static boolean interact(Player player, NPC npc, int option) {
        if (OWNED.get(npc) != player) {
            if (OWNED.containsKey(npc)) player.sendMessage("That moth is someone else's to catch.");
            return OWNED.containsKey(npc);
        }
        if (option != 1) return false;
        State state = state(player);
        state.catching = true;
        attempt(player, state);
        return true;
    }

    static void attempt(Player player, State state) {
        if (state.moth == null) return;
        state.nextTry = state.clock + RETRY_TICKS;
        if (Native950NecromancyDisturbances.random.nextDouble() >= catchChance(player.getSkills().getLevelForXp(Skills.HUNTER))) {
            player.sendMessage("You swipe at the deathshead moth but miss.");
            return;
        }
        int n = Native950NecromancyStorage.mothsCaught(player) + 1;
        Native950NecromancyStorage.setMothsCaught(player, n);
        player.getSkills().addXp(Skills.NECROMANCY, experience(n));
        player.sendMessage("You catch the deathshead moth. (" + n + "/" + MAX_MOTHS + ")");
        remove(state, state.moth);
    }

    public static void tick(Player player) {
        State state = state(player);
        state.clock++;
        if (state.moth == null) return;
        if (state.moth.hasFinished() || state.clock - state.born >= LIFETIME_TICKS) {
            remove(state, state.moth);
            return;
        }
        if (state.catching && state.clock >= state.nextTry) attempt(player, state);
    }

    public static void onLogout(Player player) {
        State state = state(player);
        if (state.moth != null) remove(state, state.moth);
    }
}
