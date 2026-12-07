package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * The standard spellbook's curses and binds, and Ancient Smoke Cloud, cast at one creature.
 *
 * <p>The Magic HUD targets the creature through {@link Native950SpellTargets}. An additional
 * surface is the spell's own rune used on the creature (mind rune for Confuse, body for
 * Weaken, chaos for Curse, nature for Bind/Snare/Entangle, soul for the level 66-80 pair), which
 * the native router already delivers as an item-on-NPC action. The chooser is the production
 * menu, exactly like the skilling spells.</p>
 *
 * <p>Everything is the cache's: level 2807, rune bill 2898-2912, experience 2891 (Confuse 13,
 * Weaken 21, Curse 29, Bind 30, Snare 60, Vulnerability 76, Enfeeble 83, Entangle 89, Stagger 90)
 * and, for the binds, the creature hold time in param 2884 - 20 ticks for Bind, 30 for Snare and
 * 40 for Entangle, which are the 12, 18 and 24 seconds their own descriptions quote.</p>
 *
 * <p>SKILLS11P2 magic: the curses now change the creature (Native950Hexes on the shared Native950TargetModifiers API:
 * hit chance, damage dealt, damage taken for 60 s, doubled by the Magic master cape), the cast rolls to hit and pays its
 * experience only on a hit ("Experience is gained only if it hits"), the master cape doubles a bind's hold (PvE), and the
 * spells are cast from the Magic HUD on the creature (Native950SpellTargets). Teleport Block is excluded: it is a
 * player-only spell.</p>
 */
public final class Native950MagicTargetSpells {
    /** Player-versus-player only; there is no player target on this surface. */
    private static final int TELEPORT_BLOCK = 14795;
    /** How far a spell reaches (Magic weapons have attack range 8 in the cache). */
    private static final int RANGE = 8;

    private Native950MagicTargetSpells() { }

    /** Every supported creature curse and bind, in level order. */
    public static List<Native950Magic.Spell> spells() {
        List<Native950Magic.Spell> result = new ArrayList<Native950Magic.Spell>();
        for (Native950Magic.Spell spell : Native950Magic.spells())
            if (spell.targeted() && spell.struct != TELEPORT_BLOCK) result.add(spell);
        java.util.Collections.sort(result, (a, b) -> a.level != b.level ? Integer.compare(a.level, b.level)
                : Integer.compare(a.struct, b.struct));
        return result;
    }

    /** True when this creature can be the target of a curse or bind at all. */
    public static boolean targetable(Player player, NPC npc) {
        if (player == null || npc == null) return false;
        Native950MeleeCombat combat = player.getNative950Combat();
        return combat != null && combat.spellTargetable(player, npc, RANGE);
    }

    /** Chooser rows for one rune used on one creature, or an empty list. */
    public static List<Native950ProductionMenu.Choice> choices(final Player player, final NPC npc, int itemId) {
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        if (!Native950MagicUtility.isRune(itemId) || !targetable(player, npc)) return choices;
        // The astral rune reaches Monster Examine (Lunar); Ancient runes can also select Smoke Cloud.
        if (Native950MagicBooks.active(player) == Native950MagicBooks.LUNAR) {
            if (itemId == Native950LunarSpells.ASTRAL_RUNE) Native950LunarTargets.npcChoices(choices, player, npc);
            return choices;
        }
        int level = player.getSkills().getLevel(Skills.MAGIC);
        for (final Native950Magic.Spell spell : spells()) {
            if (!Native950MagicBooks.canCast(player, spell)) continue;
            if (spell.rune(itemId) <= 0 || level < spell.level) continue;
            if (Native950Magic.cost(player, spell) == null) continue;
            Native950Hexes.Row hex = Native950Hexes.row(spell.struct);
            String effect = spell.bind ? "holds for " + (Native950Hexes.bindTicks(player, spell) * 3 / 5) + " seconds"
                    : spell.struct == Native950Hexes.SMOKE_CLOUD ? "critical damage +15% Magic, +6% other styles"
                    : hex == null ? "no effect" : hex.stat.name().toLowerCase().replace('_', ' ') + " x" + hex.factor;
            choices.add(new Native950ProductionMenu.Choice(spell.name + " (level " + spell.level + ", "
                    + spell.castExperience() + " XP, " + effect + ")", (Runnable) () -> cast(player, npc, spell)));
        }
        return choices;
    }

