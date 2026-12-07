package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.utils.EconomyPrices;

import java.nio.ByteBuffer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Full Christmas Village seasonal actions gated by {@link Native950ChristmasEvents}.
 * Spirit currency, wrapping paper drops, Holly shop, Noel exchange, NSSS donate/claim,
 * Buddy transmog, Diango holiday shop, Wintumber postbox, giant present.
 */
public final class Native950ChristmasActions {

    public static final int TAG = 480, VERSION = 1, BYTES = 40;

    /** Latest wrapping paper / presents in this cache (2025). Older years also accepted when turning in. */
    public static final int PAPER = 59956;
    public static final int[] PAPER_ALL = {59956, 57899, 56172, 54102};
    public static final int PRESENT_WHITE = 59957, PRESENT_BLUE = 59958, PRESENT_PURPLE = 59959;
    public static final int PRESENT_GOLD = 59960, PRESENT_SANTA = 59961;
    public static final int LETTER = 56160, BLACK_PARTYHAT = 56161;
    public static final int MYSTERY_GIFT = 57937;

    public static final int FOOD_PUDDING = 30397, FOOD_MULLED = 30399, FOOD_POTATO = 30401;
    public static final int FOOD_TURKEY = 30403, FOOD_YULE = 30405;
    public static final int[] FOODS = {FOOD_PUDDING, FOOD_MULLED, FOOD_POTATO, FOOD_TURKEY, FOOD_YULE};

    public static final int[] TRANSMOG = {30761, 30762, 30763, 30764}; // Snow / Santa / Retro / Retro Santa imp

    public static final int PAPER_COST = 200, PAPER_MIN = 30, PAPER_MAX = 40, PAPER_CD_MS = 180_000;
    public static final int CLAIM_CD_MS = 3 * 60 * 60 * 1000;
    public static final int MIN_DONATE_VALUE = 50_000, LAMP_DONATE_VALUE = 100_000;
    public static final int LAMP_MEDIUM = 23714; // Medium XP lamp

    private static final ConcurrentLinkedQueue<Donated> POOL = new ConcurrentLinkedQueue<>();
    private static final Object ATTR_XMAS = "native950-xmas-transmog";

    private Native950ChristmasActions() { }

    // ------------------------------------------------------------------ state

    static final class State {
        int spirit;
        int lastPaperSec;
        int lastClaimSec;
        int letters;
        int nice;
        int donateDays;
        int lastDonateEpochDay;
        int lastLampEpochDay;
        long owned; // bit per shop unique row
        boolean giantOpened;
        boolean impishOpened;
        boolean valid = true;

        byte[] encode() {
            ByteBuffer b = ByteBuffer.allocate(BYTES);
            b.put((byte) VERSION);
            b.putInt(spirit);
            b.putInt(lastPaperSec);
            b.putInt(lastClaimSec);
            b.putShort((short) Math.min(letters, 0xFFFF));
            b.putShort((short) Math.min(nice, 0xFFFF));
            b.putShort((short) Math.min(donateDays, 0xFFFF));
            b.putInt(lastDonateEpochDay);
            b.putInt(lastLampEpochDay);
            b.putLong(owned);
            b.put((byte) ((giantOpened ? 1 : 0) | (impishOpened ? 2 : 0)));
            return b.array();
        }
    }

    public static boolean validSaved(byte[] data) {
        if (data == null || data.length != BYTES || data[0] != VERSION) return false;
        return stateOf(data).valid;
    }

    static State state(Player p) {
        return stateOf(Native950FeatureState.stored(p).get(TAG));
    }

    static State stateOf(byte[] data) {
        State s = new State();
        if (data == null) return s;
        if (data.length != BYTES || data[0] != VERSION) {
            s.valid = false;
            return s;
        }
        ByteBuffer b = ByteBuffer.wrap(data);
        b.get();
        s.spirit = b.getInt();
        s.lastPaperSec = b.getInt();
        s.lastClaimSec = b.getInt();
        s.letters = b.getShort() & 0xFFFF;
        s.nice = b.getShort() & 0xFFFF;
        s.donateDays = b.getShort() & 0xFFFF;
        s.lastDonateEpochDay = b.getInt();
        s.lastLampEpochDay = b.getInt();
        s.owned = b.getLong();
        int flags = b.get() & 0xFF;
        s.giantOpened = (flags & 1) != 0;
        s.impishOpened = (flags & 2) != 0;
        if (s.spirit < 0 || s.lastPaperSec < 0 || s.lastClaimSec < 0) s.valid = false;
        return s;
    }

