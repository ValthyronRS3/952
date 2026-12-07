package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * big8 PASS 2 (arc): customising the claimed uncharted isle (RS3 wiki <i>Uncharted Isles</i> "Customising an island",
 * <i>Deck chair</i>, <i>Tortle portal (Uncharted Isles)</i>; the cache's items, their param 5855 locs and the locs'
 * options).
 *
 * <p>"Once a player has claimed an island, they are able to add decorations to it. Items to customise the player's
 * island may be bought from Boni's Waiko Reward Shop." Each customisation item's "Place" stands its loc on the claimed
 * isle beside the player; the loc's "Take" gives the item back. What stands there is kept with the claim (tag 65) and
 * rebuilt on every claimed-island voyage; "All customisations on previously claimed uncharted isles are lost if they
 * are not reclaimed when the player claims a new uncharted isle." Items -> locs: deck chair 37782 -> 104045 (blue
 * 104046: "It can be recoloured blue"), hammock 37779 -> 104042, awning 37786 -> 104049, anchors 37789 -> 104052,
 * cannon 37787 -> 104050, telescope 37788 -> 104051, tortle portal 38746 -> 104719, terracotta statue 37785 -> 104048,
 * azure globe 37784 -> 104047, moai 37780 -> 104043, house 37781 -> 104044; the planted claim flag stands as 104040
 * [Take]. Options: deck chair Sit / Recolour, hammock Rest, house Enter ("A building that allows one-way travel to your
 * player-owned house"), tortle portal Activate ("Players may use either these tortle portals to either tortleport to the
 * other one, or to Halia (divine merchant)"), Take on every one.
 *
 * <p>ASSUMPTIONS (the wiki gives none): one of each customisation stands at a time (two tortle portals: "limited to a
 * pair of tortle portals", the shop row's hint); it stands on the nearest free land beside the player; Sit and Rest are
 * messages (no native seat pose or time-of-day skybox - the hammock "Sleep in it to advance the time of day"); taking
 * the flag down gives it back and gives up the claim, and only once every customisation has been taken. Not built: the
 * moai's "Talk to" (no transcript).
 */
final class Native950ArcIsland {
    static final int FLAG_LOC = 104040, CHAIR_RED = 104045, CHAIR_BLUE = 104046, HAMMOCK = 104042, HOUSE = 104044, PORTAL = 104719;
    static final int DECK_CHAIR_ITEM = 37782, PORTAL_ITEM = 38746;
    /** {item, loc} - the cache's param 5855 on each customisation item (checked by {@link #verifyCacheBindings}). */
    static final int[][] ITEMS = {{37782, 104045}, {37779, 104042}, {37786, 104049}, {37789, 104052}, {37787, 104050}, {37788, 104051},
            {38746, 104719}, {37785, 104048}, {37784, 104047}, {37780, 104043}, {37781, 104044}};
    static final int LOC_PARAM = 5855;

    private Native950ArcIsland() { }

    static int[] itemIds() { int[] out = new int[ITEMS.length]; for (int i = 0; i < ITEMS.length; i++) out[i] = ITEMS[i][0]; return out; }

    static int[] objectIds() {
        int[] out = new int[ITEMS.length + 2];
        for (int i = 0; i < ITEMS.length; i++) out[i] = ITEMS[i][1];
        out[ITEMS.length] = CHAIR_BLUE; out[ITEMS.length + 1] = FLAG_LOC;
        return out;
    }

    static int locFor(int item) { for (int[] r : ITEMS) if (r[0] == item) return r[1]; return -1; }

    static int itemFor(int loc) {
        if (loc == CHAIR_BLUE) return DECK_CHAIR_ITEM;
        if (loc == FLAG_LOC) return Native950ArcUncharted.CLAIM_FLAG;
        for (int[] r : ITEMS) if (r[1] == loc) return r[0];
        return -1;
    }

    static boolean isLoc(int id) { return itemFor(id) > 0; }

    /** Every customisation item's param 5855 names the loc this class places. */
    static void verifyCacheBindings() {
        for (int[] r : ITEMS) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(r[0]);
            Object loc = d.clientScriptData == null ? null : d.clientScriptData.get(LOC_PARAM);
            if (!(loc instanceof Integer) || (Integer) loc != r[1] || !"Place".equalsIgnoreCase(d.inventoryOptions[2]))
                throw new IllegalStateException("customisation " + r[0] + " param " + LOC_PARAM + " = " + loc + ", expected " + r[1]);
        }
        Object flag = ItemDefinitions.getItemDefinitions(Native950ArcUncharted.CLAIM_FLAG).clientScriptData.get(LOC_PARAM);
        if (!(flag instanceof Integer) || (Integer) flag != FLAG_LOC) throw new IllegalStateException("claim island flag param " + LOC_PARAM + " = " + flag);
    }

    static int limit(int item) { return item == PORTAL_ITEM ? 2 : 1; }

    /** How many of an item's locs stand on the claimed island (a recoloured deck chair counts as one). */
    static int standing(Native950ArcState s, int item) {
        int n = 0;
        for (int[] d : s.decor) if (itemFor(d[0]) == item) n++;
        return n;
    }

    // ------------------------------------------------------------------ placing

    static boolean handlesItem(int id, String option) { return locFor(id) > 0 && "Place".equalsIgnoreCase(option); }

    /** The nearest free footprint beside the player for {@code loc}: its local south-west tile, or null. */
    static int[] spot(Player p, Native950ArcUncharted.Visit v, int loc) {
        ObjectDefinitions def = ObjectDefinitions.getObjectDefinitions(loc);
        int w = Math.max(1, def.sizeX), h = Math.max(1, def.sizeY);
        WorldTile base = v.instance.localTile(0, 0, 0);
        for (int r = 1; r <= 6; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            int x = p.getX() + dx, y = p.getY() + dy;
            boolean ok = x - base.getX() >= 0 && y - base.getY() >= 0 && x - base.getX() + w <= 64 && y - base.getY() + h <= 64;
            for (int i = 0; ok && i < w; i++) for (int j = 0; ok && j < h; j++) {
                int tx = x + i, ty = y + j;
                WorldTile t = new WorldTile(tx, ty, p.getPlane());
                ok = !(tx == p.getX() && ty == p.getY()) && World.isFloorFree(p.getPlane(), tx, ty, 1)
                        && World.getStandartObject(t) == null && World.getObjectWithSlot(t, com.rs.game.Region.OBJECT_SLOT_FLOOR) == null;
            }
            if (ok) return new int[]{x - base.getX(), y - base.getY()};
        }
        return null;
    }

    /** "Place" on a customisation item: it stands beside the player on their claimed island. */
    static boolean place(Player p, int slot, int item) {
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(p);
        if (v == null || !v.plan.claimed) { p.sendMessage("You can only place that on your claimed island."); return false; }
        Native950ArcState s = Native950ArcState.get(p);
        String name = ItemDefinitions.getItemDefinitions(item).getName();
        if (standing(s, item) >= limit(item)) { p.sendMessage(limit(item) > 1 ? "You already have a pair of tortle portals on your island." : "You already have a " + name.toLowerCase() + " on your island."); return false; }
        int loc = locFor(item);
        int[] at = spot(p, v, loc);
        if (at == null) { p.sendMessage("There isn't enough room to place that here."); return false; }
        if (!Native950Skilling.exchangeSlot(p, slot, item, 1, new Item[0])) return false;
        int[] d = {loc, at[0], at[1], 0};
        s.decor.add(d); s.save(p);
        v.plan.decor.add(d.clone());
        World.spawnObject(new WorldObject(loc, 10, 0, v.instance.localTile(at[0], at[1], p.getPlane())));
        p.sendMessage("You place the " + name.toLowerCase() + " on your island.");
        return true;
    }

    // ------------------------------------------------------------------ the placed locs

    /** Options: 1 Sit/Rest/Enter/Activate, 2 Recolour (deck chair), 3 Take. The moai's "Talk to" is not built. */
    static boolean acceptsObject(WorldObject o, int option) {
        if (o == null || !isLoc(o.getId())) return false;
        int id = o.getId();
        if (option == 3) return true;
        if (option == 1) return id == CHAIR_RED || id == CHAIR_BLUE || id == HAMMOCK || id == HOUSE || id == PORTAL;
        return option == 2 && (id == CHAIR_RED || id == CHAIR_BLUE);
    }

    static void use(Player p, WorldObject o, int option) {
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(p);
        if (v == null || !v.plan.claimed) { p.sendMessage("That belongs to someone else's island."); return; }
        int id = o.getId();
        if (option == 3) { take(p, v, o); return; }
        if (option == 2) { recolour(p, v, o); return; }
        switch (id) {
            case CHAIR_RED: case CHAIR_BLUE: p.faceObject(o); p.sendMessage("You kick back in the deck chair and enjoy the sun."); return;
            case HAMMOCK: p.faceObject(o); p.sendMessage("You rest in the hammock for a while."); return;
            case HOUSE: enterHouse(p); return;
            case PORTAL: portal(p, v, o); return;
            default:
        }
    }

    /** The state row for a placed loc (by its local tile), or -1. */
    private static int row(Native950ArcState s, Native950ArcUncharted.Visit v, WorldObject o) {
        WorldTile base = v.instance.localTile(0, 0, 0);
        int lx = o.getX() - base.getX(), ly = o.getY() - base.getY();
        for (int i = 0; i < s.decor.size(); i++) { int[] d = s.decor.get(i); if (d[0] == o.getId() && d[1] == lx && d[2] == ly) return i; }
        return -1;
    }

    private static void take(Player p, Native950ArcUncharted.Visit v, WorldObject o) {
        Native950ArcState s = Native950ArcState.get(p);
        int at = row(s, v, o);
        if (at < 0) return;
        int item = itemFor(o.getId());
        if (o.getId() == FLAG_LOC) { takeFlag(p, v, o); return; }
        if (!p.getInventory().hasFreeSlots()) { p.sendMessage("You don't have enough backpack space."); return; }
        s.decor.remove(at); s.save(p);
        v.plan.decor.removeIf(d -> d[0] == o.getId() && d[1] == o.getX() - v.instance.localTile(0, 0, 0).getX() && d[2] == o.getY() - v.instance.localTile(0, 0, 0).getY());
        World.removeObject(o);
        Native950Skilling.giveItem(p, item, 1);
        p.sendMessage("You take the " + ItemDefinitions.getItemDefinitions(item).getName().toLowerCase() + ".");
    }

    /** ASSUMPTION: taking the flag down gives up the claim, once the customisations are back in the backpack. */
    private static void takeFlag(Player p, Native950ArcUncharted.Visit v, WorldObject o) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.decor.size() > 1) { p.sendMessage("Take your customisations back before you take down your flag."); return; }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                box("Take down your flag? This island will no longer be yours."),
                menu("Take down the flag?", new String[]{"Yes.", "No."}, new List[]{steps(perform(() -> {
                    Native950ArcState st = Native950ArcState.get(p);
                    if (Native950ArcUncharted.visit(p) != v || st.decor.size() > 1 || !p.getInventory().hasFreeSlots()) { p.sendMessage("You can't take the flag down now."); return; }
                    st.claimSeed = 0; st.claimShape = 0; st.claimChestOpened = false; st.claimStock.clear(); st.decor.clear(); st.save(p);
                    v.plan.claimed = false; v.plan.decor.clear();
                    World.removeObject(o);
                    Native950Skilling.giveItem(p, Native950ArcUncharted.CLAIM_FLAG, 1);
                    p.sendMessage("You take down your flag. This island is no longer yours.");
                })), steps(END)})), () -> Native950ArcUncharted.visit(p) == v));
    }

    private static void recolour(Player p, Native950ArcUncharted.Visit v, WorldObject o) {
        Native950ArcState s = Native950ArcState.get(p);
        int at = row(s, v, o);
        if (at < 0) return;
        int next = o.getId() == CHAIR_RED ? CHAIR_BLUE : CHAIR_RED;
        int[] d = s.decor.get(at);
        for (int[] pd : v.plan.decor) if (pd[0] == d[0] && pd[1] == d[1] && pd[2] == d[2]) pd[0] = next;
        d[0] = next; s.save(p);
        World.removeObject(o);
        World.spawnObject(new WorldObject(next, o.getType(), o.getRotation(), o));
        p.sendMessage(next == CHAIR_BLUE ? "You recolour the deck chair blue." : "You recolour the deck chair red.");
    }

    /** "One-way travel to your player-owned house": off the island, then into the house. */
    static void enterHouse(Player p) {
        if (!Native950HousingState.get(p).owned) { p.sendMessage("You don't have a house to travel to."); return; }
        String refusal = Native950ArcTravel.refusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        Native950ArcUncharted.depart(p);
        p.sendMessage("You step through the door and find yourself at home.");
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() { if (Native950Instances.of(p) == null && p.isActive() && !p.hasFinished()) Native950Housing.enter(p, false); }
        }, 2);
    }

    /** "Tortleport to the other one, or to Halia (divine merchant)". */
    static void portal(Player p, Native950ArcUncharted.Visit v, WorldObject o) {
        Native950ArcState s = Native950ArcState.get(p);
        WorldTile base = v.instance.localTile(0, 0, 0);
        WorldTile other = null;
        for (int[] d : s.decor) if (d[0] == PORTAL && (base.getX() + d[1] != o.getX() || base.getY() + d[2] != o.getY())) other = v.instance.localTile(d[1], d[2], o.getPlane());
        final WorldTile pair = other;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
            if (pair != null) { labels.add("The other tortle portal."); branches.add(steps(perform(() -> {
                WorldTile to = Native950ArcPortals.beside(pair);
                p.stopAll(); p.useStairs(-1, to, 1, 2, "The portal carries you across the island.");
            }))); }
            labels.add("Halia, the divine merchant."); branches.add(steps(perform(() -> Native950ArcPortals.activate(p, Native950ArcPortals.FORT))));
            labels.add("Stay here."); branches.add(steps(END));
            return steps(menu("Tortleport to:", labels.toArray(new String[0]), branches.toArray(new List[0])));
        }, () -> Native950ArcUncharted.visit(p) == v));
    }
}
