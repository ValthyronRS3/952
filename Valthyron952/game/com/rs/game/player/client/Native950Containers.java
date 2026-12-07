package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.item.ItemsContainer;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import java.util.Arrays;
import java.util.Objects;

/**
 * Modern container operations on Valthyron's actual Inventory and Bank storage.
 * This deliberately avoids the old UI-emitting methods and unverified 910 item
 * definitions. Selected-cache item IDs carry either ordinary quantities or the
 * fixed Native950ItemState whitelist. Per-instance metadata never stacks or notes;
 * recipes and floor rewards still require ordinary items.
 */
public final class Native950Containers {
    public static final int INVENTORY_SIZE = 28;
    public static final int EQUIPMENT_SIZE = 19;
    private static final int[] EQUIPMENT_KIT = {1277, 1173, 1139};
    private final Player character;
    private final ItemsContainer<Item> inventory;
    private final ItemsContainer<Item> equipment;
    private final Bank bank;
    private final Native950ItemCatalog catalog;
    private final Thread owner;
    private boolean equipmentKitClaimed;

    public Native950Containers(Player player, Native950ItemCatalog catalog) {
        if (!player.isNative950()) throw new IllegalArgumentException("Native character required");
        this.character = player;
        this.inventory = player.getInventory().items;
        this.equipment = player.getEquipment().getItems();
        this.bank = player.getBank();
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.owner = Thread.currentThread();
        validateState();
    }

    /** Development supplies for a newly created, temporary local character. */
    public void seedStarterItems() {
        checkOwner();
        if (!inventory.isEmpty() || !equipment.isEmpty() || bank.bankTabs[0].length != 0) throw new IllegalStateException("Starter items require an empty character");
        requireType(995); requireType(1511); requireType(315);
        inventory.set(0, new Item(995, 1000));
        for (int slot = 1; slot <= 5; slot++) inventory.set(slot, new Item(1511, 1));
        for (int slot = 6; slot <= 10; slot++) inventory.set(slot, new Item(315, 1));
        validateState();
    }

    /** Restore only into a new character, after validating every item before commit. */
    public void restore(Native950Save save) {
        checkOwner(); validateState();
        if (!inventory.isEmpty() || !equipment.isEmpty() || equipmentKitClaimed || bank.bankTabs[0].length != 0)
            throw new IllegalStateException("Restore requires an empty character");
        Item[] nextInventory = restoredItems(save.inventoryIds(), save.inventoryAmounts(), true, save.itemStates(),Native950ItemStates.INVENTORY);
        Item[] nextBank = restoredItems(save.bankIds(), save.bankAmounts(), false, save.itemStates(),Native950ItemStates.BANK);
        Item[] nextEquipment = restoredItems(save.equipmentIds(), save.equipmentAmounts(), true, save.itemStates(),Native950ItemStates.EQUIPMENT);
        for (int slot = 0; slot < nextEquipment.length; slot++) {
            Item item = nextEquipment[slot];
            if (item != null && ((requireType(item.getId()).equipSlot != slot && !Native950RunePouches.emptyWorn(item,slot)) || (!requireType(item.getId()).stackable && item.getAmount() != 1)))
                throw new IllegalArgumentException("Saved equipment does not match its verified wear slot");
        }
        bank.bankTabs = new Item[][] {nextBank};
        publish(inventory,nextInventory);
        publish(equipment,nextEquipment);
        equipmentKitClaimed = save.equipmentKitClaimed();
    }

    public Native950Save saveSnapshot(String username, int x, int y, int plane) {
        checkOwner(); validateState();
        Snapshot carried = inventorySnapshot();
        Snapshot stored = new Snapshot(bank.bankTabs[0], bank.bankTabs[0].length);
        Snapshot worn = equipmentSnapshot();
        return new Native950Save(username, x, y, plane, carried.ids, carried.amounts, stored.ids, stored.amounts,
                worn.ids, worn.amounts, equipmentKitClaimed,null,null,null,null,null,Native950SkillProgress.EMPTY,
                Native950ItemStates.capture(inventory.getItems(),bank.bankTabs[0],equipment.getItems()));
    }

    /** The local banker grants this development kit once per saved character. */
    public Result claimEquipmentKit() {
        checkOwner(); validateState();
        if (equipmentKitClaimed) return Result.CLAIMED;
        for (int id : EQUIPMENT_KIT) {
            Native950ItemCatalog.Entry type = requireType(id);
            if (type.stackable || type.equipSlot < 0) throw new IllegalStateException("Unverified equipment kit item");
        }
        if (emptyCount(inventory.getItems()) < EQUIPMENT_KIT.length) return Result.KIT_FULL;
        Item[] nextInventory = copy(inventory.getItems());
        for (int id : EQUIPMENT_KIT) nextInventory[firstEmpty(nextInventory)] = new Item(id, 1);
        publish(inventory,nextInventory);
        equipmentKitClaimed = true;
        return Result.moved(EQUIPMENT_KIT.length);
    }

    /** Atomic inventory/equipment transaction, with cache conflict slots supplied by the wear service. */
    public Result equip(int inventorySlot, int expectedId) {
        EquipmentChange change = prepareEquip(inventorySlot, expectedId, new int[0]);
        return change.commit();
    }

    public Result unequip(int equipmentSlot, int expectedId) {
        return prepareUnequip(equipmentSlot, expectedId).commit();
    }

    /** Exact equipped ammunition debit, using the same staged identity checks as wearing. */
    boolean consumeEquipment(int slot,int expectedId,int amount) {
        checkOwner();validateState();
        if(slot<0||slot>=EQUIPMENT_SIZE||amount<1)return false;
        EquipmentChange change=new EquipmentChange();Item item=change.nextEquipment[slot];
        if(item==null||item.getId()!=expectedId||item.getAmount()<amount||!ordinaryResource(item))return false;
        change.nextEquipment[slot]=item.getAmount()==amount?null:new Item(expectedId,item.getAmount()-amount);
        change.result=Result.moved(amount);return change.commit().moved==amount;
    }

    /**
     * Exact selected inputs and typed outputs, staged before any controller callback.
     * Modified input instances must be consumed whole; UUIDs remain unique in the resulting character.
     */
    /** A one-shot no-item-change claim for storage-only transactions that still depend on the carried state. */
    EquipmentChange prepareStateCheck() {
        checkOwner();validateState();EquipmentChange change=new EquipmentChange();change.result=Result.moved(1);return change;
    }

    EquipmentChange prepareItemExchange(int[] slots,int[] ids,int[] amounts,Item[] produced) {
        checkOwner();validateState();EquipmentChange change=new EquipmentChange();
        if(slots==null||ids==null||amounts==null||produced==null||(slots.length==0&&produced.length==0)||slots.length>INVENTORY_SIZE
                ||slots.length!=ids.length||slots.length!=amounts.length||produced.length>INVENTORY_SIZE)return change;
        java.util.Set<Integer> selected=new java.util.HashSet<>();
        for(int index=0;index<slots.length;index++) {
            int slot=slots[index],amount=amounts[index];
            if(slot<0||slot>=INVENTORY_SIZE||amount<1||!selected.add(slot))return change.fail(Result.INVALID);
            Item source=change.nextInventory[slot];
            if(source==null||source.getId()!=ids[index]||source.getAmount()<amount)return change.fail(Result.STALE);
            if(!Native950ItemState.capture(source).isEmpty()&&source.getAmount()!=amount)return change.fail(Result.INVALID);
            change.nextInventory[slot]=source.getAmount()==amount?null:new Item(source.getId(),source.getAmount()-amount);
        }
        try {
            for(Item product:produced) {
                if(product==null)return change.fail(Result.INVALID);
                validateItem(product);
                if(!requireType(product.getId()).stackable&&product.getAmount()!=1)return change.fail(Result.INVALID);
                if(!returnEquipment(change.nextInventory,product,slots.length==0?-1:slots[0]))return change.fail(Result.FULL);
            }
            validatePlan(change.nextInventory,change.nextEquipment);
        }catch(IllegalArgumentException|IllegalStateException invalid){return change.fail(Result.INVALID);}
        change.result=Result.moved(1);return change;
    }

    EquipmentChange prepareEquip(int inventorySlot, int expectedId, int[] conflicts) {
        checkOwner(); validateState();
        EquipmentChange change = new EquipmentChange();
        if (inventorySlot < 0 || inventorySlot >= INVENTORY_SIZE) return change.fail(Result.INVALID);
        Item source = inventory.get(inventorySlot);
        if (source == null || source.getId() != expectedId) return change.fail(Result.STALE);
        Native950ItemCatalog.Entry type = requireType(expectedId);
        if (type.equipSlot < 0) return change.fail(Result.NOT_EQUIPMENT);
        int destination = type.equipSlot;
        change.nextInventory[inventorySlot] = null;
        Item previous = change.nextEquipment[destination];
        int amount = source.getAmount();
        if (type.stackable && previous != null && previous.getId() == expectedId) {
            long combined = (long)amount + previous.getAmount();
            if (combined > Integer.MAX_VALUE) return change.fail(Result.FULL);
            amount = (int)combined;
        } else if (previous != null && !returnEquipment(change.nextInventory, previous, inventorySlot)) {
            return change.fail(Result.FULL);
        }
        change.nextEquipment[destination] = null;
        for (int slot : conflicts) {
            if (slot < 0 || slot >= EQUIPMENT_SIZE) return change.fail(Result.INVALID);
            if (slot == destination) continue;
            Item conflict = change.nextEquipment[slot];
            if (conflict != null && !returnEquipment(change.nextInventory, conflict, inventorySlot))
                return change.fail(Result.FULL);
            change.nextEquipment[slot] = null;
        }
        change.nextEquipment[destination] = Native950ItemState.capture(source).materialize(expectedId, amount);
        change.result = Result.moved(source.getAmount());
        return change;
    }

