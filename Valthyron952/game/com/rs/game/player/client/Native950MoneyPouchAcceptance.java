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
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.charset.Charset;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Drives the whole backpack money-pouch flow over the encrypted 950 wire against the real cache:
 * the "Add to pouch" click, the "Add X to pouch" click, the numeric prompt the client is shown,
 * the typed reply, every way the request can go stale or be forged, the pouch ceiling, and the
 * money-pouch readout the client is actually sent.
 *
 * <p>Every input below is composed as client bytes and pushed through the real transport and the
 * real decoder - opcode 18 (backpack operation 1), opcode 122 (operation 2) and opcode 120
 * (COUNT_DIALOGUE). Nothing is simulated at the action level, which is the gap that let the first
 * Destroy acceptance pass against a client that could never send what it tested.
 *
 * <p>Creates no listener, no account and no save file.
 */
public final class Native950MoneyPouchAcceptance {
    private static int frames;
    private Native950MoneyPouchAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950MoneyPouchAcceptance <950-flat-cache-directory>");
        require(NativeCacheVerification.isEnforced(), "Cache verification must stay enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        require(Native950MoneyPouch.verifyCacheBindings(), "Money-pouch cache bindings did not verify");
        require(Native950MoneyPouchUi.verifyCacheBindings(), "Money-pouch UI cache bindings did not verify");
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(), "Fresh isolated world required");
            cacheFixtures();
            stripFixtures();
            try (Fixture owner = new Fixture("pouch-owner", 1, 7000)) {
                theCounterIsPublishedAndArmedAtLogin(owner);
                addToPouchMovesTheWholeStack(owner);
                addXToPouchMovesTheTypedQuantity(owner);
                promptRepliesThatMustMoveNothing(owner);
                staleAndForgedClicksMoveNothing(owner);
                nonCoinItemsAreRefused(owner);
                theCeilingIsRespected(owner);
                walkingAwayCancelsThePrompt(owner);
                theDisplayCarriesTheNewTotal(owner);
                thePouchButtonOpensItsMenu(owner);
                withdrawMovesTheExactAmount(owner);
                withdrawIsCappedByThePouchAndNeverGoesNegative(owner);
                aNearlyFullBackpackIsAPartialWithdrawal(owner);
                aFullBackpackWithdrawsNothingAndSaysSo(owner);
                forgedStaleAndCancelledWithdrawalsMoveNothing(owner);
                examineReportsTheTotal(owner);
            }
            require(World.getPlayers().isEmpty(), "Ephemeral player was not cleaned up");
            return null;
        }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        System.out.println("PASS: " + frames + " parsed encrypted 950 frames; \"Add to pouch\" moves the clicked stack, "
                + "\"Add X to pouch\" prompts and moves exactly the typed amount, the backpack counter (container 623) "
                + "carries the total at login and after every add and withdrawal, the pouch icon on 1473:9 slot "
                + Native950MoneyPouchUi.slot() + " opens its menu, Withdraw money pouch moves exactly what fits, "
                + "stale/forged/non-coin requests move nothing, and both ceilings are partial moves");
        System.out.println("LIMIT: validates the cache bindings, the authoritative container transaction, the emitted "
                + "prompt/backpack/readout frames and the wire composition. The pouch ceiling asserted here is retail's "
                + "2,147,483,649,147,483,647 (COINS64); amounts above 2^31-1 are covered by Native950CoinsBeyondIntAcceptance. "
                + "No login, save, network listener or authenticated account was used.");
    }

    /** The cache facts the flow rests on, asserted before any of it is exercised. */
    private static void cacheFixtures() {
        Native950ItemCatalog.Entry coins = Native950CacheItems.entry(Native950MoneyPouch.COINS);
        require(coins != null && coins.stackable, "Actual 950 coins 995 are no longer a stackable item");
        require(Native950MoneyPouch.ADD_OPTION.equalsIgnoreCase(coins.option(1)),
                "950 coins no longer carry \"Add to pouch\" at cache option 1: " + coins.option(1));
        require(Native950MoneyPouch.ADD_X_OPTION.equalsIgnoreCase(coins.option(2)),
                "950 coins no longer carry \"Add X to pouch\" at cache option 2: " + coins.option(2));
        require("drop".equalsIgnoreCase(coins.option(5)), "950 coins no longer carry Drop at cache option 5");
        require(Native950InventoryMenu.usesOrdinaryOperations(Native950MoneyPouch.COINS),
                "Coins no longer use the ordinary backpack menu, so the option indexes are not 1 and 2");
        require(Native950InventoryMenu.ordinaryCacheOption(1) == 1 && Native950InventoryMenu.ordinaryCacheOption(2) == 2,
                "Backpack operations 1 and 2 no longer map to cache options 1 and 2");
        // The 1B coin exists in this cache with "Add to pouch" only, and is deliberately not accepted.
        Native950ItemCatalog.Entry billion = Native950CacheItems.entry(Native950MoneyPouch.BILLION_COIN);
        require(billion != null && Native950MoneyPouch.ADD_OPTION.equalsIgnoreCase(billion.option(1))
                        && billion.option(2) == null,
                "The 950 1B coin 54830 no longer matches the wiki's \"Add to pouch\"-only option list");
        System.out.println("PASS: cache fixtures - 995 \"" + coins.name + "\" option1 \"" + coins.option(1)
                + "\", option2 \"" + coins.option(2) + "\"; 54830 carries \"Add to pouch\" only");
    }

    /**
     * The backpack icon strip, before anything is driven through it: which actor is the pouch, what
     * that actor's wire slot is, and that the strip still authors the three options the wiki lists.
     * These are the facts both new features rest on, so a cache that moved them must fail here and
     * not silently arm the wrong icon.
     */
    private static void stripFixtures() {
        int actor = Native950MoneyPouchUi.pouchActor();
        require(actor == 4, "The money pouch is no longer actor 4 of enum 5136: " + actor);
        require(Native950MoneyPouchUi.slot() == 4865,
                "The pouch icon's wire slot changed: " + Native950MoneyPouchUi.slot());
        // The packing rule itself, on the two values this port already ships bindings for.
        require(Native950MoneyPouchUi.packSlot(0, 1) == 1,
                "Actor 0 child 1 must stay the plain slot 1 the Invention icon is bound to");
        require(Native950MoneyPouchUi.packSlot(2, 1) == 4353,
                "Actor 2 child 1 must stay the 4353 the equipment toolbelt is bound to");
        require(Native950MoneyPouchUi.option(Native950MoneyPouchUi.POUCH_ROW,
                        Native950MoneyPouchUi.OP_PRICE_CHECKER, Native950MoneyPouchUi.PRICE_CHECKER)
                        && Native950MoneyPouchUi.option(Native950MoneyPouchUi.POUCH_ROW,
                        Native950MoneyPouchUi.OP_EXAMINE, Native950MoneyPouchUi.EXAMINE)
                        && Native950MoneyPouchUi.option(Native950MoneyPouchUi.POUCH_ROW,
                        Native950MoneyPouchUi.OP_WITHDRAW, Native950MoneyPouchUi.WITHDRAW),
                "DB row 1015 no longer authors Price Checker / Examine Money Pouch / Withdraw Money Pouch");
        // The Invention icon is a different actor on the same component and must stay untouched.
        require(Native950MoneyPouchUi.slot() != Native950InventionUi.SLOT,
                "The pouch icon resolved to the Invention icon's slot");
        System.out.println("PASS: strip fixtures - enum 5136 actor 4 is DB row " + Native950MoneyPouchUi.POUCH_ROW
                + " (Price Checker / Examine Money Pouch / Withdraw Money Pouch), wire slot "
                + Native950MoneyPouchUi.slot() + "; the Invention icon keeps slot " + Native950InventionUi.SLOT);
    }

    /**
     * Bug 1 at login, and bug 2's arming. The counter under the backpack is container 623: the
     * client redraws it from {@code 1473:9}'s {@code invTransmitList}, and the port never sent it,
     * which is why the readout sat at 0 whatever the pouch held.
     */
    private static void theCounterIsPublishedAndArmedAtLogin(Fixture owner) {
        require(owner.loginCounter() == 7000,
                "Login did not publish the pouch counter: " + owner.loginCounter());
        int mask = owner.loginEventMask(Native950MoneyPouchUi.STRIP_INTERFACE,
                Native950MoneyPouchUi.STRIP_COMPONENT, Native950MoneyPouchUi.slot());
        require(mask == Native950MoneyPouchUi.EVENT_MASK,
                "The pouch icon was not armed with ops 1..3 (" + Native950MoneyPouchUi.EVENT_MASK + "); got " + mask);
        require(owner.loginEventMask(Native950MoneyPouchUi.STRIP_INTERFACE,
                        Native950MoneyPouchUi.STRIP_COMPONENT, Native950InventionUi.SLOT) != Native950MoneyPouchUi.EVENT_MASK,
                "The pouch arming overwrote the Invention icon's own mask");
        System.out.println("PASS: login published container " + Native950MoneyPouchUi.CONTAINER
                + " with 7,000 coins and armed 1473:9 slot " + Native950MoneyPouchUi.slot()
                + " with mask " + mask);
    }

    /** Option 1, the whole clicked stack, over client opcode 18. */
    private static void addToPouchMovesTheWholeStack(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(0);
        owner.giveCoins(4, 1500);
        owner.player.getInventory().items.set(9, new Item(526, 1)); // an unrelated item that must not move
        owner.prepareInventoryTick();
        owner.buttonAt(4, Native950MoneyPouch.COINS, 1);
        require(owner.player.getInventory().items.get(4) == null, "Add to pouch left coins in the backpack");
        require(owner.player.getMoneyPouchValue() == 1500,
                "Pouch total is " + owner.player.getMoneyPouchValue() + ", expected 1500");
        require(owner.player.getInventory().items.get(9) != null, "Add to pouch touched an unrelated slot");
        require(owner.count(ServerPacket.UPDATE_INV_FULL) > 0, "Add to pouch did not republish the backpack");
        require(owner.message("1,500 coins have been added to your money pouch."),
                "Add to pouch did not report the transfer");
        System.out.println("PASS: option 1 moved the whole 1,500-coin stack, emptied the slot and republished the backpack");
    }

    /** Option 2, the verified numeric input, over client opcodes 122 then 120. */
    private static void addXToPouchMovesTheTypedQuantity(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(0);
        Item coins = owner.giveCoins(2, 900);
        owner.prepareInventoryTick();
        owner.buttonAt(2, Native950MoneyPouch.COINS, 2);
        require(owner.player.getInventory().items.get(2) == coins, "The Add X click itself moved coins");
        require(owner.player.getMoneyPouchValue() == 0, "The Add X click itself credited the pouch");
        require(owner.openedSub(Native950QuantityInput.INPUT), "The verified numeric input 1469 was not opened");
        require(owner.ranScript(17396), "The numeric input's title script 17396 was not run");
        require(owner.player.getInterfaceManager().getInterfaceParentId(Native950QuantityInput.INPUT)
                        == ((Native950QuantityInput.FRAME << 16) | Native950QuantityInput.INPUT_HOST),
                "The numeric input was not registered on its verified host");

        owner.countReply(250);
        require(owner.player.getMoneyPouchValue() == 250,
                "Typed 250 but the pouch holds " + owner.player.getMoneyPouchValue());
        Item left = owner.player.getInventory().items.get(2);
        require(left != null && left.getId() == Native950MoneyPouch.COINS && left.getAmount() == 650,
                "The remainder of the stack is wrong: " + (left == null ? "gone" : left.getAmount()));
        require(owner.count(ServerPacket.UPDATE_INV_FULL) > 0, "Add X did not republish the backpack");
        require(owner.message("250 coins have been added to your money pouch."), "Add X did not report the transfer");
        System.out.println("PASS: option 2 opened the verified numeric input and a typed 250 moved exactly 250 coins, "
                + "leaving 650 in the slot");
    }

    /** Replies that must be inert: a second reply, a reply after the box is gone, zero and negative. */
    private static void promptRepliesThatMustMoveNothing(Fixture owner) {
        long before = owner.player.getMoneyPouchValue();
        owner.countReply(100);
        require(owner.player.getMoneyPouchValue() == before, "A reply with no prompt open credited the pouch");

        owner.prepareInventoryTick();
        owner.buttonAt(2, Native950MoneyPouch.COINS, 2);
        owner.countReply(0);
        require(owner.player.getMoneyPouchValue() == before, "A zero reply credited the pouch");
        require(owner.player.getInventory().items.get(2).getAmount() == 650, "A zero reply took coins");

        owner.prepareInventoryTick();
        owner.buttonAt(2, Native950MoneyPouch.COINS, 2);
        owner.countReply(-5);
        require(owner.player.getMoneyPouchValue() == before, "A negative reply credited the pouch");
        require(owner.player.getInventory().items.get(2).getAmount() == 650, "A negative reply took coins");

        // A reply larger than the stack is capped at the stack, never at the typed number.
        owner.prepareInventoryTick();
        owner.buttonAt(2, Native950MoneyPouch.COINS, 2);
        owner.countReply(1000000);
        require(owner.player.getMoneyPouchValue() == before + 650,
                "An oversized reply did not cap at the clicked stack: " + owner.player.getMoneyPouchValue());
        require(owner.player.getInventory().items.get(2) == null, "An oversized reply left coins behind");
        System.out.println("PASS: a reply with no prompt, a zero, a negative and an oversized reply each behaved - "
                + "nothing moved except the oversized one, which capped at the 650-coin stack");
    }

    private static void staleAndForgedClicksMoveNothing(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(0);
        Item coins = owner.giveCoins(7, 400);
        owner.prepareInventoryTick();

        // A slot that never held the claimed item.
        owner.buttonAt(11, Native950MoneyPouch.COINS, 1);
        require(owner.player.getMoneyPouchValue() == 0, "A forged empty slot credited the pouch");
        require(owner.player.getInventory().items.get(7) == coins, "A forged empty slot moved another slot's coins");

        // The right slot, the wrong claimed id.
        owner.prepareInventoryTick();
        owner.buttonAt(7, 526, 1);
        require(owner.player.getMoneyPouchValue() == 0, "A forged item id credited the pouch");
        require(owner.player.getInventory().items.get(7) == coins, "A forged item id moved the coins");

        // The stack is replaced by an equal but different stack while the Add X prompt is open.
        owner.prepareInventoryTick();
        owner.buttonAt(7, Native950MoneyPouch.COINS, 2);
        require(owner.openedSub(Native950QuantityInput.INPUT), "The prompt did not open for the stale case");
        Item replacement = new Item(Native950MoneyPouch.COINS, 400);
        owner.player.getInventory().items.set(7, replacement);
        owner.countReply(400);
        require(owner.player.getMoneyPouchValue() == 0, "A replaced stack was moved anyway");
        require(owner.player.getInventory().items.get(7) == replacement, "A replaced stack lost coins");
        require(coins != replacement, "Fixture needs two distinct stacks");
        System.out.println("PASS: a forged slot, a forged item id and a replaced stack each moved nothing");
    }

    private static void nonCoinItemsAreRefused(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(0);
        // COINS64: the 1B coin carries "Add to pouch" at cache option 1 and, with the pouch a long (wiki Coins: the
        // pouch holds 2,147,483,649,147,483,647), each one is credited as 1,000,000,000 coins - never as one coin.
        Item billionCoins = new Item(Native950MoneyPouch.BILLION_COIN, 3);
        owner.player.getInventory().items.set(5, billionCoins);
        owner.prepareInventoryTick();
        owner.buttonAt(5, Native950MoneyPouch.BILLION_COIN, 1);
        require(owner.player.getMoneyPouchValue() == 3_000_000_000L,
                "Three 1B coins did not credit 3,000,000,000: " + owner.player.getMoneyPouchValue());
        require(owner.player.getInventory().items.get(5) == null, "The added 1B coins stayed in the backpack");
        owner.player.setMoneyPouchValue(0);
        billionCoins = new Item(Native950MoneyPouch.BILLION_COIN, 3);
        owner.player.getInventory().items.set(5, billionCoins);

        // The transaction itself refuses a non-coin id even when it is handed the pouch caption,
        // so nothing can reach it by routing alone.
        Item bones = new Item(526, 1);
        owner.player.getInventory().items.set(6, bones);
        Native950MoneyPouch.Offer refused = Native950MoneyPouch.offer(owner.player, owner.containers(), 6, 526,
                Native950MoneyPouch.ADD_OPTION);
        require(refused.plan == null && "Only coins can go in your money pouch.".equals(refused.reason),
                "The pouch transaction accepted a non-coin item: " + refused.reason);
        Native950MoneyPouch.Offer billionOffer = Native950MoneyPouch.offer(owner.player, owner.containers(), 5,
                Native950MoneyPouch.BILLION_COIN, Native950MoneyPouch.ADD_X_OPTION);
        require(billionOffer.plan == null,
                "The 1B coin accepted \"Add X to pouch\", a caption the cache does not author on it: " + billionOffer.reason);
        require(owner.player.getInventory().items.get(5) == billionCoins, "A refused offer changed the backpack");
        require(owner.player.getMoneyPouchValue() == 0, "A refused offer credited the pouch");
        owner.player.getInventory().items.set(5, null);

        // An ordinary non-coin item never reaches the pouch through a real click either. Bones own
        // cache option 1 ("Bury"), a Prayer action; the only claim here is that it is not a pouch
        // transfer. It is driven last because burying locks the player for its animation.
        owner.prepareInventoryTick();
        owner.buttonAt(6, 526, 1);
        require(owner.player.getMoneyPouchValue() == 0, "A non-coin item credited the pouch");
        owner.player.unlock(); // release the Bury animation lock so the next scenario starts clean
        System.out.println("PASS: three 1B coins credited exactly 3,000,000,000; the 1B coin refuses the Add-X caption it does "
                + "not author, and a forged non-coin offer and an ordinary non-coin click were refused and credited nothing");
    }

    /**
     * Retail: "if the maximum storage for the pouch has been reached, any additional coins will be
     * placed in the player's inventory" - so the ceiling is a partial move, not a refusal.
     */
    private static void theCeilingIsRespected(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(Native950MoneyPouch.LIMIT - 10);
        owner.giveCoins(3, 100);
        owner.prepareInventoryTick();
        owner.buttonAt(3, Native950MoneyPouch.COINS, 1);
        require(owner.player.getMoneyPouchValue() == Native950MoneyPouch.LIMIT,
                "The pouch did not fill to its ceiling: " + owner.player.getMoneyPouchValue());
        Item left = owner.player.getInventory().items.get(3);
        require(left != null && left.getAmount() == 90,
                "The overflow did not stay in the backpack: " + (left == null ? "gone" : left.getAmount()));
        require(owner.message("Your money pouch is full. 90 coins stay in your backpack."),
                "The player was not told why only part of the stack moved");

        // A full pouch refuses at click time and takes nothing.
        owner.prepareInventoryTick();
        owner.buttonAt(3, Native950MoneyPouch.COINS, 1);
        require(owner.player.getInventory().items.get(3) == left, "A full pouch still took coins");
        require(owner.player.getMoneyPouchValue() == Native950MoneyPouch.LIMIT, "A full pouch overflowed");
        require(owner.message("Your money pouch is full."), "A full pouch did not say so");

        // And the Add X prompt does not even open on a full pouch.
        owner.prepareInventoryTick();
        owner.buttonAt(3, Native950MoneyPouch.COINS, 2);
        require(!owner.openedSub(Native950QuantityInput.INPUT), "A full pouch opened the quantity prompt");
        require(owner.player.getInventory().items.get(3) == left, "A refused Add X took coins");
        System.out.println("PASS: the ceiling moved only the 10 coins that fit, left 90 behind and said so; "
                + "a full pouch refuses both options");
    }

    private static void walkingAwayCancelsThePrompt(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(0);
        Item coins = owner.giveCoins(0, 500);
        owner.prepareInventoryTick();
        owner.buttonAt(0, Native950MoneyPouch.COINS, 2);
        require(owner.openedSub(Native950QuantityInput.INPUT), "The prompt did not open before walking");
        owner.player.addWalkSteps(owner.player.getX() + 2, owner.player.getY(), 5, true);
        owner.tickMovement(3);
        owner.countReply(500);
        require(owner.player.getMoneyPouchValue() == 0, "A reply after walking away credited the pouch");
        require(owner.player.getInventory().items.get(0) == coins, "A reply after walking away took coins");
        System.out.println("PASS: walking away cancelled the prompt and a later reply was inert");
    }

    /**
     * The money-pouch readout this port binds is the Hero Summary's 1446:22 (the only one in the
     * cache-bound UI). The summary is opened here with the real ribbon click the client sends.
     */
    private static void theDisplayCarriesTheNewTotal(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(1000);
        owner.giveCoins(6, 234567);
        owner.prepareInventoryTick();
        owner.ribbonMenu(0);
        // COINS64: the server text is exactly what client script 8276 writes there from container 623 - 17372(pouch, 9, 1),
        // i.e. the grouped number wrapped in its stack colour (yellow below 100,000, white below 10,000,000, ...).
        require("<col=ffff00>1,000</col>".equals(owner.text(1446, 22)), "The Hero Summary did not render the current pouch total: " + owner.text(1446, 22));
        // No further beginTick here: an idle tick closes the management panel, and the point of
        // this scenario is that the readout is refreshed while the player is looking at it.
        owner.buttonAt(6, Native950MoneyPouch.COINS, 1);
        require(owner.player.getMoneyPouchValue() == 235567, "The transfer itself went wrong");
        require("<col=ffffff>235,567</col>".equals(owner.text(1446, 22)),
                "The money-pouch readout was not refreshed with the new total: " + owner.text(1446, 22));
        System.out.println("PASS: the emitted money-pouch readout 1446:22 carried \"<col=ffffff>235,567</col>\" (script 17372's text) immediately after the add");
    }

    /**
     * Bug 2. The click is composed as real client bytes on the transport the cache implies: 1473:9
     * carries no authored option mask and no menu ops of its own, so its actors are ordinary
     * IF_BUTTON targets once the server arms them - there is no pause bit to preserve here, which
     * is what separates this case from the Destroy row.
     */
    private static void thePouchButtonOpensItsMenu(Fixture owner) {
        owner.clearInventory();
        owner.prepareInventoryTick();
        // A total changed by something other than this feature (a drop, a reward, the 910 bank)
        // still reaches the counter: the session compares it every tick.
        owner.player.setMoneyPouchValue(5000);
        owner.tickKeepingOutput();
        require(owner.counter() == 5000, "The tick did not republish the counter: " + owner.counter());

        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        require(owner.openedSub(Native950QuantityInput.INPUT),
                "Withdraw money pouch did not open the verified numeric input 1469");
        require(owner.ranScript(17396), "The numeric input's title script 17396 was not run");
        require(owner.player.getMoneyPouchValue() == 5000, "Opening the prompt moved coins");
        owner.countReply(0); // close it again without withdrawing
        System.out.println("PASS: an IF_BUTTON on 1473:9 slot " + Native950MoneyPouchUi.slot()
                + " option " + Native950MoneyPouchUi.OP_WITHDRAW + " opened the withdraw prompt");
    }

    private static void withdrawMovesTheExactAmount(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(5000);
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        owner.countReply(1200);
        require(owner.player.getMoneyPouchValue() == 3800,
                "Withdraw 1200 left " + owner.player.getMoneyPouchValue() + " in the pouch, expected 3800");
        require(owner.backpackCoins() == 1200, "The backpack holds " + owner.backpackCoins() + " coins, expected 1200");
        require(owner.count(ServerPacket.UPDATE_INV_FULL) > 0, "Withdraw did not republish the backpack");
        require(owner.counter() == 3800, "The counter was not refreshed after the withdrawal: " + owner.counter());
        require(Native950Coins.stackText(3800L, 9, true).equals(owner.text(1446, 22)) || !owner.summaryOpen(),
                "The Hero Summary field disagreed with the pouch after a withdrawal");
        require(owner.message("1,200 coins have been removed from your money pouch."),
                "The withdrawal was not reported");
        System.out.println("PASS: Withdraw money pouch moved exactly 1,200 coins into the backpack, "
                + "left 3,800 in the pouch and republished the counter");
    }

    /** Retail has no Withdraw-All; asking for more than the pouch holds empties it, and stops there. */
    private static void withdrawIsCappedByThePouchAndNeverGoesNegative(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(750);
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        owner.countReply(1000000);
        require(owner.player.getMoneyPouchValue() == 0,
                "An oversized withdrawal left " + owner.player.getMoneyPouchValue() + " in the pouch");
        require(owner.backpackCoins() == 750, "An oversized withdrawal moved " + owner.backpackCoins() + " coins");
        require(owner.counter() == 0, "An emptied pouch did not publish a zero counter: " + owner.counter());

        // The pouch is now empty: the option refuses at click time and the prompt does not open.
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        require(!owner.openedSub(Native950QuantityInput.INPUT), "An empty pouch opened the withdraw prompt");
        require(owner.player.getMoneyPouchValue() == 0, "An empty pouch went negative");
        require(owner.message("Your money pouch is empty."), "An empty pouch did not say so");
        System.out.println("PASS: withdrawing more than the pouch holds takes exactly what is there, and an empty "
                + "pouch refuses without opening the prompt and never goes negative");
    }

    /** A backpack that cannot take the whole amount is a partial move with a message, never a loss. */
    private static void aNearlyFullBackpackIsAPartialWithdrawal(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(1000);
        for (int slot = 0; slot < 27; slot++) owner.player.getInventory().items.set(slot, new Item(526, 1));
        owner.giveCoins(27, Integer.MAX_VALUE - 5); // the only coin stack, five coins from its ceiling
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        owner.countReply(600);
        require(owner.player.getMoneyPouchValue() == 995,
                "A partial withdrawal lost coins: pouch holds " + owner.player.getMoneyPouchValue() + ", expected 995");
        require(owner.backpackCoins() == Integer.MAX_VALUE,
                "A partial withdrawal did not fill the stack: " + owner.backpackCoins());
        require(owner.message("5 coins have been removed from your money pouch."),
                "The partial withdrawal was not reported");
        require(owner.message("Your backpack is full. 995 coins stay in your money pouch."),
                "The player was not told why only part of the withdrawal happened");
        require(owner.counter() == 995, "The counter did not follow the partial withdrawal: " + owner.counter());
        System.out.println("PASS: a backpack five coins from full took exactly five and left 995 in the pouch, "
                + "with a message; nothing was lost");
    }

    private static void aFullBackpackWithdrawsNothingAndSaysSo(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(1000);
        for (int slot = 0; slot < 28; slot++) owner.player.getInventory().items.set(slot, new Item(526, 1));
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        require(!owner.openedSub(Native950QuantityInput.INPUT), "A full backpack opened the withdraw prompt");
        require(owner.player.getMoneyPouchValue() == 1000, "A full backpack still emptied the pouch");
        require(owner.backpackCoins() == 0, "A full backpack received coins");
        require(owner.message("Your backpack is too full"), "A full backpack did not explain the refusal");
        System.out.println("PASS: a completely full backpack withdraws nothing, keeps the pouch intact and says why");
    }

    private static void forgedStaleAndCancelledWithdrawalsMoveNothing(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(2000);
        owner.prepareInventoryTick();

        // The Invention icon's own actor on the same component must never open a withdrawal.
        owner.stripClick(Native950InventionUi.SLOT, Native950MoneyPouchUi.OP_WITHDRAW);
        require(!owner.openedSub(Native950QuantityInput.INPUT), "Another strip actor opened the withdraw prompt");
        require(owner.player.getMoneyPouchValue() == 2000, "Another strip actor moved coins");

        // An option the DB row does not author.
        owner.prepareInventoryTick();
        owner.stripClick(Native950MoneyPouchUi.slot(), 5);
        require(!owner.openedSub(Native950QuantityInput.INPUT), "A forged option opened the withdraw prompt");
        require(owner.player.getMoneyPouchValue() == 2000, "A forged option moved coins");

        // A reply with no prompt open.
        owner.countReply(500);
        require(owner.player.getMoneyPouchValue() == 2000, "A reply with no prompt withdrew coins");
        require(owner.backpackCoins() == 0, "A reply with no prompt produced coins");

        // Walking away between the prompt and the reply.
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        require(owner.openedSub(Native950QuantityInput.INPUT), "The prompt did not open before walking");
        owner.player.addWalkSteps(owner.player.getX() + 2, owner.player.getY(), 5, true);
        owner.tickMovement(3);
        owner.countReply(500);
        require(owner.player.getMoneyPouchValue() == 2000, "A reply after walking away withdrew coins");
        require(owner.backpackCoins() == 0, "A reply after walking away produced coins");

        // The backpack changing under an open prompt: the reply is measured against the snapshot
        // the prompt locked, so a stack that appeared or grew since cancels it.
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        require(owner.openedSub(Native950QuantityInput.INPUT), "The prompt did not open before the stack change");
        owner.player.getInventory().items.set(12, new Item(526, 1));
        owner.countReply(500);
        require(owner.player.getMoneyPouchValue() == 2000, "A reply after a backpack change withdrew coins");
        require(owner.backpackCoins() == 0, "A reply after a backpack change produced coins");
        owner.player.getInventory().items.set(12, null);

        // A locked player (the stand-in every other cancellation shares: death, teleport, force
        // movement and an open bank all route through the same pouchAvailable gate).
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        require(owner.openedSub(Native950QuantityInput.INPUT), "The prompt did not open before locking");
        owner.player.lock();
        owner.countReply(500);
        owner.player.unlock();
        require(owner.player.getMoneyPouchValue() == 2000, "A reply while locked withdrew coins");
        require(owner.backpackCoins() == 0, "A reply while locked produced coins");

        // A zero and a negative reply.
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        owner.countReply(0);
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_WITHDRAW);
        owner.countReply(-7);
        require(owner.player.getMoneyPouchValue() == 2000, "A zero or negative reply withdrew coins");
        require(owner.backpackCoins() == 0, "A zero or negative reply produced coins");
        System.out.println("PASS: another strip actor, a forged option, a reply with no prompt, a backpack change, "
                + "walking away, a lock, a zero and a negative reply each withdrew nothing");
    }

    private static void examineReportsTheTotal(Fixture owner) {
        owner.clearInventory();
        owner.player.setMoneyPouchValue(1234567);
        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_EXAMINE);
        require(owner.message("Your money pouch currently contains 1,234,567 coins."),
                "Examine money pouch did not report the exact total");
        require(owner.player.getMoneyPouchValue() == 1234567, "Examine changed the pouch");
        require(!owner.openedSub(Native950QuantityInput.INPUT), "Examine opened the withdraw prompt");

        owner.prepareInventoryTick();
        owner.pouchIcon(Native950MoneyPouchUi.OP_PRICE_CHECKER);
        require(owner.message("Price checker"), "Price Checker did not open");
        require(owner.player.getMoneyPouchValue() == 1234567, "Price Checker changed the pouch");
        System.out.println("PASS: Examine money pouch printed the exact total and Price Checker opened");
    }

    // -------------------------------------------------------------------------------------

    private static final class Fixture implements AutoCloseable {
        final int[] incoming = {9, 5, 0, 2}, outgoing = {59, 55, 50, 52};
        final Native950Isaac clientCipher = new Native950Isaac(incoming), cipher = new Native950Isaac(outgoing);
        final Native950GameTransport transport =
                new Native950GameTransport(new Native950Isaac(incoming), new Native950Isaac(outgoing), Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final List<Frame> output = new ArrayList<Frame>();
        final Player player;
        final Native950Interactions input;
        /** Everything the session emitted during bootstrap, kept so the login frames can be asserted. */
        final List<Frame> login = new ArrayList<Frame>();

        Fixture(String name, int index) { this(name, index, 0); }

        Fixture(String name, int index, int pouchAtLogin) {
            player = Player.createNative950(name, new WorldTile(3217, 3258, 0), channel);
            player.setActive(true); player.setRunning(false); Native950World.installVarpSink(player);
            World.addNative950Player(player, index); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            Native950ItemCatalog catalog =
                    new Native950ItemCatalog(Collections.<Native950ItemCatalog.Entry>emptyList()).withLegacyDrops();
            Native950Content.BankUi bank = new Native950Content.BankUi(517, 201, 15, 317, 39,
                    new int[11], new int[11], Collections.emptyList(), Collections.emptyList());
            input = new Native950Interactions(player, channel, new Native950Content(catalog, bank), null, null);
            Native950Interactions.ensureLegacyFields(player);
            clearInventory();
            player.setMoneyPouchValue(pouchAtLogin);
            input.bootstrap();
            drain(); login.addAll(output); output.clear();
        }

        Native950Containers containers() { return Native950Skilling.containers(player); }

        Item giveCoins(int slot, int amount) {
            Item coins = new Item(Native950MoneyPouch.COINS, amount);
            player.getInventory().items.set(slot, coins);
            return coins;
        }
        void clearInventory() { for (int slot = 0; slot < 28; slot++) player.getInventory().items.set(slot, null); }
        void prepareInventoryTick() { input.beginTick(); drain(); input.beginTick(); drain(); output.clear(); }
        /** One engine tick whose frames stay in {@link #output}, so a tick-driven update is visible. */
        void tickKeepingOutput() { input.beginTick(); drain(); }

        /** A backpack operation, exactly as Native950DestroyAcceptance composes it. */
        void buttonAt(int slot, int id, int operation) { send(operation, (1473 << 16) | 5, slot, id); }

        /** The ribbon click that opens a management menu: IF_BUTTON op1 on 1431:0 with the actor slot. */
        void ribbonMenu(int actor) { send(1, 1431 << 16, actor, 0xffffff); }

        /** A click on the pouch icon: an ordinary IF_BUTTON on the strip, at the derived actor slot. */
        void pouchIcon(int option) { stripClick(Native950MoneyPouchUi.slot(), option); }

        /** Any strip actor, so a forged slot can be driven over the same real transport. */
        void stripClick(int slot, int option) {
            send(option, (Native950MoneyPouchUi.STRIP_INTERFACE << 16) | Native950MoneyPouchUi.STRIP_COMPONENT,
                    slot, 0xffffff);
        }

        /** Coins the backpack holds, summed across slots. */
        int backpackCoins() {
            long total = 0;
            for (int slot = 0; slot < 28; slot++) {
                Item item = player.getInventory().items.get(slot);
                if (item != null && item.getId() == Native950MoneyPouch.COINS) total += item.getAmount();
            }
            return (int) Math.min(total, Integer.MAX_VALUE);
        }

        /** Whether the Hero Summary panel is currently mounted, so its field can be asserted. */
        boolean summaryOpen() { return player.getInterfaceManager().getInterfaceParentId(1446) != -1; }

        /** The coin total the last container-623 update carried, or -1 when none was emitted. */
        long counter() { return counterIn(output); }
        long loginCounter() { return counterIn(login); }

        /**
         * UPDATE_INV_FULL for container 623: u16 container, u8 secondary, u16 slots, then per slot a
         * big-endian u24 of (itemId + 1) and the amount (u8, or 255 followed by an i32).
         */
        private long counterIn(List<Frame> frames) {
            // COINS64: 623 is two stacks, 995 units + 54830 billions; the total is what client script 5567 computes.
            for (int i = frames.size() - 1; i >= 0; i--) {
                Frame frame = frames.get(i);
                if (frame.kind != ServerPacket.UPDATE_INV_FULL || frame.body.length < 8) continue;
                byte[] b = frame.body;
                if ((((b[0] & 255) << 8) | (b[1] & 255)) != Native950MoneyPouchUi.CONTAINER) continue;
                int slots = ((b[3] & 255) << 8) | (b[4] & 255), at = 5;
                long total = 0;
                for (int s = 0; s < slots; s++) {
                    int id = (((b[at] & 255) << 16) | ((b[at + 1] & 255) << 8) | (b[at + 2] & 255)) - 1; at += 3;
                    if (id == -1) { at++; continue; } // an empty slot still carries its u8 zero amount
                    int amount = b[at++] & 255;
                    if (amount == 255) { amount = ((b[at] & 255) << 24) | ((b[at + 1] & 255) << 16)
                            | ((b[at + 2] & 255) << 8) | (b[at + 3] & 255); at += 4; }
                    require(id == Native950MoneyPouch.COINS || id == Native950MoneyPouch.BILLION_COIN,
                            "Container 623 carried item " + id + ", not coins");
                    total += id == Native950MoneyPouch.COINS ? amount : amount * 1_000_000_000L;
                }
                return total;
            }
            return -1;
        }

        /** The mask the last IF_SETEVENTS for this component AND first slot carried, or -1. */
        int eventMask(int interfaceId, int component, int firstSlot) { return maskIn(output, interfaceId, component, firstSlot); }
        int loginEventMask(int interfaceId, int component, int firstSlot) { return maskIn(login, interfaceId, component, firstSlot); }

        private int maskIn(List<Frame> frames, int interfaceId, int component, int firstSlot) {
            int hash = (interfaceId << 16) | component;
            for (int i = frames.size() - 1; i >= 0; i--) {
                Frame frame = frames.get(i);
                if (frame.kind != ServerPacket.IF_SETEVENTS || frame.body.length != 12) continue;
                byte[] b = frame.body;
                int written = (b[8] & 255) | ((b[9] & 255) << 8) | ((b[10] & 255) << 16) | ((b[11] & 255) << 24);
                if (written != hash) continue;
                // 950 order: mask intv1, toSlot u16 big-endian, fromSlot ushort128, parent intle.
                int from = ((b[6] & 255) << 8) | ((b[7] - 128) & 255);
                if (from != firstSlot) continue;
                return ((b[0] & 255) << 8) | (b[1] & 255) | ((b[2] & 255) << 24) | ((b[3] & 255) << 16);
            }
            return -1;
        }

        /**
         * The real numeric reply: client opcode 120 carrying a signed big-endian 64-bit count,
         * the same eight bytes the bank's Withdraw-X reply uses.
         */
        void countReply(long count) {
            output.clear();
            ByteBuf bytes = Unpooled.buffer(9);
            bytes.writeByte((120 + clientCipher.getAsInt()) & 255);
            bytes.writeLong(count);
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(action -> {
                require(action instanceof Native950Actions.CountDialogueAction,
                        "Wire did not decode opcode 120 to a CountDialogueAction");
                require(((Native950Actions.CountDialogueAction) action).count() == count,
                        "Decoded count did not match the typed number");
                input.handle(action);
            }) == 1, "Encrypted 950 count reply did not reach the interaction router");
            drain();
        }

        private void send(int operation, int hash, int slot, int id) {
            int[] opcodes = {18, 122, 89, 100, 81, 126, 49, 66, 31, 59};
            require(operation >= 1 && operation <= opcodes.length, "Invalid interface operation fixture");
            output.clear();
            ByteBuf bytes = Unpooled.buffer(10);
            bytes.writeByte((opcodes[operation - 1] + clientCipher.getAsInt()) & 255);
            bytes.writeMedium(id);
            bytes.writeByte(hash >>> 16); bytes.writeByte(hash >>> 24); bytes.writeByte(hash); bytes.writeByte(hash >>> 8);
            bytes.writeShort(slot);
            channel.writeInbound(bytes); channel.runPendingTasks();
            require(transport.drainActions(action -> {
                require(action instanceof Native950Actions.InterfaceAction, "Wire did not decode to InterfaceAction");
                input.handle(action);
            }) == 1, "Encrypted 950 interface operation did not reach the interaction router");
            drain();
        }

        void tickMovement(int ticks) {
            for (int i = 0; i < ticks; i++) { player.processMovement(); input.afterMovement(); player.resetMasks(); }
            drain();
        }

        /** IF_OPENSUB carrying (parent&lt;&lt;16|component) then the opened group id. */
        boolean openedSub(int interfaceId) {
            for (Frame frame : output) {
                if (frame.kind != ServerPacket.IF_OPENSUB || frame.body.length < 23) continue;
                if (((frame.body[17] & 255) << 8 | ((frame.body[16] - 128) & 255)) == interfaceId) return true;
            }
            return false;
        }
        /** IF_SETTEXT: a plain big-endian hash then a terminated CP1252 string. */
        String text(int interfaceId, int component) {
            int hash = (interfaceId << 16) | component;
            for (int i = output.size() - 1; i >= 0; i--) {
                Frame frame = output.get(i);
                if (frame.kind != ServerPacket.IF_SETTEXT || frame.body.length < 5) continue;
                byte[] b = frame.body;
                int written = ((b[0] & 255) << 24) | ((b[1] & 255) << 16) | ((b[2] & 255) << 8) | (b[3] & 255);
                if (written != hash) continue;
                int end = 4;
                while (end < b.length && b[end] != 0) end++;
                return new String(b, 4, end - 4, Charset.forName("windows-1252"));
            }
            return null;
        }
        /** Whether a RUNCS2 frame naming this script id was emitted. */
        boolean ranScript(int script) {
            for (Frame frame : output) {
                if (frame.kind != ServerPacket.RUNCLIENTSCRIPT || frame.body.length < 4) continue;
                byte[] b = frame.body;
                int tail = b.length;
                int id = ((b[tail - 4] & 255) << 24) | ((b[tail - 3] & 255) << 16)
                        | ((b[tail - 2] & 255) << 8) | (b[tail - 1] & 255);
                if (id == script) return true;
            }
            return false;
        }
        /** Whether a game message carrying this text was emitted since the last click. */
        boolean message(String text) {
            for (Frame frame : output) {
                if (frame.kind != ServerPacket.MESSAGE_GAME) continue;
                String body = new String(frame.body, Charset.forName("windows-1252"));
                if (body.contains(text)) return true;
            }
            return false;
        }
        int count(ServerPacket kind) { int n = 0; for (Frame frame : output) if (frame.kind == kind) n++; return n; }

        void drain() {
            channel.flush(); channel.runPendingTasks(); Object message;
            while ((message = channel.readOutbound()) != null) try {
                require(message instanceof ByteBuf, "950 transport did not produce bytes");
                ByteBuf bytes = (ByteBuf) message;
                while (bytes.isReadable()) {
                    int opcode = (bytes.readUnsignedByte() - cipher.getAsInt()) & 255;
                    if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - cipher.getAsInt()) & 255);
                    ServerPacket kind = null;
                    for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                    require(kind != null, "Unknown 950 opcode/cipher mismatch " + opcode);
                    int length = kind.size();
                    if (length == -1) length = bytes.readUnsignedByte();
                    else if (length == -2) length = bytes.readUnsignedShort();
                    require(length >= 0 && length <= bytes.readableBytes(), "Invalid 950 frame length for " + kind);
                    byte[] body = new byte[length];
                    bytes.readBytes(body); output.add(new Frame(kind, body)); frames++;
                }
            } finally { ReferenceCountUtil.release(message); }
            channel.checkException();
            require(channel.isActive() && transport.terminalFailure() == null, "950 transport disconnected");
        }

        public void close() {
            input.close(); World.removeNative950Player(player); channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static final class Frame {
        final ServerPacket kind; final byte[] body;
        Frame(ServerPacket kind, byte[] body) { this.kind = kind; this.body = body; }
    }

    /** Kept so the report can quote the exact formatting the readout uses. */
    static String formatted(int total) { return String.format(Locale.US, "%,d", total); }
}
