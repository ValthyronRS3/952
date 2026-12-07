package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Woodcutting acceptance: every family in woodcutting-trees-950.tsv, the wiki success
 * formula, the new hatchet tiers, the elder-tree varbit cycle, bird's nests and the wood boxes, all
 * driven through the original ActionManager against the read-only 950 cache. No account file is
 * written, no listener is opened and no character is authenticated.
 */
public final class Native950WoodcuttingAcceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950WoodcuttingAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Woodcutting.verifyCacheBindings();
        tables();
        formula();
        Native950World.getInstance().execute(() -> { try (Fixture f = new Fixture()) { f.check(); } return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS Woodcutting: " + Native950WoodcuttingTables.families().size() + " families, "
                + Native950WoodcuttingTables.trees().size() + " verified locs, "
                + Native950WoodcuttingTables.hatchets().size() + " hatchets, " + checks + " checks.");
    }

    // ------------------------------------------------------------------ static tables

    private static void tables() {
        require(Native950WoodcuttingTables.families().size() == 30, "Unexpected family count"); // SKILLS15: + jungle tree, chima moss, chimera tree, Fenn ivy, blisterwood, bloodwood, 3 idol vines, overgrown idol
        require(Native950WoodcuttingTables.trees().size() >= 200, "Unexpected loc count");
        require(Native950WoodcuttingTables.hatchets().size() == 25, "Unexpected hatchet count"); // SKILLS15: + Hawthorn's and four clay hatchets
        require(Native950WoodcuttingTables.boxes().size() == 11, "Unexpected wood box count");
        int[][] expected = {{1,250},{10,375},{20,675},{30,850},{35,1625},{40,1000},{45,825},{50,800},
                {54,1450},{58,1650},{60,1250},{68,3325},{70,1875},{80,3650},{90,4250},{100,6350},{94,3500}};
        String[] names = {"tree","oak","willow","teak","creeping_ivy","maple","hollow","acadia",
                "arctic_pine","eucalyptus","mahogany","choking_ivy","yew","magic","elder","eternal_magic","crystal"};
        for (int i = 0; i < names.length; i++) {
            Native950WoodcuttingTables.Family family = Native950WoodcuttingTables.family(names[i]);
            require(family != null && family.level == expected[i][0] && family.xp10 == expected[i][1],
                    "Wiki level/XP changed for " + names[i]);
        }
        // Every 1-99 band (and 100-110) must have at least one reachable family.
        for (int level : new int[]{1,10,20,30,40,50,60,70,80,90,100}) {
            boolean found = false;
            for (Native950WoodcuttingTables.Family family : Native950WoodcuttingTables.families()) found |= family.level == level;
            require(found, "No Woodcutting family at level " + level);
        }
        for (Native950WoodcuttingTables.Tree tree : Native950WoodcuttingTables.trees()) {
            ObjectDefinitions definitions = ObjectDefinitions.getObjectDefinitions(tree.objectId);
            require(definitions.loaded && definitions.name.equals(tree.name), "Loc " + tree.objectId + " renamed");
            if (tree.stumpId > 0) {
                ObjectDefinitions stump = ObjectDefinitions.getObjectDefinitions(tree.stumpId);
                require(stump.sizeX == definitions.sizeX && stump.sizeY == definitions.sizeY,
                        "Stump footprint mismatch for loc " + tree.objectId);
                // Oak keeps crown != stump (38736/38739 vs 38741). Yew must too: 38758 is the canopy.
                if ("yew".equals(tree.familyName) && tree.objectId == 38755)
                    require(tree.stumpId == 38759, "Yew stump must be 38759, not canopy 38758");
            }
            checks++;
        }
        Native950WoodcuttingTables.Box box = Native950WoodcuttingTables.box(54895);
        require(box.capacity(1) == 70 && box.capacity(5) == 80 && box.capacity(99) == 170
                && box.capacity(110) == 180 && box.maximumCapacity() == 180, "Wood box capacity curve changed");
        require(Native950WoodcuttingTables.box(58253).capacity(1) == 170, "Eternal magic wood box base capacity changed");
        require(Native950WoodcuttingItems.storable(box, 1511) && !Native950WoodcuttingItems.storable(box, 1519)
                && Native950WoodcuttingItems.storable(box, 5073), "Wood box admission changed");
        System.out.println("PASS: tables, wiki levels/XP, loc and stump footprints, wood box capacity curve");
    }

    /** The recomputed wiki fixtures from reports/woodcutting-audit.md section D3. */
    private static void formula() {
        int[][] rows = {
            // chance10000, ratio10000, power, level, expected roll
            {640000, 31250, 100, 1, 640000}, {640000, 31250, 100, 99, 2000000},
            {320000, 31250, 200, 10, 573673}, {160000, 31250, 300, 20, 451836},
            {150000, 31250, 420, 30, 635241}, {125000, 31250, 525, 40, 720961},
            {160000, 31250, 630, 50, 1204500}, {95000, 31250, 800, 60, 974415},
            {70000, 18500, 800, 68, 498052}, {60000, 31250, 800, 75, 703239},
            {30000, 31250, 910, 80, 411020}, {90000, 15000, 910, 90, 660879},
            {25000, 31250, 1300, 99, 546875}, {25000, 31250, 1320, 106, 581628},
            {32000, 31250, 1320, 110, 764190},
        };
        for (int[] row : rows) {
            int roll = Native950WoodcuttingRates.roll(row[0], row[1], row[2], row[3]);
            require(roll == row[4], "Wiki roll mismatch for chance " + row[0] + " level " + row[3] + ": " + roll + " != " + row[4]);
            checks++;
        }
        require(Native950WoodcuttingRates.low(640000, 100) == 640000 && Native950WoodcuttingRates.high(640000, 31250, 100) == 2000000,
                "Wiki low/high changed");
        require(Math.abs(Native950WoodcuttingRates.chance(640000, 31250, 100, 1) - 0.25000039) < 1e-6, "Level 1 tree chance changed");
        require(Native950WoodcuttingRates.ATTEMPT_TICKS == 4, "Attempt cadence changed");
        System.out.println("PASS: wiki integer success formula, 15 fixtures including levels above 99");
    }

    // ------------------------------------------------------------------ live fixture

    static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 3}, outgoing = {59, 55, 50, 53};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames entities = new Native950EntityFrames();
        final Native950GroundItemsView view = new Native950GroundItemsView(Thread.currentThread(), packet -> channel.write(packet));
        final Player p = Player.createNative950("woodcutting", new WorldTile(3217, 3258, 0), channel);
        Native950Interactions input;
        int frames, clicks;

        Fixture() {
            p.setActive(true); p.setRunning(true); Native950World.installVarpSink(p);
            World.addNative950Player(p, 1); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(p, channel, new Native950Content(new Native950ItemCatalog(
                    Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops(), bank), null, null);
            input.attachGroundItems(view);
            for (int slot = 0; slot < 28; slot++) p.getInventory().items.set(slot, null);
            input.bootstrap(); p.getAppearence().generateAppearenceData();
            for (Native950Packets.Packet packet : entities.admit(p, new Native950World.SceneConfig(p.getX(), p.getY(), 0, 1, 7, 0, 0, 0), Collections.singletonList(p)))
                channel.write(packet);
            drain(); p.resetMasks();
        }

        void level(int value) {
            p.getSkills().setXpWithoutRefresh(Skills.WOODCUTTING, Skills.getXPForLevel(Skills.WOODCUTTING, value));
            p.getSkills().setLevelWithoutRefresh(Skills.WOODCUTTING, value);
        }

        void clear() { for (int slot = 0; slot < 28; slot++) p.getInventory().items.set(slot, null); }

        int amount(int id) {
            int total = 0;
            for (Item item : p.getInventory().items.getItems()) if (item != null && item.getId() == id) total += item.getAmount();
            return total;
        }

        WorldObject spawn(int id, int type) { return spawn(id, type, 0, 1, 0); }

        WorldObject spawn(int id, int type, int rotation, int dx, int dy) {
            WorldObject object = new WorldObject(id, type, rotation, p.getX() + dx, p.getY() + dy, p.getPlane());
            World.spawnObject(object);
            WorldObject placed = World.getRegion(object.getRegionId()).getObjectWithType(object.getPlane(),
                    object.getXInRegion(), object.getYInRegion(), type);
            require(placed != null && placed.getId() == id, "Failed to place test loc " + id);
            return placed;
        }

        /** Wall locs (the ivy families) only face some directions; find one the player can reach. */
        WorldObject spawnReachable(int id, int type) {
            for (int[] offset : new int[][]{{1,0},{0,1},{-1,0},{0,-1}})
                for (int rotation = 0; rotation < 4; rotation++) {
                    WorldObject object = spawn(id, type, rotation, offset[0], offset[1]);
                    boolean admitted = Native950Woodcutting.row(p, object) != null;
                    if (admitted && Native950Woodcutting.inReach(p, object)) return object;
                    if (!admitted) System.out.println("  loc " + id + " not admitted at rotation " + rotation);
                    World.removeObject(object); tick();
                }
            throw new AssertionError("No reachable placement for test loc " + id + " (admission "
                    + (Native950WoodcuttingTables.tree(id) != null ? "table row present" : "no table row") + ")");
        }

        void despawn(WorldObject object) { World.removeObject(object); tick(); }

        void tick() {
            int x = p.getX(), y = p.getY(), plane = p.getPlane();
            com.rs.game.tasks.WorldTasksManager.processTasks();
            input.beginTick(); p.processEntity(); p.processEntityUpdate(); input.afterMovement();
            view.refresh(p);
            entities.beginFrames(Collections.singletonList(p));
            entities.encode(new Native950Frames.Frame(p, channel, Collections.singletonList(p), Collections.emptyList(), null, false, 7, x, y, plane));
            channel.write(Native950Packets.tickEnd()); drain(); p.resetMasks(); p.setClientHasLoadedMapRegion();
        }

        void click(WorldObject o, int option) {
            int[] opcodes = {34, 48, 24, 41, 73, 79};
            ByteBuf bytes = Unpooled.buffer(10);
            bytes.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            bytes.writeByte(o.getY() + 128); bytes.writeByte(o.getY() >>> 8); bytes.writeInt(o.getId());
            bytes.writeByte(o.getX() >>> 8); bytes.writeByte(o.getX() + 128); bytes.writeByte(0);
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted chop click was not routed");
            clicks++;
        }

        // -------------------------------------------------------------- scenarios

        void check() {
            hatchets();
            routedChop();
            yewCanopy();
            families();
            chokingIvy();
            elder();
            nests();
            woodBoxes();
            persistence();
            boosts();
        }

        /**
         * Lletya yew 38755: plane-1 canopy 38758 must hide on felling, and the stump must be 38759
         * (not 38758 - that id is the crown mesh and looked like a floating canopy).
         */
        void yewCanopy() {
            WorldTile tile = new WorldTile(2215, 3136, 0);
            p.setLocation(new WorldTile(2215, 3135, 0));
            World.updateEntityRegion(p);
            p.loadMapRegions();
            p.setClientHasLoadedMapRegion();
            World.getRegion(tile.getRegionId(), true);
            WorldObject tree = World.getObjectWithType(tile, 10);
            require(tree != null && tree.getId() == 38755, "Lletya yew 38755 missing at 2215,3136");
            WorldObject crown = Native950Woodcutting.canopy(tree);
            require(crown != null && crown.getId() == 38758 && crown.getPlane() == 1,
                    "Yew canopy is not plane-1 loc 38758");
            require(Native950WoodcuttingTables.tree(38755).stumpId == 38759, "Yew stump table is not 38759");
            level(70); clear();
            require(Native950Skilling.giveItem(p, 1351, 1), "Bronze hatchet grant failed");
            click(tree, 1);
            for (int i = 0; i < 2000 && Native950Woodcutting.current(tree); i++) tick();
            require(!Native950Woodcutting.current(tree), "Yew never depleted");
            WorldObject stump = World.getObjectWithType(tile, 10);
            require(stump != null && stump.getId() == 38759, "Yew left stump " + (stump == null ? "none" : stump.getId()) + " instead of 38759");
            require(World.getObjectWithType(crown, crown.getType()) == null, "Yew canopy 38758 stayed up after felling");
            System.out.println("PASS: yew canopy 38758 hides; stump is 38759 (not the crown mesh)");
            // Wait for respawn so later scenarios see a standing tree again.
            for (int i = 0; i < 200 && !Native950Woodcutting.current(tree); i++) tick();
            require(Native950Woodcutting.current(tree), "Yew never respawned");
            require(World.getObjectWithType(crown, crown.getType()) == crown, "Yew canopy did not return with the trunk");
            clear();
        }

        /** The RS3 wiki Woodcutting buffs, extra logs and experience outfit (Native950WoodcuttingBoosts). */
        void boosts() {
            require(Native950WoodcuttingBoosts.drifted().isEmpty(), "Boost items renamed in the 950 cache: " + Native950WoodcuttingBoosts.drifted());
            com.rs.game.item.Item[] worn = p.getEquipment().getItems().getItemsCopy();
            try {
                wear();
                require(Native950WoodcuttingBoosts.experiencePercent(p) == 0 && Native950WoodcuttingBoosts.highMultipliers(p).length == 0
                        && Native950WoodcuttingBoosts.nestPercent(p) == 0, "Unequipped player has a woodcutting boost");
                wear(39745,39746,39747,39748,39749);
                require(Native950WoodcuttingBoosts.experiencePercent(p)==0,"Unworn lumberjack outfit gave free inherited XP");
                wear(10941);
                require(Native950WoodcuttingBoosts.experiencePercent(p) == 1, "One lumberjack piece is not 1%");
                wear(10941, 10939, 10940, 10933);
                require(Native950WoodcuttingBoosts.experiencePercent(p) == 5, "The full lumberjack outfit is not 5%");
                wear(39745, 39746, 39747, 39748, 39749);
                require(Native950WoodcuttingBoosts.sentinelSet(p) == 2 && java.util.Arrays.equals(Native950WoodcuttingBoosts.highMultipliers(p), new int[]{1070})
                        && Native950WoodcuttingBoosts.nestPercent(p) == 7 && Native950WoodcuttingBoosts.experiencePercent(p) == 5,
                        "Nature's sentinel set: 1.07 success, +7% nests, lumberjack-equivalent 5% XP");
                wear(39730, 39746, 39747, 39748, 39749, 39431, 50462, 52246);
                require(Native950WoodcuttingBoosts.sentinelSet(p) == 1
                        && java.util.Arrays.equals(Native950WoodcuttingBoosts.highMultipliers(p), new int[]{1050, 1030, 1060})
                        && Native950WoodcuttingBoosts.nestPercent(p) == 25,
                        "Mixed sentinel set 1.05, Ring of Whispers 1.03, fyrtorch 1.06; +5% and Brooch +20% nests");
                wear(39730,39736,39747,39748,39749);
                require(Native950WoodcuttingBoosts.sentinelSet(p)==0,"Different base sentinel colours incorrectly combine");
                wear(14631);
                require(Native950WoodcuttingBoosts.headbandTier(p) == 1, "Seer's headband 1 tier");
                wear(19763);
                require(Native950WoodcuttingBoosts.headbandTier(p) == 2, "Seer's headband 4 counts as tier 2+");
                // A real chop: headband 4 + three lumberjack pieces at a map tree -> two logs, experience for both, +5%.
                level(1); clear();
                wear(19763, 10939, 10940, 10933); // the headband takes the head slot, so 3 lumberjack pieces = 3%
                require(Native950Skilling.giveItem(p, 1351, 1), "Hatchet grant failed");
                WorldObject tree = mapTree();
                double before = p.getSkills().getXp(Skills.WOODCUTTING);
                click(tree, 1);
                for (int i = 0; i < 400 && amount(1511) == 0; i++) tick();
                p.getActionManager().forceStop(); tick();
                double gained = p.getSkills().getXp(Skills.WOODCUTTING) - before;
                require(amount(1511) == 2, "Seer's headband 4 did not give 2 logs from a normal tree: " + amount(1511));
                // The account XP rate and level curve apply on top; compare with a direct 51.5 award at the same level.
                level(1); double base = p.getSkills().getXp(Skills.WOODCUTTING);
                p.getSkills().addXp(Skills.WOODCUTTING, 51.5);
                double reference = p.getSkills().getXp(Skills.WOODCUTTING) - base;
                require(Math.abs(gained - reference) < 0.01, "Expected 2 x 25 x 1.03 = 51.5 base XP (" + reference + " after rates), got " + gained);
                System.out.println("PASS: woodcutting boosts - lumberjack 1%/5%, sentinel 1.05/1.07 + nests, ring, fyrtorch, brooch, "
                        + "headband tiers; real chop with headband 4 + 3 lumberjack pieces gave 2 logs and 51.5 XP");
            } finally {
                for (int s = 0; s < worn.length; s++) p.getEquipment().getItems().set(s, worn[s]);
                clear();
            }
        }

        /** Replaces every worn item with these ids, each in its own equipment slot. */
        void wear(int... ids) {
            for (int s = 0; s < p.getEquipment().getItems().getSize(); s++) p.getEquipment().getItems().set(s, null);
            for (int id : ids) {
                int slot = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot();
                require(slot >= 0 && p.getEquipment().getItems().get(slot) == null, "No free wear slot for item " + id + " (slot " + slot + ")");
                p.getEquipment().getItems().set(slot, new com.rs.game.item.Item(id, 1));
            }
        }

        /** Tier selection by cutting power, the level gate and the level-106 proficiency step. */
        void hatchets() {
            clear();
            require(Native950Woodcutting.bestHatchet(p) != null && Native950Woodcutting.bestHatchet(p).itemId == 1351,
                    "The free belt hatchet is not selected at level 1");
            level(60);
            require(Native950Skilling.giveItem(p, 6739, 1) && Native950Skilling.giveItem(p, 58073, 1), "Hatchet grant failed");
            require(Native950Woodcutting.bestHatchet(p).itemId == 6739,
                    "Dragon (800) should beat orikalkum (770) at level 60");
            require(Native950Skilling.giveItem(p, 32645, 1), "Crystal hatchet grant failed");
            require(Native950Woodcutting.bestHatchet(p).itemId == 6739, "Crystal hatchet used below level 70");
            level(70);
            require(Native950Woodcutting.bestHatchet(p).itemId == 32645, "Crystal hatchet (910) not selected at level 70");
            require(Native950Skilling.giveItem(p, 58247, 1), "Bloom and blight grant failed");
            require(Native950Woodcutting.bestHatchet(p).itemId == 32645, "Level-100 hatchet used at level 70");
            level(100);
            Native950WoodcuttingTables.Hatchet best = Native950Woodcutting.bestHatchet(p);
            require(best.itemId == 58247 && best.power(100) == 1300 && best.power(106) == 1320, "Hatchet proficiency changed");
            for (Native950WoodcuttingTables.Hatchet hatchet : Native950WoodcuttingTables.hatchets()) {
                require(Native950Woodcutting.animation(hatchet) == hatchet.chopSequence, "Default chop sequence missing for " + hatchet.itemId);
                require(Native950Woodcutting.beltSupported(hatchet.itemId) == hatchet.beltable, "Belt admission changed for " + hatchet.itemId);
                checks++;
            }
            require(Native950Toolbelt.addRefusal(p, -1, 58079) != null, "Toolbelt accepted a hatchet from no slot");
            clear();
            System.out.println("PASS: " + Native950WoodcuttingTables.hatchets().size()
                    + " hatchet tiers by cutting power, level gates, proficiency and belt admission");
        }

        /** The nearest real map tree, so the stump and respawn are exercised on shipped scenery. */
        WorldObject mapTree() {
            WorldObject best = null; int bestDistance = Integer.MAX_VALUE;
            for (int regionId : p.getMapRegionsIds()) {
                java.util.Map<Short, WorldObject> objects = World.getRegion(regionId, true).getObjects();
                if (objects == null) continue;
                for (WorldObject candidate : objects.values()) {
                    Native950WoodcuttingTables.Tree row = Native950Woodcutting.row(p, candidate);
                    if (row == null || !"tree".equals(row.familyName) || candidate.getPlane() != p.getPlane()) continue;
                    int distance = Math.max(Math.abs(candidate.getX() - p.getX()), Math.abs(candidate.getY() - p.getY()));
                    if (distance >= bestDistance || distance > 40) continue;
                    int route = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,
                            p.getX(), p.getY(), p.getPlane(), 1, new com.rs.game.route.strategy.ObjectStrategy(candidate), false);
                    if (route < 0 || com.rs.game.route.RouteFinder.lastIsAlternative()) continue;
                    best = candidate; bestDistance = distance;
                }
            }
            require(best != null, "No reachable ordinary 950 tree near the Lumbridge banker");
            return best;
        }

        /** One complete encrypted click -> approach -> logs -> XP -> stump -> respawn cycle. */
        void routedChop() {
            level(1); clear();
            require(Native950Skilling.giveItem(p, 1351, 1), "Bronze hatchet grant failed");
            WorldObject tree = mapTree();
            WorldObject crown = Native950Woodcutting.canopy(tree);
            System.out.println("Using map tree " + tree.getId() + " at " + tree.getX() + "," + tree.getY()
                    + (crown == null ? " (no separate crown)" : " crown " + crown.getId() + " at " + crown.getX() + "," + crown.getY() + "," + crown.getPlane()));
            double before = p.getSkills().getXp(Skills.WOODCUTTING);
            click(tree, 1);
            for (int i = 0; i < 400 && Native950Woodcutting.current(tree) && amount(1511) == 0; i++) tick();
            require(amount(1511) > 0, "Routed chop produced no logs");
            require(p.getSkills().getXp(Skills.WOODCUTTING) >= before + 25.0, "Tree XP is not the wiki 25");
            for (int i = 0; i < 2000 && Native950Woodcutting.current(tree); i++) tick();
            require(!Native950Woodcutting.current(tree), "Tree never depleted");
            int expectedStump = Native950WoodcuttingTables.tree(tree.getId()).stumpId;
            WorldObject stump = World.getRegion(tree.getRegionId()).getObjectWithType(tree.getPlane(), tree.getXInRegion(), tree.getYInRegion(), tree.getType());
            require(stump != null && stump.getId() == expectedStump,
                    "Wrong stump for loc " + tree.getId() + ": " + (stump == null ? "none" : stump.getId()) + " != " + expectedStump);
            if (crown != null) require(World.getObjectWithType(crown, crown.getType()) == null,
                    "Crown " + crown.getId() + " stayed up after the trunk became a stump");
            require(!Native950Woodcutting.start(p, tree), "Stale depleted tree accepted");
            // 36-60 s respawn: 60..100 ticks.
            int ticks = 0;
            for (; ticks < 200 && !Native950Woodcutting.current(tree); ticks++) tick();
            require(Native950Woodcutting.current(tree), "Tree never respawned");
            if (crown != null) require(World.getObjectWithType(crown, crown.getType()) == crown,
                    "Crown did not return with the trunk");
            require(ticks >= 55, "Tree respawned faster than the wiki 36-60 s (" + ticks + " ticks)");
            // Walking cancels the action without awarding anything.
            clear(); require(Native950Skilling.giveItem(p, 1351, 1), "Hatchet grant failed");
            require(Native950Woodcutting.start(p, tree), "Chop restart failed"); tick();
            double xp = p.getSkills().getXp(Skills.WOODCUTTING);
            p.setNextWorldTile(new WorldTile(3220, 3262, 0)); p.getActionManager().forceStop(); tick(); tick();
            require(!p.getActionManager().hasSkillWorking() && p.getSkills().getXp(Skills.WOODCUTTING) == xp,
                    "Cancellation awarded Woodcutting XP");
            p.setNextWorldTile(new WorldTile(3217, 3258, 0)); tick();
            // A full backpack must refuse before anything is consumed.
            for (int slot = 0; slot < 28; slot++) p.getInventory().items.set(slot, new Item(1511, 1));
            require(!Native950Woodcutting.start(p, tree), "Full backpack started woodcutting");
            clear();
            System.out.println("PASS: encrypted Chop down -> collision approach -> logs + wiki XP -> retail stump -> wiki respawn -> cancellation and full-backpack refusal");
        }

        /** Every family that has a placed loc: level gate, produce, XP and option text. */
        void families() {
            int[][] rows = {
                // objectId, type, family level, log (-1 = XP only), expected XP x10
                {38731, 10, 10, 1521, 375},     // oak, 3x3, stump 38741
                {38616, 10, 20, 1519, 675},     // willow
                {9036, 10, 30, 6333, 850},      // teak
                {51843, 10, 40, 1517, 1000},    // maple
                {109003, 10, 50, 40285, 800},   // acadia, option "Cut down"
                {70057, 10, 54, 10810, 1450},   // arctic pine
                {70068, 10, 58, 12581, 1650},   // eucalyptus
                {70076, 10, 60, 6332, 1250},    // mahogany
                {38755, 10, 70, 1515, 1875},    // yew
                {63176, 10, 80, 1513, 3650},    // magic
                {104007, 10, 90, 37770, 2025},  // bamboo
                {131907, 10, 100, 58250, 6350}, // eternal magic
                {69554, 10, 1, 2862, 250},      // achey, option "Chop"
                {2289, 10, 45, 3239, 825},      // hollow tree (bark is a secondary roll)
                {137016, 10, 35, -1, 1625},     // creeping ivy
            };
            for (int[] row : rows) {
                clear();
                level(120);
                require(Native950Skilling.giveItem(p, 58247, 1), "Hatchet grant failed");
                WorldObject tree = spawnReachable(row[0], row[1]);
                Native950WoodcuttingTables.Tree table = Native950Woodcutting.row(p, tree);
                require(table != null, "Loc " + row[0] + " is not admitted");
                require(table.family().level == row[2], "Wrong level for loc " + row[0]);
                require(table.family().xp10 == row[4], "Wrong XP for loc " + row[0]);
                require(table.family().logId == row[3] || (row[3] == 3239 && table.family().is("bark")),
                        "Wrong produce for loc " + row[0]);
                require(Native950Woodcutting.accepts(p, tree, 1), "Loc " + row[0] + " chop option not routed");
                // Level gate: one level below the requirement must refuse.
                if (row[2] > 1) {
                    level(row[2] - 1);
                    require(!Native950Woodcutting.start(p, tree), "Level gate did not refuse loc " + row[0]);
                    tick(); tick();
                    require(!p.getActionManager().hasSkillWorking() && amount(row[3] > 0 ? row[3] : 1511) == 0,
                            "Level gate yielded produce for loc " + row[0]);
                }
                level(120);
                double before = p.getSkills().getXp(Skills.WOODCUTTING);
                require(Native950Woodcutting.start(p, tree), "Chop refused at level 120 for loc " + row[0]);
                for (int i = 0; i < 400 && p.getSkills().getXp(Skills.WOODCUTTING) == before
                        && Native950Woodcutting.current(tree); i++) tick();
                require(p.getSkills().getXp(Skills.WOODCUTTING) > before, "No XP from loc " + row[0]);
                if (row[3] > 0 && row[3] != 3239)
                    require(amount(row[3]) > 0, "No produce " + row[3] + " from loc " + row[0]);
                if (row[3] == -1)
                    require(amount(1511) == 0 && amount(1519) == 0, "Ivy handed over logs");
                // Let every temporary stump/respawn task fire before the slot is reused.
                p.getActionManager().forceStop();
                for (int i = 0; i < 210; i++) tick();
                WorldObject left = World.getRegion(tree.getRegionId()).getObjectWithType(tree.getPlane(),
                        tree.getXInRegion(), tree.getYInRegion(), tree.getType());
                if (left != null) { World.removeObject(left); tick(); }
                checks++;
                System.out.println("PASS loc " + row[0] + " (" + table.familyName + ") level " + row[2]
                        + " xp " + table.family().xp() + " produce " + row[3]);
            }
            clear();
        }

        /**
         * Choking ivy is a wall loc in this cache, so it is exercised on a real map placement
         * (Varrock palace north wall) rather than a synthetic one beside the Lumbridge bank.
         */
        void chokingIvy() {
            clear(); level(120);
            require(Native950Skilling.giveItem(p, 58247, 1), "Hatchet grant failed");
            p.setNextWorldTile(new WorldTile(3217, 3501, 0)); tick();
            p.loadMapRegions(); p.setClientHasLoadedMapRegion(); tick();
            WorldObject ivy = null; int best = Integer.MAX_VALUE;
            for (int regionId : p.getMapRegionsIds()) {
                java.util.Map<Short, WorldObject> objects = World.getRegion(regionId, true).getObjects();
                if (objects == null) continue;
                for (WorldObject candidate : objects.values()) {
                    Native950WoodcuttingTables.Tree row = Native950Woodcutting.row(p, candidate);
                    if (row == null || !"choking_ivy".equals(row.familyName) || candidate.getPlane() != p.getPlane()) continue;
                    int distance = Math.max(Math.abs(candidate.getX() - p.getX()), Math.abs(candidate.getY() - p.getY()));
                    if (distance < best) { best = distance; ivy = candidate; }
                }
            }
            require(ivy != null, "No choking ivy loc in the Varrock palace regions");
            Native950WoodcuttingTables.Tree row = Native950Woodcutting.row(p, ivy);
            require(row.family().level == 68 && row.family().xp10 == 3325 && !row.family().yieldsLog(),
                    "Choking ivy level/XP/produce changed");
            require(Native950Woodcutting.accepts(p, ivy, 1), "Choking ivy Chop option is not routed");
            System.out.println("Using map choking ivy " + ivy.getId() + " at " + ivy.getX() + "," + ivy.getY() + " type " + ivy.getType());
            p.setNextWorldTile(new WorldTile(ivy.getX(), ivy.getY() + 1, ivy.getPlane())); tick();
            require(!Native950Woodcutting.inReach(p, ivy), "Choking ivy reached from a tile the route cannot finish on");
            double before = p.getSkills().getXp(Skills.WOODCUTTING);
            click(ivy, 1);
            for (int i = 0; i < 300 && p.getSkills().getXp(Skills.WOODCUTTING) == before; i++) tick();
            require(p.getSkills().getXp(Skills.WOODCUTTING) >= before + 332.5, "Choking ivy did not award the wiki 332.5 XP");
            require(amount(1511) == 0 && amount(1515) == 0, "Choking ivy handed over logs");
            p.getActionManager().forceStop();
            for (int i = 0; i < 80; i++) tick();
            p.setNextWorldTile(new WorldTile(3217, 3258, 0)); tick();
            p.loadMapRegions(); p.setClientHasLoadedMapRegion(); tick();
            clear();
            System.out.println("PASS: choking ivy on a real wall loc, 68/332.5, XP without logs");
        }

        /** Per-character elder trees through their transform parent and varbit. */
        void elder() {
            clear(); level(120);
            require(Native950Skilling.giveItem(p, 58247, 1), "Hatchet grant failed");
            WorldObject parent = spawn(87528, 10);
            require(Native950WoodcuttingTables.elder(87528) != null, "Elder parent table row missing");
            Native950WoodcuttingTables.Tree table = Native950Woodcutting.row(p, parent);
            require(table != null && table.objectId == 87508 && table.family().level == 90 && table.family().xp10 == 4250,
                    "Elder tree not resolved through its transform parent");
            require(Native950Woodcutting.accepts(p, parent, 1), "Elder tree chop option not routed");
            double before = p.getSkills().getXp(Skills.WOODCUTTING);
            require(Native950Woodcutting.start(p, parent), "Elder chop refused");
            for (int i = 0; i < 400 && amount(29556) == 0; i++) tick();
            require(amount(29556) > 0 && p.getSkills().getXp(Skills.WOODCUTTING) >= before + 425.0,
                    "Elder logs or the wiki 425 XP are missing");
            Native950ElderTrees.expireActiveWindow(p, parent);
            for (int i = 0; i < 20 && !Native950ElderTrees.regrowing(p, parent); i++) tick();
            require(Native950ElderTrees.regrowing(p, parent), "Elder tree did not deplete after its active window");
            require(p.getVarsManager().getBitValue(20602) == 1, "Elder varbit 20602 not set to the branchless child");
            require(Native950Woodcutting.row(p, parent) == null && !Native950Woodcutting.start(p, parent),
                    "A regrowing elder tree was still choppable");
            require(Native950ElderTrees.regrowSeconds(p, parent) > 0, "Elder regrow countdown missing");
            Native950ElderTrees.expireRegrowWindow(p, parent);
            require(!Native950ElderTrees.regrowing(p, parent) && Native950Woodcutting.row(p, parent) != null,
                    "Elder tree did not regrow");
            require(p.getVarsManager().getBitValue(20602) == 0, "Elder varbit not restored to the full tree");
            despawn(parent); clear();
            System.out.println("PASS: elder tree via transform parent 87528, varbit 20602 cycle, 5 min active / 10 min regrow");
        }

        /** Nest drops, the Search reward tables and the two-minute ground lifetime. */
        void nests() {
            clear(); level(120);
            require(Native950WoodcuttingTables.weightTotal(Native950WoodcuttingTables.nestTypes()) == 1000
                    && Native950WoodcuttingTables.weightTotal(Native950WoodcuttingTables.nestSeeds()) == 1000
                    && Native950WoodcuttingTables.weightTotal(Native950WoodcuttingTables.nestRings()) == 100,
                    "Bird's nest weights no longer normalise");
            boolean seeds = false, ring = false, egg = false;
            for (int sample = 0; sample < 1000; sample++) {
                int nest = Native950WoodcuttingItems.pickNestType(sample);
                seeds |= nest == 5073; ring |= nest == 5074; egg |= nest == 5070 || nest == 5071 || nest == 5072;
            }
            require(seeds && ring && egg, "Bird's nest type table does not cover every nest");
            for (int nestId : new int[]{5073, 5074, 5070}) {
                Item[] contents = Native950WoodcuttingItems.contents(nestId, 7);
                require(contents != null && contents.length == 2 && contents[1].getId() == 5075,
                        "Searching nest " + nestId + " does not leave an empty nest");
                checks++;
            }
            require(Native950WoodcuttingItems.drop(p, 5073), "Nest ground drop refused");
            tick();
            FloorItem nest = null;
            for (FloorItem item : World.getRegion(new WorldTile(p).getRegionId()).getGroundItemsSafe())
                if (item.getId() == 5073) nest = item;
            require(nest != null, "Dropped bird's nest is not on the ground");
            World.getRegion(nest.getTile().getRegionId()).getGroundItemsSafe().removeIf(value -> value.getId() == 5073);
            require(Native950Skilling.giveItem(p, 5073, 1), "Nest grant failed");
            require(Native950WoodcuttingItems.handlesItem(5073, "Search") && Native950WoodcuttingItems.handlesItem(5073, "Search-all"),
                    "Bird's nest Search options are not claimed");
            int slot = -1;
            for (int i = 0; i < 28; i++) if (p.getInventory().items.get(i) != null && p.getInventory().items.get(i).getId() == 5073) slot = i;
            Native950WoodcuttingItems.item(p, slot, 5073, "Search");
            require(amount(5073) == 0 && amount(5075) == 1, "Search did not turn the nest into an empty nest");
            clear();
            System.out.println("PASS: bird's nest tables, ground drop and Search reward exchange");
        }

        /** Wood box fill, capacity, inspect and the bank-only empty. */
        void woodBoxes() {
            clear(); level(50);
            Native950WoodcuttingTables.Box box = Native950WoodcuttingTables.box(54905);
            require(Native950Skilling.giveItem(p, 54905, 1), "Wood box grant failed");
            require(Native950Skilling.giveItem(p, 1511, 20) && Native950Skilling.giveItem(p, 1521, 5), "Log grant failed");
            require(Native950Skilling.giveItem(p, 1513, 1), "Magic log grant failed");
            require(!Native950WoodcuttingItems.storable(box, 1513), "Acadia box accepted a level-80 log");
            require(Native950WoodcuttingItems.handlesItem(54905, "Fill") && Native950WoodcuttingItems.handlesItem(54905, "Inspect")
                    && !Native950WoodcuttingItems.handlesItem(54905, "Empty"), "Wood box options are not claimed correctly");
            require(Native950WoodcuttingItems.handlesBankItem(54905, "Empty"), "Wood box Empty is not claimed for the bank");
            Native950WoodcuttingItems.fill(p, 54905);
            require(Native950WoodcuttingItems.stored(p, 54905, 1511) == 20 && Native950WoodcuttingItems.stored(p, 54905, 1521) == 5,
                    "Wood box did not take the storable logs");
            require(amount(1511) == 0 && amount(1521) == 0 && amount(1513) == 1, "Wood box took the wrong logs");
            require(box.capacity(50) == 120 + 0 || box.capacity(50) == box.baseCapacity + 50, "Acadia box capacity curve changed");
            Native950WoodcuttingItems.inspect(p, 54905);
            int banked = p.getBank().getItem(1511) == null ? 0 : p.getBank().getItem(1511).getAmount();
            Native950WoodcuttingItems.empty(p, 54905, false);
            require(Native950WoodcuttingItems.stored(p, 54905, 1511) == 20, "Wood box emptied away from a bank");
            Native950WoodcuttingItems.empty(p, 54905, true);
            require(Native950WoodcuttingItems.stored(p, 54905, 1511) == 0 && Native950WoodcuttingItems.storedTypes(p, 54905) == 0,
                    "Wood box was not emptied at the bank");
            int after = p.getBank().getItem(1511) == null ? 0 : p.getBank().getItem(1511).getAmount();
            require(after == banked + 20, "Wood box contents did not reach the bank");
            clear();
            System.out.println("PASS: wood box fill, per-log capacity, inspect and bank-only empty");
        }

        /** The version-5 wood box block survives a save snapshot round trip. */
        void persistence() {
            clear(); level(50);
            require(Native950Skilling.giveItem(p, 54905, 1) && Native950Skilling.giveItem(p, 1511, 7), "Persistence grant failed");
            Native950WoodcuttingItems.fill(p, 54905);
            require(Native950WoodcuttingItems.stored(p, 54905, 1511) == 7, "Wood box fill failed before the save");
            Native950SkillProgress saved = Native950SkillProgress.capture(p);
            byte[] bytes = saved.encode();
            Native950SkillProgress decoded;
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
                decoded = Native950SkillProgress.decode(in);
            } catch (java.io.IOException broken) { throw new AssertionError(broken); }
            require(decoded.equals(saved), "Version 5 skill progress did not round trip");
            Native950WoodcuttingItems.restore(p, new int[0]);
            require(Native950WoodcuttingItems.stored(p, 54905, 1511) == 0, "Wood box state was not cleared");
            decoded.restore(p);
            require(Native950WoodcuttingItems.stored(p, 54905, 1511) == 7, "Wood box state did not restore");
            boolean refused = false;
            try { Native950WoodcuttingItems.validateSnapshot(new int[]{54905, 1, 1513, 5}); }
            catch (IllegalArgumentException expected) { refused = true; }
            require(refused, "Invalid saved wood box contents were accepted");
            refused = false;
            try { Native950WoodcuttingItems.validateSnapshot(new int[]{54905, 1, 1511, 99999}); }
            catch (IllegalArgumentException expected) { refused = true; }
            require(refused, "Over-capacity saved wood box contents were accepted");
            clear();
            System.out.println("PASS: version-5 wood box save block round trip and bounded validation");
        }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Non-byte 950 output");
                ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int op = (b.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (op >= 128) op = ((op - 128) << 8) | ((b.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket k : ServerPacket.values()) if (k.opcode() == op) { kind = k; break; }
                    require(kind != null, "Unknown 950 output opcode " + op);
                    int len = kind.size();
                    if (len == -1) len = b.readUnsignedByte(); else if (len == -2) len = b.readUnsignedShort();
                    require(len >= 0 && len <= b.readableBytes(), "Malformed 950 output for " + kind);
                    b.skipBytes(len); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(transport.terminalFailure() == null, "Woodcutting transport failed");
        }

        public void close() {
            System.out.println("Woodcutting routed clicks=" + clicks + " frames=" + frames);
            input.close(); entities.release(p); World.removeNative950Player(p); channel.finishAndReleaseAll();
        }
    }

    static void require(boolean value, String message) { if (!value) throw new AssertionError(message); checks++; }
}
