package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * r6/worldnav regression acceptance. Every scenario is driven the way the real client drives it:
 * an encrypted object click (opcodes 34/48/24/41/73) or item-on-object packet through
 * {@code Native950Interactions}, encrypted dialogue replies (opcode 101), and real engine ticks; the
 * assertions read only the player's position, plane, inventory, experience, the open chatbox
 * interface and the world's object slots. It deliberately touches no class this stream adds, so the
 * SAME source compiles and runs against baseline 029136b, where every scenario below fails.
 *
 * <p>Scenarios run independently: a failure is recorded and the next scenario still runs, so a
 * baseline run lists every defect at once. Exit status 1 when anything failed.
 */
public final class Native950WorldnavAcceptance {
    private static final List<String> failures = new ArrayList<String>();
    private static int checks, inputs;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                scenario("Mill Lane Mill ladder Climb top/bottom", () -> millLadder(f));
                scenario("underground Climb-up without a partner is refused", () -> undergroundVoid(f));
                scenario("Lumbridge farm stile", () -> stile(f));
                scenario("Grand Exchange underwall tunnel", () -> tunnel(f));
                scenario("Wilderness wall with warning", () -> wildernessWall(f));
                scenario("fairy ring DIS and an invalid code", () -> fairyRings(f));
                scenario("Grand Exchange spirit tree", () -> spiritTree(f));
                scenario("prized dairy cow", () -> prizedCow(f));
                scenario("Cooks' Guild linked mill", () -> cooksGuildMill(f));
                scenario("flax, potato and cabbage pickables", () -> pickables(f));
                scenario("monastery cabbage drawn from its shell", () -> monasteryCabbage(f));
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.out.println((failures.isEmpty() ? "PASS" : "FAIL") + ": worldnav " + checks + " checks, " + inputs + " encrypted inputs, "
                + failures.size() + " failed");
        for (String failure : failures) System.out.println("FAILED: " + failure);
        if (!failures.isEmpty()) System.exit(1);
    }

    interface Body { void run() throws Exception; }

    private static void scenario(String name, Body body) {
        int before = failures.size();
        try { body.run(); }
        catch (Throwable t) { failures.add(name + ": " + t); }
        System.out.println((failures.size() == before ? "PASS: " : "FAIL: ") + name);
    }

    private static void check(boolean condition, String what) {
        checks++;
        if (!condition) throw new AssertionError(what);
    }

    // ------------------------------------------------------------------ helpers

    private static WorldObject placed(int id, int x, int y, int plane) {
        Region region = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) {
            WorldObject o = region.getObjectWithSlot(plane, x & 63, y & 63, slot);
            if (o != null && o.getId() == id) return o;
        }
        throw new AssertionError("map object " + id + " is not placed at " + x + "," + y + "," + plane);
    }

    /** Stand the player on an exact tile, loaded and settled, as a teleport would leave them. */
    private static void standAt(Native950ProductionUiAcceptance.Fixture f, int x, int y, int plane) {
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        f.player.getDialogueManager().finishDialogue(); f.player.getActionManager().forceStop();
        f.player.setLocation(new WorldTile(x, y, plane));
        World.updateEntityRegion(f.player); f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion();
        f.player.resetMasks(); ticks(f, 2);
    }

    /** Stand on a free tile beside the object with a zero-length route to it. */
    private static void besides(Native950ProductionUiAcceptance.Fixture f, WorldObject object) {
        for (int radius = 1; radius <= 3; radius++) for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) {
            int x = object.getX() + dx, y = object.getY() + dy;
            if (!World.isFloorFree(object.getPlane(), x, y)) continue;
            if (RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x, y, object.getPlane(), 1, new ObjectStrategy(object), false) != 0
                    || RouteFinder.lastIsAlternative()) continue;
            standAt(f, x, y, object.getPlane()); return;
        }
        throw new AssertionError("no approach tile beside " + object);
    }

    /**
     * One real engine tick as the world loop runs it: the world task queue (which carries
     * {@code useStairs} movement and scheduled respawns) and then the player's own tick.
     */
    private static void ticks(Native950ProductionUiAcceptance.Fixture f, int count) {
        for (int i = 0; i < count; i++) { com.rs.game.tasks.WorldTasksManager.processTasks(); f.run(1); }
    }

    /**
     * {@code Player.lock(ticks)} is wall-clock (ticks x 600 ms), and this fixture runs ticks far faster
     * than 600 ms, so a timed lock (a ladder's two ticks) is waited out in real time rather than
     * cleared by hand; a permanent lock would fail the wait.
     */
    private static void waitLock(Native950ProductionUiAcceptance.Fixture f) throws InterruptedException {
        long end = System.currentTimeMillis() + 3000;
        while (f.player.isLocked() && System.currentTimeMillis() < end) Thread.sleep(50);
        check(!f.player.isLocked(), "the player stayed locked");
    }

    private static void click(Native950ProductionUiAcceptance.Fixture f, WorldObject object, int option, int count) {
        inputs++; f.object(object, option); ticks(f, count);
    }

    private static void reply(Native950ProductionUiAcceptance.Fixture f, int face, int component) {
        inputs++; f.response(face, component); ticks(f, 1);
    }

    /** DIALOGUE-UI: a row's Teleport button on the Spirit Trees map (1145, rows of enum 8839). */
    private static void mapRow(Native950ProductionUiAcceptance.Fixture f, int row) {
        inputs++; f.nativeButton(1145, Native950SpiritTreeRooterUi.COMPONENTS[row], -1, -1); ticks(f, 1);
    }

    private static int option(int id, String name) {
        String[] options = ObjectDefinitions.getObjectDefinitions(id).options;
        for (int i = 0; i < options.length; i++) if (name.equalsIgnoreCase(options[i])) return i + 1;
        throw new AssertionError(id + " has no option " + name);
    }

    private static int openInterface(Native950ProductionUiAcceptance.Fixture f) { return f.player.getNative950Dialogues().interfaceId(); }

    private static boolean at(Native950ProductionUiAcceptance.Fixture f, int x, int y, int plane) {
        return f.player.getX() == x && f.player.getY() == y && f.player.getPlane() == plane;
    }

    private static String where(Native950ProductionUiAcceptance.Fixture f) {
        return f.player.getX() + "," + f.player.getY() + "," + f.player.getPlane();
    }

    // ------------------------------------------------------------------ scenarios

    /** RS3 wiki Mill Lane Mill: three floors, hopper and controls on the top one. */
    private static void millLadder(Native950ProductionUiAcceptance.Fixture f) throws InterruptedException {
        WorldObject bottom = placed(36795, 3164, 3307, 0);
        standAt(f, 3165, 3307, 0);
        click(f, bottom, option(36795, "Climb top"), 6);
        check(at(f, 3165, 3307, 2), "Climb top from the mill's ground floor did not land beside the hopper on plane 2 (at " + where(f) + ")");
        WorldObject hopper = placed(70034, 3166, 3307, 2);
        check(Math.abs(f.player.getX() - hopper.getX()) <= 1 && Math.abs(f.player.getY() - hopper.getY()) <= 1, "not beside the hopper");
        waitLock(f);
        WorldObject top = placed(36797, 3164, 3307, 2);
        click(f, top, option(36797, "Climb bottom"), 6);
        check(at(f, 3165, 3307, 0), "Climb bottom from the top floor did not return to the ground floor (at " + where(f) + ")");
    }

    /**
     * Port Sarim rat-pit ladder 32015 (Climb-up) has nothing on plane 1 anywhere near it, and the
     * Dwarven Mine rope 45077 (bare Climb) likewise: neither may drop the player on the dungeon's
     * plane 1. Keldagrim's stairs 6085, whose other end is on plane 1 one tile away, still climb.
     */
    private static void undergroundVoid(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject ladder = placed(32015, 2962, 9651, 0);
        besides(f, ladder);
        WorldTile before = new WorldTile(f.player);
        click(f, ladder, option(32015, "Climb-up"), 6);
        check(f.player.getPlane() == 0 && f.player.matches(before), "the rat-pit ladder dropped the player into the void (at " + where(f) + ")");
        WorldObject rope = placed(45077, 3012, 9831, 0);
        besides(f, rope);
        click(f, rope, option(45077, "Climb"), 3);
        if (openInterface(f) == 1188) reply(f, 1188, 8); // "Climb up"
        ticks(f, 4);
        check(f.player.getPlane() == 0, "the Dwarven Mine rope's Climb up dropped the player on plane 1 (at " + where(f) + ")");
        WorldObject stairs = placed(6085, 2834, 10224, 0);
        besides(f, stairs);
        click(f, stairs, option(6085, "Climb up"), 6);
        check(f.player.getPlane() == 1, "Keldagrim stairs with a partner on plane 1 no longer climb (at " + where(f) + ")");
    }

    /** RS3 wiki Stile (Fred's farm): Agility 1, 2 experience; the 950 map places 112215 at 3199,3286. */
    private static void stile(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject stile = placed(112215, 3199, 3286, 0);
        standAt(f, 3199, 3285, 0);
        double xp = f.xp(Skills.AGILITY);
        click(f, stile, 1, 6);
        check(at(f, 3199, 3288, 0), "climbing over the Fred's farm stile did not cross it (at " + where(f) + ")");
        check(f.xp(Skills.AGILITY) > xp, "crossing the stile gave no Agility experience");
        click(f, stile, 1, 6);
        check(at(f, 3199, 3285, 0), "climbing back over the stile did not return (at " + where(f) + ")");
        // From three tiles away the router walks the player to their own side first, then crosses.
        standAt(f, 3199, 3282, 0);
        click(f, stile, 1, 12);
        check(at(f, 3199, 3288, 0), "a distant click did not walk to the stile and cross it (at " + where(f) + ")");
    }

    /** RS3 wiki Underwall tunnel (Grand Exchange): Agility 21, no experience. */
    private static void tunnel(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject west = placed(9311, 3139, 3516, 0);
        standAt(f, 3138, 3516, 0);
        f.level(Skills.AGILITY, 20); ticks(f, 1);
        click(f, west, 1, 10);
        check(at(f, 3138, 3516, 0), "the tunnel let an Agility-20 player through");
        f.level(Skills.AGILITY, 21); ticks(f, 1);
        double xp = f.xp(Skills.AGILITY);
        click(f, west, 1, 10);
        check(at(f, 3144, 3514, 0), "the tunnel did not take an Agility-21 player to the Grand Exchange side (at " + where(f) + ")");
        check(f.xp(Skills.AGILITY) == xp, "the tunnel paid experience the wiki does not give");
        WorldObject east = placed(9312, 3143, 3514, 0);
        click(f, east, 1, 10);
        check(at(f, 3138, 3516, 0), "the tunnel back did not return (at " + where(f) + ")");
    }

    /** RS3 wiki Wilderness wall: crossing north presents the warning; the 950 cache's interface 382 text. */
    private static void wildernessWall(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject wall = placed(65079, 3090, 3521, 0);
        standAt(f, 3090, 3520, 0);
        click(f, wall, 1, 3);
        check(openInterface(f) == 1186, "crossing north did not open the warning (open interface " + openInterface(f) + ")");
        check(at(f, 3090, 3520, 0), "the wall was crossed before the warning was answered");
        reply(f, 1186, 8);
        check(openInterface(f) == 1186, "the warning's second page did not open");
        reply(f, 1186, 8);
        check(openInterface(f) == 1188, "the Enter/Don't Enter choice did not open");
        reply(f, 1188, 13); // Don't Enter
        ticks(f, 4);
        check(at(f, 3090, 3520, 0), "Don't Enter crossed the wall");
        // Walking away while the warning is open abandons it; a late "Enter Wilderness" crosses nothing.
        click(f, wall, 1, 3); reply(f, 1186, 8); reply(f, 1186, 8);
        f.input.walking(); f.player.setLocation(new WorldTile(3089, 3520, 0)); World.updateEntityRegion(f.player); ticks(f, 1);
        reply(f, 1188, 8);
        ticks(f, 4);
        check(at(f, 3089, 3520, 0), "a stale warning reply crossed the wall (at " + where(f) + ")");
        standAt(f, 3090, 3520, 0);
        click(f, wall, 1, 3); reply(f, 1186, 8); reply(f, 1186, 8); reply(f, 1188, 8); // Enter Wilderness
        ticks(f, 5);
        check(at(f, 3090, 3523, 0), "Enter Wilderness did not cross the wall (at " + where(f) + ")");
        click(f, wall, 1, 6);
        check(at(f, 3090, 3520, 0), "crossing back south did not return without a prompt (at " + where(f) + ")");
    }

    /** RS3 wiki Fairy ring: DIS at the Wizards' Tower; an invalid code lands a few squares from the Zanaris ring. */
    private static void fairyRings(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject hub = placed(12128, 2412, 4434, 0);
        standAt(f, 2412, 4433, 0);
        click(f, hub, 1, 3);
        check(openInterface(f) == 1188, "the Zanaris ring did not open the code choice");
        reply(f, 1188, 8 + 5 * 3); reply(f, 1188, 8 + 5 * 0); reply(f, 1188, 8 + 5 * 3); // D I S
        ticks(f, 3);
        check(at(f, 3092, 3136, 0), "code DIS did not reach the Wizards' Tower ring (at " + where(f) + ")");
        standAt(f, 2412, 4433, 0);
        click(f, hub, 1, 3);
        reply(f, 1188, 8 + 5 * 1); reply(f, 1188, 8 + 5 * 1); reply(f, 1188, 8 + 5 * 1); // B J Q: no ring
        ticks(f, 3);
        check(!at(f, 2412, 4433, 0) && Math.abs(f.player.getX() - 2412) <= 4 && Math.abs(f.player.getY() - 4434) <= 4 && f.player.getPlane() == 0,
                "an invalid code did not land a few squares from the Zanaris ring (at " + where(f) + ")");
    }

    /** RS3 wiki Spirit tree: Grand Exchange (1317 at 3186,3509) to Tree Gnome Stronghold (2462,3444). */
    private static void spiritTree(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject tree = placed(1317, 3186, 3509, 0);
        standAt(f, 3185, 3508, 0);
        click(f, tree, 2, 3);
        // DIALOGUE-UI: Teleport opens the retail Spirit Trees map (1145), not a chat list.
        check(Native950SpiritTreeMapUi.isOpen(f.player) && openInterface(f) != 1188, "Teleport did not open the Spirit Trees map (chat shows " + openInterface(f) + ")");
        mapRow(f, 1); // Tree Gnome Stronghold
        ticks(f, 3);
        check(at(f, 2462, 3444, 0), "the Grand Exchange spirit tree did not teleport to the Gnome Stronghold (at " + where(f) + ")");
        standAt(f, 3185, 3508, 0);
        click(f, tree, 2, 3);
        check(Native950SpiritTreeMapUi.isOpen(f.player), "the second Teleport click did not open the Spirit Trees map");
        WorldTile beside = new WorldTile(f.player);
        World.removeObject(tree);
        try { mapRow(f, 1); ticks(f, 3); check(f.player.matches(beside), "a removed spirit tree still teleported (at " + where(f) + ")"); }
        finally { World.spawnObject(tree); }
        WorldObject stronghold = placed(68973, 2460, 3447, 0);
        besides(f, stronghold);
        click(f, stronghold, 1, 3);
        check(openInterface(f) == 1186, "Talk to did not greet");
        reply(f, 1186, 8);
        check(openInterface(f) == 1188, "Talk to offered no Travel choice");
        reply(f, 1188, 8); // Travel.
        reply(f, 1186, 8);
        check(Native950SpiritTreeMapUi.isOpen(f.player) && !f.player.getDialogueManager().hasDialogue(), "Travel did not open the Spirit Trees map");
        mapRow(f, 0); // Tree Gnome Village
        ticks(f, 3);
        check(at(f, 2542, 3169, 0), "Talk to / Travel did not reach Tree Gnome Village (at " + where(f) + ")");
    }

    /** RS3 wiki Prized dairy cow: "She can be milked with a bucket to obtain a bucket of milk". */
    private static void prizedCow(Native950ProductionUiAcceptance.Fixture f) {
        f.clear();
        WorldObject cow = placed(137437, 3263, 3277, 0);
        besides(f, cow);
        f.give(1925, 1); ticks(f, 1);
        click(f, cow, 1, 4);
        check(f.amount(1927) == 1 && f.amount(1925) == 0, "milking the prized dairy cow did not exchange the bucket");
    }

    /** RS3 wiki Flour bin: all bins are linked; the Cooks' Guild mill fills the same varp-3193 bin. */
    private static void cooksGuildMill(Native950ProductionUiAcceptance.Fixture f) {
        f.clear();
        f.give(1947, 1); f.give(1931, 1); ticks(f, 1);
        WorldObject hopper = placed(24071, 3142, 3452, 2), controls = placed(24072, 3141, 3453, 2), bin = placed(954, 3140, 3449, 0);
        int before = f.player.getVarsManager().getValue(3193);
        besides(f, hopper);
        inputs++; f.useObject(1947, f.slot(1947), (1473 << 16) | 5, hopper); ticks(f, 4);
        check(f.amount(1947) == 0, "the Cooks' Guild hopper did not take the wheat");
        besides(f, controls);
        click(f, controls, 1, 4);
        check(f.player.getVarsManager().getValue(3193) == before + 1, "the Cooks' Guild controls did not grind flour into the linked bin");
        besides(f, bin);
        WorldObject visible = new WorldObject(24070, bin.getType(), bin.getRotation(), bin);
        click(f, visible, 1, 4);
        check(f.amount(1933) == 1 && f.amount(1931) == 0, "the Cooks' Guild flour bin did not fill the pot");
    }

    /** RS3 wiki Flax (scenery): 1 flax and 1 Farming XP; Potato (scenery): the plant is gone for 30 s. */
    private static void pickables(Native950ProductionUiAcceptance.Fixture f) {
        f.clear();
        WorldObject flax = placed(2646, 2741, 3451, 0);
        besides(f, flax);
        f.give(1925, 28); ticks(f, 1);
        click(f, flax, option(2646, "Pick"), 4);
        check(f.amount(1779) == 0 && f.amount(1925) == 28, "a full backpack picked flax");
        f.clear(); besides(f, flax);
        double xp = f.xp(Skills.FARMING);
        click(f, flax, option(2646, "Pick"), 4);
        check(f.amount(1779) == 1, "picking flax did not give 1 flax");
        check(f.xp(Skills.FARMING) > xp, "picking flax gave no Farming experience");
        f.clear();
        WorldObject potato = placed(312, 3143, 3278, 0);
        besides(f, potato);
        xp = f.xp(Skills.FARMING);
        // The fixture has no Native950Session, so its object view is created here exactly as the
        // session creates it, and refreshed as the session does after each tick.
        Native950ObjectsView view = new Native950ObjectsView(Thread.currentThread(), packet -> f.channel.write(packet));
        view.refresh(f.player); f.drain();
        int removals = f.count(ServerPacket.LOC_DEL);
        click(f, potato, option(312, "Pick"), 4);
        check(f.amount(1942) == 1, "picking a potato did not give a raw potato");
        check(f.xp(Skills.FARMING) == xp, "picking a potato gave experience the wiki does not publish");
        Region region = World.getRegion(potato.getRegionId());
        check(region.getObjectWithType(0, potato.getXInRegion(), potato.getYInRegion(), potato.getType()) == null, "the picked potato plant did not disappear");
        view.refresh(f.player); f.drain();
        check(f.count(ServerPacket.LOC_DEL) > removals, "the potato plant's removal never reached the encrypted client stream (LOC_DEL)");
        ticks(f, 55);
        WorldObject back = region.getObjectWithType(0, potato.getXInRegion(), potato.getYInRegion(), potato.getType());
        check(back != null && back.getId() == 312, "the potato plant did not return after 30 seconds");
        f.clear();
        WorldObject cabbage = placed(1161, 3066, 3287, 0);
        besides(f, cabbage);
        click(f, cabbage, option(1161, "Pick"), 4);
        check(f.amount(1965) == 1, "picking a cabbage did not give a cabbage");
    }

    /** Edgeville Monastery stores a shell; the client clicks the cabbage that shell draws. */
    private static void monasteryCabbage(Native950ProductionUiAcceptance.Fixture f) {
        f.clear();
        WorldObject shell = placed(86688, 3050, 3505, 0);
        besides(f, shell);
        WorldObject drawn = new WorldObject(86681, shell.getType(), shell.getRotation(), shell.getX(), shell.getY(), shell.getPlane());
        click(f, drawn, option(86681, "Pick"), 4);
        check(f.amount(1965) == 1, "picking the monastery cabbage did not give a cabbage");
        check(World.getRegion(shell.getRegionId()).getObjectWithType(shell.getPlane(), shell.getXInRegion(), shell.getYInRegion(), shell.getType()) == null,
                "the picked monastery cabbage did not disappear");
    }
}
