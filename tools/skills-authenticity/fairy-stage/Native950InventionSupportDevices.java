package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.content.SpiritTree;
import com.rs.game.player.dialogue.Dialogue;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BIG8P2 invention: support devices with a native behaviour (RS3 wiki pages of each name).
 * <ul>
 * <li>Urn enhancer 36837 - "While the enhancer is in the inventory, each urn teleported grants 25% extra experience at a
 * cost of 20 charges" (charge pack), with "Your Urn enhancer grants you an experience bonus for the urn."</li>
 * <li>Auto-sanctifier 37704 (unused) / 37398 - backpack or pocket slot; 50 charges; burying bones and scattering ashes
 * (and the bonecrusher) give 3.5x Prayer experience, one charge each; "the effect is also cancelled if either item [the
 * Dragon Rider amulet or Prayer brawling gloves] is equipped (charges are not used)"; with powder of burials active it
 * "continues to lose charges" without stacking.</li>
 * <li>Soul-in-a-box 36836 - "Activate" summons a distracting soul (NPC 22208) for one minute at 1/30 of a divine charge;
 * pickpocketing within 10 tiles of it is 2% likelier to succeed, "in the same way gloves of silence works".</li>
 * <li>Calorie bomb 37401 - "Fill" with five swordfish/monkfish/sharks/cavefish/rocktails/sailfish; "Deploy" heals the user
 * 120% and up to four other players within two squares 100% of the fish (wiki table), monsters 5% (max 50,000); one bomb
 * every two minutes, one bomb heal per minute.</li>
 * <li>Herb protector 41086 - used on a growing herb, it cannot become diseased (see {@link #herbProtectorRefusal}).</li>
 * <li>Enchanted notepaper 43045 - an item used on it becomes notes, "and any identical items", one notepaper per item.</li>
 * <li>Portable fairy ring 41075 -> 41076 and spirit tree re-rooter 41077 -> 41078 - "Activate" gives 10 charges; each
 * teleport uses one (fairy codes / spirit tree destinations of the native networks; "Teleport to Zanaris" goes to the
 * hub); the ring "will crumble to dust when reaching 0 charges". The quest gates (A Fairy Tale II, Tree Gnome Village)
 * are enforced on manufacture. Portable fairy use additionally requires a staff or Fairy Tale III completion.</li>
 * </ul>
 */
public final class Native950InventionSupportDevices {
    public static final int URN_ENHANCER = 36837, SANCTIFIER_NEW = 37704, SANCTIFIER = 37398, NOTEPAPER = 43045, HERB_PROTECTOR = 41086;
    public static final int FAIRY_INACTIVE = 41075, FAIRY = 41076, ROOTER_INACTIVE = 41077, ROOTER = 41078;
    static final int SANCTIFIER_CHARGES = 50, TRAVEL_CHARGES = 10, URN_CHARGES = 20;
    static final double SANCTIFIED = 3.5;

    private Native950InventionSupportDevices() {}

    // ------------------------------------------------------------------ routing

    public static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        if (id == SANCTIFIER || id == SANCTIFIER_NEW) return "Check charges".equalsIgnoreCase(option);
        if (id == SOUL_IN_A_BOX) return "Activate".equalsIgnoreCase(option);
        if (id == BOMB_EMPTY) return "Fill".equalsIgnoreCase(option);
        if (bombIndex(id) >= 0) return "Deploy".equalsIgnoreCase(option);
        if (id == FAIRY_INACTIVE || id == ROOTER_INACTIVE) return "Activate".equalsIgnoreCase(option);
        if (id == FAIRY) return "Teleport".equalsIgnoreCase(option) || "Teleport to Zanaris".equalsIgnoreCase(option) || "Check charges".equalsIgnoreCase(option);
        if (id == ROOTER) return "Teleport".equalsIgnoreCase(option) || "Check charges".equalsIgnoreCase(option);
        return false;
    }

    public static boolean handlesUse(int a, int b) {
        return a == NOTEPAPER && notable(b) || b == NOTEPAPER && notable(a);
    }

    public static void use(Player p, int aSlot, int aId, int bSlot, int bId) {
        if (aId == NOTEPAPER || bId == NOTEPAPER) note(p, aId == NOTEPAPER ? bId : aId);
    }

    public static void item(Player p, int slot, int id, String option) {
        Item it = p.getInventory().getItem(slot);
        if (it == null || it.getId() != id) return;
        if ("Check charges".equalsIgnoreCase(option)) {
            int charges = id == SANCTIFIER_NEW ? SANCTIFIER_CHARGES : it.getCharges();
            p.sendMessage("Your " + Native950Production.name(id).toLowerCase(Locale.ROOT) + " has " + charges + " charge" + (charges == 1 ? "" : "s") + " left.");
            return;
        }
        if (id == SOUL_IN_A_BOX) { summonSoul(p); return; }
        if (id == BOMB_EMPTY) { fillBomb(p, slot); return; }
        if (bombIndex(id) >= 0) { deployBomb(p, slot); return; }
        if ("Activate".equalsIgnoreCase(option)) {
            Native950FairyRingUi.activate(p, slot, id, id == FAIRY_INACTIVE ? FAIRY : ROOTER);
            return;
        }
        if (id == FAIRY && "Teleport to Zanaris".equalsIgnoreCase(option)) { fairyTravel(p, slot, Native950FairyRings.HUB.code); return; }
        if (id == FAIRY) { Native950FairyRingUi.open(p, slot); return; }
        if (id == ROOTER) rooterMenu(p, slot);
    }

    static void setCharged(Player p, int slot, int id, int charges) {
        Item next = new Item(id, 1);
        if (charges > 0) { next.setCharges(charges); next.setAttributes(new ConcurrentHashMap<>()); }
        p.getInventory().items.set(slot, next);
        p.getInventory().refresh(slot);
    }

    // ------------------------------------------------------------------ urn enhancer

    /** After a native urn teleport of {@code baseXp} in {@code skill}. */
    public static void urnTeleported(Player p, int skill, double baseXp) {
        if (p == null || !(baseXp > 0) || !p.getInventory().containsItem(URN_ENHANCER, 1)) return;
        if (!Native950ChargePack.spendCharges(p, URN_CHARGES)) return;
        p.getSkills().addXp(skill, baseXp * 0.25);
        p.sendMessage("<col=33c714>Your Urn enhancer grants you an experience bonus for the urn.</col>");
    }

    // ------------------------------------------------------------------ auto-sanctifier

    static boolean cancelledBy(Player p) {
        for (int slot : new int[]{Equipment.SLOT_AMULET, Equipment.SLOT_HANDS}) {
            Item worn = p.getEquipment() == null ? null : p.getEquipment().getItem(slot);
            ItemDefinitions d = worn == null ? null : Native950CacheItems.definition(worn.getId());
            if (d == null || d.name == null) continue;
            if (d.name.startsWith("Dragon Rider amulet") || d.name.startsWith("Brawling gloves (Prayer)")) return true;
        }
        return false;
    }

    /** The carried sanctifier: an inventory slot 0..27, 100 + the pocket slot, or -1. */
    static int sanctifierAt(Player p) {
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && (it.getId() == SANCTIFIER || it.getId() == SANCTIFIER_NEW)) return i; }
        Item pocket = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
        return pocket != null && (pocket.getId() == SANCTIFIER || pocket.getId() == SANCTIFIER_NEW) ? 100 + Equipment.SLOT_POCKET : -1;
    }

    /**
     * Bones buried, ashes scattered or bones crushed ({@code count} of them, {@code baseXp} each already awarded): the
     * sanctifier adds the other 250% and spends one charge per item.
     */
    public static void sanctified(Player p, double baseXp, boolean powdered, int count) {
        if (p == null || !p.isNative950() || !(baseXp > 0) || count < 1) return;
        int at = sanctifierAt(p);
        if (at < 0 || cancelledBy(p)) return;
        Item device = at >= 100 ? p.getEquipment().getItem(at - 100) : p.getInventory().getItem(at);
        int charges = device.getId() == SANCTIFIER_NEW ? SANCTIFIER_CHARGES : device.getCharges();
        int used = Math.min(count, charges);
        if (used <= 0) return;
        if (!powdered) p.getSkills().addXp(com.rs.game.player.Skills.PRAYER, baseXp * (SANCTIFIED - 1) * used);
        int left = charges - used;
        Item next = null;
        if (left > 0) { next = new Item(SANCTIFIER, 1); next.setCharges(left); next.setAttributes(new ConcurrentHashMap<>()); }
        if (at >= 100) { p.getEquipment().getItems().set(at - 100, next); p.getEquipment().refresh(at - 100); }
        else { p.getInventory().items.set(at, next); p.getInventory().refresh(at); }
        if (left <= 0) p.sendMessage("Your auto-sanctifier has run out of charges.");
    }

    // ------------------------------------------------------------------ soul-in-a-box

    public static final int SOUL_IN_A_BOX = 36836, DISTRACTING_SOUL = 22208, SOUL_TICKS = 100, SOUL_RANGE = 10;
    /** "1/30" of a divine charge (3,000 charges) per soul, each lasting one minute (wiki usage cost). */
    static final int SOUL_CHARGES = 100;
    private static final String SOUL = "native950.invention.distractingSoul";

    /** "Activate": a distracting soul for one minute beside the player; the box is kept ("reusable"). */
    public static boolean summonSoul(Player p) {
        WorldTile tile = null;
        for (int[] step : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
            WorldTile candidate = p.transform(step[0], step[1], 0);
            if (com.rs.game.World.isFloorFree(candidate.getPlane(), candidate.getX(), candidate.getY())) { tile = candidate; break; }
        }
        if (tile == null) { p.sendMessage("There is no room for the distracting soul here."); return false; }
        if (!Native950ChargePack.spendCharges(p, SOUL_CHARGES)) { p.sendMessage("Your charge pack does not have enough charge to power the soul-in-a-box."); return false; }
        dismissSoul(p);
        com.rs.game.World.getRegion(tile.getRegionId(), true);
        com.rs.game.npc.NPC npc = com.rs.game.npc.NPC.createNative950Diagnostic(DISTRACTING_SOUL, tile);
        Native950World.getInstance().addAuthoredNpc(npc, null, 0);
        p.getTemporaryAttributtes().put(SOUL, npc);
        com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() {
            @Override public void run() { if (p.getTemporaryAttributtes().get(SOUL) == npc) dismissSoul(p); else despawn(npc); stop(); }
        }, SOUL_TICKS);
        return true;
    }

    static void despawn(com.rs.game.npc.NPC npc) {
        if (npc == null) return;
        Native950World.getInstance().removeAuthoredNpc(npc);
        if (!npc.hasFinished()) { com.rs.game.World.removeNative950Npc(npc); npc.finish(); }
    }

    static void dismissSoul(Player p) {
        Object old = p.getTemporaryAttributtes().remove(SOUL);
        if (old instanceof com.rs.game.npc.NPC) despawn((com.rs.game.npc.NPC) old);
    }

    /** Pickpocketing bonus (percent, the gloves-of-silence scale): +2 within 10 tiles of the player's own soul. */
    public static double distractingSoul(Player p) {
        Object v = p == null ? null : p.getTemporaryAttributtes().get(SOUL);
        if (!(v instanceof com.rs.game.npc.NPC)) return 0;
        com.rs.game.npc.NPC npc = (com.rs.game.npc.NPC) v;
        if (npc.hasFinished() || npc.getPlane() != p.getPlane()) return 0;
        return Math.max(Math.abs(npc.getX() - p.getX()), Math.abs(npc.getY() - p.getY())) <= SOUL_RANGE ? 2.0 : 0;
    }

    // ------------------------------------------------------------------ calorie bomb

    public static final int BOMB_EMPTY = 37401;
    /** Filled bombs, their fish and the wiki's ally heal (the user gets 20% more). */
    static final int[] BOMBS = {37402, 37403, 37404, 37405, 37406, 42341};
    static final String[] BOMB_FISH = {"Swordfish", "Monkfish", "Shark", "Cavefish", "Rocktail", "Sailfish"};
    static final int[] BOMB_HEAL = {1400, 1600, 2000, 2200, 2300, 2400};
    static final long BOMB_DEPLOY_MS = 120_000, BOMB_HEAL_MS = 60_000;
    private static final String BOMB_DEPLOYED = "native950.invention.calorieDeployed", BOMB_HEALED = "native950.invention.calorieHealed";

    static int bombIndex(int id) { for (int i = 0; i < BOMBS.length; i++) if (BOMBS[i] == id) return i; return -1; }

    /** "Fill": five of one fish into the empty bomb (a choice when several kinds are carried). */
    public static void fillBomb(Player p, int slot) {
        List<Native950ProductionMenu.Choice> rows = new ArrayList<>();
        for (int i = 0; i < BOMBS.length; i++) {
            int fish = Native950InventionSpringCleaner.itemNamed(BOMB_FISH[i]);
            if (p.getInventory().getAmountOf(fish) < 5) continue;
            final int kind = i;
            rows.add(new Native950ProductionMenu.Choice(BOMB_FISH[i] + " (heals " + BOMB_HEAL[i] + ")", () -> fillBomb(p, slot, kind)));
        }
        if (rows.isEmpty()) { p.sendMessage("You need five swordfish, monkfish, sharks, cavefish, rocktails or sailfish to fill the calorie bomb."); return; }
        if (rows.size() == 1) { rows.get(0).start(1); return; }
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu != null) menu.openChoices("Fill the calorie bomb", rows);
    }

    public static boolean fillBomb(Player p, int slot, int kind) {
        Item bomb = p.getInventory().getItem(slot);
        if (bomb == null || bomb.getId() != BOMB_EMPTY) return false;
        int fish = Native950InventionSpringCleaner.itemNamed(BOMB_FISH[kind]);
        if (!Native950Skilling.exchange(p, new Item[]{new Item(fish, 5), new Item(BOMB_EMPTY, 1)}, new Item[]{new Item(BOMBS[kind], 1)})) return false;
        p.sendMessage("You fill the calorie bomb with five " + BOMB_FISH[kind].toLowerCase(Locale.ROOT) + ".");
        return true;
    }

    /**
     * "Deploy": the bomb is destroyed; the user heals 120% of the fish's heal and up to four other players within two
     * squares heal 100%; monsters in the blast heal 5% of their maximum (at most 50,000). One deployment every two
     * minutes, and nobody is healed by a bomb more than once a minute.
     */
    public static boolean deployBomb(Player p, int slot) {
        Item bomb = p.getInventory().getItem(slot);
        int kind = bomb == null ? -1 : bombIndex(bomb.getId());
        if (kind < 0) return false;
        long now = System.currentTimeMillis();
        Object last = p.getTemporaryAttributtes().get(BOMB_DEPLOYED);
        if (last instanceof Long && now - (Long) last < BOMB_DEPLOY_MS) { p.sendMessage("You can only deploy a calorie bomb every two minutes."); return false; }
        if (!Native950Skilling.exchangeSlot(p, slot, bomb.getId(), 1, new Item[0])) return false;
        p.getTemporaryAttributtes().put(BOMB_DEPLOYED, now);
        // Native life points are the wiki's divided by ten (as Native950CookingFood.heal).
        healByBomb(p, BOMB_HEAL[kind] * 6 / 5 / 10, now);
        int others = 0;
        for (Player other : com.rs.game.World.getPlayers()) {
            if (others >= 4) break;
            if (other == null || other == p || other.hasFinished() || other.isDead() || other.getPlane() != p.getPlane()
                    || Math.max(Math.abs(other.getX() - p.getX()), Math.abs(other.getY() - p.getY())) > 2) continue;
            if (healByBomb(other, BOMB_HEAL[kind] / 10, now)) others++;
        }
        for (com.rs.game.npc.NPC npc : com.rs.game.World.getNPCs()) {
            if (npc == null || npc.hasFinished() || npc.isDead() || npc.getPlane() != p.getPlane()
                    || Math.max(Math.abs(npc.getX() - p.getX()), Math.abs(npc.getY() - p.getY())) > 2) continue;
            npc.heal((int) Math.min(5_000, npc.getMaxHitpoints() * 0.05));
        }
        p.sendMessage("You deploy the calorie bomb.");
        return true;
    }

    static boolean healByBomb(Player target, int amount, long now) {
        Object last = target.getTemporaryAttributtes().get(BOMB_HEALED);
        if (last instanceof Long && now - (Long) last < BOMB_HEAL_MS) return false;
        target.getTemporaryAttributtes().put(BOMB_HEALED, now);
        target.heal(amount);
        return true;
    }

    // ------------------------------------------------------------------ herb protector

    /**
     * Herb protector 41086 used on a (vine) herb patch: "ensure that there is no chance of the planted herb becoming
     * diseased" (the patch's protected state, as a paid gardener's). APPROXIMATION: applied to a planted, healthy, growing
     * herb and consumed on application (retail also accepts an empty patch and consumes it when the herb is grown).
     */
    public static String herbProtectorRefusal(int cropType, boolean protectedAlready, boolean finished, boolean diseased) {
        if (cropType < 0) return "Plant a herb in this patch first.";
        if (cropType != Native950FarmingPatches.HERB && cropType != Native950FarmingPatches.VINE_HERB) return "The herb protector only works on herb patches.";
        if (protectedAlready) return "This patch is already protected.";
        if (finished) return "It is too late to protect this herb.";
        if (diseased) return "Cure the diseased herb first.";
        return null;
    }

    // ------------------------------------------------------------------ enchanted notepaper

    static boolean notable(int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        return d != null && d.certTemplateId == -1 && d.certId > 0 && d.stackable != 1 && id != NOTEPAPER;
    }

    /** Every identical unnoted item in the backpack becomes notes, one enchanted notepaper each. */
    public static int note(Player p, int id) {
        if (!notable(id)) { p.sendMessage("Nothing interesting happens."); return 0; }
        int noted = Native950CacheItems.definition(id).certId, paper = p.getInventory().getAmountOf(NOTEPAPER);
        int plain = 0;
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && it.getId() == id && it.getAttributes() == null && it.getCharges() == 0) plain++; }
        int amount = Math.min(plain, paper);
        if (amount <= 0) return 0;
        if (!Native950Skilling.exchange(p, new Item[]{new Item(id, amount), new Item(NOTEPAPER, amount)}, new Item[]{new Item(noted, amount)})) return 0;
        return amount;
    }

    // ------------------------------------------------------------------ portable fairy ring / spirit tree re-rooter

    static boolean spendTravel(Player p, int slot, int id) {
        Item it = p.getInventory().getItem(slot);
        if (it == null || it.getId() != id || it.getCharges() < 1) return false;
        int left = it.getCharges() - 1;
        if (left > 0) setCharged(p, slot, id, left);
        else {
            p.getInventory().items.set(slot, null); p.getInventory().refresh(slot);
            p.sendMessage("Your " + Native950Production.name(id).toLowerCase(Locale.ROOT) + " crumbles to dust.");
        }
        return true;
    }

    static boolean teleport(Player p, WorldTile to, String name) {
        if (Native950Thieving.underCombat(p)) { p.sendMessage("You cannot teleport while you are in combat."); return false; }
        if (!p.getControlerManager().processItemTeleport(to)) return false;
        p.stopAll(); p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(new WorldTile(to));
        p.getControlerManager().magicTeleported(com.rs.game.player.content.Magic.ITEM_TELEPORT);
        return true;
    }

    /** One fairy-ring code from the portable ring (an unknown code lands beside the Zanaris ring, as a real ring). */
    public static boolean fairyTravel(Player p, int slot, String code) {
        return Native950FairyRingUi.travel(p, slot, code);
    }

    /** The re-rooter lists every spirit tree destination the native network offers. */
    static void rooterMenu(Player p, int slot) {
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) return;
        String[] names = SpiritTree.names();
        List<Native950ProductionMenu.Choice> rows = new ArrayList<>();
        for (int index : Native950SpiritTrees.destinations()) {
            final int i = index;
            rows.add(new Native950ProductionMenu.Choice(names[i], () -> rooterTravel(p, slot, i)));
        }
        menu.openChoices("Spirit tree re-rooter", rows);
    }

    public static boolean rooterTravel(Player p, int slot, int index) {
        Item it = p.getInventory().getItem(slot);
        if (it == null || it.getId() != ROOTER || it.getCharges() < 1 || !Native950SpiritTrees.destinations().contains(index)) return false;
        if (!teleport(p, SpiritTree.teleports()[index], SpiritTree.names()[index])) return false;
        spendTravel(p, slot, ROOTER);
        p.sendMessage(Native950SpiritTrees.ARRIVED);
        return true;
    }
}
