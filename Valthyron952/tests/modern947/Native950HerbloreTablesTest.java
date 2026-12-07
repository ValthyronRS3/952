package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.*;
import org.junit.*;
import static org.junit.Assert.*;

/** Pure-table checks for the fourth-pass Herblore data: no cache, no world, no scheduler. */
public class Native950HerbloreTablesTest {

    private static List<Native950HerbloreAssets.Row> rows(){return Native950HerbloreAssets.rows();}

    @Test public void tableParsesEveryAdmittedRecordExactlyOnce(){
        List<Native950HerbloreAssets.Row> rows=rows();
        assertTrue("Herblore table too small: "+rows.size(),rows.size()>=270);
        Set<String> seen=new HashSet<>();
        for(Native950HerbloreAssets.Row row:rows)
            assertTrue("Duplicate Herblore row "+row.record+"/"+row.pick,seen.add(row.record+"/"+row.pick));
    }

    @Test public void everyRowStaysInsideTheContractTheLoaderEnforces(){
        for(Native950HerbloreAssets.Row row:rows()){
            assertTrue("level "+row.level,row.level>=1&&row.level<=120);
            assertTrue("xp "+row.xp,row.xp>=0&&row.xp<=5000);
            assertTrue("returns "+row.returns,row.returns>=0&&row.returns<=30); // SKILLS11P2 herblore: master cape batches return up to 21 vials
            assertTrue("outCount "+row.outCount,row.outCount>=0&&row.outCount<=1000);
            assertTrue("record "+row.record,row.record>0&&row.record<=65534);
            assertTrue("pick "+row.pick,row.pick==0||(row.pick>0&&row.pick<=65534));
        }
    }

    /** Module:Skill calc/Herblore/data production_ticks, minus the tick the engine spends starting. */
    @Test public void cadenceMatchesTheWikiProductionTicks(){
        for(Native950HerbloreAssets.Row row:rows()){
            String group=row.group;
            int expected;
            if(group.equals("clean")||group.equals("grind")||group.equals("cgrind")||group.equals("powder"))expected=0;
            else if(group.equals("bomb")||group.equals("powerburst")||group.equals("renewal"))expected=row.variantOf==0?2:1;
            else expected=1;
            assertEquals("cadence of record "+row.record+" ("+group+")",expected,row.delay);
        }
    }

    @Test public void improvedRecipesPointAtARealBaseOfTheSameKind(){
        Map<Integer,Native950HerbloreAssets.Row> byRecord=new HashMap<>();
        for(Native950HerbloreAssets.Row row:rows())if(row.pick==0)byRecord.put(row.record,row);
        int families=0;
        for(Native950HerbloreAssets.Row row:rows()){
            if(row.variantOf==0)continue;
            families++;
            Native950HerbloreAssets.Row base=byRecord.get(row.variantOf);
            assertNotNull("record "+row.record+" names a missing base "+row.variantOf,base);
            assertEquals("record "+row.record+" changes group",base.group,row.group);
            assertTrue("record "+row.record+" is not above its base",row.level>base.level);
            assertEquals("record "+row.record+" changes the experience of its base",base.xp,row.xp,0.0001);
            assertNotEquals("a base may not be its own variant",row.record,row.variantOf);
            assertEquals("a variant may not itself be a base",0,byRecord.get(row.variantOf).variantOf);
        }
        assertTrue("no improved-recipe families found",families>=14);
    }

