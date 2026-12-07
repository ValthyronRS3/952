package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;

/**
 * BIG8P2 invention: the two read-only retail Invention screens.
 * <ul>
 * <li>1709 "Materials": the stored-materials catalogue. Its own onLoad (12155 -> 12157 -> 12158) lists every
 * material of enum 10742 with the stored count it reads from the material varps ({@link Native950InventionClientVars}),
 * so opening it is only the mount (512x334, its full-window background is 1709:8 at 512x334). Opened by the backpack's
 * Invention icon (1473:9 actor 1, option 1 - DB row 1012 "Invention Materials") and by "View stored components".</li>
 * <li>1713 "Perks": a gizmo's perks, drawn by 12170(item, perk1, rank1, perk2, rank2) - backpack "Check perks" on a
 * built gizmo (retail wording "This gizmo has no perks." for an empty one comes from the script).</li>
 * </ul>
 */
public final class Native950InventionInfoUi {
    public static final int MATERIALS = 1709, PERKS = 1713;
    static final int MATERIALS_W = 512, MATERIALS_H = 334, PERKS_W = 360, PERKS_H = 255;
    private static final String KEY = "native950.invention.infoUi";

    private Native950InventionInfoUi() {}

    private static final class View { final int iface; final WorldTile origin; View(int iface, WorldTile origin) { this.iface = iface; this.origin = origin; } }

    static View view(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY); return v instanceof View ? (View) v : null; }

    public static boolean isOpen(Player p, int iface) { View v = view(p); return v != null && v.iface == iface && Native950InventionScreens.isOpen(p, iface); }

    /** The stored-materials screen. */
    public static void openMaterials(Player p) {
        if (!Native950InventionScreens.live(p)) return;
        String why = Native950Invention.requirement(p);
        if (why != null) { p.sendMessage(why); return; }
        Native950InventionUiPins.verify("vars");
        Native950InventionUiPins.verify("materials");
        Native950InventionClientVars.sync(p);
        Native950InventionScreens.openCentral(p, MATERIALS, MATERIALS_W, MATERIALS_H);
        p.getTemporaryAttributtes().put(KEY, new View(MATERIALS, new WorldTile(p)));
    }

    /** "Check perks" on a built gizmo in the backpack. */
    public static boolean openPerks(Player p, int slot, int itemId) {
        if (!Native950InventionScreens.live(p) || slot < 0 || slot >= 28) return false;
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != itemId || Native950InventionItems.gizmoKind(itemId) <= 0) return false;
        Native950InventionUiPins.verify("perks");
        int p1 = 0, r1 = 0, p2 = 0, r2 = 0;
        InventionData data = item.getInventionData();
        if (data != null && data.getGizmos() != null && data.getGizmos()[0] != null && data.getGizmos()[0].getPerks() != null) {
            Perk[] perks = data.getGizmos()[0].getPerks();
            if (perks[0] != null) { p1 = perks[0].getId(); r1 = perks[0].getRank(); }
            if (perks.length > 1 && perks[1] != null) { p2 = perks[1].getId(); r2 = perks[1].getRank(); }
        }
        Native950InventionScreens.openCentral(p, PERKS, PERKS_W, PERKS_H);
        p.getTemporaryAttributtes().put(KEY, new View(PERKS, new WorldTile(p)));
        Native950InventionScreens.send(p, Native950Packets.runClientScript(12170, itemId, p1, r1, p2, r2));
        return true;
    }

    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        // The backpack's Invention icon: retail left-click opens the Materials screen.
        if (Native950InventionUi.target(a.componentHash(), a.slot(), a.itemId()) && a.option() == 1) {
            if (p.isLocked() || p.isDead() || p.isNative950ForceMovementActive() || p.getNextWorldTile() != null
                    || !Native950InventionScreens.centralFree(p)) return false;
            openMaterials(p);
            return true;
        }
        if (a.interfaceId() != MATERIALS && a.interfaceId() != PERKS) return false;
        if (!isOpen(p, a.interfaceId())) close(p);
        return true; // both screens are client-driven; nothing else to act on
    }

    static void tick(Player p) {
        View v = view(p);
        if (v == null) return;
        if (!Native950InventionScreens.isOpen(p, v.iface) || !Native950InventionScreens.live(p) || !v.origin.matches(p)) close(p);
    }

    public static void close(Player p) {
        View v = view(p);
        if (v == null) return;
        p.getTemporaryAttributtes().remove(KEY);
        Native950InventionScreens.closeCentral(p, v.iface);
    }
}
