package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.items.ItemExaminesDataParser;
import com.rs.utils.data.parsers.misc.ShopsDataParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Round 6 (economy), the parts the baseline cannot even compile: feature tag 24 (per-player free-sample
 * stock) across a relogin and the clock, a sample reappearing on an open screen, Take All on a stack,
 * refusals (full backpack, stale cell), Info and Examine on a sample cell, the ironman clone's own
 * stock, the respawned-sample sale, the fork handle's fallbacks, the withheld-row notice, the boot
 * check's Convert refusal, the examine table and the guide prices. Encrypted inputs through
 * {@link Native950EconomyRegressionAcceptance.Fixture}; {@code Native950EconomyRegressionAcceptance}
 * holds the ten baseline regressions. No listener, no authentication, no account file.
 */
public final class Native950EconomyAcceptance {

    static int checks;

    static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Shops.verifyCacheBindings();
        Native950World.getInstance().execute(() -> {
            ShopsDataParser.init();
            com.rs.Scanner.scan();
            try (Native950EconomyRegressionAcceptance.Fixture f = new Native950EconomyRegressionAcceptance.Fixture()) {
                Native950EconomyRegressionAcceptance.view = new Native950NpcView(null, null);
                Field nf = Native950Interactions.class.getDeclaredField("npcView"); nf.setAccessible(true); nf.set(f.input, Native950EconomyRegressionAcceptance.view);
                bootChecks();
                samplesAcrossRelogAndClock(f);
                sampleRefusalsAndCells(f);
                takeAllStack(f);
                ironmanAndRespawnedSale(f);
                forkHandleFallbacks(f);
                withheldNotice(f);
                shelfLayoutVersion(f);
                examines();
                guidePrices();
                Native950EconomyRegressionAcceptance.view.close();
            } finally {
                Native950FreeSamples.clock(null);
            }
            return null;
        }).get(900, TimeUnit.SECONDS);
        System.out.println("PASS economy: " + checks + " checks, " + Native950EconomyRegressionAcceptance.inputs + " encrypted inputs; free samples on "
                + Native950FreeSamples.table().size() + " retail containers with per-player stock on feature tag " + Native950FreeSamples.TAG
                + ", Convert-only ids refused at boot, " + Native950ItemExamines.size() + " wiki examines, " + Native950GuidePrices.size()
                + " guide prices (" + Native950GuidePrices.stamp() + ")");
    }

    static void reset(Native950EconomyRegressionAcceptance.Fixture f) {
        Native950EconomyRegressionAcceptance.reset(f);
    }

    /** A fixed wall clock the sample restock reads: {@code minute} whole minutes plus {@code seconds}. */
    static void at(long minute, int seconds) {
        final long millis = minute * 60_000L + seconds * 1000L;
        Native950FreeSamples.clock(() -> millis);
    }

    static final long T0 = 29_600_000L;   // a UTC minute in September 2026

    // ------------------------------------------------------------------ boot

    static void bootChecks() {
        check(Native950ShopEconomy.convertOnly(1127), "1127 Rune platebody is Convert-only in the 950 cache");
        check(!Native950ShopEconomy.convertOnly(45543), "45543 Rune platebody is not");
        boolean refused = false;
        try { Native950ShopEconomy.refuseConvert(1127, "a test table"); } catch (IllegalStateException expected) { refused = expected.getMessage().contains("Convert-only"); }
        check(refused, "the boot check refuses a table naming a Convert-only id");
        check(Native950ShopEconomy.convertChecked() >= 2400, "the boot check read every routed, hidden, withheld and sample id: " + Native950ShopEconomy.convertChecked());
        check(Native950FreeSamples.table().size() == 18 && Native950FreeSamples.rows() == 55, "55 samples in 18 stores");
        Native950FreeSamples.Samples lumbridge = Native950FreeSamples.table().get(2100);
        check(lumbridge != null && lumbridge.container == 553 && lumbridge.items.length == 4, "Lumbridge's samples live on container 553");
        int[] stock = Native950FreeSamples.containerStock(553);
        check(stock[0] == 4 && stock[1] == 590 && stock[2] == 1 && stock[3] == 2347 && stock[5] == 1205 && stock[7] == 25692,
                "container 553's own stock list (cache opcode 21) is the four samples, one each");
        int withheld = 0;
        for (List<Native950ShopEconomy.Withheld> list : Native950ShopEconomy.withheld().values()) withheld += list.size();
        check(withheld == 27, "27 withheld rows, got " + withheld);
        System.out.println("PASS: boot check - Convert-only ids refused, 55 samples on their retail containers, 27 withheld rows re-verified");
    }

    // ------------------------------------------------------------------ tag 24 across relog and clock

    static void samplesAcrossRelogAndClock(Native950EconomyRegressionAcceptance.Fixture f) throws IOException {
        reset(f);
        Player p = f.player;
        at(T0, 10);
        Native950EconomyRegressionAcceptance.open(f, 2100);
        f.button(1265, 14, 2, 2, 1205);
        check(f.amount(1205) == 1, "the dagger was taken");
        byte[] block = Native950FeatureState.stored(p).get(Native950FreeSamples.TAG);
        check(block != null && block.length == 2 + Native950FreeSamples.ROW_BYTES, "tag 24 holds exactly one row: " + (block == null ? -1 : block.length));
        Native950FreeSamples.validateSaved(block);
        Map<Integer, Native950FreeSamples.Entry> rows = Native950FreeSamples.decode(block);
        Native950FreeSamples.Entry row = rows.get(Native950FreeSamples.rowKey(2100, 2));
        check(row != null && row.amount == 0 && row.minute == T0, "the saved row is store 2100, sample 2, amount 0 at minute T0");
        // Relog: the character's feature state goes through the save envelope and back.
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        Native950FeatureState.capture(p).encode(new DataOutputStream(bytes));
        p.closeInterfaces(); f.run(1);
        Native950FeatureState.EMPTY.commit(p);
        check(Native950FeatureState.stored(p).get(Native950FreeSamples.TAG) == null, "logged out: no live sample state");
        Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))).restore(p);
        at(T0, 50);
        f.frames.clear();
        Native950EconomyRegressionAcceptance.open(f, 2100);
        int[][] free = f.lastInventory(553);
        check(free != null && free[0][2] == -1 && free[0][0] == 590, "after the relog, in the same minute, the dagger is still taken");
        f.button(1265, 14, 2, 2, 1205);
        check(f.amount(1205) == 1, "and cannot be taken twice");
        // The clock: the next minute restores one (wiki "General stores": 1% of base, at least 1, a minute).
        at(T0 + 1, 0);
        f.frames.clear();
        Native950ShopStock.cycle();
        f.drain();
        free = f.lastInventory(553);
        check(free != null && free[0][2] == 1205 && free[1][2] == 1, "a minute later the open screen shows the dagger again, sent by the restock minute");
        boolean rebuilt = false;
        for (Native950EconomyRegressionAcceptance.Frame fr : f.frames) if (fr.kind == ServerPacket.RUNCLIENTSCRIPT && fr.body.length >= 4
                && ((fr.body[fr.body.length - 4] & 255) << 24 | (fr.body[fr.body.length - 3] & 255) << 16 | (fr.body[fr.body.length - 2] & 255) << 8 | (fr.body[fr.body.length - 1] & 255)) == 6083) rebuilt = true;
        check(rebuilt, "and asks the client to lay the screen out again (script 6083) so the returning cell is drawn");
        check(Native950FreeSamples.decode(Native950FeatureState.stored(p).get(Native950FreeSamples.TAG)).isEmpty() || Native950FreeSamples.amounts(p, 2100, Native950FreeSamples.table().get(2100))[2] == 1,
                "the restored row reads as base");
        f.button(1265, 14, 2, 2, 1205);
        check(f.amount(1205) == 2, "and it can be taken again");
        // A malformed block reads as "every sample at base" and is refused by validation.
        byte[] bad = block.clone(); bad[0] = 9;
        boolean refused = false; try { Native950FreeSamples.validateSaved(bad); } catch (IOException expected) { refused = true; }
        check(refused && Native950FreeSamples.decode(bad).isEmpty(), "an unknown tag-24 version is refused and reads as base");
        byte[] truncated = java.util.Arrays.copyOf(block, block.length - 1);
        refused = false; try { Native950FreeSamples.validateSaved(truncated); } catch (IOException expected) { refused = true; }
        check(refused, "a truncated tag-24 block is refused");
        p.closeInterfaces(); f.run(1);
        System.out.println("PASS: tag 24 - a taken sample stays taken across a relogin in the same minute and returns on the next minute, on an open screen too");
    }

    // ------------------------------------------------------------------ refusals and cells

    static void sampleRefusalsAndCells(Native950EconomyRegressionAcceptance.Fixture f) {
        reset(f);
        Player p = f.player;
        at(T0 + 10, 0);
        ShopViewer shop = Native950EconomyRegressionAcceptance.open(f, 2100);
        // Stale: the client names a different item than the cell holds.
        f.button(1265, 14, 2, 2, 590);
        check(f.amount(1205) == 0 && f.amount(590) == 0, "a stale Take (wrong item) moves nothing");
        // Info selects the cell for 6108's panel.
        f.button(1265, 14, 1, 0, 590);
        check(f.varps.get(299) != null && f.varps.get(299) == 553 && f.varps.get(301) != null && f.varps.get(301) == 0, "Info selects container 553 slot 0 (varps 299/301)");
        // Examine on a sample cell prints its wiki examine.
        int mark = f.frames.size();
        f.button(1265, 14, 10, 0, 590);
        boolean examined = false;
        for (int i = mark; i < f.frames.size(); i++)
            if (f.frames.get(i).kind == ServerPacket.MESSAGE_GAME && f.frames.get(i).text().equals("Useful for lighting a fire.")) examined = true;
        check(examined, "Examine on the tinderbox sample prints 'Useful for lighting a fire.'");
        // A full backpack: nothing is taken and the sample stock is untouched.
        for (int i = 0; i < 28; i++) p.getInventory().items.set(i, new Item(1511, 1));
        f.run(2);
        f.button(1265, 14, 2, 2, 1205);
        check(f.amount(1205) == 0 && Native950FreeSamples.amounts(p, 2100, Native950FreeSamples.table().get(2100))[2] == 1,
                "a full backpack takes nothing and leaves the sample in stock");
        check(Native950ShopUi.viewing(p) == shop, "the shop stays open");
        p.closeInterfaces(); f.run(1);
        System.out.println("PASS: sample cells - stale Take ignored, Info selects 553, Examine prints the wiki text, full backpack refused whole");
    }

    // ------------------------------------------------------------------ Take All on a stack

    static void takeAllStack(Native950EconomyRegressionAcceptance.Fixture f) {
        reset(f);
        Player p = f.player;
        at(T0 + 20, 0);
        f.frames.clear();
        ShopViewer aubury = Native950EconomyRegressionAcceptance.open(f, 2012);
        check(f.varps.get(305) != null && f.varps.get(305) == 557, "Aubury's samples are container 557");
        int paidAir = Native950EconomyRegressionAcceptance.slotOf(f, aubury, 556);
        check(paidAir >= 0 && aubury.nativeStock(p, paidAir).getAmount() == 2100, "the paid air rune row (2,100) is back beside the sample");
        f.button(1265, 14, 7, 0, 556);                 // Take All
        check(f.amount(556) == 30, "Take All gave the 30 sample air runes, got " + f.amount(556));
        check(aubury.nativeStock(p, paidAir).getAmount() == 2100, "the paid stock is untouched");
        int[][] free = f.lastInventory(557);
        check(free != null && free[0][0] == -1 && free[0][1] == 558, "the air rune cell empties; the mind runes remain");
        // 30 base restocks 1 a minute (1% of 30 is below the 1-item minimum).
        at(T0 + 21, 0);
        check(Native950FreeSamples.amounts(p, 2012, Native950FreeSamples.table().get(2012))[0] == 1, "one minute restores one air rune");
        at(T0 + 50, 0);
        check(Native950FreeSamples.amounts(p, 2012, Native950FreeSamples.table().get(2012))[0] == 30, "thirty minutes restore all thirty");
        p.closeInterfaces(); f.run(1);
        System.out.println("PASS: Take All on a stackable sample, paid stock separate, 1-a-minute restock of a 30 stack");
    }

    // ------------------------------------------------------------------ ironman clone, respawned-sample sale

    static void ironmanAndRespawnedSale(Native950EconomyRegressionAcceptance.Fixture f) {
        reset(f);
        Player p = f.player;
        at(T0 + 60, 0);
        Native950EconomyRegressionAcceptance.open(f, 2100);
        f.button(1265, 14, 2, 2, 1205);
        check(f.amount(1205) == 1, "the dagger was taken at the ordinary store");
        p.closeInterfaces(); f.run(1);
        p.setIronMan(true);
        f.frames.clear();
        check(ShopsDataParser.openShop(p, 2100), "the ironman store opens");
        f.drain();
        check(ShopsDataParser.keyOf(Native950ShopUi.viewing(p)) == 3100, "an ironman gets the clone store 3100");
        int[][] free = f.lastInventory(553);
        check(free != null && free[0][2] == 1205, "the ironman clone has its own sample stock: the dagger is there");
        p.closeInterfaces(); f.run(1);
        p.setIronMan(false);
        // Respawned: with the sample back at base, selling a dagger is an ordinary general-store sale.
        at(T0 + 61, 0);
        Native950EconomyRegressionAcceptance.open(f, 2100);
        f.button(1265, 32, 1, -1, -1);
        long before = Native950EconomyRegressionAcceptance.money(f);
        f.button(1265, 20, 2, f.slot(1205), 1205);
        check(f.amount(1205) == 0 && Native950EconomyRegressionAcceptance.money(f) - before == Native950ShopPrices.sell(1205),
                "once the sample has respawned, a sold dagger is bought for coins (" + Native950ShopPrices.sell(1205) + ")");
        p.closeInterfaces(); f.run(1);
        System.out.println("PASS: the ironman clone keeps its own sample stock; a sample sold after it respawned is an ordinary sale");
    }

    // ------------------------------------------------------------------ fork handle fallbacks

    static void forkHandleFallbacks(Native950EconomyRegressionAcceptance.Fixture f) {
        reset(f);
        Player p = f.player;
        f.give(995, 1000);
        for (int i = 1; i < 26; i++) p.getInventory().items.set(i, new Item(1511, 1));   // 2 free slots
        f.run(2);
        ShopViewer shop = Native950EconomyRegressionAcceptance.open(f, 2024);
        int candle = Native950EconomyRegressionAcceptance.slotOf(f, shop, 36), stock = shop.nativeStock(p, candle).getAmount();
        long before = Native950EconomyRegressionAcceptance.money(f);
        f.button(1265, 20, 3, candle, 36);
        check(f.amount(24170) == 0 && f.amount(36) == 2, "with 2 free spaces, Buy 4 buys 2 candles instead of a fork handle, got " + f.amount(36));
        check(before - Native950EconomyRegressionAcceptance.money(f) == 2L * Native950ShopPrices.buy(36), "and charges for the 2 candles");
        check(shop.nativeStock(p, candle).getAmount() == stock - 2, "the candle stock drops by 2");
        p.closeInterfaces(); f.run(1);
        System.out.println("PASS: fork handle falls back to an ordinary purchase when the backpack has fewer than 4 spaces");
    }

    // ------------------------------------------------------------------ withheld notice

    static void withheldNotice(Native950EconomyRegressionAcceptance.Fixture f) {
        reset(f);
        Player p = f.player;
        int mark = f.frames.size();
        Native950EconomyRegressionAcceptance.open(f, 2153);
        String notice = null;
        for (int i = mark; i < f.frames.size(); i++)
            if (f.frames.get(i).kind == ServerPacket.MESSAGE_GAME && f.frames.get(i).text().startsWith("Not stocked on this server: ")) notice = f.frames.get(i).text();
        check(notice != null && notice.contains("Greater ensouled cloth"), "Thalmund's Wares names what it does not stock: " + notice);
        p.closeInterfaces(); f.run(1);
        mark = f.frames.size();
        Native950EconomyRegressionAcceptance.open(f, 2153);
        for (int i = mark; i < f.frames.size(); i++)
            check(!(f.frames.get(i).kind == ServerPacket.MESSAGE_GAME && f.frames.get(i).text().startsWith("Not stocked")), "the notice is once per session");
        p.closeInterfaces(); f.run(1);
        System.out.println("PASS: a store with withheld rows names them once: " + notice);
    }

    // ------------------------------------------------------------------ tag 21 layout version

    static byte[] shelfBlock(int version, int[][] shelves) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeByte(version); out.writeLong(com.rs.utils.Utils.currentTimeMillis()); out.writeByte(shelves.length);
        for (int[] shelf : shelves) { out.writeShort(shelf[0]); out.writeByte(1); out.writeByte(shelf[1]); out.writeInt(shelf[2]); out.writeByte(0); if(version>=3)out.writeByte(0); }
        out.flush();
        return bytes.toByteArray();
    }

    static void shelfLayoutVersion(Native950EconomyRegressionAcceptance.Fixture f) throws IOException {
        reset(f);
        Player p = f.player;
        ShopViewer lumbridge = ShopsDataParser.viewerFor(2100), alKharid = ShopsDataParser.viewerFor(2001);
        check(Native950ShopEconomy.relaidInRound6(2100) && Native950ShopEconomy.relaidInRound6(3100) && !Native950ShopEconomy.relaidInRound6(2001), "Lumbridge was re-laid out, Al Kharid was not");
        int lumbridgeBase = lumbridge.nativeBaseAmount(2), alKharidBase = alKharid.nativeBaseAmount(0);
        // A block written before round 6 (version 1) names slot 2 of both stores.
        Native950ShopStock.forget(p);
        Native950ShopShelves.restore(p, shelfBlock(Native950ShopShelves.LAYOUT_BEFORE_ROUND6, new int[][]{{2100, 2, 0}, {2001, 0, alKharidBase - 3}}));
        check(Native950ShopStock.stock(p, lumbridge, 2).getAmount() == lumbridgeBase, "a pre-round-6 Lumbridge shelf is dropped: its slot 2 was the free dagger, now the "
                + ItemDefinitions.getItemDefinitions(lumbridge.nativeStockItemId(p, 2)).getName());
        check(Native950ShopStock.stock(p, alKharid, 0).getAmount() == alKharidBase - 3, "a pre-round-6 shelf of an unchanged store still applies");
        // The same block written by this build (version 2) applies to both.
        Native950ShopStock.forget(p);
        Native950ShopShelves.restore(p, shelfBlock(Native950ShopShelves.VERSION, new int[][]{{2100, 2, 0}, {2001, 0, alKharidBase - 3}}));
        check(Native950ShopStock.stock(p, lumbridge, 2).getAmount() == 0 && Native950ShopStock.stock(p, alKharid, 0).getAmount() == alKharidBase - 3, "a current block applies to both");
        byte[] captured = Native950ShopShelves.capture(p);
        check(captured != null && captured[0] == Native950ShopShelves.VERSION, "shelves are written as version " + Native950ShopShelves.VERSION);
        Native950ShopStock.forget(p);
        System.out.println("PASS: tag 21 - a pre-round-6 shelf for one of the 34 re-laid-out stores comes back at base; other stores and current blocks apply");
    }

    // ------------------------------------------------------------------ examines, guide prices

    static void examines() {
        check("A rune platebody.".equals(Native950ItemExamines.byId(45543)), "45543 reads 'A rune platebody.'");
        check("A rune platebody.".equals(ItemExaminesDataParser.getExamine(new Item(1127, 1))), "the Convert-only 1127 shares the name's examine");
        int note = ItemDefinitions.getItemDefinitions(45543).getCertId();
        check(note > 0 && Native950ItemExamines.NOTE_TEXT.equals(ItemExaminesDataParser.getExamine(new Item(note, 5))), "a noted platebody reads the note text");
        check("150,000 x Coins.".equals(ItemExaminesDataParser.getExamine(new Item(995, 150000))), "a coin stack above 100,000 reads 'N x Coins.': "
                + ItemExaminesDataParser.getExamine(new Item(995, 150000)));
        check("Lovely money!".equals(ItemExaminesDataParser.getExamine(new Item(995, 100))), "a small coin stack reads the wiki's 'Lovely money!'");
        check(Native950ItemExamines.size() > 36000, "the table carries " + Native950ItemExamines.size() + " ids");
        System.out.println("PASS: examines by id - 45543/1127 'A rune platebody.', notes, stacks over 100,000, coins");
    }

    static void guidePrices() {
        check(Native950GuidePrices.size() == 7323, "7,323 guide prices");
        check(Native950GuidePrices.price(45543) == 31116L && Native950GuidePrices.limit(45543) == 100, "Rune platebody: 31,116 coins, limit 100");
        check(Native950GuidePrices.price(962) == 214_000_000_000L, "a price beyond 2^31 survives (Christmas cracker)");
        check(Native950GuidePrices.price(1127) == -1L && Native950GuidePrices.limit(1127) == -1, "a non-GE id has no price");
        check("22 September 2026 12:41:51 (UTC)".equals(Native950GuidePrices.stamp()), "stamp " + Native950GuidePrices.stamp());
        System.out.println("PASS: guide prices - 7,323 rows, " + Native950GuidePrices.stamp() + ", longs for rares, -1 for non-GE ids");
    }
}
