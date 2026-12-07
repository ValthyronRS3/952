package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS15 cooking: the Cooking system module (module id 203, the cooking agent's reserved id; save budget 0 - brewing
 * state lives in feature tag {@value Native950CookingBrewing#TAG}, not tag 40). It only routes: the two breweries' vats,
 * barrels, valves and apple barrels (multiloc forms drawn per player), the brewers Blandebir and Metarialus, the Port
 * Phasmatys brewer's placement (RS3 wiki NPC map: mapID 41 3680,9886 = world 3680,9958 - the vat pin 3679,9889 sits at the
 * placed vat 3679,9961, so the mapID-41 offset is +72) and the login/arrival varbit publication. All logic is in
 * {@link Native950CookingBrewing}.
 */
final class Native950BSysCooking implements Native950BossModule {
    static final String KEY = "sys:cooking";

    /** {npc, x, y, plane}: brewers the 910 spawn data does not place (Blandebir is placed by the Keldagrim table). */
    static final int[][] NPCS = {{Native950CookingBrewing.METARIALUS, 3680, 9958, 0}};
    private static final List<NPC> placed = new ArrayList<NPC>();

    @Override public String key() { return KEY; }

    @Override public int[] objectIds() {
        return new int[]{Native950CookingBrewing.VAT_KELDAGRIM, Native950CookingBrewing.VAT_PHASMATYS, Native950CookingBrewing.BARREL_KELDAGRIM,
                Native950CookingBrewing.BARREL_PHASMATYS, Native950CookingBrewing.VALVE_KELDAGRIM, Native950CookingBrewing.VALVE_PHASMATYS,
                Native950CookingBrewing.APPLE_BARREL, Native950CookingSpitRoast.SPIT};
    }

    @Override public int[] npcIds() {
        int[] restaurant = Native950CookingGnomeRestaurant.npcIds();
        int[] ids = java.util.Arrays.copyOf(restaurant, restaurant.length + 4);
        ids[restaurant.length] = Native950CookingBrewing.BLANDEBIR; ids[restaurant.length + 1] = Native950CookingBrewing.METARIALUS;
        ids[restaurant.length + 2] = Native950CookingGnomeTraining.ALUFT; ids[restaurant.length + 3] = Native950CookingGnomeTraining.BLURBERRY;
        return ids;
    }

    // ---- drinking the brewed ales (glasses, kegs) and the gnome cocktails (Native950CookingDrinks)
    @Override public int[] itemIds() {
        int[] drinks = Native950CookingDrinks.ids(), ids = java.util.Arrays.copyOf(drinks, drinks.length + 2);
        ids[drinks.length] = Native950CookingGnomeRestaurant.BOX; ids[drinks.length + 1] = Native950CookingGnomeRestaurant.TOKEN;
        return ids;
    }
    @Override public boolean handlesItem(Player p, int id, String option) { return Native950CookingDrinks.handles(id, option) || Native950CookingGnomeRestaurant.handlesItem(id, option); }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (Native950CookingGnomeRestaurant.handlesItem(id, option)) { Native950CookingGnomeRestaurant.item(p, slot, id, option); return; }
        if (!Native950CookingDrinks.handles(id, option)) return;
        String refusal = Native950CookingDrinks.drink(p, slot, id);
        if (refusal != null) p.sendMessage(refusal);
    }

    // ---- multiloc forms: the client clicks the form its varbit shows
    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null || p == null) return false;
        int id = o.getId();
        if (id == Native950CookingSpitRoast.SPIT) { // the spit-roast multiloc: the form of this player's varbit 10469
            int[] tf = o.getDefinitions().transforms; int v = p.getVarsManager().getBitValue(Native950CookingSpitRoast.VARBIT);
            return tf != null && v >= 0 && v < tf.length && tf[v] == clickedId;
        }
        if (id != Native950CookingBrewing.VAT_KELDAGRIM && id != Native950CookingBrewing.VAT_PHASMATYS
                && id != Native950CookingBrewing.BARREL_KELDAGRIM && id != Native950CookingBrewing.BARREL_PHASMATYS) return false;
        int shown = Native950CookingBrewing.shownForm(p, o);
        return shown > 0 && shown == clickedId;
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || p == null) return false;
        int id = o.getId();
        if (id == Native950CookingBrewing.VAT_KELDAGRIM || id == Native950CookingBrewing.VAT_PHASMATYS) return option == 1;
        if (id == Native950CookingBrewing.BARREL_KELDAGRIM || id == Native950CookingBrewing.BARREL_PHASMATYS) return option == 1 || option == 2;
        if (id == Native950CookingBrewing.VALVE_KELDAGRIM || id == Native950CookingBrewing.VALVE_PHASMATYS) return option == 1;
        return id == Native950CookingBrewing.APPLE_BARREL && option == 1;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        int id = o.getId();
        if (id == Native950CookingBrewing.VAT_KELDAGRIM || id == Native950CookingBrewing.VAT_PHASMATYS) Native950CookingBrewing.useVat(p, o);
        else if (id == Native950CookingBrewing.BARREL_KELDAGRIM || id == Native950CookingBrewing.BARREL_PHASMATYS) {
            com.rs.cache.loaders.ObjectDefinitions shown = com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(Native950CookingBrewing.shownForm(p, o));
            String op = shown == null || shown.options == null || option > shown.options.length ? null : shown.options[option - 1];
            if (op != null) Native950CookingBrewing.barrelOption(p, o, op);
        } else if (id == Native950CookingBrewing.VALVE_KELDAGRIM || id == Native950CookingBrewing.VALVE_PHASMATYS) Native950CookingBrewing.turnValve(p, o);
        else if (id == Native950CookingBrewing.APPLE_BARREL) Native950CookingBrewing.useAppleBarrel(p, o);
    }

    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (o == null) return false;
        int id = o.getId();
        if (id == Native950CookingBrewing.BARREL_KELDAGRIM || id == Native950CookingBrewing.BARREL_PHASMATYS)
            return itemId == Native950CookingBrewing.BEER_GLASS || itemId == Native950CookingBrewing.CALQUAT_KEG;
        if (id == Native950CookingBrewing.APPLE_BARREL) return itemId == Native950CookingBrewing.COOKING_APPLE || itemId == Native950CookingBrewing.BUCKET;
        return Native950CookingSpitRoast.accepts(o, itemId);
    }

    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId)) return;
        if (o.getId() == Native950CookingBrewing.APPLE_BARREL) Native950CookingBrewing.useAppleBarrel(p, o);
        else if (o.getId() == Native950CookingSpitRoast.SPIT) Native950CookingSpitRoast.use(p, o, itemId);
        else Native950CookingBrewing.collect(p, o, itemId);
    }

    // ---- the brewers
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (Native950CookingGnomeRestaurant.handlesNpc(p, n, option)) return true; // a Gnome Restaurant delivery to this customer
        if (Native950CookingGnomeRestaurant.isGianne(n)) return talkTo(n, option);
        if (Native950CookingGnomeTraining.handlesNpc(n, option)) return true; // the gnome cooking tutorials
        if (n == null || (n.getId() != Native950CookingBrewing.BLANDEBIR && n.getId() != Native950CookingBrewing.METARIALUS)) return false;
        String op;
        try { op = n.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return false; }
        return op != null && op.trim().equalsIgnoreCase("Talk to");
    }

    private static boolean talkTo(NPC n, int option) {
        try { String op = n.getNative950MenuOption(option); return op != null && op.trim().equalsIgnoreCase("Talk to"); } catch (RuntimeException unavailable) { return false; }
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (Native950CookingGnomeRestaurant.handlesNpc(p, n, option)) Native950CookingGnomeRestaurant.deliver(p, n);
        else if (Native950CookingGnomeRestaurant.isGianne(n) && talkTo(n, option)) Native950CookingGnomeRestaurant.talk(p, n);
        else if (Native950CookingGnomeTraining.handlesNpc(n, option)) Native950CookingGnomeTraining.talk(p, n);
        else if (handlesNpc(p, n, option)) Native950CookingBrewing.talk(p, n);
    }

    @Override public synchronized int populateRegion(int region) {
        int count = 0;
        for (int[] row : NPCS) {
            if (((row[1] >> 6) << 8 | (row[2] >> 6)) != region) continue;
            boolean have = false;
            for (NPC n : placed) if (!n.hasFinished() && n.getId() == row[0]) have = true;
            if (have) continue;
            NPC npc = NPC.createNative950Diagnostic(row[0], new WorldTile(row[1], row[2], row[3]));
            Native950World.getInstance().addAuthoredNpc(npc, null, 0);
            placed.add(npc); count++;
        }
        return count;
    }

    @Override public synchronized boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (int[] row : NPCS) if (row[0] == npcId && row[1] == x && row[2] == y && row[3] == plane) return true;
        return false;
    }

    @Override public synchronized void worldCleared() { placed.clear(); }

    // ---- the client draws every vat and barrel from this player's varbits
    @Override public void onLogin(Player p) { Native950CookingBrewing.publish(p); }

    @Override public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        if (p == null) return;
        int now = p.getRegionId(), before = ((fromX >> 6) << 8) | (fromY >> 6);
        if (now == before && p.getPlane() == fromPlane) return;
        for (WorldTile vat : Native950CookingBrewing.VAT_TILE) if (vat.getRegionId() == now) { Native950CookingBrewing.publish(p); return; }
    }

    @Override public WorldTile devTile() { return new WorldTile(2916, 10194, 1); }

    @Override public String describe(Player p) {
        Native950CookingBrewing.State s = Native950CookingBrewing.state(p);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.vats.length; i++) out.append(i == 0 ? "keldagrim " : " phasmatys ").append(Native950CookingBrewing.lookIn(s.vats[i], Native950CookingBrewing.clock.getAsLong()))
                .append(' ').append(Native950CookingBrewing.check(s.vats[i]));
        return out.toString();
    }
}
