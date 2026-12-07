package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * The one piece of Magic state the native save carries: the elemental spell the player selected
 * for their auto-attacks, as its standard-spellbook struct id.
 *
 * <p>Retail keeps this on the ability book's autocast slot, which is not bound on this client, so
 * the selection is made through the chooser in {@link Native950MagicUtility} and stored with the
 * rest of the native skill progress instead of being reset on every login. Anything that is not
 * {@code -1} or one of the twenty elemental spell structs of
 * {@code resources/native950/magic-spells-950.tsv} is rejected on decode.</p>
 */
public final class Native950MagicProgress {
    /** No selection: the strongest air spell the Magic level allows is cast. */
    public static final int NONE = -1;

    private Native950MagicProgress() { }

    /** Keeps only {@link #NONE} or a real elemental spell struct id. */
    public static int validate(int struct) {
        if (struct == NONE) return NONE;
        Native950Magic.Spell spell = Native950Magic.spell(struct);
        return Native950Magic.autocastable(spell) ? struct : NONE; // SKILLS11 magic: Ancient rows and the standard specials too
    }

    public static int snapshot(Player player) {
        return validate(Native950Magic.autocast(player));
    }

    /** Restores the selection; an unknown struct silently clears it. */
    public static void restore(Player player, int struct) {
        Native950Magic.setAutocast(player, validate(struct));
    }
}
