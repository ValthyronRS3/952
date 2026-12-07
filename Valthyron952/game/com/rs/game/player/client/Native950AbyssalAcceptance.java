package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Disposable real950 equipment, damage hooks, target status, no-aggro spread and Jaws input. */
public final class Native950AbyssalAcceptance {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native Abyssal Parasite/Jaws: "+checks+" checks; real950 variants, impact-time weapons, bleed timing, target UI, no-aggro death spread and adrenaline.");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;Native950MeleeCombat.Rolls rolls=new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int m){return 0;}public double unit(){return 0;}public double round(){return 1;}};
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),rolls,new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});List<NPC> actors=new ArrayList<>();c.attach(p);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
        try{
            for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS})f.level(skill,99);f.level(Skills.SMITHING,110);p.setHitpoints(990);p.setNextWorldTile(null);p.setLocation(new WorldTile(3259,3235,0));World.updateEntityRegion(p);
            for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++)p.getEquipment().getItems().set(slot,null);Native950AbyssalParasite.verify();
            NPC target=add(c,actors,3258,3235);Native950TargetHud.attach(p);Native950TargetHud.bootstrap(p);
            for(int id:new int[]{52931,52933,52935,52936}){
                Native950AbyssalParasite.clear(target);p.getEquipment().getItems().set(3,new Item(id));check(Native950AbyssalParasite.scourge(p),"Usable cache Scourge passive identity "+id);
                hit(c,p,target,100,false,null);check(Native950AbyssalParasite.count(target)==1,"Positive melee impact applies exactly one stack for variant "+id);
            }
            Native950AbyssalParasite.clear(target);p.getEquipment().getItems().set(3,new Item(52934));hit(c,p,target,100,false,null);check(Native950AbyssalParasite.count(target)==0,"Broken Scourge cannot apply a passive despite retaining its struct");
            p.getEquipment().getItems().set(3,new Item(52931));hit(c,p,target,0,false,null);check(Native950AbyssalParasite.count(target)==0,"Zero actual melee hit does not add a stack");
            c.abilityDotHit(p,target,100,false,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE);check(Native950AbyssalParasite.count(target)==1,"Actual melee bleed tick adds a Scourge stack");
            p.getEquipment().getItems().set(3,new Item(1215));c.abilityDotHit(p,target,100,false,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE);check(Native950AbyssalParasite.count(target)==1,"Swapping the Scourge before bleed impact prevents another stack");
            Native950TargetHud.select(p,target);check(p.getVarsManager().getBitValue(51063)==0,"Parasite target icon is not invented on first application");int hp=target.getHitpoints();
            advance(c,2);check(target.getHitpoints()==hp,"No parasite damage before three ticks");advance(c,1);check(hp-target.getHitpoints()==1,"One-stack first hit is floor18LP converted once to1engineHP");check(Native950AbyssalParasite.count(target)==1,"Parasite tick never applies its own Scourge stack");
            Native950TargetHud.select(p,target);check(p.getVarsManager().getBitValue(51063)==0,"Icon waits one tick after first bleed");advance(c,1);Native950TargetHud.select(p,target);check(p.getVarsManager().getBitValue(51063)==1&&p.getVarsManager().getBitValue(51064)==1,"Real target varbits publish the native Parasite count at tick4");
            advance(c,11);check(hp-target.getHitpoints()==5&&Native950AbyssalParasite.count(target)==0,"Initial application deals five hits and expires after15ticks");Native950TargetHud.select(p,target);check(p.getVarsManager().getBitValue(51063)==0&&p.getVarsManager().getBitValue(51064)==0,"Expired Parasite clears target presence and count");
            p.getEquipment().getItems().set(3,new Item(52931));for(int i=0;i<55;i++)hit(c,p,target,1,false,null);check(Native950AbyssalParasite.count(target)==50,"Real repeated hits share one50-stack target cap");p.getEquipment().getItems().set(3,new Item(1215));hp=target.getHitpoints();advance(c,3);check(hp-target.getHitpoints()==93,"Fifty stacks use937LP minimum, independent of ability damage");
            NPC near=add(c,actors,3257,3235),far=add(c,actors,3255,3235);check(!near.isNative950CombatEngaged(),"Spread destination starts idle");target.setHitpoints(1);c.reactionHit(p,target,1,Hit.HitLook.REGULAR_DAMAGE);check(Native950AbyssalParasite.count(near)==25&&Native950AbyssalParasite.count(far)==0,"Death spreads half stacks within5x5 and excludes a target three tiles away");hp=near.getHitpoints();advance(c,3);check(near.getHitpoints()<hp&&!near.isNative950CombatEngaged(),"Spread bleed deals real damage without provoking an idle monster");
            Native950AbyssalParasite.clear(c);NPC jaws=add(c,actors,3258,3235);jaws(f,c,jaws);spikes(f,c,actors);
        }finally{Native950AbyssalParasite.clear(c);Native950MeleeAbilityExpansion.reset(p);Native950TargetHud.close(p);c.detach(p);c.clear();Native950Abilities.close(p);for(NPC actor:actors)World.removeNative950Npc(actor);}
    }}
    private static void jaws(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;Ability basic=Native950AbilityBook.byRow(1,16);p.getEquipment().getItems().set(3,new Item(1215));p.getEquipment().getItems().set(0,new Item(52926));
        Native950MeleeAbilityExpansion.afterStrike(p,n,new Native950OffensiveAbilities.Strike(Native950MeleeAbilityExpansion.SLAUGHTER,0,-1,null,1000,1,1,0,99,null),0,c,c.rolls);
        Native950AbyssalParasite.apply(p,n,5);check(Native950MeleeAbilityExpansion.uniqueMeleeBleeds(n)==2,"Parasite is one true melee bleed regardless of stack count");
        Native950Abilities.setAdrenaline(p,0);hit(c,p,n,100,true,basic);check(Native950Abilities.adrenaline(p)==40,"A real primary damaging basic adds2percent per true bleed");hit(c,p,n,100,false,basic);check(Native950Abilities.adrenaline(p)==40,"Secondary hit cannot generate Jaws adrenaline again");hit(c,p,n,0,true,basic);check(Native950Abilities.adrenaline(p)==40,"Zero-damage basic generates no Jaws bonus");
        for(int id:new int[]{52928,52929}){p.getEquipment().getItems().set(0,new Item(id));Native950Abilities.setAdrenaline(p,0);hit(c,p,n,100,true,basic);check(Native950Abilities.adrenaline(p)==(id==52928?40:0),"Used Jaws works and broken Jaws is rejected "+id);}p.getEquipment().getItems().set(0,new Item(52926));
        check(c.attack(p,n)==null,"Natural Instinct uses an actual living PvM encounter");Native950AbilityUnlocks.grant(p,"natural_instinct");Native950Abilities.setAdrenaline(p,1000);Native950ActionBar.command(p,new String[]{"1","Natural Instinct"});f.nativeButton(1430,66,-1,-1);f.drain();check(Native950DefensiveAbilities.effectRemaining(p,13)>0,"Actual native Natural Instinct cast for Jaws");Native950Abilities.setAdrenaline(p,0);hit(c,p,n,100,true,basic);check(Native950Abilities.adrenaline(p)==80,"Natural Instinct doubles the Jaws contribution exactly once");
        Native950DefensiveAbilities.clearEffects(p);Native950MeleeAbilityExpansion.clearDotsOn(p,n);Native950AbyssalParasite.clear(n);Native950Abilities.setAdrenaline(p,0);hit(c,p,n,100,true,basic);check(Native950Abilities.adrenaline(p)==0,"Cleansed target has no stale Jaws bonus");
    }
    private static void spikes(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,List<NPC> actors){
        Player p=f.player;p.getEquipment().getItems().set(4,new Item(45543));p.getEquipment().getItems().set(7,new Item(1089));NPC n=add(c,actors,3258,3235);
        for(int id:new int[]{47071,52938,52939,57390}){Native950AbyssalParasite.clear(n);Native950SmithingSpikes.reset(p);p.getEquipment().getItems().set(13,new Item(id,2));c.scriptedNpcHit(n,p,0,0,false,Hit.HitLook.MELEE_DAMAGE,true);check(Native950AbyssalParasite.count(n)==(id==47071?0:1),"Only damaging abyssal spike variants apply a parasite "+id);}
    }
    private static NPC add(Native950MeleeCombat c,List<NPC> actors,int x,int y){NPC n=NPC.createNative950(12353,new WorldTile(x,y,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);c.register(n);n.setHitpoints(50000);actors.add(n);return n;}
    private static void hit(Native950MeleeCombat c,Player p,NPC n,int damage,boolean primary,Ability ability){c.abilityHit(p,n,damage,primary,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE,ability);}
    private static void advance(Native950MeleeCombat c,int ticks){for(int i=0;i<ticks;i++){c.tick++;Native950AbyssalParasite.tick(c);}}
}
