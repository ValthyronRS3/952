package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * BIG8P2 invention: the mechanised siphon (RS3 wiki "Mechanised siphon"). "After putting siphons in this, it will
 * automatically siphon my equipment however I specify": carried in the backpack or worn in the pocket slot, it holds up
 * to 50 equipment siphons and 50 crystal tool siphons, and when a weapon, armour, tool or shield (each type toggled)
 * reaches the one chosen level (4-20) - "This only applies to that specific level. Items at a higher level will not be
 * siphoned" - it siphons that item in place with a stored siphon, exactly as a manual siphon would (item XP reset, gizmos
 * kept, base Invention XP, the siphon kept at level 13+ half the time and always from 16). Crystal tools use a stored
 * crystal tool siphon when there is one. The siphons belong to the player (feature tag 79): "If lost ... or destroyed,
 * any siphons which were contained within will not be lost and can be reobtained by making another mechanised siphon."
 *
 * <p>Configuration uses the native interface1899; storage and tooltip variables follow the saved device state.
 */
public final class Native950InventionMechanisedSiphon {
    public static final int ID = 41092, MAX = 50, WEAPON = 1, ARMOUR = 2, TOOL = 4, SHIELD = 8;
    static DoubleSupplier roll = () -> ThreadLocalRandom.current().nextDouble();

    private Native950InventionMechanisedSiphon() {}

    public static boolean handlesItem(int id, String option) {
        return id == ID && ("Configure".equalsIgnoreCase(option) || "Check Siphons".equalsIgnoreCase(option) || "Add all Siphons".equalsIgnoreCase(option));
    }

    public static boolean handlesUse(int a, int b) {
        return a == ID && Native950EquipmentSiphon.isSiphon(b) || b == ID && Native950EquipmentSiphon.isSiphon(a);
    }

    static boolean carried(Player p) {
        if (p.getInventory().containsItem(ID, 1)) return true;
        Item pocket = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
        return pocket != null && pocket.getId() == ID;
    }

    static boolean owned(Player p) { return carried(p) || p.getBank().containsItem(ID,1); }

