package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;

/** Prayer effects shared by native auto-attacks; no legacy damage callbacks or effect packets. */
public final class Native950CombatPrayer {
    public static void prayerActivated(Player player){Native950AchievementCombat.prayerActivated(player);Native950LeaguesGlobal.prayed(player);}
    /** Session rules are checked by both normal and quick-prayer activation, before state changes. */
    public static String encounterRefusal(Player player) {
        if(Native950BossPlayer.prayerLockRemaining(player)>0)return "Your prayers have been disabled by the encounter.";
        Native950BossInstances.Session s=Native950BossInstances.of(player);
        if(Native950BDominionTower.restricted(player))return "You cannot use prayers in this Dominion Tower match.";
        return s==null?null:"dream-mentor-bosses".equals(s.key())?"You cannot use prayers in the Dream World.":"culinaromancer".equals(s.key())?"You cannot use prayers in the Culinaromancer's realm.":null;
    }

    private Native950CombatPrayer() { }

    /** Prayer accuracy/defence bonuses are extra levels, not percentages (Piety/Rigour/Augury). */
    public static int level(Player player, int skill) {
        int current=player.getSkills().getLevel(skill);
        int boosted=Math.max(1,current+(active(player)?player.getPrayer().getStatBonuses(skill):0));
        // Fortitude is the one prayer whose Defence bonus the wiki gives as a percentage (+15%).
        return skill==Skills.DEFENCE?Native950Fortitude.defence(player,boosted):boosted;
    }

    /** Current skill rating including Zealots' fractional prayer contribution; floor at the final sum. */
    public static double levelRating(Player player,int skill){
        return Native950MeleeFormulas.levelBonus(level(player,skill))+Native950Zealots.ratingExtra(player,skill);
    }
    public static int accuracy(Player player,int skill,int weaponAccuracy,double equipmentPenalty){
        return (int)Math.max(0,Math.floor(levelRating(player,skill)+Math.max(0,weaponAccuracy)-Math.max(0,equipmentPenalty)));
    }
    public static int armourRating(Player player,double wornArmour){
        return (int)Math.max(0,Math.floor(Math.max(0,wornArmour)+levelRating(player,Skills.DEFENCE)));
    }

    public static double damageMultiplier(Player player, int style) {
        if(Native950ArchaeologyRelicEffects.berserkersFury(player)>1.0)return Native950ArchaeologyRelicEffects.berserkersFury(player)*prayerDamageMultiplier(player,style); // BIG8P2 archaeology: Berserker's Fury relic (all styles)
        return prayerDamageMultiplier(player,style); // BIG8P2 archaeology: relic damage wrapper
    }
    private static double prayerDamageMultiplier(Player player, int style) { // BIG8P2 archaeology: the original body, unchanged
        // The legacy prayer contract uses melee=0, ranged=1, magic=2, and 3 for Combat.ALL_TYPE;
        // Native950CombatStyles gives Necromancy 3, so it takes its own accessor.
        if(!active(player))return 1.0;
        if(style==Native950CombatStyles.NECROMANCY)return 1.0+player.getPrayer().getNecromancyDamageMultiplier();
        return style>=0&&style<=2?1.0+player.getPrayer().getDamageMultiplier(style):1.0;
    }

    private static boolean active(Player player) {
        return player!=null&&player.getPrayer()!=null&&player.getPrayer().getPrayerpoints()>0
                &&player.getPrayer().hasPrayersOn();
    }

    /**
     * The normal-book prayer number that protects against {@code style}: 13/12/11 Protect from
     * Melee/Ranged/Magic, 24 Protect from Necromancy.
     */
    private static int protectionIndex(int style) {
        return style==Native950CombatStyles.MELEE?13:style==Native950CombatStyles.RANGED?12
                :style==Native950CombatStyles.MAGIC?11:style==Native950CombatStyles.NECROMANCY?Prayer.PROTECT_FROM_NECROMANCY:-1;
    }

