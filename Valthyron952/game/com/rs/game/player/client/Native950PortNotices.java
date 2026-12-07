package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Player-owned port notices (BIG8 pass 2): the chat lines the wiki transcript records outside the screens, the port's
 * music unlocks and the flavour "port updates" about ships at sea.
 * <ul>
 * <li>"Logging in with ships at sea" / "Completing a mission" (RS3 wiki "Transcript:Player-owned port", fetched 28 Sep
 *     2026): {@code You currently have ships at sea.} and {@code One of your ships has completed a mission: [Mission].}
 *     in orange (#ee7600).</li>
 * <li>"Discovered the Skull" .. "Discovered the Loop": {@code You have discovered the X region!<br>You can now seek ...}
 *     (the transcript's chat line; its text box is not shown). The transcript has no line for the Shield; the Shield's
 *     is built the same way from the wiki page "The Shield" ("gives Azure missions") - APPROXIMATION.</li>
 * <li>Music unlocked (wiki "Player-owned port#Music unlocked"): Sea Folk, Sea Hear, Sea You Late Oar, Shanty
 *     Instrumental and Stick Your Oar In on first entering the port; Stick Your Ale In near the bar ("unlocked when you
 *     first enter the bar in your port", wiki "Stick Your Ale In").</li>
 * <li>Port updates (wiki "Player-owned port/Ports updates", 103 messages in
 *     {@code resources/native950/ports/port-updates.txt}): "While your ship is on a voyage, you may occasionally receive
 *     random updates about your ship, which do not actually affect your ship in any way", game filter. The wiki gives no
 *     rate; APPROXIMATION: each ship at sea has a 1 in 60 chance per minute online (about one an hour).</li>
 * </ul>
 */
public final class Native950PortNotices {
    private Native950PortNotices() { }

    static final String ORANGE = "<col=ee7600>";
    static final String[] FIRST_ENTRY_TRACKS = {"Sea Folk", "Sea Hear", "Sea You Late Oar", "Shanty Instrumental", "Stick Your Oar In"};
    static final String BAR_TRACK = "Stick Your Ale In";
    /** The bar room (Surula's bar, the counter at 4053,7285): the square the bar track unlocks in. */
    static final int BAR_X0 = 4036, BAR_Y0 = 7281, BAR_X1 = 4058, BAR_Y1 = 7293;
    /** What each region lets the player seek (transcript "Discovered the ..."); index = region 2..8. */
    static final String[] DISCOVERED = {"", "", "You can now seek gunpowder, and send your adventurers to find scroll pieces.", "You can now seek slate and trade goods.",
            "You can now seek cherrywood.", "You can now seek jade.", "You can now seek stainless steel.", "You can now seek terracotta.", "You can now seek azure."};
    static final int UPDATE_PERIOD_MS = 60_000, UPDATE_ONE_IN = 60;

    // ------------------------------------------------------------------ transcript lines

    static String missionComplete(String mission) { return ORANGE + "One of your ships has completed a mission: " + mission + ".</col>"; }
    static String discovered(int region) {
        return "You have discovered the " + Native950PortData.REGION_NAMES[region].substring(4) + " region!<br>" + DISCOVERED[region];
    }

    /** Login: returns finished while offline are announced, then any ship still out. */
    static void login(Player p) {
        if (p == null || !Native950Port.started(p)) return;
        Native950Port.arrivals(p);
        Native950PortState s = Native950Port.port(p);
        for (Native950PortState.Ship sh : s.ships) if (sh.atSea() && !sh.returned) { p.sendMessage(ORANGE + "You currently have ships at sea.</col>"); return; }
    }

    // ------------------------------------------------------------------ music

    static void entered(Player p) {
        for (String t : FIRST_ENTRY_TRACKS) unlock(p, t);
    }
    static void unlock(Player p, String track) {
        int id = Native950QuestPresentation.trackId(track);
        if (id >= 0 && !Native950MusicPlayer.isUnlocked(p, id)) Native950MusicPlayer.unlock(p, id, track);
    }
    static boolean inBar(WorldTile t) { return t.getPlane() == 0 && t.getX() >= BAR_X0 && t.getX() <= BAR_X1 && t.getY() >= BAR_Y0 && t.getY() <= BAR_Y1; }

    // ------------------------------------------------------------------ port updates

    private static volatile List<String> updates;
    static List<String> updates() {
        List<String> u = updates;
        if (u != null) return u;
        synchronized (Native950PortNotices.class) {
            if (updates != null) return updates;
            List<String> read = new ArrayList<>();
            try (InputStream in = Native950PortNotices.class.getResourceAsStream("/native950/ports/port-updates.txt")) {
                if (in == null) throw new IllegalStateException("Missing /native950/ports/port-updates.txt");
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line; (line = r.readLine()) != null; ) { line = line.trim(); if (!line.isEmpty() && !line.startsWith("#")) read.add(line); }
            } catch (java.io.IOException e) { throw new IllegalStateException(e); }
            if (read.size() != 103) throw new IllegalStateException("port-updates.txt: expected 103 messages, found " + read.size());
            updates = Collections.unmodifiableList(read);
            return updates;
        }
    }
    static String update(String template, String ship, int number) {
        return template.replace("{ship}", ship.isEmpty() ? "your ship" : ship).replace("{number}", String.valueOf(number));
    }
    private static final Object NEXT_UPDATE = new Object();
    /** Every tick for every native player (via {@link Native950PortArea#tick}): the bar track and the port updates. */
    static void tick(Player p) {
        if (Native950PortArea.inPort(p) && inBar(p)) unlock(p, BAR_TRACK);
        if (!Native950Port.started(p)) return;
        long now = Native950Port.now();
        Object next = p.getTemporaryAttributtes().get(NEXT_UPDATE);
        if (next instanceof Long && now < (Long) next) return;
        p.getTemporaryAttributtes().put(NEXT_UPDATE, now + UPDATE_PERIOD_MS);
        if (!(next instanceof Long)) return; // the first minute after login starts the clock
        Native950PortState s = Native950Port.port(p);
        if (!Native950PortTutorial.done(s)) return;
        for (int i = 0; i < s.officeShips(); i++) {
            Native950PortState.Ship sh = s.ships[i];
            if (!sh.atSea() || sh.returned || now >= sh.returns) continue;
            if (Native950Port.random.nextInt(UPDATE_ONE_IN) != 0) continue;
            List<String> u = updates();
            p.sendMessage(update(u.get(Native950Port.random.nextInt(u.size())), Native950PortUi.shipName(s, i), 2 + Native950Port.random.nextInt(49)));
        }
    }
}
