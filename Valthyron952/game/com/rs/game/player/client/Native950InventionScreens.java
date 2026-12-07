package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/**
 * BIG8P2 invention: one entry point for every retail Invention screen, so the shared session router carries one
 * marked line per hook (button, drag, close, tick) instead of one per screen.
 *
 * <p>Central screens mount in root 1477's central host 735 (wrapper 732), sized with client script 11145 exactly like
 * the lodestone network (host = the screen's root size, wrapper 16px taller) and restored to the native 512x352
 * policy (8389) on close. Only one Invention central screen is open at a time.
 */
public final class Native950InventionScreens {
    static final int ROOT = 1477, HOST = 736, WRAPPER = 733;
    /** A close request this soon after an open is the client settling the new screen, not the player's X. */
    static final long CLOSE_GRACE_NANOS = 800_000_000L;
    private static final String KEY = "native950.invention.central";

    private Native950InventionScreens() {}

    /** The central screen currently mounted for this player, with its channel and open time. */
    static final class Central {
        final int iface; final Channel channel; final long openedNanos;
        Central(int iface, Channel channel) { this.iface = iface; this.channel = channel; this.openedNanos = System.nanoTime(); }
    }

    static Central central(Player p) {
        Object v = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return v instanceof Central ? (Central) v : null;
    }

    static boolean isOpen(Player p, int iface) {
        Central c = central(p);
        return c != null && c.iface == iface && c.channel == p.getRealChannel() && c.channel != null && c.channel.isActive()
                && p.getInterfaceManager().getInterfaceParentId(iface) == ((ROOT << 16) | HOST);
    }

    static void send(Player p, Native950Packets.Packet packet) { Channel c = p.getRealChannel(); if (c != null && c.isActive()) c.write(packet); }

