package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;

/** Typed Beasts-guide roles recovered from cache 2721, with the live actor's skeleton checked separately. */
final class Native950EliteBossVisuals {
    enum Role {
        OUTRAGE("dragonkin-laboratory", 25662, 32171, 28243),
        // BOSSAUTH elite: Beasts guides 28046 Black Stone Dragonbreath, 28047 Gemstone Shards, 28105 Shadowfire Spiral (param 4835).
        DRAGONBREATH("dragonkin-laboratory", 25662, 32100, 28046),
        SHARDS("dragonkin-laboratory", 25662, 32161, 28047),
        SPIRAL("dragonkin-laboratory", 25662, 32161, 28105),
        BREATH("the-shadow-reef", 26050, 1254, 28245),
        SWEEP("the-shadow-reef", 26050, 626, 28246),
        RETREAT("the-shadow-reef", 26050, 6752, 28831),
        SWIFTNESS("the-shadow-reef", 26053, 26706, 28836),
        SPIRIT_WALL("the-shadow-reef", 26053, 26711, 28846),
        ONSLAUGHT("the-shadow-reef", 26062, 273, 28886);

        final String key;
        final int npc, sequence, guide;
        Role(String key, int npc, int sequence, int guide) {
            this.key = key; this.npc = npc; this.sequence = sequence; this.guide = guide;
        }
    }
    private static Object verified;
    private Native950EliteBossVisuals() { }

    static void play(Native950BossFight fight, Role role) {
        // The southern Leviathan head is a different rig. Do not reuse the northern guide animation on it.
        if (fight.npc().getId() != role.npc) return;
        verify();
        fight.animate(role.sequence);
    }

    /** Whole 600ms server ticks covering the pinned sequence's 20ms client cycles. */
    static int durationTicks(Role role) {
        verify();
        AnimationDefinitions animation = definition(role.sequence);
        long cycles = animation.modernInt26b;
        if (animation.anIntArray2153 != null)
            for (int duration : animation.anIntArray2153) cycles += duration;
        if (cycles <= 0 || cycles > Integer.MAX_VALUE - 29)
            throw new IllegalStateException("Invalid Elite boss sequence duration: " + role);
        return (int) ((cycles + 29) / 30);
    }

    static synchronized void verify() {
        if (verified == Cache.STORE) return;
        for (Role role : Role.values()) {
            Object sequence = RS3GeneralRequirementMap.getMap(role.guide).getValue(4835);
            if (!(sequence instanceof Integer) || ((Integer) sequence).intValue() != role.sequence)
                throw new IllegalStateException("Elite boss guide role changed: " + role);
            if (!Native950BossPresentation.allows(role.key, "SEQ", role.sequence))
                throw new IllegalStateException("Missing pinned Elite boss sequence: " + role);
            NPCDefinitions npc = NPCDefinitions.getNPCDefinitions(role.npc);
            RenderAnimDefinitions bas = RenderAnimDefinitions.decodeStrict947(npc.renderEmote,
                    Cache.STORE.getIndexes()[2].getFile(32, npc.renderEmote), null);
            int idle = bas.standAnimation >= 0 ? bas.standAnimation : bas.loopAnimations[0];
            int base = skeleton(idle);
            if (base < 0 || skeleton(role.sequence) != base
                    || !Native950NpcCombatAnimations.compatibleWithRender(npc.renderEmote, role.sequence))
                throw new IllegalStateException("Elite boss skeleton changed: " + role);
            AnimationDefinitions animation = definition(role.sequence);
            if (animation.handledSounds != null) for (int[] sounds : animation.handledSounds) {
                if (sounds == null || sounds.length == 0) continue;
                for (int i = 0; i < sounds.length; i++) {
                    int sound = i == 0 ? sounds[i] >>> 8 : sounds[i];
                    if (sound > 0 && Cache.STORE.getIndexes()[14].getFile(sound, 0) == null)
                        throw new IllegalStateException("Missing embedded Elite boss sound " + sound);
                }
            }
        }
        verified = Cache.STORE;
    }

    private static AnimationDefinitions definition(int id) {
        return AnimationDefinitions.decodeStrict947(id,
                Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127), null);
    }
    static int skeleton(int id) {
        AnimationDefinitions animation = definition(id);
        if (animation.anIntArray2139 != null && animation.anIntArray2139.length > 0) {
            int base = -1;
            for (int frame : animation.anIntArray2139) {
                byte[] raw = Cache.STORE.getIndexes()[48].getFile(frame >>> 16, frame & 65535);
                int candidate = raw == null || raw.length < 3 ? -1 : (raw[1] & 255) << 8 | (raw[2] & 255);
                if (candidate < 0 || (base >= 0 && base != candidate)) return -1;
                base = candidate;
            }
            return base;
        }
        byte[] raw = Cache.STORE.getIndexes()[56].getFile(animation.modernInt25, 0);
        return raw == null || raw.length < 3 ? -1 : (raw[1] & 255) << 8 | (raw[2] & 255);
    }
}
