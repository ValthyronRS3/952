package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.Magic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Purple Cat (miniquest), catalogue key 276, definition 412, varbit 45860 (varp 9164 bits 0-2).
 * RS3 wiki "Purple Cat (miniquest)", Quick guide and Transcript:Purple Cat (miniquest), read 1 Nov 2026.
 * Free, 0 quest points. Requires Swept Away and Gertrude's Cat.
 *
 * <p>Stages: 1 started (Betty basement puzzle - every animal moved once, then magic unguent for Wendy),
 * 2 complete. Post-quest Wendy dyes cats purple permanently.
 */
final class Native950QPurpleCat extends Native950QuestBase {
    static final int KEY = 276, DEFINITION = 412, QUEST_VARBIT = 45860, BASE_VARP = 9164;
    static final int STARTED = 1, COMPLETE = 2;
    static final int SWEPT_KEY = 153, SWEPT_DEFINITION = 20;
    static final int GERTRUDE_KEY = 52, GERTRUDE_DEFINITION = 138;

    static final int WENDY = 8201, LOTTIE = 8206;
    static final int UNGUENT = 14061, SLATE = 14069;
    static final int CHEST = 39278, CHEST_OPEN = 39279;
    static final int BETTY_LADDER = 39273, BETTY_DOOR = 39274, BETTY_DOOR_OPEN = 39275;
    static final int BIRD_PEN_OBJ = 39281, BAT_PEN_OBJ = 39287, SNAIL_PEN_OBJ = 39292, SPIDER_PEN_OBJ = 39297;
    static final int REPTILE_PEN_OBJ = 39303, RAT_PEN_OBJ = 39309, HOLD_PEN_OBJ = 39314;
    static final int[] PEN_BORDERS = {39280, 39286, 39291, 39296, 39302, 39308, 39313};

    static final int[] PURPLE_KITTEN = {14089}, PURPLE_CAT = {14090}, PURPLE_LAZY = {14091};
    static final int[] PURPLE_OVERGROWN = {14092}, PURPLE_WILY = {14093};
    static final int[] NORMAL_KITTENS = {1555, 1556, 1557, 1558, 1559, 1560, 7583};
    static final int[] NORMAL_CATS = {1561, 1562, 1563, 1564, 1565, 1566, 7582};
    static final int[] NORMAL_OVERGROWN = {1567, 1568, 1569, 1570, 1571, 1572, 7581};
    static final int[] NORMAL_LAZY = {6549, 6550, 6551, 6552, 6553, 6554};
    static final int[] NORMAL_WILY = {6555, 6556, 6557, 6558, 6559, 6560};

    static final WorldTile WENDY_TILE = new WorldTile(3082, 3298, 0);
    static final WorldTile LOTTIE_TILE = new WorldTile(3221, 4524, 0);
    static final WorldTile BETTY_DOOR_TILE = new WorldTile(3016, 3257, 0);
    static final WorldTile BETTY_DOWN = new WorldTile(3221, 4522, 0), BETTY_UP = new WorldTile(3013, 3258, 0);
    static final WorldTile BETTY_LADDER_TILE = new WorldTile(3220, 4522, 0), CHEST_TILE = new WorldTile(3222, 4523, 0);

    static final String PENS = "purple-pens", CARRY = "purple-carry", CARRY_FROM = "purple-from", MOVED = "purple-moved";

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of();

    final Native950QPurpleCatTalk talk = new Native950QPurpleCatTalk(this);

    Native950QPurpleCat() { super(KEY, DEFINITION, "Purple Cat (miniquest)"); }