    /** Casts one curse or bind. Nothing is consumed until every requirement has passed. */
    public static boolean cast(Player player, NPC npc, Native950Magic.Spell spell) {
        if (spell == null || !spell.targeted() || spell.struct == TELEPORT_BLOCK) {
            message(player, "That spell cannot be cast at a creature."); return false;
        }
        if (!targetable(player, npc)) { message(player, "You cannot cast that at this creature."); return false; }
        if (!Native950MagicBooks.canCast(player, spell)) { message(player, Native950MagicBooks.wrongBook(spell)); return false; }
        String refusal = Native950MagicBooks.unlockRefusal(player, spell.book);
        if (refusal == null) refusal = Native950AncientMagicks.unlockRefusal(player, spell);
        if (refusal == null) refusal = Native950Hexes.refusal(npc, spell.struct);
        if (refusal == null) refusal = Native950Magic.costRefusal(player, spell);
        if (refusal != null) { message(player, refusal); return false; }
        if (Native950Abilities.globalBlocked(player) || Native950OffensiveAbilities.channelling(player)) {
            message(player, "You cannot cast " + spell.name + " yet."); return false;
        }
        if (!Native950Production.Recipe.ready(player)) {
            message(player, "Finish moving or your current interaction before casting " + spell.name + ".");
            return false;
        }
        if (spell.bind && npc.isFrozen()) {
            message(player, "That creature is already held in place."); return false;
        }
        Item[] runes = Native950Magic.cost(player, spell);
        if (runes == null || (runes.length > 0 && !Native950Skilling.exchange(player, runes, new Item[0]))) {
            message(player, "You do not have the runes to cast " + spell.name + "."); return false;
        }
        boolean ingenuity=Native950Ingenuity.consume(player);
        Native950FaceLock.lock(player,npc);
        int animation = Native950Magic.animation(player, spell);
        if (animation >= 0) player.setNextAnimation(new Animation(animation));
        Native950SpellPresentation.cast(player,npc,spell,animation);
        player.getActionManager().setActionDelay(Math.max(1, spell.cooldown));
        Native950Abilities.startGlobal(player);
        Native950MagicBooks.spellCast(player, spell); // SKILLS11 magic: a cast ends a Spellbook Swap
        // SKILLS11P2 magic: "Experience is gained only if it hits" (Confuse ... Stagger); a miss splashes.
        if (!Native950Hexes.lands(player, npc, ingenuity)) {
            message(player, "Your " + spell.name + " spell fails to affect the " + npc.getName() + "."); // APPROX (wiki silent): text
            return true;
        }
        if (spell.bind) {
            // Param 2884 is the creature hold time in ticks; Entity applies it in milliseconds. Magic master cape: doubled (PvE).
            int ticks = Native950Hexes.bindTicks(player, spell);
            if (!Native950BossCombat.applyStatus(player, npc, Native950BossFight.StatusKind.BIND, ticks)) {
                message(player, "Your " + spell.name + " spell cannot hold the " + npc.getName() + ".");
                return true;
            }
            message(player, "You bind the " + npc.getName() + " for " + (ticks * 3 / 5) + " seconds.");
        } else {
            Native950Hexes.apply(player, npc, spell); // SKILLS11P2 magic: the hex changes the creature (Native950TargetModifiers)
            if (spell.struct == Native950Hexes.SMOKE_CLOUD) message(player, "Smoke Cloud takes effect.");
        }
        Native950SpellPresentation.impact(npc,spell,animation);
        if (spell.castExperience() > 0) player.getSkills().addXp(Skills.MAGIC, spell.castExperience());
        return true;
    }

    private static void message(Player player, String message) {
        if (player != null) player.getPackets().sendGameMessage(message);
    }
}
