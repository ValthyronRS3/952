package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * DIALOGUE-UI: the retail transport maps - a window of destination buttons the server answers - in place of the
 * chatbox destination lists the transport owners used ("APPROXIMATION: the glider map interface is not bound; the
 * destination is chosen in the chatbox"). One owner shape serves every map: the Gnome Glider Map (138), the Magic
 * Carpet Network (1928), the charter ship map (95) and the canoe windows (52, 53).
 *
 * <p>Each map mounts in the small central slot 1007 (wrapper 1477:733, host 1477:736) through
 * {@link Native950InventionScreens#openCentral}, like the other central windows, so a CloseModalAction, walking away
 * or another central window retires it. Its destination buttons are static components with op 1 ("Select" / "Ok");
 * a click arrives as an IF_BUTTON op 1 on the button, which the owner maps to a destination index. The window closes
 * before the owner's action runs, so the action runs at most once; every click re-checks the owner's guard.
 */
public final class Native950TravelMapUi {
    private static final Object KEY = new Object(), BUSY = new Object();

    /** One map: interface, central host size, close button and destination buttons (index = the owner's destination). */
    static final class Spec {
        final int face, width, height, close; final int[] buttons; final String pins;
        Spec(int face, int width, int height, int close, int[] buttons, String pins) {
            this.face = face; this.width = width; this.height = height; this.close = close; this.buttons = buttons; this.pins = pins;
        }
        int destination(int component) { for (int i = 0; i < buttons.length; i++) if (buttons[i] == component) return i; return -1; }
    }

    static final class View {
        final Spec spec; final BooleanSupplier guard; final IntConsumer chosen; final Consumer<Player> render, refresh; final Channel channel; final Thread owner;
        Native950InventionScreens.Central central; int settle = 2;
        View(Player p, Spec spec, BooleanSupplier guard, Consumer<Player> render, Consumer<Player> refresh, IntConsumer chosen) {
            this.spec = spec; this.guard = guard; this.render = render; this.refresh = refresh; this.chosen = chosen; channel = p.getRealChannel(); owner = Thread.currentThread();
        }
    }

    private Native950TravelMapUi() { }

    static View view(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY); return v instanceof View ? (View) v : null; }

    static boolean owns(Player p, View v) {
        return v.central != null && v.central == Native950InventionScreens.central(p) && Native950InventionScreens.isOpen(p, v.spec.face);
    }

    static boolean current(Player p, View v) {
        return view(p) == v && owns(p, v) && v.owner == Thread.currentThread() && v.channel == p.getRealChannel()
                && Native950InventionScreens.live(p) && (v.guard == null || v.guard.getAsBoolean());
    }

    /** True while {@code face} is this player's open transport map. */
    public static boolean isOpen(Player p, int face) { View v = view(p); return v != null && v.spec.face == face && owns(p, v); }

    /**
     * Mounts the map. {@code render} writes the per-player state (hidden buttons, fare text, varps) after the mount and
     * again once the client settled the window; {@code refresh} (optional) runs every tick while it is open, for state
     * that can change under an open window (a fare discount); {@code chosen} receives the destination index after the
     * window closed. False when the window cannot be shown (no live client or another feature holds the central slot).
     */
    static boolean open(Player p, Spec spec, BooleanSupplier guard, Consumer<Player> render, IntConsumer chosen) { return open(p, spec, guard, render, null, chosen); }

    static boolean open(Player p, Spec spec, BooleanSupplier guard, Consumer<Player> render, Consumer<Player> refresh, IntConsumer chosen) {
        if (p == null || !Native950InventionScreens.live(p) || p.getTemporaryAttributtes().containsKey(BUSY) || !Native950InventionScreens.centralFree(p)) return false;
        if (guard != null && !guard.getAsBoolean()) return false;
        if (spec.pins != null) Native950QuestPinFile.verify(spec.pins);
        Native950InventionScreens.openCentral(p, spec.face, spec.width, spec.height);
        View v = new View(p, spec, guard, render, refresh, chosen);
        v.central = Native950InventionScreens.central(p);
        p.getTemporaryAttributtes().put(KEY, v);
        for (int button : spec.buttons) send(p, Native950Packets.interfaceEvents(spec.face, button, -1, -1, 2));
        if (spec.close >= 0) send(p, Native950Packets.interfaceEvents(spec.face, spec.close, -1, -1, 2));
        if (render != null) render.accept(p);
        return true;
    }

    /** IF_BUTTON on the mounted map: a destination or the close button. */
    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        return click(p, a.interfaceId(), a.componentId(), a.option(), a.slot(), a.itemId());
    }

    /** The decoded click (also the seam the headless transport acceptances drive). */
    static boolean click(Player p, int face, int component, int option, int slot, int item) {
        View v = view(p);
        if (v == null || face != v.spec.face) return false;
        if (!owns(p, v)) { close(p); return false; }
        if (!current(p, v)) { close(p); return true; }
        if (option != 1 || slot != -1 || item != -1 || p.getTemporaryAttributtes().containsKey(BUSY)) return true;
        if (component == v.spec.close) { close(p); return true; }
        int destination = v.spec.destination(component);
        if (destination < 0) return true;
        p.getTemporaryAttributtes().put(BUSY, Boolean.TRUE);
        try {
            if (!p.getControlerManager().processButtonClick(v.spec.face, component, -1, -1, PacketRepository.ACTION_BUTTON1_PACKET) || !current(p, v)) return true;
            close(p);
            v.chosen.accept(destination);
            return true;
        } finally {
            p.getTemporaryAttributtes().remove(BUSY);
        }
    }

    static void tick(Player p) {
        View v = view(p);
        if (v == null) return;
        if (!current(p, v)) { close(p); return; }
        if (v.settle > 0 && --v.settle == 0 && v.render != null) v.render.accept(p);
        else if (v.refresh != null) v.refresh.accept(p);
    }

    public static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        if (owns(p, v)) Native950InventionScreens.closeCentral(p, v.spec.face);
    }

    static void send(Player p, Native950Packets.Packet packet) { Native950InventionScreens.send(p, packet); }
    static void hide(Player p, int face, int component, boolean hidden) { send(p, Native950Packets.hideInterface(face, component, hidden)); }
    static void text(Player p, int face, int component, String text) { send(p, Native950Packets.interfaceText(face, component, text)); }
}
