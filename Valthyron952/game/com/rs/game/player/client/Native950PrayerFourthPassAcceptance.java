package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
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
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Prayer acceptance: the real paired 950 cache, encrypted client input, the ordinary
 * ActionManager and the original Skills pipeline. It buries or scatters every row of
 * prayer-remains-950.tsv at its cache base experience, recharges and offers at every kind of altar
 * in prayer-altars-950.tsv (including a multi-loc child id), runs a full Ectofuntus cycle, cremates
 * on a player fire and checks the powder of burials buff. No account file, listener or
 * authentication is involved.
 */
public final class Native950PrayerFourthPassAcceptance {
    private static int frames, ticks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950PrayerFourthPassAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Verification disabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Prayer.verifyCacheBindings();
            try (Fixture f = new Fixture()) {
                remains(f); altars(f); ectofuntus(f); cremation(f); powder(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: fourth-pass Prayer routes, " + ticks + " ticks, " + frames
                + " decoded encrypted950 frames; no account write, listener or authentication.");
    }

    /** The account rate and the non-combat curve live inside Skills; one known bury measures them. */
    private static double rate = 0;

    private static double award(Fixture f, double base) { return base * rate; }

    /**
     * Skills.isCombatSkill counts PRAYER, so the engine applies its 7.0 curve to Prayer experience
     * and the 3.5 non-combat curve to Firemaking. The base this port hands to addXp is the wiki
     * value either way; only the account-side curve differs, so the Firemaking half of a cremation
     * lands at exactly half the measured Prayer rate.
     */
    private static double firemakingAward(double base) { return base * rate; } // 1x: both skills take the wiki value

    // ------------------------------------------------------------------ bury and scatter

    private static void remains(Fixture f) {
        f.level(Skills.PRAYER, 99);
        int checked = 0;
        for (Native950PrayerRemains.Row row : Native950PrayerRemains.rows()) {
            f.clear();
            f.give(row.id, 1);
            f.run(2);
            double before = f.xp(Skills.PRAYER);
            require(Native950Prayer.offer(f.player, f.slot(row.id), row.id, 1), "Offering refused " + row.id);
            double awarded = f.xp(Skills.PRAYER) - before;
            if (rate == 0) rate = awarded / row.experience();
            require(Math.abs(awarded - award(f, row.experience())) < 1.0e-6,
                    "Wrong base experience for " + row.id + ": " + awarded + " for base " + row.experience());
            require(f.amount(row.id) == 0, "Offering did not consume " + row.id);
            require(f.player.getNextAnimation() != null && f.player.getNextAnimation().getIds()[0] == row.animation(),
                    "Wrong offering animation " + row.id);
            if (row.ash) require(f.player.getNextGraphics1() != null
                    && f.player.getNextGraphics1().getId() == row.graphic(), "Wrong ash effect " + row.id);
            require(!Native950Prayer.offer(f.player, 0, row.id, 1), "Repeated offering accepted " + row.id);
            checked++;
        }
        require(checked == 58, "Expected 58 remains rows, saw " + checked);

        // Every id the audit excluded for a cache reason must stay unavailable.
        int[] refused = {527, 3184, 4813, 20265, 22309, 592, 593, 3325, 8865, 11806, 28190, 37256, 40340, 49123,
                50902, 55243, 60460, 26317, 2530};
        for (int id : refused) require(Native950Prayer.itemEntry(id) == null, "Excluded id admitted " + id);
        require(Native950PrayerRemains.verified(527) == null && Native950PrayerRemains.table(527) == null,
                "Noted bones reached the remains table");

        // Two rows through the real encrypted backpack menu rather than the direct call.
        for (int id : new int[]{526, 20264}) {
            f.clear(); f.give(id, 1); f.run(2);
            double before = f.xp(Skills.PRAYER);
            f.button(id, 1);
            f.run(3);
            require(f.amount(id) == 0, "Backpack menu did not consume " + id);
            require(Math.abs(f.xp(Skills.PRAYER) - before - award(f, Native950PrayerRemains.table(id).experience())) < 1.0e-6,
                    "Backpack menu awarded the wrong experience for " + id);
        }
        System.out.println("PASS: " + checked + " cache-verified remains at their 950 base experience, "
                + refused.length + " excluded ids refused, encrypted Bury/Scatter menu");
    }

    // ------------------------------------------------------------------ altars

