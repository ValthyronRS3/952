package com.rs.game.player.client;

import com.rs.Settings;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.protocol.modern950.Native950Protocol;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;

/** Real original CombatDefinitions/Skills awards and native encrypted packet frames. */
public class Native950CombatExperienceTest {
    private EmbeddedChannel channel;
    private Player player;
    private NPC target;
    private boolean strict;
    private double savedRate;
    @Before public void setup() {
        savedRate = Settings.GLOBAL_XP_RATE;
        Settings.GLOBAL_XP_RATE = 1.0;
        strict = Native950PacketDispatcher.isStrict();
        Native950PacketDispatcher.setStrict(true);
        Native950IdMap.reset();
        channel = new EmbeddedChannel(new Native950GameTransport(() -> 0, () -> 0, Thread.currentThread()));
        player = Player.createNative950("xp-test", new WorldTile(3217,3258,0), channel);
        target = NPC.createNative950(12353, new WorldTile(3218,3258,0), 1);
        drain();
    }
    @After public void cleanup() {
        Settings.GLOBAL_XP_RATE = savedRate;
        Native950PacketDispatcher.setStrict(strict);
        Native950IdMap.reset();
        channel.finishAndReleaseAll();
    }
    private double rate() { return 1.0; } // native play is 1x (exact wiki XP)
    /** Goblin (12353) wiki health: 55 engine HP = 550 life points = 27.5 combat experience. */
    private static final int GOBLIN_HP = 55;
    private static double pool(int damage) { return Math.min(1.0, damage / (double) GOBLIN_HP) * GOBLIN_HP * 10.0 / 20.0; }
    private static double constitution(double pool) { return Math.floor(pool * 3.3 + 1e-9) / 10.0; }

