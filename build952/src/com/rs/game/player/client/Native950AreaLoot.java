package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Area loot (RS3 wiki "Drops", section "Loot interface" / "Area loot", fetched 27 Sep 2026): taking a floor item
 * while two or more takeable items lie within a 15x15 grid (seven-tile radius) opens the loot window instead,
 * listing them most valuable first (Grand Exchange guide price; cache value for untradeables); "Loot all" takes
 * every item that fits, a slot click takes that one item.
 *
 * <p>Client binding: layout slot1028 (enum7716 -> struct31389 "Loot") names wrapper param3503 = 1477:704 and
 * content host param3505 = 1477:706, the same pair every working layout window uses (Familiar 124/126,
 * Quests 375/377, Central 733/736). The client's own open test (CS8081 via CS8181) reads param3505, and the
 * window's onload (CS11407) unhides 1477:704. 1477:705 is param3504, not the host: mounting there left the
 * window invisible. Buttons21/29 own Loot all/custom (24/32 are text labels). CS11409/11410 author inventory773
 * item actions on dynamic children of1622:11;10 is the background and12 is its hover decoration.
 *
 * <p>APPROXIMATIONS/LIMITS: the Lorehound 8-tile radius is not modelled; the
 * items are not taken across the Castle Wars/Sinkholes/Prifddinas waterfall
 * exclusions because none of those areas is native.
 */
public final class Native950AreaLoot {
    // Layout slot1028 / struct31389: wrapper param3503 = 704, content host param3505 = 706.
    public static final int INTERFACE = 1622, INV = 773, ROOT = 1477, WRAPPER = 704, HOST = 706, RADIUS = 7, MAX_ROWS = 64;
    static final int LOOT_ALL = 21, LOOT_CUSTOM = 29, ITEMS = 11, CLOSE = 8;
    // 952 (cache 2779): the window is interface 1678 (bar 1678:2 with Loot all 24, Loot custom 22, settings 14,
    // view drops 15) and the item grid 1622 sits inside it at 1678:17 (client script 21473). 1622 itself has
    // seven components; the items are dynamic children of 1622:5, op 1 Take, op 2 Examine (scripts 11407-11410).
    static final int FRAME = 1678, FRAME_GRID = 17, FRAME_ALL = 24, FRAME_CUSTOM = 22, ITEMS_952 = 5;
    private static boolean v952() { return com.rs.network.protocol.modern950.Root952.active(); }
    private final Player player;
    private final Channel channel;
    private final Native950Containers containers;
    private final List<FloorItem> rows = new ArrayList<>();
    private boolean open;
    private static final java.util.Map<Player,java.lang.ref.WeakReference<Native950AreaLoot>> ACTIVE=new java.util.WeakHashMap<>();

    public Native950AreaLoot(Player player, Channel channel, Native950Containers containers) {
        this.player = Objects.requireNonNull(player); this.channel = channel; this.containers = containers;
        ACTIVE.put(player,new java.lang.ref.WeakReference<>(this));
    }
    public boolean isOpen() { return open; }
    private static final Object DISABLED = new Object();
    /** Temporary fixture override; the native Settings control is persisted separately. */
    public static void setEnabled(Player p, boolean on) { if (on) p.getTemporaryAttributtes().remove(DISABLED); else p.getTemporaryAttributtes().put(DISABLED, Boolean.TRUE); }
    public static boolean enabled(Player p) { return p != null && !p.getTemporaryAttributtes().containsKey(DISABLED)
            &&Native950DropSocialSettings.enabled(p,Native950DropSocialSettings.MULTIPLE); }
    static void settingsChanged(Player p){java.lang.ref.WeakReference<Native950AreaLoot> ref=ACTIVE.get(p);Native950AreaLoot loot=ref==null?null:ref.get();if(loot!=null)loot.close();}
    List<FloorItem> rows() { return rows; }

