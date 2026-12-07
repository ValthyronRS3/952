package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.List;

/**
 * The retail Dungeoneering party screens of the 950 cache, in place of the pass-1 chatbox menus (RuneScape Wiki,
 * <i>Dungeoneering#Making a party</i>, <i>#Floor</i>, <i>#Complexity</i>, <i>#Party size difficulty</i>, <i>#Dungeon size</i>).
 *
 * <ul>
 * <li><b>91</b> the party interface, in the Minigames window (enum 7716 key 17 -> 1477:291, opened like the 910 engine's
 *     {@code sendMinigameTab}: unlock script 8862, open script 8310). Names are client strings 2376-2380, floor client var
 *     1180, complexity 1183 (1 low, 2 high: script 3333), current/previous progress 1181/1182. Buttons: 25 Form Party,
 *     26 Invite Player, 17 Leave Party (leader), 24 Leave Party (member), 3 Change Floor, 1 Change Complexity; the
 *     member rows 19-23 carry Inspect/Kick/Promote; 2 and 4 grey out the change buttons for non-leaders.</li>
 * <li><b>947</b> Select Floor: floor f's button is component f + 6 + f/5; member row k shows floor sprites
 *     89 + 124k + (f - 1) and ticks 150 + 124k + (f - 1); Confirm 721; the selection panel texts 711/712/727; the floor
 *     buffs panel (script 6000) reads varbits 24882-24886 (stacks) and 2361 (floors ticked).</li>
 * <li><b>938</b> Select Complexity: Low 8, High 10 (marked by script 5955), Confirm 61, texts 6 and 49.</li>
 * <li><b>949</b> Dungeon Party Invite: names 2371-2375, combat/Dungeoneering/highest/total levels 1153-1172, floor 1173,
 *     complexity 1174, Accept 61, Decline 68.</li>
 * <li><b>1049</b> Floor Settings at the dungeon entrance: player vars 4474 (party size difficulty), 4475 (party size),
 *     4476 (complexity 1/2), client vars 4188 (hard mode unlocked), 4189 (hard mode chosen); Hard Mode Yes 21 / No 23,
 *     party size 28/31/35/39/45, size Small 51 / Medium 53 / Large 55, Enter Dungeon 58.</li>
 * </ul>
 * World thread only.
 */
final class Native950DgPartyUi {
    private Native950DgPartyUi() { }
    static final int ROOT = 1477, TAB_HOST = 291, TAB_KEY = 17, CENTRAL = 736, CENTRAL_WRAP = 733;
    static final int PARTY = 91, FLOORS = 947, COMPLEXITY = 938, INVITE = 949, SETTINGS = 1049;
    // 91
    static final int P_CHANGE_COMPLEXITY = 1, P_COMPLEXITY_LOCK = 2, P_CHANGE_FLOOR = 3, P_FLOOR_LOCK = 4,
            P_LEAVE_LEADER = 17, P_LEAVE_MEMBER = 24, P_FORM = 25, P_INVITE = 26, P_NAME = 19;
    static final int NAMES_VARCSTR = 2376, VARC_FLOOR = 1180, VARC_PROGRESS = 1181, VARC_PREVIOUS = 1182, VARC_COMPLEXITY = 1183;
    // 947
    static final int F_CONFIRM = 721, F_NUMBER = 711, F_THEME = 712, F_SUMMARY = 727, F_CLOSE = 754, ROW_STRIDE = 124;
    static final int[] BUFF_VARBITS = {24882, 24883, 24884, 24885, 24886};
    static final int TICKED_VARBIT = 2361;
    static final String[] THEME_NAMES = {"Frozen", "Abandoned", "Furnished", "Occult", "Warped"};
    // 938
    static final int C_LOW = 8, C_HIGH = 10, C_CONFIRM = 61, C_TEXT = 6, C_PENALTY = 49, C_CLOSE = 54, C_MARK = 5955;
    /** 938's skill labels: the combat group (34 Combat .. 48 Mining) and the rest (16 .. 32); Low lights only Combat. */
    static final int[] C_SKILL_TEXT = {34, 36, 38, 40, 42, 44, 46, 48, 16, 18, 20, 22, 24, 26, 28, 30, 32};
    static final String[] C_SKILLS = {"Combat", "Creating Armour", "Creating Weapons", "Cooking", "Firemaking", "Woodcutting", "Fishing",
            "Mining", "Farming Seeds", "Farming Textiles", "Herblore", "Hunting", "Thieving", "Summoning", "Construction", "Runecrafting", "Divination"};
    // 949
    static final int I_ACCEPT = 61, I_DECLINE = 68, I_CLOSE = 57, I_NAMES = 2371, I_COMBAT = 1153, I_DUNG = 1158, I_HIGHEST = 1163,
            I_TOTAL = 1168, I_FLOOR = 1173, I_COMPLEXITY = 1174;
    // 1049
    static final int S_HARD_YES = 21, S_HARD_NO = 23, S_ENTER = 58, S_CLOSE = 60;
    static final int[] S_DIFFICULTY = {28, 31, 35, 39, 45}, S_DIFFICULTY_TEXT = {11, 62, 64, 42, 48}, S_SIZE = {51, 53, 55};
    static final int VARP_DIFFICULTY = 4474, VARP_PARTY = 4475, VARP_COMPLEXITY = 4476, VARC_HARD_UNLOCKED = 4188, VARC_HARD = 4189;

