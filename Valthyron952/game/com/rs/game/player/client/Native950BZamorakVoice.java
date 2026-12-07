package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * BOSSAUTH zamorak: Zamorak's voice-over. Every overhead line of Transcript:Zamorak, Lord of Chaos (rev 37087418) is spoken with
 * the voice file the transcript lists for it (the first, in-game {{Audio button}}; the rest are marked "cache-only"); each file's
 * wiki page names its cache id ({{Voice license|Zamorak, Lord of Chaos|id=N}}), checked present in cache index 14 and pinned
 * as a SOUND row in presentation.tsv. The overhead text is the transcript's text.
 *
 * <p>Who hears it (patch notes 18 Jul 2022, Zamorak, Lord of Chaos "Update history"): "if you are within Infernus, you will now
 * hear Zamorak's voice over: If you are in a solo encounter, you will hear the voice over from the Decimate attack. If you are
 * in a group encounter, you'll hear all of the voice over whilst inside Infernus." Players in the crater, and everyone in the
 * phase-7 last stand (Zamorak is in Infernus with them), hear every line.
 */
final class Native950BZamorakVoice {
    private Native950BZamorakVoice() { }

    /** Transcript text -> voice id (wiki File page revision in the presentation.tsv row). */
    static final Map<String, Integer> LINES;
    static {
        Map<String, Integer> m = new LinkedHashMap<String, Integer>();
        m.put("You made it. But this is as far as you go.", 54903);
        m.put("That's your plan? The Edicts? HA!", 54659);
        m.put("You actually think that this will work, don't you? That Guthix's old tricks will stop me again?", 54662);
        m.put("This is no longer amusing. Mortals should not play with power meant for gods.", 54666);
        m.put("This has gone on long enough. It's time you learn your place, vermin.", 54671);
        m.put("You dare defy me? I, who commanded the greatest armies in history? I, who laid low Zaros?", 54675);
        m.put("HEED MY CALL!", 54896);
        m.put("This world will burn", 54729);
        m.put("I will tear you asunder!", 54595);
        m.put("FEEL THE RAGE OF A GOD", 54590);
        m.put("Step into the dark... Meet your death.", 54912);
        m.put("CHAOS, UNFETTERED!", 54604);
        m.put("You're already dead.", 54885);
        m.put("NO GIELINOR WILL BURN! CHAOS WILL RAIN!", 54705);
        m.put("You think you've won? It will never be over until you lay broken!", 54698);
        m.put("So eager to meet your end.", 54782);
        m.put("Die. And be forgotten.", 54817);
        m.put("The weak will be culled.", 54821);
        m.put("Worthless, as expected.", 54813);
        LINES = Collections.unmodifiableMap(m);
    }

    /** The Decimate lines ("you will hear the voice over from the Decimate attack" in solo Infernus). */
    static boolean decimate(String line) { return "I will tear you asunder!".equals(line) || "FEEL THE RAGE OF A GOD".equals(line); }

    /** Zamorak says {@code line} overhead and every member who may hear it gets the voice packet. */
    static void say(Native950BZamorakFight z, String line) {
        if (z == null || z.fight == null || line == null) return;
        z.fight.say(line);
        Integer id = LINES.get(line);
        if (id == null) return;
        for (Player p : z.members()) if (hears(z, p, line)) Native950BossPresentation.voice(p, id);
    }

    static boolean hears(Native950BZamorakFight z, Player p, String line) {
        if (!z.inInfernus(p) || z.stage == Native950BZamorakFight.Stage.LAST_STAND) return true;
        return z.team > 1 || decimate(line);
    }
}
