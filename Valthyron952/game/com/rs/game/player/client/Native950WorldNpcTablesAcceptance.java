package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * Real-cache acceptance for the round-2 world NPC coverage: the forty-three countryside tables
 * harvested from the RuneScape Wiki's NPC map pins, and the 910 -&gt; 950 identity remap that
 * rescues refused legacy spawn rows.
 *
 * <p>What it proves, against the installed 950 cache and nothing else:</p>
 * <ol>
 *   <li>every shipped row loads through {@link Native950Cities} - pinned identity, decoded name,
 *       plane, tile range, wander bound, area column, global dedupe, and no tile in the one
 *       coordinate frame this pass proved the wiki does not share with the cache;</li>
 *   <li>no countryside row stands on a tile a city or dungeon table already owns, none duplicates
 *       an (id, tile) another authored owner already places, and no countryside block takes a
 *       region over, so the legacy population it shares ground with is never suppressed;</li>
 *   <li>the remap table resolves only ids the validity gate refuses, every target still decodes to
 *       the name the table records, and an unmapped id is still refused;</li>
 *   <li>two regions the new tables cover populate on the world thread and their NPCs reach a
 *       native player's viewport <b>as decoded NPC_INFO frames</b> off a real 950 ISAAC transport,
 *       not as a helper's return value.</li>
 * </ol>
 *
 * <p>Owns an ephemeral daemon world and an EmbeddedChannel only: no listening socket, no
 * authentication, no account files. Run with {@code -Dvalthyron.native.verifyCache=true}.</p>
 *
 * <p>Usage: {@code Native950WorldNpcTablesAcceptance <950-flat-cache-directory> [data-root]}
 */
public final class Native950WorldNpcTablesAcceptance {

    /**
     * The two regions driven end to end, with the total overlay rows each carries: the Gnome
     * Stronghold (121, all countryside) and the Karamja jungle north of Brimhaven (118, of which
     * 117 are countryside and one comes from the Brimhaven city table).
     */
    private static final int[][] VIEWPORT_REGIONS = {{9782, 121}, {11566, 118}};

    /**
     * Rows per countryside block, as shipped. A change here is a change to the world's population.
     *
     * <p>Verification removed 222 of the first generation's rows. Three (world-2-3) stood on a
     * tile the City of Um table already uses and twelve (world-5-6, world-6-6) were an (id, tile)
     * another authored owner already places - see {@link #supplementsAddOnly}. The other 207 were
     * three whole blocks, world-7-7, world-7-8 and world-8-8, plus two world-scattered rows: the
     * wiki draws Anachronia and the Herblore Habitat in a frame offset from this cache's by
     * (+1536,-1920), so those pins stood 1,536 tiles west and 1,920 tiles north of the island -
     * see {@link #WIKI_FRAME_ANACHRONIA}.</p>
     */
    // NPCSPAWNS menaphos-sophanem: world-6-5 441 -> 372; its 69 Sophanem-town rows moved to the
    // sophanem takeover table (Native950Cities), which rebuilds the town from the current wiki.
    private static final String[][] AREA_ROWS = {
        // NPCSPAWNS2 merge: world-4-5/4-6/4-7/5-19/5-5/5-6/5-7/6-7 re-measured after all ten round-2 branches (29 Sep).
        // NPCSPAWNS3 merge: world table counts re-measured after the ten follow-up branches (29 Sep).
        {"world-1-0", "32"}, {"world-2-10", "65"}, {"world-2-3", "31"}, {"world-2-9", "41"},
        {"world-3-10", "32"}, {"world-3-2", "135"}, {"world-3-3", "22"}, {"world-3-6", "122"},
        {"world-3-8", "26"}, {"world-3-9", "103"}, {"world-4-18", "145"}, {"world-4-20", "42"},
        // NPCSPAWNS2 lunar-fremennikisles: world-4-7 252 -> 246 (six quest-only Cyrisus rows on Lunar Isle removed; the Dream Mentor module places its own).
        {"world-4-5", "291"}, {"world-4-6", "1124"}, {"world-4-7", "256"}, {"world-4-8", "34"}, // NPCSPAWNS prifddinas-lletya: Rhodri Dail, Captain Muggin, Hefin monk 20270 moved to the Prifddinas table (city ground is plane 1)
        {"world-4-9", "50"}, {"world-5-10", "107"}, {"world-5-18", "76"}, {"world-5-19", "191"},
        // NPCSPAWNS burthorpe-taverley: world-5-6 811 -> 810 (Peppermint girl 30759, a Christmas-event NPC, removed).
        // NPCSPAWNS2 brimhaven-musapoint: world-5-6 810 -> 809 (Mira 31027, a 2024 Pride event NPC at Musa Point, removed).
        {"world-5-20", "60"}, {"world-5-5", "446" /* NPCSPAWNS3 anachronia: 445 - 8 stacked Herblore Habitat god jadinkos + 2 Zamorak jadinkos */}, {"world-5-6", "839"}, {"world-5-7", "597"},
        {"world-5-8", "47"}, {"world-5-9", "102"}, {"world-6-14", "21"}, {"world-6-18", "174"},
        {"world-6-19", "77"}, {"world-6-5", "384"}, {"world-6-6", "1159" /* NPCSPAWNS: 1064 - 26 Varrock/Edgeville event rows - 2 Lumbridge (Cook's brother, Foreman George); NPCSPAWNS2 nardah-shantay: +1 Irena 835 at Shantay Pass; NPCSPAWNS3 morytania: +93 Mort'ton/Burgh/Mort Myre wiki rows */}, {"world-6-7", "437"},
        {"world-7-17", "97"}, {"world-7-19", "26"}, {"world-7-3", "7"}, {"world-7-4", "41"},
        {"world-7-5", "217"}, {"world-7-6", "481" /* NPCSPAWNS3 morytania: +21 Darkmeyer wiki rows */}, {"world-7-9", "46"},
        // NPCSPAWNS canifis-portphasmatys: world-7-6 456 -> 460, the wiki's Port Phasmatys Droalak, Melina and
        // two Bill Teach rows the harvest refused as unnamed morph parents (see the table's trailing note).
        {"world-scattered", "366"},
    };

