package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * Smaller furniture services of the 2026 rework (RS3 wiki furniture pages, fetched 28 Sep 2026):
 * lecterns (Study: teleport/enchant tablets), kitchen shelves and tool storage (Search: take one of the listed items),
 * clocks (Read) and telescopes (Observe: Shooting Star).
 *
 * <p>Lectern recipes are the cache production records already exported for the world lecterns
 * ({@link Native950MagicUtility#tablets()}: level 2645, XP 2697/10, soft clay + runes 2655+/2665+). A record's lectern
 * requirement is its unlock gate (param 2641..2644 = 62) with value 93..98, which the wiki facility lists pin to the
 * lectern tiers: 93 eagle, teak eagle or mahogany eagle; 94 teak or mahogany eagle; 95 mahogany eagle; 96/97/98 the
 * same for the demon line (e.g. Lumbridge/Falador "Eagle lectern, Teak eagle lectern, Mahogany eagle lectern", Camelot
 * "Teak eagle lectern, Mahogany eagle lectern", God wars "Mahogany eagle lectern", Lvl-3 enchant "Teak demon lectern,
 * Mahogany demon lectern"). Records without a lectern gate are made at any lectern (Varrock, Wendlewick, Lvl-1 enchant,
 * the district tablets). Quest gates (type 61) follow the standing rule; other unlocks (district, Mage Training Arena,
 * Livid Farm, Mazcab, Ancient/Lunar extras) have no native system and are waived.
 */
public final class Native950HousingServices {
    private Native950HousingServices() { }

    // ---------------------------------------------------------------- lecterns
    /** item -> {eagle tier, demon tier}; the oak lectern is tier 0 of both lines. */
    private static final Map<Integer, int[]> LECTERNS = new LinkedHashMap<Integer, int[]>();
    static {
        LECTERNS.put(62181, new int[] { 0, 0 }); LECTERNS.put(62183, new int[] { 1, 0 }); LECTERNS.put(62185, new int[] { 0, 1 });
        LECTERNS.put(62187, new int[] { 2, 0 }); LECTERNS.put(62189, new int[] { 0, 2 }); LECTERNS.put(62191, new int[] { 3, 0 }); LECTERNS.put(62193, new int[] { 0, 3 });
    }
    public static boolean lectern(int item) { return LECTERNS.containsKey(item); }

    /** Null when this lectern can make the tablet; otherwise the reason. */
    static String lecternRefusal(Player p, int lecternItem, int tablet) {
        int[] tier = LECTERNS.get(lecternItem);
        if (tier == null) return "That is not a lectern.";
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(tablet);
        if (d == null) return "That tablet is not available.";
        for (int n = 0; n < 4; n++) {
            int type = d.getCSOpcode(2641 + n, 0), value = d.getCSOpcode(2646 + n, 0);
            if (type == 62 && value >= 93 && value <= 98) {
                int line = value <= 95 ? 0 : 1, need = (value - 93) % 3 + 1;
                if (tier[line] < need) return "You need a " + (need == 1 ? "" : need == 2 ? "teak " : "mahogany ") + (line == 0 ? "eagle" : "demon") + " lectern" + (need == 3 ? "" : " or better") + " to make that tablet.";
            } else if (type == 61 && Native950QuestRegistry.implemented(value) && Native950QuestRegistry.status(p, value) != 2) {
                Native950QuestCatalog.Quest q = Native950QuestCatalog.get(value);
                return "You need to complete " + (q == null ? "a quest" : q.name) + " to make that tablet.";
            }
        }
        return null;
    }

    static List<Native950Production.Recipe> lecternRecipes(Player p, int lecternItem) {
        List<Native950Production.Recipe> out = new ArrayList<Native950Production.Recipe>();
        for (Native950MagicUtility.Tablet t : Native950MagicUtility.tablets().values()) {
            if (lecternRefusal(p, lecternItem, t.product) != null) continue;
            Item[] inputs = new Item[t.inputs.length]; for (int i = 0; i < inputs.length; i++) inputs[i] = new Item(t.inputs[i]);
            out.add(new Native950Production.Recipe(t.name, Skills.MAGIC, t.level, t.xp, Native950MagicUtility.LECTERN_ANIMATION, Native950Skilling.cadence(4),
                inputs, new Item[] { new Item(t.product, 1) }));
        }
        return out;
    }

    private static void study(final Player p, final Player owner, final WorldObject o, final Native950HousingCatalog.Furniture def, final int placement) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        int magic = p.getSkills().getLevel(Skills.MAGIC);
        for (final Native950Production.Recipe r : lecternRecipes(p, def.itemId)) {
            if (magic < r.level) continue;
            choices.add(new Native950ProductionMenu.Choice(r.label + " (level " + r.level + ")", r, n -> {
                if (!Native950HousingFurniture.ready(p, owner, o, placement)) return;
                p.getActionManager().setAction(new Native950ProductionAction(r, n) {
                    @Override protected boolean environment(Player actor) { return Native950HousingFurniture.ready(actor, owner, o, placement); }
                });
            }));
        }
        if (choices.isEmpty()) { p.sendMessage("You do not have the Magic level to make any tablets at this lectern."); return; }
        Native950HousingFurniture.menu(p, def.name, choices);
    }

    // ---------------------------------------------------------------- shelves and tool storage
    private static final int KETTLE = 7688, TEAPOT_CLAY = 7702, TEAPOT_WHITE = 7714, TEAPOT_GOLD = 7726, CUP_CLAY = 7728, CUP_WHITE = 7732, CUP_GOLD = 7735,
        BEER_GLASS = 7742, CAKE_TIN = 1887, BOWL = 1923, PIE_DISH = 2313, EMPTY_POT = 1931, CHEFS_HAT = 1949;
    /** Wiki "One of the following will be received" lists, per shelf/tool storage item. */
    private static final Map<Integer, int[]> TAKES = new LinkedHashMap<Integer, int[]>();
    static {
        TAKES.put(61981, new int[] { KETTLE, TEAPOT_CLAY, CUP_CLAY });
        TAKES.put(61983, new int[] { KETTLE, TEAPOT_CLAY, CUP_CLAY, BEER_GLASS });
        TAKES.put(61985, new int[] { KETTLE, TEAPOT_CLAY, CUP_CLAY, BEER_GLASS, CAKE_TIN });
        TAKES.put(61987, new int[] { KETTLE, TEAPOT_CLAY, CUP_CLAY, BEER_GLASS, CAKE_TIN, BOWL });
        TAKES.put(61989, new int[] { KETTLE, TEAPOT_WHITE, CUP_WHITE, BEER_GLASS, CAKE_TIN, BOWL, PIE_DISH });
        TAKES.put(61991, new int[] { KETTLE, TEAPOT_WHITE, CUP_WHITE, BEER_GLASS, CAKE_TIN, BOWL, PIE_DISH });
        TAKES.put(61993, new int[] { KETTLE, TEAPOT_WHITE, CUP_WHITE, BEER_GLASS, CAKE_TIN, BOWL, PIE_DISH, EMPTY_POT });
        TAKES.put(61995, new int[] { KETTLE, TEAPOT_GOLD, CUP_GOLD, BEER_GLASS, CAKE_TIN, BOWL, PIE_DISH, EMPTY_POT, CHEFS_HAT });
        TAKES.put(61997, new int[] { KETTLE, TEAPOT_GOLD, CUP_GOLD, BEER_GLASS, CAKE_TIN, BOWL, PIE_DISH, EMPTY_POT, CHEFS_HAT });
        TAKES.put(62041, new int[] { 8794, 2347, 1755, 1735 });
        TAKES.put(62043, new int[] { 1925, 946, 952, 590 });
        TAKES.put(62045, new int[] { 1757, 1785, 1733 });
        TAKES.put(62047, new int[] { 1595, 1597, 1592, 1599, 11065, 5523 });
        TAKES.put(62049, new int[] { 5341, 952, 5325, 5343, 5331, 5329 });
    }
    public static int[] takes(int furnitureItem) { int[] t = TAKES.get(furnitureItem); return t == null ? null : t.clone(); }

    private static void search(final Player p, final Player owner, final WorldObject o, final Native950HousingCatalog.Furniture def, final int placement) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        for (final int item : TAKES.get(def.itemId))
            choices.add(new Native950ProductionMenu.Choice("Take " + Native950Production.name(item).toLowerCase(Locale.ROOT), () -> {
                if (!Native950HousingFurniture.ready(p, owner, o, placement)) return;
                if (!Native950Skilling.giveItems(p, new Item[] { new Item(item, 1) })) p.sendMessage("You need a free backpack slot.");
            }));
        Native950HousingFurniture.menu(p, def.name, choices);
    }

    // ---------------------------------------------------------------- clocks and telescopes
    private static boolean clock(int item) { return item >= 62077 && item <= 62083 || item == 62493 || item == 62495; }
    private static boolean telescope(int item) { return item == 62199 || item == 62201 || item == 62203; }
    /** Historical error margins of the house telescopes (wooden 24, teak 9 per the wiki, mahogany 2 minutes). */
    static int telescopeMargin(int item) { return item == 62199 ? 24 : item == 62201 ? 9 : 2; }

    static String clockText(long millis) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC")); c.setTimeInMillis(millis);
        int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
        return String.format(Locale.ROOT, "The clock reads %02d:%02d (game time).", h, m);
    }

    /** Zaros altar (furniture) "Switch": swaps the prayer book (wiki: it swaps prayer books and the Ancient/standard
     * spellbooks; only the standard spellbook exists natively, so the spellbook half is refused). Curses follow the
     * standing quest rule (The Temple at Senntisten enforced once native). */
    static void zarosSwitch(Player p) {
        boolean curses = !p.getPrayer().isAncientCurses();
        if (curses) { String gate = Native950HousingPortals.questRefusal(p, "The Temple at Senntisten"); if (gate != null) { p.sendMessage(gate); return; } }
        p.getPrayer().setPrayerBook(curses);
        p.sendMessage(curses ? "You feel a strange drain upon your prayer as the altar grants you the ancient curses." : "You return to your normal prayers.");
    }

    // ---------------------------------------------------------------- crystal ball / crystal of power
    /** Element order air, water, earth, fire: elemental staves, battlestaves, mystic staves, runes. */
    private static final int[][] STAVES = { { 1381, 1383, 1385, 1387 }, { 1397, 1395, 1399, 1393 }, { 1405, 1403, 1407, 1401 } };
    private static final int[] RUNES = { 556, 555, 557, 554 };
    private static final String[] ELEMENTS = { "air", "water", "earth", "fire" };
    static int[] staff(int item) { for (int t = 0; t < 3; t++) for (int e = 0; e < 4; e++) if (STAVES[t][e] == item) return new int[] { t, e }; return null; }
    /** Wiki: the crystal ball converts elemental staves for free; the crystal of power also converts battlestaves (100
     * runes of the new element) and mystic staves (1,000 runes). */
    static boolean convertStaff(final Player p, final Player owner, final WorldObject o, final int placement, final boolean power, final int slot, final int item) {
        final int[] kind = staff(item);
        if (kind == null) return false;
        if (kind[0] > 0 && !power) { p.sendMessage("The crystal ball can only attune elemental staves; a crystal of power is needed for that staff."); return true; }
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        for (int e = 0; e < 4; e++) {
            if (e == kind[1]) continue; final int element = e; final int cost = kind[0] == 0 ? 0 : kind[0] == 1 ? 100 : 1000;
            choices.add(new Native950ProductionMenu.Choice("Change it to " + ELEMENTS[e] + (cost == 0 ? "" : " (" + cost + " " + ELEMENTS[e] + " runes)"), () -> {
                if (!Native950HousingFurniture.ready(p, owner, o, placement)) return;
                Item[] consumed = cost == 0 ? new Item[] { new Item(item, 1) } : new Item[] { new Item(item, 1), new Item(RUNES[element], cost) };
                if (!Native950Skilling.exchange(p, consumed, new Item[] { new Item(STAVES[kind[0]][element], 1) })) { p.sendMessage(cost == 0 ? "The staff has changed." : "You need " + cost + " " + ELEMENTS[element] + " runes to attune that staff."); return; }
                p.sendMessage("The staff shimmers and becomes attuned to " + ELEMENTS[element] + ".");
            }));
        }
        Native950HousingFurniture.menu(p, "Attune the staff to which element?", choices);
        return true;
    }
    static boolean useItem(Player p, Player owner, WorldObject o, Native950HousingCatalog.Furniture def, Native950HousingState.Furniture placed, int slot, int item) {
        if (def.itemId == 62195 || def.itemId == 62197) return convertStaff(p, owner, o, placed.id, def.itemId == 62197, slot, item);
        return false;
    }

    /** Dispatch; false when the furniture is not one of these services. */
    static boolean interact(Player p, Player owner, WorldObject o, Native950HousingCatalog.Furniture def, Native950HousingState.Furniture placed, String label) {
        if (lectern(def.itemId) && "Study".equals(label)) { study(p, owner, o, def, placed.id); return true; }
        if (def.itemId == 62489 && "Switch".equals(label)) { if (Native950HousingFurniture.ready(p, owner, o, placed.id)) Native950MagicBooks.zarosAltar(p, () -> zarosSwitch(p)); return true; } // SKILLS11 magic: prayer book or spellbook
        if (TAKES.containsKey(def.itemId) && "Search".equals(label)) { search(p, owner, o, def, placed.id); return true; }
        if (clock(def.itemId) && ("Read".equals(label) || "Check".equals(label))) { p.sendMessage(clockText(com.rs.utils.Utils.currentTimeMillis())); return true; }
        if (telescope(def.itemId) && "Observe".equals(label)) {
            Native950DndShootingStar star = Native950DndShootingStar.live();
            p.sendMessage(star == null ? "The sky is clear; no shooting star can be tracked right now." : star.trackerLine() + " (to within " + telescopeMargin(def.itemId) + " minutes)");
            return true;
        }
        return false;
    }
}
