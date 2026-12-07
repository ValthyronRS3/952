package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Necromancy fourth pass: every new production row, ritual mechanic, conjure and City of Um
 * creature, driven against the read-only 950 cache on an embedded channel. No account files,
 * no listeners, no authentication.
 */
public final class Native950NecromancyAcceptance {
    static int checks;
    static void check(boolean result, String message) { checks++; if (!result) throw new AssertionError(message); }

    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS necromancy fourth pass: " + checks + " actual-cache checks.");
        System.out.println("LIMIT: rituals run on the pedestal/platform dialogues rather than the unbound ritual"
                + " interface; conjure damage snapshots Necromancy ability damage; ritual disturbances,"
                + " the native graphical talent tree and ritual chest container remain separate work (reports/necromancy.md).");
    }

    static Player player;
    static EmbeddedChannel channel;

    static void run() {
        Native950Necromancy.verifyCacheBindings();
        Native950Conjures.verifyCacheBindings();
        check(Native950NecromancyAssets.forgeUpgrades().size() == 71, "Soul-forge upgrade count changed");
        check(Native950NecromancyAssets.unensouledBars().size() == 3, "Unensouled bar count changed");
        check(Native950NecromancyAssets.inksAndCandles().size() == 5, "Ink/candle count changed");
        check(Native950NecromancyAssets.components().size() == 29, "Ritual component count changed");
        check(Native950Rituals.rituals().size() == 53, "Ritual row count changed"); // SKILLS11 necromancy: 50 -> 53 (Rituals#Miscellaneous)
        check(Native950Necromancy.spawns().size() == 19, "City of Um spawn count changed");

        channel = new EmbeddedChannel();
        player = Player.createNative950("necro-probe", new WorldTile(1038, 1773, 1), channel);
        player.setActive(true);
        World.addNative950Player(player, 1);
        World.updateEntityRegion(player);
        player.loadMapRegions();
        player.resetMasks();
        Native950World.installVarpSink(player);
        Native950Containers containers = new Native950Containers(player,
                new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
        Native950Skilling.attach(player, containers);
        try {
            tables();
            forge();
            bars();
            inks();
            glyphsAndLights();
            ritual();
            overflow();
            shop();
            conjures();
            trolls();
            persistence();
            check(World.getNPCs().isEmpty() && Native950World.getInstance().nativeNpcs().isEmpty(),
                    "Probe leaked an NPC registry entry");
        } finally {
            Native950Conjures.onLogout(player);
            Native950Necromancy.clearPopulation();
            Native950Skilling.detach(player);
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    // ------------------------------------------------------------------ helpers

    static void level(int skill, int level) {
        player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
        player.getSkills().setLevelWithoutRefresh(skill, level);
    }
    static void clearInventory() {
        for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
    }
    static void give(int id, int amount) { check(Native950Skilling.giveItem(player, id, amount), "Could not supply " + id); }
    static int held(int id) { return player.getInventory().items.getNumberOf(id); }
    static double xp(int skill) { return player.getSkills().getXp(skill); }
    static Native950Production.Recipe recipe(List<Native950Production.Recipe> rows, int output) {
        for (Native950Production.Recipe row : rows) if (row.produced()[0].getId() == output) return row;
        throw new AssertionError("No recipe produces " + output);
    }

    // ------------------------------------------------------------------ tables

    static void tables() {
        // Wiki: Death guard (tier 20) - Smithing 15, 40 experience, one lesser ensouled bar.
        Native950Production.Recipe guard = recipe(Native950NecromancyAssets.forgeUpgrades(), 55504);
        check(guard.skill == Skills.SMITHING && guard.level == 15 && guard.xp == 40.0D, "Tier 20 death guard row wrong");
        check(guard.consumed().length == 2, "Tier 20 death guard input count wrong");
        // Wiki: Death guard (tier 90) - Smithing 85, 350 experience, 5 greater ensouled bars and
        // 50 of each necrotic rune, upgrading the plain tier 80 guard through alternative struct 48436.
        Native950Production.Recipe top = recipe(Native950NecromancyAssets.forgeUpgrades(), 55540);
        check(top.level == 85 && top.xp == 350.0D, "Tier 90 death guard row wrong");
        check(top.usesInput(55532) && top.usesInput(55612) && top.usesInput(55337) && top.usesInput(55340),
                "Tier 90 death guard inputs wrong");
        // Wiki: Deathwarden hood (tier 20) - Crafting 15, 25 experience, one lesser ensouled cloth.
        Native950Production.Recipe hood = recipe(Native950NecromancyAssets.forgeUpgrades(), 55346);
        check(hood.skill == Skills.CRAFTING && hood.level == 15 && hood.xp == 25.0D, "Tier 20 Deathwarden hood row wrong");
        // Wiki: Deathdealer hood (tier 70) - Crafting 65, 200 experience, and a hermodic plate.
        Native950Production.Recipe dealer = recipe(Native950NecromancyAssets.forgeUpgrades(), 55438);
        check(dealer.level == 65 && dealer.xp == 200.0D && dealer.usesInput(55191), "Tier 70 Deathdealer hood row wrong");
        // Wiki: Regular ghostly ink - level 20, 20 lesser necroplasm + ashes + a vial of water, 21 xp.
        Native950Production.Recipe ink = recipe(Native950NecromancyAssets.inksAndCandles(), 55595);
        check(ink.skill == Skills.NECROMANCY && ink.level == 20 && ink.xp == 21.0D, "Regular ghostly ink row wrong");
        check(ink.usesInput(55599) && ink.usesInput(592) && ink.usesInput(227) && ink.usesInput(30363),
                "Regular ghostly ink inputs wrong (the magic vial alternative is struct 25676)");
        // Wiki: Regular ritual candle - level 20, 10.5 experience.
        check(recipe(Native950NecromancyAssets.inksAndCandles(), 55635).xp == 10.5D, "Regular ritual candle row wrong");
        // Wiki: Lesser unensouled bar - Smithing 1, 1 experience, Necromancy 20, bronze+iron+steel.
        Native950Production.Recipe bar = recipe(Native950NecromancyAssets.unensouledBars(), 55602);
        check(bar.level == 1 && bar.xp == 1.0D && Native950NecromancyAssets.necromancyLevel(bar) == 20,
                "Lesser unensouled bar row wrong");
        check(bar.usesInput(2349) && bar.usesInput(2351) && bar.usesInput(2353), "Lesser unensouled bar inputs wrong");
        check(Native950NecromancyAssets.necromancyLevel(recipe(Native950NecromancyAssets.unensouledBars(), 55604)) == 60
                && Native950NecromancyAssets.necromancyLevel(recipe(Native950NecromancyAssets.unensouledBars(), 55606)) == 80,
                "Unensouled bar Necromancy gates wrong");
        // Wiki: Elemental I - level 1, 10 experience, 3 basic ghostly ink, durability 6 at Um.
        Native950NecromancyAssets.Component elemental = Native950NecromancyAssets.component("Elemental I");
        check(elemental != null && elemental.level == 1 && elemental.xp == 10.0D && elemental.durability == 6
                && elemental.inks.length == 1 && elemental.inks[0].getId() == 55594 && elemental.inks[0].getAmount() == 3,
                "Elemental I row wrong");
        // Wiki: Lesser communion - level 5, 200 experience, 66 game ticks, one Elemental I and two Commune I.
        Native950Rituals.Ritual communion = ritualRow("Lesser communion", 526);
        check(communion.level == 5 && communion.xp == 200.0D && communion.gameTicks == 66
                && communion.progressTicks() == 33 && communion.souls == 1 && communion.ectoplasm == 3
                && communion.lights() == 4, "Lesser communion row wrong");
        check(communion.glyphs.get("Elemental I") == 1 && communion.glyphs.get("Commune I") == 2,
                "Lesser communion glyph requirement wrong");
        check(ritualRow("Lesser communion", 55625).souls == 8, "Fragile memento soul yield wrong");
        check(ritualRow("Powerful communion", 55631).souls == 75, "Powerful memento soul yield wrong");
        // Wiki: site tiers 1/2/3 hold 5+4, 7+6 and 11+10 spots.
        check(Native950Rituals.GLYPH_SPOTS[1] == 5 && Native950Rituals.LIGHT_SPOTS[1] == 4
                && Native950Rituals.GLYPH_SPOTS[2] == 7 && Native950Rituals.LIGHT_SPOTS[2] == 6
                && Native950Rituals.GLYPH_SPOTS[3] == 11 && Native950Rituals.LIGHT_SPOTS[3] == 10,
                "Ritual site capacities wrong");
    }
    static Native950Rituals.Ritual ritualRow(String name, int focus) {
        for (Native950Rituals.Ritual row : Native950Rituals.rituals())
            if (row.name.equals(name) && row.focusItem == focus) return row;
        throw new AssertionError("No ritual row " + name + " with focus " + focus);
    }

    // ------------------------------------------------------------------ soul forge

    static void forge() {
        clearInventory();
        level(Skills.SMITHING, 14);
        Native950Production.Recipe guard = recipe(Native950NecromancyAssets.forgeUpgrades(), 55504);
        give(55502, 1); give(55608, 1);
        check(guard.refusal(player) != null, "Tier 20 death guard accepted at Smithing 14");
        level(Skills.SMITHING, 15);
        check(guard.refusal(player) == null, "Tier 20 death guard refused at Smithing 15");
        double before = xp(Skills.SMITHING);
        check(guard.complete(player), "Tier 20 death guard upgrade failed");
        check(held(55504) == 1 && held(55502) == 0 && held(55608) == 0, "Upgrade was not an atomic exchange");
        check(xp(Skills.SMITHING) > before, "Upgrade paid no Smithing experience");
        // A missing bar must refuse before anything is consumed.
        clearInventory(); give(55502, 1);
        check(guard.refusal(player) != null && held(55502) == 1, "Missing ensouled bar consumed the guard");
        // Deathwarden hood tier 20 on the Crafting side.
        clearInventory();
        level(Skills.CRAFTING, 15);
        Native950Production.Recipe hood = recipe(Native950NecromancyAssets.forgeUpgrades(), 55346);
        give(55341, 1); give(55614, 1);
        before = xp(Skills.CRAFTING);
        check(hood.complete(player), "Tier 20 Deathwarden hood upgrade failed");
        check(held(55346) == 1 && held(55341) == 0 && xp(Skills.CRAFTING) > before, "Robe upgrade incorrect");
        // The forge menu only offers rows while the player stands at the soul forge.
        WorldObject forge = new WorldObject(Native950Necromancy.SOUL_FORGE, 10, 0, 1144, 1812, 1);
        check(Native950Necromancy.forgeChoices(player, forge).isEmpty(),
                "Soul-forge menu offered rows from out of reach");
    }

    // ------------------------------------------------------------------ smelting

    static void bars() {
        clearInventory();
        level(Skills.SMITHING, 99);
        level(Skills.NECROMANCY, 19);
        Native950Production.Recipe bar = recipe(Native950NecromancyAssets.unensouledBars(), 55602);
        give(2349, 1); give(2351, 1); give(2353, 1);
        check(Native950Necromancy.refuseLevel(player, Native950NecromancyAssets.necromancyLevel(bar)),
                "Lesser unensouled bar accepted at Necromancy 19");
        check(held(2349) == 1, "Refused smelt consumed a bar");
        level(Skills.NECROMANCY, 20);
        check(!Native950Necromancy.refuseLevel(player, Native950NecromancyAssets.necromancyLevel(bar)),
                "Lesser unensouled bar refused at Necromancy 20");
        double before = xp(Skills.SMITHING);
        check(bar.complete(player), "Lesser unensouled bar smelt failed");
        check(held(55602) == 1 && held(2349) == 0 && held(2351) == 0 && held(2353) == 0,
                "Unensouled bar did not consume bronze, iron and steel");
        check(xp(Skills.SMITHING) > before, "Unensouled bar paid no Smithing experience");
    }

    // ------------------------------------------------------------------ inks and candles

    static void inks() {
        clearInventory();
        level(Skills.NECROMANCY, 19);
        Native950Production.Recipe ink = recipe(Native950NecromancyAssets.inksAndCandles(), 55595);
        give(55599, 20); give(592, 1); give(227, 1);
        check(ink.refusal(player) != null, "Regular ghostly ink accepted at Necromancy 19");
        level(Skills.NECROMANCY, 20);
        double before = xp(Skills.NECROMANCY);
        check(ink.complete(player), "Regular ghostly ink failed");
        check(held(55595) == 1 && held(55599) == 0 && held(592) == 0 && held(227) == 0, "Ink exchange incorrect");
        check(xp(Skills.NECROMANCY) > before, "Ink paid no Necromancy experience");
        // The magic vial of water is the cache's alternative for the ordinary vial (struct 25676).
        clearInventory();
        give(55599, 20); give(592, 1); give(30363, 1);
        check(ink.refusal(player) == null && ink.complete(player) && held(30363) == 0,
                "Magic vial of water was not accepted as the alternative ingredient");
        // Regular ritual candle.
        clearInventory();
        Native950Production.Recipe candle = recipe(Native950NecromancyAssets.inksAndCandles(), 55635);
        give(55634, 1); give(55599, 1);
        check(candle.complete(player) && held(55635) == 1, "Regular ritual candle failed");
        check(Native950Necromancy.backpackCraft(player, 55599, "Craft")
                && !Native950Necromancy.backpackCraft(player, 55594, "Craft"),
                "Necroplasm Craft routing wrong");
        check(Native950Necromancy.craftChoices(player).size() == 5, "Craft menu row count wrong");
        // The route the router actually takes: necroplasm carries a real cache "Craft" option.
        check(Native950InventoryMenu.usesOrdinaryOperations(55599), "Lesser necroplasm has no ordinary menu");
        Native950ItemCatalog.Entry entry = Native950CacheItems.entry(55599);
        check(entry != null && "Craft".equals(entry.option(1)), "Lesser necroplasm lost its Craft option");
    }

    // ------------------------------------------------------------------ glyphs and lights

    static void glyphsAndLights() {
        clearInventory();
        level(Skills.NECROMANCY, 1);
        Native950NecromancyAssets.Component change = Native950NecromancyAssets.component("Change I");
        give(55595, 2); give(55594, 1);
        check(!Native950Rituals.place(player, change), "Change I drawn below level 20");
        check(held(55595) == 2, "Refused glyph consumed ink");
        Native950NecromancyAssets.Component elemental = Native950NecromancyAssets.component("Elemental I");
        clearInventory();
        check(!Native950Rituals.place(player, elemental), "Elemental I drawn without ink");
        give(55594, 3);
        double before = xp(Skills.NECROMANCY);
        check(Native950Rituals.place(player, elemental), "Elemental I could not be drawn");
        check(held(55594) == 0 && xp(Skills.NECROMANCY) > before, "Glyph drawing exchange or experience wrong");
        check(Native950Rituals.snapshot(player)[5] == Native950NecromancyAssets.components().indexOf(elemental)
                && Native950Rituals.snapshot(player)[5 + 11] == 6, "Glyph slot or durability wrong");
        // Two Commune I glyphs and four basic ritual candles complete a tier 1 lesser communion site.
        Native950NecromancyAssets.Component commune = Native950NecromancyAssets.component("Commune I");
        give(55594, 8);
        check(Native950Rituals.place(player, commune) && Native950Rituals.place(player, commune),
                "Commune I could not be drawn twice");
        Native950NecromancyAssets.Component light = Native950NecromancyAssets.component("Basic ritual candle");
        give(55634, 5);
        for (int at = 0; at < 4; at++) check(Native950Rituals.place(player, light), "Basic ritual candle " + at + " failed");
        // A tier 1 site has only four light spots.
        check(!Native950Rituals.place(player, light), "A fifth light source fitted a tier 1 site");
        check(held(55634) == 1, "Refused light source consumed a candle");
        // A tier 1 site has five glyph spots; three are used, so two more fit and a sixth must not.
        give(55594, 12);
        check(Native950Rituals.place(player, elemental) && Native950Rituals.place(player, elemental),
                "Glyph spots four and five were refused");
        check(!Native950Rituals.place(player, elemental), "A sixth glyph fitted a tier 1 site");
    }

    // ------------------------------------------------------------------ the ritual itself

    static void ritual() {
        clearInventory();
        level(Skills.NECROMANCY, 5);
        Native950Rituals.Ritual communion = ritualRow("Lesser communion", 526);
        check(Native950Rituals.refusal(player, communion) == null, "A complete tier 1 site refused lesser communion");
        WorldObject platform = new WorldObject(Native950Necromancy.PLATFORM_START, 10, 0, 1038, 1770, 1);
        check(!Native950Rituals.platform(player, platform, 1) || !Native950Rituals.channelling(player),
                "A ritual started with no focus on the pedestal");
        give(526, 1);
        check(Native950Rituals.placeFocus(player, communion) && held(526) == 0, "Focus was not taken");
        check(Native950Rituals.selected(player) == communion, "The pedestal selected the wrong ritual");
        // Removing the focus returns it and leaves the pedestal empty.
        check(Native950Rituals.removeFocus(player) && held(526) == 1, "Remove focus did not return the bones");
        check(Native950Rituals.placeFocus(player, communion), "Focus could not be replaced");

        int[] before = Native950Rituals.snapshot(player);
        double xpBefore = xp(Skills.NECROMANCY);
        int soulsBefore = Native950Rituals.souls(player);
        check(Native950Rituals.platform(player, platform, 1) && Native950Rituals.channelling(player),
                "The platform did not start the ritual");
        // Starting degrades exactly the components the ritual uses: one Elemental I, two Commune I
        // and four lights; the two spare Elemental I glyphs keep full durability (Rituals).
        int[] started = Native950Rituals.snapshot(player);
        int degraded = 0;
        for (int at = 5 + 11; at < 5 + 22; at++) if (started[at] > 0 && started[at] < before[at]) degraded++;
        check(degraded == 3, "Starting the ritual degraded " + degraded + " glyphs instead of three");
        int lightsDegraded = 0;
        for (int at = 5 + 22 + 10; at < started.length; at++)
            if (started[at] > 0 && started[at] < before[at]) lightsDegraded++;
        check(lightsDegraded == 4, "Starting the ritual degraded " + lightsDegraded + " lights instead of four");
        // Every progress tick pays its instalment; the remainder lands on completion.
        double paidDuringRun = 0.0D;
        for (int tick = 0; tick < 400 && Native950Rituals.channelling(player); tick++) {
            player.getActionManager().process();
            if (Native950Rituals.channelling(player)) paidDuringRun = xp(Skills.NECROMANCY) - xpBefore;
        }
        check(!Native950Rituals.channelling(player), "The ritual never finished");
        check(paidDuringRun > 0, "No experience was paid while channelling");
        check(xp(Skills.NECROMANCY) - xpBefore > paidDuringRun, "No completion experience was paid");
        check(Native950Rituals.souls(player) == soulsBefore + 1, "The ritual bound the wrong number of souls");
        // SKILLS11 necromancy: output goes to the ritual chest (wiki: Rituals, Ritual chest).
        check(Native950NecromancyStorage.chestAmount(player, 55336) == 3, "The ritual paid the wrong amount of ectoplasm");
        check(Native950Rituals.snapshot(player)[3] == 0, "The focus survived the ritual");

        // Quitting keeps the degradation and loses the focus.
        give(526, 1);
        check(Native950Rituals.placeFocus(player, communion), "Second focus refused");
        check(Native950Rituals.platform(player, platform, 1), "Second ritual refused");
        player.getActionManager().process();
        WorldObject active = new WorldObject(Native950Necromancy.PLATFORM_ACTIVE, 10, 0, 1038, 1770, 1);
        check(Native950Rituals.platform(player, active, 2), "Quit ritual refused");
        check(!Native950Rituals.channelling(player) && held(526) == 0 && Native950Rituals.snapshot(player)[3] == 0,
                "Quitting kept the focus");
        // Walking away collapses a running ritual.
        give(526, 1);
        Native950Rituals.placeFocus(player, communion);
        Native950Rituals.platform(player, platform, 1);
        WorldTile home = new WorldTile(player);
        player.setLocation(new WorldTile(1090, 1770, 1));
        World.updateEntityRegion(player);
        player.getActionManager().process();
        check(!Native950Rituals.channelling(player), "Walking away did not collapse the ritual");
        player.setLocation(home);
        World.updateEntityRegion(player);
        player.resetMasks();
        // Repair restores the used components for the same materials.
        clearInventory();
        level(Skills.NECROMANCY, 99);
        give(55594, 64); give(55634, 16);
        int repaired = Native950Rituals.repairAll(player);
        check(repaired > 0, "Repair all repaired nothing");
        for (int at = 5 + 11; at < 5 + 22; at++) {
            int index = Native950Rituals.snapshot(player)[at - 11];
            if (index < 0) continue;
            check(Native950Rituals.snapshot(player)[at] == Native950NecromancyAssets.components().get(index).durability,
                    "Repair did not restore full durability");
        }
        check(Native950Rituals.repairAll(player) == 0, "Repair all repaired an undamaged site");
        Native950NecromancyMoth.onLogout(player); // SKILLS11 necromancy: a post-ritual moth is not part of this probe
        Native950NecromancyDisturbances.clear(player);
    }

    // ------------------------------------------------------------------ output overflow

    static void overflow() {
        clearInventory();
        for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, new Item(2349, 1));
        int ground = World.getRegion(player.getRegionId(), true).getGroundItems() == null ? 0
                : World.getRegion(player.getRegionId(), true).getGroundItems().size();
        // SKILLS11 necromancy: the ritual chest takes output first (24 slots); only a full chest and a
        // full backpack overflow to the ground (wiki: Ritual chest).
        int chest = Native950NecromancyStorage.chestAmount(player, 55336);
        Native950Rituals.deliver(player, 55336, 5);
        check(Native950NecromancyStorage.chestAmount(player, 55336) == chest + 5, "Ritual output did not go to the ritual chest");
        Native950NecromancyStorage.deliver(player, 526, Native950NecromancyStorage.CHEST_SLOTS);
        check(Native950NecromancyStorage.chestSlotsUsed(player) == Native950NecromancyStorage.CHEST_SLOTS, "The chest did not fill");
        Native950Rituals.deliver(player, 55599, 5);
        int after = World.getRegion(player.getRegionId(), true).getGroundItems() == null ? 0
                : World.getRegion(player.getRegionId(), true).getGroundItems().size();
        check(after > ground, "A full chest and backpack did not overflow ritual output to the ground");
        Native950FeatureState.put(player, Native950NecromancyStorage.TAG_CONTAINERS, null);
        clearInventory();
    }

    // ------------------------------------------------------------------ Soul Supplies

    static void shop() {
        clearInventory();
        Native950Necromancy.buy(player, 55594, 3, 10);
        check(held(55594) == 0, "Soul Supplies sold ink without coins");
        give(995, 1000);
        Native950Necromancy.buy(player, 55594, 3, 10);
        check(held(55594) == 10 && held(995) == 970, "Soul Supplies charged the wrong price");
        check(Native950Necromancy.shopChoices(player).size() == 8, "Soul Supplies stock count changed");
        clearInventory();
        check(Native950Rituals.starterKit(player) && held(55502) == 1 && held(55341) == 1,
                "Sostratus did not hand over the tier 10 set");
        int before = held(55502);
        Native950Rituals.starterKit(player);
        check(held(55502) == before, "Sostratus handed over a second starter kit");
    }

    // ------------------------------------------------------------------ conjures

    static void conjures() {
        clearInventory();
        level(Skills.NECROMANCY, 1);
        Native950Conjures.Spirit warrior = Native950Conjures.SPIRITS.get(0);
        check(Native950Conjures.refusal(player, warrior) != null, "Skeleton Warrior conjured at level 1");
        level(Skills.NECROMANCY, 2);
        give(55336, 2);
        check(Native950Conjures.refusal(player, warrior) != null, "Skeleton Warrior conjured without a conduit");
        player.getEquipment().getItems().set(5, new Item(55503, 1));
        player.getEquipment().getItems().set(3, new Item(55502, 1));
        check(Native950Conjures.hasConduit(player), "The skull lantern was not recognised as a conduit");
        check(Native950Conjures.refusal(player, warrior) == null, "Skeleton Warrior refused with level, conduit and ectoplasm");
        check(Native950Conjures.conjure(player, warrior), "Skeleton Warrior could not be conjured");
        check(held(55336) == 1 && Native950Conjures.activeCount(player) == 1, "Conjure did not charge one ectoplasm");
        check(Native950Conjures.refusal(player, warrior) != null, "A second Skeleton Warrior was allowed");
        check(Native950Conjures.capacity(player) == 1, "Conjure capacity below level 52 is not one");
        level(Skills.NECROMANCY, 52);
        check(Native950Conjures.capacity(player) == 2, "Conjure capacity at level 52 is not two");
        level(Skills.NECROMANCY, 2);
        // Five spawn ticks precede the 70-tick active duration.
        for (int tick = 0; tick < Native950Conjures.DURATION_TICKS + 7
                && Native950Conjures.activeCount(player) > 0; tick++) Native950Conjures.tick(player);
        check(Native950Conjures.activeCount(player) == 0, "The conjure outlived its 42 seconds");
        // Removing the conduit dismisses every spirit at once.
        give(55336, 1);
        check(Native950Conjures.conjure(player, warrior), "Skeleton Warrior could not be reconjured");
        player.getEquipment().getItems().set(5, null);
        Native950Conjures.tick(player);
        check(Native950Conjures.activeCount(player) == 0, "Unequipping the conduit left a conjure alive");
        check(World.getNPCs().isEmpty(), "A dismissed conjure leaked into the world");
    }

    // ------------------------------------------------------------------ City of Um creatures

    static void trolls() {
        // The shared catalogue refuses these 950-only ids; Necromancy supplies their wiki profile.
        check(!Native950NpcCombatCatalog.supports(30426), "The shared catalogue now admits the troll bruiser");
        Native950NpcCombatProfile bruiser = Native950Necromancy.combatProfile(30426);
        check(bruiser != null && bruiser.hp == 180 && bruiser.maxHit == 100 && bruiser.attackSpeed == 4
                && bruiser.cacheArmour == 150 && bruiser.defenceLevel == 5 && bruiser.combatClass == 1,
                "Ghostly troll bruiser profile does not match the wiki and cache");
        Native950NpcCombatProfile thrower = Native950Necromancy.combatProfile(30425);
        check(thrower != null && thrower.combatClass == 2 && thrower.weaknessType == 5,
                "Ghostly troll thrower profile wrong");
        int placed = Native950Necromancy.spawnPopulation();
        check(placed == 19, "City of Um population placed " + placed + " creatures instead of 19");
        NPC troll = null, kili = null;
        for (NPC npc : World.getNPCs()) {
            if (npc == null) continue;
            if (npc.getId() == 30426 && troll == null) troll = npc;
            if (npc.getId() == 30308) kili = npc;
        }
        check(troll != null && kili != null, "The troll cave or Kili did not spawn");
        Native950Necromancy.registerPending();
        check(troll.getNative950CombatProfile() != null && troll.getNative950CombatProfile().hp == 180,
                "The spawned troll carries no Necromancy combat profile");
        check(Native950Necromancy.handlesNpc(kili, 1), "Kili's Talk to option is not routed");
        // 1,800 life points pay 90 Necromancy and 29.7 Constitution (Necromancy training).
        check(Native950MeleeFormulas.killExperience(180, 180) == 90.0D, "A 1,800 life point kill is not 90 experience");
        check(Native950MeleeFormulas.constitutionExperience(90.0D) == 29.7D,
                "A 90 experience kill is not 29.7 Constitution experience");
        double before = xp(Skills.NECROMANCY), life = xp(Skills.HITPOINTS), attack = xp(Skills.ATTACK);
        Native950CombatExperience.awardMelee(player, troll, 10);
        check(xp(Skills.NECROMANCY) == before, "A landed hit paid Necromancy experience before the kill");
        Native950CombatExperience.awardNecromancyKill(player, troll, 180, 180);
        check(xp(Skills.NECROMANCY) > before && xp(Skills.HITPOINTS) > life && xp(Skills.ATTACK) == attack,
                "The kill did not pay Necromancy and Constitution only");
        check(Skills.isCombatSkill(Skills.NECROMANCY), "Necromancy is still classified as a non-combat skill");
        Native950Necromancy.clearPopulation();
        check(World.getNPCs().isEmpty(), "Clearing the population leaked a creature");
    }

    // ------------------------------------------------------------------ persistence

    static void persistence() throws AssertionError {
        int[] snapshot = Native950Rituals.snapshot(player);
        Native950SkillProgress progress = Native950SkillProgress.capture(player);
        byte[] encoded = progress.encode();
        try {
            Native950SkillProgress restored = Native950SkillProgress.decode(
                    new DataInputStream(new ByteArrayInputStream(encoded)));
            check(Arrays.equals(restored.necromancy(), snapshot), "The version 5 Necromancy block did not round trip");
            check(Arrays.equals(restored.encode(), encoded), "The saved skill progress is not stable");
            Native950Rituals.restore(player, restored.necromancy());
            check(Arrays.equals(Native950Rituals.snapshot(player), snapshot), "Restore changed the ritual site");
        } catch (java.io.IOException broken) { throw new AssertionError("Saved skill progress did not decode", broken); }
        // A save written before this block exists still decodes, with an empty ritual site.
        try {
            // Find the actual serialized ritual block, not a fixed distance from a modern
            // save's end: features and later skill blocks now follow Necromancy.
            java.io.ByteArrayOutputStream ritualBytes = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream ritualOut = new java.io.DataOutputStream(ritualBytes);
            ritualOut.writeInt(snapshot[0]); ritualOut.writeInt(snapshot[1]); ritualOut.writeByte(snapshot[2]);
            ritualOut.writeInt(snapshot[3]); ritualOut.writeInt(snapshot[4]);
            for (int i = 5; i < snapshot.length; i++) ritualOut.writeByte(snapshot[i]);
            byte[] block = ritualBytes.toByteArray(); int boundary = -1;
            for (int i = 0; i <= encoded.length - block.length; i++) {
                if (!Arrays.equals(block, Arrays.copyOfRange(encoded, i, i + block.length))) continue;
                check(boundary == -1, "Historical ritual boundary must be unambiguous"); boundary = i;
            }
            check(boundary > 0, "Actual ritual block found before later optional fields");
            byte[] melee = Arrays.copyOf(encoded, boundary);
            Native950SkillProgress old = Native950SkillProgress.decode(
                    new DataInputStream(new ByteArrayInputStream(melee)));
            check(Arrays.equals(old.necromancy(), Native950Rituals.emptySnapshot()),
                    "An older version 5 save did not fall back to an empty ritual site");
        } catch (java.io.IOException broken) { throw new AssertionError("Older version 5 save did not decode", broken); }
        // Every out-of-range field must be refused.
        for (int index : new int[]{0, 1, 2, 3, 5}) {
            int[] bad = Native950Rituals.emptySnapshot();
            bad[index] = index == 5 ? 99 : Integer.MAX_VALUE;
            boolean refused = false;
            try { Native950Rituals.validateSnapshot(bad); } catch (IllegalArgumentException expected) { refused = true; }
            check(refused, "Out-of-range saved ritual field " + index + " was admitted");
        }
        boolean refused = false;
        try { Native950Rituals.validateSnapshot(new int[3]); } catch (IllegalArgumentException expected) { refused = true; }
        check(refused, "A short saved ritual snapshot was admitted");
    }
}