    @Test public void aFullKillPaysFiftyExperiencePerThousandLifePointsSplitOverTheSelectedSkills() {
        double before = player.getSkills().getXp(Skills.HITPOINTS);
        Native950CombatExperience.awardMeleeKill(player, target, GOBLIN_HP, GOBLIN_HP);
        assertEquals(27.5, pool(GOBLIN_HP), 0);
        for(int skill : new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE})
            assertEquals(27.5 / 3 * rate(),player.getSkills().getXp(skill),1e-9);
        assertEquals("Constitution takes experience x 0.33 truncated to a tenth",
                9.0 * rate(),player.getSkills().getXp(Skills.HITPOINTS)-before,1e-9);
        List<byte[]> frames = drain();
        assertEquals("one real stat update for each original selected skill",4,count(frames,Native950Protocol.ServerPacket.UPDATE_STAT));
        for(byte[] frame:frames)if((frame[0]&255)==Native950Protocol.ServerPacket.UPDATE_STAT.opcode()) {
            int skill=-frame[1]&255;
            int xp=((frame[3]&255)<<24)|((frame[4]&255)<<16)|((frame[5]&255)<<8)|(frame[6]&255);
            assertEquals("wire skill experience is the authoritative Skills total",(int)player.getSkills().getXp(skill),xp);
        }
        assertEquals("no guessed explicit XP script",0,count(frames,Native950Protocol.ServerPacket.RUNCLIENTSCRIPT));
    }
    @Test public void experienceFollowsTheShareOfLifePointsTheKillerRemoved() {
        double before=player.getSkills().getXp(Skills.HITPOINTS);
        Native950CombatExperience.awardMeleeKill(player,target,GOBLIN_HP,22);
        double expected=pool(22);
        assertEquals(11.0,expected,0);
        for(int skill : new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE})
            assertEquals(expected/3*rate(),player.getSkills().getXp(skill),1e-9);
        assertEquals(constitution(expected)*rate(),player.getSkills().getXp(Skills.HITPOINTS)-before,1e-9);
    }
    @Test public void damageBeyondTheCreaturesLifePointsNeverPaysMoreThanOneKill() {
        Native950CombatExperience.awardMeleeKill(player,target,GOBLIN_HP,GOBLIN_HP*5);
        assertEquals(27.5/3*rate(),player.getSkills().getXp(Skills.ATTACK),1e-9);
    }
    @Test public void originalSelectionArrayControlsTheSplitWithoutANewStyleSystem() {
        boolean[] selected=player.getCombatDefinitions().getMeleeCombatExperienceGain();
        Arrays.fill(selected,false);selected[0]=true;
        Native950CombatExperience.awardMeleeKill(player,target,GOBLIN_HP,GOBLIN_HP);
        assertEquals(27.5*rate(),player.getSkills().getXp(Skills.ATTACK),1e-9);
        assertEquals(0,player.getSkills().getXp(Skills.STRENGTH),0);
        assertEquals(0,player.getSkills().getXp(Skills.DEFENCE),0);
    }
    @Test public void noSelectedMeleeSkillStillGrantsTheOriginalConstitutionAward() {
        Arrays.fill(player.getCombatDefinitions().getMeleeCombatExperienceGain(),false);
        double before=player.getSkills().getXp(Skills.HITPOINTS);
        Native950CombatExperience.awardMeleeKill(player,target,GOBLIN_HP,GOBLIN_HP);
        assertEquals(9.0*rate(),player.getSkills().getXp(Skills.HITPOINTS)-before,1e-9);
        assertEquals(0,player.getSkills().getXp(Skills.ATTACK),0);
    }
    /** "Experience is only gained when the player slays an enemy" - Attack, Combat. */
    @Test public void aLandedMeleeHitOnItsOwnAwardsNothing() {
        double[] before=player.getSkills().getXpCopy();
        Native950CombatExperience.awardMelee(player,target,27);
        assertArrayEquals(before,player.getSkills().getXpCopy(),0);
        assertTrue(drain().isEmpty());
    }
    @Test public void missesInvalidDamageAndXpLockProduceNoExperienceOrDropFrames() {
        double[] before=player.getSkills().getXpCopy();
        Native950CombatExperience.awardMeleeKill(player,target,GOBLIN_HP,0);
        Native950CombatExperience.awardMeleeKill(player,target,GOBLIN_HP,-1);
        Native950CombatExperience.awardMeleeKill(player,target,0,10);
        player.setXpLocked(true);
        Native950CombatExperience.awardMeleeKill(player,target,GOBLIN_HP,GOBLIN_HP);
        assertArrayEquals(before,player.getSkills().getXpCopy(),0);
        assertTrue(drain().isEmpty());
    }
    @Test public void combatLevelUpsUseExistingLevelsAndNeverEnterLegacyQuestOrPetManagers() {
        Skills skills=player.getSkills();skills.setXpWithoutRefresh(Skills.ATTACK,82);
        skills.addXp(Skills.ATTACK,1);
        assertEquals(2,skills.getLevelForXp(Skills.ATTACK));
        assertEquals(2,skills.getLevel(Skills.ATTACK));
        assertEquals(82+rate(),skills.getXp(Skills.ATTACK),1e-9);
        assertEquals(1,count(drain(),Native950Protocol.ServerPacket.UPDATE_STAT));
    }
    @Test public void experienceCapRetainsOnlyTheRealGainInTheExistingTracker() {
        Skills skills=player.getSkills();skills.setXpWithoutRefresh(Skills.ATTACK,Skills.MAXIMUM_EXP-1);
        skills.setLevelWithoutRefresh(Skills.ATTACK,skills.getLevelForXp(Skills.ATTACK));
        double tracked=skills.getXpTracksRaw()[0];
        assertEquals(1,skills.addXp(Skills.ATTACK,100),0);
        assertEquals(Skills.MAXIMUM_EXP,skills.getXp(Skills.ATTACK),0);
        assertEquals(tracked+1,skills.getXpTracksRaw()[0],0);
        assertEquals(0,skills.addXp(Skills.ATTACK,100),0);
    }
    @Test public void constitutionLevelUpUsesExistingHealingAndNativeVitalRefresh() {
        Skills skills=player.getSkills();skills.setXpWithoutRefresh(Skills.HITPOINTS,Skills.getXPForLevel(Skills.HITPOINTS,11)-1);
        player.setHitpoints(50);
        skills.addXp(Skills.HITPOINTS,1);
        assertEquals(11,skills.getLevel(Skills.HITPOINTS));
        assertEquals(60,player.getHitpoints());
        assertEquals(110,player.getMaxHitpoints());
        assertEquals(1,count(drain(),Native950Protocol.ServerPacket.UPDATE_STAT));
    }
    @Test public void popupBootstrapUsesCacheSlotAndOrdinaryStatsRatherThanFakeXpMessages() {
        Native950XpDrops.emit(player);
        List<byte[]> frames=drain();
        assertEquals(1,count(frames,Native950Protocol.ServerPacket.IF_OPENSUB));
        assertEquals(4,count(frames,Native950Protocol.ServerPacket.IF_SETHIDE));
        assertEquals(1,count(frames,Native950Protocol.ServerPacket.VARBIT_LARGE));
        assertEquals(0,count(frames,Native950Protocol.ServerPacket.MESSAGE_GAME));
        List<byte[]> scripts=new ArrayList<>();
        for(byte[] frame:frames)if((frame[0]&255)==Native950Protocol.ServerPacket.RUNCLIENTSCRIPT.opcode())scripts.add(frame);
        assertEquals("only verified layout scripts run during bootstrap",5,scripts.size());
        int wrapper=(1477<<16)|665;
        assertScript(scripts.get(0),11145,173,114,0,0,wrapper);
        assertScript(scripts.get(1),13268,0,46,1,0,wrapper);
        assertScript(scripts.get(2),2330,wrapper);
        assertScript(scripts.get(3),8707,1026);
        assertScript(scripts.get(4),8708,1026,8);
    }

    // ---------------------------------------------------------------------------------------------
    // Merge round 2: four branches rewrote this one path. These are the double-pay / zero-pay
    // regression tests for the unified ledger - every style pays exactly once, into its own skills.
    // ---------------------------------------------------------------------------------------------

    /** Every skill index a combat kill may ever touch, so "nothing else moved" is a real assertion. */
    private static final int[] COMBAT_SKILLS = {Skills.ATTACK, Skills.STRENGTH, Skills.DEFENCE,
            Skills.HITPOINTS, Skills.RANGE, Skills.MAGIC, Skills.NECROMANCY};

    /** The experience each style's kill must add, keyed by skill; everything else must stay at zero. */
    private java.util.Map<Integer,Double> expected(int style, double pool) {
        java.util.Map<Integer,Double> want = new java.util.HashMap<>();
        want.put(Skills.HITPOINTS, constitution(pool) * rate());
        if (style == Native950CombatStyles.NECROMANCY) {
            // The Necromancy half of the combat-experience interface is not bound on this client, so
            // the whole pool goes to Necromancy unsplit (reports/necromancy.md, Persistence).
            want.put(Skills.NECROMANCY, pool * rate());
            return want;
        }
        boolean[] selected = style == Native950CombatStyles.MELEE
                ? player.getCombatDefinitions().getMeleeCombatExperienceGain()
                : style == Native950CombatStyles.RANGED
                ? player.getCombatDefinitions().getRangedCombatExperienceGain()
                : player.getCombatDefinitions().getMagicCombatExperienceGain();
        int count = 0;
        for (boolean train : selected) if (train) count++;
        assertTrue("the style's selection array must have at least one entry selected", count > 0);
        for (int i = 0; i < selected.length; i++) {
            if (!selected[i]) continue;
            int skill = style == Native950CombatStyles.MELEE
                    ? (i == 0 ? Skills.ATTACK : i == 1 ? Skills.STRENGTH : Skills.DEFENCE)
                    : style == Native950CombatStyles.RANGED
                    ? (i == 0 ? Skills.RANGE : Skills.DEFENCE)
                    : (i == 0 ? Skills.MAGIC : Skills.DEFENCE);
            Double had = want.get(skill);
            want.put(skill, (had == null ? 0.0 : had) + pool / count * rate());
        }
        return want;
    }

    private static String name(int style) {
        return style == Native950CombatStyles.MELEE ? "Melee" : style == Native950CombatStyles.RANGED ? "Ranged"
                : style == Native950CombatStyles.MAGIC ? "Magic" : "Necromancy";
    }

    /**
     * One kill, one payment, into the right skills, for each of the four styles - and Constitution
     * paid exactly once. Taking any branch's guard verbatim broke one of these four rows: magic's
     * guard with ranged's kill entry paid Ranged twice, ranged's guard with magic's branch paid Magic
     * twice, and necromancy's guard with ranged's entry (which rejected NECROMANCY) paid Necromancy
     * nothing at all.
     */
    @Test public void eachOfTheFourStylesIsPaidExactlyOnceIntoItsOwnSkills() {
        for (int style : new int[]{Native950CombatStyles.MELEE, Native950CombatStyles.RANGED,
                Native950CombatStyles.MAGIC, Native950CombatStyles.NECROMANCY}) {
            setup(); // a fresh player and channel, so each style's deltas are its own
            java.util.Map<Integer,Double> want = expected(style, pool(GOBLIN_HP));
            double[] before = player.getSkills().getXpCopy();
            Native950CombatExperience.awardKill(player, target, GOBLIN_HP, GOBLIN_HP, style);
            for (int skill : COMBAT_SKILLS) {
                double got = player.getSkills().getXp(skill) - before[skill];
                Double due = want.get(skill);
                assertEquals(name(style) + " paid the wrong experience into " + Skills.SKILL_NAME[skill],
                        due == null ? 0.0 : due.doubleValue(), got, 1e-9);
            }
            assertEquals(name(style) + " must pay Constitution exactly once",
                    constitution(pool(GOBLIN_HP)) * rate(),
                    player.getSkills().getXp(Skills.HITPOINTS) - before[Skills.HITPOINTS], 1e-9);
            cleanup();
        }
        setup(); // leave a live fixture for @After
    }

    /** A second award for the same kill share would double the payment; the ledger must never do it. */
    @Test public void everyStyleIsPaidOnKillAndNeverAlsoPerLandedHit() {
        for (int style : new int[]{Native950CombatStyles.MELEE, Native950CombatStyles.RANGED,
                Native950CombatStyles.MAGIC, Native950CombatStyles.NECROMANCY}) {
            assertTrue(name(style) + " must be paid on the kill", Native950CombatExperience.paysOnKill(style));
            double[] before = player.getSkills().getXpCopy();
            Native950CombatExperience.award(player, target, 27, style);
            assertArrayEquals(name(style) + " was paid for a landed hit as well as for the kill",
                    before, player.getSkills().getXpCopy(), 0);
        }
        assertTrue("no frame may be emitted for a hit that pays nothing", drain().isEmpty());
    }

    /** A landed hit that does not kill pays nothing at all, for any style. */
    @Test public void aLandedNonKillingHitPaysNothingForAnyStyle() {
        double[] before = player.getSkills().getXpCopy();
        for (int style : new int[]{Native950CombatStyles.MELEE, Native950CombatStyles.RANGED,
                Native950CombatStyles.MAGIC, Native950CombatStyles.NECROMANCY}) {
            Native950CombatExperience.award(player, target, 27, style);
            Native950CombatExperience.awardMelee(player, target, 27);
        }
        assertArrayEquals("a landed hit is worth nothing: experience is only gained on the kill",
                before, player.getSkills().getXpCopy(), 0);
        assertTrue(drain().isEmpty());
    }

    /** The delegates both branches' acceptances still call must route to the same single entry. */
    @Test public void theMeleeAndNecromancyDelegatesRouteToTheOneKillEntry() {
        double[] before = player.getSkills().getXpCopy();
        Native950CombatExperience.awardMeleeKill(player, target, GOBLIN_HP, GOBLIN_HP);
        assertEquals(pool(GOBLIN_HP) / 3 * rate(), player.getSkills().getXp(Skills.ATTACK) - before[Skills.ATTACK], 1e-9);
        assertEquals(0.0, player.getSkills().getXp(Skills.NECROMANCY) - before[Skills.NECROMANCY], 0);
        setup();
        before = player.getSkills().getXpCopy();
        Native950CombatExperience.awardNecromancyKill(player, target, GOBLIN_HP, GOBLIN_HP);
        assertEquals(pool(GOBLIN_HP) * rate(),
                player.getSkills().getXp(Skills.NECROMANCY) - before[Skills.NECROMANCY], 1e-9);
        assertEquals(0.0, player.getSkills().getXp(Skills.ATTACK) - before[Skills.ATTACK], 0);
    }

    /** An unclassified profile is the only thing left on the per-hit fallback. */
    @Test public void onlyAnUnknownStyleStillFallsBackToThePerHitPath() {
        assertFalse(Native950CombatExperience.paysOnKill(7));
        double before = player.getSkills().getXp(Skills.HITPOINTS);
        Native950CombatExperience.award(player, target, 30, 7);
        assertTrue("the unknown-profile fallback still pays something",
                player.getSkills().getXp(Skills.HITPOINTS) > before);
    }
    private static void assertScript(byte[] frame,int id,int... values) {
        int position=3; // opcode35 has a u16 length prefix in950.
        for(int ignored:values)assertEquals('i',frame[position++]);
        assertEquals(0,frame[position++]);
        for(int i=values.length-1;i>=0;i--) {
            assertEquals("script argument"+i,values[i],intAt(frame,position));position+=4;
        }
        assertEquals(id,intAt(frame,position));
        assertEquals("no extra XP-award arguments",frame.length,position+4);
    }
    private static int intAt(byte[] bytes,int at) {
        return ((bytes[at]&255)<<24)|((bytes[at+1]&255)<<16)|((bytes[at+2]&255)<<8)|(bytes[at+3]&255);
    }
    private List<byte[]> drain() {
        channel.flush(); // Match the live world's end-of-tick flush before inspecting wire frames.
        List<byte[]> frames=new ArrayList<>();Object message;
        while((message=channel.readOutbound())!=null) {
            if(message instanceof ByteBuf) {
                ByteBuf b=(ByteBuf)message;
                try {
                    byte[] data=new byte[b.readableBytes()];b.readBytes(data);
                    int cursor=0;
                    while(cursor<data.length) {
                        int start=cursor,opcode=data[cursor++]&255,size=Integer.MIN_VALUE;
                        for(Native950Protocol.ServerPacket packet:Native950Protocol.ServerPacket.values())
                            if(packet.opcode()==opcode){size=packet.size();break;}
                        assertNotEquals("unrecognized native opcode",Integer.MIN_VALUE,size);
                        if(size==-1)size=data[cursor++]&255;
                        else if(size==-2){size=((data[cursor]&255)<<8)|(data[cursor+1]&255);cursor+=2;}
                        assertTrue("complete framed native packet",cursor+size<=data.length);
                        cursor+=size;frames.add(Arrays.copyOfRange(data,start,cursor));
                    }
                }
                finally {b.release();}
            }
        }
        return frames;
    }
    private static int count(List<byte[]> frames,Native950Protocol.ServerPacket packet) {
        int count=0;for(byte[] frame:frames)if((frame[0]&255)==packet.opcode())count++;return count;
    }
}
