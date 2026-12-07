package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Prayer;
import com.rs.game.player.controllers.Controller;

import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Actual-cache acceptance for the codex unlock route added in round 2. Every unlock here starts
 * as a real encrypted backpack "Read" click put through {@code Native950Interactions}, and every
 * praesul choice is a real encrypted options response on 1188, so the whole path from the wire to
 * the persisted flag is exercised rather than the helper being called directly.
 *
 * <p>Cache evidence for the three items and their "Read" option is in
 * {@code reports/r2-prayers2-2026-09-21.md} section 5; the raw definitions are SHA-256 pinned in
 * {@code resources/native950/prayers-r2-950.properties}.
 *
 * <p>What is proved: the one-prayer codices unlock on the click, the praesul codex opens the
 * wiki's three-way choice, the exchange is atomic (a vetoed deletion, a changed slot and a stale
 * second answer never unlock a prayer or consume a second codex), an already-learned prayer is
 * refused without consuming, and the unlock reaches feature tag 17's codex byte.
 */
public final class Native950PrayerCodexAcceptance {

    private static int checks, inputs;

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950PrayerCodexAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " codex checks, " + inputs + " encrypted inputs; the three codex"
                + " items unlock exactly the prayers the wiki's reading table lists, atomically, and the unlock"
                + " survives into feature tag 17's codex byte.");
        System.out.println("LIMIT: no client rendering. Ruination is deliberately not offered by reading the"
                + " praesul codex (the wiki hands it to Selene in the City of Um, which is NPC content this pass"
                + " does not add), and only the first three unlocks have a verified client varbit. Activating an"
                + " unlocked codex prayer from the prayer window is not driven here; Native950PrayerBookAcceptance"
                + " proves the locked refusal on the same window.");
    }

    private static void run() throws Exception {
        require(Native950PrayerPins.verify(), "Round-2 prayer pins failed: " + Native950PrayerPins.problem());
        require(Native950PrayerCodex.verifyCacheBindings(),
                "Codex bindings failed: " + Native950PrayerCodex.problem());
        check("39584, 57156 and 57544 still hash to their pins and still carry \"Read\" in inventory option 1");

        Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture();
        try {
            Player player = f.player;
            Prayer prayer = player.getPrayer();
            require(player.getRights() != 2, "A rights-2 character is given every codex prayer, so this fixture"
                    + " would prove nothing");
            for (int index = 0; index < Prayer.CODEX_COUNT; index++)
                require(!prayer.hasCodexPrayer(index), "A fresh character already has codex prayer " + index);
            check("a fresh native character has none of the six codex prayers");

            singleCodex(f, prayer, Native950PrayerCodex.DIVINE_RAGE_CODEX, Native950PrayerCodex.DIVINE_RAGE, "Divine Rage");
            singleCodex(f, prayer, Native950PrayerCodex.ECLIPSED_SOUL_CODEX, Native950PrayerCodex.ECLIPSED_SOUL, "Eclipsed Soul");
            praesul(f, prayer);
            atomicity(f, prayer);
            persistence(player, prayer);
        } finally {
            f.close();
        }
    }

    /** A one-prayer codex: the click alone unlocks it, consumes exactly one, and never a second. */
    private static void singleCodex(Native950ProductionThirdPassAcceptance.Fixture f, Prayer prayer,
            int itemId, int index, String name) {
        f.clear();
        f.give(itemId, 2);
        read(f, itemId);
        require(prayer.hasCodexPrayer(index), "Reading the " + name + " codex did not unlock the prayer");
        require(f.amount(itemId) == 1, "Reading the " + name + " codex consumed " + (2 - f.amount(itemId)) + " codices");
        require(!f.player.getDialogueManager().hasDialogue(), "A one-prayer codex opened a choice");
        check("an encrypted \"Read\" on " + itemId + " unlocks " + name + " and consumes exactly one codex");

        read(f, itemId);
        require(f.amount(itemId) == 1, "Reading a second " + name + " codex consumed it although the prayer was known");
        check("a second " + name + " codex is refused without being consumed");
    }

    /** The praesul codex: the wiki's three-way choice, a stale answer and an already-learned pick. */
    private static void praesul(Native950ProductionThirdPassAcceptance.Fixture f, Prayer prayer) {
        int codex = Native950PrayerCodex.PRAESUL_CODEX;
        f.clear();
        f.give(codex, 2);

        // Declining leaves the codex alone.
        read(f, codex);
        require(f.player.getNative950Dialogues().interfaceId() == 1188,
                "The praesul codex did not open an options dialogue, got "
                        + f.player.getNative950Dialogues().interfaceId());
        answer(f, 4);
        require(f.amount(codex) == 2 && !prayer.hasCodexPrayer(Native950PrayerCodex.MALEVOLENCE),
                "\"Nothing for now.\" consumed a codex or unlocked a curse");
        check("the praesul codex opens the three-way choice on 1188 and declining consumes nothing");

        // Malevolence, then a stale second answer on the finished dialogue.
        read(f, codex);
        answer(f, 1);
        require(prayer.hasCodexPrayer(Native950PrayerCodex.MALEVOLENCE), "Malevolence was not unlocked");
        require(f.amount(codex) == 1, "Unlocking Malevolence consumed " + (2 - f.amount(codex)) + " codices");
        answer(f, 1);
        require(f.amount(codex) == 1, "A stale second answer consumed another codex");
        check("choosing Malevolence unlocks it for exactly one codex, and a repeated answer consumes no second one");

        // The same choice again is refused by name, without consuming.
        read(f, codex);
        answer(f, 1);
        require(f.amount(codex) == 1, "Re-picking an already-learned curse consumed a codex");
        check("re-picking an already-learned curse is refused without consuming the codex");

        // Ruination is not on the reading table, so only three options can ever unlock anything.
        read(f, codex);
        answer(f, 2);
        require(prayer.hasCodexPrayer(Native950PrayerCodex.DESOLATION) && f.amount(codex) == 0,
                "Choosing Desolation did not unlock it for exactly one codex");
        require(!prayer.hasCodexPrayer(Native950PrayerCodex.RUINATION),
                "Reading the codex unlocked Ruination, which the wiki gives only through Selene");
        check("Desolation unlocks from the same choice and Ruination stays locked (Selene, not the item)");
    }

    /** Nothing unlocks unless a codex was actually taken out of the backpack. */
    private static void atomicity(Native950ProductionThirdPassAcceptance.Fixture f, Prayer prayer) {
        int codex = Native950PrayerCodex.PRAESUL_CODEX;
        int index = Native950PrayerCodex.AFFLICTION;

        // A controller that refuses the deletion.
        f.clear();
        f.give(codex, 1);
        read(f, codex);
        f.player.getControlerManager().startControler(new Controller() {
            @Override public void start() { }
            @Override public boolean canDeleteInventoryItem(int id, int amount) { return false; }
        });
        answer(f, 3);
        f.player.getControlerManager().forceStop();
        require(!prayer.hasCodexPrayer(index) && f.amount(codex) == 1,
                "A vetoed deletion unlocked Affliction or lost the codex");
        check("a controller that refuses the deletion leaves the prayer locked and the codex in the backpack");

        // The slot holds something else by the time the answer arrives.
        read(f, codex);
        int slot = f.slot(codex);
        Item swapped = new Item(995, 5);
        f.player.getInventory().items.set(slot, swapped);
        answer(f, 3);
        require(!prayer.hasCodexPrayer(index), "A changed slot still unlocked Affliction");
        require(f.player.getInventory().getItem(slot) == swapped, "The substituted item was consumed");
        check("a slot that no longer holds the codex unlocks nothing and consumes nothing");

        // Put it back and finish the exchange properly.
        f.player.getInventory().items.set(slot, new Item(codex, 1));
        read(f, codex);
        answer(f, 3);
        require(prayer.hasCodexPrayer(index) && f.amount(codex) == 0,
                "The restored codex did not unlock Affliction for exactly one codex");
        check("with the codex back in its slot the same answer unlocks Affliction and takes the codex");
    }

    /** Feature tag 17 carries the unlocks, and decode reads them back. */
    private static void persistence(Player player, Prayer prayer) {
        byte[] saved = Native950FeatureState.stored(player).get(Native950QuickPrayers.TAG);
        require(saved != null && saved.length >= 6, "Feature tag 17 holds "
                + (saved == null ? "nothing" : saved.length + " bytes") + " after five unlocks");
        require((saved[0] & 255) == Native950QuickPrayers.VERSION, "Tag 17 was not written at layout version 2");
        int expected = (1 << Native950PrayerCodex.MALEVOLENCE) | (1 << Native950PrayerCodex.DESOLATION)
                | (1 << Native950PrayerCodex.AFFLICTION) | (1 << Native950PrayerCodex.ECLIPSED_SOUL)
                | (1 << Native950PrayerCodex.DIVINE_RAGE);
        require((saved[saved.length - 1] & 255) == expected,
                "Tag 17's codex byte is 0x" + Integer.toHexString(saved[saved.length - 1] & 255)
                        + ", expected 0x" + Integer.toHexString(expected));
        require(Native950QuickPrayers.decode(saved).codex == expected, "decode did not read the codex byte back");
        require(!prayer.hasCodexPrayer(Native950PrayerCodex.RUINATION)
                        && (expected & 1 << Native950PrayerCodex.RUINATION) == 0,
                "Ruination reached the saved codex byte");
        check("feature tag 17's trailing codex byte carries the five unlocked codex prayers and decodes back");
    }

    // ------------------------------------------------------------------ encrypted input helpers

    /** A real encrypted backpack option-1 ("Read") click on the first slot holding {@code itemId}. */
    private static void read(Native950ProductionThirdPassAcceptance.Fixture f, int itemId) {
        f.button(itemId, 1);
        inputs++;
        f.run(2);
    }

    /** A real encrypted options response; {@code option} is one-based, as the dialogue numbers them. */
    private static void answer(Native950ProductionThirdPassAcceptance.Fixture f, int option) {
        f.response(1188, 8 + 5 * (option - 1));
        inputs++;
        f.run(2);
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean condition, String why) { if (!condition) throw new AssertionError(why); }

    private Native950PrayerCodexAcceptance() { }
}
