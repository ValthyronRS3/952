package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import org.junit.*;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.Assert.*;

/** Pure fourth-pass Crafting logic: the crush roll, thread cadence, skill map and the row table. */
public class Native950CraftingFourthPassTest {
    private Player player;private EmbeddedChannel channel;

    @Before public void setup(){
        channel=new EmbeddedChannel();
        player=Player.createNative950("crafting-fourthpass",new WorldTile(3217,3258,0),channel);
        player.setActive(true);
        List<Native950ItemCatalog.Entry> rows=new ArrayList<>();
        for(int id:new int[]{1733,1734,1741,1743,1059,41208})rows.add(new Native950ItemCatalog.Entry(id,"Item "+id,id==1733||id==1734,new String[5]));
        Native950Skilling.attach(player,new Native950Containers(player,new Native950ItemCatalog(rows)));
    }
    @After public void close(){player.getActionManager().forceStop();Native950Skilling.detach(player);channel.finishAndReleaseAll();}

    private static Native950Production.Recipe sew(int input,int output,int... tools){
        return new Native950Production.Recipe("Sew: item "+output,Skills.CRAFTING,1,10,-1,1,
                new Item[]{new Item(input,1)},new Item[]{new Item(output,1)},tools);
    }

    // ---- skilling success function (RS Wiki: Skilling success chance) ----

    @Test public void interpolationMatchesTheWikiFormula(){
        assertEquals(128,Native950CraftingFourthPass.interpolate(128,250,1));
        assertEquals(250,Native950CraftingFourthPass.interpolate(128,250,99));
        assertEquals(100,Native950CraftingFourthPass.interpolate(100,245,1));
        assertEquals(245,Native950CraftingFourthPass.interpolate(100,245,99));
        // low + floor((high-low)*(level-1)/98): jade at level 50 is 100 + floor(145*49/98) = 172.
        assertEquals(172,Native950CraftingFourthPass.interpolate(100,245,50));
        assertEquals(189,Native950CraftingFourthPass.interpolate(128,250,50));
        // The level input is never clamped to 99.
        assertTrue(Native950CraftingFourthPass.interpolate(128,250,120)>250);
    }
    @Test public void interpolationNeverDecreasesWithLevel(){
        int previous=Integer.MIN_VALUE;
        for(int level=1;level<=99;level++){
            int value=Native950CraftingFourthPass.interpolate(128,250,level);
            assertTrue("level "+level,value>=previous);previous=value;
        }
    }
    @Test public void onlySemiPreciousGemsCanCrushAndOnlyBelowFifty(){
        // A roll under 10000*interpolate succeeds; the roll space is 0..2,550,000.
        assertTrue(Native950CraftingFourthPass.cutSucceeds(1625,1,0));
        assertFalse(Native950CraftingFourthPass.cutSucceeds(1625,1,1280000));
        assertTrue(Native950CraftingFourthPass.cutSucceeds(1625,1,1279999));
        assertFalse(Native950CraftingFourthPass.cutSucceeds(1627,13,2550000));
        assertFalse(Native950CraftingFourthPass.cutSucceeds(1629,49,2550000));
        assertTrue(Native950CraftingFourthPass.cutSucceeds(1629,50,2550000));
        // Every other gem always cuts, at any level and any roll.
        for(int uncut:new int[]{1623,1621,1619,1617,1631,6571,31853,56398,21345})
            assertTrue("uncut "+uncut,Native950CraftingFourthPass.cutSucceeds(uncut,1,2550000));
    }
    @Test public void crushedExperienceFollowsTheGem(){
        assertEquals(3.8,Native950CraftingFourthPass.crushedXp(1625),1e-9);
        assertEquals(5.0,Native950CraftingFourthPass.crushedXp(1627),1e-9);
        assertEquals(5.0,Native950CraftingFourthPass.crushedXp(1629),1e-9);
        assertEquals(0.0,Native950CraftingFourthPass.crushedXp(1623),1e-9);
    }

    // ---- thread spools (RS Wiki: Thread) ----

    @Test public void threadIsRequiredOnlyWhenTheRecordListsIt(){
        assertFalse(Native950CraftingFourthPass.usesThread(sew(1741,1059,1733)));
        assertTrue(Native950CraftingFourthPass.usesThread(sew(1743,41208,1733,1734)));
        assertEquals(5,Native950CraftingFourthPass.threadUses(sew(1741,1059,1733)));
        assertEquals(4,Native950CraftingFourthPass.threadUses(sew(1743,41208,1733,1734)));
    }
    @Test public void aSpoolSurvivesAcrossSeparateActions(){
        assertTrue(Native950Skilling.giveItem(player,1733,1));
        assertTrue(Native950Skilling.giveItem(player,1734,1));
        assertTrue(Native950Skilling.giveItem(player,1743,6));
        Native950Production.Recipe hard=sew(1743,41208,1733,1734);
        for(int batch=0;batch<2;batch++){
            assertTrue(player.getActionManager().setAction(new Native950CraftingAction(hard,2)));
            for(int tick=0;tick<20;tick++)player.getActionManager().process();
        }
        // Two actions of two completions each exhaust exactly one four-use hard-leather spool.
        assertEquals(4,player.getInventory().items.getNumberOf(41208));
        assertEquals(0,player.getInventory().items.getNumberOf(1734));
        assertEquals(1,player.getInventory().items.getNumberOf(1733));
        assertEquals(0,Native950CraftingAction.threadLeft(player));
    }
    @Test public void plainLeatherNeverTouchesTheSpool(){
        assertTrue(Native950Skilling.giveItem(player,1733,1));
        assertTrue(Native950Skilling.giveItem(player,1734,1));
        assertTrue(Native950Skilling.giveItem(player,1741,8));
        assertTrue(player.getActionManager().setAction(new Native950CraftingAction(sew(1741,1059,1733),8)));
        for(int tick=0;tick<40;tick++)player.getActionManager().process();
        assertEquals(8,player.getInventory().items.getNumberOf(1059));
        assertEquals(1,player.getInventory().items.getNumberOf(1734));
    }