    /** Primal fruit pulp: eight fruits, the per-fruit yields of the wiki creation infoboxes. */
    @Test public void everyPrimalFruitCrushesIntoItsOwnYield(){
        Map<Integer,Integer> yields=new TreeMap<>();
        for(Native950HerbloreAssets.Row row:rows())if(row.group.equals("pulp"))yields.put(row.pick,row.outCount);
        assertEquals(8,yields.size());
        assertEquals(Integer.valueOf(4),yields.get(48584));
        assertEquals(Integer.valueOf(5),yields.get(48578));
        assertEquals(Integer.valueOf(5),yields.get(48588));
        assertEquals(Integer.valueOf(6),yields.get(48586));
        assertEquals(Integer.valueOf(6),yields.get(48580));
        assertEquals(Integer.valueOf(7),yields.get(48771));
        assertEquals(Integer.valueOf(7),yields.get(48582));
        assertEquals(Integer.valueOf(8),yields.get(48773));
        for(Native950HerbloreAssets.Row row:rows())if(row.group.equals("pulp")){
            assertEquals(90,row.level);assertEquals(10.0,row.xp,0.0001);assertEquals(1,row.delay);
        }
    }

    /** Primal extract improved yields are the one place the cache omits param2653 and the wiki supplies it. */
    @Test public void onlyTheDocumentedRowsOverrideTheCacheOutputCount(){
        for(Native950HerbloreAssets.Row row:rows()){
            if(row.outCount==0)continue;
            assertTrue("unexpected output override on record "+row.record,
                row.group.equals("pulp")||(row.group.equals("primal")&&row.variantOf!=0)
                ||Native950HerbloreSkills11P2.batch(row.record)!=null); // SKILLS11P2 herblore: batch records carry their count in param3860
            assertFalse("an overriding row must explain itself",row.note.isEmpty()&&row.group.equals("pulp"));
        }
    }

    /** Empty vials only come back where a vial-borne input is not reused as the product's container. */
    @Test public void onlyPotionRowsHandBackEmptyVials(){
        for(Native950HerbloreAssets.Row row:rows()){
            if(row.returns==0)continue;
            assertTrue("record "+row.record+" ("+row.group+") should not return vials",
                row.group.equals("standard")||row.group.equals("combination")||row.group.equals("adrenaline")
                ||row.group.equals("bomb")||row.group.equals("powerburst")||row.group.equals("renewal"));
        }
        assertEquals("Overload leaves five empty vials",5,returns(15333));
        assertEquals("Grand strength potion leaves two empty vials",2,returns(32958));
        assertEquals("Overload salve leaves six empty vials",6,returns(33198));
        assertEquals("Supreme overload salve leaves five empty vials",5,returns(33222));
        assertEquals("Perfect plus leaves one empty vial",1,returns(33234));
        assertEquals("Weapon poison+++ leaves one empty vial",1,returns(49117));
        assertEquals("Adrenaline crystal leaves one empty vial",1,returns(39067));
        assertEquals("An attack potion reuses its own vial",0,returns(121));
    }
    private static int returns(int record){
        for(Native950HerbloreAssets.Row row:rows())if(row.record==record)return row.returns;
        throw new AssertionError("Missing Herblore record "+record);
    }

    /**
     * Bombs, powerbursts and adrenaline renewal pour their vial-borne ingredients into a container that is not
     * a {@code Vial} (a bomb vial, a powerburst vial) or into one that is (the renewal potion itself), so the
     * leftovers are the vial-borne inputs minus the product's own vial. Every number below is that row's own
     * material list: one vial for the primal extract plus one for each further vial potion the recipe names.
     * It matches Module:Skill calc/Herblore/data remaining_vial on all nine bomb rows, on the powerbursts of
     * opportunity and masterstroke and on both adrenaline-renewal routes; the module is one short on the four
     * powerbursts that also consume a second potion (see reports/herblore.md section7 entry13).
     */
    @Test public void bombsPowerburstsAndRenewalsHandBackEveryLeftoverVial(){
        // Poison bomb: primal extract + weapon poison++; sticky and vulnerability bombs: the extract alone.
        for(int record:new int[]{48954,48955,48956})assertEquals("poison bomb record "+record,2,returns(record));
        for(int record:new int[]{48957,48958,48959,48951,48952,48953})
            assertEquals("sticky/vulnerability bomb record "+record,1,returns(record));
        // Powerbursts: the extract, plus the recipe's own extra vial potion where it has one.
        for(int record:new int[]{50880,50888,50889,49087,49111,49112})
            assertEquals("powerburst with the extract only, record "+record,1,returns(record));
        for(int record:new int[]{49095,49113,49114,49063,49105,49106,49071,49107,49108})
            assertEquals("powerburst with one extra potion, record "+record,2,returns(record));
        for(int record:new int[]{49055,49103,49104})
            assertEquals("powerburst of acceleration, record "+record,3,returns(record));
        // Adrenaline renewal keeps one of its two vials as its own container; the six-dose enhanced
        // replenishment route shatters its flask, so that vial is the product's and nothing is left over.
        for(int record:new int[]{49079,49109,49110})assertEquals("renewal from super adrenaline "+record,1,returns(record));
        for(int record:new int[]{51048,51049,51050})assertEquals("renewal from enhanced replenishment "+record,0,returns(record));
        // No row in these three families may be left without a decision.
        int seen=0;
        for(Native950HerbloreAssets.Row row:rows())
            if(row.group.equals("bomb")||row.group.equals("powerburst")||row.group.equals("renewal"))seen++;
        assertEquals("bomb, powerburst and renewal row count",33,seen);
    }

