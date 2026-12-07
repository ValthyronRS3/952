package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What a floor hands out at the start (RuneScape Wiki, <i>Dungeoneering/Rooms#Starting room tables</i> and <i>#Items allocated
 * in backpack</i>).
 *
 * <p>Tables: "There will be 9 or 7 cooked fish (random selection) provided on the tables in low or high complexity dungeon
 * respectively. They are placed on 8 possible spawn locations on the tables ... it may spawn up to cave moray"; on high
 * complexity "at most 8 piles of armour and weapon spawns": a random armour piece and a weapon set of the party's highest
 * combat skill, another weapon set more likely of a low tier, a pickaxe or hatchet when the floor has a Mining or
 * Woodcutting door or puzzle, and "Rusty coins x 490-510". Members' tables stop at tier 8. The eight spots are the start
 * room's big table (9..11, 10..11) and the two side tables' shared tiles (10,14) and (14,10) of both start-room variants.</p>
 *
 * <p>Low complexity: "a set of armour and weapons is allocated to the backpack. The highest equipment level (requirement
 * level) they can be allocated is skill level - 20 ... In members' world, it only allocates up to level 70 equipment", in the
 * wiki's backpack order: melee platebody or chainbody, platelegs, rapier, battleaxe, magic robe top and bottom, a catalytic
 * rune stack (mind 87-100, chaos 90-100 from Magic 58, blood 96-119 at 99), air runes 86-165, a magic weapon (a runecrafted
 * staff up to the Magic tier, a fletched staff, or a wand and orb), ranged body and chaps, a ranged weapon (100-110
 * knives, off-hand knives, or a shortbow and 100-110 arrows), Necromancy robe top and bottom, guard, lantern and 20-39
 * ectoplasm. Items that do not fit the backpack are not given.</p>
 *
 * <p>The page marks the rune and table rules incomplete; the tiers between its data points (catalytic runes for Magic
 * 58-98, table tiers) follow the equipment rule {@code tier = 1 + level / 10}.</p>
 */
final class Native950DgStart {
    private Native950DgStart() { }
    static final int[][] SPOTS = {{9, 10}, {10, 10}, {11, 10}, {9, 11}, {10, 11}, {11, 11}, {10, 14}, {14, 10}};
    static final int FISH = 18159, RUSTY_COINS = Native950DgLoot.RUSTY_COINS, MEMBERS_TIER = 8;
    static final int PLATEBODY = 17239, CHAINBODY = 16713, PLATELEGS = 16669, PLATESKIRT = 16647, RAPIER = 16935, BATTLEAXE = 15753,
            DAGGER = 16757, LONGSWORD = 16383, WARHAMMER = 17019, MAUL = 16405, TWO_HANDED = 16889, SPEAR = 17063,
            FULL_HELM = 16691, GAUNTLETS = 16273, BOOTS = 16339, KITESHIELD = 17341,
            ROBE_TOP = 17217, ROBE_BOTTOM = 16845, HOOD = 16735, GLOVES = 17151, SHOES = 16911, MAGIC_SHIELD = 27724,
            LEATHER_BODY = 17173, CHAPS = 17319, COIF = 17041, VAMBRACES = 17195, LEATHER_BOOTS = 17297, RANGED_SHIELD = 27871,
            SHORTBOW = 16867, LONGBOW = 16317, ARROWS = 16427, KNIFE = 27963, OFFHAND_KNIFE = 27713,
            STAFF = 16977, WAND = 27687, ORB = 27937,
            NECRO_TOP = 61291, NECRO_BOTTOM = 61269, NECRO_HOOD = 61247, GUARD = 61313, LANTERN = 61335, ECTOPLASM = 61367,
            IMPURE_ESSENCE = 61414, PICKAXE = 16295, HATCHET = 16361;
    /** Runecrafted staffs by tier (water, earth, fire, air, catalytic, empowered water, earth, fire). */
    static final int[] RC_STAFF = {16997, 17001, 17005, 17009, 17013, 16999, 17003, 17007};
    static final int AIR = 17780, MIND = 17784, CHAOS = 17785, DEATH = 17786, BLOOD = 17787;
    static final int MELEE = 0, RANGED = 1, MAGIC = 2, NECRO = 3;

