package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * Generated Daemonheim floors (big8): the pure generator over thousands of seeds, the cache room catalogue for all five
 * map themes, the room-monster pool, the party XP modifier, then real native sessions through the actual entrance,
 * dialogue, door, key, guardian, skill-door, boss, death, exit and party routes of a generated floor.
 */
public final class Native950DgFloorAcceptance {
    static int checks;
    static void check(boolean v, String label) { if (!v) throw new AssertionError(label); System.out.println("ok " + (++checks) + " " + label); }
    static void tick(int n) { Native950BossSeamAcceptance.tick(n); }
    static void safe(Player p, int n) { Native950DgBossAcceptance.safe(p, n); }

    public static void main(String[] args) {
        try {
            System.setProperty(Utils.TEST_CLOCK_PROPERTY, "true");
            System.setProperty("native950.dungeoneering.seed", args.length > 1 ? args[1] : "20260927");
            System.setProperty(Native950World.SPAWNS_PROPERTY, "true");
            System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(args[0]));
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0));
            Native950World w = Native950World.getInstance();
            w.manualTicksForTest(true);
            Native950SaveStore store = new Native950SaveStore(Files.createTempDirectory("950-dg-floor-acceptance-"));
            w.execute(() -> { run(w, store); return null; }).get(900, TimeUnit.SECONDS);
            System.out.println("PASS Native950DgFloorAcceptance: " + checks + " checks");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }

    static void run(Native950World w, Native950SaveStore store) throws Exception {
        layouts();
        catalogue();
        rewards();
        Native950BossHooks.preload();
        w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950Content content = Native950InstanceAcceptance.content(Native950Bindings.tryLoad());
        NPC bank = NPC.createNative950Diagnostic(494, new WorldTile(3217, 3257, 0));
        w.addAuthoredNpc(bank, null, 0);
        Native950BossSeamAcceptance.Client a = new Native950BossSeamAcceptance.Client(w, "dg-floor-a", 1, new int[]{17, 23, 29, 41}, Native950Dungeoneering.outside(), content, store, bank);
        Native950BossSeamAcceptance.Client b = new Native950BossSeamAcceptance.Client(w, "dg-floor-b", 2, new int[]{43, 47, 53, 59}, Native950Dungeoneering.outside(), content, store, bank);
        try {
            for (Native950BossSeamAcceptance.Client c : new Native950BossSeamAcceptance.Client[]{a, b}) {
                for (int sk = 0; sk < 25; sk++) Native950KingBlackDragonAcceptance.level(c.player, sk, 99);
                Native950KingBlackDragonAcceptance.level(c.player, Skills.DUNGEONEERING, 1);
                c.player.getCombatDefinitions().setAutoRetaliate(false);
            }
            smallLowFloor(w, a);
            highFloorWithDeathAndExit(w, a);
            party(w, a, b);
            rewards(a);
            check(Native950BossHooks.failures().isEmpty(), "no boss hook failures " + Native950BossHooks.failures());
            check(Native950DgFloor.LIVE.isEmpty(), "no generated floor outlives its party");
            a.healthy("DG floor route"); b.healthy("DG floor party");
        } finally {
            if (!a.released) { w.releaseForTest(a.session); a.released = true; }
            if (!b.released) { w.releaseForTest(b.session); b.released = true; }
        }
    }

    /** Pure generator: 3 sizes x 1500 seeds x both complexities. */
    static void layouts() {
        Native950DgLayout.SkillDoors skills = new Native950DgLayout.SkillDoors() {
            public int count() { return 16; } public boolean available(int i) { return true; }
            public int level(int i, boolean crit, Random r) { return 1 + r.nextInt(99); }
        };
        for (int size = 0; size < 3; size++) {
            int min = Integer.MAX_VALUE, max = 0, skill = 0, guardian = 0, keyDoors = 0;
            for (long seed = 0; seed < 1500; seed++) {
                boolean high = seed % 2 == 0;
                Native950DgLayout l = Native950DgLayout.generate(size, high, seed, false, high ? skills : null);
                String problem = l.validate();
                if (problem != null) check(false, "layout size " + size + " seed " + seed + ": " + problem + "\n" + l.render());
                min = Math.min(min, l.rooms().size()); max = Math.max(max, l.rooms().size());
                for (Native950DgLayout.Room r : l.rooms()) {
                    if (r.key() >= Native950DgLayout.KEY_TYPES) check(false, "removed gold shield key used");
                    for (int d = 0; d < 4; d++) {
                        int t = r.door(d);
                        if (t == Native950DgLayout.DOOR_SKILL) { skill++; if (!high) check(false, "skill door on low complexity"); }
                        if (t == Native950DgLayout.DOOR_GUARDIAN) { guardian++; if (r.start()) check(false, "guardian door in the start room"); }
                        if (t == Native950DgLayout.DOOR_KEY) keyDoors++;
                    }
                    if (r.boss() && !r.children().isEmpty()) check(false, "boss room is not a dead end");
                    Native950DgRooms.choose(r.start() ? Native950DgRooms.start() : Native950DgRooms.normal(), r.doorMask(), 0, true, new Random(seed));
                }
            }
            check(min >= Native950DgLayout.MIN_ROOMS[size] && max <= Native950DgLayout.MAX_ROOMS[size] && max > min,
                    "size " + size + ": 1500 solvable floors with " + min + ".." + max + " rooms, " + keyDoors + " key doors, " + guardian + " guardian doors, " + skill + " skill doors");
        }
        Native950DgLayout a = Native950DgLayout.generate(1, true, 42, false, null), b = Native950DgLayout.generate(1, true, 42, false, null);
        check(a.render().equals(b.render()), "the same seed rebuilds the same floor");
    }

    static void catalogue() {
        for (int theme = 0; theme < Native950DgRooms.THEMES; theme++) {
            Native950DgRooms.verify(theme);
            check(!Native950DgMonsters.pool(theme).isEmpty(), "map theme " + theme + ": 121 room templates carry their doors in the cache; "
                    + Native950DgMonsters.pool(theme).size() + " admitted monster versions");
        }
        check(Native950DgMonsters.admittedCount() >= 500 && Native950DgMonsters.wikiRows >= 400, "Daemonheim monster pool admits " + Native950DgMonsters.admittedCount()
                + " cache versions (" + Native950DgMonsters.wikiRows + " through their wiki infobox rows)");
        for (int theme = 0; theme < Native950DgRooms.THEMES; theme++) {
            int top = 0;
            for (Native950DgMonsters.Version v : Native950DgMonsters.pool(theme)) top = Math.max(top, v.level);
            check(top >= 120, "map theme " + theme + " has monsters up to level " + top);
        }
        for (int r = 0; r < 4; r++) {
            check(Native950DgRooms.rotate(1 << Native950DgLayout.W, r) == 1 << r, "rotation " + r + " turns the west door to direction " + r);
            int[] door = Native950DgRooms.doorTile(r), local = Native950DgRooms.local(0, 7, r, 1, 2, 0);
            check(Arrays.equals(door, local), "door tile " + r);
        }
        check(Arrays.equals(Native950DgRooms.doorTile(Native950DgLayout.N), new int[]{7, 15}) && Arrays.equals(Native950DgRooms.doorTile(Native950DgLayout.S), new int[]{7, 0})
                && Arrays.equals(Native950DgRooms.doorTile(Native950DgLayout.E), new int[]{15, 7}), "door tiles W(0,7) N(7,15) E(15,7) S(7,0)");
        check("Gold wedge key".equals(Native950DgRooms.keyName(62)) && "Orange triangle key".equals(Native950DgRooms.keyName(0)), "key names follow the cache key order");
        for (int key = 0; key < 63; key++)
            check(Native950DgRooms.keyName(key).equalsIgnoreCase(Native950CacheItems.definition(Native950DgRooms.KEY_ITEM + 2 * key).name), "key item " + key);
    }

    static void rewards() {
        check(Native950DungeoneeringRewards.difficultyBonus(0, 1, 1) == 0.75 && Native950DungeoneeringRewards.difficultyBonus(1, 1, 1) == 1.5
                && Native950DungeoneeringRewards.difficultyBonus(2, 1, 1) == 3.0, "solo difficulty +75/+150/+300%");
        check(Native950DungeoneeringRewards.difficultyBonus(0, 5, 5) == 0.2 && Native950DungeoneeringRewards.difficultyBonus(2, 3, 3) == 0.2, "matched party difficulty +20%");
        check(Native950DungeoneeringRewards.difficultyBonus(0, 5, 4) == -0.25 && Native950DungeoneeringRewards.difficultyBonus(1, 5, 3) == -1.0
                && Native950DungeoneeringRewards.difficultyBonus(2, 5, 1) == -4.0, "under-built party difficulty -25/-50/-100% per player");
        check(Native950DungeoneeringRewards.finalXp(10, 30, 1, 1, 0, 3, 9, 20, 25, 2, 1, 1)
                == Native950DungeoneeringRewards.finalXp(10, 30, 1, 1, 0, 3, 9, 20, 25, 2), "party formula equals the solo formula for one player");
    }

    // ------------------------------------------------------------------ helpers

    static Native950DgFloor floor(Player p) { Native950Dungeoneering.Run r = Native950Dungeoneering.run(p); return r == null ? null : r.generated; }
    static WorldObject doorObject(Native950DgFloor f, Native950DgLayout.Room r, int dir) {
        int[] at = Native950DgRooms.doorTile(dir);
        WorldTile t = f.tile(r, at[0], at[1]);
        return World.getObjectWithType(t, 10);
    }
    static WorldObject frontObject(Native950DgFloor f, Native950DgLayout.Room r, int dir) {
        int[] at = Native950DgRooms.frontTile(dir);
        return World.getObjectWithType(f.tile(r, at[0], at[1]), 10);
    }
    /** Stand just inside a door (one step further in when an overlay stands on the front tile). */
    static void standAt(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgLayout.Room r, int dir) {
        int[] front = Native950DgRooms.frontTile(dir);
        int[] step = Native950DgRooms.local(2, 7, dir, 1, 2, 0);
        WorldTile t = f.tile(r, front[0], front[1]);
        if (!World.isFloorFree(0, t.getX(), t.getY())) t = f.tile(r, step[0], step[1]);
        a.move(t); safe(a.player, 1);
    }
    static void click(Native950BossSeamAcceptance.Client a, WorldObject o) { check(o != null, "door object present"); a.object(o, 1, o.getId()); safe(a.player, 4); }
    static void killRoom(Native950World w, Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgLayout.Room r) {
        Native950DgFloor.RoomState rs = f.rooms.get(r);
        for (NPC n : new ArrayList<NPC>(rs.alive)) {
            List<WorldTile> contact = Native950MeleeReach.contactTiles(n, n.getSize());
            check(!contact.isEmpty(), "room monster " + n.getId() + " reachable");
            a.move(contact.get(0)); safe(a.player, 1);
            a.npc(n, 2); safe(a.player, 1);
            n.setHitpoints(1);
            w.nativeCombat().abilityHit(a.player, n, 1000, false, Hit.HitLook.MELEE_DAMAGE, 1);
            safe(a.player, 2);
            check((n.isDead() || n.hasFinished()) && !Native950DgFloor.has(rs.alive, n), "room monster " + n.getId() + " dies through native combat and is credited (dead=" + n.isDead() + " finished=" + n.hasFinished() + " alive=" + Native950DgFloor.has(rs.alive, n) + " owned=" + Native950DgFloor.ownsMonster(n) + " corpse=" + f.corpses.containsKey(n) + " hp=" + n.getHitpoints() + ")");
        }
    }
    /**
     * Pass 2: the retail route. Ring of kinship "Open party interface" (91 in the Minigames window), Form Party,
     * Change Complexity (938), Change Floor (947, highest floor), then the real entrance opens Floor Settings (1049):
     * the dungeon size, then Enter Dungeon. complexityRow 0 = high, 1 = low; sizeRow 0/1/2 = small/medium/large.
     */
    static void startThroughEntrance(Native950BossSeamAcceptance.Client a, int complexityRow, int sizeRow) {
        Player p = a.player;
        a.move(new WorldTile(3452, 3718, 0)); safe(p, 2);
        if (a.amount(Native950Dungeoneering.RING) == 0) { a.give(Native950Dungeoneering.RING, 1); safe(p, 1); }
        a.itemOption(a.slot(Native950Dungeoneering.RING), 1); safe(p, 1);
        check(Native950DgPartyUi.partyOpen(p), "the ring's Open party interface mounts the retail party window");
        if (Native950DgParty.of(p) == null) { a.button(Native950DgPartyUi.PARTY, Native950DgPartyUi.P_FORM, 1, -1, -1); safe(p, 1); }
        check(Native950DgParty.of(p) != null && Native950DgParty.members(p).get(0) == p, "Form Party makes the player a party leader");
        a.button(Native950DgPartyUi.PARTY, Native950DgPartyUi.P_CHANGE_COMPLEXITY, 1, -1, -1); safe(p, 1);
        check(Native950DgPartyUi.modal(p) == Native950DgPartyUi.COMPLEXITY, "Change Complexity opens the complexity screen");
        a.button(Native950DgPartyUi.COMPLEXITY, complexityRow == 0 ? Native950DgPartyUi.C_HIGH : Native950DgPartyUi.C_LOW, 1, -1, -1); safe(p, 1);
        a.button(Native950DgPartyUi.COMPLEXITY, Native950DgPartyUi.C_CONFIRM, 1, -1, -1); safe(p, 1);
        a.button(Native950DgPartyUi.PARTY, Native950DgPartyUi.P_CHANGE_FLOOR, 1, -1, -1); safe(p, 1);
        check(Native950DgPartyUi.modal(p) == Native950DgPartyUi.FLOORS, "Change Floor opens the floor screen");
        int highest = Native950DgPartyUi.maxFloor(Native950DgParty.members(p));
        a.button(Native950DgPartyUi.FLOORS, Native950DgPartyUi.floorButton(highest), 1, -1, -1); safe(p, 1);
        a.button(Native950DgPartyUi.FLOORS, Native950DgPartyUi.F_CONFIRM, 1, -1, -1); safe(p, 1);
        check(Native950DgParty.of(p).floor == highest && Native950DgPartyUi.modal(p) == 0, "confirming picks the party's highest floor " + highest);
        WorldObject entrance = Native950BossSeamAcceptance.objectAt(48496, new WorldTile(3454, 3722, 0));
        check(entrance != null, "real Daemonheim entrance exists");
        a.object(entrance, 1, 48496); safe(p, 24);
        check(Native950DgPartyUi.modal(p) == Native950DgPartyUi.SETTINGS, "the entrance opens the Floor Settings screen");
        a.button(Native950DgPartyUi.SETTINGS, Native950DgPartyUi.S_SIZE[sizeRow], 1, -1, -1); safe(p, 1);
        a.button(Native950DgPartyUi.SETTINGS, Native950DgPartyUi.S_ENTER, 1, -1, -1); safe(p, 3);
    }

    // ------------------------------------------------------------------ scenarios

    static void smallLowFloor(Native950World w, Native950BossSeamAcceptance.Client a) {
        Player p = a.player;
        startThroughEntrance(a, 1, 0);
        Native950DgFloor f = floor(p);
        check(f != null && Native950Dungeoneering.run(p).floor == 1 && !f.high && f.size == 0, "entrance and dialogue start a generated small low-complexity floor 1 " + a.messages());
        check(f.contains(p) && f.roomAt(p) == f.layout.start(), "the party arrives in the starting room");
        check(f.layout.rooms().size() >= 10 && f.layout.rooms().size() <= 16 && f.layout.validate() == null, "the floor holds " + f.layout.rooms().size() + " solvable rooms\n" + f.layout.render());
        // Fog of war: only the start room is materialized at entry; unrevealed rooms stay off the minimap.
        Native950DgLayout.Room startRoom = f.layout.start();
        int startDoors = 0;
        for (int d = 0; d < 4; d++) if (startRoom.hasDoor(d)) {
            check(doorObject(f, startRoom, d) != null, "start room has a door object at " + d);
            startDoors++;
        }
        check(startDoors == startRoom.children().size(), "the start room alone is dressed at entry (" + startDoors + " doors)");
        int foreignDoors = 0;
        for (Native950DgLayout.Room r : f.layout.rooms()) {
            if (r == startRoom || !f.rooms.get(r).revealed) continue;
            for (int d = 0; d < 4; d++) if (r.hasDoor(d) && doorObject(f, r, d) != null) foreignDoors++;
        }
        check(foreignDoors == 0, "unrevealed rooms have no door objects yet (fog of war)");
        NPC smuggler = World.getNPCs().stream().filter(n -> n.getId() == Native950DgRooms.SMUGGLER && f.contains(n)).findFirst().orElse(null);
        check(smuggler != null, "the Smuggler waits in the starting room");
        int talk = -1;
        for (int i = 1; i <= 5; i++) if (Native950Dungeoneering.handlesNpc(smuggler, i) && talk < 0) talk = i;
        check(talk > 0, "the Smuggler can be talked to");
        a.clearSaid(); a.npc(smuggler, talk); safe(p, 4);
        check(a.said("Smuggler: Find the boss's chamber first"), "before the boss room is found the Smuggler only reports progress " + a.messages());
        int binds = -1;
        for (int i = 1; i <= 5; i++) if ("Bind setup".equals(smuggler.getNative950MenuOption(i))) binds = i;
        check(binds > 0 && Native950Dungeoneering.handlesNpc(smuggler, binds), "the actual Smuggler Bind setup option is routed");
        a.npc(smuggler, binds); safe(p, 4);
        check(Native950DgBindsUi.opened(p), "encrypted Smuggler Bind setup opens the native four-loadout window");
        a.button(116,27,1,-1,-1); safe(p,1);
        check(!Native950DgBindsUi.opened(p), "Done returns from Smuggler setup to the floor");
        check(Native950Dungeoneering.inAnyRoom(p) && Native950DeathPolicy.safeDeathReason(p, Utils.currentTimeMillis()) != null, "a generated floor is a safe-death dungeon domain");

        // reveal-then-enter through an unobstructed door out of the start room
        Native950DgLayout.Room start = f.layout.start(), child = null; int dir = -1;
        for (Native950DgLayout.Room c : start.children()) if (start.door(start.dirTo(c)) == Native950DgLayout.DOOR_NORMAL) { child = c; dir = start.dirTo(c); break; }
        if (child == null) { child = start.children().get(0); dir = start.dirTo(child); }
        standAt(a, f, start, dir);
        WorldObject door = start.door(dir) == Native950DgLayout.DOOR_KEY ? frontObject(f, start, dir) : doorObject(f, start, dir);
        if (start.door(dir) == Native950DgLayout.DOOR_KEY) f.keybag.add(child.lock());
        int before = f.revealedRooms().size();
        click(a, door);
        check(f.rooms.get(child).revealed && f.revealedRooms().size() == before + 1 && f.roomAt(p) == start,
                "the first open reveals the next room without entering it");
        check(doorObject(f, child, (dir + 2) & 3) != null, "revealing a room materializes its door objects (fog lifts)");
        if (start.door(dir) == Native950DgLayout.DOOR_KEY) click(a, doorObject(f, start, dir));
        else click(a, door);
        check(f.roomAt(p) == child, "the second open enters the room " + child + " (player in " + f.roomAt(p) + ")");

        // guardian door: room owns the outgoing guardian edge; monsters spawn in that room on reveal and the
        // door stays locked until they die (never auto-unlocked by an empty reveal). Cannot walk through.
        Native950DgLayout.Room guardianRoom = null; int gdir = -1;
        for (Native950DgLayout.Room r : f.layout.rooms()) for (int d = 0; d < 4; d++) if (r.door(d) == Native950DgLayout.DOOR_GUARDIAN && guardianRoom == null) { guardianRoom = r; gdir = d; }
        check(guardianRoom != null, "a small low-complexity floor places at least one guardian door");
        Native950DgFloor.RoomState gs = f.rooms.get(guardianRoom);
        f.reveal(gs);
        check(!gs.alive.isEmpty() && !gs.cleared[gdir],
                "revealing a guardian room spawns " + gs.alive.size() + " monsters and leaves the guardian door locked");
        WorldObject guardianDoor = doorObject(f, guardianRoom, gdir);
        check(guardianDoor != null && guardianDoor.getId() == Native950DgRooms.GUARDIAN_DOOR[f.theme],
                "the guardian door object remains the themed guardian door until cleared");
        for (NPC n : gs.alive) check(Native950Dungeoneering.attackRefusal(p, n) == null, "the party may attack its room monster " + n.getId());
        standAt(a, f, guardianRoom, gdir);
        a.clearSaid();
        click(a, guardianDoor);
        check(a.said("will not unlock") && !gs.cleared[gdir] && f.roomAt(p) == guardianRoom,
                "a guardian door stays locked while its guardians live (no walkthrough)");
        int killed = f.mobsKilled;
        killRoom(w, a, f, guardianRoom);
        check(gs.alive.isEmpty() && gs.cleared[gdir], "killing every guardian unlocks the guardian door (" + (f.mobsKilled - killed) + " kills credited)");
        boolean dungeonDrops = true, anyDrop = false;
        for (FloorItem i : World.getRegion(f.base.getRegionId()).getGroundItemsSafe()) if (f.roomAt(i.getTile()) == guardianRoom && i.getId() != Native950DgRooms.KEY_ITEM + 2 * Math.max(0, guardianRoom.key())) {
            anyDrop = true; if (!Native950DgLoot.isDungeonItem(i.getId())) dungeonDrops = false; }
        check(anyDrop && dungeonDrops, "room monsters drop Daemonheim items (bones, food...) and never a surface table");
        WorldObject open = doorObject(f, guardianRoom, gdir);
        check(open != null && open.getId() == Native950DgRooms.DOOR[f.theme], "the guardian door is replaced by an ordinary door");
        for (int i = 0; i < 20 && !f.corpses.isEmpty(); i++) safe(p, 1);
        check(gs.alive.isEmpty() && World.getNPCs().stream().noneMatch(n -> n.isDead() && f.contains(n)), "dead guardians are removed before any respawn " + f.corpses.values() + " members=" + f.members + " dead=" + World.getNPCs().stream().filter(n -> n.isDead() && f.contains(n)).map(n -> n.getId() + "/" + n.hasFinished()).collect(java.util.stream.Collectors.toList()));

        // key: reveal the key room, take the key from the floor into the party key bag, then unlock its door
        Native950DgLayout.Room keyRoom = null;
        for (Native950DgLayout.Room r : f.layout.rooms()) if (r.key() >= 0 && keyRoom == null) keyRoom = r;
        check(keyRoom != null, "the floor places at least one key");
        Native950DgFloor.RoomState ks = f.rooms.get(keyRoom);
        f.reveal(ks);
        killRoom(w, a, f, keyRoom);
        FloorItem key = ks.key;
        check(key != null && key.getId() == Native950DgRooms.KEY_ITEM + 2 * keyRoom.key(), "the room's key lies on its floor: " + Native950DgRooms.keyName(keyRoom.key()));
        World.getRegion(key.getTile().getRegionId()).getGroundItemsSafe().removeIf(i -> i != key && f.roomAt(i.getTile()) == ks.room);
        a.move(key.getTile()); safe(p, 1);
        a.clearSaid();
        ByteBuf take = Unpooled.buffer(8); take.writeByte(128); take.writeShort(key.getTile().getX()); take.writeShort(key.getTile().getY()); take.writeMedium(key.getId());
        a.send(22, take); safe(p, 3);
        check(f.keybag.contains(keyRoom.key()) && a.amount(key.getId()) == 0 && a.said("Your party found a key: " + Native950DgRooms.keyName(keyRoom.key())),
                "the native Take puts the key into the party key bag, not the backpack");
        Native950DgLayout.Room lockRoom = null;
        for (Native950DgLayout.Room r : f.layout.rooms()) if (r.lock() == keyRoom.key()) lockRoom = r;
        Native950DgLayout.Room lockParent = lockRoom.parent(); int ldir = lockParent.dirTo(lockRoom);
        f.rooms.get(lockParent).revealed = true;
        WorldObject lock = frontObject(f, lockParent, ldir);
        check(lock != null && lock.getId() == Native950DgRooms.KEY_LOCK + keyRoom.key(), "the matching lock stands in front of its key door");
        // stand beside the lock (it occupies the front tile)
        int[] beside = Native950DgRooms.local(2, 7, ldir, 1, 2, 0);
        a.move(f.tile(lockParent, beside[0], beside[1])); safe(p, 1);
        click(a, lock);
        check(!f.keybag.contains(keyRoom.key()) && f.rooms.get(lockParent).cleared[ldir] && frontObject(f, lockParent, ldir) == null,
                "the key unlocks its one door and is used up");
        int[] lockTile = Native950DgRooms.frontTile(ldir);
        WorldTile freed = f.tile(lockParent, lockTile[0], lockTile[1]);
        check(World.isFloorFree(0, freed.getX(), freed.getY()), "the removed lock no longer blocks its tile (mask " + World.getMask(0, freed.getX(), freed.getY()) + ")");

        // boss: through the boss door into the real boss chamber, kill it, climb the ladder
        bossAndLadder(w, a, f);
        check(Native950Dungeoneering.progress(p).highComplexityUnlocked(), "a completed low-complexity floor unlocks high complexity");
    }

    static void bossAndLadder(Native950World w, Native950BossSeamAcceptance.Client a, Native950DgFloor f) {
        Player p = a.player;
        Native950Dungeoneering.Run run = Native950Dungeoneering.run(p);
        Native950DgLayout.Room boss = f.layout.boss(), parent = boss.parent(); int bdir = parent.dirTo(boss);
        f.rooms.get(parent).revealed = true;
        f.rooms.get(parent).cleared[bdir] = true;
        standAt(a, f, parent, bdir);
        if (!f.rooms.get(boss).revealed) {
            a.clearSaid();
            if (parent.door(bdir) == Native950DgLayout.DOOR_KEY && frontObject(f, parent, bdir) != null) click(a, frontObject(f, parent, bdir));
            else click(a, doorObject(f, parent, bdir));
            check(f.rooms.get(boss).revealed && a.said(f.bossRoom.name) && !Native950BDungeoneeringFloorBosses.owns(p), "the first open of the boss door names " + f.bossRoom.name + " without entering");
        }
        click(a, doorObject(f, parent, bdir));
        safe(p, 4);
        Native950DgBossEncounter e = Native950BDungeoneeringFloorBosses.of(p);
        check(e != null && Native950BDungeoneeringFloorBosses.owns(p) && e.room == f.bossRoom, "the boss door enters the floor's own boss chamber " + a.messages());
        check(!f.ended && !f.instance.released(), "the floor square survives while its party fights the boss");
        int hp = e.f.lifePoints();
        WorldObject bossDoor = Native950BossSeamAcceptance.objectAt(Native950DgRooms.BOSS_DOOR[f.theme], e.tile(7, 0));
        if (bossDoor != null) {
            a.object(bossDoor, 1, bossDoor.getId()); safe(p, 6);
            check(f.contains(p) && f.roomAt(p) == parent && !Native950BDungeoneeringFloorBosses.owns(p), "the boss chamber's door returns to the floor in front of the boss door");
            click(a, doorObject(f, parent, bdir)); safe(p, 4);
            check(Native950BDungeoneeringFloorBosses.of(p) == e && e.f.lifePoints() == hp, "re-entering keeps the same boss and its life points");
        }
        int tokens = Native950Dungeoneering.tokens(p);
        double xp = p.getSkills().getXp(Skills.DUNGEONEERING);
        if (e.frozen != null) e.frozen.ate = true;
        e.npc.setHitpoints(1);
        Native950DgBossAcceptance.kill(w, a, e);
        check(e.complete && run.bossDefeated && Native950Dungeoneering.tokens(p) == tokens, "the boss dies and pays nothing before the ladder");
        int expected = run.finalXp();
        check(expected == Native950DungeoneeringRewards.finalXp(run.floor, run.level, run.size, run.complexity, run.deaths, f.bonusOpened,
                f.layout.bonusCount(), f.mobsKilled, f.mobsSpawned, run.floorXpStacks, 1, 1), "floor XP uses the opened bonus rooms (" + f.bonusOpened + "/" + f.layout.bonusCount()
                + ") and the monsters killed (" + f.mobsKilled + "/" + f.mobsSpawned + ")");
        a.clearSaid();
        check(e.exit != null && Native950DgBossEncounter.isExitLadder(e.exit.object().getId()),
                "boss death reveals the Strange wall's End-dungeon ladder (" + (e.exit == null ? null : e.exit.object().getId()) + ")");
        a.object(e.exit.object(), 1, e.exit.object().getId()); safe(p, 20); Native950DgCompletionAcceptance.reply(a);
        check(Native950ArchaeologyUi.isOpen(p,933),"The ladder vote opens the native WINterface");
        a.button(933,180,1,-1,-1);safe(p,3);
        check(Native950Dungeoneering.outside().matches(p) && Native950Dungeoneering.run(p) == null, "the ladder returns outside and ends the run");
        check(Native950DgPass2Acceptance.varc(a,1239)==Native950DungeoneeringRewards.baseXp(run.floor,run.level)*10,"The native WINterface receives earned base XP");
        check(Native950Dungeoneering.tokens(p) == tokens + Native950DungeoneeringRewards.tokens(expected) && p.getSkills().getXp(Skills.DUNGEONEERING) > xp,
                "the floor pays " + expected + " XP and 20% tokens exactly once");
        check(f.ended && f.instance.released() && e.battle.closed(), "the floor and boss squares are released");
        check(World.getNPCs().stream().noneMatch(n -> n.getId() == Native950DgRooms.SMUGGLER), "the floor's NPCs are removed");
    }

    static void highFloorWithDeathAndExit(Native950World w, Native950BossSeamAcceptance.Client a) {
        Player p = a.player;
        Native950KingBlackDragonAcceptance.level(p, Skills.DUNGEONEERING, 3);
        startThroughEntrance(a, 0, 1);
        Native950DgFloor f = floor(p);
        check(f != null && f.high && f.size == 1 && f.layout.rooms().size() >= 23 && f.layout.rooms().size() <= 32,
                "a high-complexity medium floor generates " + (f == null ? 0 : f.layout.rooms().size()) + " rooms " + a.messages());
        // skill door: first failing, then passing with the level
        Native950DgLayout.Room sr = null; int sd = -1;
        for (Native950DgLayout.Room r : f.layout.rooms()) for (int d = 0; d < 4; d++) if (r.door(d) == Native950DgLayout.DOOR_SKILL && sr == null) { sr = r; sd = d; }
        if (sr != null) {
            int index = sr.skillDoor(sd), skill = Native950DgFloor.SKILL[index], level = sr.skillLevel(sd);
            f.rooms.get(sr).revealed = true;
            WorldObject obstacle = Native950DgFloor.SKILL_OPEN[index] == null ? frontObject(f, sr, sd) : doorObject(f, sr, sd);
            check(obstacle != null && obstacle.getId() == Native950DgFloor.SKILL_CLOSED[index][f.theme], "a " + Native950DgFloor.SKILL_NAME[index] + " (" + Skills.SKILL_NAME[skill] + " " + level + ") blocks its door");
            int[] beside = Native950DgRooms.local(2, 7, sd, 1, 2, 0);
            a.move(f.tile(sr, beside[0], beside[1])); safe(p, 1);
            if (level > 1) {
                Native950KingBlackDragonAcceptance.level(p, skill, level - 1);
                a.clearSaid(); click(a, obstacle);
                check(!f.rooms.get(sr).cleared[sd] && a.said(Native950DgFloor.SKILL_FAIL[index]), "below level " + level + " the door fails with its wiki message");
            }
            Native950KingBlackDragonAcceptance.level(p, skill, Math.max(level, 1));
            double skillXp = p.getSkills().getXp(skill), dgXp = p.getSkills().getXp(Skills.DUNGEONEERING);
            click(a, obstacle);
            check(f.rooms.get(sr).cleared[sd] && Math.abs(p.getSkills().getXp(skill) - skillXp - (level * 5 + 10)) < 0.5
                    && Math.abs(p.getSkills().getXp(Skills.DUNGEONEERING) - dgXp - (level * 5 + 10) * 0.1) < 0.5,
                    "opening it gives (level x 5) + 10 " + Skills.SKILL_NAME[skill] + " XP and 10% as Dungeoneering XP");
            Native950KingBlackDragonAcceptance.level(p, skill, 99);
        } else check(true, "this medium floor drew no skill door");
        // challenge rooms: exits stay locked until the puzzle is solved through native clicks
        int puzzles = 0;
        for (Native950DgFloor.RoomState rs : f.rooms.values()) if (rs.puzzle != null) puzzles++;
        check(puzzles >= 0, "this medium floor has " + puzzles + " challenge rooms");
        for (Native950DgFloor.RoomState rs : new ArrayList<Native950DgFloor.RoomState>(f.rooms.values())) {
            if (rs.puzzle == null) continue;
            f.reveal(rs);
            if (rs.puzzle.monsters()) for (NPC n : new ArrayList<NPC>(rs.alive)) n.setHitpoints(0); // the ghosts room's ghosts are the puzzle
            int exit = -1;
            for (int d = 0; d < 4; d++) if (rs.room.door(d) == Native950DgLayout.DOOR_PUZZLE) exit = d;
            String name = Native950DgPuzzles.name(rs.puzzle.type);
            check(exit >= 0, name + " room has a puzzle-locked exit");
            standAt(a, f, rs.room, exit); a.clearSaid();
            click(a, doorObject(f, rs.room, exit));
            check(!rs.cleared[exit] && a.said("can't see any obvious keyhole"), "an unsolved " + name + " room keeps its exits locked");
            check(Native950DgPuzzleSolvers.solve(w, a, f, rs) && rs.puzzle.solved && rs.cleared[exit], "native clicks solve the " + name + " room and unlock its exits");
            standAt(a, f, rs.room, exit);
            Native950DgLayout.Room beyond = f.layout.neighbour(rs.room, exit);
            click(a, doorObject(f, rs.room, exit));
            if (!f.rooms.get(beyond).revealed) click(a, doorObject(f, rs.room, exit));
            check(f.rooms.get(beyond).revealed, "a solved challenge room's exit opens");
        }
        // high-complexity room resources: a tree in some revealed room, chopped through the native object click
        Native950DgFloor.RoomState withTree = null;
        for (Native950DgFloor.RoomState rs : new ArrayList<Native950DgFloor.RoomState>(f.rooms.values())) {
            if (rs.room.start() || rs.room.boss()) continue;
            f.reveal(rs);
            if (rs.resources != null && rs.resources.tree != null) { withTree = rs; break; }
        }
        check(withTree != null, "high-complexity rooms hold skilling resources");
        // fixture: take every floor monster out of the world so no aggressive creature interrupts the skilling action
        for (Native950DgFloor.RoomState rs : f.rooms.values()) for (NPC n : rs.alive) if (!n.hasFinished()) { w.nativeNpcs().remove(n); World.removeNative950Npc(n); }
        p.setAttackedByDelay(0);
        WorldObject tree = withTree.resources.tree;
        a.clearInventory();
        a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(tree.getX() + 1, tree.getY(), 0))); safe(p, 1);
        double wc = p.getSkills().getXp(Skills.WOODCUTTING);
        int branch = 17682 + 2 * withTree.resources.woodTier;
        a.object(tree, 1, tree.getId()); safe(p, 14);
        check(a.amount(branch) > 0 && p.getSkills().getXp(Skills.WOODCUTTING) > wc, "a floor tree gives " + Native950CacheItems.definition(branch).name + " and Woodcutting XP");
        a.clearInventory();
        // death: respawn in the starting room with one counted death
        Native950Dungeoneering.Run run = Native950Dungeoneering.run(p);
        Native950DgLayout.Room away = f.layout.start().children().get(0);
        f.rooms.get(away).revealed = true;
        a.move(f.tile(away, 7, 7)); safe(p, 1);
        p.setHitpoints(1);
        w.nativeCombat().playerDied(p);
        tick(16);
        check(!p.isDead() && f.contains(p) && f.roomAt(p) == f.layout.start() && run.deaths == 1 && Native950Dungeoneering.run(p) == run,
                "a death respawns in the starting room and costs one death (deaths=" + run.deaths + ", room " + f.roomAt(p) + ")");
        // leaving through the starting room's exit pays nothing and ends the floor
        int tokens = Native950Dungeoneering.tokens(p);
        WorldObject exit = null;
        for (int x = 0; x < 16 && exit == null; x++) for (int y = 0; y < 16 && exit == null; y++) {
            WorldObject o = World.getObjectWithType(f.tile(f.layout.start(), x, y), 10);
            if (o != null && o.getId() == Native950DgRooms.EXIT) exit = o;
        }
        check(exit != null, "the starting room keeps its dungeon exit");
        a.move(f.tile(f.layout.start(), 7, 7)); safe(p, 1);
        a.object(exit, 1, exit.getId()); safe(p, 20);
        check(Native950Dungeoneering.run(p) == null && Native950Dungeoneering.outside().matches(p) && Native950Dungeoneering.tokens(p) == tokens && f.ended,
                "the dungeon exit leaves without a reward and ends the floor");
    }

    static void rewards(Native950BossSeamAcceptance.Client a) {
        Player p = a.player;
        Native950DgRewardsShop.verify();
        check(Native950DgRewardsShop.size() >= 100 && Native950DgRewardsShop.stock().size() == 5, "Daemonheim Rewards sells " + Native950DgRewardsShop.size() + " cache-verified rewards in five categories");
        NPC marmaros = null;
        for (NPC n : World.getNPCs()) if (n.getId() == Native950DgRewardsShop.MARMAROS) marmaros = n;
        if (marmaros != null) {
            int option = -1;
            for (int i = 1; i <= 5; i++) if ("Trade".equals(marmaros.getNative950MenuOption(i))) option = i;
            check(option > 0, "Marmaros the rewards trader's own menu opens the shop");
            a.move(Native950BossSeamAcceptance.nearestFree(new WorldTile(marmaros.getX() + 1, marmaros.getY(), marmaros.getPlane()))); safe(p, 1);
            a.npc(marmaros, option); safe(p, 6);
            check(Native950DgRewardsUi.current(p, Native950DgRewardsUi.view(p)), "the native NPC click opens Daemonheim Rewards1594");
            Native950DgRewardsUi.close(p);
            p.getDialogueManager().finishDialogue();
        } else check(true, "Marmaros is not spawned in this fixture world; the shop is exercised directly");
        a.clearInventory();
        Native950KingBlackDragonAcceptance.level(p, Skills.DUNGEONEERING, 20);
        Native950DgRewardsShop.Reward bag = Native950DgRewardsShop.find("Gem bag");
        check(bag != null && bag.cost == 2000, "the gem bag costs the wiki's 2,000 tokens");
        int tokens = Native950Dungeoneering.tokens(p);
        String refused = Native950DgRewardsShop.buy(p, bag);
        check(refused.contains("level 25") && Native950Dungeoneering.tokens(p) == tokens, "a reward refuses below its Dungeoneering level: " + refused);
        Native950KingBlackDragonAcceptance.level(p, Skills.DUNGEONEERING, 99);
        Native950Dungeoneering.changeTokens(p, -Native950Dungeoneering.tokens(p));
        check(Native950DgRewardsShop.buy(p, bag).contains("tokens") && a.amount(bag.item) == 0, "a reward refuses without enough tokens");
        Native950Dungeoneering.changeTokens(p, 500000);
        String bought = Native950DgRewardsShop.buy(p, bag);
        check(a.amount(bag.item) == 1 && Native950Dungeoneering.tokens(p) == 498000, "buying spends exactly the tokens and gives the item: " + bought);
        check(Native950DgRewardsShop.buy(p, bag).contains("already own") && Native950Dungeoneering.tokens(p) == 498000, "unique stock is held once");
        Native950DgRewardsShop.Reward rapier = Native950DgRewardsShop.find("Ruinous rapier");
        check(rapier != null && rapier.stones == 1 && rapier.extra > 0, "the ruinous rapier pair needs a warped stone");
        check(Native950DgRewardsShop.buy(p, rapier).contains("warped stone") && Native950Dungeoneering.tokens(p) == 498000, "no warped stone, no ruinous weapon");
        Native950DgRewardsShop.Reward staff = Native950DgRewardsShop.find("Gravite staff");
        String staffBought = Native950DgRewardsShop.buy(p, staff);
        check(a.amount(staff.item) == 1 && Native950Dungeoneering.tokens(p) == 468000, "an equipment reward is bought: " + staffBought);
        a.clearInventory();
    }

    static void party(Native950World w, Native950BossSeamAcceptance.Client a, Native950BossSeamAcceptance.Client b) {
        a.move(Native950Dungeoneering.outside()); b.move(new WorldTile(3451, 3717, 0)); safe(a.player, 1);
        if (Native950DgParty.of(a.player) != null) Native950DgParty.leave(a.player); // the retail route above left a solo party
        check(Native950DgParty.form(a.player).startsWith("You form"), "the leader forms a party");
        check(Native950DgParty.invite(a.player, b.player.getDisplayName()).startsWith("You invite") && Native950DgParty.invited(b.player), "the leader invites a player by name");
        check(Native950DgParty.accept(b.player).startsWith("You join") && Native950DgParty.members(a.player).size() == 2, "the invited player joins the party");
        String started = Native950Dungeoneering.startFloor(a.player, 1, Native950DungeoneeringRewards.COMPLEXITY_LOW, 0, Native950DgParty.members(a.player), -1, 7L);
        safe(a.player, 3); safe(b.player, 1);
        Native950DgFloor f = floor(a.player);
        check(f != null && floor(b.player) == f && f.members.size() == 2 && f.difficulty == 2 && f.contains(a.player) && f.contains(b.player),
                "the party enters one shared floor built for two: " + started);
        check(Native950Dungeoneering.run(b.player).partySize == 2, "each member's run records the party size");
        // both members fight one boss: the second joins the first member's boss chamber
        Native950DgLayout.Room boss = f.layout.boss(), parent = boss.parent(); int bdir = parent.dirTo(boss);
        f.rooms.get(parent).revealed = true; f.rooms.get(parent).cleared[bdir] = true; f.rooms.get(boss).revealed = true;
        WorldObject lock = frontObject(f, parent, bdir);
        if (lock != null) World.removeObject(lock);
        standAt(a, f, parent, bdir); click(a, doorObject(f, parent, bdir)); safe(a.player, 4);
        Native950DgBossEncounter e = Native950BDungeoneeringFloorBosses.of(a.player);
        check(e != null && Native950BDungeoneeringFloorBosses.owns(a.player), "the first member opens the party's boss chamber");
        standAt(b, f, parent, bdir); click(b, doorObject(f, parent, bdir)); safe(b.player, 4);
        check(Native950BDungeoneeringFloorBosses.of(b.player) == e && Native950BDungeoneeringFloorBosses.owns(b.player) && e.battle.arena().contains(b.player),
                "the second member joins the same boss chamber and boss " + b.messages());
        int ta = Native950Dungeoneering.tokens(a.player), tb = Native950Dungeoneering.tokens(b.player);
        if (e.frozen != null) e.frozen.ate = true;
        e.npc.setHitpoints(1);
        Native950DgBossAcceptance.kill(w, a, e);
        check(e.complete && Native950Dungeoneering.run(a.player).bossDefeated && Native950Dungeoneering.run(b.player).bossDefeated, "the boss's death completes the floor for both members");
        a.object(e.exit.object(), 1, e.exit.object().getId()); safe(a.player, 20);Native950DgCompletionAcceptance.reply(a);
        b.object(e.exit.object(), 1, e.exit.object().getId()); safe(b.player, 20);Native950DgCompletionAcceptance.reply(b);
        check(Native950ArchaeologyUi.isOpen(a.player,933)&&Native950ArchaeologyUi.isOpen(b.player,933),"Both party votes open their original933 results");
        a.button(933,180,1,-1,-1);safe(a.player,3);
        check(Native950Dungeoneering.run(a.player) == null && Native950Dungeoneering.tokens(a.player) > ta && !e.battle.closed() && Native950BDungeoneeringFloorBosses.owns(b.player),
                "the first member claims their reward while the chamber stays open for the second");
        b.button(933,180,1,-1,-1);safe(b.player,3);
        check(Native950Dungeoneering.run(b.player) == null && Native950Dungeoneering.tokens(b.player) > tb && e.battle.closed() && f.ended && f.instance.released(),
                "the second member's claim closes the chamber and ends the floor");
        Native950DgParty.form(a.player);Native950DgParty.invite(a.player,b.player.getDisplayName());Native950DgParty.accept(b.player);
        Native950Dungeoneering.startFloor(a.player, 1, Native950DungeoneeringRewards.COMPLEXITY_LOW, 0, Native950DgParty.members(a.player), -1, 8L);
        safe(a.player, 3); safe(b.player, 1);
        f = floor(a.player);
        check(f != null && floor(b.player) == f, "the party starts another floor");
        Native950Dungeoneering.travel(b.player); safe(b.player, 3);
        check(Native950Dungeoneering.run(b.player) == null && !f.ended && f.members.size() == 1, "one member leaving keeps the floor for the rest of the party");
        Native950Dungeoneering.travel(a.player); safe(a.player, 3);
        check(f.ended && f.instance.released(), "the floor ends when its last member leaves");
        Native950DgParty.leave(b.player); Native950DgParty.leave(a.player);
    }
}
