package com.rs.game.player.commands.impl.modcommands;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.commands.Command;
import com.rs.game.player.commands.CommandInfo;
import com.rs.game.player.commands.CommandRights;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.utils.Utils;

/**
 * Development helper: preview a raw animation id on the nearest NPC so combat
 * animation candidates can be judged visually without a rebuild. Deliberately
 * NORMAL rank because this is a single-player research server.
 */
@CommandInfo(
        rank = CommandRights.NORMAL,
        possibleCommands = {"npcanim"},
        description = "preview an animation id on the nearest NPC"
)
public class NpcAnimCommand extends Command {

    @Override
    public void executeCommand(Player player, boolean isClientCommand, String command, String... args) {
        if (args.length < 1) {
            player.sendMessage("Usage: ::npcanim <animId> [name filter]");
            return;
        }
        final int anim;
        try {
            anim = Integer.parseInt(args[0]);
        } catch (NumberFormatException bad) {
            player.sendMessage("Usage: ::npcanim <animId> [name filter]");
            return;
        }
        String filter = args.length > 1 ? getRestOfInput(1, args).toLowerCase() : null;
        NPC best = null;
        int bestDist = Integer.MAX_VALUE;
        for (NPC npc : World.getNPCs()) {
            if (npc == null || npc.isDead() || npc.getPlane() != player.getPlane())
                continue;
            String name = npc.getDefinitions() == null || npc.getDefinitions().name == null
                    ? "" : npc.getDefinitions().name.toLowerCase();
            if (filter != null && !name.contains(filter))
                continue;
            int dist = Utils.getDistance(player, npc);
            if (dist < bestDist) {
                bestDist = dist;
                best = npc;
            }
        }
        if (best == null || bestDist > 12) {
            player.sendMessage("No nearby NPC" + (filter != null ? " matching '" + filter + "'" : ""));
            return;
        }
        final NPC target = best;
        player.sendMessage("Preview animation " + anim + " on " + target.getDefinitions().name
                + " (id " + target.getId() + ", " + bestDist + " tiles)");
        WorldTasksManager.schedule(new WorldTask() {
            private int loops;

            @Override
            public void run() {
                if (target.isDead() || target.hasFinished()) {
                    stop();
                    return;
                }
                target.setNextAnimation(new Animation(anim));
                if (++loops >= 8)
                    stop();
            }
        }, 0, 2);
    }
}
