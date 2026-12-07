package com.rs.game.player.client;

import java.util.*;

/**
 * BOSSAUTH fronts: what the channellers say during the Arch-Glacor fight (Transcript:Glacor Front, section "Arch-Glacor"; the
 * 1 Nov 2021 update "Voice lines from the Mages have been added to the Arch-Glacor boss fight"). Each row of
 * {@code voices.tsv} is one transcript line: the event it belongs to, the speaker (Ariane #009900 / Azzanadra #CC3399 in the
 * transcript), the exact text and its voice takes (index-14 ids from the wiki File pages' {@code {{Voice license}}}; every
 * take is listed as an audio button, none marked cache-only). "One of the following lines may appear": one line per event,
 * drawn uniformly (APPROXIMATED - the transcript names no rule for which speaker talks when, nor how often a line is skipped).
 */
final class Native950BArchGlacorVoices {
    private Native950BArchGlacorVoices() { }
    static final class Line {
        final String event, speaker, text; final int[] voices;
        Line(String event, String speaker, String text, int[] voices) { this.event = event; this.speaker = speaker; this.text = text; this.voices = voices; }
    }
    static final Map<String, List<Line>> EVENTS = new LinkedHashMap<String, List<Line>>();
    static final Map<String, String> COLOURS = new HashMap<String, String>();
    static {
        COLOURS.put("Ariane", "009900");
        COLOURS.put("Azzanadra", "cc3399");
        for (Map<String, String> r : Native950BossDataTable.load(Native950BArchGlacor.KEY, "voices.tsv")) {
            String[] parts = Native950BossDataTable.required(r, "voices").split(",");
            int[] ids = new int[parts.length];
            for (int i = 0; i < parts.length; i++) ids[i] = Integer.parseInt(parts[i].trim());
            Line line = new Line(Native950BossDataTable.required(r, "event"), Native950BossDataTable.required(r, "speaker"), Native950BossDataTable.required(r, "text"), ids);
            if (!COLOURS.containsKey(line.speaker)) throw new IllegalStateException("Arch-Glacor voice speaker without a transcript colour: " + line.speaker);
            EVENTS.computeIfAbsent(line.event, k -> new ArrayList<Line>()).add(line);
        }
    }
    static Line pick(String event, Native950BossRandom random) {
        List<Line> lines = EVENTS.get(event);
        return lines == null || lines.isEmpty() ? null : lines.get(random.between(0, lines.size() - 1));
    }
    /** "<speaker>:" in the transcript colour, then the line in the chat's default colour. */
    static String chat(Line line) { return "<col=" + COLOURS.get(line.speaker) + ">" + line.speaker + ":</col> " + line.text; }
    /** Every voice id the table plays (presentation.tsv SOUND rows, pinned). */
    static Set<Integer> ids() {
        Set<Integer> out = new TreeSet<Integer>();
        for (List<Line> lines : EVENTS.values()) for (Line l : lines) for (int id : l.voices) out.add(id);
        return out;
    }
}
