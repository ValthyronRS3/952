package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * COINS64 acceptance: coins above 2,147,483,647 wherever the current RS3 wiki allows them, driven over the real
 * encrypted 950 wire against the live cache (2721), with disposable saves only.
 *
 * <p>Wiki rules asserted (runescape.wiki <i>Coins</i> "Maximum limits" and "Stacking", <i>Money pouch</i>,
 * <i>Update:Max Cash Update &amp; Community Hit List: First Strike</i>, <i>Trading</i>):
 * <ul>
 * <li>money pouch, Grand Exchange offers and the trade window: up to 2,147,483,649,147,483,647;</li>
 * <li>backpack and bank stacks: unchanged at 2,147,483,647;</li>
 * <li>at the pouch maximum any further coins stay in (or go to) the backpack - a partial move, never a loss;</li>
 * <li>stack colours yellow &lt; 100,000 &lt;= white &lt; 10,000,000 &lt;= green &lt; 10,000,000,000 &lt;= blue
 *     &lt; 10,000,000,000,000 &lt;= purple &lt; 10,000,000,000,000,000 &lt;= orange - drawn by the CLIENT (script 17373)
 *     from the long the server sends as two stacks (995 + 54830).</li>
 * </ul>
 */
public final class Native950CoinsBeyondIntAcceptance {
    private static int checks, inputs, frames;
    private static final long INT = Integer.MAX_VALUE, BILLION = 1_000_000_000L, MAX = Native950Coins.MAX;

    private Native950CoinsBeyondIntAcceptance() { }

