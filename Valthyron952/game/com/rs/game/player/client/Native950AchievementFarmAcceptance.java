package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Ranch purchase transactions and save migration, plus canonical birth and lifetime earnings sources. */
public final class Native950AchievementFarmAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static void migration()throws Exception{
        Native950PofState state=new Native950PofState();state.rootDeeds=0xF80;state.beans=2345;
        byte[] saved=state.encode();Native950PofState copy=Native950PofState.decode(saved);
        check(copy.rootDeeds==0xF80&&copy.beans==2345,"Every unbuilt ranch deed survives v5 encoding");
        byte[] old=Arrays.copyOf(saved,saved.length-2);old[0]=4;
        check(Native950PofState.decode(old).rootDeeds==128,"Old unbuilt deeds are not fabricated");
        state.builtMask=0xF80;saved=state.encode();old=Arrays.copyOf(saved,saved.length-2);old[0]=4;
        check(Native950PofState.decode(old).rootDeeds==0xF80,"Built legacy pens recover their proven deed ownership");
        byte[] invalid=saved.clone();invalid[invalid.length-1]|=1;check(!Native950PofState.validSaved(invalid),"Reserved ranch deed bits refused");
        invalid=saved.clone();invalid[invalid.length-1]=0;check(!Native950PofState.validSaved(invalid),"Mismatched legacy header and deed extension refused");
        check(!Native950PofState.validSaved(Arrays.copyOf(saved,saved.length-1)),"Truncated extension refused");
        Native950PofRetailAcceptance.saveMigration();
    }
    private static void market()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("ranch-tasks",new WorldTile(5199,2374,0));NPC npc=null;
        try{
            Native950PofMarketUiAcceptance.reset(f,0);npc=NPC.createNative950Diagnostic(Native950PofData.PREHISTORIC_POTTERINGTON,f.player.transform(1,0,0));Native950World.getInstance().addAuthoredNpc(npc,null,0);
            Native950PofMarketUiAcceptance.open(f,npc,37029);Native950PofMarketUiAcceptance.request(f,37044,1);
            check(Native950PofMarketUi.view(f.player).pending==null&&!Native950Achievements.complete(f.player,2646),"Unfunded ranch deed purchase cannot award checklist");
            Native950PofMarketUi.close(f.player);Native950PofState state=Native950PofState.of(f.player);state.beans=100000;Native950PofState.save(f.player,state);
            int[] structs={37044,37045,37046,37047,37043,37057,37056,37055,4246,37041};
            // Resolve breeding-pen and Anachronia barn structs by the authored names, independent of table order.
            for(Native950PofMarketUi.Row row:Native950PofMarketUi.rows())if(row.shop==37029){
                if(row.name.equals("Dinosaur breeding pen deed"))structs[4]=row.struct;
                if(row.name.equals("Anachronia storm barn deeds"))structs[9]=row.struct;
            }
            int balance=100000;
            for(int i=0;i<structs.length;i++){
                Native950PofMarketUiAcceptance.open(f,npc,37029);
                Native950PofMarketUi.Row row=Native950PofMarketUi.row(37029,structs[i]);
                Native950PofMarketUiAcceptance.buy(f,structs[i],1);balance-=row.cost;
                state=Native950PofState.of(f.player);check(state.beans==balance,"Exact ranch purchase price "+row.name);
                Native950PofState restored=Native950PofState.decode(Native950FeatureState.stored(f.player).get(70));
                check(restored.rootDeeds==state.rootDeeds&&restored.unlocks==state.unlocks,"Ranch purchase state persists "+row.name);
                Native950Achievements.refresh(f.player);check(Native950Achievements.complete(f.player,2646)==(i==9),"Ranch achievement requires every purchase including both large deeds and barn "+row.name);
                Native950PofMarketUi.close(f.player);f=f.relog("ranch-save");
                check(Native950PofState.of(f.player).rootDeeds==restored.rootDeeds,"Unbuilt deeds survive actual character relog "+row.name);
            }
            Native950Pof.publish(f.player,Native950PofState.of(f.player),true);
            check(f.player.getVarsManager().getBitValue(47446)==1&&Native950Achievements.complete(f.player,2646),"Owned unbuilt barn preserves purchase flag and broken scene");
        }finally{if(npc!=null)npc.finish();f.close();}
    }
    private static void birthsAndBeans()throws Exception{
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
            Native950PofState state=Native950PofState.of(f.player);
            int[] amounts={1000,10000,100000};
            for(int i=0;i<amounts.length;i++){
                int earned=i==0?0:amounts[i-1];state.beans=0;Native950PofState.save(f.player,state);
                state.beans=amounts[i]-earned-1;Native950PofState.save(f.player,state);Native950PofState.save(f.player,state);
                check(!Native950Achievements.complete(f.player,2601+i),"Lifetime beans one short "+amounts[i]);
                state.beans++;Native950PofState.save(f.player,state);check(Native950Achievements.complete(f.player,2601+i),"Exact lifetime bean threshold after spending "+amounts[i]);
            }
            Native950PofBreedingLogUi.catalogue();
            int[] tasks={2591,2592,2593,2594,2595,2596,2597,2598,2599,2600,2631,2632,2633,2634,2635,2636,2637,2638,2639,2640,2641,2642,2643,2644,2645};
            for(int task:tasks)check(!Native950Achievements.complete(f.player,task),"Empty birth log leaves species/aggregate incomplete "+task);
            for(Native950PofBreedingLogUi.Row row:Native950PofBreedingLogUi.ROWS){for(int breed:row.breeds)state.markBred(breed);if(row.shiny)state.markShiny(row.species);}
            Native950PofState.save(f.player,state);Native950FeatureState.capture(f.player).commit(f.player);Native950AchievementSources.publish(f.player);
            for(int task:tasks)check(Native950Achievements.complete(f.player,task),"All saved births reconstruct species/aggregate "+task);
            check(Native950Achievements.complete(f.player,2620),"Royal dragon birth reconstructs Honourary Dragonkin");
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{migration();market();birthsAndBeans();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: farm achievements and ranch deed custody, "+checks+" checks");System.exit(0);
    }
}
