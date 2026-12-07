package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.Hit;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The ten bars of Bar Crawl (miniquest): who serves, what it costs, what the drink does, and the transcript's
 * conversation. Sources (3 Oct 2026): "Bar Crawl (miniquest)" (the "Visiting the bars" table: bar, drink, cost, effects),
 * its Quick guide (who to talk to) and "Transcript:Bar Crawl (miniquest)" (every line below).
 *
 * <p><b>Effects.</b> Life points are engine units of 10 LP. The table's damage: Fire Toad Blast "5 times your
 * Constitution level" LP; Heart Stopper "about 20-30% of your total" (25% of the maximum here); Gutrot "up to 260" and
 * Hand of Death "up to 200" LP (the full amount here). The drinks are never lethal: damage stops at 10 LP (APPROXIMATED,
 * the wiki does not say a drink can kill). Drains are skill levels lowered from the current level, never below 0.
 * APPROXIMATED: the table names the skills but not the amount for Gutrot, Supergrog and Ape Bite Liqueur; those lower
 * by 7, the smallest drain the table publishes for any barcrawl drink. The camera sway of the Hand of Death and the
 * blurred vision/staggering are not shown (camera shake is NARRATE INSTEAD); the transcript's own lines narrate them.
 */
final class Native950QBarCrawlBars {
    private Native950QBarCrawlBars() { }

    static final int COUNT = 10;
    static final int BLUE_MOON = 0, JOLLY_BOAR = 1, BLURBERRY = 2, DRAGON_INN = 3, FLYING_HORSE = 4, FORESTERS_ARMS = 5,
            RISING_SUN = 6, DEAD_MANS_CHEST = 7, KARAMJA_SPIRITS = 8, RUSTY_ANCHOR = 9;
    static final String[] BAR_NAMES = {"Blue Moon Inn", "Jolly Boar Inn", "Blurberry's Bar", "Dragon Inn", "Flying Horse Inn",
            "Forester's Arms", "Rising Sun Inn", "Dead Man's Chest", "Karamja Spirits Bar", "Rusty Anchor Inn"};
    static final String[] PLACES = {"Varrock", "Varrock", "Grand Tree", "Yanille", "Ardougne", "Seers' Village", "Falador",
            "Brimhaven", "Musa Point", "Port Sarim"};
    static final String[] DRINKS = {"Uncle Humphrey's Gutrot", "Olde Suspiciouse", "Fire Toad Blast", "Fire Brandy", "Heart Stopper",
            "Liverbane Ale", "Hand of Death Cocktail", "Supergrog", "Ape Bite Liqueur", "Black Skull Ale"};
    /** Wiki costs; they add up to the 208 coins of the miniquest's requirements (cache param 949). */
    static final int[] PRICES = {50, 10, 10, 12, 8, 18, 70, 15, 7, 8};

    static final int BLUE_MOON_BARTENDER = 733, JOLLY_BOAR_BARTENDER = 731, BLURBERRY_NPC = 848, GRAND_TREE_BARMAN = 849,
            DRAGON_INN_BARTENDER = 739, FLYING_HORSE_BARTENDER = 738, FORESTERS_BARTENDER = 737, EMILY = 736, KAYLEE = 3217, TINA = 3218,
            DEAD_MANS_BARTENDER = 735, ZEMBO = 22710, ZEMBO_RETAIL = 31088, RUSTY_ANCHOR_BARTENDER = 11707;
    /** Who serves each bar, and where they stand (the live world tables, equal to the wiki NPC map pins). */
    static final int[][] SERVERS = {{BLUE_MOON_BARTENDER}, {JOLLY_BOAR_BARTENDER}, {BLURBERRY_NPC}, {DRAGON_INN_BARTENDER},
            {FLYING_HORSE_BARTENDER}, {FORESTERS_BARTENDER}, {EMILY, KAYLEE, TINA}, {DEAD_MANS_BARTENDER}, {ZEMBO, ZEMBO_RETAIL},
            {RUSTY_ANCHOR_BARTENDER}};
    static final WorldTile[][] HOMES = {{t(3226, 3399, 0)}, {t(3277, 3488, 0)}, {t(2480, 3490, 1)}, {t(2556, 3078, 0)},
            {t(2574, 3319, 0)}, {t(2690, 3493, 0)}, {t(2954, 3373, 0), t(2957, 3370, 0), t(2956, 3373, 1)}, {t(2797, 3155, 0)},
            {t(2926, 3145, 0), t(2926, 3145, 0)}, {t(3045, 3257, 0)}};
    static final WorldTile[] GRAND_TREE_BARMEN = {t(2482, 3487, 1), t(2482, 3489, 1)};
    private static WorldTile t(int x, int y, int plane) { return new WorldTile(x, y, plane); }