    /**
     * {@code minX, maxX, minY, maxY} of the rectangle the RuneScape Wiki draws Anachronia and the
     * Herblore Habitat in. It is not this cache's frame: {@code Native950ModernAreas} ships 285
     * Anachronia rows at x 5199..5727, y 2096..2550, and the offset
     * {@code tools/npcplace/ModernAreaTableGenerator.java} recorded is {@code wiki + (1536,-1920)}.
     * Measured on the 199 {@code Object ID} pins inside this rectangle, the raw wiki coordinates
     * hit the right object in the decoded 950 landscape 27.6% of the time and the same pins
     * shifted hit 66.3%, against 82.8% for pins the wiki already publishes in the real frame.
     * No countryside row may stand here.
     */
    private static final int[] WIKI_FRAME_ANACHRONIA = {3648, 4223, 3968, 4543};

    /**
     * Shipped size of the remap table: rows, distinct targets, legacy placements it rescues.
     * Round 3 (stream spawns3) added the three Prifddinas Waterfall urchin fishing spots
     * (21778/21779/21780, 7 placements) through npc-remap-spawns3-950.tsv: 23 -> 26 rows,
     * 21 -> 24 targets, 85 -> 92 placements.
     */
    private static final int REMAP_ROWS = 26, REMAP_TARGETS = 24, REMAP_PLACEMENTS = 92;

    static int checks;
    static void check(boolean result, String message) {
        checks++;
        if (!result) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950WorldNpcTablesAcceptance <950-flat-cache-directory> [data-root]");
        System.setProperty(Native950Cities.OVERLAY_PROPERTY, "true");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        if (args.length > 1) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.init();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(1800, TimeUnit.SECONDS);
        System.out.println("PASS world NPC tables: " + checks + " actual-cache checks.");
        System.out.println("LIMIT: table loading, identity, tile validity, region population and viewport"
                + " publication only. Nothing is claimed about dialogue, combat, drops or wander behaviour"
                + " for the harvested creatures, and nothing about the map ids whose frame this pass could"
                + " not evidence - see reports/r2-npcwiki-2026-09-21.md.");
    }

    static void run() {
        tables();
        supplementsAddOnly();
        remap();
        viewport();
        ceiling();
    }

    // ------------------------------------------------------------------ the authored ceiling

    /**
     * Rows of the ten hand-authored city tables (Lumbridge, Varrock, Falador, Ardougne, Al Kharid,
     * Edgeville, Taverley, Yanille, Rellekka, Havenhythe), which this acceptance does not switch on
     * - each has its own {@code -D} flag and its own pin file. Measured by
     * {@code tools/npcwiki/AuthoredCeilingProbe.java} against the installed cache.
     */
    private static final int HAND_AUTHORED_CITY_ROWS = 1784;

