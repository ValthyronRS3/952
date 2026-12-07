package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.List;

/**
 * DIALOGUE-UI: the charged teleport jewellery the native backpack and worn menus still refused ("The Rub action for
 * Amulet of glory (4) has not been ported yet") - amulet of glory and (t), games necklace, skills necklace, combat
 * bracelet and ring of wealth - on the retail destination window, interface 720 ({@link Native950OptionSelector}).
 *
 * <p><b>Window.</b> Patch Notes (31 October 2016): "Various multi-option teleport jewelry have been put into a standard
 * interface, rather than dialogue options: Ring of wealth, Amulet of glory, Combat bracelet, Necklace of skills, ...".
 * The rows and subtitles are the wiki screenshots': "Amulet of glory options.png" (Where would you like to teleport to?
 * Edgeville / Karamja / Draynor Village / Al Kharid / Nowhere), "Skills necklace options.png" (the seven guilds, then
 * Nowhere) and "Games necklace options.png" (Choose teleport destination.: seven rows, no Nowhere). The combat bracelet
 * and ring of wealth have no screenshot; their rows are the cache's worn options plus Nowhere, as for the glory.
 *
 * <p><b>Teleports</b> are the RS3 wiki {{Teleport map}} pins (fetched 4 Oct 2026); a pin that is not a free floor
 * tile in the 950 map lands on the nearest free tile ({@link Native950ArchaeologyTravel#landing}). Rub opens the
 * window; a worn destination option (the cache's equipment options) teleports at once. Each teleport spends one
 * charge exactly as {@link Native950RingDuelling} does: the clicked item is replaced in the same container
 * transaction that checks the teleport is still allowed, and the item drops to its uncharged form (the games
 * necklace "crumbles to dust", wiki Games necklace).
 *
 * <p><b>Limits</b> (wiki): dragonstone jewellery works up to level 30 Wilderness, the games necklace up to 20 (for a
 * player opted into PvP, as {@link Native950FarmingSandSeed#wildernessBlocked}). Quest-gated rows (Agoroth, Corporeal
 * Beast, Burgh de Rott, Tears of Guthix, Miscellania) stay open: the standing rule keeps teleport networks ungated
 * until their quests exist. No teleport animation is played, as for the native ring of duelling.
 */
final class Native950JewelleryTeleports {
    private static final Object BUSY = new Object();
    private static volatile Object verifiedStore;

    static final class Family {
        final String name, subtitle, last; final int[] charged; final int spent, wildernessLimit; final boolean nowhere;
        final String[] rows; final WorldTile[] tiles;
        /** {@code charged}: most charges first; {@code spent}: the id after the last charge, -1 when it crumbles. */
        Family(String name, int[] charged, int spent, String subtitle, boolean nowhere, int wildernessLimit, String last, String[] rows, WorldTile[] tiles) {
            this.name = name; this.charged = charged; this.spent = spent; this.subtitle = subtitle; this.nowhere = nowhere;
            this.wildernessLimit = wildernessLimit; this.last = last; this.rows = rows; this.tiles = tiles;
            if (rows.length != tiles.length) throw new IllegalArgumentException(name);
        }
        int index(int id) { for (int i = 0; i < charged.length; i++) if (charged[i] == id) return i; return -1; }
        int next(int id) { int i = index(id); return i < 0 ? -2 : i + 1 < charged.length ? charged[i + 1] : spent; }
    }