    static void save(Player p, State s) {
        Native950FeatureState.put(p, TAG, s.encode());
    }

    public static int spirit(Player p) {
        State s = state(p);
        return s.valid ? s.spirit : 0;
    }

    public static void addSpirit(Player p, int amount) {
        if (p == null || amount <= 0 || !Native950ChristmasEvents.isActive()) return;
        State s = state(p);
        if (!s.valid) return;
        long next = (long) s.spirit + amount;
        s.spirit = (int) Math.min(Integer.MAX_VALUE, next);
        save(p, s);
        p.sendMessage("You gain " + amount + " Christmas Spirit. (Total: " + s.spirit + ")");
    }

    // ------------------------------------------------------------------ paper from skilling

    /** Called from {@link Skills#addXp} when Christmas is live. Skips login/hydrate XP. */
    public static void onXp(Player p, int skill, double gained) {
        if (p == null || gained <= 0 || !p.isActive() || p.hasFinished() || p.getInventory() == null) return;
        if (!Native950ChristmasEvents.isActive()) return;
        if (skill == Skills.DUNGEONEERING) return;
        State s = state(p);
        if (!s.valid) return;
        int now = nowSec();
        if (s.lastPaperSec > 0 && now - s.lastPaperSec < PAPER_CD_MS / 1000) return;
        int amount = PAPER_MIN + ThreadLocalRandom.current().nextInt(PAPER_MAX - PAPER_MIN + 1);
        if (LocalDate.now().getMonthValue() == 12 && LocalDate.now().getDayOfMonth() >= 25)
            amount *= 2;
        try {
            if (!give(p, PAPER, amount)) return;
            s.lastPaperSec = now;
            save(p, s);
            p.sendMessage("You find " + amount + " Christmas wrapping paper.");
        } catch (RuntimeException ignored) {
            // Never break XP / login for seasonal paper.
        }
    }

    // ------------------------------------------------------------------ Holly shop

    static final class Stock {
        final String name;
        final int itemId;
        final int cost;
        final boolean unique;
        final int bit; // -1 if infinite

        Stock(String name, int itemId, int cost, boolean unique, int bit) {
            this.name = name;
            this.itemId = itemId;
            this.cost = cost;
            this.unique = unique;
            this.bit = bit;
        }
    }

    static final Stock[] SHOP = {
            new Stock("Letter to Santa", LETTER, 400, false, -1),
            new Stock("Mystery gift", MYSTERY_GIFT, 25000, false, -1),
            new Stock("Winter Hat", 56208, 2000, true, 0),
            new Stock("Winter Scarf", 56215, 2000, true, 1),
            new Stock("Santa costume top", 14595, 750, true, 2),
            new Stock("Santa costume legs", 14603, 750, true, 3),
            new Stock("Santa costume gloves", 14602, 750, true, 4),
            new Stock("Santa costume boots", 14605, 750, true, 5),
            new Stock("Christmas wand", 22985, 2500, true, 6),
            new Stock("Santa beard", 26517, 2000, true, 7),
            new Stock("Santa sack", 26518, 2000, true, 8),
            new Stock("Tinsel scarf", 30395, 1500, true, 9),
            new Stock("Ice amulet", 14596, 1500, true, 10),
            new Stock("Snow globe", 11949, 2500, true, 11),
            new Stock("Ring of snow", 36165, 2500, true, 12),
            new Stock("Penguin head", 36082, 600, true, 13),
            new Stock("Penguin torso", 36084, 600, true, 14),
            new Stock("Snowboard (frosty)", 33735, 1000, true, 15),
            new Stock("Snowboard (shark)", 33733, 1000, true, 16),
            new Stock("Snowboard (skull)", 33734, 1000, true, 17),
            new Stock("Snowboard (penguin)", 36083, 1000, true, 18),
            new Stock("Snowboard (yeti)", 57957, 1500, true, 19),
            new Stock("Santa hat", 1050, 1000, true, 20),
            new Stock("Black Santa hat", 30412, 5000, true, 21),
    };

    /** Native menus allow at most 5 options - paginate stock 4 rows + More/Back. */
    private static final int SHOP_PAGE_SIZE = 4;

