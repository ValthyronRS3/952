package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Animation;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Session owner of adrenaline, the shared activation gate and Anticipation (the first native
 * defensive ability). Anticipation's numbers come from the {@link Native950AbilityBook} row
 * (struct 14710: 9% adrenaline, 41-tick cooldown; the authored description's 10.2 s = 17 ticks of
 * 10% reduction and stun immunity; the distinct 3740 duration field is documented in
 * protocol-analysis/abilities-950-evidence.json). Adrenaline drains 5% every two ticks once the
 * player has been out of combat for 10.2 s (Adrenaline wiki page); logout drops the owner.
 * Offensive abilities queue through Native950OffensiveAbilities, the action bar through
 * Native950ActionBar, which publishes the current cache's native cooldown overlays. */
public final class Native950Abilities {
    public static final int POWERS=1880,BOOK=1449,GRID=1,ROOT=1477,HOST=269;
    static final Ability ANTICIPATION_ABILITY=Native950AbilityBook.byRow(Native950AbilityBook.DEFENCE,1);
    static final int ANTICIPATION=ANTICIPATION_ABILITY.row,COOLDOWN_TICKS=ANTICIPATION_ABILITY.cooldown,
            EFFECT_TICKS=ANTICIPATION_ABILITY.effectTicks,GAIN=ANTICIPATION_ABILITY.gain,MAX=Native950AbilityBook.MAX;
    private static final Object KEY=new Object();
    private static Object verifiedStore;
    private Native950Abilities() { }
    private static final class State {
        final Channel owner;long tick,cooldownUntil,effectUntil,globalUntil,lastCombat,basicAttackUntil;int adrenaline,sent=-1,basicAttacks,classicRecharge;boolean powers;
        State(Player p){owner=p.getRealChannel();}
    }
    private static State state(Player p){if(p==null)return null;Object s=p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    public static void attach(Player p){if(p!=null&&p.isNative950()){Native950EkZekKil.reset(p);Native950AnimateDead.reset(p);p.getTemporaryAttributtes().put(KEY,new State(p));Native950DefensiveAbilities.attach(p);Native950UtilityAbilities.attach(p);Native950OffensiveAbilities.attach(p);Native950ActionBar.attach(p);Native950BuffBar.attach(p);Native950ChannelBar.attach(p);Native950TargetHud.attach(p);Native950CombatRings.reset(p);Native950SmithingSpikes.reset(p);Native950AbyssalParasite.reset(p);Native950HavocArmour.attach(p);}}
    public static void close(Player p){if(p!=null){Native950EkZekKil.reset(p);Native950AnimateDead.reset(p);Native950UndeadArmy.close(p);Native950ChannelBar.close(p);Native950TargetHud.close(p);Native950CombatRings.reset(p);Native950SmithingSpikes.reset(p);Native950AbyssalParasite.reset(p);Native950HavocArmour.close(p);p.getTemporaryAttributtes().remove(KEY);Native950DefensiveAbilities.close(p);Native950UtilityAbilities.close(p);Native950OffensiveAbilities.close(p);Native950ActionBar.close(p);Native950BuffBar.close(p);}}
    public static void bootstrap(Player p){
        State s=state(p);if(s==null)return;verify();
        s.owner.write(Native950Packets.openSub(ROOT,HOST,BOOK,true));
        p.getInterfaceManager().registerNativeOpen(BOOK,ROOT,HOST);
        // Replay the docked panel's own onLoad hook (1449:6 carries [8422, 1449:7, 1449:8, 1449:11, 12]),
        // the same way the large Powers window is loaded in opened(): a panel the client never built
        // draws no ability rows at all.
        s.owner.write(Native950Packets.runClientScript(Native950ActionBarEvents.SIDEBAR_LOADER,
                Native950ActionBarEvents.SIDEBAR_LOAD_ARGS[0],Native950ActionBarEvents.SIDEBAR_LOAD_ARGS[1],
                Native950ActionBarEvents.SIDEBAR_LOAD_ARGS[2],Native950ActionBarEvents.SIDEBAR_LOAD_ARGS[3]));
        s.owner.write(Native950Packets.interfaceEvents(BOOK,GRID,0,Native950PowersRows.LAST_ROW,Native950ActionBarEvents.POWERS_ROW_CLEARED));
        for(Ability a:Native950AbilityBook.all())if(a.book==3)s.owner.write(Native950Packets.interfaceEvents(BOOK,GRID,a.row,a.row,Native950ActionBarEvents.POWERS_ROW_EVENTS));
        refresh(p);Native950UndeadArmy.publish(p);Native950ActionBar.bootstrap(p);Native950BuffBar.bootstrap(p);Native950LunarCombat.refresh(p);Native950ChannelBar.bootstrap(p);Native950TargetHud.bootstrap(p);
    }
    static boolean powersOpen(Player p){State s=state(p);return live(p,s)&&s.powers&&p.getInterfaceManager().getInterfaceParentId(POWERS)==((1448<<16)|3);}
    static boolean bookMounted(Player p){State s=state(p);return live(p,s)&&p.getInterfaceManager().getInterfaceParentId(BOOK)==((ROOT<<16)|HOST);}
    public static void opened(Player p,int menu,int page){
        Native950OffensiveAbilities.opened(p,menu,page);
        State s=state(p);if(s==null||menu!=2||page!=5)return;verify();s.powers=true;
        // This page also supports Constitution, whose child1 means Regenerate. Keep the authored
        // Defence selection and hide its local category switch until that separate book is routed.
        p.getVarsManager().setVarBit(36453,0);
        s.owner.write(Native950Packets.varbitSmall(36453,0));
        s.owner.write(Native950Packets.runClientScript(8422,(POWERS<<16)|7,(POWERS<<16)|8,(POWERS<<16)|11,5));
        s.owner.write(Native950Packets.hideInterface(POWERS,7,true));
        s.owner.write(Native950Packets.interfaceEvents(POWERS,GRID,0,Native950PowersRows.LAST_ROW,Native950ActionBarEvents.POWERS_ROW_CLEARED));
        for(Ability a:Native950AbilityBook.all())if(a.book==3)s.owner.write(Native950Packets.interfaceEvents(POWERS,GRID,a.row,a.row,Native950ActionBarEvents.POWERS_ROW_EVENTS));
    }
    public static void closed(Player p,int menu,int page){
        Native950OffensiveAbilities.closed(p,menu,page);
        State s=state(p);if(s==null||menu!=2||page!=5)return;s.powers=false;
        s.owner.write(Native950Packets.interfaceEvents(POWERS,GRID,0,Native950PowersRows.LAST_ROW,Native950ActionBarEvents.POWERS_ROW_CLEARED));
    }
    /** Called once per native world tick before combat; tests advance the same clock. */
    public static void tick(Player p){
        State s=state(p);if(s==null)return;
        if(!live(p,s)){reset(p);return;}
        s.tick++;Native950LunarCombat.refresh(p);Native950AnimateDead.tick(p);Native950ChannelBar.tick(p);Native950AdrenalineCost.tick(p);Native950CombatRings.tick(p);if(inCombat(p))s.lastCombat=s.tick;
        if(Native950ActionBar.classic(p)){
            // Current Classic Modes37173233: the same meter becomes special energy,
            // regenerating10% every30s; combat and out-of-combat drain never consume it.
            if(++s.classicRecharge>=50){s.classicRecharge=0;s.adrenaline=Math.min(MAX,s.adrenaline+100);}
        }else{
            s.classicRecharge=0;
            boolean persistent=Native950ArchaeologyRelicEffects.on(p,Native950ArchaeologyRelicEffects.PERSISTENT_RAGE);
            s.adrenaline=Native950ArchaeologyRelicEffects.persistentRage(p,s.adrenaline,s.tick-s.lastCombat);
            int regenerated=Native950CombatGameplaySettings.regenerate(p,s.adrenaline);
            if(regenerated>=0)s.adrenaline=regenerated;
            else if(!persistent&&!Native950PuzzleBox.preventsDrain(p))s.adrenaline=Native950AbilityBook.drained(s.adrenaline,s.tick-s.lastCombat);
        }
        // Anticipation's own buff-bar entry comes off the moment its 17-tick effect lapses.
        if(s.effectUntil>0&&s.tick>=s.effectUntil){s.effectUntil=0;Native950BuffBar.clear(p,ANTICIPATION_ABILITY.buff);}
        Native950HavocArmour.tick(p);Native950DefensiveAbilities.tick(p);Native950UtilityAbilities.tick(p);Native950OffensiveAbilities.tick(p);refresh(p);Native950ActionBar.tick(p);
    }
    /** Combat stance: an engaged native encounter; hits dealt or taken and ability activations mark it too. */
    private static boolean inCombat(Player p){
        Native950MeleeCombat combat=p.getNative950Combat();
        return combat!=null&&combat.engagedTarget(p)!=null;
    }
    static void combatMark(Player p){State s=state(p);if(s!=null)s.lastCombat=s.tick;}
    /** Ticks since the last combat event, for tests and the report. */
    static long idleTicks(Player p){State s=state(p);return s==null?0:s.tick-s.lastCombat;}
    /** r6 vitals: wiki "Combat" - "Combat lasts until 10.2 seconds have passed since one participant is
     *  killed or fled, and no further combat actions are performed". The same stance clock as the drain;
     *  a session that has had no combat event since login is not in combat. */
    public static boolean inCombatStance(Player p){State s=state(p);if(s==null)return false;
        return inCombat(p)||(s.lastCombat>0&&s.tick-s.lastCombat<=Native950AbilityBook.STANCE_TICKS);}
    /** Death/reset cancels both immunity and energy; logout drops the whole owner. */
    public static void reset(Player p){Native950EkZekKil.reset(p);Native950AnimateDead.reset(p);State s=state(p);if(s==null)return;Native950ChannelBar.reset(p);Native950TargetHud.reset(p);Native950HavocArmour.reset(p);Native950AbyssalParasite.reset(p);s.effectUntil=s.cooldownUntil=s.globalUntil=s.basicAttackUntil=0;s.adrenaline=0;Native950DefensiveAbilities.reset(p,true);Native950UtilityAbilities.reset(p,true);Native950OffensiveAbilities.reset(p,true);refresh(p);}
    /** Encounter resets remove active defensive effects without altering adrenaline or recharge. */
    // BOSSES10 kerapac: Jumping Slam removes Anticipation and Freedom only (Transcript:Nodon Front "knocks off your anti-stun effects").
    static void cancelAntiStun(Player p){State s=state(p);if(s!=null){s.effectUntil=0;Native950BuffBar.clear(p,ANTICIPATION_ABILITY.buff);}Native950DefensiveAbilities.cancelFreedom(p);}
    static void clearDefensiveEffects(Player p){State s=state(p);if(s!=null){s.effectUntil=0;Native950BuffBar.clear(p,ANTICIPATION_ABILITY.buff);}Native950DefensiveAbilities.clearEffects(p);}
    /** A life sign removes active effects/energy without resetting ability recharge. */
    public static void resurrect(Player p){Native950AnimateDead.reset(p);State s=state(p);if(s==null)return;Native950ChannelBar.reset(p);Native950TargetHud.reset(p);Native950HavocArmour.reset(p);Native950AbyssalParasite.reset(p);s.effectUntil=0;s.adrenaline=0;Native950DefensiveAbilities.reset(p,false);Native950UtilityAbilities.reset(p,false);Native950OffensiveAbilities.reset(p,false);refresh(p);}
    public static int adrenaline(Player p){State s=state(p);return s==null?0:s.adrenaline;}
    /**
     * One basic attack cast - i.e. the combat loop's ordinary swing, which is what the 2026 Combat
     * Style Modernisation turned auto-attacks into. RS3 wiki, <i>Basic attacks</i>: "Like all other
     * basic abilities, they generate 9% adrenaline per cast", on "a fixed 1.8 second global
     * cooldown"; <i>Adrenaline</i> -&gt; Gaining: "Basic abilities, including basic attacks: +9%".
     * 9% is {@link Native950AdrenalineMeter#BASIC_ATTACK_GAIN} units of this cache's 0..1000 meter -
     * the same 2800 value every ordinary basic row of this cache carries.
     *
     * <p>The 1.8 s cadence is also enforced here as a ceiling. Since r6 combatmath the combat loop
     * itself swings on that fixed rate ({@link Native950BasicAttack#TICKS}) instead of the weapon's own
     * attack rate, holds the off-hand inside the one basic attack's ability damage, and pays nothing in
     * Classic combat mode ({@link Native950BasicAttack#cast}).
     *
     * @return true when the cast generated; false when the session is gone or the 1.8 s has not passed
     */
    public static boolean basicAttack(Player p){
        State s=state(p);if(!live(p,s)||Native950ActionBar.classic(p))return false;
        if(s.tick<s.basicAttackUntil)return false;
        s.basicAttackUntil=s.tick+Native950AdrenalineMeter.BASIC_ATTACK_TICKS;
        s.lastCombat=s.tick;s.basicAttacks++;
        // Invigorating37190650 multiplies both Fury of the Small and an Impatient proc.
        int gain=Native950InventionCombatPerks.basicAttackGain(p,Native950AdrenalineMeter.BASIC_ATTACK_GAIN+Native950ArchaeologyRelicEffects.furyOfTheSmall(p));
        s.adrenaline=Math.min(Native950ArchaeologyRelicEffects.maxAdrenaline(p),s.adrenaline+modifiedGain(p,gain));
        refresh(p);
        return true;
    }
    /** Ticks before the next basic attack may generate again, for tests and the report. */
    static int basicAttackRemaining(Player p){State s=state(p);return s==null?0:(int)Math.max(0,s.basicAttackUntil-s.tick);}
    /** Basic attacks this session has generated from, so a test can bound a window exactly. */
    public static int basicAttacks(Player p){State s=state(p);return s==null?0:s.basicAttacks;}
    /** True once {@link #attach} has given this player an adrenaline owner; nothing automatic may create one. */
    static boolean attached(Player p){return state(p)!=null;}
    static int modifiedGain(Player p,int amount){return modifiedGain(p,amount,0);}
    static int modifiedGain(Player p,int base,int excludedBonus){int amount=Native950DefensiveAbilities.adrenalineGain(p,base)+excludedBonus;return amount<=0?amount:Native950BDragonkinLaboratory.adrenalineGain(p,Native950BDemonFlashMob.adrenalineGain(p,amount));}
    /** Basic generation modifiers precede Natural Instinct; Meteor's explicit bonus remains excluded. */
    static int abilityGain(Player p,Ability a,boolean basicAttack,int base,int excludedBonus){
        if(base<=0)return modifiedGain(p,base,excludedBonus);
        int fury=basicAttack||a!=null&&a.kind==Native950AbilityBook.BASIC?Native950ArchaeologyRelicEffects.furyOfTheSmall(p):0;
        int gain=Native950InventionCombatPerks.gain(p,a,basicAttack,base+fury);
        return modifiedGain(p,gain,excludedBonus);
    }
    static void gainAbilityAdrenaline(Player p,Ability a){if(a!=null)setAdrenaline(p,adrenaline(p)+abilityGain(p,a,false,a.gain,0));}
    public static void gainAdrenaline(Player p,int amount){setAdrenaline(p,adrenaline(p)+modifiedGain(p,amount));}
    /** Explicit engine assignment, in the cache's 0..1000 scale. Automatic refill never calls this. */
    public static void setAdrenaline(Player p,int value){
        if(p==null||!p.isNative950()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        State s=state(p);if(s==null){attach(p);s=state(p);}
        if(s.owner!=p.getRealChannel())return;
        s.adrenaline=Math.max(0,Math.min(Native950ActionBar.classic(p)?MAX:Native950ArchaeologyRelicEffects.maxAdrenaline(p),value));forceRefresh(p); // BIG8P2 archaeology: Heightened Senses (110%)
    }
    /** Explicit refresh preserves the engine API; routine world ticks still deduplicate. */
    public static void forceRefresh(Player p){State s=state(p);if(s!=null)s.sent=-1;refresh(p);}
    /** Switching Full Manual/Revolution preserves effects; crossing Classic retires incompatible active state. */
    static void combatModeChanged(Player p,int previous,int next){
        if((previous==Native950ActionBar.MODE_CLASSIC)==(next==Native950ActionBar.MODE_CLASSIC))return;
        State s=state(p);if(s!=null){s.classicRecharge=0;if(next==Native950ActionBar.MODE_CLASSIC)s.adrenaline=Math.min(MAX,s.adrenaline);}
        Native950CombatGameplaySettings.clearRegenerate(p);
        Native950OffensiveAbilities.classicModeChanged(p);
        if(next==Native950ActionBar.MODE_CLASSIC)Native950HavocArmour.reset(p);
        forceRefresh(p);
    }
    public static void refresh(Player p){
        if(p==null||!p.isNative950()||p.getRealChannel()==null)return;State s=state(p);int value=s==null?0:s.adrenaline;
        if(s!=null&&s.sent==value)return;
        p.getVarsManager().setVar(679,value);
        p.getRealChannel().write(Native950Packets.varp(679,value));if(s!=null)s.sent=value;
    }
    public static boolean stunImmune(Player p){State s=state(p);return live(p,s)&&s.tick<s.effectUntil||Native950DefensiveAbilities.freedomImmune(p)||Native950ConstitutionRestoration.stunBindImmune(p);}
    /** Integer floor after prayer reduction, before the native hit is applied. Anticipation's 10%
     * reduction first, then Berserk's 25% increase ("damage taken ... is increased by 25%"). */
    public static int incoming(Player p,int damage){
        State s=state(p);int reduced=damage>0&&live(p,s)&&s.tick<s.effectUntil&&!Native950InventionCombatPerks.clearHeaded(p)?(int)((long)damage*9/10):damage; // BIG8 invention: Clear Headed
        return Native950OffensiveAbilities.incoming(p,reduced);
    }
    static int remaining(Player p,Ability a){return Native950WeaponSpecials.generic(a)?Native950WeaponSpecials.remaining(p):a==ANTICIPATION_ABILITY?remaining(p):a.book==4?Native950UtilityAbilities.remaining(p,a):Native950DefensiveAbilities.remaining(p,a);}
    static int remaining(Player p){State s=state(p);return s==null?0:(int)Math.max(0,s.cooldownUntil-s.tick);}
    static long clock(Player p){State s=state(p);return s==null?0:s.tick;}
    static boolean globalBlocked(Player p){State s=state(p);return s!=null&&s.tick<s.globalUntil;}
    static void startGlobal(Player p){State s=state(p);if(s!=null)s.globalUntil=s.tick+3;}
    public static boolean handle(Player p,InterfaceAction action){
        if(Native950OffensiveAbilities.handle(p,action))return true;
        if(Native950WeaponSpecials.handle(p,action))return true;
        if(Native950ActionBar.handle(p,action))return true;
        int face=action.interfaceId();if(face!=POWERS&&face!=BOOK)return false;State s=state(p);
        if(!live(p,s))return true;
        if(face==POWERS&&!s.powers)return true;
        int parent=face==BOOK?(ROOT<<16)|HOST:(1448<<16)|3;
        if(p.getInterfaceManager().getInterfaceParentId(face)!=parent)return true;
        if(action.componentId()!=GRID||action.option()!=1||action.itemId()!=-1 )return true;
        Ability a=Native950AbilityBook.byRow(3,action.slot());if(a==null)return true;
        if(a!=ANTICIPATION_ABILITY)Native950DefensiveAbilities.cast(p,a,face,GRID,a.row,()->p.getInterfaceManager().getInterfaceParentId(face)==parent&&(face!=POWERS||s.powers));
        else cast(p,s,face,GRID,ANTICIPATION,()->p.getInterfaceManager().getInterfaceParentId(face)==parent&&(face!=POWERS||s.powers));
        return true;
    }
    static void activateFromSurface(Player p,Ability ability,int face,int grid,int row){
        if(Native950WeaponSpecials.generic(ability)){if(Native950PowersUi.mounted(p,face))Native950WeaponSpecials.activate(p,face,grid,row,false);return;}
        State s=state(p);if(!live(p,s))return;if(ability.book==4){Native950UtilityAbilities.cast(p,ability,face,grid,row,()->Native950PowersUi.mounted(p,face));return;}if(ability!=ANTICIPATION_ABILITY){Native950DefensiveAbilities.cast(p,ability,face,grid,row,()->Native950PowersUi.mounted(p,face));return;}
        cast(p,s,face,grid,row,()->Native950PowersUi.mounted(p,face));
    }
    /** An action-bar slot holding the Defence row: the bar's mount replaces the page as owner. */
    static void activateFromBar(Player p,Ability ability,int component){
        if(Native950WeaponSpecials.generic(ability)){if(Native950ActionBar.mounted(p))Native950WeaponSpecials.activate(p,Native950ActionBar.FACE,component,-1,true);return;}
        State s=state(p);if(!live(p,s))return;if(ability.book==4){Native950UtilityAbilities.cast(p,ability,Native950ActionBar.FACE,component,-1,()->Native950ActionBar.mounted(p));return;}if(ability!=ANTICIPATION_ABILITY){Native950DefensiveAbilities.cast(p,ability,Native950ActionBar.FACE,component,-1,()->Native950ActionBar.mounted(p));return;}
        cast(p,s,Native950ActionBar.FACE,component,-1,()->Native950ActionBar.mounted(p));
    }
    private static boolean blocked(Player p){return p.isLocked()||p.closeInterfaceLocked||p.isNative950ForceMovementActive()||p.getNextWorldTile()!=null||p.isStunned();}
    /** Why a click that reached this server cannot be taken. r5: an ability click that refuses in
     * silence is indistinguishable from one that never arrived, which is exactly the report this
     * round came from, so every click path says something. */
    static String blockedReason(Player p){
        return p.isStunned()?"You are stunned."
                :p.isNative950ForceMovementActive()||p.getNextWorldTile()!=null?"You are still moving."
                :"You cannot use an ability right now.";
    }
    private static void cast(Player p,State s,int face,int component,int slot,java.util.function.BooleanSupplier mounted){
        if(Native950ActionBar.classic(p)){p.sendMessage("Abilities are unavailable in Classic combat mode.");return;}
        String bossRefusal=Native950BossPlayer.abilityRefusal(p,Native950BossPlayer.AbilityClass.DEFENSIVE);if(bossRefusal!=null){p.sendMessage(bossRefusal);return;}
        if(blocked(p)){p.sendMessage(blockedReason(p));return;}
        int level=ANTICIPATION_ABILITY.level;
        if(p.getSkills().getLevel(Skills.DEFENCE)<level||p.getSkills().getLevelForXp(Skills.DEFENCE)<level){p.sendMessage("You need level "+level+" Defence to use Anticipation.");return;}
        if(s.tick<s.cooldownUntil||globalBlocked(p)){p.sendMessage("Anticipation is still recharging.");return;}
        if(!p.getControlerManager().processButtonClick(face,component,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET))return;
        // Controller callbacks may replace the owner, close the page or change player state.
        if(state(p)!=s||!live(p,s)||!mounted.getAsBoolean()||blocked(p)||Native950ActionBar.classic(p)
                ||s.tick<s.cooldownUntil||globalBlocked(p)||p.getSkills().getLevel(Skills.DEFENCE)<level
                ||p.getSkills().getLevelForXp(Skills.DEFENCE)<level)return;
        int sequence=animation(p);
        if(sequence<0){p.sendMessage("Anticipation is not available with your current weapon.");return;}
        int cooldownTicks=Native950InventionCombatPerks.anticipationCooldown(p,COOLDOWN_TICKS),effectTicks=Native950InventionCombatPerks.anticipationDuration(p,EFFECT_TICKS); // BIG8 invention: Reflexes/Clear Headed
        Native950Ingenuity.consume(p);startGlobal(p);s.cooldownUntil=s.tick+cooldownTicks;s.effectUntil=s.tick+effectTicks;s.lastCombat=s.tick;
        Native950AchievementCombat.defensive(p);
        Native950ActionBar.started(p,ANTICIPATION_ABILITY,ANTICIPATION_ABILITY.struct,cooldownTicks);Native950BuffBar.show(p,ANTICIPATION_ABILITY.buff,effectTicks);
        s.adrenaline=Math.min(Native950ArchaeologyRelicEffects.maxAdrenaline(p),s.adrenaline+abilityGain(p,ANTICIPATION_ABILITY,false,ANTICIPATION_ABILITY.gain,0));
        p.setNextAnimation(new Animation(sequence));Native950AbilityPresentation.cast(p,ANTICIPATION_ABILITY,null,sequence);refresh(p);
        p.sendMessage("Anticipation: 10% less damage and stun immunity for 10.2 seconds.");
    }
    static int animation(Player p){
        try{
            int weapon=p.getEquipment().getWeaponId();
            int profile=weapon<0?14932:Native950CacheItems.definition(weapon).getCSOpcode(686,-1);
            RS3ClientScriptMap animations=RS3ClientScriptMap.getMap(6698);
            // Enum6698 authors default18069, used by ordinary/augmented whips (profile14935).
            // A missing explicit entry selects that verified default; an invalid weapon profile does not.
            if(profile<0)return -1;
            int sequence=animations.getIntValue(profile);return Native950CombatStyles.sequence(sequence)?sequence:-1;
        }catch(RuntimeException unavailable){return -1;}
    }
    public static synchronized void verify(){
        Native950OffensiveAbilities.verify();Native950AbilityBook.verify();Native950ActionBarEvents.verifyCacheBindings();
        Native950AbilityPresentation.verify();Native950CombatGraphics.verify();Native950ChannelBar.verify();Native950TargetHud.verify();Native950WeaponSpecials.verify();Native950AdrenalineCost.verify();Native950CombatRings.verify();Native950SmithingSpikes.verify();Native950HavocArmour.verify();Native950AbyssalParasite.verify();
        Native950AdrenalineMeter.verifyCacheBindings();
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Abilities require the paired950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950Abilities.class.getResourceAsStream("/native950/abilities-950.properties")){
            if(in==null)throw new IllegalStateException("Missing ability pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                if(raw==null)throw new IllegalStateException("Missing ability asset "+key);
                StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hex.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hex.toString()))throw new IllegalStateException("Changed ability asset "+key);
            }
        }catch(Exception e){throw new IllegalStateException("Ability cache verification failed",e);}
        if(RS3ClientScriptMap.getMap(6736).getIntValue(ANTICIPATION)!=14710)throw new IllegalStateException("Changed Anticipation identity");
        if(RS3ClientScriptMap.getMap(7716).getIntValue(39)!=21290
                ||com.rs.cache.loaders.GeneralRequirementMap.getMap(21290).getIntValue(3505)!=((ROOT<<16)|HOST))
            throw new IllegalStateException("Changed Defence window mount");
        verifiedStore=Cache.STORE;
    }
}
