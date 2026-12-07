package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual encrypted activation, final combat damage, selective locks, healing and session expiry. */
public final class Native950TransfigureAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950TransfigureAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.PRAYER})f.level(skill,99);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.setHitpoints(500);World.updateEntityRegion(p);
            c.attach(p);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            check(Native950BuffBar.mounted(p),"Transfigure fixture mounts the actual native buff owner");
            c.register(n,new Native950NpcCombatProfile(12353,1,126,10000,1,1,0,10,3,3,-1,-1,-1,0,0,"Transfigure damage source",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false),true);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
            p.getCombatDefinitions().setAutoRetaliate(false);check(c.attack(p,n)==null,"Transfigure fixture selects an admitted ordinary target");
            admission(f);damageAndLocks(f,c,n);absorption(f,c,n);capAndLifecycle(f,c);
            check(f.transport.terminalFailure()==null,"Transfigure preserves native packet transport");
        }finally{Native950Abilities.close(p);Native950BossStatus.clearAll(p);c.detach(p);c.clear();World.removeNative950Npc(n);}
    }}
    private static void admission(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);click(f,"Transfigure");
        refused(p,1000,"locked Transfigure requires actual saved unlock or quest completion");
        Native950AbilityUnlocks.grant(p,"transfigure");Native950AbilityUnlocks.refresh(p);Native950AbilityUnlockBindings.verify();
        Native950Abilities.setAdrenaline(p,999);click(f,"Transfigure");refused(p,999,"Transfigure requires full ultimate adrenaline before refunds");
        Native950Abilities.setAdrenaline(p,1000);p.setStunImmune(true);click(f,"Transfigure");refused(p,1000,"existing stun immunity refuses Transfigure");p.setStunImmune(false);
        p.setStunDelay(com.rs.utils.Utils.currentTimeMillis()+60000);click(f,"Transfigure");refused(p,1000,"ordinary stun refuses Transfigure");p.setStunDelay(0);
        Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC);click(f,"Transfigure");refused(p,1000,"Classic mode refuses Transfigure");Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
        Native950Abilities.startGlobal(p);click(f,"Transfigure");refused(p,1000,"shared global cooldown refuses Transfigure");ticks(f,3);
        p.getEquipment().getItems().set(Equipment.SLOT_RING,new Item(19669));start(f,500);
        check(Native950Abilities.adrenaline(p)==100,"successful Transfigure retains10percent through the shared Vigour ultimate refund");p.getEquipment().getItems().set(Equipment.SLOT_RING,null);
    }
    private static void damageAndLocks(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);start(f,500);
        check(Native950Abilities.adrenaline(p)==0&&Native950Abilities.remaining(p,ability())==300,"Transfigure pays100percent and starts authored300tick cooldown");
        check(!p.isStunned()&&Native950BossStatus.walkRefusal(p)!=null&&Native950BossStatus.attackRefusal(p)!=null,"Transfigure selectively locks movement and attacking without ordinary food stun");
        int before=p.getHitpoints();int actual=c.scriptedNpcHit(n,p,100,0,false,Hit.HitLook.MELEE_DAMAGE,true);
        check(actual==90&&p.getHitpoints()==before-90&&Native950ConstitutionRestoration.storedDamage(p)==90,"typed hit takes normal Defence reduction and stores only90actual damage");
        actual=c.scriptedNpcHit(n,p,20,-1,false,Hit.HitLook.POISON_DAMAGE,false);
        check(actual==20&&Native950ConstitutionRestoration.storedDamage(p)==110,"typeless damage over time contributes its final20damage");
        check(c.abilitySelfHit(p,40)==40&&Native950ConstitutionRestoration.storedDamage(p)==150,"self-inflicted damage uses the same committed-damage callback");
        Native950ConstitutionRestoration.damageResolved(p,0,n);check(Native950ConstitutionRestoration.storedDamage(p)==150,"zero-damage resolutions never increase stored damage");
        check(p.getVarsManager().getValue(6500)==3750,"authored pending-heal input6500 stores3750modern life points");
        before=p.getHitpoints();p.addFoodDelay(-1);f.give(379,1);click(f,"Eat Food");
        check(f.amount(379)==0&&p.getHitpoints()>before&&Native950ConstitutionRestoration.storedDamage(p)==150,"food works during Transfigure and does not reduce the recorded damage");
        p.getPrayer().setPrayerBook(false);p.getPrayer().restorePrayer(p.getSkills().getLevelForXp(Skills.PRAYER)*10);p.getPrayer().switchPrayer(13,false);
        check(Native950CombatPrayer.protecting(p,0)&&Native950ConstitutionRestoration.charging(p),"prayer activation remains available during selective lock");p.getPrayer().closeAllPrayers();
        click(f,"Freedom");check(Native950ConstitutionRestoration.charging(p)&&Native950Abilities.remaining(p,Native950AbilityBook.byName("Freedom"))==0,"Freedom cannot escape Transfigure or spend its cooldown");
        check(c.attack(p,n)!=null,"attempting to restart an ordinary attack is refused during charge");
        before=p.getHitpoints();ticks(f,9);check(p.getHitpoints()==before&&Native950ConstitutionRestoration.charging(p),"no early heal before the tenth tick");
        p.resetMasks();ticks(f,1);
        check(p.getHitpoints()==Math.min(p.getMaxHitpoints(),before+375)&&!Native950ConstitutionRestoration.charging(p),"tenth tick heals250percent of all150actual damage");
        check(p.getNextHits().stream().anyMatch(h->h.getLook()==Hit.HitLook.HEALED_DAMAGE),"Transfigure publishes an actual healing splat");
        check(Native950BossStatus.walkRefusal(p)==null&&Native950BossStatus.attackRefusal(p)==null,"completion releases the selective locks");
        check(p.getVarsManager().getValue(6500)==0&&Native950BuffBar.shown(p,35749)==25,"completion clears pending percentage and publishes verified25tick immunity");
        Native950BossStatus.stun(p,4);Native950BossStatus.bind(p,4);
        check(!p.isStunned()&&Native950BossStatus.walkRefusal(p)==null&&p.isFreezeImmune()&&Native950Abilities.stunImmune(p),"boss stun and bind hooks respect completed Transfigure immunity");
        ticks(f,24);check(Native950ConstitutionRestoration.stunBindImmune(p),"immunity survives twenty-four ticks");
        ticks(f,1);check(!Native950ConstitutionRestoration.stunBindImmune(p)&&Native950BuffBar.shown(p,35749)<0,"immunity and authored buff expire on tick twenty-five");
        Native950BossStatus.bind(p,4);check(Native950BossStatus.walkRefusal(p)!=null,"bind applies normally after Transfigure immunity expires");Native950BossStatus.clearAll(p);
    }
    private static void absorption(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);p.setHitpoints(300);click(f,"Resonance");ticks(f,3);
        check(Native950DefensiveAbilities.resonance(p),"pre-existing Resonance remains live before Transfigure");Native950Abilities.setAdrenaline(p,1000);click(f,"Transfigure");
        int before=p.getHitpoints(),actual=c.scriptedNpcHit(n,p,100,0,false,Hit.HitLook.MELEE_DAMAGE,true);
        check(actual==0&&p.getHitpoints()>before&&Native950ConstitutionRestoration.storedDamage(p)==0,"Resonance-absorbed damage and its healing do not enter Transfigure accumulator");
        before=p.getHitpoints();ticks(f,10);check(p.getHitpoints()==before&&Native950ConstitutionRestoration.stunBindImmune(p),"zero recorded damage gives no heal but still grants immunity");
    }
    private static void capAndLifecycle(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c){
        Player p=f.player;start(f,500);f.give(29239,1);
        check(c.abilitySelfHit(p,100)==100&&f.amount(29239)==0&&p.getHitpoints()==415,"restoration portent heals15HP within the same100damage resolution");
        check(Native950ConstitutionRestoration.storedDamage(p)==100&&p.getVarsManager().getValue(6500)==2500,"same-hit portent healing never subtracts from the accepted Transfigure damage");ticks(f,10);
        check(p.getHitpoints()==665,"Transfigure heals250HP after the portent-affected100damage hit");
        start(f,900);check(c.abilitySelfHit(p,800)==800,"large self-hit remains fully damaging while Transfigure charges");
        p.getEquipment().setEquipmentHpIncrease(210);check(p.getMaxHitpoints()==1200,"fixture changes actual maximum HP with equipment bonus during charge");
        ticks(f,1);check(p.getVarsManager().getValue(6500)==9000,"pending healing updates to75percent of current boosted maximum");
        ticks(f,9);check(p.getHitpoints()==1000,"healing caps at900engineHP using boosted1200maximum");p.getEquipment().setEquipmentHpIncrease(0);
        start(f,100);check(c.abilitySelfHit(p,1)==1,"fractional-heal fixture resolves one engineHP of damage");ticks(f,10);
        check(p.getHitpoints()==101,"native LP conversion rounds2.5engine healing with controlled floor roll");
        start(f,500);c.abilitySelfHit(p,10);int cooldown=Native950Abilities.remaining(p,ability());Native950Abilities.resurrect(p);int before=p.getHitpoints();ticks(f,10);
        check(p.getHitpoints()==before&&!Native950ConstitutionRestoration.charging(p)&&!Native950ConstitutionRestoration.stunBindImmune(p)&&Native950Abilities.remaining(p,ability())==cooldown-10,"resurrection clears delayed healing and locks while retaining cooldown");
        start(f,500);c.abilitySelfHit(p,10);before=p.getHitpoints();Native950UtilityAbilities.close(p);ticks(f,10);
        check(p.getHitpoints()==before&&Native950BossStatus.walkRefusal(p)==null&&p.getVarsManager().getValue(6500)==0,"closing the utility session cancels its delayed heal and pending UI");
        Native950UtilityAbilities.attach(p);start(f,500);p.setHitpoints(0);Native950ConstitutionRestoration.damageResolved(p,500,p);p.setHitpoints(200);ticks(f,10);
        check(p.getHitpoints()==200&&!Native950ConstitutionRestoration.stunBindImmune(p),"lethal damage retires stored healing before a later revival can inherit it");
    }
    private static Native950AbilityBook.Ability ability(){return Native950AbilityBook.byName("Transfigure");}
    private static void refused(Player p,int energy,String why){check(!Native950ConstitutionRestoration.charging(p)&&Native950Abilities.remaining(p,ability())==0&&Native950Abilities.adrenaline(p)==energy,why);}
    private static void start(Native950ProductionUiAcceptance.Fixture f,int hp){Native950Abilities.reset(f.player);f.player.setHitpoints(hp);Native950Abilities.setAdrenaline(f.player,1000);click(f,"Transfigure");check(Native950ConstitutionRestoration.charging(f.player),"real Transfigure activation begins ten-tick charge");}
    private static void click(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){World.currentTime++;Native950Abilities.tick(f.player);Native950BossStatus.tick();f.drain();}}
}
