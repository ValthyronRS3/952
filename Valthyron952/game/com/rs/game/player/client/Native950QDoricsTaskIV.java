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
 * Doric's Task IV (miniquest), catalogue key 268, definition 424, varbit 10014 (varp 2231 bits 28-30).
 * RS3 wiki "Doric's Task IV (miniquest)", Quick guide and Transcript:Doric's Task IV (miniquest), read 1 Nov 2026.
 * Free, 0 quest points. Requires Doric's Task III and 40 Smithing.
 *
 * <p>Stages: 1 started (smith an adamant burial set at a burial anvil - not individual burial pieces),
 * 2 ready (set was smithed during the task; the product is taken for burial), 3 complete after Suak.
 */
final class Native950QDoricsTaskIV extends Native950QuestBase {
    static final int KEY = 268, DEFINITION = 424, QUEST_VARBIT = 10014, BASE_VARP = 2231;
    static final int STARTED = 1, READY = 2, COMPLETE = 3;
    static final int SMITHING_LEVEL = 40;
    static final int TASK_III_KEY = 267, TASK_III_DEFINITION = 423;

    static final int DORIC = 284, DORIC_ALT = 15946;
    static final int SUAK = 6654, SUAK_LEGACY = 85, SUAK_ALT = 27003;
    static final int TASK_LIST = 25337, ADAMANT_BAR = 2361, BURIAL_SET = 45435;
    static final int HELM_PLUS2 = 44990, LEGS_PLUS2 = 45006, BODY_PLUS2 = 45022;
    static final int BOOTS_PLUS2 = 45054, GAUNTLETS_PLUS2 = 45064;
    static final int BURIAL_ANVIL = 113268;
    static final int GOFANNON_CHARGES = 4500;

    static final WorldTile DORIC_TILE = new WorldTile(2959, 3439, 0);
    static final WorldTile SUAK_TILE = new WorldTile(3059, 3344, 0);
    static final WorldTile BURIAL_ANVIL_TILE = new WorldTile(3055, 3340, 0);

    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of().xp(Skills.SMITHING, 1500);

    final Native950QDoricsTaskIVTalk talk = new Native950QDoricsTaskIVTalk(this);

    Native950QDoricsTaskIV() { super(KEY, DEFINITION, "Doric's Task IV (miniquest)"); }

