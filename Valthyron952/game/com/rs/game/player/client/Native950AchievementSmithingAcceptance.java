package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementSmithingAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
    private static WorldObject station(int kind){
        for(WorldObject o:World.getRegion(new WorldTile(3049,3340,0).getRegionId(),true).getAllObjects())if(Native950Smithing.stationKind(o)==kind)return o;
        throw new AssertionError("Missing actual Workshop station "+kind);
    }
    private static void begin(Native950QuestTestFixture f,WorldObject anvil,int product){
        f.clearInventory();f.approach(anvil);f.give(2347,1);
        Native950Production.Recipe r=Native950Smithing.recipeFor(product);
        for(Item item:r.consumed())f.give(item.getId(),item.getAmount());
        check(Native950Smithing.startStation(f.player,anvil,r,1),"Actual smithing project starts "+product);
    }
    private static void work(Native950QuestTestFixture f,boolean reheat)throws Exception{
        for(int tick=0;Native950SmithingProject.of(f.player)!=null&&tick<3000;tick++){
            Native950SmithingProject p=Native950SmithingProject.of(f.player);
            if(reheat&&p.heat*10<p.unbonusedCap(f.player)*8){
                f.player.getActionManager().forceStop();WorldObject forge=null;
                for(WorldObject o:World.getRegion(new WorldTile(3049,3340,0).getRegionId(),true).getAllObjects())if(Native950Smithing.forgeKind(o)==187){forge=o;break;}
                check(forge!=null,"Actual Workshop forge exists");f.approach(forge);
                check(f.player.getActionManager().setAction(new Native950SmithingReheat(forge,187)),"Actual reheat action begins");
                for(int t=0;t<35&&f.player.getActionManager().hasSkillWorking();t++)f.run(1);
                check(Native950SmithingProject.of(f.player).heat==Native950SmithingProject.of(f.player).maximumHeat,"Native forge restores heat");
                WorldObject anvil=station(187);f.approach(anvil);check(Native950Smithing.resumeProject(f.player,anvil),"Resume after actual forge reheat");
            }f.run(1);
        }
        check(Native950SmithingProject.of(f.player)==null,"Project completes and unfinished item consumed");
    }
    private static void heat()throws Exception{
        int product=-1;for(Native950SmithingAssets.Row row:Native950SmithingAssets.rows())if(row.level==60&&!row.burial&&!row.masterwork&&row.upgrade==0&&row.progress>=800){product=row.id;break;}
        check(product>0,"Real level-60 smithing recipe");
        for(int mode=0;mode<4;mode++){
            Native950QuestTestFixture f=new Native950QuestTestFixture("heat-check",new WorldTile(3040,3340,0));
            try{
                f.level(Skills.SMITHING,110);f.level(Skills.FIREMAKING,110);WorldObject anvil=station(187);begin(f,anvil,product);
                if(mode==1){Native950SmithingProject p=Native950SmithingProject.of(f.player);p.heat=1;p.save(f.player);f.run(3);}
                if(mode==2){Native950SmithingProject p=Native950SmithingProject.of(f.player);p.progress=10;p.save(f.player);}
                if(mode==1||mode==3){f.run(3);f.player.getActionManager().forceStop();f=f.relog("heat-save");f.approach(anvil);check(Native950Smithing.resumeProject(f.player,anvil),"Saved unfinished project resumes");}
                work(f,true);check(done(f,2869)==(mode==0||mode==3),"Only proven continuously high heat awards, mode "+mode);
                check(f.amount(product)==1,"Actual finished item delivered");
            }finally{f.close();}
        }
    }
    private static void burial()throws Exception{
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("burial-check",new WorldTile(3055,3340,0))){
            f.level(Skills.SMITHING,110);f.level(Skills.FIREMAKING,110);WorldObject anvil=station(188);
            begin(f,anvil,44853);work(f,false);check(!done(f,2874),"Individual burial item cannot award full set");
            begin(f,anvil,45435);check(!done(f,2874),"Beginning full set does not award");work(f,false);
            check(done(f,2874)&&f.amount(45435)==0,"Completed actual burial set donates output and awards");
            Native950FeatureState.capture(f.player).commit(f.player);check(done(f,2874),"Burial completion survives restore");
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{Native950Smithing.verifyCacheBindings();heat();burial();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: smithing achievements, "+checks+" full-project, persistent-heat and burial checks");System.exit(0);
    }
}
