package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;

/** Local quest wording with speaker boundaries verified against Transcript:Goblin Diplomacy revision 36706882.
 * Every reply rechecks its live owner; the changing-room scenes remain narrated. */
public final class Native950GoblinDiplomacyDialogue extends Dialogue {
    private final NPC npc; private final int narration; private Channel owner; private Object controller; private WorldTile anchor; private String detail;
    private Object[] transcript; private int transcriptIndex;
    /** {@code narration} is 0 for an ordinary Talk to, or the stage a handover just reached (2, 3 or 6) to open its scene. */
    public Native950GoblinDiplomacyDialogue(NPC npc, int narration) { this.npc = npc; this.narration = narration; }
    private boolean alive() {
        return player.getDialogueManager().getDialogue() == this && owner == player.getRealChannel() && controller == player.getControlerManager().getControler()
                && anchor.matches(npc) && Native950GoblinDiplomacy.near(player, npc);
    }
    private void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }
    private int other() { return npc.getId() == Native950GoblinDiplomacy.WARTFACE ? Native950GoblinDiplomacy.BENTNOZE : Native950GoblinDiplomacy.WARTFACE; }
    @Override public void start() {
        owner = player.getRealChannel(); controller = player.getControlerManager().getControler(); anchor = new WorldTile(npc);
        if (!alive()) { closeOwned(); return; }
        if (Native950GoblinDiplomacy.grubfoot(npc)) { page(70); return; }
        if (!Native950GoblinDiplomacy.valid(player)) { page(60); return; }
        if (narration == Native950GoblinDiplomacy.BLUE_ASKED) { page(21); return; }
        if (narration == Native950GoblinDiplomacy.BROWN_ASKED) { page(31); return; }
        if (narration == Native950GoblinDiplomacy.COMPLETE) { page(41); return; }
        int s = Native950GoblinDiplomacy.stage(player);
        if (s == 0) page(0); else if (s == Native950GoblinDiplomacy.COMPLETE) page(Native950GoblinDiplomacy.rewarded(player) ? 53 : 50); else page(10);
    }
    @Override public void run(int face, int component) {
        if (!alive()) { closeOwned(); return; }
        boolean option = stage == 2 || stage == 4 || stage == 8 || stage == 11 || stage == 51;
        if (option ? (face != 1188 || component < 8 || component > 28 || (component - 8) % 5 != 0) : !(face == 1184 && component == 15 || face == 1186 && component == 8)) return;
        if(hasMoreTranscriptPages()){transcriptIndex+=2;showTranscriptPage();return;}
        int s = Native950GoblinDiplomacy.stage(player);
        switch (stage) {
            case 0: page(1); break;
            case 1: page(2); break;
            case 2:
                if (component == OPTION_1) page(3); else if (component == OPTION_2) page(4); else closeOwned(); break;
            case 3: page(2); break;
            case 4:
                if (component == OPTION_1) page(5); else if (component == OPTION_2) page(6); else if (component == OPTION_3) page(7); else closeOwned(); break;
            case 5: case 6: case 9: case 13: case 14: case 23: case 33: case 52: case 53: case 60: case 70: closeOwned(); break;
            case 7: page(8); break;
            case 8:
                if (component == OPTION_1 && Native950QuestRegistry.start(player, Native950GoblinDiplomacy.QUEST_KEY)) page(9); else closeOwned(); break;
            case 10: page(11); break;
            case 11:
                if (component == OPTION_1) page(12);
                else if (component == OPTION_2) {
                    int want = Native950GoblinDiplomacy.wanted(s), slot = want < 0 ? -1 : Native950QuestExchange.findOrdinary(player, want);
                    int reached = slot < 0 ? 0 : Native950GoblinDiplomacy.deliver(player, npc, slot);
                    if (!alive()) { closeOwned(); return; }
                    if (reached == Native950GoblinDiplomacy.BLUE_ASKED) page(21); else if (reached == Native950GoblinDiplomacy.BROWN_ASKED) page(31);
                    else if (reached == Native950GoblinDiplomacy.COMPLETE) page(41);
                    else { detail = "You do not seem to have any ordinary " + Native950GoblinDiplomacy.colour(s) + " goblin armour with you."; page(14); }
                } else closeOwned(); break;
            case 12: page(13); break;
            case 21: page(22); break;
            case 22: page(23); break;
            case 31: page(32); break;
            case 32: page(33); break;
            case 41: page(42); break;
            case 42: page(43); break;
            case 43: page(44); break;
            case 44:
                end();
                Native950QuestRegistry.complete(player, Native950GoblinDiplomacy.QUEST_KEY);
                break;
            case 50: if (!Native950GoblinDiplomacy.rewarded(player)) page(51); else closeOwned(); break;
            case 51:
                if (component == OPTION_1) {
                    detail = Native950GoblinDiplomacy.claimRewards(player, npc) ? "Here is your gold bar and the lamp. Now go away, human, we busy."
                            : "Make two spaces in your backpack, then ask again.";
                    if (alive()) page(52);
                } else closeOwned(); break;
            default: closeOwned();
        }
    }
    private void page(int next) {
        if (!alive()) { closeOwned(); return; } stage = (byte) next;transcript=null;
        int s = Native950GoblinDiplomacy.stage(player);
        switch (next) {
            case 0: sendNPCDialogue(Native950GoblinDiplomacy.WARTFACE, NORMAL, "Green armour best."); break;
            case 1:lines(Native950GoblinDiplomacy.BENTNOZE,"No, no, red every time.",Native950GoblinDiplomacy.WARTFACE,"Go away, human, we busy.");break;
            case 2: sendOptionsDialogue("The goblin generals", "Why are you arguing about the colour of your armour?", "Do you want me to pick an armour colour for you?", "Goodbye."); break;
            case 3: sendNPCDialogue(Native950GoblinDiplomacy.BENTNOZE, NORMAL, "We decide to celebrate goblin new century by changing colour of our armour. Brown get boring after a bit. Problem is, we want different change."); break;
            case 4: sendOptionsDialogue("Pick a colour", "You should wear red.", "You should wear green.", "What about a different colour?"); break;
            case 5: sendNPCDialogue(Native950GoblinDiplomacy.WARTFACE, NORMAL, "Human not know anything! If we wear red then whole village be ugly like YOU! Go away, human."); break;
            case 6: sendNPCDialogue(Native950GoblinDiplomacy.BENTNOZE, NORMAL, "Why we have to do what human say? Human not boss of us! Go away, human."); break;
            case 7: sendNPCDialogue(Native950GoblinDiplomacy.BENTNOZE, NORMAL, "Different colour? Me dunno what that look like. Have to see armour before we decide. Orange armour might be good. Will you bring us orange armour?"); break;
            case 8: sendOptionsDialogue("Start Goblin Diplomacy?", "Accept Quest", "Not right now"); break;
            case 9: sendNPCDialogue(Native950GoblinDiplomacy.WARTFACE, NORMAL, "Yep, bring us orange armour! There some spare goblin armour in crates around village, and you dye it orange."); break;
            case 10: sendNPCDialogue(npc.getId(), NORMAL, "Human! Have you brought us " + Native950GoblinDiplomacy.colour(s) + " armour yet?"); break;
            case 11: sendOptionsDialogue("The goblin generals", "Where am I meant to get " + Native950GoblinDiplomacy.colour(s) + " armour?", "I have some " + Native950GoblinDiplomacy.colour(s) + " armour here.", "Goodbye."); break;
            case 12: sendNPCDialogue(Native950GoblinDiplomacy.BENTNOZE, NORMAL, s == Native950GoblinDiplomacy.BROWN_ASKED ? "Brown armour is just goblin armour like it always was. There spare armour in crates around village: behind our hut, by west hut, and up ladder by gate."
                    : "First you get goblin armour from spare crates around village: behind our hut, by west hut, and up ladder by gate..."); break;
            case 13: sendNPCDialogue(Native950GoblinDiplomacy.WARTFACE, NORMAL, s == Native950GoblinDiplomacy.BROWN_ASKED ? "Bring plain brown armour. No dye this time!"
                    : "...and then you dye it " + Native950GoblinDiplomacy.colour(s) + "! Some goblin stole dye from old witch in Draynor Village. Maybe she make more dye for you."); break;
            case 14: case 52: sendNPCDialogue(npc.getId(), NORMAL, detail); break;
            case 21:case 31:case 41:lines(Native950GoblinDiplomacy.WARTFACE,"Grubfoot!",
                    s==Native950GoblinDiplomacy.BLUE_ASKED?Native950GoblinDiplomacy.GRUBFOOT_ORANGE:s==Native950GoblinDiplomacy.BROWN_ASKED?Native950GoblinDiplomacy.GRUBFOOT_BLUE:Native950GoblinDiplomacy.GRUBFOOT_BROWN,"Yes General Wartface sir?",
                    Native950GoblinDiplomacy.WARTFACE,"Put on this armour!");break;
            case 22: sendDialogue("Grubfoot goes into the changing room... and emerges wearing orange armour."); break;
            case 23:lines(Native950GoblinDiplomacy.GRUBFOOT_ORANGE,"What do you think?",Native950GoblinDiplomacy.WARTFACE,"No I don't like that much.",
                    Native950GoblinDiplomacy.BENTNOZE,"It clashes with skin colour.",Native950GoblinDiplomacy.WARTFACE,"We need darker colour, like blue.",Native950GoblinDiplomacy.WARTFACE,"Human! Get us blue armour!");break;
            case 32: sendDialogue("Grubfoot goes into the changing room... and emerges wearing blue armour."); break;
            case 33:lines(Native950GoblinDiplomacy.GRUBFOOT_BLUE,"What do you think?",Native950GoblinDiplomacy.BENTNOZE,"That not right. Not goblin colour at all.",
                    Native950GoblinDiplomacy.WARTFACE,"Goblins wear dark earthy colours like brown.",Native950GoblinDiplomacy.WARTFACE,"Human! Get us brown armour!");break;
            case 42: sendDialogue("Grubfoot goes into the changing room... and emerges wearing brown armour."); break;
            case 43: sendNPCDialogue(Native950GoblinDiplomacy.WARTFACE, NORMAL, "That better! Brown armour best. We wear brown, like we always did. Everyone stop fighting now."); break;
            case 44: sendNPCDialogue(Native950GoblinDiplomacy.BENTNOZE, NORMAL, Native950GoblinDiplomacy.rewarded(player) ? "Thank you, human. Have a gold bar and this lamp for your trouble."
                    : "Thank you, human. We keep your gold bar and lamp until you make room for them. Ask us when you have space."); break;
            case 50: sendNPCDialogue(npc.getId(), NORMAL, "We still have your gold bar and lamp, human."); break;
            case 51: sendOptionsDialogue("The goblin generals", "Collect my quest rewards.", "I'll return later."); break;
            case 53: sendNPCDialogue(npc.getId(), NORMAL, "Brown armour best. Thank you for helping us, human. Now go away, we busy."); break;
            case 60: sendNPCDialogue(npc.getId(), NORMAL, "Your saved quest progress is unavailable. Nothing has been changed, but we cannot continue from it."); break;
            case 70: sendNPCDialogue(npc.getId(), NORMAL, npc.getId() == Native950GoblinDiplomacy.GRUBFOOT_ORANGE ? "Me not like this orange armour. It make me look like that orange fruit thing."
                    : npc.getId() == Native950GoblinDiplomacy.GRUBFOOT_BLUE ? "Me not like this blue colour. It make me feel kind of sad." : "Grubfoot wear brown armour again. Grubfoot happy now."); break;
            default: closeOwned();
        }
    }
    private void lines(Object... pages){transcript=pages;transcriptIndex=0;showTranscriptPage();}
    boolean hasMoreTranscriptPages(){return transcript!=null&&transcriptIndex+2<transcript.length;}
    private void showTranscriptPage(){sendNPCDialogue((Integer)transcript[transcriptIndex],NORMAL,(String)transcript[transcriptIndex+1]);}
    @Override public void finish() { }
}
