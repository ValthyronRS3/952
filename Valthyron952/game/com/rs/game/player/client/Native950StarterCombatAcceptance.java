package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCSpawnsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Round 6 stream {@code npccombat}: the early-game creatures a new player meets can be fought, a
 * Lumbridge Man no longer lands 100 life points, Jacquelyn gives a task, the development Turael is gone
 * from Lumbridge and a Slayer task for a ranged- or magic-typed family is credited.
 *
 * <p>Every player-facing check is driven through the production input path: a real
 * {@link Native950Session} decodes ISAAC-encrypted client packets (NPC option clicks, opcode 60/92/27
 * by menu slot) into {@link Native950Interactions}, which routes Attack to the player's combat owner
 * and "Get task" to the native Slayer master; world ticks run in the production order and the
 * PLAYER_INFO / NPC_INFO / MESSAGE_GAME frames are taken off the encrypted channel and decoded. The
 * roll is pinned to its maximum (always accurate, top of every damage window) so a creature's hardest
 * hit is what lands.</p>
 *
 * <p>It deliberately uses only APIs that also exist at the baseline 029136b (the one new accessor,
 * {@code maxHitLifePoints()}, and the startup report are reached by reflection), so the same source
 * compiles against the baseline classes and FAILS there - see
 * {@code reports/r6-npccombat-2026-09-22.md} for both runs.</p>
 *
 * <p>No listeners, no authentication, no account files (the session save store is a temporary
 * directory). Run with {@code -Dvalthyron.native.verifyCache=true}.</p>
 */
public final class Native950StarterCombatAcceptance {
    private static int checks, inputs, frames, ticks;
    private static final List<String> passes = new ArrayList<String>();
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    /** Menu slot to the 950 NPC option opcode (Native950RestlessGhostAcceptance.npcClick). */
    private static int npcOpcode(int slot) { return slot == 1 ? 60 : slot == 2 ? 92 : 27; }

    private static final int GOBLIN_EAST_FIELD = 11234, MAN = 7873, GIANT_RAT = 20500, SWAMP_FROG = 27733,
            GIANT_SPIDER = 20499, LESSER_DEMON = 16207, JACQUELYN = 27734, TURAEL = 8461;
    private static final int SPIDERS = 4, LESSER_DEMONS = 28, VANNAKA = 1597;

