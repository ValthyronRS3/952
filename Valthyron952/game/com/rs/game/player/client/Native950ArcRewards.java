package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Rosie's supplies and Boni's Waiko Reward Shop (RS3 wiki <i>Rosie (supplies)</i>, <i>Waiko Reward Shop</i>).
 *
 * <p><b>Rosie</b> (22985, [Talk to, -, Buy 1, Buy X, Buy All]) sells uncharted-isle supplies for 25 chimes each, 3
 * less per Supplies cost reduction tier (10 at tier 5), into the pouch up to its cap (200, +200 per Supplies cap
 * tier). "Rosie ... will now allow players to grab 5 supplies from her crate for free, every day": the crate object
 * "Rosie's supplies" (104307, "Take from") and her Talk-to both hand them out once per UTC day.
 *
 * <p><b>Boni</b> (22987, [Talk to, -, Rewards, Ports]) - PASS 2: the whole Waiko Reward Shop as the cache authors it
 * (shop struct 33806, item enum 11417: 68 rows in four sections Unlocks / Equipment / Customisations / Consumables, each
 * row a struct with name 4849, chimes 4850, taijitu 5878, item 4851 and quantity choices 4853/4855-4857), with the
 * wiki's prices where the two disagree ({@link #WIKI_PRICES}). Effects: the upgrade tiers and permanent unlocks,
 * the Divination animation, port armour override, crystal tool siphon blueprint, bonecrusher upgrade and spirit
 * dragon pet unlocks (recorded; see the notes on {@link #unlockBit}), items (equipment, customisations, plans,
 * teletabs, contract contacts, banky crablets, the idol crabletine token for two golden idols, Seiryu's fang for a
 * carried claw), the Arc XP lamps and the random-skill lamps. Quest and player-owned-port gates are recorded in the
 * struct hints and not enforced (standing rule: ungated until the content exists natively). The chatbox pages the
 * sections; the retail reward-shop window (interface 1594) is not bound - see the pass-2 report. "Ports" is the
 * player-owned port's shop.
 */
final class Native950ArcRewards {
    static final int ROSIE = 22985, BONI = 22987, ROSIE_CRATE = 104307, FREE_SUPPLIES = 5;

    private Native950ArcRewards() { }

    // ------------------------------------------------------------------ Rosie

    static void rosie(Player p, NPC npc, int option) {
        String label = npc.getNative950MenuOption(option);
        if ("Buy 1".equalsIgnoreCase(label)) { buySupplies(p, 1); return; }
        if ("Buy All".equalsIgnoreCase(label)) { confirmBuyAll(p, npc); return; }
        if ("Buy X".equalsIgnoreCase(label)) { buyX(p, npc); return; }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ArcState s = Native950ArcState.get(p);
            return steps(say(ROSIE, "Supplies for the uncharted isles! " + s.supplyPrice() + " chimes each. You're carrying "
                            + s.supplies + " of " + s.suppliesCap() + "."),
                    menu("Select an option", labels(s.freeSuppliesPending <= 0 ? "I've had my free supplies today." : "Can I have my free supplies? (" + s.freeSuppliesPending + ")",
                                    "Buy supplies.", "Nothing, thanks."),
                            steps(perform(() -> freeSupplies(p))),
                            steps(act(() -> { buyX(p, npc); return null; })),
                            steps(END)));
        }, () -> p.withinDistance(npc, 4) && !npc.hasFinished()));
    }

    private static void buyX(Player p, NPC npc) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                menu("How many supplies?", labels("5", "10", "50", "100", "As many as I can afford"),
                        steps(perform(() -> buySupplies(p, 5))), steps(perform(() -> buySupplies(p, 10))),
                        steps(perform(() -> buySupplies(p, 50))), steps(perform(() -> buySupplies(p, 100))),
                        steps(perform(() -> buySupplies(p, Integer.MAX_VALUE))))), () -> npc == null || p.withinDistance(npc, 4)));
    }

    /** "Buy All ... will now prompt for confirmation first to ensure the player wants to spend all of the chimes". */
    private static void confirmBuyAll(Player p, NPC npc) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                menu("Spend your chimes on as many supplies as you can?", labels("Yes, buy all I can.", "No."),
                        steps(perform(() -> buySupplies(p, Integer.MAX_VALUE))), steps(END))), () -> p.withinDistance(npc, 4)));
    }

    /** Buys up to {@code wanted} supplies; returns how many were bought. */
    static int buySupplies(Player p, int wanted) {
        Native950ArcState s = Native950ArcState.get(p);
        int price = s.supplyPrice();
        long affordable = s.chimes / price;
        int room = Math.max(0, s.suppliesCap() - s.supplies);
        int n = (int) Math.min(Math.min(wanted, affordable), room);
        if (room == 0) { p.sendMessage("You can't carry any more supplies (" + s.suppliesCap() + ")."); return 0; }
        if (n <= 0) { p.sendMessage("You need " + price + " chimes for each supply."); return 0; }
        s.chimes -= (long) n * price; s.supplies += n; s.save(p);
        p.sendMessage("You buy " + n + " supplies for " + Native950ArcChimes.format((long) n * price) + " chimes. You now have " + s.supplies + " supplies.");
        return n;
    }

    static int freeSupplies(Player p) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.freeSuppliesPending <= 0) { p.sendMessage("You have already taken today's free supplies."); return 0; }
        int n = Math.min(s.freeSuppliesPending, Math.max(0, s.suppliesCap() - s.supplies));
        if (n <= 0) { p.sendMessage("You can't carry any more supplies (" + s.suppliesCap() + ")."); return 0; }
        s.freeSuppliesPending -= n; s.freeSuppliesTaken = true; s.supplies += n; s.save(p);
        p.sendMessage("You take " + n + " free supplies. You now have " + s.supplies + " supplies.");
        return n;
    }

    // ------------------------------------------------------------------ Boni (PASS 2: the cache's whole shop)

    static final int SHOP_STRUCT = 33806, ITEM_ENUM = 11417;
    /** Wiki store table prices where the struct differs (Ancestral Divination I/II: wiki 1,250 + 1, struct 1,200 + 1). */
    static final int[][] WIKI_PRICES = {{34551, 1250, 1}, {34552, 1250, 1}};
    static final int SEIRYUS_CLAW = 37822, GOLDEN_IDOL = 37774, BONECRUSHER = 18337, SPIRIT_DRAGON_PET = 37732;

    /** One row of the Waiko Reward Shop. */
    static final class Offer {
        final int index, struct, section, chimes, taijitu, item; final String name, hint; final int[] amounts;
        Offer(int index, int struct, int section, String name, int chimes, int taijitu, int item, int[] amounts, String hint) {
            this.index = index; this.struct = struct; this.section = section; this.name = name; this.chimes = chimes; this.taijitu = taijitu;
            this.item = item; this.amounts = amounts; this.hint = hint;
        }
        String price(int amount) {
            return Native950ArcChimes.format((long) chimes * amount) + " chimes" + (taijitu > 0 ? " + " + (taijitu * amount) + " taijitu" : "");
        }
        String label() { return name + " (" + (chimes == 0 && taijitu == 0 ? "free" : price(1)) + ")"; }
    }

    private static List<Offer> offers;
    private static String[] sections;
    private static Object loadedFor;

    static synchronized List<Offer> offers() {
        if (offers != null && loadedFor == com.rs.cache.Cache.STORE) return offers;
        com.rs.cache.loaders.GeneralRequirementMap shop = com.rs.cache.loaders.GeneralRequirementMap.getMap(SHOP_STRUCT);
        String[] names = {shop.getStringValue(4845), shop.getStringValue(4846), shop.getStringValue(4847), shop.getStringValue(4848)};
        if (!"Waiko Reward Shop".equals(shop.getStringValue(4843)) || shop.getIntValue(4842) != ITEM_ENUM)
            throw new IllegalStateException("Waiko Reward Shop struct " + SHOP_STRUCT + " changed");
        com.rs.cache.loaders.ClientScriptMap list = com.rs.cache.loaders.ClientScriptMap.getMap(ITEM_ENUM);
        List<Offer> out = new ArrayList<>();
        int section = 0;
        for (int i = 0; i < list.getSize(); i++) {
            Object v = list.getValue((long) i);
            if (!(v instanceof Integer) || (Integer) v < 0) { section++; continue; }
            int struct = (Integer) v;
            com.rs.cache.loaders.GeneralRequirementMap row = com.rs.cache.loaders.GeneralRequirementMap.getMap(struct);
            int item = row.getIntValue(4851);
            String name = row.getStringValue(4849);
            if (name == null || name.isEmpty()) name = item > 0 ? com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item).getName() : "?";
            int chimes = row.getIntValue(4850), taijitu = row.getIntValue(5878);
            for (int[] w : WIKI_PRICES) if (w[0] == struct) { chimes = w[1]; taijitu = w[2]; }
            List<Integer> amounts = new ArrayList<>();
            amounts.add(1);
            for (int key : new int[]{4855, 4856, 4857}) { int a = row.getIntValue(key); if (a > 1) amounts.add(a); }
            int[] am = new int[amounts.size()];
            for (int k = 0; k < am.length; k++) am[k] = amounts.get(k);
            out.add(new Offer(i, struct, Math.min(section, 3), name, chimes, taijitu, item, am, row.getStringValue(4859)));
        }
        if (out.size() != 68) throw new IllegalStateException("Waiko Reward Shop enum " + ITEM_ENUM + " has " + out.size() + " rows, expected 68");
        sections = names; offers = java.util.Collections.unmodifiableList(out); loadedFor = com.rs.cache.Cache.STORE;
        return offers;
    }

    static String sectionName(int section) { offers(); return sections[section]; }
    static Offer offer(int struct) { for (Offer o : offers()) if (o.struct == struct) return o; return null; }

    /**
     * The permanent unlock a row records, or 0. Effects outside the Arc: the grill/campfire/deposit box, journal
     * teletabs and contract guru act here; the crystal tool siphon blueprint is recorded for Invention (blueprint 95 is
     * already discoverable natively, so the record is what a later gate can read: {@link #ownsCrystalToolSiphonBlueprint});
     * the bonecrusher upgrade, the three port armour overrides and the Divination animation overrides are recorded
     * only (no native bone collector, cosmetic override or skill-animation override system to drive).
     */
    static int unlockBit(int struct) {
        switch (struct) {
            case 34550: return Native950ArcState.UNLOCK_GURU;
            case 33814: return Native950ArcState.UNLOCK_GRILL;
            case 33815: return Native950ArcState.UNLOCK_CAMPFIRE;
            case 33816: return Native950ArcState.UNLOCK_DEPOSIT_BOX;
            case 34924: return Native950ArcState.UNLOCK_JOURNAL_TELETABS;
            case 34551: return Native950ArcState.UNLOCK_ANC_DIV_1;
            case 34552: return Native950ArcState.UNLOCK_ANC_DIV_2;
            case 34553: return Native950ArcState.UNLOCK_ANC_CONVERSION;
            case 34554: return Native950ArcState.UNLOCK_CRYSTAL_SIPHON;
            case 34556: return Native950ArcState.UNLOCK_BONECRUSHER;
            case 33818: return Native950ArcState.UNLOCK_SPIRIT_DRAGON;
            case 33817: return Native950ArcState.UNLOCK_GU_RONIN;
            case 34847: return Native950ArcState.UNLOCK_DEATH_LOTUS;
            case 34555: return Native950ArcState.UNLOCK_SEASINGER;
            default: return 0;
        }
    }

    /** Upgrade line (0 chime cap, 1 supplies cap, 2 contracts/day, 3 supply cost, 4 commodity price) or -1. */
    static int tierLine(int struct) {
        switch (struct) { case 33808: return 0; case 33809: return 1; case 33810: return 2; case 33811: return 3; case 33812: return 4; default: return -1; }
    }
    static final int[] TIER_MAX = {2, 4, 4, 5, 2};
    static int tier(Native950ArcState s, int line) {
        return line == 0 ? s.chimeCapTier : line == 1 ? s.suppliesCapTier : line == 2 ? s.contractTier : line == 3 ? s.supplyCostTier : s.commodityTier;
    }

    /** Public hook for Invention: the Waiko blueprint purchase (wiki "Crystal tool siphon (blueprint)"). */
    public static boolean ownsCrystalToolSiphonBlueprint(Player p) { return p != null && Native950ArcState.get(p).unlocked(Native950ArcState.UNLOCK_CRYSTAL_SIPHON); }
    /** Public hook for the drop cleaners: the Waiko "Bonecrusher upgrade" (bone collecting auto pick-up). */
    public static boolean hasBonecrusherUpgrade(Player p) { return p != null && Native950ArcState.get(p).unlocked(Native950ArcState.UNLOCK_BONECRUSHER); }

    static boolean owns(Player p, int item) {
        if (item <= 0) return false;
        try {
            if (p.getInventory().containsItem(item, 1)) return true;
            for (int slot = 0; slot < 19; slot++) { com.rs.game.item.Item worn = p.getEquipment().getItem(slot); if (worn != null && worn.getId() == item) return true; }
            return p.getBank() != null && p.getBank().getItem(item) != null;
        } catch (RuntimeException unavailable) { return false; }
    }

    /** Equipment and the POH plans are "stock=unique" on the wiki: one at a time. */
    static boolean unique(Offer o) { return o.section == 1 || o.struct == 3550 || (o.struct >= 53230 && o.struct <= 53233); }
    static boolean isLamp(Offer o) { return o.struct >= 33831 && o.struct <= 33838; }

    /** Why {@code amount} of {@code o} cannot be bought now, or null. */
    static String refusal(Player p, Offer o, int amount) {
        Native950ArcState s = Native950ArcState.get(p);
        int bit = unlockBit(o.struct), line = tierLine(o.struct);
        if (bit != 0 && s.unlocked(bit)) return "You have already unlocked that.";
        if (line >= 0 && tier(s, line) >= TIER_MAX[line]) return "You have bought every tier of that upgrade.";
        if (unique(o) && owns(p, o.item)) return "You already own that.";
        if (o.struct == 33823 && !p.getInventory().containsItem(SEIRYUS_CLAW, 1)) return o.hint;
        if (o.struct == 34569 && p.getInventory().getAmountOf(GOLDEN_IDOL) < 2) return o.hint;
        if (o.struct == 34556 && !owns(p, BONECRUSHER) && !Native950Toolbelt.has(p, BONECRUSHER)) return o.hint;
        // PASS 2: "You must first charge all of the tortle portal shrines on the Islands That Once Were Turtles, and you
        // are limited to a pair of tortle portals." (the row's hint; wiki: "a limit of two tortle portals")
        if (o.struct == 34570 && (s.portalTier < 3 || Native950ArcIsland.standing(s, o.item) + p.getInventory().getAmountOf(o.item)
                + (p.getBank() == null || p.getBank().getItem(o.item) == null ? 0 : p.getBank().getItem(o.item).getAmount()) + amount > 2)) return o.hint;

        if (s.chimes < (long) o.chimes * amount || s.taijitu < (long) o.taijitu * amount)
            return "You need " + o.price(amount) + " for that; your pouch holds " + Native950ArcChimes.format(s.chimes) + " chimes and " + s.taijitu + " taijitu.";
        if (o.item > 0 && bit == 0 && line < 0 && !isLamp(o)) {
            boolean stack = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(o.item).isStackable();
            if (stack ? !Native950Skilling.hasSpace(p, o.item, amount) : p.getInventory().getFreeSlots() < amount) return "You don't have enough backpack space.";
        }
        if (isLamp(o) && p.getInventory().getFreeSlots() < amount * Native950ArcLamps.shopLampItems(o.struct)) return "You require a free inventory space to buy this.";
        if (o.struct == 33818 && p.getInventory().getFreeSlots() < 1) return "You don't have enough backpack space.";
        return null;
    }

    /** Buys {@code amount} of {@code o}: refusal, payment, grant; true when bought. */
    static boolean buy(Player p, Offer o, int amount) {
        if (amount < 1) return false;
        String refusal = refusal(p, o, amount);
        if (refusal != null) { p.sendMessage(refusal); return false; }
        if (o.struct == 34569 && !Native950Skilling.consumeItem(p, GOLDEN_IDOL, 2)) return false;
        if (!Native950ArcChimes.spend(p, (long) o.chimes * amount, o.taijitu * amount)) return false;
        Native950ArcState s = Native950ArcState.get(p);
        int bit = unlockBit(o.struct), line = tierLine(o.struct);
        if (bit != 0) {
            s.unlocks |= bit; s.save(p);
            if (o.struct == 33818) Native950Skilling.giveItem(p, SPIRIT_DRAGON_PET, 1);
        } else if (line >= 0) {
            if (line == 0) s.chimeCapTier++; else if (line == 1) s.suppliesCapTier++; else if (line == 2) s.contractTier++;
            else if (line == 3) s.supplyCostTier++; else s.commodityTier++;
            s.save(p);
        } else if (isLamp(o)) {
            for (int k = 0; k < amount; k++) Native950ArcLamps.giveShopLamp(p, o.struct);
        } else if (o.item > 0) {
            Native950Skilling.giveItem(p, o.item, amount);
        }
        p.sendMessage("You buy " + (amount > 1 ? amount + " x " : "") + o.name + " for " + (o.chimes == 0 && o.taijitu == 0 ? "nothing" : o.price(amount)) + ".");
        return true;
    }

    static void boni(Player p, NPC npc, int option) {
        String label = npc.getNative950MenuOption(option);
        if ("Ports".equalsIgnoreCase(label)) { Native950PortRewardShop.open(p, npc); return; } // BIG8P2 ports: Boni's Ports Reward Shop
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ArcState s = Native950ArcState.get(p);
            List<Step> intro = "Rewards".equalsIgnoreCase(label) ? steps() : steps(say(BONI, "Chimes and taijitu, that's what I trade in. See anything you like?"));
            intro.add(box("Currency pouch: " + Native950ArcChimes.format(s.chimes) + " chimes, " + s.taijitu + " taijitu."));
            intro.add(menu("Waiko Reward Shop", labels(sectionName(0), sectionName(1), sectionName(2), sectionName(3), "Nothing, thanks."),
                    section(p, 0), section(p, 1), section(p, 2), section(p, 3), steps(END)));
            return intro;
        }, () -> p.withinDistance(npc, 4) && !npc.hasFinished()));
    }

    private static List<Step> section(Player p, int section) {
        List<Offer> rows = new ArrayList<>();
        for (Offer o : offers()) if (o.section == section) rows.add(o);
        return page(p, sectionName(section), rows, 0);
    }

    /** A paged menu of offers (four per page plus "More..."). */
    private static List<Step> page(Player p, String title, List<Offer> rows, int from) {
        int remaining = rows.size() - from;
        boolean more = remaining > 5;
        int shown = more ? 4 : remaining;
        String[] labels = new String[shown + (more ? 1 : 0)];
        @SuppressWarnings("unchecked") List<Step>[] branches = new List[labels.length];
        for (int i = 0; i < shown; i++) {
            Offer o = rows.get(from + i);
            labels[i] = o.label();
            branches[i] = o.amounts.length > 1 ? steps(act(() -> quantity(p, o))) : steps(perform(() -> buy(p, o, 1)));
        }
        if (more) { labels[shown] = "More..."; branches[shown] = steps(act(() -> page(p, title, rows, from + 4))); }
        return steps(menu(title, labels, branches));
    }

    private static List<Step> quantity(Player p, Offer o) {
        String[] labels = new String[o.amounts.length];
        @SuppressWarnings("unchecked") List<Step>[] branches = new List[labels.length];
        for (int i = 0; i < labels.length; i++) {
            int n = o.amounts[i];
            labels[i] = "Buy " + n + " (" + o.price(n) + ")";
            branches[i] = steps(perform(() -> buy(p, o, n)));
        }
        return steps(menu(o.name, labels, branches));
    }
}