    public static void openHollyShop(Player p, NPC npc) {
        openHollyShopAt(p, npc, 0);
    }

    static void openHollyShopAt(Player p, NPC npc, int from) {
        if (!Native950ChristmasEvents.isActive() || p == null) return;
        if (from < 0) from = 0;
        if (from >= SHOP.length) from = 0;
        final int pageStart = from;
        p.getDialogueManager().startDialogue(new Native950QuestScript(
                () -> {
                    State s = state(p);
                    List<String> labels = new ArrayList<>();
                    List<List<Step>> branches = new ArrayList<>();
                    int i = pageStart;
                    while (i < SHOP.length && labels.size() < SHOP_PAGE_SIZE) {
                        Stock row = SHOP[i];
                        boolean owned = row.unique && row.bit >= 0 && ((s.owned >> row.bit) & 1L) != 0;
                        labels.add(row.name + " - " + row.cost + (owned ? " (owned)" : ""));
                        final int idx = i;
                        final int stay = pageStart;
                        branches.add(steps(perform(() -> {
                            buy(p, idx);
                            openHollyShopAt(p, npc, stay);
                        }), END));
                        i++;
                    }
                    if (i < SHOP.length) {
                        final int next = i;
                        labels.add("More...");
                        branches.add(steps(perform(() -> openHollyShopAt(p, npc, next)), END));
                    } else if (pageStart > 0) {
                        labels.add("Back");
                        branches.add(steps(perform(() -> openHollyShopAt(p, npc, 0)), END));
                    } else {
                        labels.add("Never mind.");
                        branches.add(steps(END));
                    }
                    @SuppressWarnings("unchecked")
                    List<Step>[] arr = branches.toArray(new List[0]);
                    if (pageStart == 0) {
                        return steps(
                                say(Native950ChristmasVillage.HOLLY,
                                        "Christmas Spirit Shop - you have " + s.spirit + " Spirit."),
                                menu("Spirit Shop", labels.toArray(new String[0]), arr));
                    }
                    return steps(menu("Spirit Shop", labels.toArray(new String[0]), arr));
                },
                nearOrTrue(p, npc)));
    }

    private static java.util.function.BooleanSupplier nearOrTrue(Player p, NPC npc) {
        if (npc == null) return () -> true;
        return () -> Native950QuestReach.nearNpc(p, npc);
    }

    static void buy(Player p, int idx) {
        if (idx < 0 || idx >= SHOP.length || !Native950ChristmasEvents.isActive()) return;
        Stock row = SHOP[idx];
        State s = state(p);
        if (!s.valid) return;
        if (row.unique && row.bit >= 0 && ((s.owned >> row.bit) & 1L) != 0) {
            p.sendMessage("You already unlocked " + row.name + ".");
            return;
        }
        if (s.spirit < row.cost) {
            p.sendMessage("You need " + row.cost + " Christmas Spirit for that. You have " + s.spirit + ".");
            return;
        }
        if (!give(p, row.itemId, 1)) {
            p.sendMessage("You need backpack space for that.");
            return;
        }
        s.spirit -= row.cost;
        if (row.unique && row.bit >= 0) s.owned |= (1L << row.bit);
        save(p, s);
        p.sendMessage("You buy " + row.name + " for " + row.cost + " Christmas Spirit.");
    }

    // ------------------------------------------------------------------ Noel

