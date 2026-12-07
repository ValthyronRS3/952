package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import com.rs.utils.data.parsers.misc.pojos.ShopItem;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Round 6 (economy): one regression per player-facing defect, driven through real encrypted client
 * inputs and real engine ticks, written against classes that already existed at baseline 029136b so
 * the SAME source compiles and runs there. Every block reports PASS or FAIL on its own line and the
 * program exits non-zero when any block fails, so running it on the baseline names each defect.
 *
 * <ul>
 * <li>R1 Convert-only ids: no routed store stocks a 950 id whose only option is "Convert".</li>
 * <li>R2 Oziach's Rune platebody: bought with an encrypted Buy 1 at the wiki price (41,680) and worn
 * with an encrypted Wear.</li>
 * <li>R3 Lumbridge General Store free samples: Trade on the shopkeeper (encrypted NPC click) sends the
 * client's "Free!" section - varp 305 = retail container 553 with the four samples - and unlocks
 * 1265:14; an encrypted Take 1 on the bronze dagger moves it into the backpack for no coins.</li>
 * <li>R4 the paid tinderbox and hammer the harvester dropped are back (wiki: 10 at 1 coin, 10 at 13).</li>
 * <li>R5 selling the taken dagger back returns it to the sample stock for no money.</li>
 * <li>R6 "Buy 4" on the white candle gives a fork handle, free, and takes 4 candles.</li>
 * <li>R7 value-1 rows the client prices at 1 coin are not stocked (Thalmund's Wares, toy stores).</li>
 * <li>R8 backpack Examine prints "A rune platebody." - no "GE:" price, no " | " separator.</li>
 * <li>R9 the shop Sell tab's Examine prints no "Item ID" debug line.</li>
 * <li>R10 the ore box's +20 milestone accepts temporary Mining boosts.</li>
 * </ul>
 * No listener, no authentication, no account file.
 */
public final class Native950EconomyRegressionAcceptance {

    static int checks, inputs, failures;
    static final List<String> results = new ArrayList<String>();
    static Native950NpcView view;

    interface Block { void run(Fixture f) throws Exception; }

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Shops.verifyCacheBindings();
        Native950World.getInstance().execute(() -> {
            ShopsDataParser.init();
            com.rs.Scanner.scan();
            try (Fixture f = new Fixture()) {
                view = new Native950NpcView(null, null);
                Field nf = Native950Interactions.class.getDeclaredField("npcView"); nf.setAccessible(true); nf.set(f.input, view);
                block(f, "R1 no routed store stocks a Convert-only id", Native950EconomyRegressionAcceptance::convertIds);
                block(f, "R2 Oziach's Rune platebody is bought at the wiki price and worn", Native950EconomyRegressionAcceptance::runePlatebody);
                block(f, "R3 Lumbridge General Store's free samples: Free! section and Take 1 for no coins", Native950EconomyRegressionAcceptance::freeSamples);
                block(f, "R4 the paid tinderbox and hammer are stocked at the wiki's 10 x 1 and 10 x 13", Native950EconomyRegressionAcceptance::paidDuplicates);
                block(f, "R5 selling a taken sample back returns it to the sample stock for no money", Native950EconomyRegressionAcceptance::sampleGiveBack);
                block(f, "R6 Buy 4 on the white candle gives a fork handle for no coins", Native950EconomyRegressionAcceptance::forkHandle);
                block(f, "R7 value-1 rows the client prices at 1 coin are withheld", Native950EconomyRegressionAcceptance::withheldRows);
                block(f, "R8 backpack Examine prints the wiki text with no GE price", Native950EconomyRegressionAcceptance::backpackExamine);
                block(f, "R9 the Sell tab's Examine prints no Item ID line", Native950EconomyRegressionAcceptance::sellTabExamine);
                block(f, "R10 the ore box milestone follows temporary Mining boosts", Native950EconomyRegressionAcceptance::oreBoxBoostedLevel);
                view.close();
            }
            return null;
        }).get(900, TimeUnit.SECONDS);
        for (String line : results) System.out.println(line);
        System.out.println((failures == 0 ? "PASS" : "FAIL") + " economy regressions: " + (results.size() - failures) + " of " + results.size()
                + " blocks pass, " + checks + " checks, " + inputs + " encrypted inputs");
        System.exit(failures == 0 ? 0 : 1);
    }

    static void block(Fixture f, String name, Block b) {
        try {
            reset(f);
            b.run(f);
            results.add("PASS: " + name);
        } catch (Throwable failure) {
            failures++;
            results.add("FAIL: " + name + " -- " + failure);
        } finally {
            try { reset(f); } catch (Throwable ignored) { }
        }
    }

    // ------------------------------------------------------------------ helpers

    static void reset(Fixture f) {
        Player p = f.player;
        p.getControlerManager().forceStop(); p.unlock(); p.setIronMan(false); p.closeInterfaces();
        f.clear(); p.setMoneyPouchValue(0); f.drain(); f.frames.clear();
        Native950ShopStock.reset();
        Native950FeatureState.put(p, 24, null);   // round 6's free-sample stock (tag 24); absent at baseline
    }

    static ShopViewer open(Fixture f, int store) {
        check(ShopsDataParser.openShop(f.player, store), "store " + store + " opens");
        f.drain();
        ShopViewer shop = Native950ShopUi.viewing(f.player);
        check(shop != null, "store " + store + " is on screen");
        return shop;
    }

    static int slotOf(Fixture f, ShopViewer s, int id) {
        for (int i = 0; i < s.getStoreSize(); i++) if (s.nativeStockItemId(f.player, i) == id) return i;
        return -1;
    }

    static int slotNamed(Fixture f, ShopViewer s, String name) {
        for (int i = 0; i < s.getStoreSize(); i++) {
            int id = s.nativeStockItemId(f.player, i);
            if (id >= 0 && name.equals(ItemDefinitions.getItemDefinitions(id).getName())) return i;
        }
        return -1;
    }

    static long money(Fixture f) { return (long) f.amount(995) + f.player.getMoneyPouchValue(); }

    static NPC place(Fixture f, int id) {
        Player p = f.player;
        NPC n = NPC.createNative950Diagnostic(id, new WorldTile(3218, 3258, 0));
        Native950World.getInstance().addAuthoredNpc(n, null, 0);
        p.setLocation(new WorldTile(3217, 3258, 0)); World.updateEntityRegion(p); p.resetMasks();
        view.synchronize(p, f.channel, 15, true); f.drain();
        return n;
    }

    // ------------------------------------------------------------------ R1

    static void convertIds(Fixture f) {
        int stores = 0, rows = 0; List<String> bad = new ArrayList<String>();
        java.util.Set<Integer> seen = new java.util.HashSet<Integer>();
        for (int npc : Native950Shops.merchantIds()) {
            int store = Native950Shops.shopId(npc);
            if (store < 0 || !seen.add(store)) continue;
            ShopViewer s = ShopsDataParser.viewerFor(store);
            check(s != null, "routed store " + store + " exists");
            stores++;
            for (ShopItem row : s.getMainStock()) {
                rows++;
                String[] options = ItemDefinitions.getItemDefinitions(row.getId()).inventoryOptions;
                if (options != null && options.length > 0 && "Convert".equals(options[0])) bad.add(store + ":" + row.getId());
            }
        }
        check(stores >= 190 && rows > 2000, "scanned " + stores + " stores, " + rows + " rows");
        check(bad.isEmpty(), bad.size() + " routed rows stock a Convert-only id, e.g. " + (bad.isEmpty() ? "" : bad.subList(0, Math.min(5, bad.size()))));
    }

    // ------------------------------------------------------------------ R2

    static void runePlatebody(Fixture f) {
        Player p = f.player;
        f.level(Skills.DEFENCE, 50);
        f.give(995, 100000);
        ShopViewer oziach = open(f, 2119);
        int slot = slotNamed(f, oziach, "Rune platebody");
        check(slot >= 0, "Oziach's Armour lists a Rune platebody");
        int id = oziach.nativeStockItemId(p, slot);
        long before = money(f);
        f.button(1265, 20, 2, slot, id);
        long paid = before - money(f);
        check(f.amount(id) == 1, "Buy 1 put the platebody in the backpack");
        check(id == 45543, "the platebody sold is 45543 (the wiki's id), not " + id);
        check(paid == 41680, "it cost the wiki's 41,680 coins, not " + paid);
        p.closeInterfaces(); f.run(2);           // the purchase's backpack change is published on the next ticks
        f.button(1473, 5, 2, f.slot(id), id);   // backpack option 2 = the cache's "Wear"
        f.run(1);
        Item worn = p.getEquipment().getItem(4);
        check(worn != null && worn.getId() == 45543 && f.amount(id) == 0, "Wear put it on the body slot, got " + worn);
    }

    // ------------------------------------------------------------------ R3 + R5

    static int freeSlotOfDagger = -1;

    static void freeSamples(Fixture f) {
        Player p = f.player;
        NPC keeper = place(f, 520);
        try {
            int option = Native950Shops.option(520);
            check(option >= 1, "the shopkeeper has a Trade slot");
            f.frames.clear();
            f.npcClick(keeper, option);
            ShopViewer shop = Native950ShopUi.viewing(p);
            check(shop != null && Native950Shops.shopId(520) == 2100, "Trade on the Lumbridge shopkeeper opens the General Store");
            check(f.varps.containsKey(305) && f.varps.get(305) == 553, "varp 305 names the retail free-sample container 553, got " + f.varps.get(305));
            int[][] free = f.lastInventory(553);
            check(free != null, "container 553 was sent");
            check(free[0].length == 4 && free[0][0] == 590 && free[0][1] == 2347 && free[0][2] == 1205 && free[0][3] == 25692,
                    "553 carries tinderbox, hammer, bronze dagger, off-hand bronze dagger");
            for (int i = 0; i < 4; i++) check(free[1][i] == 1, "one of each sample");
            check(f.events(1265, 14), "the Free! section's cells (1265:14) are unlocked for clicks");
            freeSlotOfDagger = 2;
            long before = money(f);
            f.button(1265, 14, 2, freeSlotOfDagger, 1205);  // Take 1
            check(f.amount(1205) == 1, "Take 1 put the bronze dagger in the backpack");
            check(money(f) == before && before == 0, "and cost nothing (the player carries no coins)");
            int[][] after = f.lastInventory(553);
            check(after != null && after[0][2] == -1, "the taken sample's cell empties");
            f.button(1265, 14, 2, freeSlotOfDagger, 1205);
            check(f.amount(1205) == 1, "a second Take on the emptied cell gives nothing");
        } finally {
            World.removeNative950Npc(keeper);
        }
    }

    static void sampleGiveBack(Fixture f) {
        Player p = f.player;
        ShopViewer shop = open(f, 2100);
        f.button(1265, 14, 2, 2, 1205);
        check(f.amount(1205) == 1, "the sample was taken");
        f.frames.clear();
        f.button(1265, 32, 1, -1, -1);                  // Sell tab
        long before = money(f);
        f.button(1265, 20, 2, f.slot(1205), 1205);     // Sell 1
        check(f.amount(1205) == 0, "the dagger left the backpack");
        check(money(f) == before, "no money was paid for it");
        int[][] free = f.lastInventory(553);
        check(free != null && free[0][2] == 1205 && free[1][2] == 1, "it is back in the sample stock");
        check(slotOf(f, shop, 1205) < 0, "and did not become ordinary general-store stock");
    }

    // ------------------------------------------------------------------ R4

    static void paidDuplicates(Fixture f) {
        f.give(995, 1000);
        ShopViewer shop = open(f, 2100);
        int tinderbox = slotOf(f, shop, 590), hammer = slotOf(f, shop, 2347);
        check(tinderbox >= 0 && hammer >= 0, "the paid grid lists a tinderbox and a hammer");
        check(shop.nativeStock(f.player, tinderbox).getAmount() == 10, "the paid tinderbox row stocks 10 (wiki), got " + shop.nativeStock(f.player, tinderbox).getAmount());
        check(shop.nativeStock(f.player, hammer).getAmount() == 10, "the paid hammer row stocks 10 (wiki), got " + shop.nativeStock(f.player, hammer).getAmount());
        long before = money(f);
        f.button(1265, 20, 2, tinderbox, 590);
        check(f.amount(590) == 1 && before - money(f) == 1, "a tinderbox costs 1 coin");
        before = money(f);
        f.button(1265, 20, 2, hammer, 2347);
        check(f.amount(2347) == 1 && before - money(f) == 13, "a hammer costs 13 coins, paid " + (before - money(f)));
    }

    // ------------------------------------------------------------------ R6

    static void forkHandle(Fixture f) {
        ShopViewer shop = open(f, 2024);
        check(slotOf(f, shop, 24170) < 0, "the Candle Shop does not stock fork handles as a row");
        int candle = slotOf(f, shop, 36);
        check(candle >= 0, "the Candle Shop stocks white candles");
        int stock = shop.nativeStock(f.player, candle).getAmount();
        check(money(f) == 0, "the player carries no coins");
        f.button(1265, 20, 3, candle, 36);                // option 3 = "Buy 4" on the white candle
        check(f.amount(24170) == 1, "Buy 4 gave a fork handle");
        check(f.amount(36) == 0, "and no candles");
        check(shop.nativeStock(f.player, candle).getAmount() == stock - 4, "the candle stock dropped by 4");
        check(money(f) == 0, "for no coins");
    }

    // ------------------------------------------------------------------ R7

    static void withheldRows(Fixture f) {
        int[][] expected = {{2153, 55618}, {2153, 55622}, {2153, 55612}, {2153, 55610}, {2015, 51393}, {2035, 50182}, {2079, 37144}, {2105, 49534}, {2144, 6708}, {2129, 3711}};
        for (int[] row : expected) {
            ShopViewer s = ShopsDataParser.viewerFor(row[0]);
            check(s != null, "store " + row[0] + " exists");
            boolean stocked = false;
            for (ShopItem item : s.getMainStock()) if (item.getId() == row[1]) stocked = true;
            check(!stocked, "store " + row[0] + " (" + s.getName() + ") does not stock " + row[1] + " ("
                    + ItemDefinitions.getItemDefinitions(row[1]).getName() + ") at the client's 1 coin");
        }
    }

    // ------------------------------------------------------------------ R8, R9

    static List<String> messagesAfter(Fixture f, int from) {
        List<String> out = new ArrayList<String>();
        for (int i = from; i < f.frames.size(); i++) if (f.frames.get(i).kind == ServerPacket.MESSAGE_GAME) out.add(f.frames.get(i).text());
        return out;
    }

    static void backpackExamine(Fixture f) {
        f.give(45543, 1);
        f.drain();
        int mark = f.frames.size();
        f.button(1473, 5, 10, f.slot(45543), 45543);     // native Examine
        List<String> messages = messagesAfter(f, mark);
        check(!messages.isEmpty(), "Examine printed something");
        boolean text = false;
        for (String m : messages) {
            if (m.contains("A rune platebody.")) text = true;
            check(!m.contains("GE:") && !m.contains(" | ") && !m.contains("Item ID"), "no price, separator or debug id in: " + m);
        }
        check(text, "the wiki examine 'A rune platebody.' was printed: " + messages);
    }

    static void sellTabExamine(Fixture f) {
        f.give(45543, 1);
        open(f, 2100);
        f.button(1265, 32, 1, -1, -1);
        int mark = f.frames.size();
        f.button(1265, 20, 10, f.slot(45543), 45543);
        List<String> messages = messagesAfter(f, mark);
        check(!messages.isEmpty(), "the Sell-tab Examine printed something");
        for (String m : messages) check(!m.contains("Item ID") && !m.contains("GE guide price"), "no debug id or legacy GE line in: " + m);
    }

    // ------------------------------------------------------------------ R10

    static void oreBoxBoostedLevel(Fixture f) {
        Player p = f.player;
        p.getOreBoxContents().clear();
        p.getOreBoxContents().put(436, 100);
        f.give(44779, 1); f.give(436, 5);
        // Base Mining 6 (the copper milestone is 7), boosted to 7 as a potion would.
        p.getSkills().setXpWithoutRefresh(Skills.MINING, Skills.getXPForLevel(Skills.MINING, 6));
        p.getSkills().setLevelWithoutRefresh(Skills.MINING, 7);
        f.run(2);
        f.button(1473, 5, 1, f.slot(44779), 44779);       // Fill
        f.run(1);
        // Wiki Template:Ore box mechanics revision36763077 explicitly permits temporary boosts.
        check(Native950OreBox.stored(p, 436) == 105 && f.amount(436) == 0,
                "boosted Mining 7 permits the +20 capacity");
        p.getSkills().setLevelWithoutRefresh(Skills.MINING, 6);
        f.give(436, 5);f.run(2);
        f.button(1473, 5, 1, f.slot(44779), 44779);f.run(1);
        check(Native950OreBox.stored(p, 436) == 105 && f.amount(436) == 5,
                "expiring boost preserves excess ore but does not permit another deposit");
        p.getSkills().setXpWithoutRefresh(Skills.MINING, Skills.getXPForLevel(Skills.MINING, 7));
        p.getSkills().setLevelWithoutRefresh(Skills.MINING, 7);f.run(2);
        f.button(1473, 5, 1, f.slot(44779), 44779);f.run(1);
        check(Native950OreBox.stored(p, 436) == 110 && f.amount(436) == 0,
                "permanent level 7 permits more ore without losing the boosted deposit");
        p.getOreBoxContents().clear();
    }

    // ------------------------------------------------------------------ fixture

    static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
        String text() {
            int start = 0;
            if (body.length > 0) start = (body[0] & 255) < 128 ? 1 : 2;
            start += 5;
            int end = start;
            while (end < body.length && body[end] != 0) end++;
            return start >= body.length ? "" : new String(body, start, end - start, StandardCharsets.ISO_8859_1);
        }
    }

    static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<Frame> frames = new ArrayList<Frame>();
        final Map<Integer, Integer> varps = new HashMap<Integer, Integer>();
        final Player player; final Native950Interactions input;

        Fixture() {
            player = Player.createNative950("economy-route", new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player); player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
            input.bootstrap(); drain(); frames.clear();
        }
        void clear() { input.walking(); player.resetWalkSteps(); player.resetMasks(); for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null); run(2); }
        void give(int id, int amount) { if (!Native950Skilling.giveItem(player, id, amount)) throw new AssertionError("cannot give " + id); }
        void level(int skill, int level) { player.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); player.getSkills().setLevelWithoutRefresh(skill, level); }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        int slot(int id) { int slot = player.getInventory().items.lookupSlot(id); if (slot < 0) throw new AssertionError("no " + id + " in the backpack"); return slot; }
        void run(int count) { for (int i = 0; i < count; i++) { input.beginTick(); player.processEntity(); player.processEntityUpdate(); input.afterMovement(); channel.write(Native950Packets.tickEnd()); drain(); player.resetMasks(); } }
        void send(ByteBuf bytes) { channel.writeInbound(bytes); channel.runPendingTasks(); if (transport.drainActions(input::handle) != 1) throw new AssertionError("encrypted input did not reach the router"); inputs++; drain(); }
        /** IF_BUTTON1..10 with the 950 field order the shop acceptances use. */
        void button(int face, int component, int option, int slot, int item) {
            int[] codes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59}; int h = (face << 16) | component;
            ByteBuf b = Unpooled.buffer(10); b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255); b.writeMedium(item);
            b.writeByte(h >>> 16); b.writeByte(h >>> 24); b.writeByte(h); b.writeByte(h >>> 8); b.writeShort(slot); send(b);
        }
        void npcClick(NPC n, int option) {
            int[] codes = {60, 92, 27, 107, 13}; ByteBuf b = Unpooled.buffer(4);
            b.writeByte((codes[option - 1] + clientCipher.getAsInt()) & 255); b.writeByte(0); b.writeByte(n.getIndex() >>> 8); b.writeByte(n.getIndex() + 128);
            send(b); run(3);
        }
        /** The last full update of {@code container}: {ids, amounts}, or null. */
        int[][] lastInventory(int container) {
            for (int i = frames.size() - 1; i >= 0; i--) {
                Frame fr = frames.get(i);
                if (fr.kind != ServerPacket.UPDATE_INV_FULL || fr.body.length < 5) continue;
                if ((((fr.body[0] & 255) << 8) | (fr.body[1] & 255)) != container) continue;
                int count = ((fr.body[3] & 255) << 8) | (fr.body[4] & 255), at = 5;
                int[] ids = new int[count], amounts = new int[count];
                for (int s = 0; s < count; s++) {
                    ids[s] = (((fr.body[at] & 255) << 16) | ((fr.body[at + 1] & 255) << 8) | (fr.body[at + 2] & 255)) - 1; at += 3;
                    int a = fr.body[at++] & 255;
                    if (a == 255) { a = ((fr.body[at] & 255) << 24) | ((fr.body[at + 1] & 255) << 16) | ((fr.body[at + 2] & 255) << 8) | (fr.body[at + 3] & 255); at += 4; }
                    amounts[s] = a;
                }
                return new int[][]{ids, amounts};
            }
            return null;
        }
        /** True when an IF_SETEVENTS for {@code face:component} was sent. */
        boolean events(int face, int component) {
            for (Frame fr : frames) {
                if (fr.kind != ServerPacket.IF_SETEVENTS || fr.body.length < 12) continue;
                int hash = (fr.body[8] & 255) | ((fr.body[9] & 255) << 8) | ((fr.body[10] & 255) << 16) | ((fr.body[11] & 255) << 24);
                if (hash == ((face << 16) | component)) return true;
            }
            return false;
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null; for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    if (kind == null) throw new AssertionError("unknown 950 opcode " + opcode);
                    int length = kind.size(); if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                    byte[] body = new byte[length]; bytes.getBytes(bytes.readerIndex(), body);
                    int at = bytes.readerIndex();
                    if (kind == ServerPacket.VARP_SMALL && length == 3) varps.put(((bytes.getUnsignedByte(at + 2) - 128) & 255) | (bytes.getUnsignedByte(at + 1) << 8), (int) bytes.getByte(at));
                    if (kind == ServerPacket.VARP_LARGE && length == 6) varps.put(((bytes.getUnsignedByte(at) - 128) & 255) | (bytes.getUnsignedByte(at + 1) << 8),
                            (bytes.getUnsignedByte(at + 2) << 8) | bytes.getUnsignedByte(at + 3) | (bytes.getUnsignedByte(at + 4) << 24) | (bytes.getUnsignedByte(at + 5) << 16));
                    frames.add(new Frame(kind, body));
                    bytes.skipBytes(length);
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            if (!channel.isActive() || transport.terminalFailure() != null) throw new AssertionError("transport failed: " + transport.terminalFailure());
        }
        public void close() { input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }
}
