package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.Locale;

/**
 * BOSSAUTH elite: live preview of the INFERRED headbars, {@code ;;nxt boss elitefx flames|hole}, inside a Temple of
 * Aminishi or Shadow Reef run (bars are battle-owned presentation rows). flames = the Black Stone Flames telegraph, headbar
 * 6 (Temple: the Sanctum Guardian's bar empties over 10 ticks; Reef: the Ambassador's fills over 6); hole = the unstable
 * black hole's headbar 5 filling over its 15 ticks (Reef only). Shown above the caller.
 */
final class Native950BossEliteDungeonsPreview {
    static final String COMMAND = "elitefx";
    private Native950BossEliteDungeonsPreview() { }

    static void register() {
        try { Native950BossDevCommand.register(COMMAND, Native950BossEliteDungeonsPreview::command); }
        catch (IllegalStateException alreadyRegistered) { }
    }

    static String command(Player p, String[] args) {
        String what = args == null || args.length != 1 ? "" : args[0].trim().toLowerCase(Locale.ROOT);
        if (!what.equals("flames") && !what.equals("hole"))
            return "Usage: ;;nxt boss elitefx flames|hole - inside a Temple of Aminishi / Shadow Reef run: flames = the black stone flames telegraph (headbar 6), hole = the unstable black hole bar (headbar 5, reef only).";
        Native950BossInstances.Session s = p == null ? null : Native950BossInstances.of(p);
        Native950BossBattle b = s == null ? null : s.battle();
        boolean temple = s != null && Native950BossEliteDungeonsMusic.ED1.equals(s.key());
        boolean reef = s != null && Native950BossEliteDungeonsMusic.ED3.equals(s.key());
        if (b == null || b.closed() || !temple && !reef) return "Enter a Temple of Aminishi or Shadow Reef run first.";
        if (what.equals("hole") && !reef) return "The black hole bar (headbar 5) belongs to the Shadow Reef.";
        final int type = what.equals("hole") ? 5 : 6;
        final int ticks = what.equals("hole") ? 15 : temple ? 10 : 6;
        final boolean empties = temple;
        Native950BossPresentation.bar(p, type, empties ? 255 : 0);
        for (int i = 1; i <= ticks; i++) {
            final int fill = empties ? 255 * (ticks - i) / ticks : 255 * i / ticks;
            b.after(i, "elitefx headbar preview", x -> { if (!p.hasFinished()) Native950BossPresentation.bar(p, type, fill); });
        }
        return "Headbar " + type + " (INFERRED) " + (empties ? "emptying" : "filling") + " over " + ticks + " ticks above you.";
    }
}
