package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 Construction acceptance (RS3 wiki "Fort Forinthry" + building tier templates + "Construction hotspot" +
 * "Optimal Construction hotspot" + "Perfect Build (status)"), headless against the read-only 950 cache and the real 950
 * map (the fort's multilocs, hotspots and blueprints table), engine ticks, the boss-module router hooks and the feature
 * state save. Fails on master: there is no fort building there.
 *
 * <p>Covered: every fort row's cache level/XP/progress/materials equals the wiki table; the module is registered as 165;
 * the blueprints table menu starts Workshop tier 1 and debits exactly 8 wooden frames + 6 stone wall segments (noted and
 * unnoted mixed) with no experience; the hotspot varbits (one optimal); building at the optimal hotspot pays exactly
 * wiki XP x (1 + 60% Perfect Build) over ceil(progress / 7) batches of 3 ticks; the building varbit becomes the tier;
 * Town Hall tier 1 with the Workshop's +5%; a regular-hotspot batch (5 progress, Perfect Build -1%); the Front gate
 * (10 planks + 6 segments); the lodestone (single hotspot); refusals (level, previous tier, one blueprint at a time,
 * materials); scrapping (no refund); the fort state surviving a feature-state save round trip; the Workshop sawmill
 * multiloc (125240 -> 125052) is a sawmill station.
 */
public final class Native950ConstructionSkills11Acceptance {
    private static int checks, ticks;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            try (Fixture f = new Fixture()) {
                tables();
                registry();
                sawmill(f);
                refusals(f);
                workshop(f);
                townHall(f);
                frontGate(f);
                lodestone(f);
                scrap(f);
                save(f);
                contractTables();
                agents(f);
                shopAndPlankBox(f);
                contract(f);
                outfit(f);
                contractSave(f);
                portableSawmill(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS Construction skills11: " + Native950ConstructionFort.plans().size() + " fort blueprints, "
                + Native950ConstructionFort.sites().size() + " sites, " + ticks + " engine ticks, " + checks + " checks.");
    }

    // ------------------------------------------------------------------ tables vs cache vs wiki

    private static void tables() {
        List<String> problems = Native950ConstructionFort.verifyCacheBindings();
        require(problems.isEmpty(), "Fort cache bindings: " + problems);
        require(Native950ConstructionFort.plans().size() == 43, "43 fort blueprints (27 building tiers, 13 walls/gates, lodestone, side gate, eternal) found "
                + Native950ConstructionFort.plans().size());
        // Spot values straight from the wiki tier templates.
        plan(54419, 1, 2304, "54452/54453x8;54460/54461x6");
        plan(54421, 75, 110592, "54854/54855x48;54460/54461x6");
        plan(54424, 80, 167040, "54856/54857x60;54460/54461x6");
        plan(54427, 90, 165600, "54858/54859x50;54460/54461x6");
        plan(54430, 99, 264960, "54858/54859x80;54460/54461x6");
        plan(54724, 95, 231840, "54858/54859x70;54460/54461x6");
        plan(55935, 92, 39744, "54858/54859x12;54460/54461x6");
        plan(54431, 1, 3360, "54460/54461x6;960/961x10");
        plan(54443, 1, 1100, "3420/3421x10");
        plan(63411, 105, 499200, "63439/63440x65;54460/54461x6");
        // Wiki batches: walls 160, lodestone 50, eternal reinforcement 1,120.
        require(Native950ConstructionFort.plan(54433).batches() == 160 && Native950ConstructionFort.plan(54443).batches() == 50
                && Native950ConstructionFort.plan(63411).batches() == 1120, "wiki batch counts");
    }
    private static void plan(int item, int level, double xp, String mats) {
        Native950ConstructionFort.Plan p = Native950ConstructionFort.plan(item);
        StringBuilder sb = new StringBuilder();
        for (int[] m : p.materials) { if (sb.length() > 0) sb.append(';'); sb.append(m[0]).append('/').append(m[1]).append('x').append(m[2]); }
        require(p.level == level && p.xp == xp && sb.toString().equals(mats), "plan " + item + " level " + p.level + " xp " + p.xp + " mats " + sb);
    }

    private static void registry() {
        Native950BossModule m = Native950BossRegistry.module(Native950BSysFortForinthry.KEY);
        require(m instanceof Native950BSysFortForinthry, "fort module registered");
        require(Native950BossRegistry.moduleId(Native950BSysFortForinthry.KEY) == 165, "fort module id 165");
    }

    // ------------------------------------------------------------------ Workshop sawmill multiloc

    private static void sawmill(Fixture f) {
        WorldObject mill = f.object(Native950BSysFortForinthry.SAWMILL_MULTILOC, 3281, 3550);
        require(Native950Sawmill.isStation(mill) && Native950Sawmill.handles(mill, 1), "Workshop sawmill multiloc is a sawmill station");
        require(Native950BossHooks.matches(mill, Native950Sawmill.FORT_SAWMILL, f.p), "the client's 125052 click resolves to the sawmill multiloc");
        boolean refined = false;
        for (Native950ConstructionTables.Row r : Native950Sawmill.rows(mill)) refined |= r.family == Native950ConstructionTables.Family.REFINED;
        require(refined, "Workshop sawmill makes refined planks");
    }

    // ------------------------------------------------------------------ refusals

    private static void refusals(Fixture f) {
        f.reset();
        f.level(0);
        f.level(24);
        f.give(54848, 12); f.give(54460, 6);
        require(Native950ConstructionFort.refusal(f.p, Native950ConstructionFort.plan(54428)) != null, "level 24 cannot start the Command Centre (25)");
        f.level(99);
        require(Native950ConstructionFort.refusal(f.p, Native950ConstructionFort.plan(54428)).contains("Workshop"), "Workshop tier 1 comes first");
        require(Native950ConstructionFort.refusal(f.p, Native950ConstructionFort.plan(54420)).contains("Workshop (Tier 1)"), "previous tier needed");
        require(Native950ConstructionFort.refusal(f.p, Native950ConstructionFort.plan(63411)).contains("level of 105"), "eternal needs level 105");
        f.level(110);
        require(Native950ConstructionFort.refusal(f.p, Native950ConstructionFort.plan(63411)).contains("tier 3"), "eternal needs a tier 3 building");
        f.clear();
        require(Native950ConstructionFort.refusal(f.p, Native950ConstructionFort.plan(54419)).startsWith("You need 8 x Wooden frame"), "materials refusal");
    }

    // ------------------------------------------------------------------ Workshop tier 1 at the optimal hotspot

    private static void workshop(Fixture f) {
        f.reset(); f.level(1); f.tools();
        f.give(54452, 4); f.give(54453, 10); f.give(54460, 2); f.give(54461, 4);
        WorldObject table = f.object(Native950ConstructionFort.BLUEPRINTS, 3287, 3555);
        require(Native950BossHooks.acceptsObject(f.p, table, 1), "Check plans routed to the fort module");
        double xp0 = f.xp();
        f.near(table);
        Native950ProductionMenu menu = new Native950ProductionMenu(f.p, f.p.getNative950Dialogues());
        Native950BossHooks.useObject(f.p, table, 1);
        require(menu.isNativeOpen() && menu.selectedDisplayId() == 54419 && menu.maximumQuantity() == 1, "actual Fort Make-X Workshop selection");
        menu.handle((com.rs.network.protocol.modern950.Native950Actions.DialogueClickAction)
                com.rs.network.protocol.modern950.Native950Actions.decode(101, new byte[] {5,90,0,30,(byte)255,127}));
        f.drain();
        Native950ConstructionFort.State s = Native950ConstructionFort.state(f.p);
        require(s.active() == 54419, "Workshop tier 1 blueprint active");
        require(f.amount(54452) == 0 && f.amount(54453) == 6 && f.amount(54460) == 0 && f.amount(54461) == 0,
                "exactly 8 wooden frames (4 loose + 4 noted) and 6 segments debited: " + f.amount(54452) + "/" + f.amount(54453) + " " + f.amount(54460) + "/" + f.amount(54461));
        require(f.xp() == xp0, "starting a blueprint yields no experience");
        Native950ConstructionFort.Site site = Native950ConstructionFort.site("workshop");
        int optimal = 0, shown = 0;
        for (int h : site.hotspots) { int v = f.p.getVarsManager().getBitValue(Native950ConstructionFort.hotspotVarbit(h)); if (v == 2) optimal++; if (v >= 1) shown++; }
        require(optimal == 1 && shown == site.hotspots.length, "all six Workshop hotspots shown, one optimal (" + shown + "/" + optimal + ")");
        WorldObject best = f.optimalHotspot(site);
        require(Native950BossHooks.matches(best, Native950ConstructionFort.OPTIMAL, f.p), "optimal hotspot form 125061 resolves");
        buildAll(f, best, 54419, 1.6);
        require(f.p.getVarsManager().getBitValue(site.varbit) == 1 && s.tier("workshop") == 1, "Workshop varbit 52502 = tier 1");
        for (int h : site.hotspots) require(f.p.getVarsManager().getBitValue(Native950ConstructionFort.hotspotVarbit(h)) == 0, "hotspots hidden after completion");
        require(Math.abs(f.xp() - xp0 - 2304 * 1.6) < 1e-6, "Workshop tier 1 XP = 2,304 x 1.6 (Perfect Build 100%) got " + (f.xp() - xp0));
    }

    /** Builds a blueprint to completion at {@code hotspot}; asserts the batch count and the 3-tick cadence. */
    private static void buildAll(Fixture f, WorldObject hotspot, int item, double expectedMult) {
        Native950ConstructionFort.Plan plan = Native950ConstructionFort.plan(item);
        Native950ConstructionFort.State s = Native950ConstructionFort.state(f.p);
        boolean optimal = Native950ConstructionFort.optimalAt(s, hotspot);
        int per = optimal ? Native950ConstructionFort.PROGRESS_OPTIMAL : Native950ConstructionFort.PROGRESS_REGULAR;
        int expected = (plan.progress + per - 1) / per;
        require(Native950BossHooks.acceptsObject(f.p, hotspot, 1), "Build routed");
        Native950BossHooks.useObject(f.p, hotspot, 1);
        int batches = 0, last = -1, first = -1, gaps = 0; int progress = 0;
        for (int t = 1; t <= expected * 3 + 20 && s.active() == item; t++) {
            f.run(1);
            if (s.active() != item || s.progress() != progress) {
                batches++; if (first < 0) first = t; if (last >= 0 && t - last != 3) gaps++; last = t; progress = s.progress();
            }
        }
        require(s.active() == 0, plan.name + " finished");
        require(batches == expected, plan.name + " took " + batches + " batches, expected " + expected);
        require(gaps == 0, plan.name + " batches not every 3 ticks (1.8 s)");
        require(Math.abs(s.perfect() - 0) == 0, "Perfect Build cleared after completion");
    }

    // ------------------------------------------------------------------ Town Hall tier 1: +5% Workshop, a regular batch

    private static void townHall(Fixture f) {
        f.clear(); f.level(10); f.tools(); f.give(54455, 10); f.give(54461, 6);
        Native950ConstructionFort.Plan plan = Native950ConstructionFort.plan(54422);
        require(Native950ConstructionFort.start(f.p, plan), "Town Hall tier 1 starts");
        Native950ConstructionFort.State s = Native950ConstructionFort.state(f.p);
        Native950ConstructionFort.Site site = Native950ConstructionFort.site("townhall");
        WorldObject regular = null;
        for (int h : site.hotspots) { WorldObject o = f.hotspot(h); if (!Native950ConstructionFort.optimalAt(s, o)) { regular = o; break; } }
        double xp0 = f.xp();
        // One regular batch: 5 progress, Perfect Build 100 -> 99 (bonus 19 x 3% = 57%) + Workshop tier 1 5%.
        require(Native950ConstructionFort.batch(f.p, regular), "regular batch");
        double oneRegular = 0.8 * 4320 * 5 / 1000 * (1 + 0.57 + 0.05);
        require(s.progress() == 5 && s.perfect() == 99 && Math.abs(f.xp() - xp0 - oneRegular) < 1e-9,
                "regular batch: progress " + s.progress() + " perfect " + s.perfect() + " xp " + (f.xp() - xp0) + " expected " + oneRegular);
        double rest = 0.8 * 4320 * 995 / 1000 * 1.62 + 0.2 * 4320 * 1.62;
        buildRest(f, f.optimalHotspot(site));
        require(s.tier("townhall") == 1 && f.p.getVarsManager().getBitValue(52505) == 1, "Town Hall varbit 52505 = tier 1");
        require(Math.abs(f.xp() - xp0 - oneRegular - rest) < 1e-6, "Town Hall XP " + (f.xp() - xp0) + " expected " + (oneRegular + rest));
    }
    private static void buildRest(Fixture f, WorldObject hotspot) {
        Native950ConstructionFort.State s = Native950ConstructionFort.state(f.p);
        Native950BossHooks.useObject(f.p, hotspot, 1);
        for (int t = 0; t < 3000 && s.active() != 0; t++) f.run(1);
        require(s.active() == 0, "blueprint finished");
    }

    // ------------------------------------------------------------------ Front gate, lodestone

    private static void frontGate(Fixture f) {
        f.clear(); f.level(1); f.tools(); f.give(960, 10); f.give(54461, 6);
        require(Native950ConstructionFort.start(f.p, Native950ConstructionFort.plan(54431)), "Front gate starts");
        require(f.amount(960) == 0 && f.amount(54461) == 0, "10 planks + 6 segments debited");
        double xp0 = f.xp();
        buildRest(f, f.optimalHotspot(Native950ConstructionFort.site("frontgate")));
        require(f.p.getVarsManager().getBitValue(52506) == 1, "Front gate varbit 52506 = built");
        require(Math.abs(f.xp() - xp0 - 3360 * 1.65) < 1e-6, "Front gate XP 3,360 x (1 + 60% + 5%) got " + (f.xp() - xp0));
        require(!Native950ConstructionFort.listed(f.p).contains(Native950ConstructionFort.plan(54431)), "built gate leaves the blueprint table");
    }

    private static void lodestone(Fixture f) {
        f.clear(); f.level(1); f.tools(); f.give(3421, 10);
        require(Native950ConstructionFort.start(f.p, Native950ConstructionFort.plan(54443)), "Lodestone starts");
        Native950ConstructionFort.Site site = Native950ConstructionFort.site("lodestone");
        require(f.p.getVarsManager().getBitValue(Native950ConstructionFort.hotspotVarbit(site.hotspots[0])) == 1, "single lodestone hotspot is a regular one");
        buildAll(f, f.hotspot(site.hotspots[0]), 54443, 1.65);
        require(f.p.getVarsManager().getBitValue(52518) == 1, "lodestone varbit 52518 = built");
    }

    // ------------------------------------------------------------------ scrap, one blueprint at a time

    private static void scrap(Fixture f) {
        f.clear(); f.level(15); f.tools(); f.give(54455, 20); f.give(54461, 12);
        require(Native950ConstructionFort.start(f.p, Native950ConstructionFort.plan(54425)), "Chapel tier 1 starts");
        require(Native950ConstructionFort.refusal(f.p, Native950ConstructionFort.plan(54425)).contains("already working"), "one blueprint at a time");
        WorldObject table = f.object(Native950ConstructionFort.BLUEPRINTS, 3287, 3555);
        f.near(table);
        Native950BossHooks.useObject(f.p, table, 1);
        f.proceed(); f.choose("Yes, scrap my progress.");
        f.p.getInterfaceManager().getNative950ProductionMenu().close();
        require(Native950ConstructionFort.state(f.p).active() == 0 && f.amount(54455) == 10 && f.amount(54461) == 6, "scrapped with no refund");
        for (int h : Native950ConstructionFort.site("chapel").hotspots)
            require(f.p.getVarsManager().getBitValue(Native950ConstructionFort.hotspotVarbit(h)) == 0, "chapel hotspots hidden after scrap");
    }

    // ------------------------------------------------------------------ save round trip

    private static void save(Fixture f) throws Exception {
        f.clear(); f.level(15); f.give(54454, 10); f.give(54460, 6);
        require(Native950ConstructionFort.start(f.p, Native950ConstructionFort.plan(54425)), "Chapel tier 1 restarts");
        f.tools();
        WorldObject hot = f.optimalHotspot(Native950ConstructionFort.site("chapel"));
        require(Native950ConstructionFort.batch(f.p, hot), "one chapel batch");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Native950FeatureState.stored(f.p).encode(new DataOutputStream(bytes));
        Native950FeatureState back = Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        require(back.get(Native950ConstructionFort.TAG) != null, "tag 135 saved");
        Native950ConstructionFort.forget(f.p);
        back.restore(f.p);
        Native950ConstructionFort.State s = Native950ConstructionFort.state(f.p);
        require(s.tier("workshop") == 1 && s.tier("townhall") == 1 && s.tier("frontgate") == 1 && s.tier("lodestone") == 1
                && s.active() == 54425 && s.progress() == 7 && s.perfect() == 100, "fort state survives a save round trip");
        Native950ConstructionFort.publish(f.p);
        require(f.p.getVarsManager().getBitValue(52502) == 1 && f.p.getVarsManager().getBitValue(52503) == 0, "login republishes the building varbits");
        require(!Native950ConstructionFort.validSaved(new byte[] { 9 }), "corrupt fort block rejected");
    }

    // ------------------------------------------------------------------ Construction Contracts

    private static void contractTables() {
        List<String> problems = Native950ConstructionContracts.verifyCacheBindings();
        require(problems.isEmpty(), "contract cache bindings: " + problems);
        require(Native950ConstructionContracts.contractees().size() == 11, "eleven contractees (wiki Locations)");
        int spots = 0;
        for (Native950ConstructionContracts.Contractee c : Native950ConstructionContracts.contractees()) {
            int n = Native950ConstructionContracts.spots(c.key).size(); spots += n;
            require(n >= Native950ConstructionContracts.PIECES, c.key + " has " + n + " hotspots");
        }
        require(spots == 182, "182 contract hotspots resolved from the wiki map pins, found " + spots);
        // Wiki "XP reward": all basic 15,000 / 1 credit; oak 16,000 / 2; teak 17,500 / 3; mahogany 20,000 / 5; eternal 40,000 / 5.
        double[] xp = {15000, 16000, 17500, 20000, 40000}; int[] credits = {1, 2, 3, 5, 5};
        for (int i = 0; i < 5; i++) {
            int[] all = {i + 1, i + 1, i + 1, i + 1, i + 1};
            require(Native950ConstructionContracts.rewardXp(all) == xp[i] && Native950ConstructionContracts.rewardCredits(all) == credits[i], "reward row " + i);
        }
        // Mixed: basic, oak, teak and two mahogany = 15,000 + 0 + 200 + 500 + 1,000 + 1,000 = 17,700; credits (1+2+3+5+5)/5 = 3.
        require(Native950ConstructionContracts.rewardXp(new int[]{1, 2, 3, 4, 4}) == 17700, "mixed reward 17,700");
        require(Native950ConstructionContracts.rewardCredits(new int[]{1, 2, 3, 4, 4}) == 3, "fractions of credits round down");
        Native950ConstructionContracts.Furniture lighting = Native950ConstructionContracts.FURNITURE.get("Lighting");
        require(Native950ConstructionContracts.pieceXp(lighting, Native950ConstructionContracts.TIERS[3]) == 2 * 140 + 3 + 5, "mahogany lighting 288 XP");
        Native950ConstructionContracts.Furniture altar = Native950ConstructionContracts.FURNITURE.get("Altar");
        require(Native950ConstructionContracts.pieceXp(altar, Native950ConstructionContracts.TIERS[0]) == 280 + 3 + 7.5 + 15, "plank altar XP");
    }

    private static void agents(Fixture f) {
        com.rs.game.npc.NPC agent = com.rs.game.npc.NPC.createNative950(4247, new WorldTile(f.p.getX() + 2, f.p.getY(), 0), 1);
        int contracts = -1, shop = -1;
        for (int i = 1; i <= 5; i++) {
            String op = agent.getNative950MenuOption(i);
            if ("Contracts".equalsIgnoreCase(op)) contracts = i;
            if ("Shop".equalsIgnoreCase(op)) shop = i;
        }
        require(contracts > 0 && shop > 0, "estate agent 4247 has Contracts and Shop options");
        require(Native950BossHooks.handlesNpc(f.p, agent, contracts) && Native950BossHooks.handlesNpc(f.p, agent, shop), "estate agent options routed to the construction module");
        f.clear(); f.level(39);
        Native950BossHooks.interactNpc(f.p, agent, contracts);
        require(Native950ConstructionContracts.state(f.p).contractee() == null, "level 39 gets no contract");
        f.level(40);
        Native950BossHooks.interactNpc(f.p, agent, contracts);
        require(Native950ConstructionContracts.state(f.p).contractee() != null && f.amount(Native950ConstructionContracts.CONTRACT_ITEM) == 1, "level 40 gets a contract and the contract item");
        require(Native950BossHooks.handlesItem(f.p, Native950ConstructionContracts.CONTRACT_ITEM, "Read"), "contract Read routed");
        Native950ConstructionContracts.State s = Native950ConstructionContracts.state(f.p);
        for (int spot : s.spots()) Native950ConstructionFort.varbit(f.p, Native950ConstructionContracts.varbit(spot), 0);
        s.contractee = null; Native950ConstructionContracts.save(f.p, s);
    }

    private static void shopAndPlankBox(Fixture f) {
        f.clear();
        Native950ConstructionContracts.State s = Native950ConstructionContracts.state(f.p);
        s.credits = 40; Native950ConstructionContracts.save(f.p, s);
        require(!Native950ConstructionContracts.buy(f.p, "box") && s.credits() == 40, "plank box costs 50 credits");
        s.credits = 500;
        require(Native950ConstructionContracts.buy(f.p, "box") && s.credits() == 450 && f.amount(Native950ConstructionPlankBox.ITEM) == 1, "plank box bought for 50");
        require(!Native950ConstructionContracts.buy(f.p, "up2"), "upgrade 2 needs upgrade 1");
        f.give(8782, 26);
        require(Native950ConstructionPlankBox.fill(f.p) == 25 && f.amount(8782) == 1 && Native950ConstructionPlankBox.held(f.p, 8782) == 25, "base box holds 25 of a plank");
        require(Native950ConstructionContracts.buy(f.p, "up1") && Native950ConstructionPlankBox.capacity(f.p) == 50 && s.credits() == 300, "upgrade 1: 150 credits, 50 each");
        require(Native950ConstructionContracts.buy(f.p, "up2") && Native950ConstructionPlankBox.capacity(f.p) == 100 && s.credits() == 0, "upgrade 2: 300 credits, 100 each");
        require(Native950ConstructionPlankBox.inspect(f.p).contains("25 x Mahogany plank"), "inspect lists the box");
        require(Native950BossHooks.handlesItem(f.p, Native950ConstructionPlankBox.ITEM, "Remove"), "plank box options routed");
        require(Native950ConstructionPlankBox.empty(f.p) == 25 && f.amount(8782) == 26, "remove returns the planks");
        require(Native950ConstructionPlankBox.fill(f.p) == 26, "refill (capacity 100)");
    }

    private static void contract(Fixture f) {
        f.clear(); f.level(70); f.give(Native950ConstructionPlankBox.ITEM, 1);
        require(Native950ConstructionPlankBox.held(f.p, 8782) == 26, "box still holds 26 mahogany");
        require(Native950ConstructionContracts.assign(f.p, "aggie"), "the contract for Aggie");
        Native950ConstructionContracts.State s = Native950ConstructionContracts.state(f.p);
        double xp0 = f.xp(), pieces = 0;
        boolean first = true;
        for (int spot : s.spots()) {
            Native950ConstructionContracts.Spot sp = Native950ConstructionContracts.spot(spot);
            WorldObject o = f.at(spot, sp.x, sp.y, sp.plane);
            require(f.p.getVarsManager().getBitValue(Native950ConstructionContracts.varbit(spot)) == 1, "space shown for " + sp.furniture);
            require(Native950BossHooks.matches(o, Native950ConstructionContracts.spaceForm(spot), f.p), "space form resolves");
            Native950ConstructionContracts.Furniture fu = Native950ConstructionContracts.FURNITURE.get(sp.furniture);
            f.keep(Native950ConstructionPlankBox.ITEM, Native950ConstructionContracts.CONTRACT_ITEM);
            f.tools();
            if (!first) f.give(8782, fu.planks); // the first piece uses the planks in the box only
            f.give(4824, fu.nails + 20);
            for (int[] x : fu.extras) f.give(x[0] < 0 ? 2361 : x[0], x[1]);
            int boxBefore = Native950ConstructionPlankBox.held(f.p, 8782);
            f.near(o); Native950BossHooks.useObject(f.p, o, 1);
            require(Native950InventionScreens.isOpen(f.p, 1306), "actual contract furniture picker1306");
            Native950ConstructionRepairUi.handle(f.p, (com.rs.network.protocol.modern950.Native950Actions.InterfaceAction)
                com.rs.network.protocol.modern950.Native950Actions.decode(18, new byte[] {(byte)255,(byte)255,(byte)255,26,5,27,0,0,4}));
            int t = 0;
            while (Native950ConstructionContracts.pending(f.p, o) && t < 200) { f.run(1); t++; }
            require(!Native950ConstructionContracts.pending(f.p, o), sp.furniture + " repaired");
            require(t >= 24 + 2 * fu.nails, sp.furniture + " took " + t + " ticks, at least 24 + 2 per nail");
            if (first) require(Native950ConstructionPlankBox.held(f.p, 8782) == boxBefore - fu.planks, "first piece took its planks from the box");
            else require(f.amount(8782) == 0, "planks used");
            require(f.p.getVarsManager().getBitValue(Native950ConstructionContracts.varbit(spot)) == 0, "furniture restored");
            pieces += Native950ConstructionContracts.pieceXp(fu, Native950ConstructionContracts.TIERS[3]);
            first = false;
        }
        require(s.contractee() == null && s.completed() == 1 && s.credits() == 5, "contract complete: 5 credits (all mahogany)");
        require(f.amount(Native950ConstructionContracts.CONTRACT_ITEM) == 0, "contract item handed back");
        require(Math.abs(f.xp() - xp0 - pieces - 20000) < 1e-6, "contract XP = pieces " + pieces + " + 20,000 reward, got " + (f.xp() - xp0));
    }

    private static void outfit(Fixture f) {
        require(Native950ConstructionOutfit.percent(f.p) == 0, "no outfit, no bonus");
        for (int id : Native950ConstructionContracts.MASTER_OUTFIT)
            f.p.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(id).getEquipSlot(), new com.rs.game.item.Item(id, 1));
        require(Native950ConstructionOutfit.percent(f.p) == 0, "Master outfit does not invent the unowned constructor bonus");
        for (int i = 0; i < 15; i++) f.p.getEquipment().getItems().set(i, null);
        for (int id : new int[] { 21446, 21447, 21448, 21449, 21450 })
            f.p.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(id).getEquipSlot(), new com.rs.game.item.Item(id, 1));
        require(Native950ConstructionOutfit.percent(f.p) == 6, "full constructor's outfit = 6% (1% per piece + 1% set), got " + Native950ConstructionOutfit.percent(f.p));
        for (int id : Native950ConstructionContracts.MASTER_OUTFIT)
            f.p.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(id).getEquipSlot(), new com.rs.game.item.Item(id, 1));
        require(Native950ConstructionOutfit.percent(f.p) == 6, "Master outfit inherits the acquired constructor bonus");
        for (int i = 0; i < 15; i++) f.p.getEquipment().getItems().set(i, null);
    }

    private static void contractSave(Fixture f) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Native950FeatureState.stored(f.p).encode(new DataOutputStream(bytes));
        Native950FeatureState back = Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        require(back.get(Native950ConstructionContracts.TAG) != null && back.get(Native950ConstructionPlankBox.TAG) != null, "tags 136/137 saved");
        int boxed = Native950ConstructionPlankBox.state(f.p).held[6];
        Native950ConstructionContracts.forget(f.p); Native950ConstructionPlankBox.forget(f.p);
        back.restore(f.p);
        require(Native950ConstructionContracts.state(f.p).credits() == 5 && Native950ConstructionContracts.state(f.p).completed() == 1, "credits survive a save");
        require(Native950ConstructionPlankBox.upgrades(f.p) == 2 && Native950ConstructionPlankBox.state(f.p).held[6] == boxed, "plank box survives a save");
    }

    // ------------------------------------------------------------------ portable sawmill

    private static void portableSawmill(Fixture f) {
        f.clear();
        int[][] fees = {{1511, 90}, {1521, 225}, {1519, 225}, {6333, 450}, {1517, 450}, {40285, 450}, {6332, 1350}, {1515, 1800}, {1513, 3150}, {29556, 4500}};
        for (int[] fee : fees) require(Native950ConstructionPortableSawmill.conversion(fee[0])[2] == fee[1], "portable sawmill fee for " + fee[0] + " is 90% of the operator's");
        WorldTile free = null;
        for (int dx = -6; dx <= 6 && free == null; dx++) for (int dy = -6; dy <= 6 && free == null; dy++) {
            WorldTile t = new WorldTile(3296 + dx, 3552 + dy, 0);
            if (World.canMoveNPC(0, t.getX(), t.getY(), 1) && World.getObjectWithType(t, 10) == null && World.getObjectWithSlot(t, Region.OBJECT_SLOT_FLOOR) == null
                    && World.canMoveNPC(0, t.getX() - 1, t.getY(), 1)) free = t;
        }
        require(free != null, "a free tile for the portable");
        f.p.setLocation(free); World.updateEntityRegion(f.p);
        f.give(Native950ConstructionPortableSawmill.ITEM, 1); f.give(1521, 3); f.give(995, 1000);
        int slot = -1; for (int i = 0; i < 28; i++) { com.rs.game.item.Item it = f.p.getInventory().items.get(i); if (it != null && it.getId() == Native950ConstructionPortableSawmill.ITEM) slot = i; }
        require(Native950BossHooks.handlesItem(f.p, Native950ConstructionPortableSawmill.ITEM, "Deploy"), "Deploy routed");
        Native950BossHooks.useInventory(f.p, slot, Native950ConstructionPortableSawmill.ITEM, "Deploy");
        WorldObject mill = World.getObjectWithType(free, 10);
        require(mill != null && mill.getId() == Native950ConstructionPortableSawmill.OBJECT && f.amount(Native950ConstructionPortableSawmill.ITEM) == 0, "portable sawmill deployed");
        require(Native950BossHooks.acceptsObject(f.p, mill, 1), "Make Planks routed");
        f.near(mill); Native950BossHooks.useObject(f.p, mill, 1);
        require(Native950ConstructionPortableSawmillUi.pending(f.p), "Native Enter amount opens");
        Native950ConstructionPortableSawmillUi.count(f.p,3);f.choose("Ok.");
        require(f.amount(8778) == 3 && f.amount(1521) == 0 && f.amount(995) == 1000 - 3 * 225, "3 oak planks for 675 coins");
        World.removeObject(mill);
    }

    // ------------------------------------------------------------------ fixture

    static void require(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    static final class Fixture implements AutoCloseable {
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[] { 9, 5, 0, 3 }),
                new Native950Isaac(new int[] { 59, 55, 50, 53 }), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p;

        Fixture() {
            Native950ConstructionFort.optimalTicks = Integer.MAX_VALUE; // pin the optimal hotspot (RNG)
            p = Player.createNative950("construction11", new WorldTile(3286, 3553, 0), channel);
            p.setActive(true);
            p.setNative950Dialogues(new Native950Dialogues(p, channel, () -> {}));
            Native950World.installVarpSink(p);
            World.addNative950Player(p, 1);
            World.updateEntityRegion(p);
            p.loadMapRegions();
            p.setClientHasLoadedMapRegion();
            List<Native950ItemCatalog.Entry> entries = new ArrayList<>(Native950Construction.itemEntries());
            Map<Integer, Boolean> ids = new LinkedHashMap<>();
            for (Native950ConstructionFort.Plan plan : Native950ConstructionFort.plans())
                for (int[] m : plan.materials) { ids.put(m[0], false); ids.put(m[1], true); }
            ids.put(2347, false); ids.put(8794, false);
            for (int id : new int[] { 1521, 50916, 51022, 36, 8790, 2351, 2353, 2359, 2361, 2363, 960, 8778, 8780, 8782, 63190, 51017, 51018, 51019, 51020, 51021, 21446, 21447, 21448, 21449, 21450 }) ids.put(id, false);
            for (int id : new int[] { 4819, 4820, 1539, 4821, 4822, 4823, 4824, 995, 31043 }) ids.put(id, true);
            for (Map.Entry<Integer, Boolean> e : ids.entrySet()) {
                boolean known = false; for (Native950ItemCatalog.Entry x : entries) known |= x.id == e.getKey();
                if (!known) entries.add(new Native950ItemCatalog.Entry(e.getKey(), ItemDefinitions.getItemDefinitions(e.getKey()).getName(), e.getValue(), new String[5]));
            }
            Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(entries)));
            p.resetMasks();
            drain();
        }

        WorldObject object(int id, int x, int y) {
            Region r = World.getRegion(new WorldTile(x, y, 0).getRegionId(), true);
            for (int i = 0; i < 200 && r.getLoadMapStage() != 2; i++) try { Thread.sleep(50); } catch (InterruptedException e) { break; }
            for (WorldObject o : r.getAllObjects()) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == 0) return o;
            throw new AssertionError("map object " + id + " @" + x + "," + y + " not in the 950 map");
        }
        WorldObject hotspot(int id) {
            for (int rx = 3264; rx < 3392; rx += 64) for (int ry = 3520; ry < 3584; ry += 64) {
                Region r = World.getRegion(new WorldTile(rx, ry, 0).getRegionId(), true);
                for (int i = 0; i < 200 && r.getLoadMapStage() != 2; i++) try { Thread.sleep(50); } catch (InterruptedException e) { break; }
                for (WorldObject o : r.getAllObjects()) if (o.getId() == id) return o;
            }
            throw new AssertionError("hotspot " + id + " not in the 950 map");
        }
        WorldObject at(int id, int x, int y, int plane) {
            Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
            for (int i = 0; i < 200 && r.getLoadMapStage() != 2; i++) try { Thread.sleep(50); } catch (InterruptedException e) { break; }
            for (WorldObject o : r.getAllObjects()) if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == plane) return o;
            throw new AssertionError("map object " + id + " @" + x + "," + y + "," + plane);
        }
        void keep(int... ids) {
            p.getActionManager().forceStop();
            for (int i = 0; i < 28; i++) { com.rs.game.item.Item it = p.getInventory().items.get(i); if (it == null) continue;
                boolean k = false; for (int id : ids) k |= it.getId() == id; if (!k) p.getInventory().items.set(i, null); }
        }
        WorldObject optimalHotspot(Native950ConstructionFort.Site site) {
            Native950ConstructionFort.State s = Native950ConstructionFort.state(p);
            for (int h : site.hotspots) { WorldObject o = hotspot(h); if (Native950ConstructionFort.optimalAt(s, o)) return o; }
            throw new AssertionError("no optimal hotspot at " + site.key);
        }
        void near(WorldObject object) {
            for (int dx=-3; dx<=3; dx++) for (int dy=-3; dy<=3; dy++) {
                int x=object.getX()+dx, y=object.getY()+dy;
                if (!World.isFloorFree(object.getPlane(),x,y,1)) continue;
                p.setLocation(new WorldTile(x,y,object.getPlane())); World.updateEntityRegion(p); p.resetWalkSteps();
                if (Native950ConstructionContracts.spot(object.getId()) != null ? Native950ConstructionRepairUi.reach(p,object) : Native950Mining.inReach(p,object)) return;
            }
            throw new AssertionError("No approach to blueprint table");
        }
        void choose(String label) {
            Native950PofDialogue d = Native950PofDialogue.current(p);
            require(d != null, "no dialogue open for " + label);
            for (int guard = 0; guard < 20; guard++) {
                List<String> shown = d.shownLabels();
                require(shown != null, "not an option page for " + label);
                int i = shown.indexOf(label);
                if (i >= 0) { d.choose(i); drain(); return; }
                int more = shown.indexOf("More...");
                require(more >= 0, "option " + label + " not offered: " + shown);
                d.choose(more);
            }
            throw new AssertionError("option " + label + " not found");
        }
        void proceed() { Native950PofDialogue d = Native950PofDialogue.current(p); require(d != null, "no dialogue to proceed"); d.proceed(); drain(); }
        void give(int id, int n) { require(Native950Skilling.giveItem(p, id, n), "Give " + id + "x" + n); }
        void tools() { if (amount(2347) == 0) give(2347, 1); if (amount(8794) == 0) give(8794, 1); }
        int amount(int id) { return p.getInventory().items.getNumberOf(id); }
        double xp() { return p.getSkills().getXp(Skills.CONSTRUCTION); }
        void level(int n) {
            if (n < 1) n = 1;
            p.getSkills().setXpWithoutRefresh(Skills.CONSTRUCTION, Skills.getXPForLevel(Skills.CONSTRUCTION, n));
            p.getSkills().setLevelWithoutRefresh(Skills.CONSTRUCTION, n);
        }
        void clear() {
            p.getActionManager().forceStop(); p.resetWalkSteps(); p.resetMasks();
            for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null);
        }
        void reset() { clear(); Native950FeatureState.put(p, Native950ConstructionFort.TAG, null); Native950ConstructionFort.forget(p); }
        void run(int n) {
            for (int i = 0; i < n; i++) {
                ticks++;
                p.processEntity();
                Native950ConstructionFort.tick(p);
                p.processEntityUpdate();
                drain();
                p.resetMasks();
            }
        }
        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) ReferenceCountUtil.release(message);
            channel.checkException();
            require(transport.terminalFailure() == null, "Transport failed");
        }
        public void close() {
            p.getActionManager().forceStop();
            Native950ConstructionFort.optimalTicks = Native950ConstructionFort.OPTIMAL_TICKS;
            Native950Skilling.detach(p);
            World.removeNative950Player(p);
            channel.finishAndReleaseAll();
        }
    }
}
