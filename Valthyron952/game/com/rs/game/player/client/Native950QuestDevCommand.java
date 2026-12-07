package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * {@code ;;nxt quest <key|name> [status|reset|set <stage> <flags>|complete|tp]} for every registered quest
 * (FRAMEWORK 19.4), dispatched from {@code Native950DevelopmentCommands}. The same local-only gate as every
 * other development command applies there. {@code ;;nxt quest} alone lists the registered quests.
 */
final class Native950QuestDevCommand {
    private static final List<String> ACTIONS = Arrays.asList("status", "reset", "set", "complete", "tp");
    private Native950QuestDevCommand() { }

    static String run(Player p, String[] args) {
        if (args.length == 0) return list();
        int action = args.length;
        for (int i = 0; i < args.length; i++) if (ACTIONS.contains(args[i])) { action = i; break; }
        if (action == 0) return usage();
        String who = String.join(" ", Arrays.copyOfRange(args, 0, action));
        Integer key = resolve(who);
        if (key == null) return "No registered quest matches \"" + who + "\". " + list();
        Native950QuestRegistry.Native950Quest quest = Native950QuestRegistry.implementation(key);
        Native950QuestModule module = quest instanceof Native950QuestModule ? (Native950QuestModule) quest : null;
        String verb = action < args.length ? args[action] : "status";
        String name = name(key);
        switch (verb) {
            case "status":
                return name + ": " + (module != null ? module.describe(p) : "status " + Native950QuestRegistry.status(p, key));
            case "reset":
                Native950QuestProgress.clear(p, key); Native950QuestAux.clear(p, key); quest.publish(p);
                return name + " reset to not started.";
            case "set": {
                if (args.length != action + 3) return usage();
                try {
                    int stage = Integer.parseInt(args[action + 1]), flags = Integer.parseInt(args[action + 2]);
                    Native950QuestProgress.set(p, key, stage, flags); quest.publish(p);
                    return name + ": row set to " + stage + "/" + flags + ", status " + Native950QuestRegistry.status(p, key) + ".";
                } catch (IllegalArgumentException bad) { return "Refused: " + bad.getMessage(); }
            }
            case "complete": {
                if (module == null || !module.devComplete(p)) return name + " has no completed state to stage.";
                boolean shown = Native950QuestRegistry.complete(p, key);
                return name + " staged complete" + (shown ? " (completion pipeline ran)." : ".");
            }
            case "tp": {
                WorldTile tile = module == null ? null : module.devTile();
                if (tile == null) return name + " has no start tile.";
                WorldTile free = freeNear(tile);
                if (free == null) return "The start of " + name + " is blocked in this cache.";
                p.resetWalkSteps(); p.setRouteEvent(null); p.setNextForceMovement(null); p.setNextWorldTile(free);
                return "Moving to the start of " + name + ".";
            }
            default: return usage();
        }
    }

    /** A key, an exact cache name, or a unique fragment of a registered quest's name. */
    static Integer resolve(String who) {
        String text = who.trim().toLowerCase(Locale.ROOT);
        if (text.matches("\\d+")) { int key = Integer.parseInt(text); return Native950QuestRegistry.implemented(key) ? key : null; }
        List<Integer> partial = new ArrayList<>();
        for (int key : Native950QuestRegistry.implementedKeys()) {
            String name = name(key).toLowerCase(Locale.ROOT);
            if (name.equals(text)) return key;
            if (name.contains(text)) partial.add(key);
        }
        return partial.size() == 1 ? partial.get(0) : null;
    }

    static String name(int key) {
        Native950QuestCatalog.Quest q = com.rs.cache.Cache.STORE == null ? null : Native950QuestCatalog.get(key);
        return q == null ? "quest " + key : q.name;
    }

    private static String list() {
        StringBuilder out = new StringBuilder("Registered quests:");
        for (int key : Native950QuestRegistry.implementedKeys()) out.append(' ').append(key).append('=').append(name(key)).append(';');
        if (!Native950QuestRegistry.moduleFailures().isEmpty()) out.append(" FAILED: ").append(Native950QuestRegistry.moduleFailures().keySet());
        return out.toString();
    }
    private static String usage() { return "Usage: ;;nxt quest <key|name> [status|reset|set <stage> <flags>|complete|tp]"; }

    /** The start tile, or the nearest free tile within three. */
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
