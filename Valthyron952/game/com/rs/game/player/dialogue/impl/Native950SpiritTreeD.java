package com.rs.game.player.dialogue.impl;

import com.rs.game.player.content.SpiritTree;
import com.rs.game.player.dialogue.Dialogue;

/**
 * Native spirit-tree destination picker.
 *
 * <p>The 950 client's interface 864 is a minigame panel, not the spirit tree, and its real
 * transport frame is script driven. Instead of guessing script-driven component ids, the
 * native client lists the wiki destination table in a dialogue, five at a time.
 */
public class Native950SpiritTreeD extends Dialogue {

	private static final int PAGE = 5;
	private int page;

	@Override
	public void start() {
		page = 0;
		showPage();
	}

	@Override
	public void run(int interfaceId, int componentId) {
		String[] names = SpiritTree.names();
		int first = page * (PAGE - 1);
		int remaining = names.length - first;
		int index = indexOf(componentId);
		if (remaining > PAGE && index == PAGE - 1) {
			page++;
			showPage();
			return;
		}
		travel(first + index);
	}

	private void showPage() {
		String[] names = SpiritTree.names();
		int first = page * (PAGE - 1);
		int remaining = names.length - first;
		String[] options;
		if (remaining > PAGE) {
			options = new String[PAGE];
			System.arraycopy(names, first, options, 0, PAGE - 1);
			options[PAGE - 1] = "More destinations...";
		} else {
			options = new String[remaining];
			System.arraycopy(names, first, options, 0, remaining);
		}
		sendOptionsDialogue("Where would you like to go?", options);
	}

	private void travel(int index) {
		if (index < 0 || index >= SpiritTree.teleports().length) {
			end();
			return;
		}
		// The legacy path carries the spirit-tree animation and graphics (7082/7084, 1229)
		// and tolerates a tree tile that is not walkable, which the lodestone teleport does not.
		SpiritTree.handleSpiritTree(player, index);
		end();
	}

	/** Dialogue component ids step by five from OPTION_1 (8, 13, 18, 23, 28). */
	private static int indexOf(int componentId) {
		return Math.max(0, Math.min(4, (componentId - OPTION_1) / 5));
	}

	@Override
	public void finish() {
	}
}