    EquipmentChange prepareUnequip(int slot, int expectedId) {
        checkOwner(); validateState();
        EquipmentChange change = new EquipmentChange();
        if (slot < 0 || slot >= EQUIPMENT_SIZE) return change.fail(Result.INVALID);
        Item source = equipment.get(slot);
        if (source == null || source.getId() != expectedId) return change.fail(Result.STALE);
        if (!returnEquipment(change.nextInventory, source, -1)) return change.fail(Result.FULL);
        change.nextEquipment[slot] = null;
        change.result = Result.moved(source.getAmount());
        return change;
    }

    /** Encounter disarm: preserve exact item state and stage any full-backpack bank transfer together. */
    Result forceUnequip(int slot, int expectedId, java.util.function.ToLongFunction<Item> value) {
        checkOwner(); validateState();
        if (slot < 0 || slot >= EQUIPMENT_SIZE || value == null) return Result.INVALID;
        Item source = equipment.get(slot);
        if (source == null || source.getId() != expectedId) return Result.STALE;
        PresetChange change = new PresetChange(id -> id);
        if (!returnEquipment(change.nextInventory, source, -1)) {
            int least = -1; long leastValue = Long.MAX_VALUE;
            for (int i = 0; i < change.nextInventory.length; i++) {
                Item item = change.nextInventory[i]; if (item == null) continue;
                long cost = Math.max(0L, value.applyAsLong(item));
                if (least < 0 || cost < leastValue) { least = i; leastValue = cost; }
            }
            if (least < 0) return Result.FULL;
            Item banked = change.nextInventory[least];
            boolean modified = !Native950ItemState.capture(banked).isEmpty();
            int target = modified ? placeholder(change.nextBank, banked.getId()) : indexOf(change.nextBank, banked.getId());
            if (target < 0 && change.nextBank.length >= Bank.MAX_BANK_SIZE) return Result.FULL;
            long quantity = (target < 0 ? 0L : change.nextBank[target].getAmount()) + banked.getAmount();
            if (quantity > Integer.MAX_VALUE) return Result.FULL;
            if (target < 0) { target = change.nextBank.length; change.nextBank = Arrays.copyOf(change.nextBank, target + 1); }
            change.nextBank[target] = modified ? Native950ItemState.copy(banked) : new Item(banked.getId(), (int)quantity);
            change.nextInventory[least] = null;
            if (!returnEquipment(change.nextInventory, source, least)) return Result.FULL;
        }
        change.nextEquipment[slot] = null;
        change.result = Result.moved(source.getAmount());
        return change.commit();
    }

    /** Add a validated output to a detached inventory plan; publication remains the plan's responsibility. */
    boolean addPlannedOutput(EquipmentChange plan,Item item) {
        if(plan==null||plan.container!=this||item==null||item.getAmount()<1)return false;
        try {validateItem(item);return returnEquipment(plan.nextInventory,item,-1);}
        catch(IllegalArgumentException|IllegalStateException invalid){return false;}
    }

    private boolean returnEquipment(Item[] carried, Item item, int preferred) {
        Native950ItemCatalog.Entry type = requireType(item.getId());
        // Stackable resources have no per-instance state; never merge away a modified value.
        if(type.stackable&&!Native950ItemState.capture(item).isEmpty())return false;
        int target = type.stackable ? indexOf(carried, item.getId()) : -1;
        if (target >= 0) {
            if(!Native950ItemState.capture(carried[target]).isEmpty())return false;
            long combined = (long)carried[target].getAmount() + item.getAmount();
            if (combined > Integer.MAX_VALUE) return false;
            carried[target] = new Item(item.getId(), (int)combined);
            return true;
        }
        target = preferred >= 0 && carried[preferred] == null ? preferred : firstEmpty(carried);
        if (target < 0) return false;
        carried[target] = Native950ItemState.copy(item);
        return true;
    }

    /**
     * Transfer-only atomic publication for two native characters. Callers finish all policy callbacks first.
     * No callback or packet write occurs between validating both plans and publishing both arrays.
     */
    static boolean commitTogether(EquipmentChange left,EquipmentChange right) {return commitTogether(left,right,0L);}
    /**
     * COINS64: the same publication where exactly {@code coinsIntoPouches} ordinary coins (995) leave the two inventories
     * for the players' money pouches (traded coins arrive in the pouch). Every other value is conserved as before.
     */
    static boolean commitTogether(EquipmentChange left,EquipmentChange right,long coinsIntoPouches) {
        if(!canCommitTogether(left,right,coinsIntoPouches))return false;
        Native950Containers a=left.container,b=right.container;
        publish(a.inventory,left.nextInventory);publish(a.equipment,left.nextEquipment);
        publish(b.inventory,right.nextInventory);publish(b.equipment,right.nextEquipment);
        left.committed=true;right.committed=true;return true;
    }
    /** Read-only preflight; it does not reserve either plan. Commit rechecks every condition. */
    static boolean canCommitTogether(EquipmentChange left,EquipmentChange right) {return canCommitTogether(left,right,0L);}
    static boolean canCommitTogether(EquipmentChange left,EquipmentChange right,long coinsIntoPouches) {
        if(left==null||right==null||left==right||coinsIntoPouches<0)return false;
        Native950Containers a=left.container,b=right.container;
        if(a==b||a.character==b.character||a.inventory==b.inventory||a.equipment==b.equipment||a.bank==b.bank
                ||a.owner!=Thread.currentThread()||b.owner!=Thread.currentThread())return false;
        try {
            if(!a.transferLive()||!b.transferLive()||a.character.getRealChannel()==b.character.getRealChannel()
                    ||!left.fresh()||!right.fresh())return false;
            java.util.Set<java.util.UUID> identities=new java.util.HashSet<>();
            for(Item[] items:new Item[][]{left.nextInventory,left.nextEquipment,a.bank.bankTabs[0],right.nextInventory,right.nextEquipment,b.bank.bankTabs[0]})
                for(Item item:items)if(item!=null){Native950ItemState state=Native950ItemState.capture(item);
                    if(!state.isEmpty()&&!identities.add(state.instanceId()))return false;}
            java.util.Map<TransferValue,Long> after=transferValues(left.nextInventory,left.nextEquipment,right.nextInventory,right.nextEquipment);
            if(coinsIntoPouches>0){TransferValue coins=new TransferValue(new Item(995,1));after.put(coins,after.getOrDefault(coins,0L)+coinsIntoPouches);}
            if(!transferValues(left.beforeInventory,left.beforeEquipment,right.beforeInventory,right.beforeEquipment)
                    .equals(after))return false;
            return true;
        }catch(IllegalArgumentException|IllegalStateException invalid){return false;}
    }
    private boolean transferLive() {
        return character.isNative950()&&character.isActive()&&!character.hasFinished()&&!character.isDead()
                &&character.getRealChannel()!=null&&character.getRealChannel().isActive()
                &&inventory==character.getInventory().items&&equipment==character.getEquipment().getItems()&&bank==character.getBank();
    }
    private static java.util.Map<TransferValue,Long> transferValues(Item[]... arrays) {
        java.util.Map<TransferValue,Long> result=new java.util.HashMap<>();
        for(Item[] items:arrays)for(Item item:items)if(item!=null){TransferValue key=new TransferValue(item);
            result.put(key,result.getOrDefault(key,0L)+item.getAmount());}
        return result;
    }
    private static final class TransferValue {
        final int id;final Native950ItemState state;
        TransferValue(Item item){id=item.getId();state=Native950ItemState.capture(item);}
        @Override public int hashCode(){return id*31+state.hashCode();}
        @Override public boolean equals(Object value){if(!(value instanceof TransferValue))return false;TransferValue other=(TransferValue)value;return id==other.id&&state.equals(other.state);}
    }

    /** Snapshot identity and quantity as well as value, so controller callbacks cannot race a staged exchange. */
    final class EquipmentChange {
        final Native950Containers container=Native950Containers.this;
        final Item[] originalInventory = inventory.getItems().clone(), originalEquipment = equipment.getItems().clone();
        final Item[] beforeInventory = copy(originalInventory), beforeEquipment = copy(originalEquipment);
        final Item[] nextInventory = copy(originalInventory), nextEquipment = copy(originalEquipment);
        Result result = Result.INVALID;
        private boolean committed;
        EquipmentChange fail(Result reason) { result = reason; return this; }
        private boolean fresh() {
            if(committed||result.moved==0||!unchanged(inventory.getItems(),originalInventory,beforeInventory)
                    ||!unchanged(equipment.getItems(),originalEquipment,beforeEquipment))return false;
            validateState();validatePlan(nextInventory,nextEquipment);return true;
        }
        /** Detached future container state with the caller's freshly captured non-container sections. */
        Native950Save previewSave(Native950Save base) {
            checkOwner();
            if(base==null||!base.username().equals(Native950Save.canonicalUsername(character.getUsername())))return null;
            try {
                if(!fresh())return null;
                Snapshot carried=new Snapshot(nextInventory,INVENTORY_SIZE);
                Snapshot stored=new Snapshot(bank.bankTabs[0],bank.bankTabs[0].length);
                Snapshot worn=new Snapshot(nextEquipment,EQUIPMENT_SIZE);
                return new Native950Save(base.username(),base.x(),base.y(),base.plane(),
                        carried.ids,carried.amounts,stored.ids,stored.amounts,worn.ids,worn.amounts,
                        equipmentKitClaimed,base.skills(),base.vitals(),base.settings(),base.appearance(),base.identity(),
                        base.skillProgress(),Native950ItemStates.capture(nextInventory,bank.bankTabs[0],nextEquipment));
            }catch(IllegalArgumentException|IllegalStateException invalid){return null;}
        }
        Result commit() {
            checkOwner();
            if (committed) return Result.STALE;
            if (result.moved == 0) return result;
            if (!unchanged(inventory.getItems(), originalInventory, beforeInventory)
                    || !unchanged(equipment.getItems(), originalEquipment, beforeEquipment)) return Result.STALE;
            validateState();
            try{validatePlan(nextInventory,nextEquipment);}catch(IllegalArgumentException|IllegalStateException invalid){return Result.STALE;}
            publish(inventory,nextInventory);
            publish(equipment,nextEquipment);
            committed = true;
            Native950CombatPreferences.equipmentChanged(character,false);
            return result;
        }
    }

