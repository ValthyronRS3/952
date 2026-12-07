package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * SKILLS11P2 magic: <b>Superheat Item</b> cast on an unfinished smithing item (47068) re-heats it.
 * RuneScape Wiki, <i>Superheat Item</i> (read 29 Sep 2026): "it can also be used to re-heat an unfinished smithing item by
 * 33% of max heat"; level 43, 4 fire 1 nature, 53 XP. The Smithing cape perk ("whenever reheating an unfinished smithing
 * item, the next strike generates +5 base progress", Template:Skill cape perks) is armed exactly as at a forge
 * (Native950SmithingBoosts.capePerk, the flag the forge reheat sets). The project is read and written through the
 * smithing pass's Native950SmithingProject API; no smithing value is re-derived here.
 */
public final class Native950MagicSuperheat {
    private Native950MagicSuperheat() { }
    /** "by 33% of max heat". */
    public static final double REHEAT_SHARE = 0.33D;

    static boolean reheat(Player p, Native950Magic.Spell spell, int slot) {
        Item item = p.getInventory().getItem(slot);
        Native950SmithingProject project = Native950SmithingProject.view(p, item);
        if (project == null) { p.sendMessage("You cannot superheat that."); return false; }
        if (project.heat >= project.maximumHeat) {
            p.sendMessage("Your unfinished " + Native950Production.name(project.productId).toLowerCase(java.util.Locale.ROOT) + " is already at full heat.");
            return false;
        }
        String refusal = Native950Magic.costRefusal(p, spell);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        Item[] runes = Native950Magic.cost(p, spell);
        if (runes == null || (runes.length > 0 && !Native950Skilling.exchange(p, runes, new Item[0]))) {
            p.sendMessage("You do not have the runes to cast " + spell.name + "."); return false;
        }
        Native950Ingenuity.consume(p);
        int previousHeat=project.heat;
        project.heat = Math.min(project.maximumHeat, project.heat + (int) Math.floor(project.maximumHeat * REHEAT_SHARE));
        Native950AchievementSmithing.heated(p,project,previousHeat,true);
        if (Native950SmithingBoosts.capePerk(p)) project.cape = true;
        project.save(p);
        if (spell.animation >= 0) p.setNextAnimation(new Animation(spell.animation));
        if (spell.graphic >= 0 && Native950PlayerEffects.isVerifiedGraphic(spell.graphic)) p.setNextGraphics(new Graphics(spell.graphic));
        p.getSkills().addXp(Skills.MAGIC, spell.castExperience());
        Native950MagicBooks.spellCast(p, spell);
        return true;
    }
}
