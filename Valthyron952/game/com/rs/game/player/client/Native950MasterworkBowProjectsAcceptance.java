package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** All nine real inventory options/Make-X cards, timed progress, saved custody, and final bow. */
public final class Native950MasterworkBowProjectsAcceptance {
    static int checks;
    static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
    static void supplies(Native950ProductionUiAcceptance.Fixture f,Native950MasterworkBowProjects.Row r){f.clear();f.level(Skills.FLETCHING,110);f.level(Skills.MAGIC,90);f.give(r.source,1);if(r.extra>0)f.give(r.extra,1);if(r.tool>0)f.give(r.tool,1);f.run(2);}
    static Item source(Native950ProductionUiAcceptance.Fixture f,Native950MasterworkBowProjects.Row r){return f.player.getInventory().getItem(f.slot(r.source));}
    static void open(Native950ProductionUiAcceptance.Fixture f,Native950MasterworkBowProjects.Row r){f.button(r.source,1);check(f.menu().isNativeOpen(),"Actual inventory "+r.option+" opens native Make-X");check(f.menu().selectedDisplayId()==r.product&&f.menu().maximumQuantity()==1,"Exact product/one project "+r.product);f.choose(0);f.choose(0);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950MasterworkBowProjects.verify();
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950MasterworkBowProjects.Row first=Native950MasterworkBowProjects.ROWS[0];supplies(f,first);check(!Native950MasterworkBowProjects.start(f.player,f.slot(first.source)),"Unearned refuses without XP/material change");
            Native950FletchQuestAcceptance.earned(f);Native950CraftingMasterworkAcceptance.earned(f);
            for(Native950MasterworkBowProjects.Row r:Native950MasterworkBowProjects.ROWS){supplies(f,r);double xp=f.xp(r.skill);open(f,r);
                f.run(r.ticks-1);check(Native950MasterworkBowProjects.progress(source(f,r))==0&&f.xp(r.skill)==xp,"No early step "+r.product);f.run(1);
                check(Native950MasterworkBowProjects.progress(source(f,r))==1&&f.xp(r.skill)==xp+r.xp,"Exact first cadence/XP "+r.product);
                if(r.extra>0)check(f.amount(r.extra)==0,"Exactly one secondary represented in partial state");
                check(Arrays.equals(Native950ItemVariables.of(source(f,r)),new int[]{0,1}),"Actual55926 tooltip publication "+r.source);
                f.run(r.ticks*9);f.input.walking();Item copy=Native950ItemState.decode(Native950ItemState.capture(source(f,r)).encode()).materialize(r.source,1);check(Native950MasterworkBowProjects.progress(copy)==10,"Save codec checkpoint at ten points");
                f.run(r.ticks*2);check(f.xp(r.skill)==xp+10*r.xp,"No advancement after stop");f.player.getInventory().items.set(f.slot(r.source),copy);f.run(2);open(f,r);
                f.run((r.points-10)*r.ticks-1);check(f.amount(r.product)==0&&Native950MasterworkBowProjects.progress(source(f,r))==r.points-1,"No early final output");f.run(1);
                check(f.amount(r.source)==0&&f.amount(r.product)==1,"Completes exact product "+r.product);check(f.xp(r.skill)==xp+r.points*r.xp,"Exact totalXP "+r.product);check(Native950ItemState.capture(f.player.getInventory().getItem(f.slot(r.product))).isEmpty(),"Next stage gets clean state");
            }
            Native950MasterworkBowProjects.Row r=Native950MasterworkBowProjects.ROWS[2];supplies(f,r);f.use(r.extra,r.source);check(f.menu().isNativeOpen()&&f.menu().selectedDisplayId()==r.product,"Actual component pair reversed order opens right native product");f.input.walking();f.use(946,r.source);check(f.menu().isNativeOpen(),"Knife on component supports actual source");f.input.walking();
            supplies(f,first);f.player.getInventory().items.set(f.slot(946),null);check(Native950Toolbelt.has(f.player,946)&&Native950MasterworkBowProjects.start(f.player,f.slot(first.source)),"Free basic toolbelt knife works without backpack knife");f.input.walking();f.give(32635,1);check(Native950FletchingPerks.substitutes(f.player,946)&&Native950MasterworkBowProjects.start(f.player,f.slot(first.source)),"Verified crystal knife is admitted");f.run(first.ticks);check(Native950MasterworkBowProjects.progress(source(f,first))==1,"Crystal knife ordinary cadence");f.input.walking();
            supplies(f,r);for(int n=f.player.getInventory().getFreeSlots();n>0;n--)f.give(1511,1);open(f,r);f.run(r.points*r.ticks);check(f.amount(r.product)==1,"Full backpack project completes without losing output");
            supplies(f,r);f.button(r.source,1);Item stale=source(f,r);f.player.getInventory().items.set(f.slot(r.source),new Item(r.source));f.choose(0);f.choose(0);f.run(r.ticks);check(f.amount(r.extra)==1&&Native950MasterworkBowProjects.progress(source(f,r))==0,"Stale selected instance cannot spend second component");
            for(int mode=0;mode<7;mode++){supplies(f,r);final int m=mode;double xp=f.xp(r.skill);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(m==0)return false;if(m==1)player.getInventory().items.set(0,new Item(r.source));if(m==2)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));if(m==3)player.getSkills().setLevelWithoutRefresh(Skills.FLETCHING,109);if(m==4)Native950FeatureState.put(player,205,null);if(m==5)player.getActionManager().forceStop();if(m==6)player.getActionManager().setAction(new Native950CraftingBowProjectsAcceptance.Replacement());return true;}});
                check(Native950MasterworkBowProjects.start(f.player,f.slot(r.source)),"Starts before callback "+mode);f.run(r.ticks);check(f.amount(r.extra)==1&&f.amount(r.product)==0&&f.xp(r.skill)==xp,"Callback guard conserves resources/XP "+mode);if(mode==6)check(f.player.getActionManager().getAction() instanceof Native950CraftingBowProjectsAcceptance.Replacement,"Old work preserves replacement action");f.player.getControlerManager().removeControlerWithoutCheck();if(mode==4)Native950FletchQuestAcceptance.earned(f);
            }
            supplies(f,r);int chosen=f.slot(r.source);Native950MasterworkBowProjects.open(f.player,chosen,()->f.player.getInventory().items.set(chosen,new Item(r.source)));check(!f.menu().isOpen(),"Cleanup cannot replace the selected item before opening");
            supplies(f,r);Native950MasterworkBowProjects.open(f.player,f.slot(r.source),()->f.player.getActionManager().setAction(new Native950CraftingBowProjectsAcceptance.Replacement()));check(!f.menu().isOpen()&&f.player.getActionManager().getAction() instanceof Native950CraftingBowProjectsAcceptance.Replacement,"Cleanup replacement action preserved");
            supplies(f,r);int extraSlot=f.slot(r.extra);Native950MasterworkBowProjects.use(f.player,f.slot(r.source),extraSlot,()->f.player.getInventory().items.set(extraSlot,new Item(r.extra)));check(!f.menu().isOpen(),"Cleanup cannot swap the specifically used secondary");
            supplies(f,r);Native950MasterworkBowProjects.open(f.player,f.slot(r.source),()->Native950InventionScreens.openCentral(f.player,848,480,280));check(!f.menu().isOpen()&&f.player.getInterfaceManager().containsInterface(848),"Cleanup-created foreign screen preserved");Native950InventionScreens.closeAll(f.player);
            supplies(f,r);source(f,r).setCharges(7);source(f,r).generateUUID();check(!Native950MasterworkBowProjects.start(f.player,f.slot(r.source)),"Malformed progress refuses");check(Native950ItemVariables.of(source(f,r)).length==0,"Malformed progress cannot draw valid tooltip");
        }return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" native masterwork bow Fletching/Magic checks; thirteen exact stages including moonstone and armour, saved progress, true cadence/XP, final tier99 bow, tools and transactional cancellation");
    }
}