    static Native950QPurpleCat module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QPurpleCat ? (Native950QPurpleCat) m : null;
    }

    static boolean sweptComplete(Player p) {
        return p != null && Native950QuestRegistry.status(p, SWEPT_KEY) == 2;
    }

    static boolean gertrudeComplete(Player p) {
        return p != null && Native950QuestRegistry.status(p, GERTRUDE_KEY) == 2;
    }

    /** Swept Away yields Betty pens/chest while this quest is mid-run. */
    static boolean bettyActive(Player p) {
        Native950QPurpleCat q = module();
        return q != null && q.valid(p) && q.stage(p) == STARTED;
    }

    @Override protected boolean legal(int stage, int flags) {
        if (flags != 0 && flags != Native950QuestRewards.DELIVERED) return false;
        return stage == 0 || stage == STARTED || stage == COMPLETE;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage <= 0) return Collections.singletonList(Native950QuestCatalog.get(KEY).text(7814));
        if (stage >= COMPLETE) return Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        boolean unguent = Native950QuestExchange.owns(p, UNGUENT);
        boolean solved = Native950QPurpleCatBetty.readyForChest(p);
        lines.add(strike(unguent || solved, "Talk to Lottie in Betty's basement in Port Sarim."));
        lines.add(strike(unguent || solved, "Move every animal at least once, then put each in its own pen."));
        lines.add(strike(unguent, "Open Betty's chest and take the magic unguent."));
        lines.add(strike(false, "Bring the magic unguent back to Wendy.")); // strike only after complete
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override public WorldTile devTile() { return new WorldTile(WENDY_TILE); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Purple Cat state var changed");
        if (q.members || q.points != 0)
            throw new IllegalStateException("Purple Cat points/members changed");
        if (!q.skills.isEmpty())
            throw new IllegalStateException("Purple Cat skills changed");
        if (q.prerequisites.size() != 2
                || !q.prerequisites.contains(SWEPT_DEFINITION)
                || !q.prerequisites.contains(GERTRUDE_DEFINITION))
            throw new IllegalStateException("Purple Cat prerequisites changed: " + q.prerequisites);
        if (!"Ability to permanently dye cats purple".equals(q.text(7823)))
            throw new IllegalStateException("Purple Cat reward text changed");
        if (!"Talk to Wendy, west of the Draynor Village lodestone.".equals(q.text(7814)))
            throw new IllegalStateException("Purple Cat start text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 0 || bit.endBit != 2)
            throw new IllegalStateException("Varbit 45860 layout changed");
        npc(WENDY, "Wendy");
        npc(LOTTIE, "Lottie");
        pinItem(UNGUENT, "Magic unguent");
        pinItem(SLATE, "Magic slate");
        pinItem(14089, "Pet kitten");
        pinItem(14090, "Pet cat");
        pinObject(BETTY_DOOR, "Trapdoor", "Open");
        pinObject(BETTY_LADDER, "Ladder", "Climb-up");
        pinObject(CHEST, "Chest", "Open");
        pinObject(BIRD_PEN_OBJ, "Blackbird pen", "Move-creature");
    }

    private static void npc(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if ("Talk to".equals(o)) found = true;
        if (!found) throw new IllegalStateException("NPC " + id + " missing Talk to");
    }

    private static void pinItem(int id, String name) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("Item " + id + " name: " + d.getName());
    }

    private static void pinObject(int id, String name, String opt) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name)) throw new IllegalStateException("Object " + id + " name: " + d.name);
        boolean found = false;
        if (d.options != null) for (String o : d.options) if (opt.equals(o)) found = true;
        if (!found) throw new IllegalStateException("Object " + id + " missing " + opt);
    }

    @Override public int[] npcIds() { return new int[]{WENDY, LOTTIE}; }
    @Override public int[] itemIds() {
        return new int[]{UNGUENT, SLATE, 14089, 14090, 14091, 14092, 14093,
                1555, 1561, 1567, 6549, 6555, 7581, 7582, 7583};
    }
    @Override public int[] objectIds() {
        int[] pens = {BIRD_PEN_OBJ, BAT_PEN_OBJ, SNAIL_PEN_OBJ, SPIDER_PEN_OBJ, REPTILE_PEN_OBJ, RAT_PEN_OBJ, HOLD_PEN_OBJ};
        int[] out = new int[pens.length + PEN_BORDERS.length + 5];
        int i = 0;
        out[i++] = BETTY_LADDER; out[i++] = BETTY_DOOR; out[i++] = BETTY_DOOR_OPEN;
        out[i++] = CHEST; out[i++] = CHEST_OPEN;
        for (int id : pens) out[i++] = id;
        for (int id : PEN_BORDERS) out[i++] = id;
        return out;
    }

    static boolean wendy(NPC n) {
        return n != null && n.getId() == WENDY && n.getPlane() == 0 && n.withinDistance(WENDY_TILE, 12);
    }

    static boolean lottie(NPC n) {
        return n != null && n.getId() == LOTTIE && n.getPlane() == 0 && n.withinDistance(LOTTIE_TILE, 8);
    }

    static boolean talkTo(NPC n, int option) {
        return n != null && "Talk to".equals(n.getNative950MenuOption(option));
    }

    static boolean backpack(Player p, int id) {
        if (p == null) return false;
        for (Item i : p.getInventory().getItems().getItems())
            if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        return false;
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || !talkTo(n, option)) return false;
        if (wendy(n)) {
            if (!sweptComplete(p) || !gertrudeComplete(p)) return false;
            int s = stage(p);
            return s == 0 || s == STARTED || s >= COMPLETE;
        }
        if (lottie(n)) return stage(p) == STARTED;
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (wendy(n)) {
            if (stage(p) >= COMPLETE) return "Let's talk about purple cats.";
            if (stage(p) == STARTED && backpack(p, UNGUENT)) return "I have some magic unguent for you!";
            if (stage(p) == STARTED) return "Can you remind me how I can get a purple cat?";
            return "Have you seen that purple cat wandering around?";
        }
        if (lottie(n)) return "Ask about magic unguent";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (wendy(n)) talk.wendy(p, n);
        else if (lottie(n)) talk.lottie(p, n);
    }

    @Override public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        if (!valid(p)) return false;
        if (wendy(n) && stage(p) >= COMPLETE && purpleTarget(itemId) > 0) return true;
        if (lottie(n) && stage(p) == STARTED && itemId == UNGUENT) return true;
        return false;
    }

    @Override public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (wendy(n)) talk.dyeCat(p, n, itemId);
        else if (lottie(n)) talk.unguentOnLottie(p, n);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (!valid(p) || o == null || option < 1 || stage(p) != STARTED) return false;
        int id = o.getId();
        if ((id == BETTY_DOOR || id == BETTY_DOOR_OPEN) && o.matches(BETTY_DOOR_TILE))
            return option == 1 || (id == BETTY_DOOR_OPEN && option == 2);
        if (id == BETTY_LADDER && option == 1 && o.matches(BETTY_LADDER_TILE)) return true;
        if ((id == CHEST || id == CHEST_OPEN) && o.matches(CHEST_TILE))
            return option == 1 || (id == CHEST_OPEN && option == 2);
        return Native950QPurpleCatBetty.penAt(o) >= 0 && option == 1;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.ready(p) || p.getPlane() != o.getPlane() || !p.withinDistance(o, 2)) return;
        verifyCacheBindings();
        int id = o.getId();
        if (id == BETTY_DOOR) {
            com.rs.game.World.spawnObject(new WorldObject(BETTY_DOOR_OPEN, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
            p.sendMessage("You open the trapdoor.");
            return;
        }
        if (id == BETTY_DOOR_OPEN && option == 2) {
            com.rs.game.World.spawnObject(new WorldObject(BETTY_DOOR, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
            p.sendMessage("You close the trapdoor.");
            return;
        }
        if (id == BETTY_DOOR_OPEN) {
            descend(p, BETTY_DOWN, "You climb down into Betty's basement.");
            return;
        }
        if (id == BETTY_LADDER) {
            leaveBasement(p);
            descend(p, BETTY_UP, "You climb back up into Betty's shop.");
            return;
        }
        if (id == CHEST) { Native950QPurpleCatBetty.openChest(this, p, o); return; }
        if (id == CHEST_OPEN && option == 2) { Native950QPurpleCatBetty.searchChest(this, p); return; }
        if (id == CHEST_OPEN) {
            com.rs.game.World.spawnObject(new WorldObject(CHEST, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane()));
            p.sendMessage("You close the chest.");
            return;
        }
        int pen = Native950QPurpleCatBetty.penAt(o);
        if (pen >= 0) Native950QPurpleCatBetty.move(this, p, pen);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (!valid(p) || stage(p) != STARTED) return false;
        return id == SLATE && "View".equalsIgnoreCase(option);
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        talk.slate(p);
    }

    void leaveBasement(Player p) {
        if (Native950QuestExchange.ordinaryHeld(p, SLATE, 1)) {
            Native950QuestExchange.exchange(p, new Item[]{new Item(SLATE, 1)}, new Item[0],
                    () -> word(p),
                    () -> Native950QuestExchange.ordinaryHeld(p, SLATE, 1),
                    () -> { });
            p.sendMessage("As you leave Betty's basement, your magic slate mysterious disappears.");
        }
        Native950QPurpleCatBetty.stripCarried(p);
    }

    private void descend(Player p, WorldTile to, String message) {
        WorldTile dest = stand(to);
        if (!p.getControlerManager().processMagicTeleport(dest)) {
            p.sendMessage("You can't leave from here.");
            return;
        }
        p.resetWalkSteps();
        p.setRouteEvent(null);
        p.setNextWorldTile(new WorldTile(dest));
        p.getControlerManager().magicTeleported(Magic.ITEM_TELEPORT);
        p.sendMessage(message);
    }

    private static WorldTile stand(WorldTile intended) {
        World.getRegion(intended.getRegionId(), true);
        if (World.isFloorFree(intended.getPlane(), intended.getX(), intended.getY(), 1)) return intended;
        for (int r = 1; r <= 3; r++) for (int dy = -r; dy <= r; dy++) for (int dx = -r; dx <= r; dx++) {
            if (Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
            int x = intended.getX() + dx, y = intended.getY() + dy;
            World.getRegion(new WorldTile(x, y, intended.getPlane()).getRegionId(), true);
            if (World.isFloorFree(intended.getPlane(), x, y, 1)) return new WorldTile(x, y, intended.getPlane());
        }
        return intended;
    }

    boolean finish(Player p) {
        if (!at(p, STARTED) || !Native950QuestExchange.ordinaryHeld(p, UNGUENT, 1)) return false;
        if (!legalRow(COMPLETE, 0) || !legalRow(COMPLETE, Native950QuestRewards.DELIVERED)) return false;
        boolean took = Native950QuestExchange.exchange(p, new Item[]{new Item(UNGUENT, 1)}, new Item[0],
                () -> word(p),
                () -> at(p, STARTED) && Native950QuestExchange.ordinaryHeld(p, UNGUENT, 1),
                () -> { });
        if (!took) return false;
        Native950QuestRewards.complete(p, this, STARTED, 0, REWARD, () -> at(p, STARTED));
        Native950QuestGuide.clear(p);
        return true;
    }

    static int purpleTarget(int itemId) {
        for (int id : NORMAL_KITTENS) if (id == itemId) return 14089;
        for (int id : NORMAL_CATS) if (id == itemId) return 14090;
        for (int id : NORMAL_OVERGROWN) if (id == itemId) return 14092;
        for (int id : NORMAL_LAZY) if (id == itemId) return 14091;
        for (int id : NORMAL_WILY) if (id == itemId) return 14093;
        return 0;
    }

    boolean dye(Player p, int fromId) {
        int to = purpleTarget(fromId);
        if (to == 0 || !Native950QuestExchange.ordinaryHeld(p, fromId, 1)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(fromId, 1)}, new Item[]{new Item(to, 1)},
                () -> word(p),
                () -> stage(p) >= COMPLETE && Native950QuestExchange.ordinaryHeld(p, fromId, 1),
                () -> { });
    }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        if (stage(p) == STARTED) {
            Native950QPurpleCatBetty.stripCarried(p);
            refreshGuide(p);
        }
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        if (stage(p) != STARTED) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        if (Native950QuestExchange.owns(p, UNGUENT))
            return Native950QuestGuide.Target.npc(WENDY_TILE,
                    "Bring the magic unguent back to Wendy.", WENDY)
                    .area(new WorldTile(3078, 3295, 0), 8, 8);
        if (Native950QPurpleCatBetty.readyForChest(p))
            return Native950QuestGuide.Target.object(CHEST_TILE, CHEST,
                    "Open and search Betty's chest for the magic unguent.")
                    .area(new WorldTile(3220, 4521, 0), 5, 5);
        if (p.getX() >= 3215 && p.getX() <= 3250 && p.getY() >= 4495 && p.getY() <= 4530)
            return Native950QuestGuide.Target.object(CHEST_TILE, HOLD_PEN_OBJ,
                    "Move every animal at least once, then put each in its correct pen.")
                    .area(new WorldTile(3220, 4502, 0), 22, 24);
        return Native950QuestGuide.Target.object(BETTY_DOOR_TILE, BETTY_DOOR,
                "Enter Betty's basement in Port Sarim and talk to Lottie.")
                .area(new WorldTile(3014, 3255, 0), 5, 5);
    }
}
