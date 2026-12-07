package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/**
 * SKILLS15 fletching: the Amulet of Fletcher's Offerings "Charge" option (backpack and worn), exactly as
 * Transcript:Amulet of Fletcher's Offerings gives it:
 * <ul>
 *   <li>no moonstone or dust: "You don't have any Moonstone or Moonstone dust to charge your amulet with."</li>
 *   <li>both: "What do you want to recharge with?" - "Moonstone." / "Moonstone dust."</li>
 *   <li>moonstone: full -> "Your Amulet of Fletcher's Offerings is already fully charged."; otherwise, when charge would be
 *       lost, the warning box and "Charge your item?" - "Charge it." / "Nevermind."; removes the moonstone and "You charge your
 *       Amulet of Fletcher's Offerings to 1,000 charges."</li>
 *   <li>dust: "How many would you like to add?"; removes the smaller of the number entered (1 if 0) and the most that does
 *       not overcharge (10 charges per dust, wiki Moonstone dust "a rate of 10 charge per dust"), with the same warning when
 *       the last dust would pass 1,000; "You charge your Amulet of Fletcher's Offerings to [number] charges."</li>
 * </ul>
 */
public final class Native950FletchingOfferings {
    static final int AMULET = Native950FletchingSkills15.FLETCHERS_OFFERINGS, MOONSTONE = Native950FletchingSkills15.MOONSTONE,
            DUST = Native950FletchingSkills15.MOONSTONE_DUST, FULL = Native950FletchingSkills15.OFFERING_CHARGES, PER_DUST = Native950FletchingSkills15.DUST_CHARGES;
    static final String NONE = "You don't have any Moonstone or Moonstone dust to charge your amulet with.";
    static final String ALREADY = "Your Amulet of Fletcher's Offerings is already fully charged.";
    static final String WARN_STONE = "<col=e12323>Warning:</col> Allowing the amulet to consume this Moonstone would increase the charge past 100%, as such you will lose potential charge.";
    static final String WARN_DUST = "<col=e12323>Warning:</col> Allowing the amulet to consume this Moonstone dust would increase the charge past 100%, as such you will lose potential charge.";
    private static final Object PENDING = new Object();

    private Native950FletchingOfferings() { }

    public static boolean handles(int id, String option) { return id == AMULET && "Charge".equalsIgnoreCase(option); }

    /** The amulet being charged: worn, or the exact backpack slot. */
    static final class Target {
        final boolean worn; final int slot; final Item item;
        Target(boolean worn, int slot, Item item) { this.worn = worn; this.slot = slot; this.item = item; }
        Item live(Player p) {
            Item now = worn ? p.getEquipment().getItem(Equipment.SLOT_AMULET) : slot >= 0 && slot < 28 ? p.getInventory().getItem(slot) : null;
            return now == item && now != null && now.getId() == AMULET ? now : null;
        }
    }

    static int charges(Item item) { return Native950FletchingSkills15.offeringCharges(item); }

    public static void charge(Player p, boolean worn, int slot) {
        Item item = worn ? p.getEquipment().getItem(Equipment.SLOT_AMULET) : p.getInventory().getItem(slot);
        if (item == null || item.getId() != AMULET) return;
        cancel(p);
        p.getDialogueManager().startDialogue(new Flow(new Target(worn, worn ? Equipment.SLOT_AMULET : slot, item)));
    }

    /** Applies a charge from {@code stones} moonstones or {@code dust} dust to the live amulet; returns the new charge. */
    static int apply(Player p, Target t, boolean stone, int dust) {
        Item amulet = t.live(p);
        if (amulet == null) return -1;
        int before = charges(amulet);
        if (stone) {
            if (!p.getInventory().containsItem(MOONSTONE, 1)) return -1;
            p.getInventory().deleteItem(MOONSTONE, 1);
            put(p, t, Native950FletchingSkills15.recharged(amulet, FULL));
            p.sendMessage("You charge your Amulet of Fletcher's Offerings to 1,000 charges.");
            return FULL;
        }
        int held = p.getInventory().items.getNumberOf(DUST);
        int used = Math.min(dust, held);
        if (used < 1) return -1;
        p.getInventory().deleteItem(DUST, used);
        int after = Math.min(FULL, before + used * PER_DUST);
        put(p, t, Native950FletchingSkills15.recharged(amulet, after));
        p.sendMessage("You charge your Amulet of Fletcher's Offerings to " + String.format("%,d", after) + " charges.");
        return after;
    }

    private static void put(Player p, Target t, Item next) {
        if (t.worn) { p.getEquipment().getItems().set(Equipment.SLOT_AMULET, next); p.getEquipment().refresh(Equipment.SLOT_AMULET); }
        else { p.getInventory().getItems().set(t.slot, next); p.getInventory().refresh(); }
    }