    // ---- production-category map and the row table ----

    @Test public void productionCategoriesMapOntoThisEnginesSkills(){
        assertEquals(Skills.CRAFTING,Native950CraftingFourthPass.skillOf(11));
        assertEquals(Skills.RUNECRAFTING,Native950CraftingFourthPass.skillOf(12));
        assertEquals(Skills.MINING,Native950CraftingFourthPass.skillOf(13));
        assertEquals(Skills.SMITHING,Native950CraftingFourthPass.skillOf(14));
        assertEquals(Skills.FISHING,Native950CraftingFourthPass.skillOf(15));
        assertEquals(Skills.COOKING,Native950CraftingFourthPass.skillOf(16));
        assertEquals(Skills.WOODCUTTING,Native950CraftingFourthPass.skillOf(18));
        assertEquals(Skills.FARMING,Native950CraftingFourthPass.skillOf(21));
        assertEquals(Skills.HUNTER,Native950CraftingFourthPass.skillOf(23));
        assertEquals(Skills.DIVINATION,Native950CraftingFourthPass.skillOf(26));
        assertEquals(Skills.PRAYER,Native950CraftingFourthPass.skillOf(7));
        assertEquals(-1,Native950CraftingFourthPass.skillOf(0));
        assertEquals(-1,Native950CraftingFourthPass.skillOf(99));
    }
    @Test public void theRowTableIsWellFormedAndFreeOfDuplicates(){
        Set<String> seen=new HashSet<>();int rows=0,pins=0;
        for(String[] cells:table()){
            String family=cells[0];
            int id=Integer.parseInt(cells[1].trim());
            assertTrue("id "+id,id>0&&id<=(family.equals("object")?400000:65534));
            if(family.equals("object")||family.equals("npc")||family.equals("sequence")||family.equals("item")){pins++;
                assertTrue("duplicate pin "+family+"."+id,seen.add(family+"."+id));continue;}
            rows++;
            int animation=Integer.parseInt(cells[2].trim()),delay=Integer.parseInt(cells[3].trim());
            assertTrue("animation "+animation,animation==-1||animation>0);
            assertTrue("delay "+delay,delay>=0&&delay<=20);
            assertTrue("duplicate row "+family+"."+id+"."+cells[4],seen.add(family+"."+id+"."+cells[4]));
            for(String part:cells[4].split(","))if(!part.trim().isEmpty())Integer.parseInt(part.trim());
            for(String part:cells[5].split(","))if(!part.trim().isEmpty())Integer.parseInt(part.trim());
            for(String part:cells[6].split(","))if(!part.trim().isEmpty()){
                String[] pair=part.trim().split(":");assertTrue(pair.length<=2);
                Integer.parseInt(pair[0]);if(pair.length==2)Integer.parseInt(pair[1]);
            }
        }
        assertEquals(rows,Native950CraftingFourthPass.rowCount());
        assertTrue("expected the whole fourth-pass table, got "+rows,rows>300);
        assertTrue("expected station/NPC pins, got "+pins,pins>50);
    }
    @Test public void everyRowFamilyIsRoutedSomewhere(){
        Set<String> families=new TreeSet<>();
        for(String[] cells:table()){
            String family=cells[0];
            if(family.equals("object")||family.equals("npc")||family.equals("sequence")||family.equals("item"))continue;
            families.add(family);
        }
        Set<String> routed=new HashSet<>(Arrays.asList("Spin","Weave","Pottery","Fire pottery","Sand",
                "Jewellery","Silver","Melt glass","Tan","Tan dear","Tan free"));
        for(String family:Native950Crafting.INVENTORY_FAMILIES)routed.add(family.substring(0,family.length()-1));
        for(String family:families)assertTrue("unrouted family "+family,routed.contains(family));
    }
    @Test public void everyPinnedIdentityHasASha256Entry(){
        Properties pins=new Properties();
        try(InputStream in=Native950CraftingFourthPass.class.getResourceAsStream("/native950/crafting-fourthpass-950.properties")){
            assertNotNull(in);pins.load(in);
        }catch(java.io.IOException e){throw new AssertionError(e);}
        assertTrue("expected pins, got "+pins.size(),pins.size()>400);
        for(String key:pins.stringPropertyNames()){
            assertTrue("key "+key,key.matches("(item|struct|sequence|object|npc)\\.[0-9]+"));
            assertTrue("hash "+key,pins.getProperty(key).matches("[0-9a-f]{64}"));
        }
        for(String[] cells:table()){
            String family=cells[0];
            if(!family.equals("object")&&!family.equals("npc")&&!family.equals("sequence")&&!family.equals("item"))continue;
            assertNotNull(family+"."+cells[1].trim()+" is not pinned",pins.getProperty(family+"."+cells[1].trim()));
        }
    }
    private static List<String[]> table(){
        List<String[]> rows=new ArrayList<>();
        try(InputStream in=Native950CraftingFourthPass.class.getResourceAsStream("/native950/crafting-fourthpass-950.tsv")){
            assertNotNull("crafting-fourthpass-950.tsv",in);
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
            String line;
            while((line=reader.readLine())!=null){
                if(line.isEmpty()||line.startsWith("#"))continue;
                String[] cells=line.split("\t",-1);
                assertTrue("row needs seven columns: "+line,cells.length==7);
                rows.add(cells);
            }
        }catch(java.io.IOException e){throw new AssertionError(e);}
        return rows;
    }
}
