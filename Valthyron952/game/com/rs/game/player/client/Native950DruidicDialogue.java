package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;
import io.netty.channel.Channel;

/** Dialogue adapted from the supplied Transcript:Druidic Ritual snapshot (live revision 36850672).
 * The existing atomic quest exchanges and narrated ritual remain unchanged. */
public final class Native950DruidicDialogue extends Dialogue {
    private final NPC npc;
    private final int slot;
    private final Item fish;
    private Channel owner;
    private String detail;
    private Object[] transcript;
    private int transcriptIndex;
    public Native950DruidicDialogue(NPC npc){this.npc=npc;slot=-1;fish=null;}
    public Native950DruidicDialogue(int slot,Item fish){npc=null;this.slot=slot;this.fish=fish;}
    private boolean alive(){return owner==player.getRealChannel()&&Native950DruidicRitual.ready(player)
            &&(npc==null?slot>=0&&slot<28&&player.getInventory().getItem(slot)==fish:Native950DruidicRitual.near(player,npc));}
    @Override public void start(){
        owner=player.getRealChannel();if(!alive()){end();return;}
        if(npc==null){page(100);return;}
        int quest=Native950DruidicRitual.stage(player),flags=Native950DruidicRitual.flags(player);
        if(!Native950DruidicRitual.valid(player)){page(92);return;}
        if(Native950DruidicRitual.status(player)==2){page(90);return;}
        if(npc.getId()==Native950DruidicRitual.KAQEMEEX){page(quest==0?0:2);return;}
        if(quest!=Native950DruidicRitual.STARTED){page(91);return;}
        if((flags&Native950DruidicRitual.RITUAL)!=0)page(24);
        else if((flags&Native950DruidicRitual.PREPARED)!=0)page(22);
        else if((flags&Native950DruidicRitual.BRIEFED)==0)page(10);
        else page(Native950DruidicRitual.ingredients(player)?20:30);
    }
    @Override public void run(int interfaceId,int componentId){
        if(!alive()){end();return;}
        boolean option=stage==1||stage==11||stage==21||stage==31||stage==40||stage==42||stage==46||stage==50||stage==100;
        if(option?(interfaceId!=1188||componentId<8||componentId>28||(componentId-8)%5!=0):!((interfaceId==1184||interfaceId==1191)&&componentId==15||interfaceId==1186&&componentId==8))return;
        if(hasMoreTranscriptPages()){transcriptIndex+=2;showTranscriptPage();return;}
        switch(stage){
            case 0:page(40);break;
            case 40:if(componentId==OPTION_1)page(41);else if(componentId==OPTION_2)page(45);else if(componentId==OPTION_3)page(49);else end();break;
            case 41:page(42);break;
            case 42:if(componentId==OPTION_1)page(44);else if(componentId==OPTION_2)page(43);else end();break;
            case 43:page(44);break;
            case 44:page(1);break;
            case 45:page(46);break;
            case 46:if(componentId==OPTION_1)page(47);else if(componentId==OPTION_2)page(48);else if(componentId==OPTION_3)page(54);else if(componentId==OPTION_4)page(55);else end();break;
            case 47:case 48:case 54:page(40);break;
            case 49:page(50);break;
            case 50:if(componentId==OPTION_1)page(41);else if(componentId==OPTION_2)page(55);else end();break;
            case 1:
                if(componentId==OPTION_1&&Native950QuestRegistry.start(player,Native950DruidicRitual.QUEST_KEY))page(3);else if(componentId==OPTION_2)page(56);else end();break;
            case 2:case 3:case 13:case 25:case 55:case 56:case 90:case 91:case 92:end();break;
            case 10:page(11);break;
            case 11:
                if(componentId==OPTION_4){if(Native950DruidicRitual.brief(player,npc))page(13);else {detail="Make room for the empty vial, then speak to Sanfew again.";page(25);}}
                else if(componentId==OPTION_1)page(14);
                else if(componentId==OPTION_2)page(15);
                else if(componentId==OPTION_3)page(16);
                else end();break;
            case 12:case 14:case 15:case 16:page(11);break;
            case 20:page(21);break;
            case 21:
                if(componentId!=OPTION_1){end();return;}
                if(Native950DruidicRitual.prepare(player,npc))page(22);
                else {detail="The ingredients could not be handed over. Check your backpack and try again.";page(25);}break;
            case 22:page(23);break;
            case 23:
                if(Native950DruidicRitual.witness(player,npc))page(24);else end();break;
            case 24:
                if(!Native950DruidicRitual.finish(player,npc)){detail="Make room for two noted rewards, then speak to Sanfew again. Your progress is saved.";page(25);return;}
                end();Native950QuestRegistry.complete(player,Native950DruidicRitual.QUEST_KEY);break;
            case 30:page(31);break;
            case 31:
                if(componentId==OPTION_1)page(33);
                else if(componentId==OPTION_2){detail=Native950DruidicRitual.brief(player,npc)?"Keep the empty vial for the spring. If you already have one, use that vial.":"Make room for an empty vial first.";page(32);}
                else end();break;
            case 32:page(31);break;
            case 33:page(11);break;
            case 100:
                if(componentId==OPTION_1){boolean made=Native950DruidicRitual.scales(player,slot,fish);end();player.sendMessage(made?"You carefully chip some scales from the stone fish.":"You need Sanfew's task and a chisel in your backpack or tool belt.");}
                else {end();if(componentId!=OPTION_4)player.sendMessage("That tool will not gather the stone scales. The fish is unchanged.");}break;
            default:end();
        }
    }
    private void page(int next){
        if(!alive()){end();return;}stage=(byte)next;transcript=null;
        final int k=Native950DruidicRitual.KAQEMEEX,s=Native950DruidicRitual.SANFEW;
        switch(next){
            case 0:sendNPCDialogue(k,NORMAL,"What brings you to our holy monument? I sense the hand of Guthix in your arrival. Maybe you can help me with something.");break;
            case 40:sendOptionsDialogue("Select an Option","What do you need help with?","Who are you?","Did you build this?");break;
            case 41:lines(k,"I have a worthwhile quest for you, actually. You have about you the air of a wandering hero, and I sense you can aid us.",k,"You are aware, are you not, that we worship Guthix; the god of balance?");break;
            case 42:sendOptionsDialogue("Select an Option","I'm pretty sure I've heard that before.","Not really. What can you tell me about him?");break;
            case 43:case 54:lines(k,"Guthix is the oldest and most powerful god in Gielinor. His existence is vital to this world. He is the god of balance, and nature.",k,"He exists in the trees and the flowers; the water and the rocks. He is everywhere. His purpose is to ensure balance in everything in this world and, as such, we worship him.");break;
            case 44:lines(k,"Well, anyway, we wish to contribute our strength to those soldiers who are fighting to protect us. However, Guthix sits in balance on the matter.",
                    k,"All the omens show that he favours neither side more than the other, because on a global scale the trolls' chaos and disorder are relatively minor.",
                    -1,"How can I help with this?",k,"In Taverley there is a herbalist, Sanfew. He is researching a potion we can offer to Guthix to bring our plight to his attention.",
                    k,"The trolls represent disorder. For us it is a major, immediate imbalance of the elements of harmony. But we need to call upon Guthix to right it will all haste.",
                    k,"The potion is specifically called the ointment of imbalance. If it is applied to the stone it will call Guthix's attention to our plight.",
                    k,"Once he sees the chaos the trolls have brought, he will turn his power against them, and our star will once more be in the ascendant.",
                    k,"I would ask you hero, to go and help Sanfew with whatever he requests. With your help I am sure we can create the potion and perform the ritual.");break;
            case 45:sendNPCDialogue(k,NORMAL,"We are the druids of Guthix. We worship our god at our famous stone circle.");break;
            case 46:sendOptionsDialogue("Select an Option","Are you the head priest here?","Well you are all druids, but what about you personally?","So what can you tell me about Guthix?","Well, I'll be on my way now.");break;
            case 47:lines(k,"We druids do not believe in the concept of a 'head priest' as such. We are all equally skilled and of equal importance in the eyes of Guthix.",
                    -1,"But doesn't that make things confusing? How do you get anything done?",k,"While it may be confusing to the uninitiated like yourself, it works quite well in practice.",
                    k,"Consider the mighty oak tree...",-1,"The oak tree?",k,"Exactly. The tree is strong only because the rains replenish it and the earth nourishes it.",
                    k,"If the earth was dry, it would not grow, and in turn would not support the insects, the birds, the squirrels...",-1,"The lumberjacks?",
                    k,"Well...in a way you are right...as the felling of the trees opens space for fresh growth.",k,"I feel this description is getting a little away from me.",
                    k,"In the end, if I issue an order it will be obeyed only if my peers feel that it is a worthy order to follow.");break;
            case 48:lines(k,"I am the druid Kaqemeex. Holder of the skill cape of Herblore.",-1,"Cakemix? Your name is Cakemix?",
                    k,"No...My name is Kaqemeex. Ka-Q-e-ME-ex. The emphasis is on the 'q' and the 'me'. I can't understand how so many people get that wrong.",
                    k,"Tell me, why are you trying not to laugh?",-1,"I'm not! I just...thought I was going to sneeze is all.",k,"The woods are in bloom; maybe you have hay fever. I think we have a potion for that somewhere.");break;
            case 49:lines(k,"What, personally? No, of course I didn't. However, our forefathers did. The first druids of Guthix built many stone circles across these lands over eight hundred years ago.",k,"Unfortunately, we only know of two remaining, and of those only one is usable by us.");break;
            case 50:sendOptionsDialogue("Select an Option","I'm in search of a quest","Well, I'll be on my way now.");break;
            case 55:sendNPCDialogue(k,NORMAL,"Goodbye adventurer. I forsee we shall meet again.");break;
            case 56:lines(-1,"No, that doesn't sound very interesting.",k,"I will not try and change your mind adventurer. Some day when you have matured you may reconsider your position. We will wait until then.");break;
            case 1:sendOptionsDialogue("Start Druidic Ritual?","Accept Quest","Not Right Now");break;
            case 2:sendNPCDialogue(k,NORMAL,"Hello again. To continue in your quest you will need to speak to my fellow druid Sanfew in his house to the south of Taverley.");break;
            case 3:lines(-1,"Ok, I will try and help.",k,"Excellent. Go to the last house on this side of the riverbank to the south of Taverley and speak to Sanfew who is working on the potion for the ritual. He knows what is required to complete it thanks to his studies.",-1,"Will do.");break;
            case 10:lines(s,"What can I do for you young 'un?",-1,"I've been sent to help make an ointment of imbalance for Kaqemeex.",s,"Have you now? Well, aren't I the lucky one?",
                    s,"You may be good at bashin' trolls, young 'un, but this will take a little more thinking for you to get done.",s,"I've got a list of things I need you to retrieve for the potion. Don't you go worrying about mixing it up, just leave that to me.",
                    s,"Now, let me see, what was it I needed again?",s,"Oh, I remember. I need you to get me a vial of 'untainted living water'.",s,"After that, you can get me some wandering wyrmwood.",s,"And while you are by the lake, you can catch me a stone fish and get some of the scales.");break;
            case 11:sendOptionsDialogue("Select an Option","Where can I find the water?","Where can I find the wandering wyrmwood?","Where can I find the stone fish?","Ok, I'll do that then.");break;
            case 12:case 32:sendNPCDialogue(npc.getId(),NORMAL,detail);break;
            case 13:sendNPCDialogue(s,NORMAL,"Well thank you very much! So nice to see some polite young people around for a change.");break;
            case 14:lines(s,"It is said that there is a spring of living water. I've heard some trolls have gone and mucked about with it, but what we need is untainted by whatever modern hokum they have brought.",s,"Just take a vial and fill it up from that water source. That's all you need from there.");break;
            case 15:lines(s,"Well I heard there is a patch of land on the southern shore of the lake to the south of Taverley where the ground is so fertile the plants can get up and walk.",s,"You can't really miss it because of...you know...all the plants walking around.",s,"Wait until one of the gets up and walks off, then pluck some leaves off it. If you try it when it is still planted it will not work, as if it has to be from wandering, wandering wyrmwood.");break;
            case 16:lines(s,"The magic in the lake to the south of Taverley makes stone fish appear from time to time.",s,"The pebbles at the bottom of the lake just up and start swimming about, and before you know it, they've turned into a fish.",s,"They love gold, so go down there and bait a hook with a gold coin and you'll be sure to catch one.",s,"I don't need the whole thing, just scrape off some of the scales with a chisel and let it go free again.");break;
            case 20:sendNPCDialogue(s,NORMAL,"Did you bring me the required ingredients for the potion?");break;
            case 21:sendOptionsDialogue("Hand over the ingredients?","Yes, make the ointment.","Not yet.");break;
            case 22:lines(-2,"Sanfew mixes up the potion.",s,"There we go. Now, take this back to Kaqemeex at the stone circle and we'll be fixed up and ready!");break;
            case 23:lines(-2,"The druids gather around the altar of Guthix at the stone circle.",k,"Guthix, lord of balance, hear us!",k,"In the name of all beasts and plants, from the humblest mouse to the mightiest of dragons.",
                    k,"From the tiniest blade of grass to the tallest oak...",s,"What are you gabbling about, young Kaqemeex?",s,"The ritual just calls for you pouring the Ointment on the stone. Are you trying to put us all to sleep?",
                    k,"Well forgive me for trying to add a little gravity to the moment.",-2,"Kaqemeex pours the ointment on the stone circle.",k,"Accept our sacrifice, Guthix; witness our devotion!",
                    s,"Well, did it work?",-2,"A beam of light shines on the altar and flora grows around it.",k,"I feel that our prayers have been answered.",k,"Guthix's will has turned against the trolls!",s,"Well, this calls for a celebration! Where's the mead?");break;
            case 24:sendNPCDialogue(k,NORMAL,"Don't forget, these notes must be exchanged at a bank for the real items before you can use them in your Herblore studies.");break;
            case 25:sendDialogue(detail);break;
            case 30:sendNPCDialogue(s,NORMAL,"Did you bring me the required ingredients for the potion?");break;
            case 31:sendOptionsDialogue("Select an Option","What items did you want me to get again?","I need an empty vial.","I'll get on with it.");break;
            case 33:lines(s,"Trouble with your memory eh young 'un? I blame all that loud music and fancy dancin' you lot get up to.",s,"I need you to get me a vial of 'untainted living water' from down in the enchanted cave.",
                    -2,"You can get there through a cave entrance near the fishing spot to the north-west.",s,"You can get me some wandering wyrmwood from down by the lake to the south of Taverley.",s,"They grow down to the south of the lake, in a tangle of other weeds. It's where the water's power is strongest.",
                    s,"I need you to catch me a stone fish from the lake to the south of here and get some of the scales.",s,"Last I heard, there was a spot where those fish liked to congregate, over to the west of the lake.");break;
            case 90:sendNPCDialogue(npc.getId(),NORMAL,npc.getId()==k?"Welcome back to our circle.":"What can I do for you young 'un?");break;
            case 91:sendNPCDialogue(npc.getId(),NORMAL,"Kaqemeex is seeking help at the stone circle. Speak to him first.");break;
            case 92:sendNPCDialogue(npc.getId(),NORMAL,"Your saved quest progress is unavailable. Nothing has been changed, but I cannot continue the ritual from it.");break;
            case 100:sendOptionsDialogue("Gather the stone fish's scales with...","A chisel","A knife","A hammer","Leave the fish alone");break;
            default:end();
        }
    }
    private void lines(Object... pages){transcript=pages;transcriptIndex=0;showTranscriptPage();}
    boolean hasMoreTranscriptPages(){return transcript!=null&&transcriptIndex+2<transcript.length;}
    private void showTranscriptPage(){
        int speaker=(Integer)transcript[transcriptIndex];String text=(String)transcript[transcriptIndex+1];
        if(speaker==-1)sendPlayerDialogue(NORMAL,text);else if(speaker==-2)sendDialogue(text);else sendNPCDialogue(speaker,NORMAL,text);
    }
    @Override public void finish() { }
}