    /** The audited corrections, asserted on the table itself so a regenerated table cannot lose them. */
    @Test public void auditedLevelsAndExperienceValuesAreInTheTable(){
        assertRow(251,9,5.0);      // Clean marrentill  (was level5 /3.8)
        assertRow(253,5,3.8);      // Clean tarromin    (was level11 /5)
        assertRow(91,1,1.0);       // Guam potion (unfinished) (was0 XP)
        assertRow(111,75,1.0);     // Torstol potion (unfinished)
        assertRow(97,18,1.0);      // Harralander potion (unfinished): cache18, wiki20
        assertRow(27506,3,30.0);   // Ranging potion (3) from redberries (was Super ranging)
        assertRow(175,13,50.0);    // Antipoison (3)    (was level5 /37.5)
        assertRow(115,7,40.0);     // Strength potion (3) (was level12 /50)
        assertRow(15333,96,1000.0);// Overload (3)
        assertRow(55326,93,265.0); // Extreme necromancy (3)
        assertRow(48954,99,950.0); // Poison bomb
        assertRow(33090,92,367.5); // Extreme sharpshooter's: cache92, wiki91
    }
    private static void assertRow(int record,int level,double xp){
        for(Native950HerbloreAssets.Row row:rows())if(row.record==record&&row.pick==0){
            assertEquals("level of record "+record,level,row.level);
            assertEquals("experience of record "+record,xp,row.xp,0.0001);
            return;
        }
        throw new AssertionError("Missing Herblore record "+record);
    }

    /** Every identity the table names must be pinned, or the row is silently dead at runtime. */
    @Test public void everyRecordAndPickIsPinned()throws Exception {
        Properties pins=new Properties();
        try(InputStream in=Native950HerbloreAssets.class.getResourceAsStream("/native950/herblore-fourthpass-950.properties")){
            assertNotNull("missing Herblore pin file",in);pins.load(in);
        }
        assertTrue("pin file too small: "+pins.size(),pins.size()>=400);
        for(String key:pins.stringPropertyNames()){
            String kind=key.substring(0,key.indexOf('.'));
            assertTrue("unknown pin kind "+kind,kind.equals("item")||kind.equals("sequence")||kind.equals("struct")||kind.equals("object"));
            Integer.parseInt(key.substring(key.indexOf('.')+1));
            assertTrue("not a SHA-256 for "+key,pins.getProperty(key).matches("[0-9a-f]{64}"));
        }
        for(Native950HerbloreAssets.Row row:rows()){
            assertNotNull("unpinned record "+row.record,pins.getProperty("item."+row.record));
            if(row.pick>0)assertNotNull("unpinned alternative "+row.pick,pins.getProperty("item."+row.pick));
        }
        assertNotNull(pins.getProperty("item.229"));
        assertNotNull(pins.getProperty("item.233"));
        assertNotNull(pins.getProperty("sequence.363"));
        assertNotNull(pins.getProperty("sequence.364"));
    }

