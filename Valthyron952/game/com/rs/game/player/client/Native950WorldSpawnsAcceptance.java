package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

/**
 * Roadmap #14 (world item spawns) and #15 (the natural Cook's Assistant chain) against the real
 * 950 cache, the real Lumbridge map and real encrypted client input.
 *
 * <p>Stage 1 enters regions the way a character's first scene does (the region loads before the
 * native spawn listener exists, enabling data spawns re-announces it, the live world thread drains
 * it on its own tick) and waits for {@code Native950WorldSpawns} to seed them. Stage 2 attaches a
 * character with a ground-item projection and proves: decoded OBJ_ADD frames for the wiki's eggs,
 * a second viewer sees the same public pile, an encrypted OPOBJ3 Take moves the egg into the
 * backpack and emits OBJ_DEL, a replayed Take and a Take of an unpublished pile are refused, a
 * full backpack leaves the egg on the floor, the respawn countdown is exactly
 * {@link Native950WorldSpawns#RESPAWN_TICKS} ticks, leaving and returning republishes each pile
 * once, a forced re-announcement does not duplicate the pile, world-thread confinement, and the
 * Lumbridge bronze dagger is taken from beside Sigmund's drawers (through the wall it is not).
 * Stage 3 releases the world thread and measures the respawn against live ticks. Stage 4 runs
 * the whole Cook's Assistant chain from an empty backpack: bucket spawn, real dairy cow, egg
 * spawn, real wheat, hopper and controls, empty-pot spawn on the mill table, flour bin, Cook.</p>
 */
public final class Native950WorldSpawnsAcceptance {
    static final int EGG = 1944, BUCKET = 1925, MILK = 1927, DAGGER = 1205, POT = 1931, WHEAT = 1947, FLOUR = 1933;
    static final int PEN_REGION = 12851, CASTLE_REGION = 12850, MILL_REGION = 12595;
    static final int DAIRY_COW = 137442, WHEAT_OBJECT = 15506, HOPPER = 70034, CONTROLS = 2718, BIN = 36880, FULL_BIN = 36878;
    static final WorldTile EGG_A = new WorldTile(3229, 3299, 0), EGG_B = new WorldTile(3226, 3301, 0), EGG_FRED = new WorldTile(3209, 3286, 0);
    static final WorldTile BUCKET_SPAWN = new WorldTile(3225, 3294, 0), DAGGER_TILE = new WorldTile(3213, 3216, 1), POT_TILE = new WorldTile(3167, 3310, 0);
    static final WorldTile FAR_AWAY = new WorldTile(3210, 3424, 0); // Varrock square: none of the pen's regions
    // Stage 5: the wiki's own Havenhythe canvas, the wiki's published respawn rates, and the scenery reach.
    static final int SAPPHIRE = 1607, SHIELD = 1171, BEER_GLASS = 1919;
    static final int HAVEN_REGION = 13593, SHIELD_REGION = 12854, BEER_REGION = 11057;
    /** Wiki "Sapphire", Wendlewick line, drawn at 4121,3414 on the Havenhythe canvas. */
    static final WorldTile SAPPHIRE_TILE = new WorldTile(3417, 1622, 0);
    /** Wiki "Wooden shield": its only spawn line, "north of the Varrock city wall ... every 29 seconds". */
    static final WorldTile SHIELD_TILE = new WorldTile(3204, 3515, 0);
    static final int SHIELD_TICKS = 48; // 29 s at 600 ms per tick
    /** Wiki "Beer glass": a spawn in the middle of a four-tile counter, unreachable one step at a time. */
    static final WorldTile BEER_TILE = new WorldTile(2794, 3165, 0);