    public static void main(String[] args) throws Exception {
        check(args.length >= 1, "Usage: Native950StarterCombatAcceptance <950-flat-cache-directory>");
        check(NativeCacheVerification.isEnforced(), "Cache pin enforcement must be ON");
        // The live overlay flags (Start-950Server.ps1), so the identity index, the placement tables
        // and the startup report see the world a live server builds. Data spawns stay off: this
        // program places what it fights and drives spawnRegion itself.
        for (String k : new String[]{"alkharid", "ardougne", "cities", "edgeville", "falador", "havenhythe",
                "lumbridgeOverlay", "rellekka", "taverley", "varrock", "yanille"})
            System.setProperty("valthyron952." + k, "true");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        System.setProperty(Native950SpawnScope.PROPERTY, "");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        final Path directory = Files.createTempDirectory("native950-starter-combat-");
        // Optional second argument: a comma list of phases (goblin, man, creatures, jacquelyn, slayer,
        // maxhit, turael, report) - used to run each regression on its own against the baseline.
        final List<String> phases = args.length > 1 ? Arrays.asList(args[1].split(","))
                : Arrays.asList("goblin", "man", "creatures", "jacquelyn", "slayer", "maxhit", "turael", "report");
        Native950World world = Native950World.getInstance();
        world.execute(() -> { run(directory, phases); return null; }).get(600, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        for (String line : passes) System.out.println(line);
        System.out.println("PASS npccombat: " + checks + " checks, " + inputs + " encrypted client inputs, " + frames
                + " decoded encrypted frames, " + ticks + " world ticks.");
        System.out.println("LIMIT: frames, state and the router are real; whether the client draws a hitsplat, a"
                + " dialogue or an absent NPC is only proven by a live client (LIVE TEST STEPS in the report).");
    }

    private static void run(Path directory, List<String> phases) throws Exception {
        check(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Acceptance needs a fresh isolated JVM");
        NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
        check(Native950CombatAnimations.verifyCache() && Native950Hits.verifyCache() && Native950Hitbars.verifyCache(),
                "Actual 950 combat display bindings failed");
        World.getRegion(12850, true); World.getRegion(12851, true); World.getRegion(12594, true);
        if (phases.contains("goblin")) eastFieldGoblin(directory);
        if (phases.contains("man")) lumbridgeManMaxHit(directory);
        if (phases.contains("creatures")) formerlyRefusedCreatures(directory);
        if (phases.contains("jacquelyn")) jacquelynGivesATask(directory);
        if (phases.contains("slayer")) rangedAndMagicSlayerCredit(directory);
        if (phases.contains("maxhit")) wikiLifePointMaxima();
        if (phases.contains("turael")) devTuraelIsGone();
        if (phases.contains("report")) startupReport();
    }

    // ------------------------------------------------------------------ 1. goblin 11234

    /**
     * The live capture's refusal: "Combat is not available for that creature yet" on goblins 11234,
     * 11236 and 11240 in the Lumbridge east field. The goblin stands on its own Lumbridge-table tile.
     */
    static void eastFieldGoblin(Path directory) throws Exception {
        WorldTile home = null;
        for (Native950Lumbridge.Spawn row : Native950Lumbridge.rows(12850))
            if (row.npcId == GOBLIN_EAST_FIELD && row.x >= 3240 && Native950MeleeReach.clearFootprint(new WorldTile(row.x, row.y, row.plane), 1)
                    && !Native950MeleeReach.contactTiles(new WorldTile(row.x, row.y, row.plane), 1).isEmpty()) {
                home = new WorldTile(row.x, row.y, row.plane); break;
            }
        check(home != null, "The Lumbridge table must place goblin 11234 on a clear east-field tile");
        try (Fixture f = new Fixture("r6goblin", GOBLIN_EAST_FIELD, home, directory)) {
            f.level(Skills.HITPOINTS, 99);
            f.clickNpc(2);
            String refusal = f.message("not available");
            check(refusal == null, "Attacking goblin 11234 was refused on the wire: \"" + refusal + "\"");
            check(f.combat.engagedTarget(f.player) == f.npc, "Attacking goblin 11234 did not start a fight");
            int npcHit = -1, npcHitWire = -1, swings = 0;
            for (int t = 0; t < 40 && !(f.npc.isDead() && npcHit >= 0); t++) {
                f.tick();
                Hit landed = null;
                for (Hit hit : f.player.getNextHits()) if (hit.getSource() == f.npc && hit.getDamage() > 0) landed = hit;
                for (Hit hit : f.npc.getNextHits()) if (hit.getSource() == f.player) swings++;
                if (landed != null && npcHitWire < 0) {
                    npcHit = landed.getDamage();
                    npcHitWire = f.decodePlayerHitLifePoints(landed);
                } else f.publish();
            }
            check(swings > 0, "The player's swings never reached goblin 11234");
            check(npcHit == 4 && npcHitWire == 40, "Goblin 11234's maximum hit must land as the wiki's 40 LP"
                    + " (Goblin (Lumbridge): max_melee 40), got engine " + npcHit + " / wire " + npcHitWire + " LP");
            passes.add("PASS goblin: an encrypted Attack click (opcode 92) on east-field goblin 11234 at " + home.getX()
                    + "," + home.getY() + " started a fight with no refusal on the wire, the player's swings landed,"
                    + " and the goblin's pinned-maximum hit decoded from PLAYER_INFO as " + npcHitWire + " LP (wiki 40).");
        }
    }

    // ------------------------------------------------------------------ 2. Man 7873

    /** A Lumbridge Man's hardest hit: RS3 wiki max 8 LP; the live capture showed 100. */
    static void lumbridgeManMaxHit(Path directory) throws Exception {
        try (Fixture f = new Fixture("r6man", MAN, null, directory)) {
            f.level(Skills.HITPOINTS, 99);
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null); // unarmed: the Man survives
            f.player.getAppearence().generateAppearenceData();
            f.clickNpc(2);
            check(f.message("not available") == null && f.combat.engagedTarget(f.player) == f.npc, "Attacking Man 7873 did not start a fight");
            int hardest = -1, hardestWire = -1, landings = 0;
            for (int t = 0; t < 30; t++) {
                f.tick();
                Hit landed = null;
                for (Hit hit : f.player.getNextHits()) if (hit.getSource() == f.npc) landed = hit;
                if (landed != null) {
                    landings++;
                    int wire = f.decodePlayerHitLifePoints(landed);
                    if (landed.getDamage() > hardest) { hardest = landed.getDamage(); hardestWire = wire; }
                } else f.publish();
            }
            check(landings >= 3, "Man 7873 must retaliate against an unarmed attacker, landed " + landings);
            check(hardestWire <= 10 && hardest == 1, "A Lumbridge Man's hardest hit must be one engine unit (10 LP; wiki max 8),"
                    + " got engine " + hardest + " = " + hardestWire + " LP on the wire");
            passes.add("PASS Man: " + landings + " pinned-maximum landings from Lumbridge Man 7873 on an unarmed player,"
                    + " hardest " + hardestWire + " LP on the wire (was 100; wiki max_melee 8).");
        }
    }

    // ------------------------------------------------------------------ 3. formerly refused creatures

    static void formerlyRefusedCreatures(Path directory) throws Exception {
        StringBuilder done = new StringBuilder();
        for (int id : new int[]{GIANT_RAT, SWAMP_FROG, GIANT_SPIDER}) {
            try (Fixture f = new Fixture("r6c" + id, id, null, directory)) {
                f.level(Skills.HITPOINTS, 99);
                f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
                f.player.getAppearence().generateAppearenceData();
                f.clickNpc(2);
                String refusal = f.message("not available");
                check(refusal == null && f.combat.engagedTarget(f.player) == f.npc,
                        "Attacking " + id + " did not start a fight: " + refusal);
                Hit landed = null;
                for (int t = 0; t < 20 && landed == null; t++) {
                    f.tick();
                    for (Hit hit : f.player.getNextHits()) if (hit.getSource() == f.npc && hit.getDamage() > 0) landed = hit;
                    f.publish(); // publishing ends the tick and resets the masks, so the hits are read first
                }
                check(landed != null, "Creature " + id + " never retaliated");
                Hit.HitLook expected = id == GIANT_SPIDER ? Hit.HitLook.RANGE_DAMAGE : Hit.HitLook.MELEE_DAMAGE;
                check(landed.getLook() == expected && landed.getDamage() == 4,
                        "Creature " + id + " must land its wiki 40 LP as " + expected + ", got " + landed.getDamage() + " " + landed.getLook());
                done.append(id).append(' ');
            }
        }
        passes.add("PASS creatures: giant rat 20500, swamp frog 27733 and giant spider 20499 (refused as \"unverified legacy NPC"
                + " identity\" at 029136b) accept an encrypted Attack click and retaliate for their wiki 40 LP; the spider's"
                + " hit is ranged-typed (wiki primary style ranged, cache combat class 2) while it bites from one tile.");
    }

    // ------------------------------------------------------------------ 4. Jacquelyn

    static void jacquelynGivesATask(Path directory) throws Exception {
        WorldTile home = null;
        for (Native950Lumbridge.Spawn row : Native950Lumbridge.rows(12850))
            if (row.npcId == JACQUELYN) home = new WorldTile(row.x, row.y, row.plane);
        check(home != null && home.getX() == 3221 && home.getY() == 3221, "The Lumbridge table must place Jacquelyn at 3221,3221");
        try (Fixture f = new Fixture("r6jacq", JACQUELYN, home, directory)) {
            String option = f.npc.getNative950MenuOption(3);
            check("Get task".equalsIgnoreCase(option), "Jacquelyn's third menu slot must be Get task, is " + option);
            check(!f.player.getNative950Slayer().hasTask(), "The fixture player starts without a task");
            f.clickNpc(3);
            for (int t = 0; t < 8 && !f.player.getNative950Slayer().hasTask(); t++) { f.tick(); f.publish(); }
            Native950Slayer.State state = f.player.getNative950Slayer();
            check(state.hasTask() && state.masterNpcId() == JACQUELYN,
                    "An encrypted Get task click on Jacquelyn must assign her task; master=" + state.masterNpcId()
                            + " task=" + state.categoryId() + " messages=" + f.messages);
            check(Native950SlayerAssets.assignment(JACQUELYN, state.categoryId()) != null,
                    "Jacquelyn assigned a family outside Module:Slayer assignments/Jacquelyn: " + state.categoryId());
            passes.add("PASS Jacquelyn: an encrypted Get task click (opcode 27) on Jacquelyn 27734 at 3221,3221 assigned \""
                    + state.description() + "\" from her own wiki table.");
        }
    }

    // ------------------------------------------------------------------ 5. ranged/magic Slayer credit

    static void rangedAndMagicSlayerCredit(Path directory) throws Exception {
        int[][] cases = {{GIANT_SPIDER, SPIDERS, JACQUELYN}, {LESSER_DEMON, LESSER_DEMONS, VANNAKA}};
        StringBuilder done = new StringBuilder();
        for (int[] c : cases) {
            try (Fixture f = new Fixture("r6slay" + c[0], c[0], null, directory)) {
                f.level(Skills.HITPOINTS, 99); f.level(Skills.ATTACK, 99); f.level(Skills.STRENGTH, 99);
                Native950Slayer.State state = f.player.getNative950Slayer();
                state.set(c[1], c[2], 3);
                double before = f.player.getSkills().getXp(Skills.SLAYER);
                f.clickNpc(2);
                // At Attack/Strength 99 the first swing can land on the click tick itself and kill.
                check(f.message("not available") == null && (f.combat.engagedTarget(f.player) == f.npc || f.npc.isDead()),
                        "Attacking " + c[0] + " for its Slayer task did not start a fight");
                for (int t = 0; t < 120 && !f.npc.isDead(); t++) { f.tick(); f.publish(); }
                check(f.npc.isDead(), "Creature " + c[0] + " was not killed");
                check(state.remaining() == 2, "Killing " + c[0] + " must credit the " + Native950SlayerAssets.categoryName(c[1])
                        + " task once, remaining " + state.remaining());
                check(f.player.getSkills().getXp(Skills.SLAYER) > before, "Killing " + c[0] + " paid no Slayer XP");
                done.append(c[0]).append(" (").append(Native950SlayerAssets.categoryName(c[1])).append(") ");
            }
        }
        passes.add("PASS Slayer credit: a ranged-typed giant spider 20499 credited a Spiders task and a magic-typed Lesser demon"
                + " 16207 credited a Lesser demons task, each killed through an encrypted Attack click; both families' ids were"
                + " missing from slayer-monsters-950.tsv at 029136b (the fourth pass kept melee profiles only).");
    }

    // ------------------------------------------------------------------ 6. maxHitLifePoints

    /** The accessor combatmath reads, by reflection so the baseline build compiles and fails here. */
    static void wikiLifePointMaxima() throws Exception {
        Method accessor;
        try { accessor = Native950NpcCombatProfile.class.getMethod("maxHitLifePoints"); }
        catch (NoSuchMethodException missing) { throw new AssertionError("Native950NpcCombatProfile.maxHitLifePoints() is missing"); }
        int[][] expected = {{GOBLIN_EAST_FIELD, 40}, {MAN, 8}, {41, 15}, {47, 4}, {7880, 8}, {GIANT_SPIDER, 40},
                {LESSER_DEMON, 200}, {9234, 72}, {9213, 28}, {61, 4}, {708, 16}};
        StringBuilder shown = new StringBuilder();
        for (int[] row : expected) {
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(row[0]);
            check(profile != null, "No profile for " + row[0] + ": " + Native950NpcCombatCatalog.inspectRunningCache(row[0]).reason);
            int lp = ((Integer) accessor.invoke(profile)).intValue();
            check(lp == row[1], "maxHitLifePoints() for " + row[0] + " must be the wiki " + row[1] + " LP, is " + lp);
            shown.append(row[0]).append('=').append(lp).append(' ');
        }
        passes.add("PASS maxHitLifePoints: " + shown.toString().trim() + " (wiki LP, unquantised; -1 stays for rows with no source).");
    }

    // ------------------------------------------------------------------ 7. development Turael

    static void devTuraelIsGone() {
        NPCSpawnsDataParser.init();
        Native950World world = Native950World.getInstance();
        // The production drain order (Native950World.drainSpawnRegions): the wiki overlays first, then
        // the legacy spawns.json channel, which asks Native950CityPopulations.suppresses per row.
        for (int region : new int[]{12850, 11575}) {
            World.getRegion(region, true);
            Native950CityPopulations.populateRegion(region);
            world.spawnRegion(region);
        }
        boolean lumbridge = false, burthorpe = false;
        for (NPC npc : World.getNPCs()) {
            if (npc == null || npc.hasFinished() || npc.getId() != TURAEL || npc.getRespawnTile() == null) continue;
            if (npc.getRespawnTile().getX() == 3219 && npc.getRespawnTile().getY() == 3258) lumbridge = true;
            if (npc.getRespawnTile().getX() == 2890 && npc.getRespawnTile().getY() == 3548) burthorpe = true;
        }
        check(!lumbridge, "The development Turael still stands at 3219,3258 in Lumbridge");
        check(burthorpe, "The retail Turael must still stand at 2890,3548 in Burthorpe");
        Native950CityPopulations.clearPopulations();
        world.clearNativeNpcs();
        passes.add("PASS Turael: populating region 12850 (overlays, then spawnRegion) leaves no Turael at 3219,3258;"
                + " region 11575 still has Burthorpe's at 2890,3548.");
    }

    // ------------------------------------------------------------------ 8. startup report

    @SuppressWarnings("unchecked")
    static void startupReport() throws Exception {
        Class<?> index;
        try { index = Class.forName("com.rs.game.player.client.Native950PlacedCreatureIndex"); }
        catch (ClassNotFoundException missing) { throw new AssertionError("Native950PlacedCreatureIndex (the startup report) is missing"); }
        List<String> lines = (List<String>) index.getMethod("reportLines", boolean.class).invoke(null, Boolean.TRUE);
        check(!lines.isEmpty() && lines.get(0).contains("Lumbridge "), "Startup report has no town summary");
        String summary = lines.get(0);
        int at = summary.indexOf("Lumbridge ") + "Lumbridge ".length();
        String[] counts = summary.substring(at, summary.indexOf(',', at)).split("/");
        int attackable = Integer.parseInt(counts[0].trim()), refused = Integer.parseInt(counts[1].trim());
        check(attackable > 200 && refused <= 3, "Lumbridge must keep its 200+ attackable placements with at most 3 refused: " + summary);
        for (String line : lines) if (line.contains("refused in Lumbridge")) check(line.contains(": "), "A refusal without a reason: " + line);
        for (String line : lines) System.out.println(line);
        passes.add("PASS startup report: " + summary.replace("[Valthyron952] ", ""));
    }

    // ------------------------------------------------------------------ fixture

    private static WorldTile clearHome(int size) {
        for (int x = 3252; x <= 3262; x++) for (int y = 3230; y <= 3244; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            if (Native950MeleeReach.clearFootprint(tile, size) && !Native950MeleeReach.contactTiles(tile, size).isEmpty()
                    && World.isFloorFree(0, x + size + 2, y, 1)) return tile;
        }
        throw new AssertionError("No clear 950 test footprint for size " + size);
    }

    private static final class Frame { final ServerPacket kind; final byte[] body; Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; } }

