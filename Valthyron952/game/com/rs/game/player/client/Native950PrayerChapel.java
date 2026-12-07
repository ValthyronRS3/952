package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;

/**
 * SKILLS11P2 prayer: the Fort Forinthry Chapel (RS3 wiki "Chapel", "Template:Chapel tiers", "Altar (Fort Forinthry)",
 * "Chapel Burner" and their transcripts, fetched 29 Sep 2026).
 *
 * <ul>
 * <li>The altar is the multi-loc parent 124893 (3332,3560, varbit 52503 = the chapel site varbit Construction publishes);
 *     {@link Native950PrayerAltars} resolves it to the tier-1/2/3 child from Construction's saved fort state (0 = unbuilt
 *     planks: no altar, nothing offered). Offering is "200% experience ... tier 1", "increased to 250%" at tier 2 and
 *     "300%" at tier 3; the rows carry those percentages. Bones and ashes are offered from separate options ("Offer Bones",
 *     "Offer Ashes": "offering bones or ashes will only automatically offer items of the same type").</li>
 * <li>Chapel Burners (parent 124894 at 3331,3563 and 3331,3559): "Burn Herbs" adds clean herbs (noted too). Each herb adds
 *     15/18/21 seconds by the ADDING player's chapel tier; "The same timer is shared between the two burners and can stack
 *     up to 168 hours"; "All players on the same world jointly share the timer". While lit, an offering is saved with a
 *     3/6/10% chance by the OFFERING player's tier ("Divine intervention saves your offering.").</li>
 * <li>Tier 3 adds "Prayer book swap" (option "Swap Prayers"): it recharges Prayer points, then asks to change books.</li>
 * </ul>
 *
 * <p>APPROX (wiki silent): the world timer is held in memory (a server restart clears it, as a retail world reset would
 * not); the herb confirmation for noted stacks is not asked (all carried clean herbs are burnt); the "[time]" in the
 * burner messages is written as hours/minutes/seconds.
 */
public final class Native950PrayerChapel {
    private Native950PrayerChapel() { }

    public static final int ALTAR_PARENT = 124893, BURNER_PARENT = 124894, VARBIT = 52503;
    /** transforms[value] of 124894 (value = chapel tier, or the tier-3 decor 3-9); index 0 is a rock (unbuilt). */
    static final int[] BURNER_CHILDREN = { -1, 112129, 112130, 112131, 112132, 112133, 112134, 112135, 127731, 131054 };
    /** "3% / 6% / 10% chance to save offerings at the altar" (Template:Chapel tiers), index = offering player's tier. */
    public static final int[] SAVE_PERCENT = { 0, 3, 6, 10 };
    /** "Chapel Burners last for 15 / 18 / 21 seconds" per herb, index = the adding player's tier. */
    public static final int[] SECONDS_PER_HERB = { 0, 15, 18, 21 };
    /** "can stack up to 168 hours (a full week)". */
    public static final long MAX_MILLIS = 168L * 3600L * 1000L;
    /** Clean herbs (unnoted; the noted form is certId), verified by name in dumps/items.txt (2721). */
    static final int[] HERBS = { 249, 253, 251, 255, 257, 2998, 12172, 259, 14854, 261, 263, 37953, 3000, 265, 2481, 267,
            269, 48211, 21624 };
    static final String SAVED = "Divine intervention saves your offering.", ACCEPTED = "The gods accept your offering.";

    /** World-shared burner timer (epoch millis). */
    private static volatile long burningUntil;
    /** Test seams: RNG and clock. */
    static DoubleSupplier roll = () -> ThreadLocalRandom.current().nextDouble();
    static LongSupplier clock = System::currentTimeMillis;

    // ------------------------------------------------------------------ tiers

    public static int tier(Player p) { return p == null ? 0 : Native950PrayerAltars.fortTier(p, "chapel"); }

    public static long burningMillis() { return Math.max(0L, burningUntil - clock.getAsLong()); }
    public static boolean lit() { return burningMillis() > 0; }
    static void resetBurners() { burningUntil = 0L; }

