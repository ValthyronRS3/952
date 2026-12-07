package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * BIG8P2 bankui: pass-2 bank screens driven through real encrypted client input on the paired 950 cache (the
 * {@link Native950BankAcceptance} fixture), real ticks, a pinned clock:
 * <ul>
 *   <li>deposit box: object Deposit opens interface 11 (script 150 grid on 11:19, container 93), Deposit-1/All/X from
 *       the grid, the carried / worn / money pouch buttons, Close, Deposit-All from the object menu, walking away;</li>
 *   <li>use an item with several copies on the bank: the quantity prompt; Withdraw-X to worn equipment; Deposit-X
 *       from the beast of burden column;</li>
 *   <li>Bank PIN: settings 14 from the bank (517:134), Set a PIN on the keypad 13/759 (rules, confirmation), the
 *       recovery delay before activation, the PIN asked before the bank opens, wrong PINs and the 10 s / 15 s / 10 min
 *       lockouts, session unlock, 10-minute logout grace and the 6-hour limit, change recovery delay through the
 *       confirmation layer, Return to Bank, delete (delayed), "I don't know it", Load Last Preset gated, deposit boxes
 *       never asking for the PIN, tag 101 round trip.</li>
 * </ul>
 */
public final class Native950BankUiPass2Acceptance {
    private static int checks;
    static final int LOGS = 1511, OAK = 1521, SWORD = 1277, SHIELD = 1171, COINS = 995, ARROWS = 882, BOX = 36788;
    static final long[] NOW = {1_790_000_000_000L};

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950BankUiPass2Acceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.cache.loaders.BodyDefinitions.init();
        Native950BankUi.verify();
        Native950BankPin.clock = () -> NOW[0];
        Native950BankHooks.settleNanos = 0;
        Native950World.getInstance().execute(() -> {
            try (Native950BankAcceptance.Fixture f = new Native950BankAcceptance.Fixture()) {
                WorldObject box = placeBox(f);
                depositBox(f, box);
                useOnBankPrompt(f);
                destinations(f);
                bankHealing(f);
                partialPreset(f);
                familiarPreset(f);
                pin(f, box);
                Native950Interactions.State state = f.input.snapshot();
                require(state.handlerFailures == 0, "Handler failure: " + state.routerReport);
                World.removeObject(box);
            }
            return null;
        }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: bank UI pass 2 - " + checks + " checks: deposit box 11, use-on-bank prompt, Withdraw-X to worn, "
                + "familiar Deposit-X, Bank PIN (13/759/14: set, delay, entry, lockouts, grace, 6 h, recovery delay, delete, forgot, preset gate, tag 101)");
    }

    // ------------------------------------------------------------------ deposit box

    static void depositBox(Native950BankAcceptance.Fixture f, WorldObject box) {
        require(Native950BankDepositBox.accepts(box, 1) && Native950BankDepositBox.accepts(box, 2) && !Native950BankDepositBox.accepts(box, 3),
                "Deposit box ops 1/2 claimed (Deposit, Deposit-All)");
        f.seed(0, new Item(LOGS, 1));
        f.closeModal();
        seedBackpack(f, new Item(LOGS, 1), new Item(LOGS, 1), new Item(LOGS, 1), new Item(OAK, 1), new Item(OAK, 1), new Item(OAK, 1), new Item(COINS, 500));
        objectClick(f, box, 1);
        waitFor(f, () -> Native950BankDepositBox.isOpen(f.player));
        require(f.player.getInterfaceManager().getInterfaceParentId(11) == ((1477 << 16) | 736), "Deposit box 11 mounted in the central slot");
        require(!f.input.snapshot().bankOpen, "The deposit box did not open the bank");
        // Grid: Deposit-1 (op1) on slot 0.
        f.faceButton(11, 19, 0, LOGS, 1);
        require(f.bankAmount(LOGS) == 2 && f.amount(LOGS) == 2, "Deposit-1 from the deposit box grid: bank " + f.bankAmount(LOGS));
        // Deposit-All (op4) on the oak logs.
        f.nextTick(); f.faceButton(11, 19, 3, OAK, 4);
        require(f.amount(OAK) == 0 && f.bankAmount(OAK) == 3, "Deposit-All from the grid");
        // Deposit-X (op5): prompt, then 1.
        f.nextTick(); f.faceButton(11, 19, 1, LOGS, 5);
        require(Native950BankHooks.inputActive(f.player) && f.hasPacket(Native950Packets.runClientScript(17396, "How many would you like to deposit?")), "Deposit-X prompt");
        f.count(1);
        require(f.amount(LOGS) == 1 && f.bankAmount(LOGS) == 3 && f.player.getBank().getLastX() == 1, "Deposit-X 1 (and X remembered)");
        // A stale claim moves nothing.
        f.nextTick(); f.faceButton(11, 19, 0, OAK, 1);
        require(f.amount(LOGS) == 1, "Stale deposit box claim refused");
        // Money pouch and worn items.
        f.player.setMoneyPouchValue(1000);
        f.player.getEquipment().getItems().set(3, new Item(SWORD, 1)); f.nextTick(); f.nextTick();
        int coins = f.bankAmount(COINS);
        f.faceButton(11, 14, 65535, -1, 1);
        require(f.bankAmount(COINS) == coins + 1000 && f.player.getMoneyPouchValue() == 0, "Deposit Money Pouch (11:14)");
        f.nextTick(); f.faceButton(11, 8, 65535, -1, 1);
        require(f.player.getEquipment().getItems().get(3) == null && f.bankAmount(SWORD) >= 1, "Deposit Worn Items (11:8)");
        f.nextTick(); f.faceButton(11, 5, 65535, -1, 1);
        require(f.amount(LOGS) == 0 && f.amount(COINS) == 0 && f.bankAmount(COINS) == coins + 1500, "Deposit Carried Items (11:5)");
        f.nextTick(); f.faceButton(11, 11, 65535, -1, 1);
        require(f.emittedMessages().contains("familiar"), "Deposit Familiar's Items without a familiar is refused honestly");
        f.nextTick(); f.faceButton(11, 23, 65535, -1, 1);
        require(!Native950BankDepositBox.isOpen(f.player) && f.player.getInterfaceManager().getInterfaceParentId(11) == -1, "Close (11:23)");
        pass("deposit box: object Deposit -> interface 11, grid Deposit-1/All/X, stale claim, pouch, worn, carried, familiar refusal, Close");
        // Deposit-All from the object menu (op 2) empties the backpack without opening anything.
        seedBackpack(f, new Item(LOGS, 1), new Item(OAK, 1));
        int logs = f.bankAmount(LOGS);
        objectClick(f, box, 2);
        waitFor(f, () -> f.amount(LOGS) == 0);
        require(f.amount(OAK) == 0 && f.bankAmount(LOGS) == logs + 1 && !Native950BankDepositBox.isOpen(f.player), "Deposit-All on the box");
        // Nothing is deposited while an unbankable item is carried (the bank's rule).
        seedBackpack(f, new Item(LOGS, 1), new Item(2528, 1));
        objectClick(f, box, 2);
        for (int i = 0; i < 8; i++) f.nextTick();
        require(f.amount(LOGS) == 1, "Deposit-All with a lamp carried deposited something");
        // Walking away closes the window.
        seedBackpack(f, new Item(LOGS, 1));
        objectClick(f, box, 1);
        waitFor(f, () -> Native950BankDepositBox.isOpen(f.player));
        f.nextTick();
        require(Native950BankDepositBox.isOpen(f.player), "Deposit box closed without moving");
        moveAway(f);
        require(!Native950BankDepositBox.isOpen(f.player), "Walking away did not close the deposit box");
        pass("deposit box: Deposit-All from the object menu, all-or-nothing with an unbankable item, walking away closes it");
    }

    // ------------------------------------------------------------------ prompts / destinations

    static void useOnBankPrompt(Native950BankAcceptance.Fixture f) {
        f.seed(0, new Item(OAK, 1));
        f.closeModal();
        f.nextTick();
        seedBackpack(f, new Item(LOGS, 1), new Item(LOGS, 1), new Item(LOGS, 1));
        int banked = f.bankAmount(LOGS);
        Native950BankUiReviewAcceptance.itemOnObject(f, 0, LOGS);
        waitFor(f, () -> Native950BankHooks.inputActive(f.player));
        require(f.amount(LOGS) == 3, "Several copies prompted instead of depositing");
        f.count(2);
        require(f.amount(LOGS) == 1 && f.bankAmount(LOGS) == banked + 2, "Prompted amount 2 deposited: backpack " + f.amount(LOGS));
        f.nextTick();
        int last = -1;
        for (int i = 0; i < 28; i++) if (f.player.getInventory().items.get(i) != null && f.player.getInventory().items.get(i).getId() == LOGS) last = i;
        Native950BankUiReviewAcceptance.itemOnObject(f, last, LOGS);
        for (int i = 0; i < 6 && f.amount(LOGS) > 0; i++) f.nextTick();
        require(f.amount(LOGS) == 0 && !Native950BankHooks.inputActive(f.player), "A single copy is deposited without a prompt");
        // Escape cancels a prompt.
        seedBackpack(f, new Item(OAK, 1), new Item(OAK, 1));
        Native950BankUiReviewAcceptance.itemOnObject(f, 0, OAK);
        waitFor(f, () -> Native950BankHooks.inputActive(f.player));
        f.escape();
        require(!Native950BankHooks.inputActive(f.player) && f.amount(OAK) == 2, "Escape cancelled the prompt");
        pass("use an item on the bank: one copy deposits, several prompt for the amount (2 of 3), Escape cancels");
        // A bank NPC: walk to it, then the same rule (one copy without a prompt).
        com.rs.game.npc.NPC banker = null;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}})
            if (World.isFloorFree(0, f.player.getX() + d[0] * 3, f.player.getY() + d[1] * 3, 1)) {
                banker = com.rs.game.npc.NPC.createNative950Diagnostic(494, f.player.transform(d[0] * 3, d[1] * 3, 0)); break; }
        require(banker != null, "No free tile for a banker");
        World.addNative950Npc(banker); World.updateEntityRegion(banker);
        try {
            seedBackpack(f, new Item(OAK, 1));
            int oak = f.bankAmount(OAK);
            require(Native950Bankers.isBanker(banker) && Native950BankHooks.itemOnBanker(f.player, banker, 0, OAK), "Route to the banker");
            waitFor(f, () -> f.amount(OAK) == 0);
            require(f.bankAmount(OAK) == oak + 1 && Native950NpcReach.canInteract(f.player, banker), "Used oak logs on the banker: deposited on arrival");
        } finally { World.removeNative950Npc(banker); }
        pass("use an item on a bank NPC: walk there, deposit on arrival");
    }

    static void destinations(Native950BankAcceptance.Fixture f) {
        f.player.getEquipment().getItems().set(13, null);
        f.seed(0, new Item(ARROWS, 100), new Item(LOGS, 5));
        f.control(60); // worn equipment destination
        f.button(0, ARROWS, 6);
        require(Native950BankHooks.inputActive(f.player), "Withdraw-X to worn equipment prompts");
        f.count(30);
        Item worn = f.player.getEquipment().getItems().get(13);
        require(worn != null && worn.getId() == ARROWS && worn.getAmount() == 30 && f.bankAmount(ARROWS) == 70 && f.amount(ARROWS) == 0,
                "Withdraw-X 30 arrows went to the ammo slot: " + worn);
        // A non-wearable keeps the ordinary Withdraw-X (backpack).
        f.nextTick(); f.button(f.bankSlot(LOGS), LOGS, 6);
        require(!Native950BankHooks.inputActive(f.player), "Non-wearable Withdraw-X did not use the destination prompt");
        f.escape();
        f.control(56);
        // Beast of burden column Deposit-X.
        Native950Familiars.Profile yak = Native950Familiars.profile(12093);
        f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.SUMMONING, com.rs.game.player.Skills.getXPForLevel(com.rs.game.player.Skills.SUMMONING, 99));
        f.player.getSkills().setLevelWithoutRefresh(com.rs.game.player.Skills.SUMMONING, 99);
        f.player.getInventory().items.set(0, new Item(yak.pouchId, 1));
        require(Native950Familiars.summon(f.player, 0, yak) == null, "Pack yak summon");
        f.nextTick(); f.nextTick();
        f.control(64);
        f.button(f.bankSlot(LOGS), LOGS, 6);
        require(Native950BankHooks.inputActive(f.player), "Withdraw-X to the familiar prompts");
        f.count(4);
        require(Native950FamiliarStorage.used(f.player) == 4 && f.bankAmount(LOGS) == 1, "Withdraw-X 4 onto the familiar");
        f.nextTick(); f.button(35, 0, LOGS, 6);
        require(Native950BankHooks.inputActive(f.player), "Deposit-X from the beast of burden column prompts");
        f.count(3);
        require(Native950FamiliarStorage.used(f.player) == 1 && f.bankAmount(LOGS) == 4, "Deposit-X 3 from the familiar");
        f.control(56);
        Native950Familiars.dismiss(f.player, Native950Familiars.activeNpc(f.player));
        pass("Withdraw-X to worn equipment (30 arrows), non-wearables keep the backpack prompt, Withdraw-X / Deposit-X with a beast of burden");
    }

    static void bankHealing(Native950BankAcceptance.Fixture f) {
        f.seed(0, new Item(LOGS, 1));
        f.closeModal(); f.nextTick();
        require(Native950BankHealing.inBank(f.player), "Standing at the bank chest counts as in the bank");
        int max = f.player.getMaxHitpoints();
        // The session tick (Native950Session.tickInput, next to Native950Vitals) runs the healing; this fixture has no session.
        f.player.setHitpoints(Math.max(1, max / 5)); f.nextTick();
        int before = f.player.getHitpoints();
        f.nextTick(); Native950BankHealing.tick(f.player);
        require(f.player.getHitpoints() == Math.min(max, before + Math.max(1, max / 10)), "Bank heals 10% a tick: " + before + " -> " + f.player.getHitpoints() + " of " + max);
        for (int i = 0; i < 12; i++) { f.nextTick(); Native950BankHealing.tick(f.player); }
        require(f.player.getHitpoints() == max, "Healed to full");
        // Away from any bank: no bank healing.
        int x = f.player.getX(), y = f.player.getY();
        com.rs.game.WorldTile away = null;
        for (int r = 8; r < 40 && away == null; r++) for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (away != null || !World.isFloorFree(0, x + d[0] * r, y + d[1] * r, 1)) continue;
            f.player.setLocation(x + d[0] * r, y + d[1] * r, 0); World.updateEntityRegion(f.player);
            if (!Native950BankHealing.inBank(f.player)) away = new com.rs.game.WorldTile(f.player);
        }
        require(away != null, "No tile away from every bank");
        f.player.setLocation(away); World.updateEntityRegion(f.player); f.nextTick();
        require(!Native950BankHealing.inBank(f.player), "Far from the chest is not in the bank: " + Native950BankHealing.source(f.player) + " player " + f.player.getX() + "," + f.player.getY() + " chest " + f.chest.getX() + "," + f.chest.getY());
        f.player.setHitpoints(Math.max(1, max / 5)); f.nextTick();
        before = f.player.getHitpoints(); f.nextTick(); Native950BankHealing.tick(f.player);
        require(f.player.getHitpoints() == before, "No bank healing away from the bank");
        f.player.setHitpoints(max);
        pass("bank healing: 10% of life points a tick at a bank chest, none away from it");
    }

    static void partialPreset(Native950BankAcceptance.Fixture f) {
        f.player.getEquipment().getItems().set(13, null);
        f.seed(0, new Item(OAK, 1));
        seedBackpack(f, new Item(LOGS, 1), new Item(LOGS, 1), new Item(LOGS, 1), new Item(COINS, 100));
        f.button(119, 1, -1, 2); // preset 1: Save
        require(Native950BankPresets.view(f.player, 0).saved, "Preset 1 saved");
        f.control(39);
        require(f.amount(LOGS) == 0 && f.bankAmount(LOGS) == 3 && f.bankAmount(COINS) == 100, "Backpack deposited");
        // Only 2 logs and 40 coins left in the bank.
        f.player.getBank().bankTabs = new Item[][]{{new Item(OAK, 1), new Item(LOGS, 2), new Item(COINS, 40)}};
        f.nextTick();
        f.button(119, 1, -1, 1); // preset 1: Load
        require(f.amount(LOGS) == 2 && f.amount(COINS) == 40 && f.bankAmount(LOGS) == 0, "Partial preset load: logs " + f.amount(LOGS) + " coins " + f.amount(COINS));
        String messages = f.emittedMessages();
        require(messages.contains("could not be found") && messages.contains("Logs") && messages.contains("Coins x 60"), "Missing items reported: " + messages);
        require(f.player.getBank().bankTabs[0].length >= 2, "Placeholder kept for the partial stack");
        boolean coinPlaceholder = false;
        for (Item row : f.player.getBank().bankTabs[0]) if (row.getId() == COINS && row.getAmount() == 0) coinPlaceholder = true;
        require(coinPlaceholder, "A placeholder is left behind for the partly withdrawn coins");
        pass("preset partial load: 2 of 3 logs, 40 of 100 coins, the missing items listed, placeholder left (wiki Bank preset)");
        // "Withdraw a lower dose of a vial": Prayer potion (4) 2434 -> (3) 139, (2) 141, (1) 143, never (5)/(6).
        int[] lower = Native950BankPresets.similar(2434);
        require(java.util.Arrays.equals(lower, new int[]{139, 141, 143}), "Lower doses of Prayer potion (4): " + java.util.Arrays.toString(lower));
        require(Native950BankPresets.similar(143).length == 0 && Native950BankPresets.similar(LOGS).length == 0, "No lower dose below (1), none for logs");
        // Editing one preset slot by dragging a backpack item onto it (2018 preset update).
        seedBackpack(f, new Item(LOGS, 1), new Item(SWORD, 1));
        f.button(69, 65535, -1, 1);   // editor
        f.button(267, 2, -1, 1);      // preset 2
        Native950BankUiReviewAcceptance.drag(f, 15, 0, LOGS, 279, 5, -1);
        require(Native950BankPresets.view(f.player, 1).inventoryIds[5] == LOGS && f.amount(LOGS) == 1, "Backpack logs dragged onto preset 2 slot 5 (nothing moved)");
        Native950BankUiReviewAcceptance.drag(f, 15, 1, SWORD, 289, 3, -1);
        require(Native950BankPresets.view(f.player, 1).equipmentIds[3] == SWORD && f.amount(SWORD) == 1, "Sword dragged onto preset 2's weapon slot");
        Native950BankUiReviewAcceptance.drag(f, 15, 0, LOGS, 289, 4, -1);
        require(Native950BankPresets.view(f.player, 1).equipmentIds[4] == -1 && f.emittedMessages().contains("not worn"), "Logs refused on a worn slot");
        f.control(306); // Exact Matching off
        require(!Native950BankFamiliarPreset.exactMatching(f.player) && f.hasPacket(Native950Packets.varbitSmall(45228, 0)), "Exact Matching switched off (varbit 45228)");
        f.control(306);
        require(Native950BankFamiliarPreset.exactMatching(f.player) && f.hasPacket(Native950Packets.varbitSmall(45228, 1)), "Exact Matching back on");
        f.button(69, 65535, -1, 1);
        Native950BankUiReviewAcceptance.drag(f, 15, 0, LOGS, 279, 6, -1);
        require(Native950BankPresets.view(f.player, 1).inventoryIds[6] == -1, "No preset editing with the editor closed");
        pass("preset similar items (lower doses), Exact Matching toggle (306 / 45228), editing preset slots by dragging backpack items onto them");
    }

    static void familiarPreset(Native950BankAcceptance.Fixture f) {
        f.seed(0, new Item(LOGS, 10), new Item(OAK, 10), new Item(COINS, 100));
        Native950Familiars.Profile yak = Native950Familiars.profile(12093);
        f.player.getInventory().items.set(0, new Item(yak.pouchId, 1));
        require(Native950Familiars.summon(f.player, 0, yak) == null, "Pack yak summon");
        f.nextTick(); f.nextTick();
        java.util.List<Item> bag = Native950FamiliarStorage.live(f.player);
        bag.clear(); bag.add(new Item(OAK, 1)); bag.add(new Item(OAK, 1)); bag.add(new Item(COINS, 25));
        f.button(69, 65535, -1, 1); // preset editor
        f.button(267, 19, -1, 1);   // row 19: the beast of burden preset
        f.control(303);             // Overwrite
        require(Native950BankFamiliarPreset.saved(f.player) && f.emittedMessages().contains("Beast of burden preset saved"), "BoB preset saved");
        int[][] view = Native950BankFamiliarPreset.view(f.player);
        require(f.hasPacket(Native950Packets.inventoryFull(741, false, view[0], view[1])) && view[0][0] == OAK && view[1][2] == 25, "Container 741 previews the BoB preset");
        seedBackpack(f, new Item(LOGS, 1), new Item(LOGS, 1));
        f.button(267, 1, -1, 1);    // select preset 1
        f.control(303);             // Overwrite preset 1 (backpack: 2 logs)
        f.button(270, 1, -1, 1);    // preset 1's familiar checkbox
        require(Native950BankFamiliarPreset.enabled(f.player, 0) && f.hasPacket(Native950Packets.varbitSmall(26177, 1)), "Preset 1 loads the familiar too");
        f.control(39); f.control(45);
        require(f.amount(LOGS) == 0 && Native950FamiliarStorage.used(f.player) == 0, "Backpack and familiar emptied");
        f.button(119, 1, -1, 1);    // load preset 1 from the strip
        require(f.amount(LOGS) == 2 && Native950FamiliarStorage.used(f.player) == 3, "Preset 1 loaded the backpack and the beast of burden: bag " + Native950FamiliarStorage.used(f.player));
        // Strip op 10: the beast of burden preset alone; a short bank lists what is missing.
        f.control(45);
        f.player.getBank().bankTabs = new Item[][]{{new Item(OAK, 1), new Item(LOGS, 5)}};
        f.nextTick();
        f.button(68, 65535, -1, 10);
        require(Native950FamiliarStorage.used(f.player) == 1 && f.emittedMessages().contains("could not be found") && f.emittedMessages().contains("Coins x 25"),
                "BoB preset with a short bank: " + f.emittedMessages());
        f.button(69, 65535, -1, 1);
        Native950FamiliarStorage.live(f.player).clear();
        Native950Familiars.dismiss(f.player, Native950Familiars.activeNpc(f.player));
        pass("beast of burden preset: row 19 Overwrite, container 741, preset checkbox 270/26177, preset load includes the familiar, strip op 10, missing items listed");
    }

    // ------------------------------------------------------------------ Bank PIN

    static void pin(Native950BankAcceptance.Fixture f, WorldObject box) {
        f.player.getEquipment().getItems().set(13, null);
        f.seed(0, new Item(LOGS, 10));
        require(Native950BankPin.status(f.player) == Native950BankPin.NONE, "No PIN at the start");
        // Settings from the bank: the bank closes, 14 opens with Return to Bank.
        f.control(134);
        require(!f.input.snapshot().bankOpen && Native950BankPinUi.openInterface(f.player) == 14
                && f.player.getInterfaceManager().getInterfaceParentId(14) == ((1477 << 16) | 736), "PIN settings 14 replaced the bank");
        require(f.hasPacket(Native950Packets.varbitSmall(45157, 1)) && f.hasPacket(Native950Packets.varc(98, 1 << 10)), "Return-to-bank flag and varc 98 (no PIN, 7 days)");
        // Set a PIN (row 14:11): the keypad opens.
        pause(f, 14, 11);
        require(Native950BankPinUi.openInterface(f.player) == 13 && f.player.getInterfaceManager().getInterfaceParentId(759) == ((13 << 16) | 4), "Keypad 13 with 759 in 13:4");
        enterPin(f, 4, 5, 6, 7);
        require(f.emittedMessages().contains("sequence") && Native950BankPinUi.openInterface(f.player) == 13, "4567 refused (digits in sequence)");
        enterPin(f, 1, 3, 5, 7);
        require(f.emittedMessages().contains("again"), "Confirmation asked");
        enterPin(f, 1, 3, 5, 8);
        require(f.emittedMessages().contains("did not match") && Native950BankPin.status(f.player) == Native950BankPin.NONE, "Mismatch refused");
        enterPin(f, 1, 3, 5, 7); enterPin(f, 1, 3, 5, 7);
        require(Native950BankPin.status(f.player) == Native950BankPin.PENDING_SET && Native950BankPinUi.openInterface(f.player) == 14
                && f.hasPacket(Native950Packets.varc(98, 3 | 1 << 10)), "PIN pending (coming soon), settings reopened");
        // Return to Bank (14:20): no PIN needed while it is pending.
        pause(f, 14, 20);
        require(f.input.snapshot().bankOpen && Native950BankPinUi.openInterface(f.player) == 0, "Return to Bank reopened the bank");
        pass("PIN settings from the bank, Set a PIN (sequence refused, confirmation, mismatch), pending 7 days, Return to Bank");

        // Seven days later the PIN is active: the bank asks for it.
        f.closeModal(); f.nextTick();
        NOW[0] += 7 * Native950BankPin.DAY + 1;
        Native950BankPin.forgetSession(f.player);
        openBank(f);
        require(!f.input.snapshot().bankOpen && Native950BankPinUi.openInterface(f.player) == 13 && Native950BankPin.status(f.player) == Native950BankPin.ACTIVE,
                "Active PIN asked for before the bank opened");
        enterPin(f, 9, 9, 9, 1);
        require(f.emittedMessages().contains("incorrect") && Native950BankPinUi.openInterface(f.player) == 13, "First wrong PIN");
        enterPin(f, 9, 9, 9, 2);
        require(Native950BankPinUi.openInterface(f.player) == 0 && f.emittedMessages().contains("10 seconds"), "Second wrong PIN locks for 10 s");
        openBank(f);
        require(!f.input.snapshot().bankOpen && Native950BankPinUi.openInterface(f.player) == 0 && f.emittedMessages().contains("must wait"), "Locked out");
        NOW[0] += 11 * Native950BankPin.SECOND;
        openBank(f);
        enterPin(f, 9, 9, 9, 3);
        require(f.emittedMessages().contains("15 seconds"), "Third wrong PIN locks for 15 s");
        NOW[0] += 16 * Native950BankPin.SECOND;
        openBank(f); enterPin(f, 9, 9, 9, 4);
        require(f.emittedMessages().contains("10 minutes") && Native950BankPin.lockout(f.player) > 9 * Native950BankPin.MINUTE, "Fourth wrong PIN locks for 10 minutes");
        NOW[0] += 10 * Native950BankPin.MINUTE + 1;
        openBank(f); enterPin(f, 1, 3, 5, 7);
        require(f.input.snapshot().bankOpen, "Correct PIN opened the bank");
        f.closeModal(); f.nextTick(); openBank(f);
        require(f.input.snapshot().bankOpen, "Session stays unlocked");
        pass("active after the delay, PIN asked before the bank, wrong PIN 1 / 2 (10 s) / 3 (15 s) / 4 (10 min), correct PIN, session unlock");

        // Logout grace: back within 10 minutes = unlocked; later = locked. Six hours = locked.
        Native950BankHooks.tick(f.player); NOW[0] += 2 * Native950BankPin.MINUTE; Native950BankHooks.tick(f.player);
        Native950BankPin.forgetSession(f.player); NOW[0] += 9 * Native950BankPin.MINUTE;
        require(!Native950BankPin.locked(f.player), "Relog within 10 minutes stays unlocked");
        Native950BankPin.forgetSession(f.player); NOW[0] += 11 * Native950BankPin.MINUTE;
        require(Native950BankPin.locked(f.player), "Relog after 10 minutes asks again");
        f.closeModal(); f.nextTick(); openBank(f); enterPin(f, 1, 3, 5, 7);
        require(f.input.snapshot().bankOpen, "Unlocked again");
        NOW[0] += 6 * Native950BankPin.HOUR;
        require(Native950BankPin.locked(f.player), "Six hours later the PIN is asked again");
        byte[] saved = Native950FeatureState.stored(f.player).get(Native950BankPin.TAG);
        Native950BankPin.State back = Native950BankPin.decode(saved);
        require(saved != null && back.status == Native950BankPin.ACTIVE && back.pin == 1357 && back.delayDays == 7, "Tag 101 round trip");
        pass("10-minute logout grace, 6-hour limit, tag 101 round trip");

        // Recovery delay via the confirmation layer, then Load Last Preset is gated, then delete.
        f.closeModal(); f.nextTick(); openBank(f); enterPin(f, 1, 3, 5, 7);
        f.control(134);
        require(Native950BankPinUi.openInterface(f.player) == 14 && f.hasPacket(Native950Packets.varc(98, 1 | 1 << 10)), "Settings with an active PIN");
        pause(f, 14, 13); // Change recovery delay (third row when a PIN is active)
        require(f.hasPacket(Native950Packets.varc(98, 1 | 1 << 10 | 1 << 31)) && f.hasPacket(Native950Packets.interfaceText(14, 34, "Yes")), "Confirmation layer shown");
        pause(f, 14, 30);
        require(Native950BankPin.delayDays(f.player) == 3 && f.hasPacket(Native950Packets.varc(98, 1)), "Recovery delay now 3 days");
        pause(f, 14, 12); pause(f, 14, 41); // Delete -> No
        require(Native950BankPin.status(f.player) == Native950BankPin.ACTIVE, "No kept the PIN");
        pause(f, 14, 12); pause(f, 14, 30); // Delete -> Yes
        require(Native950BankPin.status(f.player) == Native950BankPin.PENDING_DELETE && f.hasPacket(Native950Packets.varc(98, 2)), "Deletion pending");
        pause(f, 14, 12); pause(f, 14, 30); // cancel the deletion
        require(Native950BankPin.status(f.player) == Native950BankPin.ACTIVE, "Deletion cancelled");
        pause(f, 14, 12); pause(f, 14, 30);
        f.faceButton(14, 47, 65535, -1, 1);
        require(Native950BankPinUi.openInterface(f.player) == 0, "Settings Close (14:47)");
        // Load Last Preset needs the PIN when locked.
        Native950BankPin.forgetSession(f.player); NOW[0] += Native950BankPin.HOUR;
        require(Native950BankHooks.pinGateAction(f.player, () -> { }) && Native950BankPinUi.openInterface(f.player) == 13, "Load Last Preset asks for the PIN");
        f.faceButton(13, 17, 65535, -1, 1);
        require(Native950BankPinUi.openInterface(f.player) == 0, "Keypad Close (13:17)");
        // Deposit boxes never ask for the PIN.
        seedBackpack(f, new Item(LOGS, 1));
        objectClick(f, box, 1);
        waitFor(f, () -> Native950BankDepositBox.isOpen(f.player));
        require(Native950BankPinUi.openInterface(f.player) == 0, "Deposit box asked for a PIN");
        f.faceButton(11, 23, 65535, -1, 1);
        // Three days later the PIN is gone.
        NOW[0] += 3 * Native950BankPin.DAY + 1;
        require(Native950BankPin.status(f.player) == Native950BankPin.NONE && !Native950BankPin.locked(f.player), "Deleted after the 3-day delay");
        pass("recovery delay 7 -> 3 through the confirmation layer, delete No / Yes / cancel / Yes, Close, preset gate, deposit box without PIN, deletion after 3 days");

        // "I don't know it."
        Native950BankPin.State s = Native950BankPin.state(f.player);
        s.status = Native950BankPin.ACTIVE; s.pin = 2468; s.unlocked = false; Native950BankPin.save(f.player, s);
        openBank(f);
        require(Native950BankPinUi.openInterface(f.player) == 13, "Keypad for the forgotten PIN");
        pause(f, 13, 10);
        require(Native950BankPin.status(f.player) == Native950BankPin.PENDING_DELETE && Native950BankPinUi.openInterface(f.player) == 0
                && f.emittedMessages().contains("deleted"), "I don't know it requested deletion");
        NOW[0] += 3 * Native950BankPin.DAY + 1;
        openBank(f);
        require(f.input.snapshot().bankOpen && Native950BankPin.status(f.player) == Native950BankPin.NONE, "Bank opens once the forgotten PIN is deleted");
        pass("I don't know it: deletion after the recovery delay, then the bank opens");
        f.closeModal(); f.nextTick();
        // A banker's "I'd like to check my PIN settings." (Transcript:Banker, second option).
        f.player.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.impl.Banker(), 494);
        f.nextTick();
        pause(f, 1184, 15);
        require(f.player.getNative950Dialogues().isOpen(1188) && f.player.getNative950Dialogues().acceptsResponse(1188, 23, -1)
                && !f.player.getNative950Dialogues().acceptsResponse(1188, 28, -1), "Banker offers four options");
        pause(f, 1188, 13);
        require(Native950BankPinUi.openInterface(f.player) == 14 && f.hasPacket(Native950Packets.varbitSmall(45157, 0))
                && !f.player.getDialogueManager().hasDialogue(), "Banker option 2 opened the PIN settings without Return to Bank");
        f.faceButton(14, 47, 65535, -1, 1);
        pass("banker: I'd like to check my PIN settings.");
    }

    // ------------------------------------------------------------------ helpers

    static void enterPin(Native950BankAcceptance.Fixture f, int a, int b, int c, int d) {
        f.faceButton(759, 10 + 5 * a, 65535, -1, 1);
        f.faceButton(759, 10 + 5 * b, 65535, -1, 1);
        f.faceButton(759, 10 + 5 * c, 65535, -1, 1);
        f.faceButton(759, 10 + 5 * d, 65535, -1, 1); // OpenRS2 2721: the fourth digit is a keypad click too
    }

    static void pause(Native950BankAcceptance.Fixture f, int face, int component) {
        ByteBuf b = Unpooled.buffer(7);
        b.writeByte((101 + f.clientCipher.getAsInt()) & 255);
        b.writeInt((face << 16) | component); b.writeByte(255); b.writeByte(127);
        f.output.clear(); f.send(b);
    }

    /** The bank chest's "Use" (option 2), ticking until the bank or the keypad settles. */
    static void openBank(Native950BankAcceptance.Fixture f) {
        f.input.walking(); f.player.resetWalkSteps(); f.player.setRouteEvent(null);
        f.nextTick();
        objectClick(f, f.chest, 2);
        for (int i = 0; i < 20 && !f.input.snapshot().bankOpen && Native950BankPinUi.openInterface(f.player) == 0; i++) f.nextTick();
    }

    static void objectClick(Native950BankAcceptance.Fixture f, WorldObject o, int option) {
        int[] opcodes = {34, 48, 24, 41, 73, 79};
        ByteBuf bytes = Unpooled.buffer(10);
        bytes.writeByte((opcodes[option - 1] + f.clientCipher.getAsInt()) & 255);
        bytes.writeByte(o.getY() + 128); bytes.writeByte(o.getY() >>> 8); bytes.writeInt(o.getId());
        bytes.writeByte(o.getX() >>> 8); bytes.writeByte(o.getX() + 128); bytes.writeByte(0);
        f.output.clear(); f.send(bytes);
    }

    static void seedBackpack(Native950BankAcceptance.Fixture f, Item... items) {
        for (int slot = 0; slot < 28; slot++) f.player.getInventory().items.set(slot, slot < items.length ? items[slot] : null);
        f.nextTick(); f.nextTick();
    }

    static void waitFor(Native950BankAcceptance.Fixture f, java.util.function.BooleanSupplier done) {
        for (int i = 0; i < 25 && !done.getAsBoolean(); i++) f.nextTick();
        require(done.getAsBoolean(), "Timed out waiting");
    }

    static void moveAway(Native950BankAcceptance.Fixture f) {
        int x = f.player.getX(), y = f.player.getY();
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            if (World.isFloorFree(0, x + d[0], y + d[1], 1)) { f.player.setLocation(x + d[0], y + d[1], 0); World.updateEntityRegion(f.player); break; }
        f.nextTick();
    }

    /** A 950 "Bank deposit box" (36788 [Deposit, Deposit-All]) on free floor near the fixture's chest, the player beside it. */
    static WorldObject placeBox(Native950BankAcceptance.Fixture f) {
        int cx = f.chest.getX(), cy = f.chest.getY();
        for (int r = 2; r < 12; r++)
            for (int x = cx - r; x <= cx + r; x++)
                for (int y = cy - r; y <= cy + r; y++) {
                    WorldObject candidate = new WorldObject(BOX, 10, 0, x, y, 0);
                    require("Deposit".equals(candidate.getDefinitions().options[0]), "Bank deposit box op1 is no longer Deposit");
                    boolean clear = true;
                    for (int dx = -1; dx <= candidate.getDefinitions().sizeX; dx++)
                        for (int dy = -1; dy <= candidate.getDefinitions().sizeY; dy++)
                            if (!World.isFloorFree(0, x + dx, y + dy, 1)) clear = false;
                    if (!clear) continue;
                    World.spawnObject(candidate);
                    for (int dx = -1; dx <= candidate.getDefinitions().sizeX; dx++)
                        for (int dy = -1; dy <= candidate.getDefinitions().sizeY; dy++) {
                            if (!World.isFloorFree(0, x + dx, y + dy, 1)) continue;
                            if (RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x + dx, y + dy, 0, 1, new ObjectStrategy(candidate), false) == 0)
                                return candidate;
                        }
                    World.removeObject(candidate);
                }
        throw new AssertionError("Could not place a reachable deposit box");
    }

    static void pass(String what) { System.out.println("PASS: " + what); }
    static void require(boolean ok, String what) { checks++; if (!ok) throw new AssertionError("FAIL: " + what); }
}