    private static boolean unchanged(Item[] current, Item[] identities, Item[] values) {
        for (int slot = 0; slot < current.length; slot++) {
            if (current[slot] != identities[slot]) return false;
            try { if (!Native950ItemState.same(current[slot],values[slot])) return false; }
            catch (IllegalArgumentException|ClassCastException invalid) { return false; }
        }
        return true;
    }

    private Item[] restoredItems(int[] ids, int[] amounts, boolean backpack,Native950ItemStates states,int container) {
        Item[] result = new Item[ids.length];
        java.util.Set<Integer> stacks = new java.util.HashSet<>();
        for (int slot = 0; slot < ids.length; slot++) {
            if (ids[slot] < 0) continue;
            Native950ItemCatalog.Entry type = requireType(ids[slot]);
            if (backpack && !type.stackable && amounts[slot] != 1)
                throw new IllegalArgumentException("Saved non-stackable item occupies more than one item per slot");
            if (backpack && type.stackable && !stacks.add(ids[slot]))
                throw new IllegalArgumentException("Saved stackable item appears in multiple backpack slots");
            result[slot] = states.at(container,slot).materialize(ids[slot],amounts[slot]);
            if(amounts[slot]>0)validateItem(result[slot]);
        }
        return result;
    }

    public Result deposit(int slot, int expectedId, int requested) {
        return deposit(slot, expectedId, requested, expectedId);
    }

    /** A validated certificate may deposit into its current-cache base item. */
    public Result deposit(int slot, int expectedId, int requested, int bankedId) {
        checkOwner(); validateState();
        requireType(bankedId);
        if (slot < 0 || slot >= INVENTORY_SIZE || requested <= 0) return Result.INVALID;
        Item source = inventory.get(slot);
        if (source == null || source.getId() != expectedId) return Result.STALE;
        if(Native950AncientEffigies.effigy(expectedId))return bankedId==expectedId?depositEffigies(slot,expectedId,requested):Result.INVALID;
        if (!Native950ItemState.capture(source).isEmpty()) {
            if (bankedId != expectedId) return Result.INVALID;
            Item[] stored=bank.bankTabs[0];int target=placeholder(stored,expectedId);
            if(target<0&&stored.length>=Bank.MAX_BANK_SIZE)return Result.FULL;
            Item[] next=stored.clone();if(target<0){target=next.length;next=Arrays.copyOf(next,target+1);}
            next[target]=Native950ItemState.copy(source);
            bank.bankTabs=new Item[][]{next};inventory.set(slot,null);Native950WoodcuttingBox.deposited(character,bankedId);Native950OreBoxStorage.deposited(character,bankedId);return Result.moved(1);
        }
        // The transaction replaces changed rows; keep unrelated live item identities intact.
        Item[] nextBank = bank.bankTabs[0].clone();
        int target = indexOf(nextBank, bankedId);
        if (target < 0 && nextBank.length == Bank.MAX_BANK_SIZE) return Result.FULL;
        int current = target < 0 ? 0 : nextBank[target].getAmount();
        int capacity = (int) Math.min((long) requested, (long) Integer.MAX_VALUE - current);
        if (capacity == 0) return Result.FULL;
        Item[] nextInventory = copy(inventory.getItems());
        // A quantity option applies to all copies of this item, including ordinary
        // non-stackable items distributed over separate backpack slots. Validate
        // the clicked slot first and consume it before the other matching slots.
        int moved = removeFromSlot(nextInventory, slot, capacity);
        for (int i = 0; i < nextInventory.length && moved < capacity; i++) {
            if (i != slot && nextInventory[i] != null && nextInventory[i].getId() == expectedId && ordinaryResource(nextInventory[i]))
                moved += removeFromSlot(nextInventory, i, capacity - moved);
        }
        if (moved == 0) return Result.FULL;
        if (target < 0) { target = nextBank.length; nextBank = Arrays.copyOf(nextBank, target + 1); }
        nextBank[target] = new Item(bankedId, current + moved);
        // Every precondition and arithmetic operation is resolved before commit.
        bank.bankTabs = new Item[][] {nextBank};
        publish(inventory,nextInventory);
        Native950WoodcuttingBox.deposited(character,bankedId);Native950OreBoxStorage.deposited(character,bankedId);
        return Result.moved(moved);
    }

    /** Effigies share a quantity command but retain an independent preference/UUID in each bank row. */
    private Result depositEffigies(int selected,int id,int requested){
        Item[] nextInventory=copy(inventory.getItems()),nextBank=bank.bankTabs[0].clone();int moved=0;
        for(int step=-1;step<INVENTORY_SIZE&&moved<requested;step++){int slot=step<0?selected:step;if(step==selected)continue;Item item=nextInventory[slot];if(item==null||item.getId()!=id||item.getAmount()!=1)continue;int target=placeholder(nextBank,id);if(target<0&&nextBank.length>=Bank.MAX_BANK_SIZE)break;Native950AncientEffigies.initialize(item);if(Native950AncientEffigies.pair(item)<0)return Result.INVALID;if(target<0){target=nextBank.length;nextBank=Arrays.copyOf(nextBank,target+1);}nextBank[target]=item;nextInventory[slot]=null;moved++;}
        if(moved==0)return Result.FULL;bank.bankTabs=new Item[][]{nextBank};publish(inventory,nextInventory);return Result.moved(moved);
    }

    /** Exact read-only capacity preview used for native actor prediction and commit. */
    public int withdrawableAmount(int slot, int expectedId, int requested) {
        return withdrawableAmount(slot, expectedId, requested, expectedId);
    }

    /** Caller validates the current-cache certificate link; capacity belongs to the output identity. */
    public int withdrawableAmount(int slot, int expectedId, int requested, int withdrawnId) {
        checkOwner(); validateState();
        if (slot < 0 || slot >= bank.bankTabs[0].length || requested <= 0) return 0;
        Item source = bank.bankTabs[0][slot];
        if (source.getId() != expectedId) return 0;
        if(!Native950ItemState.capture(source).isEmpty())
            return withdrawnId==expectedId&&firstEmpty(inventory.getItems())>=0?1:0;
        Native950ItemCatalog.Entry type = requireType(withdrawnId);
        int moved = Math.min(requested, source.getAmount());
        Item[] items = inventory.getItems();
        if (!type.stackable) return Math.min(moved, emptyCount(items));
        int target = indexOf(items, withdrawnId);
        if (target < 0) return firstEmpty(items) < 0 ? 0 : moved;
        return (int) Math.min((long) moved, (long) Integer.MAX_VALUE - items[target].getAmount());
    }

    public Result withdraw(int slot, int expectedId, int requested) {
        return withdraw(slot, expectedId, requested, expectedId);
    }

    /** Remove source bank units and publish the same quantity under a verified output identity atomically. */
    public Result withdraw(int slot, int expectedId, int requested, int withdrawnId) {
        return withdraw(slot, expectedId, requested, withdrawnId, false);
    }

    /**
     * As {@link #withdraw(int,int,int,int)}, but a whole-stack removal can leave a zero-amount
     * placeholder at the same slot. The ordinary path compacts the tab, which would delete the
     * slot a placeholder needs and shift every slot after it, so the two are mutually exclusive.
     */
    public Result withdraw(int slot, int expectedId, int requested, int withdrawnId, boolean leavePlaceholder) {
        int moved = withdrawableAmount(slot, expectedId, requested, withdrawnId);
        if (moved == 0) {
            if (slot < 0 || slot >= bank.bankTabs[0].length || requested <= 0) return Result.INVALID;
            if (bank.bankTabs[0][slot].getId() != expectedId) return Result.STALE;
            return Result.FULL;
        }
        Item source = bank.bankTabs[0][slot];
        Native950ItemCatalog.Entry type = requireType(withdrawnId);
        Item[] nextInventory = copy(inventory.getItems());
        boolean modified=!Native950ItemState.capture(source).isEmpty();
        if(modified) nextInventory[firstEmpty(nextInventory)]=Native950ItemState.copy(source);
        else if (type.stackable) {
            int target = indexOf(nextInventory, withdrawnId);
            if (target < 0) target = firstEmpty(nextInventory);
            int current = nextInventory[target] == null ? 0 : nextInventory[target].getAmount();
            nextInventory[target] = new Item(withdrawnId, current + moved);
        } else {
            for (int i = 0; i < moved; i++) nextInventory[firstEmpty(nextInventory)] = new Item(withdrawnId, 1);
        }
        Item[] nextBank = bank.bankTabs[0].clone();
        if (moved == source.getAmount()) {
            if (leavePlaceholder && (!modified || indexOf(nextBank,expectedId)<0)) nextBank[slot] = new Item(expectedId, 0);
            else {
                Item[] compact = new Item[nextBank.length - 1];
                System.arraycopy(nextBank, 0, compact, 0, slot);
                System.arraycopy(nextBank, slot + 1, compact, slot, nextBank.length - slot - 1);
                nextBank = compact;
            }
        } else nextBank[slot] = new Item(expectedId, source.getAmount() - moved);
        bank.bankTabs = new Item[][] {nextBank};
        publish(inventory,nextInventory);
        return Result.moved(moved);
    }

