package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Achievement inputs restored from the saved port, including outside the port interfaces.
 * RS3 Wiki Player-owned port/Rewards: distance, score and four pieces per eastern scroll.
 * Reading achievements must never create a port or claim its free starting ship as a title.
 */
final class Native950AchievementPortProgress {
    private Native950AchievementPortProgress(){}
    /** Called only after a real post-tutorial voyage dispatch; the whole port is saved in one block. */
    static void dispatched(Native950PortState s,long today){
        if(!Native950PortTutorial.done(s)||today<0||today<=s.lastDispatchDay||s.dispatchStreak>=14)return;
        s.dispatchStreak=today==s.lastDispatchDay+1?s.dispatchStreak+1:1;s.lastDispatchDay=today;
    }
    /** An unfinished streak expires after a whole UTC day without a dispatch, even outside the port. */
    static int streak(Native950PortState s,long today){
        if(s==null||!Native950PortTutorial.done(s)||s.dispatchStreak==0)return 0;
        return s.dispatchStreak>=14?14:today>s.lastDispatchDay+1?0:s.dispatchStreak;
    }
    static void publish(Player p){
        Native950PortState s=Native950PortState.decode(Native950FeatureState.stored(p).get(Native950PortState.TAG));
        int score=s==null?0:Native950Port.portScore(s);
        Native950AchievementSources.value(p,408,0,s==null?0:s.distance);
        Native950AchievementSources.value(p,409,0,s==null?0:s.tutorial);
        Native950AchievementSources.value(p,410,0,streak(s,Native950Port.day(Native950Port.now())));
        Native950AchievementSources.value(p,414,0,score>0?1:0);
        // Every later Very Important tier consumes the same complete score varp (9610).
        Native950AchievementSources.value(p,415,0,score);
        for(int i=1;i<Native950PortVars.SCROLL_VARBITS.length;i++){
            int bit=Native950PortVars.SCROLL_VARBITS[i];
            if(bit!=0)Native950AchievementSources.bit(p,bit,s==null?0:Math.min(4,s.scrollPieces[i]));
        }
    }
}
