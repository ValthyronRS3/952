package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Actual encrypted spell targeting, native720/848 controls and persisted Fixate energy. */
public final class Native950ArchaeologyFixateUiAcceptance {
    static int checks,inputs;
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{
            try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("fixate-ui")){run(f);}return null;
        }).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native Fixate720/848: "+checks+" checks / "+inputs+" encrypted inputs; confirmation/cancel, energy, callbacks, saved bytes; client pixels/audio remain");System.exit(0);
    }
    static Native950ArchaeologyState.Progress state(Native950InventionP2Fixture f){return Native950ArchaeologyState.progress(f.player);}
    static boolean shown(Native950InventionP2Fixture f,int face){return Native950ArchaeologyFixateUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,face);}
    static void reply(Native950InventionP2Fixture f,int face,int child,int slot){Native950InventionConfirmUiAcceptance.response(f,face,child,slot);inputs++;}
    static void row(Native950InventionP2Fixture f,int row){reply(f,720,Native950ArchaeologyFixateUi.BUTTONS[row],-1);}
    static void reset(Native950InventionP2Fixture f){Native950InventionScreens.closeAll(f.player);f.player.getControlerManager().forceStop();f.player.unlock();f.player.stopAll();
        f.place(new WorldTile(3217,3258,0));f.clearInventory();for(int slot:Native950ArchaeologyFixateAcceptance.SLOTS)f.player.getEquipment().getItems().set(slot,null);
        Native950ArchaeologyState.Progress s=new Native950ArchaeologyState.Progress();s.fixateCharges=10;s.fixateDay=Native950ArchaeologyFixate.today();Native950ArchaeologyState.store(f.player,s);
        f.level(Skills.ARCHAEOLOGY,1);Native950PowersUi.bootstrap(f.player);f.run(2);f.reset();}
    static void cast(Native950InventionP2Fixture f,WorldObject o){Native950ArchaeologyFixateAcceptance.cast(f,o,1461,206);inputs++;}
    static void clear(Native950InventionP2Fixture f){f.button(1461,1,206,-1,2);inputs++;}
    static void expectUnspent(Native950InventionP2Fixture f,String s){check(state(f).fixateCharges==10&&state(f).fixateUses==0&&state(f).fixateArtefact==-1,s);}
    static void run(Native950InventionP2Fixture f)throws Exception {
        Native950ArchaeologyFixateUi.verify();reset(f);WorldObject o=Native950ArchaeologyFixateAcceptance.site(f,117101);
        int[] artefacts=Native950Archaeology.hotspot(o).artefacts;
        try {
            cast(f,o);check(shown(f,720)&&f.opened(720)&&!f.opened(1188)&&!f.player.getDialogueManager().hasDialogue(),"Standalone selector, no chat substitute");
            Native950InventionP2Fixture.Script args=f.last(10890);check(args!=null&&args.i(0)==artefacts.length&&args.s(2).equals("Choose an artefact."),"Native selector title/count");
            for(int i=0;i<artefacts.length;i++)check(args.s(3+2*i).equals(Native950Production.name(artefacts[i])),"Native artefact row "+i);
            reply(f,1188,8,-1);reply(f,720,44,-1);reply(f,720,1,0);f.button(720,1,-1,-1,1);inputs++;check(shown(f,720),"Wrong rows, slots and IF_BUTTON cannot select");expectUnspent(f,"Selection has no cost");
            row(f,1);check(shown(f,848)&&f.opened(848),"Row leads to independent confirmation");args=f.last(3960);
            check(args.s(0).equals("FIXATION")&&args.s(1).contains(Native950Production.name(artefacts[1]))&&args.s(1).contains("10 more artefacts")&&args.s(2).equals("OK")&&args.s(3).equals("CANCEL"),"Exact Wiki confirmation text and native controls");expectUnspent(f,"Confirmation has not spent charge");
            reply(f,848,12,-1);check(!shown(f,848),"Cancel closes confirmation");expectUnspent(f,"Cancel preserves all energy");
            cast(f,o);row(f,0);reply(f,848,22,-1);reply(f,848,21,0);expectUnspent(f,"Hidden/wrong confirmation actor cannot charge");reply(f,848,21,-1);
            check(state(f).fixateCharges==9&&state(f).fixateArtefact==artefacts[0]&&!shown(f,848),"OK spends exactly one and sets selected artefact");
            check(f.last(1211)!=null&&f.last(1211).s(0).contains("You fixate on the artefact:"),"Success uses native compact popup");reply(f,848,21,-1);check(state(f).fixateCharges==9,"Replay cannot charge twice");
            cast(f,o);row(f,0);check(!shown(f,720)&&!shown(f,848)&&state(f).fixateCharges==9&&f.last(1211).s(0).equals("You are already fixating on that artefact."),"Same artefact gives popup without charge");
            cast(f,o);row(f,1);check(f.last(3960).s(1).contains("You are currently fixating on the artefact:"),"Changing fixation names previous artefact");reply(f,848,12,-1);check(state(f).fixateArtefact==artefacts[0]&&state(f).fixateCharges==9,"Change cancellation preserves old fixation");
            clear(f);check(shown(f,848)&&f.last(3960).s(1).contains("You are about to stop fixating on the artefact:"),"Clear has its own confirmation");reply(f,848,12,-1);check(state(f).fixateArtefact==artefacts[0],"Cancel clear preserves fixation");
            clear(f);f.reset();reply(f,848,21,-1);check(state(f).fixateArtefact==-1&&state(f).fixateCharges==9,"Clear OK does not refund charge");check(f.last(1211)==null&&f.messages.toString().contains("You stop fixating on the artefact."),"Clear success is the documented chat message: "+f.messages+" popup="+f.last(1211));
            f.reset();clear(f);check(f.last(1211)!=null&&f.last(1211).s(0).equals("You are not fixating on an artefact."),"Empty clear compact popup");
            reset(f);Native950ArchaeologyFixateAcceptance.wear(f,true);cast(f,o);row(f,0);reply(f,848,21,-1);check(state(f).fixateUses==1&&state(f).fixateCharges==10,"Daily energy precedes tokens");
            Native950ArchaeologyState.Progress exhausted=state(f);exhausted.fixateUses=3;Native950ArchaeologyState.store(f.player,exhausted);cast(f,o);row(f,1);reply(f,848,21,-1);check(state(f).fixateUses==3&&state(f).fixateCharges==9,"Tokens after three daily uses");
            for(int face:Native950SpellTargets.FACES){reset(f);check(Native950PowersUi.mounted(f.player,face),"Actual Magic HUD mounted "+face);Native950ArchaeologyFixateAcceptance.cast(f,o,face,206);inputs++;check(shown(f,720),"Native target from Magic HUD "+face);row(f,0);reply(f,848,21,-1);check(state(f).fixateCharges==9,"Native HUD charge "+face);}
            reset(f);cast(f,o);f.button(720,18,-1,-1,1);inputs++;check(!shown(f,720),"Selector X closes");expectUnspent(f,"Selector X no energy");cast(f,o);row(f,0);f.button(848,32,-1,-1,1);inputs++;expectUnspent(f,"Confirmation X no energy");
            cast(f,o);row(f,0);f.input.walking();check(!shown(f,848),"Walking closes confirmation");expectUnspent(f,"Walking no energy");
            reset(f);cast(f,o);World.removeObject(o);WorldObject copy=new WorldObject(o.getId(),o.getType(),o.getRotation(),o.getX(),o.getY(),o.getPlane());World.spawnObject(copy);row(f,0);expectUnspent(f,"Equal-shaped replacement target rejected");check(!shown(f,720),"Replaced target closes view");World.removeObject(copy);World.spawnObject(o);
            reset(f);cast(f,o);row(f,0);Native950ArchaeologyState.Progress changed=state(f);changed.fixateCharges=8;Native950ArchaeologyState.store(f.player,changed);reply(f,848,21,-1);check(state(f).fixateCharges==8&&state(f).fixateArtefact==-1,"Concurrent saved progress change preserved");
            for(int mode=0;mode<7;mode++){
                reset(f);final int test=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int child,int slot,int item,int packet){
                    if(face!=848||child!=21)return true;if(test==0)return false;
                    if(test==1)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                    if(test==2){Native950ArchaeologyState.Progress s=Native950ArchaeologyState.progress(player);s.fixateCharges=8;Native950ArchaeologyState.store(player,s);}
                    if(test==3)Native950InventionScreens.openCentral(player,848,400,240);
                    if(test==4)check(!Native950ArchaeologyFixateUi.open(player,o,()->true),"Reentrant Fixate open refused");
                    if(test==5){player.getControlerManager().forceStop();}
                    if(test==6){player.lock();}return true;
                }});cast(f,o);row(f,0);reply(f,848,21,-1);
                check(state(f).fixateCharges==(mode==2?8:mode==4?9:10)&&state(f).fixateArtefact==(mode==4?artefacts[0]:-1),"Final permission callback guard "+mode);
                if(mode==3)check(Native950InventionScreens.isOpen(f.player,848),"Foreign same-face replacement preserved");
            }
            for(int mode=0;mode<3;mode++){
                reset(f);final int test=mode;f.player.getActionManager().setAction(new Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 1;}public void stop(Player p){if(test==1)Native950InventionScreens.openCentral(p,720,400,240);if(test==2)p.setLocation(new WorldTile(p.getX()+1,p.getY(),p.getPlane()));}});
                cast(f,o);check(shown(f,720)==(mode==0),"Action cleanup callback rechecked "+mode);expectUnspent(f,"Opening cleanup costs no charge "+mode);if(mode==1)check(Native950InventionScreens.isOpen(f.player,720),"Cleanup replacement survives");
            }
            reset(f);byte[] raw=Native950FeatureState.stored(f.player).get(80),extra=Arrays.copyOf(raw,raw.length+3);extra[raw.length]=99;extra[raw.length+1]=12;extra[raw.length+2]=34;Native950FeatureState.put(f.player,80,extra);
            cast(f,o);row(f,0);reply(f,848,21,-1);byte[] expected=extra.clone();Native950ArchaeologyFixateUi.putInt(expected,64,9);Native950ArchaeologyFixateUi.putInt(expected,68,artefacts[0]);check(Arrays.equals(expected,Native950FeatureState.stored(f.player).get(80)),"Fixation preserves research/mysteries and unknown suffix bytes");
            Native950Save saved=Native950Skilling.containers(f.player).saveSnapshot("fixate-ui",3217,3258,0);java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save restored=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),"fixate-ui");check(saved.changedSections(restored).isEmpty(),"Full character save round-trip preserves energy and fixation");
            reset(f);byte[] future={2,1,2,3};Native950FeatureState.put(f.player,80,future);cast(f,o);f.run(2);check(Arrays.equals(future,Native950FeatureState.stored(f.player).get(80))&&!shown(f,720),"Future progress refused unchanged across UI tick");
            reset(f);Native950ArchaeologyState.Progress noEnergy=state(f);noEnergy.fixateCharges=0;Native950ArchaeologyState.store(f.player,noEnergy);f.button(1461,1,206,-1,1);inputs++;
            check(f.last(1211)!=null&&f.last(1211).s(0).startsWith("Fixate. Unlocked by wearing")&&f.last(1211).i(3)==1,"Locked spell native warning popup");
            Native950ArchaeologyFixateAcceptance.wear(f,true);noEnergy=state(f);noEnergy.fixateUses=3;Native950ArchaeologyState.store(f.player,noEnergy);cast(f,o);
            check(f.last(1211).s(0).equals("You must be wearing the master archaeologist's outfit and have the energy to fixate on an excavation.")&&f.last(1211).i(3)==1,"Exhausted outfit native warning popup");
            reset(f);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int child,int slot,int item,int packet){return false;}});clear(f);check(f.last(1211)==null,"Controller denial suppresses empty-clear popup");
            check(f.transport.unhandledFrameCount()==0,"All encrypted inputs mapped");
        }finally{World.removeObject(o);}
    }
}
