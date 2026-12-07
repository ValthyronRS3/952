package com.rs.game.player.client;

import com.rs.cache.loaders.ClientScriptMap;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.util.*;
import java.util.function.LongSupplier;

/**
 * BIG8P2 invention: the dwarven and cave goblin technology trees and Invention tasks (RS3 wiki "Technology trees",
 * "Invention tasks", "Technology noticeboard", "Dwarven/Goblin Currency").
 *
 * <p>Fifteen blueprints carry a technology-tree cell in the cache (blueprint DB table columns 13 tree/position, 14 tier,
 * 15 price): they cannot be discovered until bought with that tree's currency. Tier N needs one blueprint of tier N-1
 * bought and Invention 40/50/60/70 (boostable). Tasks - hand in parts (80/90/100), components (8/9/10) or devices - come
 * from the cache (enum 863 -> DB table 10) and pay 10 currency, 15 in the specialised tree; a tree holding 500
 * currency accepts no task. A new task per tree arrives at 00:00 and 12:00 UTC (five held at most); specialising the
 * first time gives one task per tree. Switching specialisation costs 100 of the current tree's currency. When every
 * blueprint of both trees is bought no more tasks are given.
 *
 * <p>Client binding (scripts 3419, 5929, 12523-12537): varp 6269 picks the tree a screen shows (1 dwarven, 2 goblin);
 * currencies are varbits 31354/31355, bought cells 31366/31367 (bit = position), the tier-2..4 flags of the shown tree
 * 31357-31359, tasks 31368-31382 (dwarven) and 31383-31397 (goblin) as (type, amount index, item index) triples.
 * Interface 467 lists the tasks (buttons 14/22/30/38/46), 1762 the tree (cell click layers 64..80 even, Purchase 49).
 *
 * <p>APPROXIMATION: Drorkar (Keldagrim) and Oldak (Dorgesh-Kaan) are not spawned natively, so specialising happens at
 * the noticeboard's "Information" option; their quest requirements stay ungated (standing rule). The Invention task
 * enhancer (a Wythien reward-enhancer charge) is not modelled. Saved in feature tag 77.
 */
public final class Native950InventionTechTree {
    public static final int TAG = 77, VERSION = 1;
    public static final int DWARVEN = 1, GOBLIN = 2, TASKS = 467, TREE = 1762;
    static final int CURRENCY_CAP = 500, SWITCH_COST = 100, MAX_TASKS = 5, TASK_TYPES_ENUM = 863;
    static final int VARP_TREE = 6269;
    static final int[] CURRENCY_VARBITS = {31354, 31355}, BOUGHT_VARBITS = {31366, 31367}, TIER_VARBITS = {31357, 31358, 31359};
    static final int[] TASK_BUTTONS = {14, 22, 30, 38, 46};
    static final int[] CELL_LAYERS = {64, 66, 68, 70, 72, 74, 76, 78, 80};
    static final int PURCHASE = 49;
    static LongSupplier clockHalfDay = () -> System.currentTimeMillis() / 43_200_000L;
    static Random random = new Random();

    private Native950InventionTechTree() {}

    /** One technology-tree blueprint (from the blueprint DB row). */
    static final class Cell {
        final int blueprintId, tree, position, tier, cost, level; final String name;
        Cell(int blueprintId, int tree, int position, int tier, int cost, int level, String name) {
            this.blueprintId = blueprintId; this.tree = tree; this.position = position; this.tier = tier; this.cost = cost; this.level = level; this.name = name;
        }
    }

    private static List<Cell> cells;

    static synchronized List<Cell> cells() {
        if (cells != null) return cells;
        List<Cell> out = new ArrayList<>();
        for (Native950InventionBlueprints.Blueprint b : Native950InventionBlueprints.table()) {
            Native950InventionPerkData.Row row = Native950InventionPerkData.decode(b.dbRow);
            List<Object[]> cell = row.column(13);
            if (cell.isEmpty()) continue;
            int tree = (Integer) cell.get(0)[0], position = (Integer) cell.get(0)[1];
            out.add(new Cell(b.id, tree, position, row.integer(14, 1), row.integer(15, 0), b.level, b.name));
        }
        cells = Collections.unmodifiableList(out);
        return cells;
    }

    static Cell cell(int blueprintId) { for (Cell c : cells()) if (c.blueprintId == blueprintId) return c; return null; }

    // ------------------------------------------------------------------ state

