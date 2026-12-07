package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.Objects;

/**
 * Inbound adapter for the shop screen: the clicks that buy and sell.
 *
 * <p>Verified950 grid actions route through ShopViewer to Native950ShopTransactions.
 * Native coin purchases and sales stage the complete item/coin exchange, run controller policies,
 * and recheck session, screen, inventory, stock and pouch ownership before committing once.
 * Non-coin currencies and modified items are refused until their exchange semantics are ported.
 * Existing local store definitions and account restrictions remain in ShopViewer/ShopDataParser;
 * cache-pinned ordinary merchant routes live in Native950Shops. Coin prices follow the client's
 * own scripts; see {@link Native950ShopPrices}.
 *
 * <h2>What the client does, read from its scripts</h2>
 * <ul>
 * <li><b>One grid, two tabs.</b> The Sell and Buy tabs (1265:32 and 1265:41) switch what grid 1265:20
 * shows. Script 6087 draws it: on the Buy tab the stock container, on the Sell tab container 93, the
 * backpack. Either way a cell's click reports its container slot, and on the Sell tab the drawn cells
 * are packed together, skipping empty backpack slots. The 910 engine keeps the mode in
 * {@code shop_buying}, sets it when a shop opens and never clears it, so the tabs set and clear it.</li>
 * <li><b>Options.</b> Scripts 6089 and 6093 label a cell's options, identically in both modes: 1 Info,
 * then Buy (or Sell) 1, 5, 10, 50, 500 and All as options 2 to 7. The one exception is the white
 * candle (item 36), whose option 3 reads "4". There is no choose-an-amount option.</li>
 * <li><b>Redrawing.</b> The grid is laid out only when a tab is chosen. When a container changes
 * later, script 6093 refreshes the cells already drawn and redraws the whole grid only for an
 * emptied cell carrying a sprite, which is the selected one. So a sale that emptied a backpack slot
 * left its cell standing - the "dead slot" a live test found - until the player switched tabs. After
 * every purchase and sale this adapter publishes the backpack and then runs script 6083, the client's
 * own no-argument rebuild: 6087 fed with the stock container, tab and display mode the client
 * already holds. The backpack goes first because the native backpack is otherwise sent later in the
 * tick, and the rebuild would draw the old one.</li>
 * </ul>
 *
 * <h2>Deliberate limits</h2>
 * <ul>
 * <li><b>Only components whose meaning is established are claimed.</b> Everything else on 1265 falls
 * through to the existing null-binding rejection exactly as before. Claiming a component whose behaviour
 * is not established is how the round-2 shop scripts crashed the client; this does not repeat it.
 * Component 217 (clicked 25 times in one live session) is now established - round 7 decoded it as the
 * window frame's "Close" - and is claimed.</li>
 * <li><b>Only the acting player's grid is rebuilt.</b> Another player viewing the same shop receives
 * the stock update and nothing more, so a stock slot that empties can stand in their grid until they
 * switch tabs. Their backpack did not change, so a rebuild for them would need no ordering, but it is
 * not wired.</li>
 * </ul>
 */
public final class Native950ShopUi {

    /** Shop screen and its inventory side, as declared in {@code ui-bindings-950.json}. */
    static final int SHOP = 1265, SHOP_INVENTORY = 1266;

    /** Stock grid, and the two display-mode toggles the 910 branch reads. */
    static final int STOCK_GRID = 20, DISPLAY_MODE_COMPACT = 46, DISPLAY_MODE_VERBOSE = 47;

    /** The Sell and Buy tabs, which switch what the one grid shows. */
    static final int SELL_TAB = 32, BUY_TAB = 41;

    /** The 910 engine's mode flag: present while buying, absent while selling. */
    static final String BUYING = "shop_buying";

    /** The shop's inventory side is one component. */
    static final int INVENTORY_GRID = 0;

    /** A grid option's amount meaning everything available. {@code ShopViewer} caps it. */
    static final int ALL = Integer.MAX_VALUE;

