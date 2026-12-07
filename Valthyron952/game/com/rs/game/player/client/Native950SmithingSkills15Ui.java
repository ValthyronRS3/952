package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/**
 * SKILLS15 Smithing: the Blast Furnace's own cache interfaces (950 cache, verified by text/component dump in the audit):
 * <ul>
 *   <li><b>28 "Blast Furnace Bar Stock"</b>: script 2041 (onLoad/onVarpTransmit varps 1310-1314) prints "Steel: n" ... from
 *       varbits 3629-3632; components 3/12/13 steel, 2/10/11 mithril, 1/8/9 adamant, 0/6/7 rune ("Take 1" text/model,
 *       "Take All"); 21 Close. Opened by the bar dispenser's Take form (wiki: "Collect the bars from the bar dispenser").</li>
 *   <li><b>29 "Blast Furnace Plan"</b>: the Foreman's diagram (Transcript:Blast Furnace Foreman "Diagram of the Blast Furnace
 *       Plan appears, and the cross beside the stove blinks"); crosses 2 (stove), 14 (air pump), 15 (temp gauge), 13 (cogs) are
 *       the animated models (seq 2449) the server shows one at a time.</li>
 *   <li><b>30 "Blast Furnace Temperature Gauge"</b>: model 4 is the dial; models 2 "The furnace is low on fuel!" and 3 "The
 *       furnace pipe has broken!" are the indicators (wiki: "The gauge will also indicate when the stove needs more coke or if a
 *       part has broken"). LIMIT: the dial's needle is not driven by any var or script in this cache (it needs a model
 *       animation packet the 950 protocol has not derived), so the reading is also sent as the existing chat line.</li>
 * </ul>
 * Each is mounted in the central slot through {@link Native950InventionScreens#openCentral} and closed when the player moves.
 */
final class Native950SmithingSkills15Ui {
    private Native950SmithingSkills15Ui() { }
    static final int BAR_STOCK = 28, PLAN = 29, GAUGE = 30;
    private static final Object KEY = new Object();
    private static final class View { final int iface; final WorldTile at; final long opened = System.nanoTime(); View(int iface, WorldTile at) { this.iface = iface; this.at = at; } }

    private static void send(Player p, Native950Packets.Packet packet) { if (p.getRealChannel() != null && p.getRealChannel().isActive()) p.getRealChannel().write(packet); }
    private static void mount(Player p, int iface, int w, int h) {
        Native950InventionScreens.openCentral(p, iface, w, h);
        p.getTemporaryAttributtes().put(KEY, new View(iface, new WorldTile(p)));
    }
    static int open(Player p) { Object v = p.getTemporaryAttributtes().get(KEY); return v instanceof View ? ((View) v).iface : -1; }
    static void close(Player p) {
        Object v = p.getTemporaryAttributtes().remove(KEY);
        if (v instanceof View) { Native950InventionScreens.closeCentral(p, ((View) v).iface); }
    }

    // ------------------------------------------------------------------ 28 Bar Stock
    /** {bar, take-1 text, take-1 model, take-all} rows of interface 28. */
    static final int[][] STOCK = {{2353, 3, 12, 13}, {2359, 2, 10, 11}, {2361, 1, 8, 9}, {2363, 0, 6, 7}};
    static boolean openBarStock(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return false;
        Native950BlastFurnace.State s = Native950BlastFurnace.state(p);
        if (s.dispenser.isEmpty()) return false;
        Native950BlastFurnace.publish(p, s);
        mount(p, BAR_STOCK, 512, 334);
        return true;
    }

    // ------------------------------------------------------------------ 29 Plan
    /** Cross models beside the stove, air pump, temperature gauge and cogs. */
    static final int CROSS_STOVE = 2, CROSS_PUMP = 14, CROSS_GAUGE = 15, CROSS_COGS = 13;
    static final int[] CROSSES = {CROSS_STOVE, CROSS_PUMP, CROSS_GAUGE, CROSS_COGS};
    static void openPlan(Player p) { if (p == null || p.getRealChannel() == null) return; if (open(p) != PLAN) mount(p, PLAN, 512, 334); blink(p, -1); }
    /** Shows only {@code cross} (one of {@link #CROSSES}); -1 hides them all. */
    static void blink(Player p, int cross) { if (open(p) != PLAN) return; for (int c : CROSSES) send(p, Native950Packets.hideInterface(PLAN, c, c != cross)); }

    // ------------------------------------------------------------------ 30 Gauge
    static void openGauge(Player p) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return;
        mount(p, GAUGE, 300, 320);
        boolean fuel = Native950BlastFurnace.FURNACE.coke <= 2, broken = Native950BlastFurnace.broken[2] != null || Native950BlastFurnace.broken[3] != null || Native950BlastFurnace.belt(p) != null;
        send(p, Native950Packets.hideInterface(GAUGE, 2, !fuel));
        send(p, Native950Packets.hideInterface(GAUGE, 3, !broken));
    }

    // ------------------------------------------------------------------ routing (via Native950SmithingWorkshopUi hooks)
    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (Native950SmithingSkills15Swords.handle(p, a)) return true; // ceremonial sword interface 1074
        int iface = open(p);
        if (iface < 0 || a.interfaceId() != iface) return false;
        if (iface == BAR_STOCK) {
            if (a.componentId() == 21) { close(p); return true; }
            for (int[] row : STOCK) {
                if (a.componentId() == row[1] || a.componentId() == row[2]) { Native950BlastFurnace.take(p, row[0], 1); break; }
                if (a.componentId() == row[3]) { Native950BlastFurnace.take(p, row[0], 28); break; }
            }
            if (Native950BlastFurnace.state(p).dispenser.isEmpty()) close(p);
            return true;
        }
        if (a.componentId() == (iface == GAUGE ? 8 : -1)) close(p);
        return true;
    }
    /** The client's close request: closes ours unless it arrived right after we mounted it (a stale close of the previous screen). */
    static boolean closeModal(Player p) {
        if (Native950SmithingSkills15Swords.view(p) != null) { Native950SmithingSkills15Swords.close(p); return true; }
        Object v = p.getTemporaryAttributtes().get(KEY);
        if (!(v instanceof View)) return false;
        if (System.nanoTime() - ((View) v).opened > 800_000_000L) close(p);
        return true;
    }
    static void tick(Player p) {
        Native950SmithingSkills15Swords.View sv = Native950SmithingSkills15Swords.view(p);
        if (sv != null && (!sv.at.matches(p) || Native950InventionScreens.central(p) == null)) Native950SmithingSkills15Swords.close(p);
        Object v = p.getTemporaryAttributtes().get(KEY);
        if (!(v instanceof View)) return;
        View view = (View) v;
        if (!view.at.matches(p) || Native950InventionScreens.central(p) == null) close(p);
    }
}
