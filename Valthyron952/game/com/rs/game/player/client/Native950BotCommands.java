package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Local development controls. Authorization is enforced by Native950DevelopmentCommands. */
final class Native950BotCommands {
    private static final Set<String> LEGACY = new HashSet<>(Arrays.asList(
            "spawnbot", "spawnidlebot", "spawnlumbot", "spawnlumbridgebot", "spawnironbot",
            "clearlumbots", "clearlumbridgebots", "spawnwanderbot", "clearwanderbots", "gebots",
            "cleargebots", "botprofile", "despawnbot", "clearbots", "botcount", "botdebug", "botcheck",
            "spawnscbot", "scfillbots", "scfill", "scbotdebug", "spawnswbot", "swfillbots", "swfill", "swbotdebug"));
    static boolean isLegacyCommand(String text) {
        if (text == null || !(text.startsWith(";;") || text.startsWith("::"))) return false;
        return LEGACY.contains(text.substring(2).trim().toLowerCase(Locale.ROOT).split("\\s+", 2)[0]);
    }
    static String handle(Player player, String[] args) {
        Native950Bots bots = Native950World.getInstance().bots();
        try {
            String op = args.length == 0 ? "help" : args[0];
            if(op.equals("live") && args.length<=2) {
                Native950LiveBots live=Native950World.getInstance().liveBots();
                String verb=args.length==1?"status":args[1];
                if(verb.equals("start"))return "Live population: "+live.start()+" players.";
                if(verb.equals("stop"))return "Removed "+live.stop()+" live players.";
                if(verb.equals("status"))return live.status();
                if(verb.equals("who")){String roster=live.roster(40);System.out.println("[Live bots] roster "+System.lineSeparator()+roster);return "Roster of "+live.count()+" written to the server log.";}
                return ";;bots live start|stop|status|who";
            }
            if((op.equals("lumbridge")||op.equals("cities")) && args.length<=2) {
                Native950LumbridgeBots population=op.equals("cities")?Native950World.getInstance().cityBots():Native950World.getInstance().lumbridgeBots();
                String verb=args.length==1?"status":args[1];
                if(verb.equals("start"))return op+" population: "+population.start()+" bots.";
                if(verb.equals("stop"))return "Removed "+population.stop()+" "+op+" bots.";
                if(verb.equals("status"))return population.status();
                return ";;bots "+op+" start|stop|status";
            }
            if (op.equals("spawn") && (args.length == 2 || args.length == 3))
                return "Spawned bot " + bots.spawn(args[1], new WorldTile(player), bots.createScript(args.length == 3 ? args[2] : "idle")) + ".";
            if (op.equals("scripts") && args.length == 1) return "Scripts: " + String.join(", ", bots.scripts());
            if (op.equals("clear") && args.length == 1) return "Removed " + bots.clear() + " bots.";
            if (op.equals("count") && args.length == 1) return "Bots: " + bots.count() + "/" + Native950Bots.MAX_BOTS + "; failures: " + bots.failures();
            if (op.equals("list") && args.length == 1) {
                List<Native950Bots.Snapshot> rows = bots.snapshots();
                StringBuilder result = new StringBuilder("Bots: " + rows.size());
                for (int i = 0; i < Math.min(8, rows.size()); i++) result.append(" | ").append(rows.get(i));
                return result.toString();
            }
            if (args.length >= 2) {
                long id = Long.parseLong(args[1]);
                if (op.equals("script") && args.length == 3) return bots.replaceScript(id, bots.createScript(args[2])) ? "Bot script changed." : "Bot unavailable; see server log if the script failed.";
                if (op.equals("remove") && args.length == 2) return bots.despawn(id) ? "Bot removed." : "Bot not found.";
                if ((op.equals("pause") || op.equals("resume")) && args.length == 2)
                    return bots.pause(id, op.equals("pause")) ? "Bot " + op + "." : "Bot not found.";
                if (op.equals("info") && args.length == 2) {
                    for (Native950Bots.Snapshot row : bots.snapshots()) if (row.id == id) return row.toString();
                    return "Bot not found.";
                }
                if (op.equals("walk") && args.length == 4) {
                    final int x = Integer.parseInt(args[2]), y = Integer.parseInt(args[3]);
                    boolean[] routed = {false};
                    boolean found = bots.withBot(id, api -> routed[0] = api.walkTo(new WorldTile(x, y, api.player().getPlane())));
                    return !found ? "Bot not found." : routed[0] ? "Bot route queued." : "Bot cannot reach that tile now.";
                }
            }
            return ";;bots live start|stop|status|who | lumbridge start|stop|status | spawn <key> [script] | count | list | scripts | script <id> <name> | info/remove/pause/resume <id> | walk <id> <x> <y> | clear";
        } catch (IllegalArgumentException | IllegalStateException invalid) { return invalid.getMessage(); }
    }
    private Native950BotCommands() { }
}
