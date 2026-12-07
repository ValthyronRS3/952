package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * big8 PASS 2 (arc): the client variables the Arc publishes, written straight to the player's channel.
 *
 * <p><b>Why not VarsManager.sendVar.</b> The live server installs the allow-list id resolver of
 * {@code ui-bindings-950.json} ({@code Native950ActionRouter.installBindings}); a varp or varbit the table does not
 * declare is a counted drop ("Dropped sendConfig ..."). None of the Arc's vars is declared there, so pass 1's
 * {@code VarsManager} writes of varbit 33874 (tortle portals), varbits 33895/33898 (berry planter) and varps 4036/6406
 * (travel map) never reached a live client. Every Arc var now goes through {@link #varp}/{@link #varbit}: the server
 * store is updated without sending (so a later whole-varp write elsewhere cannot clobber these bits) and the
 * VARP/VARBIT frame is written directly, exactly as pass 1 already did for the supplies varbit 33126.
 *
 * <p><b>The balances</b> ({@link #publish}), all read by the currency pouch (interface 1790, script 14966
 * currency_pouch_value_get over the currency DB rows) and, for chimes, by the shop screen (script 12750 case 6):
 * <ul>
 *   <li>varp 6528 = chimes (currency DB row 2067, item 37753);</li>
 *   <li>varp 6529 = taijitu (row 2068, item 37758);</li>
 *   <li>varbit 33126 = uncharted isle supplies (row 2079 "Uncharted isle supplies", max 1000; also the travel map's
 *       supply counter, script 12651);</li>
 *   <li>varbit 33145 = the Commodity sell price increase tier (script 12652 -> enum 11422: 10/11/12%).</li>
 * </ul>
 */
final class Native950ArcVars {
    static final int CHIMES_VARP = 6528, TAIJITU_VARP = 6529, SUPPLIES_VARBIT = 33126, COMMODITY_VARBIT = 33145;

    private static final Map<Player, int[]> LAST = new WeakHashMap<>();

    private Native950ArcVars() { }

    static void varp(Player p, int id, int value) {
        if (p == null || !p.isNative950()) return;
        try { p.getVarsManager().setVar(id, value); } catch (RuntimeException outOfRange) { }
        Channel c = p.getRealChannel();
        if (c != null) c.write(Native950Packets.varp(id, value));
    }

    static void varbit(Player p, int id, int value) {
        if (p == null || !p.isNative950()) return;
        try { p.getVarsManager().setVarBit(id, value); } catch (RuntimeException undefined) { }
        Channel c = p.getRealChannel();
        if (c != null) c.write(Native950Packets.varbitLarge(id, value));
    }

    /** Publishes the four balance vars; unchanged values are skipped unless {@code force}. */
    static void publish(Player p, boolean force) {
        if (p == null || !p.isNative950() || p.getRealChannel() == null) return;
        Native950ArcState s = Native950ArcState.get(p);
        int[] now = {(int) Math.min(Integer.MAX_VALUE, s.chimes), s.taijitu, Math.min(s.supplies, 65535), s.commodityTier};
        int[] last;
        synchronized (LAST) { last = LAST.get(p); LAST.put(p, now); }
        if (force || last == null || last[0] != now[0]) varp(p, CHIMES_VARP, now[0]);
        if (force || last == null || last[1] != now[1]) varp(p, TAIJITU_VARP, now[1]);
        if (force || last == null || last[2] != now[2]) varbit(p, SUPPLIES_VARBIT, now[2]);
        if (force || last == null || last[3] != now[3]) varbit(p, COMMODITY_VARBIT, now[3]);
    }

    /** Forgets what was sent (a new session must be told everything again). */
    static void forget(Player p) { synchronized (LAST) { LAST.remove(p); } }
}
