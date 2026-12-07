package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.*;
import java.nio.file.Paths;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real native Facet,250 saved steps, one XP per four ticks and exact selected-item custody. */
public final class Native950CraftingMoonstoneAcceptance {
    static int checks;static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    static void setup(Native950ProductionUiAcceptance.Fixture f){f.clear();f.level(Skills.CRAFTING,90);f.give(57460,1);f.run(2);}
    static Item item(Native950ProductionUiAcceptance.Fixture f){return f.player.getInventory().getItem(f.slot(57460));}
    static void start(Native950ProductionUiAcceptance.Fixture f){f.run(2);f.button(57460,1);check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==57461&&f.menu().maximumQuantity()==1,"Actual moonstone native Facet card and one project");f.choose(0);f.choose(0);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950CraftingBowProjects.verify();
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            setup(f);check(!Native950FletchingMasterwork.unlocked(f.player),"Fixture has no unrelated bow achievement");double xp=f.xp(Skills.CRAFTING);start(f);f.run(3);
            check(f.xp(Skills.CRAFTING)==xp&&Native950CraftingBowProjects.progress(item(f))==0&&f.amount(57461)==0,"No immediate or three-tick completion");f.run(1);
            check(f.xp(Skills.CRAFTING)==xp+1&&Native950CraftingBowProjects.progress(item(f))==1,"First exact four-tick step awards one XP");
            f.run(396);check(f.xp(Skills.CRAFTING)==xp+100&&Native950CraftingBowProjects.progress(item(f))==100,"Hundred points after400ticks");f.input.walking();f.run(8);check(f.xp(Skills.CRAFTING)==xp+100,"Interruption awards no more progress");
            Item copy=Native950ItemState.decode(Native950ItemState.capture(item(f)).encode()).materialize(57460,1);check(Native950CraftingBowProjects.progress(copy)==100,"Actual item codec retains exact partial progress");
            f.player.getInventory().items.set(f.slot(57460),copy);Native950Containers c=Native950Skilling.containers(f.player);check(c.deposit(f.slot(57460),57460,1).moved==1,"Progressed moonstone deposits");int bank=-1;for(int n=0;n<f.player.getBank().bankTabs[0].length;n++)if(f.player.getBank().bankTabs[0][n].getId()==57460)bank=n;
            check(bank>=0&&c.withdraw(bank,57460,1).moved==1&&Native950ItemState.same(copy,item(f)),"Withdrawal preserves typed identity and progress");
            List<Native950Packets.Packet> packets=new ArrayList<>();f.channel.pipeline().addLast("moon-wire",new ChannelOutboundHandlerAdapter(){public void write(ChannelHandlerContext ctx,Object msg,ChannelPromise promise)throws Exception{if(msg instanceof Native950Packets.Packet)packets.add((Native950Packets.Packet)msg);super.write(ctx,msg,promise);}});
            Method send=Native950Interactions.class.getDeclaredMethod("sendInventory");send.setAccessible(true);send.invoke(f.input);f.drain();Method last=Native950ItemVariablesAcceptance.class.getDeclaredMethod("last",List.class,int.class);last.setAccessible(true);
            @SuppressWarnings("unchecked") Map<Integer,int[]> wire=(Map<Integer,int[]>)last.invoke(null,packets,93);check(Arrays.equals(wire.get(f.slot(57460)),new int[]{0,100}),"Real950 inventory wire contains native55926 progress");
            while(f.player.getInventory().getFreeSlots()>0)f.give(1511,1);start(f);f.run(599);check(f.amount(57461)==0&&Native950CraftingBowProjects.progress(item(f))==249,"No early final product");f.run(1);
            check(f.amount(57461)==1&&f.amount(57460)==0&&f.xp(Skills.CRAFTING)==xp+250,"Exact1000ticks total250XP one faceted output");check(f.player.getInventory().getFreeSlots()==0&&Native950ItemState.capture(f.player.getInventory().getItem(f.slot(57461))).isEmpty(),"Full backpack final replacement is ordinary output");
            setup(f);f.level(Skills.CRAFTING,89);f.button(57460,1);check(f.menu().isNativeOpen()&&f.menu().maximumQuantity()==0,"Base89 current89 refuses");f.input.walking();f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,90);start(f);f.run(4);check(Native950CraftingBowProjects.progress(item(f))==1,"Boosted90 accepted without unrelated achievement");
            f.input.walking();f.player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,89);check(!Native950Crafting.startInventory(f.player,Native950MasterworkBowCorrectionsAcceptance.recipe(57461),1),"Drained partial cannot resume");
            setup(f);f.give(57460,1);f.run(2);int first=f.slot(57460),second=first+1;Item original=f.player.getInventory().getItem(first);f.nativeButton(1473,5,second,57460);f.choose(0);f.choose(0);f.run(4);
            check(f.player.getInventory().getItem(first)==original&&Native950CraftingBowProjects.progress(original)==0&&Native950CraftingBowProjects.progress(f.player.getInventory().getItem(second))==1,"Exact second clicked moonstone advances");
            setup(f);f.button(57460,1);f.player.getInventory().items.set(f.slot(57460),new Item(57460));f.choose(0);f.choose(0);f.run(4);check(Native950CraftingBowProjects.progress(item(f))==0,"Lookalike native selection cannot inherit action");
            setup(f);int slot=f.slot(57460);Native950CraftingBowProjects.open(f.player,slot,()->f.player.getInventory().items.set(slot,new Item(57460)));check(!f.menu().isOpen(),"Pre-cleanup selected identity preserved");
            for(int mode=0;mode<8;mode++){
                setup(f);final int m=mode;double before=f.xp(Skills.CRAFTING);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(m==0)return false;if(m==1)player.getInventory().items.set(f.slot(57460),new Item(57460));if(m==2)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));if(m==3)player.getSkills().setLevelWithoutRefresh(Skills.CRAFTING,89);if(m==4)item(f).setCharges(7);if(m==5)player.getActionManager().forceStop();if(m==6)player.getActionManager().setAction(new Native950CraftingBowProjectsAcceptance.Replacement());if(m==7)player.getControlerManager().removeControlerWithoutCheck();return true;}});
                start(f);f.run(4);check(f.amount(57461)==0&&f.xp(Skills.CRAFTING)==before,"Callback veto/state/environment/action conserves moonstone XP "+mode);if(mode==6)check(f.player.getActionManager().getAction() instanceof Native950CraftingBowProjectsAcceptance.Replacement,"Replacement action retained");f.player.getControlerManager().removeControlerWithoutCheck();
            }
            setup(f);item(f).setCharges(7);item(f).generateUUID();f.button(57460,1);check(f.menu().maximumQuantity()==0&&Native950ItemVariables.of(item(f)).length==0,"Malformed item is not a new or progressed moonstone");
            check(Native950ItemVariables.of(new Item(1511)).length==0,"Unrelated items remain unchanged");
        }return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" saved moonstone Facet/native/timing/XP/custody checks");
    }
}
