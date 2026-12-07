package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11 slayer: ring of slaying teleports and the Slayer cape's master teleports.
 *
 * <ul>
 *   <li>[[Ring of slaying]] (8)-(1), 13281-13288: "Rub" in the backpack, or the worn options the 950 cache publishes
 *       (params 529-531: "Sumona in Pollnivneach", "Morytania Slayer Tower", "Fremennik Slayer Dungeon"). Tiles are the
 *       wiki {{Teleport map}} coordinates. Each teleport uses a charge; "when they are depleted players are left with
 *       an enchanted gem". Tarn's Lair is offered by Rub; the wiki's map-30 transform maps its local pin 49,62
 *       to 3185,4598 plane 0. Its Haunted Mine gate follows the shared native quest convention.</li>
 *   <li>[[Slayer cape]] 9786 / (t) 9787: "provides the ability to teleport to available Slayer Masters"
 *       ({{Skill cape perks}}); the destinations are the masters' own tiles in slayer-masters-950.tsv.</li>
 * </ul>
 */
public final class Native950SlayerTeleports {
    private Native950SlayerTeleports() { }

    static final int RING_8 = 13281, RING_1 = 13288, ENCHANTED_GEM = 4155, SLAYER_CAPE = 9786, SLAYER_CAPE_T = 9787;
    static final String[] RING_NAMES = {"Sumona in Pollnivneach", "Morytania Slayer Tower", "Fremennik Slayer Dungeon", "Tarn's Lair"};
    static final WorldTile[] RING_TILES = {new WorldTile(3360, 2993, 0), new WorldTile(3420, 3525, 0), new WorldTile(2792, 3615, 0), Native950SlayerTarn.RING};

    static boolean ring(int id) { return id >= RING_8 && id <= RING_1; }

    // SKILLS11P2 slayer: [[Ferocious ring]] (5)-(1), 15398-15402 (cache "Rub"; worn params 528 "Kuradal", 529 "Morvran").
    // "A charge can be spent for a teleport to Kuradal, or to Morvran if unlocked"; "The ferocious ring disappears after all
    // charges have been used". {{Teleport map}}: Kuradal mapID 36 (138,64) = the 950 Kuradal placement 1689,5287 plane 1
    // (the frame fitted with Kuradal's Dungeon creature pins: 29/32 walkable at +1551,5223 on plane 1); Morvran 2194,3327.
    static final int FEROCIOUS_5 = 15398, FEROCIOUS_1 = 15402;
    static final String[] FEROCIOUS_NAMES = {"Kuradal", "Morvran"};
    static final WorldTile[] FEROCIOUS_TILES = {new WorldTile(1689, 5287, 1), new WorldTile(2194, 3327, 0)};
    static boolean ferocious(int id) { return id >= FEROCIOUS_5 && id <= FEROCIOUS_1; }
    static List<Object[]> ferociousChoices(Player player) {
        List<Object[]> out = new ArrayList<>();
        out.add(new Object[] {"Kuradal.", (Runnable) () -> ferociousTeleport(player, 0)});
        if (Native950SlayerRewards.learned(player, Native950SlayerRewards.Learn.FEROCIOUS))
            out.add(new Object[] {"Morvran.", (Runnable) () -> ferociousTeleport(player, 1)});
        return out;
    }
    /** Uses one charge of the ferocious ring (worn first, then backpack); the last charge removes the ring. */
    static boolean ferociousTeleport(Player player, int destination) {
        if (destination < 0 || destination >= FEROCIOUS_TILES.length) return false;
        if (destination == 1 && !Native950SlayerRewards.learned(player, Native950SlayerRewards.Learn.FEROCIOUS)) {
            player.sendMessage("You need the ferocious ring upgrade from a Slayer master to teleport to Morvran."); return false; // APPROX (wiki silent): text
        }
        Item worn = player.getEquipment().getItem(Equipment.SLOT_RING);
        int slot = -1; boolean equipped = worn != null && ferocious(worn.getId());
        if (!equipped) for (int s = 0; s < 28; s++) { Item i = player.getInventory().getItem(s); if (i != null && ferocious(i.getId())) { slot = s; break; } }
        if (!equipped && slot < 0) { player.sendMessage("You need a ferocious ring to do that."); return false; }
        if (!Native950ArchaeologyTravel.teleport(player, FEROCIOUS_TILES[destination], FEROCIOUS_NAMES[destination])) return false;
        int id = equipped ? worn.getId() : player.getInventory().getItem(slot).getId();
        Item next = id == FEROCIOUS_1 ? null : new Item(id + 1, 1);
        if (equipped) { player.getEquipment().getItems().set(Equipment.SLOT_RING, next); player.getEquipment().refresh(Equipment.SLOT_RING); }
        else { player.getInventory().getItems().set(slot, next); player.getInventory().refresh(slot); }
        player.sendMessage(next == null ? "Your ferocious ring crumbles to dust." // APPROX (wiki silent): text
                : "Your ferocious ring has " + (FEROCIOUS_1 - id) + " charge" + (FEROCIOUS_1 - id == 1 ? "" : "s") + " left.");
        return true;
    }
    static boolean cape(int id) { return id == SLAYER_CAPE || id == SLAYER_CAPE_T; }