    static Native950QDoricsTaskIV module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QDoricsTaskIV ? (Native950QDoricsTaskIV) m : null;
    }

    static boolean taskIIIComplete(Player p) {
        return p != null && Native950QuestRegistry.status(p, TASK_III_KEY) == 2;
    }

    boolean advanceTo(Player p, int next) {
        if (!valid(p) || next <= stage(p) || !legalRow(next, questFlags(p))) return false;
        set(p, next, questFlags(p));
        refreshGuide(p);
        return true;
    }

    @Override protected boolean legal(int stage, int flags) {
        if (flags != 0 && flags != Native950QuestRewards.DELIVERED) return false;
        return stage == 0 || stage == STARTED || stage == READY || stage == COMPLETE;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        if (stage <= 0) return Collections.singletonList(Native950QuestCatalog.get(KEY).text(7814));
        if (stage >= COMPLETE) return Native950QuestRewards.owed(p, this)
                ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        List<String> lines = new ArrayList<String>();
        boolean made = stage >= READY;
        lines.add(strike(made, "Smith an adamant burial set at a burial anvil in the Artisans' Workshop."));
        lines.add(strike(false, "Talk to Suak near the burial anvils."));
        if (!made) {
            lines.add("Make the burial set in one go - individual burial pieces will not count.");
            lines.add("You need adamant full helm, platebody, platelegs, gauntlets and boots, each +2.");
        }
        return lines;
    }

    private static String strike(boolean done, String text) {
        return done ? "<str>" + text + "</str>" : text;
    }

    @Override protected String owedLine(Player p) {
        return "Unlock your experience, then collect the Smithing XP from Suak.";
    }

    @Override public WorldTile devTile() { return new WorldTile(DORIC_TILE); }

    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (!varbit() || variable() != QUEST_VARBIT || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Doric's Task IV state var changed");
        if (q.members || q.points != 0)
            throw new IllegalStateException("Doric's Task IV points/members changed");
        if (q.skills.size() != 1 || q.skills.get(0)[0] != Skills.SMITHING || q.skills.get(0)[1] != SMITHING_LEVEL)
            throw new IllegalStateException("Doric's Task IV Smithing requirement changed");
        if (q.prerequisites.size() != 1 || !q.prerequisites.contains(TASK_III_DEFINITION))
            throw new IllegalStateException("Doric's Task IV prerequisites changed: " + q.prerequisites);
        if (!"1,500 Smithing XP".equals(q.text(7818)) || !"4,500 charges on the Gofannon amulet".equals(q.text(7823)))
            throw new IllegalStateException("Doric's Task IV reward text changed");
        if (!"Talk to Doric in his hut just outside the gates of Taverley.".equals(q.text(7814)))
            throw new IllegalStateException("Doric's Task IV start text changed");
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(QUEST_VARBIT);
        if (bit.baseVar != BASE_VARP || bit.startBit != 28 || bit.endBit != 30)
            throw new IllegalStateException("Varbit 10014 layout changed");
        npc(DORIC, "Doric");
        npc(DORIC_ALT, "Doric");
        npc(SUAK, "Suak");
        npc(SUAK_LEGACY, "Suak");
        pinItem(TASK_LIST, "Task list");
        pinItem(BURIAL_SET, "Adamant burial set");
        pinItem(HELM_PLUS2, "Adamant full helm + 2");
        pinItem(LEGS_PLUS2, "Adamant platelegs + 2");
        pinItem(BODY_PLUS2, "Adamant platebody + 2");
        pinItem(BOOTS_PLUS2, "Adamant armoured boots + 2");
        pinItem(GAUNTLETS_PLUS2, "Adamant gauntlets + 2");
        pinItem(ADAMANT_BAR, "Adamant bar");
        pinItem(Native950GofannonAmulet.ACTIVE, "Gofannon amulet");
        pinItem(Native950GofannonAmulet.DEAD, "Gofannon amulet");
        pinObject(BURIAL_ANVIL, "Burial Anvil", "Smith");
    }

    private static void npc(int id, String name) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (!name.equals(d.getName())) throw new IllegalStateException("NPC " + id + " name: " + d.getName());
        boolean found = false;
        if (d.menuOptions != null) for (String o : d.menuOptions) if ("Talk to".equals(o)) found = true;
        if (!found && id != SUAK_ALT) throw new IllegalStateException("NPC " + id + " missing Talk to");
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

    @Override public int[] npcIds() { return new int[]{DORIC, DORIC_ALT, SUAK, SUAK_LEGACY, SUAK_ALT}; }
    @Override public int[] itemIds() { return new int[]{TASK_LIST, BURIAL_SET}; }
    @Override public int[] objectIds() { return new int[]{BURIAL_ANVIL}; }

    static boolean doric(NPC n) {
        return n != null && (n.getId() == DORIC || n.getId() == DORIC_ALT) && n.getPlane() == 0 && n.withinDistance(DORIC_TILE, 8);
    }

    static boolean suak(NPC n) {
        return n != null && (n.getId() == SUAK || n.getId() == SUAK_LEGACY || n.getId() == SUAK_ALT)
                && n.getPlane() == 0 && n.withinDistance(SUAK_TILE, 12);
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

    /** Burial anvil: flag the adamant burial set when finished during the started stage. */
    static void noteSmithed(Player p, WorldObject station, int productId) {
        Native950QDoricsTaskIV q = module();
        if (q == null || p == null || !q.valid(p) || q.stage(p) != STARTED) return;
        if (productId != BURIAL_SET || station == null) return;
        if (Native950Smithing.rosterKind(station) != Native950SmithingAssets.BURIAL_ANVIL) return;
        if (q.advanceTo(p, READY))
            p.sendMessage("You've made the adamant burial set Suak asked for.");
    }

    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (!valid(p) || !talkTo(n, option)) return false;
        if (doric(n)) {
            if (!taskIIIComplete(p)) return false;
            int s = stage(p);
            return s == 0 || s == STARTED || s == READY || Native950QuestRewards.owed(p, this);
        }
        if (suak(n)) {
            int s = stage(p);
            return s == STARTED || s == READY || Native950QuestRewards.owed(p, this);
        }
        return false;
    }

    @Override public String topic(Player p, NPC n) {
        if (doric(n)) return "Do you have any more Smithing tasks for me?";
        if (suak(n)) return "Ask about Doric's Tasks";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        if (doric(n)) talk.doric(p, n);
        else if (suak(n)) talk.suak(p, n);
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

    boolean finish(Player p) {
        if (!at(p, READY)) return false;
        if (!legalRow(COMPLETE, 0) || !legalRow(COMPLETE, Native950QuestRewards.DELIVERED)) return false;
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
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }

    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s < STARTED || s >= COMPLETE) { Native950QuestGuide.clear(p); return; }
        Native950QuestGuide.aimResolved(p, KEY, this::guideTarget);
    }

    Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p);
        if (s == STARTED)
            return Native950QuestGuide.Target.object(BURIAL_ANVIL_TILE, BURIAL_ANVIL,
                    "Smith an adamant burial set at a burial anvil (Artisans' Workshop, east room).")
                    .area(new WorldTile(3052, 3336, 0), 10, 10);
        if (s == READY)
            return Native950QuestGuide.Target.npc(SUAK_TILE,
                    "Talk to Suak near the burial anvils.", SUAK)
                    .area(new WorldTile(3056, 3341, 0), 6, 6);
        return null;
    }
}
