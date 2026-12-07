package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Gofannon amulet (25348 charged, 29646 drained). Charges live on {@link Item#getCharges()}.
 * What's Mine is Yours leaves 500 charges; Doric's Task I adds 750. Gain xp spends every charge
 * into Mining or Smithing bonus XP and leaves the cold amulet.
 */
public final class Native950GofannonAmulet {
    public static final int ACTIVE = 25348, DEAD = 29646;
    /** Bonus XP on the amulet when What's Mine is Yours is handed in. */
    public static final int INITIAL = 500;

    private Native950GofannonAmulet() { }

    public static boolean handles(int itemId, String option) {
        if (option == null) return false;
        if (itemId == ACTIVE && "Gain xp".equalsIgnoreCase(option)) return true;
        return (itemId == ACTIVE || itemId == DEAD) && "Check".equalsIgnoreCase(option);
    }

    /** Inventory or worn Check / Gain xp. Gain xp spends a backpack amulet; a worn one must be taken off. */
    public static void use(Player p, int slot, boolean worn, String option) {
        if (p == null || slot < 0) return;
        Item item = worn ? p.getEquipment().getItem(slot) : p.getInventory().getItem(slot);
        if (item == null || (item.getId() != ACTIVE && item.getId() != DEAD)) return;
        if ("Check".equalsIgnoreCase(option) || item.getId() == DEAD) {
            if (item.getId() == ACTIVE && item.getCharges() > 0)
                p.sendMessage("The amulet holds " + item.getCharges() + " charges.");
            else p.sendMessage("Your amulet is still cold and dead.");
            return;
        }
        if (worn) {
            p.sendMessage("Put the Gofannon amulet in your backpack to gain experience.");
            return;
        }
        if (item.getCharges() <= 0) {
            seedUnspent(p, item);
            if (item.getCharges() <= 0) {
                item.setId(DEAD);
                p.getInventory().refresh(slot);
                p.sendMessage("Your amulet is still cold and dead.");
                return;
            }
            p.getInventory().refresh(slot);
        }
        final int charges = item.getCharges();
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                menu("Select an Option", labels("Mining", "Smithing"),
                        steps(perform(() -> grant(p, slot, Skills.MINING)), END),
                        steps(perform(() -> grant(p, slot, Skills.SMITHING)), END)),
                END), () -> holding(p, slot, charges)));
    }

    /**
     * Adds {@code amount} charges to a worn or backpack amulet. A cold amulet (29646) is restored to 25348 first.
     * A charged amulet that still shows 0, before this task has started, is the unstamped What's Mine is Yours reward
     * and is treated as the initial 500 before the extra charges are added.
     */
    public static void addCharges(Player p, int amount) {
        if (p == null || amount <= 0) return;
        Carried carried = find(p);
        if (carried == null) {
            p.sendMessage("You need a Gofannon amulet, worn or in your backpack, to store these charges.");
            return;
        }
        Item item = carried.item;
        boolean revived = item.getId() == DEAD;
        if (revived) item.setId(ACTIVE);
        if (!revived) seedUnspent(p, item);
        int next = item.getCharges() + amount;
        if (next < item.getCharges()) next = Integer.MAX_VALUE;
        item.setCharges(next);
        refresh(p, carried);
        p.sendMessage("Your Gofannon amulet now holds " + item.getCharges() + " charges.");
    }

    /** After What's Mine is Yours hands over a fresh 25348, store the initial 500 charges on it. */
    public static void stampFreshReward(Player p) {
        if (p == null || Native950QuestRegistry.status(p, Native950QWhatsMineIsYours.KEY) != 2) return;
        Item neck = p.getEquipment().getItem(Equipment.SLOT_AMULET);
        if (neck != null && neck.getId() == ACTIVE && neck.getCharges() == 0) {
            neck.setCharges(INITIAL);
            p.getEquipment().refresh(Equipment.SLOT_AMULET);
            return;
        }
        Item[] items = p.getInventory().getItems().getItems();
        for (int i = 0; i < items.length; i++) {
            Item it = items[i];
            if (it == null || it.getId() != ACTIVE || it.getCharges() != 0) continue;
            it.setCharges(INITIAL);
            p.getInventory().refresh(i);
            return;
        }
    }

    private static void seedUnspent(Player p, Item item) {
        if (item == null || item.getId() != ACTIVE || item.getCharges() != 0) return;
        if (Native950QuestRegistry.status(p, Native950QWhatsMineIsYours.KEY) != 2) return;
        Native950QDoricsTaskI task = Native950QDoricsTaskI.module();
        if (task == null || !task.valid(p) || task.stage(p) != 0) return;
        item.setCharges(INITIAL);
    }

    private static void grant(Player p, int slot, int skill) {
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != ACTIVE || item.getCharges() <= 0) return;
        int amount = item.getCharges();
        p.getSkills().addXpBonuses(skill, amount);
        item.setCharges(0);
        item.setId(DEAD);
        p.getInventory().refresh(slot);
        p.sendMessage("You gain " + amount + " bonus " + Skills.SKILL_NAME[skill] + " XP. The amulet goes cold.");
    }

    private static boolean holding(Player p, int slot, int charges) {
        Item item = p.getInventory().getItem(slot);
        return item != null && item.getId() == ACTIVE && item.getCharges() == charges;
    }

    private static void refresh(Player p, Carried carried) {
        if (carried.worn) {
            p.getEquipment().refresh(carried.slot);
            p.getAppearence().generateAppearenceData();
        } else p.getInventory().refresh(carried.slot);
    }

    /** Prefer a live amulet, then a cold one. Worn before backpack. */
    private static Carried find(Player p) {
        Carried cold = null;
        Item neck = p.getEquipment().getItem(Equipment.SLOT_AMULET);
        if (neck != null && neck.getId() == ACTIVE) return new Carried(neck, Equipment.SLOT_AMULET, true);
        if (neck != null && neck.getId() == DEAD) cold = new Carried(neck, Equipment.SLOT_AMULET, true);
        Item[] items = p.getInventory().getItems().getItems();
        for (int i = 0; i < items.length; i++) {
            Item it = items[i];
            if (it == null) continue;
            if (it.getId() == ACTIVE) return new Carried(it, i, false);
            if (it.getId() == DEAD && cold == null) cold = new Carried(it, i, false);
        }
        return cold;
    }

    private static final class Carried {
        final Item item;
        final int slot;
        final boolean worn;
        Carried(Item item, int slot, boolean worn) { this.item = item; this.slot = slot; this.worn = worn; }
    }
}
