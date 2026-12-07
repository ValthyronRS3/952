package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual ordinary/manual Ancient flights: secondary rolls do not inherit primary overkill. */
public final class Native950AncientAreaAcceptance {
    private static int checks;
    private static double unit=.5;
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public boolean hits(double chance){return true;}
        public int damage(int max){return 0;}public double unit(){return unit;}public double round(){return 1;}
    };
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950AncientAreaAcceptance: "+checks+" independent area roll, overkill, critical, healing and captured-spell checks");System.exit(0);
    }
    private static Native950NpcCombatProfile profile(int armour){return new Native950NpcCombatProfile(12353,1,10,50000,1,1,0,3,3,100,-1,-1,-1,0,0,"Ancient area fixture",true,true,true,0,armour,0,1,-1,null);}
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        for(int skill:new int[]{Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
        for(int rune:Native950Magic.RUNE_IDS)f.give(rune,10000);
        int healthy=cast(f,50000,false,false),overkill=cast(f,1,false,false),manual=cast(f,1,true,false),critical=cast(f,1,true,true);
        check(healthy==overkill,"primary overkill leaves the independent secondary roll unchanged");
        check(manual==overkill,"manual and automatic Magic basics share Ancient area damage");
        check(critical>manual,"secondary critical can occur independently of the primary noncritical hit");
    }}
    private static int cast(Native950ProductionUiAcceptance.Fixture f,int primaryHp,boolean manual,boolean secondaryCritical){
        Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        NPC main=NPC.createNative950(12353,new WorldTile(3258,3235,0),1),near=NPC.createNative950(12353,new WorldTile(3258,3236,0),1),armoured=NPC.createNative950(12353,new WorldTile(3257,3235,0),1);
        NPC[] targets={main,near,armoured};
        try{
            c.attach(p);for(NPC n:targets){World.addNative950Npc(n);World.updateEntityRegion(n);c.register(n,profile(n==armoured?10000:0));n.setHitpoints(n==main?primaryHp:50000);n.resetMasks();}
            Native950Abilities.attach(p);Native950Abilities.reset(p);Native950Abilities.bootstrap(p);
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();World.updateEntityRegion(p);
            p.setHitpoints(p.getMaxHitpoints());Native950AncientMagicks.heal(p,1,.05);p.setHitpoints(500);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,41504,0);
            Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);check(Native950Magic.setAutocast(p,14822),"Blood Barrage selected");
            Native950Abilities.setAdrenaline(p,0);unit=.5;check(c.attack(p,main)==null,"real Ancient area target admitted");
            if(manual){Native950ActionBar.command(p,new String[]{"1","magic basic attack"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(p)==Native950AbilityBook.byRow(6,258),"encrypted manual Magic basic queued");}
            for(int t=0;t<10&&Native950Abilities.adrenaline(p)==0;t++)step(f,c,targets);
            check(Native950Abilities.adrenaline(p)==90&&main.getHitpoints()==primaryHp&&near.getHitpoints()==50000,"no primary or area damage before flight impact");
            check(Native950Magic.setAutocast(p,14801),"switch to Smoke after Blood launch");unit=secondaryCritical?.05:.5;
            for(int t=0;t<8&&near.getHitpoints()==50000;t++)step(f,c,targets);
            int dealt=50000-near.getHitpoints(),reduced=50000-armoured.getHitpoints();
            check(dealt>1,"secondary hit is independent of one-HP primary overkill");
            check(reduced>0&&reduced<dealt,"secondary damage potential uses that target's own armour");
            check(near.getNextHits().size()==1&&near.getNextHits().get(0).isCriticalHit()==secondaryCritical,"secondary carries its own critical hitmark");
            check(!Native950AncientMagicks.smoked(near)&&p.getHitpoints()>500,"captured Blood heals and does not turn into Smoke on secondary targets");
            if(primaryHp==1)check(p.getHitpoints()-500==(int)Math.floor((dealt+reduced)*.03+.05),"secondary Blood heals3% of each actual secondary hit and5% of the primary's one HP");
            int seq=Native950Magic.spell(14822).altAnimation;int impact=Native950MagicBasicPresentation.resolve(Native950Magic.spell(14822),seq).impact;
            check(impact>0&&near.getNextGraphics1()!=null&&near.getNextGraphics1().getId()==impact&&Native950CombatGraphics.allows(near,near.getNextGraphics1()),"secondary impact retains the authored Blood Barrage graphic");
            return dealt;
        }finally{unit=.5;Native950Abilities.close(p);c.detach(p);c.clear();for(NPC n:targets){Native950TargetModifiers.clear(n);World.removeNative950Npc(n);}}
    }
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC[] targets){f.player.resetMasks();for(NPC n:targets)n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();c.afterMovement();f.drain();}
}