    /** Amounts for grid options 2..7, as scripts 6089 and 6093 label them: 1, 5, 10, 50, 500, All. */
    private static final int[] GRID_QUANTITY = {0, 0, 1, 5, 10, 50, 500, ALL};

    /** The one item whose option 3 the scripts label "4" rather than "5": the white candle. */
    static final int WHITE_CANDLE = 36;

    /** Client script 6083: rebuild the shop grid from the stock, tab and display mode the client holds. */
    static final int GRID_REDRAW_SCRIPT = 6083;

    /** Quantities the 910 branch attaches to options 2..4 on the inventory side. */
    private static final int[] SELL_QUANTITY = {0, 0, 1, 5, 10};

    private static final String UNKNOWN_OPTION = "That shop option is not available.";

    private final Player player;
    private final Channel channel;
    private final Runnable publishBackpack;

    /**
     * @param publishBackpack sends the backpack's current contents to the client now; the grid
     *                        rebuild after a trade reads that copy
     */
    public Native950ShopUi(Player player, Channel channel, Runnable publishBackpack) {
        this.player = Objects.requireNonNull(player);
        this.channel = Objects.requireNonNull(channel);
        this.publishBackpack = Objects.requireNonNull(publishBackpack);
    }

    /** The shop this player is viewing, or null. The 910 engine keeps it on the player. */
    static ShopViewer viewing(Player player) {
        if (player == null || player.getTemporaryAttributtes() == null) return null;
        Object open = player.getTemporaryAttributtes().get("Shop");
        return open instanceof ShopViewer ? (ShopViewer) open : null;
    }

    /** True while this player has a shop open, which is what makes the close below meaningful. */
    public boolean isOpen() { return viewing(player) != null; }

    /**
     * Closes an open shop.
     *
     * <p>The X in the corner does NOT arrive as a button: the 950 client sends
     * {@code CloseModalAction}, and {@code Native950Interactions.closeModal} closed the settings,
     * lodestone, skill-guide, toolbelt, forge, exit and world-map surfaces and the bank - every
     * modal except this one. So the shop stayed registered, the player stayed in
     * {@code viewingPlayers} and the "Shop" attribute stayed set, and the window would not go away.
     *
     * <p>{@code addPlayer} installed a close-interfaces event that does the real teardown, so this
     * runs the 910 path rather than unpicking its state by hand.
     */
    public void close() {
        if (viewing(player) == null) return;
        player.closeInterfaces();
    }

    /** Set by {@code ShopViewer.addPlayer} each time the shop screen is (re)built. */
    static final String OPENED_AT = "ShopOpenedAt";

    /**
     * How long after a (re)open a {@code CloseModalAction} is still the client settling the open
     * rather than the player's X.
     *
     * <p>The first attempt closed the shop on every {@code CloseModalAction} and was reverted
     * (d5a7500) because later opens stopped appearing. The explanation that fits that live result -
     * NOT separately proven - is that a reopen sends the old screen's IF_CLOSESUB and the new
     * screen's IF_OPENSUB in the same tick, the client answers the close with a
     * {@code CloseModalAction} on its next cycle, and the unconditional hook then tore the NEW screen
     * down. Such an answer lands about one tick (600 ms) after the open, and a person cannot see the
     * screen and reach its X that fast, so 1500 ms covers two ticks of delay at the cost of one extra
     * click for a very quick player. Both branches below log, so a live test shows which one fired.
     */
    static final long CLOSE_GRACE_MILLIS = 1500L;

    /**
     * The X. Called from {@code Native950Interactions.closeModal} for every
     * {@code CloseModalAction}.
     *
     * @return true when an open shop was closed
     */
    public boolean closeModal() {
        if (viewing(player) == null) return false;
        Object opened = player.getTemporaryAttributtes().get(OPENED_AT);
        long age = opened instanceof Long ? com.rs.utils.Utils.currentTimeMillis() - (Long) opened : Long.MAX_VALUE;
        if (age < CLOSE_GRACE_MILLIS) {
            System.out.println("[Valthyron952] Shop close request ignored " + age
                    + " ms after the shop opened (the client settling the open, not the X)");
            return false;
        }
        System.out.println("[Valthyron952] Shop closed by the player (CloseModalAction " + age + " ms after it opened)");
        player.closeInterfaces();
        return true;
    }

