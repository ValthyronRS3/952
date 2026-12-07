package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * QUICKWINS area loot on the paired 950 cache: the loot window binding (1622:24/32 text in the cache), real
 * native floor items around a player, the 15x15 grid, value ordering, slot take, "Loot all", the single-item
 * fallback, a full backpack and the inventory-773 / 1477:706 packets. No listener, no save writes.
 */
public final class Native950AreaLootAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { routedPickup(); check(); return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: area loot - loot window 1622 (Loot all / Loot custom) bound; 7-tile radius; most valuable first; "
                + "slot take; Loot all; single item keeps the ordinary Take; full backpack stops Loot all; inv 773 + 1477:706 packets");
    }

    static void check() throws Exception {
        require(text(1622, 24, "loot all") && text(1622, 32, "loot custom"), "1622 is still the loot window");
        WorldTile at = new WorldTile(3222, 3218, 0);
        World.getRegion(at.getRegionId(), true);
        EmbeddedChannel playerChannel = new EmbeddedChannel(new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread()));
        Player p = Player.createNative950("arealoot-probe", at, playerChannel);
        p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, 1); World.updateEntityRegion(p);
        p.loadMapRegions(); p.setClientHasLoadedMapRegion(); p.resetMasks();
        Native950Containers containers = new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>()).withLegacyDrops());
        Native950Skilling.attach(p, containers);
        EmbeddedChannel ui = new EmbeddedChannel();
        Native950AreaLoot loot = new Native950AreaLoot(p, ui, containers);

        FloorItem bones = drop(p, 526, 1, at.transform(1, 0, 0));
        require(!loot.offer(bones), "A single item keeps the ordinary Take");
        FloorItem coins = drop(p, 995, 500, at.transform(0, 3, 0));
        FloorItem plate = drop(p, 45543, 1, at.transform(-6, 2, 0));
        FloorItem far = drop(p, 45541, 1, at.transform(9, 0, 0));
        require(loot.offer(bones) && loot.isOpen(), "Two or more items open the loot window");
        List<FloorItem> rows = loot.rows();
        require(rows.size() == 3 && !rows.contains(far), "Only the 15x15 grid: " + rows.size());
        require(rows.get(0) == plate && rows.get(2) == bones, "Most valuable first: " + rows.get(0).getId() + "," + rows.get(1).getId() + "," + rows.get(2).getId());
        List<Native950Packets.Packet> opened = drain(ui);
        require(has(opened, Native950Packets.openSub(1477, 706, 1622, true)), "Mounted in the 1477:706 loot slot host (struct31389 param3505)");
        require(has(opened, Native950Packets.hideInterface(1477, 704, false)), "Open shows the loot slot wrapper 1477:704 (param3503)");
        require(!has(opened, Native950Packets.openSub(1477, 705, 1622, true)), "Nothing mounts in param3504 1477:705");
        loot.offer(bones); // re-publish to inspect the container frame
        require(packet(ui, Native950Packets.inventoryFull(773, false, new int[]{45543, 995, 526}, new int[]{1, 500, 1})), "Inventory 773 lists the rows");

        loot.handle(click(1622,24,-1));require(stillThere(plate)&&stillThere(coins),"Text label cannot collect loot");
        require(loot.handle(click(1622, 11, 0)) && p.getInventory().containsItem(45543, 1), "Slot click takes the platebody");
        require(loot.rows().size() == 2, "Row removed after taking");
        require(loot.handle(click(1622, 21, -1)) && p.getInventory().containsItem(995, 500) && p.getInventory().containsItem(526, 1), "Loot all");
        require(!loot.isOpen(), "Window closes when empty");
        require(stillThere(far), "Out-of-range item untouched");

        // Full backpack: Loot all stops.
        for (int i = 0; i < 28; i++) if (p.getInventory().getItem(i) == null) p.getInventory().getItems().set(i, new Item(1511, 1));
        FloorItem a = drop(p, 1513, 1, at.transform(1, 1, 0)), b = drop(p, 1515, 1, at.transform(-1, -1, 0));
        require(loot.offer(a), "Offer with a full backpack");
        loot.handle(click(1622, 21, -1));
        require(stillThere(a) && stillThere(b), "Nothing taken into a full backpack");
        loot.close();
        require(packet(ui,Native950Packets.hideInterface(1477,704,true)),"Close hides the native loot layer");
    }

    static void routedPickup() {
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
            Native950GroundItemsView view=new Native950GroundItemsView(Thread.currentThread(),packet->f.channel.write(packet));
            f.input.attachGroundItems(view);
            WorldTile tile=new WorldTile(f.player);
            FloorItem bones=drop(f.player,526,1,tile),coins=drop(f.player,995,100,tile);
            view.refresh(f.player);f.drain();
            io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(9);
            b.writeByte((22+f.clientCipher.getAsInt())&255);b.writeByte(128);b.writeShort(tile.getX());b.writeShort(tile.getY());b.writeMedium(526);
            f.send(b);f.run(1);
            require(f.player.getInterfaceManager().getInterfaceParentId(1622)==((1477<<16)|706),"Real ground Take mounts loot in the cache-authored host");
            Native950CurrencyPouchAcceptance.ifButton(f,1622,21,-1,-1,1);f.run(1);
            require(f.amount(526)==1&&f.amount(995)==100&&!stillThere(bones)&&!stillThere(coins),"Encrypted Loot all transfers the NPC-style drops exactly once");
            Native950CurrencyPouchAcceptance.ifButton(f,1622,21,-1,-1,1);f.run(1);
            require(f.amount(526)==1&&f.amount(995)==100,"Replayed loot click cannot duplicate items");
            System.out.println("PASS: encrypted ground Take -> visible loot host706 -> button21 -> inventory; replay refused");
        }
    }

    static FloorItem drop(Player owner, int id, int amount, WorldTile tile) {
        FloorItem f = World.addGroundItem(new Item(id, amount), tile, owner, true, 60, 2, 120, false);
        require(f != null && f.isNative950(), "Native floor item " + id);
        return f;
    }
    static boolean stillThere(FloorItem f) { return World.getRegion(f.getTile().getRegionId()).getGroundItemsSafe().stream().anyMatch(c -> c == f); }
    static boolean text(int iface, int comp, String needle) {
        byte[] b = Cache.STORE.getIndexes()[3].getFile(iface, comp);
        return b != null && new String(b, java.nio.charset.StandardCharsets.ISO_8859_1).toLowerCase().contains(needle);
    }
    static Native950Actions.InterfaceAction click(int inter, int comp, int slot) {
        int h = inter << 16 | comp;
        byte[] b = {(byte) 255, (byte) 255, (byte) 255, (byte) (h >> 16), (byte) (h >> 24), (byte) h, (byte) (h >> 8), (byte) (slot >> 8), (byte) slot};
        return (Native950Actions.InterfaceAction) Native950Actions.decode(18, b);
    }
    static List<Native950Packets.Packet> drain(EmbeddedChannel c) {
        List<Native950Packets.Packet> out = new java.util.ArrayList<>(); Object o; c.flush();
        while ((o = c.readOutbound()) != null) if (o instanceof Native950Packets.Packet) out.add((Native950Packets.Packet) o);
        return out;
    }
    static boolean has(List<Native950Packets.Packet> packets, Native950Packets.Packet expected) {
        for (Native950Packets.Packet p : packets) if (p.type() == expected.type() && Arrays.equals(p.payload(), expected.payload())) return true;
        return false;
    }
    static boolean packet(EmbeddedChannel c, Native950Packets.Packet expected) {
        Object o; boolean found = false; c.flush();
        while ((o = c.readOutbound()) != null) if (o instanceof Native950Packets.Packet) {
            Native950Packets.Packet p = (Native950Packets.Packet) o;
            found |= p.type() == expected.type() && Arrays.equals(p.payload(), expected.payload());
        }
        return found;
    }
    static void require(boolean ok, String what) { if (!ok) throw new IllegalStateException("FAIL: " + what); }
}
