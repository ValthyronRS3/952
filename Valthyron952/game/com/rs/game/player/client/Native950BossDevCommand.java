package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * BOSSES foundation (C0, complete): {@code ;;nxt boss} (FOUNDATION 2.25), dispatched from
 * {@code Native950DevelopmentCommands} through H38 with the same local-connections-only gate as {@code ;;nxt quest}.
 * <pre>
 * ;;nxt boss                               registered / absent / failed modules
 * ;;nxt boss &lt;key&gt; [status|tp|kc|reset]   status = module.describe(p) + live battles/sessions; tp = devTile();
 *                                          kc = KC and hard-mode KC; reset = the player's tag-40 rows of that key
 * ;;nxt boss &lt;sub&gt; ...                    a subcommand a stream registered ({@link #register}), e.g. "demo"
 * </pre>
 * A key may be given in full or as a unique fragment of a registered key.
 */
final class Native950BossDevCommand {
    private static final List<String> ACTIONS = Arrays.asList("status", "tp", "kc", "reset");
    private static final Map<String, BiFunction<Player, String[], String>> SUBCOMMANDS = new LinkedHashMap<String, BiFunction<Player, String[], String>>();

    private Native950BossDevCommand() { }

    /** Streams add subcommands in their own files (data-presentation's {@code demo <block>} serves the live ledger). */
    static void register(String sub, BiFunction<Player, String[], String> handler) {
        if (sub == null || sub.trim().isEmpty() || handler == null) throw new IllegalArgumentException("A boss subcommand needs a name and a handler");
        String name = sub.trim().toLowerCase(Locale.ROOT);
        if (ACTIONS.contains(name)) throw new IllegalArgumentException("\"" + name + "\" is a built-in boss action");
        synchronized (SUBCOMMANDS) {
            if (SUBCOMMANDS.containsKey(name)) throw new IllegalStateException("Boss subcommand \"" + name + "\" is already registered");
            SUBCOMMANDS.put(name, handler);
        }
    }

    /** Removes a registered subcommand (tests). */
    static void unregister(String sub) { if (sub != null) synchronized (SUBCOMMANDS) { SUBCOMMANDS.remove(sub.trim().toLowerCase(Locale.ROOT)); } }

    static String run(Player p, String[] args) {
        if (args == null || args.length == 0) return list();
        String first = args[0].trim().toLowerCase(Locale.ROOT);
        BiFunction<Player, String[], String> sub;
        synchronized (SUBCOMMANDS) { sub = SUBCOMMANDS.get(first); }
        if (sub != null) return sub.apply(p, Arrays.copyOfRange(args, 1, args.length));
        if (args.length > 2) return usage();
        String key = resolve(args[0]);
        if (key == null) return "No registered boss module matches \"" + args[0] + "\". " + list();
        Native950BossModule module = Native950BossRegistry.module(key);
        String verb = args.length > 1 ? args[1].trim().toLowerCase(Locale.ROOT) : "status";
        switch (verb) {
            case "status": return status(p, key, module);
            case "tp": return teleport(p, key, module);
            case "kc": return key + ": kills " + Native950BossKillCount.kills(p, key) + ", hard mode " + Native950BossKillCount.hardModeKills(p, key)
                    + ", best " + describeBest(Native950BossKillCount.bestTicks(p, key, false)) + " / hard mode " + describeBest(Native950BossKillCount.bestTicks(p, key, true)) + ".";
            case "reset": return reset(p, key);
            default: return usage();
        }
    }

    /** A registered key, or a unique fragment of one. */
    static String resolve(String who) {
        if (who == null) return null;
        String text = who.trim().toLowerCase(Locale.ROOT);
        List<String> partial = new ArrayList<String>();
        for (Native950BossModule m : Native950BossRegistry.modules()) {
            String key = m.key();
            if (key.equals(text)) return key;
            if (key.contains(text)) partial.add(key);
        }
        return partial.size() == 1 ? partial.get(0) : null;
    }

    private static String status(Player p, String key, Native950BossModule module) {
        StringBuilder out = new StringBuilder(key).append(": ");
        String described = module.describe(p);
        out.append(described == null || described.isEmpty() ? "no status" : described).append('.');
        int battles = 0;
        for (Native950BossBattle b : Native950BossBattle.live()) {
            if (b.owner() != module) continue;
            battles++;
            out.append(" Battle ").append(battles).append(b.session() == null ? " (public)" : " (instance of " + b.session().owner() + ")")
               .append(": ").append(b.npcs().size()).append(" NPC(s), phase ").append(b.phase()).append(", clock ").append(b.elapsedTicks()).append(" ticks.");
        }
        if (battles == 0) out.append(" No live battle.");
        Native950BossInstances.Session session = Native950BossInstances.owned(p.getUsername(), key);
        if (session != null) out.append(" Your instance expires at tick ").append(session.expiresTick()).append(session.expired() ? " (expired)." : ".");
        return out.toString();
    }

    private static String teleport(Player p, String key, Native950BossModule module) {
        WorldTile tile = module.devTile();
        if (tile == null) return key + " has no development tile.";
        WorldTile free = freeNear(tile);
        if (free == null) return "The development tile of " + key + " is blocked in this cache.";
        p.resetWalkSteps(); p.setRouteEvent(null); p.setNextForceMovement(null); p.setNextWorldTile(free);
        return "Moving to " + key + ".";
    }

    private static String reset(Player p, String key) {
        int cleared = 0, refused = 0;
        for (int slot = 0; slot < Native950BossState.SLOTS; slot++) {
            if (Native950BossState.get(p, key, slot) == null) continue;
            if (Native950BossState.set(p, key, slot, null)) cleared++; else refused++;
        }
        if (cleared == 0 && refused == 0) return key + ": no saved boss state to reset (tag 40 rows; reward containers are kept).";
        return key + ": cleared " + cleared + " saved row(s)" + (refused > 0 ? ", " + refused + " refused" : "") + ".";
    }

    private static String describeBest(long ticks) { return ticks < 0 ? "none" : ticks + " ticks"; }

    private static String list() {
        StringBuilder out = new StringBuilder("Boss modules:");
        List<Native950BossModule> modules = Native950BossRegistry.modules();
        if (modules.isEmpty()) out.append(" none registered;");
        for (Native950BossModule m : modules) out.append(' ').append(m.key()).append(';');
        Map<String, String> failures = Native950BossRegistry.failures();
        if (!failures.isEmpty()) out.append(" FAILED: ").append(failures.keySet()).append(';');
        out.append(" absent: ").append(Native950BossRegistry.absent().size()).append(" of ").append(Native950BossModuleTable.ROWS.length).append('.');
        List<String> subs;
        synchronized (SUBCOMMANDS) { subs = new ArrayList<String>(SUBCOMMANDS.keySet()); }
        if (!subs.isEmpty()) { Collections.sort(subs); out.append(" Subcommands: ").append(subs).append('.'); }
        return out.toString();
    }

    private static String usage() { return "Usage: ;;nxt boss [<key> [status|tp|kc|reset]]"; }

    /** The tile, or the nearest free tile within three. */
    private static WorldTile freeNear(WorldTile tile) {
        for (int r = 0; r <= 3; r++) for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            WorldTile t = new WorldTile(tile.getX() + dx, tile.getY() + dy, tile.getPlane());
            World.getRegion(t.getRegionId(), true);
            if (World.canMoveNPC(t, 1)) return t;
        }
        return null;
    }
}
