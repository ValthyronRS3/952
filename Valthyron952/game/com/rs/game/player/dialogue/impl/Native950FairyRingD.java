package com.rs.game.player.dialogue.impl;

import com.rs.game.player.content.FairyRing;
import com.rs.game.player.dialogue.Dialogue;
/**
 * Native fairy-ring code entry.
 *
 * <p>The 950 client's fairy-ring frame (784) rotates script-driven mushroom wheels and
 * its 910 component ids no longer address it, so the code is entered in three dialogue
 * steps that mirror the legacy letter grid: the first wheel is A-D, the second I-L and
 * the third P/Q/S. The resulting code is resolved against the unchanged legacy ring
 * table, so the destinations are identical to the 910 behaviour.
 */
public class Native950FairyRingD extends Dialogue {

	private static final String[][] LETTERS = {
			{ "A", "B", "C", "D" },
			{ "I", "J", "K", "L" },
			{ "P", "Q", "R", "S" },
	};

	private final StringBuilder code = new StringBuilder();

	@Override
	public void start() {
		sendOptionsDialogue("Fairy ring: choose the first letter", LETTERS[0]);
	}

	@Override
	public void run(int interfaceId, int componentId) {
		int index = indexOf(componentId);
		if (stage == -1) {
			stage = 0;
			code.append(LETTERS[0][index]);
			sendOptionsDialogue("Fairy ring: choose the second letter", LETTERS[1]);
		} else if (stage == 0) {
			stage = 1;
			code.append(LETTERS[1][index]);
			sendOptionsDialogue("Fairy ring: choose the third letter", LETTERS[2]);
		} else {
			int last = Math.min(index, LETTERS[2].length - 1);
			code.append(LETTERS[2][last]);
			travel(code.toString());
		}
	}

	private void travel(String ring) {
		// The legacy path resolves the ring against the destination table and plays the
		// fairy-ring animation and graphics (3254/3255, 2670/2671). An unknown code falls
		// back to the Zanaris hub, exactly as the 910 behaviour does.
		if (FairyRing.ringTile(ring) == null) {
			player.sendMessage("That combination is not a fairy ring.");
			end();
			return;
		}
		FairyRing.sendRingTeleport(player, ring);
		end();
	}

	private static int indexOf(int componentId) {
		return Math.max(0, Math.min(3, (componentId - OPTION_1) / 5));
	}

	@Override
	public void finish() {
	}
}