    /**
     * Authored NPCs placed by an owner with anchors instead of a table: 2 transport piers,
     * 4 canoe instructors, 2 Karamja ferrymen, 5 carpet merchants, 5 charter crew members, the
     * tutorial guide, 3 clue-step NPCs, Millie, Fred, Hetty/Betty/the rat, Harlow, 8 Warriors'
     * Guild staff and cyclopes, the Hefin light creature and Aereck and Urhney. Counted from the
     * constants in those classes; the per-player owners ({@code Native950QuestNpcs},
     * {@code Native950Gravestones}) are excluded because they already refuse at the ceiling.
     */
    private static final int SINGLE_NPC_OWNERS = 40; // + Harmony Island tool leprechaun (Native950LeprechaunSpawns)

    /**
     * Every authored owner {@code Native950World.drainSpawnRegions} calls, with a tile it places
     * on, so the sweep below can hand each one a region it actually covers. The tiles are the
     * anchors those classes declare; the region is computed from the tile rather than written out.
     */
    private static final Object[][] DRAIN_OWNERS = {
        { "tutorial", Native950Tutorial.ANCHOR },
        { "ingredientGuides", new WorldTile(3169, 3306, 0) },   // Millie Miller
        { "sheepShearer", new WorldTile(3206, 3290, 0) },       // Fred the Farmer
        { "witchsPotion", new WorldTile(2968, 3206, 0) },       // Hetty
        { "clues", new WorldTile(3223, 3225, 0) },              // Hans, clue step 2681
        { "vampyreSlayer", Native950VampyreSlayer.HARLOW_TILE },
        { "warriorsGuild", new WorldTile(2857, 3546, 0) },      // the guild entrance
        { "transports", new WorldTile(2858, 3406, 0) },         // Taverley pier, Bryll Thoksdottir
        { "canoes", new WorldTile(3233, 3250, 0) },             // Lumbridge canoe station
        { "karamjaFerry", new WorldTile(3028, 3216, 0) },       // Port Sarim ferryman
        { "magicCarpets", new WorldTile(3311, 3109, 0) },       // Shantay Pass carpet merchant
        { "charterShips", new WorldTile(2760, 3239, 0) },       // Brimhaven charter crew
        { "agilityCourses", Native950AgilityCourses.HEFIN_LIGHT_TILE },
        { "restlessGhost", new WorldTile(3244, 3205, 0) },      // Father Aereck, already guarded
        { "leprechaunSpawns", new WorldTile(3796, 2837, 0) },   // Harmony Island tool leprechaun
    };

    /**
     * The ceiling, and what a world tour that reaches it actually does.
     *
     * <p>Nothing frees an authored NPC, so {@code MAX_AUTHORED_NPCS} is a bound on the whole
     * authored corpus rather than on one region, and the corpus is now 13,608 rows. Two things
     * have to hold and neither did before this pass:</p>
     * <ol>
     *   <li>the ceiling clears the corpus, so a full tour places all of it;</li>
     *   <li>and reaching the ceiling is still harmless. Every owner below is called from
     *       {@code Native950World.drainSpawnRegions}, which has no guard of its own, and the world
     *       thread's {@code catch (Throwable)} closes <b>every live session</b> - so one
     *       over-ceiling region used to disconnect the whole server. The roster is saturated here
     *       the way the quest acceptances saturate it, then every drain owner is called for a
     *       region it covers, and no roster-full refusal may escape any of them.</li>
     * </ol>
     */
    static void ceiling() {
        int corpus = Native950Cities.spawns().size() + Native950ModernAreas.spawns().size()
                + Native950Necromancy.spawns().size() + HAND_AUTHORED_CITY_ROWS + SINGLE_NPC_OWNERS;
        check(Native950World.MAX_AUTHORED_NPCS >= corpus,
                "The authored ceiling " + Native950World.MAX_AUTHORED_NPCS
                        + " is below the shipped authored corpus " + corpus
                        + ": a world tour would stop placing wiki NPCs part-way through the map");
        check(Native950World.MAX_AUTHORED_NPCS <= com.rs.Settings.SV_NPCS_LIMIT / 2,
                "The authored ceiling has stopped leaving the legacy channel half the EntityList");

        Native950World world = Native950World.getInstance();
        Set<NPC> authored = authoredSet(world);
        Set<NPC> original = new LinkedHashSet<NPC>(authored);
        Native950AuthoredSources.resetCeilingRefusals();
        int swept = 0;
        List<String> ownContract = new ArrayList<String>();
        try {
            // Distinct objects: the authored set is identity-keyed, and chicken 41 is a 910 id the
            // validity table calls safe, so nothing here depends on any overlay table.
            WorldTile spare = new WorldTile(3222, 3218, 0);
            while (authored.size() < Native950World.MAX_AUTHORED_NPCS)
                authored.add(NPC.createNative950Diagnostic(41, spare));
            check(!world.hasAuthoredNpcCapacity(), "The saturation did not reach the ceiling");
            for (Object[] owner : DRAIN_OWNERS) {
                String name = (String) owner[0];
                WorldTile anchor = (WorldTile) owner[1];
                World.getRegion(anchor.getRegionId(), true);
                try {
                    int placed = populate(name, anchor.getRegionId());
                    check(placed == 0, name + " placed " + placed + " NPCs with the roster full");
                } catch (IllegalStateException failure) {
                    check(!Native950AuthoredSources.isRosterFull(failure),
                            "The roster-full refusal escaped " + name
                                    + " into the region drain: " + failure.getMessage());
                    // Any other IllegalStateException is that owner's own drifted-anchor contract
                    // and is not this check's business; it simply did not reach the channel.
                    ownContract.add(name + ": " + failure.getMessage());
                    continue;
                }
                swept++;
            }
        } finally {
            authored.retainAll(original);
        }
        Set<String> refused = Native950AuthoredSources.ceilingRefusedOwners();
        check(refused.size() >= 6, "Only " + refused.size() + " drain owners reached the ceiling ("
                + refused + "); the sweep is not exercising the guard");
        check(world.authoredNpcCount() == original.size(), "The ceiling sweep leaked authored NPCs");
        System.out.println("PASS ceiling: MAX_AUTHORED_NPCS=" + Native950World.MAX_AUTHORED_NPCS
                + " holds the " + corpus + "-row authored corpus (" + Native950Cities.spawns().size()
                + " wiki overlay + " + HAND_AUTHORED_CITY_ROWS + " hand-authored city + "
                + Native950ModernAreas.spawns().size() + " modern area + "
                + Native950Necromancy.spawns().size() + " Necromancy + " + SINGLE_NPC_OWNERS
                + " single-NPC owners); with the roster saturated, " + swept + " of "
                + DRAIN_OWNERS.length + " drain owners ran to completion and "
                + Native950AuthoredSources.ceilingRefusals() + " placements were refused across "
                + refused + " without one refusal escaping into the drain"
                + (ownContract.isEmpty() ? "" : "; owners that raised their own anchor contract"
                        + " instead of reaching the channel: " + ownContract) + ".");
    }

