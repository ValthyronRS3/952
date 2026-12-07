package com.rs.game.player.client;

import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

/**
 * The port workshop's retail Make-X screen (BIG8 pass 2, replacing pass 1's chatbox recipe menu): the 950 production
 * interface 1370 (frame) / 1371 (products), rendered by the shared {@link Native950ProductionInterface}, on the
 * station's own root enum so the category dropdown lists exactly what the client lists (anvil 7113/7114, workbench
 * 6675/6676, scrimshaw crafter 5773/5774; the cooking station and the upgrade kits have one category each). The
 * client counts the trade goods itself from the port's trade-good varbits (script 7115), so availability shows
 * correctly; the server re-checks everything in {@link Native950PortWorkshop#cannotMake} before each action.
 *
 * <p>Buttons (same wire contract as {@link Native950ProductionMenu}): 1371:22 product (slot 1 + 4 x ordinal), 1371:20
 * quantity (slot = n - 1), 1371:28 opens the category dropdown whose rows arrive as 1477:897 slot = row, 1370:32
 * closes, and the Make button 1370:30 is a pause-button dialogue click (opcode 101), routed here from
 * {@code Native950Interactions.dialogue}. Walking, a new interface or the close request ends the session.
 */
public final class Native950PortMakeX {
    private Native950PortMakeX() { }

    private static final Object KEY = new Object();

    static final class Session {
        final Native950PortWorkshop.Menu menu; final Native950ProductionInterface view; final WorldTile at;
        int category, display, quantity, maximum; boolean dropdown; final long openedAt = System.nanoTime();
        Session(Native950PortWorkshop.Menu menu, Native950ProductionInterface view, WorldTile at) { this.menu = menu; this.view = view; this.at = at; }
    }
    static Session session(Player p) { Object o = p.getTemporaryAttributtes().get(KEY); return o instanceof Session ? (Session) o : null; }
    public static boolean isOpen(Player p) { Session s = p == null ? null : session(p); return s != null && s.view.isOpen(); }

    /** Opens the station's Make-X on its first category (the kits open on {@code preferDisplay} when given). */
    public static boolean open(Player p, int station, int preferDisplay) {
        Native950PortWorkshop.Menu menu = Native950PortWorkshop.menu(station);
        if (menu == null || p.getRealChannel() == null) return false;
        close(p);
        Native950ProductionMenu shared = p.getInterfaceManager().getNative950ProductionMenu();
        if (shared != null) shared.close();
        Native950PortUi.refreshVars(p); // the client's Make-X counts the trade goods from these varbits
        Session s = new Session(menu, new Native950ProductionInterface(p), new WorldTile(p));
        s.category = menu.categories[0];
        if (preferDisplay > 0) for (int c : menu.categories) for (int d : Native950PortWorkshop.categoryProducts(c)) if (d == preferDisplay) s.category = c;
        int[] products = Native950PortWorkshop.categoryProducts(s.category);
        if (products.length == 0) return false;
        s.display = products[0];
        if (preferDisplay > 0) for (int d : products) if (d == preferDisplay) s.display = d;
        bound(p, s, true);
        p.getTemporaryAttributtes().put(KEY, s);
        s.view.open(menu.root, menu.names, s.category, s.display, s.maximum, s.quantity, menu.title);
        return true;
    }
    static void bound(Player p, Session s, boolean all) {
        Native950PortWorkshop.Recipe r = Native950PortWorkshop.recipe(s.display);
        s.maximum = r == null || !Native950PortWorkshop.unlocked(Native950Port.port(p), r) ? 0 : Native950PortWorkshop.maximum(p, r);
        s.quantity = s.maximum == 0 ? 0 : all ? s.maximum : Math.max(1, Math.min(s.quantity, s.maximum));
    }
    static void refresh(Player p, Session s) { s.view.refresh(s.menu.root, s.menu.names, s.category, s.display, s.maximum, s.quantity, s.menu.title); }

