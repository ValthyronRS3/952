package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.client.Native950ProductionUiAcceptance.Fixture;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

public final class Native950FarmingCompostingAcceptance {
    static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Fixture f=new Fixture()){
            menus(f);patches(f);persistence(f);
        }return null;}).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler remains healthy");
        System.out.println("PASS: "+checks+" automatic composting checks, encrypted Compost/quantity/confirmation/refund/preferences, patch transitions and persistence");
    }
    static void settled(Fixture f){for(int i=0;i<5&&f.player.getNative950Dialogues().isOpen(1184);i++)f.response(1184,15);}
    static void response(Fixture f,int choice){f.response(1188,8+5*choice);settled(f);}
    static void count(Fixture f,long n){ByteBuf b=Unpooled.buffer(9);b.writeByte((120+f.clientCipher.getAsInt())&255);b.writeLong(n);f.send(b);settled(f);}
    static void compostMenu(Fixture f,NPC npc){ByteBuf b=Unpooled.buffer(4);b.writeByte((27+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(npc.getIndex()>>>8);b.writeByte(npc.getIndex()+128);f.send(b);f.run(2);settled(f);response(f,2);}
    static Native950FarmingComposting.State state(Fixture f){return Native950FarmingComposting.state(f.player);}
    static void setup(Fixture f,int tier,int paid,int stored){
        Native950FarmingComposting.State s=new Native950FarmingComposting.State();if(tier>=0)s.paid[tier]=paid;Native950FeatureState.put(f.player,190,Native950FarmingComposting.encode(s));
        Native950Leprechaun.Stock stock=new Native950Leprechaun.Stock();if(tier>=0)stock.counts[tier+1]=stored;Native950FeatureState.put(f.player,5,Native950Leprechaun.encode(stock));
    }
    static void menus(Fixture f)throws Exception {
        Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
        NPC npc=NPC.createNative950Diagnostic(3021,f.player.transform(1,0,0));World.addNative950Npc(npc);World.updateEntityRegion(npc);
        try{
            f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();
            check(Native950Leprechaun.ready(f.player,npc)&&"Compost".equals(npc.getNative950MenuOption(5)),"Published leprechaun Compost and reach");
            f.player.setMoneyPouchValue(10000);compostMenu(f,npc);check(f.player.getNative950Dialogues().isOpen(1188),"Encrypted Compost opens compost service");
            response(f,0);response(f,2);check(Native950BankHooks.inputActive(f.player),"Tier selection opens verified numeric input");
            count(f,3);check(state(f).paid[2]==0&&f.player.getMoneyPouchValue()==10000,"Quantity requires payment confirmation");
            response(f,0);check(state(f).paid[2]==3&&f.player.getMoneyPouchValue()==2500,"Confirmed ultra prepayment costs2500 each");
            compostMenu(f,npc);response(f,1);response(f,0);response(f,0);count(f,1);
            check(state(f).paid[2]==2&&f.player.getMoneyPouchValue()==5000,"Refund menu lists only paid ultracompost, returning exact unused cost");
            compostMenu(f,npc);response(f,3);response(f,1);check((state(f).mask&2)==0,"First page allotment toggle persisted");response(f,0);response(f,1);check((state(f).mask&2)!=0,"Toggle back on");response(f,0);response(f,4);response(f,2);check((state(f).mask&64)==0,"Second native page exposes miscellaneous patches");response(f,1);
            compostMenu(f,npc);response(f,0);response(f,0);count(f,Long.MAX_VALUE);check(state(f).paid[0]==0&&f.player.getMoneyPouchValue()==5000,"Oversized quantity refuses payment");
            response(f,0);count(f,2);response(f,1);check(state(f).paid[0]==0,"Payment cancellation preserves credits");
            compostMenu(f,npc);response(f,0);response(f,0);ByteBuf cancel=Unpooled.buffer(1);cancel.writeByte((11+f.clientCipher.getAsInt())&255);f.send(cancel);count(f,2);
            check(state(f).paid[0]==0&&!Native950BankHooks.inputActive(f.player),"Escaped prompt rejects late count");
            f.input.walking();compostMenu(f,npc);response(f,0);response(f,0);f.input.walking();count(f,2);
            check(state(f).paid[0]==0&&!Native950BankHooks.inputActive(f.player),"Closing conversation retires quantity callback");
            f.player.setMoneyPouchValue(250);f.give(995,750);f.run(2);
            check(Native950FarmingComposting.buy(f.player,npc,0,2,()->true)&&f.player.getMoneyPouchValue()==0&&f.amount(995)==0,"Prepay combines money pouch and backpack coins");
            check(!Native950FarmingComposting.buy(f.player,npc,0,60000,()->true)&&state(f).paid[0]==2,"Cap applies to resulting balance");
            f.player.setMoneyPouchValue(5000);byte[] before=Native950FeatureState.stored(f.player).get(190);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processMoneyPouch(){return false;}});
            check(!Native950FarmingComposting.buy(f.player,npc,1,1,()->true)&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(190))&&f.player.getMoneyPouchValue()==5000,"Payment veto preserves prepaid state");
            f.player.getControlerManager().forceStop();f.player.setMoneyPouchValue(Native950MoneyPouch.LIMIT);
            check(!Native950FarmingComposting.refund(f.player,npc,0,1,()->true)&&state(f).paid[0]==2,"Full coin pouch cannot destroy refundable credits");
            f.player.setMoneyPouchValue(0);check(Native950FarmingComposting.refund(f.player,npc,0,2,()->true)&&f.player.getMoneyPouchValue()==1000,"Refund entire regular pool");
        }finally{f.player.getControlerManager().forceStop();World.removeNative950Npc(npc);view.close();f.input.walking();}
    }
    static Native950Farming.Plot plot(Fixture f,int id){for(Native950Farming.Plot p:Native950Farming.snapshot(f.player))if(p.objectId==id)return p;throw new AssertionError("Missing patch");}
    static void empty(Fixture f,WorldObject o,boolean clear){Native950Farming.restore(f.player,Collections.singletonList(new Native950Farming.Plot(o.getId(),o.getX(),o.getY(),o.getPlane(),0,0,clear,0,0)));Native950Farming.refresh(f.player);f.drain();}
    static void patches(Fixture f){
        WorldObject o=Native950FarmingExtrasAcceptance.object(8550,3050,3307);Native950FarmingExtrasAcceptance.approach(f,o);f.level(Skills.FARMING,120);
        f.clear();f.give(5341,1);setup(f,2,3,3);empty(f,o,false);double xp=f.xp(Skills.FARMING);check(Native950Farming.rake(f.player,o),"Begin actual raking");f.run(12);
        check(plot(f,8550).compost==3&&state(f).paid[2]==2&&Native950Leprechaun.stored(f.player,4)==2,"Last weed applies ultra and consumes one supply+credit");
        check(f.xp(Skills.FARMING)-xp==12&&f.amount(1925)==0,"Auto service no composting XP or returned bucket");
        Native950Farming.rake(f.player,o);f.run(4);check(state(f).paid[2]==2,"Already clear patch does not consume another application");
        f.give(5318,3);f.give(5343,1);f.run(2);check(Native950Farming.plant(f.player,o,5318),"Plant composted potato");f.run(6);
        check(plot(f,8550).compost==3&&plot(f,8550).harvestRemaining==6&&state(f).paid[2]==2,"Plant inherits six ultra harvest lives without second payment");
        f.give(952,1);f.run(2);check(Native950Farming.clear(f.player,o),"Clear original growing crop");f.run(6);
        check(plot(f,8550).compost==3&&state(f).paid[2]==1&&Native950Leprechaun.stored(f.player,4)==1,"Clearing a crop auto-applies once");
        setup(f,2,4,0);empty(f,o,false);Native950Farming.rake(f.player,o);f.run(12);check(plot(f,8550).compost==0&&state(f).paid[2]==4,"Missing compost never spends prepaid credit");
        setup(f,2,4,4);Native950FarmingComposting.State s=state(f);s.mask&=~2;Native950FeatureState.put(f.player,190,Native950FarmingComposting.encode(s));empty(f,o,false);Native950Farming.rake(f.player,o);f.run(12);
        check(plot(f,8550).compost==0&&state(f).paid[2]==4&&Native950Leprechaun.stored(f.player,4)==4,"Disabled allotment category preserves both pools");
        setup(f,1,4,4);f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(31291));empty(f,o,false);Native950Farming.rake(f.player,o);f.run(12);
        check(plot(f,8550).compost==2&&state(f).paid[1]==4&&Native950Leprechaun.stored(f.player,3)==4,"Master cape provides free supercompost before paid super");
        setup(f,2,4,4);empty(f,o,false);Native950Farming.rake(f.player,o);f.run(12);
        check(plot(f,8550).compost==3&&state(f).paid[2]==3,"Paid ultra takes priority over free cape super");f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,null);
        setup(f,-1,0,0);empty(f,o,true);setup(f,2,4,4);f.give(5318,3);f.run(2);Native950Farming.plant(f.player,o,5318);f.run(6);
        check(plot(f,8550).compost==0&&state(f).paid[2]==4,"Prepayment made after clearing does not retroactively compost on planting");
        // SKILLS15 [[Weeds]]: a raked weed goes "to your inventory or the floor", so a full backpack no longer prevents the clearing
        // (the old check pinned the refusal); the cleared patch then spends one paid ultracompost as on any other clearing.
        f.clear();f.give(5341,1);f.give(1942,27);f.run(2);setup(f,2,4,4);empty(f,o,false);Native950FarmingSkills15.rakeRolls=b->0;Native950Farming.rake(f.player,o);f.run(12);Native950FarmingSkills15.rakeRolls=b->java.util.concurrent.ThreadLocalRandom.current().nextInt(b);
        check(plot(f,8550).cleared&&plot(f,8550).compost==3&&state(f).paid[2]==3&&Native950Leprechaun.stored(f.player,4)==3,"Full backpack: weeds fall to the floor, the patch clears and one paid ultracompost is spent");
        f.clear();WorldObject flower=Native950FarmingExtrasAcceptance.object(7847,3054,3307);Native950FarmingExtrasAcceptance.approach(f,flower);
        Native950Farming.Crop crop=Native950Farming.crop(5096);long now=System.currentTimeMillis();
        Native950Farming.Plot grown=new Native950Farming.Plot(7847,flower.getX(),flower.getY(),0,crop.seed,now-crop.growMillis-1000,true,0,1,(crop.cycles<<13)|(1<<6),now);
        Native950Farming.restore(f.player,Collections.singletonList(grown));Native950Farming.refresh(f.player);f.drain();setup(f,2,3,3);
        check(Native950Farming.harvest(f.player,flower),"Harvest grown flower");f.run(8);
        check(plot(f,7847).seedId==0&&plot(f,7847).compost==3&&state(f).paid[2]==2&&f.amount(crop.produce)==12,"Successful final harvest triggers service exactly once");
        Native950FarmingExtrasAcceptance.approach(f,o);f.clear();f.give(5341,1);f.run(2);
        Native950FeatureState.put(f.player,190,new byte[]{2,9});empty(f,o,false);Native950Farming.rake(f.player,o);f.run(12);
        check(plot(f,8550).compost==0&&Arrays.equals(new byte[]{2,9},Native950FeatureState.stored(f.player).get(190)),"Future service data preserved without grants");
    }
    static void persistence(Fixture f)throws Exception {
        setup(f,2,60000,123);Native950FarmingComposting.State s=state(f);s.mask=65;Native950FeatureState.put(f.player,190,Native950FarmingComposting.encode(s));Native950FeatureState.put(f.player,40001,new byte[]{8,4});
        byte[] saved=Native950FarmingComposting.encode(s);check(saved.length==8&&Native950FarmingComposting.decode(saved).paid[2]==60000,"Compact unsigned count cap roundtrip");
        check(Native950FarmingComposting.decode(new byte[]{1,0,0,0,0,(byte)255,(byte)255,127})==null&&Native950FarmingComposting.decode(new byte[]{1,0,0,0,0,0,0,(byte)128})==null,"Overflow count and unknown preference bits refused");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new DataOutputStream(bytes));Native950FeatureState.put(f.player,190,null);
        Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))).restore(f.player);
        check(state(f).paid[2]==60000&&state(f).mask==65&&Native950Leprechaun.stored(f.player,4)==123,"Character feature roundtrip retains separate credits and storage");
        f.player.reset(true);check(state(f).paid[2]==60000&&state(f).mask==65&&Arrays.equals(new byte[]{8,4},Native950FeatureState.stored(f.player).get(40001)),"Real death preserves credits/preferences/unknown fields");
    }
    static void check(boolean okay,String why){if(!okay)throw new AssertionError(why);checks++;}
}
