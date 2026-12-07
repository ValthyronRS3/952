package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Animation;
import com.rs.game.Hit;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.packet.PacketRepository;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;
import static com.rs.game.player.client.Native950PlayerDefensives.Interaction.*;

/** Native Defence rows verified against enum6736 and current RS3 Wiki (26 September 2026).
 * Session state uses the same 600ms ability clock as the action bar. No legacy ability tasks run. */
public final class Native950DefensiveAbilities implements Native950PlayerDefensives {
    private static final Object KEY=new Object();
    private static final Native950DefensiveAbilities INSTANCE=new Native950DefensiveAbilities();
    private static Object verified;
    private static Ability row(int row,int struct,String name,int kind,int level,int cooldown,int cost,int gain,int anim,boolean targetless,int ticks){return new Ability(3,row,struct,name,kind,level,cooldown,cost,gain,anim,targetless,false,false,row==8?20:0,row==8?100:0,Native950AbilityBook.Effect.EXTERNAL,ticks,0,0,0,0,0,0,0,0);}
    private static final List<Ability> ROWS=Collections.unmodifiableList(Arrays.asList(
        row(2,14711,"Freedom",1,34,50,0,90,6701,true,10),
        row(3,14712,"Provoke",1,24,17,0,90,0,false,0),
        row(4,14713,"Resonance",1,48,50,0,90,0,true,10),
        row(5,14714,"Preparation",1,67,34,0,90,0,true,16),
        row(6,14715,"Bash",1,8,25,0,90,0,false,0),
        row(7,14716,"Reflect",3,37,50,150,0,0,true,16),
        row(8,14717,"Debilitate",3,55,50,150,0,6700,false,13),
        row(9,14718,"Revenge",3,15,75,150,0,6702,true,32),
        row(10,14719,"Barricade",4,81,100,1000,0,0,true,8),
        row(11,14720,"Rejuvenate",4,52,500,1000,0,6705,true,16),
        row(12,14721,"Immortality",4,29,200,1000,0,0,true,50),
        row(13,19252,"Natural Instinct",4,85,200,1000,0,0,false,34),
        row(14,25028,"Devotion",3,1,100,150,0,0,true,16),
        row(17,45045,"Divert",1,48,50,0,90,0,true,10),
        row(18,45340,"Cease",7,1,0,0,0,0,true,10)));
    static List<Ability> abilities(){return ROWS;}
    private static final class State {
        final Channel owner;final long[] cooldown=new long[19],until=new long[19];final Item[] shield=new Item[19];final int[] tier=new int[19];
        NPC debilitated;long devotionStart,lastKill=-1,revivedUntil;int devotionExtensions,revengeStacks,rejuvenateCarry;double revengePerStack;
        State(Player p){owner=p.getRealChannel();}
    }
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){p.getTemporaryAttributtes().put(KEY,new State(p));Native950PlayerDefensives.install(INSTANCE);}
    static void close(Player p){p.getTemporaryAttributtes().remove(KEY);}
    static void reset(Player p,boolean cooldowns){State s=state(p);if(s==null)return;for(Ability a:ROWS)Native950BuffBar.clear(p,a.row==9?3636:a.struct);Arrays.fill(s.until,0);Arrays.fill(s.shield,null);s.debilitated=null;s.revivedUntil=0;s.revengeStacks=0;if(cooldowns)Arrays.fill(s.cooldown,0);}
    static void tick(Player p){State s=state(p);if(s==null)return;if(!live(p,s)){reset(p,false);return;}for(int row:new int[]{4,5,7,8,9,10,11,12,17})if(s.until[row]>Native950Abilities.clock(p)&&s.tier[row]>0&&!retainsShield(p,s,row))s.until[row]=0;if(active(p,s,11))rejuvenatePulse(p,s);refreshBuffs(p,s);}
    private static void refreshBuffs(Player p,State s){for(Ability a:ROWS)if(a.effectTicks>0)Native950BuffBar.until(p,a.row==9?3636:a.struct,s.until[a.row]);Native950BuffBar.revengeStacks(p,active(p,s,9)?s.revengeStacks:0);}
    static int effectRemaining(Player p,int row){State s=state(p);return !active(p,s,row)?0:(int)(s.until[row]-Native950Abilities.clock(p));}
    static int remaining(Player p,Ability a){State s=state(p);return s==null||a==null||a.book!=3?0:(int)Math.max(0,s.cooldown[a.row]-Native950Abilities.clock(p));}
    private static boolean active(Player p,State s,int row){return live(p,s)&&s.until[row]>Native950Abilities.clock(p)&&(s.tier[row]<=0||retainsShield(p,s,row));}
    public static boolean freedomImmune(Player p){return active(p,state(p),2);}
    /** DFM cancels only an already active Resonance at its attack launch; a later activation remains valid. */
    public static void cancelResonance(Player p){State s=state(p);if(s!=null){s.until[4]=0;Native950BuffBar.clear(p,14713);}}
    public static void cancelDevotion(Player p){State s=state(p);if(s!=null){s.until[14]=0;Native950BuffBar.clear(p,25028);}}
    // BOSSES10 kerapac: Jumping Slam "knocks off your anti-stun effects" (Freedom's immunity window only).
    public static void cancelFreedom(Player p){State s=state(p);if(s!=null){s.until[2]=0;Native950BuffBar.clear(p,14711);}}
    public static boolean resonance(Player p){return active(p,state(p),4);}
    /** Encounter movement rules may query the same live, equipment-bound, source-specific reduction. */
    static boolean debilitatedBy(Player p,NPC source){State s=state(p);return source!=null&&active(p,s,8)&&s.debilitated==source;}
    static void clearEffects(Player p){reset(p,false);}
    private static boolean requiresShield(int row){return row==4||row==5||row==6||row==7||row==9||row==10||row==11||row==12||row==17;}
    private static Item physicalShield(Player p){
        for(int slot:new int[]{Equipment.SLOT_SHIELD,Equipment.SLOT_WEAPON}){
            Item i=p.getEquipment().getItems().get(slot);
            if(i==null||i.getAmount()!=1||i.getChargesData()!=null&&i.getChargesData().getChargesLeft()<=0)continue;
            ItemDefinitions d=Native950CacheItems.definition(i.getId());
            if(d==null||!d.loaded||d.certTemplateId!=-1||d.getEquipSlot()!=slot||d.getCSOpcode(3793,0)==1||d.getCSOpcode(2870,0)<=0)continue;
            if(d.isShield()||slot==Equipment.SLOT_SHIELD&&(d.getCSOpcode(2825,0)==1||d.getCSOpcode(2826,0)==1||d.getCSOpcode(2827,0)==1))return i;
        }
        return null;
    }
    static int shieldTier(Player p){Item i=physicalShield(p);if(i==null)return Native950NecromancyAbilityExpansion.boneShieldTier(p);ItemDefinitions d=Native950CacheItems.definition(i.getId());boolean defender=!d.isShield();int tier=d.getCSOpcode(4596,-1);if(tier<1)tier=Native950MeleeFormulas.tierFromArmour(Equipment.SLOT_SHIELD,d.getCSOpcode(2870,0)*(defender?2:1));return Math.max(1,defender?tier/2:tier);}
    private static boolean retainsShield(Player p,State s,int row){return s.shield[row]==null?Native950NecromancyAbilityExpansion.boneShieldTier(p)>0:physicalShield(p)==s.shield[row];}
    private static boolean devotionUnlocked(Player p){if(Native950AbilityUnlocks.has(p,"devotion"))return true;Native950QuestCatalog.Quest q=Native950QuestCatalog.get(187);if(q==null)return false;int complete=0;for(int[] v:q.varps)complete=Math.max(complete,v[2]);for(int[] v:q.varbits)complete=Math.max(complete,v[2]);return complete>0&&Native950QuestProgress.stage(p,187)>=complete;}
    static void cast(Player p,Ability a,int face,int component,int slot,BooleanSupplier mounted){
        State s=state(p);if(a==null||a.book!=3||a.row==1||!live(p,s)||!mounted.getAsBoolean())return;
        String refusal=refusal(p,s,a);if(refusal!=null){p.sendMessage(refusal);return;}
        if(!p.getControlerManager().processButtonClick(face,component,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET))return;
        if(state(p)!=s||!live(p,s)||!mounted.getAsBoolean()||refusal(p,s,a)!=null)return;
        Native950MeleeCombat c=p.getNative950Combat();NPC target=c==null?null:c.engagedTarget(p);boolean global=Native950Abilities.globalBlocked(p);
        Native950MeleeCombat.Loadout strikeGear=null;Native950AbilityLoadout strikeLoadout=null;int sequence=animation(p,a);
        if(a.row==6||a.row==8){
            // Defence abilities36953004: damaging rows require the main hand's ammunition/runes.
            // Snapshot before payment: the last thrown weapon may leave the equipment slot.
            try{strikeGear=c.loadouts.get(p);}catch(IllegalArgumentException unavailable){p.sendMessage(unavailable.getMessage());return;}
            Native950NpcCombatProfile profile=target.getNative950CombatProfile();if(profile==null)return;
            strikeLoadout=Native950AbilityLoadout.of(p,strikeGear,profile,Native950CombatPrayer.npcDefenceLevel(target,profile.defenceLevel));
            if(strikeLoadout==null)return;strikeLoadout=strikeLoadout.against(target);
            String cost=strikeGear.costRefusal(p);if(cost!=null){p.sendMessage(cost);return;}
            if(!payStrike(p,c,target,strikeGear)){p.sendMessage("You cannot supply the ammunition or runes for that attack.");return;}
        }
        if(a.row==3){String denied=c.provoke(p,target);if(denied!=null){p.sendMessage(denied);return;}}
        if(a.row==3)Native950InventionCombatPerks.taunting(p,c,target); // BIG8P2 invention: Taunting
        int tier=requiresShield(a.row)||a.row==8?shieldTier(p):0;Item physical=physicalShield(p);
        if(requiresShield(a.row)&&physical==null&&!Native950NecromancyAbilityExpansion.payBoneShield(p)){p.sendMessage("You need the necromancy runes for Bone Shield.");return;}
        Native950Onslaught.cancel(p);
        // Status36201918 removes Ingenuity upon the next accepted ability, including harmless
        // Defence activations. A refused cast or failed ammunition/rune payment retains it.
        boolean ingenuity=Native950Ingenuity.consume(p);
        double strikeChance=strikeLoadout==null?0:ingenuity?1:strikeLoadout.chance;
        long now=Native950Abilities.clock(p);s.cooldown[a.row]=now+a.cooldown;s.tier[a.row]=tier;s.shield[a.row]=physical;
        if(a.row!=18)Native950AchievementCombat.defensive(p);
        if(a.row!=3&&a.row!=18)Native950Abilities.startGlobal(p);
        Native950Abilities.combatMark(p);
        if(a.kind==1){if(a.row!=3||!global)Native950Abilities.gainAbilityAdrenaline(p,a);}
        else if(a.kind!=7&&!freeStallingThreshold(p,c,a))Native950Abilities.setAdrenaline(p,Native950Abilities.adrenaline(p)-Native950AdrenalineCost.cost(p,a,Native950InventionCombatPerks.cost(p,a,a.cost)));
        if(a.kind==Native950AbilityBook.ULTIMATE){Native950WeaponSpecials.afterAbility(p,a);Native950ArchaeologyRelicEffects.afterAbility(p,a);Native950LeagueRelics.bootOnXp(p,com.rs.game.player.Skills.ATTACK);}
        s.until[a.row]=now+a.effectTicks;
        switch(a.row){
            case 2:Native950BossStatus.freedom(p);Native950BossDamage.freedom(p);p.unFreeze();if(!Native950BossStatus.timeStopped(p))p.setStunDelay(0);break;
            case 5:break;
            case 7:if(Native950NecromancyAbilityExpansion.lesserBoneShield(p))Native950AchievementEvents.mark(p,3393,0);break;
            case 6:{double armour=Native950CacheItems.definition(physical.getId()).getCSOpcode(2870,0)/10.0;defensiveStrike(p,c,target,a,strikeLoadout,strikeLoadout.base+armour+p.getSkills().getLevel(Skills.DEFENCE),strikeChance,sequence);break;}
            case 9:s.revengeStacks=0;s.revengePerStack=Native950CacheItems.definition(physical.getId()).isShield()?.05:.025;break;
            case 11:s.rejuvenateCarry=0;rejuvenatePulse(p,s);Native950EnhancedExcalibur.sharedCooldown(p);break;
            case 18:c.cease(p);break;
            case 8:{boolean lands=Native950Fortitude.defensiveHitChance(p,strikeChance)>=.01;s.debilitated=lands?target:null;s.until[8]=lands?now+(tier<10?13:14+tier/10):0;defensiveStrike(p,c,target,a,strikeLoadout,strikeLoadout.base,strikeChance,sequence);break;}
            case 10:s.until[10]=now+8+Math.min(90,tier)/10;break;
            case 14:s.devotionStart=now;s.devotionExtensions=0;s.lastKill=-1;break;
        }
        Native950InventionCombatPerks.defensive(p,a.row,now,s.cooldown,s.until); // BIG8 invention: Preparation/Turtling/Brief Respite/Bulwark
        if(a.row==11)Native950UtilityAbilities.sharedHealingCooldown(p,(int)Math.max(0,s.cooldown[11]-now));
        if(a.row==4||a.row==17){s.cooldown[4]=s.cooldown[17]=now+a.cooldown;s.until[a.row==4?17:4]=0;}
        Native950ActionBar.started(p,a,a.struct,(int)Math.max(0,s.cooldown[a.row]-now));refreshBuffs(p,s);if(sequence>=0)p.setNextAnimation(new Animation(sequence));Native950AbilityPresentation.cast(p,a,a.targetless?null:target,sequence);Native950ActionBar.cooldownChanged(p);p.sendMessage(a.name+" activated.");
    }
    static boolean payStrike(Player p,Native950MeleeCombat c,NPC target,Native950MeleeCombat.Loadout gear){
        if(gear.ranged!=null)return gear.ranged.fire(p,Native950MeleeCombat.groundTile(target),gear.ranged.main,c.rolls.unit());
        return gear.profile==null||(gear.profile.style==Native950CombatStyles.MAGIC?Native950CombatRuneCost.pay(p,Native950Magic.selected(p),c.rolls):gear.profile.consume(p));
    }
    /** Adrenaline37034233: these three thresholds stall without paying15% after losing a target.
     * Admission still requires50% (or the normal Limitless minimum). Cease retains its selection. */
    private static boolean freeStallingThreshold(Player p,Native950MeleeCombat c,Ability a){
        if(a.row!=7&&a.row!=9&&a.row!=14)return false;
        NPC selected=c==null?null:c.selectedTarget(p);
        return selected==null||selected.isDead()||selected.hasFinished();
    }
    /** Enhanced Excalibur shares Rejuvenate's cooldown, with Brief Respite affecting only the ability. */
    static void excaliburCooldown(Player p){
        State s=state(p);if(!live(p,s))return;Ability a=Native950AbilityBook.byName("Rejuvenate");
        int rank=Native950InventionPerks.rank(p,Native950InventionPerks.BRIEF_RESPITE);
        int ticks=(int)Math.floor(a.cooldown*(1-.05*rank));s.cooldown[11]=Native950Abilities.clock(p)+ticks;
        Native950ActionBar.started(p,a,a.struct,ticks);Native950UtilityAbilities.sharedHealingCooldown(p,ticks);
    }
    static void healingCooldown(Player p,int ticks){State s=state(p);if(!live(p,s))return;Ability a=Native950AbilityBook.byName("Rejuvenate");s.cooldown[11]=Native950Abilities.clock(p)+ticks;Native950ActionBar.started(p,a,a.struct,ticks);Native950ActionBar.cooldownChanged(p);}
    /** Bash and Debilitate are direct ability hits: Wiki Critical strike revision37176459 applies. */
    private static void defensiveStrike(Player p,Native950MeleeCombat c,NPC target,Ability a,Native950AbilityLoadout l,double base,double chance,int sequence) {
        Native950EclipsedSoul.takeCriticals();
        double criticalBonus=Native950Hexes.criticalDamageBonus(target,l.style)+Native950RangedMagicAbilityExpansion.criticalDamageBonus(p,l.style)+Native950CombatRings.criticalDamage(p,target);
        // These attacks use their main-hand damage class: Berserk37076070 and the two zone
        // ultimates boost that damage even though their catalogue book is Defence.
        // Revenge and target modifiers remain in the shared abilityHit owner below.
        double multiplier=l.prayer*Native950MeleeAbilityExpansion.basicMultiplier(p,l.style)*Native950RangedMagicAbilityExpansion.basicMultiplier(p,l.style,target);
        if(l.style==Native950CombatStyles.MELEE&&Native950OffensiveAbilities.berserk(p)>0)multiplier*=1.75;
        int damage=Native950OffensiveAbilities.hit(base,Native950Fortitude.defensiveHitChance(p,chance),c.rolls.unit(),c.rolls.unit(),Native950OffensiveAbilities.basicCritChance(p,l.style,target),l.critLevel,20,100,1,multiplier,c.rolls.round(),criticalBonus,l.precise);
        if(a.row==8)damage=Native950InventionCombatPerks.debilitateDamage(p,damage);
        int criticals=Native950EclipsedSoul.takeCriticals();
        int actual=c.abilityHit(p,target,damage,true,l.look(),l.style,a,criticals>0);
        Native950AbilityPresentation.impact(p,a,target,sequence);
        if(actual>0)Native950AbilityExpansion.critical(p,l.style,criticals);
    }
    private static String refusal(Player p,State s,Ability a){
        if(Native950ActionBar.classic(p))return "Abilities are unavailable in Classic combat mode.";
        String tower=Native950BDominionTower.ultimateRefusal(p,a);if(tower!=null)return tower;
        String lock=Native950BossPlayer.abilityRefusal(p,Native950BossPlayer.AbilityClass.DEFENSIVE);if(lock!=null)return lock;
        if(p.isLocked()||p.closeInterfaceLocked||p.isNative950ForceMovementActive()||p.getNextWorldTile()!=null||p.isStunned()&&a.row!=2)return Native950Abilities.blockedReason(p);
        if(p.getSkills().getLevel(Skills.DEFENCE)<a.level||p.getSkills().getLevelForXp(Skills.DEFENCE)<a.level)return "You need level "+a.level+" Defence to use "+a.name+".";
        if(remaining(p,a)>0||a.row!=3&&a.row!=18&&Native950Abilities.globalBlocked(p))return a.name+" is still recharging.";
        if(a.row==14&&!devotionUnlocked(p))return "Complete One Piercing Note to unlock Devotion.";
        if((a.row==6||a.row==9)&&physicalShield(p)==null)return "You need a physical shield or defender to use "+a.name+".";
        if(a.row==17&&!Native950AbilityUnlocks.has(p,"divert"))return "Read a Divert ability codex to unlock Divert.";
        if(a.row==13&&!questUnlocked(p,"natural_instinct",197))return "Complete The World Wakes to unlock Natural Instinct.";
        if(requiresShield(a.row)&&shieldTier(p)<=0)return "You need a shield or an active Bone Shield to use "+a.name+".";
        String energy=Native950UtilityAbilities.adrenalineRefusal(p,a);if(energy!=null)return energy;
        Native950MeleeCombat c=p.getNative950Combat();NPC n=c==null?null:c.engagedTarget(p);
        if(!a.targetless&&(n==null||n.isDead()||!c.available(p,n)||!p.getControlerManager().canHit(n)))return "Select a living combat target first.";
        if(a.row==3&&!n.isNative950CombatEngaged())return "That creature is not in combat.";
        if((a.row==6||a.row==8)&&(c.abilityLoadout(p,n)==null||!c.abilityReach(p,n)))return "Move into attack range to use "+a.name+".";
        if(a.row==6||a.row==8){try{return c.loadouts.get(p).costRefusal(p);}catch(IllegalArgumentException unavailable){return unavailable.getMessage();}}
        return null;
    }
    private static int animation(Player p,Ability a){if(a.animationEnum==0){Object direct=GeneralRequirementMap.getMap(a.struct).getValue(2914);return direct instanceof Integer&&Native950CombatStyles.sequence((Integer)direct)?(Integer)direct:-1;}Item i=p.getEquipment().getItems().get(Equipment.SLOT_WEAPON);int key=i==null?14932:Native950CacheItems.definition(i.getId()).getCSOpcode(686,-1);int id=RS3ClientScriptMap.getMap(a.animationEnum).getIntValue(key);return id>0&&Native950CombatStyles.sequence(id)?id:-1;}
    static void killed(Player p){State s=state(p);if(!active(p,s,14))return;long now=Native950Abilities.clock(p);if(s.lastKill==now||s.devotionExtensions>=2)return;s.lastKill=now;s.devotionExtensions++;s.until[14]=Math.min(s.devotionStart+32,s.until[14]+8);refreshBuffs(p,s);}
    /** Only this player's selected Debilitate target is reduced. Empty interaction lists use normal rules. */
    @Override public double incoming(Player p,Native950BossAttack a,double lp){return incoming(p,null,a,lp,lp);}
    @Override public double incoming(Player p,NPC source,Native950BossAttack a,double lp,double prayerOnly){
        return incoming(p,source,a,lp,prayerOnly,true);
    }
    private double incoming(Player p,NPC source,Native950BossAttack a,double lp,double prayerOnly,boolean disruptionEligible){
        State s=state(p);if(!live(p,s))return lp;boolean hard=a.type()==Native950BossAttack.Type.TYPELESS&&a.hardness()==Native950BossAttack.Hardness.HARD;
        received(p,hard);boolean explicit=!a.interactions().isEmpty();
        if(s.revivedUntil>Native950Abilities.clock(p)&&!a.bypasses(Native950BossAttack.Bypass.IMMORTALITY))return 0;
        if(active(p,s,10)&&(!explicit||a.interactions().contains(BARRICADE)))return 0;
        if(hard)return lp;
        if(disruptionEligible&&Native950LunarCombat.consumeShield(p,prayerOnly))return 0;
        // Resonance37172149 preserves prayer reductions in its pre-armour basis. Applying that
        // clause to Fortitude's3% is an inference; actual damage receives Fortitude in the caller.
        if(Native950Fortitude.active(p))prayerOnly*=.97;
        double ability=1;
        if(active(p,s,8)&&s.debilitated==source&&(!explicit||a.interactions().contains(DEBILITATE)))ability*=.5;
        if(active(p,s,12))ability*=.75;
        boolean reflect=active(p,s,7)&&(!explicit||a.interactions().contains(REFLECT));
        if(reflect){ability*=.5;reflect(p,source,prayerOnly*ability);}
        int style=a.type()==Native950BossAttack.Type.MELEE?0:a.type()==Native950BossAttack.Type.RANGED?1:a.type()==Native950BossAttack.Type.MAGIC?2:a.type()==Native950BossAttack.Type.NECROMANCY?3:-1;
        if(active(p,s,14)&&style>=0&&a.prayer()>0&&a.prayerModifiers()&&a.dragonfireTier()==null&&(!explicit||a.interactions().contains(DEVOTION))&&Native950CombatPrayer.protecting(p,style))return Math.min(lp,1);
        if((active(p,s,4)||active(p,s,17))&&lp>0&&!a.interactions().contains(RESONANCE_NONE)){
            boolean heal=a.interactions().contains(RESONANCE_HEAL)||a.type()!=Native950BossAttack.Type.TYPELESS&&!a.interactions().contains(RESONANCE_BLOCK);
            if(active(p,s,17)){s.until[17]=0;Native950BuffBar.clear(p,45045);if(heal)Native950Abilities.gainAdrenaline(p,divertGain(prayerOnly*ability,s.tier[17]));return 1;}
            // Resonance37172149: inherent1LP consumes without healing; Devotion returns above first.
            s.until[4]=0;Native950BuffBar.clear(p,14713);if(heal&&prayerOnly>1){double amount=prayerOnly*ability*(.5+.005*s.tier[4]);int units=Native950CombatUnits.engine(amount,p.getNative950Combat()==null?0.5:p.getNative950Combat().rolls.round());units=Native950Abilities.incoming(p,units);com.rs.game.item.Item shield=p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_SHIELD);int before=p.getHitpoints();heal(p,units);Native950AchievementLaboratoryMinis.resonated(p,source,shield,p.getHitpoints()-before);}return 1;
        }
        return Native950InventionCombatPerks.incoming(p,style,a.prayer()>0&&a.dragonfireTier()==null,lp*ability); // BIG8 invention: Absorbative/Lucky/Devoted/Crystal Shield
    }
    static boolean questUnlocked(Player p,String key,int id){if(Native950AbilityUnlocks.has(p,key))return true;Native950QuestCatalog.Quest q=Native950QuestCatalog.get(id);if(q==null)return false;int complete=0;for(int[] v:q.varps)complete=Math.max(complete,v[2]);for(int[] v:q.varbits)complete=Math.max(complete,v[2]);return complete>0&&Native950QuestProgress.stage(p,id)>=complete;}
    static int divertGain(double damage,int tier){int divisor=Math.max(100,200-Math.max(0,tier)),gain=0;int[] rates={8,6,4,1};for(int rate:rates){double band=Math.min(3000,Math.max(0,damage));gain+=(int)(band/divisor)*rate;damage-=3000;}return Math.min(500,gain);}
    static int adrenalineGain(Player p,int amount){return active(p,state(p),13)?amount*2:amount;}
    static boolean ceasing(Player p){return active(p,state(p),18);}
    static void resumeCombat(Player p){State s=state(p);if(s!=null){s.until[18]=0;Native950BuffBar.clear(p,45340);}}
    static double revengeMultiplier(Player p){State s=state(p);return active(p,s,9)?1+s.revengeStacks*s.revengePerStack:1;}
    static void received(Player p,boolean hardTypeless){State s=state(p);if(hardTypeless||!live(p,s))return;if(active(p,s,9))s.revengeStacks=Math.min(10,s.revengeStacks+1);if(active(p,s,5)){long now=Native950Abilities.clock(p);s.cooldown[4]=Math.max(now,s.cooldown[4]-5);s.cooldown[17]=Math.max(now,s.cooldown[17]-5);Native950ActionBar.cooldownChanged(p);}}
    static void heal(Player p,int units){if(units<=0||Native950BSolak.withering(p))return;int before=p.getHitpoints();p.heal(units,0,0,false);int actual=p.getHitpoints()-before;if(actual>0){Hit h=new Hit(p,actual,Hit.HitLook.HEALED_DAMAGE);Native950BossHitDisplay.mark(h,Native950BossHitDisplay.Kind.HEAL);p.getNextHits().add(h);p.addHitBars();p.refreshHitPoints();}}
    /** Brief Respite36604022 floors each pulse in modern LP; retain only the engine's sub10LP remainder. */
    private static void rejuvenatePulse(Player p,State s){int rank=Native950InventionPerks.rank(p,Native950InventionPerks.BRIEF_RESPITE);int pulse=(int)Math.floor(p.getMaxHitpoints()*10.0*Math.max(0,40-rank)/1600.0);int total=s.rejuvenateCarry+pulse;s.rejuvenateCarry=total%10;heal(p,total/10);restoreCombatStats(p);}
    private static void restoreCombatStats(Player p){for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC,28})if(p.getSkills().getLevel(skill)<p.getSkills().getLevelForXp(skill))p.getSkills().set(skill,p.getSkills().getLevelForXp(skill));}
    private static void reflect(Player p,NPC source,double lp){if(source==null||source.isDead()||lp<=0)return;Native950MeleeCombat c=p.getNative950Combat();if(c==null)return;Native950BossFight f=c.fight(source);if(f!=null){if(!f.defences().deflectImmune())Native950BossCombat.reflected(f,p,lp);}else c.reflectDefensive(p,source,lp);}
    static int ordinary(Player p,NPC source,int damage,int style,boolean prayer){return ordinary(p,source,damage,style,prayer,true);}
    static int ordinary(Player p,NPC source,int damage,int style,boolean prayer,boolean disruptionEligible){if(damage<=0){received(p,false);return damage;}Native950BossAttack.Type type=style==0?Native950BossAttack.Type.MELEE:style==1?Native950BossAttack.Type.RANGED:style==2?Native950BossAttack.Type.MAGIC:style==3?Native950BossAttack.Type.NECROMANCY:Native950BossAttack.Type.TYPELESS;Native950BossAttack.Builder b=Native950BossAttack.of(type).name("ordinary NPC attack").lifePoints((l,r)->damage*10.0).accuracy(Native950BossAttack.Accuracy.ALWAYS);if(type==Native950BossAttack.Type.TYPELESS)b.hardness(Native950BossAttack.Hardness.SOFT);else b.prayer(prayer?.5:0);double prayerOnly=damage*10.0;double lp=INSTANCE.incoming(p,source,b.build(),prayerOnly*Native950TankArmour.primaryMultiplier(p,style),prayerOnly,disruptionEligible);return Native950CombatUnits.engine(lp,p.getNative950Combat().rolls.round());}
    static boolean revive(Player p){State s=state(p);if(s==null||s.until[12]<=Native950Abilities.clock(p)||!retainsShield(p,s,12)||p.hasFinished()||s.owner!=p.getRealChannel())return false;long now=Native950Abilities.clock(p);reset(p,false);p.setHitpoints(Math.max(1,p.getMaxHitpoints()*4/10));s.revivedUntil=now+3;Native950BossStatus.freedom(p);Native950BossDamage.freedom(p);Native950BossStatus.bind(p,3);p.addHitBars();p.refreshHitPoints();p.sendMessage("In a heroic stand you get a second wind!");return true;}
    public static synchronized void verify(){if(verified!=null&&verified==Cache.STORE)return;if(!Cache.isFlatReadOnly())throw new IllegalStateException("Defence abilities require paired950 cache");Properties pins=new Properties();try(InputStream in=Native950DefensiveAbilities.class.getResourceAsStream("/native950/defensive-abilities-950.properties")){if(in==null)throw new IllegalStateException("Missing defence pins");pins.load(in);for(String key:pins.stringPropertyNames()){String[] k=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(k[0])].getFile(Integer.parseInt(k[1]),Integer.parseInt(k[2]));StringBuilder h=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))h.append(String.format("%02x",b&255));if(!pins.getProperty(key).equals(h.toString()))throw new IllegalStateException("Changed defence asset "+key);}}catch(Exception e){throw new IllegalStateException("Defence verification failed",e);}for(Ability a:ROWS){GeneralRequirementMap m=GeneralRequirementMap.getMap(a.struct);if(RS3ClientScriptMap.getMap(6736).getIntValue(a.row)!=a.struct||m.getIntValue(2793)!=a.row||!a.name.equals(m.getStringValue(2794))||m.getIntValue(2807)!=a.level||m.getIntValue(2796)!=a.cooldown||m.getIntValue(2799)!=a.kind||number(m,2798)!=a.cost||number(m,2800)!=a.gain)throw new IllegalStateException("Changed defence row "+a.name);}verified=Cache.STORE;}
    private static int number(GeneralRequirementMap m,int key){Object n=m.getValue(key);return n instanceof Integer?(Integer)n:0;}
}
