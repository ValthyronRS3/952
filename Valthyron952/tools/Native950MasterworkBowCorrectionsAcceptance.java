package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Existing bow-component eligibility and finished bow passive; not a complete bow-chain claim. */
public final class Native950MasterworkBowCorrectionsAcceptance {
    static int checks;
    static final int[] COMPONENTS={58121,58125,58122,58126,58128,58142,58143,58144};
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static Native950Production.Recipe recipe(int id){
        for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced()[0].getId()==id)return r;
        throw new AssertionError("Missing existing Crafting row "+id);
    }
    static void supplies(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r){
        f.clear();f.level(Skills.CRAFTING,99);
        for(Item input:r.consumed())f.give(input.getId(),input.getAmount());
        for(int tool:r.tools())f.give(tool,1);
        f.run(2);
    }
    static void make(Native950ProductionUiAcceptance.Fixture f,int expected){
        check(f.menu().isNativeOpen(),"Actual native Make-X is mounted");
        check(f.menu().selectedDisplayId()==expected,"Correct cache-authored product selected "+expected);
        f.choose(0);f.choose(0);f.run(3);
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            Native950Crafting.verifyCacheBindings();Native950RunecraftingWikiPassAssets.verifyAll();
            try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
                for(int id:COMPONENTS){
                    Native950Production.Recipe r=recipe(id);supplies(f,r);
                    ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
                    check(d.getCSOpcode(2641,0)==62&&d.getCSOpcode(2646,0)==321,"Pinned earned gate on "+id);
                    check(r.gated()&&!Native950CraftingWikiPass.unenforced().containsKey(r.label),"Existing gate now enforced "+id);
                    double xp=f.xp(Skills.CRAFTING);
                    check(!Native950Crafting.startInventory(f.player,r,1),"Unearned action refuses "+id);f.run(3);
                    check(f.amount(id)==0&&f.xp(Skills.CRAFTING)==xp,"No refused result or XP "+id);
                    for(Item i:r.consumed())check(f.amount(i.getId())==i.getAmount(),"Refusal retains input "+i.getId());
                }
                Native950Production.Recipe facet=recipe(58121);supplies(f,facet);
                f.button(58120,1);make(f,58121);
                check(f.amount(58120)==1&&f.amount(58121)==0,"Encrypted Facet/Make refuses unearned achievement");
                for(int id:Native950FletchingMasterwork.STEPS)f.give(id,1);
                check(!Native950FletchingMasterwork.unlocked(f.player),"Owned products do not grant earned gate");
                Native950FletchQuestAcceptance.earned(f);
                byte[] earned=Native950FeatureState.stored(f.player).get(205);
                for(int id:COMPONENTS){supplies(f,recipe(id));check(recipe(id).refusal(f.player)==null,"Ten real earned actions admit "+id);}
                Native950Production.Recipe glue=recipe(58142);supplies(f,glue);
                f.button(58141,1);check(!f.menu().isNativeOpen(),"Ready sap Craft is direct per transcript");check(f.player.getInterfaceManager().containsInterface(1189),"Native crafted-item result mounted");
                check(f.amount(58142)==1&&f.amount(58141)==0,"Earned sap Craft completes actual glue transaction");
                supplies(f,glue);f.use(glue.consumed()[0].getId(),glue.consumed()[1].getId());
                Native950FeatureState.put(f.player,205,null);make(f,58142);
                check(f.amount(58142)==0&&f.amount(58141)==1,"Gate rechecked between native selection and Make");
                Native950FeatureState.put(f.player,205,new byte[]{2,3,-1});
                check(!Native950Crafting.startInventory(f.player,glue,1)&&f.amount(58141)==1,"Malformed progress fails without material loss");
                Native950FeatureState.put(f.player,205,earned);
                f.clear();
                for(int id:new int[]{58223,58225,58227}){
                    check(Native950RunecraftingMasterwork.mendingWeapon(id),"Finished/new/used/augmented bow admitted "+id);
                    f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(id,1));
                    f.player.setHitpoints(50);Native950RunecraftingMasterwork.mending(f.player,500);
                    check(f.player.getHitpoints()==60,"Actual finished bow heals two percent "+id);
                }
                for(int id:new int[]{58112,58113,58114,1511}){
                    check(!Native950RunecraftingMasterwork.mendingWeapon(id),"Unfinished/unrelated item refused "+id);
                    f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(id,1));
                    f.player.setHitpoints(50);Native950RunecraftingMasterwork.mending(f.player,500);
                    check(f.player.getHitpoints()==50,"No unfinished bow healing "+id);
                }
                for(int id:new int[]{57462,57464,57467,Native950RunecraftingMasterwork.STAFF,Native950RunecraftingMasterwork.STAFF_USED,Native950RunecraftingMasterwork.STAFF_AUGMENTED})
                    check(Native950RunecraftingMasterwork.mendingWeapon(id),"Existing sword/staff admission preserved "+id);
                f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);
            }
            return null;
        }).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" masterwork bow correction checks; earned gates, native Make-X, refusal custody, actual finished passive IDs");
    }
}
