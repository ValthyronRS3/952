package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.item.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;

/** Achievement inputs come from the same saved owners as the Invention screens. */
final class Native950AchievementInvention {
    static void publish(Player p){
        int[] words=Native950InventionClientVars.blueprintWords(p);
        for(int i=0;i<words.length;i++){
            int varp=Native950InventionClientVars.BLUEPRINT_VARPS[i];
            if(p.getVarsManager().getValue(varp)!=words[i])Native950ArchaeologyUi.varp(p,varp,words[i]);
        }
        Native950InventionTechTree.State tree=Native950InventionTechTree.state(p);
        for(int i=0;i<2;i++)Native950AchievementSources.value(p,2742,i,tree.bought[i]);
        for(int i=0;i<3;i++)Native950AchievementSources.value(p,2746+i,0,Native950InventionBlueprintItems.unlocked(p,153+i)?1:0);
        generator(p);
    }
    static void generator(Player p){
        Native950InventionMachines.State state=Native950InventionMachines.state(p);
        if(state.generator==3&&state.charge>490000)Native950AchievementEvents.mark(p,2741,0);
    }
    static boolean rareRelic(int item){
        int base=Native950Invention.baseItem(item);
        return base==43058||base==43379||base==47521||base==53392;
    }
    private static Native950EliteDungeonProgress relicProgress(Native950BossInstances.Session session){
        if(session==null)return null;
        Native950BossModule module=Native950BossRegistry.module(session.key());
        if(module instanceof Native950BTempleOfAminishi){Native950AminishiRun run=((Native950BTempleOfAminishi)module).runs.get(session);return run==null?null:run.progress;}
        if(module instanceof Native950BDragonkinLaboratory){Native950LaboratoryRun run=((Native950BDragonkinLaboratory)module).runs.get(session);return run==null?null:run.progress;}
        if(module instanceof Native950BTheShadowReef){Native950ShadowReefRun run=((Native950BTheShadowReef)module).runs.get(session);return run==null?null:run.progress;}
        return null;
    }
    private static final class RelicContext {
        final Native950BossInstances.Session session;final Native950EliteDungeonProgress progress;final boolean story;
        RelicContext(Player p){session=Native950BossInstances.of(p);progress=relicProgress(session);story=progress!=null&&progress.story;}
        boolean unchanged(Player p){return Native950BossInstances.of(p)==session&&relicProgress(session)==progress&&(progress!=null&&progress.story)==story;}
    }
    /** Reserve the bounded journal before destroying a rare relic; callbacks cannot change custody or evidence. */
    static boolean consumeRareRelic(Player p,int item,int quantity,BooleanSupplier live){
        if(!rareRelic(item)||quantity<=0)return false;
        RelicContext context=new RelicContext(p);Native950FeatureState before=Native950FeatureState.stored(p);byte[] next=null;
        // Wiki revision37184847 explicitly excludes Story mode, even for a carried-in relic.
        // Disassembly itself still consumes the item and produces its normal components/XP.
        if(!context.story)try{
            TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(before.get(Native950AchievementEvents.TAG));
            int key=1503<<16;long total=(long)journal.getOrDefault(key,0)+quantity;
            journal.put(key,(int)Math.min(5,total));next=Native950AchievementEvents.encode(journal);
            before.with(Native950AchievementEvents.TAG,next);
        }catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not be saved. Please try again later.");return false;}
        List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),amounts=new ArrayList<>();int remaining=quantity;
        for(int slot=0;slot<28&&remaining>0;slot++){
            Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=item)continue;
            int take=Math.min(remaining,held.getAmount());slots.add(slot);ids.add(item);amounts.add(take);remaining-=take;
        }
        if(remaining!=0||!Native950InventionItems.exchange(p,slots.stream().mapToInt(Integer::intValue).toArray(),
                ids.stream().mapToInt(Integer::intValue).toArray(),amounts.stream().mapToInt(Integer::intValue).toArray(),new Item[0],
                ()->Native950FeatureState.stored(p)==before&&context.unchanged(p)&&live.getAsBoolean()))return false;
        if(next!=null){Native950FeatureState.put(p,Native950AchievementEvents.TAG,next);Native950AchievementEvents.publish(p);}return true;
    }
    private Native950AchievementInvention(){}
}
