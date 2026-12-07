package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Encrypted Elder head operation and native720 pause responses, complete state/arrival checks. */
public final class Native950DivinationColonyTeleportAcceptance {
    static int checks;static long now=21000L*86400000L;static final WorldTile HOME=new WorldTile(3217,3258,0);
    static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Elder colony teleports: "+checks+" checks; native720 two pages, thirteen exact arrivals, levels/quest, independent daily allowance, v1-v4/relogin, stale/refused/replayed actions.");System.exit(0);
    }
    static void reset(Native950QuestTestFixture f){Native950DivinationOutfitTeleports.close(f.player);f.player.getControlerManager().forceStop();f.player.getActionManager().forceStop();f.player.unlock();f.player.setNextWorldTile(null);f.move(HOME.getX(),HOME.getY(),0);f.clearInventory();
        for(int i=0;i<15;i++)f.player.getEquipment().getItems().set(i,null);
        for(int id:Native950DivinationBoosts.OUTFIT[3])f.player.getEquipment().getItems().set(ItemDefinitions.getItemDefinitions(id).getEquipSlot(),new Item(id));
        Native950FeatureState.put(f.player,195,null);Native950QuestProgress.clear(f.player,10);f.level(Skills.DIVINATION,99);Native950ProductionHeadwear.clock=()->now;f.run(2);f.frames.clear();}
    static void open(Native950QuestTestFixture f){f.button(1462,31,2,Equipment.SLOT_HAT,35978);f.run(2);}
    static void choice(Native950QuestTestFixture f,int row){f.response(720,Native950DivinationOutfitTeleports.BUTTONS[row]);}
    static int used(Native950QuestTestFixture f){return Native950ProductionHeadwear.state(f.player).used[6];}
    static boolean scriptText(Native950QuestTestFixture f,int id,String text){for(Native950QuestTestFixture.Frame frame:f.frames)if(frame.kind==ServerPacket.RUNCLIENTSCRIPT&&Native950QuestTestFixture.be(frame.body,frame.body.length-4)==id
        &&new String(frame.body,java.nio.charset.StandardCharsets.ISO_8859_1).contains(text))return true;return false;}
    static void run()throws Exception{
        Native950DivinationOutfitTeleports.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("eldercol-a",HOME);
        try{
            reset(f);open(f);check(Native950InventionScreens.isOpen(f.player,720)&&f.opened(1477,736,720),"Native Elder menu mounts720");
            check(scriptText(f,10890,"Optimum colony")&&scriptText(f,10890,"Choose teleport destination (3 teleports remaining)."),"Native ten-option script carries Wiki title/options");
            check(Native950HunterMarkShopAcceptance.script(f,10893,1),"Native keyboard choices enabled");
            choice(f,9);check(Native950DivinationOutfitTeleports.view(f.player).page==1&&scriptText(f,10890,"Pale wisps, west of the Lumbridge Crater (lvl 1+)"),"More opens second page");
            choice(f,6);check(Native950DivinationOutfitTeleports.view(f.player).page==0,"Second More returns");choice(f,9);choice(f,5);check(Native950DivinationOutfitTeleports.view(f.player)==null&&used(f)==0&&HOME.matches(f.player),"Cancel closes with no use");
            open(f);f.button(720,18,1,-1,-1);check(Native950DivinationOutfitTeleports.view(f.player)==null&&used(f)==0,"Native X closes");
            for(int i=0;i<13;i++){
                reset(f);Native950QuestProgress.set(f.player,10,175,0);f.level(Skills.DIVINATION,Native950DivinationOutfitTeleports.COLONIES[i][0]);open(f);
                if(i<8)choice(f,i+1);else{choice(f,9);choice(f,i-8);}f.run(8);int[] row=Native950DivinationOutfitTeleports.COLONIES[i];
                check(new WorldTile(row[1],row[2],0).matches(f.player)&&used(f)==1&&!f.player.isLocked(),"Exact Wiki arrival and one use for colony "+i+" "+f.messages());
                f.response(720,Native950DivinationOutfitTeleports.BUTTONS[i<8?i+1:i-8]);f.run(2);check(used(f)==1,"Closed menu replay cannot spend again "+i);
            }
            reset(f);f.level(Skills.DIVINATION,75);check(Native950DivinationOutfitTeleports.optimum(f.player)==5,"Optimum skips locked Fate of Gods colony");open(f);choice(f,5);f.run(2);check(used(f)==0&&HOME.matches(f.player),"Explicit locked Elder selection rejected");choice(f,0);f.run(8);check(new WorldTile(3458,3544,0).matches(f.player),"Optimum chooses available lustrous75");
            reset(f);Native950QuestProgress.set(f.player,10,175,0);f.level(Skills.DIVINATION,75);check(Native950QuestRegistry.status(f.player,10)==2&&Native950DivinationOutfitTeleports.optimum(f.player)==4,"Fate of Gods saved completion175 unlocks Elder");
            reset(f);f.level(Skills.DIVINATION,94);f.player.getSkills().setLevelWithoutRefresh(Skills.DIVINATION,120);open(f);choice(f,1);f.run(2);check(HOME.matches(f.player)&&used(f)==0,"Boosted level cannot unlock incandescent");choice(f,0);f.run(8);check(new WorldTile(3319,2655,0).matches(f.player),"Optimum uses real level94");
            reset(f);f.player.getEquipment().getItems().set(Equipment.SLOT_CHEST,null);open(f);check(Native950DivinationOutfitTeleports.view(f.player)==null&&used(f)==0,"Incomplete outfit cannot open");
            reset(f);open(f);f.player.getEquipment().getItems().set(Equipment.SLOT_FEET,new Item(35982));choice(f,1);f.run(8);check(HOME.matches(f.player)&&used(f)==0,"Replacing exact outfit piece invalidates menu");
            reset(f);open(f);choice(f,1);f.player.getEquipment().getItems().set(Equipment.SLOT_CHEST,null);f.run(8);check(HOME.matches(f.player)&&used(f)==0&&!f.player.isLocked(),"Losing outfit during departure cancels without use");
            reset(f);f.player.getControlerManager().startControler(new Controller(){int calls;public void start(){}public boolean processItemTeleport(WorldTile to){return ++calls<2;}});open(f);choice(f,1);f.run(8);check(HOME.matches(f.player)&&used(f)==0&&!f.player.isLocked(),"Arrival controller veto preserves allowance");
            reset(f);f.player.getControlerManager().startControler(new Controller(){int calls;public void start(){}public boolean processItemTeleport(WorldTile to){if(++calls==2)Native950FeatureState.put(player,254,new byte[]{1});return true;}});open(f);choice(f,1);f.run(8);check(HOME.matches(f.player)&&used(f)==0,"Callback state replacement prevents teleport and preserves callback state");Native950FeatureState.put(f.player,254,null);
            reset(f);open(f);now+=86400000L;choice(f,1);f.run(8);check(HOME.matches(f.player)&&used(f)==0,"Midnight stale menu cannot spend next-day allowance");
            for(int version=1;version<=3;version++){reset(f);ByteBuffer b=ByteBuffer.allocate(version+8).put((byte)version).putInt(Native950ProductionHeadwear.day());for(int i=0;i<version+3;i++)b.put((byte)(i%4));Native950FeatureState.put(f.player,195,b.array());
                check(Native950ProductionHeadwear.state(f.player).used[6]==0&&Native950ProductionHeadwear.state(f.player).used[3]==3,"Legacy daily version "+version+" retained");}
            reset(f);Native950ProductionHeadwear.State daily=Native950ProductionHeadwear.state(f.player);daily.used[5]=3;Native950FeatureState.put(f.player,195,daily.encode());
            for(int i=1;i<=3;i++){open(f);choice(f,1);f.run(8);check(used(f)==i&&Native950ProductionHeadwear.state(f.player).used[5]==3,"Colony allowance independent from modified Diviner usage "+i);}
            open(f);check(Native950DivinationOutfitTeleports.view(f.player)==null&&used(f)==3,"Fourth colony trip refused");
            check(Native950FeatureState.stored(f.player).get(195).length==12&&Native950FeatureState.stored(f.player).get(195)[0]==4,"Colony usage writes append-only v4");
            f=f.relog("eldercol-b");check(used(f)==3&&Native950ProductionHeadwear.state(f.player).used[5]==3,"Real save/login retains both allowances");
            now+=86400000L;check(used(f)==0&&Native950ProductionHeadwear.state(f.player).used[5]==0,"UTC rollover resets both allowances");
            byte[] future=Native950ProductionHeadwear.state(f.player).encode();future[0]=5;Native950FeatureState.put(f.player,195,future);open(f);check(Native950DivinationOutfitTeleports.view(f.player)==null&&Arrays.equals(future,Native950FeatureState.stored(f.player).get(195)),"Future version remains untouched and unavailable");
        }finally{f.close();Native950ProductionHeadwear.clock=System::currentTimeMillis;}
    }
}