    /** Calls one drain owner's {@code populateRegion} by name; the owners share no interface. */
    private static int populate(String owner, int region) {
        if ("tutorial".equals(owner)) return Native950Tutorial.populateRegion(region);
        if ("ingredientGuides".equals(owner)) return Native950IngredientGuides.populateRegion(region);
        if ("sheepShearer".equals(owner)) return Native950SheepShearer.populateRegion(region);
        if ("witchsPotion".equals(owner)) return Native950WitchsPotion.populateRegion(region);
        if ("clues".equals(owner)) return Native950Clues.populateRegion(region);
        if ("vampyreSlayer".equals(owner)) return Native950VampyreSlayer.populateRegion(region);
        if ("warriorsGuild".equals(owner)) return Native950WarriorsGuild.populateRegion(region);
        if ("transports".equals(owner)) return Native950Transports.populateRegion(region);
        if ("canoes".equals(owner)) return Native950Canoes.populateRegion(region);
        if ("karamjaFerry".equals(owner)) return Native950KaramjaFerry.populateRegion(region);
        if ("magicCarpets".equals(owner)) return Native950MagicCarpets.populateRegion(region);
        if ("charterShips".equals(owner)) return Native950CharterShips.populateRegion(region);
        if ("agilityCourses".equals(owner)) return Native950AgilityCourses.populateRegion(region);
        if ("restlessGhost".equals(owner)) return Native950RestlessGhost.populateRegion(region);
        if ("leprechaunSpawns".equals(owner)) return Native950LeprechaunSpawns.populateRegion(region);
        throw new IllegalArgumentException("Unknown drain owner " + owner);
    }

    /** The world's private authored set, saturated the way the quest acceptances saturate it. */
    @SuppressWarnings("unchecked")
    private static Set<NPC> authoredSet(Native950World world) {
        try {
            java.lang.reflect.Field field = Native950World.class.getDeclaredField("authoredNpcs");
            field.setAccessible(true);
            return (Set<NPC>) field.get(world);
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("The authored population set moved: " + failure);
        }
    }

    // ------------------------------------------------------------------ the tables

