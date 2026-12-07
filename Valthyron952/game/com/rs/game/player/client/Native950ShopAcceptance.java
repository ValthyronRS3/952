package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Actual-cache acceptance for opening a shop on the native path.
 *
 * <p>Shops were never routed: {@code ShopViewer.addPlayer} ends at {@code sendInterface(1265)}, and
 * the native dispatcher resolves every id through the ALLOW-LIST resolver, so an undeclared
 * interface, script, varp or container became a counted drop. The whole shop screen was therefore
 * silently discarded. This proves the declarations added to {@code ui-bindings-950.json} resolve and
 * that opening a real shop produces the expected frames with no shop packet dropped. Client
 * variables stay refused by the facade's deliberate STRICT varc policy and are asserted as such.
 */
public final class Native950ShopAcceptance {
    private static int frames, checks;

    /** A shop from data/items/shops.json with real stock. */
    private static final int GENERAL_STORE = 1;

    /** Bob, the Lumbridge axe shop: the NPC whose 950 menu carries an empty slot. */
    private static final int BOB = 519, DENSE_NPC = 1;

    public static void main(String[] args) throws Exception {
        require(args.length == 1,"Usage: Native950ShopAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(),"Fresh isolated JVM required");
            bindings();
            optionMapping();
            prices();
            ShopsDataParser.init();
            try (Fixture f = new Fixture()) { open(f); transact(f); reopen(f); wiring(f); }
            return null;
        }).get(120,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0,"Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " shop checks, " + frames
                + " parsed encrypted 950 frames; every shop packet resolves. No client variable is written"
                + " (r7: the shop name travels as the title argument of script 8420, not varcstr 2360).");
        System.out.println("LIMIT: the client LAYOUT is not verified here - only a live signed-in"
                + " check shows the screen drawn. Buy and sell clicks ARE now driven, as decoded wire"
                + " frames. The X closes the shop once the open has settled - see Native950ShopUi.closeModal."
                + " The 131 shipped shop definitions are private-server shops, not retail RS3 stores.");
    }

    /** The declarations must load and resolve under the same allow list the router installs. */
    private static Native950Bindings bindings() {
        Native950Bindings bindings = Native950Bindings.tryLoad();
        require(bindings != null,"UI binding table failed to load");
        require(bindings.interfaceId("shop") == 1265,"shop binding is not 1265");
        require(bindings.interfaceId("shop_inventory") == 1266,"shop_inventory binding is not 1266");
        require(bindings.component("shop","stock_grid") == 20,"stock_grid is not component 20");
        require(bindings.component("shop","stock_ops") == 28,"stock_ops is not component 28");
        require(bindings.component("shop","inventory_ops") == 82,"inventory_ops is not component 82");
        check("shop interfaces and components resolve under the allow list");

        // The central slot the shop mounts into, derived from enum 7716 key 1007 -> struct 21304.
        require(bindings.slot("central_interface").attach == (1477 << 16 | 736),
                "central_interface attach is not 1477:736");
        require(bindings.slot("central_interface").wrapper == (1477 << 16 | 733),
                "central_interface wrapper is not 1477:733");
        check("central interface slot 1007 resolves to 1477:736 / 1477:733");

        // The slot an interface mounted OVER the inventory occupies - the shop's sell side. The
        // 910 engine resolved this as "param 3504 + 1", arithmetic that lands on the attach in the
        // 910 cache but not in this one, and the difference is the whole defect.
        Native950Bindings.Slot inventory = bindings.slot("inventory_interface");
        require(inventory.attach == (1477 << 16 | 741), "inventory_interface attach is not 1477:741");
        require(inventory.wrapper == (1477 << 16 | 738), "inventory_interface wrapper is not 1477:738");
        int legacyArithmetic = com.rs.game.player.content.InterfaceManager
                .getComponentIdByKey(7716, com.rs.game.player.content.InterfaceManager.INVENTORY_INTERFACE_SLOT, 3504) + 1;
        require((legacyArithmetic & 0xffff) == 740,
                "The 910 arithmetic no longer yields 740 (739 on OpenRS2 2691); re-check this assertion");
        check("inventory_interface slot 1008 resolves to 1477:741 / 1477:738, not the 910 arithmetic 740");

        // The decision the LIVE server makes. The facade is fed the allow-list resolver by
        // Native950ActionRouter; a fixture that never builds a router silently runs the permissive
        // one, which accepts any component present in the cache - which is why the original program
        // saw no dropped mount while the sell side was failing to mount in the real client. Assert
        // the binding decision directly so this cannot be permissive by accident.
        Native950Bindings.Resolver allow = bindings.allowListResolver();
        require(allow.componentId(1477, 741) == 741, "The resolved attach 1477:741 is not bound");
        require(allow.componentId(1477, 740) < 0,
                "1477:740 is bound; the arithmetic component must NOT be an allowed mount point");
        check("the allow list accepts 1477:741 and rejects 1477:740, as the live server does");
        return bindings;
    }

    /**
     * A 950 menu slot must map onto the 910 handler's option NUMBER, not its slot index.
     *
     * <p>Bob (519) is {@code [Talk to, null, Trade, Repair-all, null]} on this cache. The identity
     * mapping sent a Trade click (slot 3) into handleOption3, which is where grave.repair lives, so
     * right-clicking Trade offered to repair instead of opening the shop. Counting only non-empty
     * slots makes Trade the 2nd real option - handleOption2, where the openShop calls are.
     */
    private static void optionMapping() {
        NPC bob = NPC.createNative950(BOB, new WorldTile(3230, 3210, 0), 1);
        require("Talk to".equals(bob.getNative950MenuOption(1)),
                "Bob slot 1 is " + bob.getNative950MenuOption(1) + ", expected Talk to");
        require(bob.getNative950MenuOption(2) == null,"Bob slot 2 is no longer an empty slot");
        require("Trade".equals(bob.getNative950MenuOption(3)),
                "Bob slot 3 is " + bob.getNative950MenuOption(3) + ", expected Trade");

        require(Native950ActionRouter.legacyNpcOption(bob, 1) == 1,"Talk to did not map to option 1");
        require(Native950ActionRouter.legacyNpcOption(bob, 3) == 2,
                "Trade mapped to 910 option " + Native950ActionRouter.legacyNpcOption(bob, 3) + ", expected 2");
        require(Native950ActionRouter.legacyNpcOption(bob, 4) == 3,
                "Repair-all mapped to 910 option " + Native950ActionRouter.legacyNpcOption(bob, 4) + ", expected 3");
        require(Native950ActionRouter.legacyNpcOption(bob, 2) == Native950ActionRouter.UNSUPPORTED_NPC_OPTION,
                "A click on Bob's empty slot 2 was mapped onto a neighbour's handler");
        check("Bob's Trade maps to 910 option 2 (shop), not 3 (repair); the empty slot is refused");

        // A densely packed menu must be untouched by the compression. NPC 1 is
        // [Talk to, Attack, Pickpocket, null, null], so its first three slots are contiguous.
        NPC dense = NPC.createNative950(DENSE_NPC, new WorldTile(3230, 3211, 0), 1);
        for (int slot = 1; slot <= 3; slot++) {
            String name = dense.getNative950MenuOption(slot);
            require(name != null && !name.isEmpty(),"NPC " + DENSE_NPC + " slot " + slot + " is empty; pick another sample");
            require(Native950ActionRouter.legacyNpcOption(dense, slot) == slot,
                    "A densely packed menu shifted at slot " + slot);
        }
        check("a densely packed menu (" + DENSE_NPC + ") maps identically, so the rule is a no-op there");
    }

    /**
     * The client scripts this adapter reproduces or runs, pinned by the SHA-256 of their raw
     * index-12 file. A cache whose scripts changed fails here instead of silently charging a price
     * the Buy or Sell tab does not show, mislabelling an option, or rebuilding the grid wrongly.
     */
    private static final String[][] SCRIPT_PINS = {
        {"2720", "bcf7f45df16eeb459f45564c3a991dc989e54b8c4b109637f3ad0591d95d8d24"}, // Buy-tab price
        {"6077", "6a2cf4a480769b989151ebf85df5fcf358b8892dac617be9a8a84d4eac56f4b8"}, // Sell-tab price
        {"6083", "435b266ec786c4d8c8b93f93f13a74c3dd0e51ef708ae15da24641ae38f873ed"}, // grid rebuild
        {"6087", "8675b38751e19bb4fd7fe60020ab04c5eca928f74414ff6fabac454212673d85"}, // grid layout
        {"6089", "e3114d844218ef692ab1149743f6485f4660d5c823f6f02d2311691514179b38"}, // cell options
        {"6093", "239896773afec7eccfea650c8c1391a6a53bb494f0ceb19b55841ef0a93be5d8"}, // container refresh
    };

    /**
     * Coin prices must be the prices the client prints.
     *
     * <p>A live test found the Sell tab listing a glassblowing pipe (value 16) at 4 coins while the
     * shop said and paid 8: script 6077 prints 30% of the value, and the server paid half. The Buy
     * side had the same fault waiting on other items - script 2720 prints ten times the value for items
     * with param 7801, and enum 733's fixed prices - which the RuneScape Wiki confirms (Bob's Brilliant
     * Axes: iron hatchet 1,260 to buy, 37 to sell; steel nails 52 in stores).
     */
    private static void prices() {
        for (String[] pin : SCRIPT_PINS) {
            byte[] raw = Cache.STORE.getIndexes()[12].getFile(Integer.parseInt(pin[0]), 0);
            require(raw != null && pin[1].equals(sha256(raw)),
                    "Client script " + pin[0] + " changed; re-read it before trusting shop prices, options or the grid rebuild");
        }
        check("client scripts 2720, 6077, 6083, 6087, 6089 and 6093 are the versions the shop adapter was read from");

        requirePrice("glassblowing pipe", 1785, 16, 4);
        requirePrice("noted glassblowing pipe", 1786, 16, 4);
        requirePrice("iron hatchet", 1349, 1260, 37);
        requirePrice("steel nails", 1539, 52, 1);
        require(Native950ShopPrices.sell(1381) == 20, "Staff of air (enum 1441) sells for " + Native950ShopPrices.sell(1381) + ", not 20");
        check("coin prices match the client: pipe 16/4 (noted too), iron hatchet 1260/37, steel nails 52/1, staff of air sells for 20");
    }

    private static void requirePrice(String name, int itemId, int buy, int sell) {
        require(Native950ShopPrices.buy(itemId) == buy, name + " costs " + Native950ShopPrices.buy(itemId) + ", the Buy tab shows " + buy);
        require(Native950ShopPrices.sell(itemId) == sell, name + " sells for " + Native950ShopPrices.sell(itemId) + ", the Sell tab shows " + sell);
    }

    private static String sha256(byte[] data) {
        try {
            StringBuilder out = new StringBuilder();
            for (byte value : java.security.MessageDigest.getInstance("SHA-256").digest(data)) out.append(String.format("%02x", value & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Opening a real shop must emit the screen and drop nothing. */
    private static void open(Fixture f) {
        Native950PacketDispatcher dispatcher = (Native950PacketDispatcher) f.player.getPackets();
        f.drain(); f.packets.clear();

        require(ShopsDataParser.openShop(f.player,GENERAL_STORE),"General Store did not open");
        f.drain();

        // Every packet the shop screen itself depends on must resolve. Checked per method rather
        // than on the total, because opening ANY interface also writes generic chrome client
        // variables that are undeclared across the whole table - see the assertion below, which
        // pins that as a separate, pre-existing gap rather than letting it hide a shop defect.
        String[] shopMethods = {"sendInterface","sendItems","sendIComponentSettings","sendExecuteScript",
                "sendConfig","sendUnlockIComponentOptionSlots","sendInterSetItemsOptionsScript"};
        for (String method : shopMethods)
            require(dispatcher.counters().dropped(method) == 0,
                    method + " dropped " + dispatcher.counters().dropped(method) + " packet(s) opening the shop");
        check("every shop packet resolved: " + String.join(", ", shopMethods));

        // What remains is generic chrome: sendGlobalConfig client variables written by the interface
        // machinery for ANY screen (the 5886..5906 block and the 2911 menu variable), not by
        // ShopViewer. Client variables have no cache archive to verify against, so declaring them is
        // an unverifiable guess and they are deliberately left as counted drops. Pinned here so the
        // number cannot grow unnoticed and so it is not mistaken for a shop problem.
        // What remains is CLIENT VARIABLES, and those are refused by deliberate policy, not by a
        // missing declaration: Native950ActionRouter.IdMapAdapter.varc() returns -1 for every id
        // without consulting the table, because no varc has a verified 910-to-950 correspondence.
        // Two consequences, both cosmetic and both recorded rather than worked around:
        //   - sendGlobalConfig: the generic chrome variables any screen writes (the 5886..5906 block
        //     and the 2911 menu variable), which ShopViewer does not write itself;
        //   - sendGlobalString 2360: the shop NAME in the header. The shop opens and trades without
        //     it; the header is unnamed until the varc family is verified.
        // r4/uidrops round 2 REMOVED the chrome half at source rather than leaving it refused: the
        // only sendGlobalConfig this route used to drop was varc 2911 from InterfaceManager.setMenu,
        // the 910 management-window state machine, which Native950Navigation owns on a native
        // session and which is now guarded off it (it also wrote to the shell interface 1448). So
        // the expected chrome count here is ZERO, and a non-zero one means a new undeclared client
        // variable has appeared on the shop path.
        long chromeVarcs = dispatcher.counters().dropped("sendGlobalConfig");
        long titleVarcs = dispatcher.counters().dropped("sendGlobalString");
        // r7 uifix: expectation deliberately changed from "> 0". No 950 script reads varcstr 2360 (a scan of
        // all 21,098 scripts finds no getvar on it); the 950 title is the string argument of the frame
        // builder 8420, which ShopViewer already sends. A native shop therefore no longer writes 2360 at all.
        require(titleVarcs == 0,
                "The shop path still writes the 910 title varcstr 2360 (" + titleVarcs + " dropped)");
        require(chromeVarcs == 0,
                "The shop path dropped " + chromeVarcs + " client variable write(s); r4/uidrops"
                        + " removed the only one it had (varc 2911), so this is a new one to explain");
        check(chromeVarcs + " chrome + " + titleVarcs + " title varc writes dropped by the STRICT varc policy");

        // Exactly ONE mount: the shop screen. The sell-side pane (1266 over the inventory) is
        // registered but deliberately not sent to a native client - once it started reaching the
        // client, live testing saw the shop with no click arriving at all. This fixture runs the
        // permissive resolver, which would deliver that pane, so a count of two here is the
        // regression coming back.
        require(f.count(ServerPacket.IF_OPENSUB) == 1,
                "Expected exactly one IF_OPENSUB (the shop screen), got " + f.count(ServerPacket.IF_OPENSUB));
        check("shop screen mounted with exactly one IF_OPENSUB; the sell-side pane is not sent");

        // The central slot's wrapper. The login bootstrap hides it, so a mount without this is
        // attached under a hidden wrapper and nothing appears - which is what live testing saw.
        // Native950Lodestones opens the same slot with the same unhide.
        require(f.hides.contains("IF_SETHIDE 1477:733 false"),
                "Opening the shop did not unhide the central slot wrapper 1477:733: " + f.hides);
        check("opening the shop unhides the central slot wrapper 1477:733, as the lodestone screen does");
        require(f.count(ServerPacket.IF_SETEVENTS) >= 3,
                "Expected the three ShopViewer slot unlocks, got " + f.count(ServerPacket.IF_SETEVENTS));
        check("stock, stock-ops and inventory-ops slots unlocked");
        require(f.count(ServerPacket.RUNCLIENTSCRIPT) >= 1,"Shop layout script 8420 was not sent");
        check("layout script sent");
    }

    /**
     * Native interface opcodes for options 1..10, pinned here rather than shared: the assertions
     * below decode a real 9-byte wire payload with them, so a table change fails this program.
     */
    private static final int[] INTERFACE_OPCODES = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};

    /** One real client click, built as the bytes the 950 client actually sends, then decoded. */
    private static Native950Actions.InterfaceAction click(int iface, int component, int option, int slot) {
        int hash = (iface << 16) | component;
        byte[] payload = new byte[9];
        payload[0] = (byte) 0xff; payload[1] = (byte) 0xff; payload[2] = (byte) 0xff;   // item: absent
        payload[3] = (byte) (hash >>> 16); payload[4] = (byte) (hash >>> 24);
        payload[5] = (byte) hash;          payload[6] = (byte) (hash >>> 8);
        payload[7] = (byte) (slot >>> 8);  payload[8] = (byte) slot;
        Object decoded = Native950Actions.decode(INTERFACE_OPCODES[option - 1], payload);
        require(decoded instanceof Native950Actions.InterfaceAction,
                "Option " + option + " did not decode as an interface action");
        Native950Actions.InterfaceAction a = (Native950Actions.InterfaceAction) decoded;
        require(a.interfaceId() == iface && a.componentId() == component && a.option() == option
                        && a.slot() == slot && a.itemId() == -1,
                "Wire round trip lost a field: " + a.interfaceId() + ":" + a.componentId()
                        + " option=" + a.option() + " slot=" + a.slot() + " item=" + a.itemId());
        return a;
    }

    /**
     * Buying and selling, driven as real decoded clicks through the adapter.
     *
     * <p>This is the check the first version could not make. It asserted that the shop's OUTBOUND
     * packets resolved - which they always did - and left inbound clicks to "a live signed-in
     * check". That check then found the screen drawing perfectly and nothing happening, because no
     * adapter claimed 1265/1266 and every click was counted as a rejection and dropped. These
     * assertions fail if that regresses.
     */
    private static void transact(Fixture f) {
        Native950ShopUi shopUi = new Native950ShopUi(f.player, f.channel, () -> { });
        require(shopUi.isOpen(), "The fixture player is not viewing a shop");

        // A component with no established 910 meaning must NOT be claimed; claiming what is not
        // understood is how the reverted round-2 shop scripts crashed the client. r7 uifix: the check
        // used 1265:217, which round 7 established as the window frame's "Close" (1265:7 onLoad 8420 names
        // it; op1 "Close", onOp 29) and now claims (Native950UiFixAcceptance S2/S3). It moves to 1265:216,
        // a frame layer with no op and no established meaning.
        require(!shopUi.handle(click(1265, 216, 1, -1)), "An unestablished component was claimed");
        check("unestablished shop component 1265:216 left unclaimed");

        // A fresh native probe account starts empty; the shop needs something to trade against.
        f.player.getInventory().addItem(995, 100000);
        int coinsBefore = f.player.getInventory().getAmountOf(995);
        require(coinsBefore >= 100000, "Coins were not added to the fixture player");
        require(shopUi.handle(click(1265, Native950ShopUi.STOCK_GRID, 1, 0)),
                "Value on the stock grid was not claimed");
        check("stock Value claimed");

        require(shopUi.handle(click(1265, Native950ShopUi.STOCK_GRID, 2, 0)),
                "Buy-1 on the stock grid was not claimed");
        int coinsAfterBuy = f.player.getInventory().getAmountOf(995);
        require(coinsAfterBuy < coinsBefore, "Buying took no coins: " + coinsBefore + " -> " + coinsAfterBuy);
        check("Buy-1 moved " + (coinsBefore - coinsAfterBuy) + " coins out of the backpack");

        // Selling from the SAME grid. The 950 shop's Sell tab (1265:32) switches grid 1265:20 to the
        // backpack; a live session showed a sell click there buying the stock item in the same slot,
        // because the mode flag was never cleared. Sell the item just bought, by its backpack slot.
        int boughtSlot = -1;
        for (int slot = 0; slot < 28; slot++) {
            com.rs.game.item.Item held = f.player.getInventory().getItem(slot);
            if (held != null && held.getId() != 995) { boughtSlot = slot; break; }
        }
        require(boughtSlot >= 0, "The purchase left no item in the backpack to sell");
        int boughtId = f.player.getInventory().getItem(boughtSlot).getId();
        int heldBefore = f.player.getInventory().getAmountOf(boughtId);
        // Proceeds go where ShopViewer.sell puts them - the money pouch first - so count both.
        long moneyBeforeSell = (long) f.player.getInventory().getAmountOf(995) + Native950MoneyPouch.total(f.player);
        require(shopUi.handle(click(1265, Native950ShopUi.SELL_TAB, 1, -1)), "The Sell tab was not claimed");
        require(f.player.getTemporaryAttributtes().get(Native950ShopUi.BUYING) == null, "The Sell tab left the shop in Buy mode");
        require(shopUi.handle(click(1265, Native950ShopUi.STOCK_GRID, 2, boughtSlot)), "A Sell-mode grid click was not claimed");
        long moneyAfterSell = (long) f.player.getInventory().getAmountOf(995) + Native950MoneyPouch.total(f.player);
        require(f.player.getInventory().getAmountOf(boughtId) == heldBefore - 1,
                "Selling backpack slot " + boughtSlot + " did not remove the item: " + heldBefore + " -> "
                        + f.player.getInventory().getAmountOf(boughtId));
        require(moneyAfterSell > moneyBeforeSell, "Selling paid nothing (backpack + pouch): " + moneyBeforeSell + " -> " + moneyAfterSell);
        check("on the Sell tab, grid slot " + boughtSlot + " sells that backpack item (+" + (moneyAfterSell - moneyBeforeSell) + " coins), not the stock item in the same slot");

        require(shopUi.handle(click(1265, Native950ShopUi.BUY_TAB, 1, -1)), "The Buy tab was not claimed");
        require(f.player.getTemporaryAttributtes().get(Native950ShopUi.BUYING) != null, "The Buy tab did not restore Buy mode");
        require(shopUi.handle(click(1265, Native950ShopUi.STOCK_GRID, 2, 0)), "A Buy-mode grid click was not claimed");
        require((long) f.player.getInventory().getAmountOf(995) + Native950MoneyPouch.total(f.player) < moneyAfterSell,
                "Back on the Buy tab, the grid did not buy");
        check("the Buy tab switches the grid back to buying");

        // Selling reaches the shop the retail way: an item on the shop's own inventory side.
        require(shopUi.handle(click(1266, 0, 1, 0)), "Value on the inventory side was not claimed");
        require(shopUi.handle(click(1266, 0, 2, 0)), "Sell-1 was not claimed");
        check("inventory-side Value and Sell-1 claimed and routed");

        // The client's grid has no choose-an-amount option: options 2..7 are 1, 5, 10, 50, 500 and
        // All in both modes (scripts 6089 and 6093), and the white candle's option 3 reads "4".
        require(shopUi.handle(click(1265, Native950ShopUi.STOCK_GRID, 5, 0)), "Buy 50 was not claimed");
        require(Native950ShopUi.quantity(2, 1785) == 1 && Native950ShopUi.quantity(3, 1785) == 5
                        && Native950ShopUi.quantity(4, 1785) == 10 && Native950ShopUi.quantity(5, 1785) == 50
                        && Native950ShopUi.quantity(6, 1785) == 500 && Native950ShopUi.quantity(7, 1785) == Native950ShopUi.ALL,
                "Grid options 2..7 no longer mean 1, 5, 10, 50, 500 and All");
        require(Native950ShopUi.quantity(3, Native950ShopUi.WHITE_CANDLE) == 4 && Native950ShopUi.quantity(3, 37) == 5,
                "The white candle's option 3 is not 4, or its noted form lost the client's 5");
        require(Native950ShopUi.quantity(1, 1785) < 0 && Native950ShopUi.quantity(8, 1785) < 0,
                "Info or an unlabelled option was treated as an amount");
        check("grid options 2..7 trade 1, 5, 10, 50, 500 and All; the white candle's option 3 trades 4");

        // The X arrives as a CloseModalAction. One that lands while an open is still settling is
        // the client, not the player, and must leave the shop up; that is what the reverted
        // unconditional hook got wrong.
        f.player.getTemporaryAttributtes().put(Native950ShopUi.OPENED_AT, com.rs.utils.Utils.currentTimeMillis());
        require(!shopUi.closeModal(), "A CloseModalAction straight after the open closed the shop");
        require(shopUi.isOpen(), "The shop did not survive a CloseModalAction inside the grace window");
        check("a CloseModalAction inside the " + Native950ShopUi.CLOSE_GRACE_MILLIS + " ms grace leaves the shop open");

        // The same action once the screen has been up longer than that is the player's X.
        f.player.getTemporaryAttributtes().put(Native950ShopUi.OPENED_AT,
                com.rs.utils.Utils.currentTimeMillis() - Native950ShopUi.CLOSE_GRACE_MILLIS - 1);
        f.drain(); f.hides.clear(); f.events.clear();
        require(shopUi.closeModal(), "The X did not close the shop");
        f.drain();
        require(f.hides.contains("IF_SETHIDE 1477:733 true"),
                "Closing the shop did not hide the central slot wrapper again: " + f.hides);
        int layoutPasses = 0;
        for (String event : f.events) if ("RUNCLIENTSCRIPT 1364".equals(event)) layoutPasses++;
        require(layoutPasses == 1,
                "Closing the shop ran layout script 1364 " + layoutPasses + " times; it must run once after the slot is hidden, or modal keyboard context 18 keeps WASD off the camera");
        require(!shopUi.isOpen(), "The shop is still open after the X");
        require(!f.player.getInterfaceManager().containsInventoryInter(), "The sell-side pane stayed registered after the X");
        require(!shopUi.handle(click(1265, Native950ShopUi.STOCK_GRID, 2, 0)),
                "A closed shop still claimed a buy click");
        require(!shopUi.closeModal(), "A second X on a closed shop reported closing something");
        check("the X closes the shop, clears the sell-side registration and stops claiming clicks");
    }

    /**
     * The inventory mount, and opening a shop more than once.
     *
     * <p>Both were one defect. InterfaceManager resolved the slot an interface mounted over the
     * inventory occupies as {@code param 3504 + 1}; on this cache slot 1008 is attach 740, wrapper
     * 737, 3504 = 738, so that produced 739 - a sibling container no slot declares. The native
     * binding table rejected it, so the shop's SELL side never mounted, its close never took
     * effect, and the server went on believing the screen was mounted and would not re-send it. A
     * live session could open a shop once and never again, which no test here noticed because none
     * of them opened one twice.
     */
    private static void reopen(Fixture f) {
        Native950PacketDispatcher dispatcher = (Native950PacketDispatcher) f.player.getPackets();
        int slot = com.rs.game.player.content.InterfaceManager.INVENTORY_INTERFACE_SLOT;
        int attach = com.rs.game.player.content.InterfaceManager.getComponentIdByKey(7716, slot, 3505);
        int legacy = com.rs.game.player.content.InterfaceManager.getComponentIdByKey(7716, slot, 3504) + 1;
        require(attach != legacy, "The 910 arithmetic and the resolved attach now agree; re-check this assertion");
        require((attach & 0xffff) == 741 && (legacy & 0xffff) == 740, // OpenRS2 2721 (2691: 740 / 739)
                "Slot " + slot + " moved: attach=" + attach + " legacy=" + legacy);
        check("inventory mount resolves to the slot attach (741), not the 910 arithmetic (740)");

        // Drive the mount ITSELF, for a native player: it is registered, it is NOT sent, and send,
        // close and contains agree on one component. 2084fa9 sent it (the live test that followed
        // saw no shop click at all) and left containsInventoryInter() reading 739 while the mount
        // registered 740.
        f.player.closeInterfaces();
        f.drain(); f.packets.clear();
        long sentBefore = dispatcher.counters().sent("sendInterface");
        f.player.getInterfaceManager().sendInventoryInterface(Native950ShopUi.SHOP_INVENTORY);
        require(f.player.getInterfaceManager().containsInventoryInter(),
                "The sell-side pane was not registered, so closeInterfaces() would never close it");
        f.player.getInterfaceManager().closeInventoryInterface();
        require(!f.player.getInterfaceManager().containsInventoryInter(), "Closing did not drop the sell-side registration");
        f.drain();
        require(dispatcher.counters().sent("sendInterface") == sentBefore,
                "The sell-side pane reached the wire for a native player");
        require(f.count(ServerPacket.IF_OPENSUB) == 0 && f.count(ServerPacket.IF_CLOSESUB) == 0,
                "The sell-side pane sent IF_OPENSUB/IF_CLOSESUB for a native player");
        check("the sell-side pane is registered and unregistered without touching the wire");

        // The fix itself: what a NATIVE player's InterfaceManager actually resolves the mount to.
        // This is the assertion that fails if the 910 arithmetic comes back.
        int resolved = f.player.getInterfaceManager().inventoryInterfaceComponent();
        require(f.player.isNative950(), "The fixture player is not native");
        require(resolved == 741, "A native player's inventory mount resolved to " + resolved
                + ", expected the slot attach 741 (the 910 arithmetic gives 740)");
        require(bindings().allowListResolver().componentId(1477, resolved) == resolved,
                "The resolved mount component " + resolved + " is not on the allow list");
        check("a native player's inventory mount resolves to the bound attach 741");

        // The whole sequence that failed live: open, close, open again.
        f.player.closeInterfaces();
        require(Native950ShopUi.viewing(f.player) == null, "closeInterfaces did not end the shop");
        require(ShopsDataParser.openShop(f.player, GENERAL_STORE), "The shop refused to open a second time");
        require(Native950ShopUi.viewing(f.player) != null, "The re-opened shop did not register");
        check("shop opens, closes and re-opens");

        // And a third time, because the live symptom only appeared from the second open onwards.
        f.player.closeInterfaces();
        require(ShopsDataParser.openShop(f.player, GENERAL_STORE), "The shop refused to open a third time");
        check("a third open still works");
    }

    /**
     * The adapter as the live server wires it, clicked through {@code Native950Interactions}.
     *
     * <p>Every trade must end with the backpack published and only then client script 6083. The
     * client lays the Sell grid out when a tab is chosen and afterwards only refreshes the cells it
     * drew, so selling a whole stack left its cell standing - a live "dead slot" - until the player
     * switched tabs. The rebuild reads the client's copy of the backpack, which the native session
     * otherwise sends later in the tick, so the order is the fix.
     */
    private static void wiring(Fixture f) {
        Native950ItemCatalog catalog = new Native950ItemCatalog(
                java.util.Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
        Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11],
                java.util.Collections.emptyList(), java.util.Collections.emptyList());
        // A session without a save seeds starter items, which it refuses to do over a used backpack.
        f.player.getInventory().items.reset();
        Native950Interactions input = new Native950Interactions(f.player, f.channel, new Native950Content(catalog, bank));
        input.bootstrap();
        f.drain();
        com.rs.game.player.content.shops.ShopViewer shop = Native950ShopUi.viewing(f.player);
        require(shop != null, "The shop is not open for the wiring checks");

        f.player.getInventory().items.reset();
        f.player.getInventory().addItem(995, 2_000_000);
        for (int i = 0; i < 3; i++) f.player.getInventory().addItem(1785, 1);
        f.player.getInventory().addItem(1786, 600);
        for (int i = 0; i < 6; i++) f.player.getInventory().addItem(Native950ShopUi.WHITE_CANDLE, 1);
        input.handle(click(1265, Native950ShopUi.SELL_TAB, 1, -1));
        require(f.player.getTemporaryAttributtes().get(Native950ShopUi.BUYING) == null, "The Sell tab did not reach the adapter");

        // Sell All on one of three single pipes: all three go, at the Sell tab's 4 coins each.
        long money = money(f);
        trade(f, input, 7, slotOf(f, 1785), "Sell All");
        require(f.player.getInventory().getAmountOf(1785) == 0, "Sell All left " + f.player.getInventory().getAmountOf(1785) + " pipes");
        require(money(f) - money == 3L * 4, "Sell All paid " + (money(f) - money) + " coins for three pipes, the tab shows 4 each");
        check("Sell All sold all three pipes for 12 coins, rebuilt after the backpack was published");

        money = money(f);
        trade(f, input, 6, slotOf(f, 1786), "Sell 500");
        require(f.player.getInventory().getAmountOf(1786) == 100, "Sell 500 of 600 noted pipes left " + f.player.getInventory().getAmountOf(1786));
        require(money(f) - money == 500L * 4, "Sell 500 paid " + (money(f) - money) + ", expected 2000");
        check("Sell 500 sold exactly 500 noted pipes for 2000 coins");

        int candlePrice = Native950ShopPrices.sell(Native950ShopUi.WHITE_CANDLE);
        money = money(f);
        trade(f, input, 3, slotOf(f, Native950ShopUi.WHITE_CANDLE), "Sell 4 (white candle)");
        require(f.player.getInventory().getAmountOf(Native950ShopUi.WHITE_CANDLE) == 2,
                "The white candle's option 3 left " + f.player.getInventory().getAmountOf(Native950ShopUi.WHITE_CANDLE) + " of 6");
        require(money(f) - money == 4L * candlePrice, "Selling four candles paid " + (money(f) - money));
        check("the white candle's option 3 sold 4, as its label says");

        // The Buy tab: an exact price, Buy 500 of a large stock, and Buy All of a small one.
        input.handle(click(1265, Native950ShopUi.BUY_TAB, 1, -1));
        require(f.player.getTemporaryAttributtes().get(Native950ShopUi.BUYING) != null, "The Buy tab did not reach the adapter");
        money = money(f);
        trade(f, input, 2, stockSlotOf(shop, 1349), "Buy 1 (iron hatchet)");
        require(f.player.getInventory().getAmountOf(1349) == 1, "Buy 1 did not buy an iron hatchet");
        require(money - money(f) == 1260, "An iron hatchet cost " + (money - money(f)) + ", the Buy tab shows 1260");
        check("an iron hatchet costs the 1260 coins the Buy tab shows");

        int tablets = 19475, tabletSlot = stockSlotOf(shop, tablets);
        require(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(tablets).isStackable(),
                "Item " + tablets + " is not stackable; pick another large stock for Buy 500");
        money = money(f);
        trade(f, input, 6, tabletSlot, "Buy 500");
        require(f.player.getInventory().getAmountOf(tablets) == 500, "Buy 500 bought " + f.player.getInventory().getAmountOf(tablets));
        require(money - money(f) == 500L * Native950ShopPrices.buy(tablets), "Buy 500 cost " + (money - money(f)));
        check("Buy 500 bought exactly 500 at the Buy tab's price");

        int single = 8007, singleSlot = stockSlotOf(shop, single);
        // A native player trades against a personalised shelf (wiki "Shop", 2 September 2009), so
        // the stock to read is the player's, and the shared 910 stock must be untouched by it.
        int stock = shop.nativeStock(f.player, singleSlot).getAmount(), shared = shop.getMainStock()[singleSlot].getAmount();
        require(stock > 0, "Item " + single + " is out of stock before Buy All");
        trade(f, input, 7, singleSlot, "Buy All");
        require(f.player.getInventory().getAmountOf(single) == stock && shop.nativeStock(f.player, singleSlot).getAmount() == 0,
                "Buy All bought " + f.player.getInventory().getAmountOf(single) + " of a stock of " + stock);
        require(shop.getMainStock()[singleSlot].getAmount() == shared, "A native purchase changed the shared 910 stock");
        check("Buy All bought the whole stock of " + stock + " from the player's own shelf; the shared stock is untouched");
    }

    /** One grid click through the live input path, then the frame order that clears a dead slot. */
    private static void trade(Fixture f, Native950Interactions input, int option, int slot, String label) {
        require(slot >= 0, label + ": nothing to click");
        f.drain(); f.events.clear();
        input.handle(click(1265, Native950ShopUi.STOCK_GRID, option, slot));
        f.drain();
        String rebuild = "RUNCLIENTSCRIPT " + Native950ShopUi.GRID_REDRAW_SCRIPT;
        int script = f.events.lastIndexOf(rebuild), backpack = f.events.lastIndexOf("UPDATE_INV 93");
        require(script >= 0, label + " did not ask the client to rebuild the grid: " + f.events);
        require(f.events.indexOf(rebuild) == script, label + " rebuilt the grid more than once: " + f.events);
        require(backpack >= 0 && backpack < script, label + " rebuilt the grid before publishing the backpack: " + f.events);
        require(f.events.lastIndexOf("UPDATE_INV 139") < script, label + " updated the stock after the rebuild: " + f.events);
    }

    private static long money(Fixture f) {
        return (long) f.player.getInventory().getAmountOf(995) + Native950MoneyPouch.total(f.player);
    }

    private static int slotOf(Fixture f, int itemId) {
        for (int slot = 0; slot < 28; slot++) {
            com.rs.game.item.Item held = f.player.getInventory().getItem(slot);
            if (held != null && held.getId() == itemId) return slot;
        }
        return -1;
    }

    private static int stockSlotOf(com.rs.game.player.content.shops.ShopViewer shop, int itemId) {
        for (int slot = 0; slot < shop.getStoreSize(); slot++) if (shop.getStockItemId(slot) == itemId) return slot;
        return -1;
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static final class Fixture implements AutoCloseable {
        final Native950Isaac cipher = new Native950Isaac(new int[]{59,55,50,52});
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[]{9,5,0,2}),
                new Native950Isaac(new int[]{59,55,50,52}),Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<ServerPacket> packets = new ArrayList<ServerPacket>();
        /** Decoded IF_SETHIDE targets, as "IF_SETHIDE iface:component hidden". */
        final List<String> hides = new ArrayList<String>();
        /** Container updates and client scripts in wire order, as "UPDATE_INV id" and "RUNCLIENTSCRIPT id". */
        final List<String> events = new ArrayList<String>();
        final Player player;
        Fixture() {
            player = Player.createNative950("shop-probe",new WorldTile(3217,3258,0),channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player,1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog=new Native950ItemCatalog(java.util.Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Skilling.attach(player,new Native950Containers(player,catalog));
            drain(); packets.clear();
        }
        int count(ServerPacket kind) { int c=0; for(ServerPacket p:packets) if(p==kind) c++; return c; }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message=channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf,"Transport did not encode bytes"); ByteBuf bytes=(ByteBuf)message;
                while(bytes.isReadable()) {
                    int opcode=(bytes.readUnsignedByte()-cipher.getAsInt())&255;
                    if(opcode>=128) opcode=((opcode-128)<<8)|((bytes.readUnsignedByte()-cipher.getAsInt())&255);
                    ServerPacket kind=null; for(ServerPacket row:ServerPacket.values()) if(row.opcode()==opcode){kind=row;break;}
                    require(kind!=null,"Unknown encrypted opcode "+opcode);
                    int size=kind.size(); if(size==-1)size=bytes.readUnsignedByte();else if(size==-2)size=bytes.readUnsignedShort();
                    require(size>=0 && size<=bytes.readableBytes(),"Truncated native frame "+kind);
                    byte[] body=new byte[size]; bytes.readBytes(body); packets.add(kind); frames++;
                    if(kind==ServerPacket.IF_SETHIDE){
                        // 950 layout (Native950Packets.hideInterface): hash intv1, then the flag.
                        int hash=(body[2]&255)<<24|(body[3]&255)<<16|(body[0]&255)<<8|(body[1]&255);
                        hides.add("IF_SETHIDE "+(hash>>>16)+":"+(hash&65535)+" "+(body[4]!=0));
                    }
                    if(kind==ServerPacket.UPDATE_INV_FULL||kind==ServerPacket.UPDATE_INV_PARTIAL)
                        events.add("UPDATE_INV "+((body[0]&255)<<8|(body[1]&255)));   // u16 container first
                    if(kind==ServerPacket.RUNCLIENTSCRIPT&&size>=4)                    // i32 script id last
                        events.add("RUNCLIENTSCRIPT "+((body[size-4]&255)<<24|(body[size-3]&255)<<16|(body[size-2]&255)<<8|(body[size-1]&255)));
                }
            } finally {ReferenceCountUtil.release(message);}
            channel.checkException(); require(channel.isActive()&&transport.terminalFailure()==null,"Transport failed");
        }
        public void close() { Native950Skilling.detach(player); World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }

    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}
