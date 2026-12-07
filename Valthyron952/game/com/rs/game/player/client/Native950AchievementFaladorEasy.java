package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.cache.loaders.ItemDefinitions;

/**
 * The four Falador easy task-library actions that were still unwired:
 * Sir Renitee's crest, cheese on Ridgeley's treadmill, a matching elemental heal,
 * and the Port Sarim boat to Entrana.
 */
public final class Native950AchievementFaladorEasy {
    static final int CHEESE_MODE = 9360;
    static final String CREST = "According to my records, your crest is Arrav.";
    static final String REFUSAL = "First things first, young [man/woman]! There is not much point in having a family crest if you cannot display it. You should train construction until you can build a wall decoration in your dining room.";
    private static final String PENDING = "native950-entrana-boat";
    private static final int[] WIZARD = {2709, 2710, 2711, 2712};
    private static final int[] WIZARD_ELEMENT = {Native950Magic.FIRE, Native950Magic.WATER, Native950Magic.EARTH, Native950Magic.AIR};
    private static final String[] WIZARD_NAME = {"Fire wizard", "Water wizard", "Earth wizard", "Air wizard"};
    private static final int[] PORT = {657, 2728, 2729};
    private static final int[] PORT_X = {3045, 3046, 3049};
    private static final int[] PORT_Y = {3236, 3234, 3235};
    private static final int[] ENTRANA = {658, 2730, 2731};
    private static final int[] ENTRANA_X = {2830, 2835, 2839};
    private static final int[] ENTRANA_Y = {3335, 3336, 3335};
    private static final int[][] ENTRANA_LANDING = {{2834, 3335}, {2831, 3336}, {2828, 3335}, {2834, 3336}};
    private static final int[][] PORT_LANDING = {{3047, 3235}, {3048, 3236}, {3044, 3236}, {3047, 3237}};

    private Native950AchievementFaladorEasy() {}

    static boolean treadmill(WorldObject object) {
        return object != null && object.getId() == 11677 && object.getX() == 2948 && object.getY() == 3380 && object.getPlane() == 0;
    }

    static boolean acceptsCheese(WorldObject object, int item) {
        return treadmill(object) && item > 0;
    }

    static void feed(Player player, WorldObject object, int slot, int item) {
        if (player == null || !player.isNative950() || !player.isActive() || player.hasFinished() || player.isDead()
                || player.isLocked() || player.getNextWorldTile() != null || player.hasWalkSteps()
                || !treadmill(object) || slot < 0 || slot >= 28 || !player.withinDistance(object, 2)) return;
        Item held = player.getInventory().getItem(slot);
        if (held == null || held.getId() != item || held.getAmount() < 1 || !Native950ItemState.supported(held)) return;
        if (!cheese(held.getId())) {
            player.sendMessage("Ridgeley ignores you. Perhaps some cheese might get his attention.");
            return;
        }
        int before = held.getAmount();
        player.getInventory().deleteItem(slot, new Item(held.getId(), 1));
        Item after = player.getInventory().getItem(slot);
        if (after != null && after.getId() == held.getId() && after.getAmount() >= before) return;
        player.sendMessage("You throw the cheese to Ridgeley, for which he appears grateful.");
        award(player, 658, "Chinchompa Powered!", 15770);
    }

    /**
     * A matching elemental autocast heals the wizard instead of damaging him.
     * Returns true when this hit must not also deal damage.
     */
    static boolean healWizard(Player player, NPC npc, int wouldDamage) {
        if (wouldDamage <= 0 || player == null || npc == null || !npc.isNative950() || npc.isDead() || npc.hasFinished()) return false;
        int wizard = wizard(npc);
        if (wizard < 0) return false;
        int struct = Native950Magic.autocast(player);
        Native950Magic.Spell spell = struct < 0 ? null : Native950Magic.spell(struct);
        if (spell == null || spell.element != WIZARD_ELEMENT[wizard]) return false;
        int missing = Math.max(0, npc.getMaxHitpoints() - npc.getHitpoints());
        int restored = Math.min(missing, wouldDamage);
        if (restored > 0) {
            npc.setHitpoints(npc.getHitpoints() + restored);
            Hit heal = new Hit(player, restored, Hit.HitLook.HEALED_DAMAGE, 0);
            npc.getNextHits().add(heal);
            Native950BossHitDisplay.mark(heal, Native950BossHitDisplay.Kind.HEAL);
            npc.addHitBars();
        }
        npc.setNextForceTalk(new ForceTalk("Gratias tibi ago"));
        award(player, 660, "Elementary Medicine", 15772);
        return true;
    }

    public static void crestSpoken(Player player, NPC npc, String text) {
        if (player == null || npc == null || !CREST.equals(text) || !renitee(npc)) return;
        if (player.getSkills() == null || player.getSkills().getLevel(Skills.CONSTRUCTION) < 16) return;
        award(player, 656, "Family Values", 15768);
    }

