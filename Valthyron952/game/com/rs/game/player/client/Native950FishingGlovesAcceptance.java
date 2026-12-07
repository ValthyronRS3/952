package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual catches, native encrypted Inspect/Wear and persisted per-pair glove condition. */
public final class Native950FishingGlovesAcceptance {
    static int checks;static double rate;
    static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static boolean near(double a,double b){return Math.abs(a-b)<0.0001;}
    static Item gloves(Native950FishingOutfitAcceptance.Fixture f){return f.p.getEquipment().getItem(Equipment.SLOT_HANDS);}
    static void level(Native950FishingOutfitAcceptance.Fixture f,int skill,int lv){f.p.getSkills().setXpWithoutRefresh(skill,Skills.getXPForLevel(skill,lv));f.p.getSkills().setLevelWithoutRefresh(skill,lv);}
    static void reset(Native950FishingOutfitAcceptance.Fixture f,int id,int charges){
        f.clear();f.wear();level(f,Skills.FISHING,99);level(f,Skills.STRENGTH,99);f.p.getControlerManager().removeControlerWithoutCheck();
        f.p.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(id,1,charges));Native950FishingTables.restoreFlags(f.p,0);
        Native950FeatureState.put(f.p,Native950GatheringDwarvenTools.TAG,null);Native950FishingOutfit.select(f.p,false);
        Native950ArchaeologyState.storeRelics(f.p,new Native950ArchaeologyState.Relics());f.give(311,1);f.run(2);
    }
    static void catchOne(Native950FishingOutfitAcceptance.Fixture f,NPC npc,boolean extractor){
        int before=extractor?f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(34520)).getCharges():f.p.getFishCaught();
        check(Native950Fishing.start(f.p,npc,3),"Native harpoon starts");
        for(int t=0;t<2000;t++){
            f.run(1);int now=extractor?f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(34520)).getCharges():f.p.getFishCaught();
            if(now!=before)break;
        }
        f.p.getActionManager().forceStop();int after=extractor?f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(34520)).getCharges():f.p.getFishCaught();
        check(after==before+(extractor?-1:1),"Exactly one catch commits");
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();save();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Fishing gloves checks: native menus/level gates, matching catches, outfit/necklace/extractor XP, urn exclusion, side XP, full lifecycle and save/relog");
    }
    static void run()throws Exception{
        Native950FishingGloves.verify();
        try(Native950FishingOutfitAcceptance.Fixture f=new Native950FishingOutfitAcceptance.Fixture()){
            NPC shark=NPC.createNative950(313,f.p.transform(0,1,0),1),sword=NPC.createNative950(312,f.p.transform(0,-1,0),1);
            World.addNative950Npc(shark);World.updateEntityRegion(shark);World.addNative950Npc(sword);World.updateEntityRegion(sword);
            try{
                double xp=f.p.getSkills().getXp(Skills.FISHING);f.p.getSkills().addXp(Skills.FISHING,100);rate=(f.p.getSkills().getXp(Skills.FISHING)-xp)/100;
                for(int id:new int[]{12860,12861}){
                    f.clear();f.wear();f.give(id,1);f.run(2);long rejected=f.input.snapshot().rejectedActions;f.messages.clear();
                    f.button(89,1473,5,0,id);check(f.input.snapshot().rejectedActions==rejected&&f.messages.stream().anyMatch(m->m.contains("1000 charges remaining")),"Encrypted inventory Inspect "+id);
                    level(f,Skills.FISHING,id==12860?64:89);f.p.getSkills().setLevelWithoutRefresh(Skills.FISHING,99);
                    f.button(122,1473,5,0,id);check(gloves(f)==null,"Boost cannot bypass base wear level "+id);
                    level(f,Skills.FISHING,id==12860?65:90);f.run(2);f.button(122,1473,5,0,id);check(gloves(f)!=null&&gloves(f).getId()==id,"Encrypted Wear at base level "+id);f.run(2);
                    f.messages.clear();rejected=f.input.snapshot().rejectedActions;f.button(122,1462,31,Equipment.SLOT_HANDS,id);
                    check(f.input.snapshot().rejectedActions==rejected&&f.messages.stream().anyMatch(m->m.contains("1000 charges remaining")),"Encrypted worn Inspect "+id);
                }
                reset(f,12861,0);f.give(20346,1);xp=f.p.getSkills().getXp(Skills.FISHING);catchOne(f,shark,false);
                check(near(f.p.getSkills().getXp(Skills.FISHING)-xp,210*rate)&&Native950FishingGloves.remaining(gloves(f))==999,"Shark gives 110+100 XP and spends exactly one");
                check(f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(20347)).getCharges()==1100,"Glove bonus does not fill urn");
                reset(f,12861,5);f.p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(21526));
                for(int id:new int[]{24427,24428,24429,24430})f.p.getEquipment().getItems().set(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getEquipSlot(),new Item(id));
                xp=f.p.getSkills().getXp(Skills.FISHING);catchOne(f,shark,false);
                check(near(f.p.getSkills().getXp(Skills.FISHING)-xp,(115.5+100)*1.05*rate),"Glove bonus stacks with necklace base and full Fishing outfit");
                reset(f,12861,3);f.p.getInventory().items.set(1,new Item(34520,1,5));xp=f.p.getSkills().getXp(Skills.FISHING);catchOne(f,shark,true);
                check(near(f.p.getSkills().getXp(Skills.FISHING)-xp,420*rate)&&Native950FishingGloves.remaining(gloves(f))==2,"Extractor XP doubles glove bonus and consumes one glove use");
                reset(f,12861,3);Native950FeatureState.put(f.p,196,new byte[]{1,4});f.p.getInventory().items.set(1,new Item(34520,1,5));xp=f.p.getSkills().getXp(Skills.FISHING);catchOne(f,shark,true);
                check(near(f.p.getSkills().getXp(Skills.FISHING),xp)&&Native950FishingGloves.remaining(gloves(f))==3,"Extractor resource-only mode awards no glove XP and does not spend it");
                reset(f,12861,1);f.give(12861,1);Native950FishingTables.restoreFlags(f.p,6);double strength=f.p.getSkills().getXp(Skills.STRENGTH);xp=f.p.getSkills().getXp(Skills.FISHING);catchOne(f,shark,false);
                check(gloves(f)==null&&f.p.getInventory().getAmountOf(12861)==1&&near(f.p.getSkills().getXp(Skills.FISHING)-xp,210*rate),"Last charge gives full bonus and destroys only worn pair");
                check(near(f.p.getSkills().getXp(Skills.STRENGTH)-strength,11*rate),"Barehanded Strength XP remains unchanged");
                reset(f,12860,3);xp=f.p.getSkills().getXp(Skills.FISHING);
                for(int t=0;t<12&&f.p.getInventory().getAmountOf(371)==0;t++)catchOne(f,sword,false);
                int tuna=f.p.getInventory().getAmountOf(359),swords=f.p.getInventory().getAmountOf(371);
                check(swords==1&&Native950FishingGloves.remaining(gloves(f))==2,"Mixed tuna/swordfish spot only spends for swordfish");
                check(near(f.p.getSkills().getXp(Skills.FISHING)-xp,(200+80*tuna)*rate),"Swordfish gives 100+100, tuna only base XP");
                reset(f,12861,3);for(int id:new int[]{371,19947,34727,37768,317})check(Native950FishingGloves.caught(f.p,id)==0&&Native950FishingGloves.remaining(gloves(f))==3,"Unspecified/nonmatching species excluded "+id);
                for(int invalid:new int[]{-1,1001,Integer.MAX_VALUE}){Item bad=new Item(12861,1,invalid);check(Native950FishingGloves.remaining(bad)<0,"Malformed charge count refused "+invalid);}
                reset(f,12861,3);for(int slot=1;slot<28;slot++)f.p.getInventory().items.set(slot,new Item(1511));check(!Native950Fishing.start(f.p,shark,3)&&Native950FishingGloves.remaining(gloves(f))==3,"Full backpack refusal cannot spend glove");
                reset(f,12861,3);f.p.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean canAddInventoryItem(int id,int amount){return id!=383;}});
                xp=f.p.getSkills().getXp(Skills.FISHING);check(!Native950Fishing.start(f.p,shark,3),"Controller refusal prevents starting a catch");
                check(near(xp,f.p.getSkills().getXp(Skills.FISHING))&&Native950FishingGloves.remaining(gloves(f))==3,"Rejected catch grants no glove bonus or charge use");f.p.getControlerManager().removeControlerWithoutCheck();f.run(2);
            }finally{World.removeNative950Npc(shark);World.removeNative950Npc(sword);}
        }
    }
    static void save()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("fish-glove-a",new WorldTile(3217,3258,0));
        try{
            f.level(Skills.FISHING,99);f.player.getEquipment().getItems().set(Equipment.SLOT_HANDS,new Item(12860,1,72));
            check(Native950FishingGloves.caught(f.player,371)==100,"Saved fixture awards a glove bonus");
            Item before=f.player.getEquipment().getItem(Equipment.SLOT_HANDS);java.util.UUID uuid=Native950ItemState.capture(before).instanceId();
            f=f.relog("fish-glove-b");Item after=f.player.getEquipment().getItem(Equipment.SLOT_HANDS);
            check(Native950FishingGloves.remaining(after)==71&&uuid.equals(Native950ItemState.capture(after).instanceId()),"Real character save/restore preserves exact charges and UUID");
            check(Native950EquipmentActions.remove(f.player,Native950Skilling.containers(f.player),Equipment.SLOT_HANDS,12860).accepted,"Used gloves can be removed");
            check(Native950EquipmentActions.equip(f.player,Native950Skilling.containers(f.player),f.slot(12860),12860,2).accepted&&Native950FishingGloves.remaining(f.player.getEquipment().getItem(Equipment.SLOT_HANDS))==71,"Used gloves re-equip without reset");
        }finally{f.close();}
    }
}
