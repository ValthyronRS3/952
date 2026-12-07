package com.rs.game.player.client;

import com.rs.game.player.actions.mining.defs.RockDefinitions;
import org.junit.Test;
import static org.junit.Assert.*;

/** Shared original skill policy and cache-name admission for Native 950 Mining. */
public class Native950MiningTest {

    @Test
    public void originalOrdinaryRockNamesSelectTheirExistingDefinitions() {
        String[] names = {
            "Clay rock", "Soft clay rock", "Copper rock", "Tin rock", "Iron rock", "Silver rock",
            "Coal rock", "Sandstone rock", "Gold rock", "Mithril rock", "Adamantite rock",
            "Luminite rock", "Granite rock", "Runite rock", "Orichalcite rock", "Drakolith rock",
            "Phasmatite rock", "Necrite rock", "Banite rock", "Light animica rock", "Dark animica rock",
            "Common gem rock", "Uncommon gem rock", "Precious gem rock", "Rare gem rock"
        };
        RockDefinitions[] types = {
            RockDefinitions.CLAY, RockDefinitions.SOFT_CLAY, RockDefinitions.Copper_Ore, RockDefinitions.Tin_Ore,
            RockDefinitions.Iron_Ore, RockDefinitions.Silver_Ore, RockDefinitions.Coal_Ore, RockDefinitions.Sandstone_Ore,
            RockDefinitions.Gold_Ore, RockDefinitions.Mithril_Ore, RockDefinitions.Adamant_Ore,
            RockDefinitions.LUMINITE_ORE, RockDefinitions.Granite_Ore, RockDefinitions.Runite_Ore,
            RockDefinitions.ORICHALCITE_ORE, RockDefinitions.DRAKOLITH_ORE, RockDefinitions.PHASMATITE_ORE,
            RockDefinitions.NECRITE_ORE, RockDefinitions.BANE_ORE, RockDefinitions.LIGHT_ORE, RockDefinitions.DARK_ORE,
            RockDefinitions.GEM_ROCK, RockDefinitions.GEM_ROCK, RockDefinitions.GEM_ROCK, RockDefinitions.GEM_ROCK
        };
        for (int i = 0; i < names.length; i++) {
            assertSame(names[i], types[i],
                    Native950Mining.definition(names[i], new String[]{"Mine", null, null, "Prospect", null}));
        }
    }

    @Test
    public void aNameWithoutACacheMineOperationCannotRunTheAction() {
        assertNull(Native950Mining.definition("Copper rock", new String[]{"Prospect"}));
        assertNull(Native950Mining.definition("Iron rock", null));
        assertNull(Native950Mining.definition(null, new String[]{"Mine"}));
    }

    @Test
    public void repurposedObjectsAndQuestResourcesDoNotFallThroughToOrdinaryOres() {
        for (String name : new String[]{
            "Punishment rock", "Feldip swamp rock", "Rockslide", "Convenient rock", "Mossy rock", "Rock", "Tree"
        }) {
            assertNull(name, Native950Mining.definition(name, new String[]{"Mine"}));
        }
    }

    @Test
    public void rockMenuMayMoveSlotsWithoutInventingAnOperation() {
        assertSame(RockDefinitions.Copper_Ore,
                Native950Mining.definition("COPPER ROCK", new String[]{null, null, "Mine"}));
        assertNull(Native950Mining.definition("Copper rock", new String[]{"Chop down"}));
    }

