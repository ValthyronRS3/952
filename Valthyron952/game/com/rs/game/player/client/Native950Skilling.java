package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

/** Native inventory boundary for the original910 Action/ActionManager skill actions. */
public final class Native950Skilling {
    /**
     * MEASURED TICK CONVENTION - merge round 2.
     *
     * <p>{@code ActionManager.process()} runs {@code processWithDelay()} only when
     * {@code actionDelay == 0} and then does {@code actionDelay += n}, so the next n ticks are
     * burned by the decrement branch. An action whose intended cadence is T ticks must therefore
     * return <b>T-1</b>. Instrumented against the real {@code Player.processEntity()} loop by
     * {@code tools/Native950TickConventionProbe.java}: return 0 gives a gap of 1, 1 gives 2,
     * 2 gives 3, 3 gives 4, 4 gives 5 and 5 gives 6.</p>
     *
     * <p>Returning the wiki's T verbatim makes the action about 20-25% slower than retail. Every
     * gathering and production loop in this layer goes through here so the convention is one
     * greppable rule rather than a per-skill habit.</p>
     */
    public static int cadence(int intendedTicks) { return intendedTicks <= 1 ? 0 : intendedTicks - 1; }

    /** Session ownership must survive Entity.reset's clearing of temporary gameplay attributes. */
    private static final io.netty.util.AttributeKey<Binding> CONTAINERS =
            io.netty.util.AttributeKey.valueOf("native950.skilling.session.containers");
    private static final class Binding {
        final Player player;final io.netty.channel.Channel channel;final Native950Containers containers;
        Binding(Player p,io.netty.channel.Channel ch,Native950Containers c){player=p;channel=ch;containers=c;}
    }
    private Native950Skilling() { }
    static void attach(Player player, Native950Containers containers) {
        if(player==null||!player.isNative950()||containers==null||!containers.ownedBy(player))
            throw new IllegalArgumentException("Native containers must belong to their session player");
        io.netty.channel.Channel channel=player.getRealChannel();
        if(channel==null||!channel.isActive())throw new IllegalArgumentException("An active native session channel is required");
        channel.attr(CONTAINERS).set(new Binding(player,channel,containers));
    }
    static void detach(Player player) { detach(player,null); }
    /** A stale interaction owner cannot detach the replacement session's container boundary. */
    static void detach(Player player,Native950Containers expected) {
        if(player==null||!player.isNative950())return;
        io.netty.channel.Channel channel=player.getRealChannel();if(channel==null)return;
        io.netty.util.Attribute<Binding> attribute=channel.attr(CONTAINERS);Binding prior=attribute.get();
        if(prior!=null&&prior.player==player&&(expected==null||prior.containers==expected))attribute.compareAndSet(prior,null);
    }
    static Native950Containers containers(Player player) {
        if(player==null||!player.isNative950())return null;
        io.netty.channel.Channel channel=player.getRealChannel();if(channel==null||!channel.isActive())return null;
        Binding binding=channel.attr(CONTAINERS).get();
        return binding!=null&&binding.player==player&&binding.channel==channel&&binding.containers.ownedBy(player)?binding.containers:null;
    }
    public static Native950ItemCatalog.Entry itemType(Player player, int id) {
        if (id < 0 || id > Native950ItemCatalog.MAX_ITEM_ID) return null;
        Native950Containers containers = containers(player);
        return containers == null ? null : containers.itemType(id);
    }
    public static boolean hasSpace(Player player, int id, int amount) {
        if (id < 0 || id > Native950ItemCatalog.MAX_ITEM_ID || amount < 1) return false;
        Native950Containers containers = containers(player);
        return containers != null && containers.canReceiveItem(new Item(id, amount));
    }
    public static boolean giveItem(Player player, int id, int amount) {
        if (id < 0 || id > Native950ItemCatalog.MAX_ITEM_ID || amount < 1) return false;
        if (Native950DivinationPorter.bank(player, new Item[]{new Item(id, amount)}).length == 0) return true; // SKILLS11 divination: sign of the porter
        Native950Containers containers = containers(player);
        return containers != null && player.getControlerManager().canAddInventoryItem(id, amount)
                && containers.receiveGroundItem(new Item(id, amount)).moved == amount;
    }
    public static boolean canGiveItems(Player player, Item[] rewards) {
        Native950Containers containers = containers(player);
        if (containers == null || !containers.canReceiveItems(rewards)) return false;
        for (Item item : rewards)
            if (!player.getControlerManager().canAddInventoryItem(item.getId(), item.getAmount())) return false;
        return true;
    }
    /** Multi-output harvests never grant just the first reward when the rest do not fit. */
    public static boolean giveItems(Player player, Item[] rewards) {
        Item[] kept = Native950DivinationPorter.bank(player, rewards); if (kept != rewards) { if (kept.length == 0) return true; rewards = kept; } // SKILLS11 divination: sign of the porter
        return canGiveItems(player, rewards) && containers(player).receiveItems(rewards);
    }
    public static boolean canExchange(Player player, Item[] consumed, Item[] produced) {
        if(Native950CurrencyPouchCosts.uses(player,consumed))return Native950CurrencyPouchCosts.canExchange(player,consumed,produced);
        if(Native950Nexus.uses(player,consumed))return Native950Nexus.canExchange(player,consumed,produced);
        if(Native950RunePouchCosts.uses(player,consumed))return Native950RunePouchCosts.canExchange(player,consumed,produced);
        Native950Containers containers = containers(player);
        return containers != null && containers.canExchangeItems(consumed, produced);
    }

