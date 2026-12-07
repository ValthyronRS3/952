package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.mining.Mining;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Encrypted real-map mining, repeated clicks, interruptions, stamina and complete in-memory saves. */
public final class Native950AchievementMiningAcceptance {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static boolean done(Native950QuestTestFixture f){return Native950AchievementRegionalChainsAcceptance.done(f,2788);}
    static WorldObject coal(){return Native950AchievementRegionalCraftAcceptance.object(113163,2704,3328,0);}
    static Native950QuestTestFixture fixture(String name)throws Exception{
        Native950QuestTestFixture f=new Native950QuestTestFixture(name.substring(0,Math.min(12,name.length())),new WorldTile(2704,3326,0));
        f.level(Skills.MINING,99);f.level(Skills.AGILITY,99);f.give(1265,1);
        f.player.getEquipment().getItems().set(Equipment.SLOT_POCKET,new Item(51490));Native950DivinationPorter.tick(f.player);
        f.run(2);return f;
    }
    static Mining start(Native950QuestTestFixture f,WorldObject rock){
        f.approach(rock);f.run(2);f.objectClick(rock,1,rock.getId());f.run(1);
        check(f.player.getActionManager().getAction() instanceof Mining,"Actual encrypted Mine starts action "+f.messages());
        return (Mining)f.player.getActionManager().getAction();
    }
    static void ticks(Native950QuestTestFixture f,WorldObject rock,int count){
        for(int i=0;i<count;i++){if(i%4==0)f.objectClick(rock,1,rock.getId());f.run(1);}
    }
    static void positive()throws Exception{
        Native950QuestTestFixture f=fixture("four-positive");
        try{
            Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(2788).completion.get(0);
            check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.ids[0]==43059&&c.target==1,"Cache binding");
            WorldObject rock=coal();Mining action=start(f,rock);int delay=f.player.getActionManager().getActionDelay();
            f.objectClick(rock,1,rock.getId());
            check(f.player.getActionManager().getAction()==action&&f.player.getActionManager().getActionDelay()==delay,"Reclick preserves exact action and scheduled swing");
            ticks(f,rock,24);check(!f.said("45 seconds to go")&&!done(f),"No early fifteen-second notice");
            ticks(f,rock,1);check(f.said("45 seconds to go")&&!done(f),"Fifteen-second progress notice");
            ticks(f,rock,25);check(f.said("30 seconds to go")&&!done(f),"Thirty-second progress notice");
            ticks(f,rock,25);check(f.said("15 seconds to go")&&!done(f),"Forty-five-second progress notice");
            ticks(f,rock,24);check(!done(f),"Ninety-nine processed ticks cannot complete");
            ticks(f,rock,1);check(done(f),"One hundred continuous ticks complete");
            check(f.player.getActionManager().getAction()==action&&Native950DivinationPorter.charges(f.player)<50&&f.amount(453)==0,"Automatic porter yields preserve mining and streak");
            f=f.relog("four-saved");check(done(f),"Completion persists in full in-memory save/relog");
        }finally{f.close();}
    }
    static void resetCases()throws Exception{
        for(int mode=0;mode<5;mode++){
            Native950QuestTestFixture f=fixture("four-reset");
            try{
                f.give(18338,1);f.give(1623,1);WorldObject rock=coal();start(f,rock);ticks(f,rock,70);
                if(mode==0){f.input.walking();f.player.resetWalkSteps();check(f.player.getActionManager().getAction()==null,"Walking interrupts");}
                if(mode==1){f.itemOption(f.slot(18338),1);check(Native950CraftingGemBags.hasStored(f.player,18338)&&f.player.getActionManager().getAction()==null,"Encrypted gem-bag Fill interrupts");}
                if(mode==2){f.useItemOnItem(1623,18338);check(Native950CraftingGemBags.hasStored(f.player,18338)&&f.player.getActionManager().getAction()==null,"Encrypted gem on bag interrupts");}
                if(mode==3){f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectClick1(WorldObject o){return false;}});f.objectClick(rock,1,rock.getId());check(f.player.getActionManager().getAction()==null,"Refused repeated Mine resets");f.player.getControlerManager().removeControlerWithoutCheck();}
                if(mode==4){f=f.relog("four-partial");check(!done(f),"Partial streak is never saved");}
                start(f,rock);ticks(f,rock,35);check(!done(f),"Interrupted streak cannot combine across actions "+mode);
            }finally{f.close();}
        }
    }
    static void staleAndStamina()throws Exception{
        Native950QuestTestFixture f=fixture("four-stale");
        try{
            WorldObject rock=coal();Mining action=start(f,rock);ticks(f,rock,70);
            f.run(9);check(!done(f),"Missed replenishment never completes");ticks(f,rock,35);check(!done(f),"Underfull swing resets elapsed streak");
            f.player.getActionManager().forceStop();f.clearInventory();f.give(1265,1);action=start(f,rock);ticks(f,rock,70);
            f.player.getActionManager().setActionDelay(120);ticks(f,rock,50);check(!done(f),"A stalled swing countdown accrues no achievement even with reclicks");
            f.player.getActionManager().forceStop();f.clearInventory();f.give(1265,1);action=start(f,rock);ticks(f,rock,70);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectClick1(WorldObject o){f.player.setNextWorldTile(new WorldTile(3217,3258,0));return true;}});
            f.objectClick(rock,1,rock.getId());check(f.player.getActionManager().getAction()==null&&!done(f),"Teleporting controller callback cannot preserve/refill stale action");
        }finally{f.close();}
    }
    static WorldObject find(Native950QuestTestFixture f,String key){
        for(int region:f.player.getMapRegionsIds())for(WorldObject rock:World.getRegion(region,true).getObjects().values()){
            Native950MiningData.Rock row=Native950Mining.rock(rock);if(row!=null&&row.key.equals(key)&&rock.getPlane()==f.player.getPlane())return rock;
        }
        throw new AssertionError("Missing real rock "+key);
    }
    static void exclusions()throws Exception{
        for(int mode=0;mode<3;mode++){
            Native950QuestTestFixture f=fixture("four-exclude");
            try{
                WorldObject rock;
                if(mode==0){f.move(3228,3146,0);f.run(2);f.level(Skills.MINING,14);rock=Native950AchievementRegionalCraftAcceptance.object(113146,3229,3148,0);}
                else{f.move(mode==1?2583:2220,mode==1?2874:3300,mode==1?0:1);f.run(2);rock=find(f,mode==1?"red_sandstone":"seren_stone");}
                start(f,rock);
                for(int i=0;i<110;i++){if(mode==0)f.level(Skills.MINING,14);if(i%4==0)f.objectClick(rock,1,rock.getId());f.run(1);}
                check(!done(f)&&!f.said("seconds to go"),"No stamina-system/non-draining rock excluded "+mode);
            }finally{f.close();}
        }
    }
    static void boundaries()throws Exception{
        Native950QuestTestFixture f=fixture("four-lv15");
        try{
            f.move(3228,3146,0);f.run(2);f.level(Skills.MINING,15);f.level(Skills.AGILITY,1);
            WorldObject rock=Native950AchievementRegionalCraftAcceptance.object(113146,3229,3148,0);
            start(f,rock);ticks(f,rock,100);check(done(f),"Level15 low-capacity stamina qualifies with four-tick replenishment");
        }finally{f.close();}
        f=fixture("four-popup");
        try{
            WorldObject rock=coal();start(f,rock);ticks(f,rock,70);
            f.player.getInterfaceManager().sendInterface(1265);
            check(f.player.getInterfaceManager().containsScreenInter(),"Bound central interface is active during the stall");f.run(40);
            check(!done(f),"Screen/dialogue stall cannot turn existing elapsed ticks into completion");
            f.player.closeInterfaces();ticks(f,rock,35);check(!done(f),"Closing a popup cannot recover its prior streak");
        }finally{f.close();}
        final Native950QuestTestFixture reentry=fixture("four-reentry");
        try{
            WorldObject rock=coal();Mining action=start(reentry,rock);int delay=reentry.player.getActionManager().getActionDelay();
            final int[] callbacks={0};reentry.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processObjectClick1(WorldObject o){callbacks[0]++;Native950Mining.reclick(reentry.player,o,1);return true;}});
            reentry.objectClick(rock,1,rock.getId());
            check(callbacks[0]==1&&reentry.player.getActionManager().getAction()==action&&reentry.player.getActionManager().getActionDelay()==delay,"Reentrant Mine callback cannot duplicate or postpone the action");
        }finally{reentry.close();}
    }
    public static void main(String[]args){try{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);
        Native950World.getInstance().execute(()->{positive();resetCases();staleAndStamina();exclusions();boundaries();return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS Native950AchievementMiningAcceptance: "+checks+" checks");System.exit(0);
    }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
