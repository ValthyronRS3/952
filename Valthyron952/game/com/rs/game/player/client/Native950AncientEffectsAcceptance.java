package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Real basic flights, encrypted channels and encounter status ownership for Ancient spell effects. */
public final class Native950AncientEffectsAcceptance {
    private static int checks;
    private static double unit=.05;
    private static final Native950MeleeCombat.Rolls ROLLS=new Native950MeleeCombat.Rolls(){
        public boolean accurate(long a,long d){return true;}public boolean hits(double chance){return true;}
        public int damage(int max){return 0;}public double unit(){return unit;}public double round(){return 1;}
    };
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    public static void main(String[]args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950AncientEffectsAcceptance: "+checks+" real flight, channel, boss, immunity and spell snapshot checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),ROLLS);
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            for(int skill:new int[]{Skills.MAGIC,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
            c.attach(p);c.register(n);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);
            p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);Native950GameSettings.set(p,41504,0);
            for(int rune:new int[]{556,555,554,557,560,565})f.give(rune,10000);
            prepare(p,c,n,14804);Native950AbilityLoadout captured=c.abilityLoadout(p,n);
            check(captured.spell.struct==14804&&captured.withIngenuity().spell==captured.spell&&captured.against(n).spell==captured.spell,"loadout transformations preserve the accepted spell");
            unit=.5;Native950Abilities.setAdrenaline(p,0);
            for(int t=0;t<10&&Native950Abilities.adrenaline(p)==0;t++)step(f,c,n,true);
            check(Native950Abilities.adrenaline(p)==90&&n.getHitpoints()==50000,"real Magic basic launches before its projectile lands");
            select(p,14801);int hp=p.getHitpoints();
            for(int t=0;t<8&&n.getHitpoints()==50000;t++)step(f,c,n,true);
            check(n.getHitpoints()<50000&&p.getHitpoints()>hp&&!Native950AncientMagicks.smoked(n),"in-flight Blood basic retains Blood after selecting Smoke");

            prepare(p,c,n,14804);unit=.05;use(f,c,n,Native950AbilityBook.byName("Asphyxiate"));
            check(n.getHitpoints()==50000,"channel acceptance has no invented cast-tick impact");select(p,14801);hp=p.getHitpoints();
            step(f,c,n,false);
            check(n.getHitpoints()<50000&&p.getHitpoints()>hp&&!Native950AncientMagicks.smoked(n),"first channel hit uses its captured Blood spell");
            hp=p.getHitpoints();int before=n.getHitpoints();step(f,c,n,false);step(f,c,n,false);
            check(n.getHitpoints()<before&&p.getHitpoints()>hp,"later channel hit independently triggers captured Blood");

            prepare(p,c,n,14801);unit=.5;use(f,c,n,Native950AbilityBook.byName("Impact"));
            check(!Native950AncientMagicks.smoked(n),"ability roll above10% does not apply Smoke");
            prepare(p,c,n,14801);unit=.05;use(f,c,n,Native950AbilityBook.byName("Impact"));
            check(Native950AncientMagicks.smoked(n)&&Math.abs(Native950AncientMagicks.npcHitChance(n,.8)-.76)<1e-12,"real admitted ability applies Smoke hit-chance reduction");

            prepare(p,c,n,14801);Native950TargetModifiers.clear(n);p.setHitpoints(500);
            c.abilityDotHit(p,n,100,true,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,Native950AbilityBook.byName("Combust"));
            check(!Native950AncientMagicks.smoked(n),"unrelated DOT does not borrow a live autocast spell");
            Native950AncientMagicks.afterHit(c,p,n,Native950Magic.spell(14801),0,true,true,0);
            check(!Native950AncientMagicks.smoked(n),"zero damage does not count as an Ancient on-hit effect");

            prepare(p,c,n,14822);unit=.05;hp=p.getHitpoints();use(f,c,n,Native950AbilityBook.byName("Combust"));
            select(p,14801);for(int t=0;t<10;t++)step(f,c,n,false);
            check(p.getHitpoints()>hp,"each real Combust pulse can heal through its captured Blood spell after an autocast switch");
            check(!Native950AncientMagicks.smoked(n),"Combust never borrows the newly selected Smoke effect");
            prepare(p,c,n,14822);unit=.5;hp=p.getHitpoints();use(f,c,n,Native950AbilityBook.byName("Combust"));
            for(int t=0;t<10;t++)step(f,c,n,false);
            check(p.getHitpoints()==hp,"Combust Blood healing remains chance-based rather than basic-attack guaranteed");

            NPC switched=NPC.createNative950(12353,new WorldTile(3258,3236,0),1);World.addNative950Npc(switched);World.updateEntityRegion(switched);c.register(switched);switched.setHitpoints(50000);
            try{
                prepare(p,c,n,14822);unit=.05;use(f,c,n,Native950AbilityBook.byName("Combust"));
                p.setHitpoints(p.getMaxHitpoints());Native950AncientMagicks.heal(p,1,.05);p.setHitpoints(500);
                p.setAtMultiArea(true);n.setAtMultiArea(true);switched.setAtMultiArea(true);
                int originalHp=n.getHitpoints();check(c.attack(p,switched)==null&&c.engagedTarget(p)==switched,"select another target during the accepted burn");
                for(int t=0;t<10;t++)step(f,c,n,false);
                int burn=originalHp-n.getHitpoints();check(burn>0&&p.getHitpoints()-500==(int)Math.floor(burn*.05),"remaining Combust pulses keep five-percent original-primary Blood healing after a target switch");
            }finally{p.setAtMultiArea(false);n.setAtMultiArea(false);World.removeNative950Npc(switched);}

            prepare(p,c,n,14804);Native950BossFight fight=c.attachEncounter(n,n.getNative950CombatProfile(),new Native950BossEncounter(){public boolean aggressive(Native950BossFight f){return false;}},null);
            check(fight!=null,"real encounter owns target for boss-path checks");n.setHitpoints(50000); // attachEncounter restores the profile's ordinary low HP
            check(c.attack(p,n)==null,"boss target admitted");
            unit=.05;hp=p.getHitpoints();use(f,c,n,Native950AbilityBook.byName("Impact"));
            check(p.getHitpoints()>hp&&!n.isDead(),"boss primary ability applies captured Blood healing and survives for follow-up checks");
            Native950TargetModifiers.clear(n);select(p,14801);
            c.abilityHit(p,n,100,true,Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,Native950AbilityBook.byName("Asphyxiate"),false,Native950Magic.spell(14801));
            check(Native950AncientMagicks.smoked(n),"explicit captured spell reaches the boss channel-impact seam");
            n.setFreezeDelay(-1);n.setStunImmune(true);n.setFreezeImmune(false);
            Native950AncientMagicks.afterHit(c,p,n,Native950Magic.spell(14823),100,true,true,0);
            check(!n.isFrozen(),"Ice respects a stun-immune boss even when bind immunity is false");
            n.setStunImmune(false);n.setFreezeImmune(true);
            Native950AncientMagicks.afterHit(c,p,n,Native950Magic.spell(14823),100,true,true,0);
            check(!n.isFrozen(),"Ice respects separate encounter bind immunity");
            n.setFreezeImmune(false);Native950AncientMagicks.afterHit(c,p,n,Native950Magic.spell(14823),100,true,true,0);
            check(n.isFrozen(),"susceptible encounter receives actual Ice bind");

            p.setHitpoints(p.getMaxHitpoints());Native950AncientMagicks.heal(p,19,.05);p.setHitpoints(p.getMaxHitpoints()-10);hp=p.getHitpoints();Native950AncientMagicks.heal(p,1,.05);
            check(p.getHitpoints()==hp,"Blood fractions at full health are discarded instead of banked");
            p.setHitpoints(p.getMaxHitpoints()-1);Native950AncientMagicks.heal(p,39,.05);p.setHitpoints(p.getMaxHitpoints()-10);hp=p.getHitpoints();Native950AncientMagicks.heal(p,1,.05);
            check(p.getHitpoints()==hp,"Blood healing that reaches full health also discards its surplus fraction");
            f.drain();check(f.transport.terminalFailure()==null,"real encrypted Ancient combat transport remains healthy");
        }finally{unit=.05;Native950Abilities.close(p);c.detach(p);c.clear();Native950TargetModifiers.clear(n);World.removeNative950Npc(n);}
    }}
    private static void select(Player p,int id){Native950MagicBooks.setBook(p,Native950MagicBooks.ANCIENT);check(Native950Magic.setAutocast(p,id)&&Native950Magic.selected(p)!=null&&Native950Magic.selected(p).struct==id,"selected Ancient spell "+id);}
    private static void prepare(Player p,Native950MeleeCombat c,NPC n,int spell){c.stop(p);Native950Abilities.reset(p);Native950TargetModifiers.clear(n);p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(500);n.setHitpoints(50000);n.resetMasks();n.setFreezeDelay(-1);n.setStunDelay(0);n.setStunImmune(false);n.setFreezeImmune(false);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1381));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);select(p,spell);Native950Abilities.setAdrenaline(p,1000);check(c.attack(p,n)==null,"Ancient encounter admitted");}
    private static void use(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,Ability a){Native950ActionBar.command(f.player,new String[]{"1",a.name});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950OffensiveAbilities.pendingAbility(f.player)==a,"encrypted input queues "+a.name);for(int i=0;i<12&&Native950OffensiveAbilities.pending(f.player);i++)step(f,c,n,true);check(!Native950OffensiveAbilities.pending(f.player),"real combat commits "+a.name);}
    private static void step(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n,boolean basic){f.player.resetMasks();n.resetMasks();Native950Abilities.tick(f.player);c.beforeMovement();if(basic)c.afterMovement();else Native950AbilityExpansion.tick(f.player,c,ROLLS);f.drain();}
}
