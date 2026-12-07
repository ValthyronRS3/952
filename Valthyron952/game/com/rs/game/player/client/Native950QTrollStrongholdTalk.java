package com.rs.game.player.client;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;
import static com.rs.game.player.client.Native950QTrollStronghold.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Quest dialogue adapted from Transcript:Troll Stronghold37180550. */
final class Native950QTrollStrongholdTalk {
    static void talk(Native950QTrollStronghold q,Player p,NPC n){p.getDialogueManager().startDialogue(new Native950QuestScript(()->lines(q,p,n),()->q.valid(p)&&Native950QuestReach.nearNpc(p,n)&&q.handlesNpc(p,n,1)));}
    static List<Step> lines(Native950QTrollStronghold q,Player p,NPC n){
        if(n.getId()==DENULTH){
            if(q.stage(p)==0)return steps(me("Hello!"),say(DENULTH,"Welcome back friend!"),menu("Choose an option:",labels("How goes your fight with the trolls?","See you about, Denulth!"),
                steps(me("How goes your fight with the trolls?"),say(DENULTH,"I'm afraid I have bad news. We made our attack as planned, but we met unexpected resistance."),me("What happened?"),say(DENULTH,"We were ambushed by trolls coming from the north. They captured Dunstan's son, Godric; we tried to follow, but we were repelled at the foot of their stronghold."),menu("Select an option",labels("I'm sorry to hear that.","Is there anything I can do to help?"),steps(me("I'm sorry to hear that."),END),
                    steps(me("Is there anything I can do to help?"),say(DENULTH,"The way to the stronghold is treacherous, friend. Even if you manage to climb your way up, there will be many trolls defending the stronghold."),accept(p,KEY,"Troll Stronghold",steps(me("I'll get Godric back!"),say(DENULTH,"Saradomin be with you, friend! I would send some of my men with you, but none of them are brave enough to follow."),END),steps(me("I'm sorry, there's nothing I can do."),END))))),steps(me("See you about, Denulth!"),END)));
            if(q.stage(p)==COMPLETE)return steps(say(DENULTH,"We are busy preparing for an attack by night. Godric knows of a secret entrance to the stronghold. Once we destroy the stronghold Burthorpe will be safe! Friend, we are indebted to you!"),me("Good luck!"),END);
            if(q.stage(p)>=GODRIC_FREE)return steps(me("I have freed Godric!"),say(DENULTH,"Oh, what great news! You should hurry to tell Dunstan, he will be overjoyed!"),END);
            if(q.flag(p,PRISON_OPEN))return steps(me("I've found my way into the prison."),say(DENULTH,"...and?"),me("That's all."),say(DENULTH,"Hurry, friend. Find a way to free Godric!"),END);
            if(q.flag(p,DAD_DEFEATED))return steps(me("I've defeated the troll champion!"),say(DENULTH,"Hurry, friend! What are you still doing here?"),END);
            return steps(say(DENULTH,"How are you getting on with rescuing Godric?"),me("I haven't found a way to climb up yet."),say(DENULTH,"Hurry, friend! Who knows what they'll do with Godric?"),END);
        }
        if(n.getId()==DUNSTAN){
            if(q.bothFree(p))return steps(me("Has Godric returned home?"),say(DUNSTAN,"He is safe and sound, thanks to you my friend!"),me("I'm glad to hear it."),say(DUNSTAN,"I have very little to offer you by way of thanks, but perhaps you will accept these family heirlooms. They were found by my great-great-grandfather, but we still don't have any idea what they do."),act(()->{q.complete(p,n);return steps(END);}));
            if(q.stage(p)==COMPLETE)return steps(act(()->{if(Native950QuestRewards.owed(p,q))Native950QuestRewards.claim(p,q,REWARD,()->Native950QuestReach.nearNpc(p,n)&&q.at(p,COMPLETE));else Native950QTrollStrongholdLamps.reclaim(q,p,n);return steps(say(DUNSTAN,"He is getting on fine! He has just been promoted to Sergeant! I'm really proud of him!"),END);}));
            return steps(say(DUNSTAN,"Have you managed to rescue Godric yet?"),me("Not yet."),say(DUNSTAN,"Please hurry! Who knows what they will do to him?"),END);
        }
        if(n.getId()==GODRIC){return steps(me("How are you doing in there?"),say(GODRIC,"I'm a little weakened by my stay, but nothing serious. How soon can you get me out of here?"),me(Native950QuestExchange.ordinaryHeld(p,CELL_KEY_1,1)?"I have the key right here.":"I haven't found the key yet."),say(GODRIC,Native950QuestExchange.ordinaryHeld(p,CELL_KEY_1,1)?"Excellent! Unlock this door and I'll have us out of here in no time.":"One of the guards is bound to have it. Find a way to get it off them!"),END);}
        if(n.getId()==EADGAR){return steps(me("How are you doing in there?"),say(EADGAR,"I'm fine! Just dandy! A bit cold, I keep asking them to install a fireplace but they don't listen."),me(Native950QuestExchange.ordinaryHeld(p,CELL_KEY_2,1)?"I have the key right here.":"I don't have the key."),say(EADGAR,Native950QuestExchange.ordinaryHeld(p,CELL_KEY_2,1)?"Well done, well done. Now let me out! That rock is looking at me funny.":"It's on the guard's belt, silly. Free me and I can cook you something good!"),END);}
        return steps(box("He doesn't seem interested in talking right now."),END);
    }
    static void surrender(Native950QTrollStronghold q,Player p,Native950QTrollStrongholdEncounter.Dad dad,long generation){
        p.getDialogueManager().startDialogue(new Native950QuestScript(()->steps(say(DAD,"Stop! You win. Not hurt Dad."),menu("Select an option",labels("I'll be going now.","I'm not done yet! Prepare to die!"),
            steps(me("I'll be going now."),act(()->{dad.decide(generation,false);return steps(END);})),steps(me("I'm not done yet! Prepare to die!"),act(()->{dad.decide(generation,true);return steps(END);})))),()->dad.valid()&&dad.choice&&dad.choiceGeneration==generation));
    }
}
