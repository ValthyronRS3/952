package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofState.*;
import static com.rs.game.player.client.Native950PofData.*;

/** Farm milestones use durable births, purchases and committed pen contents. */
final class Native950AchievementFarm {
    private static final Object FRUIT=new Object();
    static final int[] HONEY={43945,43947,43949,43951,43953,52834,52835,52836,52837,52838};
    static final class Harvest {long started;int count;Harvest(long started){this.started=started;}}
    static void honey(Player p,int item){
        for(int i=0;i<HONEY.length;i++)if(HONEY[i]==item){Native950AchievementEvents.mark(p,3105,i);return;}
    }
    static void fruit(Player p,int amount){
        if(amount<=0)return;
        long now=com.rs.utils.Utils.currentTimeMillis();
        Harvest h=(Harvest)p.getTemporaryAttributtes().get(FRUIT);
        if(h!=null&&h.count>=60)return;
        if(h==null||now<h.started||now-h.started>240000){
            if(h!=null)p.sendMessage("Your progress for the 'Smartest Harvest' achievement has been reset.");
            h=new Harvest(now);p.getTemporaryAttributtes().put(FRUIT,h);
        }
        h.count=(int)Math.min(60,(long)h.count+amount);
        if(h.count==60)Native950AchievementEvents.mark(p,2590,0);
    }
    static void harvested(Player p,com.rs.game.WorldObject patch,int product){
        if(patch==null||patch.getPlane()!=0)return;
        Native950AchievementRegionalChains.harvested(p,patch,product);
        if(product==6016&&patch.getId()==7771&&patch.getX()==3315&&patch.getY()==3202)Native950AchievementEvents.mark(p,539,0);
        if(product==225&&patch.getId()==7850&&patch.getX()==3601&&patch.getY()==3525)Native950AchievementEvents.mark(p,854,0);
        if(product==6004&&patch.getId()==8337&&patch.getX()==3451&&patch.getY()==3472)Native950AchievementEvents.mark(p,872,0);
        if(product==225&&patch.getId()==37988&&patch.getX()==2985&&patch.getY()==3692)Native950AchievementEvents.mark(p,1022,0);
    }
    static void planted(Player p,com.rs.game.WorldObject patch,int seed){
        if(seed==5306&&patch!=null&&patch.getId()==8176&&Native950AchievementCooking.area(patch,2664,3523,2668,3528))Native950AchievementEvents.mark(p,902,0);
    }
    static void treeLog(Player p,com.rs.game.WorldObject patch,int seed,int log){
        // Respect your Elders: this callback is only after the owner's grown farming tree delivers a log.
        if(seed==31437&&log==29556&&Native950AchievementCrafting.at(patch,93367,2270,3387,1))
            Native950AchievementEvents.mark(p,648,0);
    }
    /** Unlocks derive from the committed Garden record; a purchase must not need a second save slot. */
    static void garden(Player p){
        Native950FarmingGarden.State s=Native950FarmingGarden.state(p);
        int power=s==null?0:s.power,upgrades=s==null?0:s.upgrades;
        Native950AchievementSources.value(p,3218,0,power>=1?1:0);
        Native950AchievementSources.value(p,3266,0,power);
        Native950AchievementSources.value(p,3219,0,power);
        // The cache's listed seven upgrades exclude Bountiful Harvest 2, outfit pieces and furniture plans.
        int[] bits={Native950FarmingGarden.SPEEDY,Native950FarmingGarden.BOUNTIFUL,
            Native950FarmingGarden.QUICK_CENSE,Native950FarmingGarden.MAKES_CENSE};
        for(int i=0;i<bits.length;i++)Native950AchievementSources.value(p,3219,i+1,(upgrades&(1<<bits[i]))!=0?1:0);
        Native950AchievementSources.value(p,3219,5,s!=null&&s.honorary?1:0);
        Native950AchievementSources.value(p,3219,6,(upgrades&(1<<Native950FarmingGarden.BUCKETS))!=0?1:0);
    }
    /** Decode the durable owner, never its mutable working state or the client reputation varp. */
    static void guild(Player p){
        boolean maximum=false;byte[] saved=Native950FeatureState.stored(p).get(Native950PofGuild.TAG);
        if(saved!=null)try{maximum=Native950PofGuild.State.decode(saved).tenths==Native950PofGuild.MAX_TENTHS;}
        catch(java.io.IOException|RuntimeException corrupt){ /* Unknown/corrupt owner state earns no unlock. */ }
        Native950AchievementSources.value(p,3273,0,maximum?1:0);
    }
    static void publish(Player p,Native950PofState s){
        if(s.tutorial>=Native950PofTutorial.DONE)Native950AchievementEvents.atLeast(p,2605,0,7);
        // The cache shares one flag between the two medium deeds, and likewise the large deeds.
        // Publish those pairs only when BOTH deeds have actually been bought.
        boolean[] market={s.deeds[SMALL]>=1,s.deeds[SMALL]>=2,s.deeds[MEDIUM]>=2,s.deeds[MEDIUM]>=2,
            s.deeds[LARGE]>=2,s.deeds[LARGE]>=2,s.has(Native950PofState.U_BANK_CHEST),s.totemsOwned>=6,
            s.has(Native950PofState.U_NOTED),s.has(Native950PofState.U_SEASONALISER),
            s.has(Native950PofState.U_MULTI_SMALL),s.has(Native950PofState.U_MULTI_MEDIUM),s.has(Native950PofState.U_MULTI_LARGE)};
        for(int i=0;i<market.length;i++)if(market[i])Native950AchievementEvents.mark(p,2606,i);
        for(int i=0;i<5;i++)if(Native950PofRanch.hasDeed(s,ROOT_FIRST+i))Native950AchievementEvents.atLeast(p,2646,i,i==3?2:1);
        int[] ranchBreeding={Native950PofState.U_ROOT_BREED_SMALL,Native950PofState.U_ROOT_BREED_MEDIUM,Native950PofState.U_ROOT_BREED_LARGE};
        for(int i=0;i<ranchBreeding.length;i++)if(s.has(ranchBreeding[i]))Native950AchievementEvents.mark(p,2646,5+i);
        if(s.has(Native950PofState.U_ROOT_BARN))Native950AchievementEvents.mark(p,2646,8);
        if(s.has(Native950PofState.U_EVER_SO_CLEVER))Native950AchievementEvents.mark(p,2612,0);
        Native950AchievementEvents.atLeast(p,2618,0,s.cowsCleaned);
        if((s.achievementFlags&2)!=0)Native950AchievementEvents.mark(p,2621,0);
        if((s.achievementFlags&4)!=0)Native950AchievementEvents.mark(p,2613,0);
        if((s.achievementFlags&1)!=0)Native950AchievementEvents.mark(p,2619,0);
        for(int species=1;species<=9;species++)if((s.ravenswornBorn&(1<<species))!=0)Native950AchievementEvents.mark(p,2621+species,0);
        int one=0,two=0;
        for(Native950PofPerks.Perk perk:Native950PofPerks.Perk.values()){
            if(perk.species>DRAGON)continue;int tier=Native950PofPerks.tier(s,perk);
            if(tier>=1)one++;if(tier>=2)two++;
        }
        if(one>=9)Native950AchievementEvents.mark(p,2611,0);
        if(two>=6)Native950AchievementEvents.mark(p,2610,0);
        boolean rabbits=true;
        for(int pen=0;pen<2;pen++){
            if(!s.built(pen)||s.pens[pen].animals.size()!=PEN_CAPACITY[pen])rabbits=false;
            for(Animal a:s.pens[pen].animals)if(a.speciesDef().id!=RABBIT)rabbits=false;
        }
        if(rabbits)Native950AchievementEvents.mark(p,2614,0);
        for(int pen=0;pen<=BREEDING_PEN;pen++){
            if(!s.built(pen))continue;int seasons=0;
            for(Animal a:s.pens[pen].animals)if(a.speciesDef().id==SHEEP&&!a.female&&a.breed>=25&&a.breed<=28)seasons|=1<<(a.breed-25);
            if(seasons==15)Native950AchievementEvents.mark(p,2616,0);
        }
    }
    private Native950AchievementFarm(){}
}
