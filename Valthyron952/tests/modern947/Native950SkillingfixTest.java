package com.rs.game.player.client;

import com.rs.game.player.Skills;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

/** r6 skillingfix pure tables: skillcape catalogue, portent levels and Daemonheim food life points (no cache). */
public class Native950SkillingfixTest {
    @Test public void capeCatalogueCoversEveryDecayingSkillWithItsCacheBoostOp() {
        Map<Integer, Integer> perSkill = new HashMap<>();
        int op4 = 0;
        for (Native950SkillcapeBoost.Cape cape : Native950SkillcapeBoost.capes()) {
            perSkill.merge(cape.skill, 1, Integer::sum);
            assertNotEquals("Summoning points never decay here", Skills.SUMMONING, cape.skill);
            assertNotEquals("Invention never decays here", Skills.INVENTION, cape.skill);
            if (cape.skill == Skills.MAGIC) assertEquals(cape.name, 6, cape.boostOp);          // param 1211
            else if (cape.item == 29188) assertEquals(cape.name, 2, cape.boostOp);            // param 528
            else { assertEquals(cape.name, 4, cape.boostOp); op4++; }                         // param 530
        }
        assertEquals(217, Native950SkillcapeBoost.capes().size());
        assertEquals(27, perSkill.size());
        for (Map.Entry<Integer, Integer> row : perSkill.entrySet())
            assertEquals(Skills.SKILL_NAME[row.getKey()], row.getKey() == Skills.DIVINATION ? 9 : 8, (int) row.getValue());
        assertEquals(217 - 8 - 1, op4);
        for (int id : new int[]{9753, 9754, 31270, 34250, 34251, 53770, 53798, 53827}) assertEquals(Skills.DEFENCE, Native950SkillcapeBoost.cape(id).skill);
        for (int id : new int[]{9792, 9793, 31285, 34278, 34279, 53785, 53812, 53841}) assertEquals(Skills.MINING, Native950SkillcapeBoost.cape(id).skill);
        for (int id : new int[]{9798, 9799, 31287, 34282, 34283, 53787, 53814, 53843}) assertEquals(Skills.FISHING, Native950SkillcapeBoost.cape(id).skill);
        assertNull("Retro capes carry no worn ops", Native950SkillcapeBoost.cape(34620));
    }

    @Test public void portentTablesAreTheWikiLifePointsAndConstitutionLevels() {
        int[] ids = {29239, 29241, 29243, 29245, 29247, 29249, 29251, 29253, 29255, 29257};
        int[] levels = {10, 15, 25, 30, 40, 50, 62, 80, 88, 93};
        for (int tier = 0; tier < ids.length; tier++) {
            assertEquals(levels[tier], Native950Portents.constitutionFor(ids[tier]));
            assertEquals(levels[tier], Native950Portents.constitutionFor(29259 + tier));
        }
        assertEquals(-1, Native950Portents.constitutionFor(29240));
    }

    @Test public void daemonheimFoodHealsTheWikiLifePointsInEngineUnits() {
        int[] wiki = {200, 250, 500, 750, 1000, 1250, 1500, 1750, 2000, 2250};
        assertArrayEquals(wiki, Native950DaemonheimResources.FOOD_HEAL_LP);
        for (int lp : wiki) assertEquals("whole engine units", 0, lp % 10);
    }
}
