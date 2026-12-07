package com.rs.game.player.client;

import com.rs.cache.loaders.ClientScriptMap;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;
import java.util.List;

/**
 * BIG8P2 invention: the retail gizmo creation board, interface 1712 (replaces pass 1's chatbox "Add materials" menu).
 *
 * <p>Protocol, read out of the 950 client scripts (all pinned "gizmo.*"):
 * <ul>
 * <li>open: 12171(shell) titles the window with the shell's name, builds the 3x3 grid (1712:3, children 0..8) and the
 * material list (1712:6, one child per enum 10742 index, op1 "Add to gizmo"), zeroes the client's action counter and
 * shows the board view; the five-slot shell only uses the non-corner grid cells (12063), the ancient shell all nine.</li>
 * <li>the client edits the grid optimistically and bumps its counter (12172) on every add / drop / remove / swap /
 * clear; the server answers with 12173(counter, grid0..grid8) (material DB rows, -1 empty), which the client applies
 * unless its own counter is ahead; after 500 client cycles it falls back to varp 5988 (counter) and varps
 * 6079..6087 (grid), so those varps always carry the authoritative board.</li>
 * <li>12188(counter, 8 perk words) fills "Possible perks include:" - word = perkId | minRank << 16 | maxRank << 24
 * (ranks 0 for a single-rank perk, maxRank 0 when it equals minRank).</li>
 * <li>Create (24) and Repeat (42) run 12194 ("Creating new gizmo...") client side; the server answers with
 * 12192(perk1, rank1, perk2, rank2, xp x10, repeats, shells left) or, on a refusal, 12195(reason).</li>
 * <li>Restart (59) returns to the board with the same materials; Close (51) and the X (18) close client side.</li>
 * </ul>
 * The grid position of pass 1's board index i (middle, top, left, right, bottom, then the four corners) is
 * {@link #GRID_OF_INDEX}[i] - the order the client itself fills slots in (12183).
 */
public final class Native950InventionGizmoUi {
    public static final int FACE = 1712, GRID = 3, LIST = 6, CLEAR = 2, CLOSE_X = 18, CREATE = 24, REPEAT = 42, CLOSE = 51, RESTART = 59;
    static final int WIDTH = 586, HEIGHT = 394;
    static final int VARP_COUNTER = 5988, VARP_GRID = 6079;
    static final int SCRIPT_OPEN = 12171, SCRIPT_BOARD = 12173, SCRIPT_PERKS = 12188, SCRIPT_RESULT = 12192, SCRIPT_OOPS = 12195;
    /** Ops 1-4 + drag depth 2 + drop target (grid cells), ops 1-4 + drag depth 3 (material rows): the cache-era masks. */
    static final int GRID_EVENTS = 2621470, LIST_EVENTS = 786462;
    static final int[] GRID_OF_INDEX = {4, 1, 3, 5, 7, 0, 2, 6, 8};
    private static final String KEY = "native950.invention.gizmoUi";

    private Native950InventionGizmoUi() {}

    static final class View {
        final int shellId;
        int counter;
        final int[] grid = new int[9];
        WorldTile origin;
        View(int shellId) { this.shellId = shellId; Arrays.fill(grid, -1); }
    }

    static View view(Player p) {
        Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return v instanceof View ? (View) v : null;
    }

    public static boolean isOpen(Player p) { return view(p) != null && Native950InventionScreens.isOpen(p, FACE); }

    /** Acceptance helper: the board as the server holds it, in grid order (material enum indices, -1 empty). */
    public static int[] gridForTest(Player p) { View v = view(p); return v == null ? null : v.grid.clone(); }
    public static int counterForTest(Player p) { View v = view(p); return v == null ? -1 : v.counter; }

    // ------------------------------------------------------------------ grid <-> board index

    static int indexOfGrid(int gridPos) { for (int i = 0; i < GRID_OF_INDEX.length; i++) if (GRID_OF_INDEX[i] == gridPos) return i; return -1; }

    /** True when this grid cell exists for this shell (12064: corners only on an ancient shell). */
    static boolean validCell(int shellId, int gridPos) {
        int index = indexOfGrid(gridPos);
        return index >= 0 && index < Native950InventionGizmos.slotCount(shellId);
    }

    /** The board in pass 1's index order, as Native950InventionPerkRoll consumes it. */
    static int[] board(View v) {
        int[] out = new int[Native950InventionGizmos.slotCount(v.shellId)];
        for (int i = 0; i < out.length; i++) out[i] = v.grid[GRID_OF_INDEX[i]];
        return out;
    }

    /** Stored count of a material minus what the board already commits to it, ignoring one cell. */
    static int spare(Player p, View v, int material, int ignoreCell) {
        int committed = 0;
        for (int g = 0; g < 9; g++) if (g != ignoreCell && v.grid[g] == material) committed += Native950InventionGizmos.cost(material);
        return Native950Invention.materials(p)[material] - committed;
    }

