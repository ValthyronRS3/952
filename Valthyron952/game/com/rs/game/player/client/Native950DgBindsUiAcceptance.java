package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Native116 encrypted drag/button routing and persisted custody; no listening server or player files. */
public final class Native950DgBindsUiAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static Native950DgRewardState state(Player p){return Native950DgRewardState.read(p);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            Native950BossHooks.preload();
            try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("dg-bind-ui")){run(f);}
            return null;
        }).get(240,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failure");
        System.out.println("PASS: "+checks+" native Bound Setup116 checks;42 slots,4 loadouts,drag validation,level gates,default,clear,custody.");
    }
    static void drag(Native950InventionP2Fixture f,int source,int target){
        int[] items=Native950DgBindsUi.items(state(f.player));
        f.drag(116,Native950DgBindsUi.COMPONENTS[source],-1,items[source],116,Native950DgBindsUi.COMPONENTS[target],-1,items[target]);
    }
    static void run(Native950InventionP2Fixture f){
        f.level(Skills.DUNGEONEERING,1);
        Native950DgRewardState s=new Native950DgRewardState();
        int body=-1;for(int id:Native950DgRewardData.BOUND.keySet()){
            Native950EquipmentTypes.Type type=Native950EquipmentTypes.resolve(id);if(type!=null&&type.slot==Equipment.SLOT_CHEST){body=id;break;}
        }
        check(body>0,"Paired bound body armour for level-gate test");
        int[] ids={61177,61188,body,27860};
        for(int i=0;i<ids.length;i++){s.pool[i]=ids[i];s.quantity[i]=i==3?125:1;}
        s.ammo[0]=16091;s.amount[0]=125;s.ammo[1]=61176;s.amount[1]=100;s.prepare(f.player).commit(f.player);
        Native950DgBinds.open(f.player);f.drain();
        check(Native950DgBindsUi.opened(f.player),"Native116 window mounted");
        check(f.player.getInterfaceManager().getInterfaceParentId(116)==((1477<<16)|736),"Central modal parent");
        check(Native950DgBindsUi.items(s).length==42&&Native950DgBindsUi.items(s)[40]==16091&&Native950DgBindsUi.items(s)[41]==61176,"Two native ammo slots");
        drag(f,0,16);
        check(state(f.player).sets[0][0]==0,"Encrypted pool to first loadout drop");
        check(f.amount(61177)==0,"Outside-dungeon edit never creates equipment");
        byte[] before=state(f.player).encode();
        drag(f,2,17);
        check(Arrays.equals(before,state(f.player).encode()),"Level-one second regular slot refuses");
        drag(f,1,21);
        check(Native950DgBindsUi.layout(state(f.player),0)[5]==1&&Native950DgBinds.validSet(f.player,state(f.player),0),"One-handed weapon enables sixth off-hand slot");
        before=state(f.player).encode();
        drag(f,2,16);
        check(Arrays.equals(before,state(f.player).encode()),"Armour plus off-hand cannot bypass level-one limit");
        f.drag(116,47,-1,995,116,78,-1,-1);
        check(Arrays.equals(before,state(f.player).encode()),"Forged source item refused");
        f.drag(116,47,0,61177,116,78,-1,-1);
        check(Arrays.equals(before,state(f.player).encode()),"Static source with forged dynamic slot refused");
        f.drag(116,47,-1,61177,116,78,-1,995);
        check(Arrays.equals(before,state(f.player).encode()),"Forged destination item refused");
        f.drag(1473,5,0,61177,116,78,-1,-1);
        check(Arrays.equals(before,state(f.player).encode()),"Backpack-origin spoof cannot create binding");
        // Every preset uses a distinct six-slot row and independent start-with button.
        for(int set=1;set<4;set++){
            drag(f,0,16+6*set);drag(f,1,21+6*set);
            check(Native950DgBindsUi.layout(state(f.player),set)[0]==0&&Native950DgBindsUi.layout(state(f.player),set)[5]==1,"Native loadout "+(set+1));
            f.button(116,8+4*set,-1,-1,1);
            check(state(f.player).selected==set&&f.player.getVarsManager().getBitValue(2472)==set,"Default loadout indicator "+set);
        }
        f.button(116,21,-1,-1,1);
        check(f.amount(61177)==0&&f.amount(61188)==0,"Use outside dungeon cannot mint bound items");
        f.button(116,124,-1,61177,1);
        check(Native950DgBindsUi.layout(state(f.player),3)[0]==1,"Native Clear removes only selected main-hand reference");
        check(state(f.player).pool[0]==61177&&state(f.player).pool[1]==61188,"Clear preserves bind pool");
        f.button(116,124,-1,61177,1);
        check(Native950DgBindsUi.layout(state(f.player),3)[0]==1,"Replayed stale Clear does not remove replacement item");
        f.level(Skills.DUNGEONEERING,120);
        drag(f,3,18);
        check(Native950DgBindsUi.items(state(f.player))[18]==27860,"Level120 accepts throwing-knife binding in the chosen slot without losing its125 quantity");
        check(state(f.player).quantity[3]==125&&state(f.player).amount[0]==125,"Editing preserves saved consumable quantities");
        Native950DgRewardState reload=new Native950DgRewardState();reload=state(f.player);
        Native950FeatureState saved=Native950FeatureState.capture(f.player);byte[] expected=reload.encode();
        saved.restore(f.player);check(Arrays.equals(expected,state(f.player).encode()),"Feature checkpoint retains all four loadouts");
        Native950DgBinds.open(f.player);f.button(116,27,-1,-1,1);
        check(!Native950DgBindsUi.opened(f.player),"Done closes native window");
        before=state(f.player).encode();drag(f,2,16);
        check(Arrays.equals(before,state(f.player).encode()),"Closed-window drop is inert");
        Native950DgBinds.open(f.player);WorldTile at=new WorldTile(f.player);f.player.setLocation(at.transform(10,0,0));
        drag(f,2,16);check(Arrays.equals(before,state(f.player).encode()),"Out-of-reach stale window cannot mutate bindings");
        f.player.setLocation(at);
        check(Native950DgBinds.capacity(f.player)==14,"Default14-item pool");
        System.setProperty("native950.dungeoneering.tasks","hard");
        try{check(Native950DgBinds.capacity(f.player)==16,"Existing hard-achievement gate enables16-item pool");}
        finally{System.clearProperty("native950.dungeoneering.tasks");}
        Native950DgPartyUi.closeCentral(f.player);
        check(f.amount(61177)==0&&f.amount(61188)==0&&f.amount(27860)==0,"UI tests preserve physical item custody");
    }
}
