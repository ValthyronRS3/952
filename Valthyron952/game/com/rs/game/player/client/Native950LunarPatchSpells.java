package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * SKILLS11P2 magic: the Lunar spells cast on a farming patch from the Magic HUD (object target, opcode 90).
 * RuneScape Wiki (read 29 Sep 2026):
 * <ul>
 *   <li><i>Fertile Soil</i> (83; 15 earth 2 nature 3 astral): "treats the targeted Farming patch with supercompost and grants
 *       87 Magic experience and 18 Farming experience. Supercompost is not needed and the spell can be cast even after the
 *       farming patch has something growing in it. However, once the plants have fully grown ... 'Composting it isn't going
 *       to make it get any bigger.'"; on anything but a farming patch "Um, I don't want to fertilise that."</li>
 *   <li><i>Cure Plant</i> (66; 8 earth 1 astral): "cures a diseased Farming patch, giving 91.5 Farming and 60 Magic
 *       experience".</li>
 * </ul>
 * The patch change itself is the Farming module's (Native950Farming.magicPatch, the same compost / cure transition its
 * item paths make). Runes and XP are paid only when the patch changed.
 */
public final class Native950LunarPatchSpells {
    private Native950LunarPatchSpells() { }
    public static final double FERTILE_SOIL_FARMING = 18D, CURE_PLANT_FARMING = 91.5D;

    static boolean cast(Player p, Native950Magic.Spell spell, WorldObject patch) {
        boolean cure = spell.struct == Native950LunarSpells.CURE_PLANT;
        if (patch == null || patch.getPlane() != p.getPlane()
                || Math.max(Math.abs(patch.getX() - p.getX()), Math.abs(patch.getY() - p.getY())) > Native950SpellTargets.RANGE) {
            p.sendMessage("You are too far away to cast " + spell.name + " on that."); return false;
        }
        Item[] runes = Native950Magic.cost(p, spell);
        if (runes == null) { p.sendMessage("You do not have the runes to cast " + spell.name + ": " + Native950Magic.billOf(spell) + "."); return false; }
        String refusal = Native950Farming.magicPatch(p, patch, cure);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (runes.length > 0 && !Native950Skilling.exchange(p, runes, new Item[0]))
            throw new IllegalStateException(spell.name + " runes vanished between the check and the payment");
        Native950Ingenuity.consume(p);
        p.setNextFaceWorldTile(patch);
        if (spell.animation >= 0) p.setNextAnimation(new Animation(spell.animation));
        if (spell.graphic >= 0 && Native950PlayerEffects.isVerifiedGraphic(spell.graphic)) p.setNextGraphics(new Graphics(spell.graphic));
        p.getSkills().addXp(Skills.MAGIC, Native950LunarSpells.xp(spell));
        p.getSkills().addXp(Skills.FARMING, cure ? CURE_PLANT_FARMING : FERTILE_SOIL_FARMING);
        if (spell.struct == Native950LunarSpells.FERTILE_SOIL) Native950LeaguesGlobal.fertileSoil(p);
        Native950MagicBooks.spellCast(p, spell);
        return true;
    }
}
