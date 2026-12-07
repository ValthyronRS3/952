package com.rs.game.player.content;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

/**
 * Handles the Spirit Tree transportation method.
 *
 * @author Noel
 */
public class SpiritTree {

	private static final int TREE_INTERFACE = 864;

		private static final WorldTile[] TELEPORTS = {
			new WorldTile(2542, 3169, 0), // Tree Gnome Village
			new WorldTile(2462, 3444, 0), // Tree Gnome Stronghold
			new WorldTile(2557, 3259, 0), // Battlefield of Khazard
			new WorldTile(3185, 3511, 0), // Grand Exchange
			new WorldTile(2416, 2851, 0), // South Feldip Hills
			new WorldTile(3058, 3257, 0), // Port Sarim
			new WorldTile(2613, 3855, 0), // Etceteria
			new WorldTile(2800, 3203, 0), // Brimhaven
			new WorldTile(2338, 3109, 0), // Poison Waste
			new WorldTile(2275, 3371, 1), // Prifddinas (the city floor is plane 1 in the 950 map; plane 0 there is blocked)
			new WorldTile(2661, 3383, 0), // Manor Farm
	};

	/** Destination labels in the same order as {@link #TELEPORTS}. */
	private static final String[] TELEPORT_NAMES = {
			"Tree Gnome Village",
			"Tree Gnome Stronghold",
			"Battlefield of Khazard",
			"Grand Exchange",
			"South Feldip Hills",
			"Port Sarim",
			"Etceteria",
			"Brimhaven",
			"Poison Waste",
			"Prifddinas",
			"Manor Farm",
	};

	public static void openInterface(Player player, boolean isMini) {
		if (player.isNative950()) {
			// The 950 client's 864 frame is a minigame panel, not the spirit tree,
			// so the native client chooses a destination from a dialogue instead.
			player.getDialogueManager().startDialogue("Native950SpiritTreeD");
			return;
		}
		player.getVarBitManager().sendVarBit(3959, 3);
		player.getInterfaceManager().sendInterface(TREE_INTERFACE);
		player.getPackets().sendUnlockIComponentOptionSlots(TREE_INTERFACE, 6, 0, 7, 0);
		if (player.getRegionId() == 10033 || player.getRegionId() == 12102)
			player.getVarBitManager().sendVarBit(1469, 0x27b8c61);
		else if (player.getRegionId() == 9781)
			player.getVarBitManager().sendVarBit(1469, 0x2678d74);
		else
			sendTeleport(player, TELEPORTS[0]);
	}

	/** The destination table in client order; the native dialogue lists exactly this. */
	public static WorldTile[] teleports() {
		return TELEPORTS.clone();
	}

	/** Destination labels, one per {@link #teleports()} row. */
	public static String[] names() {
		return TELEPORT_NAMES.clone();
	}

	private static void sendTeleport(Player player, WorldTile tile) {
		player.sendMessage("You place your hands on the dry tough bark of the spirit tree, "
				+ "and feel a surge of energy run through your veins.");
		Magic.sendTeleportSpell(player, 7082, 7084, 1229, 1229, 1, 0, tile, 4, true, Magic.OBJECT_TELEPORT);
	}

	public static void handleSpiritTree(Player player, int slot) {
		if (player.getRegionHash() == TELEPORTS[slot].getRegionHash())
			player.sendMessage("You're already here.");
		 else
		sendTeleport(player, TELEPORTS[slot]);
	}
}