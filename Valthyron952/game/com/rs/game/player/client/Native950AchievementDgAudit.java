package com.rs.game.player.client;
import com.rs.game.player.Player;
import java.util.*;
/** Cross-check the achievement evaluator after every genuine floor-test event, including incomplete checklists. */
final class Native950AchievementDgAudit {
    static final Set<Integer> observed=new TreeSet<>();
    static void verify(){
        for(Native950BossSeamAcceptance.Client client:new Native950BossSeamAcceptance.Client[]{Native950DgPass2Acceptance.a,Native950DgPass2Acceptance.b}){
            if(client==null||client.player==null)continue;Player p=client.player;
            Native950Achievements.refresh(p);Native950Achievements.Evaluation evaluation=Native950Achievements.evaluate(p);
            for(int id=551;id<=597;id++){
                boolean earned=Native950DgTasks.done(p,id);
                if(evaluation.done(id)!=earned)throw new AssertionError("Native dungeon progress / achievement mismatch "+id);
                if(earned)observed.add(id);
            }
        }
    }
}
