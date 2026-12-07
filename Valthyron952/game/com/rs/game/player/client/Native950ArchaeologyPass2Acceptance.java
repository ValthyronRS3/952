package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BIG8 PASS 2 Archaeology acceptance: real 950 cache, encrypted client input through the production router, real
 * engine ticks, RNG pinned (Utils.RANDOM seeded). Sections: augmented mattock perks + item XP, the retail Relic Powers
 * window 691 and its vars.
 */
public final class Native950ArchaeologyPass2Acceptance {
    static int checks, inputs;

    public static void main(String[] a) throws Exception {
        require(a.length >= 1, "Usage: Native950ArchaeologyPass2Acceptance <950-cache> [sections,...]");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        com.rs.utils.Utils.RANDOM.setSeed(950_2828L);
        Native950World.getInstance().execute(() -> {
            Native950Archaeology.verifyCacheBindings();
            try (Fixture f = new Fixture()) {
                Set<String> only = new HashSet<>(Arrays.asList((a.length > 1 ? a[1] : "").split(",")));
                if (run(only, "mattock")) mattock(f);
                if (run(only, "relics")) relicsUi(f);
                if (run(only, "effects")) relicEffects(f);
                if (run(only, "collections")) collectionsUi(f);
                if (run(only, "research")) research(f);
                if (run(only, "travel")) travel(f);
                if (run(only, "devices")) devices(f);
                if (run(only, "mysteries")) mysteries(f);
                if (run(only, "researchui")) researchUi(f);
                if (run(only, "journal")) journal(f);
                if (run(only, "puzzles")) puzzles(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: Archaeology pass 2 - " + checks + " checks, " + inputs + " encrypted inputs.");
    }
    static boolean run(Set<String> only, String s) { return only.contains("") || only.contains(s); }

    // ------------------------------------------------------------------ augmented mattock
    static Item augmented(Fixture f, int id, int base, int[][] perks) {
        Item tool = new Item(id, 1);
        InventionData data = new InventionData(0); data.setOriginalItemId(base); tool.setInventionData(data); tool.generateUUID();
        gizmo(tool, perks);
        f.p.getEquipment().getItems().set(3, tool);
        return tool;
    }
    static void gizmo(Item tool, int[][] perks) {
        InventionData.Perk[] list = new InventionData.Perk[2]; // the native item state stores exactly two perk slots per gizmo
        for (int i = 0; i < perks.length; i++) list[i] = new InventionData.Perk(perks[i][0], perks[i][1]);
        tool.getInventionData().getGizmos()[0] = new InventionData.Gizmo(list, new int[0][]);
    }
    /** Runs ticks until Archaeology XP moves (one excavation swing); returns the XP gained. */
    static double swing(Fixture f) {
        double before = f.xp(Skills.ARCHAEOLOGY);
        for (int i = 0; i < 12; i++) { f.run(1); if (f.xp(Skills.ARCHAEOLOGY) != before) return f.xp(Skills.ARCHAEOLOGY) - before; }
        return 0;
    }
    static int materialsCarried(Fixture f, Native950ArchaeologyData.Hotspot h) { int n = 0; for (int id : h.materials) n += f.amount(id); return n; }
    static int stored(Fixture f, Native950ArchaeologyData.Hotspot h) { int[] s = Native950Archaeology.materials(f.p); int n = 0; for (int id : h.materials) { int slot = Native950Archaeology.materialSlot(id); if (slot >= 0) n += s[slot]; } return n; }

    static void mattock(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120); f.level(Skills.INVENTION, 99);
        Native950FeatureState.put(f.p, Native950ChargePack.TAG, new Native950ChargePack.Balance(true, Native950ChargePack.START).encode());
        f.p.getPrayer().setPrayerpoints(990);
        Native950ArchaeologyData.Hotspot h = Native950ArchaeologyData.hotspot(117101);
        check(h != null && h.hitpoints == 1235, "Venator remains row");
        WorldObject venator = f.station(117101);
        check(Native950Archaeology.usableMattock(f.p, 49569) && Native950Archaeology.precision(49569) == 50 && Native950Archaeology.focus(49569) == 4, "augmented dragon mattock usable (50/4)");
        check(Native950Archaeology.precision(49572) == 60 && Native950Archaeology.precision(49575) == 70 && Native950Archaeology.precision(49586) == 85 && Native950Archaeology.focus(49586) == 9, "augmented crystal/Imcando/Tony's stats");
        Item tool = augmented(f, 49569, 49566, new int[][]{{Native950InventionPerks.HONED, 255}, {Native950InventionPerks.HASTY, 100}});
        f.p.getInventory().items.set(0, new Item(49554, 1)); // a rune mattock in the backpack must not be chosen over the wielded one
        check(Native950Archaeology.mattock(f.p) == 49569, "wielded augmented mattock used first");
        double charges = Native950ChargePack.charges(f.p);
        f.object(venator, option(venator, "Excavate"));
        double xp = swing(f);
        check(xp > 0, "Hasty swing gave XP");
        check(Native950Archaeology.remaining(f.p, h) == h.hitpoints - 150, "Hasty: triple progress (3 x 50): " + Native950Archaeology.remaining(f.p, h));
        check(materialsCarried(f, h) == 0, "Hasty: no material");
        check(Native950ChargePack.charges(f.p) < charges, "augmented mattock spent divine charge");
        double base = h.successXp + h.uncoverXp;
        check(Math.abs(tool.getInventionData().getXp() - Native950InventionExperience.skillXp(Skills.ARCHAEOLOGY, base, 0)) < 1e-9,
                "mattock item XP = 28.8% of the swing's base XP: " + tool.getInventionData().getXp());
        // Imp Souled: the material goes to the material storage container, 30 prayer
        gizmo(tool, new int[][]{{Native950InventionPerks.HONED, 255}, {Native950InventionPerks.IMP_SOULED, 34}});
        int storedBefore = stored(f, h), prayer = f.p.getPrayer().getPrayerpoints();
        swing(f);
        check(stored(f, h) == storedBefore + 1 && materialsCarried(f, h) == 0, "Imp Souled: material to the material storage container");
        check(f.p.getPrayer().getPrayerpoints() == prayer - 30, "Imp Souled drains 30 prayer: " + f.p.getPrayer().getPrayerpoints());
        // Furnace: material consumed, double XP (item XP doubles too)
        gizmo(tool, new int[][]{{Native950InventionPerks.HONED, 255}, {Native950InventionPerks.FURNACE, 20}});
        double itemXp = tool.getInventionData().getXp();
        swing(f);
        check(materialsCarried(f, h) == 0, "Furnace consumed the material");
        check(Math.abs(tool.getInventionData().getXp() - itemXp - Native950InventionExperience.skillXp(Skills.ARCHAEOLOGY, 2 * h.successXp, 0)) < 1e-9, "Furnace: double experience");
        // Honed alone: the material arrives
        gizmo(tool, new int[][]{{Native950InventionPerks.HONED, 255}});
        swing(f);
        check(materialsCarried(f, h) == 1, "Honed (forced rank): guaranteed material");
        // Fortune: the material is doubled into the bank
        gizmo(tool, new int[][]{{Native950InventionPerks.HONED, 255}, {Native950InventionPerks.FORTUNE, 200}});
        int banked = 0; for (int id : h.materials) banked += f.p.getBank().getItem(id) == null ? 0 : f.p.getBank().getItem(id).getAmount();
        swing(f);
        int bankedAfter = 0; for (int id : h.materials) bankedAfter += f.p.getBank().getItem(id) == null ? 0 : f.p.getBank().getItem(id).getAmount();
        check(materialsCarried(f, h) == 2 && bankedAfter == banked + 1, "Fortune: material doubled into the bank");
        // Preservationist: the restored artefact instead of the damaged one
        gizmo(tool, new int[][]{{Native950InventionPerks.PRESERVATIONIST, 100}});
        Native950Archaeology.setRemaining(f.p, h, 1);
        int excavated = Native950ArchaeologyState.progress(f.p).excavated;
        swing(f);
        int restored = 0, damaged = 0;
        for (int id : h.artefacts) { damaged += f.amount(id); int r = Native950ArchaeologyInvention.restoredOf(id); if (r > 0) restored += f.amount(r); }
        check(restored == 1 && damaged == 0, "Preservationist: a perfectly preserved (restored) artefact");
        check(Native950ArchaeologyState.progress(f.p).excavated == excavated + 1 && Native950ArchaeologyState.progress(f.p).restored == 0, "counts as excavated, not restored");
        // Empty pack: the augmented mattock refuses
        Native950FeatureState.put(f.p, Native950ChargePack.TAG, new Native950ChargePack.Balance(true, 0).encode());
        double before = f.xp(Skills.ARCHAEOLOGY);
        f.run(8);
        check(f.xp(Skills.ARCHAEOLOGY) == before && f.p.getActionManager().getAction() == null, "unpowered augmented mattock stops excavating");
        f.p.getEquipment().getItems().set(3, null); f.clear();
    }

    // ------------------------------------------------------------------ relic powers window
    static void relicsUi(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 110);
        Native950ArchaeologyState.storeRelics(f.p, new Native950ArchaeologyState.Relics()); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        WorldObject monolith = f.station(Native950ArchaeologyRelics.MONOLITH);
        f.give(49588, 1); f.give(50701, 1); f.give(Native950ArchaeologyCollections.CHRONOTES, 100_000);
        f.object(monolith, option(monolith, "Offer relic")); f.run(2);
        check(f.amount(49588) == 0 && f.amount(50701) == 0, "encrypted Offer relic consumed the Mortal Cup and Soma");
        check(Integer.valueOf((1 << 1) | (1 << 28)).equals(f.clientVarp(9312)), "the client receives varp 9312 as VARP_LARGE (the 947 binding table would drop it): " + f.clientVarp(9312));
        f.captured.clear();
        f.object(monolith, option(monolith, "Manage powers")); f.run(2);
        check(f.opened(1477 << 16 | 736, 691), "Manage powers mounted retail interface 691 in 1477:736");
        check(Native950ArchaeologyUi.isOpen(f.p, 691), "server owns the open relic window");
        check(f.p.getVarsManager().getValue(9312) == ((1 << 1) | (1 << 28)), "varp 9312 = unlocked Font of Life (1) + Flow State (28): " + f.p.getVarsManager().getValue(9312));
        check(f.p.getVarsManager().getValue(11743) == 0, "varp 11743 = no relic id >= 32");
        check(f.events(691, 65, 0, 32, 2) && f.events(691, 71, -1, -1, 2) && f.events(691, 194, -1, -1, 2), "list/harness/activate events enabled");
        // Font of Life is enum key 0; harness it into the viewed (active) loadout
        f.button(691, 65, 0, -1); f.button(691, 71, -1, -1); f.run(1);
        check(f.p.getVarsManager().getBitValue(57207) == 1 && f.amount(Native950ArchaeologyCollections.CHRONOTES) == 99_000, "Harness Power: loadout 1 slot 1 = relic 1, 1,000 chronotes");
        int loadoutVarp = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(57207).baseVar;
        check(Integer.valueOf(f.p.getVarsManager().getValue(loadoutVarp)).equals(f.clientVarp(loadoutVarp)), "the client's copy of loadout varp " + loadoutVarp + " matches the server");
        check(Native950ArchaeologyRelics.active(f.p, Native950ArchaeologyRelics.FONT_OF_LIFE), "Font of Life active");
        // Flow State (key 27) into loadout 2: over the 150 limit, then allowed at 400
        f.button(691, 20, -1, -1); f.button(691, 65, 27, -1); f.button(691, 71, -1, -1); f.run(1);
        check(f.p.getVarsManager().getBitValue(57211) == 0, "Flow State (200) refused over the 150 limit");
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.researchEarly = 1 | 2; Native950ArchaeologyState.store(f.p, s);
        f.button(691, 71, -1, -1); f.run(1);
        check(f.p.getVarsManager().getBitValue(57211) == 28 && f.p.getVarsManager().getBitValue(57205) == 0, "Flow State harnessed into inactive loadout 2 (full price)");
        check(f.amount(Native950ArchaeologyCollections.CHRONOTES) == 95_000 && !Native950ArchaeologyBoosts.flowState(f.p), "inactive loadout: full 4,000 chronotes, not yet active");
        check((f.p.getVarsManager().getValue(9300) & (3 << 6)) == (3 << 6), "research bits 38/39 (varp 9300 bits 6-7) published for the energy limit");
        f.button(691, 194, -1, -1); f.run(1);
        check(f.p.getVarsManager().getBitValue(57205) == 1 && Native950ArchaeologyBoosts.flowState(f.p), "Activate Loadout: loadout 2 active");
        check(f.amount(Native950ArchaeologyCollections.CHRONOTES) == 95_000 - 3200, "activation costs 80% of 4,000");
        f.button(691, 71, -1, -1); f.run(1);
        check(f.p.getVarsManager().getBitValue(57211) == 0 && !Native950ArchaeologyBoosts.flowState(f.p), "Unharness Power");
        check(f.p.getInterfaceManager().getInterfaceParentId(691) == (1477 << 16 | 736), "window still open");
        f.button(691, 23, -1, -1); f.button(691, 65, 0, -1); f.button(691, 71, -1, -1); f.run(1);
        check(f.p.getVarsManager().getBitValue(57215) == 0, "locked third loadout tab ignored");
        f.button(691, 88, -1, -1); f.run(1);
        check(!Native950ArchaeologyUi.isOpen(f.p, 691) && f.p.getInterfaceManager().getInterfaceParentId(691) != (1477 << 16 | 736), "close button closes 691");
        f.button(691, 71, -1, -1); f.run(1);
        check(f.p.getVarsManager().getBitValue(57207) == 1, "forged click on the closed window changes nothing");
        f.clear();
    }

    // ------------------------------------------------------------------ relic power effects
    static void harnessed(Fixture f, int... powers) {
        Native950ArchaeologyState.Relics r = new Native950ArchaeologyState.Relics();
        r.unlocked = (1L << Native950ArchaeologyRelics.POWERS.size()) - 1;
        for (int i = 0; i < powers.length && i < 3; i++) r.loadouts[0][i] = powers[i];
        r.active = 0; Native950ArchaeologyState.storeRelics(f.p, r);
    }
    static void relicEffects(Fixture f) {
        f.clear(); f.level(Skills.HITPOINTS, 99); f.level(Skills.ARCHAEOLOGY, 120);
        harnessed(f);
        int max = f.p.getMaxHitpoints();
        harnessed(f, Native950ArchaeologyRelicEffects.FONT_OF_LIFE);
        check(f.p.getMaxHitpoints() == max + 50, "Font of Life: +500 life points (50 engine): " + max + " -> " + f.p.getMaxHitpoints());
        // Berserker's Fury: 0.5% per band below full life (wiki calculator bands)
        harnessed(f, Native950ArchaeologyRelicEffects.BERSERKERS_FURY);
        f.p.setHitpoints(f.p.getMaxHitpoints());
        check(Native950CombatPrayer.damageMultiplier(f.p, Native950CombatStyles.MELEE) == 1.0, "Berserker's Fury: nothing at full life");
        f.p.setHitpoints(f.p.getMaxHitpoints() / 2);
        check(Math.abs(Native950CombatPrayer.damageMultiplier(f.p, Native950CombatStyles.RANGED) - 1.03) < 1e-9, "Berserker's Fury at 50%: +3% (bands 100/91/81/71/61/51)");
        f.p.setHitpoints(1);
        check(Math.abs(Native950ArchaeologyRelicEffects.berserkersFury(f.p) - 1.055) < 1e-9, "Berserker's Fury below 1%: +5.5%");
        // Death Ward through the native damage seam
        harnessed(f, Native950ArchaeologyRelicEffects.DEATH_WARD);
        int m = f.p.getMaxHitpoints();
        f.p.setHitpoints(m);
        check(Native950ArchaeologyRelicEffects.deathWard(f.p, m / 10) == m / 10, "Death Ward: a hit that leaves you above 50% is not reduced");
        check(Native950ArchaeologyRelicEffects.deathWard(f.p, 600) == Math.round(600 * 0.95), "Death Ward: a hit taking you under 50% is 5% less");
        check(Native950ArchaeologyRelicEffects.deathWard(f.p, 800) == Math.round(800 * 0.90), "Death Ward: under 25% is 10% less");
        // Adrenaline: Fury of the Small, Heightened Senses, Persistent Rage, Conservation of Energy
        Native950Abilities.attach(f.p);
        harnessed(f, Native950ArchaeologyRelicEffects.FURY_OF_THE_SMALL, Native950ArchaeologyRelicEffects.HEIGHTENED_SENSES, Native950ArchaeologyRelicEffects.PERSISTENT_RAGE);
        Native950Abilities.setAdrenaline(f.p, 0);
        check(Native950Abilities.basicAttack(f.p) && Native950Abilities.adrenaline(f.p) == 100, "Fury of the Small: basic attack 9% + 1% = 10%: " + Native950Abilities.adrenaline(f.p));
        Native950Abilities.setAdrenaline(f.p, 1100);
        check(Native950Abilities.adrenaline(f.p) == 1100, "Heightened Senses: adrenaline to 110%");
        Native950Abilities.setAdrenaline(f.p, 0);
        for (int i = 0; i < Native950AbilityBook.STANCE_TICKS + 5; i++) Native950Abilities.tick(f.p);
        check(Native950Abilities.adrenaline(f.p) > 0, "Persistent Rage: adrenaline rises out of combat: " + Native950Abilities.adrenaline(f.p));
        int before = Native950Abilities.adrenaline(f.p); Native950Abilities.tick(f.p); Native950Abilities.tick(f.p);
        check(Native950Abilities.adrenaline(f.p) == before + 50, "Persistent Rage: +5% every 1.2 s: " + before + " -> " + Native950Abilities.adrenaline(f.p));
        harnessed(f);
        Native950Abilities.setAdrenaline(f.p, 500); for (int i = 0; i < Native950AbilityBook.STANCE_TICKS + 5; i++) Native950Abilities.tick(f.p);
        check(Native950Abilities.adrenaline(f.p) < 500, "without the relic adrenaline drains out of combat");
        harnessed(f, Native950ArchaeologyRelicEffects.CONSERVATION_OF_ENERGY);
        Native950AbilityBook.Ability ultimate = null, surge = null;
        for (Native950AbilityBook.Ability a : Native950AbilityBook.all()) { if (ultimate == null && a.kind == Native950AbilityBook.ULTIMATE) ultimate = a; if ("Surge".equals(a.name)) surge = a; }
        check(ultimate != null && surge != null, "ability rows");
        Native950Abilities.setAdrenaline(f.p, 0); Native950ArchaeologyRelicEffects.afterAbility(f.p, ultimate);
        check(Native950Abilities.adrenaline(f.p) == 100, "Conservation of Energy: 10% back after an ultimate");
        harnessed(f, Native950ArchaeologyRelicEffects.SHADOWS_GRACE);
        check(Native950Powerbursts.abilityCooldown(f.p, surge, 34) == 17, "Shadow's Grace halves Surge's cooldown");
        // Healing
        harnessed(f, Native950ArchaeologyRelicEffects.BLESSING_OF_HET, Native950ArchaeologyRelicEffects.HUNGRY_LIKE_THE_WOLF);
        check(Native950ArchaeologyRelicEffects.foodHeal(f.p, 260) == 286 + 10, "Blessing of Het x1.1 then Hungry Like the Wolf +100 LP (sailfish soup 2,600 -> 2,960 LP)");
        f.p.setHitpoints(m / 2); f.give(379, 1); // lobster
        int hp = f.p.getHitpoints();
        f.button(1473, 5, f.p.getInventory().items.lookupSlot(379), 379, 1); f.run(1);
        check(f.amount(379) == 0 && f.p.getHitpoints() - hp == Native950ArchaeologyRelicEffects.foodHeal(f.p, 120), "encrypted Eat: lobster heals 1,200 x1.1 + 100 LP: " + (f.p.getHitpoints() - hp));
        // Drops and luck
        harnessed(f, Native950ArchaeologyRelicEffects.DEATH_NOTE, Native950ArchaeologyRelicEffects.RING_OF_WEALTH);
        Item noted = Native950ArchaeologyRelicEffects.deathNote(f.p, new Item(526, 1));
        check(noted.getId() == 527, "Death Note: bones drop noted");
        check(Native950ArchaeologyRelicEffects.deathNote(f.p, new Item(592, 1)).getId() == 592, "Death Note: plain ashes stay unnoted");
        check(Native950MiningBoosts.metamorphicPercent(f.p) == 2 && Native950ArchaeologyRelicEffects.luckTier(f.p) == 2, "Ring of Wealth relic: tier 2 luck (metamorphic geode 2%)");
        // Skilling
        harnessed(f, Native950ArchaeologyRelicEffects.STICKY_FINGERS, Native950ArchaeologyRelicEffects.BAIT_AND_SWITCH, Native950ArchaeologyRelicEffects.PHARM_ECOLOGY);
        check(Math.abs(Native950ArchaeologyRelicEffects.stickyFingersXp(f.p, 30) - 20) < 1e-9 && Native950ArchaeologyRelicEffects.stickyFingersChance(f.p, 9000, 10, 1) == 9080, "Sticky Fingers: -33% XP, 0.17% decay");
        f.clear(); f.give(317, 1); double cook = f.xp(Skills.COOKING);
        Native950ArchaeologyRelicEffects.baitAndSwitch(f.p, 317);
        check(f.amount(317) == 0 && f.amount(315) == 1 && Math.abs(f.xp(Skills.COOKING) - cook - 15) < 1e-6, "Bait and Switch: shrimps cooked, 50% of 30 Cooking XP");
        Native950Farming.Crop herb = null; for (Native950Farming.Crop c : Native950Farming.crops()) if (c.type == Native950FarmingPatches.HERB) { herb = c; break; }
        check(herb != null && Native950Farming.flowered(f.p, new Native950Farming.Plot(8150, 2813, 3463, 0, herb.seed, 1, true, 0, 3)), "Pharm Ecology: herb patch protected from disease");
        harnessed(f, Native950ArchaeologyRelicEffects.ABYSSAL_LINK, Native950ArchaeologyRelicEffects.SPIRIT_WEAVER, Native950ArchaeologyRelicEffects.UNEXPECTED_DIPLOMACY);
        check(Native950ArchaeologyRelicEffects.abyssalLink(f.p) && Native950ArchaeologyRelicEffects.diplomacy(f.p, 100) == 110, "Abyssal Link active, Unexpected Diplomacy +10%");
        Native950Production.Recipe pouch = null; for (Native950Production.Recipe r : Native950Summoning.recipes()) { for (Item in : r.consumed()) if (in.getId() == 12155) pouch = r; if (pouch != null) break; }
        check(pouch != null && Native950ArchaeologyRelicEffects.spiritWeaver(f.p, pouch), "Spirit Weaver applies to pouch infusion");
        harnessed(f);
        check(!Native950ArchaeologyRelicEffects.spiritWeaver(f.p, pouch) && Native950ArchaeologyRelicEffects.foodHeal(f.p, 260) == 260 && f.p.getMaxHitpoints() == max, "nothing harnessed: every effect is off");
        f.p.setHitpoints(f.p.getMaxHitpoints()); f.clear();
    }

    // ------------------------------------------------------------------ collections window 656
    static void collectionsUi(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120);
        Native950ArchaeologyState.storeCollections(f.p, new TreeMap<>()); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        Native950ArchaeologyCollectionsUi.load();
        check(Native950ArchaeologyCollectionsUi.collectorRow("Lowse") == 2780 && Native950ArchaeologyCollectionsUi.collectorRow("Velucia") == 2786
                && Native950ArchaeologyCollectionsUi.collectorRow("Sharrigan") == 3702, "collector rows (table 83): Lowse 2780, Velucia 2786, Sharrigan 3702");
        for (Native950ArchaeologyCollections.Collection c : Native950ArchaeologyCollections.all()) {
            if (c.id == 2659) continue;
            for (int id : c.artefacts) check(Native950ArchaeologyCollectionsUi.rows.get(c.id).varbits.containsKey(id), "contribution varbit for " + c.name + " " + id);
        }
        NPC lowse = f.npc(26921);
        try {
            f.captured.clear();
            f.npcOption(lowse, 5); f.run(2);
            check(f.opened(1477 << 16 | 731, 656), "Archaeology collection opens retail interface 656 in 1477:731");
            check(f.p.getVarsManager().getValue(9212) == 2780 && f.p.getVarsManager().getValue(9213) == 0, "varp 9212 = Lowse's row, 9213 = first collection");
            Native950ArchaeologyCollections.Collection a1 = Native950ArchaeologyCollections.byName("Armadylean I");
            int slot0 = -1; for (int i = 0; i < 16; i++) if (Native950ArchaeologyCollectionsUi.item(a1.id, i) == a1.artefacts[0]) slot0 = i;
            f.give(a1.artefacts[0], 1); f.give(a1.artefacts[1], 1);
            int varbit0 = Native950ArchaeologyCollectionsUi.rows.get(a1.id).varbits.get(a1.artefacts[0]);
            f.button(656, 20, slot0, -1, 2); f.run(1);
            check(f.amount(a1.artefacts[0]) == 0 && f.amount(a1.artefacts[1]) == 1 && f.p.getVarsManager().getBitValue(varbit0) == 1, "Contribute (op 2): one artefact in, its varbit set");
            check(f.amount(Native950ArchaeologyCollections.CHRONOTES) == Native950Archaeology.chronoteValue(a1.artefacts[0]), "per-artefact chronotes paid on contribution");
            f.button(656, 22, -1, -1); f.run(1);
            check(f.amount(a1.artefacts[1]) == 0 && !Native950ArchaeologyCollections.complete(f.p, a1), "Contribute All: the carried artefact in, not complete yet");
            for (int i = 2; i < a1.artefacts.length; i++) f.give(a1.artefacts[i], 1);
            f.button(656, 22, -1, -1); f.run(1);
            check(Native950ArchaeologyCollections.complete(f.p, a1), "all contributed: the button now claims");
            int before = f.amount(Native950ArchaeologyCollections.CHRONOTES);
            f.button(656, 22, -1, -1); f.run(1);
            check(f.amount(Native950ArchaeologyCollections.CHRONOTES) == before + a1.bonus && Native950ArchaeologyCollections.completions(f.p, "Armadylean I") == 1, "Claim: completion bonus " + a1.bonus + ", first completion: " + before + " -> " + f.amount(Native950ArchaeologyCollections.CHRONOTES) + " completions " + Native950ArchaeologyCollections.completions(f.p, "Armadylean I") + " open " + Native950ArchaeologyUi.isOpen(f.p, 656));
            check(f.amount(49627) == 1 && f.amount(50108) == 50 && f.p.getVarsManager().getBitValue(varbit0) == 0, "first-time + recurring rewards, flags reset for the next round");
            f.button(656, 31, 1, -1); f.run(1);
            check(f.p.getVarsManager().getValue(9213) == 1, "collection list selects Armadylean II");
            f.button(656, 27, -1, -1); f.run(1);
            check(!Native950ArchaeologyUi.isOpen(f.p, 656), "close");
        } finally { World.removeNative950Npc(lowse); }
        f.clear();
    }

    // ------------------------------------------------------------------ research: study scenery, special research, team
    static void research(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120);
        Native950ArchaeologyState.storeField(f.p, new Native950ArchaeologyState.Field());
        Native950ArchaeologyState.Progress s0 = new Native950ArchaeologyState.Progress(); s0.qualification = Native950ArchaeologyState.ASSISTANT; Native950ArchaeologyState.store(f.p, s0);
        check(Native950ArchaeologyResearchData.all().size() == 72, "72 research rows (9 general + 63 special)");
        check(Native950ArchaeologyResearchData.teamSize(f.p) == 2, "Assistant: research team of 2");
        // qualification supplies from Reiniger: Intern 1 each, Assistant 2 each + 2 teas
        int manuals = f.amount(Native950ArchaeologyGuild.MANUAL);
        check(Native950ArchaeologyGuild.unclaimedReward(f.p) == Native950ArchaeologyState.INTERN && Native950ArchaeologyGuild.claimReward(f.p)
                && f.amount(Native950ArchaeologyGuild.MANUAL) == manuals + 1 && f.amount(Native950ArchaeologyGuild.TARPAULIN) == 1 && f.amount(Native950ArchaeologyGuild.TEA) == 0, "Intern supplies: manual, monocle, tarpaulin");
        check(Native950ArchaeologyGuild.claimReward(f.p) && f.amount(Native950ArchaeologyGuild.MONOCLE) == 3 && f.amount(Native950ArchaeologyGuild.TEA) == 2, "Assistant supplies: two of each plus two teas");
        check(Native950ArchaeologyGuild.unclaimedReward(f.p) == 0 && !Native950ArchaeologyGuild.claimReward(f.p), "supplies are claimed once per qualification");
        f.captured.clear();
        boolean shown = Native950ArchaeologyCertificateUi.show(f.p, 3); f.run(1);
        check(shown && f.opened(1477 << 16 | 736, 664) && Native950ArchaeologyCertificateUi.text(3).contains("Research team size increased to 3") && Native950ArchaeologyCertificateUi.text(3).contains("'the Archaeology Associate' title"),
                "Certificate of Qualification 664 (Associate) mounted with its texts");
        f.button(664, 16, -1, -1); f.run(1);
        check(!Native950ArchaeologyUi.isOpen(f.p, 664), "encrypted close: certificate closed");
        check(Native950ArchaeologyGuild.ownsTitle(f.p, 29565) && !Native950ArchaeologyGuild.ownsTitle(f.p, 29566), "Assistant owns title struct 29565 (the Archaeology Assistant), not 29566 yet");
        f.clear();
        Native950ArchaeologyResearchData.Research demon = Native950ArchaeologyResearchData.byName("Demon Door");
        check(demon != null && demon.index == 19 && demon.level == 40 && demon.minutes == 40 && Math.abs(demon.xp - 1333.3) < 1e-6 && demon.chronotes == 133
                && demon.rewards.length == 2 && demon.rewards[0][0] == 49881 && demon.rewards[1][0] == 50096 && demon.rewards[1][1] == 10, "Demon Door row (wiki 40 / 40 min / 1,333.3 XP / 133 chronotes; cache rewards)");
        check(!Native950ArchaeologyResearch.availableSpecial(f.p).contains(demon), "Demon Door hidden until studied");
        WorldObject debris = f.station(117046);
        check(Native950ArchaeologyResearchData.isStudy(debris) && Native950Archaeology.accepts(debris, 1), "outer wall debris multiloc routed (Study)");
        f.object(debris, 1); f.run(3);
        check(Native950ArchaeologyState.progress(f.p).discovered(19) && f.p.getVarsManager().getBitValue(46778) == 1, "encrypted Study: Demon Door discovered, varbit 46778 = studied");
        check(Native950ArchaeologyResearch.availableSpecial(f.p).contains(demon), "Demon Door available");
        f.give(Native950ArchaeologyCollections.CHRONOTES, 100_000);
        check(Native950ArchaeologyResearch.startResearch(f.p, demon) && f.amount(Native950ArchaeologyCollections.CHRONOTES) == 100_000 - 133, "Demon Door sent for 133 chronotes");
        Native950ArchaeologyState.Field fl = Native950ArchaeologyState.field(f.p);
        long minutes = (fl.researchEnd - System.currentTimeMillis() + 30_000) / 60_000;
        check(fl.researchIndex == 19 && minutes == 40, "40 minutes without a team: " + minutes);
        check(!Native950ArchaeologyResearch.collect(f.p), "not back yet");
        fl.researchEnd = System.currentTimeMillis() - 1; Native950ArchaeologyState.storeField(f.p, fl);
        double xp = f.xp(Skills.ARCHAEOLOGY);
        check(Native950ArchaeologyResearch.collect(f.p) && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 1333.3) < 0.01, "Demon Door: 1,333.3 XP");
        check(f.amount(49881) == 1 && f.amount(50096) == 10 && Native950ArchaeologyState.progress(f.p).done(19), "rewards: damaged artefact + 10 pylon batteries; done");
        check(!Native950ArchaeologyResearch.availableSpecial(f.p).contains(demon), "special research is once only");
        xp = f.xp(Skills.ARCHAEOLOGY);
        check(Native950ArchaeologyResearch.startSpecial(f.p, 0) && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 1000 - 2000) < 0.01 && Native950ArchaeologyRelics.energyLimit(f.p) == 150 + 100 + 150,
                "Existence: at once, 1,000 XP, +100 energy (with the level-120 city grant), and Secrets of the Monolith solved (+2,000 XP)");
        check(Native950ArchaeologyMysteries.solved(f.p, Native950ArchaeologyMysteries.SECRETS_OF_THE_MONOLITH), "Secrets of the Monolith solved by Mysterious Monolith: Existence");
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.qualification = Native950ArchaeologyState.GUILDMASTER; Native950ArchaeologyState.store(f.p, s);
        check(!Native950ArchaeologyResearch.addToTeam(f.p, 3), "Katarina needs her artefact first");
        f.give(49934, 1);
        check(Native950ArchaeologyResearch.recruit(f.p, Native950ArchaeologyResearchData.researcher(3)) && f.amount(49934) == 0 && Native950ArchaeologyResearch.addToTeam(f.p, 3), "recruit Katarina with a Zarosian training dummy");
        check(Native950ArchaeologyResearch.addToTeam(f.p, 12) && Native950ArchaeologyResearch.addToTeam(f.p, 19) && Native950ArchaeologyResearch.addToTeam(f.p, 16)
                && Native950ArchaeologyResearch.addToTeam(f.p, 18), "Simon Templeton, Gee'ka, Dr Nabanik, Movario join");
        check(!Native950ArchaeologyResearch.addToTeam(f.p, 9), "team of five is full");
        s = Native950ArchaeologyState.progress(f.p); s.qualification = Native950ArchaeologyState.ASSOCIATE; Native950ArchaeologyState.store(f.p, s);
        check(Native950ArchaeologyResearch.team(f.p).size() == 3 && !Native950ArchaeologyResearch.addToTeam(f.p, 9), "Associate: only three of the five go out");
        s = Native950ArchaeologyState.progress(f.p); s.qualification = Native950ArchaeologyState.GUILDMASTER; Native950ArchaeologyState.store(f.p, s);
        check(Native950ArchaeologyResearch.speedPercent(f.p) == 1 + 6 + 6 + 8 + 8 && Native950ArchaeologyResearch.costPercent(f.p) == 0 + 9 + 12 + 12 + 12, "team +29% speed, +45% cost");
        int before = f.amount(Native950ArchaeologyCollections.CHRONOTES);
        check(Native950ArchaeologyResearch.startGeneral(f.p, 0, 2), "Kharid-et 2 hours with the team");
        check(before - f.amount(Native950ArchaeologyCollections.CHRONOTES) == (int) Math.floor(2 * Native950ArchaeologyResearch.costPerHour(120, 0) * 1.45), "cost x1.45");
        fl = Native950ArchaeologyState.field(f.p);
        minutes = (fl.researchEnd - System.currentTimeMillis() + 30_000) / 60_000;
        check(minutes == Math.round(120 * 0.71), "duration x0.71: " + minutes);
        fl.researchEnd = System.currentTimeMillis() - 1; Native950ArchaeologyState.storeField(f.p, fl);
        long stored = 0; for (int v : Native950Archaeology.materials(f.p)) stored += v;
        xp = f.xp(Skills.ARCHAEOLOGY);
        int carriedBefore = 0; for (int i = 0; i < 28; i++) if (f.p.getInventory().getItem(i) != null && Native950ArchaeologyWorkbench.isDamaged(f.p.getInventory().getItem(i).getId())) carriedBefore++;
        check(Native950ArchaeologyResearch.collect(f.p), "collect the expedition");
        check(Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - Native950ArchaeologyResearch.xpTenthsPerHour(120, 0) * 2 / 10.0 * 1.1) < 0.01, "Meticulous: +10% XP");
        long storedAfter = 0; for (int v : Native950Archaeology.materials(f.p)) storedAfter += v;
        int carriedAfter = 0; for (int i = 0; i < 28; i++) if (f.p.getInventory().getItem(i) != null && Native950ArchaeologyWorkbench.isDamaged(f.p.getInventory().getItem(i).getId())) carriedAfter++;
        check(storedAfter - stored == (long) Math.floor(2 * Native950ArchaeologyResearch.MATERIALS_PER_HOUR * 1.5), "Extra Resourceful: materials x1.5 to the material storage: " + (storedAfter - stored));
        check(carriedAfter == carriedBefore + 1, "Third Age Expert: an artefact on a 2 hour expedition");
        check(Native950ArchaeologyState.progress(f.p).researchMinutes >= 120 + 40, "The Researcher counts the hours");
        Native950ArchaeologyState.Progress back = Native950ArchaeologyState.progress(f.p);
        check(back.team.length == 5 && back.done(19) && back.done(38) && (back.researchers & (1 << 3)) != 0, "tag 80 ext round trip (team, done, researchers)");
        f.clear();
    }

    // ------------------------------------------------------------------ travel: dig sites map 667, master hat, cape at banks
    static void travel(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120);
        f.p.setNextWorldTile(new WorldTile(3217, 3258, 0)); f.run(2);
        WorldObject map = f.station(Native950ArchaeologyTravel.DIG_SITES_MAP);
        check(Native950ArchaeologyMapUi.count() == 9 && "Kharid-et".equals(Native950ArchaeologyMapUi.name(0)) && "Moonrise".equals(Native950ArchaeologyMapUi.name(8))
                && Native950ArchaeologyMapUi.level(1) == 42, "enum 14057: nine dig sites (table 86 names and levels)");
        f.captured.clear();
        f.object(map, option(map, "View")); f.run(2);
        check(f.opened(1477 << 16 | 736, 667) && Native950ArchaeologyUi.isOpen(f.p, 667), "dig sites map View mounts retail interface 667");
        check(f.events(667, 11, 0, 8, 6) && f.events(667, 22, -1, -1, 2), "site list Info/Fast travel and the panel's Fast travel enabled");
        f.button(667, 11, 0, -1, 2); f.run(3);
        WorldTile kharid = Native950ArchaeologyMapUi.landing(0);
        check(kharid != null && Math.abs(f.p.getX() - kharid.getX()) <= 8 && Math.abs(f.p.getY() - kharid.getY()) <= 8 && !Native950ArchaeologyUi.isOpen(f.p, 667), "Fast travel to Kharid-et: " + f.p.getX() + "," + f.p.getY());
        f.p.setNextWorldTile(new WorldTile(3217, 3258, 0)); f.run(2);
        // master hat: needs the full outfit, then Teleport opens the map and Quick teleport goes to the configured collector
        check(!Native950ArchaeologyWorn.worn(f.p, Native950ArchaeologyWorn.HAT, "Teleport"), "hat teleports need the full master outfit");
        int[] outfit = {49941, 49942, 49943, 49944, 49945}; int[] slots = {com.rs.game.player.Equipment.SLOT_HAT, com.rs.game.player.Equipment.SLOT_CHEST, com.rs.game.player.Equipment.SLOT_LEGS, com.rs.game.player.Equipment.SLOT_HANDS, com.rs.game.player.Equipment.SLOT_FEET};
        for (int i = 0; i < 5; i++) f.p.getEquipment().getItems().set(slots[i], new Item(outfit[i], 1));
        check(Native950ArchaeologyWorn.worn(f.p, Native950ArchaeologyWorn.HAT, "Teleport") && Native950InventionScreens.isOpen(f.p, 720), "hat Teleport opens native destination selector");
        f.button(720,18,-1,-1);f.run(1);
        Native950ArchaeologyState.Progress quick=Native950ArchaeologyState.progress(f.p);quick.flags=(quick.flags&~(255<<8))|(101<<8);Native950ArchaeologyState.store(f.p,quick);
        check(Native950ArchaeologyWorn.worn(f.p, Native950ArchaeologyWorn.HAT, "Quick teleport"), "hat Quick teleport");
        f.run(3);
        check(Math.abs(f.p.getX() - 3342) <= 8 && Math.abs(f.p.getY() - 3385) <= 8, "quick teleport to Velucia: " + f.p.getX() + "," + f.p.getY());
        for (int s : slots) f.p.getEquipment().getItems().set(s, null);
        f.p.setNextWorldTile(new WorldTile(3217, 3258, 0)); f.run(2);
        // cape relic powers at banks
        f.give(49396, 1);
        // The fixture tile 3217,3258 is two squares from the Lumbridge Market bank chest 79036 (3215,3257), which is a bank
        // ([[Bank chest]] location7 Lumbridge Market; arc pass 2 made chests with "Load Last Preset from" bank objects), so
        // "away from a bank" is checked 25 squares east of it, and the chest itself must count ([[Relic powers]]: "at banks").
        check(Native950ArchaeologyWorn.nearBank(f.p), "the Lumbridge Market bank chest counts as a bank for the cape");
        f.p.setNextWorldTile(new WorldTile(3240, 3257, 0)); f.run(2);
        check(!Native950ArchaeologyWorn.relicPowersAtBank(f.p), "cape Relic powers refused away from a bank");
        f.p.setNextWorldTile(new WorldTile(3217, 3258, 0)); f.run(2);
        WorldObject booth = null;
        for (int id = 1; id < 140000 && booth == null; id++) {
            com.rs.cache.loaders.ObjectDefinitions d; try { d = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d != null && d.loaded && "Bank booth".equals(d.name) && d.transforms == null && Native950Bankers.isBankObject(new WorldObject(id, 10, 0, 3217, 3258, 0))) booth = f.station(id);
        }
        check(booth != null && Native950ArchaeologyWorn.nearBank(f.p), "next to a bank booth");
        f.captured.clear();
        f.button(1473, 5, f.p.getInventory().items.lookupSlot(49396), 49396, 3); f.run(2);
        check(Native950ArchaeologyUi.isOpen(f.p, 691), "encrypted cape Relic powers at a bank opens the Relic Powers window");
        f.button(691, 88, -1, -1); f.run(1);
        f.clear();
    }

    // ------------------------------------------------------------------ devices, drinks and relic sources
    static void devices(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120); f.level(Skills.COOKING, 99); f.level(Skills.FIREMAKING, 99);
        // cup of soil tea: brewed from a cup of tea and five soils (cache production record), drunk for +2 Archaeology
        f.give(1978, 1); for (int s : Native950ArchaeologyDevices.TEA_SOILS) f.give(s, 1);
        double cook = f.xp(Skills.COOKING);
        f.use(1978, 49517); f.run(1);
        check(f.amount(Native950ArchaeologyDevices.SOIL_TEA) == 1 && f.amount(1978) == 0 && f.amount(49525) == 0 && Math.abs(f.xp(Skills.COOKING) - cook - 5) < 1e-6, "encrypted use: cup of soil tea brewed (5 Cooking XP)");
        f.button(1473, 5, f.p.getInventory().items.lookupSlot(Native950ArchaeologyDevices.SOIL_TEA), Native950ArchaeologyDevices.SOIL_TEA, 1); f.run(1);
        check(f.p.getSkills().getLevel(Skills.ARCHAEOLOGY) == 122 && f.amount(Native950ArchaeologyDevices.EMPTY_CUP) == 1, "encrypted Drink: Archaeology 120 -> 122, empty cup");
        f.level(Skills.ARCHAEOLOGY, 90); f.p.getSkills().set(Skills.ARCHAEOLOGY, 93);
        Native950ArchaeologyData.Hotspot high = null; for (Native950ArchaeologyData.Hotspot h : Native950ArchaeologyData.hotspots()) if (h.level > 90 && h.level <= 93) { high = h; break; }
        WorldObject spot = f.station(high.objects[0]);
        f.give(49554, 1); double xp = f.xp(Skills.ARCHAEOLOGY);
        f.object(spot, option(spot, "Excavate")); f.run(8);
        check(f.xp(Skills.ARCHAEOLOGY) > xp, "a boosted level (+3 potion) excavates " + high.name + " (level " + high.level + ")");
        f.p.getActionManager().forceStop(); f.level(Skills.ARCHAEOLOGY, 120); f.clear();
        // auto-screener: soils become the hotspot's materials, 3.33 charge each
        Native950FeatureState.put(f.p, Native950ChargePack.TAG, new Native950ChargePack.Balance(true, Native950ChargePack.START).encode());
        f.give(Native950ArchaeologyDevices.AUTO_SCREENER_OFF, 1);
        f.button(1473, 5, f.p.getInventory().items.lookupSlot(Native950ArchaeologyDevices.AUTO_SCREENER_OFF), Native950ArchaeologyDevices.AUTO_SCREENER_OFF, 1); f.run(1);
        check(f.amount(Native950ArchaeologyDevices.AUTO_SCREENER) == 1, "encrypted Activate: auto-screener active");
        Native950ArchaeologyData.Hotspot soily = null; for (Native950ArchaeologyData.Hotspot h : Native950ArchaeologyData.hotspots()) if (h.soil != 0) { soily = h; break; }
        List<Item> rewards = new ArrayList<>(); for (int i = 0; i < 10; i++) rewards.add(new Item(soily.soil, 1));
        double before = Native950ChargePack.charges(f.p);
        int screened = Native950ArchaeologyDevices.autoScreen(f.p, soily, rewards);
        boolean onlyMaterials = true; for (Item i : rewards) { boolean mat = false; for (int m : soily.materials) mat |= m == i.getId(); onlyMaterials &= mat; }
        check(screened == 10 && onlyMaterials && rewards.size() >= 1 && rewards.size() <= 10, "ten soils screened into the hotspot's own materials: " + rewards.size());
        check(Math.abs(before - Native950ChargePack.charges(f.p) - 10 * 3000.0 / 900) < 1e-4, "3.33 charge per soil: " + (before - Native950ChargePack.charges(f.p)));
        List<Item> cacheSoil = new ArrayList<>(); for (int i = 0; i < 10; i++) cacheSoil.add(new Item(soily.soil, 1));
        check(Native950ArchaeologyDevices.autoScreenCache(f.p, 49460, cacheSoil) == 10 && !cacheSoil.isEmpty() && cacheSoil.stream().allMatch(i -> i.getId() == 49460),
                "cache soil screens into the cache's own material only: " + cacheSoil.size());
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.qualification = Native950ArchaeologyState.ASSOCIATE; s.autoScreener = 0; Native950ArchaeologyState.store(f.p, s);
        f.give(Native950ArchaeologyCollections.CHRONOTES, 50_000);
        int[] screener = null; for (int[] u : Native950ArchaeologyGuild.UNLOCKS) if (u[0] == Native950ArchaeologyGuild.SCREENER) screener = u;
        check(Native950ArchaeologyGuild.unlock(f.p, screener) && Native950InventionUnlocks.unlocked(f.p, 152) && !Native950InventionDiscovery.discoveredId(f.p, 152), "Guild purchase unlocks auto-screener project without bypassing discovery");
        f.clear();
        // relic sources: combinations and hand-ins
        f.give(49620, 1); f.give(39061, 1);
        f.use(49620, 39061); f.run(1);
        check(f.amount(49602) == 1 && f.amount(49620) == 0, "encrypted use: Dharok's Memento");
        f.give(49614, 1); f.give(2572, 1);
        f.use(49614, 2572); f.run(1);
        check(f.amount(49610) == 0 && f.amount(49614) == 1, "Hand of Glory (Ring of Wealth) needs the Ring of Luck one first");
        f.give(39818, 1); f.use(49614, 39818); f.run(1);
        check(f.amount(49609) == 1, "Hand of Glory (Ring of Luck)");
        f.give(49615, 1); f.use(49615, 2572); f.run(1);
        check(f.amount(49610) == 1, "then Hand of Glory (Ring of Wealth)");
        f.clear(); f.give(49752, 1);
        NPC reldo = f.npc(2660);
        try {
            f.run(3); f.itemOnNpc(reldo, 49752); f.run(1);
            check(f.amount(49601) == 1 && f.amount(49752) == 0, "encrypted item on Reldo: Dominarian device -> Andvaranaut");
        } finally { World.removeNative950Npc(reldo); }
        f.clear(); f.give(49626, 1);
        check(!Native950ArchaeologyRelicSources.activateSeed(f.p), "seed needs flame gloves");
        f.p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS, new Item(13660, 1));
        f.button(1473, 5, f.p.getInventory().items.lookupSlot(49626), 49626, 1); f.run(1);
        check(f.amount(49599) == 1, "encrypted Activate with flame gloves: Seed of the Charyou Tree");
        f.p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HANDS, null); f.clear();
    }

    // ------------------------------------------------------------------ puzzle mysteries: Breaking the Seal, Fallen Angels
    static void puzzles(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 50);
        Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        f.give(49554, 1);
        // Breaking the Seal: Dr Nabanik's Mysteries -> the damaged seal
        NPC nabanik = f.npc(26966);
        try { f.npcOption(nabanik, 3); f.run(2); f.choose(0); f.run(1); } finally { World.removeNative950Npc(nabanik); }
        check(f.amount(Native950ArchaeologyMysterySteps.SEAL_DAMAGED) == 1 && f.p.getVarsManager().getBitValue(47184) == 1, "encrypted Mysteries at Dr Nabanik: centurion's seal (damaged), varbit 47184 = 1");
        WorldObject fort = f.station(Native950ArchaeologyMysterySteps.FORT);
        Native950ArchaeologyMysterySteps.clearsPerStage = 1;
        double xp = f.xp(Skills.ARCHAEOLOGY);
        try {
            f.object(fort, 1);
            for (int t = 0; t < 200 && f.p.getVarsManager().getBitValue(47184) < 5; t++) f.run(1);
        } finally { Native950ArchaeologyMysterySteps.clearsPerStage = 15; f.p.getActionManager().forceStop(); }
        check(f.p.getVarsManager().getBitValue(47184) == 5 && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 4 * 9.3) < 0.01, "encrypted Clear: four debris stages (4 x 9.3 XP), the sealed entrance (47184 = 5)");
        f.object(fort, 1); f.run(1);
        check(f.p.getVarsManager().getBitValue(47184) == 5, "the barrier holds without the restored seal");
        f.give(Native950ArchaeologyMysterySteps.SEAL, 1); xp = f.xp(Skills.ARCHAEOLOGY);
        f.object(fort, 1); f.run(1);
        check(f.p.getVarsManager().getBitValue(47184) == 6 && Native950ArchaeologyMysteries.solved(f.p, 3274) && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 900) < 0.01,
                "encrypted Open with the restored seal: Breaking the Seal solved (47184 = 6, 900 XP)");
        f.clear();
        // Fallen Angels: icyene remains from the prodromoi remains (rate forced 1/1), Vanescula, the empty grave, Vanescula
        Native950ArchaeologyData.Hotspot prodromoi = null; for (Native950ArchaeologyData.Hotspot h : Native950ArchaeologyData.hotspots()) if (h.name.equals("Prodromoi remains")) prodromoi = h;
        WorldObject spot = f.station(prodromoi.objects[0]); f.give(49554, 1);
        Native950ArchaeologyMysteries.testDenominator = 1;
        try {
            f.object(spot, option(spot, "Excavate"));
            for (int t = 0; t < 80 && f.amount(Native950ArchaeologyMysterySteps.ICYENE_REMAINS) == 0; t++) f.run(1);
        } finally { Native950ArchaeologyMysteries.testDenominator = 0; f.p.getActionManager().forceStop(); }
        check(f.amount(Native950ArchaeologyMysterySteps.ICYENE_REMAINS) == 1, "encrypted Excavate: the icyene remains");
        NPC vanescula = f.npc(26939);
        try {
            f.npcOption(vanescula, 3); f.run(2); f.choose(0); f.run(1);
            check(f.p.getVarsManager().getBitValue(47035) == 1, "encrypted Mysteries at Vanescula: the empty grave appears (47035 = 1)");
            WorldObject grave = f.station(Native950ArchaeologyMysterySteps.GRAVE);
            f.object(grave, 1); f.run(1);
            check(f.p.getVarsManager().getBitValue(47035) == 1, "no reburial without a restored 'frying pan'");
            f.give(Native950ArchaeologyMysterySteps.FRYING_PAN, 1);
            f.object(grave, 1); f.run(1);
            check(f.p.getVarsManager().getBitValue(47035) == 2 && f.amount(Native950ArchaeologyMysterySteps.ICYENE_REMAINS) == 0, "encrypted Rebury: the icyene is laid to rest (47035 = 2)");
            xp = f.xp(Skills.ARCHAEOLOGY);
            World.removeNative950Npc(vanescula); vanescula = f.npc(26939); // she stands by the grave now
            f.npcOption(vanescula, 3); f.run(6); f.choose(0); f.run(1);
            check(Native950ArchaeologyMysteries.solved(f.p, 3152) && f.p.getVarsManager().getBitValue(47035) == 3 && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 2100) < 0.01,
                    "encrypted Mysteries at Vanescula: Fallen Angels solved (47035 = 3, 2,100 XP): step " + f.p.getVarsManager().getBitValue(47035) + " xp +" + (f.xp(Skills.ARCHAEOLOGY) - xp)
                    + " solved " + Native950ArchaeologyMysteries.solved(f.p, 3152));
        } finally { World.removeNative950Npc(vanescula); }
        f.clear();
    }

    // ------------------------------------------------------------------ Archaeology journal 685
    static void journal(Fixture f) {
        f.clear();
        Native950ArchaeologyState.Progress s = new Native950ArchaeologyState.Progress(); s.findLore(22); s.findLore(23); Native950ArchaeologyState.store(f.p, s);
        f.give(Native950ArchaeologyJournalUi.JOURNAL, 1);
        f.captured.clear();
        f.button(1473, 5, f.p.getInventory().items.lookupSlot(Native950ArchaeologyJournalUi.JOURNAL), Native950ArchaeologyJournalUi.JOURNAL, 1); f.run(1);
        check(f.opened(1477 << 16 | 731, 685) && Native950ArchaeologyUi.isOpen(f.p, 685), "encrypted Read: journal 685 mounted in the large panel 1477:731");
        check(f.events(685, 6, -1, -1, 2) && f.events(685, 9, -1, -1, 2) && Integer.valueOf(-1).equals(f.clientVarp(9309)), "tabs enabled, overview first (varp 9309 = -1)");
        check(Integer.valueOf(3 << 22).equals(f.clientVarp(9205)), "the mystery notes read the lore pages found (varp 9205): " + f.clientVarp(9205));
        f.button(685, 14, -1, -1); f.run(1);
        check(!Native950ArchaeologyUi.isOpen(f.p, 685), "close");
        f.clear();
    }

    // ------------------------------------------------------------------ research management window 693
    static void researchUi(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120);
        Native950ArchaeologyState.storeField(f.p, new Native950ArchaeologyState.Field());
        Native950ArchaeologyState.Progress s0 = new Native950ArchaeologyState.Progress(); s0.qualification = Native950ArchaeologyState.ASSISTANT; s0.discover(19);
        Native950ArchaeologyState.store(f.p, s0);
        f.give(Native950ArchaeologyCollections.CHRONOTES, 200_000);
        WorldObject notes = f.station(Native950ArchaeologyResearch.RESEARCH_NOTES);
        f.captured.clear();
        f.object(notes, option(notes, "Manage")); f.run(2);
        check(f.opened(1477 << 16 | 736, 693) && Native950ArchaeologyUi.isOpen(f.p, 693), "encrypted Manage: retail Research Management 693 mounted in 1477:736");
        check(f.events(693, 71, 0, 8, 2) && f.events(693, 77, 0, 62, 2) && f.events(693, 191, 0, 5, 2) && f.events(693, 193, -1, -1, 2) && f.events(693, 110, -1, -1, 2)
                && f.events(693, 168, 0, 4, 2) && f.events(693, 183, 0, 5, 2), "list / duration / research / assign / researcher rows enabled");
        check(f.p.getVarsManager().getBitValue(46468) == 2 && (f.p.getVarsManager().getValue(9297) & (1 << 1)) != 0 && (f.p.getVarsManager().getValue(9297) & (1 << 19)) != 0
                && f.p.getVarsManager().getValue(9287) == 1, "rank varbit 46468 = 2, Kharid-et (1) and Demon Door (19) discovered in varp 9297, team 1");
        check(Integer.valueOf(f.p.getVarsManager().getValue(9297)).equals(f.clientVarp(9297)), "varp 9297 reaches the client");
        // general: Kharid-et (enum 14093 key 0), 2 hours (duration index 1), Research
        int before = f.amount(Native950ArchaeologyCollections.CHRONOTES);
        f.button(693, 71, 0, -1); f.button(693, 191, 1, -1); f.button(693, 193, -1, -1); f.run(1);
        Native950ArchaeologyState.Field fl = Native950ArchaeologyState.field(f.p);
        check(fl.researchSite == 0 && fl.researchHours == 2 && before - f.amount(Native950ArchaeologyCollections.CHRONOTES) == 2 * Native950ArchaeologyResearch.costPerHour(120, 0),
                "encrypted Select / 2 hours / Research: Kharid-et for 2 hours, " + 2 * Native950ArchaeologyResearch.costPerHour(120, 0) + " chronotes");
        check(f.p.getVarsManager().getBitValue(46617) == 1 && f.p.getVarsManager().getBitValue(46623) == 1 && f.p.getVarsManager().getBitValue(46624) == 1
                && f.p.getVarsManager().getBitValue(46626) == 8 && f.p.getVarsManager().getBitValue(16990) == (int) (fl.researchEnd / 60_000L - 22_000_000L)
                && f.p.getVarsManager().getValue(9284) == 14093 && f.p.getVarsManager().getValue(9285) == 0 && f.p.getVarsManager().getValue(9286) == 1,
                "expedition vars: away (46617=1), index 1, 2-hour index, timer slot 8 = the return minute; selection varps 9284-9286");
        before = f.amount(Native950ArchaeologyCollections.CHRONOTES);
        f.button(693, 193, -1, -1); f.run(1);
        check(!Native950ArchaeologyResearch.busy(Native950ArchaeologyState.field(f.p)) && f.amount(Native950ArchaeologyCollections.CHRONOTES) == before
                && f.p.getVarsManager().getBitValue(46617) == 0, "encrypted Terminate: the team comes home, no refund");
        // special: Demon Door
        int key = -1; for (int k = 0; k < 63; k++) { Native950ArchaeologyResearchData.Research r = Native950ArchaeologyResearchUi.research(1, k); if (r != null && r.index == 19) key = k; }
        check(key >= 0, "Demon Door is in enum 14094 (key " + key + ")");
        f.button(693, 77, key, -1); f.button(693, 193, -1, -1); f.run(1);
        fl = Native950ArchaeologyState.field(f.p);
        check(fl.researchIndex == 19 && f.p.getVarsManager().getBitValue(46623) == 19, "encrypted Select + Research: Demon Door sent");
        fl.researchEnd = System.currentTimeMillis() - 1; Native950ArchaeologyState.storeField(f.p, fl); Native950ArchaeologyUi.refresh(f.p, 693);
        check(f.p.getVarsManager().getBitValue(46617) == 2, "report available (46617 = 2)");
        double xp = f.xp(Skills.ARCHAEOLOGY);
        f.button(693, 193, -1, -1); f.run(1);
        check(Native950ArchaeologyState.progress(f.p).done(19) && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 1333.3) < 0.01 && (f.p.getVarsManager().getValue(9299) & (1 << 19)) != 0,
                "encrypted View Report: Demon Door done (1,333.3 XP), completed bit 19 in varp 9299");
        // team management: Jimmy (tier 1, key 0) assign / unassign
        f.button(693, 168, 0, -1); f.button(693, 110, -1, -1); f.run(1);
        check(Native950ArchaeologyState.progress(f.p).team.length == 1 && Native950ArchaeologyState.progress(f.p).team[0] == 1 && f.p.getVarsManager().getBitValue(46618) == 1,
                "encrypted Info + Assign: Jimmy joins the team (varbit 46618 = 1)");
        f.button(693, 110, -1, -1); f.run(1);
        check(Native950ArchaeologyState.progress(f.p).team.length == 0 && f.p.getVarsManager().getBitValue(46618) == 0, "encrypted Unassign: Jimmy leaves");
        f.button(693, 64, -1, -1); f.run(1);
        check(!Native950ArchaeologyUi.isOpen(f.p, 693), "close");
        f.clear();
    }

    // ------------------------------------------------------------------ mysteries: lore pages, managers, memory objects, Solver
    static void mysteries(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120);
        Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        check(Native950ArchaeologyMysteries.mysteries().size() == 52 && Native950ArchaeologyMysteries.finds().size() == 113, "52 mysteries (DB table 92), 113 pages and memory objects");
        Native950ArchaeologyMysteries.Mystery queen = Native950ArchaeologyMysteries.byName("Queen of the Icyene");
        check(queen != null && queen.kind == Native950ArchaeologyMysteries.Kind.LORE && Arrays.equals(queen.finds, new int[]{22, 23, 24, 25}) && queen.level == 42 && queen.xp == 2100
                && queen.manager == 26939, "Queen of the Icyene: lore bits 22-25, level 42, 2,100 XP, Vanescula");
        check(Native950ArchaeologyGuild.missing(f.p, 2).contains("Solve mysteries (0/1)"), "Assistant needs Mystery Solver I");
        Native950ArchaeologyState.Progress noRemains = Native950ArchaeologyState.progress(f.p); noRemains.mysteryFlags |= 1L << Native950ArchaeologyMysterySteps.FLAG_REMAINS;
        Native950ArchaeologyState.store(f.p, noRemains); // the icyene remains (Fallen Angels) are covered by the puzzles section
        // Queen's journal pages from the prodromoi remains (drop rate forced to 1/1 for the test; RNG pinned)
        Native950ArchaeologyData.Hotspot prodromoi = null; for (Native950ArchaeologyData.Hotspot h : Native950ArchaeologyData.hotspots()) if (h.name.equals("Prodromoi remains")) prodromoi = h;
        WorldObject spot = f.station(prodromoi.objects[0]);
        f.give(49554, 1);
        Native950ArchaeologyMysteries.testDenominator = 1;
        int pages = 0;
        try {
            f.object(spot, option(spot, "Excavate"));
            for (int t = 0; t < 120 && pages < 4; t++) { f.run(1); pages = 0; for (int item = 50000; item <= 50003; item++) pages += f.amount(item); }
        } finally { Native950ArchaeologyMysteries.testDenominator = 0; f.p.getActionManager().forceStop(); }
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p);
        check(pages == 4 && s.lore(22) && s.lore(23) && s.lore(24) && s.lore(25), "encrypted Excavate: all four Queen's journal pages found, each once: " + pages);
        check(Integer.valueOf(0xF << 22).equals(f.clientVarp(9205)), "journal varp 9205 bits 22-25 reach the client: " + f.clientVarp(9205));
        check(Native950ArchaeologyMysteries.ready(s, queen) && Native950ArchaeologyMysteries.roll(f.p, prodromoi, true) == -1, "ready to solve; no page drops twice");
        // Vanescula is not placed by the 950 map: the module places her on her wiki tile
        int region = (3696 >> 6) << 8 | (3209 >> 6);
        Native950ArchaeologyMysteries.forget();
        check(Native950ArchaeologyMysteries.populateRegion(region) == 1 && Native950ArchaeologyMysteries.populateRegion(region) == 0, "Vanescula placed once in region " + region);
        NPC vanescula = Native950ArchaeologyMysteries.placed(26939);
        check(vanescula != null && Native950AuthoredSources.isForeignAuthoredRow(26939, vanescula.getX(), vanescula.getY(), vanescula.getPlane())
                && Math.abs(vanescula.getX() - 3696) <= 6 && Math.abs(vanescula.getY() - 3209) <= 6, "Vanescula at " + (vanescula == null ? null : vanescula.getX() + "," + vanescula.getY()) + ", an authored row");
        WorldTile back = new WorldTile(f.p);
        try {
            WorldTile beside = Native950ArchaeologyMysteries.free(new WorldTile(vanescula.getX() + 1, vanescula.getY(), 0), region);
            f.p.setLocation(beside); World.updateEntityRegion(f.p); f.p.loadMapRegions(); f.p.resetMasks(); f.run(2);
            f.view.synchronize(f.p, f.channel, 15, true); f.drain();
            double xp = f.xp(Skills.ARCHAEOLOGY);
            f.npcOption(vanescula, 3); f.run(2);
            f.choose(0); f.run(1);
            s = Native950ArchaeologyState.progress(f.p);
            check(s.solved(queen.index) && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 2100) < 0.01 && Native950ArchaeologyMysteries.solvedCount(f.p) == 1,
                    "encrypted Mysteries + Solve at Vanescula: Queen of the Icyene solved, 2,100 XP, Mystery Solver I");
            check(!Native950ArchaeologyGuild.missing(f.p, 2).stream().anyMatch(l -> l.startsWith("Solve mysteries")), "Mystery Solver I met");
        } finally { World.removeNative950Npc(vanescula); Native950ArchaeologyMysteries.forget(); f.p.setLocation(back); World.updateEntityRegion(f.p); f.p.loadMapRegions(); f.run(2); }
        f.clear();
        // Daemonheim: memory objects are handed to Skaldrun, then A New Home is solved with him
        Native950ArchaeologyMysteries.Mystery home = Native950ArchaeologyMysteries.byName("A New Home");
        for (int item = 57003; item <= 57007; item++) { f.give(item, 1); Native950ArchaeologyMysteries.found(f.p, item); }
        check(!Native950ArchaeologyMysteries.ready(Native950ArchaeologyState.progress(f.p), home), "found is not handed in");
        NPC skaldrun = f.npc(4661);
        try {
            double xp = f.xp(Skills.ARCHAEOLOGY);
            f.npcOption(skaldrun, 4); f.run(2);
            s = Native950ArchaeologyState.progress(f.p);
            check(f.amount(57003) + f.amount(57004) + f.amount(57005) + f.amount(57006) + f.amount(57007) == 0 && (s.memoryGiven & 0x3C1) == 0x3C1
                    && Integer.valueOf(0x3C1).equals(f.clientVarp(11733)), "encrypted Mysteries at Skaldrun: five memory objects handed in, varp 11733 = 0x3C1");
            f.choose(0); f.run(1);
            check(Native950ArchaeologyState.progress(f.p).solved(home.index) && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 19500) < 0.01, "A New Home solved (19,500 XP)");
        } finally { World.removeNative950Npc(skaldrun); }
        // Writings on the Walls: studied, researched, studied again
        Native950ArchaeologyMysteries.Mystery walls = Native950ArchaeologyMysteries.byRow(Native950ArchaeologyMysteries.WRITINGS_ON_THE_WALLS);
        check(!Native950ArchaeologyMysteries.writing(f.p, 0, false) && Native950ArchaeologyState.progress(f.p).step(walls.index) == 1, "first strange writing uncovers Writings on the Walls (varbit 46695 = 1)");
        s = Native950ArchaeologyState.progress(f.p); for (int i = 0; i < 5; i++) s.complete(Native950ArchaeologyResearchData.WRITING_RESEARCH + i); Native950ArchaeologyState.store(f.p, s);
        double xp = f.xp(Skills.ARCHAEOLOGY);
        for (int k = 0; k < 5; k++) check(Native950ArchaeologyMysteries.writing(f.p, k, true), "writing " + k + " studied again");
        check(Native950ArchaeologyMysteries.solved(f.p, walls.row) && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 35000) < 0.01 && Native950ArchaeologyState.progress(f.p).step(walls.index) == 2,
                "Writings on the Walls solved (35,000 XP, varbit 46695 = 2)");
        // tag 80 ext 2 round trip, and a pass-2-before-mysteries save (no ext 2 block) still loads
        s = Native950ArchaeologyState.progress(f.p);
        check(s.lore(25) && s.solved(queen.index) && s.solved(home.index) && s.memoryGiven == 0x3C1 && s.step(walls.index) == 2 && s.qualification == Native950ArchaeologyState.INTERN, "ext 2 round trip");
        s.team = new int[]{3, 12}; s.researchers = 1 << 3; Native950ArchaeologyState.store(f.p, s);
        byte[] raw = Native950FeatureState.stored(f.p).get(Native950ArchaeologyState.TAG_PROGRESS);
        Native950FeatureState.put(f.p, Native950ArchaeologyState.TAG_PROGRESS, Arrays.copyOf(raw, raw.length - (1 + 5 * 8 + 8 + Native950ArchaeologyState.MYSTERY_STEPS)));
        s = Native950ArchaeologyState.progress(f.p);
        check(s.team.length == 2 && s.researchers == 1 << 3 && !s.lore(25) && s.mysteries == 0, "a save without ext 2 keeps ext 1 and starts mysteries empty");
        f.clear();
    }

    static int option(WorldObject o, String name) {
        String[] ops = o.getDefinitions().options;
        for (int i = 0; ops != null && i < ops.length; i++) if (name.equals(ops[i])) return i + 1;
        throw new AssertionError("Object " + o.getId() + " has no option " + name);
    }

    // ------------------------------------------------------------------ fixture
    static final class Fixture implements AutoCloseable {
        final int[] in = {9, 5, 0, 28}, out = {59, 55, 50, 28};
        final Native950Isaac clientCipher = new Native950Isaac(in), cipher = new Native950Isaac(out);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(in), new Native950Isaac(out), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p; final Native950Interactions input; final List<WorldObject> objects = new ArrayList<>();
        static final class Captured { final ServerPacket kind; final byte[] body; Captured(ServerPacket k, byte[] b) { kind = k; body = b; } }
        final List<Captured> captured = new ArrayList<>();
        Fixture() {
            p = Player.createNative950("arch-pass2", new WorldTile(3217, 3258, 0), channel); p.setActive(true); Native950World.installVarpSink(p);
            World.addNative950Player(p, 1); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
            Map<Integer, Native950ItemCatalog.Entry> entries = new HashMap<>();
            for (Native950ItemCatalog.Entry e : Native950Archaeology.itemEntries()) entries.put(e.id, e);
            Native950ItemCatalog catalog = new Native950ItemCatalog(new ArrayList<>(entries.values()), id -> Native950CacheItems.entry(id)).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            view = new Native950NpcView(null, null);
            input = new Native950Interactions(p, channel, new Native950Content(catalog, bank), null, view);
            for (int slot = 0; slot < 28; slot++) p.getInventory().items.set(slot, null);
            input.bootstrap(); drain();
        }
        WorldObject station(int id) {
            for (int y = 3255; y < 3290; y++) for (int x = 3205; x < 3250; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0); boolean clear = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                if (!clear) continue;
                boolean taken = false; for (WorldObject old : objects) if (Math.abs(old.getX() - x) < 6 && Math.abs(old.getY() - y) < 6) taken = true;
                if (taken) continue;
                World.spawnObject(o); objects.add(o);
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                    if (dx >= 0 && dx < o.getDefinitions().sizeX && dy >= 0 && dy < o.getDefinitions().sizeY) continue;
                    if (!World.isFloorFree(0, x + dx, y + dy, 1)) continue;
                    p.setLocation(new WorldTile(x + dx, y + dy, 0)); World.updateEntityRegion(p); p.resetMasks();
                    if (Native950Mining.current(o) && Native950Mining.inReach(p, o)) { run(2); return o; }
                }
            }
            throw new AssertionError("Cannot place " + id);
        }
        void level(int skill, int n) { p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, n)); p.getSkills().setLevelWithoutRefresh(skill, n); }
        double xp(int skill) { return p.getSkills().getXp(skill); }
        void clear() { input.walking(); p.getActionManager().forceStop(); p.resetWalkSteps(); p.resetMasks(); for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null); run(2); }
        int amount(int id) { return p.getInventory().items.getNumberOf(id); }
        void give(int id, int n) { require(Native950Skilling.giveItem(p, id, n), "Cannot provide " + id + "x" + n); }
        void run(int n) {
            for (int i = 0; i < n; i++) {
                Native950ChargePack.tick(p); com.rs.game.tasks.WorldTasksManager.processTasks();
                input.beginTick(); p.processEntity(); p.processEntityUpdate(); input.afterMovement();
                channel.write(Native950Packets.tickEnd()); drain(); p.resetMasks();
            }
        }
        void object(WorldObject o, int option) {
            int[] opcodes = {34, 48, 24, 41, 73}; ByteBuf b = Unpooled.buffer(10); b.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            b.writeByte(o.getY() + 128); b.writeByte(o.getY() >>> 8); b.writeInt(o.getId()); b.writeByte(o.getX() >>> 8); b.writeByte(o.getX() + 128); b.writeByte(0); send(b);
        }
        void button(int face, int component, int slot, int item) { button(face, component, slot, item, 1); }
        void button(int face, int component, int slot, int item, int op) {
            int h = face << 16 | component; int[] codes = {18, 122, 89, 100, 81}; ByteBuf b = Unpooled.buffer(10);
            b.writeByte((codes[op - 1] + clientCipher.getAsInt()) & 255); b.writeMedium(item);
            b.writeByte(h >>> 16); b.writeByte(h >>> 24); b.writeByte(h); b.writeByte(h >>> 8); b.writeShort(slot); send(b);
        }
        final Native950NpcView view;
        NPC npc(int id) {
            WorldTile t = null;
            for (int r = 1; r <= 3 && t == null; r++) for (int dx = -r; dx <= r && t == null; dx++) for (int dy = -r; dy <= r; dy++)
                if (Math.max(Math.abs(dx), Math.abs(dy)) == r && World.isFloorFree(0, p.getX() + dx, p.getY() + dy, 1)) { t = new WorldTile(p.getX() + dx, p.getY() + dy, 0); break; }
            NPC n = NPC.createNative950Diagnostic(id, t); World.addNative950Npc(n); World.updateEntityRegion(n);
            run(1); view.synchronize(p, channel, 15, true); drain(); return n;
        }
        void npcOption(NPC n, int option) {
            int[] codes = {60, 92, 27, 107, 13, 36}; ByteBuf b = Unpooled.buffer(4);
            b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255); b.writeByte(0); b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128); send(b);
        }
        void use(int source, int target) {
            int src = p.getInventory().items.lookupSlot(source), dst = p.getInventory().items.lookupSlot(target), hash = (1473 << 16) | 5;
            ByteBuf b = Unpooled.buffer(19); b.writeByte((69 + clientCipher.getAsInt()) & 255);
            b.writeByte(src >>> 8); b.writeByte(src + 128); b.writeByte(source >>> 16); b.writeByte(source); b.writeByte(source >>> 8);
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); b.writeShort(dst);
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16); b.writeMediumLE(target); send(b);
        }
        void itemOnNpc(NPC n, int item) {
            int slot = p.getInventory().items.lookupSlot(item), hash = (1473 << 16) | 5;
            ByteBuf b = Unpooled.buffer(13); b.writeByte((19 + clientCipher.getAsInt()) & 255);
            b.writeShort(n.getIndex()); b.writeByte(item); b.writeByte(item >>> 8); b.writeByte(item >>> 16); b.writeByte(0);
            b.writeByte(slot); b.writeByte(slot >>> 8); b.writeInt(hash); send(b);
        }
        void choose(int row) { ByteBuf b = Unpooled.buffer(7); b.writeByte((101 + clientCipher.getAsInt()) & 255); b.writeInt((1188 << 16) | (8 + 5 * row)); b.writeByte(255); b.writeByte(127); send(b); }
        void closeModal() { send(Unpooled.buffer(1).writeByte((5 + clientCipher.getAsInt()) & 255)); }
        void send(ByteBuf bytes) { channel.writeInbound(bytes); channel.runPendingTasks(); require(transport.drainActions(input::handle) == 1, "Encrypted input did not reach the router"); inputs++; }
        boolean opened(int parent, int face) {
            for (Captured c : captured) if (c.kind == ServerPacket.IF_OPENSUB) {
                byte[] b = c.body; int h = (b[0] & 255) << 24 | (b[1] & 255) << 16 | (b[2] & 255) << 8 | b[3] & 255; int id = (b[16] - 128 & 255) | (b[17] & 255) << 8;
                if (h == parent && id == face) return true;
            }
            return false;
        }
        boolean events(int face, int component, int from, int to, int mask) {
            for (Captured c : captured) if (c.kind == ServerPacket.IF_SETEVENTS) {
                byte[] b = c.body; int m = (b[0] & 255) << 8 | b[1] & 255 | (b[2] & 255) << 24 | (b[3] & 255) << 16;
                int h = b[8] & 255 | (b[9] & 255) << 8 | (b[10] & 255) << 16 | (b[11] & 255) << 24;
                int toSlot = (b[4] & 255) << 8 | b[5] & 255, fromSlot = (b[6] & 255) << 8 | (b[7] - 128 & 255);
                if (h == (face << 16 | component) && m == mask && toSlot == (to & 0xffff) && fromSlot == (from & 0xffff)) return true;
            }
            return false;
        }
        /** The last VARP_LARGE value the client received for {@code id} (950 layout: id ushortle128, value intv1), or null. */
        Integer clientVarp(int id) {
            Integer out = null;
            for (Captured c : captured) if (c.kind == ServerPacket.VARP_LARGE) {
                byte[] b = c.body; int v = (b[0] - 128 & 255) | (b[1] & 255) << 8;
                if (v == id) out = (b[2] & 255) << 8 | b[3] & 255 | (b[4] & 255) << 24 | (b[5] & 255) << 16;
            }
            return out;
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unrecognized950 opcode " + opcode); int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Bad950 frame length " + kind);
                    if (kind == ServerPacket.IF_OPENSUB || kind == ServerPacket.IF_CLOSESUB || kind == ServerPacket.IF_SETHIDE || kind == ServerPacket.RUNCLIENTSCRIPT
                            || kind == ServerPacket.IF_SETEVENTS || kind == ServerPacket.UPDATE_INV_FULL || kind == ServerPacket.VARP_LARGE) {
                        byte[] body = new byte[length]; bytes.getBytes(bytes.readerIndex(), body); captured.add(new Captured(kind, body));
                    }
                    bytes.skipBytes(length);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException(); require(channel.isActive() && transport.terminalFailure() == null, "Transport failed: " + transport.terminalFailure());
        }
        public void close() { input.close(); for (WorldObject o : objects) World.removeObject(o); World.removeNative950Player(p); channel.finishAndReleaseAll(); }
    }
    static void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
    static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