    /**
     * The curse-book counterpart. Deflect Summoning/Magic/Ranged/Melee kept the normal book's
     * numbers, but Deflect Necromancy is curse 40, not Protect from Necromancy's normal 24.
     */
    private static int curseProtectionIndex(int style) {
        return style==Native950CombatStyles.NECROMANCY?Prayer.DEFLECT_NECROMANCY:protectionIndex(style);
    }

    public static boolean protecting(Player player, int style) {
        int index=protectionIndex(style),curse=curseProtectionIndex(style);
        return index>=0&&active(player)&&(player.getPrayer().usingPrayer(0,index)
                ||player.getPrayer().usingPrayer(1,curse));
    }

    /**
     * Ordinary PvM attacks lose 50% damage; encounter-specific exceptions require their own profile.
     * Fortitude's flat 3% damage reduction is taken after the protection prayer's half, which is the
     * order the RS3 wiki's damage-reduction page gives.
     */
    public static int incoming(Player player, int style, int damage) {
        return Native950DgRingCombat.reduce(player,Native950Fortitude.reduce(player,protectionOnly(player,style,damage)));
    }

    /** Protection alone; common NPC pipelines apply Fortitude/ring mitigation after defensive conversion. */
    static int protectionOnly(Player player,int style,int damage) {
        double protection=protecting(player,style)?Native950PrayerCombatEquipment.protectionReduction(player,.5,true):0;
        return (int)Math.floor(Math.max(0,damage)*(1-protection)+1e-9);
    }

    /**
     * Deflect curses (RS3 wiki "Deflect Melee/Magic/Ranged/Necromancy"; SKILLS11P2 decision: these four agree
     * against the family page "Deflection curses" ~60% / 10% of blocked): a 67% deflect chance, returning
     * 10% of incoming damage BEFORE reductions, and nothing when that would be under
     * ten life points. Engine units are ten life points, so the integer division is exactly that
     * threshold. No combat XP.
     */
    public static int reflected(Player player, int style, int damage, double roll) {
        int index=curseProtectionIndex(style);
        if(index<0||!active(player)||!player.getPrayer().usingPrayer(1,index)||roll>=DEFLECT_RATE)return 0;
        return Math.max(0,damage)/10;
    }

    public static final double DEFLECT_RATE=0.67;

    // ------------------------------------------------------------------ on-hit curse effects

