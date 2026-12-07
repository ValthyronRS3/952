package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Boni's Ports Reward Shop on Waiko (RS3 wiki "Ports Reward Shop", "Boni (rewards)", fetched 28 Sep 2026): the "Ports"
 * option of Boni (22987), which the Arc pass left to the ports feature. Currency is the Arc's own chimes and taijitu
 * ({@link Native950ArcChimes}).
 *
 * <ul>
 *   <li>Scrolls (unique): seasinger/tetsu/Death Lotus gloves and boots 2,500 chimes + 3 taijitu each (90 in the
 *       making skill), memory-crushing and energy-gathering scrimshaw scrolls 5,000 chimes + 5 taijitu (80
 *       Divination); all need an upgraded (refitted) ports workshop. They unlock the matching workshop recipes
 *       ({@link Native950PortWorkshop}, production codes 149..156).</li>
 *   <li>Port resources for chimes: bamboo 10, gunpowder 12, slate 15, cherrywood 17, jade 20, steel 20, azure 22,
 *       terracotta 25 each - each once its region has been discovered by the port's ships.</li>
 *   <li>Trade goods for chimes and taijitu (once the Hook is discovered): spices 350 + 1, plate/lacquer/chi 1,000 + 2,
 *       pearls/koi scales 1,000 + 3, ancient bones 1,500 + 5 each.</li>
 * </ul>
 * NOT BUILT: "Furniture plans: Ports table" (added 24 August 2026) - a player-owned-house unlock the housing feature
 * owns. APPROXIMATION: the shop is a chatbox menu (the Arc's Waiko Reward Shop is too); purchases are 1, 10 or 100
 * units at the listed unit price (the wiki does not publish pack sizes).
 */
public final class Native950PortRewardShop {
    private Native950PortRewardShop() { }

    public static final int BONI = 22987;
    /** Scroll offers in Boni-bit order (Native950PortWorkshop codes 149..156): name, chimes, taijitu, skill, level. */
    static final Object[][] SCROLLS = {
        {"Seasinger boots scroll", 2500, 3, Skills.RUNECRAFTING, 90}, {"Seasinger gloves scroll", 2500, 3, Skills.RUNECRAFTING, 90},
        {"Tetsu boots scroll", 2500, 3, Skills.SMITHING, 90}, {"Tetsu gloves scroll", 2500, 3, Skills.SMITHING, 90},
        {"Death Lotus boots scroll", 2500, 3, Skills.CRAFTING, 90}, {"Death Lotus gloves scroll", 2500, 3, Skills.CRAFTING, 90},
        {"Memory-crushing scrimshaw scroll", 5000, 5, Skills.DIVINATION, 80}, {"Energy-gathering scrimshaw scroll", 5000, 5, Skills.DIVINATION, 80}};
    /** Resource prices in chimes by port resource 2..9 (bamboo .. azure). */
    static final int[] RESOURCE_PRICE = {0, 0, 10, 12, 15, 17, 20, 20, 25, 22};
    /** Trade good prices by good 1..7 (bones, plate, spices, lacquer, chi, pearls, koi): chimes, taijitu. */
    static final int[][] GOOD_PRICE = {{0, 0}, {1500, 5}, {1000, 2}, {350, 1}, {1000, 2}, {1000, 2}, {1000, 3}, {1000, 3}};

    public static void open(Player p, NPC npc) {
        Native950PortArea.Native950PortDialogue d = new Native950PortArea.Native950PortDialogue(p);
        d.say(BONI, "Ports goods for chimes and taijitu. You have " + Native950ArcChimes.format(Native950ArcChimes.balance(p)) + " chimes and "
                + Native950ArcChimes.taijitu(p) + " taijitu.")
         .menu("Ports Reward Shop", Arrays.asList("Scrolls", "Port resources", "Trade goods", "Nothing, thanks."),
                Arrays.<Runnable>asList(() -> scrolls(p), () -> resources(p), () -> goods(p), () -> { }));
        p.getDialogueManager().startDialogue(d);
    }

    static void scrolls(Player p) {
        Native950PortState s = Native950Port.port(p);
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int i = 0; i < SCROLLS.length; i++) {
            final int bit = i;
            boolean owned = (s.boniScrolls & 1 << i) != 0;
            labels.add(SCROLLS[i][0] + (owned ? " (owned)" : " (" + SCROLLS[i][1] + " chimes, " + SCROLLS[i][2] + " taijitu)"));
            actions.add(() -> p.sendMessage(buyScroll(p, bit)));
        }
        menu(p, "Scrolls", labels, actions);
    }
    /** Buys scroll {@code bit}; returns the message. */
    public static String buyScroll(Player p, int bit) {
        if (bit < 0 || bit >= SCROLLS.length) return "Boni does not sell that.";
        Native950PortState s = Native950Port.port(p);
        if ((s.boniScrolls & 1 << bit) != 0) return "You have already unlocked that scroll.";
        int skill = (Integer) SCROLLS[bit][3], level = (Integer) SCROLLS[bit][4];
        if (p.getSkills().getLevelForXp(skill) < level || s.buildings[Native950PortState.B_WORKSHOP] < 1)
            return "You need " + level + " " + Skills.SKILL_NAME[skill] + " and to have upgraded your Ports workshop to buy this.";
        int chimes = (Integer) SCROLLS[bit][1], taijitu = (Integer) SCROLLS[bit][2];
        if (!Native950ArcChimes.spend(p, chimes, taijitu)) return "You need " + chimes + " chimes and " + taijitu + " taijitu for that.";
        s.boniScrolls |= 1 << bit; Native950Port.save(p);
        return "You unlock the " + SCROLLS[bit][0] + ". Its recipe can now be made in your port's workshop.";
    }

    static void resources(Player p) {
        Native950PortState s = Native950Port.port(p);
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int r = 2; r <= 9; r++) {
            final int type = r;
            labels.add(Native950PortData.RESOURCE_NAMES[r] + " (" + RESOURCE_PRICE[r] + " chimes each)");
            actions.add(() -> amount(p, Native950PortData.RESOURCE_NAMES[type], n -> p.sendMessage(buyResource(p, type, n))));
        }
        menu(p, "Port resources", labels, actions);
    }
    /** Buys {@code n} of port resource {@code type} (2..9). */
    public static String buyResource(Player p, int type, int n) {
        if (type < 2 || type > 9 || n < 1) return "Boni does not sell that.";
        Native950PortState s = Native950Port.port(p);
        // "You must first discover this resource" - the resource of region (type - 1).
        if (Native950Port.unlockedRegion(s) < type - 1) return "You must first discover " + Native950PortData.REGION_NAMES[type - 1] + " in your player-owned port.";
        long room = Native950Port.RESOURCE_CAP - s.resources[type];
        if (room <= 0) return "Your port cannot hold any more " + Native950PortData.RESOURCE_NAMES[type].toLowerCase() + ".";
        int count = (int) Math.min(n, room);
        long cost = (long) count * RESOURCE_PRICE[type];
        if (!Native950ArcChimes.spend(p, cost, 0)) return "You need " + String.format("%,d", cost) + " chimes for that.";
        Native950Port.addResource(s, type, count); Native950Port.save(p);
        return "You buy " + String.format("%,d", count) + " " + Native950PortData.RESOURCE_NAMES[type].toLowerCase() + " for your port.";
    }

    static void goods(Player p) {
        List<String> labels = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        for (int g = 1; g <= 7; g++) {
            final int good = g;
            labels.add(Native950PortData.GOODS_NAMES[g] + " (" + GOOD_PRICE[g][0] + " chimes, " + GOOD_PRICE[g][1] + " taijitu each)");
            actions.add(() -> amount(p, Native950PortData.GOODS_NAMES[good], n -> p.sendMessage(buyGood(p, good, n))));
        }
        menu(p, "Trade goods", labels, actions);
    }
    /** Buys {@code n} of trade good {@code good} (1..7). */
    public static String buyGood(Player p, int good, int n) {
        if (good < 1 || good > 7 || n < 1) return "Boni does not sell that.";
        Native950PortState s = Native950Port.port(p);
        if (Native950Port.unlockedRegion(s) < 3) return "You must first discover the Hook in your player-owned port.";
        int room = Native950Port.GOODS_CAP - s.goods[good];
        if (room <= 0) return "Your port cannot hold any more " + Native950PortData.GOODS_NAMES[good].toLowerCase() + ".";
        int count = Math.min(n, room);
        long chimes = (long) count * GOOD_PRICE[good][0]; int taijitu = count * GOOD_PRICE[good][1];
        if (!Native950ArcChimes.spend(p, chimes, taijitu)) return "You need " + String.format("%,d", chimes) + " chimes and " + taijitu + " taijitu for that.";
        Native950Port.addGoods(s, good, count); Native950Port.save(p);
        return "You buy " + count + " " + Native950PortData.GOODS_NAMES[good].toLowerCase() + " for your port.";
    }

    static void amount(Player p, String what, java.util.function.IntConsumer buy) {
        Native950PortArea.Native950PortDialogue d = new Native950PortArea.Native950PortDialogue(p);
        d.menu("Buy " + what, Arrays.asList("Buy 1.", "Buy 10.", "Buy 100.", "Cancel."),
                Arrays.<Runnable>asList(() -> buy.accept(1), () -> buy.accept(10), () -> buy.accept(100), () -> { }));
        p.getDialogueManager().startDialogue(d);
    }
    static void menu(Player p, String title, List<String> labels, List<Runnable> actions) {
        labels = new ArrayList<>(labels); actions = new ArrayList<>(actions);
        labels.add("Nothing, thanks."); actions.add(() -> { });
        p.getDialogueManager().startDialogue(new Native950PortArea.Native950PortDialogue(p).menu(title, labels, actions));
    }
}
