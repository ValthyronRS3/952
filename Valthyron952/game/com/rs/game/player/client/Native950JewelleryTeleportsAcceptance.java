package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * DIALOGUE-UI: teleport jewellery on the retail 720 "Select an option" window. Every input is an encrypted client
 * packet through the real router: backpack Rub opens the window (no chat options), its rows are the wiki
 * screenshots', a row teleports and spends exactly one charge, Nowhere and the frame's X close without travelling, a
 * stale row cannot travel, worn destination options teleport directly, the games necklace crumbles, the Wilderness
 * limits differ (30 for dragonstone, 20 for the games necklace) and the slayer ring and cape use the same window.
 */
public final class Native950JewelleryTeleportsAcceptance {
    static int checks, inputs;
    static void check(boolean ok, String what) { checks++; if (!ok) throw new AssertionError(what); }

    static List<String> rows(Player p) {
        Native950OptionSelector.View v = Native950OptionSelector.view(p);
        List<String> out = new ArrayList<>();
        if (v == null) return out;
        for (int shown = 0; shown < v.count(); shown++) { Native950OptionSelector.Row r = v.row(shown); out.add(r == null ? Native950OptionSelector.MORE : r.label); }
        return out;
    }
    static void reset(Native950QuestTestFixture f) {
        Native950InventionScreens.closeAll(f.player); f.player.getControlerManager().removeControlerWithoutCheck(); f.player.unlock(); f.player.stopAll();
        f.player.setCanPvp(false); f.player.setTeleBlockDelay(0);
        for (int s = 0; s < 19; s++) f.player.getEquipment().getItems().set(s, null);
        f.player.getEquipment().refresh();
        f.clearInventory(); f.move(3217, 3258, 0); f.run(2);
    }
    static void rub(Native950QuestTestFixture f, int id) { rub(f, id, 7); }
    /** {@code op}: the native backpack operation carrying the cache's "Rub" (7 = cache option 4; the slayer ring's is 3). */
    static void rub(Native950QuestTestFixture f, int id, int op) {
        f.itemOption(f.slot(id), op); f.run(1);
        check(Native950OptionSelector.isOpen(f.player) && f.dialogue() != 1188, "Rub " + id + " opens the 720 window, not chat options");
    }
    static boolean near(Player p, WorldTile t) { return p.getPlane() == t.getPlane() && Math.abs(p.getX() - t.getX()) <= 8 && Math.abs(p.getY() - t.getY()) <= 8; }

