package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.ForceTalk;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Lost City (catalogue key 68, definition 262, varp 2551: started 1, completed 6). RS3 wiki
 * <a href="https://runescape.wiki/w/Lost_City">Lost City</a> and its Quick guide, plus Dramen tree,
 * Dramen tree spirit, Dramen branch, Dramen staff and Zanaris, read 29 Oct 2026.
 *
 * <p><b>Stages</b> (the door multilocation 118019 reads varp 2551: values 0-5 draw door 2406, value 6
 * draws 118020 with Teleport Zanaris / Enter shed):
 * <pre>
 *  1  STARTED       quest begun (first chop of the Dramen tree, or shed entry with a staff)
 *  2  SPIRIT_DEAD   the Dramen tree spirit is defeated; the tree yields a Dramen branch
 *  6  COMPLETE      entered Zanaris via the Lumbridge swamp shed while wielding a Dramen/Lunar staff
 * </pre>
 * Full adventurer / Shamus dialogue is not required for this path: Woodcutting 36, Crafting 31, the
 * spirit fight, carving the staff and the shed entry match the Quick guide's Entrana-to-Zanaris steps.
 */
final class Native950QLostCity extends Native950QuestBase {
    static final int KEY = 68, DEFINITION = 262, QUEST_VARP = 2551;
    static final int STARTED = 1, SPIRIT_DEAD = 2, COMPLETE = 6;

    static final int SPIRIT = 655, SPIRIT_TAG = 0;
    /** Wiki Dramen tree spirit: 4,000 life points; combat 63. Attack/Defence approximated to the combat level. */
    static final int SPIRIT_LP = 4000, SPIRIT_LEVEL = 45;

    static final int BRANCH = 771, STAFF = 772, LUNAR_STAFF = 9084, KNIFE = 946;
    static final int TREE = 1292, SHED_MULTI = 118019, DOOR_PLAIN = 2406, DOOR_ZANARIS = 118020;
    static final int WC_LEVEL = 36, CRAFT_LEVEL = 31;

    static final WorldTile TREE_TILE = new WorldTile(2860, 9734, 0);
    static final WorldTile SPIRIT_TILE = new WorldTile(2860, 9733, 0);
    /** West of the shed door (outside) and the free tile just inside (east). */
    static final WorldTile SHED_OUT = new WorldTile(3200, 3169, 0), SHED_IN = new WorldTile(3202, 3169, 0);
    static final WorldTile SHED_DOOR_TILE = new WorldTile(3201, 3169, 0);
    /** Free floor beside the Zanaris fairy ring at 2452,4473 (OSRS/RS shed arrival area). */
    static final WorldTile ZANARIS = new WorldTile(2451, 4473, 0);

    Native950QLostCity() { super(KEY, DEFINITION, "Lost City"); }

    // ================================================================= state
    @Override protected boolean legal(int stage, int flags) {
        return flags == 0 && (stage == 0 || stage == STARTED || stage == SPIRIT_DEAD || stage == COMPLETE);
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(KEY);
        if (stage == 0) return Arrays.asList(q.text(7814), q.text(7816));
        if (stage >= COMPLETE) return Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<>();
        if (stage == STARTED) {
            lines.add("I need a Dramen branch from the Dramen tree in the Entrana dungeon.");
            lines.add("A tree spirit guards it - I must defeat it before I can take a branch.");
        } else {
            lines.add("<str>I defeated the Dramen tree spirit.</str>");
            if (!Native950QuestExchange.owns(p, STAFF) && !Native950QuestExchange.owns(p, LUNAR_STAFF)
                    && !wearingStaff(p)) {
                if (!Native950QuestExchange.owns(p, BRANCH))
                    lines.add("I should chop the Dramen tree for a branch, then carve it with a knife.");
                else lines.add("I should use a knife on the Dramen branch to carve a Dramen staff.");
            } else {
                lines.add("I should wield a Dramen or Lunar staff and enter the shed in Lumbridge Swamp.");
            }
        }
        return lines;
    }

    @Override protected String owedLine(Player p) { return ""; }

    // ================================================================= ids
    @Override public int[] npcIds() { return new int[]{SPIRIT}; }
    @Override public int[] objectIds() { return new int[]{TREE, SHED_MULTI}; }
    @Override public int[] itemIds() { return new int[]{BRANCH, STAFF, KNIFE}; }
    @Override public WorldTile devTile() { return new WorldTile(3203, 3169, 0); }