    /** Store siphons of one kind from the backpack (up to 50 of each). */
    public static int add(Player p, int siphonId, int wanted) {
        if (!Native950InventionItems.ready(p) || !carried(p) || !Native950EquipmentSiphon.isSiphon(siphonId) || wanted<=0) return 0;
        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);
        boolean crystal = siphonId == Native950EquipmentSiphon.CRYSTAL_SIPHON;
        int room = MAX - (crystal ? s.crystalSiphons : s.siphons), held = p.getInventory().getAmountOf(siphonId);
        int amount = Math.min(Math.min(room, held), wanted);
        if (amount <= 0) { p.sendMessage(held <= 0 ? "You have no " + (crystal ? "crystal tool siphons" : "equipment siphons") + " to add." : "Your mechanised siphon cannot hold any more of those."); return 0; }
        Native950FeatureState next=prepared(p,s,crystal,amount);if(next==null)return 0;
        if (!Native950Skilling.exchange(p, new Item[]{new Item(siphonId, amount)}, new Item[0])) return 0;
        if (crystal) s.crystalSiphons += amount; else s.siphons += amount;
        next.commit(p);Native950InventionSiphonUi.sync(p);
        p.sendMessage("You add " + amount + " " + (crystal ? "crystal tool siphon" : "equipment siphon") + (amount == 1 ? "" : "s") + " to the mechanised siphon.");
        return amount;
    }

    /** Take stored siphons back out into the backpack. */
    public static int remove(Player p, boolean crystal, int wanted) {
        if (!Native950InventionItems.ready(p) || !carried(p) || wanted<=0) return 0;
        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);
        int id = crystal ? Native950EquipmentSiphon.CRYSTAL_SIPHON : Native950EquipmentSiphon.SIPHON;
        int amount = Math.min(wanted, crystal ? s.crystalSiphons : s.siphons);
        if (amount <= 0) return 0;
        while (amount > 0 && !Native950Skilling.hasSpace(p, id, amount)) amount--;
        if (amount <= 0) { p.sendMessage("You don't have enough inventory space."); return 0; }
        Native950FeatureState next=prepared(p,s,crystal,-amount);if(next==null)return 0;
        if (!Native950Skilling.giveItem(p, id, amount)) return 0;
        if (crystal) s.crystalSiphons -= amount; else s.siphons -= amount;
        next.commit(p);Native950InventionSiphonUi.sync(p);
        return amount;
    }

    /** Preflight the saved balance before moving physical siphons. */
    static Native950FeatureState prepared(Player p, Native950InventionDeviceState s, boolean crystal, int delta) {
        Native950InventionDeviceState staged=Native950InventionDeviceState.decode(s.encode());
        if(crystal)staged.crystalSiphons+=delta;else staged.siphons+=delta;
        try{return Native950FeatureState.stored(p).with(Native950InventionDeviceState.TAG,staged.encode());}
        catch(IllegalArgumentException full){p.sendMessage("Your siphon storage could not be saved; no siphons were moved.");return null;}
    }

    public static void check(Player p) {
        Native950InventionDeviceState s = Native950InventionDeviceState.of(p);
        p.sendMessage("Your mechanised siphon holds " + s.siphons + " equipment siphon" + (s.siphons == 1 ? "" : "s") + " and " + s.crystalSiphons
                + " crystal tool siphon" + (s.crystalSiphons == 1 ? "" : "s") + ". It siphons " + types(s.siphonMask) + " at level " + s.siphonLevel + ".");
    }

    static String types(int mask) {
        List<String> out = new ArrayList<>();
        if ((mask & WEAPON) != 0) out.add("weapons"); if ((mask & ARMOUR) != 0) out.add("armour");
        if ((mask & TOOL) != 0) out.add("tools"); if ((mask & SHIELD) != 0) out.add("shields");
        return out.isEmpty() ? "nothing" : String.join(", ", out);
    }

    public static void item(Player p, int slot, int id, String option) {
        if ("Check Siphons".equalsIgnoreCase(option)) { check(p); return; }
        if ("Add all Siphons".equalsIgnoreCase(option)) {
            int added = add(p, Native950EquipmentSiphon.SIPHON, MAX) ;
            if (p.getInventory().containsItem(Native950EquipmentSiphon.CRYSTAL_SIPHON, 1)) added += add(p, Native950EquipmentSiphon.CRYSTAL_SIPHON, MAX);
            return;
        }
        configure(p);
    }

    /** Configure through the cache's native four-type, level and storage controls. */
    public static void configure(Player p) { Native950InventionSiphonUi.open(p); }

    static int typeBit(Item item, int slot) {
        int kind = Native950InventionItems.kind(item.getId());
        if (kind == 3) return TOOL;
        if (kind == 1 || kind == 4 || kind == 5) return WEAPON;
        if (kind == 2) return slot == Equipment.SLOT_SHIELD ? SHIELD : ARMOUR;
        return 0;
    }

    /**
     * An equipped augmented item just reached {@code level} (from the item-XP owner): siphon it in place when the carried
     * mechanised siphon is set to exactly this level and this type, and holds a suitable siphon.
     */
    public static boolean levelled(Player p, Item item, int slot, int level) {
        if (p == null || item == null || item.getInventionData() == null || level < 4 || level > 20 || Native950InternalArmour.depleted(item)) return false;
        Native950InventionDeviceState s;
        try { if (!carried(p)) return false; s = Native950InventionDeviceState.of(p); } catch (RuntimeException unavailable) { return false; }
        if (level != s.siphonLevel || (s.siphonMask & typeBit(item, slot)) == 0) return false;
        boolean crystal = Native950EquipmentSiphon.crystalTool(item) && s.crystalSiphons > 0;
        if (!crystal && s.siphons <= 0) return false;
        if (Native950InventionItems.ready(p) == false) return false;
        double xp = Native950EquipmentSiphon.experience(level, crystal ? 90 : Native950EquipmentSiphon.tier(item));
        if (xp <= 0) return false;
        boolean consume = Native950EquipmentSiphon.consumes(level, roll.getAsDouble());
        item.getInventionData().setXp(0);
        if (consume) { if (crystal) s.crystalSiphons--; else s.siphons--; }
        Native950InventionDeviceState.save(p);
        p.getEquipment().refresh(slot);
        p.getSkills().addXp(Skills.INVENTION, xp);
        Native950SkillingPets.experience(p, Skills.INVENTION, xp);
        p.sendMessage("Your mechanised siphon siphons your " + Native950Production.name(item.getId()) + " for " + (long) xp
                + " base Invention XP." + (consume ? "" : " The siphon was saved."));
        return true;
    }
}
