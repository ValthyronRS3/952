package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 prayer acceptance (29 Sep 2026): the real paired 950 cache (2721), encrypted client input through
 * {@code Native950Interactions}, the ordinary ActionManager / WorldTasksManager / Skills pipeline. Every value is the
 * RS3 wiki's (pages cited in the classes under test); fails on master f15ca7d for every section.
 *
 * <ol>
 * <li>Fort Forinthry chapel altar (the scene multi-loc 124893 at 3332,3560): unbuilt = no altar; tier 1/2/3 read from
 *     Construction's fort state resolve the three children and offer at 200/250/300%; an encrypted Pray-at click on the
 *     drawn child reaches the parent; Offer Bones opens the offering menu; "Swap Prayers" only at tier 3.</li>
 * <li>Chapel Burners: Burn Herbs adds 15/18/21 s per herb by tier (world timer), and a lit burner saves an offering with
 *     the offering player's 3/6/10% chance (RNG pinned).</li>
 * <li>Light Form / Dark Form activate at 80 from the curse window, exclude each other, expose their state; 79 refused;
 *     grace of the elves halves Light Form's drain (300 -> 150 a minute).</li>
 * <li>Deflect decision: 67% rate, 10% of the unblocked hit.</li>
 * <li>Attuned ectoplasmator: creation, 15/72 ghost XP, necklace restore, demonic ash auto-scatter, recharge, degrade.</li>
 * <li>First age outfit (+6% full set, Prayer cape stands in for an owned first age cape) and the Prayer cape's POH burner perk.</li>
 * <li>Hefin monks' cleansing crystals at 110,000.</li>
 * </ol>
 */
