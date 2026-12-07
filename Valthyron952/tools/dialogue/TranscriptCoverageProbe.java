package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TOP50 #6 measurement: for every NPC identity a live 950 world places
 * (reports/top50-dialogue-placed-npcs-2026-09-20.tsv, from the harvester), who answers its Talk
 * option after this stream, and who did before it.
 *
 * <p>Categories, in the order the router consults them:
 * <ul>
 * <li>{@code no-talk}: the 950 menu has no Talk option (monsters, skilling spots, scenery NPCs);</li>
 * <li>{@code banker}: the development banker path (name "Banker");</li>
 * <li>{@code explicit}: a {@code Native950Interactions.npcSkill} claimant answers the Talk slot;</li>
 * <li>{@code legacy}: the id is safe and the legacy {@code handleOption1} chain names it (id
 *     literal or name substring, read from the NPCHandler source), so the 910 content answers;</li>
 * <li>{@code transcript-legacy-tail}: safe id, the chain is silent, a transcript exists;</li>
 * <li>{@code transcript-identity}: safe id, the chain is silent, and the mute-name resolution gave
 *     THIS id its own conversation (dialogue-mutemap-950.tsv);</li>
 * <li>{@code transcript-unported}: refused id (diagnostic) with a transcript;</li>
 * <li>{@code transcript-identity-unported}: refused id whose own identity conversation answers;</li>
 * <li>{@code mute-refused-id}: refused id and no transcript;</li>
 * <li>{@code mute-no-transcript}: safe id, chain silent, no transcript page or no usable lines.</li>
 * </ul>
 * "Before" counts the first three plus {@code legacy}; the transcript categories were mute
 * before this stream because {@code Native950Transcripts.talk} had no caller.
 *
 * <p>Round 6: each NPC is created at its own FIRST PLACEMENT TILE (the placed-npcs table's fourth
 * column) instead of one fixed tile beside the fixture player, because several explicit claimants
 * (Morgan, Father Aereck, Aggie, the Blue Moon bartender) only claim the NPC standing where it is
 * placed; at one fixed tile they were misreported as transcript routes. An identity with no tile in
 * the table (necromancy, fishing and divination spawn tables) keeps the old fixed tile.
 * {@code -Ddialogue.coverage=<file>} writes the per-identity table somewhere else (the "before" run).
 *
 * Run: t5_probe r6-dialogue tools/dialogue/TranscriptCoverageProbe.java com.rs.game.player.client.TranscriptCoverageProbe
 */
