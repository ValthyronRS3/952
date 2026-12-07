package com.rs.game.player.client;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

public class Native950AchievementsTest {
    private static class Source implements Native950Achievements.Progress {
        final Map<Integer,Integer> skills=new HashMap<>(),vars=new HashMap<>(),bits=new HashMap<>();
        final Set<Integer> quests=new HashSet<>();
        public int skill(int id){return skills.getOrDefault(id,1);}
        public int varp(int id){return vars.getOrDefault(id,0);}
        public int varbit(int id){return bits.getOrDefault(id,0);}
        public boolean quest(int id){return quests.contains(id);}
    }
    private static Condition condition(Kind kind,int group,int target,int... ids){return new Condition(kind,group,target,ids,"",0,0);}
    @Test public void sumsCountersWithoutIntegerOverflowAndKeepsNamespacesSeparate(){
        Source s=new Source();Definition d=new Definition(1);d.completedCounts=new int[]{1};
        d.completion.add(condition(Kind.VARP,0,Integer.MAX_VALUE,100,101));
        Map<Integer,Definition> defs=Collections.singletonMap(1,d);
        s.bits.put(100,Integer.MAX_VALUE);assertFalse(new Native950Achievements.Evaluation(defs,s).done(1));
        s.vars.put(100,Integer.MAX_VALUE-1);assertFalse(new Native950Achievements.Evaluation(defs,s).done(1));
        s.vars.put(101,2);assertTrue(new Native950Achievements.Evaluation(defs,s).done(1));
    }
    @Test public void countsAlternativesInsideEachGroupAndRequiresEveryGroup(){
        Source s=new Source();Definition d=new Definition(1);d.completedCounts=new int[]{1,2};
        d.completion.add(condition(Kind.VARBIT,0,1,10));d.completion.add(condition(Kind.VARBIT,0,1,11));
        d.completion.add(condition(Kind.QUEST,1,1,42));d.completion.add(condition(Kind.SKILL,1,99,14));
        Map<Integer,Definition> defs=Collections.singletonMap(1,d);s.bits.put(11,1);s.skills.put(14,98);s.quests.add(42);
        assertFalse(new Native950Achievements.Evaluation(defs,s).done(1));s.skills.put(14,99);
        assertTrue(new Native950Achievements.Evaluation(defs,s).done(1));
        d.completedGroups=1;s.skills.put(14,1);assertTrue(new Native950Achievements.Evaluation(defs,s).done(1));
    }
    @Test public void packedChecklistUsesUnsignedBits(){
        Source s=new Source();s.vars.put(44,Integer.MIN_VALUE);
        Native950Achievements.Evaluation e=new Native950Achievements.Evaluation(Collections.emptyMap(),s);
        assertTrue(e.satisfied(new Condition(Kind.VARP_BITS,0,1,new int[]{44},"",31,1)));
        assertFalse(e.satisfied(new Condition(Kind.VARP_BITS,0,1,new int[]{44},"",30,1)));
    }
    @Test public void chainedAchievementsRejectCyclesAndUnknownIds(){
        Source s=new Source();Map<Integer,Definition> defs=new HashMap<>();
        for(int id=1;id<=3;id++){Definition d=new Definition(id);d.completedCounts=new int[]{1};defs.put(id,d);}
        defs.get(1).completion.add(condition(Kind.ACHIEVEMENT,0,1,2));
        defs.get(2).completion.add(condition(Kind.ACHIEVEMENT,0,1,1));
        assertFalse(new Native950Achievements.Evaluation(defs,s).done(1));
        assertFalse(new Native950Achievements.Evaluation(defs,s).done(99));
        defs.get(2).completion.clear();defs.get(2).completion.add(condition(Kind.QUEST,0,1,42));s.quests.add(42);
        assertTrue(new Native950Achievements.Evaluation(defs,s).done(1));
        assertFalse(new Native950Achievements.Evaluation(defs,s).done(3));
    }
    @Test public void historyRoundTripsAndRejectsDuplicateRecentEntries(){
        Native950Achievements.History h=new Native950Achievements.History();h.initialized=true;h.seen.set(3);h.seen.set(4097);h.recent[0]=4097;h.recent[1]=3;
        Native950Achievements.History restored=Native950Achievements.decode(Native950Achievements.encode(h));
        assertEquals(h.seen,restored.seen);assertArrayEquals(h.recent,restored.recent);assertTrue(restored.initialized);
        h.recent[1]=4097;
        try{Native950Achievements.decode(Native950Achievements.encode(h));fail("duplicate accepted");}catch(IllegalArgumentException expected){}
        byte[] bytes=Native950Achievements.encode(restored);bytes=Arrays.copyOf(bytes,bytes.length+1);
        try{Native950Achievements.decode(bytes);fail("trailing bytes accepted");}catch(IllegalArgumentException expected){}
    }
    @Test public void eventJournalRejectsMalformedAndUnboundedRecords(){
        TreeMap<Integer,Integer> state=new TreeMap<>();state.put(2783<<16,100);state.put(2787<<16|65535,3);
        byte[] bytes=Native950AchievementEvents.encode(state);
        assertEquals(state,Native950AchievementEvents.decode(bytes));
        for(byte[] invalid:new byte[][]{new byte[]{3,0,0},Arrays.copyOf(bytes,bytes.length-1),Arrays.copyOf(bytes,bytes.length+1),new byte[]{1,0,1,0,0,0,1,0,0,0,0}}){
            try{Native950AchievementEvents.decode(invalid);fail("invalid journal accepted");}catch(IllegalArgumentException expected){}
        }
    }
    @Test public void journalReadsLegacyAndHasRoomForEveryCacheCondition(){
        byte[] legacy={1,0,1,0,0,0,1,0,0,0,7};
        assertEquals(Integer.valueOf(7),Native950AchievementEvents.decode(legacy).get(1));
        TreeMap<Integer,Integer> all=new TreeMap<>();
        for(int i=0;i<16384;i++)all.put(i*65536,Integer.MAX_VALUE);
        byte[] bytes=Native950AchievementEvents.encode(all);
        assertTrue(bytes.length<=Native950AchievementEvents.MAX_BYTES);
        assertEquals(all,Native950AchievementEvents.decode(bytes));
        all.put(Integer.MAX_VALUE,1);
        try{Native950AchievementEvents.encode(all);fail("excess rows accepted");}catch(IllegalArgumentException expected){}
        for(byte[] bad:new byte[][]{{2,0,1,(byte)128,0,1},{2,0,1,0,1},{2,0,1,1,0}}){
            try{Native950AchievementEvents.decode(bad);fail("invalid compact integer accepted");}catch(IllegalArgumentException expected){}
        }
    }
    @Test public void slayerOrderRequiresConsecutiveMastersAndSupportsAliases(){
        assertEquals(0,Native950AchievementEvents.slayerSequence(0,"Vannaka"));
        assertEquals(1,Native950AchievementEvents.slayerSequence(0,"Spria"));
        assertEquals(0,Native950AchievementEvents.slayerSequence(1,"Vannaka"));
        int step=0;for(String master:new String[]{"Turael","Jacquelyn","Vannaka","Achtryn","Chaeldar","Sumona","Lapalok","Kuradal","Morvran","Mandrith","Laniakea"})step=Native950AchievementEvents.slayerSequence(step,master);
        assertEquals(11,step);assertEquals(11,Native950AchievementEvents.slayerSequence(step,"Turael"));
        assertEquals(1,Native950AchievementEvents.slayerSequence(5,"Spria"));
    }
    @Test public void foodBrewComboRequiresTheRightOrderAndStrictOneSecondWindow(){
        assertFalse(Native950AchievementEvents.quickBrew(null,1000));
        assertFalse(Native950AchievementEvents.quickBrew(1000L,999));
        assertTrue(Native950AchievementEvents.quickBrew(1000L,1000));
        assertTrue(Native950AchievementEvents.quickBrew(1000L,1999));
        assertFalse(Native950AchievementEvents.quickBrew(1000L,2000));
    }
}
