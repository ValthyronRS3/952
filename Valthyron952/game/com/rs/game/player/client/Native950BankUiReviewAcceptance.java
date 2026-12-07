package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * BIG8 bankui: the bank controls the 950 client exposes, driven through real encrypted input on the paired cache
 * (the {@link Native950BankAcceptance} fixture: chest, Bank.openBank, native recipe, containers).
 * Covers: menu ops 8/9 (Withdraw-Placeholder, Remove-Placeholder, Wear), the worn-equipment destination, the
 * backpack's Wear op, the worn view's Remove to bank / to inventory, Deposit coin pouch, automatic tab switching,
 * tab-bar child numbering (custom tab k = child k+1, Add tab = count+2), tab reorder / reset / vertical toggle,
 * Customise-tab icon, drags (backpack into the bank, insert between items), silent local panels, tag 100 round trip.
 */
public final class Native950BankUiReviewAcceptance {
    private static int checks;
    static final int LOGS = 1511, OAK = 1521, WILLOW = 1519, YEW = 1515, SWORD = 1277, SHIELD = 1171, COINS = 995,
            EMPTY = 48447, BONES = 526, TWO_HANDER = 1307;

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950BankUiReviewAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.cache.loaders.BodyDefinitions.init();
        Native950BankUi.verify();
        Native950World.getInstance().execute(() -> {
            try (Native950BankAcceptance.Fixture f = new Native950BankAcceptance.Fixture()) {
                menuOperations(f); wornDestination(f); backpackAndWornView(f); pouchAndToggles(f); tabs(f); drags(f); familiar(f); reverseDrags(f); useOnBank(f);
                Native950Interactions.State state = f.input.snapshot();
                require(state.handlerFailures == 0, "Handler failure: " + state.routerReport);
            }
            return null;
        }).get(120, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: bank UI review - " + checks + " checks: ops 8/9, worn destination, backpack Wear, worn view, coin pouch, "
                + "auto tab switching, tab numbering/reorder/reset/vertical/icon, backpack and insert drags, local panels, tag 100");
    }

    static void menuOperations(Native950BankAcceptance.Fixture f) {
        f.player.getBank().restoreNativePreferences(false, 1, 1);
        f.player.getBank().restoreNativePlaceholders(false);
        f.seed(0, new Item(LOGS, 10), new Item(OAK, 4), new Item(SWORD, 1));
        // Op 8 Withdraw-Placeholder with the toggle OFF: whole stack, a placeholder remains, toggle untouched.
        f.button(0, LOGS, 8);
        require(f.amount(LOGS) == 10, "Withdraw-Placeholder took the whole stack: " + f.amount(LOGS));
        f.bank(new int[]{LOGS, OAK, SWORD}, new int[]{0, 4, 1});
        require(!f.player.getBank().isLeavePlaceHolders(), "Withdraw-Placeholder changed the placeholder toggle");
        // Op 8 on a zero-count row is Remove-Placeholder; 14290 cleared the actor to 48447 first.
        f.nextTick(); f.button(0, EMPTY, 8);
        f.bank(new int[]{OAK, SWORD}, new int[]{4, 1});
        require(f.amount(LOGS) == 10, "Remove-Placeholder touched real items");
        // Op 9 Wear: the sword goes straight onto the weapon slot.
        f.nextTick(); f.button(1, SWORD, 9);
        require(f.player.getEquipment().getItems().get(3) != null && f.player.getEquipment().getItems().get(3).getId() == SWORD, "Wear did not equip the sword");
        f.bank(new int[]{OAK}, new int[]{4});
        require(f.amount(SWORD) == 0, "Wear used the backpack");
        // Wear a two-hander from the bank: the worn sword is displaced into the bank, not the backpack.
        f.nextTick();
        Item[] rows = f.player.getBank().bankTabs[0];
        f.player.getBank().bankTabs = new Item[][]{Arrays.copyOf(rows, rows.length + 1)};
        f.player.getBank().bankTabs[0][rows.length] = new Item(TWO_HANDER, 1);
        f.nextTick(); f.button(1, TWO_HANDER, 9);
        require(f.player.getEquipment().getItems().get(3) != null && f.player.getEquipment().getItems().get(3).getId() == TWO_HANDER, "Two-hander not worn");
        require(f.bankAmount(SWORD) == 1 && f.amount(SWORD) == 0, "Displaced sword did not go to the bank");
        f.nextTick(); f.button(f.bankSlot(OAK), OAK, 9);
        require(f.bankAmount(OAK) == 4 && f.emittedMessages().contains("cannot wear"), "Wear on logs was not refused: " + f.emittedMessages());
        pass("ops 8/9: Withdraw-Placeholder (toggle off), Remove-Placeholder, Wear, two-hander displacement to the bank, refusal");
    }

    static void wornDestination(Native950BankAcceptance.Fixture f) {
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().getItems().set(5, null);
        f.seed(0, new Item(SWORD, 1), new Item(LOGS, 5), new Item(SHIELD, 1));
        f.control(60);
        require(f.hasPacket(Native950Packets.varbitSmall(45139, 2)), "Worn destination not acknowledged");
        f.button(0, EMPTY, 1);
        require(f.player.getEquipment().getItems().get(3) != null && f.player.getEquipment().getItems().get(3).getId() == SWORD, "Worn destination did not equip");
        // Non-wearable items still go to the backpack.
        f.nextTick(); f.button(f.bankSlot(LOGS), LOGS, 2);
        require(f.amount(LOGS) == 1, "Non-wearable withdrawal with the worn view selected failed");
        // Op 9 in the worn view is Withdraw-1 to the backpack.
        f.nextTick(); f.button(f.bankSlot(SHIELD), EMPTY, 9);
        require(f.amount(SHIELD) == 1 && f.player.getEquipment().getItems().get(5) == null, "Worn-view op 9 was not Withdraw-1");
        f.control(56);
        require(f.hasPacket(Native950Packets.varbitSmall(45139, 0)), "Backpack destination not restored");
        f.nextTick(); f.button(f.bankSlot(LOGS), LOGS, 2);
        require(f.amount(LOGS) == 2, "Backpack destination withdrawal failed");
        f.control(64);
        require(f.hasPacket(Native950Packets.varbitSmall(45139, 0)) && f.emittedMessages().contains("beast of burden"), "Familiar destination not refused honestly");
        pass("worn destination 60 equips, 56 restores, 64 refused honestly, op 9 Withdraw-1 in worn view");
    }

    static void backpackAndWornView(Native950BankAcceptance.Fixture f) {
        f.player.getEquipment().getItems().set(3, null); f.player.getEquipment().getItems().set(5, null);
        f.seed(0, new Item(LOGS, 3));
        f.player.getInventory().items.set(0, new Item(SWORD, 1)); f.nextTick(); f.nextTick();
        f.button(15, 0, SWORD, 8);
        require(f.player.getEquipment().getItems().get(3) != null && f.player.getEquipment().getItems().get(3).getId() == SWORD && f.amount(SWORD) == 0,
                "Backpack op 8 did not wear the sword");
        // Worn view 517:28: Remove to bank (op 1) and Remove to inventory (op 7).
        f.nextTick(); f.button(28, 3, SWORD, 1);
        require(f.player.getEquipment().getItems().get(3) == null && f.bankAmount(SWORD) == 1, "Remove to bank failed");
        f.player.getEquipment().getItems().set(5, new Item(SHIELD, 1)); f.nextTick(); f.nextTick();
        f.button(28, 5, SHIELD, 7);
        require(f.player.getEquipment().getItems().get(5) == null && f.amount(SHIELD) == 1, "Remove to inventory failed");
        f.button(28, 5, SHIELD, 1);
        require(f.amount(SHIELD) == 1, "A stale worn claim moved something");
        pass("backpack op 8 Wear, worn view Remove to bank / Remove to inventory, stale claim refused");
    }

    static void pouchAndToggles(Native950BankAcceptance.Fixture f) {
        f.seed(0, new Item(COINS, 100), new Item(LOGS, 1));
        f.player.setMoneyPouchValue(5000);
        f.control(48);
        require(f.bankAmount(COINS) == 5100 && f.player.getMoneyPouchValue() == 0, "Deposit coin pouch: bank " + f.bankAmount(COINS) + " pouch " + f.player.getMoneyPouchValue());
        f.control(48);
        require(f.bankAmount(COINS) == 5100 && f.emittedMessages().toLowerCase().contains("empty"), "Empty pouch not reported");
        // Automatic tab switching toggle mirrors the client's 45911 and persists in tag 100.
        require(Native950BankTabs.autoSwitch(f.player), "Automatic switching defaults on");
        f.control(51);
        require(!Native950BankTabs.autoSwitch(f.player) && f.hasPacket(Native950Packets.varbitLarge(45911, 1)), "Auto switch toggle");
        require(Native950FeatureState.stored(f.player).get(Native950BankTabs.META_TAG) != null, "Tag 100 not written");
        f.seed(0, new Item(LOGS, 1));
        require(!Native950BankTabs.autoSwitch(f.player), "Reopen reset the auto switch preference");
        f.control(51);
        require(Native950BankTabs.autoSwitch(f.player), "Auto switch toggle back");
        // Local panels are silent.
        long rejected = f.input.snapshot().rejectedActions;
        for (int c : new int[]{149, 243, 228}) f.control(c);
        require(f.input.snapshot().rejectedActions == rejected && f.input.snapshot().bankOpen, "Local panels were rejected");
        // Deposit carried items is all-or-nothing when the backpack holds something unbankable (wiki, lamps).
        f.player.getInventory().items.set(0, new Item(LOGS, 1)); f.player.getInventory().items.set(1, new Item(2528, 1)); f.nextTick(); f.nextTick();
        int banked = f.bankAmount(LOGS);
        f.control(39);
        require(f.amount(LOGS) == 1 && f.bankAmount(LOGS) == banked && f.emittedMessages().contains("cannot be banked"), "Deposit carried items with a lamp was not refused");
        f.player.getInventory().items.set(1, null); f.nextTick(); f.nextTick();
        f.control(39);
        require(f.amount(LOGS) == 0 && f.bankAmount(LOGS) == banked + 1, "Deposit carried items without the lamp");
        pass("Deposit coin pouch (5,000 into an existing 100), empty pouch, auto-switch toggle + persistence, silent local panels, all-or-nothing Deposit carried items");
    }

    static void tabs(Native950BankAcceptance.Fixture f) {
        f.seed(0, new Item(LOGS, 10), new Item(OAK, 20), new Item(WILLOW, 30), new Item(YEW, 40), new Item(COINS, 1000));
        // No tabs: Add tab is child 2. Drag yew there -> custom tab 1 (client tab 2).
        drag(f, 201, f.bankSlot(YEW), WILLOW, 169, 2, -1);
        require(Native950BankTabs.tabOf(f.player, YEW) == 1 && f.player.getBank().bankTabs[0][0].getId() == YEW, "Add tab at child 2");
        require(f.hasPacket(Native950Packets.varbitLarge(45143, 1)), "Tab 1 size published");
        // One tab: Add tab is child 3; child 2 is tab 1.
        f.nextTick();
        drag(f, 201, f.bankSlot(OAK), LOGS, 169, 3, -1);
        require(Native950BankTabs.tabOf(f.player, OAK) == 2, "Add tab at child 3 makes tab 2");
        f.nextTick();
        drag(f, 201, f.bankSlot(WILLOW), LOGS, 169, 2, -1);
        require(Native950BankTabs.tabOf(f.player, WILLOW) == 1, "Drop on child 2 joins tab 1");
        f.button(169, 3, -1, 1);
        require(Native950BankTabs.viewing(f.player) == 2 && f.hasPacket(Native950Packets.varbitLarge(45141, 3)), "View tab 2 = child 3, varbit 3");
        // Automatic switching: depositing an item stored in tab 1 while viewing tab 2 switches the view.
        f.player.getInventory().items.set(0, new Item(YEW, 1)); f.nextTick(); f.nextTick();
        f.button(15, 0, -1, 7);
        require(Native950BankTabs.viewing(f.player) == 1, "Automatic tab switching did not follow the deposit");
        // Reorder: drag tab 2 (child 3) onto tab 1 (child 2).
        drag(f, 169, 3, -1, 169, 2, -1);
        require(Native950BankTabs.tabOf(f.player, OAK) == 1 && Native950BankTabs.tabOf(f.player, YEW) == 2, "Tab reorder");
        // Reset tab order: creation order puts the yew tab first again.
        f.button(165, -1, -1, 3);
        require(Native950BankTabs.tabOf(f.player, YEW) == 1 && Native950BankTabs.tabOf(f.player, OAK) == 2, "Reset tab order");
        // Toggle tab position.
        f.button(165, -1, -1, 2);
        require(Native950BankTabs.vertical(f.player) && f.hasPacket(Native950Packets.varbitLarge(45192, 1)), "Toggle tab position");
        f.button(165, -1, -1, 2);
        require(!Native950BankTabs.vertical(f.player), "Toggle tab position back");
        // Customise tab 2 (child 3, op 3) then pick icon choice 0.
        f.button(169, 3, -1, 3);
        int expected = Native950BankTabs.iconValue(0);
        System.out.println("icon choice 0 -> varbit value " + expected);
        f.button(225, 0, -1, 1);
        require(expected > 0 && Native950BankTabs.icon(f.player, 2) == expected && f.hasPacket(Native950Packets.varbitLarge(45194, expected)), "Icon choice " + expected);
        f.button(227, -1, -1, 1);
        require(Native950BankTabs.icon(f.player, 2) == 0, "Default icon");
        // Delete tab 1 (child 2, op 2): its items return to the main tab, tab 2 becomes tab 1.
        f.button(169, 2, -1, 2);
        require(Native950BankTabs.tabOf(f.player, YEW) == 0 && Native950BankTabs.tabOf(f.player, OAK) == 1, "Delete tab via child 2");
        // Round trip of both tags.
        Native950BankTabs.State back = Native950BankTabs.restore(Native950FeatureState.stored(f.player).get(Native950BankTabs.TAG));
        Native950BankTabs.restoreMeta(back, Native950FeatureState.stored(f.player).get(Native950BankTabs.META_TAG));
        require(back.tabOf.equals(Native950BankTabs.state(f.player).tabOf), "Tag 50 round trip");
        require(Arrays.equals(back.created, Native950BankTabs.state(f.player).created) || Native950FeatureState.stored(f.player).get(Native950BankTabs.META_TAG) == null, "Tag 100 round trip");
        pass("tab numbering (child k+1, Add tab count+2), view varbit, auto switching, reorder, reset, vertical, icon, delete, tags 50/100");
    }

    static void drags(Native950BankAcceptance.Fixture f) {
        Native950BankTabs.state(f.player).tabOf.clear(); Native950BankTabs.state(f.player).viewing = 0;
        f.player.getBank().restoreNativePlaceholders(false);f.player.getBank().restoreNativePreferences(false,1,0);
        f.seed(0, new Item(LOGS, 10), new Item(OAK, 20), new Item(WILLOW, 30));
        // Insert: drag willow into the gap before logs (517:217 child 0).
        drag(f, 201, 2, OAK, 217, 0, -1);
        f.bank(new int[]{WILLOW, LOGS, OAK}, new int[]{30, 10, 20});
        // Swap still works on items.
        f.nextTick(); f.nextTick();
        drag(f, 201, 0, OAK, 201, 2, WILLOW);
        f.bank(new int[]{OAK, LOGS, WILLOW}, new int[]{20, 10, 30});
        // 5786 exchanges the dragged slot with the bank row, after predicting both item actors.
        f.player.getInventory().items.set(0, new Item(YEW, 1)); f.player.getInventory().items.set(1, new Item(YEW, 1)); f.nextTick(); f.nextTick(); f.nextTick(); f.nextTick();
        drag(f, 15, 0, LOGS, 201, 1, LOGS);
        f.bank(new int[]{OAK, LOGS, YEW, WILLOW}, new int[]{20, 9, 1, 30});
        require(f.amount(YEW) == 1 && f.amount(LOGS) == 1, "Backpack exchange moved another source slot or failed to withdraw one unstackable target");
        f.nextTick(); f.nextTick();drag(f, 15, 0, LOGS, 201, 1, LOGS);
        require(f.amount(YEW) == 1 && f.amount(LOGS) == 1, "Replayed exchange changed completed containers");
        f.seed(0, new Item(OAK, 20), new Item(WILLOW, 30));
        f.player.getInventory().items.set(0, new Item(YEW, 1)); f.player.getInventory().items.set(1, new Item(YEW, 1)); f.nextTick(); f.nextTick();
        drag(f, 15, 0, -1, 201, 0, LOGS);
        require(f.amount(YEW) == 2 && f.bankAmount(YEW) == 0, "Stale drop target deposited a backpack item");
        drag(f, 15, 0, -1, 217, 1, -1);
        f.bank(new int[]{OAK, YEW, WILLOW}, new int[]{20, 1, 30});
        require(f.amount(YEW) == 1, "Gap drop must deposit only the dragged slot");
        f.nextTick(); f.nextTick();drag(f, 15, 1, -1, 169, 8, -1);
        require(f.amount(YEW) == 1 && Native950BankTabs.tabs(f.player) == 0, "Nonexistent tab accepted a backpack deposit");
        drag(f, 15, 1, -1, 169, 2, -1);
        require(f.amount(YEW) == 0 && Native950BankTabs.tabOf(f.player, YEW) == 1, "Backpack drop onto Add tab failed");
        f.player.getInventory().items.set(0, new Item(OAK, 1)); f.nextTick(); f.nextTick();
        drag(f, 15, 0, -1, 169, 2, -1);
        require(f.amount(OAK) == 0 && Native950BankTabs.tabOf(f.player, OAK) == 1, "Backpack drop onto existing tab failed");
        f.player.getInventory().items.set(0, new Item(YEW, 1)); f.nextTick(); f.nextTick();
        drag(f, 15, 0, -1, 165, -1, -1);
        require(f.amount(YEW) == 0 && Native950BankTabs.tabOf(f.player, YEW) == 0, "Backpack drop onto All tab failed");
        Native950BankTabs.state(f.player).tabOf.clear(); Native950BankTabs.state(f.player).viewing = 0;
        f.seed(0, new Item(OAK, 20), new Item(WILLOW, 30));
        f.player.getInventory().items.set(0, new Item(1512, 4)); f.nextTick(); f.nextTick();
        drag(f, 15, 0, -1, 217, 1, -1);
        f.bank(new int[]{OAK, LOGS, WILLOW}, new int[]{20, 4, 30});
        f.seed(0, new Item(OAK, 20), new Item(LOGS, 0), new Item(WILLOW, 30));
        f.player.getInventory().items.set(0, new Item(LOGS, 1)); f.nextTick(); f.nextTick();
        drag(f, 15, 0, -1, 217, 0, -1);
        f.bank(new int[]{OAK, LOGS, WILLOW}, new int[]{20, 1, 30});
        f.player.getInventory().items.set(0, new Item(OAK, 1));
        f.player.getInventory().items.set(1, new Item(YEW, 1)); f.nextTick(); f.nextTick();
        drag(f, 15, 0, YEW, 15, 1, OAK);
        require(f.player.getInventory().getItem(0).getId() == YEW && f.player.getInventory().getItem(1).getId() == OAK,
                "Native backpack drag did not swap predicted actors");
        f.nextTick(); f.nextTick(); drag(f, 15, 0, YEW, 15, 1, OAK);
        require(f.player.getInventory().getItem(0).getId() == YEW && f.player.getInventory().getItem(1).getId() == OAK,
                "Replaying the native backpack drag reversed the completed swap");
        pass("insert/swap and backpack deposits: exact position, notes, preserved stacks/placeholders, stale targets, Add/existing/All tabs");
    }

    static void familiar(Native950BankAcceptance.Fixture f) {
        Native950BankTabs.state(f.player).tabOf.clear(); Native950BankTabs.state(f.player).viewing = 0;
        f.player.getBank().restoreNativePlaceholders(false);
        f.seed(0, new Item(LOGS, 10), new Item(OAK, 5));
        f.control(64);
        require(f.emittedMessages().contains("beast of burden"), "No familiar: destination refused");
        Native950Familiars.Profile yak = Native950Familiars.profile(12093);
        f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.SUMMONING, com.rs.game.player.Skills.getXPForLevel(com.rs.game.player.Skills.SUMMONING, 99));
        f.player.getSkills().setLevelWithoutRefresh(com.rs.game.player.Skills.SUMMONING, 99);
        f.player.getInventory().items.set(0, new Item(yak.pouchId, 1));
        require(Native950Familiars.summon(f.player, 0, yak) == null, "Pack yak summon");
        f.nextTick(); f.nextTick();
        f.control(64);
        require(f.hasPacket(Native950Packets.varbitSmall(45139, 1)), "Familiar destination acknowledged");
        f.button(f.bankSlot(LOGS), LOGS, 2);
        require(Native950FamiliarStorage.used(f.player) == 1 && f.bankAmount(LOGS) == 9, "Withdraw-1 to the familiar");
        f.nextTick(); f.button(f.bankSlot(LOGS), EMPTY, 7);
        require(Native950FamiliarStorage.used(f.player) == 10 && f.bankAmount(LOGS) == 0 && f.amount(LOGS) == 0, "Withdraw-All to the familiar");
        require(f.hasContainer(530), "Container 530 published");
        f.nextTick(); f.button(35, 0, LOGS, 4);
        require(Native950FamiliarStorage.used(f.player) == 0 && f.bankAmount(LOGS) == 10, "Deposit-10 from the beast of burden grid");
        f.nextTick(); f.button(f.bankSlot(OAK), OAK, 3);
        require(Native950FamiliarStorage.used(f.player) == 5, "Withdraw-5 oak to the familiar");
        f.control(45);
        require(Native950FamiliarStorage.used(f.player) == 0 && f.bankAmount(OAK) == 5, "Deposit familiar items");
        f.control(56);
        Native950Familiars.dismiss(f.player, Native950Familiars.activeNpc(f.player));
        pass("beast of burden: destination 64 (refused without a familiar), Withdraw-1/All to the yak, container 530, Deposit-10 from 517:35, Deposit familiar items");
    }

    /** Bank-source drag actors after 8917 -> 3714 -> 3968 predicts the cross-container transfer. */
    static void reverseDrags(Native950BankAcceptance.Fixture f) {
        Native950BankTabs.state(f.player).tabOf.clear();Native950BankTabs.state(f.player).viewing=0;
        f.player.getBank().restoreNativePreferences(false,1,1);f.player.getBank().restoreNativePlaceholders(false);
        f.seed(0,new Item(LOGS,3),new Item(OAK,5));
        drag(f,201,0,LOGS,15,5,LOGS);
        require(f.bankAmount(LOGS)==2&&f.player.getInventory().getItem(5).getId()==LOGS,
                "Bank drag did not withdraw one unstackable into the requested empty backpack slot");
        f.nextTick();drag(f,201,0,LOGS,15,0,LOGS);
        require(f.bankAmount(LOGS)==1&&f.player.getInventory().getItem(0).getId()==LOGS,"Second partial bank drag failed");
        f.nextTick();drag(f,201,0,EMPTY,15,7,LOGS);
        require(f.bankAmount(LOGS)==0&&f.player.getInventory().getItem(7).getId()==LOGS,"Last-item bank drag did not accept the empty source actor");
        f.nextTick();long transactions=f.input.snapshot().transactions;
        drag(f,201,0,999,15,8,OAK);
        require(f.bankAmount(OAK)==5&&f.amount(OAK)==0&&f.input.snapshot().transactions==transactions,
                "Stale bank-source drag moved an item");

        f.player.getBank().restoreNativePlaceholders(true);f.seed(0,new Item(LOGS,1));
        drag(f,201,0,LOGS,15,4,LOGS);
        require(f.player.getBank().bankTabs[0].length==1&&f.bankAmount(LOGS)==0&&f.amount(LOGS)==1,
                "Bank-source drag did not preserve its placeholder");
        f.player.getBank().restoreNativePlaceholders(false);f.player.getBank().restoreNativePreferences(true,1,1);
        f.seed(0,new Item(LOGS,4),new Item(OAK,1));
        drag(f,201,0,EMPTY,15,6,1512);
        require(f.bankAmount(LOGS)==0&&f.player.getInventory().getItem(6).getId()==1512&&f.amount(1512)==4,
                "Noted bank-source drag did not withdraw the whole stack at its destination");

        f.player.getBank().restoreNativePreferences(false,1,1);f.seed(0,new Item(COINS,40),new Item(OAK,2));
        f.player.getInventory().items.set(0,new Item(COINS,5));f.player.getInventory().items.set(6,new Item(LOGS,1));f.nextTick();f.nextTick();
        drag(f,201,0,EMPTY,15,6,LOGS);
        require(f.bankAmount(COINS)==0&&f.amount(COINS)==45&&f.player.getInventory().getItem(6).getId()==LOGS,
                "Stackable bank drag should merge into its existing backpack stack without exchanging the hovered item");

        f.seed(0,new Item(LOGS,1));f.player.getInventory().items.set(4,new Item(OAK,1));f.nextTick();f.nextTick();
        drag(f,201,0,OAK,15,4,LOGS);
        require(f.bankAmount(LOGS)==0&&f.bankAmount(OAK)==1&&f.amount(OAK)==0&&f.player.getInventory().getItem(4).getId()==LOGS,
                "Bank-source drag onto an occupied backpack slot did not exchange its items");
        transactions=f.input.snapshot().transactions;drag(f,201,0,OAK,15,4,LOGS);
        require(f.input.snapshot().transactions==transactions&&f.bankAmount(OAK)==1&&f.amount(LOGS)==1,
                "Repeated bank-source exchange reversed its transfer");

        for(int slot=0;slot<Native950Containers.EQUIPMENT_SIZE;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.seed(0,new Item(SWORD,1),new Item(LOGS,5));
        drag(f,201,0,EMPTY,28,3,SWORD);
        require(f.bankAmount(SWORD)==0&&f.player.getEquipment().getItems().get(3)!=null
                &&f.player.getEquipment().getItems().get(3).getId()==SWORD,"Bank drag onto worn equipment did not equip the sword");
        f.seed(0,new Item(TWO_HANDER,1),new Item(LOGS,2));
        drag(f,201,0,SWORD,60,-1,-1);
        require(f.bankAmount(TWO_HANDER)==0&&f.bankAmount(SWORD)==1&&f.player.getEquipment().getItems().get(3).getId()==TWO_HANDER,
                "Bank drag onto the worn panel did not bank displaced equipment");

        // Modified equipment keeps all instance data on the worn item; its bank placeholder is ordinary.
        for(int slot=0;slot<Native950Containers.EQUIPMENT_SIZE;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.ATTACK,200000000);
        f.player.getSkills().setLevelWithoutRefresh(com.rs.game.player.Skills.ATTACK,99);
        Item augmented=new Item(36621,1,false,73);
        com.rs.game.player.actions.invention.InventionData invention=new com.rs.game.player.actions.invention.InventionData(123);
        invention.setOriginalItemId(4151);augmented.setInventionData(invention);
        Native950ItemState augmentedState=Native950ItemState.capture(augmented);
        f.player.getBank().restoreNativePlaceholders(true);f.seed(0,augmented);
        drag(f,201,0,36621,28,3,36621);
        require(f.player.getEquipment().getItems().get(3)==augmented
                &&augmentedState.equals(Native950ItemState.capture(f.player.getEquipment().getItems().get(3))),
                "Augmented worn drag changed its instance or charges");
        Item[] modifiedRows=f.player.getBank().bankTabs[0];
        require(modifiedRows.length==1&&modifiedRows[0].getId()==36621&&modifiedRows[0].getAmount()==0
                &&Native950ItemState.capture(modifiedRows[0]).isEmpty(),"Augmented worn drag lost or copied metadata into its placeholder");
        f.player.getBank().restoreNativePlaceholders(false);

        f.seed(0,new Item(LOGS,2),new Item(OAK,5));
        transactions=f.input.snapshot().transactions;drag(f,201,0,LOGS,35,0,-1);
        require(f.bankAmount(LOGS)==2&&f.input.snapshot().transactions==transactions,"Bank drag without a familiar moved items");
        Native950Familiars.Profile yak=Native950Familiars.profile(12093);
        f.player.getInventory().items.set(0,new Item(yak.pouchId,1));
        require(Native950Familiars.summon(f.player,0,yak)==null,"Pack yak summon for bank drags");
        f.nextTick();f.nextTick();
        drag(f,201,0,LOGS,35,0,LOGS);
        require(f.bankAmount(LOGS)==1&&Native950FamiliarStorage.used(f.player)==1&&f.hasContainer(530),
                "Bank drag did not withdraw into and refresh the familiar");
        f.nextTick();drag(f,201,0,EMPTY,35,1,LOGS);
        require(f.bankAmount(LOGS)==0&&Native950FamiliarStorage.used(f.player)==2,"Last-item drag into the familiar failed");
        f.seed(0,new Item(OAK,1));
        drag(f,201,0,LOGS,35,0,OAK);
        require(f.bankAmount(OAK)==0&&f.bankAmount(LOGS)==1&&Native950FamiliarStorage.used(f.player)==2
                &&Native950FamiliarStorage.live(f.player).get(0).getId()==OAK&&f.hasContainer(530),
                "Bank-source drag did not exchange and refresh an occupied familiar slot");

        // A controller can mutate an existing Item object without replacing its list entry.
        // Rechecking only object identity would overwrite that change during the staged exchange.
        f.seed(0,new Item(YEW,2));
        final Item heldBefore=Native950FamiliarStorage.live(f.player).get(0);
        final boolean[] callback={false};
        f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){
            public void start() { }
            @Override public boolean canAddInventoryItem(int id,int amount) {
                callback[0]=true;heldBefore.setAmount(heldBefore.getAmount()+1);return true;
            }
        });
        transactions=f.input.snapshot().transactions;
        try {
            drag(f,201,0,YEW,35,0,YEW);
            require(callback[0]&&f.input.snapshot().transactions==transactions&&f.bankAmount(YEW)==2&&f.bankAmount(OAK)==0,
                    "Familiar controller mutation committed a stale bank exchange");
            require(Native950FamiliarStorage.live(f.player).get(0)==heldBefore&&heldBefore.getId()==OAK&&heldBefore.getAmount()==2,
                    "Rejected familiar drag overwrote the controller's item mutation");
        } finally {
            f.player.getControlerManager().removeControlerWithoutCheck();
        }
        Native950Familiars.dismiss(f.player,Native950Familiars.activeNpc(f.player));
        pass("bank-source drags: exact backpack slots, notes/stacks/placeholders, occupied exchange, stale/replayed packets, worn equipment and familiar");
    }

    static void useOnBank(Native950BankAcceptance.Fixture f) {
        f.seed(0, new Item(OAK, 1));
        f.closeModal();
        require(!f.input.snapshot().bankOpen, "Bank closed for the item-on-object test");
        require(Native950BankExtras.depositTarget(f.chest), "Bank chest is a deposit target");
        f.player.getInventory().items.set(0, new Item(LOGS, 1)); f.player.getInventory().items.set(1, new Item(LOGS, 1));
        f.player.getInventory().items.set(2, new Item(YEW, 1));
        f.nextTick(); f.nextTick();
        itemOnObject(f, 2, YEW);
        for (int i = 0; i < 6 && f.amount(YEW) > 0; i++) f.nextTick();
        require(f.amount(YEW) == 0 && f.bankAmount(YEW) == 1, "Used yew logs on the bank chest: backpack " + f.amount(YEW));
        f.nextTick();
        itemOnObject(f, 0, LOGS);
        for (int i = 0; i < 6 && !Native950BankHooks.inputActive(f.player); i++) f.nextTick();
        require(Native950BankHooks.inputActive(f.player), "Used logs (two copies) on the bank chest asked for the amount"); // BIG8P2: the wiki's prompt
        f.count(2);
        require(f.amount(LOGS) == 0 && f.bankAmount(LOGS) == 2, "Used logs on the bank chest deposited the prompted amount");
        pass("use an item on a bank chest deposits it (one alone, several = the prompted amount)");
    }
    static void itemOnObject(Native950BankAcceptance.Fixture f, int slot, int item) {
        int hash = (1473 << 16) | 5, x = f.chest.getX(), y = f.chest.getY(), object = f.chest.getId();
        ByteBuf b = Unpooled.buffer(19);
        b.writeByte((90 + f.clientCipher.getAsInt()) & 255);
        b.writeByte(0);
        b.writeByte(x >> 8); b.writeByte((x & 255) + 128);
        b.writeByte(slot >> 8); b.writeByte(slot);
        b.writeByte((y & 255) + 128); b.writeByte(y >> 8);
        b.writeByte(item); b.writeByte(item >> 8); b.writeByte(item >> 16);
        b.writeByte(object); b.writeByte(object >> 8); b.writeByte(object >> 16); b.writeByte(object >> 24);
        b.writeByte(hash >> 8); b.writeByte(hash); b.writeByte(hash >> 24); b.writeByte(hash >> 16);
        f.output.clear(); f.send(b);
    }

    static void drag(Native950BankAcceptance.Fixture f, int fromComponent, int fromSlot, int fromItem, int toComponent, int toSlot, int toItem) {
        int sh = 517 << 16 | fromComponent, th = 517 << 16 | toComponent;
        int si = fromItem < 0 ? 0xffffff : fromItem, ti = toItem < 0 ? 0xffffff : toItem;
        int ss = fromSlot < 0 ? 0xffff : fromSlot, ts = toSlot < 0 ? 0xffff : toSlot;
        ByteBuf b = Unpooled.buffer(19);
        b.writeByte((12 + f.clientCipher.getAsInt()) & 255);
        b.writeByte(ss); b.writeByte(ss >> 8);
        b.writeByte(sh >> 8); b.writeByte(sh); b.writeByte(sh >> 24); b.writeByte(sh >> 16);
        b.writeByte(si); b.writeByte(si >> 8); b.writeByte(si >> 16);
        b.writeByte(ts); b.writeByte(ts >> 8);
        b.writeByte(th >> 16); b.writeByte(th >> 24); b.writeByte(th); b.writeByte(th >> 8);
        b.writeByte(ti >> 16); b.writeByte(ti); b.writeByte(ti >> 8);
        f.output.clear(); f.send(b);
    }
    static void pass(String what) { System.out.println("PASS: " + what); }
    static void require(boolean ok, String what) { checks++; if (!ok) throw new AssertionError("FAIL: " + what); }
}