    /** Stat indices shared with Prayer.buffs and Entity's prayer debuffs. */
    public static final int MELEE_LEVEL=Prayer.MELEE_LEVEL,MELEE_DAMAGE=Prayer.MELEE_DAMAGE,RANGE_LEVEL=Prayer.RANGE_LEVEL,
            RANGE_DAMAGE=Prayer.RANGE_DAMAGE,MAGIC_LEVEL=Prayer.MAGIC_LEVEL,MAGIC_DAMAGE=Prayer.MAGIC_DAMAGE,DEFENCE_LEVEL=Prayer.DEFENCE_LEVEL,
            NECROMANCY_LEVEL=Prayer.NECROMANCY_LEVEL,NECROMANCY_DAMAGE=Prayer.NECROMANCY_DAMAGE;
    /** Engine curse numbers (Native950PrayerSlots maps the 950 catalogue rows onto them). */
    static final int SAP_MELEE_ATTACK=1,SAP_RANGED_ATTACK=2,SAP_RANGED_STRENGTH=3,SAP_MAGIC_ATTACK=4,SAP_MAGIC_STRENGTH=5,
            SAP_DEFENCE=7,SAP_MELEE_STRENGTH=8,LEECH_MELEE_ATTACK=14,LEECH_RANGED_ATTACK=15,LEECH_RANGED_STRENGTH=16,
            LEECH_MAGIC_ATTACK=17,LEECH_MAGIC_STRENGTH=18,LEECH_DEFENCE=19,LEECH_MELEE_STRENGTH=22,WRATH=27,SOUL_SPLIT=30,
            TURMOIL=32,ANGUISH=33,TORMENT=34,MALEVOLENCE=35,DESOLATION=36,AFFLICTION=37,
            SAP_NECROMANCY_ATTACK=Prayer.SAP_NECROMANCY_ATTACK,SAP_NECROMANCY_STRENGTH=Prayer.SAP_NECROMANCY_STRENGTH,
            LEECH_NECROMANCY_ATTACK=Prayer.LEECH_NECROMANCY_ATTACK,LEECH_NECROMANCY_STRENGTH=Prayer.LEECH_NECROMANCY_STRENGTH,
            SORROW=Prayer.SORROW,RUINATION=Prayer.RUINATION;
    static final int RETRIBUTION=14,REDEMPTION=15;
    /**
     * Drain table, wiki values per curse page: {engine curse, stat index, first drain, maximum}.
     * Saps: -2 to -6 levels, -3% to -9% damage (PvM). Leeches: -4 to -8 levels, -6% to -12% damage.
     * Turmoil/Anguish/Torment: -6 to -10 levels, -6 to -10 Defence, -9% to -15% damage.
     * Malevolence/Desolation/Affliction: the same with -8 to -12 Defence.
     */
    static final int[][] DRAINS={
        {SAP_MELEE_ATTACK,MELEE_LEVEL,2,6},{SAP_RANGED_ATTACK,RANGE_LEVEL,2,6},{SAP_RANGED_STRENGTH,RANGE_DAMAGE,3,9},
        {SAP_MAGIC_ATTACK,MAGIC_LEVEL,2,6},{SAP_MAGIC_STRENGTH,MAGIC_DAMAGE,3,9},{SAP_DEFENCE,DEFENCE_LEVEL,2,6},
        {SAP_MELEE_STRENGTH,MELEE_DAMAGE,3,9},
        {LEECH_MELEE_ATTACK,MELEE_LEVEL,4,8},{LEECH_RANGED_ATTACK,RANGE_LEVEL,4,8},{LEECH_RANGED_STRENGTH,RANGE_DAMAGE,6,12},
        {LEECH_MAGIC_ATTACK,MAGIC_LEVEL,4,8},{LEECH_MAGIC_STRENGTH,MAGIC_DAMAGE,6,12},{LEECH_DEFENCE,DEFENCE_LEVEL,4,8},
        {LEECH_MELEE_STRENGTH,MELEE_DAMAGE,6,12},
        {TURMOIL,MELEE_LEVEL,6,10},{TURMOIL,DEFENCE_LEVEL,6,10},{TURMOIL,MELEE_DAMAGE,9,15},
        {ANGUISH,RANGE_LEVEL,6,10},{ANGUISH,DEFENCE_LEVEL,6,10},{ANGUISH,RANGE_DAMAGE,9,15},
        {TORMENT,MAGIC_LEVEL,6,10},{TORMENT,DEFENCE_LEVEL,6,10},{TORMENT,MAGIC_DAMAGE,9,15},
        {MALEVOLENCE,MELEE_LEVEL,6,10},{MALEVOLENCE,DEFENCE_LEVEL,8,12},{MALEVOLENCE,MELEE_DAMAGE,9,15},
        {DESOLATION,RANGE_LEVEL,6,10},{DESOLATION,DEFENCE_LEVEL,8,12},{DESOLATION,RANGE_DAMAGE,9,15},
        {AFFLICTION,MAGIC_LEVEL,6,10},{AFFLICTION,DEFENCE_LEVEL,8,12},{AFFLICTION,MAGIC_DAMAGE,9,15},
        // The Necromancy rows, each from its own RS3 wiki page: "Sap Necromancy Attack" -2 to -6
        // levels, "Sap Necromancy Strength" -3% to -9% (PvM), "Leech Necromancy Attack" -4 to -8,
        // "Leech Necromancy Strength" -6% to -12% (PvM), "Sorrow" -6 to -10 Necromancy levels,
        // -6 to -10 Defence and -9% to -15% damage, "Ruination" the same with -8 to -12 Defence -
        // exactly how Malevolence differs from Turmoil.
        {SAP_NECROMANCY_ATTACK,NECROMANCY_LEVEL,2,6},{SAP_NECROMANCY_STRENGTH,NECROMANCY_DAMAGE,3,9},
        {LEECH_NECROMANCY_ATTACK,NECROMANCY_LEVEL,4,8},{LEECH_NECROMANCY_STRENGTH,NECROMANCY_DAMAGE,6,12},
        {SORROW,NECROMANCY_LEVEL,6,10},{SORROW,DEFENCE_LEVEL,6,10},{SORROW,NECROMANCY_DAMAGE,9,15},
        {RUINATION,NECROMANCY_LEVEL,6,10},{RUINATION,DEFENCE_LEVEL,8,12},{RUINATION,NECROMANCY_DAMAGE,9,15},
    };
    /**
     * Leech self-boosts: {engine curse, stat index, accumulated maximum}. Prayer.refreshStaticPrayerBuffs
     * already supplies the constant +2 (levels or percent) the wiki starts each leech at; the
     * accumulation below takes it to the wiki maximum (+5 levels, +8% damage).
     */
    static final int[][] LEECH_BOOSTS={
        {LEECH_MELEE_ATTACK,MELEE_LEVEL,3},{LEECH_RANGED_ATTACK,RANGE_LEVEL,3},{LEECH_RANGED_STRENGTH,RANGE_DAMAGE,6},
        {LEECH_MAGIC_ATTACK,MAGIC_LEVEL,3},{LEECH_MAGIC_STRENGTH,MAGIC_DAMAGE,6},{LEECH_DEFENCE,DEFENCE_LEVEL,3},
        {LEECH_MELEE_STRENGTH,MELEE_DAMAGE,6},
        // "Leech Necromancy Attack" +2 to +5 levels, "Leech Necromancy Strength" +2% to +8%.
        {LEECH_NECROMANCY_ATTACK,NECROMANCY_LEVEL,3},{LEECH_NECROMANCY_STRENGTH,NECROMANCY_DAMAGE,6},
    };
    private static final String SOUL_SPLIT_CARRY="native950.prayer.soulsplit.carry", REDEMPTION_READY="native950.prayer.redemption.ready";
    public static final long REDEMPTION_COOLDOWN=60000L;

