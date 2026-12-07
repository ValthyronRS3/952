package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.List;
import java.util.function.Supplier;
import static com.rs.game.player.client.Native950QImpressingTheLocals.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Adapted dialogue from the post-invasion Wiki transcript 36851688. Speech is paraphrased;
 * recruitment dependencies, choices and outcomes are preserved. APPROXIMATED: the framework's
 * chatbox Accept/Not Right Now menu replaces retail's Quest Overview. */
final class Native950QImpressingTheLocalsDialogue {
    private Native950QImpressingTheLocalsDialogue(){}
    private static final class Conversation {
        final Native950QImpressingTheLocals q;final Player p;final NPC n;long word;
        Conversation(Native950QImpressingTheLocals q,Player p,NPC n){this.q=q;this.p=p;this.n=n;refresh();}
        void refresh(){word=q.word(p);}
        boolean current(){return q.word(p)==word&&q.valid(p)&&q.questNpc(n)&&Native950QuestReach.nearNpc(p,n);}
        Step change(int branch,int old,int next){return act(()->{if(!current()||!q.advance(p,n,branch,old,next))return steps(END);refresh();return null;});}
        Step then(Supplier<List<Step>> action){return act(()->current()?action.get():steps(END));}
        List<Step> stan(){
            if(q.at(p,COMPLETE))return steps(say(STAN,"Find Jed, captain. Bring our people home."));
            if(q.at(p,ASSEMBLED))return finish();
            if(q.at(p,STARTED))return crew();
            return steps(say(STAN,"Jed stole two ships from me. He used the second to raid the jail here in Port Sarim."),
                me("Why attack a jail?"),say(STAN,"He belongs to the Skulls, a gang of slave traders. Prisoners made easy targets. Something precious to me was aboard that ship, too."),
                say(STAN,"I need someone I can trust to sail east. Sea monsters drove my business away from Wushanko years ago, but if Jed can sail there, perhaps we can return."),
                me("You want me to command a ship? I don't have a vessel or a crew."),
                say(STAN,"The people of Port Sarim helped build a fast interceptor: Sarim's Revenge. I'll entrust her to you, in return for your help."),
                say(STAN,"First you must recruit three officers: a quartermaster, a navigator and a bosun. Will you be my new captain?"),
                menu("Impressing the Locals",labels("Accept Quest","Not Right Now"),
                    steps(then(()->{if(!q.at(p,0)||!Native950QuestRegistry.start(p,KEY))return steps(END);refresh();return steps(
                        me("I'll take the job. Where should I look for officers?"),say(STAN,"A quartermaster will be your second-in-command. A navigator will keep your course, and a bosun will maintain the ship."),then(this::crew));})),
                    steps(me("I can't take this on at the moment."))));
        }
        List<Step> crew(){return steps(menu("Talk about crew.",labels("About a quartermaster.","About a navigator.","About a bosun.","Never mind."),
                steps(then(()->lead(Q))),steps(then(()->lead(N))),steps(then(()->lead(B))),steps(END)));}
        List<Step> lead(int which){
            int state=q.branch(p,which);List<Step> lines;
            if(which==Q){
                if(state==3)lines=steps(me("Gully has joined us. He seems especially eager to confront the Skulls."));
                else if(state==2)lines=steps(me("Surula made me settle your bar bill before helping."),say(STAN,"Ah. I had forgotten about that. Still, you're getting a ship!"),me("She recommended someone upstairs in her bar. I'll speak to him."));
                else lines=steps(say(STAN,"Ask Surula, the barmaid in your personal port. She knows everyone worth knowing."),say(STAN,"Use the portal in northern Port Sarim. Anyone can visit the port; find the bar to the north."));
            }else if(which==N){
                if(state==3)lines=steps(me("Jemi will be our navigator."),say(STAN,"Excellent. She'll keep you on course."));
                else if(state==2)lines=steps(me("Umi wants to stay here, but she recommended her sister Jemi. I'll find her in Rimmington."));
                else lines=steps(say(STAN,"Siren navigators have remarkable gifts. Look for Seasinger Umi in the port. She helped oversee your ship's construction."));
            }else{
                if(state==3)lines=steps(me("Evie Higgs will maintain our ship. She wants to rescue her brother."));
                else if(state==2)lines=steps(me("Roarkwin asked me to tell a Black Knight sergeant that Jed abducted her brother. She lives above Draynor's pottery."));
                else lines=steps(say(STAN,"The prison used to release suitable inmates for work aboard ships. Ask Guard Captain Roarkwin inside the old lighthouse jail; tell him I sent you."));
            }
            if(state==0)lines.add(change(which,0,1));lines.add(then(this::crew));return lines;
        }
        List<Step> surula(){
            if(q.branch(p,Q)==2)return gullyHint();
            return steps(say(SURULA,"What brings you to my bar?"),me("Stan said you could help me find a quartermaster."),
                say(SURULA,"I know just the person. First, though, someone must clear Stan's outstanding bill."),me("How much will that cost?"),say(SURULA,"One thousand coins should settle it."),
                menu("Pay Trader Stan's bar tab of 1,000 coins?",labels("Yes.","No."),
                    steps(then(()->{if(!q.payTab(p,n))return steps(me("I couldn't make that payment. I'll come back."));refresh();return gullyHint();})),steps(END)));
        }
        List<Step> gullyHint(){return steps(say(SURULA,"The bill is settled. Go upstairs to the balcony and look for Mister Gully."),
                say(SURULA,p.getAppearence().isMale()?"If he brushes you off, mention that I sent you.":"I suspect he'll have trouble refusing your invitation."));}
        List<Step> gully(){
            int state=q.branch(p,Q);boolean male=p.getAppearence().isMale();
            if(state==3)return steps(say(GULLY,q.stage(p)==ASSEMBLED?"Your officers are ready, captain. Finish your business with Stan and we can prepare to sail.":"I'll meet you by the Port Sarim pub once I've finished here."));
            if(state!=2)return steps(say(GULLY,male?"I'm not looking for company. Leave me be.":"Ah... hello. Sorry, I can't talk just now."));
            return steps(say(GULLY,male?"What do you want?":"Oh... hello again."),me("Surula recommended you. I need a quartermaster for a voyage to the Arc. We're pursuing Jed and the Skulls."),
                say(GULLY,male?"The Skulls? Then count me in. I have a score to settle with them.":"Yes, miss. I'd be glad to help. The Skulls and I have unfinished business."),
                me("Shouldn't we agree your pay first?"),say(GULLY,male?"The usual quartermaster's wage will do.":"The normal terms are fine, miss."),
                me("Welcome aboard. Our ship will be by the pub in Port Sarim. I'll let Stan know."),change(Q,2,3));
        }
        List<Step> umi(){return steps(me("Stan suggested you as the navigator for my new crew. Would you like to join us?"),
                say(UMI,"I'm happy here, and I don't want to return to the Arc yet. I'm sorry."),me("Can you recommend someone else?"),
                say(UMI,"My twin sister Jemi! She's a fully trained seasinger, and she's thinking about going home."),
                say(UMI,"She's sightseeing in Rimmington. She's the clever one in our family, and a better navigator than me."),
                q.branch(p,N)==1?change(N,1,2):END);}
        List<Step> jemi(){
            int state=q.branch(p,N);
            if(state==3)return steps(say(n.getId(),q.stage(p)>=ASSEMBLED?"Your navigator is ready, captain. Let's head east!":"I'll join you in Port Sarim after I finish my business here."));
            if(state!=2)return steps(say(JEMI,"Hello. If you're searching for Umi, I'm her sister."));
            return steps(me("You're Jemi? Your sister sent me."),say(JEMI,"You came to see me? Usually people are looking for Umi."),me("I need a navigator. Umi says you're planning to sail home."),
                say(JEMI,"I'd like that. If my sister trusts you, so do I."),me("Then the job is yours."),say(JEMI,"I'll finish up here and meet you near the Port Sarim pub."),
                me("Wonderful. I'll tell Stan we've found our navigator."),change(N,2,3));
        }
        List<Step> roarkwin(){
            if(q.branch(p,B)>=2)return steps(say(ROARKWIN,"Have you found Evie? Her rented room is above Draynor's pottery."));
            return steps(me("Stan sent me. I'm assembling a crew to pursue Jed. Could one of your prisoners serve as bosun?"),
                say(ROARKWIN,"Jed's raid put an end to those arrangements. I would have suggested Jacob, a former Black Knight sailor, but Jed took him."),
                me("Did anyone know him well?"),say(ROARKWIN,"His sister Evie. They both know ships inside out. I've been so busy since the raid that I haven't told her what happened."),
                say(ROARKWIN,"Would you tell her that her brother was abducted? She may be able to help you, too."),me("Where can I find her?"),
                say(ROARKWIN,"She's a Black Knight sergeant stationed in Draynor. She rented a room above the pottery so she could stay close to Jacob."),change(B,1,2));
        }
        List<Step> higgs(){
            int state=q.branch(p,B);
            if(state==3)return steps(say(n.getId(),q.stage(p)>=ASSEMBLED?"Enough waiting. My brother needs us. Let's sail.":"I have a few things to deal with, then I'll join you at Port Sarim."));
            if(state!=2)return steps(say(SERGEANT,"This is my room. You have no business here."));
            return steps(me("Roarkwin sent me. You're Jacob's sister?"),say(SERGEANT,"What's happened to him?"),me("Jed's Skulls abducted him from the jail. I'm recruiting a crew to go after the captives."),
                say(SERGEANT,"Then I'm joining you. Jacob may be a fool, but he's my brother. Get us to him and I'll keep your ship seaworthy."),
                me("Can you leave your duties as a Black Knight?"),say(SERGEANT,"I'll handle that. Where is your ship?"),me("By the Port Sarim pub."),
                say(SERGEANT,"Sergeant Evie Higgs. You can call me your bosun, captain. I know who you are from the Battle of Lumbridge."),
                me("I'll report to Stan that you've joined us."),change(B,2,3));
        }
        List<Step> finish(){return steps(me("Gully, Jemi and Evie have all joined the crew. We're ready."),say(STAN,"Well done, captain. Now for your part of our bargain."),
            say(STAN,"Track Jed into the Arc and rescue those he took. Prisoners and guards alike have people here who want them home."),
            say(STAN,"Sarim's Revenge is fast, but she isn't a warship. Jed will be well defended. Make friends in the Arc who can help you find him."),me("You mentioned something else aboard your stolen ship."),
            say(STAN,"Yes. Recover my precious possession and bring it back without asking questions. It's neither dangerous nor illegal, just private."),
            me("I'll do my best to bring everyone back and recover it."),say(STAN,"Then you're ready to begin. Good sailing, captain."),then(()->{q.complete(p,n);return steps(END);}));}
    }
    static void open(Native950QImpressingTheLocals q,Player p,NPC n){
        Conversation c=new Conversation(q,p,n);Native950FaceLock.lock(p,n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(()->{
            switch(n.getId()){
                case STAN:return c.stan();case SURULA:return c.surula();case UMI:return c.umi();case ROARKWIN:return c.roarkwin();
                case GULLY:return c.gully();case JEMI:case NAVIGATOR:return c.jemi();case SERGEANT:case BOSUN:return c.higgs();default:return steps(END);
            }
        },c::current));
    }
}