    private static void altars(Fixture f) {
        f.clear();
        f.level(Skills.PRAYER, 99);
        int level = f.player.getSkills().getLevelForXp(Skills.PRAYER);

        WorldObject ordinary = f.station(409);
        require(Native950Prayer.isAltar(ordinary), "Ordinary altar 409 not admitted");
        require(Native950Prayer.accepts(f.player, ordinary, 1) && Native950Prayer.accepts(f.player, ordinary, 2),
                "Ordinary altar refused its Pray at/Offer options");
        // Summoning must actually be trained for "drained" to mean anything at the Altar of War below:
        // at the default level 1 the drained and the restored value are both 1 and the check is vacuous.
        f.level(Skills.SUMMONING, 50);
        f.player.getSkills().setLevelWithoutRefresh(Skills.SUMMONING, 1);
        recharge(f, ordinary, level * 10);
        require(f.player.getSkills().getLevel(Skills.SUMMONING) == 1,
                "An ordinary altar restored Summoning points");

        WorldObject monastery = f.station(2640);
        recharge(f, monastery, level * 10 + 20);

        WorldObject zaros = f.station(47120);
        require(!Native950Prayer.accepts(f.player, zaros, 2), "Altar of Zaros wrongly offers bones");
        // 115% of level x 10, the +75 the wiki quotes at the quest's own level 50 requirement.
        require(Native950PrayerAltars.maximumPoints(f.player, Native950PrayerAltars.table(47120)) == level * 10 * 115 / 100,
                "Altar of Zaros is not 115% of the normal maximum");
        recharge(f, zaros, level * 10 * 115 / 100);

        WorldObject war = f.station(114748);
        require(f.player.getSkills().getLevel(Skills.SUMMONING) == 1
                && f.player.getSkills().getLevelForXp(Skills.SUMMONING) == 50, "Summoning was not drained");
        recharge(f, war, level * 10);
        require(f.player.getSkills().getLevel(Skills.SUMMONING) == 50,
                "Altar of War did not restore Summoning points");
        // Full Prayer points must not turn the Altar of War away while Summoning is still drained.
        f.player.unlock();
        f.player.getSkills().setLevelWithoutRefresh(Skills.SUMMONING, 1);
        f.player.getPrayer().setPrayerpoints(level * 10);
        f.object(war, 1);
        f.run(4);
        require(f.player.getSkills().getLevel(Skills.SUMMONING) == 50,
                "Altar of War refused to restore Summoning while Prayer points were full");
        f.level(Skills.SUMMONING, 1);

        // The Nature Grotto altar spells its option "Pray-at" and boosts by 20 like the Monastery.
        WorldObject nature = f.station(3521);
        require(!Native950Prayer.accepts(f.player, nature, 2), "Altar of nature wrongly offers bones");
        recharge(f, nature, level * 10 + 20);

        // A three-tile chapel altar and a one-by-two abbey altar prove the table's sizes, not only 2x1.
        recharge(f, f.station(66822), level * 10);
        recharge(f, f.station(63207), level * 10);

        // 150% of the base experience, one bone at a time, at an ordinary altar.
        f.clear(); f.give(526, 3); f.run(2);
        double before = f.xp(Skills.PRAYER);
        f.stand(ordinary); f.object(ordinary, 2); f.run(3); f.choose(0); f.choose(3); f.run(20);
        require(f.amount(526) == 0, "Altar Offer did not consume every bone");
        require(Math.abs(f.xp(Skills.PRAYER) - before - award(f, 3 * 4.5 * 1.5)) < 1.0e-6,
                "Altar Offer is not 150% of the base experience");

        // The Wilderness Chaos Temple adds 50% per local achievement tier.
        WorldObject chaos = f.station(122374);
        Native950PrayerState.setWildernessTier(f.player, 0);
        f.clear(); f.give(526, 2); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.stand(chaos); f.object(chaos, 2); f.run(3); f.choose(0); f.choose(3); f.run(16);
        require(f.amount(526) == 0 && Math.abs(f.xp(Skills.PRAYER) - before - award(f, 2 * 4.5 * 1.5)) < 1.0e-6,
                "Chaos Temple tier 0 is not 150%");
        Native950PrayerState.setWildernessTier(f.player, 4);
        f.clear(); f.give(526, 2); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.stand(chaos); f.object(chaos, 2); f.run(3); f.choose(0); f.choose(3); f.run(16);
        require(f.amount(526) == 0 && Math.abs(f.xp(Skills.PRAYER) - before - award(f, 2 * 4.5 * 3.5)) < 1.0e-6,
                "Chaos Temple tier 4 is not 350%");
        Native950PrayerState.setWildernessTier(f.player, 0);

        // Remains the wiki bars from altars stay barred.
        require(!Native950Prayer.acceptsItem(ordinary, 15410), "Ancient bones accepted at an altar");
        require(!Native950Prayer.acceptsItem(ordinary, 60333), "Colossal bone accepted at an altar");
        require(!Native950Prayer.acceptsItem(ordinary, 22308), "Daemonheim ashes accepted at a surface altar");

        // The Lumbridge church altar is a multi-loc: the scene holds 118321, the client clicks 36972.
        WorldObject parent = f.station(118321);
        require(Native950Prayer.matches(parent, 36972, f.player), "Lumbridge multi-loc child not resolved");
        require(!Native950Prayer.matches(parent, 409, f.player), "Unrelated child id accepted as the multi-loc altar");
        require(Native950Prayer.isAltar(parent), "Multi-loc parent not admitted as an altar");
        f.player.getPrayer().setPrayerpoints(0);
        f.objectAs(parent, 36972, 1);
        f.run(4);
        require(f.player.getPrayer().getPrayerpoints() == level * 10, "Multi-loc child click failed to recharge");

        // Selecting bones and using them on the altar offers the whole stack without a menu.
        f.clear(); f.give(526, 2); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.stand(ordinary);
        f.useObject(526, f.slot(526), (1473 << 16) | 5, ordinary);
        f.run(16);
        require(f.amount(526) == 0 && Math.abs(f.xp(Skills.PRAYER) - before - award(f, 2 * 4.5 * 1.5)) < 1.0e-6,
                "Use-on-altar did not offer every selected bone at 150%");

        // Walking away cancels an offering loop without consuming anything.
        f.clear(); f.give(526, 4); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.stand(ordinary); f.object(ordinary, 2); f.run(3); f.choose(0); f.choose(3); f.input.walking(); f.run(14);
        require(f.amount(526) == 4 && f.xp(Skills.PRAYER) == before, "Walking away still offered bones");

        // A removed altar stops the loop instead of offering into thin air.
        WorldObject doomed = f.station(19145);
        f.clear(); f.give(526, 4); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.stand(doomed); f.object(doomed, 2); f.run(3); f.choose(0); f.choose(3);
        World.removeObject(doomed);
        f.run(16);
        require(f.amount(526) == 4 && f.xp(Skills.PRAYER) == before, "A removed altar kept offering bones");
        System.out.println("PASS: altar table admission, recharge (level x10, +20, +15%, Summoning), "
                + "150% offering, Chaos Temple tiers 0/4, multi-loc child click and cancellation");
    }

