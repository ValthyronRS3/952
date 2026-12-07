package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * SKILLS11 slayer: the [[Slayer Rewards]] Buy and Learn tabs and the Full Slayer Helmet upgrades on the verified
 * chatbox surfaces (the retail rewards interface is not bound on this revision - see the report). Paged option lists,
 * four entries per page; every spend is confirmed on its own page before any points move.
 */
public final class Native950SlayerRewardsDialogue extends Dialogue {
    private static final int MAIN = 0, LIST = 1, CONFIRM = 2;
    private final NPC master;
    private int page, listPage;
    private boolean options;
    private String listTitle;
    private final List<String> labels = new ArrayList<>();
    private final List<Runnable> picks = new ArrayList<>();
    private Supplier<String> pending;

    public Native950SlayerRewardsDialogue(NPC master) { this.master = master; }

    @Override public void start() {
        if (!Native950Slayer.nearMaster(player, master)) { end(); return; }
        sendMain();
    }
    private int points() { return player.getNative950Slayer().points(); }
    private void sendMain() {
        page = MAIN; options = true;
        int tier = Native950SlayerRewards.nextTier(player);
        sendOptionsDialogue("Slayer points: " + points(), "Buy items.", "Learn abilities.",
                tier > 0 ? "Upgrade my Slayer helmet (" + Native950SlayerRewards.upgradeCost(player, tier) + " points)."
                        : "Upgrade my Slayer helmet.",
                "Switch off an assignment unlock (free).", "Nothing, thanks.");
    }
    private void main(int componentId) {
        if (componentId == OPTION_1) buyList();
        else if (componentId == OPTION_2) learnList();
        else if (componentId == OPTION_3) {
            int tier = Native950SlayerRewards.nextTier(player);
            if (tier <= 0) { sendDialogue(Native950SlayerRewards.upgradeHelmet(player, master)); return; }
            confirm("Upgrade your worn helmet (tier " + tier + ") for " + Native950SlayerRewards.upgradeCost(player, tier) + " points?",
                    () -> Native950SlayerRewards.upgradeHelmet(player, master));
        } else if (componentId == OPTION_4) toggleList();
        else end();
    }
    private void buyList() {
        labels.clear(); picks.clear();
        int bundle = Native950SlayerRewards.bundle(player.getSkills().getLevelForXp(com.rs.game.player.Skills.SLAYER));
        for (Native950SlayerRewards.Buy b : Native950SlayerRewards.Buy.values()) {
            String amount = b.ordinal() <= Native950SlayerRewards.Buy.DART_RUNES.ordinal() ? bundle + " " : "";
            labels.add(amount + b.label + " (" + b.cost + " points).");
            picks.add(() -> confirm("Buy " + amount + b.label + " for " + b.cost + " points?",
                    () -> Native950SlayerRewards.buy(player, master, b)));
        }
        listTitle = "Buy - Slayer points: " + points(); listPage = 0; sendList();
    }
    private void learnList() {
        labels.clear(); picks.clear();
        for (Native950SlayerRewards.Learn l : Native950SlayerRewards.Learn.values()) {
            if (l.cost <= 0) continue;
            boolean known = Native950SlayerRewards.learned(player, l);
            labels.add(Character.toUpperCase(l.label.charAt(0)) + l.label.substring(1) + (known ? " (unlocked)." : " (" + l.cost + " points)."));
            picks.add(() -> {
                if (Native950SlayerRewards.learned(player, l)) { sendDialogue("You have already unlocked the " + l.label + "."); return; }
                confirm("Unlock the " + l.label + " for " + l.cost + " points?", () -> Native950SlayerRewards.learn(player, master, l));
            });
        }
        listTitle = "Learn - Slayer points: " + points(); listPage = 0; sendList();
    }
    private void toggleList() {
        labels.clear(); picks.clear();
        for (Native950SlayerRewards.Learn l : Native950SlayerRewards.Learn.values()) {
            if (!l.toggle() || !Native950SlayerRewards.learned(player, l)) continue;
            labels.add("Stop " + l.label + "s.");
            picks.add(() -> sendDialogue(Native950SlayerRewards.toggleOff(player, master, l)));
        }
        if (labels.isEmpty()) { sendDialogue("You have no assignment unlocks switched on."); return; }
        listTitle = "Switching back on costs the full price again"; listPage = 0; sendList();
    }
    private void sendList() {
        int pages = (labels.size() + 3) / 4;
        if (listPage >= pages) listPage = 0;
        int first = listPage * 4, last = Math.min(labels.size(), first + 4);
        String[] shown = new String[last - first + 1];
        for (int i = first; i < last; i++) shown[i - first] = labels.get(i);
        shown[shown.length - 1] = pages > 1 ? "More..." : "Nothing, thanks.";
        page = LIST; options = true;
        sendOptionsDialogue(listTitle, shown);
    }
    private void list(int componentId) {
        int index = componentId == OPTION_1 ? 0 : componentId == OPTION_2 ? 1 : componentId == OPTION_3 ? 2
                : componentId == OPTION_4 ? 3 : componentId == OPTION_5 ? 4 : -1;
        int first = listPage * 4, count = Math.min(labels.size(), first + 4) - first;
        if (index < 0 || index > count) { end(); return; }
        if (index == count) {
            if ((labels.size() + 3) / 4 > 1) { listPage++; sendList(); } else end();
            return;
        }
        picks.get(first + index).run();
    }
    private void confirm(String question, Supplier<String> action) {
        pending = action; page = CONFIRM; options = true;
        sendOptionsDialogue(question, "Yes.", "No, keep my points.");
    }
    @Override public void run(int interfaceId, int componentId) {
        if (!Native950Slayer.nearMaster(player, master)) { end(); return; }
        if (!options) { end(); return; }
        options = false;
        if (page == MAIN) { main(componentId); return; }
        if (page == LIST) { list(componentId); return; }
        if (page == CONFIRM) {
            Supplier<String> action = pending; pending = null;
            // Nothing is spent unless the confirming option was picked.
            if (componentId != OPTION_1 || action == null) { end(); return; }
            sendDialogue(action.get());
            return;
        }
        end();
    }
    @Override public void finish() { options = false; pending = null; }
}