    static final class State {
        int specialisation; final int[] currency = new int[2], bought = new int[2]; long lastHalfDay = -1; int lastTree;
        final int[][] tasks = new int[2][MAX_TASKS * 3];
        int taskCount(int tree) { int n = 0; for (int i = 0; i < MAX_TASKS; i++) if (tasks[tree - 1][i * 3] > 0) n++; return n; }
    }

    private static final String KEY = "native950.invention.techTree", VIEW = "native950.invention.techView";

    static State state(Player p) {
        Object v = p.getTemporaryAttributtes().get(KEY);
        if (v instanceof State) return (State) v;
        State s = decode(Native950FeatureState.stored(p).get(TAG));
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }

    static void save(Player p, State s) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION); out.writeByte(s.specialisation); out.writeShort(s.currency[0]); out.writeShort(s.currency[1]);
            out.writeShort(s.bought[0]); out.writeShort(s.bought[1]); out.writeLong(s.lastHalfDay); out.writeByte(s.lastTree);
            for (int t = 0; t < 2; t++) for (int v : s.tasks[t]) out.writeByte(v);
            out.close();
            Native950FeatureState.put(p, TAG, bytes.toByteArray());
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }

    static State decode(byte[] raw) {
        State s = new State();
        if (raw == null) return s;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
            if (in.readUnsignedByte() != VERSION) return new State();
            s.specialisation = in.readUnsignedByte(); s.currency[0] = in.readUnsignedShort(); s.currency[1] = in.readUnsignedShort();
            s.bought[0] = in.readUnsignedShort(); s.bought[1] = in.readUnsignedShort(); s.lastHalfDay = in.readLong(); s.lastTree = in.readUnsignedByte();
            for (int t = 0; t < 2; t++) for (int i = 0; i < s.tasks[t].length; i++) s.tasks[t][i] = in.readUnsignedByte();
            if (s.specialisation > 2 || s.currency[0] > CURRENCY_CAP + 15 || s.currency[1] > CURRENCY_CAP + 15) return new State();
            return s;
        } catch (IOException | RuntimeException corrupt) { return new State(); }
    }

    // ------------------------------------------------------------------ gating

    public static boolean bought(Player p, int blueprintId) {
        Cell c = cell(blueprintId);
        return c == null || (state(p).bought[c.tree - 1] & 1 << c.position) != 0;
    }

    /** Discovery gate: a technology-tree blueprint must be bought before it can be discovered. */
    public static boolean locked(Player p, int blueprintId) { return cell(blueprintId) != null && !bought(p, blueprintId); }

    static boolean tierOpen(State s, int tree, int tier) {
        if (tier <= 1) return true;
        for (Cell c : cells()) if (c.tree == tree && c.tier == tier - 1 && (s.bought[tree - 1] & 1 << c.position) != 0) return true;
        return false;
    }

    static boolean allBought(State s) {
        for (Cell c : cells()) if ((s.bought[c.tree - 1] & 1 << c.position) == 0) return false;
        return true;
    }

    static String purchaseRefusal(Player p, State s, Cell c) {
        if (p.getSkills().getLevel(Skills.INVENTION) < 40) return "You need level 40 Invention to use the technology trees.";
        if (s.specialisation == 0) return "Choose a technology to specialise in first (noticeboard Information).";
        if ((s.bought[c.tree - 1] & 1 << c.position) != 0) return "You have already unlocked " + c.name + ".";
        if (p.getSkills().getLevel(Skills.INVENTION) < c.level) return "You need level " + c.level + " Invention to unlock " + c.name + ".";
        if (!tierOpen(s, c.tree, c.tier)) return "Unlock a tier " + (c.tier - 1) + " blueprint of this tree first.";
        if (s.currency[c.tree - 1] < c.cost) return "You need " + c.cost + " " + currencyName(c.tree) + " to unlock " + c.name + ".";
        return null;
    }

    public static boolean purchase(Player p, int blueprintId) {
        State s = state(p); Cell c = cell(blueprintId);
        if (c == null) return false;
        String why = purchaseRefusal(p, s, c);
        if (why != null) { p.sendMessage(why); return false; }
        s.currency[c.tree - 1] -= c.cost; s.bought[c.tree - 1] |= 1 << c.position; save(p, s); publish(p, s, c.tree);
        p.sendMessage("You unlock the " + c.name + " blueprint. You can now discover it at an inventor's workbench.");
        return true;
    }

    static String currencyName(int tree) { return tree == DWARVEN ? "Dwarven Currency" : "Goblin Currency"; }
    static String treeName(int tree) { return tree == DWARVEN ? "dwarven" : "cave goblin"; }

    // ------------------------------------------------------------------ specialisation

    public static boolean specialise(Player p, int tree) {
        State s = state(p);
        if (tree != DWARVEN && tree != GOBLIN) return false;
        if (p.getSkills().getLevel(Skills.INVENTION) < 40) { p.sendMessage("You need level 40 Invention to choose a technology tree."); return false; }
        if (s.specialisation == tree) { p.sendMessage("You already specialise in " + treeName(tree) + " technology."); return false; }
        if (s.specialisation != 0) {
            if (s.currency[s.specialisation - 1] < SWITCH_COST) { p.sendMessage("Switching costs " + SWITCH_COST + " " + currencyName(s.specialisation) + "."); return false; }
            s.currency[s.specialisation - 1] -= SWITCH_COST;
        } else {
            // Wiki: "Upon unlocking specialisation for the first time, one task for each tree will be created."
            addTask(s, DWARVEN); addTask(s, GOBLIN);
            s.lastHalfDay = clockHalfDay.getAsLong();
        }
        s.specialisation = tree; save(p, s); publish(p, s, tree);
        p.sendMessage("You now specialise in " + treeName(tree) + " technology: its tasks pay 50% more currency.");
        return true;
    }

    // ------------------------------------------------------------------ tasks

    static Native950InventionPerkData.Row taskRow(int type) {
        return Native950InventionPerkData.decode(ClientScriptMap.getMap(TASK_TYPES_ENUM).getIntValue(type - 1));
    }

    static void addTask(State s, int tree) {
        if (s.taskCount(tree) >= MAX_TASKS || allBought(s)) return;
        int type = 1 + random.nextInt(3);
        Native950InventionPerkData.Row row = taskRow(type);
        int a, b;
        if (type == 3) { List<Object[]> devices = row.column(5); b = random.nextInt(devices.size()); a = (Integer) devices.get(b)[1]; }
        else { a = random.nextInt(row.column(2).size()); b = random.nextInt(row.column(type == 1 ? 3 : 4).size()); }
        int[] t = s.tasks[tree - 1];
        for (int i = 0; i < MAX_TASKS; i++) if (t[i * 3] == 0) { t[i * 3] = type; t[i * 3 + 1] = a; t[i * 3 + 2] = b; return; }
    }

    /** New tasks at every 00:00 / 12:00 UTC boundary passed since the last one (at most five per tree). */
    static void refreshTasks(Player p, State s) {
        if (s.specialisation == 0) return;
        long now = clockHalfDay.getAsLong();
        if (s.lastHalfDay < 0) { s.lastHalfDay = now; save(p, s); return; }
        if (now <= s.lastHalfDay) return;
        long boundaries = Math.min(now - s.lastHalfDay, MAX_TASKS);
        for (long i = 0; i < boundaries; i++) { addTask(s, DWARVEN); addTask(s, GOBLIN); }
        s.lastHalfDay = now; save(p, s);
    }

    /** What a task asks for: {kind 0 materials / 1 items, material index or -1, amount} plus item ids for kind 1. */
    static final class Need { final int material, amount; final int[] items; final String label;
        Need(int material, int amount, int[] items, String label) { this.material = material; this.amount = amount; this.items = items; this.label = label; } }

    static Need need(int type, int a, int b) {
        Native950InventionPerkData.Row row = taskRow(type);
        int amount = (Integer) row.column(2).get(a)[0];
        if (type == 1 || type == 2) {
            int materialId = (Integer) row.column(type == 1 ? 3 : 4).get(b)[0];
            for (Native950InventionPerkData.MaterialDef d : Native950InventionPerkData.materials())
                if (d.id == materialId) return new Need(d.index, amount, null, amount + " " + d.name);
            throw new IllegalStateException("Unknown task material " + materialId);
        }
        int blueprint = (Integer) row.column(5).get(b)[0];
        int[] ids = deviceItems(blueprint);
        Native950InventionBlueprints.Blueprint bp = Native950InventionBlueprints.byId(blueprint);
        return new Need(-1, amount, ids, amount + " " + (blueprint == 0 ? "empty gizmo shells" : bp == null ? "devices" : bp.name));
    }

    /** The items that satisfy a device task (wiki: used rod-o-matics and part-used refiners count). */
    static int[] deviceItems(int blueprint) {
        switch (blueprint) {
            case 0: return new int[]{36719, 36721, 36723};
            case 77: return new int[]{37546, 36953, 36954};
            default:
                List<Integer> ids = new ArrayList<>();
                for (Native950Invention.Spec spec : Native950Invention.specs()) if (spec.blueprintId == blueprint) ids.add(spec.product);
                int[] out = new int[ids.size()]; for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
                return out;
        }
    }

    public static boolean completeTask(Player p, int tree, int index) {
        State s = state(p);
        if (tree != DWARVEN && tree != GOBLIN || index < 0 || index >= MAX_TASKS) return false;
        int[] t = s.tasks[tree - 1];
        if (t[index * 3] == 0) return false;
        if (s.currency[tree - 1] >= CURRENCY_CAP) { p.sendMessage("You already hold " + CURRENCY_CAP + " " + currencyName(tree) + "."); return false; }
        Need n = need(t[index * 3], t[index * 3 + 1], t[index * 3 + 2]);
        if (n.material >= 0) {
            int[] stock = Native950Invention.materials(p);
            if (stock[n.material] < n.amount) { p.sendMessage("You need " + n.label + " for this task."); return false; }
            stock[n.material] -= n.amount; Native950Invention.restoreMaterials(p, stock);
        } else if (!takeItems(p, n.items, n.amount)) { p.sendMessage("You need " + n.label + " for this task."); return false; }
        int reward = 10 + (s.specialisation == tree ? 5 : 0);
        s.currency[tree - 1] += reward;
        for (int i = index; i < MAX_TASKS - 1; i++) for (int k = 0; k < 3; k++) t[i * 3 + k] = t[(i + 1) * 3 + k];
        for (int k = 0; k < 3; k++) t[(MAX_TASKS - 1) * 3 + k] = 0;
        s.lastTree = tree; save(p, s); publish(p, s, tree);
        p.sendMessage("Task complete: " + reward + " " + currencyName(tree) + " (you now have " + s.currency[tree - 1] + ").");
        return true;
    }

    /** Hand in {@code amount} items drawn from any of {@code ids}; "handed in without confirmation, regardless of the status of the item". */
    static boolean takeItems(Player p, int[] ids, int amount) {
        int have = 0;
        for (int id : ids) have += p.getInventory().getAmountOf(id);
        if (have < amount) return false;
        int left = amount;
        for (int slot = 0; slot < 28 && left > 0; slot++) {
            Item it = p.getInventory().getItem(slot);
            if (it == null) continue;
            boolean wanted = false; for (int id : ids) if (id == it.getId()) wanted = true;
            if (!wanted) continue;
            int take = Math.min(left, it.getAmount());
            if (it.getAmount() > take) it.setAmount(it.getAmount() - take); else p.getInventory().items.set(slot, null);
            left -= take;
        }
        p.getInventory().refresh();
        return left == 0;
    }

    // ------------------------------------------------------------------ client state

    /** Varp 6269 (shown tree), currencies, bought bits, the shown tree's tier flags and both task lists. */
    static void publish(Player p, State s, int tree) {
        if (p.getRealChannel() == null || !p.getRealChannel().isActive()) return;
        io.netty.channel.Channel c = p.getRealChannel();
        c.write(Native950Packets.varp(VARP_TREE, tree));
        for (int i = 0; i < 2; i++) {
            c.write(Native950Packets.varbitLarge(CURRENCY_VARBITS[i], s.currency[i]));
            c.write(Native950Packets.varbitLarge(BOUGHT_VARBITS[i], s.bought[i]));
        }
        for (int tier = 2; tier <= 4; tier++) c.write(Native950Packets.varbitSmall(TIER_VARBITS[tier - 2], tierOpen(s, tree, tier) ? 1 : 0));
        for (int t = 0; t < 2; t++) for (int i = 0; i < MAX_TASKS * 3; i++)
            c.write(Native950Packets.varbitSmall((t == 0 ? 31368 : 31383) + i, s.tasks[t][i]));
    }

    // ------------------------------------------------------------------ noticeboard and screens

    static final class View { final int iface, tree; int selected = -1; View(int iface, int tree) { this.iface = iface; this.tree = tree; } }

    static View view(Player p) { Object v = p.getTemporaryAttributtes().get(VIEW); return v instanceof View ? (View) v : null; }

    /** Technology noticeboard: 1 Tasks, 2 Technology, 3 Information (specialisation). */
    public static void noticeboard(Player p, int option) {
        State s = state(p);
        refreshTasks(p, s);
        if (p.getSkills().getLevel(Skills.INVENTION) < 40 || Native950Invention.requirement(p) != null) {
            p.sendMessage("Technology trees are unlocked at level 40 Invention."); return;
        }
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (option == 3 || s.specialisation == 0) {
            p.sendMessage("Specialise in one tree: its tasks pay 15 currency instead of 10. Switching later costs " + SWITCH_COST + " of your current tree's currency."
                    + (s.specialisation == 0 ? "" : " You specialise in " + treeName(s.specialisation) + " technology."));
            if (menu == null) return;
            List<Native950ProductionMenu.Choice> rows = new ArrayList<>();
            rows.add(new Native950ProductionMenu.Choice("Specialise in dwarven technology", () -> specialise(p, DWARVEN)));
            rows.add(new Native950ProductionMenu.Choice("Specialise in cave goblin technology", () -> specialise(p, GOBLIN)));
            menu.openChoices("Technology specialisation", rows);
            return;
        }
        if (menu == null) return;
        List<Native950ProductionMenu.Choice> rows = new ArrayList<>();
        rows.add(new Native950ProductionMenu.Choice(option == 1 ? "Dwarven tasks" : "Dwarven technology", () -> open(p, option == 1 ? TASKS : TREE, DWARVEN)));
        rows.add(new Native950ProductionMenu.Choice(option == 1 ? "Goblin tasks" : "Goblin technology", () -> open(p, option == 1 ? TASKS : TREE, GOBLIN)));
        menu.openChoices(option == 1 ? "Invention tasks" : "Technology trees", rows);
    }

    public static void open(Player p, int iface, int tree) {
        if (!Native950InventionScreens.live(p) || !Native950InventionScreens.centralFree(p)) return;
        Native950InventionUiPins.verify("techtree");
        State s = state(p);
        refreshTasks(p, s);
        publish(p, s, tree);
        Native950InventionScreens.openCentral(p, iface, iface == TREE ? 440 : 512, iface == TREE ? 305 : 334);
        p.getTemporaryAttributtes().put(VIEW, new View(iface, tree));
        if (iface == TASKS) for (int b : TASK_BUTTONS) Native950InventionScreens.send(p, Native950Packets.interfaceEvents(TASKS, b, -1, -1, 2));
        else {
            for (int layer : CELL_LAYERS) Native950InventionScreens.send(p, Native950Packets.interfaceEvents(TREE, layer, -1, -1, 2));
            Native950InventionScreens.send(p, Native950Packets.interfaceEvents(TREE, PURCHASE, -1, -1, 2));
        }
    }

    /** The tree's cell shown in click layer {@code i} (enum 10383[tree] -> enum of blueprint rows by cell index). */
    static Cell cellAt(int tree, int index) {
        ClientScriptMap byTree = ClientScriptMap.getMap(10383);
        Object sub = byTree.getValues().get((long) tree);
        if (!(sub instanceof Integer)) return null;
        ClientScriptMap rows = ClientScriptMap.getMap((Integer) sub);
        Object dbRow = rows.getValues().get((long) index);
        if (!(dbRow instanceof Integer)) return null;
        for (Native950InventionBlueprints.Blueprint b : Native950InventionBlueprints.table()) if (b.dbRow == (Integer) dbRow) return cell(b.id);
        return null;
    }

    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != TASKS && a.interfaceId() != TREE) return false;
        View v = view(p);
        if (v == null || v.iface != a.interfaceId() || !Native950InventionScreens.isOpen(p, v.iface)) { close(p); return true; }
        if (a.option() != 1) return true;
        if (v.iface == TASKS) {
            for (int i = 0; i < TASK_BUTTONS.length; i++) if (TASK_BUTTONS[i] == a.componentId()) completeTask(p, v.tree, i);
            return true;
        }
        for (int i = 0; i < CELL_LAYERS.length; i++) if (CELL_LAYERS[i] == a.componentId()) { v.selected = i; return true; }
        if (a.componentId() == PURCHASE) {
            Cell c = v.selected < 0 ? null : cellAt(v.tree, v.selected);
            if (c == null) p.sendMessage("Select a blueprint first."); else purchase(p, c.blueprintId);
        }
        return true;
    }

    static void tick(Player p) {
        View v = view(p);
        if (v != null && (!Native950InventionScreens.isOpen(p, v.iface) || !Native950InventionScreens.live(p))) close(p);
    }

    public static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(VIEW);
        Native950InventionScreens.closeCentral(p, v.iface);
    }

    /** Equilibrium Perkfection: every dwarven and cave goblin tree blueprint is unlocked for discovery. */
    public static void leagueUnlockAll(Player p) {
        if (p == null) return;
        State s = state(p);
        if (s.specialisation == 0) s.specialisation = DWARVEN;
        for (Cell c : cells()) s.bought[c.tree - 1] |= 1 << c.position;
        save(p, s);
        publish(p, s, DWARVEN);
        publish(p, s, GOBLIN);
    }
}
