package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.invention.InventionData;
import java.util.ArrayList;
import java.util.List;
import java.util.Arrays;

/**
 * BIG8P2 invention: gizmo bags (RS3 wiki "Small gizmo bag", "Medium gizmo bag", "Large gizmo bag"). The small, medium
 * and large bags store up to 10, 15 and 20 gizmos. "You may only own one gizmo bag at a time, regardless of size", so the
 * contents belong to the player (feature tag 79) rather than to the bag item: an upgraded bag keeps them, and "if you
 * recraft the bag at a later point, the gizmos will still be inside".
 *
 * <p>Gizmos go in by using one on the bag (or "Deposit all gizmos"); "Open" lists the stored gizmos with their perks
 * to withdraw. Each gizmo keeps its exact item state (perks, ranks, UUID) through {@link Native950ItemState}.
 *
 * <p>The native1900 screen uses this exact same saved custody as item-on-item deposits.
 */
public final class Native950InventionGizmoBag {
    public static final int SMALL = 41089, MEDIUM = 41090, LARGE = 41091;

    private Native950InventionGizmoBag() {}

    public static int capacity(int id) { return id == SMALL ? 10 : id == MEDIUM ? 15 : id == LARGE ? 20 : 0; }

    public static boolean isBag(int id) { return capacity(id) > 0; }