    static void tables() {
        Native950Cities.verifyCacheBindings();
        List<Native950Cities.Spawn> rows = Native950Cities.spawns();
        Set<String> supplements = new TreeSet<String>(Arrays.asList(Native950Cities.supplementAreas()));
        check(supplements.size() == AREA_ROWS.length,
                "Countryside block count changed: " + supplements.size());

        Map<String, Integer> counted = new TreeMap<String, Integer>();
        Set<String> identities = new HashSet<String>();
        Set<Integer> ids = new TreeSet<Integer>();
        int supplementRows = 0;
        for (Native950Cities.Spawn row : rows) {
            check(identities.add(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane),
                    "Duplicate (npcId,x,y,plane) survived the loader: " + row.npcId
                            + " at " + row.x + "," + row.y + "," + row.plane);
            if (!supplements.contains(row.area)) continue;
            supplementRows++;
            ids.add(Integer.valueOf(row.npcId));
            Integer previous = counted.get(row.area);
            counted.put(row.area, Integer.valueOf(previous == null ? 1 : previous.intValue() + 1));

            check(row.plane >= 0 && row.plane <= 3, "Row outside plane 0-3: " + row.npcId);
            check(row.x >= 1 && row.y >= 1 && row.x <= 16383 && row.y <= 16383,
                    "Row outside the 950 wire range: " + row.npcId);
            check(row.wander >= 0 && row.wander <= 8,
                    "Row wander outside the authored channel's bound: " + row.npcId + " " + row.wander);
            // The map square must exist, or nothing can ever load where the wiki drew the pin.
            int archive = Utils.getMapArchiveId(row.x >> 6, row.y >> 6);
            check(archive >= 0 && Cache.STORE.getIndexes()[5].fileExists(archive, 0),
                    "Row stands on a map square this cache does not hold: " + row.npcId
                            + " at " + row.x + "," + row.y);
            // Identity is the cache's, not the harvest's: the definition must decode, carry the
            // name the table records, and be creatable by the authored channel.
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(row.npcId);
            check(definition != null && definition.decodeFailure == null,
                    "Row identity no longer decodes: " + row.npcId);
            check(row.name.equals(definition.name),
                    "Row name drifted from the cache: " + row.npcId + " '" + row.name + "'");
            check(definition.transformTo == null, "Row is a transform base: " + row.npcId);
            check(definition.size >= 1 && definition.size <= 255, "Row size out of range: " + row.npcId);
            check(Native950Cities.npc(row.npcId), "Row identity is not pinned: " + row.npcId);
            // A legal tile in the wrong frame is the dangerous case: it loads and walks, it is
            // simply not where the wiki meant. This is the one frame this pass proved wrong.
            check(!(row.x >= WIKI_FRAME_ANACHRONIA[0] && row.x <= WIKI_FRAME_ANACHRONIA[1]
                            && row.y >= WIKI_FRAME_ANACHRONIA[2] && row.y <= WIKI_FRAME_ANACHRONIA[3]),
                    "Row stands in the wiki's Anachronia frame, not this cache's: " + row.npcId
                            + " at " + row.x + "," + row.y);
        }

        int expected = 0;
        for (String[] area : AREA_ROWS) {
            Integer actual = counted.get(area[0]);
            check(actual != null && actual.intValue() == Integer.parseInt(area[1]),
                    "Row count for " + area[0] + " changed: " + actual + " (expected " + area[1] + ")");
            expected += Integer.parseInt(area[1]);
        }
        check(supplementRows == expected, "The blocks do not account for every countryside row: "
                + supplementRows + " vs " + expected);
        System.out.println("PASS tables: " + supplementRows + " countryside rows over " + ids.size()
                + " distinct pinned identities in " + AREA_ROWS.length + " blocks, every one decoded"
                + " from the installed cache and standing on a map square it holds.");
    }

    // ------------------------------------------------------------------ add-only behaviour

