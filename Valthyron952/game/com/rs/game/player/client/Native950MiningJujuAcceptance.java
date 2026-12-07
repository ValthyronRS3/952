package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.mining.Mining;
import com.rs.game.player.content.Pots;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.DoubleSupplier;

/** Native Mining juju: one roll per ore-receiving swing, prior spirit consumption and immediate stamina. */
public final class Native950MiningJujuAcceptance {
    static int checks;static Method find;static Field stamina,capacity;
    static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        find=Native950MiningFourthPassAcceptance.class.getDeclaredMethod("findRock",com.rs.game.player.Player.class,String.class);find.setAccessible(true);
        stamina=Mining.class.getDeclaredField("stamina");stamina.setAccessible(true);capacity=Mining.class.getDeclaredField("nativeStaminaCapacity");capacity.setAccessible(true);
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" native Mining juju checks: once-per-swing spirits, both potions, actual stamina refill, no origin-swing consumption, no-yield exclusion");
    }
    static void level(Native950MiningFourthPassAcceptance.Fixture f,int level){f.player.getSkills().setXpWithoutRefresh(Skills.MINING,Skills.getXPForLevel(Skills.MINING,level));f.player.getSkills().setLevelWithoutRefresh(Skills.MINING,level);}
    static Mining swing(Native950MiningFourthPassAcceptance.Fixture f,WorldObject rock){Native950Mining.lastSwingDamage=0;f.object(rock,1);for(int t=0;t<200&&Native950Mining.lastSwingDamage==0;t++)f.tick();check(Native950Mining.lastSwingDamage>0,"Mapped native Mining swing");return (Mining)f.player.getActionManager().getAction();}
    static void run()throws Exception{
        DoubleSupplier prior=Native950HerbloreJuju.rolls;
        try{
            for(boolean perfect:new boolean[]{false,true})for(boolean held:new boolean[]{false,true}){
                try(Native950MiningFourthPassAcceptance.Fixture f=new Native950MiningFourthPassAcceptance.Fixture("juju"+perfect+held,1,3285,3365,0)){
                    level(f,99);check(Native950Skilling.giveItem(f.player,1265,1),"Pickaxe available");int spirit=Native950MiningData.boxItem(436).spiritItem;
                    if(held)check(Native950Skilling.giveItem(f.player,spirit,1),"Existing spirit supplied");
                    f.player.jujuPotions.addActive(perfect?Pots.Effects.PERFECT_MINING_JUJU:Pots.Effects.MINING_JUJU,0,6);
                    AtomicInteger rolls=new AtomicInteger();Native950HerbloreJuju.rolls=()->{rolls.incrementAndGet();return 0;};
                    WorldObject rock=(WorldObject)find.invoke(null,f.player,"copper");Mining action=swing(f,rock);
                    check(rolls.get()==1&&f.inventoryAmount(spirit)==1,"Each successful swing rolls once and awards one matching stone spirit");
                    check(stamina.getInt(action)==capacity.getInt(action)-(perfect&&held?0:10),"Only a previously consumed spirit and perfect juju refill stamina");
                    check(f.inventoryAmount(436)>0,"Potion proc follows a committed ore award");f.player.getActionManager().forceStop();f.tick();
                }
            }
            try(Native950MiningFourthPassAcceptance.Fixture f=new Native950MiningFourthPassAcceptance.Fixture("jujuram",1,3285,3365,0)){
                level(f,99);check(Native950Skilling.giveItem(f.player,1265,1),"Ramhammer pickaxe");f.player.getInventory().items.set(1,new Item(34519,1,3));Native950FeatureState.put(f.player,196,new byte[]{1,2});
                f.player.jujuPotions.addActive(Pots.Effects.PERFECT_MINING_JUJU,0,6);int spirit=Native950MiningData.boxItem(436).spiritItem;
                AtomicInteger rolls=new AtomicInteger();Native950HerbloreJuju.rolls=()->{rolls.incrementAndGet();return 0;};
                Mining action=swing(f,(WorldObject)find.invoke(null,f.player,"copper"));
                check(rolls.get()==1&&f.inventoryAmount(spirit)==1&&f.inventoryAmount(436)>=2,"Two ramhammer ore cycles share a single juju roll");
                check(stamina.getInt(action)==capacity.getInt(action)-10,"New spirit cannot be consumed by a later yield from its origin swing");f.player.getActionManager().forceStop();f.tick();
            }
            try(Native950MiningFourthPassAcceptance.Fixture f=new Native950MiningFourthPassAcceptance.Fixture("jujuempty",1,3182,3370,0)){
                level(f,15);check(Native950Skilling.giveItem(f.player,1265,1),"Low-tier pickaxe");f.player.jujuPotions.addActive(Pots.Effects.PERFECT_MINING_JUJU,0,6);
                AtomicInteger rolls=new AtomicInteger();Native950HerbloreJuju.rolls=()->{rolls.incrementAndGet();return 0;};swing(f,(WorldObject)find.invoke(null,f.player,"iron"));
                check(rolls.get()==0&&f.inventoryAmount(Native950MiningData.boxItem(440).spiritItem)==0&&f.inventoryAmount(440)==0,"A swing without ore cannot roll a juju spirit");f.player.getActionManager().forceStop();f.tick();
            }
        }finally{Native950HerbloreJuju.rolls=prior;}
    }
}