    /** tier t is the equipment of requirement level 10 (t - 1) (novite 1 .. primal 11). */
    static int tierForLevel(int level) { return level >= 99 ? 11 : Math.max(1, 1 + level / 10); }
    /** Low-complexity allocation: requirement at most the skill level - 20, members' cap level 70 (tier 8). */
    static int allocationTier(int level) { return Math.min(MEMBERS_TIER, tierForLevel(Math.max(1, level - 20))); }
    static int tiered(int base, int tier) { return base + 2 * (tier - 1); }

    private static boolean verified;
    static synchronized void verify() {
        if (verified) return;
        Object[][] names = {{FISH, "Heim crab"}, {FISH + 18, "Cave moray"}, {PLATEBODY, "Novite platebody"}, {CHAINBODY, "Novite chainbody"},
                {PLATELEGS, "Novite platelegs"}, {PLATESKIRT, "Novite plateskirt"}, {RAPIER, "Novite rapier"}, {BATTLEAXE, "Novite battleaxe"},
                {DAGGER, "Novite dagger"}, {LONGSWORD, "Novite longsword"}, {WARHAMMER, "Novite warhammer"}, {MAUL, "Novite maul"},
                {TWO_HANDED, "Novite 2h sword"}, {SPEAR, "Novite spear"}, {FULL_HELM, "Novite full helm"}, {GAUNTLETS, "Novite gauntlets"},
                {BOOTS, "Novite boots"}, {KITESHIELD, "Novite kiteshield"}, {ROBE_TOP, "Salve robe top"}, {ROBE_BOTTOM, "Salve robe bottom"},
                {HOOD, "Salve hood"}, {GLOVES, "Salve gloves"}, {SHOES, "Salve shoes"}, {MAGIC_SHIELD, "Salve shield"},
                {LEATHER_BODY, "Protoleather body"}, {CHAPS, "Protoleather chaps"}, {COIF, "Protoleather coif"}, {VAMBRACES, "Protoleather vambraces"},
                {LEATHER_BOOTS, "Protoleather boots"}, {RANGED_SHIELD, "Protoleather shield"}, {SHORTBOW, "Tangle gum shortbow"},
                {LONGBOW, "Tangle gum longbow"}, {ARROWS, "Novite arrows"}, {KNIFE, "Novite knife"}, {OFFHAND_KNIFE, "Off-hand novite knife"},
                {STAFF, "Tangle gum staff"}, {WAND, "Tangle gum wand"}, {ORB, "Salve orb"}, {NECRO_TOP, "Deathsalve robe top"},
                {NECRO_BOTTOM, "Deathsalve robe bottom"}, {NECRO_HOOD, "Deathsalve hood"}, {GUARD, "Novite guard"}, {LANTERN, "Novite lantern"},
                {ECTOPLASM, "Ectoplasm"}, {IMPURE_ESSENCE, "Impure essence"}, {PICKAXE, "Novite pickaxe"}, {HATCHET, "Novite hatchet"},
                {RC_STAFF[0], "Water staff"}, {RC_STAFF[7], "Empowered fire staff"}, {AIR, "Air rune"}, {MIND, "Mind rune"}, {CHAOS, "Chaos rune"},
                {DEATH, "Death rune"}, {BLOOD, "Blood rune"}, {RUSTY_COINS, "Rusty coins"},
                {tiered(PLATEBODY, 8), "Katagon platebody"}, {ARROWS + 5 * 7, "Katagon arrows"}, {KNIFE + 7, "Katagon knife"}, {tiered(WAND, 8), "Corpsethorn wand"}};
        for (Object[] n : names) {
            ItemDefinitions d = Native950CacheItems.definition((Integer) n[0]);
            if (d == null || !n[1].equals(d.name)) throw new IllegalStateException("Daemonheim start item identity changed: " + n[0] + " " + (d == null ? null : d.name));
        }
        verified = true;
    }

