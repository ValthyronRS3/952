package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.IOException;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Achievement variables are projections of saved Memorial and Hall progress. */
final class Native950AchievementDivination {
    static void memorial(Player p){
        byte[] bytes=Native950FeatureState.stored(p).get(Native950DivinationMemorial.TAG);
        try{
            Native950DivinationMemorial.State s=bytes==null?new Native950DivinationMemorial.State():Native950DivinationMemorial.State.decode(bytes);
            for(int i=0;i<12;i++){
                Native950DivinationMemorial.Engram engram=Native950DivinationMemorial.Engram.ofItem(39462+i);
                if(engram==null||!get(2541).completion.get(i).text.equals(engram.name+" engram"))throw new IllegalStateException("Changed Memorial achievement order "+i);
                // Prestige clears current echoes, but the permanent unlock records every handed-in engram.
                Native950AchievementSources.value(p,2541,i,(s.unlocked&engram.bit())!=0?1:0);
            }
            Native950AchievementSources.value(p,2542,0,s.prestige);
        }catch(IOException invalid){throw new IllegalStateException("Invalid saved Memorial achievement progress",invalid);}
    }
    static int recovered(Native950DivinationHall.State s){
        // CS4476 compares this value strictly greater than the one-based row index.
        return s.welcomed||s.botIssued||s.botsDone>0?s.botsDone+1:0;
    }
    static void hall(Player p){
        byte[] bytes=Native950FeatureState.stored(p).get(Native950DivinationHall.TAG);
        try{
            Native950DivinationHall.State s=bytes==null?new Native950DivinationHall.State():Native950DivinationHall.State.decode(bytes);
            Native950AchievementSources.value(p,2543,0,recovered(s));
            for(int i=0;i<5;i++)Native950AchievementSources.value(p,2544,i,(s.coresSeen>>>i)&1);
            Native950AchievementSources.value(p,2545,0,s.backupBots);
        }catch(IOException invalid){throw new IllegalStateException("Invalid saved Hall achievement progress",invalid);}
    }
    private Native950AchievementDivination(){}
}