    static int[] npcIds() {
        List<Integer> ids = new ArrayList<>();
        for (int[] row : SERVERS) for (int id : row) if (!ids.contains(id)) ids.add(id);
        ids.add(GRAND_TREE_BARMAN);
        int[] out = new int[ids.size()];
        for (int i = 0; i < out.length; i++) out[i] = ids.get(i);
        return out;
    }

    /** The bar this NPC serves, or -1 (an id elsewhere in the world, e.g. a bartender of another inn, is not one). */
    static int bar(NPC n) {
        if (n == null || n.hasFinished()) return -1;
        for (int bar = 0; bar < COUNT; bar++)
            for (int i = 0; i < SERVERS[bar].length; i++)
                if (n.getId() == SERVERS[bar][i] && n.getPlane() == HOMES[bar][i].getPlane() && n.withinDistance(HOMES[bar][i], 8)) return bar;
        return -1;
    }
    /** The Grand Tree's cocktail barman beside Blurberry (not the one at the Gnome Stronghold's west bar). */
    static boolean grandTreeBarman(NPC n) {
        if (n == null || n.hasFinished() || n.getId() != GRAND_TREE_BARMAN) return false;
        for (WorldTile home : GRAND_TREE_BARMEN) if (n.getPlane() == home.getPlane() && n.withinDistance(home, 6)) return true;
        return false;
    }