    /**
     * Routes one shop click.
     *
     * @return true when this adapter owned the click; false leaves it to the existing routing
     */
    public boolean handle(InterfaceAction action) {
        // r7 uifix: 1265:217 is the window frame's own X (1265:7 onLoad 8420 names it; op1 "Close", mask 2,
        // onOp 29). One click sends this IF_BUTTON1 and, through 29 -> 1187 -> 675, a CloseModalAction, in
        // either order, so it closes an open shop and is consumed quietly when the shop is already gone.
        if (action != null && action.interfaceId() == SHOP && action.componentId() == Native950UiFix.SHOP_FRAME_CLOSE) {
            if (action.option() == 1 && viewing(player) != null && player.getInterfaceManager().containsInterface(SHOP)) {
                System.out.println("[Valthyron952] Shop closed by the player (window X, 1265:217)");
                player.closeInterfaces();
            }
            return true;
        }
        ShopViewer shop = viewing(player);
        if (shop == null || action == null) return false;
        if(action.interfaceId()!=SHOP&&action.interfaceId()!=SHOP_INVENTORY)return false;
        if(player.getRealChannel()!=channel||!Native950ShopTransactions.available(player,shop))return true;
        int component = action.componentId(), option = action.option(), slot = action.slot();
        if((action.interfaceId()==SHOP&&component==STOCK_GRID)||(action.interfaceId()==SHOP_INVENTORY&&component==INVENTORY_GRID)){
            boolean buying=action.interfaceId()==SHOP&&player.getTemporaryAttributtes().get(BUYING)!=null;
            Item held=slot<0||slot>=28?null:player.getInventory().getItem(slot);
            int current=buying?shop.nativeStockItemId(player,slot):held==null?-1:held.getId();
            if(current<0||action.itemId()>=0&&action.itemId()!=current)return true;
        }
        // Round 6: the "Free!" section's cells (children of 1265:14, slot = container slot).
        if(action.interfaceId()==SHOP&&component==Native950FreeSamples.FREE_GRID)return freeSample(shop,option,slot,action.itemId());
        if (action.interfaceId() == SHOP) return stock(shop, component, option, slot);
        if (action.interfaceId() == SHOP_INVENTORY) return inventory(shop, component, option, slot);
        return false;
    }

    /**
     * The amount grid option {@code option} trades for {@code itemId}, or -1 when the option is not
     * an amount.
     */
    static int quantity(int option, int itemId) {
        if (option < 2 || option >= GRID_QUANTITY.length) return -1;
        return option == 3 && itemId == WHITE_CANDLE ? 4 : GRID_QUANTITY[option];
    }

    /** The shop's own grid: the tabs, the display mode, and the cells in whichever mode is showing. */
    private boolean stock(ShopViewer shop, int component, int option, int slot) {
        if (component == DISPLAY_MODE_COMPACT || component == DISPLAY_MODE_VERBOSE) {
            player.setVerboseShopDisplayMode(component == DISPLAY_MODE_VERBOSE);
            return true;
        }
        if (component == SELL_TAB || component == BUY_TAB) {
            if (component == BUY_TAB) player.getTemporaryAttributtes().put(BUYING, true);
            else player.getTemporaryAttributtes().remove(BUYING);
            System.out.println("[Valthyron952] Shop tab: " + (component == BUY_TAB ? "Buy" : "Sell"));
            return true;
        }
        if (component != STOCK_GRID) return false;
        if (slot < 0) return true;
        boolean buying = player.getTemporaryAttributtes().get(BUYING) != null;
        if (!buying) return sellFromGrid(shop, option, slot);
        player.getTemporaryAttributtes().put("ShopSelectedSlot", Integer.valueOf(slot));
        if (option == 1) { shop.sendInfo(player, slot, buying); return true; }
        if (option == Native950ActionRouter.NATIVE_EXAMINE_OPTION) { shop.sendExamine(player, slot); return true; }
        int itemId = shop.nativeStockItemId(player, slot);
        int amount = quantity(option, itemId);
        if (amount < 0) { player.sendMessage(UNKNOWN_OPTION); return true; }
        System.out.println("[Valthyron952] Shop buy: stock slot " + slot + " (item " + itemId + "), amount " + describe(amount));
        shop.handleShop(player, slot, amount);
        redrawGrid();
        return true;
    }

