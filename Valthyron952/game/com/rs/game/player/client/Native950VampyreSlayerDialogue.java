package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;

/** Morgan and Harlow dialogue adapted from the supplied Transcript:Vampyre Slayer (live revision 37179230).
 * Local transaction-failure messages, the bartender purchase and the lamp picker retain their supported behaviour. */
public final class Native950VampyreSlayerDialogue extends Dialogue {
    private final NPC npc; private final int slot; private final Item lamp;
    private Channel owner; private Object controller; private WorldTile anchor; private String detail;
    private Object[] transcript; private int transcriptIndex; private boolean askMorganToFight;
    public Native950VampyreSlayerDialogue(NPC npc) { this.npc = npc; slot = -1; lamp = null; }
    public Native950VampyreSlayerDialogue(int slot, Item lamp) { npc = null; this.slot = slot; this.lamp = lamp; }
    private boolean alive() {
        if (player.getDialogueManager().getDialogue() != this || owner != player.getRealChannel() || controller != player.getControlerManager().getControler()) return false;
        if (npc == null) return Native950VampyreSlayer.ready(player) && slot >= 0 && slot < 28 && player.getInventory().getItem(slot) == lamp;
        return anchor.matches(npc) && Native950VampyreSlayer.near(player, npc);
    }
    private void closeOwned() { if (player.getDialogueManager().getDialogue() == this) end(); }
    @Override public void start() {
        owner = player.getRealChannel(); controller = player.getControlerManager().getControler(); anchor = npc == null ? null : new WorldTile(npc);
        if (!alive()) { closeOwned(); return; }
        if (npc == null) { page(80); return; }
        if (!Native950VampyreSlayer.valid(player)) { page(90); return; }
        int s = Native950VampyreSlayer.stage(player);
        if (Native950VampyreSlayer.bartender(npc)) { page(70); return; }
        if (Native950VampyreSlayer.harlow(npc)) {
            if (s == 0) page(50); else if (s == Native950VampyreSlayer.STARTED) page(Native950VampyreSlayer.askedBeer(player)?51:54);
            else if (s == Native950VampyreSlayer.TAUGHT) { detail = Native950VampyreSlayer.slain(player) ? "Good jobsh. Go tell Morgan and leave me alone." : Native950VampyreSlayer.replace(player, npc); if (alive()) page(60); }
            else page(61);
            return;
        }
        if (s == 0) page(0); else if (s == Native950VampyreSlayer.STARTED) page(10);
        else if (s == Native950VampyreSlayer.TAUGHT) { if (Native950VampyreSlayer.slain(player)) page(30); else page(20); }
        else page(Native950VampyreSlayer.rewarded(player) ? 43 : 40);
    }
    @Override public void run(int face, int component) {
        if (!alive()) { closeOwned(); return; }
        boolean option = stage == 1 || stage == 3 || stage == 11 || stage == 41 || stage == 52 || stage == 57 || stage == 71 || stage == 80 || stage == 81;
        if (option ? (face != 1188 || component < 8 || component > 28 || (component - 8) % 5 != 0) : !((face == 1184 || face == 1191) && component == 15 || face == 1186 && component == 8)) return;
        if(hasMoreTranscriptPages()){transcriptIndex+=2;showTranscriptPage();return;}
        switch (stage) {
            case 0: page(1); break;
            case 1: if (component == OPTION_1 || component == OPTION_2) { askMorganToFight=component==OPTION_2;page(2); } else closeOwned(); break;
            case 2: page(3); break;
            case 3: if (component == OPTION_1 && Native950QuestRegistry.start(player, Native950VampyreSlayer.QUEST_KEY)) page(4); else if(component==OPTION_2)page(5);else closeOwned(); break;
            case 4: case 5: case 12: case 13: case 21: case 42: case 43: case 50: case 53: case 55: case 56: case 58: case 60: case 61: case 72: case 90: closeOwned(); break;
            case 10: page(11); break;
            case 11: if (component == OPTION_1) page(12); else if (component == OPTION_2) page(13); else closeOwned(); break;
            case 20: closeOwned(); break;
            case 30:
                if (!Native950VampyreSlayer.complete(player, npc)) { closeOwned(); return; }
                detail = Native950VampyreSlayer.rewarded(player) ? "Here, take this lamp as a reward. Draynor Village is saved!" : "I have a lamp for you, but you need to clear a space in your backpack first. I will keep it until then.";
                if (alive()) page(31); break;
            case 31:
                end();
                Native950QuestRegistry.complete(player, Native950VampyreSlayer.QUEST_KEY);
                break;
            case 40: page(41); break;
            case 41:
                if (component == OPTION_1) { detail = Native950VampyreSlayer.claimRewards(player, npc) ? "Here, take this lamp as a reward. Saradomin bless you!" : "Please clear a space in your backpack first."; if (alive()) page(42); }
                else closeOwned(); break;
            case 51: page(52); break;
            case 54:page(57);break;
            case 57:if(component==OPTION_1)page(58);else if(component==OPTION_2)page(59);else if(component==OPTION_3)page(62);else closeOwned();break;
            case 59:case 62:page(63);break;
            case 63:Native950VampyreSlayer.askBeer(player);closeOwned();break;
            case 52:
                if (component == OPTION_1) {
                    if (!Native950QuestExchange.ordinaryHeld(player, Native950VampyreSlayer.BEER, 1)) { page(56); return; }
                    if (Native950VampyreSlayer.teach(player, npc)) page(53); else page(55);
                } else closeOwned(); break;
            case 70: page(71); break;
            case 71:
                if (component == OPTION_1) { detail = Native950VampyreSlayer.buyBeer(player, npc) ? "One beer, that'll be 2 coins. Enjoy." : "You need 2 coins in your backpack, and room for the glass."; if (alive()) page(72); }
                else closeOwned(); break;
            case 80:
                if (component == OPTION_5) page(81);
                else rub(component == OPTION_1 ? Skills.ATTACK : component == OPTION_2 ? Skills.STRENGTH : component == OPTION_3 ? Skills.DEFENCE : component == OPTION_4 ? Skills.HITPOINTS : -1); break;
            case 81:
                if (component == OPTION_4) page(80);
                else rub(component == OPTION_1 ? Skills.RANGE : component == OPTION_2 ? Skills.MAGIC : component == OPTION_3 ? Skills.NECROMANCY : -1); break;
            default: closeOwned();
        }
    }
    private void rub(int skill) {
        if (skill < 0) { closeOwned(); return; }
        boolean level = player.getSkills().getLevelForXp(skill) >= Native950VampyreSlayer.LAMP_LEVEL;
        boolean made = level && Native950VampyreSlayer.rubLamp(player, slot, lamp, skill);
        end();
        player.sendMessage(made ? "The lamp grants you " + String.format(java.util.Locale.US, "%,d", Native950VampyreSlayer.LAMP_XP) + " " + Native950VampyreSlayer.skillName(skill) + " XP."
                : !level ? "You need level " + Native950VampyreSlayer.LAMP_LEVEL + " " + Native950VampyreSlayer.skillName(skill) + " to claim the lamp in that skill."
                : "The lamp stays unrubbed; your experience may be locked or the lamp changed.");
    }
    private void page(int next) {
        if (!alive()) { closeOwned(); return; } stage = (byte) next;transcript=null;
        final int z=npc==null?-2:npc.getId();
        switch (next) {
            case 0: lines(z,"Praise Saradomin! He has brought you here to save us all!",-1,"Wha-",z,"He has guided your steps to my door, so that I may beseech you to save my village from a terrible threat!"); break;
            case 1: sendOptionsDialogue("Morgan", "What terrible threat?", "Why don't you save your own village?", "Goodbye."); break;
            case 2: {
                java.util.List<Object> pages=new java.util.ArrayList<>();
                if(askMorganToFight){pages.add(-1);pages.add("Why don't you save your own village?");pages.add(z);pages.add("I, I, I couldn't. The fear grips me like a hand. I tremble at the the idea of leaving my house!");}
                java.util.Collections.addAll(pages,-1,"What is this terrible threat?",z,"Our village is plagued by a vampyre. He visits us frequently and demands blood payments or he will terrorise us all!",
                        -1,"The vampyre showed up all of a sudden and started attacking your village?",z,"I don't know, I just moved here with my wife. We'd move on again, but we're down on our luck and can't afford to.",
                        z,"Besides, I don't want to abandon other innocents to this fate. This could be a good community, if only that vampyre would leave us.",z,"Will you help me, brave adventurer?");
                lines(pages.toArray());break;
            }
            case 3: sendOptionsDialogue("Start Vampyre Slayer?", "Accept Quest", "Not right now"); break;
            case 4: lines(-1,"Yes, I'll help you.",z,"Wonderful! You will succeed, I'm sure of it. You are very brave to take this on, but I think you should speak to my friend Harlow before you do anything else.",
                    -1,"Who is this Harlow?",z,"He is a retired vampyre slayer! I met him when I was a missionary, long ago. He will be able to advise you on the best methods to vanquish this vampyre.",
                    -1,"You already know a vampyre slayer? What do you need me for?",z,"Harlow is...past his prime. He's seen too many evil things in his life and, to forget them, he drinks himself into oblivion. I fear he will slay vampyres no more.",
                    -1,"Where can I find this Harlow?",z,"He spends his time at the Blue Moon inn, located in Varrock. If you enter Varrock from the south, it is the second building on your right. I'm sure it's fill with lively people, so you shouldn't miss it.",
                    -1,"Okay, I'll go find Harlow.",z,"May Saradomin protect you, my friend!"); break;
            case 5: lines(-1,"No, I think not.",z,"Oh. Then I guess Saradomin did not send you in my time of need.");break;
            case 10: sendNPCDialogue(npc.getId(), NORMAL, "How can I help, brave adventurer?"); break;
            case 11: sendOptionsDialogue("Morgan", "What do I need to do?", "How do I find Harlow?", "Never mind."); break;
            case 12: lines(-1,"What do I need to do?",z,"Well, ultimately, you need to slay the vampyre plaguing my village. But, right now, you should speak to Harlow in Varrock. He will tell you the secrets to vampyre slaying."); break;
            case 13: lines(-1,"How do I find Harlow?",z,"Leave Draynor Village heading north-east. Cross the River Lum and head north to Varrock.",z,"Enter Varrock from the south and on your right should be a pub called the Blue Moon inn. Harlow should be in there: drinking, no doubt."); break;
            case 20: equipmentPages(z); break;
            case 21: sendNPCDialogue(z, NORMAL, "Please hurry and slay that vampyre!"); break;
            case 30: lines(-1,"I've killed the vampyre!",z,"Praise Saradomin! Bless you! We are all saved, the vampyre is slain!"); break;
            case 31: case 42: case 60: case 72: sendNPCDialogue(npc.getId(), NORMAL, detail); break;
            case 40: sendNPCDialogue(npc.getId(), NORMAL, "I still have your reward, brave adventurer."); break;
            case 41: sendOptionsDialogue("Morgan", "Collect my reward.", "I'll return later."); break;
            case 43: sendNPCDialogue(z, NORMAL, "I cannot thank you enough, "+player.getDisplayName()+". My wife and I can truly start a new life here in Draynor, now that the threat of the vampyre is gone."); break;
            case 50: sendNPCDialogue(z, NORMAL, "Buy me a drrink pleassh."); break;
            case 51: sendNPCDialogue(z, NORMAL, "Did you buy ush a drrink?"); break;
            case 54:sendNPCDialogue(z,NORMAL,"Buy me a drrink pleassh.");break;
            case 57:sendOptionsDialogue("Select an Option","No, you've had enough.","Are you Dr Harlow, the famous vampyre slayer?","You couldn't possibly be Dr Harlow, you're just a drunk.");break;
            case 58:lines(-1,"No, you've had enough.",z,"Pssssh, I never have enough!");break;
            case 59:lines(-1,"Are you Dr Harlow, the famous vampyre slayer?",z,"Dependsh whose ashking.",-1,"Your friend Morgan sent me. He said you could teach me how to slay a vampyre.",z,"Shure, I can teash you. I wash the best vampyre shhlayer ever.");break;
            case 62:lines(-1,"You couldn't possibly be Dr Harlow, you're just a drunk.",z,"Of coursh I'm Dr Harlow. I'm famoush! I've shlayed more vampyresh than a pup like you could imagine.",-1,"I think Morgan must have been mistaken. There is no way you could teach me to slay a vampyre, you can barely walk!",z,"I'm the besht in the business. No one could teash you what I know.",z,"No one else has sheen what I've sheen.");break;
            case 63:lines(z,"Buy me a beer and I'll teash you.",-1,"Your good friend Morgan is living in fear of a vampyre and all you can think about is beer?",z,"Buy ush a drink anyway.");break;
            case 52: sendOptionsDialogue("Dr Harlow", "Here's a beer.", "I'll come back with a beer."); break;
            case 53: lines(-2,"You give a beer to Dr Harlow.",z,"Cheersh, matey.",-1,"So, tell me how to kill vampyres then.",
                    z,"Yes, yes, vampyres. I was very good at killing 'em once.",z,"Vampyre slaying is not to be undertaken lightly. You must go in prepared, or you will die.",z,"*Sigh*",
                    z,"A stake is an essential tool for any vampyre slayer. The stake must be used in the final blow against the vampyre or his dark magic will regenerate him to full health.",
                    z,"I always carry a spare, so you can have one.",-2,"Dr Harlow hands you a stake.",z,"You need a special hammer as well, to drive it in properly.",z,"Hmm, I think I have a spare hammer you can have.",-2,"Dr Harlow hands you a strange hammer.",
                    z,"One last thing. It's wise to carry garlic with you; vampyres are slightly weakened if they can smell garlic.",z,"Garlic is pretty common, I know I always advised Morgan to keep a supply, so you might be able to get some from him. If not, I know they sell it in Port Sarim.",
                    -1,"Okay, so those are the supplies I need, but how do I actually kill him?",z,"You are an eager one.",z,"Killing a vampyre is DANGEROUS! Never forget that. Go in prepared, with food and armour, but understand that you may die. It's a risk we all take in this business.",
                    z,"I've seen many fine men and women die at the hands of vampyres.",z,"Enter the vampyre's lair and attempt to open the coffin. He should be asleep in there, so try to use the stake on him. As you're new at this, you'll probably just wake him up and the real fight begins.",
                    z,"Fight him until he's nearly dead, and, when the moment is right, stake him through the heart and hammer it in.",z,"It's gruesome, but it's the only way. Once he's dead, speak to Morgan so he can notify the village.",-1,"Thank you very much!"); break;
            case 55: sendNPCDialogue(z, NORMAL, "I have some equipment to give you, but you don't have enough space. Speak to me again when you do."); break;
            case 56: sendPlayerDialogue(NORMAL, "I'll just go and buy one."); break;
            case 61: lines(z,"Buy me a drink pleassh.",z,"Oh, itsh you. What do you want?",-1,"I successfully slayed the vampyre! Morgan's village is now free of threat and all is well.",z,"Well, that calls for a drink to celebrate! How 'bout yoush buy me one?"); break;
            case 70: sendNPCDialogue(npc.getId(), NORMAL, "Welcome to the Blue Moon Inn. What can I get you?"); break;
            case 71: sendOptionsDialogue("Bartender", "A glass of your finest ale please. (2 coins)", "Nothing, thanks."); break;
            case 80: sendOptionsDialogue("Claim 4,825 XP in which skill?", "Attack", "Strength", "Defence", "Constitution", "More choices..."); break;
            case 81: sendOptionsDialogue("Claim 4,825 XP in which skill?", "Ranged", "Magic", "Necromancy", "Back"); break;
            case 90: sendNPCDialogue(npc.getId(), NORMAL, "Your saved quest progress is unavailable. Nothing has been changed, but I cannot continue from it."); break;
            default: closeOwned();
        }
    }
    private void equipmentPages(int z){
        boolean stake=Native950QuestExchange.ordinaryHeld(player,Native950VampyreSlayer.STAKE,1),hammer=Native950VampyreSlayer.hammer(player),garlic=Native950QuestExchange.ordinaryHeld(player,Native950VampyreSlayer.GARLIC,1);
        if(stake&&hammer&&garlic){lines(z,"How can I help, brave adventurer?",-1,"I have everything I need to slay the vampyre. I just wanted to let you know before I attempted.",z,"Don't forget to prepare for the battle! If I have learned nothing else from Harlow, it is that vampyres are fierce opponents.",-1,"Yes, Dr Harlow emphasised that quite often.");return;}
        java.util.List<Object> pages=new java.util.ArrayList<>();
        java.util.Collections.addAll(pages,z,"How can I help, brave adventurer?",-1,"I found out what equipment I need from Dr Harlow.",z,"Oh? And what has he told you to acquire?",-1,stake?"I already have a stake, Harlow gave me a spare.":"Harlow gave me his spare stake, but I don't have it with me.");
        if(!stake)java.util.Collections.addAll(pages,z,"Well, Harlow always kept plenty of stakes with him. You can probably get another from him.");
        java.util.Collections.addAll(pages,-1,hammer?"I have the special hammer made for striking stakes into vampyres.":"Harlow gave me a special hammer, but I'm not sure where I put it.");
        if(!hammer)java.util.Collections.addAll(pages,z,"Hmm, speak to Harlow, he'll probably give you another.");
        java.util.Collections.addAll(pages,-1,garlic?"Harlow said I should carry garlic, so I picked some up. It's quite smelly.":"I still need to get some garlic.");
        if(!garlic)java.util.Collections.addAll(pages,z,"Harlow did tell me to always keep garlic on me. He insisted on constant vigilance against any possible threats.",z,"I used to have a large supply of it, but it's been disappearing. I think my wife dislikes the smell. Feel free to look around and see if you can find any she missed.");
        java.util.Collections.addAll(pages,z,"Please hurry and slay that vampyre!");lines(pages.toArray());
    }
    private void lines(Object... pages){transcript=pages;transcriptIndex=0;showTranscriptPage();}
    boolean hasMoreTranscriptPages(){return transcript!=null&&transcriptIndex+2<transcript.length;}
    private void showTranscriptPage(){int speaker=(Integer)transcript[transcriptIndex];String text=(String)transcript[transcriptIndex+1];if(speaker==-1)sendPlayerDialogue(NORMAL,text);else if(speaker==-2)sendDialogue(text);else sendNPCDialogue(speaker,NORMAL,text);}
    @Override public void finish() { }
}