public final class Native950PrayerSkills11P2Acceptance {
    private static int frames, ticks, checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950PrayerSkills11P2Acceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Prayer.verifyCacheBindings();
            require(Native950PrayerSlots.verify(), "Prayer catalogue refused: " + Native950PrayerSlots.problem());
            try (Fixture f = new Fixture()) {
                chapel(f); burners(f); forms(f); deflect(f); attuned(f); outfit(f); hefin(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: " + checks + " SKILLS11P2 prayer checks, " + ticks + " ticks, " + frames
                + " decoded encrypted 950 frames.");
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    // ------------------------------------------------------------------ Fort Forinthry chapel altar

    static WorldObject chapelAltar(Fixture f) {
        WorldObject o = World.getObjectWithType(new WorldTile(3332, 3560, 0), 10);
        require(o != null && o.getId() == Native950PrayerChapel.ALTAR_PARENT, "Scene altar parent 124893 missing at 3332,3560: " + o);
        return o;
    }

    static void chapelTier(Fixture f, int tier) {
        Native950ConstructionFort.State s = Native950ConstructionFort.state(f.player);
        if (tier == 0) s.built.remove("chapel"); else s.built.put("chapel", tier);
    }

    private static void chapel(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        WorldObject altar = chapelAltar(f);
        f.near(altar);
        chapelTier(f, 0);
        require(Native950PrayerAltars.altar(f.player, altar) == null && !Native950Prayer.accepts(f.player, altar, 1)
                && !Native950Prayer.accepts(f.player, altar, 2), "The unbuilt chapel (planks) must not be an altar");
        f.give(526, 1);
        require(!Native950Prayer.startAltar(f.player, altar, 526, 1) && f.amount(526) == 1, "Bones were offered at an unbuilt chapel");
        check("Unbuilt Fort chapel: the parent resolves to planks, nothing can be prayed at or offered");

        int[] children = {124844, 114831, 112124};
        int[] percent = {200, 250, 300};
        int[] bones = {526, 532, 536};
        double[] expected = {9.0, 37.5, 216.0};
        Native950PrayerChapel.resetBurners();
        for (int t = 1; t <= 3; t++) {
            f.clear(); chapelTier(f, t); f.near(altar);
            Native950PrayerAltars.Altar row = Native950PrayerAltars.altar(f.player, altar);
            require(row != null && row.id == children[t - 1] && row.offerPercent == percent[t - 1] && row.chapelTier == t,
                    "Tier " + t + " resolved " + (row == null ? "nothing" : row.id + " at " + row.offerPercent + "%"));
            require(Native950Prayer.matches(altar, children[t - 1], f.player), "The drawn child " + children[t - 1] + " does not match the parent");
            require(Native950PrayerChapel.handles(f.player, altar, 4) == (t == 3), "Swap Prayers must exist only at tier 3");
            f.give(bones[t - 1], 2);
            List<Native950ProductionMenu.Choice> choices = Native950Prayer.choices(f.player, altar, 1);
            require(choices.size() == 1, "Offer Bones listed " + choices.size() + " choices");
            require(Native950Prayer.choices(f.player, altar, 2).isEmpty(), "Offer Ashes listed bones");
            double before = f.xp(Skills.PRAYER);
            choices.get(0).start(2);
            for (int i = 0; i < 12 && f.amount(bones[t - 1]) > 0; i++) f.run(1);
            double gained = f.xp(Skills.PRAYER) - before;
            require(f.amount(bones[t - 1]) == 0 && Math.abs(gained - 2 * expected[t - 1]) < 1e-6,
                    "Tier " + t + " offering gave " + gained + ", the wiki's " + percent[t - 1] + "% is " + 2 * expected[t - 1]);
            check("Fort chapel tier " + t + ": child " + children[t - 1] + ", two offerings at " + percent[t - 1] + "% = " + gained + " XP");
        }

        // The real encrypted route: Pray-at on the drawn tier-1 child, then Offer Bones opening the menu.
        f.clear(); chapelTier(f, 1); f.near(altar);
        f.player.getPrayer().setPrayerpoints(10);
        f.objectAs(altar, 124844, 1); f.run(3);
        require(f.player.getPrayer().getPrayerpoints() == 990, "Pray-at on the tier-1 child did not recharge (points "
                + f.player.getPrayer().getPrayerpoints() + ")");
        f.give(526, 1);
        f.player.unlock(); // the Pray-at recharge locks the player for a (wall-clock) tick
        f.objectAs(altar, 124844, 2); f.run(3);
        Native950ProductionMenu menu = f.player.getInterfaceManager().getNative950ProductionMenu();
        require(menu != null && menu.isOpen(), "Offer Bones on the tier-1 child did not open the offering menu");
        menu.close();
        f.objectAs(altar, 124844, 3); f.run(3);
        require(!menu.isOpen(), "Offer Ashes opened a menu with only bones carried");
        check("Encrypted clicks on the drawn child 124844: Pray-at recharges to 990, Offer Bones opens the menu, Offer Ashes with no ashes does not");

        f.clear(); chapelTier(f, 3); f.near(altar);
        f.player.getPrayer().setPrayerBook(false);
        require(Native950PrayerChapel.swapBook(f.player, true) && f.player.getPrayer().isAncientCurses(), "Swap Prayers did not give curses");
        require(Native950PrayerChapel.swapBook(f.player, false) && !f.player.getPrayer().isAncientCurses(), "Swap Prayers did not give prayers back");
        check("Tier-3 Swap Prayers switches prayers <-> curses (Temple at Senntisten gate coded, open while the quest is not native)");
        chapelTier(f, 0);
    }

    private static void burners(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        WorldObject altar = chapelAltar(f);
        WorldObject burner = World.getObjectWithType(new WorldTile(3331, 3563, 0), 10);
        require(burner != null && burner.getId() == Native950PrayerChapel.BURNER_PARENT, "Scene burner 124894 missing at 3331,3563");
        final long[] now = {1_000_000L};
        Native950PrayerChapel.clock = () -> now[0];
        Native950PrayerChapel.resetBurners();
        chapelTier(f, 0);
        require(!Native950PrayerChapel.isBurner(f.player, burner), "An unbuilt chapel has a burner");
        chapelTier(f, 2);
        require(Native950PrayerChapel.matches(burner, 112130, f.player) && Native950Prayer.matches(burner, 112130, f.player),
                "Tier-2 burner child 112130 not matched");
        f.give(249, 2); f.give(252, 3); // two clean guam, three noted clean marrentill
        require(Native950PrayerChapel.burnHerbs(f.player) == 5 && f.amount(249) == 0 && f.amount(252) == 0, "Burn Herbs did not take all five herbs");
        require(Native950PrayerChapel.burningMillis() == 5 * 18000L, "Tier 2: five herbs must burn 90 s, burn " + Native950PrayerChapel.burningMillis());
        check("Burn Herbs at tier 2: five herbs (noted too) light the shared burners for 5 x 18 s = 90 s");
        chapelTier(f, 3);
        f.give(249, 1);
        Native950PrayerChapel.burnHerbs(f.player);
        require(Native950PrayerChapel.burningMillis() == 90000L + 21000L, "A tier-3 herb must add 21 s");
        check("A herb added by a tier-3 player adds 21 s to the same timer (111 s)");

        // Save chance by the offering player's tier: roll 0.05 saves at 6% and 10%, not at 3%.
        Native950PrayerChapel.roll = () -> 0.05;
        int[] expectSaved = {0, 0, 1, 1};
        for (int t = 1; t <= 3; t++) {
            f.clear(); chapelTier(f, t); f.near(altar);
            f.give(526, 1);
            double before = f.xp(Skills.PRAYER);
            Native950Prayer.choices(f.player, altar, 1).get(0).start(1);
            f.run(6);
            boolean saved = f.amount(526) == 1;
            require(saved == (expectSaved[t] == 1), "Tier " + t + " save roll 5% gave saved=" + saved);
            require(f.xp(Skills.PRAYER) > before, "A saved offering must still give experience");
        }
        check("Lit burners, pinned roll 0.05: tier 1 (3%) consumes the bones, tiers 2 (6%) and 3 (10%) save them with full XP");
        now[0] += 200000L; // burners out
        f.clear(); chapelTier(f, 3); f.near(altar);
        f.give(526, 1);
        Native950PrayerChapel.roll = () -> 0.0;
        Native950Prayer.choices(f.player, altar, 1).get(0).start(1);
        f.run(6);
        require(f.amount(526) == 0 && !Native950PrayerChapel.lit(), "Unlit burners must not save offerings");
        check("Burners out: the pinned 0.0 roll saves nothing");
        Native950PrayerChapel.roll = () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble();
        Native950PrayerChapel.clock = System::currentTimeMillis;
        Native950PrayerChapel.resetBurners();
        chapelTier(f, 0);
    }

    // ------------------------------------------------------------------ Light Form / Dark Form

    private static void forms(Fixture f) {
        f.clear();
        Prayer prayer = f.player.getPrayer();
        prayer.setPrayerBook(true); f.run(1);
        prayer.closeAllPrayers();
        f.level(Skills.PRAYER, 79); prayer.setPrayerpoints(790);
        f.row(24); // Dark Form
        require(!prayer.usingPrayer(1, Native950PrayerForms.DARK_FORM), "Dark Form activated at 79 Prayer");
        f.level(Skills.PRAYER, 80); prayer.setPrayerpoints(800);
        f.row(24);
        require(prayer.usingPrayer(1, Native950PrayerForms.DARK_FORM) && Native950PrayerForms.darkForm(f.player)
                && !Native950PrayerForms.lightForm(f.player), "Dark Form did not activate at 80");
        check("Dark Form (curse row 24) refused at 79, active at 80, darkForm(p) readable");
        f.row(23); // Light Form replaces it
        require(Native950PrayerForms.lightForm(f.player) && !Native950PrayerForms.darkForm(f.player), "Light Form did not replace Dark Form");
        check("Light Form (row 23) and Dark Form exclude each other");
        prayer.setPrayerpoints(800);
        long after = System.currentTimeMillis();
        prayer.processPrayerDrain(after + 60000);
        require(prayer.getPrayerpoints() == 500, "Light Form must drain 300 a minute (0.2 s), left " + prayer.getPrayerpoints());
        prayer.closeAllPrayers();
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(44548));
        prayer.setPrayerpoints(800);
        f.row(23);
        after = System.currentTimeMillis();
        prayer.processPrayerDrain(after + 60000);
        require(prayer.getPrayerpoints() == 650, "Grace of the elves must halve Light Form to 150 a minute, left " + prayer.getPrayerpoints());
        check("Light Form drains 300 points a minute, 150 with a grace of the elves");
        prayer.closeAllPrayers();
        f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
        prayer.setPrayerBook(false); f.run(1);
        f.level(Skills.PRAYER, 99);
    }