    /** Shared production boundary: refused output/capacity never destroys ingredients or grants XP. */
    public static boolean exchange(Player player, Item[] consumed, Item[] produced) {
        if(Native950CurrencyPouchCosts.uses(player,consumed))return Native950CurrencyPouchCosts.exchange(player,consumed,produced);
        if(Native950Nexus.uses(player,consumed))return Native950Nexus.exchange(player,consumed,produced);
        if(Native950RunePouchCosts.uses(player,consumed))return Native950RunePouchCosts.exchange(player,consumed,produced);
        Native950Containers containers = containers(player);
        if (containers == null || !containers.canExchangeItems(consumed, produced)) return false;
        for (Item item : consumed)
            if (!player.getControlerManager().canDeleteInventoryItem(item.getId(), item.getAmount())) return false;
        for (Item item : produced)
            if (!player.getControlerManager().canAddInventoryItem(item.getId(), item.getAmount())) return false;
        return containers.exchangeItems(consumed, produced);
    }

    /** Inventory menu actions consume the selected resource, including duplicate ordinary items. */
    public static boolean canExchangeSlot(Player player, int slot, int expectedId, int amount, Item[] produced) {
        Native950Containers containers = containers(player);
        if (containers == null || !containers.ownsInventory(player) || slot < 0 || slot >= Native950Containers.INVENTORY_SIZE) return false;
        Item selected = player.getInventory().getItem(slot);
        return selected != null && containers.canExchangeSlot(slot, selected, expectedId, selected.getAmount(), amount, produced);
    }

    /** Preserve the original selected object and quantity through every controller decision. */
    public static boolean exchangeSlot(Player player, int slot, int expectedId, int amount, Item[] produced) {
        Native950Containers containers = containers(player);
        if (containers == null || !containers.ownsInventory(player) || slot < 0 || slot >= Native950Containers.INVENTORY_SIZE) return false;
        Item selected = player.getInventory().getItem(slot);
        if (selected == null) return false;
        int selectedAmount = selected.getAmount();
        if (!containers.canExchangeSlot(slot, selected, expectedId, selectedAmount, amount, produced)) return false;
        if (!player.getControlerManager().canDeleteInventoryItem(expectedId, amount)) return false;
        for (Item item : produced)
            if (!player.getControlerManager().canAddInventoryItem(item.getId(), item.getAmount())) return false;
        return containers.exchangeSlot(slot, selected, expectedId, selectedAmount, amount, produced);
    }

    /** Controller callbacks cannot swap either selected object underneath a two-item operation. */
    public static boolean exchangePair(Player player,int aSlot,int aId,int bSlot,int bId,Item[] produced) {
        Native950Containers c=containers(player);
        if(c==null||!c.ownsInventory(player)||aSlot<0||aSlot>=28||bSlot<0||bSlot>=28||aSlot==bSlot||produced==null)return false;
        Item a=player.getInventory().getItem(aSlot),b=player.getInventory().getItem(bSlot);
        if(a==null||b==null||a.getId()!=aId||b.getId()!=bId)return false;
        int aAmount=a.getAmount(),bAmount=b.getAmount();
        if(!player.getControlerManager().canDeleteInventoryItem(aId,1)||!player.getControlerManager().canDeleteInventoryItem(bId,1))return false;
        for(Item item:produced)if(item==null||!player.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
        return c.exchangePairSlots(aSlot,a,aId,aAmount,bSlot,b,bId,bAmount,produced);
    }

    public static boolean consumeItem(Player player, int id, int amount) {
        if (id < 0 || id > Native950ItemCatalog.MAX_ITEM_ID || amount < 1) return false;
        Native950Containers containers = containers(player);
        return containers != null && player.getControlerManager().canDeleteInventoryItem(id, amount)
                && containers.consumeItem(id, amount);
    }
}
