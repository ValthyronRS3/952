package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Hit;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.client.Native950AbilityBook.Effect;
import com.rs.game.player.client.Native950OffensiveAbilities.Strike;
import java.util.*;

/** Post-modernisation ranged and magic abilities. Cache identity is separate from the
 * server effect: notably Snipe's client channel markers are not two damaging attacks.
 * Damage, secondary-hit count and statuses follow the current Wiki pages cited in
 * reports/abilities-ranged-magic-2026-09-23.md. All mutable effects are session-owned. */
public final class Native950RangedMagicAbilityExpansion {
    private static final int R=Native950AbilityBook.RANGED,M=Native950AbilityBook.MAGIC;
    private static final Object KEY=new Object();
    private static final List<Ability> ADDED=Collections.unmodifiableList(Arrays.asList(
        row(R,3,14665,"Escape",7,5,34,0,0,0,true,0,0,0),
        row(R,4,14666,"Snipe",2,7,100,0,0,10140,false,300,360,0),
        row(R,6,14669,"Snap Shot",2,2,0,250,0,10139,false,135,155,0),
        row(R,7,14670,"Rapid Fire",2,62,34,250,0,10141,false,75,85,0),
        row(R,8,14671,"Bombardment",2,36,0,250,0,6719,false,220,260,0),
        row(R,9,14674,"Deadshot",4,21,50,600,0,10142,false,105,125,0),
        row(R,10,19251,"Death's Swiftness",4,76,100,1000,0,0,true,0,0,50),
        row(R,11,52799,"Galeshot",1,58,34,0,90,10143,false,90,110,10),
        row(R,12,28177,"Shadow Tendrils",2,75,75,0,0,8806,false,200,240,17),
        row(R,13,31986,"Corruption Shot",2,70,25,200,0,6713,false,90,110,0),
        row(R,17,45801,"Quiver ammo slot 1",7,0,0,0,0,0,true,0,0,0),
        row(R,18,45802,"Quiver ammo slot 2",7,0,0,0,0,0,true,0,0,0),
        row(R,19,52796,"Imbue: Shadows",2,90,100,400,0,10144,true,0,0,50),
        row(M,1,14725,"Runic Charge",7,26,50,0,0,6706,true,0,0,25),
        row(M,2,14726,"Surge",7,5,34,0,0,0,true,0,0,0),
        row(M,4,14728,"Chain",1,51,17,0,90,10090,false,70,90,0),
        row(M,7,14731,"Asphyxiate",2,59,34,250,0,10087,false,120,140,8),
        row(M,9,14733,"Wild Magic",2,3,9,250,0,10091,false,125,155,0),
        row(M,10,14735,"Tsunami",4,90,100,1000,0,7124,false,225,275,50),
        row(M,11,14736,"Omnipower",4,12,50,600,0,10092,false,420,500,0),
        // Sunshine is an area mode in the cache but casts at the player's location without a target.
        row(M,164,19254,"Sunshine",4,76,100,1000,0,6712,true,0,0,50),
        row(M,165,19342,"Sonic Wave",1,6,25,0,90,7122,false,90,110,0),
        row(M,166,19343,"Concentrated Blast",1,66,9,0,90,10104,false,30,40,6),
        row(M,169,28180,"Smoke Tendrils",2,75,75,0,0,8805,false,55,65,8),
        row(M,172,31985,"Corruption Blast",2,70,25,200,0,7914,false,90,110,0),
        row(M,204,37220,"Golden Touch",7,55,200,0,0,0,true,0,0,100),
        row(M,216,45800,"Magma Tempest (Targeted)",2,85,35,200,0,10110,false,35,45,0),
        row(M,217,28927,"Magma Tempest",2,85,35,200,0,10110,false,35,45,0),
        row(M,265,53444,"Sanguine offering",7,96,150,0,0,0,true,0,0,0)
    ));
    private Native950RangedMagicAbilityExpansion() { }
    private static Ability row(int book,int row,int struct,String name,int kind,int level,int cd,int cost,int gain,int anim,
            boolean self,int min,int max,int duration){
        return new Ability(book,row,struct,name,kind,level,cd,cost,gain,anim,self,false,false,min,max,
                Effect.EXTERNAL,duration,0,0,0,0,0,0,0,0,0,0,0,0,0,0);
    }
    public static List<Ability> abilities(){return ADDED;}
    public static boolean owns(Ability a){return a!=null&&(a.book==R||a.book==M);}
    private static boolean is(Ability a,int b,int row){return a!=null&&a.book==b&&a.row==row;}
    private static long now(Player p){return Native950Abilities.clock(p);}
    private static final class State {
        final Object owner;
        long runicUntil,flowUntil,concentratedUntil,galeUntil,shadowUntil,tsunamiUntil,mightUntil,goldenUntil,blastUntil,combustInstantUntil;
        boolean castWinds,lastHitCritical; Boolean impactWinds;
        final Map<Strike,Boolean> winds=new WeakHashMap<Strike,Boolean>();
        int bloodTithe,glacial;long bloodUntil,glacialUntil,frostUntil;boolean frostPending;
        double combustBoost=1.25;
        int flow,concentrated,concentratedWeapon=-1;double might,castConcentratedBonus; boolean chargedCast;Ability cast,ground;long groundUntil,mirrorUntil;
        Zone sunshine,swiftness;Timed channel;List<NPC> chain=new ArrayList<NPC>();NPC chainPrimary;long chainUntil;double chainScale;
        final Map<NPC,Native950TargetLife> chainLives=new IdentityHashMap<NPC,Native950TargetLife>();
        Native950TargetLife chainPrimaryLife;
        final Map<Strike,Map<NPC,Native950TargetLife>> mirrorLives=new WeakHashMap<Strike,Map<NPC,Native950TargetLife>>();
        final List<Timed> timed=new ArrayList<Timed>();final List<Field> fields=new ArrayList<Field>();final List<Burst> bursts=new ArrayList<Burst>();
        final List<RiderBurn> riderBurns=new ArrayList<RiderBurn>();
        State(Player p){owner=p.getRealChannel();}
    }
    private static State state(Player p){
        if(p==null)return null;Object v=p.getTemporaryAttributtes().get(KEY);
        if(v instanceof State&&((State)v).owner==p.getRealChannel())return (State)v;
        State s=new State(p);p.getTemporaryAttributtes().put(KEY,s);return s;
    }
    private static final class Zone {
        final WorldTile tile;final NPC target;final int style;final double base;final long begins,until;final boolean damaging;long next;
        Zone(Player p,NPC n,int style,double base,int duration,boolean damaging){tile=new WorldTile(p);target=n;this.style=style;this.base=base;begins=now(p)+1;until=now(p)+duration;next=now(p)+3;this.damaging=damaging;}
    }
    private static final class Timed {
        final Strike strike;final NPC target;final WorldTile origin;final boolean channel,mobile,dot,corruption;
        final List<NPC> mirrors;final double mirrorScale,initial,criticalChance;final long mirrorUntil,channelUntil;final int weapon;
        final boolean tumekenChannel;
        final Native950TargetLife life;
        int index,total,interval;long next;boolean collapse;double acceleration=1;
        final Set<NPC> infected;
        Timed(Player p,NPC n,Strike strike,int index,int total,int interval,long next,boolean channel,boolean mobile,
                boolean dot,boolean corruption,double initial,List<NPC> mirrors,double mirrorScale,Set<NPC> infected){
            this.strike=strike;target=n;origin=new WorldTile(p);this.index=index;this.total=total;this.interval=interval;this.next=next;
            life=new Native950TargetLife(p,n);
            this.channel=channel;this.mobile=mobile;this.dot=dot;this.corruption=corruption;this.initial=initial;
            this.mirrors=mirrors;this.mirrorScale=mirrorScale;this.mirrorUntil=state(p).mirrorUntil;this.weapon=p.getEquipment().getWeaponId();this.infected=infected;
            // The eight-hit variant and its reduced window are one accepted cast. Swapping a
            // piece later must never turn eight reduced hits into eight full-strength hits.
            this.tumekenChannel=channel&&is(strike.ability,M,7)&&total==8;
            // Cast0 -> attacks1/3/5/7 (or1..8/1..3); Snipe releases its one attack at3.
            this.channelUntil=channel?next+(long)(total-index-1)*interval
                    +(strike.ability==Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL?1:0):0;
            // Concentrated Blast empowers the next attack, not every attack in the next channel.
            // Its bonus already applied to the primary hit; later channel attacks roll without it.
            this.criticalChance=strike.critChance-strike.ringCriticalChance-(channel?state(p).castConcentratedBonus
                    +Native950RangedMagicEquipment.criticalChance(p,strike.ability.style()):0);
        }
    }
    private static final class Burst {
        final Strike strike;final NPC target;final Native950TargetLife life;final int hits,min,max;final long next,mirrorUntil;final List<NPC> mirrors;final double mirrorScale;
        Burst(Player p,NPC n,Strike st,int hits,int min,int max,List<NPC> mirrors,double scale){strike=st;target=n;life=new Native950TargetLife(p,n);this.hits=hits;this.min=min;this.max=max;next=now(p)+1;mirrorUntil=state(p).mirrorUntil;this.mirrors=mirrors;mirrorScale=scale;}
    }
    private static final class Field {final WorldTile center;final Strike strike;int left=8;long next;
        Field(Player p,WorldTile center,Strike strike){this.center=new WorldTile(center);this.strike=strike;next=now(p)+2;}}
    private static final class RiderBurn {final NPC target;final Native950TargetLife life;final int damage;int left=2;long next;
        RiderBurn(Player p,NPC target,int damage){this.target=target;life=new Native950TargetLife(p,target);this.damage=damage;next=now(p)+2;}}
    static void clearDotsOn(Player p,NPC target){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);if(v instanceof State){State s=(State)v;for(Timed t:s.timed)if(t.dot&&t.target==target)t.index=t.total;s.riderBurns.removeIf(t->t.target==target);}}
    public static void reset(Player p){if(p!=null){p.getTemporaryAttributtes().remove(KEY);Native950RangedMagicWeaponSpecials.reset(p);Native950RangedMagicEquipment.reset(p);Native950ChannelBar.reset(p);
        for(int struct:new int[]{Native950BuffBar.ANIMA_CHARGED,Native950BuffBar.FLOW,Native950BuffBar.GREATER_FLOW,
                Native950BuffBar.SEARING_WINDS,Native950BuffBar.SHADOW_IMBUED,Native950BuffBar.CHANNELLED_MIGHT,
                Native950BuffBar.BLAST_INFUSED,Native950BuffBar.TSUNAMI,Native950BuffBar.GLACIAL_EMBRACE,
                Native950BuffBar.BLOOD_TITHE,Native950BuffBar.FROST_SURGE_COOLDOWN})Native950BuffBar.clear(p,struct);
        Native950BuffBar.magicCounts(p,0,0);}}
    public static void cancel(Player p){State s=state(p);if(s==null)return;if(s.channel!=null){s.timed.remove(s.channel);s.channel=null;Native950ChannelBar.end(p,Native950ChannelBar.CANCELLED);}}
    public static void cancelForWalking(Player p){if(!mobileChannel(p))cancel(p);}
    public static boolean ownBurning(Player p,NPC target){State s=state(p);for(Timed t:s.timed)if(t.target==target&&is(t.strike.ability,M,5)&&t.index<t.total&&t.life.matches(p.getNative950Combat()))return true;return false;}
    public static int countDoTs(Player p){int count=0;for(Timed t:state(p).timed)if(t.dot&&t.index<t.total)count++;return count;}
    public static boolean burning(Player p,NPC target){return ownBurning(p,target)||Native950OffensiveAbilities.burning(p,target)||Native950DgRingCombat.burning(p,target);}
    public static boolean channelling(Player p){State s=state(p);return s!=null&&s.channel!=null;}
    public static boolean mobileChannel(Player p){State s=state(p);return channelling(p)&&s.channel.mobile;}
    public static boolean offGlobal(Ability a){return is(a,M,1)||is(a,M,2)||is(a,R,3)||is(a,R,17)||is(a,R,18)||is(a,M,204)||is(a,M,265);}
    public static boolean revolution(Ability a){return !offGlobal(a)&&!is(a,M,216);}
    private static boolean has(Player p,String key){return Native950AbilityUnlocks.has(p,key);}
    public static String refusal(Player p,Ability a){
        if(!owns(a))return null;
        String special=Native950RangedMagicWeaponSpecials.refusal(p,a);if(special!=null)return special;
        String key=is(a,R,10)?"deaths_swiftness":is(a,M,164)?"sunshine":is(a,R,12)?"shadow_tendrils":is(a,M,169)?"smoke_tendrils":is(a,R,13)?"corruption_shot":is(a,M,172)?"corruption_blast":is(a,M,204)?"golden_touch":is(a,M,265)?"sanguine_offering":is(a,M,216)||is(a,M,217)?"magma_tempest":null;
        if(key!=null&&!has(p,key))return "You must unlock "+a.name+" before using it.";
        if(is(a,R,17)||is(a,R,18))return Native950PernixQuiver.selectRefusal(p,a.row-17);
        if(is(a,M,2)||is(a,R,3)){
            if(p.isFrozen()||p.isStunned())return "You cannot dash while bound or stunned.";
        }
        return null;
    }
    /** Flow is a reduction in percentage points of the entire adrenaline bar, not percent of cost. */
    public static int reducedCost(int cost,int flow){return Math.max(0,cost-Math.max(0,flow));}
    public static int cost(Player p,Ability a){State s=state(p);int cost=is(a,M,10)?Math.max(0,a.cost-120*glacialStacks(p)):a.cost;
        return a.book==M&&cost>0&&s.flowUntil>now(p)?reducedCost(cost,s.flow):cost;}
    public static boolean self(Player p,Ability a){
        if(is(a,M,216))return armGround(p,a);
        if(!owns(a)||!a.targetless)return false;State s=state(p);long tick=now(p);
        if(is(a,R,17)||is(a,R,18))return Native950PernixQuiver.select(p,a.row-17);
        if(is(a,M,1)){s.runicUntil=tick+25;publishBuffs(p,s);return true;}
        if(is(a,M,265)){
            int damage=sanguineDamage(p.getSkills().getLevelForXp(Skills.HITPOINTS));
            if(p.getNative950Combat()!=null)p.getNative950Combat().abilitySelfHit(p,damage);
            else p.applyHit(new Hit(p,damage,Hit.HitLook.REGULAR_DAMAGE));
            Native950OffensiveAbilities.resetCooldown(p,M,1);return true;
        }
        if(is(a,R,19)){s.shadowUntil=tick+50;publishBuffs(p,s);return true;}
        if(is(a,M,204)){s.goldenUntil=tick+100;return true;}
        if(is(a,M,2)||is(a,R,3)){
            // RuneScape orientation: 0 south, 4096 west, 8192 north, 12288 east.
            double angle=(p.getDirection()&16383)*Math.PI/8192.0;
            int dx=(int)Math.round(-Math.sin(angle)),dy=(int)Math.round(-Math.cos(angle));
            if(is(a,R,3)){dx=-dx;dy=-dy;}
            WorldTile origin=new WorldTile(p);
            boolean moved=Native950MeleeAbilityExpansion.dash(p,dx,dy,is(a,R,3)?escapeDistance(p):10);
            if(moved&&is(a,M,2))Native950AchievementEvents.surged(p,origin);
            return moved;
        }
        if(is(a,R,10)||is(a,M,164)){
            Native950MeleeCombat combat=p.getNative950Combat();NPC n=combat==null?null:combat.engagedTarget(p);
            Native950AbilityLoadout loadout=combat==null?null:combat.weaponLoadout(p);
            double base=loadout==null?0:loadout.base;
            boolean greater=has(p,a.book==R?"greater_deaths_swiftness":"greater_sunshine");
            boolean planted=perk(p,"Planted Feet")>0;
            Zone z=new Zone(p,n,a.style(),base,greater||planted?63:50,!planted);
            if(a.book==R)s.swiftness=z;else s.sunshine=z;
            return true;
        }
        return false;
    }
    /** Base Constitution life points only: equipment and current/boosted HP never increase this cost. */
    static int sanguineDamage(int constitution){return Math.max(0,constitution)*4;}
    /** Targeted Magma uses the existing authenticated walk-coordinate packet for area selection. */
    public static boolean armGround(Player p,Ability a){if(!is(a,M,216))return false;State s=state(p);s.ground=a;s.groundUntil=now(p)+25;p.sendMessage("Select a ground tile within 8 squares for Magma Tempest.");return true;}
    public static void cancelTargeting(Player p){State s=state(p);if(s!=null)s.ground=null;}
    public static boolean consumeTile(Player p,WorldTile tile){
        State s=state(p);Ability a=s.ground;if(a==null)return false;s.ground=null;
        if(now(p)>s.groundUntil)return false;
        if(!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||p.getRealChannel()==null||!p.getRealChannel().isActive()
                ||p.isLocked()||p.closeInterfaceLocked||p.isStunned()||p.isNative950ForceMovementActive()||p.hasTeleported()||p.getNextWorldTile()!=null||!p.getControlerManager().canWalk())return true;
        String why=refusal(p,a);if(why!=null){p.sendMessage(why);return true;}
        if(p.getSkills().getLevelForXp(Skills.MAGIC)<a.level||p.getSkills().getLevel(Skills.MAGIC)<a.level){p.sendMessage("You need level 85 Magic to use Magma Tempest.");return true;}
        if(Native950Abilities.globalBlocked(p)||Native950OffensiveAbilities.channelling(p)||Native950OffensiveAbilities.remaining(p,a)>0){p.sendMessage("Magma Tempest is still recharging.");return true;}
        if(!within(p,tile,8)||!World.isFloorFree(tile.getPlane(),tile.getX(),tile.getY())||!p.clipedProjectile(tile,false)){p.sendMessage("You cannot cast Magma Tempest there.");return true;}
        Native950MeleeCombat combat=p.getNative950Combat();Native950AbilityLoadout l=combat==null?null:combat.weaponLoadout(p);
        if(l==null||l.style!=Native950CombatStyles.MAGIC){p.sendMessage("You need a Magic weapon equipped to use Magma Tempest.");return true;}
        why=Native950AbilityExpansion.adrenalineRefusal(p,a);if(why!=null){p.sendMessage(why);return true;}
        why=Native950ChargePack.combatRefusal(p);if(why!=null){p.sendMessage(why);return true;}
        int animation=Native950OffensiveAbilities.animation(a,l.animationKey);if(animation<0)return true;
        Native950CombatStyles.Profile weapon=Native950CombatStyles.profile(p.getEquipment().getWeaponId());
        why=weapon.costRefusal(p);if(why!=null){p.sendMessage(why);return true;}
        if(!Native950CombatRuneCost.pay(p,l.spell,combat.rolls))return true;
        if(!Native950ChargePack.combatUse(p))return true;
        if(Native950Ingenuity.consume(p))l=l.withIngenuity();
        Native950AbilityExpansion.pay(p,a);gainBloodTithe(p);activated(p,a,null);Native950OffensiveAbilities.setCooldown(p,a,Native950InventionCombatPerks.mobileCooldown(p,a,a.cooldown)); /* BIG8 invention: Mobile */
        Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);p.resetWalkSteps();p.setNextAnimation(new Animation(animation));
        Native950AbilityPresentation.cast(p,a,null,animation);
        Strike strike=new Strike(a,0,animation,null,l.base,l.chance,l.prayer*multiplier(p,a,null),0,l.critLevel,l);
        s.fields.add(new Field(p,tile,strike));return true;
    }
    public static void activated(Player p,Ability a,NPC target){
        Native950RangedMagicWeaponSpecials.activated(p,a);
        State s=state(p);long tick=now(p);s.cast=a;
        s.castConcentratedBonus=a.book==M&&!a.targetless&&!is(a,M,169)
                &&s.concentratedWeapon==p.getEquipment().getWeaponId()&&s.concentratedUntil>tick?s.concentrated/100.0:0;
        s.castWinds=a.book==R&&s.galeUntil>0&&s.galeUntil>=tick;
        if(a.book==M&&!a.targetless)gainGlacial(p);
        s.chargedCast=a.book==M&&s.runicUntil>tick&&(a.row==165||a.row==166||a.row==6);
        if(s.chargedCast)s.runicUntil=0;
        if(is(a,M,10))s.tsunamiUntil=tick+50;
        if(a.book==M&&a.cost>0&&s.flowUntil>tick){s.flow=0;s.flowUntil=0;}
        if(a.book==M&&!a.targetless&&a.row!=166){s.concentrated=0;s.concentratedUntil=0;}
        publishBuffs(p,s);
    }
    private static boolean inZone(Player p,Zone zone){return zone!=null&&zone.begins<=now(p)&&zone.until>now(p)&&(zone.style==Native950CombatStyles.RANGED||within(p,zone.tile,3));}
    static boolean insideSunshine(Player p){return p!=null&&inZone(p,state(p).sunshine);}
    static boolean within(WorldTile a,WorldTile b,int radius){return a!=null&&b!=null&&a.getPlane()==b.getPlane()&&Math.abs(a.getX()-b.getX())<=radius&&Math.abs(a.getY()-b.getY())<=radius;}
    public static double multiplier(Player p,Ability a,NPC target){
        if(!owns(a)||a.effect==Effect.BURN||a.effect==Effect.BLEED||is(a,R,13)||is(a,M,172))return 1;
        State s=state(p);return inZone(p,a.book==R?s.swiftness:s.sunshine)?1.5:1;
    }
    public static double basicMultiplier(Player p,int style,NPC target){State s=state(p);return inZone(p,style==Native950CombatStyles.RANGED?s.swiftness:style==Native950CombatStyles.MAGIC?s.sunshine:null)?1.5:1;}
    public static double criticalBonus(Player p,Ability a){
        if(!owns(a))return a==null?0:Native950RangedMagicEquipment.criticalChance(p,a.style());State s=state(p);
        if(is(a,R,12)||is(a,M,169))return 1;
        if(s.concentratedWeapon!=p.getEquipment().getWeaponId()){s.concentrated=0;s.concentratedUntil=0;}
        return (is(a,M,9)?.1:0)+(a.book==M&&s.concentratedUntil>now(p)?s.concentrated/100.0:0)
                +Native950RangedMagicEquipment.criticalChance(p,a.style());
    }
    public static int basicWindowBonus(Player p,int style){return style==Native950CombatStyles.MAGIC&&state(p).blastUntil>now(p)?8:0;}
    public static double basicCriticalBonus(Player p,int style){State s=state(p);if(style!=Native950CombatStyles.MAGIC||s.concentratedUntil<=now(p)||s.concentratedWeapon!=p.getEquipment().getWeaponId())return 0;
        double bonus=s.concentrated/100.0;s.concentrated=0;s.concentratedUntil=0;return bonus;}
    /** Called once per actual damaging impact by the shared engine, including basic attacks. */
    public static int outgoing(Player p,NPC target,int style,double base,int damage,boolean critical,boolean dot){
        damage=Native950InventionCombatPerks.outgoing(p,target,style,damage,dot); // BIG8 invention: slayer perks, Genocidal, Ruthless, Spendthrift
        if(dot)damage=(int)Math.floor(damage*Native950MeleeAbilityModifiers.bleedMultiplier(target));
        if(damage<=0)return damage;State s=state(p);long tick=now(p);
        if(style==Native950CombatStyles.RANGED){
            if(!dot&&s.shadowUntil>tick)Native950Abilities.gainAdrenaline(p,50);
            boolean winds=s.impactWinds!=null?s.impactWinds:s.galeUntil>=tick&&s.galeUntil>0;
            if(!dot&&winds)damage+=(int)Math.floor(Math.max(0,base)*.2/10.0);
        }
        return damage; // Actual hit cap follows all impact modifiers in the shared target pipeline.
    }
    public static void critical(Player p,int style,int count){State s=state(p);if(count>0&&style==Native950CombatStyles.MAGIC&&s.tsunamiUntil>now(p))Native950Abilities.gainAdrenaline(p,80*count);}
    public static void onAnyCritical(Player p,int style,int count){critical(p,style,count);}
    public static void beforeHit(Player p,Ability a,NPC target,double base){ }
    private static boolean delayedChannel(Ability a){return is(a,R,7)||is(a,M,7)||is(a,M,166)||is(a,M,169);}
    public static boolean suppressPrimaryHit(Ability a){return delayedChannel(a)||is(a,R,4)||is(a,M,216)||is(a,M,217);}
    public static Integer primaryDamage(Player p,Ability a,NPC target,double base,double chance,double prayer,double critChance,int strength,Native950MeleeCombat.Rolls rolls){
        return primaryDamage(p,a,target,base,chance,prayer,critChance,strength,rolls,Native950InventionCombatPerks.precise(p));
    }
    public static Integer primaryDamage(Player p,Ability a,NPC target,double base,double chance,double prayer,double critChance,int strength,Native950MeleeCombat.Rolls rolls,double precise){
        if(!owns(a))return null;
        if(a.book==M&&!a.targetless)gainBloodTithe(p);
        if(is(a,R,4)||is(a,M,216)||is(a,M,217))return 0;
        if(a.effect!=Effect.EXTERNAL&&!is(a,M,6)&&!is(a,M,3)&&!is(a,M,5)&&!is(a,R,5)&&a.kind!=0)return null;
        int[] w=a.kind==0?new int[]{90,110}:window(p,a,0);State s=state(p);
        if(is(a,M,3))w=new int[]{65,75};
        if(is(a,R,5)){int rank=perk(p,"Caroming");w=new int[]{75+4*rank,85+4*rank};}
        if(is(a,M,5)){int bonus=s.blastUntil>now(p)?8:0;
            double boost=Native950InventionCombatPerks.abilityMultiplier(p,a,target)*(s.combustInstantUntil>now(p)?s.combustBoost:1)*bloodTitheMultiplier(p,Native950CombatStyles.MAGIC);
            return Native950CombatUnits.engine(base*(27+bonus+6*rolls.unit())/100.0*boost*Native950MeleeFormulas.damagePotential(chance),rolls.round());}
        if(is(a,M,6)){w=s.runicUntil>now(p)?new int[]{260,310}:new int[]{110,130};prayer*=dragonBreathMultiplier(p,target);}
        if(is(a,R,13)||is(a,M,172))return Native950CombatUnits.engine(base*(w[0]+(w[1]-w[0]+Native950PernixCombat.maxWindowBonus(p,target,a.style(),w[1]))*rolls.unit())/100.0*Native950MeleeFormulas.damagePotential(chance),rolls.round());
        return hit(p,target,a,base,chance,prayer,critChance,strength,w[0],w[1],rolls,precise);
    }
    private static int hit(Player p,NPC target,Ability a,double base,double chance,double prayer,double critChance,int strength,int min,int max,Native950MeleeCombat.Rolls rolls,double precise){
        return hit(p,target,a,base,chance,prayer,critChance,strength,min,max,rolls,0,precise,a.style()==Native950CombatStyles.MAGIC&&Native950RangedMagicWeaponSpecials.surgingStorm(p));
    }
    private static int hit(Player p,NPC target,Ability a,double base,double chance,double prayer,double critChance,int strength,int min,int max,Native950MeleeCombat.Rolls rolls,double precise,boolean surgingStorm){
        return hit(p,target,a,base,chance,prayer,critChance,strength,min,max,rolls,0,precise,surgingStorm);
    }
    private static double secondaryCriticalChance(Player p,NPC target,Strike strike){
        return strike.critChance-strike.ringCriticalChance+Native950CombatRings.criticalChance(p,target);
    }
    private static int hit(Player p,NPC target,Ability a,double base,double chance,double prayer,double critChance,int strength,int min,int max,Native950MeleeCombat.Rolls rolls,int channelHit,double precise,boolean surgingStorm){
        boolean magicChannel=is(a,M,7)||is(a,M,166)||is(a,M,169)||a==Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL;
        if(magicChannel)critChance+=Native950RangedMagicEquipment.channelChance(p,a.style(),channelHit);
        State s=state(p);double roll=rolls.unit(),crit=rolls.unit();boolean critical=crit>=0&&crit<critChance;
        if(a.book==M&&(a.kind==0||a.kind==1))base*=bloodTitheMultiplier(p,Native950CombatStyles.MAGIC);
        if(is(a,R,4)&&Native950RangedMagicEquipment.nightmare(p))chance=Math.min(1,chance+.25);
        double criticalExtra=(a.book==M?(is(a,M,9)?.2:0)+(s.mightUntil>now(p)?s.might:0):0)
                +Native950RangedMagicEquipment.criticalDamage(p,a.style())
                +Native950CombatRings.criticalDamage(p,target)
                +Native950Hexes.criticalDamageBonus(target,a.style())
                +(magicChannel?Native950RangedMagicEquipment.channelCriticalDamage(p,a.style(),channelHit):0);
        if(surgingStorm)criticalExtra+=Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit());
        int bonus=a.book==M&&(a.kind==1||a.kind==0)&&s.blastUntil>now(p)?8:0;
        int damage=Native950OffensiveAbilities.hit(base,chance,roll,crit,critChance,strength,min+bonus,max+bonus,1,prayer,rolls.round(),criticalExtra,precise,
                Native950PernixCombat.maxWindowBonus(p,target,a.style(),max+bonus));
        // Preserve this attack's roll independently of the aggregate critical-proc counter.
        s.lastHitCritical=critical&&damage>0;
        return damage;
    }
    static int[] damageWindow(int book,int row,int hit,boolean greater,boolean cape,boolean tumeken){
        if(book==R){switch(row){case 4:return new int[]{300,360};case 6:return new int[]{135,155};case 7:return new int[]{75,85};
            case 8:return new int[]{220,260};case 9:return cape?new int[]{55,75}:new int[]{105,125};case 11:return new int[]{90,110};
            case 12:return new int[]{200,240};case 13:return new int[]{90,110};}}
        if(book==M){switch(row){case 4:return greater?new int[]{80,100}:new int[]{70,90};case 7:return tumeken?new int[]{72,84}:new int[]{120,140};
            case 9:return new int[]{125,155};case 10:return new int[]{225,275};case 11:return cape?new int[]{120,150}:new int[]{420,500};
            case 165:return greater?new int[]{115,135}:new int[]{90,110};case 166:return greater?new int[]{40,50}:new int[]{30,40};
            case 169:return new int[][]{{55,65},{65,80},{75,95},{85,110}}[Math.min(3,Math.max(0,hit))];case 172:return new int[]{90,110};
            case 216:case 217:return new int[]{35,45};}}
        return new int[]{0,0};
    }
    private static int[] window(Player p,Ability a,int index){
        if(Native950RangedMagicWeaponSpecials.owns(a))return Native950RangedMagicWeaponSpecials.window(a,index);
        boolean greater=is(a,M,4)?has(p,"greater_chain"):is(a,M,165)?has(p,"greater_sonic_wave"):is(a,M,166)&&has(p,"greater_concentrated_blast");
        return damageWindow(a.book,a.row,index,greater,igneous(p,a.book),tumeken(p)>=4);
    }
    private static String itemName(Item item){try{return item==null?"":Native950CacheItems.definition(item.getId()).getName().toLowerCase(Locale.ROOT);}catch(RuntimeException absent){return "";}}
    private static boolean fleeting(Player p){return Native950RangedMagicEquipment.fleeting(p);}
    public static void basicAttackUsed(Player p,int style){if(style==Native950CombatStyles.RANGED&&fleeting(p))Native950OffensiveAbilities.reduceCooldown(p,Native950AbilityBook.byRow(R,4),6);}
    /** Senntisten spell passives count casts; secondary targets, multihits and DoT ticks never add stacks. */
    private static int selectedSpell(Player p){
        if(Cache.STORE==null)return -1;Native950Magic.Spell spell=Native950Magic.selected(p);return spell==null?-1:spell.struct;
    }
    static int bloodTitheStacks(Player p){State s=state(p);return s.bloodUntil>now(p)?s.bloodTithe:0;}
    static int glacialStacks(Player p){State s=state(p);return s.glacialUntil>now(p)?s.glacial:0;}
    private static void gainBloodTithe(Player p){if(selectedSpell(p)==44947){State s=state(p);s.bloodTithe=Math.min(12,bloodTitheStacks(p)+1);s.bloodUntil=now(p)+34;}}
    private static void gainGlacial(Player p){if(selectedSpell(p)==44950){State s=state(p);s.glacial=Math.min(5,glacialStacks(p)+1);s.glacialUntil=now(p)+34;
        if(s.glacial==5&&now(p)>=s.frostUntil)s.frostPending=true;}}
    public static void beforeBasicDamage(Player p,int style){if(style==Native950CombatStyles.MAGIC){gainBloodTithe(p);gainGlacial(p);}}
    public static double bloodTitheMultiplier(Player p,int style){return style==Native950CombatStyles.MAGIC?1+bloodTitheStacks(p)*.01:1;}
    public static void afterBasicStrike(Player p,NPC target,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){frostSurge(p,target,combat,rolls);}
    private static void frostSurge(Player p,NPC target,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        State s=state(p);if(!s.frostPending||target==null||combat==null)return;s.frostPending=false;
        if(selectedSpell(p)!=44950||glacialStacks(p)<5||now(p)<s.frostUntil)return;
        // Incite Fear (Wiki revision37180707) explicitly redirects this proc when
        // the selected target changes during the accepted triggering attack.
        NPC selected=combat.engagedTarget(p);
        if(selected!=null&&!selected.isDead()&&!selected.hasFinished())target=selected;
        Native950AbilityLoadout l=combat.abilityLoadout(p,target);if(l==null||l.style!=Native950CombatStyles.MAGIC)return;
        s.frostUntil=now(p)+20;Native950EclipsedSoul.takeCriticals();
        double prayer=l.prayer*basicMultiplier(p,Native950CombatStyles.MAGIC,target);
        for(NPC n:combat.chainTargets(p,target,8,2)){
            double roll=rolls.unit(),criticalRoll=rolls.unit();
            double criticalChance=Native950OffensiveAbilities.basicCritChance(p,Native950CombatStyles.MAGIC,n);
            int damage=Native950OffensiveAbilities.hit(l.base,combat.hitChance(p,n,l),roll,criticalRoll,
                    criticalChance,l.critLevel,10,50,1,prayer,rolls.round(),Native950Hexes.criticalDamageBonus(n,Native950CombatStyles.MAGIC)+Native950CombatRings.criticalDamage(p,n)
                    +criticalDamageBonus(p,Native950CombatStyles.MAGIC)+(l.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0),l.precise);
            combat.abilityHit(p,n,damage,n==combat.engagedTarget(p),Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,null,
                    damage>0&&criticalRoll>=0&&criticalRoll<criticalChance,null,n==target);
        }
        Native950AbilityExpansion.critical(p,Native950CombatStyles.MAGIC,Native950EclipsedSoul.takeCriticals());
    }
    /** Wiki footprint: cardinal 4x3 rectangle; diagonal 3x3 ahead plus two shoulder tiles and origin. */
    static boolean tsunamiTile(int x,int y,int towardX,int towardY){int dx=Integer.signum(towardX),dy=Integer.signum(towardY);if(dx==0&&dy==0)return false;
        if(dx==0)return y*dy>=1&&y*dy<=4&&Math.abs(x)<=1;
        if(dy==0)return x*dx>=1&&x*dx<=4&&Math.abs(y)<=1;
        int fx=x*dx,fy=y*dy;return (fx>=1&&fx<=3&&fy>=1&&fy<=3)||(fx==1&&fy==0)||(fx==0&&fy==1)||(fx==0&&fy==0);
    }
    private static boolean igneous(Player p,int book){String n=itemName(p.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_CAPE));return n.contains("igneous kal-zuk")||n.contains(book==R?"igneous kal-xil":"igneous kal-mej");}
    private static int tumeken(Player p){return Native950RangedMagicEquipment.chargedTumekenPieces(p);}
    static int escapeDistanceForRange(int range){return range<=0?7:Math.max(3,Math.min(8,range-1));}
    private static int escapeDistance(Player p){try{Native950RangedWeapons.Profile w=Native950RangedWeapons.resolve(p.getEquipment().getWeaponId());return escapeDistanceForRange(w==null?0:w.range);}catch(IllegalArgumentException absent){return 7;}}
    /** Reads actual powered gizmos; no client flags or item-name-only perk grants. */
    private static int perk(Player p,String name){int rank=0;for(Item item:p.getEquipment().getItems().getItems()){
        if(item==null||item.getInventionData()==null||item.getInventionData().getGizmos()==null||!Native950ChargePack.powered(p,item))continue;
        for(Gizmo gizmo:item.getInventionData().getGizmos())if(gizmo!=null)for(Perk perk:gizmo.getPerks())if(perk!=null&&name.equalsIgnoreCase(InventionDefinitions.getPerkNameById(perk.getId())))rank=Math.max(rank,perk.getRank());
    }return rank;}
    private static List<NPC> mirrors(Player p,NPC n,Strike strike){Ability a=strike.ability;State s=state(p);if(a.book!=M||a.targetless||a.row==4||a.row==6||a.row==10||a.row==172||a.row==216||a.row==217||s.chainPrimary!=n||s.chainPrimaryLife==null||!s.chainPrimaryLife.matches(p.getNative950Combat())||s.chainUntil<=now(p))return Collections.emptyList();
        List<NPC> list=new ArrayList<NPC>();Map<NPC,Native950TargetLife> lives=new IdentityHashMap<NPC,Native950TargetLife>();
        for(NPC target:s.chain){Native950TargetLife life=s.chainLives.get(target);if(life!=null&&life.matches(p.getNative950Combat())){list.add(target);lives.put(target,life);}}
        s.mirrorLives.put(strike,lives);s.chain.clear();s.chainLives.clear();s.mirrorUntil=s.chainUntil;s.chainUntil=0;return list;}
    private static boolean dot(Ability a){return is(a,M,5)||is(a,M,172)||is(a,R,13);}
    private static void mirror(Player p,List<NPC> mirrors,double scale,NPC primary,int damage,Strike strike,Native950MeleeCombat combat,boolean critical){
        Map<NPC,Native950TargetLife> lives=state(p).mirrorLives.get(strike);
        for(NPC n:mirrors)if(n!=primary&&!n.isDead()&&!n.hasFinished()&&lives!=null&&lives.get(n)!=null&&lives.get(n).matches(combat)){
            Native950AbilityPresentation.impact(p,strike.ability,n,strike.animation);
            if(dot(strike.ability)){
                int dealt=combat.abilityDotHit(p,n,damage,false,strike.loadout.look(),strike.loadout.style,strike.ability);
                if(is(strike.ability,M,5))Native950AncientMagicks.afterCombust(p,n,strike,dealt,combat.rolls.unit());
            }
            else combat.abilityHit(p,n,(int)(damage*scale),false,strike.loadout.look(),strike.loadout.style,strike.ability,critical,strike.loadout.spell,n==strike.originalPrimary);
            if(is(strike.ability,M,3)){Native950BossCombat.applyStatus(p,n,Native950BossFight.StatusKind.STUN,3);Native950BossCombat.applyStatus(p,n,Native950BossFight.StatusKind.BIND,3);}
        }
    }
    private static void emit(Player p,NPC n,int damage,Strike st,Native950MeleeCombat combat,List<NPC> mirrors,double mirrorScale){
        State s=state(p);boolean critical=s.lastHitCritical&&!dot(st.ability);Boolean previous=s.impactWinds;s.impactWinds=s.winds.get(st);
        try {
            Native950AbilityPresentation.impact(p,st.ability,n,st.animation);
            if(dot(st.ability)){
                int dealt=combat.abilityDotHit(p,n,damage,n==combat.engagedTarget(p),st.loadout.look(),st.loadout.style,st.ability);
                if(is(st.ability,M,5))Native950AncientMagicks.afterCombust(p,n,st,dealt,combat.rolls.unit());
            }
            else combat.abilityHit(p,n,damage,n==combat.engagedTarget(p),st.loadout.look(),st.loadout.style,st.ability,critical,st.loadout.spell,n==st.originalPrimary);
            mirror(p,mirrors,mirrorScale,n,damage,st,combat,critical);
        } finally {s.impactWinds=previous;}
    }
    public static boolean afterStrike(Player p,NPC npc,Strike strike,int actual,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        Ability a=strike.ability;if(!owns(a))return false;State s=state(p);long tick=now(p);
        if(is(a,M,5))Native950AncientMagicks.afterCombust(p,npc,strike,actual,rolls.unit());
        if(a.book==R)s.winds.put(strike,s.castWinds);
        if(a.book==M&&!suppressPrimaryHit(a))frostSurge(p,npc,combat,rolls);
        if(is(a,R,1)){Native950OffensiveAbilities.reduceCooldown(p,Native950AbilityBook.byRow(R,4),fleeting(p)?12:8);return false;}
        List<NPC> mirrors=mirrors(p,npc,strike);double mirrorScale=s.chainScale;if(!suppressPrimaryHit(a))mirror(p,mirrors,mirrorScale,npc,strike.damage,strike,combat,strike.critical);
        if(a.effect!=Effect.EXTERNAL&&!is(a,R,5)&&!is(a,M,6)&&!is(a,M,5))return false;
        if(a==Native950RangedMagicWeaponSpecials.DESCENT_OF_DARKNESS){
            emit(p,npc,hit(p,npc,a,strike.base,strike.chance,strike.prayer,secondaryCriticalChance(p,npc,strike),strike.strength,190,230,rolls,strike.loadout.precise,strike.loadout.surgingStorm),strike,combat,mirrors,mirrorScale);
        }else if(a==Native950RangedMagicWeaponSpecials.TEMPEST_OF_ARMADYL){
            // Current Wiki calculator: first hit at acceptance0, followups1..4, duration5.
            addTimed(p,s,npc,strike,1,5,1,tick+1,true,false,false,false,0,mirrors,mirrorScale,null);
            Native950ChannelBar.pulse(p);
        }else if(is(a,R,5)){
            int extra=has(p,"greater_ricochet")?6:2;List<NPC> found=combat.chainTargets(p,npc,extra,5);int other=0;
            for(NPC t:found)if(t!=npc){emit(p,t,hit(p,t,a,strike.base,strike.hitChance(combat,p,t),strike.prayer,secondaryCriticalChance(p,t,strike),strike.strength,75+4*perk(p,"Caroming"),85+4*perk(p,"Caroming"),rolls,strike.loadout.precise,strike.loadout.surgingStorm),strike,combat,Collections.<NPC>emptyList(),0);other++;}
            int rank=perk(p,"Caroming");for(int i=other;i<extra;i++)s.bursts.add(new Burst(p,npc,strike,1,(i<2?15:4)+4*rank,(i<2?20:6)+4*rank,Collections.<NPC>emptyList(),0));
        }else if(is(a,R,6)||is(a,M,9)){
            int[] w=window(p,a,1);emit(p,npc,hit(p,npc,a,strike.base,strike.chance,strike.prayer,secondaryCriticalChance(p,npc,strike),strike.strength,w[0],w[1],rolls,strike.loadout.precise,strike.loadout.surgingStorm),strike,combat,mirrors,mirrorScale);
            if(is(a,M,9)&&Native950RangedMagicEquipment.blastDiffusion(p))s.blastUntil=tick+10;
        }else if(is(a,R,9)||is(a,M,11)){
            int hits=is(a,R,9)?(igneous(p,R)?8:4):(igneous(p,M)?4:1);int[] w=window(p,a,0);
            if(is(a,M,11)&&hits>1)s.bursts.add(new Burst(p,npc,strike,hits-1,w[0],w[1],mirrors,mirrorScale));
            else for(int i=1;i<hits;i++)emit(p,npc,hit(p,npc,a,strike.base,strike.chance,strike.prayer,secondaryCriticalChance(p,npc,strike),strike.strength,w[0],w[1],rolls,strike.loadout.precise,strike.loadout.surgingStorm),strike,combat,mirrors,mirrorScale);
        }else if(is(a,R,8)||is(a,M,10)||is(a,M,6)){
            int radius=is(a,R,8)?2:is(a,M,10)?4:1,cap=is(a,R,8)?10:is(a,M,10)?9:4;
            List<NPC> targets=is(a,M,10)?combat.targetsAt(p,p,100,4):combat.chainTargets(p,npc,cap-1,radius);
            if(is(a,M,6)&&actual>0)dragonRiderBurn(p,npc,strike,combat,rolls);
            int areaCount=1;for(NPC t:targets)if(t!=npc){if(areaCount>=cap)break;if(is(a,M,10)&&!tsunamiTile(t.getX()-p.getX(),t.getY()-p.getY(),npc.getX()-p.getX(),npc.getY()-p.getY()))continue;
                areaCount++;int min=a.minPercent,max=a.maxPercent;if(is(a,M,6)&&s.chargedCast){min=260;max=310;}
                double prayer=strike.prayer;if(is(a,M,6))prayer*=dragonBreathMultiplier(p,t);
                emit(p,t,hit(p,t,a,strike.base,strike.hitChance(combat,p,t),prayer,secondaryCriticalChance(p,t,strike),strike.strength,min,max,rolls,strike.loadout.precise,strike.loadout.surgingStorm),strike,combat,Collections.<NPC>emptyList(),0);
                if(is(a,M,6))dragonRiderBurn(p,t,strike,combat,rolls);}
            if(is(a,M,10))s.tsunamiUntil=tick+50;
            if(is(a,M,6)&&kerapacWraps(p)){
                s.combustInstantUntil=tick+10;s.combustBoost=enhancedGloves(p,1,"enchantment_of_flames")?1.4:1.25;
                // An existing Combust accelerates on its next scheduled tick, not on Dragon Breath's cast.
                for(Timed t:s.timed)if(is(t.strike.ability,M,5)&&targets.contains(t.target)){
                    t.collapse=true;t.acceleration=s.combustBoost;
                }
            }
        }else if(is(a,R,11)){s.galeUntil=tick+10;
        }else if(is(a,R,12)){selfDamage(p,strike.base,100,135,rolls);if(s.shadowUntil>tick)s.shadowUntil+=6;
        }else if(is(a,M,165)){if(actual>0){boolean greater=has(p,"greater_sonic_wave");s.flow=greater?200:100;if(s.chargedCast)s.flow+=250;s.flowUntil=tick+15;}
        }else if(is(a,M,4)){
            List<NPC> found=combat.chainTargets(p,npc,has(p,"greater_chain")?6:2,5);for(NPC t:found)if(t!=npc){int[] w=window(p,a,0);emit(p,t,hit(p,t,a,strike.base,strike.hitChance(combat,p,t),strike.prayer,secondaryCriticalChance(p,t,strike),strike.strength,w[0],w[1],rolls,strike.loadout.precise,strike.loadout.surgingStorm),strike,combat,Collections.<NPC>emptyList(),0);}
            found.remove(npc);s.chain=found;s.chainLives.clear();for(NPC other:found)s.chainLives.put(other,new Native950TargetLife(combat,other));s.chainPrimary=npc;s.chainPrimaryLife=new Native950TargetLife(combat,npc);s.chainUntil=tick+10;s.chainScale=(has(p,"greater_chain")?.5:.3)+(perk(p,"Caroming")>0?.05+.05*perk(p,"Caroming"):0);
        }else if(is(a,M,5)){
            if(s.combustInstantUntil>tick){
                for(int i=1;i<10&&!npc.isDead();i++)emit(p,npc,strike.damage,strike,combat,mirrors,mirrorScale);
                s.combustInstantUntil=0;
            }else addTimed(p,s,npc,strike,1,10,3,tick+3,false,false,true,false,strike.damage,mirrors,mirrorScale,null);
        }else if(is(a,R,13)||is(a,M,172)){
            Set<NPC> infected=Collections.newSetFromMap(new IdentityHashMap<NPC,Boolean>());infected.add(npc);
            addTimed(p,s,npc,strike,1,5,2,tick+2,false,false,true,is(a,M,172),strike.damage,mirrors,mirrorScale,infected);
            if(is(a,R,13))for(NPC t:combat.chainTargets(p,npc,5,5))if(t!=npc){infected.add(t);emit(p,t,strike.damage,strike,combat,Collections.<NPC>emptyList(),0);addTimed(p,s,t,strike,1,5,2,tick+2,false,false,true,false,strike.damage,Collections.<NPC>emptyList(),0,infected);}
        }else if(is(a,M,216)||is(a,M,217)){s.fields.add(new Field(p,npc,strike));
        }else if(is(a,R,4)||is(a,R,7)||is(a,M,7)||is(a,M,166)||is(a,M,169)){
            int total=is(a,R,4)?1:is(a,R,7)?8:is(a,M,166)?3:is(a,M,7)&&tumeken(p)>=4?8:4;
            int interval=is(a,R,7)||is(a,M,166)||is(a,M,7)&&tumeken(p)>=4?1:2;
            int index=0;long next=is(a,R,4)?tick+3:tick+1;
            if(is(a,M,7)){Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.STUN,6);Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.BIND,6);}
            if(is(a,R,7))Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.BIND,10);
            boolean mobile=is(a,R,7)||is(a,R,4)&&Native950RangedMagicEquipment.nightmare(p);
            addTimed(p,s,npc,strike,index,total,interval,next,true,mobile,false,false,s.chargedCast?1:0,mirrors,mirrorScale,null);
        }
        publishBuffs(p,s);return true;
    }
    private static void addTimed(Player p,State s,NPC n,Strike strike,int index,int total,int interval,long next,boolean channel,boolean mobile,boolean dot,boolean corruption,double initial,List<NPC> mirrors,double mirrorScale,Set<NPC> infected){
        // A caster refreshes their own copy of a damage-over-time effect; another caster's is independent.
        if(dot)for(Timed old:new ArrayList<Timed>(s.timed))if(old.dot&&old.target==n&&old.strike.ability==strike.ability)s.timed.remove(old);
        Timed t=new Timed(p,n,strike,index,total,interval,next,channel,mobile,dot,corruption,initial,mirrors,mirrorScale,infected);s.timed.add(t);if(channel){s.channel=t;Native950ChannelBar.start(p,strike.ability,strike.visualStruct,(int)(t.channelUntil-now(p)));}
    }
    private static boolean kerapacWraps(Player p){return Native950RangedMagicEquipment.kerapac(p);}
    private static boolean dragonRider(Player p){return p.getEquipment().getAmuletId()==Native950PrayerEquipment.DRAGON_RIDER_AMULET;}
    private static double dragonBreathMultiplier(Player p,NPC target){return 1+(burning(p,target)?.25:0)+(dragonRider(p)?.10:0);}
    /** Fixed 11% AD, independent of Combust, Runic Charge and Kerapac's instant-burn effect. */
    private static void dragonRiderBurn(Player p,NPC target,Strike strike,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(!dragonRider(p)||target==null||target.isDead()||target.hasFinished()||rolls.unit()>=.10)return;
        int damage=Native950CombatUnits.engine(strike.base*.11*Native950MeleeFormulas.damagePotential(strike.hitChance(combat,p,target)),rolls.round());
        if(damage<=0)return;State s=state(p);s.riderBurns.removeIf(b->b.target==target);
        combat.abilityPassiveDotHit(p,target,damage,target==combat.engagedTarget(p),Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,"Dragon Rider amulet");
        if(!target.isDead())s.riderBurns.add(new RiderBurn(p,target,damage));
    }
    private static boolean enhancedGloves(Player p,int family,String unlock){return Native950RangedMagicEquipment.enhancedGloves(p,family,unlock);}
    private static void selfDamage(Player p,double base,int min,int max,Native950MeleeCombat.Rolls rolls){int damage=Native950CombatUnits.engine(base*(min+(max-min)*rolls.unit())/100.0,rolls.round());if(p.getNative950Combat()!=null)p.getNative950Combat().abilitySelfHit(p,damage);else p.applyHit(new Hit(p,damage,Hit.HitLook.REGULAR_DAMAGE));}
    public static void tick(Player p,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        State s=state(p);if(s==null||combat==null)return;if(p.isDead()||p.hasFinished()||p.getRealChannel()!=s.owner){reset(p);return;}long tick=now(p);if(p.hasTeleported()||p.getNextWorldTile()!=null)s.goldenUntil=0;
        Native950RangedMagicWeaponSpecials.tick(p,combat,rolls);
        Native950RangedMagicEquipment.tick(p);
        for(Iterator<RiderBurn> it=s.riderBurns.iterator();it.hasNext();){RiderBurn burn=it.next();
            if(!burn.life.matches(combat)||burn.target.isDead()||burn.target.hasFinished()||burn.target.getPlane()!=p.getPlane()){it.remove();continue;}
            if(tick<burn.next)continue;
            combat.abilityPassiveDotHit(p,burn.target,burn.damage,burn.target==combat.engagedTarget(p),Hit.HitLook.MAGIC_DAMAGE,Native950CombatStyles.MAGIC,"Dragon Rider amulet");
            if(--burn.left<=0)it.remove();else burn.next=tick+2;
        }
        for(Timed t:new ArrayList<Timed>(s.timed)){
            if(!s.timed.contains(t))continue;
            if(t.index>=t.total){if(t.channel&&tick<t.channelUntil)continue;s.timed.remove(t);if(s.channel==t){s.channel=null;Native950ChannelBar.end(p,Native950ChannelBar.COMPLETE);}continue;}
            if(!t.life.matches(combat)||t.target.isDead()||t.target.hasFinished()||t.target.getPlane()!=p.getPlane()
                ||t.channel&&(p.isStunned()||p.hasTeleported()||p.getEquipment().getWeaponId()!=t.weapon||!combat.abilityReach(p,t.target)||(t.mobile?combat.engagedTarget(p)!=null&&combat.engagedTarget(p)!=t.target:combat.engagedTarget(p)!=t.target)||!t.mobile&&!within(p,t.origin,0))){s.timed.remove(t);if(s.channel==t){s.channel=null;Native950ChannelBar.end(p,Native950ChannelBar.INTERRUPTED);}continue;}
            if(tick<t.next)continue;Ability a=t.strike.ability;int damage;Native950EclipsedSoul.takeCriticals();
            if(t.channel&&a.book==M&&t.index>0){gainBloodTithe(p);gainGlacial(p);}
            if(t.channel&&t.index==0&&delayedChannel(a)){
                // The accepted cast already rolled its first attack (and consumed one-use bonuses).
                // Publish its damage and critical callbacks only at the first scheduled impact.
                damage=t.strike.damage;s.lastHitCritical=t.strike.critical;
                if(t.strike.critical)Native950EclipsedSoul.noteCritical();
            }else if(t.dot){damage=(int)Math.round(t.initial*t.acceleration*(is(a,M,5)?1:Math.max(0,1-t.index*.2)));}
            else {int[] w=is(a,M,7)?damageWindow(M,7,t.index,false,false,t.tumekenChannel):window(p,a,t.index);double chance=t.criticalChance+Native950CombatRings.criticalChance(p,t.target)+(t.channel?Native950RangedMagicEquipment.criticalChance(p,a.style()):0);
                if(is(a,M,166))chance+=t.index*((has(p,"greater_concentrated_blast")?7:5)+(t.initial>0?10:0))/100.0;
                damage=hit(p,t.target,a,t.strike.base,t.strike.hitChance(combat,p,t.target),t.strike.prayer,chance,t.strike.strength,w[0],w[1],rolls,t.index,t.strike.loadout.precise,t.strike.loadout.surgingStorm);}
            // Chain's six-second window limits channel copying; an applied Combust keeps all ten ticks.
            List<NPC> activeMirrors=t.dot||t.mirrorUntil>tick?t.mirrors:Collections.<NPC>emptyList();
            emit(p,t.target,damage,t.strike,combat,activeMirrors,t.mirrorScale);
            if(t.channel)Native950ChannelBar.pulse(p);
            if(is(a,R,4)&&enhancedGloves(p,2,"enchantment_of_dread")&&t.target.getLastFaceEntity()!=p.getClientIndex()){
                int extra=hit(p,t.target,a,t.strike.base,t.strike.hitChance(combat,p,t.target),t.strike.prayer,secondaryCriticalChance(p,t.target,t.strike),t.strike.strength,150,180,rolls,t.strike.loadout.precise,t.strike.loadout.surgingStorm);
                emit(p,t.target,extra,t.strike,combat,Collections.<NPC>emptyList(),0);
            }
            if(t.collapse){while(++t.index<t.total&&!t.target.isDead())emit(p,t.target,damage,t.strike,combat,activeMirrors,t.mirrorScale);}
            Native950AbilityExpansion.critical(p,t.strike.loadout.style,Native950EclipsedSoul.takeCriticals());
            if(t.channel&&a.book==M)frostSurge(p,t.target,combat,rolls);
            if(is(a,R,7)&&s.galeUntil>0&&s.galeUntil>=tick)s.galeUntil++;
            if(is(a,M,169))selfDamage(p,t.strike.base,35,40,rolls);
            if(is(a,M,166)){s.concentrated=(t.index+1)*((has(p,"greater_concentrated_blast")?7:5)+(t.initial>0?10:0));s.concentratedUntil=tick+15;s.concentratedWeapon=p.getEquipment().getWeaponId();}
            if(t.corruption)for(NPC n:combat.chainTargets(p,t.target,24,2))if(t.infected.add(n)){
                emit(p,n,damage,t.strike,combat,Collections.<NPC>emptyList(),0);
                if(t.index+1<t.total)addTimed(p,s,n,t.strike,t.index+1,t.total,t.interval,tick+t.interval,false,false,true,true,t.initial,Collections.<NPC>emptyList(),0,t.infected);
            }
            t.index++;t.next=tick+t.interval;
            if(t.index>=t.total){if(!t.channel||tick>=t.channelUntil){s.timed.remove(t);if(s.channel==t){s.channel=null;Native950ChannelBar.end(p,Native950ChannelBar.COMPLETE);}}
                if(is(a,M,7)){s.might=tumeken(p)>=5?.35:.15;s.mightUntil=tick+(tumeken(p)>=5?15:6);}}
        }
        for(Iterator<Burst> it=s.bursts.iterator();it.hasNext();){Burst b=it.next();if(tick<b.next)continue;it.remove();
            if(!b.life.matches(combat)||b.target.isDead()||b.target.hasFinished()||b.target.getPlane()!=p.getPlane())continue;
            Native950EclipsedSoul.takeCriticals();for(int i=0;i<b.hits&&!b.target.isDead();i++)emit(p,b.target,hit(p,b.target,b.strike.ability,b.strike.base,b.strike.hitChance(combat,p,b.target),b.strike.prayer,secondaryCriticalChance(p,b.target,b.strike),b.strike.strength,b.min,b.max,rolls,b.strike.loadout.precise,b.strike.loadout.surgingStorm),b.strike,combat,b.mirrorUntil>tick?b.mirrors:Collections.<NPC>emptyList(),b.mirrorScale);
            Native950AbilityExpansion.critical(p,b.strike.loadout.style,Native950EclipsedSoul.takeCriticals());
        }
        for(Iterator<Field> it=s.fields.iterator();it.hasNext();){Field field=it.next();if(tick<field.next)continue;
            Native950AbilityLoadout weapon=combat.weaponLoadout(p);if(field.center.getPlane()!=p.getPlane()||weapon==null||weapon.style!=Native950CombatStyles.MAGIC){it.remove();continue;}
            for(NPC n:combat.targetsAt(p,field.center,25,2)){
                if(!p.clipedProjectile(n,false))continue;
                Strike st=field.strike;int damage=hit(p,n,st.ability,st.base,st.hitChance(combat,p,n),st.prayer,0,st.strength,35,45,rolls,st.loadout.precise,st.loadout.surgingStorm);
                Native950AbilityPresentation.impact(p,st.ability,n,st.animation);
                combat.abilityHit(p,n,damage,n==combat.engagedTarget(p),st.loadout.look(),st.loadout.style,st.ability,false,st.loadout.spell,n==st.originalPrimary);
                frostSurge(p,n,combat,rolls);}
            if(--field.left<=0)it.remove();else field.next=tick+2;
        }
        tickZone(p,s.sunshine,combat,rolls);tickZone(p,s.swiftness,combat,rolls);
        publishBuffs(p,s);
    }
    /** Server effect lifetimes drive native icon timers; unchanged deadlines produce no packets. */
    private static void publishBuffs(Player p,State s){
        Native950BuffBar.until(p,Native950BuffBar.ANIMA_CHARGED,s.runicUntil);
        boolean greater=has(p,"greater_sonic_wave");
        Native950BuffBar.until(p,Native950BuffBar.FLOW,greater?0:s.flowUntil);
        Native950BuffBar.until(p,Native950BuffBar.GREATER_FLOW,greater?s.flowUntil:0);
        Native950BuffBar.until(p,Native950BuffBar.SEARING_WINDS,s.galeUntil);
        Native950BuffBar.until(p,Native950BuffBar.SHADOW_IMBUED,s.shadowUntil);
        Native950BuffBar.until(p,Native950BuffBar.CHANNELLED_MIGHT,s.mightUntil);
        Native950BuffBar.until(p,Native950BuffBar.BLAST_INFUSED,s.blastUntil);
        Native950BuffBar.until(p,Native950BuffBar.TSUNAMI,s.tsunamiUntil);
        Native950BuffBar.until(p,Native950BuffBar.GLACIAL_EMBRACE,s.glacialUntil);
        Native950BuffBar.until(p,Native950BuffBar.BLOOD_TITHE,s.bloodUntil);
        Native950BuffBar.until(p,Native950BuffBar.FROST_SURGE_COOLDOWN,s.frostUntil);
        Native950BuffBar.magicCounts(p,glacialStacks(p),bloodTitheStacks(p));
    }
    private static void tickZone(Player p,Zone z,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        if(z==null||!z.damaging||z.style==Native950CombatStyles.RANGED||now(p)>=z.until||now(p)<z.next)return;z.next=now(p)+3;
        if(z.target==null||z.target.isDead()||z.target.hasFinished()||!within(z.target,z.tile,3))return;
        int damage=Native950CombatUnits.engine(z.base*(.10+.10*rolls.unit()),rolls.round());
        combat.abilityDotHit(p,z.target,damage,z.target==combat.engagedTarget(p),z.style==Native950CombatStyles.RANGED?Hit.HitLook.RANGE_DAMAGE:Hit.HitLook.MAGIC_DAMAGE,z.style);
    }
    /** Exposed to the NPC drop pipeline; eligible drops are converted before ground-item creation. */
    public static boolean goldenTouch(Player p){return state(p).goldenUntil>now(p);}
    static int effectTicks(Player p,String key){State s=state(p);long until="runic".equals(key)?s.runicUntil:"flow".equals(key)?s.flowUntil:"gales".equals(key)?s.galeUntil:"shadows".equals(key)?s.shadowUntil:"might".equals(key)?s.mightUntil:"tsunami".equals(key)?s.tsunamiUntil:s.goldenUntil;return (int)Math.max(0,until-now(p));}
    static int flowReduction(Player p){State s=state(p);return s.flowUntil>now(p)?s.flow:0;}
    public static double criticalDamageBonus(Player p,int style){State s=state(p);return (style==Native950CombatStyles.MAGIC&&s.mightUntil>now(p)?s.might:0)+Native950RangedMagicEquipment.criticalDamage(p,style);}
    public static void verifyPins(){
        try(java.io.InputStream in=Native950RangedMagicAbilityExpansion.class.getResourceAsStream("/native950/ability-expansion-ranged-magic-950.properties")){
            if(in==null)throw new IllegalStateException("Missing ranged/magic ability pins");Properties pins=new Properties();pins.load(in);
            java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");
            for(String key:pins.stringPropertyNames()){String[] parts=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(parts[0])].getFile(Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
                if(raw==null)throw new IllegalStateException("Missing ability definition "+key);StringBuilder hex=new StringBuilder();for(byte b:md.digest(raw))hex.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hex.toString()))throw new IllegalStateException("Changed ranged/magic ability definition "+key);
            }
        }catch(java.io.IOException|java.security.NoSuchAlgorithmException e){throw new IllegalStateException("Could not verify ranged/magic ability definitions",e);}
    }
    public static void verify(){
        verifyPins();
        Native950RangedMagicEquipment.verify();
        Native950RangedMagicWeaponSpecials.verify();
        com.rs.cache.loaders.ItemDefinitions rider=Native950CacheItems.definition(Native950PrayerEquipment.DRAGON_RIDER_AMULET);
        if(!"Dragon Rider amulet".equals(rider.getName())||rider.equipSlot!=Equipment.SLOT_AMULET||rider.isNoted())
            throw new IllegalStateException("Changed Dragon Rider amulet combat binding");
        for(Ability a:ADDED){
            if(RS3ClientScriptMap.getMap(a.book==R?6738:6740).getIntValue(a.row)!=a.struct)throw new IllegalStateException("Changed ability row "+a.name);
            GeneralRequirementMap map=GeneralRequirementMap.getMap(a.struct);
            if(!a.name.equals(map.getStringValue(2794))||value(map,2793)!=a.row||value(map,2807)!=a.level||value(map,2796)!=a.cooldown
                ||value(map,2798)!=a.cost||value(map,2800)!=a.gain||value(map,2799)!=a.kind||value(map,2915)!=a.animationEnum)
                throw new IllegalStateException("Changed ranged/magic ability "+a.name);
        }
    }
    private static int value(GeneralRequirementMap map,int key){Object v=map.getValue(key);return v instanceof Integer?(Integer)v:0;}
}