    // ------------------------------------------------------------------ the starting room's tables
    static List<FloorItem> tables(Native950DgFloor f, List<Player> party) {
        verify();
        Random r = new Random(f.seed * 31 + 0x7AB1E);
        List<Item> piles = new ArrayList<Item>();
        int fish = f.high ? 7 : 9;
        for (int i = 0; i < fish; i++) piles.add(new Item(FISH + 2 * r.nextInt(10)));
        if (f.high) {
            int[] best = bestStyle(party);
            int tier = Math.min(MEMBERS_TIER, tierForLevel(best[1]));
            List<Item> gear = new ArrayList<Item>();
            gear.add(new Item(armour(best[0], tier, r)));
            weaponSet(gear, best[0], tier, r, true);
            weaponSet(gear, r.nextInt(4), 1 + r.nextInt(tier), r, false);
            if (floorNeeds(f, Skills.MINING)) gear.add(new Item(tiered(PICKAXE, tier)));
            if (floorNeeds(f, Skills.WOODCUTTING)) gear.add(new Item(tiered(HATCHET, tier)));
            while (gear.size() > 7) gear.remove(gear.size() - 1); // at most 8 piles with the coins
            piles.addAll(gear);
            piles.add(new Item(RUSTY_COINS, 490 + r.nextInt(21)));
        }
        List<FloorItem> out = new ArrayList<FloorItem>();
        Native950DgLayout.Room s = f.layout.start();
        for (Item item : piles) {
            int[] spot = SPOTS[r.nextInt(SPOTS.length)];
            int[] l = Native950DgRooms.local(spot[0], spot[1], f.placement[s.x][s.y].rotation);
            FloorItem g = World.addGroundItem(item, f.tile(s, l[0], l[1]), null, false, -1, 2, -1, false);
            if (g != null) { g.markNative950(); out.add(g); }
        }
        return out;
    }
    /** {style, level}: the highest combat skill among the party (Attack/Strength for melee). */
    static int[] bestStyle(List<Player> party) {
        int style = MELEE, level = 1;
        for (Player p : party) {
            int[][] c = {{MELEE, Math.max(p.getSkills().getLevelForXp(Skills.ATTACK), p.getSkills().getLevelForXp(Skills.STRENGTH))},
                    {RANGED, p.getSkills().getLevelForXp(Skills.RANGE)}, {MAGIC, p.getSkills().getLevelForXp(Skills.MAGIC)},
                    {NECRO, p.getSkills().getLevelForXp(Skills.NECROMANCY)}};
            for (int[] x : c) if (x[1] > level) { style = x[0]; level = x[1]; }
        }
        return new int[]{style, level};
    }
    static int armour(int style, int tier, Random r) {
        int[] pieces = style == MELEE ? new int[]{FULL_HELM, PLATEBODY, PLATELEGS, GAUNTLETS, BOOTS, KITESHIELD}
                : style == RANGED ? new int[]{COIF, LEATHER_BODY, CHAPS, VAMBRACES, LEATHER_BOOTS, RANGED_SHIELD}
                : style == MAGIC ? new int[]{HOOD, ROBE_TOP, ROBE_BOTTOM, GLOVES, SHOES, MAGIC_SHIELD}
                : new int[]{NECRO_HOOD, NECRO_TOP, NECRO_BOTTOM};
        return tiered(pieces[r.nextInt(pieces.length)], tier);
    }
    /** One table weapon set of a style (the first set of the best style has the wiki's larger stacks). */
    static void weaponSet(List<Item> out, int style, int tier, Random r, boolean first) {
        if (style == MELEE) {
            int[] w = {BATTLEAXE, DAGGER, LONGSWORD, RAPIER, WARHAMMER, MAUL, TWO_HANDED};
            int pick = r.nextInt(w.length + 1);
            if (pick == w.length) out.add(new Item(SPEAR + 8 * (tier - 1)));
            else if (w[pick] == DAGGER) out.add(new Item(DAGGER + 8 * (tier - 1))); // daggers are 8 apart (the poisoned kinds between)
            else out.add(new Item(tiered(w[pick], tier)));
        } else if (style == RANGED) {
            int amount = 30 + r.nextInt(10);
            if (r.nextBoolean()) out.add(new Item((r.nextBoolean() ? KNIFE : OFFHAND_KNIFE) + (tier - 1), amount));
            else { out.add(new Item(tiered(LONGBOW, tier))); out.add(new Item(ARROWS + 5 * (tier - 1), amount)); }
        } else if (style == MAGIC) {
            int kinds = 2 + r.nextInt(2);
            List<Integer> runes = new ArrayList<Integer>();
            for (int id : new int[]{AIR, AIR + 1, AIR + 2, AIR + 3, MIND, CHAOS, DEATH, BLOOD}) runes.add(id);
            java.util.Collections.shuffle(runes, r);
            for (int k = 0; k < kinds; k++) out.add(new Item(runes.get(k), first ? 20 + r.nextInt(21) : 10 + r.nextInt(11)));
            out.add(new Item(Native950DgLoot.ESSENCE, 20 + r.nextInt(21)));
        } else {
            out.add(new Item(tiered(GUARD, tier))); out.add(new Item(tiered(LANTERN, tier)));
            out.add(new Item(ECTOPLASM, 20 + r.nextInt(21)));
            out.add(new Item(IMPURE_ESSENCE, 20 + r.nextInt(21)));
        }
    }
    /** A Mining or Woodcutting skill door on the floor, or a challenge room that needs the skill. */
    static boolean floorNeeds(Native950DgFloor f, int skill) {
        int door = skill == Skills.MINING ? 2 : 6; // Native950DgFloor.SKILL: "Pile of rocks", "Wooden barricade"
        for (Native950DgLayout.Room room : f.layout.rooms()) {
            for (int d = 0; d < 4; d++) if (room.door(d) == Native950DgLayout.DOOR_SKILL && room.skillDoor(d) == door) return true;
            Native950DgFloor.RoomState rs = f.rooms.get(room);
            if (rs != null && rs.puzzle != null) {
                int type = rs.puzzle.type;
                if (skill == Skills.MINING && (type == Native950DgPuzzles.THREE_STATUES || type == Native950DgPuzzles.TOXIN_MAZE)) return true;
                if (skill == Skills.WOODCUTTING && type == Native950DgPuzzles.FLOWER_ROOTS) return true;
            }
        }
        return false;
    }

