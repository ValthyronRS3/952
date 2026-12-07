package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.util.Arrays;
import java.util.function.BooleanSupplier;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * Sawmill operators, plank makers and Barlak.
 *
 * <p><b>Buy plank</b> (NPCs 4250, 20309, 18560, 22674; Bill 42/5152 from <b>Talk to</b>, the only
 * option his 950 definition carries): the operator converts the whole
 * backpack of one log type into planks at once for a coin fee per log, with no Construction level
 * requirement (RS3 wiki, Template:Sawmill facility, transcluded on Sawmill operator / Plank maker / Bill).
 * No experience is awarded: the Sawmill page singles out the free Rimmington sawmill as the method that
 * "awards a small amount of experience", and the plank-making calculator's operator table has no XP
 * column. The Plank page's operator {@code Infobox Recipe} nevertheless carries {@code skill1exp = 3};
 * that conflict is recorded in reports/construction.md rather than silently resolved in the player's
 * favour.
 *
 * <p><b>Barlak</b> (NPC 5828, Dorgesh-Kaan): sells a long bone for 1,000 coins and 1,550 Construction
 * experience and a curved bone for 2,000 coins and 2,250, from Construction level 30 (RS3 wiki, Barlak).
 */
public final class Native950PlankSeller {
    private Native950PlankSeller() { }

    private static final int COINS = 995;
    private static final Object PAYMENT = new Object();
    static final int BARLAK = 5828;
    /** Operators whose 950 definition actually carries the {@code Buy plank} option. */
    private static final int[] OPERATORS = { 4250, 20309, 18560, 22674 };
    /**
     * Bill, the Fort Forinthry sawmill operator. Template:Sawmill facility is transcluded on his page,
     * but his 950 definition has only {@code Talk to} (probe: tools/Native950ConstructionNpcProbe.java),
     * so the conversion list is offered from that option instead of an unavailable {@code Buy plank}.
     */
    private static final int[] TALK_OPERATORS = { 42, 5152 };

    /** logId, plankId, fee in coins per log (Template:Sawmill facility). */
    private static final int[][] CONVERSIONS = {
        { 1511, 960, 100 }, { 1521, 8778, 250 }, { 1519, 54860, 250 }, { 6333, 8780, 500 },
        { 1517, 54862, 500 }, { 40285, 54864, 500 }, { 6332, 8782, 1500 }, { 1515, 54866, 2000 },
        { 1513, 54868, 3500 }, { 29556, 54870, 5000 }, { 58250, 63190, 6000 }
    };
    /** SKILLS11 construction: the conversion rows (the portable sawmill charges 90% of these fees). */
    static int[][] conversions() { int[][] out = new int[CONVERSIONS.length][]; for (int i = 0; i < out.length; i++) out[i] = CONVERSIONS[i].clone(); return out; }
    /** boneId, coins, Construction experience (Barlak). */
    private static final int[][] BONES = { { 10976, 1000, 1550 }, { 10977, 2000, 2250 } };
    private static final int BARLAK_LEVEL = 30;

