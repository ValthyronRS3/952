package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.WorldTile;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;

/**
 * Otto Godblessed's Barbarian Training conversation, through the already verified native dialogue presentation.
 *
 * <p>Retail teaches the two halves in either order and hands the barbarian rod out of the bed in Otto's cabin;
 * no bed object is bound on this port, so the existing service supplies the rod. Training instructions
 * remain informational message boxes: the supplied Transcript:Otto Godblessed covers post-training
 * speech only, and does not establish the wording of the teaching branches. The style-change and
 * farewell branches reproduce that transcript, with separate player/NPC pages and system messages.
 * The implemented training behavior remains:
 * heavy rod fishing unlocks the Otto's Grotto leaping-fish spot, bare-handed fishing unlocks (and switches on)
 * catching tuna, swordfish and shark at any Harpoon option without a harpoon, and the player can revert to the
 * harpoon by telling Otto so - the settings-menu toggle the wiki also names is not a bound interface here.
 */
public final class Native950BarbarianFishingDialogue extends Dialogue {
    private final NPC otto;
    private boolean options;
    private Channel owner;
    private Object controller;
    private WorldTile anchor;
    private int continuation;
    private Native950AchievementOtto.Receipt achievement;
    private boolean rodExplained;

    public Native950BarbarianFishingDialogue(NPC otto) { this.otto = otto; }

    @Override public void start() {
        owner = player.getRealChannel(); controller = player.getControlerManager().getControler(); anchor = new WorldTile(otto);
        if (!alive()) { closeOwned(); return; }
        achievement = Native950AchievementOtto.capture(player, otto, this);
        menu();
    }

    private boolean alive() {
        return player.getDialogueManager().getDialogue() == this && owner == player.getRealChannel()
                && controller == player.getControlerManager().getControler() && anchor != null && anchor.matches(otto)
                && Native950Fishing.nearOtto(player, otto);
    }
    private void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }

    private void menu() {
        options = true;
        boolean learnedRod = Native950FishingTables.has(player, Native950FishingTables.FLAG_ROD_LEARNED);
        boolean learnedHand = Native950FishingTables.has(player, Native950FishingTables.FLAG_BAREHAND_LEARNED);
        String rod = learnedRod ? "I have lost my barbarian rod." : "Tell me about fishing with a rod.";
        String hand = learnedHand ? "Remind me about bare-handed fishing." : "Tell me about bare-handed fishing.";
        sendOptionsDialogue("Otto Godblessed", learnedHand ? new String[] {
                rod, hand, "I wish to change my fishing style", "I have no more questions at this time."
        } : new String[] {rod, hand, "I have no more questions at this time."});
    }

    @Override public void run(int interfaceId, int componentId) {
        if (!alive()) { closeOwned(); return; }
        if (!options) {
            int expected = continuation == 0 ? 1186 : continuation == 1 || continuation == 3 ? 1191 : 1184;
            if (interfaceId != expected || componentId != (expected == 1186 ? 8 : 15)) return;
            if (continuation == 1) {
                continuation = 2; toggleBarehand(); sendNPCDialogue(otto.getId(), NORMAL, "So be it."); return;
            }
            if (continuation == 3) {
                continuation = 4; sendNPCDialogue(otto.getId(), NORMAL, "In that case, farewell."); return;
            }
            closeOwned(); return;
        }
        if (interfaceId != 1188 || Native950Dialogues.optionRow(componentId) < 0 || componentId > OPTION_4) return;
        options = false;
        continuation = 0;
        if (componentId == OPTION_1) { rodExplained = false; sendDialogue(teachRod()); if (rodExplained && achievement != null) achievement.spoken(); return; }
        if (componentId == OPTION_2) { sendDialogue(teachBarehand()); if (achievement != null) achievement.spoken(); return; }
        if (componentId == OPTION_3 && Native950FishingTables.has(player, Native950FishingTables.FLAG_BAREHAND_LEARNED)) {
            continuation = 1; sendPlayerDialogue(NORMAL, "I wish to change how I fish."); return;
        }
        continuation = 3; sendPlayerDialogue(NORMAL, "I have no more questions at this time.");
    }

    private String teachRod() {
        Native950FishingTables.setFlag(player, Native950FishingTables.FLAG_ROD_LEARNED, true);
        int rod = Native950FishingTables.BARBARIAN_ROD;
        if (Native950FishingTables.holds(player, rod)) {
            rodExplained = true;
            return "You already have a barbarian rod. Take it to the fishing spots outside, "
                    + "with bait, feathers, fish offcuts or caviar, and you can pull leaping trout, salmon and "
                    + "sturgeon out of the river. You need Fishing 48, Strength 15 and Agility 15 to begin.";
        }
        if (!Native950Skilling.giveItem(player, rod, 1))
            return "You need a free backpack space to receive the barbarian rod.";
        rodExplained = true;
        return "You receive a barbarian rod. With bait, feathers, fish offcuts or "
                + "caviar you can pull leaping trout, salmon and sturgeon out of the river outside. You need "
                + "Fishing 48, Strength 15 and Agility 15 to begin, and each catch trains Strength and Agility too.";
    }

    private String teachBarehand() {
        boolean fresh = !Native950FishingTables.has(player, Native950FishingTables.FLAG_BAREHAND_LEARNED);
        Native950FishingTables.setFlag(player, Native950FishingTables.FLAG_BAREHAND_LEARNED, true);
        if (fresh) Native950FishingTables.setFlag(player, Native950FishingTables.FLAG_BAREHAND_ACTIVE, true);
        return "At any harpoon fishing spot you can take tuna at "
                + "Fishing 55 and Strength 35, swordfish at 70 and 50, and shark at 96 and 76, with your bare "
                + "hands, gaining Strength experience with every catch. Speak to Otto to change your fishing style.";
    }

    private void toggleBarehand() {
        boolean active = Native950FishingTables.has(player, Native950FishingTables.FLAG_BAREHAND_ACTIVE);
        Native950FishingTables.setFlag(player, Native950FishingTables.FLAG_BAREHAND_ACTIVE, !active);
        player.sendMessage(active ? "You revert to default fishing techniques." : "You revert to barbarian fishing techniques.");
    }

    @Override public void finish() { options = false; }
}
