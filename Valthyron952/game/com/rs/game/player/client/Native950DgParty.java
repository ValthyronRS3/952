package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dungeoneering parties (RuneScape Wiki, <i>Dungeoneering#Making a party</i>): one to five players linked by the
 * ring of kinship. The leader forms the party, invites players, and starts the floor for everyone; "To solo a
 * dungeon, a player must still form a party (they will be the only party member)" - a player with no party is
 * treated as a party of one. Parties are not saved (they end on logout), as in the game.
 * World thread only.
 */
final class Native950DgParty {
    static final int MAX = 5;
    private static final Map<Player, Native950DgParty> BY_PLAYER = new IdentityHashMap<Player, Native950DgParty>();
    private static final Map<Player, Native950DgParty> INVITES = new IdentityHashMap<Player, Native950DgParty>();

    final List<Player> members = new ArrayList<Player>();
    /** The floor and complexity the leader chose in the party interface (0 / -1: the leader's last selection). */
    int floor, complexity = -1;
    private Native950DgParty(Player leader) { members.add(leader); }

    static Native950DgParty of(Player p) { return p == null ? null : BY_PLAYER.get(p); }
    /** Leader first; a player without a party is a party of one. */
    static List<Player> members(Player p) {
        Native950DgParty party = of(p);
        if (party == null) return Collections.singletonList(p);
        party.prune();
        return Collections.unmodifiableList(new ArrayList<Player>(party.members));
    }
    static boolean leader(Player p) { Native950DgParty party = of(p); return party == null || party.members.get(0) == p; }

    static String form(Player p) {
        if (of(p) != null) return "You are already in a party.";
        BY_PLAYER.put(p, new Native950DgParty(p));
        return "You form a party. Invite players with your ring of kinship's party options.";
    }

    static String invite(Player leader, String name) {
        Native950DgParty party = of(leader);
        if (party == null) { form(leader); party = of(leader); }
        if (party.members.get(0) != leader) return "Only the party leader can invite players.";
        party.prune();
        if (party.members.size() >= MAX) return "Your party is full.";
        Player target = World.getPlayerByDisplayName(name);
        if (target == null || !target.isNative950() || target.hasFinished()) return "That player is not online.";
        if (target == leader) return "You are already in your party.";
        if (of(target) != null) return target.getDisplayName() + " is already in a party.";
        INVITES.put(target, party);
        target.sendMessage(leader.getDisplayName() + " has invited you to join their Dungeoneering party.");
        Native950DgPartyUi.openInvite(target, party); // the retail invitation screen (949)
        return "You invite " + target.getDisplayName() + " to your party.";
    }

    static boolean invited(Player p) { Native950DgParty party = INVITES.get(p); return party != null && !party.members.isEmpty() && of(party.members.get(0)) == party; }

    static String accept(Player p) {
        Native950DgParty party = INVITES.remove(p);
        if (party == null || party.members.isEmpty() || of(party.members.get(0)) != party) return "You have no party invitation.";
        if (of(p) != null) return "Leave your current party first.";
        party.prune();
        if (party.members.size() >= MAX) return "That party is full.";
        if (Native950Dungeoneering.run(party.members.get(0)) != null) return "That party is already in a dungeon.";
        party.members.add(p); BY_PLAYER.put(p, party);
        for (Player m : party.members) if (m != p) m.sendMessage(p.getDisplayName() + " has joined the party.");
        Native950DgPartyUi.inviteAnswered(p);
        Native950DgPartyUi.refreshMembers(party.members);
        return "You join " + party.members.get(0).getDisplayName() + "'s party.";
    }
    static void decline(Player p) { INVITES.remove(p); }
    /** The pending invitation of this player, or null. */
    static Native950DgParty invitation(Player p) { return INVITES.get(p); }

    /** "Promote": the member becomes the party leader. */
    static void promote(Player leader, Player member) {
        Native950DgParty party = of(leader);
        if (party == null || party.members.get(0) != leader || of(member) != party) return;
        party.members.removeIf(x -> x == member);
        party.members.add(0, member);
        for (Player m : party.members) m.sendMessage(member.getDisplayName() + " is now the party leader.");
    }

    static String leave(Player p) {
        Native950DgParty party = of(p);
        if (party == null) return "You are not in a party.";
        party.members.removeIf(x -> x == p); BY_PLAYER.remove(p);
        for (Player m : party.members) m.sendMessage(p.getDisplayName() + " has left the party."
                + (party.members.get(0) == m && m != null ? " You are the party leader." : ""));
        if (party.members.size() == 0) INVITES.values().removeIf(x -> x == party);
        Native950DgPartyUi.refreshMembers(party.members);
        return "You leave the party.";
    }

    static void onLogout(Player p) { INVITES.remove(p); if (of(p) != null) leave(p); }

    private void prune() {
        for (Player m : new ArrayList<Player>(members))
            if (m == null || m.hasFinished() || !m.isActive()) { members.removeIf(x -> x == m); BY_PLAYER.remove(m); }
    }

    // ------------------------------------------------------------------ invite-by-name prompt (the 1418/1469 input used by presets)
    private static final Object PROMPT = new Object();
    static void promptInvite(Player p) {
        if (p.getRealChannel() == null || !p.getRealChannel().isActive()) return;
        if (p.getInterfaceManager().getInterfaceParentId(1418) != -1 || p.getInterfaceManager().getInterfaceParentId(1469) != -1) return;
        p.getTemporaryAttributtes().put(PROMPT, Long.valueOf(System.nanoTime()));
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.openSub(1477, 750, 1418, true));
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.openSub(1418, 2, 1469, true));
        p.getInterfaceManager().registerNativeOpen(1418, 1477, 750); p.getInterfaceManager().registerNativeOpen(1469, 1418, 2);
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.hideInterface(1477, 748, false));
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varcString(2510, ""));
        p.getRealChannel().writeAndFlush(com.rs.network.protocol.modern950.Native950Packets.runClientScript(110, "Enter the name of the player to invite:"));
    }
    private static void closePrompt(Player p) {
        if (p.getRealChannel() != null && p.getInterfaceManager().getInterfaceParentId(1469) == ((1418 << 16) | 2)) {
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.runClientScript(1548, 9));
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.closeSub(1418, 2));
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.closeSub(1477, 750));
            p.getInterfaceManager().unregisterNativeOpen(1469); p.getInterfaceManager().unregisterNativeOpen(1418);
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.hideInterface(1477, 748, true));
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.runClientScript(1364));
        }
    }
    /** Boss-hook text route (Native950BDungeoneeringFloorBosses.text): consumes only the prompt this class opened. */
    static boolean text(Player p, com.rs.network.protocol.modern950.Native950Actions.StringDialogueAction a) {
        Object opened = p == null ? null : p.getTemporaryAttributtes().remove(PROMPT);
        if (!(opened instanceof Long)) return false;
        closePrompt(p);
        if (a == null || a.isNameDialogue() && a.text() == null || System.nanoTime() - (Long) opened > 120_000_000_000L) { p.sendMessage("That invitation expired."); return true; }
        String name = a.text() == null ? "" : a.text().trim();
        if (name.isEmpty()) return true;
        p.sendMessage(invite(p, name));
        return true;
    }

    static String describe(Player p) {
        List<Player> list = members(p);
        StringBuilder b = new StringBuilder("Party: ");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) b.append(", ");
            b.append(list.get(i).getDisplayName());
            if (i == 0) b.append(" (leader)");
        }
        return b.append('.').toString();
    }
}
