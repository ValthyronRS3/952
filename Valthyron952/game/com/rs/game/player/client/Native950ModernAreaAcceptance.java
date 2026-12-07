package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.npc.combat.NPCCombatDefinition;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.channel.embedded.EmbeddedChannel;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * Modern-area NPC placement (phase 2): the whole authored population of Menaphos, Anachronia, the
 * City of Um and the Archaeology dig sites, driven against the read-only 950 cache on an embedded
 * channel with a temporary player. No account files, no listeners, no authentication.
 *
 * <p>Run with {@code -Dvalthyron.native.verifyCache=true}. The second argument, when given, is the
 * staged {@code data/} root to read {@code npcs/combatDefs.json} and {@code npcs/npcstats.json}
 * from - the branch's own {@code data/} directory while it is unmerged, since the sync to
 * {@code Valthyron952/data} happens at deploy time.</p>
 */
public final class Native950ModernAreaAcceptance {

    static int checks;
    static void check(boolean result, String message) { checks++; if (!result) throw new AssertionError(message); }

    /** Every Anachronia varbit shell the wiki pins, and the transform child the table places instead. */
    private static final int[][] SHELLS = {
        {26426, 26427}, {26428, 26429}, {26398, 26399}, {26400, 26402},
        {26418, 26419}, {26420, 26421}, {26422, 26423}, {26424, 26425},
        {26407, 26408}, {26411, 26412}, {26413, 26414}, {26416, 26417},
        // NPCSPAWNS3 anachronia: {26728, 26743} dropped - the Farmers' Market buyer shell is placed by Native950Pof,
        // so the table no longer names a permanent Steven.
        {13109, 13119}, {13121, 13130}, {13122, 13131}, {13133, 13142},
        {13134, 13143}, {13145, 13154}, {13146, 13155},
    };

    /**
     * The five melee Slayer creatures this pass added to {@code data/npcs/combatDefs.json}, with
     * the RuneScape Wiki's own numbers: {id, life points, max hit, attack speed}. Life points are
     * divided by ten to reach the engine's own health unit; the max hit and the speed are the
     * wiki's verbatim and are independently confirmed by cache params 641 (x10) and 14. The rows
     * are authored in life points, which the catalogue now declares (TOP50 combatdata, #11): the
     * profile carries the max hit in engine HP (life points / 10) and is rolled exactly.
     */
    private static final int[][] MELEE_DINOSAURS = {
        {26559, 45000, 1224, 4},   // Feral Dinosaur
        {26560, 70000, 1296, 4},   // Brutish dinosaur
        {26561, 35000, 1296, 5},   // Venomous dinosaur
        {26562, 65000, 1368, 4},   // Ripper dinosaur
        {26565, 42000, 1152, 4},   // Devil's snare
    };

    /**
     * The three ranged/magic Slayer creatures, armed since item 10 lifted the non-melee gate:
     * {id, life points, retail max hit (cache param 643/965 / 10), attack speed, style}. The
     * Luminous snaggler's wiki max hit is 2,300 but this revision's cache stores 1,296; the cache
     * value is retail for the revision and both are recorded (combatdata-rows-950.tsv).
     */
    private static final int[][] RANGED_MAGIC_SLAYER = {
        {26563, 25000, 1296, 6, Native950CombatStyles.MAGIC},    // Lampenflora
        {26566, 58000, 1296, 4, Native950CombatStyles.MAGIC},    // Luminous snaggler (wiki 2300)
        {26567, 60000, 1368, 4, Native950CombatStyles.RANGED},   // Liverworts
    };

    /** Rows expected per area; a change here is a change to the shipped population. */
    private static final String[][] AREA_COUNTS = {{"um", "57"}, {"anachronia", "301"} /* NPCSPAWNS3 anachronia: was 285 */,
            {"menaphos", "247"}, {"digsites", "80"}};

