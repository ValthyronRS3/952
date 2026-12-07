package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.List;

/**
 * Stream death2 (#7 round 2): buying a gravestone from Father Aereck.
 *
 * <p>Wiki "Gravestone" #Types of gravestones: "Gravestones are purchased from Father Aereck in Lumbridge
 * Church after completion of The Restless Ghost, and from Blasidar the sculptor in Keldagrim by members who
 * have completed The Giant Dwarf." The 950 cache publishes the route itself: NPC 456 Father Aereck carries
 * menu option 3 <b>"View Gravestones"</b>, which is what this dialogue answers - no invented option and no
 * change to the quest's own "Talk to" dialogue.
 *
 * <p>Only the tiers whose quest requirement exists in this tree are offered ({@link
 * Native950GravestoneTiers#available()}: Flag, Small gravestone and Ornate gravestone, all gated on The
 * Restless Ghost). The costs are the cache's own enum 1101 values, which are identical to the wiki's Cost
 * column. "Purchasing a gravestone does not permanently unlock it for future use", so every switch is paid
 * for again, including switching back to a cheaper tier; the default Memorial plaque is always free.
 */
public final class Native950GravestoneShop {
    public static final int AERECK = Native950RestlessGhost.AERECK, OPTION_VIEW = 3;
    private Native950GravestoneShop() { }

    public static boolean handles(NPC npc, int option) {
        return npc != null && npc.getId() == AERECK && option == OPTION_VIEW
                && "View Gravestones".equals(npc.getNative950MenuOption(option));
    }

    public static void interact(Player player, NPC npc, int option) {
        if (!handles(npc, option) || !Native950RestlessGhost.near(player, npc)) return;
        Native950GravestoneTiers.verifyCacheBindings();
        // Deliberately no setNextFaceEntity here. Nothing in Native950Interactions or Native950Dialogues
        // ever clears a face lock, which is the reported "my character keeps facing the shopkeeper while
        // walking away" symptom; this stream does not own that fix, so it adds no new instance of it.
        player.getDialogueManager().startDialogue(new ShopDialogue(npc));
    }

    /** Wiki: the shop opens "after completion of The Restless Ghost". */
    static boolean unlocked(Player player) {
        return player != null && Native950RestlessGhost.status(player) == 2;
    }

    /**
     * Buys a tier: the coins leave and the saved tier changes together, or neither does.
     * Returns the message Father Aereck gives.
     */
    static String buy(Player player, NPC npc, int key) {
        if (player == null || !player.isNative950() || !Native950RestlessGhost.near(player, npc))
            return "You need to be speaking to Father Aereck.";
        if (!unlocked(player)) return "I only sell gravestones to those who laid our spirit to rest.";
        Native950GravestoneTiers.Tier tier = Native950GravestoneTiers.tier(key);
        if (tier == null || !(tier.available() || key == Native950GravestoneTiers.DEFAULT_TIER))
            return "I cannot carve that one for you.";
        Native950DeathExtras.State extras;
        try { extras = Native950DeathExtras.read(player); }
        catch (IllegalArgumentException invalid) { return "Your death records need repair; I have taken nothing."; }
        if (extras.tier == tier.key) return "You already have a " + tier.name.toLowerCase(java.util.Locale.ROOT) + ".";
        // The whole feature checkpoint - not just this record - must accept the new tier BEFORE any coins
        // move: Native950FeatureState.with() is what enforces the 32-field/24,576-byte envelope, so building
        // the replacement here is the only thing that proves the write cannot fail after the player has paid.
        Native950FeatureState replacement;
        try { replacement = Native950FeatureState.stored(player).with(Native950DeathExtras.TAG, Native950DeathExtras.encode(extras.withTier(tier.key))); }
        catch (IllegalArgumentException full) { return "I could not record that; I have taken nothing."; }
        if (tier.cost > 0) {
            if (!Native950Skilling.exchange(player, new Item[] { new Item(995, tier.cost) }, new Item[0]))
                return "A " + tier.name.toLowerCase(java.util.Locale.ROOT) + " costs " + tier.cost + " coins.";
        }
        Native950FeatureState.put(player, Native950DeathExtras.TAG, replacement.get(Native950DeathExtras.TAG));
        return "Your grave will now be marked with a " + tier.name.toLowerCase(java.util.Locale.ROOT)
                + ". It stands for " + tier.duration()
                + (tier.reductionPercent > 0 ? " and takes " + tier.reductionPercent + "% off Death's reclaim fee." : ".");
    }