    static void family(Native950QuestTestFixture f, Native950JewelleryTeleports.Family fam) {
        for (int dest = 0; dest < fam.tiles.length; dest++) {
            reset(f); int id = fam.charged[0]; f.give(id, 1); f.run(2);
            rub(f, id);
            List<String> expected = new ArrayList<>(); for (String r : fam.rows) expected.add(r); if (fam.nowhere) expected.add("Nowhere");
            check(rows(f.player).equals(expected), fam.name + " rows are the wiki window's: " + rows(f.player));
            check(fam.subtitle.equals(Native950OptionSelector.view(f.player).subtitle), fam.name + " subtitle");
            f.select(dest + 1); f.run(3);
            check(!Native950OptionSelector.isOpen(f.player), fam.name + " choice closes the window");
            check(near(f.player, fam.tiles[dest]), fam.name + " row " + (dest + 1) + " arrives at " + fam.rows[dest] + ", now " + new WorldTile(f.player));
            check(f.amount(id) == 0 && f.amount(fam.charged[1]) == 1, fam.name + " spends exactly one charge");
        }
        // Nowhere / X / stale
        reset(f); int id = fam.charged[0]; f.give(id, 1); f.run(2);
        if (fam.nowhere) {
            rub(f, id); f.select(fam.rows.length + 1); f.run(2);
            check(!Native950OptionSelector.isOpen(f.player) && f.amount(id) == 1 && near(f.player, new WorldTile(3217, 3258, 0)), fam.name + " Nowhere keeps the charge");
            f.response(720, Native950OptionSelector.BUTTONS[0]); f.run(2);
            check(f.amount(id) == 1 && near(f.player, new WorldTile(3217, 3258, 0)), fam.name + " stale row after Nowhere cannot travel");
        }
        rub(f, id); f.button(720, Native950OptionSelector.CLOSE, 1, -1, -1); f.run(2);
        check(!Native950OptionSelector.isOpen(f.player) && f.amount(id) == 1, fam.name + " frame X closes without travelling");
        rub(f, id); f.move(3218, 3258, 0); f.run(2);
        check(!Native950OptionSelector.isOpen(f.player), fam.name + " walking away retires the window");
        f.response(720, Native950OptionSelector.BUTTONS[0]); f.run(2);
        check(f.amount(id) == 1 && near(f.player, new WorldTile(3218, 3258, 0)), fam.name + " stale row after moving cannot travel");
        // the last charge
        reset(f); int lastId = fam.charged[fam.charged.length - 1]; f.give(lastId, 1); f.run(2);
        rub(f, lastId); f.select(1); f.run(3);
        check(f.amount(lastId) == 0 && (fam.spent < 0 ? f.player.getInventory().items.getFreeSlots() == 28 : f.amount(fam.spent) == 1), fam.name + " last charge -> " + fam.spent);
        // worn destinations: the cache's equipment options teleport directly
        String[] worn = Native950CacheItems.definition(fam.charged[0]).getEquipmentOptions();
        for (int n = 1; n < worn.length && n <= fam.rows.length; n++) {
            if (worn[n] == null) continue;
            reset(f); int slot = Native950JewelleryTeleports.slot(fam);
            f.player.getEquipment().getItems().set(slot, new Item(fam.charged[0])); f.player.getEquipment().refresh(); f.run(2);
            f.button(1462, 31, n + 1, slot, fam.charged[0]); f.run(3);
            Item now = f.player.getEquipment().getItem(slot);
            check(near(f.player, fam.tiles[n - 1]) && now != null && now.getId() == fam.charged[1], fam.name + " worn '" + worn[n] + "' teleports and spends one charge");
        }
    }

    static void run() throws Exception {
        Native950JewelleryTeleports.verify();
        Native950QuestTestFixture f = new Native950QuestTestFixture("jewellery", new WorldTile(3217, 3258, 0));
        try {
            for (Native950JewelleryTeleports.Family fam : Native950JewelleryTeleports.FAMILIES) family(f, fam);
            // Wilderness: dragonstone up to 30, the games necklace up to 20 (PvP opted in)
            reset(f); f.give(1712, 1); f.give(3853, 1); f.move(3087, 3520 + 8 * 24 + 2, 0); f.player.setCanPvp(true); f.run(2);
            f.itemOption(f.slot(3853), 7); f.run(1);
            check(!Native950OptionSelector.isOpen(f.player) && f.amount(3853) == 1, "Games necklace refused above level 20 Wilderness");
            f.itemOption(f.slot(1712), 7); f.run(1);
            check(Native950OptionSelector.isOpen(f.player), "Glory works up to level 30 Wilderness");
            reset(f);
            // the slayer ring and cape use the same window (Patch Notes 28 November 2016)
            f.give(13281, 1); f.run(2); rub(f, 13281, 3);
            List<String> ring = rows(f.player);
            check(ring.get(0).equals("Sumona in Pollnivneach") && ring.get(ring.size() - 1).equals("Nowhere"), "Ring of slaying rows: " + ring);
            f.select(ring.size()); f.run(2); check(!Native950OptionSelector.isOpen(f.player) && f.amount(13281) == 1, "Slayer ring Nowhere");
            inputs += f.inputs;
        } finally { f.close(); }
    }

    public static void main(String[] a) {
        try {
            System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
            Cache.initFlatReadOnly(Paths.get(a[0]));
            Native950World.getInstance().manualTicksForTest(true);
            Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
            System.out.println("PASS Native950JewelleryTeleportsAcceptance " + checks + " checks / " + inputs + " encrypted inputs");
            System.exit(0);
        } catch (Throwable t) { t.printStackTrace(); System.exit(1); }
    }
}