    /**
     * Stage the native bank-grid exchange: deposit only the dragged backpack slot, then withdraw one unnoted
     * non-stackable item or the stack that fits (5786 -> 734). Callers resolve notes and run policy callbacks.
     * Existing deposit stacks and placeholders keep their established bank positions.
     */
    BankInventoryChange prepareBankInventoryExchange(int bankSlot, int expectedBankId, int inventorySlot,
                                                     int expectedInventoryId, int bankedId, int withdrawnId) {
        checkOwner(); validateState();
        BankInventoryChange change = new BankInventoryChange(id -> {
            if (expectedInventoryId != bankedId && id == expectedInventoryId) return bankedId;
            if (withdrawnId != expectedBankId && id == withdrawnId) return expectedBankId;
            return id;
        });
        if (bankSlot < 0 || bankSlot >= change.plan.nextBank.length
                || inventorySlot < 0 || inventorySlot >= INVENTORY_SIZE) return change;
        Item source = change.plan.nextInventory[inventorySlot], target = change.plan.nextBank[bankSlot];
        if (source == null || source.getId() != expectedInventoryId || target.getId() != expectedBankId
                || target.getAmount() <= 0) return change.fail(Result.STALE);
        try {
            requireType(bankedId);
            Native950ItemCatalog.Entry output = requireType(withdrawnId);
            Native950ItemState sourceState = Native950ItemState.capture(source), targetState = Native950ItemState.capture(target);
            if ((!sourceState.isEmpty() && bankedId != expectedInventoryId)
                    || (!targetState.isEmpty() && withdrawnId != expectedBankId)) return change;
            int existing = sourceState.isEmpty() ? indexOf(change.plan.nextBank, bankedId) : placeholder(change.plan.nextBank, bankedId);
            if (existing == bankSlot) return change; // Dropping an ordinary item onto its own stack is a deposit.
            int depositedAmount = source.getAmount();
            if (existing >= 0 && sourceState.isEmpty()) {
                long combined = (long) change.plan.nextBank[existing].getAmount() + depositedAmount;
                if (combined > Integer.MAX_VALUE) return change.fail(Result.FULL);
                depositedAmount = (int) combined;
            }

            // Free the exact dragged slot before measuring capacity; a full backpack can still exchange items.
            change.plan.nextInventory[inventorySlot] = null;
            int destination = output.stackable ? indexOf(change.plan.nextInventory, withdrawnId) : -1;
            int moved;
            if (!targetState.isEmpty()) moved = 1;
            else if (output.stackable) {
                int current = destination < 0 ? 0 : change.plan.nextInventory[destination].getAmount();
                moved = (int) Math.min((long) target.getAmount(), (long) Integer.MAX_VALUE - current);
            } else moved = 1; // 5786:588-597 passes one for an unnoted non-stackable target.
            if (moved <= 0) return change.fail(Result.FULL);
            if (!targetState.isEmpty()) change.plan.nextInventory[inventorySlot] = Native950ItemState.copy(target);
            else if (output.stackable) {
                if (destination < 0) destination = inventorySlot;
                int current = change.plan.nextInventory[destination] == null ? 0 : change.plan.nextInventory[destination].getAmount();
                change.plan.nextInventory[destination] = new Item(withdrawnId, current + moved);
            } else {
                change.plan.nextInventory[inventorySlot] = new Item(withdrawnId, 1);
                for (int i = 1; i < moved; i++) change.plan.nextInventory[firstEmpty(change.plan.nextInventory)] = new Item(withdrawnId, 1);
            }

            int remaining = target.getAmount() - moved;
            boolean leaveTarget = remaining > 0;
            if (remaining == 0 && bank.isLeavePlaceHolders() && bankedId != expectedBankId)
                leaveTarget = targetState.isEmpty() || indexOf(change.plan.nextBank, expectedBankId) < 0;
            Item deposited = sourceState.materialize(bankedId, depositedAmount);
            if (existing >= 0) {
                change.plan.nextBank[existing] = deposited;
                if (leaveTarget) change.plan.nextBank[bankSlot] = new Item(expectedBankId, remaining);
                else {
                    Item[] next = new Item[change.plan.nextBank.length - 1];
                    System.arraycopy(change.plan.nextBank, 0, next, 0, bankSlot);
                    System.arraycopy(change.plan.nextBank, bankSlot + 1, next, bankSlot, change.plan.nextBank.length - bankSlot - 1);
                    change.plan.nextBank = next;
                }
            } else if (leaveTarget) {
                if (change.plan.nextBank.length >= Bank.MAX_BANK_SIZE) return change.fail(Result.FULL);
                Item[] next = new Item[change.plan.nextBank.length + 1];
                System.arraycopy(change.plan.nextBank, 0, next, 0, bankSlot);
                next[bankSlot] = new Item(expectedBankId, remaining);
                next[bankSlot + 1] = deposited;
                System.arraycopy(change.plan.nextBank, bankSlot + 1, next, bankSlot + 2, change.plan.nextBank.length - bankSlot - 1);
                change.plan.nextBank = next;
            } else change.plan.nextBank[bankSlot] = deposited;
            change.plan.validate();
            change.deposited = source.getAmount(); change.withdrawn = moved; change.depositedId = bankedId;
            change.draggedBankSlot = bankSlot;
            // 14362 retains the held actor in placeholder mode even when canonical storage deduplicates its row.
            boolean heldTarget = remaining > 0 || bank.isLeavePlaceHolders() && bankedId != expectedBankId;
            change.predictedBankActor = heldTarget ? expectedBankId : existing >= 0 ? 48447 : bankedId;
            change.result = change.plan.result = Result.moved(moved);
            return change;
        } catch (IllegalArgumentException | IllegalStateException invalid) {
            return change.fail(new Result(0, invalid.getMessage()));
        }
    }

    /**
     * Native bank-to-backpack drop (3968): place one unnoted non-stackable item in the chosen empty slot,
     * or merge a stack/note up to its checked limit. The caller selects an existing matching stack when present.
     */
    BankInventoryChange prepareBankInventoryWithdrawal(int bankSlot, int expectedBankId, int inventorySlot,
                                                       int expectedInventoryId, int withdrawnId) {
        checkOwner(); validateState();
        BankInventoryChange change = new BankInventoryChange(id -> withdrawnId != expectedBankId && id == withdrawnId ? expectedBankId : id);
        if (bankSlot < 0 || bankSlot >= change.plan.nextBank.length
                || inventorySlot < 0 || inventorySlot >= INVENTORY_SIZE) return change;
        Item source = change.plan.nextBank[bankSlot], target = change.plan.nextInventory[inventorySlot];
        if (source.getId() != expectedBankId || source.getAmount() <= 0
                || (target == null ? -1 : target.getId()) != expectedInventoryId) return change.fail(Result.STALE);
        try {
            Native950ItemCatalog.Entry output = requireType(withdrawnId);
            Native950ItemState state = Native950ItemState.capture(source);
            if (!state.isEmpty() && withdrawnId != expectedBankId) return change;
            if (target != null && (!output.stackable || target.getId() != withdrawnId
                    || !Native950ItemState.capture(target).isEmpty())) return change;
            // A drag must not create a second ordinary stack of a stackable inventory item.
            int existing = output.stackable ? indexOf(change.plan.nextInventory, withdrawnId) : -1;
            if (existing >= 0 && existing != inventorySlot) return change;
            int current = target == null ? 0 : target.getAmount();
            int moved = output.stackable ? (int) Math.min((long) source.getAmount(), (long) Integer.MAX_VALUE - current) : 1;
            if (moved <= 0) return change.fail(Result.FULL);
            change.plan.nextInventory[inventorySlot] = state.materialize(withdrawnId, current + moved);
            int remaining = source.getAmount() - moved;
            boolean leaveTarget = remaining > 0 || bank.isLeavePlaceHolders()
                    && (state.isEmpty() || indexOf(change.plan.nextBank, expectedBankId) < 0);
            if (leaveTarget) change.plan.nextBank[bankSlot] = new Item(expectedBankId, remaining);
            else {
                Item[] next = new Item[change.plan.nextBank.length - 1];
                System.arraycopy(change.plan.nextBank, 0, next, 0, bankSlot);
                System.arraycopy(change.plan.nextBank, bankSlot + 1, next, bankSlot, change.plan.nextBank.length - bankSlot - 1);
                change.plan.nextBank = next;
            }
            change.plan.validate();
            change.withdrawn = moved; change.draggedBankSlot = bankSlot;
            change.predictedBankActor = remaining > 0 || bank.isLeavePlaceHolders() ? expectedBankId : 48447;
            change.result = change.plan.result = Result.moved(moved);
            return change;
        } catch (IllegalArgumentException | IllegalStateException invalid) {
            return change.fail(new Result(0, invalid.getMessage()));
        }
    }

    final class BankInventoryChange {
        private final PresetChange plan;
        int deposited, withdrawn;
        private int depositedId;
        private int draggedBankSlot = -1, predictedBankActor = -1;
        Result result = Result.INVALID;
        BankInventoryChange(java.util.function.IntUnaryOperator bankId) { plan = new PresetChange(bankId); }
        private BankInventoryChange fail(Result reason) { result = reason; plan.fail(reason); return this; }
        int predictedInventoryId(int slot) {
            return slot < 0 || slot >= plan.nextInventory.length || plan.nextInventory[slot] == null ? -1 : plan.nextInventory[slot].getId();
        }
        int predictedBankId(int slot) {
            if (slot == draggedBankSlot) return predictedBankActor;
            return slot < 0 || slot >= plan.nextBank.length ? -1 : plan.nextBank[slot].getId();
        }
        Result commit() {
            Result committed = plan.commit(false);
            if (committed.moved > 0 && deposited > 0) {
                Native950WoodcuttingBox.deposited(character, depositedId);
                Native950OreBoxStorage.deposited(character, depositedId);
            }
            return committed;
        }
    }