    /** The shop through the verified chatbox: the client's own gravestone shop interface is unbound. */
    static final class ShopDialogue extends Dialogue {
        private final NPC npc;
        private int stage, page;
        private List<Native950GravestoneTiers.Tier> offered;
        private Native950GravestoneTiers.Tier selected;
        ShopDialogue(NPC npc) { this.npc = npc; }

        @Override public void start() {
            if (!Native950RestlessGhost.near(player, npc)) { end(); return; }
            if (!unlocked(player)) {
                stage = 9;
                sendNPCDialogue(npc.getId(), NORMAL, "Help our restless spirit find peace first, and I will show you our gravestones.");
                return;
            }
            // available() is a fresh list. The default Memorial plaque is not "for sale", but the wiki's
            // "purchasing a gravestone does not permanently unlock it" cuts both ways: a character who
            // bought a tier must be able to go back to the free default, so it is offered last (which
            // leaves the paid tiers on the first page exactly where they were).
            offered = Native950GravestoneTiers.available();
            Native950GravestoneTiers.Tier standard = Native950GravestoneTiers.tier(Native950GravestoneTiers.DEFAULT_TIER);
            if (standard != null && Native950DeathExtras.tier(player) != Native950GravestoneTiers.DEFAULT_TIER) offered.add(standard);
            list();
        }

        private void list() {
            if (offered == null || offered.isEmpty()) {
                stage = 9;
                sendNPCDialogue(npc.getId(), NORMAL, "I have nothing carved at the moment.");
                return;
            }
            if (page >= offered.size()) page = 0;
            int count = Math.min(3, offered.size() - page);
            Native950GravestoneTiers.Tier current = Native950GravestoneTiers.of(player);
            String[] labels = new String[count + 2];
            for (int i = 0; i < count; i++) {
                Native950GravestoneTiers.Tier tier = offered.get(page + i);
                labels[i] = tier.name + " - " + (tier.cost > 0 ? tier.cost + " coins, " : "free, ") + tier.duration()
                        + (tier.reductionPercent > 0 ? ", -" + tier.reductionPercent + "% fee" : "");
            }
            labels[count] = "Next gravestones";
            labels[count + 1] = "Keep my " + (current == null ? "Memorial plaque" : current.name) + ".";
            stage = 1;
            sendOptionsDialogue("Which gravestone would you like?", labels);
        }

        @Override public void run(int interfaceId, int componentId) {
            if (!Native950RestlessGhost.near(player, npc)) { end(); return; }
            if (stage == 9) { end(); return; }
            if (stage == 2) {
                // Native options answer with component 8+5k for option k.
                if (componentId != OPTION_1) { list(); return; }
                stage = 9;
                sendNPCDialogue(npc.getId(), NORMAL, buy(player, npc, selected.key));
                return;
            }
            if (stage != 1) { end(); return; }
            int count = Math.min(3, Math.max(0, offered.size() - page));
            if (componentId < OPTION_1 || (componentId - OPTION_1) % 5 != 0) { end(); return; }
            int choice = (componentId - OPTION_1) / 5;
            if (choice > count + 1) { end(); return; }
            if (choice == count) { page += 3; list(); return; }
            if (choice == count + 1) { end(); return; }
            selected = offered.get(page + choice);
            stage = 2;
            sendOptionsDialogue(selected.description,
                    selected.cost > 0 ? "Buy it for " + selected.cost + " coins." : "Go back to it; it costs nothing.", "Not today.");
        }

        @Override public void finish() { }
    }
}