    public static void close(Player p) {
        Session s = session(p);
        if (s == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        s.view.close();
    }
    /** The client's close request; true when the port Make-X was the open screen. */
    public static boolean closeModal(Player p) {
        Session s = session(p);
        if (s == null) return false;
        if (System.nanoTime() - s.openedAt < 800_000_000L) return true; // the open settling, not the player's X
        close(p); return true;
    }
    /** Walking away or another production screen ends the session. */
    public static void tick(Player p) {
        Session s = session(p);
        if (s == null) return;
        Native950ProductionMenu shared = p.getInterfaceManager().getNative950ProductionMenu();
        if (!s.view.isOpen() || shared != null && shared.isNativeOpen() || !s.at.matches(p)) close(p);
    }

    /** Interface buttons of the open port Make-X (1370, 1371 and the dropdown rows 1477:897). */
    public static boolean handleButton(Player p, Native950Actions.InterfaceAction a) {
        Session s = session(p);
        if (s == null || a == null) return false;
        int iface = a.interfaceId(), c = a.componentId();
        if (iface == 1477 && c == 897) {
            if (!s.dropdown || a.option() != 1) return true;
            s.dropdown = false; s.view.closeDropdown();
            if (s.menu.root < 0) return true;
            RS3ClientScriptMap root = RS3ClientScriptMap.getMap(s.menu.root);
            if (a.slot() < 0 || a.slot() >= root.getSize()) return true;
            int category = root.getIntValue(a.slot());
            int[] products = Native950PortWorkshop.categoryProducts(category);
            if (products.length == 0) return true;
            s.category = category; s.display = products[0]; bound(p, s, true); refresh(p, s);
            return true;
        }
        if (iface != 1370 && iface != 1371) return false;
        Native950ProductionMenu shared = p.getInterfaceManager().getNative950ProductionMenu();
        if (shared != null && shared.isNativeOpen()) { p.getTemporaryAttributtes().remove(KEY); return false; }
        if (a.option() != 1) return true;
        if (iface == 1370) { if (c == 32) close(p); return true; }
        if (c == 20) {
            if (a.slot() < 0 || a.slot() >= 60) return true;
            bound(p, s, false);
            if (a.slot() >= s.maximum) { refresh(p, s); return true; }
            s.quantity = a.slot() + 1; s.view.quantity(s.maximum, s.quantity); return true;
        }
        if (c == 22) {
            if (a.slot() < 1 || (a.slot() - 1) % 4 != 0) return true;
            int ordinal = (a.slot() - 1) / 4;
            int[] products = Native950PortWorkshop.categoryProducts(s.category);
            if (ordinal >= products.length) return true;
            s.display = products[ordinal]; bound(p, s, true); refresh(p, s);
            return true;
        }
        if (c == 28 && s.menu.root >= 0) { s.dropdown = true; s.view.openDropdown(RS3ClientScriptMap.getMap(s.menu.root).getSize()); }
        return true;
    }

    /** The Make button (1370:30, a pause-button dialogue click). */
    public static boolean handleDialogue(Player p, Native950Actions.DialogueClickAction a) {
        Session s = session(p);
        if (s == null || a == null || a.interfaceId() != 1370) return false;
        if (a.componentId() != 30 || a.slot() != -1) return true;
        make(p, s);
        return true;
    }
    static void make(Player p, Session s) {
        Native950PortWorkshop.Recipe r = Native950PortWorkshop.recipe(s.display);
        if (r == null) { p.sendMessage("You cannot make that here."); return; }
        String why = Native950PortWorkshop.cannotMake(p, Native950Port.port(p), r);
        if (why != null) { p.sendMessage(why); bound(p, s, false); refresh(p, s); return; }
        int count = s.quantity;
        bound(p, s, false);
        if (count < 1 || count > s.maximum) { p.sendMessage("Your materials have changed. Choose the quantity again."); refresh(p, s); return; }
        close(p);
        Native950PortWorkshop.start(p, r, count);
    }
}
