package com.rs.game.player.client;

import org.junit.Test;

import static com.rs.game.player.client.Native950QTheKnightsSword.*;
import static org.junit.Assert.*;

/** The Knight's Sword: the legal (stage, flags) table and the blurite Mining row, without a cache. */
public class Native950QTheKnightsSwordTest {
    private final Native950QTheKnightsSword quest = new Native950QTheKnightsSword();

    @Test
    public void everyRowTheQuestWritesIsLegalAndNothingElse() {
        for (int stage = 0; stage <= 6; stage++) assertTrue("stage " + stage, quest.legal(stage, 0));
        assertTrue(quest.legal(MATERIALS, SWORD_GIVEN));
        assertTrue(quest.legal(COMPLETE, 0));
        assertTrue(quest.legal(COMPLETE, LAMP_USED));
        for (int stage = 0; stage < MATERIALS; stage++) for (int flags = 1; flags < 8; flags++) assertFalse(stage + "/" + flags, quest.legal(stage, flags));
        assertFalse(quest.legal(MATERIALS, LAMP_USED));
        assertFalse(quest.legal(MATERIALS, SWORD_GIVEN | LAMP_USED));
        assertFalse(quest.legal(COMPLETE, SWORD_GIVEN));
        assertFalse(quest.legal(COMPLETE, LAMP_USED | 4));
        assertFalse(quest.legal(COMPLETE + 1, 0));
        assertFalse(quest.legal(-1, 0));
    }

    @Test
    public void stagesStayInsideTheCacheRange() {
        int[] stages = {STARTED, RELDO_TOLD, PIE_EATEN, PICTURE_ASKED, PORTRAIT_NAMED, MATERIALS, COMPLETE};
        for (int i = 0; i < stages.length; i++) assertEquals("monotonic from the cache's started value 1", i + 1, stages[i]);
        assertEquals("varp 2547 completes at 7", 7, COMPLETE);
        assertEquals(VYVIN_CYCLE, VYVIN_WATCH + VYVIN_AWAY);
        assertTrue(VYVIN_AWAY > 3 && VYVIN_WATCH > VYVIN_AWAY);
    }

    @Test
    public void bluriteRockIsAMiningTableRowFromItsInfobox() {
        // RS3 wiki "Blurite rock" {{Infobox ores}}: level 10, hardness 15, hp 150, multiplier 0.7, core No, output Blurite ore.
        Native950MiningData.Rock rock = Native950MiningData.rock("Blurite rock");
        assertNotNull(rock);
        assertEquals("blurite", rock.key);
        assertEquals(10, rock.level);
        assertEquals(150, rock.durability);
        assertEquals(15, rock.hardness);
        assertEquals(0.70, rock.xpMultiplier, 1e-9);
        assertFalse(rock.core);
        assertEquals(BLURITE_ORE, rock.outputItem);
        assertEquals(1, rock.quantity);
        assertEquals('-', rock.geodeType);
        assertFalse(rock.rockertunity);
        assertTrue(Native950MiningData.isOutput(BLURITE_ORE));
    }
}