    static void supplementsAddOnly() {
        List<Native950Cities.Spawn> rows = Native950Cities.spawns();
        Set<String> supplements = new TreeSet<String>(Arrays.asList(Native950Cities.supplementAreas()));

        // No countryside row may stand on a tile a takeover table already owns: the new tables
        // only ever add NPCs to the world, they never move or replace one.
        Set<String> takeoverTiles = new HashSet<String>();
        for (Native950Cities.Spawn row : rows)
            if (!supplements.contains(row.area))
                takeoverTiles.add(row.x + ":" + row.y + ":" + row.plane);
        int shared = 0;
        for (Native950Cities.Spawn row : rows)
            if (supplements.contains(row.area)
                    && takeoverTiles.contains(row.x + ":" + row.y + ":" + row.plane)) shared++;
        check(shared == 0, shared + " countryside rows stand on a tile a city or dungeon table owns");

        // Nor may a countryside row belong to one of the OTHER authored owners - the City of Um,
        // the modern areas, the transport piers, the guild cyclopes, the quest and clue NPCs.
        // Native950Cities.place dedupes against its own population only and so does every owner,
        // so a row both channels name is a second copy of the creature on the same tile; for the
        // Warriors' Guild cyclopes it would also be a copy carrying this table's wander radius
        // instead of the guild's authored combat profile. The harvest refuses such a row
        // (tools/npcwiki/WorldTableGenerator.java) and this is what holds it to that.
        Set<String> foreignTiles = new HashSet<String>();
        for (Native950Necromancy.Spawn row : Native950Necromancy.spawns())
            foreignTiles.add(row.x + ":" + row.y + ":" + row.plane);
        for (Native950ModernAreas.Spawn row : Native950ModernAreas.spawns())
            foreignTiles.add(row.x + ":" + row.y + ":" + row.plane);
        int foreignRow = 0, foreignTile = 0;
        for (Native950Cities.Spawn row : rows) {
            if (!supplements.contains(row.area)) continue;
            if (Native950AuthoredSources.isForeignAuthoredRow(row.npcId, row.x, row.y, row.plane)) foreignRow++;
            if (foreignTiles.contains(row.x + ":" + row.y + ":" + row.plane)) foreignTile++;
        }
        check(foreignRow == 0, foreignRow + " countryside rows are already placed by another authored owner");
        check(foreignTile == 0, foreignTile
                + " countryside rows stand on a tile the City of Um or modern-area table already uses");

        // A countryside block must not take its regions over. Suppression is what empties a region
        // of its legacy population, and a block that holds three wiki pins must never do that.
        Set<Integer> takeover = Native950Cities.takeoverRegions();
        Set<Integer> supplementOnly = new TreeSet<Integer>();
        for (Native950Cities.Spawn row : rows)
            if (supplements.contains(row.area)) supplementOnly.add(Integer.valueOf(row.regionId()));
        for (Native950Cities.Spawn row : rows)
            if (!supplements.contains(row.area)) supplementOnly.remove(Integer.valueOf(row.regionId()));
        check(!supplementOnly.isEmpty(), "The countryside blocks cover no region of their own");
        for (Integer region : supplementOnly) {
            check(!takeover.contains(region), "A countryside block took region " + region + " over");
            check(!Native950Cities.suppresses(region.intValue(), 1, "Man"),
                    "A countryside-only region suppresses its legacy population: " + region);
        }
        // and the takeover tables still do suppress, or the city overlays would stop working.
        check(!takeover.isEmpty(), "The city and dungeon tables stopped owning any region");
        int suppressed = 0;
        for (Integer region : takeover)
            if (Native950Cities.suppresses(region.intValue(), 1, "Man")) suppressed++;
        check(suppressed == takeover.size(),
                "A city or dungeon region stopped suppressing: " + suppressed + " of " + takeover.size());

        // The two answers a production caller reads together have to agree. Native950Cities
        // declines to suppress a countryside region because it does not OWN it, and the one
        // production caller (r2/npcworld's Native950CityPopulations) reads "covers the region and
        // declines to suppress" as a deliberate exemption that overrides every other owner. So
        // regions() must report ownership, not row presence: sixteen countryside rows stand inside
        // Lumbridge's own region 12850, and while regions() reported that region, those rows
        // vetoed Lumbridge's takeover and left all 93 of its legacy rows standing.
        check(Native950Cities.regions().equals(takeover),
                "Native950Cities.regions() no longer reports exactly the regions it owns");
        for (Integer region : supplementOnly)
            check(!Native950Cities.regions().contains(region),
                    "A countryside-only region is reported as covered: " + region);
        Set<Integer> rowRegions = Native950Cities.rowRegions();
        check(rowRegions.containsAll(takeover) && rowRegions.size() > takeover.size(),
                "rowRegions() must be every region with a row, a strict superset of the owned ones");
        int shipped12850 = 0;
        for (Native950Cities.Spawn row : Native950Cities.rows(12850))
            if (supplements.contains(row.area)) shipped12850++;
        check(shipped12850 > 0, "The Lumbridge-region countryside rows this rule exists for are gone");
        check(rowRegions.contains(Integer.valueOf(12850)) && !takeover.contains(Integer.valueOf(12850)),
                "Region 12850 must carry countryside rows without being reported as owned");
        System.out.println("PASS ownership: regions() reports the " + takeover.size()
                + " owned regions only, rowRegions() all " + rowRegions.size() + " with a row, and the "
                + shipped12850 + " countryside rows inside Lumbridge's region 12850 no longer veto"
                + " its takeover.");

        System.out.println("PASS add-only: " + supplementOnly.size() + " regions are countryside-only and"
                + " none of them suppresses a legacy row, while all " + takeover.size()
                + " city and dungeon regions still do; 0 countryside rows share a takeover tile and"
                + " 0 duplicate a row another authored owner already places.");
    }