    /** The resource is a fixed file, so it may never parse partially. */
    @Test public void tableFileHasTenColumnsOnEveryLine()throws Exception {
        try(InputStream in=Native950HerbloreAssets.class.getResourceAsStream("/native950/herblore-recipes-950.tsv")){
            assertNotNull(in);
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,"ISO-8859-1"));
            int lines=0;
            for(String line;(line=reader.readLine())!=null;){
                if(line.trim().isEmpty()||line.charAt(0)=='#')continue;
                assertEquals("row: "+line,10,line.split("\t",-1).length);
                lines++;
            }
            assertEquals(rows().size(),lines);
        }
    }

    // ---------------------------------------------------------------- dose ladders and decanting

    @Test public void everyDoseLadderIsCompleteAndOwnsItsItemsAlone(){
        List<Native950HerbloreDoses.Chain> chains=Native950HerbloreDoses.chains();
        assertTrue("dose ladders too few: "+chains.size(),chains.size()>=180);
        Set<Integer> seen=new HashSet<>();
        for(Native950HerbloreDoses.Chain chain:chains){
            assertEquals("ladder "+chain.family+" length",chain.cap,chain.ids.length);
            assertTrue("ladder "+chain.family+" cap",chain.cap==4||chain.cap==6);
            assertEquals("vial ladders cap at four",chain.cap==4,chain.vial());
            assertEquals("The stated vial container returns its own empty item", "juju".equals(chain.container)?19996:chain.vial()?229:0,chain.empty);
            for(int dose=1;dose<=chain.cap;dose++){
                int id=chain.at(dose);
                assertTrue("ladder "+chain.family+" dose "+dose,id>0&&id<=65534);
                assertTrue("item "+id+" is in two ladders",seen.add(id));
                assertSame("chain lookup of "+id,chain,Native950HerbloreDoses.chain(id));
                assertEquals("dose count of "+id,dose,Native950HerbloreDoses.doses(id));
            }
            assertEquals("a ladder has no zeroth dose",0,chain.at(0));
            assertEquals("a ladder has no dose above its cap",0,chain.at(chain.cap+1));
        }
    }

    @Test public void jujuContainersHaveCanonicalLaddersAndFlasks(){
        int count=0;
        for(Native950HerbloreDoses.Chain c:Native950HerbloreDoses.chains())if("juju".equals(c.container)){
            count++;assertTrue(c.vial());assertEquals(4,c.cap);assertEquals(19996,c.empty);
            Native950HerbloreDoses.Chain flask=Native950HerbloreDoses.flask(c);
            assertNotNull("Missing matching flask for "+c.family,flask);assertEquals(6,flask.cap);assertEquals(0,flask.empty);
        }
        assertEquals(19,count);
        assertArrayEquals(new int[]{20026,20025,20024,20023},Native950HerbloreDoses.chain(20023).ids);
        assertArrayEquals(new int[]{23166,23165,23164,23163,23162,23161},Native950HerbloreDoses.chain(23161).ids);
        assertNull("The tutorial duplicate is not canonical manual decanting",Native950HerbloreDoses.chain(20043));
    }

    /** Every potion flask ladder must be reachable from the vial ladder it is filled from. */
    @Test public void everyFlaskLadderHasTheVialLadderItIsFilledFrom(){
        int pairs=0;
        for(Native950HerbloreDoses.Chain chain:Native950HerbloreDoses.chains()){
            if(!chain.vial())continue;
            Native950HerbloreDoses.Chain flask=Native950HerbloreDoses.flask(chain);
            if(flask==null)continue;
            pairs++;
            assertEquals("flask ladder of "+chain.family,6,flask.cap);
            assertFalse("a flask is not a vial",flask.vial());
            assertEquals(chain.family+" flask",flask.family);
        }
        assertTrue("no vial ladder can be poured into a flask",pairs>=60);
        assertNull("an unknown item has no ladder",Native950HerbloreDoses.chain(0));
        assertEquals(0,Native950HerbloreDoses.doses(1));
    }

    /**
     * Decanting (wiki): a full target takes nothing, a full source donating to a partly used one looks
     * like a swap, and a potion used on an empty vial halves rounding up.
     */
    @Test public void doseArithmeticMatchesTheWikiExamples(){
        Native950HerbloreDoses.Chain vials=Native950HerbloreDoses.chain(121);   // Attack potion
        Native950HerbloreDoses.Chain flasks=Native950HerbloreDoses.flask(vials);
        assertNotNull(vials);assertNotNull(flasks);
        assertEquals("a 2-dose on a 4-dose moves nothing",0,Native950HerbloreDoses.transfer(vials,2,4));
        assertEquals("a 4-dose on a 2-dose swaps them",2,Native950HerbloreDoses.transfer(vials,4,2));
        assertEquals("a 1-dose tops up a 3-dose",1,Native950HerbloreDoses.transfer(vials,1,3));
        assertEquals("a 3-dose only fits one dose into a 3-dose",1,Native950HerbloreDoses.transfer(vials,3,3));
        assertEquals("flasks take six doses",2,Native950HerbloreDoses.transfer(flasks,2,3));
        assertEquals("a full flask takes nothing",0,Native950HerbloreDoses.transfer(flasks,4,6));
        assertEquals(0,Native950HerbloreDoses.transfer(null,2,2));
        assertEquals("doses out of range never move",0,Native950HerbloreDoses.transfer(vials,0,2));
        assertArrayEquals("a 4-dose splits into two 2-doses",new int[]{2,2},Native950HerbloreDoses.splitDoses(4));
        assertArrayEquals("a 3-dose splits into a 2 and a 1",new int[]{2,1},Native950HerbloreDoses.splitDoses(3));
        assertArrayEquals("a 2-dose splits into two 1-doses",new int[]{1,1},Native950HerbloreDoses.splitDoses(2));
        assertNull("a single dose cannot be split",Native950HerbloreDoses.splitDoses(1));
        assertEquals(2428,vials.at(4));
        assertEquals(125,vials.at(1));
    }

    @Test public void onlyDoseArithmeticClaimsAnItemPair(){
        assertTrue(Native950HerbloreDoses.handles(121,2428));
        assertTrue("a potion on an empty vial splits",Native950HerbloreDoses.handles(2428,229));
        assertTrue("an empty vial on a potion is claimed so it can be refused",Native950HerbloreDoses.handles(229,2428));
        assertTrue("a potion flask is filled from a vial",Native950HerbloreDoses.handles(2428,23191));
        assertFalse("two different potions are not dose arithmetic",Native950HerbloreDoses.handles(121,139));
        assertFalse("an ingredient pair belongs to the recipe table",Native950HerbloreDoses.handles(91,221));
        assertFalse(Native950HerbloreDoses.handles(229,229));
    }

    @Test public void everyDoseAndWaterIdentityIsPinned()throws Exception {
        Properties pins=new Properties();
        try(InputStream in=Native950HerbloreAssets.class.getResourceAsStream("/native950/herblore-fourthpass-950.properties")){
            assertNotNull(in);pins.load(in);
        }
        for(String key:Native950HerbloreDoses.identities())assertNotNull("unpinned "+key,pins.getProperty(key));
        for(String key:Native950HerbloreWater.identities())assertNotNull("unpinned "+key,pins.getProperty(key));
    }

    /** The water-source census: real scenery ids on the paired surface, each with an example tile. */
    @Test public void everyWaterSourceIsADistinctSceneryIdWithATile(){
        List<Native950HerbloreWater.Source> sources=Native950HerbloreWater.sources();
        assertTrue("water sources too few: "+sources.size(),sources.size()>=20);
        Set<Integer> seen=new HashSet<>();
        for(Native950HerbloreWater.Source source:sources){
            assertTrue("duplicate water source "+source.id,seen.add(source.id));
            assertTrue("water source id "+source.id,source.id>0);
            assertTrue("water source tile "+source.x+","+source.y,source.x>2000&&source.x<4000&&source.y>2000&&source.y<4000);
            assertFalse("water source name",source.name.isEmpty());
        }
    }

    // ---------------------------------------------------------------- secondary skill contract

    private Player player;
    private EmbeddedChannel channel;
    @Before public void setup(){
        channel=new EmbeddedChannel();
        player=Player.createNative950("herblore-tables",new WorldTile(3217,3258,0),channel);
        player.setActive(true);
        List<Native950ItemCatalog.Entry> types=new ArrayList<>();
        for(int id:new int[]{48578,48966})types.add(new Native950ItemCatalog.Entry(id,"Item "+id,id==48966,new String[5]));
        Native950Skilling.attach(player,new Native950Containers(player,new Native950ItemCatalog(types)));
    }
    @After public void close(){player.getActionManager().forceStop();Native950Skilling.detach(player);channel.finishAndReleaseAll();}

    private Native950Production.Recipe crush(){
        return new Native950Production.Recipe("Grind Primal fruit pulp",Skills.HERBLORE,90,10,364,1,
            new Item[]{new Item(48578,1)},new Item[]{new Item(48966,5)}).withSecondary(Skills.COOKING,90,25);
    }

    @Test public void secondarySkillGatesAndPaysInTheSameCompletion(){
        Native950Production.Recipe recipe=crush();
        assertEquals(Skills.COOKING,recipe.secondarySkill());
        assertEquals(90,recipe.secondaryLevel());
        assertEquals(25.0,recipe.secondaryXp(),0.0001);
        player.getInventory().items.set(0,new Item(48578,1));
        player.getSkills().setLevelWithoutRefresh(Skills.HERBLORE,90);
        player.getSkills().setLevelWithoutRefresh(Skills.COOKING,89);
        assertTrue(recipe.refusal(player).contains("Cooking"));
        assertFalse(recipe.complete(player));
        assertEquals(1,player.getInventory().items.getNumberOf(48578));
        player.getSkills().setLevelWithoutRefresh(Skills.COOKING,90);
        double herblore=player.getSkills().getXp(Skills.HERBLORE),cooking=player.getSkills().getXp(Skills.COOKING);
        assertTrue(recipe.complete(player));
        assertEquals(5,player.getInventory().items.getNumberOf(48966));
        assertTrue(player.getSkills().getXp(Skills.HERBLORE)>herblore);
        assertTrue(player.getSkills().getXp(Skills.COOKING)>cooking);
    }

    @Test public void secondarySkillSurvivesAnAlternativeFamily(){
        Native950Production.Recipe recipe=crush().withAlternatives(48578,48578,48580);
        assertEquals(Skills.COOKING,recipe.secondarySkill());
        assertEquals(90,recipe.secondaryLevel());
        assertEquals(25.0,recipe.secondaryXp(),0.0001);
        assertTrue(recipe.usesInput(48580));
    }

    @Test public void plainRecipesKeepNoSecondaryAward(){
        Native950Production.Recipe recipe=new Native950Production.Recipe("Clean guam",Skills.HERBLORE,1,2.5,-1,0,
            new Item[]{new Item(199,1)},new Item[]{new Item(249,1)});
        assertEquals(-1,recipe.secondarySkill());
        assertEquals(0,recipe.secondaryLevel());
        assertEquals(0.0,recipe.secondaryXp(),0.0001);
    }

    @Test(expected=IllegalArgumentException.class) public void aSecondarySkillMayNotRepeatThePrimaryOne(){
        crush().withSecondary(Skills.HERBLORE,90,25);
    }
    @Test(expected=IllegalArgumentException.class) public void aSecondarySkillMayNotCarryANegativeAward(){
        crush().withSecondary(Skills.FISHING,50,-1);
    }
}