    private static void require(boolean value, String why) { checks++; if (!value) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950CoinsBeyondIntAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must stay enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        require(Native950Coins.verifyCacheBindings(), "COINS64 cache bindings did not verify");
        require(Native950MoneyPouch.verifyCacheBindings() && Native950MoneyPouchUi.verifyCacheBindings(), "Pouch bindings did not verify");
        Native950Trade.verify();
        wikiValues();
        clientScripts();
        Path directory = Files.createTempDirectory("950-coins64-");
        Native950World.getInstance().execute(() -> { world(directory); return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        exchange(Files.createDirectory(directory.resolve("exchange")));
        System.out.println("PASS: COINS64 - " + checks + " checks, " + inputs + " encrypted inputs, " + frames
                + " framed outputs; pouch/GE/trade hold up to " + Native950Coins.MAX_TEXT + ", backpack and bank stay "
                + "2,147,483,647, the client is sent the two stacks (995 + 54830) its scripts sum and colour");
        System.out.println("Disposable profiles: " + directory);
    }

    // ---- 1. the wiki's numbers ----------------------------------------------------------------------------------------

    private static void wikiValues() {
        require(MAX == 2_147_483_649_147_483_647L && MAX == INT * BILLION + INT, "wiki maximum 2,147,483,649,147,483,647");
        long[] from = {1, 100_000L, 10_000_000L, 10_000_000_000L, 10_000_000_000_000L, 10_000_000_000_000_000L};
        int[] colour = {0xFFFF00, 0xFFFFFF, 0x1EFF00, 0x6698FF, 0xA335EE, 0xFF8000};
        for (int i = 0; i < from.length; i++) {
            require(Native950Coins.colour(from[i]) == colour[i], "tier " + i + " starts at " + from[i]);
            if (i > 0) require(Native950Coins.colour(from[i] - 1) == colour[i - 1], "tier " + (i - 1) + " ends below " + from[i]);
        }
        require(Native950Coins.stackLabel(15_900_000L).equals("<col=1EFF00>15M</col>"), "wiki: 15.9M is shown as 15M");
        require(Native950Coins.stackLabel(999_999_999_999_999_999L).equals("<col=FF8000>999Q</col>"), "wiki: 999Q example");
        System.out.println("PASS: wiki values - maximum " + Native950Coins.MAX_TEXT + ", six colour tiers from 1 / 100K / 10M / "
                + "10B / 10T / 10Q, labels rounded down");
    }

    /**
     * The client's own scripts, read from the live cache: 17373 compares the long against the five "From" bounds in
     * order and returns the tier colour below each; 5567 sums inv 623 as 54830 x 1e9 + 995; 17402 sums 626 + 90.
     */
    private static void clientScripts() {
        byte[] colours = script(17373);
        long[] bounds = {100_000L, 10_000_000L, 10_000_000_000L, 10_000_000_000_000L, 10_000_000_000_000_000L};
        int[] tiers = {0xFFFF00, 0xFFFFFF, 0x1EFF00, 0x6698FF, 0xA335EE, 0xFF8000};
        int at = 0;
        for (int i = 0; i < bounds.length; i++) {
            int bound = find(colours, longBytes(bounds[i]), at), tier = find(colours, intBytes(tiers[i]), bound);
            require(bound >= 0 && tier > bound, "script 17373 tests " + bounds[i] + " then returns " + Integer.toHexString(tiers[i]));
            at = tier;
        }
        require(find(colours, intBytes(tiers[5]), at) > at, "script 17373 falls through to orange");
        byte[] pouch = script(5567);
        int inv = find(pouch, intBytes(623), 0), billion = find(pouch, intBytes(54830), inv), coins = find(pouch, intBytes(995), billion);
        require(inv >= 0 && billion > inv && coins > billion && find(pouch, longBytes(BILLION), coins) > coins,
                "script 5567 reads inv 623's 54830 and 995 stacks and multiplies by 1e9");
        byte[] offer = script(17402);
        require(find(offer, intBytes(54830), 0) >= 0 && find(offer, intBytes(995), 0) >= 0 && find(offer, longBytes(BILLION), 0) >= 0,
                "script 17402 reads an offer's 54830 and 995 stacks");
        require(find(script(1544), longBytes(MAX), 0) >= 0, "client script 1544 carries the wiki maximum as a long constant");
        System.out.println("PASS: client scripts - 17373 colours by the wiki bounds, 5567/17402 sum 995 + 54830 x 1e9, "
                + "1544 holds " + Native950Coins.MAX_TEXT);
    }

    private static byte[] script(int id) {
        byte[] data = Cache.STORE.getIndexes()[12].getFile(id, 0);
        require(data != null, "cache script " + id);
        return data;
    }
    private static byte[] longBytes(long v) { byte[] b = new byte[8]; for (int i = 0; i < 8; i++) b[i] = (byte) (v >>> (56 - 8 * i)); return b; }
    private static byte[] intBytes(int v) { return new byte[] {(byte) (v >>> 24), (byte) (v >>> 16), (byte) (v >>> 8), (byte) v}; }
    private static int find(byte[] hay, byte[] needle, int from) {
        outer: for (int i = Math.max(0, from); i + needle.length <= hay.length; i++) {
            for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }

    // ---- 2. pouch, bank and trade on the real wire ---------------------------------------------------------------------

    private static void world(Path directory) throws Exception {
        require(World.getPlayers().isEmpty(), "Fresh isolated world required");
        Native950Frames encoder = Native950World.getInstance().frames();
        try (Fixture a = new Fixture("coins-a", 1, directory, encoder); Fixture b = new Fixture("coins-b", 2, directory, encoder)) {
            pouchCounterAtLogin(a);
            addAcrossTheIntBoundary(a);
            billionCoins(a);
            theCeilingIsAPartialMove(a);
            withdrawBeyondAnInt(a);
            depositPouchToBank(a);
            savedAndReloaded(a);
            List<Player> players = Arrays.asList(a.player, b.player);
            for (Fixture f : new Fixture[] {a, b})
                for (Native950Packets.Packet p : encoder.admit(f.player, new Native950World.SceneConfig(f.player.getX(), f.player.getY(), 0, f.player.getIndex(), 5, 0, 0, 0), players))
                    f.channel.write(p);
            frame(encoder, a, b);
            require(encoder.canInteract(a.player, b.player) && encoder.canInteract(b.player, a.player), "both players published");
            tradeBeyondAnInt(a, b);
            tradeRefusesAPouchThatCannotReceive(a, b);
            tradeCancelsWhenThePouchChanges(a, b);
            backpackCoinsTradeIntoThePouch(a, b);
        }
        require(World.getPlayers().isEmpty(), "Ephemeral players were not cleaned up");
    }

    private static void pouchCounterAtLogin(Fixture a) {
        require(a.loginCounter == 0, "an empty pouch at login is published as two empty slots");
        a.reset(0);
        a.player.setMoneyPouchValue(5_000_000_123L); // e.g. a quest reward: the tick observer republishes 623
        a.input.beginTick(); a.drain();
        long shown = a.lastCounter();
        require(shown == 5_000_000_123L, "container 623 carries 5,000,000,123 as 995 x 123 + 54830 x 5, got " + shown);
        require(a.lastStacks()[0] == 123 && a.lastStacks()[1] == 5, "the canonical split is 123 units + 5 billions");
        System.out.println("PASS: a 5,000,000,123 pouch is published as the two stacks client script 5567 sums");
    }

    private static void addAcrossTheIntBoundary(Fixture a) {
        a.reset(INT - 10);
        a.give(3, 995, 100);
        a.tick();
        a.click(1473, 5, 3, 995, 1); // backpack option 1 "Add to pouch"
        require(a.player.getMoneyPouchValue() == INT + 90, "the pouch crossed 2,147,483,647: " + a.player.getMoneyPouchValue());
        require(a.player.getInventory().items.get(3) == null, "all 100 coins left the backpack");
        require(a.lastCounter() == INT + 90, "the counter shows the long total: " + a.lastCounter());
        require(a.lastFigure() == 100L, "the +/- figure (script 20907) carries +100: " + a.lastFigure());
        require(a.message("100 coins have been added to your money pouch."), "the add was reported");
        System.out.println("PASS: Add to pouch at 2,147,483,637 + 100 moved all 100 (total 2,147,483,737), counter and +100 figure sent");
    }

    private static void billionCoins(Fixture a) {
        a.reset(1_000L);
        a.give(5, 54830, 3);
        a.tick();
        a.click(1473, 5, 5, 54830, 1);
        require(a.player.getMoneyPouchValue() == 3_000_001_000L, "three 1B coins are 3,000,000,000: " + a.player.getMoneyPouchValue());
        require(a.player.getInventory().items.get(5) == null, "the 1B coins left the backpack");
        require(a.lastCounter() == 3_000_001_000L, "counter after 1B coins");
        // The 1B coin authors only "Add to pouch" (wiki Coins options2), so option 2 is not a pouch action for it.
        a.give(6, 54830, 1);
        a.tick();
        a.click(1473, 5, 6, 54830, 2);
        require(a.player.getMoneyPouchValue() == 3_000_001_000L && a.player.getInventory().items.get(6) != null,
                "option 2 on the 1B coin moved nothing");
        System.out.println("PASS: three 1B coins (54830) added exactly 3,000,000,000; its missing Add-X moved nothing");
    }

    private static void theCeilingIsAPartialMove(Fixture a) {
        a.reset(MAX - 10);
        a.give(3, 995, 100);
        a.tick();
        a.click(1473, 5, 3, 995, 1);
        require(a.player.getMoneyPouchValue() == MAX, "the pouch filled to 2,147,483,649,147,483,647");
        Item left = a.player.getInventory().items.get(3);
        require(left != null && left.getAmount() == 90, "wiki: coins beyond the maximum stay in the backpack");
        require(a.message("Your money pouch is full. 90 coins stay in your backpack."), "the partial move was explained");
        require(a.lastCounter() == MAX && a.lastStacks()[0] == INT && a.lastStacks()[1] == INT, "the full pouch is two full int stacks");
        a.give(4, 54830, 1);
        a.tick();
        a.click(1473, 5, 4, 54830, 1);
        require(a.player.getMoneyPouchValue() == MAX && a.player.getInventory().items.get(4) != null, "a full pouch takes no 1B coin");
        System.out.println("PASS: at the wiki maximum the add is a partial move (10 in, 90 stay) and the counter is 2 x 2,147,483,647");
    }

    private static void withdrawBeyondAnInt(Fixture a) {
        a.reset(5_000_000_000L);
        a.tick();
        a.click(1473, 9, Native950MoneyPouchUi.slot(), -1, 3); // pouch icon, "Withdraw Money Pouch"
        require(a.promptOpened(), "Withdraw money pouch opened the numeric input");
        a.quantity(4_000_000_000L);
        require(a.amount(995) == INT, "one withdrawal moves at most one int stack into the backpack: " + a.amount(995));
        require(a.player.getMoneyPouchValue() == 5_000_000_000L - INT, "the pouch kept the rest: " + a.player.getMoneyPouchValue());
        require(a.message("Your backpack is full. " + Native950Coins.exact(5_000_000_000L - INT) + " coins stay in your money pouch."),
                "the backpack limit was explained");
        require(a.lastFigure() == -INT, "the figure shows -2,147,483,647");
        a.click(1473, 9, Native950MoneyPouchUi.slot(), -1, 2); // Examine Money Pouch
        require(a.message("Your money pouch currently contains 2,852,516,353 coins."), "Examine prints the exact long total");
        System.out.println("PASS: withdrawing 4,000,000,000 from 5,000,000,000 moved 2,147,483,647 (backpack int) and kept 2,852,516,353");
    }

    private static void depositPouchToBank(Fixture a) {
        a.reset(5_000_000_000L);
        a.player.getBank().bankTabs = new Item[][] {new Item[] {new Item(995, 100)}};
        String refusal = Native950BankExtras.depositPouch(a.player);
        require(refusal == null, "Deposit coin pouch refused: " + refusal);
        require(a.player.getBank().bankTabs[0][0].getAmount() == INT, "the bank coin stack stops at 2,147,483,647 (wiki)");
        require(a.player.getMoneyPouchValue() == 5_000_000_000L - (INT - 100), "the rest stays in the pouch");
        require(Native950BankExtras.depositPouch(a.player) != null && a.player.getMoneyPouchValue() == 5_000_000_000L - (INT - 100),
                "a full bank coin stack takes nothing more");
        a.player.getBank().bankTabs = new Item[][] {new Item[0]};
        System.out.println("PASS: Deposit coin pouch fills the bank stack to 2,147,483,647 and leaves the rest in the pouch");
    }

    private static void savedAndReloaded(Fixture a) throws Exception {
        for (long total : new long[] {INT + 1, 5_000_000_000L, MAX}) {
            a.reset(total);
            Native950Save saved = a.capture();
            a.store.save(saved);
            Native950Save loaded = a.store.load("coins-a");
            require(loaded.skillProgress().moneyPouch() == total, "saved pouch " + total + " reloaded as " + loaded.skillProgress().moneyPouch());
            a.player.setMoneyPouchValue(0);
            Native950PlayerBinder.restore(a.player, loaded);
            require(a.player.getMoneyPouchValue() == total, "restored pouch " + total);
        }
        System.out.println("PASS: pouches of 2,147,483,648 / 5,000,000,000 / the maximum survive the character store round trip");
    }

    private static void tradeBeyondAnInt(Fixture a, Fixture b) throws Exception {
        a.reset(5_000_000_000L); b.reset(INT);
        a.give(0, 995, 100);
        open(a, b);
        require(a.lastHidden(335, Native950Trade.POUCH_BUTTON) == 0, "the Add-from-pouch button is shown");
        a.click(335, Native950Trade.POUCH_BUTTON, -1, -1, 1);
        require(a.promptOpened(), "Add from pouch opened the numeric input");
        a.quantity(4_000_000_000L);
        long[] mine = a.offerShown(false), theirs = b.offerShown(true);
        require(mine[0] == 4_000_000_000L && theirs[0] == 4_000_000_000L,
                "both screens show a 4,000,000,000 coin offer (90 + 626), got " + mine[0] + " / " + theirs[0]);
        require(mine[1] == INT, "container 90 carries 2,147,483,647 of it; 626 the rest");
        a.click(336, 0, 0, 995, 1); // offer one backpack coin: merged into the same stack
        require(a.offerShown(false)[0] == 4_000_000_001L && b.offerShown(true)[0] == 4_000_000_001L, "backpack and pouch coins merge");
        a.click(335, 14, a.coinSlot(), 995, 5); // Remove-X on the merged stack
        a.quantity(1_000_000_001L);
        require(a.offerShown(false)[0] == 3_000_000_000L, "Remove-X takes pouch coins first: " + a.offerShown(false)[0]);
        require(a.offered(0) == 1, "the backpack coin is still offered");
        tick(a, b, 3); first(a, b);
        require(a.confirm() && b.confirm(), "both reach the confirmation screen");
        tick(a, b, 3);
        a.click(334, 44, -1, -1, 1); b.click(334, 44, -1, -1, 1); a.drain();
        require(!a.trade().isOpen() && !b.trade().isOpen(), "the trade closed");
        require(a.messageContains("Accepted trade."), "the trade completed rather than closing for another reason: " + a.messages());
        require(a.player.getMoneyPouchValue() == 5_000_000_000L - 2_999_999_999L, "giver's pouch: " + a.player.getMoneyPouchValue());
        require(a.amount(995) == 99, "giver's backpack gave one coin");
        require(b.player.getMoneyPouchValue() == INT + 3_000_000_000L, "receiver's pouch took all 3,000,000,000: " + b.player.getMoneyPouchValue());
        require(b.amount(995) == 0, "traded coins arrive in the pouch, not the backpack (wiki Trading / Money pouch)");
        require(a.store.load("coins-a").skillProgress().moneyPouch() == 5_000_000_000L - 2_999_999_999L
                && b.store.load("coins-b").skillProgress().moneyPouch() == INT + 3_000_000_000L, "both saved pouches match");
        require(amount(a.store.load("coins-a"), 995) == 99, "giver's saved backpack");
        System.out.println("PASS: a 3,000,000,000-coin trade (pouch + backpack) shows the long on both screens and commits "
                + "both pouches durably");
    }

    private static void tradeRefusesAPouchThatCannotReceive(Fixture a, Fixture b) throws Exception {
        a.reset(1_000_000L); b.reset(MAX - 10);
        open(a, b);
        a.click(335, Native950Trade.POUCH_BUTTON, -1, -1, 1);
        a.quantity(100);
        tick(a, b, 3); first(a, b);
        require(!a.confirm() && a.player.getMoneyPouchValue() == 1_000_000L && b.player.getMoneyPouchValue() == MAX - 10,
                "a receiver 10 coins from the maximum cannot be offered 100 pouch coins");
        require(a.message("coins-b's money pouch cannot receive those coins here.") || a.messageContains("money pouch cannot receive"),
                "the refusal was explained");
        a.input.walking(); tick(a, b, 1);
        System.out.println("PASS: pouch coins the receiver's pouch cannot hold are refused before either side changes");
    }

    private static void tradeCancelsWhenThePouchChanges(Fixture a, Fixture b) throws Exception {
        a.reset(10_000_000_000L); b.reset(0);
        open(a, b);
        a.click(335, Native950Trade.POUCH_BUTTON, -1, -1, 1);
        a.quantity(9_000_000_000L);
        a.player.setMoneyPouchValue(1_000L); // spent elsewhere while the offer stands
        tick(a, b, 1);
        require(!a.trade().isOpen() && !b.trade().isOpen(), "a changed pouch cancels the trade");
        require(a.player.getMoneyPouchValue() == 1_000L && b.player.getMoneyPouchValue() == 0, "nothing moved");
        System.out.println("PASS: a pouch that changes under a standing offer cancels the trade; nothing moves");
    }

    private static void backpackCoinsTradeIntoThePouch(Fixture a, Fixture b) throws Exception {
        a.reset(0); b.reset(INT);
        a.give(0, 995, 500);
        open(a, b);
        a.click(336, 0, 0, 995, 4);
        tick(a, b, 3); first(a, b); tick(a, b, 3);
        a.click(334, 44, -1, -1, 1); b.click(334, 44, -1, -1, 1); a.drain();
        require(!a.trade().isOpen(), "completed");
        require(b.player.getMoneyPouchValue() == INT + 500 && b.amount(995) == 0,
                "backpack coins received in a trade go to the pouch, past 2,147,483,647: " + b.player.getMoneyPouchValue());
        System.out.println("PASS: backpack coins received in trade land in a 2,147,483,647 pouch (now 2,147,483,647 + 500)");
    }

    // ---- 3. Grand Exchange ------------------------------------------------------------------------------------------

    private static void exchange(Path dir) throws Exception {
        Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.emptyList(), Native950CacheItems::entry);
        Native950GrandExchangeCatalog.verify();
        try (GeFixture buyer = new GeFixture("ge-longbuyer", new Native950SaveStore(dir), catalog)) {
            buyer.seed(10_000_000_000L);
            Native950GrandExchange.Result placed = Native950GrandExchange.submitBuy(buyer.p, 0, 1511, 3, 1_000_000_000L);
            require(placed.success, "a 3,000,000,000 buy offer funded from the pouch: " + placed.reason);
            require(buyer.p.getMoneyPouchValue() == 7_000_000_000L, "the pouch paid the whole long escrow: " + buyer.p.getMoneyPouchValue());
            require(buyer.store.load("ge-longbuyer").skillProgress().moneyPouch() == 7_000_000_000L, "the debited pouch is saved");
            Native950GrandExchange.Offer o = Native950GrandExchange.snapshot(buyer.p).get(0);
            require(o != null && o.buy && o.unitPrice == 1_000_000_000L && o.quantity == 3, "the offer exists");
            require(Native950GrandExchange.cancel(buyer.p, 0, o.id).success, "cancel");
            Native950GrandExchange.Result refund = Native950GrandExchange.collect(buyer.p, 0, o.id, false, true, false);
            require(refund.success && refund.movedCoins == 3_000_000_000L, "collect the whole refund at once: " + refund.movedCoins + " " + refund.reason);
            require(buyer.p.getMoneyPouchValue() == 10_000_000_000L, "the long refund went back into the pouch in one collection: " + buyer.p.getMoneyPouchValue());
            require(buyer.count995() == 0, "nothing spilled into the backpack");
        }
        System.out.println("PASS: GE - a 3,000,000,000 buy is funded from the pouch and its refund collects back in one step");
    }

    // ---- helpers -------------------------------------------------------------------------------------------------

    private static void frame(Native950Frames encoder, Fixture a, Fixture b) {
        List<Player> players = Arrays.asList(a.player, b.player); encoder.beginFrames(players);
        for (Fixture f : new Fixture[] {a, b}) {
            encoder.encode(new Native950Frames.Frame(f.player, f.channel, players, Collections.emptyList(), null, false, 5, f.player.getX(), f.player.getY(), 0));
            f.drain(); f.player.resetMasks();
        }
    }
    private static void tick(Fixture a, Fixture b, int n) { for (int i = 0; i < n; i++) { a.input.beginTick(); b.input.beginTick(); a.drain(); b.drain(); } }
    private static void open(Fixture a, Fixture b) {
        a.request(b.player.getIndex()); b.request(a.player.getIndex()); a.drain(); b.drain();
        require(a.trade().isOpen() && b.trade().isOpen(), "mutual requests open both trade screens");
    }
    private static void first(Fixture a, Fixture b) { a.click(335, 48, -1, -1, 1); b.click(335, 48, -1, -1, 1); }
    private static int amount(Native950Save save, int id) { int n = 0; for (int i = 0; i < 28; i++) if (save.inventoryIds()[i] == id) n += save.inventoryAmounts()[i]; return n; }
    private static Object field(Object owner, String name) {
        try { java.lang.reflect.Field f = owner.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(owner); }
        catch (Exception e) { throw new AssertionError(e); }
    }

    private static final class Frame {
        final Native950Protocol.ServerPacket kind; final byte[] body;
        Frame(Native950Protocol.ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    private static final class Fixture implements AutoCloseable, Native950TradePersistence.Endpoint {
        final Native950Isaac clientCipher = new Native950Isaac(new int[] {9, 5, 0, 2}), cipher = new Native950Isaac(new int[] {59, 55, 50, 52});
        final Native950GameTransport transport = new Native950GameTransport(new Native950Isaac(new int[] {9, 5, 0, 2}), new Native950Isaac(new int[] {59, 55, 50, 52}), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player player; final Native950Interactions input; final Native950SaveStore store;
        final List<Frame> output = new ArrayList<Frame>();
        boolean frozen, failed;
        long loginCounter;

        Fixture(String name, int index, Path directory, Native950Frames encoder) throws Exception {
            store = new Native950SaveStore(directory);
            player = Player.createNative950(name, new WorldTile(3217 + index, 3258, 0), channel);
            player.setActive(true); player.setRunning(true);
            Native950World.installVarpSink(player); World.addNative950Player(player, index); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion(); player.processMovement(); player.resetMasks();
            Native950ItemCatalog catalog = new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39, new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null); input.attachTrade(encoder);
            Native950Interactions.ensureLegacyFields(player);
            Native950TradePersistence.bind(player, this); input.bootstrap(); drain(); loginCounter = lastCounter(); output.clear();
            for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null);
        }
        Native950Trade trade() { return (Native950Trade) field(input, "trade"); }
        boolean confirm() { return player.getInterfaceManager().getInterfaceParentId(334) == (1477 << 16 | 736); }
        int offered(int slot) { Object deal = field(trade(), "deal"); if (deal == null) return 0; return ((int[]) field(deal, field(deal, "a") == trade() ? "qa" : "qb"))[slot]; }
        int coinSlot() { Object deal = field(trade(), "deal"); try { java.lang.reflect.Method m = deal.getClass().getDeclaredMethod("coinSlot", Native950Trade.class); m.setAccessible(true); return (Integer) m.invoke(deal, trade()); } catch (Exception e) { throw new AssertionError(e); } }
        void reset(long pouch) {
            input.walking(); player.resetWalkSteps(); player.resetMasks(); player.unlock();
            for (int i = 0; i < 28; i++) player.getInventory().items.set(i, null);
            player.setMoneyPouchValue(pouch); tick();
        }
        void give(int slot, int id, int amount) { player.getInventory().items.set(slot, new Item(id, amount)); }
        int amount(int id) { return player.getInventory().items.getNumberOf(id); }
        void tick() { input.beginTick(); drain(); input.beginTick(); drain(); output.clear(); }
        void request(int index) { ByteBuf p = Unpooled.buffer(4); p.writeByte((39 + clientCipher.getAsInt()) & 255); p.writeShortLE(index); p.writeByte(128); send(p); }
        void click(int face, int component, int slot, int item, int option) {
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59}; int hash = face << 16 | component;
            ByteBuf p = Unpooled.buffer(10); p.writeByte((opcodes[option - 1] + clientCipher.getAsInt()) & 255);
            p.writeMedium(item & 0xffffff); p.writeByte(hash >>> 16); p.writeByte(hash >>> 24); p.writeByte(hash); p.writeByte(hash >>> 8); p.writeShort(slot);
            send(p);
        }
        void quantity(long count) { ByteBuf p = Unpooled.buffer(9); p.writeByte((120 + clientCipher.getAsInt()) & 255); p.writeLong(count); send(p); }
        void send(ByteBuf bytes) {
            output.clear();
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(input::handle) == 1, "encrypted action reaches the router"); inputs++; drain();
        }
        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = (opcode - 128) << 8 | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    Native950Protocol.ServerPacket kind = null;
                    for (Native950Protocol.ServerPacket p : Native950Protocol.ServerPacket.values()) if (p.opcode() == opcode) { kind = p; break; }
                    require(kind != null, "known outgoing opcode " + opcode);
                    int size = kind.size(); if (size == -1) size = bytes.readUnsignedByte(); else if (size == -2) size = bytes.readUnsignedShort();
                    byte[] body = new byte[size]; bytes.readBytes(body); frames++;
                    output.add(new Frame(kind, body));
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException(); require(transport.terminalFailure() == null, "transport remains valid");
        }
        /** Sum of the last full update of {@code inv} (secondary or not): 995 units + 54830 billions. -1 when none. */
        long lastInventoryCoins(int inv, boolean secondary) {
            int[] s = lastInventory(inv, secondary);
            if (s == null) return -1;
            long total = 0;
            for (int i = 0; i < s.length; i += 2) total += s[i] == 995 ? s[i + 1] : s[i] == 54830 ? s[i + 1] * BILLION : 0;
            return total;
        }
        /** [id, amount, id, amount, ...] of the last UPDATE_INV_FULL for inv. */
        int[] lastInventory(int inv, boolean secondary) {
            for (int f = output.size() - 1; f >= 0; f--) {
                Frame frame = output.get(f);
                if (frame.kind != Native950Protocol.ServerPacket.UPDATE_INV_FULL) continue;
                byte[] b = frame.body;
                if ((((b[0] & 255) << 8) | (b[1] & 255)) != inv || (b[2] != 0) != secondary) continue;
                int slots = ((b[3] & 255) << 8) | (b[4] & 255), at = 5; int[] out = new int[slots * 2];
                for (int s = 0; s < slots; s++) {
                    out[s * 2] = (((b[at] & 255) << 16) | ((b[at + 1] & 255) << 8) | (b[at + 2] & 255)) - 1; at += 3;
                    int n = b[at++] & 255;
                    if (n == 255) { n = ((b[at] & 255) << 24) | ((b[at + 1] & 255) << 16) | ((b[at + 2] & 255) << 8) | (b[at + 3] & 255); at += 4; }
                    out[s * 2 + 1] = n;
                }
                return out;
            }
            return null;
        }
        long lastCounter() { return lastInventoryCoins(623, false); }
        int[] lastStacks() { int[] s = lastInventory(623, false); return new int[] {s[0] == 995 ? s[1] : 0, s[2] == 54830 ? s[3] : 0}; }
        /** {what client script 17402/17403 computes for the offer, container 90's 995 stack}. */
        long[] offerShown(boolean secondary) {
            drain(); // the partner's frames arrive while the OTHER fixture sends
            long in90 = 0, max90 = 0; int[] s = lastInventory(90, secondary);
            if (s != null) for (int i = 0; i < s.length; i += 2) if (s[i] == 995) { in90 += s[i + 1]; max90 = Math.max(max90, s[i + 1]); }
            long ext = lastInventoryCoins(626, secondary);
            return new long[] {in90 + Math.max(0, ext), max90};
        }
        /** The long delta of the last pouch +/- figure (script 20907), or Long.MIN_VALUE when none. */
        long lastFigure() {
            for (int f = output.size() - 1; f >= 0; f--) {
                Frame frame = output.get(f);
                if (frame.kind != Native950Protocol.ServerPacket.RUNCLIENTSCRIPT) continue;
                byte[] b = frame.body; int n = b.length;
                int id = ((b[n - 4] & 255) << 24) | ((b[n - 3] & 255) << 16) | ((b[n - 2] & 255) << 8) | (b[n - 1] & 255);
                if (id != Native950MoneyPouchUi.FIGURE_SCRIPT) continue;
                require(b[0] == 'l' && b[1] == 'i' && b[2] == 0, "script 20907 takes (long, int)");
                long delta = 0; for (int i = 7; i < 15; i++) delta = (delta << 8) | (b[i] & 255L);
                return delta;
            }
            return Long.MIN_VALUE;
        }
        /** The numeric prompt's title script 17396 was run (Native950QuantityInput / Native950Trade prompt recipe). */
        boolean promptOpened() {
            for (Frame f : output) if (f.kind == Native950Protocol.ServerPacket.RUNCLIENTSCRIPT) {
                byte[] b = f.body; int n = b.length;
                if ((((b[n - 4] & 255) << 24) | ((b[n - 3] & 255) << 16) | ((b[n - 2] & 255) << 8) | (b[n - 1] & 255)) == 17396) return true;
            }
            return false;
        }
        /** IF_SETHIDE 950 body: hash intv1 (b0 = hash>>>8, b1 = hash, b2 = hash>>>24, b3 = hash>>>16), b4 flag. */
        int lastHidden(int iface, int component) {
            int hash = iface << 16 | component;
            byte[] key = {(byte) (hash >>> 8), (byte) hash, (byte) (hash >>> 24), (byte) (hash >>> 16)};
            for (int f = output.size() - 1; f >= 0; f--) {
                Frame frame = output.get(f);
                if (frame.kind != Native950Protocol.ServerPacket.IF_SETHIDE || frame.body.length != 5) continue;
                if (Arrays.equals(Arrays.copyOf(frame.body, 4), key)) return frame.body[4];
            }
            return -1;
        }
        boolean message(String text) { return messageContains(text); }
        /** Every game message text in the current output, for failure reports. */
        String messages() {
            StringBuilder s = new StringBuilder();
            for (Frame f : output) if (f.kind == Native950Protocol.ServerPacket.MESSAGE_GAME) {
                int start = f.body.length; for (int i = 6; i < f.body.length; i++) if (f.body[i - 1] == 0 && f.body[i - 2] == 0) { start = i; break; }
                s.append('[').append(new String(f.body, Math.min(6, f.body.length), Math.max(0, f.body.length - 7), StandardCharsets.ISO_8859_1)).append(']');
            }
            return s.toString();
        }
        boolean messageContains(String text) {
            byte[] want = text.getBytes(StandardCharsets.ISO_8859_1);
            for (Frame f : output) if (f.kind == Native950Protocol.ServerPacket.MESSAGE_GAME && contains(f.body, want)) return true;
            return false;
        }
        public Player player() { return player; } public Native950SaveStore store() { return store; }
        public boolean ready() { return !failed && !frozen && player.isActive() && channel.isActive(); }
        public Native950Save capture() { Native950Save base = Native950Skilling.containers(player).saveSnapshot(player.getUsername(), player.getX(), player.getY(), player.getPlane()); return Native950PlayerBinder.capture(player, base, 0L); }
        public void freeze() { frozen = true; } public void committed(Native950Save save) { frozen = false; }
        public void failed(Throwable e) { failed = true; player.setActive(false); channel.close(); }
        public void close() { input.close(); Native950TradePersistence.unbind(player, this); Native950World.getInstance().frames().release(player); World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }

    private static boolean contains(byte[] hay, byte[] needle) { return find(hay, needle, 0) >= 0; }

    private static final class GeFixture implements AutoCloseable, Native950TradePersistence.Endpoint {
        final String name; final Player p; final Native950SaveStore store; final Native950Containers c;
        final EmbeddedChannel channel = new EmbeddedChannel(new Native950GameTransport(() -> 0, () -> 0, Thread.currentThread(), 64, 64));
        boolean frozen, closed;
        GeFixture(String name, Native950SaveStore store, Native950ItemCatalog catalog) throws Exception {
            this.name = name; this.store = store; p = Player.createNative950(name, new WorldTile(3164, 3485, 0), channel);
            c = new Native950Containers(p, catalog); p.setActive(true); Native950Skilling.attach(p, c); Native950TradePersistence.bind(p, this); checkpoint();
        }
        void seed(long pouch) throws Exception { p.getInventory().items.clear(); p.setMoneyPouchValue(pouch); checkpoint(); }
        long count995() { return p.getInventory().items.getNumberOf(995); }
        void checkpoint() throws java.io.IOException { store.save(capture()); }
        public Player player() { return p; } public Native950SaveStore store() { return store; }
        public boolean ready() { return !frozen && !closed && p.isActive() && channel.isActive(); }
        public Native950Save capture() { return Native950PlayerBinder.capture(p, c.saveSnapshot(name, p.getX(), p.getY(), p.getPlane()), System.currentTimeMillis()); }
        public void freeze() { frozen = true; } public void committed(Native950Save save) { frozen = false; }
        public void failed(Throwable failure) { p.setActive(false); channel.close(); }
        public void close() { if (closed) return; closed = true; Native950GrandExchange.onLogout(p); Native950TradePersistence.unbind(p, this); Native950Skilling.detach(p); p.setActive(false); channel.finishAndReleaseAll(); }
    }
}
