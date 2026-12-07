package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Actual map121377, encrypted869 selectors and the shared native1477:897 dropdown. */
public final class Native950PofAdvertisementUiAcceptance {
    static int checks;
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS farm advertisement board: "+checks+" checks;869 buyer cards, exact enums/dropdowns, next-reset adverts, both real maps, stale/controller/save guards");System.exit(0);
    }
    static Native950PofState state(Native950QuestTestFixture f){return Native950PofState.of(f.player);}
    static void open(Native950QuestTestFixture f,WorldObject o){f.input.walking();f.approach(o);f.frames.clear();f.objectClick(o,1,o.getId());f.run(3);check(Native950PofAdvertisementUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,869),"Real board opens869 at "+o);check(!f.player.getNative950Dialogues().isOpen(),"Board does not open chat choices");}
    static void drop(Native950QuestTestFixture f,int row){f.button(869,Native950PofAdvertisementUi.BUTTONS[row],1,-1,-1);check(Native950PofAdvertisementUi.view(f.player).dropdown==row,"Authored row dropdown "+row);}
    static void choose(Native950QuestTestFixture f,int row,int key){drop(f,row);f.button(1477,897,1,key,-1);}
    static void run()throws Exception{
        Native950PofAdvertisementUi.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("advertboard",new WorldTile(2638,3348,0));
        try{
            WorldObject manor=Native950FarmingExtrasAcceptance.object(121377,2639,3348),ranch=Native950FarmingExtrasAcceptance.object(121377,5209,2380);
            check(Native950PofAdvertisementUi.farm(manor)==0&&Native950PofAdvertisementUi.farm(ranch)==1,"Both authored maps");
            check(!Native950PofAdvertisementUi.accepts(new WorldObject(121377,10,2,2640,3348,0),1)&&!Native950PofAdvertisementUi.accepts(manor,2),"Wrong map/option refused");
            f.approach(manor);f.objectClick(manor,1,121377);f.run(3);check(Native950PofAdvertisementUi.view(f.player)==null,"Tutorial gate before earned farm");
            Native950PofState s=state(f);s.tutorial=Native950PofTutorial.DONE;Native950Pof.commit(f.player,s);open(f,manor);
            check(Native950FarmingBinUiAcceptance.script(f,16115,1),"Native Manor card initializer");
            f.frames.clear();Native950PofAdvertisementUi.render(f.player,Native950PofAdvertisementUi.view(f.player),false);f.drain();
            int shownId=Native950PofAdvertisementUi.npc(0,s.buyerSpecies[0]);
            String time=Native950PofAdvertisementUi.duration(Native950PofAdvertisementUi.remaining(0,Native950Pof.now()));
            check(Native950FarmingBinUiAcceptance.script(f,16120,1,shownId,-1,com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(shownId).name,Native950PofData.species(s.buyerSpecies[0]).plural,0,12,time,0),"Actual buyer portrait/name/wanted species/zero purchases/quota/reset card payload");
            f.frames.clear();Native950PofAdvertisementUi.render(f.player,Native950PofAdvertisementUi.view(f.player),true);f.drain();
            for(int row=0;row<3;row++)check(Native950FarmingBinUiAcceptance.script(f,10428,(869<<16)|(Native950PofAdvertisementUi.BUTTONS[row]-1),(869<<16)|Native950PofAdvertisementUi.BUTTONS[row],16524+row*2,-1,"Select an option",0,0),"Actual species dropdown enum "+row);
            int species=s.buyerSpecies[0],left=s.buyerLeft[0],breed=s.buyerBreed[0],trait=s.buyerTrait[0];long period=s.buyerPeriod[0];
            choose(f,0,1);check(s.advertised[0]==1,"Chickens selected through root dropdown");
            check(s.buyerSpecies[0]==species&&s.buyerLeft[0]==left&&s.buyerBreed[0]==breed&&s.buyerTrait[0]==trait&&s.buyerPeriod[0]==period,"Advert does not immediately replace untouched buyer or reroll preferences");
            f.button(1477,897,1,3,-1);check(s.advertised[0]==1,"Replayed dropdown row has no authority");
            choose(f,1,3);choose(f,2,2);check(s.advertised[1]==6&&s.advertised[2]==8,"Medium/large enum mapping");
            drop(f,0);f.run(5);f.button(1477,897,1,3,-1);check(s.advertised[0]==3,"Natural farm/timer tick does not invalidate an unchanged buyer choice");
            drop(f,0);f.button(1477,897,1,8,-1);check(s.advertised[0]==3,"Out-of-range selection refused");
            drop(f,0);f.button(1477,897,2,2,-1);check(s.advertised[0]==3,"Wrong option refused");f.button(1477,897,1,2,123);check(s.advertised[0]==3,"Injected item refused");
            f.button(869,7,1,-1,-1);check(Native950PofAdvertisementUi.view(f.player)==null&&!Native950InventionScreens.isOpen(f.player,869),"Authored X closes board");
            open(f,ranch);check(Native950FarmingBinUiAcceptance.script(f,16115,2),"Native Ranch card initializer");
            choose(f,0,2);choose(f,1,2);choose(f,2,10);check(s.advertised[3]==24&&s.advertised[4]==13&&s.advertised[5]==23,"Ranch exact Salamander/Varanusaur/Pavosaurus enum mappings");
            choose(f,1,0);check(s.advertised[4]==0,"No advert restores word-of-mouth policy");
            int remainder=s.buyerLeft[5];s.buyerLeft[5]=0;f.frames.clear();Native950PofAdvertisementUi.render(f.player,Native950PofAdvertisementUi.view(f.player),false);f.drain();int hidden=Native950PofAdvertisementUi.npc(5,s.buyerSpecies[5]);time=Native950PofAdvertisementUi.duration(Native950PofAdvertisementUi.remaining(5,Native950Pof.now()));
            check(Native950FarmingBinUiAcceptance.script(f,16120,3,hidden,-1,com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(hidden).name,Native950PofData.species(s.buyerSpecies[5]).plural,6,6,time,2),"Exhausted buyer card has full purchases and native Arriving in mode");s.buyerLeft[5]=remainder;
            int[] saved=s.advertised.clone();f=f.relog("advertreload");s=state(f);check(Arrays.equals(saved,s.advertised),"All six choices preserved by actual character save");open(f,ranch);
            check(Native950FarmingBinUiAcceptance.script(f,10428,(869<<16)|9,(869<<16)|10,16534,-1,"Select an option",10,0),"Saved selection is highlighted in native control");
            f.input.walking();check(Native950PofAdvertisementUi.view(f.player)==null,"Walking cancels board/dropdown authority");f.button(1477,897,1,1,-1);check(s.advertised[5]==23,"Late selection after close cannot mutate farm");
            open(f,manor);drop(f,0);s.buyerLeft[0]--;f.button(1477,897,1,2,-1);check(s.advertised[0]==3,"Buyer changed while dropdown open refuses stale selection");
            for(int mode=0;mode<6;mode++){
                f.input.walking();f.player.getControlerManager().forceStop();final int m=mode;final Native950QuestTestFixture active=f;
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int face,int component,int slot,int item,int packet){if(face!=1477||component!=897)return true;if(m==0)return false;if(m==1)Native950PofAdvertisementUi.close(player);if(m==2)player.setLocation(new WorldTile(player.getX()+2,player.getY(),0));if(m==3)player.getControlerManager().forceStop();if(m==4)Native950FeatureState.put(player,234,new byte[]{7});if(m==5)state(active).beans++;return true;}});
                open(f,manor);int old=s.advertised[0];choose(f,0,old==1?2:1);check(s.advertised[0]==old,"Controller callback mutation denied without losing state "+mode);
            }
            f.input.walking();f.player.getControlerManager().forceStop();open(f,manor);drop(f,0);byte[] valid=Native950FeatureState.stored(f.player).get(70);Native950FeatureState.put(f.player,70,new byte[]{99,3});f.button(1477,897,1,1,-1);check(Arrays.equals(Native950FeatureState.stored(f.player).get(70),new byte[]{99,3})&&s.advertised[0]==3,"Future farm state preserved without rewriting advert");Native950FeatureState.put(f.player,70,valid);
            long beforeOffset=Native950Pof.clockOffset;try{long now=Native950Pof.now();Native950Pof.clockOffset+=Native950PofAdvertisementUi.remaining(0,now)+1;Native950PofFarm.refreshBuyers(s,Native950Pof.now(),Native950Pof.random);check(s.buyerSpecies[0]==3&&s.buyerLeft[0]>=12,"Advertisement activates at next legitimate daily reset");}finally{Native950Pof.clockOffset=beforeOffset;}
            check(Native950PofAdvertisementUi.remaining(0,86400000L-1)==1&&Native950PofAdvertisementUi.remaining(0,86400000L)==86400000L,"UTC reset countdown boundary");
            open(f,manor);drop(f,0);Native950InventionScreens.openCentral(f.player,848,512,300);f.drain();f.frames.clear();f.button(1477,897,1,1,-1);check(Native950PofAdvertisementUi.view(f.player)==null&&Native950InventionScreens.isOpen(f.player,848)&&!Native950FarmingBinUiAcceptance.script(f,10444),"Replaced board neither consumes nor closes another screen's global dropdown");
            f.button(1477,897,1,0,-1);check(s.advertised[0]==3,"Unowned global dropdown cannot change board preferences");
        }finally{f.close();}
    }
}
