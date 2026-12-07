package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.ChargesManagerNew.ChargesData;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Admission and live shield ownership through encrypted native ability-bar operations. */
public final class Native950DefensiveLifecycleAcceptance {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;System.out.println("ok "+checks+" "+why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Native950DefensiveLifecycleAcceptance "+checks+" checks");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS,Skills.RANGE,Skills.MAGIC})f.level(skill,99);
        Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return true;}public int damage(int max){return 0;}public double unit(){return .5;}public double round(){return 1;}},new Native950MeleeCombat.Rewards(){public void hit(Player p,NPC n,int d){}public void death(NPC n,Player p){}});
        NPC n=NPC.createNative950(12353,new WorldTile(3258,3235,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);
        try{
            p.setLocation(new WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();p.setHitpoints(100);World.updateEntityRegion(p);
            c.attach(p);Native950Abilities.attach(p);Native950Abilities.bootstrap(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
            c.register(n,new Native950NpcCombatProfile(12353,1,126,10000,1,1,0,10,3,3,-1,-1,-1,0,0,"Defence lifecycle target",false,false,false,3,0,0,1,-1,new int[]{90,90,90,90},0,1,false),true);
            p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));
            for(String unlock:new String[]{"sacrifice","devotion","divert","natural_instinct","limitless"})Native950AbilityUnlocks.grant(p,unlock);
            check(c.attack(p,n)==null,"lifecycle fixture admits the real target and current sword/shield");
            classic(f,c,n);stalling(f,c,n);shields(f);
            check(f.transport.terminalFailure()==null,"defensive lifecycle preserves native transport");
        }finally{Native950Abilities.close(p);c.detach(p);c.clear();World.removeNative950Npc(n);}
    }}
    private static void classic(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;Native950Abilities.reset(p);check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC),"enter Classic through the actual mode owner");
        Native950Abilities.setAdrenaline(p,300);
        check(!Native950Abilities.basicAttack(p)&&Native950Abilities.adrenaline(p)==300,"Classic basic attack cannot generate adrenaline");
        ticks(f,49);check(Native950Abilities.adrenaline(p)==300,"Classic special energy neither drains nor refills before fifty ticks");
        ticks(f,1);check(Native950Abilities.adrenaline(p)==400,"Classic restores exactly ten percent special energy on tick fifty");
        Native950Abilities.setAdrenaline(p,950);ticks(f,50);check(Native950Abilities.adrenaline(p)==1000,"Classic periodic refill caps special energy at one hundred percent");
        for(String name:new String[]{"Anticipation","Freedom","Provoke","Resonance","Preparation","Bash","Reflect","Debilitate","Revenge","Barricade","Rejuvenate","Immortality","Natural Instinct","Devotion","Divert","Cease","Sacrifice","Limitless","Regenerate"}){
            Native950Abilities.reset(p);int energy=name.equals("Limitless")?500:1000;Native950Abilities.setAdrenaline(p,energy);int hp=n.getHitpoints();
            click(f,name);
            check(Native950Abilities.remaining(p,Native950AbilityBook.byName(name))==0&&Native950Abilities.adrenaline(p)==energy&&n.getHitpoints()==hp&&!Native950Abilities.globalBlocked(p),"Classic rejects "+name+" without damage, energy or cooldown changes");
        }
        check(!Native950DefensiveAbilities.ceasing(p)&&!Native950CombatGameplaySettings.regenerating(p),"Classic cannot start Cease or queued Regenerate");
        Native950GameSettings.set(p,4107,1);Native950Abilities.setAdrenaline(p,300);Native950Abilities.combatMark(p);int hp=p.getHitpoints();ticks(f,20);
        check(p.getHitpoints()==hp&&!Native950CombatGameplaySettings.regenerating(p)&&p.getVarsManager().getBitValue(24939)==0,"automatic Regenerate never spends Classic special energy on healing");
        p.addFoodDelay(-1);f.give(379,1);click(f,"Eat Food");
        check(f.amount(379)==0&&p.getHitpoints()>hp,"ordinary Eat Food remains usable in Classic");
        p.setStunDelay(com.rs.utils.Utils.currentTimeMillis()+60_000);p.addFoodDelay(-1);f.give(379,1);hp=p.getHitpoints();click(f,"Eat Food");
        check(f.amount(379)==1&&p.getHitpoints()==hp&&p.isStunned(),"ordinary combat stun still refuses Eat Food without spending inventory");p.setStunDelay(0);
        Native950GameSettings.set(p,4107,0);check(Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL),"return from Classic through actual mode owner");
        Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,500);click(f,"Bash");
        check(Native950Abilities.remaining(p,Native950AbilityBook.byName("Bash"))>0,"same Bash equipment and target work in Full Manual");
        Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,500);click(f,"Limitless");
        check(Native950UtilityAbilities.limitless(p),"same unlocked Limitless works below60percent in Full Manual");
        Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);click(f,"Berserk");
        int duration=Native950OffensiveAbilities.berserk(p),cooldown=Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("Berserk"));
        check(duration>0&&cooldown>0,"actual Berserk has a live effect and cooldown before mode transitions");
        Native950Abilities.setAdrenaline(p,300);Native950ActionBar.selectMode(p,Native950ActionBar.MODE_REVOLUTION);
        check(Native950OffensiveAbilities.berserk(p)==duration&&Native950Abilities.adrenaline(p)==300,"Full Manual to Revolution preserves Berserk and energy");
        Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
        check(Native950OffensiveAbilities.berserk(p)==duration&&Native950Abilities.adrenaline(p)==300,"Revolution to Full Manual preserves Berserk and energy");
        click(f,"Regenerate");check(Native950CombatGameplaySettings.regenerating(p),"manual Regenerate queues while the Berserk cast keeps combat stance");
        Native950ActionBar.selectMode(p,Native950ActionBar.MODE_CLASSIC);
        check(Native950OffensiveAbilities.berserk(p)==0&&Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("Berserk"))==cooldown&&Native950Abilities.adrenaline(p)==300,"crossing to Classic clears Berserk without resetting its cooldown or special energy");
        check(!Native950CombatGameplaySettings.regenerating(p)&&p.getVarsManager().getBitValue(24939)==0,"crossing to Classic cancels queued Regenerate and its authored overlay");
        Native950ActionBar.selectMode(p,Native950ActionBar.MODE_FULL_MANUAL);
        check(Native950OffensiveAbilities.remaining(p,Native950AbilityBook.byName("Berserk"))==cooldown&&Native950Abilities.adrenaline(p)==300,"crossing back preserves remaining cooldown and transfers the same energy");
    }
    private static void stalling(Native950ProductionUiAcceptance.Fixture f,Native950MeleeCombat c,NPC n){
        Player p=f.player;
        for(String name:new String[]{"Reflect","Revenge","Devotion"}){
            Native950AbilityBook.Ability ability=Native950AbilityBook.byName(name);c.stop(p);Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,499);click(f,name);
            check(Native950Abilities.remaining(p,ability)==0&&Native950Abilities.adrenaline(p)==499,"targetless "+name+" still refuses below the fifty-percent admission threshold");
            Native950Abilities.setAdrenaline(p,500);click(f,name);
            check(Native950DefensiveAbilities.effectRemaining(p,ability.row)>0&&Native950Abilities.adrenaline(p)==500&&Native950Abilities.globalBlocked(p),"targetless "+name+" starts its effect and GCD without spending fifteen percent");
            Native950Abilities.reset(p);n.setHitpoints(n.getMaxHitpoints());check(c.attack(p,n)==null,"real target reacquired for "+name);Native950Abilities.setAdrenaline(p,500);click(f,name);
            check(Native950DefensiveAbilities.effectRemaining(p,ability.row)>0&&Native950Abilities.adrenaline(p)==350,"selected-target "+name+" still pays fifteen percent");
            Native950Abilities.reset(p);click(f,"Cease");check(Native950DefensiveAbilities.ceasing(p)&&c.selectedTarget(p)==n,"Cease retains the target before "+name);Native950Abilities.setAdrenaline(p,500);click(f,name);
            check(Native950Abilities.adrenaline(p)==350,"Cease does not turn selected-target "+name+" into a free cast");
            Native950Abilities.reset(p);n.setHitpoints(0);Native950Abilities.setAdrenaline(p,500);click(f,name);
            check(Native950DefensiveAbilities.effectRemaining(p,ability.row)>0&&Native950Abilities.adrenaline(p)==500,"dead selected target no longer charges "+name);n.setHitpoints(n.getMaxHitpoints());
            c.stop(p);Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,150);click(f,"Limitless");click(f,name);
            check(Native950UtilityAbilities.limitless(p)&&Native950DefensiveAbilities.effectRemaining(p,ability.row)>0&&Native950Abilities.adrenaline(p)==150,"Limitless lowers targetless "+name+" admission without creating a payment");
            Native950Abilities.reset(p);check(c.attack(p,n)==null,"Limitless target reacquired for "+name);Native950Abilities.setAdrenaline(p,150);click(f,"Limitless");click(f,name);
            check(Native950DefensiveAbilities.effectRemaining(p,ability.row)>0&&Native950Abilities.adrenaline(p)==0,"Limitless selected-target "+name+" consumes its actual fifteen-percent cost");
            c.stop(p);Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,149);click(f,"Limitless");click(f,name);
            check(Native950Abilities.remaining(p,ability)==0&&Native950Abilities.adrenaline(p)==149,"targetless "+name+" retains the normal Limitless minimum");
        }
        Native950Abilities.reset(p);check(c.attack(p,n)==null,"normal target remains usable after stalling cases");
    }
    private static void shields(Native950ProductionUiAcceptance.Fixture f){
        Player p=f.player;Native950Abilities.reset(p);p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1173));check(Native950DefensiveAbilities.shieldTier(p)==0,"shield injected into a wrong worn slot is not a physical shield");
        p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(45528));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173,2));
        check(Native950DefensiveAbilities.shieldTier(p)==0,"stacked shield cannot supply a defensive tier");
        Item defender=new Item(36161);defender.setChargesData(new ChargesData(36160,36161,36162,100000,1));p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,defender);
        check(Native950DefensiveAbilities.shieldTier(p)==45,"charged tier90 defender supplies the verified half tier");
        for(String name:new String[]{"Resonance","Preparation","Reflect","Revenge","Barricade","Rejuvenate","Immortality","Divert","Debilitate"}){
            Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);p.setHitpoints(100);defender.setChargesData(new ChargesData(36160,36161,36162,100000,1));
            click(f,name);Native950AbilityBook.Ability a=Native950AbilityBook.byName(name);
            check(Native950DefensiveAbilities.effectRemaining(p,a.row)>0,"charged defender admits and retains "+name);
            defender.setChargesData(new ChargesData(36160,36161,36162,100000,0));int hp=p.getHitpoints();
            check(Native950DefensiveAbilities.effectRemaining(p,a.row)==0,"saved charge exhaustion immediately invalidates "+name+" before item morph");
            ticks(f,1);check(p.getHitpoints()==hp,"exhausted shield cannot produce another "+name+" healing pulse");
        }
        for(String name:new String[]{"Resonance","Revenge","Barricade","Rejuvenate","Immortality","Divert"}){
            Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,1000);click(f,name);
            check(Native950Abilities.remaining(p,Native950AbilityBook.byName(name))==0&&Native950Abilities.adrenaline(p)==1000,"depleted defender cannot begin "+name);
        }
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(36162));check(Native950DefensiveAbilities.shieldTier(p)==0,"authored broken defender supplies no defensive tier");
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950Abilities.reset(p);Native950Abilities.setAdrenaline(p,500);click(f,"Resonance");
        check(Native950DefensiveAbilities.resonance(p),"valid physical shield begins Resonance");
        p.getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));check(!Native950DefensiveAbilities.resonance(p),"replacing even the same shield definition cancels the held-object effect");
    }
    private static void click(Native950ProductionUiAcceptance.Fixture f,String name){Native950ActionBar.command(f.player,new String[]{"1",name});f.nativeButton(1430,66,-1,-1);f.drain();}
    private static void ticks(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){Native950Abilities.tick(f.player);f.drain();}}
}
