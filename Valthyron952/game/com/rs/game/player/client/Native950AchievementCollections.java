package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.*;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Collection completion comes exclusively from recorded drops and inspected pet ownership. */
final class Native950AchievementCollections {
    static final class Log {
        final int log,task,title;final int[] items;
        Log(String[] row){log=Integer.parseInt(row[0]);task=Integer.parseInt(row[1]);title=Integer.parseInt(row[2]);items=Native950BossRecords.items(log);
            Definition d=get(task);if(items.length==0||d==null||!d.name.equals(row[3])||d.completion.size()!=1||d.completion.get(0).target!=1)
                throw new IllegalStateException("Changed achievement collection "+log);
        }
        boolean complete(Map<Integer,Integer> drops,boolean allChests){
            boolean chest=false;
            for(int item:items){
                boolean owned=drops.getOrDefault(item,0)>0;
                if(log==2737&&!allChests&&(item==39586||item==39588||item==39590||item==39592)){chest|=owned;continue;}
                if(!owned)return false;
            }
            return log!=2737||allChests||chest;
        }
    }
    static final class Pet {
        final int task,struct,bit;final String boss;
        Pet(String[] row){task=Integer.parseInt(row[0]);struct=Integer.parseInt(row[1]);boss=row[2];bit=Integer.parseInt(row[3]);
            Definition d=get(task);if(d==null||!d.name.equals(row[4])||d.subcategory!=4818)throw new IllegalStateException("Changed boss pet task "+task);
        }
    }
    private static List<Log> logs;
    private static List<Pet> pets;
    static List<Log> logs(){if(logs==null){List<Log> next=new ArrayList<Log>();for(String[] row:Native950CookingAssets.table("achievement-collections-950.tsv"))next.add(new Log(row));logs=Collections.unmodifiableList(next);}return logs;}
    static List<Pet> pets(){if(pets==null){List<Pet> next=new ArrayList<Pet>();for(String[] row:Native950CookingAssets.table("achievement-boss-pets-950.tsv"))next.add(new Pet(row));pets=Collections.unmodifiableList(next);}return pets;}
    static void publish(Player p,Native950BossRecords.State state){
        for(Log log:logs()){
            Native950AchievementSources.value(p,log.task,0,log.complete(state.items,false)?1:0);
            if(log.log==2737)Native950AchievementSources.value(p,1821,0,log.complete(state.items,true)?1:0);
        }
    }
    static void publishPets(Player p){
        for(Pet pet:pets())Native950AchievementSources.value(p,pet.task,0,Native950BossPets.owned(p,pet.struct)?1:0);
    }
    private Native950AchievementCollections(){}
}
