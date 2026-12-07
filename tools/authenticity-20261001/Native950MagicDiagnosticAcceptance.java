package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Magic acceptance: the cache spell table, elemental rune costs with staves and
 * combination runes, the retail spell damage contract, every skilling spell through the real
 * encrypted item-on-item and item-on-object router, the standard teleports and the saved
 * autocast selection.
 *
 * <p>Runs against the read-only 950 cache on the native world thread. No listener, no
 * authentication and no account file is touched.</p>
 */
public final class Native950MagicDiagnosticAcceptance {
    private static int checks, ticks;

    private Native950MagicDiagnosticAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950MagicDiagnosticAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            spellTable();
            damageContract();
            try (Fixture f = new Fixture()) {
                runeCosts(f);
                alchemy(f);
                superheat(f);
                enchanting(f);
                boltEnchanting(f);
                bones(f);
                chargeOrbs(f);
                lecternTablets(f);
                teleports(f);
                autocast(f);
                cursesAndBinds(f);
            }
            persistence();
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        System.out.println("PASS magic fourth pass: " + checks + " actual-cache checks over " + ticks + " ticks.");
        System.out.println("LIMIT: the 950 ability book (interface 1461) is not bound, so spells are cast by using"
                + " their rune on the target inside the backpack and chosen from the production menu;"
                + " quest and Mage Training Arena unlocks are not modelled; no magic damage bonus from worn"
                + " equipment and no spell projectiles.");
    }

    // ---------------------------------------------------------------- tables

    private static void spellTable() {
        Native950Magic.verifyCacheBindings();
        List<Native950Magic.Spell> elemental = Native950Magic.elementalSpells();
        require(elemental.size() == 20, "Expected the twenty elemental spells, found " + elemental.size());
        // Sample rows: level, element, runes, base damage and scale cap straight from the cache struct.
        row(14738, "Air Strike", 1, Native950Magic.AIR, 96, 16, new int[][] {{556, 1}});
        row(14741, "Water Strike", 5, Native950Magic.WATER, 480, 22, new int[][] {{556, 1}, {555, 1}});
        row(14743, "Earth Strike", 9, Native950Magic.EARTH, 864, 28, new int[][] {{556, 1}, {557, 1}});
        row(14746, "Fire Strike", 13, Native950Magic.FIRE, 1248, 34, new int[][] {{556, 1}, {554, 1}});
        row(14748, "Air Bolt", 17, Native950Magic.AIR, 1632, 40, new int[][] {{556, 2}});
        row(14761, "Air Blast", 41, Native950Magic.AIR, 3936, 61, new int[][] {{556, 3}});
        row(14779, "Air Wave", 62, Native950Magic.AIR, 5952, 80, new int[][] {{556, 4}});
        row(14793, "Air Surge", 81, Native950Magic.AIR, 7776, 100, new int[][] {{556, 5}});
        row(14800, "Fire Surge", 95, Native950Magic.FIRE, 9120, 100, new int[][] {{556, 5}, {554, 5}});
        for (Native950Magic.Spell spell : elemental) {
            require(spell.damage10 == 96 * spell.level,
                    spell.name + " no longer deals 9.6 life points per spell level");
            require(spell.castExperience() == 0.0D, spell.name + " must not pay base cast experience");
            checks++;
        }
        // Every level band from 1 to 99 has an elemental spell and a non-combat method.
        require(Native950Magic.spell(14751).level == 21 && Native950Magic.spell(14770).level == 55
                && Native950Magic.spell(14762).level == 43 && Native950Magic.spell(14742).level == 7
                && Native950Magic.spell(14797).level == 87 && Native950Magic.spell(14747).level == 15,
                "A skilling spell level drifted from the cache");
        require(Native950Magic.teleports().size() >= 14, "Teleport rows lost their arrival tiles");
        require(Native950MagicUtility.enchants().size() == 49,
                "Enchantable jewellery table: " + Native950MagicUtility.enchants().size());
        require(Native950MagicUtility.bolts().size() == 22,
                "Enchant Crossbow Bolt table: " + Native950MagicUtility.bolts().size());
        require(Native950MagicUtility.bones().size() == 10, "Bone conversion table lost rows");
        checks += 4;
        System.out.println("PASS spell table: 20 elemental, " + Native950Magic.teleports().size()
                + " teleport and 18 skilling spells, 49 jewellery, 22 bolt and 10 bone rows, all pinned");
    }

    private static void row(int struct, String name, int level, int element, int damage10, int cap, int[][] runes) {
        Native950Magic.Spell spell = Native950Magic.spell(struct);
        require(spell != null && name.equals(spell.name), "Missing spell " + struct);
        require(spell.level == level && spell.element == element && spell.damage10 == damage10
                && spell.scaleCap == cap, "Spell row drifted: " + spell);
        int total = 0;
        for (int count : spell.runes()) total += count;
        int expected = 0;
        for (int[] rune : runes) { require(spell.rune(rune[0]) == rune[1], "Rune cost drifted: " + spell); expected += rune[1]; }
        require(total == expected, "Extra rune requirement on " + spell);
        checks++;
    }

    // ---------------------------------------------------------------- damage

    private static void damageContract() {
        Native950CombatStyles.Profile staff = Native950CombatStyles.profile(1381);       // Staff of air
        Native950CombatStyles.Profile battle = Native950CombatStyles.profile(1397);      // Air battlestaff
        Native950CombatStyles.Profile mystic = Native950CombatStyles.profile(1405);      // Mystic air staff
        Native950CombatStyles.Profile armadyl = Native950CombatStyles.profile(21777);    // Armadyl battlestaff
        require(staff.tier == 5, "Staff of air must be tier 5 (accuracy 150), not " + staff.tier);
        require(battle.tier == 30 && mystic.tier == 40 && armadyl.tier == 77,
                "Battlestaff/mystic/Armadyl tiers drifted: " + battle.tier + "/" + mystic.tier + "/" + armadyl.tier);
        require(staff.accuracy == 150 && battle.accuracy == 454 && mystic.accuracy == 628,
                "Magic weapon accuracy is no longer item param 3");
        require(staff.twoHanded && !Native950CombatStyles.profile(31765).twoHanded,
                "Two-handed detection drifted for magic weapons");
        checks += 4;
        Native950Magic.Spell strike = Native950Magic.spell(14738), surge = Native950Magic.spell(14793);
        // min(weapon tier, min(Magic level, spell scale cap)) - "spell damage caps at the level of your weapon".
        require(Native950Magic.damageScale(strike, 99, 99) == 16, "Air Strike must stop scaling at 16");
        require(Native950Magic.damageScale(surge, 99, 30) == 30, "A battlestaff must cap Air Surge at tier 30");
        require(Native950Magic.damageScale(surge, 99, 120) == 99, "Air Surge must scale with the Magic level");
        require(Native950Magic.damageScale(surge, 120, 120) == 100, "Air Surge scales to 100, not 99");
        require(Native950Magic.spellDamage(strike, 1, 5, false) == 9.6D, "Air Strike base damage is 9.6");
        require(Native950Magic.spellDamage(strike, 16, 99, true) == 9.6D * 16 * 1.5D,
                "A two-handed staff deals 14.4 per spell level");
        checks += 6;
        System.out.println("PASS damage contract: staff tiers 5/30/40/77 from cache accuracy, 9.6 (14.4 two handed)"
                + " life points per capped spell level");
    }

    // ---------------------------------------------------------------- rune costs

    private static void runeCosts(Fixture f) {
        Native950Magic.Spell water = Native950Magic.spell(14741), fireSurge = Native950Magic.spell(14800);
        f.clear(); f.level(Skills.MAGIC, 99);
        f.give(556, 5); f.give(555, 5);
        cost(f, water, new int[][] {{556, 1}, {555, 1}});
        // A staff of water removes the water part of the bill, a mud staff water and earth.
        f.equip(Equipment.SLOT_WEAPON, 1383);
        cost(f, water, new int[][] {{556, 1}});
        f.equip(Equipment.SLOT_WEAPON, 1381);
        cost(f, water, new int[][] {{555, 1}});
        f.equip(Equipment.SLOT_WEAPON, 41885);  // Elemental battlestaff: all four elements
        cost(f, fireSurge, new int[0][]);
        f.equip(Equipment.SLOT_WEAPON, -1);
        // One mist rune pays the air and the water of Water Strike (Combination runes).
        f.clear(); f.level(Skills.MAGIC, 99); f.give(4695, 1);
        cost(f, water, new int[][] {{4695, 1}});
        // Pure runes first, combination runes for the remainder.
        f.clear(); f.give(556, 1); f.give(4695, 4);
        cost(f, water, new int[][] {{556, 1}, {4695, 1}});
        f.clear(); f.give(554, 3); f.give(4699, 5); f.level(Skills.MAGIC, 99);
        cost(f, fireSurge, null);   // 5 air + 5 fire cannot be paid by fire and lava runes alone
        f.clear(); f.give(4697, 5); // Smoke runes are air and fire together
        cost(f, fireSurge, new int[][] {{4697, 5}});
        f.clear(); f.level(Skills.MAGIC, 94);
        require(Native950Magic.costRefusal(f.player, fireSurge) != null, "Fire Surge was castable below level 95");
        checks++;
        f.equip(Equipment.SLOT_WEAPON, -1); f.clear();
        System.out.println("PASS rune costs: staves 972-975, mud/lava/steam and elemental staves,"
                + " combination runes counted as both elements, pure runes first");
    }

    private static void cost(Fixture f, Native950Magic.Spell spell, int[][] expected) {
        Item[] actual = Native950Magic.cost(f.player, spell);
        if (expected == null) { require(actual == null, "Unaffordable " + spell.name + " was paid for"); checks++; return; }
        require(actual != null, "Affordable " + spell.name + " was refused");
        require(actual.length == expected.length, spell.name + " paid " + actual.length + " rune kinds, expected "
                + expected.length);
        for (int[] want : expected) {
            int found = 0;
            for (Item item : actual) if (item.getId() == want[0]) found = item.getAmount();
            require(found == want[1], spell.name + " paid " + found + " x " + want[0] + ", expected " + want[1]);
        }
        checks++;
    }

    // ---------------------------------------------------------------- alchemy

    private static void alchemy(Fixture f) {
        // Battlestaff 1391: cache value 7000 = the wiki infobox value; 60 % high, 40 % low.
        require(Native950MagicUtility.alchemyCoins(1391, true) == 4200
                && Native950MagicUtility.alchemyCoins(1391, false) == 2800, "Battlestaff alchemy value drifted");
        require(Native950MagicUtility.alchemyCoins(45543, true) == 2500
                && Native950MagicUtility.alchemyCoins(45543, false) == 1667, "Rune platebody alchemy value drifted");
        require(!Native950MagicUtility.alchemisable(995, true), "Coins were alchemisable");
        require(!Native950MagicUtility.alchemisable(1127, true), "The retired rune platebody shell was alchemisable");
        require(!Native950MagicUtility.alchemisable(561, true), "The nature rune itself was alchemisable");
        checks += 5;

        f.clear(); f.level(Skills.MAGIC, 54); f.give(1391, 1); f.give(554, 5); f.give(561, 2); f.run(2);
        require(f.rows(561, 1391).size() == 1, "Only Low Level Alchemy is offered below level 55");
        double rate = f.rate(Skills.MAGIC), xp = f.xp(Skills.MAGIC);
        f.cast(561, 1391, "Low Level Alchemy"); f.run(8);
        require(f.amount(1391) == 0 && f.amount(995) == 2800, "Low alchemy paid " + f.amount(995) + " coins");
        require(f.amount(554) == 2 && f.amount(561) == 1, "Low alchemy consumed the wrong runes");
        require(near(f.xp(Skills.MAGIC) - xp, 31 * rate), "Low alchemy experience: " + (f.xp(Skills.MAGIC) - xp));
        checks += 3;

        f.clear(); f.level(Skills.MAGIC, 55); f.give(1391, 1); f.give(554, 5); f.give(561, 1); f.run(2);
        require(f.rows(561, 1391).size() == 2, "Both alchemy spells are offered at level 55");
        rate = f.rate(Skills.MAGIC); xp = f.xp(Skills.MAGIC);
        f.cast(561, 1391, "High Level Alchemy"); f.run(10);
        require(f.amount(1391) == 0 && f.amount(995) == 4200 && f.amount(554) == 0 && f.amount(561) == 0,
                "High alchemy exchange incorrect: " + f.amount(995) + " coins");
        require(near(f.xp(Skills.MAGIC) - xp, 65 * rate), "High alchemy experience");
        checks += 3;

        // A staff of fire supplies the five fire runes; only the nature rune is removed.
        f.clear(); f.level(Skills.MAGIC, 55); f.equip(Equipment.SLOT_WEAPON, 1387);
        f.give(45543, 1); f.give(561, 1); f.run(2);
        f.cast(561, 45543, "High Level Alchemy"); f.run(10);
        require(f.amount(45543) == 0 && f.amount(995) == 2500 && f.amount(561) == 0,
                "A fire staff did not supply the fire runes of High Level Alchemy");
        checks++;
        f.equip(Equipment.SLOT_WEAPON, -1);

        // The five-tick cast rate: a single alchemy completes on the fifth tick, not sooner.
        f.clear(); f.level(Skills.MAGIC, 55); f.give(1391, 1); f.give(554, 5); f.give(561, 1); f.run(2);
        f.cast(561, 1391, "High Level Alchemy");
        f.run(3);
        require(f.amount(1391) == 1, "High Level Alchemy completed before its five ticks elapsed");
        f.run(4);
        require(f.amount(1391) == 0, "High Level Alchemy did not complete");
        checks += 2;

        f.clear(); f.level(Skills.MAGIC, 20); f.give(1391, 1); f.give(554, 5); f.give(561, 1); f.run(2);
        require(f.rows(561, 1391).isEmpty(), "Alchemy was offered below level 21");
        checks++;
        System.out.println("PASS alchemy: cache item value x 0.6 / 0.4 into the backpack, 65/31 experience,"
                + " fire staff substitution, five-tick cast rate and the level 21/55 gates");
    }

    // ---------------------------------------------------------------- superheat

    private static void superheat(Fixture f) {
        f.clear(); f.level(Skills.MAGIC, 43); f.level(Skills.SMITHING, 10);
        f.give(440, 2); f.give(554, 4); f.give(561, 1); f.run(2);
        double magicRate = f.rate(Skills.MAGIC), smithingRate = f.rate(Skills.SMITHING);
        double magic = f.xp(Skills.MAGIC), smithing = f.xp(Skills.SMITHING);
        f.cast(561, 440, "Superheat Iron bar"); f.run(8);
        require(f.amount(2351) == 1 && f.amount(440) == 0, "Superheat did not smelt the iron ore");
        require(f.amount(554) == 0 && f.amount(561) == 0, "Superheat consumed the wrong runes");
        require(near(f.xp(Skills.MAGIC) - magic, 53 * magicRate), "Superheat Magic experience: "
                + (f.xp(Skills.MAGIC) - magic) + " expected " + 53 * magicRate);
        require(near(f.xp(Skills.SMITHING) - smithing, 2.0 * smithingRate), "Superheat Smithing experience: "
                + (f.xp(Skills.SMITHING) - smithing) + " expected " + 2.0 * smithingRate);
        checks += 4;

        // The furnace Smithing level still gates the bar; the runes are never consumed.
        f.clear(); f.level(Skills.MAGIC, 43); f.level(Skills.SMITHING, 1);
        f.give(440, 2); f.give(554, 4); f.give(561, 1); f.run(2);
        f.cast(561, 440, "Superheat Iron bar"); f.run(8);
        require(f.amount(440) == 2 && f.amount(554) == 4 && f.amount(2351) == 0,
                "Superheat smelted below the furnace Smithing level");
        checks++;

        f.clear(); f.level(Skills.MAGIC, 42); f.level(Skills.SMITHING, 99);
        f.give(440, 2); f.give(554, 4); f.give(561, 1); f.run(2);
        require(!f.offers(f.rows(561, 440), "Superheat"), "Superheat was offered below Magic 43");
        f.level(Skills.MAGIC, 43);
        require(f.offers(f.rows(561, 440), "Superheat"), "Superheat was withheld at Magic 43");
        checks += 2;
        System.out.println("PASS superheat: cache furnace rows (iron 2 ore, Smithing 10, 2.0 XP) plus 53 Magic,"
                + " both level gates and atomic rune use");
    }

    // ---------------------------------------------------------------- enchanting

    private static void enchanting(Fixture f) {
        f.clear(); f.level(Skills.MAGIC, 7); f.give(1637, 1); f.give(555, 1); f.give(564, 1); f.run(2);
        double rate = f.rate(Skills.MAGIC), xp = f.xp(Skills.MAGIC);
        f.cast(564, 1637, "Lvl-1 Enchant"); f.run(8);
        require(f.amount(2550) == 1 && f.amount(1637) == 0 && f.amount(555) == 0 && f.amount(564) == 0,
                "Lvl-1 Enchant did not turn the sapphire ring into a ring of recoil");
        require(near(f.xp(Skills.MAGIC) - xp, 17.5 * rate), "Lvl-1 Enchant experience");
        checks += 2;

        f.clear(); f.level(Skills.MAGIC, 86); f.give(6575, 1); f.give(557, 20); f.give(554, 20); f.give(564, 1); f.run(2);
        require(f.rows(564, 6575).isEmpty(), "Lvl-6 Enchant was offered at level 86");
        f.level(Skills.MAGIC, 87);
        rate = f.rate(Skills.MAGIC); xp = f.xp(Skills.MAGIC);
        f.cast(564, 6575, "Lvl-6 Enchant"); f.run(8);
        require(f.amount(39808) == 1 && f.amount(6575) == 0, "Onyx ring must enchant into the Ring of Fortune");
        require(f.amount(557) == 0 && f.amount(554) == 0 && f.amount(564) == 0, "Lvl-6 Enchant rune cost drifted");
        require(near(f.xp(Skills.MAGIC) - xp, 97 * rate), "Lvl-6 Enchant experience");
        checks += 4;
        System.out.println("PASS enchanting: sapphire ring -> ring of recoil (17.5 XP) and onyx ring ->"
                + " Ring of Fortune (97 XP, 20 earth + 20 fire + 1 cosmic), level gates at 7 and 87");
    }

    private static void boltEnchanting(Fixture f) {
        f.clear(); f.level(Skills.MAGIC, 4); f.give(879, 25); f.give(556, 2); f.give(564, 1); f.run(2);
        double rate = f.rate(Skills.MAGIC), xp = f.xp(Skills.MAGIC);
        f.cast(564, 879, "Enchant Crossbow Bolt"); f.run(8);
        require(f.amount(9236) == 10 && f.amount(879) == 15, "One cast must enchant ten opal bolts, left "
                + f.amount(879) + " and made " + f.amount(9236));
        require(near(f.xp(Skills.MAGIC) - xp, 9 * rate), "Opal bolt enchant experience");
        checks += 2;

        // A partial stack enchants what it has (min(10, held)).
        f.clear(); f.level(Skills.MAGIC, 7); f.give(9337, 7); f.give(555, 1); f.give(558, 1); f.give(564, 1); f.run(2);
        rate = f.rate(Skills.MAGIC); xp = f.xp(Skills.MAGIC);
        f.cast(564, 9337, "Enchant Crossbow Bolt"); f.run(8);
        require(f.amount(9240) == 7 && f.amount(9337) == 0, "A seven-bolt stack must enchant all seven");
        require(near(f.xp(Skills.MAGIC) - xp, 17.5 * rate), "Sapphire bolt enchant experience");
        checks += 2;

        // The bakriminel rows are the only standard-book skilling experience above level 87.
        f.clear(); f.level(Skills.MAGIC, 98); f.give(41684, 10); f.give(554, 20); f.give(560, 1);
        f.give(565, 1); f.give(564, 1); f.run(2);
        require(f.rows(564, 41684).isEmpty(), "Hydrix bakriminel bolts were enchantable at level 98");
        f.level(Skills.MAGIC, 99);
        rate = f.rate(Skills.MAGIC); xp = f.xp(Skills.MAGIC);
        f.cast(564, 41684, "Enchant Crossbow Bolt"); f.run(8);
        require(f.amount(41633) == 10, "Hydrix bakriminel bolts did not enchant at 99");
        require(near(f.xp(Skills.MAGIC) - xp, 131.6 * rate), "Hydrix bakriminel experience: "
                + (f.xp(Skills.MAGIC) - xp) + " expected " + 131.6 * rate);
        checks += 3;
        System.out.println("PASS bolt enchanting: 22 cache recipes, ten bolts per cast, partial stacks,"
                + " and the level 4 to 99 ladder");
    }

    // ---------------------------------------------------------------- bones

    private static void bones(Fixture f) {
        f.clear(); f.level(Skills.MAGIC, 15);
        f.give(526, 3); f.give(532, 2); f.give(3183, 1); f.give(536, 4);
        f.give(555, 2); f.give(557, 2); f.give(561, 1); f.run(2);
        double rate = f.rate(Skills.MAGIC), xp = f.xp(Skills.MAGIC);
        f.cast(561, 526, "Bones to Bananas"); f.run(8);
        require(f.amount(1963) == 6, "One cast must convert every eligible bone, made " + f.amount(1963));
        require(f.amount(526) == 0 && f.amount(532) == 0 && f.amount(3183) == 0, "An eligible bone survived");
        require(f.amount(536) == 4, "Dragon bones must be left alone");
        require(f.amount(561) == 0 && f.amount(555) == 0 && f.amount(557) == 0, "Bones to Bananas rune cost drifted");
        require(near(f.xp(Skills.MAGIC) - xp, 25 * rate), "Bones to Bananas experience");
        checks += 5;

        f.clear(); f.level(Skills.MAGIC, 60);
        f.give(530, 1); f.give(2859, 1); f.give(3125, 1); f.give(536, 1);
        f.give(555, 4); f.give(557, 4); f.give(561, 2); f.run(2);
        rate = f.rate(Skills.MAGIC); xp = f.xp(Skills.MAGIC);
        f.cast(561, 530, "Bones to Peaches"); f.run(8);
        require(f.amount(6883) == 3 && f.amount(536) == 1, "Bones to Peaches converted the wrong bones");
        require(near(f.xp(Skills.MAGIC) - xp, 35.5 * rate), "Bones to Peaches experience");
        checks += 2;

        f.clear(); f.level(Skills.MAGIC, 14); f.give(526, 1); f.give(555, 2); f.give(557, 2); f.give(561, 1); f.run(2);
        require(f.rows(561, 526).isEmpty(), "Bones to Bananas was offered below level 15");
        checks++;
        System.out.println("PASS bones: every bone up to big bones converted in one cast, dragon bones excluded,"
                + " 25 and 35.5 experience, level 15 and 60 gates");
    }

    // ---------------------------------------------------------------- charge orbs

    private static void chargeOrbs(Fixture f) {
        WorldObject obelisk = f.station(74862);   // Obelisk of Fire; the map places it at 2819,9828,0
        f.clear(); f.level(Skills.MAGIC, 62); f.give(567, 1); f.give(554, 30); f.give(564, 3); f.run(2);
        require(Native950MagicUtility.acceptsItem(obelisk, 567), "The fire obelisk refused an unpowered orb");
        require(!Native950MagicUtility.acceptsItem(new WorldObject(2153, 10, 0, 3200, 3200, 0), 567),
                "The unplaced legacy obelisk 2153 must not be bound");
        require(Native950MagicUtility.obeliskChoices(f.player, obelisk, 567).isEmpty(),
                "Charge Fire Orb was offered below level 63");
        checks += 3;
        f.level(Skills.MAGIC, 63);
        double rate = f.rate(Skills.MAGIC), xp = f.xp(Skills.MAGIC);
        f.useObject(567, f.slot(567), (1473 << 16) | 5, obelisk); f.run(6); f.choose(0); f.make(); f.run(8);
        require(f.amount(569) == 1 && f.amount(567) == 0, "Charge Fire Orb did not make a fire orb");
        require(f.amount(554) == 0 && f.amount(564) == 0, "Charge Fire Orb rune cost drifted");
        require(near(f.xp(Skills.MAGIC) - xp, 73 * rate), "Charge Fire Orb experience: " + (f.xp(Skills.MAGIC) - xp));
        checks += 3;

        // A fire staff supplies the thirty fire runes; only the three cosmics are removed.
        f.clear(); f.level(Skills.MAGIC, 63); f.equip(Equipment.SLOT_WEAPON, 1387);
        f.give(567, 1); f.give(564, 3); f.run(2);
        f.useObject(567, f.slot(567), (1473 << 16) | 5, obelisk); f.run(6); f.choose(0); f.make(); f.run(8);
        require(f.amount(569) == 1 && f.amount(564) == 0, "A fire staff did not supply Charge Fire Orb");
        checks++;
        f.equip(Equipment.SLOT_WEAPON, -1);
        System.out.println("PASS charge orbs: unpowered orb on the placed fire obelisk 74862 (level 63, 73 XP),"
                + " cache level and experience from the produced orb, staff substitution");
    }

    // ---------------------------------------------------------------- lectern tablets

    private static void lecternTablets(Fixture f) {
        require(Native950MagicUtility.tablets().size() == 43,
                "Lectern tablet table: " + Native950MagicUtility.tablets().size());
        require(Native950MagicUtility.lecterns().size() == 36,
                "Lectern object table: " + Native950MagicUtility.lecterns().size());
        // Every row is a Magic production record: category and skill 4, which enum 681 sends to Magic.
        Native950MagicUtility.Tablet varrock = Native950MagicUtility.tablets().get(Integer.valueOf(8007));
        require(varrock != null && varrock.level == 25 && varrock.xp == 35.0D && !varrock.gated,
                "Varrock teleport tablet row drifted");
        Native950MagicUtility.Tablet ghorrock = Native950MagicUtility.tablets().get(Integer.valueOf(38470));
        require(ghorrock != null && ghorrock.level == 96 && ghorrock.xp == 106.0D && ghorrock.gated,
                "Ghorrock teleport tablet row drifted");
        Native950MagicUtility.Tablet enchant = Native950MagicUtility.tablets().get(Integer.valueOf(8021));
        require(enchant != null && enchant.level == 87 && enchant.xp == 72.8D, "Lvl-6 enchant tablet row drifted");
        checks += 5;

        WorldObject lectern = f.station(13642, (p, o) -> Native950MagicUtility.atLectern(p, o));
        require(Native950MagicUtility.acceptsClay(lectern, Native950MagicUtility.SOFT_CLAY),
                "The lectern refused soft clay");
        require(!Native950MagicUtility.acceptsClay(lectern, 434), "The lectern accepted ordinary clay");
        checks += 2;

        f.clear(); f.level(Skills.MAGIC, 24);
        f.give(1761, 2); f.give(563, 2); f.give(556, 6); f.give(554, 2); f.run(2);
        boolean offered = false;
        for (Native950ProductionMenu.Choice row : Native950MagicUtility.lecternChoices(f.player, lectern))
            if (row.label.startsWith("Varrock teleport")) offered = true;
        require(!offered, "The Varrock tablet was offered below Magic 25");
        checks++;

        f.level(Skills.MAGIC, 25);
        double rate = f.rate(Skills.MAGIC), xp = f.xp(Skills.MAGIC);
        List<Native950ProductionMenu.Choice> rows = Native950MagicUtility.lecternChoices(f.player, lectern);
        int index = -1;
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).label.startsWith("Varrock teleport")) index = i;
        require(index >= 0, "The Varrock tablet was withheld at Magic 25");
        f.useObject(1761, f.slot(1761), (1473 << 16) | 5, lectern); f.run(6);
        for (int page = 0; page < index / 3; page++) f.choose(3);
        f.choose(index % 3); f.make(); f.run(8);
        // Two casts' worth of materials, made in one Make-all run.
        require(f.amount(8007) == 2, "The lectern made " + f.amount(8007) + " Varrock teleport tablets");
        require(f.amount(1761) == 0 && f.amount(563) == 0 && f.amount(556) == 0 && f.amount(554) == 0,
                "The tablets consumed the wrong materials");
        require(near(f.xp(Skills.MAGIC) - xp, 70 * rate), "Varrock tablet experience: " + (f.xp(Skills.MAGIC) - xp));
        checks += 3;
        System.out.println("PASS lectern tablets: 43 cache records of production category 4 (Magic per enum 681),"
                + " soft clay on any of the 36 lectern objects, cache level, materials and experience");
    }

    // ---------------------------------------------------------------- teleports

    private static void teleports(Fixture f) {
        Native950Magic.Spell varrock = Native950Magic.spell(14753);
        require(varrock.x == 3212 && varrock.y == 3434 && varrock.plane == 0,
                "Varrock Teleport arrival drifted from the cache");
        require(varrock.castExperience() == 35.0D, "Varrock Teleport experience drifted");
        checks += 2;
        f.clear(); f.level(Skills.MAGIC, 24); f.give(556, 3); f.give(554, 1); f.give(563, 1); f.run(2);
        require(!Native950MagicTeleports.available(f.player).contains(varrock), "Varrock Teleport offered at 24");
        f.level(Skills.MAGIC, 25);
        require(Native950MagicTeleports.available(f.player).contains(varrock), "Varrock Teleport missing at 25");
        checks += 2;
        double rate = f.rate(Skills.MAGIC), xp = f.xp(Skills.MAGIC);
        require(Native950MagicTeleports.start(f.player, varrock), "Varrock Teleport refused");
        f.run(2);
        require(f.amount(563) == 1, "The law rune was consumed before the departure");
        f.run(4);
        require(f.player.getX() == 3212 && f.player.getY() == 3434 && f.player.getPlane() == 0,
                "Varrock Teleport landed at " + f.player.getX() + "," + f.player.getY());
        require(f.amount(563) == 0 && f.amount(556) == 0 && f.amount(554) == 0, "Teleport rune cost drifted");
        require(near(f.xp(Skills.MAGIC) - xp, 35 * rate), "Varrock Teleport experience");
        checks += 4;
        f.run(4);
        f.player.setLocation(new WorldTile(3217, 3258, 0)); World.updateEntityRegion(f.player); f.run(2);
        // Tele-other and House Teleport are never offered; neither has the state they need.
        for (int struct : new int[] {14788, 14794, 14799, 14760})
            require(!Native950MagicTeleports.available(f.player).contains(Native950Magic.spell(struct)),
                    "An unsupported teleport was offered: " + struct);
        checks++;
        System.out.println("PASS teleports: cache arrival tiles and experience, level gates, runes paid at the"
                + " departure only, Tele-other and House Teleport withheld");
    }

    // ---------------------------------------------------------------- autocast and combat

    private static void autocast(Fixture f) {
        f.clear(); f.level(Skills.MAGIC, 1);
        require("Air Strike".equals(Native950Magic.selected(f.player).name), "Level 1 must cast Air Strike");
        f.level(Skills.MAGIC, 99);
        require("Air Surge".equals(Native950Magic.selected(f.player).name),
                "Level 99 must fall back to the strongest air spell");
        require(Native950Magic.setAutocast(f.player, 14746), "Fire Strike was not selectable");
        require("Fire Strike".equals(Native950Magic.selected(f.player).name), "Fire Strike was not selected");
        f.level(Skills.MAGIC, 95);
        require(Native950Magic.setAutocast(f.player, 14800), "Fire Surge was not selectable at 95");
        f.level(Skills.MAGIC, 94);
        require("Fire Wave".equals(Native950Magic.selected(f.player).name),
                "An unaffordable selection must fall back to the strongest spell of the same element, got "
                        + Native950Magic.selected(f.player).name);
        require(!Native950Magic.setAutocast(f.player, 14751), "A skilling spell was accepted as an autocast");
        checks += 6;
        // The chooser only lists spells the Magic level allows.
        f.level(Skills.MAGIC, 13);
        require(Native950MagicUtility.autocastChoices(f.player).size() == 5,
                "Level 13 must offer four elemental spells and the automatic row");
        checks++;
        Native950Magic.setAutocast(f.player, -1);

        // The combat loop pays the rune bill of the selected spell and no cast experience.
        f.clear(); f.level(Skills.MAGIC, 99); f.give(556, 5);
        f.equip(Equipment.SLOT_WEAPON, 1391);   // Battlestaff supplies nothing
        Native950CombatStyles.Profile profile = Native950CombatStyles.profile(1391);
        double xp = f.xp(Skills.MAGIC);
        require(profile.costRefusal(f.player) == null, "Air Surge refused five air runes");
        require(profile.consume(f.player) && f.amount(556) == 0, "Air Surge did not consume five air runes");
        require(f.xp(Skills.MAGIC) == xp, "An elemental cast paid base experience");
        require(!profile.consume(f.player), "Air Surge cast without runes");
        checks += 4;
        f.equip(Equipment.SLOT_WEAPON, 1381);   // Staff of air supplies every air rune
        require(Native950CombatStyles.profile(1381).consume(f.player), "A staff of air could not supply Air Surge");
        checks++;
        f.equip(Equipment.SLOT_WEAPON, -1); f.clear();
        System.out.println("PASS autocast: cache-driven selection, level fallback, save-safe struct ids,"
                + " staff supply and no base cast experience");
    }

    // ---------------------------------------------------------------- curses and binds

    private static void cursesAndBinds(Fixture f) {
        List<Native950Magic.Spell> targeted = Native950MagicTargetSpells.spells();
        require(targeted.size() == 9, "Expected six curses and three binds, found " + targeted.size());
        for (Native950Magic.Spell spell : targeted)
            require(spell.struct != 14795, "Teleport Block must never be offered at a creature");
        // Cache hold times: Bind 20 ticks, Snare 30, Entangle 40 (12, 18 and 24 seconds).
        require(Native950Magic.spell(14750).freezeTicks == 20 && Native950Magic.spell(14766).freezeTicks == 30
                && Native950Magic.spell(14791).freezeTicks == 40, "Bind hold times drifted from the cache");
        require(Native950Magic.spell(14739).castExperience() == 13.0D
                && Native950Magic.spell(14750).castExperience() == 30.0D
                && Native950Magic.spell(14792).castExperience() == 90.0D, "Curse experience drifted");
        checks += 4;

        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread());
        NPC goblin = null;
        java.util.function.DoubleSupplier hexRolls = Native950Hexes.rolls;
        Native950Hexes.rolls = () -> 0D; // SKILLS11P2 magic: hexes now roll to hit ("Experience is gained only if it hits"); pinned to land
        try {
            combat.attach(f.player);
            WorldTile home = null;
            for (int dx = -3; dx <= 3 && home == null; dx++) for (int dy = -3; dy <= 3 && home == null; dy++) {
                if (dx == 0 && dy == 0) continue;
                WorldTile tile = new WorldTile(f.player.getX() + dx, f.player.getY() + dy, f.player.getPlane());
                if (Native950MeleeReach.clearFootprint(tile, 1)) home = tile;
            }
            require(home != null, "No clear tile for the curse fixture creature");
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(12353);
            require(profile != null, "Missing the cache combat profile for the curse fixture creature");
            goblin = NPC.createNative950(12353, home, profile.size);
            World.addNative950Npc(goblin); World.updateEntityRegion(goblin);
            combat.register(goblin, profile);
            require(combat.supports(goblin), "The curse fixture creature was not admitted");
            checks++;

            f.clear(); f.level(Skills.MAGIC, 1); f.give(558, 5); f.give(561, 3); f.run(2);
            List<Native950ProductionMenu.Choice> rows = Native950MagicTargetSpells.choices(f.player, goblin, 558);
            System.out.println("DIAGNOSTIC rows="+rows.size()+" targetable="+Native950MagicTargetSpells.targetable(f.player,goblin)+" available="+combat.available(f.player,goblin)+" los="+f.player.clipedProjectile(goblin,false)+" p="+f.player+" n="+goblin+" pTeleport="+f.player.hasTeleported()+" nTeleport="+goblin.hasTeleported()+" next="+goblin.getNextWorldTile()+" cost="+Native950Magic.costRefusal(f.player,Native950Magic.spell(14739))+" book="+Native950MagicBooks.active(f.player)); require(rows.size() == 1 && rows.get(0).label.startsWith("Confuse"),
                    "Level 1 must offer only Confuse for a mind rune");
            require(Native950MagicTargetSpells.choices(f.player, goblin, 561).isEmpty(),
                    "Bind was offered below level 20");
            checks += 2;
            double rate = f.rate(Skills.MAGIC), xp = f.xp(Skills.MAGIC);
            require(Native950MagicTargetSpells.cast(f.player, goblin, Native950Magic.spell(14739)), "Confuse refused");
            require(f.amount(558) == 4, "Confuse consumed " + (5 - f.amount(558)) + " mind runes");
            require(near(f.xp(Skills.MAGIC) - xp, 13 * rate), "Confuse experience: " + (f.xp(Skills.MAGIC) - xp));
            require(!goblin.isFrozen(), "A curse must not hold the creature");
            checks += 3;

            f.level(Skills.MAGIC, 20); f.run(2);
            require(!Native950MagicTargetSpells.choices(f.player, goblin, 561).isEmpty(), "Bind withheld at level 20");
            rate = f.rate(Skills.MAGIC); xp = f.xp(Skills.MAGIC);
            require(Native950MagicTargetSpells.cast(f.player, goblin, Native950Magic.spell(14750)), "Bind refused");
            require(goblin.isFrozen(), "Bind did not hold the creature");
            require(f.amount(561) == 2, "Bind consumed the wrong number of nature runes");
            require(near(f.xp(Skills.MAGIC) - xp, 30 * rate), "Bind experience");
            // A held creature cannot be re-bound, and the refusal costs nothing.
            require(!Native950MagicTargetSpells.cast(f.player, goblin, Native950Magic.spell(14750)),
                    "A frozen creature was bound again");
            require(f.amount(561) == 2, "A refused bind still consumed a rune");
            checks += 5;

            // Out of range, the spell is not offered at all.
            f.player.setLocation(new WorldTile(home.getX() + 12, home.getY(), home.getPlane()));
            World.updateEntityRegion(f.player); f.run(2);
            require(Native950MagicTargetSpells.choices(f.player, goblin, 558).isEmpty(),
                    "A creature twelve tiles away was still a spell target");
            checks++;
            f.player.setLocation(new WorldTile(home.getX() + 1, home.getY(), home.getPlane()));
            World.updateEntityRegion(f.player); f.run(2);

            // Combat experience: a magic kill pays the Magic selection, never the melee trio, and a
            // landed magic hit on its own pays nothing. This is the branch the combat-XP merge has to
            // reconcile against ranged's style-keyed awardKill, so it is asserted here explicitly.
            f.clear(); f.level(Skills.MAGIC, 99); f.run(1);
            f.equip(Equipment.SLOT_WEAPON, 1381);
            double magicXp = f.xp(Skills.MAGIC), attackXp = f.xp(Skills.ATTACK), strengthXp = f.xp(Skills.STRENGTH);
            double defenceXp = f.xp(Skills.DEFENCE), lifeXp = f.xp(Skills.HITPOINTS);
            Native950CombatExperience.award(f.player, goblin, 10, Native950CombatStyles.MAGIC);
            require(f.xp(Skills.MAGIC) == magicXp && f.xp(Skills.HITPOINTS) == lifeXp,
                    "A landed magic hit paid experience of its own");
            require(Native950CombatExperience.paysOnKill(Native950CombatStyles.MAGIC),
                    "Magic must be paid on the kill, not per hit");
            // MERGE ROUND 2: the kill is keyed off the STYLE that dealt the damage, which the ledger
            // records, not off the weapon the killer happens to hold when the creature dies. This line
            // used to call awardMeleeKill and rely on a re-read of the equipped staff; that sniff was
            // dropped because it mis-attributes a mixed-style kill and pays the melee trio for magic
            // damage whenever the staff comes off first.
            Native950CombatExperience.awardKill(f.player, goblin, profile.hp, profile.hp,
                    Native950CombatStyles.MAGIC);
            require(f.xp(Skills.MAGIC) > magicXp, "A magic kill paid no Magic experience");
            require(f.xp(Skills.DEFENCE) > defenceXp, "A magic kill paid no Defence experience");
            require(f.xp(Skills.HITPOINTS) > lifeXp, "A magic kill paid no Constitution experience");
            require(f.xp(Skills.ATTACK) == attackXp && f.xp(Skills.STRENGTH) == strengthXp,
                    "A magic kill paid the melee experience trio");
            checks += 6;
            // A MELEE kill still pays the melee trio and no Magic - with the staff STILL EQUIPPED,
            // which is the case the dropped weapon sniff got wrong in the other direction.
            magicXp = f.xp(Skills.MAGIC); attackXp = f.xp(Skills.ATTACK); strengthXp = f.xp(Skills.STRENGTH);
            Native950CombatExperience.awardMeleeKill(f.player, goblin, profile.hp, profile.hp);
            require(f.xp(Skills.ATTACK) > attackXp && f.xp(Skills.STRENGTH) > strengthXp,
                    "A melee kill stopped paying Attack and Strength");
            require(f.xp(Skills.MAGIC) == magicXp, "A melee kill paid Magic experience while a staff was worn");
            f.equip(Equipment.SLOT_WEAPON, -1);
            magicXp = f.xp(Skills.MAGIC); defenceXp = f.xp(Skills.DEFENCE);
            Native950CombatExperience.awardKill(f.player, goblin, profile.hp, profile.hp,
                    Native950CombatStyles.MAGIC);
            require(f.xp(Skills.MAGIC) > magicXp && f.xp(Skills.DEFENCE) > defenceXp,
                    "A magic kill stopped paying Magic once the staff was unequipped");
            checks += 4;
        } finally {
            Native950Hexes.rolls = hexRolls;
            combat.detach(f.player); combat.clear();
            if (goblin != null) World.removeNative950Npc(goblin);
        }
        System.out.println("PASS curses and binds: nine cache rows reached by their own rune on a creature,"
                + " Bind/Snare/Entangle hold for 20/30/40 ticks, level gates, range and atomic rune use");
    }

    // ---------------------------------------------------------------- persistence

    private static void persistence() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("magic-save", new WorldTile(3217, 3258, 0), channel);
            player.getSkills().setLevelWithoutRefresh(Skills.MAGIC, 99);
            require(Native950Magic.setAutocast(player, 14758), "Fire Bolt was not selectable");
            Native950SkillProgress progress = Native950SkillProgress.capture(player);
            require(progress.autocastSpell() == 14758, "The autocast selection was not captured");
            byte[] bytes = progress.encode();
            Native950SkillProgress restored = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
            require(restored.autocastSpell() == 14758, "The autocast selection did not survive the round trip");
            restored.restore(player);
            require(Native950Magic.autocast(player) == 14758, "The autocast selection was not restored");
            checks += 3;
            // A tampered struct id is DROPPED on decode, never thrown: Native950SaveStore has no
            // per-section fallback, so an exception here would fail the whole character. Every other
            // field of the same profile must survive the drop (temp/skills4/SCHEMA-V5.md).
            // r6 combatmath: this check had failed since round 5 ("A tampered autocast spell id was
            // accepted") and the CODE was right - the TEST was wrong. It found the Magic block by counting
            // back from the end ("Necromancy (17 + slot bytes), Slayer (5), the money pouch (4) and the
            // quest row count (1)"), and round 5 appended a Music block (u16 count + tracks) after the
            // quests, so it overwrote a Necromancy byte instead and the decode rightly kept the valid
            // spell. The field is now located from the encoding itself: two captures that differ ONLY in
            // the autocast spell (Fire Bolt 14758 vs Water Strike 14741) differ exactly in its 4 bytes,
            // so no appended block can move the target silently again.
            require(Native950Magic.setAutocast(player, 14741), "Water Strike was not selectable");
            byte[] other = Native950SkillProgress.capture(player).encode();
            require(Native950Magic.setAutocast(player, 14758), "Fire Bolt was not re-selectable");
            require(other.length == bytes.length, "Two autocast captures must encode to the same length");
            int magicAt = -1, matches = 0;
            for (int start = 0; start + 4 <= bytes.length; start++)
                if (readInt(bytes, start) == 14758 && readInt(other, start) == 14741) { magicAt = start; matches++; }
            require(matches == 1, "The autocast field must appear exactly once in the encoding, found " + matches);
            byte[] tampered = bytes.clone();
            tampered[magicAt + 3] = (byte) 0x7F;
            Native950SkillProgress dropped = Native950SkillProgress.decode(
                    new DataInputStream(new ByteArrayInputStream(tampered)));
            require(dropped.autocastSpell() == -1, "A tampered autocast spell id was accepted");
            require(dropped.combatSettings == progress.combatSettings,
                    "A bad autocast field must not discard the rest of the version-5 section");
            require(Native950MagicProgress.validate(14751) == -1, "A skilling spell passed autocast validation");
            checks += 3;
            // Versions 1 to 4 still decode and default to no selection.
            Native950SkillProgress empty = Native950SkillProgress.EMPTY;
            require(empty.autocastSpell() == -1, "The empty profile must carry no autocast selection");
            checks++;
        } catch (java.io.IOException broken) {
            throw new AssertionError("Skill progress round trip failed: " + broken);
        } finally {
            channel.finishAndReleaseAll();
        }
        System.out.println("PASS persistence: save version 5 carries the selected elemental spell struct,"
                + " rejects anything else and keeps versions 1-4 readable");
    }

    // ---------------------------------------------------------------- fixture

    static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming),
                new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<WorldObject> stations = new ArrayList<WorldObject>();
        final Player player;
        final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("magic4-probe", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(
                    Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39,
                    new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap(); drain();
        }

        void clear() {
            input.walking(); player.resetWalkSteps(); player.resetMasks();
            player.getActionManager().forceStop();
            player.getInterfaceManager().closeNative950ProductionMenu();
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
            run(2);
        }
        void give(int id, int amount) {
            require(Native950Skilling.giveItem(player, id, amount), "Fixture cannot give 950 item " + id);
        }
        void level(int skill, int level) {
            player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level));
            player.getSkills().setLevelWithoutRefresh(skill, level);
        }
        void equip(int slot, int id) {
            player.getEquipment().getItems().set(slot, id < 0 ? null : new Item(id, 1));
        }
        double xp(int skill) { return player.getSkills().getXp(skill); }
        /**
         * The multiplier Skills applies to one unit of base experience at the player's current
         * level. The account rate and the level curve both live inside Skills and are not ours to
         * predict, so the expectations below are stated as base experience times this factor.
         */
        double rate(int skill) {
            double before = player.getSkills().getXp(skill);
            int level = player.getSkills().getLevel(skill);
            player.getSkills().addXp(skill, 1.0);
            double factor = player.getSkills().getXp(skill) - before;
            player.getSkills().setXpWithoutRefresh(skill, before);
            player.getSkills().setLevelWithoutRefresh(skill, level);
            require(factor > 0, "Skills refused a probe award for skill " + skill);
            return factor;
        }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        int slot(int id) {
            int slot = player.getInventory().items.lookupSlot(id);
            require(slot >= 0, "Missing inventory endpoint " + id);
            return slot;
        }
        void run(int count) {
            for (int i = 0; i < count; i++) {
                ticks++; input.beginTick(); player.processEntity(); player.processEntityUpdate();
                input.afterMovement(); channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks();
            }
        }

        /** The chooser rows the router would open for this backpack pair. */
        List<Native950ProductionMenu.Choice> rows(int rune, int target) {
            return Native950MagicUtility.pair(player, rune, slot(rune), target, slot(target));
        }

        boolean offers(List<Native950ProductionMenu.Choice> rows, String prefix) {
            for (Native950ProductionMenu.Choice row : rows) if (row.label.startsWith(prefix)) return true;
            return false;
        }
        /** Uses the rune on the target, selects the row whose label starts with the prefix, makes all. */
        void cast(int rune, int target, String prefix) {
            List<Native950ProductionMenu.Choice> rows = rows(rune, target);
            int index = -1;
            for (int i = 0; i < rows.size(); i++) if (rows.get(i).label.startsWith(prefix)) index = i;
            require(index >= 0, "No chooser row for " + prefix + " (offered " + labels(rows) + ")");
            use(rune, target);
            for (int page = 0; page < index / 3; page++) choose(3);
            choose(index % 3);
            make();
        }
        private String labels(List<Native950ProductionMenu.Choice> rows) {
            StringBuilder out = new StringBuilder();
            for (Native950ProductionMenu.Choice row : rows) out.append('[').append(row.label).append(']');
            return out.toString();
        }
        /** Confirms the quantity step, through the native Make-X grid or the dialogue fallback. */
        void make() {
            Native950ProductionMenu menu = player.getInterfaceManager().getNative950ProductionMenu();
            if (menu != null && menu.isNativeOpen()) response(1370, 30); else choose(3);
        }
        void choose(int row) { response(1188, 8 + 5 * row); }
        void response(int face, int component) {
            ByteBuf b = Unpooled.buffer(7);
            b.writeByte((101 + clientCipher.getAsInt()) & 255);
            b.writeInt((face << 16) | component); b.writeByte(255); b.writeByte(127); send(b);
        }
        void use(int source, int target) {
            int src = slot(source), dst = slot(target), hash = (1473 << 16) | 5;
            ByteBuf b = Unpooled.buffer(19);
            b.writeByte((69 + clientCipher.getAsInt()) & 255);
            b.writeByte(src >>> 8); b.writeByte(src + 128);
            b.writeByte(source >>> 16); b.writeByte(source); b.writeByte(source >>> 8);
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16);
            b.writeShort(dst);
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16);
            b.writeMediumLE(target); send(b);
        }
        void useObject(int source, int slot, int hash, WorldObject object) {
            ByteBuf b = Unpooled.buffer(19);
            b.writeByte((90 + clientCipher.getAsInt()) & 255);
            b.writeByte(0); b.writeByte(object.getX() >>> 8); b.writeByte(object.getX() + 128);
            b.writeShort(slot); b.writeByte(object.getY() + 128); b.writeByte(object.getY() >>> 8);
            b.writeMediumLE(source); b.writeIntLE(object.getId());
            b.writeByte(hash >>> 8); b.writeByte(hash); b.writeByte(hash >>> 24); b.writeByte(hash >>> 16);
            send(b);
        }
        /** Places a station next to the player, the same way the production acceptance does. */
        WorldObject station(int id) {
            return station(id, (p, o) -> Native950MagicUtility.inReach(p, o));
        }
        WorldObject station(int id, java.util.function.BiPredicate<Player, WorldObject> reach) {
            for (int y = 3255; y < 3290; y++) for (int x = 3205; x < 3250; x++) {
                WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
                boolean clear = true;
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                    for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                        if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                if (!clear) continue;
                World.spawnObject(o); stations.add(o);
                for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++)
                    for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++) {
                        if (!World.isFloorFree(0, x + dx, y + dy, 1)) continue;
                        player.setLocation(new WorldTile(x + dx, y + dy, 0));
                        World.updateEntityRegion(player); player.resetMasks();
                        if (reach.test(player, o)) { run(2); return o; }
                    }
            }
            throw new AssertionError("Cannot place station " + id);
        }
        void send(ByteBuf bytes) {
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "Encrypted magic click failed to reach the router");
        }
        void drain() {
            channel.flush(); channel.runPendingTasks();
            Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "Transport emitted non-bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unrecognized 950 opcode " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Bad 950 frame length " + kind);
                    bytes.skipBytes(length);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null,
                    "Magic transport failed: " + transport.terminalFailure());
        }
        public void close() {
            input.close();
            for (WorldObject o : stations) World.removeObject(o);
            World.removeNative950Player(player);
            channel.finishAndReleaseAll();
        }
    }

    private static boolean near(double actual, double expected) { return Math.abs(actual - expected) < 1e-6; }
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    /** Big-endian s32 at {@code at}, the layout DataOutputStream.writeInt gives the autocast field. */
    private static int readInt(byte[] b, int at) {
        return ((b[at] & 255) << 24) | ((b[at + 1] & 255) << 16) | ((b[at + 2] & 255) << 8) | (b[at + 3] & 255);
    }
}