    static boolean handlesNpc(NPC npc, int option) {
        if (monk(npc) >= 0) return option == 1 || option == 3;
        return renitee(npc) && option == 3 && "Crests".equals(npc.getNative950MenuOption(option));
    }

    static void interactNpc(Player player, NPC npc, int option) {
        if (player == null || !player.isNative950() || !handlesNpc(npc, option)) return;
        if (renitee(npc)) {
            player.getDialogueManager().startDialogue(new Crests(npc));
            return;
        }
        int port = portMonk(npc), entrana = entranaMonk(npc);
        if (port >= 0) player.getDialogueManager().startDialogue(new Passage(npc, true));
        else if (entrana >= 0) player.getDialogueManager().startDialogue(new Passage(npc, false));
    }

    static void arrived(Player player) {
        Object value = player.getTemporaryAttributtes().get(PENDING);
        if (!(value instanceof Trip)) return;
        Trip trip = (Trip) value;
        if (player.getNative950TeleportArrivalGeneration() < trip.generation && player.getNextWorldTile() == trip.request) return;
        player.getTemporaryAttributtes().remove(PENDING);
        if (!live(player) || player.getRealChannel() != trip.channel || player.getControlerManager().getControler() != trip.controller) return;
        if (!player.hasNative950TeleportArrival(trip.generation, trip.request) || !trip.to.matches(player)) return;
        award(player, 665, "Disarm and Embark", 15778);
    }

    private static boolean cheese(int item) {
        return "cheese".equals(name(item));
    }

    private static String name(int item) {
        try {
            ItemDefinitions definition = ItemDefinitions.getItemDefinitions(item);
            return definition == null || definition.getName() == null ? "" : definition.getName().toLowerCase(java.util.Locale.ROOT);
        } catch (RuntimeException missing) { return ""; }
    }

    private static int wizard(NPC npc) {
        for (int i = 0; i < WIZARD.length; i++)
            if (npc.getId() == WIZARD[i] && WIZARD_NAME[i].equals(npc.getName())) return i;
        return -1;
    }

    private static boolean renitee(NPC npc) {
        return npc != null && npc.isNative950() && !npc.hasFinished() && npc.getId() == 4249
                && npc.getPlane() == 1 && npc.withinDistance(new WorldTile(2981, 3341, 1), 4);
    }

    private static int monk(NPC npc) {
        int port = portMonk(npc);
        return port >= 0 ? port : entranaMonk(npc);
    }

    private static int portMonk(NPC npc) { return placed(npc, PORT, PORT_X, PORT_Y); }
    private static int entranaMonk(NPC npc) { return placed(npc, ENTRANA, ENTRANA_X, ENTRANA_Y); }

    private static int placed(NPC npc, int[] ids, int[] x, int[] y) {
        if (npc == null || !npc.isNative950() || npc.hasFinished() || npc.getPlane() != 0) return -1;
        for (int i = 0; i < ids.length; i++)
            if (npc.getId() == ids[i] && npc.withinDistance(new WorldTile(x[i], y[i], 0), 4)) return i;
        return -1;
    }

    private static boolean award(Player player, int task, String name, int bit) {
        Native950AchievementDefinitions.Definition definition = Native950AchievementDefinitions.get(task);
        if (definition == null || definition.removed || !name.equals(definition.name) || definition.completion.size() != 1) return false;
        Native950AchievementDefinitions.Condition condition = definition.completion.get(0);
        if (condition.kind != Native950AchievementDefinitions.Kind.VARBIT || condition.target != 1
                || condition.ids.length != 1 || condition.ids[0] != bit) return false;
        Native950AchievementEvents.mark(player, task, 0);
        return true;
    }

    private static boolean forbidden(Player player) {
        for (int slot = 0; slot < 28; slot++) {
            Item item = player.getInventory().getItem(slot);
            if (item != null && item.getAmount() > 0 && combatGear(item.getId())) return true;
        }
        int[] worn = {Equipment.SLOT_HAT, Equipment.SLOT_CAPE, Equipment.SLOT_WEAPON, Equipment.SLOT_CHEST,
                Equipment.SLOT_SHIELD, Equipment.SLOT_LEGS, Equipment.SLOT_HANDS, Equipment.SLOT_FEET, Equipment.SLOT_ARROWS, Equipment.SLOT_RING};
        for (int slot : worn) {
            Item item = player.getEquipment().getItem(slot);
            if (item != null && item.getAmount() > 0 && combatGear(item.getId())) return true;
        }
        return false;
    }

    private static boolean combatGear(int item) {
        if (name(item).startsWith("explorer's ring")) return true;
        try {
            ItemDefinitions definition = ItemDefinitions.getItemDefinitions(item);
            if (definition == null) return false;
            int slot = definition.equipSlot;
            return slot == Equipment.SLOT_HAT || slot == Equipment.SLOT_CAPE || slot == Equipment.SLOT_WEAPON
                    || slot == Equipment.SLOT_CHEST || slot == Equipment.SLOT_SHIELD || slot == Equipment.SLOT_LEGS
                    || slot == Equipment.SLOT_HANDS || slot == Equipment.SLOT_FEET || slot == Equipment.SLOT_ARROWS;
        } catch (RuntimeException missing) { return false; }
    }

