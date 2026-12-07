package com.rs.game.player.client;
import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.*;
/** Audits only parent aggregation, whose individual child tracking is separately covered by the inventory. */
public final class Native950AchievementCompositeAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    static final int[] IDS={1208,1209,1210,1211,1212,1782,2518,2890,2956,3372,3531,3532};
    public static void main(String[] args)throws Exception{
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Achievements.Progress empty=new Native950Achievements.Progress(){public int skill(int id){return 0;}public int varp(int id){return 0;}public int varbit(int id){return 0;}public boolean quest(int id){return false;}};
        for(int id:IDS){
            Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(id);int threshold=d.completedCounts[0];
            check(d.completedCounts.length==1&&threshold>0&&threshold<=d.completion.size(),"Actual aggregate threshold "+id);
            Set<Integer> children=new HashSet<>();for(Native950AchievementDefinitions.Condition c:d.completion){check(c.kind==Native950AchievementDefinitions.Kind.ACHIEVEMENT&&c.group==0&&children.add(c.ids[0]),"Distinct actual child completion "+id);}
            // Every rotation proves that no particular child can count twice or be accidentally ignored.
            for(int rotation=0;rotation<d.completion.size();rotation++)for(int count:new int[]{0,threshold-1,threshold,d.completion.size()}){
                Native950Achievements.Evaluation e=new Native950Achievements.Evaluation(Native950AchievementDefinitions.all(),empty);
                for(int j=0;j<d.completion.size();j++)e.completed.put(d.completion.get((rotation+j)%d.completion.size()).ids[0],j<count);
                check(e.done(id)==(count>=threshold),"Actual parent counts completed children "+id+" / "+count+" / rotation "+rotation);
            }
        }
        System.out.println("PASS: 12 parent achievement aggregations, "+checks+" cache dependency/threshold checks; child gameplay audited separately");System.exit(0);
    }
}
