package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * BIG8 bank UI review: the bank-of-Gielinor controls the 950 client exposes that the native bank did not answer
 * (RS3 wiki "Bank", fetched 27 Sep 2026; client scripts decoded with temp/big8/data/cs2scan.py):
 *
 * <ul>
 *   <li>Bank item op 8 (script 13798): "Withdraw-Placeholder" - the whole stack, leaving a placeholder whatever
 *       the toggle says - or "Remove-Placeholder" on a zero-count row.</li>
 *   <li>Bank item op 9: "Wear" while withdrawing to the backpack (6793: one item, or max(1, count-1) of a
 *       stackable, into worn equipment), "Withdraw-1" to the backpack while the worn-equipment view is selected.</li>
 *   <li>Withdrawing with the worn-equipment view selected (517:60, varbit 45139 = 2) equips the item; the wiki:
 *       "When the worn equipment interface is open, withdrawing an item will try to equip it", "items cannot be
 *       withdrawn noted when the worn equipment tab is active". Displaced worn items go to the bank.</li>
 *   <li>Backpack op 8 (14419): the item's Wear/Wield/Eat/Drink while banking.</li>
 *   <li>Worn equipment view 517:28 (8471 bank case): op 1 "Remove to bank", op 7 "Remove to inventory",
 *       op 10 Examine.</li>
 *   <li>Deposit coin pouch 517:48 (8915): the money pouch into the bank.</li>
 *   <li>Automatic tab switching 517:51 (6298 flips varbit 45911 locally; 0 = on).</li>
 *   <li>More storage 517:149 is a local submenu (16587); the filter drop-down 517:243 (varbit 45140) and the
 *       Customise-tab name drop-down/close are client-local; they are accepted silently.</li>
 *   <li>Backpack items dragged into the bank deposit at that spot ("allowing inventory items to be deposited
 *       directly at a specific spot in the bank").</li>
 * </ul>
 * Everything validates the clicked actor against the authoritative containers and refreshes them afterwards.
 */
public final class Native950BankExtras {
    public static final int FACE = 517, ITEMS = 201, BACKPACK = 15, WORN_VIEW = 28, EQUIPMENT_STATS = 30, DEPOSIT_CARRIED = 39,
            DEPOSIT_FAMILIAR = 45, DEPOSIT_POUCH = 48, AUTO_TAB = 51, BOB_GRID = 35, DEST_FAMILIAR_PANEL = 62, DEST_BACKPACK = 56, DEST_WORN_PANEL = 58, DEST_WORN = 60,
            DEST_FAMILIAR = 64, GROUP_IRONMAN = 131, BANK_PIN = 134, COSTUME_ROOM = 140, DIANGO = 143,
            MORE_STORAGE = 149, TAB_NAME = 222, TAB_PANEL_CLOSE = 228, FILTER = 243, CAPACITY = 250,
            SEARCH_RESULTS = 259, HELP = 313;
    /** Client varc read by 9308: above 2 = registered email, which the capacity scripts 5777/5778 count (+20). */
    public static final int EMAIL_REGISTERED_VARC = 6706;
    public static final int DESTINATION_VARBIT = 45139, EMPTY_ACTOR = 48447, COINS = 995, BOB_CONTAINER = 530, BOB_SIZE_VARC = 6709;
    /** 45139: 0 backpack, 1 beast of burden, 2 worn equipment (scripts 5731/13745). */
    public static final int TO_BACKPACK = 0, TO_FAMILIAR = 1, TO_WORN = 2;

    private final Player player;
    private final Channel channel;
    private final Native950Containers containers;
    private final BooleanSupplier available;
    private final Runnable cancelInput, refresh, observePouch;
    private final Predicate<String> observeEquipment;
    private final Consumer<String> reject;
    private final Set<Integer> changedBankSlots, changedInventorySlots;
    private int destination;

    Native950BankExtras(Player player, Channel channel, Native950Containers containers, BooleanSupplier available,
                        Runnable cancelInput, Runnable refresh, Runnable observePouch, Predicate<String> observeEquipment,
                        Consumer<String> reject, Set<Integer> changedBankSlots, Set<Integer> changedInventorySlots) {
        this.player = player; this.channel = channel; this.containers = containers; this.available = available;
        this.cancelInput = cancelInput; this.refresh = refresh; this.observePouch = observePouch;
        this.observeEquipment = observeEquipment; this.reject = reject;
        this.changedBankSlots = changedBankSlots; this.changedInventorySlots = changedInventorySlots;
    }

    public int destination() { return destination; }

    /** After the opening recipe (which resets 45139/45191/45911): events, the worn-equipment view, preferences. */
    void open() {
        destination = TO_BACKPACK;
        // Capacity scripts 5777/9850 include registered email and the unlocked preset pack's 50 spaces.
        channel.write(Native950Packets.varc(EMAIL_REGISTERED_VARC, 3));
        // Worn equipment view: 8471 bank case ops 1 Remove to bank, 7 Remove to inventory, 10 Examine.
        channel.write(Native950Packets.interfaceEvents(FACE, WORN_VIEW, 0, 18, 2 | 1 << 7 | 1 << 10 | Native950ActionBarEvents.DROP_TARGET));
        channel.write(Native950Packets.interfaceEvents(FACE, DEST_WORN, -1, -1, 2 | Native950ActionBarEvents.DROP_TARGET));
        channel.write(Native950Packets.hideInterface(FACE, DEST_WORN_PANEL, false));
        channel.write(Native950Packets.varbitSmall(DESTINATION_VARBIT, TO_BACKPACK));
        channel.write(Native950Packets.varbitLarge(Native950BankTabs.AUTO_SWITCH_VARBIT, Native950BankTabs.autoSwitch(player) ? 0 : 1));
        channel.write(Native950Packets.varbitLarge(Native950BankTabs.VERTICAL_VARBIT, Native950BankTabs.vertical(player) ? 1 : 0));
        // Beast of burden column 517:34-36 (13943/2312): varc 6709 is its slot count, container 530 its contents.
        boolean bob = familiarCapacity() > 0;
        channel.write(Native950Packets.hideInterface(FACE, DEST_FAMILIAR_PANEL, !bob));
        channel.write(Native950Packets.varc(BOB_SIZE_VARC, familiarCapacity()));
        channel.write(Native950Packets.interfaceEvents(FACE, BOB_GRID, 0, Native950FamiliarStorage.MAX_SLOTS - 1, 0x4fe | Native950ActionBarEvents.DROP_TARGET)); // BIG8P2: + op 6 Deposit-X
        publishFamiliar();
    }

    private int familiarCapacity() {
        return Native950Familiars.activeNpc(player) == null ? 0 : Math.min(Native950FamiliarStorage.MAX_SLOTS, Native950FamiliarStorage.capacity(player));
    }
    /** Container 530 as the bank's beast-of-burden column shows it. */
    private void publishFamiliar() {
        List<Item> held = Native950FamiliarStorage.live(player);
        int size = Math.max(1, Math.max(familiarCapacity(), held.size()));
        int[] ids = new int[size], amounts = new int[size];
        java.util.Arrays.fill(ids, -1);
        for (int i = 0; i < held.size() && i < size; i++) { ids[i] = held.get(i).getId(); amounts[i] = held.get(i).getAmount(); }
        channel.write(Native950Packets.inventoryFull(BOB_CONTAINER, false, ids, amounts));
    }

    /** Publish only the extra destination views after a direct bank drag. */
    void refreshAfterDrag() { publishFamiliar(); observeEquipment.test("Equipped"); }

    /** Bank-interface buttons this review owns; false leaves the action to the existing routes. */
    boolean control(Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != FACE) return false;
        int component = a.componentId();
        switch (component) {
            case DEPOSIT_CARRIED: case DEPOSIT_FAMILIAR: case BOB_GRID: case WORN_VIEW: case EQUIPMENT_STATS: case DEPOSIT_POUCH: case AUTO_TAB: case DEST_BACKPACK: case DEST_WORN:
            case DEST_FAMILIAR: case GROUP_IRONMAN: case BANK_PIN: case COSTUME_ROOM: case DIANGO: case MORE_STORAGE:
            case TAB_NAME: case TAB_PANEL_CLOSE: case FILTER: case CAPACITY: case SEARCH_RESULTS: case HELP: break;
            default: return false;
        }
        if (!available.getAsBoolean()) return false; // the existing route closes the bank and reports it
        switch (component) {
            case MORE_STORAGE: case TAB_NAME: case TAB_PANEL_CLOSE: case FILTER: case SEARCH_RESULTS:
                return true; // client-local panels (16587, 8907/8909, 14032/14051 filter, search)
            case DEPOSIT_CARRIED: return a.option() == 1 && refuseUnbankableBackpack();
            case WORN_VIEW: worn(a); return true;
            case BOB_GRID: familiarDeposit(a); return true;
            case DEPOSIT_FAMILIAR: {
                if (a.option() != 1) return true;
                cancelInput.run();
                int moved = Native950FamiliarStorage.depositToBank(player);
                if (moved == 0) reject.accept("Your familiar has nothing the bank will take");
                else player.sendMessage("Your familiar deposits " + moved + " item" + (moved == 1 ? "" : "s") + ".");
                publishFamiliar(); refresh.run(); return true;
            }
            case DEPOSIT_POUCH: if (a.option() == 1) { cancelInput.run(); depositPouch(); } return true;
            case AUTO_TAB:
                if (a.option() == 1) { cancelInput.run(); Native950BankTabs.toggleAutoSwitch(player);
                    channel.write(Native950Packets.varbitLarge(Native950BankTabs.AUTO_SWITCH_VARBIT, Native950BankTabs.autoSwitch(player) ? 0 : 1)); }
                return true;
            case DEST_BACKPACK: case DEST_WORN: case DEST_FAMILIAR:
                if (a.option() == 1) selectDestination(component);
                return true;
            case EQUIPMENT_STATS:
                Native950EquipmentStats.publish(player);
                player.sendMessage("Your equipment stats are shown on the Equipment Stats page of the Loadout window.");
                return true;
            case GROUP_IRONMAN: player.sendMessage("You are not part of an Ironman group."); return true;
            case BANK_PIN: if (a.option() == 1) { cancelInput.run(); Native950BankHooks.openPinSettingsFromBank(player); } return true; // BIG8P2: Bank PIN settings (interface 14)
            case COSTUME_ROOM: player.sendMessage("Your costume room storage can be opened from its furniture in your house."); return true;
            case DIANGO: player.sendMessage("Diango's item retrieval is not available from the bank on this server."); return true;
            case CAPACITY: player.sendMessage("You have " + Bank.MAX_BANK_SIZE + " bank spaces (the members allowance, registered email and preset pack); bank boosters are not sold here."); return true;
            case HELP:
                player.sendMessage("Bank help: left-click moves the selected amount; right-click for more. Drag items onto the + tab to make a tab, between items to insert, onto items to swap.");
                return true;
            default: return true;
        }
    }

    /**
     * Wiki ("Bank", Depositing items): "No items will be deposited if the inventory contains any items that cannot be
     * banked, such as most experience lamps." True when the deposit was refused; false lets the ordinary route run.
     */
    private boolean refuseUnbankableBackpack() {
        for (Item item : player.getInventory().items.getItems()) {
            if (item == null) continue;
            ItemDefinitions definition = Native950CacheItems.definition(item.getId());
            if (definition != null && definition.noted && definition.certId >= 0) definition = Native950CacheItems.definition(definition.certId);
            if (Native950Banking.bankable(definition)) continue;
            cancelInput.run();
            reject.accept("Your backpack contains " + (definition == null ? "an item" : definition.getName()) + ", which cannot be banked, so nothing was deposited");
            refresh.run();
            return true;
        }
        return false;
    }

    private void selectDestination(int component) {
        cancelInput.run();
        if (component == DEST_FAMILIAR && familiarCapacity() <= 0) {
            destination = TO_BACKPACK;
            channel.write(Native950Packets.varbitSmall(DESTINATION_VARBIT, TO_BACKPACK));
            player.sendMessage("You need a beast of burden with you to withdraw items to it.");
            return;
        }
        if (component == DEST_FAMILIAR) {
            destination = TO_FAMILIAR;
            channel.write(Native950Packets.varbitSmall(DESTINATION_VARBIT, TO_FAMILIAR));
            publishFamiliar(); refresh.run();
            return;
        }
        destination = component == DEST_WORN ? TO_WORN : TO_BACKPACK;
        channel.write(Native950Packets.varbitSmall(DESTINATION_VARBIT, destination));
        refresh.run();
    }

    /**
     * Bank grid ops 8/9, withdrawals while the worn-equipment view is selected, and backpack op 8. Called after the
     * pending quantity request was retired and Examine was answered. False leaves the ordinary quantity route.
     */
    boolean item(Native950Actions.InterfaceAction a, boolean deposit) {
        int op = a.option();
        if (deposit) {
            if(op==8&&Native950MiningData.isGeode(a.itemId())){Item selected=a.slot()>=0&&a.slot()<28?player.getInventory().getItem(a.slot()):null;
                if(selected!=null&&selected.getId()==a.itemId()&&!changedInventorySlots.contains(a.slot()))Native950Geodes.open(player,a.slot(),a.itemId(),available);refresh.run();return true;}
            if(op==8&&a.itemId()==29558){Item selected=a.slot()>=0&&a.slot()<28?player.getInventory().getItem(a.slot()):null;
                if(selected!=null&&selected.getId()==29558&&!changedInventorySlots.contains(a.slot()))Native950CrystalGeodes.open(player,a.slot(),available);refresh.run();return true;}
            if (op == 9 && Native950Nexus.nexus(a.itemId())) {
                Item selected=a.slot()>=0&&a.slot()<28?player.getInventory().getItem(a.slot()):null;
                if(selected==null||selected.getId()!=a.itemId()||changedInventorySlots.contains(a.slot())){reject.accept("The item in that slot has changed");refresh.run();return true;}
                Native950NexusBank.retrieve(player,a.slot(),a.itemId(),available);refresh.run();return true;
            }
            if (op == 9 && Native950RunePouches.filled(a.itemId())) {
                Item selected=a.slot()>=0&&a.slot()<28?player.getInventory().getItem(a.slot()):null;
                if(selected==null||selected.getId()!=a.itemId()||changedInventorySlots.contains(a.slot())){reject.accept("The item in that slot has changed");refresh.run();return true;}
                Native950RunePouchBank.retrieve(player,a.slot(),available);refresh.run();return true;
            }
            if ((op == 8 || op == 9) && a.itemId() == Native950ConstructionPlankBox.ITEM) {
                Item selected = a.slot() >= 0 && a.slot() < 28 ? player.getInventory().getItem(a.slot()) : null;
                if (selected == null || selected.getId() != a.itemId() || changedInventorySlots.contains(a.slot())) { reject.accept("The item in that slot has changed"); refresh.run(); return true; }
                Native950ConstructionPlankBoxBank.transfer(player, a.slot(), op == 8, available); refresh.run(); return true;
            }
            if ((op == 8 || op == 9) && Native950OreBoxStorage.box(a.itemId())) {
                Item selected=a.slot()>=0&&a.slot()<28?player.getInventory().getItem(a.slot()):null;
                if(selected==null||selected.getId()!=a.itemId()||changedInventorySlots.contains(a.slot())){reject.accept("The item in that slot has changed");refresh.run();return true;}
                Native950OreBoxStorage.emptyBank(player,a.itemId(),op==9);refresh.run();return true;
            }
            if ((op == 8 || op == 9) && Native950WoodcuttingBox.box(a.itemId())) {
                Item selected = a.slot() >= 0 && a.slot() < 28 ? player.getInventory().getItem(a.slot()) : null;
                if (selected == null || selected.getId() != a.itemId() || changedInventorySlots.contains(a.slot())) { reject.accept("The item in that slot has changed"); refresh.run(); return true; }
                Native950WoodcuttingBox.empty(player,a.itemId(),true,op==9); refresh.run(); return true;
            }
            if (op == 9 && a.itemId() == Native950CraftingPerks.MEASURE) {
                Item selected = a.slot() >= 0 && a.slot() < 28 ? player.getInventory().getItem(a.slot()) : null;
                if (selected == null || selected.getId() != a.itemId() || changedInventorySlots.contains(a.slot())) { reject.accept("The item in that slot has changed"); refresh.run(); return true; }
                Native950CraftingPerks.verify(); Native950CraftingMeasure.emptyBank(player); refresh.run(); return true;
            }
            if (op == 8 && a.itemId() == Native950HerbloreBag.ITEM) {
                Item selected = a.slot() >= 0 && a.slot() < 28 ? player.getInventory().getItem(a.slot()) : null;
                if (selected == null || selected.getId() != a.itemId() || changedInventorySlots.contains(a.slot())) { reject.accept("The item in that slot has changed"); refresh.run(); return true; }
                Native950HerbloreBag.emptyBank(player, a.slot()); refresh.run(); return true;
            }
            if (op == 8 && Native950CraftingGemBags.bag(a.itemId())) {
                Item selected = a.slot() >= 0 && a.slot() < 28 ? player.getInventory().getItem(a.slot()) : null;
                if (selected == null || selected.getId() != a.itemId() || changedInventorySlots.contains(a.slot())) { reject.accept("The item in that slot has changed"); refresh.run(); return true; }
                Native950CraftingGemBags.emptyBank(player, a.itemId()); refresh.run(); return true;
            }
            if (op != 8) return false;
            backpackUse(a); return true;
        }
        if (op == 8) { placeholderOperation(a); return true; }
        if (op == 9) {
            if (destination == TO_WORN) withdrawToBackpack(a, 1);
            else wear(a, true);
            return true;
        }
        if (destination == TO_FAMILIAR && op >= 1 && op <= 7 && op != 6) { withdrawToFamiliar(a); return true; }
        if (destination == TO_WORN && op >= 1 && op <= 7 && op != 6) {
            int slot = a.slot();
            Item row = slot >= 0 && slot < player.getBank().bankTabs[0].length ? player.getBank().bankTabs[0][slot] : null;
            if (row != null && Native950EquipmentTypes.resolve(row.getId()) != null) { wear(a, false); return true; }
        }
        return false;
    }

    /**
     * BIG8P2: Withdraw-X (op 6) while withdrawing to worn equipment or a beast of burden (wiki "Items can be withdrawn
     * directly to the player's worn equipment or beast of burden by switching to the desired tab"). Called before the
     * bank's own Withdraw-X prompt; false leaves that prompt (backpack destination, or a non-wearable item).
     */
    boolean itemX(Native950Actions.InterfaceAction a, boolean deposit) {
        if (a.option() != 6) return false;
        Native950BankHooks.cancelQuantity(player); // one quantity prompt at a time (the bank's own Withdraw-X / Deposit-X follows)
        if (deposit || destination == TO_BACKPACK) return false;
        Item row = claimedBankRow(a);
        if (row == null) { reject.accept("The item in that slot has changed"); refresh.run(); return true; }
        if (!Native950ItemState.supported(row)) { reject.accept("That item's stored state cannot be withdrawn yet"); refresh.run(); return true; }
        final int slot = a.slot(), id = row.getId(), dest = destination;
        final Item before = Native950ItemState.copy(row);
        if (dest == TO_WORN && Native950EquipmentTypes.resolve(id) == null) return false; // non-wearables still go to the backpack
        cancelInput.run(); // one quantity prompt at a time: retire the bank's own
        Native950BankHooks.prompt(player, Native950BankHooks.Kind.BANK_DESTINATION, "How many would you like to withdraw?", amount -> {
            if (!available.getAsBoolean() || destination != dest) return;
            Item[] rows = player.getBank().bankTabs[0];
            if (slot >= rows.length || !Native950BankHooks.sameSelection(rows[slot], row, before)) { reject.accept("The item in that slot has changed"); refresh.run(); return; }
            Native950BankHooks.rememberX(player, amount);
            if (dest == TO_WORN) wearAmount(slot, amount); else withdrawToFamiliar(slot, amount);
        });
        return true;
    }

    /** The bank actor the client sent: its own id, or 48447/-1 after the client's optimistic removal. */
    private Item claimedBankRow(Native950Actions.InterfaceAction a) {
        Item[] rows = player.getBank().bankTabs[0];
        int slot = a.slot();
        if (slot < 0 || slot >= rows.length || rows[slot] == null || changedBankSlots.contains(slot)) return null;
        int claim = a.itemId();
        return claim == rows[slot].getId() || claim == EMPTY_ACTOR || claim == -1 ? rows[slot] : null;
    }

    private void placeholderOperation(Native950Actions.InterfaceAction a) {
        Item row = claimedBankRow(a);
        if (row == null) { reject.accept("The item in that slot has changed"); refresh.run(); return; }
        if (row.getAmount() == 0) { // Remove-Placeholder (13798 on a zero-count row; 14290 clears the actor)
            Item[] rows = player.getBank().bankTabs[0];
            Item[] next = new Item[rows.length - 1];
            System.arraycopy(rows, 0, next, 0, a.slot());
            System.arraycopy(rows, a.slot() + 1, next, a.slot(), rows.length - a.slot() - 1);
            player.getBank().bankTabs = new Item[][]{next};
            refresh.run(); return;
        }
        // Withdraw-Placeholder: "withdraws the entire stack of an item from the bank, but leaves behind a
        // zero-quantity placeholder" regardless of the placeholder toggle.
        Bank bank = player.getBank();
        int output = Native950Banking.withdrawnItemId(player, row), before = count(output);
        Native950Banking.withdraw(player, bank, a.slot(), Integer.MAX_VALUE, true);
        withdrawn(output, before);
        refresh.run();
    }

    private void withdrawToBackpack(Native950Actions.InterfaceAction a, int amount) {
        Item row = claimedBankRow(a);
        if (row == null) { reject.accept("The item in that slot has changed"); refresh.run(); return; }
        int output = Native950Banking.withdrawnItemId(player, row), before = count(output);
        Native950Banking.withdraw(player, player.getBank(), a.slot(), amount);
        withdrawn(output, before);
        refresh.run();
    }

    private void withdrawn(int output, int before) {
        long moved = (long) count(output) - before;
        if (moved > 0) {
            ItemDefinitions type = Native950CacheItems.definition(output);
            player.sendMessage("Withdrew " + moved + " x " + (type == null ? "item" : type.getName()) + ".");
        }
    }

    private int count(int id) { long total = 0; for (Item i : player.getInventory().items.getItems()) if (i != null && i.getId() == id) total += i.getAmount(); return (int) Math.min(total, Integer.MAX_VALUE); }

    /** op 9 "Wear" (explicit) or any quantity op with the worn-equipment view selected. */
    private void wear(Native950Actions.InterfaceAction a, boolean explicit) {
        Item row = claimedBankRow(a);
        if (row == null) { reject.accept("The item in that slot has changed"); refresh.run(); return; }
        int requested;
        if (explicit) requested = Math.max(1, row.getAmount() - 1); // 6793 case 9: max(1, count - 1) of a stackable
        else requested = amountFor(a.option(), row.getAmount());
        wearAmount(a.slot(), requested);
    }
    private void wearAmount(int slot, int requested) {
        String refusal = equipFromBank(player, slot, requested);
        if (refusal != null) reject.accept(refusal);
        else observeEquipment.test("Equipped");
        refresh.run();
    }

    private int amountFor(int op, int held) {
        Bank bank = player.getBank();
        switch (op) {
            case 1: return bank.getDefaultInteractionAmount();
            case 2: return 1;
            case 3: return 5;
            case 4: return 10;
            case 5: return bank.getLastX();
            case 7: return Integer.MAX_VALUE;
            default: return 1;
        }
    }

    /**
     * Atomic bank-to-worn transaction: the bank row loses the equipped amount (placeholder per the toggle), the
     * item is worn, and everything it displaces (conflicting slots, two-handers) is deposited into the bank.
     * Returns null on success or the refusal.
     */
    static String equipFromBank(Player p, int slot, int requested) {
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers == null || !containers.ownsInventory(p)) return "Your equipment is not available.";
        if (p.isLocked() || p.isDead() || p.hasFinished()) return "You cannot change equipment right now.";
        Item[] rows = p.getBank().bankTabs[0];
        if (slot < 0 || slot >= rows.length || rows[slot] == null) return "The item in that slot has changed.";
        Item[] originalBank = rows.clone(), originalInventory = p.getInventory().items.getItems().clone(), originalEquipment = p.getEquipment().getItems().getItems().clone();
        Native950Containers.Snapshot beforeBank = containers.bankSnapshot(), beforeInventory = containers.inventorySnapshot(), beforeEquipment = containers.equipmentSnapshot();
        com.rs.game.WorldTile position = new com.rs.game.WorldTile(p);
        Item source = rows[slot];
        int id = source.getId();
        int sourceTab = Native950BankTabs.tabOf(p, source);
        if (source.getAmount() <= 0) return "That is a bank placeholder; deposit the item to fill it.";
        if (!Native950ItemState.supported(source)) return "That item's stored state cannot be equipped from the bank yet.";
        boolean modified = !Native950ItemState.capture(source).isEmpty();
        Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(id);
        if (type == null || type.equipOptions().length == 0) return "You cannot wear that item.";
        if (!type.genderSupported(p.getAppearence().isMale())) return "That item does not support your current character model.";
        String requirement = Native950EquipmentActions.missingRequirementsFromXp(type.requirements, p.getSkills()::getXp);
        if (requirement != null) return requirement;
        String quest = Native950QuestHooks.equipRefusal(p, id);
        if (quest != null) return quest;
        String crafted = Native950NecromancyCrafted.equipRefusal(p, id); // SKILLS11P2 necromancy: crafted-once gear equipped from the bank
        if (crafted != null) return crafted;
        if (!p.getControlerManager().canEquip(type.slot, id)) return "You cannot equip that item here.";
        int amount = !type.stackable || modified ? 1 : Math.min(Math.max(1, requested), source.getAmount());
        Item[] worn = p.getEquipment().getItems().getItems().clone();
        Set<Integer> conflicts = new LinkedHashSet<>();
        for (int conflict : type.conflictSlots()) conflicts.add(conflict);
        for (int w = 0; w < worn.length; w++) {
            if (worn[w] == null) continue;
            Native950EquipmentTypes.Type existing = Native950EquipmentTypes.resolve(worn[w].getId());
            if (existing == null) return "Your equipped item has no valid current-cache definition.";
            for (int conflict : existing.conflictSlots()) if (conflict == type.slot) conflicts.add(w);
        }
        Item merged = null;
        Item current = type.slot < worn.length ? worn[type.slot] : null;
        if (current != null && current.getId() == id && type.stackable && !modified && Native950ItemState.capture(current).isEmpty()) {
            long room = (long) Integer.MAX_VALUE - current.getAmount();
            if (room <= 0) return "You cannot wear any more of that item.";
            amount = (int) Math.min(amount, room);
            merged = new Item(id, current.getAmount() + amount);
            conflicts.remove(type.slot);
        }
        List<Item> displaced = new ArrayList<>();
        for (int w : conflicts) {
            Item out = worn[w];
            if (out == null) continue;
            ItemDefinitions definition = Native950CacheItems.definition(out.getId());
            if (!Native950EquipmentActions.cacheAllowsRemoval(definition)) return "This equipment requires its own removal action.";
            if (!Native950ItemState.supported(out)) return "Your worn item's stored state cannot be banked yet.";
            if (!Native950Banking.bankable(definition)) return (definition == null ? "Your worn item" : definition.getName()) + " cannot be banked; remove it first.";
            if (!p.getControlerManager().canRemoveEquip(w, out.getId())) return "You cannot remove that equipment here.";
            displaced.add(out);
        }
        // Stage the bank: take the source, then return every displaced item.
        List<Item> next = new ArrayList<>(java.util.Arrays.asList(rows));
        Item wornItem;
        if (amount >= source.getAmount()) {
            wornItem = modified ? source : new Item(id, source.getAmount());
            boolean leavePlaceholder = p.getBank().isLeavePlaceHolders();
            if (modified && leavePlaceholder) for (int i = 0; i < rows.length; i++)
                if (i != slot && rows[i].getId() == id && Native950ItemState.capture(rows[i]).isEmpty()) { leavePlaceholder = false; break; }
            if (leavePlaceholder) next.set(slot, new Item(id, 0)); else next.remove(slot);
        } else {
            next.set(slot, new Item(id, source.getAmount() - amount));
            wornItem = new Item(id, amount);
        }
        if (merged != null) wornItem = merged;
        for (Item out : displaced) {
            boolean stateful = !Native950ItemState.capture(out).isEmpty();
            int at = -1;
            for (int i = 0; i < next.size(); i++) {
                Item r = next.get(i);
                if (r.getId() != out.getId()) continue;
                if (stateful ? r.getAmount() == 0 : Native950ItemState.capture(r).isEmpty()) { at = i; break; }
            }
            if (at >= 0) {
                long total = (long) next.get(at).getAmount() + out.getAmount();
                if (total > Integer.MAX_VALUE) return "Your bank cannot hold any more of your worn " + name(out.getId()) + ".";
                next.set(at, stateful ? out : new Item(out.getId(), (int) total));
            } else {
                if (next.size() >= Bank.MAX_BANK_SIZE) return "Your bank is too full to hold your worn " + name(out.getId()) + ".";
                next.add(stateful ? out : new Item(out.getId(), out.getAmount()));
            }
        }
        // Controller hooks may move/replace items; no old bank or equipment snapshot may overwrite those changes.
        if (Native950Skilling.containers(p) != containers || !containers.ownsInventory(p) || !p.isActive() || p.hasFinished()
                || p.isDead() || p.isLocked() || p.hasTeleported() || p.getNextWorldTile() != null || !position.matches(p)
                || p.isNative950ForceMovementActive() || Boolean.TRUE.equals(p.getTemporaryAttributtes().get("teleporting"))
                || p.getRealChannel() == null || !p.getRealChannel().isActive()
                || !sameReferences(originalBank, p.getBank().bankTabs[0])
                || !sameReferences(originalInventory, p.getInventory().items.getItems())
                || !sameReferences(originalEquipment, p.getEquipment().getItems().getItems())
                || !beforeBank.same(containers.bankSnapshot()) || !beforeInventory.same(containers.inventorySnapshot())
                || !beforeEquipment.same(containers.equipmentSnapshot())) return "Your items changed before they could be equipped.";
        // Controller hooks can also change skill levels, quest state or the character model without touching items.
        if (!type.genderSupported(p.getAppearence().isMale())) return "That item does not support your current character model.";
        requirement = Native950EquipmentActions.missingRequirementsFromXp(type.requirements, p.getSkills()::getXp);
        if (requirement != null) return requirement;
        quest = Native950QuestHooks.equipRefusal(p, id); if (quest != null) return quest;
        crafted = Native950NecromancyCrafted.equipRefusal(p, id); if (crafted != null) return crafted;
        p.getBank().bankTabs = new Item[][]{next.toArray(new Item[0])};
        for (int w : conflicts) p.getEquipment().getItems().set(w, null);
        p.getEquipment().getItems().set(type.slot, wornItem);
        int placed = -1;
        for (Item out : displaced) {
            boolean wasBanked = false;
            for (Item previous : originalBank) if (Native950BankTabs.sameRow(previous,out) || previous.getId()==out.getId()&&previous.getAmount()==0) { wasBanked = true; break; }
            if (wasBanked) continue;
            Native950BankTabs.assign(p,out,sourceTab);
            for (int i = 0; i < next.size(); i++) if (Native950BankTabs.sameRow(next.get(i),out)) { placed = i; break; }
        }
        if (placed >= 0) Native950BankTabs.place(p, placed, placed, sourceTab);
        p.getAppearence().generateAppearenceData();
        Native950MeleeGear.refreshLifeBonus(p);
        return null;
    }
    private static boolean sameReferences(Item[] before, Item[] after) {
        if (before.length != after.length) return false;
        for (int i = 0; i < before.length; i++) if (before[i] != after[i]) return false;
        return true;
    }
    private static String name(int id) { ItemDefinitions d = Native950CacheItems.definition(id); return d == null ? "item" : d.getName(); }

    /** Withdraw into the beast of burden (517:64 selected, 45139 = 1; wiki "Items can be withdrawn directly to ... beast of burden"). */
    private void withdrawToFamiliar(Native950Actions.InterfaceAction a) {
        Item row = claimedBankRow(a);
        if (row == null) { reject.accept("The item in that slot has changed"); refresh.run(); publishFamiliar(); return; }
        withdrawToFamiliar(a.slot(), amountFor(a.option(), row.getAmount()));
    }
    private void withdrawToFamiliar(int slot, int requestedAmount) {
        Item[] current = player.getBank().bankTabs[0];
        Item row = slot >= 0 && slot < current.length ? current[slot] : null;
        if (row == null) { reject.accept("The item in that slot has changed"); refresh.run(); publishFamiliar(); return; }
        if (familiarCapacity() <= 0) { destination = TO_BACKPACK; channel.write(Native950Packets.varbitSmall(DESTINATION_VARBIT, TO_BACKPACK));
            reject.accept("You no longer have a beast of burden with you"); refresh.run(); return; }
        if (row.getAmount() <= 0) { reject.accept("That is a bank placeholder; deposit the item to fill it"); refresh.run(); return; }
        String refusal = Native950FamiliarStorage.refusal(player, row);
        if (refusal != null) { reject.accept(refusal); refresh.run(); publishFamiliar(); return; }
        Native950ItemCatalog.Entry type = containers.itemType(row.getId());
        if (type == null) { reject.accept("That item is missing from the current cache"); refresh.run(); return; }
        List<Item> held = Native950FamiliarStorage.live(player);
        int free = familiarCapacity() - held.size();
        long requested = Math.min((long) requestedAmount, row.getAmount());
        int moved;
        int stack = -1;
        if (type.stackable) for (int i = 0; i < held.size(); i++) if (held.get(i).getId() == row.getId()) { stack = i; break; }
        if (type.stackable) {
            if (stack < 0 && free <= 0) { reject.accept("Your familiar cannot carry any more"); refresh.run(); return; }
            long room = stack < 0 ? Integer.MAX_VALUE : (long) Integer.MAX_VALUE - held.get(stack).getAmount();
            moved = (int) Math.min(requested, room);
        } else moved = (int) Math.min(requested, Math.max(0, free));
        if (moved <= 0) { reject.accept("Your familiar cannot carry any more"); refresh.run(); return; }
        // Commit: bank row first (placeholder per the toggle), then the familiar.
        Item[] rows = player.getBank().bankTabs[0];
        if (moved >= row.getAmount()) {
            if (player.getBank().isLeavePlaceHolders()) rows[slot] = new Item(row.getId(), 0);
            else { Item[] next = new Item[rows.length - 1]; System.arraycopy(rows, 0, next, 0, slot);
                System.arraycopy(rows, slot + 1, next, slot, rows.length - slot - 1); player.getBank().bankTabs = new Item[][]{next}; }
        } else rows[slot] = new Item(row.getId(), row.getAmount() - moved);
        if (type.stackable) {
            if (stack < 0) held.add(new Item(row.getId(), moved)); else held.set(stack, new Item(row.getId(), held.get(stack).getAmount() + moved));
        } else for (int i = 0; i < moved; i++) held.add(new Item(row.getId(), 1));
        player.sendMessage("Your familiar now carries " + moved + " x " + type.name + ".");
        publishFamiliar(); refresh.run();
    }

    /** The beast of burden column 517:35 (container 530): Deposit-1/5/10/lastX/All into the bank. */
    private void familiarDeposit(Native950Actions.InterfaceAction a) {
        List<Item> held = Native950FamiliarStorage.live(player);
        int slot = a.slot();
        if (a.option() < 1 || a.option() > 7 && a.option() != 10) { publishFamiliar(); return; }
        if (a.option() == 10) { if (slot >= 0 && slot < held.size()) player.sendMessage(com.rs.utils.data.parsers.items.ItemExaminesDataParser.getExamine(held.get(slot))); return; }
        if (slot < 0 || slot >= held.size() || (a.itemId() != held.get(slot).getId() && a.itemId() != -1)) {
            reject.accept("The item in that slot has changed"); publishFamiliar(); refresh.run(); return; }
        cancelInput.run();
        int id = held.get(slot).getId();
        if (a.option() == 6) { // BIG8P2: Deposit-X from the beast of burden column
            Item selected = held.get(slot);
            if (!Native950ItemState.supported(selected)) { reject.accept("That item's stored state cannot be deposited yet"); publishFamiliar(); return; }
            Item before = Native950ItemState.copy(selected);
            Native950BankHooks.prompt(player, Native950BankHooks.Kind.FAMILIAR_COLUMN, "How many would you like to deposit?", amount -> {
                List<Item> now = Native950FamiliarStorage.live(player);
                if (!available.getAsBoolean() || slot >= now.size() || !Native950BankHooks.sameSelection(now.get(slot), selected, before)) { publishFamiliar(); refresh.run(); return; }
                Native950BankHooks.rememberX(player, amount);
                familiarDeposit(slot, id, amount);
            });
            return;
        }
        familiarDeposit(slot, id, amountFor(a.option(), held.get(slot).getAmount()));
    }
    private void familiarDeposit(int slot, int id, long requested) {
        List<Item> held = Native950FamiliarStorage.live(player);
        long remaining = requested;
        int moved = 0;
        for (int pass = 0; pass < 2 && remaining > 0; pass++)
            for (int i = pass == 0 ? slot : 0; i < held.size() && remaining > 0; i++) {
                if (pass == 1 && i == slot) continue;
                Item entry = held.get(i);
                if (entry == null || entry.getId() != id) continue;
                int take = (int) Math.min(remaining, entry.getAmount());
                Native950Containers.Result result = containers.receiveBankItem(new Item(id, take));
                if (result.moved == 0) { if (moved == 0) reject.accept(result.reason); remaining = 0; break; }
                moved += take; remaining -= take;
                if (take >= entry.getAmount()) held.set(i, null); else held.set(i, new Item(id, entry.getAmount() - take));
                if (pass == 0) break;
            }
        held.removeIf(java.util.Objects::isNull);
        if (moved > 0) player.sendMessage("Deposited " + moved + " x " + name(id) + " from your familiar.");
        publishFamiliar(); refresh.run();
    }

    /** Backpack op 8 while banking: the item's own Wear/Wield or Eat/Drink (script 14419 label). */
    private void backpackUse(Native950Actions.InterfaceAction a) {
        int slot = a.slot(), id = a.itemId();
        Item item = slot >= 0 && slot < 28 ? player.getInventory().items.get(slot) : null;
        if (item == null || item.getId() != id || changedInventorySlots.contains(slot)) { reject.accept("The item in that slot has changed"); refresh.run(); return; }
        Native950EquipmentTypes.Type type = Native950EquipmentTypes.resolve(id);
        if (type != null && type.equipOptions().length > 0) {
            Native950EquipmentActions.Result result = Native950EquipmentActions.equip(player, containers, slot, id, type.equipOptions()[0]);
            if (!result.accepted) reject.accept(result.reason); else observeEquipment.test("Equipped");
            refresh.run(); return;
        }
        String option = option(id);
        if ("Eat".equalsIgnoreCase(option)) {
            Native950Food.Result result = Native950Food.eat(player, containers, slot, id);
            if (!result.accepted) reject.accept(result.reason);
        } else if ("Drink".equalsIgnoreCase(option)) {
            Native950Potions.Result result = Native950Potions.drink(player, containers, slot, id);
            if (!result.accepted) reject.accept(result.reason);
        } else reject.accept("That item action is not available here");
        refresh.run();
    }
    private static String option(int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null || d.inventoryOptions == null) return null;
        for (String o : d.inventoryOptions) if ("Eat".equalsIgnoreCase(o) || "Drink".equalsIgnoreCase(o)) return o;
        return null;
    }

    /** Worn equipment shown in the bank (517:28, 8471 bank case). */
    private void worn(Native950Actions.InterfaceAction a) {
        int slot = a.slot();
        Item item = slot >= 0 && slot < Native950Containers.EQUIPMENT_SIZE ? player.getEquipment().getItems().get(slot) : null;
        if (item == null || item.getId() != a.itemId()) { reject.accept("The equipment in that slot has changed"); refresh.run(); return; }
        cancelInput.run();
        switch (a.option()) {
            case 1: { // Remove to bank
                String refusal = depositWorn(player, slot);
                if (refusal != null) reject.accept(refusal); else observeEquipment.test("Deposited");
                refresh.run(); return;
            }
            case 7: { // Remove to inventory
                Native950EquipmentActions.Result result = Native950EquipmentActions.remove(player, containers, slot, item.getId());
                if (!result.accepted) reject.accept(result.reason); else observeEquipment.test("Removed");
                refresh.run(); return;
            }
            case 10:
                player.sendMessage(com.rs.utils.data.parsers.items.ItemExaminesDataParser.getExamine(item));
                return;
            default:
                reject.accept("That equipment action is not available here");
        }
    }

    /** One worn slot into the bank (the whole stack), with the same checks as Deposit worn items. */
    static String depositWorn(Player p, int slot) {
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers == null || !containers.ownsInventory(p)) return "You cannot use that bank right now.";
        if (slot < 0 || slot >= Native950Containers.EQUIPMENT_SIZE) return "You are not wearing anything there.";
        Item item = p.getEquipment().getItems().get(slot);
        if (item == null) return "You are not wearing anything there.";
        ItemDefinitions definition = Native950CacheItems.definition(item.getId());
        if (!Native950ItemState.supported(item)) return "Your worn item's stored state cannot be banked yet.";
        if (!Native950Banking.bankable(definition)) return (definition == null ? "That item" : definition.getName()) + " cannot be banked.";
        if (!Native950EquipmentActions.cacheAllowsRemoval(definition)) return "This equipment requires its own removal action.";
        Native950Containers.EquipmentBankChange change = containers.prepareEquipmentDeposit();
        if (!p.getControlerManager().canRemoveEquip(slot, item.getId())) return "You cannot remove that equipment here.";
        Native950Containers.Result included = change.include(slot);
        if (included.moved == 0) return included.reason;
        if (Native950Skilling.containers(p) != containers || !containers.ownedBy(p))
            return "The equipment changed before it could be banked.";
        Native950Containers.Result committed = change.commit();
        if (committed.moved == 0) return committed.reason;
        p.getAppearence().generateAppearenceData();
        Native950MeleeGear.refreshLifeBonus(p);
        return null;
    }

    /**
     * Deposit coin pouch (517:48, script 8915 predicts container 623 -> bank): the whole pouch into the bank's coin
     * stack, bounded by the stack limit; the pouch is debited only after the bank took the coins.
     */
    private void depositPouch() {
        String refusal = depositPouch(player);
        if (refusal != null) reject.accept(refusal);
        refresh.run(); observePouch.run();
    }

    /** The money pouch into the bank's coin stack (bank 517:48 and deposit box 11:14); null on success, else the refusal. */
    static String depositPouch(Player player) {
        long total = Native950MoneyPouch.total(player); // COINS64: the pouch is long; the bank stack stays int
        if (total <= 0) return "Your money pouch is empty";
        if (!player.getControlerManager().processMoneyPouch()) return "You cannot use your money pouch here";
        if (Native950MoneyPouch.total(player) != total) return "Your money pouch changed before the coins could be deposited";
        Native950Containers containers = Native950Skilling.containers(player);
        if (containers == null || !containers.ownsInventory(player)) return "You cannot use your bank right now";
        long room = Integer.MAX_VALUE;
        for (Item row : player.getBank().bankTabs[0]) if (row.getId() == COINS && Native950ItemState.capture(row).isEmpty()) room = (long) Integer.MAX_VALUE - row.getAmount();
        int moved = (int) Math.min(total, room);
        if (moved <= 0) return "Your bank cannot hold any more coins";
        Native950Containers.Result result = containers.receiveBankItem(new Item(COINS, moved));
        if (result.moved == 0) return result.reason;
        player.setMoneyPouchValue(total - moved);
        player.sendMessage(String.format(Locale.US, "%,d", moved) + (moved == 1 ? " coin has" : " coins have") + " been deposited from your money pouch.");
        return null;
    }

    /** Mode number for item-on-object on a bank booth, bank chest or deposit box (free after 1-24, 60, 61, 70, 71). */
    public static final int USE_ON_BANK_MODE = 72;

    /**
     * Wiki ("Bank", Depositing items): "Players may also 'use' an item on a bank booth, deposit box, or bank NPC to
     * deposit the item directly." Bank booths/counters carry the cache op "Bank", deposit boxes "Deposit", bank
     * chests are named so.
     */
    public static boolean depositTarget(com.rs.game.WorldObject object) {
        if (object == null) return false;
        try {
            com.rs.cache.loaders.ObjectDefinitions d = object.getDefinitions();
            if (d == null) return false;
            String name = d.name == null ? "" : d.name.toLowerCase(Locale.ROOT);
            if (Native950Bankers.isBankObject(object)) return true;
            if (name.contains("deposit box") && d.options != null) for (String op : d.options) if ("Deposit".equals(op)) return true;
            return name.equals("bank chest") || object.getId() == Native950ActionRouter.BANK_CHEST_ID;
        } catch (RuntimeException unavailable) { return false; }
    }

    /**
     * The used item is deposited: "If the player's inventory only contains one of that item, it is deposited without a
     * prompt. Otherwise, the player is prompted to choose the quantity they wish to deposit" (BIG8P2: the prompt).
     */
    public static void depositUsed(Player p, int slot, int itemId) {
        Item item = slot >= 0 && slot < 28 ? p.getInventory().items.get(slot) : null;
        if (item == null || item.getId() != itemId) { p.sendMessage("The selected item has changed."); return; }
        if (!Native950ItemState.supported(item)) { p.sendMessage("That item's stored state cannot be deposited yet."); return; }
        int total = 0;
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == itemId) total = (int) Math.min((long) total + i.getAmount(), Integer.MAX_VALUE);
        if (total > 1) {
            Item before = Native950ItemState.copy(item);
            Native950BankHooks.prompt(p, Native950BankHooks.Kind.USED_ON_BANK, "How many would you like to deposit?", amount -> {
                Item still = p.getInventory().items.get(slot);
                if (!Native950BankHooks.sameSelection(still, item, before)) { p.sendMessage("The selected item has changed."); return; }
                Native950BankHooks.rememberX(p, amount);
                depositCounted(p, slot, itemId, amount);
            });
            return;
        }
        depositCounted(p, slot, itemId, 1);
    }
    private static void depositCounted(Player p, int slot, int itemId, int amount) {
        long before = 0;
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == itemId) before += i.getAmount();
        if (!Native950Banking.deposit(p, p.getBank(), slot, amount, false, 14)) return;
        long after = 0;
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == itemId) after += i.getAmount();
        long moved = before - after;
        if (moved > 0) p.sendMessage("You deposit " + (moved > 1 ? moved + " x " : "your ") + name(itemId) + " into your bank.");
    }

    /**
     * The native drag script predicts an exchange on an occupied bank item, a deposit of the selected slot into
     * a gap/tab/empty slot, or a swap within the backpack. Claims contain the actors after that prediction.
     * Returns the message to show, or null.
     */
    static String backpackDrag(Player p, Native950Actions.DragAction d) {
        Native950Containers containers = Native950Skilling.containers(p);
        if (containers == null || !containers.ownsInventory(p)) return "You cannot use that bank right now.";
        int from = d.sourceSlot();
        Item source = from >= 0 && from < 28 ? p.getInventory().items.get(from) : null;
        if (d.targetComponentId() == BACKPACK) {
            int to = d.targetSlot();
            if (to < 0 || to >= 28 || to == from) return null;
            Item target = p.getInventory().items.get(to);
            int sourceId = source == null ? -1 : source.getId(), targetId = target == null ? -1 : target.getId();
            // 1616 -> 3902 swaps client actors before the native drag packet is written.
            boolean post = targetId == d.sourceItemId() && sourceId == d.targetItemId();
            if (!post) return "The item in that slot has changed.";
            Native950Containers.Result swapped = containers.swap(from, sourceId, to, targetId);
            return swapped.moved == 0 ? swapped.reason : null;
        }
        if (source == null) return "The item in that slot has changed.";
        int bankedId = depositId(source, containers);
        if (bankedId < 0) return "That item cannot be banked.";
        Item[] before = p.getBank().bankTabs[0];
        int component = d.targetComponentId(), at = d.targetSlot(), tab;
        boolean tabDrop = Native950BankTabs.isTabDropTarget(component);
        if (tabDrop) {
            tab = Native950BankTabs.dropTab(p, component, at);
            if (tab < 0 || d.targetItemId() != -1) return "You cannot place an item there.";
        } else if (component == ITEMS) {
            if (at < 0 || at >= Bank.MAX_BANK_SIZE) return "You cannot place an item there.";
            Item target = at < before.length ? before[at] : null;
            if (target != null && target.getAmount() > 0 && !(target.getId() == bankedId
                    && Native950ItemState.capture(source).isEmpty() && Native950ItemState.capture(target).isEmpty()))
                return exchange(p, containers, d, source, target, bankedId);
            // 3969 -> 2347 -> 14363 updates a newly filled bank actor before sending the drag.
            if (d.targetItemId() != bankedId) return "The item in that slot has changed.";
            at = Math.min(at, before.length);
            tab = Native950BankTabs.insertionTab(p, at);
        } else if (component == Native950BankTabs.GAPS) {
            if (at < 0 || at > before.length || d.targetItemId() != -1) return "You cannot place an item there.";
            tab = Native950BankTabs.insertionTab(p, at);
        } else return "You cannot place an item there.";
        Native950ItemState sourceState = Native950ItemState.capture(source);
        long room = Integer.MAX_VALUE;
        if (sourceState.isEmpty()) for (Item row : before) if (row != null && row.getId() == bankedId && Native950ItemState.capture(row).isEmpty())
            room = Math.min(room, (long) Integer.MAX_VALUE - row.getAmount());
        int predictedSource = room >= source.getAmount() ? -1 : source.getId();
        if (d.sourceItemId() != predictedSource) return "The item in that slot has changed.";
        if (!Native950Banking.deposit(p, p.getBank(), from, source.getAmount(), false, 14)) return null; // refused with its own message
        Item[] rows = p.getBank().bankTabs[0];
        // A deposit can refill a placeholder, be normalised from a note, or be sorted into the viewed tab.
        // Find the row whose quantity actually grew instead of moving whichever item now happens to be last.
        int deposited = depositedRow(before, rows, sourceState);
        if (deposited < 0) return null;
        if (tabDrop) return Native950BankTabs.placeInTab(p, deposited, tab);
        // Existing stacks and placeholders keep their established positions on a grid drop.
        boolean existed = false;
        for (Item row : before) if (row != null && row.getId() == rows[deposited].getId()
                && (row.getAmount() == 0 || Native950ItemState.capture(row).equals(sourceState))) { existed = true; break; }
        if (!existed) Native950BankTabs.place(p, deposited, at, tab);
        return null;
    }

    static int depositId(Item source, Native950Containers containers) {
        int id = source.getId();
        ItemDefinitions definition = Native950CacheItems.definition(id);
        if (!Native950Banking.bankable(definition) || containers.itemType(id) == null) return -1;
        if (!Native950ItemState.capture(source).isEmpty() && definition.noted) return -1;
        for (int depth = 0; definition.noted; depth++) {
            if (depth >= 16) return -1;
            id = definition.certId;
            definition = Native950CacheItems.definition(id);
            if (!Native950Banking.bankable(definition) || containers.itemType(id) == null) return -1;
        }
        return id;
    }

    private static String exchange(Player p, Native950Containers containers, Native950Actions.DragAction d,
                                   Item source, Item target, int bankedId) {
        Item[] before = p.getBank().bankTabs[0];
        Native950ItemState sourceState = Native950ItemState.capture(source);
        int targetTab = Native950BankTabs.tabOf(p, target);
        boolean existing = false;
        for (Item row : before) if (row.getId() == bankedId && (row.getAmount() == 0
                || Native950ItemState.capture(row).equals(sourceState))) { existing = true; break; }
        int withdrawnId = Native950Banking.withdrawnItemId(p, target);
        Native950Containers.BankInventoryChange change = containers.prepareBankInventoryExchange(
                d.targetSlot(), target.getId(), d.sourceSlot(), source.getId(), bankedId, withdrawnId);
        if (change.result.moved == 0) return change.result.reason;
        if (d.sourceItemId() != change.predictedInventoryId(d.sourceSlot())
                || d.targetItemId() != change.predictedBankId(d.targetSlot())) return "The item in that slot has changed.";
        if (!p.getControlerManager().canDeleteInventoryItem(source.getId(), change.deposited)) return "You cannot bank that item here.";
        if (!p.getControlerManager().canAddInventoryItem(withdrawnId, change.withdrawn)) return "You cannot withdraw that item here.";
        Native950Containers.Result result = change.commit();
        if (result.moved == 0) return result.reason;
        if (!existing) {
            int deposited = depositedRow(before, p.getBank().bankTabs[0], sourceState);
            if (deposited >= 0) Native950BankTabs.place(p, deposited, deposited, targetTab);
        }
        p.getInventory().refresh();
        return null;
    }

    private static int depositedRow(Item[] before, Item[] after, Native950ItemState sourceState) {
        java.util.Map<Integer, Long> amounts = new java.util.HashMap<>();
        for (Item row : before) if (row != null && Native950ItemState.capture(row).equals(sourceState))
            amounts.merge(row.getId(), (long) Math.max(0, row.getAmount()), Long::sum);
        for (int slot = 0; slot < after.length; slot++) {
            Item row = after[slot];
            if (row != null && Native950ItemState.capture(row).equals(sourceState)
                    && row.getAmount() > amounts.getOrDefault(row.getId(), 0L)) return slot;
        }
        return -1;
    }
}