    private static final Object VIEW = new Object();
    static final class View {
        int modal, floor, complexity, size, difficulty = 1;
        boolean hard;
        long openedAt;
        Native950DgParty invitedBy;
    }
    static View view(Player p) {
        Object v = p.getTemporaryAttributtes().get(VIEW);
        if (v instanceof View) return (View) v;
        View created = new View();
        p.getTemporaryAttributtes().put(VIEW, created);
        return created;
    }
    static View existing(Player p) { Object v = p.getTemporaryAttributtes().get(VIEW); return v instanceof View ? (View) v : null; }

    private static void send(Player p, Native950Packets.Packet packet) { if (p.getRealChannel() != null) p.getRealChannel().write(packet); }
    private static void hide(Player p, int face, int comp, boolean hidden) { send(p, Native950Packets.hideInterface(face, comp, hidden)); }
    private static void text(Player p, int face, int comp, String s) { send(p, Native950Packets.interfaceText(face, comp, s)); }
    private static void events(Player p, int face, int comp, int settings) { send(p, Native950Packets.interfaceEvents(face, comp, -1, -1, settings)); }
    private static void varp(Player p, int id, int value) { p.getVarsManager().setVar(id, value); send(p, Native950Packets.varp(id, value)); }
    private static void varbit(Player p, int id, int value) {
        try { p.getVarsManager().setVarBit(id, value); } catch (RuntimeException unknown) { return; }
        send(p, value >= 0 && value <= 255 ? Native950Packets.varbitSmall(id, value) : Native950Packets.varbitLarge(id, value));
    }
    static boolean mounted(Player p, int face, int host) { return p.getInterfaceManager().getInterfaceParentId(face) == ((ROOT << 16) | host); }

    // ------------------------------------------------------------------ party state helpers
    static int uiComplexity(int complexity) { return complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH ? 2 : 1; }
    /** The party's chosen floor, defaulting to the leader's last, clamped to what every member may enter. */
    static int partyFloor(Player leader) {
        Native950DgParty party = Native950DgParty.of(leader);
        int floor = party != null && party.floor > 0 ? party.floor : Native950Dungeoneering.progress(leader).lastFloor();
        return Math.max(1, Math.min(floor, maxFloor(Native950DgParty.members(leader))));
    }
    static int partyComplexity(Player leader) {
        Native950DgParty party = Native950DgParty.of(leader);
        int c = party != null && party.complexity >= 0 ? party.complexity : Native950Dungeoneering.progress(leader).lastComplexity();
        return c == Native950DungeoneeringRewards.COMPLEXITY_HIGH && highAllowed(Native950DgParty.members(leader)) ? c : Native950DungeoneeringRewards.COMPLEXITY_LOW;
    }
    static int maxFloor(List<Player> members) {
        int max = Native950DungeoneeringRewards.MAX_FLOOR;
        for (Player m : members) max = Math.min(max, Native950Dungeoneering.progress(m).selectableFloors(m.getSkills().getLevelForXp(Skills.DUNGEONEERING)));
        return Math.max(1, max);
    }
    static boolean highAllowed(List<Player> members) {
        for (Player m : members) if (!Native950Dungeoneering.progress(m).highComplexityUnlocked()) return false;
        return true;
    }
    static boolean inDungeon(Player p) { return Native950Dungeoneering.run(p) != null; }

