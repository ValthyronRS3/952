package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.HashSet;
import java.util.Set;

final class Native950AchievementArchaeology {
    static void mysteries(Player p){
        Native950ArchaeologyState.Progress state=Native950ArchaeologyState.progress(p);
        Native950AchievementDefinitions.Definition task=Native950AchievementDefinitions.get(2260);
        for(int step=0;step<task.completion.size();step++){
            Native950AchievementDefinitions.Condition condition=task.completion.get(step);
            Native950ArchaeologyMysteries.Mystery mystery=Native950ArchaeologyMysteries.byName(condition.text);
            if(mystery==null||condition.ids[0]!=(mystery.index<32?9302:9303)||condition.shift!=mystery.index%32)
                throw new IllegalStateException("Unmapped mystery achievement: "+condition.text);
            Native950AchievementSources.value(p,2260,step,Native950ArchaeologyMysteries.solved(state,mystery)?1:0);
        }
    }
    static void researchStarted(Player p){
        java.util.List<Native950ArchaeologyResearchData.Researcher> team=Native950ArchaeologyResearch.team(p);
        if(team.size()!=Native950ArchaeologyResearchData.TEAM_SIZE)return;
        Set<Integer> distinct=new HashSet<>();
        for(Native950ArchaeologyResearchData.Researcher researcher:team){if(researcher.tier!=5)return;distinct.add(researcher.id);}
        if(distinct.size()==Native950ArchaeologyResearchData.TEAM_SIZE)Native950AchievementEvents.mark(p,2256,0);
    }
    static String collectionName(Native950ArchaeologyCollections.Collection collection){
        String collector=collection.collector.equals("Soran, Emissary of Zaros")?"Soran":collection.collector;
        return collector+": "+collection.name;
    }
    static void publishRelics(Player p){
        Native950ArchaeologyState.Relics state=Native950ArchaeologyState.relics(p);
        Native950AchievementDefinitions.Definition task=Native950AchievementDefinitions.get(3272);
        for(int step=0;step<task.completion.size();step++){
            String name=task.completion.get(step).text;Native950ArchaeologyRelics.Power found=null;
            for(Native950ArchaeologyRelics.Power power:Native950ArchaeologyRelics.powers())if(power.name.equals(name)){found=power;break;}
            if(found==null)throw new IllegalStateException("Unmapped relic achievement entry: "+name);
            Native950AchievementSources.value(p,3272,step,(state.unlocked&(1L<<found.index))!=0?1:0);
        }
        relics(p);
    }
    static void relics(Player p){
        Native950ArchaeologyState.Relics state=Native950ArchaeologyState.relics(p);
        Set<Integer> active=new HashSet<>();
        for(int index:state.loadouts[state.active])
            if(index>=0&&index<Native950ArchaeologyRelics.powers().size()&&(state.unlocked&(1L<<index))!=0)active.add(index);
        if(active.size()==3)Native950AchievementEvents.mark(p,2258,0);
    }
    private Native950AchievementArchaeology(){}
}