    // ================================================================================================ conversations
    static void talk(Native950QBarCrawl q, Player p, NPC n) {
        int bar = bar(n);
        if (bar < 0 && !grandTreeBarman(n)) return;
        Native950FaceLock.lock(p, n);
        List<Step> steps = bar < 0 ? barman(p, n) : conversation(q, p, n, bar);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps, () -> Native950QuestReach.nearNpc(p, n)));
    }

    /** Transcript "Blurberry's Bar - Talking to a barman": the barman sends the player to Blurberry. */
    private static List<Step> barman(Player p, NPC n) {
        String gender = p.getAppearence().isMale() ? "his" : "her";
        return steps(me("I'm trying to do Alfred Grimhand's barcrawl."),
                say(n.getId(), "Oh, another silly human come to have " + gender + " mind melted? You should take that barcrawl card to Blurberry - he always likes to serve the Fire Toad Blast himself!"),
                me("Um... thanks?!"));
    }

    /**
     * One bar. Reached from the shared chooser's "I'm doing Alfred Grimhand's Barcrawl." (the bartender's own conversation is
     * "Talk about something else."), or directly when the bartender has no other conversation in this world (the Blue Moon
     * Inn and Rusty Anchor bartenders: then the transcript's greeting comes first).
     */
    static List<Step> conversation(Native950QBarCrawl q, Player p, NPC n, int bar) {
        int id = n.getId();
        boolean greet = !Native950Transcripts.has(n);
        List<Step> out = new ArrayList<>();
        if (greet && bar == BLUE_MOON) out.add(say(id, "What can I do yer for?"));
        if (greet && bar == RUSTY_ANCHOR) { out.add(me("Good day to you!")); out.add(say(id, "Hello there!")); }
        out.add(me("I'm doing Alfred Grimhand's Barcrawl."));
        switch (bar) {
            case BLUE_MOON: out.add(say(id, "Oh no not another of you guys. These barbarian barcrawls cause too much damage to my bar. You're going to have to pay 50 gold for the Uncle Humphrey's Gutrot.")); break;
            case JOLLY_BOAR: out.add(say(id, "Ah, there seems to be a fair few doing that one these days. My supply of Olde Suspiciouse is starting to run low, it'll cost you 10 coins.")); break;
            case BLURBERRY: out.add(say(id, "Ah, you've come to the best stop on your list! I'll give you my famous Fire Toad Blast! It'll cost you 10 coins.")); break;
            case DRAGON_INN: out.add(say(id, "I suppose you'll be wanting some Fire Brandy. That'll cost you 12 coins.")); break;
            case FLYING_HORSE: out.add(say(id, "Fancy a bit of Heart Stopper then do you? It'll only be 8 coins.")); break;
            case FORESTERS_ARMS: out.add(say(id, "Oh you're a barbarian then. Now which of these barrels contained the Liverbane Ale? That'll be 18 coins please.")); break;
            case RISING_SUN: out.add(say(id, "Heehee, this'll be fun! You'll be after our Hand of Death cocktail, then. Lots of expensive parts to the cocktail, though, so it will cost you 70 coins.")); break;
            case DEAD_MANS_CHEST: out.add(say(id, "Haha time to be breaking out the old Supergrog. That'll be 15 coins please.")); break;
            case KARAMJA_SPIRITS: out.add(say(id, "Ah, you'll be wanting some Ape Bite Liqueur, then. It's got a lovely banana taste and it'll only cost you 7 coins.")); break;
            default:
                out.add(say(id, "Are you sure? You look a bit skinny for that."));
                out.add(me("Just give me whatever I need to drink here."));
                out.add(say(id, "Okay, one Black Skull Ale coming up. Eight coins, please."));
        }
        out.add(act(() -> serve(q, p, n, bar)));
        return out;
    }

    /** Pays and drinks: nothing is taken unless the bar is still unsigned on the started row and the card is carried. */
    private static List<Step> serve(Native950QBarCrawl q, Player p, NPC n, int bar) {
        if (!stillWanted(q, p, n, bar)) return steps(END);
        int price = PRICES[bar];
        if (!canPay(p, price)) return steps(me("I don't have that much money on me."));
        int next = q.questFlags(p) | (1 << bar);
        if (!q.legalRow(Native950QBarCrawl.STARTED, next)) return steps(END);
        if (!pay(q, p, price, () -> stillWanted(q, p, n, bar), () -> { q.set(p, Native950QBarCrawl.STARTED, next); drink(p, bar); })) return steps(END);
        return served(p, n, bar);
    }

    private static boolean stillWanted(Native950QBarCrawl q, Player p, NPC n, int bar) {
        return q.at(p, Native950QBarCrawl.STARTED) && !q.signed(p, bar) && Native950QBarCrawl.carriesCard(p) && bar(n) == bar && Native950QuestReach.nearNpc(p, n);
    }

    /** The transcript's lines after the coins change hands. */
    private static List<Step> served(Player p, NPC n, int bar) {
        switch (bar) {
            case BLUE_MOON: return steps(box("You buy some Uncle Humphrey's Gutrot."), box("You drink the Uncle Humphrey's Gutrot."),
                    box("Your insides feel terrible."), box("The bartender signs your card."), perform(() -> p.setNextForceTalk(new ForceTalk("Blearrgh!"))));
            case JOLLY_BOAR: return steps(box("You buy a pint of Old Suspiciouse."), box("You gulp it down."), box("Your head is spinning."),
                    box("The bartender signs your card."), me("Thanksh very mush..."));
            case BLURBERRY: return steps(box("You buy a Fire Toad Blast."), box("Your mouth and throat burn as you gulp it down."), box("Blurberry signs your card."));
            case DRAGON_INN: return steps(box("The bartender hands you a small glass and sets light to the contents."), box("You blow out the flame and drink it."),
                    box("Your vision blurs and you stagger slightly."), box("You can just about make out the bartender signing your barcrawl card."));
            case FLYING_HORSE: return steps(box("The bartender hands you a shot of Heart Stopper."), box("You grimace and drink it."), box("You clutch your chest."),
                    box("Through your tears you see the bartender..."), box("signing your barcrawl card"));
            case FORESTERS_ARMS: return steps(box("The bartender gives you a glass of Liverbane Ale."), box("You gulp it down."), box("The room seems to be swaying."),
                    box("The bartender scrawls his signature on your card."));
            case RISING_SUN: return steps(box("You buy a Hand of Death cocktail."), box("You drink the cocktail."), box("You stumble around the room."),
                    box("The barmaid giggles."), box("The barmaid signs your card."));
            case DEAD_MANS_CHEST: return steps(box("The bartender serves you a glass of strange thick dark liquid."), box("You wince and drink it."),
                    box("You stagger backwards."), box("You think you see 2 bartenders signing 2 barcrawl cards."));
            case KARAMJA_SPIRITS: return steps(box("You buy some Ape Bite Liqueur."), box("You swirl it around and swallow it."), box("Zembo signs your card."),
                    me("Mmmmm, dat was luverly..."));
            default: return steps(box("You buy a Black Skull Ale..."), box("Your vision blurs."), box("The bartender signs your card."),
                    perform(() -> p.setNextForceTalk(new ForceTalk("Hiccup!"))));
        }
    }

    // ================================================================================================ coins
    /** Ordinary coins in the backpack (a coin stack with typed state is never taken). */
    static int backpackCoins(Player p) {
        int n = p.getInventory().getNumberOf(Native950QBarCrawl.COINS);
        return n > 0 && Native950QuestExchange.ordinaryHeld(p, Native950QBarCrawl.COINS, n) ? n : 0;
    }
    static boolean canPay(Player p, int price) { return (long) backpackCoins(p) + Native950MoneyPouch.total(p) >= price; }

    /** Backpack coins first, the rest from the money pouch, and the commit, in one exchange (the pouch must not change under it). */
    static boolean pay(Native950QBarCrawl q, Player p, int price, java.util.function.BooleanSupplier guard, Runnable commit) {
        int bag = Math.min(price, backpackCoins(p)), fromPouch = price - bag;
        long pouch = Native950MoneyPouch.total(p);
        if (price <= 0 || fromPouch > pouch) return false;
        return Native950QuestExchange.exchange(p, bag == 0 ? new Item[0] : new Item[]{new Item(Native950QBarCrawl.COINS, bag)}, new Item[0], () -> q.word(p),
                () -> guard.getAsBoolean() && Native950MoneyPouch.total(p) == pouch,
                () -> { if (fromPouch > 0) p.setMoneyPouchValue(pouch - fromPouch); commit.run(); },
                () -> fromPouch == 0 || p.getControlerManager().processMoneyPouch());
    }

    // ================================================================================================ drinks
    /** Applies the wiki table's effects for one bar's drink (called inside the paying exchange's commit: never throws). */
    static void drink(Player p, int bar) {
        switch (bar) {
            case BLUE_MOON: lower(p, 7, Skills.ATTACK, Skills.DEFENCE, Skills.STRENGTH, Skills.SMITHING); hurt(p, 26); break;
            case JOLLY_BOAR: lower(p, 9, Skills.ATTACK, Skills.DEFENCE, Skills.MINING, Skills.CRAFTING, Skills.MAGIC); break;
            case BLURBERRY: hurt(p, fireToadDamage(p.getSkills().getLevel(Skills.HITPOINTS))); break;
            case DRAGON_INN: lower(p, 10, Skills.ATTACK, Skills.DEFENCE); break;
            case FLYING_HORSE: hurt(p, heartStopperDamage(p.getMaxHitpoints())); break;
            case FORESTERS_ARMS: lower(p, 9, Skills.ATTACK, Skills.DEFENCE, Skills.FLETCHING, Skills.FIREMAKING, Skills.WOODCUTTING); break;
            case RISING_SUN: lower(p, 7, Skills.ATTACK, Skills.DEFENCE, Skills.RANGE, Skills.FISHING); hurt(p, 20); break;
            case DEAD_MANS_CHEST: lower(p, 7, Skills.ATTACK, Skills.DEFENCE, Skills.HERBLORE, Skills.COOKING, Skills.PRAYER); break;
            case KARAMJA_SPIRITS: lower(p, 7, Skills.ATTACK, Skills.DEFENCE); break;
            default: break; // Black Skull Ale: "Blurs vision. Causes hiccups." - no stat effect
        }
    }
    /** "Lowers your health by 5 times your Constitution level" (LP), in units of 10 LP. */
    static int fireToadDamage(int constitution) { return Math.max(0, constitution) * 5 / 10; }
    /** "About 20-30% of your total": a quarter of the maximum. */
    static int heartStopperDamage(int maximum) { return Math.max(0, maximum) / 4; }
    /** Never lethal: at most down to one unit (10 LP). */
    static int nonLethal(int hitpoints, int damage) { return Math.max(0, Math.min(damage, hitpoints - 1)); }

    private static void lower(Player p, int amount, int... skills) {
        for (int skill : skills) p.getSkills().set(skill, Math.max(0, p.getSkills().getLevel(skill) - amount));
    }
    private static void hurt(Player p, int damage) {
        int dealt = nonLethal(p.getHitpoints(), damage);
        if (dealt <= 0) return;
        p.setHitpoints(p.getHitpoints() - dealt);
        p.getNextHits().add(new Hit(p, dealt, Hit.HitLook.REGULAR_DAMAGE));
        p.addHitBars();
        p.refreshHitPoints();
    }

    // ================================================================================================ the card
    /**
     * APPROXIMATED: the card's Read list (wiki image "Barcrawl card interface") is not in the 950 cache (no interface or
     * client script carries its text), so the card is shown in the chatbox item box with the card's own model: each bar,
     * where it is, its drink and whether it is signed.
     */
    static List<Step> card(int flags) {
        List<Step> out = new ArrayList<>();
        int[][] pages = {{0, 1, 2}, {3, 4, 5}, {6, 7}, {8, 9}};
        for (int[] page : pages) {
            StringBuilder text = new StringBuilder();
            for (int bar : page) {
                if (text.length() > 0) text.append("<br>");
                text.append(BAR_NAMES[bar]).append(" (").append(PLACES[bar]).append("): ").append(DRINKS[bar])
                        .append(Native950QBarCrawl.signed(flags, bar) ? " - signed" : " - not signed");
            }
            out.add(item(Native950QBarCrawl.CARD, text.toString()));
        }
        return out;
    }

    // ================================================================================================ cache
    static void verify() {
        String[] names = {"Bartender", "Bartender", "Blurberry", "Bartender", "Bartender", "Bartender", null, "Bartender", "Zembo", "Bartender"};
        for (int bar = 0; bar < COUNT; bar++) for (int id : SERVERS[bar]) {
            String name = bar == RISING_SUN ? (id == EMILY ? "Emily" : id == KAYLEE ? "Kaylee" : "Tina") : names[bar];
            Native950QBarCrawl.npc(id, name);
        }
        Native950QBarCrawl.npc(GRAND_TREE_BARMAN, "Barman");
        int total = 0;
        for (int price : PRICES) total += price;
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(Native950QBarCrawl.KEY);
        if (total != 208 || q == null || q.number(949, -1) != total || q.number(887, -1) != Native950QBarCrawl.COINS)
            throw new IllegalStateException("Bar Crawl drink prices no longer add up to the cache's 208 coins");
    }
}