    /** Dust to use: the number entered (1 if 0), capped at the most that does not pass 1,000 (the last dust may). */
    static int dustToUse(int charges, long entered) {
        long wanted = entered < 1 ? 1 : entered;
        int room = (FULL - charges + PER_DUST - 1) / PER_DUST;
        return (int) Math.max(0, Math.min(wanted, room));
    }

    // ---------------------------------------------------------------- dust quantity prompt

    private static final class Pending {
        final Target target; final Channel channel;
        Pending(Target target, Channel channel) { this.target = target; this.channel = channel; }
    }

    static void askDust(Player p, Target t) {
        Native950QuantityInput.verify();
        Channel c = p.getRealChannel();
        p.getTemporaryAttributtes().put(PENDING, new Pending(t, c));
        c.write(Native950Packets.openSub(1477, 750, 1418, true)); c.write(Native950Packets.openSub(1418, 2, 1469, true));
        c.write(Native950Packets.hideInterface(1477, 748, false));
        c.write(Native950Packets.runClientScript(17396, "How many would you like to add?"));
    }

    /** Count-dialogue hook (Native950Interactions). */
    public static boolean count(Player p, long value) {
        Object stored = p.getTemporaryAttributtes().get(PENDING);
        if (!(stored instanceof Pending)) return false;
        Pending pending = (Pending) stored; cancel(p);
        Item amulet = pending.target.live(p);
        if (amulet == null) return true;
        int charges = charges(amulet);
        if (charges >= FULL) { Native950QuestPresentation.itemDialogue(p, AMULET, ALREADY); return true; }
        int use = dustToUse(charges, value);
        use = Math.min(use, p.getInventory().items.getNumberOf(DUST));
        if (use < 1) return true;
        if (charges + use * PER_DUST > FULL) p.getDialogueManager().startDialogue(new Confirm(pending.target, false, use));
        else apply(p, pending.target, false, use);
        return true;
    }

    public static boolean cancel(Player p) {
        Object stored = p.getTemporaryAttributtes().remove(PENDING);
        if (!(stored instanceof Pending)) return false;
        Channel c = ((Pending) stored).channel;
        if (c != null && c.isActive()) for (Native950Packets.Packet packet : new Native950QuantityInput().cancelPackets()) c.write(packet);
        return true;
    }

    // ---------------------------------------------------------------- dialogues

    /** Charge entry: source choice, or straight to the single available source. */
    static final class Flow extends Dialogue {
        private final Target target; private int stage;
        Flow(Target target) { this.target = target; }
        @Override public void start() {
            boolean stone = player.getInventory().containsItem(MOONSTONE, 1), dust = player.getInventory().containsItem(DUST, 1);
            if (!stone && !dust) { stage = -1; Native950QuestPresentation.itemDialogue(player, MOONSTONE, NONE); return; }
            if (stone && dust) { stage = 1; sendOptionsDialogue("What do you want to recharge with?", "Moonstone.", "Moonstone dust."); return; }
            if (stone) moonstone(); else { end(); askDust(player, target); }
        }
        private void moonstone() {
            Item amulet = target.live(player);
            if (amulet == null) { end(); return; }
            int charges = charges(amulet);
            if (charges >= FULL) { stage = -1; Native950QuestPresentation.itemDialogue(player, AMULET, ALREADY); return; }
            if (charges > 0) { end(); player.getDialogueManager().startDialogue(new Confirm(target, true, 0)); return; }
            end(); apply(player, target, true, 0);
        }
        @Override public void run(int interfaceId, int componentId) {
            if (stage == 1) {
                if (componentId == OPTION_1) { moonstone(); return; }
                if (componentId == OPTION_2) { end(); askDust(player, target); return; }
            }
            end();
        }
        @Override public void finish() { }
    }

    /** The overcharge warning box, then "Charge your item?" - "Charge it." / "Nevermind.". */
    static final class Confirm extends Dialogue {
        private final Target target; private final boolean stone; private final int dust; private int stage;
        Confirm(Target target, boolean stone, int dust) { this.target = target; this.stone = stone; this.dust = dust; }
        @Override public void start() { stage = 0; Native950QuestPresentation.itemDialogue(player, AMULET, stone ? WARN_STONE : WARN_DUST); }
        @Override public void run(int interfaceId, int componentId) {
            if (stage == 0) { stage = 1; sendOptionsDialogue("Charge your item?", "Charge it.", "Nevermind."); return; }
            if (stage == 1 && componentId == OPTION_1) { end(); apply(player, target, stone, dust); return; }
            end();
        }
        @Override public void finish() { }
    }
}
