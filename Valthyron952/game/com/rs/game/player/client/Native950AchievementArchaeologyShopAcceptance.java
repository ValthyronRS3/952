package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementArchaeologyShopAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private static void run()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Player p=f.player;for(int skill:new int[]{Skills.CRAFTING,Skills.SMITHING,Skills.DIVINATION,Skills.INVENTION,Skills.ARCHAEOLOGY})f.level(skill,120);
            Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(p);s.qualification=Native950ArchaeologyState.GUILDMASTER;Native950ArchaeologyState.store(p,s);
            Native950AchievementSources.publish(p);check(!Native950Achievements.complete(p,2300),"Fresh Guildmaster has no paid unlock achievement");
            int upgrades=0,pieces=0;
            for(List<Native950ArchaeologyGuildShop.Offer> tab:Native950ArchaeologyGuildShop.tabs())for(Native950ArchaeologyGuildShop.Offer offer:tab){
                if(offer.unlock==null&&(offer.item<49936||offer.item>49945))continue;
                f.clear();check(!Native950ArchaeologyGuildShop.buy(p,offer,1,()->true),"Unfunded shop purchase refuses "+offer.struct);
                f.give(Native950ArchaeologyCollections.CHRONOTES,offer.cost);
                check(!Native950ArchaeologyGuildShop.buy(p,offer,1,()->false),"Cancelled shop purchase refuses "+offer.struct);
                check(f.amount(Native950ArchaeologyCollections.CHRONOTES)==offer.cost,"Refused purchase retains exact price");
                check(Native950ArchaeologyGuildShop.buy(p,offer,1,()->true),"Actual shop purchase commits "+offer.struct);
                check(f.amount(Native950ArchaeologyCollections.CHRONOTES)==0,"Successful purchase spends exact price");
                if(offer.unlock==null){pieces++;check(f.amount(offer.item)==1,"Real outfit piece delivered");
                    check(p.getVarsManager().getBitValue(47010+offer.item-49936)==1,"Outfit acquisition records immediately");}
                else upgrades++;
                f.clear();Native950FeatureState.capture(p).commit(p);Native950AchievementSources.publish(p);
                check(Native950Achievements.complete(p,2300)==(upgrades==15&&pieces==10),"All fifteen upgrades and ten pieces required after dropping purchased outfit");
            }
            check(upgrades==15&&pieces==10&&Native950Achievements.complete(p,2300),"Every permanent Guild shop unlock audited");
            check(Native950Achievements.complete(p,2275),"Master outfit ownership also survives immediate removal");
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No scheduler errors");System.out.println("PASS: Archaeology shop achievements "+checks+" checks");System.exit(0);
    }
}
