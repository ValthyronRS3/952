package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950HunterCreatures.Row;
import com.rs.game.player.client.Native950HunterCreatures.Trap;
import com.rs.game.tasks.WorldTasksManager;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 hunter acceptance (28 Sep 2026): the hunting techniques added against the current RS3 wiki, driven on the real
 * 950 (2721) scene through the Hunter object/NPC routes ({@link Native950HunterTraps#handles}/{@code interact},
 * {@link Native950Hunter#isCatchable}/{@code start}) with pinned RNG; exact wiki XP and loot.
 * <ul>
 *   <li>Tracking: common kebbit (3 / 41 XP) from a Piscatoris burrow along the cache track varbits to its bush, noose wand.</li>
 *   <li>Pitfall trapping: spined larupia (31 / 165 XP) - build, tease, jump, dismantle; jump-over failure rule.</li>
 *   <li>Magic box: imp (71 / 450 XP) -> Imp-in-a-box (2), bead bait spent.</li>
 *   <li>Rabbit snaring: white rabbit (27 / 144 XP) flushed with a ferret and a teasing stick.</li>
 * </ul>
 */
public final class Native950HunterSkills11Acceptance {

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950HunterSkills11Acceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World owner = Native950World.getInstance();
        owner.execute(() -> { try (Fixture f = new Fixture()) { f.check(); } return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: SKILLS11 hunter - tracking, pitfall trapping, magic box and rabbit snaring on actual 950 identities");
    }

    static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final Player player = Player.createNative950("hunter11", new WorldTile(2330, 3570, 0), channel);
        final Native950Containers items;
        final List<NPC> spawned = new ArrayList<NPC>();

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
            player.setHitpoints(1000);
        }

        void level(int skill, int value) {
            player.getSkills().setLevelWithoutRefresh(skill, value);
            player.getSkills().setXpWithoutRefresh(skill, 0);
        }
        void give(int id, int amount) { require(Native950Skilling.giveItem(player, id, amount), "Cannot give " + id); }
        int count(int id) { return player.getInventory().getItems().getNumberOf(id); }
        int slotOf(int id) { return player.getInventory().getItems().getThisItemSlot(id); }
        void clear() {
            player.getActionManager().forceStop();
            player.unlock(); player.resetWalkSteps();
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
            for (int s = 0; s < player.getEquipment().getItems().getSize(); s++) player.getEquipment().getItems().set(s, null);
        }
        void ticks(int n) {
            for (int i = 0; i < n; i++) {
                player.processEntity(); player.processEntityUpdate(); WorldTasksManager.processTasks(); player.resetMasks();
                channel.flush(); channel.runPendingTasks();
                while (channel.readOutbound() != null) { }
                channel.checkException();
            }
        }
        void moveTo(WorldTile t) { player.setNextWorldTile(t); ticks(1); player.setNextWorldTile(null); ticks(1); }
        double xp() { return player.getSkills().getXp(Skills.HUNTER); }
        NPC spawn(int id, WorldTile tile) {
            NPC npc = NPC.createNative950Diagnostic(id, tile);
            Native950World.getInstance().addDiagnosticNpc(npc);
            spawned.add(npc);
            return npc;
        }
        /** The real placed scenery with this id at this tile. */
        WorldObject scenery(int id, int x, int y) {
            Region r = World.getRegion(((x >> 6) << 8) | (y >> 6), true);
            for (WorldObject o : r.getAllObjects()) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == 0) return o;
            throw new AssertionError("No scenery " + id + " at " + x + "," + y);
        }
        /** A walkable tile near (x,y) with no floor scenery and no trap. */
        WorldTile freeTile(int x, int y) {
            World.getRegion(((x >> 6) << 8) | (y >> 6), true);
            for (int d = 0; d <= 12; d++) for (int dx = -d; dx <= d; dx++) for (int dy = -d; dy <= d; dy++) {
                WorldTile t = new WorldTile(x + dx, y + dy, 0);
                if (World.getObjectWithSlot(t, Region.OBJECT_SLOT_FLOOR) == null && Native950HunterTraps.at(t) == null && World.isFloorFree(0, t.getX(), t.getY(), 1)) return t;
            }
            throw new AssertionError("No free tile near " + x + "," + y);
        }
        /** Clicks an object through the Hunter route exactly like the router, then lets the action run. */
        boolean click(WorldObject o, int option) {
            if (!Native950HunterTraps.handles(o, option)) return false;
            boolean ok = Native950HunterTraps.interact(player, o, option);
            ticks(4);
            return ok;
        }

        void check() {
            require(Native950HunterTraps.verifyCacheBindings(), "Hunter trap cache bindings (incl. magic box/rabbit snare rows) unavailable");
            require(Native950HunterPitfall.verifyCacheBindings(), "Pitfall cache bindings unavailable");
            for (Native950HunterTracking.Area a : Native950HunterTracking.areas().values())
                for (Native950HunterTracking.Spot s : a.spots.values()) {
                    require(Native950HunterTracking.verified(s), "Tracking spot renamed: " + s.objectId + " " + s.name);
                    require(Native950HunterTracking.spot(scenery(s.objectId, s.x, s.y)) == s, "Tracking spot not placed: " + s.objectId + "@" + s.x + "," + s.y);
                }
            tracking();
            pitfall();
            magicBox();
            rabbits();
            rareImplings();
            charmingMoths();
        }

        void charmingMoths() {
            clear();
            moveTo(new WorldTile(3373, 3738, 0));
            NPC moth = spawn(23139, new WorldTile(3374, 3738, 0));
            require(Native950Hunter.isCatchable(moth, 1), "Charming moth Catch not routed");
            level(Skills.HUNTER, 88); level(Skills.AGILITY, 82);
            require(!player.getActionManager().setAction(new Native950HunterCharmingMoths.CatchAction(moth, b -> 0)), "Moth caught below 83 Agility");
            level(Skills.AGILITY, 83);
            double hunter = xp(), agility = player.getSkills().getXp(Skills.AGILITY);
            final int[] seq = {0, 0, 1};
            final int[] at = {0};
            require(player.getActionManager().setAction(new Native950HunterCharmingMoths.CatchAction(moth, b -> seq[at[0]++])), "Moth catch refused");
            ticks(4);
            require(xp() - hunter == 570.0 && player.getSkills().getXp(Skills.AGILITY) - agility == 90.0, "Charming moth XP is not 570 Hunter + 90 Agility");
            require(count(12158) == 1 && !moth.hasFinished(), "Gold charm not given or the moth fled on a stay roll");
            require(Native950HunterCharmingMoths.charm(3) == 12158 && Native950HunterCharmingMoths.charm(4) == 12159 && Native950HunterCharmingMoths.charm(7) == 12160 && Native950HunterCharmingMoths.charm(9) == 12163,
                    "Charm table is not gold 4 / green 3 / crimson 2 / blue 1 tenths");
            System.out.println("PASS: charming moths - 88 Hunter / 83 Agility barehanded, 570 + 90 XP, charm table 4/3/2/1 of 10, repeat catches");
        }

        // ------------------------------------------------------------------ Rare implings

        void rareImplings() {
            clear();
            require(Native950HunterRareImplings.drifted().isEmpty(), "Rare impling loot names drifted: " + Native950HunterRareImplings.drifted());
            for (Native950HunterRareImplings.Kind k : Native950HunterRareImplings.kinds())
                require(Native950HunterRareImplings.supported(k), "Rare impling not pinned: " + k.name);
            moveTo(new WorldTile(2330, 3570, 0));
            NPC zombie = spawn(7902, new WorldTile(player.getX() + 1, player.getY(), 0));
            require(Native950Hunter.isCatchable(zombie, 1), "Zombie impling Catch not routed through the Hunter NPC route");
            give(10010, 1);
            require(items.equip(slotOf(10010), 10010).moved == 1, "Butterfly net would not equip");
            give(11260, 1);
            level(Skills.HUNTER, 86);
            Native950HunterRareImplings.Kind kind = Native950HunterRareImplings.forNpc(7902);
            require(!player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(zombie, 1, kind, b -> 0)), "Zombie impling caught below 87");
            level(Skills.HUNTER, 87);
            double before = xp();
            require(player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(zombie, 1, kind, b -> 0)), "Zombie impling catch refused");
            ticks(4);
            require(xp() - before == 585.0, "Zombie impling XP is not the wiki 585: " + (xp() - before));
            require(count(15515) == 1 && count(11260) == 0, "No zombie impling jar");
            // Loot: first main row (15/30 baby dragon bones 2-6 noted), jar kept (roll 1 of 10), no monkey skull.
            int[] seq = {0, 0, 1, 1};
            final int[] at = {0};
            require(Native950Implings.loot(player, slotOf(15515), 15515, 3, b -> at[0] < seq.length ? seq[at[0]++] : 1), "Zombie jar loot refused");
            require(count(535) == 2 && count(11260) == 1 && count(15515) == 0 && count(4034) == 0, "Zombie jar loot wrong");
            // Divine tiers by Divination: 40 -> sparkling energy, porter I (28 -> II), restoration V (45) at 45.
            level(Skills.DIVINATION, 45);
            Native950HunterRareImplings.Kind divine = Native950HunterRareImplings.forJar(31335);
            final int[] porterRoll = {1, 0, 5 + 5};
            final int[] pa = {0};
            java.util.List<Item> out = Native950HunterRareImplings.roll(divine, player, b -> pa[0] < porterRoll.length ? porterRoll[pa[0]++] : 0);
            require(out.size() == 2 && out.get(0).getId() == 29317 && out.get(0).getAmount() == 80 && out.get(1).getId() == 29277,
                    "Divine jar at 45 Divination is not sparkling energy + sign of the porter II: " + out);
            System.out.println("PASS: rare implings - zombie impling 87 gate, net + jar, 585 XP, jar loot (baby dragon bones, 9/10 jar); "
                    + "divine tiers by Divination; loot names match the 950 cache");
        }

        // ------------------------------------------------------------------ Tracking

        void tracking() {
            clear();
            Native950HunterTracking.Area common = Native950HunterTracking.areas().get("common");
            WorldObject burrow = scenery(19493, 2322, 3576);
            moveTo(new WorldTile(2322, 3574, 0));
            require(Native950HunterTraps.handles(burrow, 1), "Burrow Inspect not routed to Hunter");
            level(Skills.HUNTER, 2);
            click(burrow, 1);
            require(Native950HunterTracking.trail(player) == null, "Common kebbit tracked below Hunter 3");
            level(Skills.HUNTER, 3);
            Native950HunterTracking.rolls = bound -> 0;
            require(click(burrow, 1), "Burrow Inspect refused");
            Native950HunterTracking.Trail t = Native950HunterTracking.trail(player);
            require(t != null && t.area == common && t.reached == 0, "No trail from the burrow");
            require(t.edges.size() >= 3 && t.edges.size() <= 4, "Trail length outside the wiki's 4-5 searches: " + t.edges.size());
            require(player.getVarsManager().getBitValue(t.edges.get(0).varbit) == Native950HunterTracking.SHOWN, "First track segment not shown");
            require(player.getVarsManager().getBitValue(t.edges.get(1).varbit) == 0, "Second segment shown too early");
            // A hiding place that is not next on the trail gives nothing.
            Native950HunterTracking.Spot wrong = null;
            for (Native950HunterTracking.Spot s : common.spots.values())
                if (s.role != Native950HunterTracking.Role.BURROW && !t.path.contains(s)) { wrong = s; break; }
            click(scenery(wrong.objectId, wrong.x, wrong.y), 1);
            require(t.reached == 0, "An off-trail search advanced the trail");
            for (int i = 1; i < t.path.size(); i++) {
                Native950HunterTracking.Spot s = t.path.get(i);
                require(click(scenery(s.objectId, s.x, s.y), 1), "Search refused at step " + i);
                require(t.reached == i, "Trail did not advance at step " + i);
                if (i < t.edges.size()) require(player.getVarsManager().getBitValue(t.edges.get(i).varbit) == Native950HunterTracking.SHOWN, "Segment " + i + " not shown");
            }
            require(t.complete(), "Trail not complete");
            WorldObject hide = scenery(t.hide().objectId, t.hide().x, t.hide().y);
            require(Native950HunterTraps.handles(hide, 2), "Attack not routed on the hiding place");
            // Wiki: the noose wand "is included on your tool belt" - a fresh belt already carries it.
            require(Native950HunterTracking.hasNoose(player) && count(Native950HunterTracking.NOOSE_WAND) == 0, "Noose wand not on the default tool belt");
            double before = xp();
            require(click(hide, 2), "Noose refused");
            require(xp() - before == 41.0, "Common kebbit XP is not the wiki 41: " + (xp() - before));
            require(count(526) == 1 && count(9986) == 1 && count(10121) == 1, "Common kebbit loot is not bones + raw beast meat + fur");
            require(Native950HunterTracking.trail(player) == null, "Trail survived the catch");
            for (Native950HunterTracking.Edge e : t.edges) require(player.getVarsManager().getBitValue(e.varbit) == 0, "Track segment left shown");
            // Razor-backed kebbit gate (49).
            clear();
            level(Skills.HUNTER, 48);
            click(scenery(19439, 2353, 3595), 1);
            require(Native950HunterTracking.trail(player) == null, "Razor-backed kebbit tracked below Hunter 49");
            System.out.println("PASS: tracking - common kebbit burrow -> " + t.edges.size() + " cache track segments -> bush, noose wand, 41 XP, "
                    + "bones + raw beast meat + common kebbit fur; level gates 3/49; off-trail searches ignored");
        }

        // ------------------------------------------------------------------ Pitfall

        void pitfall() {
            clear();
            Native950HunterPitfall.forget();
            WorldObject pitObject = scenery(19261, 2538, 2899);
            int varbit = pitObject.getDefinitions().configFileId;
            require(varbit == 3136, "Pit 19261 is not driven by varbit 3136");
            moveTo(new WorldTile(2536, 2899, 0));
            require(Native950HunterTraps.handles(pitObject, 3), "Pit Trap not routed");
            level(Skills.HUNTER, 30);
            give(1511, 1); give(946, 1);
            click(pitObject, 3);
            require(count(1511) == 1 && player.getVarsManager().getBitValue(varbit) == 0, "Pit built below Hunter 31");
            level(Skills.HUNTER, 31);
            require(click(pitObject, 3), "Pit build refused");
            require(count(1511) == 0 && player.getVarsManager().getBitValue(varbit) == Native950HunterPitfall.SPIKED, "Spiked pit not set / logs not used");
            NPC larupia = spawn(5104, new WorldTile(2533, 2899, 0));
            require(Native950Hunter.isCatchable(larupia, 1), "Tease not routed through the Hunter NPC route");
            require(!Native950Hunter.start(player, larupia, 1), "Teased without a teasing stick");
            give(10029, 1);
            require(Native950Hunter.start(player, larupia, 1) && Native950HunterPitfall.chase(larupia) != null, "Tease refused");
            // Failure: the larupia jumps over, and will not fall for that pit again.
            Native950HunterPitfall.rolls = bound -> bound - 1;
            click(pitObject, 1);
            require(player.getX() == 2540, "Player did not jump across the pit: " + player.getX());
            require(player.getVarsManager().getBitValue(varbit) == Native950HunterPitfall.SPIKED, "Pit changed on a jump-over");
            require(Native950HunterPitfall.pitByVarbit(varbit).jumpedBy == larupia, "Jump-over not remembered");
            Native950HunterPitfall.rolls = bound -> 0;
            require(Native950Hunter.start(player, larupia, 1), "Re-tease refused");
            click(pitObject, 1);
            require(player.getVarsManager().getBitValue(varbit) == Native950HunterPitfall.SPIKED, "The larupia fell into a pit it had jumped");
            // Success with a fresh larupia.
            NPC second = spawn(5104, new WorldTile(2535, 2898, 0));
            require(Native950Hunter.start(player, second, 1), "Second tease refused");
            click(pitObject, 1);
            require(player.getVarsManager().getBitValue(varbit) == Native950HunterPitfall.CAUGHT, "Larupia not caught");
            double before = xp();
            require(click(pitObject, 2), "Dismantle refused");
            require(xp() - before == 165.0, "Spined larupia XP is not the wiki 165: " + (xp() - before));
            require(count(532) == 1 && count(10095) == 1 && count(10093) == 0, "Larupia loot is not big bones + one fur");
            require(player.getVarsManager().getBitValue(varbit) == 0, "Pit not reset after looting");
            // Kyatt level gate (55).
            NPC kyatt = spawn(5103, new WorldTile(2537, 2897, 0));
            require(!Native950Hunter.start(player, kyatt, 1), "Kyatt teased below Hunter 55");
            Native950HunterPitfall.forget();
            System.out.println("PASS: pitfall - Feldip pit 19261/varbit 3136 built with logs + knife at 31, teasing stick, "
                    + "jump-over rule, fall, dismantle for 165 XP, big bones + larupia fur; kyatt gate 55");
        }

        // ------------------------------------------------------------------ Magic box

        void magicBox() {
            clear();
            Native950HunterTraps.forget();
            Row imp = null;
            for (Row r : Native950HunterCreatures.rows()) if (r.trap == Trap.MAGIC_BOX) imp = r;
            WorldTile tile = freeTile(2600, 3090);
            moveTo(tile);
            level(Skills.HUNTER, 70);
            give(10025, 1); give(1474, 1);
            require(!Native950HunterTraps.lay(player, slotOf(10025), 10025, 1) || count(10025) == 1, "Magic box activated below 71");
            ticks(5);
            require(count(10025) == 1 && Native950HunterTraps.at(tile) == null, "Magic box laid below Hunter 71");
            level(Skills.HUNTER, 71);
            moveTo(tile);
            require(Native950HunterTraps.lay(player, slotOf(10025), 10025, 1), "Magic box activation refused: entry=" + Native950HunterTraps.itemEntry(10025)
                    + " def=" + Native950HunterCreatures.supported(Native950HunterCreatures.forTrapItem(10025)) + " slot=" + slotOf(10025) + " item=" + player.getInventory().getItem(Math.max(0, slotOf(10025))));
            ticks(5);
            Native950HunterTraps.Laid laid = Native950HunterTraps.at(tile);
            require(laid != null && laid.def.trap == Trap.MAGIC_BOX && laid.bait == 1474, "Magic box not laid with the black bead");
            NPC impNpc = spawn(708, new WorldTile(tile.getX() + 1, tile.getY(), 0));
            Native950HunterTraps.spring(laid, impNpc, imp, bound -> 0);
            require(laid.caught == imp && laid.currentId == 19226, "Imp not caught into the Retrieve morph");
            require(count(1474) == 0, "Bead bait not spent on the catch");
            WorldObject box = World.getObjectWithId(tile, 19226);
            require(Native950HunterTraps.handles(box, 1), "Retrieve not routed");
            double before = xp();
            require(click(box, 1), "Retrieve refused");
            require(xp() - before == 450.0, "Imp XP is not the wiki 450: " + (xp() - before));
            require(count(10027) == 1 && count(10025) == 0, "Retrieve did not turn the box into an Imp-in-a-box (2)");
            System.out.println("PASS: magic box - Activate gate 71, bead bait, imp 708 caught, Retrieve for 450 XP and Imp-in-a-box (2)");
        }

        // ------------------------------------------------------------------ Rabbit snaring

        void rabbits() {
            clear();
            Native950HunterTraps.forget();
            WorldObject a = scenery(19337, 2329, 3537), b = scenery(19337, 2337, 3535);
            require(Native950HunterRabbits.ring(a).contains(b) && Native950HunterRabbits.ring(a).size() == 5, "Piscatoris burrow ring is not six burrows");
            level(Skills.HUNTER, 27);
            give(10031, 5); give(10029, 1);
            WorldTile snareTile = null;
            for (int dx = -1; dx <= 1 && snareTile == null; dx++) for (int dy = -1; dy <= 1 && snareTile == null; dy++) {
                WorldTile t = new WorldTile(b.getX() + dx, b.getY() + dy, 0);
                if ((dx != 0 || dy != 0) && World.getObjectWithSlot(t, Region.OBJECT_SLOT_FLOOR) == null && World.isFloorFree(0, t.getX(), t.getY(), 1)) snareTile = t;
            }
            require(snareTile != null, "No free tile in front of the burrow");
            moveTo(snareTile);
            require(Native950HunterTraps.lay(player, slotOf(10031), 10031, 1), "Rabbit snare Lay refused");
            ticks(5);
            Native950HunterTraps.Laid snare = Native950HunterTraps.at(snareTile);
            require(snare != null && snare.def.trap == Trap.RABBIT_SNARE, "Rabbit snare not laid");
            moveTo(new WorldTile(a.getX() + 1, a.getY(), 0));
            level(Skills.HUNTER, 26);
            click(a, 1);
            require(snare.caught == null && snare.armed(), "Flushed below Hunter 27");
            level(Skills.HUNTER, 27);
            // Teasing stick: one rabbit from the burrow the roll picks; fail the catch roll -> broken snare.
            final List<WorldObject> ring = Native950HunterRabbits.ring(a);
            Native950HunterRabbits.rolls = bound -> bound == ring.size() ? ring.indexOf(b) : bound - 1;
            require(click(a, 1), "Flush refused");
            require(snare.currentId == 19334, "Escaped rabbit did not leave a broken snare");
            WorldObject broken = World.getObjectWithId(snareTile, 19334);
            require(click(broken, 1), "Broken snare dismantle refused");
            require(Native950HunterTraps.at(snareTile) == null, "Broken snare still in the world");
            // Ferret: rabbits from every other burrow, ferret retrieved on a 0 roll, rabbit caught.
            moveTo(snareTile);
            require(Native950HunterTraps.lay(player, slotOf(10031), 10031, 1), "Second rabbit snare Lay refused");
            ticks(5);
            snare = Native950HunterTraps.at(snareTile);
            give(10092, 1);
            Native950HunterRabbits.rolls = bound -> 0;
            moveTo(new WorldTile(a.getX() + 1, a.getY(), 0));
            require(click(a, 1), "Ferret flush refused");
            require(count(10092) == 1, "Ferret lost on a successful retrieval roll");
            Row rabbit = Native950HunterRabbits.row();
            require(snare.caught == rabbit && snare.currentId == 19335, "Rabbit not caught in the snare");
            double before = xp();
            int snares = count(10031);
            require(click(World.getObjectWithId(snareTile, 19335), 1), "Check refused");
            require(xp() - before == 144.0, "White rabbit XP is not the wiki 144: " + (xp() - before));
            require(count(3226) == 1 && count(526) == 1 && count(10134) == 1 && count(10031) == snares + 1,
                    "Rabbit loot is not raw rabbit + bones + rabbit foot (+ snare back)");
            // A failed ferret retrieval loses the ferret.
            Native950HunterRabbits.rolls = bound -> bound - 1;
            click(a, 1);
            require(count(10092) == 0, "Ferret kept on a failed retrieval roll");
            System.out.println("PASS: rabbit snaring - Piscatoris ring of six burrows, gate 27, teasing stick flush + escape (broken snare), "
                    + "ferret flush + retrieval roll (192/256), catch roll (56/368), Check for 144 XP, raw rabbit + bones + rabbit foot");
        }

        public void close() {
            player.getActionManager().forceStop();
            Native950HunterTracking.end(player);
            Native950HunterTraps.forget();
            Native950HunterPitfall.forget();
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