    /** A preset stores an item selector, never a second economic item or a historical metadata payload. */
    static final class PresetItem {
        final int id,amount;final java.util.UUID instance;
        PresetItem(int id,int amount,java.util.UUID instance){
            if(id<0||id>Native950ItemCatalog.MAX_ITEM_ID||amount<1||(instance!=null&&amount!=1))throw new IllegalArgumentException("Invalid preset selector");
            this.id=id;this.amount=amount;this.instance=instance;
        }
    }
    /** Stage all three containers before policy callbacks; bankId resolves only verified ordinary certificate links. */
    PresetChange preparePresetLoad(PresetItem[] carried,PresetItem[] worn,boolean loadInventory,boolean loadEquipment,
                                  java.util.function.IntUnaryOperator bankId){
        return preparePresetLoad(carried,worn,loadInventory,loadEquipment,bankId,id->new int[0]); // BIG8P2 bankui
    }
    /** BIG8P2 bankui: partial loads - what is missing is reported in {@link PresetChange#missing}; {@code similar} names stand-ins (other potion doses). */
    PresetChange preparePresetLoad(PresetItem[] carried,PresetItem[] worn,boolean loadInventory,boolean loadEquipment,
                                  java.util.function.IntUnaryOperator bankId,java.util.function.IntFunction<int[]> similar){
        return preparePresetLoad(carried,worn,loadInventory,loadEquipment,bankId,similar,true); // BIG8P2 bankui
    }
    /** BIG8P2 bankui: with {@code exact} off ("Exact Matching" unticked) a saved modified item may load another modified item of the same id. */
    PresetChange preparePresetLoad(PresetItem[] carried,PresetItem[] worn,boolean loadInventory,boolean loadEquipment,
                                  java.util.function.IntUnaryOperator bankId,java.util.function.IntFunction<int[]> similar,boolean exact){
        checkOwner();validateState();PresetChange change=new PresetChange(bankId);
        if(carried==null||worn==null||carried.length!=INVENTORY_SIZE||worn.length!=EQUIPMENT_SIZE||(!loadInventory&&!loadEquipment))return change;
        try{
            java.util.List<PresetPool> pool=new java.util.ArrayList<>();
            for(Item item:change.beforeBank)presetAdd(pool,item,true,bankId);
            if(loadInventory){for(Item item:change.beforeInventory)if(item!=null)presetAdd(pool,item,false,bankId);Arrays.fill(change.nextInventory,null);}
            if(loadEquipment){for(Item item:change.beforeEquipment)if(item!=null)presetAdd(pool,item,false,bankId);Arrays.fill(change.nextEquipment,null);}
            if(loadInventory)for(int i=0;i<carried.length;i++)if(carried[i]!=null)change.nextInventory[i]=presetTake(pool,carried[i],-1,bankId,similar,exact,change.missing);
            if(loadEquipment)for(int i=0;i<worn.length;i++)if(worn[i]!=null)change.nextEquipment[i]=presetTake(pool,worn[i],i,bankId,similar,exact,change.missing);
            java.util.List<Item> remaining=new java.util.ArrayList<>();java.util.Set<Integer> ordinaryIds=new java.util.HashSet<>();
            for(PresetPool row:pool)if(row.amount>0&&row.state.isEmpty())ordinaryIds.add(row.id);
            for(PresetPool row:pool){
                if(row.amount>Integer.MAX_VALUE)return change.fail(Result.FULL);
                if(row.amount>0)remaining.add(row.state.materialize(row.id,(int)row.amount));
                else if(row.fromBank&&(row.placeholder||bank.isLeavePlaceHolders())&&ordinaryIds.add(row.id))remaining.add(new Item(row.id,0));
            }
            if(remaining.size()>Bank.MAX_BANK_SIZE)return change.fail(Result.FULL);
            change.nextBank=remaining.toArray(new Item[remaining.size()]);
            change.validate();change.result=Result.moved(1);return change;
        }catch(IllegalArgumentException|IllegalStateException invalid){return change.fail(new Result(0,invalid.getMessage()));}
    }
    private static final class PresetPool{
        final int id;final Native950ItemState state;long amount;boolean fromBank,placeholder;
        PresetPool(int id,Native950ItemState state,long amount,boolean fromBank){this.id=id;this.state=state;this.amount=amount;this.fromBank=fromBank;placeholder=fromBank&&amount==0;}
    }
    private void presetAdd(java.util.List<PresetPool> pool,Item item,boolean stored,java.util.function.IntUnaryOperator bankId){
        Native950ItemState state=Native950ItemState.capture(item);int id=bankId.applyAsInt(item.getId());requireType(id);
        if(!state.isEmpty()&&id!=item.getId())throw new IllegalArgumentException("Modified items cannot become bank notes.");
        if(state.isEmpty())for(PresetPool row:pool)if(row.id==id&&row.state.isEmpty()){
            row.amount+=item.getAmount();row.fromBank|=stored;row.placeholder|=stored&&item.getAmount()==0;return;
        }
        // Existing bank rows keep their slots; only an item returned from inventory/equipment refills a placeholder.
        if(!stored&&!state.isEmpty())for(int i=0;i<pool.size();i++){
            PresetPool empty=pool.get(i);
            if(empty.id==id&&empty.state.isEmpty()&&empty.amount==0&&empty.placeholder){
                PresetPool refill=new PresetPool(id,state,item.getAmount(),empty.fromBank||stored);refill.placeholder=true;
                pool.set(i,refill);return;
            }
        }
        pool.add(new PresetPool(id,state,item.getAmount(),stored));
    }
    /**
     * BIG8P2 bankui (wiki "Bank preset"): "If a stackable item is in the preset but not enough of that item is available, all
     * the items are withdrawn, and a placeholder is left behind. If an item could not be found ... a chatbox message is
     * displayed"; "When an item in the preset is missing, the bank try to find a similar item (such as a different dose
     * potion) to load instead." A modified item is still only ever its exact saved identity.
     */
    private Item presetTake(java.util.List<PresetPool> pool,PresetItem selector,int wornSlot,java.util.function.IntUnaryOperator bankId,
                            java.util.function.IntFunction<int[]> similar,boolean exact,java.util.List<PresetItem> missing){
        Native950ItemCatalog.Entry type=requireType(selector.id);
        if((!type.stackable&&selector.amount!=1)||(wornSlot>=0&&type.equipSlot!=wornSlot))
            throw new IllegalArgumentException("A preset item no longer fits its saved slot.");
        int id=bankId.applyAsInt(selector.id);
        for(PresetPool row:pool)if(row.id==id&&row.amount>0
                &&(selector.instance==null?row.state.isEmpty():selector.instance.equals(row.state.instanceId()))){
            if(!row.state.isEmpty()&&selector.id!=row.id)throw new IllegalArgumentException("Modified items cannot become bank notes.");
            int take=(int)Math.min(row.amount,selector.amount);
            row.amount-=take;
            if(take<selector.amount){missing.add(new PresetItem(selector.id,selector.amount-take,selector.instance));if(row.fromBank)row.placeholder=true;}
            return row.state.materialize(selector.id,take);
        }
        // "Exact Matching" off: "a preset will ignore gizmo details and load the first matching augmented item" (wiki "Bank").
        if(!exact&&selector.instance!=null)for(PresetPool row:pool)if(row.id==id&&row.amount>0&&!row.state.isEmpty()&&selector.id==row.id){
            row.amount-=1;return row.state.materialize(selector.id,1);
        }
        if(selector.instance==null&&selector.id==id)for(int alternative:similar.apply(selector.id)){
            Native950ItemCatalog.Entry other=alternative==selector.id?null:catalog.get(alternative);
            if(other==null||other.stackable!=type.stackable||(wornSlot>=0&&other.equipSlot!=wornSlot))continue;
            for(PresetPool row:pool)if(row.id==alternative&&row.amount>0&&row.state.isEmpty()){
                int take=(int)Math.min(row.amount,selector.amount);row.amount-=take;
                if(take<selector.amount)missing.add(new PresetItem(selector.id,selector.amount-take,null));
                return new Item(alternative,take);
            }
        }
        missing.add(selector);
        return null;
    }
    final class PresetChange{
        final Item[] originalInventory=inventory.getItems().clone(),originalEquipment=equipment.getItems().clone(),originalBank=bank.bankTabs[0].clone();
        final Item[] beforeInventory=copy(originalInventory),beforeEquipment=copy(originalEquipment),beforeBank=copy(originalBank);
        final Item[] nextInventory=copy(originalInventory),nextEquipment=copy(originalEquipment);
        Item[] nextBank=copy(originalBank);Result result=Result.INVALID;private boolean committed;
        /** BIG8P2 bankui: preset items that could not be found (or not in the saved quantity). */
        final java.util.List<PresetItem> missing=new java.util.ArrayList<>();
        final java.util.function.IntUnaryOperator bankId;
        PresetChange(java.util.function.IntUnaryOperator bankId){this.bankId=Objects.requireNonNull(bankId);}
        PresetChange fail(Result result){this.result=result;return this;}
        private void validate(){
            if(nextBank.length>Bank.MAX_BANK_SIZE)throw new IllegalStateException("The bank has no room for the items this preset returns.");
            java.util.Set<java.util.UUID> instances=new java.util.HashSet<>();java.util.Set<Integer> stacks=new java.util.HashSet<>();
            for(int c=0;c<3;c++){
                Item[] rows=c==0?nextInventory:c==1?nextBank:nextEquipment;
                for(int slot=0;slot<rows.length;slot++){Item item=rows[slot];if(item==null){if(c==1)throw new IllegalStateException("Invalid bank slot");continue;}
                    Native950ItemState state=Native950ItemState.capture(item);Native950ItemCatalog.Entry type=requireType(item.getId());
                    if(!state.isEmpty()&&!instances.add(state.instanceId()))throw new IllegalStateException("Duplicate preset item identity");
                    if(c==1){if(state.isEmpty()&&!stacks.add(item.getId()))throw new IllegalStateException("Duplicate bank stack");if(item.getAmount()==0&&state.isEmpty())continue;}
                    validateItem(item);
                    if(c!=1&&!type.stackable&&item.getAmount()!=1)throw new IllegalStateException("Invalid preset quantity");
                    if(c==2&&type.equipSlot!=slot)throw new IllegalStateException("Invalid preset equipment slot");
                }
            }
            if(!values(beforeInventory,beforeBank,beforeEquipment).equals(values(nextInventory,nextBank,nextEquipment)))
                throw new IllegalStateException("Preset item totals changed.");
        }
        private java.util.Map<TransferValue,Long> values(Item[]... arrays){
            java.util.Map<TransferValue,Long> values=new java.util.HashMap<>();
            for(Item[] rows:arrays)for(Item item:rows)if(item!=null&&item.getAmount()>0){
                Native950ItemState state=Native950ItemState.capture(item);int id=bankId.applyAsInt(item.getId());
                if(!state.isEmpty()&&id!=item.getId())throw new IllegalStateException("Invalid modified note");
                TransferValue value=new TransferValue(state.materialize(id,item.getAmount()));
                values.put(value,values.getOrDefault(value,0L)+item.getAmount());
            }
            return values;
        }
        Result commit(){ return commit(true); }
        private Result commit(boolean equipmentChanged){
            checkOwner();if(committed)return Result.STALE;if(result.moved==0)return result;
            if(!transferLive()||bank.bankTabs.length!=1||bank.bankTabs[0].length!=originalBank.length
                    ||!unchanged(inventory.getItems(),originalInventory,beforeInventory)
                    ||!unchanged(equipment.getItems(),originalEquipment,beforeEquipment)
                    ||!unchanged(bank.bankTabs[0],originalBank,beforeBank))return Result.STALE;
            try{validateState();validate();}catch(IllegalArgumentException|IllegalStateException invalid){return Result.STALE;}
            // Retain unchanged bank objects even when earlier withdrawn rows compact its slots.
            for(int i=0;i<nextBank.length;i++)for(Item original:originalBank)if(Native950ItemState.same(original,nextBank[i])){nextBank[i]=original;break;}
            bank.bankTabs=new Item[][]{nextBank};publish(inventory,nextInventory);publish(equipment,nextEquipment);committed=true;
            if(equipmentChanged)Native950CombatPreferences.equipmentChanged(character,true);return result;
        }
    }