    /** The offering-save roll at a chapel altar: only while the burners are lit, at the offering player's tier. */
    public static boolean saves(Player p, Native950PrayerAltars.Altar altar) {
        if (altar == null || altar.chapelTier <= 0 || !lit()) return false;
        int percent = SAVE_PERCENT[Math.max(0, Math.min(3, tier(p)))];
        return percent > 0 && roll.getAsDouble() * 100.0 < percent;
    }

    // ------------------------------------------------------------------ burners

    static int burnerChild(Player p, WorldObject o) {
        if (o == null || o.getId() != BURNER_PARENT || p == null) return -1;
        ObjectDefinitions parent = o.getDefinitions();
        if (!parent.loaded || parent.transforms == null || parent.transforms.length != BURNER_CHILDREN.length + 1
                || parent.configFileId != VARBIT || !Native950PrayerAssets.pin("object", BURNER_PARENT)
                || !Native950PrayerAssets.pin("varbit", VARBIT)) return -1;
        int tier = tier(p), value;
        if (tier <= 0) return -1;
        if (tier < 3) value = tier;
        else {
            int decor;
            try { decor = p.getVarsManager().getBitValue(VARBIT); } catch (RuntimeException unavailable) { decor = 0; }
            value = decor >= 3 && decor < BURNER_CHILDREN.length ? decor : 3;
        }
        int child = BURNER_CHILDREN[value];
        return parent.transforms[value] == child && Native950PrayerAssets.pin("object", child) ? child : -1;
    }

    public static boolean isBurner(Player p, WorldObject o) { return burnerChild(p, o) >= 0; }

    /** The client clicks the drawn burner child while the scene holds the parent. */
    public static boolean matches(WorldObject base, int clickedId, Player p) {
        return base != null && base.getId() == BURNER_PARENT && burnerChild(p, base) == clickedId;
    }

    // ------------------------------------------------------------------ routing

    /** True for the chapel options this class owns: burner Burn Herbs/Inspect, altar Offer Bones/Offer Ashes/Swap Prayers. */
    public static boolean handles(Player p, WorldObject o, int option) {
        if (isBurner(p, o)) return option == 1 || option == 2;
        Native950PrayerAltars.Altar altar = Native950PrayerAltars.altar(p, o);
        if (altar == null || altar.chapelTier <= 0) return false;
        return option == altar.offerOption || option == altar.ashOption || (altar.swapOption > 0 && option == altar.swapOption);
    }

