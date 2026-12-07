package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/**
 * QUICKWINS powerbursts on the paired 950 cache: 24 dose identities + vial, the Drink route's dose chain and
 * vial return, the shared two-minute cooldown (debuff struct 920 verified by the buff bar), and each effect's
 * hook: vitality doubles then halves life points after 10 ticks, acceleration resets and caps Surge/Dive/Bladed
 * Dive, sorcery doubles one craft, feats zeroes special cost, masterstroke x10 four swings, opportunity doubles
 * the rockertunity multiplier. No listener, no save writes.
 */
public final class Native950PowerburstsAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { new Fixture().check(); return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: powerbursts - 24 cache dose identities and the powerburst vial; dose chain and vial return; 2-minute shared "
                + "cooldown (struct 920 on the debuff side); vitality x2 then halved after 10 ticks; acceleration resets and 2-tick "
                + "Surge/Dive/Bladed Dive; sorcery doubles one craft then dissipates; feats free specials; masterstroke x10 for 4 swings; "
                + "opportunity x2 rockertunity");
    }

    private static final class Fixture {
        final com.rs.network.modern.Native950GameTransport transport = new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p = Player.createNative950("powerburst-probe", new WorldTile(3235, 3295, 0), channel);

        Fixture() {
            p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, 1); World.updateEntityRegion(p);
            p.loadMapRegions(); p.setClientHasLoadedMapRegion(); p.resetMasks();
            Native950Containers containers = new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>()).withLegacyDrops());
            Native950Skilling.attach(p, containers);
        }

        void check() {
            Native950Powerbursts.verifyCacheBindings();
            Native950BuffBar.verifyCacheBindings();
            require(Native950BuffBar.driven(920) && Native950BuffBar.side(920) == Native950BuffBar.SIDE_DEBUFF, "Cooldown on the debuff side");
            require(Native950Powerbursts.families().size() == 6, "Six powerburst families");
            doses(); vitality(); acceleration(); sorcery(); feats(); masterstroke(); opportunity();
        }

        void doses() {
            give(49063);
            require(Native950Powerbursts.drink(p, 0, 49063) == null, "Sorcery (4) drinks");
            require(p.getInventory().getItem(0).getId() == 49065, "Leaves sorcery (3)");
            String refused = Native950Powerbursts.drink(p, 0, 49065);
            require(refused != null && refused.contains("another powerburst"), "Shared cooldown refuses: " + refused);
            require(Native950Powerbursts.cooldownRemainingMs(p) > 119_000, "Two-minute cooldown");
            p.getInventory().getItems().set(0, new com.rs.game.item.Item(49069, 1));
            ready();
            require(Native950Powerbursts.drink(p, 0, 49069) == null && p.getInventory().getItem(0).getId() == Native950Powerbursts.VIAL,
                    "Last dose leaves a powerburst vial");
            clearSlot();
        }

        void vitality() {
            ready(); level(Skills.HITPOINTS, 90);
            int base = p.getMaxHitpoints(); p.setHitpoints(base - 100);
            int before = p.getHitpoints();
            give(49095);
            require(Native950Powerbursts.drink(p, 0, 49095) == null, "Vitality drinks");
            require(p.getMaxHitpoints() == base * 2 && p.getHitpoints() == before * 2, "Current and max LP doubled: " + p.getHitpoints() + "/" + p.getMaxHitpoints());
            for (int i = 0; i < 12; i++) WorldTasksManager.processTasks();
            require(p.getMaxHitpoints() == base && p.getHitpoints() == before, "Halved after 10 ticks: " + p.getHitpoints() + "/" + p.getMaxHitpoints());
            clearSlot();
        }

        void acceleration() {
            ready();
            Native950OffensiveAbilities.setCooldown(p, Native950MeleeAbilityExpansion.DIVE, 34);
            give(49055);
            require(Native950Powerbursts.drink(p, 0, 49055) == null, "Acceleration drinks");
            require(Native950OffensiveAbilities.remaining(p, Native950MeleeAbilityExpansion.DIVE) == 0, "Dive cooldown reset");
            Native950OffensiveAbilities.setCooldown(p, Native950MeleeAbilityExpansion.BLADED, 34);
            require(Native950OffensiveAbilities.remaining(p, Native950MeleeAbilityExpansion.BLADED) <= 2, "Bladed Dive held at 2 ticks");
            Native950AbilityBook.Ability surge = Native950AbilityBook.byRow(Native950AbilityBook.MAGIC, 2);
            require("Surge".equals(surge.name), "Magic row 2 is Surge");
            require(Native950Powerbursts.abilityCooldown(p, surge, 34) == 2, "Surge held at 2 ticks");
            require(Native950Powerbursts.abilityCooldown(p, Native950MeleeAbilityExpansion.BLADED, 1) == 1, "Shorter cooldowns unchanged");
            clearSlot();
        }

        void sorcery() {
            ready(); give(49063);
            require(Native950Powerbursts.drink(p, 0, 49063) == null, "Sorcery drinks");
            require(Native950Powerbursts.sorcery(p, 56) == 112, "One craft doubled");
            require(Native950Powerbursts.sorcery(p, 56) == 56, "Dissipates after crafting");
            clearSlot();
        }

        void feats() {
            ready();
            require(Native950Powerbursts.specialCost(p, 12) == 12, "Specials cost points without feats");
            give(49071);
            require(Native950Powerbursts.drink(p, 0, 49071) == null, "Feats drinks");
            require(Native950Powerbursts.specialCost(p, 12) == 0, "Specials free during feats");
            clearSlot();
        }

        void masterstroke() {
            ready(); give(49087);
            require(Native950Powerbursts.drink(p, 0, 49087) == null, "Masterstroke drinks");
            for (int i = 0; i < 4; i++) require(Native950Powerbursts.masterstroke(p, 11) == 110, "Swing " + (i + 1) + " x10");
            require(Native950Powerbursts.masterstroke(p, 11) == 11, "Fifth swing ordinary");
            clearSlot();
        }

        void opportunity() {
            ready();
            require(Native950Powerbursts.opportunity(p, 3) == 3, "Ordinary rockertunity");
            give(50880);
            require(Native950Powerbursts.drink(p, 0, 50880) == null, "Opportunity drinks");
            require(Native950Powerbursts.opportunity(p, 3) == 6 && Native950Powerbursts.opportunity(p, 0) == 0, "Rockertunity doubled");
            clearSlot();
        }

        void ready() { Native950Powerbursts.state(p).cooldownUntil = 0; p.addPotDelay(-100_000); }
        void give(int id) { p.getInventory().getItems().set(0, new com.rs.game.item.Item(id, 1)); }
        void clearSlot() { p.getInventory().getItems().set(0, null); }
        void level(int skill, int level) { p.getSkills().setLevelWithoutRefresh(skill, level); p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); }
    }
    static void require(boolean ok, String what) { if (!ok) throw new IllegalStateException("FAIL: " + what); }
}
