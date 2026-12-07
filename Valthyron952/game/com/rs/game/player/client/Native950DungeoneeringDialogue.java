package com.rs.game.player.client;

import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.List;

/**
 * Floor, complexity and size selection through the verified native choice dialogue. Five rows per
 * screen is the bound surface, so the sixty floors are paged four at a time, highest first, and the
 * complexity and size screens keep fixed row positions.
 */
public final class Native950DungeoneeringDialogue extends Dialogue {
    private static final int STAGE_MAIN = 0, STAGE_FLOOR = 1, STAGE_COMPLEXITY = 2, STAGE_SIZE = 3,
            STAGE_TOKENS = 4, STAGE_CLOSED = 5, STAGE_PARTY = 6;
    static final int FLOORS_PER_PAGE = 4;
    private int stage = STAGE_CLOSED, page, chosenFloor, chosenComplexity;

    @Override public void start() {
        if (!Native950Dungeoneering.usable(player)) { end(); return; }
        sendMain();
    }
    private void sendMain() {
        stage = STAGE_MAIN;
        sendOptionsDialogue("Dungeoneering", "Start a dungeon.", "Party and progress.",
                "Leave my current dungeon.", "Bound items and journals.", "Exchange tokens for experience.");
    }
    /** Floors the player may enter right now, highest first. */
    private List<Integer> selectable() {
        int level = player.getSkills().getLevelForXp(Skills.DUNGEONEERING);
        int highest = Native950Dungeoneering.progress(player).selectableFloors(level);
        List<Integer> floors = new ArrayList<>();
        for (int floor = highest; floor >= 1; floor--) floors.add(floor);
        return floors;
    }
    private void sendFloors() {
        stage = STAGE_FLOOR;
        List<Integer> floors = selectable();
        if (page * FLOORS_PER_PAGE >= floors.size()) page = 0;
        String[] rows = new String[5];
        int shown = 0;
        for (int i = 0; i < FLOORS_PER_PAGE; i++) {
            int index = page * FLOORS_PER_PAGE + i;
            if (index >= floors.size()) { rows[i] = "-"; continue; }
            Native950DungeoneeringData.Floor row = Native950DungeoneeringData.floor(floors.get(index));
            rows[i] = "Floor " + row.floor + " (" + row.theme + ", level " + row.levelRequired + ").";
            shown++;
        }
        rows[4] = (page + 1) * FLOORS_PER_PAGE < floors.size() ? "More floors." : "Never mind.";
        if (shown == 0) { end(); player.sendMessage("No Daemonheim floor is available to you yet."); return; }
        sendOptionsDialogue("Choose a floor", rows[0], rows[1], rows[2], rows[3], rows[4]);
    }
    private void sendComplexity() {
        stage = STAGE_COMPLEXITY;
        sendOptionsDialogue("Choose a complexity", "High complexity - no experience penalty.",
                "Low complexity - combat only, -75% experience.", "Back.", "-", "-");
    }
    private void sendSize() {
        stage = STAGE_SIZE;
        // Medium and large are high-complexity only (Dungeoneering#Dungeon size); the row count stays five.
        boolean high = chosenComplexity == Native950DungeoneeringRewards.COMPLEXITY_HIGH;
        if (Native950Dungeoneering.chambers()) {
            sendOptionsDialogue("Choose a size", "Small - 3 guardians, +75% bonus.",
                    high ? "Medium - 6 guardians, +400% bonus." : "Medium - needs high complexity.",
                    high ? "Large - 9 guardians, +800% bonus." : "Large - needs high complexity.", "Back.", "-");
            return;
        }
        // Dungeoneering#Dungeon size: grid, room count and size modifier.
        sendOptionsDialogue("Choose a size", "Small - 4x4 grid, 10-16 rooms, +0%.",
                high ? "Medium - 4x8 grid, 23-32 rooms, +250%." : "Medium - needs high complexity.",
                high ? "Large - 8x8 grid, 50-64 rooms, +500%." : "Large - needs high complexity.", "Back.", "-");
    }
    private void sendTokens() {
        stage = STAGE_TOKENS;
        sendOptionsDialogue("Exchange tokens", "Exchange 100 tokens.", "Exchange 1,000 tokens.",
                "Exchange 10,000 tokens.", "Exchange every token.", "Never mind.");
    }
    private int row(int componentId) {
        switch (componentId) {
            case OPTION_1: return 0; case OPTION_2: return 1; case OPTION_3: return 2;
            case OPTION_4: return 3; case OPTION_5: return 4; default: return -1;
        }
    }
    @Override public void run(int interfaceId, int componentId) {
        if (!Native950Dungeoneering.usable(player)) { end(); return; }
        int row = row(componentId);
        if (row < 0) { end(); return; }
        switch (stage) {
            case STAGE_MAIN: main(row); return;
            case STAGE_FLOOR: floor(row); return;
            case STAGE_COMPLEXITY: complexity(row); return;
            case STAGE_SIZE: size(row); return;
            case STAGE_TOKENS: tokens(row); return;
            case STAGE_PARTY: party(row); return;
            default: end();
        }
    }
    private void main(int row) {
        if (row == 0) {
            if (!Native950Dungeoneering.lobby(player)) { end(); Native950Dungeoneering.travel(player); return; }
            if (Native950Dungeoneering.interrupted(player)) { end(); player.sendMessage("Finish or leave your current dungeon first."); return; }
            page = 0; sendFloors();
        } else if (row == 1) sendParty();
        else if (row == 2) { end(); Native950Dungeoneering.exit(player, false); }
        else if (row == 3) { end(); bindings(); }
        else if (row == 4) sendTokens();
        else end();
    }
    private void bindings() {
        final com.rs.game.player.Player owner=player;
        final com.rs.game.WorldTile at=new com.rs.game.WorldTile(player);
        owner.getDialogueManager().startDialogue(new Dialogue(){
            public void start(){sendOptionsDialogue("Dungeoneering equipment and journals","Manage four bound loadouts","Read recorded journals","Back");}
            public void run(int face,int button){if(face!=1188)return;end();if(owner.isDead()||!owner.withinDistance(at,3))return;
                if(button==OPTION_1)Native950DgBinds.open(owner);
                else if(button==OPTION_2)Native950DgJournals.open(owner);
                else if(button==OPTION_3)owner.getDialogueManager().startDialogue(new Native950DungeoneeringDialogue());}
            public void finish(){}
        });
    }
    private void floor(int row) {
        List<Integer> floors = selectable();
        if (row == FLOORS_PER_PAGE) {
            if ((page + 1) * FLOORS_PER_PAGE < floors.size()) { page++; sendFloors(); } else end();
            return;
        }
        int index = page * FLOORS_PER_PAGE + row;
        if (index < 0 || index >= floors.size()) { end(); return; }
        chosenFloor = floors.get(index);
        sendComplexity();
    }
    private void complexity(int row) {
        if (row == 0) {
            if (!Native950Dungeoneering.progress(player).highComplexityUnlocked()) {
                end(); player.sendMessage("Complete one dungeon at low complexity before choosing high complexity."); return;
            }
            chosenComplexity = Native950DungeoneeringRewards.COMPLEXITY_HIGH; sendSize();
        } else if (row == 1) { chosenComplexity = Native950DungeoneeringRewards.COMPLEXITY_LOW; sendSize(); }
        else if (row == 2) { page = 0; sendFloors(); }
        else end();
    }
    private void size(int row) {
        if (row == 3) { sendComplexity(); return; }
        if (row < 0 || row > 2) { end(); return; }
        String result = Native950Dungeoneering.start(player, chosenFloor, chosenComplexity, row);
        end();
        player.sendMessage(result);
    }
    private void tokens(int row) {
        int[] amounts = {100, 1000, 10000};
        int request;
        if (row >= 0 && row < amounts.length) request = amounts[row];
        else if (row == 3) request = Native950Dungeoneering.tokens(player);
        else { end(); return; }
        String result = Native950Dungeoneering.exchangeTokens(player, request);
        end();
        player.sendMessage(result);
    }
    /** Dungeoneering#Making a party: form, invite (by name), accept, leave. */
    private void sendParty() {
        stage = STAGE_PARTY;
        boolean inParty = Native950DgParty.of(player) != null;
        sendOptionsDialogue(Native950DgParty.describe(player), "Show my progress and tokens.", "Invite a player to my party.",
                Native950DgParty.invited(player) ? "Accept my party invitation." : "-",
                inParty ? "Leave my party." : "-", "Back.");
    }
    private void party(int row) {
        if (row == 0) { stage = STAGE_CLOSED; sendDialogue(Native950Dungeoneering.status(player)); }
        else if (row == 1) {
            end();
            if (Native950DgParty.of(player) == null) player.sendMessage(Native950DgParty.form(player));
            if (!Native950DgParty.leader(player)) { player.sendMessage("Only the party leader can invite players."); return; }
            Native950DgParty.promptInvite(player);
        }
        else if (row == 2 && Native950DgParty.invited(player)) { end(); player.sendMessage(Native950DgParty.accept(player)); }
        else if (row == 3 && Native950DgParty.of(player) != null) { end(); player.sendMessage(Native950DgParty.leave(player)); }
        else if (row == 4) sendMain();
        else end();
    }
    @Override public void finish() { stage = STAGE_CLOSED; }
}