    static long value(FloorItem f) {
        int id = f.getId();
        ItemDefinitions d = Native950CacheItems.definition(id);
        int base = d != null && d.certTemplateId >= 0 && d.certId >= 0 ? d.certId : id;
        long each = Native950GrandExchangeCatalog.guidePrice(base);
        if (each < 0 && d != null) each = d.value;
        return Math.max(0, each) * Math.max(1, (long) f.getAmount());
    }
    /** Every takeable item within the radius, most valuable first (newest first among equals). */
    static List<FloorItem> around(Player p) {
        return around(p,p,RADIUS);
    }
    private static List<FloorItem> around(Player p,WorldTile centre,int radius) {
        List<FloorItem> out = new ArrayList<>();
        for (int rx = -1; rx <= 1; rx++) for (int ry = -1; ry <= 1; ry++) {
            int regionId = ((p.getX() >> 6) + rx) << 8 | ((p.getY() >> 6) + ry);
            com.rs.game.Region region = World.getRegion(regionId, false);
            if (region == null) continue;
            List<FloorItem> pile = region.getGroundItemsSafe();
            if (pile == null) continue;
            for (FloorItem f : pile) {
                WorldTile t = f.getTile();
                if (f.isNative950() && t.getPlane() == p.getPlane() && Math.abs(t.getX() - centre.getX()) <= radius
                        && Math.abs(t.getY() - centre.getY()) <= radius && Native950GroundPickup.mayTake(p, f)) out.add(f);
            }
        }
        java.util.Collections.reverse(out); // the region list is oldest first; equal values keep newest first
        out.sort(Comparator.comparingLong(Native950AreaLoot::value).reversed());
        return out.size() > MAX_ROWS ? new ArrayList<>(out.subList(0, MAX_ROWS)) : out;
    }

    /** Called with the clicked floor item once the player has arrived. True when the loot window took over. */
    public boolean offer(FloorItem clicked) {
        if (channel == null || clicked == null || !clicked.isNative950() || !enabled(player)) return false;
        boolean area=Native950DropSocialSettings.enabled(player,Native950DropSocialSettings.AREA);
        List<FloorItem> found = around(player,area?player:clicked.getTile(),area?RADIUS:0);
        int minimum=Native950DropSocialSettings.enabled(player,Native950DropSocialSettings.SINGLE)?1:2;
        if (found.size() < minimum || !found.contains(clicked)) return false;
        rows.clear(); rows.addAll(found);
        if (!open) {
            Native950QuestPinFile.verify("/native950/area-loot-window-950.properties");
            if (v952()) {
                channel.write(Native950Packets.openSub(ROOT, HOST, FRAME, true));
                channel.write(Native950Packets.openSub(FRAME, FRAME_GRID, INTERFACE, true));
            } else channel.write(Native950Packets.openSub(ROOT, HOST, INTERFACE, true));
            player.getInterfaceManager().registerNativeOpen(INTERFACE, ROOT, HOST);
            channel.write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
            channel.write(Native950Packets.runClientScript(1364));
            open = true;
        }
        publish();
        return true;
    }
    private void publish() {
        int[] ids = new int[rows.size()], amounts = new int[rows.size()];
        for (int i = 0; i < rows.size(); i++) { ids[i] = rows.get(i).getId(); amounts[i] = rows.get(i).getAmount(); }
        channel.write(Native950Packets.inventoryFull(INV, false, ids, amounts));
        if (v952()) {
            if (!rows.isEmpty()) channel.write(Native950Packets.interfaceEvents(INTERFACE, ITEMS_952, 0, rows.size() - 1, 6));
            for (int component : new int[]{FRAME_ALL, FRAME_CUSTOM, 14, 15})
                channel.write(Native950Packets.interfaceEvents(FRAME, component, -1, -1, 2));
            channel.flush(); return;
        }
        if (!rows.isEmpty()) channel.write(Native950Packets.interfaceEvents(INTERFACE, ITEMS, 0, rows.size() - 1, 6));
        for (int component : new int[]{LOOT_ALL, LOOT_CUSTOM, CLOSE})
            channel.write(Native950Packets.interfaceEvents(INTERFACE, component, -1, -1, 2));
        channel.flush();
    }

