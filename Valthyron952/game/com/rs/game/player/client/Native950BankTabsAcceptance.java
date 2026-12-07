package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * QUICKWINS bank tabs on the paired 950 cache: the client binding (scripts 9587/8906 still read varbits
 * 45141/45143.. and label "View tab"/"Delete tab"/"Customise tab"/"Add tab"), decoded drag and click packets,
 * creating tabs through Add tab, client container order (tabs first, main last), size and view varbits, gap
 * closing, deposits into the viewed tab, swap, Delete tab, placeholders keeping their tab, and the tag-50 round
 * trip. No listener, no save writes.
 */
public final class Native950BankTabsAcceptance {
    static final int LOGS = 1511, OAK = 1521, WILLOW = 1519, YEW = 1515, MAGIC = 1513, COINS = 995, BONES = 526;

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { check(); return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: bank tabs - client scripts bound; Add tab creates tabs 1 and 2; tabs-first container order; size/view "
                + "varbits 45143../45141; gap closing; viewed-tab deposits; swap; Delete tab; placeholders keep their tab; tag 50 round trip");
    }

    static void check() throws Exception {
        requireScript(9587, "View tab ", "Delete tab ", "Customise tab ", "Add tab");
        WorldTile at = new WorldTile(3208, 3220, 2);
        World.getRegion(at.getRegionId(), true);
        Player p = Player.createNative950("banktabs-probe", at, new EmbeddedChannel(new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread())));
        p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, 1);
        Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>()).withLegacyDrops()));
        p.getBank().bankTabs = new Item[][]{{new Item(LOGS, 10), new Item(OAK, 20), new Item(WILLOW, 30), new Item(YEW, 40), new Item(COINS, 1000)}};
        Native950BankTabs.normalize(p);
        List<Native950Packets.Packet> first = Native950BankTabs.varbits(p);
        // 28 position-map resets + 14 sizes + 14 icons + vertical x2 + auto switching + view.
        require(first.size() == 60, "All tab varbits are sent once: " + first.size());
        require(Native950BankTabs.varbits(p).isEmpty(), "Unchanged state sends nothing");

        // Drag yew (slot 3) to Add tab (tab bar child 2 while no tab exists: client tab ids 2..15, script 5792) -> tab 1.
        require(Native950BankTabs.handlesDrag(drag(3, YEW, 169, 2, -1)), "Bank drag claimed");
        require(Native950BankTabs.drag(p, drag(3, WILLOW, 169, 2, -1)) == null, "Drag to Add tab after client prediction");
        require(ids(p)[0] == YEW && Native950BankTabs.tabOf(p, YEW) == 1 && Native950BankTabs.tabs(p) == 1, "Tab 1 holds the yew logs first");
        // Only the visible Add child creates a tab; hidden/stale children must not create surprising tabs.
        require(Native950BankTabs.drag(p, drag(indexOf(p, OAK), LOGS, 169, 9, -1)) != null, "Far hidden child rejected");
        require(Native950BankTabs.drag(p, drag(indexOf(p, OAK), LOGS, 169, 3, -1)) == null, "Drag to next Add tab");
        require(Native950BankTabs.tabOf(p, OAK) == 2 && ids(p)[1] == OAK, "Next free tab is 2 and it follows tab 1");
        List<Native950Packets.Packet> v = Native950BankTabs.varbits(p);
        require(has(v, Native950Packets.varbitLarge(45143, 1)) && has(v, Native950Packets.varbitLarge(45144, 1)), "Tab sizes published");
        // Move willow into tab 1 as well; order stays tab1 (yew, willow), tab2 (oak), main (logs, coins).
        Native950BankTabs.drag(p, drag(indexOf(p, WILLOW), LOGS, 169, 2, -1));
        require(java.util.Arrays.equals(ids(p), new int[]{YEW, WILLOW, OAK, LOGS, COINS}), "Client order: " + java.util.Arrays.toString(ids(p)));
        // View tab 2 then deposit a new item: it joins tab 2.
        require(Native950BankTabs.button(p, click(169, 3, 1)) == null && Native950BankTabs.viewing(p) == 2, "View tab 2 (child 3)");
        require(has(Native950BankTabs.varbits(p), Native950Packets.varbitLarge(45141, 3)), "Viewed tab varbit is k+1");
        p.getBank().bankTabs = new Item[][]{append(p.getBank().bankTabs[0], new Item(MAGIC, 5))};
        Native950BankTabs.normalize(p);
        require(Native950BankTabs.tabOf(p, MAGIC) == 2 && ids(p)[3] == MAGIC, "New deposit joins the viewed tab");
        // Swap: logs (main) onto yew (tab 1) exchange places and tabs.
        Native950BankTabs.drag(p, drag(indexOf(p, LOGS), YEW, 201, 0, LOGS));
        require(Native950BankTabs.tabOf(p, LOGS) == 1 && Native950BankTabs.tabOf(p, YEW) == 0 && ids(p)[0] == LOGS, "Swap exchanges tabs");
        // Placeholder (amount 0) keeps its tab.
        Item[] items = p.getBank().bankTabs[0];
        items[indexOf(p, WILLOW)] = new Item(WILLOW, 0);
        Native950BankTabs.normalize(p);
        require(Native950BankTabs.tabOf(p, WILLOW) == 1, "Placeholder keeps its tab");
        // Delete tab 1: its items return to main; tab 2 closes the gap and becomes tab 1.
        require(Native950BankTabs.button(p, click(169, 2, 2)) != null, "Delete tab 1 (child 2)");
        require(Native950BankTabs.tabOf(p, LOGS) == 0 && Native950BankTabs.tabOf(p, OAK) == 1 && Native950BankTabs.viewing(p) == 1, "Gap closed, view follows");
        require(Native950BankTabs.button(p, click(169, 2, 3)) == null && Native950BankTabs.state(p).customising == 1, "Customise tab 1 arms the icon panel");
        // All items and the round trip.
        Native950BankTabs.button(p, click(165, -1, 1));
        require(Native950BankTabs.viewing(p) == 0, "All items");
        byte[] saved = Native950FeatureState.stored(p).get(Native950BankTabs.TAG);
        Native950BankTabs.State back = Native950BankTabs.restore(saved);
        require(back.tabOf.equals(Native950BankTabs.state(p).tabOf) && back.viewing == 0, "Tag 50 round trip");
        require(Native950BankTabs.drag(p, drag(0, 999, 169, 2, -1)) != null, "Stale source refused");
    }

    static int[] ids(Player p) { Item[] items = p.getBank().bankTabs[0]; int n = 0; for (Item i : items) if (i != null) n++; int[] out = new int[n]; for (int i = 0; i < n; i++) out[i] = items[i].getId(); return out; }
    static int indexOf(Player p, int id) { Item[] items = p.getBank().bankTabs[0]; for (int i = 0; i < items.length; i++) if (items[i] != null && items[i].getId() == id) return i; return -1; }
    static Item[] append(Item[] a, Item x) { Item[] out = java.util.Arrays.copyOf(a, a.length + 1); out[a.length] = x; return out; }
    static boolean has(List<Native950Packets.Packet> list, Native950Packets.Packet want) {
        for (Native950Packets.Packet p : list) if (p.type() == want.type() && java.util.Arrays.equals(p.payload(), want.payload())) return true;
        return false;
    }
    static Native950Actions.DragAction drag(int fromSlot, int fromItem, int targetComponent, int targetSlot, int targetItem) {
        return drag(201, fromSlot, fromItem, targetComponent, targetSlot, targetItem);
    }
    static Native950Actions.DragAction drag(int fromComponent, int fromSlot, int fromItem, int targetComponent, int targetSlot, int targetItem) {
        int sh = 517 << 16 | fromComponent, th = 517 << 16 | targetComponent;
        int ti = targetItem < 0 ? 0xffffff : targetItem, ts = targetSlot < 0 ? 0xffff : targetSlot;
        byte[] b = new byte[18];
        b[0] = (byte) fromSlot; b[1] = (byte) (fromSlot >> 8);
        b[2] = (byte) (sh >> 8); b[3] = (byte) sh; b[4] = (byte) (sh >> 24); b[5] = (byte) (sh >> 16);
        b[6] = (byte) fromItem; b[7] = (byte) (fromItem >> 8); b[8] = (byte) (fromItem >> 16);
        b[9] = (byte) ts; b[10] = (byte) (ts >> 8);
        b[11] = (byte) (th >> 16); b[12] = (byte) (th >> 24); b[13] = (byte) th; b[14] = (byte) (th >> 8);
        b[15] = (byte) (ti >> 16); b[16] = (byte) ti; b[17] = (byte) (ti >> 8);
        return (Native950Actions.DragAction) Native950Actions.decode(12, b);
    }
    static Native950Actions.InterfaceAction click(int comp, int slot, int option) {
        int h = 517 << 16 | comp;
        byte[] b = {(byte) 255, (byte) 255, (byte) 255, (byte) (h >> 16), (byte) (h >> 24), (byte) h, (byte) (h >> 8), (byte) (slot >> 8), (byte) slot};
        int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59}; // IF_BUTTON 1..10 (Native950Actions.INTERFACE_OPCODES)
        Native950Actions.InterfaceAction a = (Native950Actions.InterfaceAction) Native950Actions.decode(opcodes[option - 1], b);
        require(a != null && a.option() == option && a.componentId() == comp && a.slot() == slot, "Decoded button " + comp + "/" + slot + "/" + option);
        return a;
    }
    static void requireScript(int id, String... strings) {
        byte[] raw = Cache.STORE.getIndexes()[12].getFile(id, 0);
        String s = new String(raw, java.nio.charset.StandardCharsets.ISO_8859_1);
        for (String want : strings) require(s.contains(want), "Script " + id + " no longer carries '" + want + "'");
    }
    static void require(boolean ok, String what) { if (!ok) throw new IllegalStateException("FAIL: " + what); }
}
