package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;

/**
 * Master conversation on the already verified chatbox surfaces (1186 message, 1188 options).
 *
 * <p>The retail Slayer Rewards interface is not bound in this revision, so the shop's task
 * management (cancel, block, prefer, extend and the Slayer XP purchase) is presented as paged
 * option dialogues instead. Every spend is confirmed on its own page before any points move.
 */
public final class Native950SlayerDialogue extends Dialogue {
    private static final int ROOT = 0, REWARDS = 1, CONFIRM_CANCEL = 2, CONFIRM_XP = 3,
            CONFIRM_BLOCK = 4, CONFIRM_PREFER = 5, CONFIRM_EXTEND = 6, CONFIRM_REPLACE = 7,
    // Merge round 2: the chatbox carries at most five options, and the four task-management entries plus
    // the two purchases (Slayer XP and Fletching's broad ammunition) are six, so the purchases sit on
    // their own page behind "More rewards.".
            REWARDS_PURCHASES = 8, CONFIRM_BROAD = 9, OFFER = 10,
    // QUICKWINS: Learn-tab tool belt attachments (bonecrusher/herbicide/seedicide) and the free list removals.
            BELT = 11, CONFIRM_BELT = 12, LISTS = 13, LIST_PAGE = 14,
    // SKILLS11P2 slayer: Slayer master cape task choice, Kuradal's Slayer cape sale.
            CAPE_CHOICE = 15, CAPE_SALE = 16;
    private java.util.List<Native950SlayerAssets.Assignment> capeRows = java.util.Collections.emptyList();
    private int capePage;
    private Native950DropCleaners.Kind beltKind;
    private boolean listBlocked;
    private int listPage;
    private int[] listIds = new int[0];
    private final NPC master;
    private final boolean quickAssignment;
    private boolean options;
    private int page;
    private Native950SlayerAssets.Assignment offeredFirst, offeredSecond;
    private boolean relicOffer;
    public Native950SlayerDialogue(NPC master, boolean quickAssignment) {
        this.master = master; this.quickAssignment = quickAssignment;
    }
    @Override public void start() {
        if (!Native950Slayer.nearMaster(player, master)) { end(); return; }
        if (quickAssignment) { if (!capeChoice() && !maskForce() && !ticketOffer()) sendDialogue(Native950Slayer.assign(player, master)); return; }
        options = true;
        page = ROOT;
        sendRoot();
    }
    private void sendRoot() {
        Native950SlayerAssets.Master identity = Native950Slayer.master(master.getId());
        if (identity != null && identity.novice())
            sendOptionsDialogue("Slayer master", "I need an assignment.", "How is my task progressing?",
                    "Rewards and task management.", "Give me an easier assignment.", "Nothing, thanks.");
        else if (Native950SlayerCape.seller(master)) // SKILLS11P2 slayer: [[Slayer cape]] "from Kuradal"
            sendOptionsDialogue("Slayer master", "I need an assignment.", "How is my task progressing?",
                "Rewards and task management.", "Can I buy a Slayer cape?", "Nothing, thanks.");
        else sendOptionsDialogue("Slayer master", "I need an assignment.", "How is my task progressing?",
                "Rewards and task management.", "Nothing, thanks.");
    }
    /** SKILLS11P2 slayer: {{Skill cape perks|Slayer master}} - 20% chance to choose the new task (alphabetical list). */
    private boolean capeChoice() {
        if (!Native950SlayerCape.choiceRolled(player)) return false;
        capeRows = Native950SlayerCape.choices(player, master);
        if (capeRows.size() < 2) { capeRows = java.util.Collections.emptyList(); return false; }
        capePage = 0;
        sendCapeChoice();
        return true;
    }
    /** SKILLS11P2 slayer: a worn Slayer mask/helm forces its creature (after the master cape's chance). */
    private boolean maskForce() {
        if (player.getNative950Slayer().hasTask()) return false;
        boolean[] forced = {false};
        String msg = Native950SlayerMasks.force(player, master, forced);
        if (msg == null) return false;
        sendDialogue(msg);
        return true;
    }
    private void sendCapeChoice() {
        int pages = (capeRows.size() + 3) / 4;
        if (capePage >= pages) capePage = 0;
        int first = capePage * 4, last = Math.min(capeRows.size(), first + 4);
        String[] labels = new String[last - first + 1];
        for (int i = first; i < last; i++) {
            Native950SlayerAssets.Assignment a = capeRows.get(i);
            labels[i - first] = Native950Slayer.categoryLabel(a.categoryId) + " (" + a.minAmount + "-" + a.maxAmount + ").";
        }
        labels[labels.length - 1] = pages > 1 ? "More..." : "Any task.";
        page = CAPE_CHOICE; options = true;
        sendOptionsDialogue("Your cape lets you choose a task", labels);
    }
    private void capePick(int componentId) {
        int index = componentId == OPTION_1 ? 0 : componentId == OPTION_2 ? 1 : componentId == OPTION_3 ? 2
                : componentId == OPTION_4 ? 3 : componentId == OPTION_5 ? 4 : -1;
        int first = capePage * 4, count = Math.min(capeRows.size(), first + 4) - first;
        if (index == count && (capeRows.size() + 3) / 4 > 1) { capePage++; sendCapeChoice(); return; }
        Native950SlayerAssets.Assignment chosen = index >= 0 && index < count ? capeRows.get(first + index) : null;
        capeRows = java.util.Collections.emptyList();
        sendDialogue(chosen != null ? Native950Slayer.assign(player, chosen) : Native950Slayer.assign(player, master));
    }
    private void sendRewards() {
        Native950Slayer.State state = player.getNative950Slayer();
        page = REWARDS; options = true;
        sendOptionsDialogue("Slayer points: " + state.points(),
                "Cancel current task (" + Native950Slayer.CANCEL_COST + " points).",
                "Block current task (" + Native950Slayer.BLOCK_COST + " points).",
                "Prefer current task (" + Native950Slayer.PREFER_COST + " points).",
                "Extend current task (" + Native950Slayer.EXTEND_COST + " points).",
                "More rewards.");
    }
    private void sendPurchases() {
        page = REWARDS_PURCHASES; options = true;
        sendOptionsDialogue("Slayer points: " + player.getNative950Slayer().points(),
                "Buy Slayer XP (" + Native950Slayer.XP_COST + " points).",
                "Learn broad ammunition fletching (" + Native950FletchingGates.BROAD_COST + " points).",
                "Learn tool belt attachments (" + Native950DropCleaners.LEARN_COST + " points each).",
                "Manage blocked and preferred assignments.",
                "Buy, Learn and helmet upgrades."); // SKILLS11 slayer: Native950SlayerRewardsDialogue
    }
    private void sendBelt() {
        page = BELT; options = true;
        Native950DropCleaners.Kind[] kinds = Native950DropCleaners.Kind.values();
        String[] labels = new String[kinds.length + 1];
        for (int i = 0; i < kinds.length; i++)
            labels[i] = kinds[i].name + (Native950DropCleaners.learned(player, kinds[i]) ? " (learned)." : " (" + Native950DropCleaners.LEARN_COST + " points).");
        labels[kinds.length] = "Nothing, thanks.";
        sendOptionsDialogue("Slayer points: " + player.getNative950Slayer().points(), labels);
    }
    private void belt(int componentId) {
        int index = componentId == OPTION_1 ? 0 : componentId == OPTION_2 ? 1 : componentId == OPTION_3 ? 2 : -1;
        if (index < 0) { end(); return; }
        beltKind = Native950DropCleaners.Kind.values()[index];
        if (Native950DropCleaners.learned(player, beltKind)) {
            sendDialogue("You already know how to attach the " + beltKind.name.toLowerCase() + " to your tool belt.");
            return;
        }
        confirm(CONFIRM_BELT, "Learn to attach the " + beltKind.name.toLowerCase() + " to your tool belt for "
                + Native950DropCleaners.LEARN_COST + " points?", "Yes, teach me.");
    }
    private void sendLists() {
        page = LISTS; options = true;
        Native950Slayer.State state = player.getNative950Slayer();
        sendOptionsDialogue("Blocked " + state.blockedIds().length + ", preferred " + state.preferredIds().length
                        + " (" + Native950Slayer.listSlots(player) + " slots)",
                "Allow a blocked assignment again.", "Remove a preferred assignment.", "Nothing, thanks.");
    }
    private void sendListPage() {
        Native950Slayer.State state = player.getNative950Slayer();
        listIds = listBlocked ? state.blockedIds() : state.preferredIds();
        if (listIds.length == 0) { sendDialogue(listBlocked ? "You have no blocked assignments." : "You have no preferred assignments."); return; }
        int pages = (listIds.length + 3) / 4;
        if (listPage >= pages) listPage = 0;
        int first = listPage * 4, last = Math.min(listIds.length, first + 4);
        String[] labels = new String[last - first + 1];
        for (int i = first; i < last; i++) labels[i - first] = Native950Slayer.categoryLabel(listIds[i]) + ".";
        labels[labels.length - 1] = pages > 1 ? "More..." : "Nothing, thanks.";
        page = LIST_PAGE; options = true;
        sendOptionsDialogue(listBlocked ? "Allow which assignment? (free)" : "Stop preferring which? (free)", labels);
    }
    private void listPick(int componentId) {
        int index = componentId == OPTION_1 ? 0 : componentId == OPTION_2 ? 1 : componentId == OPTION_3 ? 2
                : componentId == OPTION_4 ? 3 : componentId == OPTION_5 ? 4 : -1;
        int first = listPage * 4, count = Math.min(listIds.length, first + 4) - first;
        if (index < 0 || index > count) { end(); return; }
        if (index == count) {
            if ((listIds.length + 3) / 4 > 1) { listPage++; sendListPage(); } else end();
            return;
        }
        int id = listIds[first + index];
        sendDialogue(listBlocked ? Native950Slayer.unblock(player, master, id) : Native950Slayer.unprefer(player, master, id));
    }
    private void confirm(int target, String question, String yes) {
        page = target; options = true;
        sendOptionsDialogue(question, yes, "No, keep my points.");
    }
    /** A Slayer VIP ticket in the backpack or currency pouch buys a second task option. Assassin's Insight offers both for free. */
    private boolean ticketOffer() {
        final int ticket = 31187;
        relicOffer = Native950LeagueRelics.assassinsInsight(player);
        if (!relicOffer && Native950CurrencyPouch.available(player,ticket) < 1) return false;
        Native950SlayerAssets.Assignment[] offers = Native950Slayer.ticketOffers(player, master);
        if (offers == null) return false;
        offeredFirst = offers[0]; offeredSecond = offers[1];
        page = OFFER; options = true;
        sendOptionsDialogue("Choose a task",
                Native950Slayer.categoryLabel(offeredFirst.categoryId) + " (" + offeredFirst.minAmount
                        + "-" + offeredFirst.maxAmount + ").",
                Native950Slayer.categoryLabel(offeredSecond.categoryId) + " (" + offeredSecond.minAmount
                        + "-" + offeredSecond.maxAmount + (relicOffer ? ")." : "; uses 1 Slayer VIP ticket)."));
        return true;
    }
    private void offer(int componentId) {
        final int ticket = 31187;
        if (componentId == OPTION_2) {
            if (relicOffer) {
                if (offeredSecond == null) { sendDialogue("That assignment is no longer available."); return; }
                sendDialogue(Native950Slayer.assign(player, offeredSecond));
                return;
            }
            if (offeredSecond == null || !Native950CurrencyPouchCosts.exchange(player,
                    new com.rs.game.item.Item[]{new com.rs.game.item.Item(ticket,1)},new com.rs.game.item.Item[0],
                    () -> Native950Slayer.nearMaster(player,master)&&!player.getNative950Slayer().hasTask(),0,null)) {
                sendDialogue("Your VIP ticket or assignment is no longer available."); return;
            }
            sendDialogue(Native950Slayer.assign(player, offeredSecond));
            return;
        }
        // Choosing the first option (or closing the box) takes the default task and spends nothing.
        sendDialogue(Native950Slayer.assign(player, offeredFirst));
    }
    @Override public void run(int interfaceId, int componentId) {
        if (!Native950Slayer.nearMaster(player, master)) { end(); return; }
        if (!options && Native950LeagueRelics.chooseSlayerAmount(player)) return;
        if (!options && Native950ArchaeologySlayerIntrospection.start(player)) return; // BIG8P2 archaeology: Slayer Introspection amount choice
        if (!options) { end(); return; }
        options = false;
        if (page == OFFER) { offer(componentId); return; }
        if (page == CAPE_CHOICE) { capePick(componentId); return; } // SKILLS11P2 slayer
        if (page == CAPE_SALE) { // SKILLS11P2 slayer
            if (componentId == OPTION_1) sendDialogue(Native950SlayerCape.buyCape(player));
            else if (componentId == OPTION_2) sendDialogue(Native950SlayerCape.buyMasterCape(player));
            else end();
            return;
        }
        if (page == ROOT) { root(componentId); return; }
        if (page == REWARDS) { rewards(componentId); return; }
        if (page == REWARDS_PURCHASES) { purchases(componentId); return; }
        if (page == BELT) { belt(componentId); return; }
        if (page == LISTS) {
            if (componentId == OPTION_1 || componentId == OPTION_2) { listBlocked = componentId == OPTION_1; listPage = 0; sendListPage(); }
            else end();
            return;
        }
        if (page == LIST_PAGE) { listPick(componentId); return; }
        // Nothing is spent until the player picks the confirming option: the action must never be
        // evaluated on the decline path.
        if (componentId != OPTION_1) { end(); return; }
        switch (page) {
            case CONFIRM_CANCEL: sendDialogue(Native950Slayer.cancelTask(player, master)); return;
            case CONFIRM_XP: sendDialogue(Native950Slayer.buyExperience(player, master)); return;
            case CONFIRM_BLOCK: sendDialogue(Native950Slayer.blockTask(player, master)); return;
            case CONFIRM_PREFER: sendDialogue(Native950Slayer.preferTask(player, master)); return;
            case CONFIRM_EXTEND: sendDialogue(Native950Slayer.extendTask(player, master)); return;
            case CONFIRM_REPLACE: sendDialogue(Native950Slayer.replaceTask(player, master)); return;
            case CONFIRM_BROAD: sendDialogue(Native950FletchingGates.buyBroadAmmunition(player, master)); return;
            case CONFIRM_BELT: sendDialogue(beltKind == null ? "Nothing was learned." : Native950DropCleaners.learn(player, beltKind)); return;
            default: end();
        }
    }
    private void rewards(int componentId) {
        Native950Slayer.State state = player.getNative950Slayer();
        if (componentId == OPTION_1)
            confirm(CONFIRM_CANCEL, "Cancel current task for " + Native950Slayer.CANCEL_COST + " points?",
                    "Yes, preserve my streak and cancel.");
        else if (componentId == OPTION_2)
            confirm(CONFIRM_BLOCK, "Block " + Native950Slayer.categoryLabel(state.categoryId()) + " for "
                    + Native950Slayer.BLOCK_COST + " points?", "Yes, never assign them again.");
        else if (componentId == OPTION_3)
            confirm(CONFIRM_PREFER, "Prefer " + Native950Slayer.categoryLabel(state.categoryId()) + " for "
                    + Native950Slayer.PREFER_COST + " points?", "Yes, assign them more often.");
        else if (componentId == OPTION_4)
            confirm(CONFIRM_EXTEND, "Extend this task by 20% for " + Native950Slayer.EXTEND_COST + " points?",
                    "Yes, extend the assignment.");
        else if (componentId == OPTION_5) sendPurchases();
        else end();
    }
    private void purchases(int componentId) {
        if (componentId == OPTION_1)
            confirm(CONFIRM_XP, "Buy " + Native950Slayer.purchasedExperience(player.getSkills()
                    .getLevelForXp(com.rs.game.player.Skills.SLAYER)) + " base Slayer XP for "
                    + Native950Slayer.XP_COST + " points?", "Yes, buy the experience.");
        else if (componentId == OPTION_2)
            confirm(CONFIRM_BROAD, "Learn broad ammunition fletching for "
                    + Native950FletchingGates.BROAD_COST + " points?", "Yes, teach me.");
        else if (componentId == OPTION_3) sendBelt();
        else if (componentId == OPTION_4) sendLists();
        else if (componentId == OPTION_5) player.getDialogueManager().startDialogue(new Native950SlayerRewardsDialogue(master)); // SKILLS11 slayer
        else end();
    }
    private void root(int componentId) {
        Native950Slayer.State state = player.getNative950Slayer();
        if (componentId == OPTION_1) { if (!capeChoice() && !maskForce() && !ticketOffer()) sendDialogue(Native950Slayer.assign(player, master)); }
        else if (componentId == OPTION_2) sendDialogue(state.description()
                + " Completed tasks: " + state.completed()
                + ". Task streak: " + state.streak()
                + ". Slayer points: " + state.points() + ".");
        else if (componentId == OPTION_3) sendRewards();
        else if (componentId == OPTION_4 && novice())
            confirm(CONFIRM_REPLACE, "Replace your assignment for free?", "Yes, and reset my task streak.");
        else if (componentId == OPTION_4 && Native950SlayerCape.seller(master)) { // SKILLS11P2 slayer
            page = CAPE_SALE; options = true;
            sendOptionsDialogue("Slayer cape", "Buy a Slayer cape and hood (" + String.format("%,d", Native950SlayerCape.price(player)) + " coins).",
                    "Buy a Slayer master cape (120,000 coins).", "Nothing, thanks.");
        }
        else end();
    }
    private boolean novice() {
        Native950SlayerAssets.Master identity = Native950Slayer.master(master.getId());
        return identity != null && identity.novice();
    }
    @Override public void finish() {
        // Closing the VIP offer without choosing takes the default task and spends nothing (wiki).
        if (page == OFFER && offeredFirst != null && !player.getNative950Slayer().hasTask())
            Native950Slayer.assign(player, offeredFirst);
        offeredFirst = offeredSecond = null;
        // SKILLS11P2 slayer: closing the cape choice takes an ordinary random task (APPROX, wiki silent).
        if (page == CAPE_CHOICE && !capeRows.isEmpty() && !player.getNative950Slayer().hasTask()) Native950Slayer.assign(player, master);
        capeRows = java.util.Collections.emptyList();
        options = false;
    }
}