    private static java.util.Set<Integer> gives;
    /** Every item the tables or the allocation can hand out (tiers 1-11): Daemonheim-only, purged on leaving. */
    static synchronized boolean gives(int id) {
        if (gives == null) {
            java.util.Set<Integer> s = new java.util.HashSet<Integer>();
            int[] tiered = {PLATEBODY, CHAINBODY, PLATELEGS, PLATESKIRT, RAPIER, BATTLEAXE, LONGSWORD, WARHAMMER, MAUL, TWO_HANDED, FULL_HELM,
                    GAUNTLETS, BOOTS, KITESHIELD, ROBE_TOP, ROBE_BOTTOM, HOOD, GLOVES, SHOES, MAGIC_SHIELD, LEATHER_BODY, CHAPS, COIF, VAMBRACES,
                    LEATHER_BOOTS, RANGED_SHIELD, SHORTBOW, LONGBOW, STAFF, WAND, ORB, NECRO_TOP, NECRO_BOTTOM, NECRO_HOOD, GUARD, LANTERN, PICKAXE, HATCHET};
            for (int base : tiered) for (int t = 1; t <= 11; t++) s.add(tiered(base, t));
            for (int t = 1; t <= 11; t++) { s.add(DAGGER + 8 * (t - 1)); s.add(SPEAR + 8 * (t - 1)); s.add(ARROWS + 5 * (t - 1)); s.add(KNIFE + t - 1); s.add(OFFHAND_KNIFE + t - 1); }
            for (int x : RC_STAFF) s.add(x);
            for (int t = 0; t < 10; t++) s.add(FISH + 2 * t);
            for (int x : new int[]{ECTOPLASM, IMPURE_ESSENCE, AIR, AIR + 1, AIR + 2, AIR + 3, MIND, CHAOS, DEATH, BLOOD, RUSTY_COINS}) s.add(x);
            gives = s;
        }
        return gives.contains(id);
    }

