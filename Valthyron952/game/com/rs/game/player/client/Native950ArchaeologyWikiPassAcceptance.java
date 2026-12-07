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
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BIG8 Archaeology wiki pass acceptance: collections, qualifications, Guild shop, soil box, consumable buffs, outfits,
 * restoration/screening speed, relic powers, research, time sprites, tetracompass/ancient casket, material storage
 * capacity and the tag 80-84 save round trip. Real 950 cache, original engine ticks, no account files.
 */
public final class Native950ArchaeologyWikiPassAcceptance {
    private static int checks;

    public static void main(String[] a) throws Exception {
        require(a.length == 1, "Usage: Native950ArchaeologyWikiPassAcceptance <950-cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> {
            Native950Archaeology.verifyCacheBindings(); Native950ArchaeologyCollections.verifyCacheBindings(); Native950ArchaeologyTetracompass.verifyCacheBindings();
            try (Fixture f = new Fixture()) {
                data(f); collections(f); qualifications(f); shop(f); soilBox(f); buffsAndBoosts(f); restoreSpeed(f); relics(f);
                research(f); timeSprites(f); tetracompass(f); storageCapacity(f); npcRouting(f); moonrise(f); travel(f); workbench(f); save(f);
            }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failed");
        System.out.println("PASS: Archaeology wiki pass - " + checks + " checks: 79 collections, qualifications, Guild shop, soil box, buffs/outfits, "
                + "restore 10/8 ticks, relic powers, research, time sprites, tetracompass/casket, storage capacity, tags 80-84 round trip.");
    }

    static void data(Fixture f) {
        check(Native950ArchaeologyCollections.all().size() == 79, "79 collections");
        Native950ArchaeologyCollections.Collection z1 = Native950ArchaeologyCollections.byName("Zarosian I");
        check(z1 != null && z1.collector.equals("Soran, Emissary of Zaros") && z1.bonus == 2108 && z1.artefacts.length > 0, "Zarosian I row (Soran, 2,108 bonus)");
        Native950ArchaeologyCollections.Collection m = Native950ArchaeologyCollections.byName("Museum - Armadylean I"), l = Native950ArchaeologyCollections.byName("Armadylean I");
        check(m != null && l != null && m.bonus == 7110 && l.bonus == 5688 && m.bonus == l.bonus * 125 / 100, "Velucia's 1.25x completion bonus");
        check(Native950ArchaeologyTetracompass.locations().size() == 71, "71 tetracompass locations");
        check(Native950ArchaeologyRelics.powers().size() == 33, "33 relic powers");
        for (Native950ArchaeologyRelics.Power p : Native950ArchaeologyRelics.powers()) check(Native950CacheItems.definition(p.relic) != null && p.chronotes() == p.energy * 20, "relic item " + p.name);
        check(Native950ArchaeologyResearch.xpTenthsPerHour(40, 0) == 2000 && Native950ArchaeologyResearch.xpTenthsPerHour(120, 2) == 110000
                && Native950ArchaeologyResearch.xpTenthsPerHour(81, 1) == 16624, "research XP table (200 / 11,000 / 1,662.4)");
        check(Native950ArchaeologyResearch.costPerHour(41, 0) == 200 && Native950ArchaeologyResearch.costPerHour(70, 2) == 385, "research cost 5M / 5.5M");
    }

    static void collections(Fixture f) {
        f.clear(); Native950ArchaeologyState.storeCollections(f.p, new TreeMap<>());
        Native950ArchaeologyCollections.Collection c = Native950ArchaeologyCollections.byName("Zarosian I");
        int per = 0;
        f.give(c.artefacts[0], 1); per += Native950Archaeology.chronoteValue(c.artefacts[0]);
        check(Native950ArchaeologyCollections.handIn(f.p, c), "partial hand-in");
        check(f.amount(Native950ArchaeologyCollections.CHRONOTES) == per && f.amount(c.artefacts[0]) == 0, "per-artefact chronotes paid");
        check(!Native950ArchaeologyCollections.handIn(f.p, c), "nothing carried refuses");
        f.clear(); int rest = 0;
        for (int i = 1; i < c.artefacts.length; i++) { f.give(c.artefacts[i], 1); rest += Native950Archaeology.chronoteValue(c.artefacts[i]); }
        check(Native950ArchaeologyCollections.handIn(f.p, c), "completing hand-in");
        check(f.amount(Native950ArchaeologyCollections.CHRONOTES) == rest + c.bonus, "completion bonus " + c.bonus);
        check(f.amount(49604) == 1 && f.amount(50096) == 20, "first reward Seal of the Praefectus Praetorio + 20 pylon batteries");
        check(Native950ArchaeologyCollections.uniqueCompleted(f.p) == 1 && Native950ArchaeologyCollections.completions(f.p, "Zarosian I") == 1, "unique completions 1");
        f.clear(); for (int id : c.artefacts) f.give(id, 1);
        check(Native950ArchaeologyCollections.handIn(f.p, c) && f.amount(49604) == 0 && f.amount(50096) == 20, "repeat completion: recurring only");
        check(Native950ArchaeologyCollections.completions(f.p, "Zarosian I") == 2 && Native950ArchaeologyCollections.uniqueCompleted(f.p) == 1, "second completion counted, unique unchanged");
        // tetracompass pieces in order
        Native950ArchaeologyCollections.Collection rr = Native950ArchaeologyCollections.byName("Red Rum Relics I");
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.tetraNext = 0; Native950ArchaeologyState.store(f.p, s);
        int[] expect = {49952, 49953, 49954, 49955, 49952};
        for (int round = 0; round < 5; round++) {
            f.clear(); for (int id : rr.artefacts) f.give(id, 1);
            check(Native950ArchaeologyCollections.handIn(f.p, rr) && f.amount(expect[round]) == 1, "tetracompass piece order " + round);
        }
        // Eblis first reward: one of four Elder Troves
        Native950ArchaeologyCollections.Collection et = Native950ArchaeologyCollections.byName("Entertaining the Masses");
        f.clear(); for (int id : et.artefacts) f.give(id, 1);
        check(Native950ArchaeologyCollections.handIn(f.p, et), "Entertaining the Masses");
        int troves = f.amount(51793) + f.amount(51796) + f.amount(51799) + f.amount(51802);
        check(troves == 1, "exactly one of the four 1/4 Elder Troves");
    }

    static void qualifications(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120);
        Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        check(Native950ArchaeologyGuild.rank(f.p) == Native950ArchaeologyState.INTERN, "explicit completed-tutorial fixture is Intern");
        check(!Native950ArchaeologyGuild.advance(f.p), "no advance with counters at zero");
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.excavated = 25; s.restored = 24;
        s.mysteries = 1L << 15; Native950ArchaeologyState.store(f.p, s); // BIG8P2: Mystery Solver I (Eyes in Their Stars) is enforced now
        List<String> missing = Native950ArchaeologyGuild.missing(f.p, 2);
        check(missing.size() == 1 && missing.get(0).contains("24/25"), "Assistant still needs 25 restorations: " + missing);
        Native950ArchaeologyState.countRestored(f.p);
        check(Native950ArchaeologyGuild.advance(f.p) && Native950ArchaeologyGuild.rank(f.p) == Native950ArchaeologyState.ASSISTANT, "advance to Assistant");
        check(Native950ArchaeologyGuild.missing(f.p, 3).stream().anyMatch(l -> l.contains("Research")), "Associate needs 24 research hours");
        f.level(Skills.ARCHAEOLOGY, 39); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        s = Native950ArchaeologyState.progress(f.p); s.excavated = 25; s.restored = 25; Native950ArchaeologyState.store(f.p, s);
        check(Native950ArchaeologyGuild.missing(f.p, 2).contains("Archaeology level 40"), "level 40 gate");
        f.level(Skills.ARCHAEOLOGY, 120);
    }

