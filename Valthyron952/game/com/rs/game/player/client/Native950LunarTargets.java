package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.List;

/**
 * SKILLS11 magic: Lunar spells cast at a creature. The ability book's spell-on-NPC targeting is not bound, so - like the
 * standard curses (Native950MagicTargetSpells) - the spell is reached by using the rune that pays for it on the creature:
 * an astral rune on an NPC offers <b>Monster Examine</b> (RuneScape Wiki, <i>Monster Examine</i>: level 66, 1 mind 1 cosmic
 * 1 astral, 61 XP; Dream Mentor). Retail shows the details in a panel; here they are the chat lines the report lists.
 */
public final class Native950LunarTargets {
    private Native950LunarTargets() { }

    static void npcChoices(List<Native950ProductionMenu.Choice> choices, final Player player, final NPC npc) {
        final Native950Magic.Spell spell = Native950Magic.spell(Native950LunarSpells.MONSTER_EXAMINE);
        if (spell == null || player.getSkills().getLevel(Skills.MAGIC) < spell.level) return;
        choices.add(new Native950ProductionMenu.Choice("Monster Examine (level 66, 61 XP)", (Runnable) () -> monsterExamine(player, npc, spell)));
    }

    static boolean monsterExamine(Player player, NPC npc, Native950Magic.Spell spell) {
        String gate = Native950HousingPortals.questRefusal(player, "Dream Mentor");
        if (gate != null) { player.sendMessage(gate); return false; }
        if (!Native950MagicTargetSpells.targetable(player, npc)) { player.sendMessage("You cannot see that creature clearly."); return false; }
        if (!Native950LunarSpells.pay(player, spell, new Item[0], new Item[0])) return false;
        player.setNextFaceEntity(npc);
        player.getSkills().addXp(Skills.MAGIC, Native950LunarSpells.xp(spell));
        // Monster Examine: name, combat level, life points (current / maximum).
        int lp = npc.getHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
        int max = npc.getMaxHitpoints() * Native950CombatUnits.LIFE_POINTS_PER_ENGINE_HP;
        player.sendMessage("Monster Examine: " + npc.getName() + " (combat level " + npc.getCombatLevel() + "), life points " + lp + "/" + max + ".");
        return true;
    }
}
