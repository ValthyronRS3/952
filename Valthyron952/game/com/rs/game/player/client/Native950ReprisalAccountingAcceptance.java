package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Independent tests at real damage sinks; activation/codex input is covered separately. */
public final class Native950ReprisalAccountingAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run(false);run(true);return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS Native950ReprisalAccountingAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(boolean boss){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill=0;skill<Skills.SKILL_COUNT;skill++)f.level(skill,99);for(int i=0;i<19;i++)p.getEquipment().getItems().set(i,null);p.getEquipment().getItems().set(3,new Item(45528));p.getEquipment().getItems().set(5,new Item(1173));
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return m;}public double unit(){return .5;}public double round(){return 1;}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.resetMasks();World.updateEntityRegion(p);p.setHitpoints(990);c.attach(p);c.register(n,profile(),true);
            final boolean[] queueReturn={false},advanceLife={false};
            Native950BossFight fight=boss?c.attachEncounter(n,profile(),new Native950BossEncounter(){public void incoming(Native950BossFight fight,Native950BossFight.Incoming hit){if(queueReturn[0]){queueReturn[0]=false;c.reprisalHit(p,n,100,0);if(advanceLife[0])c.fighters.get(n).life++;}}},null):null;
            Native950Abilities.attach(p);Native950Abilities.bootstrap(p);Native950Reprisal.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);check(c.attack(p,n)==null,"actual "+(boss?"boss":"ordinary")+" target admitted");
            Native950Reprisal.start(p);int taken;
            if(boss){int before=p.getHitpoints();fight.hit(p,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Reprisal hard fixture").hardness(Native950BossAttack.Hardness.HARD).range(1000,1000).build());taken=before-p.getHitpoints();check(taken==100&&Native950Reprisal.storedDamage(p)==taken,"hard typeless records actual1000LP");before=p.getHitpoints();fight.hit(p,Native950BossAttack.of(Native950BossAttack.Type.TYPELESS).name("Reprisal soft fixture").hardness(Native950BossAttack.Hardness.SOFT).range(1000,1000).build());taken+=before-p.getHitpoints();check(Native950Reprisal.storedDamage(p)==taken,"soft typeless adds actual damage to same counter");}
            else{taken=c.scriptedNpcHit(n,p,100,Native950CombatStyles.MELEE,true,Hit.HitLook.MELEE_DAMAGE,true);check(taken>0&&Native950Reprisal.storedDamage(p)==taken,"ordinary typed damage stores only accepted HP after reductions");}
            int self=c.abilitySelfHit(p,50);check(Native950Reprisal.storedDamage(p)==taken+self,"actual self-inflicted damage is included");p.setHitpoints(400);check(Native950Reprisal.storedDamage(p)==taken+self,"direct HP bookkeeping is not counted as an incoming hit");Native950Reprisal.reset(p);
            reset(p);cast(f,"Resonance");check(Native950DefensiveAbilities.resonance(p),"real Resonance enabled");p.setHitpoints(500);Native950Reprisal.start(p);int healed=c.scriptedNpcHit(n,p,100,Native950CombatStyles.MAGIC,true,Hit.HitLook.MAGIC_DAMAGE,true);check(healed==0&&p.getHitpoints()>500&&Native950Reprisal.storedDamage(p)==0,"Resonance conversion is not stored as damage");
            reset(p);cast(f,"Barricade");check(Native950DefensiveAbilities.effectRemaining(p,10)>0,"real Barricade enabled");Native950Reprisal.start(p);int blocked=c.scriptedNpcHit(n,p,100,Native950CombatStyles.MELEE,true,Hit.HitLook.MELEE_DAMAGE,true);check(blocked==0&&Native950Reprisal.storedDamage(p)==0,"blocked hits cannot charge Reprisal");
            reset(p);Native950Reprisal.start(p);for(int i=0;i<5;i++){p.setHitpoints(990);c.abilitySelfHit(p,800);}check(Native950Reprisal.storedDamage(p)==4000,"actual40000LP stored without premature30000LP cap");
            Native950TargetModifiers.apply(n,Native950TargetModifiers.HEX_VULNERABILITY,"half-damage fixture",Native950TargetModifiers.Stat.DAMAGE_TAKEN,.5,60000);int before=n.getHitpoints();Native950Reprisal.release(p);check(before-n.getHitpoints()==2000,"target reduction precedes final cap (40000LP becomes20000LP)");Native950TargetModifiers.clear(n);
            reset(p);cast(f,"Revenge");check(Native950DefensiveAbilities.effectRemaining(p,9)>0,"real Revenge enabled");for(int i=0;i<10;i++)c.scriptedNpcHit(n,p,1,0,false,Hit.HitLook.MELEE_DAMAGE,true);check(Native950DefensiveAbilities.revengeMultiplier(p)>1,"actual incoming hits accumulate Revenge");Native950Reprisal.start(p);c.abilitySelfHit(p,100);before=n.getHitpoints();Native950Reprisal.release(p);check(before-n.getHitpoints()==100,"stored return does not apply personal Revenge again");
            if(boss)for(boolean changed:new boolean[]{false,true}){reset(p);queueReturn[0]=true;advanceLife[0]=changed;before=n.getHitpoints();int actual=c.abilityHit(p,n,5,false,Hit.HitLook.MELEE_DAMAGE,0);drainReentrant();check(before-n.getHitpoints()==actual+(changed?0:100),changed?"deferred Reprisal cannot cross a changed NPC life epoch":"same-life deferred Reprisal returns exactly once");}
            check(f.transport.terminalFailure()==null,"native accounting fixture preserves transport");
        }finally{Native950TargetModifiers.clear(n);Native950Reprisal.close(p);Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);}
    }}
    private static void reset(Player p){Native950Abilities.reset(p);Native950Reprisal.reset(p);p.setHitpoints(990);Native950Abilities.setAdrenaline(p,1000);}
    private static void cast(Native950ProductionUiAcceptance.Fixture f,String name){f.input.beginTick();Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void drainReentrant(){try{java.lang.reflect.Method method=Native950BossCombat.class.getDeclaredMethod("drainReentrant");method.setAccessible(true);method.invoke(null);}catch(ReflectiveOperationException failed){throw new AssertionError(failed);}}
    private static Native950NpcCombatProfile profile(){return new Native950NpcCombatProfile(12353,1,126,100000,1,1,0,10,3,3,-1,-1,-1,0,0,"Reprisal accounting target",false,false,false,3,0,0,1,-1,new int[]{100,100,100,100},0,1,false);}
}

