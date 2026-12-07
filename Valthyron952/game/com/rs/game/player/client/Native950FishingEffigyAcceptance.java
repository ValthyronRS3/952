package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real Fishing and Fury duplicate awards must respect effigy priority at the final award. */
public final class Native950FishingEffigyAcceptance {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950FishingOutfitAcceptance.Fixture f=new Native950FishingOutfitAcceptance.Fixture()){ordinary(f);fury(f);}return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Fishing effigy checks: final ordinary and Fury awards, next catch, empty and unrelated effigies");
    }
    private static void reset(Native950FishingOutfitAcceptance.Fixture f){
        f.clear();f.wear();f.p.getBank().bankTabs=new Item[][]{new Item[0]};
        Native950FishingOutfit.select(f.p,false);Native950ArchaeologyState.storeRelics(f.p,new Native950ArchaeologyState.Relics());
        Native950GameSettings.set(f.p,41748,0);
    }
    private static void charged(Native950FishingOutfitAcceptance.Fixture f,int id){
        f.give(id,1);f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(id)).setCharges(599990);
    }
    private static int amount(Native950FishingOutfitAcceptance.Fixture f,int id){return f.p.getInventory().getAmountOf(id);}
    private static void catchOne(Native950FishingOutfitAcceptance.Fixture f){
        int before=f.p.getFishCaught();check(Native950Fishing.start(f.p,f.npc,1),"Native net fishing starts");
        for(int t=0;t<240&&f.p.getFishCaught()==before;t++)f.run(1);
        f.p.getActionManager().forceStop();check(f.p.getFishCaught()==before+1,"Exactly one ordinary fish is caught");
    }
    private static void ordinary(Native950FishingOutfitAcceptance.Fixture f){
        for(int id:new int[]{50509,50512}){
            reset(f);f.give(303,1);f.give(20346,1);charged(f,id);double xp=f.p.getSkills().getXp(Skills.FISHING);
            catchOne(f);check(amount(f,id+1)==1&&amount(f,id)==0,"Final catch completes effigy "+id);
            check(amount(f,20346)==1&&amount(f,20347)==0&&f.p.getSkills().getXp(Skills.FISHING)>xp,"Final effigy catch leaves urn untouched "+id);
            catchOne(f);check(amount(f,20346)==0&&amount(f,20347)==1&&f.p.getInventory().getItem(f.p.getInventory().items.lookupSlot(20347)).getCharges()>0,"Next catch starts urn after effigy full "+id);
        }
    }
    private static void fury(Native950FishingOutfitAcceptance.Fixture f){
        Native950FishingTables.Catch fish=Native950FishingTables.fish("SHRIMPS");
        reset(f);f.wear(34215,34216,34217,34218,34219);f.give(20346,1);charged(f,50509);
        check(Native950Fishing.awardFuryCatch(f.p,fish,0),"Fury catch accepted");
        check(amount(f,50510)==1&&amount(f,20346)==1&&amount(f,20347)==0,"Fury final effigy award cannot fill urn");
        check(Native950Fishing.awardFuryCatch(f.p,fish,0)&&amount(f,20347)==1,"Subsequent Fury catch fills urn");
        reset(f);f.wear(34215,34216,34217,34218,34219);f.give(20346,1);f.give(50508,1);
        check(Native950Fishing.awardFuryCatch(f.p,fish,0)&&amount(f,50509)==1&&amount(f,20347)==0,"Empty compatible effigy activates before urn");
        reset(f);f.wear(34215,34216,34217,34218,34219);f.give(20346,1);f.give(50514,1);
        check(Native950Fishing.awardFuryCatch(f.p,fish,0)&&amount(f,20347)==1&&amount(f,50514)==1,"Unrelated erratic effigy does not block Fishing urn");
    }
}