    /** Backpack options this class owns. */
    public static boolean handlesItem(int itemId, String option) {
        if (option == null) return false;
        if (ring(itemId)) return "Rub".equalsIgnoreCase(option);
        if (ferocious(itemId)) return "Rub".equalsIgnoreCase(option); // SKILLS11P2 slayer
        if (Native950SlayerHelmetFusing.handlesItem(itemId, option)) return true; // SKILLS11P2 slayer: fused helm
        if (itemId == SLAYER_CAPE) return "Teleport".equalsIgnoreCase(option);
        if (itemId == SLAYER_CAPE_T) return "Activate".equalsIgnoreCase(option) || "Teleport".equalsIgnoreCase(option);
        return false;
    }
    /** Worn options this class owns (ring destinations, cape Teleport). */
    public static boolean handlesWorn(int itemId, String option) {
        if (option == null) return false;
        if (Native950SlayerMasks.handlesItem(itemId, option)) return true; // SKILLS11P2 slayer: worn mask Check kills
        if (Native950SlayerHelmetFusing.handlesItem(itemId, option)) return true; // SKILLS11P2 slayer: fused helm
        if (ring(itemId)) { for (String n : RING_NAMES) if (n.equalsIgnoreCase(option)) return true; return false; }
        if (ferocious(itemId)) { for (String n : FEROCIOUS_NAMES) if (n.equalsIgnoreCase(option)) return true; return false; } // SKILLS11P2 slayer
        return cape(itemId) && "Teleport".equalsIgnoreCase(option);
    }
    public static void item(Player player, int itemId, String option) {
        if (player == null || !player.isNative950() || !handlesItem(itemId, option)) return;
        if (ring(itemId)) choose(player, Native950OptionSelector.WHERE, ringChoices(player), true);
        else if (ferocious(itemId)) choose(player, Native950OptionSelector.WHERE, ferociousChoices(player), true); // SKILLS11P2 slayer
        else if (Native950SlayerHelmetFusing.handlesItem(itemId, option)) choose(player, Native950OptionSelector.WHERE, Native950SlayerHelmetFusing.choices(player), true); // SKILLS11P2 slayer
        else choose(player, CAPE_TITLE, capeChoices(player), false);
    }
    public static void worn(Player player, int itemId, String option) {
        if (player == null || !player.isNative950() || !handlesWorn(itemId, option)) return;
        if (Native950SlayerMasks.handlesItem(itemId, option)) { Native950SlayerMasks.item(player, itemId, option); return; } // SKILLS11P2 slayer
        if (Native950SlayerHelmetFusing.handlesItem(itemId, option)) { choose(player, Native950OptionSelector.WHERE, Native950SlayerHelmetFusing.choices(player), true); return; } // SKILLS11P2 slayer
        if (cape(itemId)) { choose(player, CAPE_TITLE, capeChoices(player), false); return; }
        if (ferocious(itemId)) { for (int i = 0; i < FEROCIOUS_NAMES.length; i++) if (FEROCIOUS_NAMES[i].equalsIgnoreCase(option)) { ferociousTeleport(player, i); return; } return; } // SKILLS11P2 slayer
        for (int i = 0; i < RING_NAMES.length; i++) if (RING_NAMES[i].equalsIgnoreCase(option)) { ringTeleport(player, i); return; }
    }