    EquipmentBankChange prepareEquipmentDeposit() {
        checkOwner(); validateState(); return new EquipmentBankChange();
    }

    /** Eligible worn slots commit together; refused slots retain their identities and entire quantities. */
    final class EquipmentBankChange {
        final Item[] originalInventory = inventory.getItems().clone(), originalEquipment = equipment.getItems().clone();
        final Item[] originalBank = bank.bankTabs[0].clone();
        final Item[] beforeInventory = copy(originalInventory), beforeEquipment = copy(originalEquipment), beforeBank = copy(originalBank);
        final Item[] nextEquipment = originalEquipment.clone();
        Item[] nextBank = copy(originalBank);
        int movedSlots;
        private boolean committed;
        Result include(int slot) {
            checkOwner();
            if (committed || slot < 0 || slot >= EQUIPMENT_SIZE) return Result.INVALID;
            Item source = beforeEquipment[slot];
            if (source == null || nextEquipment[slot] == null) return Result.STALE;
            requireType(source.getId());
            boolean modified=!Native950ItemState.capture(source).isEmpty();
            int target = modified?placeholder(nextBank,source.getId()):indexOf(nextBank, source.getId());
            if (target < 0 && nextBank.length >= Bank.MAX_BANK_SIZE) return Result.FULL;
            int existing = target < 0 ? 0 : nextBank[target].getAmount();
            long quantity = (long)existing + source.getAmount();
            if (quantity > Integer.MAX_VALUE) return Result.FULL;
            if (target < 0) { target = nextBank.length; nextBank = Arrays.copyOf(nextBank, target + 1); }
            nextBank[target] = modified?Native950ItemState.copy(source):new Item(source.getId(), (int)quantity);
            nextEquipment[slot] = null; movedSlots++;
            return Result.moved(source.getAmount());
        }
        Result commit() {
            checkOwner();
            if (committed) return Result.STALE;
            if (movedSlots == 0) return Result.FULL;
            if (bank.bankTabs.length != 1 || bank.bankTabs[0].length != originalBank.length
                    || !unchanged(inventory.getItems(),originalInventory,beforeInventory)
                    || !unchanged(equipment.getItems(),originalEquipment,beforeEquipment)
                    || !unchanged(bank.bankTabs[0],originalBank,beforeBank)) return Result.STALE;
            validateState();
            // Staging is detached, but an unrelated worn deposit must not invalidate bank actors.
            for (int i = 0; i < originalBank.length; i++)
                if (Native950ItemState.same(originalBank[i], nextBank[i])) nextBank[i] = originalBank[i];
            bank.bankTabs = new Item[][] {nextBank};
            publish(equipment,nextEquipment);
            committed=true;return Result.moved(movedSlots);
        }
    }
    public int depositAll() {
        checkOwner(); validateState();
        Item[] before = copy(inventory.getItems());
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            Item item = inventory.get(slot);
            if (item != null) deposit(slot, item.getId(), Integer.MAX_VALUE);
        }
        int moved = 0;
        for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
            Item after = inventory.get(slot);
            if (before[slot] != null && (after == null || after.getAmount() != before[slot].getAmount())) moved++;
        }
        return moved; // count of changed slots, avoiding a summed quantity overflow
    }

    public Result swap(int from, int sourceId, int to, int targetId) {
        checkOwner(); validateState();
        if (from < 0 || from >= INVENTORY_SIZE || to < 0 || to >= INVENTORY_SIZE || from == to) return Result.INVALID;
        Item source = inventory.get(from), target = inventory.get(to);
        if (source == null || source.getId() != sourceId || (target == null ? -1 : target.getId()) != targetId) return Result.STALE;
        inventory.set(from, target);
        inventory.set(to, source);
        return Result.moved(1);
    }

    /** Dry-run the same910 insertion used by loot and skill rewards. */
    public boolean canReceiveItem(Item item) {
        checkOwner(); validateState();
        if (item == null || item.getAmount() < 1 || item.getCharges() != 0 || item.getAttributes() != null || item.getInventionData() != null) return false;
        Native950ItemCatalog.Entry type = catalog.get(item.getId());
        if (type == null) return false;
        if (type.stackable) {
            int slot = indexOf(inventory.getItems(), item.getId());
            if (slot >= 0 && (long)inventory.get(slot).getAmount() + item.getAmount() > Integer.MAX_VALUE) return false;
        }
        return stagedInventory().add(new Item(item), type.stackable);
    }

    /** Consume all requested resources, or leave the original inventory untouched. */
    public boolean consumeItem(int id, int amount) {
        checkOwner(); validateState();
        if (amount < 1 || catalog.get(id) == null) return false;
        long available = 0;
        for (Item item : inventory.getItems()) if (item != null && item.getId() == id) {
            if(!ordinaryResource(item))return false;available += item.getAmount();
        }
        if (available < amount) return false;
        ItemsContainer<Item> staged = stagedInventory();
        staged.remove(new Item(id, amount));
        publish(inventory,staged.getItems());
        return true;
    }

    /** Use910 ItemsContainer.add on a staged copy; full bags/overflow never consume floor loot. */
    public Result receiveGroundItem(Item item) {
        checkOwner();validateState();
        if (Native950RunePouches.filledState(item)) {
            EquipmentChange plan=prepareStateCheck();
            if (!addPlannedOutput(plan,Native950ItemState.copy(item))) return Result.FULL;
            return plan.commit();
        }
        if(item==null || item.getAmount()<1 || item.getCharges()!=0 || item.getAttributes()!=null)return Result.INVALID;
        Native950ItemCatalog.Entry type=catalog.get(item.getId());
        if(type==null)return Result.INVALID;
        if(type.stackable) {
            int slot=indexOf(inventory.getItems(),item.getId());
            if(slot>=0 && (long)inventory.get(slot).getAmount()+item.getAmount()>Integer.MAX_VALUE)return Result.FULL;
        }
        ItemsContainer<Item> staged=stagedInventory();
        if(!staged.add(new Item(item),type.stackable))return Result.FULL;
        publish(inventory,staged.getItems());
        return Result.moved(item.getAmount());
    }

    /** Atomic ordinary reward delivery directly to bank, including refilling an existing placeholder. */
    public Result receiveBankItem(Item item) {
        checkOwner(); validateState();
        if(!ordinaryResource(item))return Result.INVALID;
        Item[] current=bank.bankTabs[0];
        int target=indexOf(current,item.getId());
        if(target<0&&current.length>=Bank.MAX_BANK_SIZE)return Result.FULL;
        long amount=(long)item.getAmount()+(target<0?0:current[target].getAmount());
        if(amount>Integer.MAX_VALUE)return Result.FULL;
        Item[] next=Arrays.copyOf(current,current.length+(target<0?1:0));
        if(target<0)target=current.length;
        next[target]=new Item(item.getId(),(int)amount);
        bank.bankTabs=new Item[][]{next};
        return Result.moved(item.getAmount());
    }

    /** Machine removal refunds several ordinary stacks together; capacity/overflow refuses the whole batch. */
    Result receiveBankItems(Item[] items) {
        checkOwner();validateState();if(items==null)return Result.INVALID;
        Item[] next=bank.bankTabs[0].clone();long moved=0;
        for(Item item:items){
            if(!ordinaryResource(item))return Result.INVALID;
            int target=indexOf(next,item.getId());
            if(target>=0&&!Native950ItemState.capture(next[target]).isEmpty())return Result.INVALID;
            if(target<0&&next.length>=Bank.MAX_BANK_SIZE)return Result.FULL;
            long amount=(long)item.getAmount()+(target<0?0:next[target].getAmount());
            if(amount>Integer.MAX_VALUE)return Result.FULL;
            if(target<0){target=next.length;next=Arrays.copyOf(next,target+1);}
            next[target]=new Item(item.getId(),(int)amount);moved+=item.getAmount();
        }
        bank.bankTabs=new Item[][]{next};return Result.moved((int)Math.min(Integer.MAX_VALUE,moved));
    }

    /** Replace only a dungeon's bound copies. Surface gear and all metadata remain untouched. */
    Result replaceDungeonBindings(java.util.Set<Integer> boundIds, Item[] created, boolean equip,
                                  java.util.function.IntPredicate mayEquip) {
        checkOwner(); validateState();
        if(boundIds==null||created==null||mayEquip==null)return Result.INVALID;
        Item[] nextInventory=copy(inventory.getItems()),nextEquipment=copy(equipment.getItems());
        for(Item[] rows:new Item[][]{nextInventory,nextEquipment})for(int slot=0;slot<rows.length;slot++)
            if(rows[slot]!=null&&boundIds.contains(rows[slot].getId())){
                if(!ordinaryResource(rows[slot]))return Result.INVALID;
                rows[slot]=null;
            }
        for(Item item:created){
            if(item==null||!boundIds.contains(item.getId())||!ordinaryResource(item))return Result.INVALID;
            Native950ItemCatalog.Entry type=requireType(item.getId());
            if(!type.stackable&&item.getAmount()!=1)return Result.INVALID;
            Native950EquipmentTypes.Type wear=equip&&mayEquip.test(item.getId())?Native950EquipmentTypes.resolve(item.getId()):null;
            boolean fits=wear!=null&&type.equipSlot==wear.slot;
            if(fits){for(int slot:wear.conflictSlots())if(nextEquipment[slot]!=null)fits=false;
                for(Item worn:nextEquipment)if(worn!=null){Native950EquipmentTypes.Type other=Native950EquipmentTypes.resolve(worn.getId());
                    if(other!=null)for(int slot:other.conflictSlots())if(slot==wear.slot)fits=false;}}
            if(fits)nextEquipment[wear.slot]=new Item(item);
            else if(!returnEquipment(nextInventory,item,-1))return Result.FULL;
        }
        publish(inventory,nextInventory);publish(equipment,nextEquipment);
        return Result.moved(1);
    }

    /** Stage all gathering rewards before changing any authoritative slot. */
    public boolean canReceiveItems(Item[] rewards) { return stageRewards(rewards) != null; }

    public boolean receiveItems(Item[] rewards) {
        ItemsContainer<Item> staged = stageRewards(rewards);
        if (staged == null) return false;
        publish(inventory,staged.getItems());
        return true;
    }

    private ItemsContainer<Item> stageRewards(Item[] rewards) {
        checkOwner(); validateState();
        if (rewards == null || rewards.length == 0) return null;
        ItemsContainer<Item> staged = stagedInventory();
        return stageOutputs(staged, rewards) ? staged : null;
    }

    /** Preview production against the same staged910 inventory used for the final commit. */
    public boolean canExchangeItems(Item[] consumed, Item[] produced) {
        return stageExchange(consumed, produced) != null;
    }

    /** Consume resources and add every product atomically, including a completely full backpack. */
    public boolean exchangeItems(Item[] consumed, Item[] produced) {
        ItemsContainer<Item> staged = stageExchange(consumed, produced);
        if (staged == null) return false;
        publish(inventory,staged.getItems());
        return true;
    }

    /** Exact source object, ID and quantity form the claim across controller callbacks. */
    boolean canExchangeSlot(int slot, Item expected, int expectedId, int expectedAmount,
                            int consumedAmount, Item[] produced) {
        return stageSlotExchange(slot, expected, expectedId, expectedAmount, consumedAmount, produced) != null;
    }

    boolean exchangeSlot(int slot, Item expected, int expectedId, int expectedAmount,
                         int consumedAmount, Item[] produced) {
        ItemsContainer<Item> staged = stageSlotExchange(slot, expected, expectedId, expectedAmount, consumedAmount, produced);
        if (staged == null) return false;
        publish(inventory,staged.getItems());
        return true;
    }

    private ItemsContainer<Item> stageSlotExchange(int slot, Item expected, int expectedId,
                                                   int expectedAmount, int consumedAmount, Item[] produced) {
        checkOwner();
        if (slot < 0 || slot >= INVENTORY_SIZE || expected == null || produced == null
                || inventory.get(slot) != expected || expected.getId() != expectedId
                || expected.getAmount() != expectedAmount || consumedAmount < 1 || consumedAmount > expectedAmount
                || !ordinaryResource(expected) || expected.getInventionData() != null) return null;
        validateState();
        ItemsContainer<Item> staged = stagedInventory();
        staged.set(slot, consumedAmount == expectedAmount ? null : new Item(expectedId, expectedAmount - consumedAmount));
        return stageOutputs(staged, produced) ? staged : null;
    }

    /** Two selected ordinary objects are one transaction; duplicates in other slots stay put. */
    boolean exchangePairSlots(int aSlot,Item a,int aId,int aAmount,int bSlot,Item b,int bId,int bAmount,Item[] produced) {
        checkOwner();
        if(aSlot<0||aSlot>=INVENTORY_SIZE||bSlot<0||bSlot>=INVENTORY_SIZE||aSlot==bSlot||produced==null
                ||inventory.get(aSlot)!=a||inventory.get(bSlot)!=b||!ordinaryResource(a)||!ordinaryResource(b)
                ||a.getId()!=aId||b.getId()!=bId||a.getAmount()!=aAmount||b.getAmount()!=bAmount)return false;
        validateState();ItemsContainer<Item> staged=stagedInventory();
        staged.set(aSlot,aAmount==1?null:new Item(aId,aAmount-1));
        staged.set(bSlot,bAmount==1?null:new Item(bId,bAmount-1));
        if(!stageOutputs(staged,produced))return false;
        publish(inventory,staged.getItems());return true;
    }

    private ItemsContainer<Item> stageExchange(Item[] consumed, Item[] produced) {
        checkOwner();
        if (consumed == null || produced == null || consumed.length == 0) return null;
        // A requested ordinary resource must never match a modified instance by ID alone.
        // Refuse before validateState so skill previews return a reason rather than throwing.
        for(Item required:consumed){
            if(!ordinaryResource(required))return null;
            for(Item held:inventory.getItems())
                if(held!=null&&held.getId()==required.getId()&&!ordinaryResource(held))return null;
        }
        validateState();
        ItemsContainer<Item> staged = stagedInventory();
        for (Item item : consumed) {
            if (!ordinaryResource(item)) return null;
            long available = 0;
            for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
                Item held = staged.get(slot);
                if (held != null && held.getId() == item.getId()) available += held.getAmount();
            }
            if (available < item.getAmount()) return null;
            staged.remove(new Item(item));
        }
        return stageOutputs(staged, produced) ? staged : null;
    }

    private boolean stageOutputs(ItemsContainer<Item> staged, Item[] produced) {
        for (Item item : produced) {
            if (!ordinaryResource(item)) return false;
            Native950ItemCatalog.Entry type = catalog.get(item.getId());
            if (type.stackable) {
                long amount = item.getAmount();
                for (int slot = 0; slot < INVENTORY_SIZE; slot++) {
                    Item held = staged.get(slot);
                    if (held != null && held.getId() == item.getId()) amount += held.getAmount();
                }
                if (amount > Integer.MAX_VALUE) return false;
            }
            if (!staged.add(new Item(item), type.stackable)) return false;
        }
        return true;
    }

    private boolean ordinaryResource(Item item) {
        return item != null && item.getId() >= 0 && item.getId() <= Native950ItemCatalog.MAX_ITEM_ID && item.getAmount() > 0
                && item.getCharges() == 0 && item.getAttributes() == null && item.getInventionData() == null && catalog.get(item.getId()) != null;
    }

    /** Exact-slot drop seam; called only by the owner-thread floor-item transaction. */
    boolean ownsInventory(Player player) {
        checkOwner();
        return player != null && inventory == player.getInventory().items;
    }

    boolean removeInventorySlot(int slot, Item expected, int expectedId, int expectedAmount) {
        checkOwner();
        if (slot < 0 || slot >= INVENTORY_SIZE || expected == null
                || inventory.get(slot) != expected || expected.getId() != expectedId || expected.getAmount() != expectedAmount) return false;
        if ((!ordinaryResource(expected) && !Native950RunePouches.filledState(expected)) || expected.getInventionData() != null) return false;
        validateState();
        inventory.set(slot, null);
        return true;
    }

    void restoreInventorySlot(int slot, Item original) {
        checkOwner();
        if (inventory.get(slot) != null) throw new IllegalStateException("Drop rollback slot is occupied");
        inventory.set(slot, original);
    }

    public Native950ItemCatalog.Entry itemType(int id) { checkOwner(); return catalog.get(id); }

    /** Remove empty bank actors in one owner-thread commit without touching occupied stacks. */
    public int removeBankPlaceholders() {
        checkOwner(); validateState();
        Item[] current=bank.bankTabs[0];
        int kept=0; for(Item item:current) if(item.getAmount()>0) kept++;
        if(kept==current.length) return 0;
        Item[] next=new Item[kept]; int at=0;
        for(Item item:current) if(item.getAmount()>0) next[at++]=item;
        bank.bankTabs[0]=next;
        return current.length-kept;
    }

    /** Exact session custody; item contents can change without replacing their containers. */
    boolean ownedBy(Player player) {
        return character==player && inventory==player.getInventory().items
                && equipment==player.getEquipment().getItems() && bank==player.getBank();
    }
    public Snapshot inventorySnapshot() { checkOwner(); return new Snapshot(inventory.getItems(), INVENTORY_SIZE, character); }
    public Snapshot bankSnapshot() { checkOwner(); return new Snapshot(bank.bankTabs[0], Bank.MAX_BANK_SIZE, character); }
    public Snapshot equipmentSnapshot() { checkOwner(); return new Snapshot(equipment.getItems(), EQUIPMENT_SIZE, character); }
    public boolean equipmentKitClaimed() { checkOwner(); return equipmentKitClaimed; }

    private void validateState() {
        if (inventory.getSize() != INVENTORY_SIZE || equipment.getSize() != EQUIPMENT_SIZE
                || bank.bankTabs.length != 1 || bank.bankTabs[0].length > Bank.MAX_BANK_SIZE)
            throw new IllegalStateException("Unexpected modern container shape");
        java.util.Set<java.util.UUID> instances=new java.util.HashSet<>();
        java.util.Set<Integer> bankStacks=new java.util.HashSet<>();
        for(Item[] container:new Item[][]{inventory.getItems(),bank.bankTabs[0],equipment.getItems()})for(Item item:container) {
            if(item==null)continue;
            Native950ItemState state=Native950ItemState.capture(item);
            if(!state.isEmpty()&&!instances.add(state.instanceId()))throw new IllegalStateException("Duplicate item instance");
        }
        for (Item item : inventory.getItems()) {
            if (item == null) continue;
            validateItem(item);
            if (!requireType(item.getId()).stackable && item.getAmount() != 1)
                throw new IllegalStateException("Non-stackable item occupies more than one item per backpack slot");
        }
        for (Item item : bank.bankTabs[0]) {
            if (item == null) throw new IllegalStateException("Modern bank requires compact slots");
            if(Native950ItemState.capture(item).isEmpty()&&!bankStacks.add(item.getId()))
                throw new IllegalStateException("Duplicate ordinary bank stack");
            // A zero-amount bank slot is the placeholder the bank's "leave placeholder" mode writes.
            // It must carry no charges, attributes or invention state, and every other slot stays
            // exactly as strict as before.
            if (item.getAmount() == 0) {
                requireType(item.getId());
                if (item.getCharges() != 0 || item.getAttributes() != null || item.getInventionData() != null)
                    throw new IllegalStateException("Unsupported modern item state");
                continue;
            }
            validateItem(item);
        }
        for (int slot = 0; slot < EQUIPMENT_SIZE; slot++) {
            Item item = equipment.get(slot);
            if (item == null) continue;
            validateItem(item);
            if ((!requireType(item.getId()).stackable && item.getAmount() != 1) || (requireType(item.getId()).equipSlot != slot && !Native950RunePouches.emptyWorn(item,slot)))
                throw new IllegalStateException("Equipment does not match its verified wear slot");
        }
    }

    private void validatePlan(Item[] nextInventory,Item[] nextEquipment) {
        java.util.Set<java.util.UUID> instances=new java.util.HashSet<>();
        for(Item[] items:new Item[][]{nextInventory,bank.bankTabs[0],nextEquipment})for(Item item:items) {
            if(item==null)continue;
            Native950ItemState state=Native950ItemState.capture(item);
            if(!state.isEmpty()&&!instances.add(state.instanceId()))throw new IllegalStateException("Duplicate planned item instance");
            if(item.getAmount()>0)validateItem(item);
        }
    }

    private void validateItem(Item item) {
        Native950ItemCatalog.Entry type=requireType(item.getId());
        if (item.getAmount() < 1 || !Native950ItemState.supported(item)
                || (type.stackable && !Native950ItemState.capture(item).isEmpty()))
            throw new IllegalStateException("Unsupported modern item state");
    }

    private Native950ItemCatalog.Entry requireType(int id) {
        Native950ItemCatalog.Entry type = catalog.get(id);
        if (type == null) throw new IllegalArgumentException("Unverified modern item " + id);
        return type;
    }

    private void checkOwner() {
        if (Thread.currentThread() != owner) throw new IllegalStateException("Containers must be used on their owning world thread");
    }

    /** Detached staging must not retire an untouched slot's live identity or pending exact-source claim. */
    private static void publish(ItemsContainer<Item> target,Item[] next) {
        for(int slot=0;slot<next.length;slot++)if(!Native950ItemState.same(target.get(slot),next[slot]))target.set(slot,next[slot]);
    }
    private ItemsContainer<Item> stagedInventory() {
        ItemsContainer<Item> staged=new ItemsContainer<>(INVENTORY_SIZE,false);
        Item[] detached=copy(inventory.getItems());
        for(int slot=0;slot<detached.length;slot++)staged.set(slot,detached[slot]);
        return staged;
    }
    private static int placeholder(Item[] items,int id) {
        for(int slot=0;slot<items.length;slot++)if(items[slot]!=null&&items[slot].getId()==id
                &&items[slot].getAmount()==0)return slot;
        return -1;
    }
    private static Item[] copy(Item[] source) {
        Item[] result = new Item[source.length];
        for (int i = 0; i < source.length; i++) if (source[i] != null) result[i] = Native950ItemState.copy(source[i]);
        return result;
    }
    private static int indexOf(Item[] items, int id) {
        for (int i = 0; i < items.length; i++) if (items[i] != null && items[i].getId() == id && Native950ItemState.capture(items[i]).isEmpty()) return i;
        return -1;
    }
    private static int removeFromSlot(Item[] items, int slot, int requested) {
        Item item = items[slot];
        int moved = Math.min(item.getAmount(), requested);
        items[slot] = moved == item.getAmount() ? null : new Item(item.getId(), item.getAmount() - moved);
        return moved;
    }
    private static int firstEmpty(Item[] items) {
        for (int i = 0; i < items.length; i++) if (items[i] == null) return i;
        return -1;
    }
    private static int emptyCount(Item[] items) { int count = 0; for (Item item : items) if (item == null) count++; return count; }

    public static final class Snapshot {
        public final int[] ids, amounts;
        private final Native950ItemState[] states;
        private final int sharedGemCounts;
        private final int activeTreeScrimshawSlot;
        private final int dwarvenToolModes;
        private final int[] hallProgress;
        public boolean same(Snapshot other) {
            return other!=null&&Arrays.equals(hallProgress,other.hallProgress)&&dwarvenToolModes==other.dwarvenToolModes&&activeTreeScrimshawSlot==other.activeTreeScrimshawSlot&&sharedGemCounts==other.sharedGemCounts&&Arrays.equals(ids,other.ids)&&Arrays.equals(amounts,other.amounts)&&Arrays.equals(states,other.states);
        }
        /** Derive wire variables from captured item state and the optional captured shared gem-bag display; never later live custody. */
        int[][] itemVariables() {
            int[][] result = new int[ids.length][];
            for (int slot = 0; slot < ids.length; slot++) if (amounts[slot] == 1) {
                if(Native950DivinationHallTooltip.supports(ids[slot])&&states[slot].isEmpty())
                    result[slot]=Native950DivinationHallTooltip.variables(hallProgress,ids[slot]);
                else if (ids[slot] == Native950CraftingGemBags.REGULAR && sharedGemCounts >= 0 && states[slot].isEmpty())
                    result[slot] = Native950CraftingGemTooltip.variables(sharedGemCounts);
                else if (Native950GatheringItemVariables.tree(ids[slot]))
                    result[slot]=Native950GatheringItemVariables.of(states[slot].materialize(ids[slot],amounts[slot]),slot==activeTreeScrimshawSlot);
                else if (Native950GatheringItemVariables.dwarven(ids[slot]))
                    result[slot]=Native950GatheringItemVariables.of(states[slot].materialize(ids[slot],amounts[slot]),false,(dwarvenToolModes>>>((ids[slot]-34518)*2))&3);
                else if (Native950ItemVariables.supports(ids[slot]))
                    result[slot] = Native950ItemVariables.of(states[slot].materialize(ids[slot], amounts[slot]));
            }
            return result;
        }
        public boolean ordinary(int slot){return slot>=0&&slot<states.length&&states[slot].isEmpty();}
        Snapshot detachedCopy(){return new Snapshot(this);}
        private Snapshot(Snapshot source){ids=source.ids.clone();amounts=source.amounts.clone();states=source.states.clone();sharedGemCounts=source.sharedGemCounts;activeTreeScrimshawSlot=source.activeTreeScrimshawSlot;dwarvenToolModes=source.dwarvenToolModes;hallProgress=source.hallProgress==null?null:source.hallProgress.clone();}
        public boolean sameState(Snapshot other,int slot){return other!=null&&slot>=0&&slot<states.length&&slot<other.states.length&&states[slot].equals(other.states[slot]);}
        public boolean sameSlot(Snapshot other,int slot){return other!=null&&slot>=0&&slot<ids.length&&slot<other.ids.length
                &&ids[slot]==other.ids[slot]&&amounts[slot]==other.amounts[slot]&&states[slot].equals(other.states[slot]);}
        private Snapshot(Item[] items, int size) { this(items,size,null); }
        private Snapshot(Item[] items, int size, Player character) {
            ids = new int[size]; Arrays.fill(ids, -1); amounts = new int[size];
            states=new Native950ItemState[size];Arrays.fill(states,Native950ItemState.EMPTY);
            for (int i = 0; i < items.length; i++) if (items[i] != null) { ids[i] = items[i].getId(); amounts[i] = items[i].getAmount();states[i]=Native950ItemState.capture(items[i]); }
            hallProgress=Native950DivinationHallTooltip.capture(character,ids,amounts,states);
            int activeSlot=-1;
            if(character!=null)for(int i=0;i<items.length;i++)if(Native950GatheringItemVariables.active(character,items[i])){activeSlot=i;break;}
            activeTreeScrimshawSlot=activeSlot;
            int modes=0;
            if(character!=null)for(int i=0;i<ids.length;i++)if(amounts[i]==1&&Native950GatheringItemVariables.dwarven(ids[i]))
                modes|=Native950GatheringItemVariables.dwarvenMode(character,ids[i])<<((ids[i]-34518)*2);
            dwarvenToolModes=modes;
            boolean gemBag=false;
            if(character!=null)for(int i=0;i<ids.length;i++)if(ids[i]==Native950CraftingGemBags.REGULAR&&amounts[i]==1&&states[i].isEmpty()){gemBag=true;break;}
            sharedGemCounts=gemBag?Native950CraftingGemTooltip.packed(character):-1;
        }
    }

    public static final class Result {
        public static final Result INVALID = new Result(0, "Invalid slot or quantity");
        public static final Result STALE = new Result(0, "The item in that slot has changed");
        public static final Result FULL = new Result(0, "The destination has no room for this item");
        public static final Result NOT_EQUIPMENT = new Result(0, "That item cannot be equipped yet");
        public static final Result CLAIMED = new Result(0, "You have already collected your equipment kit");
        public static final Result KIT_FULL = new Result(0, "Free three backpack slots to collect your equipment kit");
        public final int moved;
        public final String reason;
        private Result(int moved, String reason) { this.moved = moved; this.reason = reason; }
        private static Result moved(int amount) { return new Result(amount, null); }
        static Result consumed(int amount) { return moved(amount); } // BIG8P2 dungeoneering: a Take that consumes the floor item without a backpack slot (party key bag)
    }
}
