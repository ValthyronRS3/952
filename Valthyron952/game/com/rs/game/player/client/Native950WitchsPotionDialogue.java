package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;

/** Hetty's current miniquest transcript; see protocol-analysis/npc-dialogue-lumbridge-2026-09-29.md. */
public final class Native950WitchsPotionDialogue extends Dialogue {
    private final NPC npc;
    private Channel owner;
    private int expectedFace, optionCount, ingredient;
    private String detail;
    private static final String[] QUESTIONS = {"Where can I find a rat's tail?", "Where can I find burnt meat?",
            "Where can I find an onion?", "Where can I find an eye of newt?", "Okay, I'll be off."};
    private static final String[] ANSWERS = {
            "On a rat! There are lots of rodents around here: try killing one.",
            "Find yourself a piece of meat and cook it twice. It'll burn.",
            "There's a field of onions just north of here. No-one will mind if you borrow a few.",
            "There's a shop in Port Sarim, east of here. You can buy newt eyes there."};

    public Native950WitchsPotionDialogue(NPC npc) { this.npc = npc; }
    private boolean alive() { return player.getDialogueManager().getDialogue() == this
            && owner == player.getRealChannel() && Native950WitchsPotion.near(player, npc); }
    private void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }

    @Override public void start() {
        owner = player.getRealChannel();
        if (!alive()) { closeOwned(); return; }
        if (npc.getId() == Native950WitchsPotion.BETTY) { page(40); return; }
        if (!Native950WitchsPotion.valid(player)) { failure("Your saved miniquest progress is unavailable."); return; }
        int quest = Native950WitchsPotion.stage(player);
        page(quest == 0 ? 0 : quest == 1 ? 20 : quest == 2 ? 28 : 30);
    }

    @Override public void run(int face, int component) {
        if (!alive()) { closeOwned(); return; }
        if (face != expectedFace || (optionCount > 0
                ? component < OPTION_1 || component > OPTION_1 + 5 * (optionCount - 1) || (component - OPTION_1) % 5 != 0
                : component != (face == 1186 ? 8 : 15))) return;
        switch (stage) {
        case 0: page(1); break;
        case 1:
            if (component == OPTION_1) page(35);
            else if (component == OPTION_2) page(37);
            else page(2);
            break;
        case 2: case 3: case 4: case 5: case 6: case 7: case 8: page(stage + 1); break;
        case 9:
            if (component == OPTION_1) {
                if (Native950QuestRegistry.start(player, Native950WitchsPotion.QUEST_KEY)) page(10);
                else closeOwned();
            } else page(45);
            break;
        case 10: page(12); break;
        case 12: case 13: case 14: page(stage + 1); break;
        case 15: case 27: case 19: page(17); break;
        case 17:
            if (component == OPTION_5) closeOwned();
            else { ingredient = (component - OPTION_1) / 5; page(18); }
            break;
        case 18: page(19); break;
        case 20: page(ingredientCount() == 4 ? 23 : ingredientCount() == 0 ? 21 : 22); break;
        case 21: case 22: page(27); break;
        case 23: page(24); break;
        case 24:
            if (Native950WitchsPotion.deliver(player, npc)) { if (alive()) page(25); }
            else if (alive()) failure("I need one ordinary, unnoted rat's tail, burnt meat, eye of newt and onion. Bring all four together.");
            break;
        case 25: page(26); break;
        case 30: case 31: page(stage + 1); break;
        case 35: page(36); break;
        case 40:
            if (component == OPTION_1) {
                detail = Native950WitchsPotion.buyEye(player, npc) ? "Here is one eye of newt."
                        : "You need 3 ordinary coins in your backpack and room for an eye of newt.";
                if (alive()) page(90);
            } else closeOwned();
            break;
        case 45: case 46: page(stage + 1); break;
        default: closeOwned();
        }
    }

    private int ingredientCount() {
        int count = 0;
        for (int id : new int[]{Native950WitchsPotion.TAIL, Native950WitchsPotion.BURNT,
                Native950WitchsPotion.NEWT, Native950WitchsPotion.ONION})
            if (Native950WitchsPotion.ordinaryCount(player, id) > 0) count++;
        return count;
    }

    private void page(int next) {
        if (!alive()) { closeOwned(); return; }
        stage = (byte) next;
        optionCount = 0;
        switch (next) {
        case 0: npc("What could you want with an old woman like me?"); break;
        case 1: options("Select an Option", "You look like a witch.", "Nothing, thanks.", "I'm looking for work."); break;
        case 2: self("I'm looking for work."); break;
        case 3: npc("Hmmm... Perhaps you could do something that would help both of us."); break;
        case 4: npc("Would you like to become more proficient in the dark arts?"); break;
        case 5: self("What, you mean improve my magic?"); break;
        case 6: box("The witch sighs."); break;
        case 7: npc("Yes, improve your magic..."); break;
        case 8: npc("Do you have no sense of drama?"); break;
        // The native quest overview has no armed acceptance button; retain a dialogue choice pair.
        case 9: options("Witch's Potion", "Accept Quest", "Not Right Now"); break;
        case 10: box("The witch smiles mysteriously."); break;
        case 12: npc("Splendid. I'm going to make a potion to help bring out your darker self."); break;
        case 13: npc("You will need certain ingredients."); break;
        // The supplied/current Wiki attributes this question to Hetty; preserve that documented speaker.
        case 14: npc("What do I need?"); break;
        case 15: npc("You will need an eye of newt, a rat's tail, an onion... Oh, and a piece of burnt meat."); break;
        case 17: options("Choose an option:", QUESTIONS); break;
        case 18: self(QUESTIONS[ingredient]); break;
        case 19: npc(ANSWERS[ingredient]); break;
        case 20: npc("So have you found the things for the potion?"); break;
        case 21: self("No, I haven't got any of them yet."); break;
        case 22: self("I'm making progress."); break;
        case 23: self("Yes, I have everything!"); break;
        case 24: npc("Excellent, can I have them then?"); break;
        case 25: box("You pass the ingredients to Hetty and she puts them all into her cauldron.",
                "Hetty closes her eyes and begins to chant. The cauldron bubbles mysteriously."); break;
        case 26: npc("Okay, now drink from the cauldron."); break;
        case 27: npc((ingredientCount() == 0 ? "Oh dear, that's not very promising. " : "Oh good. ")
                + "Remember, I need an eye of newt, an onion, a rat's tail and some burnt meat."); break;
        case 28: npc("The potion's ready! Take a sip from the cauldron now."); break;
        case 30: npc("How's your magic coming along?"); break;
        case 31: self("I'm practicing and slowly getting better."); break;
        case 32: npc("Good, good."); break;
        case 35: self("You look like a witch."); break;
        case 36: npc("Yes, I suppose I'm not being very subtle about it. I fear I may get a visit from the witch hunters of Falador before long."); break;
        case 37: self("Nothing, thanks."); break;
        // Betty's existing purchase shortcut is local service dialogue, outside Hetty's transcript.
        case 40: options("Betty's ingredients", "Buy one eye of newt (3 coins)", "Goodbye"); break;
        case 45: npc("Suit yourself. Many aren't interested, at first."); break;
        case 46: box("The witch smiles mysteriously."); break;
        case 47: npc("But I think you'll be drawn back to this place."); break;
        case 90: npc(detail); break;
        default: closeOwned();
        }
    }

    private void failure(String text) { detail = text; page(90); }
    private void npc(String... text) { expectedFace = 1184; sendNPCDialogue(npc.getId(), NORMAL, text); }
    private void self(String... text) { expectedFace = 1191; sendPlayerDialogue(NORMAL, text); }
    private void box(String... text) { expectedFace = 1186; sendDialogue(text); }
    private void options(String title, String... text) { expectedFace = 1188; optionCount = text.length; sendOptionsDialogue(title, text); }
    @Override public void finish() { }
}

