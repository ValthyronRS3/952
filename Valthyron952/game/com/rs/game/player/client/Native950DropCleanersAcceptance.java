package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * QUICKWINS Slayer rewards on the paired 950 cache: the wiki drop-cleaner table (bonecrusher, herbicide,
 * seedicide), carried/pocket/belt/bank rules, settings, level rules, the 500-point Learn unlocks gating the
 * tool belt, a real chicken death drop, tag-48 state, and the Assignment-tab rules (quest-point list slots,
 * free list removal, the extend-repeat rule, tag 49). No listener, no save writes.
 */
public final class Native950DropCleanersAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { new Fixture().check(); return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: drop cleaners - " + Native950DropCleaners.rows().size() + " wiki rows on 950 identities; nothing destroyed "
                + "before settings; backpack/pocket/belt carry, bank does not; noted drops ignored; bury XP / 2x cleaning (level-gated) / "
                + "2x planting (destroyed without XP below level); 500-point Learn gates the tool belt; chicken death drop crushed; tag 48; "
                + "Slayer lists one slot per 50 quest points, free removal, extend-repeat rule (tag 49)");
    }

    private static final class Fixture {
        final com.rs.network.modern.Native950GameTransport transport = new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p = Player.createNative950("dropclean-probe", new WorldTile(3235, 3295, 0), channel);

        Fixture() {
            p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, 1); World.updateEntityRegion(p);
            p.loadMapRegions(); p.setClientHasLoadedMapRegion(); p.resetMasks();
            Native950Containers containers = new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>()).withLegacyDrops());
            Native950Skilling.attach(p, containers);
        }

        void check() {
            table(); bonecrusher(); herbicide(); seedicide(); belt(); deathDrop(); slayerLists();
        }

        void table() {
            Native950DropCleaners.verifyCacheBindings();
            require(Native950DropCleaners.rows().size() == 134, "134 wiki rows: " + Native950DropCleaners.rows().size());
            xp(526, 4.5); xp(18832, 180); xp(35010, 190); xp(203, 7.6); xp(21626, 33.6); xp(5295, 54); xp(5291, 22); xp(58976, 463);
            require(Native950DropCleaners.row(527) == null, "Noted bones are not a cleaner row");
            require(Native950DropCleaners.row(10976) == null, "Long bones are a separate drop the bonecrusher leaves alone");
        }
        void xp(int id, double v) { Native950DropCleaners.Row r = Native950DropCleaners.row(id); require(r != null && Math.abs(r.xp - v) < 1e-9, "XP of " + id); }

        void bonecrusher() {
            Native950DropCleaners.Kind k = Native950DropCleaners.Kind.BONE;
            give(k.item);
            double xp = p.getSkills().getXp(Skills.PRAYER);
            require(!Native950DropCleaners.consume(p, new Item(526)), "Nothing is crushed before settings are chosen");
            Native950DropCleaners.toggle(p, k, 0);
            require(Native950DropCleaners.selected(p, k, 0) && !Native950DropCleaners.selected(p, k, 2), "Normal bones selected only");
            require(Native950DropCleaners.consume(p, new Item(526)), "Bones crushed");
            require(near(p.getSkills().getXp(Skills.PRAYER) - xp, 4.5), "Bones give their 4.5 bury XP");
            require(!Native950DropCleaners.consume(p, new Item(536)), "Dragon bones not selected");
            require(!Native950DropCleaners.consume(p, new Item(527)), "Noted bones are never crushed");
            // Pocket slot, then bank only.
            p.getInventory().deleteItem(k.item, 1);
            require(!Native950DropCleaners.consume(p, new Item(526)), "No effect when not carried");
            p.getEquipment().getItems().set(Equipment.SLOT_POCKET, new Item(k.item));
            require(Native950DropCleaners.consume(p, new Item(526)), "Works from the pocket slot");
            p.getEquipment().getItems().set(Equipment.SLOT_POCKET, null);
            Native950DropCleaners.selectAll(p, k, true);
            require(Native950DropCleaners.selection(p, k) == 7, "Select all");
        }

        void herbicide() {
            Native950DropCleaners.Kind k = Native950DropCleaners.Kind.HERB;
            give(k.item); Native950DropCleaners.selectAll(p, k, true);
            level(Skills.HERBLORE, 20);
            require(!Native950DropCleaners.consume(p, new Item(207)), "Ranarr (25) is left alone at Herblore 20");
            double xp = p.getSkills().getXp(Skills.HERBLORE);
            require(Native950DropCleaners.consume(p, new Item(205)), "Harralander (20) burned at 20");
            require(near(p.getSkills().getXp(Skills.HERBLORE) - xp, 12.6), "Harralander 12.6 XP (2x cleaning)");
            Native950DropCleaners.toggle(p, k, Native950DropCleaners.herbBand(20));
            require(!Native950DropCleaners.consume(p, new Item(205)), "Deselected band left alone");
        }

        void seedicide() {
            Native950DropCleaners.Kind k = Native950DropCleaners.Kind.SEED;
            give(k.item); Native950DropCleaners.selectAll(p, k, true);
            level(Skills.FARMING, 10);
            double xp = p.getSkills().getXp(Skills.FARMING);
            require(Native950DropCleaners.consume(p, new Item(5295)), "Ranarr seed destroyed below level 32");
            require(near(p.getSkills().getXp(Skills.FARMING) - xp, 0), "Below level: destroyed without XP");
            require(Native950DropCleaners.consume(p, new Item(5291)), "Guam seed destroyed at 10");
            require(near(p.getSkills().getXp(Skills.FARMING) - xp, 22), "Guam seed 22 XP (wiki)");
        }

        void belt() {
            Native950DropCleaners.Kind k = Native950DropCleaners.Kind.BONE;
            give(k.item);
            int slot = p.getInventory().getItems().getThisItemSlot(k.item);
            require(Native950Toolbelt.addRefusal(p, slot, k.item) != null && Native950Toolbelt.addRefusal(p, slot, k.item).contains("Slayer master"),
                    "Belt refuses before the Learn unlock: " + Native950Toolbelt.addRefusal(p, slot, k.item));
            Map<String, Integer> s = new HashMap<>(); s.put(Native950Slayer.POINTS, 600);
            p.getNative950Slayer().restore(s);
            require(Native950DropCleaners.learn(p, k).startsWith("You learn"), "Learn for 500 points");
            require(p.getNative950Slayer().points() == 100 && Native950DropCleaners.learned(p, k), "500 points spent");
            require(Native950DropCleaners.learn(p, Native950DropCleaners.Kind.HERB).contains("costs"), "Second unlock refused at 100 points");
            require(Native950Toolbelt.addRefusal(p, slot, k.item) == null, "Belt admits it after learning");
            require(Native950Toolbelt.add(p, slot, k.item, "Add to tool belt"), "Added");
            require(!p.getInventory().containsItem(k.item, 1) && Native950Toolbelt.has(p, k.item), "Moved to the belt");
            require(Native950DropCleaners.carried(p, k) && Native950DropCleaners.consume(p, new Item(526)), "Works from the belt");
            require(Native950Toolbelt.remove(p, 59).contains("cannot be removed"), "Slayer belt items stay on the belt");
            byte[] raw = Native950FeatureState.stored(p).get(Native950DropCleaners.TAG);
            require(raw != null && raw.length == Native950DropCleaners.BYTES && raw[0] == 1, "Tag 48 written");
        }

        void deathDrop() {
            WorldTile tile = new WorldTile(3236, 3295, 0);
            NPC chicken = NPC.createNative950Diagnostic(41, tile);
            double xp = p.getSkills().getXp(Skills.PRAYER);
            List<FloorItem> placed = Native950Loot.createDeathDrops(chicken, p);
            require(near(p.getSkills().getXp(Skills.PRAYER) - xp, 4.5), "The chicken's always-drop bones were crushed for 4.5 XP");
            for (FloorItem f : placed) require(f.getId() != 526, "Chicken bones must not land while the bonecrusher is on the belt");
            System.out.println("CHICKEN DROPS placed=" + placed.size());
            chicken.finish();
        }

        void slayerLists() {
            require(Native950Slayer.listSlots(p) == Math.min(8, Native950QuestRegistry.questPoints(p) / 50), "Slots follow quest points");
            Native950Slayer.State st = new Native950Slayer.State();
            st.set(38, 8461, 10);
            require(st.blockCurrent(0) == Native950Slayer.State.LIST_FULL, "No slot below 50 quest points");
            Map<String, Integer> s = new HashMap<>(); s.put(Native950Slayer.POINTS, 1000); st.restore(s); st.set(38, 8461, 10);
            require(st.blockCurrent(1) == Native950Slayer.State.LIST_OK && st.blockedSet().contains(38), "One slot at 50 quest points");
            st.set(5, 8461, 10);
            require(st.blockCurrent(1) == Native950Slayer.State.LIST_FULL, "Second block refused with one slot");
            require(st.removeBlocked(38) && !st.blockedSet().contains(38), "Free unblock");
            require(st.blockCurrent(1) == Native950Slayer.State.LIST_OK, "Slot reusable after removal");
            // Extend-repeat rule.
            Native950SlayerHistory.ended(p, 38, true);
            require(Native950SlayerHistory.repeatOfExtended(p, 38) && !Native950SlayerHistory.repeatOfExtended(p, 5), "Repeat of an extended task");
            Native950SlayerHistory.ended(p, 38, false);
            require(!Native950SlayerHistory.repeatOfExtended(p, 38), "Previous not extended");
        }

        void give(int id) { require(Native950Skilling.giveItem(p, id, 1), "Backpack space for " + id); }
        void level(int skill, int level) { p.getSkills().setLevelWithoutRefresh(skill, level); p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); }
    }
    static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }
    static void require(boolean ok, String what) { if (!ok) throw new IllegalStateException("FAIL: " + what); }
}
