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
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.*;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/**
 * Round-6 {@code skillingfix} acceptance: actual 950 cache, real {@code Native950Session}s with disposable
 * saves, encrypted client inputs, real combat ticks and independently decoded output frames.
 *
 * <p>Modes (second argument; default {@code all}): {@code portent}, {@code defence}, {@code boost},
 * {@code pets}, {@code mining}, {@code fishing}, {@code compost}. Every mode drives its route with the
 * same calls on 029136b and on this branch; new round-6 owners are reached reflectively so the program
 * compiles against the baseline and fails there at the first player-facing assertion.
 */
public final class Native950SkillingfixAcceptance {
    private static int checks, inputs, frames;
    private static void require(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) throw new IllegalArgumentException("Usage: Native950SkillingfixAcceptance <950-cache> [mode]");
        String mode = args.length > 1 ? args[1] : "all";
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0])); Native950LifeSigns.verify();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init(); com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(() -> {
            invokeIfPresent("com.rs.game.player.client.Native950SkillingfixPins", "verifyCacheBindings");
            Path directory = Files.createTempDirectory("950-skillingfix-acceptance-");
            if (mode.equals("all") || mode.equals("portent")) portents(directory);
            if (mode.equals("all") || mode.equals("defence")) defenceCape(directory, true);
            if (mode.equals("defence-life")) defenceCape(directory, false);
            if (mode.equals("all") || mode.equals("boost")) boost(directory);
            if (mode.equals("all") || mode.equals("pets")) pets(true);
            if (mode.equals("pets-fire")) pets(false);
            if (mode.equals("all") || mode.equals("mining")) miningCape();
            if (mode.equals("all") || mode.equals("fishing")) fishingCape();
            if (mode.equals("all") || mode.equals("compost")) dragonManure();
            return null;
        }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS skillingfix (" + mode + "): " + checks + " checks; " + inputs + " encrypted inputs; " + frames
                + " independently decoded frames; actual cache, real sessions/combat ticks and disposable full-save relogin");
        System.out.println("LIMIT: no client rendering. The worn Boost/Check cooldown ops need the client to honour the re-armed "
                + "1462:31 slot-1 events; portent and Defence cape heals publish life points and the hit bar, not a heal splat.");
    }

    // ------------------------------------------------------------------ portents of restoration

    private static void portents(Path directory) throws Exception {
        try (SessionFixture f = new SessionFixture("sf-portent", directory)) {
            Player p = f.player;
            level(p, Skills.DIVINATION, 1);
            // Constitution 9 is below portent I's "Requires level 10 Constitution": never consumed.
            level(p, Skills.HITPOINTS, 9);
            p.getInventory().items.set(0, new Item(29239, 1)); f.session.tickInput(); f.drain();
            int hit = f.creatureHit(47);
            require(hit > 0, "creature landed no damage");
            require(p.getInventory().getItem(0) != null && p.getInventory().getItem(0).getId() == 29239,
                    "Constitution 9 consumed a portent of restoration I (wiki: requires level 10)");
            require(p.getHitpoints() == 47 - hit, "a gated portent changed life points: " + p.getHitpoints());

            // Constitution 10, max 1,000 LP: a hit that leaves the player below 500 LP heals 150 LP (15 engine), not 1,500.
            level(p, Skills.HITPOINTS, 10);
            p.getInventory().items.set(0, new Item(29259, 1)); p.getInventory().items.set(1, new Item(29239, 1));
            f.session.tickInput(); f.tickMove(); resetPortentDelay(p); f.clearOutput();
            long activatedFrom = com.rs.utils.Utils.currentTimeMillis();
            hit = f.creatureHit(52);
            int after = 52 - hit;
            require(hit > 0 && after * 2 < p.getMaxHitpoints(), "the hit did not cross 50% (hit=" + hit + ")");
            require(p.getHitpoints() == after + 15, "portent of restoration I must heal 150 LP (15 engine) after the hit: hp="
                    + p.getHitpoints() + " expected " + (after + 15) + " (baseline leaves " + after + "; the round-5 table would heal 150 engine = 1,500 LP)");
            require(p.getInventory().getItem(1) == null, "the portent of restoration I was not consumed");
            require(p.getInventory().getItem(0) != null && p.getInventory().getItem(0).getId() == 29259,
                    "Divination 1 consumed an attuned portent I (attuned recipe needs Divination 5)");
            require(f.message("heals you for 150 life points"), "no heal message in life points");
            f.clearOutput(); f.tickMove();
            require(f.count(Native950Protocol.ServerPacket.UPDATE_INV_PARTIAL) + f.count(Native950Protocol.ServerPacket.UPDATE_INV_FULL) > 0,
                    "the consumed portent never reached the client backpack");

            // r6 verify: wiki "Portent": "Once a portent activates there is a 12 second cooldown before an additional
            // portent may activate". The activation must start that cooldown (the first build started one second).
            require(portentDelay(p) >= activatedFrom + 12000, "a portent activation did not start the wiki 12-second cooldown (delay ends "
                    + (portentDelay(p) - activatedFrom) + " ms after the hit)");
            // Inside the cooldown, a fresh hit that crosses 50% (5.2 -> below 5.0 of 10) consumes nothing.
            p.getInventory().items.set(1, new Item(29239, 1)); f.session.tickInput(); f.drain();
            int before = 52; hit = f.creatureHit(before);
            require(hit > 0 && (before - hit) * 2 < p.getMaxHitpoints() && p.getInventory().getItem(1) != null && p.getHitpoints() == before - hit,
                    "portent fired again inside its 12-second cooldown (hit=" + hit + ", hp=" + p.getHitpoints() + ")");
            // r6 verify: "the second one won't take effect until the player first exceeds 50% health and then falls
            // below it again": with the cooldown over, a hit that starts below 50% consumes nothing.
            resetPortentDelay(p);
            before = 45; hit = f.creatureHit(before);
            require(hit > 0 && p.getInventory().getItem(1) != null && p.getHitpoints() == before - hit,
                    "a hit that started below 50% activated a portent (wiki: only falling below 50% does; hp=" + p.getHitpoints() + ")");

            // Divination 5 unlocks the attuned portent, which heals 200 LP and goes first.
            level(p, Skills.DIVINATION, 5); resetPortentDelay(p);
            before = 52; hit = f.creatureHit(before);
            require(p.getHitpoints() == before - hit + 20 && p.getInventory().getItem(0) == null && p.getInventory().getItem(1) != null,
                    "attuned portent I did not heal 200 LP first: hp=" + p.getHitpoints());

            System.out.println("PASS portents: Constitution gate, 150 LP after a hit below 50% through Native950MeleeCombat.damage, attuned priority and Divination gate, 12-second cooldown, no activation from a hit that starts below 50%, backpack update frame");
        }
    }

    // ------------------------------------------------------------------ Defence cape

    /** {@code full=false} (mode defence-life) runs only Wear and the lethal hit, so the baseline shows the resurrection gap itself. */
    private static void defenceCape(Path directory, boolean full) throws Exception {
        long deadline;
        try (SessionFixture f = new SessionFixture("sf-defence", directory)) {
            Player p = f.player;
            level(p, Skills.DEFENCE, 99); level(p, Skills.HITPOINTS, 10);
            p.getInventory().items.set(0, new Item(9753, 1)); f.session.tickInput(); f.drain();
            f.click(1473, 5, 0, 9753, 2);
            require(p.getEquipment().getCapeId() == 9753, "encrypted Wear did not equip the Defence cape");
            if (full) {
            require(f.events(Equipment.SLOT_CAPE, 1026 | (1 << 4) | (1 << 3)), "worn Defence cape did not arm ops 3 (Check cooldown) and 4 (Boost) on 1462:31 slot 1");
            f.click(1462, 31, Equipment.SLOT_CAPE, 9753, 3);
            require(f.message("signs and portents of life are ready"), "worn Defence cape Check cooldown did not answer");
            p.getInventory().items.set(0, new Item(9754, 1)); f.session.tickInput(); f.drain();
            f.click(1473, 5, 0, 9754, 3);
            require(f.message("signs and portents of life are ready"), "backpack Defence cape (t) Check cooldown did not answer");
            }

            Native950DeathLedger.acknowledge(p); p.setCreationDate(com.rs.utils.Utils.currentTimeMillis() - 200L * 3600000);
            long before = com.rs.utils.Utils.currentTimeMillis();
            f.creatureHit(1);
            require(!p.isDead() && p.getHitpoints() == Math.max(1, p.getMaxHitpoints() / 4),
                    "the Defence cape did not return the player to life at 25% (hp=" + p.getHitpoints() + ", dead=" + p.isDead() + ")");
            require(p.getEquipment().getCapeId() == 9753, "the Defence cape was destroyed; the wiki says it is not");
            require(f.message("returns you to life"), "no Defence cape resurrection message");
            deadline = Native950LifeSigns.decode(Native950FeatureState.stored(p).get(Native950LifeSigns.TAG));
            require(deadline >= before + Native950LifeSigns.COOLDOWN_MILLIS, "the shared one-hour life cooldown was not started");
            if (!full) { System.out.println("PASS Defence cape life perk (defence-life)"); return; }
            f.click(1462, 31, Equipment.SLOT_CAPE, 9753, 3);
            require(f.message("will be ready in"), "worn Check cooldown does not report the running shared timer");
            f.click(1462, 31, Equipment.SLOT_CAPE, 9753, 4);
            require(p.getSkills().getLevel(Skills.DEFENCE) == 100, "Defence cape Boost did not raise Defence to 100");
        }
        Native950Save saved = new Native950SaveStore(directory).load("sf-defence");
        require(saved != null && Native950LifeSigns.decode(saved.skillProgress().features().get(Native950LifeSigns.TAG)) == deadline,
                "the Defence cape cooldown was not persisted in the full save");
        require(saved.equipmentIds()[Equipment.SLOT_CAPE] == 9753, "the Defence cape did not survive the save");
        try (SessionFixture f = new SessionFixture("sf-defence", directory)) {
            Player p = f.player;
            require(p.getEquipment().getCapeId() == 9753 && Native950LifeSigns.decode(Native950FeatureState.stored(p).get(Native950LifeSigns.TAG)) == deadline,
                    "relogin lost the worn cape or the cooldown");
            require(f.events(Equipment.SLOT_CAPE, 1026 | (1 << 4) | (1 << 3)), "login did not re-arm the worn cape ops after the equipment bootstrap");
            Native950DeathLedger.acknowledge(p); p.setCreationDate(com.rs.utils.Utils.currentTimeMillis() - 200L * 3600000);
            f.creatureHit(1);
            require(p.isDead(), "a second lethal hit inside the shared cooldown did not follow normal death");
        }
        System.out.println("PASS Defence cape: encrypted Wear, worn and backpack Check cooldown, non-consumed 25% resurrection on the tag-16 cooldown, save/relogin, cooldown refusal");
    }

    // ------------------------------------------------------------------ skillcape Boost

    private static void boost(Path directory) throws Exception {
        try (SessionFixture f = new SessionFixture("sf-boost", directory)) {
            Player p = f.player;
            for (int skill : new int[]{Skills.MINING, Skills.MAGIC, Skills.DIVINATION, Skills.PRAYER}) level(p, skill, 99);
            p.getInventory().items.set(0, new Item(9792, 1)); f.session.tickInput(); f.drain();
            f.click(1473, 5, 0, 9792, 2);
            require(p.getEquipment().getCapeId() == 9792, "encrypted Wear did not equip the Mining cape");
            boolean armed = f.events(Equipment.SLOT_CAPE, 1026 | (1 << 4));
            f.click(1462, 31, Equipment.SLOT_CAPE, 9792, 4);
            require(p.getSkills().getLevel(Skills.MINING) == 100, "worn op 4 (Boost) did not raise Mining 99 -> 100: " + p.getSkills().getLevel(Skills.MINING));
            require(f.count(Native950Protocol.ServerPacket.UPDATE_STAT) > 0, "the boosted level was not published");
            require(armed, "wearing the Mining cape did not arm its Boost op 4 on 1462:31 slot 1 (events 1026|16)");
            f.click(1462, 31, Equipment.SLOT_CAPE, 9792, 4);
            require(p.getSkills().getLevel(Skills.MINING) == 100 && f.message("already boosted"), "a second Boost stacked or was silent");

            p.getInventory().items.set(1, new Item(9762, 1)); f.session.tickInput(); f.drain();
            f.click(1473, 5, 1, 9762, 2);
            require(p.getEquipment().getCapeId() == 9762, "encrypted Wear did not swap to the Magic cape");
            require(f.events(Equipment.SLOT_CAPE, 1026 | (1 << 6) | (1 << 3) | (1 << 4) | (1 << 5)), "the Magic cape's Boost (param 1211, op 6) was not armed"); // SKILLS11P2 magic: + spellbook ops 3-5 (params 529-531, wiki Magic cape perk)
            f.click(1462, 31, Equipment.SLOT_CAPE, 9762, 4);
            require(p.getSkills().getLevel(Skills.MAGIC) == 99, "Magic cape op 4 is Ancient spellbook, never Boost");
            f.click(1462, 31, Equipment.SLOT_CAPE, 9762, 6);
            require(p.getSkills().getLevel(Skills.MAGIC) == 100, "Magic cape op 6 Boost did not raise Magic to 100");

            int slot = firstFree(p); p.getInventory().items.set(slot, new Item(29188, 1)); f.session.tickInput(); f.drain();
            f.click(1473, 5, slot, 29188, 2);
            require(p.getEquipment().getCapeId() == 29188 && f.events(Equipment.SLOT_CAPE, 1026 | (1 << 2)), "Divination cape 29188 Boost (param 528, op 2) not armed");
            f.click(1462, 31, Equipment.SLOT_CAPE, 29188, 2);
            require(p.getSkills().getLevel(Skills.DIVINATION) == 100, "Divination cape op 2 Boost did not raise Divination to 100");

            slot = firstFree(p); p.getInventory().items.set(slot, new Item(9759, 1)); f.session.tickInput(); f.drain();
            f.click(1473, 5, slot, 9759, 2);
            f.click(1462, 31, Equipment.SLOT_CAPE, 9759, 4);
            require(p.getSkills().getLevel(Skills.PRAYER) == 100, "Prayer cape Boost did not raise Prayer to 100");
            p.getSkills().set(Skills.PRAYER, 99); // the restore task's one-level decay
            f.click(1462, 31, Equipment.SLOT_CAPE, 9759, 4);
            require(p.getSkills().getLevel(Skills.PRAYER) == 99 && f.message("once per minute"), "Prayer cape ignored its one-minute cooldown");

            f.click(1462, 31, Equipment.SLOT_CAPE, 9759, 1);
            require(p.getEquipment().getCapeId() == -1 && f.events(Equipment.SLOT_CAPE, 1026), "Remove did not disarm the cape ops back to 1026");
        }
        System.out.println("PASS skillcape Boost: worn ops 4/6/2 armed per cache param, +1 through encrypted worn clicks, no stacking, Prayer one-minute cooldown, disarm on Remove");
    }

    // ------------------------------------------------------------------ skilling pets

    /** {@code archie=false} (mode pets-fire) runs only the ground-fire roll. */
    private static void pets(boolean archie) throws Exception {
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
            Player p = f.player;
            Native950SkillingPets.binding(p, true, () -> 0);
            // Archie: the wiki modifier is 40 ("Experience-based" table); screening is an ordinary XP site.
            if (archie) {
            level(p, Skills.ARCHAEOLOGY, 120);
            WorldObject bench = f.station(115421);
            Native950ArchaeologyData.Soil soil = Native950ArchaeologyData.soils().get(0);
            f.give(soil.item, 2); f.run(2);
            p.setXpLocked(true); // "If experience gain is blocked via Nastroth, players are still eligible"
            require(Native950Archaeology.startScreening(p, bench, soil, 1), "screening refused");
            f.run(8);
            require(f.amount(50150) == 1 || Native950SkillingPets.pending(p, Native950SkillingPets.Pet.ARCHAEOLOGY),
                    "an Archaeology XP drop with a certain roll gave no Archie (modifier left unpublished, or XP lock refused)");
            p.setXpLocked(false);
            }
            // Bernie on a ground fire (T = 4), not only on bonfires.
            f.clear(); level(p, Skills.FIREMAKING, 99); f.give(590, 1); f.give(1511, 1); f.run(2);
            int light = -1; Native950ItemCatalog.Entry logs = Native950Skilling.itemType(p, 1511);
            for (int op = 1; op <= 5; op++) if ("Light".equalsIgnoreCase(logs.option(op))) light = op;
            require(light > 0, "logs carry no Light option");
            double fmXp = f.xp(Skills.FIREMAKING);
            inputs++; f.button(1511, light);
            // The lighting completes on a WorldTask (Native950Firemaking.Attempt.finish), as on the live world thread.
            for (int i = 0; i < 20 && f.xp(Skills.FIREMAKING) == fmXp; i++) { com.rs.game.tasks.WorldTasksManager.processTasks(); f.run(1); }
            com.rs.game.tasks.WorldTasksManager.processTasks(); f.run(2);
            require(f.amount(1511) == 0 && f.xp(Skills.FIREMAKING) > fmXp, "the encrypted Light input did not light the log (xp "
                    + fmXp + " -> " + f.xp(Skills.FIREMAKING) + ", locked=" + p.isLocked() + ")");
            require(f.amount(38120) == 1 || Native950SkillingPets.pending(p, Native950SkillingPets.Pet.FIREMAKING),
                    "lighting a ground fire with a certain roll gave no Bernie");
        }
        System.out.println("PASS pets: Archie from screening XP while XP-locked, Bernie from an encrypted ground-fire Light");
    }

    // ------------------------------------------------------------------ Mining cape

    private static void miningCape() throws Exception {
        IntUnaryOperator prior = perkRolls();
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
            Player p = f.player;
            level(p, Skills.MINING, 99); level(p, Skills.STRENGTH, 99);
            f.give(9792, 1); f.run(2); inputs++; f.button(9792, 2); f.run(2);
            require(p.getEquipment().getCapeId() == 9792, "encrypted Wear did not equip the Mining cape");
            f.give(1265, 1); Native950Toolbelt.state(p).remove(1265);
            double baseXp = p.getSkills().getXp(Skills.MINING); p.getSkills().addXp(Skills.MINING, 100.0);
            double rate = (p.getSkills().getXp(Skills.MINING) - baseXp) / 100.0; p.getSkills().setXpWithoutRefresh(Skills.MINING, baseXp);
            relocate(f, new WorldTile(3285, 3365, 0));
            WorldObject copper = findRock(p, "copper");
            // Copper at 99: level double chance 10%; the cape makes it 15%. Roll 12 doubles only with the cape.
            setPerkRolls(bound -> 12);
            int ore = 436; int held = f.amount(ore); double xp = f.xp(Skills.MINING);
            inputs++; f.object(copper, 1);
            for (int i = 0; i < 40 && f.amount(ore) == held; i++) f.run(1);
            require(f.amount(ore) == held + 2, "Mining cape: a 12/100 roll did not double the copper ore (got " + (f.amount(ore) - held) + ")");
            double gained = f.xp(Skills.MINING) - xp;
            require(Math.abs(gained - (40 * 0.66 * 0.4 + 1) * rate) < 0.01,
                    "Mining cape double ore must add XP equal to copper's level (1): gained " + gained);
            setPerkRolls(bound -> 15);
            held = f.amount(ore);
            for (int i = 0; i < 40 && f.amount(ore) == held; i++) f.run(1);
            require(f.amount(ore) == held + 1, "a 15/100 roll must not double (10% + 5% = 15%)");
            f.input.walking(); p.resetWalkSteps(); f.run(1);
        } finally { restorePerkRolls(prior); }
        System.out.println("PASS Mining cape: +5% double core ore at the 15% boundary and bonus XP equal to the rock level, through an encrypted object click");
    }

    // ------------------------------------------------------------------ Fishing cape

    private static void fishingCape() throws Exception {
        IntUnaryOperator prior = perkRolls();
        NPC npc = null;
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
            Player p = f.player;
            level(p, Skills.FISHING, 99);
            f.give(9798, 1); f.run(2); inputs++; f.button(9798, 2); f.run(2);
            require(p.getEquipment().getCapeId() == 9798, "encrypted Wear did not equip the Fishing cape");
            f.give(303, 1); f.run(1);
            npc = NPC.createNative950(327, p.transform(1, 0, 0), 1); World.addNative950Npc(npc); World.updateEntityRegion(npc);
            double baseXp = p.getSkills().getXp(Skills.FISHING); p.getSkills().addXp(Skills.FISHING, 100.0);
            double rate = (p.getSkills().getXp(Skills.FISHING) - baseXp) / 100.0; p.getSkills().setXpWithoutRefresh(Skills.FISHING, baseXp);
            setPerkRolls(bound -> 4);
            double xp = f.xp(Skills.FISHING);
            require(Native950Fishing.start(p, npc, 1), "net fishing refused");
            for (int i = 0; i < 12 && fish(f) == 0; i++) f.run(1);
            int kind = f.amount(317) > 0 ? 317 : 321;
            require(f.amount(kind) == 2 && fish(f) == 2, "Fishing cape: a 4/100 roll did not add the additional catch (shrimps="
                    + f.amount(317) + ", anchovies=" + f.amount(321) + ")");
            double oneCatch = (kind == 317 ? 10 : 40) * rate;
            require(Math.abs((f.xp(Skills.FISHING) - xp) - oneCatch) < 1e-6, "the additional catch must give no experience: gained "
                    + (f.xp(Skills.FISHING) - xp) + ", one catch is " + oneCatch);
            setPerkRolls(bound -> 5);
            int held = fish(f);
            for (int i = 0; i < 12 && fish(f) == held; i++) f.run(1);
            require(fish(f) == held + 1, "a 5/100 roll must not add a catch");
            f.input.walking(); p.getActionManager().forceStop(); f.run(1);
        } finally {
            restorePerkRolls(prior);
            if (npc != null) World.removeNative950Npc(npc);
        }
        System.out.println("PASS Fishing cape: 5% additional catch at the boundary, no extra experience");
    }

    // ------------------------------------------------------------------ dragon manure

    private static void dragonManure() throws Exception {
        try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
            WorldTile tile = new WorldTile(3056, 3312, 0); World.getRegion(tile.getRegionId(), true);
            WorldObject bin = World.getObjectWithSlot(tile, 2);
            require(bin != null && bin.getId() == 12229, "real Falador compost bin unavailable");
            approach(f, bin);
            f.clear(); f.give(43965, 2); f.run(2);
            Native950FarmingExtras.State before = Native950FarmingExtras.read(f.player);
            int pending = before == null ? 0 : before.pending[2];
            inputs++; f.useObject(43965, f.slot(43965), (1473 << 16) | 5, bin); f.run(3);
            inputs++; f.response(1188, 23); f.run(2);
            require(f.amount(43965) == 0 && Native950FarmingExtras.read(f.player).pending[2] == pending + 2,
                    "dragon manure did not fill the ultracompost queue by one unit per bucket");
        }
        System.out.println("PASS dragon manure: encrypted item-on-bin fills two ultracompost units");
    }

    // ------------------------------------------------------------------ helpers

    private static void level(Player p, int skill, int level) {
        p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); p.getSkills().setLevelWithoutRefresh(skill, level);
    }
    private static int fish(Native950ProductionUiAcceptance.Fixture f) { return f.amount(317) + f.amount(321); }
    private static int firstFree(Player p) { for (int i = 0; i < 28; i++) if (p.getInventory().getItem(i) == null) return i; throw new AssertionError("full backpack"); }
    private static void resetPortentDelay(Player p) throws Exception {
        java.lang.reflect.Field delay = Player.class.getDeclaredField("portentDelay"); delay.setAccessible(true); delay.setLong(p, 0L);
    }
    private static long portentDelay(Player p) throws Exception {
        java.lang.reflect.Field delay = Player.class.getDeclaredField("portentDelay"); delay.setAccessible(true); return delay.getLong(p);
    }
    private static void invokeIfPresent(String type, String method) {
        try { Class.forName(type).getMethod(method).invoke(null); }
        catch (ClassNotFoundException absent) { System.out.println("NOTE: " + type + " is absent on this build"); }
        catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }
    private static java.lang.reflect.Field perkField() {
        try { java.lang.reflect.Field field = Class.forName("com.rs.game.player.client.Native950SkillcapeBoost").getDeclaredField("perkRolls"); field.setAccessible(true); return field; }
        catch (ReflectiveOperationException absent) { throw new AssertionError("no skillcape perk owner on this build (Native950SkillcapeBoost.perkRolls absent): the cape perk is not implemented"); }
    }
    private static IntUnaryOperator perkRolls() {
        try { return (IntUnaryOperator) perkField().get(null); } catch (IllegalAccessException e) { throw new AssertionError(e); }
    }
    private static void setPerkRolls(IntUnaryOperator rolls) {
        try { perkField().set(null, rolls); } catch (IllegalAccessException e) { throw new AssertionError(e); }
    }
    private static void restorePerkRolls(IntUnaryOperator prior) { if (prior != null) setPerkRolls(prior); }
    private static void relocate(Native950ProductionUiAcceptance.Fixture f, WorldTile tile) {
        f.input.walking(); f.player.unlock(); f.player.setNextWorldTile(null); f.player.resetWalkSteps(); f.player.setLocation(new WorldTile(tile));
        World.updateEntityRegion(f.player); f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion(); f.player.resetMasks(); f.run(3);
    }
    private static void approach(Native950ProductionUiAcceptance.Fixture f, WorldObject o) {
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        for (int r = 1; r <= 6; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            int x = o.getX() + dx, y = o.getY() + dy;
            if (!World.isFloorFree(o.getPlane(), x, y)) continue;
            if (RouteFinder.findRoute(0, x, y, o.getPlane(), 1, new ObjectStrategy(o), false) != 0 || RouteFinder.lastIsAlternative()) continue;
            f.player.setLocation(new WorldTile(x, y, o.getPlane())); World.updateEntityRegion(f.player); f.player.loadMapRegions();
            f.player.setClientHasLoadedMapRegion(); f.player.resetMasks(); f.run(2); return;
        }
        throw new IllegalStateException("No approach to " + o);
    }
    private static WorldObject findRock(Player player, String key) {
        Native950MiningData.Rock wanted = Native950MiningData.rockByKey(key);
        WorldObject best = null; int bestDistance = Integer.MAX_VALUE;
        for (int regionId : player.getMapRegionsIds()) {
            Map<Short, WorldObject> objects = World.getRegion(regionId, true).getObjects();
            if (objects == null) continue;
            for (WorldObject rock : objects.values()) {
                if (rock.getPlane() != player.getPlane() || Native950Mining.rock(rock) != wanted) continue;
                int distance = Math.max(Math.abs(rock.getX() - player.getX()), Math.abs(rock.getY() - player.getY()));
                if (distance >= bestDistance || distance > 60) continue;
                if (RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), player.getPlane(), 1, new ObjectStrategy(rock), false) < 0
                        || RouteFinder.lastIsAlternative()) continue;
                best = rock; bestDistance = distance;
            }
        }
        require(best != null, "No reachable " + key + " rock");
        return best;
    }

    /** A real Native950Session (the LifeSigns pattern) with the production equipment bootstrap events. */
    private static final class SessionFixture implements AutoCloseable {
        final int[] seed = {43, 31, 19, 5};
        final Native950Isaac clientCipher = new Native950Isaac(seed), outCipher = new Native950Isaac(seed);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(seed), new Native950Isaac(seed), Thread.currentThread(), 256, 128);
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player player; final Native950Session session; final Native950EntityFrames encoder = new Native950EntityFrames();
        final List<Native950Protocol.ServerPacket> kinds = new ArrayList<>(); final List<byte[]> output = new ArrayList<>();
        final List<Integer> slotEvents = new ArrayList<>();
        boolean closed;
        SessionFixture(String name, Path directory) throws Exception {
            Native950SaveStore store = new Native950SaveStore(directory); Native950Save saved = store.load(name);
            player = Player.createNative950(name, new WorldTile(3217, 3258, 0), channel); World.addNative950Player(player, 1); Native950World.installVarpSink(player);
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            // The production equipment bootstrap arms 1462:31 slots 0..18 with events 1026 (ui-bindings-950.json).
            Native950Content.EquipmentUi equipment = new Native950Content.EquipmentUi(1462, 31, 94,
                    Collections.singletonList(Native950Packets.interfaceEvents(1462, 31, 0, 18, 1026)));
            Native950Content content = new Native950Content(catalog, bank, null, equipment, new Native950Appearance(new int[]{0,0,0,0,0,0,0,0,0,0,0,0,1,1,0,0,0,1,0}));
            Native950World.SceneConfig scene = new Native950World.SceneConfig(player.getX(), player.getY(), 0, 1, 5, 0, 0, 0);
            session = new Native950Session(player, channel, transport, scene, content, store, saved, null); session.initialAppearance(null);
            for (Native950Packets.Packet packet : encoder.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            List<Native950Packets.Packet> bootstrap = Arrays.asList(Native950Packets.openTop(1477), Native950Packets.openSub(1477, 104, 1473, true), Native950Packets.openSub(1477, 115, 1462, true));
            Native950World.mirrorBootstrapInterfaces(player, bootstrap); for (Native950Packets.Packet packet : bootstrap) channel.write(packet);
            session.ready(encoder); drain();
        }
        void click(int face, int component, int slot, int item, int option) {
            clearOutput(); int hash = face << 16 | component; ByteBuf body = Unpooled.buffer(10);
            body.writeByte((new int[]{18, 122, 89, 100, 81, 126, 49, 66, 31, 59}[option - 1] + clientCipher.getAsInt()) & 255);
            body.writeMedium(item); body.writeByte(hash >>> 16); body.writeByte(hash >>> 24); body.writeByte(hash); body.writeByte(hash >>> 8); body.writeShort(slot);
            channel.writeInbound(body); channel.runPendingTasks(); long before = session.snapshot().actionsDrained; session.tickInput(); inputs++;
            require(session.snapshot().actionsDrained == before + 1, "one actual session input decoded"); drain();
        }
        void clearOutput() { output.clear(); kinds.clear(); }
        boolean message(String part) { for (byte[] bytes : output) if (new String(bytes, StandardCharsets.ISO_8859_1).contains(part)) return true; return false; }
        int count(Native950Protocol.ServerPacket kind) { int n = 0; for (Native950Protocol.ServerPacket k : kinds) if (k == kind) n++; return n; }
        /** True when the latest decoded IF_SETEVENTS for 1462:31 slot {@code slot} carries exactly {@code settings}. */
        boolean events(int slot, int settings) {
            byte[] wanted = Native950Packets.interfaceEvents(1462, 31, slot, slot, settings).payload();
            byte[] latest = null;
            for (int i = 0; i < output.size(); i++) if (kinds.get(i) == Native950Protocol.ServerPacket.IF_SETEVENTS && isCapeEvent(output.get(i))) latest = output.get(i);
            return latest != null && Arrays.equals(latest, wanted);
        }
        boolean eventsSeen(int settings) { return slotEvents.contains(settings); }
        private boolean isCapeEvent(byte[] body) {
            if (body.length != 12) return false;
            int last = (body[4] & 255) << 8 | (body[5] & 255), first = ((body[6] & 255) << 8) | ((body[7] - 128) & 255);
            int hash = (body[8] & 255) | (body[9] & 255) << 8 | (body[10] & 255) << 16 | (body[11] & 255) << 24;
            return hash == (1462 << 16 | 31) && first == Equipment.SLOT_CAPE && last == Equipment.SLOT_CAPE;
        }
        /** Real creature swings through Native950MeleeCombat.damage; returns the first landed hit on the player. */
        int creatureHit(int hitpointsBefore) {
            Player p = player; NPC npc = null;
            Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
                public boolean accurate(long a, long b) { return true; } public int damage(int maximum) { return Math.max(maximum, 0); } public double unit() { return 1; }
            });
            try {
                p.setLocation(new WorldTile(3217, 3258, 0)); p.setNextWorldTile(null); p.resetMasks(); World.updateEntityRegion(p); p.loadMapRegions(); p.setClientHasLoadedMapRegion();
                npc = NPC.createNative950(12353, new WorldTile(3218, 3258, 0), 1); World.addNative950Npc(npc); World.updateEntityRegion(npc);
                combat.attach(p); combat.register(npc); require(combat.supports(npc), "goblin profile supports real native combat");
                p.setHitpoints(hitpointsBefore); require(combat.attack(p, npc) == null, "real combat attack admitted");
                for (int elapsed = 0; elapsed < 12; elapsed++) {
                    p.resetMasks(); npc.resetMasks(); Native950Abilities.tick(p);
                    combat.beforeMovement(); combat.afterMovement();
                    for (com.rs.game.Hit h : p.getNextHits()) if (h.getSource() == npc && h.getDamage() > 0) { drain(); return h.getDamage(); }
                }
                drain(); return 0;
            } finally { combat.detach(p); combat.clear(); if (npc != null) World.removeNative950Npc(npc); p.getNextHits().clear(); }
        }
        void tickMove() { session.tickMove(); drain(); }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "encrypted output bytes"); ByteBuf b = (ByteBuf) message;
                while (b.isReadable()) {
                    int opcode = (b.readUnsignedByte() - outCipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = (opcode - 128) << 8 | ((b.readUnsignedByte() - outCipher.getAsInt()) & 255);
                    Native950Protocol.ServerPacket kind = null;
                    for (Native950Protocol.ServerPacket k : Native950Protocol.ServerPacket.values()) if (k.opcode() == opcode) { kind = k; break; }
                    require(kind != null, "known current output opcode " + opcode);
                    int length = kind.size(); if (length == -1) length = b.readUnsignedByte(); else if (length == -2) length = b.readUnsignedShort();
                    require(length >= 0 && length <= b.readableBytes(), "exact encrypted frame boundary");
                    byte[] body = new byte[length]; b.readBytes(body); output.add(body); kinds.add(kind); frames++;
                    if (kind == Native950Protocol.ServerPacket.IF_SETEVENTS && isCapeEvent(body))
                        slotEvents.add((body[0] & 255) << 8 | (body[1] & 255) | (body[2] & 255) << 24 | (body[3] & 255) << 16);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException(); require(transport.terminalFailure() == null, "transport remains synchronized");
        }
        public void close() { if (closed) return; closed = true; session.close(); encoder.release(player); channel.finishAndReleaseAll(); }
    }
}
