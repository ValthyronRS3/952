package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Original Fishing action: exact extractor charges and both documented award modes. */
public final class Native950FishingDwarvenAcceptance {
    static int checks;static double rate;
    static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static boolean near(double a,double b){return Math.abs(a-b)<0.0001;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" dwarven Fishing checks: modes, bait, charges, last use, full backpack, urns, augmented priority, effigy, porter, consume and controller refusal");
    }
    static int charges(Native950FishingOutfitAcceptance.Fixture f){Item item=f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(34520));return item==null?0:item.getCharges();}
    static void reset(Native950FishingOutfitAcceptance.Fixture f,boolean resource,int charges){
        f.p.getActionManager().forceStop();f.clear();f.wear();f.p.getBank().bankTabs=new Item[][]{new Item[0]};
        f.p.getControlerManager().removeControlerWithoutCheck();Native950FeatureState.put(f.p,196,new byte[]{1,(byte)(resource?4:0)});
        Native950FeatureState.put(f.p,Native950DivinationPorter.TAG,null);Native950FishingOutfit.select(f.p,false);
        Native950ArchaeologyState.storeRelics(f.p,new Native950ArchaeologyState.Relics());
        f.give(307,1);f.p.getInventory().items.set(1,new Item(34520,1,charges));f.p.getInventory().refresh();f.run(2);
    }
    static void catchOne(Native950FishingOutfitAcceptance.Fixture f){int before=charges(f);check(Native950Fishing.start(f.p,f.npc,3),"Baitless original Fishing action starts");
        for(int tick=0;tick<1200&&charges(f)==before;tick++)f.run(1);f.p.getActionManager().forceStop();check(charges(f)==before-1,"Exactly one successful catch charge");}
    static int fishCount(Native950FishingOutfitAcceptance.Fixture f){return f.p.getInventory().getAmountOf(327)+f.p.getInventory().getAmountOf(345);}
    static double lastBase(Native950FishingOutfitAcceptance.Fixture f){return f.p.getInventory().getAmountOf(327)>0?20:30;}
    static void run()throws Exception{
        try(Native950FishingOutfitAcceptance.Fixture f=new Native950FishingOutfitAcceptance.Fixture()){
            double x=f.p.getSkills().getXp(Skills.FISHING);f.p.getSkills().addXp(Skills.FISHING,100);rate=(f.p.getSkills().getXp(Skills.FISHING)-x)/100;
            reset(f,false,3);f.give(20346,1);x=f.p.getSkills().getXp(Skills.FISHING);int n=f.p.getFishCaught();catchOne(f);
            double earned=(f.p.getSkills().getXp(Skills.FISHING)-x)/rate;
            check(near(earned,40)||near(earned,60),"Experience mode doubles this catch's Fishing XP");check(fishCount(f)==0&&f.p.getFishCaught()==n,"Experience mode gives no fish or catch progress");
            Item urn=f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(20347));check(urn!=null&&urn.getCharges()==Math.round(earned*10),"Experience-mode urn tracks doubled base XP");
            reset(f,true,3);f.give(20346,1);x=f.p.getSkills().getXp(Skills.FISHING);n=f.p.getFishCaught();catchOne(f);
            check(fishCount(f)==2&&f.p.getFishCaught()==n+2,"Resource mode catches two and records both");check(near(x,f.p.getSkills().getXp(Skills.FISHING)),"Resource mode grants no Fishing XP");
            urn=f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(20347));check(urn!=null&&urn.getCharges()==Math.round(lastBase(f)*10),"Resource mode still fills urn at normal rate");
            reset(f,false,1);for(int i=2;i<28;i++)f.p.getInventory().items.set(i,new Item(1511));x=f.p.getSkills().getXp(Skills.FISHING);catchOne(f);
            check(charges(f)==0&&f.p.getSkills().getXp(Skills.FISHING)>x&&f.p.getInventory().getFreeSlots()==1,"Final XP charge breaks tool and works with full backpack");
            reset(f,true,2);for(int i=2;i<28;i++)f.p.getInventory().items.set(i,new Item(1511));
            check(!Native950Fishing.start(f.p,f.npc,3)&&charges(f)==2,"Resource mode full backpack refuses without charge");
            reset(f,false,3);Native950FeatureState.put(f.p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
            Item rod=Native950InventionPerksAcceptance.augmented(42276,0,new int[]{Native950InventionPerks.FURNACE,4});f.p.getEquipment().getItems().set(3,rod);
            double pack=Native950ChargePack.charges(f.p);x=rod.getInventionData().getXp();catchOne(f);
            check(Native950ChargePack.charges(f.p)==pack&&near(rod.getInventionData().getXp(),x),"Extractor bypasses augmented-tool charge drain and item XP");
            reset(f,true,3);f.give(50508,1);f.give(20346,1);x=f.p.getSkills().getXp(Skills.FISHING);catchOne(f);
            Item effigy=f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(50509));
            check(effigy!=null&&effigy.getCharges()>0&&near(x,f.p.getSkills().getXp(Skills.FISHING)),"Resource mode fills effigy while awarding no Fishing XP");
            check(f.p.getInventory().getAmountOf(20346)==1&&f.p.getInventory().getAmountOf(20347)==0,"Effigy retains priority over urn");
            reset(f,true,3);f.p.getEquipment().getItems().set(17,new Item(29275));Native950DivinationPorter.tick(f.p);int porter=Native950DivinationPorter.charges(f.p);catchOne(f);
            Item sardines=f.p.getBank().getItem(327),herring=f.p.getBank().getItem(345);
            check(fishCount(f)==0&&((sardines!=null&&sardines.getAmount()==2)||(herring!=null&&herring.getAmount()==2))&&Native950DivinationPorter.charges(f.p)==porter-2,"Equipped ordinary porter banks both catches and spends two charges");
            reset(f,true,3);f.give(29276,1);Native950DivinationPorter.save(f.p,0,1);catchOne(f);
            sardines=f.p.getBank().getItem(327);herring=f.p.getBank().getItem(345);
            check(fishCount(f)==1&&((sardines!=null&&sardines.getAmount()==1)||(herring!=null&&herring.getAmount()==1))&&Native950DivinationPorter.charges(f.p)==0&&f.p.getInventory().getAmountOf(29276)==0,"Last backpack sign charge banks one catch, retains the other, then expires");
            reset(f,false,3);f.wear(34215,34216,34217,34218,34219);Native950FishingOutfit.select(f.p,true);
            check(Native950GatheringDwarvenTools.extractor(f.p)==null&&!Native950Fishing.start(f.p,f.npc,3)&&charges(f)==3,"Consume outfit suppresses extractor and restores bait requirement");
            reset(f,true,3);f.p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canAddInventoryItem(int id,int amount){return id!=327&&id!=345;}});
            check(Native950Fishing.start(f.p,f.npc,3),"Controller fixture starts original action");x=f.p.getSkills().getXp(Skills.FISHING);for(int tick=0;tick<1200&&f.p.getActionManager().getAction()!=null;tick++)f.run(1);
            check(charges(f)==3&&fishCount(f)==0&&near(x,f.p.getSkills().getXp(Skills.FISHING)),"Rejected catch cannot spend charge or award XP");f.p.getControlerManager().removeControlerWithoutCheck();f.run(2);
        }
    }
}
