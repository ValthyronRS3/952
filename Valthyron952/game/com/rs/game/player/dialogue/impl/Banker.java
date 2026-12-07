package com.rs.game.player.dialogue.impl;

import com.rs.game.player.dialogue.Dialogue;
import com.rs.utils.Colors;

/**
 * Handles the Banker dialogue.
 *
 * @author Matrix, updated by Noel.
 */
public class Banker extends Dialogue {

	int npcId;

	@Override
	public void start() {
		npcId = (Integer) parameters[0];
		sendNPCDialogue(npcId, 9827, player.isNative950() ? "Good day. How may I help you?" : "Good day, How may I help you?");
	}

	@Override
	public void run(int interfaceId, int componentId) {
		if (player.isNative950()) {
			// Reuse the banker's dialogue stages and Bank implementation, exposing
			// only services whose native presentation and handlers are available.
			// BIG8P2 bankui: the RS3 Transcript:Banker options (bank, PIN settings, collection box, What is this place?).
			if (stage == -1) {
				stage = 0;
				sendOptionsDialogue("What would you like to say?", "I'd like to access my bank account, please.",
						"I'd like to check my PIN settings.", "I'd like to see my collection box.", "What is this place?");
			} else if (stage == 0 && componentId == OPTION_4) {
				stage = 1; sendPlayerDialogue(9827, "What is this place?");
			} else if (stage == 0 && (componentId == OPTION_1 || componentId == OPTION_2 || componentId == OPTION_3)) {
				end();
				if (componentId == OPTION_1) player.getBank().openBank();
				else if (componentId == OPTION_2) com.rs.game.player.client.Native950BankHooks.openPinSettings(player);
				else if (parameters.length > 1 && parameters[1] instanceof com.rs.game.npc.NPC) {
					com.rs.game.player.client.Native950GrandExchangeUi exchange =
							com.rs.game.player.client.Native950GrandExchangeUi.forPlayer(player);
					if (exchange != null) exchange.openCollection((com.rs.game.npc.NPC) parameters[1]);
				}
			} else if (stage == 1) {
				stage = 2; sendNPCDialogue(npcId, 9827, "This is a branch of the Bank of Gielinor. We have branches in many towns.");
			} else if (stage == 2) {
				stage = 3; sendOptionsDialogue("What would you like to say?", "And what do you do?", "Didn't you used to be called the Bank of Varrock?");
			} else if (stage == 3 && componentId == OPTION_1) {
				stage = 4; sendPlayerDialogue(9827, "And what do you do?");
			} else if (stage == 3 && componentId == OPTION_2) {
				stage = 5; sendPlayerDialogue(9827, "Didn't you used to be called the Bank of Varrock?");
			} else if (stage == 4) {
				stage = 6; sendNPCDialogue(npcId, 9827, "We will look after your items and money for you. Leave your valuables with us if you want to keep them safe.");
			} else if (stage == 5) {
				stage = 6; sendNPCDialogue(npcId, 9827, "Yes we did, but people kept on coming into our branches outside of Varrock and telling us that our signs were wrong. They acted as if we didn't know what town we were in or something.");
			} else if (stage == 6) end();
			return;
		}
		switch(stage) {
		case -1:
			stage = 0;
			sendOptionsDialogue("What would you like to say?", "I'd like to access my bank account, please.",
					"I'd like to see my collection box.", Colors.GREEN+"Bank settings",
					"Nevermind");
			break;
		case 0:
			finish();
			if(componentId == OPTION_4)
				break;
			switch(componentId) {
			case OPTION_1:
				if (!player.promptList())
					player.getBank().openBank();
				else
					player.getDialogueManager().startDialogue("BankList", false);
				break;
			case OPTION_2:
				player.getGEManager().openCollectionBox();
				break;
			case OPTION_3:
				player.getDialogueManager().startDialogue("BankList", true);
				break;
			}
			break;
		}	
	}

	@Override
	public void finish() { player.getInterfaceManager().closeChatBoxInterface(); }

}