    static void rank(Fixture f, int rank) { Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.qualification = rank; Native950ArchaeologyState.store(f.p, s); }

    static void shop(Fixture f) {
        f.clear(); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        f.give(Native950ArchaeologyCollections.CHRONOTES, 1_000_000);
        check(Native950ArchaeologyGuild.buy(f.p, 49946, 3, 2000, 1, false) && f.amount(49946) == 3 && f.amount(Native950ArchaeologyCollections.CHRONOTES) == 994_000, "3 material manuals for 6,000 chronotes");
        check(!Native950ArchaeologyGuild.buy(f.p, 49936, 1, 10000, 3, true), "outfit locked below Associate");
        int[] soil1 = null, matt1 = null, matt2 = null;
        for (int[] u : Native950ArchaeologyGuild.UNLOCKS) {
            if (u[0] == 0 && u[1] == 1) soil1 = u;
            if (u[0] == 2 && u[1] == 1) matt1 = u;
            if (u[0] == 2 && u[1] == 2) matt2 = u;
        }
        check(!Native950ArchaeologyGuild.unlock(f.p, soil1), "soil box upgrade needs Assistant");
        rank(f, Native950ArchaeologyState.ASSISTANT);
        check(Native950ArchaeologyGuild.unlock(f.p, soil1) && Native950ArchaeologyGuild.soilCapacity(f.p) == 100, "soil box 100");
        check(!Native950ArchaeologyGuild.unlock(f.p, matt2), "tier 2 before tier 1 refused");
        check(Native950ArchaeologyGuild.unlock(f.p, matt1) && Native950ArchaeologyGuild.precisionBonus(f.p) == 2, "mattock precision +2");
        rank(f, Native950ArchaeologyState.ASSOCIATE);
        check(Native950ArchaeologyGuild.unlock(f.p, matt2) && Native950ArchaeologyGuild.precisionBonus(f.p) == 4, "mattock precision +4");
        check(Native950ArchaeologyGuild.buy(f.p, 49936, 1, 10000, 3, true) && !Native950ArchaeologyGuild.buy(f.p, 49936, 1, 10000, 3, true), "unique outfit piece bought once");
        Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
    }

    static void soilBox(Fixture f) {
        f.clear(); Native950ArchaeologyState.storeSoil(f.p, new Native950ArchaeologyState.Soil()); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        f.give(Native950ArchaeologyItems.SOIL_BOX, 1); f.give(49516, 20);
        check(Native950ArchaeologyItems.fill(f.p) == 20 && f.amount(49516) == 0 && Native950ArchaeologyItems.stored(f.p, 49516) == 20, "soil moves into the box");
        f.give(49516, 20); Native950ArchaeologyItems.fill(f.p); f.give(49516, 20);
        check(Native950ArchaeologyItems.fill(f.p) == 10 && f.amount(49516) == 10 && Native950ArchaeologyItems.stored(f.p, 49516) == 50, "soil box holds 50 of a soil");
        check(Native950ArchaeologyItems.soilAvailable(f.p, 49516) == 60, "screening sees box + backpack");
        f.clear(); f.give(Native950ArchaeologyItems.SOIL_BOX, 1);
        check(Native950ArchaeologyItems.empty(f.p) == 27 && f.amount(49516) == 27 && Native950ArchaeologyItems.stored(f.p, 49516) == 23, "empty fills the backpack, keeps the rest");
        Native950ArchaeologyState.storeSoil(f.p, new Native950ArchaeologyState.Soil());
        f.clear(); f.give(Native950ArchaeologyItems.SOIL_BOX, 1); f.give(49516, 5); Native950ArchaeologyItems.fill(f.p);
        WorldObject bench = f.station(115421); f.level(Skills.ARCHAEOLOGY, 120);
        Native950ArchaeologyData.Soil soil = null; for (Native950ArchaeologyData.Soil s : Native950ArchaeologyData.soils()) if (s.item == 49516) soil = s;
        check(Native950Archaeology.startScreening(f.p, bench, soil, 5), "screening from the soil box starts");
        f.run(20);
        check(Native950ArchaeologyItems.stored(f.p, 49516) == 0, "five soils screened out of the box in 20 ticks");
    }

