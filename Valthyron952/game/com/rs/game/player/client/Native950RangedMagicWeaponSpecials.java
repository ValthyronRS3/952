package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.client.Native950AbilityBook.Effect;

/** The universal special input resolves an actual authored weapon, not a synthetic Powers row.
 * Timing and damage are current Wiki37070878/37076215 and the Wiki-hosted RS Analysis table. */
public final class Native950RangedMagicWeaponSpecials {
    public static final Ability DESCENT_OF_DARKNESS=special(5,301,28430,"Descent of Darkness",650,190,230);
    public static final Ability TEMPEST_OF_ARMADYL=special(6,301,47055,"Tempest of Armadyl",500,45,55);
    public static final Ability INSTABILITY=new Ability(6,302,49540,"Instability",2,1,100,500,0,0,false,true,false,120,140,
            Effect.EXTERNAL,50,0,0,0,0,0,0,0,0);
    private static final Ability LIGHTNING_SURGE=new Ability(6,303,45447,"Lightning Surge",0,1,0,0,0,0,false,false,false,70,90,
            Effect.EXTERNAL,0,0,0,0,0,0,0,0,0);
    private static final Object KEY=new Object();
    private static final java.util.Set<Integer> FSOA_ITEMS=new java.util.HashSet<>(java.util.Arrays.asList(
            51772,51774,51819,51821,51823,51825,51827,51829,51831,51833,51835,51837,
            51846,51848,51850,51852,51854,51856,54320,54322,54324,55121,55123,55125));
    private static final class State{final Object owner;long until;final java.util.List<Surge> pending=new java.util.ArrayList<>();State(Player p){owner=p.getRealChannel();}}
    private static final class Surge{final NPC target;final Native950TargetLife life;final long due;final Native950AbilityLoadout loadout;final double prayer,criticalChance,criticalBonus;final int windowBonus;
        Surge(Player p,NPC n,long due,Native950AbilityLoadout l,double prayer,double chance,double bonus,int windowBonus){target=n;life=new Native950TargetLife(p,n);this.due=due;loadout=l;this.prayer=prayer;criticalChance=chance;criticalBonus=bonus;this.windowBonus=windowBonus;}}
    private static State state(Player p){Object v=p.getTemporaryAttributtes().get(KEY);if(v instanceof State&&((State)v).owner==p.getRealChannel())return(State)v;State s=new State(p);p.getTemporaryAttributtes().put(KEY,s);return s;}
    private static Object verified;
    private Native950RangedMagicWeaponSpecials(){}
    private static Ability special(int book,int row,int struct,String name,int cost,int min,int max){
        return new Ability(book,row,struct,name,2,1,0,cost,0,0,false,true,false,min,max,
                Effect.EXTERNAL,0,0,0,0,0,0,0,0,0);
    }
    public static boolean owns(Ability a){return a==DESCENT_OF_DARKNESS||a==TEMPEST_OF_ARMADYL||a==INSTABILITY;}
    static Ability byName(String name){return DESCENT_OF_DARKNESS.name.equals(name)?DESCENT_OF_DARKNESS:
            TEMPEST_OF_ARMADYL.name.equals(name)?TEMPEST_OF_ARMADYL:INSTABILITY.name.equals(name)?INSTABILITY:LIGHTNING_SURGE.name.equals(name)?LIGHTNING_SURGE:null;}
    public static Ability selected(Player p){
        if(p==null||!p.isNative950()||Cache.STORE==null||!Cache.isFlatReadOnly())return null;
        Item item=p.getEquipment().getItem(3);
        if(item==null||item.getAmount()!=1||item.getChargesData()!=null&&item.getChargesData().getChargesLeft()<=0)return null;
        ItemDefinitions d=Native950CacheItems.definition(item.getId());
        if(d==null||!d.loaded||d.isNoted()||d.equipSlot!=3||d.certTemplateId>=0||d.lendTemplateId>=0||d.bindTemplateId>=0
                ||d.shardTemplateId>=0||d.getCSOpcode(3793,0)==1)return null;
        boolean wield=false;if(d.inventoryOptions!=null)for(String option:d.inventoryOptions)if("Wield".equals(option))wield=true;
        if(!wield)return null;
        int parent=d.getCSOpcode(4338,item.getId());
        // The bounded families are pinned with both their parent and uncharged counterexamples.
        boolean bow=item.getId()==11235||item.getId()>=15701&&item.getId()<=15704||item.getId()==36609;
        boolean staff=item.getId()==21777||item.getId()==36605;
        boolean fractured=FSOA_ITEMS.contains(item.getId())&&d.getCSOpcode(8928,0)==51668;
        if(!bow&&!staff&&!fractured)return null;
        if(d.getCSOpcode(5524,0)>0&&!Native950ChargePack.powered(p,item))return null;
        ItemDefinitions source=Native950CacheItems.definition(parent);Ability a=bow?DESCENT_OF_DARKNESS:fractured?INSTABILITY:TEMPEST_OF_ARMADYL;
        if(source==null||!a.name.equals(source.getStringOpcode(4333))||source.getCSOpcode(4332,0)!=a.cost)return null;
        if(bow?Native950RangedWeapons.resolve(item.getId())==null:Native950CombatStyles.profile(item.getId())==null)return null;
        verify();return a;
    }
    static String refusal(Player p,Ability a){return owns(a)&&selected(p)!=a?"Equip a functional matching weapon to use "+a.name+".":null;}
    static int[] window(Ability a,int hit){return a==TEMPEST_OF_ARMADYL?new int[]{45+5*hit,55+5*hit}:a==INSTABILITY?new int[]{120,140}:new int[]{190,230};}
    static boolean surgingStorm(Player p){return selected(p)==INSTABILITY;}
    /**101 equiprobable discrete values,15.0% through25.0%, not the stale10% tooltip. */
    static double criticalDamageRoll(boolean captured,double unit){return captured?.15+Math.min(100,Math.max(0,(int)Math.floor(unit*101)))/1000.0:0;}
    static int instabilityRemaining(Player p){return p==null?0:(int)Math.max(0,state(p).until-Native950Abilities.clock(p));}
    static void activated(Player p,Ability a){if(a==INSTABILITY){State s=state(p);s.until=Native950Abilities.clock(p)+50;
        Native950BuffBar.until(p,Native950BuffBar.INSTABILITY,s.until);Native950BuffBar.until(p,Native950BuffBar.INSTABILITY_COOLDOWN,Native950Abilities.clock(p)+100);}}
    /** Only committed criticals against the player's primary NPC schedule a surge. */
    static void afterHit(Player p,NPC n,int style,boolean critical,boolean primary,boolean dot,String ability,int actual,
            Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(p==null||n==null||combat==null||style!=Native950CombatStyles.MAGIC||!critical||!primary||dot||actual<=0
                ||n.isDead()||n.hasFinished()||"Lightning Surge".equals(ability)||"Crackling".equals(ability)
                ||instabilityRemaining(p)<=0)return;
        Native950AbilityLoadout l=combat.abilityLoadout(p,n);if(l==null||l.style!=Native950CombatStyles.MAGIC)return;
        double prayer=l.prayer*Native950RangedMagicAbilityExpansion.basicMultiplier(p,l.style,n)
                *Native950RangedMagicAbilityExpansion.bloodTitheMultiplier(p,l.style);
        double bonus=Native950RangedMagicAbilityExpansion.criticalDamageBonus(p,l.style)
                +Native950Hexes.criticalDamageBonus(n,l.style)+Native950CombatRings.criticalDamage(p,n);
        state(p).pending.add(new Surge(p,n,Native950Abilities.clock(p)+1,l,prayer,
                Native950OffensiveAbilities.basicCritChance(p,l.style,n),bonus,Native950RangedMagicAbilityExpansion.basicWindowBonus(p,l.style)));
    }
    static void tick(Player p,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        State s=state(p);long now=Native950Abilities.clock(p);
        if(surgingStorm(p))Native950BuffBar.show(p,Native950BuffBar.SURGING_STORM,0);else Native950BuffBar.clear(p,Native950BuffBar.SURGING_STORM);
        Native950BuffBar.until(p,Native950BuffBar.INSTABILITY,s.until);
        Native950BuffBar.until(p,Native950BuffBar.INSTABILITY_COOLDOWN,now+Native950OffensiveAbilities.remaining(p,INSTABILITY));
        for(Surge surge:new java.util.ArrayList<>(s.pending))if(surge.due<=now){
            s.pending.remove(surge);NPC n=surge.target;
            if(!surge.life.matches(combat)||n.isDead()||n.hasFinished()||n.getPlane()!=p.getPlane())continue;
            Native950AbilityLoadout l=surge.loadout;Native950EclipsedSoul.takeCriticals();double critical=rolls.unit();
            double bonus=surge.criticalBonus+criticalDamageRoll(l.surgingStorm,rolls.unit());
            int damage=Native950OffensiveAbilities.hit(l.base,combat.hitChance(p,n,l),rolls.unit(),critical,surge.criticalChance,l.critLevel,70+surge.windowBonus,90+surge.windowBonus,1,surge.prayer,rolls.round(),bonus,l.precise);
            int count=Native950EclipsedSoul.takeCriticals();
            int actual=combat.abilityHit(p,n,damage,n==combat.engagedTarget(p),com.rs.game.Hit.HitLook.MAGIC_DAMAGE,l.style,LIGHTNING_SURGE,count>0);
            if(actual>0)Native950AbilityExpansion.critical(p,l.style,count);
        }
    }
    static void reset(Player p){if(p!=null){p.getTemporaryAttributtes().remove(KEY);Native950BuffBar.clear(p,Native950BuffBar.INSTABILITY);Native950BuffBar.clear(p,Native950BuffBar.SURGING_STORM);}}
    static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/ranged-magic-specials-950.properties");Native950QuestPinFile.verify("/native950/fsoa-combat-950.properties");verified=Cache.STORE;}
}