    /** Module:MiningPicks/Data: every pickaxe in the 950 cache, strongest damage roll first. */
    @Test
    public void pickaxeProgressionIsOrderedAndCoversTiers() {
        Native950Mining.PickaxeDef[] pickaxes = Native950Mining.PICKAXES;
        assertEquals(59, pickaxes.length);
        for (int i = 0; i < pickaxes.length - 1; i++)
            assertTrue("Pickaxes must be sorted descending by damage: " + pickaxes[i].itemId,
                    pickaxes[i].maxDamage >= pickaxes[i + 1].maxDamage);

        assertEquals(57195, pickaxes[0].itemId); // Pickaxe of life and death: 55-160, 275 penetration
        assertEquals(100, pickaxes[0].level);
        assertEquals(55, pickaxes[0].minDamage);
        assertEquals(160, pickaxes[0].maxDamage);
        assertEquals(275, pickaxes[0].penetration);
        assertEquals(36191, pickaxes[0].animationId);

        boolean bronze = false, mithril = false, adze = false, armyAxe = false, banePlusFour = false;
        for (Native950Mining.PickaxeDef pickaxe : pickaxes) {
            if (pickaxe.itemId == 1265) {
                bronze = true;
                assertEquals(1, pickaxe.level);
                assertEquals(3, pickaxe.minDamage);
                assertEquals(7, pickaxe.maxDamage);
                assertEquals(0, pickaxe.penetration);
                assertEquals(32540, pickaxe.animationId);
                assertTrue(pickaxe.toolbelt);
            }
            if (pickaxe.itemId == 45494) {
                mithril = true;
                assertEquals(30, pickaxe.level);
                assertEquals(15, pickaxe.minDamage);
                assertEquals(45, pickaxe.maxDamage);
                assertEquals(30, pickaxe.penetration);
            }
            if (pickaxe.itemId == 13661) { // Inferno adze: level 50, 28-78, 75 penetration; no belt option
                adze = true;
                assertEquals(50, pickaxe.level);
                assertEquals(28, pickaxe.minDamage);
                assertEquals(78, pickaxe.maxDamage);
                assertEquals(75, pickaxe.penetration);
                assertFalse(pickaxe.toolbelt);
            }
            if (pickaxe.itemId == 21340) { // Dwarven army axe: tier 1 and no "Add to tool belt" option in the cache
                armyAxe = true;
                assertFalse(pickaxe.toolbelt);
            }
            if (pickaxe.itemId == 45162) { // Bane pickaxe + 4 animates with its family's top sequence
                banePlusFour = true;
                assertEquals(45154, pickaxe.familyBase);
                assertEquals(32607, pickaxe.animationId);
            }
        }
        assertTrue(bronze && mithril && adze && armyAxe && banePlusFour);
    }

    @Test
    public void ordinaryRockDefinitionsRetainOriginalRequirements() {
        assertEquals(1, RockDefinitions.Copper_Ore.getLevel());
        assertEquals(436, RockDefinitions.Copper_Ore.getOreId());
        assertEquals(10, RockDefinitions.Iron_Ore.getLevel());
        assertEquals(440, RockDefinitions.Iron_Ore.getOreId());
        assertEquals(30, RockDefinitions.Mithril_Ore.getLevel());
        assertEquals(447, RockDefinitions.Mithril_Ore.getOreId());
        assertEquals(40, RockDefinitions.Adamant_Ore.getLevel());
        assertEquals(449, RockDefinitions.Adamant_Ore.getOreId());
        assertEquals(50, RockDefinitions.Runite_Ore.getLevel());
        assertEquals(451, RockDefinitions.Runite_Ore.getOreId());
        assertEquals(80, RockDefinitions.BANE_ORE.getLevel());
        assertEquals(21778, RockDefinitions.BANE_ORE.getOreId());
        assertEquals(90, RockDefinitions.LIGHT_ORE.getLevel());
        assertEquals(44830, RockDefinitions.LIGHT_ORE.getOreId());
        assertEquals(90, RockDefinitions.DARK_ORE.getLevel());
        assertEquals(44832, RockDefinitions.DARK_ORE.getOreId());
    }
    @Test
    public void staminaUnlocksAt15AndFollowsMiningAndVisibleAgilityMilestones() {
        assertEquals(0, Native950Mining.staminaCapacity(14,99));
        int[] levels={15,18,19,25,26,32,33,45,46,56,57,66,67,70,71,87,88,99};
        int[] capacity={31,31,41,41,51,51,61,61,71,71,81,81,91,91,101,101,111,111};
        for(int i=0;i<levels.length;i++)assertEquals("Mining level "+levels[i],capacity[i],Native950Mining.staminaCapacity(levels[i],1));
        assertEquals(209,Native950Mining.staminaCapacity(99,99));
        assertEquals(220,Native950Mining.staminaCapacity(99,110));
    }
    @Test
    public void depletedStaminaHasRealPenaltyOnlyAfterUnlockAndUiUsesPercentage() {
        assertEquals(1.0,Native950Mining.staminaMultiplier(14,0,0),0);
        assertEquals(1.0,Native950Mining.staminaMultiplier(15,31,31),0);
        assertEquals(0.9,Native950Mining.staminaMultiplier(15,21,31),0);
        assertEquals(0.2,Native950Mining.staminaMultiplier(15,0,31),0);
        assertEquals(100,Native950Mining.staminaPercent(209,209));
        assertEquals(52,Native950Mining.staminaPercent(109,209));
        assertEquals(0,Native950Mining.staminaPercent(-1,209));
    }
}