    public static boolean handles(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5 || !Native950ConstructionAssets.pin("npc", npc.getId())) return false;
        String op = npc.getNative950MenuOption(option);
        if (op == null) return false;
        if (npc.getId() == BARLAK) return "Talk to".equalsIgnoreCase(op);
        for (int id : OPERATORS) if (id == npc.getId()) return "Buy plank".equalsIgnoreCase(op);
        for (int id : TALK_OPERATORS) if (id == npc.getId()) return "Talk to".equalsIgnoreCase(op);
        return false;
    }

    public static String title(NPC npc) {
        return npc != null && npc.getId() == BARLAK ? "Sell bones to Barlak" : "Convert logs into planks";
    }

    public static List<Native950ProductionMenu.Choice> choices(final Player p, NPC npc) {
        return npc != null && npc.getId() == BARLAK ? boneChoices(p) : plankChoices(p, npc);
    }

    private static List<Native950ProductionMenu.Choice> plankChoices(final Player p, final NPC npc) {
        final WorldTile origin = new WorldTile(p), station = new WorldTile(npc);
        final int npcId = npc.getId();
        final Object channel = p.getRealChannel(), controller = p.getControlerManager().getControler();
        final long expires = Native950Abilities.clock(p) + 300;
        final BooleanSupplier current = () -> Native950QuestExchange.ready(p) && origin.matches(p) && station.matches(npc)
                && channel == p.getRealChannel() && controller == p.getControlerManager().getControler()
                && Native950Abilities.clock(p) < expires && npc.getId() == npcId && World.containsNPC(npc) && !npc.hasFinished() && !npc.isDead()
                && !npc.isCantInteract() && p.getPlane() == npc.getPlane() && p.withinDistance(npc, 2)
                && com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(),
                    new com.rs.game.route.strategy.EntityStrategy(npc), false) == 0 && !com.rs.game.route.RouteFinder.lastIsAlternative();
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final int[] conversion : CONVERSIONS) {
            if (!Native950ConstructionAssets.item(conversion[0]) || !Native950ConstructionAssets.item(conversion[1])) continue;
            final int logs = p.getInventory().items.getNumberOf(conversion[0]);
            if (logs < 1) continue;
            list.add(new Native950ProductionMenu.Choice(name(conversion[1]) + " x" + logs
                    + " (" + conversion[2] + " gp each)", (Runnable) new Runnable() {
                        @Override public void run() { convert(p, conversion, current); }
                    }));
        }
        if (list.isEmpty()) p.sendMessage("Bring logs and coins and the operator will turn them into planks.");
        return list;
    }

    /** Exact-source payment quote, including state before the money-pouch policy callback. */
    private static final class Quote {
        final Player p; final BooleanSupplier source; final long pouch; final WorldTile origin;
        final Object channel, controller, dialogue, action; final Item[] items, copies;
        Quote(Player p, BooleanSupplier source) {
            this.p = p; this.source = source; pouch = p.getMoneyPouchValue(); origin = new WorldTile(p);
            channel = p.getRealChannel(); controller = p.getControlerManager().getControler(); dialogue = p.getDialogueManager().getDialogue();
            action = p.getActionManager().getAction(); items = p.getInventory().items.getItems().clone(); copies = new Item[items.length];
            for (int i = 0; i < items.length; i++) copies[i] = Native950ItemState.copy(items[i]);
        }
        boolean current() {
            if (!Native950QuestExchange.ready(p) || !source.getAsBoolean() || !origin.matches(p) || p.getMoneyPouchValue() != pouch
                    || channel != p.getRealChannel() || controller != p.getControlerManager().getControler()
                    || dialogue != p.getDialogueManager().getDialogue() || action != p.getActionManager().getAction()) return false;
            for (int i = 0; i < items.length; i++) if (p.getInventory().getItem(i) != items[i]
                    || !Native950ItemState.same(items[i], copies[i])) return false;
            return true;
        }
    }

    /** Converts affordable logs at the verified fee, paying from the pouch before backpack coins. */
    static boolean convert(Player p, int[] conversion) { return convert(p, conversion, () -> true); }
    static boolean convert(Player p, int[] conversion, BooleanSupplier source) {
        if (!Native950QuestExchange.ready(p) || source == null || !source.getAsBoolean() || conversion == null || conversion.length != 3
                || !Arrays.equals(conversion(conversion[0]), conversion) || p.getTemporaryAttributtes().containsKey(PAYMENT)
                || !Native950ConstructionAssets.item(conversion[0]) || !Native950ConstructionAssets.item(conversion[1])) return false;
        int logs = p.getInventory().items.getNumberOf(conversion[0]);
        if (logs < 1) { p.sendMessage("You have no " + name(conversion[0]) + " to convert."); return false; }
        long pouch = p.getMoneyPouchValue(), cash = p.getInventory().items.getNumberOf(COINS);
        if (pouch < 0 || pouch > Native950Coins.MAX || !Native950QuestExchange.ordinaryHeld(p, conversion[0], logs)
                || cash > 0 && !Native950QuestExchange.ordinaryHeld(p, COINS, (int) cash)) return false;
        for (Item item : p.getInventory().items.getItems()) if (item != null && !Native950ItemState.supported(item)) return false;
        int affordable = (int) Math.min(logs, (pouch + cash) / conversion[2]);
        if (affordable < 1) { p.sendMessage("You need " + conversion[2] + " coins for each " + name(conversion[0]) + "."); return false; }
        long cost = (long) affordable * conversion[2], pouchPaid = Math.min(pouch, cost); int backpackPaid = (int) (cost - pouchPaid);
        Item[] consumed = backpackPaid == 0 ? new Item[] { new Item(conversion[0], affordable) }
                : new Item[] { new Item(conversion[0], affordable), new Item(COINS, backpackPaid) };
        Item[] produced = { new Item(conversion[1], affordable) };
        Quote quote = new Quote(p, source);
        if (!quote.current() || !Native950Skilling.canExchange(p, consumed, produced)) return false;
        p.getTemporaryAttributtes().put(PAYMENT, quote);
        try {
            if (pouchPaid > 0 && !p.getControlerManager().processMoneyPouch()) return false;
            if (!quote.current()) return false;
            if (!Native950QuestExchange.exchange(p, consumed, produced, () -> pouch,
                    () -> p.getTemporaryAttributtes().get(PAYMENT) == quote && quote.current(), () -> p.setMoneyPouchValue(pouch - pouchPaid))) return false;
            p.sendMessage("You convert " + affordable + " " + name(conversion[0]).toLowerCase() + " into " + name(conversion[1]).toLowerCase() + " for " + cost + " coins.");
            if (affordable < logs) p.sendMessage("You could not afford to convert the rest.");
            return true;
        } finally { if (p.getTemporaryAttributtes().get(PAYMENT) == quote) p.getTemporaryAttributtes().remove(PAYMENT); }
    }

    private static List<Native950ProductionMenu.Choice> boneChoices(final Player p) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        if (p.getSkills().getLevel(Skills.CONSTRUCTION) < BARLAK_LEVEL) {
            p.sendMessage("Barlak only buys bones from builders of level " + BARLAK_LEVEL + " Construction or above.");
            return list;
        }
        for (final int[] bone : BONES) {
            if (!Native950ConstructionAssets.item(bone[0]) || !p.getInventory().containsItem(bone[0], 1)) continue;
            list.add(new Native950ProductionMenu.Choice(name(bone[0]) + " (" + bone[1] + " gp, " + bone[2]
                    + " Construction XP)", (Runnable) new Runnable() {
                        @Override public void run() { sell(p, bone); }
                    }));
        }
        if (list.isEmpty()) p.sendMessage("Barlak is only interested in long bones and curved bones.");
        return list;
    }

    /** One bone per interaction: an atomic exchange first, the experience only once it has happened. */
    static boolean sell(Player p, int[] bone) {
        if (p == null || p.getSkills().getLevel(Skills.CONSTRUCTION) < BARLAK_LEVEL) return false;
        if (!Native950ConstructionAssets.item(bone[0]) || !p.getInventory().containsItem(bone[0], 1)) return false;
        Item[] consumed = { new Item(bone[0], 1) };
        Item[] produced = { new Item(COINS, bone[1]) };
        if (!Native950Skilling.canExchange(p, consumed, produced)) {
            p.sendMessage("Your backpack cannot hold the coins. Free some space first.");
            return false;
        }
        if (!Native950Skilling.exchange(p, consumed, produced)) return false;
        p.getSkills().addXp(Skills.CONSTRUCTION, bone[2]);
        p.sendMessage("Barlak hands you " + bone[1] + " coins for the " + name(bone[0]).toLowerCase() + ".");
        return true;
    }

    static int[] conversion(int logId) {
        for (int[] conversion : CONVERSIONS) if (conversion[0] == logId) return conversion.clone();
        return null;
    }

    static int[] bone(int boneId) {
        for (int[] bone : BONES) if (bone[0] == boneId) return bone.clone();
        return null;
    }

    private static String name(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d == null || !d.loaded || d.name == null ? "item " + id : d.name;
    }
}
