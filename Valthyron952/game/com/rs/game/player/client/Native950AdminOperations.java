package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** World-thread operations behind the local development console's allowlisted buttons. */
public final class Native950AdminOperations {
    private static final int ROSTER_LIMIT = 40;
    private Native950AdminOperations() { }

    /**
     * The console owns confirmation and auditing. Recheck authority here as well: a callback
     * cannot retain the grant after the development property or its connection changes.
     * No operation loads an offline account or uses the legacy logout/save path.
     */
    public static String execute(Player actor, Channel channel, String operation, String input) {
        if (!Native950AdminAccess.allowed(actor, channel)) return "Local development access is required.";
        if (!Native950AdminAccess.ready(actor, channel)) return "Wait until your character can act.";
        if ("status".equals(operation)) return status();
        if ("roster".equals(operation)) return roster();
        if ("broadcast".equals(operation)) return broadcast(input);
        if (!targetOperation(operation)) return "Unknown admin operation.";
        String name = canonicalName(input);
        if (name == null) return "Enter a player name: 1-12 letters, digits, spaces, underscores or hyphens.";
        List<Player> players = onlinePlayers();
        Player target = findTarget(players, name);
        if (target == null) return "No unique online native player matches that name. Check the online roster.";
        if ("inspect".equals(operation)) return inspect(target);
        if ("inventory".equals(operation)) return container(target, false);
        if ("equipment".equals(operation)) return container(target, true);
        if ("kick".equals(operation)) return kick(actor, target);
        if (target.isDead() || target.isLocked() || target.closeInterfaceLocked)
            return "That player cannot act right now.";
        if ("heal".equals(operation)) {
            target.getSkills().restoreSkills();
            target.getPrayer().restorePrayer(target.getSkills().getLevelForXp(Skills.PRAYER) * 10);
            target.setRunEnergy(100);
            target.setHitpoints(target.getMaxHitpoints());
            target.refreshHitPoints();
            tell(target.getRealChannel(), "An administrator restored your life points, prayer, run energy and skills.");
            return "Restored " + display(target) + ".";
        }
        return move(actor, target, "bring".equals(operation));
    }

    private static boolean targetOperation(String operation) {
        return "inspect".equals(operation) || "inventory".equals(operation) || "equipment".equals(operation)
                || "goto".equals(operation) || "bring".equals(operation) || "heal".equals(operation)
                || "kick".equals(operation);
    }

    private static String status() {
        Runtime runtime = Runtime.getRuntime();
        long used = runtime.totalMemory() - runtime.freeMemory();
        long seconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000;
        return "Server: " + onlinePlayers().size() + " online native players; "
                + World.getPlayers().size() + " total players; " + World.getNPCs().size()
                + " loaded NPCs; " + Native950Instances.liveCount() + " instances.\n"
                + "JVM uptime " + seconds / 3600 + "h " + seconds / 60 % 60 + "m " + seconds % 60
                + "s; heap " + used / 1048576 + " MiB used / " + runtime.totalMemory() / 1048576
                + " MiB committed / " + runtime.maxMemory() / 1048576 + " MiB max.\n"
                + "Processors " + runtime.availableProcessors() + "; live threads "
                + ManagementFactory.getThreadMXBean().getThreadCount() + ". Development access: local, opt-in, native 950.";
    }

    private static String roster() {
        List<Player> players = onlinePlayers();
        Collections.sort(players, Comparator.comparing(Native950AdminOperations::display, String.CASE_INSENSITIVE_ORDER));
        StringBuilder result = new StringBuilder("Online native players: ").append(players.size()).append('.');
        for (int i = 0; i < Math.min(players.size(), ROSTER_LIMIT); i++) {
            Player player = players.get(i);
            result.append('\n').append('#').append(player.getIndex()).append(' ').append(display(player))
                    .append(" [").append(plain(player.getUsername(), 12)).append("] at ")
                    .append(tile(player)).append("; ").append(state(player)).append('.');
        }
        if (players.size() > ROSTER_LIMIT) result.append("\nShowing the first ").append(ROSTER_LIMIT)
                .append(". You can inspect any online player by exact username.");
        return result.toString();
    }

    private static String inspect(Player player) {
        return display(player) + " [" + plain(player.getUsername(), 12) + "] #" + player.getIndex()
                + "; " + tile(player) + "; region " + player.getRegionId() + "; " + state(player) + ".\n"
                + "Life points " + 10L * player.getHitpoints() + "/" + 10L * player.getMaxHitpoints()
                + "; prayer " + player.getPrayer().getPrayerpoints() + "/"
                + player.getSkills().getLevelForXp(Skills.PRAYER) * 10 + "; run " + player.getRunEnergy()
                + "%; combat " + player.getSkills().getCombatLevelWithSummoning()
                + "; total level " + player.getSkills().getTotalLevel(player) + ".\n"
                + "Backpack " + occupied(player.getInventory().items.getItems()) + "/"
                + player.getInventory().items.getItems().length + "; equipment "
                + occupied(player.getEquipment().getItems().getItems()) + "; instance "
                + (Native950Instances.of(player) == null ? "none" : "active")
                + "; movement pending " + moving(player) + "; rights " + player.getRights() + ".";
    }