    // ------------------------------------------------------------------ low complexity: the allocated backpack
    static List<Item> allocation(Player p, Random r) {
        verify();
        List<Item> out = new ArrayList<Item>();
        int def = p.getSkills().getLevelForXp(Skills.DEFENCE), att = p.getSkills().getLevelForXp(Skills.ATTACK);
        int mag = p.getSkills().getLevelForXp(Skills.MAGIC), rng = p.getSkills().getLevelForXp(Skills.RANGE), nec = p.getSkills().getLevelForXp(Skills.NECROMANCY);
        int melee = allocationTier(def), weapon = allocationTier(att), robe = allocationTier(Math.min(mag, def)), leather = allocationTier(Math.min(rng, def));
        int magic = allocationTier(mag), ranged = allocationTier(rng), necro = allocationTier(Math.min(nec, def)), necroWeapon = allocationTier(nec);
        out.add(new Item(tiered(r.nextBoolean() ? PLATEBODY : CHAINBODY, melee)));
        out.add(new Item(tiered(p.getAppearence().isMale() ? PLATELEGS : PLATESKIRT, melee)));
        out.add(new Item(tiered(RAPIER, weapon)));
        out.add(new Item(tiered(BATTLEAXE, weapon)));
        out.add(new Item(tiered(ROBE_TOP, robe)));
        out.add(new Item(tiered(ROBE_BOTTOM, robe)));
        if (mag >= 99) out.add(new Item(BLOOD, 96 + r.nextInt(24)));
        else if (mag >= 58) out.add(new Item(CHAOS, 90 + r.nextInt(11)));
        else out.add(new Item(MIND, 87 + r.nextInt(14)));
        out.add(new Item(AIR, 86 + r.nextInt(80)));
        switch (r.nextInt(3)) {
            case 0: out.add(new Item(RC_STAFF[r.nextInt(Math.min(RC_STAFF.length, magic))])); break;
            case 1: out.add(new Item(tiered(STAFF, magic))); break;
            default: out.add(new Item(tiered(WAND, magic))); out.add(new Item(tiered(ORB, magic))); break;
        }
        out.add(new Item(tiered(LEATHER_BODY, leather)));
        out.add(new Item(tiered(CHAPS, leather)));
        switch (r.nextInt(3)) {
            case 0: out.add(new Item(KNIFE + ranged - 1, 100 + r.nextInt(11))); break;
            case 1: out.add(new Item(OFFHAND_KNIFE + ranged - 1, 100 + r.nextInt(11))); break;
            default: out.add(new Item(tiered(SHORTBOW, ranged))); out.add(new Item(ARROWS + 5 * (ranged - 1), 100 + r.nextInt(11))); break;
        }
        out.add(new Item(tiered(NECRO_TOP, necro)));
        out.add(new Item(tiered(NECRO_BOTTOM, necro)));
        out.add(new Item(tiered(GUARD, necroWeapon)));
        out.add(new Item(tiered(LANTERN, necroWeapon)));
        out.add(new Item(ECTOPLASM, 20 + r.nextInt(20)));
        return out;
    }
    /** Gives the allocation in order; returns how many entries fit. */
    static int allocate(Player p, Random r) {
        int given = 0;
        for (Item item : allocation(p, r)) {
            ItemDefinitions d = Native950CacheItems.definition(item.getId());
            boolean stacks = d != null && d.isStackable();
            if (!p.getInventory().hasFreeSlots() && !(stacks && p.getInventory().containsItem(item.getId(), 1))) break;
            if (!p.getInventory().addItem(item.getId(), item.getAmount())) break;
            given++;
        }
        return given;
    }
}
