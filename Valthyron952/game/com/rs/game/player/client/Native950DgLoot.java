package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Drops of Daemonheim room monsters (RuneScape Wiki, <i>Template:Dungeoneering droptable</i> and the monster pages:
 * every monster drops "Bones (Dungeoneering)" (always); the shared table holds food, daggers, runes, torn bags, ores,
 * branches, textiles, herbs, seeds and charms; "Quantities and rarities are random. Dropped food will usually be the
 * second best the player can fish and cook"; <i>Dungeoneering#Food</i>: low complexity food is cooked fish of tiers 1
 * to 8). The wiki publishes no rates, so the rates are the original 910 {@code DungeonNPC.drop} rates with its
 * complexity 1/6 mapped to low/high. Pass 2 adds the rest of the template's high-complexity table (torn bags, herbs,
 * seeds, charms, rune essence, feathers, vials, bowstrings, fly fishing rods, thread) and the anti-dragon shield of every
 * complexity, all at the original rates; they can be sold to the Smuggler for rusty coins. A surface drop table never
 * applies inside a dungeon: {@link #replaceSurfaceDrops} removes it.
 */
final class Native950DgLoot {
    private Native950DgLoot() { }
    static final int BONES = 17670, BAT_BONES = 17672, BIG_BONES = 17674, DRAGON_BONES = 17676, RUSTY_COINS = 18201;
    static final int[] DAGGERS = {16757, 16765, 16773, 16781, 16789};
    static final String[] DAGGER_NAMES = {"Novite dagger", "Bathus dagger", "Marmaros dagger", "Kratonite dagger", "Fractite dagger"};
    static final int[] ORES = {17630, 17632, 17634, 17636, 17638};
    static final int[] BRANCHES = {17682, 17684, 17686, 17688, 17690};
    static final int[] TEXTILES = {17448, 17450, 17452, 17454, 17456};
    /** Daemonheim runes 17780..17793 (air .. soul). */
    static final int RUNE_BASE = 17780, RUNES = 14;
    /** Template:Dungeoneering droptable, pass 2: torn bags 17995+2t (10 tiers), grimy herbs 17494+2t (9), seeds 17823+t (12). */
    static final int TORN_BAG = 17995, HERB = 17494, SEED = 17823, ESSENCE = 17776, FEATHER = 17796, VIAL = 17490,
            ANTI_DRAGON = 16933, BOWSTRING = 17752, FLY_ROD = 17794, THREAD = 17447;
    static final int[] CHARMS = {18017, 18018, 18019, 18020};
    private static final Set<Integer> ITEMS = new HashSet<Integer>();
    private static boolean verified;
    static {
        ITEMS.add(BONES); ITEMS.add(BAT_BONES); ITEMS.add(BIG_BONES); ITEMS.add(DRAGON_BONES); ITEMS.add(RUSTY_COINS);
        for (int[] set : new int[][]{DAGGERS, ORES, BRANCHES, TEXTILES}) for (int id : set) ITEMS.add(id);
        for (int i = 0; i < RUNES; i++) ITEMS.add(RUNE_BASE + i);
        for (int t = 0; t < 10; t++) ITEMS.add(18159 + 2 * t);
        for (int t = 0; t < 10; t++) ITEMS.add(TORN_BAG + 2 * t);
        for (int t = 0; t < 9; t++) ITEMS.add(HERB + 2 * t);
        for (int t = 0; t < 12; t++) ITEMS.add(SEED + t);
        for (int c : CHARMS) ITEMS.add(c);
        for (int id : new int[]{ESSENCE, FEATHER, VIAL, ANTI_DRAGON, BOWSTRING, FLY_ROD, THREAD}) ITEMS.add(id);
        for (int id : new int[]{Native950DgSpells.GATESTONE, Native950DgSpells.GATESTONE_2, Native950DgSpells.GROUP_GATESTONE}) ITEMS.add(id);
        for (int k = 0; k < 64; k++) ITEMS.add(Native950DgRooms.KEY_ITEM + 2 * k);
    }
    static boolean isDungeonItem(int id) { return ITEMS.contains(id) || Native950DgPuzzles.ITEMS.contains(id) || Native950DgStart.gives(id) || Native950DgSmuggler.sells(id); }

    static synchronized void verify() {
        if (verified) return;
        String[][] names = {{"" + BONES, "Bones"}, {"" + BAT_BONES, "Bat bones"}, {"" + BIG_BONES, "Big bones"}, {"" + DRAGON_BONES, "Dragon bones"},
                {"" + RUSTY_COINS, "Rusty coins"}, {"" + ORES[0], "Novite ore"}, {"" + BRANCHES[0], "Tangle gum branches"}, {"" + TEXTILES[0], "Salve nettles"},
                {"" + RUNE_BASE, "Air rune"}, {"" + (RUNE_BASE + 13), "Soul rune"},
                {"" + TORN_BAG, "Protoleather torn bag"}, {"" + (TORN_BAG + 18), "Tyrannoleather torn bag"}, {"" + HERB, "Grimy sagewort"},
                {"" + (HERB + 16), "Grimy buckthorn"}, {"" + SEED, "Cave potato seed"}, {"" + (SEED + 11), "Buckthorn seed"},
                {"" + CHARMS[0], "Gold charm"}, {"" + CHARMS[3], "Blue charm"}, {"" + ESSENCE, "Rune essence"}, {"" + FEATHER, "Feather"},
                {"" + VIAL, "Vial"}, {"" + ANTI_DRAGON, "Anti-dragon shield"}, {"" + BOWSTRING, "Bowstring"}, {"" + FLY_ROD, "Fly fishing rod"},
                {"" + THREAD, "Thread"}};
        for (String[] n : names) {
            ItemDefinitions d = Native950CacheItems.definition(Integer.parseInt(n[0]));
            if (d == null || !n[1].equals(d.name)) throw new IllegalStateException("Daemonheim drop identity changed: " + n[0]);
        }
        for (int i = 0; i < DAGGERS.length; i++) {
            ItemDefinitions d = Native950CacheItems.definition(DAGGERS[i]);
            if (d == null || !DAGGER_NAMES[i].equals(d.name)) throw new IllegalStateException("Daemonheim dagger identity changed: " + DAGGERS[i]);
        }
        verified = true;
    }

    /** "Second best the player can fish and cook": tier of min(Fishing, Cooking), one below, 1..8 on low complexity. */
    static int foodTier(Player p, boolean high) {
        int level = Math.min(p.getSkills().getLevelForXp(Skills.FISHING), p.getSkills().getLevelForXp(Skills.COOKING));
        int best = Math.max(1, Math.min(10, 1 + level / 10));
        return Math.max(1, Math.min(high ? 10 : 8, best - 1));
    }

    static List<Item> roll(NPC npc, Player killer, boolean high, Random random) {
        verify();
        List<Item> out = new ArrayList<Item>();
        Native950NpcCombatProfile profile = npc.getNative950CombatProfile();
        String name = profile == null || profile.name == null ? "" : profile.name.toLowerCase();
        if (npc.getId() != 10831 && !name.contains("ghost"))
            out.add(new Item(name.contains("dragon") ? DRAGON_BONES : name.contains("bat") ? BAT_BONES : npc.getSize() > 1 ? BIG_BONES : BONES));
        if (random.nextInt(2) == 0) out.add(new Item(18159 + 2 * (foodTier(killer, high) - 1)));
        if (random.nextInt(10) == 0) out.add(new Item(DAGGERS[random.nextInt(DAGGERS.length)]));
        if (random.nextInt(5) == 0) out.add(new Item(RUNE_BASE + random.nextInt(RUNES), 90 + random.nextInt(30)));
        if (high) {
            out.add(new Item(RUSTY_COINS, 1000 + random.nextInt(10001)));
            if (random.nextInt(5) == 0) out.add(new Item(ORES[random.nextInt(ORES.length)], 1 + random.nextInt(10)));
            if (random.nextInt(5) == 0) out.add(new Item(BRANCHES[random.nextInt(BRANCHES.length)], 1 + random.nextInt(10)));
            if (random.nextInt(5) == 0) out.add(new Item(TEXTILES[random.nextInt(TEXTILES.length)], 1 + random.nextInt(10)));
            if (random.nextInt(5) == 0) out.add(new Item(TORN_BAG + 2 * random.nextInt(10)));
            if (random.nextInt(5) == 0) out.add(new Item(HERB + 2 * random.nextInt(9), 1 + random.nextInt(10)));
            if (random.nextInt(5) == 0) out.add(new Item(SEED + random.nextInt(12), 1 + random.nextInt(10)));
            if (random.nextInt(3) == 0) out.add(new Item(CHARMS[random.nextInt(CHARMS.length)], Math.max(1, npc.getSize())));
            if (random.nextInt(5) == 0) out.add(new Item(ESSENCE, 10 + random.nextInt(300)));
            if (random.nextInt(5) == 0) out.add(new Item(FEATHER, 10 + random.nextInt(300)));
            if (random.nextInt(10) == 0) out.add(new Item(VIAL));
            if (random.nextInt(10) == 0) out.add(new Item(BOWSTRING));
            if (random.nextInt(10) == 0) out.add(new Item(FLY_ROD));
            if (random.nextInt(5) == 0) out.add(new Item(THREAD, 10 + random.nextInt(300)));
        }
        if (random.nextInt(10) == 0) out.add(new Item(ANTI_DRAGON));
        // a non-stacking item (a grimy herb, a torn bag) lies on the floor as one item
        for (Item item : out) {
            ItemDefinitions d = Native950CacheItems.definition(item.getId());
            if (item.getAmount() > 1 && d != null && !d.isStackable()) item.setAmount(1);
        }
        return out;
    }

    /** Removes the surface table the shared death path just dropped for this monster, then drops the dungeon table. */
    static void replaceSurfaceDrops(NPC npc, Player killer, boolean high, Random random) {
        WorldTile tile = new WorldTile(npc.getCoordFaceX(npc.getSize()), npc.getCoordFaceY(npc.getSize()), npc.getPlane());
        List<FloorItem> pile = World.getRegion(tile.getRegionId()).getGroundItemsSafe();
        pile.removeIf(i -> i != null && i.getTile().matches(tile) && !isDungeonItem(i.getId()) && killer != null
                && killer.getUsername().equalsIgnoreCase(i.getOwner()));
        if (killer == null) return;
        for (Item item : roll(npc, killer, high, random)) {
            FloorItem f = World.addGroundItem(item, tile, killer, false, -1, 2, -1, false);
            if (f != null) f.markNative950();
        }
    }
}
