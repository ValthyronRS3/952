package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.utils.Utils;
import io.netty.channel.embedded.EmbeddedChannel;

import java.io.File;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Actual-cache acceptance for the legacy death-item manager, not native combat death routing.
 *
 * <p>Native950MeleeCombat owns native death and does not call this manager. This program
 * exercises the legacy manager directly; passing it does not demonstrate native item loss,
 * reclaim routing or persistence. Two legacy gates return before any item is touched:
 *
 * <ol>
 * <li>{@code !player.heardDeathsWarning} - the player has not met Death yet;</li>
 * <li>{@code 72 - Utils.getHoursPlayed(creationDate) > 0} - the RS3 new-player free-death window.</li>
 * </ol>
 *
 * <p>Both are retail behaviour, so a fresh character keeping everything is correct, not missing.
 *
 * <p>The keep counts past those gates are checked against the RS3 wiki (Death (mechanic), section
 * "Reclaim costs", read 15 September 2026): "The player's three most valuable items are free to
 * retrieve. This can be increased to five items by active effects (... Protect Item prayer or
 * curse, Hoarding perk ...)", and for a skulled PvP death "all of the player's carried items and
 * worn equipment" drop.
 */
public final class Native950DeathAcceptance {
    private static int checks;

    /** Distinct death values so "three most valuable" is unambiguous. */
    private static final int[] LOOT = {1275, 1277, 1279, 1281, 1283};

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950DeathAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World world = Native950World.getInstance();
        world.execute(() -> {
            require(World.getPlayers().isEmpty(), "Fresh isolated JVM required");
            hydration();
            gates();
            keepCounts();
            return null;
        }).get(120, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        noStraySave();
        System.out.println("PASS: " + checks + " death checks; both retail grace gates hold, and past them the"
                + " three most valuable items are kept, four with Protect Item, none when skulled.");
        System.out.println("LIMIT: this drives DeathItemsManager directly. It does not verify Death's office"
                + " (now built as a real instanced room - see Native950DeathsOfficeAcceptance), the"
                + " gravestone UI, or the respawn tile. Degradation is applied at DEATH time from a"
                + " death-count percentage, which is NOT the wiki model - see the report.");
    }

    /**
     * The manager must exist at all.
     *
     * <p>LoginManager.init builds deathItemsManager for a 910 login; a native player never runs
     * that, so the field was null and Player.sendDeath threw a NullPointerException on the first
     * death - inside a WorldTask, so it was swallowed and the sequence stopped after the animation.
     * Dying therefore looked like a stub that kept every item, when handleDeath was never reached.
     * hydrateForNative950 now builds it, and this is the assertion that keeps it built.
     */
    private static void hydration() {
        try (Fixture f = new Fixture("death-hydration")) {
            require(f.player.deathItemsManager != null,
                    "A native player has no DeathItemsManager; sendDeath would throw");
            check("hydrateForNative950 builds the death manager");
        }
    }

    /** Neither gate may be crossed by accident: both keep every item. */
    private static void gates() {
        try (Fixture f = new Fixture("death-gate-a")) {
            fill(f.player);
            f.player.heardDeathsWarning = false;
            f.player.setCreationDate(Utils.currentTimeMillis() - hours(200));
            f.player.deathItemsManager.handleDeath();
            require(carried(f.player) == LOOT.length,
                    "A player who has not met Death lost items: " + carried(f.player) + " of " + LOOT.length);
            require(f.player.deathItemsManager.getItemCount() == 0, "Death took items before the warning");
            check("gate 1: a player who has not met Death keeps everything");
        }
        try (Fixture f = new Fixture("death-gate-b")) {
            fill(f.player);
            f.player.heardDeathsWarning = true;
            f.player.setCreationDate(Utils.currentTimeMillis());   // brand new: inside the 72 hours
            f.player.deathItemsManager.handleDeath();
            require(carried(f.player) == LOOT.length,
                    "A player inside the free-death window lost items: " + carried(f.player));
            require(f.player.deathItemsManager.getItemCount() == 0, "Death took items during free deaths");
            check("gate 2: the 72-hour free-death window keeps everything");
        }
    }