    /**
     * A temporary native player on a real session beside one creature placed exactly as the overlay
     * tables place theirs ({@code NPC.createNative950Diagnostic}) and admitted by the production
     * catalogue through {@code combat.register}. Pinned rolls; Slayer credit through the production
     * {@code Native950Slayer.onDeath}.
     */
    private static final class Fixture implements AutoCloseable {
        final int[] seed = {61, 7, 23, 11};
        final Native950Isaac clientCipher = new Native950Isaac(seed), cipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames entityFrames = new Native950EntityFrames();
        final List<Frame> output = new ArrayList<Frame>();
        final List<String> messages = new ArrayList<String>();
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
            /** Set by a creature's hit decision (only the creature's roll calls hits()), consumed by its rounding. */
            boolean creatureHit;
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
            public double unit() { return 1.0; }
            // r6 integration: since combatmath a creature's hit is rolled in LIFE POINTS (damage(max) above
            // returns the wiki maximum, e.g. Man 8 LP) and rounded to the 10-LP engine unit with a round()
            // sample, whose default 1.0 always rounds DOWN - so a pinned-maximum Man landed 0 (then decoded as
            // the blue-0 hitsplat type 458, which the one-hit tail reader below does not model). "Top of every
            // damage window" now includes the rounding: the creature's roll rounds its remainder UP (sample
            // 0.0), so its hardest hit is what lands (Man 8 LP -> one engine unit = 10 LP; 40 LP stays 4). The
            // player's own hits keep the default floor, so the player-side premises of each phase (the
            // unarmed player does not kill the Man) are unchanged. Plain methods: 029136b's Rolls has neither.
            public boolean hits(double chance) { creatureHit = true; return true; }
            public double round() { boolean up = creatureHit; creatureHit = false; return up ? 0.0 : 1.0; }
        }, new Native950MeleeCombat.Rewards() {
            public void hit(Player p, NPC n, int d) { }
            public void death(NPC n, Player p) { Native950Slayer.onDeath(p, n); }
        });
        final NPC npc; final Player player; final Native950Session session; final WorldTile home;
        int preX, preY, prePlane;

        Fixture(String name, int npcId, WorldTile at, Path directory) throws Exception {
            int size = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npcId).size;
            home = at != null ? at : clearHome(size);
            World.getRegion(home.getRegionId(), true);
            npc = NPC.createNative950Diagnostic(npcId, home);
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc);
            WorldTile start = null;
            for (WorldTile tile : Native950MeleeReach.contactTiles(home, size)) if (World.isFloorFree(0, tile.getX(), tile.getY(), 1)) { start = tile; break; }
            check(start != null, "No free contact tile beside " + npcId + " at " + home);
            player = Player.createNative950(name, start, channel);
            player.setActive(true); player.setRunning(true);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950World.installVarpSink(player);
            Native950World.SceneConfig scene = new Native950World.SceneConfig(start.getX(), start.getY(), start.getPlane(), 1, 7, 0, 0, 0);
            Native950SaveStore store = new Native950SaveStore(directory);
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            session = new Native950Session(player, channel, transport, scene, new Native950Content(catalog, bank), store, store.load(name), null);
            // A production session owns ONE Native950NpcView: the frame encoder publishes NPC_INFO through it
            // and Native950Interactions answers "can this client click that index" from the list it last
            // published. The session only builds it when a banker is configured, so attach one here -
            // the same object in both places, exactly as production wires it.
            Native950NpcView view = new Native950NpcView(null, null);
            java.lang.reflect.Field sessionView = Native950Session.class.getDeclaredField("npcView");
            sessionView.setAccessible(true); sessionView.set(session, view);
            java.lang.reflect.Field sessionInput = Native950Session.class.getDeclaredField("interactions");
            sessionInput.setAccessible(true);
            java.lang.reflect.Field inputView = Native950Interactions.class.getDeclaredField("npcView");
            inputView.setAccessible(true); inputView.set(sessionInput.get(session), view);
            session.initialAppearance(null);
            for (Native950Packets.Packet packet : entityFrames.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477),
                    Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap);
            for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(entityFrames); drain();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            player.getCombatDefinitions().setAutoRetaliate(false);
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(1307, 1));
            player.getAppearence().generateAppearenceData();
            combat.attach(player);
            player.setHitpoints(player.getMaxHitpoints());
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
            publish(); publish();
            player.resetMasks(); npc.resetMasks(); output.clear(); messages.clear();
        }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
            if (skill == Skills.HITPOINTS) { Native950MeleeGear.refreshLifeBonus(player); player.setHitpoints(player.getMaxHitpoints()); }
        }
        /** An ISAAC-encrypted NPC option click, decoded and routed by the session on the next tick. */
        void clickNpc(int slot) {
            ByteBuf b = Unpooled.buffer(4);
            b.writeByte((npcOpcode(slot) + clientCipher.getAsInt()) & 255);
            b.writeByte(0); b.writeByte(npc.getIndex() >>> 8); b.writeByte(npc.getIndex() + 128);
            channel.writeInbound(b); channel.runPendingTasks();
            long before = session.snapshot().actionsDrained;
            tick();
            check(session.snapshot().actionsDrained == before + 1, "The session did not decode the encrypted NPC click");
            publish();
            inputs++;
        }
        /** One world tick in the production order: input, combat pre-move, movement, combat post-move. */
        void tick() {
            player.resetMasks(); npc.resetMasks();
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
            session.tickInput();
            combat.beforeMovement();
            session.tickMove();
            npc.processNative950Movement();
            combat.afterMovement();
            ticks++;
        }
        void publish() {
            output.clear();
            List<Player> players = Collections.singletonList(player);
            entityFrames.beginFrames(players);
            session.tickFrame(entityFrames, Collections.singletonList(npc), players);
            session.tickEnd();
            drain();
        }
        /**
         * Publishes this tick and decodes the victim-view hit tail of PLAYER_INFO with the combatdata
         * reader (transcribed from the client layout, not from Native950Hits): the displayed LP.
         */
        int decodePlayerHitLifePoints(Hit landed) {
            int playerMax = player.getMaxHitpoints();
            int playerPercent = (int) ((long) player.getHitpoints() * 255 / playerMax);
            check(player.getNextHitBars().size() == 1, "One queued hit bar on the player");
            int bar = player.getNextHitBars().get(0).getType();
            publish();
            Frame pi = null;
            for (int i = output.size() - 1; i >= 0 && pi == null; i--) if (output.get(i).kind == ServerPacket.PLAYER_INFO) pi = output.get(i);
            check(pi != null, "No PLAYER_INFO frame for the hit");
            byte[] tail = Native950CombatDataAcceptance.playerHitsTail(0, landed.getDamage() * 10, bar, playerPercent);
            int[] decoded = Native950CombatDataAcceptance.decodeVictimTail(pi.body, tail.length);
            return decoded[1];
        }
        /** The first MESSAGE_GAME text containing {@code needle} this fixture has seen, or null. */
        String message(String needle) {
            for (String text : messages) if (text.contains(needle)) return text;
            return null;
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                check(message instanceof ByteBuf, "950 transport did not produce bytes"); ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    check(kind != null, "Unknown 950 opcode or cipher mismatch " + opcode);
                    int length = kind.size(); if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                    check(length >= 0 && length <= bytes.readableBytes(), "Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length]; bytes.readBytes(body); output.add(new Frame(kind, body)); frames++;
                    if (kind == ServerPacket.MESSAGE_GAME) messages.add(gameMessageText(body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException(); check(channel.isActive() && transport.terminalFailure() == null, "950 transport disconnected or failed");
        }
        /** MESSAGE_GAME body (Native950Packets.gameMessage): type smart, int, flags byte, then the string. */
        static String gameMessageText(byte[] body) {
            int at = (body[0] & 0x80) != 0 ? 2 : 1;
            at += 4;
            int flags = body[at++] & 255;
            int end = at; while (end < body.length && body[end] != 0) end++;
            if ((flags & 1) != 0) { at = end + 1; end = at; while (end < body.length && body[end] != 0) end++; }
            return new String(body, at, Math.max(0, end - at), StandardCharsets.ISO_8859_1);
        }
        public void close() {
            combat.detach(player); combat.clear();
            session.close();
            entityFrames.release(player);
            if (World.getPlayers().get(player.getIndex()) == player) World.removeNative950Player(player);
            World.removeNative950Npc(npc); channel.finishAndReleaseAll();
        }
    }
}
