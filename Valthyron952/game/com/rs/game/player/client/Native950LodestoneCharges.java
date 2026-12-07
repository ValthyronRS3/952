package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

/**
 * Vis wax (item 32092) charges the lodestone quick teleport.
 * One wax adds {@link #PER_WAX} charges. The network panel's Quick Charges figure is component 60,
 * refreshed by script 11673 from varbit 28623 (varp 5773 bits 1-12). The checkbox is varbit 28622,
 * the same varp's bit 0. The wiki cap is 4,000, which fits that field.
 * {@link com.rs.game.player.VarsManager} is not saved, so the count lives in feature tag {@link #TAG}.
 */
public final class Native950LodestoneCharges {
    public static final int ITEM = 32092;
    /** Wiki: one vis wax converts into ten quick-teleport charges. */
    public static final int PER_WAX = 10;
    /** Wiki hard cap. Varbit 28623 is 12 bits, so 4,000 fits and 4,096 would not. */
    public static final int MAX = 4000;
    static final int CHARGES_VARBIT = 28623;
    static final int PREFER_VARBIT = 28622;
    public static final int TAG = 243;
    private static final int VERSION = 1;
    private static final int BYTES = 4;

    private Native950LodestoneCharges() { }

    public static boolean handles(int itemId, String option) {
        return itemId == ITEM && option != null && "Activate".equalsIgnoreCase(option);
    }

    public static int charges(Player player) { return read(player)[0]; }

    static boolean prefersQuick(Player player) { return read(player)[1] == 1; }

    /** Backpack Activate opens the same charge prompt as the lodestone CHARGES button. */
    public static boolean activate(Player player, Channel channel, int slot) {
        if (player == null || player.getInventory() == null) return false;
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != ITEM || held.getAmount() < 1) return false;
        ask(player, channel);
        return true;
    }

    /**
     * Asks how many quick-teleport charges to add. One vis wax covers ten charges.
     * The answer arrives through the native number prompt and is applied by {@link #convert}.
     */
    static void ask(Player player, Channel channel) {
        if (player == null) return;
        int room = MAX - charges(player);
        int held = wax(player);
        if (room <= 0) {
            say(channel, "The lodestone network already holds " + MAX + " quick teleport charges.");
            return;
        }
        if (held <= 0) {
            say(channel, "You need vis wax to add quick teleport charges.");
            return;
        }
        int offer = Math.min(room, held * PER_WAX);
        Native950BankHooks.prompt(player, Native950BankHooks.Kind.LODESTONE_CHARGES,
                "How many quick teleport charges would you like to add? (10 per vis wax, up to " + offer + ")",
                requested -> convert(player, channel, requested));
    }

    /** Adds the requested charges, spending one vis wax for every ten, and refreshes the panel figure. */
    static void convert(Player player, Channel channel, int requested) {
        if (player == null || player.getInventory() == null || requested < 1) return;
        int[] state = read(player);
        int room = MAX - state[0];
        int held = wax(player);
        int granted = Math.min(requested, Math.min(room, held * PER_WAX));
        if (granted < 1) {
            say(channel, room < 1
                    ? "The lodestone network already holds " + MAX + " quick teleport charges."
                    : "You need vis wax to add quick teleport charges.");
            return;
        }
        int cost = (granted + PER_WAX - 1) / PER_WAX;
        if (!player.getControlerManager().canDeleteInventoryItem(ITEM, cost)) return;
        int before = held;
        player.getInventory().deleteItem(ITEM, cost);
        if (wax(player) > before - cost) return;
        int total = state[0] + granted;
        write(player, total, state[1]);
        publish(channel, player);
        say(channel, "You add " + granted + " quick teleport charges. You now have " + total + ".");
    }

    /** One wax's worth of charges, already paid for. Returns how many were actually added. */
    static int grant(Player player, Channel channel) {
        int[] state = read(player);
        if (state[0] >= MAX) return 0;
        int add = Math.min(PER_WAX, MAX - state[0]);
        write(player, state[0] + add, state[1]);
        publish(channel, player);
        return add;
    }

    /** Lodestone CHARGES button: the same prompt as Activate. */
    static void chargeFromBackpack(Player player, Channel channel) {
        ask(player, channel);
    }

    static void togglePrefer(Player player, Channel channel) {
        int[] state = read(player);
        int prefer = state[1] == 1 ? 0 : 1;
        write(player, state[0], prefer);
        publish(channel, player);
        say(channel, prefer == 1
                ? "Lodestone teleports will use a quick charge when you have one."
                : "Lodestone teleports will use the ordinary teleport.");
    }

    /** Spends one charge and refreshes the panel count. False when none remain. */
    static boolean spend(Player player, Channel channel) {
        int[] state = read(player);
        if (state[0] <= 0) return false;
        write(player, state[0] - 1, state[1]);
        publish(channel, player);
        return true;
    }

    static void refund(Player player, Channel channel) {
        int[] state = read(player);
        if (state[0] >= MAX) return;
        write(player, state[0] + 1, state[1]);
        publish(channel, player);
    }

    /** Pushes the saved count and checkbox. A zero count uses the same small packets as an empty network. */
    static void publish(Channel channel, Player player) {
        if (channel == null || player == null) return;
        int[] state = read(player);
        if (state[0] <= 255) channel.write(Native950Packets.varbitSmall(CHARGES_VARBIT, state[0]));
        else channel.write(Native950Packets.varbitLarge(CHARGES_VARBIT, state[0]));
        channel.write(Native950Packets.varbitSmall(PREFER_VARBIT, state[1]));
    }

    private static int wax(Player player) {
        return player == null || player.getInventory() == null ? 0 : player.getInventory().getAmountOf(ITEM);
    }

    /** {charges, prefer}. Absent or corrupt state is an empty network with the ordinary teleport selected. */
    private static int[] read(Player player) {
        byte[] raw = player == null ? null : Native950FeatureState.stored(player).get(TAG);
        if (raw == null || raw.length != BYTES || raw[0] != VERSION) return new int[]{0, 0};
        int charges = ((raw[1] & 255) << 8) | (raw[2] & 255);
        int prefer = raw[3] & 255;
        if (charges > MAX || (prefer != 0 && prefer != 1)) return new int[]{0, 0};
        return new int[]{charges, prefer};
    }

    private static void write(Player player, int charges, int prefer) {
        if (charges < 0 || charges > MAX || (prefer != 0 && prefer != 1))
            throw new IllegalArgumentException("Lodestone charges out of range");
        Native950FeatureState.put(player, TAG, new byte[] {
                (byte) VERSION, (byte) (charges >>> 8), (byte) charges, (byte) prefer
        });
    }

    private static void say(Channel channel, String text) {
        if (channel != null) channel.write(Native950Packets.gameMessage(0, text));
    }
}