    /** Wiki "Slayer cape options.png": the window's subtitle for the cape's master teleports. */
    static final String CAPE_TITLE = "Choose a slayer master";

    /**
     * DIALOGUE-UI: the destination rows on the retail 720 "Select an option" window (Patch Notes 28 November 2016:
     * "Slayer and ferocious rings now use the new teleport menu"; wiki "Slayer cape options.png" pages the masters nine
     * at a time with "Next page", no "Nowhere"). A ring or helmet list ends with "Nowhere", as the other teleport jewellery does.
     * The chatbox {@link Choice} stays only for a session that cannot show the window.
     */
    static void choose(Player player, String title, List<Object[]> rows, boolean nowhere) {
        List<Native950OptionSelector.Row> shown = new ArrayList<>();
        for (Object[] row : rows) {
            String label = (String) row[0];
            if (label.endsWith(".")) label = label.substring(0, label.length() - 1);
            shown.add(Native950OptionSelector.Row.of(label, (Runnable) row[1]));
        }
        if (!shown.isEmpty() && nowhere) shown.add(Native950OptionSelector.Row.nowhere());
        if (!shown.isEmpty() && Native950OptionSelector.open(player, title, shown, Native950OptionSelector.stationary(player))) return;
        player.getDialogueManager().startDialogue(new Choice(title, rows));
    }

    static List<Object[]> ringChoices(Player player) {
        List<Object[]> out = new ArrayList<>();
        for (int i = 0; i < RING_NAMES.length; i++) { final int d = i; out.add(new Object[] {RING_NAMES[i] + ".", (Runnable) () -> ringTeleport(player, d)}); }
        return out;
    }
    static List<Object[]> capeChoices(Player player) {
        List<Object[]> out = new ArrayList<>();
        // DIALOGUE-UI: wiki 'Slayer cape' update 1 August 2022: "The teleportation options reversed from being listed by ascending
        // Slayer level requirement to descending" - the window lists the masters hardest first.
        List<Native950SlayerAssets.Master> masters = new ArrayList<>(Native950SlayerAssets.masters().values());
        masters.sort((a, b) -> a.slayerRequirement != b.slayerRequirement ? b.slayerRequirement - a.slayerRequirement : b.combatRequirement - a.combatRequirement);
        for (Native950SlayerAssets.Master m : masters) {
            if (!m.enabled || m.spawnX <= 0 || m.spawnY <= 0) continue;
            final WorldTile to = new WorldTile(m.spawnX, m.spawnY, m.spawnPlane);
            final String name = m.name;
            boolean duplicate = false;
            for (Object[] row : out) if (((String) row[0]).startsWith(name)) duplicate = true;
            if (!duplicate) out.add(new Object[] {name + ".", (Runnable) () -> capeTeleport(player, to, name)});
        }
        return out;
    }

