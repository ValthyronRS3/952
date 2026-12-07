package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cores.CoresManager;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Perk;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * BIG8P2 invention: the retail Invention screens driven by encrypted 950 client input and real session ticks
 * (RNG pinned). Fails on master, where "Add materials" opens a chatbox menu and none of these screens exist.
 */
public final class Native950InventionScreensAcceptance {
    private static int checks;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950InventionScreensAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            Native950Invention.verifyCacheBindings();
            Native950InventionUiPins.verify("vars");
            Native950InventionUiPins.verify("gizmo");
            Native950InventionUiPins.verify("materials");
            Native950InventionUiPins.verify("perks");
            try (Native950InventionP2Fixture f = new Native950InventionP2Fixture("inv-screens")) { gizmoBoard(f); infoScreens(f); }
            return null;
        }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler failed");
        System.out.println("PASS: " + checks + " checks");
        System.out.println("LIMIT: pixels, drag feel and the client's own optimistic redraw still need the real client.");
    }

    static int row(int material) { return ClientScriptMap.getMap(10742).getIntValue(material); }

    // ------------------------------------------------------------------ interface 1712

    static void gizmoBoard(Native950InventionP2Fixture f) throws Exception {
        f.inventor();
        Native950InventionDiscovery.discoverAll(f.player);
        final int shell = 36719, gizmo = 36720, simple = 0, blade = 2, precise = 22, junk = 82;
        int[] stock = new int[Native950Invention.MATERIAL_SLOTS];
        stock[simple] = 100; stock[blade] = 50; stock[precise] = 3; stock[junk] = 10;
        Native950Invention.restoreMaterials(f.player, stock);
        f.give(shell, 2);
        f.run(2);
        // Material counts reach the client through the varps its scripts read (12054).
        require(f.varps.get(Native950InventionClientVars.materialVarp(simple)) == 100, "Simple parts varp 5998 not published");
        require(Native950InventionClientVars.materialVarp(simple) == 5998 && Native950InventionClientVars.materialVarp(junk) == 5997,
                "Material varp table moved");
        require(f.varps.get(Native950InventionClientVars.materialVarp(precise)) == 3, "Precise components varp not published");
        int[] words = Native950InventionClientVars.blueprintWords(f.player);
        require(f.varps.get(5981) != null && f.varps.get(5981) == words[0] && (words[0] & 1 << 3) != 0, "Blueprint bitset varp 5981 not published");

        int op = f.option(shell, "Add materials");
        require(op > 0, "Weapon gizmo shell has no Add materials option");
        f.reset(); f.item(shell, op); f.run(1);
        require(f.opened(Native950InventionGizmoUi.FACE), "Add materials did not mount interface 1712 in the central host");
        Native950InventionP2Fixture.Script open = f.last(12171);
        require(open != null && open.i(0) == shell, "12171 not run with the shell id");
        require(f.last(12173) != null && f.last(12173).i(0) == 0, "Initial board not published with counter 0");
        require(f.varps.get(5988) == 0 && f.varps.get(6079 + 4) == -1, "Board varps 5988/6079.. not published");

        // "Add to gizmo" on the Precise components row: first empty cell in the client's order = the middle (grid 4).
        f.reset(); f.button(1712, 6, precise, -1, 1);
        Native950InventionP2Fixture.Script board = f.last(12173);
        require(board != null && board.i(0) == 1 && board.i(1 + 4) == row(precise), "Add to gizmo did not fill the middle cell: " + board);
        require(f.varps.get(6079 + 4) == row(precise) && f.varps.get(5988) == 1, "Board varps not updated");
        Native950InventionP2Fixture.Script perks = f.last(12188);
        require(perks != null && perks.i(0) == 1, "Possible perks not published");
        previewCovers(f, perks);

        // Drag Blade parts onto the top cell (grid 1).
        f.reset(); f.drag(1712, 6, blade, -1, 1712, 3, 1, -1);
        board = f.last(12173);
        require(board.i(0) == 2 && board.i(1 + 1) == row(blade), "Drop on the top cell failed: " + board);
        // A corner cell does not exist on a five-slot shell.
        f.reset(); f.drag(1712, 6, blade, -1, 1712, 3, 0, -1);
        board = f.last(12173);
        require(board.i(0) == 3 && board.i(1) == -1, "Corner cell accepted on a five-slot shell");
        // Swap top and middle by dragging one cell onto the other.
        f.reset(); f.drag(1712, 3, 1, -1, 1712, 3, 4, -1);
        board = f.last(12173);
        require(board.i(1 + 4) == row(blade) && board.i(1 + 1) == row(precise), "Cell swap failed: " + board);
        // Only 3 Precise components are stored: a fourth copy is refused (one is already on the board).
        f.reset();
        f.button(1712, 6, precise, -1, 1); f.button(1712, 6, precise, -1, 1); f.button(1712, 6, precise, -1, 1);
        int[] grid = Native950InventionGizmoUi.gridForTest(f.player);
        int copies = 0; for (int g : grid) if (g == precise) copies++;
        require(copies == 3, "Stored-count limit not enforced: " + copies + " copies");
        require(Native950InventionGizmoUi.counterForTest(f.player) == 7, "Every edit must move the counter");
        // Remove (op1 on a cell) and Remove all.
        f.reset(); f.button(1712, 3, 4, -1, 1);
        require(Native950InventionGizmoUi.gridForTest(f.player)[4] == -1, "Remove did not empty the cell");
        f.reset(); f.button(1712, 2, -1, -1, 1);
        for (int g : Native950InventionGizmoUi.gridForTest(f.player)) require(g == -1, "Remove all left a material");

        // Create with a pinned RNG: the result is exactly the wiki roll of the same board.
        f.button(1712, 6, precise, -1, 1); f.button(1712, 6, precise, -1, 1); f.button(1712, 6, blade, -1, 1);
        previewCovers(f, f.last(12188));
        int[] boardIndex = Native950InventionGizmoUi.board(Native950InventionGizmoUi.view(f.player));
        long seed = 950_2026L;
        List<Perk> expected = null;
        for (long s = seed; s < seed + 200; s++) {
            List<Perk> roll = Native950InventionPerkRoll.generate(120, 0, boardIndex, false, new Random(s));
            if (!roll.isEmpty()) { expected = roll; seed = s; break; }
        }
        require(expected != null, "No seed rolled a perk");
        Native950InventionGizmos.random = new Random(seed);
        double xp = f.player.getSkills().getXp(Skills.INVENTION);
        f.reset(); f.button(1712, 24, -1, -1, 1);
        Native950InventionP2Fixture.Script result = f.last(12192);
        require(result != null, "Create did not answer with 12192");
        require(result.i(0) == expected.get(0).getId() && result.i(1) == expected.get(0).getRank(), "12192 perk 1 differs from the pinned roll: " + result);
        require(f.amount(gizmo) == 1 && f.amount(shell) == 1, "Create did not swap one shell for a gizmo");
        Item built = f.player.getInventory().getItem(f.slot(gizmo));
        InventionData data = built.getInventionData();
        require(data != null && data.getGizmos()[0].getPerks()[0].getId() == expected.get(0).getId(), "Built gizmo does not carry the rolled perks");
        double gained = f.player.getSkills().getXp(Skills.INVENTION) - xp;
        double wantXp = 2 * Native950InventionGizmos.materialXp(precise) + Native950InventionGizmos.materialXp(blade);
        require(Math.abs(gained - wantXp) < 0.01 && result.i(4) == (int) Math.round(wantXp * 10), "Gizmo XP " + gained + " / " + result.i(4) + " vs " + wantXp);
        int[] after = Native950Invention.materials(f.player);
        require(after[precise] == 1 && after[blade] == 45, "Materials not spent: precise " + after[precise] + " blade " + after[blade]);
        require(result.i(5) == 0 && result.i(6) == 1, "Repeat count / shells left wrong: " + result);
        f.run(1);
        require(f.varps.get(Native950InventionClientVars.materialVarp(precise)) == 1, "Spent materials not republished");

        // Repeat without enough materials: refused through 12195, nothing consumed.
        f.reset(); f.button(1712, 42, -1, -1, 1);
        require(f.last(12195) != null && f.amount(shell) == 1, "Repeat without materials was not refused through 12195");
        // Restart returns to the board (12171 again, counter back to 0) with the same materials.
        f.reset(); f.button(1712, 59, -1, -1, 1);
        require(f.last(12171) != null && Native950InventionGizmoUi.counterForTest(f.player) == 0, "Restart did not remount the board");
        require(f.last(12173).i(1 + 4) == row(precise), "Restart lost the board");

        // A junk-only board rolls no perk: 12192 with no perk, nothing consumed (wiki Perks).
        f.button(1712, 2, -1, -1, 1);
        f.button(1712, 6, junk, -1, 1); f.button(1712, 6, junk, -1, 1);
        f.reset(); f.button(1712, 24, -1, -1, 1);
        result = f.last(12192);
        require(result != null && result.i(0) == 0 && result.i(4) == 0, "Junk board should fail with no perk: " + result);
        require(Native950Invention.materials(f.player)[junk] == 10 && f.amount(shell) == 1, "A failed build consumed something");

        // Without a shell the build is refused.
        f.player.getInventory().items.set(f.slot(shell), null); f.player.getInventory().refresh();
        f.button(1712, 2, -1, -1, 1); f.button(1712, 6, blade, -1, 1);
        f.reset(); f.button(1712, 24, -1, -1, 1);
        require(f.last(12195) != null && f.last(12195).s(0).contains("gizmo shell"), "Missing shell not refused");

        // The client's close (opcode 5) after the settle grace unmounts the board.
        Thread.sleep(900);
        f.reset(); f.closeModal();
        require(!Native950InventionGizmoUi.isOpen(f.player) && !f.closes.isEmpty(), "CloseModal did not unmount the gizmo board");
        f.reset(); f.button(1712, 6, blade, -1, 1);
        require(f.last(12173) == null, "A closed board still accepted edits");

        // Ancient shell: nine cells (corners valid), level 85 + Ancient gizmos blueprint.
        final int ancientShell = 50176;
        f.give(ancientShell, 1);
        stock = Native950Invention.materials(f.player); stock[blade] = 50; Native950Invention.restoreMaterials(f.player, stock);
        f.run(2);
        f.reset(); f.item(ancientShell, f.option(ancientShell, "Add materials")); f.run(1);
        require(f.opened(1712) && f.last(12171).i(0) == ancientShell, "Ancient shell board did not open");
        f.drag(1712, 6, blade, -1, 1712, 3, 0, -1);
        require(Native950InventionGizmoUi.gridForTest(f.player)[0] == blade, "Corner cell refused on an ancient shell");
        for (int i = 0; i < 9; i++) f.button(1712, 6, blade, -1, 1);
        int filled = 0; for (int g : Native950InventionGizmoUi.gridForTest(f.player)) if (g >= 0) filled++;
        require(filled == 9, "Ancient board should hold nine materials, holds " + filled);
        Native950InventionGizmos.random = new Random(7);
        f.reset(); f.button(1712, 24, -1, -1, 1);
        result = f.last(12192);
        require(result != null && (result.i(0) == 0 ? f.amount(ancientShell) == 1 : f.amount(50177) == 1), "Ancient build did not resolve: " + result);
        System.out.println("PASS gizmo board 1712: open/varps, add/drop/swap/remove/clear with the client counter, stock limit, pinned-RNG Create, "
                + "XP/material spend, Repeat refusal, Restart, failed junk build, missing shell, CloseModal, ancient 9-cell board");
    }

    // ------------------------------------------------------------------ interfaces 1709 and 1713

    static void infoScreens(Native950InventionP2Fixture f) throws Exception {
        f.run(2);
        // The backpack's Invention icon (1473:9 actor 1) opens the Materials screen.
        f.reset(); f.button(1473, 9, 1, -1, 1);
        require(f.opened(Native950InventionInfoUi.MATERIALS) && Native950InventionInfoUi.isOpen(f.player, 1709), "Invention icon did not open Materials 1709");
        Thread.sleep(900);
        f.reset(); f.closeModal();
        require(!Native950InventionInfoUi.isOpen(f.player, 1709) && !f.closes.isEmpty(), "Materials did not close on CloseModal");
        // "Check perks" on a built gizmo opens Perks 1713 through 12170.
        Perk[] pair = {new Perk(30, 3), new Perk(4, 2)};
        Item built = Native950InventionItems.gizmo(36720, new InventionData.Gizmo(pair, new int[][]{{22, 1}, {-1, -1}, {-1, -1}, {-1, -1}, {-1, -1}}));
        f.clearInventory();
        f.player.getInventory().items.set(0, built); f.player.getInventory().refresh();
        f.run(2);
        int op = f.option(36720, "Check perks");
        require(op > 0, "Weapon gizmo has no Check perks option");
        f.reset(); f.item(36720, op);
        Native950InventionP2Fixture.Script perks = f.last(12170);
        require(f.opened(Native950InventionInfoUi.PERKS) && perks != null, "Check perks did not open Perks 1713");
        require(perks.i(0) == 36720 && perks.i(1) == 30 && perks.i(2) == 3 && perks.i(3) == 4 && perks.i(4) == 2, "12170 arguments wrong: " + perks);
        // Walking away retires the screen server-side.
        f.player.setLocation(new com.rs.game.WorldTile(f.player.getX() + 1, f.player.getY(), f.player.getPlane()));
        f.run(1);
        require(!Native950InventionInfoUi.isOpen(f.player, 1713), "Perks screen survived the player moving");
        System.out.println("PASS Materials 1709 (Invention icon, CloseModal) and Perks 1713 (Check perks -> 12170, closes on movement)");
    }

    /** Every perk/rank the wiki roll actually produces for the open board (20,000 pinned rolls) is in the preview. */
    static void previewCovers(Native950InventionP2Fixture f, Native950InventionP2Fixture.Script perks) {
        Native950InventionGizmoUi.View v = Native950InventionGizmoUi.view(f.player);
        int[] board = Native950InventionGizmoUi.board(v);
        Random r = new Random(1);
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (int i = 0; i < 20000; i++)
            for (Perk p : Native950InventionPerkRoll.generate(120, Native950InventionGizmos.gizmoType(v.shellId), board, Native950InventionGizmos.ancient(v.shellId), r))
                seen.add((long) p.getId() << 8 | p.getRank());
        require(!seen.isEmpty(), "The board never rolls a perk");
        for (long key : seen) {
            int id = (int) (key >> 8), rank = (int) (key & 255);
            boolean covered = false;
            for (int i = 1; i <= 8; i++) {
                int w = perks.i(i);
                if ((w & 0xffff) != id || w == 0) continue;
                int lo = w >>> 16 & 255, hi = w >>> 24;
                Native950InventionPerkData.PerkDef def = Native950InventionPerkData.perk(id);
                covered = def.maxRank() == 1 || rank >= lo && rank <= Math.max(lo, hi);
            }
            require(covered, "Rolled " + Native950InventionPerkData.perkName(id) + " " + rank + " missing from the preview " + perks);
        }
    }

    static void require(boolean value, String message) { checks++; if (!value) throw new AssertionError(message); }
}
