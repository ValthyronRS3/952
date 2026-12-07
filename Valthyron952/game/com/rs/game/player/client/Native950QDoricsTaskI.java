package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Doric's Task I (miniquest), catalogue key 265, definition 421, varbit 10010 (varp 2231 bits 20-21).
 * RS3 wiki "Doric's Task I (miniquest)", Quick guide and Transcript:Doric's Task I (miniquest), read 1 Nov 2026.
 * Free, 0 quest points. Requires What's Mine is Yours and 10 Smithing (cache; {@link Native950QuestRequirements}).
 *
 * <p>Stages: 1 started, 2 the iron full helm +1 was smithed by the player at Doric's anvil, 3 complete.
 * A helm bought or smithed elsewhere stays at stage 1 and Aksel refuses it.
 */
final class Native950QDoricsTaskI extends Native950QuestBase {
    static final int KEY = 265, DEFINITION = 421, QUEST_VARBIT = 10010, BASE_VARP = 2231;
    static final int STARTED = 1, READY = 2, COMPLETE = 3;
    static final int SMITHING_LEVEL = 10;
    static final int WMIY_KEY = 3;

    static final int DORIC = 284, DORIC_ALT = 15946, AKSEL = 6663;
    static final int TASK_LIST = 25337, IRON_HELM = 1153, HELM_PLUS = 45910, IRON_BAR = 2351;
    static final int ANVIL = 78040;
    static final int GOFANNON_CHARGES = 750;

    static final WorldTile DORIC_TILE = new WorldTile(2959, 3439, 0);
    static final WorldTile ANVIL_TILE = new WorldTile(2962, 3439, 0);
    static final WorldTile AKSEL_TILE = new WorldTile(3038, 3343, 0);
    /** Doric's anvil must be this object within a couple of tiles of the hut anvil. */
    static final int ANVIL_RANGE = 2;

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of().xp(Skills.SMITHING, 250);

    final Native950QDoricsTaskITalk talk = new Native950QDoricsTaskITalk(this);

    Native950QDoricsTaskI() { super(KEY, DEFINITION, "Doric's Task I (miniquest)"); }

