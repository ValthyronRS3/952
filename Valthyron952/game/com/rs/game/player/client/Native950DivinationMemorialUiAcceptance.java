package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;
import com.rs.game.player.client.Native950DivinationMemorial.State;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DivinationMemorial.*;

/** Real map fountain, encrypted selector1822 operations, batch confirmation and weekly persistence. */
public final class Native950DivinationMemorialUiAcceptance {
    static int checks;static long now=1790000000000L;static WorldObject fountain;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Memorial native1822: "+checks+" checks; twelve cache rows, draft/reset/confirm, 1-5 slots, weekly lock, stale callbacks and real save/login.");System.exit(0);
    }
    static void reset(Native950QuestTestFixture f,int prestige,boolean aagi){
        Native950DivinationMemorialUi.close(f.player);f.player.getControlerManager().forceStop();f.player.getActionManager().forceStop();f.player.unlock();
        f.player.setNextWorldTile(null);f.approach(fountain);State s=new State();s.tutorial=T_DONE;s.unlocked=ALL_ECHOES;s.prestige=prestige;save(f.player,s);
        Native950DivinationHall.State hall=Native950DivinationHall.state(f.player);hall.botsDone=aagi?1:0;Native950DivinationHall.save(f.player,hall);f.run(1);f.frames.clear();
    }
    static void open(Native950QuestTestFixture f){f.objectClick(fountain,1,FOUNTAIN_ACTIVE);f.run(3);}
    static void click(Native950QuestTestFixture f,int c){f.button(1822,c,1,-1,-1);}
    static void select(Native950QuestTestFixture f,int row){click(f,Native950DivinationMemorialUi.SELECT[row]);}
    static void confirm(Native950QuestTestFixture f){click(f,43);click(f,192);}
    static Native950DivinationMemorialUi.View view(Native950QuestTestFixture f){return Native950DivinationMemorialUi.view(f.player);}
    static void run()throws Exception{
        Native950DivinationMemorialUi.verify();clock=()->now;fountain=Native950DivinationSkills11P2Acceptance.object(FOUNTAIN,2268,3553,0);
        Native950QuestTestFixture f=new Native950QuestTestFixture("mtgui-a",new WorldTile(2266,3553,0));
        try{
            reset(f,3,true);open(f);check(view(f)!=null&&f.opened(1477,736,1822),"Direct mounts actual1822 in native central host");
            check(f.text(1822,27).contains("prestige level 3")&&f.text(1822,27).contains("five passive effects"),"Native prestige/slot heading");
            click(f,43);check(!view(f).confirming&&f.said("You must select a beneficial effect"),"Empty draft cannot confirm");
            for(int i=0;i<12;i++){Engram e=Engram.ofItem(39462+i);check(f.text(1822,Native950DivinationMemorialUi.LABEL[i]).contains(e.buff),"Cache row label "+i);
                select(f,i);check(view(f).draft==e.bit()&&state(f.player).active==0&&!selectionLocked(state(f.player)),"Draft selection only for row "+i);
                click(f,Native950DivinationMemorialUi.DESELECT[i]);check(view(f).draft==0,"Native Deselect for row "+i);}
            check(Native950HunterMarkShopAcceptance.script(f,1093,1822<<16|2,28669),"Empty native checkbox sprite");
            select(f,0);check(Native950HunterMarkShopAcceptance.script(f,1093,1822<<16|2,29170),"Selected native checkbox sprite");click(f,170);
            select(f,0);select(f,1);click(f,170);check(view(f).draft==0,"Reset clears all draft selections");
            select(f,0);click(f,43);check(view(f).confirming&&state(f.player).active==0,"First Confirm opens actual overlay without commitment");
            select(f,1);check(view(f).draft==Engram.NARAGI.bit(),"Covered rows cannot edit pending confirmation");
            click(f,183);check(!view(f).confirming&&view(f).draft==Engram.NARAGI.bit(),"Confirmation Cancel retains draft");
            click(f,35);check(view(f)==null&&state(f.player).active==0,"Selector Cancel discards draft");
            open(f);select(f,0);click(f,30);check(view(f)==null&&state(f.player).active==0,"Native X discards draft");
            for(int slots=1;slots<=5;slots++){
                reset(f,Math.min(3,slots-1),slots==5);open(f);int mask=0;
                for(int i=0;i<slots;i++){select(f,i);mask|=Engram.ofItem(39462+i).bit();}
                select(f,slots);check(view(f).draft==mask&&f.said("maximum number of selected effects"),"Bounded slot count "+slots);
                confirm(f);check(view(f)==null&&state(f.player).active==mask&&selectionLocked(state(f.player)),"Atomic complete selection for "+slots+" slots");
                click(f,192);check(state(f.player).active==mask,"Repeated confirmation cannot alter selection "+slots);
            }
            reset(f,3,true);open(f);select(f,0);confirm(f);open(f);
            check(Native950HunterMarkShopAcceptance.script(f,1093,1822<<16|2,29172)&&Native950HunterMarkShopAcceptance.script(f,1093,1822<<16|63,29175),"Locked hourglass and inactive circle sprites");
            check(f.text(1822,27).contains("current selection is locked"),"Locked view describes weekly reset");
            select(f,1);click(f,170);confirm(f);check(state(f.player).active==Engram.NARAGI.bit()&&view(f)!=null,"Locked selection rejects additions/reset/confirm with four empty slots");
            check(!toggle(f.player,Engram.ELDER_SWORD),"Legacy helper cannot bypass locked spare slots");
            click(f,35);now+=7L*86400000L;open(f);select(f,1);confirm(f);check(state(f.player).active==(Engram.NARAGI.bit()|Engram.ELDER_SWORD.bit()),"Weekly reset permits complete reselection");
            reset(f,0,false);State s=state(f.player);s.unlocked=Engram.NARAGI.bit();s.tutorial=T_FOUNTAIN;save(f.player,s);open(f);select(f,1);check(view(f).draft==0,"Uncharged echo row remains unavailable");select(f,0);confirm(f);check(state(f.player).tutorial==T_RETURN_BUFF,"Native confirmation advances tutorial");
            reset(f,1,false);open(f);select(f,0);click(f,43);f.move(2300,3553,0);click(f,192);check(view(f)==null&&state(f.player).active==0,"Walking away invalidates confirmation");
            reset(f,1,false);open(f);select(f,0);click(f,43);now+=7L*86400000L;click(f,192);check(view(f)==null&&state(f.player).active==0,"Weekly boundary retires stale draft");
            reset(f,1,false);open(f);select(f,0);click(f,43);s=state(f.player);s.pouch=1000;save(f.player,s);click(f,192);check(view(f)==null&&state(f.player).active==0&&state(f.player).pouch==1000,"Changed Memorial state cannot be overwritten");
            reset(f,3,true);open(f);select(f,0);click(f,43);Native950DivinationHall.State hall=Native950DivinationHall.state(f.player);hall.botsDone=0;Native950DivinationHall.save(f.player,hall);click(f,192);check(view(f)==null&&state(f.player).active==0,"Slot entitlement change invalidates draft");
            reset(f,1,false);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){return b!=192;}});open(f);select(f,0);confirm(f);check(state(f.player).active==0&&view(f).confirming,"Controller veto prevents commitment");
            reset(f,1,false);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){if(b==192)Native950FeatureState.put(player,254,new byte[]{42});return true;}});open(f);select(f,0);confirm(f);check(state(f.player).active==0&&Arrays.equals(new byte[]{42},Native950FeatureState.stored(f.player).get(254)),"Controller state replacement is retained without committing selection");Native950FeatureState.put(f.player,254,null);
            reset(f,2,false);open(f);select(f,2);select(f,8);select(f,11);confirm(f);int selected=state(f.player).active;f=f.relog("mtgui-b");check(state(f.player).active==selected&&selectionLocked(state(f.player)),"Real save/login retains complete selection and weekly lock");
            reset(f,1,false);s=state(f.player);s.active=Engram.NARAGI.bit();s.lockWeek=week(now);s.pouch=1000;save(f.player,s);
            f.objectClick(fountain,4,FOUNTAIN_ACTIVE);f.run(2);check(state(f.player).pouch==1000&&selectionLocked(state(f.player))&&f.dialogue()==1188,"Unlock asks before charging");
            f.choose(2);f.run(1);check(state(f.player).pouch==1000&&selectionLocked(state(f.player)),"Unlock No preserves balance and lock");
            f.objectClick(fountain,4,FOUNTAIN_ACTIVE);f.run(2);f.choose(1);f.run(1);check(state(f.player).pouch==0&&!selectionLocked(state(f.player))&&state(f.player).active==Engram.NARAGI.bit(),"Unlock Yes spends exactly1000 pouch strands and retains buffs");
            s=state(f.player);s.lockWeek=week(now);s.pouch=1000;save(f.player,s);f.objectClick(fountain,4,FOUNTAIN_ACTIVE);f.run(2);s=state(f.player);s.pouch=999;save(f.player,s);f.choose(1);f.run(1);check(state(f.player).pouch==999&&selectionLocked(state(f.player)),"Changed balance retires paid confirmation");
            s=state(f.player);s.pouch=1000;save(f.player,s);f.objectClick(fountain,4,FOUNTAIN_ACTIVE);f.run(2);f.move(2300,3553,0);f.response(1188,8);f.run(1);check(state(f.player).pouch==1000&&selectionLocked(state(f.player)),"Remote paid confirmation cannot spend");
            reset(f,249,false);f.level(Skills.DIVINATION,99);s=state(f.player);s.echoes=ALL_ECHOES;s.collected=ALL_ECHOES;s.plinths=1;s.active=Engram.NARAGI.bit();s.lockWeek=week(now);save(f.player,s);double xp=f.xp(Skills.DIVINATION);
            f.objectClick(fountain,3,FOUNTAIN_ACTIVE);f.run(2);Native950DivinationSkills11P2Acceptance.pages(f);check(state(f.player).prestige==249&&state(f.player).echoes==ALL_ECHOES,"Prestige explanation/confirmation defers reset");f.choose(2);f.run(1);check(state(f.player).prestige==249&&f.xp(Skills.DIVINATION)==xp,"Prestige Cancel preserves XP and echoes");
            for(int repeat=0;repeat<2;repeat++){s=state(f.player);s.echoes=ALL_ECHOES;s.collected=ALL_ECHOES;s.plinths=1;save(f.player,s);xp=f.xp(Skills.DIVINATION);f.objectClick(fountain,3,FOUNTAIN_ACTIVE);f.run(2);Native950DivinationSkills11P2Acceptance.pages(f);f.choose(1);f.run(1);
                check(state(f.player).prestige==250&&state(f.player).echoes==0&&state(f.player).collected==0&&state(f.player).plinths==0&&state(f.player).active==Engram.NARAGI.bit()&&!selectionLocked(state(f.player)),"Prestige250 continues resetting echoes while retaining cap and buffs "+repeat);
                check(Math.abs(f.xp(Skills.DIVINATION)-xp-40512)<0.001,"Capped prestige still awards40512XP "+repeat);}
            xp=f.xp(Skills.DIVINATION);f.response(1188,8);f.run(1);check(f.xp(Skills.DIVINATION)==xp,"Repeated prestige confirmation cannot award again");
        }finally{f.close();clock=com.rs.utils.Utils::currentTimeMillis;}
    }
}


