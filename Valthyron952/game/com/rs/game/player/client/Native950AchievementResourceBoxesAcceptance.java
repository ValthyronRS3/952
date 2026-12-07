package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementResourceBoxesAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    private static void seed(Player p,int id,int count,int amount){
        TreeMap<Integer,Integer> state=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));
        for(int i=0;i<count;i++)state.put(id<<16|i,amount);Native950FeatureState.put(p,301,Native950AchievementEvents.encode(state));
    }
    private static void mining()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.MINING,110);f.level(Skills.STRENGTH,110);Native950Toolbelt.state(f.player).clear();f.give(57195,1);seed(f.player,3517,10,99);
            Native950MiningData.OreBoxTier box=Native950MiningData.box(57172);
            if(box==null)for(Native950MiningData.OreBoxTier b:Native950MiningData.boxes())if(b.tier==10)box=b;
            check(box!=null,"Primal ore box binding exists");int copper=Native950OreBox.capacity(f.player,box,Native950MiningData.boxItem(436));
            for(int i=0;i<10;i++){
                int ore=57175+2*i;WorldObject rock=f.station(130767+3*i);f.run(2);
                check(Native950MiningData.rock(rock.getDefinitions().name).outputItem==ore,"Exact primal rock/output binding "+i);
                f.object(rock,1);for(int t=0;t<500&&f.amount(ore)==0;t++)f.run(1);f.input.walking();
                check(f.amount(ore)>0,"Actual encrypted mine delivers primal ore "+ore+" pick="+(Native950Mining.bestPickaxe(f.player)==null?null:Native950Mining.bestPickaxe(f.player).itemId)+" action="+f.player.getActionManager().getAction()+" tile="+f.player+" level="+f.player.getSkills().getLevel(Skills.MINING));
                check(done(f.player,3517)==(i==9),"All ten primal types required "+i);f.clear();f.give(57195,1);
            }
            check(Native950OreBox.capacity(f.player,box,Native950MiningData.boxItem(436))==copper+10,"Primal achievement grants +10 to ordinary ore");
            for(int id:new int[]{442,444,59207})check(Native950OreBox.capacity(f.player,box,Native950MiningData.boxItem(id))==100,"Precious fixed-capacity ore excluded "+id);
            check(Native950OreBox.capacity(f.player,box,Native950MiningData.boxItem(57174))==Integer.MAX_VALUE,"Stone spirit capacity unchanged");
            Native950FeatureState.capture(f.player).commit(f.player);check(done(f.player,3517),"Primal counts survive feature codec projection");
        }
    }
    private static void wood()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            f.level(Skills.WOODCUTTING,110);f.level(Skills.FIREMAKING,110);Native950Toolbelt.state(f.player).remove(1351);f.give(58081,1);
            Native950WoodcuttingTables.Box box=Native950WoodcuttingTables.box(58253);int base=Native950WoodcuttingBox.capacity(f.player,box,1511);
            for(int i=1;i<10;i++)Native950AchievementEvents.woodcut(f.player,Native950AchievementResourceBoxes.LOGS[i],100);
            Native950AchievementEvents.woodcut(f.player,1511,99);
            check(!done(f.player,3616)&&Native950WoodcuttingBox.capacity(f.player,box,1511)==base,"Nine complete types plus99 gives no reward");
            Native950AchievementEvents.woodcut(f.player,1511,0);check(!done(f.player,3616),"Zero yield awards nothing");
            WorldObject tree=f.station(1276);f.object(tree,1);for(int t=0;t<200&&f.amount(1511)==0;t++)f.run(1);f.input.walking();
            check(f.amount(1511)>0&&done(f.player,3616),"Actual native chop earns final hundredth regular log");
            check(Native950WoodcuttingBox.capacity(f.player,box,1511)==base+20,"First wood achievement grants20 capacity");
            check(Native950WoodcuttingBox.capacity(f.player,box,58250)==base+20,"Core eternal logs share ordinary box bonus");
            check(Native950WoodcuttingBox.capacity(f.player,box,29558)==base,"Crystal geodes are not logs");
            Native950AchievementEvents.woodcut(f.player,58250,99);check(!done(f.player,3617),"99 eternal logs is not100");
        }
        Native950QuestTestFixture f=new Native950QuestTestFixture("box-eternal",new WorldTile(2324,3582,0));
        try{
            WorldObject tree=Native950WoodcuttingMasterworkAcceptance.tree();Native950WoodcuttingMasterworkAcceptance.reset(f,tree);
            seed(f.player,3616,10,100);seed(f.player,3617,1,99);f.give(58081,1);
            f.objectClick(tree,1,tree.getId());for(int t=0;t<300&&!done(f.player,3617);t++)f.run(1);f.input.walking();
            check(done(f.player,3617)&&f.amount(58250)>0,"Actual eternal chop crosses100");
            f=f.relog("box-saved");check(done(f.player,3616)&&done(f.player,3617),"Both wood achievements survive real relog");
            Native950WoodcuttingTables.Box box=Native950WoodcuttingTables.box(58253);
            for(int log:Native950AchievementResourceBoxes.LOGS)check(Native950WoodcuttingBox.capacity(f.player,box,log)==310,"Both awards grant total30 capacity "+log);
            check(Native950WoodcuttingBox.capacity(f.player,box,58250)==310,"Eternal capacity310");
            check(Native950WoodcuttingBox.capacity(f.player,box,58255)==Integer.MAX_VALUE,"Wood spirits remain unbounded");
            check(Native950WoodcuttingBox.capacity(f.player,box,2862)==280,"Non-core logs receive no achievement bonus");
        }finally{f.close();}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{mining();wood();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: Three resource-box achievements, "+checks+" actual gathering, capacity and save checks");System.exit(0);
    }
}
