package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.client.Native950AbilityBook.Effect;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Current special damage on cache-authored main/off-hand ownership. Struct28430 is the
 * real universal special input, not evidence for a weapon-specific cast animation. */
public final class Native950MeleeWeaponSpecials {
    public static final Ability SHOVE=special(311,"Shove",250,0,0,false);
    public static final Ability SLICE_AND_DICE=special(301,"Slice & Dice",500,180,220,true);
    public static final Ability DRACONIC_PUNCTURE=special(302,"Draconic Puncture",250,125,155,false);
    public static final Ability DRACONIC_CLEAVE=special(303,"Draconic Cleave",250,275,315,false);
    public static final Ability HEALING_BLADE=special(304,"Healing Blade",500,185,215,false);
    public static final Ability DRACONIC_BLOW=special(305,"Draconic Blow",200,240,280,false);
    public static final Ability ARMADYLS_JUDGEMENT=special(306,"Armadyl's Judgement",500,400,480,false);
    public static final Ability RAMPAGE=new Ability(1,307,28430,"Rampage",2,1,0,1000,0,0,true,false,false,0,0,Effect.EXTERNAL,100,0,0,0,0,0,0,0,0);
    public static final Ability ENERGY_DRAIN=special(308,"Energy Drain",500,75,85,false);
    public static final Ability POWERSTAB=new Ability(1,309,28430,"Powerstab",2,1,0,500,0,0,false,true,false,260,320,Effect.EXTERNAL,0,0,0,0,0,0,0,0,2);
    public static final Ability IGNEOUS_SHOWDOWN=new Ability(1,310,28430,"Igneous Showdown",2,1,100,500,0,0,false,true,false,260,300,Effect.EXTERNAL,0,0,0,0,0,0,0,0,0);
    private static final int RAMPAGE_STATUS=Native950BuffBar.RAMPAGE;
    private static final Object KEY=new Object();
    private static Object verified;
    private Native950MeleeWeaponSpecials(){}
    private static Ability special(int row,String name,int cost,int min,int max,boolean dual){return new Ability(1,row,28430,name,2,1,0,cost,0,0,false,false,dual,min,max,Effect.EXTERNAL,0,0,0,0,0,0,0,0,0);}
    private static final Ability[] SPECIALS={SHOVE,SLICE_AND_DICE,DRACONIC_PUNCTURE,DRACONIC_CLEAVE,HEALING_BLADE,DRACONIC_BLOW,ARMADYLS_JUDGEMENT,RAMPAGE,ENERGY_DRAIN,POWERSTAB,IGNEOUS_SHOWDOWN};
    public static boolean owns(Ability a){for(Ability special:SPECIALS)if(a==special)return true;return false;}
    static Ability byName(String name){for(Ability a:SPECIALS)if(a.name.equals(name))return a;return null;}
    private static ItemDefinitions worn(Player p,int slot){
        if(p==null||Cache.STORE==null||!Cache.isFlatReadOnly())return null;
        Item item=p.getEquipment().getItem(slot);if(item==null||item.getAmount()!=1)return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d==null||d.isNoted()||d.equipSlot!=slot||d.getCSOpcode(2825,0)!=1||d.getCSOpcode(3267,0)<=0)return null;
        boolean wearable=false;if(d.inventoryOptions!=null)for(String option:d.inventoryOptions)if("Wear".equalsIgnoreCase(option)||"Wield".equalsIgnoreCase(option))wearable=true;
        return wearable?d:null;
    }
    public static Ability selected(Player p){
        ItemDefinitions held=worn(p,3);if(held==null)return null;
        ItemDefinitions source=held;int parent=held.getCSOpcode(4338,-1);if(parent>=0)source=Native950CacheItems.definition(parent);
        if(source==null)return null;
        for(Ability a:SPECIALS)if(a.name.equals(source.getStringOpcode(4333))&&source.getCSOpcode(4332,0)==a.cost){if(a==IGNEOUS_SHOWDOWN&&!Native950EkZekKil.physical(p))return null;verify();return a;}
        return null;
    }
    static String refusal(Player p,Ability a){
        if(!owns(a))return null;
        if(selected(p)!=a)return "Equip the matching melee weapon to use "+a.name+".";
        if(a==SLICE_AND_DICE){
            ItemDefinitions main=worn(p,3),off=worn(p,5);boolean matched=false;
            if(off!=null)for(int param:new int[]{4335,4336,6183,6883})if(main.getCSOpcode(param,-1)==off.getId())matched=true;
            if(!matched)return "Slice & Dice requires a matching off-hand dragon claw.";
        }
        return null;
    }
    static double chance(Ability a,double chance){return Math.max(0,Math.min(1,chance*(a==DRACONIC_PUNCTURE?1.15:a==DRACONIC_BLOW?1.25:1)));}
    static int[] window(Ability a,int hit){return a==IGNEOUS_SHOWDOWN&&hit>0?new int[]{245,265}:a==SLICE_AND_DICE?(hit==0?new int[]{180,220}:hit==1?new int[]{90,110}:new int[]{45,55}):new int[]{a.minPercent,a.maxPercent};}
    static Integer primaryDamage(Player p,Ability a,NPC target,Native950AbilityLoadout load,double prayer,double critical,Native950MeleeCombat.Rolls rolls){
        if(!owns(a))return null;if(a==SHOVE)return 0;int[] w=window(a,0);
        return Native950OffensiveAbilities.hit(load.base,chance(a,load.chance),rolls.unit(),rolls.unit(),critical,load.critLevel,w[0],w[1],1,prayer,rolls.round(),Native950Hexes.criticalDamageBonus(target,a.style())+Native950CombatRings.criticalDamage(p,target),load.precise);
    }
    private static final class Followup {
        final NPC target;final Native950OffensiveAbilities.Strike strike;final long cast;int hit=2;
        Followup(NPC target,Native950OffensiveAbilities.Strike strike,long cast){this.target=target;this.strike=strike;this.cast=cast;}
    }
    private static final class State {final List<Followup> pending=new ArrayList<>();long lastTick=-1,rampageUntil;}
    private static State state(Player p){Object value=p.getTemporaryAttributtes().get(KEY);if(value instanceof State)return (State)value;State s=new State();p.getTemporaryAttributtes().put(KEY,s);return s;}
    /** Current Rampage37070855: floor10% from each current combat level, including Necromancy.
     * Temporary skill boost37148963 supplies the ordinary non-stacking visible-boost rule. */
    static boolean self(Player p,Ability a){
        if(a!=RAMPAGE||p==null)return false;
        int drained=0;
        for(int skill:new int[]{Skills.ATTACK,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC,Skills.NECROMANCY}){
            int current=p.getSkills().getLevel(skill),amount=rampageDrain(current);drained+=amount;p.getSkills().set(skill,current-amount);
        }
        int current=p.getSkills().getLevel(Skills.STRENGTH),base=p.getSkills().getLevelForXp(Skills.STRENGTH);
        p.getSkills().set(Skills.STRENGTH,Native950PotionEffects.boost(current,base,0,10+drained/4));
        State s=state(p);s.rampageUntil=Native950Abilities.clock(p)+100;Native950BuffBar.until(p,RAMPAGE_STATUS,s.rampageUntil);return true;
    }
    static int rampageDrain(int current){return Math.max(0,current)/10;}
    static int rampageRemaining(Player p){
        if(p==null||!p.isNative950()||!p.isActive()||p.isDead()||p.hasFinished()||!Native950Abilities.attached(p))return 0;
        Object value=p.getTemporaryAttributtes().get(KEY);return value instanceof State?(int)Math.max(0,((State)value).rampageUntil-Native950Abilities.clock(p)):0;
    }
    static double rampageHitChance(Player p){return rampageRemaining(p)>0?.9:1;}
    /** Average damage36971624 lists only the separate stat boost for DoTs. Passive damage
     * such as Crackling is excluded by the shared caller before reaching this multiplier. */
    static double rampageDamage(Player p,int style,boolean dot){return style==Native950CombatStyles.MELEE&&!dot&&rampageRemaining(p)>0?1.2:1;}
    static boolean afterStrike(Player p,NPC target,Native950OffensiveAbilities.Strike strike,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(!owns(strike.ability))return false;
        if(strike.ability==SHOVE){Native950SpearShove.apply(p,target,strike);return true;}
        if(strike.ability==IGNEOUS_SHOWDOWN){
            Native950BuffBar.until(p,Native950BuffBar.IGNEOUS_SHOWDOWN_COOLDOWN,Native950Abilities.clock(p)+Native950OffensiveAbilities.remaining(p,strike.ability));
            if(Native950EkZekKil.repeatedCast(p,target)){Native950Abilities.gainAdrenaline(p,150);for(int hit=1;hit<=3;hit++)emit(p,target,strike,hit,combat,rolls);}
            return true;
        }
        if(strike.ability==POWERSTAB){
            // Powerstab37070860 prose says25 total; its tooltip says25 additional.
            // Follow the prose cap and the authored5x5 footprint, retaining that source conflict.
            int extra=0;for(NPC other:combat.targetsAt(p,new WorldTile(p),Integer.MAX_VALUE,2)){
                if(other==target)continue;emit(p,other,strike,0,combat,rolls,false);if(++extra>=24)break;
            }return true;
        }
        if(strike.ability==SLICE_AND_DICE||strike.ability==DRACONIC_PUNCTURE)emit(p,target,strike,1,combat,rolls);
        // Current Wiki-linked May2024 recording shows two paired impacts one tick apart;
        // the older named weapon implementation independently has the same relative cadence.
        if(strike.ability==SLICE_AND_DICE&&!target.isDead()&&!target.hasFinished())state(p).pending.add(new Followup(target,strike,Native950Abilities.clock(p)));
        return true;
    }
    /** Called once by the admitted primary-hit transaction, before nested prayer damage.
     * Healing Blade uses the rolled damage before the hit cap and the victim's remaining HP.
     * The current source does not establish restoration on an immune zero-damage hit. */
    static void afterPersonalHit(Player p,NPC target,Ability ability,int personalEngineDamage,int actual) {
        if(ability!=HEALING_BLADE||p==null||actual<=0||personalEngineDamage<=0)return;
        Native950DefensiveAbilities.heal(p,personalEngineDamage/2);
        p.getPrayer().restorePrayer(personalEngineDamage/4); //2.5% of life points; prayer is not engine HP.
    }
    private static void emit(Player p,NPC target,Native950OffensiveAbilities.Strike strike,int hit,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        emit(p,target,strike,hit,combat,rolls,true);
    }
    private static void emit(Player p,NPC target,Native950OffensiveAbilities.Strike strike,int hit,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls,boolean primary){
        if(target.isDead()||target.hasFinished())return;
        // Shared consume supplies ordinaryCrit for melee Strike snapshots, excluding
        // Greater Fury's primary-only guarantee; target-specific rings are retargeted.
        int[] w=window(strike.ability,hit);double damageRoll=rolls.unit(),criticalRoll=rolls.unit(),critChance=strike.critChance-strike.ringCriticalChance+Native950CombatRings.criticalChance(p,target);
        int beforeCriticals=Native950EclipsedSoul.pendingCriticals();
        int damage=Native950OffensiveAbilities.hit(strike.base,chance(strike.ability,primary?strike.chance:strike.hitChance(combat,p,target)),damageRoll,criticalRoll,critChance,strike.strength,w[0],w[1],1,strike.prayer,rolls.round(),Native950Hexes.criticalDamageBonus(target,Native950CombatStyles.MELEE)+Native950CombatRings.criticalDamage(p,target),strike.loadout==null?0:strike.loadout.precise);
        combat.abilityHit(p,target,damage,primary,Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE,strike.ability,Native950EclipsedSoul.pendingCriticals()>beforeCriticals);
        if(!primary)Native950AbilityPresentation.impact(p,strike.ability,target,strike.animation,strike.visualStruct);
    }
    static void tick(Player p,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        Native950SpearShove.tick(p);
        Object raw=p.getTemporaryAttributtes().get(KEY);if(!(raw instanceof State))return;State s=(State)raw;
        long now=Native950Abilities.clock(p);if(s.lastTick==now)return;s.lastTick=now;
        if(p.isDead()||p.hasFinished()||!p.isActive()){reset(p);return;}
        if(s.rampageUntil>0&&now>=s.rampageUntil){s.rampageUntil=0;Native950BuffBar.clear(p,RAMPAGE_STATUS);}
        if(combat==null)return;
        Native950EclipsedSoul.takeCriticals();
        for(Iterator<Followup> it=s.pending.iterator();it.hasNext();){Followup f=it.next();
            if(f.target.isDead()||f.target.hasFinished()){it.remove();continue;}
            while(f.hit<4&&now>=f.cast+1){emit(p,f.target,f.strike,f.hit++,combat,rolls);}
            if(f.hit>=4)it.remove();
        }
        Native950AbilityExpansion.critical(p,Native950CombatStyles.MELEE,Native950EclipsedSoul.takeCriticals());
    }
    static void reset(Player p){Native950SpearShove.reset(p);if(p!=null){p.getTemporaryAttributtes().remove(KEY);Native950BuffBar.clear(p,RAMPAGE_STATUS);}}
    static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950AbilityBook.pins("/native950/melee-weapon-specials-950.properties");Native950MeleeSpecialPresentation.verify();verified=Cache.STORE;}
}
