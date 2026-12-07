package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/** One-shot currency withdrawal input; walking, closing, inventory changes and logout retire it. */
final class Native950CurrencyPouchInput {
    private static final Object KEY = new Object();
    static final class Pending {
        final int item; final long balance, expires = System.nanoTime() + 120_000_000_000L;
        final Channel channel; final Object controller; final WorldTile tile;
        final Native950Containers containers; final Native950Containers.Snapshot inventory;
        Pending(Player p, int item) {
            this.item = item; balance = Native950CurrencyPouch.storedAmount(p, item);
            channel = p.getRealChannel(); controller = p.getControlerManager().getControler(); tile = new WorldTile(p);
            containers = Native950Skilling.containers(p); inventory = containers.inventorySnapshot();
        }
        boolean current(Player p) {
            return Native950QuestExchange.ready(p) && channel == p.getRealChannel() && channel.isActive()
                    && controller == p.getControlerManager().getControler() && tile.matches(p) && System.nanoTime() < expires
                    && Native950Skilling.containers(p) == containers && inventory.same(containers.inventorySnapshot())
                    && Native950CurrencyPouch.storedAmount(p, item) == balance;
        }
    }
    static void open(Player p, int item) {
        if (!Native950QuestExchange.ready(p) || Native950Skilling.containers(p) == null || p.getTemporaryAttributtes().containsKey(KEY)) return;
        if (Native950CurrencyPouch.storedAmount(p, item) <= 0) { p.sendMessage("You have none of that currency in your pouch."); return; }
        Native950QuantityInput.verify(); Pending request = new Pending(p, item); p.getTemporaryAttributtes().put(KEY, request);
        Channel c = request.channel;
        c.write(Native950Packets.openSub(1477, 750, 1418, true)); c.write(Native950Packets.openSub(1418, 2, 1469, true));
        c.write(Native950Packets.hideInterface(1477, 748, false));
        c.write(Native950Packets.runClientScript(17396, "How many would you like to withdraw?"));
    }
    static boolean count(Player p, long amount) {
        Object value = p.getTemporaryAttributtes().get(KEY); if (!(value instanceof Pending)) return false;
        Pending request = (Pending)value; boolean current = request.current(p); cancel(p);
        if (current && amount > 0) Native950CurrencyPouch.withdraw(p, request.item, Math.min(amount, request.balance));
        return true;
    }
    static void cancel(Player p) {
        Object value = p.getTemporaryAttributtes().remove(KEY); if (!(value instanceof Pending)) return;
        Channel c = ((Pending)value).channel;
        if (c != null && c.isActive()) for (Native950Packets.Packet packet : new Native950QuantityInput().cancelPackets()) c.write(packet);
    }
    static void tick(Player p) {
        Object value = p.getTemporaryAttributtes().get(KEY);
        if (value instanceof Pending && !((Pending)value).current(p)) cancel(p);
    }
}
