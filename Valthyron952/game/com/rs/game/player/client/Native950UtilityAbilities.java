package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.packet.PacketRepository;
import io.netty.channel.Channel;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Constitution utilities adapted to the native session, inventory and encounter owners.
 * Cache identities are pinned; mechanics reviewed against current Wiki revisions 26 September 2026. */
public final class Native950UtilityAbilities {
    private static final Object KEY=new Object();
    private static Ability row(int row,int struct,String name,int kind,int level,int cooldown,int gain,int animation,boolean self){return new Ability(4,row,struct,name,kind,level,cooldown,0,gain,animation,self,false,false,65,75,Native950AbilityBook.Effect.EXTERNAL,0,0,0,0,0,0,0,0,0);}
    private static final List<Ability> ROWS=Collections.unmodifiableList(Arrays.asList(
        row(1,14690,"Regenerate",7,1,0,0,0,true),
        row(10,24188,"Sacrifice",1,1,50,90,8108,false),
        new Ability(4,11,24189,"Transfigure",4,1,300,1000,0,0,true,false,false,0,0,Native950AbilityBook.Effect.EXTERNAL,10,0,0,0,0,0,0,25,0),
        new Ability(4,14,28179,"Ice Asylum",4,91,500,1000,0,8807,true,false,false,0,0,Native950AbilityBook.Effect.EXTERNAL,36,0,0,0,0,0,0,0,0),
        row(30,31982,"Storm Shards",1,70,50,90,10236,false),
        new Ability(4,31,31983,"Shatter",3,70,200,150,0,10237,false,false,false,0,0,Native950AbilityBook.Effect.EXTERNAL,0,0,0,0,0,0,0,0,0),
        new Ability(4,32,31984,"Onslaught",4,90,200,1000,0,10235,false,false,false,100,120,Native950AbilityBook.Effect.EXTERNAL,50,0,0,0,0,0,0,0,0),
        new Ability(4,33,33650,"Reprisal",3,85,100,150,0,0,true,false,false,0,0,Native950AbilityBook.Effect.EXTERNAL,10,0,0,0,0,0,0,0,0),
        row(34,37199,"Ingenuity of the Humans",7,1,150,0,0,true),
        row(38,37203,"Limitless",7,1,150,0,0,true),
        row(41,44225,"Eat Food",7,0,0,0,0,true)));
    static List<Ability> abilities(){return ROWS;}
    private static final class State {final Channel owner;final long[] cooldown=new long[42];long limitless;State(Player p){owner=p.getRealChannel();}}
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){Native950Reprisal.attach(p);Native950Onslaught.cancel(p);Native950CombatGameplaySettings.clearRegenerate(p);Native950ConstitutionRestoration.attach(p);Native950EnhancedExcalibur.attach(p);Native950Ingenuity.attach(p);Native950StormShards.attach(p);Native950IceAsylum.attach(p);p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void close(Player p){Native950Reprisal.close(p);p.getTemporaryAttributtes().remove(KEY);Native950Onslaught.cancel(p);Native950CombatGameplaySettings.clearRegenerate(p);Native950ConstitutionRestoration.close(p);Native950EnhancedExcalibur.close(p);Native950Ingenuity.close(p);Native950StormShards.close(p);Native950IceAsylum.close(p);}
    static void reset(Player p,boolean cooldowns){Native950Reprisal.reset(p);Native950Onslaught.cancel(p);Native950CombatGameplaySettings.clearRegenerate(p);Native950ConstitutionRestoration.reset(p);Native950EnhancedExcalibur.reset(p,cooldowns);Native950Ingenuity.reset(p);Native950StormShards.reset(p);Native950IceAsylum.reset(p);State s=state(p);if(s==null)return;s.limitless=0;if(cooldowns)Arrays.fill(s.cooldown,0);Native950BuffBar.clear(p,37214);}
    static void tick(Player p){State s=state(p);if(s==null)return;if(!live(p,s)){reset(p,false);return;}Native950BuffBar.until(p,37214,s.limitless);Native950ConstitutionRestoration.tick(p);Native950EnhancedExcalibur.tick(p);Native950Ingenuity.tick(p);Native950StormShards.tick(p);Native950IceAsylum.tick(p);Native950Onslaught.tick(p);Native950Reprisal.tick(p);}
    static int remaining(Player p,Ability a){State s=state(p);return s==null||a==null||a.book!=4?0:(int)Math.max(0,s.cooldown[a.row]-Native950Abilities.clock(p));}
    /** Brief Respite36604022: Ice itself always starts500ticks; other healing sources may shorten this. */
    static void sharedHealingCooldown(Player p,int ticks){State s=state(p);if(!live(p,s))return;Ability a=Native950AbilityBook.byName("Ice Asylum");s.cooldown[14]=Native950Abilities.clock(p)+ticks;Native950ActionBar.started(p,a,a.struct,ticks);Native950ActionBar.cooldownChanged(p);}
    static boolean limitless(Player p){State s=state(p);return live(p,s)&&s.limitless>Native950Abilities.clock(p);}
    static String adrenalineRefusal(Player p,Ability a){int need=a.kind==Native950AbilityBook.THRESHOLD&&limitless(p)?a.cost:a.requirement();return Native950Abilities.adrenaline(p)<need?"You need "+need/10+"% adrenaline to use "+a.name+".":null;}
    static void cast(Player p,Ability a,int face,int component,int slot,BooleanSupplier mounted){
        State s=state(p);if(a==null||a.book!=4||!live(p,s)||!mounted.getAsBoolean())return;
        String reason=refusal(p,s,a);if(reason!=null){p.sendMessage(reason);return;}
        if(!p.getControlerManager().processButtonClick(face,component,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET))return;
        if(state(p)!=s||!live(p,s)||!mounted.getAsBoolean()||refusal(p,s,a)!=null)return;
        if(a.row==33&&Native950Reprisal.active(p)){Native950Onslaught.cancel(p);Native950Ingenuity.consume(p);Native950Reprisal.release(p);return;}
        int cooldown=a.cooldown;
        if(a.row==41){eat(p);return;}
        if(a.row==1){Native950CombatGameplaySettings.manualRegenerate(p);Native950Ingenuity.consume(p);return;}
        if(a.row==11){
            Native950Onslaught.cancel(p);Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)-Native950AdrenalineCost.cost(p,a,Native950InventionCombatPerks.cost(p,a,a.cost)));
            Native950WeaponSpecials.afterAbility(p,a);Native950ArchaeologyRelicEffects.afterAbility(p,a);
            Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);Native950ConstitutionRestoration.start(p);
            Native950Ingenuity.consume(p);
        }
        else if(a.row==14){
            Native950Onslaught.cancel(p);Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)-Native950AdrenalineCost.cost(p,a,Native950InventionCombatPerks.cost(p,a,a.cost)));
            Native950WeaponSpecials.afterAbility(p,a);Native950ArchaeologyRelicEffects.afterAbility(p,a);
            Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);Native950IceAsylum.start(p);
            Native950DefensiveAbilities.healingCooldown(p,500);Native950EnhancedExcalibur.sharedCooldown(p);Native950Ingenuity.consume(p);
            Item weapon=p.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_WEAPON);
            int key=weapon==null?14932:Native950CacheItems.definition(weapon.getId()).getCSOpcode(686,14932);
            int sequence=Native950OffensiveAbilities.animation(a,key);if(sequence>0)p.setNextAnimation(new Animation(sequence));
            Native950AbilityPresentation.cast(p,a,null,sequence);
        }
        else if(a.row==32){if(!Native950Onslaught.start(p,a))return;}
        else if(a.row==33){
            // Only accepted initial activation replaces an ordinary offensive channel.
            // Its off-GCD repeat above retains the separately documented repeat policy.
            Native950OffensiveAbilities.cancel(p);Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)-Native950AdrenalineCost.cost(p,a,Native950InventionCombatPerks.cost(p,a,a.cost)));
            Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);Native950Reprisal.start(p);Native950Ingenuity.consume(p);
        }
        else if(a.row==34){Native950Onslaught.cancel(p);Native950Ingenuity.activate(p);}
        else if(a.row==38){Native950Onslaught.cancel(p);s.limitless=Native950Abilities.clock(p)+10;Native950BuffBar.until(p,37214,s.limitless);Native950Ingenuity.consume(p);}
        else if(a.row==30||a.row==31){cooldown=shards(p,a);if(cooldown<0)return;}
        else {
            Native950MeleeCombat combat=p.getNative950Combat();NPC target=combat.engagedTarget(p);
            Native950MeleeCombat.Loadout gear;try{gear=combat.loadouts.get(p);}catch(IllegalArgumentException unavailable){p.sendMessage(unavailable.getMessage());return;}
            Native950AbilityLoadout l=sacrificeLoadout(p,gear,target);if(l==null)return;
            String cost=gear.costRefusal(p);if(cost!=null){p.sendMessage(cost);return;}
            int sequence=RS3ClientScriptMap.getMap(a.animationEnum).getIntValue(l.animationKey);
            if(!combat.canCommitTargetEffect(p,target,gear))return;
            if(!Native950DefensiveAbilities.payStrike(p,combat,target,gear)){p.sendMessage("You cannot supply the ammunition or runes for that attack.");return;}
            Native950Onslaught.cancel(p);double chance=Native950Ingenuity.consume(p)?1:l.chance;
            double multiplier=l.prayer*Native950MeleeAbilityExpansion.basicMultiplier(p,l.style)*Native950RangedMagicAbilityExpansion.basicMultiplier(p,l.style,target);
            if(l.style==Native950CombatStyles.MELEE&&Native950OffensiveAbilities.berserk(p)>0)multiplier*=1.75;
            Native950EclipsedSoul.takeCriticals();
            double criticalBonus=Native950Hexes.criticalDamageBonus(target,l.style)+Native950RangedMagicAbilityExpansion.criticalDamageBonus(p,l.style)+Native950CombatRings.criticalDamage(p,target);
            int damage=Native950OffensiveAbilities.hit(l.base,chance,combat.rolls.unit(),combat.rolls.unit(),Native950OffensiveAbilities.basicCritChance(p,l.style,target),l.critLevel,65,75,1,multiplier,combat.rolls.round(),criticalBonus,l.precise);
            int criticals=Native950EclipsedSoul.takeCriticals(),before=target.getHitpoints();
            int actual=combat.abilityHit(p,target,damage,true,l.look(),l.style,a,criticals>0);
            if(actual>0)Native950AbilityExpansion.critical(p,l.style,criticals);
            // Sacrifice37129167: its own hit reaching0 grants full healing even after a phase heal.
            // A subsequent Split Soul kill must not promote this primary hit's quarter-heal.
            Native950DefensiveAbilities.heal(p,before>0&&actual>=before?actual:actual/4);
            Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);Native950Abilities.gainAbilityAdrenaline(p,a);
            if(sequence>0&&Native950CombatStyles.sequence(sequence))p.setNextAnimation(new Animation(sequence));
            Native950AbilityPresentation.cast(p,a,target,sequence);
            Native950AbilityPresentation.impact(p,a,target,sequence);
        }
        s.cooldown[a.row]=Native950Abilities.clock(p)+cooldown;if(cooldown>0)Native950ActionBar.started(p,a,a.struct,cooldown);Native950ActionBar.cooldownChanged(p);
    }
    private static String refusal(Player p,State s,Ability a){
        // Classic Modes37173233 permits ordinary food and weapon specials, not Constitution abilities.
        if(a.row!=41&&Native950ActionBar.classic(p))return "Abilities are unavailable in Classic combat mode.";
        if(p.isLocked()||p.closeInterfaceLocked||p.isNative950ForceMovementActive()||p.getNextWorldTile()!=null||p.isStunned())return Native950Abilities.blockedReason(p);
        String boss=a.row==41?null:Native950BossPlayer.abilityRefusal(p,Native950BossPlayer.AbilityClass.ALL);if(boss!=null)return boss;
        if(p.getSkills().getLevel(Skills.HITPOINTS)<a.level||p.getSkills().getLevelForXp(Skills.HITPOINTS)<a.level)return "You need level "+a.level+" Constitution to use "+a.name+".";
        if(a.row==33&&Native950Reprisal.active(p))return Native950Reprisal.recastRefusal(p);
        if(remaining(p,a)>0||(a.row==10||a.row==11||a.row==14||a.row==30||a.row==31||a.row==32||a.row==33)&&Native950Abilities.globalBlocked(p))return a.name+" is still recharging.";
        if(a.row==33){if(!Native950AbilityUnlocks.has(p,"reprisal"))return "Read a Reprisal ability codex to unlock Reprisal.";return adrenalineRefusal(p,a);}
        if(a.row==32){String tower=Native950BDominionTower.ultimateRefusal(p,a);return tower==null?Native950Onslaught.refusal(p):tower;}
        if(a.row==11){
            if(!Native950DefensiveAbilities.questUnlocked(p,"transfigure",187))return "Complete One Piercing Note to unlock Transfigure.";
            if(p.isStunImmune()||Native950Abilities.stunImmune(p))return "You cannot use this ability while immune to stuns.";
            String tower=Native950BDominionTower.ultimateRefusal(p,a);if(tower!=null)return tower;
            return adrenalineRefusal(p,a);
        }
        if(a.row==14){
            if(!Native950IceAsylum.unlocked(p))return "Read the Codex Ultimatus to unlock Ice Asylum.";
            String tower=Native950BDominionTower.ultimateRefusal(p,a);return tower==null?adrenalineRefusal(p,a):tower;
        }
        if(a.row==1&&Native950Abilities.adrenaline(p)<=0)return "You need some adrenaline to use Regenerate.";
        if(a.row==34&&!Native950AbilityUnlocks.has(p,"ingenuity"))return "Read an Ingenuity of the Humans ability codex to unlock this ability.";
        if(a.row==38){if(!Native950AbilityUnlocks.has(p,"limitless"))return "Read a Limitless ability codex to unlock Limitless.";if(Native950Abilities.adrenaline(p)>=600)return "You have 60% or more adrenaline so Limitless fails to activate.";}
        if(a.row==10||a.row==30||a.row==31){
            if(a.row==10&&!Native950DefensiveAbilities.questUnlocked(p,"sacrifice",187))return "Complete One Piercing Note to unlock Sacrifice.";
            if(a.row!=10&&!Native950AbilityUnlocks.has(p,"storm_shards"))return "Read a Storm Shards and Shatter ability codex to unlock these abilities.";
            if(a.row==31){String energy=adrenalineRefusal(p,a);if(energy!=null)return energy;}
            Native950MeleeCombat c=p.getNative950Combat();NPC n=c==null?null:c.engagedTarget(p);
            if(n==null||n.isDead()||!c.available(p,n)||!p.getControlerManager().canHit(n))return "Select a living combat target first.";
            if(a.row==30&&Native950StormShards.count(p,n)>=10)return "That target already has ten Storm Shards.";
            try{Native950MeleeCombat.Loadout gear=c.loadouts.get(p);if(sacrificeLoadout(p,gear,n)==null||!c.abilityReach(p,n)||a.row!=10&&!c.spellTargetable(p,n,16))return "Move into attack range to use "+a.name+".";return gear.costRefusal(p);}catch(IllegalArgumentException unavailable){return unavailable.getMessage();}
        }
        return null;
    }
    /** Source LP are captured at stacking; Shatter applies100% of those LP instead of scaling
     * potential/prayer twice. This staging is an explicit inference from the current tooltips. */
    private static int shards(Player p,Ability a){
        Native950MeleeCombat c=p.getNative950Combat();NPC n=c.engagedTarget(p);Native950MeleeCombat.Loadout gear;
        try{gear=c.loadouts.get(p);}catch(IllegalArgumentException invalid){p.sendMessage(invalid.getMessage());return -1;}
        Native950AbilityLoadout l=sacrificeLoadout(p,gear,n);if(l==null)return -1;
        String cost=gear.costRefusal(p);if(cost!=null){p.sendMessage(cost);return -1;}
        int sequence=Native950OffensiveAbilities.animation(a,l.animationKey);
        if(!c.canCommitTargetEffect(p,n,gear))return -1;
        if(!Native950DefensiveAbilities.payStrike(p,c,n,gear)){p.sendMessage("You cannot supply the ammunition or runes for that ability.");return -1;}
        if(!c.commitTargetEffect(p,n,gear))return -1;
        Native950Onslaught.cancel(p);double chance=Native950Ingenuity.consume(p)?1:l.chance;
        Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);
        int count=Native950StormShards.count(p,n);
        if(a.row==30){
            Native950Abilities.gainAbilityAdrenaline(p,a);
            double chaos=Native950MeleeAbilityExpansion.basicMultiplier(p,l.style);
            double stored=Native950OffensiveAbilities.uncappedHitLifePoints(l.base,chance,c.rolls.unit(),1,0,l.critLevel,80,90,chaos,l.prayer,0,l.precise);
            if(stored>0)Native950StormShards.add(p,n,stored);
        }else{
            Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)-Native950AdrenalineCost.cost(p,a,Native950InventionCombatPerks.cost(p,a,a.cost)));
            if(count>0&&Native950MeleeFormulas.damagePotential(chance)>0){
                double stored=Native950StormShards.take(p,n);
                double multiplier=Native950RangedMagicAbilityExpansion.basicMultiplier(p,l.style,n)*Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,n,l.style);
                if(l.style==Native950CombatStyles.MELEE&&Native950OffensiveAbilities.berserk(p)>0)multiplier*=1.75;
                Native950EclipsedSoul.takeCriticals();
                double bonus=Native950Hexes.criticalDamageBonus(n,l.style)+Native950RangedMagicAbilityExpansion.criticalDamageBonus(p,l.style)+Native950CombatRings.criticalDamage(p,n);
                int damage=Native950OffensiveAbilities.hit(stored,1,0,c.rolls.unit(),Native950OffensiveAbilities.basicCritChance(p,l.style,n),l.critLevel,100,100,1,multiplier,c.rolls.round(),bonus,0);
                int criticals=Native950EclipsedSoul.takeCriticals();int actual=c.abilityHit(p,n,damage,true,l.look(),l.style,a,criticals>0);
                if(actual>0)Native950AbilityExpansion.critical(p,l.style,criticals);
            }
        }
        if(sequence>0)p.setNextAnimation(new Animation(sequence));Native950AbilityPresentation.cast(p,a,n,sequence);Native950AbilityPresentation.impact(p,a,n,sequence);
        return a.row==31&&count==0?0:a.cooldown;
    }
    static Native950AbilityLoadout sacrificeLoadout(Player p,Native950MeleeCombat.Loadout gear,NPC target){
        Native950NpcCombatProfile profile=target==null?null:target.getNative950CombatProfile();if(profile==null)return null;
        int defence=Native950CombatPrayer.npcDefenceLevel(target,profile.defenceLevel);
        // Sacrifice explicitly permits bare hands; this does not relax weapon-only ability rows.
        Native950AbilityLoadout l=gear.melee!=null&&gear.melee.main.itemId<0
                ?Native950AbilityLoadout.basic(p,gear,profile,defence):Native950AbilityLoadout.of(p,gear,profile,defence);
        return l==null?null:l.against(target);
    }
    private static void eat(Player p){for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(item==null||!Native950Food.supports(item.getId()))continue;Native950Food.Result result=Native950Food.eat(p,Native950Skilling.containers(p),slot,item.getId());if(!result.accepted)p.sendMessage(result.reason);else {Native950Onslaught.cancel(p);p.getInventory().refresh();}return;}p.sendMessage("You have no supported food in your backpack.");}
    public static void verify(){Native950Reprisal.verify();Native950Onslaught.verify();Native950AbilityBook.pins("/native950/utility-abilities-950.properties");for(Ability a:ROWS){GeneralRequirementMap m=GeneralRequirementMap.getMap(a.struct);if(RS3ClientScriptMap.getMap(6737).getIntValue(a.row)!=a.struct||!a.name.equals(m.getStringValue(2794))||m.getIntValue(2807)!=a.level||m.getIntValue(2796)!=a.cooldown||m.getIntValue(2799)!=a.kind||m.getIntValue(2800)!=a.gain||(a.row==11||a.row==14||a.row==33)&&(m.getIntValue(2798)!=a.cost||m.getIntValue(3740)!=a.effectTicks)||a.row==34&&m.getIntValue(3740)!=10)throw new IllegalStateException("Changed Constitution row "+a.name);}}
}