    /**
     * A damaging native hit by the player on a creature: Soul Split heals, saps and leeches drain
     * the creature (one step per damaging hit - the retail rate is not published), leeches feed the
     * player's own accumulation, Turmoil-family curses drain three stats. Every effect is stat-only:
     * no 910 animation, graphic or projectile ids are sent for a native player.
     */
    public static void outgoing(Player player, com.rs.game.npc.NPC npc, int damage, int style, int targetHpBefore) {
        outgoing(player,npc,damage,style,targetHpBefore,damage);
    }

    /**
     * Personal hit damage before target reductions/caps is Soul Split's healing basis (Wiki Soul Split,
     * revision 37017356). Rejected attacks must not call this overload. Curse drains and Mending still
     * require actual damage; damage immunity can prevent those without preventing Soul Split healing.
     */
    public static void outgoing(Player player, com.rs.game.npc.NPC npc, int damage, int style, int targetHpBefore, int soulSplitDamage) {
        if(damage>0&&npc!=null)Native950RunecraftingMasterwork.mending(player,damage); // Masterworked Mending (masterwork weapons)
        if(npc==null||!active(player)||!player.getPrayer().isAncientCurses())return;
        Prayer prayer=player.getPrayer();
        if(soulSplitDamage>0&&prayer.usingPrayer(1,SOUL_SPLIT))soulSplit(player,npc,soulSplitDamage,targetHpBefore,style);
        if(damage<=0)return;
        for(int[] drain:DRAINS)if(prayer.usingPrayer(1,drain[0]))npc.increasePrayerDebuff(player,drain[1],drain[2],drain[3]);
        for(int[] boost:LEECH_BOOSTS)if(prayer.usingPrayer(1,boost[0]))prayer.addNativeLeechBoost(boost[1],boost[2]);
        prayer.refreshStaticPrayerBuffs();
    }