    public boolean handle(Native950Actions.InterfaceAction a) {
        if (open && v952()) {
            if (a.interfaceId() == FRAME) {
                if (a.option() == 1 && (a.componentId() == FRAME_ALL || a.componentId() == FRAME_CUSTOM)) takeAll(a.componentId() == FRAME_CUSTOM);
                return true;
            }
            if (a.interfaceId() != INTERFACE) return false;
            if (a.componentId() != ITEMS_952 || a.slot() < 0 || a.slot() >= rows.size()) return true;
            if (a.option() == 2) { player.sendMessage(Native950Production.name(rows.get(a.slot()).getId())); return true; }
            if (a.option() == 1) { take(rows.get(a.slot()), true); refreshOrClose(); }
            return true;
        }
        if (!open || a.interfaceId() != INTERFACE) return false;
        if (a.componentId() == ITEMS && a.slot() >= 0 && a.slot() < rows.size()
                && (a.itemId() == -1 || a.itemId() == rows.get(a.slot()).getId()) && a.option() == 2) {
            player.sendMessage(Native950Production.name(rows.get(a.slot()).getId())); return true;
        }
        if(a.option()!=1)return true;
        if (a.componentId()==CLOSE && a.slot()==-1 && a.itemId()==-1) {close();return true;}
        if ((a.componentId() == LOOT_ALL || a.componentId() == LOOT_CUSTOM) && a.slot()==-1 && a.itemId()==-1) { takeAll(a.componentId()==LOOT_CUSTOM); return true; }
        if (a.componentId() == ITEMS && a.slot() >= 0 && a.slot() < rows.size()
                && (a.itemId() == -1 || a.itemId() == rows.get(a.slot()).getId())) {
            take(rows.get(a.slot()), true);
            refreshOrClose();
            return true;
        }
        return true;
    }
    /** "Loot all": most valuable first, stopping at the first item the backpack cannot take. */
    int takeAll() {
        return takeAll(false);
    }
    private int takeAll(boolean custom) {
        int taken = 0;
        for (FloorItem f : new ArrayList<>(rows)) {
            if(custom&&!Native950DropSocialSettings.customLoot(player,f))continue;
            Native950Containers.Result r = take(f, false);
            if (r.moved > 0) taken++;
            else if (r == Native950Containers.Result.STALE) continue;
            else { player.sendMessage("You do not have enough backpack space to loot everything."); break; }
        }
        refreshOrClose();
        return taken;
    }
    private Native950Containers.Result take(FloorItem f, boolean report) {
        Native950Containers.Result r = Native950DropSocialSettings.enabled(player,Native950DropSocialSettings.AREA)
                ?Native950GroundPickup.takeInArea(player, containers, f, RADIUS):Native950GroundPickup.take(player,containers,f);
        if (r.moved > 0) rows.remove(f);
        else if (report && r.reason != null) player.sendMessage(r.reason);
        if (r == Native950Containers.Result.STALE) rows.remove(f);
        return r;
    }
    private void refreshOrClose() {
        rows.removeIf(f -> !Native950GroundPickup.mayTake(player, f) || !stillOnFloor(f));
        if (rows.isEmpty()) close(); else publish();
    }
    private static boolean stillOnFloor(FloorItem f) {
        List<FloorItem> pile = World.getRegion(f.getTile().getRegionId()).getGroundItemsSafe();
        return pile != null && pile.stream().anyMatch(c -> c == f);
    }
    public void close() {
        if (!open) return;
        open = false; rows.clear();
        if (channel != null) {
            channel.write(Native950Packets.inventoryFull(INV, false, new int[0], new int[0]));
            if (v952()) channel.write(Native950Packets.closeSub(FRAME, FRAME_GRID));
            channel.write(Native950Packets.closeSub(ROOT, HOST));
            channel.write(Native950Packets.hideInterface(ROOT, WRAPPER, true));
        }
        player.getInterfaceManager().unregisterNativeOpen(INTERFACE);
    }
}