    private static void recharge(Fixture f, WorldObject altar, int expected) {
        f.player.unlock();
        f.player.getPrayer().setPrayerpoints(0);
        f.object(altar, 1);
        f.run(4);
        require(f.player.getPrayer().getPrayerpoints() == expected,
                "Altar " + altar.getId() + " recharged to " + f.player.getPrayer().getPrayerpoints()
                        + " instead of " + expected);
    }

    // ------------------------------------------------------------------ Ectofuntus

    private static void ectofuntus(Fixture f) {
        f.clear();
        WorldObject pool = f.station(17119);
        require(Native950Ectofuntus.isPool(pool), "Pool of Slime not admitted");
        f.object(pool, 1);
        f.run(40);
        require(f.amount(Native950Ectofuntus.SLIME) == 28, "Slime loop did not fill the backpack: "
                + f.amount(Native950Ectofuntus.SLIME));

        WorldObject grinder = f.station(11163);
        WorldObject hopper = f.station(11162);
        WorldObject bin = f.station(11164);
        require(Native950Ectofuntus.isGrinder(grinder) && Native950Ectofuntus.isHopper(hopper)
                && Native950Ectofuntus.isBin(bin), "Ectofuntus machinery not admitted");
        require(!Native950PrayerState.grinderAuto(f.player), "The grinder starts on manual");
        f.stand(grinder); f.object(grinder, 3); f.run(4);
        require(Native950PrayerState.grinderAuto(f.player), "Settings did not switch the grinder to auto");
        require(Native950Ectofuntus.grindQuantity(f.player) == 10000, "Auto grinding is not a whole-backpack batch");
        f.object(grinder, 3); f.run(4);
        require(!Native950PrayerState.grinderAuto(f.player), "Settings did not switch back to manual");
        f.object(grinder, 2); f.run(4);
        f.stand(bin); f.object(bin, 1); f.run(4);

        // One bone in, one matching pot of bonemeal out; grinding awards no experience.
        f.clear(); f.give(526, 3); f.run(2);
        double before = f.xp(Skills.PRAYER);
        f.stand(hopper); f.object(hopper, 1); f.run(4); f.choose(0); f.choose(3); f.run(20);
        require(f.amount(526) == 0 && f.amount(4255) == 3, "Grinding did not turn three bones into bonemeal: "
                + f.amount(526) + "/" + f.amount(4255));
        require(f.xp(Skills.PRAYER) == before, "Grinding awarded Prayer experience");

        // Worship: one bonemeal plus one bucket of slime for 400% of the base, five ecto-tokens each.
        WorldObject ectofuntus = f.station(5282);
        require(Native950Ectofuntus.isEctofuntus(ectofuntus), "Ectofuntus not admitted");
        f.clear(); f.give(4255, 2); f.give(Native950Ectofuntus.SLIME, 2); f.run(2);
        int tokensBefore = Native950PrayerState.tokens(f.player);
        before = f.xp(Skills.PRAYER);
        f.stand(ectofuntus); f.object(ectofuntus, 1); f.run(4); f.choose(0); f.choose(3); f.run(24);
        require(f.amount(4255) == 0 && f.amount(Native950Ectofuntus.SLIME) == 0,
                "Worship did not consume both inputs");
        require(Math.abs(f.xp(Skills.PRAYER) - before - award(f, 2 * 4.5 * 4.0)) < 1.0e-6,
                "Worship is not 400% of the base experience");
        require(Native950PrayerState.tokens(f.player) == tokensBefore + 2 * Native950Ectofuntus.TOKENS_PER_WORSHIP,
                "Worship did not bank five ecto-tokens per cycle");

        // Without slime nothing is consumed and nothing is awarded.
        f.clear(); f.give(4255, 1); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.stand(ectofuntus); f.object(ectofuntus, 1); f.run(4); f.choose(0); f.choose(3); f.run(12);
        require(f.amount(4255) == 1 && f.xp(Skills.PRAYER) == before, "Worship without slime still consumed bonemeal");

        // Demonic ashes worship straight from the backpack, with no grinding step.
        f.clear(); f.give(20264, 1); f.give(Native950Ectofuntus.SLIME, 1); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.stand(ectofuntus); f.object(ectofuntus, 1); f.run(4); f.choose(0); f.choose(3); f.run(14);
        require(f.amount(20264) == 0 && f.amount(Native950Ectofuntus.SLIME) == 0, "Ash worship did not consume its inputs");
        require(Math.abs(f.xp(Skills.PRAYER) - before - award(f, 4.0 * 4.0)) < 1.0e-6,
                "Ash worship is not 400% of the base experience");

        // A ghost disciple hands over everything banked so far.
        NPC disciple = NPC.createNative950Diagnostic(Native950Ectofuntus.GHOST_DISCIPLE, f.player.transform(2, 0, 0));
        Native950World.getInstance().addDiagnosticNpc(disciple);
        f.run(2);
        require(Native950Ectofuntus.isGhostDisciple(disciple, 1) && Native950Ectofuntus.isGhostDisciple(disciple, 2),
                "Ghost disciple identity refused");
        require(!Native950Ectofuntus.isGhostDisciple(disciple, 3), "Ghost disciple accepted an unported option");
        f.clear();
        int banked = Native950PrayerState.tokens(f.player);
        require(banked > 0, "No ecto-tokens were banked by the worship cycles");
        require(Native950Ectofuntus.collectTokens(f.player), "Ecto-token collection refused");
        require(f.amount(Native950Ectofuntus.ECTO_TOKEN) == banked && Native950PrayerState.tokens(f.player) == 0,
                "Ecto-tokens were not handed over exactly once");
        System.out.println("PASS: slime loop, grinder settings/status, bone to bonemeal, 400% worship with bonemeal "
                + "and demonic ashes, missing-slime refusal and ecto-token collection");
    }