    // ------------------------------------------------------------------ 91: the party interface
    /** Ring of kinship "Open party interface": the party window in the Minigames slot. */
    static void openParty(Player p) {
        if (!mounted(p, PARTY, TAB_HOST)) {
            send(p, Native950Packets.openSub(ROOT, TAB_HOST, PARTY, true));
            p.getInterfaceManager().registerNativeOpen(PARTY, ROOT, TAB_HOST);
        }
        send(p, Native950Packets.runClientScript(8862, TAB_KEY, 1));
        send(p, Native950Packets.runClientScript(8310, TAB_KEY));
        for (int c : new int[]{P_CHANGE_COMPLEXITY, P_CHANGE_FLOOR, P_LEAVE_LEADER, P_LEAVE_MEMBER, P_FORM, P_INVITE}) events(p, PARTY, c, 2);
        for (int i = 0; i < Native950DgParty.MAX; i++) events(p, PARTY, P_NAME + i, 2 | 4 | 8);
        refreshParty(p);
    }
    static void refreshParty(Player p) {
        if (p == null || !mounted(p, PARTY, TAB_HOST)) return;
        Native950DgParty party = Native950DgParty.of(p);
        List<Player> members = Native950DgParty.members(p);
        boolean leader = party != null && members.get(0) == p, inside = inDungeon(p);
        for (int i = 0; i < Native950DgParty.MAX; i++) {
            Player m = party != null && i < members.size() ? members.get(i) : null;
            send(p, Native950Packets.varcString(NAMES_VARCSTR + i, m == null ? "" : m.getDisplayName()));
            hide(p, PARTY, P_NAME + i, m == null);
        }
        Player lead = members.get(0);
        send(p, Native950Packets.varc(VARC_FLOOR, party == null ? 0 : partyFloor(lead)));
        send(p, Native950Packets.varc(VARC_COMPLEXITY, party == null ? 0 : uiComplexity(partyComplexity(lead))));
        send(p, Native950Packets.varc(VARC_PROGRESS, Native950Dungeoneering.progress(p).currentProgress()));
        send(p, Native950Packets.varc(VARC_PREVIOUS, 0)); // prestige ("previous progress") was removed by Dungeoneering Remastered
        hide(p, PARTY, P_FORM, party != null);
        hide(p, PARTY, P_INVITE, !leader);
        hide(p, PARTY, P_LEAVE_LEADER, !leader);
        hide(p, PARTY, P_LEAVE_MEMBER, party == null || leader);
        hide(p, PARTY, P_COMPLEXITY_LOCK, leader && !inside);
        hide(p, PARTY, P_FLOOR_LOCK, leader && !inside);
    }
    static void refreshMembers(List<Player> members) { for (Player m : members) refreshParty(m); }

    // ------------------------------------------------------------------ central screens
    static void openCentral(Player p, int face) {
        View v = view(p);
        if (v.modal != 0 && v.modal != face) closeCentral(p);
        if (!mounted(p, face, CENTRAL)) {
            send(p, Native950Packets.openSub(ROOT, CENTRAL, face, false));
            p.getInterfaceManager().registerNativeOpen(face, ROOT, CENTRAL);
            hide(p, ROOT, CENTRAL_WRAP, false);
        }
        v.modal = face; v.openedAt = System.nanoTime();
    }
    static void closeCentral(Player p) {
        View v = existing(p);
        if (v == null || v.modal == 0) return;
        int face = v.modal; v.modal = 0;
        if (face == INVITE && v.invitedBy != null) { v.invitedBy = null; Native950DgParty.decline(p); }
        if (mounted(p, face, CENTRAL)) {
            send(p, Native950Packets.closeSub(ROOT, CENTRAL));
            p.getInterfaceManager().unregisterNativeOpen(face);
            hide(p, ROOT, CENTRAL_WRAP, true);
        }
    }
    /** Native950Interactions.closeModal hook: the client's X; a request within 0.8 s of an open is the open settling. */
    static boolean closeModal(Player p) {
        View v = existing(p);
        if (v == null || v.modal == 0) return false;
        if (System.nanoTime() - v.openedAt < 800_000_000L) return true;
        closeCentral(p); return false;
    }

