package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/**
 * Room floor styles (RS3 wiki Build mode > Floor styles, added 27 July 2026) and the estate agent's default exit
 * location service (wiki House portal / Template:POH Portal Locations).
 *
 * <p>Each DB369 room row names two cache enums (solid floor and the floor with the staircase opening) whose keys 0..13
 * are the 14 floor styles. The key-to-style mapping below comes from each key's floor loc retexture material and its
 * diffuse texture (paired cache index 26 material -> index 53 texture): key0 wood planks (texture19013), key6/key7 the
 * same plank texture 39894 lightened (teak) and darkened (mahogany), key8/key13 light and dark herringbone
 * (43844/43845), key11 straw (43843), key12 mud (27533), key9 black/white kitchen checker (40433), key10 octagon temple
 * tiles (43841), key2 terracotta squares (37845), key3 grey and key4 red flagstone (31180/18552), key5 rectangular
 * paving (12236) and key1 dark stone square slabs (40435).
 */
public final class Native950HousingCosmetics {
    private Native950HousingCosmetics() { }

    public static final class FloorStyle {
        public final int key, price, level, planItem;
        public final String name, quest;
        FloorStyle(int key, String name, int price, int level, String quest, int planItem) {
            this.key = key; this.name = name; this.price = price; this.level = level; this.quest = quest; this.planItem = planItem;
        }
    }
    public static final int TERRACOTTA_PLANS = 63491, TEMPLE_PLANS = 63492;
    /** Wiki table order (Build mode > Floor styles), with price, level and other requirement. */
    private static final FloorStyle[] FLOORS = {
        new FloorStyle(0, "Wood plank", 5000, 1, null, 0),
        new FloorStyle(6, "Teak plank", 10000, 35, null, 0),
        new FloorStyle(7, "Mahogany plank", 15000, 70, null, 0),
        new FloorStyle(8, "Herringbone light", 15000, 80, "Plague's End", 0),
        new FloorStyle(13, "Herringbone dark", 15000, 80, "Plague's End", 0),
        new FloorStyle(5, "Paving stone", 15000, 10, null, 0),
        new FloorStyle(3, "Grey flagstone", 15000, 20, null, 0),
        new FloorStyle(4, "Red flagstone", 15000, 30, null, 0),
        new FloorStyle(1, "Dark stone slabs", 15000, 50, "Love Story", 0),
        new FloorStyle(2, "Terracotta paving", 15000, 65, null, TERRACOTTA_PLANS),
        new FloorStyle(9, "Kitchen tile", 15000, 60, "Recipe for Disaster", 0),
        new FloorStyle(10, "Temple tile", 15000, 75, null, TEMPLE_PLANS),
        new FloorStyle(11, "Straw", 5000, 1, null, 0),
        new FloorStyle(12, "Mud", 5000, 5, null, 0),
    };
    public static List<FloorStyle> floorStyles() { return Collections.unmodifiableList(Arrays.asList(FLOORS)); }
    public static FloorStyle floorStyle(int key) { for (FloorStyle f : FLOORS) if (f.key == key) return f; return null; }

    static String planCounter(int item) { return "floorplan_" + item; }
    public static boolean learnedPlan(Player p, int item) { return Native950HousingState.get(p).counter(planCounter(item)) > 0; }

    public static String floorRefusal(Player p, FloorStyle style) {
        if (style == null) return "That floor style is not available.";
        if (Native950Housing.level(p) < style.level) return "You need a Construction level of " + style.level + " for the " + style.name.toLowerCase(Locale.ROOT) + " floor.";
        String quest = Native950HousingPortals.questRefusal(p, style.quest);
        if (quest != null) return quest;
        if (style.planItem > 0 && !learnedPlan(p, style.planItem))
            return "You need to learn the " + style.name.toLowerCase(Locale.ROOT) + " floor plans first.";
        return null;
    }

