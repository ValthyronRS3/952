package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/**
 * The 950 Fletching recipe registry: one row per production record, read from
 * {@code resources/native950/fletching-recipes-950.tsv} and built through
 * {@link Native950FletchingAssets}. It replaces the 2017 {@code Fletchables} enum, whose levels,
 * base XP and shaft yields are pre-rebalance values.
 *
 * <p>The TSV stores only what the cache does not: the wiki tick cost per batch, the animation and
 * the secondary-requirement pair the reader must re-check. Levels, XP, batch sizes, materials,
 * interchangeable materials and tools all come from the record itself.
 */
public final class Native950FletchingRecipes {
    private static final String RESOURCE = "/native950/fletching-recipes-950.tsv";
    private static List<Row> rows;
    private static Object store;
    private static List<Native950Production.Recipe> cached;

    private Native950FletchingRecipes() { }

    /** One TSV line. */
    public static final class Row {
        public final int display, ticks, animation, gateType, gateId, output;
        public final int[] extraTools;
        public final String note;
        /** The wiki's experience per action where it differs from the record (optional 8th column), else NaN. */
        public final double xp;
        Row(int display, int ticks, int animation, int gateType, int gateId, int[] extraTools, int output, String note) {
            this(display, ticks, animation, gateType, gateId, extraTools, output, note, Double.NaN);
        }
        Row(int display, int ticks, int animation, int gateType, int gateId, int[] extraTools, int output, String note, double xp) {
            this.display = display; this.ticks = ticks; this.animation = animation;
            this.gateType = gateType; this.gateId = gateId; this.extraTools = extraTools;
            this.output = output; this.note = note; this.xp = xp;
        }
        public int delay() { return ticks - 1; }
    }

    /** Fourth pass: the Fletchables enum no longer contributes rows to the shared registry. */
    public static boolean ownsFletchables() { return true; }

    /** Parsed TSV rows; independent of the cache so it can be unit tested. */
    public static synchronized List<Row> table() {
        if (rows != null) return rows;
        List<Row> parsed = new ArrayList<Row>();
        Set<Integer> seen = new LinkedHashSet<Integer>();
        boolean version = false;
        try (InputStream in = Native950FletchingRecipes.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new IllegalStateException("Missing 950 Fletching recipe table");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\t");
                if (parts[0].equals("version")) {
                    if (!"1".equals(parts[1])) throw new IllegalStateException("Unknown Fletching recipe table version");
                    version = true; continue;
                }
                if (parts.length < 7) throw new IllegalStateException("Malformed Fletching recipe row: " + line);
                int display = Integer.parseInt(parts[0]), ticks = Integer.parseInt(parts[1]);
                int animation = Integer.parseInt(parts[2]);
                if (display < 1 || display > 65534 || ticks < 1 || ticks > 20 || animation < -1)
                    throw new IllegalStateException("Out-of-range Fletching recipe row: " + line);
                if (!seen.add(Integer.valueOf(display))) throw new IllegalStateException("Duplicate Fletching record " + display);
                int gateType = 0, gateId = 0;
                if (!"-".equals(parts[3])) {
                    String[] pair = parts[3].split("/");
                    gateType = Integer.parseInt(pair[0]); gateId = Integer.parseInt(pair[1]);
                }
                int[] tools = new int[0];
                if (!"-".equals(parts[4])) {
                    String[] ids = parts[4].split(",");
                    tools = new int[ids.length];
                    for (int i = 0; i < ids.length; i++) tools[i] = Integer.parseInt(ids[i]);
                }
                int output = "-".equals(parts[5]) ? 0 : Integer.parseInt(parts[5]);
                if (output < 0 || output > 65534) throw new IllegalStateException("Invalid Fletching output: " + line);
                double xp = parts.length > 7 && !"-".equals(parts[7]) ? Double.parseDouble(parts[7]) : Double.NaN;
                if (!Double.isNaN(xp) && (xp < 0 || xp > 100000)) throw new IllegalStateException("Invalid Fletching XP override: " + line);
                parsed.add(new Row(display, ticks, animation, gateType, gateId, tools, output, parts[6], xp));
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        if (!version) throw new IllegalStateException("Fletching recipe table has no version line");
        rows = Collections.unmodifiableList(parsed);
        return rows;
    }

    /** Every verified Fletching recipe for the mounted cache. */
    public static synchronized List<Native950Production.Recipe> rows() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && cached != null) return cached;
        List<Native950Production.Recipe> built = new ArrayList<Native950Production.Recipe>();
        for (Row row : table()) {
            Native950Production.Recipe recipe = Native950FletchingAssets.product(row.display, row.output,
                    row.animation, row.delay(), row.gateType, row.gateId, row.extraTools, row.xp);
            if (recipe == null) continue;
            Function<com.rs.game.player.Player, String> gate = Native950FletchingGates.gate(row.gateType, row.gateId);
            if (gate != null) recipe = recipe.withGate(gate);
            built.add(recipe);
            // One cache alternative has a different quantity: two golden bamboo instead of five ordinary.
            // Retain a second concrete row so material preview, Make-X and exact consumption all agree.
            if (row.display == 37744 || row.display == 37775) {
                if (row.gateType != 0 || recipe.consumed().length != 1 || recipe.consumed()[0].getId() != 37770
                        || recipe.consumed()[0].getAmount() != 5 || !Native950FletchingAssets.item(37771))
                    throw new IllegalStateException("Changed bamboo production alternatives");
                built.add(new Native950Production.Recipe(recipe.label + " (golden bamboo)", recipe.skill, recipe.level,
                        recipe.xp, recipe.animation, recipe.delay, new com.rs.game.item.Item[]{new com.rs.game.item.Item(37771, 2)},
                        recipe.produced(), recipe.tools()));
            }
        }
        built.addAll(Native950FletchingWoodShavings.rows());
        store = Cache.STORE; cached = Collections.unmodifiableList(built);
        return cached;
    }

    /** Explicit, pinned inventory reward for a production proxy without the ordinary param2989 link. */
    static int explicitOutput(int display) {
        for(Row row:table())if(row.display==display&&row.output>0)
            return Native950FletchingAssets.item(display)&&Native950FletchingAssets.item(row.output)?row.output:-1;
        return 0;
    }

    /** Rope on an unfinished mithril grapple. The tip is already on the bolt; this step has no level. */
    public static boolean grapple(int a, int b) { return a == 954 && b == 9418 || a == 9418 && b == 954; }

    public static boolean tie(com.rs.game.player.Player player, int a, int b) {
        if (player == null || !grapple(a, b)) return false;
        if (!Native950Skilling.exchange(player,
                new com.rs.game.item.Item[]{new com.rs.game.item.Item(954, 1), new com.rs.game.item.Item(9418, 1)},
                new com.rs.game.item.Item[]{new com.rs.game.item.Item(9419, 1)})) return false;
        player.sendMessage("You tie the rope to the grapple.");
        Native950LeaguesGlobal.grappled(player);
        return true;
    }

    /** Rows the mounted cache did not supply; empty on the paired 950 cache. */
    public static List<Integer> unresolved() {
        List<Integer> missing = new ArrayList<Integer>();
        for (Row row : table()) {
            Native950Production.Recipe recipe = Native950FletchingAssets.product(row.display, row.output,
                    row.animation, row.delay(), row.gateType, row.gateId, row.extraTools, row.xp);
            if (recipe == null) missing.add(Integer.valueOf(row.display));
        }
        return missing;
    }
}
