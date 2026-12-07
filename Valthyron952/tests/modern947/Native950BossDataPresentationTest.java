package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
import java.util.*;

public class Native950BossDataPresentationTest {
    @Test public void wikiAccuracyIsScopedToAuthoredProfileIdentity(){
        Native950NpcCombatProfile p=Native950BossProfiles.profile("king-black-dragon",50);
        assertEquals(4500,p.hp);assertEquals(864,p.maxHitLifePoints());assertEquals(1132,Native950BossProfiles.accuracy(p,0));
        assertEquals(1132,Native950BossProfiles.accuracy(p,2));
        Native950NpcCombatProfile ordinary=new Native950NpcCombatProfile(50,5,276,4500,60,60,86,4,3,15,17782,17779,17780,0,0);
        assertEquals(-1,Native950BossProfiles.accuracy(ordinary,0));
        Native950NpcCombatProfile scaled=Native950BossProfiles.derive("king-black-dragon",50,new Native950BossProfiles.Scale().lifePoints(90000).accuracy(0,2000).armour(700));
        assertEquals(9000,scaled.hp);assertEquals(2000,Native950BossProfiles.accuracy(scaled,0));assertEquals(1132,Native950BossProfiles.accuracy(scaled,2));assertEquals(700,scaled.cacheArmour);
        assertEquals(1132,Native950BossProfiles.accuracy(p,0));
    }
    @Test public void affinitySlotsAreConvertedFromStylesToTriangleRoles(){
        Native950NpcCombatProfile p=Native950BossProfiles.profile("king-black-dragon",50);
        assertEquals(60,Native950MeleeFormulas.affinity(-1,p.combatClass,1,-1,p.affinities()));
        assertEquals(50,Native950MeleeFormulas.affinity(-1,p.combatClass,2,-1,p.affinities()));
        assertEquals(70,Native950MeleeFormulas.affinity(-1,p.combatClass,3,-1,p.affinities()));
        assertTrue(Native950BossProfiles.defences("king-black-dragon",50).bindImmune());
    }
    @Test public void profileRoundingIsExplicitAndInvalidValuesAreRefused(){
        Map<String,String> row=new LinkedHashMap<String,String>(Native950BossDataTable.load("king-black-dragon","profiles.tsv").get(0));
        row.put("lifePoints","45001");Native950BossProfiles.Row fractional=Native950BossProfiles.parse(row);assertEquals(45001,fractional.lifePoints);assertEquals(4500,Native950BossProfiles.derive("king-black-dragon",50,new Native950BossProfiles.Scale().lifePoints(45001)).hp);row.put("lifePoints","5475");assertEquals(548,Native950BossProfiles.derive("king-black-dragon",50,new Native950BossProfiles.Scale().lifePoints(5475)).hp);
        row.put("lifePoints","45000");row.put("accMelee","0");refuses(()->Native950BossProfiles.parse(row));
        row.put("accMelee","1132");row.put("affMagic","101");refuses(()->Native950BossProfiles.parse(row));
    }
    @Test public void absentCombatLevelRetainsAuthoredCombatNumbers(){Native950NpcCombatProfile p=Native950BossProfiles.profile("bork",7137);assertEquals(0,p.combatLevel);assertEquals(1000,p.hp);assertEquals(1486,Native950BossProfiles.accuracy(p,2));assertEquals(600,p.maxHitLifePoints());}
    @Test public void parserRefusesTruncationDuplicateHeadersAndTraversal() throws Exception {
        refuses(()->Native950BossDataTable.path("../outside","profiles.tsv"));
        refuses(()->read("a\ta\n1\t2\n"));refuses(()->read("a\tb\n1\n"));
        assertEquals("2",read("# comment\na\tb\n1\t2\n").get(0).get("b"));
    }
    @Test public void attackPoolHasPinnedBoundariesAndCorrectFrequencies(){
        Native950BossAttacks a=Native950BossAttacks.parse(Arrays.asList(attack("Melee","in:1"),attack("Breath","in:5,out:1")));
        assertEquals("Melee",a.pick(Native950BossRandom.scripted(0),"in"));assertEquals("Breath",a.pick(Native950BossRandom.scripted(0.999),"in"));
        assertEquals("Breath",a.pick(Native950BossRandom.scripted(0),"out"));
        Native950BossRandom rng=Native950BossRandom.seeded(1919);int melee=0;for(int n=0;n<18000;n++)if(a.pick(rng,"in").equals("Melee"))melee++;
        assertTrue(melee>2800&&melee<3200);assertEquals(2,a.telegraphTicks("Breath"));assertEquals(4,a.cooldownTicks("Breath"));
    }
    @Test public void attackRowsRequireCitationsAndRecognisedEffects(){
        Map<String,String> bad=attack("Attack","x:1");bad.put("revid","0");refuses(()->Native950BossAttacks.parse(Arrays.asList(bad)));
        bad.put("revid","37180183");bad.put("effects","invented:5");refuses(()->Native950BossAttacks.parse(Arrays.asList(bad)));
        bad.put("effects","bind:11@0.5;drain:all-but:3,5,26,27,28:2;summoningDrain:2");assertEquals(1,Native950BossAttacks.parse(Arrays.asList(bad)).names().size());
        bad.put("weights","x:-2");refuses(()->Native950BossAttacks.parse(Arrays.asList(bad)));
    }
    @Test public void constantsCannotPretendToBeAttacks(){Map<String,String> row=attack("const:threshold","-");row.put("minLp","50");row.put("maxLp","50");Native950BossAttacks a=Native950BossAttacks.parse(Arrays.asList(row));assertEquals(50,a.constant("threshold"));refuses(()->a.attack("const:threshold"));}
    @Test public void absentPresentationNeverAuthorizesEffects(){Native950BossPresentation.register("test:missing-presentation");assertFalse(Native950BossPresentation.allows("test:missing-presentation","SPOT",3432));assertEquals("20.138.117",Native950BossPresentation.pinKey("SEQ",17781));assertNull(Native950BossPresentation.pinKey("HEAD_ICON",1));}
    @Test public void passiveWikiActorsKeepZeroSpeedAndAccuracyWithoutWeakeningActiveValidation(){
        Map<String,String> row=new LinkedHashMap<String,String>(Native950BossDataTable.load("king-black-dragon","profiles.tsv").get(0));
        row.put("speedTicks","0");row.put("aggressive","false");for(String key:new String[]{"accMelee","accRanged","accMagic","accNecro","maxMelee","maxRanged","maxMagic","maxNecro"})row.put(key,"0");
        Native950BossProfiles.Row crystal=Native950BossProfiles.parse(row);assertEquals(0,crystal.speedTicks);assertEquals(0,crystal.accuracy[0]);
        row.put("maxMelee","2000");assertEquals(2000,Native950BossProfiles.parse(row).maxLifePoints[0]);
        row.put("aggressive","true");refuses(()->Native950BossProfiles.parse(row));row.put("aggressive","false");row.put("speedTicks","4");refuses(()->Native950BossProfiles.parse(row));row.put("speedTicks","0");row.put("accMagic","1");refuses(()->Native950BossProfiles.parse(row));
    }    private static List<Map<String,String>> read(String s){try{return Native950BossDataTable.read(new BufferedReader(new StringReader(s)),"test");}catch(IOException e){throw new AssertionError(e);}}
    private static Map<String,String> attack(String name,String weights){Map<String,String> m=new LinkedHashMap<String,String>();String[] columns="attack form type hardness minLp maxLp prayer accuracy resolve telegraphTicks cooldownTicks weights splash effects page section revid quote approx".split(" ");String[] values={name,"50","MELEE","-","0","864","0.5","ROLL","LANDING","2","4",weights,"-","-","King Black Dragon","infobox","37180183","max_melee = 864","-"};for(int i=0;i<columns.length;i++)m.put(columns[i],values[i]);return m;}
    private static void refuses(Runnable f){try{f.run();fail("Expected refusal");}catch(IllegalArgumentException expected){}}
}