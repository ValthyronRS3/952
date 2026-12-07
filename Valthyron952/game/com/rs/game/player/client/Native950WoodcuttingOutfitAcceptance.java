package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual 950 helm menus, additive probability boundaries and the original Woodcutting action. */
public final class Native950WoodcuttingOutfitAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            try(Native950FishingOutfitAcceptance.Fixture f=new Native950FishingOutfitAcceptance.Fixture()){
                menus(f);rates(f.p);save(f);
            }
            try(Native950WoodcuttingAcceptance.Fixture f=new Native950WoodcuttingAcceptance.Fixture()){chops(f);}
            return null;
        }).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"No scheduler failure");
        System.out.println("PASS: sentinel Configure and autoburn, "+checks+" checks; actual cache and original action");
    }
    static void menus(Native950FishingOutfitAcceptance.Fixture f){
        for(int id:new int[]{39730,39735,39740,39745}){
            f.clear();f.wear(id);f.run(2);Native950WoodcuttingOutfit.select(f.p,false);
            check("Configure".equals(ItemDefinitions.getItemDefinitions(id).getEquipmentOptions()[3]),"Cache Configure "+id);
            f.button(100,1462,31,0,id);
            check(f.p.getNative950Dialogues().isOpen(1188),"Worn Configure route "+id);
            f.response(8);check(Native950WoodcuttingOutfit.burnSelected(f.p),"Burn preference "+id);
            f.button(100,1462,31,0,id);f.response(13);
            check(!Native950WoodcuttingOutfit.burnSelected(f.p),"Keep preference "+id);
        }
        f.button(100,1462,31,0,39745);f.p.getEquipment().getItems().set(0,new Item(39745,1));f.response(8);
        check(!Native950WoodcuttingOutfit.burnSelected(f.p),"Same-ID replacement invalidates menu");
        f.run(2);f.button(100,1462,31,0,39745);f.p.getEquipment().getItems().set(0,null);f.response(8);
        check(!Native950WoodcuttingOutfit.burnSelected(f.p),"Removed helm invalidates menu");
    }
    static void rates(Player p){
        level(p,Skills.FIREMAKING,99);Native950WoodcuttingOutfit.select(p,true);
        for(int[] set:Native950WoodcuttingBoosts.SENTINEL){
            wear(p,set);check(count(p,1521,-1)==3,"Every matching sentinel set has 3/12 burn chance");
            check(count(p,1521,13661)==7,"Sentinel and adze add to 7/12");
        }
        wear(p,39730,39731,39732,39733,39749);
        check(count(p,1521,-1)==3,"Nature piece substitutes in a matching base set");
        wear(p,39730,39736,39732,39733,39734);
        check(count(p,1521,-1)==0,"Mixed base outfits grant no burn chance");
        check(count(p,1521,13661)==4,"Invalid outfit retains independent adze chance");
        wear(p,39745,39746,39747,39748,39749);
        level(p,Skills.FIREMAKING,14);check(count(p,1521,-1)==0,"Oak Firemaking level gate");
        p.getSkills().setLevelWithoutRefresh(Skills.FIREMAKING,15);
        check(count(p,1521,-1)==3,"Boosted Firemaking meets log requirement");
        check(count(p,1521,13661)==3,"Adze still needs base level 92");
        level(p,Skills.FIREMAKING,91);check(count(p,1513,13661)==3,"Adze cannot bypass base 92");
        level(p,Skills.FIREMAKING,99);
        for(int id:new int[]{24121,37770,37771,3239,-1,995})check(count(p,id,13661)==0,"Excluded resource "+id);
        Native950WoodcuttingOutfit.select(p,false);
        check(count(p,1521,-1)==0 && count(p,1521,13661)==4,"Keep disables only outfit effect");
        check(Native950WoodcuttingOutfit.burnSource(p,1521,13661,-1)==0
                && Native950WoodcuttingOutfit.burnSource(p,1521,13661,12)==0,"Invalid roll grants nothing");
    }
    static int count(Player p,int log,int axe){int result=0;for(int roll=0;roll<12;roll++)if(Native950WoodcuttingOutfit.burnSource(p,log,axe,roll)>0)result++;return result;}
    static void chops(Native950WoodcuttingAcceptance.Fixture f){
        f.level(120);level(f.p,Skills.FIREMAKING,99);wear(f.p,39745,39746,39747,39748,39749);
        Native950WoodcuttingOutfit.select(f.p,true);
        boolean sawBurn=false,sawKept=false;
        for(int attempt=0;attempt<80&&(!sawBurn||!sawKept);attempt++){
            f.clear();check(Native950Skilling.giveItem(f.p,58247,1),"Hatchet supplied");
            WorldObject tree=f.spawnReachable(38731,10);
            double wc=f.p.getSkills().getXp(Skills.WOODCUTTING),fm=f.p.getSkills().getXp(Skills.FIREMAKING);
            int burned=f.p.getLogsBurned();
            check(Native950Woodcutting.start(f.p,tree),"Start original oak action");
            for(int t=0;t<400&&f.p.getSkills().getXp(Skills.WOODCUTTING)==wc;t++)f.tick();
            f.p.getActionManager().forceStop();
            double gain=f.p.getSkills().getXp(Skills.WOODCUTTING)-wc;
            check(Math.abs(gain-37.5)<.01,"Consumed and kept logs retain base Woodcutting XP");
            if(f.p.getSkills().getXp(Skills.FIREMAKING)>fm){
                sawBurn=true;check(Math.abs(f.p.getSkills().getXp(Skills.FIREMAKING)-fm-60)<.01,"Sentinel grants ordinary oak Firemaking XP");
                check(f.amount(1521)==0 && f.p.getLogsBurned()==burned+1,"Consumed new log and Firemaking counter");
            }else{sawKept=true;check(f.amount(1521)==1,"Non-proc keeps oak log");}
            f.despawn(tree);
        }
        check(sawBurn&&sawKept,"Original action exercises both sentinel outcomes");
        f.clear();for(int s=0;s<28;s++)f.p.getInventory().items.set(s,new Item(1511,1));
        WorldObject tree=f.spawnReachable(38731,10);
        check(!Native950Woodcutting.start(f.p,tree),"Probabilistic burning does not allow a full backpack");
        f.despawn(tree);
    }
    static void save(Native950FishingOutfitAcceptance.Fixture f)throws Exception{
        Native950WoodcuttingOutfit.select(f.p,true);Native950FeatureState.put(f.p,65000,new byte[]{8,5});
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.capture(f.p).encode(new DataOutputStream(bytes));
        Native950WoodcuttingOutfit.select(f.p,false);
        Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))).restore(f.p);
        check(Native950WoodcuttingOutfit.burnSelected(f.p),"Saved setting restored");
        f.p.reset(true);f.drain();check(Native950WoodcuttingOutfit.burnSelected(f.p),"Death retains setting");
        check(java.util.Arrays.equals(new byte[]{8,5},Native950FeatureState.stored(f.p).get(65000)),"Unrelated data preserved");
        for(byte[] bad:new byte[][]{new byte[0],{1,2},{2,1},{1,1,1}}){
            Native950FeatureState.put(f.p,Native950WoodcuttingOutfit.TAG,bad);
            check(!Native950WoodcuttingOutfit.burnSelected(f.p),"Unknown/corrupt state keeps logs");
            check(java.util.Arrays.equals(bad,Native950FeatureState.capture(f.p).get(Native950WoodcuttingOutfit.TAG)),"Opaque state preserved");
        }
    }
    static void level(Player p,int skill,int n){p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,n));p.getSkills().setLevelWithoutRefresh(skill,n);}
    static void wear(Player p,int... ids){for(int s=0;s<p.getEquipment().getItems().getSize();s++)p.getEquipment().getItems().set(s,null);for(int id:ids)p.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(id).getEquipSlot(),new Item(id,1));}
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
}
