package com.rs.game.player.client;

import com.rs.game.npc.NPC;

/**
 * One question asked of every authored 950-native population at once: <b>does any authored table
 * name this exact (id, tile)?</b>
 *
 * <p>{@code Native950World.addAuthoredNpc} is a channel, not a table: many owners place
 * content on it, and {@code Native950WorldAcceptance.checkAuthored} has to be able to say that an
 * authored NPC came from one of them rather than from a 910 {@code spawns.json} row claiming to be
 * authored. Collecting the question here means the next owner adds one {@code isAuthoredRow} and
 * one line, and the acceptance does not move.</p>
 *
 * <p>Two owners place authored NPCs that no table can name, and they answer for themselves rather
 * than by tile: {@link Native950QuestNpcs} summons a private NPC per player, and
 * {@code Native950Gravestones} raises a grave where its owner died. Both are identified by the
 * object, not by the coordinate.</p>
 */
public final class Native950AuthoredSources {

    private Native950AuthoredSources() { }

    /** True when an authored table names this exact home tile for this id. */
    public static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        // Only when the bulk overlay is switched on: asking a disabled loader would make it read
        // and hash every one of its 77 tables for an answer that is always false.
        // Merge round 2: r2/npcworld introduced Native950CityPopulations as the single production
        // caller for ALL ELEVEN overlay tables - the bulk Native950Cities loader plus the ten
        // hand-authored city tables (Lumbridge, Varrock, Falador, Ardougne, Al Kharid, Edgeville,
        // Taverley, Yanille, Rellekka, Havenhythe). Asking Native950Cities alone, as this branch
        // did, would leave every row of those ten unaccounted for and fail the audit below.
        return Native950CityPopulations.isAuthoredRow(npcId, x, y, plane)
                || isForeignAuthoredRow(npcId, x, y, plane);
    }

    /**
     * The same question asked of every authored owner <b>except</b> {@link Native950Cities}.
     *
     * <p>The two channels do not dedupe against each other - {@code Native950Cities.place} looks
     * only at its own population and so does every owner below - so a row both of them name is a
     * second copy of the same creature standing on the same tile. The round-2 countryside harvest
     * refuses such a row for that reason ({@code tools/npcwiki/WorldTableGenerator.java}), and
     * {@code Native950WorldNpcTablesAcceptance} holds the shipped tables to it.</p>
     */
    public static boolean isForeignAuthoredRow(int npcId, int x, int y, int plane) {
        for (Native950Necromancy.Spawn row : Native950Necromancy.spawns())
            if (row.npcId == npcId && row.x == x && row.y == y && row.plane == plane) return true;
        return Native950HousingEntrances.isAuthoredRow(npcId,x,y,plane)
                || Native950AgilityCourses.isAuthoredLightCreature(npcId, x, y, plane)
                || Native950FiremakingShop.isAuthoredRow(npcId, x, y, plane)
                || Native950RoguesDen.isAuthoredRow(npcId, x, y, plane)
                || Native950ModernAreas.isAuthoredRow(npcId, x, y, plane)
                || Native950SlayerSpawns.isAuthoredRow(npcId, x, y, plane) // SKILLS11 slayer
                || Native950LeprechaunSpawns.isAuthoredRow(npcId, x, y, plane) // Farming: wiki-missed tool leprechauns
                || Native950Transports.isAuthoredRow(npcId, x, y, plane)
                || Native950Tutorial.isAuthoredRow(npcId, x, y, plane)
                || Native950Clues.isAuthoredRow(npcId, x, y, plane)
                || Native950MediumClues.isAuthoredRow(npcId, x, y, plane)
                || Native950HardClues.isAuthoredRow(npcId, x, y, plane)
                || Native950IngredientGuides.isAuthoredRow(npcId, x, y, plane)
                || Native950RestlessGhost.isAuthoredRow(npcId, x, y, plane)
                || Native950SheepShearer.isAuthoredRow(npcId, x, y, plane)
                || Native950VampyreSlayer.isAuthoredRow(npcId, x, y, plane)
                || Native950WitchsPotion.isAuthoredRow(npcId, x, y, plane)
                || Native950QuestHooks.isAuthoredRow(npcId, x, y, plane) // QUESTS100: every quest module's spawns() rows and isAuthoredRow
                || Native950BossHooks.isAuthoredRow(npcId, x, y, plane) // BOSSES C0 H26: every boss module's isAuthoredRow
                || Native950WarriorsGuild.isAuthoredRow(npcId, x, y, plane)
                || Native950ArchaeologyMysteries.isAuthoredRow(npcId, x, y, plane) // BIG8P2 archaeology: dig site managers the 950 map omits
                || canoeInstructor(npcId, x, y, plane);
    }


    /** The four canoe instructors: a pinned identity on its own pinned anchor tile. */
    private static boolean canoeInstructor(int npcId, int x, int y, int plane) {
        for (Native950Canoes.Station station : Native950Canoes.STATIONS)
            if (station.npc == npcId && station.instructor.getX() == x
                    && station.instructor.getY() == y && station.instructor.getPlane() == plane) return true;
        return false;
    }

    // ------------------------------------------------------------------ the roster ceiling

    /**
     * The exact refusal {@code Native950World.addAuthoredNpc} raises when the authored roster is
     * already at {@link Native950World#MAX_AUTHORED_NPCS}. Matched on the message on purpose: the
     * channel raises {@code IllegalStateException} for two other reasons - the world-thread
     * assertion and, after the sibling wiring lands, a tile a second table already claimed - and
     * neither of those is a full roster. {@code Native950WorldNpcTableTest} pins this string to the
     * one {@code Native950World} actually builds, so the two cannot drift apart silently.
     */
    public static boolean isRosterFull(IllegalStateException failure) {
        String message = failure == null ? null : failure.getMessage();
        return message != null && message.startsWith("The world already holds ")
                && message.endsWith(" authored population NPCs.");
    }

    /** Owner -> how many of its placements the ceiling has refused; insertion ordered, world thread. */
    private static final java.util.Map<String, Integer> CEILING_REFUSALS =
            java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<String, Integer>());

    /**
     * Places one authored NPC and keeps a <b>full roster</b> to itself.
     *
     * <p>{@code MAX_AUTHORED_NPCS} is a ceiling on the whole authored population, and an authored
     * NPC is never freed once placed, so the ceiling is reached by a long world tour rather than by
     * a bad table. {@code Native950Cities}, {@code Native950ModernAreas} and
     * {@code Native950Necromancy} have always caught that refusal and logged it; the single-NPC
     * owners - the piers, the canoe and charter crews, the miller, the tutorial guide, the clue
     * targets, Fred, Hetty, Harlow, the guild staff and the Hefin light creature - did not, and
     * every one of them is called from {@code Native950World.drainSpawnRegions}. An escape there
     * is not cosmetic: {@code drainSpawnRegions} has no guard of its own and the world thread's
     * own {@code catch (Throwable)} <b>closes every live session</b>, so one over-ceiling region
     * would disconnect the whole server.
     *
     * <p>Only the roster-full refusal is absorbed. A blocked anchor, a drifted object, an
     * undecodable definition or a call from the wrong thread still throws, because those say the
     * world is not the one the owner pinned and are exactly what those checks exist to report.
     *
     * @return true when the NPC joined the authored population
     */
    static boolean placeAuthored(NPC npc, Native950NpcCombatProfile profile, int wander, String owner) {
        try {
            Native950World.getInstance().addAuthoredNpc(npc, profile, wander);
            return true;
        } catch (IllegalStateException refusal) {
            if (!isRosterFull(refusal)) throw refusal;
            Integer already = CEILING_REFUSALS.put(owner,
                    Integer.valueOf(CEILING_REFUSALS.containsKey(owner) ? CEILING_REFUSALS.get(owner) + 1 : 1));
            if (already == null)
                System.out.println("[Valthyron952] " + owner + ": authored population at the "
                        + Native950World.MAX_AUTHORED_NPCS + " ceiling; " + describe(npc)
                        + " and any later one from this owner are not placed.");
            return false;
        }
    }

    private static String describe(NPC npc) {
        if (npc == null) return "npc null";
        com.rs.game.WorldTile home = npc.getRespawnTile();
        return "npc " + npc.getId() + (home == null ? ""
                : " at " + home.getX() + "," + home.getY() + "," + home.getPlane());
    }

    /** How many authored placements the ceiling has refused; for acceptances and diagnostics. */
    public static int ceilingRefusals() {
        int total = 0;
        synchronized (CEILING_REFUSALS) { for (Integer count : CEILING_REFUSALS.values()) total += count.intValue(); }
        return total;
    }

    /** Which owners the ceiling has refused a placement to, in the order it first refused them. */
    public static java.util.Set<String> ceilingRefusedOwners() {
        synchronized (CEILING_REFUSALS) {
            return java.util.Collections.unmodifiableSet(
                    new java.util.LinkedHashSet<String>(CEILING_REFUSALS.keySet()));
        }
    }

    /** Forgets the refusal tally and the once-per-owner log gate. */
    public static void resetCeilingRefusals() { CEILING_REFUSALS.clear(); }

    /** True when this authored NPC has an owner instead of a table row. */
    public static boolean isOwnedNpc(NPC npc) {
        return Native950QuestNpcs.owned(npc) || Native950Gravestones.grave(npc) != null;
    }

    /** True when any authored owner accounts for this NPC. */
    public static boolean accounts(NPC npc) {
        if (npc == null) return false;
        if (isOwnedNpc(npc)) return true;
        com.rs.game.WorldTile home = npc.getRespawnTile();
        return home != null
                && isAuthoredRow(npc.getId(), home.getX(), home.getY(), home.getPlane());
    }
}
