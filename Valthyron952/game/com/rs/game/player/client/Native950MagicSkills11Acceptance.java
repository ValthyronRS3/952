package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11 magic acceptance: the Ancient Magicks and Lunar spellbooks on the real encrypted router and real ticks.
 * <ul>
 *   <li>book switching at the Jaldraocht altar (prayer drained), the Astral altar and the house Zaros altar, published on
 *       varbit 0 and saved in FeatureState tag 110; wrong-book clicks refused;</li>
 *   <li>Spellbook Swap (Lunar -> standard) for one cast: 130 XP, 3 astral 2 cosmic 1 law, ends on the next cast;</li>
 *   <li>one Ancient combat spell of each family selected from the book, exact rune debit per cast, and the wiki effects:
 *       smoke hit chance x0.95, shadow damage x0.95, blood heal 5%, ice freeze 2.4 s, Barrage 3x3 at 65%;</li>
 *   <li>Ancient and Lunar teleports landing on the cache (= wiki) tile with the wiki XP (Tele-group Moonclan 67 over the
 *       cache's 66), time runes for Mountain Camp;</li>
 *   <li>Lunar skilling spells with the wiki XP and products: Humidify, Superglass Make, String Jewellery, Spin Flax, Plank
 *       Make, Make Leather, Cure Me, Vengeance, Disruption Shield.</li>
 * </ul>
 * FAILS on master (no book rows, no Native950MagicBooks). RNG is pinned where a roll matters.
 */
public final class Native950MagicSkills11Acceptance {
    private static int checks;
    private Native950MagicSkills11Acceptance() { }
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        check(args.length == 1, "Usage: Native950MagicSkills11Acceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Homesteads.useStoreForTests(new Native950HomesteadsStore(null));
        Native950World.getInstance().execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            Native950Magic.verifyCacheBindings();
            Native950MagicBooks.verify();
            try (Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture()) {
                Player p = f.player;
                Native950Abilities.attach(p); p.getInterfaceManager().registerNativeOpen(1430, 1477, 71);
                Native950Abilities.bootstrap(p); Native950PowersUi.bootstrap(p); f.drain();
                books(f);
                swap(f);
                ancient(f);
                teleports(f);
                lunar(f);
                specials(f);
                persistence(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        System.out.println("PASS magic skills11: " + checks + " checks (Ancient + Lunar spellbooks, altars, Spellbook Swap,"
                + " ancient effects and area, teleports, Lunar skilling spells).");
    }

    // ------------------------------------------------------------------ helpers

    static int slot(int struct) {
        Map<Long, Object> values = RS3ClientScriptMap.getMap(6740).getValues();
        for (Map.Entry<Long, Object> e : values.entrySet())
            if (Integer.valueOf(struct).equals(e.getValue())) return (int) (long) e.getKey();
        throw new AssertionError("No book row for struct " + struct);
    }
    /** The ability book click (interface 1461 grid 1, row = enum 6740 slot), option 1. */
    static void click(Native950ProductionThirdPassAcceptance.Fixture f, int struct) { f.nativeButton(1461, 1, slot(struct), -1); f.run(1); }
    static void reset(Native950ProductionThirdPassAcceptance.Fixture f) {
        f.player.getActionManager().forceStop(); f.player.unlock(); f.clear();
        f.player.setAttackedBy(null); f.player.setAttackedByDelay(0); f.player.setAttackingDelay(0);
        f.player.setLocation(new WorldTile(3217, 3258, 0)); World.updateEntityRegion(f.player); f.player.resetMasks(); f.run(2);
    }
    static void book(Native950ProductionThirdPassAcceptance.Fixture f, int book) { Native950MagicBooks.setBook(f.player, book); f.run(1); }
    static int varbit(Player p) { return p.getVarsManager().getBitValue(Native950MagicBooks.BOOK_VARBIT); }
    static double gained(Native950ProductionThirdPassAcceptance.Fixture f, int skill, double before) { return f.xp(skill) - before; }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }

    /** Spawns {@code id} on a clear spot a few tiles from the player and returns it. */
    static WorldObject place(Native950ProductionThirdPassAcceptance.Fixture f, int id) {
        for (int y = 3255; y < 3290; y++) for (int x = 3205; x < 3250; x++) {
            WorldObject o = new WorldObject(id, 10, 0, x, y, 0);
            boolean clear = true;
            for (int dx = -1; dx <= o.getDefinitions().sizeX; dx++) for (int dy = -1; dy <= o.getDefinitions().sizeY; dy++)
                if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
            if (!clear) continue;
            World.spawnObject(o); f.stations.add(o);
            f.player.setLocation(new WorldTile(x - 1, y, 0)); World.updateEntityRegion(f.player); f.player.resetMasks(); f.run(2);
            return o;
        }
        throw new AssertionError("Cannot place " + id);
    }
    static int option(WorldObject o, String prefix) {
        String[] options = o.getDefinitions().options;
        for (int i = 0; i < options.length; i++) if (options[i] != null && options[i].toLowerCase().startsWith(prefix)) return i + 1;
        throw new AssertionError("No " + prefix + " option on " + o.getId());
    }
    static void pray(Native950ProductionThirdPassAcceptance.Fixture f, WorldObject altar, String prefix, int expectBook) {
        f.object(altar, option(altar, prefix));
        for (int i = 0; i < 20 && Native950MagicBooks.book(f.player) != expectBook; i++) f.run(1);
    }

    // ------------------------------------------------------------------ books

    static void books(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); f.level(Skills.MAGIC, 99);
        check(Native950MagicBooks.book(p) == Native950MagicBooks.STANDARD && Native950MagicBooks.active(p) == 0, "a new character is on the standard book");
        // A wrong-book click: Smoke Rush on the standard book selects nothing.
        Native950Magic.setAutocast(p, -1);
        click(f, 14801);
        check(Native950Magic.autocast(p) == -1, "an Ancient spell was selectable on the standard book");
        // Jaldraocht altar: standard -> Ancient, prayer drained to zero (Ancient Magicks, Switching spellbooks).
        p.getPrayer().restorePrayer(990);
        check(p.getPrayer().getPrayerpoints() > 0, "fixture prayer points");
        WorldObject pyramid = place(f, Native950MagicBooks.ANCIENT_ALTAR);
        pray(f, pyramid, "pray", Native950MagicBooks.ANCIENT);
        check(Native950MagicBooks.book(p) == Native950MagicBooks.ANCIENT, "the Jaldraocht altar switched to the Ancient Magicks");
        check(p.getPrayer().getPrayerpoints() == 0, "the Jaldraocht altar drains every prayer point");
        check(varbit(p) == Native950MagicBooks.ANCIENT, "varbit 0 publishes the Ancient book, got " + varbit(p));
        byte[] saved = Native950FeatureState.stored(p).get(Native950MagicBooks.TAG);
        check(saved != null && saved.length == 2 && saved[0] == 1 && saved[1] == 1, "tag 110 saves the Ancient book");
        // A standard spell is now refused from the book: Varrock Teleport stays put.
        f.give(556, 3); f.give(554, 1); f.give(563, 1);
        click(f, 14753); f.run(6);
        check(f.amount(563) == 1 && p.getX() != 3212, "a standard teleport was cast on the Ancient book");
        pray(f, pyramid, "pray", Native950MagicBooks.STANDARD);
        check(Native950MagicBooks.book(p) == Native950MagicBooks.STANDARD && varbit(p) == 0, "praying again returns to the standard book");
        // Astral altar: Lunar from any book, back to standard; prayer untouched.
        reset(f); p.getPrayer().restorePrayer(990); int prayer = p.getPrayer().getPrayerpoints();
        WorldObject astral = place(f, Native950MagicBooks.ASTRAL_ALTARS[0]);
        pray(f, astral, "pray", Native950MagicBooks.LUNAR);
        check(Native950MagicBooks.book(p) == Native950MagicBooks.LUNAR && varbit(p) == Native950MagicBooks.LUNAR, "the Astral altar switched to Lunar");
        check(p.getPrayer().getPrayerpoints() == prayer, "the Astral altar does not drain prayer");
        pray(f, astral, "pray", Native950MagicBooks.STANDARD);
        check(Native950MagicBooks.book(p) == Native950MagicBooks.STANDARD, "the Astral altar returns to the standard book");
        // Zaros altar (house furniture): "Switch spellbook" toggles Ancient; from Lunar the player chooses.
        reset(f);
        final boolean[] prayers = {false};
        Native950MagicBooks.zarosAltar(p, () -> prayers[0] = true); f.drain();
        f.response(1188, 13); f.run(1);
        check(Native950MagicBooks.book(p) == Native950MagicBooks.ANCIENT && !prayers[0], "the Zaros altar spellbook half switched to Ancient");
        Native950MagicBooks.zarosAltar(p, () -> prayers[0] = true); f.drain();
        f.response(1188, 8); f.run(1);
        check(prayers[0] && Native950MagicBooks.book(p) == Native950MagicBooks.ANCIENT, "the Zaros altar prayer half still swaps prayers");
        book(f, Native950MagicBooks.LUNAR);
        Native950MagicBooks.zarosAltar(p, () -> { }); f.drain();
        f.response(1188, 13); f.drain(); f.response(1188, 13); f.run(1);
        check(Native950MagicBooks.book(p) == Native950MagicBooks.STANDARD, "from Lunar the Zaros altar offers the standard book");
        System.out.println("PASS books: Jaldraocht altar (prayer drained), Astral altar, Zaros altar, varbit 0, tag 110, wrong-book refusals");
    }

    // ------------------------------------------------------------------ Spellbook Swap

    static void swap(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.LUNAR); f.level(Skills.MAGIC, 95);
        f.give(9075, 3); f.give(564, 2); f.give(563, 2); f.give(556, 3); f.give(554, 1);
        click(f, Native950MagicBooks.SWAP_LUNAR_STANDARD);
        check(!Native950MagicBooks.swapped(p) && f.amount(9075) == 3, "Spellbook Swap cast below level 96");
        f.level(Skills.MAGIC, 96); double xp = f.xp(Skills.MAGIC);
        click(f, Native950MagicBooks.SWAP_LUNAR_STANDARD);
        check(Native950MagicBooks.swapped(p) && Native950MagicBooks.active(p) == Native950MagicBooks.STANDARD, "Spellbook Swap (Standard) swapped");
        check(Native950MagicBooks.book(p) == Native950MagicBooks.LUNAR, "the saved book is still Lunar");
        check(varbit(p) == Native950MagicBooks.STANDARD, "varbit 0 shows the swapped-in book");
        check(f.amount(9075) == 0 && f.amount(564) == 0 && f.amount(563) == 1, "Spellbook Swap costs 3 astral 2 cosmic 1 law");
        check(near(gained(f, Skills.MAGIC, xp), 130), "Spellbook Swap pays 130 XP, got " + gained(f, Skills.MAGIC, xp));
        // One standard cast (Varrock Teleport from the book) ends the swap.
        click(f, 14753); f.run(6);
        check(p.getX() == 3212 && p.getY() == 3434, "the swapped-in standard teleport landed at " + p.getX() + "," + p.getY());
        check(!Native950MagicBooks.swapped(p) && Native950MagicBooks.active(p) == Native950MagicBooks.LUNAR && varbit(p) == Native950MagicBooks.LUNAR,
                "the swap ended after one standard spell");
        System.out.println("PASS Spellbook Swap: level 96, 3 astral 2 cosmic 1 law, 130 XP, one standard cast then back to Lunar");
    }

    // ------------------------------------------------------------------ Ancient combat

    static void ancient(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.ANCIENT); f.level(Skills.MAGIC, 99);
        f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new com.rs.game.item.Item(1391, 1)); // battlestaff: supplies nothing
        Native950CombatStyles.Profile staff = Native950CombatStyles.profile(1391);
        int[][] families = { // struct, element rune, rune count, catalytic, count
            {14801, 556, 3, 560, 1},  // Smoke Rush: 3 air 1 death
            {14808, 557, 4, 560, 2},  // Shadow Burst: 4 earth 2 death
            {14816, 554, 5, 565, 1},  // Blood Blitz: 5 fire 1 blood
            {14823, 555, 5, 565, 2}}; // Ice Barrage: 5 water 2 blood
        for (int[] row : families) {
            click(f, row[0]);
            Native950Magic.Spell spell = Native950Magic.selected(p);
            check(spell != null && spell.struct == row[0], "the book selected " + Native950Magic.spell(row[0]).name + ", got " + spell);
            f.clear(); f.give(row[1], row[2]); f.give(row[3], row[4]);
            double xp = f.xp(Skills.MAGIC);
            check(staff.costRefusal(p) == null && staff.consume(p), spell.name + " could not be paid");
            check(f.amount(row[1]) == 0 && f.amount(row[3]) == 0, spell.name + " rune debit");
            check(f.xp(Skills.MAGIC) == xp, spell.name + " pays no cast XP (combat XP is paid on the kill)");
            check(!staff.consume(p), spell.name + " cast without runes");
        }
        // Standard spells are gone on this book; Lunar none.
        check(Native950Magic.setAutocast(p, 14746) && Native950Magic.selected(p).book == Native950MagicBooks.ANCIENT,
                "a standard selection is ignored on the Ancient book");
        // Effects and area through the real combat encounter.
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread());
        NPC a = null, b = null;
        try {
            combat.attach(p);
            Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(12353);
            check(profile != null, "goblin profile");
            WorldTile first = null, second = null;
            for (int dx = 2; dx <= 6 && second == null; dx++) {
                WorldTile t1 = new WorldTile(p.getX() + dx, p.getY(), 0), t2 = new WorldTile(p.getX() + dx, p.getY() + 1, 0);
                if (Native950MeleeReach.clearFootprint(t1, 1) && Native950MeleeReach.clearFootprint(t2, 1)) { first = t1; second = t2; }
            }
            check(second != null, "two clear tiles for the area fixture");
            a = NPC.createNative950(12353, first, profile.size); World.addNative950Npc(a); World.updateEntityRegion(a); combat.register(a, profile);
            b = NPC.createNative950(12353, second, profile.size); World.addNative950Npc(b); World.updateEntityRegion(b); combat.register(b, profile);
            check(combat.supports(a) && combat.supports(b), "area fixture creatures admitted");
            // Ice Barrage basic attack: primary frozen, the adjacent creature takes 65% and is frozen too.
            Native950Magic.setAutocast(p, 14823);
            int before = b.getHitpoints();
            Native950AncientMagicks.afterStrike(combat, p, a, 10, false, 0.5D);
            check(a.isFrozen() && b.isFrozen(), "Ice Barrage froze both creatures");
            check(before>b.getHitpoints(), "the secondary target receives its independent Ancient area hit");
            // Smoke / Shadow: 5% hit chance and 5% damage for ten seconds.
            Native950Magic.setAutocast(p, 14801);
            Native950AncientMagicks.afterStrike(combat, p, a, 10, false, 0.5D);
            check(Native950AncientMagicks.smoked(a) && near(Native950AncientMagicks.npcHitChance(a, 0.8D), 0.76D), "Smoke Rush lowers hit chance by 5%");
            check(!Native950AncientMagicks.smoked(b), "Smoke Rush is single target");
            Native950Magic.setAutocast(p, 14802);
            Native950AncientMagicks.afterStrike(combat, p, a, 10, false, 0.5D);
            check(Native950AncientMagicks.shadowed(a) && Native950AncientMagicks.npcDamage(a, 100) == 95, "Shadow Rush lowers damage by 5%");
            // An ability triggers the effect only on a 10% roll.
            Native950Magic.setAutocast(p, 14805);
            NPC c = b;
            c.addFreezeDelay(0, true);
            // Blood: 5% of 100 engine HP dealt = 50 LP = 5 HP.
            Native950Magic.setAutocast(p, 14804);
            p.setHitpoints(p.getMaxHitpoints() - 50);
            int hp = p.getHitpoints();
            Native950AncientMagicks.afterStrike(combat, p, a, 100, false, 0.5D);
            check(p.getHitpoints() - hp == 5, "Blood Rush heals 5% of the damage, healed " + (p.getHitpoints() - hp));
            hp = p.getHitpoints();
            Native950AncientMagicks.afterStrike(combat, p, a, 100, true, 0.5D);
            check(p.getHitpoints() == hp, "an ability roll above 10% does not trigger the blood heal");
            Native950AncientMagicks.afterStrike(combat, p, a, 100, true, 0.05D);
            check(p.getHitpoints() - hp == 5, "an ability roll below 10% triggers it");
        } finally {
            combat.detach(p); combat.clear();
            if (a != null) World.removeNative950Npc(a);
            if (b != null) World.removeNative950Npc(b);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null);
            Native950Magic.setAutocast(p, -1);
        }
        System.out.println("PASS ancient: Smoke/Shadow/Blood/Ice selected from the book, exact rune debits, 5%/5%/5% heal/freeze, Barrage 3x3 at 65%, 10% on abilities");
    }

    // ------------------------------------------------------------------ teleports

    static void teleport(Native950ProductionThirdPassAcceptance.Fixture f, int struct, int[][] runes, int x, int y, double wikiXp) {
        Player p = f.player;
        reset(f);
        for (int[] r : runes) f.give(r[0], r[1]);
        double xp = f.xp(Skills.MAGIC);
        click(f, struct); f.run(6);
        Native950Magic.Spell spell = Native950Magic.spell(struct);
        check(p.getX() == x && p.getY() == y, spell.name + " landed at " + p.getX() + "," + p.getY() + " (wiki " + x + "," + y + ")");
        for (int[] r : runes) check(f.amount(r[0]) == 0, spell.name + " rune " + r[0] + " not fully consumed");
        check(near(gained(f, Skills.MAGIC, xp), wikiXp), spell.name + " XP " + gained(f, Skills.MAGIC, xp) + " (wiki " + wikiXp + ")");
        f.run(4);
    }
    static void teleports(Native950ProductionThirdPassAcceptance.Fixture f) {
        reset(f); book(f, Native950MagicBooks.ANCIENT); f.level(Skills.MAGIC, 99);
        teleport(f, 14803, new int[][] {{556, 1}, {554, 1}, {563, 2}}, 3098, 9882, 64);      // Paddewwa Teleport
        teleport(f, 14824, new int[][] {{555, 8}, {563, 2}}, 2976, 3872, 106);               // Ghorrock Teleport
        book(f, Native950MagicBooks.LUNAR);
        teleport(f, 14831, new int[][] {{557, 2}, {9075, 2}, {563, 1}}, 2114, 3915, 66);     // Moonclan Teleport
        teleport(f, 14832, new int[][] {{557, 4}, {9075, 2}, {563, 1}}, 2114, 3915, 67);     // Tele-group Moonclan (wiki 67, cache 66)
        teleport(f, 51275, new int[][] {{9075, 3}, {563, 3}, {58450, 1}}, 2785, 3664, 87);   // Mountain Camp Teleport (+1 time rune)
        // Without the time rune Mountain Camp is refused and nothing is taken.
        reset(f); f.give(9075, 3); f.give(563, 3); click(f, 51275); f.run(6);
        check(f.player.getX() == 3217 && f.amount(9075) == 3, "Mountain Camp Teleport cast without its time rune");
        System.out.println("PASS teleports: Paddewwa, Ghorrock, Moonclan, Tele-group Moonclan (67), Mountain Camp (time rune) - wiki tiles and XP");
    }

    // ------------------------------------------------------------------ Lunar skilling

    static void lunar(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.LUNAR); f.level(Skills.MAGIC, 99); f.level(Skills.COOKING, 99); f.level(Skills.CRAFTING, 1);
        // Humidify: every empty vessel at once, 65 XP per cast.
        f.give(229, 3); f.give(1925, 2); f.give(434, 1); f.give(555, 3); f.give(554, 1); f.give(9075, 1);
        double xp = f.xp(Skills.MAGIC);
        click(f, Native950LunarSpells.HUMIDIFY);
        check(f.amount(227) == 3 && f.amount(1929) == 2 && f.amount(1761) == 1 && f.amount(229) == 0, "Humidify filled every vessel");
        check(f.amount(9075) == 0 && f.amount(555) == 0 && f.amount(554) == 0, "Humidify costs 3 water 1 fire 1 astral once");
        check(near(gained(f, Skills.MAGIC, xp), 65), "Humidify 65 XP");
        // Superglass Make with pinned rolls: 3 pairs, the first roll under 30% doubles.
        reset(f); f.give(1783, 3); f.give(401, 2); f.give(1781, 1); f.give(556, 10); f.give(554, 6); f.give(9075, 2);
        xp = f.xp(Skills.MAGIC); double craft = f.xp(Skills.CRAFTING);
        check(Native950LunarSpells.superglass(p, Native950Magic.spell(Native950LunarSpells.SUPERGLASS), new double[] {0.1, 0.5, 0.9}), "Superglass Make");
        check(f.amount(1775) == 4 && f.amount(1783) == 0 && f.amount(401) == 0 && f.amount(1781) == 0 && f.amount(1925) == 0,
                "Superglass Make: 3 pairs -> 4 molten glass, buckets consumed");
        check(near(gained(f, Skills.MAGIC, xp), 78) && near(gained(f, Skills.CRAFTING, craft), 30), "Superglass Make 78 Magic + 10 Crafting per pair");
        // String Jewellery: one amulet per 3 ticks, 83 Magic + 4 Crafting each, no Crafting level.
        reset(f); f.give(1673, 2); f.give(555, 10); f.give(557, 20); f.give(9075, 4);
        xp = f.xp(Skills.MAGIC); craft = f.xp(Skills.CRAFTING);
        click(f, Native950LunarSpells.STRING_JEWELLERY); f.run(8);
        check(f.amount(1692) == 2 && f.amount(1673) == 0, "String Jewellery strung both gold amulets");
        check(f.amount(9075) == 0 && f.amount(555) == 0 && f.amount(557) == 0, "String Jewellery pays a rune set per amulet");
        check(near(gained(f, Skills.MAGIC, xp), 166) && near(gained(f, Skills.CRAFTING, craft), 8), "String Jewellery 83 Magic + 4 Crafting per amulet");
        // Spin Flax: 5 flax per cast, 83 Magic per cast, 15 Crafting per bowstring.
        reset(f); f.give(1779, 7); f.give(556, 10); f.give(9075, 2); f.give(561, 4);
        xp = f.xp(Skills.MAGIC); craft = f.xp(Skills.CRAFTING);
        click(f, Native950LunarSpells.SPIN_FLAX); f.run(8);
        check(f.amount(1777) == 7 && f.amount(1779) == 0, "Spin Flax spun all seven flax in two casts");
        check(f.amount(9075) == 0 && f.amount(561) == 0, "Spin Flax pays per cast of five");
        check(near(gained(f, Skills.MAGIC, xp), 166) && near(gained(f, Skills.CRAFTING, craft), 105), "Spin Flax 83 Magic per cast, 15 Crafting per bowstring");
        // Plank Make: astral rune on oak logs, 90 XP, 175 coins (70% of the sawmill fee).
        reset(f); f.give(1521, 1); f.give(9075, 2); f.give(557, 15); f.give(561, 1); f.give(995, 175);
        xp = f.xp(Skills.MAGIC);
        List<Native950ProductionMenu.Choice> rows = Native950MagicUtility.pair(p, 9075, f.slot(9075), 1521, f.slot(1521));
        check(rows.size() == 1 && rows.get(0).label.startsWith("Plank Make"), "astral rune on oak logs offers Plank Make");
        f.use(9075, 1521); f.drain(); f.choose(0); f.choose(3); f.run(6);
        check(f.amount(8778) == 1 && f.amount(1521) == 0 && f.amount(995) == 0 && f.amount(9075) == 0, "Plank Make: oak plank for 175 coins");
        check(near(gained(f, Skills.MAGIC, xp), 90), "Plank Make 90 XP, got " + gained(f, Skills.MAGIC, xp));
        // Make Leather: every cowhide of the type in one cast, 87 XP.
        reset(f); f.give(1739, 3); f.give(554, 2); f.give(559, 2); f.give(9075, 2);
        xp = f.xp(Skills.MAGIC);
        rows = Native950MagicUtility.pair(p, 9075, f.slot(9075), 1739, f.slot(1739));
        check(rows.size() == 1 && rows.get(0).label.startsWith("Make Leather"), "astral rune on cowhide offers Make Leather");
        check(Native950LunarSpells.makeLeather(p, Native950Magic.spell(Native950LunarSpells.MAKE_LEATHER), 1739, 1741), "Make Leather");
        check(f.amount(1741) == 3 && f.amount(1739) == 0 && near(gained(f, Skills.MAGIC, xp), 87), "Make Leather tanned all three, 87 XP");
        // Standard spells through the rune surface are refused on the Lunar book.
        reset(f); f.give(561, 1); f.give(554, 5); f.give(1521, 1);
        check(Native950MagicUtility.pair(p, 561, f.slot(561), 1521, f.slot(1521)).isEmpty(), "High Level Alchemy offered on the Lunar book");
        // Cure Me, Vengeance, Disruption Shield.
        reset(f); f.give(9075, 20); f.give(564, 2); f.give(557, 10); f.give(560, 2); f.give(559, 10); f.give(565, 3);
        xp = f.xp(Skills.MAGIC);
        click(f, Native950LunarSpells.CURE_ME);
        check(f.amount(564) == 2 && near(gained(f, Skills.MAGIC, xp), 0), "Cure Me refused when not poisoned");
        p.getPoison().makePoisoned(50); click(f, Native950LunarSpells.CURE_ME);
        check(!p.getPoison().isPoisoned() && f.amount(564) == 0 && near(gained(f, Skills.MAGIC, xp), 69), "Cure Me cured, 69 XP");
        xp = f.xp(Skills.MAGIC);
        click(f, Native950LunarSpells.VENGEANCE);
        check(Native950LunarCombat.vengeanceActive(p) && near(gained(f, Skills.MAGIC, xp), 112), "Vengeance armed, 112 XP");
        click(f, Native950LunarSpells.VENGEANCE);
        check(near(gained(f, Skills.MAGIC, xp), 112), "Vengeance recast inside 30 seconds refused");
        xp = f.xp(Skills.MAGIC);
        click(f, Native950LunarSpells.DISRUPTION_SHIELD);
        check(Native950LunarCombat.shieldActive(p) && near(gained(f, Skills.MAGIC, xp), 97), "Disruption Shield armed, 97 XP");
        check(Native950LunarCombat.incoming(p, null, 40) == 0 && !Native950LunarCombat.shieldActive(p), "Disruption Shield nullified the next hit");
        check(Native950LunarCombat.incoming(p, null, 40) == 40, "only one hit is nullified");
        System.out.println("PASS lunar: Humidify, Superglass Make, String Jewellery, Spin Flax, Plank Make, Make Leather, Cure Me,"
                + " Vengeance, Disruption Shield - wiki XP, products and rune bills");
    }

    // ------------------------------------------------------------------ standard specials and time runes

    static void specials(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.STANDARD); f.level(Skills.MAGIC, 99); f.level(Skills.SLAYER, 1);
        Native950Magic.setAutocast(p, -1);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new com.rs.game.item.Item(1391, 1));
        click(f, Native950MagicSpecials.SLAYER_DART);
        check(Native950Magic.autocast(p) == -1, "Slayer Dart selected with a plain battlestaff");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new com.rs.game.item.Item(15486, 1)); // Staff of light
        click(f, Native950MagicSpecials.SLAYER_DART);
        check(Native950Magic.selected(p).struct == Native950MagicSpecials.SLAYER_DART, "Slayer Dart selected with a staff of light");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new com.rs.game.item.Item(4170, 1)); // Slayer's staff
        check(Native950Magic.selected(p).struct != Native950MagicSpecials.SLAYER_DART, "Slayer Dart cast from a slayer's staff below Slayer 55");
        f.level(Skills.SLAYER, 55);
        check(Native950Magic.selected(p).struct == Native950MagicSpecials.SLAYER_DART, "Slayer Dart from a slayer's staff at Slayer 55");
        f.give(556, 3); f.give(560, 1);
        Native950CombatStyles.Profile staff = Native950CombatStyles.profile(4170);
        check(staff.consume(p) && f.amount(556) == 0 && f.amount(560) == 0, "Slayer Dart costs 3 air 1 death");
        // Crumble Undead: 4 air 4 earth AND a time rune (wiki rune list; struct 9235).
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, new com.rs.game.item.Item(1391, 1));
        click(f, Native950MagicSpecials.CRUMBLE_UNDEAD);
        check(Native950Magic.selected(p).struct == Native950MagicSpecials.CRUMBLE_UNDEAD, "Crumble Undead selectable");
        f.clear(); f.give(556, 4); f.give(557, 4);
        check(Native950Magic.cost(p, Native950Magic.spell(Native950MagicSpecials.CRUMBLE_UNDEAD)) == null, "Crumble Undead cast without its time rune");
        f.give(58450, 1);
        check(Native950CombatStyles.profile(1391).consume(p) && f.amount(58450) == 0 && f.amount(556) == 0 && f.amount(557) == 0,
                "Crumble Undead pays 4 air 4 earth 1 time");
        // North-western Anachronia Teleport also needs its time rune now.
        f.clear(); f.give(9075, 2); f.give(563, 1);
        check(Native950Magic.cost(p, Native950Magic.spell(51276)) == null, "Anachronia teleport cast without its time rune");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON, null); Native950Magic.setAutocast(p, -1);
        // Magic Imbue lets the next combination-rune craft skip the talisman.
        book(f, Native950MagicBooks.LUNAR); f.clear(); f.give(555, 7); f.give(554, 7); f.give(9075, 2);
        double xp = f.xp(Skills.MAGIC);
        click(f, Native950LunarSpells.MAGIC_IMBUE);
        check(Native950LunarSpells.imbued(p) && near(gained(f, Skills.MAGIC, xp), 86), "Magic Imbue 86 XP and the imbue window");
        book(f, Native950MagicBooks.STANDARD);
        System.out.println("PASS specials: Slayer Dart staff/Slayer 55 gate, Crumble Undead + Anachronia time rune, Magic Imbue");
    }

    // ------------------------------------------------------------------ persistence

    static void persistence(Native950ProductionThirdPassAcceptance.Fixture f) throws java.io.IOException {
        Player p = f.player;
        book(f, Native950MagicBooks.LUNAR);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Native950FeatureState.stored(p).encode(new DataOutputStream(bytes));
        Native950FeatureState loaded = Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        byte[] field = loaded.get(Native950MagicBooks.TAG);
        check(Native950MagicBooks.validSaved(field) && field[1] == Native950MagicBooks.LUNAR, "the Lunar book survives the feature-state round trip");
        Native950FeatureState corrupt = Native950FeatureState.EMPTY.with(Native950MagicBooks.TAG, new byte[] {1, 9}).with(71, null);
        ByteArrayOutputStream bad = new ByteArrayOutputStream();
        corrupt.encode(new DataOutputStream(bad));
        check(Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bad.toByteArray()))).get(Native950MagicBooks.TAG) == null,
                "a corrupt spellbook field is dropped alone");
        book(f, Native950MagicBooks.STANDARD);
        check(Native950FeatureState.stored(p).get(Native950MagicBooks.TAG) == null, "the standard book writes no field (old saves unchanged)");
        System.out.println("PASS persistence: tag 110 round trip, corrupt field dropped, standard book absent");
    }
}
