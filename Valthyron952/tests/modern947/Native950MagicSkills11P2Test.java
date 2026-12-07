package modern947;

import com.rs.game.player.client.Native950Hexes;
import com.rs.game.player.client.Native950LunarOthers;
import com.rs.game.player.client.Native950LunarSpells;
import com.rs.game.player.client.Native950Magic;
import com.rs.game.player.client.Native950NpcContact;
import com.rs.game.player.client.Native950SpellTargets;
import com.rs.game.player.client.Native950TargetModifiers;
import com.rs.game.player.client.Native950TelekineticGrab;
import org.junit.Test;
import static org.junit.Assert.*;

/** SKILLS11P2 magic: hex table, spell target masks and the other wiki constants of pass 2 (RuneScape Wiki, 29 Sep 2026). */
public final class Native950MagicSkills11P2Test {
    @Test public void hexTableMatchesTheWiki() {
        // Confuse 5% / Stagger 10% hit chance, Weaken 5% / Enfeeble 10% damage dealt, Curse 5% / Vulnerability 10% damage taken.
        Object[][] wiki = {
            {14739, "hit_chance", 0.95D, Native950TargetModifiers.HEX_ACCURACY}, {14792, "hit_chance", 0.90D, Native950TargetModifiers.HEX_ACCURACY},
            {14745, "damage_dealt", 0.95D, Native950TargetModifiers.HEX_DAMAGE}, {14787, "damage_dealt", 0.90D, Native950TargetModifiers.HEX_DAMAGE},
            {14749, "damage_taken", 1.05D, Native950TargetModifiers.HEX_VULNERABILITY}, {14784, "damage_taken", 1.10D, Native950TargetModifiers.HEX_VULNERABILITY},
        };
        for (Object[] row : wiki) {
            int struct = (Integer) row[0];
            assertEquals(row[1], Native950Hexes.stat(struct).name().toLowerCase());
            assertEquals((Double) row[2], Native950Hexes.factor(struct), 1e-9);
            assertEquals(row[3], Native950Hexes.family(struct));
            // Duration comes from the Wiki. Param8115 is buff sorting priority, despite the old field name.
            assertEquals(60_000L, Native950Hexes.durationMillis(null, Native950Magic.spell(struct)));
        }
        assertEquals(31273, Native950Hexes.MAGIC_MASTER_CAPE);
    }

    @Test public void targetMasksFollowEachSpellsOwnTarget() {
        assertEquals(Native950SpellTargets.GROUND, Native950SpellTargets.targetMask(Native950Magic.spell(14757)));   // Telekinetic Grab
        assertEquals(Native950SpellTargets.NPC_TARGET, Native950SpellTargets.targetMask(Native950Magic.spell(14739))); // Confuse
        assertEquals(Native950SpellTargets.NPC_TARGET, Native950SpellTargets.targetMask(Native950Magic.spell(14750))); // Bind
        assertEquals(Native950SpellTargets.ITEM, Native950SpellTargets.targetMask(Native950Magic.spell(14770)));       // High Level Alchemy
        assertEquals(Native950SpellTargets.OBJECT, Native950SpellTargets.targetMask(Native950Magic.spell(14783)));     // Charge Air Orb
        assertEquals(Native950SpellTargets.PLAYER, Native950SpellTargets.targetMask(Native950Magic.spell(14795)));     // Teleport Block
        assertEquals(Native950SpellTargets.PLAYER, Native950SpellTargets.targetMask(Native950Magic.spell(14788)));     // Tele-other Lumbridge
        assertEquals(Native950SpellTargets.PLAYER, Native950SpellTargets.targetMask(Native950Magic.spell(Native950LunarSpells.HEAL_OTHER)));
        assertEquals(Native950SpellTargets.OBJECT, Native950SpellTargets.targetMask(Native950Magic.spell(Native950LunarSpells.FERTILE_SOIL)));
        assertEquals(Native950SpellTargets.ITEM, Native950SpellTargets.targetMask(Native950Magic.spell(Native950LunarSpells.PLANK_MAKE)));
        assertEquals(0, Native950SpellTargets.targetMask(Native950Magic.spell(14746)));                                // Air Strike: autocast
        assertEquals(0, Native950SpellTargets.targetMask(Native950Magic.spell(Native950LunarSpells.HUMIDIFY)));
        // Event bits 11..16 of the seven-bit use-on window (client 0x14019f4e8).
        assertEquals(1 << 11, Native950SpellTargets.GROUND);
        assertEquals(1 << 14, Native950SpellTargets.PLAYER);
        assertEquals(1 << 16, Native950SpellTargets.ITEM);
    }

    @Test public void otherWikiValues() {
        assertEquals(24121, Native950TelekineticGrab.BLOODWOOD_LOGS);
        assertEquals(43D, Native950TelekineticGrab.XP, 0);
        assertEquals(0.75D, Native950LunarOthers.HEAL_SHARE, 0);
        assertEquals(0.11D, Native950LunarOthers.HEAL_MINIMUM, 0);
        assertEquals(17, Native950LunarOthers.HEAL_COOLDOWN_TICKS);
        assertEquals(3, Native950LunarSpells.VENGEANCE_GROUP_RADIUS);   // 7x7
        assertEquals(50, Native950LunarSpells.VENGEANCE_GROUP_MAX);
        assertTrue(Native950NpcContact.index("Dark mage") >= 0 && Native950NpcContact.index("The Raptor") >= 0);
        assertEquals(-1, Native950NpcContact.index("Cyrisus (healthy)"));
    }
}