    // ================================================================= cache pins
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (varbit() || variable() != QUEST_VARP || started() != STARTED || completed() != COMPLETE || q.points != 3)
            throw new IllegalStateException("Lost City var row changed");
        if (q.skills.size() != 2) throw new IllegalStateException("Lost City skill requirements changed");
        boolean craft = false, wood = false;
        for (int[] row : q.skills) {
            if (row[0] == Skills.CRAFTING && row[1] == CRAFT_LEVEL) craft = true;
            if (row[0] == Skills.WOODCUTTING && row[1] == WC_LEVEL) wood = true;
        }
        if (!craft || !wood) throw new IllegalStateException("Lost City Crafting/Woodcutting requirements changed");
        ObjectDefinitions tree = ObjectDefinitions.getObjectDefinitions(TREE);
        if (!"Dramen tree".equals(tree.name) || tree.options == null || !"Chop down".equals(tree.options[0]))
            throw new IllegalStateException("Dramen tree changed");
        ObjectDefinitions multi = ObjectDefinitions.getObjectDefinitions(SHED_MULTI);
        if (multi.configId != QUEST_VARP || multi.configFileId != -1
                || !Arrays.equals(multi.transforms, new int[]{DOOR_PLAIN, DOOR_PLAIN, DOOR_PLAIN, DOOR_PLAIN, DOOR_PLAIN, DOOR_PLAIN, DOOR_ZANARIS, -1}))
            throw new IllegalStateException("Lost City shed multiloc changed");
        ObjectDefinitions zanaris = ObjectDefinitions.getObjectDefinitions(DOOR_ZANARIS);
        if (!"Door".equals(zanaris.name) || zanaris.options == null
                || !"Open".equals(zanaris.options[0]) || !"Teleport Zanaris".equals(zanaris.options[1])
                || !"Enter shed".equals(zanaris.options[2]))
            throw new IllegalStateException("Zanaris shed door options changed");
        if (!"Door".equals(ObjectDefinitions.getObjectDefinitions(DOOR_PLAIN).name))
            throw new IllegalStateException("Plain shed door changed");
        NPCDefinitions spirit = NPCDefinitions.getNPCDefinitions(SPIRIT);
        if (!"Dramen tree spirit".equals(spirit.name) || spirit.combatLevel != 63
                || spirit.menuOptions == null || !"Attack".equals(spirit.menuOptions[1]))
            throw new IllegalStateException("Dramen tree spirit changed");
        if (!"Dramen branch".equals(ItemDefinitions.getItemDefinitions(BRANCH).getName()))
            throw new IllegalStateException("Dramen branch changed");
        if (!"Dramen staff".equals(ItemDefinitions.getItemDefinitions(STAFF).getName()))
            throw new IllegalStateException("Dramen staff changed");
        if (!"Knife".equals(ItemDefinitions.getItemDefinitions(KNIFE).getName()))
            throw new IllegalStateException("Knife changed");
    }

    // ================================================================= Dramen tree
    static boolean tree(WorldObject o) {
        return o != null && o.getId() == TREE && o.getPlane() == 0 && o.getX() == TREE_TILE.getX() && o.getY() == TREE_TILE.getY();
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (tree(o)) return option == 1;
        return shed(o) && option >= 1 && option <= 3;
    }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (!shed(o) || p == null) return false;
        return clickedId == drawnDoor(p);
    }

    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        return shed(o) ? Native950QuestDoors.approach(p, SHED_OUT, SHED_IN) : null;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p)) return;
        verifyCacheBindings();
        if (tree(o)) { chop(p, o); return; }
        if (shed(o)) shed(p, o, option);
    }

    private void chop(Player p, WorldObject o) {
        if (!Native950QuestReach.beside(p, o)) return;
        if (p.getSkills().getLevelForXp(Skills.WOODCUTTING) < WC_LEVEL) {
            p.sendMessage("You need a Woodcutting level of " + WC_LEVEL + " to chop down this tree.");
            return;
        }
        Native950WoodcuttingTables.Hatchet hatchet = Native950Woodcutting.bestHatchet(p);
        int animation = Native950Woodcutting.animation(hatchet);
        if (hatchet == null || animation < 0) {
            p.sendMessage("You need a hatchet to chop down this tree.");
            return;
        }
        if (liveSpirit(p) != null) {
            p.sendMessage("You are already fighting the tree spirit.");
            return;
        }
        p.getActionManager().setAction(new ChopDramen(o, animation));
    }

    private final class ChopDramen extends Action {
        final WorldObject tree; final int animation; int ticks;
        ChopDramen(WorldObject tree, int animation) { this.tree = tree; this.animation = animation; }

        @Override public boolean start(Player p) {
            if (!tree(tree) || !Native950QuestReach.beside(p, tree)) return false;
            p.setNextFaceWorldTile(new WorldTile(tree.getX(), tree.getY(), tree.getPlane()));
            p.setNextAnimation(new Animation(animation));
            p.sendMessage("You swing your hatchet at the Dramen tree.");
            setActionDelay(p, 1);
            return true;
        }

        @Override public boolean process(Player p) {
            return Native950QuestReach.beside(p, tree) && Native950QuestReach.current(tree);
        }

        @Override public int processWithDelay(Player p) {
            if (!Native950QuestReach.beside(p, tree) || !Native950QuestReach.current(tree)) return -1;
            if (++ticks < 3) {
                p.setNextAnimation(new Animation(animation));
                return 1;
            }
            p.setNextAnimation(new Animation(-1));
            finishChop(p, tree);
            return -1;
        }

        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); }
    }

    void finishChop(Player p, WorldObject o) {
        if (!Native950QuestReach.ready(p) || !tree(o) || !Native950QuestReach.beside(p, o)) return;
        if (p.getSkills().getLevelForXp(Skills.WOODCUTTING) < WC_LEVEL) return;
        // First chop during the quest (or before it) summons the spirit; later chops yield a branch.
        if (!spiritDefeated(p)) {
            begin(p);
            if (liveSpirit(p) != null) { p.sendMessage("You are already fighting the tree spirit."); return; }
            WorldTile tile = spiritTile(p);
            NPC n = Native950QuestKills.summonBoss(p, this, SPIRIT_TAG, SPIRIT, tile, spiritProfile());
            if (n == null) return;
            n.setNextForceTalk(new ForceTalk("You must leave! This is no place for you!"));
            p.sendMessage("A spirit emerges from the tree and attacks you!");
            return;
        }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You don't have enough inventory space."); return; }
        if (!Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BRANCH, 1)}, () -> word(p),
                () -> Native950QuestReach.ready(p) && spiritDefeated(p) && tree(o) && Native950QuestReach.beside(p, o)
                        && p.getInventory().getFreeSlots() > 0,
                () -> {})) return;
        p.sendMessage("You cut a branch from the Dramen tree.");
    }

    /** Ensures the quest is at least STARTED (first meaningful action). */
    void begin(Player p) {
        if (!valid(p)) return;
        if (stage(p) == 0) set(p, STARTED, 0);
    }

    boolean spiritDefeated(Player p) {
        if (!valid(p)) return false;
        int s = stage(p);
        return s == SPIRIT_DEAD || s >= COMPLETE;
    }

    NPC liveSpirit(Player p) {
        NPC n = Native950QuestKills.find(p, this, SPIRIT_TAG);
        return n != null && World.containsNPC(n) && !n.hasFinished() && !n.isDead() ? n : null;
    }

    static Native950NpcCombatProfile spiritProfile() {
        return Native950QuestKills.bossProfile(SPIRIT, SPIRIT_LP, SPIRIT_LEVEL, SPIRIT_LEVEL, Native950CombatStyles.MELEE, 1);
    }

    static WorldTile spiritTile(Player p) {
        int[][] around = {{0, -1}, {-2, 0}, {2, 0}, {-1, -1}, {1, -1}, {0, -2}, {2, 1}, {-2, 1}};
        for (int[] d : around) {
            int x = TREE_TILE.getX() + d[0], y = TREE_TILE.getY() + d[1];
            if (World.isFloorFree(0, x, y, 1)) return new WorldTile(x, y, 0);
        }
        if (p != null && World.isFloorFree(0, p.getX(), p.getY(), 1) && !p.matches(TREE_TILE))
            return new WorldTile(p.getX(), p.getY(), 0);
        return new WorldTile(SPIRIT_TILE);
    }

    @Override public void onNpcDeath(Player killer, NPC n) {
        if (n == null || n.getId() != SPIRIT || killer == null) return;
        if (!Native950QuestKills.ownedKill(killer, n, this, SPIRIT_TAG)
                || !Native950QuestKills.creditOnce(this, killer, n, SPIRIT)) return;
        if (!valid(killer) || stage(killer) >= COMPLETE) return;
        if (stage(killer) != SPIRIT_DEAD) set(killer, SPIRIT_DEAD, 0);
        killer.sendMessage("With the spirit defeated, you can chop a branch from the Dramen tree.");
    }

    // ================================================================= knife on branch
    @Override public boolean handlesPair(Player p, int a, int b) {
        return a == BRANCH && b == KNIFE || a == KNIFE && b == BRANCH;
    }

    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB) || !Native950QuestReach.ready(p)) return false;
        verifyCacheBindings();
        if (p.getSkills().getLevelForXp(Skills.CRAFTING) < CRAFT_LEVEL) {
            p.sendMessage("You need a Crafting level of " + CRAFT_LEVEL + " to carve the Dramen staff.");
            return false;
        }
        if (!hasKnife(p)) { p.sendMessage("You need a knife to carve the Dramen branch."); return false; }
        int branchSlot = idA == BRANCH ? slotA : slotB;
        Item held = p.getInventory().getItem(branchSlot);
        if (held == null || held.getId() != BRANCH || held.getAmount() < 1) return false;
        begin(p);
        boolean done = Native950QuestExchange.exchange(p, new Item[]{new Item(BRANCH, 1)}, new Item[]{new Item(STAFF, 1)},
                () -> word(p),
                () -> Native950QuestReach.ready(p) && hasKnife(p)
                        && p.getSkills().getLevelForXp(Skills.CRAFTING) >= CRAFT_LEVEL
                        && Native950QuestExchange.ordinaryHeld(p, BRANCH, 1),
                () -> {});
        if (!done) return false;
        p.sendMessage("You carve a staff out of the Dramen branch.");
        return true;
    }

    static boolean hasKnife(Player p) {
        return p.getInventory().containsItem(KNIFE, 1) || Native950Toolbelt.has(p, KNIFE);
    }

    // ================================================================= Lumbridge swamp shed -> Zanaris
    static boolean shed(WorldObject o) {
        return o != null && o.getId() == SHED_MULTI && o.getPlane() == 0
                && o.getX() == SHED_DOOR_TILE.getX() && o.getY() == SHED_DOOR_TILE.getY();
    }

    int drawnDoor(Player p) {
        return publishedStage(p) >= COMPLETE ? DOOR_ZANARIS : DOOR_PLAIN;
    }

    static boolean wearingStaff(Player p) {
        Item weapon = p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        return weapon != null && (weapon.getId() == STAFF || weapon.getId() == LUNAR_STAFF);
    }

    void shed(Player p, WorldObject o, int option) {
        if (!Native950QuestReach.ready(p) || !shed(o)) return;
        // Leaving the shed always works.
        if (p.matches(SHED_IN)) {
            Native950QuestDoors.pass(p, o, SHED_OUT, SHED_IN, null, null);
            return;
        }
        if (!p.matches(SHED_OUT) && !Native950QuestReach.beside(p, o)) return;
        boolean teleportOption = option == 2 || option == 3; // Teleport Zanaris / Enter shed on 118020
        if (wearingStaff(p) && (option == 1 || teleportOption)) {
            enterZanaris(p);
            return;
        }
        if (teleportOption) {
            p.sendMessage("You need to wield a Dramen or Lunar staff to enter Zanaris.");
            return;
        }
        // Ordinary Open without a staff: step into the shed.
        if (!p.matches(SHED_OUT)) return;
        Native950QuestDoors.pass(p, o, SHED_OUT, SHED_IN, null, null);
    }

    void enterZanaris(Player p) {
        if (!Native950QuestReach.ready(p) || !wearingStaff(p)) return;
        begin(p);
        boolean finishing = valid(p) && stage(p) < COMPLETE;
        if (finishing) set(p, COMPLETE, Native950QuestRewards.DELIVERED);
        p.resetWalkSteps();
        p.setRouteEvent(null);
        p.lock(1);
        p.setNextWorldTile(new WorldTile(ZANARIS));
        p.getControlerManager().magicTeleported(Magic.ITEM_TELEPORT);
        p.sendMessage("The world changes around you as you enter Zanaris...");
        if (finishing) Native950QuestRegistry.complete(p, KEY);
        Native950LeaguesLumbridge.zanaris(p);
    }
}