    static Native950QDoricsTaskI module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QDoricsTaskI ? (Native950QDoricsTaskI) m : null;
    }

    static boolean wmiyComplete(Player p) {
        return p != null && Native950QuestRegistry.status(p, WMIY_KEY) == 2;
    }

    boolean advanceTo(Player p, int next) {
        if (!valid(p) || next <= stage(p) || !legalRow(next, questFlags(p))) return false;
        set(p, next, questFlags(p));
        refreshGuide(p);
        return true;
    }

    @Override protected boolean legal(int stage, int flags) {
        if (flags != 0) return false;
        return stage == 0 || stage == STARTED || stage == READY || stage == COMPLETE;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage <= 0) return Collections.singletonList(Native950QuestCatalog.get(KEY).text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        boolean smithed = stage >= READY;
        List<String> lines = new ArrayList<String>();
        lines.add(strike(smithed, "Smith an iron full helm +1 at Doric's anvil."));
        lines.add("Deliver the iron full helm +1 to Aksel.");
        if (!smithed) lines.add("It has to be smithed yourself, on Doric's anvil.");
        else lines.add("Aksel is at the Artisans' Workshop in Falador.");
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected String owedLine(Player p) {
        return "Unlock your experience, then collect the Smithing XP from Aksel.";
    }

    @Override public WorldTile devTile() { return new WorldTile(DORIC_TILE); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Doric's Task I state var changed");
        if (q.members || q.points != 0)
            throw new IllegalStateException("Doric's Task I points/members changed");
        if (q.skills.size() != 1 || q.skills.get(0)[0] != Skills.SMITHING || q.skills.get(0)[1] != SMITHING_LEVEL)
            throw new IllegalStateException("Doric's Task I Smithing requirement changed");
        if (q.prerequisites.size() != 1 || q.prerequisites.get(0) != Native950QWhatsMineIsYours.DEFINITION)
            throw new IllegalStateException("Doric's Task I prerequisite is not What's Mine is Yours");
        if (!"250 Smithing XP".equals(q.text(7818)) || !"750 charges on the Gofannon amulet".equals(q.text(7823)))
            throw new IllegalStateException("Doric's Task I reward text changed");
        if (!"Talk to Doric in his hut just outside the gates of Taverley.".equals(q.text(7814)))
            throw new IllegalStateException("Doric's Task I start text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 20 || bit.endBit != 21)
            throw new IllegalStateException("Varbit 10010 layout changed");
        npc(DORIC, "Doric");
        npc(DORIC_ALT, "Doric");
        npc(AKSEL, "Aksel");
        pinItem(TASK_LIST, "Task list");
        pinItem(IRON_HELM, "Iron full helm");
        pinItem(HELM_PLUS, "Iron full helm + 1");
        pinItem(IRON_BAR, "Iron bar");
        pinItem(Native950GofannonAmulet.ACTIVE, "Gofannon amulet");
        pinItem(Native950GofannonAmulet.DEAD, "Gofannon amulet");
        pinObject(ANVIL, "Anvil", "Smith");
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

    @Override public int[] npcIds() { return new int[]{DORIC, DORIC_ALT, AKSEL}; }
    @Override public int[] itemIds() { return new int[]{TASK_LIST}; }
    @Override public int[] objectIds() { return new int[]{ANVIL}; }

    static boolean doric(NPC n) {
        return n != null && (n.getId() == DORIC || n.getId() == DORIC_ALT) && n.getPlane() == 0 && n.withinDistance(DORIC_TILE, 8);
    }

    static boolean aksel(NPC n) {
        return n != null && n.getId() == AKSEL && n.getPlane() == 0 && n.withinDistance(AKSEL_TILE, 8);
    }

    static boolean talkTo(NPC n, int option) {
        return n != null && "Talk to".equals(n.getNative950MenuOption(option));
    }

    /** Doric's own anvil (object 78040) within a couple of tiles of 2962,3439. */
    static boolean doricAnvil(WorldObject o) {
        if (o == null || o.getId() != ANVIL || o.getPlane() != ANVIL_TILE.getPlane()) return false;
        return Math.max(Math.abs(o.getX() - ANVIL_TILE.getX()), Math.abs(o.getY() - ANVIL_TILE.getY())) <= ANVIL_RANGE;
    }

    /**
     * Called from smithing when a product is created. Advances to {@link #READY} only for an iron full helm +1
     * finished on Doric's anvil while this task is started.
     */
    static void noteSmithed(Player p, WorldObject station, int productId) {
        Native950QDoricsTaskI q = module();
        if (q == null || p == null || !q.valid(p) || q.stage(p) != STARTED) return;
        if (productId != HELM_PLUS || !doricAnvil(station)) return;
        if (q.advanceTo(p, READY))
            p.sendMessage("You smith the iron full helm +1 on Doric's anvil.");
    }

    static boolean backpack(Player p, int id) {
        if (p == null) return false;
        for (Item i : p.getInventory().getItems().getItems())
            if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        return false;
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || !talkTo(n, option)) return false;
        if (doric(n)) {
            if (!wmiyComplete(p)) return false;
            int s = stage(p);
            // Not started (including Smithing under 10, so Doric can send them to practise), in progress, or owed.
            return s == 0 || s == STARTED || s == READY || Native950QuestRewards.owed(p, this);
        }
        if (aksel(n)) {
            int s = stage(p);
            return s == STARTED || s == READY || s >= COMPLETE;
        }
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (doric(n)) return "Do you have any more Smithing tasks for me?";
        if (aksel(n)) return "Doric sent me here with another delivery.";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (doric(n)) talk.doric(p, n);
        else if (aksel(n)) talk.aksel(p, n);
    }

    @Override public boolean handlesItem(Player p, int id, String option) {
        if (id != TASK_LIST || !"Read".equalsIgnoreCase(option) || !valid(p)) return false;
        int s = stage(p);
        return s == STARTED || s == READY;
    }

    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        talk.readList(p);
    }

    /** Aksel takes a helm that was smithed on Doric's anvil, then the task completes. */
    boolean finish(Player p) {
        if (!at(p, READY) || !Native950QuestExchange.ordinaryHeld(p, HELM_PLUS, 1)) return false;
        if (!legalRow(COMPLETE, 0) || !legalRow(COMPLETE, Native950QuestRewards.DELIVERED)) return false;
        boolean took = Native950QuestExchange.exchange(p, new Item[]{new Item(HELM_PLUS, 1)}, new Item[0],
                () -> word(p),
                () -> at(p, READY) && Native950QuestExchange.ordinaryHeld(p, HELM_PLUS, 1),
                () -> { });
        if (!took) return false;
        Native950QuestRewards.complete(p, this, READY, 0, REWARD, () -> at(p, READY));
        Native950GofannonAmulet.addCharges(p, GOFANNON_CHARGES);
        Native950QuestGuide.clear(p);
        return true;
    }

    boolean claimReward(Player p) {
        return Native950QuestRewards.claim(p, this, REWARD, () -> Native950QuestRewards.owed(p, this));
    }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s == STARTED || s == READY) refreshGuide(p);
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s != STARTED && s != READY) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        if (s == STARTED)
            return Native950QuestGuide.Target.object(ANVIL_TILE, ANVIL,
                    "Smith an iron full helm +1 yourself at Doric's anvil, in his hut north of Falador.")
                    .area(new WorldTile(2959, 3437, 0), 5, 5);
        if (s == READY)
            return Native950QuestGuide.Target.npc(AKSEL_TILE,
                    "Take the iron full helm +1 to Aksel at the Artisans' Workshop.", AKSEL)
                    .area(new WorldTile(3036, 3341, 0), 5, 5);
        return null;
    }
}