    /**
     * The free-sample section (round 6). Script 6089 gives its cells Info (1) and Take 1/5/10/50/500/All
     * (2..7, "Take 4" for the white candle) - the same amounts the Buy options carry - and prints
     * "Free!" instead of a price. A cell whose sample has run out is not drawn, so a click on it is stale.
     */
    private boolean freeSample(ShopViewer shop, int option, int slot, int clickedItem) {
        int itemId = Native950FreeSamples.itemAt(player, shop, slot);
        if (itemId < 0 || clickedItem >= 0 && clickedItem != itemId) return true;
        if (option == 1) { Native950FreeSamples.info(player, shop, slot); return true; }
        if (option == Native950ActionRouter.NATIVE_EXAMINE_OPTION) { Native950FreeSamples.examine(player, shop, slot); return true; }
        int amount = quantity(option, itemId);
        if (amount < 0) { player.sendMessage(UNKNOWN_OPTION); return true; }
        System.out.println("[Valthyron952] Shop take: free slot " + slot + " (item " + itemId + "), amount " + describe(amount));
        if (Native950FreeSamples.take(player, shop, slot, amount)) redrawGrid();
        return true;
    }

    /** The grid in Sell mode, where a slot is the player's backpack slot. */
    private boolean sellFromGrid(ShopViewer shop, int option, int slot) {
        if (slot >= 28) return true;
        if (option == 1) { shop.sendValue(player, slot); return true; }
        if (option == Native950ActionRouter.NATIVE_EXAMINE_OPTION) {
            player.getInventory().sendExamine(slot);
            return true;
        }
        Item held = player.getInventory().getItem(slot);
        int amount = quantity(option, held == null ? -1 : held.getId());
        if (amount < 0) { player.sendMessage(UNKNOWN_OPTION); return true; }
        System.out.println("[Valthyron952] Shop sell: backpack slot " + slot + " ("
                + (held == null ? "empty" : held.getName() + " x" + held.getAmount()) + "), amount " + describe(amount));
        shop.sell(player, slot, amount);
        redrawGrid();
        return true;
    }

    private static String describe(int amount) { return amount == ALL ? "all" : String.valueOf(amount); }

    /** Publishes the backpack, then asks the client to lay the grid out again from it. */
    private void redrawGrid() {
        publishBackpack.run();
        channel.write(Native950Packets.runClientScript(GRID_REDRAW_SCRIPT));
    }

    /** The shop's inventory side: Value, and selling at the three fixed amounts. */
    private boolean inventory(ShopViewer shop, int component, int option, int slot) {
        if (component != INVENTORY_GRID) return false;
        if (slot < 0 || slot >= 28) return true;
        if (option == 1) { shop.sendValue(player, slot); return true; }
        if (option == Native950ActionRouter.NATIVE_EXAMINE_OPTION) {
            player.getInventory().sendExamine(slot);
            return true;
        }
        if (option >= 2 && option < SELL_QUANTITY.length) {
            shop.sell(player, slot, SELL_QUANTITY[option]);
            redrawGrid();
            return true;
        }
        player.sendMessage(UNKNOWN_OPTION);
        return true;
    }
}