    // ------------------------------------------------------------------ cremation

    private static void cremation(Fixture f) {
        f.clear();
        f.level(Skills.FIREMAKING, 99);
        WorldObject fire = f.station(70755);
        require(Native950Firemaking.isFireObject(fire), "Fixture fire object not admitted");
        Native950PrayerState.setCremationUnlocked(f.player, false);
        require(!Native950Prayer.cremates(f.player, fire, 526), "Cremation worked before it was unlocked");
        Native950PrayerState.setCremationUnlocked(f.player, true);
        require(Native950Prayer.cremates(f.player, fire, 526), "Cremation refused an ordinary bone");
        require(!Native950Prayer.cremates(f.player, fire, 20264), "Ashes were accepted for cremation");
        require(!Native950Prayer.cremates(f.player, fire, 15410), "Ancient bones were accepted for cremation");
        require(!Native950Prayer.cremates(f.player, fire, 22308), "A Daemonheim copy was accepted for cremation");

        f.give(526, 2); f.run(2);
        double prayer = f.xp(Skills.PRAYER), firemaking = f.xp(Skills.FIREMAKING);
        f.useObject(526, f.slot(526), (1473 << 16) | 5, fire);
        f.run(24);
        require(f.amount(526) == 0, "Cremation did not consume both bones");
        require(Math.abs(f.xp(Skills.PRAYER) - prayer - award(f, 2 * 4.5 * 2.5)) < 1.0e-6,
                "Cremation is not 250% Prayer experience");
        require(Math.abs(f.xp(Skills.FIREMAKING) - firemaking - firemakingAward(2 * 4.5 * 2.0)) < 1.0e-6,
                "Cremation is not 200% Firemaking experience");
        System.out.println("PASS: cremation unlock gate, refusals and the 250% Prayer / 200% Firemaking split");
    }