    static int carried(Player p){for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&isBag(item.getId()))return item.getId();}return -1;}
    static int owned(Player p){int carried=carried(p);if(carried>0)return carried;for(int id:new int[]{SMALL,MEDIUM,LARGE})if(p.getBank().containsItem(id,1))return id;return -1;}
    /** Upgrades consume the single carried previous tier; a fresh small bag requires no owned tier. */
    static boolean mayManufacture(Player p,int product){if(!isBag(product))return true;
        int previous=product==MEDIUM?SMALL:product==LARGE?MEDIUM:-1,total=0;
        for(int id:new int[]{SMALL,MEDIUM,LARGE}){total+=p.getInventory().getAmountOf(id);if(p.getBank().containsItem(id,1))return false;}
        return product==SMALL?total==0:total==1&&p.getInventory().containsItem(previous,1);
    }

    /** A built gizmo (weapon, armour, tool or ancient) carrying its perk record. */
    static boolean storable(Item item) {
        return item != null && item.getAmount() == 1 && Native950InventionItems.gizmoKind(item.getId()) > 0
                && item.getInventionData() != null && item.getInventionData().getOriginalItemId()==0
                && item.getInventionData().getGizmosCount()==1 && item.getInventionData().getGizmos()[0]!=null
                && Native950ItemState.supported(item);
    }

    public static boolean handlesItem(int id, String option) { return isBag(id) && "Open".equalsIgnoreCase(option); }

    public static boolean handlesUse(int a, int b) {
        return isBag(a) && Native950InventionItems.gizmoKind(b) > 0 || isBag(b) && Native950InventionItems.gizmoKind(a) > 0;
    }

    public static int stored(Player p) { return Native950InventionDeviceState.of(p).bagIds.size(); }

    /** One gizmo from the backpack into the bag. */
    public static boolean deposit(Player p, int bagId, int slot) {
        if(!Native950InventionItems.ready(p)||!isBag(bagId)||carried(p)!=bagId||slot<0||slot>=28)return false;
        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);
        Item item = p.getInventory().getItem(slot);
        if (!storable(item)) { p.sendMessage("Only built gizmos can be stored in the gizmo bag."); return false; }
        if (s.bagIds.size() >= capacity(bagId)) { p.sendMessage("Your gizmo bag is full."); return false; }
        byte[] before=s.encode(),tag=Native950FeatureState.stored(p).get(Native950InventionDeviceState.TAG),state = Native950ItemState.capture(item).encode();
        int id = item.getId();
        Native950InventionDeviceState next=Native950InventionDeviceState.decode(before);
        next.bagIds.add(new int[]{id});next.bagStates.add(state);
        final Native950FeatureState[] saved={prepare(p,next)};if(saved[0]==null)return false;
        if (!Native950InventionItems.exchange(p, new int[]{slot}, new int[]{id}, new int[]{1}, new Item[0], () -> {
            if(carried(p)!=bagId||!Arrays.equals(before,Native950InventionDeviceState.of(p).encode())||!Arrays.equals(tag,Native950FeatureState.stored(p).get(Native950InventionDeviceState.TAG)))return false;
            saved[0]=prepare(p,next);return saved[0]!=null;
        })) return false;
        s.bagIds.add(new int[]{id}); s.bagStates.add(state);
        saved[0].commit(p);
        p.getInventory().refresh();
        p.sendMessage("You put the " + Native950Production.name(id).toLowerCase(java.util.Locale.ROOT) + " into your gizmo bag.", true);
        return true;
    }

    public static int depositAll(Player p, int bagId) {
        if(!Native950InventionItems.ready(p)||carried(p)!=bagId)return 0;
        int moved = 0;
        for (int slot = 0; slot < 28; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (!storable(item)) continue;
            if (stored(p) >= capacity(bagId)) { p.sendMessage("Your gizmo bag is full."); break; }
            if (deposit(p, bagId, slot)) moved++;
        }
        if (moved == 0 && stored(p) < capacity(bagId)) p.sendMessage("You have no gizmos to store.");
        return moved;
    }

    /** One stored gizmo back into the backpack, with its exact state. */
    public static boolean withdraw(Player p, int index) {
        if(!Native950InventionItems.ready(p)||carried(p)<0)return false;
        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);
        if (index < 0 || index >= s.bagIds.size()) return false;
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You don't have enough inventory space."); return false; }
        Item item = Native950ItemState.decode(s.bagStates.get(index)).materialize(s.bagIds.get(index)[0], 1);
        byte[] before=s.encode(),tag=Native950FeatureState.stored(p).get(Native950InventionDeviceState.TAG);int bag=carried(p);
        Native950InventionDeviceState next=Native950InventionDeviceState.decode(before);
        next.bagIds.remove(index);next.bagStates.remove(index);
        final Native950FeatureState[] saved={prepare(p,next)};if(saved[0]==null)return false;
        if(!Native950InventionItems.exchange(p,new int[0],new int[0],new int[0],new Item[]{item},()->{
            if(carried(p)!=bag||!Arrays.equals(before,Native950InventionDeviceState.of(p).encode())||!Arrays.equals(tag,Native950FeatureState.stored(p).get(Native950InventionDeviceState.TAG)))return false;
            saved[0]=prepare(p,next);return saved[0]!=null;
        }))return false;
        s.bagIds.remove(index); s.bagStates.remove(index);
        saved[0].commit(p);
        p.getInventory().refresh();
        return true;
    }

    private static Native950FeatureState prepare(Player p,Native950InventionDeviceState next){
        try{return Native950FeatureState.stored(p).with(Native950InventionDeviceState.TAG,next.encode());}
        catch(IllegalArgumentException full){p.sendMessage("Your gizmo bag contents could not be saved.");return null;}
    }

    static String describe(int id, byte[] state) {
        StringBuilder out = new StringBuilder(Native950Production.name(id));
        try {
            InventionData data = Native950ItemState.decode(state).materialize(id, 1).getInventionData();
            if (data != null && data.getGizmos() != null && data.getGizmos().length > 0 && data.getGizmos()[0] != null) {
                List<String> perks = new ArrayList<>();
                for (InventionData.Perk perk : data.getGizmos()[0].getPerks())
                    if (perk != null && perk.getId() > 0) perks.add(Native950InventionPerkData.perkName(perk.getId()) + " " + perk.getRank());
                if (!perks.isEmpty()) out.append(": ").append(String.join(", ", perks));
            }
        } catch (RuntimeException unreadable) { /* listed by name only */ }
        return out.toString();
    }

    /** "Open": the stored gizmos (withdraw one), withdraw all, deposit all. */
    public static void open(Player p, int slot, int bagId) {
        Native950InventionGizmoBagUi.open(p,slot,bagId);
    }

}