    static void buffsAndBoosts(Fixture f) {
        f.clear(); Native950ArchaeologyState.storeSoil(f.p, new Native950ArchaeologyState.Soil());
        check(Native950ArchaeologyBoosts.successChance(f.p, 0) == 2100 && Native950ArchaeologyBoosts.soilChance(f.p) == 1400, "base success 21% / soil 14%");
        check(Math.abs(Native950ArchaeologyBoosts.precision(f.p, 5, false) - 5) < 1e-9, "bronze precision 5");
        f.give(49946, 5); f.give(49947, 1); f.give(49948, 1); f.give(49949, 1);
        for (int i = 0; i < 3; i++) check(Native950ArchaeologyItems.consume(f.p, 0, 49946, 0), "read manual " + i);
        check(Native950ArchaeologyItems.buffRemaining(f.p, 0) > 3_590_000L && Native950ArchaeologyItems.buffRemaining(f.p, 0) <= 3_600_000L, "three manuals stack to 60 minutes");
        Native950ArchaeologyState.Soil capped = Native950ArchaeologyState.soil(f.p); capped.buffMs[0] = 3_000_000L; Native950ArchaeologyState.storeSoil(f.p, capped);
        check(Native950ArchaeologyItems.consume(f.p, 0, 49946, 0) && Native950ArchaeologyItems.buffRemaining(f.p, 0) <= 3_600_000L && Native950ArchaeologyItems.buffRemaining(f.p, 0) > 3_590_000L, "a fourth only tops the timer up to 60 minutes");
        capped = Native950ArchaeologyState.soil(f.p); capped.buffMs[0] = 3_600_000L; Native950ArchaeologyState.storeSoil(f.p, capped);
        check(!Native950ArchaeologyItems.consume(f.p, 0, 49946, 0) && f.amount(49946) == 1, "at the one-hour maximum a manual is refused");
        Native950ArchaeologyItems.consume(f.p, 0, 49947, 1); Native950ArchaeologyItems.consume(f.p, 0, 49948, 2); Native950ArchaeologyItems.consume(f.p, 0, 49949, 3);
        check(Native950ArchaeologyBoosts.successChance(f.p, 0) == 2310, "manual x1.1 success (2310)");
        check(Math.abs(Native950ArchaeologyBoosts.precision(f.p, 5, false) - 6.0) < 1e-9, "monocle +20% precision");
        check(Native950ArchaeologyBoosts.soilChance(f.p) == 1540, "tarpaulin soil 15.4%");
        check(Math.abs(Native950ArchaeologyBoosts.xpMultiplier(f.p, true, 0) - 1.5) < 1e-9 && Math.abs(Native950ArchaeologyBoosts.xpMultiplier(f.p, false, 0) - 1.0) < 1e-9, "tea +50% at hotspots only");
        check(Math.abs(Native950ArchaeologyBoosts.xpMultiplier(f.p, true, 40) - 1.7) < 1e-9 && Math.abs(Native950ArchaeologyBoosts.xpMultiplier(f.p, true, 1) - 1.6) < 1e-9, "sprite focus +10%/+20%");
        Native950ArchaeologyState.storeSoil(f.p, new Native950ArchaeologyState.Soil());
        // outfit: 1/2/3/4/6%, master full set 7% success/precision and 30-minute buffs
        f.wear(Native950ArchaeologyBoosts.OUTFIT);
        check(Math.abs(Native950ArchaeologyBoosts.outfitXp(f.p) - 0.06) < 1e-9 && !Native950ArchaeologyBoosts.fullMaster(f.p), "archaeologist's outfit 6%");
        f.wear(Native950ArchaeologyBoosts.MASTER);
        check(Native950ArchaeologyBoosts.fullMaster(f.p) && Native950ArchaeologyBoosts.successChance(f.p, 0) == 2247 && Math.abs(Native950ArchaeologyBoosts.precision(f.p, 100, false) - 107) < 1e-9, "master outfit 7%");
        check(Native950ArchaeologyBoosts.restoreTicks(f.p) == 8 && Native950ArchaeologyBoosts.screenTicks(f.p) == 2 && Native950ArchaeologyBoosts.buffDuration(f.p) == 1_800_000L, "master: 8-tick restore, 2-tick screen, 30-minute buffs");
        f.unwear();
        check(Native950ArchaeologyBoosts.restoreTicks(f.p) == 10 && Native950ArchaeologyBoosts.screenTicks(f.p) == 3, "base: 10-tick restore, 3-tick screen");
        f.level(Skills.ARCHAEOLOGY, 42); check(Native950ArchaeologyBoosts.focusMultiplier(f.p) == 2, "x2 below 43");
        f.level(Skills.ARCHAEOLOGY, 101); check(Native950ArchaeologyBoosts.focusMultiplier(f.p) == 5, "x5 at 101");
        f.level(Skills.ARCHAEOLOGY, 120);
    }