    // ------------------------------------------------------------------ powder of burials

    private static void powder(Fixture f) {
        f.clear();
        require(!Native950PrayerState.powderActive(f.player), "The powder buff was already running");
        f.give(Native950Prayer.POWDER_OF_BURIALS, 1); f.run(2);
        Native950ItemCatalog.Entry entry = Native950Prayer.itemEntry(Native950Prayer.POWDER_OF_BURIALS);
        require(entry != null && "Scatter".equalsIgnoreCase(entry.option(1)), "Powder of burials has no Scatter option");
        double before = f.xp(Skills.PRAYER);
        require(Native950Prayer.offer(f.player, f.slot(Native950Prayer.POWDER_OF_BURIALS),
                Native950Prayer.POWDER_OF_BURIALS, 1), "Scattering the powder was refused");
        require(Math.abs(f.xp(Skills.PRAYER) - before - award(f, Native950Prayer.POWDER_SCATTER_XP)) < 1.0e-6,
                "Scattering the powder awarded the wrong experience");
        require(Native950PrayerState.powderActive(f.player), "The powder buff did not start");
        require(Native950PrayerState.powderRemaining(f.player) <= Native950PrayerState.MAX_POWDER_MILLIS,
                "The powder buff exceeded an hour");

        f.clear(); f.give(526, 1); f.run(2);
        before = f.xp(Skills.PRAYER);
        require(Native950Prayer.offer(f.player, f.slot(526), 526, 1), "Powdered bury refused");
        require(Math.abs(f.xp(Skills.PRAYER) - before - award(f, 4.5 * 3.5)) < 1.0e-6,
                "The powder of burials did not triple-and-a-half the bury experience");

        f.clear(); f.give(20264, 1); f.run(2);
        before = f.xp(Skills.PRAYER);
        require(Native950Prayer.offer(f.player, f.slot(20264), 20264, 1), "Powdered scatter refused");
        require(Math.abs(f.xp(Skills.PRAYER) - before - award(f, 4.0)) < 1.0e-6,
                "The powder of burials wrongly boosted scattered ashes");

        WorldObject altar = f.station(24343);
        f.clear(); f.give(526, 1); f.run(2);
        before = f.xp(Skills.PRAYER);
        f.object(altar, 2); f.run(3); f.choose(0); f.choose(3); f.run(12);
        require(f.amount(526) == 0, "Powdered altar offering did not run");
        require(Math.abs(f.xp(Skills.PRAYER) - before - award(f, 4.5 * 1.5)) < 1.0e-6,
                "The powder of burials wrongly boosted an altar offering");
        System.out.println("PASS: powder of burials 350% on bury only, unchanged ashes and altar offerings");
    }

    // ------------------------------------------------------------------ fixture

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<ServerPacket> output = new ArrayList<>();
        final Set<Integer> statSkills = new HashSet<>();
        final List<WorldObject> stations = new ArrayList<>();
        final List<NPC> npcs = new ArrayList<>();
        final Player player;
        final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("prayer-route", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                    Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap(); drain(); output.clear();
        }

