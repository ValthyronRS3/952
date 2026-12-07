package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementFishingAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static void rules()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            // task, native caught item, player's bank-side tile, barehand requirement.
            int[][] sites={{480,317,2794,3282,0},{689,15270,3625,5082,0},{703,317,2634,3690,0},
                    {726,383,2409,3781,1},{741,377,2925,3179,0},{800,317,3244,3151,0},
                    {810,349,3238,3243,0},{833,331,3238,3243,0},{890,383,3474,3194,1},
                    {951,335,3105,3425,0},{1982,40287,3213,2625,0}};
            for(int[] s:sites){
                f.player.setLocation(new WorldTile(3217,3258,0));Native950AchievementEvents.fished(f.player,s[1],s[4]==1);
                check(!Native950Achievements.complete(f.player,s[0]),"Wrong region rejects catch "+s[0]);
                f.player.setLocation(new WorldTile(s[2],s[3],1));Native950AchievementEvents.fished(f.player,s[1],s[4]==1);
                check(!Native950Achievements.complete(f.player,s[0]),"Wrong plane rejects catch "+s[0]);
                f.player.setLocation(new WorldTile(s[2],s[3],0));
                if(s[4]==1){Native950AchievementEvents.fished(f.player,s[1],false);check(!Native950Achievements.complete(f.player,s[0]),"Harpoon is not barehanded "+s[0]);}
                Native950AchievementEvents.fished(f.player,s[1],s[4]==1);
                check(Native950Achievements.complete(f.player,s[0]),"Committed regional catch "+s[0]);
            }
            f.player.setLocation(new WorldTile(2855,3424,0));
            Native950AchievementEvents.produced(f.player,Skills.COOKING,new Item[]{new Item(363)},new Item[]{new Item(365)});
            check(!Native950Achievements.complete(f.player,918),"Cooking bought bass cannot replace the catch step");
            Native950AchievementEvents.fished(f.player,363,false);
            check(!Native950Achievements.complete(f.player,918),"Caught bass still needs cooking");
            Native950FeatureState.stored(f.player).commit(f.player);
            f.player.setLocation(new WorldTile(3217,3258,0));
            Native950AchievementEvents.produced(f.player,Skills.COOKING,new Item[]{new Item(363)},new Item[]{new Item(365)});
            check(!Native950Achievements.complete(f.player,918),"Cooking outside Catherby rejects bass");
            f.player.setLocation(new WorldTile(2855,3424,0));
            Native950AchievementEvents.produced(f.player,Skills.COOKING,new Item[]{new Item(363)},new Item[]{new Item(367)});
            check(!Native950Achievements.complete(f.player,918),"Burnt bass does not complete catch-and-cook");
            Native950AchievementEvents.produced(f.player,Skills.COOKING,new Item[]{new Item(363)},new Item[]{new Item(365)});
            check(Native950Achievements.complete(f.player,918),"Saved catch plus cooked bass completes diary");
            Native950AchievementEvents.fished(f.player,383,false,2);Native950AchievementEvents.fished(f.player,383,false,2);
            check(!Native950Achievements.complete(f.player,926),"Two doubled catches are four sharks, not five");
            Native950AchievementEvents.fished(f.player,383,false,0);
            check(!Native950Achievements.complete(f.player,926),"Zero catches add no progress");
            Native950AchievementEvents.fished(f.player,383,false);
            check(Native950Achievements.complete(f.player,926),"Fifth shark reaches threshold");
        }
    }
    private static void actualCatches()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.FISHING,99);f.level(Skills.COOKING,99);
            f.player.setLocation(new WorldTile(2855,3424,0));World.updateEntityRegion(f.player);
            f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.run(2);
            NPC spot=NPC.createNative950(322,new WorldTile(2855,3423,0),1);World.addNative950Npc(spot);World.updateEntityRegion(spot);
            WorldObject fire=null;
            try{
                f.give(311,1);for(int i=1;i<28;i++)f.player.getInventory().items.set(i,new Item(1511));
                check(!Native950Fishing.start(f.player,spot,3)&&!Native950Achievements.complete(f.player,926),"Full backpack refuses catch and progress");
                f.clear();f.give(311,1);
                check(Native950Fishing.start(f.player,spot,3),"Real Catherby harpoon action starts");
                for(int i=0;i<1500&&!Native950Achievements.complete(f.player,926);i++)f.run(1);
                check(f.amount(383)>=5&&Native950Achievements.complete(f.player,926),"Actual caught sharks and the five-shark diary agree");
                f.clear();f.give(305,1);
                check(Native950Fishing.start(f.player,spot,1),"Real Catherby big-net action starts");
                for(int i=0;i<2000&&f.amount(363)==0;i++){
                    f.run(1);
                    // Discard other net catches so a slow bass roll cannot fill the backpack first.
                    for(int slot=0;slot<28;slot++){Item item=f.player.getInventory().getItem(slot);if(item!=null&&item.getId()!=305&&item.getId()!=363)f.player.getInventory().items.set(slot,null);}
                }
                f.input.walking();f.run(2);
                check(f.amount(363)>0&&!Native950Achievements.complete(f.player,918),"Actual bass catch awaits cooking");
                fire=new WorldObject(70755,10,0,2856,3424,0);World.spawnObject(fire);
                check(Native950Cooking.start(f.player,fire,363,1),"Caught bass starts cooking in Catherby");
                f.run(12);
                check(f.amount(365)>0&&Native950Achievements.complete(f.player,918),"Actual bass cooking commits its diary");
            }finally{f.player.getActionManager().forceStop();if(fire!=null)World.removeObject(fire);World.removeNative950Npc(spot);}
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{rules();actualCatches();return null;}).get(240,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No failed scheduler actions");
        System.out.println("PASS: fishing achievements "+checks+" checks, regional gates and actual Catherby catches/cooking");System.exit(0);
    }
}