    static boolean live(Player p) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead()
                && p.getRealChannel() != null && p.getRealChannel().isActive();
    }

    /** Mount {@code iface} in the central host, replacing any Invention screen already there. */
    static void openCentral(Player p, int iface, int width, int height) {
        closeAll(p);
        send(p, Native950Packets.runClientScript(11145, width, height + 16, 0, 0, (ROOT << 16) | WRAPPER));
        send(p, Native950Packets.runClientScript(11145, width, height, 0, 0, (ROOT << 16) | HOST));
        send(p, Native950Packets.openSub(ROOT, HOST, iface, false));
        p.getInterfaceManager().registerNativeOpen(iface, ROOT, HOST);
        send(p, Native950Packets.hideInterface(ROOT, WRAPPER, false));
        send(p, Native950Packets.runClientScript(1364));
        p.getTemporaryAttributtes().put(KEY, new Central(iface, p.getRealChannel()));
    }

    /**
     * Unmount {@code iface} if it is the mounted Invention central screen.
     *
     * <p>The client's X runs layout script 1364 while the screen is still visible, which binds modal
     * keyboard context 18 and takes WASD off the camera. Only a 1364 run <b>immediately after</b> the
     * wrapper is hidden releases it (see {@code InterfaceManager#removeInterfaceIn} and the shop
     * acceptance check). Resize scripts 11145/8389 must not sit between hide and 1364 - they can make
     * 1364 treat the slot as visible again and leave WASD dead. Context 18 is also released explicitly
     * with 8841, matching lodestones/forge/bank. The client may already have cleared the host by the
     * time CloseModal arrives, so this always hides and releases even when the face is no longer parented.
     */
    static void closeCentral(Player p, int iface) {
        Central c = central(p);
        if (c == null || c.iface != iface) return;
        p.getTemporaryAttributtes().remove(KEY);
        boolean live = c.channel == p.getRealChannel() && c.channel != null && c.channel.isActive();
        boolean mounted = live && p.getInterfaceManager().getInterfaceParentId(iface) == ((ROOT << 16) | HOST);
        if (p.getInterfaceManager() != null) p.getInterfaceManager().unregisterNativeOpen(iface);
        if (mounted) send(p, Native950Packets.closeSub(ROOT, HOST));
        send(p, Native950Packets.hideInterface(ROOT, WRAPPER, true));
        // Bank-style: release modal context 18 before/with layout (IF_CLOSESUB alone leaves WASD dead).
        send(p, Native950Packets.runClientScript(8841, 18, 0));
        send(p, Native950Packets.runClientScript(1364));
        send(p, Native950Packets.runClientScript(11145, 512, 352, 0, 0, (ROOT << 16) | WRAPPER));
        send(p, Native950Packets.runClientScript(8389));
    }

    /** Close whichever Invention screen is open (walking away, another screen, logout). */
    public static void closeAll(Player p) {
        if (p == null) return;
        Native950DgRing.close(p);
        Native950DgConstruction.close(p);
        Native950HoardstalkerRingUi.close(p);
        Native950DivinationHallUi.close(p);
        Native950HousingNexusConfigUi.close(p);
        Native950HousingNexusUi.close(p);
        Native950ArchaeologyFixateUi.close(p);
        Native950ArchaeologyTeleportUi.close(p);
        Native950OptionSelector.close(p); // DIALOGUE-UI
        Native950TravelMapUi.close(p); // DIALOGUE-UI
        Native950SpiritTreeMapUi.close(p); // DIALOGUE-UI
        Native950BossInstanceWindow.close(p); // DIALOGUE-UI
        Native950RunecraftingSkills15Hood.close(p); // SKILLS15 runecrafting: wicked hood interface 1153
        Native950RunecraftingSkills15Rewards.close(p); // SKILLS15 runecrafting: Runecrafting Guild Rewards 779
        Native950InventionConfirmUi.close(p);
        Native950HunterImpBoxUi.close(p);
        Native950InventionCheckUi.close(p);
        Native950InventionGizmoRemoveUi.close(p);
        Native950SpiritTreeRooterUi.close(p);
        Native950FairyRingUi.close(p);
        Native950InventionDiscoveryUi.close(p);
        Native950InventionMachineUi.close(p);
        Native950InventionGizmoBagUi.close(p);
        Native950InventionSiphonUi.close(p);
        Native950InventionSpringUi.close(p);
        Native950InventionGizmoUi.close(p);
        Native950InventionInfoUi.close(p);
        Native950InventionTechTree.close(p);
        Central c = central(p);
        if (c != null) closeCentral(p, c.iface);
    }

    // ------------------------------------------------------------------ router hooks (one marked line each)

    /** Interface button on any Invention screen. True when an Invention screen claimed it. */
    public static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (p == null || a == null) return false;
        if(Native950ArchaeologyFixateUi.handle(p,a))return true;
        if(Native950DgRing.handle(p,a))return true;
        if(Native950DgConstruction.handle(p,a))return true;
        if(Native950HoardstalkerRingUi.handle(p,a))return true;
          if(Native950DivinationHallUi.handle(p,a))return true;
        if(Native950HousingNexusConfigUi.handle(p,a))return true;
        if(Native950HousingNexusUi.handle(p,a))return true;
        if(Native950OptionSelector.handle(p,a))return true; // DIALOGUE-UI
        if(Native950TravelMapUi.handle(p,a))return true; // DIALOGUE-UI
        if(Native950SpiritTreeMapUi.handle(p,a))return true; // DIALOGUE-UI
        if(Native950BossInstanceWindow.handle(p,a))return true; // DIALOGUE-UI (the boss hooks route it first)
        if(Native950RunecraftingSkills15Hood.handle(p,a))return true; // SKILLS15 runecrafting: wicked hood interface 1153
        if(Native950RunecraftingSkills15Rewards.handle(p,a))return true; // SKILLS15 runecrafting: Runecrafting Guild Rewards 779
        return Native950HunterImpBoxUi.handle(p,a) || Native950InventionCheckUi.handle(p,a) || Native950ArchaeologyTeleportUi.handle(p,a) || Native950InventionConfirmUi.handle(p,a) || Native950InventionGizmoRemoveUi.handle(p,a) || Native950SpiritTreeRooterUi.handle(p,a) || Native950FairyRingUi.handle(p,a) || Native950InventionSpringUi.handle(p,a) || Native950InventionDiscoveryUi.handle(p,a) || Native950InventionGizmoBagUi.handle(p,a) || Native950InventionMachineUi.handle(p,a) || Native950InventionSiphonUi.handle(p,a) || Native950InventionGizmoUi.handle(p, a) || Native950InventionInfoUi.handle(p, a) || Native950InventionTechTree.handle(p, a);
    }

    /** Drag between components of an Invention screen. */
    public static boolean drag(Player p, Native950Actions.DragAction a) {
        if (p == null || a == null) return false;
        return Native950HousingNexusConfigUi.drag(p,a) || Native950InventionDiscoveryUi.drag(p,a) || Native950InventionGizmoUi.drag(p, a);
    }

    /** CloseModalAction: true when an Invention screen owned it (a fresh open's settling close is swallowed). */
    public static boolean closeModal(Player p) {
        Central c = central(p);
        if (c == null) return false;
        if (System.nanoTime() - c.openedNanos < CLOSE_GRACE_NANOS) return true;
        closeAll(p);
        return true;
    }

    /** Once per tick: retire screens the player walked away from, and let open screens refresh. */
    public static void tick(Player p) {
        if (p == null) return;
        Native950DgRing.tick(p);
        Native950DgConstruction.tickUi(p);
        Native950HoardstalkerRingUi.tick(p);
        Native950DivinationHallUi.tick(p);
        Native950HousingNexusConfigUi.tick(p);
        Native950HousingNexusUi.tick(p);
        Native950ArchaeologyFixateUi.tick(p);
        Native950ArchaeologyTeleportUi.tick(p);
        Native950OptionSelector.tick(p); // DIALOGUE-UI
        Native950TravelMapUi.tick(p); // DIALOGUE-UI
        Native950SpiritTreeMapUi.tick(p); // DIALOGUE-UI
        Native950BossInstanceWindow.tick(p); // DIALOGUE-UI
        Native950RunecraftingSkills15Hood.tick(p); // SKILLS15 runecrafting: wicked hood interface 1153
        Native950RunecraftingSkills15Rewards.tick(p); // SKILLS15 runecrafting: Runecrafting Guild Rewards 779
        Native950InventionConfirmUi.tick(p);
        Native950HunterImpBoxUi.tick(p);
        Native950InventionCheckUi.tick(p);
        Native950InventionGizmoRemoveUi.tick(p);
        Native950SpiritTreeRooterUi.tick(p);
        Native950FairyRingUi.tick(p);
        Native950InventionDiscoveryUi.tick(p);
        Native950InventionSiphonUi.tick(p);
        Native950InventionSpringUi.tick(p);
        Native950InventionGizmoBagUi.tick(p);
        Native950InventionGizmoUi.tick(p);
        Native950InventionInfoUi.tick(p);
        Native950InventionTechTree.tick(p);
        Native950InventionMachines.tick(p);
        Native950InventionMachineUi.tick(p);
    }

    /** True when root 1477's central host is empty or holds an Invention screen (never replace another feature's). */
    static boolean centralFree(Player p) {
        return p.getInterfaceManager() != null && (!p.getInterfaceManager().containsInterfaceAtParent(ROOT, HOST) || central(p) != null);
    }
}