    static final String[] GLORY_ROWS = {"Edgeville", "Karamja", "Draynor Village", "Al Kharid"};
    static final WorldTile[] GLORY_TILES = {new WorldTile(3087, 3496, 0), new WorldTile(2918, 3176, 0), new WorldTile(3080, 3250, 0), new WorldTile(3305, 3123, 0)};
    static final Family[] FAMILIES = {
        new Family("amulet of glory", new int[] {1712, 1710, 1708, 1706}, 1704, Native950OptionSelector.WHERE, true, 30, null, GLORY_ROWS, GLORY_TILES),
        new Family("amulet of glory (t)", new int[] {10354, 10356, 10358, 10360}, 10362, Native950OptionSelector.WHERE, true, 30, null, GLORY_ROWS, GLORY_TILES),
        new Family("games necklace", new int[] {3853, 3855, 3857, 3859, 3861, 3863, 3865, 3867}, -1, Native950OptionSelector.CHOOSE, false, 20,
                "Your games necklace crumbles to dust.",
                new String[] {"Troll Invasion", "Barbarian Outpost", "Gamer's Grotto", "Agoroth", "Corporeal Beast", "Burgh De Rott", "Tears of Guthix"},
                new WorldTile[] {new WorldTile(2877, 3560, 0), new WorldTile(2520, 3571, 0), new WorldTile(2967, 9678, 0), new WorldTile(3860, 6827, 0),
                        new WorldTile(2885, 4372, 0), new WorldTile(3487, 3237, 0), new WorldTile(3250, 9517, 0)}),
        new Family("skills necklace", new int[] {11105, 11107, 11109, 11111}, 11113, Native950OptionSelector.WHERE, true, 30, null,
                new String[] {"Fishing Guild", "Mining Guild", "Crafting Guild", "Cooking Guild", "Invention Guild", "Farming Guild", "Runecrafting Guild"},
                new WorldTile[] {new WorldTile(2615, 3385, 0), new WorldTile(3016, 3338, 0), new WorldTile(2933, 3290, 0), new WorldTile(3143, 3442, 0),
                        new WorldTile(2997, 3437, 0), new WorldTile(2646, 3355, 0), new WorldTile(3102, 3152, 3)}),
        new Family("combat bracelet", new int[] {11118, 11120, 11122, 11124}, 11126, Native950OptionSelector.WHERE, true, 30, null,
                new String[] {"Warriors' Guild", "Champions' Guild", "Monastery", "Ranging Guild"},
                new WorldTile[] {new WorldTile(2880, 3542, 0), new WorldTile(3191, 3365, 0), new WorldTile(3052, 3488, 0), new WorldTile(2655, 3441, 0)}),
        new Family("ring of wealth", new int[] {20659, 20657, 20655, 20653}, 2572, Native950OptionSelector.WHERE, true, 30, null,
                new String[] {"Miscellania", "Grand Exchange"},
                new WorldTile[] {new WorldTile(2508, 3861, 0), new WorldTile(3162, 3464, 0)}),
    };
    /**
     * RS3 wiki Template:Abyssal conduit teleports, read 16 Oct 2026. Pins that are not free floor use the
     * same landing the other jewellery already uses. Het's Oasis 3315,3235 is blocked, so the row uses
     * 3315,3236, the ring of duelling's tile. Morvran's pin 2195,3328 lands on 2191,3331. The wiki's Soul
     * Wars pin 2210,2858 has no map in this cache; the camp here is the tent at 1895,3178.
     */
    private static final String[] CONDUIT_ROWS;
    private static final WorldTile[] CONDUIT_TILES;
    static {
        List<String> rows = new ArrayList<>();
        List<WorldTile> tiles = new ArrayList<>();
        conduit("Glory", new String[] {"Edgeville", "Karamja", "Draynor Village", "Al Kharid"}, GLORY_TILES, rows, tiles);
        conduit("Games", new String[] {"Troll Invasion", "Barbarian Outpost", "Gamers' Grotto", "Agoroth", "Corporeal Beast", "Burgh de Rott", "Tears of Guthix"},
                new WorldTile[] {new WorldTile(2877, 3560, 0), new WorldTile(2520, 3571, 0), new WorldTile(2967, 9678, 0), new WorldTile(3860, 6827, 0),
                        new WorldTile(2885, 4372, 0), new WorldTile(3487, 3237, 0), new WorldTile(3250, 9517, 0)}, rows, tiles);
        conduit("Duelling", new String[] {"Het's Oasis", "Castle Wars", "Warforge Dig Site", "Fist of Guthix"},
                new WorldTile[] {new WorldTile(3315, 3236, 0), new WorldTile(2442, 3089, 0), new WorldTile(2413, 2847, 0), new WorldTile(1694, 5601, 0)}, rows, tiles);
        conduit("Skills", new String[] {"Fishing Guild", "Mining Guild", "Crafting Guild", "Cooking Guild", "Invention Guild", "Farming Guild", "Runecrafting Guild"},
                new WorldTile[] {new WorldTile(2615, 3385, 0), new WorldTile(3016, 3338, 0), new WorldTile(2933, 3290, 0), new WorldTile(3143, 3442, 0),
                        new WorldTile(2997, 3437, 0), new WorldTile(2646, 3355, 0), new WorldTile(3102, 3152, 3)}, rows, tiles);
        conduit("Wealth", new String[] {"Miscellania", "Grand Exchange"},
                new WorldTile[] {new WorldTile(2508, 3861, 0), new WorldTile(3162, 3464, 0)}, rows, tiles);
        conduit("Combat", new String[] {"Warriors' Guild", "Champions' Guild", "Edgeville Monastery", "Ranging Guild"},
                new WorldTile[] {new WorldTile(2880, 3542, 0), new WorldTile(3191, 3365, 0), new WorldTile(3052, 3488, 0), new WorldTile(2655, 3441, 0)}, rows, tiles);
        conduit("Delver", new String[] {"Brimhaven Dungeon", "Fremennik Dungeon", "Polypore Dungeon"},
                new WorldTile[] {new WorldTile(2638, 9592, 2), new WorldTile(2729, 10021, 0), new WorldTile(4654, 5427, 1)}, rows, tiles);
        conduit("Traveller", new String[] {"Wizards' Tower", "Ardougne Outpost", "Desert Eagle's Eyrie"},
                new WorldTile[] {new WorldTile(3101, 3180, 0), new WorldTile(2444, 3348, 0), new WorldTile(3421, 3141, 0)}, rows, tiles);
        conduit("Respawn", new String[] {"Lumbridge Castle", "Falador Castle", "Camelot", "Soul Wars", "Burthorpe bank"},
                new WorldTile[] {new WorldTile(3223, 3222, 0), new WorldTile(2971, 3340, 0), new WorldTile(2760, 3478, 0), new WorldTile(1894, 3177, 0), new WorldTile(2890, 3539, 0)}, rows, tiles);
        conduit("Slayer", new String[] {"Sumona", "Slayer Tower", "Fremennik Dungeon", "Tarn's Lair"},
                new WorldTile[] {new WorldTile(3360, 2993, 0), new WorldTile(3420, 3525, 0), new WorldTile(2792, 3615, 0), Native950SlayerTarn.RING}, rows, tiles);
        conduit("Dig Site", new String[] {"Varrock Dig Site", "Senntisten Temple", "Exam Centre"}, Native950DigSiteMuseum.DEST, rows, tiles);
        conduit("Enlightened", new String[] {"Lumbridge Swamp", "Graveyard of Shadows", "Bandit Camp"},
                new WorldTile[] {new WorldTile(3216, 3180, 0), new WorldTile(3232, 3657, 0), new WorldTile(3168, 2993, 0)}, rows, tiles);
        conduit("Ferocious", new String[] {"Kuradal", "Morvran"},
                new WorldTile[] {new WorldTile(1689, 5287, 1), new WorldTile(2191, 3331, 0)}, rows, tiles);
        CONDUIT_ROWS = rows.toArray(new String[rows.size()]);
        CONDUIT_TILES = tiles.toArray(new WorldTile[tiles.size()]);
    }
    private static void conduit(String prefix, String[] names, WorldTile[] tiles, List<String> rows, List<WorldTile> into) {
        if (names.length != tiles.length) throw new IllegalArgumentException(prefix);
        for (int i = 0; i < names.length; i++) { rows.add(prefix + ": " + names[i]); into.add(tiles[i]); }
    }
    /** League items. One id that is also the spent form, so a teleport does not consume a charge. Left out of {@link #verify()}. */
    static final Family[] LEAGUE = {
        new Family("fairy mushroom", new int[] {59634}, 59634, Native950OptionSelector.WHERE, true, 30, null,
                new String[] {"Zanaris", "Tree Gnome Stronghold", "Catherby herbs", "Falador allotment", "Ardougne allotment", "Canifis herbs"},
                new WorldTile[] {new WorldTile(2412, 4434, 0), new WorldTile(2461, 3444, 0), new WorldTile(2813, 3463, 0),
                        new WorldTile(3054, 3307, 0), new WorldTile(2670, 3374, 0), new WorldTile(3605, 3529, 0)}),
        new Family("skull of slaying", new int[] {59635}, 59635, Native950OptionSelector.WHERE, true, 30, null,
                new String[] {"Turael", "Mazchna", "Vannaka", "Chaeldar", "Sumona", "Duradel", "Slayer Tower", "Fremennik dungeon"},
                new WorldTile[] {new WorldTile(2931, 3536, 0), new WorldTile(3511, 3507, 0), new WorldTile(3147, 9914, 0),
                        new WorldTile(2447, 4431, 0), new WorldTile(3359, 2994, 0), new WorldTile(2869, 2982, 0),
                        new WorldTile(3429, 3537, 0), new WorldTile(2796, 3615, 0)}),
        new Family("abyssal conduit", new int[] {59636}, 59636, Native950OptionSelector.WHERE, true, 30, null, CONDUIT_ROWS, CONDUIT_TILES),
        // Thera's Summoning Pouch: large Infuse-pouch obelisks (wiki Divine Druid).
        new Family("Thera's summoning pouch", new int[] {63584}, 63584, Native950OptionSelector.WHERE, true, 30, null,
                new String[] {"Taverley", "Gu'Tanoth", "Brimhaven", "Piscatoris", "Oo'glog", "Menaphos", "Prifddinas"},
                new WorldTile[] {new WorldTile(2932, 3447, 0), new WorldTile(2525, 3069, 0), new WorldTile(2746, 3145, 0),
                        new WorldTile(2329, 3679, 0), new WorldTile(2565, 2868, 0), new WorldTile(3171, 2677, 0), new WorldTile(2219, 3337, 0)}),
    };
    /** The worn slot each family is equipped in. */
    static int slot(Family f) {
        if ("abyssal conduit".equals(f.name)) return Equipment.SLOT_POCKET;
        return f.name.startsWith("ring") ? Equipment.SLOT_RING : f.name.startsWith("combat") ? Equipment.SLOT_HANDS : Equipment.SLOT_AMULET;
    }

