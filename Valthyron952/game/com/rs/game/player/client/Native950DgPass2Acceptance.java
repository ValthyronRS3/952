package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Dungeoneering pass 2 (big8p2): real native sessions, real encrypted client input, real world ticks, pinned RNG.
 * Covers the Daemonheim spellbook (client var 1725, the six spell rows of the magic book), gatestones, the group
 * gatestone and its start-room portal, gatestones on death and on leaving, themed start-room exits, the key bag without
 * a backpack slot, the full drop table, the party boss-loot receiver and the warped gorajan discount.
 */
public final class Native950DgPass2Acceptance {
    static int checks;
    static void check(boolean v, String label) { if (!v) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Player p, int n) { Native950DgBossAcceptance.safe(p, n); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty("native950.dungeoneering.seed", args.length > 1 ? args[1] : "20260928");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-dg-pass2-acceptance-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950DgPass2Acceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static Native950BossSeamAcceptance.Client a, b;

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        a = new Native950BossSeamAcceptance.Client(w, "dg-p2-a", 1, new int[]{71, 73, 79, 83}, Native950Dungeoneering.outside(), content, store, bank);
        b = new Native950BossSeamAcceptance.Client(w, "dg-p2-b", 2, new int[]{89, 97, 101, 103}, Native950Dungeoneering.outside(), content, store, bank);
        try {
            for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) {
                for (int sk = 0; sk < 25; sk++) Native950KingBlackDragonAcceptance.level(c.player, sk, 99);
                Native950KingBlackDragonAcceptance.level(c.player, Skills.DUNGEONEERING, 99);
                Native950KingBlackDragonAcceptance.level(c.player, Skills.INVENTION, 99);
                // Fixture prerequisite for foreign-modal cancellation tests.
                Native950InventionTutorial.set(c.player,Native950InventionTutorial.DONE);
                c.player.getCombatDefinitions().setAutoRetaliate(false);
                // server-side fixture: the ribbon's magic book is mounted as on a real login
                Native950Abilities.attach(c.player); c.player.getInterfaceManager().registerNativeOpen(1430, 1477, 71);
                Native950Abilities.bootstrap(c.player); Native950PowersUi.bootstrap(c.player); c.drain();
                // fixture: floors 1-12 completed, so high complexity and the Abandoned floors are selectable
                for (int f = 1; f <= 12; f++) Native950Dungeoneering.progress(c.player).complete(f, 99);
            }
            Native950DgPuzzleSolvers.checker = Native950DgPass2Acceptance::check;
            String only = System.getProperty("dg.only", "");
            if (only.equals("construction")) Native950DgConstructionAcceptance.run(w,a,b);
            if (only.equals("hunter")) Native950DgHunterAcceptance.run(w,a,b);
            if (only.equals("ringcombat")) Native950DgRingCombatAcceptance.run(w,a,b);
            if (only.equals("warpbane")) Native950WarpbaneFloorAcceptance.run(w,a,b); // NECROFEATURES
            if (only.equals("crafting")) Native950DgCraftingAcceptance.run(w,a,b);
            if (only.equals("fletching")) Native950DgFletchingAcceptance.run(w,a,b);
            if (only.equals("runecraft")) Native950DgRunecraftingAcceptance.run(w,a,b);
            if (only.equals("tasks")) Native950DgTasksAcceptance.run(w,a,b);
            if (only.equals("achievement-production")) Native950AchievementDgProductionAcceptance.run(a);
            if (only.equals("achievement-speeds")) Native950AchievementDgSpeedAcceptance.run(w,a,b);
            if (only.contains("remaster")) Native950DgPuzzleRemasterAcceptance.requirements(w, a, b);
            if (only.contains("fishingguard")) Native950DgFishingRemasterAcceptance.party(w,a,b);
            if (only.isEmpty() || only.contains("drops")) drops();
            if (only.isEmpty() || only.contains("spell")) spellbook(w);
            if (only.isEmpty() || only.contains("exit")) themedExit(w);
            if (only.isEmpty() || only.contains("stones")) partyStones(w);
            if (only.isEmpty() || only.contains("screens")) partyScreens(w);
            if (only.isEmpty() || only.contains("puzzles")) puzzles(w);
            if (only.isEmpty() || only.contains("discount")) rewardsDiscount();
            if (only.isEmpty() || only.contains("smuggler")) smugglerShop(w);
            if (only.isEmpty() || only.contains("start")) startItems(w);
            check(Native950BossHooks.failures().isEmpty(), "no boss hook failures " + Native950BossHooks.failures());
            check(Native950DgFloor.LIVE.isEmpty(), "no generated floor outlives its party");
            a.healthy("DG pass 2 route"); b.healthy("DG pass 2 party");
        } finally {
            if (!a.released) { w.releaseForTest(a.session); a.released = true; }
            if (!b.released) { w.releaseForTest(b.session); b.released = true; }
        }
    }

    // ------------------------------------------------------------------ helpers
    static Native950DgFloor floor(Player p) { return Native950DgFloorAcceptance.floor(p); }
    /** Last value the session sent for a client var (CLIENT_SETVARC_SMALL / LARGE), or null. */
    static Integer varc(Native950BossSeamAcceptance.Client c, int id) {
        c.drain();
        Integer value = null;
        for (Native950BossSeamAcceptance.Frame f : c.frames) {
            if (f.kind == ServerPacket.CLIENT_SETVARC_SMALL && f.body.length == 3 && ((f.body[0] & 255) | (f.body[1] & 255) << 8) == id)
                value = (128 - (f.body[2] & 255)) & 255;
            else if (f.kind == ServerPacket.CLIENT_SETVARC_LARGE && f.body.length == 6 && (((f.body[0] & 255) << 8) | ((f.body[1] - 128) & 255)) == id)
                value = ((f.body[3] & 255) << 24) | ((f.body[2] & 255) << 16) | ((f.body[5] & 255) << 8) | (f.body[4] & 255);
        }
        return value;
    }
    static void spell(Native950BossSeamAcceptance.Client c, int row) { c.button(1461, 1, 1, row, -1); safe(c.player, 1); }
    static int slotOf(Native950BossSeamAcceptance.Client c, int id) { return c.player.getInventory().items.lookupSlot(id); }
    static FloorItem groundAt(WorldTile t, int id) {
        for (FloorItem i : World.getRegion(t.getRegionId()).getGroundItemsSafe()) if (i.getId() == id && i.getTile().matches(t)) return i;
        return null;
    }
    static FloorItem ground(Native950DgFloor f, int id) {
        for (int rx = 0; rx < 16; rx++) for (int ry = 0; ry < 16; ry++) {
            WorldTile t = new WorldTile(f.base.getX() + rx * 64, f.base.getY() + ry * 64, 0);
            if (!f.contains(t)) continue;
            for (FloorItem i : World.getRegion(t.getRegionId()).getGroundItemsSafe()) if (i.getId() == id && f.contains(i.getTile())) return i;
        }
        return null;
    }
    static void take(Native950BossSeamAcceptance.Client c, FloorItem item) {
        c.move(item.getTile()); safe(c.player, 1);
        ByteBuf take = Unpooled.buffer(8); take.writeByte(128); take.writeShort(item.getTile().getX()); take.writeShort(item.getTile().getY()); take.writeMedium(item.getId());
        c.send(22, take); safe(c.player, 3);
    }
    /** A walkable tile inside a room that is not the start room (the room stays unrevealed, so nothing attacks). */
    static WorldTile quietTile(Native950DgFloor f, Native950DgLayout.Room r) {
        for (int x = 3; x < 13; x++) for (int y = 3; y < 13; y++) {
            WorldTile t = f.tile(r, x, y);
            if (World.isFloorFree(0, t.getX(), t.getY())) return t;
        }
        return null;
    }
    static void startHigh(Native950BossSeamAcceptance.Client c, int floorNo, long seed) {
        c.move(Native950Dungeoneering.outside()); safe(c.player, 1);
        String started = Native950Dungeoneering.startFloor(c.player, floorNo, Native950DungeoneeringRewards.COMPLEXITY_HIGH, 0,
                Native950DgParty.members(c.player), -1, seed);
        safe(c.player, 3);
        check(floor(c.player) != null && floor(c.player).high, "a high-complexity floor " + floorNo + " starts: " + started);
    }

    // ------------------------------------------------------------------ scenarios

    /** Template:Dungeoneering droptable: the whole high-complexity table, non-stacking items one at a time. */
    static void drops() {
        java.util.Set<Integer> seen = new java.util.HashSet<Integer>();
        java.util.Random r = new java.util.Random(5);
        NPC dummy = NPC.createNative950Diagnostic(10480, new WorldTile(3217, 3257, 0));
        for (int i = 0; i < 3000; i++) for (Item it : Native950DgLoot.roll(dummy, a.player, true, r)) {
            seen.add(it.getId());
            com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(it.getId());
            if (!d.isStackable() && it.getAmount() != 1) check(false, "non-stacking drop " + d.name + " x" + it.getAmount());
        }
        boolean herb = false, seed = false, bag = false, charm = false;
        for (int id : seen) {
            if (id >= Native950DgLoot.HERB && id <= Native950DgLoot.HERB + 16) herb = true;
            if (id >= Native950DgLoot.SEED && id <= Native950DgLoot.SEED + 11) seed = true;
            if (id >= Native950DgLoot.TORN_BAG && id <= Native950DgLoot.TORN_BAG + 18) bag = true;
            for (int c : Native950DgLoot.CHARMS) if (c == id) charm = true;
        }
        check(herb && seed && bag && charm && seen.contains(Native950DgLoot.ANTI_DRAGON) && seen.contains(Native950DgLoot.ESSENCE)
                && seen.contains(Native950DgLoot.FEATHER) && seen.contains(Native950DgLoot.THREAD),
                "high-complexity monsters drop herbs, seeds, torn bags, charms, anti-dragon shields, essence, feathers and thread (" + seen.size() + " ids)");
        java.util.Set<Integer> low = new java.util.HashSet<Integer>();
        for (int i = 0; i < 2000; i++) for (Item it : Native950DgLoot.roll(dummy, a.player, false, r)) low.add(it.getId());
        boolean lowHerb = false;
        for (int id : low) if (id >= Native950DgLoot.HERB && id <= Native950DgLoot.HERB + 16 || id == Native950DgLoot.RUSTY_COINS) lowHerb = true;
        check(!lowHerb && low.contains(Native950DgLoot.ANTI_DRAGON), "low complexity keeps combat drops only (plus the anti-dragon shield)");
        for (int id : seen) check(Native950DgLoot.isDungeonItem(id), "drop " + id + " is a Daemonheim-only item");
    }

    static void spellbook(Native950World w) {
        Player p = a.player;
        a.clearInventory();
        a.drain(); int before = a.frames.size();
        startHigh(a, 1, 31L);
        Native950DgFloor f = floor(p);
        Integer book = varc(a, Native950DgSpells.BOOK_VARC);
        check(book != null && book == Native950DgSpells.DUNGEON_BOOK, "entering a floor switches the client to the Daemonheim spellbook (var 1725 = " + book + ")");
        check(a.amount(Native950DgSpells.GROUP_GATESTONE) == 1, "the party leader starts a high-complexity floor holding the group gatestone");
        WorldObject portal = Native950DgSpells.portalObject(f);
        check(portal != null && portal.getId() == Native950DgSpells.PORTAL[f.theme], "the high-complexity starting room has its group gatestone portal");

        // Dungeon Home Teleport: from a far room back to the starting room
        Native950DgLayout.Room far = null;
        for (Native950DgLayout.Room r : f.layout.rooms()) if (!r.start() && !r.boss() && (far == null || Math.abs(r.x - f.layout.start().x) + Math.abs(r.y - f.layout.start().y) > Math.abs(far.x - f.layout.start().x) + Math.abs(far.y - f.layout.start().y))) far = r;
        p.setAttackedByDelay(0); p.setAttackingDelay(0);
        a.move(quietTile(f, far)); safe(p, 1);
        spell(a, 158);
        check(p.getActionManager().getAction() instanceof Native950DgSpells.HomeJourney, "the Dungeon Home Teleport row starts the home-teleport journey");
        safe(p, 26);
        check(f.roomAt(p) == f.layout.start(), "Dungeon Home Teleport arrives in the starting room for free (room " + f.roomAt(p) + ")");

        // Create Gatestone: runes, one per pack, drop, teleport, shatter
        a.clearSaid(); spell(a, 159);
        check(a.said("You do not have the runes to cast Create Gatestone") && a.amount(Native950DgSpells.GATESTONE) == 0, "Create Gatestone needs three cosmic runes");
        a.give(17789, 5);
        spell(a, 159);
        check(a.amount(Native950DgSpells.GATESTONE) == 1 && a.amount(17789) == 2, "Create Gatestone spends three Daemonheim cosmic runes and conjures a gatestone");
        a.clearSaid(); spell(a, 159);
        check(a.said("Making another would be pointless") && a.amount(17789) == 2, "a second gatestone is refused while one is in the pack");
        Native950DgLayout.Room stoneRoom = f.layout.start().children().get(0);
        WorldTile stoneTile = quietTile(f, stoneRoom);
        a.move(stoneTile); safe(p, 1);
        a.clearSaid(); a.itemOption(slotOf(a, Native950DgSpells.GATESTONE), 1); safe(p, 1);
        FloorItem stone = Native950DgSpells.placed(f, p, false);
        check(stone != null && stone.getTile().matches(stoneTile) && a.amount(Native950DgSpells.GATESTONE) == 0 && a.said("You place the gatestone"),
                "the inventory Drop places the gatestone on the floor");
        check(Native950GroundItemsView.visibleTo(p, stone) && !Native950GroundItemsView.visibleTo(b.player, stone), "a dropped gatestone is visible only to the player who placed it");
        a.move(f.startTile()); safe(p, 1);
        spell(a, 160); safe(p, 5);
        check(p.matches(stoneTile) && Native950DgSpells.placed(f, p, false) == null && groundAt(stoneTile, Native950DgSpells.GATESTONE) == null,
                "Gatestone Teleport arrives at the gatestone, which shatters");
        a.clearSaid(); spell(a, 160);
        check(a.said("You currently do not have an active gatestone"), "with no gatestone placed the teleport explains itself");
        // creating a new stone while one is placed destroys the placed one
        a.give(17789, 1); spell(a, 159); a.itemOption(slotOf(a, Native950DgSpells.GATESTONE), 1); safe(p, 1);
        FloorItem placed = Native950DgSpells.placed(f, p, false);
        a.give(17789, 3); spell(a, 159);
        check(placed != null && groundAt(placed.getTile(), Native950DgSpells.GATESTONE) == null && Native950DgSpells.placed(f, p, false) == null
                && a.amount(Native950DgSpells.GATESTONE) == 1, "creating a gatestone while one is dropped destroys the dropped one");

        // group gatestone: dropped in a room, the start-room portal and the spell reach it
        WorldTile groupTile = quietTile(f, far);
        a.move(groupTile); safe(p, 1);
        a.itemOption(slotOf(a, Native950DgSpells.GROUP_GATESTONE), 1); safe(p, 1);
        check(f.spells.group != null && f.spells.group.getTile().matches(groupTile) && Native950GroundItemsView.visibleTo(b.player, f.spells.group),
                "the dropped group gatestone lies on the floor for the whole party");
        a.move(f.startTile()); safe(p, 1);
        a.clearSaid(); a.object(portal, 1, portal.getId()); safe(p, 14);
        check(p.withinDistance(groupTile, 1) && f.roomAt(p) == far, "entering the group gatestone portal teleports to the group gatestone (" + p + " portal " + portal + " approach " + f.approach(p, portal) + " accepts " + Native950DgFloor.accepts(p, portal, 1) + " msgs " + a.messages() + " failures " + Native950BossHooks.failures() + ")");
        a.move(f.startTile()); safe(p, 1);
        a.clearSaid(); spell(a, 161);
        check(a.said("3 law runes") && f.roomAt(p) == f.layout.start(), "Group Gatestone Teleport needs three law runes");
        a.give(17792, 3); spell(a, 161); safe(p, 5);
        check(p.matches(groupTile) && a.amount(17792) == 0, "Group Gatestone Teleport spends three law runes and arrives at the group gatestone");
        take(a, f.spells.group);
        check(a.amount(Native950DgSpells.GROUP_GATESTONE) == 1 && ground(f, Native950DgSpells.GROUP_GATESTONE) == null, "the group gatestone is picked back up");
        a.move(f.startTile()); safe(p, 1);
        a.give(17792, 3); spell(a, 161); safe(p, 5);
        check(f.roomAt(p) == f.layout.start() && p.withinDistance(f.startTile(), 1), "with the stone carried the spell arrives next to its carrier (Tele-fail)");

        // Gatestone 2 needs the elite task set
        a.clearSaid(); spell(a, 167);
        check(a.said("Elite Daemonheim") && a.amount(Native950DgSpells.GATESTONE_2) == 0, "Create Gatestone 2 is locked behind the elite Daemonheim tasks");

        // death drops carried gatestones at the site of death
        WorldTile deathTile = quietTile(f, stoneRoom);
        a.move(deathTile); safe(p, 1);
        Native950Dungeoneering.Run run = Native950Dungeoneering.run(p);
        p.setHitpoints(1);
        w.nativeCombat().playerDied(p);
        tick(16);
        check(run.deaths == 1 && f.roomAt(p) == f.layout.start() && a.amount(Native950DgSpells.GATESTONE) == 0 && a.amount(Native950DgSpells.GROUP_GATESTONE) == 0
                && Native950DgSpells.placed(f, p, false) != null && Native950DgSpells.placed(f, p, false).getTile().matches(deathTile)
                && f.spells.group != null && f.spells.group.getTile().matches(deathTile), "a death drops both carried gatestones where the player died");

        // wrong book outside a dungeon; leaving restores the book and removes the stones
        FloorItem left = Native950DgSpells.placed(f, p, false);
        Native950DgFloorAcceptance.click(a, exitObject(f));
        safe(p, 6);
        check(Native950Dungeoneering.run(p) == null && f.ended, "the themed start-room exit leaves the floor");
        Integer after = varc(a, Native950DgSpells.BOOK_VARC);
        check(after != null && after == 0, "leaving restores the player's own spellbook (var 1725 = 0)");
        check(groundAt(left.getTile(), Native950DgSpells.GATESTONE) == null && a.amount(Native950DgSpells.GATESTONE) == 0 && a.amount(Native950DgSpells.GROUP_GATESTONE) == 0,
                "leaving destroys the gatestones");
        a.clearSaid(); spell(a, 158);
        check(a.said("inside a dungeon"), "Daemonheim spells only work inside a dungeon");
    }

    static WorldObject exitObject(Native950DgFloor f) {
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            WorldObject o = World.getObjectWithType(f.tile(f.layout.start(), x, y), 10);
            if (o != null && Native950DgRooms.isExit(o.getId())) return o;
        }
        return null;
    }

    /** Pass 1 knew only the frozen exit (51156): the other four themes' starting rooms carry their own exit ids. */
    static void themedExit(Native950World w) {
        Player p = a.player;
        startHigh(a, 12, 41L);
        Native950DgFloor f = floor(p);
        check(f.theme == 1, "floor 12 is an Abandoned floor (map theme " + f.theme + ")");
        WorldObject exit = exitObject(f);
        check(exit != null && exit.getId() == Native950DgRooms.EXITS[1] && exit.getId() != Native950DgRooms.EXIT, "the Abandoned starting room's exit is " + (exit == null ? -1 : exit.getId()));
        WorldObject portal = Native950DgSpells.portalObject(f);
        check(portal != null && portal.getId() == Native950DgSpells.PORTAL[1], "the Abandoned group gatestone portal is " + (portal == null ? -1 : portal.getId()));
        a.move(f.startTile()); safe(p, 1);
        a.object(exit, 1, exit.getId()); safe(p, 20);
        check(Native950Dungeoneering.run(p) == null && Native950Dungeoneering.outside().matches(p) && f.ended, "climbing the Abandoned floor's exit leaves the dungeon");
    }

    /** Party: the leader's gatestone is private, the group gatestone is shared, and it stays with the party when he leaves. */
    static void partyStones(Native950World w) {
        a.move(Native950Dungeoneering.outside()); b.move(new WorldTile(3451, 3717, 0)); safe(a.player, 1);
        a.clearInventory(); b.clearInventory();
        Native950DgParty.form(a.player);
        Native950DgParty.invite(a.player, b.player.getDisplayName());
        Native950DgParty.accept(b.player);
        String started = Native950Dungeoneering.startFloor(a.player, 1, Native950DungeoneeringRewards.COMPLEXITY_HIGH, 0, Native950DgParty.members(a.player), -1, 17L);
        safe(a.player, 3); safe(b.player, 1);
        Native950DgFloor f = floor(a.player);
        check(f != null && floor(b.player) == f && a.amount(Native950DgSpells.GROUP_GATESTONE) == 1 && b.amount(Native950DgSpells.GROUP_GATESTONE) == 0,
                "only the party leader receives the group gatestone: " + started);
        Integer bBook = varc(b, Native950DgSpells.BOOK_VARC);
        check(bBook != null && bBook == Native950DgSpells.DUNGEON_BOOK, "every member gets the Daemonheim spellbook");
        Native950DgLayout.Room room = f.layout.start().children().get(0);
        WorldTile t = quietTile(f, room);
        b.move(f.startTile()); safe(b.player, 1);
        b.give(17792, 3); spell(b, 161); safe(b.player, 5);
        check(b.player.withinDistance(a.player, 1) && b.amount(17792) == 0, "a member's Group Gatestone Teleport arrives next to the leader carrying the stone");
        a.move(t); safe(a.player, 1);
        Native950Dungeoneering.travel(a.player); safe(a.player, 3);
        check(Native950Dungeoneering.run(a.player) == null && !f.ended && a.amount(Native950DgSpells.GROUP_GATESTONE) == 0
                && f.spells.group != null && f.spells.group.getTile().matches(t), "the leader leaving drops the group gatestone for the rest of the party");
        b.move(f.startTile()); safe(b.player, 1);
        WorldObject portal = Native950DgSpells.portalObject(f);
        b.object(portal, 1, portal.getId()); safe(b.player, 14);
        check(b.player.matches(t), "the remaining member's portal still reaches the group gatestone");
        Native950Dungeoneering.travel(b.player); safe(b.player, 3);
        check(f.ended && ground(f, Native950DgSpells.GROUP_GATESTONE) == null, "the floor's end removes the group gatestone");
        Native950DgParty.leave(b.player); Native950DgParty.leave(a.player);
    }

    /** True when the session sent exactly this packet at or after frame index {@code from}. */
    static boolean sent(Native950BossSeamAcceptance.Client c, int from, com.rs.network.protocol.modern950.Native950Packets.Packet expected) {
        c.drain();
        byte[] want = expected.payload();
        for (int i = Math.max(0, from); i < c.frames.size(); i++) {
            Native950BossSeamAcceptance.Frame f = c.frames.get(i);
            if (f.kind == expected.type() && java.util.Arrays.equals(f.body, want)) return true;
        }
        return false;
    }
    static int mark(Native950BossSeamAcceptance.Client c) { c.drain(); return c.frames.size(); }
    static void press(Native950BossSeamAcceptance.Client c, int face, int comp) { c.button(face, comp, 1, -1, -1); safe(c.player, 1); }

    /**
     * The retail party screens: the party window (91), the invitation (949), Select Floor (947), Select Complexity (938)
     * and Floor Settings (1049), driven by real button packets; then Leave Party inside a dungeon.
     */
    static void partyScreens(Native950World w) {
        Player pa = a.player, pb = b.player;
        for (Player x : new Player[]{pa, pb}) if (Native950DgParty.of(x) != null) Native950DgParty.leave(x);
        a.move(Native950Dungeoneering.outside()); b.move(new WorldTile(3451, 3717, 0)); safe(pa, 1);
        a.clearInventory(); b.clearInventory(); a.give(Native950Dungeoneering.RING, 1); safe(pa, 1);
        int m = mark(a);
        a.itemOption(a.slot(Native950Dungeoneering.RING), 1); safe(pa, 1);
        check(sent(a, m, com.rs.network.protocol.modern950.Native950Packets.openSub(1477, 291, 91, true)) && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.runClientScript(8310, 17)),
                "the ring opens interface 91 in the Minigames window (1477:291) and shows that window");
        check(sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(91, 25, false)) && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(91, 26, true)), "without a party only Form Party shows");
        m = mark(a); press(a, 91, 25);
        check(Native950DgParty.of(pa) != null && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.varcString(2376, pa.getDisplayName()))
                && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(91, 19, false)) && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(91, 26, false)),
                "Form Party names the leader in row one and shows Invite Player");
        // invitation: the name prompt, then the retail invitation screen on the invitee
        press(a, 91, 26);
        check(pa.getInterfaceManager().getInterfaceParentId(1469) != -1, "Invite Player opens the name prompt");
        int mb = mark(b);
        a.text(pb.getDisplayName()); safe(pa, 1);
        check(Native950DgPartyUi.modal(pb) == Native950DgPartyUi.INVITE && sent(b, mb, com.rs.network.protocol.modern950.Native950Packets.openSub(1477, 736, 949, false))
                && sent(b, mb, com.rs.network.protocol.modern950.Native950Packets.varcString(2371, pa.getDisplayName())) && sent(b, mb, com.rs.network.protocol.modern950.Native950Packets.varc(1158, 99)),
                "the invitee sees the Dungeon Party Invite screen with the party's names and levels");
        press(b, 949, 61);
        check(Native950DgParty.members(pa).size() == 2 && Native950DgParty.members(pa).get(1) == pb && Native950DgPartyUi.modal(pb) == 0,
                "Accept joins the party and closes the invitation");
        b.give(Native950Dungeoneering.RING, 1); safe(pb, 1); b.itemOption(b.slot(Native950Dungeoneering.RING), 1); safe(pb, 1);
        mb = mark(b); Native950DgPartyUi.refreshParty(pb);
        check(sent(b, mb, com.rs.network.protocol.modern950.Native950Packets.varcString(2377, pb.getDisplayName())) && sent(b, mb, com.rs.network.protocol.modern950.Native950Packets.hideInterface(91, 24, false))
                && sent(b, mb, com.rs.network.protocol.modern950.Native950Packets.hideInterface(91, 26, true)) && sent(b, mb, com.rs.network.protocol.modern950.Native950Packets.hideInterface(91, 2, false)),
                "a member sees both names, Leave Party and the greyed change buttons");
        b.clearSaid(); press(b, 91, 3);
        check(b.said("Only your party's leader") && Native950DgPartyUi.modal(pb) == 0, "only the leader may change the floor");
        // Select Floor
        m = mark(a); press(a, 91, 3);
        int max = Native950DgPartyUi.maxFloor(Native950DgParty.members(pa));
        check(Native950DgPartyUi.modal(pa) == Native950DgPartyUi.FLOORS && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.openSub(1477, 736, 947, false))
                && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(947, Native950DgPartyUi.floorButton(max), false))
                && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(947, Native950DgPartyUi.floorButton(max + 1), true)),
                "Select Floor offers floors 1-" + max + " (the party's common maximum)");
        check(sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(947, Native950DgPartyUi.floorTick(1, 1), false))
                && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(947, Native950DgPartyUi.floorSprite(2, 1), true)),
                "the second row ticks the member's completed floors and the empty third row stays hidden");
        press(a, 947, Native950DgPartyUi.floorButton(5));
        check(Native950DgPartyUi.view(pa).floor == 5, "a floor button selects floor 5");
        mb = mark(b); press(a, 947, Native950DgPartyUi.F_CONFIRM);
        check(Native950DgParty.of(pa).floor == 5 && Native950DgPartyUi.modal(pa) == 0 && sent(b, mb, com.rs.network.protocol.modern950.Native950Packets.varc(1180, 5)),
                "Confirm sets the party's floor and every member's party window shows it");
        // Select Complexity
        m = mark(a); press(a, 91, 1);
        press(a, 938, Native950DgPartyUi.C_HIGH);
        check(sent(a, m, com.rs.network.protocol.modern950.Native950Packets.runClientScript(5955, 2)) && Native950DgPartyUi.view(pa).complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH,
                "High is marked by the screen's own script 5955");
        press(a, 938, Native950DgPartyUi.C_CONFIRM);
        check(Native950DgParty.of(pa).complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH, "Confirm sets high complexity for the party");
        // Promote and back
        a.button(91, 20, 3, -1, -1); safe(pa, 1);
        check(Native950DgParty.members(pa).get(0) == pb, "Promote makes the second member the leader");
        b.button(91, 20, 3, -1, -1); safe(pb, 1);
        check(Native950DgParty.members(pa).get(0) == pa, "the new leader promotes the first back");
        // Floor Settings at the entrance
        WorldObject entrance = Native950BossSeamAcceptance.objectAt(48496, new WorldTile(3454, 3722, 0));
        a.move(new WorldTile(3452, 3718, 0)); safe(pa, 1);
        b.clearSaid(); b.move(new WorldTile(3451, 3718, 0)); b.object(entrance, 1, 48496); safe(pb, 24);
        check(b.said("Only your party's leader can start a dungeon") && Native950DgPartyUi.modal(pb) == 0, "a member cannot start the dungeon");
        b.move(new WorldTile(3451, 3717, 0)); safe(pb, 1);
        m = mark(a); a.object(entrance, 1, 48496); safe(pa, 24);
        check(Native950DgPartyUi.modal(pa) == Native950DgPartyUi.SETTINGS && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.varp(4475, 2))
                && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.varp(4474, 2)) && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.varp(4476, 2)) && sent(a, m, com.rs.network.protocol.modern950.Native950Packets.varc(4188, 0)),
                "Floor Settings opens with the party size, a matching difficulty, high complexity and hard mode locked");
        a.clearSaid(); press(a, 1049, Native950DgPartyUi.S_HARD_YES);
        check(a.said("Elite Daemonheim Tasks") && !Native950DgPartyUi.view(pa).hard, "Hard Mode stays locked without the elite tasks");
        press(a, 1049, Native950DgPartyUi.S_DIFFICULTY[0]);
        press(a, 1049, Native950DgPartyUi.S_SIZE[1]);
        check(Native950DgPartyUi.view(pa).difficulty == 1 && Native950DgPartyUi.view(pa).size == 1, "party size 1 and a medium dungeon are chosen");
        press(a, 1049, Native950DgPartyUi.S_ENTER); safe(pa, 2); safe(pb, 1);
        Native950DgFloor f = floor(pa);
        check(f != null && floor(pb) == f && f.difficulty == 1 && f.size == 1 && f.floor == 5 && f.high,
                "Enter Dungeon starts floor 5, medium, high complexity, built for one player, for both members");
        m = mark(a); Native950DgPartyUi.refreshParty(pa);
        check(sent(a, m, com.rs.network.protocol.modern950.Native950Packets.hideInterface(91, 4, false)), "inside a dungeon the change buttons are greyed out");
        a.clearSaid(); press(a, 91, 3);
        check(a.said("while in a dungeon") && Native950DgPartyUi.modal(pa) == 0, "the floor cannot change inside a dungeon");
        press(b, 91, 24); safe(pb, 3);
        check(Native950Dungeoneering.run(pb) == null && Native950DgParty.of(pb) == null && Native950DgParty.members(pa).size() == 1 && !f.ended,
                "Leave Party inside the dungeon leaves both the party and the dungeon");
        Native950Dungeoneering.travel(pa); safe(pa, 3);
        check(f.ended, "the floor ends with its last member");
        // low complexity only allows small dungeons
        Native950DgParty.of(pa).complexity = Native950DungeoneeringRewards.COMPLEXITY_LOW;
        a.move(new WorldTile(3452, 3718, 0)); safe(pa, 1);
        a.object(entrance, 1, 48496); safe(pa, 24);
        a.clearSaid(); press(a, 1049, Native950DgPartyUi.S_SIZE[2]);
        check(a.said("only enter small dungeons in low complexity") && Native950DgPartyUi.view(pa).size == 0, "low complexity refuses a large dungeon");
        press(a, 1049, Native950DgPartyUi.S_CLOSE);
        check(Native950DgPartyUi.modal(pa) == 0, "the close button closes Floor Settings");
        Native950DgParty.leave(pa);
    }

    /** First floor of each map theme (Frozen, Abandoned 1, Furnished, Occult, Warped). */
    static final int[] THEME_FLOOR = {1, 12, 18, 36, 48};
    /** Puzzle types under test (-Ddg.puzzles=2,3 limits the run); every registered type by default. */
    static List<Integer> puzzleTypes() {
        List<Integer> out = new ArrayList<Integer>();
        String only = System.getProperty("dg.puzzles", "");
        for (int t = 0; t < Native950DgPuzzles.count(); t++) if (only.isEmpty() || ("," + only + ",").contains("," + t + ",")) out.add(t);
        return out;
    }

    /**
     * Every challenge room type on the themes it appears on (frozen and warped by default; -Ddg.puzzleThemes=all for all
     * five): a high-complexity medium floor with the type forced into its challenge rooms, then one room solved through
     * real clicks, and its exits checked unlocked.
     */
    static void puzzles(Native950World w) {
        Player p = a.player;
        if (Native950DgParty.of(p) != null) Native950DgParty.leave(p);
        Native950KingBlackDragonAcceptance.level(p, Skills.DUNGEONEERING, 120);
        for (int fl = 1; fl <= 59; fl++) Native950Dungeoneering.progress(p).complete(fl, 120);
        int blocked = 0;
        for (Native950DgPuzzles.Type t : Native950DgPuzzles.types()) for (int th = 0; th < 5; th++) for (int o = 0; o < 7; o++) {
            int x = t.chunkX * 8 + t.keySpots[o][0], y = Native950DgPuzzles.chunkY(o, th) * 8 + t.keySpots[o][1];
            World.getRegion((x >> 6) << 8 | (y >> 6), true);
            if (!World.isFloorFree(0, x, y)) { blocked++; System.out.println("blocked key spot: " + t.name + " theme " + th + " order " + o); }
        }
        check(blocked == 0, "every challenge room's key spot (" + Native950DgPuzzles.count() + " types, 5 themes, 7 door orders) is open floor");
        int[] themes = "all".equals(System.getProperty("dg.puzzleThemes")) ? new int[]{0, 1, 2, 3, 4} : new int[]{0, 4};
        for (int type : puzzleTypes()) for (int theme : themes) {
            if (!Native950DgPuzzles.type(type).on(theme)) continue;
            Native950DgPuzzles.forced = type;
            Native950DgFloor f = null;
            for (long seed = 100; seed < 140; seed++) {
                a.clearInventory();
                a.move(Native950Dungeoneering.outside()); safe(p, 1);
                Native950Dungeoneering.startFloor(p, THEME_FLOOR[theme], Native950DungeoneeringRewards.COMPLEXITY_HIGH, Native950DungeoneeringRewards.MEDIUM,
                        Native950DgParty.members(p), -1, seed);
                safe(p, 2);
                f = floor(p);
                boolean any = false;
                if (f != null) for (Native950DgFloor.RoomState rs : f.rooms.values()) if (rs.puzzle != null) any = true;
                if (any) break;
                Native950Dungeoneering.travel(p); safe(p, 2); f = null;
            }
            check(f != null && f.theme == theme, Native950DgPuzzles.name(type) + ": a theme-" + theme + " floor with challenge rooms starts");
            Native950DgFloor.RoomState room = null;
            for (Native950DgFloor.RoomState rs : f.rooms.values()) if (rs.puzzle != null && (room == null || rs.room.crit() && !room.room.crit())) room = rs;
            f.reveal(room);
            // fixture: the room's monsters are cleared so they do not interrupt the skilling steps (rooms whose puzzle
            // has no ordinary monsters keep theirs: the monolith's shades and the ghosts are the puzzle)
            if (room.puzzle.monsters()) {
                for (NPC n : new ArrayList<NPC>(room.alive)) { w.nativeNpcs().remove(n); World.removeNative950Npc(n); }
                room.alive.clear();
            }
            int exit = -1;
            for (int d = 0; d < 4; d++) if (room.room.door(d) == Native950DgLayout.DOOR_PUZZLE) exit = d;
            check(exit >= 0 && !room.cleared[exit] && room.puzzle.type == type, Native950DgPuzzles.name(type) + " locks its exits until solved");
            double dg = p.getSkills().getXp(Skills.DUNGEONEERING);
            p.setAttackedByDelay(0);
            boolean solved = Native950DgPuzzleSolvers.solve(w, a, f, room);
            check(solved && room.puzzle.solved && room.cleared[exit], Native950DgPuzzles.name(type) + " (theme " + theme + ") is solved through native clicks and unlocks its exits");
            // puzzles without a skill (wiki: levers, sliding block, sliding statues, follow the leader, toxin maze; the monolith and the ghosts are fights) pay no experience
            boolean skilled = type != Native950DgPuzzles.LEVERS && type != Native950DgPuzzles.SLIDING_TILES && type != Native950DgPuzzles.SLIDING_STATUES
                    && type != Native950DgPuzzles.MONOLITH && type != Native950DgPuzzles.FOLLOW_THE_LEADER && type != Native950DgPuzzles.GHOSTS
                    && type != Native950DgPuzzles.TOXIN_MAZE;
            if (skilled) check(p.getSkills().getXp(Skills.DUNGEONEERING) > dg, Native950DgPuzzles.name(type) + " pays skill and Dungeoneering experience");
            Native950Dungeoneering.travel(p); safe(p, 3);
            check(f.ended && Native950DgPuzzle.NPCS.isEmpty(), "leaving ends the floor and removes the puzzle's NPCs");
        }
        Native950DgPuzzles.forced = null;
        a.clearInventory();
    }

    /**
     * Shop (Smuggler): the retail 956 screen on high complexity, the client's own list (enums 2987 + 2988) and price rule
     * (cost x param 1046 / 100; a tenth off with the elite achievements), paid in rusty coins; none on low complexity.
     */
    static void smugglerShop(Native950World w) {
        Player p = a.player;
        if (Native950DgParty.of(p) != null) Native950DgParty.leave(p);
        a.clearInventory();
        a.move(Native950Dungeoneering.outside()); safe(p, 1);
        Native950Dungeoneering.startFloor(p, 1, Native950DungeoneeringRewards.COMPLEXITY_LOW, Native950DungeoneeringRewards.SMALL, Native950DgParty.members(p), -1, 77);
        safe(p, 3);
        NPC smuggler = smugglerOf(floor(p));
        check(smuggler != null && "Trade".equals(smuggler.getNative950MenuOption(3)), "the Smuggler offers Trade (op 3)");
        a.move(Native950MeleeReach.contactTiles(smuggler, 1).get(0)); safe(p, 1);
        a.clearSaid(); a.npc(smuggler, 3); safe(p, 2);
        Native950DgPartyUi.View v = Native950DgPartyUi.existing(p);
        check((v == null || v.modal != Native950DgSmuggler.SHOP) && a.said("I don't have anything to sell"), "on low complexity the Smuggler has nothing to sell");
        Native950Dungeoneering.travel(p); safe(p, 3);
        startHigh(a, 1, 78);
        smuggler = smugglerOf(floor(p));
        a.move(Native950MeleeReach.contactTiles(smuggler, 1).get(0)); safe(p, 1);
        a.drain(); a.frames.clear();
        a.npc(smuggler, 3); safe(p, 2);
        v = Native950DgPartyUi.existing(p);
        check(v != null && v.modal == Native950DgSmuggler.SHOP && Native950DgPartyUi.mounted(p, Native950DgSmuggler.SHOP, Native950DgPartyUi.CENTRAL),
                "Trade opens the retail Smuggler shop (956) in the central slot");
        java.util.List<Integer> stock = Native950DgSmuggler.stock();
        int ore = stock.indexOf(17630), promethium = stock.indexOf(17648), feather = stock.indexOf(17796), seed = stock.indexOf(17826);
        check(stock.size() == 93 && ore == 2 && feather == 77 + 14, "the list is the client's: 77 resources then 16 tools (" + stock.size() + ")");
        check(Native950DgSmuggler.price(p, 17630) == 525 && Native950DgSmuggler.price(p, 17648) == 102000 && Native950DgSmuggler.price(p, 17826) == 2250
                && Native950DgSmuggler.price(p, 61368) == 160, "prices follow the client rule and the wiki table (novite ore 525, promethium 102,000, sagewort seed 2,250, spectral ink 160)");
        a.clearSaid(); a.button(Native950DgSmuggler.SHOP, Native950DgSmuggler.LIST, 1, ore, -1); safe(p, 1);
        check(a.said("Novite ore: currently costs 525 rusty coins."), "Info prints the price");
        a.clearSaid(); a.button(Native950DgSmuggler.SHOP, Native950DgSmuggler.LIST, 2, ore, -1); safe(p, 1);
        check(a.amount(17630) == 0 && a.said("don't have enough rusty coins"), "no rusty coins, no sale");
        a.give(Native950DgSmuggler.RUSTY_COINS, 1000);
        a.button(Native950DgSmuggler.SHOP, Native950DgSmuggler.LIST, 2, ore, -1); safe(p, 1);
        check(a.amount(17630) == 1 && a.amount(Native950DgSmuggler.RUSTY_COINS) == 475, "Buy 1 novite ore costs 525 rusty coins");
        a.button(Native950DgSmuggler.SHOP, Native950DgSmuggler.LIST, 4, feather, -1); safe(p, 1);
        check(a.amount(17796) == 10 && a.amount(Native950DgSmuggler.RUSTY_COINS) == 415, "Buy 10 feathers costs 60 rusty coins");
        a.clearSaid(); a.button(Native950DgSmuggler.SHOP, Native950DgSmuggler.LIST, 6, promethium, -1); safe(p, 1);
        check(a.amount(17648) == 0 && a.amount(Native950DgSmuggler.RUSTY_COINS) == 415, "Buy 250 promethium ore is refused without the coins");
        System.setProperty("native950.dungeoneering.tasks", "elite");
        try {
            check(Native950DgSmuggler.price(p, 17630) == 473, "the elite achievements take a tenth off (novite ore 473, as the wiki's elite table)");
        } finally { System.clearProperty("native950.dungeoneering.tasks"); }
        a.button(Native950DgSmuggler.SHOP, 9, 1, -1, -1); safe(p, 1);
        v = Native950DgPartyUi.existing(p);
        check(v == null || v.modal == 0, "Close shuts the shop");
        Native950Dungeoneering.travel(p); safe(p, 3);
        a.clearInventory();
    }
    /**
     * Dungeoneering/Rooms: the starting room's tables (9 cooked fish on low complexity, 7 plus armour, weapons and 490-510
     * rusty coins on high) and the low-complexity backpack allocation (skill level - 20, members' cap level 70).
     */
    static void startItems(Native950World w) {
        Player p = a.player;
        if (Native950DgParty.of(p) != null) Native950DgParty.leave(p);
        a.clearInventory();
        a.move(Native950Dungeoneering.outside()); safe(p, 1);
        Native950Dungeoneering.startFloor(p, 1, Native950DungeoneeringRewards.COMPLEXITY_LOW, Native950DungeoneeringRewards.SMALL, Native950DgParty.members(p), -1, 91);
        safe(p, 3);
        Native950DgFloor f = floor(p);
        check(f != null && !f.high, "a low-complexity floor starts");
        int fish = 0;
        for (FloorItem g : f.startTable) if (g.getId() >= Native950DgStart.FISH && g.getId() <= Native950DgStart.FISH + 18) fish++;
        check(fish == 9 && f.startTable.size() == 9, "the low-complexity tables hold 9 cooked fish (" + f.startTable.size() + " piles)");
        boolean onSpots = true;
        Native950DgLayout.Room s = f.layout.start();
        for (FloorItem g : f.startTable) {
            boolean spot = false;
            for (int[] sp : Native950DgStart.SPOTS) { int[] l = Native950DgRooms.local(sp[0], sp[1], f.placement[s.x][s.y].rotation); if (f.tile(s, l[0], l[1]).matches(g.getTile())) spot = true; }
            if (!spot) onSpots = false;
        }
        check(onSpots, "every pile lies on one of the eight table spots");
        // level 99 everywhere: skill level - 20 = 79, capped at members' level 70 = tier 8 (katagon / thigat / stegoleather)
        boolean body = a.amount(17239 + 14) == 1 || a.amount(16713 + 14) == 1;
        check(body && a.amount(16935 + 14) == 1 && a.amount(15753 + 14) == 1 && a.amount(17217 + 14) == 1 && a.amount(17173 + 14) == 1,
                "the backpack is allocated tier-8 melee body, rapier, battleaxe, robe top and leather body");
        int blood = a.amount(Native950DgStart.BLOOD), air = a.amount(Native950DgStart.AIR);
        check(blood >= 96 && blood <= 119 && air >= 86 && air <= 165, "Magic 99 is allocated 96-119 blood runes and 86-165 air runes (" + blood + ", " + air + ")");
        int nt = Native950DgStart.allocationTier(p.getSkills().getLevelForXp(Skills.NECROMANCY));
        check(a.amount(Native950DgStart.tiered(Native950DgStart.GUARD, nt)) == 1 && a.amount(Native950DgStart.tiered(Native950DgStart.LANTERN, nt)) == 1
                && a.amount(Native950DgStart.ECTOPLASM) >= 20, "and the Necromancy guard, lantern (tier " + nt + " for its Necromancy level) and ectoplasm");
        boolean dungeonOnly = true;
        for (Item it : p.getInventory().getItems().getItemsCopy()) if (it != null && !Native950DaemonheimResources.isDungeonItem(it.getId())) dungeonOnly = false;
        for (FloorItem g : f.startTable) if (!Native950DaemonheimResources.isDungeonItem(g.getId())) dungeonOnly = false;
        for (int id : Native950DgSmuggler.stock()) if (!Native950DaemonheimResources.isDungeonItem(id)) dungeonOnly = false;
        check(dungeonOnly, "everything allocated, laid on the tables or sold by the Smuggler is a Daemonheim-only item");
        Native950Dungeoneering.travel(p); safe(p, 3);
        int left = 0;
        for (Item it : p.getInventory().getItems().getItemsCopy()) if (it != null) left++;
        check(left == 0, "leaving the dungeon takes the allocated items back (" + left + " left)");
        a.clearInventory();
        startHigh(a, 1, 92);
        f = floor(p);
        fish = 0; int coins = 0, gear = 0;
        for (FloorItem g : f.startTable) {
            if (g.getId() >= Native950DgStart.FISH && g.getId() <= Native950DgStart.FISH + 18) fish++;
            else if (g.getId() == Native950DgStart.RUSTY_COINS) coins = g.getAmount();
            else gear++;
        }
        check(fish == 7 && coins >= 490 && coins <= 510 && gear >= 2 && gear <= 7, "high complexity: 7 fish, " + gear + " armour and weapon piles and " + coins + " rusty coins");
        check(a.amount(17239 + 14) == 0 && a.amount(16935 + 14) == 0, "high complexity allocates nothing to the backpack");
        Native950Dungeoneering.travel(p); safe(p, 3);
        a.clearInventory();
    }
    static NPC smugglerOf(Native950DgFloor f) {
        for (NPC n : World.getNPCs()) if (n != null && n.getId() == Native950DgRooms.SMUGGLER && f != null && f.contains(n)) return n;
        return null;
    }

    /** Daemonheim Rewards: "Owning the warped gorajan trailblazer outfit provides a 7% discount in the shop". */
    static void rewardsDiscount() {
        Player p = a.player;
        a.clearInventory();
        Native950DgRewardsShop.Reward bag = Native950DgRewardsShop.find("Gem bag");
        Native950Dungeoneering.changeTokens(p, -Native950Dungeoneering.tokens(p));
        Native950Dungeoneering.changeTokens(p, 10000);
        check(Native950DgRewardsShop.price(p, bag) == 2000, "without the outfit the gem bag costs 2,000 tokens");
        for (int id : Native950DgRewardsShop.WARPED_GORAJAN) a.give(id, 1);
        check(Native950DgRewardsShop.warpedDiscount(p) && Native950DgRewardsShop.price(p, bag) == 1860, "owning the whole warped gorajan outfit takes 7% off (1,860 tokens)");
        a.player.getInventory().items.set(slotOf(a, Native950DgRewardsShop.WARPED_GORAJAN[2]), null);
        check(!Native950DgRewardsShop.warpedDiscount(p), "an incomplete outfit gives no discount");
        a.give(Native950DgRewardsShop.WARPED_GORAJAN[2], 1);
        String bought = Native950DgRewardsShop.buy(p, bag);
        check(a.amount(bag.item) == 1 && Native950Dungeoneering.tokens(p) == 8140 && bought.contains("discount"), "buying spends the discounted price: " + bought);
        a.clearInventory();
    }
}
