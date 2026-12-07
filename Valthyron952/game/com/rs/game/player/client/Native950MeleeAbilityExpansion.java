package com.rs.game.player.client;

import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.NewForceMovement;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.client.Native950AbilityBook.Effect;
import com.rs.utils.Utils;
import java.util.*;

/** Remaining revision-950 melee abilities and variant state. Numbers are documented in
 * reports/melee-ability-expansion-2026-09-23.md; cache identity is verified independently
 * of the old registry's deliberately limited effects. No removed 910 ability is reintroduced. */
public final class Native950MeleeAbilityExpansion {
    private static final int BOOK=Native950AbilityBook.MELEE;
    private static final Object KEY=new Object(), PULVERISED=new Object(), BLEED_SOURCES=new Object();
    private Native950MeleeAbilityExpansion() { }
    private static Ability ability(int row,int struct,String name,int kind,int level,int cd,int cost,int gain,int anim,
            boolean self,boolean two,boolean dual,int min,int max,int duration,int extra) {
        return new Ability(BOOK,row,struct,name,kind,level,cd,cost,gain,anim,self,two,dual,min,max,
                Effect.EXTERNAL,duration,extra,0,0,0,0,(row==15||struct==40941)?1:0,duration,1);
    }
    public static final Ability METEOR=ability(6,14688,"Meteor Strike",4,90,100,600,0,6697,false,false,false,220,250,50,8);
    public static final Ability DIVE=ability(7,47129,"Dive",7,30,34,0,0,0,true,false,false,0,0,0,0);
    public static final Ability PULVERISE=ability(14,14709,"Pulverise",4,71,100,600,0,6729,false,true,false,300,340,50,0);
    public static final Ability CHAOS=ability(15,46279,"Chaos Roar",1,92,100,0,90,12157,false,false,false,100,120,12,0);
    public static final Ability BLADED=ability(29,1488,"Bladed Dive",1,65,34,0,90,0,false,false,true,75,95,10,8);
    // Kind/level/cooldown/gain are deliberately cache-authored zero. Root dispatches this row
    // through the existing Basic Attack path (3 ticks, +9% adrenaline), never a second free hit.
    public static final Ability BASIC=ability(100,49531,"Basic<nbsp>Attack",0,0,0,0,0,0,false,false,false,110,130,0,0);
    public static final Ability SLAUGHTER=ability(8,52788,"Slaughter",2,60,0,250,0,10056,false,false,false,80,100,3,6);
    public static final Ability MASSACRE=ability(8,52789,"Massacre",2,75,0,250,0,10058,false,false,false,110,130,4,7);
    public static final Ability GREATER_BARGE=new Ability(BOOK,1,40935,"Greater Barge",1,65,34,0,90,10052,false,false,false,
            75,95,Effect.BIND,11,0,0,0,0,0,1,11,1);
    public static final Ability GREATER_FURY=ability(10,40941,"Greater Fury",1,21,25,0,90,6724,false,false,false,120,140,25,0);
    public static final Ability GREATER_FLURRY=new Ability(BOOK,4,40936,"Greater Flurry",2,45,34,250,0,10041,false,false,true,
            60,70,Effect.CHANNEL,6,0,0,0,0,0,0,6,1,0,1,8,7,4,65);
    private static final List<Ability> ROWS=Collections.unmodifiableList(Arrays.asList(METEOR,DIVE,PULVERISE,CHAOS,BLADED,BASIC));
    public static List<Ability> abilities(){return ROWS;}
    public static boolean owns(Ability a){return a!=null&&a.book==BOOK;}
    static final class State {
        long meteorUntil,meteorStart,meteorPaidAt=-1,chaosUntil,greaterFuryUntil,bargeUntil,lastAttack=-1000,bleedReady,offTargetSince=-1000; NPC followedTarget;
        int bleedStage;long bleedWindow;long lastTick=-1;Ability armedDive;long armedUntil;
        final List<Dot> dots=new ArrayList<>();final Map<NPC,Long> diveVictims=new IdentityHashMap<>();
        boolean suppressDiveDamage; NPC diveTarget; long diveArrivalDeadline; WorldTile lastDashDestination, diveDestination;
        void castBleed(int struct,long now,int level){
            if(struct==44244){bleedReady=now+40;bleedStage=level>=60?1:0;bleedWindow=now+40;}
            else if(struct==52788){bleedStage=level>=75?2:0;bleedWindow=now+40;}
            else if(struct==52789)bleedStage=0;
        }
        int nextBleed(long now){if(now>=bleedWindow)bleedStage=0;return bleedStage;}
        double takeChaos(long now,boolean melee){if(!melee||now>=chaosUntil)return 1;chaosUntil=0;return 1.75;}
        int bargeIdle(long now){return offTargetSince==Long.MAX_VALUE?0:(int)Math.max(0,Math.min(10,now-offTargetSince));}
        void attacked(long now){lastAttack=now;offTargetSince=Long.MAX_VALUE;}
        int basicGain(long now,int gain){return now<meteorUntil?gain*3/2:gain;}
        boolean meteorPayment(long now){if(now<=meteorStart||now>meteorUntil||now==meteorPaidAt)return false;meteorPaidAt=now;return true;}
    }
    private static final class Dot {
        final Ability ability;final NPC npc;final Player caster;final State owner;final Native950TargetLife life;final double base;final int percent,heal;int hits;long next;
        Dot(Ability a,NPC n,Player caster,State owner,double base,int percent,int heal,int hits,long next){ability=a;npc=n;this.caster=caster;this.owner=owner;life=new Native950TargetLife(caster,n);this.base=base;this.percent=percent;this.heal=heal;this.hits=hits;this.next=next;}
    }
    private static final class Debuff {final Player caster;final long until;Debuff(Player p,long until){caster=p;this.until=until;}}
    private static State state(Player p){Object old=p.getTemporaryAttributtes().get(KEY);if(old instanceof State)return (State)old;
        State s=new State();p.getTemporaryAttributtes().put(KEY,s);return s;}
    /** Scheduled melee DoTs, included in the shared engine's effect diagnostics. */
    public static int bleeds(Player p){Object value=p==null?null:p.getTemporaryAttributtes().get(KEY);return value instanceof State?((State)value).dots.size():0;}
    /** Only current true melee bleed effects count, not detached channels or unrelated DoTs.
     * The target-based ring wording is interpreted across casters; duplicate types count once. */
    @SuppressWarnings("unchecked")
    public static int uniqueMeleeBleeds(NPC target){
        return uniqueMeleeBleeds(target,false);
    }
    @SuppressWarnings("unchecked")
    static int uniqueMeleeBleeds(NPC target,boolean killingHit){
        if(target==null||!killingHit&&target.isDead()||target.hasFinished())return 0;
        int parasite=Native950AbyssalParasite.count(target,killingHit)>0?1:0;
        Object raw=target.getTemporaryAttributtes().get(BLEED_SOURCES);if(!(raw instanceof List))return parasite;
        List<Dot> sources=(List<Dot>)raw;Set<Integer> unique=new HashSet<Integer>();
        for(Iterator<Dot> it=sources.iterator();it.hasNext();){Dot d=it.next();
            if(d.hits<=0||d.caster.isDead()||d.caster.hasFinished()||!d.caster.isActive()||!d.life.matches(d.caster.getNative950Combat())||d.caster.getTemporaryAttributtes().get(KEY)!=d.owner||!d.owner.dots.contains(d)){it.remove();continue;}
            if(d.ability.struct==44244||d.ability.struct==52788||d.ability.struct==52789)unique.add(d.ability.struct);
        }
        if(sources.isEmpty())target.getTemporaryAttributtes().remove(BLEED_SOURCES);return unique.size()+parasite;
    }
    @SuppressWarnings("unchecked")
    private static void track(Dot dot){if(dot.npc==null)return;Object old=dot.npc.getTemporaryAttributtes().get(BLEED_SOURCES);List<Dot> list=old instanceof List?(List<Dot>)old:new ArrayList<Dot>();list.add(dot);dot.npc.getTemporaryAttributtes().put(BLEED_SOURCES,list);}
    @SuppressWarnings("unchecked")
    private static void untrack(Dot dot){if(dot.npc==null)return;Object old=dot.npc.getTemporaryAttributtes().get(BLEED_SOURCES);if(old instanceof List){List<Dot> list=(List<Dot>)old;list.remove(dot);if(list.isEmpty())dot.npc.getTemporaryAttributtes().remove(BLEED_SOURCES);}}
    static void clearDotsOn(Player p,NPC target){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);if(v instanceof State)for(Dot d:((State)v).dots)if(d.npc==target)d.hits=0;}
    public static void reset(Player p){if(p!=null){Object old=p.getTemporaryAttributtes().remove(KEY);if(old instanceof State)for(Dot d:((State)old).dots)untrack(d);Native950MeleeAbilityModifiers.reset(p);Native950AbilityUnlockBindings.meleeRecast(p,0);for(int buff:new int[]{Native950BuffBar.METEOR_STRIKE,Native950BuffBar.GREATER_FURY,Native950BuffBar.ENDLESS_ASSAULT,Native950BuffBar.GREATER_BARGE_READY})Native950BuffBar.clear(p,buff);}}
    private static long now(Player p){return Native950Abilities.clock(p);}
    private static void refreshBuffs(Player p,State s){
        Native950BuffBar.until(p,Native950BuffBar.METEOR_STRIKE,s.meteorUntil);
        Native950BuffBar.until(p,Native950BuffBar.GREATER_FURY,s.greaterFuryUntil);
        Native950BuffBar.until(p,Native950BuffBar.ENDLESS_ASSAULT,s.bargeUntil);
        if(Native950AbilityUnlocks.has(p,"greater_barge")&&s.bargeIdle(now(p))>=8)Native950BuffBar.show(p,Native950BuffBar.GREATER_BARGE_READY,0);
        else Native950BuffBar.clear(p,Native950BuffBar.GREATER_BARGE_READY);
    }
    public static Ability resolve(Player p,Ability a){
        if(!owns(a)||p==null)return a;State s=state(p);
        if(a.row==8){int stage=s.nextBleed(now(p));if(stage==1)return SLAUGHTER;if(stage==2)return MASSACRE;
            return copy(a,44244,"Dismember",25,35,Effect.EXTERNAL);}
        if(a.row==1&&Native950AbilityUnlocks.has(p,"greater_barge")){
            int idle=s.bargeIdle(now(p));return copy(GREATER_BARGE,40935,"Greater Barge",75+idle*5,95+idle*7,Effect.BIND);}
        if(a.row==5&&igneous(p))return new Ability(a.book,a.row,a.struct,a.name,a.kind,a.level,a.cooldown,a.cost,a.gain,a.animationEnum,
                false,false,false,280,340,Effect.EXTERNAL,0,2,0,0,0,0,0,0,1);
        if(a.row==10&&Native950AbilityUnlocks.has(p,"greater_fury"))return GREATER_FURY;
        if(a.row==4&&Native950AbilityUnlocks.has(p,"greater_flurry"))return GREATER_FLURRY;
        return a;
    }
    private static Ability copy(Ability a,int struct,String name,int min,int max,Effect effect){
        return new Ability(a.book,a.row,struct,name,a.kind,a.level,a.cooldown,a.cost,a.gain,a.animationEnum,
                a.targetless,a.twoHanded,a.dualWield,min,max,effect,a.effectTicks,a.effectHits,a.min2,a.max2,a.min3,a.max3,
                a.bloodlust,a.effectTicks2,a.radius,a.buff,a.channelInterval,a.channelHits,a.areaExtra,a.stackCost,a.missingLifeBonus);
    }
    public static String refusal(Player p,Ability a){
        if(!owns(a))return null;
        String key=a.row==15?"chaos_roar":a.row==29?"bladed_dive":null;
        if(key!=null&&!Native950AbilityUnlocks.has(p,key))return a.name+" has not been unlocked yet.";
        if(a.row==29&&(p.getSkills().getLevel(Skills.ATTACK)<a.level||p.getSkills().getLevelForXp(Skills.ATTACK)<a.level))return "You need level "+a.level+" Attack to use Bladed Dive.";
        if(a.row==29&&!canUseBladed(p))return "Bladed Dive requires dual-wielded melee weapons, or a melee weapon with laceration boots.";
        if(a.row==7&&(p.getSkills().getLevel(Skills.AGILITY)<a.level||p.getSkills().getLevelForXp(Skills.AGILITY)<a.level))return "You need level "+a.level+" Agility to use Dive.";
        return null;
    }
    public static boolean canUseBladed(Player p){
        Native950MeleeCombat combat=p.getNative950Combat();Native950AbilityLoadout l=combat==null?null:combat.weaponLoadout(p);
        if(l==null||l.style!=Native950CombatStyles.MELEE)return false;if(l.dualWield)return true;
        for(com.rs.game.item.Item item:p.getEquipment().getItems().getItems())if(item!=null){
            String name=Native950CacheItems.definition(item.getId()).getName();
            if(name!=null&&name.toLowerCase(Locale.ROOT).contains("laceration boots"))return true;
        }return false;
    }
    private static boolean igneous(Player p){
        int id=p.getEquipment().getCapeId();if(id<0)return false;
        String n=Native950CacheItems.definition(id).getName();return "Igneous Kal-Ket".equalsIgnoreCase(n)||"Igneous Kal-Zuk".equalsIgnoreCase(n);
    }
    private static int capeStrengthLevel(Player p){
        int id=p.getEquipment().getCapeId();if(id<0)return 0;com.rs.cache.loaders.ItemDefinitions d=Native950CacheItems.definition(id);
        if(d.equipSlot!=com.rs.game.player.Equipment.SLOT_CAPE||d.getCSOpcode(277,-1)!=Skills.STRENGTH)return 0;
        Map<Integer,Integer> requirements=Native950EquipmentTypes.requirements(d);Integer level=requirements==null?null:requirements.get(Skills.STRENGTH);
        return level==null?0:level;
    }
    private static boolean masterworkSpear(Player p){int id=p.getEquipment().getWeaponId();if(id<0)return false;
        String n=Native950CacheItems.definition(id).getName();return n!=null&&n.toLowerCase(Locale.ROOT).contains("masterwork spear of annihilation");}
    public static int cost(Player p,Ability a){return a.cost;}
    public static int gain(Player p,Ability a){return owns(a)&&a.kind==1?state(p).basicGain(now(p),a.gain):a.gain;}
    /** Dismember's cooldown continues from its first cast; recasts use the global gate. */
    public static int cooldown(Player p,Ability a){
        if(!owns(a)||a.row!=8)return a.cooldown;State s=state(p);
        return s.nextBleed(now(p))>0?0:(int)Math.max(0,s.bleedReady-now(p));
    }
    public static void activated(Player p,Ability a,NPC target){
        if(!owns(a))return;State s=state(p);long t=now(p);
        if(a.row==6){s.meteorStart=t;s.meteorUntil=t+50;s.meteorPaidAt=t;}
        if(a.row==8){s.castBleed(a.struct,t,p.getSkills().getLevelForXp(Skills.ATTACK));Native950AbilityUnlockBindings.meleeRecast(p,s.bleedStage);}
        if(a.struct==40941)s.greaterFuryUntil=t+25;
        if(a.struct==40935&&s.bargeIdle(t)>=8)s.bargeUntil=t+10;
        if(a.row!=7&&a.row!=29&&a.row!=13)s.attacked(t);
        refreshBuffs(p,s);
    }
    public static double multiplier(Player p,Ability a,NPC target){
        return a!=null&&!a.targetless&&a.row!=100?state(p).takeChaos(now(p),owns(a)):1;
    }
    /** The caller applies this to the primary hit only, never secondary/channel ticks or bleeds. */
    public static double criticalBonus(Player p,Ability a){
        if(!owns(a)||a.row==8)return 0;State s=state(p);if(now(p)>=s.greaterFuryUntil)return 0;
        s.greaterFuryUntil=0;refreshBuffs(p,s);return 1;
    }
    public static double basicCriticalBonus(Player p,int style){
        if(style!=Native950CombatStyles.MELEE)return 0;State s=state(p);if(now(p)>=s.greaterFuryUntil)return 0;s.greaterFuryUntil=0;refreshBuffs(p,s);return 1;
    }
    public static double basicMultiplier(Player p,int style){return state(p).takeChaos(now(p),style==Native950CombatStyles.MELEE);}
    /** Attack/stop/walk-away integration. Reacquiring preserves the off-target interval until
     * the first actual hit, allowing an opening Greater Barge to consume that interval. */
    public static void targetChanged(Player p,NPC target){if(p==null)return;State s=state(p);if(s.followedTarget==target)return;
        if(target==null){if(s.followedTarget!=null||s.offTargetSince==Long.MAX_VALUE)s.offTargetSince=now(p);}
        else if(s.followedTarget!=null)s.offTargetSince=now(p);
        s.followedTarget=target;
        refreshBuffs(p,s);
    }
    public static void basicAttack(Player p){State s=state(p);s.attacked(now(p));refreshBuffs(p,s);}
    public static int basicGain(Player p,int style,int gain){return style==Native950CombatStyles.MELEE?state(p).basicGain(now(p),gain):gain;}
    public static boolean consumeBargeChannel(Player p,Ability a){
        if(!owns(a)||!a.channelled())return false;State s=state(p);if(now(p)>=s.bargeUntil)return false;s.bargeUntil=0;refreshBuffs(p,s);return true;
    }
    public static void channelIteration(Player p,Ability a){if(a!=null&&a.struct==40936)Native950OffensiveAbilities.extendBerserk(p,1);}
    public static boolean afterStrike(Player p,NPC npc,Native950OffensiveAbilities.Strike strike,int actual,
            Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        Ability a=strike.ability;if(!owns(a))return false;State s=state(p);long t=now(p);
        if(a.row==5&&a.effect==Effect.EXTERNAL){
            double window=rolls.unit(),critical=rolls.unit(),critChance=strike.critChance-strike.ringCriticalChance+Native950CombatRings.criticalChance(p,npc);
            int beforeCriticals=Native950EclipsedSoul.pendingCriticals();
            int damage=Native950OffensiveAbilities.hit(strike.base,strike.chance,window,critical,
                    critChance,strike.strength,280,340,1,strike.prayer,rolls.round(),Native950Hexes.criticalDamageBonus(npc,strike.loadout.style)+Native950CombatRings.criticalDamage(p,npc),strike.loadout.precise);
            combat.abilityHit(p,npc,damage,true,strike.loadout.look(),strike.loadout.style,a,Native950EclipsedSoul.pendingCriticals()>beforeCriticals);
            return true;
        }
        if(a.row==14){
            if(npc.isDead())Native950Abilities.gainAdrenaline(p,500);
            else npc.getTemporaryAttributtes().put(PULVERISED,new Debuff(p,t+50));return true;
        }
        if(a.row==2&&strike.loadout.twoHanded){
            int radius=weaponRange(p),done=0;
            for(NPC target:combat.targetsAt(p,new WorldTile(p),Integer.MAX_VALUE,radius)){
                if(target==npc||!cone(p,npc,target,radius))continue;
                extraHit(p,target,a,strike,combat,rolls);if(++done>=8)break;
            }
            return false; // Keep the common primary-hit accounting and Bloodlust generation.
        }
        if(a.row==6||a.row==29){
            int done=0,radius=weaponRange(p);
            for(NPC target:combat.targetsAt(p,new WorldTile(p),Integer.MAX_VALUE,radius)){
                if(target==npc)continue;extraHit(p,target,a,strike,combat,rolls);
                if(a.row==29)s.diveVictims.put(target,t+10);if(++done>=8)break;
            }return true;
        }
        if(a.row==8){
            int heal=(a.struct==52788?6:a.struct==52789?12:4)+(capeStrengthLevel(p)>=120?3:0);heal(p,actual,heal);
            int hits=a.struct==52788?5:a.struct==52789?6:7;
            if(masterworkSpear(p))hits+=a.struct==44244?4:3;
            if(a.struct==44244&&capeStrengthLevel(p)>=99)hits+=3;
            int percent=a.struct==52789?100:0;
            Dot dot=new Dot(a,npc,p,s,strike.base,percent,heal,hits,t+(a.struct==52788?3:a.struct==52789?4:2));s.dots.add(dot);track(dot);return true;
        }
        if(a.row==15){if(actual>0)s.chaosUntil=t+12;return true;}
        if(a.struct==40941)return true;
        if(a.struct==40936&&actual>0)channelIteration(p,a);
        return false;
    }
    private static int weaponRange(Player p){Native950MeleeWeapons.Profile weapon=Native950MeleeWeapons.resolve(p.getEquipment().getWeaponId());return weapon==null?1:Math.max(1,Math.min(2,weapon.range));}
    /** A forward 90-degree cone, including either edge; weapon reach bounds the tile set. */
    static boolean coneTile(int aimX,int aimY,int x,int y){int ax=Integer.signum(aimX),ay=Integer.signum(aimY);int dot=ax*x+ay*y;return dot>0&&Math.abs(ax*y-ay*x)<=dot;}
    private static boolean cone(WorldTile from,NPC primary,NPC target,int radius){
        int ax=primary.getCoordFaceX(primary.getSize())-from.getX(),ay=primary.getCoordFaceY(primary.getSize())-from.getY();
        for(int x=0;x<target.getSize();x++)for(int y=0;y<target.getSize();y++){
            int dx=target.getX()+x-from.getX(),dy=target.getY()+y-from.getY();
            if(Math.max(Math.abs(dx),Math.abs(dy))<=radius&&coneTile(ax,ay,dx,dy))return true;
        }return false;
    }
    private static void extraHit(Player p,NPC target,Ability a,Native950OffensiveAbilities.Strike strike,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        Native950AbilityLoadout targetLoadout=combat.abilityLoadout(p,target);if(targetLoadout==null)return;
        double window=rolls.unit(),critical=rolls.unit(),critChance=strike.critChance-strike.ringCriticalChance+Native950CombatRings.criticalChance(p,target);
        int beforeCriticals=Native950EclipsedSoul.pendingCriticals();
        int damage=Native950OffensiveAbilities.hit(strike.base,strike.loadout!=null&&strike.loadout.ingenuity?1:targetLoadout.chance,window,critical,
                critChance,strike.strength,a.minPercent,a.maxPercent,1,strike.secondaryPrayer,rolls.round(),Native950Hexes.criticalDamageBonus(target,strike.loadout.style)+Native950CombatRings.criticalDamage(p,target),strike.loadout.precise);
        combat.abilityHit(p,target,damage,false,strike.loadout.look(),strike.loadout.style,a,Native950EclipsedSoul.pendingCriticals()>beforeCriticals);
        Native950AbilityPresentation.impact(p,a,target,strike.animation,strike.visualStruct);
    }
    private static void heal(Player p,int actual,int percent){Native950DefensiveAbilities.heal(p,(int)((long)actual*percent/100));}
    public static int incoming(Player victim,NPC npc,int damage){
        Object raw=npc==null?null:npc.getTemporaryAttributtes().get(PULVERISED);if(!(raw instanceof Debuff))return damage;
        Debuff d=(Debuff)raw;
        if(d.caster.hasFinished()||d.caster.isDead()||now(d.caster)>=d.until){npc.getTemporaryAttributtes().remove(PULVERISED);return damage;}
        return Math.max(0,(int)((long)damage*75/100));
    }
    public static void tick(Player p,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        State s=state(p);long t=now(p);if(s.lastTick==t)return;s.lastTick=t;
        if(p.isDead()||p.hasFinished()||!p.isActive()){reset(p);return;}
        refreshBuffs(p,s);
        if(s.meteorPayment(t)&&combat!=null){Native950AbilityLoadout l=combat.weaponLoadout(p);
            if(l!=null&&l.style==Native950CombatStyles.MELEE)Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)+Native950Abilities.modifiedGain(p,0,45));}
        Native950AbilityUnlockBindings.meleeRecast(p,s.nextBleed(t));if(s.armedDive!=null&&t>s.armedUntil)s.armedDive=null;
        if(s.diveTarget!=null){
            if(t>s.diveArrivalDeadline||s.diveTarget.isDead()||s.diveTarget.hasFinished()){s.diveTarget=null;}
            else if(!p.isNative950ForceMovementActive()&&s.diveDestination!=null&&s.diveDestination.matches(p)){
                NPC primary=s.diveTarget;s.diveTarget=null;
                if(!s.suppressDiveDamage&&combat!=null&&refusal(p,BLADED)==null){
                    Native950AbilityLoadout primaryLoadout=combat.abilityLoadout(p,primary);
                    List<NPC> victims=bladedTargets(p,primary,combat);
                    if(primaryLoadout!=null&&primaryLoadout.style==Native950CombatStyles.MELEE&&!victims.isEmpty()){
                        double chaos=Native950AbilityExpansion.multiplier(p,BLADED,primary);
                        double passage=Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,primary,Native950CombatStyles.MELEE);
                        Native950EclipsedSoul.takeCriticals();
                        for(NPC n:victims){
                            Native950AbilityLoadout l=combat.abilityLoadout(p,n);if(l==null)continue;
                            double critical=n==primary?Native950OffensiveAbilities.basicCritChance(p,Native950CombatStyles.MELEE,n)+criticalBonus(p,BLADED):.10+Native950EclipsedSoul.criticalBonus(p)+Native950CombatRings.criticalChance(p,n);
                            double window=rolls.unit(),criticalRoll=rolls.unit();
                            int beforeCriticals=Native950EclipsedSoul.pendingCriticals();
                            int damage=Native950OffensiveAbilities.hit(l.base*chaos*(n==primary?passage:1),l.chance,window,criticalRoll,critical,l.critLevel,75,95,1,
                                    l.prayer*(Native950OffensiveAbilities.berserk(p)>0?1.75:1),rolls.round(),Native950Hexes.criticalDamageBonus(n,l.style)+Native950CombatRings.criticalDamage(p,n),l.precise);
                            combat.abilityHit(p,n,damage,false,l.look(),l.style,BLADED,Native950EclipsedSoul.pendingCriticals()>beforeCriticals);
                            Native950AbilityPresentation.impact(p,BLADED,n,0);s.diveVictims.put(n,t+10);
                        }
                        Native950AbilityExpansion.critical(p,Native950CombatStyles.MELEE,Native950EclipsedSoul.takeCriticals());
                        Native950AbilityExpansion.pay(p,BLADED);
                        Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);s.attacked(t);
                        if(!primary.isDead())combat.attack(p,primary);
                    }
                }
            }
        }
        for(Iterator<Dot> it=s.dots.iterator();it.hasNext();){Dot d=it.next();
            if(d.npc==null||d.npc.isDead()||d.npc.hasFinished()||d.hits<=0||!d.life.matches(combat)){untrack(d);it.remove();continue;}
            if(t<d.next||combat==null)continue;
            double percent=d.percent==0?d.ability.minPercent+(d.ability.maxPercent-d.ability.minPercent)*rolls.unit():d.percent;
            int damage=Native950CombatUnits.engine(d.base*percent/100,rolls.round());
            int actual=combat.abilityDotHit(p,d.npc,damage,false,com.rs.game.Hit.HitLook.MELEE_DAMAGE,Native950CombatStyles.MELEE,d.ability);heal(p,actual,d.heal);
            d.hits--;d.next=t+(d.ability.struct==52788?3:d.ability.struct==52789?4:2);if(d.hits<=0){untrack(d);it.remove();}
        }
        for(Iterator<Map.Entry<NPC,Long>> it=s.diveVictims.entrySet().iterator();it.hasNext();){Map.Entry<NPC,Long> e=it.next();
            if(e.getKey().isDead()&&t<=e.getValue()){Native950OffensiveAbilities.setCooldown(p,BLADED,0);it.remove();}
            else if(t>e.getValue()||e.getKey().hasFinished())it.remove();}
    }
    /** Selected creature is always first; laceration boots permit a halberd's two-tile area. */
    static List<NPC> bladedTargets(Player p,NPC primary,Native950MeleeCombat combat){
        List<NPC> eligible=combat.targetsAt(p,new WorldTile(p),Integer.MAX_VALUE,weaponRange(p));
        if(!eligible.contains(primary))return Collections.emptyList();
        return primaryFirst(primary,eligible,8);
    }
    static <T> List<T> primaryFirst(T primary,List<T> eligible,int extras){
        List<T> result=new ArrayList<>();result.add(primary);
        for(T candidate:eligible){if(result.size()>=1+Math.max(0,extras))break;if(candidate!=primary&&!result.contains(candidate))result.add(candidate);}
        return result;
    }
    public static boolean self(Player p,Ability a){
        if(!owns(a)||(a.row!=7&&a.row!=29))return false;
        State s=state(p);s.armedDive=a;s.armedUntil=now(p)+25;s.suppressDiveDamage=Native950Abilities.globalBlocked(p);
        p.sendMessage("Select a tile to use "+a.name+".");return true;
    }
    /** Existing authenticated, coordinate-bounded walk packet supplies the destination. */
    public static boolean consumeTile(Player p,WorldTile tile){
        State s=state(p);Ability a=s.armedDive;if(a==null)return false;s.armedDive=null;
        if(now(p)>s.armedUntil)return false;
        String why=refusal(p,a);if(why!=null){p.sendMessage(why);return true;}
        if(!diveTo(p,tile)){p.sendMessage("You cannot dive there.");return true;}
        Native950AbilityPresentation.cast(p,a,null,0);
        Native950OffensiveAbilities.setCooldown(p,DIVE,Native950InventionCombatPerks.mobileCooldown(p,DIVE,34));Native950OffensiveAbilities.setCooldown(p,BLADED,Native950InventionCombatPerks.mobileCooldown(p,BLADED,34));
        // A ground-tile Bladed Dive is movement-only, as the current Wiki specifies.
        return true;
    }
    /** Called only after the existing NPC visibility/identity/interaction gates. */
    public static boolean consumeNpc(Player p,NPC npc){
        State s=state(p);Ability a=s.armedDive;if(a==null)return false;
        if(a.row==7)return consumeTile(p,new WorldTile(npc));
        s.armedDive=null;if(now(p)>s.armedUntil)return false;
        String why=refusal(p,a);if(why!=null){p.sendMessage(why);return true;}
        if(p.getNative950Combat()==null||p.getNative950Combat().abilityLoadout(p,npc)==null){p.sendMessage("You cannot attack that creature.");return true;}
        List<WorldTile> ends=Native950MeleeReach.contactTiles(npc,npc.getSize());ends.sort((x,y)->Integer.compare(distance(p,x),distance(p,y)));
        WorldTile end=ends.isEmpty()?null:ends.get(0);
        if(end==null||distance(p,end)>10||(!end.matches(p)&&!moveExact(p,end,10))){p.sendMessage("You cannot dive to that creature.");return true;}
        s.diveTarget=npc;s.diveDestination=end;s.diveArrivalDeadline=now(p)+3;
        Native950AbilityPresentation.cast(p,a,npc,0);
        s.suppressDiveDamage|=Native950Abilities.globalBlocked(p);
        Native950OffensiveAbilities.setCooldown(p,DIVE,Native950InventionCombatPerks.mobileCooldown(p,DIVE,34));Native950OffensiveAbilities.setCooldown(p,BLADED,Native950InventionCombatPerks.mobileCooldown(p,BLADED,34));
        return true;
    }
    public static void cancelTargeting(Player p){State s=state(p);s.armedDive=null;}
    public static boolean movement(Ability a){return owns(a)&&(a.row==7||a.row==29);}
    /** Collision-clipped directional movement shared by Surge/Escape; no coordinates can cross a wall. */
    public static boolean dash(Player p,int dx,int dy,int maxTiles){
        dx=Integer.signum(dx);dy=Integer.signum(dy);if(dx==0&&dy==0)return false;
        return moveToward(p,new WorldTile(p.getX()+dx*maxTiles,p.getY()+dy*maxTiles,p.getPlane()),maxTiles);
    }
    interface Steps {boolean free(int plane,int x,int y);boolean step(int plane,int x,int y,int dx,int dy);}
    static WorldTile clipped(WorldTile start,WorldTile requested,int limit,Steps c){
        if(start==null||requested==null||start.getPlane()!=requested.getPlane()||limit<1)return null;
        int x=start.getX(),y=start.getY(),plane=start.getPlane();
        int tx=requested.getX(),ty=requested.getY();int dx=tx-x,dy=ty-y,total=Math.max(Math.abs(dx),Math.abs(dy));
        if(total==0)return null;int steps=Math.min(Math.min(limit,10),total);
        for(int i=1;i<=steps;i++){
            int nx=start.getX()+(int)Math.round((double)dx*i/total),ny=start.getY()+(int)Math.round((double)dy*i/total);
            int sx=nx-x,sy=ny-y;
            if(nx<0||ny<0||nx>16383||ny>16383||!c.free(plane,nx,ny)||!c.step(plane,x,y,sx,sy)||!c.step(plane,nx,ny,-sx,-sy))break;
            x=nx;y=ny;
        }
        return x==start.getX()&&y==start.getY()?null:new WorldTile(x,y,plane);
    }
    private static final Steps WORLD_STEPS=new Steps(){
        public boolean free(int pl,int x,int y){return World.isFloorFree(pl,x,y);}
        public boolean step(int pl,int x,int y,int dx,int dy){return World.checkWalkStep(pl,x,y,dx,dy,1);}
    };
    private static boolean moveExact(Player p,WorldTile tile,int limit){
        WorldTile end=clipped(new WorldTile(p),tile,limit,WORLD_STEPS);
        return end!=null&&end.matches(tile)&&moveToward(p,tile,limit);
    }
    private static boolean diveTo(Player p,WorldTile tile){
        if(tile.getPlane()!=p.getPlane()||!movementAllowed(p))return false;
        if(distance(p,tile)<=10)return moveExact(p,tile,10);
        // Far Dive follows the nearest compass direction and stops at collision, like Surge.
        double angle=Math.atan2(tile.getY()-p.getY(),tile.getX()-p.getX());int oct=(int)Math.round(angle/(Math.PI/4));
        int[] dx={1,1,0,-1,-1,-1,0,1},dy={0,1,1,1,0,-1,-1,-1};int i=(oct+8)%8;
        // A valid far Dive activates even when the first step is obstructed (Wiki Dive).
        dash(p,dx[i],dy[i],10);return true;
    }
    public static boolean moveToward(Player p,WorldTile requested,int maxTiles){
        if(!movementAllowed(p))return false;
        WorldTile dest=clipped(new WorldTile(p),requested,maxTiles,WORLD_STEPS);
        if(dest==null)return false;
        state(p).lastDashDestination=new WorldTile(dest);p.resetWalkSteps();p.setRouteEvent(null);p.setNextFaceWorldTile(dest);
        p.setNextForceMovement(new NewForceMovement(dest,1,null,0,Utils.getAngle(dest.getX()-p.getX(),dest.getY()-p.getY())));
        return true;
    }
    private static boolean movementAllowed(Player p){return p!=null&&!p.isLocked()&&!p.isStunned()&&!p.isFrozen()&&!p.isDead()&&!p.hasFinished()&&p.isActive()
            &&!p.isNative950ForceMovementActive()&&!p.hasTeleported()&&p.getNextWorldTile()==null&&p.getControlerManager().getControler()==null;}
    /** Barge clears bound, then charges to the nearest reachable contact tile within ten tiles. */
    public static boolean barge(Player p,NPC target){
        if(p==null||target==null||p.getPlane()!=target.getPlane()||p.isLocked()||p.isStunned()||p.isDead()||p.hasFinished()||!p.isActive()
                ||p.isNative950ForceMovementActive()||p.hasTeleported()||p.getNextWorldTile()!=null||p.getControlerManager().getControler()!=null)return false;
        List<WorldTile> ends=Native950MeleeReach.contactTiles(target,target.getSize());
        ends.sort((a,b)->Integer.compare(distance(p,a),distance(p,b)));
        for(WorldTile end:ends){if(distance(p,end)>10)continue;if(distance(p,end)==0){p.unFreeze();return true;}
            WorldTile available=clipped(new WorldTile(p),end,10,WORLD_STEPS);
            if(available==null||!available.matches(end))continue;
            p.unFreeze();if(moveToward(p,end,10))return true;}
        return false;
    }
    private static int distance(WorldTile a,WorldTile b){return Math.max(Math.abs(a.getX()-b.getX()),Math.abs(a.getY()-b.getY()));}
    public static Ability byName(String text){
        if(text==null)return null;String n=text.trim().replace('_',' ');
        for(Ability a:Arrays.asList(SLAUGHTER,MASSACRE,GREATER_BARGE,GREATER_FURY,GREATER_FLURRY))if(a.name.equalsIgnoreCase(n))return a;return null;
    }
    public static void verify(){
        Native950MeleeAbilityModifiers.verify();
        List<Ability> all=new ArrayList<>(ROWS);all.addAll(Arrays.asList(SLAUGHTER,MASSACRE,GREATER_BARGE,GREATER_FURY,GREATER_FLURRY));
        for(Ability a:all){GeneralRequirementMap p=GeneralRequirementMap.getMap(a.struct);
            if(intValue(p,2793)!=a.row||!a.name.equals(p.getStringValue(2794))||intValue(p,2807)!=a.level||intValue(p,2796)!=a.cooldown
                    ||intValue(p,2799)!=a.kind||intValue(p,2798)!=a.cost||intValue(p,2800)!=a.gain||intValue(p,2915)!=a.animationEnum
                    ||(intValue(p,2811)==1)!=a.dualWield||(intValue(p,2812)==1)!=a.twoHanded)
                throw new IllegalStateException("Melee expansion cache row changed: "+a.name);
        }
        for(Ability a:ROWS)if(RS3ClientScriptMap.getMap(10147).getIntValue(a.row)!=a.struct)
            throw new IllegalStateException("Melee expansion enum row changed: "+a.name);
    }
    private static int intValue(GeneralRequirementMap p,int key){Object value=p.getValue(key);return value instanceof Integer?(Integer)value:0;}
}
