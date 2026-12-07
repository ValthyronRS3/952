package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Mixed critical and ordinary hits must retain their own flags through the real queued cast. */
public final class Native950MultiHitCriticalAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static final class Rolls implements Native950MeleeCombat.Rolls {
        double[] values={};int at;
        public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}
        public double unit(){return at<values.length?values[at++]:.5;}public double round(){return 1;}
        void criticals(boolean first){at=0;values=new double[]{.5,first?0:.9,.5,first?.9:0};}
    }
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native mixed critical hits: "+checks+" checks; Adaptive Strike and Piercing Shot preserve independent primary/secondary critical marks.");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Rolls rolls=new Rolls();Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),rolls);
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.RANGE,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,99);
            c.attach(p);c.register(n);Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            for(String name:new String[]{"Adaptive Strike","Piercing Shot"})for(boolean first:new boolean[]{true,false}){
                c.stop(p);Native950Abilities.reset(p);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);
                boolean ranged=name.equals("Piercing Shot");p.getEquipment().getItems().set(3,new Item(ranged?841:14484));p.getEquipment().getItems().set(5,ranged?null:new Item(25555));p.getEquipment().getItems().set(13,new Item(882,100));
                p.setHitpoints(990);n.setHitpoints(50000);p.resetMasks();n.resetMasks();Native950EclipsedSoul.takeCriticals();
                check(c.attack(p,n)==null,"Fixture attack admitted");Native950ActionBar.command(p,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);check(Native950OffensiveAbilities.pending(p),name+" queued");rolls.criticals(first);
                for(int t=0;t<12&&Native950OffensiveAbilities.pending(p);t++){p.resetMasks();n.resetMasks();Native950Abilities.tick(p);c.beforeMovement();c.afterMovement();f.drain();}
                check(n.getNextHits().size()==2,name+" produces two distinct hits");
                check(n.getNextHits().get(0).isCriticalHit()==first,name+" primary critical matches only its own roll");
                check(n.getNextHits().get(1).isCriticalHit()!=first,name+" secondary critical matches only its own roll");
                check(Native950EclipsedSoul.takeCriticals()==0,name+" drains cast critical counter");
            }
        }finally{c.detach(p);c.clear();World.removeNative950Npc(n);}
    }}
}
