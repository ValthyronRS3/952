package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

/**
 * SKILLS11P2 magic: <b>Telekinetic Grab</b> cast from the Magic HUD on a floor item (client opcode 112).
 * RuneScape Wiki, <i>Telekinetic Grab</i> (read 29 Sep 2026): level 33, 1 air rune + 1 law rune, 43 XP (cache struct 14757:
 * 2807 = 33, 2891 = 430, 2898 air 1, 2911 law 1); "Magically place the targeted item into your inventory"; "takes all of a
 * stackable or noted item at once"; "Players can now telegrab coins with a full inventory" (a stack that fits); "You can no
 * longer use telekinetic grab on bloodwood logs" (patch 2 March 2020). The item is moved by the ordinary Take transaction
 * (owner, ironman, controller, quest and capacity rules) with the adjacency rule replaced by the spell's reach; runes and
 * XP are paid only when the item actually moved.
 */
public final class Native950TelekineticGrab {
    private Native950TelekineticGrab() { }
    /** Bloodwood logs (wiki patch 2 March 2020). Verified by name in dumps/items.txt: 24121 "Bloodwood logs". */
    public static final int BLOODWOOD_LOGS = 24121;
    public static final double XP = 43D;

    static boolean cast(Player p, Native950Containers containers, Native950Magic.Spell spell, FloorItem item) {
        if (item == null || !Native950GroundItemsView.visibleTo(p, item)) { p.sendMessage("That item is no longer there."); return false; }
        if (item.getId() == BLOODWOOD_LOGS) { p.sendMessage("You cannot use Telekinetic Grab on bloodwood logs."); return false; } // APPROX (wiki silent): refusal text
        if (item.getTile().getPlane() != p.getPlane()
                || Math.max(Math.abs(item.getTile().getX() - p.getX()), Math.abs(item.getTile().getY() - p.getY())) > Native950SpellTargets.RANGE) {
            p.sendMessage("That item is too far away."); return false;
        }
        String refusal = Native950Magic.costRefusal(p, spell);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        Item[] runes = Native950Magic.cost(p, spell);
        if (runes == null) { p.sendMessage("You do not have the runes to cast " + spell.name + "."); return false; }
        Native950Containers.Result moved = Native950GroundPickup.takeInArea(p, containers, item, Native950SpellTargets.RANGE);
        if (moved.moved <= 0) { p.sendMessage(moved.reason == null ? "You cannot take that item." : moved.reason); return false; }
        if (runes.length > 0 && !Native950Skilling.exchange(p, runes, new Item[0]))
            throw new IllegalStateException("Telekinetic Grab runes vanished between the check and the payment");
        Native950Ingenuity.consume(p);
        p.setNextFaceWorldTile(item.getTile());
        if (spell.animation >= 0) p.setNextAnimation(new Animation(spell.animation));
        if (spell.graphic >= 0 && Native950PlayerEffects.isVerifiedGraphic(spell.graphic)) p.setNextGraphics(new Graphics(spell.graphic));
        p.getSkills().addXp(Skills.MAGIC, spell.castExperience());
        Native950MagicBooks.spellCast(p, spell);
        return true;
    }
}
