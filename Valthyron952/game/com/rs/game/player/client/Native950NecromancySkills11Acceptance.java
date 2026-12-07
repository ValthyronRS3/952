package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 necromancy acceptance: ritual disturbances (all six types, pinned RNG, wiki lamp-fraction
 * experience), the three Miscellaneous rituals, the ritual chest and focus storage with a feature-state
 * round trip, the crafted-once wield rule, the per-talent gates, the troll cave openings and the
 * deathshead moth - on the read-only 950 cache, with game ticks driven through the action manager and
 * the Necromancy per-player tick, exactly as the world loop drives them.
 */
public final class Native950NecromancySkills11Acceptance {
    static int checks;
    static void check(boolean result, String message) { checks++; if (!result) throw new AssertionError(message); }

    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS necromancy skills11: " + checks + " actual-cache checks.");
        System.out.println("LIMIT: rituals, the chest and the focus storage run on chat menus (no retail interface bound);"
                + " disturbance spot tiles, base soul attraction, disturbance chance below 301%, defile pacing and"
                + " moth spawn chance are documented approximations (status/necromancy-report.md).");
    }

    static Player player;
    static EmbeddedChannel channel;
    static Native950Containers containers;

    static void run() throws IOException {
        Native950Necromancy.verifyCacheBindings();
        channel = new EmbeddedChannel();
        player = Player.createNative950("necro-s11", new WorldTile(1038, 1771, 1), channel);
        player.setActive(true);
        World.addNative950Player(player, 1);
        World.updateEntityRegion(player);
        player.loadMapRegions();
        player.resetMasks();
        Native950World.installVarpSink(player);
        containers = new Native950Containers(player,
                new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
        Native950Skilling.attach(player, containers);
        Native950NecromancyDisturbances.seed(950L);
        try {
            tables();
            formulas();
            disturbanceRitual();
            eachDisturbance();
            miscRituals();
            gear();
            storage();
            crafted();
            talents();
            cave();
            moth();
            check(World.getNPCs().isEmpty() && Native950World.getInstance().nativeNpcs().isEmpty(),
                    "Probe leaked an NPC registry entry");
        } finally {
            Native950Necromancy.onLogout(player);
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
    static void clearInventory() { for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null); }
    static void give(int id, int amount) { check(Native950Skilling.giveItem(player, id, amount), "Could not supply " + id); }
    static int held(int id) { return player.getInventory().items.getNumberOf(id); }
    static double xp() { return player.getSkills().getXp(Skills.NECROMANCY); }
    static void tick() { player.getActionManager().process(); Native950Necromancy.tick(player); }
    static void ticks(int n) { for (int i = 0; i < n; i++) tick(); }
    static Native950Rituals.Ritual row(String name, int focus) {
        for (Native950Rituals.Ritual r : Native950Rituals.rituals()) if (r.name.equals(name) && r.focusItem == focus) return r;
        throw new AssertionError("No ritual row " + name + " / " + focus);
    }
    static int component(String name) {
        Native950NecromancyAssets.Component c = Native950NecromancyAssets.component(name);
        check(c != null, "No component " + name);
        return Native950NecromancyAssets.components().indexOf(c);
    }
    /** Lays out a full-durability site: the listed glyphs and {@code lights} greater ritual candles. */
    static void site(int lights, String... glyphs) {
        int[] s = Native950Rituals.emptySnapshot();
        s[0] = Native950Rituals.souls(player);
        for (int i = 0; i < glyphs.length; i++) {
            int index = component(glyphs[i]);
            s[5 + i] = index;
            s[5 + 11 + i] = Native950NecromancyAssets.components().get(index).durability;
        }
        int candle = component("Greater ritual candle");
        for (int i = 0; i < lights; i++) { s[27 + i] = candle; s[37 + i] = 18; }
        Native950Rituals.restore(player, s);
    }
    static WorldObject platform() { return new WorldObject(Native950Necromancy.PLATFORM_START, 10, 0, 1038, 1770, 1); }
    static WorldObject platformActive() { return new WorldObject(Native950Necromancy.PLATFORM_ACTIVE, 10, 0, 1038, 1770, 1); }
    static void home() {
        player.setLocation(new WorldTile(1038, 1771, 1));
        World.updateEntityRegion(player);
        player.resetMasks();
    }
    static void resetChest() { Native950FeatureState.put(player, Native950NecromancyStorage.TAG_CONTAINERS, null); }

    // ------------------------------------------------------------------ tables

    static void tables() {
        check(Native950Rituals.rituals().size() == 53, "Ritual table is not 53 rows");
        // Wiki Lesser lost things: level 25, 2 Elemental I + 1 Change I + 2 Commune I, 500 xp, 80 ticks,
        // 1 retrieved lost items (lesser) + 3 ectoplasm.
        Native950Rituals.Ritual lesser = row("Lesser lost things", 57068);
        check(lesser.level == 25 && lesser.tier == 1 && lesser.xp == 500.0D && lesser.gameTicks == 80 && lesser.pedestal == 52843
                && lesser.outputItem == 57069 && lesser.outputAmount == 1 && lesser.ectoplasm == 3
                && lesser.glyphs.get("Elemental I") == 2 && lesser.glyphs.get("Change I") == 1 && lesser.glyphs.get("Commune I") == 2,
                "Lesser lost things row differs from the wiki");
        // Wiki Powerful lost things: level 95, 4 Commune III + 4 Elemental III + 3 Change III, 8,500 xp, 166 ticks, 15 ecto.
        Native950Rituals.Ritual powerful = row("Powerful lost things", 57068);
        check(powerful.level == 95 && powerful.tier == 3 && powerful.xp == 8500.0D && powerful.gameTicks == 166
                && powerful.outputItem == 57070 && powerful.ectoplasm == 15 && powerful.glyphs.get("Commune III") == 4
                && powerful.glyphs.get("Elemental III") == 4 && powerful.glyphs.get("Change III") == 3,
                "Powerful lost things row differs from the wiki");
        // Wiki Ensoul spectral lens: level 80, 3 Elemental II + 2 Change II + 1 Change I, 3,600 xp, 140 ticks, 7 ecto.
        Native950Rituals.Ritual lens = row("Ensoul spectral lens", 57871);
        check(lens.level == 80 && lens.tier == 2 && lens.xp == 3600.0D && lens.gameTicks == 140 && lens.outputItem == 57873
                && lens.ectoplasm == 7 && lens.fixedOutput && lens.glyphs.get("Elemental II") == 3, "Ensoul spectral lens row differs");
        // Spot checks of the existing table against Template:Essence/Necroplasm/Ectoplasm Ritual.
        check(row("Lesser essence", 7936).xp == 310.0D && row("Powerful essence", 7936).xp == 8840.0D
                && row("Manifest ectoplasm", 4286).outputAmount == 55 && row("Greater necroplasm", 55599).xp == 1480.0D,
                "Existing ritual rows drifted from the wiki");
        check(Native950Necromancy.isPedestal(52843) && Native950Necromancy.isPedestal(52844) && Native950Necromancy.isPedestal(131617),
                "New pedestal transforms are not routed");
    }

    // ------------------------------------------------------------------ formulas

    static void formulas() {
        // Module:Lamp: floor(lamp_xps[level] x multiplier x 10) / 10.
        check(Native950NecromancyDisturbances.lampXp(1, 0.2856) == 18.9D, "Wandering soul at level 1 is not 18.9");
        check(Native950NecromancyDisturbances.lampXp(99, 0.2856) == 2533.8D, "Wandering soul at level 99 is not 2,533.8");
        check(Native950NecromancyDisturbances.lampXp(90, 1.4284) == 9769.6D, "Defile at level 90 is not 9,769.6");
        check(Native950NecromancyDisturbances.lampXp(120, 1.1428) == 14732.4D, "Soul storm at level 120 is not 14,732.4");
        // Rituals: "Ritual ticks that can have disturbances" - elapsed 13, 25 (remaining 20, 8) for 33.
        check(Native950NecromancyDisturbances.opportunities(33, 33).equals(Arrays.asList(13, 25)), "33-tick opportunities wrong");
        check(Native950NecromancyDisturbances.opportunities(83, 74).equals(Arrays.asList(13, 25, 37, 49, 61, 73)), "83-tick sped opportunities wrong");
        check(Native950NecromancyDisturbances.opportunities(39, 35).equals(Arrays.asList(13, 25)), "39-tick sped ritual kept the -2 opportunity");
        check(Native950NecromancyDisturbances.chance(301) == 1.0D, "301% soul attraction is not guaranteed");
        check(Native950NecromancyDisturbances.cap(1, 550) == 200 && Native950NecromancyDisturbances.cap(2, 550) == 500
                && Native950NecromancyDisturbances.cap(3, 550) == 550, "Disturbance caps wrong");
    }

    // ------------------------------------------------------------------ a disturbed ritual

    static void disturbanceRitual() {
        clearInventory();
        resetChest();
        level(Skills.NECROMANCY, 110);
        // Powerful necroplasm (tier 3): 2 Elemental II, 4 Elemental III, 2 Reagent III + 3 Attraction III.
        site(10, "Elemental II", "Elemental II", "Elemental III", "Elemental III", "Elemental III", "Elemental III",
                "Reagent III", "Reagent III", "Attraction III", "Attraction III", "Attraction III");
        check(Native950Rituals.soulAttraction(player) == 550.0D, "Three Attraction III glyphs are not 550% attraction");
        // Alteration necklace: all alteration effects x1.2 -> 100 + 450 x 1.2 = 640.
        player.getEquipment().getItems().set(Equipment.SLOT_AMULET, new Item(Native950Rituals.ALTERATION_NECKLACE, 1));
        check(Math.abs(Native950Rituals.soulAttraction(player) - 640.0D) < 1e-9, "Alteration necklace did not scale attraction");
        player.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
        Native950Rituals.Ritual necroplasm = row("Powerful necroplasm", 55600);
        give(55600, 200);
        check(Native950Rituals.placeFocus(player, necroplasm), "Powerful necroplasm focus refused");
        int before = Native950NecromancyDisturbances.spawned;
        check(Native950Rituals.platform(player, platform(), 1) && Native950Rituals.channelling(player), "Ritual did not start");
        // 83 progress ticks: opportunities at elapsed 13, 25, 37, 49, 61, 73; 550% attraction guarantees each.
        for (int t = 0; t < 400 && Native950Rituals.channelling(player); t++) tick();
        check(!Native950Rituals.channelling(player), "The disturbed ritual never finished");
        check(Native950NecromancyDisturbances.spawned - before == 6, "Expected six disturbances, saw "
                + (Native950NecromancyDisturbances.spawned - before));
        check(Native950NecromancyDisturbances.active(player).isEmpty(), "Disturbances outlived the ritual");
        check(Native950NecromancyStorage.chestAmount(player, 55601) == 100 && Native950NecromancyStorage.chestAmount(player, 55336) >= 15,
                "Powerful necroplasm output did not reach the ritual chest");
        Native950NecromancyMoth.onLogout(player);
    }

    /** Starts a paused-able ritual to host a hand-spawned disturbance. */
    static void host() {
        Native950Rituals.Ritual necroplasm = row("Powerful necroplasm", 55600);
        site(10, "Elemental II", "Elemental II", "Elemental III", "Elemental III", "Elemental III", "Elemental III",
                "Reagent III", "Reagent III", "Protection III");
        give(55600, 200);
        check(Native950Rituals.placeFocus(player, necroplasm), "Host focus refused");
        check(Native950Rituals.platform(player, platform(), 1), "Host ritual refused");
        tick();
    }

    static NPC npc(Native950NecromancyDisturbances.Active event, int index) {
        check(event.npcs.size() > index, event.type + " has no creature " + index);
        return event.npcs.get(index);
    }
    static void interact(NPC npc) {
        check(Native950Necromancy.handlesNpc(npc, 1), "Disturbance creature is not routed");
        check(Native950Necromancy.interactNpc(player, npc, 1, null), "Disturbance interaction refused");
    }

    static void eachDisturbance() {
        clearInventory();
        resetChest();
        level(Skills.NECROMANCY, 99);
        host();
        // Protection III: +60 % duration (Glyphs) -> a wandering soul lasts floor(25 x 1.6) = 40 ticks.
        Native950NecromancyDisturbances.Active soul = Native950NecromancyDisturbances.spawn(player,
                Native950NecromancyDisturbances.Type.WANDERING_SOUL, 3, 60.0D);
        check(soul.npcs.size() == 1 && npc(soul, 0).getId() == 30493, "Wandering soul creature wrong");
        double x0 = xp();
        interact(npc(soul, 0));
        check(Native950Rituals.paused(player) && Native950Rituals.channelling(player), "Dismissing did not pause the ritual");
        check(Math.abs(xp() - x0 - 2533.8D) < 1e-6, "Wandering soul paid " + (xp() - x0) + " not 2,533.8");
        check(Native950NecromancyStorage.chestSlotsUsed(player) >= 1, "Wandering soul reward did not reach the chest");
        // Resume from the platform ("Continue ritual").
        check(Native950Rituals.platform(player, platformActive(), 1) && !Native950Rituals.paused(player), "The platform did not resume");

        // Expiry with Protection III: still there after 39 ticks, gone at 40, no experience.
        Native950NecromancyDisturbances.Active late = Native950NecromancyDisturbances.spawn(player,
                Native950NecromancyDisturbances.Type.WANDERING_SOUL, 3, 60.0D);
        double x1 = xp();
        long born = Native950NecromancyDisturbances.clock(player);
        while (Native950NecromancyDisturbances.clock(player) < born + 39) Native950NecromancyDisturbances.tick(player);
        check(Native950NecromancyDisturbances.active(player).contains(late), "Protection III did not lengthen the soul");
        Native950NecromancyDisturbances.tick(player);
        check(!Native950NecromancyDisturbances.active(player).contains(late) && xp() == x1, "An ignored soul paid or stayed");

        // Sparkling glyph: Restore -> 0.2856 lamp; Check durability works.
        Native950NecromancyDisturbances.Active sparkle = Native950NecromancyDisturbances.spawn(player,
                Native950NecromancyDisturbances.Type.SPARKLING_GLYPH, 3, 0);
        check(sparkle.spot < 100 && npc(sparkle, 0).getId() == 30492, "Sparkling glyph not on a drawn glyph");
        check(Native950Necromancy.interactNpc(player, npc(sparkle, 0), 4, null), "Check durability not handled");
        double x2 = xp();
        interact(npc(sparkle, 0));
        check(Math.abs(xp() - x2 - 2533.8D) < 1e-6, "Sparkling glyph experience wrong");

        // Shambling horror: sever the link at the green-smoke spot; a wrong spot pays nothing.
        Native950NecromancyDisturbances.Active horror = Native950NecromancyDisturbances.spawn(player,
                Native950NecromancyDisturbances.Type.SHAMBLING_HORROR, 3, 0);
        interact(npc(horror, 0));
        double x3 = xp();
        int wrong = horror.spot == 0 ? 1 : 0;
        check(!Native950NecromancyDisturbances.severAt(player, horror, wrong) && xp() == x3, "A wrong spot severed the link");
        check(Native950NecromancyDisturbances.severAt(player, horror, horror.spot), "The right spot did not sever the link");
        check(Math.abs(xp() - x3 - Native950NecromancyDisturbances.lampXp(99, 0.5714)) < 1e-6
                && Native950NecromancyDisturbances.lampXp(99, 0.5714) == 5069.5D, "Shambling horror experience wrong");

        // Corrupt glyphs: 1, 2, 3 in order; clicking 2 first does nothing.
        Native950NecromancyDisturbances.Active corrupt = Native950NecromancyDisturbances.spawn(player,
                Native950NecromancyDisturbances.Type.CORRUPT_GLYPHS, 3, 0);
        check(corrupt.npcs.size() == 3, "Three corrupt glyphs expected");
        NPC one = npc(corrupt, 0), two = npc(corrupt, 1), three = npc(corrupt, 2);
        double x4 = xp();
        interact(two);
        check(corrupt.npcs.size() == 3 && xp() == x4, "Out-of-order corrupt glyph was accepted");
        interact(one); interact(two); interact(three);
        check(Math.abs(xp() - x4 - 7603.3D) < 1e-6, "Corrupt glyphs experience wrong: " + (xp() - x4));

        // Soul storm: three stages of 8 ticks, one third each; the item only on the last.
        Native950NecromancyDisturbances.Active storm = Native950NecromancyDisturbances.spawn(player,
                Native950NecromancyDisturbances.Type.SOUL_STORM, 3, 0);
        double third = Math.floor(Native950NecromancyDisturbances.lampXp(99, 1.1428) / 3.0D * 10.0D + 1e-9) / 10.0D;
        int chestBefore = Native950NecromancyStorage.chestSlotsUsed(player);
        double x5 = xp();
        interact(npc(storm, 0));
        interact(npc(storm, 0)); // a second click in the same stage pays nothing
        check(Math.abs(xp() - x5 - third) < 1e-6, "Soul storm stage 1 paid wrong");
        for (int i = 0; i < 8; i++) Native950NecromancyDisturbances.tick(player);
        interact(npc(storm, 0));
        for (int i = 0; i < 8; i++) Native950NecromancyDisturbances.tick(player);
        check(npc(storm, 0).getId() == 30499, "Final soul storm stage is not creature 30499");
        interact(npc(storm, 0));
        check(Math.abs(xp() - x5 - 3 * third) < 1e-6, "Soul storm total wrong");
        check(!Native950NecromancyDisturbances.active(player).contains(storm)
                && Native950NecromancyStorage.chestSlotsUsed(player) >= chestBefore, "Soul storm did not end with its reward");

        // Defile: siphon until the bar fills, re-selecting when purple smoke appears.
        Native950NecromancyDisturbances.Active defile = Native950NecromancyDisturbances.spawn(player,
                Native950NecromancyDisturbances.Type.DEFILE, 3, 0);
        check(npc(defile, 0).getId() == 30500, "Defile creature wrong");
        double x6 = xp();
        interact(npc(defile, 0));
        for (int i = 0; i < 40 && Native950NecromancyDisturbances.active(player).contains(defile); i++) {
            Native950NecromancyDisturbances.tick(player);
            if (defile.smoke && !defile.npcs.isEmpty()) interact(npc(defile, 0));
        }
        check(!Native950NecromancyDisturbances.active(player).contains(defile), "Defile never completed");
        check(Math.abs(xp() - x6 - 12672.9D) < 1e-6, "Defile experience wrong: " + (xp() - x6));

        // Quitting a paused ritual loses the focus and clears everything.
        Native950NecromancyDisturbances.spawn(player, Native950NecromancyDisturbances.Type.WANDERING_SOUL, 3, 0);
        Native950Rituals.pause(player);
        check(Native950Rituals.platform(player, platformActive(), 2) && !Native950Rituals.channelling(player)
                && Native950NecromancyDisturbances.active(player).isEmpty(), "Quitting a paused ritual left state behind");
        // Walking away from a paused ritual collapses it.
        host();
        Native950Rituals.pause(player);
        player.setLocation(new WorldTile(1090, 1770, 1));
        World.updateEntityRegion(player);
        tick();
        check(!Native950Rituals.channelling(player), "Leaving the site did not end a paused ritual");
        home();
    }

    // ------------------------------------------------------------------ misc rituals

    static void miscRituals() {
        clearInventory();
        resetChest();
        level(Skills.NECROMANCY, 80);
        site(6, "Elemental II", "Elemental II", "Elemental II", "Change II", "Change II", "Change I",
                "Multiply II", "Multiply II");
        give(57871, 1);
        Native950Rituals.Ritual lens = row("Ensoul spectral lens", 57871);
        check(Native950Rituals.placeFocus(player, lens), "Spectral lens focus refused");
        double x0 = xp();
        check(Native950Rituals.platform(player, platform(), 1), "Spectral lens ritual refused");
        for (int t = 0; t < 400 && Native950Rituals.channelling(player); t++) {
            player.getActionManager().process();
            Native950NecromancyDisturbances.clear(player); // this check is about output, not disturbances
        }
        check(Math.abs(xp() - x0 - 3600.0D) < 1e-6, "Ensoul spectral lens did not pay 3,600 experience: " + (xp() - x0));
        // Two Multiply II = +80 %: ectoplasm floor(7 x 1.8) = 12, the lens stays one.
        check(Native950NecromancyStorage.chestAmount(player, 57873) == 1 && Native950NecromancyStorage.chestAmount(player, 55336) == 12,
                "Spectral lens output wrong: " + Native950NecromancyStorage.chestAmount(player, 57873) + " lens, "
                        + Native950NecromancyStorage.chestAmount(player, 55336) + " ectoplasm");
        Native950NecromancyMoth.onLogout(player);
    }

    // ------------------------------------------------------------------ beneficial ritual items

    static void gear() {
        level(Skills.NECROMANCY, 99);
        check(Native950NecromancyRitualGear.outfitMultiplier(player) == 1.0D, "Bare player has an outfit bonus");
        int[][] outfit = {{Equipment.SLOT_HAT, 57696}, {Equipment.SLOT_CHEST, 57698}, {Equipment.SLOT_LEGS, 57699},
                {Equipment.SLOT_HANDS, 57700}, {Equipment.SLOT_FEET, 57701}};
        for (int[] piece : outfit) player.getEquipment().getItems().set(piece[0], new Item(piece[1], 1));
        check(Math.abs(Native950NecromancyRitualGear.outfitMultiplier(player) - 1.06D) < 1e-9, "Full ritualist's outfit is not +6%");
        player.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(55678, 1));
        check(Native950NecromancyRitualGear.grimoire(player) == 4 && Math.abs(Native950NecromancyRitualGear.necroplasmBonus(player) - 0.15D) < 1e-9,
                "Underworld Grimoire 4 not recognised");
        Native950NecromancyDisturbances.Active soul = Native950NecromancyDisturbances.spawn(player,
                Native950NecromancyDisturbances.Type.WANDERING_SOUL, 1, 0);
        double x0 = xp();
        interact(npc(soul, 0));
        check(Math.abs(xp() - x0 - 2837.8D) < 1e-6, "Grimoire 4 disturbance experience is not 2,533.8 x 1.12: " + (xp() - x0));
        for (int[] piece : outfit) player.getEquipment().getItems().set(piece[0], null);
        player.getEquipment().getItems().set(Equipment.SLOT_POCKET, null);
        resetChest();
    }

    // ------------------------------------------------------------------ chest + focus storage

    static void storage() throws IOException {
        clearInventory();
        resetChest();
        // 24 slots: unstackables one slot each, stackables one slot.
        Native950NecromancyStorage.deliver(player, 55336, 50);
        Native950NecromancyStorage.deliver(player, 526, 23);
        check(Native950NecromancyStorage.chestSlotsUsed(player) == 24, "Chest slot arithmetic wrong");
        Native950NecromancyStorage.deliver(player, 55336, 5); // existing stack still fits
        check(Native950NecromancyStorage.chestAmount(player, 55336) == 55, "Existing stack refused");
        Native950NecromancyStorage.deliver(player, 532, 1);   // full chest -> backpack
        check(held(532) == 1 && Native950NecromancyStorage.chestAmount(player, 532) == 0, "Full chest did not spill to the backpack");
        // Saved round trip of tag 140 through the feature-state envelope.
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Native950FeatureState.stored(player).encode(new DataOutputStream(bytes));
        Native950FeatureState decoded = Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        check(Arrays.equals(decoded.get(Native950NecromancyStorage.TAG_CONTAINERS),
                Native950FeatureState.stored(player).get(Native950NecromancyStorage.TAG_CONTAINERS)), "Chest did not survive a save round trip");
        resetChest();
        decoded.commit(player);
        check(Native950NecromancyStorage.chestAmount(player, 526) == 23, "Restored chest lost its bones");
        // Take: 23 bones come out noted (unstackable, more than one).
        clearInventory();
        check(Native950NecromancyStorage.takeFromChest(player, 526) == 23 && held(527) == 23, "Chest withdrawal was not noted");
        resetChest();

        // Focus storage: noted and unnoted bones stack as one base item; invalid items stay put.
        clearInventory();
        give(527, 5); give(526, 1); give(995, 10);
        check(Native950NecromancyStorage.depositAll(player) == 6 && Native950NecromancyStorage.storageAmount(player, 526) == 6
                && held(995) == 10, "Focus storage deposit wrong");
        // A ritual takes its focus from the storage when the backpack has none.
        level(Skills.NECROMANCY, 5);
        site(4, "Elemental I", "Commune I", "Commune I");
        check(Native950Rituals.placeFocus(player, row("Lesser communion", 526))
                && Native950NecromancyStorage.storageAmount(player, 526) == 5, "Focus was not taken from the storage");
        Native950Rituals.clearSite(player);
        check(Native950NecromancyStorage.withdraw(player, 526, 1) == 1 && held(526) == 1, "Single withdrawal not unnoted");
        check(Native950NecromancyStorage.withdraw(player, 526, 4) == 4 && held(527) == 4, "Multiple withdrawal not noted");
        check(!Native950NecromancyStorage.validFocus(56400), "A moonstone was accepted by the focus storage");
        clearInventory();
    }

    // ------------------------------------------------------------------ crafted once

    static void crafted() {
        clearInventory();
        level(Skills.NECROMANCY, 99); level(Skills.DEFENCE, 99); level(Skills.SMITHING, 99); level(Skills.CRAFTING, 99);
        check(Native950NecromancyCrafted.gated().size() == Native950NecromancyAssets.forgeUpgrades().size(),
                "Every forge upgrade output should be gated");
        check(Native950NecromancyCrafted.equipRefusal(player, 55502) == null, "The base tier 10 death guard is gated");
        check(Native950NecromancyCrafted.OTHER_MESSAGE.equals(Native950NecromancyCrafted.equipRefusal(player, 55504)),
                "An uncrafted tier 20 death guard was admitted");
        check(Native950NecromancyCrafted.WARDEN_MESSAGE.equals(Native950NecromancyCrafted.equipRefusal(player, 55346)),
                "An uncrafted Deathwarden hood was admitted");
        // Through the real equip boundary.
        give(55504, 1);
        int slot = -1;
        for (int s = 0; s < 28; s++) { Item it = player.getInventory().getItem(s); if (it != null && it.getId() == 55504) slot = s; }
        Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(55504);
        int option = -1;
        for (int o = 1; o <= 5 && type != null; o++) if (type.isWearOption(o)) { option = o; break; }
        check(option > 0, "Tier 20 death guard has no wear option");
        Native950EquipmentActions.Result refused = Native950EquipmentActions.equip(player, containers, slot, 55504, option);
        check(!refused.accepted && Native950NecromancyCrafted.OTHER_MESSAGE.equals(refused.reason), "Equip boundary admitted uncrafted gear: " + refused.reason);
        // Crafting it at the soul forge records it (the forge's completion hook).
        Native950Production.Recipe recipe = null;
        for (Native950Production.Recipe r : Native950NecromancyAssets.forgeUpgrades()) if (r.produced()[0].getId() == 55504) recipe = r;
        check(recipe != null, "No forge recipe makes the tier 20 death guard");
        Native950NecromancyCrafted.recordForge(player, recipe);
        check(Native950NecromancyStorage.crafted(player, 55504) && Native950NecromancyCrafted.equipRefusal(player, 55504) == null,
                "Crafting did not unlock the tier");
        Native950EquipmentActions.Result admitted = Native950EquipmentActions.equip(player, containers, slot, 55504, option);
        check(admitted.accepted || !Native950NecromancyCrafted.OTHER_MESSAGE.equals(admitted.reason), "Crafted gear still refused");
        player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
        clearInventory();
    }

    // ------------------------------------------------------------------ talents

    static void talents() {
        level(Skills.NECROMANCY, 43);
        check(Native950NecromancyTalents.refusal(player, "threads") != null, "Threads of Fate learned below 44");
        level(Skills.NECROMANCY, 44);
        check(Native950NecromancyTalents.refusal(player, "threads") == null, "Threads of Fate refused at 44 (Rune Mythos is not native)");
        level(Skills.NECROMANCY, 98);
        check(Native950NecromancyTalents.refusal(player, "army") != null, "Conjure Undead Army learned below 99");
        check(Native950NecromancyTalents.level("scythe") == 62 && Native950NecromancyTalents.level("split_soul") == 92
                && "Tomes of the Warlock".equals(Native950NecromancyTalents.quest("darkness")), "Talent gate table wrong");
    }

    // ------------------------------------------------------------------ troll cave

    static WorldObject mapObject(int id, int x, int y, int plane) {
        WorldTile at = new WorldTile(x, y, plane);
        for (WorldObject o : World.getRegion(at.getRegionId(), true).getObjects().values())
            if (o.getId() == id && o.getX() == x && o.getY() == y && o.getPlane() == plane) return o;
        throw new AssertionError("Object " + id + " is not in the static map at " + at);
    }
    static void cave() {
        // SKILLS11 coordinator: Enter on 126997/126998 stays with the existing Native950ObjectTransitions link (see
        // Native950UmCaveAcceptance); Necromancy only refuses the NPC-only Trollgrav opening.
        WorldObject surface = mapObject(126997, 1135, 1707, 1);
        check(!Native950Necromancy.accepts(surface, 1) && Native950ObjectTransitions.accepts(surface, 1),
                "The cave opening must stay with the paired object transition");
        WorldObject trollgrav = mapObject(126999, 1207, 2014, 0);
        boolean reach = false; // stand on the first reachable tile around the opening's footprint
        for (int dx = -1; dx <= 4 && !reach; dx++)
            for (int dy = -1; dy <= 4 && !reach; dy++) {
                player.setLocation(new WorldTile(1207 + dx, 2014 + dy, 0));
                World.updateEntityRegion(player);
                player.resetMasks();
                reach = Native950Necromancy.inReach(player, trollgrav);
            }
        check(reach, "No reachable tile beside the Trollgrav opening");
        check(Native950Necromancy.accepts(trollgrav, 1) && Native950Necromancy.object(player, trollgrav, 1, null)
                && player.getNextWorldTile() == null, "Trollgrav must refuse without moving the player");
        player.resetMasks();
        // The trolls now stand inside the cave (region 4639, plane 0).
        int inside = 0;
        for (Native950Necromancy.Spawn s : Native950Necromancy.spawns())
            if ((s.npcId == 30425 || s.npcId == 30426) && s.plane == 0 && new WorldTile(s.x, s.y, 0).getRegionId() == 4639) inside++;
        check(inside == 14, "Expected 14 trolls inside the cave, found " + inside);
        home();
    }

    // ------------------------------------------------------------------ moth

    static void moth() {
        level(Skills.NECROMANCY, 99);
        level(Skills.HUNTER, 99);
        check(Native950NecromancyMoth.experience(1) == 6 && Native950NecromancyMoth.experience(29) == 174
                && Native950NecromancyMoth.experience(30) == 480 && Native950NecromancyMoth.experience(80) == 1760
                && Native950NecromancyMoth.experience(120) == 2640, "Moth experience table wrong");
        int total = 0;
        for (int n = 1; n <= 120; n++) total += Native950NecromancyMoth.experience(n);
        check(total == 136410, "120 moths are not 136,410 experience");
        check(Native950NecromancyMoth.catchChance(99) == 1.0D, "Hunter 99 does not always catch");
        int before = Native950NecromancyStorage.mothsCaught(player);
        NPC moth = Native950NecromancyMoth.spawn(player);
        check(moth != null && moth.getId() == 30419 && Native950Necromancy.handlesNpc(moth, 1), "Moth not spawned/routed");
        double x0 = xp();
        check(Native950Necromancy.interactNpc(player, moth, 1, null), "Catch refused");
        check(Native950NecromancyStorage.mothsCaught(player) == before + 1 && xp() - x0 == Native950NecromancyMoth.experience(before + 1),
                "Moth catch did not count or pay");
        check(Native950FeatureState.stored(player).get(Native950NecromancyStorage.TAG_PROGRESS) != null, "Moth count not saved in tag 141");
    }
}