    // ------------------------------------------------------------------ the remap

    static void remap() {
        Native950NpcRemap.verifyCacheBindings();
        check(Native950NpcRemap.size() == REMAP_ROWS,
                "Remap table size changed: " + Native950NpcRemap.size());
        Native950IdValidity validity = Native950IdValidity.get();
        Set<Integer> targets = new TreeSet<Integer>();
        for (Integer legacyId : Native950NpcRemap.legacyIds()) {
            int id = legacyId.intValue();
            check(!validity.verdict(Native950IdValidity.Kind.NPC, id).isSafe(),
                    "Remap row for an id the validity gate already allows: " + id);
            int target = Native950NpcRemap.target(id);
            check(target != Native950NpcRemap.NONE, "Remap lost its own row: " + id);
            targets.add(Integer.valueOf(target));
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(target);
            check(definition != null && definition.decodeFailure == null,
                    "Remap target no longer decodes: " + target);
            check(definition.name != null && definition.name.equals(Native950NpcRemap.cacheName(target)),
                    "Remap target name drifted: " + target + " -> " + (definition == null ? "?" : definition.name));
            check(definition.transformTo == null, "Remap target is a transform base: " + target);
            check(Native950NpcRemap.isTarget(target), "Remap target is not recognised as one: " + target);
            check(Native950NpcRemap.evidence(id) != null && !Native950NpcRemap.evidence(id).isEmpty(),
                    "Remap row carries no evidence: " + id);
        }
        check(targets.size() == REMAP_TARGETS, "Remap target count changed: " + targets.size());

        // An id the table does not name stays refused. NPC 42 is the Sheep-to-"Bill" repurpose the
        // validity gate exists to catch, and nothing here may rescue it.
        check(Native950NpcRemap.target(42) == Native950NpcRemap.NONE,
                "The remap rescued NPC 42, the repurpose the gate exists to catch");
        check(Native950NpcRemap.target(5077) == Native950NpcRemap.NONE,
                "The remap rescued NPC 5077, which has no named definition in either cache");
        check(Native950NpcRemap.target(-1) == Native950NpcRemap.NONE, "Negative ids must not resolve");
        check(Native950NpcRemap.target(65535) == Native950NpcRemap.NONE, "Out-of-range ids must not resolve");

        // And the rescue is worth what the table says: count the legacy placements it recovers.
        int rescued = 0, stillRefused = 0;
        for (int region = 0; region <= 65535; region++)
            for (com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.Native950Spawn row
                    : com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser.native947Spawns(region)) {
                if (validity.verdict(Native950IdValidity.Kind.NPC, row.npcId).isSafe()) continue;
                if (Native950NpcRemap.target(row.npcId) != Native950NpcRemap.NONE) rescued++;
                else stillRefused++;
            }
        check(rescued == REMAP_PLACEMENTS,
                "The remap now rescues " + rescued + " legacy placements, not " + REMAP_PLACEMENTS);
        System.out.println("PASS remap: " + REMAP_ROWS + " rows over " + REMAP_TARGETS
                + " pinned targets rescue " + rescued + " legacy spawn placements; " + stillRefused
                + " placements stay refused and NPC 42 is still one of them.");
    }

    // ------------------------------------------------------------------ viewport, from decoded frames

    static void viewport() {
        for (int[] region : VIEWPORT_REGIONS) publish(region[0], region[1]);
    }