    public static void use(Player p, WorldObject o, int option) {
        if (isBurner(p, o)) {
            if (!Native950Mining.current(o) || !Native950Mining.inReach(p, o)) return;
            if (option == 1) burnHerbs(p); else inspect(p);
            return;
        }
        Native950PrayerAltars.Altar altar = Native950PrayerAltars.altar(p, o);
        if (altar == null) return;
        if (altar.swapOption > 0 && option == altar.swapOption) { swap(p, o); return; }
        boolean ashes = option == altar.ashOption;
        List<Native950ProductionMenu.Choice> choices = Native950Prayer.choices(p, o, ashes ? 2 : 1);
        if (choices.isEmpty()) return;
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu != null) menu.openChoices(ashes ? "Offer ashes" : "Offer bones", choices);
    }

    static boolean herb(int id) {
        for (int h : HERBS) if (h == id) return true;
        return false;
    }

    /** Unnoted base id of a carried clean herb (noted or not), or -1. */
    static int herbBase(Item item) {
        if (item == null) return -1;
        if (herb(item.getId())) return item.getId();
        for (int h : HERBS) {
            com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(h);
            if (d != null && d.certId > 0 && d.certId == item.getId()) return h;
        }
        return -1;
    }

    /** "You add some herbs to the burner. All the herbs in the burner will last for another [time]." (transcript) */
    public static int burnHerbs(Player p) {
        int tier = tier(p);
        if (tier <= 0) return 0;
        List<Item> burnt = new ArrayList<>();
        int count = 0;
        for (Item held : p.getInventory().items.getItems()) {
            if (held == null || herbBase(held) < 0) continue;
            boolean merged = false;
            for (Item b : burnt) if (b.getId() == held.getId()) { b.setAmount(b.getAmount() + held.getAmount()); merged = true; }
            if (!merged) burnt.add(new Item(held.getId(), held.getAmount()));
            count += held.getAmount();
        }
        if (count == 0) { p.sendMessage("You have no herbs to burn."); return 0; }
        if (!Native950Skilling.exchange(p, burnt.toArray(new Item[0]), new Item[0])) return 0;
        long now = clock.getAsLong();
        long base = Math.max(now, burningUntil);
        burningUntil = Math.min(now + MAX_MILLIS, base + (long) count * SECONDS_PER_HERB[tier] * 1000L);
        p.setNextAnimation(new Animation(827)); // APPROX: the bury/drop crouch the tree already pins (wiki names no animation)
        p.sendMessage("You add some herbs to the burner. All the herbs in the burner will last for another "
                + duration(burningMillis()) + ".");
        return count;
    }

    public static void inspect(Player p) {
        long left = burningMillis();
        p.sendMessage(left <= 0 ? "There are currently no herbs burning in the burners."
                : "There are herbs burning in the burners. They will last for another " + duration(left) + ".");
    }

    static String duration(long millis) {
        long s = (millis + 999) / 1000, h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        StringBuilder b = new StringBuilder();
        if (h > 0) b.append(h).append(h == 1 ? " hour" : " hours");
        if (m > 0) b.append(b.length() > 0 ? ", " : "").append(m).append(m == 1 ? " minute" : " minutes");
        if (sec > 0 || b.length() == 0) b.append(b.length() > 0 ? ", " : "").append(sec).append(sec == 1 ? " second" : " seconds");
        return b.toString();
    }

    // ------------------------------------------------------------------ Swap Prayers (tier 3)

    static final String TO_CURSES = "The altar fills your head with dark thoughts, purging the prayers from your memory and leaving only curses in their place.";
    static final String TO_PRAYERS = "The altar eases its grip on your mind. The curses slip from your memory and you recall the prayers you used to know.";

    /** Transcript "Swap Prayers": recharge first ("You boost your Prayer points." / "You already have full Prayer points."), then ask. */
    static void swap(Player p, WorldObject o) {
        if (!Native950Prayer.inReach(p, o)) return;
        int maximum = p.getSkills().getLevelForXp(Skills.PRAYER) * 10;
        if (p.getPrayer().getPrayerpoints() >= maximum) p.sendMessage("You already have full Prayer points.");
        else {
            p.setNextAnimation(new Animation(645));
            p.getPrayer().setPrayerpoints(maximum); p.getPrayer().refreshPrayerPoints();
            p.sendMessage("You boost your Prayer points.");
        }
        final boolean curses = p.getPrayer().isAncientCurses();
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        choices.add(new Native950ProductionMenu.Choice(curses ? "Yes, replace my curses with prayers." : "Yes, replace my prayers with curses.",
                () -> swapBook(p, !curses)));
        choices.add(new Native950ProductionMenu.Choice("Never mind.", () -> { }));
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu != null) menu.openChoices(curses ? "Change from curses to prayers?" : "Change from prayers to curses?", choices);
    }

    /** Curses need The Temple at Senntisten (wiki "Ancient Curses"): enforced once that quest is native (standing rule). */
    public static boolean swapBook(Player p, boolean toCurses) {
        if (p.getPrayer().isAncientCurses() == toCurses) return false;
        if (toCurses) {
            String gate = Native950HousingPortals.questRefusal(p, "The Temple at Senntisten");
            if (gate != null) { p.sendMessage(gate); return false; }
        }
        p.getPrayer().setPrayerBook(toCurses);
        p.sendMessage(toCurses ? TO_CURSES : TO_PRAYERS);
        return true;
    }
}
