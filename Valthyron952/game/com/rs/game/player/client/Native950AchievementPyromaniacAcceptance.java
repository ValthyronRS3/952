package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.firemaking.defs.Log;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950AchievementPyromaniacAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Native950InventionP2Fixture f){Native950Achievements.refresh(f.player);return Native950Achievements.complete(f.player,2744);}
    private static void run()throws Exception{
        java.util.Random old=Native950InventionSkillDevices.random;java.util.function.IntUnaryOperator rolls=Native950Firemaking.rolls;
        try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("pyro-achieve")){
            f.inventor();f.level(Skills.FIREMAKING,99);Native950InventionDiscovery.discoverAll(f.player);Native950InventionDevicesAcceptance.charged(f);
            Item pyro=Native950InventionDevicesAcceptance.wield(f,39648,39649);
            pyro.getInventionData().getGizmos()[0]=Native950InventionDevicesAcceptance.gizmo(Native950InventionPerks.PYROMANIAC,4,0,0);
            Native950Firemaking.rolls=n->n-1;
            WorldObject fire=new WorldObject(70755,10,0,f.player.getX()+1,f.player.getY(),f.player.getPlane());World.spawnObject(fire);
            try{
                for(int mode=0;mode<4;mode++){
                    f.clearInventory();int n=mode==0?14:15;f.give(1511,n);Native950InventionSkillDevices.random=mode==1?Native950InventionDevicesAcceptance.NEVER:Native950InventionDevicesAcceptance.ALWAYS;
                    if(mode==2)f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){return false;}});
                    int delay=Native950Firemaking.burnBonfireLog(f.player,Log.NORMAL,fire);
                    if(mode==2){check(delay<0&&f.amount(1511)==15,"Refused base log cannot proc or award");f.player.getControlerManager().removeControlerWithoutCheck();}
                    else check(delay>=0&&f.amount(1511)==(mode==1?14:0),"Exact actual bonfire consumption "+mode);
                    check(done(f)==(mode==3),"Only fifteen logs in a Pyromaniac event award "+mode);
                }
                Native950FeatureState.capture(f.player).commit(f.player);check(done(f),"Pyromaniac achievement survives feature restore");
            }finally{World.removeObject(fire);}
        }finally{Native950InventionSkillDevices.random=old;Native950Firemaking.rolls=rolls;}
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: Pyromaniac achievement, "+checks+" actual bonfire/perk/refusal/save checks");System.exit(0);
    }
}
