package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Locale;

/**
 * BOSSAUTH gwd1: {@code ;;nxt boss gwdfx <role>} - the live check of the General Graardor / Commander Zilyana / K'ril
 * Tsutsaroth presentation (local connections only, like every {@code ;;nxt boss} command). It acts on the live general
 * of the battle you stand in (your instance or the public room) and goes through the boss presentation facade, so only
 * allow-listed ids play; {@code special <n>} starts the real hard-mode special (it damages you like the real one).
 */
final class Native950BGwdGeneralPreview {
    static final String COMMAND = "gwdfx";
    private static boolean registered;

    private Native950BGwdGeneralPreview() { }

    static synchronized void register() {
        if (registered) return;
        registered = true;
        try { Native950BossDevCommand.register(COMMAND, Native950BGwdGeneralPreview::command); } catch (IllegalStateException already) { /* another module instance */ }
    }

    static String command(Player p, String[] args) {
        String usage = "Usage: ;;nxt boss gwdfx cry <0-9> | special <1-3> | seq <id> | shockwave | rocks | drop | wall | storm | yarr | charge | crash | slice"
                + " (in a Graardor, Zilyana or K'ril battle).";
        if (p == null || args == null || args.length == 0) return usage;
        Native950BossBattle b = Native950BossBattle.ofMember(p);
        Native950Gwd1Encounter.Family family = null;
        try { family = b == null || b.closed() ? null : b.state(Native950Gwd1Encounter.Family.class); } catch (ClassCastException other) { family = null; }
        if (family == null || family.brain == null) return "Stand in a General Graardor, Commander Zilyana or K'ril Tsutsaroth battle first. " + usage;
        NPC general = family.npcs[0];
        Native950BossFight f = general == null || general.isDead() ? null : b.fight(general);
        if (f == null) return "The general of your battle is not alive (wait for the respawn).";
        int faction = family.room.faction;
        String role = args[0].trim().toLowerCase(Locale.ROOT);
        WorldTile here = new WorldTile(p);
        try {
            switch (role) {
                case "cry": {
                    String[] lines = family.brain.cries(); int[] voices = family.brain.voices();
                    int n = args.length > 1 ? Integer.parseInt(args[1].trim()) : 0;
                    if (n < 0 || n >= lines.length) return "cry takes 0-" + (lines.length - 1) + ".";
                    f.say(lines[n]);
                    int sent = Native950BossPresentation.voice(b, voices[n]);
                    return "\"" + lines[n] + "\" + voice " + voices[n] + " (wiki Bucket sound_id; CACHE-PROVEN) to " + sent + " player(s).";
                }
                case "special": {
                    int type = args.length > 1 ? Integer.parseInt(args[1].trim()) : 1;
                    if (type < 1 || type > 3) return "special takes 1-3.";
                    f.setTarget(p);
                    family.brain.beginSpecial(f, type);
                    return "Started the real hard-mode special " + type + " of " + general.getName() + " on you ("
                            + (faction == 0 ? "1 mad, 2 protect, 3 smash + rocks" : faction == 1 ? "1 = Lightning, hard-mode phase 2 only" : "1 charge, 2 spikes, 3 enraged") + ").";
                }
                case "seq": {
                    int id = Integer.parseInt(args[1].trim());
                    f.animate(id);
                    return "SEQ " + id + " requested on " + general.getName() + " (the facade refuses ids outside presentation.tsv / the 910 set).";
                }
                case "shockwave":
                    if (faction != 0) return "shockwave is Graardor's.";
                    f.animate(Native950BGeneralGraardorEncounter.SEQ_RANGED);
                    Native950BossPresentation.projectile(general, p, Native950BGeneralGraardorEncounter.PROJ_SHOCKWAVE, Native950BGeneralGraardorEncounter.SHOCKWAVE);
                    return "SEQ 17391 + projectile 1200 (INFERRED: 910 GeneralGraardorCombat, GWD 2007 block) toward you, no damage.";
                case "rocks":
                    if (faction != 0) return "rocks are Graardor's.";
                    f.tileGraphic(here, Native950BGeneralGraardorEncounter.SPOT_ROCK_FALL);
                    b.after(2, "gwdfx rock impact", x -> Native950BossPresentation.tileGraphic(here, Native950BGeneralGraardorEncounter.SPOT_ROCK_IMPACT));
                    return "Falling rock 3863 (INFERRED: 2013 hard-mode block, 1,180 ms frame sound) on your tile, impact 3862 two ticks later, no damage.";
                case "drop":
                    if (faction != 1) return "drop is Zilyana's.";
                    f.animate(Native950BCommanderZilyanaEncounter.SEQ_DROP);
                    return "SEQ 19876 (INFERRED: hard-mode ceiling drop) on Zilyana.";
                case "wall":
                    if (faction != 1) return "wall is Zilyana's.";
                    Native950BossPresentation.graphic(p, Native950BCommanderZilyanaEncounter.SPOT_LIGHTNING_WALL, b);
                    return "Lightning wall 1194 (legacy 910 spot) on you, as when her magic hits.";
                case "storm":
                    if (faction != 1) return "storm is Zilyana's.";
                    f.tileGraphic(here, Native950BCommanderZilyanaEncounter.SPOT_STORM);
                    return "Lightning 5019 (INFERRED) on your tile, no damage.";
                case "yarr":
                    if (faction != 3) return "yarr is K'ril's.";
                    f.say("YARRRRRRR!");
                    f.animate(Native950BKrilTsutsarothEncounter.SEQ_PRAYER_DESTRUCTION);
                    Native950BossPresentation.voice(b, Native950BKrilTsutsarothEncounter.VOICE_YARR);
                    return "YARRRRRRR! + SEQ 14968 + voice 3274 (prayer destruction), no damage.";
                case "charge": case "crash": case "slice":
                    if (faction != 3) return role + " is K'ril's.";
                    int seq = role.equals("charge") ? Native950BKrilTsutsarothEncounter.SEQ_CHARGE : role.equals("crash") ? Native950BKrilTsutsarothEncounter.SEQ_WALL : Native950BKrilTsutsarothEncounter.SEQ_SLICE;
                    f.animate(seq);
                    return "SEQ " + seq + " (INFERRED: 2013 hard-mode block; 19851 charge, 19852 wall crash, 19853 spikes slam / enraged cleave) on K'ril.";
                default:
                    return usage;
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException bad) {
            return usage;
        }
    }
}
