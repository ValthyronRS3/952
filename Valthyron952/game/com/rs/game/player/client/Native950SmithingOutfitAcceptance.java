package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/** Actual furnace/anvil actions verify equipment inheritance and the precise extra-bar scope. */
public final class Native950SmithingOutfitAcceptance {
    private static int checks;
    private static double rate;
    private static void check(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
    private static boolean near(double a,double b){return Math.abs(a-b)<0.0001;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Smithing equipment checks: gloves ownership, companion pieces, saved inheritance, precious bar rolls, alloy exclusion, real furnace XP and primal hammer strike");
    }
    private static void reset(Native950ProductionUiAcceptance.Fixture f){
        for(int slot=0;slot<15;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.clear();f.player.getBank().bankTabs=new Item[][]{new Item[0]};f.level(Skills.SMITHING,110);
        Native950FeatureState.put(f.player,Native950SkillingOutfitHistory.TAG,null);
        Native950FeatureState.put(f.player,Native950MetalBank.TAG,null);
    }
    private static void wear(Native950ProductionUiAcceptance.Fixture f,int slot,int id){f.player.getEquipment().getItems().set(slot,new Item(id));}
    private static Native950Production.Recipe smelt(int id){for(Native950Production.Recipe r:Native950Smelting.recipes())if(r.produced()[0].getId()==id)return r;throw new AssertionError("No bar "+id);}
    private static void run()throws Exception{
        Random before=Native950SmithingBoosts.random;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            f.level(Skills.SMITHING,110);double xp=f.xp(Skills.SMITHING);f.player.getSkills().addXp(Skills.SMITHING,100);rate=(f.xp(Skills.SMITHING)-xp)/100;
            inheritance(f);precious(f);primal(f);
        }finally{Native950SmithingBoosts.random=before;}
    }
    private static void inheritance(Native950ProductionUiAcceptance.Fixture f)throws Exception{
        reset(f);wear(f,Equipment.SLOT_HANDS,776);
        check(Native950SmithingBoosts.outfitPercent(f.player)==0,"Unowned blacksmith gloves cannot be inherited");
        f.give(25199,1);check(Native950SmithingBoosts.outfitPercent(f.player)==0,"Owned gloves alone cannot give gauntlets XP");
        wear(f,Equipment.SLOT_HAT,25195);check(Native950SmithingBoosts.outfitPercent(f.player)==2,"Gauntlets inherit owned gloves with another piece");
        f.player.getInventory().items.set(f.slot(25199),null);check(Native950SmithingBoosts.outfitPercent(f.player)==1,"Unworn lost gloves do not synthesize entitlement");
        f.player.getBank().bankTabs=new Item[][]{{new Item(25199)}};check(Native950SmithingBoosts.outfitPercent(f.player)==2,"Banked gloves are owned");
        f.player.getBank().bankTabs=new Item[][]{new Item[0]};wear(f,Equipment.SLOT_HANDS,25199);f.player.getEquipment().refresh(Equipment.SLOT_HANDS);
        wear(f,Equipment.SLOT_HANDS,776);wear(f,Equipment.SLOT_CHEST,25196);wear(f,Equipment.SLOT_LEGS,25197);wear(f,Equipment.SLOT_FEET,25198);
        check(Native950SmithingBoosts.outfitPercent(f.player)==6,"Actual worn gloves history supplies full set after storage");
        byte[] history=Native950FeatureState.stored(f.player).get(180);ByteArrayOutputStream out=new ByteArrayOutputStream();
        Native950FeatureState.stored(f.player).encode(new DataOutputStream(out));Native950FeatureState saved=Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(out.toByteArray())));
        check(Arrays.equals(history,saved.get(180)),"Appended Blacksmith role survives actual feature envelope");
        Native950FeatureState.put(f.player,180,saved.get(180));check(Native950SkillingOutfitHistory.wasOwned(f.player,25199),"Saved gloves role resumes inherited entitlement");
        byte[] legacy=Native950SkillingOutfitHistory.encode((1L<<41)|1L,4);check(Native950SkillingOutfitHistory.validSaved(legacy)&&Native950SkillingOutfitHistory.mask(legacy)==((1L<<41)|1L),"Existing low role positions remain stable");
        byte[] invalid=history.clone();invalid[1]=(byte)128;Native950FeatureState.put(f.player,180,invalid);
        check(Native950SmithingBoosts.outfitPercent(f.player)==4&&Arrays.equals(invalid,Native950FeatureState.stored(f.player).get(180)),"Invalid history preserves bytes and refuses inherited glove bonus");
        reset(f);wear(f,Equipment.SLOT_CHEST,19757);f.player.getEquipment().refresh(Equipment.SLOT_CHEST);wear(f,Equipment.SLOT_CHEST,25196);
        check(Native950SmithingBoosts.varrockTier(f.player)==4&&Native950SmithingBoosts.varrockChance(f.player,44844)==10,"Blacksmith top retains the recorded highest Varrock armour bonus");
    }
    private static void precious(Native950ProductionUiAcceptance.Fixture f){
        for(int id:new int[]{2355,2357,59210}){
            reset(f);WorldObject furnace=f.station(113261);Native950Production.Recipe recipe=smelt(id);
            check(Native950SmithingBoosts.doubleBarChance(f.player,id)==0,"Precious bar has no natural milestone "+id);
            wear(f,Equipment.SLOT_HAT,32280);check(Native950SmithingBoosts.doubleBarChance(f.player,id)==10,"Modified helmet grants exactly one percent "+id);
            for(Item input:recipe.consumed())f.give(input.getId(),input.getAmount());
            Native950SmithingBoosts.random=new Fixed(9);double xp=f.xp(Skills.SMITHING);
            check(Native950Smelting.start(f.player,furnace,recipe,1),"Actual precious furnace action starts "+id);f.run(15);
            check(f.amount(id)==1&&Native950MetalBank.amount(f.player,id)==1,"One normal and one banked bonus bar "+id);
            check(near(f.xp(Skills.SMITHING)-xp,recipe.xp*1.01*rate),"Bonus bar gives no extra XP "+id);
            Native950SmithingBoosts.random=new Fixed(10);check(Native950SmithingBoosts.doubleBars(f.player,id,1)==0&&Native950MetalBank.amount(f.player,id)==1,"Exact one-percent boundary misses "+id);
        }
        for(int id:new int[]{45984,45986,45988,45991,57444,2,442})check(Native950SmithingBoosts.doubleBarChance(f.player,id)==0,"Masterwork/cannonball/ore cannot gain helmet bonus "+id);
        reset(f);WorldObject furnace=f.station(113261);wear(f,Equipment.SLOT_HAT,25195);wear(f,Equipment.SLOT_HANDS,776);f.player.getBank().bankTabs=new Item[][]{{new Item(25199)}};
        Native950Production.Recipe recipe=smelt(2355);for(Item input:recipe.consumed())f.give(input.getId(),input.getAmount());double xp=f.xp(Skills.SMITHING);Native950SmithingBoosts.random=new Fixed(999);
        check(Native950Smelting.start(f.player,furnace,recipe,1),"Inherited gauntlet furnace starts");f.run(15);
        check(f.amount(2355)==0&&Native950MetalBank.amount(f.player,2355)==1&&near(f.xp(Skills.SMITHING)-xp,recipe.xp*1.02*rate),"Actual smelt inherits two-percent XP and gauntlet auto deposit");
    }
    private static void primal(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(32640,1);check(Native950SmithingBoosts.doubleProgressChance(f.player,57435)==10,"Primal is a core bar for crystal hammer");
        check(Native950SmithingBoosts.doubleProgressChance(f.player,59210)==0,"Crafting bars stay outside hammer progress scope");
        WorldObject anvil=f.station(113262);Native950Production.Recipe boots=Native950Smithing.recipeFor(57203);f.give(57435,1);Native950SmithingBoosts.random=new Fixed(0);
        check(Native950Smithing.startStation(f.player,anvil,boots,1),"Actual primal project begins");f.run(2);
        Native950SmithingProject project=Native950SmithingProject.of(f.player);
        check(project!=null&&project.progress()==44&&Native950SmithingHammer.active(f.player).getCharges()==299900,"Actual primal strike doubles22to44 and spends one hammer charge");
        f.player.getActionManager().forceStop();
    }
    private static final class Fixed extends Random{private final int value;Fixed(int value){this.value=value;}public int nextInt(int bound){return Math.min(value,bound-1);}}
}