    static void restoreSpeed(Fixture f) {
        f.clear(); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        WorldObject bench = f.station(115421);
        Native950Production.Recipe r = null;
        for (Native950Production.Recipe x : Native950Archaeology.recipes()) if (x.produced()[0].getId() == 49922) r = x;
        int[] stored = new int[64];
        for (Item i : r.consumed()) { int slot = Native950Archaeology.materialSlot(i.getId()); if (slot >= 0) stored[slot] += i.getAmount() * 2; else f.give(i.getId(), i.getAmount() * 2); }
        Native950Archaeology.restoreMaterials(f.p, stored);
        double xp = f.xp(Skills.ARCHAEOLOGY);
        check(Native950Archaeology.startRestore(f.p, bench, r, 2), "restore two Venator daggers");
        int first = -1, second = -1;
        for (int t = 1; t <= 30 && second < 0; t++) { f.run(1); if (first < 0 && f.amount(49922) == 1) first = t; if (f.amount(49922) == 2) second = t; }
        check(first > 0 && second - first == 10, "restorations 10 ticks (6 s) apart: " + first + " -> " + second);
        check(Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 2 * r.xp) < 0.01, "exact restoration XP");
        check(Native950ArchaeologyState.progress(f.p).restored == 2, "The Restorer counter");
    }

    static void relics(Fixture f) {
        f.clear(); Native950ArchaeologyState.storeRelics(f.p, new Native950ArchaeologyState.Relics()); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        f.level(Skills.ARCHAEOLOGY, 110);
        check(Native950ArchaeologyRelics.energyLimit(f.p) == 150, "monolith energy 150 after the tutorial");
        f.give(49588, 1); f.give(50701, 1); f.give(Native950ArchaeologyCollections.CHRONOTES, 100_000);
        check(Native950ArchaeologyRelics.offer(f.p) == 2 && f.amount(49588) == 0, "offer Mortal Cup and Soma");
        check(Native950ArchaeologyRelics.unlocked(f.p, Native950ArchaeologyRelics.FONT_OF_LIFE) && Native950ArchaeologyRelics.unlocked(f.p, Native950ArchaeologyRelics.FLOW_STATE), "powers unlocked");
        check(!Native950ArchaeologyRelics.harness(f.p, Native950ArchaeologyRelics.FLOW_STATE), "Flow State (200) over the 150 limit");
        check(Native950ArchaeologyRelics.harness(f.p, Native950ArchaeologyRelics.FONT_OF_LIFE) && f.amount(Native950ArchaeologyCollections.CHRONOTES) == 99_000, "Font of Life costs 1,000 chronotes");
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.researchEarly = 1 | 2; Native950ArchaeologyState.store(f.p, s);
        check(Native950ArchaeologyRelics.energyLimit(f.p) == 400, "Existence + Architecture: 400");
        check(Native950ArchaeologyRelics.harness(f.p, Native950ArchaeologyRelics.FLOW_STATE) && Native950ArchaeologyBoosts.flowState(f.p), "Flow State harnessed");
        check(Native950ArchaeologyBoosts.soilChance(f.p) == 0 && Math.abs(Native950ArchaeologyBoosts.precision(f.p, 10, false) - 12) < 1e-9, "Flow State: +20% precision, no soil");
        check(Native950ArchaeologyRelics.switchCost(f.p, 1) == 0 && Native950ArchaeologyRelics.activate(f.p, 1) && !Native950ArchaeologyBoosts.flowState(f.p), "switch to empty loadout 2");
        check(Native950ArchaeologyRelics.switchCost(f.p, 0) == (1000 + 4000) * 80 / 100, "switch back costs 80%");
        check(!Native950ArchaeologyRelics.activate(f.p, 2), "third loadout needs the shop unlock");
        // Inspire Effort (Skills native path), Endurance, Pouch Protector
        check(Native950ArchaeologyRelics.activate(f.p, 0), "back to loadout 1");
        Native950ArchaeologyRelics.unharness(f.p, Native950ArchaeologyRelics.FLOW_STATE); Native950ArchaeologyRelics.unharness(f.p, Native950ArchaeologyRelics.FONT_OF_LIFE);
        s = Native950ArchaeologyState.progress(f.p); s.researchEarly = 7; Native950ArchaeologyState.store(f.p, s);
        f.give(49606, 1); f.give(49591, 1); f.give(49593, 1); Native950ArchaeologyRelics.offer(f.p);
        check(Native950ArchaeologyRelics.harness(f.p, Native950ArchaeologyRelics.INSPIRE_EFFORT) && Native950ArchaeologyRelics.harness(f.p, Native950ArchaeologyRelics.ENDURANCE)
                && Native950ArchaeologyRelics.harness(f.p, Native950ArchaeologyRelics.POUCH_PROTECTOR), "harness Inspire Effort + Endurance + Pouch Protector (450/500)");
        double before = f.xp(Skills.MINING); f.p.getSkills().addXp(Skills.MINING, 100);
        double beforeAtk = f.xp(Skills.ATTACK); f.p.getSkills().addXp(Skills.ATTACK, 100);
        check(Math.abs(f.xp(Skills.MINING) - before - 102) < 0.001 && Math.abs(f.xp(Skills.ATTACK) - beforeAtk - 100) < 0.001, "Inspire Effort: +2% gathering XP only");
        check(Native950ArchaeologyRelics.endurance(f.p) && Native950ArchaeologyRelics.pouchProtector(f.p), "Endurance and Pouch Protector active");
        f.p.setRunEnergy(50); for (int i = 0; i < 50; i++) f.p.drainRunEnergy();
        check(f.p.getRunEnergy() == 50, "Endurance: no run energy drain");
        f.level(Skills.ARCHAEOLOGY, 120);
        check(Native950ArchaeologyRelics.energyLimit(f.p) == 650, "650 with every upgrade and Mysterious City at 120 (mystery waived)");
        Native950ArchaeologyState.storeRelics(f.p, new Native950ArchaeologyState.Relics());
    }

    static void research(Fixture f) {
        f.clear(); Native950ArchaeologyState.storeField(f.p, new Native950ArchaeologyState.Field()); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        f.level(Skills.ARCHAEOLOGY, 40); f.give(Native950ArchaeologyCollections.CHRONOTES, 10_000);
        check(!Native950ArchaeologyResearch.startGeneral(f.p, 0, 1), "research needs Assistant");
        rank(f, Native950ArchaeologyState.ASSISTANT);
        check(Native950ArchaeologyResearch.startGeneral(f.p, 0, 2) && f.amount(Native950ArchaeologyCollections.CHRONOTES) == 10_000 - 400, "Kharid-et 2 hours costs 400");
        check(!Native950ArchaeologyResearch.collect(f.p), "not back yet");
        Native950ArchaeologyState.Field fl = Native950ArchaeologyState.field(f.p); fl.researchEnd = System.currentTimeMillis() - 1; Native950ArchaeologyState.storeField(f.p, fl);
        double xp = f.xp(Skills.ARCHAEOLOGY);
        check(Native950ArchaeologyResearch.collect(f.p) && Math.abs(f.xp(Skills.ARCHAEOLOGY) - xp - 400) < 0.01, "2 hours at 200 XP/h");
        check(Native950ArchaeologyState.progress(f.p).researchMinutes == 120, "The Researcher: 2 hours");
        check(Native950ArchaeologyResearch.startSpecial(f.p, 0) && Native950ArchaeologyRelics.energyLimit(f.p) == 250, "Mysterious Monolith: Existence completes at once (+100)");
        f.level(Skills.ARCHAEOLOGY, 120);
    }

    static void timeSprites(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120);
        WorldObject a = f.station(116393), b = f.station(116393), c = f.station(116393);
        f.beside(a);
        Native950ArchaeologyTimeSprites.State s = Native950ArchaeologyTimeSprites.state(f.p);
        s.focus = 0; s.lastAttempt = 0;
        Native950ArchaeologyTimeSprites.attempt(f.p, a);
        check(Native950ArchaeologyTimeSprites.spots(f.p, 116393).size() >= 3, "sprite sees the spot group");
        for (int i = 0; i < 5; i++) {
            s.hotspot = a.getId(); s.x = a.getX(); s.y = a.getY(); s.plane = a.getPlane(); s.lastAttempt = System.currentTimeMillis();
            int before = s.focus; Native950ArchaeologyTimeSprites.attempt(f.p, a);
            check(s.focus == before + 2, "+2% focus at the inhabited spot");
        }
        s.hotspot = b.getId(); s.x = b.getX(); s.y = b.getY(); s.lastAttempt = System.currentTimeMillis();
        int before = s.focus; Native950ArchaeologyTimeSprites.attempt(f.p, a);
        check(s.focus == before - 2 || s.focus == before + 2, "uninhabited spot -2% (unless the sprite came here)");
        s.hotspot = a.getId(); s.x = a.getX(); s.y = a.getY(); s.focus = 98; s.lastAttempt = System.currentTimeMillis();
        check(Native950ArchaeologyTimeSprites.attempt(f.p, a) == 5 && s.focus == 60, "100% focus: x5 at 120 and back to 60%");
        s.focus = 50; s.lastAttempt = System.currentTimeMillis() - 4L * 600 * 11;
        s.hotspot = b.getId(); s.x = b.getX(); s.y = b.getY();
        Native950ArchaeologyTimeSprites.attempt(f.p, a);
        check(s.focus <= 50 - 10 - 2 + 0 || s.focus <= 42, "idle decay 1% per 4 ticks: " + s.focus);
        f.p.getTemporaryAttributtes().remove("native950.archaeology.sprite");
    }

    static void tetracompass(Fixture f) {
        f.clear(); Native950ArchaeologyState.storeField(f.p, new Native950ArchaeologyState.Field());
        f.give(Native950ArchaeologyTetracompass.UNPOWERED, 1);
        check(!Native950ArchaeologyTetracompass.power(f.p), "power refused away from the monolith");
        WorldObject monolith = f.station(Native950ArchaeologyRelics.MONOLITH);
        check(Native950ArchaeologyRelics.isMonolith(monolith) && Native950Archaeology.accepts(monolith, 1) && Native950Archaeology.accepts(monolith, 2), "monolith options routed");
        check(Native950ArchaeologyTetracompass.power(f.p), "power action at the monolith");
        f.run(10);
        check(f.amount(Native950ArchaeologyTetracompass.POWERED) == 1, "powered after ten ticks at the monolith");
        int[] t = Native950ArchaeologyTetracompass.target(f.p, false);
        check(t != null, "a dig target is drawn");
        boolean known = false; for (int[] l : Native950ArchaeologyTetracompass.locations()) known |= l[0] == t[0] && l[1] == t[1];
        check(known, "target is a wiki location");
        check(!Native950ArchaeologyTetracompass.atTarget(f.p), "not at the target");
        f.give(49554, 1); f.level(Skills.ARCHAEOLOGY, 120);
        check(!Native950ArchaeologyTetracompass.startDig(f.p), "dig refused away from the target");
        f.p.setLocation(new WorldTile(t[0], t[1], 0)); World.updateEntityRegion(f.p); f.p.loadMapRegions(); f.p.resetMasks();
        check(Native950ArchaeologyTetracompass.atTarget(f.p) && Native950ArchaeologyTetracompass.startDig(f.p), "dig at the target");
        f.run(70);
        check(f.amount(Native950ArchaeologyTetracompass.CASKET) == 1 && f.amount(Native950ArchaeologyTetracompass.POWERED) == 0, "ancient casket after ~60 ticks");
        f.clear(); f.give(Native950ArchaeologyTetracompass.CASKET, 1);
        List<Item> loot = Native950ArchaeologyTetracompass.open(f.p);
        check(loot != null && f.amount(Native950ArchaeologyTetracompass.CASKET) == 0, "casket opened");
        int tomes = 0, clues = 0; for (Item i : loot) { if (i.getId() == 49976) tomes += i.getAmount(); if (i.getId() == 42009 || i.getId() == 42010) clues += i.getAmount(); }
        check(tomes >= 1 && tomes <= 2 && clues == 1, "1-2 complete tomes and one sealed clue");
        for (int n = 0; n < 200; n++) {
            List<Item> l = Native950ArchaeologyTetracompass.loot(f.p); int arts = 0;
            for (Item i : l) { com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(i.getId()); if (d != null && d.name.endsWith("(damaged)")) arts += i.getAmount(); }
            check(arts >= 1 && arts <= 5, "3-5 artefact rolls (merged) " + arts);
        }
        f.p.setLocation(new WorldTile(3217, 3258, 0)); World.updateEntityRegion(f.p); f.p.loadMapRegions(); f.p.resetMasks();
    }

    static void storageCapacity(Fixture f) {
        f.clear(); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        int[] stock = new int[64]; int[] ids = Native950Archaeology.materialIds();
        for (int i = 2; i < 32; i++) stock[i] = 1;
        check(Native950ArchaeologyGuild.typesStored(stock) == 30 && Native950ArchaeologyGuild.capacityFull(f.p, stock, 40), "30 types fill the base container");
        check(!Native950ArchaeologyGuild.capacityFull(f.p, stock, 5) && !Native950ArchaeologyGuild.capacityFull(f.p, stock, 0), "existing type and tutorial slots still accepted");
        rank(f, Native950ArchaeologyState.ASSISTANT);
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.storageTier = 1; Native950ArchaeologyState.store(f.p, s);
        check(!Native950ArchaeologyGuild.capacityFull(f.p, stock, 40) && Native950ArchaeologyGuild.storageCapacity(f.p) == 35, "35 after the upgrade");
        Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        check(ids.length >= 45, "material table");
        // materials cart: noted and unnoted materials to storage, types beyond the capacity to the bank
        f.clear(); Native950Archaeology.restoreMaterials(f.p, new int[64]);
        int noted = Native950CacheItems.definition(ids[2]).certId;
        f.give(ids[2], 5); if (noted > 0) f.give(noted, 7);
        WorldObject cart = f.station(116292);
        check(Native950ArchaeologyCart.isCart(cart) && Native950Archaeology.accepts(cart, 1), "materials cart routed");
        check(Native950ArchaeologyCart.deposit(f.p) > 0 && Native950Archaeology.materials(f.p)[2] == 5 + (noted > 0 ? 7 : 0) && f.amount(ids[2]) == 0, "cart deposits noted and unnoted materials");
        Native950Archaeology.restoreMaterials(f.p, stock);
        int bankBefore = f.p.getBank().getNumberOf(ids[40]);
        f.give(ids[40], 3);
        check(Native950ArchaeologyCart.deposit(f.p) == 3 && Native950Archaeology.materials(f.p)[40] == 0 && f.p.getBank().getNumberOf(ids[40]) == bankBefore + 3, "a 31st type goes to the bank");
        Native950Archaeology.restoreMaterials(f.p, new int[64]);
    }

    static void npcRouting(Fixture f) {
        int[][] rows = {{26843, 5}, {17136, 5}, {26920, 5}, {26921, 5}, {26922, 5}, {7051, 5}, {1925, 5}, {22345, 5}, {2567, 5}, {26406, 5}, {27287, 5}, {5930, 5}, {4493, 5}, {4494, 5}};
        for (int[] r : rows) {
            NPC n = NPC.createNative950Diagnostic(r[0], new WorldTile(3217, 3260, 0));
            try { check(Native950ArchaeologyHooks.handlesNpc(n, r[1]), "collector " + r[0] + " routed"); check(Native950ArchaeologyHooks.handlesNpc(n, 1)==(r[0]==26843), "Velucia Talk to owns tutorial; other collector talk remains unclaimed " + r[0]); }
            finally { n.finish(); }
        }
        NPC reiniger = NPC.createNative950Diagnostic(26931, new WorldTile(3217, 3260, 0)), ezreal = NPC.createNative950Diagnostic(26937, new WorldTile(3217, 3260, 0));
        try {
            check(Native950ArchaeologyHooks.handlesNpc(reiniger, 3) && Native950ArchaeologyHooks.handlesNpc(ezreal, 3), "Check qualifications and Shop routed");
            check(Native950ArchaeologyGuild.shop(f.p).size() >= 6, "shop lists stock");
        } finally { reiniger.finish(); ezreal.finish(); }
        for (int id : new int[]{49538, 49946, 49947, 49948, 49949, 49588, 49956, 49957, 49958}) {
            Native950ItemCatalog.Entry e = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops().get(id);
            boolean any = false; for (int o = 1; o <= 5; o++) any |= e != null && Native950ArchaeologyHooks.handlesItem(id, e.option(o));
            check(any, "backpack option routed for " + id);
        }
    }

    static void moonrise(Fixture f) {
        f.clear(); f.level(Skills.ARCHAEOLOGY, 120); Native950ArchaeologyState.storeSoil(f.p, new Native950ArchaeologyState.Soil());
        Native950ArchaeologyData.Hotspot h = Native950ArchaeologyData.hotspot(137426);
        check(h != null && h.level == 52 && h.hitpoints == 7648 && h.successXp == 17.2 && h.failXp == 1.9 && h.artefactXp == 192 && h.soil == 61709, "Lunar wheel debris row");
        int moonrise = 0; for (Native950ArchaeologyData.Hotspot x : Native950ArchaeologyData.hotspots()) if ("Moonrise Dig Site".equals(x.digsite)) moonrise++;
        check(moonrise == 6 && Native950ArchaeologyData.hotspots().size() == 92, "six Moonrise hotspots, 92 in all");
        WorldObject wheel = f.station(137426);
        check(Native950Archaeology.isExcavation(wheel), "Lunar wheel debris is an excavation hotspot");
        f.give(49554, 1); double xp = f.xp(Skills.ARCHAEOLOGY);
        check(Native950Archaeology.start(f.p, wheel), "excavate Lunar wheel debris");
        f.run(80);
        int found = f.amount(61707) + f.amount(61701) + f.amount(61705) + f.amount(61709);
        check(found > 0 && f.xp(Skills.ARCHAEOLOGY) > xp, "Moonrise materials/soil and XP");
        f.p.getActionManager().forceStop();
        f.p.getTemporaryAttributtes().remove("native950.archaeology.sprite");
    }

    static void travel(Fixture f) {
        f.clear(); f.run(2);
        WorldTile moon = Native950ArchaeologyTravel.site("Moonrise Dig Site");
        check(moon != null && moon.getRegionId() == 14361, "Moonrise landing in the 950 map's Moonrise region");
        for (Object[] row : Native950ArchaeologyTravel.DIG_SITES) check(Native950ArchaeologyTravel.site((String) row[0]) != null, "dig site landing " + row[0]);
        check(Native950ArchaeologyTravel.handlesItem(49429, "Teleport") && Native950ArchaeologyTravel.handlesItem(49935, "Teleport"), "journal and teleport item routed");
        check(Native950ArchaeologyTravel.item(f.p, 49429), "journal teleport");
        f.run(2);
        check(Math.abs(f.p.getX() - 3336) <= 8 && Math.abs(f.p.getY() - 3378) <= 8, "journal lands at the Archaeology Campus: " + f.p.getX() + "," + f.p.getY());
        f.give(49935, 1);
        Native950ArchaeologyTeleportUi.Claim token=new Native950ArchaeologyTeleportUi.Claim(f.p,Native950ArchaeologyTeleportUi.TOKEN,f.p.getInventory().items.lookupSlot(49935));
        check(Native950ArchaeologyTeleportUi.travel(f.p,token,null,9)&&f.amount(49935)==0,"Accepted Moonrise teleport is single use");
        f.run(2);
        WorldTile arrival=Native950ArchaeologyDestinations.site("Moonrise Dig Site");check(Math.abs(f.p.getX()-arrival.getX())<=8&&Math.abs(f.p.getY()-arrival.getY())<=8,"arrived at the documented Moonrise entrance");
        f.p.setNextWorldTile(new WorldTile(3217, 3258, 0)); f.run(2); f.p.resetMasks();
    }

    static void workbench(Fixture f) {
        f.clear(); Native950ArchaeologyState.storeField(f.p, new Native950ArchaeologyState.Field()); Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
        f.level(Skills.ARCHAEOLOGY, 120);
        Native950Production.Recipe r = null;
        for (Native950Production.Recipe x : Native950Archaeology.recipes()) if (x.produced()[0].getId() == 49922) r = x;
        int dmg = -1; for (Item i : r.consumed()) if (Native950ArchaeologyWorkbench.isDamaged(i.getId())) dmg = i.getId();
        check(dmg > 0 && Native950ArchaeologyWorkbench.damaged().size() >= 200, "damaged artefact identities from the restoration rows: " + Native950ArchaeologyWorkbench.damaged().size());
        f.give(dmg, 3);
        check(Native950ArchaeologyWorkbench.store(f.p) == 0 && f.amount(dmg) == 3, "no storage before the upgrade");
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(f.p); s.workbenchTier = 1; Native950ArchaeologyState.store(f.p, s);
        check(Native950ArchaeologyWorkbench.capacity(f.p) == 125 && Native950ArchaeologyWorkbench.store(f.p) == 3 && f.amount(dmg) == 0 && Native950ArchaeologyWorkbench.stored(f.p, dmg) == 3, "three stored (125 kinds)");
        WorldObject bench = f.station(115421);
        int[] stored = new int[64];
        for (Item i : r.consumed()) { int slot = Native950Archaeology.materialSlot(i.getId()); if (slot >= 0) stored[slot] += i.getAmount(); }
        Native950Archaeology.restoreMaterials(f.p, stored);
        check(Native950Archaeology.visibleRecipes(f.p).contains(r), "stored artefacts appear in the restoration menu");
        check(Native950Archaeology.startRestore(f.p, bench, r, 1), "restore from storage");
        f.run(14);
        check(f.amount(49922) == 1 && Native950ArchaeologyWorkbench.stored(f.p, dmg) == 2, "restored straight from the workbench");
        check(Native950ArchaeologyWorkbench.withdraw(f.p, dmg, 5) == 2 && f.amount(dmg) == 2 && Native950ArchaeologyWorkbench.stored(f.p, dmg) == 0, "withdraw");
        Native950ArchaeologyState.store(f.p, new Native950ArchaeologyState.Progress()); Native950ArchaeologyQualificationsAcceptance.intern(f.p);
    }

    static void save(Fixture f) {
        f.clear();
        Native950ArchaeologyState.Progress s = new Native950ArchaeologyState.Progress();
        s.qualification = 4; s.excavated = 777; s.restored = 555; s.researchMinutes = 4321; s.soilTier = 2; s.storageTier = 3; s.mattockTier = 4; s.researchEarly = 5;
        Native950ArchaeologyState.store(f.p, s);
        Map<Integer, Native950ArchaeologyState.CollectionRow> c = new TreeMap<>(); Native950ArchaeologyState.CollectionRow row = new Native950ArchaeologyState.CollectionRow(); row.mask = 5; row.completions = 3; c.put(2677, row);
        Native950ArchaeologyState.storeCollections(f.p, c);
        Native950ArchaeologyState.Soil soil = new Native950ArchaeologyState.Soil(); soil.box.put(49516, 42); soil.buffMs[3] = 600_000; Native950ArchaeologyState.storeSoil(f.p, soil);
        Native950ArchaeologyState.Relics r = new Native950ArchaeologyState.Relics(); r.unlocked = 0x100001L; r.loadouts[1][2] = 20; r.active = 1; Native950ArchaeologyState.storeRelics(f.p, r);
        Native950ArchaeologyState.Field fl = new Native950ArchaeologyState.Field(); fl.researchSite = 3; fl.researchHours = 8; fl.researchEnd = 123456789L; fl.tetraX = 2935; fl.tetraY = 3489; fl.bench.put(49921, 7); Native950ArchaeologyState.storeField(f.p, fl);
        byte[] bytes;
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Native950FeatureState.capture(f.p).encode(new DataOutputStream(out)); bytes = out.toByteArray();
            Native950FeatureState.EMPTY.commit(f.p);
            check(Native950ArchaeologyState.progress(f.p).qualification == 0 && Native950ArchaeologyState.collections(f.p).isEmpty(), "absent saved progress starts unqualified");
            Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes))).restore(f.p);
        } catch (IOException e) { throw new AssertionError(e); }
        Native950ArchaeologyState.Progress back = Native950ArchaeologyState.progress(f.p);
        check(back.qualification == 4 && back.excavated == 777 && back.restored == 555 && back.researchMinutes == 4321 && back.soilTier == 2 && back.storageTier == 3 && back.mattockTier == 4 && back.researchEarly == 5, "tag 80 round trip");
        Native950ArchaeologyState.CollectionRow cr = Native950ArchaeologyState.collections(f.p).get(2677);
        check(cr != null && cr.mask == 5 && cr.completions == 3, "tag 81 round trip");
        Native950ArchaeologyState.Soil sb = Native950ArchaeologyState.soil(f.p);
        check(sb.box.get(49516) == 42 && sb.buffMs[3] > 590_000, "tag 82 round trip");
        Native950ArchaeologyState.Relics rb = Native950ArchaeologyState.relics(f.p);
        check(rb.unlocked == 0x100001L && rb.loadouts[1][2] == 20 && rb.active == 1, "tag 83 round trip");
        Native950ArchaeologyState.Field fb = Native950ArchaeologyState.field(f.p);
        check(fb.researchSite == 3 && fb.researchHours == 8 && fb.researchEnd == 123456789L && fb.tetraX == 2935 && fb.tetraY == 3489 && fb.bench.get(49921) == 7, "tag 84 round trip");
        Native950FeatureState.put(f.p, 81, new byte[]{9, 9, 9});
        check(Native950ArchaeologyState.collections(f.p).isEmpty(), "corrupt tag 81 decodes to defaults");
    }

    // ------------------------------------------------------------------ fixture
    static final class Fixture implements AutoCloseable {
        final int[] in = {9, 5, 0, 3}, out = {59, 55, 50, 53};
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(in), new Native950Isaac(out), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p; final List<WorldObject> objects = new ArrayList<>();
        Fixture() {
            p = Player.createNative950("arch-wiki", new WorldTile(3217, 3258, 0), channel); p.setActive(true); Native950World.installVarpSink(p);
            World.addNative950Player(p, 1); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
            Map<Integer, Native950ItemCatalog.Entry> entries = new HashMap<>();
            for (Native950ItemCatalog.Entry e : Native950Archaeology.itemEntries()) entries.put(e.id, e);
            Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>(entries.values()), id -> Native950CacheItems.entry(id))));
            clear(); p.resetMasks(); drain();
        }
        WorldObject station(int id) {
            for (int y = 3255; y < 3290; y++) for (int x = 3205; x < 3250; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0); boolean clear = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                if (!clear) continue; World.spawnObject(o); objects.add(o); beside(o); return o;
            }
            throw new AssertionError("Cannot place " + id);
        }
        void beside(WorldObject o) {
            p.resetWalkSteps();
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                if (dx >= 0 && dx < o.getDefinitions().sizeX && dy >= 0 && dy < o.getDefinitions().sizeY) continue;
                if (!World.isFloorFree(0, o.getX() + dx, o.getY() + dy, 1)) continue;
                p.setLocation(new WorldTile(o.getX() + dx, o.getY() + dy, 0)); World.updateEntityRegion(p); p.resetMasks(); if (Native950Mining.current(o) && Native950Mining.inReach(p, o)) return;
            }
            throw new AssertionError("Station adjacency " + o.getId());
        }
        void level(int skill, int n) { p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, n)); p.getSkills().setLevelWithoutRefresh(skill, n); }
        double xp(int skill) { return p.getSkills().getXp(skill); }
        void clear() { p.getActionManager().forceStop(); p.resetWalkSteps(); p.resetMasks(); for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null); }
        int amount(int id) { return p.getInventory().items.getNumberOf(id); }
        void give(int id, int n) { require(Native950Skilling.giveItem(p, id, n), "Cannot provide " + id + "x" + n); }
        void wear(int[] outfit) {
            int[] slots = {com.rs.game.player.Equipment.SLOT_HAT, com.rs.game.player.Equipment.SLOT_CHEST, com.rs.game.player.Equipment.SLOT_LEGS, com.rs.game.player.Equipment.SLOT_HANDS, com.rs.game.player.Equipment.SLOT_FEET};
            for (int i = 0; i < 5; i++) p.getEquipment().getItems().set(slots[i], new Item(outfit[i], 1));
        }
        void unwear() { for (int i = 0; i < p.getEquipment().getItems().getSize(); i++) p.getEquipment().getItems().set(i, null); }
        void run(int n) { for (int i = 0; i < n; i++) { p.processEntity(); p.processEntityUpdate(); channel.write(Native950Packets.tickEnd()); drain(); p.resetMasks(); } }
        void drain() { channel.flush(); channel.runPendingTasks(); Object m; while ((m = channel.readOutbound()) != null) ReferenceCountUtil.release(m); }
        public void close() { p.getActionManager().forceStop(); for (WorldObject o : objects) World.removeObject(o); Native950Skilling.detach(p); World.removeNative950Player(p); channel.finishAndReleaseAll(); }
    }
    static void check(boolean ok, String message) { checks++; if (!ok) throw new AssertionError(message); }
    static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