    /** Build mode > Edit this room's floor. */
    public static void floorMenu(final Player p, final int roomId) {
        if (!Native950Housing.building(p)) return;
        Native950HousingState.Room room = Native950HousingState.get(p).room(roomId);
        if (room == null) return;
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final FloorStyle style : FLOORS) {
            String label = style.name + (style.key == room.floorStyle ? " (current)" : " - " + String.format(Locale.ROOT, "%,d", style.price) + " coins"
                + (floorRefusal(p, style) == null ? "" : ", level " + style.level + (style.quest == null ? "" : ", " + style.quest) + (style.planItem > 0 ? ", floor plans" : "")));
            list.add(new Native950ProductionMenu.Choice(label, () -> setFloor(p, roomId, style.key)));
        }
        Native950HousingFurniture.menu(p, "Choose a floor style for this room", list);
    }

    public static boolean setFloor(Player p, int roomId, int key) {
        if (p == null || !Native950Housing.building(p)) return false;
        Native950HousingState s = Native950HousingState.get(p);
        Native950HousingState.Room room = s.room(roomId);
        FloorStyle style = floorStyle(key);
        if (room == null || style == null) return false;
        if (room.floorStyle == key) { p.sendMessage("This room already has that floor."); return false; }
        String reason = floorRefusal(p, style);
        if (reason != null) { p.sendMessage(reason); return false; }
        if (!Native950Housing.commitPaid(p, s, s.putRoom(room.withFloor(key)), style.price)) return false;
        p.sendMessage("The room's floor is now " + style.name.toLowerCase(Locale.ROOT) + ".");
        return true;
    }

    /** "Floor plans: ..." items: Learn consumes the plans and unlocks the floor style permanently. */
    public static boolean handlesPlan(int item, String option) {
        return (item == TERRACOTTA_PLANS || item == TEMPLE_PLANS) && ("Learn".equalsIgnoreCase(option) || "Read".equalsIgnoreCase(option));
    }
    public static void learnPlan(Player p, int slot, int item) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != item || !handlesPlan(item, "Learn")) return;
        Native950HousingState s = Native950HousingState.get(p);
        if (s.counter(planCounter(item)) > 0) { p.sendMessage("You already know these floor plans."); return; }
        if (!Native950Housing.commit(p, s, s.withCounter(planCounter(item), 1), new Item[] { new Item(item, 1) }, new Item[0], false)) return;
        p.sendMessage("You learn the " + (item == TERRACOTTA_PLANS ? "terracotta paving" : "temple tile") + " floor plans.");
    }

    /** Estate agent: move the default exit location (fee and requirements per portal). */
    public static void exitLocationMenu(final Player p) {
        Native950HousingState s = Native950HousingState.get(p);
        if (!s.owned) { p.sendMessage("You need a house before you can choose where it leads."); return; }
        Native950HousingPortals.Portal current = Native950HousingPortals.defaultExit(p);
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final Native950HousingPortals.Portal portal : Native950HousingPortals.all()) {
            String label = portal.name + (portal == current ? " (current)" : " - " + String.format(Locale.ROOT, "%,d", portal.fee) + " coins"
                + (Native950HousingPortals.refusal(p, portal) == null ? "" : ", level " + portal.level + (portal.quest == null ? "" : ", " + portal.quest)));
            list.add(new Native950ProductionMenu.Choice(label, () -> setDefaultExit(p, portal)));
        }
        Native950HousingFurniture.menu(p, "Choose your default house portal", list);
    }
    public static boolean setDefaultExit(Player p, Native950HousingPortals.Portal portal) {
        Native950HousingState s = Native950HousingState.get(p);
        if (!s.owned || portal == null) return false;
        if (Native950HousingPortals.defaultExit(p) == portal) { p.sendMessage("Your house already leads to " + portal.name + "."); return false; }
        String reason = Native950HousingPortals.refusal(p, portal);
        if (reason != null) { p.sendMessage(reason); return false; }
        // No native elite Varrock achievements exist, so the half-price fee is never available.
        if (!Native950Housing.commitPaid(p, s, s.withCounter("portal_default", portal.index + 1), portal.fee)) return false;
        p.sendMessage("Your house portal now leads out to " + portal.name + ".");
        return true;
    }
}