    private Native950JewelleryTeleports() { }

    static Family family(int id) {
        for (Family f : FAMILIES) if (f.index(id) >= 0) return f;
        for (Family f : LEAGUE) if (f.index(id) >= 0) return f;
        return null;
    }

    /** The destination a worn option names (the cache's equipment options 1..n are the first n rows), or -1. */
    static int destination(Family f, int id, String option) {
        if (option == null) return -1;
        String[] worn = Native950CacheItems.definition(id).getEquipmentOptions();
        for (int n = 1; n < worn.length && n <= f.rows.length; n++) if (option.equals(worn[n])) return n - 1;
        return -1;
    }

    /** Rub opens charged jewellery. The conduit's backpack and worn option is Teleport, and that opens the list. */
    static boolean opener(Family f, String option) {
        return "Rub".equals(option) || f != null && "abyssal conduit".equals(f.name) && "Teleport".equals(option);
    }
    static boolean handles(int id, String option) {
        Family f = family(id);
        return f != null && option != null && (opener(f, option) || destination(f, id, option) >= 0);
    }

    private static boolean ready(Player p) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked() && !p.closeInterfaceLocked && !p.isStunned()
                && !p.isNative950ForceMovementActive() && p.getNextForceMovement() == null && p.getNextWorldTile() == null && !p.hasTeleported()
                && p.getRealChannel() != null && p.getRealChannel().isActive() && !Boolean.TRUE.equals(p.getTemporaryAttributtes().get("teleporting"))
                && !Native950QuestScene.active(p);
    }

    static boolean wildernessBlocked(Player p, int limit) {
        return p.isCanPvp() && Native950Wilderness.contains(p) && (p.getY() - 3520) / 8 + 1 > limit;
    }

    static String refusal(Player p, Family f) {
        if (!ready(p)) return "You cannot use that right now.";
        if (p.getTeleBlockDelay() > Utils.currentTimeMillis()) return "A teleblock prevents you from teleporting.";
        if ("abyssal conduit".equals(f.name) && p.hasSkull() && Native950Wilderness.contains(p) && (p.getY() - 3520) / 8 + 1 > 20)
            return "You cannot teleport above level 20 Wilderness while skulled.";
        if (wildernessBlocked(p, f.wildernessLimit)) return "You cannot teleport above level " + f.wildernessLimit + " Wilderness while opted into PvP.";
        if (Native950AgilitySerenity.onPost(p)) return "You cannot teleport while on a serenity post.";
        return Native950BossHooks.teleportRefusal(p, null);
    }

    /** Why this conduit row is closed, or null. Other jewellery keeps its own gates. */
    static String destinationRefusal(Player p, Family f, int destination) {
        if (p == null || f == null || !"abyssal conduit".equals(f.name) || destination < 0 || destination >= f.rows.length) return null;
        String row = f.rows[destination];
        if (row.endsWith("Tarn's Lair")) {
            String denied = Native950SlayerTarn.refusal(p, false);
            if (denied != null) return denied;
        }
        if (row.endsWith("Morvran") && !Native950SlayerRewards.learned(p, Native950SlayerRewards.Learn.FEROCIOUS))
            return "You need the ferocious ring upgrade from a Slayer master to teleport to Morvran.";
        if (!Native950Leagues.enabled() || !p.isNative950()) return null;
        WorldTile tile = f.tiles[destination];
        int region = Native950LeagueGates.regionAt(tile.getX(), tile.getY(), tile.getPlane());
        if (region == 0 || Native950Leagues.regionOpen(p, region)) return null;
        return "You cannot enter " + Native950Leagues.regionName(region) + " yet. Unlock it on the Regions tab.";
    }

    /** The exact item the player clicked; every later step re-checks it is still there, unchanged. */
    static final class Claim {
        final Player p; final Family f; final int slot, id; final boolean worn; final Item item; final Channel channel; final Object controller, instance;
        final WorldTile from; final Native950Containers containers;
        Claim(Player p, Family f, int slot, boolean worn, int id) {
            this.p = p; this.f = f; this.slot = slot; this.worn = worn; this.id = id;
            item = worn ? p.getEquipment().getItem(slot) : p.getInventory().getItem(slot);
            channel = p.getRealChannel(); controller = p.getControlerManager().getControler(); instance = Native950Instances.of(p);
            from = new WorldTile(p); containers = Native950Skilling.containers(p);
        }
        boolean current() {
            return ready(p) && from.matches(p) && channel == p.getRealChannel() && controller == p.getControlerManager().getControler()
                    && instance == Native950Instances.of(p) && containers != null && containers == Native950Skilling.containers(p) && containers.ownsInventory(p)
                    && item != null && item == (worn ? p.getEquipment().getItem(slot) : p.getInventory().getItem(slot)) && item.getId() == id
                    && item.getAmount() == 1 && Native950QuestExchange.ordinary(item);
        }
    }

    /** Backpack Rub (window) or a worn destination option (direct). */
    static void item(Player p, int slot, boolean worn, int id, String option) {
        Family f = family(id);
        if (f == null || !handles(id, option) || p == null || slot < 0 || slot >= (worn ? 19 : 28) || worn && slot != slot(f)) return;
        String why = refusal(p, f);
        if (why != null) { p.sendMessage(why); return; }
        verify();
        Claim c = new Claim(p, f, slot, worn, id);
        if (!c.current()) return;
        p.stopAll();
        if (!c.current()) return;
        int direct = opener(f, option) ? -1 : destination(f, id, option);
        if (direct >= 0) { teleport(c, direct); return; }
        List<Native950OptionSelector.Row> rows = new ArrayList<>();
        for (int n = 0; n < f.rows.length; n++) {
            final int d = n;
            String blocked = destinationRefusal(p, f, d);
            rows.add(blocked == null ? Native950OptionSelector.Row.of(f.rows[n], () -> teleport(c, d)) : Native950OptionSelector.Row.disabled(f.rows[n], blocked));
        }
        if (f.nowhere) rows.add(Native950OptionSelector.Row.nowhere());
        if (!Native950OptionSelector.open(p, f.subtitle, rows, c::current)) p.sendMessage("You cannot do that right now.");
    }

    static boolean teleport(Claim c, int destination) {
        Family f = c.f;
        if (destination < 0 || destination >= f.tiles.length || !c.current() || refusal(c.p, f) != null || c.p.getTemporaryAttributtes().containsKey(BUSY)) return false;
        String blocked = destinationRefusal(c.p, f, destination);
        if (blocked != null) { c.p.sendMessage(blocked); return false; }
        Player p = c.p;
        Object token = new Object();
        p.getTemporaryAttributtes().put(BUSY, token);
        try {
            WorldTile to = Native950ArchaeologyTravel.landing(new WorldTile(f.tiles[destination]));
            if (!World.isFloorFree(to.getPlane(), to.getX(), to.getY(), 1)) { p.sendMessage("The teleport cannot reach " + f.rows[destination] + " right now."); return false; }
            Native950Containers.EquipmentChange plan = c.containers.prepareStateCheck();
            int next = f.next(c.id);
            boolean keep = next == c.id;
            Item replacement = next < 0 ? null : new Item(next);
            if (!keep) { if (c.worn) plan.nextEquipment[c.slot] = replacement; else plan.nextInventory[c.slot] = replacement; }
            if (!p.getControlerManager().processItemTeleport(new WorldTile(to)) || !c.current()) return false;
            if (!keep && (!p.getControlerManager().canDeleteInventoryItem(c.id, 1) || !c.current())) return false;
            if (!keep && replacement != null && !p.getControlerManager().canAddInventoryItem(replacement.getId(), 1)) return false;
            if (!c.current() || refusal(p, f) != null) return false;
            p.stopAll();
            if (!c.current() || refusal(p, f) != null || !World.isFloorFree(to.getPlane(), to.getX(), to.getY(), 1)) return false;
            if (!keep && plan.commit().moved == 0) return false;
            p.getInventory().refresh(); p.getEquipment().refresh(); p.getAppearence().generateAppearenceData();
            p.setNextWorldTile(new WorldTile(to));
            p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);
            if (next < 0 && f.last != null) p.sendMessage(f.last);
            return true;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY, token);
        }
    }

    /** The facts this class reads from the cache: every charged id's Rub and worn destination labels. */
    static synchronized void verify() {
        if (verifiedStore != null && verifiedStore == com.rs.cache.Cache.STORE) return;
        for (Family f : FAMILIES) for (int id : f.charged) {
            ItemDefinitions d = Native950CacheItems.definition(id);
            if (d == null || d.inventoryOptions == null || !"Rub".equals(d.inventoryOptions[3])) throw new IllegalStateException("Teleport jewellery Rub drift: " + id);
            if (destination(f, id, d.getEquipmentOptions()[1]) != 0) throw new IllegalStateException("Teleport jewellery worn options drift: " + id);
        }
        verifiedStore = com.rs.cache.Cache.STORE;
    }
}
