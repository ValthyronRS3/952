package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.List;

/**
 * War's Wares: unlock status listing and campfire upgrades from War (NPC 26773).
 *
 * <p>Campfire upgrades cost 1000 Marks of War plus 1000 logs of the next tier, bought in order.
 * Boss-kill unlocks are auto when total Beasts KC meets the threshold (not consumed).
 */
public final class Native950WarsWares {
    static final int MARKS_CURRENCY = 2426, UPGRADE_MARKS = 1000, UPGRADE_LOGS = 1000;
    /** Log item ids for upgrades oak..eternal (tiers 1..7). Tier 0 is the default regular campfire. */
    static final int[] UPGRADE_LOG_IDS = {1521, 1519, 1517, 1515, 1513, 29556, 58250};
    static final String[] UPGRADE_NAMES = {
            "Oak campfire", "Willow campfire", "Maple campfire", "Yew campfire",
            "Magic campfire", "Elder campfire", "Eternal magic campfire"
    };
    static final int[] UPGRADE_FM = {15, 30, 45, 60, 75, 90, 100};

    private Native950WarsWares() {}

    public static void shop(Player p, NPC war) {
        if (p == null || war == null) return;
        p.getDialogueManager().startDialogue(new Dialogue() {
            @Override
            public void start() {
                sendOptionsDialogue("War's Wares",
                        "View unlock status",
                        "Upgrade campfire",
                        "Life refresh",
                        "Challenge gems",
                        "Never mind");
            }

            @Override
            public void run(int face, int component) {
                int choice = option(face, component);
                end();
                if (choice == 0) status(p);
                else if (choice == 1) upgradeMenu(p);
                else if (choice == 2) lifeRefresh(p);
                else if (choice == 3) p.sendMessage("Challenge gems are not sold in this build yet.");
            }

            @Override
            public void finish() {}
        });
    }

    private static int option(int face, int component) {
        if (face != 1188 || component < 8 || component > 28 || (component - 8) % 5 != 0) return -1;
        return (component - 8) / 5;
    }

    static void status(Player p) {
        int kills = Native950WarsRetreat.totalBossKills(p);
        long marks = Native950CurrencyPouch.balance(p, MARKS_CURRENCY);
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        StringBuilder text = new StringBuilder();
        text.append("Boss kills: ").append(kills).append(". Marks of War: ").append(marks).append(". ");
        text.append("Campfire tier: ").append(s.campfireTier).append("/7. ");
        text.append(line("Hub teleport", Native950WarsRetreat.UNLOCK_TELEPORT, kills));
        text.append(line("East portal", Native950WarsRetreat.UNLOCK_EAST_PORTAL, kills));
        text.append(line("Altar of War", Native950WarsRetreat.UNLOCK_ALTAR, kills));
        text.append(line("Altar cooldown reset", Native950WarsRetreat.UNLOCK_ALTAR_CD, kills));
        text.append(line("War's Grimoire", Native950WarsRetreat.UNLOCK_GRIMOIRE, kills));
        text.append(line("Adrenaline crystal", Native950WarsRetreat.UNLOCK_ADRENALINE, kills));
        text.append(line("Adrenaline potion refresh", Native950WarsRetreat.UNLOCK_ADRENALINE_POTION, kills));
        p.sendMessage(text.toString());
    }

    private static String line(String name, int need, int kills) {
        return name + ": " + (kills >= need ? "unlocked" : "locked (" + need + ")") + ". ";
    }

    static void upgradeMenu(Player p) {
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        if (s.campfireTier >= Native950WarsRetreatState.CAMPFIRE_MAX) {
            p.sendMessage("Your campfire is already fully upgraded.");
            return;
        }
        int next = s.campfireTier;
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) {
            tryBuy(p, next);
            return;
        }
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        final int tier = next;
        choices.add(new Native950ProductionMenu.Choice(
                "Upgrade: " + UPGRADE_NAMES[tier] + " (" + UPGRADE_MARKS + " Marks + " + UPGRADE_LOGS + " logs)",
                () -> tryBuy(p, tier)));
        menu.openChoices("War's Wares", choices);
    }

    static boolean tryBuy(Player p, int upgradeIndex) {
        if (p == null || upgradeIndex < 0 || upgradeIndex >= UPGRADE_LOG_IDS.length) return false;
        Native950WarsRetreatState s = Native950WarsRetreatState.of(p);
        if (s.campfireTier != upgradeIndex) {
            p.sendMessage(s.campfireTier > upgradeIndex
                    ? "You already own that campfire upgrade."
                    : "You must buy the previous campfire upgrades first.");
            return false;
        }
        int fm = p.getSkills().getLevelForXp(Skills.FIREMAKING);
        if (fm < UPGRADE_FM[upgradeIndex]) {
            p.sendMessage("You need Firemaking level " + UPGRADE_FM[upgradeIndex] + " for that upgrade.");
            return false;
        }
        int logId = UPGRADE_LOG_IDS[upgradeIndex];
        if (countLogs(p, logId) < UPGRADE_LOGS) {
            p.sendMessage("You need " + UPGRADE_LOGS + " logs for the " + UPGRADE_NAMES[upgradeIndex] + ".");
            return false;
        }
        if (Native950CurrencyPouch.balance(p, MARKS_CURRENCY) < UPGRADE_MARKS) {
            p.sendMessage("You need " + UPGRADE_MARKS + " Marks of War to buy this upgrade.");
            return false;
        }
        if (!Native950CurrencyPouch.debit(p, MARKS_CURRENCY, UPGRADE_MARKS)) {
            p.sendMessage("You need " + UPGRADE_MARKS + " Marks of War to buy this upgrade.");
            return false;
        }
        if (!removeLogs(p, logId, UPGRADE_LOGS)) {
            Native950CurrencyPouch.credit(p, MARKS_CURRENCY, UPGRADE_MARKS);
            p.sendMessage("You need " + UPGRADE_LOGS + " logs to buy this upgrade.");
            return false;
        }
        s.campfireTier = upgradeIndex + 1;
        s.commit(p);
        Native950WarsRetreat.publish(p);
        p.sendMessage("You upgrade the campfire to the " + UPGRADE_NAMES[upgradeIndex] + ".");
        return true;
    }

    static int countLogs(Player p, int logId) {
        int n = p.getInventory().getItems().getNumberOf(logId);
        int noted = notedForm(logId);
        if (noted > 0 && noted != logId) n += p.getInventory().getItems().getNumberOf(noted);
        return n;
    }

    static boolean removeLogs(Player p, int logId, int amount) {
        int left = amount;
        int noted = notedForm(logId);
        int haveNoted = noted > 0 && noted != logId ? p.getInventory().getItems().getNumberOf(noted) : 0;
        int takeNoted = Math.min(left, haveNoted);
        if (takeNoted > 0) {
            if (!Native950Skilling.exchange(p, new Item[]{new Item(noted, takeNoted)}, new Item[0])) return false;
            left -= takeNoted;
        }
        if (left <= 0) return true;
        return Native950Skilling.exchange(p, new Item[]{new Item(logId, left)}, new Item[0]);
    }

    static int notedForm(int logId) {
        ItemDefinitions def = ItemDefinitions.getItemDefinitions(logId);
        if (def == null) return -1;
        int cert = def.getCertId();
        return cert > 0 ? cert : -1;
    }

    static void lifeRefresh(Player p) {
        if (p == null) return;
        int max = p.getMaxHitpoints();
        if (p.getHitpoints() >= max) {
            p.sendMessage("You already have full life points.");
            return;
        }
        p.setHitpoints(max);
        p.sendMessage("Your life points are restored.");
    }
}