public final class TranscriptCoverageProbe {
    private static final String WT = System.getProperty("dialogue.wt",
            "C:/Users/developer/Desktop/950RevTest/temp/top50/wt/r6-dialogue");
    private static final String ROUND = System.getProperty("dialogue.round", "r6-dialogue-%s-2026-09-22.tsv");

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Transcripts.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
    }

    private static void run() throws Exception {
        List<String[]> placed = new ArrayList<String[]>();
        try (BufferedReader in = new BufferedReader(new FileReader(WT + "/reports/" + String.format(ROUND, "placed-npcs")))) {
            for (String line; (line = in.readLine()) != null; ) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                placed.add(line.split("\t", -1));
            }
        }
        // Legacy chain: the ids and name fragments each handleOptionN dispatches on. The transcript
        // fallback sits at the END of each chain, so the chain for the Talk slot's legacy ordinal
        // (Native950ActionRouter.legacyNpcOption: empty 950 slots are skipped) decides "legacy".
        String source = new String(Files.readAllBytes(Paths.get(WT + "/core/com/rs/network/packet/impl/NPCHandler.java")), StandardCharsets.ISO_8859_1);
        List<java.util.Set<Integer>> legacyIds = new ArrayList<java.util.Set<Integer>>();
        List<List<String>> legacyNames = new ArrayList<List<String>>();
        for (int ordinal = 0; ordinal <= 4; ordinal++) { legacyIds.add(new java.util.HashSet<Integer>()); legacyNames.add(new ArrayList<String>()); }
        for (int ordinal = 1; ordinal <= 4; ordinal++) {
            int begin = source.indexOf("public static void handleOption" + ordinal + "(final Player player, final NPC npc");
            int stop = ordinal == 4 ? source.indexOf("public static void handleExamine(final Player player, final InputStream")
                    : source.indexOf("public static void handleOption" + (ordinal + 1) + "(final Player player, final InputStream");
            String segment = source.substring(begin, stop);
            Matcher m = Pattern.compile("npc\\.getId\\(\\)\\s*==\\s*(\\d+)").matcher(segment);
            while (m.find()) legacyIds.get(ordinal).add(Integer.valueOf(m.group(1)));
            m = Pattern.compile("getName\\(\\)(?:\\.toLowerCase\\(\\))?\\.(?:contains|equalsIgnoreCase|startsWith)\\(\"([^\"]+)\"\\)").matcher(segment);
            while (m.find()) legacyNames.get(ordinal).add(m.group(1).toLowerCase(Locale.ROOT));
        }

        Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture();
        java.lang.reflect.Method npcSkill = Native950Interactions.class.getDeclaredMethod("npcSkill", NPC.class, int.class);
        npcSkill.setAccessible(true);
        Native950IdValidity validity = Native950IdValidity.get();
        WorldTile tile = new WorldTile(f.player.getX() + 2, f.player.getY(), 0);

        Map<String, Integer> byCategory = new TreeMap<String, Integer>();
        Map<String, Integer> namesByCategory = new TreeMap<String, Integer>();
        Map<String, Map<String, Integer>> muteBySource = new TreeMap<String, Map<String, Integer>>();
        Map<String, Integer> muteNames = new LinkedHashMap<String, Integer>();
        java.util.Set<String> seenNames = new java.util.HashSet<String>();
        int unhookedOrdinal = 0, conditional = 0;
        String target = System.getProperty("dialogue.coverage", WT + "/reports/" + String.format(ROUND, "coverage"));
        int placedAtTile = 0;
        try (PrintWriter out = new PrintWriter(target, "UTF-8")) {
            out.println("# npcId\tname\tverdict\ttalkSlot\tcategory\tsources - Talk-to ownership per placed NPC identity (tools/dialogue/TranscriptCoverageProbe.java)");
            for (String[] row : placed) {
                int id = Integer.parseInt(row[0]);
                String name = row[1], sources = row.length > 2 ? row[2] : "";
                Native950IdValidity.Verdict verdict = validity.verdict(Native950IdValidity.Kind.NPC, id);
                String category;
                int slot = -1;
                NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
                NPC npc = null;
                WorldTile at = tile;
                if (row.length > 3 && !row[3].trim().isEmpty()) {
                    String[] xyz = row[3].trim().split(",");
                    at = new WorldTile(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));
                    placedAtTile++;
                }
                try { npc = NPC.createNative950Diagnostic(id, at); } catch (RuntimeException undecodable) { npc = null; }
                if (npc == null || definition == null) category = "undecodable";
                else {
                    slot = Native950Transcripts.talkSlot(npc);
                    int ordinal = slot > 0 ? Native950ActionRouter.legacyNpcOption(npc, slot) : 0;
                    if (slot > 0 && (ordinal < 1 || ordinal > 4)) unhookedOrdinal++;
                    boolean explicit = slot > 0 && Boolean.TRUE.equals(npcSkill.invoke(f.input, npc, slot))
                            && !Native950Transcripts.handles(npc, slot);
                    boolean legacy = false;
                    String lower = name.toLowerCase(Locale.ROOT);
                    if (verdict.isSafe() && ordinal >= 1 && ordinal <= 4) {
                        legacy = legacyIds.get(ordinal).contains(Integer.valueOf(id));
                        for (String fragment : legacyNames.get(ordinal)) if (lower.contains(fragment)) legacy = true;
                    }
                    if (slot < 1) category = "no-talk";
                    else if ("banker".equals(lower)) category = "banker";
                    else if (explicit) category = "explicit";
                    else if (legacy) category = "legacy";
                    else if (verdict.isSafe()) category = !Native950Transcripts.has(npc) ? "mute-no-transcript"
                            : ordinal < 1 || ordinal > 4 ? "mute-unhooked-slot"
                            : Native950Transcripts.conversation("id:" + id) != null ? "transcript-identity"
                            : "transcript-legacy-tail";
                    else category = !Native950Transcripts.handles(npc, slot) ? "mute-refused-id"
                            : Native950Transcripts.conversation("id:" + id) != null ? "transcript-identity-unported"
                            : "transcript-unported";
                    if (category.startsWith("transcript")
                            && Native950Transcripts.conversation(npc).node(0).guarded()) conditional++;
                }
                out.println(id + "\t" + name + "\t" + verdict.name().toLowerCase(Locale.ROOT) + "\t" + slot + "\t" + category + "\t" + sources);
                bump(byCategory, category);
                if (seenNames.add(name.toLowerCase(Locale.ROOT))) bump(namesByCategory, category);
                if (category.startsWith("mute")) {
                    for (String s : sources.split(",")) {
                        Map<String, Integer> per = muteBySource.get(s);
                        if (per == null) { per = new TreeMap<String, Integer>(); muteBySource.put(s, per); }
                        bump(per, category);
                    }
                    bump(muteNames, name);
                }
            }
        } finally {
            f.close();
        }
        System.out.println("PLACED identities: " + placed.size() + " (distinct names " + seenNames.size() + "); created at their own"
                + " first placement tile: " + placedAtTile);
        System.out.println("BY CATEGORY (identities): " + byCategory);
        System.out.println("BY CATEGORY (distinct names): " + namesByCategory);
        int talkBefore = 0, talkAfter = 0, mute = 0, noTalk = 0, namesBefore = 0, namesAfter = 0, namesMute = 0;
        for (Map.Entry<String, Integer> e : byCategory.entrySet()) {
            String k = e.getKey();
            if (k.equals("explicit") || k.equals("legacy") || k.equals("banker")) { talkBefore += e.getValue(); talkAfter += e.getValue(); }
            else if (k.startsWith("transcript")) talkAfter += e.getValue();
            else if (k.startsWith("mute") || k.equals("undecodable")) mute += e.getValue();
            else noTalk += e.getValue();
        }
        for (Map.Entry<String, Integer> e : namesByCategory.entrySet()) {
            String k = e.getKey();
            if (k.equals("explicit") || k.equals("legacy") || k.equals("banker")) { namesBefore += e.getValue(); namesAfter += e.getValue(); }
            else if (k.startsWith("transcript")) namesAfter += e.getValue();
            else if (k.startsWith("mute") || k.equals("undecodable")) namesMute += e.getValue();
        }
        System.out.println("TALK-CAPABLE identities: " + (placed.size() - noTalk) + "; talking before " + talkBefore
                + ", after " + talkAfter + ", still mute " + mute + "; no Talk option " + noTalk);
        System.out.println("TALK-CAPABLE names: talking before " + namesBefore + ", after " + namesAfter + ", still mute " + namesMute);
        System.out.println("Talk option whose legacy ordinal is outside 1..4 (no tail to hook): " + unhookedOrdinal);
        System.out.println("TALKING identities whose OPENING carries a {{Tcond}} guard (so what plays, or whether"
                + " anything plays, depends on the player's own quest/skill/backpack state): " + conditional);
        System.out.println("TABLE: " + Native950Transcripts.npcCount() + " conversations ("
                + Native950Transcripts.identityCount() + " identity-keyed, " + Native950Transcripts.branchingCount()
                + " branching, " + Native950Transcripts.guardedCount() + " guarded); mute-map rows "
                + Native950Transcripts.muteMapSize() + "; speaker heads " + Native950Transcripts.speakerCount());
        System.out.println("MUTE BY SOURCE: " + muteBySource);
        List<Map.Entry<String, Integer>> top = new ArrayList<Map.Entry<String, Integer>>(muteNames.entrySet());
        top.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < Math.min(25, top.size()); i++) text.append(i == 0 ? "" : ", ").append(top.get(i).getKey()).append('=').append(top.get(i).getValue());
        System.out.println("BIGGEST MUTE NAMES (placements): " + text);
    }

    private static void bump(Map<String, Integer> map, String key) {
        Integer seen = map.get(key);
        map.put(key, Integer.valueOf(seen == null ? 1 : seen.intValue() + 1));
    }
}
