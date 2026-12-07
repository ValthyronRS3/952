package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;

/** Current white-wool miniquest transcript, with the existing guarded delivery and bonus services. */
public final class Native950SheepShearerDialogue extends Dialogue {
    private final NPC npc;
    private Channel owner;
    private String[] lines;
    private int line, after, expectedFace, optionCount;
    private boolean offeredWool;
    private static final String SHEAR = "Well, you're halfway there already. You have some shears. Just use those on a sheep to shear it.";
    private static final String SPIN = "The nearest spinning wheel can be found on the first floor of Lumbridge Castle, south-west of here.";

    public Native950SheepShearerDialogue(NPC npc) { this.npc = npc; }
    private boolean alive() { return player.getDialogueManager().getDialogue() == this && owner == player.getRealChannel()
            && Native950SheepShearer.near(player, npc) && npc.getId() == Native950SheepShearer.FRED; }
    private void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }

    @Override public void start() {
        owner = player.getRealChannel();
        if (!alive()) { closeOwned(); return; }
        if (!Native950SheepShearer.valid(player)) { sequence(99, "n:Your saved miniquest progress is unavailable."); return; }
        int quest = Native950SheepShearer.stage(player);
        if (quest == 0) sequence(0, "n:What are you doing on my land? You're not the one who keeps leaving all my gates open and letting out all my chickens are you?");
        else if (quest == Native950SheepShearer.COMPLETE) {
            if (Native950SheepShearer.flags(player) == 0) sequence(20, "p:Hello again.", "n:What are you doing on my...",
                    "n:Ah, it's the sheep shearer! The wool you gave me sold exceptionally well. Please accept this as an extra thanks.");
            else sequence(99, "n:Thank you for your help with the wool. You can keep shearing the white sheep whenever you need some.");
        } else page(10);
    }

    @Override public void run(int face, int component) {
        if (!alive()) { closeOwned(); return; }
        if (face != expectedFace || (optionCount > 0
                ? component < OPTION_1 || component > OPTION_1 + 5 * (optionCount - 1) || (component - OPTION_1) % 5 != 0
                : component != (face == 1186 ? 8 : 15))) return;
        if (stage == -1) {
            if (++line < lines.length) showLine(); else page(after);
            return;
        }
        switch (stage) {
        case 0:
            sequence(1, "n:Oh? Well, I could do with a bit of help.",
                    "n:My sheep are getting mighty woolly. I'd be much obliged if you could shear them. And while you're at it, spin the wool for me too.",
                    "n:Yes, that's it. Bring me 20 balls of wool. And I'm sure I could sort out some sort of payment. Of course, there's the small matter of The Thing.");
            break;
        case 1:
            if (component == OPTION_1 && Native950QuestRegistry.start(player, Native950SheepShearer.QUEST_KEY))
                sequence(2, "n:Good. Hopefully you'll be safe from 'The Thing'! Do you actually know how to shear a sheep?");
            else sequence(99, "n:Well, what do you expect if you ask a farmer?");
            break;
        case 2:
            if (component == OPTION_1) sequence(3, "n:And you know how to spin wool into balls?");
            else if (component == OPTION_2) sequence(3, "n:" + SHEAR, "p:That's all I have to do?",
                    "n:Well, once you've collected some wool you'll need to spin it into balls.", "n:Do you know how to spin wool?");
            else sequence(4, "p:What do you mean, 'The Thing'?",
                    "n:Well, now, no one has ever seen 'The Thing'. That's why we call it 'The Thing', 'cos we don't know what it is.",
                    "n:Some say it's a black-hearted shape-shifter, hungering for the souls of decent, hardworking folk like me. Others say it's just a sheep.",
                    "n:Well, I don't have all day to stand around and gossip. Did you say you knew how to shear sheep?");
            break;
        case 4:
            if (component == OPTION_1) sequence(3, "n:And you know how to spin wool into balls?");
            else sequence(3, "n:" + SHEAR, "p:That's all I have to do?",
                    "n:Well, once you've collected some wool you'll need to spin it into balls.", "n:Do you know how to spin wool?");
            break;
        case 3:
            if (component == OPTION_1) sequence(99, "n:Well, you can stop grinning and get to work then.", "n:I'm not paying you by the hour!");
            else sequence(99, "n:Don't worry, it's quite simple.", "n:" + SPIN, "p:Thank you.");
            break;
        case 10:
            if (component == OPTION_1) {
                if (!offeredWool) {
                    if (player.getInventory().containsItem(Native950SheepShearer.WOOL, 1))
                        sequence(99, "n:You need to collect " + remaining() + " more balls of wool.",
                                "p:I've got some wool. I've not managed to make it into a ball, though.",
                                "n:Well, go find a spinning wheel then. You can find one on the first floor of Lumbridge Castle; just turn right and follow the path when leaving my house and you'll find Lumbridge.");
                    else sequence(99, "n:You need to collect " + remaining() + " more balls of wool.",
                            "p:I haven't got any at the moment.", "n:Ah, well, at least you haven't been eaten.");
                } else if (Native950SheepShearer.ordinaryCount(player, Native950SheepShearer.BALL) >= remaining())
                    sequence(11, "n:Give 'em here then.", "p:That's the last of them.",
                            "n:A pleasure doing business with you. You can shear my sheep whenever you want.", "n:I guess I'd better pay you then.");
                else sequence(11, "n:Give 'em here then.");
            } else if (component == OPTION_2)
                sequence(12, "n:Sure. You need to shear sheep and then spin the wool on a spinning wheel. Anything else?");
            else closeOwned();
            break;
        case 12:
            if (component == OPTION_1) sequence(12, "n:" + SHEAR, "p:That's all I have to do?",
                    "n:Well, once you've collected some wool you'll need to spin it into balls.", "n:Anything else?");
            else if (component == OPTION_2) sequence(12, "n:Don't worry, it's quite simple.", "n:" + SPIN);
            else closeOwned();
            break;
        default: closeOwned();
        }
    }

    private int remaining() { return 20 - Native950SheepShearer.delivered(player); }

    private void page(int next) {
        if (!alive()) { closeOwned(); return; }
        stage = (byte) next;
        switch (next) {
        // Only the supported quest topic is exposed. Native950Dialogues renders one choice as player speech.
        case 0: options("Choose an option:", "I'm looking for a quest."); break;
        case 1: options("Sheep Shearer", "Accept Quest", "Not Right Now"); break;
        case 2: options("Select an Option", "Of course!", "Actually, no, I don't.", "What do you mean, 'The Thing'?"); break;
        case 4: options("Select an Option", "Of course!", "Actually, no, I don't."); break;
        case 3: options("Select an Option", "I'm something of an expert, actually.", "I don't know how to spin wool, sorry."); break;
        case 10:
            offeredWool = Native950SheepShearer.ordinaryCount(player, Native950SheepShearer.BALL) > 0;
            options("Choose an option:", offeredWool ? "I have some balls of wool for you." : "How many more balls of wool do you need?",
                    "Can you remind me how to get balls of wool?", "I'll come back later.");
            break;
        case 11:
            int before = remaining();
            if (!Native950SheepShearer.deliver(player, npc)) {
                if (alive()) sequence(99, "n:Bring ordinary, unnoted balls of white wool. I can accept a few at a time. Check your backpack and try again.");
                return;
            }
            if (!alive()) return;
            int given = before - remaining();
            if (Native950SheepShearer.stage(player) == Native950SheepShearer.COMPLETE) {
                // Delivery commits the reward atomically. Announce completion immediately so closing dialogue cannot hide it.
                end();
                Native950QuestRegistry.complete(player, Native950SheepShearer.QUEST_KEY);
            } else sequence(99, "b:You give " + given + " balls of wool to Fred the Farmer.", "p:That's all I've got so far.",
                    "n:I need " + remaining() + " more before I can pay you.", "p:Okay, I'll work on it.");
            break;
        case 12: options("Select an Option", "Can you tell me how to shear sheep?", "Can you tell me how to spin wool?", "That's all, thanks."); break;
        case 20:
            boolean paid = Native950SheepShearer.claimBonus(player, npc);
            if (!alive()) return;
            if (paid) sequence(99, "b:The farmer hands over 1,940 coins.", "p:Thank you!");
            else sequence(99, "n:Please make room for your additional 1,940 coins and speak to me again.");
            break;
        default: closeOwned();
        }
    }

    private void sequence(int next, String... text) { after = next; lines = text; line = 0; stage = -1; optionCount = 0; showLine(); }
    private void showLine() {
        if (!alive()) { closeOwned(); return; }
        String text = lines[line].substring(2);
        if (lines[line].startsWith("p:")) { expectedFace = 1191; sendPlayerDialogue(NORMAL, text); }
        else if (lines[line].startsWith("b:")) { expectedFace = 1186; sendDialogue(text); }
        else { expectedFace = 1184; sendNPCDialogue(npc.getId(), NORMAL, text); }
    }
    private void options(String title, String... text) { expectedFace = 1188; optionCount = text.length; sendOptionsDialogue(title, text); }
    @Override public void finish() { }
}

