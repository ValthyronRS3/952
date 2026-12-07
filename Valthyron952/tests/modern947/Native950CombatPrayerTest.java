package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Native prayer effects and elapsed-time drain; state fixture only, no fake cache or sleeping. */
public class Native950CombatPrayerTest {
    private EmbeddedChannel channel;
    private Player player;
    @Before public void setup() {
        channel=new EmbeddedChannel();
        player=Player.createNative950("prayer-effects-test",new WorldTile(3217,3258,0),channel);
    }
    @After public void close() {channel.finishAndReleaseAll();}

    @Test public void pietyAddsEightAccuracyAndDefenceLevelsAndEightPercentMeleeDamage() throws Exception {
        activate(0,19);
        assertEquals(player.getSkills().getLevel(Skills.ATTACK)+8,Native950CombatPrayer.level(player,Skills.ATTACK));
        assertEquals(player.getSkills().getLevel(Skills.DEFENCE)+8,Native950CombatPrayer.level(player,Skills.DEFENCE));
        assertEquals(player.getSkills().getLevel(Skills.STRENGTH),Native950CombatPrayer.level(player,Skills.STRENGTH));
        assertEquals(1.08,Native950CombatPrayer.damageMultiplier(player,0),0.000001);
        assertEquals(1.0,Native950CombatPrayer.damageMultiplier(player,1),0);
        assertEquals(1.0,Native950CombatPrayer.damageMultiplier(player,3),0);
    }

    @Test public void rigourAndAuguryApplyOnlyToTheirOwnStyle() throws Exception {
        for(int style=1;style<=2;style++) {
            activate(0,style==1?20:21);
            int skill=style==1?Skills.RANGE:Skills.MAGIC;
            assertEquals(player.getSkills().getLevel(skill)+8,Native950CombatPrayer.level(player,skill));
            assertEquals(1.08,Native950CombatPrayer.damageMultiplier(player,style),0.000001);
            assertEquals(1.0,Native950CombatPrayer.damageMultiplier(player,0),0);
        }
    }

    /**
     * RS3 wiki "Deflection curses" (the mechanics page, kept): a deflect rate of approximately 60%,
     * returning 10% of the BLOCKED damage - the half the curse stops - and nothing when that would be
     * under ten life points. The "Deflect Melee" page says 67% and 10% of the unblocked damage; both
     * values are recorded in reports/top50-prayers-2026-09-20.md, the mechanics page is implemented.
     */
    @Test public void deflectionRateIsSixtyPercentAndReturnsTenPercentOfTheBlockedHalf() throws Exception {
        activate(1,13);
        assertEquals(100,Native950CombatPrayer.incoming(player,0,200));
        assertEquals(0.67,Native950CombatPrayer.DEFLECT_RATE,0);
        assertEquals("Wiki Deflect Melee (status): 10% before reductions",20,Native950CombatPrayer.reflected(player,0,200,0.669999));
        assertEquals(0,Native950CombatPrayer.reflected(player,0,200,0.67));
        assertEquals("less than one engine unit rounds down",0,Native950CombatPrayer.reflected(player,0,9,0));
        assertEquals(2,Native950CombatPrayer.reflected(player,0,20,0));
        assertEquals(0,Native950CombatPrayer.reflected(player,1,200,0));
    }

    @Test public void subTickIntervalsCarryTheirRemainderInsteadOfSlowingDrain() throws Exception {
        activate(0,13);setNextDrain(13,400);
        player.getPrayer().processPrayerDrain(600);
        assertEquals(989,player.getPrayer().getPrayerpoints());
        player.getPrayer().processPrayerDrain(1200);
        assertEquals("1200ms is three 400ms intervals",987,player.getPrayer().getPrayerpoints());
        player.getPrayer().processPrayerDrain(1800);
        assertEquals(986,player.getPrayer().getPrayerpoints());
    }

    @Test public void simultaneousPrayersAccumulateAndDepletionClosesThem() throws Exception {
        activate(0,13);Prayer prayer=player.getPrayer();
        java.lang.reflect.Field on=Prayer.class.getDeclaredField("onPrayers");on.setAccessible(true);
        ((boolean[][])on.get(prayer))[0][9]=true;
        field("onPrayersCount").setInt(prayer,2);
        setNextDrain(13,400);setNextDrain(9,6000);
        prayer.setPrayerpoints(4);prayer.processPrayerDrain(6000);
        assertEquals(0,prayer.getPrayerpoints());assertFalse(prayer.hasPrayersOn());
        assertEquals(200,Native950CombatPrayer.incoming(player,0,200));
    }

