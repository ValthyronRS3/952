package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;

/** Actual ISAAC Wear/Remove, Make-X and course object routes with deterministic failure assertions. */
public final class Native950SkillcapePerksAcceptance {
    private static int checks,inputs;
    public static void main(String[] a)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode=a.length>1?a[1]:"all";Native950World.getInstance().execute(()->{Native950SkillcapePerks.verifyCacheBindings();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){if(!mode.equals("agility"))cooking(f);if(!mode.equals("cooking"))agility(f);negatives(f);}return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS Skillcape perks: "+checks+" checks; "+inputs+" encrypted inputs;64 current variants (Cooking/Agility/Fletching/Divination/Thieving/Firemaking/Farming/Crafting)/3 excluded lookalikes/68 pins; equipped Cooking/Agility, real Make-X/course actions and ownership negatives.");
        System.out.println("LIMIT: No customizer, Boost, other perk families, perk storage/rack or purchase/master acquisition changes; no live rendering performed.");
    }
    private static void cooking(Native950ProductionUiAcceptance.Fixture f){
        f.level(Skills.COOKING,120);f.player.getSkills().setLevelWithoutRefresh(Skills.COOKING,99);WorldObject range=f.station(9682);Native950Cooking.Journey chance=new Native950Cooking.Journey(range,383,385,3);
        // Lead with the regression: a hood added by the ordinary cape feature must not remove its perk.
        wear(f,34284);require(Native950CookingTable.cape(f.player),"Hooded Cooking cape lost no-burn perk after encrypted Wear");remove(f);
        for(Native950SkillcapePerks.Entry e:Native950SkillcapePerks.entries())if(e.skill==Skills.COOKING){
            f.clear();wear(f,e.item);require(Native950CookingTable.cape(f.player)&&!Native950SkillcapePerks.agility(f.player),"Wrong Cooking family ownership "+e.item);require(chance.burnChance(f.player)==0,"Current cook Journey still burns with "+e.item);
            f.give(383,3);f.run(2);double before=f.xp(Skills.COOKING);inputs++;f.useObject(383,f.slot(383),(1473<<16)|5,range);f.run(3);require(f.menu().isOpen(),"Encrypted raw fish Use did not open production");
            f.nativeQuantityStep=false;inputs++;f.choose(0);inputs+=f.menu().isNativeOpen()?2:1;f.choose(1);f.run(22);
            require(f.amount(385)==3&&f.amount(387)==0&&f.amount(383)==0,"Cape did not prevent burns through real Make-X "+e.item);require(f.xp(Skills.COOKING)>before,"Successful cooking lost XP");
            remove(f);require(!Native950CookingTable.cape(f.player)&&chance.burnChance(f.player)>0,"Backpack/removed cape retained no-burn "+e.item);
        }
    }
    private static void agility(Native950ProductionUiAcceptance.Fixture f){
        Native950AgilityCourses.Obstacle row=Native950AgilityCourses.row(Native950AgilityCourses.WILDERNESS,1);
        require(row!=null&&row.id==64696,"Current Wilderness ropeswing changed");DoubleSupplier prior=Native950AgilityCourses.rolls;Native950AgilityCourses.rolls=()->0.999999;
        try{
            remove(f);f.clear();f.level(Skills.AGILITY,99);f.player.getSkills().setLevelWithoutRefresh(Skills.AGILITY,60);f.give(9771,1);relocate(f,row.entry);cross(f,row,false,"Backpack Agility cape incorrectly prevents failure");
            for(Native950SkillcapePerks.Entry e:Native950SkillcapePerks.entries())if(e.skill==Skills.AGILITY){
                f.clear();f.level(Skills.AGILITY,120);wear(f,e.item);f.player.getSkills().setLevelWithoutRefresh(Skills.AGILITY,60);require(Native950SkillcapePerks.agility(f.player)&&!Native950SkillcapePerks.cooking(f.player),"Wrong Agility family ownership "+e.item);
                relocate(f,row.entry);cross(f,row,true,"Equipped cape failed the actual ropeswing: "+e.item);remove(f);relocate(f,row.entry);cross(f,row,false,"Removed cape retained no-fail: "+e.item);
            }
        }finally{Native950AgilityCourses.rolls=prior;}
    }
    private static void cross(Native950ProductionUiAcceptance.Fixture f,Native950AgilityCourses.Obstacle row,boolean success,String reason){
        World.getRegion(new WorldTile(row.x,row.y,row.plane).getRegionId(),true);WorldObject object=World.getObjectWithType(new WorldTile(row.x,row.y,row.plane),row.type);require(object!=null&&object.getId()==row.id&&object.getRotation()==row.rotation,"Actual obstacle identity drift");
        f.player.setHitpoints(f.player.getMaxHitpoints());int hp=f.player.getHitpoints();double before=f.xp(Skills.AGILITY);inputs++;f.object(object,1);f.run(24);
        WorldTile landing=Native950AgilitySkills15.landing(row);// SKILLS15 agility: Wilderness Agility Course "Players who fail the ropeswing or log balance ... enter the middle or end of the dungeon by falling on spikes" - a failed ropeswing lands in the pit, not on the entry tile
        require((success?row.end:landing!=null?landing:row.entry).matches(f.player),reason);require(success?f.player.getHitpoints()==hp:f.player.getHitpoints()<hp,"Failure damage policy changed");require(success?f.xp(Skills.AGILITY)>before:f.xp(Skills.AGILITY)==before,"Failure XP policy changed");require(!f.player.isLocked()&&!f.player.getActionManager().hasSkillWorking(),"Obstacle did not release ownership");
    }
    private static void negatives(Native950ProductionUiAcceptance.Fixture f){
        remove(f);f.clear();f.level(Skills.COOKING,99);f.level(Skills.AGILITY,99);
        for(int id:new int[]{10648,10658,9773,9803,20767,20769,9747,53805}){f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(id));boolean wanted=id==53805;require(Native950SkillcapePerks.agility(f.player)==wanted&&!Native950SkillcapePerks.cooking(f.player),"Unverified/lookalike/wrong family granted Cooking/Agility "+id);}
        f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);wear(f,34284);Item cape=f.player.getEquipment().getItem(Equipment.SLOT_CAPE);
        cape.setCharges(7);require(!Native950SkillcapePerks.cooking(f.player),"Unsupported metadata granted perk");cape.setCharges(0);cape.setAmount(2);require(!Native950SkillcapePerks.cooking(f.player),"Stacked nonstackable cape granted perk");cape.setAmount(1);
        f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,cape);require(!Native950SkillcapePerks.cooking(f.player),"Wrong equipment slot granted perk");f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,null);f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,cape);
        f.level(Skills.COOKING,98);f.player.getSkills().setLevelWithoutRefresh(Skills.COOKING,100);require(!Native950SkillcapePerks.cooking(f.player),"Boosted level bypassed earned mastery");f.level(Skills.COOKING,99);f.player.getSkills().setLevelWithoutRefresh(Skills.COOKING,80);require(Native950SkillcapePerks.cooking(f.player),"Temporary drain disabled earned cape perk");
        f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(31288));require(!Native950SkillcapePerks.cooking(f.player),"Normal mastery bypassed master cape requirement");f.level(Skills.COOKING,120);f.player.getSkills().setLevelWithoutRefresh(Skills.COOKING,80);require(Native950SkillcapePerks.cooking(f.player),"Earned virtual120 did not satisfy master cape");
        require(!Native950SkillcapePerks.cooking(null)&&!Native950SkillcapePerks.agility(null),"Null player granted perk");remove(f);
    }
    private static void wear(Native950ProductionUiAcceptance.Fixture f,int id){remove(f);f.give(id,1);inputs++;f.button(id,2);f.run(2);require(f.player.getEquipment().getCapeId()==id,"Encrypted Wear did not equip "+id);}
    private static void remove(Native950ProductionUiAcceptance.Fixture f){Item item=f.player.getEquipment().getItem(Equipment.SLOT_CAPE);if(item==null)return;f.input.walking();f.player.unlock();inputs++;f.nativeButton(1462,31,Equipment.SLOT_CAPE,item.getId());f.run(2);require(f.player.getEquipment().getItem(Equipment.SLOT_CAPE)==null,"Encrypted Remove did not release cape");}
    private static void relocate(Native950ProductionUiAcceptance.Fixture f,WorldTile tile){f.input.walking();f.player.unlock();f.player.setNextWorldTile(null);f.player.resetWalkSteps();f.player.setLocation(new WorldTile(tile));World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(3);}
    private static void require(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
}