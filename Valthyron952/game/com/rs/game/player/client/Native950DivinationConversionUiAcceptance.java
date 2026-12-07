package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.divination.MemoryInfo;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real encrypted rift/buttons, authoritative saved mode, and conversion after a harvesting boost expires. */
public final class Native950DivinationConversionUiAcceptance {
    static int checks;
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS native Memory Conversion: "+checks+" checks;13 colonies, three defaults, actual conversion, expired boosts, relog and stale controls");System.exit(0);
    }
    static void open(Native950QuestTestFixture f,WorldObject o){f.objectClick(o,2,o.getId());f.run(2);check(Native950DivinationConversionUi.view(f.player)!=null&&Native950InventionScreens.isOpen(f.player,131),"Configure opens native131");check(!f.player.getNative950Dialogues().isOpen(1188),"Configure has no dialogue substitute");}
    static void click(Native950QuestTestFixture f,int component){f.button(131,component,1,-1,-1);}
    static void run()throws Exception{
        Native950DivinationConversionUi.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("memory-ui",new WorldTile(3122,3215,0));WorldObject object=null;
        try{
            for(Native950Divination.Colony colony:Native950Divination.colonies()){
                object=colony.rift();World.getRegion(object.getRegionId(),true);World.spawnObject(object);f.move(colony.standing().getX(),colony.standing().getY(),colony.standing().getPlane());
                open(f,object);check(Native950HunterMarkShopAcceptance.script(f,356),"Native refresh script");click(f,8);check(Native950DivinationConversionUi.view(f.player)==null,"Native X closes");World.removeObject(object);object=null;
            }
            object=Native950Divination.colonies().get(0).rift();World.spawnObject(object);f.approach(object);f.level(Skills.DIVINATION,1);
            int[] components={10,13,16},modes={2,0,1};
            for(int n=0;n<3;n++){
                f.clearInventory();f.give(MemoryInfo.PALE.getMemoryId(),1);f.give(MemoryInfo.PALE.getEnergyId(),10);double xp=f.xp(Skills.DIVINATION);
                open(f,object);click(f,components[n]);f.run(5);
                check(Native950DivinationConversionUi.selected(f.player)==modes[n]&&f.player.getVarsManager().getBitValue(40524)==modes[n],"Native default and highlight "+n);
                check(f.amount(MemoryInfo.PALE.getMemoryId())==1&&f.amount(MemoryInfo.PALE.getEnergyId())==10&&f.xp(Skills.DIVINATION)==xp,"Configure never converts "+n);
                check(Native950InventionScreens.isOpen(f.player,131),"Selection retains the authored selector "+n);
                String popup=n==0?"You will now convert<br>memories into energy.":n==1?"You will now convert<br>memories into XP, and keep<br>energy.":"You will now convert<br>memories and energy into<br>XP.";
                check(Native950FarmingBinUiAcceptance.script(f,7774,"<col=00ff00>"+popup,(131<<16)|components[n],-1,0),"Native transient confirmation "+n);
                click(f,8);f.objectClick(object,1,object.getId());f.run(5);
                check(f.amount(MemoryInfo.PALE.getMemoryId())==0&&f.xp(Skills.DIVINATION)>xp,"Convert uses saved mode "+n);
                check(n==0?f.amount(MemoryInfo.PALE.getEnergyId())>10:f.amount(MemoryInfo.PALE.getEnergyId())==(n==2?5:10),"Energy debit/output "+n);
            }
            f.clearInventory();open(f,object);click(f,10);check(Native950DivinationConversionUi.selected(f.player)==2,"Empty backpack can configure");
            for(int bad:new int[]{9,11,12,14,15,17}){click(f,bad);check(Native950DivinationConversionUi.selected(f.player)==2,"Decoration cannot change mode "+bad);}
            f.button(131,13,2,-1,-1);f.button(131,13,1,0,-1);f.button(131,13,1,-1,29384);check(Native950DivinationConversionUi.selected(f.player)==2,"Wrong action/slot/item refused");
            f.input.walking();click(f,13);check(Native950DivinationConversionUi.view(f.player)==null&&Native950DivinationConversionUi.selected(f.player)==2,"Stale walking click refused");
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int i,int c,int s,int item,int packet){return false;}});
            open(f,object);click(f,13);check(Native950DivinationConversionUi.selected(f.player)==2,"Controller veto preserves mode");Native950DivinationConversionUi.close(f.player);f.player.getControlerManager().forceStop();
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int i,int c,int s,int item,int packet){Native950DivinationConversionUi.close(player);return true;}});
            open(f,object);click(f,13);check(Native950DivinationConversionUi.selected(f.player)==2,"Callback closure preserves mode");f.player.getControlerManager().forceStop();
            Native950FeatureState before=Native950FeatureState.stored(f.player);Native950FeatureState full=before.with(208,null);
            for(int t=60000;t<60500;t++){try{full=full.with(t,new byte[]{1});}catch(IllegalArgumentException limit){break;}}
            full.commit(f.player);open(f,object);click(f,10);check(Native950FeatureState.stored(f.player).get(208)==null,"Full envelope cannot claim saved preference");Native950DivinationConversionUi.close(f.player);before.commit(f.player);
            for(byte[] bad:new byte[][]{{2,0},{1,3},{1},{1,0,0}}){Native950FeatureState.put(f.player,208,bad);Native950DivinationConversionUi.open(f.player,object);check(Native950DivinationConversionUi.view(f.player)==null&&Arrays.equals(bad,Native950FeatureState.stored(f.player).get(208)),"Future/malformed mode preserved and refused");}before.commit(f.player);
            f=f.relog("memory-save");check(Native950DivinationConversionUi.selected(f.player)==2,"Native saved mode survives real relog");f.approach(object);open(f,object);click(f,13);click(f,8);
            for(MemoryInfo info:MemoryInfo.values()){
                f.clearInventory();f.level(Skills.DIVINATION,1);f.give(info.getMemoryId(),1);double xp=f.xp(Skills.DIVINATION);f.objectClick(object,1,object.getId());f.run(5);
                check(f.amount(info.getMemoryId())==0&&f.xp(Skills.DIVINATION)>xp,"No conversion level gate for "+info);
            }
            f.clearInventory();f.level(Skills.DIVINATION,1);f.give(MemoryInfo.INCANDESCENT.getMemoryId(),1);open(f,object);click(f,16);click(f,8);double xp=f.xp(Skills.DIVINATION);f.objectClick(object,1,object.getId());f.run(5);
            check(f.amount(MemoryInfo.INCANDESCENT.getMemoryId())==0&&f.xp(Skills.DIVINATION)>xp,"Enhanced mode with no energy still converts");
        }finally{if(object!=null)World.removeObject(object);f.close();}
    }
}