    private static Native950ProductionUiAcceptance.Fixture f;
    private static Native950GroundItemsView view;
    private static final Frames frames = new Frames();
    private static int checks;
    private static long takenAtNanos;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        System.setProperty(Native950SpawnScope.PROPERTY, "0"); // NPC data rows stay out; item spawns are not scoped
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        try {
            stage1RegionEntry(world);
            world.execute(() -> { stage2Spawns(); return null; }).get(180, TimeUnit.SECONDS);
            stage3LiveRespawn(world);
            world.execute(() -> { stage4EggChain(); return null; }).get(180, TimeUnit.SECONDS);
            stage5Frame(world);
        } finally {
            world.execute(() -> {
                if (f != null) f.close();
                world.setDataSpawnsEnabled(false);
                return null;
            }).get(30, TimeUnit.SECONDS);
        }
        System.out.println("PASS: " + checks + " assertions - world item spawns seeded through the real region drain, published as decoded"
                + " OBJ_ADD/OBJ_DEL frames, taken with encrypted OPOBJ3, refused when replayed/unpublished/full, respawned after exactly "
                + Native950WorldSpawns.RESPAWN_TICKS + " ticks (direct and live), no duplicates on return or re-announcement, thread-confined,"
                + " the Lumbridge dagger taken from beside Sigmund's drawers; Cook's Assistant completed from an empty backpack"
                + " with a spawned bucket, real dairy cow, spawned egg, real wheat, Mill Lane hopper/controls, spawned empty pot and flour bin;"
                + " and the wiki's Havenhythe canvas rows seeded at their corrected tiles through a real region entry and taken with encrypted"
                + " OPOBJ3, the wiki's 29 s Varrock wooden shield respawning after " + SHIELD_TICKS + " ticks instead of "
                + Native950WorldSpawns.RESPAWN_TICKS + ", and a beer glass taken from the far side of the counter it stands on.");
        System.exit(0);
    }

    // ------------------------------------------------------------------ stage 1: real region entry

    private static void stage1RegionEntry(Native950World world) throws Exception {
        world.execute(() -> {
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh disposable JVM required");
            Native950WorldSpawns.verifyCacheBindings();
            Native950WorldSpawns.Loaded table = Native950WorldSpawns.loaded();
            require(table.rows.size() == 1007 && table.excludedCount() == 0, "worldSpawns.json changed: " + table.rows.size() + " rows, " + table.excluded);
            require(Native950WorldSpawns.regionCount() == 178, "Region count changed");
            // Before any announcement: nothing on the floor.
            for (int region : new int[]{PEN_REGION, CASTLE_REGION, MILL_REGION}) {
                World.getRegion(region, true);
                Region r = World.getRegion(region);
                require(r.getGroundItems() == null || r.getGroundItems().isEmpty(), "Region " + region + " held floor items before the drain");
            }
            world.setDataSpawnsEnabled(true);
            return null;
        }).get(60, TimeUnit.SECONDS);
        waitFor(world, () -> Native950WorldSpawns.seededRegions().containsAll(java.util.Arrays.asList(PEN_REGION, CASTLE_REGION, MILL_REGION)), 20,
                "The live world thread did not drain the announced regions into Native950WorldSpawns");
        world.execute(() -> {
            for (WorldTile tile : new WorldTile[]{EGG_A, EGG_B, EGG_FRED}) {
                FloorItem egg = Native950WorldSpawns.liveAt(EGG, tile);
                require(egg != null && egg.isNative950() && !egg.hasOwner() && !egg.isInvisible() && egg.isPublicTransferAllowed()
                        && egg.getAmount() == 1 && pileHolds(tile, egg), "Wiki egg spawn missing or not public/native at " + tile);
            }
            require(Native950WorldSpawns.liveAt(BUCKET, BUCKET_SPAWN) != null, "Bucket spawn beside the cows missing");
            require(Native950WorldSpawns.liveAt(DAGGER, DAGGER_TILE) != null, "Lumbridge bronze dagger spawn missing");
            require(Native950WorldSpawns.liveAt(POT, POT_TILE) != null, "Mill empty-pot spawn missing");
            require(Native950WorldSpawns.seedExclusions().isEmpty(), "Lumbridge regions excluded rows: " + Native950WorldSpawns.seedExclusions());
            System.out.println("STAGE 1: live drain seeded regions " + Native950WorldSpawns.seededRegions() + ", " + Native950WorldSpawns.liveCount() + " items live");
            return null;
        }).get(30, TimeUnit.SECONDS);
    }

    // ------------------------------------------------------------------ stage 2: publication, Take, respawn cadence

    private static void stage2Spawns() throws Exception {
        f = new Native950ProductionUiAcceptance.Fixture();
        view = new Native950GroundItemsView(Thread.currentThread(), packet -> { frames.accept(packet); f.channel.write(packet); });
        f.input.attachGroundItems(view);

        // Publication: decoded OBJ_ADD frames for both Groats' pen eggs, once each.
        at(EGG_A.transform(-1, 0, 0));
        require(frames.count(frames.adds, EGG, EGG_A) == 1 && frames.count(frames.adds, EGG, EGG_B) == 1, "Eggs not published exactly once: " + frames);
        require(frames.amount(EGG, EGG_A) == 1, "Egg published with the wrong count");
        require(view.canTake(f.player, EGG, EGG_A.getX(), EGG_A.getY()), "Published egg is not takeable by projection");

        // A second character sees the same public pile.
        secondViewer();

        // Take: encrypted OPOBJ3, one step of walking, inventory + OBJ_DEL.
        Native950AreaLoot.setEnabled(f.player, false); // QUICKWINS: two pen eggs would open the loot window; this checks the single Take
        frames.clear();
        int pileBefore = pileSize(PEN_REGION);
        take(EGG, EGG_A); tick(4);
        require(f.amount(EGG) == 1, "Take did not move the egg into the backpack");
        require(f.player.getX() == EGG_A.getX() && f.player.getY() == EGG_A.getY(), "Ordinary floor keeps the exact-tile rule");
        require(frames.count(frames.dels, EGG, EGG_A) == 1, "No OBJ_DEL for the taken egg: " + frames);
        require(Native950WorldSpawns.liveAt(EGG, EGG_A) == null && pileSize(PEN_REGION) == pileBefore - 1, "Region pile still holds the taken egg");
        require(!view.canTake(f.player, EGG, EGG_A.getX(), EGG_A.getY()), "Taken egg still takeable by projection");

        // Replayed Take of the same bytes, and a Take of a pile never published: both refused, nothing changes.
        int messages = f.count(ServerPacket.MESSAGE_GAME);
        take(EGG, EGG_A); tick(2);
        require(f.amount(EGG) == 1 && f.count(ServerPacket.MESSAGE_GAME) > messages, "Replayed Take was not refused");
        messages = f.count(ServerPacket.MESSAGE_GAME);
        take(EGG, new WorldTile(3230, 3298, 0)); tick(2); // a tile this viewer was never sent a pile for
        require(f.amount(EGG) == 1 && f.count(ServerPacket.MESSAGE_GAME) > messages, "Take of an unpublished pile was not refused");
        require(Native950WorldSpawns.liveAt(EGG, EGG_FRED) != null && Native950WorldSpawns.liveAt(EGG, EGG_B) != null, "An untouched egg vanished");

        // Full backpack: the egg stays on the floor, no frame removes it, no countdown starts.
        f.clear();
        while (Native950Skilling.giveItem(f.player, BUCKET, 1)) { /* fill all 28 slots */ }
        require(f.player.getInventory().getFreeSlots() == 0, "Backpack not full");
        at(EGG_B.transform(0, -1, 0)); // inside the coop: the egg tile is fenced on its north and east sides
        frames.clear(); // after the relocation's rebuild churn, so only the Take's own frames count
        messages = f.count(ServerPacket.MESSAGE_GAME);
        take(EGG, EGG_B); tick(4);
        require(f.amount(EGG) == 0 && f.count(ServerPacket.MESSAGE_GAME) > messages, "Full backpack did not refuse the egg");
        require(Native950WorldSpawns.liveAt(EGG, EGG_B) != null && frames.count(frames.dels, EGG, EGG_B) == 0, "Full-backpack refusal removed the egg");
        f.clear();

        // Respawn cadence with direct ticks: detection tick + RESPAWN_TICKS.
        long ticksBefore = Native950WorldSpawns.ticks();
        Native950WorldSpawns.worldTick(); // the tick that notices the pile no longer holds EGG_A
        long due = Native950WorldSpawns.respawnDue(EGG, EGG_A);
        require(due == ticksBefore + 1 + Native950WorldSpawns.RESPAWN_TICKS, "Countdown is not detection + " + Native950WorldSpawns.RESPAWN_TICKS + ": " + due);
        int respawnsBefore = Native950WorldSpawns.respawnCount();
        for (int i = 0; i < Native950WorldSpawns.RESPAWN_TICKS - 1; i++) Native950WorldSpawns.worldTick();
        require(Native950WorldSpawns.liveAt(EGG, EGG_A) == null, "Egg came back before its timer");
        frames.clear(); tick(1); // the scene refresh still shows it absent
        require(frames.count(frames.adds, EGG, EGG_A) == 0, "Projection re-added the egg early");
        Native950WorldSpawns.worldTick();
        FloorItem respawned = Native950WorldSpawns.liveAt(EGG, EGG_A);
        require(respawned != null && respawned.isNative950() && respawned.isPublicTransferAllowed() && pileHolds(EGG_A, respawned)
                && Native950WorldSpawns.respawnCount() == respawnsBefore + 1, "Egg did not respawn on the " + Native950WorldSpawns.RESPAWN_TICKS + "th tick");
        frames.clear(); tick(1);
        require(frames.count(frames.adds, EGG, EGG_A) == 1, "Respawned egg not republished: " + frames);
        require(pileSize(PEN_REGION) == pileBefore, "Pile size after respawn differs from the seeded pile");

        // Leave and return: every pile republished exactly once, nothing duplicated.
        frames.clear();
        at(FAR_AWAY);
        require(frames.count(frames.dels, EGG, EGG_A) == 1 && frames.count(frames.adds, EGG, EGG_A) == 0 && frames.count(frames.adds, EGG, EGG_B) == 0,
                "Leaving the pen did not retire its piles exactly once: " + frames);
        frames.clear();
        at(EGG_A.transform(-1, 0, 0));
        require(frames.count(frames.adds, EGG, EGG_A) == 1 && frames.count(frames.adds, EGG, EGG_B) == 1, "Return duplicated or lost a pile: " + frames);
        require(count(PEN_REGION, EGG, EGG_A) == 1 && count(PEN_REGION, EGG, EGG_B) == 1, "Region storage holds duplicate eggs");
        require(Native950WorldSpawns.populateRegion(PEN_REGION) == 0 && pileSize(PEN_REGION) == pileBefore, "Direct re-population duplicated the pile");
        // A forced re-announcement (what clearNativeNpcs does for the next login) queues the region for the live
        // drain; stage 3 checks the pile is unchanged after the world thread has run it.
        Region.rearmNative950Spawns(); World.getRegion(PEN_REGION, true);

        // Thread confinement: only the world thread may seed, tick or observe.
        AtomicReference<String> refused = new AtomicReference<String>();
        Thread other = new Thread(() -> {
            try { Native950WorldSpawns.worldTick(); refused.set("worldTick ran off the world thread"); }
            catch (IllegalStateException expected) {
                try { Native950WorldSpawns.populateRegion(PEN_REGION); refused.set("populateRegion ran off the world thread"); }
                catch (IllegalStateException alsoExpected) { refused.set("ok"); }
            }
        }, "spawns-intruder");
        other.start(); other.join(10000);
        require("ok".equals(refused.get()), "Thread confinement: " + refused.get());

        // The Lumbridge bronze dagger: on Sigmund's drawers (not walkable), east wall on its tile.
        require(Native950GroundPickup.adjacentOnly(DAGGER_TILE) && !World.isFloorFree(1, DAGGER_TILE.getX(), DAGGER_TILE.getY()), "Dagger tile is walkable?");
        require(Native950GroundPickup.reaches(3212, 3216, 1, DAGGER_TILE), "West neighbour cannot reach the dagger");
        require(!Native950GroundPickup.reaches(3214, 3216, 1, DAGGER_TILE), "East neighbour reaches through the wall");
        require(!Native950GroundPickup.reaches(3211, 3216, 1, DAGGER_TILE), "Two tiles away reaches the dagger");
        require(!Native950GroundPickup.reaches(EGG_B.getX() + 1, EGG_B.getY() - 1, 0, EGG_B), "Walkable egg tile reachable from beside it");
        frames.clear();
        at(new WorldTile(3212, 3216, 1));
        require(frames.count(frames.adds, DAGGER, DAGGER_TILE) == 1, "Dagger not published: " + frames);
        int castlePile = pileSize(CASTLE_REGION);
        take(DAGGER, DAGGER_TILE); tick(4);
        require(f.amount(DAGGER) == 1 && frames.count(frames.dels, DAGGER, DAGGER_TILE) == 1, "Dagger not taken from beside the drawers");
        require(f.player.getX() == 3212 && f.player.getY() == 3216, "Adjacent Take moved the character onto the drawers");
        require(pileSize(CASTLE_REGION) == castlePile - 1, "Castle pile did not lose the dagger");
        f.clear();

        // Leave one egg taken for the live-tick measurement in stage 3.
        at(EGG_A.transform(-1, 0, 0));
        take(EGG, EGG_A); tick(4);
        require(f.amount(EGG) == 1 && Native950WorldSpawns.liveAt(EGG, EGG_A) == null, "Second Take of the respawned egg failed");
        takenAtNanos = System.nanoTime();
        f.clear();
        System.out.println("STAGE 2: publication, Take, refusals, direct respawn cadence, return, confinement and the dagger passed");
    }

    private static void secondViewer() {
        EmbeddedChannel channel = new EmbeddedChannel();
        Player other = Player.createNative950("spawn-viewer", EGG_B.transform(1, -1, 0), channel);
        other.setActive(true); Native950World.installVarpSink(other);
        World.addNative950Player(other, 2); World.updateEntityRegion(other); other.loadMapRegions(); other.setClientHasLoadedMapRegion();
        Frames seen = new Frames();
        Native950GroundItemsView otherView = new Native950GroundItemsView(Thread.currentThread(), seen::accept);
        try {
            seen.base(other); otherView.refresh(other);
            require(seen.count(seen.adds, EGG, EGG_A) == 1 && seen.count(seen.adds, EGG, EGG_B) == 1, "Second viewer does not see the public eggs: " + seen);
            require(otherView.canTake(other, EGG, EGG_A.getX(), EGG_A.getY()), "Second viewer cannot take the public egg");
        } finally {
            World.removeNative950Player(other); channel.finishAndReleaseAll();
        }
    }

    // ------------------------------------------------------------------ stage 3: live ticks

    private static void stage3LiveRespawn(Native950World world) throws Exception {
        // The taken egg must stay gone for RESPAWN_TICKS live ticks (60 s at 600 ms) and then come back
        // through Native950World.worldTick -> Native950WorldSpawns.worldTick, with no duplicate from the
        // re-announcement queued at the end of stage 2.
        Thread.sleep(30000);
        require(!world.execute(() -> Boolean.valueOf(Native950WorldSpawns.liveAt(EGG, EGG_A) != null)).get(10, TimeUnit.SECONDS).booleanValue(),
                "Egg respawned within 30 s of live ticks");
        waitFor(world, () -> Native950WorldSpawns.liveAt(EGG, EGG_A) != null, 120, "Live world ticks never respawned the egg");
        long elapsed = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - takenAtNanos);
        require(elapsed >= 55, "Live respawn came back too early: " + elapsed + " s");
        world.execute(() -> {
            require(count(PEN_REGION, EGG, EGG_A) == 1 && count(PEN_REGION, EGG, EGG_B) == 1 && count(PEN_REGION, EGG, EGG_FRED) == 1,
                    "Live respawn or re-announcement duplicated an egg");
            require(Native950WorldSpawns.seededRegions().contains(PEN_REGION), "Re-announcement forgot the region");
            return null;
        }).get(10, TimeUnit.SECONDS);
        System.out.println("STAGE 3: live world ticks respawned the egg after " + elapsed + " s (" + Native950WorldSpawns.RESPAWN_TICKS
                + " ticks at 600 ms), re-announcement did not duplicate the pile");
    }

    // ------------------------------------------------------------------ stage 4: the natural Cook's Assistant chain

    private static void stage4EggChain() throws Exception {
        f.clear(); f.player.getSkills().setLevelWithoutRefresh(com.rs.game.player.Skills.COOKING, 1);
        require(Native950CooksAssistant.stage(f.player) == 0, "Quest already started");
        // Bucket: the world spawn beside the cow field (wiki: "A bucket may be found near the prized dairy cow").
        at(BUCKET_SPAWN.transform(1, -1, 0));
        take(BUCKET, BUCKET_SPAWN); tick(4);
        require(f.amount(BUCKET) == 1, "Bucket spawn not taken");
        // Milk: a real map dairy cow in the Lumbridge cow field, bucket used on it (encrypted item-on-object).
        WorldObject cow = realObject(PEN_REGION, DAIRY_COW);
        approach(cow);
        f.useObject(BUCKET, f.slot(BUCKET), (1473 << 16) | 5, cow); tick(4);
        require(f.amount(MILK) == 1 && f.amount(BUCKET) == 0, "Real dairy cow did not fill the bucket");
        // Egg: the Groats' pen spawn.
        at(EGG_B.transform(0, -1, 0)); // inside the coop: the egg tile is fenced on its north and east sides
        take(EGG, EGG_B); tick(4);
        require(f.amount(EGG) == 1, "Egg spawn not taken for the quest");
        // Wheat: a real wheat object in the field west of Fred's farm, its second option.
        WorldObject wheat = realObject(MILL_REGION, WHEAT_OBJECT);
        approach(wheat);
        f.object(wheat, 2); tick(4);
        require(f.amount(WHEAT) == 1, "Real wheat did not yield grain");
        // Mill Lane Mill: hopper, controls (real map stations at their pinned tiles).
        WorldObject hopper = station(HOPPER, 3166, 3307, 2), controls = station(CONTROLS, 3165, 3305, 2), bin = station(BIN, 3166, 3306, 0);
        approach(hopper); f.useObject(WHEAT, f.slot(WHEAT), (1473 << 16) | 5, hopper); tick(4);
        require(f.amount(WHEAT) == 0, "Hopper did not take the wheat");
        approach(controls); f.object(controls, 1); tick(4);
        require(Native950QuestIngredients.snapshot(f.player)[1] == 1, "Controls did not grind flour into the bin");
        // Empty pot: the world spawn on the mill's ground-floor table, taken diagonally across the table corner.
        require(Native950GroundPickup.adjacentOnly(POT_TILE) && Native950GroundPickup.reaches(3168, 3309, 0, POT_TILE), "Pot reach rule changed");
        at(new WorldTile(3168, 3308, 0));
        take(POT, POT_TILE); tick(6);
        require(f.amount(POT) == 1, "Empty pot spawn on the mill table not taken");
        require(f.player.getX() == 3168 && f.player.getY() == 3309, "Pot Take did not walk to the one reachable tile");
        // Flour bin (visible full child) fills the pot.
        approach(bin);
        f.object(new WorldObject(FULL_BIN, bin.getType(), bin.getRotation(), bin), 1); tick(4);
        require(f.amount(FLOUR) == 1 && f.amount(POT) == 0, "Flour bin did not fill the pot");
        require(f.amount(MILK) == 1 && f.amount(EGG) == 1 && f.amount(FLOUR) == 1, "Ingredient set incomplete before the Cook");

        // The Cook: a real encrypted Talk-to click through the router's NPC view, then Continue presses.
        NPC cook = NPC.createNative950(Native950CooksAssistant.COOK_NPC, freeBeside(f.player), 1);
        World.addNative950Npc(cook); World.updateEntityRegion(cook); tick(1);
        try {
            Native950NpcView npcView = new Native950NpcView(null, null);
            java.lang.reflect.Field field = Native950Interactions.class.getDeclaredField("npcView");
            field.setAccessible(true); field.set(f.input, npcView);
            int talk = talkOption(cook);
            require(talk > 0 && Native950CooksAssistant.handlesNpc(cook, talk), "Cook's Talk-to option not claimed by the quest");
            // accept the quest
            talkTo(npcView, cook, talk);
            cont(1184); f.response(1188, option(1)); cont(1184); cont(1184); f.nativeButton(1500, 410, -1, -1); cont(1191); // DIALOGUE-UI: the offer is the Quest Overview's Accept Quest
            require(Native950CooksAssistant.stage(f.player) == Native950CooksAssistant.STARTED, "Accept did not start the quest");
            // Holding every ingredient at the accept takes the transcript's "I already have all those ingredients
            // on me!" branch (COINCIDENCE_1..4, the hand-over, FINISH_1..5): Continue presses only, no option list,
            // and the reward page opens in the same conversation.
            require(f.player.getNative950Dialogues().interfaceId() == 1184, "The cook did not answer the accepted quest");
            cont(1184);
            require(f.player.getNative950Dialogues().interfaceId() == 1191, "No 'I already have all those ingredients' line");
            int handovers = 0;
            for (int presses = 0; presses < 20 && !Native950QuestCompletion.isOpen(f.player); presses++) {
                require(f.player.getDialogueManager().hasDialogue(), "Dialogue ended before the completion scroll");
                int page = f.player.getNative950Dialogues().interfaceId();
                require(page == 1184 || page == 1191 || page == 1186, "Unexpected page " + page + " while handing over");
                if (page == 1186) handovers++;
                f.response(page, page == 1186 ? 8 : 15);
            }
            require(handovers >= 1, "No hand-over box was shown");
            require(Native950QuestCompletion.isOpen(f.player), "No completion scroll after handing over milk, flour and egg");
            require(Native950CooksAssistant.stage(f.player) == Native950CooksAssistant.COMPLETE, "Quest not complete");
            require(f.amount(MILK) == 0 && f.amount(EGG) == 0 && f.amount(FLOUR) == 0, "Ingredients not consumed");
            require(f.amount(Native950CooksAssistant.COINS) == 500 && f.amount(Native950CooksAssistant.NOTED_SARDINE) == 3, "Rewards not paid");
            f.nativeButton(859, 44, -1, -1);
        } finally {
            World.removeNative950Npc(cook);
        }
        System.out.println("STAGE 4: Cook's Assistant completed from an empty backpack with every ingredient gathered in the world");
    }

    // ------------------------------------------------------------------ helpers

    // ------------------------------------------------------------------ stage 5: wiki frame, wiki rates, scenery reach

    /**
     * Three things the previous round could not do, each through a real region entry the live world
     * thread drains: (a) the 87 rows the wiki draws on its own Havenhythe canvas are seeded at their
     * corrected tiles and taken with encrypted OPOBJ3 - at baseline every one of them was refused
     * "collision unavailable"; (b) the Varrock wooden shield, the one spawn in this table whose own
     * wiki page publishes a rate ("respawns every 29 seconds"), comes back after {@link #SHIELD_TICKS}
     * ticks and not the engine's 100; (c) a beer glass in the middle of a counter is taken from a tile
     * more than one step away that touches that counter, which the one-step rule refused.
     */
    private static void stage5Frame(Native950World world) throws Exception {
        world.execute(() -> {
            require(Native950WorldSpawns.inWikiFrame(4121, 3414) && !Native950WorldSpawns.inWikiFrame(SAPPHIRE_TILE.getX(), SAPPHIRE_TILE.getY()),
                    "The declared wiki frame no longer covers the Havenhythe canvas");
            require(Native950WorldSpawns.loaded().framed == 87, "Framed row count changed: " + Native950WorldSpawns.loaded().framed);
            require(!Native950WorldSpawns.seededRegions().contains(HAVEN_REGION), "Havenhythe region seeded before the character entered it");
            require(Native950WorldSpawns.rowsFor(HAVEN_REGION).size() == 12, "Havenhythe region rows: " + Native950WorldSpawns.rowsFor(HAVEN_REGION).size());
            at(SAPPHIRE_TILE.transform(-1, 0, 0));
            return null;
        }).get(120, TimeUnit.SECONDS);
        waitFor(world, () -> Native950WorldSpawns.seededRegions().contains(HAVEN_REGION), 30,
                "The live world thread never drained the Havenhythe region the character walked into");
        world.execute(() -> {
            f.clear(); tick(1);
            FloorItem sapphire = Native950WorldSpawns.liveAt(SAPPHIRE, SAPPHIRE_TILE);
            require(sapphire != null && sapphire.isNative950() && !sapphire.hasOwner() && sapphire.isPublicTransferAllowed() && sapphire.getAmount() == 1,
                    "Wendlewick sapphire spawn missing at the corrected tile " + SAPPHIRE_TILE);
            require(!Native950WorldSpawns.seedExclusions().containsKey("collision unavailable"),
                    "Rows are still refused for collision: " + Native950WorldSpawns.seedExclusions());
            frames.clear(); tick(2);
            require(view.canTake(f.player, SAPPHIRE, SAPPHIRE_TILE.getX(), SAPPHIRE_TILE.getY()), "Sapphire not published to the session: " + frames);
            frames.clear();
            take(SAPPHIRE, SAPPHIRE_TILE); tick(4);
            require(f.amount(SAPPHIRE) == 1, "Encrypted Take did not move the Wendlewick sapphire into the backpack");
            require(frames.count(frames.dels, SAPPHIRE, SAPPHIRE_TILE) == 1, "No OBJ_DEL for the taken sapphire: " + frames);
            require(Native950WorldSpawns.liveAt(SAPPHIRE, SAPPHIRE_TILE) == null, "Region pile still holds the taken sapphire");
            // No wiki rate for this spawn, so the engine timer still applies to it.
            require(Native950WorldSpawns.publishedRespawnTicks(SAPPHIRE, SAPPHIRE_TILE) == -1, "A rate was invented for the sapphire");
            long before = Native950WorldSpawns.ticks();
            Native950WorldSpawns.worldTick();
            require(Native950WorldSpawns.respawnDue(SAPPHIRE, SAPPHIRE_TILE) == before + 1 + Native950WorldSpawns.RESPAWN_TICKS,
                    "Sapphire countdown is not the engine timer");
            f.clear();
            at(SHIELD_TILE.transform(-1, 0, 0));
            return null;
        }).get(120, TimeUnit.SECONDS);
        waitFor(world, () -> Native950WorldSpawns.seededRegions().contains(SHIELD_REGION), 30,
                "The live world thread never drained the Varrock wooden-shield region");
        world.execute(() -> {
            tick(1);
            require(Native950WorldSpawns.publishedRespawnTicks(SHIELD, SHIELD_TILE) == SHIELD_TICKS,
                    "The wiki's 29 s wooden-shield rate is not " + SHIELD_TICKS + " ticks");
            require(Native950WorldSpawns.liveAt(SHIELD, SHIELD_TILE) != null, "Varrock wooden-shield spawn missing");
            frames.clear();
            take(SHIELD, SHIELD_TILE); tick(4);
            require(f.amount(SHIELD) == 1, "Encrypted Take did not move the wooden shield into the backpack");
            long before = Native950WorldSpawns.ticks();
            Native950WorldSpawns.worldTick();
            require(Native950WorldSpawns.respawnDue(SHIELD, SHIELD_TILE) == before + 1 + SHIELD_TICKS,
                    "Wooden-shield countdown is not the wiki's 29 s: " + Native950WorldSpawns.respawnDue(SHIELD, SHIELD_TILE));
            for (int i = 0; i < SHIELD_TICKS - 1; i++) Native950WorldSpawns.worldTick();
            require(Native950WorldSpawns.liveAt(SHIELD, SHIELD_TILE) == null, "Wooden shield came back before the wiki's 29 s");
            Native950WorldSpawns.worldTick();
            require(Native950WorldSpawns.liveAt(SHIELD, SHIELD_TILE) != null, "Wooden shield did not come back on the " + SHIELD_TICKS + "th tick");
            f.clear();
            at(new WorldTile(BEER_TILE.getX() - 2, BEER_TILE.getY(), 0));
            return null;
        }).get(120, TimeUnit.SECONDS);
        waitFor(world, () -> Native950WorldSpawns.seededRegions().contains(BEER_REGION), 30,
                "The live world thread never drained the beer-glass region");
        world.execute(() -> {
            tick(1);
            WorldObject counter = Native950GroundPickup.standsOn(BEER_TILE);
            require(counter != null && counter.getDefinitions() != null, "No scenery found under the counter beer glass");
            WorldTile stand = null;
            for (int dx = -4; dx <= 4 && stand == null; dx++) for (int dy = -4; dy <= 4 && stand == null; dy++) {
                if (Math.abs(dx) <= 1 && Math.abs(dy) <= 1) continue; // beyond the one-step rule on purpose
                int nx = BEER_TILE.getX() + dx, ny = BEER_TILE.getY() + dy;
                if (World.getMask(0, nx, ny) != -1 && World.isFloorFree(0, nx, ny) && Native950GroundPickup.reaches(nx, ny, 0, BEER_TILE))
                    stand = new WorldTile(nx, ny, 0);
            }
            require(stand != null, "No tile beyond one step reaches the beer glass on " + counter.getDefinitions().getName());
            require(!Native950GroundPickup.reaches(BEER_TILE.getX(), BEER_TILE.getY() + 4, 0, BEER_TILE), "A tile not touching the counter reaches it");
            at(stand); tick(1);
            require(Native950WorldSpawns.liveAt(BEER_GLASS, BEER_TILE) != null, "Beer glass spawn missing");
            take(BEER_GLASS, BEER_TILE); tick(6);
            require(f.amount(BEER_GLASS) == 1, "Encrypted Take from the far side of the counter did not take the beer glass");
            require(!(f.player.getX() == BEER_TILE.getX() && f.player.getY() == BEER_TILE.getY()), "The character stood on the counter");
            require(Native950WorldSpawns.liveAt(BEER_GLASS, BEER_TILE) == null, "Region pile still holds the taken beer glass");
            System.out.println("STAGE 5: the wiki's Havenhythe canvas rows seeded at their corrected tiles (region " + HAVEN_REGION
                    + ", 12 rows) and taken; the wooden shield respawned after the wiki's " + SHIELD_TICKS
                    + " ticks; the beer glass taken from " + stand + ", " + Math.max(Math.abs(stand.getX() - BEER_TILE.getX()),
                    Math.abs(stand.getY() - BEER_TILE.getY())) + " tiles away across " + counter.getDefinitions().getName());
            return null;
        }).get(120, TimeUnit.SECONDS);
    }

    /** The character's tick plus the session's post-movement ground publication. */
    private static void tick(int count) {
        for (int i = 0; i < count; i++) { f.run(1); frames.base(f.player); view.refresh(f.player); f.drain(); }
    }

    /** Relocates the character the way a teleport does, with the session's rebuild bookkeeping for the ground view. */
    private static void at(WorldTile tile) {
        f.input.walking(); f.player.getActionManager().forceStop(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        view.beforeRebuild();
        f.player.setLocation(tile); World.updateEntityRegion(f.player); f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion(); f.player.resetMasks();
        frames.base(f.player);
        tick(3);
    }

    /** Encrypted OPOBJ3 ("Take") exactly as the 950 client sends it. */
    private static void take(int itemId, WorldTile tile) {
        ByteBuf b = Unpooled.buffer(9);
        b.writeByte((22 + f.clientCipher.getAsInt()) & 255); b.writeByte(128); b.writeShort(tile.getX()); b.writeShort(tile.getY()); b.writeMedium(itemId);
        f.send(b);
    }

    /** Encrypted OPNPCn ("Talk to") for the option the cache gives the Cook, then the router's approach ticks. */
    private static void talkTo(Native950NpcView npcView, NPC cook, int option) {
        int[] opcodes = {60, 92, 27, 107, 13, 36};
        npcView.synchronize(f.player, f.channel, 15, true); f.drain();
        ByteBuf b = Unpooled.buffer(4);
        b.writeByte((opcodes[option - 1] + f.clientCipher.getAsInt()) & 255); b.writeByte(0); b.writeByte(cook.getIndex() >>> 8); b.writeByte(cook.getIndex() + 128);
        f.send(b); tick(3);
        require(f.player.getDialogueManager().hasDialogue(), "The Cook did not open a dialogue from the encrypted click");
    }

    private static void cont(int expected) {
        int open = f.player.getNative950Dialogues().interfaceId();
        require(open == expected, "Expected dialogue page " + expected + " but " + open + " is open");
        f.response(expected, expected == 1186 ? 8 : 15);
    }

    private static int option(int index) { return 8 + 5 * (index - 1); }

    private static int talkOption(NPC cook) {
        for (int option = 1; option <= 5; option++) {
            String menu;
            try { menu = cook.getNative950MenuOption(option); } catch (RuntimeException absent) { continue; }
            if (menu != null && menu.trim().equalsIgnoreCase("Talk to")) return option;
        }
        return -1;
    }

    private static WorldTile freeBeside(Player player) {
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            WorldTile t = player.transform(d[0], d[1], 0);
            if (World.canMoveNPC(t, 1)) return t;
        }
        throw new AssertionError("No free tile beside the character for the Cook");
    }

    /** A real map object of this id somewhere in the region (floor slot), never a spawned copy. */
    private static WorldObject realObject(int regionId, int id) {
        World.getRegion(regionId, true);
        int bx = (regionId >> 8) << 6, by = (regionId & 255) << 6;
        for (int x = bx; x < bx + 64; x++) for (int y = by; y < by + 64; y++) {
            WorldObject o = World.getObjectWithSlot(new WorldTile(x, y, 0), Region.OBJECT_SLOT_FLOOR);
            if (o != null && o.getId() == id) return o;
        }
        throw new AssertionError("Real map object " + id + " absent from region " + regionId);
    }

    private static WorldObject station(int id, int x, int y, int plane) {
        WorldTile tile = new WorldTile(x, y, plane); World.getRegion(tile.getRegionId(), true);
        WorldObject object = World.getObjectWithSlot(tile, Region.OBJECT_SLOT_FLOOR);
        require(object != null && object.getId() == id, "Real map station changed: " + id);
        return object;
    }

    private static void approach(WorldObject object) {
        for (int radius = 1; radius <= 5; radius++) for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) {
            int x = object.getX() + dx, y = object.getY() + dy;
            if (!World.isFloorFree(object.getPlane(), x, y)) continue;
            if (RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x, y, object.getPlane(), 1, new ObjectStrategy(object), false) != 0
                    || RouteFinder.lastIsAlternative()) continue;
            at(new WorldTile(x, y, object.getPlane()));
            return;
        }
        throw new AssertionError("No approach tile for " + object);
    }

    private static boolean pileHolds(WorldTile tile, FloorItem item) {
        for (FloorItem candidate : World.getRegion(tile.getRegionId()).getGroundItemsSafe()) if (candidate == item) return true;
        return false;
    }

    private static int pileSize(int regionId) {
        List<FloorItem> pile = World.getRegion(regionId).getGroundItems();
        return pile == null ? 0 : pile.size();
    }

    private static int count(int regionId, int itemId, WorldTile tile) {
        int count = 0;
        for (FloorItem item : World.getRegion(regionId).getGroundItemsSafe())
            if (item.getId() == itemId && item.getTile().matches(tile) && item.getTile().getPlane() == tile.getPlane()) count++;
        return count;
    }

    private static void waitFor(Native950World world, BooleanSupplier onWorldThread, int seconds, String message) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (true) {
            if (world.execute(() -> Boolean.valueOf(onWorldThread.getAsBoolean())).get(10, TimeUnit.SECONDS).booleanValue()) return;
            if (System.nanoTime() >= deadline) throw new AssertionError(message);
            Thread.sleep(100);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    /** Decoded ground frames: zone selection then OBJ_ADD/OBJ_DEL resolved to absolute tiles. */
    static final class Frames {
        final List<int[]> adds = new ArrayList<int[]>(), dels = new ArrayList<int[]>(); // {id, x, y, plane, amount}
        private int zoneX, zoneY, zonePlane, baseX, baseY;
        void base(Player player) {
            WorldTile loaded = player.getLastLoadedMapRegionTile();
            baseX = (loaded.getChunkX() - (Native950Packets.SCENE_SIZE >> 4)) << 3;
            baseY = (loaded.getChunkY() - (Native950Packets.SCENE_SIZE >> 4)) << 3;
        }
        void accept(Native950Packets.Packet packet) {
            byte[] d = packet.payload();
            if (packet.type() == ServerPacket.UPDATE_ZONE_PARTIAL_FOLLOWS) { zoneY = d[0]; zoneX = -d[1]; zonePlane = (d[2] & 255) - 128; }
            else if (packet.type() == ServerPacket.OBJ_ADD) {
                int id = (d[0] & 255) | ((d[1] & 255) << 8) | ((d[2] & 255) << 16), offset = (128 - d[3]) & 255;
                adds.add(new int[]{id, baseX + zoneX * 8 + (offset >> 4), baseY + zoneY * 8 + (offset & 15), zonePlane, ((d[4] & 255) << 8) | (d[5] & 255)});
            } else if (packet.type() == ServerPacket.OBJ_DEL) {
                int offset = (128 - d[0]) & 255, id = (d[1] & 255) | ((d[2] & 255) << 8) | ((d[3] & 255) << 16);
                dels.add(new int[]{id, baseX + zoneX * 8 + (offset >> 4), baseY + zoneY * 8 + (offset & 15), zonePlane, 0});
            }
        }
        int count(List<int[]> list, int id, WorldTile tile) {
            int count = 0;
            for (int[] e : list) if (e[0] == id && e[1] == tile.getX() && e[2] == tile.getY() && e[3] == tile.getPlane()) count++;
            return count;
        }
        int amount(int id, WorldTile tile) {
            for (int[] e : adds) if (e[0] == id && e[1] == tile.getX() && e[2] == tile.getY() && e[3] == tile.getPlane()) return e[4];
            return -1;
        }
        void clear() { adds.clear(); dels.clear(); }
        @Override public String toString() {
            StringBuilder s = new StringBuilder("adds[");
            for (int[] e : adds) s.append(e[0]).append('@').append(e[1]).append(',').append(e[2]).append(',').append(e[3]).append('x').append(e[4]).append(' ');
            s.append("] dels[");
            for (int[] e : dels) s.append(e[0]).append('@').append(e[1]).append(',').append(e[2]).append(',').append(e[3]).append(' ');
            return s.append(']').toString();
        }
    }
}
