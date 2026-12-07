package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cores.CoresManager;
import com.rs.game.Hit;
import com.rs.game.World;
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
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Curse and special-prayer effects in REAL native combat against actual-cache creatures: every
 * prayer is activated by a decoded prayer-window click through {@code Native950Interactions}, the
 * fight runs through {@code Native950MeleeCombat} with real engine ticks, and the assertions read the
 * creature's drains, the player's boosts, life points and the encrypted frames.
 *
 * <p>Three fixtures: a Goblin (12353, melee, 16 max hit) for the leech/sap/Turmoil/Soul Split/
 * Redemption/Retribution sequence, a Hill giant (117, size 2, 48 max hit) whose blow is large
 * enough for a deflect return to be visible while the player survives it, and a Jungle demon
 * (1472, size 3) so Wrath is measured against a large creature's footprint.
 */
public final class Native950CursePrayerAcceptance {
    private static int frames, checks, ticks;
    private Native950CursePrayerAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950CursePrayerAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh isolated JVM required");
            NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            require(Native950PrayerSlots.verify(), "Prayer catalogue refused: " + Native950PrayerSlots.problem());
            drainRates();
            try (Fixture f = new Fixture(12353, new WorldTile(3258, 3235, 0), 1277)) {
                book(f); leech(f); sap(f); turmoil(f); sorrow(f); necromancyProtection(f);
                soulSplit(f); redemption(f); retribution(f);
            }
            try (Fixture g = new Fixture(117, clearHome(2), 1277)) { fortitude(g); deflect(g); }
            try (Fixture h = new Fixture(1472, clearHome(3), 1277)) { wrath(h); }
            return null;
        }).get(240, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " curse checks, " + ticks + " real combat ticks, " + frames
                + " parsed encrypted 950 frames; Leech Melee Attack, Sap Defence, Turmoil, Soul Split, Deflect Melee,"
                + " Redemption, Retribution, Wrath, Sorrow, Deflect Necromancy and Fortitude"
                + " exercised through decoded prayer-window clicks and published state varps.");
        System.out.println("LIMIT: drains step once per damaging hit (the wiki gives '1 to 3 minutes of continuous combat',"
                + " not a rate). Activation effects: the Turmoil family (including the new Sorrow) sends the inherited"
                + " animation 12565 and spotanim 2226, and the praesul family (including the new Ruination) animation"
                + " 30131 and spotanim 6528 - the wiki gives Sorrow Turmoil's own activation animation and Ruination"
                + " Malevolence's, so the reuse is cited, but only the two spotanims are SHA-256 verified against this"
                + " cache (Native950PlayerEffects); the two sequence ids are inherited 910 values this pass did not"
                + " verify, and no curse projectile is sent at all. Overhead icons ARE sent (mask 0x800;"
                + " Native950PrayerIconAcceptance proves the block), but no icon file is claimed for Protect from or"
                + " Deflect Necromancy; PvP variants are out of scope. Fortitude maximum-health lifecycle and"
                + " Bash/Debilitate accuracy are covered by the dedicated authenticity acceptances. Its3%"
                + " reduction still rounds to the nearest engine hitpoint (ten life points). Emitted asset"
                + " identities and encrypted frames do not prove observed client rendering or audible playback.");
    }

    // ------------------------------------------------------------------ sections

    private static void book(Fixture f) {
        f.details.clear();
        f.player.getPrayer().setPrayerBook(true); f.drain();
        require(f.player.getPrayer().isAncientCurses() && f.details.contains("VARBIT 16789 1"), "Curse book not published: " + f.details);
        check("switching to the Ancient Curses publishes varbit 16789 = 1");
    }

    /**
     * RS3 wiki "Leech Melee Attack": +2 to +5 own Attack levels for accuracy, -4 to -8 enemy Attack
     * levels; "player boosts do carry across, providing that the player is supplied with more
     * drains to sustain the leech".
     */
    private static void leech(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        int base = f.player.getSkills().getLevel(Skills.ATTACK);
        f.details.clear();
        f.click(17); // Leech Melee Attack -> engine curse 14
        require(prayer.usingPrayer(1, 14), "Row 17 did not activate Leech Melee Attack");
        require(f.details.contains("VARP 3275 " + (1 << 10)), "Leech Melee Attack's state bit (3275 bit 10) not sent: " + f.details);
        require(Native950CombatPrayer.level(f.player, Skills.ATTACK) == base + 2, "The constant +2 was not supplied");
        check("prayer-window row 17 activates Leech Melee Attack (varp 3275 bit 10) with the constant +2 Attack");

        f.npc.resetCombat(); f.npc.setHitpoints(2000); f.player.setHitpoints(f.player.getMaxHitpoints());
        require(f.combat.attack(f.player, f.npc) == null, "The creature refused the attack");
        int hits = 0;
        for (int step = 0; step < 60 && hits < 6; step++) {
            int before = f.npc.getHitpoints();
            f.tick();
            if (f.npc.getHitpoints() >= before) continue;
            hits++;
            require(f.npc.getPrayerDebuff(Native950CombatPrayer.MELEE_LEVEL) == Math.min(8, 3 + hits),
                    "After hit " + hits + " the creature's Attack drain is " + f.npc.getPrayerDebuff(Native950CombatPrayer.MELEE_LEVEL));
            require(prayer.nativeLeechBoost(Native950CombatPrayer.MELEE_LEVEL) == Math.min(3, hits),
                    "After hit " + hits + " the leech boost is " + prayer.nativeLeechBoost(Native950CombatPrayer.MELEE_LEVEL));
            require(Native950CombatPrayer.level(f.player, Skills.ATTACK) == base + 2 + Math.min(3, hits), "Attack level did not follow the leech");
        }
        require(hits == 6, "Only " + hits + " damaging hits landed in 60 ticks");
        require(Native950CombatPrayer.npcAccuracyLevel(f.npc, Native950CombatStyles.MELEE, f.profile.attackLevel) == Math.max(1, f.profile.attackLevel - 8),
                "The creature's melee accuracy level did not lose the full 8");
        check("six damaging hits drain the Goblin's Attack 4 -> 8 and raise the player's +2 -> +5 (wiki ranges, one step per hit)");

        f.combat.cancelAttack(f.player); f.tick();
        f.click(17);
        require(!prayer.usingPrayer(1, 14) && prayer.nativeLeechBoost(Native950CombatPrayer.MELEE_LEVEL) == 0
                && Native950CombatPrayer.level(f.player, Skills.ATTACK) == base, "Switching the leech off kept its boost");
        check("switching Leech Melee Attack off forfeits the accumulated boost");
    }

    /** RS3 wiki "Sap Defence": -2 to -6 enemy Defence levels for block chance. */
    private static void sap(Fixture f) {
        f.click(7); // Sap Defence -> engine curse 7
        require(f.player.getPrayer().usingPrayer(1, 7), "Row 7 did not activate Sap Defence");
        f.npc.resetCombat(); f.player.setHitpoints(f.player.getMaxHitpoints());
        require(f.combat.attack(f.player, f.npc) == null, "The creature refused the attack");
        int hits = 0;
        for (int step = 0; step < 60 && hits < 5; step++) {
            int before = f.npc.getHitpoints();
            f.tick();
            if (f.npc.getHitpoints() >= before) continue;
            hits++;
            require(f.npc.getPrayerDebuff(Native950CombatPrayer.DEFENCE_LEVEL) == Math.min(6, 1 + hits), "Sap Defence drain after hit " + hits + " is " + f.npc.getPrayerDebuff(Native950CombatPrayer.DEFENCE_LEVEL));
            require(Native950CombatPrayer.npcDefenceLevel(f.npc, f.profile.defenceLevel) == Math.max(1, f.profile.defenceLevel - Math.min(6, 1 + hits)), "The creature's Defence level did not follow the sap");
        }
        require(hits == 5, "Only " + hits + " damaging hits landed");
        f.combat.cancelAttack(f.player); f.tick();
        f.click(7);
        check("Sap Defence drains the Goblin's Defence 2 -> 6 over five hits and the native hit chance reads the drained level");
    }

    /**
     * RS3 wiki "Turmoil": +10 Attack, +10% melee damage, +10 Defence; drains -6 to -10 Attack, -6 to
     * -10 Defence and -9% to -15% melee damage (PvM). Sap and leech curses cannot be used alongside it.
     */
    private static void turmoil(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        int attack = f.player.getSkills().getLevel(Skills.ATTACK), defence = f.player.getSkills().getLevel(Skills.DEFENCE);
        f.details.clear();
        f.click(37); // Turmoil -> engine curse 32
        require(prayer.usingPrayer(1, 32), "Row 37 did not activate Turmoil");
        require(f.details.contains("VARP 3275 " + (1 << 19)), "Turmoil's state bit (3275 bit 19) not sent: " + f.details);
        require(Native950CombatPrayer.level(f.player, Skills.ATTACK) == attack + 10 && Native950CombatPrayer.level(f.player, Skills.DEFENCE) == defence + 10
                && Math.abs(Native950CombatPrayer.damageMultiplier(f.player, Native950CombatStyles.MELEE) - 1.10) < 0.000001, "Turmoil's constant boosts are wrong");
        check("row 37 activates Turmoil (varp 3275 bit 19): +10 Attack, +10 Defence, +10% melee damage");

        f.npc.resetCombat(); f.player.setHitpoints(f.player.getMaxHitpoints());
        require(f.combat.attack(f.player, f.npc) == null, "The creature refused the attack");
        int hits = 0;
        for (int step = 0; step < 60 && hits < 2; step++) {
            int before = f.npc.getHitpoints();
            f.tick();
            if (f.npc.getHitpoints() >= before) continue;
            hits++;
            require(f.npc.getPrayerDebuff(Native950CombatPrayer.MELEE_LEVEL) == 5 + hits && f.npc.getPrayerDebuff(Native950CombatPrayer.DEFENCE_LEVEL) == 5 + hits
                    && f.npc.getPrayerDebuff(Native950CombatPrayer.MELEE_DAMAGE) == 8 + hits, "Turmoil drains after hit " + hits + " are not 6/6/9% rising");
            require(Native950CombatPrayer.npcDamage(f.npc, Native950CombatStyles.MELEE, 100) == 100 - (8 + hits), "The creature's damage did not lose the Turmoil percentage");
        }
        require(hits == 2, "Only " + hits + " damaging hits landed");
        f.combat.cancelAttack(f.player); f.tick();
        f.click(17); // a leech cannot stay alongside Turmoil
        require(prayer.usingPrayer(1, 14) && !prayer.usingPrayer(1, 32), "Activating a leech did not replace Turmoil");
        f.click(17);
        check("two Turmoil hits drain Attack 6 -> 7, Defence 6 -> 7 and damage 9% -> 10%, the creature's own blows lose that percentage, and a leech replaces Turmoil");
    }

    /**
     * Every prayer's drain rate, cross-checked against the cache's own figure.
     *
     * <p>Each catalogue struct carries param 2945, the prayer's drain in points per minute divided
     * by ten (Protect from Necromancy 15 = 150 a minute, Sanctity 20 = 200, Sorrow 30 = 300,
     * Ruination 41). The engine's table stores seconds per point, so the two agree when
     * {@code rate == 60 / (2945 * 10)}. That is exactly the {@code drain2} field of each prayer's
     * RS3 wiki infobox, whose {@code id} field is the same struct - which is how the wiki numbers
     * and the cache rows are shown to be the same objects.
     */
    private static void drainRates() {
        int agreed = 0, compared = 0;
        StringBuilder wrong = new StringBuilder();
        for (int book = 0; book < 2; book++) {
            ClientScriptMap catalogue = ClientScriptMap.getMap(book == 0 ? 6759 : 6760);
            for (int row = 0; row < catalogue.getSize(); row++) {
                int engine = Native950PrayerSlots.engineIndex(book == 1, row);
                if (engine < 0) continue;
                double rate = Prayer.drainRate(book, engine);
                if (rate < 0) continue; // tiered prayers drain by level, not from this table
                GeneralRequirementMap struct = GeneralRequirementMap.getMap(catalogue.getIntValue(row));
                if (struct == null || !struct.getValues().containsKey((long) 2945)) continue;
                double cached = 60.0 / (struct.getIntValue(2945) * 10.0);
                compared++;
                if (Math.abs(cached - rate) <= 0.005) agreed++;
                else wrong.append(' ').append(Native950PrayerSlots.name(book == 1, row))
                        .append('=').append(rate).append("s vs cache ").append(cached).append('s');
            }
        }
        // The thirteen rows this pass added must agree exactly; the inherited rows are reported.
        for (int[] added : new int[][] {{0, Prayer.PROTECT_FROM_NECROMANCY, 15}, {0, Prayer.SANCTITY, 20},
                {0, Prayer.ECLIPSED_SOUL, 15}, {0, Prayer.DIVINE_RAGE, 15},
                {1, Prayer.SAP_NECROMANCY_ATTACK, 10}, {1, Prayer.SAP_NECROMANCY_STRENGTH, 10},
                {1, Prayer.DEFLECT_NECROMANCY, 15}, {1, Prayer.LEECH_NECROMANCY_ATTACK, 20},
                {1, Prayer.LEECH_NECROMANCY_STRENGTH, 20}, {1, Prayer.SORROW, 30}, {1, Prayer.RUINATION, 41}}) {
            double rate = Prayer.drainRate(added[0], added[1]);
            double cached = 60.0 / (added[2] * 10.0);
            require(Math.abs(cached - rate) <= 0.005, "Engine prayer " + added[1] + " of book " + added[0]
                    + " drains every " + rate + "s, the cache's param 2945 = " + added[2] + " gives " + cached + "s");
        }
        require(Prayer.drainRate(0, Prayer.DECAY) < 0 && Prayer.drainRate(0, Prayer.HAND_OF_JUDGEMENT) < 0,
                "Decay and Hand of Judgement are tiered and must drain by level, not from the flat table");
        System.out.println("INFO: " + agreed + " of " + compared + " flat drain rates match the cache's param 2945"
                + (wrong.length() == 0 ? "" : "; inherited disagreements:" + wrong));
        check("the eleven new flat drain rates equal 60 / (param 2945 x 10) in this cache, and the two tiered"
                + " Necromancy prayers drain by level");
    }

    /**
     * RS3 wiki "Sorrow" (struct 48375, the same struct id this cache holds at curse row 40): +10
     * Necromancy levels for hit chance, +10 Defence levels, +10% Necromancy damage; drains the
     * opponent -6 to -10 Necromancy levels, -6 to -10 Defence and -9% to -15% Necromancy damage
     * (PvM). "Sap and Leech Curses cannot be used alongside Sorrow."
     */
    private static void sorrow(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        int necromancy = f.player.getSkills().getLevel(Skills.NECROMANCY);
        int defence = f.player.getSkills().getLevel(Skills.DEFENCE);
        f.details.clear();
        f.click(40); // Sorrow -> engine curse 43
        require(prayer.usingPrayer(1, Prayer.SORROW), "Row 40 did not activate Sorrow");
        require(f.details.contains("VARP 5859 " + (1 << 15)), "Sorrow's state bit (5859 bit 15) not sent: " + f.details);
        require(Native950CombatPrayer.level(f.player, Skills.NECROMANCY) == necromancy + 10
                        && Native950CombatPrayer.level(f.player, Skills.DEFENCE) == defence + 10
                        && Math.abs(Native950CombatPrayer.damageMultiplier(f.player, Native950CombatStyles.NECROMANCY) - 1.10) < 0.000001,
                "Sorrow's constant boosts are wrong");
        check("prayer-window row 40 activates Sorrow (varp 5859 bit 15): +10 Necromancy, +10 Defence, +10% Necromancy damage");

        f.npc.resetCombat(); f.npc.setHitpoints(2000); f.player.setHitpoints(f.player.getMaxHitpoints());
        require(f.combat.attack(f.player, f.npc) == null, "The creature refused the attack");
        int hits = 0;
        for (int step = 0; step < 60 && hits < 2; step++) {
            int before = f.npc.getHitpoints();
            f.tick();
            if (f.npc.getHitpoints() >= before) continue;
            hits++;
            require(f.npc.getPrayerDebuff(Native950CombatPrayer.NECROMANCY_LEVEL) == 5 + hits
                            && f.npc.getPrayerDebuff(Native950CombatPrayer.DEFENCE_LEVEL) == 5 + hits
                            && f.npc.getPrayerDebuff(Native950CombatPrayer.NECROMANCY_DAMAGE) == 8 + hits,
                    "Sorrow's drains after hit " + hits + " are not 6/6/9% rising");
            require(Native950CombatPrayer.npcAccuracyLevel(f.npc, Native950CombatStyles.NECROMANCY, 90) == 90 - (5 + hits),
                    "A Necromancy attacker's accuracy level did not lose Sorrow's drain");
            require(Native950CombatPrayer.npcDamage(f.npc, Native950CombatStyles.NECROMANCY, 100) == 100 - (8 + hits),
                    "A Necromancy attacker's damage did not lose Sorrow's percentage");
        }
        require(hits == 2, "Only " + hits + " damaging hits landed");
        require(Native950CombatPrayer.npcDamage(f.npc, Native950CombatStyles.MELEE, 100) == 100,
                "Sorrow drained a style it does not touch");
        f.combat.cancelAttack(f.player); f.tick();
        f.click(1); // a sap cannot stay alongside Sorrow
        require(prayer.usingPrayer(1, 1) && !prayer.usingPrayer(1, Prayer.SORROW),
                "Activating a sap did not replace Sorrow");
        f.click(1);
        check("two Sorrow hits drain the Goblin's Necromancy 6 -> 7, Defence 6 -> 7 and Necromancy damage 9% -> 10%,"
                + " leave melee alone, and a sap replaces Sorrow");
    }

    /**
     * RS3 wiki "Protect from Necromancy" and "Deflect Necromancy": both give 50% damage reduction
     * against Necromancy attacks, and the deflect curse additionally returns some of it. The two
     * share the protection group with the other three styles, so one replaces another.
     *
     * <p>SKILLS11P2 prayer decision (29 Sep 2026): the reflected amount follows the four individual
     * curse pages ("Deflect Melee/Magic/Ranged/Necromancy", identical wording, last edited 2026) -
     * "a 67% chance to reflect damage back", "10% of the damage the attack would have done if not
     * blocked" - over the family page "Deflection curses" ("approximately 60%", "10% of the blocked
     * damage"): the individual pages give an exact rate where the family page gives an estimate,
     * and four pages agree against one. {@code Native950CombatPrayer.reflected} implements that model.
     */
    private static void necromancyProtection(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        f.click(16); // Deflect Necromancy -> engine curse 40
        require(prayer.usingPrayer(1, Prayer.DEFLECT_NECROMANCY), "Curse row 16 did not activate Deflect Necromancy");
        require(Native950CombatPrayer.protecting(f.player, Native950CombatStyles.NECROMANCY),
                "Deflect Necromancy does not protect against the Necromancy style");
        require(Native950CombatPrayer.incoming(f.player, Native950CombatStyles.NECROMANCY, 100) == 50,
                "Deflect Necromancy did not halve an incoming Necromancy hit");
        require(Native950CombatPrayer.incoming(f.player, Native950CombatStyles.MELEE, 100) == 100,
                "Deflect Necromancy protected against melee as well");
        require(Native950CombatPrayer.reflected(f.player, Native950CombatStyles.NECROMANCY, 100, 0.1) == 10
                        && Native950CombatPrayer.reflected(f.player, Native950CombatStyles.NECROMANCY, 100, 0.66) == 10
                        && Native950CombatPrayer.reflected(f.player, Native950CombatStyles.NECROMANCY, 100, 0.67) == 0,
                "Deflect Necromancy's return is not 10% of the unblocked hit at the wiki's 67% rate");
        f.click(15); // Deflect Melee replaces it
        require(prayer.usingPrayer(1, 13) && !prayer.usingPrayer(1, Prayer.DEFLECT_NECROMANCY),
                "Deflect Melee did not replace Deflect Necromancy");
        f.click(15);
        check("Deflect Necromancy halves a Necromancy hit, returns a tenth of the unblocked hit on 67% of blows, leaves melee alone"
                + " and shares the protection group with the other deflects");
    }

    /**
     * RS3 wiki "Soul Split": heals 10% of the damage dealt (5% past 2,000, 1.25% past 4,000), never
     * more than 25% of the target's current life points per hit; engine units are ten life points,
     * so the remainder is carried to the next hit.
     */
    private static void soulSplit(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        f.details.clear();
        f.click(35); // Soul Split -> engine curse 30
        require(prayer.usingPrayer(1, 30), "Row 35 did not activate Soul Split");
        require(f.details.contains("VARP 3275 " + (1 << 18)), "Soul Split's state bit (3275 bit 18) not sent: " + f.details);
        int maximum = f.player.getMaxHitpoints();
        f.player.setHitpoints(maximum / 2);
        int start = f.player.getHitpoints();
        f.npc.resetCombat();
        require(f.combat.attack(f.player, f.npc) == null, "The creature refused the attack");
        int hits = 0, taken = 0; long lifePoints = 0;
        for (int step = 0; step < 40 && hits < 4; step++) {
            int before = f.npc.getHitpoints();
            f.tick();
            for (Hit hit : f.playerHits) if(hit.getLook()!=Hit.HitLook.HEALED_DAMAGE) taken += hit.getDamage(); // the Goblin's own blows, not the native healing splats
            if (f.npc.getHitpoints() >= before) continue;
            hits++;
            int dealt = before - f.npc.getHitpoints();
            lifePoints += Native950CombatPrayer.soulSplitLifePoints(dealt * 10, before * 10);
            int expected = start + (int) (lifePoints / 10) - taken;
            require(f.player.getHitpoints() == expected, "After hit " + hits + " (" + dealt + " damage, " + taken + " taken) life is " + f.player.getHitpoints() + ", Soul Split says " + expected);
        }
        require(hits == 4 && lifePoints / 10 >= 1, "Soul Split healed nothing over " + hits + " hits (" + lifePoints + " life points)");
        check("four Soul Split hits heal exactly the wiki's 10% of damage dealt (" + lifePoints + " life points = +" + lifePoints / 10 + "), carried across engine units");

        f.player.setHitpoints(maximum);
        int before = f.npc.getHitpoints(); int step = 0;
        while (f.npc.getHitpoints() >= before && step++ < 20) f.tick();
        require(f.player.getHitpoints() <= maximum, "Soul Split healed past the maximum");
        f.combat.cancelAttack(f.player); f.tick();
        f.click(35);
        check("Soul Split never heals past the maximum");
    }

    /**
     * RS3 wiki "Redemption": a damaging hit that leaves the player below 10% heals 25 x Prayer level
     * and drains every prayer point.
     */
    private static void redemption(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        f.details.clear();
        f.player.getPrayer().setPrayerBook(false); f.drain();
        require(!prayer.isAncientCurses() && f.details.contains("VARBIT 16789 0"), "Normal book not published: " + f.details);
        f.details.clear();
        f.click(18); // Redemption -> engine prayer 15
        require(prayer.usingPrayer(0, 15) && f.details.contains("VARP 3272 " + (1 << 10)), "Row 18 did not activate Redemption (3272 bit 10): " + f.details);
        int maximum = f.player.getMaxHitpoints();
        f.player.setHitpoints(maximum / 10 + 1);
        f.npc.resetCombat();
        require(f.combat.attack(f.player, f.npc) == null, "The creature refused the attack");
        boolean healed = false; f.packets.clear();
        for (int step = 0; step < 60 && !healed; step++) {
            int before = f.player.getHitpoints();
            f.tick();
            if (f.player.getHitpoints() > before) {
                healed = true;
                int blow = 0;
                for (Hit hit : f.playerHits) if(hit.getLook()!=Hit.HitLook.HEALED_DAMAGE) blow += hit.getDamage();
                require(blow > 0 && before - blow < maximum / 10, "Redemption fired on a blow that did not take the player below 10% (" + before + " - " + blow + ")");
                require(f.player.getHitpoints() == Math.min(maximum, before - blow + 25 * 99 / 10), "Redemption healed to " + f.player.getHitpoints() + " of " + maximum + " after a " + blow + " blow");
            } else require(f.player.getHitpoints() >= maximum / 10 || prayer.getPrayerpoints() == 0, "Below 10% without Redemption firing");
        }
        require(healed, "The Goblin's blows never triggered Redemption");
        require(prayer.getPrayerpoints() == 0 && !prayer.hasPrayersOn(), "Redemption did not drain the prayer points and close the prayers");
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1, "Redemption sent no message");
        f.combat.cancelAttack(f.player); f.tick();
        check("a Goblin blow taking the player below 10% triggers Redemption: healed by 25 x Prayer level (capped), points drained to 0, prayers closed");
    }

    /** RS3 wiki "Retribution": on death, up to 15 x Prayer level to creatures in a 3x3 area. */
    private static void retribution(Fixture f) {
        Prayer prayer = f.player.getPrayer();
        prayer.restorePrayer(990);
        f.details.clear();
        f.click(17); // Retribution -> engine prayer 14
        require(prayer.usingPrayer(0, 14) && f.details.contains("VARP 3272 " + (1 << 9)), "Row 17 did not activate Retribution (3272 bit 9): " + f.details);
        f.player.setHitpoints(1);
        f.npc.resetCombat();
        require(f.combat.attack(f.player, f.npc) == null, "The creature refused the attack");
        int blast = -1;
        for (int step = 0; step < 60 && blast < 0; step++) {
            f.tick();
            for (Hit hit : f.npcHits) if (hit.getLook() == Hit.HitLook.REGULAR_DAMAGE && hit.getDamage() == 15 * 99 / 10) blast = hit.getDamage();
            if (f.player.isDead()) break;
        }
        require(f.player.isDead(), "The player did not die to the Goblin at 1 life");
        require(blast == 148, "Retribution did not blast the Goblin for 15 x 99 / 10 = 148 (deterministic maximum roll)");
        require(!prayer.hasPrayersOn(), "Prayers stayed on through death");
        check("dying with Retribution on blasts the adjacent Goblin for 148 (15 x Prayer level 99, engine units) as one REGULAR hit");
    }

    /**
     * RS3 wiki "Deflect Melee" (SKILLS11P2 decision, see necromancyProtection): 50% damage reduction,
     * a 67% chance to reflect "10% of the damage the attack would have done if not blocked", nothing
     * under ten life points. Half the blow is blocked and a tenth of the whole blow comes back.
     */
    /**
     * RS3 wiki "Fortitude": "+15% Defence ... +3% damage reduction". Round 2 refused this prayer as
     * having "no published magnitudes"; it has them, and both of these have a sink in this tree.
     * The other four effects on its page - the life-point boost, the Debilitate/Bash accuracy, the
     * doubled regeneration and regeneration in combat - are stated as unimplemented in
     * {@code Native950Fortitude} rather than approximated here.
     */
    private static void fortitude(Fixture g) {
        Prayer prayer = g.player.getPrayer();
        g.player.getPrayer().setPrayerBook(true); g.drain();
        g.details.clear();
        // Test-only: the fixture leaves Defence at 1, where a 15% boost rounds to nothing and the
        // check below would pass while proving nothing.
        int restoreDefence = g.player.getSkills().getLevel(Skills.DEFENCE);
        g.player.getSkills().setLevelWithoutRefresh(Skills.DEFENCE, 99);
        int plainDefence = Native950CombatPrayer.level(g.player, Skills.DEFENCE);
        require(plainDefence == 99, "The fixture's Defence level is " + plainDefence + ", not the 99 this check needs");

        g.click(36); // catalogue row 36 -> engine curse 31
        require(prayer.usingPrayer(1, Native950Fortitude.FORTITUDE),
                "Row 36 did not activate Fortitude - round 2 refused it outright: " + g.details);
        require(Native950Fortitude.active(g.player), "Fortitude is on but not seen as active");
        check("prayer-window row 36 activates Fortitude, which round 2 refused with no message at all");

        int boosted = Native950CombatPrayer.level(g.player, Skills.DEFENCE);
        require(boosted == plainDefence + plainDefence * Native950Fortitude.DEFENCE_PERCENT / 100,
                "Fortitude gave Defence " + plainDefence + " -> " + boosted + ", not +15%");
        require(Native950CombatPrayer.level(g.player, Skills.ATTACK)
                        == g.player.getSkills().getLevel(Skills.ATTACK),
                "Fortitude raised a skill other than Defence");
        check("Fortitude raises the Defence level the creature's accuracy roll reads by 15% ("
                + plainDefence + " -> " + boosted + ") and raises nothing else");

        // The reduction itself, over a real blow from the Hill giant.
        int maximum = g.player.getMaxHitpoints();
        g.player.setHitpoints(maximum);
        require(g.combat.attack(g.player, g.npc) == null, "The giant refused the attack");
        int loss = -1;
        for (int step = 0; step < 80 && loss < 0; step++) {
            int before = g.player.getHitpoints();
            g.tick();
            if (g.player.getHitpoints() < before) loss = before - g.player.getHitpoints();
        }
        require(loss > 0, "The giant never landed a blow in 80 ticks");
        int blow = g.profile.exactMaxHit ? g.profile.maxHit
                : com.rs.game.player.combat.rs2.Rs2CombatFormula.scaleDamageForValthyron(g.profile.maxHit / 10);
        // Fortitude's 3% is followed by base Defence's 0.1% per level. This fixture raises the
        // visible level above base XP and deliberately floors LP conversion with round=1.
        int baseDefence=g.player.getSkills().getLevelForXp(Skills.DEFENCE);
        int expected = (int)Math.floor(Native950Fortitude.reduced(blow)*(1-Math.min(99,baseDefence)*.001));
        require(expected < blow, "The giant's " + blow + " blow is too small for a 3% reduction to be visible;"
                + " this check would prove nothing");
        require(loss == expected, "Fortitude reduced the giant's " + blow + " blow to " + loss
                + ", expected " + expected);
        check("Fortitude takes 3% off the Hill giant's " + blow + " blow (" + loss
                + " taken), with no protection prayer involved");

        g.combat.cancelAttack(g.player); g.tick();
        g.click(36);
        require(!prayer.usingPrayer(1, Native950Fortitude.FORTITUDE), "Fortitude did not switch off");
        require(Native950CombatPrayer.level(g.player, Skills.DEFENCE) == plainDefence,
                "Switching Fortitude off did not give the Defence level back");
        check("switching Fortitude off gives the Defence level back and stops the reduction");
        g.player.getSkills().setLevelWithoutRefresh(Skills.DEFENCE, restoreDefence);
        g.player.setHitpoints(maximum);
    }

    private static void deflect(Fixture g) {
        Prayer prayer = g.player.getPrayer();
        g.player.getPrayer().setPrayerBook(true); g.drain();
        g.details.clear();
        g.click(15); // Deflect Melee -> engine curse 13
        require(prayer.usingPrayer(1, 13) && prayer.isMeleeProtecting() && g.details.contains("VARP 3275 " + (1 << 9)), "Row 15 did not activate Deflect Melee (3275 bit 9): " + g.details);
        g.unit = 0.5; // below the 67% deflect rate: every blow deflects; the player's own hits then roll at 0.5 too
        int maximum = g.player.getMaxHitpoints();
        g.player.setHitpoints(maximum);
        require(g.combat.attack(g.player, g.npc) == null, "The demon refused the attack");
        int loss = -1, returned = -1;
        for (int step = 0; step < 60 && loss < 0; step++) {
            int before = g.player.getHitpoints();
            g.tick();
            if (g.player.getHitpoints() < before) {
                loss = before - g.player.getHitpoints();
                for (Hit hit : g.npcHits) if (hit.getLook() == Hit.HitLook.REFLECTED_DAMAGE) returned = hit.getDamage();
            }
        }
        require(loss > 0, "The giant never landed a blow in 60 ticks");
        // combat2 round 2: the #11 max-hit unit is declared on the profile, so the expected blow has
        // to follow it. The Hill giant's row is now one of the wiki-corrected melee rows, whose
        // maximum is the cache's param 641 in exact engine HP and is rolled 0..max directly; the
        // classic old-HP chain (scaleDamageForValthyron(maxHit / 10)) only applies to a legacy row.
        int blow = g.profile.exactMaxHit ? g.profile.maxHit
                : com.rs.game.player.combat.rs2.Rs2CombatFormula.scaleDamageForValthyron(g.profile.maxHit / 10);
        int baseDefence=g.player.getSkills().getLevelForXp(Skills.DEFENCE);
        int protectedBlow=(int)Math.floor((blow/2)*(1-Math.min(99,baseDefence)*.001));
        require(loss == protectedBlow, "Deflect Melee and base Defence did not reduce the giant's " + blow + " blow (lost " + loss + ", expected " + protectedBlow + ")");
        require(returned == blow / 10 && returned >= 1, "The deflected return was " + returned + ", 10% of the unblocked " + blow + " is " + blow / 10);
        require(g.details.contains("VARP 13537 " + g.player.getHitpoints() * 10), "The player's life varp did not follow the halved blow: " + g.details);
        g.combat.cancelAttack(g.player); g.tick();
        g.click(15);
        g.unit = 1.0;
        check("Deflect Melee halves the Hill giant's " + blow + " blow to " + loss + " and returns 10% of the unblocked blow as a REFLECTED hit of " + returned);
    }

    /** RS3 wiki "Wrath": on death, up to 25 x Prayer level to creatures in a 5x5 area - measured to a large creature's footprint. */
    private static void wrath(Fixture g) {
        Prayer prayer = g.player.getPrayer();
        prayer.setPrayerBook(true); g.drain();
        prayer.restorePrayer(990);
        g.details.clear();
        g.click(32); // Wrath -> engine curse 27
        require(prayer.usingPrayer(1, 27) && g.details.contains("VARP 3275 " + (1 << 17)), "Row 32 did not activate Wrath (3275 bit 17): " + g.details);
        require(Native950CombatPrayer.withinFootprint(g.player, g.npc, 2), "The player is not within the 5x5 of the demon's footprint");
        boolean baseTileWouldMiss = !g.npc.withinDistance(g.player, 2);
        g.player.setHitpoints(1);
        require(g.combat.attack(g.player, g.npc) == null, "The demon refused the attack");
        int blast = -1;
        int expected = 25 * 99 / 10; // the deterministic maximum roll
        for (int step = 0; step < 60 && blast < 0; step++) {
            g.tick();
            for (Hit hit : g.npcHits) if (hit.getLook() == Hit.HitLook.REGULAR_DAMAGE && hit.getDamage() == expected) blast = hit.getDamage();
            if (g.player.isDead()) break;
        }
        require(g.player.isDead(), "The player did not die to the demon at 1 life");
        require(blast == expected, "Wrath did not blast the size-3 demon for " + expected + " (25 x Prayer level 99, engine units)");
        check("dying with Wrath on blasts the size-3 Jungle demon for " + expected + " (footprint distance; its base tile is "
                + (g.npc.getX() - g.player.getX()) + "," + (g.npc.getY() - g.player.getY()) + " away" + (baseTileWouldMiss ? ", which a base-tile 5x5 would have missed" : "") + ")");
    }

    // ------------------------------------------------------------------ fixture

    private static Native950Content content() {
        Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
        return new Native950Content(catalog, bank);
    }

    /** IF_BUTTON 1..10 opcodes in option order, as Native950Actions decodes them. */
    private static final int[] BUTTON_OPCODES = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};

    private static InterfaceAction action(int interfaceId, int component, int slot, int option) {
        int hash = interfaceId << 16 | component, item = -1;
        return (InterfaceAction) com.rs.network.protocol.modern950.Native950Actions.decode(BUTTON_OPCODES[option - 1],
                new byte[] {(byte) (item >> 16), (byte) (item >> 8), (byte) item, (byte) (hash >> 16),
                        (byte) (hash >> 24), (byte) hash, (byte) (hash >> 8), (byte) (slot >> 8), (byte) slot});
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static final class Fixture implements AutoCloseable {
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[] {9, 5, 0, 3}), new Native950Isaac(new int[] {59, 55, 50, 53}), Thread.currentThread());
        final Native950Isaac cipher = new Native950Isaac(new int[] {59, 55, 50, 53});
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Native950EntityFrames entityFrames = new Native950EntityFrames();
        final Native950NpcViewport view = new Native950NpcViewport();
        final List<ServerPacket> packets = new ArrayList<ServerPacket>();
        final List<String> details = new ArrayList<String>();
        final List<Hit> npcHits = new ArrayList<Hit>();
        final List<Hit> playerHits = new ArrayList<Hit>();
        double unit = 1.0;
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
            public boolean accurate(long attack, long defence) { return true; }
            public int damage(int maximum) { return maximum; }
            public double unit() { return unit; }
        });
        final NPC npc; final Player player; final Native950NpcCombatProfile profile; final Native950Interactions input;
        int preX, preY, prePlane;

        Fixture(int id, WorldTile home, int weapon) {
            World.getRegion(home.getRegionId(), true);
            require(World.isFloorFree(home.getPlane(), home.getX(), home.getY(), 1), "NPC fixture home is blocked: " + id);
            profile = Native950NpcCombatCatalog.fromRunningCache(id);
            require(profile != null && profile.attackStyle == Native950CombatStyles.MELEE, "Missing melee profile for fixture " + id);
            npc = NPC.createNative950(id, home, profile.size); World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc); require(combat.supports(npc), "Actual profile was not admitted: " + id);
            WorldTile start = adjacent(home, npc.getSize());
            require(World.isFloorFree(start.getPlane(), start.getX(), start.getY(), 1), "Player fixture floor is blocked");
            player = Player.createNative950("curseprobe", start, channel); player.setActive(true); player.setRunning(true);
            Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            // The router seeds the starter kit into an empty character; the test weapon goes on afterwards.
            input = new Native950Interactions(player, channel, content());
            input.bootstrap(); drain();
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(weapon, 1));
            player.getAppearence().generateAppearenceData();
            combat.attach(player);
            Native950World.SceneConfig scene = new Native950World.SceneConfig(start.getX(), start.getY(), start.getPlane(), 1, 7, 0, 0, 0);
            for (Native950Packets.Packet packet : entityFrames.admit(player, scene, Collections.singletonList(player))) channel.write(packet);
            view.synchronize(player, channel, 7, false, Collections.singletonList(npc)); drain();
            // Test-only levels: 99 Prayer for every row, 99 Attack/Strength so a blow is worth healing from.
            player.getSkills().setXp(Skills.PRAYER, Skills.getXPForLevel(Skills.PRAYER, 99)); player.getSkills().set(Skills.PRAYER, 99);
            player.getSkills().setLevelWithoutRefresh(Skills.ATTACK, 99); player.getSkills().setLevelWithoutRefresh(Skills.STRENGTH, 99);
            player.getPrayer().setPrayerpoints(990);
            resetMasks(); drain(); packets.clear(); details.clear();
            preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
        }

        /** A prayer-window row click through the real router, then the tick that applies it. */
        void click(int row) {
            require(input != null, "No router");
            input.handle(action(Native950PrayerBook.BOOK_FACE, Native950PrayerBook.BOOK_SLOTS, row, 1));
            for (int i = 0; i < 2; i++) { player.processEntity(); WorldTasksManager.processTasks(); player.resetMasks(); drain(); }
        }

        /** One real combat tick: movement, damage commit, scheduled tasks, viewer frames. */
        void tick() {
            ticks++; preX = player.getX(); preY = player.getY(); prePlane = player.getPlane();
            combat.beforeMovement(); player.processMovement(); npc.processNative950Movement(); combat.afterMovement();
            WorldTasksManager.processTasks();
            npcHits.clear(); npcHits.addAll(npc.getNextHits());
            playerHits.clear(); playerHits.addAll(player.getNextHits());
            List<Player> players = Collections.singletonList(player); entityFrames.beginFrames(players);
            entityFrames.encode(new Native950Frames.Frame(player, channel, players, Collections.singletonList(npc), null, false, 7, preX, preY, prePlane));
            view.synchronize(player, channel, 7, false, Collections.singletonList(npc)); channel.write(Native950Packets.tickEnd()); drain();
            resetMasks();
        }
        void resetMasks() { player.resetMasks(); npc.resetMasks(); }
        int count(ServerPacket kind) { int c = 0; for (ServerPacket p : packets) if (p == kind) c++; return c; }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Transport did not encode bytes"); ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unknown encrypted opcode " + opcode);
                    int size = kind.size(); if (size == -1) size = bytes.readUnsignedByte(); else if (size == -2) size = bytes.readUnsignedShort();
                    require(size >= 0 && size <= bytes.readableBytes(), "Truncated native frame " + kind);
                    byte[] body = new byte[size]; bytes.readBytes(body); packets.add(kind); frames++;
                    String detail = describe(kind, body); if (detail != null) details.add(detail);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException(); require(channel.isActive() && transport.terminalFailure() == null, "Transport failed");
        }
        private static String describe(ServerPacket kind, byte[] b) {
            if (kind == ServerPacket.VARP_LARGE) {    // id ushortle128, value intv1
                int id = (b[1] & 255) << 8 | ((b[0] & 255) - 128 & 255);
                return "VARP " + id + " " + ((b[4] & 255) << 24 | (b[5] & 255) << 16 | (b[2] & 255) << 8 | (b[3] & 255));
            }
            if (kind == ServerPacket.VARP_SMALL) return "VARP " + ((b[1] & 255) << 8 | ((b[2] & 255) - 128 & 255)) + " " + b[0];
            if (kind == ServerPacket.VARBIT_SMALL) return "VARBIT " + ((b[1] & 255) | (b[2] & 255) << 8) + " " + ((b[0] & 255) - 128 & 255);
            if (kind == ServerPacket.VARBIT_LARGE) return "VARBIT " + ((b[4] & 255) | (b[5] & 255) << 8) + " " + ((b[0] & 255) << 24 | (b[1] & 255) << 16 | (b[2] & 255) << 8 | (b[3] & 255));
            return null;
        }
        public void close() {
            combat.detach(player); combat.clear(); entityFrames.release(player); view.close();
            World.removeNative950Player(player); World.removeNative950Npc(npc); channel.finishAndReleaseAll();
        }
    }

    private static WorldTile clearHome(int size) {
        World.getRegion(12850, true);
        for (int x = 3252; x <= 3260; x++) for (int y = 3234; y <= 3242; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            if (Native950MeleeReach.clearFootprint(tile, size) && !Native950MeleeReach.contactTiles(tile, size).isEmpty()) return tile;
        }
        throw new AssertionError("No clear actual950 test footprint for size " + size);
    }
    private static WorldTile adjacent(WorldTile home, int size) {
        List<WorldTile> tiles = Native950MeleeReach.contactTiles(home, size);
        if (!tiles.isEmpty()) return tiles.get(0);
        throw new AssertionError("Actual NPC home has no clear cardinal attack tile");
    }
    private static void require(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
}
