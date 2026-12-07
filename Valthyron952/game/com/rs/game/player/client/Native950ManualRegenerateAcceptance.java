package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Encrypted Constitution row1 drives the existing adrenaline/health tick owner. */
public final class Native950ManualRegenerateAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950UtilityAbilities.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950ManualRegenerateAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;f.level(Skills.HITPOINTS,99);p.setHitpoints(100);
        Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
        Native950GameSettings.set(p,4107,0);ticks(f,18);
        check(p.getMaxHitpoints()==990,"fixture has9900LP maximum for fractional healing boundaries");
        cast(f);check(!Native950CombatGameplaySettings.regenerating(p),"zero adrenaline cannot start or queue Regenerate");
        Native950Abilities.setAdrenaline(p,1000);p.resetMasks();cast(f);
        check(Native950CombatGameplaySettings.regenerating(p)&&p.getHitpoints()==100&&Native950Abilities.adrenaline(p)==1000,"manual cast starts without upfront healing or payment");
        check(!Native950Abilities.globalBlocked(p)&&!Native950Abilities.inCombatStance(p),"Regenerate does not start GCD or combat stance");
        ticks(f,10);check(p.getHitpoints()==298&&Native950Abilities.adrenaline(p)==0,"ten pulses heal exactly20percent including fractional engine HP");
        check(!Native950CombatGameplaySettings.regenerating(p),"adrenaline exhaustion stops the same owner");
        check(p.getNextHits().size()==10,"each positive Regenerate pulse has one healing splat");
        for(Hit h:p.getNextHits())check(Native950BossHitDisplay.kind(h)==Native950BossHitDisplay.Kind.HEAL,"Regenerate uses native HEAL mark");
        p.setHitpoints(100);p.resetMasks();Native950Abilities.setAdrenaline(p,250);cast(f);ticks(f,3);
        check(p.getHitpoints()==149&&Native950Abilities.adrenaline(p)==0,"partial last pulse preserves total proportional5percent healing");
        p.setHitpoints(100);Native950Abilities.setAdrenaline(p,200);Native950Abilities.combatMark(p);cast(f);
        check(Native950CombatGameplaySettings.regenerating(p),"manual cast can queue while combat stance is active");
        ticks(f,17);check(p.getHitpoints()==100&&Native950Abilities.adrenaline(p)==200,"queued regeneration neither heals nor pays during combat");
        ticks(f,1);check(p.getHitpoints()==119&&Native950Abilities.adrenaline(p)==100,"queued cast begins at combat stance expiry");
        Native950Abilities.combatMark(p);ticks(f,1);
        check(!Native950CombatGameplaySettings.regenerating(p)&&p.getHitpoints()==119&&Native950Abilities.adrenaline(p)==100,"combat re-entry cancels healing without spending the next pulse");
        ticks(f,18);Native950Abilities.setAdrenaline(p,0);
        int[] belt=Native950Toolbelt.snapshot(p),box=Arrays.copyOf(belt,belt.length+1);box[belt.length]=53443;Arrays.sort(box);Native950Toolbelt.restore(p,box);
        Native950GameSettings.set(p,4107,1);p.setHitpoints(100);Native950Abilities.setAdrenaline(p,200);cast(f);ticks(f,2);
        check(p.getHitpoints()==139&&Native950Abilities.adrenaline(p)==0,"manual Regenerate works with an owned Infernal Puzzle Box");Native950Toolbelt.restore(p,belt);
        Native950ArchaeologyState.Relics relics=Native950ArchaeologyState.relics(p);relics.unlocked|=1L<<7;relics.loadouts[relics.active][0]=7;Native950ArchaeologyState.storeRelics(p,relics);
        p.setHitpoints(100);Native950Abilities.setAdrenaline(p,200);cast(f);ticks(f,2);
        check(p.getHitpoints()==139&&Native950Abilities.adrenaline(p)==50,"Persistent Rage continues its fivepercent gain during two manual Regenerate pulses");
        relics.loadouts[relics.active][0]=-1;Native950ArchaeologyState.storeRelics(p,relics);Native950GameSettings.set(p,4107,0);
        p.setHitpoints(985);p.resetMasks();Native950Abilities.setAdrenaline(p,200);cast(f);ticks(f,1);
        check(p.getHitpoints()==990&&p.getNextHits().size()==1&&p.getNextHits().get(0).getDamage()==5,"healing caps at maximum and displays only restored health");
        check(!Native950CombatGameplaySettings.regenerating(p),"reaching full health retires regeneration");
        p.setHitpoints(100);Native950Abilities.setAdrenaline(p,200);Native950Abilities.combatMark(p);cast(f);Native950Abilities.reset(p);
        check(!Native950CombatGameplaySettings.regenerating(p),"reset retires pending manual regeneration");
        Native950Abilities.setAdrenaline(p,200);cast(f);Native950Abilities.attach(p);
        check(!Native950CombatGameplaySettings.regenerating(p),"reattach cannot inherit the prior regeneration request");
        Native950Abilities.close(p);f.drain();check(f.transport.terminalFailure()==null,"manual regeneration preserves native transport");
    }}
    private static void cast(Native950ProductionUiAcceptance.Fixture f){Native950ActionBar.command(f.player,new String[]{"1","Regenerate"});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){Native950Abilities.tick(f.player);f.drain();}}
}