    private static void publish(int regionId, int expectedRows) {
        check(Native950Cities.rows(regionId).size() == expectedRows,
                "Region " + regionId + " row count changed: " + Native950Cities.rows(regionId).size());
        World.getRegion(regionId, true);
        int placed = Native950Cities.populateRegion(regionId);
        check(placed > 0, "Region " + regionId + " placed no countryside NPC at all");

        WorldTile stand = standingTile(regionId);
        check(stand != null, "No free tile beside a countryside row in region " + regionId);

        Native950Isaac inbound = new Native950Isaac(new int[] {9, 5, 0, 1});
        Native950Isaac outbound = new Native950Isaac(new int[] {59, 55, 50, 51});
        Native950Isaac mirror = new Native950Isaac(new int[] {59, 55, 50, 51});
        Native950GameTransport transport = new Native950GameTransport(inbound, outbound, Thread.currentThread());
        EmbeddedChannel channel = new EmbeddedChannel(transport);
        Player player = Player.createNative950("npcwiki-probe-" + regionId, stand, channel);
        player.setIndex(1);
        player.setActive(true);
        try {
            World.addNative950Player(player, 1);
            World.updateEntityRegion(player);
            player.loadMapRegions();
            player.getAppearence().generateAppearenceData();
            player.resetMasks();

            List<NPC> nearby = Native950NpcViewport.nearbyNpcs(player);
            Native950World world = Native950World.getInstance();
            int authoredNearby = 0;
            for (NPC npc : nearby) if (world.isAuthoredNpc(npc)) authoredNearby++;
            check(authoredNearby > 0, "No countryside NPC is a viewport candidate in region " + regionId);

            Native950NpcViewport viewport = new Native950NpcViewport();
            viewport.synchronize(player, channel, 7, false, nearby);
            List<byte[]> frames = drain(channel, mirror, ServerPacket.NPC_INFO);
            check(!frames.isEmpty(), "No NPC_INFO frame reached the 950 byte transport for region " + regionId);
            int bytes = 0;
            for (byte[] frame : frames) bytes += frame.length;
            check(bytes > 0, "The NPC_INFO frame for region " + regionId + " carried no body");

            int[] indices = viewport.snapshot().indices;
            check(indices.length > 0, "The viewport published no NPC in region " + regionId);
            check(indices.length <= 255, "A viewer cannot hold more than the protocol's 255 local NPCs");
            check(viewport.unclassifiedDrops() == 0, "The viewport refused " + viewport.unclassifiedDrops()
                    + " countryside NPCs as unclassified in region " + regionId);
            Set<Integer> published = new LinkedHashSet<Integer>();
            for (int index : indices) published.add(Integer.valueOf(index));
            int authoredPublished = 0, rowsPublished = 0;
            for (NPC npc : nearby) {
                if (!published.contains(Integer.valueOf(npc.getIndex()))) continue;
                check(world.isAuthoredNpc(npc), "A non-authored NPC reached this viewport: " + npc.getId());
                authoredPublished++;
                WorldTile home = npc.getRespawnTile();
                if (Native950Cities.isAuthoredRow(npc.getId(), home.getX(), home.getY(), home.getPlane()))
                    rowsPublished++;
            }
            check(authoredPublished > 0, "The viewport dropped every countryside NPC in region " + regionId);
            check(rowsPublished == authoredPublished,
                    "A published NPC is not a row of any overlay table in region " + regionId);
            System.out.println("PASS viewport region " + regionId + ": " + placed + " rows placed, a player at "
                    + stand.getX() + "," + stand.getY() + "," + stand.getPlane() + " was told about "
                    + authoredPublished + " of the " + authoredNearby + " candidates in "
                    + frames.size() + " decoded NPC_INFO frame(s), " + bytes + " body bytes.");
        } finally {
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    /** A free tile inside this region, as close as possible to one of its rows. */
    private static WorldTile standingTile(int regionId) {
        for (Native950Cities.Spawn row : Native950Cities.rows(regionId)) {
            if (row.plane != 0) continue;
            for (int dx = -2; dx <= 2; dx++)
                for (int dy = -2; dy <= 2; dy++) {
                    int x = row.x + dx, y = row.y + dy;
                    if ((((x >> 6) << 8) + (y >> 6)) != regionId) continue;
                    if (World.isFloorFree(0, x, y)) return new WorldTile(x, y, 0);
                }
        }
        return null;
    }

    /** Decodes the channel's outbound bytes through the 950 ISAAC framing and keeps one kind. */
    private static List<byte[]> drain(EmbeddedChannel channel, Native950Isaac mirror, ServerPacket wanted) {
        List<byte[]> kept = new ArrayList<byte[]>();
        channel.flush();
        channel.runPendingTasks();
        Object value;
        while ((value = channel.readOutbound()) != null) try {
            check(value instanceof ByteBuf, "Native frames must reach the byte transport");
            ByteBuf data = (ByteBuf) value;
            while (data.isReadable()) {
                int opcode = (data.readUnsignedByte() - mirror.getAsInt()) & 255;
                if (opcode >= 128)
                    opcode = ((opcode - 128) << 8) | ((data.readUnsignedByte() - mirror.getAsInt()) & 255);
                ServerPacket kind = null;
                for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) kind = row;
                check(kind != null, "Unknown native output or cipher mismatch: " + opcode);
                int length = kind.size();
                if (length == -1) length = data.readUnsignedByte();
                else if (length == -2) length = data.readUnsignedShort();
                check(length >= 0 && length <= data.readableBytes(), "Invalid framed length for " + kind);
                byte[] body = new byte[length];
                data.readBytes(body);
                if (kind == wanted) kept.add(body);
            }
        } finally {
            ReferenceCountUtil.release(value);
        }
        return kept;
    }

    private Native950WorldNpcTablesAcceptance() { }
}
