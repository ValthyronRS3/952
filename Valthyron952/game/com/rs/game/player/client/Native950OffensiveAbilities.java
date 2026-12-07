package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.Hit;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950AbilityBook.Ability;
import com.rs.game.player.client.Native950AbilityBook.Effect;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * Manual abilities in the native PvM tick, driven by the {@link Native950AbilityBook} contract.
 * A Powers page child (Melee 1450:3, Ranged 1456:1, Magic 1459:1 - script 8423) or an action-bar
 * slot holding the same row queues one bounded request; the combat engine consumes it at the next
 * due attack after movement, rechecking identity, reach, equipment, page/mount ownership, level,
 * cooldown, adrenaline and the shared three-tick gate.
 *
 * <p>The style dimension lives entirely in {@link Native950AbilityLoadout}: the requirement skill,
 * the loadout, the ability-damage base, the hit chance, the critical scale and the animation key
 * all resolve from the row's book type code. Style expansions supply channels, movement,
 * damage-over-time effects, self buffs and unlocked variants through the same activation gate.
 */
public final class Native950OffensiveAbilities {
    public static final int FACE=1450,GRID=3,PUNISH=9,OVERPOWER=5;
    /** Bloodlust: four stacks normally, "increased by 4" while Berserk runs. */
    public static final int BLOODLUST_STACKS=4;
    /** Berserk: melee damage x1.75, damage taken x1.25, Overpower's cooldown down to 15 ticks. */
    public static final int BERSERK_NUMERATOR=175,BERSERK_DENOMINATOR=100,BERSERK_OVERPOWER_COOLDOWN=15;
    /** Powers menu 2: page number -> (face, grid component), derived from script 8423 (see the report). */
    static final int[] PAGE_FACE={0,1450,1456,1459,1207},PAGE_GRID={0,3,1,1,1},PAGE_BOOK={0,Native950AbilityBook.MELEE,Native950AbilityBook.RANGED,Native950AbilityBook.MAGIC,Native950AbilityBook.NECROMANCY};
    static final int COOLDOWN=40;
    private static final Object KEY=new Object();
    private static Object verifiedStore;
    private Native950OffensiveAbilities(){}
    private static final class State {
        final Channel owner;boolean furyCrit;int furyStyle=-1;final Map<Integer,Long> cooldowns=new HashMap<Integer,Long>();int bloodlust;Pending pending;
        /** Bit b is set while the Powers page of book code b is open. */ int pages;
        final List<Bleed> bleeds=new ArrayList<Bleed>();
        final List<Channelled> detached=new ArrayList<>();
        /** The channelled ability holding the player, or null. */ Channelled channel;
        /** The tick Berserk expires on; zero while it is not running. */ long berserkUntil;
        State(Player p){owner=p.getRealChannel();}
    }
    /** One channelled ability in flight: the remaining hits land every {@code interval} ticks on the
     * same creature while the player keeps it engaged. Interrupted by anything that ends the fight. */
    static final class Channelled {
        final Ability ability;final NPC target;final double base,chance,prayer,critChance;final int strength;
        final Native950AbilityLoadout loadout;final Native950TargetLife life;final boolean empowered;
        int hitsLeft;long next,expires;
        int firstDamage,visualStruct,animation=-1;boolean firstPending,firstCritical;double firstAreaPrayer;
        Channelled(Player player,Ability ability,NPC target,double base,double chance,double prayer,double critChance,int strength,
                Native950AbilityLoadout loadout,boolean empowered,int hitsLeft,long next,long expires){
            this.ability=ability;this.target=target;this.base=base;this.chance=chance;this.prayer=prayer;this.critChance=critChance;
            this.strength=strength;this.loadout=loadout;life=new Native950TargetLife(player,target);this.empowered=empowered;this.hitsLeft=hitsLeft;this.next=next;this.expires=expires;
        }
    }
    private static final class Pending {
        final Ability ability;final NPC target;final Item[] worn;final int[] ids;final long expires;final boolean bar;final int face,component;
        Pending(Player p,Ability ability,NPC n,boolean bar,int face,int component){this.ability=ability;this.bar=bar;this.face=face;this.component=component;target=n;worn=p.getEquipment().getItems().getItems().clone();ids=new int[worn.length];
            for(int i=0;i<worn.length;i++)ids[i]=worn[i]==null?-1:worn[i].getId();
            State s=state(p);long channel=s==null||s.channel==null?0:Math.max(0,s.channel.expires-Native950Abilities.clock(p));
            if(bar&&Native950CombatGameplaySettings.queueing(p))channel=Math.max(channel,Native950Onslaught.remaining(p));
            expires=Native950Abilities.clock(p)+Math.max(remaining(p,ability),channel)+8;}
        boolean equipment(Player p){Item[] now=p.getEquipment().getItems().getItems();if(now.length!=worn.length)return false;
            for(int i=0;i<now.length;i++)if(now[i]!=worn[i]||now[i]!=null&&now[i].getId()!=ids[i])return false;return true;}
    }
    /** One scheduled damage-over-time effect: the remaining hits land every effectTicks on the same creature.
     * A bleed (Dismember) rolls its window every hit and heals; a burn (Combust) repeats the first roll and does not. */
    static final class Bleed {
        final Ability ability;final NPC target;final Native950TargetLife life;final double base;final int fixed,style;final Hit.HitLook look;int hitsLeft;long next;
        Bleed(Player player,Ability ability,NPC target,double base,int fixed,int style,Hit.HitLook look,int hitsLeft,long next){
            this.ability=ability;this.target=target;life=new Native950TargetLife(player,target);this.base=base;this.fixed=fixed;this.style=style;this.look=look;this.hitsLeft=hitsLeft;this.next=next;}
    }
    private static State state(Player p){Object s=p==null?null:p.getTemporaryAttributtes().get(KEY);return s instanceof State?(State)s:null;}
    private static boolean live(Player p,State s){return s!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&s.owner!=null&&s.owner==p.getRealChannel()&&s.owner.isActive();}
    static void attach(Player p){Native950AbilityExpansion.reset(p);p.getTemporaryAttributtes().put(KEY,new State(p));}
    static void close(Player p){Native950AbilityExpansion.reset(p);p.getTemporaryAttributtes().remove(KEY);}
    /** Mark rather than remove: a boss may cleanse from inside an active bleed callback. */
    static void clearBleedsOn(Player p,NPC target){State s=state(p);if(s!=null)for(Bleed b:s.bleeds)if(b.target==target)b.hitsLeft=0;}
    static void clearDotsOn(Player p,NPC target){State s=state(p);if(s==null)return;
        for(Bleed b:s.bleeds)if(b.target==target)b.hitsLeft=0;
        for(Channelled c:s.detached)if(c.target==target)c.hitsLeft=0;
    }
    static void reset(Player p,boolean recharge){Native950AbilityExpansion.reset(p,recharge);State s=state(p);if(s!=null){s.pending=null;s.bloodlust=0;s.furyCrit=false;s.furyStyle=-1;s.bleeds.clear();s.detached.clear();
        s.channel=null;s.berserkUntil=0;if(recharge)s.cooldowns.clear();Native950BuffBar.reset(p);Native950ChannelBar.reset(p);}}
    static void tick(Player p){
        State s=state(p);if(s==null)return;
        if(s.pending!=null&&(!live(p,s)||Native950Abilities.clock(p)>s.pending.expires
                ||p.getNative950Combat()==null||p.getNative950Combat().engagedTarget(p)!=s.pending.target))s.pending=null;
        for(Iterator<Bleed> it=s.bleeds.iterator();it.hasNext();){Bleed b=it.next();if(!live(p,s)||b.target.isDead()||b.target.hasFinished()||b.hitsLeft<=0||!b.life.matches(p.getNative950Combat()))it.remove();}
        // A channel is interrupted by anything that ends the fight, and by the player being stunned.
        if(s.channel!=null){
            long clock=Native950Abilities.clock(p);
            if(!live(p,s)||clock>s.channel.expires||s.channel.hitsLeft<=0||p.isStunned()||p.hasTeleported()
                    ||s.channel.target.isDead()||s.channel.target.hasFinished()||!s.channel.life.matches(p.getNative950Combat())
                    ||p.getNative950Combat()==null||p.getNative950Combat().engagedTarget(p)!=s.channel.target)
                endChannel(p,s);
        }
        if(s.berserkUntil>0&&(!live(p,s)||Native950Abilities.clock(p)>=s.berserkUntil))endBerserk(p,s);
    }
    static void cancelForWalking(Player p){Native950Onslaught.cancel(p);Native950RangedMagicAbilityExpansion.cancelForWalking(p);Native950NecromancyAbilityExpansion.cancel(p);State s=state(p);if(s!=null){s.pending=null;
        // Assault and (Greater) Flurry permit movement while the target remains in weapon range.
        // Reach is rechecked after movement, at each combat phase, rather than at the walk click.
        if(s.channel!=null&&s.channel.ability.book!=Native950AbilityBook.MELEE)endChannel(p,s);}}
    static void cancel(Player p){Native950Onslaught.cancel(p);Native950AbilityExpansion.cancel(p);State s=state(p);if(s!=null){s.pending=null;if(s.channel!=null)endChannel(p,s);}}
    /** Berserk's documented Legacy/EoC transition cancellation preserves its recharge. */
    static void classicModeChanged(Player p){State s=state(p);if(s!=null&&s.berserkUntil>0)endBerserk(p,s);}
    /** Changing the queue preference retires buffered input, without interrupting a committed channel. */
    static void clearQueue(Player p){State s=state(p);if(s!=null)s.pending=null;Native950ActionBar.cooldownChanged(p);}
    /** Punish's recharge, kept for the existing acceptance; {@link #remaining(Player,Ability)} is the general form. */
    static int remaining(Player p){return remaining(p,Native950AbilityBook.byRow(Native950AbilityBook.MELEE,PUNISH));}
    private static int key(Ability a){
        if((a.book==5&&a.row==13)||(a.book==6&&a.row==172))return (5<<16)|13;
        if(a.book==6&&(a.row==216||a.row==217))return (6<<16)|216;
        if(a.book==1&&(a.row==7||a.row==29))return (1<<16)|7;
        return (a.book<<16)|a.row;
    }
    static void setCooldown(Player p,Ability a,int ticks){State s=state(p);if(s!=null&&a!=null){ticks=Native950Powerbursts.abilityCooldown(p,a,ticks);s.cooldowns.put(key(a),Native950Abilities.clock(p)+Math.max(0,ticks));Native950ActionBar.cooldownChanged(p);}}
    static void reduceCooldown(Player p,Ability a,int ticks){setCooldown(p,a,Math.max(0,remaining(p,a)-Math.max(0,ticks)));}
    static void resetCooldown(Player p,int book,int row){Ability a=Native950AbilityBook.byRow(book,row);Native950AbilityCharges.reset(p,a);setCooldown(p,a,0);}
    static void extendBerserk(Player p,int ticks){State s=state(p);if(s!=null&&berserk(p)>0){s.berserkUntil+=Math.max(0,ticks);Native950BuffBar.show(p,Native950BuffBar.BERSERK,berserk(p));}}

