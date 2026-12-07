package com.rs.game.player.client;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.List;
import static com.rs.game.player.client.Native950QuestScript.*;
import static com.rs.game.player.client.Native950QTheDigSite.*;

/** Native dialogue for the actual exam answers, lost property, letters and final discovery. */
final class Native950DigSiteDialogue {
    private Native950DigSiteDialogue(){}
    static List<Step> talk(Native950QTheDigSite q,Player p,NPC n,Claim c){
        if(!q.valid(p))return steps(say(n.getId(),"Your saved quest record cannot be continued in this build."));
        int id=n.getId(),s=q.stage(p),i=student(id);
        if(Native950QTheDigSite.examiner(id))return examiner(q,p,n,c);
        if(id==26380){
            if(s==1&&!q.flag(p,STAMP))return steps(say(id,"Let me stamp your examiner's recommendation."),act(()->q.advance(p,1,STAMP,new Item[]{new Item(682)},new Item[]{new Item(683)},c::current)?steps(say(id,"Take this back to the examiner to begin your exams.")):steps(say(id,"Bring the recommendation letter and leave room for the stamped copy."))));
            if(s==1&&q.flag(p,STAMP))return steps(perform(()->q.supply(p,683,c::current)),say(id,"Return your stamped letter to the examiner."));
            if(s>=3&&!q.flag(p,CERT_REWARD)){for(int exam=1;exam<=3;exam++)if(s>=exam+2&&!q.flag(p,learned(exam,0))&&Native950QuestExchange.ordinaryHeld(p,690+exam,1)){int level=exam;return steps(say(id,"I will keep your level "+level+" certificate for you."),perform(()->q.advance(p,q.stage(p),learned(level,0),new Item[]{new Item(690+level)},NONE,c::current)));}}
            if(s>=5&&!q.flag(p,CERT_REWARD)&&(q.flags(p)&CERTS)==CERTS)return steps(menu("A reward for your certificates",labels("Chocolate cake","Fruit Blast","Keep my certificates"),steps(perform(()->certificates(q,p,c,1897))),steps(perform(()->certificates(q,p,c,2084))),steps(END)));
            return steps(say(id,"The examiners oversee the Earth Sciences qualifications."));
        }
        if(i>=0){
            if(s==2&&!q.flag(p,STAMP))return steps(say(id,"Finish your first exam attempt before asking us for help."));
            if(s==2&&!q.flag(p,learned(1,i))){if(!Native950QuestExchange.ordinaryHeld(p,LOST[i],1))return steps(say(id,new String[]{"A workman took my animal skull. Could you recover it?","I lost my special cup by the panning point.","My teddy bear is missing. Try the bushes west of the monolith."}[i]));
                return steps(say(id,"You found my lost property! Let me help with your studies."),act(()->q.giveLost(p,n,c)?steps(say(id,HINTS[0][i])):steps(say(id,"Bring the item with you."))));}
            int exam=s-1;if(exam>=1&&exam<=3){if(q.flag(p,learned(exam,i)))return steps(say(id,HINTS[exam-1][i]));
                if(exam==3&&i==2&&!Native950QuestExchange.ordinaryHeld(p,1625,1)&&!Native950QuestExchange.ordinaryHeld(p,1609,1))return steps(say(id,"Bring me an opal and I will share my final exam notes."));
                return steps(say(id,"Here are my notes for your next exam."),act(()->q.learn(p,n,c)?steps(say(id,HINTS[exam-1][i])):steps(END)));}
            return steps(say(id,"Good luck with your discoveries."));
        }
        if(id==620){if(q.flag(p,TEA))return steps(say(id,"You may pan at the nearby water."));return steps(say(id,"A cup of tea would make me more willing to let you pan."),act(()->q.advance(p,s,TEA,new Item[]{new Item(712)},NONE,c::current)?steps(say(id,"Thank you. You may use the panning points now.")):steps(END)));}
        if(id==4564||id==4565){if(s>=7&&!q.flag(p,PERMIT))return steps(perform(()->q.advance(p,7,PERMIT,new Item[]{new Item(696)},NONE,c::current)),say(id,"The winches require Terry's permission and a rope."));return steps(say(id,"Use the winch beside me to enter the shaft."));}
        if(id==614){if(s==7&&q.flag(p,BRICK))return steps(say(id,"A carefully prepared chemical compound can move those rocks. Take this chest key."),perform(()->q.supply(p,709,c::current)));
            return steps(say(id,"I work in these shafts. Tell me if you discover an obstacle."));}
        if(id==619){
            if(s==6)return steps(say(id,"That talisman bears the name Zaros. You should investigate the private shafts."),act(()->q.advance(p,7,0,new Item[]{new Item(681)},new Item[]{new Item(696)},c::current)?steps(item(696,"Terry gives you permission to explore the shafts.")):steps(say(id,"Bring the ancient talisman with you."))));
            if(s==7&&!q.flag(p,PERMIT))return steps(perform(()->q.supply(p,696,c::current)),say(id,"Show your invitation to a winch operator."));
            if(s==8&&q.flag(p,TABLET))return steps(say(id,"The tablet establishes that this was a temple of Zaros. You have made an important discovery."),perform(()->finish(q,p,c)));
            if(s==9){if(Native950QuestRewards.owed(p,q))return steps(perform(()->Native950QuestRewards.claim(p,q,REWARD,c::current)),say(id,"Thank you for your discovery."));
                if(!Native950AbilityUnlocks.has(p,"shadow_tendrils")&&(p.getSkills().getLevelForXp(Skills.ATTACK)>=75||p.getSkills().getLevelForXp(Skills.MAGIC)>=75||p.getSkills().getLevelForXp(Skills.RANGE)>=75||p.getSkills().getLevelForXp(Skills.HITPOINTS)>=91))return steps(say(id,"Your experience should help you understand the Codex Ultimatus."),perform(()->q.supply(p,31379,c::current)));
                return steps(say(id,"Thank you for uncovering the history of this temple."));}
            return steps(say(id,"Bring any unusual discoveries to me for identification."));
        }
        return steps(say(id,"The Earth Sciences exams will teach you how to work at this site."));
    }
    static final String[][] HINTS={
        {"Earth Sciences studies the earth, its contents and history.","Only those with the appropriate Earth Sciences exam may dig.","Use proper tools and work carefully."},
        {"Take rough samples and store them in sealed containers.","Handle finds carefully and wear protective gloves.","Strike a rock cleanly at its cleaving point."},
        {"Clean samples and carry them in specimen jars.","Use short, slow, careful brush strokes.","Keep fragile bones separate from other samples."}};
    static final String[][][] ANSWERS={
        {{"Earth, its contents and history","Gardening and vegetation","Planets and worlds"},{"Only workmen","Only professors","Anyone who passed the appropriate Earth Sciences exam"},{"Tools should be left outside","Use the proper tools","Work without gloves"}},
        {{"Loose in a pocket","Only polished samples","Rough samples in sealed containers"},{"Handle finds carefully","Throw finds into a pile","Clean every find with acid"},{"Strike anywhere","Strike cleanly at the cleaving point","Crush the whole rock"}},
        {{"Clean samples in specimen jars","Dirty samples in a sack","Mix all samples together"},{"Short, slow, careful brush strokes","Hard and rapid strokes","Wash everything in the river"},{"Pack bones with rocks","Break bones into smaller pieces","Keep bones carefully separate"}}};
    static final int[][] CORRECT={{0,2,1},{2,0,1},{0,0,2}};
    static List<Step> examiner(Native950QTheDigSite q,Player p,NPC n,Claim c){int s=q.stage(p),id=n.getId();
        if(s==0)return steps(say(id,"I examine students in Earth Sciences. Would you like to study here?"),accept(p,KEY,"The Dig Site",steps(say(id,"Take my letter to Seth Minas in the Archaeology Guild.")),steps(say(id,"Come back when you wish to begin."))));
        if(s==1){if(!q.flag(p,STAMP))return steps(perform(()->q.supply(p,682,c::current)),say(id,"Seth Minas must stamp your recommendation letter."));
            if(!Native950QuestExchange.ordinaryHeld(p,683,1))return steps(say(id,"Bring your stamped recommendation letter."));
            return steps(act(()->q.change(p,2,q.flags(p)&~STAMP,new Item[]{new Item(683)},NONE,c::current,()->{})?initialExam(q,p,n,c,0):steps(END)));}
        if(s==2&&!q.flag(p,STAMP))return initialExam(q,p,n,c,0);
        if(s>=2&&s<=4){int exam=s-1;return steps(menu("Earth Sciences level "+exam,labels("Take the exam","Not yet"),question(q,p,n,c,exam,0,true),steps(END)));}
        if(s>=5){return steps(say(id,"You have passed all three Earth Sciences exams."),menu("Replacement certificate",labels("Level 1","Level 2","Level 3","No thanks"),steps(perform(()->replacement(q,p,c,1))),steps(perform(()->replacement(q,p,c,2))),steps(perform(()->replacement(q,p,c,3))),steps(END)));}
        return steps(END);
    }
    static List<Step> initialExam(Native950QTheDigSite q,Player p,NPC n,Claim c,int question){if(question==3)return steps(perform(()->q.advance(p,2,STAMP,NONE,NONE,c::current)),say(n.getId(),"Your answers were incorrect. Ask the other students for help before trying again."));String[] labels={"I think so","I am not sure","Perhaps"};List<Step> next=initialExam(q,p,n,c,question+1);return steps(say(n.getId(),"Earth Sciences question "+(question+1)+": what do you know?"),menu("Your answer",labels,next,next,next));}
    static List<Step> question(Native950QTheDigSite q,Player p,NPC n,Claim c,int exam,int at,boolean correct){if(at==3)return steps(act(()->correct&&q.pass(p,exam,c)?steps(say(n.getId(),"You passed the exam. Here are your certificate and tools.")):steps(say(n.getId(),"You have not passed. Check your answers with all three students."))));
        int i=at;String[] labels=ANSWERS[exam-1][i].clone();if(!q.flag(p,learned(exam,i)))labels[CORRECT[exam-1][i]]="I have not learned this answer yet";
        return steps(say(n.getId(),"Level "+exam+", question "+(at+1)+"."),menu("Your answer",labels,
            question(q,p,n,c,exam,at+1,correct&&CORRECT[exam-1][i]==0&&q.flag(p,learned(exam,i))),
            question(q,p,n,c,exam,at+1,correct&&CORRECT[exam-1][i]==1&&q.flag(p,learned(exam,i))),
            question(q,p,n,c,exam,at+1,correct&&CORRECT[exam-1][i]==2&&q.flag(p,learned(exam,i)))));
    }
    static void replacement(Native950QTheDigSite q,Player p,Claim c,int level){if(!q.flag(p,learned(level,0)))q.supply(p,690+level,c::current);else p.sendMessage("Seth Minas is keeping that certificate for you.");}
    static void certificates(Native950QTheDigSite q,Player p,Claim c,int reward){if(q.stage(p)>=5&&!q.flag(p,CERT_REWARD)&&(q.flags(p)&CERTS)==CERTS)q.advance(p,q.stage(p),CERT_REWARD,NONE,new Item[]{new Item(reward)},c::current);}
    static void finish(Native950QTheDigSite q,Player p,Claim c){if(!q.at(p,8)||!q.flag(p,TABLET))return;if(!q.flag(p,GIVEN)&&!q.advance(p,8,GIVEN,new Item[]{new Item(699)},NONE,c::current))return;if(q.flag(p,GIVEN)){c.released();if(c.current())Native950QuestRewards.complete(p,q,8,q.flags(p),REWARD,c::current);}}
}

