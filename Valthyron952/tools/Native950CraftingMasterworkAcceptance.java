package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Both achievements are earned through actual Design/Draft/Craft, not supplied finished items. */
public final class Native950CraftingMasterworkAcceptance {
    private static int checks;private static byte[] earned;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}projection();return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: earned Crafting masterwork "+checks+" checks");
    }
    static void earned(Native950ProductionUiAcceptance.Fixture f) {
        java.util.function.LongSupplier clock=Native950Tailoring.clock;Native950Tailoring.clock=()->100000L;
        try {for(int id:Native950CraftingMasterwork.PRODUCTS)upgrade(f,id);}finally{Native950Tailoring.clock=clock;}
        check(Native950CraftingMasterwork.bits(f.player)==1023,"Both achievements earned from all ten actual upgrades");f.clear();
    }
    private static void upgrade(Native950ProductionUiAcceptance.Fixture f,int id) {
        f.clear();f.level(Skills.CRAFTING,110);Native950Tailoring.Product product=Native950Tailoring.products().get(id);
        for(Item input:product.inputs)f.give(input.getId(),input.getAmount());if(product.thread>0)f.give(1734,product.thread);
        f.run(2);int before=Native950CraftingMasterwork.bits(f.player);double xp=f.xp(Skills.CRAFTING);
        WorldObject pattern=f.station(Native950Tailoring.PATTERN_TABLE);f.object(pattern,1);f.run(2);
        check(f.menu().isNativeOpen(),"Native Design for earned upgrade "+id);
        try{java.lang.reflect.Method select=Native950TailoringUiAcceptance.class.getDeclaredMethod("select",Native950ProductionUiAcceptance.Fixture.class,int.class);select.setAccessible(true);select.invoke(null,f,id);}catch(ReflectiveOperationException e){throw new AssertionError(e);}
        f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(4);
        check(Native950CraftingMasterwork.bits(f.player)==before&&f.amount(product.draft)==1,"Design alone grants no earned flag "+id);
        WorldObject drafting=f.station(Native950Tailoring.DRAFTING_TABLE);f.object(drafting,1);f.run(2);
        for(int tick=0;tick<product.progress*2&&f.amount(product.draft)>0;tick++)f.run(1);
        check(f.amount(product.unfinished)==1&&Native950CraftingMasterwork.bits(f.player)==before,"Drafting alone grants no earned flag "+id+" draft="+product.draft+":"+f.amount(product.draft)+" unfinished="+product.unfinished+":"+f.amount(product.unfinished)+" bits="+Native950CraftingMasterwork.bits(f.player)+" action="+f.player.getActionManager().getAction()+" progress="+(f.amount(product.draft)>0?Native950Tailoring.progress(f.player.getInventory().getItem(f.slot(product.draft))):-1)+" delay="+f.player.getActionManager().getActionDelay()+" target="+product.progress);
        WorldObject dummy=f.station(Native950Tailoring.DUMMY);f.object(dummy,1);f.run(2);
        for(int tick=0;tick<product.progress*2&&f.amount(id)==0;tick++)f.run(1);
        check(f.amount(id)==1&&Native950CraftingMasterwork.bits(f.player)==(before|Native950CraftingMasterwork.bit(id)),"Successful +5 receipt grants exact flag "+id);
        check(Math.abs(f.xp(Skills.CRAFTING)-xp-product.xp)<0.001&&f.amount(1734)==0,"Full upgrade preserves exact proportional XP and thread "+id);
    }
    private static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception {
        check(Native950CraftingMasterwork.bits(f.player)==0,"Old profile begins without earned ownership assumptions");
        for(int id:Native950CraftingMasterwork.PRODUCTS)f.give(id,1);
        Native950CraftingMasterwork.publish(f.player);check(Native950CraftingMasterwork.bits(f.player)==0,"Merely owning both completed sets grants nothing");f.clear();
        int gated=0;for(Native950Production.Recipe recipe:Native950Crafting.recipes())if(Native950CraftingMasterwork.requirement(recipe)!=0){
            check(recipe.gated(),"Ordinary material uses earned native requirement "+recipe.label);gated++;
        }check(gated>=4,"Masterwork material rows are gated");
        Native950Tailoring.Product magic=Native950Tailoring.products().get(59104);
        f.level(Skills.CRAFTING,110);for(Item input:magic.inputs)f.give(input.getId(),input.getAmount());
        check(Native950Tailoring.designRefusal(f.player,magic).contains("Ancestral"),"Completed armour materials cannot bypass earned design permission");
        earned(f);earned=Native950FeatureState.stored(f.player).get(212);
        byte[] unknown={9,8,7};Native950FeatureState.put(f.player,65000,unknown);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new DataOutputStream(bytes));
        Native950FeatureState restored=Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        check(Arrays.equals(restored.get(212),earned)&&Arrays.equals(restored.get(65000),unknown),"Earned and unrelated bounded saved fields round-trip");
        for(int mode=0;mode<4;mode++) {
            f.clear();Native950FeatureState.put(f.player,212,Native950CraftingMasterwork.encode(0));f.level(Skills.CRAFTING,110);
            Native950Tailoring.Product product=Native950Tailoring.products().get(59036);f.give(product.unfinished,1);f.give(1734,1000);
            Item item=f.player.getInventory().getItem(f.slot(product.unfinished));item.setCharges(Native950Tailoring.pack(product.id,0,product.progress-20));item.generateUUID();f.run(2);
            WorldObject dummy=f.station(Native950Tailoring.DUMMY);f.object(dummy,1);f.run(2);final int test=mode;
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){
                if(test==0)return false;if(test==1)Native950FeatureState.put(player,212,new byte[]{2,0,0});
                if(test==2)Native950FeatureState.put(player,65001,new byte[]{3});
                if(test==3)player.getActionManager().forceStop();return true;}});
            double xp=f.xp(Skills.CRAFTING);f.run(5);
            check(f.amount(product.id)==0&&f.xp(Skills.CRAFTING)==xp&&Native950CraftingMasterwork.bits(f.player)==0,"Callback cannot grant product, XP or achievement "+mode);
            if(mode==1)check(Arrays.equals(Native950FeatureState.stored(f.player).get(212),new byte[]{2,0,0}),"Unknown replacement state is retained");
            if(mode==2)check(Arrays.equals(Native950FeatureState.stored(f.player).get(65001),new byte[]{3}),"Refusal preserves callback's unrelated feature update");
            f.player.getControlerManager().removeControlerWithoutCheck();
        }
        f.clear();Native950FeatureState.put(f.player,212,earned);Native950Production.Recipe material=null;
        for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced()[0].getId()==59083)material=r;
        check(material!=null,"Existing ordinary masterwork-thread row");
        for(int mode=0;mode<2;mode++){
            f.clear();Native950FeatureState.put(f.player,212,earned);f.level(Skills.CRAFTING,110);for(Item input:material.consumed())f.give(input.getId(),input.getAmount());for(int tool:material.tools())f.give(tool,1);
            final int test=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){if(test==0)Native950FeatureState.put(player,212,Native950CraftingMasterwork.encode(0));return true;}});
            double xp=f.xp(Skills.CRAFTING);boolean success=material.complete(f.player);
            check(success==(mode==1)&&f.amount(59083)==(mode==1?material.produced()[0].getAmount():0),"Ordinary material rechecks earned permission at commit "+mode);
            if(mode==0)check(f.xp(Skills.CRAFTING)==xp&&f.amount(material.consumed()[0].getId())==material.consumed()[0].getAmount(),"Revoked permission preserves ingredients and XP");
            f.player.getControlerManager().removeControlerWithoutCheck();
        }
        f.clear();Native950FeatureState full=Native950FeatureState.EMPTY;for(int tag=1000;tag<1128;tag++)full=full.with(tag,new byte[]{1});full.commit(f.player);
        f.level(Skills.CRAFTING,110);Native950Tailoring.Product blocked=Native950Tailoring.products().get(59036);f.give(blocked.unfinished,1);f.give(1734,1000);
        Item blockedItem=f.player.getInventory().getItem(f.slot(blocked.unfinished));blockedItem.setCharges(Native950Tailoring.pack(blocked.id,0,blocked.progress-20));blockedItem.generateUUID();f.run(2);
        WorldObject blockedDummy=f.station(Native950Tailoring.DUMMY);f.object(blockedDummy,1);double blockedXp=f.xp(Skills.CRAFTING);f.run(8);
        check(f.amount(blocked.id)==0&&f.amount(1734)==1000&&f.xp(Skills.CRAFTING)==blockedXp&&Native950FeatureState.stored(f.player)==full,"Full saved envelope refuses before item, thread or XP commit");
        Native950FeatureState.EMPTY.commit(f.player);
        for(byte[] raw:new byte[][]{{},{0},{1},{1,4,0}}){Native950FeatureState state=Native950FeatureState.EMPTY.with(212,raw);bytes=new ByteArrayOutputStream();state.encode(new DataOutputStream(bytes));boolean refused=false;
            try{Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));}catch(IOException expected){refused=true;}check(refused,"Malformed known saved achievement refuses full login");}
        byte[] future={2,88,99};Native950FeatureState state=Native950FeatureState.EMPTY.with(212,future).with(65001,unknown);bytes=new ByteArrayOutputStream();state.encode(new DataOutputStream(bytes));
        state=Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));state.commit(f.player);
        check(Arrays.equals(state.get(212),future)&&Native950CraftingMasterwork.bits(f.player)==0&&Native950CraftingMasterwork.prepare(f.player,59036)==null,"Opaque future version retained and safely locked");
    }
    private static void projection()throws Exception {
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("craft-earned",new WorldTile(3217,3258,0))) {
            int siblings=(1<<25)|3;f.player.getVarsManager().setVar(12230,siblings|4092);Native950CraftingMasterwork.publish(f.player);f.drain();
            check(f.varps.get(12230)==siblings,"Absent flags clear only parent bits2 through11");
            for(int n=0;n<10;n++){Native950FeatureState.put(f.player,212,Native950CraftingMasterwork.encode(1<<n));Native950CraftingMasterwork.publish(f.player);f.drain();
                check(f.varps.get(12230)==(siblings|(1<<(n+2))),"Actual native parent packet flag "+n);
                for(int k=0;k<10;k++)check(f.player.getVarsManager().getBitValue(k<5?58098+k:60840+k-5)==(k==n?1:0),"Authored achievement component order "+n+":"+k);
            }
            Native950FeatureState.put(f.player,212,earned);
            try(Native950QuestTestFixture next=f.relog("craft-relog")){
                check(Native950CraftingMasterwork.unlocked(next.player,323)&&Native950CraftingMasterwork.unlocked(next.player,324),"Actual character checkpoint retains both earned unlocks");
                next.player.getVarsManager().setVar(12230,3);Native950AchievementsUi ui=new Native950AchievementsUi(next.player,next.channel);ui.opened(0,4);next.drain();
                check(next.varps.get(12230)==4095,"Actual achievement browser publishes saved completion flags");ui.closed(0,4);
            }
        }
    }
    private static void check(boolean value,String text){checks++;if(!value)throw new AssertionError(text);}
}
