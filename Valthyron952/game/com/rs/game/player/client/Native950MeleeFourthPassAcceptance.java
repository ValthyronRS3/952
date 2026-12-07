package com.rs.game.player.client;

import com.rs.Settings;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCDropsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass melee acceptance: the cache-derived weapon table, the retail accuracy/damage
 * formulas, two-handed and dual-wield cadence, melee reach, worn-gear contributions, the
 * on-kill combat experience split and the saved combat-experience settings.
 *
 * <p>Runs against the read-only 950 cache on the native world owner thread. No listener, no
 * authentication and no account file is touched.</p>
 */
public final class Native950MeleeFourthPassAcceptance {
    private static int checks;

    private Native950MeleeFourthPassAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950MeleeFourthPassAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Probe requires a fresh isolated JVM");
            NPCCombatDefinitionsDataParser.init(); NPCStatsDataParser.init(); NPCDropsDataParser.init();
            weaponTable();
            trainingCreatures();
            refusedRows();
            unarmedAndPickaxes();
            gearContributions();
            lifePointBonus();
            hitChanceRows();
            loadoutDamageRows();
            levelGates();
            twoHandedCadence();
            dualWielding();
            meleeReachRows();
            experienceOnKill();
            hitMaskBytes();
            savedCombatSettings();
            require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Ephemeral registry cleanup failed");
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        System.out.println("PASS melee fourth pass: " + checks + " actual-cache checks.");
        System.out.println("LIMIT: r6 combatmath - the swing is the 2026 melee basic attack (110-130% of ability damage"
                + " every 3 ticks) and NPC retaliation the RS3 hit chance against worn armour; degradable weapons never"
                + " degrade; defender and special-attack passives are absent.");
    }

    // ---------------------------------------------------------------- weapon table

    private static void weaponTable() {
        Native950MeleeWeapons.verifyCacheBindings();
        List<Native950MeleeAssets.Weapon> rows = Native950MeleeAssets.weapons();
        require(rows.size() > 2500, "Melee weapon table lost rows: " + rows.size());
        int main = 0, off = 0, two = 0, ranged = 0;
        for (Native950MeleeAssets.Weapon row : rows) {
            if (row.hand == Native950MeleeFormulas.MAIN_HAND) main++;
            else if (row.hand == Native950MeleeFormulas.OFF_HAND) off++;
            else two++;
            if (row.range > 1) ranged++;
        }
        require(main > 0 && off > 0 && two > 0 && ranged > 0, "Melee weapon table lost a handedness or reach family");
        // Spot rows straight out of resources/native950/melee-weapons-950.tsv.
        profile(1205, "Bronze dagger", Native950MeleeFormulas.MAIN_HAND, 4, 1, 150, 480, Native950MeleeFormulas.STAB, 37374, 18292);
        profile(1291, "Bronze longsword", Native950MeleeFormulas.MAIN_HAND, 5, 1, 150, 613, Native950MeleeFormulas.SLASH, 37385, 18292);
        profile(45528, "Rune scimitar", Native950MeleeFormulas.MAIN_HAND, 4, 1, 850, 4800, Native950MeleeFormulas.SLASH, 37385, 18292);
        profile(45529, "Rune off hand scimitar", Native950MeleeFormulas.OFF_HAND, 4, 1, 850, 4800, Native950MeleeFormulas.SLASH, 37385, 18292);
        profile(45538, "Rune 2h sword", Native950MeleeFormulas.TWO_HAND, 6, 1, 850, 11175, Native950MeleeFormulas.SLASH, 37372, 18293);
        profile(8850, "Rune defender", Native950MeleeFormulas.OFF_HAND, 4, 1, 850, 2400, Native950MeleeFormulas.STAB, 37378, 18292);
        profile(3202, "Rune halberd", Native950MeleeFormulas.TWO_HAND, 6, 2, 850, 11175, Native950MeleeFormulas.SLASH, 37373, 18294);
        profile(4151, "Abyssal whip", Native950MeleeFormulas.MAIN_HAND, 4, 1, 1486, 6720, Native950MeleeFormulas.SLASH, 37371, 18299);
        profile(4153, "Granite maul", Native950MeleeFormulas.TWO_HAND, 6, 1, 983, 12293, Native950MeleeFormulas.CRUSH, 37369, 18294);
        // Saradomin sword's item-level 2853 override beats its family's slash default.
        profile(11730, "Saradomin sword", Native950MeleeFormulas.TWO_HAND, 5, 1, 1694, 13781, Native950MeleeFormulas.CRUSH, 37372, 18293);
        profile(45611, "Elder rune 2h sword", Native950MeleeFormulas.TWO_HAND, 6, 1, 1924, 17880, Native950MeleeFormulas.SLASH, 37372, 18293);
        profile(16837, "Primal dagger", Native950MeleeFormulas.MAIN_HAND, 4, 1, 3031, 9504, Native950MeleeFormulas.STAB, 37374, 18292);
        profile(1351, "Bronze hatchet", Native950MeleeFormulas.MAIN_HAND, 5, 1, 110, 300, Native950MeleeFormulas.SLASH, 37380, 18292);
        System.out.println("PASS weapon table: " + rows.size() + " pinned base rows (" + main + " main hand, "
                + off + " off hand, " + two + " two handed, " + ranged + " reach 2) all resolve from the cache");
    }

    private static void profile(int id, String name, int hand, int speed, int range, int accuracy,
            int damage641, int type, int attack, int block) {
        Native950MeleeWeapons.Profile p = Native950MeleeWeapons.resolve(id);
        require(p != null, "Unresolved melee weapon " + id);
        require(name.equals(p.name), "Wrong name for " + id + ": " + p.name);
        require(p.hand == hand && p.speed == speed && p.range == range && p.accuracy == accuracy
                && p.damage641 == damage641 && p.attackType == type
                && p.attackAnimation == attack && p.blockAnimation == block,
                "Weapon profile mismatch for " + id + ": " + p);
        checks++;
    }

    private static void trainingCreatures() {
        Native950MeleeTrainingNpcs.verifyCacheBindings();
        java.util.Map<Integer, Native950MeleeTrainingNpcs.Row> rows = Native950MeleeTrainingNpcs.rows();
        require(rows.size() >= 40, "Training creature table lost rows: " + rows.size());
        for (Native950MeleeTrainingNpcs.Row row : rows.values()) {
            Native950NpcCombatCatalog.Resolution resolution = Native950NpcCombatCatalog.inspectRunningCache(row.npcId);
            if (resolution.profile == null) continue;   // refused for a reason of its own (style, animation)
            require(resolution.profile.hp == row.lifePoints / 10,
                    "Creature " + row.npcId + " kept its authored life points: " + resolution.profile.hp);
            require(resolution.profile.defenceLevel == row.defence,
                    "Creature " + row.npcId + " kept its authored Defence level: " + resolution.profile.defenceLevel);
            require(resolution.profile.cacheArmour == row.armour, "Creature " + row.npcId + " armour drifted");
            checks++;
        }
        // The wiki numbers are the ones the kill pays out on.
        Native950NpcCombatProfile chicken = Native950NpcCombatCatalog.fromRunningCache(41);
        require(chicken.hp == 25 && near(Native950MeleeFormulas.killExperience(chicken.hp, chicken.hp), 12.5),
                "Chicken must be 250 life points and pay 12.5 combat experience");
        Native950NpcCombatProfile demon = Native950NpcCombatCatalog.fromRunningCache(1615);
        require(demon.hp == 850 && near(Native950MeleeFormulas.killExperience(demon.hp, demon.hp), 425.0),
                "Abyssal demon must be 8,500 life points and pay 425 combat experience");
        Native950NpcCombatProfile crab = Native950NpcCombatCatalog.fromRunningCache(1265);
        require(crab.hp == 840 && crab.defenceLevel == 50, "Rock crab must be 8,400 life points at Defence 50");
        checks += 3;
        System.out.println("PASS training creatures: " + rows.size()
                + " wiki life point and Defence rows applied, each matched by its cache armour rating");
    }

    private static void refusedRows() {
        // Lent copies carry another row's identity ("Discard" instead of "drop").
        for (int lent : new int[]{45405, 45409, 45413, 13765, 45841, 44846}) {
            require(Native950MeleeWeapons.resolve(lent) == null, "Lent copy accepted as a weapon: " + lent);
            checks++;
        }
        // Pre-rework metal weapon ids are Convert-only rows, not equipment, in this cache.
        for (int retired : new int[]{1333, 1319, 1163}) {
            require(Native950MeleeWeapons.resolve(retired) == null, "Retired row accepted as a weapon: " + retired);
            checks++;
        }
        // Non-melee equipment and plain items are refused outright.
        for (int other : new int[]{577, 1129, 45539, 995, 1511}) {
            require(Native950MeleeWeapons.resolve(other) == null, "Non-melee item accepted as a weapon: " + other);
            checks++;
        }
        System.out.println("PASS refusals: lent copies, retired metal ids and non-melee equipment never fight");
    }

    private static void unarmedAndPickaxes() {
        Native950MeleeWeapons.Profile bare = Native950MeleeWeapons.resolve(-1);
        require(bare == Native950MeleeWeapons.UNARMED && bare.speed == 4 && bare.range == 1
                && bare.accuracy == 0 && bare.damage641 == 0
                && bare.attackType == Native950MeleeFormulas.CRUSH
                && bare.attackAnimation == 422 && bare.blockAnimation == 425, "Unarmed profile changed");
        // "Pickaxes are not useful as weapons ... the same speed and damage as barehanded."
        for (int pickaxe : new int[]{1265, 1267, 45467, 45548, 15259}) {
            Native950MeleeWeapons.Profile p = Native950MeleeWeapons.resolve(pickaxe);
            require(p != null && p.accuracy == 0 && p.damage641 == 0 && p.speed == 4
                    && p.attackType == Native950MeleeFormulas.CRUSH, "Pickaxe " + pickaxe + " is not barehanded: " + p);
            checks++;
        }
        System.out.println("PASS unarmed and pickaxes: crush, 4 ticks, no weapon accuracy or damage");
    }

    // ---------------------------------------------------------------- gear

    private static void gearContributions() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            maxCombatLevels(player);
            equip(player, Equipment.SLOT_CHEST, 11724);   // Bandos chestplate: armour 298.7, strength 26.2
            equip(player, Equipment.SLOT_RING, 6735);     // Warrior ring: strength 22.5
            equip(player, Equipment.SLOT_CAPE, 6570);     // Fire cape: armour 25.5, strength 26.2, prayer 2
            Native950MeleeGear.Summary gear = Native950MeleeGear.summarise(player);
            require(near(gear.strengthBonus, 26.2 + 22.5 + 26.2), "Equipment strength bonus: " + gear.strengthBonus);
            require(near(gear.armour, 298.7 + 25.5), "Armour sum: " + gear.armour);
            require(gear.prayerBonus == 4, "Prayer bonus read-through: " + gear.prayerBonus);
            require(near(gear.wrongClassPenalty, 0), "Melee-class armour must not be penalised");
            checks += 4;
            // Wrong-class armour: ranged pieces cost 1.5x their armour, magic pieces 0.8x.
            equip(player, Equipment.SLOT_FEET, 1061);     // Leather boots, armour 5.5
            equip(player, Equipment.SLOT_LEGS, 1095);     // Leather chaps
            gear = Native950MeleeGear.summarise(player);
            double leather = 5.5 + Native950CacheItems.definition(1095).getCSOpcode(2870, 0) / 10.0;
            require(near(gear.wrongClassPenalty, 1.5 * leather), "Ranged-class penalty: " + gear.wrongClassPenalty);
            checks++;
            equip(player, Equipment.SLOT_HAT, 579);       // Wizard hat (magic class)
            gear = Native950MeleeGear.summarise(player);
            double wizard = Native950CacheItems.definition(579).getCSOpcode(2870, 0) / 10.0;
            require(near(gear.wrongClassPenalty, 1.5 * leather + 0.8 * wizard),
                    "Magic-class penalty: " + gear.wrongClassPenalty);
            checks++;
            // The penalty really does move the accuracy the loop uses.
            equip(player, Equipment.SLOT_WEAPON, 45528);
            Native950MeleeLoadout loadout = Native950MeleeLoadout.of(player);
            require(loadout != null && loadout.accuracy(loadout.main)
                    == Native950MeleeFormulas.accuracy(player.getSkills().getLevel(Skills.ATTACK), 850,
                            gear.wrongClassPenalty), "Loadout accuracy ignores the equipment penalty");
            checks++;
            System.out.println("PASS worn gear: strength, armour, prayer and the 1.5x/0.8x wrong-class accuracy penalty");
        } finally { channel.finishAndReleaseAll(); }
    }

    private static void lifePointBonus() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            maxCombatLevels(player);
            require(player.getEquipment().getEquipmentHpIncrease() == 0, "Empty equipment must add no life points");
            equip(player, Equipment.SLOT_HAT, 45539);     // Rune full helm, tier 50 -> 10t = 500 LP
            Native950MeleeGear.refreshLifeBonus(player);
            require(player.getEquipment().getEquipmentHpIncrease() == 50,
                    "Rune full helm life bonus: " + player.getEquipment().getEquipmentHpIncrease());
            require(player.getMaxHitpoints() == player.getSkills().getLevel(Skills.HITPOINTS) * 10 + 50,
                    "Max life points ignored the worn bonus");
            checks += 2;
            equip(player, Equipment.SLOT_CHEST, 20139);   // Torva platebody, explicit 1,125 LP
            Native950MeleeGear.refreshLifeBonus(player);
            require(player.getEquipment().getEquipmentHpIncrease() == 50 + 112,
                    "Torva platebody life bonus: " + player.getEquipment().getEquipmentHpIncrease());
            checks++;
            equip(player, Equipment.SLOT_SHIELD, 45546);  // Rune kiteshield: tier 50 < 70, no life bonus
            Native950MeleeGear.refreshLifeBonus(player);
            require(player.getEquipment().getEquipmentHpIncrease() == 50 + 112,
                    "Shields below tier 70 must add no life points");
            checks++;
            player.getEquipment().getItems().set(Equipment.SLOT_CHEST, null);
            player.getEquipment().getItems().set(Equipment.SLOT_HAT, null);
            Native950MeleeGear.refreshLifeBonus(player);
            require(player.getEquipment().getEquipmentHpIncrease() == 0, "Removing tank armour must remove its life points");
            checks++;
            System.out.println("PASS armour life points: tier formula, explicit values and the shield tier gate");
        } finally { channel.finishAndReleaseAll(); }
    }

    // ---------------------------------------------------------------- formulas against real creatures

    private static void hitChanceRows() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            setSkill(player, Skills.ATTACK, 1);
            equip(player, Equipment.SLOT_WEAPON, 1205);   // Bronze dagger, stab, accuracy 150
            Native950MeleeLoadout loadout = Native950MeleeLoadout.of(player);
            Native950NpcCombatProfile chicken = Native950NpcCombatCatalog.fromRunningCache(41);
            require(chicken != null && chicken.cacheArmour == 110 && chicken.weaknessType == 4
                    && chicken.combatClass == Native950MeleeFormulas.CLASS_MELEE,
                    "Chicken cache parameters changed");
            require(near(loadout.hitChance(loadout.main, chicken), 60 * 194 / (100.0 * 154)),
                    "Chicken hit chance: " + loadout.hitChance(loadout.main, chicken));
            checks += 2;
            Native950NpcCombatProfile demon = Native950NpcCombatCatalog.fromRunningCache(1615);
            require(demon != null && demon.cacheArmour == 1608 && demon.weaknessType == Native950MeleeFormulas.SLASH,
                    "Abyssal demon cache parameters changed");
            setSkill(player, Skills.ATTACK, 99);
            equip(player, Equipment.SLOT_WEAPON, 45528);  // Rune scimitar, slash - the demon's weakness
            Native950MeleeLoadout slash = Native950MeleeLoadout.of(player);
            equip(player, Equipment.SLOT_WEAPON, 45522);  // Rune dagger, stab - neutral against a meleer
            Native950MeleeLoadout stab = Native950MeleeLoadout.of(player);
            double weakness = slash.hitChance(slash.main, demon), neutral = stab.hitChance(stab.main, demon);
            require(near(weakness / neutral, 90.0 / 60.0), "Slash weakness must be 90 against the demon's 60 neutral: "
                    + weakness + " vs " + neutral);
            require(demon.defenceLevel == 70 && Native950MeleeFormulas.armourRating(demon.cacheArmour, 70) == 2202,
                    "Abyssal demon armour rating must be 1608 + f(70) = 2202");
            checks += 2;
            System.out.println("PASS hit chance: chicken 75.6 %, abyssal demon armour rating 2202, slash weakness 90 vs neutral 60");
        } finally { channel.finishAndReleaseAll(); }
    }

    private static void loadoutDamageRows() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            maxCombatLevels(player);
            setSkill(player, Skills.STRENGTH, 50);
            equip(player, Equipment.SLOT_WEAPON, 45528);
            Native950MeleeLoadout loadout = Native950MeleeLoadout.of(player);
            require(near(loadout.loadoutDamage(loadout.main), 605.0), "Rune scimitar loadout damage at Strength 50");
            checks++;
            equip(player, Equipment.SLOT_SHIELD, 45529);
            loadout = Native950MeleeLoadout.of(player);
            require(loadout.offhand() != null && near(loadout.loadoutDamage(loadout.offhand()), 302.5),
                    "Rune off hand scimitar loadout damage at Strength 50");
            checks++;
            equip(player, Equipment.SLOT_SHIELD, 8850);
            loadout = Native950MeleeLoadout.of(player);
            require(loadout.offhand() != null && near(loadout.loadoutDamage(loadout.offhand()),
                    120.0 + 1.25 * 50), "Rune defender loadout damage at Strength 50");
            checks++;
            player.getEquipment().getItems().set(Equipment.SLOT_SHIELD, null);
            equip(player, Equipment.SLOT_WEAPON, 45538);
            loadout = Native950MeleeLoadout.of(player);
            require(loadout.main.twoHanded() && loadout.offhand() == null
                    && near(loadout.loadoutDamage(loadout.main), 1117.5 + 5.625 * 50),
                    "Rune 2h sword loadout damage at Strength 50");
            checks++;
            // The equipment strength bonus is scaled by handedness and speed.
            equip(player, Equipment.SLOT_CHEST, 11724);
            loadout = Native950MeleeLoadout.of(player);
            require(near(loadout.loadoutDamage(loadout.main), 1117.5 + 5.625 * 50 + 26.2 * 1.5 * 1.5),
                    "Two-handed strength bonus must be scaled 1.5 x 1.5");
            checks++;
            System.out.println("PASS loadout damage: main hand 605.0, off hand 302.5, defender 182.5, two handed 1398.75 at Strength 50");
        } finally { channel.finishAndReleaseAll(); }
    }

    private static void levelGates() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            equip(player, Equipment.SLOT_WEAPON, 45528);  // Rune scimitar needs Attack 50
            setSkill(player, Skills.ATTACK, 49);
            require(refused(player) != null, "Rune scimitar was usable at Attack 49");
            setSkill(player, Skills.ATTACK, 50);
            require(refused(player) == null, "Rune scimitar was refused at Attack 50");
            checks += 2;
            equip(player, Equipment.SLOT_WEAPON, 4153);   // Granite maul: Attack 55 and Strength 55
            setSkill(player, Skills.ATTACK, 55);
            require(refused(player) != null, "Granite maul ignored its Strength requirement");
            setSkill(player, Skills.STRENGTH, 55);
            require(refused(player) == null, "Granite maul was refused at Attack/Strength 55");
            checks += 2;
            equip(player, Equipment.SLOT_WEAPON, 6607);   // White longsword: Attack 25 and Prayer 25
            require(refused(player) != null, "White longsword ignored its Prayer requirement");
            setSkill(player, Skills.PRAYER, 25);
            require(refused(player) == null, "White longsword was refused at Prayer 25");
            checks += 2;
            equip(player, Equipment.SLOT_WEAPON, 13290);  // Leaf-bladed sword: Attack 50 and Slayer 55
            require(refused(player) != null, "Leaf-bladed sword ignored its Slayer requirement");
            setSkill(player, Skills.SLAYER, 55);
            require(refused(player) == null, "Leaf-bladed sword was refused at Slayer 55");
            checks += 2;
            equip(player, Equipment.SLOT_WEAPON, 45528);
            equip(player, Equipment.SLOT_SHIELD, 8850);   // Rune defender: Attack 50 and Defence 50
            require(refused(player) != null, "Rune defender ignored its Defence requirement");
            setSkill(player, Skills.DEFENCE, 50);
            require(refused(player) == null, "Rune defender was refused at Defence 50");
            checks += 2;
            System.out.println("PASS level gates: Attack, Strength, Prayer, Slayer and Defence requirements are all enforced per swing");
        } finally { channel.finishAndReleaseAll(); }
    }

    private static String refused(Player player) {
        try { Native950MeleeLoadout.of(player); return null; }
        catch (IllegalArgumentException missing) { return missing.getMessage(); }
    }

    // ---------------------------------------------------------------- the loop

    private static void twoHandedCadence() {
        // Strength 1 keeps the ice warrior alive long enough to observe more than one swing.
        try (Fixture f = new Fixture(125)) {
            maxCombatLevels(f.player); setSkill(f.player, Skills.STRENGTH, 1);
            equip(f.player, Equipment.SLOT_WEAPON, 45538);   // Rune 2h sword, 6 ticks
            require(f.combat.attack(f.player, f.npc) == null, "Two-handed attack was refused");
            cadence(f.run(14), Native950BasicAttack.TICKS, "rune 2h sword");
        }
        try (Fixture f = new Fixture(125)) {
            maxCombatLevels(f.player); setSkill(f.player, Skills.STRENGTH, 1);
            equip(f.player, Equipment.SLOT_WEAPON, 11730);   // Saradomin sword, 5 ticks, crush
            require(f.combat.attack(f.player, f.npc) == null, "Saradomin sword attack was refused");
            cadence(f.run(12), Native950BasicAttack.TICKS, "Saradomin sword");
        }
        // r6 combatmath: was "every 6 ticks (rune 2h sword) and every 5 ticks (Saradomin sword)". RS3 wiki, Basic
        // attacks: "All basic attacks operate on a fixed 1.8 second global cooldown ... individual weapon speeds are
        // no longer functionally relevant"; Classic Modes, 2 March 2026: "attacks always fire every 3 ticks".
        System.out.println("PASS two handed: the basic attack fires every 3 ticks with a 6-tick rune 2h sword and a 5-tick Saradomin sword");
    }

    /** The first swing lands on tick 1 and every later swing exactly {@code speed} ticks later. */
    private static void cadence(int[] hitTicks, int speed, String weapon) {
        require(hitTicks.length >= 2 && hitTicks[0] == 1,
                weapon + " cadence started late: " + Arrays.toString(hitTicks));
        for (int i = 1; i < hitTicks.length; i++)
            require(hitTicks[i] - hitTicks[i - 1] == speed,
                    weapon + " must swing every " + speed + " ticks: " + Arrays.toString(hitTicks));
        checks++;
    }

    private static void dualWielding() {
        try (Fixture f = new Fixture(125)) {
            maxCombatLevels(f.player); setSkill(f.player, Skills.STRENGTH, 50);
            equip(f.player, Equipment.SLOT_WEAPON, 45528);   // Rune scimitar, 4 ticks
            equip(f.player, Equipment.SLOT_SHIELD, 45529);   // Rune off hand scimitar, 4 ticks
            Native950MeleeLoadout loadout = Native950MeleeLoadout.of(f.player);
            Native950NpcCombatProfile target = f.npc.getNative950CombatProfile();
            require(f.combat.attack(f.player, f.npc) == null, "Dual-wield attack was refused");
            f.tick();
            List<Integer> damage = f.damage();
            // r6 combatmath: was "two hit splats, main hand and off hand each on its own attack rate" from
            // the Legacy auto-attack. The ordinary swing is now the melee basic attack: ONE hit per 1.8 s
            // whose ability damage holds both hands, AD = AD_mh + AD_oh (Ability damage, Melee tab):
            // Strength 50, two tier-50 rune scimitars, no bonus: f(50) = 58.02, AD_mh = floor(2.5 f) +
            // floor(9.6 x 50) = 145 + 480 = 625, AD_oh = floor(625 / 2) = 312, AD = 937; the pinned roll
            // (unit 1.0) is the top of the Attack window, 130% (Attack (ability)), x hit chance.
            Native950AbilityLoadout basic = Native950AbilityLoadout.basic(f.player, Native950MeleeCombat.loadout(f.player),
                    target, target.defenceLevel);
            require(basic != null && basic.dualWield && Math.abs(basic.base - 937.0) < 1e-9,
                    "Dual-wield ability damage must be AD_mh + AD_oh = 937, was " + (basic == null ? "none" : basic.base));
            int expected = (int) Math.floor(937.0 * 1.30 * Native950MeleeFormulas.damagePotential(loadout.hitChance(loadout.main, target)) / 10.0);
            require(damage.size() == 1, "Dual wielding must produce ONE basic-attack hit splat, saw " + damage);
            require(damage.get(0) == expected, "Dual-wield basic attack " + damage + " expected " + expected);
            checks += 3;
            System.out.println("PASS dual wielding: one basic attack of " + expected
                    + " engine HP holding both hands (AD 937 = 625 main + 312 off hand)");
        }
        // A two-handed weapon leaves no off-hand attack even when a defender sits in the slot.
        try (Fixture f = new Fixture(125)) {
            maxCombatLevels(f.player); setSkill(f.player, Skills.STRENGTH, 50);
            equip(f.player, Equipment.SLOT_WEAPON, 45538);
            equip(f.player, Equipment.SLOT_SHIELD, 8850);
            Native950MeleeLoadout loadout = Native950MeleeLoadout.of(f.player);
            require(loadout.offhand() == null, "A two-handed weapon must suppress the off-hand attack");
            require(f.combat.attack(f.player, f.npc) == null, "Two-handed attack was refused");
            f.tick();
            require(f.damage().size() == 1, "A two-handed weapon must produce one hit splat");
            checks += 2;
        }
        System.out.println("PASS handedness: two-handed weapons never swing an off-hand");
    }

    private static void meleeReachRows() {
        // Range 1 covers the diagonals (Attack range).
        try (Fixture f = new Fixture(125, 1, 1)) {
            maxCombatLevels(f.player); setSkill(f.player, Skills.STRENGTH, 50);
            equip(f.player, Equipment.SLOT_WEAPON, 45528);
            require(!Native950MeleeReach.canReach(f.player, f.npc), "The diagonal fixture must not be cardinal");
            require(Native950MeleeReach.canReachAdjacent(f.player, f.npc), "Diagonal melee contact was refused");
            require(f.combat.attack(f.player, f.npc) == null, "Diagonal attack was refused");
            f.tick();
            require(f.damage().size() == 1, "A diagonal melee attack must land");
            checks += 3;
        }
        // Halberd-type weapons reach two squares (item param 13 = 2).
        try (Fixture f = new Fixture(125, 2, 0)) {
            maxCombatLevels(f.player); setSkill(f.player, Skills.STRENGTH, 50);
            require(!Native950MeleeReach.canReachAdjacent(f.player, f.npc),
                    "A range-1 weapon must not reach two squares");
            equip(f.player, Equipment.SLOT_WEAPON, 3202);   // Rune halberd, range 2
            int startX = f.player.getX(), startY = f.player.getY();
            require(f.combat.attack(f.player, f.npc) == null, "Halberd attack was refused");
            f.tick();
            require(f.player.getX() == startX && f.player.getY() == startY,
                    "A halberd must strike from two squares without closing in");
            require(f.damage().size() == 1, "A halberd must reach two squares");
            checks += 3;
        }
        System.out.println("PASS reach: melee range 1 includes the diagonals; halberd-type weapons strike from two squares");
    }

    // ---------------------------------------------------------------- experience

    private static void experienceOnKill() {
        double rate = 1.0; // native play is 1x (exact wiki XP)
        int[] melee = {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE};
        try (Fixture f = new Fixture(12353)) {
            maxCombatLevels(f.player);
            setSkill(f.player, Skills.STRENGTH, 1);
            equip(f.player, Equipment.SLOT_WEAPON, 1205);   // Bronze dagger: several swings per goblin
            double[] before = {f.player.getSkills().getXp(Skills.ATTACK),
                    f.player.getSkills().getXp(Skills.STRENGTH), f.player.getSkills().getXp(Skills.DEFENCE)};
            double constitutionBefore = f.player.getSkills().getXp(Skills.HITPOINTS);
            int fullHp = f.npc.getHitpoints();
            require(f.combat.attack(f.player, f.npc) == null, "Experience fixture rejected the encounter");
            f.tick();
            require(!f.damage().isEmpty() && !f.npc.isDead(), "The experience fixture must land a non-lethal hit first");
            for (int i = 0; i < melee.length; i++)
                require(f.player.getSkills().getXp(melee[i]) == before[i],
                        "A landed melee hit must not pay experience before the kill");
            require(f.player.getSkills().getXp(Skills.HITPOINTS) == constitutionBefore,
                    "A landed melee hit must not pay Constitution experience before the kill");
            checks += 2;
            // r6 combatmath: was 60 ticks. The bronze dagger at Strength 1 is now the melee basic attack,
            // AD = floor(2.5 f(1)) + floor(9.6 x 1) = 12 LP, 130% at the pinned roll = 15.6 LP (1 engine HP) every
            // 3 ticks (Ability damage; Attack (ability)), so the 550-LP goblin takes 55 swings = 163 ticks.
            for (int i = 0; i < 240 && !f.npc.isDead(); i++) { f.player.resetMasks(); f.npc.resetMasks(); f.tick(); }
            require(f.npc.isDead(), "The goblin never died");
            double pool = fullHp * 10.0 / 20.0;
            for (int i = 0; i < melee.length; i++)
                require(near(f.player.getSkills().getXp(melee[i]) - before[i], pool / 3 * rate),
                        "Melee kill experience for skill " + melee[i] + ": "
                                + (f.player.getSkills().getXp(melee[i]) - before[i]) + " expected " + pool / 3 * rate);
            require(near(f.player.getSkills().getXp(Skills.HITPOINTS) - constitutionBefore,
                    Math.floor(pool * 3.3 + 1e-9) / 10.0 * rate),
                    "Constitution kill experience: " + (f.player.getSkills().getXp(Skills.HITPOINTS) - constitutionBefore));
            checks += 4;
            double attackAfter = f.player.getSkills().getXp(Skills.ATTACK);
            for (int i = 0; i < 10; i++) { f.player.resetMasks(); f.npc.resetMasks(); f.tick(); }
            require(f.player.getSkills().getXp(Skills.ATTACK) == attackAfter, "A kill paid experience twice");
            checks++;
            System.out.println("PASS combat experience: goblin " + fullHp * 10 + " life points -> " + pool
                    + " combat experience split three ways plus " + (Math.floor(pool * 3.3 + 1e-9) / 10.0)
                    + " Constitution, paid once on the kill");
        }
        // Only the selected skills are trained; Constitution always takes its share.
        try (Fixture f = new Fixture(12353)) {
            maxCombatLevels(f.player);
            setSkill(f.player, Skills.STRENGTH, 1);
            equip(f.player, Equipment.SLOT_WEAPON, 1205);
            Native950CombatSettings.restore(f.player, Native950CombatSettings.STRENGTH_XP);
            double[] before = {f.player.getSkills().getXp(Skills.ATTACK),
                    f.player.getSkills().getXp(Skills.STRENGTH), f.player.getSkills().getXp(Skills.DEFENCE)};
            int fullHp = f.npc.getHitpoints();
            require(f.combat.attack(f.player, f.npc) == null, "Selection fixture rejected the encounter");
            for (int i = 0; i < 240 && !f.npc.isDead(); i++) { f.player.resetMasks(); f.npc.resetMasks(); f.tick(); }
            require(f.npc.isDead(), "The goblin never died");
            require(near(f.player.getSkills().getXp(Skills.STRENGTH) - before[1], fullHp * 10.0 / 20.0 * rate),
                    "A single selected skill must take the whole pool");
            require(f.player.getSkills().getXp(Skills.ATTACK) == before[0]
                    && f.player.getSkills().getXp(Skills.DEFENCE) == before[2], "An unselected skill was trained");
            checks += 2;
            System.out.println("PASS experience selection: one selected skill takes 100 % of the pool");
        }
    }

    private static void hitMaskBytes() {
        try (Fixture f = new Fixture(125)) {
            maxCombatLevels(f.player); setSkill(f.player, Skills.STRENGTH, 50);
            equip(f.player, Equipment.SLOT_WEAPON, 45528);
            require(f.combat.attack(f.player, f.npc) == null, "Mask fixture rejected the encounter");
            f.npc.setHitpoints(10); // The commit caps the hit, so this is exactly 100 life points.
            f.tick();
            require(f.damage().size() == 1 && f.damage().get(0) == 10, "Capped hit was not ten engine HP: " + f.damage());
            Native950Hits.Snapshot hit = Native950Hits.fromRunningCache(f.npc);
            require(hit.refusals() == 0, "Live hit snapshot was refused");
            Native950NpcMasks.Update involved = new Native950NpcMasks.Update()
                    .hits(hit.npcHits(f.player.getIndex()).toArray(new Native950NpcMasks.Hit[0]), new Native950NpcMasks.Hitbar[0]);
            Native950NpcMasks.Update observer = new Native950NpcMasks.Update()
                    .hits(hit.npcHits(2).toArray(new Native950NpcMasks.Hit[0]), new Native950NpcMasks.Hitbar[0]);
            // Native producers now use the cache's preference wrappers 133/150 (smart 8085/8096),
            // whose default morphs are the former direct styles 0/14. The damage remains 100 LP.
            require(Arrays.equals(hex("00 00 20 ff 80 85 64 00 00"), Native950NpcMasks.maskBlock(involved)),
                    "Involved ordinary 100-life-point hit differs from independent 950 bytes");
            require(Arrays.equals(hex("00 00 20 ff 80 96 64 00 00"), Native950NpcMasks.maskBlock(observer)),
                    "Observer hit styling differs from independent 950 bytes");
            checks += 2;
            System.out.println("PASS hit presentation: a capped 100-life-point hit still emits the pinned 950 mask bytes");
        }
    }

    private static void savedCombatSettings() throws java.io.IOException {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = bare(channel);
            require(Native950CombatSettings.snapshot(player) == Native950CombatSettings.DEFAULT,
                    "A fresh player must train all three melee skills with auto-retaliate on");
            String reply = Native950CombatSettings.select(player, "strength");
            require(reply.contains("Strength") && !reply.contains("Attack"), "Selection reply: " + reply);
            Native950CombatSettings.setAutoRetaliate(player, false);
            int bits = Native950CombatSettings.snapshot(player);
            // Bits 4 and 5 carry the Ranged/Defence selection and are untouched by a melee choice.
            require(bits == (Native950CombatSettings.STRENGTH_XP | Native950CombatSettings.RANGED_XP
                    | Native950CombatSettings.RANGED_DEFENCE_XP), "Saved bits: " + bits);
            Native950SkillProgress saved = Native950SkillProgress.capture(player);
            byte[] encoded = saved.encode();
            Native950SkillProgress restored = Native950SkillProgress.decode(
                    new DataInputStream(new ByteArrayInputStream(encoded)));
            require(restored.combatSettings == bits, "Version-5 round trip lost the combat settings");
            Native950CombatSettings.select(player, "all");
            Native950CombatSettings.setAutoRetaliate(player, true);
            restored.restore(player);
            require(Native950CombatSettings.snapshot(player) == bits, "Restore did not reinstate the saved settings");
            require(!player.getCombatDefinitions().isAutoRetaliate(), "Auto-retaliate did not survive the round trip");
            boolean[] selection = player.getCombatDefinitions().getMeleeCombatExperienceGain();
            require(!selection[0] && selection[1] && !selection[2], "Restored selection: " + Arrays.toString(selection));
            checks += 5;
            // The selection can never be emptied (Settings, 18 July 2016).
            require(Native950CombatSettings.validate(0) == (7 | Native950CombatSettings.RANGED_XP
                    | Native950CombatSettings.RANGED_DEFENCE_XP),
                    "An empty selection must fall back to every skill of its class");
            checks++;
            System.out.println("PASS combat settings: ;;nxt combatxp / retaliate survive a save version-5 round trip");
        } finally { channel.finishAndReleaseAll(); }
    }

    // ---------------------------------------------------------------- helpers

    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final FixedRolls rolls = new FixedRolls();
        final Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread(), rolls);
        final NPC npc;
        final Player player;

        Fixture(int npcId) { this(npcId, 1, 0); }
        /** Places the player {@code dx} east and {@code dy} north of the creature's footprint. */
        Fixture(int npcId, int dx, int dy) {
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(npcId);
            require(profile != null, "Missing melee profile for fixture " + npcId);
            int size = profile.size;
            WorldTile home = clearHome(size, dx, dy);
            npc = NPC.createNative950(npcId, home, profile.size);
            World.addNative950Npc(npc); World.updateEntityRegion(npc);
            combat.register(npc);
            require(combat.supports(npc), "Fixture creature was not admitted: " + npcId);
            WorldTile start = new WorldTile(home.getX() + size - 1 + dx, home.getY() + dy, home.getPlane());
            player = Player.createNative950("melee4-probe", start, channel);
            player.setActive(true);
            World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions();
            player.getAppearence().generateAppearenceData();
            combat.attach(player);
            // Enough life points that the creature's retaliation never ends a cadence probe early.
            setSkill(player, Skills.HITPOINTS, 99);
            player.setHitpoints(player.getMaxHitpoints());
        }
        void tick() {
            combat.beforeMovement(); player.processMovement(); npc.processNative950Movement(); combat.afterMovement();
        }
        List<Integer> damage() {
            List<Integer> values = new ArrayList<Integer>();
            for (com.rs.game.Hit hit : npc.getNextHits()) values.add(hit.getDamage());
            return values;
        }
        /** Runs {@code ticks} ticks and returns the ticks on which the creature took a hit. */
        int[] run(int ticks) {
            List<Integer> hits = new ArrayList<Integer>();
            for (int step = 1; step <= ticks; step++) {
                player.resetMasks(); npc.resetMasks();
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
            World.removeNative950Player(player); World.removeNative950Npc(npc);
            channel.finishAndReleaseAll();
        }
    }

    private static final class FixedRolls implements Native950MeleeCombat.Rolls {
        public boolean accurate(long attack, long defence) { return true; }
        public int damage(int maximum) { return maximum; }
        public double unit() { return 1.0; }
    }

    /** A clear Lumbridge footprint whose (dx, dy) neighbour is also standable. */
    private static WorldTile clearHome(int size, int dx, int dy) {
        World.getRegion(12850, true);
        for (int x = 3250; x <= 3262; x++) for (int y = 3230; y <= 3244; y++) {
            WorldTile tile = new WorldTile(x, y, 0);
            if (!Native950MeleeReach.clearFootprint(tile, size)) continue;
            WorldTile start = new WorldTile(x + size - 1 + dx, y + dy, 0);
            if (!Native950MeleeReach.clearFootprint(start, 1)) continue;
            if (dx + dy > 1 && Math.max(dx, dy) > 1
                    && !World.isFloorFree(0, x + size, y, 1)) continue;
            return tile;
        }
        throw new AssertionError("No clear 950 fixture footprint for size " + size + " offset " + dx + "," + dy);
    }

    private static Player bare(EmbeddedChannel channel) {
        Player player = Player.createNative950("melee4-gear", new WorldTile(3217, 3258, 0), channel);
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
    private static void maxCombatLevels(Player player) {
        for (int skill : new int[]{Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE, Skills.PRAYER,
                Skills.SLAYER, Skills.MINING, Skills.AGILITY, Skills.DUNGEONEERING, Skills.HITPOINTS})
            setSkill(player, skill, 99);
    }
    private static boolean near(double actual, double expected) { return Math.abs(actual - expected) < 1e-6; }
    private static byte[] hex(String value) {
        String s = value.replace(" ", "");
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        return b;
    }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