    /** Soul Split37017356 expressly includes armour spikes; no ordinary attack curse procs. */
    static void spikeSoulSplit(Player p,com.rs.game.npc.NPC n,int damage,int before){
        if(p!=null&&n!=null&&active(p)&&damage>0&&p.getPrayer().usingPrayer(1,SOUL_SPLIT))soulSplit(p,n,damage,before,Native950CombatStyles.MELEE);
    }

    /**
     * Soul Split (RS3 wiki): 10% of the damage dealt up to 2,000 life points, 5% of the next 2,000,
     * 1.25% beyond, never more than 25% of the target's current life points in one hit. Inputs
     * are life points (engine HP x 10). Returns whole life points.
     */
    public static int soulSplitLifePoints(int lifePointsDealt, int targetLifePointsBefore) {
        return soulSplitLifePoints(lifePointsDealt,targetLifePointsBefore,false);
    }
    /** Soul Split37017356: Classic heals10% without the two EoC diminishing-return bands. */
    public static int soulSplitLifePoints(int lifePointsDealt,int targetLifePointsBefore,boolean classic) {
        int d=Math.max(0,lifePointsDealt);
        double heal=classic?.10*d:0.10*Math.min(d,2000)+0.05*Math.max(0,Math.min(d,4000)-2000)+0.0125*Math.max(0,d-4000);
        return (int)Math.floor(Math.min(heal,Math.max(0,targetLifePointsBefore)*0.25));
    }

    /** Engine units are ten life points. Half-LP secondary healing is retained in the carried remainder. */
    private static void soulSplit(Player player, com.rs.game.npc.NPC npc, int damage, int targetHpBefore, int style) {
        // Onslaught37167706 suppresses healing AND Split Soul, including pre-existing DoTs.
        if(Native950Onslaught.active(player))return;
        int lifePoints=soulSplitLifePoints(damage*10,targetHpBefore*10,Native950ActionBar.classic(player));
        Native950MeleeCombat combat=player.getNative950Combat();
        boolean secondary=combat==null||combat.selectedTarget(player)!=npc;
        Object carried=player.getTemporaryAttributtes().get(SOUL_SPLIT_CARRY);
        double total=lifePoints*Native950PrayerCombatEquipment.soulSplitMultiplier(player)*(secondary?.5:1)+(carried instanceof Number?((Number)carried).doubleValue():0);
        int heal=(int)(total/10);
        player.getTemporaryAttributtes().put(SOUL_SPLIT_CARRY,total-heal*10);
        if(heal>0&&combat!=null&&style==Native950CombatStyles.NECROMANCY&&Native950NecromancyAbilityExpansion.redirectSoulSplit(player,npc,heal,combat))return;
        if(heal<=0||player.isDead()||player.getHitpoints()>=player.getMaxHitpoints())return;
        Native950DefensiveAbilities.heal(player,heal);
    }

    /** The creature's accuracy level for its own attack style after the player's drains. */
    public static int npcAccuracyLevel(com.rs.game.npc.NPC npc, int style, int level) {
        int index=style==Native950CombatStyles.MELEE?MELEE_LEVEL:style==Native950CombatStyles.RANGED?RANGE_LEVEL
                :style==Native950CombatStyles.MAGIC?MAGIC_LEVEL:style==Native950CombatStyles.NECROMANCY?NECROMANCY_LEVEL:-1;
        return index<0||npc==null?level:Math.max(1,level-npc.getPrayerDebuff(index));
    }

    /** The creature's Defence level after Sap/Leech Defence and the Turmoil family. */
    public static int npcDefenceLevel(com.rs.game.npc.NPC npc, int level) {
        return npc==null?level:Math.max(1,level-npc.getPrayerDebuff(DEFENCE_LEVEL)-Native950DgRingCombat.drained(npc));
    }

    /** The creature's damage after the percentage drains of its own style (at most the wiki's 15%). */
    public static int npcDamage(com.rs.game.npc.NPC npc, int style, int damage) {
        int index=style==Native950CombatStyles.MELEE?MELEE_DAMAGE:style==Native950CombatStyles.RANGED?RANGE_DAMAGE
                :style==Native950CombatStyles.MAGIC?MAGIC_DAMAGE:style==Native950CombatStyles.NECROMANCY?NECROMANCY_DAMAGE:-1;
        if(index<0||npc==null||damage<=0)return damage;
        int percent=Math.min(15,Math.max(0,npc.getPrayerDebuff(index)));
        return damage-damage*percent/100;
    }