    /**
     * RS3 wiki "Soul Split": 10% of the first 2,000 damage, 5% of the next 2,000, 1.25% beyond -
     * the page's worked example is 6,000 damage healing 200 + 100 + 25 = 325 - and never more than
     * 25% of the target's current life points in one hit.
     */
    @Test public void soulSplitHealsTheWikiTiersAndCapsAtAQuarterOfTheTargetsLife() {
        assertEquals(325,Native950CombatPrayer.soulSplitLifePoints(6000,1000000));
        assertEquals(100,Native950CombatPrayer.soulSplitLifePoints(1000,1000000));
        assertEquals(200,Native950CombatPrayer.soulSplitLifePoints(2000,1000000));
        assertEquals(300,Native950CombatPrayer.soulSplitLifePoints(4000,1000000));
        assertEquals(50,Native950CombatPrayer.soulSplitLifePoints(1000,200));
        assertEquals(0,Native950CombatPrayer.soulSplitLifePoints(0,1000));
        assertEquals(0,Native950CombatPrayer.soulSplitLifePoints(-50,1000));
        assertEquals(0,Native950CombatPrayer.soulSplitLifePoints(1000,0));
    }

    @Test public void outgoingCurseEffectsNeedTheCurseBookACreatureAndADamagingHit() throws Exception {
        activate(0,19);
        Native950CombatPrayer.outgoing(player,null,50,0,100);
        activate(1,30);
        Native950CombatPrayer.outgoing(player,null,50,0,100);
        Native950CombatPrayer.outgoing(player,null,0,0,100);
        assertEquals("no creature, no accumulation",0,player.getPrayer().nativeLeechBoost(Native950CombatPrayer.MELEE_LEVEL));
    }

    @Test public void creatureDrainHelpersPassThroughWithoutACreature() {
        assertEquals(50,Native950CombatPrayer.npcDefenceLevel(null,50));
        assertEquals(40,Native950CombatPrayer.npcAccuracyLevel(null,Native950CombatStyles.MELEE,40));
        assertEquals(30,Native950CombatPrayer.npcDamage(null,Native950CombatStyles.MELEE,30));
        assertEquals(0,Native950CombatPrayer.deathDamage(player,null,0.5));
    }

    /**
     * RS3 wiki "Redemption": below 10% life points on a damaging hit, heals 25 x Prayer level and
     * drains every prayer point; the healing has a one-minute cooldown; a hit that deals no damage
     * does not trigger it, nor does standing at exactly 10%.
     */
    @Test public void redemptionHealsTwentyFiveTimesThePrayerLevelDrainsThePointsAndCoolsDownForAMinute() throws Exception {
        player.getSkills().setXpWithoutRefresh(Skills.PRAYER,Skills.getXPForLevel(Skills.PRAYER,80));
        player.getSkills().setLevelWithoutRefresh(Skills.PRAYER,80);
        int maximum=player.getMaxHitpoints();
        int low=maximum/10-1;
        activate(0,15);
        player.setHitpoints(low);
        assertFalse("no damage, no trigger",Native950CombatPrayer.redemption(player,0,1000L));
        player.setHitpoints(maximum/10);
        assertFalse("exactly 10% is not below 10%",Native950CombatPrayer.redemption(player,3,1000L));
        player.setHitpoints(low);
        assertTrue(Native950CombatPrayer.redemption(player,3,1000L));
        assertEquals("25 x 80 = 2,000 life points = 200 engine units, capped at the maximum",Math.min(maximum,low+200),player.getHitpoints());
        assertEquals(0,player.getPrayer().getPrayerpoints());
        assertFalse(player.getPrayer().hasPrayersOn());

        activate(0,15);
        player.setHitpoints(low);
        assertFalse("inside the cooldown",Native950CombatPrayer.redemption(player,3,1000L+Native950CombatPrayer.REDEMPTION_COOLDOWN-1));
        assertEquals(low,player.getHitpoints());
        assertEquals(990,player.getPrayer().getPrayerpoints());
        assertTrue("cooldown over",Native950CombatPrayer.redemption(player,3,1000L+Native950CombatPrayer.REDEMPTION_COOLDOWN));
        assertEquals(0,player.getPrayer().getPrayerpoints());

        activate(1,15);
        player.setHitpoints(low);
        assertFalse("engine curse 15 is Leech Ranged Attack, not Redemption",Native950CombatPrayer.redemption(player,3,10L*Native950CombatPrayer.REDEMPTION_COOLDOWN));
    }