    /** Past both gates, the wiki's keep counts apply. */
    private static void keepCounts() {
        // Ordinary death: the three most valuable are returned, the rest are held by Death.
        try (Fixture f = new Fixture("death-keep-3")) {
            past(f.player);
            fill(f.player);
            f.player.deathItemsManager.handleDeath();
            require(carried(f.player) == 3, "Expected 3 items kept, found " + carried(f.player));
            require(f.player.deathItemsManager.getItemCount() == LOOT.length - 3,
                    "Death should hold " + (LOOT.length - 3) + ", holds "
                            + f.player.deathItemsManager.getItemCount());
            check("past both gates: the three most valuable items are kept, the rest go to Death");

            // And they are the MOST VALUABLE three, by the definition's own death value.
            int worst = Integer.MAX_VALUE;
            for (int id : LOOT) {
                if (f.player.getInventory().containsItem(id, 1)) continue;
                worst = Math.min(worst, deathValue(id));
            }
            int keptLowest = Integer.MAX_VALUE;
            for (int id : LOOT)
                if (f.player.getInventory().containsItem(id, 1)) keptLowest = Math.min(keptLowest, deathValue(id));
            require(keptLowest >= worst, "A cheaper item was kept over a dearer one");
            check("the kept items are the dearest by the definition's own death value");
        }

        // Protect Item raises it to four, which the wiki caps at five with the Hoarding perk too.
        try (Fixture f = new Fixture("death-keep-4")) {
            past(f.player);
            fill(f.player);
            // Protect Item is prayer 9 on the normal book (Prayer.isProtectingItem), so the probe
            // turns the real prayer on rather than faking the flag.
            f.player.getSkills().setXp(com.rs.game.player.Skills.PRAYER,
                    com.rs.game.player.Skills.getXPForLevel(com.rs.game.player.Skills.PRAYER, 99));
            f.player.getSkills().set(com.rs.game.player.Skills.PRAYER, 99);
            f.player.getPrayer().setPrayerpoints(990);
            f.player.getPrayer().switchPrayer(9, false);
            require(f.player.getPrayer().isProtectingItem(), "The probe did not activate Protect Item");
            f.player.deathItemsManager.handleDeath();
            require(carried(f.player) == 4, "Protect Item should keep 4, kept " + carried(f.player));
            check("Protect Item keeps a fourth item");
        }

        // A skulled death keeps nothing at all.
        try (Fixture f = new Fixture("death-keep-0")) {
            past(f.player);
            fill(f.player);
            f.player.setSkullId(0);
            f.player.setSkullDelay(100);   // hasSkull() is skullDelay > 0
            require(f.player.hasSkull(), "The probe did not take a skull");
            f.player.deathItemsManager.handleDeath();
            require(carried(f.player) == 0, "A skulled death kept " + carried(f.player) + " items");
            require(f.player.deathItemsManager.getItemCount() == LOOT.length,
                    "Death should hold every item after a skulled death");
            check("a skulled death keeps nothing");
        }
    }

    /** Past both retail grace gates. */
    private static void past(Player player) {
        player.heardDeathsWarning = true;
        player.setCreationDate(Utils.currentTimeMillis() - hours(200));
    }

    private static void fill(Player player) {
        for (int id : LOOT) player.getInventory().addItem(new Item(id, 1));
    }

    private static int carried(Player player) {
        int held = 0;
        for (int id : LOOT) if (player.getInventory().containsItem(id, 1)) held++;
        return held;
    }

    private static int deathValue(int id) {
        return com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(id).getDeathValue();
    }

    private static long hours(int count) { return count * 3600L * 1000L; }

    /**
     * handleDeath asks the service provider to save the character. A probe must not leave an account
     * file behind, so any that appeared is removed and its absence asserted.
     */
    private static void noStraySave() {
        String[] probes = {"death-hydration", "death-gate-a", "death-gate-b", "death-keep-3", "death-keep-4", "death-keep-0"};
        for (String probe : probes) {
            File file = new File("data/playersaves/characters/" + probe + ".p");
            if (file.exists() && !file.delete())
                throw new IllegalStateException("Could not remove the probe save " + file);
            require(!file.exists(), "A probe account file survived: " + file);
        }
        check("no probe account file was left behind");
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static final class Fixture implements AutoCloseable {
        final EmbeddedChannel channel = new EmbeddedChannel();
        final Player player;
        Fixture(String name) {
            player = Player.createNative950(name, new WorldTile(3222, 3218, 0), channel);
            player.setActive(true); Native950World.installVarpSink(player);
            World.addNative950Player(player, 1); World.updateEntityRegion(player);
            player.loadMapRegions(); player.setClientHasLoadedMapRegion();
            // The death path degrades charges, and ChargesManagerNew is one of the 910 managers the
            // session hydrates through Native950Interactions rather than hydrateForNative950. A bare
            // probe has no session, so it calls the same helper production does.
            Native950Interactions.ensureLegacyFields(player);
        }
        public void close() { World.removeNative950Player(player); channel.finishAndReleaseAll(); }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