    private static WorldTile landing(int[][] tiles) {
        for (int[] tile : tiles) {
            World.getRegion(new WorldTile(tile[0], tile[1], 0).getRegionId(), true);
            if (World.isFloorFree(0, tile[0], tile[1], 1)) return new WorldTile(tile[0], tile[1], 0);
        }
        return null;
    }

    private static boolean live(Player player) {
        return player != null && player.isNative950() && player.isActive() && !player.hasFinished() && !player.isDead()
                && player.getRealChannel() != null && player.getRealChannel().isActive();
    }

    static final class Trip {
        final Object channel, controller;
        final WorldTile to, request;
        final long generation;
        Trip(Player player, WorldTile to) {
            channel = player.getRealChannel();
            controller = player.getControlerManager().getControler();
            this.to = new WorldTile(to);
            request = player.getNextWorldTile();
            generation = player.getNative950TeleportArrivalGeneration() + 1;
        }
    }

    static final class Crests extends Dialogue {
        final NPC npc;
        Crests(NPC npc) { this.npc = npc; }
        @Override public void start() {
            if (!renitee(npc) || !live(player)) { end(); return; }
            boolean male = player.getAppearence() == null || player.getAppearence().isMale();
            if (player.getSkills().getLevel(Skills.CONSTRUCTION) < 16) {
                sendNPCDialogue(npc.getId(), NORMAL, Native950TranscriptText.personalise(REFUSAL, male, player.getDisplayName()));
                return;
            }
            sendNPCDialogue(npc.getId(), NORMAL, CREST);
            award(player, 656, "Family Values", 15768);
        }
        @Override public void run(int face, int component) { end(); }
        @Override public void finish() {}
    }

    static final class Passage extends Dialogue {
        final NPC npc;
        final boolean toEntrana;
        int stage;
        Passage(NPC npc, boolean toEntrana) { this.npc = npc; this.toEntrana = toEntrana; }
        @Override public void start() {
            if (!current()) { end(); return; }
            stage = 1;
            sendNPCDialogue(npc.getId(), NORMAL, toEntrana
                    ? "Do you seek passage to holy Entrana? If so, you must leave your weaponry and armour behind. This is Saradomin's will."
                    : "Do you wish to leave holy Entrana?");
        }
        boolean current() {
            return live(player) && (toEntrana ? portMonk(npc) >= 0 : entranaMonk(npc) >= 0) && player.withinDistance(npc, 3);
        }
        @Override public void run(int face, int component) {
            if (!current()) { end(); return; }
            if (stage == 1 && face == 1184) {
                stage = 2;
                sendOptionsDialogue(toEntrana ? "Sail to Entrana?" : "Leave Entrana?",
                        "Yes, okay, I'm ready to go.", toEntrana ? "No, not right now." : "No, I'll stay here.");
                return;
            }
            if (stage == 2 && face == 1188) {
                if (component == OPTION_2) {
                    if (toEntrana) { stage = 9; sendNPCDialogue(npc.getId(), NORMAL, "Very well."); }
                    else end();
                    return;
                }
                if (component != OPTION_1) return;
                if (toEntrana && forbidden(player)) {
                    stage = 3;
                    sendNPCDialogue(npc.getId(), NORMAL, "NO WEAPONS OR ARMOUR are permitted on holy Entrana AT ALL. We will not allow you to travel there in breach of mighty Saradomin's edict.");
                    return;
                }
                stage = 4;
                sendNPCDialogue(npc.getId(), NORMAL, toEntrana ? "All is satisfactory. You may board the boat now." : "Okay, let's board...");
                return;
            }
            if (stage == 3 && face == 1184) {
                stage = 9;
                sendNPCDialogue(npc.getId(), NORMAL, "Do not try and deceive us again. Come back when you have laid down your Zamorakian instruments of death.");
                return;
            }
            if (stage == 4 && face == 1184) { sail(); return; }
            end();
        }
        void sail() {
            if (!current()) { end(); return; }
            WorldTile destination = landing(toEntrana ? ENTRANA_LANDING : PORT_LANDING);
            if (destination == null) { player.sendMessage("The landing is unavailable."); end(); return; }
            end();
            if (player.getNative950Combat() != null) player.getNative950Combat().stop(player);
            player.useStairs(-1, destination, 0, 1);
            if (toEntrana && destination.matches(player.getNextWorldTile()))
                player.getTemporaryAttributtes().put(PENDING, new Trip(player, destination));
            player.sendMessage(toEntrana ? "The ship arrives at Entrana." : "The ship arrives at Port Sarim.");
        }
        @Override public void finish() {}
    }
}