    public static void exchangePaper(Player p, NPC npc) {
        if (!Native950ChristmasEvents.isActive()) return;
        int paper = paperCount(p);
        if (paper < PAPER_COST) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> steps(
                            say(Native950ChristmasVillage.NOEL, "Bring me " + PAPER_COST + " Christmas wrapping paper and I'll wrap you a present."),
                            say(Native950ChristmasVillage.NOEL, "You currently have " + paper + "."),
                            END),
                    nearOrTrue(p, npc)));
            return;
        }
        int maxBundles = Math.min(paper / PAPER_COST, 500); // cap 100k paper => 500 presents
        p.getDialogueManager().startDialogue(new Native950QuestScript(
                () -> steps(
                        say(Native950ChristmasVillage.NOEL, "You've got " + paper + " wrapping paper. One present per " + PAPER_COST + "."),
                        menu("Exchange wrapping paper?", labels(
                                "Exchange one present (" + PAPER_COST + ").",
                                "Exchange five presents.",
                                "Exchange as many as I can (" + maxBundles + ").",
                                "Never mind."),
                                steps(perform(() -> doExchange(p, 1)), END),
                                steps(perform(() -> doExchange(p, 5)), END),
                                steps(perform(() -> doExchange(p, maxBundles)), END),
                                steps(END))),
                nearOrTrue(p, npc)));
    }

    public static void presentInfo(Player p, NPC npc) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(
                () -> steps(
                        say(Native950ChristmasVillage.NOEL, "White, blue, purple, gold and Santa's presents - rarer wraps hold rarer cheer."),
                        say(Native950ChristmasVillage.NOEL, "Earn wrapping paper while skilling during the season, then bring it to me."),
                        END),
                nearOrTrue(p, npc)));
    }

    static void doExchange(Player p, int bundles) {
        if (bundles < 1 || !Native950ChristmasEvents.isActive()) return;
        int available = paperCount(p) / PAPER_COST;
        int n = Math.min(bundles, available);
        if (n < 1) {
            p.sendMessage("You need " + PAPER_COST + " wrapping paper per present.");
            return;
        }
        if (!hasSpace(p, n)) {
            p.sendMessage("You need backpack space for the presents.");
            return;
        }
        if (!takePaper(p, n * PAPER_COST)) return;
        for (int i = 0; i < n; i++) {
            int present = rollPresent();
            give(p, present, 1);
            p.sendMessage("Noel wraps a " + itemName(present) + " for you.");
        }
        addSpirit(p, 5 * n);
    }

    static int rollPresent() {
        int roll = ThreadLocalRandom.current().nextInt(100);
        if (roll < 40) return PRESENT_WHITE;
        if (roll < 70) return PRESENT_BLUE;
        if (roll < 88) return PRESENT_PURPLE;
        if (roll < 97) return PRESENT_GOLD;
        return PRESENT_SANTA;
    }

    // ------------------------------------------------------------------ NSSS

    static final class Donated {
        final int itemId;
        final int amount;
        Donated(int itemId, int amount) {
            this.itemId = itemId;
            this.amount = amount;
        }
    }

    public static void donateMenu(Player p, NPC npc) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(
                () -> steps(
                        say(Native950ChristmasVillage.NSSS, "Donate coins or use a Grand Exchange tradeable item on me. Minimum value: "
                                + MIN_DONATE_VALUE + " coins."),
                        menu("Donate coins?", labels(
                                "50,000 coins",
                                "100,000 coins",
                                "1,000,000 coins",
                                "Never mind."),
                                steps(perform(() -> donateCoins(p, 50_000)), END),
                                steps(perform(() -> donateCoins(p, 100_000)), END),
                                steps(perform(() -> donateCoins(p, 1_000_000)), END),
                                steps(END))),
                nearOrTrue(p, npc)));
    }

    public static boolean acceptsItemOnNpc(NPC npc, int itemId) {
        return Native950ChristmasEvents.isActive() && npc != null && npc.getId() == Native950ChristmasVillage.NSSS && itemId > 0;
    }

    public static void useItemOnNpc(Player p, NPC npc, int slot, int itemId) {
        if (!acceptsItemOnNpc(npc, itemId) || p == null) return;
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != itemId) return;
        if (itemId == 995) {
            donateCoins(p, Math.min(item.getAmount(), 2_000_000_000));
            return;
        }
        long value = (long) EconomyPrices.getPrice(itemId) * Math.max(1, item.getAmount());
        if (value < MIN_DONATE_VALUE) {
            p.sendMessage("That donation needs to be worth at least " + MIN_DONATE_VALUE + " coins on the Grand Exchange.");
            return;
        }
        int amount = item.getAmount();
        p.getInventory().deleteItem(slot, item);
        POOL.offer(new Donated(itemId, amount));
        recordDonation(p, value);
        p.sendMessage("You anonymously donate " + amount + " x " + itemName(itemId) + " to the Secret Santa pool.");
        addSpirit(p, 25);
    }

    static void donateCoins(Player p, int amount) {
        if (amount < MIN_DONATE_VALUE || !Native950ChristmasEvents.isActive()) return;
        if (!p.getInventory().containsItem(995, amount)) {
            p.sendMessage("You need " + amount + " coins in your backpack.");
            return;
        }
        p.getInventory().deleteItem(995, amount);
        POOL.offer(new Donated(995, amount));
        recordDonation(p, amount);
        p.sendMessage("You anonymously donate " + amount + " coins to the Secret Santa pool.");
        addSpirit(p, 25);
    }

    static void recordDonation(Player p, long value) {
        State s = state(p);
        if (!s.valid) return;
        int day = epochDay();
        if (s.lastDonateEpochDay != day) {
            s.donateDays++;
            s.lastDonateEpochDay = day;
        }
        if (value >= LAMP_DONATE_VALUE && s.lastLampEpochDay != day && itemExists(LAMP_MEDIUM)) {
            if (give(p, LAMP_MEDIUM, 1)) {
                s.lastLampEpochDay = day;
                p.sendMessage("For your generosity you receive a medium prismatic lamp.");
            }
        }
        save(p, s);
    }

    public static void claimGift(Player p, NPC npc) {
        if (!Native950ChristmasEvents.isActive()) return;
        State s = state(p);
        if (!s.valid) return;
        int now = nowSec();
        if (s.lastClaimSec > 0 && now - s.lastClaimSec < CLAIM_CD_MS / 1000) {
            int left = CLAIM_CD_MS / 1000 - (now - s.lastClaimSec);
            p.getDialogueManager().startDialogue(new Native950QuestScript(
                    () -> steps(say(Native950ChristmasVillage.NSSS, "Come back in about " + formatSecs(left) + " for another gift."), END),
                    nearOrTrue(p, npc)));
            return;
        }
        if (!hasSpace(p, 1)) {
            p.sendMessage("You need backpack space for a gift.");
            return;
        }
        Donated gift = POOL.poll();
        int id;
        int amount;
        if (gift == null || p.isIronMan() || p.isHCIronMan()) {
            id = FOODS[ThreadLocalRandom.current().nextInt(FOODS.length)];
            amount = 1;
        } else {
            id = gift.itemId;
            amount = gift.amount;
        }
        if (!give(p, id, amount)) {
            if (gift != null) POOL.offer(gift);
            p.sendMessage("You need backpack space for a gift.");
            return;
        }
        s.lastClaimSec = now;
        save(p, s);
        p.sendMessage("You claim " + amount + " x " + itemName(id) + " from Not-So-Secret-Santa.");
        addSpirit(p, 10);
    }

    // ------------------------------------------------------------------ Buddy

    public static void transmog(Player p) {
        if (p == null || !Native950ChristmasEvents.isActive()) return;
        Object cur = p.getTemporaryAttributtes().get(ATTR_XMAS);
        if (cur instanceof Integer) {
            p.getAppearence().transformIntoNPC(-1);
            p.getTemporaryAttributtes().remove(ATTR_XMAS);
            p.sendMessage("You return to yourself.");
            return;
        }
        int id = TRANSMOG[ThreadLocalRandom.current().nextInt(TRANSMOG.length)];
        p.getAppearence().transformIntoNPC(id);
        p.getTemporaryAttributtes().put(ATTR_XMAS, id);
        p.sendMessage("Buddy transforms you into a festive snow imp!");
    }

    // ------------------------------------------------------------------ Diango

    public static void openDiango(Player p, NPC npc) {
        if (p == null) return;
        if (npc != null && Native950Shops.shopId(npc.getId()) != -1) {
            int opt = Native950Shops.option(npc.getId());
            if (opt >= 1) {
                Native950Shops.interact(p, npc, opt);
                return;
            }
        }
        if (com.rs.utils.data.parsers.misc.ShopsDataParser.openShop(p, 2035)) {
            p.sendMessage("Diango opens his holiday toy store.");
            return;
        }
        p.sendMessage("Diango's shop isn't available right now.");
    }

    // ------------------------------------------------------------------ Postbox / giant / impish

    public static void postLetter(Player p) {
        if (!Native950ChristmasEvents.isActive()) return;
        if (!p.getInventory().containsItem(LETTER, 1)) {
            p.sendMessage("You need a Letter to Santa. Holly sells them in the Christmas Spirit Shop.");
            return;
        }
        if (!hasSpace(p, 1)) {
            p.sendMessage("You need backpack space for Santa's thank-you present.");
            return;
        }
        p.getInventory().deleteItem(LETTER, 1);
        int present = ThreadLocalRandom.current().nextInt(100) < 25 ? PRESENT_PURPLE : PRESENT_BLUE;
        give(p, present, 1);
        State s = state(p);
        s.letters++;
        if (s.letters % 3 == 0) {
            s.nice++;
            p.sendMessage("Santa notes a Nice Point. (Nice Points: " + s.nice + ")");
        }
        save(p, s);
        p.sendMessage("You post the letter and receive a " + itemName(present) + ".");
        addSpirit(p, 15);
        if (ThreadLocalRandom.current().nextInt(500) == 0 && give(p, BLACK_PARTYHAT, 1))
            World.sendWorldMessage("<img=6><col=ff0000>News: " + p.getDisplayName()
                    + " found a Black partyhat while posting a letter to Santa!</col>", false);
    }

    public static void checkPostProgress(Player p) {
        State s = state(p);
        p.sendMessage("Letters posted: " + s.letters + ". Nice Points: " + s.nice + ".");
    }

    public static void openGiantPresent(Player p) {
        if (!Native950ChristmasEvents.isActive()) return;
        LocalDate today = LocalDate.now();
        if (today.getMonthValue() != 12 || today.getDayOfMonth() < 25) {
            p.sendMessage("The giant present is sealed until Christmas Day.");
            return;
        }
        State s = state(p);
        if (s.giantOpened) {
            p.sendMessage("You've already opened the giant present this season.");
            return;
        }
        if (!hasSpace(p, 1)) {
            p.sendMessage("You need backpack space.");
            return;
        }
        // Cache has no Snow Imp Teleport; award ring of snow + spirit as the seasonal unlock.
        if (!give(p, 36165, 1)) return;
        s.giantOpened = true;
        save(p, s);
        p.sendMessage("You open the giant present and find a Ring of snow!");
        addSpirit(p, 500);
    }

    public static void openImpishPresent(Player p) {
        if (!Native950ChristmasEvents.isActive()) return;
        State s = state(p);
        if (s.impishOpened) {
            p.sendMessage("You've already taken the wrapping paper from this impish present.");
            return;
        }
        if (!give(p, PAPER, 10_000)) {
            p.sendMessage("You need backpack space for 10,000 wrapping paper.");
            return;
        }
        s.impishOpened = true;
        save(p, s);
        p.sendMessage("You open the impish present and find 10,000 Christmas wrapping paper!");
    }

    // ------------------------------------------------------------------ helpers

    static int paperCount(Player p) {
        int total = 0;
        for (int id : PAPER_ALL) total += p.getInventory().getAmountOf(id);
        return total;
    }

    static boolean takePaper(Player p, int amount) {
        int left = amount;
        for (int id : PAPER_ALL) {
            int have = p.getInventory().getAmountOf(id);
            if (have <= 0) continue;
            int take = Math.min(have, left);
            p.getInventory().deleteItem(id, take);
            left -= take;
            if (left <= 0) return true;
        }
        return left <= 0;
    }

    static boolean give(Player p, int id, int amount) {
        if (!itemExists(id) || amount < 1) return false;
        if (!p.getInventory().hasFreeSlots() && !p.getInventory().containsItem(id, 1)
                && !stackable(id))
            return false;
        return p.getInventory().addItem(id, amount);
    }

    static boolean hasSpace(Player p, int slots) {
        return p.getInventory().getFreeSlots() >= slots;
    }

    static boolean itemExists(int id) {
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            return d != null && d.getName() != null && !d.getName().isEmpty()
                    && !"null".equalsIgnoreCase(d.getName());
        } catch (RuntimeException e) {
            return false;
        }
    }

    static boolean stackable(int id) {
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            return d != null && d.isStackable();
        } catch (RuntimeException e) {
            return false;
        }
    }

    static String itemName(int id) {
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            return d == null || d.getName() == null ? ("item " + id) : d.getName();
        } catch (RuntimeException e) {
            return "item " + id;
        }
    }

    static int nowSec() {
        return (int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() / 1000L);
    }

    static int epochDay() {
        return (int) LocalDate.now().toEpochDay();
    }

    static String formatSecs(int secs) {
        int h = secs / 3600;
        int m = (secs % 3600) / 60;
        if (h > 0) return h + "h " + m + "m";
        return Math.max(1, m) + " minutes";
    }
}
