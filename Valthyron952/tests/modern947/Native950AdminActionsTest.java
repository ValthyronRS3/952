package com.rs.game.player.client;

import org.junit.Test;
import static org.junit.Assert.*;

/** Bounds and typed allowlists at the final action boundary, independent of client prompts. */
public class Native950AdminActionsTest {
    @Test public void rejectsInputOutsideNativeWorldAndSpawnBounds() {
        invalid("travel_coordinates","16384 3200 0");
        invalid("travel_coordinates","3200 3200 4");
        invalid("travel_offset","-65 0");
        invalid("object_spawn","1 23 0");
        invalid("object_spawn","1 10 4");
        invalid("npc_spawn","-1");
        invalid("npc_animation","65536 goblin");
        invalid("item_give","995 0");
        invalid("item_give","995 1000001");
        invalid("item_give","16777215 1");
        invalid("self_damage","1001");
        assertEquals("3200 3201 0",valid("travel_coordinates","  3200   3201  0 "));
        assertEquals("995 1000000",valid("item_give","995 1000000"));
    }

    @Test public void preventsInjectedCommandsAndQuestVerbs() {
        invalid("quest_reset","cooks assistant complete");
        invalid("quest_complete","9999999999999999999999999");
        invalid("boss_reset","telos reset");
        invalid("bar_mode","full;reset");
        invalid("item_give","995 1\n::tele 0 0");
        invalid("qa_mark","<col=ff0000>oops");
        invalid("qa_mark","\nleading control");
        invalid("self_status","unused argument");
        assertEquals("cook's assistant",valid("quest_status","Cook's Assistant"));
    }

    @Test public void protectsConstitutionAndSkillCaps() {
        invalid("skill_set","3 9");
        invalid("skill_set","1 120");
        invalid("skill_set","0 121");
        invalid("skill_set","29 1");
        assertEquals("3 10",valid("skill_set","3 10"));
        assertEquals("0 120",valid("skill_set","0 120"));
        assertEquals("26 120",valid("skill_set","26 120"));
    }

    @Test public void boundedSearchUsesExplicitContinuationInsteadOfWholeCacheScan() {
        assertEquals("rune | 0",valid("item_search","rune"));
        assertEquals("goblin | 512",valid("npc_search","  Goblin | 512  "));
        invalid("item_search","a");
        invalid("item_search","rune | -1");
        invalid("object_search","bank | 0 | 512");
    }

    @Test public void dangerousMutationsRequireConfirmationAndSearchFindsStableIds() {
        for(String id:new String[]{"item_give","item_bank","item_remove","skill_set","skill_max",
                "abilities_unlock","quest_reset","quest_complete","boss_reset","object_save",
                "object_remove","npc_spawn","player_bring","player_kick","server_broadcast"})
            assertTrue(id,Native950AdminActions.find(id).confirmation);
        assertTrue(Native950AdminActions.find("quest_complete").opensUi);
        assertFalse(Native950AdminActions.find("self_status").confirmation);
        assertEquals(1,Native950AdminActions.search("self_status").size());
        assertEquals("self_status",Native950AdminActions.search("self_status").get(0).id);
        assertTrue(Native950AdminActions.search("give item").contains(Native950AdminActions.find("item_give")));
        assertTrue(Native950AdminActions.search("backpack player").contains(Native950AdminActions.find("player_inventory")));
    }

    @Test public void executionRechecksAccessBeforeTouchingPlayerOrWorld() {
        String refused=Native950AdminActions.execute(null,null,"skill_max","");
        assertTrue(refused,refused.contains("not authorized"));
        assertTrue(Native950AdminActions.execute(null,null,"item_give","995 1").contains("not authorized"));
    }

    private static String valid(String id,String input){return Native950AdminActions.validate(Native950AdminActions.find(id),input);}
    private static void invalid(String id,String input){try{valid(id,input);fail("Accepted "+id+": "+input);}catch(IllegalArgumentException expected){assertNotNull(expected.getMessage());}}
}
