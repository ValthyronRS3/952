package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;

/** Current Wiki quest-earned camouflage rolls and actual exoskeleton item/skill/XP boundaries. */
public final class Native950ThievingInheritanceAcceptance {
    static int checks;static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950QuestTestFixture f=new Native950QuestTestFixture("camo-inherit",new WorldTile(3217,3258,0))){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Thieving inheritance: "+checks+" checks; quest completion, exact ordered93/95 rolls, mixed master pieces, no consumable double-spend, bracer levels, earned ibis XP and save/login.");System.exit(0);
    }
    static void wear(Native950QuestTestFixture f,int... ids){for(int i=0;i<15;i++)f.player.getEquipment().getItems().set(i,null);for(int id:ids)f.player.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(id).getEquipSlot(),new Item(id));}
    static final class Rolls implements IntUnaryOperator{final int[] values,bounds;int cursor;Rolls(int[] values,int... bounds){this.values=values;this.bounds=bounds;}public int applyAsInt(int bound){check(cursor<values.length,"Unexpected extra dodge roll");check(bound==bounds[cursor],"Dodge random range/order mismatch "+cursor+" "+bound);return values[cursor++];}}
    static String dodge(Native950QuestTestFixture f,Rolls rolls){String source=Native950ThievingBoosts.dodgeStun(f.player,rolls,false);check(rolls.cursor==rolls.values.length,"Missing expected dodge roll");return source;}
    static void run(Native950QuestTestFixture f)throws Exception{
        f.level(Skills.THIEVING,99);f.level(Skills.HUNTER,99);f.player.getBank().bankTabs=new Item[][]{new Item[0]};
        for(int set=0;set<4;set++){
            wear(f,Native950ThievingBoosts.CAMOUFLAGE[set]);Native950QuestProgress.clear(f.player,204);int bound=set==3?93:95,own=set==3?7:5;
            check(Native950ThievingBoosts.pickpocketBonus(f.player)==0,"Uncompleted quest must not grant glove inheritance "+set);
            check(dodge(f,new Rolls(new int[]{own},bound))==null,"Pre-quest camouflage has only its own dodge "+set);
            Native950QuestProgress.set(f.player,204,399,0);check(!Native950ThievingBoosts.inheritsExoskeleton(f.player),"In-progress stage399 must not unlock "+set);
            Native950QuestProgress.set(f.player,204,400,0);check(Native950QuestRegistry.status(f.player,204)==2&&Native950ThievingBoosts.pickpocketBonus(f.player)==5,"Completed quest inherits one success bonus without owning exoskeleton "+set);
            check("exoskeleton".equals(dodge(f,new Rolls(new int[]{9},bound))),"Inherited roll9 succeeds before own roll "+set);
            check(dodge(f,new Rolls(new int[]{10,own},bound,bound))==null,"Both strict upper boundaries fail "+set);
            check("camouflage".equals(dodge(f,new Rolls(new int[]{10,own-1},bound,bound))),"Own dodge still rolls after inherited failure "+set);
            f.player.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(39358));f.give(42615,1);
            check("exoskeleton".equals(dodge(f,new Rolls(new int[]{0},bound)))&&f.player.getEquipment().getItem(Equipment.SLOT_AMULET).getId()==39358&&f.amount(42615)==1,"Inherited avoidance must preserve necklace/shock absorber "+set);
            check("necklace".equals(dodge(f,new Rolls(new int[]{10,own,9},bound,bound,100)))&&f.player.getEquipment().getItem(Equipment.SLOT_AMULET).getCharges()==9&&f.amount(42615)==1,"Necklace rolls after both camouflage effects "+set);
            f.clearInventory();
        }
        for(int base=0;base<3;base++)for(int part=0;part<5;part++){
            int[] mixed=Native950ThievingBoosts.CAMOUFLAGE[base].clone();mixed[part]=Native950ThievingBoosts.CAMOUFLAGE[3][part];wear(f,mixed);
            check(Native950ThievingBoosts.pickpocketBonus(f.player)==5&&"exoskeleton".equals(dodge(f,new Rolls(new int[]{9},95))),"Master replacement inherits base quest effects "+base+":"+part);
        }
        wear(f,37358);check(Native950ThievingBoosts.pickpocketBonus(f.player)==0&&Native950ThievingBoosts.dodgeStun(f.player,b->{throw new AssertionError("Incomplete set rolled");},false)==null,"Head alone grants neither inherited boost");
        wear(f,31820);f.level(Skills.HUNTER,74);check(Native950ThievingBoosts.pickpocketBonus(f.player)==0,"Bracers require Hunter75");f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER,99);check(Native950ThievingBoosts.pickpocketBonus(f.player)==0,"Boosted Hunter cannot satisfy bracer equipment level");
        f.level(Skills.HUNTER,75);f.level(Skills.THIEVING,74);check(Native950ThievingBoosts.pickpocketBonus(f.player)==0,"Bracers require Thieving75");f.level(Skills.THIEVING,75);check(Native950ThievingBoosts.pickpocketBonus(f.player)==5,"Both bracer base75 boundaries");
        wear(f,31814,31816,31818,31820);Native950FeatureState.put(f.player,180,null);check(Native950ThievingBoosts.experiencePercent(f.player)==0,"Exoskeleton does not create unearned ibis XP");
        f.player.getBank().bankTabs=new Item[][]{{new Item(21482),new Item(21480)}};check(Native950ThievingBoosts.experiencePercent(f.player)==2,"Full exoskeleton inherits exactly owned ibis pieces");
        f.player.getBank().bankTabs=new Item[][]{{new Item(21482),new Item(21480),new Item(21481),new Item(21483)}};check(Native950ThievingBoosts.experiencePercent(f.player)==5,"Full exoskeleton inherits all earned ibis XP");
        check("exoskeleton".equals(dodge(f,new Rolls(new int[]{9},100))),"Physical exoskeleton retains first ten-percent roll");
        f.player.getEquipment().getItems().set(Equipment.SLOT_CHEST,null);check(Native950ThievingBoosts.experiencePercent(f.player)==0,"Incomplete exoskeleton cannot inherit full-set ibis effect");
        wear(f,21482,21480,21481,21483);Native950SkillingOutfitHistory.recordWorn(f.player);f.player.getBank().bankTabs=new Item[][]{new Item[0]};wear(f,31814,31816,31818,31820);
        check(Native950ThievingBoosts.experiencePercent(f.player)==5,"Exoskeleton inherits recorded earned outfit in Diango storage");
        wear(f,Native950ThievingBoosts.CAMOUFLAGE[3]);Native950QuestProgress.clear(f.player,204);check(Native950ThievingBoosts.experiencePercent(f.player)==5&&Native950ThievingBoosts.pickpocketBonus(f.player)==0,"Ibis history remains independent from quest inheritance");
        Native950QuestProgress.set(f.player,204,400,0);byte[] history=Native950FeatureState.stored(f.player).get(180);Native950QuestTestFixture restored=f.relog("camo-return");
        try{check(Native950ThievingBoosts.pickpocketBonus(restored.player)==5&&Native950ThievingBoosts.experiencePercent(restored.player)==5&&Arrays.equals(history,Native950FeatureState.stored(restored.player).get(180)),"Real save/login preserves quest and earned outfit inheritance");}finally{restored.close();}
    }
}
