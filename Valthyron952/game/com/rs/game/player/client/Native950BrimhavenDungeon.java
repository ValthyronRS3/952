package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

/**
 * Brimhaven Dungeon's entrance. Saniboch charges 875 coins, taken from the money pouch and then the
 * backpack. Karamja gloves 3 or 4 waive it. The way back out is the shipped exit at {@code 77421}.
 */
public final class Native950BrimhavenDungeon {
    static final int ENTRANCE = 5083, SANIBOCH = 1595, FEE = 875;
    static final int ENTRANCE_X = 2743, ENTRANCE_Y = 3153;
    /** The free tile beside the dungeon's exit rope. */
    static final int INSIDE_X = 2710, INSIDE_Y = 9563;

    private Native950BrimhavenDungeon() { }

    public static boolean accepts(WorldObject object, int option) {
        return entrance(object) && "Enter".equalsIgnoreCase(option(object, option));
    }

    /** A refusal, or null once the player is on the way in. */
    public static String enter(Player player, WorldObject object) {
        if (!accepts(object, 1) && !accepts(object, optionOf(object))) return "That passage is unavailable.";
        return pass(player);
    }

    public static boolean handles(NPC npc, int option) {
        return option == 1 && npc != null && npc.getId() == SANIBOCH;
    }

    public static void talk(Player player, NPC npc) {
        if (player == null || npc == null) return;
        player.getDialogueManager().startDialogue(new Talk(npc.getId()));
    }

    private static String pass(Player player) {
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead())
            return "That passage is unavailable.";
        if (!Native950LeagueGates.allow(player, INSIDE_X, INSIDE_Y, 0)) {
            Native950LeagueGates.refuse(player, INSIDE_X, INSIDE_Y, 0);
            return null;
        }
        WorldTile target = new WorldTile(INSIDE_X, INSIDE_Y, 0);
        World.getRegion(target.getRegionId(), true);
        if (!World.isFloorFree(0, INSIDE_X, INSIDE_Y, 1))
            return "The other end of this passage is unavailable.";
        if (!gloves(player)) {
            if (!Native950TravelPayment.pay(player, FEE, () -> player.isNative950() && player.isActive() && !player.hasFinished() && !player.isDead()))
                return "Saniboch charges 875 coins to enter. Karamja gloves 3 or 4 let you through for free.";
            player.sendMessage("You pay Saniboch 875 coins.");
        } else {
            player.sendMessage("Saniboch recognises your Karamja gloves and lets you through.");
        }
        player.useStairs(-1, target, 0, 1);
        Native950LeaguesKaramja.entered(player);
        return null;
    }

    private static boolean entrance(WorldObject object) {
        return object != null && object.getId() == ENTRANCE && object.getPlane() == 0
                && object.getX() == ENTRANCE_X && object.getY() == ENTRANCE_Y;
    }

    private static int optionOf(WorldObject object) {
        ObjectDefinitions definitions = object == null ? null : object.getDefinitions();
        if (definitions == null || definitions.options == null) return -1;
        for (int i = 0; i < definitions.options.length; i++)
            if ("Enter".equalsIgnoreCase(definitions.options[i])) return i + 1;
        return -1;
    }

    private static String option(WorldObject object, int option) {
        ObjectDefinitions definitions = object == null ? null : object.getDefinitions();
        if (definitions == null || definitions.options == null || option < 1 || option > definitions.options.length)
            return "";
        String name = definitions.options[option - 1];
        return name == null ? "" : name;
    }

    /** Worn or carried. The bank does not count. */
    private static boolean gloves(Player player) {
        if (gloves(player.getEquipment().getItem(Equipment.SLOT_HANDS))) return true;
        Item[] carried = player.getInventory().getItems().getItems();
        if (carried == null) return false;
        for (Item item : carried) if (gloves(item)) return true;
        return false;
    }

    private static boolean gloves(Item item) {
        if (item == null) return false;
        String name = name(item.getId());
        return name.startsWith("karamja gloves 3") || name.startsWith("karamja gloves 4");
    }

    private static String name(int id) {
        try {
            ItemDefinitions definition = ItemDefinitions.getItemDefinitions(id);
            return definition == null || definition.getName() == null ? "" : definition.getName().toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException missing) { return ""; }
    }

    /** Saniboch's door talk. The other lines are the ones already on his transcript. */
    private static final class Talk extends Dialogue {
        private final int npc;

        Talk(int npc) { this.npc = npc; }

        @Override public void start() { stage = 0; run(0, 0); }

        @Override public void run(int interfaceId, int componentId) {
            if (stage == 0) {
                sendNPCDialogue(npc, 9827, "Good day to you bwana.");
                stage = 1;
            } else if (stage == 1) {
                sendOptionsDialogue("Select an option",
                        "Can I go through that door please?",
                        "Where does this strange entrance lead?",
                        "Good day to you too.",
                        "I'm impressed, that tree is growing on that shed.");
                stage = 2;
            } else if (stage == 2) {
                if (componentId == OPTION_1) {
                    sendPlayerDialogue(9827, "Can I go through that door please?");
                    stage = 3;
                } else if (componentId == OPTION_2) {
                    sendPlayerDialogue(9827, "Where does this strange entrance lead?");
                    stage = 4;
                } else if (componentId == OPTION_3) {
                    sendPlayerDialogue(9827, "Good day to you too.");
                    stage = 6;
                } else if (componentId == OPTION_4) {
                    sendPlayerDialogue(9827, "I'm impressed, that tree is growing on that shed.");
                    stage = 5;
                } else end();
            } else if (stage == 3) {
                Player entering = player;
                end();
                String refusal = pass(entering);
                if (refusal != null) entering.sendMessage(refusal);
            } else if (stage == 4) {
                sendNPCDialogue(npc, 9827,
                        "To a huge fearsome dungeon, populated by giants and strange dogs. Adventurers come from all around to explore its depths.");
                stage = 7;
            } else if (stage == 7) {
                sendNPCDialogue(npc, 9827,
                        "I know not what lies deeper in myself, for my skills in agility and woodcutting are inadequate.");
                stage = 6;
            } else if (stage == 5) {
                sendNPCDialogue(npc, 9827, "My employer tells me it is an uncommon sort of tree called the Fyburglars tree.");
                stage = 6;
            } else end();
        }

        @Override public void finish() { }
    }
}