    /**
     * Redemption (RS3 wiki): when a damaging hit leaves the player alive below 10% of their life
     * points, heals 25 x Prayer level life points and drains every prayer point; one minute cooldown.
     */
    public static boolean redemption(Player player, int damageTaken) { return redemption(player,damageTaken,com.rs.utils.Utils.currentTimeMillis()); }

    public static boolean redemption(Player player, int damageTaken, long now) {
        if(damageTaken<=0||player==null||player.isDead()||!active(player))return false;
        Prayer prayer=player.getPrayer();
        if(prayer.isAncientCurses()||!prayer.usingPrayer(0,REDEMPTION))return false;
        int maximum=player.getMaxHitpoints();
        if(maximum<=0||player.getHitpoints()*10>=maximum)return false;
        Object ready=player.getTemporaryAttributtes().get(REDEMPTION_READY);
        if(ready instanceof Long&&(Long)ready>now)return false;
        int heal=25*player.getSkills().getLevelForXp(Skills.PRAYER)/10;
        player.getTemporaryAttributtes().put(REDEMPTION_READY,now+REDEMPTION_COOLDOWN);
        if(heal>0)Native950DefensiveAbilities.heal(player,heal);
        prayer.drainPrayer();
        prayer.closeAllPrayers();
        player.sendMessage("Your Redemption prayer heals you, draining your prayer points.");
        return true;
    }

    /**
     * Retribution (3x3, up to 15 x Prayer level life points) and Wrath (5x5, up to 25 x) on the
     * player's death (RS3 wiki). Damage for one creature in engine units, 0 outside the area or
     * without the prayer; {@code unit} in [0,1) picks the roll.
     */
    public static int deathDamage(Player player, com.rs.game.npc.NPC npc, double unit) {
        if(player==null||npc==null||npc.isDead()||npc.hasFinished()||player.getPrayer()==null)return 0;
        Prayer prayer=player.getPrayer();
        boolean wrath=prayer.isAncientCurses()&&prayer.usingPrayer(1,WRATH);
        boolean retribution=!prayer.isAncientCurses()&&prayer.usingPrayer(0,RETRIBUTION);
        if(!wrath&&!retribution)return 0;
        if(!withinFootprint(player,npc,wrath?2:1))return 0;
        int maximumLife=(wrath?25:15)*player.getSkills().getLevelForXp(Skills.PRAYER);
        int maximum=maximumLife/10;
        return Math.min(maximum,(int)Math.floor(Math.max(0,Math.min(0.999999,unit))*(maximum+1)));
    }

    /**
     * The 3x3 / 5x5 area is measured to the nearest tile of the creature's footprint, not to its
     * south-west base tile: a size-3 creature standing east of the player is in reach (the wiki
     * records the Wrath "range checks when using the Wrath curse on large NPCs" correction).
     */
    static boolean withinFootprint(Player player, com.rs.game.npc.NPC npc, int radius) {
        if(player.getPlane()!=npc.getPlane())return false;
        int size=Math.max(1,npc.getSize());
        int dx=Math.max(0,Math.max(npc.getX()-player.getX(),player.getX()-(npc.getX()+size-1)));
        int dy=Math.max(0,Math.max(npc.getY()-player.getY(),player.getY()-(npc.getY()+size-1)));
        return dx<=radius&&dy<=radius;
    }

    /** Only the verified cache prayer-bonus parameter contributes; no 910 item-id assumptions. */
    public static int equipmentBonus(Player player) {
        int result=0;
        for(com.rs.game.item.Item item:player.getEquipment().getItems().getItems()) {
            if(item==null)continue;
            com.rs.cache.loaders.ItemDefinitions definition=Native950CacheItems.definition(item.getId());
            if(definition!=null&&definition.loaded)result+=definition.getCSOpcode(2946,0);
        }
        return result;
    }
}
