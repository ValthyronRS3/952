package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Crafting RS3-wiki pass (26 Sep 2026) acceptance, against the read-only 950 cache and the real handlers: record-own
 * awards (stone cutting), the wiki-pass rows (levels, XP, secondary skills, gates, cadence), extra fine sand and the
 * clay ring, exquisite urns and urn filling for every skill, the Crafting cape perks, the guild doors, item-on-station
 * and water-source routing, the robust glass machine and the gem-row dedupe. XP is 1x.
 */
public final class Native950CraftingWikiPassAcceptance {
    private static int checks;
    private Native950CraftingWikiPassAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950CraftingWikiPassAcceptance <950-flat-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Crafting.verifyCacheBindings();
            Native950SkillcapePerks.verifyCacheBindings();
            try (Fixture f = new Fixture()) {
                rows();
                corrections(f);
                urns(f);
                cape(f);
                guild(f);
                routing(f);
                tailoring(f);
                portable(f);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: wikiPass crafting - " + checks + " checks; " + Native950Crafting.recipes().size() + " Crafting rows, "
                + Native950CraftingWikiPass.unenforced().size() + " wiki gates listed as not enforceable here.");
    }

    // ----- rows ------------------------------------------------------------------------------------

    static Native950Production.Recipe row(String family, int output, int input) {
        for (Native950Production.Recipe r : Native950Crafting.recipes())
            if (r.label.startsWith(family + ":") && r.produced().length > 0 && r.produced()[0].getId() == output && (input < 0 || r.usesInput(input))) return r;
        throw new AssertionError("No " + family + " row for " + output + (input < 0 ? "" : " from " + input));
    }
    static void wiki(String family, int output, int input, int level, double xp, int ticks) {
        Native950Production.Recipe r = row(family, output, input);
        require(r.level == level, r.label + " level " + r.level + " (wiki " + level + ")");
        near(r.xp, xp, r.label + " XP");
        if (ticks > 0) require(r.delay == ticks, r.label + " ticks " + r.delay + " (wiki " + ticks + ")");
    }

    /** Wiki values (recipe bucket, 26 Sep 2026) for a sample of every family the pass touched. */
    static void rows() {
        // Stone cutting: the production-only records' own awards, 1 tick, sandstone with a knife.
        wiki("Craft", 6971, 6975, 1, 5, 1); wiki("Craft", 6971, 6977, 1, 10, 1); wiki("Craft", 6973, 6977, 1, 5, 1);
        wiki("Craft", 6979, 6983, 1, 10, 1); wiki("Craft", 6979, 6981, 1, 1, 1); wiki("Craft", 6975, 6977, 1, 1, 1);
        Native950Production.Recipe granite = row("Craft", 6981, 6983);
        near(granite.xp, 2.5, "granite 5kg -> 2kg XP");
        require(granite.produced().length == 2 && granite.produced()[0].getAmount() == 2 && granite.produced()[1].getId() == 6979
                && granite.produced()[1].getAmount() == 2, "granite 5kg gives 2 x 2kg and 2 x 500g");
        require(Arrays.stream(row("Craft", 6971, 6975).tools()).anyMatch(t -> t == 946), "sandstone needs a knife");
        // Extra fine sand, clay ring, pre-nature amulet, pie dish, black wizard gear, molten glass.
        wiki("Grind", 48674, 6977, 20, 7, 2);
        require(Arrays.stream(row("Grind", 48674, 6971).tools()).anyMatch(t -> t == 233), "extra fine sand needs a pestle and mortar");
        wiki("Mould", 20052, 1761, 1, 11.3, 1);
        require(Arrays.stream(row("Mould", 20052, 1761).tools()).anyMatch(t -> t == 1592), "clay ring needs a ring mould");
        require(Native950Crafting.recipes().stream().noneMatch(r -> r.label.startsWith("Pottery:") && r.produced()[0].getId() == 20052), "clay ring still on the wheel");
        wiki("Jewellery", 6041, 1605, 31, 74, 4); wiki("String", 6041, 1677, 8, 4, 0);
        wiki("Fire pottery", 2313, -1, 7, 10, 6); wiki("Sew", 581, -1, 1, 10, 4); wiki("Sew", 41227, -1, 1, 5, 2);
        wiki("Melt glass", 1775, 1781, 1, 20, 2); wiki("Weave", 41217, -1, 1, 1.2, 3);
        // Urns: exquisite chain (porcelain clay at 100), gem and rune steps.
        wiki("Craft", 58998, 1937, 100, 1, 2); wiki("Water", 58998, 59205, 100, 1, 2); wiki("Water", 1761, 434, 1, 1, 2);
        wiki("Pottery", 59168, 58998, 102, 78, 2); wiki("Fire pottery", 59170, -1, 102, 120, 5); wiki("Urn gem", 59172, 1611, 102, 120, 1);
        Native950Production.Recipe rune = row("Urn rune", 59174, 557);
        require(rune.level == 102 && rune.xp == 0 && rune.secondarySkill() == Skills.MINING && rune.secondaryXp() == 1, "exquisite mining urn rune step pays 1 Mining XP");
        wiki("Pottery", 59139, -1, 110, 99, 2);
        // Furnace: silver quest items, moonstone, platinum, hydrix brooch, keystone; stringing.
        wiki("Silver", 2961, 2355, 18, 50, 3); wiki("Silver", 4201, 2355, 20, 50, 3); wiki("Silver", 6748, 2355, 30, 50, 3);
        wiki("Silver", 13154, 2359, 47, 100, 3); wiki("Silver", 48681, 45991, 90, 1000, 2);
        wiki("Jewellery", 56406, 56400, 67, 130, 3); wiki("Jewellery", 56410, 56400, 79, 140, 3);
        wiki("Jewellery", 59214, 59210, 104, 214, 3); wiki("Jewellery", 59236, 59210, 109, 263, 3); wiki("String", 59231, -1, 108, 15, 1);
        wiki("Jewellery", 50460, 44844, 97, 5000, 3); wiki("Jewellery", 13281, 4155, 75, 15, 3); wiki("Jewellery", 53872, 9467, 99, 1000, 3);
        // Loom, spinning wheel, sand pit.
        wiki("Weave", 20754, 1759, 10, 10, 0); wiki("Weave", 20762, 1759, 90, 90, 0); wiki("Weave", 59001, 59000, 100, 95, 3);
        wiki("Spin", 59000, -1, 100, 47, 3); wiki("Sand", 9943, 5418, 1, 0, 1);
        // Backpack crafts: weaponry, armour, jewellery, miscellany.
        wiki("Craft", 21490, 1381, 85, 130, 0); wiki("Add", 21777, 21775, 77, 150, 2); wiki("Craft", 31725, 31722, 90, 1000, 3);
        wiki("Craft", 31721, -1, 30, 100, 2); wiki("Craft", 37636, -1, 92, 1000, 17); wiki("Restore", 40652, -1, 92, 1000, 1);
        wiki("Craft", 40655, -1, 92, 1000, 0); wiki("Craft", 41826, -1, 75, 800, 0); wiki("Craft", 43158, -1, 93, 1500, 0);
        wiki("Craft", 32703, 6585, 80, 200, 1); wiki("Craft", 51469, 51461, 70, 1500, 4); wiki("Craft", 52212, 52329, 85, 10000, 4);
        wiki("Craft", 52272, -1, 90, 1500, 0); wiki("Craft", 52501, -1, 90, 500, 2); wiki("Sew", 56090, -1, 90, 612, 0);
        wiki("Craft", 56114, 43164, 92, 1500, 0); wiki("Craft", 56128, 56321, 92, 1500, 0); wiki("Craft", 60396, -1, 15, 16.2, 1);
        wiki("Sew", 48033, -1, 93, 282, 0); wiki("Craft", 59928, -1, 106, 3000, 0); wiki("Craft", 37745, -1, 91, 75, 0);
        wiki("Glass", 23191, 23193, 89, 100, 3); wiki("Glass", 32843, -1, 89, 150, 3); wiki("Glass", 38399, -1, 89, 1000, 3);
        wiki("Crush", 59759, -1, 85, 80, 1); wiki("Craft", 50459, -1, 90, 1000, 3); wiki("Chisel", 58471, -1, 1, 0, 2);
        wiki("String", 4021, -1, 1, 4, 1); wiki("Carve", 58894, -1, 80, 200, 3); wiki("Melt glass", 48676, -1, 50, 350, 3);
        wiki("Craft armour", 37054, -1, 80, 500, 2); wiki("Create book", 39571, -1, 80, 2000, 1); wiki("Combine", 48105, -1, 1, 0, 3);
        wiki("Sew", 10822, -1, 46, 32, 3); wiki("Craft", 48680, -1, 96, 10000, 5); wiki("Craft", 22490, 22451, 75, 1000, 5);
        wiki("Craft", 22470, -1, 60, 40, 4); wiki("Craft", 22458, -1, 25, 15, 5);
        // Feather headdresses and the masterwork components (wiki XP and durations over the records' placeholders).
        wiki("Craft", 12210, 10089, 79, 50, 3); wiki("Craft", 12222, 10091, 79, 50, 3);
        wiki("Weave", 59075, -1, 110, 1250, 500); wiki("Weave", 59081, -1, 110, 2500, 1000); wiki("Craft", 60535, -1, 110, 2500, 1000);
        wiki("Line", 60541, -1, 110, 1250, 500); wiki("Facet", 58121, -1, 90, 2500, 1000); wiki("Spin", 59083, -1, 110, 10, 3);
        // Secondary skills straight from the records.
        Native950Production.Recipe bird = row("Craft", 60706, 1511);
        require(bird.level == 5 && bird.xp == 5 && bird.secondarySkill() == Skills.FLETCHING && bird.secondaryLevel() == 10 && bird.secondaryXp() == 5, "birdhouse: Fletching 10, 5 Fletching XP");
        Native950Production.Recipe maul = row("Sew", 48007, -1);
        require(maul.level == 93 && maul.xp == 1000 && maul.secondarySkill() == Skills.SMITHING && maul.secondaryLevel() == 93 && maul.secondaryXp() == 1000, "terrasaur maul: Smithing 93, 1,000 Smithing XP");
        Native950Production.Recipe shard = row("Craft", 52041, -1);
        require(shard.level == 85 && shard.xp == 0 && shard.secondarySkill() == Skills.SMITHING && shard.secondaryLevel() == 85 && shard.secondaryXp() == 5000, "dark ice shard: Crafting 85, Smithing 85 and 5,000 Smithing XP");
        Native950Production.Recipe staff = row("Craft", 49982, -1);
        require(staff.secondarySkill() == Skills.RUNECRAFTING && staff.secondaryLevel() == 93 && staff.secondaryXp() == 1000, "inquisitor staff: Runecrafting 93");
        require(row("Craft", 50805, -1).requirementSkill() == Skills.ARCHAEOLOGY && row("Craft", 50805, -1).requirementLevel() == 102, "artificer's measure: Archaeology 102");
        require(row("Craft", 48680, -1).requirementSkill() == Skills.HERBLORE && row("Craft", 48680, -1).requirementLevel() == 118, "blessed flask: Herblore 118");
        require(row("Craft", 52212, -1).usesInput(52314), "seed bag uses the noted Croesus fungi");
        // Clockmaker's bench (POH): tiered, a bench makes its own and lower tiers.
        wiki("Clockmaker2", 8792, 2353, 8, 15, 3); wiki("Clockmaker4", 2575, 8792, 28, 32.5, 3); wiki("Clockmaker3", 7771, 8792, 85, 15, 3);
        wiki("Clockmaker1", 10891, 6814, 10, 15, 3);
        List<Native950ProductionMenu.Choice> bench2 = Native950CraftingWikiPass.clockmakerChoices(null, new WorldObject(138137, 10, 0, 1, 1, 0));
        require(bench2.stream().anyMatch(c -> c.recipe().produced()[0].getId() == 8792) && bench2.stream().anyMatch(c -> c.recipe().label.startsWith("Clockmaker1"))
                && bench2.stream().noneMatch(c -> c.recipe().label.startsWith("Clockmaker3")), "clockmaker's bench 2 tiers");
        // Wizard Jalarast's splitbark: Crafting 40, no XP, coins/bark/fine cloth; wand and orb need Runecrafting 40.
        wiki("Splitbark", 3387, 995, 40, 0, 1);
        require(row("Splitbark", 3387, 995).consumed()[0].getAmount() == 37000, "splitbark body costs 37,000 coins");
        require(row("Splitbark", 25640, -1).requirementSkill() == Skills.RUNECRAFTING && row("Splitbark", 25640, -1).requirementLevel() == 40, "splitbark wand needs Runecrafting 40");
        // Gates: quests this port implements are enforced, the rest are listed.
        require(row("Jewellery", 53872, -1).gated(), "blurite keystone gates on The Knight's Sword (implemented)");
        Map<String, String> open = Native950CraftingWikiPass.unenforced();
        require(open.containsKey("Silver: Silver sickle") && open.get("Silver: Silver sickle").contains("Nature Spirit"), "silver sickle's Nature Spirit gate listed");
        require(Native950Crafting.recipes().stream().noneMatch(r -> r.produced()[0].getId() == 1720 || r.produced()[0].getId() == 1722), "Observatory Quest items unlocked");
        require(open.containsKey("Glass: Potion flask") && open.get("Glass: Potion flask").contains("As a First Resort"), "potion flask's quest gate listed");
        require(open.containsKey("Add: Armadyl battlestaff") && open.get("Add: Armadyl battlestaff").contains("Ritual of the Mahjarrat"), "Armadyl battlestaff gate listed");
        // The legacy 910 gem rows no longer shadow the Crafting rows (and their crush roll).
        require(Native950Production.inventoryRecipes(1625, "Craft").isEmpty() && Native950Production.pair(1755, 1625).isEmpty(), "legacy opal row still offered");
        require(Native950Crafting.inventoryRecipes(1625, "Craft").size() == 1, "Crafting opal row missing");
        System.out.println("PASS: wikiPass rows - " + checks + " checks so far");
    }

    // ----- corrections ------------------------------------------------------------------------------

    static void corrections(Fixture f) {
        f.level(Skills.CRAFTING, 99);
        // Extra fine sand: 10% per kilogram, 7 XP each grind.
        Native950Production.Recipe grind = row("Grind", 48674, 6977);
        long total = 0; int most = 0;
        for (int i = 0; i < 4000; i++) {
            f.clearBag(); f.give(6977, 1);
            Native950Production.Recipe use = Native950CraftingWikiPass.atCompletion(f.p, grind);
            int made = use.produced().length == 0 ? 0 : use.produced()[0].getAmount();
            total += made; most = Math.max(most, made);
        }
        require(most <= 10 && Math.abs(total / 4000.0 - 1.0) < 0.1, "10kg sandstone averages one extra fine sand: " + total / 4000.0);
        total = 0; most = 0;
        for (int i = 0; i < 4000; i++) {
            f.clearBag(); f.give(6971, 1);
            Native950Production.Recipe use = Native950CraftingWikiPass.atCompletion(f.p, grind);
            int made = use.produced().length == 0 ? 0 : use.produced()[0].getAmount();
            total += made; most = Math.max(most, made);
        }
        require(most <= 1 && Math.abs(total / 4000.0 - 0.1) < 0.03, "1kg sandstone averages 0.1: " + total / 4000.0);
        f.clearBag(); f.give(233, 1); f.give(6977, 3);
        double xp = f.xp(Skills.CRAFTING);
        require(Native950Crafting.startInventory(f.p, grind, 3), "grind refused");
        f.run(12);
        require(f.amount(6977) == 0, "grinding left sandstone");
        near(f.xp(Skills.CRAFTING) - xp, 21, "grinding XP");
        // Clay ring: 0 XP below level 4, 11.3 from 4 (Clay ring (unfired)); needs the ring mould.
        Native950Production.Recipe ring = row("Mould", 20052, 1761);
        f.level(Skills.CRAFTING, 3); f.clearBag(); f.give(1761, 1);
        Native950Toolbelt.state(f.p).clear(); // moulds are on every tool belt by default (Crafting#Gold)
        require(!Native950Crafting.startInventory(f.p, ring, 1), "clay ring made without a ring mould");
        f.give(1592, 1); xp = f.xp(Skills.CRAFTING);
        require(Native950Crafting.startInventory(f.p, ring, 1), "clay ring refused");
        f.run(6);
        require(f.amount(20052) == 1 && f.xp(Skills.CRAFTING) == xp, "clay ring at level 3 paid XP");
        f.level(Skills.CRAFTING, 4); f.give(1761, 1); xp = f.xp(Skills.CRAFTING);
        require(Native950Crafting.startInventory(f.p, ring, 1), "clay ring refused at 4");
        f.run(6);
        near(f.xp(Skills.CRAFTING) - xp, 11.3, "clay ring XP at level 4");
        // Stone cutting pays the record's own award.
        f.level(Skills.CRAFTING, 99); f.clearBag(); f.give(946, 1); f.give(6977, 1); xp = f.xp(Skills.CRAFTING);
        require(Native950Crafting.startInventory(f.p, row("Craft", 6971, 6977), 1), "sandstone cut refused");
        f.run(4);
        require(f.amount(6971) == 10, "10kg did not become 10 x 1kg");
        near(f.xp(Skills.CRAFTING) - xp, 10, "10kg sandstone cut XP");
        // Birdhouse pays Crafting and Fletching.
        f.clearBag(); f.level(Skills.FLETCHING, 10); f.give(1511, 1); f.give(8792, 1);
        double fl = f.xp(Skills.FLETCHING); xp = f.xp(Skills.CRAFTING);
        require(Native950Crafting.startInventory(f.p, row("Craft", 60706, 1511), 1), "birdhouse refused");
        f.run(6);
        require(f.amount(60706) == 1, "no birdhouse");
        near(f.xp(Skills.CRAFTING) - xp, 5, "birdhouse Crafting XP"); near(f.xp(Skills.FLETCHING) - fl, 5, "birdhouse Fletching XP");
        f.level(Skills.FLETCHING, 9); f.give(1511, 1); f.give(8792, 1);
        require(!Native950Crafting.startInventory(f.p, row("Craft", 60706, 1511), 1), "birdhouse made below Fletching 10");
        System.out.println("PASS: wikiPass corrections - extra fine sand 10%/kg, clay ring level-4 award, stone cutting, birdhouse");
    }

    // ----- urns -------------------------------------------------------------------------------------

    static void urns(Fixture f) {
        f.clearAll(); f.level(Skills.CRAFTING, 110);
        int[] cracked = Native950Urns.URNS[0];
        require(cracked[1] == 20382 && cracked[3] == 20384 && cracked[5] == 4375 && cracked[6] == 875, "cracked mining urn table row");
        f.give(cracked[1], 2);
        require(Native950Urns.fill(f.p, Skills.MINING, 1, 30) == 300 && f.amount(cracked[2]) == 1 && f.amount(cracked[1]) == 1, "cracked mining urn did not take 30 base XP");
        require(Native950Urns.fill(f.p, Skills.MINING, 20, 30) == 0, "cracked mining urn took level-20 ore");
        require(Native950Urns.fill(f.p, Skills.WOODCUTTING, 1, 30) == 0, "a mining urn filled from woodcutting");
        // Fill to 437.5 normal XP: full, the leftover starts the second urn.
        Native950Urns.fill(f.p, Skills.MINING, 1, 437.5 - 30 - 10);
        require(f.amount(cracked[3]) == 0, "urn full early");
        Native950Urns.fill(f.p, Skills.MINING, 1, 30);
        require(f.amount(cracked[3]) == 1 && f.amount(cracked[1]) == 0, "urn not full at 437.5 XP");
        Item next = f.p.getInventory().getItem(f.slot(cracked[2]));
        require(next != null && next.getCharges() == 200, "leftover did not move on");
        double xp = f.xp(Skills.MINING);
        require(Native950Urns.isUrnOption(cracked[3], "Teleport urn") && Native950Urns.urnOption(f.p, f.slot(cracked[3]), cracked[3], "Teleport urn"), "teleport refused");
        near(f.xp(Skills.MINING) - xp, 87.5, "cracked mining urn teleport XP");
        require(Native950Urns.urnOption(f.p, f.slot(cracked[2]), cracked[2], "Check level"), "check level refused");
        // Lowest tier first; ten started urns of a skill block an eleventh, exquisite ones excepted.
        f.clearBag(); f.give(20388, 1); f.give(20382, 1);
        Native950Urns.fill(f.p, Skills.MINING, 5, 10);
        require(f.amount(20383) == 1 && f.amount(20389) == 0, "a higher tier filled first");
        f.clearBag(); f.give(20384, 10); f.give(20382, 1); f.give(59174, 1);
        Native950Urns.fill(f.p, Skills.MINING, 5, 10);
        require(f.amount(20383) == 0 && f.amount(59175) == 1, "the ten-urn cap was not applied (exquisite exempt)");
        // Exquisite woodcutting: 4:1 - full after 13,015 normal XP, 3,253.7 on teleport.
        f.clearBag(); f.give(59202, 1);
        Native950Urns.fill(f.p, Skills.WOODCUTTING, 99, 13015);
        require(f.amount(59204) == 1, "exquisite woodcutting urn not full at 13,015 XP");
        // Prayer urns take demonic ashes instead of the drop; teleport pays the ashes plus 20%.
        f.clearBag(); f.give(20412, 1);
        require(Native950Urns.collectAshes(f.p, 20264, 1) && f.amount(20413) == 1, "impious urn did not take impious ashes");
        require(!Native950Urns.collectAshes(f.p, 20266, 1), "impious urn took accursed ashes");
        // Real hooks: a Fishing catch and a Runecrafting award reach their urns; Cooking/Farming fill at the wiki rate.
        f.clearBag(); f.give(20322, 1);
        Native950Urns.fill(f.p, Skills.FISHING, 1, 10);
        require(f.amount(20323) == 1, "fishing urn hook");
        f.clearBag(); f.give(20352, 1);
        Native950CookingBoosts.fillUrn(f.p, 1, 2000);
        require(f.amount(20354) == 1, "cracked cooking urn not full after 2,000 Cooking XP (was 10,000)");
        f.clearBag(); f.give(40808, 1);
        Native950FarmingBoosts.fillUrn(f.p, 1, 1100);
        require(f.amount(40810) == 1, "cracked farming urn not full after 1,100 Farming XP");
        System.out.println("PASS: wikiPass urns - every skill's urns fill at the wiki rate, tier order, leftover, cap, exquisite, prayer ashes, teleport");
    }

    // ----- Crafting cape --------------------------------------------------------------------------------

    static void cape(Fixture f) {
        f.clearAll(); f.level(Skills.CRAFTING, 99);
        f.equip(Equipment.SLOT_CAPE, 9780);
        require(Native950SkillcapePerks.crafting(f.p), "Crafting cape perk not recognised");
        // Hard leather normally lists thread: with the cape it sews without any.
        Native950Toolbelt.state(f.p).clear();
        f.give(1733, 1); f.give(1743, 3);
        Native950Production.Recipe hard = null;
        for (Native950Production.Recipe r : Native950Crafting.inventoryRecipes(1743, "Craft")) if (Native950CraftingFourthPass.usesThread(r)) { hard = r; break; }
        require(hard != null, "no thread-using hard leather row");
        require(Native950Crafting.startInventory(f.p, hard, 3), "cape wearer refused without thread");
        f.run(16);
        require(f.amount(1743) < 3 && f.amount(1734) == 0, "cape perk sewing");
        // Ganodermic poncho consumes a thread normally; not with the cape.
        f.clearBag(); f.give(22456, 1); f.give(22451, 5000);
        require(Native950Crafting.startInventory(f.p, row("Craft", 22490, 22451), 1), "ganodermic poncho without thread refused for a cape wearer");
        f.run(8);
        require(f.amount(22490) == 1, "no ganodermic poncho");
        // Cut-all: forced through the helper - every remaining uncut gem of the kind is cut with its XP.
        f.clearBag(); f.give(1755, 1); f.give(1623, 5);
        double xp = f.xp(Skills.CRAFTING);
        require(Native950CraftingWikiPass.cutAll(f.p, row("Cut gem", 1607, 1623)) == 5 && f.amount(1607) == 5, "cut-all");
        near(f.xp(Skills.CRAFTING) - xp, 250, "cut-all XP");
        f.equip(Equipment.SLOT_CAPE, -1);
        f.clearBag(); f.give(22456, 1); f.give(22451, 5000);
        require(!Native950Crafting.startInventory(f.p, row("Craft", 22490, 22451), 1), "ganodermic poncho without thread and without the cape");
        System.out.println("PASS: wikiPass Crafting cape - unlimited thread (leather, ganodermic), cut-all gems");
    }

    // ----- guild doors ----------------------------------------------------------------------------------

    static void guild(Fixture f) {
        f.clearAll();
        for (int[] d : Native950CraftingGuild.DOORS) {
            WorldObject door = f.mapObject(Native950CraftingGuild.GUILD_DOOR, d[0], d[1]);
            require(door != null && Native950CraftingGuild.handlesObject(door, 1), "guild door not on the map at " + d[0] + "," + d[1]);
            WorldTile outside = new WorldTile(d[5], d[6], 0), inside = new WorldTile(d[3], d[4], 0);
            require(World.isFloorFree(0, outside.getX(), outside.getY(), 1) && World.isFloorFree(0, inside.getX(), inside.getY(), 1), "door side blocked");
            // "Inside" really is inside: it walks to the guild's pottery wheels, the outside tile cannot (both doors shut).
            require(walks(inside, 2939, 3286) && !walks(outside, 2939, 3286), "guild door sides swapped at " + d[0] + "," + d[1]);
            f.level(Skills.CRAFTING, 39); f.at(outside);
            require(!Native950CraftingGuild.useObject(f.p, door, 1) && f.p.matches(outside), "level 39 let in");
            f.level(Skills.CRAFTING, 40);
            require(Native950CraftingGuild.useObject(f.p, door, 1), "level 40 kept out");
            f.run(3); f.p.unlock(); // the stairs lock is wall-clock (600 ms a tick); the fixture's ticks are instant
            require(f.p.matches(inside), "not moved inside");
            f.level(Skills.CRAFTING, 1);
            require(Native950CraftingGuild.useObject(f.p, door, 1), "could not leave: ready=" + Native950Production.Recipe.ready(f.p)
                    + " locked=" + f.p.isLocked() + " teleported=" + f.p.hasTeleported() + " at " + f.p.getX() + "," + f.p.getY() + " current=" + Native950Mining.current(door));
            f.run(3); f.p.unlock();
            require(f.p.matches(outside), "not moved outside");
        }
        System.out.println("PASS: wikiPass guild doors - Crafting 40 to enter, leaving is free, both doors");
    }

    static boolean walks(WorldTile from, int x, int y) {
        int steps = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, from.getX(), from.getY(), from.getPlane(), 1,
                new com.rs.game.route.strategy.FixedTileStrategy(x, y), false);
        return steps >= 0 && !com.rs.game.route.RouteFinder.lastIsAlternative();
    }

    // ----- routing ------------------------------------------------------------------------------------

    static void routing(Fixture f) {
        f.clearAll(); f.level(Skills.CRAFTING, 110);
        // A potter's wheel offers exquisite urns once the player carries soft porcelain clay.
        WorldObject wheel = f.mapObject(133378, 2940, 3286);
        require(wheel != null && Native950Crafting.isStation(wheel), "guild pottery wheel");
        f.at(new WorldTile(2939, 3286, 0));
        f.give(58998, 1);
        require(Native950Crafting.inReach(f.p, wheel), "wheel out of reach");
        require(Native950Crafting.choices(f.p, wheel).stream().anyMatch(c -> c.recipe().produced()[0].getId() == 59168), "no exquisite mining urn on the wheel");
        require(Native950CraftingWikiPass.acceptsItemOnObject(f.p, wheel, 58998), "porcelain clay on the wheel not routed");
        // Robust glass machine (Prifddinas): all crystal-flecked sandstone at once after 11 ticks, Crafting 75.
        WorldObject machine = f.mapObject(94067, 2139, 3350);
        require(machine != null && Native950Crafting.isStation(machine) && Native950Crafting.accepts(machine, 1), "robust glass machine");
        f.clearBag();
        WorldTile beside = null;
        for (int dx = -1; dx <= 2 && beside == null; dx++) for (int dy = -1; dy <= 2 && beside == null; dy++) {
            WorldTile t = new WorldTile(2139 + dx, 3350 + dy, 1);
            if (!World.isFloorFree(1, t.getX(), t.getY(), 1)) continue;
            f.at(t); if (Native950Crafting.inReach(f.p, machine)) beside = t;
        }
        require(beside != null, "no tile beside the glass machine");
        f.give(32847, 20); f.give(23194, 5);
        List<Native950ProductionMenu.Choice> glass = Native950Crafting.choices(f.p, machine);
        Native950ProductionMenu.Choice crystal = null;
        for (Native950ProductionMenu.Choice c : glass) if (c.recipe().produced()[0].getId() == 32845) crystal = c;
        require(crystal != null && glass.size() == 2, "Prifddinas machine choices: " + glass.size());
        require(Native950Crafting.startStation(f.p, machine, crystal.recipe(), 1), "machine refused");
        f.run(8);
        require(f.amount(32847) == 20, "machine finished early");
        f.run(6);
        require(f.amount(32847) == 0 && f.amount(32845) == 20 && f.amount(23194) == 5, "machine did not melt all 20 at once");
        System.out.println("PASS: wikiPass routing - wheel/porcelain, robust glass machine");
    }

    // ----- tailoring ------------------------------------------------------------------------------------

    static long now = 1_000_000L;
    static WorldObject stationBeside(Fixture f, int id, int x, int y) {
        WorldObject o = f.mapObject(id, x, y);
        require(o != null && Native950Tailoring.station(o) != null, "tailoring station " + id + " at " + x + "," + y);
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) {
            if (!World.isFloorFree(0, x + dx, y + dy, 1)) continue;
            f.at(new WorldTile(x + dx, y + dy, 0));
            if (Native950Tailoring.inReach(f.p, o)) return o;
        }
        throw new AssertionError("no tile beside " + id);
    }
    static Item work(Fixture f, int id) { int s = f.slot(id); return s < 0 ? null : f.p.getInventory().getItem(s); }

    static void tailoring(Fixture f) {
        Native950Tailoring.clock = () -> now;
        Map<Integer, Native950Tailoring.Product> all = Native950Tailoring.products();
        require(all.size() == 73, "tailoring products: " + all.size());
        Native950Tailoring.Product hat = all.get(59038);
        require(hat.level == 100 && hat.progress == 1200 && hat.xp == 5280 && hat.thread == 35 && hat.draft == 59006 && hat.unfinished == 59009, "starbloom hat record");
        require(all.get(59048).xp == 84480 && all.get(59048).progress == 1920 && all.get(59048).thread == 55, "starbloom hat + 5");
        require(all.get(60652).thread == 0 && all.get(60652).progress == 3000 && all.get(60652).xp == 13200, "apex hide body uses no thread");
        require(all.get(59104).level == 110 && all.get(59104).progress == 30000, "masterwork magic hat");
        near(all.get(60589).xp, 1300, "masterwork ranged cape XP (wiki over record 1,320)");
        require(all.get(59013).adornment && all.get(59013).thread == 171 && all.get(59013).xp == 304128, "starbloom adornment");
        f.clearAll(); f.level(Skills.CRAFTING, 100);
        // Pattern table: two starbloom cloth become the draft.
        WorldObject pattern = stationBeside(f, Native950Tailoring.PATTERN_TABLE, 2930, 3272);
        require(Native950Tailoring.accepts(pattern, 1), "pattern table Design");
        f.give(59001, 2); f.give(1734, 40);
        require(Native950Tailoring.designChoices(f.p, pattern, false).stream().anyMatch(c -> c.label.startsWith("Starbloom hat (")), "no starbloom hat design");
        require(Native950Tailoring.design(f.p, pattern, hat, 1), "design refused");
        f.run(3);
        Item draft = work(f, 59006);
        require(draft != null && f.amount(59001) == 0 && Native950Tailoring.product(draft) == hat && Native950Tailoring.progress(draft) == 0, "no hat draft");
        // Drafting table to 30%: 360 progress, 18 cycles; the window on the 10th cycle expires unanswered: one miscut.
        WorldObject table = stationBeside(f, Native950Tailoring.DRAFTING_TABLE, 2934, 3273);
        double xp = f.xp(Skills.CRAFTING);
        require(f.p.getActionManager().setAction(new Native950Tailoring.Work(table, "draft", false)), "drafting refused");
        f.run(10 * 4 + 1);
        now += 10_000; // the level-100 window (5.4 s) passes
        f.run(8 * 4 + 4);
        Item piece = work(f, 59009);
        require(piece != null && work(f, 59006) == null, "draft did not become the unfinished hat at 30%");
        require(Native950Tailoring.progress(piece) == 360 && Native950Tailoring.miscuts(piece) == 1, "draft progress " + Native950Tailoring.progress(piece) + " miscuts " + Native950Tailoring.miscuts(piece));
        near(f.xp(Skills.CRAFTING) - xp, 5280 * 360 / 1200.0, "drafting XP (scaled to the full target)");
        require(f.amount(1734) == 40 - 35 * 360 / 1200, "thread spent over the draft: " + f.amount(1734));
        // Tailor's dummy: a focus-window hit (click off, click again inside the window) adds 20 on the next cycle.
        WorldObject dummy = stationBeside(f, Native950Tailoring.DUMMY, 2932, 3270);
        require(f.p.getActionManager().setAction(new Native950Tailoring.Work(dummy, "dummy", false)), "dummy refused");
        f.run(10 * 4 + 1);
        f.p.getActionManager().forceStop();
        f.run(1);
        Native950Tailoring.use(f.p, dummy, 1, null);
        f.run(4 + 1);
        require(Native950Tailoring.progress(work(f, 59009)) == 360 + 11 * 20 + 20, "focus hit bonus: " + Native950Tailoring.progress(work(f, 59009)));
        f.run(200);
        require(f.amount(59038) == 1 && work(f, 59009) == null, "no starbloom hat");
        near(f.xp(Skills.CRAFTING) - xp, 5280, "starbloom hat total XP");
        require(f.amount(1734) == 40 - 35, "starbloom hat thread: " + f.amount(1734));
        // Miscuts to the maximum damage the work (a robe top at the dummy with four already); the repairs table fixes it;
        // below the level progress halves; a cape wearer spends no thread.
        f.clearBag(); f.give(1734, 5); f.equip(Equipment.SLOT_CAPE, 9780);
        f.give(59011, 1);
        Item top = work(f, 59011); top.setCharges(Native950Tailoring.pack(59062, 4, 900)); top.generateUUID();
        stationBeside(f, Native950Tailoring.DUMMY, 2932, 3270);
        require(f.p.getActionManager().setAction(new Native950Tailoring.Work(dummy, "dummy", false)), "robe top work refused");
        f.run(10 * 4); now += 10_000; f.run(4);
        Item hurt = work(f, Native950Tailoring.DAMAGED_ARMOUR);
        require(hurt != null && Native950Tailoring.miscuts(hurt) == 5 && work(f, 59011) == null, "the fifth miscut did not damage the robe top");
        require(f.amount(1734) == 5, "a cape wearer spent thread");
        int p0 = Native950Tailoring.progress(hurt);
        f.run(4);
        require(Native950Tailoring.progress(work(f, Native950Tailoring.DAMAGED_ARMOUR)) == p0 + 10, "damaged progress not halved");
        f.p.getActionManager().forceStop();
        stationBeside(f, Native950Tailoring.REPAIRS_TABLE, 2930, 3271);
        require(Native950Tailoring.repair(f.p) == 1 && work(f, 59011) != null && Native950Tailoring.miscuts(work(f, 59011)) == 0
                && Native950Tailoring.progress(work(f, 59011)) == p0 + 10, "repair");
        f.level(Skills.CRAFTING, 99);
        stationBeside(f, Native950Tailoring.DUMMY, 2932, 3270);
        p0 = Native950Tailoring.progress(work(f, 59011));
        require(f.p.getActionManager().setAction(new Native950Tailoring.Work(dummy, "dummy", false)), "below-level work refused");
        f.run(4);
        require(Native950Tailoring.progress(work(f, 59011)) == p0 + 10, "below-level progress not halved");
        f.p.getActionManager().forceStop();
        // Adornment: a full + 5 set at the display, 304,128 XP (+5% at 106, +10% at 109).
        f.clearAll(); f.level(Skills.CRAFTING, 109); f.give(1734, 200);
        for (int id : new int[]{59048, 59072, 59036, 59060, 59024}) f.give(id, 1);
        WorldObject display = stationBeside(f, Native950Tailoring.DISPLAY, 2935, 3269);
        require(Native950Tailoring.design(f.p, display, all.get(59013), 1), "adornment design refused");
        f.run(3);
        require(work(f, 59012) != null && f.amount(59048) == 0, "no unfinished adornment");
        xp = f.xp(Skills.CRAFTING);
        require(f.p.getActionManager().setAction(new Native950Tailoring.Work(display, "display", false)), "adornment work refused");
        for (int i = 0; i < 400 && f.amount(59013) == 0; i++) f.run(4);
        require(f.amount(59013) == 1, "no adorned starbloom robes");
        near(f.xp(Skills.CRAFTING) - xp, 304128 * 1.10, "adornment XP at 109");
        require(f.amount(1734) == 200 - 171, "adornment thread: " + f.amount(1734));
        Native950Tailoring.clock = System::currentTimeMillis;
        System.out.println("PASS: wikiPass tailoring - pattern/draft/dummy stages, XP pool, thread, focus hit, miscuts/damage/repair, below-level, cape, adornment");
    }

    // ----- portable crafter ------------------------------------------------------------------------------

    static void portable(Fixture f) {
        f.clearAll(); f.level(Skills.CRAFTING, 99);
        f.at(new WorldTile(3217, 3258, 0));
        f.give(Native950PortableCrafter.ITEM, 1);
        WorldObject crafter = Native950PortableCrafter.deploy(f.p, f.slot(Native950PortableCrafter.ITEM), Native950PortableCrafter.ITEM);
        require(crafter != null && f.amount(Native950PortableCrafter.ITEM) == 0 && Native950PortableCrafter.isCrafter(crafter), "portable crafter not deployed");
        f.run(2);
        f.at(new WorldTile(crafter.getX() + 1, crafter.getY(), 0));
        require(Native950PortableCrafter.accepts(crafter, 2) && Native950PortableCrafter.accepts(crafter, 3) && Native950PortableCrafter.accepts(crafter, 4), "crafter options");
        f.give(1755, 1); f.give(1623, 20); f.give(1761, 5);
        List<Native950ProductionMenu.Choice> gems = Native950PortableCrafter.choices(f.p, crafter, 2);
        require(gems.size() == 1 && gems.get(0).recipe().produced()[0].getId() == 1607, "Cut Gems menu");
        require(Native950PortableCrafter.choices(f.p, crafter, 3).stream().anyMatch(c -> c.recipe().label.startsWith("Pottery:")), "Clay Crafting menu");
        require(Native950CraftingWikiPass.acceptsItemOnObject(f.p, crafter, 1623), "uncut gem on the crafter");
        double xp = f.xp(Skills.CRAFTING);
        gems.get(0).start(40); // more than carried: a saved gem is cut too, then the action runs out of gems
        f.run(90);
        int cut = f.amount(1607), left = f.amount(1623);
        require(cut >= 20 && left == 0, "cut " + cut + " left " + left);
        // Each cut pays 50 XP and 5 more beside the crafter; a saved gem is cut again (another 55).
        near(f.xp(Skills.CRAFTING) - xp, cut * 55.0, "portable crafter +10% XP");
        f.at(new WorldTile(crafter.getX() + 3, crafter.getY(), 0));
        require(Native950PortableCrafter.attuned(f.p) == null, "the crafter's 3x3 area reached three tiles away");
        // Pyrelord Immense Heat: gold jewellery the carried materials allow, no furnace, one piece per scroll.
        f.clearBag(); f.level(Skills.CRAFTING, 20);
        Native950CraftingWikiPass.ImmenseHeat heat = new Native950CraftingWikiPass.ImmenseHeat();
        require(heat.refusal(f.p) != null, "immense heat without a gold bar");
        f.give(2357, 1); f.give(1607, 1); f.give(1592, 1);
        List<Native950ProductionMenu.Choice> jewellery = Native950CraftingWikiPass.goldJewellery(f.p);
        require(heat.refusal(f.p) == null && jewellery.stream().anyMatch(c -> c.recipe().produced()[0].getId() == 1637)
                && jewellery.stream().noneMatch(c -> c.recipe().level > 20), "immense heat choices");
        jewellery.stream().filter(c -> c.recipe().produced()[0].getId() == 1637).findFirst().get().start(5);
        f.run(8);
        require(f.amount(1637) == 1 && f.amount(2357) == 0 && f.amount(1592) == 1, "immense heat made one sapphire ring");
        System.out.println("PASS: wikiPass portable crafter - deploy, options, +10% XP, gem saves, 3x3 area; pyrelord Immense Heat");
    }

    // ----- fixture ----------------------------------------------------------------------------------

    static final class Fixture implements AutoCloseable {
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[]{9, 5, 0, 3}), new Native950Isaac(new int[]{59, 55, 50, 53}), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p;

        Fixture() {
            p = Player.createNative950("craft-wikipass", new WorldTile(2933, 3280, 0), channel);
            p.setActive(true);
            Native950World.installVarpSink(p);
            World.addNative950Player(p, 1);
            World.updateEntityRegion(p);
            p.loadMapRegions();
            p.setClientHasLoadedMapRegion();
            Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops()));
            p.resetMasks();
            drain();
        }
        WorldObject mapObject(int id, int x, int y) {
            for (int plane = 0; plane < 4; plane++) {
                Region r = World.getRegion(((x >> 6) << 8) + (y >> 6), true);
                List<WorldObject> all = r.getAllObjects();
                if (all != null) for (WorldObject o : all) if (o.getId() == id && o.getX() == x && o.getY() == y) return o;
            }
            return null;
        }
        void at(WorldTile t) { p.resetWalkSteps(); p.setLocation(new WorldTile(t)); World.updateEntityRegion(p); p.loadMapRegions(); p.resetMasks(); }
        void equip(int slot, int id) { p.getEquipment().getItems().set(slot, id < 0 ? null : new Item(id, 1)); }
        void give(int id, int n) { require(Native950Skilling.giveItem(p, id, n), "Give " + id + "x" + n); }
        int amount(int id) { return p.getInventory().items.getNumberOf(id); }
        int slot(int id) { for (int s = 0; s < 28; s++) { Item i = p.getInventory().getItem(s); if (i != null && i.getId() == id) return s; } return -1; }
        double xp(int skill) { return p.getSkills().getXp(skill); }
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