    /**
     * Measured with every table region loaded (20 September 2026): rows whose footprint is
     * clipped, attacker rows the live loop armed, and attacker rows it refused for a clipped
     * footprint. The 27 Lampenflora/Luminous snaggler/Liverworts rows arm since TOP50 combatdata.
     */
    private static final int CLIPPED_ROWS = 51, ARMED_ROWS = 84, CLIPPED_ATTACKERS = 3;

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950ModernAreaAcceptance <950-flat-cache-directory> [data-root]");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        if (args.length > 1) com.rs.utils.DataPaths.install(Paths.get(args[1]));
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(1800, TimeUnit.SECONDS);
        System.out.println("PASS modern-area NPC placement: " + checks + " actual-cache checks.");
        System.out.println("LIMIT: placement, identity, collision, combat resolution and viewport admission only."
                + " No claim is made about dialogue, trade, shops, the Archaeology collection log, the City of Um"
                + " troll-cave transitions, boat travel on Lake Mnemosyne, or the retail quest and reputation"
                + " gates - see temp/skills4/npcpass/PHASE2-RESULT.md.");
    }

    static void run() {
        table();
        shells();
        combat();
        population();
        regionHook();
        viewport();
        cap();
    }

    // ------------------------------------------------------------------ the table itself

    static void table() {
        Native950ModernAreas.verifyCacheBindings();
        List<Native950ModernAreas.Spawn> rows = Native950ModernAreas.spawns();
        check(rows.size() == 685 /* NPCSPAWNS3 anachronia: was 669 */, "Modern-area row count changed: " + rows.size());

        int total = 0;
        for (String[] area : AREA_COUNTS) {
            int expected = Integer.parseInt(area[1]);
            check(Native950ModernAreas.count(area[0]) == expected,
                    "Row count for " + area[0] + " changed: " + Native950ModernAreas.count(area[0]));
            total += expected;
        }
        check(total == rows.size(), "The four areas do not account for every row");

        // Dedupe: the whole reason this pass exists. No (id, tile) may repeat, and neither may a
        // bare tile carry two rows of the SAME id. The loader refuses the first; assert it here too
        // so a regenerated table cannot quietly reintroduce it.
        Set<String> identities = new HashSet<String>();
        Set<Integer> ids = new TreeSet<Integer>();
        for (Native950ModernAreas.Spawn row : rows) {
            check(identities.add(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane),
                    "Duplicate (npcId,x,y,plane): " + row.npcId + " at " + row.x + "," + row.y + "," + row.plane);
            ids.add(Integer.valueOf(row.npcId));
            check(row.plane >= 0 && row.plane <= 3, "Bad plane on " + row.npcId);
            check(row.wander >= 0 && row.wander <= 8, "Bad wander radius on " + row.npcId);
            check(row.x > 0 && row.y > 0 && row.x < 16384 && row.y < 16384, "Bad tile on " + row.npcId);
        }
        check(ids.size() == 365 /* NPCSPAWNS3 anachronia: was 362 */, "Distinct id count changed: " + ids.size());

        // The two cross-area duplicates PHASE2-NOTES named must be present exactly once each, and
        // must be the anachronia rows (the digsites file repeats them at the same tile).
        check(countRows(rows, 26406, 5464, 2335, 0) == 1, "Giles 26406 is not placed exactly once");
        check(countRows(rows, 27287, 5456, 2349, 0) == 1, "Sharrigan 27287 is not placed exactly once");
        check(areaOf(rows, 26406) .equals("anachronia") && areaOf(rows, 27287).equals("anachronia"),
                "The deduped Giles/Sharrigan rows should survive as the anachronia ones");

        // The five mutually exclusive City of Um fallen heroes share one tile in retail and one
        // appears per world. Exactly one is placed, and it stands on the published tile.
        int[] heroes = {30318, 30319, 30320, 30321, 30322};
        int placedHeroes = 0;
        for (int hero : heroes) if (!areaOf(rows, hero).isEmpty()) placedHeroes++;
        check(placedHeroes == 1, "Exactly one While Guthix Sleeps hero must be placed, found " + placedHeroes);
        check(countRows(rows, 30318, 1161, 1845, 1) == 1, "Turael 30318 must hold the shared hero tile");

        // Every row must name a live, concrete, pinned 950 definition whose name still matches.
        for (Native950ModernAreas.Spawn row : rows) {
            check(Native950ModernAreas.npc(row.npcId), "Unpinned identity " + row.npcId);
            NPCDefinitions def = NPCDefinitions.getNPCDefinitions(row.npcId);
            check(def != null && def.name != null && row.name.equals(def.name),
                    "Name drifted for " + row.npcId);
            check(def.transformTo == null, "Table names a transform base: " + row.npcId);
            check(def.size >= 1 && def.size <= 255, "Bad cache size for " + row.npcId);
        }

        combatRows();

        // No row may repeat one Necromancy already owns - both tables feed the same channel.
        Set<String> necromancy = new HashSet<String>();
        for (Native950Necromancy.Spawn row : Native950Necromancy.spawns())
            necromancy.add(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane);
        for (Native950ModernAreas.Spawn row : rows)
            check(!necromancy.contains(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane),
                    "Row duplicates a Necromancy authored row: " + row.npcId);

        // Necromancy's own City of Um rows, as reconciled by this pass: the two zombie bankers now
        // stand in the Zom-Bank flanking the Zanker this table places, and Sostratus at Buried
        // Bargains. The harvest found all three in the wrong building (um-report.md section 2).
        check(necromancyRow(30303, 1105, 1737, 1) && necromancyRow(30304, 1108, 1737, 1),
                "The zombie bankers must stand in the Zom-Bank");
        check(countRows(rows, 30299, 1107, 1737, 1) == 1, "Zanker must stand between them");
        check(necromancyRow(30314, 1065, 1726, 1), "Sostratus must stand at Buried Bargains");
        check(Native950Necromancy.spawns().size() == 19, "Necromancy's own row count must not change");

        System.out.println("PASS table: " + rows.size() + " rows / " + ids.size() + " ids over four areas,"
                + " deduped, pinned and name-checked; the two cross-area duplicates, four of the five fallen"
                + " heroes and four second pins of a once-per-world character are gone.");
    }

    // ------------------------------------------------------------------ varbit shells

    /**
     * The twenty Anachronia varbit shells render as nothing at varbit 0, and this port cannot place
     * them at all: {@code NPC.createNative950Diagnostic} refuses a transform base outright, and
     * there is no other route onto the authored channel. The table therefore names the transform
     * child, which is a concrete definition that renders at any varbit value. Both halves are
     * asserted here so a future attempt to "just set the varbit" meets the evidence first.
     */
    static void shells() {
        Set<Integer> placed = new HashSet<Integer>();
        for (Native950ModernAreas.Spawn row : Native950ModernAreas.spawns()) placed.add(Integer.valueOf(row.npcId));
        for (int[] pair : SHELLS) {
            int shell = pair[0], child = pair[1];
            NPCDefinitions shellDef = NPCDefinitions.getNPCDefinitions(shell);
            check(shellDef != null && shellDef.transformTo != null, "Shell " + shell + " is not a transform base");
            check(shellDef.varbitId > 0, "Shell " + shell + " is not varbit-driven");
            // At varbit 0 the NPC the wiki pins is not there: nineteen of the twenty shells render
            // as -1 (nothing at all) and 26400 renders as 26401 "Leafy bush" until Mr Mordaut
            // arrives with the base camp. Either way the pinned character is absent, which is the
            // whole reason phase 2 places the child instead.
            check(shellDef.transformTo[0] != child,
                    "Shell " + shell + " already shows " + child + " at varbit 0");
            boolean names = false;
            for (int slot : shellDef.transformTo) if (slot == child) names = true;
            check(names, "Shell " + shell + " does not transform into " + child);
            boolean refused = false;
            try { NPC.createNative950Diagnostic(shell, new WorldTile(3222, 3218, 0)); }
            catch (RuntimeException expected) { refused = true; }
            check(refused, "A varbit shell must be refused by the authored channel: " + shell);
            check(!placed.contains(Integer.valueOf(shell)), "The table still names shell " + shell);
            check(placed.contains(Integer.valueOf(child)), "The table does not name child " + child);
            NPCDefinitions childDef = NPCDefinitions.getNPCDefinitions(child);
            check(childDef != null && childDef.transformTo == null && childDef.name != null
                    && childDef.models != null && childDef.models.length > 0,
                    "Transform child " + child + " is not a renderable concrete definition");
            NPC.createNative950Diagnostic(child, new WorldTile(3222, 3218, 0)); // must not throw
        }
        System.out.println("PASS varbit shells: all " + SHELLS.length + " bases refused by the authored channel,"
                + " all " + SHELLS.length + " transform children placed and renderable."); // NPCSPAWNS3 anachronia: 19 since the buyer shell left
    }

    // ------------------------------------------------------------------ combat

    static void combat() {
        for (int[] row : MELEE_DINOSAURS) {
            int id = row[0], lifePoints = row[1], maxHit = row[2], speed = row[3];
            Native950NpcCombatProfile profile = Native950ModernAreas.combatProfile(id);
            check(profile != null, "No melee profile for " + id + ": " + Native950ModernAreas.combatRefusal(id));
            check(profile.hp == lifePoints / 10,
                    "Wrong engine health for " + id + ": " + profile.hp + " want " + lifePoints / 10);
            // #11: the row is authored in life points; the profile carries engine HP (max hit / 10,
            // floored) and declares the exact roll, so the client shows the wiki figure, not x10.
            check(profile.maxHit == maxHit / 10 && profile.exactMaxHit,
                    "Wrong engine max hit for " + id + ": " + profile.maxHit + " want " + maxHit / 10);
            check(profile.attackSpeed == speed, "Wrong attack speed for " + id + ": " + profile.attackSpeed);
            check(profile.cacheAttackSpeed, "Attack speed for " + id + " must come from cache param 14");
            // The cache's own copy of the same two numbers, so a wiki transcription error cannot pass.
            NPCDefinitions def = NPCDefinitions.getNPCDefinitions(id);
            Object cacheMaxHit = def.clientScriptData == null ? null : def.clientScriptData.get(Integer.valueOf(641));
            Object cacheSpeed = def.clientScriptData == null ? null : def.clientScriptData.get(Integer.valueOf(14));
            check(Integer.valueOf(maxHit * 10).equals(cacheMaxHit),
                    "Cache param 641 disagrees with the wiki max hit for " + id + ": " + cacheMaxHit);
            check(Integer.valueOf(speed).equals(cacheSpeed),
                    "Cache param 14 disagrees with the wiki attack speed for " + id + ": " + cacheSpeed);
            Object cacheArmour = def.clientScriptData == null ? null : def.clientScriptData.get(Integer.valueOf(2865));
            check(Integer.valueOf(profile.cacheArmour).equals(cacheArmour),
                    "Armour rating for " + id + " is not cache param 2865: " + profile.cacheArmour + " vs " + cacheArmour);
            // Nothing about the identity gate is waived: the profile IS the shared catalogue's
            // answer, and these five became fightable purely by gaining a combatDefs.json row.
            check(Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, id),
                    "The identity gate must still be the one answering for " + id);
        }
        for (int[] row : RANGED_MAGIC_SLAYER) {
            int id = row[0], lifePoints = row[1], maxHit = row[2], speed = row[3], style = row[4];
            // Item 10 lifted the non-melee gate, so the three wiki-accurate rows (Lampenflora
            // 25,000 lp / magic, Luminous snaggler 58,000 / magic, Liverworts 60,000 / ranged) are
            // now armed as ranged/magic attackers on the shared catalogue's ordinary admission.
            Native950NpcCombatProfile profile = Native950ModernAreas.combatProfile(id);
            check(profile != null, "Ranged/magic Slayer creature " + id + " refused: " + Native950ModernAreas.combatRefusal(id));
            check(profile.attackStyle == style && profile.attackRange == 7, "Wrong style for " + id + ": " + profile.attackStyle);
            check(profile.hp == lifePoints / 10, "Wrong engine health for " + id + ": " + profile.hp);
            check(profile.maxHit == maxHit / 10 && profile.exactMaxHit, "Wrong engine max hit for " + id + ": " + profile.maxHit);
            check(profile.attackSpeed == speed && profile.cacheAttackSpeed, "Wrong attack speed for " + id + ": " + profile.attackSpeed);
            NPCDefinitions def = NPCDefinitions.getNPCDefinitions(id);
            Object cacheMaxHit = def.clientScriptData == null ? null
                    : def.clientScriptData.get(Integer.valueOf(style == Native950CombatStyles.RANGED ? 643 : 965));
            check(Integer.valueOf(maxHit * 10).equals(cacheMaxHit),
                    "Cache style max-hit param disagrees for " + id + ": " + cacheMaxHit);
        }
        // The two Menaphos attackers are ordinary 910 ids and must still resolve the ordinary way.
        for (int id : new int[] {1994, 3675}) {
            check(Native950NpcCombatCatalog.inspectRunningCache(id).profile != null,
                    "Menaphos wildlife " + id + " lost its shared-catalogue melee profile");
            check(Native950ModernAreas.combatProfile(id) != null, "Authored resolution lost " + id);
        }
        // Everything else in the table is a non-combatant and must not acquire a profile.
        int armed = 0;
        Set<Integer> seen = new HashSet<Integer>();
        for (Native950ModernAreas.Spawn row : Native950ModernAreas.spawns()) {
            if (!seen.add(Integer.valueOf(row.npcId))) continue;
            if (Native950ModernAreas.combatProfile(row.npcId) != null) armed++;
        }
        check(armed == MELEE_DINOSAURS.length + RANGED_MAGIC_SLAYER.length + 2,
                "Exactly the five melee dinosaurs, the three ranged/magic creatures, Jackal and Vulture may be armed, found " + armed);
        System.out.println("PASS combat: five wiki-sourced melee dinosaur profiles (life points, max hit and"
                + " speed agreeing with cache params 641/14, max hit normalised to engine units), three ranged/magic"
                + " Slayer creatures armed on cache params 643/965, Jackal and Vulture unchanged, and no other authored row armed.");
    }

    // ------------------------------------------------------------------ placement

    static void population() {
        check(World.getNPCs().isEmpty(), "The acceptance needs an empty roster");
        List<Native950ModernAreas.Spawn> rows = Native950ModernAreas.spawns();
        long started = System.currentTimeMillis();
        int placed = Native950ModernAreas.spawnPopulation();
        check(placed == rows.size(), "Only " + placed + " of " + rows.size() + " rows reached the world");
        check(Native950World.getInstance().authoredNpcCount() == rows.size(),
                "The world's authored count is " + Native950World.getInstance().authoredNpcCount());

        // Every row must be represented once, at exactly the tile the table names, by an entity the
        // world agrees is authored and the region agrees is registered.
        Map<String, NPC> byIdentity = new HashMap<String, NPC>();
        for (NPC npc : Native950ModernAreas.placed()) {
            WorldTile home = npc.getRespawnTile();
            String key = npc.getId() + ":" + home.getX() + ":" + home.getY() + ":" + home.getPlane();
            check(byIdentity.put(key, npc) == null, "Two entities share one authored identity: " + key);
        }
        // Every table region is loaded before the clip count so the count does not depend on which
        // rows activated movement (an armed creature loads its surrounding regions on activation;
        // the three ranged/magic species arming under TOP50 combatdata moved the old figure of 85).
        for (Integer region : Native950ModernAreas.regions()) World.getRegion(region.intValue(), true);
        int blockedTiles = 0, wandering = 0;
        for (Native950ModernAreas.Spawn row : rows) {
            String key = row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane;
            NPC npc = byIdentity.get(key);
            check(npc != null, "No entity for row " + key);
            check(npc.getX() == row.x && npc.getY() == row.y && npc.getPlane() == row.plane,
                    "Entity is not on its row's tile: " + key);
            check(npc.isNative950DiagnosticDefinition(), "Entity is not the installed 950 definition: " + key);
            check(Native950World.getInstance().isAuthoredNpc(npc), "Entity is not on the authored channel: " + key);
            check(Native950ModernAreas.isAuthoredRow(npc.getId(), row.x, row.y, row.plane),
                    "isAuthoredRow does not recognise its own row: " + key);
            List<Integer> indices = World.getRegion(npc.getRegionId()).getNPCsIndexes();
            check(indices != null && indices.contains(Integer.valueOf(npc.getIndex())),
                    "Entity lost its live region registration: " + key);
            check(npc.getSize() == NPCDefinitions.getNPCDefinitions(row.npcId).size,
                    "Entity size disagrees with the cache: " + key);
            if (row.wander > 0) { wandering++; check(npc.getNative950Wander() == row.wander, "Wander lost: " + key); }
            if (!Native950MeleeReach.clearFootprint(new WorldTile(row.x, row.y, row.plane), npc.getSize()))
                blockedTiles++;
        }
        // NPCSPAWNS menaphos-sophanem: 144 -> 186, the 42 Menaphos citizens/workers now wander 2.
        check(wandering == 199 /* NPCSPAWNS3 anachronia: was 186, +13 Ruby harvest (wander 2) */, "Wandering row count changed: " + wandering);
        // No tile was shifted, so the collision failures must still be exactly reproduced here with
        // every region loaded - if this number moves, either a tile moved or the clip map did.
        check(blockedTiles == CLIPPED_ROWS, "Clipped-tile count changed: " + blockedTiles);

        // The roster must hold nothing but this population.
        int authored = 0;
        for (NPC npc : World.getNPCs()) if (npc != null && Native950World.getInstance().isAuthoredNpc(npc)) authored++;
        check(authored == rows.size(), "Roster holds " + authored + " authored NPCs");

        // Which of the attackers the live combat loop actually took. Native950MeleeCombat.register
        // silently refuses a creature whose own footprint is clipped, because its eventual respawn
        // would land inside scenery - so a dinosaur on one of the wiki's clipped tiles is placed and
        // visible but will not fight. Measured, not assumed, and named in the player-facing notes.
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        int armedRows = 0, refusedForTile = 0;
        StringBuilder inert = new StringBuilder();
        for (Native950ModernAreas.Spawn row : rows) {
            if (Native950ModernAreas.combatProfile(row.npcId) == null) continue;
            NPC npc = byIdentity.get(row.npcId + ":" + row.x + ":" + row.y + ":" + row.plane);
            if (combat.supports(npc)) { armedRows++; continue; }
            refusedForTile++;
            check(!Native950MeleeReach.clearFootprint(new WorldTile(row.x, row.y, row.plane), npc.getSize()),
                    "A creature on a clear tile was refused by the combat loop: " + row.npcId);
            if (inert.length() > 0) inert.append("; ");
            inert.append(row.name).append(" @").append(row.x).append(',').append(row.y);
        }
        check(armedRows == ARMED_ROWS && refusedForTile == CLIPPED_ATTACKERS,
                "Live combat registration changed: " + armedRows + " armed, " + refusedForTile + " refused (clipped rows " + blockedTiles + ")");
        System.out.println("NOTE: " + refusedForTile + " placed attackers stand on a clipped wiki tile and are"
                + " therefore inert - the combat loop refuses a creature whose respawn footprint is blocked: " + inert);
        System.out.println("PASS placement: " + placed + " authored NPCs spawned in "
                + (System.currentTimeMillis() - started) + " ms across "
                + Native950ModernAreas.regions().size() + " regions; every one on its published tile,"
                + " region-registered and on the authored channel (" + blockedTiles
                + " stand on a clipped tile, unshifted, exactly as the harvest recorded).");
    }

    // ------------------------------------------------------------------ the live hook

    /**
     * {@code drainSpawnRegions} calls {@link Native950ModernAreas#populateRegion(int)} once per
     * region whose map has finished loading. Drive that path directly: the population is cleared,
     * one region is repopulated, and the call is repeated to prove it is idempotent - a second
     * announcement of the same region must not double a city.
     */
    static void regionHook() {
        Native950ModernAreas.clearPopulation();
        check(Native950World.getInstance().authoredNpcCount() == 0, "Teardown left authored NPCs behind");
        check(Native950ModernAreas.placed().isEmpty(), "Teardown left tracked NPCs behind");

        int busiest = -1, busiestRows = 0;
        for (Integer region : Native950ModernAreas.regions()) {
            int rows = Native950ModernAreas.rows(region.intValue()).size();
            if (rows > busiestRows) { busiestRows = rows; busiest = region.intValue(); }
        }
        check(busiest >= 0 && busiestRows > 1, "The table should have a region with several rows");
        check(Native950ModernAreas.populateRegion(busiest) == busiestRows,
                "The region hook did not place every row of region " + busiest);
        check(Native950ModernAreas.populateRegion(busiest) == 0,
                "A second announcement of region " + busiest + " duplicated its NPCs");
        check(Native950World.getInstance().authoredNpcCount() == busiestRows,
                "Region hook placed the wrong number of NPCs");
        // A region the table does not cover places nothing at all.
        int empty = 0;
        while (Native950ModernAreas.rows(empty).size() > 0) empty++;
        check(Native950ModernAreas.populateRegion(empty) == 0, "The hook placed a row in region " + empty);
        check(Native950ModernAreas.populateRegion(-1) == 0 && Native950ModernAreas.populateRegion(70000) == 0,
                "The hook accepted an out-of-range region");
        System.out.println("PASS region hook: region " + busiest + " placed its " + busiestRows
                + " rows once, a repeat announcement placed none, and uncovered regions place nothing.");
    }

    // ------------------------------------------------------------------ a player can see them

    /**
     * The population is only real if a connected viewer is told about it. A temporary player is
     * created on an embedded channel beside the busiest cluster and one NPC_INFO frame is built;
     * the authored NPCs must reach the viewport, which is the gate that drops any id this port
     * cannot vouch for.
     */
    static void viewport() {
        Native950ModernAreas.clearPopulation();
        // The Merchant district around the Grand Exchange is the densest authored cluster.
        WorldTile stand = new WorldTile(3221, 2780, 0);
        int region = ((stand.getX() >> 6) << 8) + (stand.getY() >> 6);
        World.getRegion(region, true);
        int placed = Native950ModernAreas.populateRegion(region);
        check(placed > 0, "The Menaphos Merchant district placed nothing");

        EmbeddedChannel channel = new EmbeddedChannel();
        Player player = Player.createNative950("npcplace-probe", stand, channel);
        player.setActive(true);
        try {
            World.addNative950Player(player, 1);
            World.updateEntityRegion(player);
            player.loadMapRegions();
            player.resetMasks();
            List<NPC> nearby = Native950NpcViewport.nearbyNpcs(player);
            int authored = 0;
            for (NPC npc : nearby) if (Native950World.getInstance().isAuthoredNpc(npc)) authored++;
            check(authored > 0, "No authored NPC is a candidate for the viewer's own regions");
            Native950NpcViewport viewport = new Native950NpcViewport();
            viewport.frame(player, 7, false, nearby);
            int[] indices = viewport.snapshot().indices;
            check(indices.length > 0, "The viewport published no NPC at all");
            Set<Integer> published = new LinkedHashSet<Integer>();
            for (int index : indices) published.add(Integer.valueOf(index));
            int publishedAuthored = 0;
            for (NPC npc : nearby)
                if (Native950World.getInstance().isAuthoredNpc(npc)
                        && published.contains(Integer.valueOf(npc.getIndex()))) publishedAuthored++;
            check(publishedAuthored > 0, "The viewport dropped every authored NPC");
            check(publishedAuthored <= 255, "A viewer cannot hold more than the protocol's 255 local NPCs");
            check(viewport.unclassifiedDrops() == 0,
                    "The viewport refused " + viewport.unclassifiedDrops() + " authored NPCs as unclassified");
            System.out.println("PASS viewport: a temporary player at " + stand.getX() + "," + stand.getY()
                    + " was told about " + publishedAuthored + " of the " + authored
                    + " authored NPCs its regions carry, with none refused as unclassified.");
        } finally {
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    // ------------------------------------------------------------------ the cap

    /**
     * The raised ceiling has to be a real ceiling. Fill the authored channel to
     * {@code MAX_AUTHORED_NPCS} and prove the next call is refused, then prove the whole shipped
     * population plus Necromancy's rows and Agility's light creature fit inside it with room left.
     */
    static void cap() {
        Native950ModernAreas.clearPopulation();
        Native950World world = Native950World.getInstance();
        check(world.authoredNpcCount() == 0, "The cap test needs an empty authored channel");
        int shipped = Native950ModernAreas.spawns().size() + Native950Necromancy.spawns().size() + 1;
        check(Native950World.MAX_AUTHORED_NPCS >= shipped,
                "The ceiling no longer holds the shipped population: " + shipped);
        // r2/npcwiki: a quarter of the EntityList while the whole authored corpus was 689 rows; a
        // half now that it is 13,608 and nothing frees an authored NPC. The other half is still
        // the legacy spawns.json channel's, whose world-wide corpus is 7,796 spawnable rows.
        check(Native950World.MAX_AUTHORED_NPCS <= com.rs.Settings.SV_NPCS_LIMIT / 2,
                "The ceiling has stopped being a ceiling against the EntityList capacity");

        List<NPC> filler = new ArrayList<NPC>();
        boolean refused = false;
        try {
            // Chicken 41 is a 910 id the validity table calls safe, so nothing about this loop
            // depends on the modern-area table; it measures the channel's own bound.
            for (int i = 0; i <= Native950World.MAX_AUTHORED_NPCS; i++) {
                NPC npc = NPC.createNative950Diagnostic(41, new WorldTile(3222, 3218, 0));
                try { world.addAuthoredNpc(npc, null, 0); }
                catch (IllegalStateException full) {
                    refused = true;
                    check(world.authoredNpcCount() == Native950World.MAX_AUTHORED_NPCS,
                            "The channel refused at " + world.authoredNpcCount() + " rather than the ceiling");
                    check(full.getMessage() != null && full.getMessage().contains("authored population"),
                            "Unexpected refusal message: " + full.getMessage());
                    break;
                }
                filler.add(npc);
            }
            check(refused, "The authored channel accepted more than MAX_AUTHORED_NPCS");
        } finally {
            for (NPC npc : filler) { world.removeAuthoredNpc(npc); World.removeNative950Npc(npc); }
        }
        check(world.authoredNpcCount() == 0, "The cap test leaked authored NPCs");
        check(World.getNPCs().isEmpty(), "The cap test leaked roster entries");
        System.out.println("PASS cap: the authored channel refuses the " + (Native950World.MAX_AUTHORED_NPCS + 1)
                + "th NPC; the shipped population is " + shipped + " of " + Native950World.MAX_AUTHORED_NPCS
                + " (" + (Native950World.MAX_AUTHORED_NPCS - shipped) + " to spare).");
    }

    // ------------------------------------------------------------------ helpers

    static int countRows(List<Native950ModernAreas.Spawn> rows, int npcId, int x, int y, int plane) {
        int found = 0;
        for (Native950ModernAreas.Spawn row : rows)
            if (row.npcId == npcId && row.x == x && row.y == y && row.plane == plane) found++;
        return found;
    }

    static String areaOf(List<Native950ModernAreas.Spawn> rows, int npcId) {
        for (Native950ModernAreas.Spawn row : rows) if (row.npcId == npcId) return row.area;
        return "";
    }

    static boolean necromancyRow(int npcId, int x, int y, int plane) {
        for (Native950Necromancy.Spawn row : Native950Necromancy.spawns())
            if (row.npcId == npcId && row.x == x && row.y == y && row.plane == plane) return true;
        return false;
    }

    /**
     * The three placed modern-area creatures that are actually attackable must carry the wiki's
     * published combat numbers.
     *
     * <p>Of the 362 distinct ids this table places, only these three report an Attack option in the
     * 950 cache. The nine Anachronia "dinosaur species" (26430-26438) are Big Game Hunter trap
     * targets - {@code Infobox NPC}, {@code actions = Examine}, 90,000 life points - not combat
     * NPCs, so giving them combat rows would invent content the wiki does not support.
     *
     * <p>Life points are stored as one tenth of the published value, the convention
     * {@code Native950MeleeTrainingNpcs.engineHitpoints} states and the sibling Venomous dinosaur
     * row already follows. Values are the RS3 wiki Infobox Monster fields read on 15 September 2026.
     */
    private static void combatRows() {
        int[][] expected = {
            // npcId, engine hitpoints (life points / 10), max hit, attack delay
            {26563, 2500, 1296, 6},   // Lampenflora,       25,000 lp, magic 1296, speed 6
            {26566, 5800, 2300, 4},   // Luminous snaggler, 58,000 lp, magic 2300, speed 4
            {26567, 6000, 1368, 4},   // Liverworts,        60,000 lp, ranged 1368, speed 4
        };
        String[] style = {"MAGE", "MAGE", "RANGE"};
        for (int i = 0; i < expected.length; i++) {
            int id = expected[i][0];
            NPCCombatDefinition combat = NPCCombatDefinitionsDataParser.getNPCCombatDefinitions(id);
            check(combat != null, "No combat definition for placed attackable NPC " + id);
            check(combat.getHitpoints() == expected[i][1],
                    id + " hitpoints " + combat.getHitpoints() + ", wiki says " + expected[i][1]);
            check(combat.getMaxHit() == expected[i][2],
                    id + " maxHit " + combat.getMaxHit() + ", wiki says " + expected[i][2]);
            check(style[i].equalsIgnoreCase(combat.attackStyle),
                    id + " attack style is " + combat.attackStyle + ", wiki says " + style[i]);
        }

        // These three now fight (item 10 lifted the non-melee gate); their rows stay non-melee and
        // are declared life-point rows, so the catalogue must resolve each with an exact engine max hit.
        for (int[] row : expected) {
            NPCCombatDefinition combat = NPCCombatDefinitionsDataParser.getNPCCombatDefinitions(row[0]);
            check(!"MELEE".equalsIgnoreCase(combat.attackStyle),
                    "Row " + row[0] + " became MELEE; the wiki says it is not");
            Native950CombatDataRows.Row declared = Native950CombatDataRows.row(row[0]);
            check(declared != null && declared.authoredLifePoints == row[2],
                    "Row " + row[0] + " must be declared as a life-point row with its authored max hit");
        }
    }

}