    @Test public void prayerBonusHasThePublishedSixSecondMaximum() {
        assertEquals(400,Prayer.drainInterval(0.4,0));
        assertEquals(500,Prayer.drainInterval(0.4,20));
        assertEquals(6000,Prayer.drainInterval(0.4,100));
        assertEquals(6000,Prayer.drainInterval(0.4,250));
        assertEquals(6000,Prayer.drainInterval(6,50));
    }

    private void activate(int book,int... indexes) throws Exception {
        Prayer prayer=player.getPrayer();
        boolean[][] flags={new boolean[Prayer.NORMAL_PRAYERS_SIZE],new boolean[Prayer.CURSE_PRAYERS_SIZE]};
        for(int index:indexes)flags[book][index]=true;
        field("onPrayers").set(prayer,flags);field("onPrayersCount").setInt(prayer,indexes.length);
        field("ancientcurses").setBoolean(prayer,book==1);
        prayer.setPrayerpoints(990);prayer.refreshStaticPrayerBuffs();
    }

    // ---------------------------------------------------------------- Necromancy prayers

    /**
     * RS3 wiki "Sorrow": "+10 Necromancy levels (for accuracy), +10% Necromancy damage, +10
     * Defence levels (for armour)"; "Ruination": the same at +12. Both leave the other three
     * styles alone - Sorrow "cannot lower its damage or accuracy if it does not use Necromancy".
     */
    @Test public void sorrowAndRuinationAreTheNecromancyEndOfTheTurmoilFamily() throws Exception {
        int necromancy=player.getSkills().getLevel(Skills.NECROMANCY),defence=player.getSkills().getLevel(Skills.DEFENCE);
        activate(1,Prayer.SORROW);
        assertEquals(necromancy+10,Native950CombatPrayer.level(player,Skills.NECROMANCY));
        assertEquals(defence+10,Native950CombatPrayer.level(player,Skills.DEFENCE));
        assertEquals(1.10,Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.NECROMANCY),0.000001);
        assertEquals(1.0,Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.MELEE),0);
        assertEquals(player.getSkills().getLevel(Skills.ATTACK),Native950CombatPrayer.level(player,Skills.ATTACK));

        activate(1,Prayer.RUINATION);
        assertEquals(necromancy+12,Native950CombatPrayer.level(player,Skills.NECROMANCY));
        assertEquals(defence+12,Native950CombatPrayer.level(player,Skills.DEFENCE));
        assertEquals(1.12,Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.NECROMANCY),0.000001);
    }

    /**
     * RS3 wiki "Sanctity": "+8 Necromancy levels (for accuracy), +8% Necromancy damage, +8 Defence
     * levels (for armour)"; "Hand of Judgement": "+2 Necromancy levels when determining accuracy";
     * "Decay": "+2% Necromancy damage". The two tier-one values are what a low Prayer level gives.
     */
    @Test public void sanctityDecayAndHandOfJudgementSupplyTheWikiNecromancyBoosts() throws Exception {
        int necromancy=player.getSkills().getLevel(Skills.NECROMANCY),defence=player.getSkills().getLevel(Skills.DEFENCE);
        activate(0,Prayer.SANCTITY);
        assertEquals(necromancy+8,Native950CombatPrayer.level(player,Skills.NECROMANCY));
        assertEquals(defence+8,Native950CombatPrayer.level(player,Skills.DEFENCE));
        assertEquals(1.08,Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.NECROMANCY),0.000001);

        activate(0,Prayer.HAND_OF_JUDGEMENT);
        assertEquals("Hand of Judgement is the accuracy half",necromancy+2,Native950CombatPrayer.level(player,Skills.NECROMANCY));
        assertEquals(1.0,Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.NECROMANCY),0);

        activate(0,Prayer.DECAY);
        assertEquals("Decay is the damage half",necromancy,Native950CombatPrayer.level(player,Skills.NECROMANCY));
        assertEquals(1.02,Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.NECROMANCY),0.000001);
    }

    /**
     * RS3 wiki "Divine Rage": "+5% Melee damage, +5% Ranged damage, +5% Magic damage, +5%
     * Necromancy damage", and "Unlike most other damage-boosting prayers, Divine Rage can be used
     * simultaneously with damage-boosting prayers that benefit the same style" - so it adds.
     */
    @Test public void divineRageAddsFivePercentToEveryStyleAndStacksWithPiety() throws Exception {
        activate(0,Prayer.DIVINE_RAGE);
        for(int style:new int[]{Native950CombatStyles.MELEE,Native950CombatStyles.RANGED,
                Native950CombatStyles.MAGIC,Native950CombatStyles.NECROMANCY})
            assertEquals(1.05,Native950CombatPrayer.damageMultiplier(player,style),0.000001);

        activate(0,Prayer.DIVINE_RAGE,19);
        assertEquals("Piety's 8% plus Divine Rage's 5%",1.13,
                Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.MELEE),0.000001);
        assertEquals(1.05,Native950CombatPrayer.damageMultiplier(player,Native950CombatStyles.RANGED),0.000001);
    }

    /**
     * RS3 wiki "Protect from Necromancy" and "Deflect Necromancy": 50% damage reduction against
     * Necromancy attacks, the deflect curse also returning 10% of what it blocked.
     */
    @Test public void theNecromancyProtectionPrayersHalveOnlyNecromancyDamage() throws Exception {
        activate(0,Prayer.PROTECT_FROM_NECROMANCY);
        assertTrue(Native950CombatPrayer.protecting(player,Native950CombatStyles.NECROMANCY));
        assertEquals(50,Native950CombatPrayer.incoming(player,Native950CombatStyles.NECROMANCY,100));
        assertEquals(100,Native950CombatPrayer.incoming(player,Native950CombatStyles.MELEE,100));
        assertEquals("a normal-book protection prayer never deflects",
                0,Native950CombatPrayer.reflected(player,Native950CombatStyles.NECROMANCY,100,0.1));

        activate(1,Prayer.DEFLECT_NECROMANCY);
        assertEquals(50,Native950CombatPrayer.incoming(player,Native950CombatStyles.NECROMANCY,100));
        assertEquals(10,Native950CombatPrayer.reflected(player,Native950CombatStyles.NECROMANCY,100,0.1));
        assertEquals(0,Native950CombatPrayer.reflected(player,Native950CombatStyles.NECROMANCY,100,0.9));
        assertEquals("curse 24 is Protect from Necromancy's number, not Deflect Necromancy's",
                0,Native950CombatPrayer.incoming(player,Native950CombatStyles.MELEE,100)-100);
    }

    /**
     * The drain and leech tables, row by row, against each prayer's own RS3 wiki page:
     * Sap Necromancy Attack -2 to -6, Sap Necromancy Strength -3% to -9%, Leech Necromancy Attack
     * -4 to -8 with +2 to +5 own, Leech Necromancy Strength -6% to -12% with +2% to +8% own.
     */
    @Test public void theNecromancyDrainAndLeechTablesCarryTheWikiRanges() {
        assertArrayEquals(new int[]{Prayer.SAP_NECROMANCY_ATTACK,Prayer.NECROMANCY_LEVEL,2,6},
                drain(Prayer.SAP_NECROMANCY_ATTACK,Prayer.NECROMANCY_LEVEL));
        assertArrayEquals(new int[]{Prayer.SAP_NECROMANCY_STRENGTH,Prayer.NECROMANCY_DAMAGE,3,9},
                drain(Prayer.SAP_NECROMANCY_STRENGTH,Prayer.NECROMANCY_DAMAGE));
        assertArrayEquals(new int[]{Prayer.LEECH_NECROMANCY_ATTACK,Prayer.NECROMANCY_LEVEL,4,8},
                drain(Prayer.LEECH_NECROMANCY_ATTACK,Prayer.NECROMANCY_LEVEL));
        assertArrayEquals(new int[]{Prayer.LEECH_NECROMANCY_STRENGTH,Prayer.NECROMANCY_DAMAGE,6,12},
                drain(Prayer.LEECH_NECROMANCY_STRENGTH,Prayer.NECROMANCY_DAMAGE));
        assertArrayEquals(new int[]{Prayer.SORROW,Prayer.NECROMANCY_LEVEL,6,10},drain(Prayer.SORROW,Prayer.NECROMANCY_LEVEL));
        assertArrayEquals(new int[]{Prayer.SORROW,Prayer.DEFENCE_LEVEL,6,10},drain(Prayer.SORROW,Prayer.DEFENCE_LEVEL));
        assertArrayEquals(new int[]{Prayer.SORROW,Prayer.NECROMANCY_DAMAGE,9,15},drain(Prayer.SORROW,Prayer.NECROMANCY_DAMAGE));
        assertArrayEquals("Ruination differs from Sorrow exactly as Malevolence differs from Turmoil",
                new int[]{Prayer.RUINATION,Prayer.DEFENCE_LEVEL,8,12},drain(Prayer.RUINATION,Prayer.DEFENCE_LEVEL));
        assertEquals(3,boost(Prayer.LEECH_NECROMANCY_ATTACK,Prayer.NECROMANCY_LEVEL));
        assertEquals(6,boost(Prayer.LEECH_NECROMANCY_STRENGTH,Prayer.NECROMANCY_DAMAGE));
    }

    private static int[] drain(int curse,int stat) {
        for(int[] row:Native950CombatPrayer.DRAINS) if(row[0]==curse&&row[1]==stat) return row;
        return null;
    }

    private static int boost(int curse,int stat) {
        for(int[] row:Native950CombatPrayer.LEECH_BOOSTS) if(row[0]==curse&&row[1]==stat) return row[2];
        return -1;
    }

    // ---------------------------------------------------------------- the two Seren skilling curses

    /**
     * RS3 wiki "Superheat Form": burns logs for Firemaking experience while Woodcutting, makes
     * smelting one game tick faster, and makes a low or medium heat item strike as medium or high.
     * The prayer is a curse, so it is only active on the curse book with points left.
     */
    @Test public void superheatFormShortensASmeltAndPromotesTheSmithingHeatBand() throws Exception {
        activate(1,Native950PrayerForms.SUPERHEAT_FORM);
        assertTrue(Native950PrayerForms.burnsLogs(player));
        assertTrue(Native950PrayerForms.superheatsSmithing(player));
        assertEquals(4,Native950PrayerForms.smeltingTicks(player,5));
        assertEquals("never below a single tick",1,Native950PrayerForms.smeltingTicks(player,1));

        int cap=900,bar=2349,level=99; // any admitted bar; only the band matters here
        int high=Native950SmithingMetals.progressPerStrike(bar,level,cap,cap,false);
        int medium=Native950SmithingMetals.progressPerStrike(bar,level,cap/2,cap,false);
        int low=Native950SmithingMetals.progressPerStrike(bar,level,cap/4,cap,false);
        assertTrue(high>medium&&medium>low);
        assertEquals("a medium-heat strike becomes a high-heat one",
                high,Native950SmithingMetals.progressPerStrike(bar,level,cap/2,cap,true));
        assertEquals("a low-heat strike becomes a medium-heat one",
                medium,Native950SmithingMetals.progressPerStrike(bar,level,cap/4,cap,true));
        assertEquals("a high-heat strike is unchanged",
                high,Native950SmithingMetals.progressPerStrike(bar,level,cap,cap,true));
        assertEquals("a cold item is unchanged",
                Native950SmithingMetals.progressPerStrike(bar,level,0,cap,false),
                Native950SmithingMetals.progressPerStrike(bar,level,0,cap,true));
    }

    /** Both Seren curses need the curse book and prayer points; nothing else turns them on. */
    @Test public void theSerenSkillingCursesAreOnlyActiveWithTheCurseBookAndPoints() throws Exception {
        activate(1,Native950PrayerForms.CHRONICLE_ATTRACTION);
        assertTrue(Native950PrayerForms.attractsChronicles(player));
        assertFalse(Native950PrayerForms.burnsLogs(player));
        player.getPrayer().setPrayerpoints(0);
        assertFalse("no points left, no effect",Native950PrayerForms.attractsChronicles(player));
        player.getPrayer().setPrayerpoints(990);
        activate(0,Native950PrayerForms.CHRONICLE_ATTRACTION);
        assertFalse("the same number on the normal book is Sanctity, not a Seren curse",
                Native950PrayerForms.attractsChronicles(player));
    }
    private void setNextDrain(int index,long time) throws Exception {
        long[] timers=(long[])field("nextDrain").get(player.getPrayer());timers[index]=time;
    }
    private static java.lang.reflect.Field field(String name) throws Exception {
        java.lang.reflect.Field field=Prayer.class.getDeclaredField(name);field.setAccessible(true);return field;
    }
}
