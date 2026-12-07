package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Pots;
import com.rs.game.player.content.jujupotions.JujuPotionManager;
import com.rs.network.modern.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Farming RS3-wiki pass (26 Sep 2026) acceptance: drives the real Farming handlers against the read-only 950 cache for
 * every change of the pass - disease that persists until cured, per-harvest life rolls with the outfit save, the
 * additive 2025 yield modifiers, weeds regrowing, the 120-level crops, the special patches (Taverley potato, Wilderness
 * limpwurt, Trollheim herbs, spirit / elder / money / crystal trees, evil turnip, the Herblore Habitat vines), farmed
 * trees for logs, roots and willow branches, growth potions and patch bombs, gardener payments, and the boosts
 * (farmer's outfits, Falador shield, urns, Farming capes, modified farmer's hat, juju farming potion). XP is 1x.
 */
public final class Native950FarmingWikiPassAcceptance {
    private static int checks;
    private Native950FarmingWikiPassAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950FarmingWikiPassAcceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Farming.verifyCacheBindings();
            Native950SkillcapePerks.verifyCacheBindings();
            require(Native950FarmingBoosts.drifted().isEmpty(), "Boost item names drifted: " + Native950FarmingBoosts.drifted());
            try (Fixture f = new Fixture()) {
                disease(f);
                harvestLives(f);
                modifiers(f);
                weeds(f);
                newCrops(f);
                specialPatches(f);
                trees(f);
                growthItems(f);
                payments(f);
                boosts(f);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: wikiPass farming - " + checks + " checks; disease persists, per-harvest lives + outfit save, additive "
                + "modifiers, weeds regrow, 120-level crops, special patches, trees (logs/roots/branches), growth items, payments, boosts.");
    }

    // ----- disease ------------------------------------------------------------------------------

    /** Farming update history, 7 Nov 2022: diseased crops remain diseased until cured, and may be diseased on the last window. */
    static void disease(Fixture f) {
        WorldObject allotment = f.station(8550);
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        f.reset(allotment);
        f.place(allotment, potato, 1, 0, 3, Native950Farming.DISEASED);
        Native950Farming.Plot sick = f.plot();
        Native950Farming.Plot later = Native950Farming.advance(sick, sick.cycleAt + potato.cycleMillis() * 30, b -> 1);
        require(later.diseased() && !later.dead() && later.stage() == 1, "A diseased crop died or grew");
        f.give(Native950Farming.PLANT_CURE, 1);
        require(Native950Farming.cure(f.p, allotment, Native950Farming.PLANT_CURE), "Cure refused");
        f.run(6);
        Native950Farming.Plot cured = f.plot();
        require(!cured.diseased(), "Cure did not clear the disease");
        require(Native950Farming.advance(cured, cured.cycleAt + potato.cycleMillis(), b -> 1).stage() == 2, "A cured crop did not grow on the next window");
        // No exemption on the final growth window any more ("instead of the crop advancing a growth stage").
        f.place(allotment, potato, potato.cycles - 1, 0, 3, 0);
        Native950Farming.Plot last = f.plot();
        require(Native950Farming.advance(last, last.cycleAt + potato.cycleMillis(), b -> 0).diseased(), "The final window never diseases");
        System.out.println("PASS: disease persists until cured; cured crops grow again; the last window can disease");
    }

    // ----- harvest lives ------------------------------------------------------------------------

    static void harvestLives(Fixture f) {
        WorldObject allotment = f.station(8550);
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        f.reset(allotment);
        f.give(6034, 1);
        require(Native950Farming.compost(f.p, allotment, 6034), "Compost on an empty patch refused");
        f.run(5);
        require(f.plot().compost == 2, "Compost on an empty patch was not kept for the next crop");
        f.give(Native950Farming.DIBBER, 1);
        f.give(potato.seed, 3);
        require(Native950Farming.plant(f.p, allotment, potato.seed), "Plant refused");
        f.run(5);
        Native950Farming.Plot planted = f.plot();
        require(planted.lives() && planted.harvestRemaining == 5, "New harvest-life plots store 3+compost lives: " + planted.harvestRemaining);
        // One roll: a d256 at or below StatRandom keeps the life; above it loses it unless the outfit saves it.
        int[] none = {100, 100};
        require(!Native950Farming.losesLife(potato, 50, 3, none, 0, b -> 140), "A roll at StatRandom lost a life");
        require(Native950Farming.losesLife(potato, 50, 3, none, 0, b -> 141), "A roll above StatRandom kept the life");
        int[] seq = {255, 9};
        int[] at = {0};
        require(!Native950Farming.losesLife(potato, 50, 3, none, 10, b -> seq[at[0]++]), "The master farmer 10% save did not keep the life");
        at[0] = 0;
        require(Native950Farming.losesLife(potato, 50, 1, none, 10, b -> seq[at[0]++]), "The outfit saved the last life");
        at[0] = 0; int[] seq2 = {255, 10};
        require(Native950Farming.losesLife(potato, 50, 3, none, 10, b -> seq2[at[0]++]), "A save roll of 10 counted inside 10%");
        // Compost while growing adds the rank difference as lives.
        f.place(allotment, potato, 1, 0, 3, Native950Farming.LIVES);
        f.give(43966, 1);
        require(Native950Farming.compost(f.p, allotment, 43966), "Ultracompost while growing refused");
        f.run(5);
        require(f.plot().harvestRemaining == 6, "Ultracompost on a growing crop did not add three lives: " + f.plot().harvestRemaining);
        // A full harvest through the handler: at least as many potatoes as lives, 9 XP each, then an empty patch.
        f.clearBag();
        f.level(Skills.FARMING, 99);
        f.place(allotment, potato, potato.cycles, 0, 4, Native950Farming.LIVES | Native950Farming.PROTECTED);
        f.give(952, 1);
        double xp = f.xp();
        int got = 0;
        for (int i = 0; i < 60 && f.plot().seedId != 0; i++) { Native950Farming.harvest(f.p, allotment); f.run(40); got += f.take(potato.produce); }
        require(f.plot().seedId == 0, "Lives harvest never emptied the patch");
        require(got >= 4, "A 4-life harvest yielded fewer than 4: " + got);
        near(f.xp() - xp, 9.0 * got, "harvest XP per potato");
        System.out.println("PASS: per-harvest life rolls (" + got + " potatoes from 4 lives), outfit save never on the last life, compost adds lives");
    }

    // ----- modifiers ------------------------------------------------------------------------------

    static void modifiers(Fixture f) {
        f.clearAll();
        f.level(Skills.FARMING, 50);
        pair(f, 100, 100, "none");
        f.equip(Equipment.SLOT_RING, Native950FarmingBoosts.RING_OF_WHISPERS);
        pair(f, 101, 101, "ring alone (2025: the ring works without another boost)");
        require(Native950Farming.statLevel(f.p) == 53, "Ring of Whispers +3 invisible Farming levels");
        f.equip(Equipment.SLOT_AMULET, Native950FarmingBoosts.AMULET_OF_NATURE);
        pair(f, 101, 109, "amulet and ring");
        f.equip(Equipment.SLOT_RING, -1);
        pair(f, 100, 108, "amulet");
        f.give(Native950Farming.MAGIC_SECATEURS, 1);
        pair(f, 110, 118, "secateurs and amulet stack additively");
        f.equip(Equipment.SLOT_RING, Native950FarmingBoosts.RING_OF_WHISPERS);
        pair(f, 111, 119, "secateurs, amulet and ring");
        f.clearAll();
        System.out.println("PASS: additive low/high modifiers (secateurs 10/10, amulet 0/8, ring 1/1) and +3 invisible levels");
    }

    static void pair(Fixture f, int low, int high, String what) {
        int[] p = Native950Farming.pairModifiers(f.p);
        require(p[0] == low && p[1] == high, "Pair modifiers for " + what + ": " + p[0] + "/" + p[1]);
    }

    // ----- weeds ----------------------------------------------------------------------------------

    static void weeds(Fixture f) {
        WorldObject herb = f.station(8150);
        f.reset(herb);
        long t0 = (System.currentTimeMillis() / 300000L) * 300000L + 1000;
        Native950Farming.Plot raked = new Native950Farming.Plot(herb.getId(), herb.getX(), herb.getY(), herb.getPlane(), 0, 0, true, 0, 0, 0, t0);
        require(Native950Farming.advance(raked, t0 + 298000, b -> 0).weeds() == 0, "Weeds grew inside the first window");
        Native950Farming.Plot one = Native950Farming.advance(raked, t0 + 299000, b -> 0);
        require(one.weeds() == 1 && one.cleared && one.value() == 2, "One window did not regrow one weed");
        Native950Farming.Plot full = Native950Farming.advance(raked, t0 + 899000, b -> 0);
        require(!full.cleared && full.value() == 0, "Three windows did not make the patch weedy again");
        require(Native950Farming.valid(one) && Native950Farming.valid(full), "Weed regrowth produced an invalid plot");
        // Raking a patch with one regrown weed pulls exactly one weed for 4 XP.
        f.restore(Arrays.asList(one.with(one.flags, 0, 1, System.currentTimeMillis())));
        f.give(Native950Farming.RAKE, 1);
        double xp = f.xp();
        require(Native950Farming.rake(f.p, herb), "Rake refused");
        f.run(12);
        require(f.amount(Native950Farming.WEEDS) == 1, "Raking one regrown weed gave " + f.amount(Native950Farming.WEEDS));
        near(f.xp() - xp, 4, "one weed XP");
        require(f.plot().cleared && f.plot().weeds() == 0, "Raking left weeds");
        // The money tree and crystal tree patches never grow weeds.
        WorldObject money = f.station(114528);
        f.reset(money);
        require(Native950Farming.definition(f.p, money) != null && f.plot().cleared, "Money tree patch is not clean");
        System.out.println("PASS: weeds regrow one per 5-minute window on an empty patch; partial raking; weedless special patches");
    }

    // ----- 120-level crops ------------------------------------------------------------------------

    static void newCrops(Fixture f) {
        f.level(Skills.FARMING, 120);
        Object[][] rows = {
            {48763, 10, 95, 400.0, 259.4, 5888.7, 3, 1, 20}, {48764, 10, 116, 920.0, 2719.6, 19401.1, 3, 1, 20},
            {48718, 5, 99, 450.0, 385.1, 3957.4, 4, 1, 80}, {48716, 5, 105, 447.8, 540.0, 4774.0, 4, 1, 80},
            {48717, 5, 111, 720.0, 601.4, 7049.7, 4, 1, 80}, {48769, 4, 101, 470.0, 1048.8, 22046.3, 3, 2, 40},
            {48767, 4, 107, 590.0, 1339.8, 28157.9, 3, 2, 40}, {48768, 4, 113, 810.0, 1795.0, 35057.9, 3, 2, 40}};
        for (Object[] r : rows) {
            Native950Farming.Crop c = Native950Farming.crop((Integer) r[0]);
            require(c != null && c.type == (Integer) r[1] && c.level == (Integer) r[2] && c.plantXp == (Double) r[3] && c.harvestXp == (Double) r[4]
                    && c.checkXp == (Double) r[5] && c.maxPicks == (Integer) r[6] && c.yieldPerPick == (Integer) r[7] && c.regrowMinutes == (Integer) r[8],
                    "Infobox Seed values for " + r[0]);
        }
        // Ciku: check health, then three picks of two ciku each; the 120 fruit trees publish potXP 1.
        WorldObject fruit = f.station(7962);
        Native950Farming.Crop ciku = Native950Farming.crop(48769);
        require(ciku.potXp == 1.0 && Native950Farming.crop(5283).potXp == 1.2, "Seedling XP (potXP) per seed");
        f.reset(fruit);
        f.place(fruit, ciku, ciku.cycles, 0, 1, Native950Farming.PROTECTED);
        double xp = f.xp();
        require(Native950Farming.check(f.p, fruit), "Ciku check refused");
        f.run(6);
        near(f.xp() - xp, 22046.3, "ciku check XP");
        xp = f.xp();
        for (int i = 0; i < 3; i++) { Native950Farming.harvest(f.p, fruit); f.run(10); }
        require(f.take(48584) == 6, "Ciku did not yield three picks of two");
        near(f.xp() - xp, 3 * 1048.8, "ciku harvest XP");
        // "If players do not have the required Farming level when they harvest a crop, they will not receive experience."
        WorldObject cactus = f.station(7771);
        Native950Farming.Crop dragon = Native950Farming.crop(48763);
        f.reset(cactus);
        f.level(Skills.FARMING, 94);
        f.place(cactus, dragon, dragon.cycles, 3, 1, Native950Farming.PROTECTED | Native950Farming.CHECKED);
        xp = f.xp();
        Native950Farming.harvest(f.p, cactus);
        f.run(6);
        require(f.take(48771) >= 1, "Under-level dragonfruit harvest gave nothing");
        require(f.xp() == xp, "Under-level harvest granted XP");
        f.level(Skills.FARMING, 120);
        System.out.println("PASS: 8 crops of the 120 update (values, check, 2-per-pick fruit), no harvest XP below the level");
    }

    // ----- special patches ------------------------------------------------------------------------

    static void specialPatches(Fixture f) {
        f.level(Skills.FARMING, 120);
        // Taverley potato patch: potatoes only, cannot get diseased, its own short morph table.
        WorldObject taverley = f.station(66572);
        Native950Farming.Crop potato = Native950Farming.crop(5318), cabbage = Native950Farming.crop(5324);
        require(potato.allows(66572) && !cabbage.allows(66572), "Taverley potato patch seed filter");
        f.reset(taverley);
        f.place(taverley, potato, 0, 0, 3, 0);
        require("Potato seed".equals(Native950Farming.definition(f.p, taverley).name), "Taverley potato stage-0 morph");
        f.place(taverley, potato, potato.cycles, 0, 3, 0);
        require("Potato".equals(Native950Farming.definition(f.p, taverley).name), "Taverley potato grown morph");
        f.place(taverley, potato, 1, 0, 3, 0);
        require(!Native950Farming.advance(f.plot(), f.plot().cycleAt + potato.cycleMillis(), b -> 0).diseased(), "Taverley potato patch got diseased");
        require(Native950QLetThemEatPie.potatoesGrowing(f.p), "Let Them Eat Pie does not see the Taverley potatoes");
        // Wilderness flower patch grows only limpwurt; the Trollheim herb patch is immune.
        require(Native950Farming.crop(5100).allows(37988) && !Native950Farming.crop(5096).allows(37988), "Wilderness flower patch filter");
        WorldObject troll = f.station(18816);
        Native950Farming.Crop guam = Native950Farming.crop(5291);
        f.reset(troll);
        f.place(troll, guam, 1, 0, 3, 0);
        require(!Native950Farming.advance(f.plot(), f.plot().cycleAt + guam.cycleMillis(), b -> 0).diseased(), "Trollheim herbs got diseased");
        // Spirit trees: 1 at 83, 2 at 86 after the canonical Prisoner quest; the checked tree shows the travel morph.
        WorldObject sarim = f.station(8338), etc = f.station(8382);
        Native950Farming.Crop spirit = Native950Farming.crop(5317);
        f.clearAll();
        f.level(Skills.FARMING, 83);
        long now = System.currentTimeMillis();
        f.restore(Arrays.asList(new Native950Farming.Plot(8338, sarim.getX(), sarim.getY(), 0, 5317, now, true, 0, 1, 1 << 13, now),
                Native950FarmingConstructionAcceptance.empty(etc)));
        f.beside(etc);
        f.give(Native950Farming.TROWEL, 1);
        f.give(spirit.sapling, 1);
        Native950Farming.plant(f.p, etc, spirit.sapling);
        f.run(5);
        require(f.amount(spirit.sapling) == 1, "A second spirit tree was planted at level 83");
        f.level(Skills.FARMING, 86);
        Native950FarmingSpiritTreesAcceptance.quest(f.p,12,true);
        require(Native950Farming.plant(f.p, etc, spirit.sapling), "Spirit tree plant refused at 86");
        f.run(5);
        require(f.amount(spirit.sapling) == 0 && f.amount(Native950Farming.PLANT_POT) == 1, "Spirit sapling not planted at 86");
        f.level(Skills.FARMING, 120);
        f.reset(sarim);
        f.place(sarim, spirit, spirit.cycles, 0, 1, Native950Farming.PROTECTED | Native950Farming.CHECKED);
        require("Talk to".equals(Native950Farming.definition(f.p, sarim).options[0]) && Native950Farming.grownSpiritTree(f.p, sarim), "Grown spirit tree morph");
        // Money tree: three cash bags, the 60,000 check XP with the first pick, then it disappears.
        WorldObject money = f.station(114528);
        Native950Farming.Crop mt = Native950Farming.crop(48770);
        f.reset(money);
        f.place(money, mt, mt.cycles, 3, 1, 0);
        double xp = f.xp();
        for (int i = 0; i < 4 && f.plot().seedId != 0; i++) { Native950Farming.harvest(f.p, money); f.run(8); }
        require(f.take(48775) == 3 && f.plot().seedId == 0, "Money tree did not give three cash bags and vanish");
        near(f.xp() - xp, 60000, "money tree XP");
        // Crystal tree: planted grown, first blossom after the next midnight UTC, doubled by Tirannwn quiver 4.
        WorldObject crystal = f.station(92722);
        Native950Farming.Crop ct = Native950Farming.crop(32264);
        f.reset(crystal);
        f.give(ct.seed, 1);
        f.give(Native950Farming.DIBBER, 1);
        xp = f.xp();
        require(Native950Farming.plant(f.p, crystal, ct.seed), "Crystal acorn plant refused");
        f.run(5);
        near(f.xp() - xp, 50000, "crystal acorn plant XP");
        Native950Farming.Plot tree = f.plot();
        require(!tree.harvestable(), "A crystal tree blossomed on the day it was planted");
        long midnight = (System.currentTimeMillis() / 86400000L + 1) * 86400000L;
        require(Native950Farming.advance(tree, midnight - 1, b -> 0).picks() == 0 && Native950Farming.advance(tree, midnight, b -> 0).picks() == 1, "Crystal blossom not at 00:00 UTC");
        f.restore(Arrays.asList(tree.with(tree.flags, 1, 0, tree.cycleAt)));
        xp = f.xp();
        Native950Farming.harvest(f.p, crystal);
        f.run(6);
        require(f.take(32270) == 1, "Crystal tree blossom");
        near(f.xp() - xp, 2000, "crystal blossom XP");
        // Evil turnip: one 5-minute cycle, 41 plant / 46 harvest XP.
        WorldObject turnip = f.station(23760);
        Native950Farming.Crop et = Native950Farming.crop(12148);
        f.reset(turnip);
        f.place(turnip, et, et.cycles, 1, 1, 0);
        xp = f.xp();
        Native950Farming.harvest(f.p, turnip);
        f.run(6);
        require(f.take(12134) == 1 && f.plot().seedId == 0, "Evil turnip harvest");
        near(f.xp() - xp, 46, "evil turnip XP");
        // Herblore Habitat: vine flowers accept a watering can; vine herbs use harvest lives; vine bushes regrow every 5 minutes.
        WorldObject vf = f.station(56685);
        Native950Farming.Crop red = Native950Farming.crop(19922);
        f.reset(vf);
        f.place(vf, red, 1, 0, 1, 0);
        f.give(5340, 1);
        require(Native950Farming.water(f.p, vf), "Vine flower watering refused");
        f.run(6);
        require(f.plot().watered(), "Vine flower did not store the watered flag");
        require(Native950Farming.crop(19897).usesHarvestLives() && Native950Farming.crop(19897).low == 52, "Vine herb low/high pair (Module:SkillUtils/SeedData)");
        Native950Farming.Crop lerg = Native950Farming.crop(19937);
        require(lerg.regrows() && lerg.regrowMinutes == 5 && lerg.maxPicks == 4, "Lergberry regrowth");
        System.out.println("PASS: Taverley potato, Wilderness limpwurt, Trollheim immunity, spirit tree limit + travel morph, money tree, "
                + "crystal tree daily blossom, evil turnip, Herblore Habitat vines");
    }

    // ----- trees ----------------------------------------------------------------------------------

    static void trees(Fixture f) {
        f.level(Skills.FARMING, 120);
        WorldObject patch = f.station(8388);
        Native950Farming.Crop willow = Native950Farming.crop(5313), oak = Native950Farming.crop(5312);
        // Willow branches: none at the check, one per 5 minutes afterwards, at most six; cut with secateurs for no XP.
        f.reset(patch);
        f.place(patch, willow, willow.cycles, 0, 1, Native950Farming.PROTECTED);
        Native950Farming.check(f.p, patch);
        f.run(6);
        Native950Farming.Plot checked = f.plot();
        require(checked.checked() && checked.picks() == 0, "A checked willow started with branches");
        require(Native950Farming.advance(checked, checked.cycleAt + 30 * 60000L, b -> 0).picks() == 6
                && Native950Farming.advance(checked, checked.cycleAt + 90 * 60000L, b -> 0).picks() == 6, "Willow branches: 1 per 5 minutes up to six");
        f.restore(Arrays.asList(checked.with(checked.flags, 6, checked.stage(), checked.cycleAt)));
        f.give(Native950Farming.SECATEURS, 1);
        double xp = f.xp();
        require(Native950Farming.use(f.p, patch, Native950Farming.SECATEURS), "Secateurs on a willow refused");
        f.run(6);
        require(f.take(Native950Farming.WILLOW_BRANCH) == 6 && f.plot().picks() == 0, "Cutting did not give six willow branches");
        require(f.xp() == xp, "Willow branches granted XP");
        // Oak: chop for oak logs and Woodcutting XP; digging the stump gives oak roots and empties the patch.
        f.reset(patch);
        f.place(patch, oak, oak.cycles, 0, 1, Native950Farming.PROTECTED | Native950Farming.CHECKED);
        f.give(1351, 1);
        f.level(Skills.WOODCUTTING, 99);
        double wc = f.p.getSkills().getXp(Skills.WOODCUTTING);
        for (int i = 0; i < 300 && !f.plot().chopped() && f.amount(1521) < 20; i++) { if (f.p.getActionManager().getAction() == null) Native950Farming.chop(f.p, patch); f.run(4); }
        int logs = f.take(1521);
        require(logs >= 1, "Chopping a farmed oak gave no logs");
        near(f.p.getSkills().getXp(Skills.WOODCUTTING) - wc, 37.5 * logs, "oak Woodcutting XP per log");
        f.p.getActionManager().forceStop();
        f.place(patch, oak, oak.cycles, 0, 1, Native950Farming.PROTECTED | Native950Farming.CHECKED | Native950Farming.CHOPPED);
        f.give(952, 1);
        require(Native950Farming.clear(f.p, patch), "Stump dig refused");
        f.run(12);
        require(f.take(6043) >= 1 && f.plot().seedId == 0 && f.plot().cleared, "Digging the stump gave no oak roots");
        System.out.println("PASS: willow branches (0 at check, 1/5 min, max 6, no XP), farmed oak logs + WC XP (" + logs + " logs), stump roots");
    }

    // ----- growth items ---------------------------------------------------------------------------

    static void growthItems(Fixture f) {
        f.level(Skills.FARMING, 120);
        WorldObject allotment = f.station(8550), herbPatch = f.station(8150), tree = f.station(8388);
        Native950Farming.Crop potato = Native950Farming.crop(5318), guam = Native950Farming.crop(5291), oak = Native950Farming.crop(5312);
        require(potato.growthPotion == 44027 && guam.growthPotion == 44026 && oak.growthPotion == 44023, "Growth potion types from the seed infoboxes");
        f.reset(allotment);
        f.place(allotment, potato, 1, 0, 3, Native950Farming.LIVES);
        f.give(44023, 1);
        Native950Farming.use(f.p, allotment, 44023);
        f.run(5);
        require(f.plot().stage() == 1 && f.amount(44023) == 1, "A woody growth potion worked on potatoes");
        f.give(44027, 1);
        require(Native950Farming.use(f.p, allotment, 44027), "Sundry growth potion refused");
        f.run(5);
        require(f.plot().grown() && f.amount(44027) == 0, "Sundry growth potion did not grow the potatoes");
        f.reset(herbPatch);
        f.place(herbPatch, guam, 0, 0, 3, Native950Farming.LIVES);
        f.give(44022, 1);
        Native950Farming.use(f.p, herbPatch, 44022);
        f.run(5);
        require(f.plot().grown(), "Universal growth potion did not grow a herb");
        // Ultra-growth: two stages, once per tree, the vial loses a dose.
        f.reset(tree);
        f.place(tree, oak, 1, 0, 1, Native950Farming.PROTECTED);
        f.give(30770, 1);
        require(Native950Farming.use(f.p, tree, 30770), "Ultra-growth refused");
        f.run(5);
        require(f.plot().stage() == 3 && f.amount(30772) == 1, "Ultra-growth did not skip two stages");
        Native950Farming.use(f.p, tree, 30772);
        f.run(5);
        require(f.plot().stage() == 3 && f.amount(30772) == 1, "A second ultra-growth dose worked");
        // Patch bomb: the whole herb patch at once, noted, with the per-herb XP; the patch empties.
        f.reset(herbPatch);
        f.place(herbPatch, guam, guam.cycles, 0, 4, Native950Farming.LIVES | Native950Farming.PROTECTED);
        f.give(Native950Farming.PATCH_BOMB, 1);
        double xp = f.xp();
        require(Native950Farming.use(f.p, herbPatch, Native950Farming.PATCH_BOMB), "Patch bomb refused");
        f.run(6);
        int notes = f.amount(200);
        require(notes >= 4 && f.amount(Native950Farming.PATCH_BOMB) == 0 && f.plot().seedId == 0, "Patch bomb did not note a 4-life herb patch: " + notes);
        near(f.xp() - xp, guam.harvestXp * notes, "patch bomb XP");
        System.out.println("PASS: supreme growth potions by type, ultra-growth once for two stages, patch bomb noted harvest");
    }

    // ----- payments -------------------------------------------------------------------------------

    static void payments(Fixture f) {
        f.level(Skills.FARMING, 120);
        WorldObject allotment = f.station(8550), sarim = f.station(8338);
        Native950Farming.Crop potato = Native950Farming.crop(5318), spirit = Native950Farming.crop(5317);
        // "Noted payments are accepted": two noted buckets of compost for potatoes.
        f.reset(allotment);
        f.place(allotment, potato, 1, 0, 3, Native950Farming.LIVES);
        f.give(6033, 2);
        require(Native950Farming.use(f.p, allotment, 6033), "Noted payment refused");
        f.run(5);
        require(f.plot().guarded() && f.amount(6033) == 0, "Noted compost was not accepted as payment");
        // Spirit tree: all three items; the tree farmer outfit takes one off each amount (minimum 1).
        f.reset(sarim);
        f.place(sarim, spirit, 1, 0, 1, 0);
        for (int slot : new int[]{Equipment.SLOT_HAT, Equipment.SLOT_CHEST, Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET}) f.equip(slot, -1);
        int[] tree = Native950FarmingBoosts.ELITE[Native950FarmingBoosts.TREE];
        int[] slots = {Equipment.SLOT_HAT, Equipment.SLOT_CHEST, Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET};
        for (int i = 0; i < 5; i++) f.equip(slots[i], tree[i]);
        f.give(4012, 5); f.give(4014, 1); f.give(9082, 1);
        require(Native950Farming.protect(f.p, sarim), "Spirit tree payment refused");
        f.run(5);
        require(f.plot().guarded() && f.amount(4012) == 1 && f.amount(4014) == 0 && f.amount(9082) == 0, "Spirit tree payment with the tree outfit discount");
        f.clearAll();
        // The gardeners' "Pay" option (18 July 2022: "Farmers now have Pay as their left-click option").
        int pay = 0;
        for (int id : Native950FarmingGardeners.GARDENERS) {
            String[] ops = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id).menuOptions;
            if (ops != null) for (String op : ops) if ("Pay".equals(op)) { pay++; break; }
        }
        require(pay == 19, "Measured 19 of the 24 gardener ids with a Pay option in the 950 cache, now " + pay);
        f.reset(allotment);
        f.place(allotment, potato, 1, 0, 3, Native950Farming.LIVES);
        require(Native950Farming.gardenerOffer(f.p, allotment) != null, "No gardener offer for growing potatoes");
        f.give(6032, 2);
        require(Native950Farming.payGardener(f.p, allotment) && f.plot().guarded() && f.amount(6032) == 0, "Paying through the gardener failed");
        require(Native950Farming.gardenerOffer(f.p, allotment) == null, "The gardener offered to protect a protected crop");
        WorldObject treePatch = f.station(8388);
        Native950Farming.Crop oak = Native950Farming.crop(5312);
        f.reset(treePatch);
        f.place(treePatch, oak, oak.cycles, 0, 1, Native950Farming.PROTECTED | Native950Farming.CHECKED);
        require(Native950Farming.treeClearOffer(f.p, treePatch) != null, "No tree removal offer");
        f.give(995, 150);
        require(!Native950Farming.gardenerClearTree(f.p, treePatch, 200) && f.plot().seedId == oak.seed, "The gardener removed a tree for 150 coins");
        f.give(995, 50);
        require(Native950Farming.gardenerClearTree(f.p, treePatch, 200) && f.plot().seedId == 0 && f.amount(995) == 0, "200-coin tree removal failed");
        System.out.println("PASS: noted gardener payments, the three-item spirit tree payment, tree farmer discount, gardeners' Pay and 200-coin tree removal");
    }

    // ----- boosts ---------------------------------------------------------------------------------

    static void boosts(Fixture f) {
        WorldObject falador = f.station(8550), catherby = f.station(8552);
        // Farmer's outfit 1% a piece + 1% set; Falador shield 2+ adds 10% on the Falador allotment only.
        f.clearAll();
        int[] slots = {Equipment.SLOT_HAT, Equipment.SLOT_CHEST, Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET};
        for (int i = 0; i < 5; i++) f.equip(slots[i], Native950FarmingBoosts.ELITE[Native950FarmingBoosts.MASTER][i]);
        require(Native950FarmingBoosts.experiencePercent(f.p,8552)==0,"Never-worn farmer outfit supplied free elite XP");
        for (int i = 0; i < 5; i++) f.equip(slots[i], Native950FarmingBoosts.FARMER[i]);
        require(Native950FarmingBoosts.experiencePercent(f.p, 8552) == 6, "Farmer's outfit 6%");
        f.equip(Equipment.SLOT_SHIELD, 14579);
        require(Native950FarmingBoosts.experiencePercent(f.p, 8550) == 16 && Native950FarmingBoosts.experiencePercent(f.p, 8552) == 6, "Falador shield 3 only on the Falador allotment");
        rakeXp(f, falador, 4 * 1.16);
        rakeXp(f, catherby, 4 * 1.06);
        f.clearAll();
        for (int i = 0; i < 5; i++) f.equip(slots[i], Native950FarmingBoosts.ELITE[Native950FarmingBoosts.MASTER][i]);
        require(Native950FarmingBoosts.experiencePercent(f.p, 8552) == 6 && Native950FarmingBoosts.lifeSavePercent(f.p) == 10
                && Native950FarmingBoosts.payment(f.p, 5) == 3 && Native950FarmingBoosts.payment(f.p, 1) == 1, "Master farmer outfit effects");
        f.equip(Equipment.SLOT_HAT,Native950FarmingBoosts.ELITE[Native950FarmingBoosts.CROP][0]);
        require(Native950FarmingBoosts.lifeSavePercent(f.p)==5 && Native950FarmingBoosts.cropEffects(f.p),"Master substitutions lost crop set bonus");
        f.equip(Equipment.SLOT_CHEST,Native950FarmingBoosts.ELITE[Native950FarmingBoosts.TREE][1]);
        require(!Native950FarmingBoosts.cropEffects(f.p)&&!Native950FarmingBoosts.treeEffects(f.p),"Two base farming outfits combined");
        for (int i = 0; i < 5; i++) f.equip(slots[i],Native950FarmingBoosts.ELITE[Native950FarmingBoosts.MASTER][i]);
        // Crop/master outfit auto-waters planted allotments; the Farming master cape adds free supercompost.
        f.equip(Equipment.SLOT_CAPE, 31291);
        f.level(Skills.FARMING, 120);
        require(Native950SkillcapePerks.farmingMaster(f.p) && Native950SkillcapePerks.farming(f.p), "Farming master cape not recognised");
        f.reset(catherby);
        f.give(Native950Farming.DIBBER, 1);
        f.give(5318, 3);
        Native950Farming.plant(f.p, catherby, 5318);
        f.run(5);
        Native950Farming.Plot auto = f.plot();
        require(auto.compost == 2 && auto.harvestRemaining == 5 && auto.watered(), "Master cape supercompost / master outfit auto-water: " + auto.compost + "/" + auto.watered());
        f.clearAll();
        // Farming cape perk: the whole remaining crop at once, noted.
        f.equip(Equipment.SLOT_CAPE, 9810);
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        f.reset(catherby);
        f.place(catherby, potato, potato.cycles, 0, 3, Native950Farming.LIVES | Native950Farming.PROTECTED);
        Native950Farming.Plot grown = f.plot();
        int base = Native950Farming.remaining(f.p, potato, grown, 1000, b -> 255);
        require(base == 3, "Every-miss remaining harvest must equal the lives");
        require(Native950Farming.deliverAll(f.p, catherby, potato, grown, base, 0), "Cape delivery refused");
        require(f.amount(1943) == 3 && f.plot().seedId == 0, "Cape perk did not note the whole harvest");
        f.clearAll();
        // Farming urn: the base harvest XP (full after 1,100), only for crops up to the urn's level.
        f.reset(catherby);
        f.place(catherby, potato, potato.cycles, 0, 3, Native950Farming.PROTECTED);
        f.give(40808, 1);
        f.give(952, 1);
        Native950Farming.harvest(f.p, catherby);
        f.run(4);
        Item urn = null;
        for (int s = 0; s < 28; s++) { Item i = f.p.getInventory().getItem(s); if (i != null && i.getId() == 40809) urn = i; }
        require(urn != null && urn.getCharges() == 90, "Cracked farming urn did not take the 9 base XP: " + (urn == null ? "none" : urn.getCharges()));
        require(Native950FarmingBoosts.fillUrn(f.p, 95, 100) == 0, "A cracked urn filled from a level-95 crop");
        f.clearAll();
        // Modified farmer's hat: 2% seed saving; juju farming potion: 1/3 extra herb.
        f.equip(Equipment.SLOT_HAT, Native950FarmingBoosts.MODIFIED_HAT);
        require(Native950FarmingBoosts.savesSeed(f.p, b -> 1) && !Native950FarmingBoosts.savesSeed(f.p, b -> 2), "Modified farmer's hat 2%");
        if (f.p.jujuPotions == null) { f.p.jujuPotions = new JujuPotionManager(); f.p.jujuPotions.setPlayer(f.p); }
        require(!Native950FarmingBoosts.jujuExtraHerb(f.p, Native950FarmingPatches.HERB, b -> 0), "Juju extra herb without the potion");
        f.p.jujuPotions.addActive(Pots.Effects.FARMING_JUJU, 0, 6);
        require(Native950FarmingBoosts.jujuExtraHerb(f.p, Native950FarmingPatches.HERB, b -> 0) && !Native950FarmingBoosts.jujuExtraHerb(f.p, Native950FarmingPatches.HERB, b -> 1)
                && !Native950FarmingBoosts.jujuExtraHerb(f.p, Native950FarmingPatches.ALLOTMENT, b -> 0), "Juju farming potion 1/3 on herbs only");
        f.clearAll();
        System.out.println("PASS: farmer's outfit 6%, Falador shield 10%, master outfit, master cape supercompost, Farming cape noted harvest, "
                + "farming urns, modified farmer's hat, juju farming potion");
    }

    static void rakeXp(Fixture f, WorldObject o, double expected) {
        f.clearBag();
        f.beside(o);
        f.restore(Arrays.asList(new Native950Farming.Plot(o.getId(), o.getX(), o.getY(), o.getPlane(), 0, 0, false, 0, 0)));
        f.give(Native950Farming.RAKE, 1);
        double xp = f.xp();
        Native950Farming.rake(f.p, o);
        f.run(12);
        near(f.xp() - xp, expected * 3, "raking XP at " + o.getId());
    }

    // ----- fixture ----------------------------------------------------------------------------------

    static final class Fixture implements AutoCloseable {
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[]{9, 5, 0, 3}), new Native950Isaac(new int[]{59, 55, 50, 53}), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p;
        final Map<Integer, WorldObject> stations = new HashMap<>();
        WorldObject current;

        Fixture() {
            p = Player.createNative950("farm-wikipass", new WorldTile(3217, 3258, 0), channel);
            p.setActive(true);
            Native950World.installVarpSink(p);
            World.addNative950Player(p, 1);
            World.updateEntityRegion(p);
            p.loadMapRegions();
            p.setClientHasLoadedMapRegion();
            Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(Native950FarmingConstructionAcceptance.catalog()).withLegacyDrops()));
            p.resetMasks();
            drain();
            level(Skills.FARMING, 120);
        }

        WorldObject station(int id) {
            WorldObject known = stations.get(id);
            if (known != null) { beside(known); current = known; return known; }
            for (int y = 3255; y < 3300; y++) for (int x = 3205; x < 3260; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
                boolean clear = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                    if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                if (!clear) continue;
                World.spawnObject(o);
                stations.put(id, o);
                beside(o);
                current = o;
                return o;
            }
            throw new AssertionError("No station site " + id);
        }

        void beside(WorldObject o) {
            p.resetWalkSteps();
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                if (!World.isFloorFree(0, o.getX() + dx, o.getY() + dy, 1)) continue;
                p.setLocation(new WorldTile(o.getX() + dx, o.getY() + dy, 0));
                World.updateEntityRegion(p);
                p.resetMasks();
                if (Native950Mining.current(o) && Native950Mining.inReach(p, o)) { current = o; return; }
            }
            throw new AssertionError("No reachable side " + o.getId());
        }

        void reset(WorldObject o) {
            clearBag();
            beside(o);
            restore(Arrays.asList(Native950FarmingConstructionAcceptance.empty(o)));
        }

        void restore(List<Native950Farming.Plot> rows) { Native950Farming.restore(p, rows); Native950Farming.refresh(p); }

        void place(WorldObject o, Native950Farming.Crop c, int stage, int picks, int remaining, int flags) {
            long now = System.currentTimeMillis();
            int packed = (flags & (63 | Native950Farming.LIVES | Native950Farming.ULTRA)) | ((picks & Native950Farming.MAX_PICKS) << 6) | ((stage & 255) << 13);
            restore(Arrays.asList(new Native950Farming.Plot(o.getId(), o.getX(), o.getY(), o.getPlane(), c.seed, now - c.growMillis - 1000, true, 0, remaining, packed, now)));
        }

        Native950Farming.Plot plot() {
            for (Native950Farming.Plot r : Native950Farming.snapshot(p)) if (current != null && r.objectId == current.getId()) return r;
            return Native950Farming.snapshot(p).get(0);
        }

        void equip(int slot, int id) { p.getEquipment().getItems().set(slot, id < 0 ? null : new Item(id, 1)); }
        void give(int id, int n) { require(Native950Skilling.giveItem(p, id, n), "Give " + id + "x" + n); }
        int amount(int id) { return p.getInventory().items.getNumberOf(id); }
        int take(int id) { int n = 0; for (int s = 0; s < 28; s++) { Item i = p.getInventory().items.get(s); if (i != null && i.getId() == id) { n += i.getAmount(); p.getInventory().items.set(s, null); } } return n; }
        double xp() { return p.getSkills().getXp(Skills.FARMING); }
        void level(int skill, int n) { p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, n)); p.getSkills().setLevelWithoutRefresh(skill, n); }
        void clearBag() { p.getActionManager().forceStop(); p.resetWalkSteps(); p.resetMasks(); for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null); }
        void clearAll() { clearBag(); for (int s = 0; s < 15; s++) p.getEquipment().getItems().set(s, null); }
        void run(int n) { for (int i = 0; i < n; i++) { p.processEntity(); p.processEntityUpdate(); drain(); p.resetMasks(); } }
        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object m;
            while ((m = channel.readOutbound()) != null) ReferenceCountUtil.release(m);
            channel.checkException();
            require(transport.terminalFailure() == null, "Transport failed");
        }
        @Override public void close() {
            p.getActionManager().forceStop();
            for (WorldObject o : stations.values()) World.removeObject(o);
            Native950Skilling.detach(p);
            World.removeNative950Player(p);
            channel.finishAndReleaseAll();
        }
    }

    static void near(double got, double want, String what) {
        require(Math.abs(got - want) < 1e-6 * Math.max(1, Math.abs(want)), "Wrong " + what + ": expected " + want + " got " + got);
    }

    static void require(boolean ok, String why) {
        checks++;
        if (!ok) throw new AssertionError(why);
    }
}