        void clear() {
            input.walking(); player.resetWalkSteps(); player.resetMasks();
            player.getActionManager().forceStop();
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
            run(2);
            // The one-tick offering lock is wall-clock (600 ms) while this fixture ticks instantly;
            // the lock itself is asserted separately by Native950PrayerTest.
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

        /** Put the actor beside an already placed station, so a check is about the route, not the walk. */
        void stand(WorldObject o) {
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                    if (!World.isFloorFree(0, o.getX() + dx, o.getY() + dy, 1)) continue;
                    player.setLocation(new WorldTile(o.getX() + dx, o.getY() + dy, 0));
                    World.updateEntityRegion(player); player.resetMasks();
                    if (Native950Mining.current(o) && Native950Mining.inReach(player, o)) { run(2); return; }
                }
            throw new AssertionError("Cannot stand beside " + o.getId());
        }

        void object(WorldObject o, int option) { objectAs(o, o.getId(), option); }

        /** The 950 client sends the id it draws, which for a multi-loc is the resolved child. */
        void objectAs(WorldObject o, int id, int option) {
            int[] opcodes = {34, 48, 24, 41, 73};
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(id);
            b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0);
            send(b);
        }

        void useObject(int source, int slot, int hash, WorldObject object) {
            ByteBuf b = Unpooled.buffer(19);
            b.writeByte((90 + clientCipher.getAsInt()) & 255);
            b.writeByte(0); b.writeByte(object.getX() >>> 8); b.writeByte(object.getX() + 128); b.writeShort(slot);
            b.writeByte(object.getY() + 128); b.writeByte(object.getY() >>> 8);
            b.writeMediumLE(source); b.writeIntLE(object.getId());
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16);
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

        void nativeButton(int face, int component, int actor, int item) {
            int hash = (face << 16) | component;
            ByteBuf b = Unpooled.buffer(10);
            b.writeByte((18 + clientCipher.getAsInt()) & 255);
            b.writeMedium(item);
            b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
            b.writeShort(actor);
            send(b);
        }

        void response(int face, int component) {
            ByteBuf b = Unpooled.buffer(7);
            b.writeByte((101 + clientCipher.getAsInt()) & 255);
            b.writeInt((face << 16) | component);
            b.writeByte(255); b.writeByte(127);
            send(b);
        }

        private boolean nativeQuantityStep;

        private Native950ProductionMenu menu() {
            try {
                java.lang.reflect.Field field = Native950Interactions.class.getDeclaredField("productionMenu");
                field.setAccessible(true);
                return (Native950ProductionMenu) field.get(input);
            } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        }

        /** Rows 0..n select a recipe; once one is selected rows 0/1/2/3 are Make 1/5/10/all. */
        void choose(int row) {
            Native950ProductionMenu m = menu();
            if (!m.isNativeOpen()) { nativeQuantityStep = false; response(1188, 8 + 5 * row); return; }
            if (!nativeQuantityStep) {
                require(row == 0, "Native fixture needs explicit product selection for row " + row);
                Native950ProductionUiCatalog.Category c = Native950ProductionUiCatalog.byId(m.currentCategoryId());
                require(c != null, "Unknown native category");
                int ordinal = -1;
                for (int i = 0; i < c.displayIds.length; i++) if (c.displayIds[i] == m.selectedDisplayId()) ordinal = i;
                require(ordinal >= 0, "Selected native product missing from cache category");
                nativeButton(1371, 22, 1 + 4 * ordinal, m.selectedDisplayId());
                nativeQuantityStep = true;
            } else {
                int amount = row == 3 ? m.maximumQuantity() : row == 0 ? 1 : row == 1 ? 5 : row == 2 ? 10 : 0;
                require(amount > 0, "Unsupported native quantity choice");
                amount = Math.min(amount, m.maximumQuantity());
                nativeButton(1371, 20, amount - 1, -1);
                response(1370, 30);
                nativeQuantityStep = false;
            }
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
                input.beginTick(); player.processEntity(); player.processEntityUpdate(); input.afterMovement();
                channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
            }
        }
        void send(ByteBuf bytes) {
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted Prayer click failed to reach the router");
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
                    if (kind == ServerPacket.UPDATE_STAT && length > 0)
                        statSkills.add((-bytes.getUnsignedByte(bytes.readerIndex())) & 255);
                    bytes.skipBytes(length); output.add(kind); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null,
                    "Prayer transport failed: " + transport.terminalFailure());
        }
        public void close() {
            input.close();
            for (NPC npc : npcs) npc.finish();
            for (WorldObject o : stations) World.removeObject(o);
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
