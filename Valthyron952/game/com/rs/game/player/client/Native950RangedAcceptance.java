package com.rs.game.player.client;

import com.rs.Settings;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCDropsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Ranged acceptance: the cache-derived weapon and ammunition tables, the wiki
 * ammunition compatibility rules, chargebows, the ammunition damage cap, retail accuracy and
 * loadout damage, attack rates and ranges, dual wielding, ammunition recovery, the chinchompa
 * explosion and the on-kill Ranged experience split.
 *
 * <p>Runs against the read-only 950 cache on the native world owner thread. No listener, no
 * authentication and no account file is touched.</p>
 */
public final class Native950RangedAcceptance {
    private static int checks;

    private Native950RangedAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950RangedAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Probe requires a fresh isolated JVM");
            NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init(); NPCDropsDataParser.init();
            weaponTable();
            refusedRows();
            ammunitionTable();
            ammunitionRules();
            chargebows();
            damageAndAccuracy();
            levelGates();
            cadenceRows();
            reachRows();
            dualWielding();
            ammunitionRecovery();
            chinchompaExplosion();
            experienceOnKill();
            trainingRoute();
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Ephemeral registry cleanup failed");
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        System.out.println("PASS ranged fourth pass: " + checks + " actual-cache checks.");
        System.out.println("LIMIT: this base-weapon suite does not verify ability or special-attack effects,"
                + " no enchanted-bolt or bane effects, no equipment degradation, and the Ava's device"
                + " level-50 passive needs quest state this server does not model.");
    }

    // ---------------------------------------------------------------- tables

    private static void weaponTable() {
        Native950RangedWeapons.verifyCacheBindings();
        List<Native950RangedAssets.Weapon> rows = Native950RangedAssets.weapons();
        require(rows.size() > 750, "Ranged weapon table lost rows: " + rows.size());
        int main = 0, off = 0, two = 0;
        java.util.Map<String, Integer> families = new java.util.TreeMap<String, Integer>();
        for (Native950RangedAssets.Weapon row : rows) {
            if (row.hand == Native950MeleeFormulas.MAIN_HAND) main++;
            else if (row.hand == Native950MeleeFormulas.OFF_HAND) off++;
            else two++;
            Integer had = families.get(row.family);
            families.put(row.family, had == null ? 1 : had + 1);
        }
        require(main > 0 && off > 0 && two > 0, "Ranged weapon table lost a handedness");
        for (String family : new String[]{"arrow", "charge", "bolt", "thrown", "powered", "chinchompa"})
            require(families.containsKey(family), "Ranged weapon table lost the " + family + " family");
        // Spot rows straight out of resources/native950/ranged-weapons-950.tsv.
        profile(841, "Shortbow", Native950RangedFormulas.FAMILY_ARROW, Native950MeleeFormulas.TWO_HAND, 5, 7, 5, 150, 439);
        profile(839, "Longbow", Native950RangedFormulas.FAMILY_ARROW, Native950MeleeFormulas.TWO_HAND, 6, 9, 5, 150, 638);
        profile(861, "Magic shortbow", Native950RangedFormulas.FAMILY_ARROW, Native950MeleeFormulas.TWO_HAND, 5, 7, 75, 1694, 6581);
        // Dark bow: "Slowest" 12 ticks; the third pass clamped every weapon at 10 (Attack rate).
        profile(11235, "Dark bow", Native950RangedFormulas.FAMILY_ARROW, Native950MeleeFormulas.TWO_HAND, 12, 9, 70, 1486, 8925);
        profile(19830, "Chargebow", Native950RangedFormulas.FAMILY_CHARGE, Native950MeleeFormulas.TWO_HAND, 5, 7, 1, 150, 919);
        profile(32228, "Crystal bow", Native950RangedFormulas.FAMILY_CHARGE, Native950MeleeFormulas.TWO_HAND, 5, 9, 70, 1486, 12863);
        profile(9174, "Bronze crossbow", Native950RangedFormulas.FAMILY_BOLT, Native950MeleeFormulas.MAIN_HAND, 4, 7, 5, 150, 0);
        profile(25881, "Off-hand bronze crossbow", Native950RangedFormulas.FAMILY_BOLT, Native950MeleeFormulas.OFF_HAND, 4, 7, 5, 150, 0);
        // One-handed crossbows carry no damage of their own (the bolts do); two-handed ones do.
        profile(25932, "Dragon 2h crossbow", Native950RangedFormulas.FAMILY_BOLT, Native950MeleeFormulas.TWO_HAND, 6, 7, 60, 1132, 7650);
        profile(806, "Bronze dart", Native950RangedFormulas.FAMILY_THROWN, Native950MeleeFormulas.MAIN_HAND, 4, 4, 1, 150, 480);
        profile(25909, "Off-hand bronze dart", Native950RangedFormulas.FAMILY_THROWN, Native950MeleeFormulas.OFF_HAND, 4, 4, 1, 110, 480);
        profile(825, "Bronze javelin", Native950RangedFormulas.FAMILY_THROWN, Native950MeleeFormulas.MAIN_HAND, 6, 5, 1, 150, 745);
        profile(10033, "Chinchompa", Native950RangedFormulas.FAMILY_CHINCHOMPA, Native950MeleeFormulas.MAIN_HAND, 5, 9, 50, 732, 5513);
        profile(48095, "Bone blowpipe", Native950RangedFormulas.FAMILY_POWERED, Native950MeleeFormulas.TWO_HAND, 4, 6, 50, 850, 7200);
        profile(32231, "Crystal chakram", Native950RangedFormulas.FAMILY_POWERED, Native950MeleeFormulas.MAIN_HAND, 5, 7, 70, 1486, 8575);
        profile(44178, "Vanquish (ranged)", Native950RangedFormulas.FAMILY_POWERED, Native950MeleeFormulas.TWO_HAND, 6, 7, 75, 1694, 16763);
        System.out.println("PASS ranged weapon table: " + rows.size() + " pinned base rows (" + main + " main hand, "
                + off + " off hand, " + two + " two handed) " + families + " all resolve from the cache");
    }

    private static void profile(int id, String name, int family, int hand, int speed, int range, int tier,
            int accuracy, int damage643) {
        Native950RangedWeapons.Profile p = Native950RangedWeapons.resolve(id);
        require(p != null, "Unresolved ranged weapon " + id);
        require(name.equals(p.name), "Wrong name for " + id + ": " + p.name);
        require(p.family == family && p.hand == hand && p.speed == speed && p.range == range
                && p.tier == tier && p.accuracy == accuracy && p.damage643 == damage643,
                "Ranged weapon profile mismatch for " + id + ": " + p);
        checks++;
    }

    private static void refusedRows() {
        // Cosmetic and removed rows carry no attack rate, range or damage tier at all.
        for (int notAWeapon : new int[]{40993, 24456, 25438, 25435}) {
            require(Native950RangedWeapons.resolve(notAWeapon) == null,
                    "Stat-less row accepted as a ranged weapon: " + notAWeapon);
            checks++;
        }
        // Melee weapons, armour and plain items are refused outright.
        for (int other : new int[]{1205, 45528, 1129, 995, 882}) {
            require(Native950RangedWeapons.resolve(other) == null,
                    "Non-ranged item accepted as a ranged weapon: " + other);
            checks++;
        }
        // The melee resolver must not claim a bow, and the ranged one must not claim a scimitar.
        require(!Native950MeleeWeapons.isMeleeWeapon(841) && !Native950RangedWeapons.isRangedWeapon(45528),
                "The melee and ranged resolvers overlap");
        checks++;
        System.out.println("PASS refusals: stat-less rows, melee weapons, armour and ammunition never fight as ranged weapons");
    }

    private static void ammunitionTable() {
        List<Native950RangedAssets.Ammunition> rows = Native950RangedAssets.ammunition();
        require(rows.size() > 200, "Ranged ammunition table lost rows: " + rows.size());
        // Ammunition damage is 96 x tier in cache param 643 units, which is the wiki tier column:
        // bronze arrow 48.0 = tier 5, rune arrow 480.0 = tier 50, primal arrow 960.0 = tier 100.
        round(882, "Bronze arrow", Native950RangedFormulas.KIND_ARROW, 480);
        round(892, "Rune arrow", Native950RangedFormulas.KIND_ARROW, 4800);
        round(58036, "Primal arrow", Native950RangedFormulas.KIND_ARROW, 9600);
        round(4160, "Broad arrow", Native950RangedFormulas.KIND_ARROW, 5280);
        round(877, "Bronze bolts", Native950RangedFormulas.KIND_BOLT, 480);
        round(9144, "Rune bolts", Native950RangedFormulas.KIND_BOLT, 4800);
        round(8882, "Bone bolts", Native950RangedFormulas.KIND_BOLT, 2688);
        round(4740, "Bolt rack", Native950RangedFormulas.KIND_BOLT, 6720);
        round(24116, "Bakriminel bolts", Native950RangedFormulas.KIND_BOLT, 7200);
        // Rows whose cache name does not say what they are (ranged-ammunition-rules-950.tsv).
        round(4773, "Bronze brutal", Native950RangedFormulas.KIND_ARROW, 480);
        round(15243, "Hand cannon shot", Native950RangedFormulas.KIND_BOLT, 7200);
        round(35705, "Blisterwood stakes (ammo)", Native950RangedFormulas.KIND_BOLT, 6720);
        round(35989, "Wyvern spines", Native950RangedFormulas.KIND_BOLT, 8160);
        round(10145, "Harralander tar", Native950RangedFormulas.KIND_BOLT, 6720);
        // Legacy poisoned variants are declined (Weapon poison). The cache has no poison flag - its
        // param 31 marks untradeable and bound rows such as the Dungeoneering "(b)" arrows - so the
        // rule is the name suffix, and the bound rows keep working.
        for (int poisoned : new int[]{883, 885, 5616, 878, 9286, 9306}) {
            require(Native950RangedAmmunition.resolve(poisoned) == null,
                    "Legacy poisoned ammunition accepted: " + poisoned);
            checks++;
        }
        for (int poisonedThrown : new int[]{812, 870, 5628, 5633}) {
            require(Native950RangedWeapons.resolve(poisonedThrown) == null,
                    "Legacy poisoned thrown weapon accepted: " + poisonedThrown);
            checks++;
        }
        require(Native950RangedAmmunition.resolve(15947) != null,
                "Dungeoneering bound arrows must still be ammunition (param 31 is not a poison flag)");
        require(Native950RangedAmmunition.resolve(22336) != null, "Clan arrows must still be ammunition");
        require(Native950RangedWeapons.resolve(15597) != null,
                "Kayle's chargebow carries param 31 = 1 and must still be a weapon");
        checks += 3;
        // Arrowheads, bolt tips and non-ammunition rows are not ammunition.
        for (int notAmmunition : new int[]{39, 9375, 995, 841})
            require(Native950RangedAmmunition.resolve(notAmmunition) == null,
                    "Non-ammunition row accepted: " + notAmmunition);
        checks++;
        System.out.println("PASS ammunition table: " + rows.size()
                + " pinned slot-13 rows; damage is 96 x tier and poisoned variants are declined");
    }

    private static void round(int id, String name, int kind, int damage643) {
        Native950RangedAmmunition.Round r = Native950RangedAmmunition.resolve(id);
        require(r != null, "Unresolved ammunition " + id);
        require(name.equals(r.name) && r.kind == kind && r.damage643 == damage643,
                "Ammunition mismatch for " + id + ": " + r);
        checks++;
    }

    // ---------------------------------------------------------------- compatibility

    private static void ammunitionRules() {
        // Ordinary bows take arrows, ordinary crossbows take bolts, and never the other way round.
        accepts(841, 882, true); accepts(841, 892, true); accepts(841, 877, false);
        accepts(9185, 9144, true); accepts(9185, 882, false);
        accepts(25881, 877, true); accepts(25932, 9144, true);
        // Ogre bows fire only ogre and brutal arrows, and nothing else fires those (Ogre bow).
        accepts(2883, 2866, true); accepts(2883, 4773, true); accepts(2883, 892, false);
        accepts(4827, 4803, true); accepts(841, 2866, false); accepts(841, 4773, false);
        // Coral crossbow (Coral crossbow), Hunters' crossbow (Hunters' crossbow).
        accepts(24303, 24304, true); accepts(24303, 877, false); accepts(9185, 24304, false);
        accepts(10156, 10158, true); accepts(10156, 10159, true); accepts(10156, 9144, false);
        accepts(9185, 10158, false);
        // Dorgeshuun: bone, barbed and bare metal up to iron; Zanik's also fires ordinary bolts.
        accepts(8880, 8882, true); accepts(8880, 877, true); accepts(8880, 9140, true);
        accepts(8880, 879, false); accepts(8880, 9144, false);
        accepts(14684, 8882, true); accepts(14684, 9144, true); accepts(9185, 8882, false);
        // Hand cannon, stake-thrower and the salamander tars.
        accepts(15241, 15243, true); accepts(15241, 9144, false); accepts(9185, 15243, false);
        accepts(35703, 35705, true); accepts(35703, 9144, false);
        accepts(10149, 10142, true); accepts(10149, 10145, false);
        accepts(10148, 10145, true); accepts(10148, 10142, false); accepts(9185, 10145, false);
        // Bolt racks only in the Karil's weapons, and those fire nothing else (Bolt rack).
        accepts(4734, 4740, true); accepts(25918, 4740, true); accepts(25895, 4740, true);
        accepts(4734, 9144, false); accepts(9185, 4740, false);
        // Wyvern spines and bakriminel bolts need no special crossbow (Wyvern spines).
        accepts(9185, 35989, true); accepts(9185, 24116, true);
        // Poisoned ammunition is never accepted.
        accepts(841, 883, false); accepts(9185, 878, false);
        System.out.println("PASS ammunition rules: every exclusive pair the wiki documents, in both directions");
    }

    private static void accepts(int weapon, int ammo, boolean expected) {
        Native950RangedWeapons.Profile p = Native950RangedWeapons.resolve(weapon);
        require(p != null, "Unresolved weapon in the compatibility matrix: " + weapon);
        require(Native950RangedAmmunition.accepts(p, ammo) == expected,
                "Weapon " + weapon + " + ammunition " + ammo + " must be " + expected);
        checks++;
    }

    private static void chargebows() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            setSkill(player, Skills.RANGE, 99);
            equip(player, Equipment.SLOT_WEAPON, 19830);      // Chargebow, tier 1, no ammunition
            Native950RangedLoadout loadout = Native950RangedLoadout.of(player);
            require(loadout != null && loadout.costRefusal(player) == null,
                    "A chargebow must fire with an empty ammunition slot");
            require(loadout.ammunition == null && loadout.ammunitionDamage() == 0,
                    "An empty ammunition slot must add no damage");
            checks += 2;
            // Equipped arrows are still consumed and still cap at the lower tier.
            equip(player, Equipment.SLOT_ARROWS, 892);        // Rune arrow, damage 480.0
            loadout = Native950RangedLoadout.of(player);
            require(loadout.ammunition != null && loadout.ammunitionDamage()
                    == Native950RangedFormulas.AMMUNITION_DAMAGE_PER_TIER,
                    "A tier-1 chargebow must cap rune arrows at tier 1: " + loadout.ammunitionDamage());
            checks++;
            // Bolts in the slot are not arrows: the bow simply fires on its own ammunition.
            equip(player, Equipment.SLOT_ARROWS, 9144);
            loadout = Native950RangedLoadout.of(player);
            require(loadout.ammunition == null && loadout.costRefusal(player) == null,
                    "A chargebow must ignore bolts rather than refuse to fire");
            checks++;
            // Every chargebow the wiki lists resolves without an ammunition requirement.
            for (int bow : new int[]{19830, 15597, 23043, 18373, 32228, 32653, 20171, 39053, 37632, 37912}) {
                Native950RangedWeapons.Profile p = Native950RangedWeapons.resolve(bow);
                require(p != null && p.family == Native950RangedFormulas.FAMILY_CHARGE && !p.needsAmmunition(),
                        "Chargebow " + bow + " still demands ammunition: " + p);
                checks++;
            }
            System.out.println("PASS chargebows: fire with an empty slot, consume equipped arrows and cap at the lower tier");
        } finally { channel.finishAndReleaseAll(); }
    }

    // ---------------------------------------------------------------- formulas

    private static void damageAndAccuracy() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            for (int skill : new int[]{Skills.RANGE, Skills.DEFENCE, Skills.MAGIC, Skills.AGILITY,
                    Skills.FIREMAKING, Skills.HITPOINTS}) setSkill(player, skill, 99);
            equip(player, Equipment.SLOT_WEAPON, 861);        // Magic shortbow, 5 ticks, damage 658.1
            equip(player, Equipment.SLOT_ARROWS, 892);        // Rune arrow, damage 480.0
            Native950RangedLoadout loadout = Native950RangedLoadout.of(player);
            // Weapon 658.1 + arrows 480.0 + two-handed fast skill bonus 3.125 x 99 x 1.5 = 1602.1625.
            require(near(loadout.loadoutDamage(loadout.main), 658.1 + 480.0 + 3.125 * 99 * 1.5),
                    "Magic shortbow loadout damage at Ranged 99: " + loadout.loadoutDamage(loadout.main));
            checks++;
            // The shortbow is tier 5, so the same rune arrows only add tier-5 damage (48.0).
            equip(player, Equipment.SLOT_WEAPON, 841);
            loadout = Native950RangedLoadout.of(player);
            require(loadout.ammunitionDamage() == 480 && near(loadout.loadoutDamage(loadout.main),
                    43.9 + 48.0 + 3.125 * 99 * 1.5), "Shortbow must cap rune arrows at tier 5: "
                    + loadout.loadoutDamage(loadout.main));
            checks++;
            // A one-handed crossbow carries no damage of its own: the bolts carry all of it.
            equip(player, Equipment.SLOT_WEAPON, 9185);       // Rune crossbow, 4 ticks, damage 0
            equip(player, Equipment.SLOT_ARROWS, 9144);       // Rune bolts, damage 480.0
            loadout = Native950RangedLoadout.of(player);
            require(near(loadout.loadoutDamage(loadout.main), 480.0 + 2.5 * 99),
                    "Rune crossbow loadout damage: " + loadout.loadoutDamage(loadout.main));
            checks++;
            // Arrows never touch accuracy (Weapon/Ranged weapons, Arrows).
            int withRune = loadout.accuracy();
            equip(player, Equipment.SLOT_ARROWS, 877);        // Bronze bolts
            require(Native950RangedLoadout.of(player).accuracy() == withRune,
                    "Ammunition must not change accuracy");
            require(withRune == Native950MeleeFormulas.accuracy(99, 850, 0),
                    "Rune crossbow accuracy must be f(99) + 850: " + withRune);
            checks += 2;
            // Ranged is strong against magic, so magic armour costs 1.5x and melee armour 0.8x
            // (Hit chance, Equipment penalty).
            equip(player, Equipment.SLOT_HAT, 579);           // Wizard hat, magic class
            Native950MeleeGear.Summary gear = Native950MeleeGear.summarise(player, Native950MeleeFormulas.CLASS_RANGED);
            double wizard = Native950CacheItems.definition(579).getCSOpcode(2870, 0) / 10.0;
            require(near(gear.wrongClassPenalty, 1.5 * wizard), "Magic-class penalty against Ranged: " + gear.wrongClassPenalty);
            checks++;
            equip(player, Equipment.SLOT_HAT, 45539);         // Rune full helm, melee class
            gear = Native950MeleeGear.summarise(player, Native950MeleeFormulas.CLASS_RANGED);
            double rune = Native950CacheItems.definition(45539).getCSOpcode(2870, 0) / 10.0;
            require(near(gear.wrongClassPenalty, 0.8 * rune), "Melee-class penalty against Ranged: " + gear.wrongClassPenalty);
            checks++;
            equip(player, Equipment.SLOT_HAT, 2581);          // Robin Hood hat, ranged class
            gear = Native950MeleeGear.summarise(player, Native950MeleeFormulas.CLASS_RANGED);
            require(near(gear.wrongClassPenalty, 0), "Ranged-class armour must not be penalised");
            // Robin Hood hat damage bonus 10.0; Ava's accumulator 18.7 (item param 643).
            require(near(gear.strengthBonus, 10.0), "Ranged equipment damage bonus: " + gear.strengthBonus);
            equip(player, Equipment.SLOT_CAPE, 10499);
            gear = Native950MeleeGear.summarise(player, Native950MeleeFormulas.CLASS_RANGED);
            require(near(gear.strengthBonus, 10.0 + 18.7), "Ava's accumulator damage bonus: " + gear.strengthBonus);
            checks += 3;
            // The ammunition slot never doubles as an equipment damage bonus.
            equip(player, Equipment.SLOT_ARROWS, 892);
            require(near(Native950MeleeGear.summarise(player, Native950MeleeFormulas.CLASS_RANGED).strengthBonus,
                    10.0 + 18.7), "Equipped ammunition must not be counted twice");
            checks++;
            // Hit chance uses the ammunition style as the weakness code: the struct's param 2853
            // (8 arrows, 9 bolts, 10 thrown) is the same code space as the creature's param 2848.
            Native950NpcCombatProfile unicorn = Native950NpcCombatCatalog.fromRunningCache(UNICORN);
            require(unicorn != null && unicorn.weaknessType == 8
                    && unicorn.combatClass == Native950MeleeFormulas.CLASS_MELEE,
                    "The unicorn's arrow weakness changed in this cache");
        require(Native950RangedWeapons.resolve(861).attackType == 8
                && Native950RangedWeapons.resolve(9185).attackType == 9
                && Native950RangedWeapons.resolve(806).attackType == 10
                && Native950RangedWeapons.resolve(10033).attackType == 10,
                "The weapon struct's ammunition style is no longer 8 arrows / 9 bolts / 10 thrown");
            // Arrows match the weakness (90); bolts are ranged against a melee creature, which
            // ranged beats, so they take the strong-class affinity (50).
            int arrowAffinity = Native950MeleeFormulas.affinity(unicorn.weaknessType, unicorn.combatClass,
                    Native950MeleeFormulas.CLASS_RANGED, 8, unicorn.affinities());
            int boltAffinity = Native950MeleeFormulas.affinity(unicorn.weaknessType, unicorn.combatClass,
                    Native950MeleeFormulas.CLASS_RANGED, 9, unicorn.affinities());
            require(arrowAffinity == 90 && boltAffinity == 50,
                    "Unicorn affinities: arrows " + arrowAffinity + ", bolts " + boltAffinity);
            // The hit chance really does follow the affinity when the target's armour bites.
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, null);
            player.getEquipment().getItems().set(Equipment.SLOT_CAPE, null);
            setSkill(player, Skills.RANGE, 1);
            equip(player, Equipment.SLOT_WEAPON, 841);
            equip(player, Equipment.SLOT_ARROWS, 882);
            Native950RangedLoadout weak = Native950RangedLoadout.of(player);
            require(near(weak.hitChance(weak.main, unicorn), 90 * weak.accuracy()
                    / (100.0 * Native950MeleeFormulas.armourRating(unicorn.cacheArmour, unicorn.defenceLevel))),
                    "Hit chance must be affinity x accuracy / armour rating: " + weak.hitChance(weak.main, unicorn));
            setSkill(player, Skills.RANGE, 99);
            checks += 3;
            System.out.println("PASS weakness: the unicorn's arrow weakness gives 90 affinity to arrows, 50 to bolts");
            System.out.println("PASS damage and accuracy: weapon + capped ammunition + skill and equipment bonuses,"
                    + " arrows never touching accuracy, and the 1.5x/0.8x wrong-class penalty from a ranged point of view");
        } finally { channel.finishAndReleaseAll(); }
    }

    private static void levelGates() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            equip(player, Equipment.SLOT_WEAPON, 861);        // Magic shortbow needs Ranged 80
            setSkill(player, Skills.RANGE, 79);
            require(refused(player) != null, "Magic shortbow was usable at Ranged 79");
            setSkill(player, Skills.RANGE, 80);
            require(refused(player) == null, "Magic shortbow was refused at Ranged 80");
            checks += 2;
            equip(player, Equipment.SLOT_WEAPON, 32228);      // Crystal bow: Ranged 70 and Agility 50
            setSkill(player, Skills.RANGE, 70);
            require(refused(player) != null, "Crystal bow ignored its Agility requirement");
            setSkill(player, Skills.AGILITY, 50);
            require(refused(player) == null, "Crystal bow was refused at Ranged 70 and Agility 50");
            checks += 2;
            equip(player, Equipment.SLOT_WEAPON, 15241);      // Hand cannon: Ranged 75 and Firemaking 61
            setSkill(player, Skills.RANGE, 75);
            require(refused(player) != null, "Hand cannon ignored its Firemaking requirement");
            setSkill(player, Skills.FIREMAKING, 61);
            require(refused(player) == null, "Hand cannon was refused at Ranged 75 and Firemaking 61");
            checks += 2;
            // Equipped ammunition is checked the same way, per swing.
            setSkill(player, Skills.RANGE, 99);
            equip(player, Equipment.SLOT_WEAPON, 9185);
            equip(player, Equipment.SLOT_ARROWS, 9144);       // Rune bolts need Ranged 50
            setSkill(player, Skills.RANGE, 49);
            require(refused(player) != null, "Rune bolts were usable at Ranged 49");
            setSkill(player, Skills.RANGE, 50);
            require(refused(player) == null, "Rune bolts were refused at Ranged 50");
            checks += 2;
            System.out.println("PASS level gates: Ranged, Agility and Firemaking weapon requirements"
                    + " and the ammunition's own Ranged requirement are enforced per swing");
        } finally { channel.finishAndReleaseAll(); }
    }

    private static String refused(Player player) {
        try { Native950RangedLoadout.of(player); return null; }
        catch (IllegalArgumentException missing) { return missing.getMessage(); }
    }

    // ---------------------------------------------------------------- the loop

    private static void cadenceRows() {
        cadence(841, 882, 5, "shortbow");
        cadence(9185, 9144, 4, "rune crossbow");
        cadence(25932, 9144, 6, "dragon 2h crossbow");
        cadence(11235, 892, 12, "dark bow");
        // r6 combatmath: was "shortbow 5, crossbow 4, two-handed crossbow 6 and dark bow 12 ticks". The cache
        // still stores those param-14 rates (checked below), but the shot is now the Ranged basic attack: "All
        // basic attacks operate on a fixed 1.8 second global cooldown ... individual weapon speeds are no longer
        // functionally relevant" (Basic attacks).
        System.out.println("PASS attack rates: cache param 14 still reads shortbow 5, crossbow 4, two-handed crossbow 6"
                + " and dark bow 12 ticks, and every one of them fires its basic attack every 3 ticks");
    }

    private static void cadence(int weapon, int ammo, int cacheSpeed, String name) {
        try (Fixture f = new Fixture(125)) {
            setSkill(f.player, Skills.RANGE, 99);
            f.tough();
            equip(f.player, Equipment.SLOT_WEAPON, weapon);
            f.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(ammo, 10000));
            require(Native950RangedLoadout.of(f.player).main.speed == cacheSpeed,
                    name + " no longer stores attack rate " + cacheSpeed + " in cache param 14");
            require(f.combat.attack(f.player, f.npc) == null, name + " attack was refused");
            int speed = Native950BasicAttack.TICKS;
            List<Integer> launches=new ArrayList<Integer>(),hits=new ArrayList<Integer>();
            for(int step=1;step<=speed*3+1;step++){
                int before=f.player.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount();
                f.player.resetMasks();f.npc.resetMasks();f.tick();
                if(f.player.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount()<before)launches.add(step);
                if(!f.damage().isEmpty())hits.add(step);
            }
            require(launches.equals(Arrays.asList(1,4,7,10)),name+" must launch/debit ammunition on ticks 1,4,7,10: "+launches);
            // Adjacent shot: MAP_PROJANIM starts at cycle 35, ends at 42; ceil(42/30)=2 ticks.
            require(hits.equals(Arrays.asList(3,6,9)),name+" must land two ticks after each launch: "+hits);
            checks+=2;
        }
    }

    private static void reachRows() {
        // A bow strikes from its cache range without closing in (Attack range).
        try (Fixture f = new Fixture(125, 7, 0)) {
            setSkill(f.player, Skills.RANGE, 99);
            f.tough();
            equip(f.player, Equipment.SLOT_WEAPON, 841);       // Shortbow, range 7
            f.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 100));
            int startX = f.player.getX();
            require(f.combat.attack(f.player, f.npc) == null, "Ranged attack at seven squares was refused");
            f.tick();
            require(f.player.getX() == startX, "A bow must strike from seven squares without closing in");
            f.landLaunched();
            require(f.damage().size() == 1, "A shortbow must reach seven squares");
            checks += 2;
        }
        // A dart's range is 4, so the same distance forces an approach.
        try (Fixture f = new Fixture(125, 7, 0)) {
            setSkill(f.player, Skills.RANGE, 99);
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(806, 100));
            int startX = f.player.getX();
            require(f.combat.attack(f.player, f.npc) == null, "Thrown attack was refused");
            f.tick();
            require(f.damage().isEmpty() && f.player.getX() < startX,
                    "A range-4 dart must walk in rather than strike from seven squares");
            checks++;
        }
        // Dual wielding takes the shorter of the two ranges (Attack range).
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            setSkill(player, Skills.RANGE, 99);
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(864, 100));   // knife, range 5
            player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, new Item(25909, 100)); // off-hand dart, range 4
            Native950RangedLoadout loadout = Native950RangedLoadout.of(player);
            require(loadout != null && loadout.offhand != null && loadout.range() == 4,
                    "Dual-wield range must be the shorter weapon's: " + (loadout == null ? "none" : loadout.range()));
            checks++;
        } finally { channel.finishAndReleaseAll(); }
        System.out.println("PASS attack ranges: cache param 13 per weapon and the shorter range when dual wielding");
    }

    private static void dualWielding() {
        // A main-hand and an off-hand crossbow share the ammunition slot, one bolt per shot.
        try (Fixture f = new Fixture(125)) {
            setSkill(f.player, Skills.RANGE, 99);
            f.tough();
            equip(f.player, Equipment.SLOT_WEAPON, 9185);      // Rune crossbow
            equip(f.player, Equipment.SLOT_SHIELD, 25891);     // Off-hand rune crossbow
            f.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(9144, 100));
            Native950RangedLoadout loadout = Native950RangedLoadout.of(f.player);
            require(loadout != null && loadout.offhand != null, "The off-hand crossbow was not recognised");
            Native950NpcCombatProfile target = f.npc.getNative950CombatProfile();
            require(f.combat.attack(f.player, f.npc) == null, "Dual-wield ranged attack was refused");
            f.tick();
            f.landLaunched();
            List<Integer> damage = f.damage();
            // r6 combatmath: was "two hit splats, two bolts for two shots" from the Legacy auto-attack of each
            // hand. The swing is now the Ranged basic attack: ONE shot per 1.8 s whose ability damage holds
            // both hands, AD = AD_mh + AD_oh with a = the ammunition tier (Ability damage, Ranged tab), at
            // 90%-110% (Ranged (ability)); the pinned roll (unit 1.0) is the top, 110%, x hit chance.
            double f99 = 145.0 * Math.log1p(0.6 * 99 / 145.0) / Math.log(1.6);
            int a = loadout.ammunition.tier;
            double mh = Math.floor(2.5 * f99) + Math.floor(9.6 * Math.min(loadout.main.tier, a) + loadout.gear.strengthBonus);
            double oh = Math.floor(0.5 * (Math.floor(2.5 * f99) + Math.floor(9.6 * Math.min(loadout.offhand.tier, a) + loadout.gear.strengthBonus)));
            Native950AbilityLoadout basic = Native950AbilityLoadout.basic(f.player, Native950MeleeCombat.loadout(f.player),
                    target, target.defenceLevel);
            require(basic != null && basic.dualWield && Math.abs(basic.base - (mh + oh)) < 1e-9,
                    "Dual-wield ranged ability damage must be AD_mh + AD_oh = " + (mh + oh) + ", was " + (basic == null ? "none" : basic.base));
            int expected = (int) Math.floor((mh + oh) * 1.10 * Native950MeleeFormulas.damagePotential(loadout.hitChance(loadout.main, target)) / 10.0);
            require(damage.size() == 1 && damage.get(0) == expected,
                    "Dual wielding must produce ONE basic-attack hit of " + expected + ", saw " + damage);
            require(f.player.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount() == 99,
                    "One basic attack must spend exactly one bolt from the shared slot: "
                            + f.player.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount());
            checks += 3;
            System.out.println("PASS dual wielding: one Ranged basic attack of " + expected + " engine HP (AD "
                    + (int) (mh + oh) + " = " + (int) mh + " main + " + (int) oh + " off hand), one bolt");
        }
        // Thrown weapons empty both stacks; the main hand alone decides when the attack stops.
        try (Fixture f = new Fixture(125)) {
            setSkill(f.player, Skills.RANGE, 99);
            f.tough();
            // Each hand spends its own stack on its own attack rate; the main hand alone decides
            // when the attack stops ("You have run out of thrown weapons.").
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(806, 3));
            f.player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, new Item(25909, 2));
            int darts = f.ground(806), offDarts = f.ground(25909);
            require(f.combat.attack(f.player, f.npc) == null, "Dual-wield thrown attack was refused");
            // r6 combatmath: was run(12) with each hand throwing on its own attack rate. One basic attack
            // every 3 ticks now throws from alternating hands (main, off, main, off, main at ticks 1, 4, 7,
            // 10 and 13), so the fifth and last dart leaves on tick 13.
            f.run(15);
            require(f.player.getEquipment().getItem(Equipment.SLOT_WEAPON) == null
                    && f.player.getEquipment().getItem(Equipment.SLOT_SHIELD) == null,
                    "Both thrown stacks must empty: main "
                            + f.player.getEquipment().getItem(Equipment.SLOT_WEAPON)
                            + ", off " + f.player.getEquipment().getItem(Equipment.SLOT_SHIELD));
            require(f.ground(806) - darts == 3 && f.ground(25909) - offDarts == 2,
                    "Every unbroken thrown weapon must land under the target");
            checks += 2;
        }
        // A ranged off-hand never fights beside a melee main hand, and a two-handed bow has none.
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            for (int skill : new int[]{Skills.RANGE, Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE})
                setSkill(player, skill, 99);
            equip(player, Equipment.SLOT_WEAPON, 841);
            equip(player, Equipment.SLOT_SHIELD, 25891);
            require(Native950RangedLoadout.of(player).offhand == null,
                    "A two-handed bow must suppress the off-hand attack");
            equip(player, Equipment.SLOT_WEAPON, 9185);
            equip(player, Equipment.SLOT_SHIELD, 45529);      // Rune off hand scimitar
            require(Native950RangedLoadout.of(player).offhand == null,
                    "A melee off-hand must not fire alongside a crossbow");
            equip(player, Equipment.SLOT_WEAPON, 9185);
            equip(player, Equipment.SLOT_SHIELD, 25909);      // Off-hand dart, a different family
            require(Native950RangedLoadout.of(player).offhand == null,
                    "An off-hand of another ammunition family must not fire alongside a crossbow");
            checks += 3;
        } finally { channel.finishAndReleaseAll(); }
        System.out.println("PASS handedness: two-handed bows, melee off-hands and mismatched families never dual wield");
    }

    // ---------------------------------------------------------------- ammunition recovery

    private static void ammunitionRecovery() {
        // The pure policy first (Arrows, Bolts, Bolt rack, Chinchompa (weapon)).
        require(Native950RangedShots.fate(882, false, 0.0) == Native950RangedShots.Fate.DESTROYED,
                "A broken arrow must be destroyed");
        require(Native950RangedShots.fate(882, false, 0.99) == Native950RangedShots.Fate.DROPPED,
                "An unbroken arrow must land under the target");
        require(Native950RangedShots.fate(882, true, 0.99) == Native950RangedShots.Fate.RETURNED,
                "An Ava's device must collect an unbroken arrow");
        require(Native950RangedShots.fate(4740, false, 0.99) == Native950RangedShots.Fate.RETURNED,
                "Bolt racks are retrieved even without a device");
        require(Native950RangedShots.fate(4740, false, 0.0) == Native950RangedShots.Fate.DESTROYED,
                "Bolt racks still have the 15 % chance to be destroyed with each shot (Bolt rack)");
        require(Native950RangedShots.fate(15243, false, 0.99) == Native950RangedShots.Fate.RETURNED,
                "Hand cannon shot is kept instead of dropped, even without a device");
        require(Native950RangedShots.fate(15243, false, 0.0) == Native950RangedShots.Fate.DESTROYED,
                "Hand cannon shot still breaks 15 % of the time (Hand cannon shot)");
        require(Native950RangedShots.fate(10145, true, 0.99) == Native950RangedShots.Fate.DESTROYED,
                "Salamander tar is never retrievable");
        require(Native950RangedShots.fate(10145, true, 0.0) == Native950RangedShots.Fate.DESTROYED,
                "Salamander tar is destroyed on a break roll too");
        require(Native950RangedShots.fate(10033, true, 0.99) == Native950RangedShots.Fate.DESTROYED,
                "Chinchompas cannot be retrieved");
        checks += 10;
        // Then the loop: without a device the fired arrows are on the creature's tile.
        try (Fixture f = new Fixture(125)) {
            setSkill(f.player, Skills.RANGE, 99);
            f.tough();
            equip(f.player, Equipment.SLOT_WEAPON, 841);
            f.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10));
            int dropped = f.ground(882);
            require(f.combat.attack(f.player, f.npc) == null, "Recovery fixture rejected the encounter");
            f.run(11);
            int left = f.player.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount();
            // r6 combatmath: was "three shots in eleven ticks" at the shortbow's 5-tick rate. The Ranged basic
            // attack fires every 3 ticks (Basic attacks: "a fixed 1.8 second global cooldown"), so eleven ticks
            // hold four shots (ticks 1, 4, 7 and 10) and four arrows.
            require(left == 6, "Four shots in eleven ticks must spend four arrows, saw " + (10 - left));
            require(f.ground(882) - dropped == 4,
                    "Every unbroken arrow (all four) must land under the target, saw " + (f.ground(882) - dropped));
            checks += 2;
        }
        // With an Ava's accumulator worn the stack never moves.
        try (Fixture f = new Fixture(125)) {
            setSkill(f.player, Skills.RANGE, 99);
            f.tough();
            equip(f.player, Equipment.SLOT_WEAPON, 841);
            equip(f.player, Equipment.SLOT_CAPE, 10499);
            f.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 10));
            int kept = f.ground(882);
            require(f.combat.attack(f.player, f.npc) == null, "Collector fixture rejected the encounter");
            // Launches are 1,4,7,10; the paired projectile finishes at 3,6,9,12 at this range.
            int[] collectorShots = f.run(12);
            require(f.player.getEquipment().getItem(Equipment.SLOT_ARROWS).getAmount() == 10,
                    "An Ava's device must keep every arrow");
            require(f.ground(882) == kept, "An Ava's device must leave nothing on the floor");
            require(collectorShots.length == 4, "The collector fixture must land four shots by tick twelve, landed " + collectorShots.length);
            checks += 3;
        }
        System.out.println("PASS ammunition recovery: 15 % break, the rest under the target,"
                + " Ava's devices collect, bolt racks and hand cannon shot skip the ground drop but"
                + " still break, and tar/chinchompas never return");
    }

    // ---------------------------------------------------------------- chinchompas

    private static void chinchompaExplosion() {
        try (Fixture f = new Fixture(125, 9, 0, 2)) {
            setSkill(f.player, Skills.RANGE, 99);
            f.tough();
            // Hold the impact-centred 3x3 fixture in place while the projectile travels.
            // An unfrozen melee target otherwise walks four squares away from its neighbour.
            f.npc.setFreezeDelay(90);
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(10033, 10));
            require(Native950RangedLoadout.of(f.player) != null, "The chinchompa was not recognised");
            require(f.combat.attack(f.player, f.npc) == null, "Chinchompa attack was refused");
            f.tick();
            require(f.player.getEquipment().getItem(Equipment.SLOT_WEAPON).getAmount() == 9,
                    "One launch must spend exactly one chinchompa");
            f.landLaunched();
            require(f.damage().size() == 1, "The primary target must take one hit: " + f.damage());
            int primary = f.damage().get(0);
            List<Integer> splash = f.damage(f.extra.get(0));
            require(splash.size() == 1, "A neighbouring creature must take the explosion: " + splash);
            require(splash.get(0) >= (int) Math.floor(primary * 0.9) && splash.get(0) <= (int) Math.floor(primary * 1.1),
                    "Splash damage " + splash + " must be 90-110 % of " + primary);
            require(f.damage(f.extra.get(1)).isEmpty(), "A creature outside the 3x3 must not be hit");
            require(f.ground(10033) == 0, "A chinchompa must never land on the floor");
            // A splashed creature turns on the thrower, but it is not the player's own target
            // entry, so stop(player) cannot reset it: without the retire() path it would keep
            // chasing a thrower who has logged out, holding the stale Player for ever.
            require(f.extra.get(0).isNative950CombatEngaged(), "The splashed creature never engaged");
            f.combat.stop(f.player);
            f.player.setActive(false);   // the thrower leaves the world
            f.tick();
            require(!f.extra.get(0).isNative950CombatEngaged(),
                    "A chinchompa splash victim stayed engaged after the thrower left the world");
            f.player.setActive(true);
            checks += 8;
            System.out.println("PASS chinchompas: one throw, a 3x3 explosion at 90-110 % damage,"
                    + " one chinchompa spent and nothing recovered");
        }
        // The Ranged level gate still applies to each chinchompa tier.
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new Item(10034, 5));
            setSkill(player, Skills.RANGE, 54);
            require(refused(player) != null, "Red chinchompa was usable at Ranged 54");
            setSkill(player, Skills.RANGE, 55);
            require(refused(player) == null, "Red chinchompa was refused at Ranged 55");
            checks += 2;
        } finally { channel.finishAndReleaseAll(); }
    }

    // ---------------------------------------------------------------- experience

    private static void experienceOnKill() {
        double rate = 1.0; // native play is 1x (exact wiki XP)
        try (Fixture f = new Fixture(12353)) {
            setSkill(f.player, Skills.RANGE, 1);
            setSkill(f.player, Skills.HITPOINTS, 99);
            f.player.setHitpoints(f.player.getMaxHitpoints());
            equip(f.player, Equipment.SLOT_WEAPON, 841);
            f.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 1000));
            double rangedBefore = f.player.getSkills().getXp(Skills.RANGE);
            double defenceBefore = f.player.getSkills().getXp(Skills.DEFENCE);
            double attackBefore = f.player.getSkills().getXp(Skills.ATTACK);
            double constitutionBefore = f.player.getSkills().getXp(Skills.HITPOINTS);
            int fullHp = f.npc.getHitpoints();
            require(f.combat.attack(f.player, f.npc) == null, "Experience fixture rejected the encounter");
            f.tick();
            f.landLaunched();
            require(!f.damage().isEmpty() && !f.npc.isDead(), "The experience fixture must land a non-lethal hit first");
            require(f.player.getSkills().getXp(Skills.RANGE) == rangedBefore
                    && f.player.getSkills().getXp(Skills.HITPOINTS) == constitutionBefore,
                    "A landed ranged hit must not pay experience before the kill");
            checks += 2;
            for (int i = 0; i < 200 && !f.npc.isDead(); i++) { f.player.resetMasks(); f.npc.resetMasks(); f.tick(); }
            require(f.npc.isDead(), "The goblin never died");
            double pool = fullHp * 10.0 / 20.0;
            require(near(f.player.getSkills().getXp(Skills.RANGE) - rangedBefore, pool / 2 * rate),
                    "Ranged kill experience: " + (f.player.getSkills().getXp(Skills.RANGE) - rangedBefore)
                            + " expected " + pool / 2 * rate);
            require(near(f.player.getSkills().getXp(Skills.DEFENCE) - defenceBefore, pool / 2 * rate),
                    "Defence kill experience: " + (f.player.getSkills().getXp(Skills.DEFENCE) - defenceBefore));
            require(f.player.getSkills().getXp(Skills.ATTACK) == attackBefore, "A ranged kill trained Attack");
            require(near(f.player.getSkills().getXp(Skills.HITPOINTS) - constitutionBefore,
                    Math.floor(pool * 3.3 + 1e-9) / 10.0 * rate),
                    "Constitution kill experience: "
                            + (f.player.getSkills().getXp(Skills.HITPOINTS) - constitutionBefore));
            checks += 4;
            System.out.println("PASS ranged experience: goblin " + fullHp * 10 + " life points -> " + pool
                    + " combat experience split over Ranged and Defence plus "
                    + (Math.floor(pool * 3.3 + 1e-9) / 10.0) + " Constitution, paid once on the kill");
        }
        // Only the selected entries are trained.
        try (Fixture f = new Fixture(12353)) {
            setSkill(f.player, Skills.RANGE, 1);
            setSkill(f.player, Skills.HITPOINTS, 99);
            f.player.setHitpoints(f.player.getMaxHitpoints());
            equip(f.player, Equipment.SLOT_WEAPON, 841);
            f.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS, new Item(882, 1000));
            Native950CombatSettings.select(f.player, "ranged");
            double rangedBefore = f.player.getSkills().getXp(Skills.RANGE);
            double defenceBefore = f.player.getSkills().getXp(Skills.DEFENCE);
            int fullHp = f.npc.getHitpoints();
            require(f.combat.attack(f.player, f.npc) == null, "Selection fixture rejected the encounter");
            for (int i = 0; i < 200 && !f.npc.isDead(); i++) { f.player.resetMasks(); f.npc.resetMasks(); f.tick(); }
            require(f.npc.isDead(), "The goblin never died");
            require(near(f.player.getSkills().getXp(Skills.RANGE) - rangedBefore, fullHp * 10.0 / 20.0 * rate),
                    "A single selected entry must take the whole pool");
            require(f.player.getSkills().getXp(Skills.DEFENCE) == defenceBefore, "An unselected entry was trained");
            checks += 2;
            System.out.println("PASS experience selection: ;;nxt combatxp ranged gives Ranged 100 % of the pool");
        }
    }

    // ---------------------------------------------------------------- dev route

    private static void trainingRoute() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("ranged4-kit", Native950RangedTraining.FIELD, channel);
            player.setActive(true);
            Native950Containers containers = new Native950Containers(player,
                    new Native950ItemCatalog(java.util.Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
            Native950Skilling.attach(player, containers);
            try {
                require(Native950RangedTraining.supply(player), "The Ranged starter kit could not be supplied");
                for (Item item : Native950RangedTraining.KIT)
                    require(player.getInventory().containsItem(item.getId(), item.getAmount()),
                            "The Ranged kit is missing item " + item.getId());
                checks++;
                // Every kit weapon resolves and every kit round is fireable from its weapon.
                require(Native950RangedAmmunition.accepts(Native950RangedWeapons.resolve(841), 882)
                        && Native950RangedAmmunition.accepts(Native950RangedWeapons.resolve(9174), 877)
                        && Native950RangedAmmunition.accepts(Native950RangedWeapons.resolve(25881), 877)
                        && Native950RangedWeapons.resolve(19830).family == Native950RangedFormulas.FAMILY_CHARGE
                        && Native950RangedWeapons.resolve(806).thrown()
                        && Native950RangedWeapons.resolve(25909).thrown(),
                        "The Ranged kit no longer forms a usable loadout");
                checks++;
            } finally { Native950Skilling.detach(player); }
            System.out.println("PASS dev route: ;;nxt ranged supplies a bow, a chargebow, a crossbow pair"
                    + " and thrown weapons beside the Lumbridge cows and chickens");
        } finally { channel.finishAndReleaseAll(); }
    }

    // ---------------------------------------------------------------- helpers

    /** Unicorn: a melee creature the 950 cache marks weak to arrows (param 2848 = 8). */
    private static final int UNICORN = 89;

    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final FixedRolls rolls = new FixedRolls();
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), rolls);
        final NPC npc;
        final Player player;
        final List<NPC> extra = new ArrayList<NPC>();
        final Native950Containers containers;

        Fixture(int npcId) { this(npcId, 1, 0, 0); }
        Fixture(int npcId, int dx, int dy) { this(npcId, dx, dy, 0); }
        /**
         * Places the player {@code dx} east and {@code dy} north of the creature's footprint, and
         * registers {@code neighbours} further creatures: the first inside the 3x3 around the
         * target and the rest well outside it.
         */
        Fixture(int npcId, int dx, int dy, int neighbours) {
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(npcId);
            require(profile != null, "Missing combat profile for fixture " + npcId);
            int size = profile.size;
            WorldTile home = clearHome(size, dx, dy);
            npc = NPC.createNative950(npcId, home, profile.size);
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc);
            require(combat.supports(npc), "Fixture creature was not admitted: " + npcId);
            for (int i = 0; i < neighbours; i++) {
                // Neighbour 0 sits one square north of the target; the rest are four squares south.
                WorldTile tile = i == 0 ? new WorldTile(home.getX(), home.getY() + 1, home.getPlane())
                        : new WorldTile(home.getX(), home.getY() - 4 - i, home.getPlane());
                require(Native950MeleeReach.clearFootprint(tile, size), "Neighbour footprint is blocked");
                NPC other = NPC.createNative950(npcId, tile, size);
                World.addNative950Npc(other); World.updateEntityRegion(other);
                combat.register(other);
                require(combat.supports(other), "Neighbour creature was not admitted");
                extra.add(other);
            }
            WorldTile start = new WorldTile(home.getX() + size - 1 + dx, home.getY() + dy, home.getPlane());
            player = Player.createNative950("ranged4-probe", start, channel);
            player.setActive(true);
            World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions();
            player.getAppearence().generateAppearenceData();
            containers = new Native950Containers(player,
                    new Native950ItemCatalog(java.util.Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops());
            Native950Skilling.attach(player, containers);
            combat.attach(player);
            setSkill(player, Skills.HITPOINTS, 99);
            player.setHitpoints(player.getMaxHitpoints());
        }
        void tick() {
            combat.beforeMovement(); player.processMovement(); npc.processNative950Movement(); combat.afterMovement();
        }
        /** Keeps every fixture creature alive long enough to observe a cadence or a whole quiver. */
        void tough() {
            npc.setHitpoints(1000000);
            for (NPC other : extra) other.setHitpoints(1000000);
        }
        List<Integer> damage() { return damage(npc); }
        /** Read the independent emitted-shot geometry, then assert no impact before its client-cycle deadline. */
        void landLaunched() {
            require(damage().isEmpty(),"A ranged launch must not inflict an immediate hit");
            Native950Projectiles.Shot shot=Native950Projectiles.shot(player,npc,player,1);
            require(shot!=null,"The ranged fixture must have encodable shot geometry");
            int flight=(shot.endTime+29)/30;
            for(int elapsed=1;elapsed<=flight;elapsed++){
                player.resetMasks();npc.resetMasks();for(NPC other:extra)other.resetMasks();tick();
                if(elapsed<flight)require(damage().isEmpty(),"A ranged hit landed before its MAP_PROJANIM deadline");
            }
            require(damage().size()==1,"The launched ranged hit did not land on its MAP_PROJANIM deadline: "+damage());
        }
        List<Integer> damage(NPC target) {
            List<Integer> values = new ArrayList<Integer>();
            for (com.rs.game.Hit hit : target.getNextHits()) values.add(hit.getDamage());
            return values;
        }
        /** How many units of {@code itemId} are lying in the creature's region. */
        int ground(int itemId) {
            int total = 0;
            for (FloorItem item : World.getRegion(npc.getRegionId()).getGroundItemsSafe())
                if (item != null && item.getId() == itemId) total += item.getAmount();
            return total;
        }
        /** Runs {@code ticks} ticks and returns the ticks on which the creature took a hit. */
        int[] run(int ticks) {
            List<Integer> hits = new ArrayList<Integer>();
            for (int step = 1; step <= ticks; step++) {
                player.resetMasks(); npc.resetMasks();
                for (NPC other : extra) other.resetMasks();
                tick();
                if (!npc.getNextHits().isEmpty()) hits.add(step);
                if (npc.isDead()) break;
            }
            int[] result = new int[hits.size()];
            for (int i = 0; i < result.length; i++) result[i] = hits.get(i);
            return result;
        }
        public void close() {
            combat.detach(player); combat.clear();
            Native950Skilling.detach(player);
            World.removeNative950Player(player); World.removeNative950Npc(npc);
            for (NPC other : extra) World.removeNative950Npc(other);
            channel.finishAndReleaseAll();
        }
    }

    /** Deterministic: every attack hits for the maximum and no ammunition ever breaks. */
    private static final class FixedRolls implements Native950MeleeCombat.Rolls {
        public boolean accurate(long attack, long defence) { return true; }
        public int damage(int maximum) { return maximum; }
        public double unit() { return 1.0; }
    }

    /**
     * A clear Lumbridge footprint whose (dx, dy) neighbour is standable, whose north neighbour and
     * five-south neighbour are free for the explosion fixture, and whose whole eastward row is open
     * so a ranged shot has an unobstructed projectile path.
     */
    private static WorldTile clearHome(int size, int dx, int dy) {
        World.getRegion(12850, true);
        for (int x = 3250; x <= 3262; x++) for (int y = 3230; y <= 3244; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            if (!Native950MeleeReach.clearFootprint(tile, size)) continue;
            WorldTile start = new WorldTile(x + size - 1 + dx, y + dy, 0);
            if (!Native950MeleeReach.clearFootprint(start, 1)) continue;
            if (!Native950MeleeReach.clearFootprint(new WorldTile(x, y + 1, 0), size)) continue;
            if (!Native950MeleeReach.clearFootprint(new WorldTile(x, y - 5, 0), size)) continue;
            boolean open = true;
            for (int step = 0; step <= dx && open; step++)
                if (!Native950MeleeReach.clearFootprint(new WorldTile(x + size - 1 + step, y + dy, 0), 1)) open = false;
            if (!open) continue;
            return tile;
        }
        throw new AssertionError("No clear 950 fixture footprint for size " + size + " offset " + dx + "," + dy);
    }

    private static Player bare(EmbeddedChannel channel) {
        Player player = Player.createNative950("ranged4-gear", new WorldTile(3217, 3258, 0), channel);
        player.setActive(true);
        return player;
    }
    private static void equip(Player player, int slot, int id) {
        player.getEquipment().getItems().set(slot, new Item(id, 1));
    }
    private static void setSkill(Player player, int skill, int level) {
        player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
        player.getSkills().setLevelWithoutRefresh(skill, level);
    }
    private static boolean near(double actual, double expected) { return Math.abs(actual - expected) < 1e-6; }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