    static final String LAST_CHARGE = "The ring collapses into a Slayer gem, which you stow in your pack.";
    /** Uses one charge of the ring (worn first, then backpack) and teleports; false when no ring or refused. */
    static boolean ringTeleport(Player player, int destination) {
        if (destination < 0 || destination >= RING_TILES.length) return false;
        if (!ringDestinationAllowed(player, destination)) return false;
        Item worn = player.getEquipment().getItem(Equipment.SLOT_RING);
        int slot = -1; boolean equipped = worn != null && ring(worn.getId());
        if (!equipped) for (int s = 0; s < 28; s++) { Item i = player.getInventory().getItem(s); if (i != null && ring(i.getId())) { slot = s; break; } }
        if (!equipped && slot < 0) { player.sendMessage("You need a ring of slaying to do that."); return false; }
        if (!Native950ArchaeologyTravel.teleport(player, RING_TILES[destination], RING_NAMES[destination])) return false;
        int id = equipped ? worn.getId() : player.getInventory().getItem(slot).getId();
        int next = id == RING_1 ? ENCHANTED_GEM : id + 1;
        if (equipped) {
            if (next == ENCHANTED_GEM) {
                player.getEquipment().getItems().set(Equipment.SLOT_RING, null);
                if (!Native950Skilling.giveItems(player, new Item[] {new Item(ENCHANTED_GEM, 1)}))
                    com.rs.game.World.addGroundItem(new Item(ENCHANTED_GEM, 1), new WorldTile(player), player, true, 60, 0, false);
            } else player.getEquipment().getItems().set(Equipment.SLOT_RING, new Item(next, 1));
            player.getEquipment().refresh(Equipment.SLOT_RING);
        } else {
            player.getInventory().getItems().set(slot, new Item(next, 1));
            player.getInventory().refresh(slot);
        }
        // SKILLS11P2 slayer: [[Ring of slaying]] trivia: "When the final charge on the ring is used, the chatbox says: The ring
        // collapses into a Slayer gem, which you stow in your pack." (pass 1 invented its own line).
        player.sendMessage(next == ENCHANTED_GEM ? LAST_CHARGE
                : "Your ring of slaying has " + (RING_1 - next + 1) + " teleport" + (next == RING_1 ? "" : "s") + " left.");
        return true;
    }
    static boolean capeTeleport(Player player, WorldTile to, String master) {
        boolean worn = false, carried = false;
        Item cape = player.getEquipment().getItem(Equipment.SLOT_CAPE);
        worn = cape != null && cape(cape.getId());
        carried = player.getInventory().containsItem(SLAYER_CAPE, 1) || player.getInventory().containsItem(SLAYER_CAPE_T, 1);
        if (!worn && !carried) { player.sendMessage("You need a Slayer cape to do that."); return false; }
        return Native950ArchaeologyTravel.teleport(player, to, master);
    }

    static boolean ringDestinationAllowed(Player player, int destination) {
        if (destination != 3) return true;
        String denied = Native950SlayerTarn.refusal(player, false);
        if (denied != null) { player.sendMessage(denied); return false; }
        Native950SlayerTarn.verifyCacheBindings();
        return true;
    }

    /** Paged destination choice (four per page). */
    static final class Choice extends Dialogue {
        private final String title;
        private final List<Object[]> rows;
        private int page;
        private boolean options;
        Choice(String title, List<Object[]> rows) { this.title = title; this.rows = rows; }
        @Override public void start() { send(); }
        private void send() {
            if (rows.isEmpty()) { sendDialogue("There is nowhere to teleport to."); return; }
            int pages = (rows.size() + 3) / 4;
            if (page >= pages) page = 0;
            int first = page * 4, last = Math.min(rows.size(), first + 4);
            boolean more = pages > 1;
            String[] labels = new String[last - first + (more ? 1 : 0)];
            for (int i = first; i < last; i++) labels[i - first] = (String) rows.get(i)[0];
            if (more) labels[labels.length - 1] = "More...";
            options = true;
            sendOptionsDialogue(title, labels);
        }
        @Override public void run(int interfaceId, int componentId) {
            if (!options) { end(); return; }
            options = false;
            int index = componentId == OPTION_1 ? 0 : componentId == OPTION_2 ? 1 : componentId == OPTION_3 ? 2
                    : componentId == OPTION_4 ? 3 : componentId == OPTION_5 ? 4 : -1;
            int first = page * 4, count = Math.min(rows.size(), first + 4) - first;
            if (index == count && (rows.size() + 3) / 4 > 1) { page++; send(); return; }
            if (index < 0 || index >= count) { end(); return; }
            end();
            ((Runnable) rows.get(first + index)[1]).run();
        }
        @Override public void finish() { options = false; }
    }
}
