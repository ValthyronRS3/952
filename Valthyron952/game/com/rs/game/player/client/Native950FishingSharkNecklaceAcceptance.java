package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.content.Pots;
import com.rs.game.player.content.jujupotions.JujuPotionManager;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;

/** Real Fishing catches: necklace base XP and juju species selected before delivery. */
public final class Native950FishingSharkNecklaceAcceptance {
    private static int checks;
    private static double rate;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    private static boolean near(double a,double b){return Math.abs(a-b)<0.0001;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" shark necklace/juju checks: eligible species, multiplicative base XP, item XP, base urn fill, primary and Fury species, porter and consumed outputs");
    }
    private static int amount(Native950FishingOutfitAcceptance.Fixture f,int id){return f.p.getInventory().getAmountOf(id);}
    private static void reset(Native950FishingOutfitAcceptance.Fixture f){
        f.clear();f.wear();f.p.getBank().bankTabs=new Item[][]{new Item[0]};
        Native950FeatureState.put(f.p,Native950DivinationPorter.TAG,null);Native950FeatureState.put(f.p,Native950SkillingOutfitHistory.TAG,null);
        Native950FishingOutfit.select(f.p,false);Native950ArchaeologyState.storeRelics(f.p,new Native950ArchaeologyState.Relics());
        f.p.jujuPotions=new JujuPotionManager();f.p.jujuPotions.setPlayer(f.p);Native950GameSettings.set(f.p,41748,0);
    }
    private static void juju(Native950FishingOutfitAcceptance.Fixture f){f.p.jujuPotions.addActive(Pots.Effects.FISHING_JUJU,0,6);}
    private static void catchOne(Native950FishingOutfitAcceptance.Fixture f,NPC npc){
        int before=f.p.getFishCaught();check(Native950Fishing.start(f.p,npc,3),"Native harpoon Fishing starts");
        for(int t=0;t<1200&&f.p.getFishCaught()==before;t++)f.run(1);
        f.p.getActionManager().forceStop();check(f.p.getFishCaught()==before+1,"One ordinary shark catch commits");
    }
    private static void run()throws Exception{
        DoubleSupplier prior=Native950HerbloreJuju.rolls;
        try(Native950FishingOutfitAcceptance.Fixture f=new Native950FishingOutfitAcceptance.Fixture()){
            NPC npc=NPC.createNative950(313,f.p.transform(0,1,0),1);World.addNative950Npc(npc);World.updateEntityRegion(npc);
            try{
                double xp=f.p.getSkills().getXp(Skills.FISHING);f.p.getSkills().addXp(Skills.FISHING,100);rate=(f.p.getSkills().getXp(Skills.FISHING)-xp)/100;
                reset(f);f.give(21526,1);check(near(Native950FishingBoosts.baseExperience(f.p,383,110),110),"Backpack necklace gives no boost");
                f.wear(21526);for(int fish:new int[]{383,19947,34727,37768})check(near(Native950FishingBoosts.baseExperience(f.p,fish,100),105),"Eligible shark family "+fish);
                for(int fish:new int[]{317,15270,377,40291})check(near(Native950FishingBoosts.baseExperience(f.p,fish,100),100),"Unrelated fish excluded "+fish);
                reset(f);f.wear(21526,24427,24428,24429,24430);f.give(311,1);f.give(20346,1);f.give(383,1);juju(f);Native950HerbloreJuju.rolls=()->0;
                xp=f.p.getSkills().getXp(Skills.FISHING);catchOne(f,npc);
                check(amount(f,383)==1&&amount(f,19947)==1,"Juju delivers the newly caught baron and retains an older raw shark");
                check(near(f.p.getSkills().getXp(Skills.FISHING)-xp,110*1.05*1.05*rate),"Necklace base boost multiplies the full Fishing outfit boost");
                check(f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(20347)).getCharges()==1155,"Urn sees modified base XP only");
                reset(f);f.wear(21526);Native950FeatureState.put(f.p,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
                Item rod=Native950InventionPerksAcceptance.augmented(42276,0);f.p.getEquipment().getItems().set(3,rod);f.give(311,1);
                xp=f.p.getSkills().getXp(Skills.FISHING);catchOne(f,npc);
                check(near(f.p.getSkills().getXp(Skills.FISHING)-xp,115.5*rate)&&near(rod.getInventionData().getXp(),Native950InventionExperience.skillXp(Skills.FISHING,115.5,0)),"Necklace increases actual augmented tool item XP");
                reset(f);f.wear(21526,34215,34216,34217,34218,34219);juju(f);f.give(383,1);
                check(Native950Fishing.awardFuryCatch(f.p,Native950FishingTables.fish("SHARK"),0)&&amount(f,383)==1&&amount(f,19947)==1,"Fury duplicate also selects baron before delivery");
                Native950FishingOutfit.select(f.p,true);int held=amount(f,383);xp=f.p.getSkills().getXp(Skills.FISHING);
                check(Native950FishingOutfit.consumes(f.p,19947)&&Native950Fishing.awardFuryCatch(f.p,Native950FishingTables.fish("SHARK"),0),"Consumed baron shark is supported");
                check(amount(f,383)==held&&amount(f,19947)==1&&near(f.p.getSkills().getXp(Skills.FISHING)-xp,115.5*rate),"Consumed Fury baron leaves older fish and grants necklace XP");
                reset(f);f.give(311,1);f.give(383,1);juju(f);f.p.getEquipment().getItems().set(17,new Item(29275));Native950DivinationPorter.tick(f.p);int before=Native950DivinationPorter.charges(f.p);
                catchOne(f,npc);check(amount(f,383)==1&&amount(f,19947)==0&&f.p.getBank().getItem(19947)!=null&&f.p.getBank().getItem(383)==null&&Native950DivinationPorter.charges(f.p)==before-1,"Porter banks the newly caught baron without replacing an older raw shark");
                f.run(2);
            }finally{World.removeNative950Npc(npc);}
        }finally{Native950HerbloreJuju.rolls=prior;}
    }
}
