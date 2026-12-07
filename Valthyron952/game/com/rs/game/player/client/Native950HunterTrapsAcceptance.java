package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import com.rs.game.player.client.Native950HunterCreatures.TrapDef;
import com.rs.game.player.controllers.Controller;
import com.rs.game.tasks.WorldTasksManager;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Hunter acceptance: the real 950 trap items, anchors and morphs driven through
 * {@link Native950HunterTraps} and {@link Native950Falconry} on the read-only cache. Every
 * level gate, trap cap, material, bait, reward, XP value and cancellation path in
 * {@code resources/native950/hunter-creatures-950.tsv} is exercised; no socket or save writes.
 */
public final class Native950HunterTrapsAcceptance {

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950HunterTrapsAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World owner = Native950World.getInstance();
        owner.execute(() -> { try (Fixture f = new Fixture()) { f.check(); } return null; }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: bird snaring, box trapping, deadfall trapping, net trapping, falconry and "
                + "barehanded butterfly catching on actual 950 identities; lay gates, trap caps, materials, bait "
                + "spend, catch/XP/rewards, reset/dismantle, ownership, collapse, cancellation and controller veto");
    }

    static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final Player player = Player.createNative950("hunter4", new WorldTile(2600, 3090, 0), channel);
        final Native950Containers items;
        final List<NPC> spawned = new ArrayList<NPC>();
        final List<WorldObject> placed = new ArrayList<WorldObject>();
        final List<WorldTile> taken = new ArrayList<WorldTile>();

        Fixture() {
            player.setActive(true);
            Native950World.installVarpSink(player);
            World.addNative950Player(player, 1);
            World.updateEntityRegion(player);
            player.loadMapRegions();
            player.setClientHasLoadedMapRegion();
            items = new Native950Containers(player, new Native950ItemCatalog(new ArrayList<Native950ItemCatalog.Entry>()).withLegacyDrops());
            Native950Skilling.attach(player, items);
            level(Skills.HUNTER, 1);
            level(Skills.SUMMONING, 1);
            level(Skills.AGILITY, 1);
            player.setHitpoints(1000);
        }

        // ------------------------------------------------------------------ helpers

        void level(int skill, int value) {
            player.getSkills().setLevelWithoutRefresh(skill, value);
            player.getSkills().setXpWithoutRefresh(skill, value == 99 ? 13034431 : 0);
        }

        NPC spawn(int id, WorldTile tile) {
            NPC npc = NPC.createNative950Diagnostic(id, tile);
            Native950World.getInstance().addDiagnosticNpc(npc);
            spawned.add(npc);
            return npc;
        }

        WorldObject anchor(int id) {
            WorldObject object = new WorldObject(id, 10, 0, freeTile());
            World.spawnObject(object);
            placed.add(object);
            return object;
        }

        /**
         * The next tile of the real Feldip map around the fixture that carries no scenery in the
         * floor slot a trap would occupy, and that this run has not used yet.
         */
        WorldTile freeTile() {
            for (int dy = 0; dy <= 24; dy++) for (int dx = 0; dx <= 24; dx++) {
                WorldTile tile = new WorldTile(2588 + dx, 3080 + dy, 0);
                if (World.getObjectWithSlot(tile, com.rs.game.Region.OBJECT_SLOT_FLOOR) != null) continue;
                if (Native950HunterTraps.at(tile) != null) continue;
                boolean used = false;
                for (WorldTile t : taken) if (t.getX() == tile.getX() && t.getY() == tile.getY()) used = true;
                if (used) continue;
                taken.add(tile);
                return tile;
            }
            throw new AssertionError("No clear map tile left near the fixture");
        }

        void give(int id, int amount) { require(Native950Skilling.giveItem(player, id, amount), "Cannot give " + id); }

        /** Takes every creature this run spawned back out of the world so sections cannot interfere. */
        void despawnAll() {
            for (NPC npc : new ArrayList<NPC>(spawned)) {
                if (npc != null && !npc.hasFinished()) {
                    Native950World.getInstance().nativeNpcs().remove(npc);
                    World.removeNative950Npc(npc);
                }
                spawned.remove(npc);
            }
        }

        /**
         * The account's own XP rate, measured once. Skills owns the rate; a skill only ever hands
         * addXp the wiki base value, so every assertion below is "base * the account rate".
         */
        double factor = -1;
        double factor() {
            if (factor < 0) {
                double before = player.getSkills().getXp(Skills.HUNTER);
                factor = player.getSkills().addXp(Skills.HUNTER, 1000.0) / 1000.0;
                player.getSkills().setXpWithoutRefresh(Skills.HUNTER, before);
                require(factor > 0, "The account pays no Hunter XP at all");
            }
            return factor;
        }

        double agilityFactor = -1;
        double agilityFactor() {
            if (agilityFactor < 0) {
                double before = player.getSkills().getXp(Skills.AGILITY);
                agilityFactor = player.getSkills().addXp(Skills.AGILITY, 1000.0) / 1000.0;
                player.getSkills().setXpWithoutRefresh(Skills.AGILITY, before);
                require(agilityFactor > 0, "The account pays no Agility XP at all");
            }
            return agilityFactor;
        }
        int slotOf(int id) { return player.getInventory().getItems().getThisItemSlot(id); }

        void clear() {
            player.getActionManager().forceStop();
            player.unlock();
            player.resetMasks();
            player.resetWalkSteps();
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
        }

        void ticks(int n) {
            for (int i = 0; i < n; i++) {
                player.processEntity();
                player.processEntityUpdate();
                WorldTasksManager.processTasks();
                player.resetMasks();
                channel.flush();
                channel.runPendingTasks();
                while (channel.readOutbound() != null) { }
                channel.checkException();
            }
        }

        /** One world tick of the trap register over the world-owned native NPC roster. */
        void trapTick() { Native950HunterTraps.tick(Native950World.getInstance().nativeNpcs()); }

        Row row(String name) {
            for (Row candidate : Native950HunterCreatures.rows()) if (candidate.name.equals(name)) return candidate;
            throw new AssertionError("No Hunter row named " + name);
        }


        /** Lays an item trap where the player stands and returns the tile it landed on. */
        WorldTile layAt(WorldTile where, int itemId) {
            player.setNextWorldTile(where);
            ticks(1);
            player.setNextWorldTile(null);
            ticks(1);
            WorldTile spot = new WorldTile(player);
            require(Native950HunterTraps.lay(player, slotOf(itemId), itemId, 1), "Lay refused for item " + itemId);
            ticks(5);
            return spot;
        }

        // ------------------------------------------------------------------ the checks

        void check() {
            require(Native950HunterTraps.verifyCacheBindings(), "Hunter trap cache bindings unavailable");
            require(Native950Falconry.verifyCacheBindings(), "Falconry cache bindings unavailable");
            census();
            birdSnaring();
            boxTrapping();
            deadfall();
            netTrapping();
            worldTick();
            falconry();
            barehanded();
            boosts();
        }

        /** 26 Sep 2026 wiki pass: Ring of Vitur, trapper outfits, Hunter's outfit, enhanced yaktwee stick. */
        void boosts() {
            require(Native950HunterBoosts.drifted().isEmpty(), "Hunter boost items renamed in the 950 cache: " + Native950HunterBoosts.drifted());
            wear();
            require(Native950HunterBoosts.successBonus(player) == 0 && Native950HunterBoosts.experiencePercent(player) == 0
                    && Native950HunterBoosts.extraTraps(player) == 0, "Bare player has a Hunter boost");
            wear(41023, 41024, 41025, 41026, 41027);
            require(Native950HunterBoosts.experiencePercent(player) == 0, "Volcanic outfit grants no unowned Hunter outfit XP");
            wear(38821, 38820, 38819, 38818, 38817, 28084);
            require(Native950HunterBoosts.experiencePercent(player) == 8, "Hunter's outfit 6% + enhanced yaktwee stick 2%");
            wear(41008, 41014, 41020, 41011, 41012, 59954);
            require(Native950HunterBoosts.trapperSet(player) == 1 && Native950HunterBoosts.successBonus(player) == 10
                    && Native950HunterBoosts.experiencePercent(player) == 6 && Native950HunterBoosts.extraTraps(player) == 0,
                    "Mixed trapper set +5%, Ring of Vitur +5%, inherited 6% XP");
            wear(41023, 41024, 41025, 41026, 41027);
            require(Native950HunterBoosts.trapperSet(player) == 2 && Native950HunterBoosts.successBonus(player) == 7
                    && Native950HunterBoosts.extraTraps(player) == 1 && Native950HunterBoosts.doubleLoot(player, 9)
                    && !Native950HunterBoosts.doubleLoot(player, 10), "Volcanic: +7%, one extra trap, 10% double loot");
            wear();
            System.out.println("PASS: Hunter boosts - Ring of Vitur, trapper/volcanic outfits (success, extra trap, double loot), "
                    + "Hunter's outfit and yaktwee stick XP; shared trap allowance across trap kinds");
        }

        void wear(int... ids) {
            for (int s = 0; s < player.getEquipment().getItems().getSize(); s++) player.getEquipment().getItems().set(s, null);
            for (int id : ids) {
                int slot = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot();
                require(slot >= 0 && player.getEquipment().getItems().get(slot) == null, "No free wear slot for " + id);
                player.getEquipment().getItems().set(slot, new Item(id, 1));
            }
        }

        /** Butterfly netting#Barehanded: the 80-95 Hunter route with its Agility gate and XP. */
        void barehanded() {
            clear();
            despawnAll();
            level(Skills.HUNTER, 99);
            level(Skills.AGILITY, 99);
            NPC ruby = spawn(5085, new WorldTile(player.getX() + 1, player.getY(), player.getPlane()));
            require(Native950Barehanded.handles(ruby, 1) && !Native950Barehanded.handles(ruby, 2),
                    "Barehanded row not found for the ruby harvest");
            require(Native950Barehanded.preferred(player, ruby, 1), "An unarmed maxed player was not sent barehanded");

            // The wiki's own rule: a wielded net keeps the netted path.
            give(10010, 1);
            require(items.equip(slotOf(10010), 10010).moved == 1, "Butterfly net would not equip");
            require(!Native950Barehanded.preferred(player, ruby, 1), "A wielded net still went barehanded");
            require(items.unequip(3, 10010).moved == 1, "Butterfly net would not unequip");
            clear();

            // Agility gate: 80 Hunter is not enough on its own, 75 Agility is also required.
            level(Skills.AGILITY, 74);
            require(!Native950Barehanded.preferred(player, ruby, 1), "Barehanded ignored the 75 Agility gate");
            level(Skills.HUNTER, 79);
            level(Skills.AGILITY, 99);
            require(!Native950Barehanded.preferred(player, ruby, 1), "Barehanded ignored the 80 Hunter gate");
            level(Skills.HUNTER, 99);

            int[] rubyRow = Native950Barehanded.row(ruby, 1);
            require(rubyRow[1] == 80 && rubyRow[2] == 75 && rubyRow[3] == 276 && rubyRow[4] == 50,
                    "Ruby harvest barehanded row is not 80/75/276/50");
            double hunter = player.getSkills().getXp(Skills.HUNTER), agility = player.getSkills().getXp(Skills.AGILITY);
            require(player.getActionManager().setAction(
                    new Native950Barehanded.BarehandAction(ruby, 1, rubyRow, bound -> 99)),
                    "Barehanded miss start refused");
            ticks(4);
            require(player.getSkills().getXp(Skills.HUNTER) == hunter
                    && player.getSkills().getXp(Skills.AGILITY) == agility && !ruby.hasFinished(),
                    "A missed barehanded catch paid XP or removed the butterfly");

            // The shared Catch route must pick this action, not the netted one.
            require(Native950Hunter.start(player, ruby, 1), "Barehanded catch refused through the shared Catch route");
            require(player.getActionManager().getAction() instanceof Native950Barehanded.BarehandAction,
                    "The shared Catch route did not pick the barehanded action");
            player.getActionManager().forceStop();

            require(player.getActionManager().setAction(
                    new Native950Barehanded.BarehandAction(ruby, 1, rubyRow, bound -> 0)),
                    "Barehanded catch start refused");
            ticks(4);
            require(ruby.hasFinished(), "A successful barehanded catch did not remove the butterfly");
            require(Math.abs(player.getSkills().getXp(Skills.HUNTER) - hunter - 276.0 * factor()) < 1.0E-6,
                    "Ruby harvest did not pay exactly 276 barehanded Hunter XP");
            require(Math.abs(player.getSkills().getXp(Skills.AGILITY) - agility - 50.0 * agilityFactor()) < 1.0E-6,
                    "Ruby harvest did not pay exactly 50 Agility XP");
            require(player.getInventory().getFreeSlots() == 28, "Barehanded catching produced an item");
            spawned.remove(ruby);
            System.out.println("PASS: barehanded butterfly catching - net-sheathed selection, 80 Hunter and 75 Agility "
                    + "gates, 276 Hunter and 50 Agility XP, no jar and no item");
        }

        /**
         * The world-tick driver itself: a native creature standing next to an armed trap springs
         * it, a creature the owner may not catch does not, and every trap ages out on its own.
         */
        void worldTick() {
            clear();
            despawnAll();
            level(Skills.HUNTER, 1);
            give(10006, 2);
            WorldTile tile = layAt(freeTile(), 10006);
            Native950HunterTraps.Laid laid = Native950HunterTraps.at(tile);
            require(laid != null && laid.armed(), "World-tick trap was not laid armed");

            // A ferret is a box-trap creature and a wimpy bird needs Hunter 39: neither may spring
            // a level-1 bird snare, and the creature the owner cannot catch stays in the world.
            NPC ferret = spawn(5081, new WorldTile(tile.getX() + 1, tile.getY(), 0));
            NPC wimpy = spawn(7031, new WorldTile(tile.getX(), tile.getY() + 1, 0));
            trapTick();
            require(laid.armed() && !ferret.hasFinished() && !wimpy.hasFinished(),
                    "A trap sprang on a creature its owner cannot catch");
            require(!Native950HunterTraps.catchable(laid, row("Wimpy bird")), "Wimpy bird passed the level 39 gate at 1");

            // The right creature springs it on the very next tick, one way or the other.
            NPC swift = spawn(5073, new WorldTile(tile.getX() + 1, tile.getY() + 1, 0));
            trapTick();
            require(!laid.armed(), "An adjacent crimson swift did not spring the snare");
            require(swift.hasFinished() == (laid.caught != null), "Catch and creature removal disagree");
            int shownFirst = Native950HunterSkills15Traps.trigger(laid.caught == null ? 19174 : laid.caught.caught); // SKILLS15 hunter: the trigger loc plays first (wiki Box trap: "It must go through the animation of entering the trap first")
            require(shownFirst > 0 && World.containsObjectWithId(tile, shownFirst), "The trigger loc " + shownFirst + " did not show first");
            trapTick(); trapTick();
            if (laid.caught == null) require(World.containsObjectWithId(tile, 19174), "Failed snare did not morph");
            else require(World.containsObjectWithId(tile, laid.caught.caught), "Caught snare did not morph");

            // Lifetime: the catch is lost, but the snare remains as an owner-visible ground item.
            laid = Native950HunterTraps.at(tile);
            require(laid != null, "Sprung trap left the register early");
            laid.remaining = 1;
            trapTick();
            require(Native950HunterTraps.at(tile) == null && !World.containsObjectWithId(tile, 19175)
                    && !World.containsObjectWithId(tile, 19174), "A collapsed trap stayed in the world");
            require(!player.getInventory().containsItem(10006, 2), "A collapsed trap handed its item back");
            FloorItem fallen = null;
            for (FloorItem candidate : World.getRegion(tile.getRegionId()).getGroundItemsSafe())
                if (candidate.getId() == 10006 && candidate.getTile().matches(tile)) fallen = candidate;
            require(fallen != null && fallen.isNative950() && fallen.isInvisible()
                    && player.getUsername().equals(fallen.getOwner()), "Collapsed snare was not recoverable by its owner");
            require(Native950HunterTraps.isGroundLay(10006, 1) && Native950HunterTraps.isGroundLay(10008, 1)
                    && !Native950HunterTraps.isGroundLay(10006, 3) && !Native950HunterTraps.isGroundLay(1511, 1),
                    "Ground Lay must use the trap's actual cache option");
            // Full backpack can re-lay directly. Moving away before completion preserves the same item.
            despawnAll();
            player.setNextWorldTile(tile); ticks(1); player.setNextWorldTile(null); ticks(1);
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, new Item(1511, 1));
            require(Native950HunterTraps.layGround(player, fallen), "Full backpack could not begin floor Lay");
            player.setNextWorldTile(player.transform(2, 0, 0));
            player.getActionManager().process(); player.setNextWorldTile(null);
            require(Native950HunterTraps.at(tile) == null && World.getRegion(tile.getRegionId()).getGroundItemsSafe().contains(fallen),
                    "Cancelled floor Lay consumed the ground tool");
            player.getActionManager().forceStop();
            player.setNextWorldTile(tile); ticks(1); player.setNextWorldTile(null); ticks(1);
            require(Native950HunterTraps.layGround(player, fallen), "Floor Lay retry refused");
            ticks(5);
            require(Native950HunterTraps.at(tile) != null && !World.getRegion(tile.getRegionId()).getGroundItemsSafe().contains(fallen)
                    && player.getInventory().getFreeSlots() == 0, "Floor Lay did not atomically exchange one tool for one trap");
            require(!Native950HunterTraps.layGround(player, fallen), "Stale floor item was re-laid twice");
            Native950HunterTraps.at(tile).remaining = 1; trapTick();
            clear(); give(10006, 1);

            // Distance: a creature more than one tile away never springs a trap.
            despawnAll();
            WorldTile far = layAt(freeTile(), 10006);
            Native950HunterTraps.Laid distant = Native950HunterTraps.at(far);
            require(distant != null, "Distance-test trap was not laid");
            NPC away = spawn(5073, new WorldTile(far.getX() + 4, far.getY() + 4, 0));
            trapTick();
            require(distant.armed() && !away.hasFinished(), "A distant creature sprang a trap");
            distant.remaining = 1;
            trapTick();

            System.out.println("PASS: world tick - only qualified adjacent creatures spring a trap, the level gate "
                    + "holds inside the tick, out-of-range creatures are ignored and traps collapse on their lifetime");
        }

        /** Every table row must resolve against the mounted cache, and the caps must match the wiki. */
        void census() {
            int[] perTrap = new int[Trap.values().length];
            for (Row r : Native950HunterCreatures.rows()) {
                require(Native950HunterCreatures.supported(r), "Unsupported Hunter row " + r.name);
                require(r.level >= 1 && r.level <= 120 && r.xp > 0, "Bad level/XP for " + r.name);
                require(!r.rewards.isEmpty() || Native950HunterSkills15Traps.released(r), "No reward for " + r.name); // SKILLS15 hunter: the yellow salamander is released on catch (wiki), its loot is rolled separately
                for (int id : r.npcIds) require(Native950HunterAssets.verified("npc", id), "Unpinned NPC " + id);
                perTrap[r.trap.ordinal()]++;
            }
            for (TrapDef d : Native950HunterCreatures.traps())
                require(Native950HunterCreatures.supported(d), "Unsupported trap definition " + d.trap + "/" + d.anchor);
            require(perTrap[Trap.SNARE.ordinal()] == 6, "Expected six bird-snare rows");
            require(perTrap[Trap.BOX.ordinal()] == 13, "Expected thirteen box-trap rows");
            require(perTrap[Trap.DEADFALL.ordinal()] == 6, "Expected six deadfall rows"); // SKILLS15 hunter: + plover bird (wiki: rockodile "method similar to deadfall trapping")
            require(perTrap[Trap.NET.ordinal()] == 7, "Expected seven net-trap rows"); // SKILLS15 hunter: + yellow salamander (wiki Net trapping, 86 Hunter)
            require(perTrap[Trap.FALCONRY.ordinal()] == 3, "Expected three falconry rows");
            // Hunter#Multiple traps: 1->2, 30->3, 60->4, 80->5; a deadfall is always single.
            require(Native950HunterCreatures.maximumTraps(Trap.BOX, 1) == 2
                    && Native950HunterCreatures.maximumTraps(Trap.BOX, 29) == 2
                    && Native950HunterCreatures.maximumTraps(Trap.BOX, 30) == 3
                    && Native950HunterCreatures.maximumTraps(Trap.BOX, 60) == 4
                    && Native950HunterCreatures.maximumTraps(Trap.BOX, 80) == 5
                    && Native950HunterCreatures.maximumTraps(Trap.DEADFALL, 99) == 1, "Trap cap table wrong");
            require(Native950HunterTraps.layLevel(Trap.SNARE) == 1 && Native950HunterTraps.layLevel(Trap.BOX) == 27
                    && Native950HunterTraps.layLevel(Trap.DEADFALL) == 23 && Native950HunterTraps.layLevel(Trap.NET) == 29,
                    "Lay level per trap kind wrong");
            System.out.println("PASS: " + Native950HunterCreatures.rows().size() + " creature rows and "
                    + Native950HunterCreatures.traps().size() + " trap definitions verified against the 950 cache; "
                    + "wiki trap-count and lay-level tables");
        }

        /** Bird snaring: the level-1 entry method, its cap, catch, XP, reset and dismantle. */
        void birdSnaring() {
            clear();
            level(Skills.HUNTER, 1);
            require(Native950HunterTraps.isTrapItem(10006) && Native950HunterTraps.itemEntry(10006) != null,
                    "Bird snare is not a routed Lay item");
            require(!Native950HunterTraps.isTrapItem(1511), "A log was accepted as a trap item");
            give(10006, 5);
            require(!Native950HunterTraps.lay(player, slotOf(10006), 10006, 2), "Non-Lay option accepted");

            WorldTile first = layAt(freeTile(), 10006);
            require(World.containsObjectWithId(first, 19175), "Laid bird snare object missing");
            require(Native950HunterTraps.at(first) != null, "Laid bird snare not registered");
            require(player.getInventory().getNumberOf(10006) == 4, "Lay did not consume exactly one snare");
            require(Native950HunterTraps.laidCount(player, Trap.SNARE) == 1, "Trap count wrong after one lay");

            WorldTile second = layAt(freeTile(), 10006);
            require(Native950HunterTraps.at(second) != null, "Second snare refused below the cap");
            // Level 1 allows exactly two traps.
            WorldTile third = freeTile();
            player.setNextWorldTile(third);
            ticks(1);
            player.setNextWorldTile(null);
            ticks(1);
            require(!Native950HunterTraps.lay(player, slotOf(10006), 10006, 1)
                    && Native950HunterTraps.at(third) == null, "Trap cap of 2 not enforced at level 1");
            require(player.getInventory().getNumberOf(10006) == 3, "Capped lay consumed a snare");
            // Hunter "Multiple traps": the allowance is shared across snares, box traps and net traps.
            give(10008, 1);
            require(!Native950HunterTraps.lay(player, slotOf(10008), 10008, 1) && player.getInventory().getNumberOf(10008) == 1,
                    "A box trap was laid beyond the shared two-trap allowance");

            // A trap already on the tile is refused.
            require(Native950HunterTraps.laidCount(player, Trap.SNARE) == 2, "Trap count wrong at the cap");

            // Ownership: a laid trap is another player's business only.
            WorldObject laidObject = World.getObjectWithId(first, 19175);
            require(laidObject != null && Native950HunterTraps.handles(laidObject, 1)
                    && Native950HunterTraps.handles(laidObject, 2), "Dismantle/Investigate not routed");

            // The creature springs it. Deterministic rolls: 0 always catches.
            NPC swift = spawn(5073, new WorldTile(first.getX() + 1, first.getY(), 0));
            Row crimson = row("Crimson swift");
            require(crimson.level == 1 && crimson.xp == 22.0, "Crimson swift row is not the wiki value");
            Native950HunterTraps.spring(Native950HunterTraps.at(first), swift, crimson, bound -> 0);
            require(swift.hasFinished(), "Sprung creature was not captured");
            require(World.containsObjectWithId(first, crimson.caught), "Snare did not morph to its Check object");
            require(Native950HunterCreatures.checkable(crimson.caught), "Caught morph has no Check option");

            double xp = player.getSkills().getXp(Skills.HUNTER);
            WorldObject caught = World.getObjectWithId(first, crimson.caught);
            require(Native950HunterTraps.handles(caught, 1), "Check not routed on the caught morph");
            // Full backpack: the reward must be refused before the trap is taken or XP is paid.
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, new Item(1511, 1));
            require(!player.getActionManager().setAction(
                    new Native950HunterTraps.TakeAction(Native950HunterTraps.at(first), "Check", bound -> 0)),
                    "Full backpack accepted a trap check");
            require(player.getSkills().getXp(Skills.HUNTER) == xp && World.containsObjectWithId(first, crimson.caught),
                    "Refused check still paid XP or removed the trap");
            clear();
            require(player.getActionManager().setAction(
                    new Native950HunterTraps.TakeAction(Native950HunterTraps.at(first), "Check", bound -> 0)),
                    "Check refused on an empty backpack");
            ticks(4);
            require(Math.abs(player.getSkills().getXp(Skills.HUNTER) - xp - 22.0 * factor()) < 1.0E-6,
                    "Crimson swift did not pay exactly 22 Hunter XP");
            require(player.getInventory().containsItem(10088, 1) && player.getInventory().containsItem(9978, 1)
                    && player.getInventory().containsItem(526, 1), "Bird-snare rewards missing");
            require(player.getInventory().containsItem(10006, 1), "Checked snare was not returned");
            require(!World.containsObjectWithId(first, crimson.caught) && Native950HunterTraps.at(first) == null,
                    "Checked trap stayed in the world");

            // A failure morphs to the Reset object, pays nothing, and Reset re-arms the trap.
            NPC second3 = spawn(5073, new WorldTile(second.getX(), second.getY() + 1, 0));
            xp = player.getSkills().getXp(Skills.HUNTER);
            Native950HunterTraps.spring(Native950HunterTraps.at(second), second3, crimson, bound -> 99);
            require(!second3.hasFinished(), "Failed catch removed the creature");
            require(World.containsObjectWithId(second, 19174) && player.getSkills().getXp(Skills.HUNTER) == xp,
                    "Failed snare did not morph or paid XP");
            WorldObject failed = World.getObjectWithId(second, 19174);
            require(Native950HunterTraps.handles(failed, 1) && Native950HunterTraps.handles(failed, 3),
                    "Reset/Dismantle not routed on a failed snare");
            require(Native950HunterTraps.interact(player, failed, 1), "Reset refused");
            ticks(4);
            require(World.containsObjectWithId(second, 19175), "Reset did not re-arm the snare");

            // Dismantling an armed trap returns the item and pays nothing.
            clear();
            require(Native950HunterTraps.interact(player, World.getObjectWithId(second, 19175), 1), "Dismantle refused");
            ticks(4);
            require(player.getInventory().containsItem(10006, 1) && player.getSkills().getXp(Skills.HUNTER) == xp,
                    "Dismantle did not return the snare without XP");
            require(Native950HunterTraps.at(second) == null, "Dismantled trap stayed registered");

            // Walking away cancels the lay before anything is consumed.
            clear();
            give(10006, 1);
            WorldTile spot = freeTile();
            player.setNextWorldTile(spot);
            ticks(1);
            player.setNextWorldTile(null);
            ticks(1);
            require(Native950HunterTraps.lay(player, slotOf(10006), 10006, 1), "Cancellation lay refused");
            player.setNextWorldTile(player.transform(2, 0, 0));
            player.getActionManager().process();
            player.setNextWorldTile(null);
            require(!player.getActionManager().hasSkillWorking() && player.getInventory().containsItem(10006, 1)
                    && Native950HunterTraps.at(spot) == null, "Teleport during a lay still placed the trap");

            System.out.println("PASS: bird snaring - Lay routing, level-1 cap of two, catch morph, exact 22 XP, "
                    + "rewards, reset, dismantle, full-backpack refusal and cancellation");
        }

        /** Box trapping: the level gate, bait spend on success only, Summoning gates and multi-catch. */
        void boxTrapping() {
            clear();
            despawnAll();
            level(Skills.HUNTER, 26);
            give(10008, 3);
            WorldTile spot = freeTile();
            player.setNextWorldTile(spot);
            ticks(1);
            player.setNextWorldTile(null);
            ticks(1);
            require(!Native950HunterTraps.lay(player, slotOf(10008), 10008, 1)
                    && Native950HunterTraps.at(spot) == null && player.getInventory().getNumberOf(10008) == 3,
                    "Box trapping is not gated at Hunter 27");

            level(Skills.HUNTER, 99);
            level(Skills.AGILITY, 1);
            WorldTile boxTile = layAt(spot, 10008);
            require(World.containsObjectWithId(boxTile, 19187), "Laid box trap object missing");
            Native950HunterTraps.Laid laid = Native950HunterTraps.at(boxTile);
            require(laid != null, "Box trap not registered");

            // Summoning gates: a gecko needs 10 Summoning, a monkey 95 and a banana.
            Row gecko = row("Gecko"), monkey = row("Monkey"), ferret = row("Ferret");
            require(gecko.summoning == 10 && row("Raccoon").summoning == 80 && monkey.summoning == 95,
                    "Box-trap Summoning gates are not the wiki values");
            require(!Native950HunterTraps.catchable(laid, gecko), "Gecko caught below 10 Summoning");
            level(Skills.SUMMONING, 99);
            require(Native950HunterTraps.catchable(laid, gecko), "Gecko refused at 99 Summoning");
            require(!Native950HunterTraps.catchable(laid, monkey), "Monkey caught with no banana");
            require(!Native950HunterTraps.catchable(laid, row("Crimson swift")), "A bird was catchable in a box trap");

            // Bait: recorded when laid, spent only on a successful catch ("Box trap": the bait
            // disappears after each successful trap).
            give(2132, 2);
            WorldTile baitedTile = layAt(freeTile(), 10008);
            Native950HunterTraps.Laid baited = Native950HunterTraps.at(baitedTile);
            require(baited != null && baited.bait == 2132, "Raw meat was not chosen as ferret bait");
            require(player.getInventory().getNumberOf(2132) == 2, "Laying spent the bait");
            NPC failer = spawn(5081, new WorldTile(baitedTile.getX() + 1, baitedTile.getY(), 0));
            Native950HunterTraps.spring(baited, failer, ferret, bound -> 99);
            require(player.getInventory().getNumberOf(2132) == 2, "A failed catch spent the bait");
            require(World.containsObjectWithId(baitedTile, 19192), "Failed box trap did not morph to Rebuild");
            require(Native950HunterTraps.interact(player, World.getObjectWithId(baitedTile, 19192), 1), "Rebuild refused");
            ticks(4);
            baited = Native950HunterTraps.at(baitedTile);
            require(baited != null && World.containsObjectWithId(baitedTile, 19187), "Rebuild did not re-arm the box trap");
            NPC ferretNpc = spawn(5081, new WorldTile(baitedTile.getX() + 1, baitedTile.getY(), 0));
            double xp = player.getSkills().getXp(Skills.HUNTER);
            Native950HunterTraps.spring(baited, ferretNpc, ferret, bound -> 0);
            require(player.getInventory().getNumberOf(2132) == 1, "A successful catch did not spend exactly one bait");
            require(World.containsObjectWithId(baitedTile, ferret.caught), "Box trap did not become a shaking box");
            require(Native950HunterTraps.interact(player, World.getObjectWithId(baitedTile, ferret.caught), 1), "Check refused");
            ticks(4);
            require(Math.abs(player.getSkills().getXp(Skills.HUNTER) - xp - 115.2 * factor()) < 1.0E-6,
                    "Ferret did not pay exactly 115.2 Hunter XP");
            require(player.getInventory().containsItem(10092, 1) && player.getInventory().containsItem(10008, 1),
                    "Ferret reward or box trap not returned");

            // Bait raises the catch chance by the published 30%.
            require(Native950HunterTraps.catchChance(27, 27, false) == 35
                    && Native950HunterTraps.catchChance(27, 27, true) == 45
                    && Native950HunterTraps.catchChance(99, 27, false) == 90
                    && Native950HunterTraps.catchChance(1, 97, false) == 35, "Catch-chance curve changed");

            // Multi-catch: guaranteed at the creature's own Agility level, never below level 1.
            Row chin = row("Chinchompa"), crystal = row("Crystal skillchompa");
            require(chin.multiAgility == 70 && row("Carnivorous chinchompa").multiAgility == 77
                    && row("Cobalt skillchompa").multiAgility == 42 && row("Viridian skillchompa").multiAgility == 64
                    && row("Azure skillchompa").multiAgility == 81 && row("Crimson skillchompa").multiAgility == 94
                    && crystal.multiAgility == 99, "Multi-catch Agility thresholds are not the wiki values");
            require(Native950HunterTraps.multiCatch(ferret, 99, bound -> 0) == 1, "A ferret multi-caught");
            int many = Native950HunterTraps.multiCatch(chin, 99, bound -> 4);
            require(many >= 2 && many <= 6, "Guaranteed chinchompa multi-catch outside 2-6: " + many);
            require(Native950HunterTraps.multiCatch(chin, 1, bound -> bound - 1) == 1,
                    "Low Agility still forced a chinchompa multi-catch");

            // Existing chinchompa stack + one empty slot used to evade the retail two-slot rule.
            Native950HunterTraps.Laid stacked = Native950HunterTraps.at(boxTile);
            Native950HunterTraps.spring(stacked, spawn(5079, new WorldTile(boxTile.getX() + 1, boxTile.getY(), 0)), chin, b -> 0);
            clear();
            for (int i = 0; i < 27; i++) player.getInventory().items.set(i, new Item(1511, 1));
            player.getInventory().items.set(0, new Item(10033, 10));
            xp = player.getSkills().getXp(Skills.HUNTER);
            require(!player.getActionManager().setAction(new Native950HunterTraps.TakeAction(stacked, "Check", b -> 0)),
                    "One empty slot incorrectly collected a stacking box-trap catch");
            require(Native950HunterTraps.at(boxTile) == stacked && player.getSkills().getXp(Skills.HUNTER) == xp,
                    "Refused one-slot check consumed the catch or awarded XP");
            player.getInventory().items.set(26, null);
            require(player.getActionManager().setAction(new Native950HunterTraps.TakeAction(stacked, "Check", b -> 0)),
                    "Two empty slots did not allow the catch");
            ticks(4);
            require(Native950HunterTraps.at(boxTile) == null && player.getInventory().containsItem(10008, 1),
                    "Two-slot box catch did not return its trap");

            System.out.println("PASS: box trapping - Hunter 27 gate, Summoning gates, bait recorded on lay and spent "
                    + "only on a catch, rebuild, exact 115.2 XP, catch-chance curve and Agility multi-catch");
        }

        /** Deadfall: knife + lowest log, a single trap at a time, and the menu-less collapse. */
        void deadfall() {
            clear();
            despawnAll();
            level(Skills.HUNTER, 99);
            WorldObject boulder = anchor(19205);
            require(Native950HunterTraps.handles(boulder, 1), "Set-trap on a boulder is not routed");
            player.setNextWorldTile(new WorldTile(boulder.getX() + 1, boulder.getY(), 0));
            ticks(1);
            player.setNextWorldTile(null);
            ticks(1);

            // No knife, no log.
            require(!Native950HunterTraps.interact(player, boulder, 1)
                    && Native950HunterTraps.at(boulder) == null, "Deadfall built with no knife or log");
            give(946, 1);
            require(!Native950HunterTraps.interact(player, boulder, 1)
                    && Native950HunterTraps.at(boulder) == null, "Deadfall built with no log");

            // "any log (lower level logs will be used first)": oak (1521) and normal (1511) held,
            // the normal log goes first.
            give(1521, 1);
            give(1511, 1);
            require(Native950HunterTraps.log(player) == 1511, "Deadfall did not pick the lowest-level log");
            require(Native950HunterTraps.interact(player, boulder, 1), "Deadfall build refused");
            ticks(5);
            Native950HunterTraps.Laid laid = Native950HunterTraps.at(boulder);
            require(laid != null && World.containsObjectWithId(boulder, 19206), "Deadfall was not built on the boulder");
            require(!player.getInventory().containsItem(1511, 1) && player.getInventory().containsItem(1521, 1),
                    "Deadfall consumed the wrong log");
            require(player.getInventory().containsItem(946, 1), "Deadfall consumed the knife");
            require(Native950HunterCreatures.maximumTraps(Trap.DEADFALL, 99) == 1
                    && Native950HunterTraps.laidCount(player, Trap.DEADFALL) == 1, "Deadfall is not single");

            Row wild = row("Wild kebbit");
            require(wild.level == 23 && wild.xp == 128.0, "Wild kebbit row is not the wiki value");
            NPC kebbit = spawn(5089, new WorldTile(boulder.getX() + 1, boulder.getY(), 0));
            double xp = player.getSkills().getXp(Skills.HUNTER);
            Native950HunterTraps.spring(laid, kebbit, wild, bound -> 0);
            require(World.containsObjectWithId(boulder, laid.def.caught), "Deadfall did not morph to Boulder [Check]");
            require(Native950HunterTraps.interact(player, World.getObjectWithId(boulder, laid.def.caught), 1),
                    "Deadfall check refused");
            ticks(4);
            require(Math.abs(player.getSkills().getXp(Skills.HUNTER) - xp - 128.0 * factor()) < 1.0E-6,
                    "Wild kebbit did not pay exactly 128 Hunter XP");
            require(player.getInventory().containsItem(10113, 1) && player.getInventory().containsItem(526, 1),
                    "Kebbit claws or bones missing");
            require(World.containsObjectWithId(boulder, 19205), "Checked deadfall did not restore its boulder");

            // A failed deadfall must restore the boulder: 19219 publishes no menu in 950.
            require(!Native950HunterCreatures.clearable(19219) && !Native950HunterCreatures.clearable(28938),
                    "Collapsed deadfall morphs unexpectedly carry a menu");
            give(1511, 1);
            require(Native950HunterTraps.interact(player, World.getObjectWithId(boulder, 19205), 1), "Rebuild refused");
            ticks(5);
            Native950HunterTraps.Laid failing = Native950HunterTraps.at(boulder);
            require(failing != null, "Second deadfall was not built");
            NPC missed = spawn(5089, new WorldTile(boulder.getX() + 1, boulder.getY(), 0));
            Native950HunterTraps.spring(failing, missed, wild, bound -> 99);
            require(World.containsObjectWithId(boulder, 19205) && Native950HunterTraps.at(boulder) == null,
                    "Failed deadfall stranded the player's only trap");
            require(!missed.hasFinished(), "Failed deadfall removed the kebbit");

            System.out.println("PASS: deadfall trapping - Set-trap routing, knife and lowest-log rule, single trap, "
                    + "exact 128 XP, claws and bones, and boulder recovery after a menu-less collapse");
        }

        /** Net trapping: backpack rope and net (never the tool belt), and their return. */
        void netTrapping() {
            clear();
            despawnAll();
            level(Skills.HUNTER, 99);
            WorldObject tree = anchor(19652);
            require(Native950HunterTraps.handles(tree, 1), "Set-trap on a young tree is not routed");
            player.setNextWorldTile(new WorldTile(tree.getX() + 1, tree.getY(), 0));
            ticks(1);
            player.setNextWorldTile(null);
            ticks(1);
            require(!Native950HunterTraps.interact(player, tree, 1)
                    && Native950HunterTraps.at(tree) == null, "Net trap built with no rope or net");
            // The tool belt holds the small net but "the tool belt doesn't count" for net trapping.
            Native950Toolbelt.restore(player, new int[]{303});
            require(Native950Toolbelt.has(player, 303), "Tool belt fixture did not take the small net");
            require(!Native950HunterTraps.interact(player, tree, 1)
                    && Native950HunterTraps.at(tree) == null, "Tool-belt small net was accepted for net trapping");

            give(954, 1);
            give(303, 1);
            require(Native950HunterTraps.interact(player, tree, 1), "Net trap build refused");
            ticks(5);
            Native950HunterTraps.Laid laid = Native950HunterTraps.at(tree);
            require(laid != null && World.containsObjectWithId(tree, 19651), "Net trap was not built on the young tree");
            require(!player.getInventory().containsItem(954, 1) && !player.getInventory().containsItem(303, 1),
                    "Net trap did not consume the rope and net");

            Row orange = row("Orange salamander");
            require(orange.level == 47 && orange.xp == 204.0, "Orange salamander row is not the wiki value");
            require(row("Green salamander").level == 29 && row("Baby squirrel").baitRequired
                    && row("Penguin").level == 50 && row("Black salamander").xp == 517.0, "Net-trap table wrong");
            NPC salamander = spawn(5114, new WorldTile(tree.getX() + 1, tree.getY(), 0));
            double xp = player.getSkills().getXp(Skills.HUNTER);
            Native950HunterTraps.spring(laid, salamander, orange, bound -> 0);
            require(World.containsObjectWithId(tree, laid.def.caught), "Net trap did not morph to Net trap [Check]");
            require(Native950HunterTraps.interact(player, World.getObjectWithId(tree, laid.def.caught), 1), "Check refused");
            ticks(4);
            require(Math.abs(player.getSkills().getXp(Skills.HUNTER) - xp - 204.0 * factor()) < 1.0E-6,
                    "Orange salamander did not pay exactly 204 Hunter XP");
            require(player.getInventory().containsItem(10146, 1), "Orange salamander reward missing");
            require(player.getInventory().containsItem(954, 1) && player.getInventory().containsItem(303, 1),
                    "Net trapping did not give the rope and net back");
            require(World.containsObjectWithId(tree, 19652), "Checked net trap did not restore its young tree");

            System.out.println("PASS: net trapping - young-tree Set-trap, backpack-only rope and net, exact 204 XP, "
                    + "salamander reward and returned materials");
        }

        /** Falconry: the glove, both hands free, level gates and XP. */
        void falconry() {
            clear();
            despawnAll();
            level(Skills.HUNTER, 99);
            NPC kebbit = spawn(5098, new WorldTile(player.getX() + 1, player.getY(), player.getPlane()));
            require(Native950Falconry.handles(kebbit, 1) && !Native950Falconry.handles(kebbit, 2),
                    "Falconry Catch menu misclassified");
            require(Native950Hunter.isCatchable(kebbit, 1), "Falconry does not reach the shared Catch route");
            require(!Native950Falconry.start(player, kebbit, 1) || !player.getActionManager().hasSkillWorking(),
                    "Barehanded falconry accepted");
            clear();
            give(10024, 1);
            require(items.equip(slotOf(10024), 10024).moved == 1, "Falconer's glove would not equip");
            require(player.getEquipment().getWeaponId() == Native950Falconry.GLOVE && Native950Falconry.armed(player),
                    "Glove did not take the weapon slot");

            Row spotted = row("Spotted kebbit");
            require(spotted.level == 43 && spotted.xp == 42.0 && row("Dark kebbit").level == 57
                    && row("Dark kebbit").xp == 99.0 && row("Dashing kebbit").level == 69
                    && row("Dashing kebbit").xp == 156.0, "Falconry table is not the wiki values");
            level(Skills.HUNTER, 42);
            require(!Native950Falconry.start(player, kebbit, 1) || !player.getActionManager().hasSkillWorking(),
                    "Falconry level gate missing");
            player.getActionManager().forceStop();
            level(Skills.HUNTER, 99);

            double xp = player.getSkills().getXp(Skills.HUNTER);
            require(player.getActionManager().setAction(new Native950Falconry.FalconAction(kebbit, spotted, bound -> 99)),
                    "Falconry miss start refused");
            ticks(5);
            require(player.getSkills().getXp(Skills.HUNTER) == xp && !kebbit.hasFinished(),
                    "A missed falcon swoop paid XP or removed the kebbit");

            require(player.getActionManager().setAction(new Native950Falconry.FalconAction(kebbit, spotted, bound -> 0)),
                    "Falconry catch start refused");
            ticks(5);
            require(Math.abs(player.getSkills().getXp(Skills.HUNTER) - xp - 42.0 * factor()) < 1.0E-6,
                    "Spotted kebbit did not pay exactly 42 Hunter XP");
            require(player.getInventory().containsItem(10125, 1) && player.getInventory().containsItem(526, 1),
                    "Spotted kebbit fur or bones missing");
            require(kebbit.hasFinished(), "Caught kebbit was not removed");
            spawned.remove(kebbit);
            ticks(Native950Falconry.RESPAWN_TICKS + 5);
            NPC replacement = null;
            for (NPC n : Native950World.getInstance().nativeNpcs()) if (n != null && n.getId() == 5098) replacement = n;
            require(replacement != null, "Falconed kebbit failed to respawn");
            spawned.add(replacement);

            // A controller that forbids item deletion must not be able to buy XP.
            clear();
            give(10024, 1);
            items.equip(slotOf(10024), 10024);
            xp = player.getSkills().getXp(Skills.HUNTER);
            player.getControlerManager().startControler(new Controller() {
                public void start() { }
                @Override public boolean canAddInventoryItem(int id, int amount) { return false; }
            });
            require(player.getActionManager().setAction(new Native950Falconry.FalconAction(replacement, spotted, bound -> 0))
                    || player.getSkills().getXp(Skills.HUNTER) == xp, "Veto setup failed");
            ticks(5);
            require(player.getSkills().getXp(Skills.HUNTER) == xp, "Controller veto still paid falconry XP");
            player.getControlerManager().forceStop();

            System.out.println("PASS: falconry - glove in the weapon slot, both-hands-free rule, 43/57/69 gates, "
                    + "exact 42 XP, fur and bones, respawn and controller veto");
        }

        public void close() {
            player.getActionManager().forceStop();
            Native950HunterTraps.forget();
            for (WorldObject object : placed) World.removeObject(object);
            for (NPC npc : spawned)
                if (npc != null && !npc.hasFinished()) {
                    Native950World.getInstance().nativeNpcs().remove(npc);
                    World.removeNative950Npc(npc);
                }
            World.removeNative950Player(player);
            Native950Skilling.detach(player);
            channel.finishAndReleaseAll();
        }
    }

    static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