    private static String container(Player player, boolean equipment) {
        Item[] items = equipment ? player.getEquipment().getItems().getItems() : player.getInventory().items.getItems();
        StringBuilder result = new StringBuilder(display(player)).append(" - ")
                .append(equipment ? "equipment" : "backpack").append(" (slot: item ID x quantity).");
        for (int slot = 0; slot < items.length; slot++) {
            Item item = items[slot];
            if (item != null && item.getAmount() > 0)
                result.append("\nSlot ").append(slot).append(": ").append(item.getId())
                        .append(" x ").append(item.getAmount()).append('.');
        }
        if (occupied(items) == 0) result.append("\nEmpty.");
        return result.toString();
    }

    private static String move(Player actor, Player target, boolean bring) {
        if (actor == target) return "You are already at your own position.";
        if (moving(actor) || moving(target)) return "Both players must finish movement first.";
        // Direct coordinates cannot admit a guest or maintain an owner's instance lifecycle.
        if (Native950Instances.of(actor) != null || Native950Instances.of(target) != null
                || Native950Instances.byRegion(actor.getRegionId()) != null
                || Native950Instances.byRegion(target.getRegionId()) != null
                || actor.isAtDynamicRegion() || target.isAtDynamicRegion())
            return "Both players must leave their instances before using player teleport.";
        Player moved = bring ? target : actor;
        Player destination = bring ? actor : target;
        WorldTile tile = new WorldTile(destination);
        World.getRegion(tile.getRegionId(), true);
        if (!World.isRegionLoaded(tile.getRegionId()) || !World.canMoveNPC(tile, moved.getSize()))
            return "That destination is unavailable or blocked in the cache.";
        moved.getActionManager().forceStop();
        moved.resetWalkSteps();
        moved.setRouteEvent(null);
        moved.setNextForceMovement(null);
        moved.setNextWorldTile(tile);
        if (bring) tell(target.getRealChannel(), "An administrator is bringing you to " + tile(actor) + ".");
        return "Moving " + display(moved) + " to " + tile(destination) + ".";
    }

    private static String kick(Player actor, Player target) {
        if (actor == target) return "Use the normal logout button to disconnect yourself.";
        Channel targetChannel = target.getRealChannel();
        tell(targetChannel, "An administrator disconnected this session.");
        // Native world removal calls Native950Session.close(), which checkpoints the online
        // account and retires native UI/trades/instances. Legacy forceLogout writes legacy saves.
        targetChannel.writeAndFlush(Native950Packets.logoutFull()).addListener(ChannelFutureListener.CLOSE);
        return "Disconnected " + display(target) + "; normal native session cleanup will save progress.";
    }

    private static String broadcast(String input) {
        String message = announcement(input);
        if (message == null) return "Use 1-120 printable characters without angle brackets or line breaks.";
        int sent = 0;
        for (Player player : onlinePlayers()) {
            tell(player.getRealChannel(), "[Admin announcement] " + message);
            sent++;
        }
        return "Announcement sent to " + sent + " online native player" + (sent == 1 ? "." : "s.");
    }

    private static List<Player> onlinePlayers() {
        List<Player> players = new ArrayList<>();
        for (Player player : World.getPlayers()) if (online(player)) players.add(player);
        return players;
    }

    static boolean online(Player player) {
        return player != null && player.isNative950() && player.isActive() && !player.hasFinished()
                && player.getRealChannel() != null && player.getRealChannel().isActive();
    }

    /** Reject a display-name/username collision instead of silently operating on the first entry. */
    static Player findTarget(Iterable<Player> players, String canonical) {
        if (canonical == null) return null;
        Player found = null;
        for (Player player : players) {
            if (!online(player)) continue;
            if (!canonical.equals(canonicalName(player.getUsername()))
                    && !canonical.equals(canonicalName(player.getDisplayName()))) continue;
            if (found != null && found != player) return null;
            found = player;
        }
        return found;
    }

    static String canonicalName(String name) {
        try { return Native950Save.canonicalUsername(name); }
        catch (IllegalArgumentException | NullPointerException invalid) { return null; }
    }

    static String announcement(String input) {
        if (input == null || input.length() > 120) return null;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c < 32 || c > 126 || c == '<' || c == '>') return null;
        }
        String text = input.trim();
        return text.isEmpty() ? null : text;
    }

    private static boolean moving(Player player) {
        return player.hasWalkSteps() || player.getNextWorldTile() != null
                || player.getNextForceMovement() != null || player.isNative950ForceMovementActive();
    }

    private static int occupied(Item[] items) {
        int count = 0;
        for (Item item : items) if (item != null && item.getAmount() > 0) count++;
        return count;
    }

    private static String state(Player player) {
        return player.isDead() ? "dead" : player.isLocked() ? "locked" : "active";
    }

    private static String display(Player player) { return plain(player.getDisplayName(), 12); }
    private static String tile(Player player) { return player.getX() + "," + player.getY() + "," + player.getPlane(); }
    private static void tell(Channel channel, String text) { channel.write(Native950Packets.gameMessage(0, text)); }

    private static String plain(String value, int limit) {
        if (value == null) return "unknown";
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < value.length() && text.length() < limit; i++) {
            char c = value.charAt(i);
            text.append(c >= 32 && c <= 126 && c != '<' && c != '>' ? c : '?');
        }
        return text.toString();
    }
}