    // ------------------------------------------------------------------ opening

    /** Backpack "Add materials" on a gizmo shell. */
    public static void open(Player p, int slot, int shellId) {
        String why = Native950InventionGizmos.refusal(p, slot, shellId);
        if (why != null) { p.sendMessage(why); return; }
        if (!Native950InventionScreens.live(p)) { p.sendMessage("The gizmo board is not available."); return; }
        if (!Native950InventionScreens.centralFree(p)) { p.sendMessage("Close the open window first."); return; }
        Native950InventionGizmos.verifyCacheBindings();
        Native950InventionUiPins.verify("vars");
        Native950InventionUiPins.verify("gizmo");
        Native950InventionClientVars.sync(p);
        View v = new View(shellId);
        v.origin = new WorldTile(p);
        Native950InventionScreens.openCentral(p, FACE, WIDTH, HEIGHT);
        p.getTemporaryAttributtes().put(KEY, v);
        mount(p, v);
    }

    /** 12171 plus the component events; resets the client counter to 0, so the server's follows. */
    private static void mount(Player p, View v) {
        v.counter = 0;
        publishVarps(p, v);
        Native950InventionScreens.send(p, Native950Packets.runClientScript(SCRIPT_OPEN, v.shellId));
        Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, GRID, 0, 8, GRID_EVENTS));
        Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, LIST, 0, Native950InventionPerkData.materials().size() - 1, LIST_EVENTS));
        for (int c : new int[]{CLEAR, CREATE, REPEAT, RESTART}) Native950InventionScreens.send(p, Native950Packets.interfaceEvents(FACE, c, -1, -1, 2));
        push(p, v);
    }

    static int row(int material) {
        return material < 0 ? -1 : ClientScriptMap.getMap(Native950InventionPerkData.MATERIAL_ENUM).getIntValue(material);
    }

    private static void publishVarps(Player p, View v) {
        Native950InventionScreens.send(p, Native950Packets.varp(VARP_COUNTER, v.counter));
        for (int g = 0; g < 9; g++) Native950InventionScreens.send(p, Native950Packets.varp(VARP_GRID + g, row(v.grid[g])));
    }

    /** The authoritative board (varps + 12173) and its possible perks (12188). */
    static void push(Player p, View v) {
        publishVarps(p, v);
        Object[] board = new Object[10];
        board[0] = v.counter;
        for (int g = 0; g < 9; g++) board[g + 1] = row(v.grid[g]);
        Native950InventionScreens.send(p, Native950Packets.runClientScript(SCRIPT_BOARD, board));
        Object[] perks = new Object[9];
        perks[0] = v.counter;
        int[] words = perkWords(p, v);
        for (int i = 0; i < 8; i++) perks[i + 1] = words[i];
        Native950InventionScreens.send(p, Native950Packets.runClientScript(SCRIPT_PERKS, perks));
    }

    /** The eight "Possible perks include:" words (0 = empty row). */
    static int[] perkWords(Player p, View v) {
        int[] words = new int[8];
        List<int[]> rows = Native950InventionPerkRoll.possible(p.getSkills().getLevel(Skills.INVENTION),
                Native950InventionGizmos.gizmoType(v.shellId), board(v), Native950InventionGizmos.ancient(v.shellId));
        for (int i = 0; i < rows.size() && i < 8; i++) {
            int[] r = rows.get(i);
            Native950InventionPerkData.PerkDef def = Native950InventionPerkData.perk(r[0]);
            int lo = def != null && def.maxRank() > 1 ? r[1] : 0, hi = def != null && def.maxRank() > 1 && r[2] != r[1] ? r[2] : 0;
            words[i] = r[0] | lo << 16 | hi << 24;
        }
        return words;
    }

    // ------------------------------------------------------------------ board edits (every one moves the counter)

    static String addRefusal(Player p, View v, int material, int cell) {
        if (Native950InventionPerkData.material(material) == null) return "That is not an Invention material.";
        String why = Native950InventionGizmos.materialRefusal(p, v.shellId, material);
        if (why != null) return why;
        if (spare(p, v, material, cell) < Native950InventionGizmos.cost(material))
            return "You don't have enough " + Native950Invention.materialName(material) + " to add that material.";
        return null;
    }

    /** "Add to gizmo" on a material row: the first empty cell in the client's own fill order. */
    static void add(Player p, View v, int material) {
        v.counter++;
        int cell = -1;
        for (int i = 0; i < Native950InventionGizmos.slotCount(v.shellId); i++) if (v.grid[GRID_OF_INDEX[i]] < 0) { cell = GRID_OF_INDEX[i]; break; }
        if (cell < 0) p.sendMessage(Native950InventionGizmos.ancient(v.shellId) ? "You can only fit up to nine materials into the gizmo." : "You can only fit up to five materials into the gizmo.");
        else {
            String why = addRefusal(p, v, material, cell);
            if (why != null) p.sendMessage(why); else v.grid[cell] = material;
        }
        push(p, v);
    }

    /** A material row dropped on a grid cell: place it there, replacing what the cell held. */
    static void addAt(Player p, View v, int material, int cell) {
        v.counter++;
        if (validCell(v.shellId, cell)) {
            String why = addRefusal(p, v, material, cell);
            if (why != null) p.sendMessage(why); else v.grid[cell] = material;
        }
        push(p, v);
    }

    static void remove(Player p, View v, int cell) {
        v.counter++;
        if (cell >= 0 && cell < 9) v.grid[cell] = -1;
        push(p, v);
    }

    /** A grid cell dropped on another cell swaps them; dropped on an unusable cell it is removed. */
    static void move(Player p, View v, int from, int to) {
        v.counter++;
        if (from >= 0 && from < 9) {
            if (validCell(v.shellId, to)) { int t = v.grid[to]; v.grid[to] = v.grid[from]; v.grid[from] = t; }
            else v.grid[from] = -1;
        }
        push(p, v);
    }

    static void clear(Player p, View v) {
        v.counter++;
        Arrays.fill(v.grid, -1);
        push(p, v);
    }

    // ------------------------------------------------------------------ Create / Repeat / Restart

    static void create(Player p, View v) {
        Native950InventionGizmos.Outcome out = Native950InventionGizmos.buildFromBoard(p, v.shellId, board(v));
        Native950InventionClientVars.sync(p);
        if (out.refusal != null) {
            Native950InventionScreens.send(p, Native950Packets.runClientScript(SCRIPT_OOPS, out.refusal));
            return;
        }
        int repeats = Native950InventionGizmos.repeats(p, board(v));
        if (repeats == Integer.MAX_VALUE) repeats = 0;
        int shells = p.getInventory().items.getNumberOf(v.shellId);
        List<Perk> perks = out.perks;
        int p1 = perks.size() > 0 ? perks.get(0).getId() : 0, r1 = perks.size() > 0 ? perks.get(0).getRank() : 0;
        int p2 = perks.size() > 1 ? perks.get(1).getId() : 0, r2 = perks.size() > 1 ? perks.get(1).getRank() : 0;
        Native950InventionScreens.send(p, Native950Packets.runClientScript(SCRIPT_RESULT, p1, r1, p2, r2,
                (int) Math.round(out.xp * 10), repeats, shells));
        if (out.built()) p.sendMessage("You create a " + Native950Production.name(Native950InventionGizmos.product(v.shellId)) + ": "
                + Native950InventionGizmos.describe(perks) + ".");
    }

    // ------------------------------------------------------------------ router hooks

    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != FACE) return false;
        View v = view(p);
        if (v == null || !isOpen(p)) { close(p); return true; }
        if (!Native950InventionScreens.live(p) || p.isLocked()) return true;
        switch (a.componentId()) {
            case LIST: if (a.option() == 1) add(p, v, a.slot()); break;
            case GRID: if (a.option() == 1) remove(p, v, a.slot()); break;
            case CLEAR: if (a.option() == 1) clear(p, v); break;
            case CREATE: case REPEAT: if (a.option() == 1) create(p, v); break;
            case RESTART: if (a.option() == 1) mount(p, v); break;
            case CLOSE: case CLOSE_X: close(p); break;
            default: break;
        }
        return true;
    }

    static boolean drag(Player p, Native950Actions.DragAction a) {
        if (a.sourceInterfaceId() != FACE && a.targetInterfaceId() != FACE) return false;
        View v = view(p);
        if (v == null || !isOpen(p)) { close(p); return true; }
        if (!Native950InventionScreens.live(p) || p.isLocked()) return true;
        if (a.sourceInterfaceId() == FACE && a.targetInterfaceId() == FACE) {
            if (a.sourceComponentId() == LIST && a.targetComponentId() == GRID) addAt(p, v, a.sourceSlot(), a.targetSlot());
            else if (a.sourceComponentId() == GRID && a.targetComponentId() == GRID) move(p, v, a.sourceSlot(), a.targetSlot());
        }
        return true;
    }

    static void tick(Player p) {
        View v = view(p);
        if (v == null) return;
        if (!isOpen(p) || !Native950InventionScreens.live(p) || v.origin == null || !v.origin.matches(p)) close(p);
    }

    public static void close(Player p) {
        if (p == null) return;
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        Native950InventionScreens.closeCentral(p, FACE);
    }

    /** Acceptance helper: is this item still a shell the open board builds from. */
    static boolean holdsShell(Player p, int shellId) {
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && it.getId() == shellId) return true; }
        return false;
    }
}
