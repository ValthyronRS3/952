package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual Falador pump and encrypted native production, source custody and full character persistence. */
public final class Native950AchievementWaterPumpAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static boolean marked(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).containsKey(659<<16);}
    static void clear(Player p){TreeMap<Integer,Integer> m=Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301));m.remove(659<<16);Native950FeatureState.put(p,301,Native950AchievementEvents.encode(m));Native950AchievementEvents.publish(p);}
    static void supply(Native950QuestTestFixture f,int id){f.input.walking();f.clearInventory();f.give(id,1);f.run(2);}
    static void click(Native950QuestTestFixture f,WorldObject pump,boolean use)throws Exception{
        if(use)f.useItemOnObject(1925,pump);else f.objectClick(pump,1,pump.getId());f.run(2);
        java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("productionMenu");field.setAccessible(true);Native950ProductionMenu menu=(Native950ProductionMenu)field.get(f.input);check(menu.isNativeOpen(),"Real pump opens native container production");
        Native950ProductionUiCatalog.Category c=Native950ProductionUiCatalog.byId(menu.currentCategoryId());int ordinal=-1;for(int i=0;i<c.displayIds.length;i++)if(c.displayIds[i]==menu.selectedDisplayId())ordinal=i;
        check(ordinal>=0,"Actual selected bucket display exists");f.button(1371,22,1,1+4*ordinal,menu.selectedDisplayId());f.button(1371,20,1,0,-1);f.response(1370,30);
    }
    static void run()throws Exception{
        Native950AchievementWaterPump.verify();Native950HerbloreWater.verifyCacheBindings();WorldObject pump=Native950AchievementRegionalCraftAcceptance.object(11661,2947,3382,0);
        Native950QuestTestFixture f=new Native950QuestTestFixture("pumpcheck",new WorldTile(2948,3382,0));
        try{
            for(boolean use:new boolean[]{false,true}){
                f.approach(pump);supply(f,1925);click(f,pump,use);check(!marked(f.player)&&f.amount(1925)==1,"Opening and accepting production does not award");f.input.walking();f.run(3);check(!marked(f.player)&&f.amount(1925)==1,"Cancelled filling preserves bucket without task");
                f.approach(pump);supply(f,1925);double xp=f.xp(Skills.COOKING);click(f,pump,use);f.run(3);check(f.amount(1925)==0&&f.amount(1929)==1&&marked(f.player)&&Native950Achievements.complete(f.player,659),"Actual Fill/use bucket commits task659");check(f.xp(Skills.COOKING)==xp,"Water gives no Cooking XP");f=f.relog("pumpcheck");check(marked(f.player)&&f.amount(1929)==1,"Full codec retains earned task and filled bucket");clear(f.player);
            }
            for(int mode=0;mode<6;mode++){
                final int m=mode;final boolean[] called={false};f.approach(pump);supply(f,1925);final Player p=f.player;
                p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(called[0])return true;called[0]=true;if(m==0)return false;if(m==1)p.setLocation(new WorldTile(p.getX()+1,p.getY(),p.getPlane()));if(m==2)p.getControlerManager().removeControlerWithoutCheck();if(m==3)p.getActionManager().forceStop();if(m==4)World.spawnObject(new WorldObject(pump));if(m==5)p.getInventory().items.set(p.getInventory().items.lookupSlot(1925),new com.rs.game.item.Item(1925));return true;}});
                check(Native950WaterFilling.start(p,pump,1925,1),"Actual production starts callback boundary "+mode);f.run(3);check(called[0]&&!marked(p),"Veto/move/controller/action/source/item replacement cannot grant "+mode);p.getControlerManager().removeControlerWithoutCheck();if(mode==4)World.removeObject(World.getObjectWithType(pump,pump.getType()));
            }
            f.approach(pump);supply(f,1935);check(Native950WaterFilling.start(f.player,pump,1935,1),"Jug fills at real pump");f.run(3);check(f.amount(1937)==1&&!marked(f.player),"Wrong vessel cannot grant bucket task");
            WorldObject other=Native950AchievementRegionalCraftAcceptance.object(14352,3229,3252,0);f.approach(other);supply(f,1925);check(Native950WaterFilling.start(f.player,other,1925,1),"Actual alternate source fills bucket");f.run(3);check(f.amount(1929)==1&&!marked(f.player),"Other source cannot grant Falador task");
            f.approach(pump);supply(f,1925);Native950FeatureState before=Native950FeatureState.stored(f.player);TreeMap<Integer,Integer> full=new TreeMap<>();for(int i=1;i<=Native950AchievementEvents.MAX_ENTRIES;i++)full.put(i,1);Native950FeatureState.put(f.player,301,Native950AchievementEvents.encode(full));check(Native950WaterFilling.start(f.player,pump,1925,1),"Full journal allows ordinary filling");f.run(3);check(f.amount(1929)==1&&!marked(f.player),"Full journal cannot persist impossible task");before.commit(f.player);
            f.approach(pump);supply(f,1925);f.player.addFireImmune(600000);Native950FeatureState captured=Native950FeatureState.capture(f.player),base=captured.with(Native950PotionTimers.TAG,null);int timer=Native950AchievementMoleEntryAcceptance.size(captured)-Native950AchievementMoleEntryAcceptance.size(base);TreeMap<Integer,Integer> rows=Native950AchievementEvents.decode(base.get(301));rows.put(659<<16,1);int growth=Native950AchievementMoleEntryAcceptance.size(base.with(301,Native950AchievementEvents.encode(rows)))-Native950AchievementMoleEntryAcceptance.size(base);check(timer>0&&growth>0,"Live timer and task require saved bytes");Native950AchievementMoleEntryAcceptance.fill(base,timer+growth-1).commit(f.player);check(Native950WaterFilling.start(f.player,pump,1925,1),"Full live envelope admits ordinary filling");f.run(3);check(f.amount(1929)==1&&!marked(f.player),"Full live character envelope refuses unsavable task");before.commit(f.player);
        }finally{f.close();}
        System.out.println("PASS Native950AchievementWaterPumpAcceptance "+checks+" checks, actual Fill and item-on-pump native production,2 whole-codec relogs");
    }
    public static void main(String[]args){try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
