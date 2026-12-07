package com.rs.game.player.client;

import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.Player;
import java.util.*;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Restores achievement inputs from their existing durable gameplay owners, preserving sibling bits. */
final class Native950AchievementSources {
    private static final Object KEY=new Object();
    // Skill ids below are resolved from the pet enum; names avoid legacy Summoning/Hunter ordinal assumptions.
    private static final String[] PET_NAMES={"Dojo Mojo","Archie","Sifu","Baby Yaga's House","Ramsay","Gemi","Morty",
            "Wallace","Willow","Gordie","Brains","Bernie","Bubbles","Flo","Herbert","Ace","Malcolm","Newton",
            "Rocky","Ghostly","Sparky","Rue","Crabbe","Smithy","Kangali","Shamini","Ralph","Woody","Omen"};
    private static final int[] PET_TASKS={1213,1214,1215,1216,1217,1218,1219,1220,1221,1222,1223,1224,1225,1226,
            1227,1228,1229,1230,1231,1232,1233,1234,1235,1236,1237,1238,1239,1240,3298};
    private static final class Synced {final Map<String,byte[][]> values=new HashMap<>();final Map<String,Long> stamps=new HashMap<>();}
    private static void sync(Player p,String key,int[] tags,Runnable publish){sync(p,key,tags,0L,publish);}
    private static void sync(Player p,String key,int[] tags,long stamp,Runnable publish){
        Object previous=p.getTemporaryAttributtes().get(KEY);Synced state=previous instanceof Synced?(Synced)previous:new Synced();
        byte[][] values=new byte[tags.length][];for(int i=0;i<tags.length;i++)values[i]=Native950FeatureState.stored(p).get(tags[i]);
        if(state.values.containsKey(key)&&state.stamps.getOrDefault(key,Long.MIN_VALUE)==stamp&&Arrays.deepEquals(state.values.get(key),values))return;
        publish.run();state.values.put(key,values);state.stamps.put(key,stamp);p.getTemporaryAttributtes().put(KEY,state);
    }
    static void publish(Player p){
        Native950AchievementSkills.publish(p);
        value(p,1742,0,p.getSkills().getCombatLevelWithSummoning());
        Native950AchievementOutfits.publish(p);
        Native950AchievementArchaeologyShop.publish(p);
        Native950AchievementAgility.publish(p);
        Native950AchievementInvention.publish(p);
        if(p.getBoons()!=null)for(boolean boon:p.getBoons())if(boon){value(p,2529,0,1);break;}
        int[] seasons={1462,1463,1460,1464};for(int i=0;i<seasons.length;i++)if(Native950MusicPlayer.isUnlocked(p,seasons[i]))value(p,2608,i,1);
        value(p,2853,0,(p.getNative950FletchingUnlocks()&Native950FletchingGates.BROAD_AMMUNITION)!=0?1:0);
        sync(p,"slayer-unlocks",new int[]{Native950SlayerRewards.TAG},()->slayer(p));
        sync(p,"events",new int[]{Native950AchievementEvents.TAG},()->Native950AchievementEvents.publish(p));
        sync(p,"boss",new int[]{Native950BossRecords.TAG},()->bosses(p));
        sync(p,"boss-pets",new int[]{Native950BossState.TAG},()->Native950AchievementCollections.publishPets(p));
        sync(p,"nex-access",new int[]{Native950BossState.TAG},()->value(p,1364,0,Native950NexAccess.unlocked(p)?1:0));
        sync(p,"heart-reputation",new int[]{Native950BossState.TAG},()->{
            int[] tasks={1683,1680,1682,1681};
            for(int faction=0;faction<tasks.length;faction++)value(p,tasks[faction],0,Native950BSysHeartOfGielinor.reputation(p,faction));
        });
        // Beasts can publish its historical aggregate independently; restore exact mode splits before evaluation.
        Native950AchievementBossSources.publish(p);
        sync(p,"shooting-star",new int[]{Native950Dnd.TAG},()->Native950AchievementShootingStar.publish(p));
        sync(p,"daemonheim",new int[]{Native950DgTasks.TAG},()->Native950DgTasks.publish(p));
        sync(p,"dungeon-ring",new int[]{Native950DgRing.TAG},()->Native950AchievementDungeoneering.ring(p));
        sync(p,"fletching",new int[]{Native950FletchingMasterwork.TAG},()->Native950FletchingMasterwork.publish(p));
        sync(p,"crafting",new int[]{Native950CraftingMasterwork.TAG},()->Native950CraftingMasterwork.publish(p));
        sync(p,"smithing",new int[]{Native950SmithingMasterwork.TAG,Native950SmithingWorkshop.TAG},()->{smithing(p);Native950SmithingSkills15.achievements(p);}); // SKILLS15 smithing: Work on Your Artisan I/II
        sync(p,"pets",new int[]{Native950SkillingPets.TAG},()->pets(p));
        sync(p,"clues",new int[]{Native950Clues.FEATURE_TAG},()->varp(p,7802,Native950Clues.read(p).completed));
        sync(p,"archaeology",new int[]{Native950ArchaeologyState.TAG_PROGRESS},()->archaeology(p));
        sync(p,"collections",new int[]{Native950ArchaeologyState.TAG_COLLECTIONS},()->collections(p));
        sync(p,"relics",new int[]{Native950ArchaeologyState.TAG_RELICS},()->Native950AchievementArchaeology.publishRelics(p));
        sync(p,"necro-forge",new int[]{Native950NecromancyStorage.TAG_PROGRESS},()->Native950AchievementNecromancy.crafted(p));
        sync(p,"necro-talents",new int[]{Native950AbilityUnlocks.TAG},()->{
            Native950AbilityUnlockBindings.refresh(p);Native950NecromancyAbilityExpansion.refresh(p);
            value(p,1848,0,Native950AbilityUnlocks.has(p,"double_escape")?1:0);
            value(p,1848,1,Native950AbilityUnlocks.has(p,"double_surge")?1:0);
        });
        sync(p,"contracts",new int[]{Native950ConstructionContracts.TAG,Native950ConstructionPlankBox.TAG},()->contracts(p));
        sync(p,"farm",new int[]{Native950PofState.TAG},()->farm(p));
        sync(p,"ports-progress",new int[]{Native950PortState.TAG},Native950Port.day(Native950Port.now()),()->Native950AchievementPortProgress.publish(p));
        sync(p,"garden",new int[]{Native950FarmingGarden.TAG},()->Native950AchievementFarm.garden(p));
        sync(p,"farming-reputation",new int[]{Native950PofGuild.TAG},()->Native950AchievementFarm.guild(p));
        sync(p,"runespan",new int[]{Native950RunespanPoints.TAG},()->{
            value(p,2827,0,Native950RunespanPoints.has(p,Native950RunespanPoints.PORTAL_REDIRECT)?1:0);
            value(p,2826,0,Native950RunespanPoints.esteem(p));
        });
        sync(p,"memorial",new int[]{Native950DivinationMemorial.TAG},()->Native950AchievementDivination.memorial(p));
        sync(p,"hall",new int[]{Native950DivinationHall.TAG},()->Native950AchievementDivination.hall(p));
        sync(p,"charm-sprites",new int[]{Native950HunterCharmSprites.TAG},()->value(p,2725,0,Native950HunterCharmSprites.total(p)));
    }
    private static void slayer(Player p){
        Native950SlayerRewards.Learn[] learns={Native950SlayerRewards.Learn.RING_CRAFTING,Native950SlayerRewards.Learn.HELM_CRAFTING,Native950SlayerRewards.Learn.QUICK_BLOWS,Native950SlayerRewards.Learn.FUSE_RINGS};
        for(int i=0;i<learns.length;i++)value(p,2853,i+1,Native950SlayerRewards.learned(p,learns[i])?1:0);
        value(p,2851,0,Native950SlayerRewards.learned(p,Native950SlayerRewards.Learn.FEROCIOUS)?1:0);
    }
    private static void farm(Player p){
        Native950PofState state=Native950PofState.decodeOrFresh(Native950FeatureState.stored(p).get(Native950PofState.TAG));
        Native950AchievementFarm.publish(p,state);
        Native950PofBreedingLogUi.catalogue();
        for(Native950PofBreedingLogUi.Row row:Native950PofBreedingLogUi.ROWS)bit(p,row.varbit,row.earned(state)?1:0);
        value(p,2607,0,state.cured);
        Native950AchievementEvents.atLeast(p,2604,0,state.beans);
    }
    private static void contracts(Player p){
        try{
            int completed=Native950ConstructionContracts.State.decode(Native950FeatureState.stored(p).get(Native950ConstructionContracts.TAG)).completed();
            int[] counts={1,10,25,50,100};
            for(int i=0;i<counts.length;i++)value(p,2935+i,0,completed>=counts[i]?1:0);
            int upgrades=Native950ConstructionPlankBox.State.decode(Native950FeatureState.stored(p).get(Native950ConstructionPlankBox.TAG)).upgrades;
            value(p,2934,0,upgrades>=2?1:0);
        }catch(java.io.IOException corrupt){throw new IllegalStateException("Invalid saved construction achievements",corrupt);}
    }
    private static void bosses(Player p){
        Native950BossRecords.verify();Native950BossRecords.State state=Native950BossRecords.read(p);
        for(Native950BossRecords.Boss boss:Native950BossRecords.BOSSES.values())bit(p,boss.killsBit,state.kills.getOrDefault(boss.structure,0));
        Set<Integer> items=new HashSet<>();for(int log:Native950BossRecords.LOGS)for(int item:Native950BossRecords.items(log))items.add(item);
        for(int item:items)bit(p,Native950BossRecords.itemBit(item),state.items.getOrDefault(item,0));
        Native950AchievementCollections.publish(p,state);
    }
    private static void smithing(Player p){
        int mask=Native950SmithingMasterwork.flags(p);
        for(int i=0;i<5;i++){value(p,2871,i,(mask>>>i)&1);value(p,3519,i,(mask>>>(i+5))&1);}
    }
    private static void pets(Player p){
        for(int i=0;i<PET_NAMES.length;i++){
            Native950SkillingPets.Pet found=null;
            for(Native950SkillingPets.Pet pet:Native950SkillingPets.Pet.values())if(pet.name.equalsIgnoreCase(PET_NAMES[i]))found=pet;
            if(found==null)throw new IllegalStateException("Missing skilling pet "+PET_NAMES[i]);
            value(p,PET_TASKS[i],0,Native950SkillingPets.unlocked(p,found.skill)?1:0);
        }
    }
    private static void archaeology(Player p){
        Native950ArchaeologyState.Progress state=Native950ArchaeologyState.progress(p);
        value(p,2285,0,state.excavated);value(p,2308,0,state.restored);
        value(p,2301,0,Math.min(Integer.MAX_VALUE,(long)state.researchMinutes*100));
        Native950ArchaeologyResearchUi.syncCompleted(p);
        Native950ArchaeologyMysteries.sync(p);
        Native950AchievementArchaeology.mysteries(p);
    }
    private static void collections(Player p){
        Map<String,Native950ArchaeologyCollections.Collection> collections=new HashMap<>();
        for(Native950ArchaeologyCollections.Collection c:Native950ArchaeologyCollections.all())collections.put(Native950AchievementArchaeology.collectionName(c),c);
        Map<Integer,Native950ArchaeologyState.CollectionRow> saved=Native950ArchaeologyState.collections(p);
        // Repeat completions count for The Contributor; unique collection awards remain separate.
        long total=0;
        for(Native950ArchaeologyCollections.Collection c:Native950ArchaeologyCollections.all()){
            Native950ArchaeologyState.CollectionRow row=saved.get(c.id);
            if(row!=null)total+=Math.max(0,row.completions);
        }
        value(p,2277,0,Math.min(Integer.MAX_VALUE,total));
        for(Condition condition:get(1079).completion){
            Native950ArchaeologyCollections.Collection c=collections.get(condition.text);if(c==null)continue;
            Native950ArchaeologyState.CollectionRow row=saved.get(c.id);
            publish(p,condition,row!=null&&row.completions>0?1:0);
        }
    }
    static void value(Player p,int task,int step,long amount){
        Definition d=get(task);if(d==null||step<0||step>=d.completion.size())throw new IllegalStateException("Missing achievement source "+task+":"+step);
        publish(p,d.completion.get(step),amount);
    }
    private static void publish(Player p,Condition condition,long amount){
        if(condition.ids.length!=1)throw new IllegalStateException("Achievement source must own a single variable");
        int id=condition.ids[0];
        switch(condition.kind){
            case VARP:varp(p,id,amount);break;
            case VARBIT:bit(p,id,amount);break;
            case VARP_BITS:{long mask=(condition.width==32?0xffffffffL:(1L<<condition.width)-1)<<condition.shift;
                int next=(int)((Integer.toUnsignedLong(p.getVarsManager().getValue(id))&~mask)|((amount<<condition.shift)&mask));
                varp(p,id,next);break;}
            case VARBIT_BITS:{long mask=(condition.width==32?0xffffffffL:(1L<<condition.width)-1)<<condition.shift;
                long next=(Integer.toUnsignedLong(p.getVarsManager().getBitValue(id))&~mask)|((amount<<condition.shift)&mask);
                bit(p,id,next);break;}
            default:throw new IllegalStateException("Not a publishable achievement source: "+condition.kind);
        }
    }
    static void publishAtLeast(Player p,Condition c,long amount){
        if(c.ids.length!=1)throw new IllegalStateException("Event must own one achievement input");
        long current;
        switch(c.kind){
            case VARP:current=p.getVarsManager().getValue(c.ids[0]);break;
            case VARBIT:current=p.getVarsManager().getBitValue(c.ids[0]);break;
            case VARP_BITS:current=(Integer.toUnsignedLong(p.getVarsManager().getValue(c.ids[0]))>>>c.shift)&(c.width==32?0xffffffffL:(1L<<c.width)-1);break;
            case VARBIT_BITS:current=(Integer.toUnsignedLong(p.getVarsManager().getBitValue(c.ids[0]))>>>c.shift)&(c.width==32?0xffffffffL:(1L<<c.width)-1);break;
            // Quest, skill and other-achievement conditions are read from those owners. A league task
            // still keeps a journal row so the task can be claimed; writing that row as a var disconnects the player.
            case SKILL:case QUEST:case ACHIEVEMENT:return;
            default:throw new IllegalStateException("Not a gameplay variable");
        }
        if(current<amount)publish(p,c,amount);
    }
    static void bit(Player p,int id,long amount){
        if(id<0)return;VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(id);
        if(d.baseVar<0||d.varDomain!=0)return;
        int width=d.endBit-d.startBit+1;long mask=width==32?0xffffffffL:(1L<<width)-1;
        long value=Math.min(mask,Math.max(0,amount));long shifted=mask<<d.startBit;
        int next=(int)((Integer.toUnsignedLong(p.getVarsManager().getValue(d.baseVar))&~shifted)|(value<<d.startBit));
        varp(p,d.baseVar,next);
    }
    private static void varp(Player p,int id,long amount){
        int value=(int)Math.min(Integer.MAX_VALUE,amount);
        if(p.getVarsManager().getValue(id)!=value)Native950ArchaeologyUi.varp(p,id,value);
    }
    private Native950AchievementSources(){}
}