    static int remaining(Player p,Ability a){State s=state(p);Long until=s==null||a==null?null:s.cooldowns.get(key(a));int value=until==null?0:(int)Math.max(0,until-Native950Abilities.clock(p));if(a!=null&&a.book==1&&a.row==8)return Native950MeleeAbilityExpansion.cooldown(p,a);return Native950AbilityCharges.remaining(p,a,a!=null&&a.book==29?Native950NecromancyAbilityExpansion.overrideRemaining(p,a,value):value);}
    static int bloodlust(Player p){State s=state(p);return s==null?0:s.bloodlust;}
    static boolean furyCrit(Player p){State s=state(p);return s!=null&&s.furyCrit;}
    static boolean pending(Player p){State s=state(p);return s!=null&&s.pending!=null;}
    static Ability pendingAbility(Player p){State s=state(p);return s==null||s.pending==null?null:s.pending.ability;}
    static int bleeds(Player p){State s=state(p);return (s==null?0:s.bleeds.size())+Native950MeleeAbilityExpansion.bleeds(p)+Native950RangedMagicAbilityExpansion.countDoTs(p);}
    /** True while a channelled ability is holding the player; the combat loop must not swing. */
    public static boolean channelling(Player p){State s=state(p);return s!=null&&s.channel!=null||Native950AbilityExpansion.channelling(p)||Native950Onslaught.active(p);}
    /** Read-only exception for a buffered request whose cast can now replace Onslaught.
     * Queueing is not activation: retain the running channel until payment actually commits. */
    static boolean readyOnslaughtReplacement(Player p,NPC target){
        State s=state(p);Pending q=s==null?null:s.pending;
        if(!Native950Onslaught.active(p)||q==null||s.channel!=null||!live(p,s)||q.target!=target
                ||Native950Abilities.clock(p)>q.expires||!q.equipment(p))return false;
        Ability a=Native950AbilityExpansion.resolve(p,q.ability);
        if(!ready(p,s,q.bar,a.book,q.face)||!classicAllowed(p,a,q.bar,q.face,q.component)||!eligible(p,a)
                ||remaining(p,a)>0||Native950Abilities.globalBlocked(p)||Native950AbilityExpansion.adrenalineRefusal(p,a)!=null)return false;
        Native950MeleeCombat c=p.getNative950Combat();if(c==null)return false;
        try{return c.loadouts.get(p).costRefusal(p)==null;}catch(IllegalArgumentException refused){return false;}
    }
    static Ability channelAbility(Player p){State s=state(p);return s==null||s.channel==null?null:s.channel.ability;}
    static int channelHitsLeft(Player p){State s=state(p);return s==null||s.channel==null?0:s.channel.hitsLeft;}
    /** Remaining Berserk ticks, or 0 (Berserk: 33 ticks, struct 14707 param 3740). */
    public static int berserk(Player p){State s=state(p);return s==null||s.berserkUntil<=0?0:(int)Math.max(0,s.berserkUntil-Native950Abilities.clock(p));}
    /** "Maximum number of Bloodlust stacks are increased by 4" while Berserk runs. */
    static int maxBloodlust(Player p){return BLOODLUST_STACKS+(berserk(p)>0?BLOODLUST_STACKS:0);}
    /** "Basic attacks and basic abilities generate 2x Bloodlust stack" while Berserk runs (Berserk,
     * Bloodlust). Ordinary auto-attacks generate none here at all, so only the basic rows double. */
    static int bloodlustGain(Player p,Ability a){
        return a.kind==Native950AbilityBook.BASIC&&berserk(p)>0?a.bloodlust*2:a.bloodlust;
    }
    /**
     * r6 combatmath: the critical-strike chance of one basic attack of {@code style}. "Abilities and
     * attacks have a 10% base critical strike chance" (Critical strike); Eclipsed Soul adds its 4%;
     * Fury's "+25% ... for the next Melee hit after using Fury" is spent by the basic attack when it
     * is that next hit, exactly as {@link #consume} spends it for an ability.
     */
    static double basicCritChance(Player p,int style){
        return basicCritChance(p,style,null);
    }
    static double basicCritChance(Player p,int style,NPC target){
        State s=state(p);boolean fury=s!=null&&s.furyCrit&&s.furyStyle==style;
        if(fury){s.furyCrit=false;s.furyStyle=-1;}
        return (fury?0.35:0.10)+Native950EclipsedSoul.criticalBonus(p)+Native950RangedMagicEquipment.criticalChance(p,style)+Native950CombatRings.criticalChance(p,target);
    }
    /**
     * r6 combatmath: the melee basic attack "Generates 1 Bloodlust stack" (Attack (ability)), two
     * while Berserk runs ("Basic attacks and basic abilities generate 2x Bloodlust stack", Berserk).
     * The caller skips it in Classic combat mode, where the stacks "cannot be used" (Classic Modes).
     */
    static void basicAttackBloodlust(Player p){
        State s=state(p);if(!live(p,s))return;
        setBloodlust(p,s,s.bloodlust+(berserk(p)>0?2:1));
    }
    /** Publishes the stack count to the buff bar's own varp whenever it moves. */
    private static void setBloodlust(Player p,State s,int stacks){
        int value=Math.max(0,Math.min(maxBloodlust(p),stacks));
        if(s.bloodlust==value)return;s.bloodlust=value;Native950BuffBar.bloodlust(p,value);
    }
    private static void endChannel(Player p,State s){endChannel(p,s,Native950ChannelBar.INTERRUPTED);}
    private static void endChannel(Player p,State s,int reason){
        Ability a=s.channel==null?null:s.channel.ability;s.channel=null;
        if(a!=null)Native950ChannelBar.end(p,reason);
        if(a!=null&&a.buff!=0)Native950BuffBar.clear(p,a.buff);
    }
    private static void endBerserk(Player p,State s){
        s.berserkUntil=0;Native950BuffBar.clear(p,Native950BuffBar.BERSERK);
        setBloodlust(p,s,Math.min(s.bloodlust,BLOODLUST_STACKS));
    }
    /** "Damage taken from monsters and other players is increased by 25%" while Berserk runs (Berserk). */
    public static int incoming(Player p,int damage){return damage>0&&berserk(p)>0?(int)((long)damage*125/100):damage;}
    /** "All melee damage dealt by the player, excluding bleeds, is multiplied by 1.75x" (Berserk). */
    public static int autoAttack(Player p,int damage,int style){
        return damage>0&&style==Native950CombatStyles.MELEE&&berserk(p)>0?(int)Math.min(Integer.MAX_VALUE,(long)damage*BERSERK_NUMERATOR/BERSERK_DENOMINATOR):damage;
    }
    /** Berserk's multiplier for one ability strike: melee only, never a bleed or a burn. */
    private static double berserkMultiplier(Player p,Ability a){
        return berserk(p)>0&&a.style()==Native950CombatStyles.MELEE&&a.effect!=Effect.BLEED&&a.effect!=Effect.BURN&&!(a.book==1&&a.row==8)
                ?(double)BERSERK_NUMERATOR/BERSERK_DENOMINATOR:1.0;
    }
    /** "Overpower: Cooldown reduced to 15 ticks" while Berserk runs (Berserk). */
    private static int cooldownTicks(Player p,Ability a){
        return a.book==Native950AbilityBook.MELEE&&a.row==OVERPOWER&&berserk(p)>0?BERSERK_OVERPOWER_COOLDOWN:a.cooldown;
    }
    /** True while a Combust burn is running on this creature (Dragon Breath's 1.25x condition). */
    static boolean burning(Player p,NPC npc){
        if(Native950RangedMagicAbilityExpansion.ownBurning(p,npc))return true;
        State s=state(p);if(s==null)return false;
        for(Bleed b:s.bleeds)if(b.target==npc&&b.ability.effect==Effect.BURN&&b.hitsLeft>0&&b.life.matches(p.getNative950Combat()))return true;
        return false;
    }
    /** True while the Powers page that owns this book code is open and still mounted. */
    static boolean powersOpen(Player p,int book){
        State s=state(p);if(!live(p,s)||(s.pages&(1<<book))==0)return false;
        for(int page=1;page<PAGE_BOOK.length;page++)
            if(PAGE_BOOK[page]==book)return p.getInterfaceManager().getInterfaceParentId(PAGE_FACE[page])==((1448<<16)|3);
        return false;
    }
    /** Kept for the existing melee acceptance and the action bar's melee drag route. */
    static boolean powersOpen(Player p){return powersOpen(p,Native950AbilityBook.MELEE);}
    static void opened(Player p,int menu,int page){
        State s=state(p);if(s==null||menu!=2||page<1||page>=PAGE_BOOK.length||PAGE_BOOK[page]==0)return;verify();
        int book=PAGE_BOOK[page];s.pages|=1<<book;
        s.owner.write(Native950Packets.interfaceEvents(PAGE_FACE[page],PAGE_GRID[page],0,Native950PowersRows.LAST_ROW,Native950ActionBarEvents.POWERS_ROW_CLEARED));
        // Every registered row of this book is an Activate (op1) target AND a drag source (bit 21,
        // the mask the cache itself puts on the slot the row is dropped onto); unregistered rows stay
        // inert so the client cannot draw an icon the server would refuse. See Native950ActionBarEvents.
        for(Ability a:Native950AbilityBook.all())if(a.book==book)s.owner.write(Native950Packets.interfaceEvents(PAGE_FACE[page],PAGE_GRID[page],a.row,a.row,Native950UndeadArmy.events(a,Native950ActionBarEvents.POWERS_ROW_EVENTS)));
        Native950HouseSpellBindings.arm(p,PAGE_FACE[page],PAGE_GRID[page]);
    }
    static void closed(Player p,int menu,int page){
        State s=state(p);if(s==null||menu!=2||page<1||page>=PAGE_BOOK.length||PAGE_BOOK[page]==0)return;
        s.pages&=~(1<<PAGE_BOOK[page]);
        if(s.pending!=null&&!s.pending.bar&&s.pending.ability.book==PAGE_BOOK[page]&&s.pending.face==PAGE_FACE[page])s.pending=null;
    }
    /**
     * Why a click this server received cannot be taken, or null when the session itself is gone (so
     * there is nobody to tell). r5: {@link #ready} used to refuse in complete silence, which is
     * indistinguishable from an input that never arrived - the very ambiguity the live report this
     * round came from could not be resolved from the logs. Click paths only; {@link #revolution}
     * and the post-callback rechecks stay silent because they run without a click behind them.
     */
    private static String readyRefusal(Player p,State s,boolean bar,int book){
        if(!live(p,s))return null;
        if(bar?!Native950ActionBar.mounted(p):!powersOpen(p,book))
            return bar?"Your action bar is not open.":"That Powers page is no longer open.";
        if(p.isStunned())return "You are stunned.";
        if(p.getControlerManager().getControler()!=null)return "You cannot use abilities here.";
        if(p.isNative950ForceMovementActive()||p.hasTeleported()||p.getNextWorldTile()!=null)return "You are still moving.";
        return "You cannot use an ability right now.";
    }
    private static boolean ready(Player p,State s,boolean bar,int book){return ready(p,s,bar,book,-1);}
    private static boolean sourceOwned(Player p,boolean bar,int book,int face){
        return bar?Native950ActionBar.mounted(p):face>=0&&Native950PowersUi.surface(face)!=null?Native950PowersUi.mounted(p,face):powersOpen(p,book);
    }
    private static boolean ready(Player p,State s,boolean bar,int book,int face){return live(p,s)
            &&sourceOwned(p,bar,book,face)
            &&!p.isLocked()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()&&!p.hasTeleported()
            &&p.getNextWorldTile()==null&&!p.isStunned()&&Native950BossPlayer.abilityRefusal(p,Native950BossPlayer.AbilityClass.ALL)==null&&p.getControlerManager().getControler()==null;
    }
    private static boolean eligible(Player p,Ability a){return Native950BossPlayer.abilityRefusal(p,a.skill()==com.rs.game.player.Skills.AGILITY?Native950BossPlayer.AbilityClass.MOBILITY:a.book==Native950AbilityBook.DEFENCE?Native950BossPlayer.AbilityClass.DEFENSIVE:Native950BossPlayer.AbilityClass.ALL)==null&&p.getSkills().getLevel(a.skill())>=a.level&&p.getSkills().getLevelForXp(a.skill())>=a.level&&Native950AbilityExpansion.refusal(p,a)==null;}
    /** Null when the worn equipment may drive this row, else the refusal. Melee keeps the pinned plain-gear
     * roster the Punish pass shipped; ranged and magic take their own stream's loadout contract, and every
     * style refuses an item carrying Native950ItemState metadata (charges, attributes, Invention data). */
    private static String gearRefusal(Player p,Ability a,Native950AbilityLoadout loadout){
        if(!Native950AbilityExpansion.weaponRequired(a)||Native950AbilityExpansion.basic(a))return Native950AbilityExpansion.refusal(p,a);
        // r6 combatmath (D9): bare hands name the missing weapon. RS3 wiki, Unarmed: "most melee
        // abilities cannot be used unarmed" - only the basic Attack can (Attack (ability)).
        if(loadout==null)return p.getEquipment().getWeaponId()<0?a.name+" needs a "+a.bookName()+" weapon: you are unarmed."
                :a.name+" needs a supported "+a.bookName()+" weapon.";
        String refusal=loadout.refusal(a);if(refusal!=null)return refusal;
        // r6 combatmath: the melee gate is the same contract as ranged and magic - a weapon the melee
        // resolver accepts (the loadout above) plus unmodified worn items - instead of the 141-row
        // plain-metal roster, which refused every other armour and weapon in the cache.
        return null;
    }
    /** True unless the worn item carries Native950ItemState metadata; a stacked round is still plain. */
    private static boolean unmodified(Item item){return item==null
            ||item.getCharges()==0&&item.getAttributes()==null&&item.getInventionData()==null;}
    public static boolean handle(Player p,InterfaceAction a){
        int page=-1;
        for(int i=1;i<PAGE_FACE.length;i++)if(PAGE_FACE[i]==a.interfaceId())page=i;
        if(page<0)return false;State s=state(p);
        if(a.componentId()!=PAGE_GRID[page]||a.itemId()!=-1)return true;
        if(page==3&&a.slot()==Native950ArchaeologyFixate.ROW&&(a.option()==1||a.option()==2)){
            Native950ArchaeologyFixate.click(p,a.interfaceId(),a.componentId(),a.slot(),Native950ArchaeologyFixate.SPELL,a.option());return true;
        }
        if(a.option()==2&&Native950UndeadArmy.isArmy(Native950AbilityBook.byRow(PAGE_BOOK[page],a.slot()))){
            if(powersOpen(p,PAGE_BOOK[page])&&p.getControlerManager().processButtonClick(a.interfaceId(),a.componentId(),a.slot(),-1,com.rs.network.packet.PacketRepository.ACTION_BUTTON2_PACKET)
                    &&powersOpen(p,PAGE_BOOK[page]))Native950UndeadArmy.open(p);
            return true;
        }
        Ability ability=Native950AbilityBook.byRow(PAGE_BOOK[page],a.slot());
        // Magic page spell rows: options 1 and 2 are Autocast/Cast (wiki). Do not swallow option 2.
        if(ability==null&&page==3&&(a.option()==1||a.option()==2)){
            Native950SpellTargets.powersPageClick(p,PAGE_FACE[page],PAGE_GRID[page],a.slot(),a.option());return true;
        }
        if(a.option()!=1)return true;
        if(Native950HouseSpellBindings.structure(PAGE_BOOK[page],a.slot())>=0){
            Native950HouseSpellBindings.activate(p,PAGE_FACE[page],PAGE_GRID[page],a.slot());return true;
        }
        if(ability==null){Native950SpellTargets.powersPageClick(p,PAGE_FACE[page],PAGE_GRID[page],a.slot(),1);return true;} // SKILLS11P2 magic: Powers menu Magic page spell rows
        if(Native950AbilityExpansion.self(ability))castSelf(p,s,ability,false,PAGE_FACE[page],PAGE_GRID[page],a.slot());
        else queue(p,s,ability,false,PAGE_FACE[page],PAGE_GRID[page],a.slot());
        return true;
    }
    static void activateFromSurface(Player p,Ability a,int face,int grid,int row){
        if(!Native950PowersUi.mounted(p,face)||Native950PowersUi.dragAbility(p,face,grid,row)!=a)return;
        if(Native950AbilityExpansion.self(a))castSelf(p,state(p),a,false,face,grid,row);else queue(p,state(p),a,false,face,grid,row);
    }
    /** An action-bar slot holding an offensive row; the bar's mount replaces the Powers page as owner. */
    static void activateFromBar(Player p,Ability ability,int component){
        if(Native950AbilityExpansion.self(ability))castSelf(p,state(p),ability,true,Native950ActionBar.FACE,component,-1);
        else queue(p,state(p),ability,true,Native950ActionBar.FACE,component,-1);
    }
    /** The generic Constitution slot resolves its currently held special before entering the normal queue. */
    static void activateWeaponSpecial(Player p,Ability special,int face,int component,int row,boolean bar){
        if(special==null||Native950WeaponSpecials.selected(p)!=special)return;
        if(bar?!Native950ActionBar.mounted(p):!Native950PowersUi.mounted(p,face)
                ||Native950PowersUi.dragAbility(p,face,component,row)!=Native950WeaponSpecials.ABILITY)return;
        if(Native950AbilityExpansion.self(special))castSelf(p,state(p),special,bar,face,component,row);
        else queue(p,state(p),special,bar,face,component,row);
    }
    /**
     * A targetless self buff (Berserk, struct 8170 = 3): no creature, no swing and no damage window,
     * so it is cast where the click arrives rather than queued for the combat loop. Everything else -
     * the mount, the locks, the level, the cooldown, the shared gate and the adrenaline - is the same
     * admission an offensive row gets.
     */
    private static boolean classicAllowed(Player p,Ability ability,boolean bar,int face,int component){
        return !Native950ActionBar.classic(p)
                ||Native950WeaponSpecials.owns(ability)&&bar&&face==Native950ActionBar.FACE&&component==57
                ||Native950NecromancyAbilityExpansion.incantation(ability)&&!bar&&face==1221
                    &&p.getVarsManager().getBitValue(Native950WeaponSpecials.CLASSIC_INTERFACE_VARBIT)==0;
    }
    private static void castSelf(Player p,State s,Ability ability,boolean bar,int face,int component,int slot){
        ability=Native950AbilityExpansion.resolve(p,ability);
        if(!ready(p,s,bar,ability.book,face)){String why=readyRefusal(p,s,bar,ability.book);if(why!=null)p.sendMessage(why);return;}
        if(!classicAllowed(p,ability,bar,face,component)){p.sendMessage("That ability is unavailable here in Classic combat mode.");return;}
        if(!eligible(p,ability)){String why=Native950AbilityExpansion.refusal(p,ability);p.sendMessage(why!=null?why:"You need level "+ability.level+" "+ability.styleName()+" to use "+ability.name+".");return;}
        if(remaining(p,ability)>0){p.sendMessage(ability.name+" is still recharging.");return;}
        if(channelling(p)&&!Native950Onslaught.active(p)&&!Native950AbilityExpansion.offGlobal(ability)){p.sendMessage("You are already channelling an ability.");return;}
        if(Native950Abilities.globalBlocked(p)&&!Native950AbilityExpansion.offGlobal(ability))return;
        String refusal=Native950AbilityExpansion.adrenalineRefusal(p,ability);
        if(refusal!=null){p.sendMessage(refusal);return;}
        Native950MeleeCombat combat=p.getNative950Combat();
        Native950AbilityLoadout loadout=combat==null?null:combat.weaponLoadout(p);
        refusal=gearRefusal(p,ability,loadout);if(refusal!=null){p.sendMessage(refusal);return;}
        if(!p.getControlerManager().processButtonClick(face,component,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET))return;
        // Controller callbacks may replace the owner, close the page or change player state.
        if(state(p)!=s||!ready(p,s,bar,ability.book,face)||!classicAllowed(p,ability,bar,face,component)||!eligible(p,ability)||remaining(p,ability)>0
                ||(Native950Abilities.globalBlocked(p)||channelling(p)&&!Native950Onslaught.active(p))&&!Native950AbilityExpansion.offGlobal(ability)||p.getNative950Combat()!=combat
                ||Native950AbilityExpansion.adrenalineRefusal(p,ability)!=null
                ||gearRefusal(p,ability,combat==null?null:combat.weaponLoadout(p))!=null)return;
        if(Native950AbilityExpansion.selection(ability)){Native950AbilityExpansion.castSelf(p,ability);return;}
        loadout=combat==null?null:combat.weaponLoadout(p);
        if(Native950CombatRuneCost.selfUsesRunes(ability)
                &&(loadout==null||!Native950CombatRuneCost.pay(p,loadout.spell,combat.rolls))){p.sendMessage("You cannot supply the runes for that ability.");return;}
        if(!Native950AbilityExpansion.spendCost(p,ability))return;
        int animation=Native950MeleeSpecialPresentation.sequence(ability);
        if(animation<0)animation=ability.book==29?Native950NecromancyAbilityExpansion.animation(p,ability):ability.animationEnum==0?Native950AbilityPresentation.movementAnimation(ability):animation(ability,weaponStruct(p));
        int visual=Native950ActionBar.visualStructure(p,ability);
        int cooldown=Native950AbilityExpansion.cooldown(p,ability);
        if(ability.effect!=Effect.SELF_BUFF&&!Native950AbilityExpansion.castSelf(p,ability))return;
        Native950Onslaught.cancel(p);
        Native950AbilityExpansion.pay(p,ability);
        Native950AbilityExpansion.activated(p,ability,null);
        Native950AbilityCharges.cast(p,ability,cooldown);setCooldown(p,ability,cooldown);Native950ActionBar.started(p,ability,visual,cooldown);
        if(!Native950AbilityExpansion.offGlobal(ability))Native950Abilities.startGlobal(p);
        Native950Abilities.combatMark(p);
        if(animation>=0)p.setNextAnimation(new com.rs.game.Animation(animation));
        Native950AbilityPresentation.cast(p,ability,null,animation,visual);
        if(ability.effect!=Effect.SELF_BUFF)return;
        int duration=ability.effectTicks+Native950HavocArmour.berserkExtension(p);
        s.berserkUntil=Native950Abilities.clock(p)+duration;
        Native950BuffBar.show(p,ability.buff,duration);
        if(ability.bloodlust>0)setBloodlust(p,s,s.bloodlust+ability.bloodlust);
        Native950ActionBar.cooldownChanged(p);
        p.sendMessage(ability.name+": melee damage x"+(BERSERK_NUMERATOR/100.0)+" and damage taken x1.25 for "
                +(duration*3/5.0)+" seconds.");
    }
    private static void queue(Player p,State s,Ability ability,boolean bar,int face,int component,int slot){
        ability=Native950AbilityExpansion.resolve(p,ability);
        if(!ready(p,s,bar,ability.book,face)){String why=readyRefusal(p,s,bar,ability.book);if(why!=null)p.sendMessage(why);return;}
        boolean buffer=bar&&Native950CombatGameplaySettings.queueing(p);
        if(channelling(p)&&!Native950Onslaught.active(p)&&!buffer){p.sendMessage("You are already channelling an ability.");return;}
        if(!classicAllowed(p,ability,bar,face,component)){p.sendMessage("That ability is unavailable here in Classic combat mode.");return;}
        if(!eligible(p,ability)){String why=Native950AbilityExpansion.refusal(p,ability);p.sendMessage(why!=null?why:"You need level "+ability.level+" "+ability.styleName()+" to use "+ability.name+".");return;}
        if(remaining(p,ability)>0&&!buffer){p.sendMessage(ability.name+" is still recharging.");return;}
        if(s.pending!=null&&buffer&&key(s.pending.ability)==key(ability)){clearQueue(p);return;}
        // r6 combatmath: Ability queueing (RS3 wiki): "Trying to trigger an ability on cooldown will set it to
        // activate once ready ... queue an ability during global cooldown ... such that it is cast after global
        // cooldown", and "Ability queueing can only occur by clicking/pressing an ability on an action bar". With
        // the 3-tick basic attack firing the moment the global cooldown opens, a bar click during it is the only
        // way two abilities can follow each other; the Powers book keeps refusing while the gate is shut.
        if(s.pending!=null||((!bar||!Native950CombatGameplaySettings.queueing(p))&&Native950Abilities.globalBlocked(p)))return;
        String refusal=Native950AbilityExpansion.adrenalineRefusal(p,ability);
        if(refusal!=null){p.sendMessage(refusal);return;}
        Native950MeleeCombat combat=p.getNative950Combat();
        // r6 combatmath (D9): an equipment refusal is about the player, not the creature, so it is said
        // BEFORE the target check - an unarmed press used to be told "Attack a nearby creature" mid-fight.
        refusal=combat==null?null:gearRefusal(p,ability,combat.weaponLoadout(p));
        if(refusal!=null){p.sendMessage(refusal);return;}
        if(ability.book==1&&ability.row==1&&combat!=null){NPC charging=combat.engagedTarget(p);
            if(charging!=null&&!combat.abilityReach(p,charging)
                    &&p.getControlerManager().processButtonClick(face,component,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET)
                    &&state(p)==s&&ready(p,s,bar,ability.book,face)&&classicAllowed(p,ability,bar,face,component)&&combat.engagedTarget(p)==charging
                    &&eligible(p,ability)&&remaining(p,ability)==0&&Native950MeleeAbilityExpansion.barge(p,charging)){
                Native950Onslaught.cancel(p);s.pending=new Pending(p,ability,charging,bar,face,component);return;
            }}
        NPC target=combat==null?null:combat.offensiveTarget(p);
        if(target==null){p.sendMessage("Attack a nearby creature before using "+ability.name+".");return;}
        Native950AbilityLoadout loadout=combat.abilityLoadout(p);
        refusal=gearRefusal(p,ability,loadout);if(refusal!=null){p.sendMessage(refusal);return;}
        if(!p.getControlerManager().processButtonClick(face,component,slot,-1,PacketRepository.ACTION_BUTTON1_PACKET))return;
        // Controller callbacks may replace the owner, close the page or change player state.
        if(state(p)!=s||!ready(p,s,bar,ability.book,face)||!classicAllowed(p,ability,bar,face,component)||!eligible(p,ability)||(remaining(p,ability)>0&&!buffer)||((!bar||!Native950CombatGameplaySettings.queueing(p))&&Native950Abilities.globalBlocked(p))||s.pending!=null
                ||(channelling(p)&&!Native950Onslaught.active(p)&&!buffer)
                ||Native950AbilityExpansion.adrenalineRefusal(p,ability)!=null
                ||p.getNative950Combat()!=combat||combat.offensiveTarget(p)!=target
                ||gearRefusal(p,ability,combat.abilityLoadout(p))!=null)return;
        s.pending=new Pending(p,ability,target,bar,face,component);
    }
    /**
     * Revolution: with no request queued and no cooldown running, take the first ready row of the
     * allowed kinds from the main action bar, left to right ("Revolution automatically triggers the
     * first available compatible ability on the action bar, and can access any number of slots in
     * the bar" - Revolution). Called from the combat loop at a due swing.
     */
    static void revolution(Player p,NPC target){
        State s=state(p);if(s==null||s.pending!=null||s.channel!=null||!Native950ActionBar.revolution(p)||Native950ActionBar.classic(p))return;
        // The same admission an action-bar click gets: mounted bar, no lock, stun, forced movement,
        // teleport, pending step or area controller, and the shared three-tick gate.
        if(!ready(p,s,true,-1)||Native950Abilities.globalBlocked(p))return;
        Native950MeleeCombat combat=p.getNative950Combat();if(combat==null||combat.offensiveTarget(p)!=target)return;
        Native950AbilityLoadout loadout=combat.abilityLoadout(p);if(loadout==null)return;
        for(int slot=0;slot<Native950ActionBar.revolutionSlots(p);slot++){
            Ability a=Native950ActionBar.ability(p,slot);
            if(a==null||Native950WeaponSpecials.generic(a)||Native950WeaponSpecials.owns(a)||Native950AbilityExpansion.offGlobal(a)||!Native950ActionBar.revolutionKind(p,a))continue;
            a=Native950AbilityExpansion.resolve(p,a);
            if(!eligible(p,a)||remaining(p,a)>0||Native950AbilityExpansion.adrenalineRefusal(p,a)!=null)continue;
            if(gearRefusal(p,a,loadout)!=null)continue;
            if(Native950AbilityExpansion.self(a)){castSelf(p,s,a,true,Native950ActionBar.FACE,Native950ActionBar.FIRST_USE+Native950ActionBar.STRIDE*slot,-1);return;}
            s.pending=new Pending(p,a,target,true,Native950ActionBar.FACE,Native950ActionBar.FIRST_USE+Native950ActionBar.STRIDE*slot);return;
        }
    }
    /** Called only after the combat engine has rechecked access, reach and both actor identities. */
    static Strike consume(Player p,NPC target,Native950MeleeCombat.Loadout gear,Native950NpcCombatProfile profile,Native950MeleeCombat.Rolls rolls){
        State s=state(p);Pending q=s==null?null:s.pending;if(q==null||s.channel!=null)return null;
        Ability a=Native950AbilityExpansion.resolve(p,q.ability);
        Native950AbilityLoadout loadout=Native950AbilityExpansion.basic(a)?Native950AbilityLoadout.basic(p,gear,profile,Native950CombatPrayer.npcDefenceLevel(target,profile.defenceLevel)):Native950AbilityLoadout.of(p,gear,profile,Native950CombatPrayer.npcDefenceLevel(target,profile.defenceLevel));
        if(!ready(p,s,q.bar,a.book,q.face)||!classicAllowed(p,a,q.bar,q.face,q.component)||q.target!=target||Native950Abilities.clock(p)>q.expires||!q.equipment(p)||!eligible(p,a)
                ||gearRefusal(p,a,loadout)!=null){s.pending=null;return null;}
        // An authenticated bar request survives its own cooldown. No charge, adrenaline,
        // ammunition or presentation is consumed until both gates open.
        if(remaining(p,a)>0||Native950Abilities.globalBlocked(p)||Native950AbilityExpansion.adrenalineRefusal(p,a)!=null)return null;
        s.pending=null;
        // A ranged ability still fires a shot: refuse it rather than spend the cooldown on an unpayable swing.
        if(gear.costRefusal(p)!=null)return null;
        if(loadout==null)return null;
        loadout=loadout.against(target);
        int sequence=Native950MeleeSpecialPresentation.sequence(a);
        if(sequence<0)sequence=Native950AbilityExpansion.basic(a)?gear.attackAnimation:a.book==29?Native950NecromancyAbilityExpansion.animation(p,a):animation(a,loadout.animationKey);
        if(sequence<0&&a.book!=29&&!Native950WeaponSpecials.owns(a))return null;
        if(loadout.style==Native950CombatStyles.MAGIC&&!Native950CombatRuneCost.pay(p,loadout.spell,rolls))return null;
        if(!Native950AbilityExpansion.spendCost(p,a))return null;
        Native950EkZekKil.prepare(p,target,a);
        if(Native950MeleeCombat.dot(a))Native950InternalArmour.hit(p);
        if(!Native950AbilityExpansion.basic(a)&&Native950Ingenuity.consume(p))loadout=loadout.withIngenuity();
        double base=loadout.base,chance=loadout.chance;
        // Berserk multiplies every melee ability hit of this strike, bleeds and burns excepted.
        double flankingMultiplier=Native950InventionCombatPerks.flankingMultiplier(p,a,target);
        double commonMultiplier=Native950AbilityExpansion.multiplier(p,a,target);
        double passage=Native950MeleeAbilityModifiers.takeNextAttackMultiplier(p,target,a.style());
        double abilityMultiplier=commonMultiplier*passage;
        double secondaryPrayer=(a.book==1&&a.row==8)?commonMultiplier:loadout.prayer*berserkMultiplier(p,a)*commonMultiplier;
        double prayer=secondaryPrayer*passage;
        int strength=loadout.critLevel;
        // Eclipsed Soul (RS3 wiki) "increases critical strike chance by 4%"; zero without it.
        double ringCriticalChance=Native950CombatRings.criticalChance(p,target);
        double ordinaryCrit=.10+Native950EclipsedSoul.criticalBonus(p)+Native950RangedMagicEquipment.criticalChance(p,a.style())+ringCriticalChance;
        double critChance=(s.furyCrit&&s.furyStyle==a.style()?0.35:0.10)+Native950EclipsedSoul.criticalBonus(p)+Native950AbilityExpansion.criticalBonus(p,a)+ringCriticalChance;
        if(s.furyCrit&&s.furyStyle==a.style()){s.furyCrit=false;s.furyStyle=-1;}
        // A channelled row may spend four Bloodlust stacks for its empowered window (Flurry, Assault).
        int visual=Native950ActionBar.visualStructure(p,a);
        boolean empowered=a.channelled()&&a.stackCost>0&&s.bloodlust>=a.stackCost;
        if(empowered)setBloodlust(p,s,s.bloodlust-a.stackCost);
        int damage;int[] extra=null;boolean[] extraCritical=null;int firstHitCriticals=-1;
        Native950EclipsedSoul.takeCriticals();
        Integer custom=Native950AbilityExpansion.primaryDamage(p,a,target,loadout,prayer,critChance,rolls);
        if(custom!=null)damage=custom;
        else switch(a.effect){
            case CHANNEL:
                damage=channelHit(p,a,base,chance,prayer,critChance,strength,empowered,rolls,target,loadout.precise);break;
            case EXECUTE:
                damage=hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),critChance,strength,a.minPercent,a.maxPercent,
                        target.getMaxHitpoints()>0&&(long)target.getHitpoints()*2<target.getMaxHitpoints()?2.5:1,prayer,rolls.round(),loadout.precise,loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0);break;
            case DUAL_SPLIT:
                if(loadout.dualWield){damage=hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),critChance,strength,a.min2,a.max2,1,prayer,rolls.round(),loadout.precise,loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0);
                    firstHitCriticals=Native950EclipsedSoul.pendingCriticals();
                    extra=new int[]{hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),ordinaryCrit,strength,a.min2,a.max2,1,prayer,rolls.round(),loadout.precise,loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0)};
                    extraCritical=new boolean[]{Native950EclipsedSoul.pendingCriticals()>firstHitCriticals};}
                else damage=hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),critChance,strength,a.minPercent,a.maxPercent,1,prayer,rolls.round(),loadout.precise,loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0);
                break;
            case MULTI_HIT: {
                damage=hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),critChance,strength,a.minPercent,a.maxPercent,1,prayer,rolls.round(),loadout.precise,loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0);
                firstHitCriticals=Native950EclipsedSoul.pendingCriticals();
                extra=new int[Math.max(0,a.effectHits-1)];
                extraCritical=new boolean[extra.length];
                for(int i=0;i<extra.length;i++){int before=Native950EclipsedSoul.pendingCriticals();extra[i]=hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),ordinaryCrit,strength,a.minPercent,a.maxPercent,1,prayer,rolls.round(),loadout.precise,loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0);extraCritical[i]=Native950EclipsedSoul.pendingCriticals()>before;}
                break;
            }
            case CONE:
                // Dragon Breath "will also deal 1.25x increased damage to targets currently affected by Combust".
                damage=hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),critChance,strength,a.minPercent,a.maxPercent,burning(p,target)?1.25:1,prayer,rolls.round(),loadout.precise,loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0);break;
            case BLEED: case BURN: damage=bleedHit(base,rolls.unit(),a,rolls.round());break;
            default: damage=hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),critChance,strength,a.minPercent,a.maxPercent,1,prayer,rolls.round(),loadout.precise,loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0);
        }
        int primaryCriticals=Native950EclipsedSoul.takeCriticals();
        int cooldown=Native950AbilityExpansion.cooldown(p,a);
        Native950AbilityExpansion.pay(p,a);
        Native950AbilityExpansion.activated(p,a,target);
        Native950NecromancyRings.cast(p,gear.style(),rolls); // NECROFEATURES: Occultist's ring Infliction
        if(!a.channelled()&&!Native950RangedMagicAbilityExpansion.suppressPrimaryHit(a))Native950AbilityExpansion.critical(p,a.style(),primaryCriticals);
        if(a.book==1&&a.row==8)cooldown=Native950AbilityExpansion.cooldown(p,a);
        if(a.book==1&&a.row==OVERPOWER&&berserk(p)>0)cooldown=BERSERK_OVERPOWER_COOLDOWN;
        Native950AbilityCharges.cast(p,a,cooldown);setCooldown(p,a,cooldown);Native950ActionBar.started(p,a,visual,cooldown);
        if(a.bloodlust>0)setBloodlust(p,s,s.bloodlust+bloodlustGain(p,a));
        if(a.effect==Effect.CRIT_NEXT){s.furyCrit=true;s.furyStyle=a.style();}
        boolean detached=Native950MeleeAbilityExpansion.consumeBargeChannel(p,a);
        if(a.channelled()){
            long clock=Native950Abilities.clock(p);
            s.channel=new Channelled(p,a,target,base,chance,loadout.prayer*berserkMultiplier(p,a),ordinaryCrit-ringCriticalChance,strength,loadout,empowered,
                    a.channelHits,clock+1,clock+a.channelTicks()+1);
            // Current Wiki: cast0 -> Assault1/3/5/7; Flurry1..8. Preserve the first
            // roll's one-use bonuses, but neither damage nor critical procs occur at cast0.
            s.channel.firstPending=true;s.channel.firstDamage=damage;s.channel.firstCritical=primaryCriticals>0;
            s.channel.firstAreaPrayer=secondaryPrayer;s.channel.visualStruct=visual;s.channel.animation=sequence;
            if(detached){s.detached.add(s.channel);s.channel=null;}
            else Native950ChannelBar.start(p,a,visual,a.channelTicks()+1);
        }
        Native950Abilities.startGlobal(p);Native950Abilities.combatMark(p);
        Native950ActionBar.cooldownChanged(p);
        Strike result=new Strike(a,a.channelled()?0:damage,sequence,extra,(a.book==1&&a.row==8)?base*abilityMultiplier:base,chance,prayer,a.book==1?ordinaryCrit:critChance,strength,loadout);result.ringCriticalChance=ringCriticalChance;result.visualStruct=visual;result.secondaryPrayer=secondaryPrayer;result.detached=detached;result.critical=!a.channelled()&&(firstHitCriticals>=0?firstHitCriticals:primaryCriticals)>0;result.extraCritical=extraCritical;result.flankingMultiplier=flankingMultiplier;
        if(Native950AbilityExpansion.basic(a)){result.basicWindowBonus=Native950RangedMagicAbilityExpansion.basicWindowBonus(p,a.style());result.basicDamageMultiplier=Native950RangedMagicAbilityExpansion.bloodTitheMultiplier(p,a.style());}
        result.originalPrimary=target;
        return result;
    }
    /** After the primary hit landed: same-target extra hits, stun/bind, bleed schedule, area/chain/cone hits, Bloodlust spend. */
    static void afterStrike(Player p,NPC npc,Strike strike,int actual,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        State s=state(p);if(s==null)return;Ability a=strike.ability;
        if(a.channelled())return; // The first scheduled hit owns impact, status and area effects.
        if(!Native950AbilityExpansion.suppressPrimaryHit(a))Native950AbilityPresentation.impact(p,a,npc,strike.animation,strike.visualStruct);
        Native950MeleeAbilityModifiers.onHit(p,npc,a,actual);
        Native950EclipsedSoul.takeCriticals();
        Hit.HitLook look=strike.loadout.look();int style=strike.loadout.style;
        if(Native950AbilityExpansion.afterStrike(p,npc,strike,actual,combat,rolls)){Native950AbilityExpansion.critical(p,a.style(),Native950EclipsedSoul.takeCriticals());return;}
        if(strike.extra!=null)for(int i=0;i<strike.extra.length;i++)combat.abilityHit(p,npc,strike.extra[i],true,look,style,a,strike.extraCritical!=null&&strike.extraCritical[i],strike.loadout.spell);
        switch(a.effect){
            case CHANNEL: {
                // Flurry "stuns and binds the target for 6 ticks"; Assault carries neither.
                if(a.effectTicks>0)Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.STUN,a.effectTicks);
                if(a.effectTicks2>0)Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.BIND,a.effectTicks2);
                boolean empowered=s.channel!=null&&s.channel.empowered;
                if(!npc.isDead()&&!strike.detached)channelArea(p,npc,a,strike.base,strike.chance,strike.secondaryPrayer,strike.critChance,
                        strike.strength,empowered,look,style,combat,rolls,strike.loadout==null?0:strike.loadout.precise,strike.loadout!=null&&strike.loadout.ingenuity,strike.loadout==null?null:strike.loadout.spell);
                if(npc.isDead())endChannel(p,s);
                break;
            }
            case STUN_BIND: if(strike.flankingMultiplier<=1) /* BIG8P2 invention: Flanking removes the stun */ Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.STUN,a.effectTicks);Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.BIND,a.effectTicks2);break;
            case BIND: Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.BIND,a.effectTicks);break;
            case BLEED:
                heal(p,actual);
                s.bleeds.add(new Bleed(p,a,npc,strike.base,-1,style,look,a.effectHits-1,Native950Abilities.clock(p)+a.effectTicks));break;
            case BURN:
                // "The percentage is decided on the first hit, and each subsequent hit will deal the
                // same damage as the first" (Combust). No healing.
                s.bleeds.add(new Bleed(p,a,npc,strike.base,strike.damage,style,look,a.effectHits-1,Native950Abilities.clock(p)+a.effectTicks));break;
            case AREA: {
                List<NPC> targets=combat.areaTargets(p,npc,a.effectHits);int struck=0;
                for(NPC t:targets){secondaryHit(p,t,strike,t==npc,a.min2,a.max2,1,t==npc?strike.prayer:strike.secondaryPrayer,combat,rolls);struck++;}
                if(s.bloodlust>=BLOODLUST_STACKS){setBloodlust(p,s,s.bloodlust-BLOODLUST_STACKS);for(NPC t:targets)if(!t.isDead())secondaryHit(p,t,strike,t==npc,a.min3,a.max3,1,t==npc?strike.prayer:strike.secondaryPrayer,combat,rolls);}
                Long until=s.cooldowns.get(key(a));if(until!=null)s.cooldowns.put(key(a),Math.max(Native950Abilities.clock(p),until-5L*struck));
                Native950ActionBar.cooldownChanged(p);
                break;
            }
            case CHAIN: {
                // Ricochet: the target plus up to effectHits creatures within radius tiles OF THE TARGET;
                // every secondary that cannot be found adds one more min3-max3 hit on the target instead.
                List<NPC> targets=combat.chainTargets(p,npc,a.effectHits,a.radius);
                for(NPC t:targets)if(t!=npc)secondaryHit(p,t,strike,false,a.minPercent,a.maxPercent,1,strike.secondaryPrayer,combat,rolls);
                for(int missing=targets.size()-1;missing<a.effectHits;missing++)
                    secondaryHit(p,npc,strike,true,a.min3,a.max3,1,strike.prayer,combat,rolls);
                break;
            }
            case CONE: {
                // Dragon Breath: the target plus up to effectHits creatures in a 3x3 around the target.
                List<NPC> targets=combat.chainTargets(p,npc,a.effectHits,a.radius);
                for(NPC t:targets)if(t!=npc)secondaryHit(p,t,strike,false,a.minPercent,a.maxPercent,burning(p,t)?1.25:1,strike.secondaryPrayer,combat,rolls);
                break;
            }
            default: break;
        }
        Native950AbilityExpansion.critical(p,a.style(),Native950EclipsedSoul.takeCriticals());
    }
    /** One hit of a channelled ability, with the Bloodlust-empowered window or missing-life bonus applied. */
    private static int channelHit(Player p,Ability a,double base,double chance,double prayer,double critChance,int strength,
            boolean empowered,Native950MeleeCombat.Rolls rolls,NPC target,double precise){
        int min=a.minPercent,max=a.maxPercent;double multiplier=1;
        if(empowered){
            if(a.min2>0){min=a.min2;max=a.max2;}
            else multiplier=empoweredMultiplier(a,target==null?0:target.getHitpoints(),target==null?0:target.getMaxHitpoints());
        }
        return hit(p,target,a.style(),base,chance,rolls.unit(),rolls.unit(),critChance,strength,min,max,multiplier,prayer,rolls.round(),precise);
    }
    private static int secondaryHit(Player p,NPC target,Strike strike,boolean main,int min,int max,double multiplier,double prayer,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        int before=Native950EclipsedSoul.pendingCriticals();
        int amount=hit(p,target,strike.loadout.style,strike.base,strike.hitChance(combat,p,target),rolls.unit(),rolls.unit(),strike.critChance-strike.ringCriticalChance+Native950CombatRings.criticalChance(p,target),strike.strength,min,max,multiplier,prayer,rolls.round(),strike.loadout.precise,strike.loadout.surgingStorm?Native950RangedMagicWeaponSpecials.criticalDamageRoll(true,rolls.unit()):0);
        return combat.abilityHit(p,target,amount,main,strike.loadout.look(),strike.loadout.style,strike.ability,Native950EclipsedSoul.pendingCriticals()>before,strike.loadout.spell);
    }
    /** "Deals 1% increased damage for each 1% Life Points the target is missing, up to 65%" (Flurry). */
    static double empoweredMultiplier(Ability a,int hitpoints,int maxHitpoints){
        if(a.missingLifeBonus<=0||maxHitpoints<=0)return 1.0;
        long missing=(long)(maxHitpoints-hitpoints)*100/maxHitpoints;
        return 1.0+Math.max(0,Math.min(a.missingLifeBonus,missing))/100.0;
    }
    /** Flurry's own hit "to up to 8 enemies within 1 tile of you": every channel hit paints the area too. */
    private static void channelArea(Player p,NPC npc,Ability a,double base,double chance,double prayer,double critChance,
            int strength,boolean empowered,Hit.HitLook look,int style,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls,double precise,boolean ingenuity,Native950Magic.Spell spell){
        if(a.areaExtra<=0)return;
        for(NPC t:combat.areaTargets(p,npc,a.areaExtra))if(t!=npc){
            int before=Native950EclipsedSoul.pendingCriticals();
            int amount=channelHit(p,a,base,ingenuity?1:combat.hitChance(p,t,chance),prayer,critChance+Native950CombatRings.criticalChance(p,t),strength,empowered,rolls,t,precise);
            combat.abilityHit(p,t,amount,false,look,style,a,Native950EclipsedSoul.pendingCriticals()>before,spell);
        }
    }
    /**
     * One combat phase of a channelled ability: the due hit on the creature the channel is aimed at,
     * plus its area hits. "If Flurry kills its initial target before the ability is finished,
     * surrounding targets will no longer take damage from the rest of the combo attack."
     */
    static void tickChannel(Player p,NPC npc,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        State s=state(p);if(s==null||s.channel==null)return;
        Channelled ch=s.channel;if(ch.target!=npc)return;
        if(npc.isDead()||npc.hasFinished()||!live(p,s)||!ch.life.matches(combat)||!combat.abilityReach(p,npc)){endChannel(p,s);return;}
        if(Native950Abilities.clock(p)<ch.next)return;
        Ability a=ch.ability;Hit.HitLook look=ch.loadout.look();int style=ch.loadout.style;
        Native950EclipsedSoul.takeCriticals();boolean first=ch.firstPending;ch.firstPending=false;
        int amount=first?ch.firstDamage:channelHit(p,a,ch.base,ch.chance,ch.prayer,ch.critChance+Native950CombatRings.criticalChance(p,npc),ch.strength,ch.empowered,rolls,npc,ch.loadout.precise);
        boolean critical=first?ch.firstCritical:Native950EclipsedSoul.pendingCriticals()>0;
        if(first&&critical)Native950EclipsedSoul.noteCritical();
        int actual=combat.abilityHit(p,npc,amount,true,look,style,a,critical,ch.loadout.spell);
        Native950ChannelBar.pulse(p);
        Native950AbilityPresentation.impact(p,a,npc,ch.animation,ch.visualStruct);
        if(first){if(a.effectTicks>0)Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.STUN,a.effectTicks);
            if(a.effectTicks2>0)Native950BossCombat.applyStatus(p,npc,Native950BossFight.StatusKind.BIND,a.effectTicks2);}
        if(!npc.isDead())channelArea(p,npc,a,ch.base,ch.chance,first?ch.firstAreaPrayer:ch.prayer,ch.critChance,ch.strength,ch.empowered,look,style,combat,rolls,ch.loadout.precise,ch.loadout.ingenuity,ch.loadout.spell);
        // "Each attack" extends Greater Flurry's Berserk once; immunity is not stated
        // as an exception. This intentionally does not multiply the extension by area targets.
        Native950MeleeAbilityExpansion.channelIteration(p,a);
        Native950AbilityExpansion.critical(p,a.style(),Native950EclipsedSoul.takeCriticals());
        ch.hitsLeft--;ch.next=Native950Abilities.clock(p)+a.channelInterval;
        if(ch.hitsLeft<=0)endChannel(p,s,Native950ChannelBar.COMPLETE);else if(npc.isDead())endChannel(p,s);
    }
    /** Greater Barge releases the channel without turning its damage into an unboostable bleed. */
    static void tickDetached(Player p,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        State s=state(p);if(s==null||s.detached.isEmpty())return;long clock=Native950Abilities.clock(p);
        for(Channelled ch:new ArrayList<>(s.detached)){
            if(ch.hitsLeft<=0||!live(p,s)||ch.target.isDead()||ch.target.hasFinished()||!ch.life.matches(combat)||ch.target.getPlane()!=p.getPlane()||clock>ch.expires){s.detached.remove(ch);continue;}
            if(clock<ch.next)continue;Native950AbilityLoadout l=combat.abilityLoadout(p,ch.target);
            if(l!=null&&l.style==Native950CombatStyles.MELEE){
                Native950EclipsedSoul.takeCriticals();
                boolean first=ch.firstPending;ch.firstPending=false;
                int amount=first?ch.firstDamage:channelHit(p,ch.ability,l.base,l.chance,l.prayer*berserkMultiplier(p,ch.ability),.10+Native950EclipsedSoul.criticalBonus(p)+Native950CombatRings.criticalChance(p,ch.target),l.critLevel,ch.empowered,rolls,ch.target,l.precise);
                boolean critical=first?ch.firstCritical:Native950EclipsedSoul.pendingCriticals()>0;
                if(first&&critical)Native950EclipsedSoul.noteCritical();
                int actual=combat.abilityHit(p,ch.target,amount,false,l.look(),l.style,ch.ability,critical,l.spell);
                Native950AbilityPresentation.impact(p,ch.ability,ch.target,ch.animation,ch.visualStruct);
                if(first){if(ch.ability.effectTicks>0)Native950BossCombat.applyStatus(p,ch.target,Native950BossFight.StatusKind.STUN,ch.ability.effectTicks);
                    if(ch.ability.effectTicks2>0)Native950BossCombat.applyStatus(p,ch.target,Native950BossFight.StatusKind.BIND,ch.ability.effectTicks2);}
                Native950MeleeAbilityExpansion.channelIteration(p,ch.ability);
                Native950AbilityExpansion.critical(p,l.style,Native950EclipsedSoul.takeCriticals());
            }
            ch.next=clock+ch.ability.channelInterval;if(--ch.hitsLeft<=0)s.detached.remove(ch);
        }
    }
    /** One combat phase: every due damage-over-time hit on this creature lands through the engine's hit path. */
    static void tickBleeds(Player p,NPC npc,Native950MeleeCombat combat,Native950MeleeCombat.Rolls rolls){
        State s=state(p);if(s==null||s.bleeds.isEmpty())return;long clock=Native950Abilities.clock(p);
        for(Iterator<Bleed> it=s.bleeds.iterator();it.hasNext();){
            Bleed b=it.next();if(b.target!=npc||clock<b.next)continue;
            if(npc.isDead()||!live(p,s)||b.hitsLeft<=0||!b.life.matches(combat)){it.remove();continue;}
            int damage=b.fixed>=0?b.fixed:bleedHit(b.base,rolls.unit(),b.ability,rolls.round());
            int actual=combat.abilityDotHit(p,npc,damage,true,b.look,b.style,b.ability);
            if(b.ability.effect==Effect.BLEED)heal(p,actual);
            b.hitsLeft--;b.next=clock+b.ability.effectTicks;
            if(b.hitsLeft<=0)it.remove();
        }
    }
    /** Dismember heals 4% of the damage it deals; the engine's ten-life-point units round down. */
    private static void heal(Player p,int engineDamage){int amount=engineDamage*4/100;if(amount>0)Native950DefensiveAbilities.heal(p,amount);}
    static final class Strike {
        boolean detached,critical;boolean[] extraCritical;
        int visualStruct;
        NPC originalPrimary;
        /** Accepted Magic basic window and manual-only base bonus, retained for Ancient area hits. */
        int basicWindowBonus;
        double basicDamageMultiplier=1;
        /** Target-specific ring chance already included in critChance; replace it on secondary targets. */
        double ringCriticalChance;
        double flankingMultiplier=1;
        double hitChance(Native950MeleeCombat combat,Player player,NPC target){return loadout==null?combat.hitChance(player,target,chance):combat.hitChance(player,target,loadout);}
        /** Common cast bonuses without Passage's marked-target-only multiplier. */ double secondaryPrayer;
        final Ability ability;final int damage,animation,strength;final int[] extra;final double base,chance,prayer,critChance;
        final Native950AbilityLoadout loadout;
        Strike(Ability ability,int damage,int animation,int[] extra,double base,double chance,double prayer,double critChance,int strength,Native950AbilityLoadout loadout){
            this.ability=ability;this.visualStruct=ability.struct;this.damage=damage;this.animation=animation;this.extra=extra;this.base=base;this.chance=chance;this.prayer=prayer;this.secondaryPrayer=prayer;this.critChance=critChance;this.strength=strength;this.loadout=loadout;}
    }
    static double scaledLevel(int level){return 145.0*Math.log1p(0.6*Math.max(0,level)/145.0)/Math.log(1.6);}
    /** Current2026 ability formula, in client life points; engine HP conversion happens once at the end.
     * {@code cap} is the style's own tier cap: the level for melee, the ammunition tier for ranged and
     * the spell tier for magic (Ability damage). */
    static double baseDamage(int level,int mainTier,int offTier,boolean twoHanded,double bonus,int cap){
        double f=scaledLevel(level);double main=Math.floor(2.5*f)+Math.floor(9.6*Math.min(mainTier,cap)+bonus);
        // r6 combatmath: the wiki's AD_2h floors the weapon term ONCE, floor(14.4 min(t,c) + 1.5 b); the
        // old split floor(9.6..)+floor(4.8..) lost up to one LP (Bronze 2h at Strength 1: 17, wiki 18).
        if(twoHanded)return Math.floor(2.5*f)+Math.floor(1.25*f)+Math.floor(14.4*Math.min(mainTier,cap)+1.5*bonus);
        if(offTier>0)return main+Math.floor(0.5*(Math.floor(2.5*f)+Math.floor(9.6*Math.min(offTier,cap)+bonus)));
        return main;
    }
    /** The melee form: the cap is the Strength level itself (Ability damage, Melee tab). */
    static double baseDamage(int strength,int mainTier,int offTier,boolean twoHanded,double bonus){
        return baseDamage(strength,mainTier,offTier,twoHanded,bonus,strength);
    }
    static double criticalMultiplier(int baseStrength){return 1.0+(baseStrength<20?10:Math.min(50,5+5*(baseStrength/10)))/100.0;}
    /** Punish's window (110-130%, 2.5x strictly below half); the general form is {@link #hit}. */
    static int damage(double base,double chance,double roll,double crit,int strength,int hp,int maximum,double prayer){
        return hit(base,chance,roll,crit,0.1,strength,110,130,maximum>0&&(long)hp*2<maximum?2.5:1,prayer);
    }
    /** One ability hit in engine units: window x damage potential x prayer x multiplier, critical at the given chance. */
    static int hit(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer){
        return hit(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,1.0);
    }
    /** r6 combatmath: the same hit rolled in life points and rounded to engine HP with {@code round}
     * ({@link Native950CombatUnits#engine}), so the expected damage is exact instead of floored to 10 LP. */
    static int hit(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double round){
        return hit(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,round,0);
    }
    private static int hit(Player p,NPC target,int style,double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double round,double precise){
        return hit(p,target,style,base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,round,precise,0);
    }
    private static int hit(Player p,NPC target,int style,double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double round,double precise,double surgingStorm){
        return hit(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,round,Native950Hexes.criticalDamageBonus(target,style)+Native950RangedMagicAbilityExpansion.criticalDamageBonus(p,style)+Native950CombatRings.criticalDamage(p,target)+surgingStorm,precise,Native950PernixCombat.maxWindowBonus(p,target,style,max));
    }
    /** Critical damage bonuses are additive to the critical multiplier, before the cap and engine rounding. */
    static int hit(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double round,double criticalDamageBonus){
        return hit(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,round,criticalDamageBonus,0);
    }
    static int hit(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double round,double criticalDamageBonus,double precise){
        return Native950CombatUnits.engine(uncappedHitLifePoints(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,criticalDamageBonus,precise),round);
    }
    static int hit(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double round,double criticalDamageBonus,double precise,double maxWindowBonus){
        return Native950CombatUnits.engine(uncappedHitLifePoints(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,criticalDamageBonus,precise,maxWindowBonus),round);
    }
    /** The hit in life points, before the engine-unit rounding (capped at 30,000 LP like before). */
    static double hitLifePoints(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer){
        return hitLifePoints(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,0);
    }
    static double hitLifePoints(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double criticalDamageBonus){
        return hitLifePoints(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,criticalDamageBonus,0);
    }
    static double hitLifePoints(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double criticalDamageBonus,double precise){
        return Math.min(30000,uncappedHitLifePoints(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,criticalDamageBonus,precise));
    }
    /** Preserve the pre-cap personal roll for Soul Split and Healing Blade; the target pipeline caps the actual hit. */
    static double uncappedHitLifePoints(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double criticalDamageBonus,double precise){
        return uncappedHitLifePoints(base,chance,roll,crit,critChance,strength,min,max,multiplier,prayer,criticalDamageBonus,precise,0);
    }
    static double uncappedHitLifePoints(double base,double chance,double roll,double crit,double critChance,int strength,int min,int max,double multiplier,double prayer,double criticalDamageBonus,double precise,double maxWindowBonus){
        double potential=Native950MeleeFormulas.damagePotential(chance);
        if(potential<=0)return 0;
        double low=Native950InventionCombatPerks.preciseMinimum(min,max,precise);
        double value=base*((low+(max+Math.max(0,maxWindowBonus)-low)*Math.max(0,Math.min(1,roll)))/100.0)*potential*prayer;
        if(multiplier!=1)value*=multiplier;
        if(crit>=0&&crit<critChance){value*=criticalMultiplier(strength)+criticalDamageBonus;Native950EclipsedSoul.noteCritical();}
        return Math.max(0,value);
    }
    /** Damage-over-time hits always land: the window of ability damage, without potential, critical or prayer. */
    static int bleedHit(double base,double roll,Ability a){return bleedHit(base,roll,a,1.0);}
    /** r6 combatmath: the same in life points, rounded to engine HP with {@code round} (expected value exact). */
    static int bleedHit(double base,double roll,Ability a,double round){return Native950CombatUnits.engine(Math.max(0,base*a.window(roll)),round);}
    static int animation(int profile){return animation(Native950AbilityBook.byRow(Native950AbilityBook.MELEE,PUNISH),profile);}
    /** The ability's own animation enum keyed by the weapon's combat profile (item param 686); authored default otherwise. */
    static int animation(Ability a,int profile){
        RS3ClientScriptMap map=RS3ClientScriptMap.getMap(a.animationEnum);
        int id=map.getIntValue(profile);return id>0&&Native950CombatStyles.sequence(id)?id:-1;
    }
    /** The wielded weapon's combat-profile struct (item param 686), or -1; the animation enum key. */
    static int weaponStruct(Player p){
        try{
            int weapon=p.getEquipment().getWeaponId();if(weapon<0)return -1;
            return Native950CacheItems.definition(weapon).getCSOpcode(686,-1);
        }catch(RuntimeException unavailable){return -1;}
    }
    /**
     * r6 combatmath: the melee equipment contract every melee row now uses (see {@link #gearRefusal}) - a wielded
     * weapon the cache-driven melee resolver accepts with a real weapon tier, plus unmodified worn items (no
     * charges, attributes or Invention data). It replaced the round-3 141-row plain-metal roster
     * (offensive-ability-equipment-950.tsv), which refused every other armour and weapon in the cache.
     */
    static boolean equipmentAllowed(Player p){
        int weapon=p.getEquipment().getWeaponId();
        Native950MeleeWeapons.Profile main=weapon<0?null:Native950MeleeWeapons.resolve(weapon);
        if(main==null||Native950MeleeFormulas.tierFromAccuracy(main.accuracy)<1)return false;
        for(int slot=0;slot<p.getEquipment().getItems().getSize();slot++)
            if(!unmodified(p.getEquipment().getItems().get(slot)))return false;
        return true;
    }
    public static synchronized void verify(){
        if(verifiedStore==Cache.STORE&&verifiedStore!=null)return;
        if(!Cache.isFlatReadOnly())throw new IllegalStateException("Offensive abilities require current950 cache");
        Native950AbilityBook.verify();
        Properties pins=new Properties();
        try(InputStream in=Native950OffensiveAbilities.class.getResourceAsStream("/native950/offensive-abilities-950.properties")){
            if(in==null)throw new IOException("Missing Punish pins");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] f=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(f[0])].getFile(Integer.parseInt(f[1]),Integer.parseInt(f[2]));
                StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!pins.getProperty(key).equals(hash.toString()))throw new IOException("Changed Punish asset "+key);
            }
            if(RS3ClientScriptMap.getMap(10147).getIntValue(PUNISH)!=14700||RS3ClientScriptMap.getMap(6727).getDefaultIntValue()!=18560)
                throw new IOException("Changed Punish identity/default animation");
        }catch(Exception failure){throw new IllegalStateException("Punish cache verification failed",failure);}
        verifiedStore=Cache.STORE;
    }
}