    private static void deflect(Fixture f) {
        f.clear();
        Prayer prayer = f.player.getPrayer();
        prayer.setPrayerBook(true); f.run(1); prayer.closeAllPrayers(); prayer.setPrayerpoints(990);
        f.row(15); // Deflect Melee
        require(prayer.usingPrayer(1, 13), "Deflect Melee did not activate");
        require(Native950CombatPrayer.reflected(f.player, Native950CombatStyles.MELEE, 200, 0.66) == 20
                && Native950CombatPrayer.reflected(f.player, Native950CombatStyles.MELEE, 200, 0.67) == 0,
                "Deflect must return 10% of the unblocked hit on 67% of blows");
        check("Deflect decision: 67% chance, 10% of the unblocked 200 = 20 (the family page's 'blocked half' model is gone)");
        prayer.closeAllPrayers(); prayer.setPrayerBook(false); f.run(1);
    }

    // ------------------------------------------------------------------ attuned ectoplasmator

    private static void attuned(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        Native950PrayerAttuned.setCharges(f.player, 0);
        f.give(Native950PrayerAttuned.ECTOPLASMATOR, 1); f.give(Native950PrayerAttuned.ESSENCE, 99);
        require(Native950PrayerAttuned.useEssence(f.player, Native950PrayerAttuned.ESSENCE, Native950PrayerAttuned.ECTOPLASMATOR) == 0,
                "99 essence attuned the ectoplasmator");
        f.give(Native950PrayerAttuned.ESSENCE, 1);
        require(Native950PrayerAttuned.useEssence(f.player, Native950PrayerAttuned.ESSENCE, Native950PrayerAttuned.ECTOPLASMATOR) == 100
                && f.amount(Native950PrayerAttuned.ATTUNED) == 1 && Native950PrayerAttuned.charges(f.player) == 1000,
                "100 essence must make an attuned ectoplasmator with 1,000 charges");
        check("100 ghostly essence on the ectoplasmator: attuned ectoplasmator with 1,000 charges");

        WorldTile tile = new WorldTile(3236, 3295, 0);
        NPC ghost = NPC.createNative950Diagnostic(103, tile), spectre = NPC.createNative950Diagnostic(1604, tile);
        try {
            Prayer prayer = f.player.getPrayer(); prayer.setPrayerpoints(0);
            f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.DEMON_HORN_NECKLACE));
            double before = f.xp(Skills.PRAYER);
            Native950Loot.createDeathDrops(ghost, f.player);
            require(Math.abs(f.xp(Skills.PRAYER) - before - 15) < 1e-6, "Attuned + Ghost must give 15 XP, gave " + (f.xp(Skills.PRAYER) - before));
            require(prayer.getPrayerpoints() == 100 && Native950PrayerAttuned.charges(f.player) == 999, "Ghost: demon horn restores 100, one charge");
            before = f.xp(Skills.PRAYER);
            Native950Loot.createDeathDrops(spectre, f.player);
            require(Math.abs(f.xp(Skills.PRAYER) - before - 72) < 1e-6, "Attuned + Aberrant spectre must give 72 XP");
            require(prayer.getPrayerpoints() == 250, "Spectre: demon horn restores 150, has " + prayer.getPrayerpoints());
            check("Attuned ectoplasmator: Ghost 15 XP + 100 points, Aberrant spectre 72 XP + 150 points (demon horn), one charge each");
            f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerEquipment.TWISTED_BIRD_SKULL_NECKLACE));
            prayer.setPrayerpoints(0);
            before = f.xp(Skills.PRAYER);
            require(Native950DropCleaners.consume(f.player, new Item(20268, 1)), "Infernal ashes were not auto-scattered");
            require(Math.abs(f.xp(Skills.PRAYER) - before - 62.5) < 1e-6 && prayer.getPrayerpoints() == 50,
                    "Infernal ashes: 62.5 XP and the twisted bird's 50 cap");
            check("Demonic ashes auto-scatter: infernal ashes 62.5 XP, twisted bird skull capped at 50 points");
        } finally { ghost.finish(); spectre.finish(); f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null); }

        Native950PrayerAttuned.setCharges(f.player, 4990);
        f.give(Native950PrayerAttuned.ESSENCE, 50);
        require(Native950PrayerAttuned.useEssence(f.player, Native950PrayerAttuned.ESSENCE, Native950PrayerAttuned.ATTUNED) == 1
                && Native950PrayerAttuned.charges(f.player) == 5000, "At 4,990 only one essence fits (10 charges)");
        require(Native950PrayerAttuned.useEssence(f.player, Native950PrayerAttuned.ESSENCE, Native950PrayerAttuned.ATTUNED) == 0,
                "Essence was added above 4,999 charges");
        check("Recharge: 10 charges per essence, only while at 4,999 or less (4,990 -> 5,000, then refused)");
        Native950PrayerAttuned.setCharges(f.player, 1);
        Native950PrayerAttuned.spend(f.player);
        require(f.amount(Native950PrayerAttuned.DEGRADED) == 1 && f.amount(Native950PrayerAttuned.ATTUNED) == 0, "The last charge must degrade it");
        check("The last charge turns it into the attuned ectoplasmator (degraded)");
        Native950PrayerAttuned.setCharges(f.player, 0);
    }

    // ------------------------------------------------------------------ first age outfit, Prayer cape

    private static void outfit(Fixture f) {
        f.clear(); f.level(Skills.PRAYER, 99);
        Equipment e = f.player.getEquipment();
        e.getItems().set(Equipment.SLOT_HAT, new Item(Native950PrayerOutfit.TIARA));
        e.getItems().set(Equipment.SLOT_AMULET, new Item(Native950PrayerOutfit.AMULET));
        e.getItems().set(Equipment.SLOT_HANDS, new Item(Native950PrayerOutfit.BRACELET));
        e.getItems().set(Equipment.SLOT_RING, new Item(Native950PrayerOutfit.RING));
        e.getItems().set(Equipment.SLOT_CAPE, new Item(9759)); // Prayer cape, no first age cape owned
        require(Native950PrayerOutfit.percent(f.player) == 4, "Four pieces without an owned first age cape = 4%");
        f.give(Native950PrayerOutfit.CAPE, 1);
        require(Native950PrayerOutfit.percent(f.player) == 6, "Prayer cape + owned first age cape completes the set: 6%");
        f.give(532, 1); f.run(2);
        double before = f.xp(Skills.PRAYER);
        f.button(532, 1); f.run(3);
        require(Math.abs(f.xp(Skills.PRAYER) - before - 15 * 1.06) < 1e-6, "Big bones with the full set must bury for 15.9, gave "
                + (f.xp(Skills.PRAYER) - before));
        check("First age outfit: Prayer cape stands in for an owned first age cape; full set buries big bones for 15 x 1.06 = 15.9");
        require(Native950HousingBurners.bonus(f.player, f.player, 0) == 100, "The Prayer cape must act as two lit POH burners");
        check("Prayer cape perk: a POH altar offering counts two lit incense burners (+100 percentage points)");
        for (int slot : new int[]{Equipment.SLOT_HAT, Equipment.SLOT_AMULET, Equipment.SLOT_HANDS, Equipment.SLOT_RING, Equipment.SLOT_CAPE})
            e.getItems().set(slot, null);
    }

    private static void hefin(Fixture f) {
        f.clear();
        Native950PrayerHefinShop.reset();
        f.give(995, 250000);
        require(Native950PrayerHefinShop.buy(f.player, 5) == 2 && f.amount(Native950PrayerCleansing.CRYSTAL) == 2
                && f.amount(995) == 30000, "250,000 coins must buy two crystals at 110,000");
        require(Native950PrayerHefinShop.stock() == 28, "Stock must fall from 30 to 28");
        check("Hefin monks: 110,000 coins a cleansing crystal from a stock of 30");
        Native950PrayerHefinShop.reset();
    }

    // ------------------------------------------------------------------ fixture (from Native950PrayerFourthPassAcceptance)

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 7}, outgoing = {59, 55, 50, 57};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<WorldObject> stations = new ArrayList<>();
        final Player player;
        final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("prayer-skills11p2", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap(); drain();
        }

        void clear() {
            input.walking(); player.resetWalkSteps(); player.resetMasks();
            player.getActionManager().forceStop();
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
            run(2);
            player.unlock();
        }

        WorldObject station(int id) {
            for (int y = 3255; y < 3295; y++) for (int x = 3205; x < 3250; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
                boolean clear = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                    for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                        if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                if (!clear) continue;
                World.spawnObject(o); stations.add(o);
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                    for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                        if (!World.isFloorFree(0, x + dx, y + dy, 1)) continue;
                        player.setLocation(new WorldTile(x + dx, y + dy, 0));
                        World.updateEntityRegion(player); player.resetMasks();
                        if (Native950Mining.current(o) && Native950Mining.inReach(player, o)) { run(2); return o; }
                    }
            }
            throw new AssertionError("Cannot place station " + id);
        }

        /** Stands the player on a free tile from which {@code o} is in reach (map regions reloaded for the new area). */
        void near(WorldObject o) {
            int sx = Math.max(o.getDefinitions().sizeX, o.getDefinitions().sizeY);
            for (int dx = -1; dx <= sx; dx++) for (int dy = -1; dy <= sx; dy++) {
                int x = o.getX() + dx, y = o.getY() + dy;
                if (!World.isFloorFree(o.getPlane(), x, y, 1)) continue;
                player.setLocation(new WorldTile(x, y, o.getPlane()));
                World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion(); player.resetMasks();
                if (Native950Mining.current(o) && Native950Mining.inReach(player, o)) { run(2); return; }
            }
            throw new AssertionError("No reachable tile next to " + o.getId() + " at " + o.getX() + "," + o.getY());
        }

        /** An encrypted object click naming the drawn multi-loc child {@code id} at the parent's tile. */
        void objectAs(WorldObject o, int id, int option) {
            int[] opcodes = {34, 48, 24, 41, 73};
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(id);
            b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0);
            send(b);
        }

        void object(WorldObject o, int option) {
            int[] opcodes = {34, 48, 24, 41, 73};
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(o.getId());
            b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0);
            send(b);
        }

        void button(int id, int option) {
            int hash = (1473 << 16) | 5, slot = slot(id);
            int[] opcodes = {18, 122, 89, 100, 81};
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeMedium(id);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(slot);
            send(b);
        }

        /** A prayer-window row click (interface 1458 component 40, option 1), encrypted, then the ticks that apply it. */
        void row(int row) {
            int hash = (Native950PrayerBook.BOOK_FACE << 16) | Native950PrayerBook.BOOK_SLOTS;
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((18 + clientCipher.getAsInt()) & 255);
            b.writeMedium(-1);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(row);
            send(b);
            run(3);
        }

        void give(int id, int amount) {
            require(Native950Skilling.giveItem(player, id, amount), "Fixture cannot give actual950 item " + id);
        }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
        }
        double xp(int skill) { return player.getSkills().getXp(skill); }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        int slot(int id) {
            int slot = player.getInventory().items.lookupSlot(id);
            require(slot >= 0, "Missing inventory endpoint " + id);
            return slot;
        }
        void run(int count) {
            for (int i = 0; i < count; i++) {
                ticks++;
                input.beginTick(); player.processEntity(); WorldTasksManager.processTasks(); player.processEntityUpdate(); input.afterMovement();
                channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
            }
        }
        void send(ByteBuf bytes) {
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted click failed to reach the router");
        }
        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Transport emitted nonbytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unrecognized950 opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Bad950 frame length " + kind);
                    bytes.skipBytes(length); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null, "Transport failed: " + transport.terminalFailure());
        }
        public void close() {
            input.close();
            for (WorldObject o : stations) World.removeObject(o);
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
