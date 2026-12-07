package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Current-cache object menus, encrypted click routing and conserved metal transfers. No account writes/listener. */
public final class Native950WorldSkillObjectsAcceptance {
    private static int checks;
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            definitions();
            try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()) {
                check(f);
            }
            return null;
        }).get(180,TimeUnit.SECONDS);
        require(com.rs.cores.CoresManager.getNative950Scheduler().failed()==0,"Scheduler failures");
        System.out.println("PASS world skill objects: "+checks+" checks; current-cache station options, encrypted deposit/withdraw, ore box, PIN/reach/controller gates, Identify and rejected mining options.");
    }
    private static void require(boolean value,String text){checks++;if(!value)throw new AssertionError(text);}
    private static int slot(WorldObject object,String prefix){String[] ops=object.getDefinitions().options;
        for(int i=0;i<ops.length;i++)if(ops[i]!=null&&ops[i].toLowerCase(java.util.Locale.ROOT).startsWith(prefix))return i+1;
        throw new AssertionError("Missing option "+prefix+" on "+object.getId());}
    private static void definitions(){
        Index index=Cache.STORE.getIndexes()[16];int stations=0;
        for(int a=0;a<=index.getLastArchiveId();a++)if(index.archiveExists(a))for(int f=0;f<256;f++){
            if(!index.fileExists(a,f))continue;
            ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions((a<<8)|f);
            if(d==null||!d.loaded||d.options==null||d.transforms!=null)continue;
            WorldObject object=new WorldObject(d.id,10,0,3200,3200,0);
            if(!Native950Smithing.isStation(object)&&!Native950Smithing.isForge(object)
                    &&!(Native950Smelting.isFurnace(object)&&Native950Crafting.isStation(object)))continue;
            boolean bank=false;
            for(int option=1;option<=5;option++){
                String label=d.options[option-1];
                boolean expected="Deposit-all (into metal bank)".equalsIgnoreCase(label)||"Withdraw-all (from metal bank)".equalsIgnoreCase(label);
                require(expected==Native950MetalBankObjects.accepts(object,option),"Wrong station operation "+d.id+"/"+option);
                bank|=expected;
            }
            if(bank)stations++;
        }
        require(stations>=41,"Missing ordinary smithing station bank options: "+stations);
        require(!Native950MetalBankObjects.accepts(new WorldObject(2966,10,0,3200,3200,0),1),"Quest furnace claimed");
        require(!Native950MetalBankObjects.accepts(null,1),"Null station claimed");
        System.out.println("PASS: "+stations+" existing verified metal-bank station definitions");
    }
    private static void reset(Native950ProductionThirdPassAcceptance.Fixture f){
        f.clear();Native950FeatureState.put(f.player,Native950MetalBank.TAG,null);f.player.getOreBoxContents().clear();
    }
    private static void check(Native950ProductionThirdPassAcceptance.Fixture f){
        WorldObject furnace=f.station(11010);int deposit=slot(furnace,"deposit-all"),withdraw=slot(furnace,"withdraw-all");
        f.give(436,2);f.give(439,7);f.give(1511,1);f.run(2);
        f.object(furnace,deposit);f.run(4);
        require(Native950MetalBank.amount(f.player,436)==2&&Native950MetalBank.amount(f.player,438)==7,"Encrypted station deposit rejected");
        require(f.amount(436)==0&&f.amount(439)==0&&f.amount(1511)==1,"Deposit consumed unrelated items or lost notes");
        f.object(furnace,withdraw);f.run(4);
        require(f.amount(437)==2&&f.amount(439)==7&&Native950MetalBank.amount(f.player,436)==0,"Station withdrawal did not return notes");
        reset(f);int box=Native950MiningData.boxes().iterator().next().itemId;f.give(box,1);f.player.getOreBoxContents().put(436,30);f.run(2);
        f.object(furnace,deposit);f.run(4);
        require(Native950MetalBank.amount(f.player,436)==30&&Native950OreBox.stored(f.player,436)==0&&f.amount(box)==1,"Station failed to empty held ore box");
        reset(f);f.give(436,1);f.run(2);
        f.player.getControlerManager().startControler(new Controller(){public void start(){}@Override public boolean processObjectClick2(WorldObject o){return false;}});
        f.object(furnace,deposit);f.run(4);
        require(f.amount(436)==1&&Native950MetalBank.amount(f.player,436)==0,"Controller veto ignored");
        f.player.getControlerManager().forceStop();
        f.moveAway(furnace);Native950MetalBankObjects.use(f.player,furnace,deposit);
        require(f.amount(436)==1&&Native950MetalBank.amount(f.player,436)==0,"Remote direct transfer accepted");
        furnace=f.station(11010);deposit=slot(furnace,"deposit-all");withdraw=slot(furnace,"withdraw-all");
        Native950BankPin.State pin=Native950BankPin.state(f.player);pin.status=Native950BankPin.ACTIVE;pin.pin=2580;pin.unlocked=false;pin.derived=true;
        Native950MetalBankObjects.use(f.player,furnace,deposit);
        require(Native950MetalBank.amount(f.player,436)==1&&Native950BankPin.locked(f.player),"Deposit required/unlocked PIN");
        Native950MetalBankObjects.use(f.player,furnace,withdraw);
        require(Native950MetalBank.amount(f.player,436)==1&&Native950BankPinUi.isOpen(f.player),"Withdraw bypassed PIN");
        Runnable resumed=Native950BankPinUi.session(f.player).onUnlock;
        require(resumed!=null,"PIN continuation missing");
        require(Native950BankPin.attempt(f.player,new int[]{2,5,8,0})==null,"PIN fixture failed");
        Native950BankPinUi.close(f.player);f.moveAway(furnace);resumed.run();
        require(Native950MetalBank.amount(f.player,436)==1,"PIN continuation withdrew remotely");
        reset(f);WorldObject tree=f.station(131907);double xp=f.xp(Skills.WOODCUTTING);
        require(Native950Woodcutting.accepts(f.player,tree,5),"Eternal Identify not admitted");
        require(!Native950Woodcutting.accepts(f.player,tree,2),"Missing tree option admitted");
        f.object(tree,5);f.run(4);
        require(f.xp(Skills.WOODCUTTING)==xp&&f.amount(58250)==0&&Native950Woodcutting.timedLifeSeconds(tree)==300,"Identify started gathering or timer");
        Native950Woodcutting.expireTimedLife(tree);f.object(tree,5);f.run(4);
        require(Native950Woodcutting.timedLifeSeconds(tree)==0&&Native950Mining.current(tree),"Identify reset or felled tree");
        Native950Woodcutting.timedLifeExpired(tree);
        WorldObject rock=f.station(113030);f.level(Skills.MINING,99);f.give(1265,1);f.run(2);
        Native950Mining.objectOption(f.player,rock,2);f.run(8);
        require(f.xp(Skills.MINING)==Skills.getXPForLevel(Skills.MINING,99),"Empty rock option started mining");
    }
}
