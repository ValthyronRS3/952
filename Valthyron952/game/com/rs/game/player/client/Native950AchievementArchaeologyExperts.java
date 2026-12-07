package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import java.util.*;

/** Distinct artefacts actually restored, independent of owned/donated artefacts and lifetime counters. */
final class Native950AchievementArchaeologyExperts {
    static final class Culture {
        final int task,title,bit;final String name;final int[] items;
        Culture(String[] row){task=Integer.parseInt(row[0]);title=Integer.parseInt(row[1]);bit=Integer.parseInt(row[2]);name=row[3];
            String[] ids=row[4].split(",");items=new int[ids.length];for(int i=0;i<ids.length;i++)items[i]=Integer.parseInt(ids[i]);}
        int index(int item){return Arrays.binarySearch(items,item);}
        int key(int item){return task<<16|index(item)+1;}
        boolean complete(Map<Integer,Integer> events){for(int id:items)if(events.getOrDefault(key(id),0)!=1)return false;return true;}
    }
    private static Object store;private static List<Culture> cultures;
    private Native950AchievementArchaeologyExperts(){}
    static synchronized List<Culture> cultures(){
        if(store==Cache.STORE&&cultures!=null)return cultures;
        Native950QuestPinFile.verify("/native950/achievement-archaeology-experts-950.properties");
        List<Culture> next=new ArrayList<>();Set<Integer> allItems=new HashSet<>();
        Map<Integer,Native950Production.Recipe> recipes=new HashMap<>();for(Native950Production.Recipe r:Native950Archaeology.recipes())if(r.produced().length==1)recipes.put(r.produced()[0].getId(),r);
        for(String[] row:Native950CookingAssets.table("achievement-archaeology-experts-950.tsv")){
            Culture c=new Culture(row);Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(c.task);
            if(d==null||!d.name.equals(c.name+" Expert")||d.completion.size()!=1||d.completion.get(0).kind!=Native950AchievementDefinitions.Kind.VARBIT
                    ||!Arrays.equals(d.completion.get(0).ids,new int[]{c.bit})||d.completion.get(0).target!=1)throw new IllegalStateException("Changed expert achievement "+c.task);
            SortedSet<Integer> collections=new TreeSet<>();for(Native950ArchaeologyCollections.Collection collection:Native950ArchaeologyCollections.all())
                if(collection.name.startsWith("Museum - "+c.name+" "))for(int id:collection.artefacts)collections.add(id);
            if(collections.size()!=c.items.length)throw new IllegalStateException("Changed expert collection membership "+c.task);
            for(int i=0;i<c.items.length;i++){
                int id=c.items[i];if(i>0&&c.items[i-1]>=id||!allItems.add(id)||!collections.contains(id)||!recipes.containsKey(id))
                    throw new IllegalStateException("Unverified expert artefact "+id);
            }
            next.add(c);
        }
        if(next.size()!=7||allItems.size()!=221)throw new IllegalStateException("Changed expert culture catalogue");
        cultures=Collections.unmodifiableList(next);store=Cache.STORE;return cultures;
    }
    static int count(Player p,Culture c){Map<Integer,Integer> events=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));int n=0;for(int item:c.items)if(events.getOrDefault(c.key(item),0)==1)n++;return n;}
    /** Prepared before the resource exchange, and revalidated after every inventory-controller callback. */
    static final class Restoration {
        final Player player;final Native950FeatureState before,after;boolean committed;
        Restoration(Player player,Native950FeatureState before,Native950FeatureState after){this.player=player;this.before=before;this.after=after;}
        boolean current(){return !committed&&Native950FeatureState.stored(player)==before;}
        void commit(){if(!current())throw new IllegalStateException("Restoration receipt changed before commit");committed=true;
            if(after!=before){after.commit(player);Native950AchievementEvents.publish(player);Native950ArchaeologyTutorial.sync(player);}}
    }
    static Restoration prepare(Player p,Native950Production.Recipe recipe){
        if(p==null||!p.isNative950()||!Native950Archaeology.recipes().contains(recipe))return null;
        Native950FeatureState before=Native950FeatureState.stored(p);Item[] outputs=recipe.produced();
        try{
            // The lifetime counter shares this reservation: even a first restoration must fit tag80.
            Native950ArchaeologyState.Progress progress=Native950ArchaeologyState.progress(p);
            if(progress.restored<Integer.MAX_VALUE)progress.restored++;
            Native950FeatureState after=before.with(Native950ArchaeologyState.TAG_PROGRESS,Native950ArchaeologyState.encodeProgress(progress));
            int id=outputs.length==1&&outputs[0].getAmount()==1?outputs[0].getId():-1;Culture owner=null;
            for(Culture c:cultures())if(c.index(id)>=0){owner=c;break;}
            if(owner!=null){
                TreeMap<Integer,Integer> events=Native950AchievementEvents.decode(before.get(Native950AchievementEvents.TAG));
                if(events.getOrDefault(owner.key(id),0)!=1){
                    // Step zero is the cache completion input. Steps1..52 are private distinct-restoration receipts.
                    events.put(owner.key(id),1);if(owner.complete(events))events.put(owner.task<<16,1);
                    after=after.with(Native950AchievementEvents.TAG,Native950AchievementEvents.encode(events));
                }
            }
            after=Native950ArchaeologyTutorial.restoration(p,recipe,after);
            if(after==null)return null;
            return new Restoration(p,before,after);
        }catch(IllegalArgumentException full){p.sendMessage("Your restored artefact history could not be saved. Please try again later.");return null;}
    }
}