    // ---- 947 floors
    static String leaderRefusal(Player p) {
        Native950DgParty party = Native950DgParty.of(p);
        if (party == null) return "You must be in a party to do that.";
        if (Native950DgParty.members(p).get(0) != p) return "Only your party's leader can change these settings.";
        if (inDungeon(p)) return "You cannot change these settings while in a dungeon.";
        return null;
    }
    static void openFloors(Player p) {
        String refusal = leaderRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        List<Player> members = Native950DgParty.members(p);
        int max = maxFloor(members);
        openCentral(p, FLOORS);
        for (int f = 1; f <= Native950DungeoneeringRewards.MAX_FLOOR; f++) {
            hide(p, FLOORS, floorButton(f), f > max);
            if (f <= max) events(p, FLOORS, floorButton(f), 2);
        }
        for (int row = 0; row < Native950DgParty.MAX; row++) {
            Player m = row < members.size() ? members.get(row) : null;
            int memberMax = m == null ? 0 : Native950Dungeoneering.progress(m).selectableFloors(m.getSkills().getLevelForXp(Skills.DUNGEONEERING));
            for (int f = 1; f <= Native950DungeoneeringRewards.MAX_FLOOR; f++) {
                hide(p, FLOORS, floorSprite(row, f), f > memberMax);
                hide(p, FLOORS, floorTick(row, f), m == null || !Native950Dungeoneering.progress(m).ticked(f));
            }
        }
        Native950DungeoneeringProgress progress = Native950Dungeoneering.progress(p);
        for (int b = 0; b < BUFF_VARBITS.length; b++) varbit(p, BUFF_VARBITS[b], progress.buffStacks(b));
        varbit(p, TICKED_VARBIT, progress.buffsAwarded() % 60);
        events(p, FLOORS, F_CONFIRM, 2);
        selectFloor(p, partyFloor(p));
    }
    static int floorButton(int floor) { return floor + 6 + floor / 5; }
    static int floorSprite(int row, int floor) { return 89 + ROW_STRIDE * row + floor - 1; }
    static int floorTick(int row, int floor) { return 150 + ROW_STRIDE * row + floor - 1; }
    static int floorOfButton(int component) {
        for (int f = 1; f <= Native950DungeoneeringRewards.MAX_FLOOR; f++) if (floorButton(f) == component) return f;
        return -1;
    }
    static void selectFloor(Player p, int floor) {
        if (floor < 1 || floor > maxFloor(Native950DgParty.members(p))) { p.sendMessage("A member in your party can't do this floor."); return; }
        view(p).floor = floor;
        text(p, FLOORS, F_NUMBER, Integer.toString(floor));
        text(p, FLOORS, F_THEME, THEME_NAMES[Native950DgRooms.mapTheme(floor)]);
        text(p, FLOORS, F_SUMMARY, "Floor " + floor + " (" + Native950DungeoneeringData.floor(floor).theme + ")");
    }
    static void confirmFloor(Player p) {
        View v = view(p);
        String refusal = leaderRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); closeCentral(p); return; }
        if (v.floor < 1 || v.floor > maxFloor(Native950DgParty.members(p))) { p.sendMessage("A member in your party can't do this floor."); return; }
        Native950DgParty.of(p).floor = v.floor;
        Native950Dungeoneering.progress(p).rememberSelection(v.floor, -1, -1);
        closeCentral(p);
        refreshMembers(Native950DgParty.members(p));
        for (Player m : Native950DgParty.members(p)) m.sendMessage("The party's floor is now " + v.floor + ".");
    }

    // ---- 938 complexity
    static void openComplexity(Player p) {
        String refusal = leaderRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        openCentral(p, COMPLEXITY);
        for (int c : new int[]{C_LOW, C_HIGH, C_CONFIRM}) events(p, COMPLEXITY, c, 2);
        selectComplexity(p, partyComplexity(p));
    }
    static void selectComplexity(Player p, int complexity) {
        if (complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH && !highAllowed(Native950DgParty.members(p))) {
            p.sendMessage("A member in your party can't do this complexity. Complete one dungeon at low complexity first."); return;
        }
        view(p).complexity = complexity;
        boolean high = complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH;
        send(p, Native950Packets.runClientScript(C_MARK, uiComplexity(complexity)));
        text(p, COMPLEXITY, C_TEXT, high ? "High" : "Low");
        for (int i = 0; i < C_SKILLS.length; i++) text(p, COMPLEXITY, C_SKILL_TEXT[i], (high || i == 0 ? "" : "<col=383838>") + C_SKILLS[i]);
        // Complexity: "Entering a dungeon in low complexity incurs a -75% experience penalty"
        text(p, COMPLEXITY, C_PENALTY, high ? "0% XP Penalty" : "75% XP Penalty");
    }
    static void confirmComplexity(Player p) {
        View v = view(p);
        String refusal = leaderRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); closeCentral(p); return; }
        if (v.complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH && !highAllowed(Native950DgParty.members(p))) { p.sendMessage("A member in your party can't do this complexity."); return; }
        Native950DgParty.of(p).complexity = v.complexity;
        Native950Dungeoneering.progress(p).rememberSelection(-1, v.complexity, -1);
        closeCentral(p);
        refreshMembers(Native950DgParty.members(p));
        for (Player m : Native950DgParty.members(p)) m.sendMessage("The party's complexity is now " + (v.complexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH ? "high" : "low") + ".");
    }

    // ---- 949 invitation
    /** The invitee sees the party's details and accepts or declines (Dungeoneering#Making a party). */
    static void openInvite(Player invitee, Native950DgParty party) {
        View v = view(invitee);
        if (v.modal != 0 && v.modal != INVITE) {
            invitee.sendMessage(party.members.get(0).getDisplayName() + " has invited you to join their Dungeoneering party. Open your ring of kinship's party interface to answer.");
            v.invitedBy = party;
            return;
        }
        openCentral(invitee, INVITE);
        v.invitedBy = party;
        for (int i = 0; i < Native950DgParty.MAX; i++) {
            Player m = i < party.members.size() ? party.members.get(i) : null;
            send(invitee, Native950Packets.varcString(I_NAMES + i, m == null ? "" : m.getDisplayName()));
            send(invitee, Native950Packets.varc(I_COMBAT + i, m == null ? 0 : m.getSkills().getCombatLevelWithSummoning()));
            send(invitee, Native950Packets.varc(I_DUNG + i, m == null ? 0 : m.getSkills().getLevelForXp(Skills.DUNGEONEERING)));
            send(invitee, Native950Packets.varc(I_HIGHEST + i, m == null ? 0 : highest(m)));
            send(invitee, Native950Packets.varc(I_TOTAL + i, m == null ? 0 : m.getSkills().getTotalLevel()));
        }
        Player lead = party.members.get(0);
        send(invitee, Native950Packets.varc(I_FLOOR, partyFloor(lead)));
        send(invitee, Native950Packets.varc(I_COMPLEXITY, uiComplexity(partyComplexity(lead))));
        for (int c : new int[]{I_ACCEPT, I_DECLINE}) events(invitee, INVITE, c, 2);
    }
    /** The invitation was answered elsewhere (the tutor's dialogue): its screen closes. */
    static void inviteAnswered(Player p) {
        View v = existing(p);
        if (v == null) return;
        v.invitedBy = null;
        if (v.modal == INVITE) closeCentral(p);
    }
    private static int highest(Player p) { int h = 1; for (int s = 0; s < Skills.SKILL_NAME.length && s < 30; s++) try { h = Math.max(h, p.getSkills().getLevelForXp(s)); } catch (RuntimeException ignored) { } return h; }

    // ---- 1049 floor settings at the entrance
    /** The dungeon entrance: the leader chooses the party size difficulty and dungeon size, then enters. */
    static void openSettings(Player p) {
        if (Native950DgParty.of(p) == null) p.sendMessage(Native950DgParty.form(p));
        List<Player> members = Native950DgParty.members(p);
        if (members.get(0) != p) { p.sendMessage("Only your party's leader can start a dungeon."); return; }
        View v = view(p);
        openCentral(p, SETTINGS);
        int complexity = partyComplexity(p);
        v.difficulty = members.size(); v.hard = false;
        v.size = complexity == Native950DungeoneeringRewards.COMPLEXITY_LOW ? Native950DungeoneeringRewards.SMALL
                : Math.max(0, Math.min(2, Native950Dungeoneering.progress(p).lastSize()));
        varp(p, VARP_DIFFICULTY, v.difficulty);
        varp(p, VARP_PARTY, members.size());
        varp(p, VARP_COMPLEXITY, uiComplexity(complexity));
        send(p, Native950Packets.varc(VARC_HARD_UNLOCKED, Native950DgTasks.eliteComplete(p) ? 1 : 0));
        send(p, Native950Packets.varc(VARC_HARD, 0));
        for (int c : S_DIFFICULTY) events(p, SETTINGS, c, 2);
        for (int c : S_SIZE) events(p, SETTINGS, c, 2);
        for (int c : new int[]{S_HARD_YES, S_HARD_NO, S_ENTER}) events(p, SETTINGS, c, 2);
        difficultyTexts(p);
    }
    static void difficultyTexts(Player p) {
        View v = view(p);
        int players = Native950DgParty.members(p).size();
        for (int d = 1; d <= 5; d++) {
            double bonus = Native950DungeoneeringRewards.difficultyBonus(v.size, players, d);
            text(p, SETTINGS, S_DIFFICULTY_TEXT[d - 1], d + "  " + (bonus >= 0 ? "+" : "") + Math.round(bonus * 100) + "% XP");
        }
    }
    static void enter(Player p) {
        View v = view(p);
        List<Player> members = Native950DgParty.members(p);
        if (members.get(0) != p) { closeCentral(p); p.sendMessage("Only your party's leader can start a dungeon."); return; }
        if (v.hard) { p.sendMessage("To enable Hard Mode you need to be on a members' world, complete all of the Elite Daemonheim Tasks and be on high complexity."); return; }
        int floor = partyFloor(p), complexity = partyComplexity(p);
        closeCentral(p);
        String started = Native950Dungeoneering.startFloor(p, floor, complexity, v.size, members, Math.max(1, Math.min(v.difficulty, members.size())),
                Long.getLong("native950.dungeoneering.seed", System.nanoTime()));
        p.sendMessage(started);
        if (Native950Dungeoneering.run(p) != null) {
            Native950Dungeoneering.progress(p).rememberSelection(floor, complexity, v.size);
            refreshMembers(members);
        }
    }

    // ------------------------------------------------------------------ buttons
    /** Boss-module button hook (Native950BDungeoneeringFloorBosses.handleButton). */
    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (Native950DgBinds.handleButton(p,a)) return true;
        int face = a.interfaceId(), c = a.componentId();
        if (face == PARTY) {
            if (!mounted(p, PARTY, TAB_HOST)) return true;
            if (c == P_FORM) { p.sendMessage(Native950DgParty.form(p)); refreshParty(p); return true; }
            if (c == P_INVITE) { if (leaderRefusalOutside(p) == null) Native950DgParty.promptInvite(p); else p.sendMessage(leaderRefusalOutside(p)); return true; }
            if (c == P_LEAVE_LEADER || c == P_LEAVE_MEMBER) { leave(p); return true; }
            if (c == P_CHANGE_FLOOR) { openFloors(p); return true; }
            if (c == P_CHANGE_COMPLEXITY) { openComplexity(p); return true; }
            if (c >= P_NAME && c < P_NAME + Native950DgParty.MAX) { member(p, c - P_NAME, a.option()); return true; }
            return true;
        }
        if (face == Native950DgSmuggler.SHOP) return Native950DgSmuggler.handle(p, a);
        View v = existing(p);
        if (face != FLOORS && face != COMPLEXITY && face != INVITE && face != SETTINGS) return false;
        if (v == null || v.modal != face || !mounted(p, face, CENTRAL)) return true;
        if (face == FLOORS) {
            if (c == F_CONFIRM) confirmFloor(p);
            else if (c == F_CLOSE) closeCentral(p);
            else { int floor = floorOfButton(c); if (floor > 0) selectFloor(p, floor); }
        } else if (face == COMPLEXITY) {
            if (c == C_LOW) selectComplexity(p, Native950DungeoneeringRewards.COMPLEXITY_LOW);
            else if (c == C_HIGH) selectComplexity(p, Native950DungeoneeringRewards.COMPLEXITY_HIGH);
            else if (c == C_CONFIRM) confirmComplexity(p);
            else if (c == C_CLOSE) closeCentral(p);
        } else if (face == INVITE) {
            if (c == I_ACCEPT) {
                v.invitedBy = null; closeCentral(p);
                p.sendMessage(Native950DgParty.accept(p));
                refreshMembers(Native950DgParty.members(p));
            } else if (c == I_DECLINE || c == I_CLOSE) closeCentral(p);
        } else {
            for (int d = 0; d < S_DIFFICULTY.length; d++) if (c == S_DIFFICULTY[d]) {
                if (d + 1 > Native950DgParty.members(p).size()) { p.sendMessage("You cannot set the party size difficulty higher than the number of party members."); return true; }
                v.difficulty = d + 1; varp(p, VARP_DIFFICULTY, v.difficulty);
            }
            for (int s = 0; s < S_SIZE.length; s++) if (c == S_SIZE[s]) {
                if (s > 0 && partyComplexity(p) == Native950DungeoneeringRewards.COMPLEXITY_LOW) { p.sendMessage("You can only enter small dungeons in low complexity."); return true; }
                v.size = s; difficultyTexts(p);
            }
            if (c == S_HARD_YES) {
                if (!Native950DgTasks.eliteComplete(p) || partyComplexity(p) != Native950DungeoneeringRewards.COMPLEXITY_HIGH) {
                    p.sendMessage("To enable Hard Mode you need to be on a members' world, complete all of the Elite Daemonheim Tasks and be on high complexity.");
                } else { v.hard = true; send(p, Native950Packets.varc(VARC_HARD, 1)); }
            } else if (c == S_HARD_NO) { v.hard = false; send(p, Native950Packets.varc(VARC_HARD, 0)); }
            else if (c == S_ENTER) enter(p);
            else if (c == S_CLOSE) closeCentral(p);
        }
        return true;
    }
    private static String leaderRefusalOutside(Player p) {
        Native950DgParty party = Native950DgParty.of(p);
        if (party == null) return "You must be in a party to do that.";
        if (Native950DgParty.members(p).get(0) != p) return "Only the party leader can invite players.";
        if (inDungeon(p)) return "You cannot invite players while in a dungeon.";
        return null;
    }

    /** "Leave Party": leaving the party inside a dungeon also leaves the dungeon (Dungeoneering#Ending a dungeon). */
    static void leave(Player p) {
        List<Player> before = Native950DgParty.members(p);
        if (inDungeon(p)) Native950Dungeoneering.travel(p);
        p.sendMessage(Native950DgParty.leave(p));
        refreshParty(p);
        for (Player m : before) if (m != p) refreshParty(m);
    }

    /** Member row options: Inspect (1), Kick (2), Promote (3). */
    static void member(Player p, int index, int option) {
        List<Player> members = Native950DgParty.members(p);
        if (Native950DgParty.of(p) == null || index >= members.size()) return;
        Player m = members.get(index);
        if (option == 1) {
            p.sendMessage(m.getDisplayName() + ": combat level " + m.getSkills().getCombatLevelWithSummoning() + ", Dungeoneering level "
                    + m.getSkills().getLevelForXp(Skills.DUNGEONEERING) + ", total level " + m.getSkills().getTotalLevel() + ".");
            return;
        }
        if (members.get(0) != p) { p.sendMessage("Only the party leader can do that."); return; }
        if (m == p) { p.sendMessage(option == 2 ? "You cannot kick yourself; leave the party instead." : "You are already the party leader."); return; }
        if (option == 2) {
            m.sendMessage("You have been removed from the party.");
            leave(m);
            refreshMembers(Native950DgParty.members(p));
        } else if (option == 3) {
            Native950DgParty.promote(p, m);
            refreshMembers(Native950DgParty.members(m));
        }
    }

    // ------------------------------------------------------------------ acceptance helpers
    static int modal(Player p) { View v = existing(p); return v == null ? 0 : v.modal; }
    static boolean partyOpen(Player p) { return mounted(p, PARTY, TAB_HOST); }
}
