package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/** Encrypted Garden shop and actual planted-herb harvests; levels, later balances and elapsed growth are fixture inputs. */
public final class Native950AchievementGardenAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static boolean done(Native950QuestTestFixture f,int id){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,id);}
    private static Native950FarmingGarden.State state(Native950QuestTestFixture f){return Native950FarmingGarden.state(f.player);}
    private static void balance(Native950QuestTestFixture f,int amount){Native950FarmingGarden.State s=state(f);s.favour=amount;Native950FeatureState.put(f.player,192,Native950FarmingGarden.encode(s));f.run(2);}
    private static void click(Native950QuestTestFixture f,int component,int slot){f.run(1);f.button(1594,component,1,slot,-1);f.run(1);}
    private static void open(Native950QuestTestFixture f,NPC n){f.approachNpc(n);f.npcClick(n,3);f.run(5);check(Native950FarmingGardenUi.view(f.player)!=null,"Encrypted Sydekix Shop opens native1594 at authored location");}
    private static void buy(Native950QuestTestFixture f,int slot){click(f,22,slot);check(Native950FarmingGardenUi.view(f.player).pending==slot,"Native confirmation for reward "+slot);click(f,58,-1);}
    private static WorldObject plant(Native950QuestTestFixture f){
        WorldObject o=Native950AchievementRegionalCraftAcceptance.object(8150,3058,3311,0);f.input.walking();f.clearInventory();f.approach(o);f.run(2);
        Native950Farming.restore(f.player,Collections.singletonList(Native950FarmingConstructionAcceptance.empty(o)));Native950Farming.refresh(f.player);
        f.give(5343,1);f.give(5291,1);f.run(2);f.useItemOnObject(5291,o);f.run(6);
        Native950Farming.Plot a=Native950Farming.plot(f.player,o);Native950Farming.Crop c=Native950Farming.crop(5291);
        check(a.seedId==5291&&f.amount(5291)==0,"Encrypted seed planting commits owned herb patch");long now=System.currentTimeMillis();
        Native950Farming.restore(f.player,Collections.singletonList(new Native950Farming.Plot(a.objectId,a.x,a.y,a.plane,a.seedId,now-c.growMillis-1000,true,a.compost,a.harvestRemaining,Native950Farming.PROTECTED|Native950Farming.LIVES|(c.cycles<<13),now)));
        Native950Farming.refresh(f.player);return o;
    }
    private static void harvest(Native950QuestTestFixture f,WorldObject o){
        ObjectDefinitions d=Native950Farming.definition(f.player,o);int option=0;
        for(int i=0;i<5;i++)if(d.options[i]!=null&&(d.options[i].toLowerCase().startsWith("pick")||d.options[i].toLowerCase().startsWith("harvest")))option=i+1;
        check(option>0,"Mature herb presents harvest menu");f.objectClick(o,option,d.id);f.run(60);f.player.getActionManager().forceStop();
    }
    private static void garden()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("garden-ach",new WorldTile(3324,3308,0));
        try{
            Native950FarmingGarden.rolls=b->0;f.level(Skills.FARMING,120);
            NPC pol=NPC.createNative950Diagnostic(3340,new WorldTile(3326,3309,0)),syd=NPC.createNative950Diagnostic(3341,new WorldTile(3325,3306,0));
            Native950World.getInstance().addAuthoredNpc(pol,null,0);Native950World.getInstance().addAuthoredNpc(syd,null,0);
            f.approachNpc(pol);f.npcClick(pol,1);f.run(3);f.response(1188,8);f.run(2);
            check(state(f).joined&&state(f).favour==0&&!done(f,3218),"Actual introduction gives no purchase credit");
            open(f,syd);click(f,22,0);check(state(f).power==0&&Native950FarmingGardenUi.view(f.player).pending<0&&!done(f,3218),"Insufficient favour refuses first tier");
            Native950FarmingGardenUi.close(f.player);
            for(int i=0;i<5;i++){WorldObject herb=plant(f);harvest(f,herb);check(Native950Farming.plot(f.player,herb).seedId==0&&state(f).favour==(i+1)*50,"Each completed planted daily herb patch earns50");}
            open(f,syd);click(f,22,1);check(state(f).power==0&&!done(f,3266),"Tier skip refuses unlock");
            click(f,22,0);click(f,49,-1);check(state(f).favour==250&&state(f).power==0&&!done(f,3218),"Cancel never spends favour or grants achievement");
            buy(f,0);check(state(f).power==1&&state(f).favour==0&&done(f,3218)&&!done(f,3266)&&!done(f,3219),"Earned250 favour buys tier1 only");
            f=f.relog("garden-half");check(done(f,3218)&&!done(f,3266)&&state(f).power==1,"Tier1 owner save restores achievement");
            open(f,syd);balance(f,100000);f.level(Skills.FARMING,69);f.run(2);click(f,22,1);check(state(f).power==1,"Unboosted Farming69 refuses tier2");
            f.level(Skills.FARMING,120);f.run(2);buy(f,1);buy(f,2);check(state(f).power==3&&!done(f,3266),"Tier3 remains below Power Planter II");
            click(f,22,3);balance(f,90000);click(f,58,-1);check(state(f).power==3&&!done(f,3266),"Changed balance invalidates pending tier4");
            buy(f,3);check(state(f).power==4&&done(f,3266)&&!done(f,3219),"Tier4 alone completes Power Planter II");
            int paid=state(f).favour;click(f,22,3);click(f,58,-1);check(state(f).favour==paid&&state(f).power==4,"Duplicate confirmation does not spend favour");
            // Logical upgrade1 (Bountiful Harvest2), outfit and plans are deliberately never bought.
            for(int slot:new int[]{4,6,7,8,9}){balance(f,100000);buy(f,slot);check(!done(f,3219),"Honorary Druid is still required after upgrade "+slot);}
            check((state(f).upgrades&(1<<Native950FarmingGarden.BOUNTIFUL_2))==0&&state(f).outfit==0,"Unlisted Bountiful2 and outfit remain unowned");
            balance(f,50000);Native950FeatureState kept=Native950FeatureState.stored(f.player),full=Native950FeatureState.EMPTY.with(192,kept.get(192));
            for(int i=0;i<127;i++)full=full.with(1000+i,new byte[]{1});full.commit(f.player);f.run(2);buy(f,11);
            check(state(f).honorary&&state(f).favour==0&&done(f,3219)&&Native950FeatureState.stored(f.player).get(1126)[0]==1,"Last required purchase at full128-tag capacity completes from owner state");
            byte[] purchased=Native950FeatureState.stored(f.player).get(192);kept.with(192,purchased).commit(f.player);
            f=f.relog("garden-done");check(done(f,3218)&&done(f,3266)&&done(f,3219)&&state(f).honorary,"All three awards rehydrate from actual character save");
            byte[] future=purchased.clone();future[0]=5;Native950FeatureState.put(f.player,192,future);Native950AchievementFarm.garden(f.player);
            check(!done(f,3218)&&!done(f,3266)&&!done(f,3219)&&Arrays.equals(future,Native950FeatureState.stored(f.player).get(192)),"Unknown Garden version fails closed and is preserved");
            Native950FeatureState.put(f.player,192,purchased);
        }finally{Native950FarmingGarden.rolls=b->com.rs.utils.Utils.random(b);f.close();}
    }
    private static void guild()throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture("guild-ach",new WorldTile(3057,3311,0));
        try{
            f.level(Skills.FARMING,120);WorldObject herb=plant(f);
            Native950PofGuild.State s=Native950PofGuild.of(f.player);s.tenths=Native950PofGuild.MAX_TENTHS-1;Native950PofGuild.save(f.player,s);
            check(!done(f,3273),"One tenth below max reputation remains incomplete");
            f.player.getVarsManager().setVar(Native950PofGuild.VARP_REPUTATION,Native950PofGuild.MAX_TENTHS);s.tenths=Native950PofGuild.MAX_TENTHS;Native950AchievementFarm.guild(f.player);
            check(!done(f,3273),"Client varp and uncommitted mutable reputation cannot grant unlock");s.tenths=Native950PofGuild.MAX_TENTHS-1;
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
            harvest(f,herb);check(Native950PofGuild.of(f.player).tenths==Native950PofGuild.MAX_TENTHS-1&&!done(f,3273),"Refused herb delivery does not earn reputation or achievement");
            f.player.getControlerManager().removeControlerWithoutCheck();harvest(f,herb);
            check(Native950PofGuild.of(f.player).tenths==Native950PofGuild.MAX_TENTHS&&f.amount(199)>0&&done(f,3273),"Real committed herb harvest crosses2.5m threshold and unlocks achievement");
            f=f.relog("guild-done");check(Native950PofGuild.of(f.player).tenths==Native950PofGuild.MAX_TENTHS&&done(f,3273),"Max reputation and achievement persist together");
            byte[] saved=Native950FeatureState.stored(f.player).get(Native950PofGuild.TAG),future=saved.clone();future[0]=2;Native950FeatureState.put(f.player,Native950PofGuild.TAG,future);Native950AchievementFarm.guild(f.player);
            check(!done(f,3273)&&Arrays.equals(future,Native950FeatureState.stored(f.player).get(Native950PofGuild.TAG)),"Unknown Guild record fails closed and remains intact");Native950FeatureState.put(f.player,Native950PofGuild.TAG,saved);
        }finally{f.close();}
    }
    public static void main(String[]a){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{garden();guild();return null;}).get(300,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementGardenAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}}
}
