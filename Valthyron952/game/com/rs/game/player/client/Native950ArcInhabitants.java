package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.Player;

import java.util.List;
import java.util.Random;

/**
 * big8 PASS 2 (arc): the Uncharted Isles' inhabitants (RS3 wiki <i>Uncharted Isles</i> "Inhabitants" and the thirteen
 * monster pages).
 *
 * <p>"Many denizens are able to take harbour within the Uncharted Isles; these inhabitants are not aggressive, but
 * will defend themselves if attacked by the player. The monsters only have 1,000 life points regardless of their
 * combat level, but, if attacked, their health and combat abilities will scale up to the player's". The camps are the
 * cache's uncharted NPCs 23036-23068 (crassian warriors and scouts, Skulls mercenaries, flying jellyfish, armoured and
 * plain zombies, skeletons, Eastern soldiers, tormented souls, scorpions, seasinger priest(esse)s, Death Lotus rogues,
 * Gu ronin); their drops are the wiki tables in {@code drops-950.tsv} (keys arc20-arc32).
 *
 * <p><b>Scaling.</b> The wiki publishes each monster twice: the base infobox (1,000 life points, max hit 268, levels
 * 67 at combat 93 / 85 at combat 119) and, on the skeleton/scorpion/Gu ronin pages, the figures seen by a maxed
 * attacker (9,900-10,000 life points, max hit 1,229). ASSUMPTION (no formula is published): a camp is built for the
 * visiting player, scaling linearly from the base at the monster's own combat level to 9,900 life points, a 1,229 max
 * hit and level-99 attack/defence at combat 138. Camps: one per islet, two on a long voyage, 4-6 of one kind (the
 * active combat contract's kind first). Respawn 30 ticks (assumed; "always found near ... their respawn point").
 */
final class Native950ArcInhabitants {
    /** One camp kind: its NPC ids and base combat level. */
    enum Camp {
        CRASSIANS(93, 23036, 23037), SKULLS(93, 23038, 23039, 23040), JELLYFISH(93, 23041),
        ZOMBIES(93, 23042, 23043, 23044, 23045, 23046, 23047, 23048, 23049, 23050, 23051, 23052, 23053),
        SKELETONS(93, 23054, 23055, 23056), EASTERN_SOLDIERS(93, 23057, 23058), GHOSTS(93, 23059), SCORPIONS(93, 23060),
        SEASINGERS(119, 23063, 23064), DEATH_LOTUS(119, 23065, 23066), GU(119, 23067, 23068);
        final int level; final int[] npcs;
        Camp(int level, int... npcs) { this.level = level; this.npcs = npcs; }
        boolean contains(int npc) { for (int n : npcs) if (n == npc) return true; return false; }
        static Camp of(int npc) { for (Camp c : values()) if (c.contains(npc)) return c; return null; }
    }

    static final int BASE_LP = 1000, BASE_MAX_LP = 268, TOP_LP = 9900, TOP_MAX_LP = 1229, TOP_COMBAT = 138, RESPAWN_TICKS = 30;

    private Native950ArcInhabitants() { }

    static int[] npcIds() {
        int n = 0; for (Camp c : Camp.values()) n += c.npcs.length;
        int[] out = new int[n]; int i = 0;
        for (Camp c : Camp.values()) for (int id : c.npcs) out[i++] = id;
        return out;
    }

    /** 0 at or below the monster's level, 1 at combat 138. */
    static double scale(int playerCombat, int level) {
        if (playerCombat <= level) return 0;
        return Math.min(1.0, (playerCombat - level) / (double) (TOP_COMBAT - level));
    }

    private static int param(NPCDefinitions d, int key, int fallback) {
        Object v = d.clientScriptData == null ? null : d.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : fallback;
    }

    /** The profile a camp member fights with against a player of combat level {@code playerCombat}. */
    static Native950NpcCombatProfile profile(int npcId, int playerCombat) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(npcId);
        Camp camp = Camp.of(npcId);
        int level = camp == null ? d.combatLevel : camp.level;
        double f = scale(playerCombat, level);
        int baseLevel = level >= 119 ? 85 : 67;
        int lp = (int) Math.round((BASE_LP + f * (TOP_LP - BASE_LP)) / 10.0) * 10;
        int maxLp = (int) Math.round(BASE_MAX_LP + f * (TOP_MAX_LP - BASE_MAX_LP));
        int skill = (int) Math.round(baseLevel + f * (99 - baseLevel));
        int cls = param(d, 26, 1);
        int style = cls == 2 ? Native950CombatStyles.RANGED : cls == 3 ? Native950CombatStyles.MAGIC : Native950CombatStyles.MELEE;
        int accuracy = param(d, cls == 2 ? 4 : cls == 3 ? 3 : 29, 1372), armour = param(d, 2865, 1372);
        return new Native950NpcCombatProfile(npcId, d.size, d.combatLevel, Math.max(1, lp / 10), skill, skill, Math.max(1, maxLp / 10),
                param(d, 14, 4), 3, RESPAWN_TICKS, -1, -1, -1,
                (int) Math.round(accuracy / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                (int) Math.round(armour / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                d.name, true, true, true, 0, armour, accuracy, cls, param(d, 2848, -1), null,
                style, style == Native950CombatStyles.MELEE ? 1 : 7, false, true, style, cls == 2 ? 643 : cls == 3 ? 965 : 641, maxLp);
    }

    /** The camp kinds for one islet: the combat contract's kind first, then random ones. */
    static Camp[] camps(Random r, int size, Camp contract) {
        int n = size == 2 ? 2 : 1;
        Camp[] out = new Camp[n];
        for (int i = 0; i < n; i++) out[i] = i == 0 && contract != null ? contract : Camp.values()[r.nextInt(Camp.values().length)];
        return out;
    }

    /** Adds the camps' members (4-6 each, row stock -1 marks an inhabitant) to the plan. */
    static void place(Native950ArcUncharted.Plan plan, Camp[] camps, List<int[]> free, java.util.Set<Long> used, Random r) {
        for (Camp c : camps) {
            List<int[]> spots = Native950ArcUncharted.clusterOf(free, used, 4 + r.nextInt(3));
            for (int[] t : spots) plan.npcs.add(new int[]{c.npcs[r.nextInt(c.npcs.length)], t[0], t[1], -1});
            if (!spots.isEmpty()) plan.camps.add(c.name().toLowerCase().replace('_', ' '));
        }
    }

    static int combatLevel(Player p) { try { return p.getSkills().getCombatLevelWithSummoning(); } catch (RuntimeException | LinkageError e) { return 138; } }
}
